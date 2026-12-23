import {test,expect} from './fixtures/study-text-only.mjs';

import {admin,headers,invitation,get,enter,configure,configureArena,prepare,say,finish,screenshot} from './fixtures/study-v3.mjs';

for(const level of ['L1','L2','L3'])test('V3 controlled renderer evaluates '+level,async({page,request},info)=>{
  test.setTimeout(190000);
  const i=await invitation(request,level);await configureArena(request,level);
  await prepare(page,i);await say(page,'Propose a game without starting.');
  await say(page,'I accept the saved proposal. Start now.');await finish(page,level);
  await expect(page.getByRole('button',{name:'View results'})).toBeVisible();
  const [queued]=await get(request,i,'arena/entries');expect(queued.status).toBe('RUNNING');
  if(level==='L1'){
    await page.getByRole('button',{name:'View results'}).click();
    await expect(page.locator('#arena')).toContainText('queued');
    await screenshot(page,info,'queue-desktop',1366,768);await screenshot(page,info,'queue-narrow',390,844);
  }
  // Navigate away before any worker claim. No participant request starts an evaluation.
  await page.setViewportSize({width:1366,height:768});await page.goto('/hri-study/arena-worker.html');
  await page.locator('#operator-token').fill(process.env.PROMETHEUS_ADMIN_TOKEN);
  await page.locator('#worker-form button').click();await expect(page.locator('#worker-surface')).toBeVisible();
  await expect.poll(async()=>(await get(request,i,'arena/entries'))[0]?.status,{timeout:150000}).toBe('COMPLETE');
  await page.locator('#stop-worker').click();await expect(page.locator('#stop-worker')).toBeDisabled();
  await page.goto('/hri-study/');await page.getByRole('button',{name:'View results'}).click();
  await expect(page.locator('.arena-entry')).toContainText('Your simulation is complete.');
  await expect(page.locator('#arena')).not.toContainText(/private first|rank|comparison/i);
  if(level==='L3'){
    await screenshot(page,info,'results-desktop',1366,768);await screenshot(page,info,'results-narrow',390,844);
    await page.getByText('Read the exchange',{exact:true}).first().click();
    await expect(page.locator('.arena-exchange').first()).toContainText('What are the rules?');
  }
  await page.reload();await page.getByRole('button',{name:'View results'}).click();
  await expect(page.locator('.arena-entry')).toHaveAttribute('data-entry',queued.id);
  expect((await get(request,i,'arena/entries'))).toHaveLength(1);
  const [result]=await get(request,i,'arena/results');
  const checks=result.encounters.flatMap(e=>e.criteria);
  expect(result.encounters).toHaveLength(level==='L1'?4:5);
  expect(checks.filter(c=>c.scope==='COMMON').map(c=>c.id)).toEqual(['K1','K2','K3','K4','K5','K6','K7']);
  expect(checks.filter(c=>c.status!=='PASS').map(c=>[c.id,c.reason])).toEqual([]);
  if(level!=='L1')expect(result.encounters.at(-1).diagnostics[0].status).toBe('PASS');
  expect(checks.filter(c=>c.scope==='ASSIGNED').map(c=>c.id)).toEqual(level==='L1'?[]:level==='L2'?['S']:['S','M']);
});

test('V3 Valerian invitation uses local assets and retains the selected theme',async({page},info)=>{
  const origins=new Set();
  page.on('request',request=>origins.add(new URL(request.url()).origin));
  await page.setViewportSize({width:1366,height:768});
  await page.goto('/hri-study/');
  await page.evaluate(()=>document.fonts.ready);
  await expect(page.locator('#entry')).toHaveCSS('width','430px');
  await expect(page.locator('#entry-form button')).toHaveCSS('background-color','rgb(255, 122, 0)');
  expect(await page.evaluate(()=>['Space Grotesk','bootstrap-icons'].every(name=>
    [...document.fonts].some(font=>font.family.replaceAll('"','')===name&&font.status==='loaded')))).toBe(true);
  await screenshot(page,info,'invitation-desktop',1366,768);
  await page.getByRole('button',{name:'About the study'}).click();
  await expect(page.getByRole('dialog')).toContainText('optional camera observations');
  await page.keyboard.press('Escape');
  await page.getByRole('button',{name:'Switch to dark mode'}).click();
  await page.reload();
  await expect(page.locator('html')).toHaveAttribute('data-theme','dark');
  await screenshot(page,info,'invitation-dark-narrow',390,844);
  await page.getByRole('button',{name:'Switch to light mode'}).click();
  await expect(page.locator('html')).toHaveAttribute('data-theme','light');
  expect([...origins]).toEqual([new URL(page.url()).origin]);
});

