import {test,expect} from '@playwright/test';
import fs from 'node:fs/promises';
import {workflowComparison} from '../hri/workflow-analysis.mjs';
import {scenarioInvitation,workflowInvitations,workflowMaterials} from '../hri/complete.mjs';
const admin={'X-Prometheus-Admin-Token':process.env.PROMETHEUS_ADMIN_TOKEN};
const contextTerms={goal:'A fictional routine check-in',humanRole:'Report yes or no in the fictional scenario',agentRole:'Ask once and offer the agreed response',success:'The agreed fictional response is delivered',questions:[],checks:[],dialogueLimit:2,reactions:null,
  activity:{kind:'CONTEXT_CHECKIN',question:'In this fictional scenario, was the medication routine completed?',yesReply:'Thank you for letting me know.',noReply:'A reminder may help.',startCount:1,postponeAt:2,departure:'END',resume:'EXPLICIT_WHEN_ONE'}};
const signTerms={goal:'A fictional preference check-in',humanRole:'Answer with the agreed signs',agentRole:'Ask the saved questions in order',success:'Every agreed question has an answer',questions:[],checks:[],dialogueLimit:4,reactions:null,
  activity:{kind:'SIGN_ANSWERS',questions:['Would you like a short activity?','Would you prefer a quiet activity?','Would you like a break afterwards?'],yesSign:'THUMBS_UP',noSign:'THUMBS_DOWN',waitSign:'OPEN_PALM',resume:'EXPLICIT_TEXT',demonstrate:true}};
async function invite(request,scenario,redesign=false){
  const api=async(path,data,method='POST')=>{
    const response=await request.fetch(path,{headers:admin,data,method});expect(response.ok()).toBeTruthy();return response.json();
  };
  const comparison=redesign==='CONTROL'||redesign==='MAP';
  const invitation=comparison?(await comparisonPair(request,scenario))[redesign]:await scenarioInvitation(api,scenario,redesign);
  if(comparison)expect(invitation.session.workflowCondition).toBe(redesign);
  const version=comparison?'v9':redesign?'v8':'v7';
  expect(invitation.session.materialsVersion).toBe('hri-text-'+version);
  const headers={'X-Prometheus-Study-Token':invitation.token};
  const material=JSON.parse(await fs.readFile('src/main/resources/hri-study/materials-'+version+'.json','utf8'));
  for(const [path,data] of [['consent',{version:'synthetic-test-v1'}],['forms/pre',Object.fromEntries(material.pre.map(i=>[i.id,i.kind==='rating7'?'4':'None']))],['forms/intention',{intention:'PRIVATE_INTENT'}],['forms/private',{private:'PRIVATE_PREFERENCE'}]])
    expect((await request.post('/api/study/'+path,{headers,data})).ok()).toBeTruthy();
  return {...invitation,headers};
}
async function comparisonPair(request,scenario){
  return workflowInvitations(async(path,body,method='POST')=>{
    const response=await request.fetch(path,{method,headers:admin,data:body});
    expect(response.ok()).toBe(true);return response.json();
  },scenario);
}
test('workflow comparison freezes the same study materials in both invitation arms',async({request})=>{
  const pair=await comparisonPair(request,'signs');
  const exports=[];
  for(const [arm,invitation] of Object.entries(pair)){
    const page=await (await request.get('/api/study/page',{headers:{'X-Prometheus-Study-Token':invitation.token}})).json();
    expect(page.session).toMatchObject({materialsVersion:workflowMaterials,workflowCondition:arm});
    const exported=await (await request.get('/admin/study/attempts/'+invitation.session.id+'/export',{headers:admin})).json();
    expect(exported.manifest.workflowCondition).toBe(arm);
    const query=new URLSearchParams({mode:'SYNTHETIC',cohortId:invitation.session.cohortId,workflowCondition:arm});
    const dataset=await (await request.get('/admin/study/export?'+query,{headers:admin})).json();
    expect(dataset.attempts.map(a=>a.session.id)).toEqual([invitation.session.id]);
    expect(dataset.counts).toMatchObject({attempts:1,participants:1});
    const csv=await (await request.get('/admin/study/assessments.csv?'+query,{headers:admin})).text();
    expect(csv).toContain('workflow_condition,map_display,stage_inspections');expect(csv).toContain(invitation.session.id);
    expect(csv).not.toContain(pair[arm==='MAP'?'CONTROL':'MAP'].session.id);
    exports.push(exported.records.find(row=>row.data?.materials)?.data.materials);
  }
  expect(exports[0]?.version).toBe(workflowMaterials);expect(exports[0]).toEqual(exports[1]);
});
test('operator issues a comparison pair and downloads each condition from the cohort',async({page,request},info)=>{
  await page.goto('/hri-study/operator.html');
  await page.getByLabel('Operator credential').fill(process.env.PROMETHEUS_ADMIN_TOKEN);
  await page.getByRole('button',{name:'Open operations'}).click();
  await page.getByText('Create a cohort',{exact:true}).click();
  await page.getByLabel('Cohort name').fill('Workflow rehearsal');
  await page.getByLabel('Study materials').selectOption(workflowMaterials);
  await page.getByLabel('Guessing game').uncheck();await page.getByLabel(/adult helper required/).uncheck();
  await page.getByRole('button',{name:'Create cohort',exact:true}).click();
  await expect(page.getByLabel('Cohort',{exact:true}).locator('option:checked')).toHaveText('Workflow rehearsal');
  const cohort=await page.locator('#cohort-select').inputValue();
  await page.getByLabel('Number of invitations').fill('2');
  await page.getByRole('button',{name:'Create invitations',exact:true}).click();
  const codes=page.getByLabel('Participant access codes');await expect(codes).toHaveValue(/^[^\n]+\n[^\n]+$/);
  const byArm={};
  for(const token of (await codes.inputValue()).split('\n')){
    const headers={'X-Prometheus-Study-Token':token};
    const session=await (await request.get('/api/study/session',{headers})).json();
    expect(session.materialsVersion).toBe(workflowMaterials);byArm[session.workflowCondition]=session.id;
    expect((await request.post('/api/study/consent',{headers,data:{version:'synthetic-test-v1'}})).ok()).toBe(true);
  }
  expect(Object.keys(byArm).sort()).toEqual(['CONTROL','MAP']);
  const download=async name=>{
    const ready=page.waitForEvent('download');await page.getByRole('button',{name}).click();
    const file=await ready;return {name:file.suggestedFilename(),text:await fs.readFile(await file.path(),'utf8')};
  };
  const all=await download('Export dataset JSON');
  const dataset=JSON.parse(all.text);expect(dataset.counts.participants).toBe(2);
  const report=workflowComparison(dataset,cohort);
  for(const arm of Object.values(report.arms)){
    expect(arm.primary).toMatchObject({denominator:1,unknown:1,estimate:null});expect(arm.ratings.compliance.missing).toBe(1);
  }
  await fs.writeFile(info.outputPath('comparison-analysis.json'),JSON.stringify(report,null,2));
  await fs.writeFile(info.outputPath('comparison-cohort.json'),all.text);
  for(const arm of ['CONTROL','MAP']){
    await page.getByLabel('Export condition').selectOption(arm);
    const result=await download('Export dataset JSON');expect(result.name).toContain(cohort+'-'+arm.toLowerCase());
    const attempts=JSON.parse(result.text).attempts;expect(attempts.map(a=>a.session.id)).toEqual([byArm[arm]]);
    expect(attempts[0].session.consentedAt).toBeTruthy();
    const csv=await download('Export assessment CSV');expect(csv.text).toContain(byArm[arm]);
    expect(csv.text).not.toContain(byArm[arm==='MAP'?'CONTROL':'MAP']);
  }
});

