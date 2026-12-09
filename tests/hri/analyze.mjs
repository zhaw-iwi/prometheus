import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import {pathToFileURL} from 'node:url';

const levels=['L1','L2','L3'];
const count=(table,key)=>table[key]=(table[key]??0)+1;
const metric=()=>({count:0,denominator:0});
const blank=()=>({invited:0,consented:0,eligible:0,withdrawnOrRevoked:0,unconsented:0,
  firstAgreement:metric(),firstRehearsal:metric(),ready:metric(),unresolved:metric(),technical:metric(),postComplete:metric(),
  primary:{SUCCESS:0,NONFULFILLMENT:0,UNKNOWN:0,denominator:0},background:{},behaviours:{},readinessVersusPrimary:{},
  effort:[],assistedParticipants:0,linkedTechnicalAttempts:0,questionnaire:{completePairs:0,missingPairs:0},attemptIds:[]});

/** Replays participant denominators from versioned, restricted exports. Answer rows are never the analysis unit. */
export function summarize(dataset){
  assert.equal(dataset.schema,'hri-dataset-v2');const ids=new Map(),people=new Map(),stages={},assignments={},versions=new Set();
  for(const a of dataset.attempts){
    const s=a.session;assert.ok(!ids.has(s.id),'Duplicate attempt');ids.set(s.id,a);assert.equal(s.mode,dataset.mode);assert.ok(levels.includes(s.scenario));
    const person=s.participantId??s.id,list=people.get(person)??[];list.push(a);people.set(person,list);
    count(stages,s.stage);if(!s.predecessorId)count(assignments,s.scenario);
    versions.add([s.materialsVersion,s.challengePack,s.rubricVersion].join('|'));
    const recordIds=new Set(a.records.map(r=>r.id));assert.equal(recordIds.size,a.records.length,'Record IDs must be unique');
    const requests=new Set(a.requests?.map(r=>r.receipt.requestId)??[]);assert.equal(requests.size,a.requests?.length??0,'One receipt per request');
    assert.equal(a.assessment.acceptedAgreements,a.agreements.length);
    const formIds=new Set(a.forms.map(f=>f.id));assert.equal(formIds.size,a.forms.length,'One row per private form');
    for(const answer of a.answers){assert.equal(answer.materialsVersion,s.materialsVersion);assert.ok(formIds.has(answer.formId),'Answer must join its form');}
    if(!s.postLockId)assert.ok(!a.forms.some(f=>f.kind==='post'),'Post form and lock are atomic');
    if(s.primaryFreezeId){assert.ok(recordIds.has(s.primaryFreezeId),'Missing primary freeze');
      assert.equal(a.assessment.research.primary.freezeId,s.primaryFreezeId);
      assert.equal(a.records.filter(r=>r.kind==='PRIMARY_FREEZE').length,1,'One measured freeze');
      assert.ok(formIds.has(a.records.find(r=>r.id===s.primaryFreezeId).data.readinessFormId),'Freeze must join private readiness');}
    if(s.postLockId){assert.ok(s.primaryFreezeId&&s.postLockedAt&&formIds.has(s.postLockId));const freeze=a.records.find(r=>r.id===s.primaryFreezeId);
      assert.ok(Date.parse(freeze.serverRecordedAt)<=Date.parse(s.postLockedAt),'Freeze must precede post');}
    for(const criterion of a.assessment.research.primary.criteria??[])for(const id of criterion.evidenceIds)assert.ok(recordIds.has(id),'Criterion evidence must join a record');
  }
  assert.ok(versions.size<=1,'Export separate material/challenge/rubric versions');
  for(const a of dataset.attempts)if(a.session.predecessorId){const prior=ids.get(a.session.predecessorId);assert.ok(prior,'Missing replacement predecessor');
    for(const k of ['participantId','scenario','cohortId','materialsVersion'])assert.equal(prior.session[k],a.session[k]);assert.equal(prior.session.stage,'REPLACED');}
  assert.equal(dataset.counts.attempts,ids.size);assert.equal(dataset.counts.participants,people.size);
  assert.deepEqual(dataset.counts.attemptStages,stages);assert.deepEqual(dataset.counts.initialAssignments,assignments);
  const report={schema:'hri-analysis-v2',mode:dataset.mode,version:[...versions][0]??null,attempts:ids.size,participants:people.size,
    inclusion:'Latest consented attempt per person; latest consent withdrawn/revoked excludes substantive outcomes. Linked consented attempts retain assistance/technical flow. No imputation.',
    levels:Object.fromEntries(levels.map(l=>[l,blank()]))};
  for(const list of people.values()){
    assert.equal(new Set(list.map(a=>a.session.scenario)).size,1,'One assigned level per person');const level=report.levels[list[0].session.scenario];level.invited++;
    const consented=list.filter(a=>a.session.consentedAt).sort((a,b)=>Date.parse(a.session.createdAt)-Date.parse(b.session.createdAt)||a.session.id.localeCompare(b.session.id));
    if(!consented.length){level.unconsented++;continue;}level.consented++;
    const latest=consented.at(-1),s=latest.session;if(['WITHDRAWN','REVOKED'].includes(s.stage)){level.withdrawnOrRevoked++;continue;}
    const research=latest.assessment.research;assert.equal(research.schema,'hri-replay-v2');level.eligible++;level.attemptIds.push(s.id);
    level.primary.denominator++;assert.ok(research.primary.outcome in level.primary);level.primary[research.primary.outcome]++;
    count(level.background,research.background??'NOT_SUBMITTED');count(level.readinessVersusPrimary,(research.readiness??'NOT_SUBMITTED')+'|'+research.primary.outcome);
    for(const [key,yes] of Object.entries({firstAgreement:latest.agreements.length>0,firstRehearsal:!!research.effort.firstRehearsal?.recordId,
      ready:research.readiness==='READY',unresolved:s.finishReason==='UNRESOLVED',technical:['TECHNICAL','TIMEOUT'].includes(s.finishReason),postComplete:!!s.postLockId})){
      level[key].denominator++;if(yes)level[key].count++;}
    for(const b of research.behaviours){const item=level.behaviours[b.behaviour]??={denominator:0,states:{}};item.denominator++;count(item.states,b.state);}
    level.effort.push({attemptId:s.id,...research.effort});
    if(consented.some(a=>a.records.some(r=>r.kind==='ASSISTANCE')))level.assistedParticipants++;
    level.linkedTechnicalAttempts+=consented.filter(a=>['TECHNICAL','TIMEOUT'].includes(a.session.finishReason)).length;
    level.questionnaire[latest.assessment.umuxLite.complete?'completePairs':'missingPairs']++;
  }
  return report;
}

if(process.argv[1]&&import.meta.url===pathToFileURL(process.argv[1]).href){
  const input=process.argv[2];assert.ok(input,'Usage: node tests/hri/analyze.mjs <dataset.json> [analysis.json]');
  const report=summarize(JSON.parse(await fs.readFile(input,'utf8')));
  const output=process.argv[3]??path.join(path.dirname(input),'analysis.json');await fs.writeFile(output,JSON.stringify(report,null,2)+'\n');
  console.log(JSON.stringify({output,participants:report.participants,levels:Object.fromEntries(levels.map(l=>[l,report.levels[l].primary]))}));
}