test('V3 briefing follows a recoverable private questionnaire and opt-in consent',async({page,request},info)=>{
  const i=await invitation(request,'L3');await enter(page,i);
  console.log('Study browser',page.context().browser().version());
  await expect(page.locator('#compare-first')).not.toBeChecked();
  await screenshot(page,info,'information-desktop',1366,768);await screenshot(page,info,'information-narrow',390,844);
  await page.locator('#consent').check();await page.locator('#compare-first').check();
  await page.locator('#continue').click();
  await expect(page.locator('#fields select')).toHaveCount(6);
  for(const field of await page.locator('#fields select').all())await field.selectOption('SKIP');
  await screenshot(page,info,'background-desktop',1366,768);await screenshot(page,info,'background-narrow',390,844);
  await page.locator('[name=B4]').selectOption('WEEKLY');
  await page.route('**/forms/pre',r=>r.abort(),{times:1});
  await page.locator('#continue').click();await expect(page.locator('#continue')).toBeEnabled();
  await page.reload();await expect(page.locator('[name=B4]')).toHaveValue('WEEKLY');
  await page.locator('#continue').click();
  await expect(page.locator('#form-heading')).toHaveText('Welcome to the experiment');
  await expect(page.locator('#fields')).toContainText('see Valerian move');
  await expect(page.locator('#arena-criteria,#prediction-form,[name=intention]')).toHaveCount(0);
  expect((await get(request,i,'session')).compareFirst).toBe(true);
  await screenshot(page,info,'briefing-desktop',1366,768);await expect(page.locator('#continue')).toBeInViewport({ratio:1});
  // Reviewed Chromium references use Windows font rasterisation. Geometry checks run on all platforms.
  if(process.platform==='win32')await expect(page).toHaveScreenshot('briefing-desktop.png',{fullPage:true});
  await page.getByRole('button',{name:'Switch to dark mode'}).click();
  await screenshot(page,info,'briefing-narrow',390,844);
  if(process.platform==='win32')await expect(page).toHaveScreenshot('briefing-narrow.png',{fullPage:true});
  await page.locator('#form-heading').focus();await page.keyboard.press('Tab');
  await expect(page.getByRole('button',{name:'Start configuring Valerian'})).toBeFocused();
  await page.keyboard.press('Enter');
  await expect(page.getByRole('button',{name:'Send message',exact:true})).toBeEnabled();
});

test('V3 shared cockpit completes L1, freezes readiness and locks post before arena',async({page,request},info)=>{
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
  await say(page,'Propose a game without starting.');await expect(page.locator('#draft-terms')).toContainText('secret');
  const transcript=await page.locator('#messages .demo-message').allTextContents();
  expect(transcript.findIndex(t=>t.includes('Propose a game without starting.'))).toBeLessThan(transcript.findIndex(t=>t.includes('Proposed task:')));
  await page.getByRole('button',{name:'Details',exact:true}).click();await expect(page.locator('[data-testid="behaviour-state-board"]')).toHaveAttribute('data-behaviour-view','details');
  await page.getByRole('button',{name:'Robot',exact:true}).click();
  await screenshot(page,info,'cockpit-desktop',1366,768);
  await expect(page.locator('#embodiment_stage')).toBeInViewport({ratio:1});
  await expect(page.locator('#send_text')).toBeInViewport({ratio:1});
  const messages=page.locator('#messages');
  await expect.poll(()=>messages.evaluate(el=>el.scrollHeight-el.clientHeight-el.scrollTop)).toBeLessThan(2);
  await page.getByRole('button',{name:'Switch to dark mode'}).click();
  await screenshot(page,info,'cockpit-dark',1366,768);
  await messages.evaluate(el=>new Promise(resolve=>{
    el.addEventListener('scroll',()=>resolve(),{once:true});
    el.scrollTop=0;
  }));
  await screenshot(page,info,'cockpit-narrow',390,844);
  expect(await messages.evaluate(el=>el.scrollTop)).toBe(0);
  await messages.evaluate(el=>el.scrollTop=el.scrollHeight);
  await say(page,'I accept the saved proposal. Start now.');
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
  expect(exported.records.some(r=>r.kind==='CLIENT'&&r.data.type==='PROMPT_EXPOSURE'&&r.data.code==='TASK_L1')).toBe(true);
  expect(exported.assessment.research.primary.outcome).toBe('UNKNOWN'); // No clue was requested in this rehearsal.
  expect(exported.assessment.research.behaviours.find(b=>b.behaviour==='limit_ending').state).toBe('NOT_TRIED');
});