test('workflow state can be inspected without spending a turn',async({request})=>{
  for(const arm of ['CONTROL','MAP']){
    const {headers}=await invite(request,'guess',arm);
    const get=async key=>(await request.get('/api/study/'+key,{headers})).json();
    const before=await get('conversation');
    const initial=await get('activity');
    if(arm==='MAP')expect(initial.workflow).toMatchObject({stage:'Explore',discussChange:false});
    else expect(initial.workflow).toBeNull();
    expect((await get('activity')).workflow).toEqual(initial.workflow);
    expect(await get('conversation')).toEqual(before);
  }
});
async function fixtures(page,{denied=false,modelFailure=false}={}){
  await page.route('**/hri-study/camera-models.js',route=>route.fulfill({contentType:'application/javascript',body:modelFailure
    ?'export async function loadVisualModels(){throw Error("fixture download failure");}'
    :'export async function loadVisualModels(){return {async sample(){if(!window.cameraFrame.gesture)window.neutralFrames=(window.neutralFrames??0)+1;return structuredClone(window.cameraFrame);},close(){window.detectorsClosed++;}};}'}));
  await page.addInitScript(({denied})=>{
    window.cameraFrame={humanCount:1,emotion:'neutral',confidence:.9,gesture:null,gestureConfidence:0};window.cameraRequests=[];window.detectorsClosed=0;
    navigator.mediaDevices.getUserMedia=async constraints=>{
      window.cameraRequests.push(constraints);if(denied){const e=Error();e.name='NotAllowedError';throw e;}
      const canvas=document.createElement('canvas');canvas.width=640;canvas.height=480;const ctx=canvas.getContext('2d');
      window.cameraStream=canvas.captureStream(10);setInterval(()=>{ctx.fillStyle='#b7d1db';ctx.fillRect(0,0,640,480);},80);return window.cameraStream;
    };
  },{denied});
}
async function open(page,i){await page.goto('/hri-study/#token='+i.token);await expect(page.locator('#camera-panel')).toBeVisible();}
async function send(page,text){await expect(page.locator('#send')).toBeEnabled();await page.locator('#message').fill(text);await page.locator('#send').click();await expect(page.locator('#message')).toHaveValue('');await expect(page.locator('#pending-panel')).toBeHidden();}
async function model(request,operation,agreement=null){expect((await request.post('/__live-fixture/study-reply',{data:{response:JSON.stringify({operation,agreement,reply:{speech:'Review the saved terms.'}})}})).ok()).toBeTruthy();}
async function accept(page,request){await expect(page.locator('#prediction-form')).toBeVisible();await page.locator('#prediction').fill('PRIVATE_PREDICTION');await page.locator('#prediction-form button').click();await expect(page.locator('#prediction-form')).toBeHidden();await model(request,'START');await send(page,'I accept this proposal. Start now.');}
async function gesture(page,category,recoverStale=true){
  await page.evaluate(()=>{window.neutralFrames=0;window.cameraFrame.gesture=null;window.cameraFrame.gestureConfidence=0;});
  await expect.poll(()=>page.evaluate(()=>window.neutralFrames)).toBeGreaterThanOrEqual(3);
  const saved=page.waitForResponse(response=>response.url().endsWith('/api/study/sign')&&response.request().method()==='POST');
  await page.evaluate(value=>{window.cameraFrame.gesture=value;window.cameraFrame.gestureConfidence=.9;},category);
  const response=await saved;
  if(recoverStale&&response.status()===409&&(await response.json()).code==='STALE_CAMERA'){
    // A delayed frame expires at the server. Wait for a fresh observation and physically release the sign.
    await page.waitForResponse(r=>r.url().endsWith('/api/study/vision')&&r.ok());
    return gesture(page,category,false);
  }
  expect(response.status()).toBe(200);
  await expect(page.locator('#pending-panel')).toBeHidden();
}
async function capture(page,info,name,width){await page.setViewportSize({width,height:900});expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth)).toBe(true);await page.screenshot({path:info.outputPath(name+'.png'),fullPage:true});}
async function finish(page){await page.locator('#finish').click();await page.getByRole('button',{name:'Save and continue'}).click();await expect(page.locator('#step-heading')).toHaveText('Your interaction is saved');await expect.poll(()=>page.evaluate(()=>window.cameraStream?.getTracks().every(t=>t.readyState==='ended')??true)).toBe(true);}

