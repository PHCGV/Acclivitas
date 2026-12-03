const test = require('node:test');
const assert = require('node:assert/strict');
const { auditCatalog } = require('../../tools/audit-kmp-catalog.cjs');

test('audit traces every activity and production to a pending content-hashed human review', () => {
  const {summary, inventory, reviews} = auditCatalog();
  assert.equal(summary.resources,512); assert.equal(summary.units,504);
  assert.equal(summary.activities,12600); assert.equal(summary.productions,1344);
  assert.equal(summary.humanApproved,0);
  assert.equal(summary.reviewRecords,14455);
  assert.equal(inventory.length,504);
  assert.equal(new Set(reviews.map(r => `${r.kind}:${r.id}`)).size,reviews.length);
  assert(reviews.every(r => r.state === 'pending' && r.reviewer === null && r.reviewedAt === null));
  assert(reviews.every(r => /^[a-f0-9]{64}$/.test(r.contentSha256)));
  assert.deepEqual(summary.languages.map(c => c.language),['en','es','fr','it','de','ja','ko']);
});

test('JA/KO A1 and A2 guidance keeps only the source-authored reading aid and its disclosure level', () => {
  const fs = require('node:fs');
  const path = require('node:path');
  const {loadPrototype} = require('../../tools/audit-prototype-questions.cjs');
  const {L} = loadPrototype();
  const root = path.resolve(__dirname,'../shared/src/commonMain/composeResources/files/curriculum');
  const manifest = JSON.parse(fs.readFileSync(path.join(root,'manifest.json')));
  let aids=0;
  for(const c of manifest.courses.filter(c => ['ja','ko'].includes(c.language))) {
    for(const ref of c.units.filter(u => ['A1','A2'].includes(u.level))) {
      const unit = JSON.parse(fs.readFileSync(path.join(root,ref.resource)));
      for(const lesson of unit.lessons) for(const e of lesson.guided.entries) {
        if(!e.readingAid) continue;
        assert.equal(e.readingAid,L.P.readingFor(c.language,e.examples[0][0]));
        assert.equal(e.readingAidCollapsed,ref.level === 'A2');aids++;
      }
    }
  }
  assert(aids>0);
});
