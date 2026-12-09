import {StudyCamera} from './camera.js';
const $=id=>document.getElementById(id);
const interactive=new Set(['COORDINATION','REVISION','TRIAL']);
const assessmentStages=new Set(['ASSESSMENT','POST']);
const closed=new Set(['WITHDRAWN','REVOKED','REPLACED','COMPLETE']);
// Finish can deliver the next page before an older conversation refresh returns.
let pageEpoch=0;
const state={token:null,page:null,pending:null,busy:false,admitted:false,activeRefreshEpoch:null,again:false,stage:null,events:new Set(),displayed:new Set(),stream:null,cursor:null};
function notice(text='') { $('notice').textContent=text; $('notice').hidden=!text; }
function problem(error) { return !navigator.onLine?'You are offline. Your draft is saved in this tab.':error.status?error.message:'Connection lost. Your draft is saved. Check the saved result before sending again.'; }
function local(key,value) {
  try { if (arguments.length===1) return sessionStorage.getItem(key); if(value===null)sessionStorage.removeItem(key); else sessionStorage.setItem(key,value); }
  catch { notice('Your browser cannot preserve local drafts. Keep this page open while you work.'); }
  return null;
}
function key(suffix) { return `hri.${state.page?.session.id}.${suffix}`; }
function pending(value) { state.pending=value;state.receipt=null;state.unknown=false;local(key('pending'),value?JSON.stringify(value):null); }
function parse(value,fallback=null) { try{return JSON.parse(value)??fallback;}catch{return fallback;} }
function node(tag,text,className) { const result=document.createElement(tag); if(text!==undefined)result.textContent=text; if(className)result.className=className; return result; }
async function api(path,body,options={}) {
  const token=state.token;
  const response=await fetch('/api/study/'+path,{method:body===undefined?'GET':'POST',headers:{'X-Prometheus-Study-Token':token,'Content-Type':'application/json'},
    body:body===undefined?undefined:JSON.stringify(body),signal:options.signal??AbortSignal.timeout(40000),cache:'no-store'});
  if(response.status===401 && token && state.token===token) {
    const previous=parse(local('hri.active'));
    const id=state.page?.session.id??(previous?.token===token?previous.id:null);
    state.token=null;local('hri.token',null);
    if(id){
      try { for(const k of Object.keys(sessionStorage))if(k.startsWith('hri.'+id+'.'))sessionStorage.removeItem(k); } catch {}
      local('hri.active',null);local('hri.expired','1');
      stopStream();location.replace(location.pathname);
    }else notice('This invitation is invalid. Check your access code and try again.');
  }
  if(!response.ok) { const detail=[409,429].includes(response.status)?await response.json().catch(()=>({})):{};const error=new Error(response.status===401?'This invitation is invalid. Reopen the session with your invitation.'
    :response.status===429?(detail.message??'The service is busy. Your text is saved; check the submission status.')
    :response.status===409?(detail.message??'The session has changed. Check its status before continuing.')
    :response.status>=500?'The service could not confirm the result. Your text is saved; check its status.'
    :'The request could not be accepted. Check your input and session status.'); error.status=response.status;error.code=detail.code; throw error; }
  return response.status===204?null:response.json();
}
function telemetry(type,code='') { if(state.page&&!closed.has(state.page.session.stage))void api('client-events',{id:crypto.randomUUID(),type,clientTime:new Date().toISOString(),code}).catch(()=>{}); }
function stopStream() { state.stream?.abort(); state.stream=null; }
async function renewPresence(){
  if(!interactive.has(state.page?.session.stage)||!navigator.onLine||state.limitReached)return;
  const attempt=state.page.session.id,valid=()=>state.page?.session.id===attempt&&interactive.has(state.page.session.stage);
  try{await api('presence',{});if(!valid())return;state.admitted=true;if(state.capacityBlocked){notice();state.capacityBlocked=false;}}
  catch(error){if(!valid())return;state.admitted=false;state.capacityBlocked=error.status===429;notice(state.capacityBlocked?'All study places are occupied. Your saved work and assignment are unchanged. We will check again shortly; you can still finish or withdraw.':problem(error));}
  renderPending();
}
async function stream() {
  if(state.stream||!interactive.has(state.page?.session.stage))return;
  const controller=new AbortController(); state.stream=controller;
  try {
    const headers={'X-Prometheus-Study-Token':state.token}; if(state.cursor)headers['Last-Event-ID']=state.cursor;
    const response=await fetch('/api/study/stream',{headers,signal:controller.signal,cache:'no-store'});
    if(!response.ok||!response.body)throw new Error('Stream unavailable');
    $('connection').textContent='Connected'; if(state.wasOffline){state.wasOffline=false;notice();} const reader=response.body.getReader(),decoder=new TextDecoder(); let buffer='';
    while(!controller.signal.aborted) {
      const {done,value}=await reader.read(); if(done)break;
      buffer+=decoder.decode(value,{stream:true}); buffer=buffer.replaceAll('\r\n','\n');
      let end; while((end=buffer.indexOf('\n\n'))>=0) {
        const block=buffer.slice(0,end); buffer=buffer.slice(end+2);
        if(block.split('\n').some(line=>line.startsWith('data:'))) {
          const id=block.split('\n').find(line=>line.startsWith('id:'))?.slice(3).trim(); if(id)state.cursor=id;
          void refresh(); // Fetch canonical saved events; never render a speculative stream payload.
        }
      }
    }
    if(!controller.signal.aborted)throw new Error('Stream disconnected');
  } catch(error) {
    if(!controller.signal.aborted) { $('connection').textContent='Reconnecting…'; telemetry('DISCONNECT','stream'); }
  } finally {
    if(state.stream===controller)state.stream=null;
    if(!controller.signal.aborted&&interactive.has(state.page?.session.stage))setTimeout(()=>{void refresh();void stream();},2000);
  }
}
function numberedGuide(session){return session?.materialsVersion==='hri-cockpit-v1';}
function workflowFigure(guide) {
  const figure = node('figure', undefined, 'workflow');
  const caption = node('figcaption');
  caption.append(node('strong', guide.title), node('p', guide.introduction));
  const steps = node('ol');
  for (const step of guide.steps) {
    const item = node('li');
    item.append(node('strong', step.label), node('span', step.prompt));
    steps.append(item);
  }
  const paths = node('div', undefined, 'workflow-paths');
  for (const [from, to, label] of [[3, numberedGuide(state.page?.session)?2:1, guide.clarify], [4, 2, guide.improve]]) {
    const path = node('span');
    const arrow = node('b', '↶');
    arrow.setAttribute('aria-hidden', 'true');
    path.append(arrow, document.createTextNode(guide.steps[from].label + ' → ' + guide.steps[to].label + ' · ' + label));
    paths.append(path);
  }
  figure.append(caption, steps, paths);
  return figure;
}
function renderWorkflow(page) {
  const {workflow, session} = page;
  const redesigned=numberedGuide(session);
  const cockpit=redesigned && interactive.has(session.stage);
  document.body.classList.toggle('guided-session',cockpit);
  $('numbered-guide').hidden=!cockpit;
  document.body.classList.toggle('workflow-session',cockpit&&session.workflowCondition==='MAP');
  if(!cockpit||session.workflowCondition!=='MAP'){state.inspectedStage=null;$('robot-workflow').hidden=true;$('workflow-state').hidden=true;$('workflow-explanation').hidden=true;}
  $('robot-heading').textContent=redesigned?'Robot assistant':'Conversation';
  $('robot-assistant').setAttribute('aria-label',$('robot-heading').textContent);
  $('composer').querySelector('label').textContent=redesigned?'Message to the robot':'Your message';
  $('prediction-form').querySelector('label').textContent=redesigned?'Private prediction · What do you expect the robot to do next?':'Before you accept this proposal, what do you expect the assistant to do next?';
  $('finish').textContent=redesigned?'Finish interaction and go to study questions':'Finish interaction';
  if(cockpit){
    $('guide-prediction').append($('prediction-form'));
    $('agreement-details').open=false;
    $('camera-panel').before($('sign-panel'),$('scene-panel'));
    $('interaction').prepend($('robot-assistant'));
    renderGuideList($('guide-list'),page.guide);
  } else {
    $('study-instructions').before($('finish'));
    $('pending-panel').before($('prediction-form'));
    $('camera-shield').before($('scene-panel'),$('sign-panel'));
    $('robot-assistant').before($('interaction').querySelector('aside'));
    $('stop-activity').hidden=true;
  }
  $('prep-guide').hidden=!(redesigned && session.stage==='PRIVATE');
  if(!$('prep-guide').hidden) renderGuideList($('prep-guide'),page.guide);

  const before = session.stage === 'INFORMATION' && !!workflow;
  const humanSummary = before && session.mode !== 'SYNTHETIC';
  $('workflow-intro').hidden = !before;
  $('workflow-intro').replaceChildren(...(before ? [workflowFigure(workflow)] : []));
  $('participation-summary').hidden = !humanSummary;
  $('information').hidden = humanSummary;
  if (humanSummary) {
    $('participation-about').textContent = workflow.about;
    $('participation-recording').textContent = workflow.recording;
    $('full-information').textContent = page.information;
  }
  const inConversation = !!workflow && interactive.has(session.stage);
  if (inConversation) {
    $('finish-ready').textContent = 'The activity has ended. You can share what worked or what you would change in the chat. When you are ready, continue to the questionnaire.';
  }
  $('workflow-reference').hidden = !inConversation;
  $('workflow-reminder').replaceChildren(...(inConversation ? [workflowFigure(workflow)] : []));
}
function renderGuideList(list,steps){
  list.replaceChildren(...(steps??[]).map(step=>{
    const item=node('li'),details=node('details');
    details.append(node('summary',step.label),node('p',step.prompt));item.append(details);return item;
  }));
}
function renderPreparation(page) {
  const stage=page.session.stage;
  $('step-heading').textContent=({INFORMATION:'Before you begin',PRE:'A little background',INTENTION:'Your initial intention',PRIVATE:'Your private choices',ASSESSMENT:'Your interaction is saved',POST:'Your experience'})[stage]??'Preparation';
  $('information').textContent=stage==='INFORMATION'?page.information:stage==='PRE'?'Please answer about your own experience. You can write “prefer not to say” for the first three questions.':stage==='PRIVATE'?'These answers are saved for the study and are not shown to the assistant. During the conversation, explain any preferences you want it to follow. If you are playing the guessing game, keep the object secret.':assessmentStages.has(stage)
    ?'Your answers are private and lock when submitted. You may review the saved conversation and terms below. Use “I don’t know” or “Not applicable” when needed.':'Describe your idea for the assigned fictional activity. This answer is private. You will explain your idea to the assistant in the conversation.';
  if (stage === 'POST' && page.workflow) {
    $('information').textContent = 'Think back on what worked and what you would change. Your answers are private. Submit this questionnaire to complete the study.';
  }
  $('helper-information').hidden = !page.camera || page.session.scenario !== 'context' || !['INFORMATION', 'PRIVATE'].includes(stage);
  $('preparation-task').textContent=page.task??''; $('preparation-task').hidden=!page.task;
  $('fields').replaceChildren(); const saved=parse(local(key('form.'+stage)),{});
  if(stage==='INFORMATION') {
    const label=node('label'); const input=node('input'); input.type='checkbox';input.id='consent-check';input.required=true;
    label.append(input,node('span',page.session.mode==='SYNTHETIC'?'I understand that this is a synthetic test and will use invented information.':'I have read the participant information and agree to participate.'));$('fields').append(label);
    $('continue').textContent=page.session.mode==='SYNTHETIC'?'Continue with synthetic test':'Agree and continue';
  } else {
    let section;
    for(const item of page.fields) {
      if(item.section&&item.section!==section){section=item.section;$('fields').append(node('h3',section));}
      const wrapper=node('div'),label=node('label',item.prompt); const field=node(['rating7','choice'].includes(item.kind)?'select':'textarea');
      field.id='field-'+item.id; field.name=item.id;field.required=['rating7','choice'].includes(item.kind)||!item.optional;label.htmlFor=field.id;
      if(['rating7','choice'].includes(item.kind)) {
        const empty=node('option','Choose a response');empty.value='';field.append(empty);
        const values=item.kind==='choice'?item.choices:['1','2','3','4','5','6','7',...(item.optional?['UNSURE','SKIP','NOT_APPLICABLE']:[])];
        const labels={READY:'Ready',NOT_READY:'Not ready',UNRESOLVED:'Unresolved',UNSURE:'Unsure',SKIP:'Prefer not to answer',NOT_APPLICABLE:'Not applicable',HEALTHCARE_PRACTITIONER:'Healthcare practitioner',HEALTHCARE_STUDENT:'Healthcare student',OTHER_STUDENT:'Student in another field',OTHER:'Another background'};
        for(const value of values){const option=node('option',labels[value]??value);option.value=value;field.append(option);}
      }else {field.maxLength=2000;field.rows=3;}
      field.value=saved[item.id]??'';field.addEventListener('input',()=>local(key('form.'+stage),JSON.stringify(Object.fromEntries(new FormData($('step-form'))))));
      wrapper.append(label,field);
      if(item.optional&&item.kind==='text')wrapper.append(node('p','Optional. Leave blank if you have nothing to add.','hint'));
      if(stage==='ASSESSMENT'&&item.kind==='text'){
        const choices=node('div',undefined,'tools');for(const text of ["I don't know.",'Not applicable.']){const button=node('button',text,'secondary');button.type='button';button.addEventListener('click',()=>{field.value=text;field.dispatchEvent(new Event('input'));});choices.append(button);}wrapper.append(choices);
      }
      $('fields').append(wrapper);
    }
    $('continue').textContent=stage==='PRIVATE'?'Begin conversation':stage==='ASSESSMENT'?'Save readiness and freeze configuration':stage==='POST'?'Submit questionnaire and finish':'Save and continue';
  }
}
function renderPage(page) {
  state.clock={server:Date.parse(page.serverTime),local:performance.now()};
  const previous=state.stage;state.page=page;const session=page.session;state.stage=session.stage;
  if(session.workflowCondition==='MAP')void flushNavigation();
  const complete=session.stage==='COMPLETE';
  $('entry').hidden=true;$('session-exit').hidden=false;$('workspace').hidden=complete;$('completion').hidden=!complete;
  if(complete && previous!==session.stage){notice();$('completion-title').focus();}
  $('mode').textContent=session.mode==='SYNTHETIC'?'Synthetic test session':session.mode==='PILOT'?'Pilot session':'Study session';
  $('heading').textContent=page.title;$('heading').dataset.session=session.id;
  $('progress').textContent=interactive.has(session.stage)?'Conversation · Review and coordinate the activity in your own words.'
    :assessmentStages.has(session.stage)?'Assessment · Task interaction has ended.':closed.has(session.stage)?'Session closed':'Preparation · Your progress is saved after each step.';
  $('preparation').hidden=!['INFORMATION','PRE','INTENTION','PRIVATE','ASSESSMENT','POST'].includes(session.stage);
  $('interaction').hidden=!interactive.has(session.stage)&&!assessmentStages.has(session.stage);$('terminal').hidden=!closed.has(session.stage)||complete;
  $('composer').hidden=!interactive.has(session.stage);$('finish').hidden=!interactive.has(session.stage);
  $('withdraw').hidden=closed.has(session.stage);
  if(previous!==session.stage)renderWorkflow(page);
  if(!$('preparation').hidden&&previous!==session.stage)renderPreparation(page);
  if(interactive.has(session.stage)||assessmentStages.has(session.stage)) { $('task-title').textContent=page.title;$('task-card').textContent=page.task;if(interactive.has(session.stage))void stream();else stopStream(); }
  else stopStream();
  if(previous!==session.stage){state.admitted=false;if(interactive.has(session.stage))void renewPresence();}
  if(assessmentStages.has(session.stage)){
    $('connection').textContent='Saved conversation';
    if(state.pending)pending(null);
    for(const id of ['prediction-form','pending-panel','scene-panel','sign-panel','game-progress','study-instructions','finish-ready','finish-next'])$(id).hidden=true;
    if(previous!==session.stage)$('step-heading').focus();
  }
  $('camera-panel').hidden=!page.camera||!interactive.has(session.stage);
  if(page.camera&&interactive.has(session.stage)&&state.cameraAttempt!==session.id){state.cameraAttempt=session.id;void camera.start();}
  else if(!interactive.has(session.stage)&&(camera.running||camera.starting)){camera.stop('Camera off. Your interaction has ended.');}
  shield();
  if(!$('terminal').hidden) {
    $('terminal-title').textContent=session.stage==='WITHDRAWN'?'You have withdrawn':'This session is closed';
    $('terminal-copy').textContent=session.stage==='WITHDRAWN'?'Further interaction has stopped. The session is recorded as withdrawn.':'Your saved record is retained. Further task messages are unavailable in this session.';
    $('receipt').textContent='Session receipt: '+session.id;
  }
  if(previous!==session.stage && previous!=null && session.stage!=='INFORMATION'){window.scrollTo(0,0);telemetry('STAGE_VIEW',session.stage);}
}
function renderAgreement(conversation) {
  state.accepted=conversation.agreement;state.proposal=conversation.draft;
  state.hasDraft=!!conversation.draft;state.phase=conversation.phase;
  const phase={CONVERSATION:'Exploring an activity',COORDINATION:'Clarifying the activity',PREPARATION:'Checking agreed conditions',READY:'Proposal ready for review',EXECUTION:'Activity running',PAUSED:'Activity paused',REFLECTION:'Activity ended',UNCERTAIN:'Activity needs review',FINISHING:'Activity finishing'};
  $('activity-status').textContent=phase[conversation.phase]??'Preparing';
  const ended=conversation.phase==='REFLECTION'&&interactive.has(state.stage);
  $('finish-ready').hidden=!ended;$('finish-next').hidden=!ended;
  const signature=JSON.stringify([conversation.draft,conversation.agreement]);if(signature===state.agreementSignature)return;
  state.agreementSignature=signature;$('agreement').replaceChildren();
  for(const [label,agreement] of [['Saved proposal',conversation.draft],['Accepted terms',conversation.agreement]]) {
    if(!agreement)continue;$('agreement').append(node('h3',label));const list=node('dl');
    for(const [term,value] of [['Goal',agreement.goal],['Your role',agreement.humanRole],['Assistant’s role',agreement.agentRole],['Success criterion',agreement.success],['Maximum assistant contributions',agreement.dialogueLimit]]) {
      if(agreement.activity&&term==='Maximum assistant contributions')continue;
      list.append(node('dt',term),node('dd',String(value??'Not yet specified')));
    }
    if(agreement.questions?.length)list.append(node('dt','Still to clarify'),node('dd',agreement.questions.join(' ')));
    if(agreement.activity?.kind==='GUESSING') {
      list.append(node('dt','Game roles'),node('dd','You keep the secret and answer; the assistant asks and guesses.'),
        node('dt','Question limit'),node('dd',`${agreement.activity.questionLimit} total questions, including guesses. Already asked questions remain spent after revision.`),
        node('dt','Allowed answers'),node('dd',agreement.activity.answers.join(', ')),
        node('dt','Ending'),node('dd','Your confirmation of a specific guess means reported success. Budget exhaustion is a separate result.'));
    }
    if(agreement.activity?.kind==='CONTEXT_CHECKIN') {
      for(const [term,value] of [['Check-in question',agreement.activity.question],['If yes',agreement.activity.yesReply],['If no',agreement.activity.noReply],
        ['Scene rules','A fresh one-person scene starts the question after acceptance. Two or more postpone it. Resume with one visible person continues it. Departure ends an ongoing encounter; return does not restart it. Unknown means wait.']])
        list.append(node('dt',term),node('dd',value));
    }
    if(agreement.activity?.kind==='SIGN_ANSWERS') {
      const task=agreement.activity;
      for(const [term,value] of [['Yes sign',task.yesSign.replaceAll('_',' ').toLowerCase()],['No sign',task.noSign.replaceAll('_',' ').toLowerCase()],
        ['Wait and resume','Open palm pauses the current question. Type Resume to continue it with the accepted sign meanings. Changing the meanings requires a revised proposal and your acceptance.'],['Demonstrations',task.demonstrate?'All three signs before acceptance':'Not required'],
        ['Questions in order',task.questions.map((q,i)=>`${i+1}. ${q}`).join(' ')]] )list.append(node('dt',term),node('dd',value));
    }
    $('agreement').append(list);
  }
  if(!conversation.draft&&!conversation.agreement)$('agreement').append(node('p','No activity has been agreed yet.','hint'));
}
function renderActivity(activity) {
  state.activity=activity;
  const predictionKey=key('prediction.'+activity.revision);
  if(state.predictionKey!==predictionKey){state.predictionKey=predictionKey;$('prediction').value=local(predictionKey)??'';}
  $('prediction-form').hidden=!interactive.has(state.stage)||!activity.predictionRequired||activity.predictionSaved;
  const game=parse(activity.game);$('game-progress').hidden=!game;
  $('game-progress').textContent=game?`Questions and guesses spent: ${game.questions}. ${game.outcome?'Recorded result: '+game.outcome.replaceAll('_',' ').toLowerCase():game.pending?'Pending: '+game.pending.words:''}`:'';
  $('scene-panel').hidden=!interactive.has(state.stage)||state.page.session.scenario!=='context';
  const scene=parse(activity.scene),checkin=parse(activity.context);
  const count=scene?.humanCount;$('scene-status').textContent=(count==null?'Scene unknown':count===0?'Nobody visible':count===1?'One person visible':`${count} people visible`)+(activity.sceneApplied?'':' · change awaiting processing');
  $('checkin-progress').textContent=checkin?`Check-in: ${checkin.status.toLowerCase().replaceAll('_',' ')}. ${checkin.outcome?'Recorded result: '+checkin.outcome.toLowerCase().replaceAll('_',' '):''}`:'';
  if(state.page.camera){
    $('scene-title').textContent='Camera scene';$('scene-explanation').textContent='The camera records the number of people as your helper enters and leaves. If the count is unknown, wait for a new reading.';
    $('sign-title').textContent='Camera hand signs';$('sign-explanation').textContent='Show the agreed sign to the camera. Lower your hand between signs and questions. A demonstration is not acceptance. Open palm pauses without answering. Type Resume to continue the same question. Sign meanings change only after you accept a revised proposal.';
  }
  $('scene-probe').hidden=!!state.page.camera;
  document.querySelectorAll('[data-scene],[data-sign]').forEach(button=>button.hidden=!!state.page.camera);
  const step=activity.sceneProbeStep,script=activity.sceneProbe??[],required=['WAITING_FOR_ONE','WAITING_FOR_ANSWER','POSTPONED'][step];
  state.canProbe=step<script.length&&checkin?.status===required&&!state.hasDraft;
  $('scene-probe').textContent=step<script.length?`Next planned scene: ${script[step]===1?'one person':'two people'}`:'Planned scene sequence complete';
  $('scene-probe').disabled=(!state.admitted||state.limitReached)||!state.canProbe||state.pending?.kind==='scene';
  $('sign-panel').hidden=!interactive.has(state.stage)||state.page.session.scenario!=='signs';
  state.signScope=parse(activity.signScope);const signs=parse(activity.signs);
  if(activity.guideProgress){
    renderCurrentInstruction(activity,signs,checkin);
    renderRobotWorkflow();
    requestAnimationFrame(()=>{if(!readingEarlier)log.scrollTop=log.scrollHeight;});
  }
  else renderStudySteps(activity,signs);
  $('sign-status').textContent=state.signScope?.mode==='DEMONSTRATE'?'Still to demonstrate: '+state.signScope.remaining.map(s=>s.toLowerCase().replaceAll('_',' ')).join(', ')+'. Lower your hand between signs.':state.hasDraft?'Review and accept the proposal after completing its preparation.':signs?.pending?`Pending question: ${signs.pending.words}`:'No sign answer is currently expected.';
  $('sign-progress').textContent=signs?`${signs.answers.length} answer(s) recorded. ${signs.status==='WAITING'?'Waiting: the current question is still unanswered.':signs.outcome?'Recorded result: '+signs.outcome.toLowerCase().replaceAll('_',' '):''}`:'';
  signButtons();
}
const stageExplanations={
  Explore:'Ask what the robot can do or describe an idea.',
  Develop:'Explain the goal, roles and rules in your own words.',
  Agree:'Review a proposal and decide whether to accept it. During play you can discuss a change.',
  Try:'Use the rules you have accepted. You can pause or discuss a change while a question is open.',
  Reflect:'Discuss what happened and what you would change next time.'
};
const navigationInFlight=new Set();
async function flushNavigation(){
  if(state.page?.session.workflowCondition!=='MAP'||!navigator.onLine)return;
  const queueKey=key('map-observations');
  if(navigationInFlight.has(queueKey))return;
  navigationInFlight.add(queueKey);
  try {
    while(key('map-observations')===queueKey){
      const event=parse(local(queueKey),[])[0];
      if(!event)break;
      await api('navigation',event);
      local(queueKey,JSON.stringify(parse(local(queueKey),[]).filter(item=>item.id!==event.id)));
    }
  } catch { /* Retain the original timestamp and ID for refresh or reconnect. */ }
  finally {navigationInFlight.delete(queueKey);}
}
function observeNavigation(type,inspectedStage=null){
  const activity=state.activity, session=state.page?.session;
  if(session?.workflowCondition!=='MAP'||!interactive.has(session.stage)||!activity?.workflow||state.shielded||activity.workflow.status==='PRIVATE')return null;
  const task=parse(activity.signs)??parse(activity.game)??parse(activity.context);
  const event={id:crypto.randomUUID(),type,clientTime:new Date().toISOString(),stage:activity.workflow.stage,
    inspectedStage,turn:session.turnVersion,revision:Number(activity.revision),questionId:task?.pending?.id??null};
  const queueKey=key('map-observations');
  local(queueKey,JSON.stringify([...parse(local(queueKey),[]),event]));
  void flushNavigation();
  return event.id;
}
function reportVisibleMap(){
  if(document.visibilityState!=='visible'||$('robot-workflow').hidden||local(key('map-displayed')))return;
  const rect=$('robot-workflow').getBoundingClientRect();
  if(rect.height>0 && rect.width>0 && rect.top<innerHeight && rect.bottom>0 && rect.left<innerWidth && rect.right>0){
    if(observeNavigation('DISPLAY'))local(key('map-displayed'),'1');
  }
}
new IntersectionObserver(reportVisibleMap).observe($('robot-workflow'));
document.addEventListener('visibilitychange',reportVisibleMap);
function renderRobotWorkflow(){
  const workflow=state.activity?.workflow;
  const show=state.page?.session.workflowCondition==='MAP' && interactive.has(state.stage) && !!workflow;
  const privateScene=state.shielded || workflow?.status==='PRIVATE';
  $('robot-workflow').hidden=!show||privateScene;
  $('workflow-state').hidden=!show||privateScene;
  if(show&&!privateScene)reportVisibleMap();
  if(!show||privateScene)state.inspectedStage=null;
  const detail=$('workflow-explanation');
  detail.hidden=!show||privateScene||!state.inspectedStage;
  detail.textContent=detail.hidden?'':stageExplanations[state.inspectedStage];
  for(const button of $('robot-workflow').children){
    const current=show&&!privateScene&&button.dataset.stage===workflow.stage;
    if(current)button.setAttribute('aria-current','step');else button.removeAttribute('aria-current');
    button.setAttribute('aria-expanded',String(!detail.hidden&&button.dataset.stage===state.inspectedStage));
  }
  const fact=show&&!privateScene?workflow.fact:'';
  if($('workflow-fact').textContent!==fact)$('workflow-fact').textContent=fact;
  const change=$('workflow-change');
  change.hidden=!show||privateScene||!workflow.discussChange||state.limitReached;
  const drafting=!!local(key('change-draft'));
  change.textContent=drafting?'Cancel change request':'Discuss a change';
  $('message').placeholder=show&&drafting&&!privateScene?'What would you like to change?':'';
}
$('robot-workflow').addEventListener('click',event=>{
  const stage=event.target.closest('button')?.dataset.stage;
  if(!stage||!stageExplanations[stage]||state.shielded)return;
  state.inspectedStage=stage===state.inspectedStage?null:stage;
  if(state.inspectedStage)observeNavigation('INSPECT',stage);
  renderRobotWorkflow();
});
$('workflow-change').addEventListener('click',()=>{
  if(!state.activity?.workflow?.discussChange||state.shielded)return;
  const cancelling=!!local(key('change-draft'));
  const id=observeNavigation(cancelling?'CANCEL':'DISCUSS');
  local(key('change-draft'),cancelling?null:id);
  state.inspectedStage=null;renderRobotWorkflow();$('message').focus();
});
function renderCurrentInstruction(activity,signs,context) {
  const guide=state.page.guide, progress=activity.guideProgress, scenario=state.page.session.scenario;
  const ended=state.phase==='REFLECTION'||!!signs?.outcome||!!context?.outcome||!!parse(activity.game)?.outcome;
  let index=state.hasDraft||$('messages').querySelector('.message.user')?1:0, action=index===0?guide[0].prompt:'';
  if(ended){index=4;action='Reflect on what happened. When ready, finish the interaction and answer the study questions.';}
  else if(progress.assignedAccepted || progress.wordingNeedsReview){index=4;action=guide[index].label;}
  else if(state.accepted){
    index=2;
    if(scenario==='signs' && signs?.answers?.length===1){
      if(progress.resumed || state.hasDraft) index=3;
      else action=progress.paused?'Lower your hand and type Resume. Leave question two unanswered.':'Before answering question two, show an open palm to pause.';
    } else if(scenario==='signs' && signs?.answers?.length>1){index=4;action='Continue with the current sign meanings. You can reflect on the missed change.';}
    else if((scenario==='context' && progress.helperReturned) || (scenario==='guess' && progress.resumed) || state.hasDraft)index=3;
    else if(scenario==='context' && parse(activity.scene)?.humanCount>=2) action='Have your helper leave while you stay in view. Keep the question paused.';
    else if(scenario==='context' && !context?.pending)action='Wait for the first question with only you in view.';
    else if(scenario==='guess' && progress.paused)action='Explicitly resume the game before answering.';
  }
  if(index===3 && scenario==='guess' && activity.revisionInstruction) action=activity.revisionInstruction;
  if(state.hasDraft){
    const missing=state.signScope?.remaining;
    if(missing?.length) action='Lower your hand, then demonstrate '+missing.map(s=>s.toLowerCase().replaceAll('_',' ')).join(', ')+'.';
    else if(activity.predictionRequired) action=activity.predictionSaved?'Your prediction is saved. Tell the robot if you accept the saved proposal.':'Review the proposal and save your private prediction below.';
  }
  $('guide-position').textContent='Step '+(index+1)+' of 5';
  $('guide-action').textContent=action||guide[index].label+' '+guide[index].prompt;
  Array.from($('guide-list').children).forEach((item,i)=>{if(i===index)item.setAttribute('aria-current','step');else item.removeAttribute('aria-current');});
  $('stop-activity').hidden=ended||!state.accepted;
  $('study-instructions').hidden=true;$('sign-question-steps').hidden=true;
  state.revisionCue=index===3 && !state.hasDraft && !ended;
  recordVisibleCue();
}
function recordVisibleCue(){
  const box=$('guide-action').getBoundingClientRect();
  if(state.revisionCue && interactive.has(state.stage) && box.height>0 && box.top>=0 && box.bottom<=innerHeight &&
      document.visibilityState==='visible' && !local(key('cue-revision')) && !state.sendingCue){
    state.sendingCue=true;
    const cueKey=key('cue-revision');
    const id=local(cueKey+'.id')||crypto.randomUUID();local(cueKey+'.id',id);
    const time=local(cueKey+'.time')||new Date().toISOString();local(cueKey+'.time',time);
    api('client-events',{id,type:'GUIDE_CUE',clientTime:time,code:'revision'}).then(()=>local(cueKey,'1')).catch(()=>{}).finally(()=>state.sendingCue=false);
  }
}
new IntersectionObserver(recordVisibleCue,{threshold:1}).observe($('guide-action'));
function renderStudySteps(activity,signs) {
  const cameraSigns=state.page.camera && state.page.session.scenario==='signs';
  const showSteps=interactive.has(state.stage) && !!activity.revisionInstruction;
  const atSecondQuestion=showSteps && cameraSigns && !!signs?.pending && signs.answers.length===1 && !state.hasDraft;
  const inline=$('sign-question-steps'), sidebar=$('study-step-details');
  const probe=$('probe-card'), revision=$('revision-card');
  const location=atSecondQuestion?inline:sidebar;
  const [first,last]=cameraSigns?[probe,revision]:[revision,probe];
  if(location.lastElementChild!==last)location.append(first,last);
  if(probe.textContent!==(activity.probeInstruction??''))probe.textContent=activity.probeInstruction??'';
  if(revision.textContent!==(activity.revisionInstruction??''))revision.textContent=activity.revisionInstruction??'';
  inline.hidden=!atSecondQuestion;
  $('study-instructions').hidden=!showSteps || atSecondQuestion;
}
function signButtons(){document.querySelectorAll('[data-sign]').forEach(button=>button.disabled=(!state.admitted||state.limitReached)||!!state.pending||state.busy||!state.signScope
  ||(state.signScope.mode==='DEMONSTRATE'?!state.signScope.remaining.includes(button.dataset.sign):state.phase!=='EXECUTION'));}