test('human consent shows a readable workflow and the invitation-specific information', async ({page}, info) => {
  const materials = JSON.parse(await fs.readFile('src/main/resources/hri-study/materials-v7.json', 'utf8'));
  const form = {
    session: { id: 'orientation-preview', stage: 'INFORMATION', mode: 'MAIN', scenario: 'context' },
    title: 'A fictional routine check-in', information: 'Full information frozen for this invitation.',
    workflow: materials.workflow, camera: true, fields: [], serverTime: new Date().toISOString()
  };
  await page.route('**/api/study/page', route => route.fulfill({json: form}));
  await page.goto('/hri-study/#token=orientation-preview');
  const guide = page.locator('#workflow-intro');
  await expect(guide.locator('li strong')).toHaveText(['Explore', 'Develop', 'Agree', 'Try', 'Reflect']);
  const checkbox = page.getByRole('checkbox', {name: 'I have read the participant information and agree to participate.'});
  await expect(checkbox).not.toBeChecked();
  await page.getByRole('button', {name: 'Agree and continue'}).click();
  await expect(checkbox).toBeFocused();
  await expect(page.getByText(materials.workflow.recording, {exact: true})).toBeVisible();
  for (const width of [1280, 390]) {
    await page.setViewportSize({width, height: 900});
    const boxes = await guide.locator('li').evaluateAll(items => items.map(item => item.getBoundingClientRect().toJSON()));
    if (width === 390) expect(boxes[1].top).toBeGreaterThan(boxes[0].bottom);
    else expect(boxes[1].left).toBeGreaterThan(boxes[0].right);
    await capture(page, info, 'workflow-' + width, width);
  }
  await page.getByText('Study information and privacy', {exact: true}).click();
  await expect(page.locator('#full-information')).toHaveText(form.information);
  await expect(page.getByRole('link', {name: 'Read the study privacy statement'})).toBeVisible();
  form.workflow = null;
  await page.reload();
  await expect(guide).toBeHidden();
  await expect(page.locator('#information')).toHaveText(form.information);
  await expect(checkbox).not.toBeChecked();
});

