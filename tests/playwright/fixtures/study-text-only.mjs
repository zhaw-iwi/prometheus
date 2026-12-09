import {test as base,expect} from './offline-ui-assets.mjs';

// Shared by participant and arena journeys. Reloads retain the host-side violation list.
export const test=base.extend({
  textBoundary:[async({page},use)=>{
    const violations=[];
    await page.exposeBinding('__studyAudioViolation',(_source,value)=>violations.push(value));
    await page.addInitScript(()=>{
      localStorage.setItem('valerian.mode','GPT_LIVE');localStorage.setItem('valerian.behaviourView','details');
      const forbidden=name=>function(){void window.__studyAudioViolation(name);throw Error('Study audio boundary: '+name);};
      for(const name of ['Audio','AudioContext','webkitAudioContext','RTCPeerConnection','MediaRecorder','SpeechRecognition','webkitSpeechRecognition','SpeechSynthesisUtterance'])
        Object.defineProperty(window,name,{configurable:true,value:forbidden(name)});
      if(window.speechSynthesis)window.speechSynthesis.speak=forbidden('speechSynthesis.speak');
      if(navigator.mediaDevices){const original=navigator.mediaDevices.getUserMedia.bind(navigator.mediaDevices);
        navigator.mediaDevices.getUserMedia=constraints=>{if(constraints.audio)throw forbidden('microphone')();return original(constraints);};}
    });
    page.on('request',r=>{if(/\/(?:live|realtime|transcription|speech)(?:\/|\?|$)|\/v1\/audio\//i.test(r.url()))violations.push(r.url());});
    page.on('websocket',socket=>violations.push('WebSocket: '+socket.url()));
    await use();expect(violations,'No audio, microphone, transcription, speech synthesis or realtime route').toEqual([]);
  },{auto:true}]
});
export {expect};
