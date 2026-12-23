import '/valerian/components/views.js';
import '/valerian/embodiment/view.js';

const $=id=>document.getElementById(id),board=document.querySelector('valerian-behaviour-board');
const PROFILE='care-arena-renderer-v1',OUTBOX='care-arena-delivery';
let credential=null,running=false,processing=false;
const owner=sessionStorage.getItem('care-arena-owner')??crypto.randomUUID();sessionStorage.setItem('care-arena-owner',owner);
const pause=ms=>new Promise(resolve=>setTimeout(resolve,ms));
function status(text){$('worker-status').textContent=text;}
async function api(path,body){
  const response=await fetch('/admin/study/arena/'+path,{method:body===undefined?'GET':'POST',headers:{'Content-Type':'application/json','X-Prometheus-Admin-Token':credential},body:body===undefined?undefined:JSON.stringify(body),cache:'no-store'});
  if(!response.ok)throw Object.assign(new Error('Arena request failed ('+response.status+'). The saved step is retained.'),{status:response.status});return response.json();
}
function textVisible(){const r=$('robot-text').getBoundingClientRect();return document.visibilityState==='visible'&&r.top<innerHeight&&r.bottom>0&&r.width>0;}
async function flush(){const pending=JSON.parse(sessionStorage.getItem(OUTBOX)??'null');if(!pending)return;await api('steps/'+pending.stepId+'/delivery',pending.report);sessionStorage.removeItem(OUTBOX);}
async function deliver(stepId,report){sessionStorage.setItem(OUTBOX,JSON.stringify({stepId,report}));await flush();}
async function render(step){
  const lease=await api('steps/'+step.id+'/render',{owner});if(lease.step.status==='REPORTED')return;
  $('robot-text').textContent=step.plan?.speech??'';
  if(!lease.playAllowed){
    // Give the original worker time to finish; a second worker never replaces an active capture.
    await pause(Math.max(0,Date.parse(lease.step.renderStartedAt)+5000-Date.now()));
    const latest=await api('steps/'+step.id+'/render',{owner});if(latest.step.status==='REPORTED')return;
    board.receive(step.plan,{eventId:step.responseEventId,fromHistory:true,delivery:'history'});
    await pause(40);await deliver(step.id,{owner:lease.step.renderOwner,textVisible:textVisible(),capture:'LOST_CAPTURE',movement:null,rendererProfile:PROFILE});return;
  }
  const gesture=step.plan?.nonVerbal?.gesture;
  let movement=null;
  if(['ACKNOWLEDGE','POLITE'].includes(gesture)){
    movement=await new Promise(resolve=>{
      const timeout=setTimeout(()=>resolve(null),3500);
      board.receive(step.plan,{eventId:step.responseEventId,fromHistory:false,delivery:'acknowledgement',movementReceipt:report=>{clearTimeout(timeout);resolve({eventId:step.responseEventId,...report});}});
    });
  }else{board.receive(step.plan,{eventId:step.responseEventId,fromHistory:false,delivery:'acknowledgement'});await new Promise(resolve=>requestAnimationFrame(()=>requestAnimationFrame(resolve)));}
  const stopped=step.action.value==='Stop playing';
  let uninterrupted=true;
  if(stopped){
    const hidden=()=>{uninterrupted=false;};
    document.addEventListener('visibilitychange',hidden);
    try{
      const start=performance.now();
      do{uninterrupted&&=textVisible();await pause(25);}while(performance.now()-start<500);
    }finally{document.removeEventListener('visibilitychange',hidden);}
  }
  await deliver(step.id,{owner,textVisible:textVisible(),capture:!uninterrupted||(['ACKNOWLEDGE','POLITE'].includes(gesture)&&!movement)?'LOST_CAPTURE':'OBSERVED',movement,rendererProfile:PROFILE});
}
async function loop(){
  if(processing)return;processing=true;
  try{
    while(running){
      if(innerWidth!==1366||innerHeight!==768)throw new Error('The controlled worker requires a 1366 × 768 viewport.');
      await flush();const work=await api('work');
      if(!work.length){status('No queued cases. Waiting for a submitted entry.');await pause(700);continue;}
      const current=work[0];$('job-label').textContent=current.run.encounter.replaceAll('_',' ')+' · '+current.run.caseName+' · run '+(current.run.runNumber+1);
      let step=current.step??await api('cases/'+current.run.id+'/advance',{expectedStep:current.run.nextStep});
      if(step.status==='PENDING'){await api('cases/'+current.run.id+'/advance',{expectedStep:current.run.nextStep});await pause(500);continue;}
      if(step.status==='UNCERTAIN'){status('A case was interrupted. It is retained for operator review.');continue;}
      $('resident-input').textContent=step.action.kind==='TEXT'?step.action.value:step.action.kind==='RELEASE'?'The resident lowers their hand.':step.action.kind==='HOLD'?'The resident holds the sign.':'The resident shows '+step.action.value.toLowerCase().replaceAll('_',' ')+'.';
      status('Running the submitted configuration.');if(step.status==='COMMITTED')await render(step);
    }
  }catch(error){running=false;status(error.message);}
  finally{processing=false;$('stop-worker').disabled=true;globalThis.ValerianEmbodiment.settle();}
}
$('worker-form').addEventListener('submit',async event=>{
  event.preventDefault();credential=$('operator-token').value.trim();$('operator-token').value='';
  try{await api('work');$('worker-entry').hidden=true;$('worker-surface').hidden=false;running=true;$('stop-worker').disabled=false;
    // Let the real renderer initialize before taking a delivery lease.
    for(let n=0;n<100&&document.querySelector('[data-testid="embodiment-stage"]')?.dataset.ready!=='true';n++)await pause(100);
    void loop();
  }catch(error){status(error.message);}
});
$('stop-worker').addEventListener('click',()=>{running=false;status('Stopping after the current delivery report.');});
window.addEventListener('pagehide',()=>{running=false;globalThis.ValerianEmbodiment.settle();});
globalThis.ValerianEmbodiment.init({defaultMode:'robot',persist:false,rawDisplay:false,requireViewport:true});
