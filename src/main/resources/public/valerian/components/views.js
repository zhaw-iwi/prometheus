import {cameraTemplate,interactionTemplate,behaviourTemplate} from './templates.js';

/** The same concrete view elements are used in ordinary Valerian and the invitation-bound study. */
export class CameraPreview extends HTMLElement {
  connectedCallback(){if(this.dataset.mounted)return;this.dataset.mounted='true';this.innerHTML=cameraTemplate;
    this.summary=document.createElement('p');this.summary.className='camera-recognition';this.summary.setAttribute('role','status');
    this.append(this.summary);this.observation={};this.report({});}
  get video(){return this.querySelector('video');}
  report(value){Object.assign(this.observation,value);const o=this.observation;
    this.summary.textContent=`People: ${o.humanCount??'unknown'} · Expression: ${o.emotion??'uncertain'} · Hand: ${o.gesture?o.gesture.toLowerCase().replaceAll('_',' '):'none recognised'}`;}
}
export class TextConversation extends HTMLElement {
  connectedCallback(){if(this.dataset.mounted)return;this.dataset.mounted='true';this.innerHTML=interactionTemplate;this.seen=new Set();
    this.input=this.querySelector('#text_input');this.button=this.querySelector('#send_text');this.messages=this.querySelector('#messages');
    this.input.setAttribute('aria-label','Message to the robot');this.button.setAttribute('aria-label','Send message');
    this.messages.setAttribute('role','log');this.messages.setAttribute('aria-live','polite');this.messages.setAttribute('aria-label','Written conversation');
    const send=()=>{if(!this.button.disabled&&this.input.value.trim())this.dispatchEvent(new CustomEvent('valerian-send'));};
    this.button.addEventListener('click',send);this.input.addEventListener('keydown',event=>{if(event.key==='Enter'&&!event.shiftKey&&!event.isComposing){event.preventDefault();send();}});
  }
  appendMessage(role,text,eventId=null,label='',{follow=true}={}){
    if(eventId&&this.seen.has(eventId))return false;if(eventId)this.seen.add(eventId);
    const row=document.createElement('div');row.className=`demo-message ${role}`;if(eventId)row.dataset.eventId=eventId;
    const bubble=document.createElement('div');bubble.className='demo-bubble';
    if(label){const heading=document.createElement('div');heading.className='small fw-semibold mb-1';heading.textContent=label;bubble.append(heading);}
    const content=document.createElement('span');content.textContent=text;bubble.append(content);row.append(bubble);this.messages.append(row);
    if(follow)this.messages.scrollTop=this.messages.scrollHeight;return true;
  }
  clear(){this.messages.replaceChildren();this.seen.clear();}
  set busy(value){this.input.disabled=!!value;this.button.disabled=!!value;}
}
export class BehaviourBoard extends HTMLElement {
  connectedCallback(){if(this.dataset.mounted)return;this.dataset.mounted='true';this.innerHTML=behaviourTemplate;
    if(this.hasAttribute('participant')){
      this.querySelector('#latest_behaviour_event')?.closest('section')?.remove();
      this.querySelector('[data-behaviour-tone="speech"] .behaviour-card-title').textContent='Written reply';
      this.querySelector('#behaviour_chip_speech span').textContent='Text';
      this.querySelector('.behaviour-mini-grid')?.remove();
    }
  }
  text(id,value){const node=this.querySelector('#'+id);if(node)node.textContent=value??'—';}
  details(plan,{preserveNonSpeech=false}={}){
    if(typeof plan?.speech==='string')this.text('speech_preview',plan.speech);
    if(preserveNonSpeech)return;
    const nv=plan?.nonVerbal??{},motion=plan?.motion??nv.motion??{},face=nv.facialExpression,gaze=nv.gaze;
    this.text('gesture_value',nv.gesture??'NONE');this.text('gesture_hint',nv.gesture?'Planned digital movement':'No movement in this plan');
    this.text('face_value',typeof face==='string'?face:face?.type??face?.expression??'—');
    this.text('gaze_value',typeof gaze==='string'?gaze:gaze?.direction??'—');this.text('gaze_focus_value',gaze?.focus??'—');
    this.text('motion_value',motion.handSign??motion.effector??'—');
    for(const [id,value] of [['face_intensity',face?.intensity],['motion_energy',motion.energy],['motion_stillness',motion.stillness]]){
      const n=Math.round(Math.max(0,Math.min(1,Number(value)||0))*100);this.text(id+'_value',n+'%');
      const meter=this.querySelector('#'+id+'_meter');if(meter)meter.style.width=n+'%';
    }
    const display=plan?.display;
    this.text('display_value',display==null?'No display content':this.hasAttribute('participant')
      ?typeof display==='string'?display:display.text??display.summary??display.title??'Additional digital output'
      :JSON.stringify(display,null,2));
  }
  receive(plan,options={}){this.details(plan,options);globalThis.ValerianEmbodiment?.receive(plan,options);}
}
customElements.define('valerian-camera-preview',CameraPreview);
customElements.define('valerian-text-conversation',TextConversation);
customElements.define('valerian-behaviour-board',BehaviourBoard);
