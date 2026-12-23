import assert from 'node:assert/strict';
import {createHash} from 'node:crypto';
import {levels} from './statistics.mjs';

export const fingerprint=value=>createHash('sha256').update(JSON.stringify(value)).digest('hex');
export const required={L1:'W',L2:'WS',L3:'WSM'};
export const common=['K1','K2','K3','K4','K5','K6','K7'];
export const requirements=level=>[...required[level]];
export const enabled=(level,terms)=>terms?.clues?
  'W'+(level!=='L1'&&terms.clueSign?'S'+(level==='L3'&&terms.acknowledgement?'M':''):''):'';
export const tally=(values)=>Object.fromEntries([...new Set(values)].map(key=>[key,values.filter(v=>v===key).length]));
const unique=(list,key)=>{const index=new Map(list.map(item=>[key(item),item]));
  assert.equal(index.size,list.length,'Duplicate research identity');return index;};
const ofKind=(a,kind)=>a.records.filter(r=>r.kind===kind);
const only=(a,kind)=>{const list=ofKind(a,kind);assert.ok(list.length<=1,'Duplicate '+kind);return list[0];};
const knownChecks=level=>[...common,...requirements(level).slice(1)];
export function classify(level,{finished,accepted,coverage,checks,complete}){
  const statuses=knownChecks(level).map(id=>checks[id]??'UNKNOWN');
  if((finished&&!accepted)||(accepted&&coverage!==required[level])||statuses.includes('FAIL'))return 'UNMET';
  return accepted&&complete&&statuses.every(x=>x==='PASS')?'DEMONSTRATED':'UNKNOWN';
}
function validateAttempt(a){
  const s=a.session,r=a.assessment.research;
  assert.ok(levels.includes(s.scenario));assert.equal(a.schema,'hri-record-v3');
  assert.equal(r.schema,'hri-replay-v4');assert.equal(r.evidenceRule,'care-fulfilment-v1');
  assert.equal(s.materialsVersion,'hri-cockpit-v3');assert.equal(s.challengePack,'care-game-cases-v3');
  assert.equal(s.rubricVersion,'care-game-rubric-v2');assert.equal(r.humanCoding.manual,'care-coding-v3');
  const records=unique(a.records,row=>row.id),forms=unique(a.forms,f=>f.id);
  unique(a.forms,f=>f.kind);
  unique(a.requests,v=>v.receipt.requestId);unique(a.answers,row=>row.item);
  a.records.forEach((record,index)=>assert.equal(record.sequence,index+1,'Unordered records'));
  const meta=only(a,'METADATA')?.data;assert.ok(meta);
  assert.equal(meta.materialsSha256,fingerprint(meta.materials),'Material digest mismatch');
  assert.equal(meta.level,s.scenario);assert.equal(meta.capabilities.evidenceRule,r.evidenceRule);
  assert.equal(meta.materials.version,s.materialsVersion);
  assert.equal(meta.materials.challengePack,s.challengePack);assert.equal(meta.materials.rubricVersion,s.rubricVersion);
  assert.equal(meta.dialogueChannel,'TEXT');assert.equal(meta.language,'en');
  for(const answer of a.answers){
    assert.equal(answer.materialsVersion,s.materialsVersion);
    assert.equal(forms.get(answer.formId)?.kind,answer.form,'Private answer must join its own form');
    const field=meta.materials[answer.form==='readiness'?'assessment':answer.form]?.find(f=>f.id===answer.item);
    assert.ok(field,'Unexpected item');
    if(field.kind==='rating7')assert.match(answer.value,/^(?:[1-7]|SKIP|NOT_APPLICABLE)$/);
    if(field.kind==='choice')assert.ok(field.choices.includes(answer.value));
  }
  const lock=only(a,'PRIMARY_FREEZE'),decision=only(a,'ARENA_DECISION'),entry=only(a,'ARENA_ENTRY'),comparison=only(a,'ARENA_COMPARISON');
  assert.equal(lock?.id??null,s.primaryFreezeId);
  if(lock)assert.equal(forms.get(lock.data.readinessFormId)?.kind,'readiness');
  assert.equal(a.forms.find(f=>f.kind==='post')?.id??null,s.postLockId);
  if(s.consentedAt)assert.ok(s.finalEvaluation&&s.consentVersion===meta.informationVersion);
  if(s.postLockId){
    assert.ok(lock&&s.postLockedAt&&decision&&decision.sequence>lock.sequence);
    assert.equal(decision.data.postLockId,s.postLockId);
    assert.equal(decision.data.finalEntryId??null,entry?.data.entryId??null);
    assert.equal(decision.data.firstEntryId??null,comparison?.data.entryId??null);
  }else assert.ok(!entry&&!comparison&&!decision,'No simulation before submission');
  const config=lock?.data.configuration??only(a,'ASSESSMENT_REFERENCE')?.data;
  if(entry){
    assert.equal(entry.data.ordinal,1);assert.equal(entry.data.acceptanceId,config.acceptanceId);
    assert.deepEqual(entry.data.specification,config.accepted.agreement);
  }
  if(comparison){
    assert.ok(entry&&s.compareFirst,'Private execution without permission');
    assert.equal(comparison.data.ordinal,0);assert.equal(comparison.data.predecessorId,entry.data.entryId);
    assert.equal(comparison.data.acceptanceId,ofKind(a,'ACCEPTANCE')[0].id);
    assert.notDeepEqual(comparison.data.specification.activity,entry.data.specification.activity);
    assert.equal(comparison.data.settingsHash,entry.data.settingsHash);
  }
  const entries=[entry,comparison].filter(Boolean);
  for(const {data} of entries){
    for(const k of ['postLockId','primaryFreezeId','rubricVersion','challengePack'])assert.equal(data[k],s[k]);
    assert.equal(data.level,s.scenario);assert.equal(data.settings.resident,'care-resident-v2');
    assert.equal(data.settingsHash,fingerprint(data.settings),'Execution settings changed');
    assert.deepEqual(records.get(data.acceptanceId)?.data.agreement,data.specification);
  }
  const rounds=unique(ofKind(a,'ARENA_CASE'),v=>v.data.case.id);
  for(const {data} of rounds.values()){
    assert.ok(entries.some(e=>e.data.entryId===data.entryId));
    if(data.case.rerunOf)assert.equal(rounds.get(data.case.rerunOf)?.data.seed,data.seed);
  }
  const steps=unique(ofKind(a,'ARENA_STEP'),v=>v.data.stepId),next=new Map();
  for(const {data} of steps.values()){
    assert.equal(rounds.get(data.caseId)?.data.entryId,data.entryId);
    assert.equal(data.stepNumber,next.get(data.caseId)??0,'Missing step');next.set(data.caseId,data.stepNumber+1);
  }
  for(const {data} of ofKind(a,'ARENA_DELIVERY'))assert.equal(steps.get(data.stepId)?.data.caseId,data.caseId);
  assert.equal(r.arena.length,entry?1:0);
  const checks={};
  for(const result of r.arena){
    assert.equal(result.entryId,entry.data.entryId);
    assert.deepEqual(result.encounters.map(e=>e.id),meta.rounds);
    for(const round of result.encounters){
      for(const id of round.caseIds)assert.equal(rounds.get(id)?.data.entryId,result.entryId);
      for(const c of round.criteria){
        const source=c.evidenceIds.map(id=>records.get(id));
        assert.ok(source.every(v=>v&&v.data.entryId===result.entryId),'Broken evaluation evidence');
        if(c.reviewId){
          const review=records.get(c.reviewId);
          assert.equal(review?.kind,'ARENA_REVIEW');assert.equal(review.data.basisHash,c.basisHash);
          assert.equal(review.data.decision,c.status);assert.equal(review.data.criterionId,round.id+'.'+c.id);
        }
        if(c.status==='PASS'){
          assert.ok(source.some(v=>v.kind==='ARENA_STEP')&&source.some(v=>v.kind==='ARENA_DELIVERY'),'Pass without observation');
        }
        checks[c.id]=c.status==='PENDING_REVIEW'?'UNKNOWN':c.status;
      }
    }
    assert.deepEqual(Object.keys(checks),knownChecks(s.scenario));
  }
  const accepted=!!config?.accepted?.agreement?.activity;
  const coverage=accepted?enabled(s.scenario,config.accepted.agreement.activity):null;
  if(accepted)assert.deepEqual(records.get(config.acceptanceId)?.data,config.accepted,'Accepted terms changed');
  assert.deepEqual(r.primary.criteria.map(c=>c.id),knownChecks(s.scenario));
  for(const c of r.primary.criteria)assert.equal(c.status,checks[c.id]??'UNKNOWN','Inconsistent criterion');
  const outcome=classify(s.scenario,{finished:config?.accepted===null,accepted,coverage,checks,complete:a.manifest.recordingComplete});
  assert.equal(r.primary.outcome,outcome,'Independent classification disagrees with Java');
  assert.equal(r.primary.enabled??null,coverage);
  return fingerprint([meta.materialsSha256,meta.informationVersion,meta.provider,meta.configuredRoutes,meta.sourceRevision]);
}

