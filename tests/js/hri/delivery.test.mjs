import {test} from 'node:test';
import assert from 'node:assert/strict';
import {EvidenceOutbox} from '../../../src/main/resources/public/hri-study/delivery.js';

test('lost receipt retries exact evidence after reload without replaying a turn',async()=>{
  let saved=[],calls=[];
  const report={eventId:'event',disposition:'RENDERED',startedAt:'original-time'};
  const first=new EvidenceOutbox({save:value=>saved=structuredClone(value),send:async(route,body)=>{calls.push({route,body});throw Error('lost response');}});
  first.enqueue('movement',report);await first.flush();first.close();assert.equal(saved.length,1);
  const restored=new EvidenceOutbox({saved,save:value=>saved=value,send:async(route,body)=>calls.push({route,body})});
  await restored.flush();assert.deepEqual(calls,[{route:'movement',body:report},{route:'movement',body:report}]);assert.deepEqual(saved,[]);
});
test('closed invitation cannot send queued evidence and a permanent rejection is not rewritten',async()=>{
  let saved=[],calls=0;
  const outbox=new EvidenceOutbox({save:value=>saved=value,send:async()=>{calls++;throw Object.assign(Error('withdrawn'),{status:409});}});
  outbox.enqueue('display',{eventId:'event',clientTime:'original-time'});await outbox.flush();assert.deepEqual(saved,[]);
  outbox.close();outbox.enqueue('movement',{eventId:'other'});await outbox.flush();assert.equal(calls,1);
});