function renderEvents(events) {
  const follow=$('messages').scrollTop+$('messages').clientHeight >= $('messages').scrollHeight-60 || state.events.size===0;
  let appended=false;
  for(const event of events) {
    if(!['obs.user_utterance','resp.behaviour_plan'].includes(event.type))continue;
    const assistant=event.type==='resp.behaviour_plan'; const text=assistant?(parse(event.payload,{})?.speech??'No text response.'):event.payload;
    // A scene command creates a local release barrier before its HTTP request.
    // Old responses arriving during that request wait for the scoped projection.
    if(assistant&&(state.pending?.kind==='scene'||state.cameraBarrier)&&!state.events.has(event.id))continue;
    if(!state.events.has(event.id)) {
      const message=node('div',undefined,'message'+(assistant?'':' user'));message.dataset.eventId=event.id;
      message.append(node('span',assistant?'Assistant':'You','speaker'),node('p',text));$('messages').append(message);state.events.add(event.id);
      appended=true;
    }
    if(assistant&&!state.displayed.has(event.id)&&interactive.has(state.page.session.stage)&&document.visibilityState==='visible'&&!state.shielded) {
      state.displayed.add(event.id);void api('display',{eventId:event.id,clientTime:new Date().toISOString(),disposition:event.withheld?'WITHHELD':'DISPLAY'}).catch(()=>state.displayed.delete(event.id));
    }
  }
  if(appended && (follow||!readingEarlier||state.followSubmission)){
    $('messages').scrollTop=$('messages').scrollHeight;
    readingEarlier=false;state.followSubmission=false;
  }
}
// Preserve the latest visible reply when a laptop resizes or the private form opens.
let readingEarlier=false;
const log=$('messages');
for(const event of ['wheel','touchmove','pointerdown','keydown']){
  log.addEventListener(event,()=>{readingEarlier=true;},{passive:true});
}
log.addEventListener('scroll',()=>{if(log.scrollHeight-log.scrollTop-log.clientHeight<4)readingEarlier=false;});
new ResizeObserver(()=>{if(!readingEarlier)log.scrollTop=log.scrollHeight;}).observe(log);
function renderPending(receipt=state.receipt,unknown=state.unknown) {
  state.receipt=receipt;state.unknown=unknown;
  $('pending-panel').hidden=!state.pending||!interactive.has(state.stage);$('send').disabled=state.busy||!!state.pending||!state.admitted||state.limitReached||state.submittingDraft||(state.page?.camera&&(!state.cameraReady||!state.lastVision||Date.parse(observationTime())-Date.parse(state.lastVision.observedAt)>15000));
  document.querySelectorAll('[data-scene]').forEach(button=>button.disabled=(!state.admitted||state.limitReached)||state.pending?.kind==='scene');
  $('scene-probe').disabled=(!state.admitted||state.limitReached)||!state.canProbe||state.pending?.kind==='scene';
  signButtons();
  if(state.limitReached && document.body.classList.contains('guided-session'))$('guide-overview').after($('finish'));
  $('stop-activity').disabled=state.busy||!!state.pending||!state.admitted||state.limitReached;
  if(!state.pending)return;
  $('pending-text').textContent=state.pending.text;
  $('pending-status').textContent=receipt?.status==='UNCERTAIN'?'The result is uncertain. Check the saved conversation, then discard this submission to continue.'
    :unknown&&state.pending.kind==='sign'?'No saved sign result was found. Discard this pending observation, lower your hand, then show a fresh sign.':unknown?'No saved result was found. Your text is preserved; you can explicitly send the same submission again.':'Your message is pending. We are checking for its saved result.';
  $('retry').hidden=!unknown || state.pending.kind==='sign';$('cancel').disabled=false;
}
function reconcile(receipt) {
  if(!state.pending||receipt.requestId!==state.pending.requestId)return;
  if(receipt.status==='COMMITTED'||receipt.status==='REJECTED') {
    if(receipt.status==='COMMITTED'){state.page.session.turnVersion=receipt.committedTurn;local(key('recovery'),null);notice();}
    if(receipt.status==='COMMITTED'&&$('message').value===state.pending.text) { $('message').value='';local(key('draft'),'');local(key('change-draft'),null); }
    if(receipt.status==='REJECTED')notice('The pending submission was not applied. Your draft is preserved.');
    if(state.pending.kind==='scene')state.again=true;
    pending(null);
  }
  renderPending(receipt);
}
async function refresh() {
  const epoch=pageEpoch,token=state.token,current=()=>pageEpoch===epoch&&state.token===token;
  if(!token)return;
  if(state.activeRefreshEpoch===epoch){state.again=true;return;}
  state.activeRefreshEpoch=epoch;state.again=false;
  try {
    const page=await api('page');if(!current())return;
    const changed=state.page?.session.id!==page.session.id;
    if(changed) {
      state.stage=null;state.activity=null;state.inspectedStage=null;state.limitReached=false;state.lastVision=null;state.cameraRequest=null;state.agreementSignature=null;state.events.clear();state.displayed.clear();state.cursor=null;$('messages').replaceChildren();state.page=page;
      $('credential').value='';
      local('hri.active',JSON.stringify({id:page.session.id,token:state.token}));
      state.limitReached=!!local(key('limit'));notice(local(key('recovery'))??'');state.pending=parse(local(key('pending')));$('message').value=local(key('draft'))??'';
    }
    if(changed&&(camera.running||camera.starting))camera.stop();
    renderPage(page);
    if(interactive.has(page.session.stage)||assessmentStages.has(page.session.stage)) {
      const [conversation,events,activity]=await Promise.all([api('conversation'),api('events'),interactive.has(page.session.stage)?api('activity'):null]);
      if(!current())return;
      renderAgreement(conversation);renderEvents(events);
      if(!activity)return;
      renderActivity(activity);
      if(!state.pending&&page.session.pendingRequest) {
        const entry=conversation.turns.find(t=>t.receipt.requestId===page.session.pendingRequest);
        if(entry) {
          if(entry.receipt.inputType==='obs.study.vision'){
            state.cameraRequest={requestId:entry.receipt.requestId};
          } else if(entry.receipt.inputType==='obs.human.presence') {
            const scene=parse(entry.input);pending({kind:'scene',requestId:entry.receipt.requestId,expectedScene:entry.receipt.expectedTurn,
              humanCount:scene.humanCount,observedAt:scene.ts,probeStep:scene.probeStep,text:'A simulated scene change'});
          } else if(entry.receipt.inputType==='obs.study.sign') {
            const sign=parse(entry.input);pending({kind:'sign',requestId:entry.receipt.requestId,expectedTurn:entry.receipt.expectedTurn,...sign,observedAt:sign.ts,text:'A simulated hand sign'});
          } else pending({requestId:entry.receipt.requestId,expectedTurn:entry.receipt.expectedTurn,text:entry.input,entryRoute:entry.receipt.entryRoute,navigationId:entry.receipt.navigationId});
        }
      }
      if(state.pending) {
        try {const receipt=await api('turns/'+state.pending.requestId);if(current())reconcile(receipt);}
        catch(error){if(!current())return;if(error.status===404)renderPending(null,true);else throw error;}
      } else renderPending();
    }
    if(closed.has(page.session.stage))pending(null);
  } catch(error) {if(current())notice(problem(error));}
  finally {if(state.activeRefreshEpoch===epoch){state.activeRefreshEpoch=null;if(state.again)void refresh();}}
}
const preReceiptCodes=new Set(['STALE_TURN','STALE_CAMERA','PREDICTION_REQUIRED','PENDING_REQUEST','SIGN_SCOPE']);
function rejectedSubmission(error){
  if(error.status===409 && preReceiptCodes.has(error.code)){
    if(error.code==='STALE_CAMERA'){state.lastVision=null;state.visionAt=0;}
    pending(null);
    local(key('recovery'),error.message);
    return;
  }
  // A 429 is issued before claiming a new request; no uncertain inference needs polling.
  if(error.status!==429||!['CAPACITY','INTERACTION_LIMIT'].includes(error.code))return;
  pending(null);
  if(error.code==='INTERACTION_LIMIT'){
    state.limitReached=true;local(key('limit'),'1');
  }else state.admitted=false;
  local(key('recovery'),error.message);
}
async function sendSaved() {
  if(state.busy||!state.pending||state.limitReached)return;state.busy=true;state.followSubmission=true;renderPending();notice();
  try {reconcile(await api(state.pending.kind==='scene'?'scene':state.pending.kind==='sign'?'sign':'turns',state.pending));}
  catch(error) {if(interactive.has(state.stage)){rejectedSubmission(error);notice(problem(error));telemetry('ERROR',error.code??String(error.status??'network'));}}
  finally {state.busy=false;await refresh();renderPending();}
}
$('entry-form').addEventListener('submit',event=>{event.preventDefault();stopStream();state.token=$('credential').value.trim();local('hri.token',state.token);state.page=null;notice();void refresh();});
$('session-exit').addEventListener('click',()=>{
  state.token=null;state.stage=null;state.admitted=false;
  local('hri.token',null);local('hri.active',null);
  stopStream();camera.stop('Camera off.');
  location.replace(location.pathname);
});
window.addEventListener('pageshow',event=>{
  if(event.persisted&&state.token!==local('hri.token'))location.reload();
});
$('prediction').addEventListener('input',()=>local(state.predictionKey,$('prediction').value));
$('prediction-form').addEventListener('submit',async event=>{
  event.preventDefault();
  if(state.savingPrediction)return;
  const prediction={revision:state.activity.revision,prediction:$('prediction').value};
  const button=event.currentTarget.querySelector('button');
  state.savingPrediction=true;button.disabled=true;
  try{
    await state.cameraSettled;
    await api('predictions',prediction);
    notice('Your prediction is saved. You may now accept the proposal in the conversation.');
    await refresh();
  }catch(error){
    if(error.status===409){await refresh();notice('Review the current proposal, then save your private prediction again.');}
    else notice(problem(error));
  }finally{state.savingPrediction=false;button.disabled=false;}
});
async function changeScene(humanCount,probeStep) {
  if(!state.activity||state.pending?.kind==='scene')return;
  const request={kind:'scene',requestId:crypto.randomUUID(),expectedScene:state.activity.sceneVersion,humanCount,observedAt:new Date().toISOString(),probeStep,text:'Simulated scene: '+(humanCount==null?'unknown':humanCount+' visible')};
  pending(request);renderPending();notice();
  try{reconcile(await api('scene',request));}catch(error){rejectedSubmission(error);notice(problem(error));}
  finally{await refresh();renderPending();}
}
document.querySelectorAll('[data-scene]').forEach(button=>button.addEventListener('click',()=>changeScene(button.dataset.scene==='unknown'?null:Number(button.dataset.scene))));
$('scene-probe').addEventListener('click',()=>changeScene(state.activity.sceneProbe[state.activity.sceneProbeStep],state.activity.sceneProbeStep));
document.querySelectorAll('[data-sign]').forEach(button=>button.addEventListener('click',()=>{
  if(!state.signScope||state.pending||state.busy)return;
  const {mode,revision,run,question}=state.signScope;
  pending({kind:'sign',requestId:crypto.randomUUID(),expectedTurn:state.page.session.turnVersion,observationId:crypto.randomUUID(),
    sign:button.dataset.sign,mode,revision,run,question,observedAt:new Date().toISOString(),text:'Simulated sign: '+button.textContent});void sendSaved();
}));
$('step-form').addEventListener('submit',async event=>{
  event.preventDefault();if($('continue').disabled)return;$('continue').disabled=true;notice();
  try {
    const stage=state.page.session.stage;
    if(stage==='INFORMATION')await api('consent',{version:state.page.informationVersion});
    else await api('forms/'+state.page.formKind,Object.fromEntries(new FormData($('step-form'))));
    local(key('form.'+stage),null);await refresh();
  }catch(error){notice(problem(error));}
  finally{$('continue').disabled=false;}
});
$('message').addEventListener('input',()=>local(key('draft'),$('message').value));
$('message').addEventListener('keydown',event=>{if(event.key==='Enter'&&!event.shiftKey&&!event.isComposing){event.preventDefault();if(!$('send').disabled)$('composer').requestSubmit();}});
$('composer').addEventListener('submit',async event=>{
  event.preventDefault();
  if($('send').disabled || !$('message').value.trim())return;
  const attempt=state.page.session.id;
  state.submittingDraft=true;renderPending();
  try {
    // A deliberate click may overlap a fresh camera delivery. Use its committed cursor.
    await state.cameraSettled;
    if(state.page?.session.id!==attempt || !interactive.has(state.stage) || state.pending || state.busy || state.limitReached || !state.admitted)return;
    const text=$('message').value;
    if(!text.trim())return;
    const navigationId=state.page.session.workflowCondition==='MAP'?local(key('change-draft')):null;
    const route=state.page.session.workflowCondition?{entryRoute:navigationId?'MAP':'TYPED',navigationId}:{};
    pending({requestId:crypto.randomUUID(),expectedTurn:state.page.session.turnVersion,text,...route});
    await sendSaved();
  } finally {state.submittingDraft=false;renderPending();}
});
$('stop-activity').addEventListener('click',()=>{
  if(state.busy||state.pending||state.limitReached)return;
  pending({requestId:crypto.randomUUID(),expectedTurn:state.page.session.turnVersion,text:'Stop',entryRoute:state.page.session.workflowCondition?'STOP_BUTTON':null});void sendSaved();
});
$('check').addEventListener('click',()=>{notice();void refresh();});$('retry').addEventListener('click',()=>void sendSaved());
$('cancel').addEventListener('click',async()=>{if(!state.pending)return;const id=state.pending.requestId;$('cancel').disabled=true;
  try{reconcile(await api('turns/'+id+'/cancel',{}));notice('The pending submission was discarded. Review the saved conversation before continuing.');}
  catch(error){if(error.status===404){pending(null);notice('The unsent submission was discarded. Your draft is preserved.');}else notice(problem(error));}
  finally{await refresh();renderPending();}});