test('exiting an active camera session stops capture and resumes the same interaction by code',async({page,request})=>{
  const invitation=await invite(request,'guess');await fixtures(page);await open(page,invitation);
  await page.getByText('Coordination workflow', {exact: true}).click();
  await expect(page.locator('#workflow-reminder li')).toHaveCount(5);
  await expect(page.locator('#messages')).toContainText('what I can do for this activity');
  await expect(page.locator('#send')).toBeEnabled();
  await page.evaluate(()=>{
    window.addEventListener('pagehide',()=>{
      sessionStorage.setItem('test.captureStopped',String(window.cameraStream.getTracks().every(track=>track.readyState==='ended')&&window.detectorsClosed>0));
    },{once:true});
  });
  await page.getByRole('button',{name:'Exit session'}).click();
  const code=page.getByLabel('Session invitation');await expect(code).toBeVisible();
  expect(await page.evaluate(()=>sessionStorage.getItem('test.captureStopped'))).toBe('true');
  expect(await page.evaluate(()=>window.cameraRequests.length)).toBe(0);
  await code.fill(invitation.token);await page.getByRole('button',{name:'Start session'}).click();
  await expect(page.locator('#send')).toBeEnabled();
  await expect(page.locator('#heading')).toHaveAttribute('data-session',invitation.session.id);
});

test('landing is accurate and permission denial or detector failure leaves finish available',async({page,request},info)=>{
  await page.goto('/hri-study/');await expect(page.locator('#entry')).toContainText('Face, person and hand detectors process images in your browser.');
  for(const failure of [{denied:true},{modelFailure:true}]){
    const i=await invite(request,'guess');await fixtures(page,failure);await open(page,i);
    await expect(page.locator('#camera-status')).toContainText(failure.denied?'permission was denied':'startup failed');await expect(page.locator('#send')).toBeDisabled();
    expect(await page.evaluate(()=>window.cameraRequests.every(r=>r.audio===false))).toBe(true);
    await capture(page,info,failure.denied?'camera-denied':'detector-failed',390);await finish(page);
    await page.unroute('**/hri-study/camera-models.js');
  }
});

test('finishing with an unanswered guessing-game prediction opens the questionnaire during a delayed refresh',async({page,request})=>{
  const i=await invite(request,'guess');await fixtures(page);await open(page,i);
  const terms={goal:'Guess an everyday object',humanRole:'Keep the secret and answer',agentRole:'Ask and guess',success:'The human confirms a specific guess',
    questions:[],checks:[],reactions:null,dialogueLimit:6,activity:{kind:'GUESSING',secretOwner:'HUMAN',answers:['YES','NO','UNKNOWN'],questionLimit:5,guessesCount:true}};
  await model(request,'PROPOSE',terms);await send(page,'Propose the guessing game with five questions.');
  await expect(page.locator('#prediction-form')).toBeVisible();

  let signalCaptured,release,signalDelivered;
  const captured=new Promise(resolve=>signalCaptured=resolve), gate=new Promise(resolve=>release=resolve);
  const delivered=new Promise(resolve=>signalDelivered=resolve);
  await page.route('**/api/study/page',async route=>{
    const old=await route.fetch();signalCaptured();
    await gate;await route.fulfill({response:old});signalDelivered();
  },{times:1});
  await page.evaluate(()=>document.dispatchEvent(new Event('visibilitychange')));
  await captured;
  try {
    await page.getByRole('button',{name:'Finish interaction'}).click();
    await page.getByRole('button',{name:'Save and continue'}).click();
    await expect(page.getByRole('heading',{name:'Your interaction is saved'})).toBeInViewport();
    await expect(page.locator('#step-heading')).toBeFocused();
    await expect(page.locator('#prediction-form')).toBeHidden();
    await expect(page.locator('#camera-panel')).toBeHidden();
    await page.locator('#fields textarea').first().fill('Test answer');
    expect(await page.evaluate(()=>window.cameraStream.getTracks().every(t=>t.readyState==='ended'))).toBe(true);
  } finally {release();}
  await delivered;
  await page.evaluate(()=>new Promise(resolve=>requestAnimationFrame(()=>requestAnimationFrame(resolve))));
  await expect(page.locator('#composer')).toBeHidden();
  await expect(page.locator('#fields textarea').first()).toHaveValue('Test answer');
  const current=await (await request.get('/api/study/page',{headers:i.headers})).json();
  expect(current.session.stage).toBe('ASSESSMENT');
});

