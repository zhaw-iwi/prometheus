import assert from 'node:assert/strict';

export const levels=['L1','L2','L3'];
export const finite=Number.isFinite;
export function mean(values){
  const v=values.filter(finite);
  return v.length?v.reduce((sum,x)=>sum+x,0)/v.length:null;
}
export function quantile(sorted,p){
  if(!sorted.length)return null;
  const i=p*(sorted.length-1),low=Math.floor(i);
  return sorted[low]+(sorted[Math.ceil(i)]-sorted[low])*(i-low);
}
export function describe(values){
  const s=values.filter(finite).sort((a,b)=>a-b);
  return {n:s.length,missing:values.length-s.length,mean:mean(s),q1:quantile(s,.25),median:quantile(s,.5),
    q3:quantile(s,.75),min:s[0]??null,max:s.at(-1)??null};
}

// Sum binomial probabilities in log space. Tail inversion gives Clopper-Pearson limits.
export function upperTail(n,k,p){
  assert.ok(Number.isInteger(n)&&n>=0&&Number.isInteger(k)&&p>=0&&p<=1);
  if(k<=0)return 1;
  if(k>n||p===0)return 0;
  if(p===1)return 1;
  const yes=Math.log(p),no=Math.log1p(-p);
  let choose=0,total=0;
  for(let i=0;i<=n;i++){
    if(i>=k)total+=Math.exp(choose+i*yes+(n-i)*no);
    choose+=Math.log(n-i)-Math.log(i+1);
  }
  return Math.min(1,total);
}
function inverse(n,k,target){
  let a=0,b=1;
  for(let i=0;i<60;i++){
    const mid=(a+b)/2;
    if(upperTail(n,k,mid)<target)a=mid;else b=mid;
  }
  return (a+b)/2;
}
export function binomial(n,k,floor=.80){
  assert.ok(k>=0&&k<=n);
  return {n,k,rate:n?k/n:null,oneSided:n?upperTail(n,k,floor):null,
    exact95:n?[k===0?0:inverse(n,k,.025),k===n?1:inverse(n,k+1,.975)]:null};
}
export function h1(cells){
  const byLevel=Object.fromEntries(levels.map(l=>[l,binomial(cells[l].eligible,cells[l].DEMONSTRATED)]));
  const values=Object.values(byLevel).map(x=>x.oneSided);
  const globalP=values.every(finite)?Math.max(...values):null;
  return {floor:.8,alpha:.05,byLevel,globalP,reject:globalP!==null&&globalP<=.05};
}
export function sensitivity(n,rate){
  let k=0;
  while(k<=n&&upperTail(n,k,.8)>.05)k++;
  const power=upperTail(n,k,rate);
  return {n,rate,threshold:k>n?null:k,power,jointPower:power**3};
}
export function random(seed){
  let state=seed>>>0;
  return ()=>{state=(Math.imul(1664525,state)+1013904223)>>>0;return state/4294967296;};
}
const difference=(a,b)=>finite(a)&&finite(b)?a-b:null;
function estimates(people){
  const groups=Object.fromEntries(levels.map(l=>[l,people.filter(p=>p.level===l)]));
  const result={};
  for(const [level,rows] of Object.entries({...groups,overall:people})){
    for(const [name,key,offset] of [['H3','change',0],['H4_P','usefulness',4],['H4_I','reuse',4]]){
      const items=rows.map(p=>p[key]).filter(finite);
      result[name+'_'+level]={estimate:difference(mean(items),offset),n:items.length};
    }
  }
  for(const [a,b] of [['L3','L1'],['L2','L1'],['L3','L2']]){
    const x=groups[a].map(p=>p.messages).filter(finite),y=groups[b].map(p=>p.messages).filter(finite);
    result['H2_'+a+'_'+b]={estimate:difference(mean(x),mean(y)),n:[x.length,y.length]};
    const rate=group=>mean(group.map(p=>p.outcome==='DEMONSTRATED'?100:0));
    result['percentagePoints_'+a+'_'+b]={estimate:difference(rate(groups[a]),rate(groups[b])),n:[groups[a].length,groups[b].length]};
  }
  return result;
}
export function bootstrap(people,seed=20271223,replicates=10000){
  const draw=random(seed),groups=levels.map(l=>people.filter(p=>p.level===l));
  const observed=estimates(people),samples=Object.fromEntries(Object.keys(observed).map(k=>[k,[]]));
  for(let i=0;i<replicates;i++){
    const resampled=groups.flatMap(group=>group.map(()=>group[Math.floor(draw()*group.length)]));
    for(const [k,v] of Object.entries(estimates(resampled)))if(finite(v.estimate))samples[k].push(v.estimate);
  }
  for(const [key,stat] of Object.entries(observed)){
    const s=samples[key].sort((a,b)=>a-b);
    stat.validReplicates=s.length;
    stat.percentile95=s.length?[quantile(s,.025),quantile(s,.975)]:null;
    stat.sparse=[stat.n].flat().some(n=>n<5)||s.length<replicates;
    stat.degenerate=s.length>0&&s[0]===s.at(-1);
  }
  return {seed,replicates,contrasts:observed};
}
const variance=values=>{
  const m=mean(values);
  return values.length>1?values.reduce((sum,x)=>sum+(x-m)**2,0)/(values.length-1):null;
};
export function reliability(matrix){
  const complete=matrix.filter(row=>row.every(finite));
  const n=complete.length;
  if(n<2)return {n,alpha:null,correlations:[]};
  const columns=complete[0].map((_,i)=>complete.map(row=>row[i])),k=columns.length;
  const total=variance(complete.map(row=>row.reduce((a,b)=>a+b,0)));
  const correlations=columns.map(x=>columns.map(y=>{
    const scale=Math.sqrt(variance(x)*variance(y));
    if(!scale)return null;
    const a=mean(x),b=mean(y);
    return x.reduce((sum,v,i)=>sum+(v-a)*(y[i]-b),0)/((n-1)*scale);
  }));
  return {n,alpha:total&&k>2?k/(k-1)*(1-columns.reduce((a,col)=>a+variance(col),0)/total):null,correlations};
}
export function agreement(pairs){
  const n=pairs.length,counts={};
  for(const pair of pairs)counts[JSON.stringify(pair)]=(counts[JSON.stringify(pair)]??0)+1;
  if(!n)return {n,counts,raw:null,kappa:null};
  const raw=pairs.filter(([a,b])=>a===b).length/n;
  let chance=0;
  for(const label of new Set(pairs.flat()))chance+=pairs.filter(([a])=>a===label).length*pairs.filter(([,b])=>b===label).length/(n*n);
  return {n,counts,raw,kappa:chance===1?null:(raw-chance)/(1-chance)};
}
