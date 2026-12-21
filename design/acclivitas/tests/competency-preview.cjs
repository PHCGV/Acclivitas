const {test}=require('node:test'),assert=require('node:assert/strict'),vm=require('node:vm');
const {build}=require('../../../tools/build-competency-preview.cjs');
function catalog(){const ctx={};vm.runInNewContext(build(),ctx);return JSON.parse(JSON.stringify(ctx.AcclivitasCompetencyCatalog));}
test('the offline catalog derives teaching, practice, explicit synthesis and support from the seven admitted candidate sources',()=>{
 const c=catalog();assert.deepEqual(Object.keys(c).sort(),['de','en','es','fr','it','ja','ko']);
 for(const d of Object.values(c)){
  assert.match(d.contentHash,/^[a-f0-9]{64}$/);assert.equal(d.humanReviewed,false);
  assert.ok(d.sequence.length>0);assert.equal(d.synthesisEntry.afterTaskId,d.sequence.at(-1));assert.equal(d.synthesisEntry.autoSubmit,false);assert.ok(d.synthesisEntry.labelPt?.trim());
  for(const id of d.sequence)assert.ok(d.contents[id]||d.tasks[id]);
  for(const entry of Object.values(d.tasks)){
   assert.equal('authorOnly'in entry.initial,false);assert.equal('correctIndex'in entry.initial,false);assert.equal('feedback'in entry.initial,false);
   assert.equal(entry.supports.length,4);assert.equal(entry.initial.evidence.grantsMinutes,false);
  }
 }
});
test('public contextual applications keep an explicit no-new policy in the generated consumer data',()=>{
 const c=catalog();for(const id of ['ES04-A-vos','ES04-A-courtesy','ES04-A-number'])assert.equal(c.es.tasks[id].initial.evidence.mayClaimNewIndependent,false);
 const r=c.en.routes[0];assert.equal(r.helperTaskId,'EN03-R-negative');assert.equal(c.en.sequence.includes(r.helperTaskId),false);assert.equal(r.activation,'EXPLICIT_ACTION_ONLY');
});
test('French solution text and language survive generation without placing it in the initial question',()=>{
 const c=catalog();const entry=Object.values(c.fr.tasks).find(e=>e.supports[3].blocks.some(b=>b.language==='fr'));
 assert.ok(entry);assert.ok(entry.supports[3].blocks.some(b=>b.language==='fr'&&b.text));assert.equal('solutionText'in entry.initial,false);
 assert.ok(c.fr.synthesis.model.some(b=>b.language==='fr'&&b.text));
});
test('generation is deterministic and never embeds the author casebook or a correction index',()=>{
 const one=build();assert.equal(one,build());assert.equal(one.includes('"correctIndex"'),false);assert.equal(one.includes('"authorOnly"'),false);
});

test('Japanese optional copy and internal writing requirements survive the catalog boundary',()=>{
 const c=catalog().ja;assert.deepEqual(c.optionalPracticeIds,['JA00-G-copy']);assert.equal(c.sequence.includes('JA00-G-copy'),false);
 assert.equal(c.writingReadiness.glyphCatalog.length,52);assert.equal(Object.values(c.tasks).filter(t=>t.initial.inputPolicy).length,19);
 assert.equal(Object.values(c.tasks).filter(t=>t.initial.writingReadiness).length,74);
});

test('Korean input context stays public and separated from the author assembly casebook',()=>{
 const c=catalog().ko,d=require('../content/competency-pilot/ko-a1-u01.json');
 assert.equal(c.writingReadiness.jamoCatalog.length,26);assert.equal(c.writingReadiness.allHangulMasteryRequired,false);
 assert.equal(c.optionalPracticeIds.length,1);assert.equal(c.sequence.includes(c.optionalPracticeIds[0]),false);
 assert.equal(Object.values(c.tasks).filter(t=>t.initial.inputPolicy).length,23);
 for(const t of d.tasks){const v=c.tasks[t.id].initial;assert.deepEqual(v.writingReadiness,d.writingReadiness.perTask.find(r=>r.taskId===t.id));
  if(t.response.inputPolicy)assert.deepEqual(v.inputPolicy,t.response.inputPolicy);
  assert.equal(v.evidence.mayClaimNewIndependent,false);assert.equal(JSON.stringify(v).includes('authoringOnlyWritingCoverage'),false);
 }
 const copy=c.tasks[c.optionalPracticeIds[0]].initial;assert.equal(copy.format,'COPY');assert.deepEqual(copy.assessedKnowledgeIds,[]);
 for(const o of d.objectives)assert.deepEqual(c.contents[o.teaching.id].scriptIntroduction,o.teaching.scriptIntroduction);
 assert.ok(c.synthesisEntry.labelPt);
});

test('navigation metadata preserves six authored alternative slots and all 94 public reviews',()=>{
 const c=catalog();let groups=0,main=0,optional=0;
 for(const d of Object.values(c)){
  assert.equal(d.navigationContractVersion,1);assert.ok(d.schedulePt);groups+=d.alternativeRouteGroups.length;main+=d.reviewIds.length;optional+=d.optionalReviewIds.length;
  for(const g of d.alternativeRouteGroups){assert.equal(d.sequence.filter(id=>g.taskIds.includes(id)).length,1);assert.equal(d.sequence.includes(g.defaultTaskId),true);}
  for(const id of [...d.reviewIds,...d.optionalReviewIds]){assert.equal(d.tasks[id].initial.review.kind,'PUBLIC_PEDAGOGICAL_REVIEW');assert.equal(d.tasks[id].initial.review.requestedDelayDays,7);}
 }
 assert.equal(groups,6);assert.equal(main,91);assert.equal(optional,3);
 assert.equal('review'in c.en.tasks['EN03-R-negative'].initial,false);assert.equal(c.ja.optionalReviewIds.includes('JA00-G-copy'),false);
});

test('pilot 0.0.7 distinguishes hints, explicit solutions and public practice', () => {
 const c = catalog();
 for (const [lang, ids] of Object.entries({
  en: ['EN04-A-write'],
  es: ['ES05-A-write', 'ES05-V'],
  fr: ['FR03-G-vous', 'FR04-R'],
 })) {
  for (const id of ids) {
   const example = c[lang].tasks[id].supports[2];
   assert.equal(example.explicitSolutionRevealRequired, true, id);
   assert.ok(example.preRevealNoticePt?.trim(), id);
  }
 }
 for (const {initial, supports} of Object.values(c.ko.tasks)) {
  assert.notDeepEqual(supports[2].blocks, supports[3].blocks, initial.id);
  assert.equal(initial.evidence.mayClaimNewIndependent, false, initial.id);
 }
 for (const d of Object.values(c)) {
  for (const id of [...d.reviewIds, ...d.optionalReviewIds]) {
   assert.equal(d.tasks[id].initial.review.newResearchForm, false, id);
  }
 }
});
