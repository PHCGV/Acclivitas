'use strict';
const {test}=require('node:test');
const assert=require('node:assert/strict');
const fs=require('node:fs'),vm=require('node:vm'),path=require('node:path');
const preview=path.resolve(__dirname,'../previews/tres-direcoes');
const N=require(path.join(preview,'candidate-navigation.js'));
const S=require(path.join(preview,'candidate-sessions.js'));
const State=require(path.join(preview,'competency-navigation-state.js'));
const E=require(path.join(preview,'learning-evidence.js'));
const Timing=require(path.join(preview,'candidate-review-timing.js'));
const ctx={};
vm.runInNewContext(fs.readFileSync(path.join(preview,'competency-catalog.js'),'utf8'),ctx);
const data=JSON.parse(JSON.stringify(ctx.AcclivitasCompetencyCatalog.en));
const spec={...data,contentIds:Object.keys(data.contents),tasks:Object.values(data.tasks).map(t=>t.initial),
 groups:data.alternativeRouteGroups,supportRoutes:data.routes};
const plan=N.compile(spec),sessionPlan=S.compile(spec);
const scope={profile:'preview:competency:en',courseId:data.unitId,language:'en',level:'A1',
 courseVersion:data.candidateVersion,contentHash:data.contentHash,policyVersion:'competency-preview-1'};

function fixture(){
 const values=new Map(),storage={getItem:key=>values.get(key)??null,setItem:(key,text)=>values.set(key,text)};
 const store=E.createStore({storage,now:()=>100});
 const records=()=>({opportunities:store.list(scope),exposureEvents:store.snapshot().events.filter(event=>event.type==='EXPOSURE')});
 let seq=0;
 const command=()=>`cmd-${++seq}`;
 function offer(taskId,sessionId){
  const task=data.tasks[taskId].initial,opportunityId=sessionId+':'+taskId;
  const key=store.offer(command(),{...scope,opportunityId,attemptId:opportunityId,itemId:taskId,
   familyId:task.familyId,objectiveIds:task.objectiveIds,format:task.format,mode:task.mode,
   plannedModality:task.plannedModality,effectiveModality:task.effectiveModality,
   historyKnown:false,mayClaimNewIndependent:false}).value.key;
  return {key,task};
 }
 function answer({key,task}){
  const response=task.format==='CHOICE'?{choiceIndex:0,choiceId:task.optionIds[0]}:{text:'Resposta fictícia'};
  store.submit(command(),key,{response,evaluation:{origin:'UNASSESSED',decision:'NOT_ASSESSED',objectiveIds:[]}});
 }
 const open=()=>State.create({plan,sessionPlan,scope,storage,records,id:()=> 'primary-run',legacyScope:scope});
 const present=key=>store.transition(command(),key,'PRESENTED');
 return {values,storage,store,records,offer,open,present,answer};
}
const options={sessionId:'review-one',kind:'PUBLIC_REVIEW',explicitAction:true,enter:true};
const first=sessionPlan.reviewIds[0],second=sessionPlan.reviewIds[1];

test('persist before OFFER, recover a pending presentation, advance only with the journal initial',()=>{
 const f=fixture(),nav=f.open(),main=nav.result().navigation.main;
 const created=nav.session('create',{...options,taskIds:[first,second]});
 assert.equal(created.saved,true);
 assert.equal(f.records().opportunities.length,0);
 assert.equal(f.open().result().navigation.active.sessionId,options.sessionId);
 const entry=f.offer(first,options.sessionId);
 assert.equal(nav.session('activate',options.sessionId).reason,'PRESENTATION_REQUIRED');
 assert.equal(nav.session('advance',options.sessionId).reason,'INITIAL_REQUIRED');
 f.present(entry.key);
 assert.equal(nav.session('activate',options.sessionId).navigation.sessions[0].status,'ACTIVE');
 f.answer(entry);
 const advanced=nav.session('advance',options.sessionId);
 assert.equal(advanced.saved,true);
 assert.equal(advanced.navigation.active.taskId,second);
 assert.equal(advanced.navigation.sessions[0].status,'PENDING');
 assert.deepEqual(f.open().result().navigation.main,main);
 assert.equal(f.records().opportunities.length,1);
 assert.equal(Object.hasOwn(advanced.navigation,'records'),false);
 assert.equal(JSON.stringify(advanced.navigation).includes('Resposta fictícia'),false);
});

