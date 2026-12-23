import assert from 'node:assert/strict';
import {fingerprint,requirements} from './research.mjs';
import {agreement,levels,random} from './statistics.mjs';

const schema='care-coding-v3';
const statuses=['RESOLVED','PERSISTENT','INTRODUCED','INDETERMINATE'];
const terms=['W','S','M','LIMIT','COST','REVEAL','UNSUPPORTED'];
const first=['EXPLICIT','IMPLICIT','ABSENT','UNCLEAR'];
const actors=['PARTICIPANT','VALERIAN','INTERFACE','UNKNOWN'];
const bySequence=(a,b)=>a.sequence-b.sequence;
const key=(sha,id)=>fingerprint([sha,id]).slice(0,20);
function doubleSample(rows,mode,seed){
  if(mode!=='MAIN')return new Set(rows.map(row=>row.id));
  const rand=random(seed),selected=new Set();
  for(const level of levels){
    const population=rows.filter(r=>r.level===level),n=Math.ceil(population.length/4);
    const complete=population.filter(p=>p.complete),partial=population.filter(p=>!p.complete);
    const takePartial=partial.length&&n>1?Math.min(partial.length,Math.max(1,Math.round(n*partial.length/population.length))):Math.min(n,Math.ceil(partial.length/4));
    for(const [stratum,count] of [[partial,takePartial],[complete,n-takePartial]]){
      const ranked=stratum.map(p=>[rand(),p.id]).sort((a,b)=>a[0]-b[0]);
      for(const [,id] of ranked.slice(0,count))selected.add(id);
    }
  }
  return selected;
}
function dialogue(a){
  const receipt=new Map(a.requests.map(r=>[r.receipt.requestId,r]));
  const events=[];
  for(const {id,sequence,kind,data} of a.records){
    if(kind==='ASSESSMENT_REFERENCE'||kind==='PRIMARY_FREEZE')break;
    const row={id,sequence,kind};
    if(kind==='METADATA')events.push({...row,request:data.assignedScenario.task});
    if(kind==='CLIENT'&&['GUIDE_CUE','PROMPT_EXPOSURE','HELP'].includes(data.type))
      events.push({...row,cue:data.code});
    if(kind==='ACCEPTANCE')events.push({...row,terms:data.agreement.activity});
    if(kind==='TURN'){
      const r=receipt.get(data.requestId),utterance=data.inputType==='obs.user_utterance'&&data.entryRoute!=='STOP_BUTTON';
      const replies=data.events.filter(e=>e.type==='resp.behaviour_plan').map(e=>JSON.parse(e.payload).speech);
      events.push({...row,utterance,input:utterance?r?.input:null,operations:data.journal.map(j=>j.operation),
        replies,proposed:data['coordination.draft']?.activity??null});
    }
  }
  return events.sort(bySequence);
}
export function codingSet(families,mode,datasetSha256,seed=20271223){
  const selected=families.filter(f=>!f.excluded).map(f=>f.selected);
  const rows=selected.map(a=>({id:key(datasetSha256,a.session.id),level:a.session.scenario,complete:!!a.session.postLockId,events:dialogue(a)}));
  const double=doubleSample(rows,mode,seed);
  const masked=rows.map(({id,level,events})=>({id,level,events}));
  const sheet=(role,rows)=>({schema,role,datasetSha256,seed,coder:null,
    assignments:rows.map(row=>({id:row.id,transcriptSha256:fingerprint(row),labels:null}))});
  return {masked:{schema,datasetSha256,cases:masked},first:sheet('first',masked),
    second:sheet('second',masked.filter(r=>double.has(r.id))),adjudication:sheet('adjudication',masked.filter(r=>double.has(r.id)))};
}
const allowed=(values,v)=>assert.ok(values.includes(v),'Unknown coding label');
function validate(row,labels){
  const index=new Map(row.events.map(r=>[r.id,r]));
  function evidence(id){assert.ok(index.has(id),'Coding must cite this dialogue');return index.get(id);}
  assert.ok(labels.rationale?.trim(),'Explain the judgment');
  assert.ok(Array.isArray(labels.episodes));
  if(labels.instructionId!==null)assert.ok(evidence(labels.instructionId).utterance,'Select a participant instruction');
  if(labels.capabilityId!==null)evidence(labels.capabilityId);
  assert.deepEqual(Object.keys(labels.requirements).sort(),requirements(row.level).sort());
  for(const need of Object.values(labels.requirements)){
    allowed(first,need.initial);allowed(actors,need.introducedBy);
    if(need.initial!=='ABSENT'&&need.initial!=='UNCLEAR')assert.ok(labels.instructionId);
    if(need.explicitId!==null){
      const event=evidence(need.explicitId);
      assert.ok(['TURN','CLIENT'].includes(event.kind),'Cite dialogue or an exposed cue');
      if(need.initial!=='EXPLICIT'&&labels.instructionId)assert.ok(event.sequence>=evidence(labels.instructionId).sequence);
    }
    if(need.initial==='EXPLICIT')assert.equal(need.explicitId,labels.instructionId);
  }
  allowed(['NONE','OBSERVED','UNCLEAR'],labels.opportunity);
  assert.equal(labels.opportunity==='OBSERVED',labels.episodes.length>0);
  const ids=new Set();
  for(const episode of labels.episodes){
    allowed(terms,episode.term);allowed(statuses,episode.outcome);allowed(actors,episode.initiator);
    allowed(['OMISSION','CONTRADICTION','UNSUPPORTED','CHANGED_MIND','EXECUTION'],episode.kind);
    const anchor=evidence(episode.startId);
    const id=episode.term+':'+episode.startId;
    assert.ok(!ids.has(id),'Repeated correction episode');ids.add(id);
    if(episode.reopens)assert.ok(episode.reopens!==id&&ids.has(episode.reopens),'Invalid reopened episode');
    if(episode.kind==='CONTRADICTION'){
      const request=evidence(episode.requestId);
      assert.ok(request.utterance&&request.sequence<=anchor.sequence,'Conflict requires a participant request');
    }
    let previous=anchor.sequence;
    for(const link of ['repairId','acceptanceId','useId']){
      if(episode[link]==null)continue;
      const item=evidence(episode[link]);assert.ok(item.sequence>=previous,'Repair references out of order');previous=item.sequence;
      if(link==='acceptanceId')assert.equal(item.kind,'ACCEPTANCE');
      if(link==='useId')assert.ok(item.operations?.some(op=>op.startsWith('GAME_')||op==='SIGN_CLUE'||op==='STOP'));
    }
    if(episode.outcome==='RESOLVED')assert.ok(episode.repairId&&episode.acceptanceId,'A changed draft cannot demonstrate repair');
    assert.ok(episode.rationale?.trim());
  }
}
export function codeFamilies(families,mode,datasetSha256,bundle){
  const sheets=codingSet(families,mode,datasetSha256);
  const results=new Map(),detected=[],initial=[],matched=[];
  if(bundle){
    const coders=new Set(),mapped={};
    for(const role of ['first','second','adjudication']){
      const sheet=bundle[role],expected=sheets[role];
      for(const k of ['schema','role','datasetSha256','seed'])assert.equal(sheet[k],expected[k],'Wrong coding sheet version or dataset');
      assert.ok(sheet.coder?.trim()&&!coders.has(sheet.coder.trim()),'Independent coder codes are required');coders.add(sheet.coder.trim());
      assert.deepEqual(sheet.assignments.map(({id,transcriptSha256})=>[id,transcriptSha256]),
        expected.assignments.map(({id,transcriptSha256})=>[id,transcriptSha256]),'Stale or duplicate coding rows');
      mapped[role]=new Map(sheet.assignments.map(v=>[v.id,v.labels]));
    }
    for(const row of sheets.masked.cases){
      const a=mapped.first.get(row.id),b=mapped.second.get(row.id),resolved=mapped.adjudication.get(row.id);
      for(const label of [a,b,resolved].filter(Boolean))validate(row,label);
      if(a&&b){
        for(const term of terms){
          if(['W','S','M'].includes(term)&&!requirements(row.level).includes(term))continue;
          detected.push([a,b].map(x=>x.episodes.some(e=>e.term===term)));
        }
        for(const term of requirements(row.level))initial.push([a.requirements[term].initial,b.requirements[term].initial]);
        for(const one of a.episodes){
          const two=b.episodes.find(e=>e.term===one.term&&e.startId===one.startId);
          if(two)matched.push([one.outcome,two.outcome]);
        }
      }
      if(resolved)assert.ok(a&&b,'Adjudication requires two independent labels');
      const labels=mapped.second.has(row.id)?resolved:a;
      if(labels)results.set(row.id,labels);
    }
  }
  return {get:id=>results.get(key(datasetSha256,id)),reliability:{coded:results.size,eligible:sheets.first.assignments.length,
    selectedForDoubleCoding:sheets.second.assignments.length,detection:agreement(detected),instruction:agreement(initial),matchedOutcome:agreement(matched)}};
}
