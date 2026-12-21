'use strict';
const {test}=require('node:test'),assert=require('node:assert/strict');
const fs=require('node:fs'),vm=require('node:vm'),path=require('node:path');
const N=require('../previews/tres-direcoes/candidate-navigation.js'),E=require('../previews/tres-direcoes/learning-evidence.js');
const S=require('../previews/tres-direcoes/competency-navigation-state.js');
const ctx={};vm.runInNewContext(fs.readFileSync(path.join(__dirname,'../previews/tres-direcoes/competency-catalog.js'),'utf8'),ctx);
const data=JSON.parse(JSON.stringify(ctx.AcclivitasCompetencyCatalog.en));
const plan=N.compile({...data,contentIds:Object.keys(data.contents),tasks:Object.values(data.tasks).map(t=>t.initial),groups:data.alternativeRouteGroups,supportRoutes:data.routes});
const scope={profile:'preview:competency:en',courseId:data.unitId,language:'en',level:'A1',courseVersion:data.candidateVersion,contentHash:data.contentHash,policyVersion:'competency-preview-1'};
function fixture(){
 const values=new Map(),store=E.createStore({storage:null,now:()=>100});let n=0;
 const records=()=>({opportunities:store.list(),exposureEvents:store.snapshot().events.filter(e=>e.type==='EXPOSURE')});
 const storage={getItem:k=>values.get(k)??null,setItem:(k,v)=>values.set(k,v)};
 function offer(taskId,runId='review-run'){
  const t=plan.tasks.find(t=>t.id===taskId),id=runId+':'+taskId;
  return store.offer('offer-'+(++n),{...scope,opportunityId:id,attemptId:id,itemId:taskId,familyId:t.familyId,objectiveIds:t.objectiveIds,
   format:t.format,plannedModality:t.plannedModality,effectiveModality:t.effectiveModality,mode:t.mode,historyKnown:false,mayClaimNewIndependent:false}).value.key;
 }
 return {values,storage,store,records,offer,open:()=>S.create({plan,scope,storage,records,id:()=> 'review-run',legacyScope:scope})};
}
function selectedMain(s){const main=s.result().navigation.main,g=plan.groups[0];main.index=g.slotIndex;main.routeSelections={[g.id]:g.defaultTaskId};return main;}

test('R01: retry recovers a write committed before the verification read failed',()=>{
 const f=fixture(),s=f.open(),main=selectedMain(s),before=s.result();let armed=true,failNextRead=false;
 f.storage.setItem=(key,text)=>{f.values.set(key,text);if(armed)failNextRead=true;};
 f.storage.getItem=key=>{if(failNextRead){failNextRead=false;throw Error('transient-read');}return f.values.get(key)??null;};
 const first=s.write(main);assert.equal(first.saved,false);assert.equal(first.reason,'WRITE_FAILED');
 assert.equal(JSON.parse(f.values.get(before.key)).main.routeSelections[plan.groups[0].id],plan.groups[0].defaultTaskId);
 armed=false;const retry=s.write(main);
 assert.equal(retry.saved,true);assert.equal(retry.navigation.main.runId,before.navigation.main.runId);
 assert.equal(retry.navigation.main.routeSelections[plan.groups[0].id],plan.groups[0].defaultTaskId);
});

test('R02: write cannot replace the run identity of the current navigation',()=>{
 const f=fixture(),s=f.open(),before=s.result(),raw=f.values.get(before.key),main=before.navigation.main;
 main.runId='replacement-run';const result=s.write(main);
 assert.equal(result.saved,false);assert.equal(s.result().navigation.main.runId,'review-run');assert.equal(f.values.get(before.key),raw);
});

