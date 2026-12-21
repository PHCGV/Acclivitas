'use strict';
const {test}=require('node:test');
const assert=require('node:assert/strict');
const fs=require('node:fs'),vm=require('node:vm'),path=require('node:path');
const preview=path.resolve(__dirname,'../previews/tres-direcoes');
const E=require(path.join(preview,'learning-evidence.js'));
const Report=require(path.join(preview,'competency-local-report.js'));
const ctx={};
vm.runInNewContext(fs.readFileSync(path.join(preview,'competency-catalog.js'),'utf8'),ctx);
const catalog=ctx.AcclivitasCompetencyCatalog.en;
const scope={profile:'preview:competency:private',courseId:catalog.unitId,language:catalog.language,level:'A1',
 courseVersion:catalog.candidateVersion,contentHash:catalog.contentHash,policyVersion:'competency-preview-1'};
const mainId='private-main-run';
const reviewId=catalog.reviewIds[0],writeId='EN02-A-write',readId='EN02-A-read';
const evaluation={origin:'UNASSESSED',decision:'NOT_ASSESSED',objectiveIds:[]};
function fixture(){
 const store=E.createStore({storage:null,now:()=>100});let n=0;
 const command=()=>`synthetic-${++n}`;
 function offer(executionId,itemId,{responded=false,changes={}}={}){
  const source=catalog.tasks[itemId].initial,opportunityId=executionId+':'+itemId;
  const identity={...scope,opportunityId,attemptId:opportunityId,objectiveIds:source.objectiveIds,itemId,
   familyId:source.familyId,format:source.format,plannedModality:source.plannedModality,
   effectiveModality:source.effectiveModality,mode:source.mode,historyKnown:false,mayClaimNewIndependent:false,...changes};
  const key=store.offer(command(),identity).value.key;
  store.transition(command(),key,'PRESENTED');
  if(responded){
   const response=source.format==='CHOICE'?{choiceIndex:0,choiceId:source.optionIds[0]}:{text:'PRIVATE_ANSWER'};
   store.saveDraft(command(),key,response);
   store.submit(command(),key,{response,evaluation});
  }
  return key;
 }
 const navigation={main:{runId:mainId,routeSelections:{'EN02-application-route':writeId}},sessions:[]};
 function session(sessionId,kind,taskId,opportunityKey,status='PENDING',repeatOfSessionId=null){
  navigation.sessions.push({sessionId,kind,status,repeatOfSessionId,groupId:kind==='ALTERNATIVE_PRACTICE'?'EN02-application-route':null,
   taskIds:[taskId],attemptRefs:[{opportunityKey}]});
 }
 const build=()=>Report.create({scope,catalog,navigation,store});
 return {store,offer,session,build};
}
test('sections partition the scoped journal and keep review and repeat references opaque',()=>{
 const f=fixture();
 f.offer(mainId,writeId,{responded:true});
 f.offer(mainId,catalog.routes[0].helperTaskId);
 const review=f.offer('private-review',reviewId,{responded:true});
 const repeated=f.offer('private-repeat',reviewId);
 const reading=f.offer('private-reading',readId);
 f.offer('es-fixture',writeId,{changes:{profile:'another-profile'}});
 f.offer('private-unknown',writeId);
 f.session('private-review','PUBLIC_REVIEW',reviewId,review,'DONE');
 f.session('private-repeat','PUBLIC_REVIEW',reviewId,repeated,'INTERRUPTED','private-review');
 f.session('private-reading','ALTERNATIVE_PRACTICE',readId,reading);
 const report=f.build();
 const lanes=Object.fromEntries(report.sections.map(section=>[section.lane,section]));
 assert.deepEqual(Object.keys(lanes),['MAIN','HELPER','PUBLIC_REVIEW','ALTERNATIVE_PRACTICE','UNATTRIBUTED']);
 assert.deepEqual(report.sections.map(({totals})=>[totals.offered,totals.responded]),[[1,1],[1,0],[2,1],[1,0],[1,0]]);
 assert.equal(lanes.MAIN.routeChoices[0].itemId,writeId);
 assert.equal(lanes.PUBLIC_REVIEW.opportunities[1].sessionReference,'session-2');
 assert.equal(lanes.PUBLIC_REVIEW.sessions[1].repeatOfSessionReference,'session-1');
 assert.equal(lanes.PUBLIC_REVIEW.sessions[1].intervalState,'UNKNOWN');
 assert.equal(lanes.PUBLIC_REVIEW.totals.verifiedWriting,0);
 const json=JSON.stringify(report);
 for(const token of [mainId,'private-review','private-repeat','private-reading','private-unknown',scope.profile,'PRIVATE_ANSWER','another-profile'])assert.ok(!json.includes(token),token);
 assert.equal(f.store.list(scope).length,6);
});
test('selecting lanes exports only those lanes, including their nested counts',()=>{
 const f=fixture();
 const review=f.offer('review-a',reviewId);
 const second=f.offer('review-b',reviewId,{responded:true});
 const rogue=f.offer('review-c',reviewId,{responded:true});
 f.session('review-a','PUBLIC_REVIEW',reviewId,review);
 f.session('review-b','PUBLIC_REVIEW',reviewId,second,'DONE');
 const file=Report.select(f.build(),['PUBLIC_REVIEW']);
 assert.equal(file.sections.length,1);
 const [publicReview]=file.sections;
 assert.deepEqual(publicReview.totals.groups.map(group=>group.counts.offered),publicReview.totals.groups.map(()=>2));
 assert.equal(publicReview.totals.offered,2);
 assert.equal(publicReview.totals.responded,1);
 const direct=f.store.exportReport(scope,{opportunityKeys:[rogue]});
 assert.equal(direct.totals.offered,1);
 assert.equal(direct.totals.responded,1);
 assert.equal(f.store.exportReport(scope).totals.offered,3);
 assert.deepEqual(Report.select(f.build(),['UNKNOWN_FUTURE_LANE']).sections,[]);
});
test('a reserved session without an offer stays visible with zero offers or responses',()=>{
 const f=fixture();
 f.session('private-review','PUBLIC_REVIEW',reviewId,'unoffered');
 const [section]=f.build().sections;
 assert.deepEqual([section.totals.offered,section.totals.presented,section.totals.responded],[0,0,0]);
 assert.equal(section.sessions[0].status,'PENDING');
 assert.deepEqual(section.sessions[0].opportunities,[]);
});
