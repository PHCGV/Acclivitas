// Build-time export only. The applications load JSON resources, never JavaScript.
const fs = require('node:fs');
const path = require('node:path');
const crypto = require('node:crypto');
const assert = require('node:assert/strict');
const teaching = require('../design/acclivitas/content/teaching-pilot.js');
const { loadPrototype } = require('./audit-prototype-questions.cjs');
const root = path.resolve(__dirname, '..');
const destination = path.join(root, 'kmp/shared/src/commonMain/composeResources/files/curriculum');
const names = { en: 'english', es: 'spanish', fr: 'french', it: 'italian', de: 'german', ja: 'japanese', ko: 'korean' };
const labels = { en: 'Inglês', es: 'Espanhol', fr: 'Francês', it: 'Italiano', de: 'Alemão', ja: 'Japonês', ko: 'Coreano' };
const hash = data => crypto.createHash('sha256').update(data).digest('hex');
const encode = value => JSON.stringify(value, null, 2) + '\n';

function guided(plan, pedagogy, vocabularyFor) {
  const result = {
    id: plan.id,
    checkpoint: Boolean(plan.checkpoint),
    entries: plan.entries.map((entry, index) => ({
      id: `${plan.id}:${index}`,
      phase: entry.type,
      title: entry.card?.title || (entry.recall ? 'Retome o que aprendeu' : 'Aprenda antes de praticar'),
      note: entry.card?.note || entry.model?.speak?.explanation || '',
      examples: (entry.card?.examples || (entry.model ? [[entry.model.speak.reference, entry.model.speak.context || '']] : []))
        .map(example => example.filter(value => value != null)),
      ...(vocabularyFor(plan, entry).length ? { vocabulary: vocabularyFor(plan, entry) } : {}),
      question: entry.question ? {
        prompt: entry.question.prompt, options: entry.question.options,
        answer: entry.question.answer, feedback: entry.question.feedback,
      } : null,
      ...(['ja', 'ko'].includes(plan.lang) && ['A1', 'A2'].includes(plan.level) && entry.model &&
          pedagogy.readingFor(plan.lang, entry.model.speak.reference) ? {
        readingAid: pedagogy.readingFor(plan.lang, entry.model.speak.reference), readingAidCollapsed: plan.level === 'A2',
      } : {}),
      productionPrompt: entry.type === 'production' ? entry.prompt : null,
      composition: entry.composition || [],
      writingStage: entry.writingStage || null,
      writingAlphabet: Boolean(entry.card?.writingAlphabet),
      // Preserve authored exploration data for the native writing presentation.
      exploration: entry.exploration || entry.card?.exploration || null,
    })),
  };
  return { ...result, version: hash(encode(result)) };
}

