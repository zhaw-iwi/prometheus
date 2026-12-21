import {fingerprint,paperTables,validateEvidence,observe} from './paper.mjs';
import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import {pathToFileURL} from 'node:url';

const levels=['L1','L2','L3'];
const count=(table,key)=>table[key]=(table[key]??0)+1;
const metric=()=>({count:0,denominator:0});
const blank=()=>({paper:paperTables(),invited:0,consented:0,eligible:0,withdrawnOrRevoked:0,unconsented:0,
  firstAgreement:metric(),firstRehearsal:metric(),ready:metric(),unresolved:metric(),technical:metric(),postComplete:metric(),
  primary:{SUCCESS:0,NONFULFILLMENT:0,UNKNOWN:0,denominator:0},background:{},behaviours:{},readinessVersusPrimary:{},
  effort:[],assistedParticipants:0,linkedTechnicalAttempts:0,questionnaire:{completePairs:0,missingPairs:0},attemptIds:[],
  arena:{denominator:0,entered:0,complete:0,incomplete:0,pendingCriteria:0,exploratoryEntries:0,technicalReruns:0,notEntered:{},pairedFirstResults:[]}});

/** Replays participant denominators from versioned, restricted exports. Answer rows are never the analysis unit. */
export function summarize(dataset,coding=null){
  const datasetSha256=fingerprint(dataset);
  if(coding){assert.equal(coding.datasetSha256,datasetSha256);assert.equal(coding.schema,'care-coding-v2');}
  const remaining=new Set(Object.keys(coding?.attempts??{}));
  assert.equal(dataset.schema,'hri-dataset-v3');const ids=new Map(),people=new Map(),stages={},assignments={},versions=new Set();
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
    validateEvidence(a);
    const submissions=a.assessment.research.arena??[];
    const arenaCases=new Map(a.records.filter(r=>r.kind==='ARENA_CASE').map(r=>[r.data.case.id,r.data]));
    const arenaSteps=new Map(a.records.filter(r=>r.kind==='ARENA_STEP').map(r=>[r.data.stepId,r.data]));
    for(const [caseId,run] of arenaCases){const steps=[...arenaSteps.values()].filter(s=>s.caseId===caseId).sort((a,b)=>a.stepNumber-b.stepNumber);
      for(let n=0;n<steps.length;n++){assert.equal(steps[n].stepNumber,n,'Arena steps must have explicit contiguous order');assert.equal(steps[n].entryId,run.entryId);}}
    for(const r of a.records.filter(r=>r.kind==='ARENA_DELIVERY')){const step=arenaSteps.get(r.data.stepId);assert.ok(step,'Arena delivery must join a committed step');assert.equal(r.data.caseId,step.caseId);assert.equal(r.data.entryId,step.entryId);}
    assert.ok(submissions.length<=2,'At most one first and one exploratory entry');
    for(const entry of submissions){assert.equal(entry.primaryFreezeId,s.primaryFreezeId);assert.equal(entry.postLockId,s.postLockId);assert.equal(entry.level,s.scenario);
      const record=a.records.find(r=>r.kind==='ARENA_ENTRY'&&r.data.entryId===entry.entryId);assert.ok(record,'Entry must join its frozen record');assert.ok(Date.parse(s.postLockedAt)<=Date.parse(record.serverRecordedAt),'Post must precede entry');
      assert.deepEqual(entry.encounters.map(e=>e.id),['AS_AGREED','MISUNDERSTANDING','CHANGES_COURSE']);
      for(const e of entry.encounters)for(const id of e.caseIds)assert.equal(arenaCases.get(id)?.entryId,entry.entryId,'Encounter must join its isolated cases');
      if(entry.ordinal===1)assert.equal(entry.acceptanceId,a.records.find(r=>r.id===s.primaryFreezeId).data.configuration.acceptanceId);
      else assert.ok(submissions.some(first=>first.ordinal===1&&first.entryId===entry.predecessorId),'Exploratory entry links its first submission');
      for(const e of entry.encounters)for(const c of e.criteria){for(const id of c.evidenceIds)assert.ok(recordIds.has(id),'Arena criterion evidence must join');if(c.reviewId)assert.ok(recordIds.has(c.reviewId),'Review must join');}
    }
  }
  assert.ok(versions.size<=1,'Export separate material/challenge/rubric versions');
  for(const a of dataset.attempts)if(a.session.predecessorId){const prior=ids.get(a.session.predecessorId);assert.ok(prior,'Missing replacement predecessor');
    for(const k of ['participantId','scenario','cohortId','materialsVersion'])assert.equal(prior.session[k],a.session[k]);assert.equal(prior.session.stage,'REPLACED');}
  assert.equal(dataset.counts.attempts,ids.size);assert.equal(dataset.counts.participants,people.size);
  assert.deepEqual(dataset.counts.attemptStages,stages);assert.deepEqual(dataset.counts.initialAssignments,assignments);
  const report={schema:'hri-analysis-v3',datasetSha256,codingSha256:coding?fingerprint(coding):null,mode:dataset.mode,version:[...versions][0]??null,attempts:ids.size,participants:people.size,
    inclusion:'Latest consented attempt per person; latest consent withdrawn/revoked excludes substantive outcomes. Linked consented attempts retain assistance/technical flow. No imputation.',
    levels:Object.fromEntries(levels.map(l=>[l,blank()]))};
  for(const list of people.values()){
    assert.equal(new Set(list.map(a=>a.session.scenario)).size,1,'One assigned level per person');const level=report.levels[list[0].session.scenario];level.invited++;
    const consented=list.filter(a=>a.session.consentedAt).sort((a,b)=>Date.parse(a.session.createdAt)-Date.parse(b.session.createdAt)||a.session.id.localeCompare(b.session.id));
    if(!consented.length){level.unconsented++;continue;}level.consented++;
    const latest=consented.at(-1),s=latest.session;if(['WITHDRAWN','REVOKED'].includes(s.stage)){level.withdrawnOrRevoked++;continue;}
    const research=latest.assessment.research;assert.equal(research.schema,'hri-replay-v3');level.eligible++;level.attemptIds.push(s.id);
    level.primary.denominator++;assert.ok(research.primary.outcome in level.primary);level.primary[research.primary.outcome]++;
    for(const key of ['practice','training','student','chatbot','robot'])
      count(level.background[key]??={},research.background[key]??'NOT_SUBMITTED');
    count(level.readinessVersusPrimary,(research.readiness??'NOT_SUBMITTED')+'|'+research.primary.outcome);
    for(const [key,yes] of Object.entries({firstAgreement:latest.agreements.length>0,firstRehearsal:!!research.effort.firstRehearsal?.recordId,
      ready:research.readiness==='READY',unresolved:s.finishReason==='UNRESOLVED',technical:['TECHNICAL','TIMEOUT'].includes(s.finishReason),postComplete:!!s.postLockId})){
      level[key].denominator++;if(yes)level[key].count++;}
    for(const b of research.behaviours){const item=level.behaviours[b.behaviour]??={denominator:0,states:{}};item.denominator++;count(item.states,b.state);}
    level.effort.push({attemptId:s.id,...research.effort});
    const assisted=consented.some(a=>a.records.some(r=>r.kind==='ASSISTANCE'));
    if(assisted)level.assistedParticipants++;
    observe(level.paper,latest,assisted,coding?.attempts[s.id]);remaining.delete(s.id);
    level.linkedTechnicalAttempts+=consented.filter(a=>['TECHNICAL','TIMEOUT'].includes(a.session.finishReason)).length;
    level.questionnaire[latest.assessment.umuxLite.complete?'completePairs':'missingPairs']++;
    const arena=level.arena,entries=research.arena??[],first=entries.find(e=>e.ordinal===1);arena.denominator++;
    arena.exploratoryEntries+=entries.filter(e=>e.ordinal>1).length;
    arena.technicalReruns+=latest.records.filter(r=>r.kind==='ARENA_CASE'&&r.data.case?.runNumber>0).length;
    if(!first)count(arena.notEntered,!s.postLockId?'POST_NOT_LOCKED':!research.primary.acceptanceId?'NO_ACCEPTED_CONFIGURATION':'OPTIONAL_NO_ENTRY');
    else {arena.entered++;arena[first.status==='COMPLETE'?'complete':'incomplete']++;arena.pendingCriteria+=first.encounters.reduce((n,e)=>n+e.pending,0);
      arena.pairedFirstResults.push({attemptId:s.id,entryId:first.entryId,level:s.scenario,encounters:first.encounters.map(e=>({id:e.id,earned:e.earned,available:e.available,pending:e.pending,status:e.status}))});}
  }
  assert.equal(remaining.size,0,'Coding cannot include excluded or missing people');
  report.attemptStages=stages;
  return report;
}

if(process.argv[1]&&import.meta.url===pathToFileURL(process.argv[1]).href){
  const input=process.argv[2];assert.ok(input,'Usage: node tests/hri/analyze.mjs <dataset.json> [analysis.json]');
  const coding=process.argv[4]?JSON.parse(await fs.readFile(process.argv[4],'utf8')):null;
  const report=summarize(JSON.parse(await fs.readFile(input,'utf8')),coding);
  const output=process.argv[3]??path.join(path.dirname(input),'analysis.json');await fs.writeFile(output,JSON.stringify(report,null,2)+'\n');
  console.log(JSON.stringify({output,participants:report.participants,levels:Object.fromEntries(levels.map(l=>[l,report.levels[l].primary]))}));
}