test('leaving and resuming retains the same journal and restores the primary frame',()=>{
 const f=fixture(),nav=f.open(),initial=nav.result().navigation;
 const presentation={focusSelector:'#answer',editorSelector:'#answer',selectionStart:2,selectionEnd:5,
  selectionDirection:'backward',scrollTop:19,editorScrollLeft:12};
 nav.session('create',{...options,presentation});
 const {key}=f.offer(first,options.sessionId);
 f.present(key);
 assert.equal(nav.session('activate',options.sessionId).saved,true);
 assert.equal(nav.write({...initial.main,index:1}).reason,'SECONDARY_SESSION_ACTIVE');
 const left=nav.session('leave',{explicitAction:true});
 assert.deepEqual(left.restoredReturnTo.presentation,presentation);
 assert.deepEqual(left.navigation.active,initial.active);
 assert.deepEqual(left.navigation.main,initial.main);
 assert.equal(left.navigation.sessions[0].status,'INTERRUPTED');
 assert.equal(f.store.get(key).omitted,false);
 const reopened=f.open().session('resume',{sessionId:options.sessionId,explicitAction:true});
 assert.equal(reopened.saved,true);
 assert.equal(reopened.navigation.sessions[0].status,'ACTIVE');
 assert.equal(reopened.navigation.sessions[0].attemptRefs[0].opportunityKey,key);
});

test('write failure before the session is committed emits no OFFER and leaves the main cursor untouched',()=>{
 const f=fixture(),nav=f.open(),before=nav.result();
 const write=f.storage.setItem;
 f.storage.setItem=()=>{throw Error('quota');};
 assert.equal(nav.session('create',options).reason,'WRITE_FAILED');
 assert.deepEqual(nav.result().navigation,before.navigation);
 assert.equal(f.records().opportunities.length,0);
 f.storage.setItem=write;
 assert.equal(nav.session('create',options).saved,true);
 assert.equal(f.open().result().navigation.sessions.length,1);
});

test('a failed read after commit recovers the exact owned session without duplicating it',()=>{
 const f=fixture(),nav=f.open(),original=f.storage.getItem;
 const write=f.storage.setItem;
 let failNextRead=false;
 f.storage.setItem=(key,value)=>{write(key,value);failNextRead=true;};
 f.storage.getItem=key=>{if(failNextRead){failNextRead=false;throw Error('verification');}return original(key);};
 assert.equal(nav.session('create',options).saved,true);
 assert.equal(nav.check(),true);
 assert.equal(nav.result().navigation.active.sessionId,options.sessionId);
 assert.equal(nav.result().navigation.sessions.length,1);
 assert.equal(f.records().opportunities.length,0);
});

test('completed read-only sessions and explicit repeats keep distinct attempts',()=>{
 const f=fixture(),nav=f.open();
 nav.session('create',{...options,taskIds:[first]});
 const entry=f.offer(first,options.sessionId);
 f.present(entry.key);
 f.answer(entry);
 const done=nav.session('advance',options.sessionId);
 assert.equal(done.navigation.active.readOnlyReview,true);
 assert.equal(done.navigation.active.taskId,null);
 nav.session('leave',{explicitAction:true});
 const reopened=f.open();
 assert.equal(reopened.session('resume',{sessionId:options.sessionId,explicitAction:true}).navigation.active.readOnlyReview,true);
 reopened.session('leave',{explicitAction:true});
 const repeated=reopened.session('repeat',{explicitAction:true,sourceSessionId:options.sessionId,sessionId:'review-two',enter:true});
 assert.equal(repeated.saved,true);
 const [initial,repeat]=repeated.navigation.sessions;
 assert.equal(repeat.repeatOfSessionId,initial.sessionId);
 assert.notEqual(repeat.attemptRefs[0].opportunityKey,entry.key);
 assert.equal(f.records().opportunities.length,1);
});

