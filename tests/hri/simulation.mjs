// Exercise the same operator renderer against only the cases owned by this synthetic run.
import {expect} from '@playwright/test';
import {admin,get} from '../playwright/fixtures/study-v3.mjs';

export const rounds=level=>level==='L1'?['C1','C2','C3','C4']:['C1','C2','C3','C4','S1'];
export async function evidence(api,i){
  const r=await api.get('/admin/study/attempts/'+i.session.id+'/export',{headers:admin});
  expect(r.ok()).toBeTruthy();
  const data=await r.json();
  expect(data.session.id).toBe(i.session.id);
  expect(data.session.mode).toBe('SYNTHETIC');
  return data;
}
export async function runSimulation(context,clients,{exclusive=false,sample=()=>{},onAction=()=>true,timeout=600000}={}){
  const api=context.request,worker=await context.newPage();
  await worker.setViewportSize({width:1366,height:768});
  const allowed=new Map(),final=new Set(),failures=[],owned=new Set();
  for(const {i,level,paired} of clients){
    const a=await evidence(api,i);
    const entries=a.records.filter(r=>['ARENA_ENTRY','ARENA_COMPARISON'].includes(r.kind));
    expect(entries).toHaveLength(paired?2:1);
    for(const {data} of entries){
      if(data.ordinal===1)final.add(data.entryId);
      const runs=a.records.filter(r=>r.kind==='ARENA_CASE'&&r.data.entryId===data.entryId);
      expect(runs.map(r=>r.data.case.caseName)).toEqual(rounds(level));
      for(const {data:d} of runs)allowed.set(d.case.id,data.entryId);
    }
  }
  worker.on('pageerror',e=>failures.push(e.message));
  await worker.route('**/*',async route=>{
    const url=new URL(route.request().url());
    if(url.origin!==process.env.PROMETHEUS_BASE_URL||/\/(audio|live|realtime|speech)\//.test(url.pathname)){
      failures.push('Unexpected network route');return route.abort();
    }
    if(url.pathname.endsWith('/advance')&&!onAction()){
      failures.push('Exceeded action limit');return route.abort();
    }
    if(url.pathname!=='/admin/study/arena/work')return route.continue();
    const response=await route.fetch({maxRedirects:0});
    const queue=await response.json();
    const ours=queue.filter(item=>allowed.get(item.run.id)===item.entryId);
    if(exclusive&&ours.length!==queue.length){
      failures.push('Unrelated queued work');return route.abort();
    }
    if(ours.some(item=>final.has(item.entryId))&&!final.has(ours[0].entryId))failures.push('Private work ahead of queued final');
    for(const item of ours)owned.add(item.run.id);
    sample(ours.length);
    await route.fulfill({response,json:ours});
  });
  await worker.goto('/hri-study/arena-worker.html');
  await worker.locator('#operator-token').fill(process.env.PROMETHEUS_ADMIN_TOKEN);
  await worker.locator('#worker-form button').click();
  await expect(worker.locator('#worker-surface')).toBeVisible();
  const started=Date.now();
  const results=await Promise.all(clients.map(async c=>{
    const {i,level}=c;
    await expect.poll(async()=>{
      if(failures.length)throw Error(failures.join(', '));
      const list=await get(api,i,'arena/entries');
      expect(list).toHaveLength(1);
      return list[0].status;
    },{timeout:Math.min(300000,timeout),intervals:[500,1000,2000]}).toBe('COMPLETE');
    const delay=Date.now()-(c.submitted??started);
    const scores=await get(api,i,'arena/results');
    expect(scores).toHaveLength(1);expect(scores[0].status).toBe('COMPLETE');
    expect(scores[0].encounters.map(e=>e.id)).toEqual(rounds(level));
    return {delay,scores};
  }));
  await expect.poll(async()=>{
    if(failures.length)throw Error(failures.join(', '));
    const r=await api.get('/admin/study/arena/work',{headers:admin});expect(r.ok()).toBe(true);
    return (await r.json()).filter(item=>exclusive||allowed.has(item.run.id)).length;
  },{timeout:Math.max(1000,timeout-(Date.now()-started)),intervals:[1000,2000]}).toBe(0);
  await worker.locator('#stop-worker').click();await expect(worker.locator('#stop-worker')).toBeDisabled();
  await worker.close();
  expect(failures).toEqual([]);expect(owned.size).toBe(allowed.size);
  for(const [index,{i,level,paired}] of clients.entries()){
    const data=await evidence(api,i),r=data.assessment.research;
    expect(data.manifest.recordingComplete).toBe(true);
    expect(r.primary.outcome).toBe('DEMONSTRATED');
    expect(r.arena).toHaveLength(1);
    expect(r.transfer.status).toBe(paired?'PAIRED':data.session.compareFirst?'REUSED':'DECLINED');
    if(paired)expect(r.transfer.privateScore.status).toBe('COMPLETE');
    expect(data.records.filter(x=>x.kind==='ARENA_CASE_FINISHED')).toHaveLength(rounds(level).length*(paired?2:1));
    expect(data.records.filter(x=>x.kind==='ARENA_STEP').length).toBe(data.records.filter(x=>x.kind==='ARENA_DELIVERY').length);
    results[index].data=data;
  }
  return results;
}
