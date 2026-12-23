const $=id=>document.getElementById(id);
let credential='',page=0,selected=null,lastBatch=null,invitations=[],busy=false,pendingAssistance=null;
let cohorts=[], cohortRequest=null, refreshId=0;
const taskNames={L1:'Typed clues',L2:'Sign for a clue',L3:'Visible acknowledgement'};
function notice(text=''){$('operator-notice').textContent=text;$('operator-notice').hidden=!text;}
function element(tag,text){const e=document.createElement(tag);if(text!=null)e.textContent=text;return e;}
async function api(path,body,raw=false,method=body===undefined?'GET':'POST'){const response=await fetch('/admin/study/'+path,{method,headers:{'X-Prometheus-Admin-Token':credential,'Content-Type':'application/json'},body:body===undefined?undefined:JSON.stringify(body),cache:'no-store',signal:AbortSignal.timeout(60000)});
  if(!response.ok)throw Error(response.status===401?'The operator credential was not accepted.':response.status===409?'The requested action is unavailable. Human collection may be closed, or the attempt/request has changed.':`The request failed (${response.status}). Check the same request before creating another.`);
  return response.status===204?null:raw?response.text():response.json();}
function download(name,text,type='application/json'){const url=URL.createObjectURL(new Blob([text],{type})),a=element('a');a.href=url;a.download=name;a.click();setTimeout(()=>URL.revokeObjectURL(url),1000);}
function showInvitations(values){
  invitations=values.filter(invitation=>invitation.token);
  $('access-codes').value=invitations.map(invitation=>invitation.token).join('\n');
  $('invitations').hidden=invitations.length===0;
}
function scopeQuery(mode,cohortId){
  const query=new URLSearchParams({mode});
  if(cohortId)query.set('cohortId',cohortId);
  return query;
}
async function refresh(preferred=$('cohort-select').value){
  const seq=++refreshId, mode=$('dataset-mode').value;
  const available=await api('cohorts?mode='+mode);
  if(seq!==refreshId || mode!==$('dataset-mode').value)return;
  cohorts=available;
  const cohort=cohorts.find(c=>c.id===preferred);
  $('cohort-select').replaceChildren(new Option('All sessions in this dataset',''),...cohorts.map(c=>new Option(c.name,c.id)));
  $('cohort-select').value=cohort?.id??'';
  $('delete-cohort').hidden=!cohort;
  $('cohort-description').textContent=cohort?'Tasks: '+cohort.tasks.map(t=>taskNames[t]).join(' · '):'Select a cohort to issue codes for its tasks. Without a cohort, new invitations use all three tasks.';
  const query=scopeQuery(mode,cohort?.id);
  query.set('page',page);query.set('size',50);
  const listing=await api('attempts?'+query);
  if(seq!==refreshId)return;
  $('attempt-rows').replaceChildren();
  $('provision').disabled=!listing.invitationsOpen;
  $('new-cohort').hidden=!listing.invitationsOpen;
  $('human-blocks').hidden=mode==='SYNTHETIC';
  for(const field of document.querySelectorAll('[name=task]')){
    field.disabled=mode!=='SYNTHETIC';if(field.disabled)field.checked=true;
  }
  $('listing-count').textContent=`${mode} invitations are ${listing.invitationsOpen?'open':'closed'}. ${listing.total} attempt(s). Page ${page+1}. Replacements retain participant identity and task.`;
  $('previous-page').disabled=page===0;$('next-page').disabled=(page+1)*50>=listing.total;
  for(const row of listing.attempts){const session=row.session,tr=element('tr');
    const cohortName=cohorts.find(c=>c.id===session.cohortId)?.name??"—";
    for(const value of [session.id,cohortName,session.mode!=='SYNTHETIC'&&['INFORMATION','PRE'].includes(session.stage)?'Concealed':session.scenario,session.stage,session.finishReason??'—',
      !session.finalEvaluation?'Pending':session.compareFirst?'Final and private first':'Final only',row.agreements,row.unresolved,row.assistance])tr.append(element('td',String(value)));
    const actions=element('td'),assist=element('button','Record help'),replace=element('button','Replace attempt'),revoke=element('button','Revoke');
    for(const b of [assist,replace,revoke]){b.className='secondary';b.type='button';actions.append(b);}assist.addEventListener('click',()=>{selected=session;pendingAssistance=null;$('selected-attempt').textContent=session.id;$('assistance-panel').hidden=false;$('assistance-note').focus();});
    replace.disabled=!listing.invitationsOpen||session.stage==='REPLACED';replace.addEventListener('click',async()=>{if(busy)return;busy=true;try{showInvitations([await api('attempts',{mode:session.mode,predecessor:session.id})]);notice('Replacement created with the same participant identity and task. Save its invitation.');await refresh();}catch(error){notice(error.message);}finally{busy=false;}});
    revoke.disabled=['COMPLETE','WITHDRAWN','REPLACED','REVOKED'].includes(session.stage);revoke.addEventListener('click',async()=>{try{await api(`attempts/${session.id}/revoke`,{});notice('Attempt revoked. Its record is retained.');await refresh();}catch(error){notice(error.message);}});
    const remove=element('button','Delete session');
    const review=element('button','Review arena');review.type='button';actions.append(review);review.addEventListener('click',()=>reviewArena(session.id).catch(error=>notice(error.message)));
    remove.type='button';remove.className='secondary';actions.append(remove);
    remove.addEventListener('click',()=>erase('session',session.id,session.id,i=>i.session.participantId===session.participantId));
    tr.append(actions);$('attempt-rows').append(tr);
  }
}
async function reviewArena(attemptId){
  const exported=await api('attempts/'+attemptId+'/export'),root=$('arena-review-items');root.replaceChildren();$('arena-review').hidden=false;
  const entries=exported.assessment.research.arena??[];if(!entries.length)root.append(element('p','No simulation is available.'));
  for(const entry of entries){root.append(element('h3',(entry.ordinal===1?'Final':'Private first')+' entry '+entry.entryId));
    for(const encounter of entry.encounters)for(const criterion of encounter.criteria){
      const section=element('details');section.append(element('summary',encounter.label+' · '+criterion.label+' · '+criterion.status),element('p',criterion.reason));
      for(const id of criterion.evidenceIds){const record=exported.records.find(r=>r.id===id);if(record)section.append(element('pre',JSON.stringify({id:record.id,kind:record.kind,data:record.data},null,2)));}
      if(criterion.reviewable){const form=element('form'),decision=element('select'),rationale=element('textarea'),submit=element('button','Save reviewed decision');
        decision.setAttribute('aria-label','Reviewed decision');decision.append(new Option('Choose a decision',''),new Option('Pass','PASS'),new Option('Fail','FAIL'));decision.required=true;
        rationale.setAttribute('aria-label','Review rationale');rationale.placeholder='Explain the decision using the linked evidence.';rationale.required=true;rationale.maxLength=2000;
        const reviewer=element('input');reviewer.required=true;reviewer.pattern='[A-Za-z0-9_-]{2,32}';
        reviewer.placeholder='Reviewer code';reviewer.setAttribute('aria-label','Reviewer code');
        form.append(reviewer,decision,rationale,submit);form.addEventListener('submit',async event=>{event.preventDefault();submit.disabled=true;try{
          await api('arena/entries/'+entry.entryId+'/review',{requestId:crypto.randomUUID(),criterionId:encounter.id+'.'+criterion.id,basisHash:criterion.basisHash,decision:decision.value,rationale:rationale.value,reviewer:reviewer.value,evidenceIds:criterion.evidenceIds});
          notice('Review saved with its original provisional evidence.');await reviewArena(attemptId);
        }catch(error){notice(error.message);submit.disabled=false;}});section.append(form);
      }root.append(section);
    }
  }$('arena-review').scrollIntoView({block:'start'});
}
async function provision(retry=false){if(busy)return;busy=true;$('provision').disabled=true;notice();
  if(!retry)lastBatch={requestId:crypto.randomUUID(),mode:$('dataset-mode').value,count:Number($('batch-count').value),cohortId:$('cohort-select').value||null};
  try{const result=await api('batches',lastBatch);showInvitations(result.invitations);notice(result.replay?'This batch already exists. Its credentials were returned only on creation. Use explicit replacements for lost invitations.':'Invitations created. Copy or download the access codes before leaving this page.');$('retry-batch').hidden=true;await refresh();}
  catch(error){notice(error.message);$('retry-batch').hidden=false;}finally{busy=false;$('provision').disabled=false;}}
