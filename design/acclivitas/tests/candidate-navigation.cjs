'use strict';
const {test}=require('node:test');
const assert=require('node:assert/strict');
const fs=require('node:fs'),path=require('node:path'),vm=require('node:vm');
const modulePath=path.resolve(__dirname,'../previews/tres-direcoes/candidate-navigation.js');
const N=require(modulePath);
const REPO=process.env.ACCLIVITAS_REPO||path.resolve(__dirname,'../../..');
const E=require(path.join(REPO,'design/acclivitas/previews/tres-direcoes/learning-evidence.js'));
const clone=x=>JSON.parse(JSON.stringify(x));
function freeze(x){if(x&&typeof x==='object'){Object.values(x).forEach(freeze);Object.freeze(x);}return x;}
function task(id,modality='WRITING'){
 return {id,familyId:'contact',objectiveIds:['name'],knowledgeUsedIds:['name-input'],assessedKnowledgeIds:[modality==='WRITING'?'own-name':'name-question'],
  format:modality==='WRITING'?'SHORT':'CHOICE',stage:'APPLICATION',mode:'APPLICATION',plannedModality:modality,effectiveModality:modality};
}
function spec(){return {unitId:'sample-unit',language:'en',candidateVersion:'v1',contentHash:'a'.repeat(64),
 sequence:['teach','example','read-before','write'],contentIds:['teach','example'],
 tasks:[{...task('read-before','READING'),familyId:'earlier'},task('read','READING'),task('write')],
 groups:[{id:'contact-route',taskIds:['read','write'],defaultTaskId:'write'}],
 optionalPracticeIds:[],supportRoutes:[],synthesisEntry:{synthesisId:'summary',afterTaskId:'write',explicitActionRequired:true,autoSubmit:false,modelOnlyAfterReflection:true}};}
function context(p,extra={}){return {profile:'preview:competency:'+p.language,courseId:p.unitId,language:p.language,level:'A1',courseVersion:p.candidateVersion,contentHash:p.contentHash,policyVersion:'competency-preview-1',...extra};}
const empty=()=>({opportunities:[],exposureEvents:[]});
function state(p,extra={}){return {runId:'run-1',scope:context(p),routeSelections:{},records:empty(),...extra};}
function journal(p,runId='run-1',scope=context(p)){
 const store=E.createStore({storage:null,now:()=>100});let n=0;
 const id=()=>`fixture-${++n}`;
 return {store,
  offer(taskId){const t=p.tasks.find(t=>t.id===taskId),key=runId+':'+taskId;
   return store.offer(id(),{...scope,opportunityId:key,attemptId:key,itemId:taskId,familyId:t.familyId,objectiveIds:t.objectiveIds,
    format:t.format,plannedModality:t.plannedModality,effectiveModality:t.effectiveModality,mode:t.mode,historyKnown:false,mayClaimNewIndependent:false}).value.key;},
  present:key=>store.transition(id(),key,'PRESENTED'),
  draft:(key,draft)=>store.saveDraft(id(),key,draft),
  submit(key){const o=store.get(key);return store.submit(id(),key,{response:o.draft,evaluation:{origin:'UNASSESSED',decision:'NOT_ASSESSED',objectiveIds:[]}});},
  expose(key,familyId='contact'){return store.authorizeExposure(id(),{context:scope,opportunityKey:key,familyId,contentId:'fixture-exposure',intent:key?'SUPPORT':'TEACHING',effect:'SOLUTION',level:key?4:0});},
  records:()=>({opportunities:store.list(),exposureEvents:store.snapshot().events.filter(e=>e.type==='EXPOSURE')})};
}
function realSpecs(){
 const dir=path.join(REPO,'design/acclivitas/content/competency-pilot'),ctx={};
 vm.runInNewContext(fs.readFileSync(path.join(REPO,'design/acclivitas/previews/tres-direcoes/competency-catalog.js'),'utf8'),ctx);
 return fs.readdirSync(dir).filter(n=>n.endsWith('.json')).sort().map(file=>{
  const d=JSON.parse(fs.readFileSync(path.join(dir,file))),c=ctx.AcclivitasCompetencyCatalog[d.language];
  return {unitId:c.unitId,language:c.language,candidateVersion:c.candidateVersion,contentHash:c.contentHash,
   sequence:Array.from(c.sequence),contentIds:Object.keys(c.contents),tasks:Object.values(c.tasks).map(t=>clone(t.initial)),
   groups:clone(c.alternativeRouteGroups||d.delivery.alternativeRouteGroups||[]),optionalPracticeIds:Array.from(c.optionalPracticeIds),
   supportRoutes:clone(c.routes),synthesisEntry:clone(c.synthesisEntry)};
 });
}

