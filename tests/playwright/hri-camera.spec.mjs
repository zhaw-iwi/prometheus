import {execFile} from 'node:child_process';
import {promisify} from 'node:util';
import fs from 'node:fs/promises';
import {test,expect} from './fixtures/study-text-only.mjs';
import {admin,headers,agreement,move,invitation,get,prepare,say,finish,screenshot} from './fixtures/study-v3.mjs';

async function pipeline(page){
  await page.route('**/hri-study/camera-models.js',route=>route.fulfill({contentType:'application/javascript',body:`export async function loadVisualModels(){return {async sample(){return {humanCount:1,emotion:'neutral',confidence:.9,gesture:window.cue??null,gestureConfidence:window.cueConfidence??.9,handPresent:window.handPresent??!!window.cue};},close(){}};}`}));
  await page.addInitScript(()=>{
    window.mediaRequests=[];navigator.mediaDevices.getUserMedia=async constraints=>{
      window.mediaRequests.push(constraints);if(constraints.audio!==false)throw Error('Audio forbidden');
      const canvas=document.createElement('canvas');canvas.width=640;canvas.height=480;const ctx=canvas.getContext('2d');
      const stream=canvas.captureStream(10);window.testCameraStream=stream;
      const timer=setInterval(()=>{ctx.fillStyle='#486e78';ctx.fillRect(0,0,640,480);ctx.fillStyle='white';ctx.fillText('Generated camera frames',20,40);},80);
      stream.getVideoTracks()[0].addEventListener('ended',()=>clearInterval(timer));return stream;
    };
  });
}
async function script(request,level){
  const c=structuredClone(agreement);c.activity.clueSign='THUMBS_UP';c.activity.acknowledgement=level==='L3'?'ACKNOWLEDGE':null;
  const reply=operation=>JSON.stringify({operation,agreement:operation==='PROPOSE'?c:null,reply:{speech:'Review the rules.'}});
  const revised=structuredClone(c);revised.activity.limit=4;revised.dialogueLimit=5;
  expect((await request.post('/__live-fixture/study-script',{data:{replies:{'Propose a game without starting.':reply('PROPOSE'),'I accept the saved proposal. Start now.':reply('START'),'Is it a cup?':move('GUESS','','cup'),
    'Change the limit to four.':JSON.stringify({operation:'REPLACE',agreement:revised,reply:{speech:'Review the new limit.'}})},delayMillis:0}})).ok()).toBeTruthy();
}
async function release(page,request,i){
  await page.evaluate(()=>{window.cue=null;window.handPresent=false;});
  await expect.poll(async()=>JSON.parse((await get(request,i,'activity')).signScope??'null')?.captureId,{timeout:15000}).toBeTruthy();
  // The local edge also requires two neutral samples after the new server marker arrives.
  await expect(page.locator('#camera-delivery')).toContainText('release recorded');
  await page.waitForTimeout(900);
}
async function show(page,cue){await page.evaluate(value=>{window.cue=value;window.handPresent=true;},cue);}
async function game(request,i){return JSON.parse((await get(request,i,'activity')).game);}
for(const skew of [4500,-30000])test('V3 camera clock skew '+skew+' ms preserves fresh evidence',async({page,request})=>{
  const i=await invitation(request,'L2');
  await pipeline(page);
  await page.addInitScript(offset=>{
    const RealDate=Date;
    window.Date=class extends RealDate{
      constructor(...args){super(...(args.length?args:[RealDate.now()+offset]));}
      static now(){return RealDate.now()+offset;}
    };
  },skew);
  let delayed=false;
  if(skew<0)await page.route('**/api/study/page',async route=>{
    const response=await route.fetch(),json=await response.json();
    if(json.session.stage==='COORDINATION'){
      // Simulate an old server sample arriving after a long detector stall.
      json.serverTime=new Date(Date.parse(json.serverTime)-20000).toISOString();delayed=true;
    }
    await route.fulfill({response,json});
  });
  await prepare(page,i);
  expect(delayed).toBe(skew<0);
  const observation=page.waitForResponse(r=>r.url().endsWith('/api/study/vision'));
  await page.getByRole('button',{name:'Start camera',exact:true}).click();
  const saved=await observation;
  expect(saved.status()).toBe(200);
  const receipt=await saved.json();
  expect(receipt.status).toBe('COMMITTED');
  const frameAge=Date.parse(receipt.receivedAt)-Date.parse(saved.request().postDataJSON().observedAt);
  expect(frameAge).toBeGreaterThanOrEqual(-2000);
  expect(frameAge).toBeLessThanOrEqual(15000);
  await page.getByRole('button',{name:'Stop camera',exact:true}).click();
});
for(const level of ['L2','L3'])test(`V3 ${level} camera edge gives one clue, recovers and keeps the same round`,async({page,request},info)=>{
  const errors=[];page.on('pageerror',e=>errors.push(e.message));const i=await invitation(request,level);await script(request,level);await pipeline(page);await prepare(page,i);
  if(level==='L2'){
    await page.getByRole('button',{name:'Start camera',exact:true}).click();await expect(page.locator('#camera-status')).toContainText('all three detectors');
    await release(page,request,i);await show(page,'Open_Palm');await expect(page.locator('#messages')).toContainText('This was a demonstration');
    expect((await get(request,i,'activity')).game).toBeNull();await page.getByRole('button',{name:'Stop camera',exact:true}).click();
    expect(await page.evaluate(()=>window.testCameraStream.getTracks().every(t=>t.readyState==='ended'))).toBe(true);
    await page.evaluate(()=>{window.cue=null;window.handPresent=false;});
  }
  await say(page,'Propose a game without starting.');await say(page,'I accept the saved proposal. Start now.');
  const round=(await game(request,i)).roundId;await page.getByRole('button',{name:'Start camera',exact:true}).click();
  await expect(page.locator('#camera-status')).toContainText('all three detectors');await release(page,request,i);
  await show(page,'OPEN_PALM'); // Detector vocabulary is distinct from the study sign code.
  await page.waitForTimeout(1200);expect((await game(request,i)).cluesUsed).toBe(0);
  await show(page,'Open_Palm');await expect(page.locator('#messages')).toContainText('not our agreed clue sign');expect((await game(request,i)).cluesUsed).toBe(0);
  await release(page,request,i);await page.getByTestId('embodiment-stage').scrollIntoViewIfNeeded();await show(page,'Thumb_Up');
  await expect.poll(async()=>(await game(request,i)).cluesUsed).toBe(1);
  if(level==='L3'){
    await expect(page.locator('#movement-status')).toContainText('was drawn');
    await page.locator('#embodiment_panel').screenshot({path:info.outputPath('acknowledgement-visible.png')});
    const exportData=await (await request.get('/admin/study/attempts/'+i.session.id+'/export',{headers:admin})).json();
    const movements=exportData.records.filter(r=>r.kind==='MOVEMENT');expect(movements).toHaveLength(1);expect(movements[0].data.disposition).toBe('RENDERED');
  }
  await page.waitForTimeout(1500);expect((await game(request,i)).cluesUsed).toBe(1);
  if(level==='L3'){
    await say(page,'Change the limit to four.');await say(page,'I accept the saved proposal. Start now.');
    await page.waitForTimeout(1200);expect((await game(request,i)).cluesUsed).toBe(1);
    await release(page,request,i);await page.getByTestId('embodiment-stage').scrollIntoViewIfNeeded();await show(page,'Thumb_Up');
    await expect.poll(async()=>(await game(request,i)).cluesUsed,{timeout:15000}).toBe(2);expect((await game(request,i)).roundId).toBe(round);
    await expect(page.locator('#movement-status')).toContainText('was drawn');
  }
  await screenshot(page,info,level+'-robot-desktop',1366,768);await page.getByRole('button',{name:'Details',exact:true}).click();
  await screenshot(page,info,level+'-details-desktop',1366,768);
  await screenshot(page,info,level+'-details-narrow',390,844);await page.getByRole('button',{name:'Robot',exact:true}).click();
  await screenshot(page,info,level+'-robot-narrow',390,844);
  await page.reload();await expect(page.locator('#heading')).toHaveAttribute('data-session',i.session.id);
  await expect(page.getByTestId('embodiment-stage')).toHaveAttribute('data-animating','false');expect((await game(request,i)).roundId).toBe(round);
  await say(page,'Continue typing');expect(JSON.parse((await get(request,i,'activity')).game).inputRoute).toBe('TEXT');
  await say(page,'Is it a cup?');expect((await game(request,i)).outcome).toBe('SOLVED');await finish(page,level);expect(errors).toEqual([]);
});

