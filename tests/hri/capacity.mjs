// Bounded V3 infrastructure workload. Synthetic camera/provider evidence never qualifies human use.
import fs from 'node:fs/promises';
import path from 'node:path';
import {chromium,expect} from '@playwright/test';
import {runSimulation,rounds,evidence} from './simulation.mjs';
import {schedule} from './pacing.mjs';
import {invitation,get,configureArena,prepare,say,finish} from '../playwright/fixtures/study-v3.mjs';
const [directory,duration]=process.argv.slice(2),base=process.env.PROMETHEUS_BASE_URL;
if(!/^http:\/\/(127\.0\.0\.1|localhost):\d+$/.test(base))throw Error('Owned loopback app required');
const browser=await chromium.launch({headless:true}),context=await browser.newContext({baseURL:base,viewport:{width:1366,height:768}}),request=context.request;
const report={schema:'care-capacity-v3',passed:false,qualified:false,provider:'DETERMINISTIC',camera:'GENERATED',samples:[],sessions:[],timings:[],queue:[],errors:[]};
const save=(name,value)=>fs.writeFile(path.join(directory,name),JSON.stringify(value,null,2));
try{
  if(duration==='--recover'){
    const previous=JSON.parse(await fs.readFile(path.join(directory,'capacity-resume.json'),'utf8'));
    for(const i of previous){expect((await get(request,i,'session')).stage).toBe('COMPLETE');expect((await get(request,i,'arena/entries'))[0].status).toBe('COMPLETE');expect((await get(request,i,'arena/results')).length).toBe(1);
      const a=await evidence(request,i);expect(a.assessment.research.primary.outcome).toBe('DEMONSTRATED');
      expect(a.assessment.research.transfer.privateScore.status).toBe('COMPLETE');}
    report.passed=true;report.recoveredSessions=previous.length;await save('capacity-recovery.json',report);
  }else{
    const seconds=Number(duration),wave=Number(process.env.PROMETHEUS_STUDY_WAVE??3);
    if(seconds<60||seconds>3600||wave<1||wave>8)throw Error('Invalid bounded workload');
    const clients=[];
    const send=async(page,text)=>{
      const before=Date.now();await say(page,text);report.timings.push(Date.now()-before);
    };
    const metrics=async()=>{const r=await request.get('/__live-fixture/capacity');expect(r.ok()).toBe(true);const m=await r.json();report.samples.push({at:Date.now(),...m});expect(m.pool.waiting).toBe(0);};
    await metrics();
    const firstInteraction=Date.now();
    for(let n=0;n<wave;n++){
      const level=process.env.PROMETHEUS_STUDY_SOLO_SCENARIO||['L1','L2','L3'][n%3],i=await invitation(request,level),page=await context.newPage();page.on('pageerror',e=>report.errors.push(e.message));
      await page.route('**/hri-study/camera-models.js',r=>r.fulfill({contentType:'application/javascript',body:`export async function loadVisualModels(){return {async sample(){return {humanCount:1,emotion:'neutral',confidence:.9,handPresent:false,gesture:null};},close(){}};}`}));
      await page.addInitScript(()=>{navigator.mediaDevices.getUserMedia=async c=>{if(c.audio!==false)throw Error('Audio forbidden');const canvas=document.createElement('canvas');canvas.width=640;canvas.height=480;const stream=canvas.captureStream(10);setInterval(()=>canvas.getContext('2d').fillRect(0,0,640,480),100);return stream;};});
      page.on('response',r=>{if(r.status()>=400)report.errors.push(r.status()+' '+new URL(r.url()).pathname);});
      await configureArena(request,level);
      await prepare(page,i,true);
      for(const text of ['Propose a game without starting.','I accept the saved proposal. Start now.',
        'Change the limit to five without starting.','I accept the saved proposal. Start now.'])await send(page,text);
      expect((await get(request,i,'conversation')).agreement.activity.limit).toBe(5);
      if(level!=='L1'&&process.env.PROMETHEUS_STUDY_SENSING==='camera'){await page.getByRole('button',{name:'Start camera',exact:true}).click();await expect(page.locator('#camera-status')).toContainText('all three detectors');}
      clients.push({i,page,level,paired:true});report.sessions.push({id:i.session.id,level});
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
      await Promise.all(clients.map(c=>send(c.page,'What is it?')));
      await metrics();await save('capacity-progress.json',report);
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
    }));
    const last=Math.max(...clients.map(c=>c.submitted));
    await metrics();
    const results=await runSimulation(context,clients,{exclusive:true,sample:n=>report.queue.push({at:Date.now(),n})});
    report.drainSeconds=(Date.now()-last)/1000;
    expect(report.drainSeconds).toBeLessThanOrEqual(600);
    for(const [index,{data,delay}] of results.entries()){
      const {level}=clients[index];
      const messages=data.assessment.research.effort.typedTurns;
      expect(messages).toBe(prompts.length+4);
      const camera=data.assessment.research.effort.visualReceipts;
      if(level!=='L1'&&process.env.PROMETHEUS_STUDY_SENSING==='camera')expect(camera).toBeGreaterThan(0);
      Object.assign(report.sessions[index],{resultsSeconds:delay/1000,rounds:rounds(level).length,privateRounds:rounds(level).length,messages,camera});
      expect(delay).toBeLessThanOrEqual(300000);
    }
    const sorted=report.timings.toSorted((a,b)=>a-b);
    report.maxMs=sorted.at(-1);report.p95Ms=sorted[Math.ceil(.95*sorted.length)-1];
    expect(report.p95Ms).toBeLessThanOrEqual(10000);
    await metrics();
    const probe=await invitation(request,'L1');
    const resumed=await context.newPage();await prepare(resumed,probe);
    expect((await get(request,probe,'session')).stage).toBe('COORDINATION');
    await finish(resumed);
    report.admissionRecovered=true;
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
