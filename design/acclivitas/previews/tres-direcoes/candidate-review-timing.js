// Review intervals are local clock readings derived from the append-only journal.
(function(root,factory){
 'use strict';
 if(typeof module==='object'&&module.exports)module.exports=factory();
 else root.AcclivitasCandidateReviewTiming=factory();
})(typeof globalThis==='object'?globalThis:this,function(){
 'use strict';
 const policyVersion='public-review-local-1';
 const dayMs=86400000;
 const primaryStages=new Set(['GUIDED','RECOVERY','APPLICATION','REVIEW']);
 const scopeFields=['profile','courseId','language','level','courseVersion','contentHash','policyVersion'];
 const sameScope=(a,b)=>scopeFields.every(field=>a?.[field]===b[field]);
 const offerKey=id=>JSON.stringify([...scopeFields.map(field=>id[field]),id.opportunityId]);
 const taskFor=(catalog,record)=>catalog.tasks[record?.identity.itemId]?.initial;
 const timeBasis='LOCAL_WALL_UNVERIFIED';
 const contextOf=(event,records,exposures)=>event.type==='OFFER'?event.data.identity:
  event.type==='EXPOSURE'?event.data.context:
  event.type==='EXPOSURE_PRESENTED'?exposures.get(event.data.exposureId)?.data.context:
  records.get(event.data.key)?.identity;
 function covers(review,source,knowledgeId){
  return source&&source.effectiveModality===review.effectiveModality&&source.format!=='COPY'&&
   source.assessedKnowledgeIds.includes(knowledgeId)&&source.objectiveIds.some(id=>review.objectiveIds.includes(id));
 }
 function anchorsFor(catalog,task,events,records){
  const latest=new Map();
  for(const event of events){
   if(event.type!=='SUBMIT')continue;
   const record=records.get(event.data.key),source=taskFor(catalog,record);
   if(!record?.initial||record.initial.at!==event.at||!primaryStages.has(source?.stage))continue;
   for(const id of task.assessedKnowledgeIds)if(covers(task,source,id))latest.set(id,event.id);
  }
  return task.assessedKnowledgeIds.map(knowledgeId=>({knowledgeId,eventId:latest.get(knowledgeId)||null}));
 }
 function capture({catalog,task,scope,opportunityKey,events,opportunities}){
  const records=new Map(opportunities.filter(r=>sameScope(r.identity,scope)).map(r=>[r.key,r]));
  if(!task.review||records.has(opportunityKey))return null;
  return {policyVersion,cutoffEventId:events.at(-1)?.id||null,
   anchors:anchorsFor(catalog,task,events,records)};
 }
 function observations(events,records,scope,review,knowledgeId,catalog,opportunityKey,from,to,first){
  const exposures=new Map(),confirmations=new Map();
  let presented=0,lastConfirmed=null,possible=0;
  const relevant=record=>record&&(record.identity.familyId===review.familyId||
   covers(review,taskFor(catalog,record),knowledgeId));
  for(let i=from+1;i<=to;i++){
   const e=events[i];
   if(e.type==='EXPOSURE'&&sameScope(e.data.context,scope)){
    if(e.data.intent==='STIMULUS'&&e.data.effect==='NONE'&&e.data.opportunityKey===opportunityKey)continue;
    if(e.data.familyId===review.familyId||relevant(records.get(e.data.opportunityKey)))exposures.set(e.id,e);
   }
   if(e.type==='EXPOSURE_PRESENTED'&&exposures.has(e.data.exposureId)&&!confirmations.has(e.data.exposureId)){
    confirmations.set(e.data.exposureId,e);
    if(i<first)lastConfirmed=e.at;
   }
   if(e.type==='TRANSITION'&&e.data.phase==='PRESENTED'&&e.data.key!==opportunityKey&&relevant(records.get(e.data.key))){
    presented++;
    if(i<first)lastConfirmed=e.at;
   }
  }
  for(const id of exposures.keys())if(!confirmations.has(id))possible++;
  const confirmed=presented+confirmations.size;
  return {state:confirmed?'RECORDED':possible?'POSSIBLE':'UNKNOWN',
   coverage:'UNKNOWN',confirmed,possible,
   elapsedFromLastConfirmedExposureToFirstPresentationMs:lastConfirmed===null?null:events[first].at-lastConfirmed};
 }
 function measure({catalog,task,scope,opportunityKey,timing,events,opportunities,persisted}){
  if(!task.review)return null;
  const requestedDelayDays=task.review.requestedDelayDays;
  const base={timeBasis,requestedDelayDays,policyVersion};
  const result=(state,reason)=>({...base,state,reason,
   components:task.assessedKnowledgeIds.map(knowledgeId=>({knowledgeId,modality:task.effectiveModality,state,reason}))});
  if(!persisted||timing?.policyVersion!==policyVersion)return result('UNKNOWN','TIMING_REFERENCE_UNAVAILABLE');
  const firstOffer=events.findIndex(e=>e.type==='OFFER'&&offerKey(e.data.identity)===opportunityKey);
  if(firstOffer<0)return result('UNKNOWN','NOT_PRESENTED');
  const present=events.findIndex((e,i)=>i>firstOffer&&e.type==='TRANSITION'&&e.data.phase==='PRESENTED'&&e.data.key===opportunityKey);
  if(present<0)return result('UNKNOWN','NOT_PRESENTED');
  const cutoff=timing.cutoffEventId===null?-1:events.findIndex(e=>e.id===timing.cutoffEventId);
  if((cutoff<0&&timing.cutoffEventId!==null)||cutoff>=firstOffer)return result('UNKNOWN','ANCHOR_SNAPSHOT_UNVERIFIED');
  const records=new Map(opportunities.filter(r=>sameScope(r.identity,scope)).map(r=>[r.key,r]));
  const expected=anchorsFor(catalog,task,events.slice(0,cutoff+1),records);
  if(!Array.isArray(timing.anchors)||timing.anchors.length!==expected.length||
   expected.some((anchor,i)=>anchor.knowledgeId!==timing.anchors[i]?.knowledgeId||anchor.eventId!==timing.anchors[i]?.eventId)){
   return result('UNKNOWN','ANCHOR_SNAPSHOT_UNVERIFIED');
  }
  const submitted=events.findIndex((e,i)=>i>present&&e.type==='SUBMIT'&&e.data.key===opportunityKey);
  const end=submitted<0?present:submitted;
  const indexById=new Map(events.map((event,i)=>[event.id,i]));
  const exposures=new Map(events.filter(event=>event.type==='EXPOSURE').map(event=>[event.id,event]));
  const components=expected.map(({knowledgeId,eventId})=>{
   const component={knowledgeId,modality:task.effectiveModality};
   if(eventId===null)return {...component,state:'UNKNOWN',reason:'NO_MATCHING_PRIOR_RESPONSE'};
   const from=indexById.get(eventId);
   const dated=events.slice(from,end+1).filter(event=>sameScope(contextOf(event,records,exposures),scope));
   if(dated.some((event,i)=>!Number.isFinite(event.at)||event.at<0||i>0&&event.at<dated[i-1].at)){
    return {...component,state:'TIME_INCONSISTENT',reason:'CLOCK_REGRESSION'};
   }
   const elapsedToFirstPresentationMs=events[present].at-events[from].at;
   const state=elapsedToFirstPresentationMs<requestedDelayDays*dayMs?'EARLY_PRACTICE_LOCAL':'RETURN_RECORDED_LOCAL';
   const anchorRecord=records.get(events[from].data.key);
   return {...component,state,reason:null,elapsedToFirstPresentationMs,
    elapsedToSubmitMs:submitted<0?null:events[submitted].at-events[from].at,
    anchorStage:taskFor(catalog,anchorRecord).stage,anchorEvaluationOrigin:anchorRecord.initial.evaluation.origin,
    intermediateExposure:observations(events,records,scope,task,knowledgeId,catalog,opportunityKey,from,end,present)};
  });
  const states=new Set(components.map(component=>component.state));
  return {...base,state:states.size===1?components[0].state:states.size?'VARIES_BY_COMPONENT':'UNKNOWN',components};
 }
 return Object.freeze({capture,measure,policyVersion});
});