test('V3 movement demonstration and accessibility fallback do not start a game',async({page,request},info)=>{
  const i=await invitation(request,'L3');await script(request,'L3');await prepare(page,i);await page.emulateMedia({reducedMotion:'reduce'});
  await say(page,'Show me a nod');await expect(page.locator('#movement-status')).toContainText('Reduced motion');
  expect((await get(request,i,'activity')).game).toBeNull();
  await screenshot(page,info,'reduced-motion-desktop',1366,768);await screenshot(page,info,'reduced-motion-narrow',390,844);
  await page.getByRole('button',{name:'Details',exact:true}).click();await page.emulateMedia({reducedMotion:'no-preference'});await say(page,'Show me a nod');
  await expect(page.locator('#movement-status')).toContainText('Details view');expect((await get(request,i,'activity')).game).toBeNull();
});

test('V3 typing and Send survive an overlapping camera save exactly once',async({page,request})=>{
  const i=await invitation(request,'L2');await script(request,'L2');await pipeline(page);await prepare(page,i);
  const chat=page.getByLabel('Message to the robot',{exact:true});
  const text='Propose a game without starting.';
  const saving=Promise.withResolvers(),releaseSave=Promise.withResolvers();
  await page.route('**/api/study/vision',async route=>{
    saving.resolve();await releaseSave.promise;await route.continue();
  },{times:1});
  const sent=[];
  page.on('request',r=>{if(r.url().endsWith('/api/study/turns')&&r.method()==='POST')sent.push(r.postDataJSON().text);});
  try{
    await page.getByRole('button',{name:'Start camera',exact:true}).click();
    await saving.promise;
    await expect(chat).toBeEnabled();
    await chat.fill(text);
    await page.getByRole('button',{name:'Send message',exact:true}).click();
    await expect(chat).toBeDisabled();
    expect(sent).toEqual([]);
  }finally{releaseSave.resolve();}
  await expect(page.locator('#draft-terms')).toContainText('secret');
  await expect(chat).toHaveValue('');
  expect(sent).toEqual([text]);
  expect((await get(request,i,'conversation')).draft.activity.limit).toBe(3);
});

