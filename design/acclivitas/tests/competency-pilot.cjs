const {test}=require('node:test'),assert=require('node:assert/strict');
const {audit,projectTask}=require('../../../tools/audit-competency-pilot.cjs');
const source=require('../content/competency-pilot/en-a1-01.json');
const spanish=require('../content/competency-pilot/es-a1-01.json');
const copy=()=>JSON.parse(JSON.stringify(source));
test('the full public EN source has four objectives and its immediate/review paths remain separate',()=>{
 const result=audit(source);assert.deepEqual(result.errors,[]);assert.equal(result.coverage.objectives,4);assert.equal(result.coverage.tasks,26);
 assert.equal(source.editorialStatus,'CANDIDATE_REQUIRES_HUMAN_REVIEW');
});
test('the ES source covers five objectives without treating its Spanish stimulus as missing English text',()=>{
 const checked=audit(spanish);assert.deepEqual(checked.errors,[]);assert.equal(checked.coverage.objectives,5);assert.equal(checked.coverage.tasks,38);
 const task=spanish.tasks.find(t=>t.stimulus?.textEs);assert.equal(projectTask(spanish,task.id).stimulusText,task.stimulus.textEs);
});
test('the visible projection omits solutions, grading indexes, casebooks and future tasks',()=>{
 const view=projectTask(source,'EN01-G');assert.equal(view.options.length,3);assert.equal(view.promptPt,source.tasks[0].promptPt);
 for(const key of ['correctIndex','authorOnly','supportLevels','feedback','authorizedForms','negativeCases','delivery'])assert.equal(key in view,false);
 const short=projectTask(source,'EN01-R');assert.equal('options'in short,false);assert.equal('reference'in short,false);
 assert.throws(()=>projectTask(source,'NOT_A_PUBLIC_TASK'));
});
test('duplicate identities, missing stage references and invalid solution families are rejected',()=>{
 const v=copy();v.tasks.push(v.tasks[0]);v.objectives[0].stageTaskIds.REVIEW=['MISSING'];v.tasks[1].supportLevels[3].affectedFamilyIds=['NO_FAMILY'];
 const errors=audit(v).errors;for(const code of ['DUPLICATE_ID','MISSING_TASK','UNKNOWN_FAMILY'])assert.ok(errors.some(e=>e.code===code),code);
});
test('reserved partitions, false modality and immediate recovery claimed as application are rejected',()=>{
 const v=copy();v.tasks[0].partition='RESEARCH_RESERVED';v.tasks[0].plannedModality='SPEAKING';v.tasks[1].mode='APPLICATION';
 const errors=audit(v).errors;for(const code of ['PUBLIC_PARTITION_REQUIRED','UNSUPPORTED_MODALITY','STAGE_MODE_MISMATCH'])assert.ok(errors.some(e=>e.code===code),code);
});
test('cycles in knowledge prerequisites cannot be hidden by a valid-looking objective list',()=>{
 const v=copy();v.knowledge.find(k=>k.id==='pt-instructions').introducedIn='EN02';
 assert.ok(audit(v).errors.some(e=>e.code==='PREREQUISITE_CYCLE'));
});
test('a comprehension stimulus stays neutral and unsupported short answers stay explicitly unassessed',()=>{
 const v=copy();v.tasks[0].stimulus.effect='SOLUTION';v.evaluationPolicy.unlistedResponse='INCORRECT';
 const errors=audit(v).errors;assert.ok(errors.some(e=>e.code==='STIMULUS_MUST_BE_NEUTRAL'));assert.ok(errors.some(e=>e.code==='UNLISTED_MUST_BE_UNASSESSED'));
});

