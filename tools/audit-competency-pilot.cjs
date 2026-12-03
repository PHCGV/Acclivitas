// Candidate content contracts only. This is not a language evaluator or approval.
const fs=require('node:fs'),path=require('node:path');
const anchors={en:'en-a1-01',es:'es-a1-01',fr:'fr-a1-p01',it:'it-a1-p01',de:'de-a1-u01',ja:'ja-a1-u01',ko:'ko-a1-u01'};
function audit(data){
 const errors=[],check=(ok,code,at)=>{if(!ok)errors.push({code,path:at});};
 if(!data||typeof data!=='object')return {errors:[{code:'INVALID_DOCUMENT',path:'$'}],coverage:{objectives:0,tasks:0}};
 const rows=name=>{check(Array.isArray(data[name]),'ARRAY_REQUIRED',name);return Array.isArray(data[name])?data[name]:[];};
 const objectives=rows('objectives'),tasks=rows('tasks'),knowledge=rows('knowledge'),families=rows('families'),support=rows('supportContents');
 function index(list,at){const map=new Map();for(const row of list){check(typeof row?.id==='string'&&row.id.length>0,'ID_REQUIRED',at);check(!map.has(row?.id),'DUPLICATE_ID',`${at}.${row?.id}`);map.set(row?.id,row);}return map;}
 const O=index(objectives,'objectives'),T=index(tasks,'tasks'),K=index(knowledge,'knowledge'),F=index(families,'families');
 const C=index([...support,...objectives.flatMap(o=>[o.teaching,o.example]).filter(Boolean)],'contents');
 const refs=(values,map,code,at)=>{check(Array.isArray(values), 'REFERENCES_REQUIRED',at);for(const id of values||[])check(map.has(id),code,`${at}.${id}`);};
 const exposure=(e,at)=>{check(Boolean(e)&&F.has(e.familyId),'UNKNOWN_FAMILY',at);};
 check(data.candidateSchemaVersion===1,'UNSUPPORTED_SCHEMA','candidateSchemaVersion');
 check(anchors[data.language]===data.unitId,'INVALID_ANCHOR','unitId');
 check(data.editorialStatus==='CANDIDATE_REQUIRES_HUMAN_REVIEW','REVIEW_STATUS_REQUIRED','editorialStatus');
 check(data.authoring?.humanReview===false,'HUMAN_REVIEW_NOT_ESTABLISHED','authoring.humanReview');
 check(data.audience?.realPersonalDataRequired===false,'FICTIONAL_DATA_REQUIRED','audience');
 check(data.presentationPolicy?.researchAssessmentPartitionIncluded===false,'PUBLIC_PARTITION_REQUIRED','presentationPolicy');
 check(data.evaluationPolicy?.unlistedResponse==='UNASSESSED','UNLISTED_MUST_BE_UNASSESSED','evaluationPolicy');
 check(data.evaluationPolicy?.runtimeEvaluatorIncluded===false,'NO_EVALUATOR_IN_DATA','evaluationPolicy');
 for(const k of knowledge)check(k.introducedIn==='ENTRY_CONDITION'||O.has(k.introducedIn),'UNKNOWN_INTRODUCTION',`knowledge.${k.id}`);
 const dependencies=new Map();
 for(const o of objectives){
  for(const kind of ['used','introduced','assessed'])refs(o.knowledge?.[kind],K,'UNKNOWN_KNOWLEDGE',`objectives.${o.id}.${kind}`);
  dependencies.set(o.id,(o.knowledge?.used||[]).map(id=>K.get(id)?.introducedIn).filter(id=>O.has(id)&&id!==o.id));
  exposure(o.teaching?.exposure,`objectives.${o.id}.teaching`);exposure(o.example?.exposure,`objectives.${o.id}.example`);
  refs(o.teaching?.introducesKnowledgeIds,K,'UNKNOWN_KNOWLEDGE',`objectives.${o.id}.teaching`);
  for(const stage of ['GUIDED','RECOVERY','APPLICATION','REVIEW']){
   const ids=o.stageTaskIds?.[stage];check(ids?.length>0,'STAGE_REQUIRED',`objectives.${o.id}.${stage}`);
   refs(ids,T,'MISSING_TASK',`objectives.${o.id}.${stage}`);
   for(const id of ids||[])check(T.get(id)?.stage===stage&&T.get(id)?.objectiveIds?.includes(o.id),'STAGE_TARGET_MISMATCH',id);
  }
 }
 const visiting=new Set(),visited=new Set();
 function visit(id){if(visiting.has(id)){check(false,'PREREQUISITE_CYCLE',id);return;}if(visited.has(id))return;visiting.add(id);for(const next of dependencies.get(id)||[])visit(next);visiting.delete(id);visited.add(id);}
 for(const id of O.keys())visit(id);
 for(const t of tasks){
  const at=`tasks.${t.id}`;
  check(t.partition==='PUBLIC_CANDIDATE_PRACTICE','PUBLIC_PARTITION_REQUIRED',at);
  refs(t.objectiveIds,O,'UNKNOWN_OBJECTIVE',at);check(t.objectiveIds?.length>0,'TARGET_REQUIRED',at);
  check(F.has(t.familyId),'UNKNOWN_FAMILY',at);check(t.fictionalDataOnly===true,'FICTIONAL_DATA_REQUIRED',at);
  refs(t.knowledgeUsedIds,K,'UNKNOWN_KNOWLEDGE',at);refs(t.assessedKnowledgeIds,K,'UNKNOWN_KNOWLEDGE',at);
  const assessedScope=new Set((t.objectiveIds||[]).flatMap(id=>O.get(id)?.knowledge?.assessed||[]));
  check((t.assessedKnowledgeIds||[]).every(id=>assessedScope.has(id)),'ASSESSMENT_SCOPE_MISMATCH',at);
  const languages=['pt-BR','en','es','fr','it','de','ja','ko','und','zxx'];
  check(languages.includes(t.response?.outputLanguage),'RESPONSE_LANGUAGE_REQUIRED',at);
  check(languages.includes(t.feedback?.solutionLanguage)&&typeof t.feedback?.solutionText==='string','SOLUTION_LANGUAGE_REQUIRED',at);
  check(['READING','WRITING'].includes(t.plannedModality)&&['READING','WRITING'].includes(t.effectiveModality),'UNSUPPORTED_MODALITY',at);
  check(({GUIDED:'GUIDED',RECOVERY:'REVIEW',APPLICATION:'APPLICATION',REVIEW:'REVIEW'})[t.stage]===t.mode,'STAGE_MODE_MISMATCH',at);
  check(['CHOICE','SHORT','COPY','GAP'].includes(t.format),'UNSUPPORTED_FORMAT',at);
  check(typeof t.promptPt==='string'&&t.promptPt.trim().length>0,'PROMPT_REQUIRED',at);
  if(t.stimulus)check(t.stimulus.intent==='STIMULUS'&&t.stimulus.effect==='NONE'&&t.stimulus.level===0,'STIMULUS_MUST_BE_NEUTRAL',at);
  if(t.format==='CHOICE'){
   const options=t.response?.options;
   check(Array.isArray(options)&&options.length>=2&&options.every(x=>typeof x==='string'),'OPTIONS_REQUIRED',at);
   check(Number.isInteger(t.response?.correctIndex)&&t.response.correctIndex>=0&&t.response.correctIndex<(options?.length||0),'INVALID_CORRECT_INDEX',at);
   check(t.effectiveModality==='READING','UNSUPPORTED_MODALITY',at);
   const ids=t.response?.optionIds;
   check(Array.isArray(ids)&&ids.length===options?.length&&ids.every(id=>typeof id==='string'&&id.length>0&&id.length<=200)&&new Set(ids).size===ids.length,'STABLE_OPTION_IDS_REQUIRED',at);
  }
  check(Array.isArray(t.authorOnly?.authorizedForms)&&t.authorOnly.authorizedForms.length>0,'CASEBOOK_REQUIRED',at);
  check(Array.isArray(t.authorOnly?.negativeCases)&&Array.isArray(t.authorOnly?.unassessedExamples),'CASEBOOK_REQUIRED',at);
  check(t.supportLevels?.map(s=>s.level).join(',')==='1,2,3,4','SUPPORT_LEVELS_REQUIRED',at);
  for(const s of t.supportLevels||[]){
   refs(s.affectedFamilyIds,F,'UNKNOWN_FAMILY',`${at}.support.${s.level}`);
   check(Boolean(s.textPt?.trim())||C.has(s.contentRef),'MISSING_SUPPORT_CONTENT',`${at}.support.${s.level}`);
   check(s.level!==4||s.effect==='SOLUTION','SOLUTION_EFFECT_REQUIRED',`${at}.support.${s.level}`);
   if(s.additionalExposure)exposure(s.additionalExposure,`${at}.support.${s.level}.additional`);
   for(const e of s.additionalExposures||[])exposure(e,`${at}.support.${s.level}.additional`);
  }
  exposure(t.feedback?.exposure,`${at}.feedback`);
  check(typeof t.evidence?.mayClaimNewIndependent==='boolean','NEW_EVIDENCE_POLICY_REQUIRED',at);
  check(t.evidence?.countsForNote===false&&t.evidence?.grantsMinutes===false,'NO_REWARD_AUTHORITY',at);
 }
 const choiceTasks=tasks.filter(t=>t.format==='CHOICE');
 if(choiceTasks.length>1)check(new Set(choiceTasks.map(t=>t.response?.correctIndex)).size>1,'CONSTANT_CORRECT_SLOT','tasks');
 check(data.presentationPolicy?.choiceOrderPolicy==='AUTHORED_STABLE_BY_CONTENT_VERSION'&&data.presentationPolicy?.choiceSelectionIdentity==='OPTION_ID_NOT_POSITION','CHOICE_IDENTITY_POLICY_REQUIRED','presentationPolicy');
 const delivery=data.delivery||{},sequence=delivery.defaultImmediateSequenceIds;
 check(Array.isArray(sequence)&&sequence.length>0&&new Set(sequence).size===sequence.length,'IMMEDIATE_SEQUENCE_REQUIRED','delivery');
 check(Array.isArray(delivery.delayedReviewTaskIds)&&delivery.delayedReviewTaskIds.length>0,'DELAYED_SEQUENCE_REQUIRED','delivery');
 const entry=delivery.synthesisEntry;
 check(Boolean(data.synthesis)&&entry?.synthesisId===data.synthesis?.id&&entry?.afterTaskId===sequence?.at(-1)&&entry?.explicitActionRequired===true&&entry?.autoSubmit===false&&entry?.modelOnlyAfterReflection===true,'SYNTHESIS_ENTRY_REQUIRED','delivery');
 if(data.synthesis){
  check(F.has(data.synthesis.familyId),'UNKNOWN_FAMILY','synthesis');refs(data.synthesis.objectiveIds,O,'UNKNOWN_OBJECTIVE','synthesis');
  check(data.synthesis.evaluation?.origin==='SELF_OR_UNASSESSED'&&data.synthesis.evaluation?.automaticVerifiedDecision===false&&data.synthesis.evaluation?.grantsMinutes===false&&data.synthesis.evaluation?.countsForNote===false,'SELF_SYNTHESIS_ONLY','synthesis');
 }
 for(const o of objectives){
  check(sequence?.includes(o.teaching?.id)&&sequence?.includes(o.example?.id),'TEACHING_SEQUENCE_REQUIRED',o.id);
  for(const stage of ['GUIDED','RECOVERY','APPLICATION'])check((o.stageTaskIds?.[stage]||[]).some(id=>sequence?.includes(id)),'STAGE_SEQUENCE_REQUIRED',`${o.id}.${stage}`);
  check((o.stageTaskIds?.REVIEW||[]).some(id=>delivery.delayedReviewTaskIds?.includes(id)),'REVIEW_SEQUENCE_REQUIRED',o.id);
 }
 const taught=new Set(knowledge.filter(k=>k.introducedIn==='ENTRY_CONDITION').map(k=>k.id));
 for(const id of data.delivery?.defaultImmediateSequenceIds||[]){
  const teaching=objectives.find(o=>o.teaching?.id===id);
  if(teaching)for(const k of teaching.teaching.introducesKnowledgeIds||[])taught.add(k);
  else if(T.has(id))for(const k of T.get(id).knowledgeUsedIds||[])check(taught.has(k),'TEACHING_ORDER',`${id}.${k}`);
  else check(C.has(id),'MISSING_SEQUENCE_CONTENT',id);
 }
 for(const route of delivery.optionalSupportRoutes||[]){
  const origin=T.get(route.originTaskId),helper=T.get(route.helperTaskId);
  check(Boolean(origin)&&Boolean(helper),'SUPPORT_ROUTE_TARGET_REQUIRED',route.id);
  check(route.activation==='EXPLICIT_ACTION_ONLY'&&route.automaticTriggerFromIdleTime===false&&route.defaultSequenceInsertion===false,'EXPLICIT_SUPPORT_ROUTE_ONLY',route.id);
  check(!sequence?.includes(route.helperTaskId)&&helper?.evidence?.mayClaimNewIndependent===false,'HELPER_NOT_NEW_APPLICATION',route.id);
  check(route.beforeRevealOriginExposure?.familyId===origin?.familyId&&route.beforeRevealOriginExposure?.effect==='FAMILY_SPECIFIC'&&route.beforeRevealOriginExposure?.level===2,'ORIGIN_ASSISTANCE_REQUIRED',route.id);
  check(route.helperModelOrSolutionOriginExposure?.familyId===origin?.familyId&&route.helperModelOrSolutionOriginExposure?.effect==='FAMILY_SPECIFIC'&&route.helperModelOrSolutionOriginExposure?.level===3,'ORIGIN_COMPONENT_MODEL_REQUIRED',route.id);
 }
 const reviewIds=Array.isArray(delivery.delayedReviewTaskIds)?delivery.delayedReviewTaskIds:[];
 check(delivery.optionalDelayedReviewTaskIds===undefined||Array.isArray(delivery.optionalDelayedReviewTaskIds),'REVIEW_LIST_REQUIRED','delivery.optionalDelayedReviewTaskIds');
 const optionalReviews=Array.isArray(delivery.optionalDelayedReviewTaskIds)?delivery.optionalDelayedReviewTaskIds:[];
 for(const ids of [reviewIds,optionalReviews])check(new Set(ids).size===ids.length,'DUPLICATE_REVIEW','delivery');
 check(!reviewIds.some(id=>optionalReviews.includes(id)),'REVIEW_LISTS_OVERLAP','delivery');
 const optionalPractices=Array.isArray(delivery.optionalPracticeTaskIds)?delivery.optionalPracticeTaskIds:[];
 for(const id of [...reviewIds,...optionalReviews]){
  const t=T.get(id),r=t?.review;
  check(t?.stage==='REVIEW'&&t?.mode==='REVIEW'&&t?.format!=='COPY'&&t?.partition==='PUBLIC_CANDIDATE_PRACTICE'&&!optionalPractices.includes(id)&&!(delivery.optionalSupportRoutes||[]).some(route=>route.helperTaskId===id),'INVALID_DELAYED_REVIEW',id);
  check(r?.kind==='PUBLIC_PEDAGOGICAL_REVIEW'&&Number.isInteger(r.requestedDelayDays)&&r.requestedDelayDays>0&&r.newResearchForm===false&&r.sameSemanticFamilyIsIntentional===true&&r.observedIntervalRequired===true&&r.intermediateExposureMustBeReported===true&&r.changesExistingScheduler===false,'PUBLIC_REVIEW_POLICY_REQUIRED',id);
 }
 check(delivery.alternativeRouteGroups===undefined||Array.isArray(delivery.alternativeRouteGroups),'ALTERNATIVE_GROUPS_REQUIRED','delivery');
 const groups=Array.isArray(delivery.alternativeRouteGroups)?delivery.alternativeRouteGroups:[],groupIds=new Set(),members=new Set();
 for(const g of groups){
  check(typeof g.id==='string'&&g.id.length>0&&!groupIds.has(g.id),'DUPLICATE_ALTERNATIVE_GROUP',g.id);groupIds.add(g.id);
  const ids=Array.isArray(g.taskIds)?g.taskIds:[];
  check(ids.length>=2&&new Set(ids).size===ids.length,'ALTERNATIVE_MEMBERS_REQUIRED',g.id);refs(ids,T,'MISSING_TASK',g.id);
  check(ids.includes(g.defaultTaskId)&&sequence?.filter(id=>id===g.defaultTaskId).length===1,'ALTERNATIVE_DEFAULT_REQUIRED',g.id);
  check(sequence?.filter(id=>ids.includes(id)).length===1,'ONE_ALTERNATIVE_SLOT_REQUIRED',g.id);
  check(new Set(ids.map(id=>T.get(id)?.familyId)).size===1,'ALTERNATIVES_SHARE_FAMILY',g.id);
  for(const id of ids){check(!members.has(id),'ALTERNATIVE_MEMBER_REUSED',id);members.add(id);check(T.get(id)?.stage==='APPLICATION'&&T.get(id)?.mode==='APPLICATION','ALTERNATIVE_APPLICATION_REQUIRED',id);}
 }
 return {errors,coverage:{objectives:objectives.length,tasks:tasks.length,families:families.length,language:data.language,unitId:data.unitId}};
}
function selectFields(value,keys){return Object.fromEntries(keys.filter(k=>value?.[k]!==undefined).map(k=>[k,JSON.parse(JSON.stringify(value[k]))]));}
function projectTask(data,id){
 const checked=audit(data);if(checked.errors.length)throw Error(`Invalid candidate: ${checked.errors[0].code}`);
 const t=data.tasks.find(t=>t.id===id);if(!t)throw Error('Public task not found');
 const languageField='text'+data.language[0].toUpperCase()+data.language.slice(1);
 const stimulus=t.stimulus?.[languageField]??t.stimulus?.text??t.stimulus?.textPt??'';
 return {id:t.id,objectiveIds:[...t.objectiveIds],familyId:t.familyId,stage:t.stage,format:t.format,
  plannedModality:t.plannedModality,effectiveModality:t.effectiveModality,mode:t.mode,
  knowledgeUsedIds:[...t.knowledgeUsedIds],assessedKnowledgeIds:[...t.assessedKnowledgeIds],evidence:{mayClaimNewIndependent:t.evidence.mayClaimNewIndependent===true,countsForNote:false,grantsMinutes:false},
  ...(t.format==='CHOICE'?{}:{maxCharacters:t.response.maxCharacters??10000}),
  ...([...(data.delivery.delayedReviewTaskIds||[]),...(data.delivery.optionalDelayedReviewTaskIds||[])].includes(id)?{review:selectFields(t.review,['kind','requestedDelayDays','newResearchForm','sameSemanticFamilyIsIntentional','observedIntervalRequired','intermediateExposureMustBeReported','changesExistingScheduler'])}:{}),
  ...(t.response.responseMode?{responseMode:t.response.responseMode}:{}),
  ...(t.response.inputPolicy?{inputPolicy:selectFields(t.response.inputPolicy,['kind','allowIME','commitCompositionBeforeSubmission','romanizedCommittedAnswer','handwritingNotAssessed','requiresRealDeviceVerification','noAutomaticNFKCOrTransliteration','modelVisible','providedNameTokensAreLegitimateStimulus','uncommittedComposition','preserveRawDraft','canonicalEquivalenceRequiresAuthorizedImplementation','containsReferenceAnswer'])}:{}),
  ...(data.writingReadiness?.perTask?.find(r=>r.taskId===id)?{writingReadiness:selectFields(data.writingReadiness.perTask.find(r=>r.taskId===id),['taskId','usedGlyphIds','operationResourceIds','legacyEntryIdsRequired','allKanaMasteryRequired','includesSupportGlyphs','scriptProductionClaim','visibleJamoIds','allHangulMasteryRequired','referenceOutputIncluded','contextScope','responseKind'])}:{}),
  scenarioPt:t.scenarioPt,promptPt:t.promptPt,stimulusText:stimulus,responseLanguage:t.response.outputLanguage,stimulusLanguage:t.stimulus?.[languageField]!==undefined?data.language:t.stimulus?.textPt!==undefined?'pt-BR':'und',
  ...(t.format==='CHOICE'?{options:[...t.response.options],optionIds:[...t.response.optionIds]}:{})};
}
function contentBlocks(content){
 const blocks=[];
 for(const text of content.paragraphsPt||[])blocks.push({language:'pt-BR',text});
 for(const [field,language] of [['textPt','pt-BR'],['textEn','en'],['textEs','es'],['textFr','fr'],['textIt','it'],['textDe','de'],['textJa','ja'],['textKo','ko'],['explanationPt','pt-BR']])if(typeof content[field]==='string')blocks.push({language,text:content[field]});
 if(content.solutionText)blocks.push({language:content.solutionLanguage,text:content.solutionText});
 return blocks;
}
function projectSupport(data,taskId,level){
 const checked=audit(data);if(checked.errors.length)throw Error(`Invalid candidate: ${checked.errors[0].code}`);
 const t=data.tasks.find(t=>t.id===taskId),s=t?.supportLevels.find(s=>s.level===level);
 if(!s||!Number.isInteger(level)||level<1||level>4)throw Error('Public support level not found');
 const contents=[...data.supportContents,...data.objectives.flatMap(o=>[o.teaching,o.example])];
 const content=s.contentRef?contents.find(c=>c.id===s.contentRef):s;
 const contentId=s.contentRef||`${taskId}:support:${level}`;
 const exposures=s.affectedFamilyIds.map(familyId=>({contentId,familyId,intent:s.intent,effect:s.effect,level,scope:'OPPORTUNITY'}));
 for(const extra of [s.additionalExposure,...s.additionalExposures||[]].filter(Boolean))exposures.push({...extra,contentId,level:extra.familyId===t.familyId?level:0,scope:extra.familyId===t.familyId?'OPPORTUNITY':'CONTEXT'});
 const revealsSolution=exposures.some(e=>e.scope==='OPPORTUNITY'&&e.effect==='SOLUTION');
 const reveal= revealsSolution?{explicitSolutionRevealRequired:true,actionLabelPt:s.actionLabelPt||'Ver apoio que revela a solução',preRevealNoticePt:s.preRevealNoticePt||'Este apoio está marcado como solução desta questão. Você pode voltar à resposta sem abrir.'}:{};
 return {view:level,title:revealsSolution&&level===3?'Exemplo que revela a solução':['Pista','Passos','Exemplo parecido','Solução'][level-1],blocks:contentBlocks(content),exposures,nextLevel:level<4?level+1:null,...reveal};
}
function projectTeaching(data,objectiveId,kind='teaching'){
 const checked=audit(data);if(checked.errors.length)throw Error(`Invalid candidate: ${checked.errors[0].code}`);
 if(!['teaching','example'].includes(kind))throw Error('Unsupported public teaching kind');
 const o=data.objectives.find(o=>o.id===objectiveId),content=o?.[kind];if(!content)throw Error('Public teaching not found');
 return {id:content.id,objectiveIds:[o.id],title:o.targetPt,blocks:contentBlocks(content),introducedKnowledgeIds:[...content.introducesKnowledgeIds||[]],
  ...(content.scriptIntroduction?{scriptIntroduction:selectFields(content.scriptIntroduction,['textPt','introduceGlyphIds','usedGlyphIds','catalogRef','presentationRequiredBeforeTask','completionOfAllLegacyEntriesRequired','presentedInParagraphsPt','introduceJamoIds','noCanonicalAssemblyAnswerIncluded'])}:{}),
  exposures:[{...content.exposure,contentId:content.id,level:content.exposure.level||0,scope:'CONTEXT'}]};
}
function projectNavigation(data){
 const checked=audit(data);if(checked.errors.length)throw Error(`Invalid candidate: ${checked.errors[0].code}`);
 return {navigationContractVersion:1,alternativeRouteGroups:(data.delivery.alternativeRouteGroups||[]).map(g=>selectFields(g,['id','taskIds','defaultTaskId','rulePt'])),
  optionalReviewIds:[...data.delivery.optionalDelayedReviewTaskIds||[]],schedulePt:typeof data.delivery.schedulePt==='string'?data.delivery.schedulePt:''};
}
function projectWritingReadiness(data){
 const w=data.writingReadiness;if(!w)return null;
 return {...selectFields(w,['requiredLegacyEntryIds','requiresAll56LegacyEntries','allKanaMasteryRequired','requiresAll33LegacyEntries','allHangulMasteryRequired','readingSupportPolicy','publicContextPolicy','initialBlockModelCatalogIsPublic']),
  ...(w.glyphCatalog?{glyphCatalog:w.glyphCatalog.map(g=>selectFields(g,['id','surface','script','readingSupport','readingSupportLanguage','editorialStatus','scopePt']))}:{}),
  ...(w.jamoCatalog?{jamoCatalog:w.jamoCatalog.map(g=>selectFields(g,['id','surface','roles','layout','meaningPt','combinationParts','editorialStatus']))}:{}),
  ...(w.signOperations?{signOperations:w.signOperations.map(r=>selectFields(r,['id','taskIds']))}:{}),
  perObjective:(w.perObjective||[]).map(r=>selectFields(r,['objectiveId','usedGlyphIds','introduceGlyphIds','requiredLegacyEntryIds','requiresAllLegacyFoundations','meaningBeforeQuestionRequired','exposureDoesNotEqualMastery','usedJamoIds','introduceJamoIds','legacyEntryIdsRequired','allHangulMasteryRequired']))};
}
if(require.main===module){
 const root=path.resolve(__dirname,'../design/acclivitas/content/competency-pilot');
 const files=process.argv.slice(2).length?process.argv.slice(2):fs.readdirSync(root).filter(n=>n.endsWith('.json')).sort().map(n=>path.join(root,n));
 let failed=false;
 for(const file of files){try{const result=audit(JSON.parse(fs.readFileSync(file,'utf8')));console.log(JSON.stringify({file,...result}));failed||=result.errors.length>0;}catch(error){console.log(JSON.stringify({file,error:error.message}));failed=true;}}
 process.exitCode=failed?1:0;
}
module.exports={audit,projectTask,projectSupport,projectTeaching,projectWritingReadiness,projectNavigation};