$('help').addEventListener('click',()=>{$('help-dialog').showModal();telemetry('HELP','interface');});
$('finish-next').addEventListener('click',()=>{$('finish-reason').value='ACTIVITY_ENDED';$('finish-dialog').showModal();});
$('finish').addEventListener('click',()=>$('finish-dialog').showModal());$('keep-working').addEventListener('click',()=>$('finish-dialog').close());
$('finish-form').addEventListener('submit',async event=>{
  event.preventDefault();
  const submit=event.currentTarget.querySelector('[type=submit]'),status=$('finish-status');
  if(submit.disabled)return;
  const reason=$('finish-reason').value,token=state.token;
  submit.disabled=true;$('finish-reason').disabled=true;$('keep-working').disabled=true;
  status.textContent='Saving and opening the questionnaire…';status.hidden=false;
  try {
    let page;
    try {
      page=await api('finish?page=true',{reason});
      if(!page.session)page=await api('page'); // An older server returned only the session view.
    }
    catch(error) {
      if(error.status && error.status<500)throw error;
      // A dropped response can follow a successful commit. Read the saved stage before retrying.
      page=await api('page');
      if(!assessmentStages.has(page.session.stage)&&page.session.stage!=='COMPLETE')throw error;
    }
    if(state.token!==token)return;
    ++pageEpoch;
    $('finish-dialog').close();status.hidden=true;notice();
    renderPage(page);
    void refresh();
  }catch(error){
    status.textContent=error.status && error.status<500?problem(error):'Could not confirm the transition. Check your connection and select Save and continue to try again.';
  }finally{submit.disabled=false;$('finish-reason').disabled=false;$('keep-working').disabled=false;}
});
$('withdraw').addEventListener('click',()=>$('withdraw-dialog').showModal());$('stay').addEventListener('click',()=>$('withdraw-dialog').close());
$('confirm-withdraw').addEventListener('click',async()=>{try{await api('withdraw',{});$('withdraw-dialog').close();notice();await refresh();}catch(error){notice(problem(error));}});
window.addEventListener('online',()=>{telemetry('RECONNECT','network');void refresh();void stream();});
window.addEventListener('offline',()=>{state.wasOffline=true;$('connection').textContent='Offline · draft saved';notice('You are offline. Your draft is saved in this tab.');stopStream();});
document.addEventListener('visibilitychange',()=>{if(document.visibilityState==='visible')void refresh();});
setInterval(()=>{if(state.pending&&navigator.onLine)void refresh();},2500);
setInterval(()=>{if(document.visibilityState==='visible')void renewPresence();},30000);
window.addEventListener('online',()=>void renewPresence());
document.addEventListener('visibilitychange',()=>{if(document.visibilityState==='visible')void renewPresence();});
function observationTime(){return new Date((state.clock?.server??Date.now())+performance.now()-(state.clock?.local??performance.now())).toISOString();}
function shield(){
  const previous=state.shielded;
  state.shielded=!!(state.page?.camera&&interactive.has(state.stage)&&state.page.session.scenario==='context'&&(!state.cameraReady||state.cameraCount!==1));
  if(numberedGuide(state.page?.session)){
    $('guide-prediction').hidden=state.shielded;
    if(previous!==state.shielded&&state.page.session.workflowCondition==='MAP')renderRobotWorkflow();
    $('pending-text').hidden=state.shielded;
    $('composer').classList.toggle('private-scene',state.shielded);
  }
  $('camera-shield').hidden=!state.shielded;$('messages').hidden=state.shielded;$('agreement-details').hidden=state.shielded;
}
const camera=new StudyCamera({video:$('camera-video'),clock:observationTime,
  canSubmitSign:()=>!state.pending&&!state.busy&&!state.cameraSending&&!state.submittingDraft&&!state.savingPrediction&&!state.limitReached,
  scope:()=>state.page?.session.scenario==='signs'&&state.admitted&&state.signScope
    &&(state.signScope.mode==='DEMONSTRATE'||state.phase==='EXECUTION')?structuredClone(state.signScope):null,
  onStatus:(message,ready)=>{
    state.cameraReady=ready;$('camera-status').textContent=message;$('camera-start').disabled=ready||camera.starting;$('camera-stop').disabled=!ready&&!camera.starting;
    if(!ready){state.cameraCount=null;if(state.lastVision)void cameraFrame({humanCount:null,emotion:null,confidence:null,observedAt:observationTime()},true);}
    shield();renderPending();
  },onFrame:frame=>void cameraFrame(frame)});
