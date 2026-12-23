import '/valerian/components/views.js';
import '/valerian/embodiment/view.js';
import {StudyArenaView} from './arena.js';
import {StudyCamera} from './camera.js';
import {EvidenceOutbox} from './delivery.js';

const $=id=>document.getElementById(id);
const chat=document.querySelector('valerian-text-conversation');
// Keep the same follow policy for new messages and changes in panel size.
// Save the user's position before wrapping or a shorter viewport changes it.
const atLatest=()=>chat.messages.scrollHeight-chat.messages.scrollTop-chat.messages.clientHeight<60;
let followResize=true;
chat.messages.addEventListener('scroll',()=>{followResize=atLatest();});
new ResizeObserver(()=>{
  if(followResize)chat.messages.scrollTop=chat.messages.scrollHeight;
}).observe(chat.messages);
const preview=document.querySelector('valerian-camera-preview');
const board=document.querySelector('valerian-behaviour-board');
const interactive=new Set(['COORDINATION','REVISION','TRIAL']);
const privateStages=new Set(['PRE','BRIEFING','ASSESSMENT','POST']);
const state={token:null,page:null,activity:null,pending:null,busy:false,observation:null,displayed:new Set(),rendered:new Set(),stream:null,epoch:0,generation:0,ending:false,outbox:null};
const labels={YES:'Yes',NO:'No',SKIP:'Prefer not to answer',NOT_APPLICABLE:'Not applicable',
  NEVER:'Never',LESS_MONTHLY:'Less than monthly',MONTHLY:'Monthly',WEEKLY:'Weekly',DAILY:'Daily or almost daily',
  ONCE_TWICE:'Once or twice',SEVERAL:'Several times',REGULARLY:'Regularly',
  1:'1 – Strongly disagree',4:'4 – Neither agree nor disagree',7:'7 – Strongly agree'};
