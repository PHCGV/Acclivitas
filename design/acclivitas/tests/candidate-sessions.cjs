'use strict';
const {test}=require('node:test');
const assert=require('node:assert/strict');
const fs=require('node:fs');
const path=require('node:path');
const vm=require('node:vm');

const preview=path.resolve(__dirname,'../previews/tres-direcoes');
const S=require(path.join(preview,'candidate-sessions.js'));
const E=require(path.join(preview,'learning-evidence.js'));

function loadCatalog(){
 const ctx={};
 vm.runInNewContext(fs.readFileSync(path.join(preview,'competency-catalog.js'),'utf8'),ctx);
 return JSON.parse(JSON.stringify(ctx.AcclivitasCompetencyCatalog));
}
const CATALOG=loadCatalog();
const clone=x=>JSON.parse(JSON.stringify(x));
function freeze(x){if(x&&typeof x==='object'){Object.values(x).forEach(freeze);Object.freeze(x);}return x;}

function specFromCatalog(data){
 return {
  unitId:data.unitId,language:data.language,candidateVersion:data.candidateVersion,contentHash:data.contentHash,
  sequence:data.sequence,contentIds:Object.keys(data.contents),
  tasks:Object.values(data.tasks).map(t=>t.initial),
  groups:data.alternativeRouteGroups||[],
  optionalPracticeIds:data.optionalPracticeIds||[],
  supportRoutes:data.routes||[],
  synthesisEntry:data.synthesisEntry,
  reviewIds:data.reviewIds||[],
  optionalReviewIds:data.optionalReviewIds||[]
 };
}

function scopeFor(plan,extra={}){
 return {profile:'preview:competency:'+plan.language,courseId:plan.unitId,language:plan.language,level:'A1',
  courseVersion:plan.candidateVersion,contentHash:plan.contentHash,policyVersion:'competency-preview-1',...extra};
}

function baseNav(plan,extra={}){
 const scope=scopeFor(plan);
 return {
  schemaVersion:2,
  navigationContractVersion:1,
  scope,
  main:{runId:'main-run-1',index:0,stage:'main',routeSelections:{}},
  active:{lane:'MAIN',sessionId:'main-run-1',taskId:null,choiceRequired:false},
  sessions:[],
  returnTo:null,
  ...extra
 };
}

function journalFor(plan,scope=scopeFor(plan)){
 const store=E.createStore({storage:null,now:()=>100});
 let seq=0;
 const cmd=()=>`cmd-${++seq}`;
 return {
  store,
  offer(sessionId,taskId,overrideScope=scope){
   const t=plan.tasks.find(x=>x.id===taskId),id=sessionId+':'+taskId;
   return store.offer(cmd(),{...overrideScope,opportunityId:id,attemptId:id,itemId:taskId,familyId:t.familyId,objectiveIds:t.objectiveIds,
    format:t.format,plannedModality:t.plannedModality,effectiveModality:t.effectiveModality,mode:t.mode,historyKnown:false,mayClaimNewIndependent:false}).value.key;
  },
  present:key=>store.transition(cmd(),key,'PRESENTED'),
  draft:(key,draft)=>store.saveDraft(cmd(),key,draft),
  submit(key,task){
   const draft=task.format==='CHOICE'?{choiceIndex:0,choiceId:'opt-0'}:{text:'fictitious response'};
   return store.submit(cmd(),key,{response:draft,evaluation:{origin:'UNASSESSED',decision:'NOT_ASSESSED',objectiveIds:[]}});
  },
  expose:(key,familyId,intent='STIMULUS',effect='NONE',level=0)=>store.authorizeExposure(cmd(),{context:scope,opportunityKey:key,familyId,contentId:'synthetic-stimulus',intent,effect,level}),
  records:()=>({opportunities:store.list(),exposureEvents:store.snapshot().events.filter(e=>e.type==='EXPOSURE')})
 };
}

const withRecords=(nav,j)=>({...nav,records:j.records()});

test('compiles all 7 catalogs with exact 91 main + 3 FR optional public reviews and zero leaked payloads',()=>{
 let totalMain=0,totalOpt=0;
 for(const [lang,raw] of Object.entries(CATALOG)){
  const spec=specFromCatalog(raw);
  spec.tasks[0].authorOnly={secret:'LEAK_MARKER'};
  spec.tasks[0].scenarioPt='LEAK_SCENARIO';
  const plan=S.compile(freeze(spec));
  totalMain+=plan.reviewIds.length;
  totalOpt+=plan.optionalReviewIds.length;
  assert.equal(plan.language,lang);
  assert.equal(JSON.stringify(plan).includes('LEAK_MARKER'),false);
  assert.equal(JSON.stringify(plan).includes('LEAK_SCENARIO'),false);

  const emptyRecords={opportunities:[],exposureEvents:[]};
  const st=baseNav(plan);
  const created=S.createSession(plan,freeze({...st,records:emptyRecords}),{kind:'PUBLIC_REVIEW',sessionId:'rev-'+lang,explicitAction:true});
  assert.equal(created.ok,true);
  assert.deepEqual(created.session.taskIds,plan.reviewIds);
  assert.equal(created.session.status,'PENDING');
  assert.equal(created.session.intervalRefs[plan.reviewIds[0]].intervalState,'UNKNOWN');
  assert.equal('records' in created.navigation,false);

  if(lang==='fr'){
   const optCreated=S.createSession(plan,{...created.navigation,records:emptyRecords},{kind:'OPTIONAL_PUBLIC_REVIEW',sessionId:'opt-rev-fr',explicitAction:true});
   assert.equal(optCreated.ok,true);
   assert.deepEqual(optCreated.session.taskIds,plan.optionalReviewIds);
  }else{
   assert.throws(()=>S.createSession(plan,{...created.navigation,records:emptyRecords},{kind:'OPTIONAL_PUBLIC_REVIEW',sessionId:'opt-rev-'+lang,explicitAction:true}),{code:'EMPTY_OPTIONAL_REVIEW_ALLOWLIST'});
  }
 }
 assert.equal(totalMain,91);
 assert.equal(totalOpt,3);
});