test('a group slot requires an explicit operation choice and exposes no question or response payload',()=>{
 const s=spec();s.tasks[2].authorOnly={text:'PRIVATE_MARKER'};s.tasks[2].response={text:'PRIVATE_MARKER'};
 const p=N.compile(freeze(s)),at=N.stepAt(p,state(p),3);
 assert.equal(at.kind,'CHOICE_REQUIRED');assert.equal(at.canOffer,false);assert.equal(at.canExpose,false);
 assert.deepEqual(at.choices.map(t=>t.id),['read','write']);assert.equal(JSON.stringify(at).includes('PRIVATE_MARKER'),false);
 assert.equal(JSON.stringify(p).includes('PRIVATE_MARKER'),false);
});
test('choosing substitutes only the group slot and preserves modality and assessment scope',()=>{
 const p=N.compile(spec()),s=freeze(state(p)),before=JSON.stringify(s),chosen=N.choose(p,s,'contact-route','read');
 assert.equal(chosen.ok,true);assert.deepEqual(chosen.routeSelections,{'contact-route':'read'});
 const next={...s,routeSelections:chosen.routeSelections};
 assert.deepEqual(N.resolveSequence(p,next).sequence,['teach','example','read-before','read']);
 const step=N.stepAt(p,next,3);assert.equal(step.kind,'TASK');assert.equal(step.canOffer,true);
 assert.equal(step.task.effectiveModality,'READING');assert.deepEqual(step.task.assessedKnowledgeIds,['name-question']);
 assert.equal(JSON.stringify(s),before);assert.equal(N.stepAt(p,s,0).kind,'CONTENT');
});
test('the seven real catalogs validate and all six alternative groups preserve the authored slots',()=>{
 const specs=realSpecs();assert.equal(specs.length,7);let groups=0;
 for(const raw of specs){const p=N.compile(freeze(raw));groups+=p.groups.length;
  for(const group of p.groups){const s=state(p),unresolved=N.resolveSequence(p,s).sequence;
   assert.equal(unresolved[group.slotIndex],null);
   for(const taskId of group.taskIds){const selected=N.choose(p,s,group.id,taskId),next={...s,routeSelections:selected.routeSelections};
    const resolved=N.resolveSequence(p,next).sequence;assert.equal(resolved.length,p.sequence.length);
    for(let i=0;i<resolved.length;i++)if(i===group.slotIndex)assert.equal(resolved[i],taskId);else if(!p.groups.some(g=>g.slotIndex===i))assert.equal(resolved[i],p.sequence[i]);
    const t=p.tasks.find(t=>t.id===taskId);assert.deepEqual(N.stepAt(p,next,group.slotIndex).task,t);
   }
  }
 }
 assert.equal(groups,6);
});
test('invalid group references, collisions and family mismatches are rejected',()=>{
 const cases=[
  ['DEFAULT_NOT_IN_GROUP',s=>{s.groups[0].defaultTaskId='read-before';}],
  ['DEFAULT_SLOT_REQUIRED',s=>{s.sequence=s.sequence.filter(x=>x!=='write');s.synthesisEntry.afterTaskId='read-before';}],
  ['MULTIPLE_GROUP_MEMBERS_IN_SEQUENCE',s=>{s.sequence.splice(3,0,'read');}],
  ['UNKNOWN_GROUP_TASK',s=>{s.groups[0].taskIds.push('absent');}],
  ['GROUP_FAMILY_MISMATCH',s=>{s.tasks[1].familyId='other';}],
  ['DUPLICATE_GROUP_ID',s=>{s.groups.push(clone(s.groups[0]));}],
  ['TASK_IN_MULTIPLE_GROUPS',s=>{s.groups.push({...clone(s.groups[0]),id:'other-route'});}],
  ['DUPLICATE_TASK_ID',s=>{s.tasks.push(clone(s.tasks[0]));}],
  ['DUPLICATE_SEQUENCE_ID',s=>{s.sequence.unshift('teach');}],
  ['UNKNOWN_SEQUENCE_ID',s=>{s.sequence[0]='absent';}]
 ];
 for(const [code,change] of cases){const s=spec();change(s);assert.throws(()=>N.compile(s),e=>e.code===code,code);}
});

