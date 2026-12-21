import assert from 'node:assert/strict';
import {createHash} from 'node:crypto';

export const fingerprint = dataset => createHash('sha256').update(JSON.stringify(dataset)).digest('hex');
const terms = ['limit','clues','clueCost','clueSign','acknowledgement','revealAtEnd'];
const fields = {
  change:['NEW','RETAINED','CHANGED','DROPPED','OPEN','UNKNOWN'],
  source:['PARTICIPANT','AGENT','BRIEF','GUIDE','UNKNOWN'],
  prompt:['PROMPTED','SPONTANEOUS','AMBIGUOUS','NOT_OBSERVED'],
  communication:['FAITHFUL','CONFLICT','ALTERNATIVE','UNSPOKEN','NO_AGREEMENT','UNKNOWN'],
  repair:['NO_OPPORTUNITY','NO_ATTEMPT','UNRESOLVED','RESOLVED','UNKNOWN'],
  understanding:['SUPPORTED','CONTRADICTED','NOT_APPLICABLE','UNKNOWN'],
  use:['OBSERVED','UNTESTED','UNKNOWN']
};
const increment=(data,key)=>{data[key]=(data[key]??0)+1;};
export function paperTables(){
  return {preArenaPrimary:{SUCCESS:0,NONFULFILLMENT:0,UNKNOWN:0},transitions:{},unassisted:{},finish:{},
    confidence:{},preference:{},accounts:{},ratings:{},effort:{},terms:[],fidelity:{},pairs:{},encounters:{},
    coding:{pending:0,completed:0,peopleWithOpportunity:0,peopleWithResolvedRepair:0,agreement:{},labels:{},examples:{},histories:[]}};
}

export function validateEvidence(a){
  const r=a.assessment.research,s=a.session,records=new Map(a.records.map(x=>[x.id,x]));
  const forms=new Map(a.forms.map(f=>[f.id,f.kind]));
  assert.equal(a.schema,'hri-record-v2');
  assert.deepEqual([s.materialsVersion,s.challengePack,s.rubricVersion],['hri-cockpit-v2','care-game-cases-v2','care-game-rubric-v1']);
  assert.equal(r.schema,'hri-replay-v3');
  assert.equal(r.evidenceRule,'care-preparation-evidence-v2');
  assert.equal(a.records.find(x=>x.kind==='METADATA')?.data.capabilities.evidenceRule,r.evidenceRule);
  assert.ok(['SUCCESS','NONFULFILLMENT','UNKNOWN'].includes(r.primary.outcome));
  assert.equal(r.humanCoding.manual,'care-coding-v2');
  assert.equal(r.fidelity.version,'care-fidelity-v1');
  assert.equal(new Set(a.answers.map(x=>JSON.stringify([x.formId,x.item]))).size,a.answers.length,'Duplicate answer');
  for(const x of a.answers)assert.equal(forms.get(x.formId),x.form);
  if(s.postLockId)assert.equal(forms.get(s.postLockId),'post');
  if(s.primaryFreezeId){
    const frozen=records.get(s.primaryFreezeId);
    assert.equal(frozen?.kind,'PRIMARY_FREEZE');
    assert.equal(forms.get(frozen.data.readinessFormId),'readiness');
    const id=frozen.data.configuration.acceptanceId;
    if(id){
      assert.equal(records.get(id)?.kind,'ACCEPTANCE');
      assert.deepEqual(records.get(id).data,frozen.data.configuration.accepted);
    }
    assert.equal(r.primary.acceptanceId??null,id??null);
  }
  for(const p of r.history.proposals){
    assert.equal(records.get(p.recordId)?.kind,'TURN');
    if(p.predictionFormId)assert.equal(forms.get(p.predictionFormId),'prediction.'+p.revision);
    if(p.acceptanceId)assert.ok(r.history.commitments.some(c=>c.acceptanceId===p.acceptanceId&&c.proposalId===p.recordId));
  }
  for(const c of r.history.commitments){
    assert.equal(records.get(c.acceptanceId)?.kind,'ACCEPTANCE');
    assert.deepEqual(records.get(c.acceptanceId).data.agreement.activity,c.terms);
    assert.equal(records.get(c.recordId)?.kind,'TURN');
    assert.equal(records.get(c.recordId).data.requestId,c.requestId);
    if(c.proposalId)assert.ok(r.history.proposals.some(p=>p.recordId===c.proposalId&&p.acceptanceId===c.acceptanceId));
    if(c.firstUseId)assert.equal(records.get(c.firstUseId)?.data['study.careGame']?.agreementRevision,c.revision);
  }
  for(const row of [...r.fidelity.rehearsal,...r.fidelity.arena]){
    assert.ok(records.has(row.termsRecordId));
    for(const check of Object.values(row.checks)){
      for(const id of check.evidenceIds)assert.ok(records.has(id),'Unknown execution evidence');
      if(['FULFILLED','VIOLATED'].includes(check.status))assert.ok(check.evidenceIds.length);
    }
  }
  assert.notEqual(r.transfer.status,'UNMATCHED','Incompatible comparison evidence');
  const comparisons=a.records.filter(x=>x.kind==='ARENA_COMPARISON');
  assert.ok(comparisons.length<=1);
  if(comparisons.length){
    const entry=comparisons[0].data;
    assert.equal(s.mode,'SYNTHETIC');assert.equal(entry.ordinal,0);
    assert.equal(entry.primaryFreezeId,s.primaryFreezeId);assert.equal(entry.postLockId,s.postLockId);
    assert.equal(entry.acceptanceId,r.history.commitments[0]?.acceptanceId);
    assert.equal(entry.settingsHash,r.arena[0]?.settingsHash);
    assert.equal(entry.entryId,r.transfer.privateScore?.entryId);
  }
}

