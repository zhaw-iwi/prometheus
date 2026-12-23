// Viewing the final game is optional. Scheduling belongs to the server's post lock.
export class StudyArenaView {
  constructor({root,api,onError}){
    Object.assign(this,{root,api,onError});
    this.epoch=0;
    this.observer=new IntersectionObserver(items=>{
      for(const item of items)if(item.isIntersecting&&document.visibilityState==='visible'){
        this.observer.unobserve(item.target);
        if(this.root.contains(item.target))this.record(item.target.dataset.entry,'RESULTS');
      }
    });
  }
  close(){
    this.epoch++;clearTimeout(this.timer);this.observer.disconnect();
    this.root.replaceChildren();this.session=null;this.seen=new Set();
  }
  record(id,surface){
    if(this.seen.has(surface))return;
    const epoch=this.epoch;
    this.seen.add(surface);
    this.api('arena/exposure',{requestId:crypto.randomUUID(),entryId:id,surface}).catch(error=>{
      if(epoch===this.epoch){this.seen.delete(surface);this.onError(error);}
    });
  }
  node(tag,text){
    const el=document.createElement(tag);
    if(text!=null)el.textContent=text;
    return el;
  }
  button(label,action){
    const button=this.node('button',label);
    button.type='button';button.addEventListener('click',action);
    return button;
  }
  open(session){
    if(session===this.session)return;
    this.close();this.session=session;
    const epoch=this.epoch;
    const retry=error=>{
      if(epoch!==this.epoch)return;
      this.onError(error);this.root.replaceChildren(this.button('Check again',load));
    };
    const load=async()=>{
      try{
        const {eligible}=await this.api('arena/eligibility');if(epoch!==this.epoch)return;
        if(!eligible){
          this.root.replaceChildren(this.node('p','You finished without an agreed game. There is no simulation to view.'));
          return;
        }
        const view=this.button('View results',()=>{view.disabled=true;void this.refresh(epoch,retry);});
        this.root.replaceChildren(this.node('p','A simulated player will try the game you agreed on. You can leave now or return with your invitation to see the results.'),view);
      }catch(error){retry(error);}
    };
    void load();
  }
  async refresh(epoch,retry){
    if(epoch!==this.epoch)return;
    try{
      const [entry]=await this.api('arena/entries');if(epoch!==this.epoch)return;
      if(!entry)throw Error('Your evaluation is unavailable. Please contact the study team.');
      const status=this.node('p');status.setAttribute('role','status');
      if(entry.status==='RUNNING'){
        status.textContent=entry.cases.every(c=>c.status==='READY'&&!c.nextStep)?
          'Your game is queued. You may leave while you wait.':'The simulated player is trying your game. You may leave while it runs.';
        this.root.replaceChildren(status);this.timer=setTimeout(()=>void this.refresh(epoch,retry),3000);return;
      }
      const [score]=await this.api('arena/results');if(epoch!==this.epoch)return;
      const final=entry.status==='COMPLETE'&&score.status==='COMPLETE';
      const review=score.encounters.some(e=>e.criteria.some(c=>c.status==='PENDING_REVIEW'&&c.reviewable));
      status.textContent=final?'Your simulation is complete.':review?'Some results are under review.':'The simulation evidence is incomplete. Some results are unavailable.';
      const panel=this.node('section');panel.className='arena-entry';panel.dataset.entry=entry.id;
      panel.append(this.node('h3','How your game went'),status);
      const cards=this.node('div');cards.className='arena-cards';
      for(const round of score.encounters){
        const card=this.node('article');card.className='arena-score';
        card.append(this.node('h4',round.label));
        for(const criterion of round.criteria){
          const result=criterion.status==='PASS'?'Met':criterion.status==='FAIL'?'Unmet':criterion.reviewable?'Under review':'Unconfirmed';
          const row=this.node('div');
          row.append(this.node('strong',criterion.label+' · '+result),
            this.node('p',criterion.reviewed?'The study team reviewed this exchange.':
              criterion.id==='M'&&criterion.status==='PASS'?'Valerian moved visibly when the player asked for a clue by hand.':criterion.reason));
          card.append(row);
        }
        if(round.status==='COMPLETE'&&round.caseIds.length===1){
          const examples=this.node('details');
          examples.append(this.node('summary','Read the exchange'));
          examples.addEventListener('toggle',async()=>{
            if(!examples.open||examples.dataset.loaded)return;
            examples.dataset.loaded='true';
            try{
              const steps=await this.api('arena/cases/'+round.caseIds[0]+'/replay');
              if(this.epoch!==epoch)return;
              for(const step of steps){
                const {kind,value}=step.action;
                const text=kind==='TEXT'?value:kind==='RELEASE'?'Lowered their hand.':(kind==='HOLD'?'Held ':'Showed ')+value.toLowerCase().replaceAll('_',' ')+'.';
                const exchange=this.node('div');exchange.className='arena-exchange';
                exchange.append(this.node('p','Player · '+text));
                if(step.plan?.speech)exchange.append(this.node('p','Valerian · '+step.plan.speech));
                if(step.delivery?.movement?.disposition==='RENDERED')exchange.append(this.node('p','Valerian moved in response.'));
                examples.append(exchange);
              }
              this.record(entry.id,'REPLAY');
            }catch(error){delete examples.dataset.loaded;if(epoch===this.epoch)this.onError(error);}
          });
          card.append(examples);
        }
        cards.append(card);
      }
      panel.append(cards);
      if(!final)panel.append(this.button('Check again',()=>void this.refresh(epoch,retry)));
      this.root.replaceChildren(panel);this.observer.observe(panel);
    }catch(error){retry(error);}
  }
}
