// Exercise the production HTTP gateway with invented text. No fixture classes in the JAR.
import fs from 'node:fs/promises';
import path from 'node:path';
import http from 'node:http';
import {once} from 'node:events';
import {chromium,expect} from '@playwright/test';
import {runSimulation} from './simulation.mjs';
import {summarize} from './analyze.mjs';
import {admin,headers,invitation,get,prepare,say,finish,arenaReplies,move} from '../playwright/fixtures/study-v3.mjs';

const [directory,mode]=process.argv.slice(2);
const base=process.env.PROMETHEUS_BASE_URL,endpoint=new URL(process.env.OPENAI_URL);
if(!/^http:\/\/127\.0\.0\.1:\d+$/.test(base)||endpoint.hostname!=='127.0.0.1'||!endpoint.port||
    !['journey','resume','recover'].includes(mode)||process.env.OPENAI_KEY!=='offline-test')throw Error('Use the isolated package runner');
const file=name=>path.join(directory,'package-'+name);
const save=(name,data)=>fs.writeFile(file(name+'.json'),JSON.stringify(data,null,2));
const replies={...arenaReplies('L1'),'A clue please':move('CLUE')};
let calls=0;
const errors=[];
const stub=http.createServer(async(req,res)=>{
  try{
    if(++calls>32||mode==='recover'||req.method!=='POST'||req.url!==endpoint.pathname)throw Error('Unexpected provider request');
    let body='';
    for await(const chunk of req){body+=chunk;if(body.length>250000)throw Error('Oversize request');}
    if(body.includes('PRIVATE_'))throw Error('Private data in provider request');
    const {model,reasoning_effort,messages}=JSON.parse(body);
    expect([model,reasoning_effort]).toEqual(['gpt-6-luna','none']);
    const marker='\n{"currentUserTurn":';
    const prompt=messages.find(m=>m.content.includes(marker))?.content;
    const turn=prompt?JSON.parse(prompt.slice(prompt.lastIndexOf(marker)+1)).currentUserTurn:
      messages.some(m=>m.content.includes('CARE_GAME_INPUT:'))?messages.at(-1).content:null;
    if(!Object.hasOwn(replies,turn))throw Error('Unscripted provider input');
    res.setHeader('Content-Type','application/json');
    res.end(JSON.stringify({choices:[{finish_reason:'stop',message:{role:'assistant',content:replies[turn]}}]}));
  }catch(error){
    errors.push(error.message);console.error(error.message);res.writeHead(400).end();
  }
});
stub.listen(Number(endpoint.port),'127.0.0.1');
await once(stub,'listening');
const browser=await chromium.launch();
try{
  const context=await browser.newContext({baseURL:base,viewport:{width:1366,height:768}});
  const request=context.request,page=await context.newPage();
  page.on('pageerror',e=>errors.push(e.message));
  await context.route('**/*',route=>{
    const url=new URL(route.request().url());
    if(url.origin!==base||/\/(audio|live|realtime|speech)\//.test(url.pathname)){
      errors.push('Unexpected network route');return route.abort();
    }
    return route.continue();
  });
  expect((await request.get('/',{maxRedirects:0})).headers().location).toBe('/hri-study/index.html');
  for(const url of ['/valerian/','/valerian/index.html','/actuator/env','/__live-fixture/capacity','/hri-study/helper.html'])
    expect((await request.get(url)).status(),url).toBe(404);
  for(const url of ['/hri-study/','/hri-study/privacy.html','/valerian/components/views.js','/valerian/components/templates.js',
      '/valerian/embodiment/view.js','/valerian/hand/actions.js'])
    expect((await request.get(url)).status(),url).toBe(200);
  const dataset='/admin/study/export?mode=SYNTHETIC';
  expect((await request.get(dataset)).status()).toBe(401);
  for(const mode of ['PILOT','MAIN'])
    expect((await request.post('/admin/study/attempts',{headers:admin,data:{mode}})).status()).toBe(409);

  const metrics='/admin/study/qualification';
  expect((await request.get(metrics)).status()).toBe(401);
  const sample=async()=>await (await request.get(metrics,{headers:admin})).json();
  expect(await sample()).toMatchObject({calls:0,failures:0,waiting:0,maximum:10});
  if(mode==='journey'){
    const original=await invitation(request);
    const replacement=await request.post('/admin/study/attempts',{headers:admin,data:{mode:'SYNTHETIC',predecessor:original.session.id}});
    expect(replacement.ok()).toBeTruthy();
    const i=await replacement.json();expect(i.session.participantId).toBe(original.session.participantId);
    expect((await request.get(dataset,{headers:headers(i)})).status()).toBe(401);
    await page.goto('/hri-study/privacy.html');
    await expect(page.locator('#privacy-notice')).toContainText('Human participation is closed');
    await page.screenshot({path:file('privacy.png'),fullPage:true});
    await prepare(page,i,true);
    await say(page,'Propose a game without starting.');
    await say(page,'I accept the saved proposal. Start now.');
    for(const text of ['A clue please','Is it an animal?','Does it have a handle?','Is it a cup?'])await say(page,text);
    await expect(page.locator('#messages')).toContainText('Correct!');
    expect((await request.get('/api/study/arena/results',{headers:headers(i)})).status()).toBe(409);
    await finish(page);
    const {primaryFreezeId,postLockId}=await get(request,i,'session');
    expect(primaryFreezeId).toBeTruthy();expect(postLockId).toBeTruthy();
    const [entry]=await get(request,i,'arena/entries');
    expect(entry.cases).toHaveLength(4);
    const pending=await request.post('/admin/study/arena/cases/'+entry.cases[0].id+'/advance',{headers:admin,data:{expectedStep:0}});
    expect(pending.ok()).toBeTruthy();
    const step=await pending.json();expect(step.status).toBe('COMMITTED');
    await save('resume',{i,primaryFreezeId,postLockId,stepId:step.id});
    expect(calls).toBeGreaterThanOrEqual(5);
    expect(await sample()).toMatchObject({calls,failures:0,missing:calls});
    expect(errors).toEqual([]);await save(mode,{calls,passed:true,errors});
  }else if(mode==='resume'){
    const {i,primaryFreezeId,postLockId,stepId}=JSON.parse(await fs.readFile(file('resume.json'),'utf8'));
    const [{scores:results,data}]=await runSimulation(context,[{i,level:'L1',paired:false}],{exclusive:true});
    expect(data.records.filter(r=>r.kind==='ARENA_STEP'&&r.data.stepId===stepId)).toHaveLength(1);
    expect(data.records.filter(r=>r.kind==='ARENA_DELIVERY'&&r.data.stepId===stepId)).toHaveLength(1);
    await page.goto('/hri-study/');await page.getByLabel('Session invitation').fill(i.token);
    await page.getByRole('button',{name:'Start or resume session'}).click();
    await page.getByRole('button',{name:'View results'}).click();
    await expect(page.locator('.arena-entry')).toContainText('Your simulation is complete.');
    await page.screenshot({path:file('results.png'),fullPage:true});
    await page.goto('/hri-study/operator.html');
    await page.locator('#admin-credential').fill(process.env.PROMETHEUS_ADMIN_TOKEN);
    await page.getByRole('button',{name:'Open operations'}).click();
    await page.locator('#attempt-rows tr').filter({hasText:i.session.id.slice(0,8)}).getByText('Review arena').click();
    await expect(page.locator('#arena-review-items')).toContainText(results[0].entryId);
    await save('complete',{i,primaryFreezeId,postLockId,results});
    expect(calls).toBeGreaterThan(0);
    expect(errors).toEqual([]);await save(mode,{calls,passed:true,errors});
  }else{
    const {i,primaryFreezeId,postLockId,results}=JSON.parse(await fs.readFile(file('complete.json'),'utf8'));
    expect(await get(request,i,'session')).toMatchObject({stage:'COMPLETE',primaryFreezeId,postLockId});
    expect(await get(request,i,'arena/results')).toEqual(results);
    expect(await (await request.get('/admin/study/arena/work',{headers:admin})).json()).toEqual([]);
    const exported=await (await request.get(dataset,{headers:admin})).json();
    const {people,attempts,participants}=summarize(exported);
    expect(attempts).toBe(2);expect(participants).toBe(1);
    expect(people[0]).toMatchObject({id:i.session.id,outcome:'DEMONSTRATED',replacements:1});
    await save('dataset',exported);
    const route='/admin/study/attempts/'+i.session.id;
    expect((await request.delete(route,{headers:headers(i)})).status()).toBe(401);
    expect((await request.delete(route,{headers:admin})).status()).toBe(204);
    expect((await (await request.get(dataset,{headers:admin})).json()).attempts).toEqual([]);
    expect(calls).toBe(0);expect(errors).toEqual([]);
    await save(mode,{calls,passed:true,errors,erased:2});
  }
}finally{
  await browser.close();stub.close();
}
