const { test } = require('node:test');
const assert = require('node:assert/strict');
const { readFileSync } = require('node:fs');
const { resolve } = require('node:path');
const vm = require('node:vm');

test('japonês e coreano preservam os cursos A1–B2 completos e os gabaritos importados', () => {
  const context = vm.createContext({ window: {} });
  const root = resolve(__dirname, '..');
  for (const path of [
    'previews/tres-direcoes/data.js',
    'content/course-authoring.js',
    'content/japanese-a1-b2-data.js',
    'content/korean-a1-b2-data.js',
    'previews/tres-direcoes/asian-courses.js',
  ]) vm.runInContext(readFileSync(resolve(root, path), 'utf8'), context, { filename: path });
  const courses = vm.runInContext('COURSES', context);
  assert.deepEqual(Object.keys(courses), ['en', 'es', 'fr', 'it', 'de', 'ja', 'ko']);
  for (const [code, locale] of [['ja', 'ja-JP'], ['ko', 'ko-KR']]) {
    const course = courses[code];
    assert.equal(course.locale, locale);
    assert.deepEqual(Object.keys(course.levels), ['A1', 'A2', 'B1', 'B2']);
    assert.deepEqual(Object.values(course.levels).map(units => units.length), [12, 12, 24, 24]);
    const units = Object.values(course.levels).flat();
    assert.equal(units.length, 72);
    assert.equal(units.at(-1).id, `${code}-b2-u24`);
    const ids = new Set();
    let count = 0;
    for (const unit of units) {
      assert.equal(unit.lessons.length, 5);
      for (const lesson of unit.lessons) {
        assert.equal(lesson.length, 5);
        for (const item of lesson) {
          assert.ok(!ids.has(item.id)); ids.add(item.id);
          assert.equal(item.locale, locale);
          if (item.options) assert.equal(item.options[item.correctIndex], item.accepted[0]);
          else for (const answer of item.accepted) assert.ok(answer.length <= 400);
          count++;
        }
      }
    }
    assert.equal(count, 1800);
  }
});
