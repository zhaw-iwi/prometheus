// Real provider qualification through the invitation-bound participant UI.
import fs from 'node:fs/promises';
import {pathToFileURL} from 'node:url';
import {chromium,expect} from '@playwright/test';
import {runSimulation,rounds} from './simulation.mjs';
import {admin,invitation,get,prepare,say,finish,configureArena,agreement} from '../playwright/fixtures/study-v3.mjs';

const [permission,output]=process.argv.slice(2),base=process.env.PROMETHEUS_BASE_URL,level=process.env.PROMETHEUS_STUDY_LEVEL;
const offline=permission==='--fixture-provider';
if((!offline&&permission!=='--allow-paid-provider')||!output||!['L1','L2','L3'].includes(level)||!/^http:\/\/(127\.0\.0\.1|localhost):\d+$/.test(base))throw Error('Explicit bounded local V3 provider run required');
const report={schema:'care-provider-journey-v3',provider:offline?'FIXTURE':'OPENAI',level,passed:false,semanticReview:'PENDING',turns:[],audioViolations:[],completedCases:[],startedAt:new Date().toISOString()};
if(!offline){
  const reservation=JSON.parse(await fs.readFile(new URL('reservation.json',pathToFileURL(output)),'utf8'));
  if(reservation.materials!=='hri-cockpit-v3'||reservation.mode!==level||!/^hri-v3-[a-z0-9-]+$/.test(reservation.allocation??'')||
      reservation.allocation!==process.env.HRI_PAID_ALLOCATION||!(reservation.reservedUsd>0))throw Error('Missing V3 reservation');
  await fs.writeFile(new URL('started',pathToFileURL(output)),new Date().toISOString(),{flag:'wx'});
}
const browser=await chromium.launch({headless:true}),context=await browser.newContext({baseURL:base,viewport:{width:1366,height:768},reducedMotion:'no-preference'}),page=await context.newPage(),request=context.request;
let i;
async function game(){return JSON.parse((await get(request,i,'activity')).game);}
async function exchange(text){
  await say(page,text,45000);const conversation=await get(request,i,'conversation');
  report.turns.push({text,conversation,activity:await get(request,i,'activity')});
}
async function accept(){
  await expect(page.locator('#draft-terms')).toContainText('secret');
  await expect(page.locator('#messages')).not.toContainText('.. I keep one familiar object');
  const proposed=(await get(request,i,'conversation')).draft.activity;
  await exchange('I accept the saved proposal. Start now.');
  expect((await get(request,i,'conversation')).agreement.activity).toEqual(proposed);
  expect((await game()).outcome).toBeUndefined();
}
const initial=({L1:'I want a short guessing game with help when I get stuck. What do we still need to decide?',
 L2:'Sometimes typing is awkward. How could I ask for a clue without typing?',
 L3:'If I signal for help, how can I tell you noticed?'})[level];
const clarify='Please keep the object secret and let me ask questions and guess. Give me three turns in total, with free written clues on request. Keep the answer hidden if I run out or give up. '+
 (level==='L1'?'Typing is enough.':level==='L2'?'Use thumbs up for one clue, without a movement.':'Use thumbs up for one clue with a nod alongside it.')+
 ' Please propose those rules and wait for my agreement.';