$('operator-login').addEventListener('submit',async event=>{
  event.preventDefault();
  const field=$('admin-credential');
  if(field.disabled)return;
  credential=field.value;field.value='';field.disabled=true;
  try{
    await refresh();
    $('operator-entry').hidden=true;$('operations').hidden=false;$('operator-logout').hidden=false;
    notice();$('dataset-mode').focus();
  }catch(error){credential='';notice(error.message);}
  finally{field.disabled=false;}
});
$('operator-logout').addEventListener('click',()=>{
  credential='';showInvitations([]);$('operations').hidden=true;
  location.replace(location.pathname);
});
window.addEventListener('pageshow',event=>{if(event.persisted&&credential)location.reload();});
$('batch-form').addEventListener('submit',event=>{event.preventDefault();void provision();});$('retry-batch').addEventListener('click',()=>void provision(true));
function switchScope(preferred){
  $('provision').disabled=true;$('new-cohort').hidden=true;showInvitations([]);
  page=0;lastBatch=null;$('retry-batch').hidden=true;$('attempt-rows').replaceChildren();
  selected=null;$('assistance-panel').hidden=true;
  void refresh(preferred).catch(error=>notice(error.message));
}
$('dataset-mode').addEventListener('change',()=>{ $('cohort-select').replaceChildren(new Option('All sessions in this dataset',''));$('delete-cohort').hidden=true;switchScope(''); });
$('cohort-select').addEventListener('change',()=>switchScope($('cohort-select').value));
$('refresh-attempts').addEventListener('click',()=>void refresh().catch(error=>notice(error.message)));
$('previous-page').addEventListener('click',()=>{page--;void refresh().catch(error=>notice(error.message));});$('next-page').addEventListener('click',()=>{page++;void refresh().catch(error=>notice(error.message));});
$('save-invitations').addEventListener('click',()=>download('access-codes.txt',$('access-codes').value,'text/plain;charset=utf-8'));
for(const format of ['json','csv'])$('export-'+format).addEventListener('click',async()=>{
  try{
    const mode=$('dataset-mode').value,cohort=$('cohort-select').value,query=scopeQuery(mode,cohort);

    const value=await api((format==='json'?'export':'assessments.csv')+'?'+query,undefined,format==='csv');
    const name=['study',mode.toLowerCase(),cohort].filter(Boolean).join('-')+'.'+format;
    download(name,format==='json'?JSON.stringify(value,null,2):value,format==='csv'?'text/csv':'application/json');
    notice('Dataset exported, including failed and replacement attempts.');
  }catch(error){notice(error.message);}
});
$('assistance-form').addEventListener('submit',async event=>{event.preventDefault();if(!selected||busy)return;busy=true;
  const value={kind:$('assistance-kind').value,note:$('assistance-note').value};
  if(pendingAssistance&&(pendingAssistance.kind!==value.kind||pendingAssistance.note!==value.note)){notice('Retry the unchanged assistance note to resolve its saved status first.');busy=false;return;}
  pendingAssistance??={id:crypto.randomUUID(),...value};
  try{await api(`attempts/${selected.id}/assistance`,pendingAssistance);pendingAssistance=null;$('assistance-note').value='';notice('Assistance recorded separately from the conversation.');await refresh();}catch(error){notice(error.message);}finally{busy=false;}});