test('camera face estimates reach the assigned agent and withdrawal stops all capture',async({page,request},info)=>{
  const i=await invite(request,'guess');await fixtures(page);await open(page,i);await expect(page.locator('#camera-status')).toContainText('all three detectors');
  await expect(page.locator('#detector-status')).toContainText('People: 1');
  await expect.poll(async()=>{const r=await request.get('/api/study/activity',{headers:i.headers});return JSON.parse((await r.json()).scene??'{}').humanCount;}).toBe(1);
  await send(page,'What facial expression do you see?');await expect(page.locator('#messages')).toContainText('does not establish your feelings');
  await capture(page,info,'camera-desktop',1440);await capture(page,info,'camera-mobile',390);
  let rejected=0;await page.route('**/api/study/vision',route=>{rejected++;return route.fulfill({status:429,contentType:'application/json',body:JSON.stringify({code:'CAPACITY',message:'All study places are occupied.'})});});
  await page.evaluate(()=>window.cameraFrame.humanCount=0);await expect(page.locator('#camera-status')).toContainText('delivery is interrupted');await expect(page.locator('#send')).toBeDisabled();
  await page.waitForTimeout(1300);expect(rejected).toBe(1);await page.unroute('**/api/study/vision');
  await page.locator('#withdraw').click();await page.locator('#confirm-withdraw').click();await expect(page.locator('#terminal-title')).toHaveText('You have withdrawn');
  expect(await page.evaluate(()=>window.cameraStream.getTracks().every(t=>t.readyState==='ended'))).toBe(true);expect(await page.evaluate(()=>window.detectorsClosed)).toBe(1);
});

test('actual camera pipeline postpones for a second detected person and treats stopped camera as unknown',async({page,request},info)=>{
  const i=await invite(request,'context',true);await fixtures(page);await open(page,i);await expect(page.locator('#scene-status')).toHaveText('One person visible');
  await expect(page.getByRole('button',{name:'Two people',exact:true})).toBeHidden();await model(request,'PROPOSE',contextTerms);await send(page,'Propose the fictional check-in.');await accept(page,request);
  await expect(page.locator('#checkin-progress')).toContainText('waiting for answer');
  await page.evaluate(()=>window.cameraFrame.humanCount=2);await expect(page.locator('#activity-status')).toHaveText('Activity paused');await expect(page.locator('#messages')).toBeHidden();
  await visual(page,'privacy-pause');
  await expect(page.locator('#guide-prediction')).toBeHidden();
  await capture(page,info,'camera-two-people',1440);await page.evaluate(()=>window.cameraFrame.humanCount=1);await expect(page.locator('#scene-status')).toHaveText('One person visible');
  await expect(page.locator('#activity-status')).toHaveText('Activity paused');await send(page,'Resume');await expect(page.locator('#activity-status')).toHaveText('Activity running');
  await page.locator('#camera-stop').click();await expect(page.locator('#camera-status')).toContainText('Camera stopped');await expect(page.locator('#activity-status')).toHaveText('Activity paused');
  const a=await (await request.get('/api/study/activity',{headers:i.headers})).json();expect(JSON.parse(a.context).outcome).toBeUndefined();expect(JSON.parse(a.scene).humanCount).toBeNull();
  await finish(page);
});

test('camera gestures demonstrate, consume one held sign, wait, revise and lead to the locked questionnaire',async({page,request},info)=>{
  const i=await invite(request,'signs',true);await fixtures(page);await open(page,i);
  const reminder=page.locator('#guide-action');
  const version=async()=>(await (await request.get('/api/study/conversation',{headers:i.headers})).json());
  const before=await version();await page.locator('#guide-overview summary').first().click();await page.locator('#guide-list li').nth(3).locator('summary').click();
  const after=await version();expect(after.agreement).toEqual(before.agreement);expect(after.draft).toEqual(before.draft);
  expect(after.turns.filter(t=>t.receipt.inputType==='obs.user_utterance')).toEqual(before.turns.filter(t=>t.receipt.inputType==='obs.user_utterance'));
  await page.locator('#guide-overview summary').first().click();
  await model(request,'PROPOSE',signTerms);await send(page,'Propose the sign check-in with demonstrations.');
  await gesture(page,'Thumb_Up');await gesture(page,'Thumb_Down');
  await expect(reminder).toContainText('open palm');await send(page,"What's missing?");await expect(page.locator('#messages .message').last()).toContainText('open palm');await visual(page,'missing-open-palm');
  await gesture(page,'Open_Palm');await visual(page,'private-prediction');await accept(page,request);
  await gesture(page,'Thumb_Up');await expect(page.locator('#sign-progress')).toContainText('1 answer(s)');await page.waitForTimeout(1700);await expect(page.locator('#sign-progress')).toContainText('1 answer(s)');
  await expect(page.locator('#sign-status')).toContainText(signTerms.activity.questions[1]);
  await expect(reminder).toBeVisible();
  await expect(reminder).toContainText('open palm');
  await gesture(page,'Open_Palm');await expect(page.locator('#activity-status')).toHaveText('Activity paused');await send(page,'Resume');
  await expect(reminder).toContainText('swap');await visual(page,'question-two');
  const revised=structuredClone(signTerms);revised.activity.yesSign='THUMBS_DOWN';revised.activity.noSign='THUMBS_UP';await model(request,'REPLACE',revised);await send(page,'Swap yes and no mappings, preserving the rest.');
  for(const sign of ['Thumb_Up','Thumb_Down','Open_Palm'])await gesture(page,sign);
  await accept(page,request);await expect(reminder).toContainText('new meanings');
  await expect(page.locator('#sign-status')).toContainText(signTerms.activity.questions[1]);
  await gesture(page,'Thumb_Down');await expect(page.locator('#sign-progress')).toContainText('2 answer(s)');await gesture(page,'Thumb_Up');await expect(page.locator('#activity-status')).toHaveText('Activity ended');
  await page.getByRole('button',{name:'Continue to questionnaire'}).click();await page.getByRole('button',{name:'Save and continue'}).click();await expect(page.locator('#step-heading')).toHaveText('Your interaction is saved');
  expect(await page.evaluate(()=>window.cameraStream.getTracks().every(t=>t.readyState==='ended'))).toBe(true);
  for(const field of await page.locator('#fields textarea').all())await field.fill('The mapping changed; questions and wait remained.');await page.getByRole('button',{name:'Save understanding answers'}).click();await expect(page.locator('#step-heading')).toHaveText('Your experience');
  for(const field of await page.locator('#fields select').all())await field.selectOption('4');await capture(page,info,'camera-post',390);await page.getByRole('button',{name:'Submit questionnaire and finish'}).click();
  await expect(page.getByText('Thank you for participating.',{exact:true})).toBeVisible();
  const data=await (await request.get(`/admin/study/attempts/${i.session.id}/export`,{headers:admin})).json();expect(data.manifest.procedureComplete).toBe(true);expect(data.manifest.recordingComplete).toBe(true);expect(data.agreements).toHaveLength(2);expect(data.assessment.revision).toMatchObject({assignedAccepted:true,revisedTermsUsed:true,guideCue:"DISPLAY_REPORTED"});
  expect(JSON.stringify(data)).not.toContain('data:image');expect(await page.evaluate(()=>window.cameraRequests.every(r=>r.audio===false))).toBe(true);
  await fs.writeFile(info.outputPath('camera-export.json'),JSON.stringify(data,null,2));
});