const storage={get(key){try{return sessionStorage.getItem(key);}catch{return null;}},set(key,value){try{value==null?sessionStorage.removeItem(key):sessionStorage.setItem(key,value);}catch{}}};
const key=suffix=>`hri-v3:${state.page?.session.id}:${suffix}`;
const parse=text=>{try{return JSON.parse(text);}catch{return null;}};
const node=(tag,text)=>{const el=document.createElement(tag);if(text!=null)el.textContent=text;return el;};
function notice(text=''){$('notice').textContent=text;$('notice').hidden=!text;}
function active(){return !state.ending&&interactive.has(state.page?.session.stage);}
function fenceOutput(){state.generation++;globalThis.ValerianEmbodiment.settle();return {epoch:state.epoch,generation:state.generation};}
function current(scope){return scope?.epoch===state.epoch&&scope?.generation===state.generation;}
async function api(route,body,{method,signal,token=state.token}={}){
  const response=await fetch('/api/study/'+route,{method:method??(body===undefined?'GET':'POST'),headers:{'X-Prometheus-Study-Token':token,'Content-Type':'application/json'},body:body===undefined?undefined:JSON.stringify(body),signal,cache:'no-store'});
  if(!response.ok){const data=await response.json().catch(()=>({}));const error=new Error(data.message??({401:'This invitation is no longer valid.',409:'The saved state changed. Review the current step before continuing.',429:'The interaction limit has been reached. You can still finish or withdraw.'}[response.status]??'The connection was interrupted. Your saved work is retained.'));error.status=response.status;throw error;}
  return response.status===204?null:response.json();
}
function report(type,code){if(state.token)void api('client-events',{id:crypto.randomUUID(),type,code,clientTime:new Date().toISOString()}).catch(()=>{});}
function errorNotice(error){notice(error.message);if(error.status===401)leave();}
function clearSurvey(){for(const stage of privateStages)storage.set(key('form.'+stage),null);}
const arena=new StudyArenaView({root:$('arena'),api,onError:errorNotice});
function leave(){arena.close();clearSurvey();fenceOutput();state.epoch++;state.outbox?.close();state.busy=false;state.observation=null;state.ending=false;state.pending=null;exposure.disconnect();stopStream();camera.stop();state.token=null;state.page=null;$('fields').replaceChildren();$('continue').disabled=false;storage.set('hri-v3-session',null);$('workspace').hidden=true;$('entry').hidden=false;$('exit').hidden=true;chat.clear();state.rendered.clear();state.displayed.clear();globalThis.ValerianEmbodiment.clear();}
function terms(agreement){
  if(!agreement)return 'None saved.';
  const t=agreement.activity;if(!t)return agreement.goal;
  return `The robot keeps the item secret; you ask questions and guess. Total budget: ${t.limit} questions or guesses. `+
    (t.clues?`Up to three requested written clues; each costs ${t.clueCost} turn(s). `:'No clues configured. ')+
    (t.clueSign?`Sign for a clue: ${t.clueSign.toLowerCase().replaceAll('_',' ')}. `:'No sign configured. ')+
    (t.acknowledgement?`Accompanying movement: ${t.acknowledgement.toLowerCase()}. `:'No movement configured. ')+
    (t.revealAtEnd?'Reveal after exhaustion or giving up. ':'No reveal after exhaustion or giving up. ')+
    'A correct final guess wins. Stop ends the round; pause and agreed revisions preserve progress.';
}
function progress(){
  const fields=[...$('fields').querySelectorAll('select')],completed=fields.filter(item=>item.value).length;
  $('form-progress').hidden=!fields.length;
  $('form-progress').textContent=fields.length?completed+' of '+fields.length+' responses selected': '';
}
function formView(page){
  const stage=page.session.stage;$('fields').replaceChildren();
  $('private-form').dataset.stage=stage;
  $('rating-key').hidden=!['ASSESSMENT','POST'].includes(stage);
  $('form-heading').textContent=({INFORMATION:'Before you begin',PRE:'A little background',BRIEFING:'Welcome to the experiment',ASSESSMENT:'Your game',POST:'Your experience'})[stage];
  $('private-form').querySelector('.metric-label').hidden=stage==='BRIEFING';
  $('form-copy').textContent=({INFORMATION:page.information+'\n\n'+page.evaluation,
    PRE:'Your answers are private. You can skip any question.',
    BRIEFING:page.welcome, ASSESSMENT:'Think about the game you prepared.',
    POST:'Think about preparing the game with Valerian. How much do you agree with each statement?'})[stage];
  const saved=parse(storage.get(key('form.'+stage)))??{};
  if(stage==='INFORMATION'){
    const label=node('label');const input=node('input');input.type='checkbox';input.id='consent';input.required=true;
    label.append(input,document.createTextNode(page.session.mode==='SYNTHETIC'?'I will use invented information for this software test.':'I have read the participant information and agree to participate.'));$('fields').append(label);
    const optional=node('label'),choice=node('input');choice.type='checkbox';choice.id='compare-first';
    optional.append(choice,document.createTextNode(page.comparison));$('fields').append(optional);
  }else if(stage==='BRIEFING'){
    $('fields').append(node('h3','Your task'),node('p',page.brief),node('blockquote',page.task),node('p',page.start));
    observePrompt($('fields'),'TASK_'+page.session.scenario);
  }else for(const item of page.fields){
    const section={U:'Using Valerian',P:'Usefulness',I:'Future use',G:'Working together',E:'Effort',O:'Optional comments'};
    if(section[item.section]&&item.id.endsWith('1')){
      $('fields').append(node('h3',section[item.section]));
      if(item.section==='O')$('fields').append(node('p','Please leave out names and personal or patient information.'));
    }
    const wrap=node('div'),label=node('label',item.prompt),field=node(['choice','rating7'].includes(item.kind)?'select':'textarea');
    label.htmlFor='field-'+item.id;field.id=label.htmlFor;field.name=item.id;field.required=item.kind!=='text'||!item.optional;
    if(item.kind==='text'){field.maxLength=2000;field.rows=3;}else{
      const values=item.kind==='choice'?item.choices:['1','2','3','4','5','6','7','SKIP',...(['A','G','E'].includes(item.section)?['NOT_APPLICABLE']:[])];
      field.append(new Option('Choose a response',''),...values.map(value=>new Option(value==='SKIP'&&item.kind==='rating7'?'Skip':labels[value]??value,value)));
    }
    if(item.kind==='rating7')field.setAttribute('aria-describedby','rating-key');
    field.value=saved[item.id]??'';wrap.append(label,field);if(item.optional&&item.kind==='text')wrap.append(node('small','Optional. You can leave this blank.'));$('fields').append(wrap);
  }
  progress();
  $('continue').textContent=stage==='INFORMATION'?'Continue with '+(page.session.mode==='SYNTHETIC'?'synthetic test':'participation'):stage==='BRIEFING'?'Start configuring Valerian':stage==='ASSESSMENT'?'Continue to questionnaire':stage==='POST'?'Submit and finish':'Save and continue';
}
function guide(page){
  if(state.guideId===page.session.id)return;state.guideId=page.session.id;$('guide-nav').replaceChildren();
  for(const step of page.guide??page.workflow?.steps??[]){const button=node('button',step.label);button.type='button';button.addEventListener('click',()=>{
    $('guide-copy').textContent=step.prompt;observePrompt($('guide-copy'),'GUIDE_'+step.label);for(const b of $('guide-nav').children)b.setAttribute('aria-current',String(b===button));report('GUIDE_CUE',step.label);
  });$('guide-nav').append(button);}
  $('guide-copy').textContent=page.workflow?.introduction??'';observePrompt($('guide-copy'),'GUIDE_INTRO');
}
function pageView(page){
  const previous=state.page?.session.stage;state.page=page;const s=page.session,live=active();
  $('entry').hidden=true;$('workspace').hidden=false;$('exit').hidden=false;$('mode').textContent=s.mode==='SYNTHETIC'?'Synthetic test':s.mode==='PILOT'?'Pilot study':'Study';
  $('heading').textContent=page.title;$('heading').dataset.session=s.id;
  $('finish-dialog').querySelector('p').textContent='We will save the last rules you accepted. Any changes you have not accepted will be left out.';
  $('study-guide').hidden=!live;$('cockpit').hidden=!live;
  $('private-form').hidden=s.stage!=='INFORMATION'&&!privateStages.has(s.stage);
  $('completion').hidden=s.stage!=='COMPLETE';$('closed').hidden=!['WITHDRAWN','REVOKED','REPLACED'].includes(s.stage);
  $('closed-copy').textContent=s.stage==='WITHDRAWN'?'You have withdrawn. Further coordination and simulation are blocked.':'This invitation is closed. Your saved record has been retained.';
  $('withdraw').hidden=!$('closed').hidden;$('task-card').textContent=[page.brief,page.task,page.start].filter(Boolean).join('\n\n');
  $('task-details').hidden=!page.task||!live;
  observePrompt($('task-card'),'TASK_'+s.scenario);
  if(previous!==s.stage){$('task-details').open=false;if(live&&!camera.running)$('camera-status').textContent='Camera off. Select Start camera to explore, or continue by typing.';}
  if(previous!==s.stage){
    if($('private-form').hidden)$('fields').replaceChildren();
    else formView(page);
    if(['COMPLETE','WITHDRAWN','REVOKED','REPLACED'].includes(s.stage))clearSurvey();
  }
  if(live){guide(page);void stream();}else{globalThis.ValerianEmbodiment.settle();stopStream();camera.stop('Camera off while completing private study steps.');}
  chat.hidden=!live;chat.querySelector('.input-row').hidden=!live;$('agent-controls').hidden=!live;
  if(s.stage==='COMPLETE'){$('completion-copy').textContent=page.debrief;arena.open(s.id);}else arena.close();
  if(previous!==s.stage){report('STAGE_VIEW',s.stage);if(!$('private-form').hidden){
    $('form-heading').focus({preventScroll:true});window.scrollTo(0,0);
  }else if(live){window.scrollTo(0,0);}else if(s.stage==='COMPLETE')$('completion-title').focus();}
  pendingView();
}
function activityView(conversation,activity){
  if(state.page.session.stage==='ASSESSMENT'){
    $('form-copy').textContent=(conversation.agreement?'Your latest accepted rules have been saved. ':'You finished without an agreement. ')+
      (conversation.draft?'The unaccepted draft is excluded. ':'')+'Your answers here are private. They do not change the game.';
  }
  state.activity=activity;$('draft-terms').textContent=terms(conversation.draft);$('accepted-terms').textContent=terms(conversation.agreement);
  const game=parse(activity?.game);$('activity-state').textContent=`${conversation.phase.toLowerCase().replaceAll('_',' ')}${game?` - ${game.spent} turns used${game.outcome?' - '+game.outcome.toLowerCase().replaceAll('_',' '):''}`:''}`;
  const cameraAllowed=active()&&!(state.page.session.scenario==='L1'&&game&&!game.outcome);
  $('start-camera').disabled=!cameraAllowed||camera.running||camera.starting;$('stop-camera').disabled=!camera.running&&!camera.starting;
  if(!cameraAllowed&&(camera.running||camera.starting))camera.stop('Camera off during this game. Continue by typing.');
}
function renderEvent(event,{fresh=false}={}){
  fresh=fresh&&active();
  if(!['obs.user_utterance','resp.behaviour_plan'].includes(event.type))return;
  const assistant=event.type==='resp.behaviour_plan',plan=assistant?parse(event.payload):null;
  if(assistant&&!plan?.speech&&!plan?.nonVerbal)return;
  const follow=atLatest();
  const added=chat.appendMessage(assistant?'assistant':'user',assistant?plan?.speech??'':event.payload,event.id,assistant?'Valerian':'You',{follow});
  const outbox=state.outbox;
  if(assistant&&plan&&(added||fresh&&!state.rendered.has(event.id))){
    board.receive(plan,{eventId:event.id,delivery:fresh?'acknowledgement':'history',fromHistory:!fresh,
      movementReceipt:report=>{
        const descriptions={RENDERED:'Robot movement was drawn in the visible view. Let the robot know if it was hard to see.',DETAILS:'The movement was not played because Details view was selected.',HIDDEN:'The movement was not played because the Robot view was outside the visible area.',REDUCED_MOTION:'Reduced motion is enabled; the movement was not played.',UNAVAILABLE:'Robot graphics are unavailable. You can continue by typing.',INTERRUPTED:'Movement playback was interrupted.'};
        $('movement-status').textContent=descriptions[report.disposition];
        outbox?.enqueue('movement',{eventId:event.id,...report});
      }});
    if(fresh)state.rendered.add(event.id);
  }
  if(assistant&&added){const row=chat.messages.querySelector(`[data-event-id="${event.id}"]`);if(row){row.dataset.disposition='DISPLAY';exposure.observe(row);}}
}
// A receipt means the text intersected the visible chat viewport, not that it was read.
function recordExposure(row){
  if(document.visibilityState!=='visible'||!active()||state.displayed.has(row.dataset.eventId))return;
  const r=row.getBoundingClientRect(),c=chat.messages.getBoundingClientRect();
  if(r.bottom<=Math.max(0,c.top)||r.top>=Math.min(innerHeight,c.bottom)||r.right<=0||r.left>=innerWidth)return;
  state.displayed.add(row.dataset.eventId);
  state.outbox?.enqueue('display',{eventId:row.dataset.eventId,clientTime:new Date().toISOString(),disposition:row.dataset.disposition});
  exposure.unobserve(row);
}
function recordPrompt(el){
  if(document.visibilityState!=='visible'||!state.token||el.dataset.reportedPrompt===el.dataset.promptIdentity)return;
  const r=el.getBoundingClientRect();if(r.width<=0||r.height<=0||r.bottom<=0||r.top>=innerHeight)return;
  el.dataset.reportedPrompt=el.dataset.promptIdentity;
  state.outbox?.enqueue('client-events',{id:crypto.randomUUID(),type:'PROMPT_EXPOSURE',code:el.dataset.promptCode,clientTime:new Date().toISOString()});
}
const prompts=new IntersectionObserver(entries=>{for(const e of entries)if(e.isIntersecting)recordPrompt(e.target);});
function observePrompt(el,code){
  const identity=state.page?.session.id+'|'+code+'|'+el.textContent;if(el.dataset.promptIdentity===identity)return;
  el.dataset.promptIdentity=identity;el.dataset.promptCode=code;prompts.unobserve(el);prompts.observe(el);
}
document.addEventListener('visibilitychange',()=>{for(const el of [$('task-card'),$('guide-copy')])recordPrompt(el);});
const exposure=new IntersectionObserver(entries=>{for(const e of entries)if(e.isIntersecting)recordExposure(e.target);});
document.addEventListener('visibilitychange',()=>{for(const row of chat.messages.querySelectorAll('.assistant[data-event-id]'))recordExposure(row);});
let refreshing=null,refreshAgain=false,refreshEpoch=null;
let cameraTimeOrigin=null;
async function refresh(){
  if(!state.token)return;if(refreshing){
    const differentSession=refreshEpoch!==state.epoch;refreshAgain=true;await refreshing;
    if(differentSession&&state.token)return refresh();return;
  }
  const epoch=state.epoch;
  refreshEpoch=epoch;
  refreshing=(async()=>{do{
    refreshAgain=false;
    const page=await api('page');if(epoch!==state.epoch)return;
    const changed=state.page?.session.id!==page.session.id;
    if(changed)cameraTimeOrigin=null;
    // A server timestamp precedes receipt. Retain the tightest lower bound for
    // this session so a detector blocking the main thread cannot age later frames.
    // Capture still precedes inference. Slow frames must pass server freshness.
    const serverTime=Date.parse(page.serverTime);
    if(Number.isFinite(serverTime))cameraTimeOrigin=Math.max(cameraTimeOrigin??-Infinity,serverTime-performance.now());
    if(changed){state.outbox?.close();exposure.disconnect();state.page=null;state.guideId=null;chat.clear();state.rendered.clear();state.displayed.clear();globalThis.ValerianEmbodiment.clear();}
    pageView(page);
    if(changed){
      const token=state.token,evidenceKey=key('evidence');
      state.outbox=new EvidenceOutbox({saved:parse(storage.get(evidenceKey))??[],save:items=>storage.set(evidenceKey,JSON.stringify(items)),send:(route,body)=>api(route,body,{token}),
        onError:(_error,item)=>{if(item.route==='movement')$('movement-status').textContent='The movement report could not be saved. Reconnection retries the report without replaying the movement.';}});
      state.pending=parse(storage.get(key('pending')));chat.input.value=storage.get(key('draft'))??'';
    }
    if(['WITHDRAWN','REVOKED','REPLACED'].includes(page.session.stage)){state.outbox?.close();storage.set(key('evidence'),null);}else void state.outbox?.flush();
    if(active()||['ASSESSMENT','POST'].includes(page.session.stage)){
      const [conversation,events,activity]=await Promise.all([api('conversation'),api('events'),api('activity')]);if(epoch!==state.epoch)return;
      activityView(conversation,activity);for(const event of events)renderEvent(event);
      if(!state.pending&&page.session.pendingRequest){const entry=conversation.turns.find(t=>t.receipt.requestId===page.session.pendingRequest);
        if(entry)setPending({requestId:entry.receipt.requestId,expectedTurn:entry.receipt.expectedTurn,text:entry.input,entryRoute:entry.receipt.entryRoute});}
    }
    pendingView();
  }while(refreshAgain&&state.token);})().finally(()=>{refreshing=null;});
  return refreshing;
}
function setPending(request){state.pending=request;storage.set(key('pending'),request?JSON.stringify(request):null);pendingView();}
function pendingView(){
  chat.busy=!active()||state.busy||!!state.pending;
  $('pending-panel').hidden=!state.pending||!active();$('stop-game').disabled=!active();$('agent-help').disabled=chat.button.disabled;
  $('delivery').textContent=state.pending?'Submission pending. Its saved result will be checked.':active()?'Ready for your message.':'Saved conversation - coordination has ended.';
}
async function acceptReceipt(receipt,scope){
  if(receipt.responseEventId&&receipt.status==='COMMITTED'){
    const epoch=state.epoch,events=await api('events');if(epoch!==state.epoch)return;
    const latest=events.filter(e=>e.type==='resp.behaviour_plan'&&(parse(e.payload)?.speech||parse(e.payload)?.nonVerbal)).at(-1)?.id;
    for(const event of events)renderEvent(event,{fresh:current(scope)&&active()&&event.id===receipt.responseEventId&&event.id===latest});
  }
  if(!state.pending||receipt.requestId!==state.pending.requestId)return;
  if(['COMMITTED','REJECTED'].includes(receipt.status)){
    if(receipt.status==='COMMITTED'&&chat.input.value===state.pending.text){chat.input.value='';storage.set(key('draft'),'');}
    if(receipt.status==='REJECTED')notice('The pending submission was not applied. Your draft is retained.');
    setPending(null);
  }else $('pending-copy').textContent=receipt.status==='UNCERTAIN'?'The result is uncertain. Review saved replies and discard this pending submission before continuing.':'The server is still processing this submission. Checking does not send it again.';
}
async function checkPending(){
  if(!state.pending)return;
  const epoch=state.epoch,requestId=state.pending.requestId;
  try{const receipt=await api('turns/'+requestId);if(epoch!==state.epoch||state.pending?.requestId!==requestId)return;$('retry-original').hidden=true;await acceptReceipt(receipt,false);await refresh();}
  catch(error){if(epoch!==state.epoch||state.pending?.requestId!==requestId)return;if(error.status===404){$('pending-copy').textContent='No saved result was found. You may send the original submission with the same identity.';$('retry-original').hidden=false;}else errorNotice(error);}
}
async function sendRequest(request,scope=fenceOutput()){
  const epoch=state.epoch;state.busy=true;setPending(request);$('pending-copy').textContent='Waiting for the saved result...';$('retry-original').hidden=true;
  globalThis.ValerianEmbodiment.settle();
  try{const receipt=await api('turns',request);if(epoch!==state.epoch)return;await acceptReceipt(receipt,scope);if(current(scope))notice();}
  catch(error){if(!current(scope))return;errorNotice(error);if(error.status===409||error.status===429){setPending(null);}else await checkPending();}
  finally{if(current(scope)){await refresh().catch(errorNotice);if(current(scope)){state.busy=false;pendingView();}}}
}
async function sendText(text){
  if(!active()||!text.trim())return;
  const stopping=/^(please )?(stop|stop playing|stop (the )?game)[.!]?$/i.test(text.trim());
  if((state.busy||state.pending)&&!stopping)return;
  let scope={epoch:state.epoch,generation:state.generation};
  state.busy=true;pendingView();
  try{
    // Keep the keyboard available during passive sensing. Serialize one explicit
    // send behind the current observation, unless Stop or session exit supersedes it.
    if(state.observation&&!stopping){
      $('delivery').textContent='Finishing the camera update before sending your message.';
      await state.observation;
      if(!current(scope)||!active()||state.pending)return;
    }
    scope=fenceOutput();
    const session=await api('session');if(!current(scope)||!active())return;
    return await sendRequest({requestId:crypto.randomUUID(),expectedTurn:session.turnVersion,text:text.trim(),entryRoute:stopping?'STOP_BUTTON':'TYPED'},scope);
  }finally{if(current(scope)){state.busy=false;pendingView();}}
}
function stopStream(){state.stream?.abort();state.stream=null;}
async function stream(){
  if(state.stream||!active())return;const controller=new AbortController();state.stream=controller;
  try{
    const response=await fetch('/api/study/stream',{headers:{'X-Prometheus-Study-Token':state.token},signal:controller.signal,cache:'no-store'});
    if(!response.ok||!response.body)throw new Error('Stream unavailable');$('connection').textContent='Connected';
    const reader=response.body.getReader(),decoder=new TextDecoder();let buffer='';
    while(!controller.signal.aborted){const {done,value}=await reader.read();if(done)break;buffer+=decoder.decode(value,{stream:true}).replaceAll('\r\n','\n');
      let end;while((end=buffer.indexOf('\n\n'))>=0){const block=buffer.slice(0,end);buffer=buffer.slice(end+2);if(block.includes('data:')&&!state.busy&&!state.observation)void refresh().catch(errorNotice);}}
  }catch(error){if(!controller.signal.aborted){$('connection').textContent='Connection interrupted - reconnecting';report('DISCONNECT','stream');}}
  finally{if(state.stream===controller)state.stream=null;if(!controller.signal.aborted&&active())setTimeout(()=>{void refresh().catch(errorNotice);void stream();},2000);}
}
let lastVisionAt=0;
const camera=new StudyCamera({video:preview.video,clock:()=>new Date((cameraTimeOrigin??performance.timeOrigin)+performance.now()).toISOString(),scope:()=>{const scope=parse(state.activity?.signScope);return scope?.captureId?scope:null;},
  canSubmitSign:()=>active()&&!state.busy&&!state.pending&&!state.observation&&!document.querySelector('dialog[open]'),
  onStatus:(message,running)=>{$('camera-status').textContent=message;$('stop-camera').disabled=!running&&!camera.starting;$('start-camera').disabled=running||camera.starting;
    const code=message.includes('permission was denied')?'CAMERA_PERMISSION_DENIED':message.includes('startup failed')?'CAMERA_START_FAILED':message.includes('detector stopped')?'DETECTOR_INTERRUPTED':message.includes('disconnected')?'CAMERA_DISCONNECTED':null;
    if(code)report('ERROR',code);
  },
  onFrame:async frame=>{preview.report(frame);if(!active()||state.busy||state.pending||state.observation)return;
    const scope=parse(state.activity?.signScope),release=scope&&!scope.captureId&&frame.neutralFrames>=2;
    if(!frame.sign&&!release&&Date.now()-lastVisionAt<10000)return;
    const outputScope=fenceOutput();lastVisionAt=Date.now();
    state.observation=saveObservation(frame,scope,release,outputScope);
    try{await state.observation;}
    finally{if(outputScope.epoch===state.epoch){state.observation=null;pendingView();}}
  }});
