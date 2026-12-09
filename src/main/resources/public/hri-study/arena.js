// Optional post-questionnaire surface. No study answers or resident secrets are read here.
export class StudyArenaView {
  constructor({root,api,terms,onError}){Object.assign(this,{root,api,terms,onError});this.epoch=0;}
  close(){this.epoch++;this.session=null;clearTimeout(this.timer);this.root.replaceChildren();}
  async open(session){if(this.session===session)return;this.close();this.session=session;await this.refresh();}
  element(tag,text){const el=document.createElement(tag);el.textContent=text;return el;}
  async refresh(){
    const epoch=this.epoch;
    try{
      const [eligibility,entries]=await Promise.all([this.api('arena/eligibility'),this.api('arena/entries')]);if(epoch!==this.epoch)return;
      this.root.replaceChildren(this.element('h3','Optional simulated resident encounters'));
      if(!eligibility.eligible){this.root.append(this.element('p','No accepted game was saved. Your questionnaire is complete and you may finish here.'));return;}
      this.root.append(this.element('p','Accepted revision '+eligibility.revision+' was frozen before your questionnaire.'),this.element('p',this.terms(eligibility.specification)));
      if(eligibility.newerDraft)this.root.append(this.element('p','A newer proposal was not accepted. The entry uses the accepted revision shown above.'));
      if(!entries.length){
        const button=this.element('button','Enter my robot');button.type='button';button.id='enter-arena';
        button.addEventListener('click',async()=>{button.disabled=true;const key='care-arena-entry:'+this.session;let requestId=sessionStorage.getItem(key);if(!requestId){requestId=crypto.randomUUID();sessionStorage.setItem(key,requestId);}
          try{await this.api('arena/entries',{requestId});if(epoch===this.epoch)await this.refresh();}catch(error){if(epoch===this.epoch){button.disabled=false;this.onError(error);}}});
        this.root.append(this.element('p','Three simulated residents will try the same saved configuration. You may also finish without entering.'),button);return;
      }
      for(const entry of entries){const panel=this.element('section','');panel.dataset.entry=entry.id;
        panel.append(this.element('h4','Entry '+entry.ordinal+' · '+entry.status.toLowerCase()));
        for(const encounter of ['AS_AGREED','MISUNDERSTANDING','CHANGES_COURSE']){
          const runs=entry.cases.filter(c=>c.encounter===encounter);const complete=runs.filter(c=>c.status==='COMPLETE').length;
          panel.append(this.element('p',({AS_AGREED:'Plays as agreed',MISUNDERSTANDING:'A misunderstanding',CHANGES_COURSE:'Changes course'})[encounter]+' — '+complete+' completed case(s)'));
        }this.root.append(panel);
      }
      if(entries.some(e=>e.status==='RUNNING'))this.timer=setTimeout(()=>void this.refresh(),1500);
    }catch(error){if(epoch===this.epoch)this.onError(error);}
  }
}
