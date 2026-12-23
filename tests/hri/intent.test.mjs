import test from 'node:test';
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {classify,enabled,common} from './research.mjs';
import {levels,binomial,h1,sensitivity,bootstrap,reliability} from './statistics.mjs';

const manual=JSON.parse(readFileSync(new URL('./fixtures/2027-reference.json',import.meta.url),'utf8'));
function observe(row){
  const results=[...row.K,row.S,row.M].map(c=>({'+':'PASS','-':'FAIL'})[c]??'UNKNOWN');
  const checks=Object.fromEntries([...common,'S','M'].map((id,i)=>[id,results[i]]));
  return classify(row.level,{accepted:!!row.accepted.length,coverage:row.accepted.at(-1),checks,finished:true,complete:true});
}
test('independent replay of invented histories and failure variants reproduces every denominator',()=>{
  const totals=Object.fromEntries(levels.map(level=>[level,{eligible:0,demonstrated:0,unmet:0,unknown:0}]));
  for(const row of manual.history.filter(r=>!r.excluded)){
    const result=observe(row).toLowerCase();
    assert.equal(result,row.expected,row.id);
    totals[row.level].eligible++;totals[row.level][result]++;
  }
  for(const variant of manual.variantsOutsideTotals)
    assert.equal(observe({...manual.history.find(r=>r.id===variant.from),...variant}),variant.expected.toUpperCase());
  assert.deepEqual(totals,manual.totals);
});
test('coverage is independent of execution and unmet takes priority over lost evidence',()=>{
  const terms={clues:true,clueSign:'OPEN_PALM',acknowledgement:'NOD'};
  assert.deepEqual(levels.map(l=>enabled(l,terms)),['W','WS','WSM']);
  assert.equal(enabled('L3',{...terms,clueSign:null}),'W');
  assert.equal(classify('L3',{accepted:true,coverage:'WS',checks:{},complete:false}),'UNMET');
  assert.equal(classify('L1',{accepted:false,finished:false,checks:{}}),'UNKNOWN');
});
test('the proposed benchmark is conjunctive with exact limits, including ceiling and empty levels',()=>{
  const ok={eligible:50,DEMONSTRATED:45},low={...ok,DEMONSTRATED:44};
  assert.equal(binomial(50,45).oneSided.toFixed(4),'0.0480');
  assert.equal(h1({L1:ok,L2:ok,L3:ok}).reject,true);
  assert.equal(h1({L1:ok,L2:low,L3:ok}).reject,false);
  assert.equal(h1({L1:ok,L2:ok,L3:{eligible:0,DEMONSTRATED:0}}).globalP,null);
  assert.ok(Math.abs(binomial(50,50).exact95[0]-.025**(1/50))<1e-10);
  assert.equal(binomial(10,0).exact95[0],0);
  assert.equal(sensitivity(30,.95).threshold,28);
  assert.equal(sensitivity(50,.95).threshold,45);
  assert.equal(sensitivity(50,.95).jointPower.toFixed(3),'0.891');
  assert.equal(sensitivity(50,.90).jointPower.toFixed(3),'0.234');
});
test('paired within-level resampling retains zero-message exits and excludes missing scales',()=>{
  const people=[{level:'L1',messages:0,change:0,usefulness:6},{level:'L1',messages:null,change:null},
    {level:'L3',messages:4,change:1,usefulness:4,reuse:7}];
  const a=bootstrap(people,17,500);
  assert.deepEqual(a,bootstrap(people,17,500));
  assert.equal(a.contrasts.H2_L3_L1.estimate,4);
  assert.equal(a.contrasts.H3_overall.estimate,.5);
  assert.equal(a.contrasts.H4_P_overall.estimate,1);
  assert.equal(a.contrasts.H4_I_L3.estimate,3);
  assert.ok(a.contrasts.H2_L3_L1.sparse&&a.contrasts.H2_L3_L1.degenerate);
  assert.equal(a.contrasts.H4_I_L1.percentile95,null);
  assert.equal(reliability([[1,1,1,1],[2,2,2,2],[null,3,3,3]]).alpha,1);
});
