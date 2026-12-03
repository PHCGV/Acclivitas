const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const { loadPrototype } = require('../../tools/audit-prototype-questions.cjs');
const root = path.resolve(__dirname,'../shared/src/commonMain/composeResources/files/curriculum');
const load = p => JSON.parse(fs.readFileSync(path.join(root,p)));

test('KMP first-lesson teaching retains the vocabulary already displayed by the approved HTML', () => {
  const {courses,L}=loadPrototype();
  const manifest=load('manifest.json');
  for(const language of ['en','it','ja','ko']) {
    const course=manifest.courses.find(c=>c.language===language);
    const reference=course.units.find(u=>u.level==='A1');
    const entry=load(reference.resource).lessons[0].guided.entries[0];
    assert(entry.vocabulary?.length>=7,language+' lost the HTML first-lesson vocabulary');
    const source=L.lesson(language,'A1',courses[language].levels.A1[0],0);
    assert.deepEqual(entry.vocabulary,JSON.parse(JSON.stringify(L.lessonVocabulary(source,source.entries[0]))));
  }
});

test('speaking model context belongs to that model, not a different gap situation', () => {
  const {courses,L}=loadPrototype();
  const source=L.lesson('it','A1',courses.it.levels.A1[0],0).entries[0];
  const entry=load('units/it-a1-p01.json').lessons[0].guided.entries[0];
  assert.equal(entry.examples[0][1],source.model.speak.context);
  assert.notEqual(entry.examples[0][1],source.model.gap.context);
});

test('guided gap keeps the contextual constraint before the learner chooses', () => {
  const entry=load('units/it-a1-p01.json').lessons[0].guided.entries[0];
  assert(entry.question.prompt.includes('Na rua, à noite'));
});