$('cohort-form').addEventListener('submit',async event=>{
  event.preventDefault();
  if(busy)return;
  const mode=$('dataset-mode').value;
  const definition={mode,name:$('cohort-name').value.trim(),materialsVersion:$('cohort-materials').value || null,tasks:mode==='SYNTHETIC'?new FormData(event.target).getAll('task'):Object.keys(taskNames)};
  if(!definition.name || !definition.tasks.length){notice('Enter a cohort name and choose at least one task.');return;}
  if(!cohortRequest || JSON.stringify(definition)!==JSON.stringify(cohortRequest.definition))
    cohortRequest={id:crypto.randomUUID(),definition};
  busy=true;
  try{
    const created=await api('cohorts/'+cohortRequest.id,definition,false,'PUT');
    cohortRequest=null;event.target.reset();$('new-cohort').open=false;page=0;lastBatch=null;$('retry-batch').hidden=true;
    if($('dataset-mode').value===created.mode)await refresh(created.id);
    notice('Cohort created. Choose the number of invitations to issue.');
  }catch(error){notice(error.message);}finally{busy=false;}
});
async function erase(kind,id,label,matches){
  if(busy)return;
  const question=kind==='cohort'?`Delete ${label} and every session in it?`:`Delete session ${label} and all replacement attempts for this participant?`;
  if(!window.confirm(question+' Access codes, answers, conversations and research records will be permanently erased.'))return;
  busy=true;
  try{
    await api((kind==='cohort'?'cohorts/':'attempts/')+id,undefined,false,'DELETE');
    showInvitations(invitations.filter(i=>!matches(i)));
    selected=null;$('assistance-panel').hidden=true;$('retry-batch').hidden=true;lastBatch=null;page=0;
    await refresh(kind==='cohort'?'':$('cohort-select').value);
    notice(kind==='cohort'?'Cohort and its sessions deleted.':'Session and replacement attempts deleted.');
  }catch(error){notice(error.message);}finally{busy=false;}
}
$('delete-cohort').addEventListener('click',()=>{
  const cohort=cohorts.find(c=>c.id===$('cohort-select').value);
  if(cohort)void erase('cohort',cohort.id,`${cohort.mode} cohort “${cohort.name}”`,i=>i.session.cohortId===cohort.id);
});
