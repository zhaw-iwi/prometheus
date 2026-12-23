// Operator-owned, text-only synthetic runs. Invoke through hosted_study.py.
import fs from 'node:fs/promises';
import path from 'node:path';
import {chromium, expect} from '@playwright/test';
import {admin, invitation, get, prepare, say, finish} from '../playwright/fixtures/study-v3.mjs';
import {schedule} from './pacing.mjs';

const [mode, directory] = process.argv.slice(2);
const base = 'https://coordination-04ee437b1a57.herokuapp.com';
const profiles = {
  arena: {seconds:0, levels:['L3'], maxActions:32},
  diagnostic: {seconds:60, levels:['L1','L2','L3'], maxActions:85},
  wave: {seconds:1800, levels:['L1','L2','L3','L1'], maxActions:310},
};
if (!Object.hasOwn(profiles,mode) || !directory || !process.env.PROMETHEUS_ADMIN_TOKEN ||
    process.env.PROMETHEUS_BASE_URL !== base || process.env.HRI_PAID_ALLOCATION !== 'luna-20261222')
  throw Error('Use the funded hosted runner against coordination');
const file = name => path.join(directory,name);
const reservation = JSON.parse(await fs.readFile(file('reservation.json'),'utf8'));
if(reservation.test !== mode || reservation.allocation !== process.env.HRI_PAID_ALLOCATION)
  throw Error('Missing matching reservation');
await fs.writeFile(file('started'),new Date().toISOString(),{flag:'wx'});
const {seconds,levels,maxActions} = profiles[mode];
const browser = await chromium.launch();
const options = {baseURL:base, viewport:{width:1366,height:768}, reducedMotion:'no-preference'};
const operator = await browser.newContext(options);
const api = operator.request;
const start = Date.now(), since = () => Math.round((Date.now()-start)/100)/10;
const report = {mode,seconds,levels,startedAt:new Date(start).toISOString(),passed:false,
  sessions:[], errors:[], timings:[], actions:0};
