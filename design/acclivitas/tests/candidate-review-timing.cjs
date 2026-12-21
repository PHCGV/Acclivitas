'use strict';
const {test}=require('node:test');
const assert=require('node:assert/strict');
const fs=require('node:fs'),vm=require('node:vm'),path=require('node:path');
const preview=path.resolve(__dirname,'../previews/tres-direcoes');
const E=require(path.join(preview,'learning-evidence.js'));
const T=require(path.join(preview,'candidate-review-timing.js'));
const ctx={};
vm.runInNewContext(fs.readFileSync(path.join(preview,'competency-catalog.js'),'utf8'),ctx);
const catalog=ctx.AcclivitasCompetencyCatalog.en;
const scope={profile:'timing-fixture',courseId:catalog.unitId,language:catalog.language,level:'A1',
 courseVersion:catalog.candidateVersion,contentHash:catalog.contentHash,policyVersion:'competency-preview-1'};
const task=catalog.tasks['EN01-V'].initial,day=86400000,epoch=1800000000000;
const keyFor=(id,run)=>JSON.stringify([...Object.values(scope),run+':'+id]);
function fixture(){
 let time=epoch,seq=0;
 const store=E.createStore({storage:null,now:()=>time});
 const at=delta=>{time=epoch+delta;};
 const command=()=>`event-${++seq}`;
 function offer(id,run,changes={}){
  const source=catalog.tasks[id].initial,opportunityId=run+':'+id;
  const result=store.offer(command(),{...scope,...changes,opportunityId,attemptId:opportunityId,
   itemId:id,objectiveIds:source.objectiveIds,familyId:source.familyId,format:source.format,
   plannedModality:source.plannedModality,effectiveModality:source.effectiveModality,mode:source.mode,
   historyKnown:false,mayClaimNewIndependent:false}).value;
  return result.key;
 }
 const present=key=>store.transition(command(),key,'PRESENTED');
 function submit(key){
  const t=catalog.tasks[store.get(key).identity.itemId].initial;
  const response=t.format==='CHOICE'?{choiceIndex:0,choiceId:t.optionIds[0]}:{text:'RESPOSTA_FICTICIA'};
  const id=command();
  store.submit(id,key,{response,evaluation:{origin:'UNASSESSED',decision:'NOT_ASSESSED',objectiveIds:[]}});
  return id;
 }
 function response(id,run,changes){const key=offer(id,run,changes);present(key);return submit(key);}
 function context(overrides={}){
  return {catalog,task,scope,opportunityKey:keyFor(task.id,'review-run'),events:store.snapshot().events,
   opportunities:store.list(),persisted:true,...overrides};
 }
 function exposure({confirmed=false,opportunityKey=null,intent='TEACHING',effect='FAMILY_SPECIFIC',level=0}={}){
  const receipt=store.authorizeExposure(command(),{context:scope,familyId:task.familyId,
   contentId:command(),opportunityKey,intent,effect,level});
  if(confirmed)store.confirmExposure(command(),receipt.value.id);
 }
 return {at,offer,present,submit,response,context,exposure};
}
test('six days and a late submit stay early after a later re-presentation',()=>{
 const f=fixture(),anchor=f.response('EN01-A','main-run'),timing=T.capture(f.context());
 assert.equal(timing.anchors[0].eventId,anchor);
 f.at(day*6);
 const key=f.offer(task.id,'review-run');
 f.present(key);
 f.at(day*7);f.present(key);
 f.at(day*8);f.submit(key);
 const [result]=T.measure(f.context({timing})).components;
 assert.deepEqual([result.state,result.elapsedToFirstPresentationMs,result.elapsedToSubmitMs],
  ['EARLY_PRACTICE_LOCAL',day*6,day*8]);
});
test('one millisecond before the requested delay stays early and the exact threshold is recorded locally',()=>{
 for(const [offset,state] of [[-1,'EARLY_PRACTICE_LOCAL'],[0,'RETURN_RECORDED_LOCAL']]){
  const f=fixture();f.response('EN01-A','main-run');
  const timing=T.capture(f.context());
  f.at(7*day+offset);
  f.present(f.offer(task.id,'review-run'));
  const summary=T.measure(f.context({timing}));
  assert.equal(summary.state,state);
  assert.equal(summary.timeBasis,'LOCAL_WALL_UNVERIFIED');
  assert.equal(summary.components[0].intermediateExposure.state,'UNKNOWN');
  assert.equal(summary.components[0].anchorEvaluationOrigin,'UNASSESSED');
  assert.equal(T.measure(f.context({timing,persisted:false})).state,'UNKNOWN');
 }
});
test('anchor snapshots cannot be reconstructed after offer or replaced with a foreign or later response',()=>{
 const f=fixture(),review=catalog.tasks['EN02-V'].initial,options={task:review,opportunityKey:keyFor(review.id,'review-run')};
 f.response('EN02-A-read','reading-run');
 f.response('EN02-A-write','foreign-run',{profile:'foreign-scope'});
 const timing=T.capture(f.context(options));
 assert.ok(timing.anchors.every(anchor=>anchor.eventId===null));
 const key=f.offer(review.id,'review-run');
 f.present(key);
 f.response('EN02-A-write','later-writing');
 assert.equal(T.capture(f.context(options)),null);
 const observed=T.measure(f.context({...options,timing}));
 assert.equal(observed.state,'UNKNOWN');
 assert.ok(observed.components.every(component=>component.reason==='NO_MATCHING_PRIOR_RESPONSE'));
 const modified={...timing,cutoffEventId:f.context().events.at(-1).id};
 assert.equal(T.measure(f.context({...options,timing:modified})).reason,'ANCHOR_SNAPSHOT_UNVERIFIED');
});
test('clock reversal is separated from unknown coverage',()=>{
 const f=fixture();f.response('EN01-A','main-run');
 const timing=T.capture(f.context());
 f.at(-1);const key=f.offer(task.id,'review-run');
 f.at(day*9);f.present(key);
 assert.equal(T.measure(f.context({timing})).state,'TIME_INCONSISTENT');
});
test('confirmed and possible exposure stay distinct with incomplete coverage',()=>{
 const f=fixture();f.response('EN01-A','main-run');
 f.at(day*4);f.exposure({confirmed:true});
 f.at(day*5);f.exposure();
 const timing=T.capture(f.context());
 f.at(day*7);const key=f.offer(task.id,'review-run');
 f.exposure({confirmed:true,opportunityKey:key,intent:'STIMULUS',effect:'NONE'});
 f.present(key);
 const [entry]=T.measure(f.context({timing})).components;
 assert.deepEqual(entry.intermediateExposure,{state:'RECORDED',coverage:'UNKNOWN',confirmed:1,possible:1,
  elapsedFromLastConfirmedExposureToFirstPresentationMs:day*3});
 assert.ok(!JSON.stringify(entry).includes('RESPOSTA_FICTICIA'));
});