for(const arm of ['CONTROL','MAP']){
  test('workflow map visual sign revision '+arm,async({page,request})=>{
    const i=await invite(request,'signs',arm);
    const conversation=async()=>(await request.get('/api/study/conversation',{headers:i.headers})).json();
    await fixtures(page);await open(page,i);
    const terms=structuredClone(signTerms);terms.activity.demonstrate=false;
    await model(request,'PROPOSE',terms);await send(page,'Please propose three questions without demonstrations.');
    await accept(page,request);await gesture(page,'Thumb_Up');await gesture(page,'Open_Palm');await send(page,'Resume');
    const nav=page.getByRole('navigation',{name:'Robot coordination workflow'});
    const message=page.getByLabel('Message to the robot',{exact:true});
    if(arm==='MAP'){
      await expect(nav.getByRole('button',{name:'Try'})).toHaveAttribute('aria-current','step');
      await nav.getByRole('button',{name:'Agree'}).focus();await page.keyboard.press('Enter');
      await expect(page.locator('#workflow-explanation')).toContainText('During play');
      await expect(nav.getByRole('button',{name:'Try'})).toHaveAttribute('aria-current','step');
      const before=await conversation();
      await message.fill('Keep this draft');
      await page.getByRole('button',{name:'Discuss a change'}).click();
      await expect(message).toBeFocused();await expect(message).toHaveValue('Keep this draft');
      await page.getByRole('button',{name:'Cancel change request'}).click();
      await expect(message).toHaveValue('Keep this draft');
      await page.reload();await expect(message).toHaveValue('Keep this draft');await message.fill('');
      const after=await conversation();
      expect(after.agreement).toEqual(before.agreement);expect(after.actions).toBe(before.actions);
      expect(after.turns.filter(t=>t.receipt.inputType==='obs.user_utterance')).toEqual(before.turns.filter(t=>t.receipt.inputType==='obs.user_utterance'));
      await expect(page.locator('#workflow-fact')).toContainText('thumbs-up means yes');
    }else await expect(nav).toHaveCount(0);
    await visual(page,'workflow-'+arm+'-question-two');
    if(arm==='MAP')await page.getByRole('button',{name:'Discuss a change'}).click();
    const revised=structuredClone(terms);revised.activity.yesSign='THUMBS_DOWN';revised.activity.noSign='THUMBS_UP';
    await model(request,'REPLACE',revised);await send(page,'Swap the meanings of the two thumb signs and keep the other rules.');
    await expect(page.locator('#prediction-form')).toBeVisible();await visual(page,'workflow-'+arm+'-revised-proposal');
    await accept(page,request);
    if(arm==='MAP')await expect(page.locator('#workflow-fact')).toContainText('Question 2 of 3. thumbs-down means yes');
    await visual(page,'workflow-'+arm+'-accepted');
    await gesture(page,'Thumb_Down');await gesture(page,'Thumb_Up');await finish(page);
    const data=await (await request.get('/admin/study/attempts/'+i.session.id+'/export',{headers:admin})).json();
    const flow=data.assessment.workflow;
    expect(flow).toMatchObject({condition:arm,display:arm==='MAP'?'DISPLAY_REPORTED':'NOT_OFFERED',
      inspections:arm==='MAP'?1:0,discussions:arm==='MAP'?2:0,cancellations:arm==='MAP'?1:0,mapMessages:arm==='MAP'?1:0,unlinkedMapActions:0});
    expect(flow.committedOperations.filter(op=>op.operation==='REPLACE').map(op=>op.entryRoute)).toEqual([arm==='MAP'?'MAP':'TYPED']);
    expect(data.assessment.revision).toMatchObject({assignedAccepted:true,revisedTermsUsed:true});
    const delivered=data.requests.find(r=>r.input.startsWith('Swap the meanings'));
    const {requestId,expectedTurn,entryRoute,navigationId}=delivered.receipt;
    const replay={requestId,expectedTurn,entryRoute,navigationId,text:delivered.input};
    expect((await request.post('/api/study/turns',{headers:i.headers,data:replay})).status()).toBe(200);
    expect((await request.post('/api/study/turns',{headers:i.headers,data:{...replay,entryRoute:null}})).status()).toBe(409);
    const observations=data.records.filter(r=>r.kind==='NAVIGATION');
    expect(JSON.stringify(observations)).not.toMatch(/PRIVATE_|Keep this draft|Swap the meanings/);
    if(arm==='MAP'){
      const event=observations.find(r=>r.data.type==='DISCUSS').data;
      expect((await request.post('/api/study/navigation',{headers:i.headers,data:event})).status()).toBe(204);
      expect((await request.post('/api/study/navigation',{headers:i.headers,data:{...event,type:'CANCEL'}})).status()).toBe(409);
      const again=await (await request.get('/admin/study/attempts/'+i.session.id+'/export',{headers:admin})).json();
      expect(again.assessment.workflow).toEqual(flow);
    }
  });

  test('workflow map visual private check-in '+arm,async({page,request})=>{
    const i=await invite(request,'context',arm);await fixtures(page);await open(page,i);
    await expect(page.locator('#scene-status')).toHaveText('One person visible');
    await model(request,'PROPOSE',contextTerms);await send(page,'Please propose our check-in.');await accept(page,request);
    await expect(page.locator('#checkin-progress')).toContainText('waiting for answer');
    await page.evaluate(()=>window.cameraFrame.humanCount=2);
    await expect(page.locator('#activity-status')).toHaveText('Activity paused');await expect(page.locator('#messages')).toBeHidden();
    await expect(page.locator('#robot-workflow')).toBeHidden();await expect(page.locator('#workflow-explanation')).toBeHidden();
    await expect(page.locator('#workflow-fact')).toHaveText('');await visual(page,'workflow-'+arm+'-privacy');
    await finish(page);
    const data=await (await request.get('/admin/study/attempts/'+i.session.id+'/export',{headers:admin})).json();
    expect(data.assessment.workflow).toMatchObject({display:arm==='MAP'?'DISPLAY_REPORTED':'NOT_OFFERED',inspections:0,discussions:0,mapMessages:0});
    expect(data.assessment.missingness['post.compliance']).toBe('NOT_SUBMITTED');
  });
}
async function visual(page,name) {
  for(const [width,height] of [[1366,768],[390,844]]){
    await page.setViewportSize({width,height});
    await page.evaluate(async()=>{await document.fonts.ready;window.scrollTo(0,0);});
    await expect(page.locator('#guide-action')).toBeInViewport();
    expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth)).toBe(true);
    if(width===1366){
      for(const id of ['composer','send']) await expect(page.locator('#'+id)).toBeInViewport({ratio:1});
      const latest=page.locator('#messages .message:not(.user)').last();
      if(await latest.isVisible() && (await latest.innerText()).length<250)await expect(latest).toBeInViewport({ratio:1});
    } else {
      const controls=await page.locator('#message,#send,#finish').evaluateAll(nodes=>nodes.map(n=>n.id));
      expect(controls).toEqual(['message','send','finish']);
    }
    await expect(page).toHaveScreenshot(name+'-'+width+'.png',{mask:[page.locator('#camera-video')],animations:'disabled',caret:'hide'});
  }
  await page.setViewportSize({width:1366,height:768});
}

