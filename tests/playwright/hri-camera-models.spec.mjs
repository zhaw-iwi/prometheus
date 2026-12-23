import {test,expect} from './fixtures/offline-ui-assets.mjs';
import fs from 'node:fs/promises';
import {invitation,get,prepare} from './fixtures/study-v3.mjs';
// Opt-in network smoke: actual detector bundles/weights, generated frames, no physical webcam.
test('real detector assets process generated V3 camera frames without uploading media',async({page,request},info)=>{
  test.setTimeout(180000);const i=await invitation(request,'L2');
  const requests=[],errors=[];page.on('request',r=>requests.push({url:r.url().split('?')[0],method:r.method(),bytes:r.postDataBuffer()?.length??0}));page.on('pageerror',e=>errors.push(e.message));
  page.on('response',r=>{if(r.url().endsWith('/api/study/vision')&&!r.ok())errors.push('Vision HTTP '+r.status());});
  await page.addInitScript(()=>{navigator.mediaDevices.getUserMedia=async constraints=>{
    if(constraints.audio!==false)throw Error('Microphone must remain off');
    const canvas=document.createElement('canvas');canvas.width=640;canvas.height=480;const ctx=canvas.getContext('2d');window.modelStream=canvas.captureStream(5);
    setInterval(()=>{ctx.fillStyle='#b7d1db';ctx.fillRect(0,0,640,480);},150);return window.modelStream;
  };});
  await prepare(page,i);await page.getByRole('button',{name:'Start camera',exact:true}).click();
  try{
    await expect(page.locator('#camera-status')).toContainText('all three detectors',{timeout:120000});
    await expect(page.locator('.camera-recognition')).toContainText('People: 0',{timeout:30000});
    await expect.poll(async()=>JSON.parse((await get(request,i,'activity')).vision??'{}').humanCount,{timeout:45000}).toBe(0);
    const origin=new URL(page.url()).origin;expect(requests.filter(r=>!r.url.startsWith(origin)&&r.method!=='GET')).toEqual([]);expect(errors).toEqual([]);
    await page.screenshot({path:info.outputPath('real-models.png'),fullPage:true});
    await page.getByRole('button',{name:'Stop camera',exact:true}).click();expect(await page.evaluate(()=>window.modelStream.getTracks().every(t=>t.readyState==='ended'))).toBe(true);
  }finally{await fs.writeFile(info.outputPath('model-network.json'),JSON.stringify({requests,errors},null,2));}
});
