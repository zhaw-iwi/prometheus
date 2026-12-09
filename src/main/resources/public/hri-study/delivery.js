/** Retries immutable delivery evidence only. It never resends a turn or replays movement. */
export class EvidenceOutbox {
  constructor({saved=[],save,send,onError=()=>{}}){this.items=new Map(saved.map(item=>[item.key,item]));this.save=save;this.send=send;this.onError=onError;this.running=null;this.closed=false;}
  enqueue(route,body){
    if(this.closed)return;
    const key=route+':'+(body.eventId??body.id);
    if(!this.items.has(key)){this.items.set(key,{key,route,body});this.persist();}
    void this.flush();
  }
  persist(){this.save([...this.items.values()]);}
  flush(){
    if(this.closed)return Promise.resolve();if(this.running)return this.running;
    this.running=(async()=>{
      for(const [key,item] of this.items){
        if(this.closed)break;
        try{await this.send(item.route,item.body);this.items.delete(key);this.persist();}
        catch(error){
          if(!this.closed)this.onError(error,item);
          // A revoked scope or invalid/conflicting report must not be rewritten and retried.
          if([400,401,403,404,409].includes(error.status)){this.items.delete(key);this.persist();}
          else break;
        }
      }
    })().finally(()=>{this.running=null;});return this.running;
  }
  close(){this.closed=true;}
}
