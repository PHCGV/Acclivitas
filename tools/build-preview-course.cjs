// Exporta somente a primeira unidade de cada nivel, sem alterar os cursos de origem.
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const assert = require('node:assert/strict');
const root = path.resolve(__dirname, '..');
const preview = path.join(root, 'design/acclivitas/previews');
const scope = { window: {} };
vm.runInNewContext(fs.readFileSync(path.join(preview, 'learning-content.js'), 'utf8'), scope);
const units = {};
for (const [lang, file] of [['en', 'english_a1_b2.json'], ['es', 'spanish_a1_b2.json']]) {
  const source = JSON.parse(fs.readFileSync(path.join(root, 'android/app/src/main/assets/course', file), 'utf8'));
  units[lang] = {};
  for (const level of ['A1', 'A2', 'B1', 'B2']) {
    const unit = source.units.find(item => item.level === level);
    assert.ok(unit, `${lang}/${level}: unidade ausente`);
    assert.equal(unit.lessons.length, 4);
    const steps = [...unit.lessons.map((lesson, index) => ({ id: `${unit.id}:${index}`, title: `Lição ${index + 1}`, kind: 'lesson', items: lesson.items })),
      { id: `${unit.id}:4`, title: 'Checkpoint', kind: 'checkpoint', items: unit.checkpoint }];
    for (const step of steps) assert.equal(step.items.length, 5, step.id);
    assert.equal(JSON.stringify(steps[0].items), JSON.stringify(scope.window.coursePreviewData[lang][level].items), `${lang}/${level}: a primeira lição mudou; revisar migração`);
    units[lang][level] = { id: unit.id, title: unit.title, objective: unit.objective, steps };
  }
}
const output = '// Gerado por tools/build-preview-course.cjs. Fonte autoral: assets/course/{english,spanish}_a1_b2.json.\n// Uma unidade por idioma/nivel: quatro licoes e um checkpoint; nao representa os cursos completos.\nwindow.coursePreviewUnits = ' + JSON.stringify(units, null, 2) + ';\n';
const target = path.join(preview, 'learning-unit-content.js');
if (process.argv.includes('--check')) {
  assert.equal(fs.readFileSync(target, 'utf8').replace(/\r\n/g, '\n'), output, 'O conteudo da previa esta desatualizado');
  console.log('Conteudo confere: 8 unidades, 40 etapas, 200 atividades; primeiras licoes preservadas.');
} else {
  fs.writeFileSync(target, output);
  console.log('Exportadas 8 unidades, 40 etapas e 200 atividades.');
}