test('executes all 94 public review tasks across the 7 catalogs without mutating main or claiming interval/NEW',()=>{
 let executed=0;
 for(const [lang,raw] of Object.entries(CATALOG)){
  const plan=S.compile(specFromCatalog(raw));
  const j=journalFor(plan);
  const lists=[['PUBLIC_REVIEW',plan.reviewIds]];
  if(lang==='fr')lists.push(['OPTIONAL_PUBLIC_REVIEW',plan.optionalReviewIds]);
  let nav=baseNav(plan);
  for(const [kind,list] of lists){
   const sid=`run-${lang}-${kind.toLowerCase().replace(/_/g,'-')}`;
   nav=S.createSession(plan,withRecords(nav,j),{kind,sessionId:sid,explicitAction:true,enter:true}).navigation;
   for(let i=0;i<list.length;i++){
    const step=S.stepAt(plan,withRecords(nav,j),sid);
    assert.equal(step.kind,'TASK');
    assert.equal(step.task.id,list[i]);
    const k=j.offer(sid,list[i]);
    j.present(k);
    if(i===0)nav=S.activateSession(plan,withRecords(nav,j),sid).navigation;
    j.submit(k,step.task);
    nav=S.advanceSession(plan,withRecords(nav,j),sid).navigation;
    executed++;
   }
   const view=S.inspectSession(plan,withRecords(nav,j),sid);
   assert.equal(view.status,'DONE');
   assert.equal(view.canReadOnlyReview,true);
   assert.equal(view.mustNotSubmitOrRescue,true);
   assert.equal(view.intervalState,'UNKNOWN');
   nav=S.leaveSession(plan,withRecords(nav,j),{explicitAction:true}).navigation;
   assert.equal(nav.main.runId,'main-run-1');
  }
 }
 assert.equal(executed,94);
});

test('rejects RECOVERY, optionalPracticeIds, helper, sequence items and unlisted review metadata from review allowlists',()=>{
 const enSpec=specFromCatalog(CATALOG.en);
 const recoveryId=enSpec.tasks.find(t=>t.stage==='RECOVERY'&&t.mode==='REVIEW').id;
 assert.throws(()=>S.compile({...clone(enSpec),reviewIds:[...enSpec.reviewIds,recoveryId]}),{code:'INVALID_REVIEW_STAGE'});

 const missingMetaSpec=clone(enSpec);
 delete missingMetaSpec.tasks.find(t=>t.id===enSpec.reviewIds[0]).review;
 assert.throws(()=>S.compile(missingMetaSpec),{code:'MISSING_REVIEW_METADATA'});

 const withFakeMeta=clone(enSpec);
 withFakeMeta.tasks.find(t=>t.id===recoveryId).review=clone(withFakeMeta.tasks.find(t=>t.id===enSpec.reviewIds[0]).review);
 assert.throws(()=>S.compile({...clone(withFakeMeta),reviewIds:[...enSpec.reviewIds,recoveryId]}),{code:'INVALID_REVIEW_STAGE'});
 assert.throws(()=>S.compile(withFakeMeta),{code:'UNLISTED_REVIEW_METADATA'});

 const helperId=enSpec.supportRoutes[0].helperTaskId;
 assert.throws(()=>S.compile({...clone(enSpec),reviewIds:[...enSpec.reviewIds,helperId]}),{code:'INVALID_REVIEW_STAGE'});

 const frSpec=specFromCatalog(CATALOG.fr);
 const frPlan=S.compile(frSpec);
 const empty={opportunities:[],exposureEvents:[]};
 const frSt={...baseNav(frPlan),records:empty};
 assert.throws(()=>S.createSession(frPlan,frSt,{kind:'PUBLIC_REVIEW',sessionId:'bad-1',taskIds:[frSpec.optionalReviewIds[0]],explicitAction:true}),{code:'TASK_NOT_IN_REVIEW_ALLOWLIST'});
 assert.throws(()=>S.createSession(frPlan,frSt,{kind:'OPTIONAL_PUBLIC_REVIEW',sessionId:'bad-2',taskIds:[frSpec.reviewIds[0]],explicitAction:true}),{code:'TASK_NOT_IN_REVIEW_ALLOWLIST'});
 assert.throws(()=>S.createSession(frPlan,frSt,{kind:'PUBLIC_REVIEW',sessionId:'bad-3',taskIds:[frSpec.optionalPracticeIds[0]],explicitAction:true}),{code:'TASK_NOT_IN_REVIEW_ALLOWLIST'});
 assert.throws(()=>S.createSession(frPlan,frSt,{kind:'PUBLIC_REVIEW',sessionId:'bad-4',taskIds:[frSpec.reviewIds[1],frSpec.reviewIds[0]],explicitAction:true}),{code:'REVIEW_ORDER_MISMATCH'});
 assert.throws(()=>S.compile({...clone(frSpec),optionalReviewIds:[...frSpec.optionalReviewIds,frSpec.reviewIds[0]]}),{code:'REVIEW_LIST_OVERLAP'});

 const jaPlan=S.compile(specFromCatalog(CATALOG.ja));
 assert.throws(()=>S.createSession(jaPlan,{...baseNav(jaPlan),records:empty},{kind:'PUBLIC_REVIEW',sessionId:'bad-ja',taskIds:['JA00-G-copy'],explicitAction:true}),{code:'TASK_NOT_IN_REVIEW_ALLOWLIST'});
 const koPlan=S.compile(specFromCatalog(CATALOG.ko));
 assert.throws(()=>S.createSession(koPlan,{...baseNav(koPlan),records:empty},{kind:'PUBLIC_REVIEW',sessionId:'bad-ko',taskIds:['KO00-G-copy'],explicitAction:true}),{code:'TASK_NOT_IN_REVIEW_ALLOWLIST'});
});

