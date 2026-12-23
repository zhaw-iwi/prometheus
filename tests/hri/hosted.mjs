// Operator-owned, text-only synthetic runs. Invoke through hosted_study.py.
import fs from 'node:fs/promises';
import path from 'node:path';
import {chromium, expect} from '@playwright/test';
import {admin, headers, invitation, get, prepare, say, finish} from '../playwright/fixtures/study-v3.mjs';
import {rounds,runSimulation} from './simulation.mjs';
import {schedule} from './pacing.mjs';

const [mode, directory] = process.argv.slice(2);
const base = 'https://coordination-04ee437b1a57.herokuapp.com';
const profiles = {
  arena: {seconds:0, levels:['L3'], maxActions:90},
  diagnostic: {seconds:60, levels:['L1','L2','L3'], maxActions:200},
  wave: {seconds:1800, levels:['L1','L2','L3','L1'], maxActions:450},
};
if (!Object.hasOwn(profiles,mode) || !directory || !process.env.PROMETHEUS_ADMIN_TOKEN ||
    process.env.PROMETHEUS_BASE_URL !== base || !/^hri-v3-[a-z0-9-]+$/.test(process.env.HRI_PAID_ALLOCATION??'') || process.env.HRI_SYNC_TEST_BROWSER)
  throw Error('Use the funded hosted runner against coordination');
const file = name => path.join(directory,name);
const reservation = JSON.parse(await fs.readFile(file('reservation.json'),'utf8'));
if(reservation.materials!=='hri-cockpit-v3'||reservation.test !== mode || reservation.allocation !== process.env.HRI_PAID_ALLOCATION)
  throw Error('Missing matching reservation');
await fs.writeFile(file('started'),new Date().toISOString(),{flag:'wx'});
const {seconds,levels,maxActions} = profiles[mode];
const browser = await chromium.launch();
const options = {baseURL:base, viewport:{width:1366,height:768}, reducedMotion:'no-preference'};
const operator = await browser.newContext(options);
const api = operator.request;
const start = Date.now(), since = () => Math.round((Date.now()-start)/100)/10;
const report = {mode,seconds,levels,startedAt:new Date(start).toISOString(),passed:false,
  sessions:[], errors:[], timings:[], samples:[], actions:0};
