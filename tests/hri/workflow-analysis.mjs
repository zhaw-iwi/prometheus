import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import {pathToFileURL} from 'node:url';

function increment(counts,key){counts[key]=(counts[key]??0)+1;}
function armSummary(){
  return {invited:0,consented:0,tasks:{},display:{},navigation:{},helpOpened:0,assisted:0,clientErrors:0,technical:0,withdrawn:0,earlyFinish:0,
    initialAgreement:0,opportunity:0,atOpportunity:{},revisedTermsUsed:0,questionnaireComplete:0,
    messagesToProposal:[],secondsToProposal:[],faithful:0,unknownFidelity:0,ratings:{satisfaction:{},compliance:{}}};
}
function addRatings(counts,assessment){
  for(const name of Object.keys(counts)){
    const id='post.'+name;
    increment(counts[name],assessment.exploratoryRatings[id]??assessment.missingness[id]??'NOT_SUBMITTED');
  }
}
function ratingTotals(ratings,total){
  for(const counts of Object.values(ratings)){
    counts.answered=Object.entries(counts).filter(([k])=>/^[1-7]$/.test(k)).reduce((n,[,v])=>n+v,0);
    counts.inapplicable=counts.NOT_APPLICABLE??0;counts.missing=total-counts.answered-counts.inapplicable;
  }
}
function interval(success,total){
  if(!total)return null;
  const z=1.959963984540054,z2=z*z,p=success/total,scale=1+z2/total;
  const centre=(p+z2/(2*total))/scale,margin=z*Math.sqrt(p*(1-p)/total+z2/(4*total**2))/scale;
  return [Math.max(0,centre-margin),Math.min(1,centre+margin)];
}
function outcome(faithful,unknown,n){
  return {denominator:n,confirmed:faithful,unknown,bounds:n?[faithful/n,(faithful+unknown)/n]:null,
    estimate:n&&!unknown?faithful/n:null,wilson95:unknown?null:interval(faithful,n)};
}
function compare(map,control){
  if(map.estimate===null||control.estimate===null)return null;
  const m=map.estimate,c=control.estimate,d=m-c;
  return {mapMinusControl:d,newcombe95:[d-Math.hypot(m-map.wilson95[0],control.wilson95[1]-c),
    d+Math.hypot(map.wilson95[1]-m,c-control.wilson95[0])]};
}
function codeFidelity(attempt,coding){
  const locked=!!attempt.session.finishReason||['COMPLETE','WITHDRAWN','REVOKED','REPLACED'].includes(attempt.session.stage);
  if(!locked||!attempt.manifest.recordingComplete)return null;
  if(!attempt.agreements.length)return false;
  const row=coding[attempt.session.id];
  if(!row)return null;
  const allowed=new Set(['FAITHFUL','CONFLICT','UNASSESSABLE']);
  assert.ok(allowed.has(row.first)&&allowed.has(row.second),'Two independent fidelity judgments required');
  const final=row.first===row.second?row.first:row.adjudicated;
  if(final==null)return null;
  assert.ok(allowed.has(final),'Invalid adjudicated judgment');
  return final==='UNASSESSABLE'?null:final==='FAITHFUL';
}
function observed(attempts,type){return attempts.some(a=>a.records.some(r=>r.kind==='CLIENT'&&r.data.type===type));}
export function workflowComparison(dataset,cohortId,coding={}){
  assert.ok(cohortId,'Select one cohort');
  const groups=new Map();
  for(const a of dataset.attempts.filter(a=>a.session.cohortId===cohortId)){
    const s=a.session;
    assert.equal(s.mode,dataset.mode);assert.equal(s.materialsVersion,'hri-text-v9');
    assert.ok(['MAP','CONTROL'].includes(s.workflowCondition));
    const group=groups.get(s.participantId)??[];
    assert.ok(group.every(prior=>prior.session.workflowCondition===s.workflowCondition&&prior.session.scenario===s.scenario));
    group.push(a);groups.set(s.participantId,group);
  }
  assert.ok(groups.size,'No participants in this cohort export');
  const arms={MAP:armSummary(),CONTROL:armSummary()};
  for(const attempts of groups.values()){
    const arm=arms[attempts[0].session.workflowCondition];arm.invited++;
    const consented=attempts.filter(a=>a.session.consentedAt).sort((a,b)=>
      b.session.createdAt.localeCompare(a.session.createdAt)||b.session.id.localeCompare(a.session.id));
    const a=consented[0];if(!a)continue;
    arm.consented++;increment(arm.tasks,a.session.scenario);
    const assistance=consented.flatMap(x=>x.records.filter(r=>r.kind==='ASSISTANCE'));
    if(observed(consented,'HELP'))arm.helpOpened++;
    if(assistance.length)arm.assisted++;
    if(observed(consented,'ERROR'))arm.clientErrors++;
    if(assistance.some(r=>r.data.kind==='TECHNICAL')||consented.some(x=>x.session.finishReason==='TECHNICAL'))arm.technical++;
    if(consented.some(x=>x.session.stage==='WITHDRAWN'))arm.withdrawn++;
    if(a.session.finishReason&&a.session.finishReason!=='ACTIVITY_ENDED')arm.earlyFinish++;
    const w=a.assessment.workflow,r=a.assessment.revision;
    increment(arm.display,w.display);
    const usage=w.mapMessages?'MAP_MESSAGE':w.discussions?'ACTION_ONLY':w.inspections?'INSPECTION_ONLY':w.display;
    const subgroup=arm.navigation[usage]??={participants:0,revisedTermsUsed:0,faithful:0,unknownFidelity:0,ratings:{satisfaction:{},compliance:{}}};
    subgroup.participants++;
    if(a.agreements.length)arm.initialAgreement++;
    if(r.opportunity){
      arm.opportunity++;increment(arm.atOpportunity,'eligible');
      for(const field of ['revisedProposal','assignedAccepted','revisedTermsUsed'])if(r[field])increment(arm.atOpportunity,field);
      increment(arm.atOpportunity,r.request);
    }
    if(r.revisedTermsUsed){arm.revisedTermsUsed++;subgroup.revisedTermsUsed++;}
    if(r.questionnaireComplete)arm.questionnaireComplete++;
    if(w.participantMessagesToRevisedProposal!=null)arm.messagesToProposal.push(w.participantMessagesToRevisedProposal);
    if(w.secondsFromConsentToRevisedProposal!=null)arm.secondsToProposal.push(w.secondsFromConsentToRevisedProposal);
    const fidelity=codeFidelity(a,coding);
    if(fidelity===true){arm.faithful++;subgroup.faithful++;}
    if(fidelity===null){arm.unknownFidelity++;subgroup.unknownFidelity++;}
    addRatings(arm.ratings,a.assessment);addRatings(subgroup.ratings,a.assessment);
  }
  for(const arm of Object.values(arms)){
    arm.primary=outcome(arm.faithful,arm.unknownFidelity,arm.consented);
    arm.observedRevisedUse=outcome(arm.revisedTermsUsed,0,arm.consented);
    ratingTotals(arm.ratings,arm.consented);
    for(const group of Object.values(arm.navigation))ratingTotals(group.ratings,group.participants);
  }
  return {cohortId,mode:dataset.mode,arms,faithfulDifference:compare(arms.MAP.primary,arms.CONTROL.primary),
    observedUseDifference:compare(arms.MAP.observedRevisedUse,arms.CONTROL.observedRevisedUse)};
}
if(process.argv[1]&&import.meta.url===pathToFileURL(process.argv[1]).href){
  const [dataset,cohort,codes]=process.argv.slice(2);
  const read=async file=>JSON.parse(await fs.readFile(file,'utf8'));
  console.log(JSON.stringify(workflowComparison(await read(dataset),cohort,codes?await read(codes):{}),null,2));
}
