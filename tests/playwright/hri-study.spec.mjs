import {test,expect} from './fixtures/offline-ui-assets.mjs';

const admin={'X-Prometheus-Admin-Token':process.env.PROMETHEUS_ADMIN_TOKEN};
const headers=i=>({'X-Prometheus-Study-Token':i.token});
const agreement={goal:'Guess a familiar item',humanRole:'Ask questions and guess',agentRole:'Keep the secret and answer',success:'A correct guess before the budget ends',questions:[],checks:[],reactions:null,dialogueLimit:4,
  activity:{kind:'CARE_GAME',secretOwner:'ROBOT',limit:3,clues:true,clueCost:0,clueSign:null,acknowledgement:null,revealAtEnd:false}};
const update=operation=>JSON.stringify({operation,agreement:operation==='PROPOSE'?agreement:null,reply:{speech:'Review the rules.'}});
const move=(operation,property='',guess='')=>JSON.stringify({operation,property,negative:false,guess});
async function invitation(request){
  expect(process.env.PROMETHEUS_ADMIN_TOKEN,'Run through the isolated acceptance runner').toBeTruthy();
  const r=await request.post('/admin/study/attempts',{headers:admin,data:{mode:'SYNTHETIC',scenario:'L1'}});expect(r.ok()).toBeTruthy();return r.json();
}
async function get(request,i,route){const r=await request.get('/api/study/'+route,{headers:headers(i)});expect(r.ok()).toBeTruthy();return r.json();}
async function configure(request){
  expect((await request.post('/__live-fixture/study-script',{data:{replies:{
    'Propose a game without starting.':update('PROPOSE'),'I accept the saved proposal. Start now.':update('START'),
    'Is it an animal?':move('QUESTION','animal'),'Does it have a handle?':move('QUESTION','has_handle'),'Is it a cup?':move('GUESS','','cup')
  },delayMillis:0}})).ok()).toBeTruthy();
}
async function enter(page,i){
  await page.goto('/hri-study/');await page.getByLabel('Session invitation').fill(i.token);await page.getByRole('button',{name:'Start or resume session'}).click();
  await expect(page.locator('#heading')).toHaveAttribute('data-session',i.session.id);
}
async function prepare(page,i){
  await enter(page,i);await page.getByRole('checkbox').check();await page.getByRole('button',{name:'Continue with synthetic test'}).click();
  await page.locator('[name="pre.background"]').selectOption('OTHER_STUDENT');await page.locator('[name="pre.experience"]').selectOption('4');
  await page.getByRole('button',{name:'Save and continue',exact:true}).click();
  await expect(page.locator('#form-heading')).toHaveText('Your initial intention');
  await expect(page.locator('#task-card')).toContainText('The robot chooses a familiar object');
  await page.locator('#fields textarea').fill('PRIVATE_INTENTION');await page.getByRole('button',{name:'Save and continue',exact:true}).click();
  await expect(page.locator('#form-heading')).toHaveText('Your private preparation');
  await page.locator('#fields textarea').fill('PRIVATE_PREPARATION');await page.getByRole('button',{name:'Begin coordination'}).click();
  await expect(page.getByRole('button',{name:'Send message',exact:true})).toBeEnabled();
}
async function say(page,text){
  await page.getByLabel('Message to the robot',{exact:true}).fill(text);await page.getByRole('button',{name:'Send message',exact:true}).click();
  await expect(page.getByLabel('Message to the robot',{exact:true})).toHaveValue('');await expect(page.getByRole('button',{name:'Send message',exact:true})).toBeEnabled();
}
async function finish(page){
  await page.getByRole('button',{name:'Finish coordination',exact:true}).click();await page.getByRole('button',{name:'Save and continue privately'}).click();
  await expect(page.locator('#form-heading')).toHaveText('Private readiness and final configuration');
  await page.locator('[name="l1.readiness"]').selectOption('READY');await page.locator('[name="l1.confidence"]').selectOption('4');
  await page.getByRole('button',{name:'Save readiness and freeze configuration'}).click();
  await expect(page.locator('#form-heading')).toHaveText('Your experience before simulation');
  for(const field of await page.locator('#fields select').all())await field.selectOption('4');
  await page.getByRole('button',{name:'Lock questionnaire and finish'}).click();await expect(page.locator('#completion')).toBeVisible();
}
async function screenshot(page,info,name,width,height){
  await page.setViewportSize({width,height});expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth)).toBe(true);
  await page.screenshot({path:info.outputPath(name+'.png'),fullPage:true});
}
test('V2 shared cockpit completes L1, freezes readiness and locks post before arena',async({page,request},info)=>{
  const errors=[];page.on('pageerror',e=>errors.push(e.message));const i=await invitation(request);await configure(request);
  await page.addInitScript(()=>{localStorage.setItem('valerian.behaviourView','details');localStorage.setItem('valerian.mode','GPT_LIVE');});
  await prepare(page,i);
  await expect(page.locator('valerian-camera-preview')).toHaveCount(1);await expect(page.locator('valerian-text-conversation')).toHaveCount(1);await expect(page.locator('valerian-behaviour-board')).toHaveCount(1);
  await expect(page.locator('[data-testid="behaviour-state-board"]')).toHaveAttribute('data-behaviour-view','robot');
  await expect(page.locator('audio, [id*="microphone"], #latest_behaviour_event, #mode_selector')).toHaveCount(0);
  const before=await get(request,i,'session');
  await page.getByRole('button',{name:'Explore',exact:true}).click();await page.getByRole('button',{name:'Agree',exact:true}).click();
  await page.getByRole('button',{name:'Study help',exact:true}).click();await page.getByRole('button',{name:'Close study help'}).click();
  expect((await get(request,i,'session')).turnVersion).toBe(before.turnVersion);
  await say(page,'Propose a game without starting.');await expect(page.locator('#prediction-form')).toBeVisible();
  const transcript=await page.locator('#messages .demo-message').allTextContents();
  expect(transcript.findIndex(t=>t.includes('Propose a game without starting.'))).toBeLessThan(transcript.findIndex(t=>t.includes('Proposed task:')));
  await page.getByRole('button',{name:'Details',exact:true}).click();await expect(page.locator('[data-testid="behaviour-state-board"]')).toHaveAttribute('data-behaviour-view','details');
  await page.getByRole('button',{name:'Robot',exact:true}).click();
  await screenshot(page,info,'cockpit-desktop',1366,768);await screenshot(page,info,'cockpit-narrow',390,844);
  await page.getByRole('button',{name:'Skip prediction'}).click();await say(page,'I accept the saved proposal. Start now.');
  const opening=JSON.parse((await get(request,i,'activity')).game);expect(opening.spent).toBe(0);
  await expect(page.getByRole('button',{name:'Start camera',exact:true})).toBeDisabled();
  await say(page,'Is it an animal?');await say(page,'Does it have a handle?');
  await page.reload();await expect(page.locator('#heading')).toHaveAttribute('data-session',i.session.id);
  expect(JSON.parse((await get(request,i,'activity')).game).roundId).toBe(opening.roundId);
  await expect(page.locator('[data-testid="behaviour-state-board"]')).toHaveAttribute('data-behaviour-view','robot');
  await say(page,'Is it a cup?');await expect(page.locator('#messages')).toContainText('Correct!');
  expect(JSON.parse((await get(request,i,'activity')).game).outcome).toBe('SOLVED');
  expect((await request.get('/api/study/arena/eligibility',{headers:headers(i)})).status()).toBe(409);
  const other=await invitation(request),conversation=await get(request,i,'conversation');
  expect((await request.get('/api/study/turns/'+conversation.turns[0].receipt.requestId,{headers:headers(other)})).status()).toBe(404);
  expect((await request.get('/admin/study/attempts/'+i.session.id+'/export',{headers:headers(i)})).status()).toBe(401);
  await finish(page);const done=await get(request,i,'session');expect(done.stage).toBe('COMPLETE');expect(done.primaryFreezeId).toBeTruthy();expect(done.postLockId).toBeTruthy();
  expect((await get(request,i,'arena/eligibility')).eligible).toBe(true);
  const exported=await (await request.get('/admin/study/attempts/'+i.session.id+'/export',{headers:admin})).json();
  expect(exported.agreements).toHaveLength(1);expect(errors).toEqual([]);
});