test('R03: persistence cannot bypass choose when a different task authorized this family in the same run',()=>{
 const f=fixture(),s=f.open(),main=selectedMain(s),g=plan.groups[0];assert.equal(s.write(main).saved,true);
 const owner=f.offer(plan.sequence.find(id=>plan.tasks.some(t=>t.id===id)&&!g.taskIds.includes(id)));
 f.store.authorizeExposure('cross-family-authorization',{context:scope,opportunityKey:owner,familyId:g.familyId,contentId:'synthetic-family-support',intent:'SUPPORT',effect:'FAMILY_SPECIFIC',level:2});
 const state={runId:main.runId,scope,routeSelections:main.routeSelections,records:f.records()};
 assert.equal(N.inspect(plan,state).groups[0].status,'LOCKED');
 const other=g.taskIds.find(id=>id!==g.defaultTaskId);assert.equal(N.choose(plan,state,g.id,other).reason,'ROUTE_LOCKED');
 const before=f.values.get(s.result().key);main.routeSelections[g.id]=other;const result=s.write(main);
 assert.equal(result.saved,false);assert.equal(f.values.get(s.result().key),before);
 assert.equal(s.result().navigation.main.routeSelections[g.id],g.defaultTaskId);
});

test('R04: malformed v2 routeSelections is not normalized into a new empty selection map',()=>{
 for(const value of [null,false,0,'']){
  const f=fixture(),s=f.open(),main=selectedMain(s);assert.equal(s.write(main).saved,true);
  const before=s.result(),nav=before.navigation;nav.main.routeSelections=value;
  const raw=JSON.stringify(nav);f.values.set(before.key,raw);const reopened=f.open().result();
  assert.equal(reopened.status,'INVALID');assert.equal(reopened.saved,false);assert.equal(f.values.get(before.key),raw);
 }
});

test('R05: returned and supplied cursor objects do not alias the retained navigation',()=>{
 const f=fixture(),s=f.open(),main=selectedMain(s),g=plan.groups[0];assert.equal(s.write(main).saved,true);
 const saved=s.result();main.routeSelections[g.id]=g.taskIds.find(id=>id!==g.defaultTaskId);main.index=0;
 saved.navigation.main.runId='external-mutation';saved.navigation.scope.profile='other';
 assert.equal(s.result().navigation.main.runId,'review-run');assert.equal(s.result().navigation.main.index,g.slotIndex);
 assert.equal(s.result().navigation.main.routeSelections[g.id],g.defaultTaskId);assert.equal(s.result().navigation.scope.profile,scope.profile);
});

test('R06: genuine v2/legacy conflicts remain blocked and foreign bytes are preserved',()=>{
 for(const legacy of [false,true]){
  const f=fixture(),a=f.open(),b=f.open(),initial=a.result(),main=initial.navigation.main;main.index=1;
  if(legacy)f.values.set(initial.legacyKey,'external legacy');else b.write(main);
  const key=legacy?initial.legacyKey:initial.key,before=f.values.get(key);
  assert.equal(a.check(),false);assert.equal(a.write(main).saved,false);assert.equal(a.result().reason,'STORAGE_CHANGED');assert.equal(f.values.get(key),before);
 }
});

test('R07: contradictory proven members are UNKNOWN and do not rewrite the saved v2 or evidence',()=>{
 const f=fixture(),s=f.open(),main=selectedMain(s),g=plan.groups[0];assert.equal(s.write(main).saved,true);
 for(const taskId of g.taskIds)f.store.transition('present-'+taskId,f.offer(taskId),'PRESENTED');
 const before=f.values.get(s.result().key),journal=JSON.stringify(f.store.snapshot()),result=f.open().result();
 assert.equal(result.status,'UNKNOWN');assert.equal(result.saved,false);assert.equal(result.navigation.active.taskId,null);
 assert.equal(f.values.get(result.key),before);assert.equal(JSON.stringify(f.store.snapshot()),journal);
});

test('R08: quota failure before commit can retry without changing run or touching v1/journal',()=>{
 const f=fixture(),s=f.open(),before=s.result(),main=selectedMain(s),journal=JSON.stringify(f.store.snapshot()),set=f.storage.setItem;
 f.storage.setItem=()=>{throw Error('quota');};assert.equal(s.write(main).saved,false);assert.equal(f.values.get(before.legacyKey),undefined);
 f.storage.setItem=set;const result=s.write(main);assert.equal(result.saved,true);assert.equal(result.navigation.main.runId,before.navigation.main.runId);
 assert.equal(JSON.stringify(f.store.snapshot()),journal);assert.equal(f.values.get(before.legacyKey),undefined);
});