function indexLabels(list,ids){
  const labels=new Map();
  for(const item of list){
    assert.ok(item.id&&!labels.has(item.id)&&terms.includes(item.term),'Invalid coding unit');
    assert.ok(item.rationale?.trim()&&item.evidenceIds?.length,'Missing rationale or evidence');
    for(const id of item.evidenceIds)assert.ok(ids.has(id),'Unknown coding evidence');
    for(const [field,values] of Object.entries(fields))assert.ok(values.includes(item[field]),'Invalid '+field);
    if(item.communication==='UNSPOKEN')assert.ok(['NO_OPPORTUNITY','UNKNOWN'].includes(item.repair));
    labels.set(item.id,item);
  }
  return labels;
}

function code(table,attempt,work){
  if(!work){table.pending++;return;}
  assert.ok(work.firstCoder?.reviewer&&work.secondCoder?.reviewer&&work.firstCoder.reviewer!==work.secondCoder.reviewer);
  const ids=new Set([...attempt.forms,...attempt.records].map(r=>r.id));
  for(const record of attempt.records)for(const event of record.data.events??[])ids.add(event.id);
  const [a,b,final]=[work.firstCoder,work.secondCoder,work.adjudicated].map(x=>indexLabels(x?.requirements??[],ids));
  assert.deepEqual(new Set(a.keys()),new Set(b.keys()),'Reconcile coding units before analysis');
  for(const [id,left] of a){
    const right=b.get(id);assert.equal(left.term,right.term);
    for(const field of Object.keys(fields)){
      const score=table.agreement[field]??={same:0,compared:0};
      score.compared++;if(left[field]===right[field])score.same++;
    }
  }
  if(!work.adjudicated){table.pending++;return;}
  assert.ok(work.adjudicated.reviewer&&work.adjudicated.rationale?.trim());
  assert.deepEqual(new Set(final.keys()),new Set(a.keys()));
  table.completed++;
  let opportunity=false,resolved=false;
  for(const [id,item] of final){
    assert.equal(item.term,a.get(id).term);
    for(const field of Object.keys(fields))increment(table.labels[field]??={},item[field]);
    opportunity||=['RESOLVED','NO_ATTEMPT','UNRESOLVED'].includes(item.repair);
    resolved||=item.repair==='RESOLVED';
    const row={attemptId:attempt.session.id,id,term:item.term,evidenceIds:item.evidenceIds,
      ...Object.fromEntries(Object.keys(fields).map(field=>[field,item[field]]))};
    table.histories.push(row);
    if(['RESOLVED','UNRESOLVED','NO_ATTEMPT'].includes(item.repair))table.examples[item.repair]??=row;
  }
  if(opportunity)table.peopleWithOpportunity++;
  if(resolved)table.peopleWithResolvedRepair++;
}

export function observe(table,attempt,assisted,work){
  const a=attempt.assessment,r=a.research,s=attempt.session;
  const primary=r.primary.outcome,pre=r.preArenaPrimary.outcome;
  assert.ok(Object.hasOwn(table.preArenaPrimary,pre));
  increment(table.preArenaPrimary,pre);increment(table.transitions,pre+'|'+primary);
  if(!assisted)increment(table.unassisted,primary);
  increment(table.finish,s.finishReason??'NOT_FINISHED');
  increment(table.confidence,(r.confidence??'NOT_SUBMITTED')+'|'+primary);
  increment(table.preference,r.initialPreference+'|'+r.finalPreference);
  for(const [id,state] of Object.entries(a.accountCoverage??{}))increment(table.accounts[id]??={},state);
  for(const [id,value] of Object.entries({...a.exploratoryRatings,raw:a.umuxLite.raw0to100,adjusted:a.umuxLite.regressionAdjusted2013}))
    increment(table.ratings[id]??={},value??a.missingness?.[id]??'MISSING');
  for(const key of ['typedTurns','demonstrations','guideCues','studyHelp','operatorAssistance','acceptedConfigurations','usedRevisions'])
    increment(table.effort[key]??={},r.effort[key]??'UNKNOWN');
  const accepted=attempt.records.filter(record=>record.kind==='ACCEPTANCE');
  const first=accepted.find(record=>record.data.ordinal===1);
  const last=accepted.find(record=>record.id===r.primary.acceptanceId);
  const latest=r.history.commitments.find(c=>c.acceptanceId===last?.id);
  const firstTerms=first?.data.agreement.activity,lastTerms=last?.data.agreement.activity;
  table.terms.push({attemptId:s.id,first:first?.id??null,last:last?.id??null,
    firstTerms:firstTerms??null,finalTerms:lastTerms??null,
    changes:firstTerms&&lastTerms?terms.filter(k=>firstTerms[k]!==lastTerms[k]):null,
    proposals:r.history.proposals.map(p=>p.recordId),firstUse:latest?.firstUseId??null});
  const entry=r.arena?.find(e=>e.ordinal===1);
  for(const row of r.fidelity.arena.filter(c=>entry&&c.entryId===entry.entryId)){
    for(const [term,check] of Object.entries(row.checks))increment(table.fidelity[row.caseName+'|'+term]??={},check.status);
  }
  increment(table.pairs,r.transfer.status);
  for(const e of r.transfer.encounters)increment(table.encounters[e.id]??={},e.outcome);
  code(table.coding,attempt,work);
}