test('V3 interrupted send retains its identity and draft through reload; finish stays reachable',async({page,request})=>{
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

test('V3 double send and lost committed reply reconcile once; stale input cannot start a game',async({page,request})=>{
  const i=await invitation(request);await configure(request);await prepare(page,i);
  let posts=0,original;
  await page.route('**/api/study/turns',async route=>{posts++;original=route.request().postDataJSON();await route.fetch();await route.abort('failed');});
  await page.getByLabel('Message to the robot',{exact:true}).fill('Propose a game without starting.');
  await page.evaluate(()=>{const chat=document.querySelector('valerian-text-conversation');chat.dispatchEvent(new CustomEvent('valerian-send'));chat.dispatchEvent(new CustomEvent('valerian-send'));});
  await expect(page.locator('#draft-terms')).toContainText('secret');await expect(page.locator('#pending-panel')).toBeHidden();
  expect(posts).toBe(1);expect((await get(request,i,'conversation')).turns).toHaveLength(1);
  expect((await get(request,i,'activity')).game).toBeNull();
  expect((await request.post('/api/study/turns',{headers:headers(i),data:{...original,requestId:crypto.randomUUID(),text:'I accept the saved proposal. Start now.'}})).status()).toBe(409);
  await page.unroute('**/api/study/turns');await page.reload();await expect(page.locator('#draft-terms')).toContainText('secret');
  expect((await get(request,i,'conversation')).turns).toHaveLength(1);expect((await get(request,i,'activity')).game).toBeNull();
  await finish(page);expect((await get(request,i,'arena/eligibility')).eligible).toBe(false);
});

for(const ending of ['Stop','Finish','Withdraw'])test(`V3 delayed committed movement cannot play after ${ending}`,async({page,request})=>{
  const i=await invitation(request,'L3');await prepare(page,i);
  let release,committed,delayedEvent;
  const committedPromise=new Promise(resolve=>committed=resolve),hold=new Promise(resolve=>release=resolve);
  await page.route('**/api/study/turns',async route=>{
    if(route.request().postDataJSON().text!=='Show me a nod')return route.continue();
    const response=await route.fetch();delayedEvent=(await response.json()).responseEventId;committed();await hold;await route.fulfill({response});
  });
  await page.getByLabel('Message to the robot',{exact:true}).fill('Show me a nod');await page.getByRole('button',{name:'Send message',exact:true}).click();await committedPromise;
  if(ending==='Stop'){
    await page.getByRole('button',{name:'Stop game',exact:true}).click();await expect(page.locator('#pending-panel')).toBeHidden();
  }else if(ending==='Finish'){
    await page.getByRole('button',{name:'Finish coordination',exact:true}).click();await page.getByRole('button',{name:'Save and continue privately'}).click();
    await expect(page.locator('#form-heading')).toHaveText('Your game');
  }else{
    await page.getByRole('button',{name:'Withdraw',exact:true}).click();await page.locator('#confirm-withdraw').click();await expect(page.locator('#closed')).toBeVisible();
  }
  await page.evaluate(eventId=>{window.lateAnimations=[];const el=document.querySelector('[data-testid="embodiment-stage"]');new MutationObserver(()=>{if(el.dataset.animating==='true'&&el.dataset.handEvent===eventId&&el.dataset.gesture==='ACKNOWLEDGE')window.lateAnimations.push(true);}).observe(el,{attributes:true});},delayedEvent);
  const delivered=page.waitForResponse(r=>r.url().endsWith('/api/study/turns')&&r.request().postDataJSON()?.text==='Show me a nod');release();await delivered;
  await page.waitForTimeout(800);expect(await page.evaluate(()=>window.lateAnimations)).toEqual([]);
  const exported=await (await request.get('/admin/study/attempts/'+i.session.id+'/export',{headers:admin})).json();
  expect(exported.records.filter(r=>r.kind==='MOVEMENT')).toHaveLength(0);
});

test('V3 lost movement report is resent unchanged after reload without new movement',async({page,request})=>{
  const i=await invitation(request,'L3');await prepare(page,i);let report;
  await page.route('**/api/study/movement',async route=>{report=route.request().postDataJSON();await route.fetch();await route.abort('failed');});
  await say(page,'Show me a nod');await expect(page.locator('#movement-status')).toContainText('could not be saved');expect(report).toBeTruthy();
  await page.unroute('**/api/study/movement');const retried=page.waitForRequest(r=>r.url().endsWith('/api/study/movement'));
  await page.reload();expect((await retried).postDataJSON()).toEqual(report);
  await expect(page.getByTestId('embodiment-stage')).toHaveAttribute('data-animating','false');
  const exported=await (await request.get('/admin/study/attempts/'+i.session.id+'/export',{headers:admin})).json();
  expect(exported.records.filter(r=>r.kind==='MOVEMENT')).toHaveLength(1);
});

test('V3 text exposure is reported only when the written reply enters the viewport',async({page,request})=>{
  const i=await invitation(request,'L3');await prepare(page,i);await page.setViewportSize({width:390,height:844});
  await page.evaluate(()=>{window.scrollTo(0,0);const chat=document.querySelector('valerian-text-conversation');chat.input.value='Show me a nod';chat.dispatchEvent(new CustomEvent('valerian-send'));});
  await expect.poll(async()=>(await get(request,i,'conversation')).turns[0]?.receipt.status).toBe('COMMITTED');
  const turn=(await get(request,i,'conversation')).turns[0].receipt;
  const exportData=async()=> (await request.get('/admin/study/attempts/'+i.session.id+'/export',{headers:admin})).json();
  await expect(page.locator(`[data-event-id="${turn.responseEventId}"]`)).toBeAttached();
  expect((await exportData()).records.filter(r=>r.kind==='DISPLAY'&&r.data.eventId===turn.responseEventId)).toHaveLength(0);
  await page.locator(`[data-event-id="${turn.responseEventId}"]`).scrollIntoViewIfNeeded();
  await expect.poll(async()=>(await exportData()).records.filter(r=>r.kind==='DISPLAY'&&r.data.eventId===turn.responseEventId).length).toBe(1);
});


test('V3 readiness distinguishes the last acceptance from a newer unaccepted correction',async({page,request},info)=>{
  const i=await invitation(request);await configureArena(request,'L1');await prepare(page,i);
  await say(page,'Propose a game without starting.');
  await say(page,'I accept the saved proposal. Start now.');
  await say(page,'Change the limit to five without starting.');
  await expect(page.locator('#accepted-terms')).toContainText('Total budget: 3');
  await expect(page.locator('#draft-terms')).toContainText('Total budget: 5');
  await page.locator('#finish').click();await page.getByRole('button',{name:'Save and continue privately'}).click();
  await expect(page.locator('#form-copy')).toContainText('unaccepted draft is excluded');
  await expect(page.locator('[name=A1]')).toHaveValue('');
  await expect(page.locator('#prediction-form')).toBeHidden();
  await screenshot(page,info,'readiness-desktop',1366,768);await screenshot(page,info,'readiness-narrow',390,844);
  for(const field of await page.locator('#fields select').all())await field.selectOption('SKIP');
  await page.locator('#continue').click();await expect(page.locator('#form-heading')).toHaveText('Your experience');
  await expect(page.locator('#arena')).toBeHidden();await screenshot(page,info,'post-narrow',390,844);
  expect((await request.get('/api/study/arena/results',{headers:headers(i)})).status()).toBe(409);
});

test('V3 operations balances three levels and keeps erasure behind the operator credential',async({page,request},info)=>{
  await page.goto('/hri-study/operator.html');await page.getByLabel('Operator credential').fill(process.env.PROMETHEUS_ADMIN_TOKEN);
  await page.getByRole('button',{name:'Open operations'}).click();await page.getByText('Create a cohort',{exact:true}).click();
  await page.getByLabel('Cohort name').fill('V3 cockpit acceptance');await page.getByRole('button',{name:'Create cohort',exact:true}).click();
  await expect(page.getByLabel('Cohort',{exact:true}).locator('option:checked')).toHaveText('V3 cockpit acceptance');
  const cohort=await page.locator('#cohort-select').inputValue();await page.getByRole('button',{name:'Create invitations',exact:true}).click();
  await expect(page.locator('#attempt-rows tr')).toHaveCount(3);
  expect(await page.locator('#attempt-rows tr td:nth-child(3)').allTextContents()).toEqual(expect.arrayContaining(['L1','L2','L3']));
  expect((await request.delete('/admin/study/cohorts/'+cohort)).status()).toBe(401);
  await expect(page.locator('#attempt-rows tr td:nth-child(6)').first()).toHaveText('Pending');
  await screenshot(page,info,'operator-desktop',1366,768);await screenshot(page,info,'operator-narrow',390,844);
  page.once('dialog',dialog=>dialog.accept());await page.getByRole('button',{name:'Delete cohort',exact:true}).click();
  await expect(page.locator('#cohort-select')).toHaveValue('');
  await page.locator('#dataset-mode').selectOption('MAIN');await expect(page.locator('#listing-count')).toContainText('MAIN invitations are closed');
  await expect(page.locator('#provision')).toBeDisabled();
  await page.setViewportSize({width:390,height:844});expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth)).toBe(true);
});