test('fixes PENDING session before offer, offers only current task, requires presentation and real initial to advance',()=>{
 const plan=S.compile(specFromCatalog(CATALOG.en));
 const j=journalFor(plan);
 const nav0=baseNav(plan);
 assert.throws(()=>S.createSession(plan,withRecords(nav0,j),{kind:'PUBLIC_REVIEW',sessionId:'rev-1',explicitAction:false}),{code:'EXPLICIT_ACTION_REQUIRED'});
 assert.throws(()=>S.createSession(plan,withRecords(nav0,j),{kind:'PUBLIC_REVIEW',sessionId:'main-run-1',explicitAction:true}),{code:'SESSION_RUN_ID_COLLISION'});

 const created=S.createSession(plan,withRecords(nav0,j),{kind:'PUBLIC_REVIEW',sessionId:'rev-1',explicitAction:true,enter:true});
 assert.equal(created.ok,true);
 assert.equal(created.session.status,'PENDING');
 assert.equal(created.navigation.active.lane,'PUBLIC_REVIEW');
 assert.equal(created.navigation.active.taskId,plan.reviewIds[0]);

 const step0=S.stepAt(plan,withRecords(created.navigation,j),'rev-1');
 assert.equal(step0.kind,'TASK');
 assert.equal(step0.canOffer,true);
 assert.equal(S.canOfferTask(plan,withRecords(created.navigation,j),'rev-1',plan.reviewIds[0]),true);
 assert.equal(S.canOfferTask(plan,withRecords(created.navigation,j),'rev-1',plan.reviewIds[1]),false);

 const actBefore=S.activateSession(plan,withRecords(created.navigation,j),'rev-1');
 assert.equal(actBefore.ok,false);assert.equal(actBefore.reason,'PRESENTATION_REQUIRED');
 const advBefore=S.advanceSession(plan,withRecords(created.navigation,j),'rev-1');
 assert.equal(advBefore.ok,false);assert.equal(advBefore.reason,'INITIAL_REQUIRED');

 const k0=j.offer('rev-1',plan.reviewIds[0]);
 assert.equal(S.activateSession(plan,withRecords(created.navigation,j),'rev-1').ok,false);
 j.present(k0);
 j.draft(k0,{text:'draft only'});
 const activated=S.activateSession(plan,withRecords(created.navigation,j),'rev-1');
 assert.equal(activated.ok,true);
 assert.equal(activated.session.status,'ACTIVE');
 assert.equal(S.advanceSession(plan,withRecords(activated.navigation,j),'rev-1').reason,'INITIAL_REQUIRED');

 const kForeign=j.offer('rev-1',plan.reviewIds[0],scopeFor(plan,{profile:'other-profile'}));
 j.present(kForeign);
 j.submit(kForeign,step0.task);
 assert.equal(S.advanceSession(plan,withRecords(activated.navigation,j),'rev-1').reason,'INITIAL_REQUIRED');

 j.submit(k0,step0.task);
 const advanced=S.advanceSession(plan,withRecords(activated.navigation,j),'rev-1');
 assert.equal(advanced.ok,true);
 assert.equal(advanced.session.index,1);
 assert.equal(advanced.session.status,'PENDING');
 assert.equal(advanced.navigation.active.taskId,plan.reviewIds[1]);
 assert.equal(S.canOfferTask(plan,withRecords(advanced.navigation,j),'rev-1',plan.reviewIds[0]),false);
 assert.equal(S.canOfferTask(plan,withRecords(advanced.navigation,j),'rev-1',plan.reviewIds[1]),true);
});