test('candidate choices have stable opaque identities and no constant correct slot per unit',()=>{
 for(const data of [source,spanish]){
  const choices=data.tasks.filter(t=>t.format==='CHOICE');
  assert.ok(new Set(choices.map(t=>t.response.correctIndex)).size>1);
  for(const t of choices){
   assert.equal(t.response.optionIds.length,t.response.options.length);
   assert.equal(new Set(t.response.optionIds).size,t.response.options.length);
   const visible=projectTask(data,t.id);assert.deepEqual(visible.optionIds,t.response.optionIds);
   assert.equal(visible.responseLanguage,t.response.outputLanguage);
  }
 }
});
test('languages and explicitly reachable self synthesis are required before candidate loading',()=>{
 for(const data of [source,spanish]){
  assert.deepEqual(audit(data).errors,[]);
  assert.equal(data.delivery.synthesisEntry.synthesisId,data.synthesis.id);
  assert.equal(data.delivery.synthesisEntry.afterTaskId,data.delivery.defaultImmediateSequenceIds.at(-1));
  assert.equal(data.delivery.synthesisEntry.explicitActionRequired,true);
  assert.equal(data.delivery.synthesisEntry.autoSubmit,false);
 }
 const v=copy();delete v.tasks[0].response.outputLanguage;delete v.delivery.synthesisEntry;
 const errors=audit(v).errors;assert.ok(errors.some(e=>e.code==='RESPONSE_LANGUAGE_REQUIRED'));assert.ok(errors.some(e=>e.code==='SYNTHESIS_ENTRY_REQUIRED'));
});
test('EN reading question attributes only the interpreted knowledge and keeps answers out of the PT situation',()=>{
 const t=source.tasks.find(t=>t.id==='EN02-A-read');
 assert.deepEqual(t.assessedKnowledgeIds,['name-question']);
 assert.equal(/Nora|Ravi/.test(t.scenarioPt),false);
 const es=spanish.tasks.find(t=>t.id==='ES05-A-read');assert.equal(/despedida|falta/i.test(es.scenarioPt),false);
 const f=source.tasks.find(t=>t.id==='EN04-G').feedback;
 assert.equal(f.solutionLanguage,'en');assert.equal('solutionEn'in f,false);
});
test('authored reordering preserves the correct meaning and stable identity across projections',()=>{
 for(const data of [source,spanish])for(const t of data.tasks.filter(t=>t.format==='CHOICE')){
  assert.equal(t.response.options[t.response.correctIndex],t.feedback.solutionText,t.id);
  assert.ok(t.authorOnly.authorizedForms.includes(t.feedback.solutionText),t.id);
  const first=projectTask(data,t.id),second=projectTask(data,t.id);
  assert.deepEqual(first,second);
  assert.equal(first.optionIds[t.response.correctIndex],t.response.optionIds[t.response.correctIndex]);
 }
});
test('declaring broad objective knowledge cannot hide false task scope or duplicate option identity',()=>{
 const v=copy();v.tasks[0].assessedKnowledgeIds=['role-guide'];
 const choice=v.tasks.find(t=>t.format==='CHOICE');choice.response.optionIds[1]=choice.response.optionIds[0];
 const errors=audit(v).errors;assert.ok(errors.some(e=>e.code==='ASSESSMENT_SCOPE_MISMATCH'));assert.ok(errors.some(e=>e.code==='STABLE_OPTION_IDS_REQUIRED'));
});
test('missing immediate delivery and synthesis authority cannot pass as a complete candidate route',()=>{
 const v=copy();v.delivery.defaultImmediateSequenceIds=[];v.synthesis.evaluation.automaticVerifiedDecision=true;
 const errors=audit(v).errors;for(const code of ['IMMEDIATE_SEQUENCE_REQUIRED','TEACHING_SEQUENCE_REQUIRED','STAGE_SEQUENCE_REQUIRED','SELF_SYNTHESIS_ONLY'])assert.ok(errors.some(e=>e.code===code),code);
});
test('all public addenda keep the no-new-evidence flag in the visible contract',()=>{
 const added=['EN03-R-classmate','EN03-R-negative','EN03-V-assistant','ES02-R-negative','ES04-R-vos','ES04-A-vos','ES04-V-vos','ES04-R-courtesy','ES04-A-courtesy','ES04-R-number','ES04-A-number','ES04-V-number'];
 for(const id of added){const data=id.startsWith('EN')?source:spanish;const v=projectTask(data,id);assert.equal(v.evidence.mayClaimNewIndependent,false,id);}
 assert.equal(source.delivery.defaultImmediateSequenceIds.includes('EN03-R-negative'),false);
 assert.equal(source.delivery.optionalSupportRoutes[0].helperTaskId,'EN03-R-negative');
});
test('the staged French unit covers eight objectives and keeps solutions separate until support is requested',()=>{
 const french=require('../content/competency-pilot/fr-a1-p01.json');
 const {projectSupport,projectTeaching}=require('../../../tools/audit-competency-pilot.cjs');
 const checked=audit(french);assert.deepEqual(checked.errors,[]);assert.equal(checked.coverage.objectives,8);assert.equal(checked.coverage.tasks,55);
 const task=french.tasks.find(t=>t.supportLevels[3].solutionText);
 const visible=projectTask(french,task.id);assert.equal('solutionText'in visible,false);
 const solution=projectSupport(french,task.id,4);
 assert.ok(solution.blocks.some(b=>b.text===task.supportLevels[3].solutionText&&b.language===task.supportLevels[3].solutionLanguage));
 assert.ok(projectTeaching(french,'FR01').blocks.some(b=>b.language==='pt-BR'));
});
test('same-family solution exposure stays attached to the current opportunity',()=>{
 const {projectSupport}=require('../../../tools/audit-competency-pilot.cjs');
 const p=projectSupport(source,'EN02-A-read',3);
 assert.ok(p.blocks.length>0);assert.ok(p.exposures.some(e=>e.scope==='OPPORTUNITY'&&e.level===3&&e.effect==='FAMILY_SPECIFIC'));
 assert.ok(p.exposures.some(e=>e.scope==='OPPORTUNITY'&&e.effect==='SOLUTION'));
 assert.equal(p.explicitSolutionRevealRequired,true);
 assert.equal('authorOnly'in p,false);assert.throws(()=>projectSupport(source,'EN02-A-read',5));
});
test('the helper route requires an explicit action and marks assistance to the original task',()=>{
 const v=copy(),route=v.delivery.optionalSupportRoutes[0];route.automaticTriggerFromIdleTime=true;route.beforeRevealOriginExposure.level=0;
 const errors=audit(v).errors;assert.ok(errors.some(e=>e.code==='EXPLICIT_SUPPORT_ROUTE_ONLY'));assert.ok(errors.some(e=>e.code==='ORIGIN_ASSISTANCE_REQUIRED'));
});