test('V2 interrupted send retains its identity and draft through reload; finish stays reachable',async({page,request})=>{
  const i=await invitation(request);await configure(request);await prepare(page,i);
  let captured;await page.route('**/api/study/turns',async route=>{captured=route.request().postDataJSON();await route.abort('failed');});
  await page.getByLabel('Message to the robot',{exact:true}).fill('Propose a game without starting.');await page.getByRole('button',{name:'Send message',exact:true}).click();
  await expect(page.getByRole('button',{name:'Send original submission'})).toBeVisible();
  await expect(page.getByLabel('Message to the robot',{exact:true})).toHaveValue('Propose a game without starting.');
  await page.unroute('**/api/study/turns');await page.reload();await expect(page.getByRole('button',{name:'Send original submission'})).toBeVisible();
  const response=page.waitForResponse(r=>r.url().endsWith('/api/study/turns')&&r.request().method()==='POST');
  await page.getByRole('button',{name:'Send original submission'}).click();expect((await response).request().postDataJSON().requestId).toBe(captured.requestId);
  await expect(page.locator('#pending-panel')).toBeHidden();expect((await get(request,i,'conversation')).turns).toHaveLength(1);
  await finish(page);expect((await get(request,i,'arena/eligibility')).eligible).toBe(false);
});


test('V2 operations balances three levels and keeps erasure behind the operator credential',async({page,request})=>{
  await page.goto('/hri-study/operator.html');await page.getByLabel('Operator credential').fill(process.env.PROMETHEUS_ADMIN_TOKEN);
  await page.getByRole('button',{name:'Open operations'}).click();await page.getByText('Create a cohort',{exact:true}).click();
  await page.getByLabel('Cohort name').fill('V2 cockpit acceptance');await page.getByRole('button',{name:'Create cohort',exact:true}).click();
  await expect(page.getByLabel('Cohort',{exact:true}).locator('option:checked')).toHaveText('V2 cockpit acceptance');
  const cohort=await page.locator('#cohort-select').inputValue();await page.getByRole('button',{name:'Create invitations',exact:true}).click();
  await expect(page.locator('#attempt-rows tr')).toHaveCount(3);
  expect(await page.locator('#attempt-rows tr td:nth-child(3)').allTextContents()).toEqual(expect.arrayContaining(['L1','L2','L3']));
  expect((await request.delete('/admin/study/cohorts/'+cohort)).status()).toBe(401);
  page.once('dialog',dialog=>dialog.accept());await page.getByRole('button',{name:'Delete cohort',exact:true}).click();
  await expect(page.locator('#cohort-select')).toHaveValue('');
  await page.setViewportSize({width:390,height:844});expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth)).toBe(true);
});