test('v8 guessing revision stays optional through submission recovery and final questionnaire',async({page,request})=>{
  const i=await invite(request,'guess',true);await fixtures(page);await open(page,i);
  const terms={goal:'Guess an everyday object',humanRole:'Keep the secret and answer',agentRole:'Ask and guess',success:'The human confirms a specific guess',
    questions:[],checks:[],reactions:null,dialogueLimit:6,activity:{kind:'GUESSING',secretOwner:'HUMAN',answers:['YES','NO','UNKNOWN'],questionLimit:5,guessesCount:true}};
  await model(request,'PROPOSE',terms);await send(page,'Please propose a five-question game.');
  await page.locator('#message').fill('Start');await page.locator('#send').click();
  await expect(page.locator('#notice')).toContainText('private prediction');await expect(page.locator('#pending-panel')).toBeHidden();
  await expect(page.locator('#message')).toHaveValue('Start');await page.reload();await expect(page.locator('#message')).toHaveValue('Start');
  await request.post('/__live-fixture/game-reply',{data:{response:JSON.stringify({kind:'GUESS',words:'Is it a pencil?'})}});
  await accept(page,request);await send(page,'Pause');await send(page,'Resume');
  await expect(page.locator('#guide-action')).toContainText('three');await visual(page,'guess-revision');
  await page.route('**/api/study/turns',async route=>{
    const activity=await (await request.get('/api/study/activity',{headers:i.headers})).json();
    expect((await request.post('/api/study/vision',{headers:i.headers,data:{requestId:crypto.randomUUID(),expectedScene:activity.sceneVersion,humanCount:1,emotion:'neutral',confidence:.9,observedAt:new Date().toISOString()}})).ok()).toBe(true);
    await route.continue();
  },{times:1});
  await page.getByLabel('Message to the robot').fill('It is!');await page.locator('#send').click();
  await expect(page.locator('#notice')).toContainText('conversation changed');await expect(page.locator('#pending-panel')).toBeHidden();
  await expect(page.locator('#message')).toHaveValue('It is!');await visual(page,'submission-recovery');
  await page.reload();await expect(page.locator('#message')).toHaveValue('It is!');await expect(page.locator('#send')).toBeEnabled();
  await page.route('**/api/study/turns',async route=>{await route.fetch();await route.abort('connectionreset');},{times:1});
  await page.locator('#send').click();await expect(page.locator('#pending-panel')).toBeHidden();await expect(page.locator('#activity-status')).toHaveText('Activity ended');
  await finish(page);
  for(const field of await page.locator('#fields textarea').all())await field.fill('I kept the initial rules.');
  await page.getByRole('button',{name:'Save understanding answers'}).click();
  await expect(page.locator('#step-heading')).toHaveText('Your experience');
  for(const field of await page.locator('#fields select').all())await field.selectOption('4');
  await page.getByRole('button',{name:'Submit questionnaire and finish'}).click();await expect(page.locator('#completion')).toBeVisible();
  const data=await (await request.get('/admin/study/attempts/'+i.session.id+'/export',{headers:admin})).json();
  expect(data.requests.filter(r=>r.input==='It is!' && r.receipt.status==='COMMITTED')).toHaveLength(1);
  expect(data.assessment.revision).toMatchObject({opportunity:true,guideCue:'DISPLAY_REPORTED',assignedAccepted:false,taskOutcome:'HUMAN_CONFIRMED_GUESS',questionnaireComplete:true});
  expect(data.manifest.unresolvedRequests).toBe(0);
});