test('V3 no agreement, keyboard recovery, private drafts and repeated submit',async({page,request},info)=>{
  await page.addInitScript(()=>{
    const original=HTMLCanvasElement.prototype.getContext;
    HTMLCanvasElement.prototype.getContext=function(type,...args){
      return type.startsWith('webgl')?null:original.call(this,type,...args);
    };
  });
  const i=await invitation(request);await prepare(page,i);
  const input=page.getByLabel('Message to the robot',{exact:true});await input.fill('An unfinished idea');
  await page.locator('#task-details summary').click();await expect(page.locator('#task-card')).toContainText('Valerian chooses');
  await expect(page.locator('#task-card')).not.toContainText('one hand');
  await page.locator('#task-details summary').click();await expect(input).toHaveValue('An unfinished idea');
  await page.getByRole('button',{name:'Details',exact:true}).click();await expect(input).toBeEnabled();
  await page.locator('#finish').click();await page.locator('#finish-reason').selectOption('NO_AGREEMENT');
  await page.getByRole('button',{name:'Save and continue privately'}).click();
  await expect(page.locator('#form-copy')).toContainText('without an agreement');
  await expect(page.locator('#rating-key')).toContainText('Strongly disagree');
  await page.locator('#continue').click();await expect(page.locator('[name=A1]')).toBeFocused();
  for(const field of await page.locator('#fields select').all())await field.selectOption('NOT_APPLICABLE');
  await expect(page.locator('#form-progress')).toHaveText('4 of 4 responses selected');
  await page.locator('#continue').click();await expect(page.locator('[name=U1]')).toHaveValue('');
  await expect(page.locator('[name=U1] [value=NOT_APPLICABLE]')).toHaveCount(0);
  await expect(page.locator('#fields select')).toHaveCount(16);
  await screenshot(page,info,'post-desktop',1366,768);
  await page.locator('[name=O1]').fill('PRIVATE_MARKER');await page.reload();
  await expect(page.locator('[name=O1]')).toHaveValue('PRIVATE_MARKER');
  await page.locator('#exit').click();
  expect(await page.evaluate(()=>JSON.stringify(sessionStorage))).not.toContain('PRIVATE_MARKER');
  await enter(page,await invitation(request));await expect(page.locator('#consent')).not.toBeChecked();
  await expect(page.locator('body')).not.toContainText('PRIVATE_MARKER');await page.locator('#exit').click();
  await enter(page,i);await expect(page.locator('[name=O1]')).toHaveValue('');
  for(const field of await page.locator('#fields select').all())await field.selectOption('SKIP');
  let submissions=0;page.on('request',r=>{if(r.url().endsWith('/forms/post'))submissions++;});
  await page.locator('#step-form').evaluate(form=>{form.requestSubmit();form.requestSubmit();});
  await expect(page.locator('#completion')).toBeVisible();expect(submissions).toBe(1);
  await expect(page.locator('#arena')).toContainText('no simulation to view');
  expect(await get(request,i,'arena/entries')).toHaveLength(0);
  await screenshot(page,info,'no-game-desktop',1366,768);await screenshot(page,info,'no-game-narrow',390,844);
  expect((await get(request,i,'session')).postLockId).toBeTruthy();
});
