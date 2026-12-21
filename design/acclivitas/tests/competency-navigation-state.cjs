const {test}=require('node:test'),assert=require('node:assert/strict');
const N=require('../previews/tres-direcoes/candidate-navigation.js'),S=require('../previews/tres-direcoes/competency-navigation-state.js');
const fs=require('node:fs'),vm=require('node:vm');
const ctx={};vm.runInNewContext(fs.readFileSync('design/acclivitas/previews/tres-direcoes/competency-catalog.js','utf8'),ctx);
const data=JSON.parse(JSON.stringify(ctx.AcclivitasCompetencyCatalog.en));
const plan=N.compile({...data,contentIds:Object.keys(data.contents),tasks:Object.values(data.tasks).map(t=>t.initial),groups:data.alternativeRouteGroups,supportRoutes:data.routes});
const scope={profile:'preview:competency:en',courseId:data.unitId,language:'en',level:'A1',courseVersion:data.candidateVersion,contentHash:data.contentHash,policyVersion:'competency-preview-1'};
const empty=()=>({opportunities:[],exposureEvents:[]});
function fixture(){const values=new Map(),storage={getItem:k=>values.get(k)??null,setItem:(k,v)=>values.set(k,v)};return {values,storage,open:(extra={})=>S.create({plan,scope,storage,records:empty,id:()=> 'fixture-new',legacyScope:scope,...extra})};}
const legacyKey=`acclivitas.preview.competencyCursor.v1:en:${data.contentHash}`;
test('a new navigation is persisted before presentation and a route survives without an offered task',()=>{
 const f=fixture(),s=f.open(),r=s.result();assert.equal(r.status,'READY');assert.equal(r.saved,true);assert.equal(r.navigation.main.runId,'fixture-new');
 const m=r.navigation.main,g=plan.groups[0];m.index=g.slotIndex;m.routeSelections={[g.id]:g.taskIds[0]};assert.equal(s.write(m).saved,true);
 const next=f.open().result();assert.equal(next.navigation.main.routeSelections[g.id],g.taskIds[0]);assert.equal(next.navigation.active.taskId,g.taskIds[0]);assert.equal(next.navigation.main.index,g.slotIndex);
 assert.equal(f.values.has(legacyKey),false);
});
test('migration preserves legacy bytes and run identity without rewriting the evidence journal',()=>{
 const f=fixture(),raw=JSON.stringify({schemaVersion:1,runId:'legacy-run',index:0,stage:'main'});f.values.set(legacyKey,raw);
 const r=f.open().result();assert.equal(r.status,'READY');assert.equal(r.navigation.main.runId,'legacy-run');assert.equal(f.values.get(legacyKey),raw);assert.equal(f.values.size,2);
});
test('corrupt/future/cross-scope navigation and unknown legacy history preserve bytes and create no replacement',()=>{
 for(const raw of ['{broken',JSON.stringify({schemaVersion:4}),JSON.stringify({schemaVersion:1,runId:'old',index:plan.sequence.length,stage:'done'})]){
  const f=fixture();f.values.set(legacyKey,raw);const r=f.open().result();assert.notEqual(r.status,'READY');assert.equal(r.saved,false);assert.equal(f.values.get(legacyKey),raw);assert.equal(f.values.size,1);
 }
 const f=fixture(),s=f.open(),key=s.result().key,raw=JSON.stringify({...s.result().navigation,scope:{...scope,profile:'foreign'}});f.values.set(key,raw);
 assert.equal(f.open().result().status,'INVALID');assert.equal(f.values.get(key),raw);
});
test('failed route persistence does not replace the prior navigation and retries keep the same run',()=>{
 const f=fixture(),s=f.open(),before=s.result(),raw=f.values.get(before.key),m=JSON.parse(JSON.stringify(before.navigation.main));m.index=plan.groups[0].slotIndex;m.routeSelections={[plan.groups[0].id]:plan.groups[0].taskIds[0]};
 const set=f.storage.setItem;f.storage.setItem=()=>{throw Error('quota');};assert.equal(s.write(m).saved,false);assert.equal(f.values.get(before.key),raw);assert.deepEqual(s.result().navigation,before.navigation);
 f.storage.setItem=set;assert.equal(s.write(m).saved,true);assert.equal(f.open().result().navigation.main.runId,before.navigation.main.runId);
});
test('a second writer or a legacy cursor change is detected and never overwritten',()=>{
 for(const legacy of [false,true]){
  const f=fixture(),a=f.open(),b=f.open(),r=a.result(),m=r.navigation.main;m.index=1;
  if(legacy)f.values.set(legacyKey,'foreign bytes');else assert.equal(b.write(m).saved,true);
  const key=legacy?legacyKey:r.key,raw=f.values.get(key);assert.equal(a.check(),false);assert.equal(a.write(m).saved,false);assert.equal(a.result().reason,'STORAGE_CHANGED');assert.equal(f.values.get(key),raw);
 }
});
test('read failures and missing legacy provenance fail closed without a write',()=>{
 const f=fixture();f.storage.getItem=()=>{throw Error('denied');};assert.equal(f.open().result().status,'INVALID');assert.equal(f.values.size,0);
 const g=fixture(),raw=JSON.stringify({schemaVersion:1,runId:'old',index:0,stage:'main'});g.values.set(legacyKey,raw);assert.equal(g.open({legacyScope:null}).result().status,'INVALID');assert.equal(g.values.size,1);
});