test('supports interruption, reload reconciliation, resumption with preserved IDs, and one-frame return without recursion',()=>{
 const plan=S.compile(specFromCatalog(CATALOG.en));
 const j=journalFor(plan);
 const main={runId:'main-run-1',index:2,stage:'main',routeSelections:{'EN02-application-route':'EN02-A-read'}};
 const nav0=baseNav(plan,{main,active:{lane:'MAIN',sessionId:'main-run-1',taskId:'EN01-G',choiceRequired:false}});

 const created=S.createSession(plan,withRecords(nav0,j),{kind:'PUBLIC_REVIEW',sessionId:'rev-int',explicitAction:true,enter:true,
  presentation:{focusSelector:'#prompt-title',editorSelector:'#draft-box',scrollTop:120,scrollLeft:0,editorScrollTop:48,editorScrollLeft:12,selectionStart:2,selectionEnd:5,selectionDirection:'forward'}});
 const k0=j.offer('rev-int',plan.reviewIds[0]);
 j.present(k0);
 j.draft(k0,{text:'unsaved-in-journal-only'});
 const navActive=S.activateSession(plan,withRecords(created.navigation,j),'rev-int').navigation;

 assert.throws(()=>S.createSession(plan,withRecords(navActive,j),{kind:'ALTERNATIVE_PRACTICE',groupId:'EN02-application-route',taskId:'EN02-A-write',sessionId:'alt-nested',explicitAction:true,enter:true}),{code:'RECURSIVE_DETOUR_FORBIDDEN'});

 const left=S.leaveSession(plan,withRecords(navActive,j),{explicitAction:true});
 assert.equal(left.ok,true);
 assert.equal(left.session.status,'INTERRUPTED');
 assert.deepEqual(left.navigation.main,main);
 assert.equal(left.navigation.returnTo,null);
 assert.equal(left.navigation.active.lane,'MAIN');
 assert.equal(left.navigation.active.taskId,'EN01-G');
 assert.equal(left.restoredReturnTo.presentation.focusSelector,'#prompt-title');
 assert.equal(left.restoredReturnTo.presentation.editorSelector,'#draft-box');
 assert.equal(left.restoredReturnTo.presentation.editorScrollTop,48);
 assert.equal(left.restoredReturnTo.presentation.editorScrollLeft,12);
 assert.equal(JSON.stringify(left).includes('unsaved-in-journal-only'),false);

 const dup=S.createSession(plan,withRecords(left.navigation,j),{kind:'PUBLIC_REVIEW',sessionId:'rev-other',explicitAction:true});
 assert.equal(dup.ok,false);assert.equal(dup.reason,'INCOMPLETE_SESSION_EXISTS');assert.equal(dup.existingSessionId,'rev-int');

 const interruptedStep=S.stepAt(plan,withRecords(left.navigation,j),'rev-int');
 assert.equal(interruptedStep.kind,'RESUME_REQUIRED');
 assert.equal(interruptedStep.canOffer,false);

 const resumed=S.resumeSession(plan,withRecords(left.navigation,j),{sessionId:'rev-int',explicitAction:true});
 assert.equal(resumed.ok,true);
 assert.equal(resumed.session.sessionId,'rev-int');
 assert.equal(resumed.session.index,0);
 assert.equal(resumed.session.status,'ACTIVE');
 assert.equal(resumed.session.attemptRefs[0].opportunityId,'rev-int:'+plan.reviewIds[0]);
 assert.equal(resumed.reconciliation.items[0].hasDraft,true);
});

test('completed DONE session allows read-only inspection without submit/rescue and repeats only with explicit new sessionId',()=>{
 const plan=S.compile(specFromCatalog(CATALOG.en));
 const j=journalFor(plan);
 const subset=plan.reviewIds.slice(0,2);
 let nav=S.createSession(plan,withRecords(baseNav(plan),j),{kind:'PUBLIC_REVIEW',sessionId:'rev-done-1',taskIds:subset,explicitAction:true,enter:true}).navigation;

 for(let i=0;i<subset.length;i++){
  const id=subset[i],t=plan.tasks.find(x=>x.id===id);
  const k=j.offer('rev-done-1',id);
  j.present(k);
  j.submit(k,t);
  nav=S.advanceSession(plan,withRecords(nav,j),'rev-done-1').navigation;
 }
 const doneView=S.inspectSession(plan,withRecords(nav,j),'rev-done-1');
 assert.equal(doneView.status,'DONE');
 assert.equal(doneView.canOffer,false);
 assert.equal(doneView.canReadOnlyReview,true);
 assert.equal(doneView.mustNotSubmitOrRescue,true);
 assert.equal(doneView.intervalState,'UNKNOWN');

 const doneStep=S.stepAt(plan,withRecords(nav,j),'rev-done-1');
 assert.equal(doneStep.kind,'DONE');
 assert.equal(doneStep.canOffer,false);
 assert.equal(doneStep.readOnlyReview,true);
 assert.equal(doneStep.mustNotSubmitOrRescue,true);

 const exited=S.leaveSession(plan,withRecords(nav,j),{explicitAction:true}).navigation;
 const reopened=S.resumeSession(plan,withRecords(exited,j),{sessionId:'rev-done-1',explicitAction:true});
 assert.equal(reopened.ok,true);
 assert.equal(reopened.navigation.active.readOnlyReview,true);
 assert.equal(reopened.navigation.active.taskId,null);
 const back=S.leaveSession(plan,withRecords(reopened.navigation,j),{explicitAction:true}).navigation;

 const noRepeat=S.createSession(plan,withRecords(back,j),{kind:'PUBLIC_REVIEW',sessionId:'rev-done-2',taskIds:subset,explicitAction:true});
 assert.equal(noRepeat.ok,false);assert.equal(noRepeat.reason,'SESSION_ALREADY_DONE_USE_REPEAT');

 assert.throws(()=>S.repeatSession(plan,withRecords(back,j),{sourceSessionId:'rev-done-1',sessionId:'rev-done-1',explicitAction:true}),{code:'DUPLICATE_SESSION_ID'});
 const repeated=S.repeatSession(plan,withRecords(back,j),{sourceSessionId:'rev-done-1',sessionId:'rev-done-2',explicitAction:true,enter:true});
 assert.equal(repeated.ok,true);
 assert.equal(repeated.session.repeatOfSessionId,'rev-done-1');
 assert.equal(repeated.session.status,'PENDING');
 assert.equal(repeated.session.index,0);
 assert.equal(repeated.navigation.sessions.length,2);
 assert.equal(repeated.navigation.sessions[0].status,'DONE');
 assert.equal(repeated.session.intervalRefs[subset[0]].intervalState,'UNKNOWN');
});

