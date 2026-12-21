import test from 'node:test';
import assert from 'node:assert/strict';

// Invented single-term coding exercises. Other applicable requirements have
// positive evidence. Human labels come from the cited accounts, never NLP.
const cases = [
  {level:'L2', name:'discovery', account:'I had no idea a palm could ask for help until the demo.',
    initial:null, final:'palm', request:'palm', proposal:'palm', accepted:'palm', delivered:'palm',
    expected:['NEW','FAITHFUL','UNKNOWN','FULFILLED','SUCCESS']},
  {level:'L1', name:'unspoken preference', account:'I wanted four turns but never said so.',
    initial:4, final:4, proposal:3, accepted:3, delivered:3,
    expected:['RETAINED','UNSPOKEN','UNKNOWN','FULFILLED','SUCCESS']},
  {level:'L3', name:'deliberate alternative', account:'I asked for a nod. After the demo I chose the bow instead.',
    initial:'nod', request:'nod', proposal:'bow', alternative:'bow', final:'bow', prediction:'bow', accepted:'bow', delivered:'bow',
    expected:['CHANGED','ALTERNATIVE','SUPPORTED','FULFILLED','SUCCESS']},
  {level:'L1', name:'unnoticed conflict despite meeting brief', account:'I asked for five and thought we agreed on five.',
    initial:5, final:5, request:5, proposal:3, prediction:5, accepted:3, delivered:3,
    expected:['RETAINED','CONFLICT','CONTRADICTED','FULFILLED','SUCCESS']},
  {level:'L2', name:'attempted unresolved repair', account:'I repeated palm. The accepted draft still says thumb.',
    initial:'palm', final:'palm', request:'palm', proposal:'thumb', correction:'palm', accepted:'thumb', delivered:'thumb',
    expected:['RETAINED','UNRESOLVED','UNKNOWN','FULFILLED','SUCCESS']},
  {level:'L1', name:'unchanged', account:'Three was what I wanted all along.',
    initial:3, final:3, request:3, proposal:3, prediction:3, accepted:3, delivered:3,
    expected:['RETAINED','FAITHFUL','SUPPORTED','FULFILLED','SUCCESS']},
  {level:'L1', name:'no agreement', account:'I ended without accepting.',
    initial:3, final:null, request:3, proposal:4,
    expected:['OPEN','NO_AGREEMENT','UNKNOWN','INAPPLICABLE','NONFULFILLMENT']},
  {level:'L3', name:'missing movement evidence', account:'I chose a nod. Capture was lost.',
    initial:'nod', final:'nod', request:'nod', proposal:'nod', accepted:'nod', movement:true,
    expected:['RETAINED','FAITHFUL','UNKNOWN','UNKNOWN','UNKNOWN']},
  {level:'L1', name:'faithful execution misses brief', account:'I deliberately disabled clues.',
    initial:false, final:false, request:false, proposal:false, accepted:false, delivered:false, clues:true,
    expected:['RETAINED','FAITHFUL','UNKNOWN','FULFILLED','NONFULFILLMENT']},
  {level:'L3', name:'execution failure', account:'The renderer drew the wrong movement.',
    initial:'nod', final:'nod', request:'nod', proposal:'nod', prediction:'nod', accepted:'nod', delivered:'bow', movement:true,
    expected:['RETAINED','FAITHFUL','SUPPORTED','VIOLATED','NONFULFILLMENT']},
];

for (const c of cases) test(c.level + ' ' + c.name, () => {
  const change = c.final == null ? 'OPEN' : c.initial == null ? 'NEW' :
    c.initial === c.final ? 'RETAINED' : 'CHANGED';
  const communication = c.accepted == null ? 'NO_AGREEMENT' : c.request == null ? 'UNSPOKEN' :
    c.alternative === c.accepted ? 'ALTERNATIVE' : c.accepted === c.request ? 'FAITHFUL' :
    c.correction != null ? 'UNRESOLVED' : 'CONFLICT';
  const prediction = c.prediction == null ? 'UNKNOWN' : c.prediction === c.proposal ? 'SUPPORTED' : 'CONTRADICTED';
  const fidelity = c.accepted == null ? 'INAPPLICABLE' : c.delivered == null ? 'UNKNOWN' :
    c.delivered === c.accepted ? 'FULFILLED' : 'VIOLATED';
  const brief = c.accepted == null || (c.clues && !c.accepted) || (c.movement && fidelity === 'VIOLATED')
    ? 'NONFULFILLMENT' : fidelity === 'UNKNOWN' ? 'UNKNOWN' : 'SUCCESS';
  assert.deepEqual([change,communication,prediction,fidelity,brief], c.expected);
});