async function saveObservation(frame,scope,release,outputScope){
  try{
    const request=frame.sign?{requestId:crypto.randomUUID(),expectedTurn:state.page.session.turnVersion,observationId:crypto.randomUUID(),
      sign:frame.sign.sign,mode:frame.sign.mode,revision:frame.sign.revision,round:frame.sign.round,captureId:frame.sign.captureId,
      observedAt:frame.observedAt,confidence:frame.sign.confidence,stabilityFrames:frame.sign.stabilityFrames}
      :{requestId:crypto.randomUUID(),expectedScene:state.activity?.sceneVersion??0,humanCount:frame.humanCount,emotion:frame.emotion??null,confidence:frame.confidence??null,
        observedAt:frame.observedAt,handPresent:frame.handPresent,neutralFrames:frame.neutralFrames,signContext:scope?.context??null};
    const receipt=await api(frame.sign?'sign':'vision',request);if(!current(outputScope))return;await acceptReceipt(receipt,outputScope);
    $('camera-delivery').textContent=frame.sign?'Recognised sign delivered. Lower your hand before another sign.':release?'Hand release recorded. You can now show a sign.':'Derived observation saved.';
  }
  catch(error){if(!current(outputScope))return;$('camera-delivery').textContent='Observation was not applied or delivery was interrupted. Lower your hand and try again, or continue by typing.';report('ERROR',error.status===409?'CAMERA_STALE_OR_SCOPE':'CAMERA_DELIVERY_INTERRUPTED');}
  finally{if(outputScope.epoch===state.epoch)await refresh().catch(errorNotice);}
}
$('entry-form').addEventListener('submit',async event=>{event.preventDefault();state.token=$('credential').value.trim();state.ending=false;state.epoch++;try{await refresh();storage.set('hri-v3-session',state.token);$('credential').value='';if(state.pending)await checkPending();}catch(error){errorNotice(error);}});
$('step-form').addEventListener('input',progress);
$('step-form').addEventListener('input',()=>privateStages.has(state.page.session.stage)&&storage.set(key('form.'+state.page.session.stage),JSON.stringify(Object.fromEntries(new FormData($('step-form'))))));
$('step-form').addEventListener('submit',async event=>{event.preventDefault();if($('continue').disabled)return;
  const stage=state.page.session.stage,epoch=state.epoch,formKey=key('form.'+stage);$('continue').disabled=true;
  try{if(stage==='INFORMATION')await api('consent',{version:state.page.informationVersion,finalEvaluation:$('consent').checked,compareFirst:$('compare-first').checked});else if(stage==='BRIEFING')await api('start',{});else await api('forms/'+state.page.formKind,Object.fromEntries(new FormData(event.target)));if(epoch!==state.epoch)return;storage.set(formKey,null);await refresh();notice();}
  catch(error){if(epoch===state.epoch)errorNotice(error);}
  finally{if(epoch===state.epoch)$('continue').disabled=false;}});