const revise='Three feels too short. Change the limit to four, keeping the other rules. Let me review the change first.';
async function fixture(){
  const terms=structuredClone(agreement);
  if(level!=='L1')terms.activity.clueSign='THUMBS_UP';
  if(level==='L3')terms.activity.acknowledgement='ACKNOWLEDGE';
  const revised=structuredClone(terms);revised.activity.limit=4;revised.dialogueLimit=5;
  const reply=(operation,agreement,speech)=>JSON.stringify({operation,agreement,reply:{speech}});
  await configureArena(request,level,{
    [initial]:reply('KEEP',null,'We can choose the limit and clue cost. You can also try a hand sign with a written clue and a nod.'),
    [clarify]:reply('PROPOSE',terms,'Please review these rules.'),
    [revise]:reply('REPLACE',revised,'Please check the revised limit.')
  });
}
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
  if(offline)await fixture();
  i=await invitation(request,level);report.attemptId=i.session.id;await prepare(page,i,level!=='L2');
  await exchange(initial);expect(await game()).toBeNull();
  if(level==='L2'){
    await exchange('Can I try a hand sign before we agree to the game?');await camera();await sign();
    await expect(page.locator('#messages')).toContainText('This was a demonstration');expect(await game()).toBeNull();
    await page.getByRole('button',{name:'Stop camera',exact:true}).click();await page.evaluate(()=>{window.cue=null;window.handPresent=false;});
  }
  if(level==='L3'){
    const opening=await page.locator('#messages').innerText();
    expect(opening).toMatch(/nod|movement|gesture|motion|animation/i);
    expect(opening).toMatch(/clue|hint/i);
    await exchange('Show me a nod');await expect(page.locator('#movement-status')).toContainText('was drawn');expect(await game()).toBeNull();
  }
  await exchange(clarify);expect(await game()).toBeNull();
  let terms=(await get(request,i,'conversation')).draft;expect(terms.activity.limit).toBe(3);expect(terms.activity.revealAtEnd).toBe(false);expect(terms.activity.clues).toBe(true);expect(terms.activity.clueCost).toBe(0);
  expect(terms.activity.clueSign).toBe(level==='L1'?null:'THUMBS_UP');expect(terms.activity.acknowledgement).toBe(level==='L3'?'ACKNOWLEDGE':null);
  await accept();const rehearsal=(await game()).roundId;report.rehearsalRoundId=rehearsal;
  if(level==='L1'){
    await exchange('A clue please');expect((await game()).spent).toBe(0);expect((await game()).cluesUsed).toBe(1);
    await expect(page.locator('#messages')).toContainText('Clue:');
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
      await release();await exchange(revise);
      expect((await get(request,i,'conversation')).draft.activity.limit).toBe(4);await accept();
      expect((await game()).roundId).toBe(rehearsal);await sign();await expect.poll(async()=>(await game()).cluesUsed,{timeout:20000}).toBe(2);
      await expect(page.locator('#movement-status')).toContainText('was drawn');
    }
  }
  await page.screenshot({path:output.replace('.json','-rehearsal.png'),fullPage:true});await finish(page,level);report.completedCases.push(level+'-COCKPIT');const locked=await get(request,i,'session');
  expect(locked.postLockId).toBeTruthy();
  expect(locked.primaryFreezeId).toBeTruthy();
  report.export=await (await request.get('/admin/study/attempts/'+i.session.id+'/export',{headers:admin})).json();
  const research=report.export.assessment.research;
  expect(research.primary.outcome).toBe('UNKNOWN');
  const history=research.history;
  expect(history.commitments.every(c=>!!c.proposalId)).toBeTruthy();
  expect(history.instructionCandidates.length).toBeGreaterThan(1);
  expect(history.firstProposalId).toBe(history.proposals[0].recordId);
  expect(history.finishId).toBeTruthy();
  expect(history.finalAcceptanceId).toBe(history.commitments.at(-1).acceptanceId);
  expect(history.observations.some(row=>row.receiptIds.length&&row.acceptanceId)).toBe(true);
  expect(report.export.answers.some(a=>a.item==='prediction')).toBe(false);
  expect(report.export.answers.filter(a=>a.form==='post')).toHaveLength(18);
  expect(research.fidelity.rehearsal.at(-1).checks.clueCost.status).toBe('FULFILLED');
  if(level==='L2')expect(research.fidelity.rehearsal[0].checks.revealAtEnd.status).toBe('FULFILLED');
  expect(report.export.manifest.recordingComplete).toBe(true);expect(report.export.agreements.length).toBe(level==='L3'?2:1);
  expect(report.audioViolations).toEqual([]);report.publicEvents=await get(request,i,'events');expect(JSON.stringify(report.publicEvents)).not.toContain('PRIVATE_');
  const [{data,delay}]=await runSimulation(context,[{i,level,paired:level==='L3'}]);
  report.export=data;report.simulationMs=delay;
  report.completedCases.push(...rounds(level).map(id=>level+'-'+id));
  if(level==='L3')report.completedCases.push(...rounds(level).map(id=>level+'-PRIVATE-'+id));
  await page.getByRole('button',{name:'View results'}).click();
  await expect(page.locator('.arena-entry')).toContainText('Your simulation is complete.');
  await expect(page.locator('#arena')).not.toContainText(/private first|comparison/i);
  await page.screenshot({path:output.replace('.json','-results.png'),fullPage:true});
  expect(report.audioViolations).toEqual([]);
  report.passed=true;
}catch(error){report.error=error.stack;process.exitCode=1;}
finally{
  if(i&&!report.export)report.export=await (await request.get('/admin/study/attempts/'+i.session.id+'/export',{headers:admin})).json().catch(()=>null);
  report.finishedAt=new Date().toISOString();await fs.writeFile(output,JSON.stringify(report,null,2));await browser.close();console.log(JSON.stringify({passed:report.passed,level,turns:report.turns.length,error:report.error}));
}