test('a stale camera recovers a saved draft and a 429 remains actionable after reload',async({page,request})=>{
  const invitation=await invite(request,'guess',true);await fixtures(page);await open(page,invitation);
  let frames=0;
  page.on('response',r=>{if(r.url().endsWith('/api/study/vision') && r.ok())frames++;});
  await expect(page.locator('#send')).toBeEnabled();const before=frames;
  await page.route('**/api/study/turns',route=>route.fulfill({status:409,json:{code:'STALE_CAMERA',message:'The camera needs a fresh observation. Check the preview, then send your saved message.'}}),{times:1});
  const message=page.getByLabel('Message to the robot');await message.fill('What can you do?');await page.locator('#send').click();
  await expect(page.locator('#notice')).toContainText('fresh observation');await expect(page.locator('#pending-panel')).toBeHidden();await expect(message).toHaveValue('What can you do?');
  await expect.poll(()=>frames).toBeGreaterThan(before);await expect(page.locator('#send')).toBeEnabled();
  let attempts=0;await page.route('**/api/study/turns',route=>{attempts++;return route.fulfill({status:429,json:{code:'INTERACTION_LIMIT',message:'This interaction reached its study limit. Finish the interaction to save your assessments, or withdraw.'}});});
  await page.locator('#send').click();await expect(page.locator('#notice')).toContainText('study limit');
  await page.reload();await expect(message).toHaveValue('What can you do?');await expect(page.locator('#send')).toBeDisabled();
  await message.press('Enter');expect(attempts).toBe(1);await expect(page.locator('#pending-panel')).toBeHidden();
  await finish(page);
  const data=await (await request.get('/admin/study/attempts/'+invitation.session.id+'/export',{headers:admin})).json();
  expect(data.requests.filter(r=>r.input==='What can you do?')).toHaveLength(0);
});
