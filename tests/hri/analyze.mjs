import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import {pathToFileURL} from 'node:url';
import {families,fingerprint} from './research.mjs';
import {codingSet,codeFamilies} from './coding.mjs';
import {person,paperTables} from './paper.mjs';
import {bootstrap,h1,levels,sensitivity} from './statistics.mjs';

export function summarize(dataset,coding=null,{seed=20271223,replicates=10000}={}){
  const flow=families(dataset),datasetSha256=fingerprint(dataset);
  const codes=codeFamilies(flow,dataset.mode,datasetSha256,coding);
  const people=flow.filter(f=>!f.excluded).map(f=>person(f,codes.get(f.selected.session.id)));
  const byLevel=Object.fromEntries(levels.map(l=>[l,paperTables(l,flow,people)]));
  const primary=Object.fromEntries(levels.map(l=>[l,byLevel[l].primary]));
  return {schema:'hri-analysis-v4',access:'RESTRICTED',mode:dataset.mode,datasetSha256,
    codingSha256:coding?fingerprint(coding):null,participants:flow.length,attempts:dataset.attempts.length,
    attemptStages:dataset.counts.attemptStages,levels:byLevel,people,coding:codes.reliability,
    benchmark:h1(primary),designSensitivity:[30,50].flatMap(n=>[.90,.95].map(p=>sensitivity(n,p))),
    secondary:bootstrap(people,seed,replicates)};
}

function flowChart(report){
  const lines=['# Restricted study flow by original assignment','','Counts show milestones reached. Early exits can skip steps.','','```mermaid','flowchart LR'];
  for(const level of levels){
    const flow=report.levels[level].flow;
    lines.push('  subgraph '+level);
    for(const step of ['invited','consented','eligible','briefed','starters','proposed','accepted','rehearsed','finished','postLocked','queued','viewed'])
      lines.push('    '+level+step+'["'+step+' '+flow[step]+'"]');
    lines.push('  end');
  }
  return [...lines,'```',''].join('\n');
}
if(process.argv[1]&&import.meta.url===pathToFileURL(process.argv[1]).href){
  const [input,output,extra,...rest]=process.argv.slice(2);
  assert.ok(input&&!rest.length,'Usage: node tests/hri/analyze.mjs <dataset.json> [analysis.json [bundle.json] | --sheets directory]');
  const read=async file=>JSON.parse(await fs.readFile(file,'utf8'));
  const write=(file,data)=>fs.writeFile(file,JSON.stringify(data,null,2)+'\n',{mode:0o600,flag:'wx'});
  const dataset=await read(input);
  if(output==='--sheets'){
    assert.ok(extra,'Choose a new restricted directory for coding sheets');
    const sheets=codingSet(families(dataset),dataset.mode,fingerprint(dataset));
    await fs.mkdir(extra,{mode:0o700});
    for(const [name,data] of Object.entries(sheets))await write(path.join(extra,name+'.json'),data);
  }else{
    const report=summarize(dataset,extra?await read(extra):null);
    const file=output??path.join(path.dirname(input),'analysis.json');
    await write(file,report);
    await fs.writeFile(file+'.flow.md',flowChart(report),{mode:0o600,flag:'wx'});
    console.log(JSON.stringify({schema:report.schema,access:report.access,datasetSha256:report.datasetSha256,codingSha256:report.codingSha256}));
  }
}
