import test from 'node:test';
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';

const {history, variantsOutsideTotals, totals} = JSON.parse(readFileSync(
  new URL('./fixtures/2027-reference.json',import.meta.url),'utf8'));

// Check the manual examples independently of the production scorer.
function checkTrace(row) {
  if (row.excluded) return 'excluded';
  const required = {L1:'W',L2:'WS',L3:'WSM'}[row.level];
  assert.match(row.K,/^[+?.-]{7}$/);
  const observed = row.K + (required.includes('S') ? row.S : '') +
    (required.includes('M') ? row.M : '');
  if (row.accepted.at(-1) !== required || observed.includes('-')) return 'unmet';
  return /^[+]+$/.test(observed) ? 'demonstrated' : 'unknown';
}

test('2027 reference outcomes count a technical replacement once and exclude withdrawn families',()=>{
  const counted = Object.fromEntries(['L1','L2','L3'].map(level =>
    [level,{eligible:0,demonstrated:0,unmet:0,unknown:0}]));
  assert.equal(new Set(history.map(r=>r.id)).size,12);
  for(const row of history) {
    assert.equal(checkTrace(row),row.expected,row.id);
    if(row.excluded) continue;
    counted[row.level].eligible++;
    counted[row.level][row.expected]++;
  }
  assert.deepEqual(counted,totals);
  assert.deepEqual(Object.values(counted).map(x=>x.demonstrated),[2,3,1]);
});

test('capture loss, confirmed non-rendering and absent opportunities stay distinct',()=>{
  for(const variant of variantsOutsideTotals) {
    const row = history.find(r=>r.id===variant.from);
    assert.ok(row);
    assert.equal(checkTrace({...row,...variant}),variant.expected,variant.trace);
  }
});