chat.addEventListener('valerian-send',()=>void sendText(chat.input.value).catch(errorNotice));chat.input.addEventListener('input',()=>storage.set(key('draft'),chat.input.value));
$('agent-help').addEventListener('click',()=>void sendText('Help me').catch(errorNotice));$('stop-game').addEventListener('click',()=>void sendText('Stop playing').catch(errorNotice));
$('check-pending').addEventListener('click',()=>void checkPending());$('retry-original').addEventListener('click',()=>{if(state.pending)void sendRequest(state.pending);});
$('discard-pending').addEventListener('click',async()=>{try{await api('turns/'+state.pending.requestId+'/cancel',{});setPending(null);await refresh();}catch(error){errorNotice(error);}});
$('entry-help').addEventListener('click',()=>$('help-dialog').showModal());
$('study-help').addEventListener('click',()=>{$('help-dialog').showModal();report('HELP','study');});
$('finish').addEventListener('click',()=>$('finish-dialog').showModal());$('keep-working').addEventListener('click',()=>$('finish-dialog').close());
$('finish-form').addEventListener('submit',async event=>{event.preventDefault();fenceOutput();state.ending=true;camera.stop();pendingView();try{await api('finish',{reason:$('finish-reason').value});setPending(null);$('finish-dialog').close();await refresh();}catch(error){state.ending=false;errorNotice(error);await refresh();}});
$('withdraw').addEventListener('click',()=>$('withdraw-dialog').showModal());$('stay').addEventListener('click',()=>$('withdraw-dialog').close());
$('confirm-withdraw').addEventListener('click',async()=>{fenceOutput();state.ending=true;camera.stop();pendingView();try{await api('withdraw',{});setPending(null);$('withdraw-dialog').close();await refresh();}catch(error){state.ending=false;errorNotice(error);await refresh();}});
$('exit').addEventListener('click',leave);$('finish-session').addEventListener('click',leave);$('start-camera').addEventListener('click',()=>void camera.start());$('stop-camera').addEventListener('click',()=>camera.stop());
window.addEventListener('online',()=>void state.outbox?.flush());
window.addEventListener('pagehide',()=>{fenceOutput();stopStream();camera.stop();globalThis.ValerianEmbodiment.settle();});
setInterval(()=>{if(active())void api('presence',{}).catch(errorNotice);},30000);
globalThis.ValerianEmbodiment.init({defaultMode:'robot',persist:false,rawDisplay:false,requireViewport:true});
state.token=storage.get('hri-v3-session');if(state.token)void refresh().then(()=>state.pending?checkPending():null).catch(errorNotice);
