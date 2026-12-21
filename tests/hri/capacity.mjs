// Bounded V2 infrastructure workload. Synthetic camera/provider evidence never qualifies human use.
import fs from 'node:fs/promises';
import path from 'node:path';
import {chromium,expect} from '@playwright/test';
import {schedule} from './pacing.mjs';
import {invitation,get,configureArena,prepare,say,finish} from '../playwright/fixtures/study-v2.mjs';
const [directory,duration]=process.argv.slice(2),base=process.env.PROMETHEUS_BASE_URL;
if(!/^http:\/\/(127\.0\.0\.1|localhost):\d+$/.test(base))throw Error('Owned loopback app required');
const browser=await chromium.launch({headless:true}),context=await browser.newContext({baseURL:base,viewport:{width:1366,height:768}}),request=context.request;
const report={schema:'care-capacity-v1',passed:false,qualified:false,provider:'DETERMINISTIC',camera:'GENERATED',samples:[],sessions:[],errors:[]};
const save=(name,value)=>fs.writeFile(path.join(directory,name),JSON.stringify(value,null,2));
try{
  if(duration==='--recover'){
    const previous=JSON.parse(await fs.readFile(path.join(directory,'capacity-resume.json'),'utf8'));
    for(const i of previous){expect((await get(request,i,'session')).stage).toBe('COMPLETE');expect((await get(request,i,'arena/entries'))[0].status).toBe('COMPLETE');expect((await get(request,i,'arena/results')).length).toBe(1);}
    report.passed=true;report.recoveredSessions=previous.length;await save('capacity-recovery.json',report);
  }else{
    const seconds=Number(duration),wave=Number(process.env.PROMETHEUS_STUDY_WAVE??3);
    if(seconds<60||seconds>3600||wave<1||wave>8)throw Error('Invalid bounded workload');
    const clients=[];
    const metrics=async()=>{const r=await request.get('/__live-fixture/capacity');expect(r.ok()).toBe(true);const m=await r.json();report.samples.push({at:Date.now(),...m});expect(m.pool.waiting).toBe(0);};
    await metrics();
    const firstInteraction=Date.now();
    for(let n=0;n<wave;n++){
      const level=process.env.PROMETHEUS_STUDY_SOLO_SCENARIO||['L1','L2','L3'][n%3],i=await invitation(request,level),page=await context.newPage();page.on('pageerror',e=>report.errors.push(e.message));
      await page.route('**/hri-study/camera-models.js',r=>r.fulfill({contentType:'application/javascript',body:`export async function loadVisualModels(){return {async sample(){return {humanCount:1,emotion:'neutral',confidence:.9,handPresent:false,gesture:null};},close(){}};}`}));
      await page.addInitScript(()=>{navigator.mediaDevices.getUserMedia=async c=>{if(c.audio!==false)throw Error('Audio forbidden');const canvas=document.createElement('canvas');canvas.width=640;canvas.height=480;const stream=canvas.captureStream(10);setInterval(()=>canvas.getContext('2d').fillRect(0,0,640,480),100);return stream;};});
      page.on('response',r=>{if(r.status()>=400)report.errors.push(r.status()+' '+new URL(r.url()).pathname);});
      await configureArena(request,level);
      await prepare(page,i);await say(page,'Propose a game without starting.');await page.getByRole('button',{name:'Skip prediction'}).click();await say(page,'I accept the saved proposal. Start now.');
      if(level!=='L1'&&process.env.PROMETHEUS_STUDY_SENSING==='camera'){await page.getByRole('button',{name:'Start camera',exact:true}).click();await expect(page.locator('#camera-status')).toContainText('all three detectors');}
      clients.push({i,page,level});report.sessions.push({id:i.session.id,level});
    }
    await metrics();
    const start=Date.now();
    report.setupQueries=report.samples.at(-1).questions-report.samples[0].questions;
    const {prompts,end,stop}=schedule(seconds,start,firstInteraction);
    const until=at=>new Promise(r=>setTimeout(r,Math.max(0,at-Date.now())));
    report.requestedSeconds=seconds;
    report.wave=clients.length;
    for(const at of prompts){
      await until(at);
      if(Date.now()>=stop)throw Error('Missed interactive budget');
      await Promise.all(clients.map(c=>say(c.page,'What is it?')));
      await metrics();
    }
    await until(stop);
    report.promptsPerClient=prompts.length;
    report.activeSeconds=(Date.now()-start)/1000;
    await metrics();
    report.interactionQueries=report.samples.at(-1).questions-report.samples[0].questions-report.setupQueries;
    await Promise.all(clients.map(async c=>{
      if(c.level!=='L1'&&process.env.PROMETHEUS_STUDY_SENSING==='camera'){
        await expect(c.page.locator('#camera-status')).toContainText('all three detectors');
        await c.page.getByRole('button',{name:'Stop camera',exact:true}).click();
      }
      await finish(c.page,c.level);
      c.submitted=Date.now();
      await c.page.getByRole('button',{name:'Enter my robot',exact:true}).click();
      await expect(c.page.locator('#arena [data-entry]')).toHaveCount(1);
    }));
    const worker=await context.newPage();await worker.goto('/hri-study/arena-worker.html');await worker.locator('#operator-token').fill(process.env.PROMETHEUS_ADMIN_TOKEN);await worker.locator('#worker-form button').click();
    await Promise.all(clients.map(async(c,index)=>{
      await expect.poll(async()=>(await get(request,c.i,'arena/entries'))[0].status,{timeout:240000}).toBe('COMPLETE');
      const scores=await get(request,c.i,'arena/results');
      expect(scores[0].status).toBe('COMPLETE');
      expect(scores[0].encounters).toHaveLength(3);
      report.sessions[index].resultsSeconds=(Date.now()-c.submitted)/1000;
      await metrics();
    }));
    await worker.locator('#stop-worker').click();
    await metrics();
    report.queryDeltaToResults=report.samples.at(-1).questions-report.samples[0].questions;
    while(Date.now()<end){
      await until(Math.min(end,Date.now()+30000));
      for(const {i} of clients)expect((await get(request,i,'arena/results'))[0].status).toBe('COMPLETE');
      await metrics();
    }
    report.elapsedSeconds=(Date.now()-start)/1000;
    await save('capacity-resume.json',clients.map(c=>c.i));expect(report.errors).toEqual([]);report.passed=true;
    report.queryDelta=report.samples.at(-1).questions-report.samples[0].questions;report.qualificationLimit='No physical camera, real provider concurrency or deployment host tested';await save('capacity.json',report);
  }
}catch(e){report.error=e.stack;await save('capacity-failure.json',report);throw e;}finally{await browser.close();}