test('R09: helper and optional stages preserve active.taskId when routeSelections satisfies an authorized family',()=>{
 const f=fixture(),s=f.open(),g0=plan.groups[0],g1=plan.groups[1];
 const m1=s.result().navigation.main;m1.routeSelections={[g0.id]:g0.defaultTaskId,[g1.id]:g1.defaultTaskId};
 assert.equal(s.write(m1).saved,true);
 f.store.transition('p-g0',f.offer(g0.defaultTaskId),'PRESENTED');
 const helperKey=f.offer('EN03-A');f.store.transition('p-en03',helperKey,'PRESENTED');
 f.store.authorizeExposure('exp-en04',{context:scope,opportunityKey:helperKey,familyId:g1.familyId,contentId:'syn-en04-hint',intent:'SUPPORT',effect:'FAMILY_SPECIFIC',level:2});
 const m2=s.result().navigation.main;m2.index=plan.sequence.indexOf('EN03-A');m2.stage='helper';
 const wr=s.write(m2);
 assert.equal(wr.status,'READY');assert.equal(wr.saved,true);assert.equal(wr.navigation.active.lane,'HELPER');assert.equal(wr.navigation.active.taskId,'EN03-R-negative');
 const reopened=f.open().result();
 assert.equal(reopened.status,'READY');assert.equal(reopened.navigation.active.lane,'HELPER');assert.equal(reopened.navigation.active.taskId,'EN03-R-negative');

 const frData=JSON.parse(JSON.stringify(ctx.AcclivitasCompetencyCatalog.fr));
 const frPlan=N.compile({...frData,contentIds:Object.keys(frData.contents),tasks:Object.values(frData.tasks).map(t=>t.initial),groups:frData.alternativeRouteGroups,optionalPracticeIds:frData.optionalPracticeIds,supportRoutes:frData.routes});
 const frScope={profile:'preview:competency:fr',courseId:frData.unitId,language:'fr',level:'A1',courseVersion:frData.candidateVersion,contentHash:frData.contentHash,policyVersion:'competency-preview-1'};
 const frValues=new Map(),frStore=E.createStore({storage:null,now:()=>100});
 const frRecords=()=>({opportunities:frStore.list(),exposureEvents:frStore.snapshot().events.filter(e=>e.type==='EXPOSURE')});
 const frStorage={getItem:k=>frValues.get(k)??null,setItem:(k,v)=>frValues.set(k,v)};
 const frOpen=()=>S.create({plan:frPlan,scope:frScope,storage:frStorage,records:frRecords,id:()=>'fr-run',legacyScope:frScope});
 const frS=frOpen(),frG=frPlan.groups[0],optId=frPlan.optionalPracticeIds[0];
 const fm1=frS.result().navigation.main;fm1.routeSelections={[frG.id]:frG.defaultTaskId};
 assert.equal(frS.write(fm1).saved,true);
 const frFirstTask=frPlan.tasks.find(t=>t.id===frPlan.sequence.find(id=>frPlan.tasks.some(x=>x.id===id)));
 const frKey=frStore.offer('fr-o',{...frScope,opportunityId:'fr-run:'+frFirstTask.id,attemptId:'fr-run:'+frFirstTask.id,itemId:frFirstTask.id,familyId:frFirstTask.familyId,objectiveIds:frFirstTask.objectiveIds,format:frFirstTask.format,plannedModality:frFirstTask.plannedModality,effectiveModality:frFirstTask.effectiveModality,mode:frFirstTask.mode,historyKnown:false,mayClaimNewIndependent:false}).value.key;
 frStore.transition('fr-p',frKey,'PRESENTED');
 frStore.authorizeExposure('fr-exp',{context:frScope,opportunityKey:frKey,familyId:frG.familyId,contentId:'syn-fr-hint',intent:'SUPPORT',effect:'FAMILY_SPECIFIC',level:2});
 const fm2=frS.result().navigation.main;fm2.stage='optional';fm2.optionalTaskId=optId;
 const frWr=frS.write(fm2);
 assert.equal(frWr.status,'READY');assert.equal(frWr.saved,true);assert.equal(frWr.navigation.active.lane,'OPTIONAL_PRACTICE');assert.equal(frWr.navigation.active.taskId,optId);
 const frRe=frOpen().result();
 assert.equal(frRe.status,'READY');assert.equal(frRe.navigation.active.lane,'OPTIONAL_PRACTICE');assert.equal(frRe.navigation.active.taskId,optId);
});

