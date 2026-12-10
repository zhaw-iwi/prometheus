// Optional post-questionnaire surface. No private answers or resident secrets enter this view.
export class StudyArenaView {
  constructor({root,api,terms,onError,onExplore}){Object.assign(this,{root,api,terms,onError,onExplore});this.epoch=0;this.exposed=new Set();this.exposurePending=new Map();
    this.observer=new IntersectionObserver(items=>{for(const item of items)if(item.isIntersecting&&document.visibilityState==='visible')void this.exposure(item.target.dataset.entry,'RESULTS');},{threshold:.1});}
  close(){this.epoch++;this.session=null;this.signature=null;clearTimeout(this.timer);this.observer.disconnect();this.root.replaceChildren();}
  async open(session){if(this.session===session)return;this.close();this.session=session;await this.refresh();}
  element(tag,text){const el=document.createElement(tag);if(text!=null)el.textContent=text;return el;}
  button(label,action){const b=this.element('button',label);b.type='button';b.addEventListener('click',async()=>{b.disabled=true;try{await action();}catch(error){this.onError(error);}finally{b.disabled=false;}});return b;}
  async exposure(entryId,surface){const key=this.session+':'+entryId+':'+surface;if(this.exposed.has(key))return true;if(this.exposurePending.has(key))return this.exposurePending.get(key);
    const pending=this.api('arena/exposure',{requestId:crypto.randomUUID(),entryId,surface}).then(()=>{this.exposed.add(key);return true;}).catch(()=>false).finally(()=>this.exposurePending.delete(key));this.exposurePending.set(key,pending);return pending;}
  async refresh(force=false){
    const epoch=this.epoch;clearTimeout(this.timer);
    try{
      const [eligibility,entries,scores]=await Promise.all([this.api('arena/eligibility'),this.api('arena/entries'),this.api('arena/results')]);if(epoch!==this.epoch)return;
      const signature=JSON.stringify([eligibility,entries,scores]);
      if(force||signature!==this.signature){this.signature=signature;this.render(eligibility,entries,scores,epoch);}
      if(entries.some(e=>e.status==='RUNNING'))this.timer=setTimeout(()=>void this.refresh(),1500);
    }catch(error){if(epoch===this.epoch)this.onError(error);}
  }
  render(eligibility,entries,scores,epoch){
    this.observer.disconnect();this.root.replaceChildren(this.element('h3','Optional simulated resident encounters'));
    if(!eligibility.eligible){this.root.append(this.element('p','No accepted game was saved. Your questionnaire is complete and you may finish here.'));return;}
    if(eligibility.canSubmit){
      this.root.append(this.element('p',(eligibility.explorationFinished?'Exploratory accepted revision ':'Accepted revision ')+eligibility.revision+(eligibility.explorationFinished?' is separate from your original measured configuration.':' was frozen before your questionnaire.')),this.element('p',this.terms(eligibility.specification)));
      if(eligibility.newerDraft)this.root.append(this.element('p','A newer proposal was not accepted. The entry uses the accepted revision shown above.'));
      const button=this.button(entries.length?'Enter revised version':'Enter my robot',async()=>{
        const key='care-arena-entry:'+this.session+':'+(entries.length+1);let requestId=sessionStorage.getItem(key);if(!requestId){requestId=crypto.randomUUID();sessionStorage.setItem(key,requestId);}
        await this.api('arena/entries',{requestId});if(epoch===this.epoch)await this.refresh(true);
      });button.id='enter-arena';this.root.append(this.element('p','Three simulated residents will try the saved configuration. Entering is optional.'),button);
    }
    for(const entry of entries){const score=scores.find(s=>s.entryId===entry.id);if(!score)continue;
      const panel=this.element('section');panel.className='arena-entry';panel.dataset.entry=entry.id;
      panel.append(this.element('h3',(entry.ordinal===1?'First entry':'Exploratory revised entry')+' · revision '+entry.revision));
      panel.append(this.element('p',score.status==='COMPLETE'?'All three encounters have resolved results.':'Provisional results: uncaptured exchanges and pending judgments remain open. You can finish at any time.'));
      const cards=this.element('div');cards.className='arena-cards';
      for(const encounter of score.encounters){const card=this.element('article');card.className='arena-score card';card.dataset.encounter=encounter.id;
        card.append(this.element('h4',encounter.label),this.element('p',encounter.earned+' / '+encounter.available+' points'+(encounter.status==='COMPLETE'?'':' · provisional')));
        const list=this.element('ul');
        for(const criterion of encounter.criteria){const item=this.element('li');item.dataset.criterion=criterion.id;
          item.append(this.element('strong',({PASS:'Point earned',FAIL:'No point',PENDING_REVIEW:'Pending evidence or review',NOT_APPLICABLE:'Not applicable'})[criterion.status]+' · '+criterion.label),this.element('p',criterion.reason));
          if(criterion.replay.length){const area=this.element('div');area.hidden=true;item.append(this.button('See exchange',async()=>{
            if(!area.hidden){area.hidden=true;return;}area.replaceChildren();for(const link of criterion.replay){const steps=await this.api('arena/cases/'+link.caseId+'/replay');if(epoch!==this.epoch)return;const step=steps.find(s=>s.id===link.stepId);if(step)area.append(this.exchange(step));}
            area.hidden=false;void this.exposure(entry.id,'REPLAY');}),area);}
          list.append(item);
        }card.append(list);cards.append(card);
      }panel.append(cards);
      const ranking=this.element('div');ranking.className='arena-ranking';
      ranking.append(this.element('p','Ranking is optional. Only resolved results are listed, under '+score.pseudonym+'. You can remove your entry at any time. First and exploratory entries have separate boards.'));
      const label=this.element('label'),check=this.element('input');check.type='checkbox';check.checked=score.rankingOptIn;check.disabled=score.status!=='COMPLETE'&&!score.rankingOptIn;
      label.append(check,document.createTextNode('Include this entry in the rankings'));check.addEventListener('change',async()=>{
        check.disabled=true;for(const button of ranking.querySelectorAll('button'))button.disabled=true;
        try{await this.api('arena/entries/'+entry.id+'/ranking',{requestId:crypto.randomUUID(),optIn:check.checked});if(epoch===this.epoch)await this.refresh(true);}
        catch(error){check.checked=!check.checked;this.onError(error);}finally{check.disabled=false;for(const button of ranking.querySelectorAll('button'))button.disabled=false;}
      });ranking.append(label);
      const select=this.element('select');select.setAttribute('aria-label','Rank by encounter for entry '+entry.ordinal);for(const e of score.encounters)select.append(new Option(e.label,e.id));
      const board=this.element('div');ranking.append(select,this.button('Show rankings',async()=>{const data=await this.api('arena/entries/'+entry.id+'/board?encounter='+select.value);if(epoch!==this.epoch)return;this.renderBoard(board,data);void this.exposure(entry.id,'BOARD');}),board);panel.append(ranking);
      this.root.append(panel);this.observer.observe(panel);
    }
    if(entries.length===1&&!eligibility.explorationStarted&&entries[0].status!=='RUNNING')this.root.append(this.button('Return to coordination',async()=>{
      await this.exposure(entries[0].id,'RESULTS');await this.api('arena/explore',{});if(epoch===this.epoch)await this.onExplore();
    }),this.element('p','Optional: revise and accept changed terms for one exploratory entry. Your first configuration, readiness and questionnaire remain locked. No further questionnaire follows.'));
    this.root.append(this.button('Refresh results',()=>this.refresh(true)));
  }
  exchange(step){const el=this.element('div');el.className='arena-exchange';el.dataset.step=step.id;
    el.append(this.element('p','Resident: '+(step.action.kind==='TEXT'?step.action.value:step.action.kind.toLowerCase()+' '+step.action.value.replaceAll('_',' ').toLowerCase())),this.element('p','Robot: '+(step.plan?.speech||'No written reply.')));
    if(step.delivery?.movement)el.append(this.element('small','Recorded movement: '+step.delivery.movement.disposition.toLowerCase().replaceAll('_',' ')+'. This receipt does not measure human perception.'));
    return el;
  }
  renderBoard(root,data){root.replaceChildren(this.element('h4',data.level+' · '+(data.entryKind==='FIRST'?'First entries':'Exploratory entries')));
    if(!data.rows.length){root.append(this.element('p','No opted-in, complete entries in this comparison group.'));return;}
    const wrap=this.element('div');wrap.className='table-scroll';const table=this.element('table'),head=this.element('tr');for(const text of ['Rank','Player','As agreed','Misunderstanding','Changes course'])head.append(this.element('th',text));table.append(head);
    for(const row of data.rows){const tr=this.element('tr');tr.append(this.element('td',row.rank),this.element('td',row.pseudonym));for(const e of row.encounters)tr.append(this.element('td',e.earned+'/'+e.available));table.append(tr);}wrap.append(table);root.append(wrap);
  }
}