test('V3 camera denial keeps keyboard chat and early exit available',async({page,request},info)=>{
  await page.addInitScript(()=>{navigator.mediaDevices.getUserMedia=async()=>{throw new DOMException('Denied','NotAllowedError');};});
  const i=await invitation(request,'L2');await prepare(page,i);
  await page.getByRole('button',{name:'Start camera',exact:true}).click();
  await expect(page.locator('#camera-status')).toContainText('permission was denied');
  await expect(page.getByLabel('Message to the robot',{exact:true})).toBeEnabled();
  await screenshot(page,info,'denial-narrow',390,844);
  await finish(page,'L2');expect((await get(request,i,'arena/eligibility')).eligible).toBe(false);
});

for(const level of ['L1','L2','L3'])test('V3 text qualification driver with fixture replies '+level,async({},info)=>{
  test.setTimeout(210000);
  const output=info.outputPath('journey.json');
  await fs.mkdir(info.outputDir,{recursive:true});
  await promisify(execFile)(process.execPath,['tests/hri/provider_journey.mjs','--fixture-provider',output],{
    env:{...process.env,PROMETHEUS_STUDY_LEVEL:level},timeout:195000,windowsHide:true
  });
  const report=JSON.parse(await fs.readFile(output,'utf8'));
  expect(report.provider).toBe('FIXTURE');expect(report.passed,report.error).toBe(true);
  expect(report.audioViolations).toEqual([]);
});
