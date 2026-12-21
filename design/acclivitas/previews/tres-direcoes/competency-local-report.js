// Export authored item references and counts. Keep journal identifiers and answers local.
(function(root,factory){
 'use strict';
 if(typeof module==='object'&&module.exports)module.exports=factory(require('./candidate-review-timing.js'));
 else root.AcclivitasCompetencyLocalReport=factory(root.AcclivitasCandidateReviewTiming);
})(typeof globalThis==='object'?globalThis:this,function(Timing){
 'use strict';
 const lanes={
  MAIN:'Percurso principal',HELPER:'Atividades de apoio',OPTIONAL_PRACTICE:'Práticas opcionais',
  SYNTHESIS:'Mensagem completa',PUBLIC_REVIEW:'Revisões da unidade',
  OPTIONAL_PUBLIC_REVIEW:'Revisões adicionais',ALTERNATIVE_PRACTICE:'Outra forma de praticar',
  UNATTRIBUTED:'Registros sem rota identificada'
 };
 function create({scope,catalog,navigation,store}){
  const byLane=new Map(Object.keys(lanes).map(lane=>[lane,[]]));
  const helpers=new Set(catalog.routes.map(route=>route.helperTaskId));
  const optionals=new Set(catalog.optionalPracticeIds);
  const byOpportunity=new Map(),sessionRefs=new Map();
  const sessionsByLane=new Map();
  const choices=Object.entries(navigation.main.routeSelections).map(([groupId,itemId])=>({groupId,itemId}));
  for(const [index,session] of navigation.sessions.entries()){
   sessionRefs.set(session.sessionId,'session-'+(index+1));
   const sameKind=sessionsByLane.get(session.kind)||[];
   sameKind.push(session);
   sessionsByLane.set(session.kind,sameKind);
   for(const attempt of session.attemptRefs)byOpportunity.set(attempt.opportunityKey,session);
  }
  const opportunities=store.list(scope),events=store.snapshot().events;
  const saved=store.persistence().saved;
  for(const {identity,key} of opportunities){
   const session=byOpportunity.get(key),item=identity.itemId;
   let lane=session?.kind;
   if(!lane){
    lane='UNATTRIBUTED';
    if(identity.opportunityId===navigation.main.runId+':'+item){
     if(item===catalog.synthesis.id)lane='SYNTHESIS';
     else if(helpers.has(item))lane='HELPER';
     else if(optionals.has(item))lane='OPTIONAL_PRACTICE';
     else lane='MAIN';
    }
   }
   byLane.get(lane).push({key,session,item});
  }
  const sections=[];
  for(const [lane,rows] of byLane){
   const laneSessions=sessionsByLane.get(lane)||[];
   if(!rows.length&&!laneSessions.length)continue;
   const details=store.exportReport(scope,{opportunityKeys:rows.map(row=>row.key)});
   const offeredBySession=new Map();
   const measuredSessions=new Set();
   details.opportunities=details.opportunities.map((entry,index)=>{
    const {session,item,key}=rows[index];
    if(!session)return entry;
    const sessionReference=sessionRefs.get(session.sessionId);
    const references=offeredBySession.get(sessionReference)||[];
    references.push(entry.reference);
    offeredBySession.set(sessionReference,references);
    const task=catalog.tasks[item]?.initial;
    const timing=task?.review?Timing.measure({scope,catalog,task,opportunityKey:key,
     timing:session.intervalRefs?.[item]?.timing,events,opportunities,persisted:saved}):null;
    if(timing&&timing.state!=='UNKNOWN')measuredSessions.add(session.sessionId);
    return {...entry,sessionReference,...(timing?{reviewTiming:timing}:{})};
   });
   sections.push({lane,totals:details.totals,opportunities:details.opportunities,
    ...(lane==='MAIN'?{routeChoices:choices}:{}),
    ...(laneSessions.length?{sessions:laneSessions.map(session=>({
     reference:sessionRefs.get(session.sessionId),kind:session.kind,status:session.status,
     taskIds:[...session.taskIds],groupId:session.groupId,
     repeatOfSessionReference:sessionRefs.get(session.repeatOfSessionId)||null,
     opportunities:offeredBySession.get(sessionRefs.get(session.sessionId))||[],
     intervalState:measuredSessions.has(session.sessionId)?'PER_OPPORTUNITY':'UNKNOWN',timeBasis:'LOCAL_WALL_UNVERIFIED'
    }))}:{})});
  }
  const {courseId,language,level,courseVersion,contentHash,policyVersion}=scope;
  return {schemaVersion:2,kind:'LOCAL_COMPETENCY_EVIDENCE_REPORT',
   scope:{courseId,language,level,courseVersion,contentHash,policyVersion},
   persistence:store.persistence(),sections};
 }
 function select(report,selectedLanes){
  return {...report,sections:report.sections.filter(section=>selectedLanes.includes(section.lane))};
 }
 return Object.freeze({create,select,lanes:Object.freeze(lanes)});
});
