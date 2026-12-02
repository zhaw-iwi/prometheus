import test from 'node:test';
import assert from 'node:assert/strict';
import {summarize} from './analyze.mjs';
// Independently authored analyst labels; production free text still requires human coding.
const cases=[
  {name:'accepted but wrong',communicatedLimit:5,acceptedLimit:3,predictedLimit:3,observedLimit:3,expected:[0,1,1]},
  {name:'faithful but misunderstood',communicatedLimit:5,acceptedLimit:5,predictedLimit:3,observedLimit:5,expected:[1,0,1]},
  {name:'faithful but poorly executed',communicatedLimit:5,acceptedLimit:5,predictedLimit:5,observedLimit:6,expected:[1,1,0]},
  {name:'unspoken preference is not a communicated requirement',communicatedLimit:null,privateLimit:3,acceptedLimit:5,predictedLimit:5,observedLimit:5,expected:[null,1,1]},
  {name:'no agreement stays in denominator',communicatedLimit:5,acceptedLimit:null,predictedLimit:null,observedLimit:null,expected:[null,null,null]},
];
for(const c of cases)test(c.name,()=>{
  const compare=(a,b)=>a==null||b==null?null:Number(a===b);
  assert.deepEqual([compare(c.communicatedLimit,c.acceptedLimit),compare(c.predictedLimit,c.acceptedLimit),compare(c.observedLimit,c.acceptedLimit)],c.expected);
});
test('dataset rehearsal preserves replacement denominators and rejects broken links',()=>{
  const attempt=(id,stage,predecessorId=null)=>({session:{id,stage,predecessorId,participantId:'p1',mode:'SYNTHETIC',scenario:'guess',materialsVersion:'v2'},
    assessment:{acceptedAgreements:0,umuxLite:{complete:false}},agreements:[],answers:[],records:[{kind:'METADATA'}],manifest:{recordingComplete:true}});
  const dataset={schema:'hri-dataset-v1',mode:'SYNTHETIC',attempts:[attempt('a1','REPLACED'),attempt('a2','COMPLETE','a1')],
    counts:{attempts:2,participants:1,attemptStages:{REPLACED:1,COMPLETE:1},initialAssignments:{guess:1}}};
  assert.equal(summarize(dataset).participants,1);dataset.attempts[1].session.scenario='signs';assert.throws(()=>summarize(dataset));
  dataset.attempts[1].session.scenario='guess';dataset.counts.participants=2;assert.throws(()=>summarize(dataset));
});

test('mixed classroom materials retain separate denominators and assigned changes',()=>{
  const attempts=['hri-text-v7','hri-text-v8'].map((v,i)=>({
    session:{id:v,participantId:v,materialsVersion:v,mode:'SYNTHETIC',stage:'COMPLETE',scenario:'guess'},
    answers:[{materialsVersion:v}],agreements:[],records:[{kind:'METADATA'}],manifest:{recordingComplete:true},
    assessment:{acceptedAgreements:0,revision:{assignedAccepted:false},umuxLite:{complete:false}}
  }));
  const summary=summarize({schema:'hri-dataset-v1',mode:'SYNTHETIC',attempts,
    counts:{attempts:2,participants:2,attemptStages:{COMPLETE:2},initialAssignments:{guess:2}}});
  assert.deepEqual(summary.materials,{'hri-text-v7':{attempts:1,assignedAccepted:0},'hri-text-v8':{attempts:1,assignedAccepted:0}});
});

import {workflowComparison} from './workflow-analysis.mjs';
test('workflow comparison counts consented people once and separates missing coding, display and ratings',()=>{
  const attempt=(id,participantId,arm,consent=true)=>({session:{id,participantId,workflowCondition:arm,mode:'PILOT',
    stage:'COMPLETE',scenario:'signs',cohortId:'study',materialsVersion:'hri-text-v9',consentedAt:consent?'2026-01-01':null,createdAt:id},
    manifest:{recordingComplete:true},agreements:[],records:[],assessment:{
      workflow:{display:arm==='MAP'?'NO_REPORT':'NOT_OFFERED'},revision:{},exploratoryRatings:{},missingness:{}}});
  const earlier=attempt('1','p','MAP'),latest=attempt('2','p','MAP'),unused=attempt('3','p','MAP',false);
  earlier.records=[{kind:'CLIENT',data:{type:'HELP'}},{kind:'ASSISTANCE',data:{kind:'TECHNICAL'}}];earlier.session.finishReason='TECHNICAL';
  latest.agreements=[{}];latest.assessment.workflow={display:'DISPLAY_REPORTED',inspections:1};
  latest.assessment.revision={opportunity:true,request:'MANUAL_REVIEW'};
  latest.assessment.exploratoryRatings['post.satisfaction']=6;
  const control=attempt('4','c','CONTROL');control.assessment.missingness['post.compliance']='NOT_APPLICABLE';
  const dataset={mode:'PILOT',attempts:[unused,control,earlier,latest,attempt('5','u','CONTROL',false)]};
  const report=workflowComparison(dataset,'study');
  const {MAP,CONTROL}=report.arms;
  assert.equal(CONTROL.invited,2);assert.equal(CONTROL.consented,1);assert.equal(MAP.consented,1);
  assert.equal(MAP.assisted,1);assert.equal(MAP.technical,1);assert.equal(MAP.navigation.INSPECTION_ONLY.participants,1);
  assert.equal(MAP.ratings.satisfaction.answered,1);assert.equal(MAP.ratings.compliance.missing,1);assert.equal(CONTROL.ratings.compliance.inapplicable,1);
  assert.deepEqual(MAP.primary.bounds,[0,1]);assert.equal(report.faithfulDifference,null);
  const codes={'2':{first:'FAITHFUL',second:'CONFLICT',adjudicated:'FAITHFUL'}};
  const scored=workflowComparison(dataset,'study',codes);
  assert.equal(scored.faithfulDifference.mapMinusControl,1);assert.ok(scored.faithfulDifference.newcombe95[0]<1);
  assert.equal(scored.arms.MAP.atOpportunity.MANUAL_REVIEW,1);
  control.session.stage='PRE';
  assert.equal(workflowComparison(dataset,'study',codes).arms.CONTROL.primary.unknown,1);
});