test('R10: rejected writes do not wedge READY state to UNKNOWN, while genuine journal contradiction updates status and clears active.taskId',()=>{
 const f=fixture(),s=f.open(),g0=plan.groups[0],before=s.result();
 const jumped=s.result().navigation.main;jumped.index=g0.slotIndex+1;
 const badJump=s.write(jumped);
 assert.equal(badJump.saved,false);assert.equal(badJump.status,'READY');
 const okStep=s.result().navigation.main;okStep.index=1;okStep.routeSelections={[g0.id]:g0.defaultTaskId};
 assert.equal(s.write(okStep).saved,true);
 const helperKey=f.offer('EN03-A');f.store.transition('p-en03',helperKey,'PRESENTED');
 f.store.authorizeExposure('exp-g0',{context:scope,opportunityKey:helperKey,familyId:g0.familyId,contentId:'syn-g0-hint',intent:'SUPPORT',effect:'FAMILY_SPECIFIC',level:2});
 const dropped=s.result().navigation.main;dropped.routeSelections={};
 const badDrop=s.write(dropped);
 assert.equal(badDrop.saved,false);assert.equal(badDrop.status,'READY');assert.equal(badDrop.reason,'ROUTE_LOCKED');
 assert.equal(s.result().navigation.main.routeSelections[g0.id],g0.defaultTaskId);
 for(const taskId of g0.taskIds)f.store.transition('present-'+taskId,f.offer(taskId),'PRESENTED');
 const taskIdx=plan.sequence.findIndex(id=>plan.tasks.some(t=>t.id===id));
 const mValid=s.result().navigation.main;mValid.index=taskIdx;
 const conflictWrite=s.write(mValid);
 assert.equal(conflictWrite.saved,false);assert.equal(conflictWrite.status,'UNKNOWN');assert.equal(conflictWrite.navigation.active.taskId,null);
});

test('R11: selection-record conflict returns UNKNOWN with null active.taskId and preserves saved v2 bytes',()=>{
 const f=fixture(),s=f.open(),g0=plan.groups[0],taskIdx=plan.sequence.findIndex(id=>plan.tasks.some(t=>t.id===id));
 const m=s.result().navigation.main;m.index=taskIdx;m.routeSelections={[g0.id]:g0.taskIds[0]};
 assert.equal(s.write(m).saved,true);
 const other=g0.taskIds.find(id=>id!==g0.taskIds[0]);
 f.store.transition('p-other',f.offer(other),'PRESENTED');
 const beforeRaw=f.values.get(s.result().key),reopened=f.open().result();
 assert.equal(reopened.status,'UNKNOWN');assert.equal(reopened.saved,false);assert.equal(reopened.navigation.active.taskId,null);assert.equal(reopened.navigation.active.choiceRequired,false);
 assert.equal(f.values.get(reopened.key),beforeRaw);
});

test('R12: initial create verification-read failure recovers cleanly on check without STORAGE_CHANGED',()=>{
 const f=fixture();let armed=true,failRead=false;
 f.storage.getItem=k=>{if(failRead){failRead=false;throw Error('transient-init-read');}return f.values.get(k)??null;};
 f.storage.setItem=(k,v)=>{f.values.set(k,v);if(armed)failRead=true;};
 const s=f.open(),first=s.result();
 assert.equal(first.status,'READY');assert.equal(first.saved,false);assert.equal(first.reason,'WRITE_FAILED');
 armed=false;assert.equal(s.check(),true);
 const after=s.result();assert.equal(after.saved,true);assert.equal(after.reason,null);assert.equal(after.navigation.main.runId,first.navigation.main.runId);
});