test('an offer alone is not exposure and does not select the default',()=>{
 const p=N.compile(spec()),j=journal(p);j.offer('write');
 const s=state(p,{records:freeze(j.records())});
 assert.equal(N.inspect(p,s).groups[0].status,'UNSELECTED');
 assert.equal(N.stepAt(p,s,3).kind,'CHOICE_REQUIRED');assert.equal(N.choose(p,s,'contact-route','read').ok,true);
});
test('presentation or a draft locks the proven member without copying a response',()=>{
 for(const action of ['present','draft']){
  const p=N.compile(spec()),j=journal(p),key=j.offer('read');
  if(action==='present')j.present(key);else j.draft(key,{choiceIndex:0,choiceId:'opaque'});
  const records=freeze(j.records()),s=state(p,{records});
  const g=N.inspect(p,s).groups[0];assert.equal(g.status,'LOCKED');assert.equal(g.selectedTaskId,'read');
  assert.equal(N.choose(p,s,'contact-route','write').reason,'ROUTE_LOCKED');
  assert.equal(N.choose(p,s,'contact-route','read').ok,true);
  assert.equal(JSON.stringify(g).includes('choiceIndex'),false);
 }
});
test('an authorized solution before presentation locks its current-run member',()=>{
 const p=N.compile(spec()),j=journal(p),key=j.offer('read');j.expose(key);
 const s=state(p,{records:j.records()}),g=N.inspect(p,s).groups[0];
 assert.equal(g.status,'LOCKED');assert.equal(g.selectedTaskId,'read');assert.equal(g.authorizedInRun,true);
 assert.equal(N.choose(p,s,'contact-route','write').ok,false);
});
test('two proven members or a selection contradicting the journal require reconciliation',()=>{
 const p=N.compile(spec()),j=journal(p);j.present(j.offer('read'));j.present(j.offer('write'));
 let s=state(p,{records:j.records()}),view=N.inspect(p,s);
 assert.equal(view.needsReconciliation,true);assert.equal(view.groups[0].status,'UNKNOWN');
 assert.equal(view.groups[0].selectedTaskId,null);assert.equal(N.stepAt(p,s,3).kind,'RECONCILIATION_REQUIRED');
 assert.equal(N.stepAt(p,s,3).canOffer,false);assert.equal(N.resolveSequence(p,s).sequence[3],null);
 assert.equal(N.choose(p,s,'contact-route','read').reason,'RECONCILIATION_REQUIRED');
 const one=journal(p);one.present(one.offer('read'));s=state(p,{records:one.records(),routeSelections:{'contact-route':'write'}});
 assert.equal(N.inspect(p,s).groups[0].status,'UNKNOWN');
});
test('foreign run/profile/version records cannot select or lock the current route',()=>{
 const p=N.compile(spec());
 for(const [run,scope] of [['other-run',context(p)],['run-1',context(p,{profile:'foreign'})],['run-1',context(p,{policyVersion:'foreign-policy'})],['run-1',context(p,{contentHash:'b'.repeat(64)})]]){
  const j=journal(p,run,scope);j.present(j.offer('write'));j.expose(j.store.list()[0].key);
  const s=state(p,{records:j.records()});assert.equal(N.inspect(p,s).groups[0].locked,false);assert.equal(N.choose(p,s,'contact-route','read').ok,true);
 }
});
test('context-only exposure cannot be attributed to this run or invent a chosen member',()=>{
 const p=N.compile(spec()),j=journal(p);j.expose(null);
 const s=state(p,{records:j.records()}),g=N.inspect(p,s).groups[0];
 assert.equal(g.status,'UNSELECTED');assert.equal(g.familyExposureOutsideRun,true);assert.equal(g.selectedTaskId,null);
 assert.equal(N.stepAt(p,s,3).kind,'CHOICE_REQUIRED');
});
test('same-run authorization on another task locks an existing selection but cannot invent one',()=>{
 const p=N.compile(spec()),j=journal(p);const key=j.offer('read-before');j.expose(key);
 const s=state(p,{records:j.records()});assert.equal(N.inspect(p,s).groups[0].status,'UNKNOWN');
 const selected={...s,routeSelections:{'contact-route':'write'}};
 assert.equal(N.inspect(p,selected).groups[0].status,'LOCKED');assert.equal(N.choose(p,selected,'contact-route','read').ok,false);
});
test('missing or structurally corrupt records never allow an unresolved route to be offered',()=>{
 const p=N.compile(spec()),s=state(p,{records:null});
 assert.equal(N.inspect(p,s).groups[0].status,'UNKNOWN');assert.equal(N.stepAt(p,s,3).canOffer,false);
 const j=journal(p);j.present(j.offer('read'));const r=j.records();
 const duplicate={...r,opportunities:[...r.opportunities,...r.opportunities]};
 assert.throws(()=>N.inspect(p,state(p,{records:duplicate})),e=>e.code==='DUPLICATE_RECORD');
 for(const change of [r=>{r.opportunities[0].identity.familyId='wrong';},r=>{r.opportunities[0].key='wrong';},r=>{r.exposureEvents=[{type:'SUBMIT',data:{}}];}]){
  const broken=clone(r);change(broken);assert.throws(()=>N.stepAt(p,state(p,{records:broken}),3),e=>e.name==='NavigationError');
 }
});

