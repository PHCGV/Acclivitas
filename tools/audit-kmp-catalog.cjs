// Read-only audit of source/export parity. Review records never imply human approval.
const fs = require('node:fs');
const path = require('node:path');
const crypto = require('node:crypto');
const assert = require('node:assert/strict');
const { buildCurriculum } = require('./build-kmp-curriculum.cjs');
const root = path.resolve(__dirname, '..');
const packaged = path.join(root, 'kmp/shared/src/commonMain/composeResources/files/curriculum');
const sha = bytes => crypto.createHash('sha256').update(bytes).digest('hex');
function auditCatalog() {
  const generated = buildCurriculum();
  const manifestBytes = fs.readFileSync(path.join(packaged, 'manifest.json'));
  const manifest = JSON.parse(manifestBytes);
  const inventory = [], reviews = [], ids = new Set();
  const pending = (kind, id, language, version, content, extra = {}) => ({
    kind, id, language, version, contentSha256: sha(JSON.stringify(content)),
    state: 'pending', reviewer: null, reviewedAt: null, findings: [], content, ...extra,
  });
  for (const [file, expected] of generated) assert.equal(fs.readFileSync(path.join(packaged, file), 'utf8'), expected, `Export mismatch: ${file}`);
  for (const input of manifest.authoringInputs) assert.equal(sha(fs.readFileSync(path.join(root, input.path))), input.sha256, input.path);
  for (const course of manifest.courses) {
    assert.equal(sha(fs.readFileSync(path.join(root, course.sourcePath))), course.sourceSha256, course.id);
    const foundation = JSON.parse(fs.readFileSync(path.join(packaged, course.foundationResource)));
    reviews.push(pending('foundation', foundation.id, course.language, foundation.version, foundation));
    for (const ref of course.units) {
      const bytes = fs.readFileSync(path.join(packaged, ref.resource));
      assert.equal(sha(bytes), ref.sha256, ref.id);
      const unit = JSON.parse(bytes);
      const row = { language: course.language, courseId: course.id, courseVersion: course.version,
        unitId: unit.id, level: unit.level, resource: ref.resource, sha256: ref.sha256,
        sourcePath: course.sourcePath, sourceSha256: course.sourceSha256,
        editorialStatus: unit.editorialStatus, sources: unit.sources, references: unit.references,
        lessons: unit.lessons.length, activities: 0, productions: 0,
        application: !!unit.application, kinds: {} };
      reviews.push(pending('unit', unit.id, course.language, unit.version, {
        title: unit.title, objective: unit.objective, description: unit.description,
        application: unit.application, sources: unit.sources, references: unit.references,
      }, { level: unit.level, sourcePath: course.sourcePath, resourceSha256: ref.sha256 }));
      for (const lesson of unit.lessons) {
        for (const item of lesson.items) {
          assert(!ids.has(item.id), `Duplicate ID: ${item.id}`); ids.add(item.id);
          assert.equal(item.language, course.language); assert.equal(item.courseId, course.id);
          row.activities++; row.kinds[item.kind] = (row.kinds[item.kind] || 0) + 1;
          reviews.push(pending('activity', item.id, course.language, course.version, item,
            { level: unit.level, unitId: unit.id, lessonId: lesson.id }));
        }
        for (const entry of lesson.guided.entries.filter(e => e.productionPrompt)) {
          row.productions++;
          reviews.push(pending('production', entry.id, course.language, lesson.guided.version, entry,
            { level: unit.level, unitId: unit.id, lessonId: lesson.id }));
        }
      }
      inventory.push(row);
    }
  }
  const languages = manifest.courses.map(c => ({ language: c.language, courseId: c.id, version: c.version,
    units: inventory.filter(r => r.language === c.language).length,
    lessons: inventory.filter(r => r.language === c.language).reduce((n,r) => n+r.lessons,0),
    activities: inventory.filter(r => r.language === c.language).reduce((n,r) => n+r.activities,0),
    foundation: c.foundationResource }));
  return { summary: { manifestSha256: sha(manifestBytes), resources: generated.size,
    languages, units: inventory.length, activities: ids.size,
    productions: inventory.reduce((n,r) => n+r.productions,0),
    reviewRecords: reviews.length, humanApproved: 0, sourceAndExportParity: true }, inventory, reviews };
}
if (require.main === module) {
  const output = process.argv[2];
  assert(output, 'Usage: node tools/audit-kmp-catalog.cjs OUTPUT_DIRECTORY');
  const result = auditCatalog(); fs.mkdirSync(output, { recursive: true });
  for (const key of ['summary', 'inventory']) fs.writeFileSync(path.join(output, `${key}.json`), JSON.stringify(result[key], null, 2)+'\n');
  fs.writeFileSync(path.join(output, 'review-pending.jsonl'), result.reviews.map(r => JSON.stringify(r)).join('\n')+'\n');
  const pilot = result.reviews.filter(r => r.kind === 'unit' && r.level === 'A1')
    .filter((r, i, all) => all.findIndex(x => x.language === r.language) === i).map(r => r.id);
  fs.writeFileSync(path.join(output, 'review-pilot.json'), JSON.stringify({ state: 'pending', unitIds: pilot,
    records: result.reviews.filter(r => pilot.includes(r.unitId || r.id) || r.kind === 'foundation') }, null, 2)+'\n');
  process.stdout.write(JSON.stringify(result.summary, null, 2)+'\n');
}
module.exports = { auditCatalog };