test('ALTERNATIVE_PRACTICE preserves modality, targets, family and leaves main routeSelections untouched',()=>{
 for(const lang of ['en','es','fr']){
  const plan=S.compile(specFromCatalog(CATALOG[lang]));
  const j=journalFor(plan);
  for(const g of plan.groups){
   const chosenInMain=g.defaultTaskId;
   const altTaskId=g.taskIds.find(id=>id!==chosenInMain);
   const main={runId:'main-run-1',index:g.slotIndex,stage:'main',routeSelections:{[g.id]:chosenInMain}};
   const nav0=baseNav(plan,{main,active:{lane:'MAIN',sessionId:'main-run-1',taskId:chosenInMain,choiceRequired:false}});

   assert.throws(()=>S.createSession(plan,withRecords(nav0,j),{kind:'ALTERNATIVE_PRACTICE',groupId:g.id,taskId:chosenInMain,sessionId:'same-'+g.id,explicitAction:true}),{code:'ALTERNATIVE_EQUALS_MAIN_SELECTION'});
   assert.throws(()=>S.createSession(plan,withRecords(baseNav(plan),j),{kind:'ALTERNATIVE_PRACTICE',groupId:g.id,taskId:altTaskId,sessionId:'unselected-'+g.id,explicitAction:true}),{code:'MAIN_ROUTE_REQUIRED_FOR_ALTERNATIVE'});

   const created=S.createSession(plan,withRecords(nav0,j),{kind:'ALTERNATIVE_PRACTICE',groupId:g.id,taskId:altTaskId,sessionId:'alt-'+g.id,explicitAction:true,enter:true});
   assert.equal(created.ok,true);
   const step=S.stepAt(plan,withRecords(created.navigation,j),'alt-'+g.id);
   const expectedTask=plan.tasks.find(t=>t.id===altTaskId);
   assert.equal(step.task.id,altTaskId);
   assert.equal(step.task.familyId,expectedTask.familyId);
   assert.equal(step.task.plannedModality,expectedTask.plannedModality);
   assert.equal(step.task.effectiveModality,expectedTask.effectiveModality);
   assert.deepEqual(step.task.assessedKnowledgeIds,expectedTask.assessedKnowledgeIds);

   const k=j.offer('alt-'+g.id,altTaskId);
   j.present(k);
   j.submit(k,step.task);
   const done=S.advanceSession(plan,withRecords(created.navigation,j),'alt-'+g.id);
   assert.equal(done.session.status,'DONE');
   const returned=S.leaveSession(plan,withRecords(done.navigation,j),{explicitAction:true});
   assert.equal(returned.navigation.main.routeSelections[g.id],chosenInMain);
   assert.equal(returned.navigation.main.runId,'main-run-1');
  }
 }
});

test('reconciliation never assumes index proves response or exposure and validateState rejects corruption',()=>{
 const plan=S.compile(specFromCatalog(CATALOG.fr));
 const empty={opportunities:[],exposureEvents:[]};
 const nav=baseNav(plan,{
  sessions:[{sessionId:'rev-corrupt',kind:'PUBLIC_REVIEW',groupId:null,taskIds:plan.reviewIds,index:2,status:'ACTIVE',repeatOfSessionId:null}],
  active:{lane:'PUBLIC_REVIEW',sessionId:'rev-corrupt',taskId:plan.reviewIds[2],choiceRequired:false},
  returnTo:{lane:'MAIN',sessionId:'main-run-1',index:0,stage:'main',taskId:null,choiceRequired:false}
 });

 const valMissing=S.validateState(plan,{...nav,records:empty});
 assert.equal(valMissing.status,'UNKNOWN');
 assert.equal(valMissing.issues[0].code,'ADVANCED_STEP_WITHOUT_INITIAL');
 assert.equal(valMissing.navigation.active.taskId,null);
 assert.equal(S.stepAt(plan,{...nav,records:empty},'rev-corrupt').kind,'RECONCILIATION_REQUIRED');
 assert.equal(S.canOfferTask(plan,{...nav,records:empty},'rev-corrupt',plan.reviewIds[2]),false);

 const valNull=S.validateState(plan,{...nav,records:null});
 assert.equal(valNull.status,'UNKNOWN');
 assert.equal(valNull.issues[0].code,'RECORDS_UNAVAILABLE');

 const j=journalFor(plan);
 j.offer('rev-ahead',plan.reviewIds[1]);
 const navAhead=baseNav(plan,{
  sessions:[{sessionId:'rev-ahead',kind:'PUBLIC_REVIEW',groupId:null,taskIds:plan.reviewIds,index:0,status:'PENDING',repeatOfSessionId:null}]
 });
 assert.equal(S.validateState(plan,withRecords(navAhead,j)).status,'UNKNOWN');
 assert.equal(S.validateState(plan,withRecords(navAhead,j)).issues[0].code,'OUT_OF_ORDER_SESSION_RECORD');

 assert.throws(()=>S.createSession(plan,withRecords(baseNav(plan),j),{kind:'PUBLIC_REVIEW',sessionId:'rev-ahead',explicitAction:true}),{code:'SESSION_ID_ALREADY_HAS_RECORDS'});

 const badPresentation=S.validateState(plan,{...nav,records:empty,returnTo:{...nav.returnTo,presentation:{text:'should-not-exist'}}});
 assert.equal(badPresentation.status,'INVALID');
 assert.equal(badPresentation.issues[0].code,'FORBIDDEN_RETURN_FIELD');

 const badRecursive=S.validateState(plan,{...nav,records:empty,returnTo:{...nav.returnTo,returnTo:{lane:'MAIN'}}});
 assert.equal(badRecursive.status,'INVALID');
 assert.equal(badRecursive.issues[0].code,'RECURSIVE_RETURN_FRAME');

 const badScope=S.validateState(plan,{...baseNav(plan),records:empty,scope:scopeFor(plan,{language:'en'})});
 assert.equal(badScope.status,'INVALID');
 assert.equal(badScope.issues[0].code,'SCOPE_CATALOG_MISMATCH');

 const badActiveTask=S.validateState(plan,{...nav,records:empty,active:{...nav.active,taskId:plan.reviewIds[0]}});
 assert.equal(badActiveTask.status,'INVALID');
 assert.equal(badActiveTask.issues[0].code,'ACTIVE_TASK_MISMATCH');

 const dupSession=S.validateState(plan,{...baseNav(plan),records:empty,sessions:[
  {sessionId:'dup-1',kind:'PUBLIC_REVIEW',groupId:null,taskIds:plan.reviewIds,index:0,status:'PENDING',repeatOfSessionId:null},
  {sessionId:'dup-1',kind:'PUBLIC_REVIEW',groupId:null,taskIds:plan.reviewIds,index:0,status:'PENDING',repeatOfSessionId:null}
 ]});
 assert.equal(dupSession.status,'INVALID');
 assert.equal(dupSession.issues[0].code,'DUPLICATE_SESSION_ID');
});