test('Japanese policies and readiness cross a field whitelist without leaking author answers',()=>{
 const ja=require('../content/competency-pilot/ja-a1-u01.json');
 const {projectTeaching,projectWritingReadiness}=require('../../../tools/audit-competency-pilot.cjs');
 let policies=0;
 for(const t of ja.tasks){const v=projectTask(ja,t.id);assert.deepEqual(v.writingReadiness,ja.writingReadiness.perTask.find(r=>r.taskId===t.id));
  if(t.response.inputPolicy){assert.deepEqual(v.inputPolicy,t.response.inputPolicy);policies++;}
  assert.equal('correctIndex'in v,false);assert.equal('authorOnly'in v,false);
 }
 assert.equal(policies,19);assert.equal(ja.tasks.length,74);
 const copy=projectTask(ja,'JA00-G-copy');assert.deepEqual(copy.assessedKnowledgeIds,[]);assert.equal(copy.writingReadiness.scriptProductionClaim,'NO_COPY_CREDIT');
 for(const o of ja.objectives)assert.deepEqual(projectTeaching(ja,o.id).scriptIntroduction,o.teaching.scriptIntroduction);
 const w=projectWritingReadiness(ja);assert.equal(w.glyphCatalog.length,52);assert.equal(w.perObjective.length,7);
 const changed=JSON.parse(JSON.stringify(ja));changed.tasks.find(t=>t.response.inputPolicy).response.inputPolicy.authorOnly='DO NOT PROJECT';
 assert.equal(JSON.stringify(projectTask(changed,changed.tasks.find(t=>t.response.inputPolicy).id)).includes('DO NOT PROJECT'),false);
});
test('strong example effects raise real journal assistance while other-family solutions remain contextual',()=>{
 const {projectSupport}=require('../../../tools/audit-competency-pilot.cjs'),E=require('../previews/tres-direcoes/learning-evidence.js');
 for(const language of ['it','ja']){
  const d=require('../content/competency-pilot/'+({it:'it-a1-p01',ja:'ja-a1-u01'}[language])+'.json');let strong=0,other=0;
  for(const t of d.tasks){const p=projectSupport(d,t.id,3);
   const same=p.exposures.filter(e=>e.effect==='SOLUTION'&&e.familyId===t.familyId);
   for(const e of p.exposures.filter(e=>e.effect==='SOLUTION'&&e.familyId!==t.familyId)){assert.equal(e.scope,'CONTEXT');assert.equal(e.level,0);other++;}
   if(!same.length)continue;strong++;assert.equal(p.explicitSolutionRevealRequired,true);assert.ok(p.preRevealNoticePt);
   const store=E.createStore({storage:{read:()=>null,write:()=>{}}});
   const context={profile:'fixture',courseId:d.unitId,language,level:'A1',courseVersion:'1',contentHash:'fixture',policyVersion:'1'};
   const offered=store.offer('offer',{...context,opportunityId:t.id,attemptId:t.id,objectiveIds:t.objectiveIds,itemId:t.id,familyId:t.familyId,format:t.format,plannedModality:t.plannedModality,effectiveModality:t.effectiveModality,mode:t.mode,historyKnown:false,mayClaimNewIndependent:false}).value;
   let n=0;for(const e of p.exposures){const receipt=store.authorizeExposure('exposure'+n++,{context,familyId:e.familyId,contentId:e.contentId,intent:e.intent,effect:e.effect,level:e.level,opportunityKey:e.scope==='OPPORTUNITY'?offered.key:null});store.confirmExposure('present'+n,receipt.value.id);}
   assert.equal(store.get(offered.key).maxHelpBefore,4);assert.equal(store.get(offered.key).maxHelpPresentedBefore,4);
   const authored=t.supportLevels[2];if(authored.explicitSolutionRevealRequired){assert.equal(p.actionLabelPt,authored.actionLabelPt);assert.equal(p.preRevealNoticePt,authored.preRevealNoticePt);}
  }
  assert.equal(strong,language==='it'?61:69);assert.ok(other>0);
 }
});

