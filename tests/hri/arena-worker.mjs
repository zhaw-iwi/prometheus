// Operator-owned renderer. The caller must start an isolated or approved study host first.
import {chromium} from '@playwright/test';

const base=process.env.PROMETHEUS_BASE_URL,credential=process.env.PROMETHEUS_ADMIN_TOKEN;
if(!base||!credential)throw Error('Set PROMETHEUS_BASE_URL and PROMETHEUS_ADMIN_TOKEN for the intended study host.');
const target=new URL('/hri-study/arena-worker.html',base);
if(!['http:','https:'].includes(target.protocol))throw Error('An HTTP(S) study host is required.');
const browser=await chromium.launch({headless:true});
const context=await browser.newContext({viewport:{width:1366,height:768},reducedMotion:'no-preference'});
const page=await context.newPage();
page.on('pageerror',error=>console.error(error.message));
await page.goto(target.href);
await page.evaluate(()=>document.fonts.ready);
if(!await page.evaluate(()=>innerWidth===1366&&innerHeight===768&&document.visibilityState==='visible'&&!matchMedia('(prefers-reduced-motion: reduce)').matches))
  throw Error('The controlled renderer needs a visible 1366 × 768 viewport with motion enabled.');
await page.locator('#operator-token').fill(credential);await page.locator('#worker-form button').click();
await page.locator('#worker-surface').waitFor({state:'visible'});
console.log('Controlled text-only arena renderer running at 1366 × 768. Ctrl+C stops after the current report.');
let stopping=false;
const stop=async()=>{if(stopping)return;stopping=true;await page.locator('#stop-worker').click().catch(()=>{});
  await page.locator('#stop-worker:disabled').waitFor({timeout:150000}).catch(()=>{});await browser.close();};
process.once('SIGINT',stop);process.once('SIGTERM',stop);
await new Promise(resolve=>browser.once('disconnected',resolve));
