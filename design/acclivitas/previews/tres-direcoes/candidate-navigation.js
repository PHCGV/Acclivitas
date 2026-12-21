// Candidate navigation only. No UI, persistence, clock, evaluator or journal writer.
(function(root,factory){
 'use strict';
 if(typeof module==='object'&&module.exports)module.exports=factory();
 else root.AcclivitasCandidateNavigation=factory();
})(typeof globalThis==='object'?globalThis:this,function(){
 'use strict';
 const CONTEXT=['profile','courseId','language','level','courseVersion','contentHash','policyVersion'];
 const STAGES=['main','helper','optional','synthesis','done'];
 function fail(code,path){const e=new Error(code);e.name='NavigationError';e.code=code;e.path=path;throw e;}
 function check(ok,code,path){if(!ok)fail(code,path);}
 function object(x,path){check(x!==null&&typeof x==='object'&&!Array.isArray(x),'INVALID_OBJECT',path);return x;}
 function text(x,path){check(typeof x==='string'&&x.trim().length>0&&x.length<=200,'INVALID_ID',path);return x;}
 function ids(x,path,empty=true){check(Array.isArray(x),'INVALID_LIST',path);const a=x.map(v=>text(v,path));check(empty||a.length>0,'EMPTY_LIST',path);check(new Set(a).size===a.length,'DUPLICATE_LIST_ID',path);return a;}
 function enumValue(x,list,path){check(list.includes(x),'INVALID_ENUM',path);return x;}
 function frozen(x){if(x&&typeof x==='object'){Object.values(x).forEach(frozen);Object.freeze(x);}return x;}
 function taskMeta(t){
  object(t,'tasks');
  const r={id:text(t.id,'tasks.id'),familyId:text(t.familyId,'tasks.familyId'),objectiveIds:ids(t.objectiveIds,'tasks.objectiveIds',false),
   knowledgeUsedIds:ids(t.knowledgeUsedIds,'tasks.knowledgeUsedIds'),assessedKnowledgeIds:ids(t.assessedKnowledgeIds,'tasks.assessedKnowledgeIds'),
   format:enumValue(t.format,['CHOICE','SHORT','COPY','GAP'],'tasks.format'),stage:enumValue(t.stage,['GUIDED','RECOVERY','APPLICATION','REVIEW'],'tasks.stage'),
   mode:enumValue(t.mode,['GUIDED','APPLICATION','REVIEW'],'tasks.mode'),plannedModality:enumValue(t.plannedModality,['READING','WRITING'],'tasks.plannedModality'),
   effectiveModality:enumValue(t.effectiveModality,['READING','WRITING'],'tasks.effectiveModality')};
  check(r.mode===({GUIDED:'GUIDED',RECOVERY:'REVIEW',APPLICATION:'APPLICATION',REVIEW:'REVIEW'})[r.stage],'STAGE_MODE_MISMATCH',r.id);
  return r;
 }
 function compile(spec){
  object(spec,'catalog');check(Array.isArray(spec.tasks),'INVALID_LIST','tasks');
  const tasks=spec.tasks.map(taskMeta),taskIds=tasks.map(t=>t.id);
  check(new Set(taskIds).size===taskIds.length,'DUPLICATE_TASK_ID','tasks');
  check(Array.isArray(spec.sequence),'INVALID_LIST','sequence');
  const sequence=spec.sequence.map(x=>text(x,'sequence')),contentIds=ids(spec.contentIds,'contentIds');
  check(sequence.length>0,'EMPTY_LIST','sequence');check(new Set(sequence).size===sequence.length,'DUPLICATE_SEQUENCE_ID','sequence');
  check(contentIds.every(id=>!taskIds.includes(id)),'CONTENT_TASK_COLLISION','contentIds');
  check(sequence.every(id=>taskIds.includes(id)||contentIds.includes(id)),'UNKNOWN_SEQUENCE_ID','sequence');
  const groups=[],seenIds=new Set(),seenTasks=new Set();
  check(spec.groups===undefined||Array.isArray(spec.groups),'INVALID_LIST','groups');
  for(const row of spec.groups||[]){
   object(row,'groups');const id=text(row.id,'groups.id');
   check(!seenIds.has(id),'DUPLICATE_GROUP_ID',id);seenIds.add(id);
   const members=ids(row.taskIds,'groups.taskIds',false),defaultTaskId=text(row.defaultTaskId,'groups.defaultTaskId');
   check(members.length>=2,'INSUFFICIENT_GROUP_MEMBERS',id);
   check(members.every(t=>taskIds.includes(t)),'UNKNOWN_GROUP_TASK',id);
   check(members.includes(defaultTaskId),'DEFAULT_NOT_IN_GROUP',id);
   check(members.every(t=>!seenTasks.has(t)),'TASK_IN_MULTIPLE_GROUPS',id);members.forEach(t=>seenTasks.add(t));
   check(sequence.includes(defaultTaskId),'DEFAULT_SLOT_REQUIRED',id);
   check(sequence.filter(t=>members.includes(t)).length===1,'MULTIPLE_GROUP_MEMBERS_IN_SEQUENCE',id);
   const targets=members.map(t=>tasks.find(v=>v.id===t));
   check(new Set(targets.map(t=>t.familyId)).size===1,'GROUP_FAMILY_MISMATCH',id);
   check(targets.every(t=>t.stage==='APPLICATION'),'GROUP_NOT_APPLICATION',id);
   groups.push({id,taskIds:members,defaultTaskId,slotIndex:sequence.indexOf(defaultTaskId),familyId:targets[0].familyId});
  }
  const optionalPracticeIds=ids(spec.optionalPracticeIds===undefined?[]:spec.optionalPracticeIds,'optionalPracticeIds');
  check(optionalPracticeIds.every(id=>taskIds.includes(id)&&!sequence.includes(id)),'INVALID_OPTIONAL_PRACTICE','optionalPracticeIds');
  check(spec.supportRoutes===undefined||Array.isArray(spec.supportRoutes),'INVALID_LIST','supportRoutes');
  const supportRoutes=(spec.supportRoutes||[]).map(r=>{
   object(r,'supportRoutes');const row={id:text(r.id,'supportRoutes.id'),originTaskId:text(r.originTaskId,'supportRoutes.originTaskId'),helperTaskId:text(r.helperTaskId,'supportRoutes.helperTaskId')};
   check(taskIds.includes(row.originTaskId)&&sequence.includes(row.originTaskId)&&taskIds.includes(row.helperTaskId)&&!sequence.includes(row.helperTaskId),'INVALID_SUPPORT_ROUTE',row.id);return row;
  });
  check(new Set(supportRoutes.map(r=>r.id)).size===supportRoutes.length&&new Set(supportRoutes.map(r=>r.originTaskId)).size===supportRoutes.length,'AMBIGUOUS_SUPPORT_ROUTE','supportRoutes');
  const s=object(spec.synthesisEntry,'synthesisEntry'),synthesisEntry={synthesisId:text(s.synthesisId,'synthesisEntry.synthesisId'),afterTaskId:text(s.afterTaskId,'synthesisEntry.afterTaskId'),explicitActionRequired:true,autoSubmit:false,modelOnlyAfterReflection:true};
  check(s.explicitActionRequired===true&&s.autoSubmit===false&&s.modelOnlyAfterReflection===true,'INVALID_SYNTHESIS_POLICY','synthesisEntry');
  check(s.afterTaskId===sequence.at(-1)&&taskIds.includes(s.afterTaskId),'INVALID_SYNTHESIS_SLOT','synthesisEntry');
  check(!taskIds.includes(s.synthesisId)&&!contentIds.includes(s.synthesisId),'SYNTHESIS_ID_COLLISION','synthesisEntry');
  const plan={planVersion:1,unitId:text(spec.unitId,'unitId'),language:text(spec.language,'language'),candidateVersion:text(spec.candidateVersion,'candidateVersion'),
   contentHash:text(spec.contentHash,'contentHash'),sequence,contentIds,tasks,groups,optionalPracticeIds,supportRoutes,synthesisEntry};
  check(/^[a-f0-9]{64}$/.test(plan.contentHash),'INVALID_CONTENT_HASH','contentHash');return frozen(plan);
 }
 function runContext(plan,state){
  object(plan,'plan');check(plan.planVersion===1,'INVALID_PLAN','planVersion');object(state,'state');
  text(state.runId,'runId');check(/^[a-zA-Z0-9-]{1,80}$/.test(state.runId),'INVALID_RUN_ID','runId');
  const scope=Object.fromEntries(CONTEXT.map(k=>[k,text(object(state.scope,'scope')[k],'scope.'+k)]));
  check(scope.courseId===plan.unitId&&scope.language===plan.language&&scope.courseVersion===plan.candidateVersion&&scope.contentHash===plan.contentHash,'SCOPE_CATALOG_MISMATCH','scope');
  const input=state.routeSelections===undefined?{}:object(state.routeSelections,'routeSelections');
  const routeSelections=Object.fromEntries(Object.keys(input).map(id=>{
   const g=plan.groups.find(g=>g.id===id);check(g&&g.taskIds.includes(input[id]),'INVALID_ROUTE_SELECTION',id);return [id,input[id]];
  }));
  return {runId:state.runId,scope,routeSelections};
 }
 function sameScope(a,b){return CONTEXT.every(k=>a[k]===b[k]);}
 function scopeOnly(value,path){object(value,path);return Object.fromEntries(CONTEXT.map(k=>[k,text(value[k],path+'.'+k)]));}
 function evidence(plan,c,input){
  if(input===null||input===undefined)return {known:false,opportunities:[],exposures:[]};
  object(input,'records');check(Array.isArray(input.opportunities)&&Array.isArray(input.exposureEvents),'INVALID_RECORDS','records');
  const opportunities=[],keys=new Set();
  for(const r of input.opportunities){
   object(r,'record');const id=object(r.identity,'record.identity'),scope=scopeOnly(id,'record.identity');
   if(!sameScope(scope,c.scope))continue;
   const itemId=text(id.itemId,'record.itemId'),opportunityId=text(id.opportunityId,'record.opportunityId');
   if(!opportunityId.startsWith(c.runId+':'))continue;
   check(opportunityId===c.runId+':'+itemId,'RECORD_IDENTITY_MISMATCH',itemId);
   // Synthesis is a known owner for contextual extra exposures, not an
   // application target or evidence that a route member was completed.
   const t=plan.tasks.find(t=>t.id===itemId)||(itemId===plan.synthesisEntry.synthesisId?{
    id:itemId,familyId:text(id.familyId,'record.familyId'),objectiveIds:ids(id.objectiveIds,'record.objectiveIds',false),
    format:'OPEN',mode:'GUIDED',plannedModality:'WRITING',effectiveModality:'WRITING'}:null);
   check(t,'UNKNOWN_RECORD_TASK',itemId);
   const key=JSON.stringify([...CONTEXT.map(k=>scope[k]),opportunityId]);
   check(r.key===key&&id.attemptId===opportunityId,'RECORD_IDENTITY_MISMATCH',itemId);
   check(!keys.has(key),'DUPLICATE_RECORD',itemId);keys.add(key);
   check(id.familyId===t.familyId&&id.format===t.format&&id.mode===t.mode&&id.plannedModality===t.plannedModality&&id.effectiveModality===t.effectiveModality,'RECORD_METADATA_MISMATCH',itemId);
   const targets=ids(id.objectiveIds,'record.objectiveIds',false);
   check(targets.length===t.objectiveIds.length&&targets.every(x=>t.objectiveIds.includes(x)),'RECORD_TARGET_MISMATCH',itemId);
   check(typeof r.presented==='boolean'&&typeof r.omitted==='boolean','INVALID_RECORD_FLAGS',itemId);
   check(r.draft===null||r.draft&&typeof r.draft==='object'&&!Array.isArray(r.draft),'INVALID_RECORD_DRAFT',itemId);
   check(r.initial===null||r.initial&&typeof r.initial==='object'&&!Array.isArray(r.initial),'INVALID_RECORD_INITIAL',itemId);
   check(r.initial===null||r.presented&&!r.omitted,'CONTRADICTORY_RECORD_FLAGS',itemId);
   // Presence is enough to lock. Never inspect/copy answer or evaluation payloads.
   opportunities.push({key,itemId,started:r.presented||r.omitted||r.draft!==null||r.initial!==null,answered:r.initial!==null});
  }
  const exposures=[],eventIds=new Set();
  for(const event of input.exposureEvents){
   object(event,'exposureEvent');check(event.type==='EXPOSURE','INVALID_EXPOSURE_EVENT','exposureEvents');
   const d=object(event.data,'exposure.data'),scope=scopeOnly(d.context,'exposure.context');
   if(!sameScope(scope,c.scope))continue;
   const id=text(event.id,'exposure.id');check(!eventIds.has(id),'DUPLICATE_EXPOSURE_EVENT',id);eventIds.add(id);
   const familyId=text(d.familyId,'exposure.familyId'),effect=enumValue(d.effect,['NONE','FAMILY_SPECIFIC','SOLUTION'],'exposure.effect');
   check(d.opportunityKey===null||typeof d.opportunityKey==='string','INVALID_EXPOSURE_OPPORTUNITY',id);
   const intent=enumValue(d.intent,['TEACHING','EXAMPLE','FEEDBACK','SUPPORT','SOLUTION','STIMULUS'],'exposure.intent');
   check(Number.isInteger(d.level)&&d.level>=0&&d.level<=4,'INVALID_EXPOSURE_LEVEL',id);
   check((effect!=='NONE'||d.level===0)&&(d.level!==4||effect==='SOLUTION')&&(intent!=='STIMULUS'||effect==='NONE'&&d.level===0)&&
    (intent!=='SUPPORT'||d.opportunityKey!==null&&d.level>0&&effect!=='NONE')&&(intent!=='SOLUTION'||effect==='SOLUTION'),'INVALID_EXPOSURE_COMBINATION',id);
   const own=opportunities.find(r=>r.key===d.opportunityKey);
   // Linked same-run authorizations must have their owning OFFER record supplied.
   if(d.opportunityKey!==null&&!own){
    let key;try{key=JSON.parse(d.opportunityKey);}catch(_){fail('INVALID_EXPOSURE_OPPORTUNITY',id);}
    check(Array.isArray(key)&&key.length===CONTEXT.length+1&&key.slice(0,-1).every((v,i)=>v===scope[CONTEXT[i]])&&typeof key.at(-1)==='string','INVALID_EXPOSURE_OPPORTUNITY',id);
    check(!key.at(-1).startsWith(c.runId+':'),'MISSING_EXPOSURE_OWNER',id);
   }
   exposures.push({familyId,specific:effect!=='NONE',ownItemId:own?.itemId||null});
  }
  return {known:true,opportunities,exposures};
 }
 function inspect(plan,state){
  const c=runContext(plan,state),facts=evidence(plan,c,state.records);
  const groups=plan.groups.map(g=>{
   const specific=facts.exposures.filter(e=>e.familyId===g.familyId&&e.specific);
   const authorizedInRun=specific.some(e=>e.ownItemId!==null);
   const provenTaskIds=g.taskIds.filter(id=>facts.opportunities.some(o=>o.itemId===id&&o.started)||specific.some(e=>e.ownItemId===id));
   const requestedTaskId=Object.hasOwn(c.routeSelections,g.id)?c.routeSelections[g.id]:null;
   let status='UNSELECTED',selectedTaskId=requestedTaskId,reason=null;
   if(!facts.known){status='UNKNOWN';selectedTaskId=null;reason='RECORDS_UNAVAILABLE';}
   else if(provenTaskIds.length>1){status='UNKNOWN';selectedTaskId=null;reason='MULTIPLE_PROVEN_MEMBERS';}
   else if(provenTaskIds.length===1&&requestedTaskId&&requestedTaskId!==provenTaskIds[0]){status='UNKNOWN';selectedTaskId=null;reason='SELECTION_RECORD_CONFLICT';}
   else if(provenTaskIds.length===1){status='LOCKED';selectedTaskId=provenTaskIds[0];}
   else if(authorizedInRun&&!requestedTaskId){status='UNKNOWN';selectedTaskId=null;reason='AUTHORIZED_FAMILY_WITHOUT_ROUTE';}
   else if(authorizedInRun){status='LOCKED';}
   else if(requestedTaskId){status='SELECTED';}
   return {id:g.id,slotIndex:g.slotIndex,status,selectedTaskId,requestedTaskId,locked:status==='LOCKED',provenTaskIds,authorizedInRun,
    familyExposureOutsideRun:specific.some(e=>e.ownItemId===null),reason};
  });
  return frozen({groups,needsReconciliation:groups.some(g=>g.status==='UNKNOWN')});
 }
 function resolveSequence(plan,state){
  const view=inspect(plan,state),sequence=plan.sequence.map((id,i)=>{const g=view.groups.find(g=>g.slotIndex===i);return g?g.selectedTaskId:id;});
  return frozen({sequence,unresolvedGroupIds:view.groups.filter(g=>!g.selectedTaskId).map(g=>g.id),needsReconciliation:view.needsReconciliation});
 }
 function stepAt(plan,state,index){
  check(Number.isInteger(index)&&index>=0&&index<=plan.sequence.length,'INVALID_INDEX','index');
  const view=inspect(plan,state),g=view.groups.find(g=>g.slotIndex===index);
  if(g?.status==='UNKNOWN')return frozen({kind:'RECONCILIATION_REQUIRED',canOffer:false,canExpose:false,groupId:g.id,reason:g.reason});
  if(g&&!g.selectedTaskId)return frozen({kind:'CHOICE_REQUIRED',canOffer:false,canExpose:false,groupId:g.id,choices:plan.groups.find(v=>v.id===g.id).taskIds.map(id=>taskMeta(plan.tasks.find(t=>t.id===id)))});
  if(index===plan.sequence.length)return frozen({kind:'END',canOffer:false,canExpose:false});
  const id=g?g.selectedTaskId:plan.sequence[index],t=plan.tasks.find(t=>t.id===id);
  return t?frozen({kind:'TASK',canOffer:true,canExpose:true,task:taskMeta(t)}):frozen({kind:'CONTENT',canOffer:false,canExpose:true,contentId:id});
 }
 function choose(plan,state,groupId,taskId){
  const c=runContext(plan,state),g=plan.groups.find(g=>g.id===groupId);
  check(g&&g.taskIds.includes(taskId),'INVALID_ROUTE_SELECTION','choice');
  const view=inspect(plan,state),current=view.groups.find(v=>v.id===groupId);
  const routeSelections={...c.routeSelections,...Object.fromEntries(view.groups.filter(v=>v.selectedTaskId!==null).map(v=>[v.id,v.selectedTaskId]))};
  if(current.status==='UNKNOWN')return frozen({ok:false,reason:'RECONCILIATION_REQUIRED',routeSelections});
  if(current.locked&&current.selectedTaskId!==taskId)return frozen({ok:false,reason:'ROUTE_LOCKED',routeSelections});
  return frozen({ok:true,routeSelections:{...routeSelections,[groupId]:taskId}});
 }
 function synthesisGate(plan,state){
  const c=runContext(plan,state),view=inspect(plan,state),index=plan.sequence.indexOf(plan.synthesisEntry.afterTaskId),step=stepAt(plan,state,index);
  const base={canOpen:false,synthesisId:plan.synthesisEntry.synthesisId,explicitActionRequired:true,autoSubmit:false};
  if(view.needsReconciliation)return frozen({...base,status:'UNKNOWN',afterTaskId:null});
  if(step.kind!=='TASK')return frozen({...base,status:step.kind,afterTaskId:null});
  const facts=evidence(plan,c,state.records),record=facts.opportunities.find(o=>o.itemId===step.task.id);
  return frozen({...base,status:record?.answered?'AVAILABLE':'WAITING',canOpen:record?.answered===true,afterTaskId:step.task.id});
 }
 function migrateV1(plan,input){
  try{
   object(input,'migration');const cursor=object(input.cursor,'cursor');
   check(cursor.schemaVersion===1,'UNSUPPORTED_CURSOR_SCHEMA','cursor.schemaVersion');
   const stage=enumValue(cursor.stage,STAGES,'cursor.stage');
   check(Number.isInteger(cursor.index)&&cursor.index>=0&&cursor.index<=plan.sequence.length,'INVALID_INDEX','cursor.index');
   const c=runContext(plan,{scope:input.scope,runId:cursor.runId,routeSelections:{}});
   check(input.legacyScope!==undefined&&input.legacyScope!==null,'LEGACY_SCOPE_REQUIRED','legacyScope');
   check(sameScope(scopeOnly(input.legacyScope,'legacyScope'),c.scope),'LEGACY_SCOPE_MISMATCH','legacyScope');
   let optionalTaskId;
   if(cursor.optionalTaskId!==undefined){
    optionalTaskId=text(cursor.optionalTaskId,'cursor.optionalTaskId');
    check(plan.optionalPracticeIds.includes(optionalTaskId),'INVALID_OPTIONAL_TASK','cursor.optionalTaskId');
   }
   check(stage!=='optional'||optionalTaskId!==undefined,'OPTIONAL_TASK_REQUIRED','cursor.optionalTaskId');
   const supportRoute=stage==='helper'?plan.supportRoutes.find(r=>r.originTaskId===plan.sequence[cursor.index]):null;
   check(stage!=='helper'||supportRoute,'INVALID_HELPER_CURSOR','cursor.stage');
   const state={...c,records:input.records},view=inspect(plan,state),issues=[];
   const routeSelections=Object.fromEntries(view.groups.filter(g=>g.status==='LOCKED').map(g=>[g.id,g.selectedTaskId]));
   for(const g of view.groups){
    if(g.status==='UNKNOWN')issues.push({code:g.reason,groupId:g.id});
    else if(!g.selectedTaskId&&(g.slotIndex<cursor.index||['synthesis','done'].includes(stage)))issues.push({code:'ADVANCED_SLOT_WITHOUT_RECORD',groupId:g.id});
   }
   const next={...state,routeSelections},step=stage==='main'?stepAt(plan,next,cursor.index):null;
   const lane=stage==='helper'?'HELPER':stage==='optional'?'OPTIONAL_PRACTICE':stage==='synthesis'?'SYNTHESIS':'MAIN';
   let taskId=stage==='helper'?supportRoute.helperTaskId:stage==='optional'?optionalTaskId:stage==='synthesis'?plan.synthesisEntry.synthesisId:step?.kind==='TASK'?step.task.id:null;
   if(issues.length)taskId=null;
   const main={runId:c.runId,index:cursor.index,stage,routeSelections,...(optionalTaskId===undefined?{}:{optionalTaskId})};
   const navigation={schemaVersion:2,navigationContractVersion:1,scope:c.scope,main,
    active:{lane,sessionId:c.runId,taskId,choiceRequired:issues.length===0&&step?.kind==='CHOICE_REQUIRED'},sessions:[],returnTo:null};
   return frozen({status:issues.length?'UNKNOWN':'READY',navigation,issues});
  }catch(e){
   if(e.name!=='NavigationError')throw e;
   return frozen({status:'INVALID',navigation:null,issues:[{code:e.code,path:e.path}]});
  }
 }
 return Object.freeze({compile,inspect,resolveSequence,stepAt,choose,synthesisGate,migrateV1});
});