test('synthesis is unlocked by an answered alternative at the final slot, never by cursor advancement',()=>{
 const p=N.compile(spec()),j=journal(p),key=j.offer('read');
 assert.equal(N.synthesisGate(p,state(p)).canOpen,false);
 j.present(key);assert.equal(N.synthesisGate(p,state(p,{records:j.records()})).canOpen,false);
 j.draft(key,{choiceIndex:1,choiceId:'opaque'});j.submit(key);
 const gate=N.synthesisGate(p,state(p,{records:freeze(j.records())}));
 assert.equal(gate.canOpen,true);assert.equal(gate.afterTaskId,'read');assert.equal(gate.synthesisId,'summary');
 assert.equal(gate.explicitActionRequired,true);assert.equal(gate.autoSubmit,false);
 assert.equal(JSON.stringify(gate).includes('evaluation'),false);
});
test('each real final slot uses its chosen member for synthesis and preserves the initial journal',()=>{
 for(const raw of realSpecs()){
  const p=N.compile(raw),last=p.sequence.at(-1),group=p.groups.find(g=>g.slotIndex===p.sequence.length-1);
  for(const id of group?group.taskIds:[last]){
   const j=journal(p),key=j.offer(id);j.present(key);
   j.draft(key,p.tasks.find(t=>t.id===id).format==='CHOICE'?{choiceIndex:0,choiceId:'opaque'}:{text:'synthetic response'});j.submit(key);
   const records=freeze(j.records()),before=JSON.stringify(records),gate=N.synthesisGate(p,state(p,{records}));
   assert.equal(gate.canOpen,true,raw.language+':'+id);assert.equal(gate.afterTaskId,id);assert.equal(JSON.stringify(records),before);
  }
 }
});
function migrate(p,cursor,extra={}){return N.migrateV1(p,{cursor,scope:context(p),legacyScope:context(p),records:empty(),...extra});}
test('v1 migration preserves cursor identifiers and scope without guessing earlier exposures',()=>{
 const p=N.compile(spec()),cursor=freeze({schemaVersion:1,runId:'run-1',index:3,stage:'main',unknown:'PRIVATE_MARKER'});
 const before=JSON.stringify(cursor),r=migrate(p,cursor);
 assert.equal(r.status,'READY');assert.equal(r.navigation.main.runId,'run-1');assert.equal(r.navigation.main.index,3);
 assert.equal(r.navigation.main.stage,'main');assert.deepEqual(r.navigation.scope,context(p));
 assert.deepEqual(r.navigation.main.routeSelections,{});assert.equal(r.navigation.active.taskId,null);
 assert.equal(r.navigation.active.choiceRequired,true);assert.equal(JSON.stringify(r).includes('PRIVATE_MARKER'),false);
 assert.equal(JSON.stringify(cursor),before);
 const advanced=migrate(p,{...cursor,index:4,stage:'done'});
 assert.equal(advanced.status,'UNKNOWN');assert.deepEqual(advanced.navigation.main.routeSelections,{});
 assert.ok(advanced.issues.some(i=>i.code==='ADVANCED_SLOT_WITHOUT_RECORD'));
});
test('v1 migration infers only one proven member and does not use OFFER or a new cursor default as proof',()=>{
 const p=N.compile(spec()),j=journal(p);j.present(j.offer('read'));
 const cursor={schemaVersion:1,runId:'run-1',index:4,stage:'done'};
 let r=migrate(p,cursor,{records:freeze(j.records())});assert.equal(r.status,'READY');assert.deepEqual(r.navigation.main.routeSelections,{'contact-route':'read'});
 const offered=journal(p);offered.offer('write');r=migrate(p,cursor,{records:offered.records()});assert.equal(r.status,'UNKNOWN');assert.deepEqual(r.navigation.main.routeSelections,{});
 j.present(j.offer('write'));r=migrate(p,cursor,{records:j.records()});assert.equal(r.status,'UNKNOWN');assert.deepEqual(r.navigation.main.routeSelections,{});
 assert.ok(r.issues.some(i=>i.code==='MULTIPLE_PROVEN_MEMBERS'));
});
test('all accepted legacy stages, including EN helper and JA/KO optional copies, preserve their destinations',()=>{
 const plans=realSpecs().map(N.compile),en=plans.find(p=>p.language==='en');
 for(const stage of ['main','synthesis','done']){
  const p=plans.find(p=>p.language==='ko'),cursor={schemaVersion:1,runId:'legacy',index:0,stage};
  const r=migrate(p,cursor);assert.equal(r.status,'READY');assert.equal(r.navigation.main.stage,stage);assert.equal(r.navigation.main.index,0);
  assert.equal(r.navigation.active.lane,stage==='synthesis'?'SYNTHESIS':'MAIN');
 }
 const route=en.supportRoutes[0],helper={schemaVersion:1,runId:'legacy',index:en.sequence.indexOf(route.originTaskId),stage:'helper'};
 // Prove the two earlier groups rather than infer them from the helper's advanced cursor.
 const j=journal(en,'legacy');for(const g of en.groups.filter(g=>g.slotIndex<helper.index))j.present(j.offer(g.defaultTaskId));
 const h=migrate(en,helper,{records:j.records()});assert.equal(h.status,'READY');assert.equal(h.navigation.active.taskId,route.helperTaskId);assert.equal(h.navigation.main.stage,'helper');
 for(const language of ['ja','ko']){const p=plans.find(p=>p.language===language),cursor={schemaVersion:1,runId:'legacy',index:0,stage:'optional',optionalTaskId:p.optionalPracticeIds[0]};
  const r=migrate(p,freeze(cursor));assert.equal(r.status,'READY');assert.equal(r.navigation.main.optionalTaskId,cursor.optionalTaskId);assert.equal(r.navigation.active.taskId,cursor.optionalTaskId);
  const main=migrate(p,{...cursor,stage:'main'});assert.equal(main.navigation.main.optionalTaskId,cursor.optionalTaskId);
 }
});
test('corrupt, future or cross-scope cursors are invalid and produce no replacement state',()=>{
 const p=N.compile(spec()),good={schemaVersion:1,runId:'legacy',index:0,stage:'main'};
 const cursors=[null,{}, {...good,schemaVersion:2},{...good,index:-1},{...good,index:1.5},{...good,index:5},{...good,stage:'review'},
  {...good,runId:'x:y'},{...good,stage:'helper'},{...good,stage:'optional',optionalTaskId:'missing'}];
 for(const cursor of cursors){const before=JSON.stringify(cursor),r=migrate(p,cursor);assert.equal(r.status,'INVALID');assert.equal(r.navigation,null);assert.equal(JSON.stringify(cursor),before);}
 for(const extra of [{legacyScope:undefined},{legacyScope:context(p,{profile:'another'})},{legacyScope:context(p,{policyVersion:'another'})},
  {scope:context(p,{language:'fr'})}]){const r=migrate(p,good,extra);assert.equal(r.status,'INVALID');assert.equal(r.navigation,null);}
});