test('UMD bundle loads cleanly in browser-like global scope without mutating inputs',()=>{
 const umdCtx={globalThis:{}};
 vm.runInNewContext(fs.readFileSync(require.resolve(path.join(preview,'candidate-sessions.js')),'utf8'),umdCtx);
 assert.equal(typeof umdCtx.globalThis.AcclivitasCandidateSessions.compile,'function');
 const spec=freeze(specFromCatalog(CATALOG.de));
 const plan=umdCtx.globalThis.AcclivitasCandidateSessions.compile(spec);
 assert.equal(plan.reviewIds.length,14);
});

test('returns cleanly to HELPER/OPTIONAL_PRACTICE/SYNTHESIS frames, recovers post-submit crash, and validates session exposures',()=>{
 const frPlan=S.compile(specFromCatalog(CATALOG.fr));
 const frJ=journalFor(frPlan);
 const optOrigin=baseNav(frPlan,{
  main:{runId:'main-run-1',index:4,stage:'optional',optionalTaskId:frPlan.optionalPracticeIds[0],routeSelections:{}},
  active:{lane:'OPTIONAL_PRACTICE',sessionId:'main-run-1',taskId:frPlan.optionalPracticeIds[0],choiceRequired:false}
 });
 const entered=S.createSession(frPlan,withRecords(optOrigin,frJ),{kind:'OPTIONAL_PUBLIC_REVIEW',sessionId:'opt-ret',explicitAction:true,enter:true});
 const k0=frJ.offer('opt-ret',frPlan.optionalReviewIds[0]);
 frJ.present(k0);
 frJ.expose(k0,frPlan.tasks.find(t=>t.id===frPlan.optionalReviewIds[0]).familyId,'SUPPORT','FAMILY_SPECIFIC',2);
 frJ.submit(k0,frPlan.tasks.find(t=>t.id===frPlan.optionalReviewIds[0]));

 const view=S.inspectSession(frPlan,withRecords(entered.navigation,frJ),'opt-ret');
 assert.equal(view.canAdvance,true);
 assert.equal(view.items[0].exposureCount,1);
 assert.equal(JSON.stringify(view).includes('synthetic-stimulus'),false);

 const advanced=S.advanceSession(frPlan,withRecords(entered.navigation,frJ),'opt-ret');
 assert.equal(advanced.session.index,1);
 const left=S.leaveSession(frPlan,withRecords(advanced.navigation,frJ),{explicitAction:true});
 assert.equal(left.navigation.active.lane,'OPTIONAL_PRACTICE');
 assert.equal(left.navigation.active.taskId,frPlan.optionalPracticeIds[0]);
 assert.equal(left.navigation.main.optionalTaskId,frPlan.optionalPracticeIds[0]);

 const badExp={opportunities:[],exposureEvents:[{id:'orphan-exp',type:'EXPOSURE',at:100,data:{
  context:scopeFor(frPlan),familyId:'any',contentId:'c1',
  opportunityKey:JSON.stringify([...Object.values(scopeFor(frPlan)),'orphan-sess:'+frPlan.reviewIds[0]]),
  intent:'STIMULUS',effect:'NONE',level:0
 }}]};
 assert.throws(()=>S.createSession(frPlan,{...baseNav(frPlan),records:badExp},{kind:'PUBLIC_REVIEW',sessionId:'orphan-sess',explicitAction:true}),{code:'MISSING_EXPOSURE_OWNER'});
});