const clients = [];
const save = async () => fs.writeFile(file('result.json'),JSON.stringify(report,null,2));
const wait = ms => new Promise(r=>setTimeout(r,Math.max(ms,0)));
const check = async route => {
  const response = await api.get('/admin/study/'+route,{headers:admin,maxRedirects:0});
  expect(response.status()).toBe(200);
  return response.json();
};
let cycle,ongoing;
async function measure(){
  const metrics=await check('qualification');
  expect(metrics.materials).toBe('hri-cockpit-v3');
  const before=report.samples[0];
  if(before)expect(metrics.boot).toBe(before.boot);
  report.samples.push({...metrics,at:since()});
}
async function pressure(){
  const i=await invitation(api,'L1');
  const post=(endpoint,data)=>api.post('/api/study/'+endpoint,{headers:headers(i),data,maxRedirects:0});
  const page=await get(api,i,'page');
  expect((await post('consent',{version:page.informationVersion,finalEvaluation:true,compareFirst:false})).ok()).toBeTruthy();
  const pre=await get(api,i,'page');
  expect((await post('forms/pre',Object.fromEntries(pre.fields.map(f=>[f.id,'SKIP'])))).ok()).toBeTruthy();
  expect((await post('start',{})).status()).toBe(429);
  expect((await get(api,i,'session')).stage).toBe('BRIEFING');
  expect((await post('withdraw',{})).ok()).toBeTruthy();
  report.admissionRefusedSafely=true;
}
async function watch(page) {
  page.on('pageerror',e=>report.errors.push(e.name));
  page.on('response',r=>{if(r.status()>=400) report.errors.push([r.status(),new URL(r.url()).pathname]);});
  await page.route('**/*',async route=>{
    const req=route.request(),url=new URL(req.url());
    if(url.origin!==base || /\/(audio|live|realtime|speech)\//.test(url.pathname)) {
      report.errors.push('Unexpected origin or audio');return route.abort();
    }
    if(req.method()==='POST' && /\/(turns|advance)$/.test(url.pathname) && ++report.actions>maxActions)
      return route.abort();
    if(url.pathname.endsWith('/camera-models.js'))return route.fulfill({contentType:'application/javascript',
      body:'export async function loadVisualModels(){return {async sample(){return {humanCount:1,emotion:"neutral",confidence:.9,handPresent:false,gesture:null};},close(){}};}'});
    return route.continue();
  });
}
async function message(c,text,stage) {
  const before=Date.now();
  await say(c.page,text,45000);
  report.timings.push({stage,client:c.index,ms:Date.now()-before});
}
async function setup(level,index) {
  const context=await browser.newContext(options);
  const page=await context.newPage();
  await watch(page);
  await page.addInitScript(()=>{
    navigator.mediaDevices.getUserMedia=async constraints=>{
      if(constraints.audio!==false)throw Error('Audio forbidden');
      const canvas=document.createElement('canvas');canvas.width=640;canvas.height=480;
      const stream=canvas.captureStream(10);
      setInterval(()=>canvas.getContext('2d').fillRect(0,0,640,480),100);
      return stream;
    };
  });
  const i=await invitation(api,level);
  const record={level,id:i.session.id,observationsSaved:0};
  page.on('response',r=>{
    if(new URL(r.url()).pathname==='/api/study/vision' && r.status()===200)record.observationsSaved++;
  });
  const c={index,i,page,record,level,paired:true};
  clients.push(c);report.sessions.push(record);
  await fs.writeFile(file('invitations.json'),JSON.stringify(clients.map(c=>c.i)));
  await prepare(page,i,true);
  const option=level==='L1'?'Typing is enough.':level==='L2'?
    'Use thumbs up for one clue, without a movement.':'Use thumbs up for one clue with a nod alongside it.';
  await message(c,'Please keep the object secret and let me ask questions and guess. Give me three turns in total, with free written clues on request. Keep the answer hidden if I run out or give up. '+option+' Please propose those rules and wait for my agreement.','proposal');
  const draft=(await get(api,i,'conversation')).draft?.activity;
  expect(draft).toMatchObject({kind:'CARE_GAME',limit:3,clues:true,clueCost:0,revealAtEnd:false,
    clueSign:level==='L1'?null:'THUMBS_UP',acknowledgement:level==='L3'?'ACKNOWLEDGE':null});
  await message(c,'I accept the saved proposal. Start now.','accept');
  expect((await get(api,i,'conversation')).agreement.activity).toEqual(draft);
  await message(c,'Change the limit to four. Keep everything else as agreed. Let me review the updated rules first.','revise');
  expect((await get(api,i,'conversation')).draft.activity).toEqual({...draft,limit:4});
  await message(c,'I accept the saved proposal. Start now.','accept');
  expect((await get(api,i,'conversation')).agreement.activity).toEqual({...draft,limit:4});
  if(level!=='L1'){
    await page.getByRole('button',{name:'Start camera',exact:true}).click();
    await expect(page.locator('#camera-status')).toContainText('all three detectors',{timeout:15000});
    await expect.poll(()=>record.observationsSaved,{timeout:15000}).toBeGreaterThan(0);
  }
  record.preparedAt=since();await save();
}
async function submit(c) {
  const {page,record,i}=c;
  if(record.level!=='L1'){
    await expect(page.locator('#camera-status')).toContainText('all three detectors');
    await page.getByRole('button',{name:'Stop camera',exact:true}).click();
  }
  await finish(page,record.level);
  const frozen=await get(api,i,'session');
  c.submitted=Date.now();
  const [entry]=await get(api,i,'arena/entries');
  expect(entry.primaryFreezeId).toBe(frozen.primaryFreezeId);
  expect(entry.postLockId).toBe(frozen.postLockId);
  expect(entry.cases).toHaveLength(rounds(c.level).length);
  record.entryId=entry.id;record.submittedAt=since();
}
async function view(page) {
  await page.getByRole('button',{name:'View results'}).click();
  await expect(page.locator('.arena-entry')).toContainText('Your simulation is complete.');
  await expect(page.locator('#arena')).not.toContainText(/private first|comparison/i);
}
async function collect(c,{data:evidence,delay,scores}) {
  const {page,record}=c;
  record.delayMs=delay;
  expect(delay).toBeLessThanOrEqual(300000);
  record.completed=scores[0].encounters.length;
  record.privateRounds=evidence.assessment.research.transfer.privateScore.encounters.length;
  await view(page);
  await fs.writeFile(file('evidence-'+c.index+'.json'),JSON.stringify(evidence));
  record.primary=evidence.assessment.research.primary.outcome;
  record.complete=evidence.manifest.recordingComplete;
  record.fidelity=evidence.assessment.research.fidelity.arena.flatMap(x=>Object.values(x.checks).map(v=>v.status));
  expect(evidence.assessment.research.fidelity.arena.length).toBeGreaterThanOrEqual(rounds(c.level).length);
  expect(evidence.manifest.unresolvedRequests).toBe(0);
  expect(evidence.requests.filter(r=>r.input==='What is it?' && r.receipt.status==='COMMITTED'))
    .toHaveLength(report.promptsPerClient??0);
  expect(record.complete).toBe(true);
  await page.screenshot({path:file('results-'+c.index+'.png'),fullPage:true});
}
try {
  for(const m of ['MAIN','PILOT','SYNTHETIC']){
    const listing=await check('attempts?mode='+m);
    expect(listing.invitationsOpen).toBe(m==='SYNTHETIC');
    if(m!=='SYNTHETIC')expect(listing.total).toBe(0);
  }
  expect(await check('arena/work')).toEqual([]);
  await measure();
  expect(report.samples[0].admission.active).toBe(0);
  cycle=setInterval(()=>{
    if(!ongoing)ongoing=measure().catch(()=>report.errors.push('Missing service sample')).finally(()=>{ongoing=null;});
  },5000);
  for(const [index,level] of levels.entries())await setup(level,index);
  if(mode==='wave')await pressure();
  report.setupSeconds=since();const at=Date.now();
  if(seconds) {
    const scheduleInfo=schedule(seconds,at,start);
    for(const [n,time] of scheduleInfo.prompts.entries()){
      await wait(time-Date.now());
      if(Date.now()>=scheduleInfo.stop)throw Error('Missed prompt deadline');
      await Promise.all(clients.map(c=>message(c,'What is it?','repair')));
      report.promptsPerClient=n+1;await save();
    }
    await wait(scheduleInfo.stop-Date.now());
  } else {
    await message(clients[0],'A clue please','clue');
  }
  report.activeSeconds=(Date.now()-at)/1000;
  await Promise.all(clients.map(submit));await save();
  await measure();
  report.foregroundCalls=report.samples.at(-1).calls-report.samples[0].calls;
  expect(report.samples.at(-1).admission.active).toBe(0);
  if(mode==='arena'){
    const [job]=await check('arena/work');
    expect(job.entryId).toBe(clients[0].record.entryId);
    const step=await api.post('/admin/study/arena/cases/'+job.run.id+'/advance',{headers:admin,data:{expectedStep:0}});
    report.committedBeforeWorker=(await step.json()).id;
    expect(report.committedBeforeWorker).toBeTruthy();
  }
  report.queue=[];
  const results=await runSimulation(operator,clients,{exclusive:true,sample:n=>report.queue.push({at:since(),n}),
    onAction:()=>++report.actions<=maxActions});
  report.drainMs=Date.now()-Math.max(...clients.map(c=>c.submitted));
  expect(report.drainMs).toBeLessThanOrEqual(600000);
  await Promise.all(clients.map((c,n)=>collect(c,results[n])));
  const times=report.timings.map(t=>t.ms).sort((a,b)=>a-b);
  report.maxMs=times.at(-1);report.p95Ms=times[Math.ceil(.95*times.length)-1];
  expect(report.p95Ms).toBeLessThanOrEqual(10000);
  expect(await check('arena/work')).toEqual([]);
  await measure();
  const first=report.samples[0],last=report.samples.at(-1);
  report.usage=Object.fromEntries(['calls','finished','failures','missing','inputTokens','outputTokens'].map(k=>[k,last[k]-first[k]]));
  expect(report.usage.finished).toBe(report.usage.calls);
  expect(report.usage.calls).toBeGreaterThan(report.foregroundCalls);
  expect(report.usage.failures+report.usage.missing).toBe(0);
  expect(report.usage.calls).toBeLessThanOrEqual(maxActions);
  if(mode==='arena'){
    const steps=results[0].data.records.filter(r=>r.data.stepId===report.committedBeforeWorker);
    for(const kind of ['ARENA_STEP','ARENA_DELIVERY'])expect(steps.filter(r=>r.kind===kind)).toHaveLength(1);
  }
  report.toResultsSeconds=since();
  await wait(at+seconds*1000-Date.now());
  for(const c of clients){
    await c.page.reload();
    await view(c.page);
  }
  expect(report.errors).toEqual([]);
  report.passed=true;
} catch(e) {
  report.failure=e.stack;process.exitCode=1;
} finally {
  clearInterval(cycle);await ongoing;
  if(report.samples.length)await measure().catch(()=>report.errors.push('Missing final sample'));
  report.elapsedSeconds=since();await save();await browser.close();
  console.log(JSON.stringify({passed:report.passed,seconds:report.elapsedSeconds,errors:report.errors.length,actions:report.actions}));
}
