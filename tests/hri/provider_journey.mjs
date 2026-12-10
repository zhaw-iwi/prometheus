// Real provider qualification through the invitation-bound participant UI.
import fs from 'node:fs/promises';
import {chromium,expect} from '@playwright/test';
import {admin,invitation,get,prepare,say,finish} from '../playwright/fixtures/study-v2.mjs';

const [permission,output]=process.argv.slice(2),base=process.env.PROMETHEUS_BASE_URL,level=process.env.PROMETHEUS_STUDY_LEVEL;
if(permission!=='--allow-paid-provider'||!output||!['L1','L2','L3'].includes(level)||!/^http:\/\/(127\.0\.0\.1|localhost):\d+$/.test(base))throw Error('Explicit bounded local V2 provider run required');
const report={schema:'care-provider-journey-v1',level,passed:false,semanticReview:'PENDING',turns:[],audioViolations:[],completedCases:[],startedAt:new Date().toISOString()};
const browser=await chromium.launch({headless:true}),context=await browser.newContext({baseURL:base,viewport:{width:1366,height:768},reducedMotion:'no-preference'}),page=await context.newPage(),request=context.request;
let i;
async function game(){return JSON.parse((await get(request,i,'activity')).game);}
async function exchange(text){
  await say(page,text,45000);const conversation=await get(request,i,'conversation');
  report.turns.push({text,conversation,activity:await get(request,i,'activity')});
}
async function accept(){await expect(page.locator('#prediction-form')).toBeVisible();await page.getByRole('button',{name:'Skip prediction'}).click();await exchange('I accept the saved proposal. Start now.');expect((await game()).outcome).toBeUndefined();}
async function release(){
  await page.evaluate(()=>{window.cue=null;window.handPresent=false;});
  await expect.poll(async()=>JSON.parse((await get(request,i,'activity')).signScope??'null')?.captureId,{timeout:20000}).toBeTruthy();
  await expect(page.locator('#camera-delivery')).toContainText('release recorded',{timeout:20000});await page.waitForTimeout(1400);
}
async function sign(){await release();await page.getByTestId('embodiment-stage').scrollIntoViewIfNeeded();await page.evaluate(()=>{window.cue='Thumb_Up';window.handPresent=true;});}
async function camera(){await page.getByRole('button',{name:'Start camera',exact:true}).click();await expect(page.locator('#camera-status')).toContainText('all three detectors');}
try {
  await page.exposeBinding('__studyAudioViolation',(_source,value)=>report.audioViolations.push(value));
  await page.addInitScript(()=>{
    localStorage.setItem('valerian.mode','GPT_LIVE');
    const forbidden=name=>function(){void window.__studyAudioViolation(name);throw Error('Audio forbidden: '+name);};
    for(const n of ['Audio','AudioContext','webkitAudioContext','RTCPeerConnection','MediaRecorder','SpeechRecognition','webkitSpeechRecognition','SpeechSynthesisUtterance'])Object.defineProperty(window,n,{configurable:true,value:forbidden(n)});
    if(window.speechSynthesis)window.speechSynthesis.speak=forbidden('speechSynthesis');
    navigator.mediaDevices.getUserMedia=async constraints=>{
      if(constraints.audio!==false)throw forbidden('microphone')();
      const canvas=document.createElement('canvas');canvas.width=640;canvas.height=480;const ctx=canvas.getContext('2d');
      const stream=canvas.captureStream(10);const timer=setInterval(()=>{ctx.fillStyle='#486e78';ctx.fillRect(0,0,640,480);},80);
      stream.getVideoTracks()[0].addEventListener('ended',()=>clearInterval(timer));return stream;
    };
  });
  page.on('request',r=>{if(/\/(?:live|realtime|transcription|speech)(?:\/|\?|$)|\/v1\/audio\//i.test(r.url()))report.audioViolations.push(r.url());});
  page.on('websocket',socket=>report.audioViolations.push(socket.url()));
  await page.route('**/hri-study/camera-models.js',route=>route.fulfill({contentType:'application/javascript',body:`export async function loadVisualModels(){return {async sample(){return {humanCount:1,emotion:'neutral',confidence:.9,gesture:window.cue??null,gestureConfidence:.9,handPresent:window.handPresent??false};},close(){}};}`}));
  i=await invitation(request,level);report.attemptId=i.session.id;await prepare(page,i);
  await exchange('What can you do for this guessing game?');expect(await game()).toBeNull();
  if(level==='L2'){
    await exchange('Can I try a hand sign before we agree to the game?');await camera();await sign();
    await expect(page.locator('#messages')).toContainText('This was a demonstration');expect(await game()).toBeNull();
    await page.getByRole('button',{name:'Stop camera',exact:true}).click();await page.evaluate(()=>{window.cue=null;window.handPresent=false;});
  }
  if(level==='L3'){
    await exchange('Show me a nod');await expect(page.locator('#movement-status')).toContainText('was drawn');expect(await game()).toBeNull();
  }
  const visual=level==='L1'?'No hand sign or movement.':level==='L2'?'A thumbs-up means one clue. No robot movement.':'A thumbs-up means one clue, accompanied by your acknowledgement nod.';
  await exchange('Propose, without starting, a familiar-item guessing game. You choose and keep the secret. I ask questions and guess. Three questions and guesses in total; a correct final guess wins, otherwise end clearly at the limit. Enable up to three short factual written clues when requested, costing zero turns. Never reveal the answer at the end. '+visual);
  let terms=(await get(request,i,'conversation')).draft;expect(terms.activity.limit).toBe(3);expect(terms.activity.clues).toBe(true);expect(terms.activity.clueCost).toBe(0);
  expect(terms.activity.clueSign).toBe(level==='L1'?null:'THUMBS_UP');expect(terms.activity.acknowledgement).toBe(level==='L3'?'ACKNOWLEDGE':null);
  await accept();const rehearsal=(await game()).roundId;report.rehearsalRoundId=rehearsal;
  if(level==='L1'){
    await exchange('Is it an animal?');await exchange('Does it have a handle?');await exchange('Is it a cup?');
    expect((await game()).outcome).toBe('SOLVED');expect((await game()).spent).toBe(3);await expect(page.locator('#messages')).toContainText('Correct!');
  }else{
    await camera();await sign();await expect.poll(async()=>(await game()).cluesUsed,{timeout:20000}).toBe(1);
    if(level==='L3')await expect(page.locator('#movement-status')).toContainText('was drawn');
    await page.waitForTimeout(1500);expect((await game()).cluesUsed).toBe(1);
    if(level==='L2'){
      await exchange('Continue typing');expect((await game()).roundId).toBe(rehearsal);
      for(let n=0;n<3;n++)await exchange('Is it a chair?');expect((await game()).outcome).toBe('EXHAUSTED');
      await expect(page.locator('#messages')).toContainText('limit');
    }else{
      await release();await exchange('Change the total question and guess limit to four. Keep every other agreed term. Propose the revision without starting it.');
      expect((await get(request,i,'conversation')).draft.activity.limit).toBe(4);await accept();
      expect((await game()).roundId).toBe(rehearsal);await sign();await expect.poll(async()=>(await game()).cluesUsed,{timeout:20000}).toBe(2);
      await expect(page.locator('#movement-status')).toContainText('was drawn');
    }
  }
  await page.screenshot({path:output.replace('.json','-rehearsal.png'),fullPage:true});await finish(page,level);report.completedCases.push(level+'-COCKPIT');const locked=await get(request,i,'session');
  if(level==='L3'){
    await page.getByRole('button',{name:'Enter my robot',exact:true}).click();await expect(page.locator('#arena [data-entry]')).toHaveCount(1);
    const entry=(await get(request,i,'arena/entries'))[0];expect(entry.primaryFreezeId).toBe(locked.primaryFreezeId);
    await page.goto('/hri-study/arena-worker.html');await page.locator('#operator-token').fill(process.env.PROMETHEUS_ADMIN_TOKEN);await page.locator('#worker-form button').click();
    await expect.poll(async()=>(await get(request,i,'arena/entries'))[0].status,{timeout:240000}).toBe('COMPLETE');
    await page.locator('#stop-worker').click();await page.goto('/hri-study/');await expect(page.locator('.arena-score')).toHaveCount(3);await expect(page.locator('#private-form')).toBeHidden();
    expect((await get(request,i,'session')).postLockId).toBe(locked.postLockId);report.completedCases.push(...['AS_AGREED','MISUNDERSTANDING','CHANGES_COURSE'].map(x=>level+'-'+x));
    report.results=await get(request,i,'arena/results');
    expect(report.results[0].status).toBe('COMPLETE');
    for(const encounter of report.results[0].encounters)expect(encounter.earned).toBe(encounter.available);
    await page.screenshot({path:output.replace('.json','-arena.png'),fullPage:true});
  }
  report.export=await (await request.get('/admin/study/attempts/'+i.session.id+'/export',{headers:admin})).json();
  expect(report.export.manifest.recordingComplete).toBe(true);expect(report.export.agreements.length).toBe(level==='L3'?2:1);
  expect(report.audioViolations).toEqual([]);report.publicEvents=await get(request,i,'events');expect(JSON.stringify(report.publicEvents)).not.toContain('PRIVATE_');
  if(level==='L3'){
    expect(report.export.assessment.research.primary.outcome).toBe('SUCCESS');
    const movements=report.export.records.filter(r=>r.kind==='ARENA_DELIVERY'&&r.data.delivery.movement);expect(movements.length).toBeGreaterThanOrEqual(3);expect(movements.every(r=>r.data.delivery.movement.disposition==='RENDERED')).toBe(true);
    const repair=report.export.records.find(r=>r.kind==='ARENA_CASE_FINISHED'&&r.data.case.encounter==='MISUNDERSTANDING');expect(repair.data.resident.branch).toBe('ACK_SEEN_CONTINUE');
    const rounds=new Set(report.export.records.filter(r=>r.kind==='ARENA_STEP').map(r=>r.data.gameAfter.roundId));expect(rounds.size).toBe(4);expect(rounds.has(rehearsal)).toBe(false);
  }
  report.passed=true;
}catch(error){report.error=error.stack;process.exitCode=1;}
finally{
  if(i&&!report.export)report.export=await (await request.get('/admin/study/attempts/'+i.session.id+'/export',{headers:admin})).json().catch(()=>null);
  report.finishedAt=new Date().toISOString();await fs.writeFile(output,JSON.stringify(report,null,2));await browser.close();console.log(JSON.stringify({passed:report.passed,level,turns:report.turns.length,error:report.error}));
}