test('S01: returnTo enforces authorial reference and coherence with main/resolved group across all primary controls',()=>{
 const enPlan=S.compile(specFromCatalog(CATALOG.en));
 const empty={opportunities:[],exposureEvents:[]};
 const start=S.createSession(enPlan,{...baseNav(enPlan),records:empty},{kind:'PUBLIC_REVIEW',sessionId:'s01-rev',explicitAction:true,enter:true}).navigation;

 // Reproduction of coordinator S01: tampered returnTo with UNKNOWN_TASK / index=5 / stage='synthesis'
 const badReturn=clone(start);
 badReturn.returnTo.taskId='UNKNOWN_TASK';badReturn.returnTo.index=5;badReturn.returnTo.stage='synthesis';
 const badVal=S.validateState(enPlan,{...badReturn,records:empty});
 assert.equal(badVal.status,'INVALID');
 assert.equal(badVal.issues[0].code,'RETURN_MAIN_MISMATCH');
 assert.throws(()=>S.leaveSession(enPlan,{...badReturn,records:empty},{explicitAction:true}),{code:'RETURN_MAIN_MISMATCH'});

 // Same index/stage as main, but bogus taskId or wrong lane or wrong group choice -> INVALID
 const badTaskOnly=clone(start);badTaskOnly.returnTo.taskId='UNKNOWN_TASK';
 assert.equal(S.validateState(enPlan,{...badTaskOnly,records:empty}).status,'INVALID');
 const badLane=clone(start);badLane.returnTo.lane='SYNTHESIS';
 assert.equal(S.validateState(enPlan,{...badLane,records:empty}).status,'INVALID');

 // Legitimate controls: MAIN/content, MAIN/CHOICE_REQUIRED, MAIN/resolved-group, HELPER, OPTIONAL_PRACTICE, SYNTHESIS, DONE
 const g0=enPlan.groups[0],altTask=g0.taskIds.find(id=>id!==g0.defaultTaskId);
 const helperIdx=enPlan.sequence.indexOf(enPlan.supportRoutes[0].originTaskId);
 const enControls=[
  {main:{runId:'main-run-1',index:0,stage:'main',routeSelections:{}},active:{lane:'MAIN',sessionId:'main-run-1',taskId:null,choiceRequired:false}},
  {main:{runId:'main-run-1',index:g0.slotIndex,stage:'main',routeSelections:{}},active:{lane:'MAIN',sessionId:'main-run-1',taskId:null,choiceRequired:true}},
  {main:{runId:'main-run-1',index:g0.slotIndex,stage:'main',routeSelections:{[g0.id]:altTask}},active:{lane:'MAIN',sessionId:'main-run-1',taskId:altTask,choiceRequired:false}},
  {main:{runId:'main-run-1',index:helperIdx,stage:'helper',routeSelections:{}},active:{lane:'HELPER',sessionId:'main-run-1',taskId:enPlan.supportRoutes[0].helperTaskId,choiceRequired:false}},
  {main:{runId:'main-run-1',index:enPlan.sequence.length-1,stage:'synthesis',routeSelections:{}},active:{lane:'SYNTHESIS',sessionId:'main-run-1',taskId:CATALOG.en.synthesisEntry.synthesisId,choiceRequired:false}},
  {main:{runId:'main-run-1',index:enPlan.sequence.length,stage:'done',routeSelections:{}},active:{lane:'MAIN',sessionId:'main-run-1',taskId:null,choiceRequired:false}}
 ];
 for(const ctrl of enControls){
  const nav0=baseNav(enPlan,ctrl);
  assert.equal(S.validateState(enPlan,{...nav0,records:empty}).status,'READY');
  const entered=S.createSession(enPlan,{...nav0,records:empty},{kind:'PUBLIC_REVIEW',sessionId:'ctrl-rev',explicitAction:true,enter:true,
   presentation:{focusSelector:'#main-btn',editorSelector:'#ed',scrollTop:10,scrollLeft:5,editorScrollTop:30,editorScrollLeft:4,selectionStart:1,selectionEnd:3,selectionDirection:'backward'}});
  assert.equal(S.validateState(enPlan,{...entered.navigation,records:empty}).status,'READY');
  const left=S.leaveSession(enPlan,{...entered.navigation,records:empty},{explicitAction:true});
  assert.deepEqual(left.navigation.active,ctrl.active);
  assert.deepEqual(left.navigation.main,ctrl.main);
  assert.equal(left.restoredReturnTo.presentation.editorScrollTop,30);
 }
});