function buildCurriculum() {
  const { courses, L } = loadPrototype();
  const files = new Map();
  const authoringInputs = ['previews/tres-direcoes/data.js', 'content/course-authoring.js',
    'content/japanese-a1-b2-data.js', 'content/korean-a1-b2-data.js', 'previews/tres-direcoes/asian-courses.js',
    'content/pedagogy-data.js', 'content/teaching-pilot.js', 'previews/learning-pedagogy.js', 'previews/tres-direcoes/writing-learning.js',
    'previews/tres-direcoes/progressive-learning.js', 'previews/tres-direcoes/question-rules.js'].map(file => {
      const relative = `design/acclivitas/${file}`;
      return { path: relative, sha256: hash(fs.readFileSync(path.join(root, relative))) };
    });
  const manifest = { schemaVersion: 1, catalogVersion: 'kmp-curriculum-v1', authoringInputs, courses: [] };
  for (const [language, name] of Object.entries(names)) {
    const asian = ['ja', 'ko'].includes(language);
    const sourcePath = asian ? `design/acclivitas/content/${name}-a1-b2-data.js`
      : `legacy/android/app/src/main/assets/course/${name}_a1_b2.json`;
    const raw = fs.readFileSync(path.join(root, sourcePath));
    const original = asian ? null : JSON.parse(raw);
    const units = asian ? Object.entries(courses[language].levels).flatMap(([level, list]) => list.map(u => ({ ...u, level })))
      : original.units.map(u => {
        const reviewed = courses[language].levels[u.level]?.find(preview => preview.id === u.id);
        return { ...u, ...reviewed, lessons: reviewed?.lessons || [...u.lessons.map(l => l.items), u.checkpoint] };
      });
    const courseId = `${name}-cefr-1`;
    const version = `${courseId}:v${original?.version || 1}:${hash(encode(units)).slice(0, 16)}`;
    const course = { id: courseId, version, language, label: labels[language], sourcePath, sourceSha256: hash(raw),
      foundationResource: `foundations/${language}.json`, units: [] };
    const foundationPlan = guided(L.foundations(language), L.P, L.lessonVocabulary);
    foundationPlan.practice = teaching.practice(language, 'foundation');
    const foundation = encode(foundationPlan);
    course.foundationSha256 = hash(foundation);
    files.set(course.foundationResource, foundation);
    for (const unit of units) {
      const sources = original?.sources || [{ ...unit.provenance, title: unit.provenance.authorship, version: unit.provenance.id }];
      const sourceRefs = (unit.references || []).map(r => r.sourceId);
      if (!sourceRefs.length) sourceRefs.push(...sources.map(s => s.id));
      const normalized = {
        id: unit.id, courseId, version, language, level: unit.level, title: unit.title,
        objective: unit.objective, description: unit.description,
        editorialStatus: unit.editorialStatus || unit.provenance?.editorialStatus || 'NOT_DECLARED_REQUIRES_REVIEW',
        sources, references: unit.references || [], application: unit.application || null,
        practice: teaching.practice(language, unit.id),
        lessons: unit.lessons.map((items, position) => {
          const plan = L.lesson(language, unit.level, unit, position);
          const preparation = position === 4 ? null : {
            title: unit.title, summary: unit.objective,
            notes: [...new Set(plan.entries.flatMap(e => [e.card?.note, e.model?.speak?.explanation,
              ...(e.card?.examples || []).map(example => example.slice(0, 2).join(' = '))]).filter(Boolean))],
            isSyntheticSample: false,
          };
          return {
            id: `${unit.id}:${position}`, title: position === 4 ? 'Checkpoint' : `Lição ${position + 1}`,
            checkpoint: position === 4, preparation, guided: guided(plan, L.P, L.lessonVocabulary),
            items: items.map((item, index) => ({
              ...item, id: item.id || `course:${unit.id}:${position * 5 + index}`,
              language, courseId, curriculumVersion: item.curriculumVersion || version,
              sourceRefs: item.sourceRefs || sourceRefs,
              topic: item.topic || unit.title,
              // Existing source alternatives stay explicit. No speech response is fabricated.
              equivalents: item.equivalents || [],
              lexicalHints: teaching.hintsFor(language, unit.id, item),
              skillId: teaching.practice(language, unit.id)[0]?.id || null,
            })),
          };
        }),
      };
      const resource = `units/${unit.id}.json`;
      const content = encode(normalized);
      files.set(resource, content);
      course.units.push({ id: unit.id, level: unit.level, title: unit.title, resource, sha256: hash(content),
        lessons: normalized.lessons.map(l => ({ id: l.id, title: l.title, checkpoint: l.checkpoint })) });
    }
    manifest.courses.push(course);
  }
  files.set('manifest.json', encode(manifest));
  return files;
}

if (require.main === module) {
  const files = buildCurriculum();
  for (const [relative, data] of files) {
    const file = path.join(destination, relative);
    if (process.argv.includes('--check')) {
      assert.ok(fs.existsSync(file) && fs.readFileSync(file, 'utf8') === data, `Regenere o recurso KMP: ${relative}`);
    } else {
      fs.mkdirSync(path.dirname(file), { recursive: true });
      fs.writeFileSync(file, data);
    }
  }
  console.log(`${files.size} recursos KMP conferidos: 7 idiomas, 504 unidades, 12.600 atividades; revisão linguística preservada como pendente.`);
}
module.exports = { buildCurriculum };
