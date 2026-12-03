const test = require('node:test');
const assert = require('node:assert/strict');
const { buildCurriculum } = require('../../tools/build-kmp-curriculum.cjs');

test('export preserves all seven source courses, stable IDs, provenance and written capabilities', () => {
  const files = buildCurriculum();
  const manifest = JSON.parse(files.get('manifest.json'));
  assert.equal(manifest.schemaVersion, 1);
  assert.deepEqual(manifest.courses.map(c => c.language), ['en', 'es', 'fr', 'it', 'de', 'ja', 'ko']);
  assert.equal(manifest.courses.reduce((n, c) => n + c.units.length, 0), 504);
  const ids = new Set();
  let count = 0;
  for (const course of manifest.courses) {
    assert.equal(course.units.length, 72);
    for (const ref of course.units) {
      const unit = JSON.parse(files.get(ref.resource));
      assert.equal(unit.id, ref.id);
      assert.ok(unit.sources.length && unit.editorialStatus);
      assert.equal(unit.lessons.length, 5);
      for (const lesson of unit.lessons) {
        assert.equal(lesson.items.length, 5);
        for (const item of lesson.items) {
          assert.ok(!ids.has(item.id), item.id);
          ids.add(item.id); count++;
          assert.equal(item.language, course.language);
          assert.ok(item.curriculumVersion && item.courseId && item.sourceRefs.length);
          assert.ok(item.accepted.length);
        }
      }
    }
  }
  assert.equal(count, 12600);
  const first = JSON.parse(files.get('units/en-a1-01.json'));
  assert.equal(first.lessons[0].id, 'en-a1-01:0');
  assert.equal(first.lessons[0].items[0].id, 'course:en-a1-01:0');
  assert.equal(first.lessons[0].items[0].options[first.lessons[0].items[0].correctIndex], 'Maya');
  assert.equal(first.lessons[0].items[1].kind, 'LISTEN');
  assert.equal(first.lessons[0].items[4].kind, 'SPEAK');
  assert.equal(first.lessons[0].preparation.isSyntheticSample, false);
  const ja = JSON.parse(files.get('foundations/ja.json'));
  const ko = JSON.parse(files.get('foundations/ko.json'));
  assert.equal(ja.entries.filter(e => e.question).length, 56);
  assert.equal(ko.entries.filter(e => e.question).length, 33);
});