async function cameraFrame(frame,stopped=false){
  state.cameraCount=frame.humanCount;shield();
  $('detector-status').textContent=stopped?'No current observations.':`People: ${frame.humanCount??'unknown'} · Expression estimate: ${frame.emotion??'uncertain'} · Hand: ${frame.gesture??'none'}`;
  if(!interactive.has(state.stage)||!state.admitted||!navigator.onLine||state.limitReached||state.cameraSending||state.savingPrediction||performance.now()<(state.cameraRetryAt??0))return;
  const attemptId=state.page.session.id;
  const changed=frame.humanCount!==state.lastVision?.humanCount;
  const needsScene=state.page.session.scenario==='context'&&parse(state.activity?.context)?.status==='WAITING_FOR_ONE';
  const due=!state.lastVision||changed||needsScene||performance.now()-(state.visionAt??0)>=10000;
  if(state.pending&&(!changed||state.page.session.scenario!=='context'))return;
  if((state.busy||state.submittingDraft)&&(!changed||state.page.session.scenario!=='context'))return;
  if(!due&&!frame.sign&&!state.cameraRequest)return;
  let settle;
  state.cameraSettled=new Promise(resolve=>{settle=resolve;});
  state.cameraSending=true;state.cameraBarrier=changed&&state.page.session.scenario==='context';renderPending();
  try{
    if(state.cameraRequest){
      // Reconcile an unknown POST, then cancel before a fresh frame. Never replay old visual evidence.
      try{const old=await api('turns/'+state.cameraRequest.requestId);if(old.status==='PENDING'||old.status==='UNCERTAIN')await api('turns/'+state.cameraRequest.requestId+'/cancel',{});}
      catch(error){if(error.status===404)await api('turns/'+state.cameraRequest.requestId+'/cancel',{});else throw error;}
      state.cameraRequest=null;await refresh();return;
    }
    if(due&&state.activity){
      const request={requestId:crypto.randomUUID(),expectedScene:state.activity.sceneVersion,humanCount:frame.humanCount,emotion:frame.emotion,confidence:frame.confidence,observedAt:frame.observedAt};
      state.cameraRequest=request;const receipt=await api('vision',request);
      if(state.page.session.id!==attemptId)return;state.cameraRequest=null;
      if(receipt.status!=='COMMITTED')throw Error('Camera observation was not confirmed.');
      state.lastVision=frame;state.visionAt=performance.now();state.cameraBarrier=false;state.cameraFailures=0;state.cameraRetryAt=0;await refresh();
    }
    if(frame.sign&&!state.pending&&!state.busy&&camera.running){
      const {remaining,...scope}=frame.sign;
      // A question may have changed while the frame was being recognized or delivered.
      if((scope.mode!=='DEMONSTRATE'||state.signScope?.remaining?.includes(scope.sign)) && ['mode','revision','run','question'].every(k=>scope[k]===state.signScope?.[k])){
        pending({kind:'sign',requestId:crypto.randomUUID(),expectedTurn:state.page.session.turnVersion,observationId:crypto.randomUUID(),
          ...scope,camera:true,observedAt:frame.observedAt,text:'Camera sign: '+scope.sign.toLowerCase().replaceAll('_',' ')});
        await sendSaved();
      }
    }
  }catch(error){
    if(error.status===409||error.status===400){state.cameraRequest=null;await refresh();}
    else {
      if(error.code==='INTERACTION_LIMIT'){state.limitReached=true;state.cameraRequest=null;local(key('limit'),'1');local(key('recovery'),error.message);notice(error.message);}
      if(error.code==='CAPACITY'){state.admitted=false;state.cameraRequest=null;state.capacityBlocked=true;}
      state.cameraFailures=(state.cameraFailures??0)+1;state.cameraRetryAt=performance.now()+Math.min(60000,5000*2**Math.min(4,state.cameraFailures-1));
      $('camera-status').textContent=state.limitReached?error.message:'Observation delivery is interrupted. We will check again shortly; finishing remains available.';
    }
  }finally{state.cameraSending=false;state.cameraBarrier=false;settle();renderPending();
    if(!camera.running&&state.lastVision?.humanCount!=null)void cameraFrame({humanCount:null,emotion:null,confidence:null,observedAt:observationTime()},true);}
}
$('camera-start').addEventListener('click',()=>void camera.start());$('camera-stop').addEventListener('click',()=>camera.stop());
window.addEventListener('pagehide',()=>{stopStream();camera.stop('Camera off.');});
document.addEventListener('visibilitychange',()=>{if(document.visibilityState!=='visible'&&(camera.running||camera.starting))camera.stop('Camera paused while this tab is hidden. Select Start camera to continue.');});

const fragment=new URLSearchParams(location.hash.slice(1));state.token=fragment.get('token')??local('hri.token');
const compact=matchMedia('(max-width:760px)');function layout(){for(const id of ['task-details','agreement-details','study-step-details'])$(id).open=!compact.matches&&!document.body.classList.contains('guided-session');requestAnimationFrame(()=>$('messages').scrollTop=$('messages').scrollHeight);}compact.addEventListener('change',layout);layout();
if(fragment.has('token')){history.replaceState(null,'',location.pathname);local('hri.token',state.token);}
if(local('hri.expired')){local('hri.expired',null);notice('This invitation is no longer valid.');}
if(state.token)void refresh();

for(const [id,value] of [["prediction-unsure","UNSURE"],["prediction-skip","SKIP"]])$(id).addEventListener("click",()=>{$("prediction").value=value;$("prediction-form").requestSubmit();});

$("completed-withdraw").addEventListener("click",()=>$("withdraw-dialog").showModal());