test('a current-run record with an inconsistent item identity is not silently ignored',()=>{
 const p=N.compile(spec()),j=journal(p);j.present(j.offer('write'));const r=j.records();r.opportunities[0].identity.itemId='read';
 assert.throws(()=>N.inspect(p,state(p,{records:r})),e=>e.code==='RECORD_IDENTITY_MISMATCH');
});
test('completed synthesis records and their extra exposures do not break navigation on reopening',()=>{
 const p=N.compile(spec()),j=journal(p),key=j.offer('write');j.present(key);j.draft(key,{text:'synthetic'});j.submit(key);
 const opportunityId='run-1:summary',owner=j.store.offer('summary-offer',{...context(p),opportunityId,attemptId:opportunityId,
  itemId:'summary',familyId:'whole-contact',objectiveIds:['name'],format:'OPEN',plannedModality:'WRITING',effectiveModality:'WRITING',mode:'GUIDED'}).value.key;
 j.store.transition('summary-present',owner,'PRESENTED');j.store.saveDraft('summary-draft',owner,{text:'synthetic reflection'});
 j.store.submit('summary-submit',owner,{response:{text:'synthetic reflection'},evaluation:{origin:'UNASSESSED',decision:'NOT_ASSESSED',objectiveIds:[]}});
 j.expose(owner);
 const s=state(p,{records:freeze(j.records())});assert.equal(N.inspect(p,s).groups[0].selectedTaskId,'write');
 assert.equal(N.synthesisGate(p,s).canOpen,true);assert.equal(migrate(p,{schemaVersion:1,runId:'run-1',index:4,stage:'done'},{records:s.records}).status,'READY');
});
test('invalid exposure combinations, missing owners and mismatched levels fail closed',()=>{
 const p=N.compile(spec()),j=journal(p),key=j.offer('read');j.expose(key);
 for(const mutate of [d=>{d.effect='NONE';d.level=4;},d=>{d.intent='STIMULUS';},d=>{d.level=9;},d=>{d.opportunityKey=null;}]){
  const records=clone(j.records());mutate(records.exposureEvents[0].data);
  assert.throws(()=>N.stepAt(p,state(p,{records}),3),e=>e.name==='NavigationError');
 }
 const records=j.records();records.opportunities=[];assert.throws(()=>N.inspect(p,state(p,{records})),e=>e.code==='MISSING_EXPOSURE_OWNER');
});
test('an unknown earlier group prevents synthesis admission even if the final slot has an initial answer',()=>{
 const p=N.compile(realSpecs().find(s=>s.language==='en')),j=journal(p),last=p.sequence.at(-1);
 j.present(j.offer(last));j.draft(j.store.list()[0].key,{text:'synthetic'});j.submit(j.store.list()[0].key);
 const first=p.groups[0];for(const id of first.taskIds)j.present(j.offer(id));
 const gate=N.synthesisGate(p,state(p,{records:j.records()}));assert.equal(gate.canOpen,false);assert.equal(gate.status,'UNKNOWN');
});
test('the allowlist does not touch foreign payload fields and frozen inputs remain byte-for-byte equal',()=>{
 const raw=spec();Object.defineProperty(raw.tasks[2],'authorOnly',{get(){throw Error('payload read');}});
 const p=N.compile(raw),j=journal(p);j.present(j.offer('write'));const records=j.records();
 Object.defineProperty(records.opportunities[0],'response',{get(){throw Error('response read');}});
 const s=freeze(state(p,{records})),before=JSON.stringify(s),result=N.stepAt(p,s,3);
 assert.equal(result.task.id,'write');assert.equal(JSON.stringify(s),before);assert.equal(Object.isFrozen(result),true);
 assert.deepEqual(Object.keys(result.task).sort(),['id','familyId','objectiveIds','knowledgeUsedIds','assessedKnowledgeIds','format','stage','mode','plannedModality','effectiveModality'].sort());
});
test('UMD and CommonJS perform no DOM, storage, clock, crypto or network access',()=>{
 const source=fs.readFileSync(modulePath,'utf8');
 const sandbox={};for(const key of ['document','localStorage','Date','fetch','XMLHttpRequest','crypto','performance','require'])Object.defineProperty(sandbox,key,{get(){throw Error('forbidden: '+key);}});
 vm.runInNewContext(source,sandbox);const api=sandbox.AcclivitasCandidateNavigation,p=api.compile(spec()),s=state(p);
 assert.equal(api.stepAt(p,s,3).kind,'CHOICE_REQUIRED');assert.equal(api.choose(p,s,'contact-route','read').ok,true);
 assert.equal(api.migrateV1(p,{cursor:{schemaVersion:1,runId:'run-1',index:0,stage:'main'},scope:context(p),legacyScope:context(p),records:empty()}).status,'READY');
 assert.equal(api.synthesisGate(p,s).canOpen,false);
 const common={module:{exports:{}}};vm.runInNewContext(source,common);assert.deepEqual(Object.keys(common.module.exports).sort(),Object.keys(N).sort());
});

