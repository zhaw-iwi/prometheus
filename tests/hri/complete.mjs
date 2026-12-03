import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
/** Full procedure using private fixture answers, never sent through the model route. */
export async function completeAssessment(api,{missing=false}={}) {
  let page=await api('/api/study/page');assert.equal(page.session.stage,'ASSESSMENT');assert.equal(page.debrief,null);
  const answers=Object.fromEntries(page.fields.map(i=>[i.id,missing?'Not applicable.':'PRIVATE_ASSESSMENT_FIXTURE: compare the saved roles, conditions and requested revision.']));
  await api('/api/study/forms/understanding',answers);await api('/api/study/forms/understanding',answers);
  page=await api('/api/study/page');assert.equal(page.session.stage,'POST');assert.equal(page.debrief,null);
  await api('/api/study/forms/post',Object.fromEntries(page.fields.map(i=>[i.id,i.kind==='rating7'?(missing?'SKIP':'4'):''])));
  page=await api('/api/study/page');assert.equal(page.session.stage,'COMPLETE');
}

export const workflowMaterials='hri-text-v9';

// Exercise the production randomizer. A single-task block contains exactly one invitation per arm.
export async function workflowInvitations(api,scenario){
  const id=crypto.randomUUID();
  const cohort=await api('/admin/study/cohorts/'+id,{mode:'SYNTHETIC',name:'Workflow rehearsal',tasks:[scenario],materialsVersion:workflowMaterials},'PUT');
  assert.equal(cohort.materialsVersion,workflowMaterials);
  const batch=await api('/admin/study/batches',{requestId:crypto.randomUUID(),cohortId:id,mode:'SYNTHETIC',count:2});
  const arms={};
  for(const invitation of batch.invitations){
    assert.equal(invitation.session.cohortId,id);assert.equal(invitation.session.scenario,scenario);
    assert.equal(invitation.session.materialsVersion,workflowMaterials);
    arms[invitation.session.workflowCondition]=invitation;
  }
  assert.deepEqual(Object.keys(arms).sort(),['CONTROL','MAP']);return arms;
}

export async function scenarioInvitation(api,scenario,camera){
  if(!camera) return api('/admin/study/attempts',{mode:'SYNTHETIC',scenario});
  const id=crypto.randomUUID();
  const cohort=await api('/admin/study/cohorts/'+id,{mode:'SYNTHETIC',name:'Rehearsal '+scenario,tasks:[scenario],materialsVersion:'hri-text-v8'},'PUT');
  assert.equal(cohort.materialsVersion,'hri-text-v8');
  const batch=await api('/admin/study/batches',{requestId:crypto.randomUUID(),cohortId:id,mode:'SYNTHETIC',count:1});
  const invitation=batch.invitations[0];
  assert.equal(invitation.session.cohortId,id);assert.equal(invitation.session.materialsVersion,cohort.materialsVersion);
  assert.equal(invitation.session.scenario,scenario);return invitation;
}

export async function paidInvitation(api,scenario,camera){
  if(!camera)return scenarioInvitation(api,scenario,false);
  const {MAP}=await workflowInvitations(api,scenario);
  assert.equal(MAP.session.workflowCondition,'MAP');
  return MAP;
}

function verifyWorkflowProjection(report){
  const stages={CONVERSATION:'Explore',COORDINATION:'Develop',PREPARATION:'Agree',READY:'Agree',EXECUTION:'Try',PAUSED:'Try',REFLECTION:'Reflect'};
  let paused=false,privateSeen=false;
  for(const {state,activity} of report.turns){
    const map=activity.workflow;assert.ok(map);
    const scene=JSON.parse(activity.scene??'null');
    if(report.export.session.scenario==='context'&&(!activity.sceneApplied||scene?.humanCount!==1)){
      assert.equal(map.status,'PRIVATE');assert.equal(map.stage,null);assert.equal(map.discussChange,false);
      assert.doesNotMatch(map.fact,/medication|reminder/i);privateSeen=true;continue;
    }
    assert.equal(map.stage,stages[state.phase]);assert.equal(map.status,state.phase);
    if(state.phase==='PAUSED'){assert.equal(map.discussChange,true);paused=true;}
  }
  assert.equal(paused,true);
  if(report.export.session.scenario==='context')assert.equal(privateSeen,true);
}

export async function verifyAssessmentCsv(base,headers,report,output){
  const session=report.export.session;
  assert.equal(session.materialsVersion,workflowMaterials);assert.equal(session.workflowCondition,'MAP');
  verifyWorkflowProjection(report);
  const flow=report.export.assessment.workflow;
  assert.equal(flow.display,'NO_REPORT');assert.equal(flow.mapMessages,0);assert.equal(flow.typedMessages,0);
  assert.ok(flow.unreportedRouteMessages>0);assert.equal(flow.inspections,0);
  for(const id of ['post.satisfaction','post.compliance']){
    assert.equal(report.export.assessment.exploratoryRatings[id],4);
    assert.equal(report.export.answers.find(a=>a.item===id).value,'4');
  }
  const query=new URLSearchParams({mode:'SYNTHETIC',cohortId:session.cohortId,workflowCondition:session.workflowCondition});
  const response=await fetch(base+'/admin/study/assessments.csv?'+query,{headers});
  assert.equal(response.status,200);const csv=await response.text();
  assert.match(csv,/assigned_change_accepted,revised_terms_used,task_outcome/);
  assert.ok(csv.includes('"'+session.id+'"'));assert.ok(csv.includes('"'+workflowMaterials+'"'));
  assert.ok(csv.includes('"true","true","'+report.export.assessment.revision.taskOutcome+'","true"'));
  await fs.writeFile(path.join(path.dirname(output),'assessment.csv'),csv);
}
