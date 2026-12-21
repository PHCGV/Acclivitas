// Navigation persistence only. The evidence journal remains the owner of answers.
(function(root,factory){
 'use strict';
 if(typeof module==='object'&&module.exports)module.exports=factory(require('./candidate-navigation.js'),require('./candidate-sessions.js'));
 else root.AcclivitasNavigationState=factory(root.AcclivitasCandidateNavigation,root.AcclivitasCandidateSessions);
})(typeof globalThis==='object'?globalThis:this,function(N,S){
 'use strict';
 const fields=['profile','courseId','language','level','courseVersion','contentHash','policyVersion'];
 const sessionActions={
  create:S.createSession,repeat:S.repeatSession,resume:S.resumeSession,
  activate:S.activateSession,reserveTiming:S.reserveReviewTiming,advance:S.advanceSession,leave:S.leaveSession
 };
 const copy=x=>JSON.parse(JSON.stringify(x));
 function create({plan,sessionPlan,scope,storage,records,id,legacyScope}){
  scope=copy(scope);
  const key='acclivitas.preview.competencyNavigation.v2:'+JSON.stringify(fields.map(k=>scope[k]));
  const legacyKey=`acclivitas.preview.competencyCursor.v1:${scope.language}:${scope.contentHash}`;
  let raw=null,legacyRaw=null,navigation=null,status='INVALID',reason=null,saved=false,blocked=false,pending=null;
  const state=(main,recs)=>({runId:main.runId,scope,routeSelections:main.routeSelections||{},records:recs});
  function resolveActive(m,next,recs){
   if(m.stage==='main'){
    const step=N.stepAt(plan,state(next.main,recs),m.index);
    next.active.taskId=step.kind==='TASK'?step.task.id:null;
    next.active.choiceRequired=step.kind==='CHOICE_REQUIRED';
    return;
   }
   next.active.choiceRequired=false;
   next.active.taskId=m.stage==='helper'
    ?plan.supportRoutes.find(r=>r.originTaskId===plan.sequence[m.index]).helperTaskId
    :m.stage==='optional'?m.optionalTaskId
    :m.stage==='synthesis'?plan.synthesisEntry.synthesisId
    :null;
  }
  function validate(value,recs=records()){
   if(!value||value.schemaVersion!==2||value.navigationContractVersion!==1||!fields.every(k=>value.scope?.[k]===scope[k])||!Array.isArray(value.sessions)||!Object.hasOwn(value,'returnTo'))throw Error('INVALID_NAVIGATION');
   if(!value.main||typeof value.main!=='object'||Array.isArray(value.main)||!value.main.routeSelections||typeof value.main.routeSelections!=='object'||Array.isArray(value.main.routeSelections))throw Error('INVALID_NAVIGATION');
   const m=value.main,probe=N.migrateV1(plan,{cursor:{schemaVersion:1,runId:m?.runId,index:m?.index,stage:m?.stage,...(m?.optionalTaskId===undefined?{}:{optionalTaskId:m.optionalTaskId})},scope,legacyScope:scope,records:recs});
   if(probe.status==='INVALID')throw Error('INVALID_NAVIGATION');
   const view=N.inspect(plan,state(m,recs));
   if(view.needsReconciliation||view.groups.some(g=>(g.slotIndex<m.index||['done','synthesis'].includes(m.stage))&&g.provenTaskIds.length!==1)){
    const unknownNav=copy(probe.navigation);
    unknownNav.active.taskId=null;
    unknownNav.active.choiceRequired=false;
    return {status:'UNKNOWN',navigation:unknownNav,reason:'RECORDS_NEED_RECONCILIATION'};
   }
   const next=copy(probe.navigation);next.main.routeSelections={...m.routeSelections};
   for(const g of view.groups)if(g.selectedTaskId)next.main.routeSelections[g.id]=g.selectedTaskId;
   resolveActive(m,next,recs);
   if(value.sessions.length===0&&value.returnTo===null){
    return {status:'READY',navigation:next,reason:null};
   }
   if(!sessionPlan)throw Error('SESSION_PLAN_REQUIRED');
   const active=value.returnTo===null?next.active:value.active;
   const checked=S.validateState(sessionPlan,{...next,active,sessions:value.sessions,returnTo:value.returnTo,records:recs});
   if(checked.status==='READY'&&checked.navigation.sessions.some(s=>s.kind==='ALTERNATIVE_PRACTICE'&&!view.groups.find(g=>g.id===s.groupId)?.locked)){
    return {status:'UNKNOWN',navigation:null,reason:'MAIN_ROUTE_NOT_LOCKED'};
   }
   return {status:checked.status,navigation:checked.navigation,reason:checked.issues[0]?.code||null};
  }
  function result(){return {status,reason,saved,navigation:navigation?copy(navigation):null,key,legacyKey};}
  function check(){
   if(blocked)return false;
   try{
    const current=storage.getItem(key),currentLegacy=storage.getItem(legacyKey);
    if(currentLegacy!==legacyRaw){blocked=true;saved=false;reason='STORAGE_CHANGED';return false;}
    // A failed verification read does not imply that setItem failed to commit.
    // Recognize only the exact pending bytes from this instance, never merge.
    if(pending&&current===pending.text){
     const recovered=validate(pending.navigation);
     raw=current;navigation=recovered.navigation;status=recovered.status;reason=recovered.reason;saved=status==='READY';pending=null;
     return status==='READY';
    }
    if(current!==raw){blocked=true;saved=false;reason='STORAGE_CHANGED';return false;}
    pending=null;return true;
   }
   catch(_){blocked=true;saved=false;reason='READ_FAILED';return false;}
  }
  function commit(next){
   const text=JSON.stringify(next);pending={text,navigation:next};storage.setItem(key,text);
   if(storage.getItem(key)!==text)throw Error('WRITE_NOT_RETAINED');
   raw=text;navigation=next;pending=null;saved=true;reason=null;
  }
  function reconcile(recs){
   const current=validate(navigation,recs);
   if(current.status==='READY')return true;
   status=current.status;navigation=current.navigation;reason=current.reason;saved=false;
   return false;
  }
  function write(main){
   if(status!=='READY'||!check())return result();
   try{
    if(main?.runId!==navigation.main.runId){saved=false;reason='RUN_ID_CHANGE_FORBIDDEN';return result();}
    const recs=records();
    if(!reconcile(recs))return result();
    if(navigation.returnTo!==null){saved=false;reason='SECONDARY_SESSION_ACTIVE';return result();}
    const priorView=N.inspect(plan,state(navigation.main,recs));
    const next=validate({...navigation,main:copy(main)},recs);
    if(next.status!=='READY'){
     const droppedLocked=priorView.groups.find(g=>g.locked&&main?.routeSelections?.[g.id]!==g.selectedTaskId);
     saved=false;reason=droppedLocked?'ROUTE_LOCKED':next.reason;return result();
    }
    // Validate the transition from the retained selection, not only its target.
    for(const group of plan.groups){
     const prior=priorView.groups.find(g=>g.id===group.id);
     const target=next.navigation.main.routeSelections[group.id];
     if(prior?.locked&&target!==prior.selectedTaskId){saved=false;reason='ROUTE_LOCKED';return result();}
     if(target!==undefined&&target!==navigation.main.routeSelections[group.id]){
      const decision=N.choose(plan,state(navigation.main,recs),group.id,target);
      if(!decision.ok){saved=false;reason=decision.reason;return result();}
     }
    }
    commit(next.navigation);
   }catch(_){saved=false;reason='WRITE_FAILED';}
   return result();
  }
  function session(action,params){
   if(status!=='READY'||!check())return result();
   if(!sessionPlan||!Object.hasOwn(sessionActions,action)){saved=false;reason='INVALID_SESSION_ACTION';return result();}
   try{
    const recs=records();
    if(!reconcile(recs))return result();
    if(['activate','advance'].includes(action)&&(!navigation.returnTo||navigation.active.sessionId!==params)){
     saved=false;reason='SECONDARY_SESSION_REQUIRED';return result();
    }
    const transition=sessionActions[action](sessionPlan,{...navigation,records:recs},params);
    if(!transition.ok){saved=false;reason=transition.reason;return result();}
    const next=validate(transition.navigation,recs);
    if(next.status!=='READY'){saved=false;reason=next.reason;return result();}
    try{commit(next.navigation);}
    catch(error){
     const expected=pending;
     if(!expected||!check()||raw!==expected.text)throw error;
    }
    return {...result(),restoredReturnTo:transition.restoredReturnTo||null};
   }catch(error){saved=false;reason=error.name==='SessionError'?error.code:'WRITE_FAILED';return result();}
  }
  try{
   raw=storage.getItem(key);legacyRaw=storage.getItem(legacyKey);
   if(raw!==null){const next=validate(JSON.parse(raw));navigation=next.navigation;status=next.status;reason=next.reason;saved=status==='READY';}
   else{
    const cursor=legacyRaw===null?{schemaVersion:1,runId:id(),index:0,stage:'main'}:JSON.parse(legacyRaw);
    const next=N.migrateV1(plan,{cursor,scope,legacyScope:legacyRaw===null?scope:legacyScope,records:records()});
    status=next.status;navigation=next.navigation?copy(next.navigation):null;reason=status==='READY'?null:next.issues[0]?.code||'INVALID_NAVIGATION';
    if(status==='READY')write(navigation.main);
   }
  }catch(_){blocked=true;status='INVALID';saved=false;reason='INVALID_OR_UNREADABLE_NAVIGATION';}
  return Object.freeze({result,check,write,session});
 }
 return Object.freeze({create});
});
