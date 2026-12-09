import test from 'node:test';
import assert from 'node:assert/strict';
import {summarize} from './analyze.mjs';
// Independently authored analyst labels; production free text still requires human coding.
const cases=[
  {name:'accepted but wrong',communicatedLimit:5,acceptedLimit:3,predictedLimit:3,observedLimit:3,expected:[0,1,1]},
  {name:'faithful but misunderstood',communicatedLimit:5,acceptedLimit:5,predictedLimit:3,observedLimit:5,expected:[1,0,1]},
  {name:'faithful but poorly executed',communicatedLimit:5,acceptedLimit:5,predictedLimit:5,observedLimit:6,expected:[1,1,0]},
  {name:'unspoken preference is not a communicated requirement',communicatedLimit:null,privateLimit:3,acceptedLimit:5,predictedLimit:5,observedLimit:5,expected:[null,1,1]},
  {name:'no agreement stays in denominator',communicatedLimit:5,acceptedLimit:null,predictedLimit:null,observedLimit:null,expected:[null,null,null]},
];
for(const c of cases)test(c.name,()=>{
  const compare=(a,b)=>a==null||b==null?null:Number(a===b);
  assert.deepEqual([compare(c.communicatedLimit,c.acceptedLimit),compare(c.predictedLimit,c.acceptedLimit),compare(c.observedLimit,c.acceptedLimit)],c.expected);
});
import fs from 'node:fs';
// Use the production replay emitted by StudyReplayTest when available. Otherwise
// the independent fixture labels exercise aggregation without duplicating scoring.
function dataset(){
 const fixture=JSON.parse(fs.readFileSync('tests/hri/fixtures/v2-dataset.json','utf8'));
 for(const a of fixture.attempts){a.assessment={acceptedAgreements:a.agreements.length,umuxLite:{complete:!!a.session.postLockId},research:{schema:'hri-replay-v2',
   primary:{freezeId:a.session.primaryFreezeId,outcome:a.expectedPrimary,criteria:[]},readiness:a.session.primaryFreezeId?'READY':null,
   background:'OTHER_STUDENT',behaviours:[],effort:{firstRehearsal:{recordId:a.records.find(r=>r.kind==='TURN')?.id??null}}}};}
 return fixture;
}
test('V2 uses one latest consented person per level and retains failed or absent arena paths',()=>{
 const d=dataset(),r=summarize(d);assert.equal(r.attempts,15);assert.equal(r.participants,14);
 assert.deepEqual(r.levels.L1.primary,{SUCCESS:1,NONFULFILLMENT:2,UNKNOWN:2,denominator:5});
 assert.deepEqual(r.levels.L2.primary,{SUCCESS:2,NONFULFILLMENT:0,UNKNOWN:1,denominator:3});
 assert.deepEqual(r.levels.L3.primary,{SUCCESS:1,NONFULFILLMENT:1,UNKNOWN:2,denominator:4});
 assert.equal(r.levels.L2.assistedParticipants,1);assert.equal(r.levels.L2.linkedTechnicalAttempts,1);
 assert.equal(r.levels.L3.withdrawnOrRevoked,1);assert.equal(r.levels.L3.unconsented,1);
 assert.deepEqual(r.levels.L1.postComplete,{count:4,denominator:5});
});
test('broken replacement, duplicate joins and incompatible versions are rejected',()=>{
 for(const corrupt of [d=>d.attempts[8].session.scenario='L1',d=>d.attempts.push(d.attempts[0]),d=>d.attempts[0].session.rubricVersion='other',
  d=>d.attempts[0].records.push(d.attempts[0].records[0]),d=>d.attempts[0].session.primaryFreezeId='missing']){
   const d=dataset();corrupt(d);assert.throws(()=>summarize(d));
 }
});
test('unconsented replacement does not erase earlier consented observation',()=>{
 const d=dataset();d.attempts[8].session.consentedAt=null;const r=summarize(d);
 assert.ok(r.levels.L2.attemptIds.includes('l2-prior'));assert.equal(r.levels.L2.primary.UNKNOWN,2);
});
test('Java replay artifact independently reconciles the same participant denominators', {skip:!fs.existsSync('target/experimentv2/replay-fixture.json')},()=>{
 const d=JSON.parse(fs.readFileSync('target/experimentv2/replay-fixture.json','utf8')),r=summarize(d);
 assert.equal(r.levels.L1.primary.denominator,5);assert.equal(r.levels.L2.primary.SUCCESS,2);assert.equal(r.levels.L3.primary.UNKNOWN,2);
 assert.equal(r.levels.L1.behaviours.limit_ending.states.NOT_TRIED,3);assert.equal(r.levels.L1.unresolved.count,1);
});
