// Four setup turns including a changed first version, one prompt per 36 seconds and a margin for finish and recovery.
// Interactive work stops before the earliest session deadline. Later time measures results only.
export function schedule(seconds,start,firstInteraction){
  const end=start+seconds*1000;
  const stop=Math.min(end,firstInteraction+28*60000);
  const prompts=[];
  for(let at=start;at<stop;at+=36000)prompts.push(at);
  if(!prompts.length||prompts.length+4>60)throw Error('Outside the study interaction budget');
  return {prompts,end,stop};
}
