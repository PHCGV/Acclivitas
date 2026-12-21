// Candidate secondary sessions & return frame only. No DOM, persistence, clock, evaluator or journal writer.
(function(root,factory){
 'use strict';
 if(typeof module==='object'&&module.exports)module.exports=factory();
 else root.AcclivitasCandidateSessions=factory();
})(typeof globalThis==='object'?globalThis:this,function(){
 'use strict';
 const CONTEXT=['profile','courseId','language','level','courseVersion','contentHash','policyVersion'];
 const PRIMARY_LANES=['MAIN','HELPER','OPTIONAL_PRACTICE','SYNTHESIS'];
 const SECONDARY_LANES=['PUBLIC_REVIEW','OPTIONAL_PUBLIC_REVIEW','ALTERNATIVE_PRACTICE'];
 const SESSION_STATUSES=['PENDING','ACTIVE','INTERRUPTED','DONE'];
 const MAIN_STAGES=['main','helper','optional','synthesis','done'];
 const REVIEW_FIELDS=['kind','requestedDelayDays','newResearchForm','sameSemanticFamilyIsIntentional','observedIntervalRequired','intermediateExposureMustBeReported','changesExistingScheduler'];
 const RETURN_PRESENTATION_FIELDS=['focusSelector','editorSelector','scrollTop','scrollLeft','editorScrollTop','editorScrollLeft','selectionStart','selectionEnd','selectionDirection'];

 function fail(code,path){const e=new Error(code);e.name='SessionError';e.code=code;e.path=path;throw e;}
 function check(ok,code,path){if(!ok)fail(code,path);}
 function object(x,path){check(x!==null&&typeof x==='object'&&!Array.isArray(x),'INVALID_OBJECT',path);return x;}
 function text(x,path,max=200){check(typeof x==='string'&&x.trim().length>0&&x.length<=max,'INVALID_ID',path);return x;}
 function runIdText(x,path){text(x,path,80);check(/^[a-zA-Z0-9-]{1,80}$/.test(x),'INVALID_SESSION_ID',path);return x;}
 function ids(x,path,empty=true){check(Array.isArray(x),'INVALID_LIST',path);const a=x.map(v=>text(v,path));check(empty||a.length>0,'EMPTY_LIST',path);check(new Set(a).size===a.length,'DUPLICATE_LIST_ID',path);return a;}
 function enumValue(x,list,path){check(list.includes(x),'INVALID_ENUM',path);return x;}
 function nonNegNumber(x,path){check(typeof x==='number'&&Number.isFinite(x)&&x>=0,'INVALID_RETURN_SCROLL',path);return x;}
 function frozen(x){if(x&&typeof x==='object'){Object.values(x).forEach(frozen);Object.freeze(x);}return x;}

 function reviewMeta(r,path){
  object(r,path);
  check(r.kind==='PUBLIC_PEDAGOGICAL_REVIEW','INVALID_REVIEW_METADATA',path+'.kind');
  check(Number.isInteger(r.requestedDelayDays)&&r.requestedDelayDays>0,'INVALID_REVIEW_METADATA',path+'.requestedDelayDays');
  check(r.newResearchForm===false,'INVALID_REVIEW_METADATA',path+'.newResearchForm');
  check(r.sameSemanticFamilyIsIntentional===true,'INVALID_REVIEW_METADATA',path+'.sameSemanticFamilyIsIntentional');
  check(r.observedIntervalRequired===true,'INVALID_REVIEW_METADATA',path+'.observedIntervalRequired');
  check(r.intermediateExposureMustBeReported===true,'INVALID_REVIEW_METADATA',path+'.intermediateExposureMustBeReported');
  check(r.changesExistingScheduler===false,'INVALID_REVIEW_METADATA',path+'.changesExistingScheduler');
  return Object.fromEntries(REVIEW_FIELDS.map(k=>[k,r[k]]));
 }

 function taskMeta(t){
  object(t,'tasks');
  const r={id:text(t.id,'tasks.id'),familyId:text(t.familyId,'tasks.familyId'),objectiveIds:ids(t.objectiveIds,'tasks.objectiveIds',false),
   knowledgeUsedIds:ids(t.knowledgeUsedIds,'tasks.knowledgeUsedIds'),assessedKnowledgeIds:ids(t.assessedKnowledgeIds,'tasks.assessedKnowledgeIds'),
   format:enumValue(t.format,['CHOICE','SHORT','COPY','GAP'],'tasks.format'),stage:enumValue(t.stage,['GUIDED','RECOVERY','APPLICATION','REVIEW'],'tasks.stage'),
   mode:enumValue(t.mode,['GUIDED','APPLICATION','REVIEW'],'tasks.mode'),plannedModality:enumValue(t.plannedModality,['READING','WRITING'],'tasks.plannedModality'),
   effectiveModality:enumValue(t.effectiveModality,['READING','WRITING'],'tasks.effectiveModality')};
  check(r.mode===({GUIDED:'GUIDED',RECOVERY:'REVIEW',APPLICATION:'APPLICATION',REVIEW:'REVIEW'})[r.stage],'STAGE_MODE_MISMATCH',r.id);
  if(t.review!==undefined)r.review=reviewMeta(t.review,`tasks.${r.id}.review`);
  return r;
 }

 function compile(spec){
  object(spec,'catalog');check(Array.isArray(spec.tasks),'INVALID_LIST','tasks');
  const tasks=spec.tasks.map(taskMeta),taskMap=new Map(tasks.map(t=>[t.id,t]));
  check(taskMap.size===tasks.length,'DUPLICATE_TASK_ID','tasks');
  const sequence=ids(spec.sequence,'sequence',false),contentIds=ids(spec.contentIds===undefined?[]:spec.contentIds,'contentIds');
  check(contentIds.every(id=>!taskMap.has(id)),'CONTENT_TASK_COLLISION','contentIds');
  check(sequence.every(id=>taskMap.has(id)||contentIds.includes(id)),'UNKNOWN_SEQUENCE_ID','sequence');

  const groups=[],seenGroupIds=new Set(),seenGroupTasks=new Set();
  check(spec.groups===undefined||Array.isArray(spec.groups),'INVALID_LIST','groups');
  for(const row of spec.groups||[]){
   object(row,'groups');const id=text(row.id,'groups.id');
   check(!seenGroupIds.has(id),'DUPLICATE_GROUP_ID',id);seenGroupIds.add(id);
   const members=ids(row.taskIds,'groups.taskIds',false),defaultTaskId=text(row.defaultTaskId,'groups.defaultTaskId');
   check(members.length>=2,'INSUFFICIENT_GROUP_MEMBERS',id);
   check(members.every(t=>taskMap.has(t)),'UNKNOWN_GROUP_TASK',id);
   check(members.includes(defaultTaskId),'DEFAULT_NOT_IN_GROUP',id);
   check(members.every(t=>!seenGroupTasks.has(t)),'TASK_IN_MULTIPLE_GROUPS',id);members.forEach(t=>seenGroupTasks.add(t));
   check(sequence.includes(defaultTaskId),'DEFAULT_SLOT_REQUIRED',id);
   check(sequence.filter(t=>members.includes(t)).length===1,'MULTIPLE_GROUP_MEMBERS_IN_SEQUENCE',id);
   const targets=members.map(t=>taskMap.get(t));
   check(new Set(targets.map(t=>t.familyId)).size===1,'GROUP_FAMILY_MISMATCH',id);
   check(targets.every(t=>t.stage==='APPLICATION'),'GROUP_NOT_APPLICATION',id);
   groups.push({id,taskIds:members,defaultTaskId,slotIndex:sequence.indexOf(defaultTaskId),familyId:targets[0].familyId});
  }

  const optionalPracticeIds=ids(spec.optionalPracticeIds===undefined?[]:spec.optionalPracticeIds,'optionalPracticeIds');
  check(optionalPracticeIds.every(id=>taskMap.has(id)&&!sequence.includes(id)&&!seenGroupTasks.has(id)),'INVALID_OPTIONAL_PRACTICE','optionalPracticeIds');

  check(spec.supportRoutes===undefined||Array.isArray(spec.supportRoutes),'INVALID_LIST','supportRoutes');
  const supportRoutes=(spec.supportRoutes||[]).map(r=>{
   object(r,'supportRoutes');
   const row={id:text(r.id,'supportRoutes.id'),originTaskId:text(r.originTaskId,'supportRoutes.originTaskId'),helperTaskId:text(r.helperTaskId,'supportRoutes.helperTaskId')};
   check(taskMap.has(row.originTaskId)&&sequence.includes(row.originTaskId)&&taskMap.has(row.helperTaskId)&&!sequence.includes(row.helperTaskId)&&!seenGroupTasks.has(row.helperTaskId)&&!optionalPracticeIds.includes(row.helperTaskId),'INVALID_SUPPORT_ROUTE',row.id);
   return row;
  });
  const helperIds=new Set(supportRoutes.map(r=>r.helperTaskId));
  const originIds=new Set(supportRoutes.map(r=>r.originTaskId));

  let synthesisId=null;
  if(spec.synthesisEntry!==undefined){
   const s=object(spec.synthesisEntry,'synthesisEntry');
   synthesisId=text(s.synthesisId,'synthesisEntry.synthesisId');
   check(!taskMap.has(synthesisId)&&!contentIds.includes(synthesisId),'SYNTHESIS_ID_COLLISION','synthesisEntry');
  }

  const reviewIds=ids(spec.reviewIds===undefined?[]:spec.reviewIds,'reviewIds');
  const optionalReviewIds=ids(spec.optionalReviewIds===undefined?[]:spec.optionalReviewIds,'optionalReviewIds');
  const reviewSet=new Set(reviewIds),optionalReviewSet=new Set(optionalReviewIds);
  check(reviewIds.every(id=>!optionalReviewSet.has(id)),'REVIEW_LIST_OVERLAP','optionalReviewIds');

  for(const [listPath,list] of [['reviewIds',reviewIds],['optionalReviewIds',optionalReviewIds]]){
   for(const id of list){
    const t=taskMap.get(id);
    check(t,'UNKNOWN_REVIEW_TASK',listPath);
    check(t.stage==='REVIEW'&&t.mode==='REVIEW','INVALID_REVIEW_STAGE',id);
    check(t.format!=='COPY','INVALID_REVIEW_FORMAT',id);
    check(t.review!==undefined,'MISSING_REVIEW_METADATA',id);
    check(!sequence.includes(id),'REVIEW_IN_MAIN_SEQUENCE',id);
    check(!seenGroupTasks.has(id),'REVIEW_IN_ALTERNATIVE_GROUP',id);
    check(!optionalPracticeIds.includes(id),'REVIEW_IN_OPTIONAL_PRACTICE',id);
    check(!helperIds.has(id)&&!originIds.has(id),'REVIEW_IN_SUPPORT_ROUTE',id);
   }
  }
  for(const t of tasks){
   if(t.review!==undefined)check(reviewSet.has(t.id)||optionalReviewSet.has(t.id),'UNLISTED_REVIEW_METADATA',t.id);
  }

  const plan={planVersion:1,unitId:text(spec.unitId,'unitId'),language:text(spec.language,'language'),candidateVersion:text(spec.candidateVersion,'candidateVersion'),
   contentHash:text(spec.contentHash,'contentHash'),sequence,contentIds,tasks,groups,optionalPracticeIds,supportRoutes,synthesisId,reviewIds,optionalReviewIds};
  check(/^[a-f0-9]{64}$/.test(plan.contentHash),'INVALID_CONTENT_HASH','contentHash');
  return frozen(plan);
 }

 function scopeOnly(value,path){object(value,path);return Object.fromEntries(CONTEXT.map(k=>[k,text(value[k],path+'.'+k)]));}
 function sameScope(a,b){return CONTEXT.every(k=>a[k]===b[k]);}
 function keyFor(scope,opportunityId){return JSON.stringify([...CONTEXT.map(k=>scope[k]),opportunityId]);}

 function taskById(plan,id){return plan.tasks.find(t=>t.id===id)||null;}
 function groupById(plan,id){return plan.groups.find(g=>g.id===id)||null;}

 function sanitizeMain(plan,main){
  object(main,'main');
  const runId=runIdText(main.runId,'main.runId');
  const stage=enumValue(main.stage,MAIN_STAGES,'main.stage');
  check(Number.isInteger(main.index)&&main.index>=0&&main.index<=plan.sequence.length,'INVALID_INDEX','main.index');
  const rs=object(main.routeSelections===undefined?{}:main.routeSelections,'main.routeSelections');
  const routeSelections={};
  for(const k of Object.keys(rs)){
   const g=groupById(plan,k);
   check(g&&g.taskIds.includes(rs[k]),'INVALID_ROUTE_SELECTION',k);
   routeSelections[k]=rs[k];
  }
  const out={runId,index:main.index,stage,routeSelections};
  if(main.optionalTaskId!==undefined){
   const opt=text(main.optionalTaskId,'main.optionalTaskId');
   check(plan.optionalPracticeIds.includes(opt),'INVALID_OPTIONAL_TASK','main.optionalTaskId');
   out.optionalTaskId=opt;
  }
  check(stage!=='optional'||out.optionalTaskId!==undefined,'OPTIONAL_TASK_REQUIRED','main.optionalTaskId');
  return out;
 }

 function expectedPrimaryActive(plan,main){
  if(main.stage==='helper'){
   const support=plan.supportRoutes.find(r=>r.originTaskId===plan.sequence[main.index]);
   check(support,'INVALID_HELPER_CURSOR','main.stage');
   return {lane:'HELPER',sessionId:main.runId,taskId:support.helperTaskId,choiceRequired:false};
  }
  if(main.stage==='optional')return {lane:'OPTIONAL_PRACTICE',sessionId:main.runId,taskId:main.optionalTaskId,choiceRequired:false};
  if(main.stage==='synthesis'){
   check(plan.synthesisId!==null,'MISSING_SYNTHESIS_ENTRY','main.stage');
   return {lane:'SYNTHESIS',sessionId:main.runId,taskId:plan.synthesisId,choiceRequired:false};
  }
  if(main.stage==='done'||main.index===plan.sequence.length)return {lane:'MAIN',sessionId:main.runId,taskId:null,choiceRequired:false};
  const group=plan.groups.find(g=>g.slotIndex===main.index);
  if(group){
   const selected=Object.hasOwn(main.routeSelections,group.id)?main.routeSelections[group.id]:null;
   return {lane:'MAIN',sessionId:main.runId,taskId:selected,choiceRequired:selected===null};
  }
  const seqId=plan.sequence[main.index];
  return {lane:'MAIN',sessionId:main.runId,taskId:taskById(plan,seqId)?seqId:null,choiceRequired:false};
 }

 function sanitizePresentation(p){
  if(p===undefined||p===null)return null;
  object(p,'returnTo.presentation');
  for(const k of Object.keys(p))check(RETURN_PRESENTATION_FIELDS.includes(k),'FORBIDDEN_RETURN_FIELD',k);
  const out={};
  if(p.focusSelector!==undefined)out.focusSelector=text(p.focusSelector,'returnTo.focusSelector');
  if(p.editorSelector!==undefined)out.editorSelector=text(p.editorSelector,'returnTo.editorSelector');
  if(p.scrollTop!==undefined)out.scrollTop=nonNegNumber(p.scrollTop,'returnTo.scrollTop');
  if(p.scrollLeft!==undefined)out.scrollLeft=nonNegNumber(p.scrollLeft,'returnTo.scrollLeft');
  if(p.editorScrollTop!==undefined)out.editorScrollTop=nonNegNumber(p.editorScrollTop,'returnTo.editorScrollTop');
  if(p.editorScrollLeft!==undefined)out.editorScrollLeft=nonNegNumber(p.editorScrollLeft,'returnTo.editorScrollLeft');
  if(p.selectionStart!==undefined||p.selectionEnd!==undefined){
   check(Number.isInteger(p.selectionStart)&&p.selectionStart>=0,'INVALID_RETURN_SELECTION','returnTo.selectionStart');
   check(Number.isInteger(p.selectionEnd)&&p.selectionEnd>=p.selectionStart,'INVALID_RETURN_SELECTION','returnTo.selectionEnd');
   out.selectionStart=p.selectionStart;out.selectionEnd=p.selectionEnd;
  }
  if(p.selectionDirection!==undefined)out.selectionDirection=enumValue(p.selectionDirection,['forward','backward','none'],'returnTo.selectionDirection');
  return Object.keys(out).length?out:null;
 }

 function sanitizeReturnTo(plan,main,rt){
  if(rt===null||rt===undefined)return null;
  object(rt,'returnTo');
  check(!Object.hasOwn(rt,'returnTo'),'RECURSIVE_RETURN_FRAME','returnTo');
  const lane=enumValue(rt.lane,PRIMARY_LANES,'returnTo.lane');
  const sessionId=runIdText(rt.sessionId,'returnTo.sessionId');
  check(sessionId===main.runId,'RETURN_SESSION_MISMATCH','returnTo.sessionId');
  check(Number.isInteger(rt.index)&&rt.index>=0&&rt.index<=plan.sequence.length,'INVALID_RETURN_INDEX','returnTo.index');
  const stage=enumValue(rt.stage,MAIN_STAGES,'returnTo.stage');
  let taskId=null;
  if(rt.taskId!==undefined&&rt.taskId!==null)taskId=text(rt.taskId,'returnTo.taskId');
  let optionalTaskId;
  if(rt.optionalTaskId!==undefined){
   optionalTaskId=text(rt.optionalTaskId,'returnTo.optionalTaskId');
   check(plan.optionalPracticeIds.includes(optionalTaskId),'INVALID_OPTIONAL_TASK','returnTo.optionalTaskId');
  }
  check(rt.index===main.index&&stage===main.stage&&optionalTaskId===main.optionalTaskId,'RETURN_MAIN_MISMATCH','returnTo');
  const expected=expectedPrimaryActive(plan,main);
  check(lane===expected.lane&&taskId===expected.taskId&&(rt.choiceRequired===true)===expected.choiceRequired,'RETURN_ORIGIN_MISMATCH','returnTo');
  const presentation=sanitizePresentation(rt.presentation);
  return {lane,sessionId,index:rt.index,stage,taskId,choiceRequired:expected.choiceRequired,...(optionalTaskId===undefined?{}:{optionalTaskId}),...(presentation?{presentation}:{})};
 }

 function buildAttemptRef(scope,sessionId,t){
  const opportunityId=sessionId+':'+t.id;
  check(opportunityId.length<=200,'OPPORTUNITY_ID_TOO_LONG',t.id);
  return {taskId:t.id,opportunityId,attemptId:opportunityId,opportunityKey:keyFor(scope,opportunityId),
   familyId:t.familyId,objectiveIds:[...t.objectiveIds],format:t.format,plannedModality:t.plannedModality,
   effectiveModality:t.effectiveModality,mode:t.mode};
 }

 function buildIntervalRef(raw,task){
  const base={intervalState:'UNKNOWN',timeBasis:'LOCAL_WALL_UNVERIFIED',reason:'TIMING_REFERENCE_UNAVAILABLE'};
  if(raw?.timing===undefined)return base;
  const timing=object(raw.timing,'intervalRefs.timing');
  check(task?.review&&timing.policyVersion==='public-review-local-1','INVALID_TIMING_POLICY','intervalRefs.timing');
  const cutoffEventId=timing.cutoffEventId===null?null:text(timing.cutoffEventId,'intervalRefs.cutoffEventId');
  check(Array.isArray(timing.anchors)&&timing.anchors.length===task.assessedKnowledgeIds.length,'INVALID_TIMING_ANCHORS','intervalRefs.timing');
  const anchors=task.assessedKnowledgeIds.map((knowledgeId,index)=>{
   const anchor=object(timing.anchors[index],'intervalRefs.anchor');
   check(anchor.knowledgeId===knowledgeId,'INVALID_TIMING_ANCHOR','intervalRefs.knowledgeId');
   return {knowledgeId,eventId:anchor.eventId===null?null:text(anchor.eventId,'intervalRefs.eventId')};
  });
  return {...base,timing:{policyVersion:timing.policyVersion,cutoffEventId,anchors}};
 }

 function validateTaskIdsForKind(plan,kind,rawTaskIds,groupId){
  if(kind==='ALTERNATIVE_PRACTICE'){
   const g=groupById(plan,text(groupId,'groupId'));
   check(g,'UNKNOWN_GROUP_ID','groupId');
   const list=ids(rawTaskIds,'taskIds',false);
   check(list.length===1,'INVALID_ALTERNATIVE_TASK_COUNT','taskIds');
   check(g.taskIds.includes(list[0]),'TASK_NOT_IN_GROUP',list[0]);
   return {groupId:g.id,taskIds:list};
  }
  check(groupId===undefined||groupId===null,'UNEXPECTED_GROUP_ID','groupId');
  const allowlist=kind==='PUBLIC_REVIEW'?plan.reviewIds:plan.optionalReviewIds;
  check(allowlist.length>0,kind==='PUBLIC_REVIEW'?'EMPTY_REVIEW_ALLOWLIST':'EMPTY_OPTIONAL_REVIEW_ALLOWLIST','catalog');
  const list=rawTaskIds===undefined?[...allowlist]:ids(rawTaskIds,'taskIds',false);
  let lastPos=-1;
  for(const id of list){
   const pos=allowlist.indexOf(id);
   check(pos!==-1,'TASK_NOT_IN_REVIEW_ALLOWLIST',id);
   check(pos>lastPos,'REVIEW_ORDER_MISMATCH',id);
   lastPos=pos;
  }
  return {groupId:null,taskIds:list};
 }

 function sanitizeSession(plan,scope,mainRunId,raw){
  object(raw,'sessions');
  const sessionId=runIdText(raw.sessionId,'sessions.sessionId');
  check(sessionId!==mainRunId,'SESSION_RUN_ID_COLLISION',sessionId);
  const kind=enumValue(raw.kind,SECONDARY_LANES,'sessions.kind');
  const status=enumValue(raw.status,SESSION_STATUSES,'sessions.status');
  const {groupId,taskIds}=validateTaskIdsForKind(plan,kind,raw.taskIds,raw.groupId);
  check(Number.isInteger(raw.index)&&raw.index>=0&&raw.index<=taskIds.length,'INVALID_SESSION_INDEX',sessionId);
  check(status!=='DONE'||raw.index===taskIds.length,'DONE_INDEX_MISMATCH',sessionId);
  check(status==='DONE'||raw.index<taskIds.length,'ACTIVE_INDEX_AT_END',sessionId);
  let repeatOfSessionId=null;
  if(raw.repeatOfSessionId!==undefined&&raw.repeatOfSessionId!==null){
   repeatOfSessionId=runIdText(raw.repeatOfSessionId,'sessions.repeatOfSessionId');
   check(repeatOfSessionId!==sessionId,'SELF_REPEAT_SESSION',sessionId);
  }
  const attemptRefs=taskIds.map(id=>buildAttemptRef(scope,sessionId,taskById(plan,id)));
  if(raw.attemptRefs!==undefined){
   check(Array.isArray(raw.attemptRefs)&&raw.attemptRefs.length===taskIds.length,'INVALID_ATTEMPT_REFS',sessionId);
   for(let i=0;i<taskIds.length;i++){
    const ref=object(raw.attemptRefs[i],'sessions.attemptRefs'),expected=attemptRefs[i];
    check(ref.taskId===expected.taskId&&ref.opportunityId===expected.opportunityId&&ref.attemptId===expected.attemptId&&ref.opportunityKey===expected.opportunityKey,'ATTEMPT_REF_MISMATCH',expected.taskId);
   }
  }
  const intervalRefs=Object.fromEntries(taskIds.map(id=>[id,buildIntervalRef(raw.intervalRefs?.[id],taskById(plan,id))]));
  return {sessionId,kind,groupId,taskIds,index:raw.index,status,repeatOfSessionId,attemptRefs,intervalRefs};
 }

 function sessionEvidence(plan,scope,session,input){
  if(input===null||input===undefined)return {known:false,byTaskId:new Map(),issues:[{code:'RECORDS_UNAVAILABLE'}]};
  object(input,'records');check(Array.isArray(input.opportunities)&&Array.isArray(input.exposureEvents),'INVALID_RECORDS','records');
  const byTaskId=new Map(),seenKeys=new Set(),keyToItem=new Map(),issues=[];
  const prefix=session.sessionId+':';
  for(const r of input.opportunities){
   object(r,'record');const id=object(r.identity,'record.identity'),rScope=scopeOnly(id,'record.identity');
   if(!sameScope(rScope,scope))continue;
   const itemId=text(id.itemId,'record.itemId'),opportunityId=text(id.opportunityId,'record.opportunityId');
   if(!opportunityId.startsWith(prefix))continue;
   check(opportunityId===prefix+itemId,'RECORD_IDENTITY_MISMATCH',itemId);
   const t=taskById(plan,itemId);
   check(t,'UNKNOWN_RECORD_TASK',itemId);
   if(!session.taskIds.includes(itemId)){issues.push({code:'SESSION_RECORD_TASK_MISMATCH',taskId:itemId});continue;}
   const key=keyFor(scope,opportunityId);
   check(r.key===key&&id.attemptId===opportunityId,'RECORD_IDENTITY_MISMATCH',itemId);
   check(!seenKeys.has(key),'DUPLICATE_RECORD',itemId);seenKeys.add(key);keyToItem.set(key,itemId);
   check(id.familyId===t.familyId&&id.format===t.format&&id.mode===t.mode&&id.plannedModality===t.plannedModality&&id.effectiveModality===t.effectiveModality,'RECORD_METADATA_MISMATCH',itemId);
   const targets=ids(id.objectiveIds,'record.objectiveIds',false);
   check(targets.length===t.objectiveIds.length&&targets.every(x=>t.objectiveIds.includes(x)),'RECORD_TARGET_MISMATCH',itemId);
   check(typeof r.presented==='boolean'&&typeof r.omitted==='boolean','INVALID_RECORD_FLAGS',itemId);
   check(r.draft===null||r.draft&&typeof r.draft==='object'&&!Array.isArray(r.draft),'INVALID_RECORD_DRAFT',itemId);
   check(r.initial===null||r.initial&&typeof r.initial==='object'&&!Array.isArray(r.initial),'INVALID_RECORD_INITIAL',itemId);
   check(r.initial===null||r.presented&&!r.omitted,'CONTRADICTORY_RECORD_FLAGS',itemId);
   // Presence only; never copy or inspect draft/answer/evaluation payloads.
   byTaskId.set(itemId,{opportunityKey:key,offered:true,presented:r.presented,omitted:r.omitted,
    interrupted:r.interrupted===true,unavailable:r.unavailable===true,hasDraft:r.draft!==null,answered:r.initial!==null,exposureCount:0});
  }
  const eventIds=new Set();
  for(const event of input.exposureEvents){
   object(event,'exposureEvent');check(event.type==='EXPOSURE','INVALID_EXPOSURE_EVENT','exposureEvents');
   const d=object(event.data,'exposure.data'),eScope=scopeOnly(d.context,'exposure.context');
   if(!sameScope(eScope,scope))continue;
   const eid=text(event.id,'exposure.id');check(!eventIds.has(eid),'DUPLICATE_EXPOSURE_EVENT',eid);eventIds.add(eid);
   check(d.opportunityKey===null||typeof d.opportunityKey==='string','INVALID_EXPOSURE_OPPORTUNITY',eid);
   if(d.opportunityKey!==null){
    const itemId=keyToItem.get(d.opportunityKey);
    if(itemId){
     byTaskId.get(itemId).exposureCount++;
    }else{
     let parsed;try{parsed=JSON.parse(d.opportunityKey);}catch(_){fail('INVALID_EXPOSURE_OPPORTUNITY',eid);}
     check(Array.isArray(parsed)&&parsed.length===CONTEXT.length+1&&parsed.slice(0,-1).every((v,i)=>v===scope[CONTEXT[i]])&&typeof parsed.at(-1)==='string','INVALID_EXPOSURE_OPPORTUNITY',eid);
     check(!parsed.at(-1).startsWith(prefix),'MISSING_EXPOSURE_OWNER',eid);
    }
   }
  }
  return {known:true,byTaskId,issues};
 }

 function normalizeNavigation(plan,rawState){
  object(plan,'plan');check(plan.planVersion===1,'INVALID_PLAN','planVersion');
  object(rawState,'state');
  if(rawState.schemaVersion!==undefined)check(rawState.schemaVersion===2,'UNSUPPORTED_NAVIGATION_SCHEMA','schemaVersion');
  if(rawState.navigationContractVersion!==undefined)check(rawState.navigationContractVersion===1,'UNSUPPORTED_NAVIGATION_CONTRACT','navigationContractVersion');
  const scope=scopeOnly(rawState.scope,'scope');
  check(scope.courseId===plan.unitId&&scope.language===plan.language&&scope.courseVersion===plan.candidateVersion&&scope.contentHash===plan.contentHash,'SCOPE_CATALOG_MISMATCH','scope');
  const main=sanitizeMain(plan,rawState.main);
  check(Array.isArray(rawState.sessions),'INVALID_LIST','sessions');
  const sessions=[],byId=new Map();
  for(const row of rawState.sessions){
   const s=sanitizeSession(plan,scope,main.runId,row);
   check(!byId.has(s.sessionId),'DUPLICATE_SESSION_ID',s.sessionId);
   if(s.kind==='ALTERNATIVE_PRACTICE'){
    const mainChoice=main.routeSelections[s.groupId];
    check(mainChoice!==undefined,'MAIN_ROUTE_REQUIRED_FOR_ALTERNATIVE',s.groupId);
    check(mainChoice!==s.taskIds[0],'ALTERNATIVE_EQUALS_MAIN_SELECTION',s.taskIds[0]);
   }
   byId.set(s.sessionId,s);
   sessions.push(s);
  }
  for(const s of sessions){
   if(s.repeatOfSessionId!==null){
    const visited=new Set([s.sessionId]);
    let cur=s;
    while(cur.repeatOfSessionId!==null){
     const src=byId.get(cur.repeatOfSessionId);
     check(src,'UNKNOWN_REPEAT_SOURCE',cur.repeatOfSessionId);
     check(!visited.has(src.sessionId),'REPEAT_CYCLE_DETECTED',src.sessionId);
     check(src.status==='DONE','REPEAT_SOURCE_NOT_DONE',src.sessionId);
     check(src.kind===cur.kind&&src.groupId===cur.groupId&&JSON.stringify(src.taskIds)===JSON.stringify(cur.taskIds),'REPEAT_SOURCE_MISMATCH',src.sessionId);
     visited.add(src.sessionId);
     cur=src;
    }
   }
  }
  const activeObj=object(rawState.active,'active');
  const lane=enumValue(activeObj.lane,[...PRIMARY_LANES,...SECONDARY_LANES],'active.lane');
  const activeSessionId=runIdText(activeObj.sessionId,'active.sessionId');
  const activeTaskId=activeObj.taskId===null||activeObj.taskId===undefined?null:text(activeObj.taskId,'active.taskId');
  const returnTo=sanitizeReturnTo(plan,main,rawState.returnTo);
  if(SECONDARY_LANES.includes(lane)){
   const cur=byId.get(activeSessionId);
   check(cur&&cur.kind===lane,'ACTIVE_SESSION_MISMATCH','active.sessionId');
   check(returnTo!==null,'RETURN_FRAME_REQUIRED','returnTo');
   check(cur.status!=='INTERRUPTED','ACTIVE_SESSION_INTERRUPTED','active.sessionId');
   check(activeObj.choiceRequired!==true&&(activeObj.readOnlyReview===true)===(cur.status==='DONE'),'INVALID_ACTIVE_SESSION_ACTION','active');
   if(cur.status==='DONE')check(activeTaskId===null,'ACTIVE_TASK_MISMATCH','active.taskId');
   else if(cur.status==='PENDING'||cur.status==='ACTIVE')check(activeTaskId===cur.taskIds[cur.index],'ACTIVE_TASK_MISMATCH','active.taskId');
  }else{
   check(activeSessionId===main.runId,'ACTIVE_SESSION_MISMATCH','active.sessionId');
   check(returnTo===null,'UNEXPECTED_RETURN_FRAME','returnTo');
   check(activeObj.readOnlyReview!==true,'INVALID_ACTIVE_SESSION_ACTION','active');
   const expected=expectedPrimaryActive(plan,main);
   check(lane===expected.lane&&activeTaskId===expected.taskId&&(activeObj.choiceRequired===true)===expected.choiceRequired,'ACTIVE_PRIMARY_MISMATCH','active');
  }
  const active={lane,sessionId:activeSessionId,taskId:activeTaskId,
   choiceRequired:activeObj.choiceRequired===true,...(activeObj.readOnlyReview===true?{readOnlyReview:true}:{})};
  return {schemaVersion:2,navigationContractVersion:1,scope,main,active,sessions,returnTo};
 }

 function inspectSingleFacts(plan,nav,session,records){
  const facts=sessionEvidence(plan,nav.scope,session,records);
  const issues=[...facts.issues];
  if(facts.known){
   for(let i=0;i<session.taskIds.length;i++){
    const id=session.taskIds[i],fact=facts.byTaskId.get(id);
    if(i<session.index){
     if(!fact||!fact.answered||!fact.presented)issues.push({code:'ADVANCED_STEP_WITHOUT_INITIAL',taskId:id,index:i});
    }else if(i>session.index&&fact){
     issues.push({code:'OUT_OF_ORDER_SESSION_RECORD',taskId:id,index:i});
    }
   }
   if(session.status==='ACTIVE'){
    const taskId=session.taskIds[session.index];
    if(!facts.byTaskId.get(taskId)?.presented)issues.push({code:'ACTIVE_WITHOUT_PRESENTATION',taskId,index:session.index});
   }
  }
  return {facts,issues};
 }

 function inspectSessionInternal(plan,nav,session,records){
  const {facts,issues}=inspectSingleFacts(plan,nav,session,records);
  if(facts.known&&session.repeatOfSessionId!==null){
   let curId=session.repeatOfSessionId;
   while(curId!==null){
    const src=nav.sessions.find(s=>s.sessionId===curId);
    const srcCheck=inspectSingleFacts(plan,nav,src,records);
    if(srcCheck.issues.length>0){
     issues.push({code:'REPEAT_SOURCE_UNRECONCILED',sourceSessionId:src.sessionId,sourceIssue:srcCheck.issues[0].code});
     break;
    }
    curId=src.repeatOfSessionId;
   }
  }
  const needsReconciliation=issues.length>0;
  const currentTaskId=session.index<session.taskIds.length?session.taskIds[session.index]:null;
  const currentFact=currentTaskId?facts.byTaskId.get(currentTaskId)||null:null;
  const items=session.taskIds.map((id,i)=>{
   const t=taskById(plan,id),fact=facts.byTaskId.get(id)||null;
   return {index:i,task:t,attemptRef:session.attemptRefs[i],interval:session.intervalRefs[id],
    offered:fact?fact.offered:false,presented:fact?fact.presented:false,omitted:fact?fact.omitted:false,
    interrupted:fact?fact.interrupted:false,hasDraft:fact?fact.hasDraft:false,answered:fact?fact.answered:false,
    exposureCount:fact?fact.exposureCount:0};
  });
  let status=session.status;
  if(needsReconciliation)status='UNKNOWN';
  const canOffer=!needsReconciliation&&(session.status==='PENDING'||session.status==='ACTIVE')&&currentTaskId!==null;
  const canAdvance=!needsReconciliation&&session.status!=='DONE'&&currentFact?.answered===true;
  const canReadOnlyReview=!needsReconciliation&&session.status==='DONE';
  return {sessionId:session.sessionId,kind:session.kind,groupId:session.groupId,status,storedStatus:session.status,
   index:session.index,taskCount:session.taskIds.length,currentTaskId,
   canOffer,canExpose:canOffer,canAdvance,canReadOnlyReview,mustNotSubmitOrRescue:canReadOnlyReview,
   canRepeat:canReadOnlyReview,needsReconciliation,issues,
   intervalState:'UNKNOWN',timeBasis:'LOCAL_WALL_UNVERIFIED',items};
 }

 function inspectSession(plan,rawState,sessionId){
  const nav=normalizeNavigation(plan,rawState);
  const id=runIdText(sessionId,'sessionId');
  const session=nav.sessions.find(s=>s.sessionId===id);
  check(session,'UNKNOWN_SESSION_ID',id);
  return frozen(inspectSessionInternal(plan,nav,session,rawState.records));
 }

 function inspectAll(plan,rawState){
  const nav=normalizeNavigation(plan,rawState);
  const sessions=nav.sessions.map(s=>inspectSessionInternal(plan,nav,s,rawState.records));
  return frozen({sessions,needsReconciliation:sessions.some(s=>s.needsReconciliation)});
 }

 function stepAt(plan,rawState,sessionId){
  const view=inspectSession(plan,rawState,sessionId);
  if(view.needsReconciliation){
   return frozen({kind:'RECONCILIATION_REQUIRED',sessionId:view.sessionId,canOffer:false,canExpose:false,
    canAdvance:false,readOnlyReview:false,mustNotSubmitOrRescue:false,offered:false,presented:false,task:null,attemptRef:null,
    intervalState:'UNKNOWN',timeBasis:'LOCAL_WALL_UNVERIFIED',reason:view.issues[0]?.code||'RECONCILIATION_REQUIRED'});
  }
  if(view.storedStatus==='DONE'){
   return frozen({kind:'DONE',sessionId:view.sessionId,canOffer:false,canExpose:false,
    canAdvance:false,readOnlyReview:true,mustNotSubmitOrRescue:true,offered:false,presented:false,task:null,attemptRef:null,
    intervalState:'UNKNOWN',timeBasis:'LOCAL_WALL_UNVERIFIED',reason:null});
  }
  if(view.storedStatus==='INTERRUPTED'){
   return frozen({kind:'RESUME_REQUIRED',sessionId:view.sessionId,canOffer:false,canExpose:false,
    canAdvance:view.canAdvance,readOnlyReview:false,mustNotSubmitOrRescue:false,offered:false,presented:false,task:null,attemptRef:null,
    intervalState:'UNKNOWN',timeBasis:'LOCAL_WALL_UNVERIFIED',reason:'SESSION_INTERRUPTED'});
  }
  const item=view.items[view.index];
  return frozen({kind:'TASK',sessionId:view.sessionId,canOffer:true,canExpose:true,
   canAdvance:view.canAdvance,readOnlyReview:false,mustNotSubmitOrRescue:false,
   offered:item.offered,presented:item.presented,task:item.task,attemptRef:item.attemptRef,
   intervalState:'UNKNOWN',timeBasis:'LOCAL_WALL_UNVERIFIED',reason:null});
 }

 function canOfferTask(plan,rawState,sessionId,taskId){
  const id=text(taskId,'taskId');
  const step=stepAt(plan,rawState,sessionId);
  return step.kind==='TASK'&&step.canOffer&&step.task.id===id;
 }

 function buildOriginFrame(plan,nav,presentation){
  check(PRIMARY_LANES.includes(nav.active.lane)&&nav.returnTo===null,'RECURSIVE_DETOUR_FORBIDDEN','active.lane');
  const expected=expectedPrimaryActive(plan,nav.main);
  const clean=sanitizePresentation(presentation);
  return {lane:expected.lane,sessionId:nav.main.runId,index:nav.main.index,stage:nav.main.stage,
   taskId:expected.taskId,choiceRequired:expected.choiceRequired,
   ...(nav.main.optionalTaskId===undefined?{}:{optionalTaskId:nav.main.optionalTaskId}),
   ...(clean?{presentation:clean}:{})};
 }

 function createSession(plan,rawState,params){
  const nav=normalizeNavigation(plan,rawState);
  object(params,'params');
  check(params.explicitAction===true,'EXPLICIT_ACTION_REQUIRED','explicitAction');
  const sessionId=runIdText(params.sessionId,'sessionId');
  check(sessionId!==nav.main.runId,'SESSION_RUN_ID_COLLISION',sessionId);
  check(!nav.sessions.some(s=>s.sessionId===sessionId),'DUPLICATE_SESSION_ID',sessionId);
  const kind=enumValue(params.kind,SECONDARY_LANES,'kind');
  const {groupId,taskIds}=validateTaskIdsForKind(plan,kind,params.taskIds!==undefined?params.taskIds:(kind==='ALTERNATIVE_PRACTICE'?[text(params.taskId,'taskId')]:undefined),params.groupId);
  if(kind==='ALTERNATIVE_PRACTICE'){
   const mainChoice=nav.main.routeSelections[groupId];
   check(mainChoice!==undefined,'MAIN_ROUTE_REQUIRED_FOR_ALTERNATIVE',groupId);
   check(mainChoice!==taskIds[0],'ALTERNATIVE_EQUALS_MAIN_SELECTION',taskIds[0]);
  }
  const enter=params.enter===true;
  if(enter)check(PRIMARY_LANES.includes(nav.active.lane)&&nav.returnTo===null,'RECURSIVE_DETOUR_FORBIDDEN','active.lane');
  if(rawState.records===null||rawState.records===undefined)return frozen({ok:false,reason:'RECORDS_UNAVAILABLE',navigation:nav});
  const incomplete=nav.sessions.find(s=>s.kind===kind&&s.groupId===groupId&&s.status!=='DONE'&&
   (kind!=='ALTERNATIVE_PRACTICE'||s.taskIds[0]===taskIds[0]));
  if(incomplete)return frozen({ok:false,reason:'INCOMPLETE_SESSION_EXISTS',existingSessionId:incomplete.sessionId,navigation:nav});
  const sameDone=nav.sessions.find(s=>s.kind===kind&&s.groupId===groupId&&s.status==='DONE'&&
   JSON.stringify(s.taskIds)===JSON.stringify(taskIds));
  if(sameDone)return frozen({ok:false,reason:'SESSION_ALREADY_DONE_USE_REPEAT',existingSessionId:sameDone.sessionId,navigation:nav});

  const session={sessionId,kind,groupId,taskIds,index:0,status:'PENDING',repeatOfSessionId:null,
   attemptRefs:taskIds.map(id=>buildAttemptRef(nav.scope,sessionId,taskById(plan,id))),
   intervalRefs:Object.fromEntries(taskIds.map(id=>[id,buildIntervalRef()]))};
  const existingFacts=sessionEvidence(plan,nav.scope,session,rawState.records);
  check(existingFacts.byTaskId.size===0&&existingFacts.issues.length===0,'SESSION_ID_ALREADY_HAS_RECORDS',sessionId);
  const nextSessions=[...nav.sessions,session];
  const nextNav=enter
   ?{...nav,sessions:nextSessions,returnTo:buildOriginFrame(plan,nav,params.presentation),
     active:{lane:kind,sessionId,taskId:taskIds[0],choiceRequired:false}}
   :{...nav,sessions:nextSessions};
  return frozen({ok:true,reason:null,session,navigation:nextNav});
 }

 function repeatSession(plan,rawState,params){
  const nav=normalizeNavigation(plan,rawState);
  object(params,'params');
  check(params.explicitAction===true,'EXPLICIT_ACTION_REQUIRED','explicitAction');
  const sourceId=runIdText(params.sourceSessionId,'sourceSessionId');
  const sessionId=runIdText(params.sessionId,'sessionId');
  check(sessionId!==nav.main.runId,'SESSION_RUN_ID_COLLISION',sessionId);
  check(!nav.sessions.some(s=>s.sessionId===sessionId),'DUPLICATE_SESSION_ID',sessionId);
  const source=nav.sessions.find(s=>s.sessionId===sourceId);
  check(source,'UNKNOWN_SESSION_ID',sourceId);
  const enter=params.enter===true;
  if(enter)check(PRIMARY_LANES.includes(nav.active.lane)&&nav.returnTo===null,'RECURSIVE_DETOUR_FORBIDDEN','active.lane');
  if(rawState.records===null||rawState.records===undefined)return frozen({ok:false,reason:'RECORDS_UNAVAILABLE',navigation:nav});
  if(source.status!=='DONE')return frozen({ok:false,reason:'CANNOT_REPEAT_UNFINISHED_SESSION',navigation:nav});
  const sourceView=inspectSessionInternal(plan,nav,source,rawState.records);
  if(sourceView.needsReconciliation)return frozen({ok:false,reason:sourceView.issues[0]?.code||'RECONCILIATION_REQUIRED',reconciliation:sourceView,navigation:nav});
  const incomplete=nav.sessions.find(s=>s.kind===source.kind&&s.groupId===source.groupId&&s.status!=='DONE'&&
   (source.kind!=='ALTERNATIVE_PRACTICE'||s.taskIds[0]===source.taskIds[0]));
  if(incomplete)return frozen({ok:false,reason:'INCOMPLETE_SESSION_EXISTS',existingSessionId:incomplete.sessionId,navigation:nav});

  const session={sessionId,kind:source.kind,groupId:source.groupId,taskIds:[...source.taskIds],index:0,status:'PENDING',
   repeatOfSessionId:sourceId,
   attemptRefs:source.taskIds.map(id=>buildAttemptRef(nav.scope,sessionId,taskById(plan,id))),
   intervalRefs:Object.fromEntries(source.taskIds.map(id=>[id,buildIntervalRef()]))};
  const existingFacts=sessionEvidence(plan,nav.scope,session,rawState.records);
  check(existingFacts.byTaskId.size===0&&existingFacts.issues.length===0,'SESSION_ID_ALREADY_HAS_RECORDS',sessionId);
  const nextSessions=[...nav.sessions,session];
  const nextNav=enter
   ?{...nav,sessions:nextSessions,returnTo:buildOriginFrame(plan,nav,params.presentation),
     active:{lane:session.kind,sessionId,taskId:session.taskIds[0],choiceRequired:false}}
   :{...nav,sessions:nextSessions};
  return frozen({ok:true,reason:null,session,navigation:nextNav});
 }

 function resumeSession(plan,rawState,params){
  const nav=normalizeNavigation(plan,rawState);
  object(params,'params');
  check(params.explicitAction===true,'EXPLICIT_ACTION_REQUIRED','explicitAction');
  const sessionId=runIdText(params.sessionId,'sessionId');
  const idx=nav.sessions.findIndex(s=>s.sessionId===sessionId);
  check(idx!==-1,'UNKNOWN_SESSION_ID',sessionId);
  const session=nav.sessions[idx];
  const alreadyHere=SECONDARY_LANES.includes(nav.active.lane)&&nav.active.sessionId===sessionId;
  if(!alreadyHere)check(PRIMARY_LANES.includes(nav.active.lane)&&nav.returnTo===null,'RECURSIVE_DETOUR_FORBIDDEN','active.lane');
  const view=inspectSessionInternal(plan,nav,session,rawState.records);
  if(view.needsReconciliation)return frozen({ok:false,reason:view.issues[0]?.code||'RECONCILIATION_REQUIRED',reconciliation:view,navigation:nav});

  const returnTo=alreadyHere?nav.returnTo:buildOriginFrame(plan,nav,params.presentation);
  if(session.status==='DONE'){
   const active={lane:session.kind,sessionId,taskId:null,choiceRequired:false,readOnlyReview:true};
   return frozen({ok:true,reason:null,session,reconciliation:view,navigation:{...nav,active,returnTo}});
  }
  const curItem=view.items[session.index];
  // Never promote OFFER (presented:false) to ACTIVE. Keep PENDING until PRESENTED is recorded.
  const nextStatus=curItem.presented?'ACTIVE':'PENDING';
  const nextSession={...session,status:nextStatus};
  const nextSessions=nav.sessions.map((s,i)=>i===idx?nextSession:s);
  const active={lane:session.kind,sessionId,taskId:curItem.task.id,choiceRequired:false};
  return frozen({ok:true,reason:null,session:nextSession,reconciliation:view,navigation:{...nav,sessions:nextSessions,active,returnTo}});
 }

 function activateSession(plan,rawState,sessionId){
  const nav=normalizeNavigation(plan,rawState);
  const id=runIdText(sessionId,'sessionId');
  const idx=nav.sessions.findIndex(s=>s.sessionId===id);
  check(idx!==-1,'UNKNOWN_SESSION_ID',id);
  const session=nav.sessions[idx];
  const view=inspectSessionInternal(plan,nav,session,rawState.records);
  if(view.needsReconciliation)return frozen({ok:false,reason:view.issues[0]?.code||'RECONCILIATION_REQUIRED',navigation:nav});
  if(session.status==='DONE')return frozen({ok:false,reason:'SESSION_ALREADY_DONE',navigation:nav});
  const curItem=view.items[session.index];
  if(!curItem.presented)return frozen({ok:false,reason:'PRESENTATION_REQUIRED',navigation:nav});
  const nextSession={...session,status:'ACTIVE'};
  const nextSessions=nav.sessions.map((s,i)=>i===idx?nextSession:s);
  return frozen({ok:true,reason:null,session:nextSession,navigation:{...nav,sessions:nextSessions}});
 }

 function reserveReviewTiming(plan,rawState,params){
  const nav=normalizeNavigation(plan,rawState);
  const {sessionId,taskId,timing}=object(params,'params');
  const session=nav.sessions.find(s=>s.sessionId===sessionId);
  check(nav.returnTo&&nav.active.sessionId===sessionId&&session?.taskIds[session.index]===taskId,'CURRENT_REVIEW_REQUIRED','active');
  const step=inspectSessionInternal(plan,nav,session,rawState.records);
  if(!step.canOffer||step.items[session.index].offered)return frozen({ok:false,reason:'OFFER_ALREADY_RECORDED_OR_UNAVAILABLE',navigation:nav});
  if(session.intervalRefs[taskId].timing)return frozen({ok:false,reason:'TIMING_ALREADY_RESERVED',navigation:nav});
  const interval=buildIntervalRef({timing:object(timing,'params.timing')},taskById(plan,taskId));
  const next={...session,intervalRefs:{...session.intervalRefs,[taskId]:interval}};
  return frozen({ok:true,reason:null,navigation:{...nav,sessions:nav.sessions.map(item=>item.sessionId===sessionId?next:item)}});
 }

 function advanceSession(plan,rawState,sessionId){
  const nav=normalizeNavigation(plan,rawState);
  const id=runIdText(sessionId,'sessionId');
  const idx=nav.sessions.findIndex(s=>s.sessionId===id);
  check(idx!==-1,'UNKNOWN_SESSION_ID',id);
  const session=nav.sessions[idx];
  const view=inspectSessionInternal(plan,nav,session,rawState.records);
  if(view.needsReconciliation)return frozen({ok:false,reason:view.issues[0]?.code||'RECONCILIATION_REQUIRED',navigation:nav});
  if(session.status==='DONE')return frozen({ok:false,reason:'SESSION_ALREADY_DONE',navigation:nav});
  const curItem=view.items[session.index];
  if(!curItem.answered)return frozen({ok:false,reason:'INITIAL_REQUIRED',navigation:nav});
  const nextIndex=session.index+1,done=nextIndex===session.taskIds.length;
  const nextSession={...session,index:nextIndex,status:done?'DONE':'PENDING'};
  const nextSessions=nav.sessions.map((s,i)=>i===idx?nextSession:s);
  let nextActive=nav.active;
  if(SECONDARY_LANES.includes(nav.active.lane)&&nav.active.sessionId===id){
   nextActive=done
    ?{lane:session.kind,sessionId:id,taskId:null,choiceRequired:false,readOnlyReview:true}
    :{lane:session.kind,sessionId:id,taskId:nextSession.taskIds[nextIndex],choiceRequired:false};
  }
  return frozen({ok:true,reason:null,session:nextSession,navigation:{...nav,sessions:nextSessions,active:nextActive}});
 }

 function leaveSession(plan,rawState,params){
  const nav=normalizeNavigation(plan,rawState);
  object(params,'params');
  check(params.explicitAction===true,'EXPLICIT_ACTION_REQUIRED','explicitAction');
  check(SECONDARY_LANES.includes(nav.active.lane),'NOT_IN_SECONDARY_SESSION','active.lane');
  const idx=nav.sessions.findIndex(s=>s.sessionId===nav.active.sessionId);
  check(idx!==-1,'UNKNOWN_SESSION_ID','active.sessionId');
  const session=nav.sessions[idx];
  const facts=sessionEvidence(plan,nav.scope,session,rawState.records);
  const curTaskId=session.index<session.taskIds.length?session.taskIds[session.index]:null;
  const curFact=facts.known&&curTaskId?facts.byTaskId.get(curTaskId):null;
  let nextStatus=session.status;
  if(session.status==='ACTIVE'||(session.status==='PENDING'&&(curFact?.offered||curFact?.presented||session.index>0)))nextStatus='INTERRUPTED';
  const nextSession={...session,status:nextStatus};
  const nextSessions=nav.sessions.map((s,i)=>i===idx?nextSession:s);
  const rt=nav.returnTo;
  const nextActive=expectedPrimaryActive(plan,nav.main);
  return frozen({ok:true,reason:null,session:nextSession,restoredReturnTo:rt,navigation:{...nav,sessions:nextSessions,active:nextActive,returnTo:null}});
 }

 function validateState(plan,rawState){
  try{
   const nav=normalizeNavigation(plan,rawState);
   if(rawState.records===null||rawState.records===undefined){
    const safeActive=SECONDARY_LANES.includes(nav.active.lane)?{...nav.active,taskId:null,choiceRequired:false}:nav.active;
    return frozen({status:'UNKNOWN',navigation:{...nav,active:safeActive},issues:[{code:'RECORDS_UNAVAILABLE'}]});
   }
   const view=inspectAll(plan,rawState);
   if(view.needsReconciliation){
    const issues=view.sessions.flatMap(s=>s.issues.map(i=>({...i,sessionId:s.sessionId})));
    const safeActive=SECONDARY_LANES.includes(nav.active.lane)?{...nav.active,taskId:null,choiceRequired:false}:nav.active;
    return frozen({status:'UNKNOWN',navigation:{...nav,active:safeActive},issues});
   }
   return frozen({status:'READY',navigation:nav,issues:[]});
  }catch(e){
   if(e.name!=='SessionError')throw e;
   return frozen({status:'INVALID',navigation:null,issues:[{code:e.code,path:e.path}]});
  }
 }

 return Object.freeze({compile,inspectSession,inspectAll,stepAt,canOfferTask,createSession,repeatSession,resumeSession,activateSession,reserveReviewTiming,advanceSession,leaveSession,validateState});
});