test('null lists, malformed synthesis policy, stage mismatches and payload-like metadata fail validation',()=>{
 const invalid=[
  s=>{s.groups=null;},s=>{s.optionalPracticeIds=null;},s=>{s.supportRoutes=null;},s=>{s.contentIds=null;},
  s=>{s.synthesisEntry.autoSubmit=true;},s=>{s.synthesisEntry.afterTaskId='read-before';},
  s=>{s.tasks[1].mode='REVIEW';},s=>{s.groups[0].taskIds=['write'];},s=>{s.groups[0].taskIds=['write','write'];},
  s=>{s.contentIds.push('write');},s=>{s.contentHash='not-a-hash';},s=>{s.tasks[0].objectiveIds=[];},
  s=>{s.sequence=[];},s=>{s.optionalPracticeIds=['absent'];}
 ];
 for(const mutate of invalid){const s=spec();mutate(s);assert.throws(()=>N.compile(s),e=>e.name==='NavigationError');}
});
test('impossible initial flags are rejected instead of unlocking synthesis from a corrupt record',()=>{
 const p=N.compile(spec()),j=journal(p),key=j.offer('write');j.present(key);j.draft(key,{text:'synthetic'});j.submit(key);
 for(const change of [r=>{r.presented=false;},r=>{r.omitted=true;}]){
  const records=j.records();change(records.opportunities[0]);
  assert.throws(()=>N.synthesisGate(p,state(p,{records})),e=>e.code==='CONTRADICTORY_RECORD_FLAGS');
 }
});
test('inherited selection names are ignored and own prototype-like group IDs are safe',()=>{
 const p=N.compile(spec()),s=state(p,{routeSelections:Object.create({'contact-route':'write'})});
 assert.equal(N.stepAt(p,s,3).kind,'CHOICE_REQUIRED');
 const raw=spec();raw.groups[0].id='__proto__';const q=N.compile(raw),choice=N.choose(q,state(q),'__proto__','read');
 assert.equal(Object.hasOwn(choice.routeSelections,'__proto__'),true);assert.equal(choice.routeSelections.__proto__,'read');
 assert.equal(N.stepAt(q,state(q,{routeSelections:choice.routeSelections}),3).task.id,'read');
 assert.equal(Object.prototype.hasOwnProperty.call({},'contact-route'),false);
});
test('a finalized omission stays tied to its member and unavailable records do not erase prior presentation',()=>{
 const p=N.compile(spec()),j=journal(p),key=j.offer('write');j.store.transition('omit',key,'OMITTED');
 assert.equal(N.choose(p,state(p,{records:j.records()}),'contact-route','read').reason,'ROUTE_LOCKED');
 const paused=journal(p),other=paused.offer('read');paused.present(other);paused.store.transition('unavailable',other,'UNAVAILABLE');
 assert.equal(N.inspect(p,state(p,{records:paused.records()})).groups[0].selectedTaskId,'read');
});
test('all seven catalogs consume the official navigation projection without source-dependent task payloads',()=>{
 const ctx={};vm.runInNewContext(fs.readFileSync(path.join(REPO,'design/acclivitas/previews/tres-direcoes/competency-catalog.js'),'utf8'),ctx);
 let groups=0;
 for(const c of Object.values(ctx.AcclivitasCompetencyCatalog)){
  assert.equal(c.navigationContractVersion,1);assert.ok(Array.isArray(c.alternativeRouteGroups));groups+=c.alternativeRouteGroups.length;
  const p=N.compile({unitId:c.unitId,language:c.language,candidateVersion:c.candidateVersion,contentHash:c.contentHash,
   sequence:Array.from(c.sequence),contentIds:Object.keys(c.contents),tasks:Object.values(c.tasks).map(t=>clone(t.initial)),
   groups:clone(c.alternativeRouteGroups),optionalPracticeIds:Array.from(c.optionalPracticeIds),supportRoutes:clone(c.routes),synthesisEntry:clone(c.synthesisEntry)});
  assert.equal(p.sequence.length,c.sequence.length);assert.equal(JSON.stringify(p).includes('solutionText'),false);
 }
 assert.equal(groups,6);
});

test('returning metadata does not freeze or alias a supplied plan object or its arrays',()=>{
 const p=clone(N.compile(spec())),s=state(p,{routeSelections:{'contact-route':'write'}}),before=JSON.stringify(p);
 const step=N.stepAt(p,s,3);assert.equal(Object.isFrozen(p.tasks[2]),false);assert.equal(Object.isFrozen(p.tasks[2].assessedKnowledgeIds),false);
 assert.notEqual(step.task,p.tasks[2]);assert.notEqual(step.task.assessedKnowledgeIds,p.tasks[2].assessedKnowledgeIds);
 const choice=N.stepAt(p,state(p),3);assert.notEqual(choice.choices[0],p.tasks[1]);assert.equal(Object.isFrozen(p.tasks[1]),false);
 assert.equal(JSON.stringify(p),before);
});
