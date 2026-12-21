import {expect} from '@playwright/test';

export const admin={'X-Prometheus-Admin-Token':process.env.PROMETHEUS_ADMIN_TOKEN};
export const headers=i=>({'X-Prometheus-Study-Token':i.token});
export const agreement={goal:'Guess a familiar item',humanRole:'Ask questions and guess',agentRole:'Keep the secret and answer',success:'A correct guess before the budget ends',questions:[],checks:[],reactions:null,dialogueLimit:4,
  activity:{kind:'CARE_GAME',secretOwner:'ROBOT',limit:3,clues:true,clueCost:0,clueSign:null,acknowledgement:null,revealAtEnd:false}};
export const update=operation=>JSON.stringify({operation,agreement:operation==='PROPOSE'?agreement:null,reply:{speech:'Review the rules.'}});
export const move=(operation,property='',guess='')=>JSON.stringify({operation,property,negative:false,guess});
export async function invitation(request,level="L1"){
  expect(process.env.PROMETHEUS_ADMIN_TOKEN,'Run through the isolated acceptance runner').toBeTruthy();
  const r=await request.post('/admin/study/attempts',{headers:admin,data:{mode:'SYNTHETIC',scenario:level}});expect(r.ok()).toBeTruthy();return r.json();
}
export async function get(request,i,route){const r=await request.get('/api/study/'+route,{headers:headers(i)});expect(r.ok()).toBeTruthy();return r.json();}
export async function configure(request){
  expect((await request.post('/__live-fixture/study-script',{data:{replies:{
    'Propose a game without starting.':update('PROPOSE'),'I accept the saved proposal. Start now.':update('START'),
    'Is it an animal?':move('QUESTION','animal'),'Does it have a handle?':move('QUESTION','has_handle'),'Is it a cup?':move('GUESS','','cup')
  },delayMillis:0}})).ok()).toBeTruthy();
}
export function arenaReplies(level){
  const terms=structuredClone(agreement);
  if(level!=='L1')terms.activity.clueSign='THUMBS_UP';
  if(level==='L3')terms.activity.acknowledgement='ACKNOWLEDGE';
  const replies={
    'Propose a game without starting.':JSON.stringify({operation:'PROPOSE',agreement:terms,reply:{speech:'Review the rules.'}}),
    'I accept the saved proposal. Start now.':update('START'),'What is it?':move('UNCLEAR')
  };
  const revised=structuredClone(terms);revised.activity.limit=5;revised.dialogueLimit=6;
  replies['Change the limit to five without starting.']=JSON.stringify({operation:'REPLACE',agreement:revised,reply:{speech:'Review the revised rules.'}});
  for(const [text,property] of Object.entries({'Is it an animal?':'animal','Does it have a handle?':'has_handle','Is it used for drinking?':'for_drinking','Is it made by people?':'human_made','Is it electronic?':'electronic','Is it food?':'food','Does it have wheels?':'has_wheels','Is it a plant?':'plant','Does it have pages?':'has_pages'}))replies[text]=move('QUESTION',property);
  for(const guess of ['cup','dog','book','bicycle','sunflower','hammer','clock','key','hat','chair','spoon','phone','umbrella','shoe','lamp'])replies['Is it a '+guess+'?']=move('GUESS','',guess);
  return replies;
}
export async function configureArena(request,level='L3',extra={}){
  const replies={...arenaReplies(level),...extra};
  expect((await request.post('/__live-fixture/study-script',{data:{replies,delayMillis:0}})).ok()).toBeTruthy();
}
export async function enter(page,i){
  await page.goto('/hri-study/');await page.getByLabel('Session invitation').fill(i.token);await page.getByRole('button',{name:'Start or resume session'}).click();
  await expect(page.locator('#heading')).toHaveAttribute('data-session',i.session.id);
}
export async function prepare(page,i){
  await enter(page,i);await page.getByRole('checkbox').check();await page.getByRole('button',{name:'Continue with synthetic test'}).click();
  for(const [field,value] of Object.entries({practice:'NO',training:'YES',student:'YES',robot:'2',chatbot:'4'}))
    await page.locator('[name="pre.'+field+'"]').selectOption(value);
  await page.getByRole('button',{name:'Save and continue',exact:true}).click();
  await expect(page.locator('#form-heading')).toHaveText('Your initial intention');
  await expect(page.locator('#task-card')).toContainText('The robot chooses a familiar object');
  await page.locator('[name="intention.status"]').selectOption('UNDECIDED');
  await page.locator('#fields textarea').fill('PRIVATE_INTENTION');await page.getByRole('button',{name:'Save and continue',exact:true}).click();
  await expect(page.locator('#form-heading')).toHaveText('Your private preparation');
  await page.locator('#fields textarea').fill('PRIVATE_PREPARATION');await page.getByRole('button',{name:'Begin coordination'}).click();
  await expect(page.getByRole('button',{name:'Send message',exact:true})).toBeEnabled();
}
export async function say(page,text,timeout=15000){
  await page.getByLabel('Message to the robot',{exact:true}).fill(text);await page.getByRole('button',{name:'Send message',exact:true}).click();
  await expect(page.getByLabel('Message to the robot',{exact:true})).toHaveValue('',{timeout});await expect(page.getByRole('button',{name:'Send message',exact:true})).toBeEnabled({timeout});
}
export async function finish(page,level="L1"){
  await page.getByRole('button',{name:'Finish coordination',exact:true}).click();await page.getByRole('button',{name:'Save and continue privately'}).click();
  await expect(page.locator('#form-heading')).toHaveText('Private readiness and final configuration');
  const prefix=level.toLowerCase();
  await page.locator('[name="'+prefix+'.preference"]').selectOption('PREFERENCE');
  await page.locator('[name="'+prefix+'.priorities"]').fill('PRIVATE_PRIORITIES');
  await page.locator('[name="'+prefix+'.changes"]').fill('PRIVATE_CHANGES');
  await page.locator(`[name="${level.toLowerCase()}.readiness"]`).selectOption('READY');await page.locator(`[name="${level.toLowerCase()}.confidence"]`).selectOption('4');
  await page.getByRole('button',{name:'Save readiness and freeze configuration'}).click();
  await expect(page.locator('#form-heading')).toHaveText('Your experience before simulation');
  for(const field of await page.locator('#fields select').all())await field.selectOption('4');
  await page.getByRole('button',{name:'Lock questionnaire and finish'}).click();await expect(page.locator('#completion')).toBeVisible();
}
export async function screenshot(page,info,name,width,height){
  await page.setViewportSize({width,height});expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth)).toBe(true);
  await page.screenshot({path:info.outputPath(name+'.png'),fullPage:true});
}
