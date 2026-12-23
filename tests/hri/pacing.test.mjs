import test from 'node:test';
import assert from 'node:assert/strict';
import {schedule} from './pacing.mjs';

test('diagnostic, full and extended waves leave time for finish within 60 turns and 30 minutes',()=>{
  for(const seconds of [60,1800,3600]){
    const {prompts,end,stop}=schedule(seconds,45000,0);
    assert.equal(end,45000+seconds*1000);
    assert.ok(prompts.length+4<=60);
    assert.ok(prompts.at(-1)<stop&&stop<=28*60000);
    if(seconds===60)assert.deepEqual(prompts,[45000,81000]);
  }
  assert.throws(()=>schedule(1800,29*60000,0));
});