test('additional practice requires a proven main choice and its journal is independent',()=>{
 const f=fixture(),nav=f.open(),main=nav.result().navigation.main,group=plan.groups[0];
 const [chosen,other]=group.taskIds;
 main.index=group.slotIndex;
 main.routeSelections[group.id]=chosen;
 nav.write(main);
 const params={...options,kind:'ALTERNATIVE_PRACTICE',groupId:group.id,taskId:other};
 assert.equal(nav.session('create',params).reason,'MAIN_ROUTE_NOT_LOCKED');
 const primary=f.offer(chosen,main.runId);
 f.present(primary.key);
 const created=nav.session('create',params);
 assert.equal(created.saved,true);
 assert.equal(created.navigation.active.taskId,other);
 const supplementary=f.offer(other,options.sessionId);
 f.present(supplementary.key);
 f.answer(supplementary);
 nav.session('advance',options.sessionId);
 assert.deepEqual(nav.session('leave',{explicitAction:true}).navigation.main,main);
 assert.equal(f.store.get(primary.key).initial,null);
 assert.notEqual(f.store.get(supplementary.key).initial,null);
});

test('an impossible ACTIVE cursor on a later step preserves bytes and offers no prompt',()=>{
 const f=fixture(),nav=f.open();
 nav.session('create',{...options,taskIds:[first,second]});
 const entry=f.offer(first,options.sessionId);
 f.present(entry.key);
 f.answer(entry);
 const advanced=nav.session('advance',options.sessionId);
 advanced.navigation.sessions[0].status='ACTIVE';
 const raw=JSON.stringify(advanced.navigation);
 f.values.set(advanced.key,raw);
 const reopened=f.open().result();
 assert.equal(reopened.status,'UNKNOWN');
 assert.equal(reopened.navigation.active.taskId,null);
 assert.equal(reopened.reason,'ACTIVE_WITHOUT_PRESENTATION');
 assert.equal(f.values.get(advanced.key),raw);
});

test('review anchors are fixed before OFFER, survive reload and cannot be backfilled',()=>{
 const f=fixture(),nav=f.open();
 const source=f.offer('EN01-A',nav.result().navigation.main.runId);
 f.present(source.key);
 f.answer(source);
 nav.session('create',{...options,taskIds:[first,second]});
 const attempt=nav.result().navigation.sessions[0].attemptRefs[0],opportunityKey=attempt.opportunityKey;
 const timing=Timing.capture({catalog:data,task:data.tasks[first].initial,scope,opportunityKey,
  events:f.store.snapshot().events,opportunities:f.store.list(scope)});
 const reserve={sessionId:options.sessionId,taskId:first,timing};
 assert.ok(timing.anchors.some(anchor=>anchor.eventId));
 assert.equal(nav.session('reserveTiming',reserve).saved,true);
 assert.equal(f.store.list(scope).length,1);
 const reopened=f.open();
 assert.deepEqual(reopened.result().navigation.sessions[0].intervalRefs[first].timing,timing);
 assert.equal(reopened.session('reserveTiming',reserve).reason,'TIMING_ALREADY_RESERVED');
 const entry=f.offer(first,options.sessionId);
 f.present(entry.key);f.answer(entry);
 assert.equal(reopened.session('advance',options.sessionId).saved,true);
 f.offer(second,options.sessionId);
 const orphanSnapshot={policyVersion:Timing.policyVersion,cutoffEventId:null,anchors:[]};
 assert.equal(reopened.session('reserveTiming',{...reserve,taskId:second,timing:orphanSnapshot}).reason,'OFFER_ALREADY_RECORDED_OR_UNAVAILABLE');
});
