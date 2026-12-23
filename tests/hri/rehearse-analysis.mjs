// Only the invented DB fixtures written by StudyResearchIntegrationTest and StudyArenaIntegrationTest.
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {summarize} from './analyze.mjs';
import {families} from './research.mjs';
import {codingSet} from './coding.mjs';

const load=name=>JSON.parse(readFileSync('target/hri-2027/'+name+'.json','utf8'));
const data=load('research-db-dataset'),arena=load('arena-db-export');
assert.equal(data.mode,'SYNTHETIC');
const report=summarize(data);
assert.equal(JSON.stringify(report),JSON.stringify(summarize(load('research-db-dataset'))));
assert.ok(report.attempts>report.participants);
assert.ok(report.people.some(p=>!p.locked));
assert.equal(report.coding.coded,0);
const sheets=codingSet(families(data),data.mode,report.datasetSha256);
assert.equal(sheets.masked.cases.length,report.people.length);
assert.doesNotMatch(JSON.stringify(sheets),/PRIVATE_|ARENA_DELIVERY|postLockId|assessment\.research/);
const controlled={schema:'hri-dataset-v4',mode:'SYNTHETIC',attempts:[arena],
  counts:{attempts:1,participants:1,attemptStages:{COMPLETE:1},initialAssignments:{L3:1}}};
const {people:[p]}=summarize(controlled);
assert.equal(p.outcome,'DEMONSTRATED');
assert.equal(p.matched.status,'REUSED');
assert.equal(Object.keys(p.matched.checks).length,9);
assert.ok(Object.values(p.matched.checks).every(value=>value==='UNCHANGED'));
assert.equal(p.final,'WSM');
for(const tamper of [
  a=>a.forms.pop(),a=>a.records[0].data.materials.version='stale',a=>a.session.postLockId='wrong',
  a=>a.records.find(r=>r.kind==='ARENA_ENTRY').data.settings.resident='different',
  a=>a.assessment.research.primary.outcome='UNKNOWN',a=>a.assessment.research.primary.criteria[0].status='FAIL',
  a=>a.assessment.research.arena[0].encounters[0].criteria[0].evidenceIds=['missing']
]){
  const copy=structuredClone(controlled);tamper(copy.attempts[0]);assert.throws(()=>families(copy));
}
const replacement=structuredClone(data);
replacement.attempts.find(a=>a.session.predecessorId).session.predecessorId='wrong';
assert.throws(()=>families(replacement));
console.log(JSON.stringify({status:'passed',attempts:report.attempts,participants:report.participants,
  eligible:report.people.length,replicates:report.secondary.replicates,controlledChecks:9}));
