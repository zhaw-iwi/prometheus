import test from 'node:test';
import assert from 'node:assert/strict';
import {codingSet,codeFamilies} from './coding.mjs';
import {fingerprint} from './research.mjs';

function family(id,level='L2',complete=true){
  const turn=(id,sequence,operation)=>({id,sequence,kind:'TURN',data:{requestId:id,inputType:'obs.user_utterance',
    entryRoute:'TYPED',events:[],journal:[{operation}]}});
  const selected={session:{id,scenario:level,postLockId:complete?'locked':null},
    requests:[{input:'Give written clues. Typing is inconvenient.',receipt:{requestId:'first'}}],
    records:[turn('first',1,'PROPOSE'),turn('repair',2,'PROPOSE'),
      {kind:'ACCEPTANCE',id:'agreed',sequence:3,data:{agreement:{activity:{clues:true,clueSign:'OPEN_PALM'}}}},
      turn('now',4,'SIGN_CLUE'),{kind:'ASSESSMENT_REFERENCE',id:'finish',sequence:5},
      turn('later',6,'SECRET_RESULT')],answers:[{value:'SECRET_ANSWER'}],assessment:{outcome:'SECRET_SCORE'}};
  return {level,selected};
}
const flow=[family('one'),{excluded:'WITHDRAWN'}],sha=fingerprint(flow);
function labels(initial='IMPLICIT'){
  return {rationale:'Convenience was raised before a sign was chosen.',instructionId:'first',capabilityId:'repair',
    requirements:{W:{initial:'EXPLICIT',introducedBy:'PARTICIPANT',explicitId:'first'},
      S:{initial,introducedBy:'VALERIAN',explicitId:'repair'}},
    opportunity:'OBSERVED',episodes:[{term:'S',kind:'OMISSION',initiator:'VALERIAN',startId:'first',repairId:'repair',
      acceptanceId:'agreed',useId:'now',outcome:'RESOLVED',rationale:'A palm was proposed and accepted.'}]};
}
function bundle(){
  const {first,second,adjudication}=codingSet(flow,'PILOT',sha);
  for(const sheet of [first,second,adjudication]){
    sheet.coder=sheet.role;
    sheet.assignments[0].labels=labels(sheet===second?'UNCLEAR':'IMPLICIT');
  }
  return {first,second,adjudication};
}
const code=data=>codeFamilies(flow,'PILOT',sha,data);
test('blind sheets omit private forms, simulation, outcome, withdrawn and post-finish data',()=>{
  const sheets=codingSet(flow,'PILOT',sha);
  assert.equal(sheets.masked.cases.length,1);
  assert.doesNotMatch(JSON.stringify(sheets),/SECRET|locked|WITHDRAWN/);
  assert.match(JSON.stringify(sheets.masked),/Typing is inconvenient/);
  assert.equal(code(null).reliability.coded,0);
  assert.equal(code(sheetsWithNoLabels()).get('one'),undefined);
  function sheetsWithNoLabels(){
    const sheets=bundle();for(const sheet of Object.values(sheets))sheet.assignments[0].labels=null;return sheets;
  }
});
test('keep disagreement and require independent full evidence before adjudication',()=>{
  const result=code(bundle());
  assert.equal(result.get('one').requirements.S.initial,'IMPLICIT');
  assert.equal(result.reliability.instruction.raw,.5);
  assert.equal(result.reliability.matchedOutcome.raw,1);
  assert.equal(result.reliability.matchedOutcome.kappa,null);
  const data=bundle();data.adjudication.assignments[0].labels=null;
  assert.equal(code(data).reliability.coded,0);
  data.first.assignments[0].labels=labels('ABSENT');
  assert.equal(code(data).reliability.instruction.n,2);
});
test('reject stale, duplicate, ungrounded, reversed, post-lock and proposal-only resolution claims',()=>{
  for(const change of [
    b=>b.first.datasetSha256='different',b=>b.second.coder=b.first.coder,b=>b.second.assignments.pop(),
    b=>b.second.assignments.push(b.second.assignments[0]),b=>b.adjudication.assignments[0].transcriptSha256='stale',
    b=>b.second.assignments[0].labels=null,(_,l)=>l.instructionId='agreed',(_,l)=>l.requirements.S.initial='EXPLICIT',
    (_,l,e)=>e.acceptanceId=null,(_,l,e)=>e.repairId='now',(_,l,e)=>e.useId='later',(_,l,e)=>e.kind='CONTRADICTION',
    (_,l,e)=>l.episodes.push(e),(_,l,e)=>e.reopens='S:first'
  ]){
    const b=bundle(),l=b.first.assignments[0].labels;
    change(b,l,l.episodes[0]);assert.throws(()=>code(b));
  }
});
test('sample a quarter per level rounded up with completion strata and a fixed draw',()=>{
  const rows=['L1','L2','L3'].flatMap(l=>Array.from({length:9},(_,i)=>family(l+i,l,i>=2)));
  const a=codingSet(rows,'MAIN',sha);
  assert.deepEqual(a,codingSet(rows,'MAIN',sha));
  assert.equal(a.second.assignments.length,9);
  const double=new Set(a.second.assignments.map(x=>x.id));
  for(let i=0;i<27;i+=9){
    assert.equal(a.masked.cases.slice(i,i+9).filter(c=>double.has(c.id)).length,3);
    assert.ok(a.masked.cases.slice(i,i+2).some(c=>double.has(c.id)));
  }
});
