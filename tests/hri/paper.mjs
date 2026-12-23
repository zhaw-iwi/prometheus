import {required,requirements,enabled,tally,common} from './research.mjs';
import {describe,reliability,finite} from './statistics.mjs';

const numbers=Object.fromEntries(Array.from({length:7},(_,i)=>[String(i+1),i+1]));
const items=(prefix,count)=>Array.from({length:count},(_,i)=>prefix+(i+1));
const survey=[...items('A',4),...items('U',2),...items('P',4),...items('I',2),...items('G',7),'E1'];
const background=items('B',6);
const checks={W:'K2',S:'S',M:'M'};
const count=(rows,predicate)=>rows.filter(predicate).length;
const divide=(a,b)=>b?a/b:null;
const lookup=(keys,get)=>Object.fromEntries(keys.map(key=>[key,get(key)]));
const cross=(rows,a,b)=>tally(rows.map(row=>[a(row),b(row)].join('|')));
const rating=(row,item)=>numbers[row.responses[item]]??null;
const elapsed=(end,start)=>end&&start?(Date.parse(end)-Date.parse(start))/1000:null;
const coverage=(code,level)=>code==null?null:code.length/required[level].length;

function matched(research){
  const transfer=research.transfer;
  const result={status:transfer.status,terms:transfer.changedTerms??[],checks:{}};
  if(!['PAIRED','REUSED'].includes(result.status))return result;
  const final=research.arena[0],baseline=transfer.privateScore??final;
  const flatten=entry=>entry.encounters.flatMap(e=>e.criteria);
  for(const end of flatten(final)){
    const before=flatten(baseline).find(c=>c.id===end.id)?.status;
    result.checks[end.id]=![before,end.status].every(x=>['PASS','FAIL'].includes(x))?'INDETERMINATE':
      before===end.status?'UNCHANGED':end.status==='PASS'?'IMPROVED':'WORSENED';
  }
  return result;
}
function fidelity(research){
  const result={},entry=research.arena[0];
  const order=['INAPPLICABLE','UNTESTED','FULFILLED','UNKNOWN','VIOLATED'];
  for(const row of research.fidelity.arena.filter(item=>entry&&item.entryId===entry.entryId))
    for(const [name,check] of Object.entries(row.checks)){
      if(!result[name]||order.indexOf(result[name].status)<order.indexOf(check.status))
        result[name]={status:check.status,caseId:row.caseId,evidenceIds:check.evidenceIds};
    }
  return result;
}
export function person(family,labels){
  const a=family.selected,s=a.session,r=a.assessment.research,history=r.history,level=family.level;
  const versions=list=>list.map(item=>({id:item.recordId,acceptanceId:item.acceptanceId,recordId:item.recordId,
    coverage:enabled(level,item.terms),changes:Object.keys(item.changes),firstUseId:item.firstUseId??null}));
  const proposals=versions(history.proposals),commitments=versions(history.commitments);
  const first=proposals[0]?.coverage??null,final=commitments.at(-1)?.coverage??null;
  const responses=Object.fromEntries(a.answers.filter(answer=>!answer.item.startsWith('O')).map(answer=>[answer.item,answer.value]));
  const primary=r.primary,observed=Object.fromEntries(primary.criteria.map(c=>[c.id,c.status]));
  const records=a.records,events=type=>records.filter(record=>record.kind===type);
  const finish=events('ASSESSMENT_REFERENCE')[0],started=!!s.interactionStartedAt;
  const assessment=a.assessment,effort=r.effort;
  const paired=first!==null&&final!==null;
  const outcome=primary.outcome,confidence=numbers[responses.A3];
  const primaryEntry=r.arena[0];
  const episodes=(labels?.episodes??[]).map(e=>({
    term:e.term,outcome:e.outcome,startId:e.startId,repairId:e.repairId,kind:e.kind,initiator:e.initiator,
    phase:events('ACCEPTANCE').some(v=>v.sequence<records.find(row=>row.id===e.startId).sequence)?'AFTER':'BEFORE',
    reopened:!!e.reopens,acceptanceId:e.acceptanceId,useId:e.useId,
    finalVerified:e.acceptanceId===primary.acceptanceId&&observed[checks[e.term]]==='PASS'
  }));
  const textRequests=a.requests.filter(q=>q.receipt.inputType==='obs.user_utterance'&&q.receipt.entryRoute!=='STOP_BUTTON');
  return {id:s.id,participantId:s.participantId,level,outcome,assisted:family.assisted,replacements:family.attempts-1,
    started,briefed:events('PROCEDURE').some(v=>v.data.stage==='BRIEFING'),finish:s.finishReason,locked:!!s.postLockId,
    noAgreement:!!finish&&!finish.data.accepted,recording:a.manifest.recordingComplete,
    messages:started?effort.typedTurns:null,elapsed:elapsed(finish?.serverRecordedAt,s.interactionStartedAt),
    turnSeconds:textRequests.map(q=>elapsed(q.receipt.finishedAt,q.receipt.receivedAt)).filter(finite),
    errors:a.requests.filter(q=>q.receipt.status!=='COMMITTED').length,effort,
    proposals,commitments,pending:!!finish?.data.newerDraft,first,final,change:paired?coverage(final,level)-coverage(first,level):null,
    checks:observed,commonPassed:primary.commonPassed,unknown:primary.unknown,unmet:primary.unmet,
    evidence:primary.criteria.map(c=>({id:c.id,ids:c.evidenceIds,opportunity:c.opportunity,review:c.reviewId})),
    simulation:primaryEntry?.status??'NO_ENTRY',viewed:events('ARENA_FEEDBACK').some(e=>e.data.surface==='RESULTS'),
    retries:events('ARENA_CASE').filter(e=>e.data.case.rerunOf).length,fidelity:fidelity(r),matched:matched(r),
    responses,comments:assessment.accountCoverage,umux:assessment.umuxLite.raw0to100,
    usefulness:assessment.usefulness,reuse:assessment.intentionToReuse,effortRating:numbers[responses.E1]??null,
    confidence:!confidence?'MISSING':confidence<4?'LOW':confidence===4?'NEUTRAL':'HIGH',
    coding:labels?{instructionId:labels.instructionId,capabilityId:labels.capabilityId,requirements:labels.requirements,
      opportunity:labels.opportunity,episodes}:null};
}
function rated(rows){
  return lookup(['umux','usefulness','reuse','effortRating'],k=>describe(rows.map(row=>row[k])));
}
export function paperTables(level,flow,people){
  const rows=people.filter(p=>p.level===level),families=flow.filter(f=>f.level===level);
  const n=rows.length,success=p=>p.outcome==='DEMONSTRATED',demonstrated=count(rows,success);
  const unknown=count(rows,p=>p.outcome==='UNKNOWN'),unmet=n-demonstrated-unknown;
  const paired=rows.filter(p=>finite(p.change)),coded=rows.filter(p=>p.coding);
  const episodes=coded.flatMap(p=>p.coding.episodes);
  const complete=rows.filter(p=>common.every(id=>p.checks[id]!=='UNKNOWN'));
  const indicator=condition=>count(rows,condition);
  const needs=requirements(level);
  const confidence=p=>p.outcome;
  const ratings=selection=>selection.map(p=>p.outcome);
  const comparable=[...common,...needs.slice(1)];
  const repairPeople=coded.filter(p=>p.coding.opportunity==='OBSERVED');
  return {flow:{invited:families.length,consented:count(families,p=>p.consented),
      exclusions:tally(families.filter(f=>f.excluded).map(f=>f.excluded)),eligible:n,briefed:indicator(p=>p.briefed),
      starters:indicator(p=>p.started),proposed:indicator(p=>p.proposals.length),accepted:indicator(p=>p.commitments.length),
      rehearsed:indicator(p=>p.effort.usedRevisions>0),finished:indicator(p=>p.finish),postLocked:indicator(p=>p.locked),
      queued:indicator(p=>p.simulation!=='NO_ENTRY'),simulationStatus:tally(rows.map(p=>p.simulation)),
      viewed:indicator(p=>p.viewed),assisted:indicator(p=>p.assisted),unsubmitted:indicator(p=>!p.locked),
      noAgreement:indicator(p=>p.noAgreement),endings:tally(rows.map(p=>p.finish??'NOT_FINISHED'))},
    primary:{eligible:n,DEMONSTRATED:demonstrated,UNMET:unmet,UNKNOWN:unknown,confirmedRate:divide(demonstrated,n),
      knownRate:divide(demonstrated,n-unknown),bounds:[divide(demonstrated,n),divide(demonstrated+unknown,n)],
      unaidedRate:divide(indicator(p=>success(p)&&!p.assisted),n),
      reasons:tally(rows.flatMap(p=>[...p.unknown,...p.unmet]))},
    sensitivity:lookup(['assisted','unassisted','technical','nontechnical','timeout','recordingGap','interrupted','replaced'],name=>{
      const subgroup=rows.filter(p=>({assisted:p.assisted,unassisted:!p.assisted,technical:p.finish==='TECHNICAL',
        nontechnical:p.finish!=='TECHNICAL',timeout:p.finish==='TIMEOUT',recordingGap:!p.recording,
        interrupted:p.errors>0||p.retries>0,replaced:p.replacements>0})[name]);
      return {n:subgroup.length,outcomes:tally(ratings(subgroup))};
    }),
    requirements:lookup(needs,term=>({firstProposal:indicator(p=>p.first?.includes(term)),
      firstAcceptance:indicator(p=>p.commitments[0]?.coverage.includes(term)),lastAcceptance:indicator(p=>p.final?.includes(term)),
      tested:tally(rows.map(p=>p.checks[checks[term]])),instructionTransitions:tally(coded.map(p=>{
        const code=p.coding.requirements[term];
        return [code.initial,code.introducedBy,code.explicitId?'EXPLICIT':'NOT_EXPLICIT',
          p.final?.includes(term)?'AGREED':'OMITTED',p.checks[checks[term]]].join('|');
      }))})),
    execution:{byCheck:lookup(comparable,id=>tally(rows.map(p=>p.checks[id]))),
      opportunities:lookup(comparable,id=>tally(rows.map(p=>p.evidence.find(c=>c.id===id).opportunity))),
      commonComplete:describe(complete.map(p=>p.commonPassed)),allEligiblePassCounts:tally(rows.map(p=>p.commonPassed)),
      fidelity:lookup(['limit','clues','clueCost','clueSign','acknowledgement','revealAtEnd'],
        id=>tally(rows.map(p=>p.fidelity[id]?.status??'UNTESTED'))),
      anyViolation:indicator(p=>Object.values(p.fidelity).some(c=>c.status==='VIOLATED'))},
    coordination:{participants:n,pairs:paired.length,change:describe(paired.map(p=>p.change)),pendingAtFinish:indicator(p=>p.pending),
      missingProposal:indicator(p=>p.first===null),missingAcceptance:indicator(p=>p.final===null),
      transitions:cross(paired,p=>p.first||'NONE',p=>p.final||'NONE'),
      firstComplete:indicator(p=>p.commitments[0]?.coverage===required[level]),finalComplete:indicator(p=>p.final===required[level]),
      coded:coded.length,opportunities:tally(coded.map(p=>p.coding.opportunity)),peopleWithDiscrepancy:repairPeople.length,
      peopleWithResolution:count(repairPeople,p=>p.coding.episodes.some(e=>e.outcome==='RESOLVED')),
      episodes:episodes.length,phaseOutcome:cross(episodes,e=>e.phase,e=>e.outcome),kind:tally(episodes.map(e=>e.kind)),
      reopened:count(episodes,e=>e.reopened),verifiedAtFinal:count(episodes,e=>e.finalVerified),
      comparison:tally(rows.map(p=>p.matched.status)),pairedChecks:lookup(comparable,id=>tally(rows.map(p=>p.matched.checks[id]??'NO_PAIR')))},
    burden:{messages:describe(rows.map(p=>p.messages)),elapsed:describe(rows.map(p=>p.elapsed)),
      firstAcceptanceSeconds:describe(rows.map(p=>p.effort.firstAgreement.secondsFromCoordination)),
      firstTrialSeconds:describe(rows.map(p=>p.effort.firstRehearsal.secondsFromCoordination)),
      turnLatencySeconds:describe(rows.flatMap(p=>p.turnSeconds)),proposals:describe(rows.map(p=>p.proposals.length)),
      errors:describe(rows.map(p=>p.errors)),retries:describe(rows.map(p=>p.retries)),
      counts:lookup(['studyHelp','guideCues','demonstrations','acceptedConfigurations','usedRevisions'],id=>describe(rows.map(p=>p.effort[id])))},
    questionnaire:{scales:rated(rows),byOutcome:lookup(['DEMONSTRATED','UNMET','UNKNOWN'],status=>rated(rows.filter(p=>p.outcome===status))),
      itemsByOutcome:lookup(['DEMONSTRATED','UNMET','UNKNOWN'],status=>lookup(survey,id=>
        tally(rows.filter(p=>p.outcome===status).map(p=>p.responses[id]??'NOT_SUBMITTED')))),
      items:lookup([...background,...survey],id=>tally(rows.map(p=>p.responses[id]??'NOT_SUBMITTED'))),
      comments:lookup(['O1','O2'],id=>tally(rows.map(p=>p.comments[id]))),
      confidence:cross(rows,p=>p.confidence,confidence),ratings:lookup(['A3','A4'],id=>cross(rows,p=>p.responses[id]??'NOT_SUBMITTED',confidence)),
      experience:lookup(background,id=>cross(rows,p=>p.responses[id]??'NOT_SUBMITTED',confidence)),
      reliability:lookup(['P','I','U'],prefix=>reliability(rows.map(p=>items(prefix,prefix==='P'?4:2).map(id=>rating(p,id)))))}
  };
}