test('S02: repeatSession reconciles source against real journal facts and validateState audits repeatOfSessionId chains',()=>{
 const plan=S.compile(specFromCatalog(CATALOG.en));
 const empty={opportunities:[],exposureEvents:[]};
 const start=S.createSession(plan,{...baseNav(plan),records:empty},{kind:'PUBLIC_REVIEW',sessionId:'s02-rev',explicitAction:true,enter:true}).navigation;

 // Fabricated DONE/final index with empty records -> validateState UNKNOWN & repeatSession MUST refuse
 const fabricated=clone(start);
 fabricated.sessions[0].status='DONE';fabricated.sessions[0].index=plan.reviewIds.length;fabricated.active.taskId=null;
 fabricated.active.readOnlyReview=true;
 assert.equal(S.validateState(plan,{...fabricated,records:empty}).status,'UNKNOWN');
 const rep=S.repeatSession(plan,{...fabricated,records:empty},{sourceSessionId:'s02-rev',sessionId:'s02-rep',explicitAction:true});
 assert.equal(rep.ok,false);
 assert.equal(rep.reason,'ADVANCED_STEP_WITHOUT_INITIAL');
 assert.equal(rep.navigation.sessions.length,1);

 // Self-repeat, cycle, non-DONE source, and kind mismatch in repeatOfSessionId -> INVALID
 const selfRepeat=baseNav(plan,{sessions:[{sessionId:'r1',kind:'PUBLIC_REVIEW',groupId:null,taskIds:plan.reviewIds,index:0,status:'PENDING',repeatOfSessionId:'r1'}]});
 assert.equal(S.validateState(plan,{...selfRepeat,records:empty}).status,'INVALID');
 assert.equal(S.validateState(plan,{...selfRepeat,records:empty}).issues[0].code,'SELF_REPEAT_SESSION');

 const cycleRepeat=baseNav(plan,{sessions:[
  {sessionId:'r1',kind:'PUBLIC_REVIEW',groupId:null,taskIds:plan.reviewIds,index:plan.reviewIds.length,status:'DONE',repeatOfSessionId:'r2'},
  {sessionId:'r2',kind:'PUBLIC_REVIEW',groupId:null,taskIds:plan.reviewIds,index:plan.reviewIds.length,status:'DONE',repeatOfSessionId:'r1'}
 ]});
 assert.equal(S.validateState(plan,{...cycleRepeat,records:empty}).status,'INVALID');
 assert.equal(S.validateState(plan,{...cycleRepeat,records:empty}).issues[0].code,'REPEAT_CYCLE_DETECTED');

 const nonDoneSrc=baseNav(plan,{sessions:[
  {sessionId:'r1',kind:'PUBLIC_REVIEW',groupId:null,taskIds:plan.reviewIds,index:0,status:'INTERRUPTED',repeatOfSessionId:null},
  {sessionId:'r2',kind:'PUBLIC_REVIEW',groupId:null,taskIds:plan.reviewIds,index:0,status:'PENDING',repeatOfSessionId:'r1'}
 ]});
 assert.equal(S.validateState(plan,{...nonDoneSrc,records:empty}).status,'INVALID');
 assert.equal(S.validateState(plan,{...nonDoneSrc,records:empty}).issues[0].code,'REPEAT_SOURCE_NOT_DONE');

 // Legitimate multi-repeat chain with real initials succeeds and stays READY
 const j=journalFor(plan),subset=plan.reviewIds.slice(0,1),t0=plan.tasks.find(t=>t.id===subset[0]);
 let nav=S.createSession(plan,withRecords(baseNav(plan),j),{kind:'PUBLIC_REVIEW',sessionId:'chain-1',taskIds:subset,explicitAction:true,enter:true}).navigation;
 const k1=j.offer('chain-1',subset[0]);j.present(k1);j.submit(k1,t0);
 nav=S.advanceSession(plan,withRecords(nav,j),'chain-1').navigation;
 nav=S.leaveSession(plan,withRecords(nav,j),{explicitAction:true}).navigation;
 nav=S.repeatSession(plan,withRecords(nav,j),{sourceSessionId:'chain-1',sessionId:'chain-2',explicitAction:true,enter:true}).navigation;
 const k2=j.offer('chain-2',subset[0]);j.present(k2);j.submit(k2,t0);
 nav=S.advanceSession(plan,withRecords(nav,j),'chain-2').navigation;
 nav=S.leaveSession(plan,withRecords(nav,j),{explicitAction:true}).navigation;
 const chain3=S.repeatSession(plan,withRecords(nav,j),{sourceSessionId:'chain-2',sessionId:'chain-3',explicitAction:true});
 assert.equal(chain3.ok,true);
 assert.equal(S.validateState(plan,withRecords(chain3.navigation,j)).status,'READY');

 // If chain-1 records disappear, inspecting chain-3 catches REPEAT_SOURCE_UNRECONCILED
 const brokenOrigin=S.inspectSession(plan,{...chain3.navigation,records:empty},'chain-3');
 assert.equal(brokenOrigin.status,'UNKNOWN');
 assert.equal(brokenOrigin.issues.some(i=>i.code==='REPEAT_SOURCE_UNRECONCILED'),true);
});

test('S03: OFFER with presented=false stays PENDING on resumeSession and persisted ACTIVE without presentation is UNKNOWN',()=>{
 const plan=S.compile(specFromCatalog(CATALOG.en));
 const j=journalFor(plan);
 const start=S.createSession(plan,withRecords(baseNav(plan),j),{kind:'PUBLIC_REVIEW',sessionId:'s03-rev',explicitAction:true,enter:true}).navigation;

 // Only OFFER recorded (presented: false)
 j.offer('s03-rev',plan.reviewIds[0]);
 const resumed=S.resumeSession(plan,withRecords(start,j),{sessionId:'s03-rev',explicitAction:true});
 assert.equal(resumed.ok,true);
 assert.equal(resumed.session.status,'PENDING');
 assert.equal(S.activateSession(plan,withRecords(start,j),'s03-rev').reason,'PRESENTATION_REQUIRED');

 // Leave after OFFER -> INTERRUPTED, resume again -> still PENDING (not ACTIVE!) until PRESENTED
 const left=S.leaveSession(plan,withRecords(resumed.navigation,j),{explicitAction:true});
 assert.equal(left.session.status,'INTERRUPTED');
 const resumedAgain=S.resumeSession(plan,withRecords(left.navigation,j),{sessionId:'s03-rev',explicitAction:true});
 assert.equal(resumedAgain.ok,true);
 assert.equal(resumedAgain.session.status,'PENDING');

 // Persisted ACTIVE at index 0 with presented=false (with or without OFFER) -> UNKNOWN / canOffer=false
 const forgedActive=clone(start);
 forgedActive.sessions[0].status='ACTIVE';
 const valForged=S.validateState(plan,withRecords(forgedActive,j));
 assert.equal(valForged.status,'UNKNOWN');
 assert.equal(valForged.issues[0].code,'ACTIVE_WITHOUT_PRESENTATION');
 assert.equal(valForged.navigation.active.taskId,null);
 assert.equal(S.stepAt(plan,withRecords(forgedActive,j),'s03-rev').kind,'RECONCILIATION_REQUIRED');
 assert.equal(S.canOfferTask(plan,withRecords(forgedActive,j),'s03-rev',plan.reviewIds[0]),false);

 // Once real PRESENTED is recorded, activateSession succeeds and resumeSession marks ACTIVE
 const k=j.offer('s03-rev',plan.reviewIds[0]);
 j.present(k);
 const activated=S.activateSession(plan,withRecords(resumedAgain.navigation,j),'s03-rev');
 assert.equal(activated.ok,true);
 assert.equal(activated.session.status,'ACTIVE');
 assert.equal(S.validateState(plan,withRecords(activated.navigation,j)).status,'READY');
});
