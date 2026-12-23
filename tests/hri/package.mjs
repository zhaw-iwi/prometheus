// Exercise the production HTTP gateway with invented text. No fixture classes in the JAR.
import fs from 'node:fs/promises';
import path from 'node:path';
import http from 'node:http';
import {once} from 'node:events';
import {chromium,expect} from '@playwright/test';
import {admin,headers,invitation,get,prepare,say,finish,arenaReplies,move} from '../playwright/fixtures/study-v3.mjs';

const [directory,mode]=process.argv.slice(2);
const base=process.env.PROMETHEUS_BASE_URL,endpoint=new URL(process.env.OPENAI_URL);
if(!/^http:\/\/127\.0\.0\.1:\d+$/.test(base)||endpoint.hostname!=='127.0.0.1'||!endpoint.port||
    !['journey','recover'].includes(mode)||process.env.OPENAI_KEY!=='offline-test')throw Error('Use the isolated package runner');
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

  if(mode==='journey'){
    const i=await invitation(request);
    expect((await request.get(dataset,{headers:headers(i)})).status()).toBe(401);
    await page.goto('/hri-study/privacy.html');
    await expect(page.locator('#privacy-notice')).toContainText('Human participation is closed');
    await page.screenshot({path:file('privacy.png'),fullPage:true});
    await prepare(page,i);
    await say(page,'Propose a game without starting.');
    await page.locator('#prediction').fill('PRIVATE_PREDICTION');
    await page.getByRole('button',{name:'Save prediction'}).click();
    await expect(page.locator('#prediction-form')).toBeHidden();
    await say(page,'I accept the saved proposal. Start now.');
    for(const text of ['A clue please','Is it an animal?','Does it have a handle?','Is it a cup?'])await say(page,text);
    await expect(page.locator('#messages')).toContainText('Correct!');
    expect((await request.get('/api/study/arena/results',{headers:headers(i)})).status()).toBe(409);
    await finish(page);
    const {primaryFreezeId,postLockId}=await get(request,i,'session');
    expect(primaryFreezeId).toBeTruthy();expect(postLockId).toBeTruthy();
    await page.getByRole('button',{name:'Enter my robot',exact:true}).click();
    await expect(page.locator('#arena [data-entry]')).toHaveCount(1);
    await page.goto('/hri-study/arena-worker.html');
    await page.locator('#operator-token').fill(process.env.PROMETHEUS_ADMIN_TOKEN);
    await page.locator('#worker-form button').click();
    await expect.poll(async()=>(await get(request,i,'arena/entries'))[0].status,{timeout:120000}).toBe('COMPLETE');
    await page.locator('#stop-worker').click();
    await page.goto('/hri-study/');
    await expect(page.locator('.arena-score')).toHaveCount(3);
    await expect(page.locator('#arena')).toContainText('All three encounters have resolved results.');
    await page.screenshot({path:file('results.png'),fullPage:true});
    const results=await get(request,i,'arena/results');
    expect(results[0].encounters).toHaveLength(3);
    await page.goto('/hri-study/operator.html');
    await page.locator('#admin-credential').fill(process.env.PROMETHEUS_ADMIN_TOKEN);
    await page.getByRole('button',{name:'Open operations'}).click();
    await page.locator('#attempt-rows tr').filter({hasText:i.session.id.slice(0,8)}).getByText('Review arena').click();
    await expect(page.locator('#arena-review-items')).toContainText(results[0].entryId);
    await save('resume',{i,primaryFreezeId,postLockId,results});
    expect(calls).toBeGreaterThanOrEqual(5);
  }else{
    const {i,primaryFreezeId,postLockId,results}=JSON.parse(await fs.readFile(file('resume.json'),'utf8'));
    expect(await get(request,i,'session')).toMatchObject({stage:'COMPLETE',primaryFreezeId,postLockId});
    expect(await get(request,i,'arena/results')).toEqual(results);
    expect(calls).toBe(0);
  }
  const exported=await (await request.get(dataset,{headers:admin})).json();
  const resumed=JSON.parse(await fs.readFile(file('resume.json'),'utf8'));
  const selected=exported.attempts.find(a=>a.session.id===resumed.i.session.id);
  expect(selected.assessment.research.primary.outcome).toBe('SUCCESS');
  expect(selected.assessment.research.arena[0].status).toBe('COMPLETE');
  expect(selected.records.filter(r=>r.kind==='ARENA_CASE_FINISHED')).toHaveLength(4);
  expect(errors).toEqual([]);
  await save(mode,{calls,passed:true,errors});
  if(mode==='recover')await save('dataset',exported);
}finally{
  await browser.close();stub.close();
}