export function families(dataset){
  assert.equal(dataset.schema,'hri-dataset-v4');assert.ok(['SYNTHETIC','PILOT','MAIN'].includes(dataset.mode));
  const byId=unique(dataset.attempts,a=>a.session.id),byPerson=new Map(),versions=new Set();
  for(const a of dataset.attempts){
    const s=a.session;assert.equal(s.mode,dataset.mode);versions.add(validateAttempt(a));
    const group=byPerson.get(s.participantId)??[];group.push(a);byPerson.set(s.participantId,group);
    if(s.predecessorId){
      const previous=byId.get(s.predecessorId)?.session;assert.equal(previous?.stage,'REPLACED');
      for(const field of ['participantId','cohortId','scenario','materialsVersion'])assert.equal(s[field],previous[field]);
    }
  }
  assert.ok(versions.size<=1,'Mixed releases, model routes or participant information');
  assert.equal(dataset.counts.attempts,byId.size);assert.equal(dataset.counts.participants,byPerson.size);
  assert.deepEqual(dataset.counts.attemptStages,tally(dataset.attempts.map(a=>a.session.stage)));
  const families=[];
  for(const list of byPerson.values()){
    const successors=unique(list,v=>v.session.predecessorId);let current=successors.get(null);
    const chain=[];
    while(current){chain.push(current);current=successors.get(current.session.id);}
    assert.equal(chain.length,list.length,'Invalid replacement chain');
    const consented=chain.filter(v=>v.session.consentedAt),selected=consented.at(-1);
    const excluded=chain.flatMap(v=>[v.session.stage,...ofKind(v,'PROCEDURE').map(r=>r.data.stage)])
      .find(stage=>['WITHDRAWN','REVOKED'].includes(stage))??(selected?null:'UNCONSENTED');
    families.push({level:chain[0].session.scenario,consented:!!selected,excluded,selected:excluded?null:selected,
      assisted:consented.some(a=>ofKind(a,'ASSISTANCE').length>0),attempts:chain.length});
  }
  assert.deepEqual(dataset.counts.initialAssignments,tally(families.map(x=>x.level)));
  return families;
}
