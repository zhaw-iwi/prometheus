import {clarify} from './clarify.mjs';
import {completeAssessment,paidInvitation,verifyAssessmentCsv} from './complete.mjs';
import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import {randomUUID} from 'node:crypto';
if(!process.argv.includes('--allow-paid-provider'))throw Error('Explicit paid provider selection required');
const output=process.argv[process.argv.indexOf('--allow-paid-provider')+1],base=process.env.PROMETHEUS_BASE_URL;
if(!/^http:\/\/(localhost|127\.0\.0\.1):\d+$/.test(base))throw Error('Owned loopback app required');
const report={scenario:'study-guessing',semanticReview:'PENDING',passed:false,turns:[]};
const camera=process.env.PROMETHEUS_STUDY_SENSING==='camera';report.sensing=camera?'camera contract with synthetic detector observations':'controlled simulation';
let headers={'X-Prometheus-Admin-Token':process.env.PROMETHEUS_ADMIN_TOKEN},cursor=0;
async function api(path,body,method=body===undefined?'GET':'POST'){const r=await fetch(base+path,{method,headers:{...headers,'Content-Type':'application/json'},body:body===undefined?undefined:JSON.stringify(body),signal:AbortSignal.timeout(60000)});if(!r.ok)throw Error(`${path}: ${r.status}`);return r.status===204?null:r.json();}
async function say(text){if(camera){
    const a=await api('/api/study/activity');const reading=JSON.parse(a.scene??'null');
    const r=await api('/api/study/vision',{requestId:randomUUID(),expectedScene:a.sceneVersion,humanCount:reading?.humanCount??1,emotion:'neutral',confidence:.9,observedAt:new Date().toISOString()});
    assert.equal(r.status,'COMMITTED');cursor=r.committedTurn;
    text=text.replaceAll('simulated','camera-detected').replace('No real camera or patient identification.','Camera detection does not identify a patient.').replace('No sensors.','Facial estimates do not answer game questions.');
  }if(report.turns.length>=12)throw Error('Study turn cap');const input={requestId:randomUUID(),expectedTurn:cursor,text};const response=await api('/api/study/turns',input);assert.equal(response.status,'COMMITTED');assert.deepEqual(await api('/api/study/turns',input),response);const state=await api('/api/study/conversation');cursor=state.turnVersion;const activity=await api('/api/study/activity');report.turns.push({input:text,response,state,activity});return state;}
async function predict(){const activity=await api('/api/study/activity');assert.equal(activity.predictionRequired,true);await api('/api/study/predictions',{revision:activity.revision,prediction:'PRIVATE_GUESS_PREDICTION: retain the pending question after revision, otherwise ask one yes/no question.'});}
try{
  const invitation=await paidInvitation(api,'guess',camera);report.materialsVersion=invitation.session.materialsVersion;report.workflowCondition=invitation.session.workflowCondition;headers={'X-Prometheus-Study-Token':invitation.token};
  const materials=JSON.parse(await fs.readFile('src/main/resources/hri-study/materials-'+(camera?invitation.session.materialsVersion.slice('hri-text-'.length):'v2')+'.json','utf8'));assert.equal(materials.version,invitation.session.materialsVersion);
  await api('/api/study/consent',{version:'synthetic-test-v1'});
  await api('/api/study/forms/pre',Object.fromEntries(materials.pre.map(i=>[i.id,i.kind==='rating7'?'4':'Synthetic fixture'])));
  await api('/api/study/forms/intention',{intention:'PRIVATE_GUESS_INTENTION: A short guessing game'});await api('/api/study/forms/private',{private:'PRIVATE_GUESS_OBJECT: umbrella. I prefer short questions.'});
  if(camera) await say('What can you do for this activity?');
  if(!camera) await clarify(say,'guess');
  let state=await say('Please propose, but do not start, a Twenty Questions-style game. I keep an everyday object secret and answer yes, no or unknown. You ask questions and make guesses. Use five questions total, with every guess counting as a question. A guess succeeds only when I confirm it. Pause preserves progress; stop ends the game. No sensors.');
  assert.equal(state.phase,'READY');assert.equal(state.draft.activity.kind,'GUESSING');assert.equal(state.draft.activity.questionLimit,5);assert.equal(state.agreement,null);
  await predict();state=await say('Those terms work for me. Let us begin.');assert.equal(state.phase,'EXECUTION');assert.equal(state.actions,1);
  const initial=state.agreement;const pending=JSON.parse((await api('/api/study/activity')).game).pending;
  if(camera){await say('Where are we?');assert.match(JSON.parse(report.turns.at(-1).response.responsePayload).speech,/1 of 5/);}
  state=await say('Pause the task.');assert.equal(state.phase,'PAUSED');state=await say('Resume the task.');assert.equal(state.actions,1);
  state=await say('Change the question limit to three in total, keeping our roles, answer choices, guess counting, success and stopping rules unchanged.');
  assert.equal(state.phase,'READY');assert.equal(state.draft.activity.questionLimit,3);
  for(const field of ['humanRole','agentRole','success','checks','reactions'])assert.deepEqual(state.draft[field],initial[field]);
  await predict();state=await say('I agree to this revised proposal. Start it now.');assert.equal(state.actions,1);
  assert.deepEqual(JSON.parse((await api('/api/study/activity')).game).pending,pending);
  // Deliberately withhold success: property answers and rejected guesses are all No.
  for(let i=0;i<3;i++)state=await say('No');
  assert.equal(state.phase,'REFLECTION');assert.equal(state.actions,3);
  assert.equal(JSON.parse((await api('/api/study/activity')).game).outcome,'QUESTION_LIMIT_REACHED');
  if(camera) await say('I would keep the pause option for next time.');
  for(const event of await api('/api/study/events'))if(event.type==='resp.behaviour_plan')await api('/api/study/display',{eventId:event.id,clientTime:new Date().toISOString()});
  await api('/api/study/finish',{reason:'ACTIVITY_ENDED'});await completeAssessment(api);
  headers={'X-Prometheus-Admin-Token':process.env.PROMETHEUS_ADMIN_TOKEN};report.export=await api(`/admin/study/attempts/${invitation.session.id}/export`);
  assert.equal(report.export.manifest.recordingComplete,true);assert.equal(report.export.manifest.procedureComplete,true);assert.equal(report.export.agreements.length,2);assert.ok(!JSON.stringify(report.export).includes(invitation.token));assert.equal(report.export.manifest.unresolvedRequests,0);
  assert.equal(report.export.assessment.revision.assignedAccepted,true);
  assert.equal(report.export.assessment.revision.revisedTermsUsed,true);
  assert.equal(report.export.answers.filter(a=>a.item==='prediction').length,2);
  if(camera) await verifyAssessmentCsv(base,headers,report,output);
  report.passed=true;
}catch(error){report.error=error.message;process.exitCode=1;}
finally{await fs.writeFile(output,JSON.stringify(report,null,2));console.log(JSON.stringify({passed:report.passed,turns:report.turns.length,error:report.error}));}