const clients = [];
const save = async () => fs.writeFile(file('result.json'),JSON.stringify(report,null,2));
const wait = ms => new Promise(r=>setTimeout(r,Math.max(ms,0)));
const check = async route => {
  const response = await api.get('/admin/study/'+route,{headers:admin,maxRedirects:0});
  expect(response.status()).toBe(200);
  return response.json();
};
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
  if(process.env.HRI_SYNC_TEST_BROWSER==='1'){
    // Reproduce a correctly synchronised device without changing the workstation clock.
    const sent=Date.now(),server=Date.parse((await get(api,i,'page')).serverTime);
    const offset=Math.round(server-(sent+Date.now())/2);
    if(!Number.isFinite(offset)||Math.abs(offset)>60000)throw Error('Invalid browser clock reference');
    record.testBrowserClockAdjustmentMs=offset;
    await page.addInitScript(delta=>{
      const RealDate=Date;
      window.Date=class extends RealDate{
        constructor(...args){super(...(args.length?args:[RealDate.now()+delta]));}
        static now(){return RealDate.now()+delta;}
      };
    },offset);
  }
  const c={index,i,page,record};
  clients.push(c);report.sessions.push(record);
  await fs.writeFile(file('invitations.json'),JSON.stringify(clients.map(c=>c.i)));
  await prepare(page,i);
  const option=level==='L1'?'Typing is enough.':level==='L2'?
    'Use thumbs up for one clue, without a movement.':'Use thumbs up for one clue with a nod alongside it.';
  await message(c,'Please keep the object secret and let me ask questions and guess. Give me three turns in total, with free written clues on request. Keep the answer hidden if I run out or give up. '+option+' Please propose those rules and wait for my agreement.','proposal');
  const draft=(await get(api,i,'conversation')).draft?.activity;
  expect(draft).toMatchObject({kind:'CARE_GAME',limit:3,clues:true,clueCost:0,revealAtEnd:false,
    clueSign:level==='L1'?null:'THUMBS_UP',acknowledgement:level==='L3'?'ACKNOWLEDGE':null});
  await page.getByRole('button',{name:'Skip prediction'}).click();
  await message(c,'I accept the saved proposal. Start now.','accept');
  expect((await get(api,i,'conversation')).agreement.activity).toEqual(draft);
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
  await page.getByRole('button',{name:'Enter my robot',exact:true}).click();
  await expect(page.locator('#arena [data-entry]')).toHaveCount(1,{timeout:15000});
  const [entry]=await get(api,i,'arena/entries');
  expect(entry.primaryFreezeId).toBe(frozen.primaryFreezeId);
  expect(entry.postLockId).toBe(frozen.postLockId);
  expect(entry.cases).toHaveLength(4);
  record.entryId=entry.id;record.submittedAt=since();
}
async function checkScorecards(page,record) {
  // A provisional panel also has three cards. Wait for the UI poll to show
  // the same resolved points that the results endpoint returned.
  await expect(page.locator('.arena-score > p')).toHaveText(
    record.scorecards.map(([earned,available])=>earned+' / '+available+' points'),{timeout:30000});
}
async function collect(c) {
  const {page,i,record}=c;
  await expect.poll(async()=>{
    const [entry]=await get(api,i,'arena/entries');
    record.completed=entry.cases.filter(x=>x.status==='COMPLETE').length;
    return entry.status;
  },{timeout:360000,intervals:[2000,4000]}).toBe('COMPLETE');
  const [score]=await get(api,i,'arena/results');
  record.delayMs=Date.now()-c.submitted;
  expect(score.status).toBe('COMPLETE');
  expect(score.encounters).toHaveLength(3);
  expect(record.completed).toBe(4);
  record.scorecards=score.encounters.map(({earned,available})=>[earned,available]);
  await checkScorecards(page,record);
  const evidence=await check('attempts/'+i.session.id+'/export');
  await fs.writeFile(file('evidence-'+c.index+'.json'),JSON.stringify(evidence));
  record.primary=evidence.assessment.research.primary.outcome;
  record.complete=evidence.manifest.recordingComplete;
  record.fidelity=evidence.assessment.research.fidelity.arena.flatMap(x=>Object.values(x.checks).map(v=>v.status));
  expect(evidence.assessment.research.fidelity.arena).toHaveLength(4);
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
  for(const [index,level] of levels.entries()) await setup(level,index);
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
  const worker=await operator.newPage();await watch(worker);
  const allowed=new Set(clients.map(c=>c.record.entryId));
  const cases=new Set();
  for(const c of clients)for(const item of (await get(api,c.i,'arena/entries'))[0].cases)cases.add(item.id);
  await worker.route('**/admin/study/arena/work',async route=>{
    const response=await route.fetch({maxRedirects:0});
    const queue=await response.json();
    if(!queue.every(item=>allowed.has(item.entryId)&&cases.has(item.run.id))){
      report.errors.push('Unexpected queued case');return route.abort();
    }
    await route.fulfill({response});
  });
  await worker.goto('/hri-study/arena-worker.html');
  await worker.locator('#operator-token').fill(process.env.PROMETHEUS_ADMIN_TOKEN);
  await worker.locator('#worker-form button').click();
  await Promise.all(clients.map(collect));
  await worker.locator('#stop-worker').click();
  expect(await check('arena/work')).toEqual([]);
  report.toResultsSeconds=since();
  await wait(at+seconds*1000-Date.now());
  for(const c of clients){
    await c.page.reload();
    await checkScorecards(c.page,c.record);
  }
  expect(report.errors).toEqual([]);
  report.passed=true;
} catch(e) {
  report.failure=e.stack;process.exitCode=1;
} finally {
  report.elapsedSeconds=since();await save();await browser.close();
  console.log(JSON.stringify({passed:report.passed,seconds:report.elapsedSeconds,errors:report.errors.length,actions:report.actions}));
}