test('alternative slots reject invalid defaults, duplicate membership and implicit second presentations',()=>{
 const invalid=[
  [v=>v.delivery.alternativeRouteGroups[0].defaultTaskId='EN01-G','ALTERNATIVE_DEFAULT_REQUIRED'],
  [v=>v.delivery.alternativeRouteGroups.push({...v.delivery.alternativeRouteGroups[0]}),'DUPLICATE_ALTERNATIVE_GROUP'],
  [v=>v.delivery.alternativeRouteGroups[1].taskIds.push(v.delivery.alternativeRouteGroups[0].taskIds[0]),'ALTERNATIVE_MEMBER_REUSED'],
  [v=>v.delivery.defaultImmediateSequenceIds.splice(1,0,'EN02-A-read'),'ONE_ALTERNATIVE_SLOT_REQUIRED'],
  [v=>v.delivery.alternativeRouteGroups[0].taskIds.push(v.delivery.alternativeRouteGroups[0].taskIds[0]),'ALTERNATIVE_MEMBERS_REQUIRED']
 ];
 for(const [mutate,code] of invalid){const v=copy();mutate(v);assert.ok(audit(v).errors.some(e=>e.code===code),code);}
});
test('public delayed reviews cannot inherit recovery, copy, duplicate or scheduler authority',()=>{
 for(const [mutate,code] of [
  [v=>v.delivery.optionalDelayedReviewTaskIds=['EN03-R-negative'],'INVALID_DELAYED_REVIEW'],
  [v=>v.tasks.find(t=>t.id===v.delivery.delayedReviewTaskIds[0]).format='COPY','INVALID_DELAYED_REVIEW'],
  [v=>v.delivery.optionalDelayedReviewTaskIds=[v.delivery.delayedReviewTaskIds[0]],'REVIEW_LISTS_OVERLAP'],
  [v=>v.delivery.delayedReviewTaskIds.push(v.delivery.delayedReviewTaskIds[0]),'DUPLICATE_REVIEW'],
  [v=>v.tasks.find(t=>t.id===v.delivery.delayedReviewTaskIds[0]).review.changesExistingScheduler=true,'PUBLIC_REVIEW_POLICY_REQUIRED'],
  [v=>v.tasks.find(t=>t.id===v.delivery.delayedReviewTaskIds[0]).review.requestedDelayDays=-1,'PUBLIC_REVIEW_POLICY_REQUIRED']
 ]){const v=copy();mutate(v);assert.ok(audit(v).errors.some(e=>e.code===code),code);}
});
test('review projection contains only public policy fields and never tags immediate recovery as delayed',()=>{
 const v=copy(),id=v.delivery.delayedReviewTaskIds[0];v.tasks.find(t=>t.id===id).review.hiddenSolution='DO NOT PROJECT';
 const p=projectTask(v,id);assert.equal(p.review.requestedDelayDays,7);assert.equal(p.review.changesExistingScheduler,false);
 assert.equal(JSON.stringify(p).includes('DO NOT PROJECT'),false);assert.equal('review'in projectTask(v,'EN03-R-negative'),false);
});

test('navigation projection keeps authored slots without leaking extra fields or inventing optional reviews',()=>{
 const {projectNavigation}=require('../../../tools/audit-competency-pilot.cjs'),v=copy();
 v.delivery.alternativeRouteGroups[0].solutionText='DO NOT PROJECT';
 const n=projectNavigation(v);assert.equal(n.navigationContractVersion,1);assert.equal(n.alternativeRouteGroups.length,2);
 assert.equal(JSON.stringify(n).includes('DO NOT PROJECT'),false);assert.deepEqual(n.optionalReviewIds,[]);
 assert.deepEqual(n.alternativeRouteGroups[0].taskIds,v.delivery.alternativeRouteGroups[0].taskIds);
 n.alternativeRouteGroups[0].taskIds.pop();assert.equal(v.delivery.alternativeRouteGroups[0].taskIds.length,2);
});
