// Exporta a prévia de idiomas sem alterar nenhuma fonte:
// - EN/ES: a primeira unidade de cada nível, lida dos cursos autorais Android (somente leitura);
// - FR/IT: a unidade piloto A1 da fonte editável design/acclivitas/content/pilot-a1-fr-it.js, validada item a item.
// Sem argumentos grava learning-unit-content.js; com --check apenas confere os dados exportados (não escreve).
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const assert = require('node:assert/strict');
const root = path.resolve(__dirname, '..');
const preview = path.join(root, 'design/acclivitas/previews');
const PILOT_SOURCE = 'design/acclivitas/content/pilot-a1-fr-it.js';
const PENDING = 'piloto — revisão humana de idioma pendente';
const KINDS = ['CHOICE', 'GAP', 'LISTEN', 'SPEAK', 'TEXT'];
// Carrega um script de dados (window.X = ...) em contexto isolado e traz o valor para este realm via JSON.
function loadData(code, name, filename) {
  const scope = { window: {} };
  vm.runInNewContext(code, scope, { filename });
  assert.ok(scope.window[name], `${filename}: window.${name} ausente`);
  return JSON.parse(JSON.stringify(scope.window[name]));
}
const legacy = loadData(fs.readFileSync(path.join(preview, 'learning-content.js'), 'utf8'), 'coursePreviewData', 'learning-content.js');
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
    assert.equal(JSON.stringify(steps[0].items), JSON.stringify(legacy[lang][level].items), `${lang}/${level}: a primeira lição mudou; revisar migração`);
    units[lang][level] = { id: unit.id, title: unit.title, objective: unit.objective, steps };
  }
}

// Pilotos FR/IT: exportados como estão na fonte, depois de validar forma, gabaritos, proveniência e estado editorial.
const pilots = loadData(fs.readFileSync(path.join(root, PILOT_SOURCE), 'utf8'), 'coursePilotSource', PILOT_SOURCE);
assert.deepEqual(Object.keys(pilots), ['fr', 'it'], 'pilotos esperados: fr e it');
for (const [lang, locale] of [['fr', 'fr-FR'], ['it', 'it-IT']]) {
  assert.deepEqual(Object.keys(pilots[lang]), ['A1'], `${lang}: somente A1 nesta etapa`);
  const unit = pilots[lang].A1, prov = unit.provenance, where = `${lang}/A1`;
  assert.equal(unit.id, `${lang}-a1-p01`, where);
  assert.equal(unit.pilot, true, `${where}: unidade piloto`);
  for (const key of ['title', 'objective', 'description']) assert.ok(typeof unit[key] === 'string' && unit[key].trim(), `${where}: ${key}`);
  assert.ok(prov && typeof prov.id === 'string' && /original/i.test(prov.authorship), `${where}: autoria original`);
  assert.deepEqual(prov.externalTextSources, [], `${where}: nenhuma fonte textual externa importada`);
  assert.equal(prov.editorialStatus, PENDING, `${where}: estado editorial`);
  assert.ok(typeof prov.license === 'string' && prov.license.trim(), `${where}: condições de uso`);
  assert.equal(unit.steps.length, 5, where);
  const ids = new Set(), prompts = new Set();
  unit.steps.forEach((step, s) => {
    const tag = s === 4 ? 'cp' : `l${s + 1}`;
    assert.equal(step.id, `${unit.id}:${s}`);
    assert.equal(step.kind, s === 4 ? 'checkpoint' : 'lesson', step.id);
    assert.equal(step.title, s === 4 ? 'Checkpoint' : `Lição ${s + 1}`, step.id);
    assert.equal(step.items.length, 5, step.id);
    step.items.forEach((item, i) => {
      const at = `${step.id}#${i}`, lines = item.prompt.split('\n');
      assert.equal(item.id, `${unit.id}-${tag}-0${i + 1}`, at);
      assert.ok(KINDS.includes(item.kind), at);
      assert.equal(item.locale, locale, at);
      assert.equal(item.provenance, prov.id, `${at}: proveniência`);
      assert.equal(item.editorialStatus, PENDING, `${at}: estado editorial`);
      for (const key of ['context', 'prompt', 'reference', 'explanation', 'helpPt']) assert.ok(typeof item[key] === 'string' && item[key].trim(), `${at}: ${key}`);
      assert.ok(Array.isArray(item.accepted) && item.accepted.length > 0 && item.accepted.every(t => typeof t === 'string' && t.trim()), `${at}: accepted`);
      if (item.kind === 'CHOICE' || item.kind === 'LISTEN') {
        assert.ok(Array.isArray(item.options) && item.options.length === 4 && new Set(item.options).size === 4, `${at}: quatro alternativas distintas`);
        assert.equal(item.options[item.correctIndex], item.accepted[0], `${at}: gabarito`);
        assert.equal(item.accepted.length, 1, `${at}: uma única resposta`);
      } else assert.equal(item.options, undefined, at);
      if (item.kind === 'LISTEN' || item.kind === 'SPEAK') assert.equal(item.speakText, item.reference, at);
      if (item.kind === 'LISTEN') assert.match(item.prompt, /^Situação: .+ Ouça\. .+\?$/, at);
      if (item.kind === 'CHOICE' || item.kind === 'TEXT') assert.equal(lines.length, 3, `${at}: instrução, texto e pergunta`);
      if (item.kind === 'TEXT') for (const text of item.accepted) assert.ok(lines[1].includes(text), `${at}: resposta copiada do texto`);
      if (item.kind === 'GAP') {
        const bank = (item.prompt.match(/Banco:\s*([^\n]+)/) || [])[1]?.split(' · ') || [];
        assert.equal(lines.length, 2, at);
        assert.ok(bank.includes(item.accepted[0]), `${at}: resposta no banco`);
        assert.ok(lines[1].includes('____'), `${at}: lacuna`);
        assert.ok(!lines[0].split('Banco:')[0].toLowerCase().includes(item.accepted[0].toLowerCase()), `${at}: instrução não revela a resposta`);
        assert.equal(lines[1].replace('____', item.accepted[0]), item.reference, `${at}: frase completa`);
      }
      if (item.kind === 'SPEAK') {
        assert.equal(lines.length, 2, at);
        assert.equal(lines[1], item.reference, at);
        assert.equal(item.accepted[0], item.reference, at);
      }
      assert.ok(!ids.has(item.id) && !prompts.has(item.prompt), `${at}: item repetido`);
      ids.add(item.id); prompts.add(item.prompt);
    });
    assert.deepEqual([...new Set(step.items.map(item => item.kind))].sort(), KINDS, `${step.id}: cinco formatos`);
  });
  units[lang] = { A1: unit };
}

const all = Object.values(units).flatMap(byLevel => Object.values(byLevel));
const totals = { units: all.length, steps: all.reduce((n, u) => n + u.steps.length, 0), items: all.reduce((n, u) => n + u.steps.reduce((m, s) => m + s.items.length, 0), 0) };
assert.deepEqual(totals, { units: 10, steps: 50, items: 250 });
// Biblioteca + fontes autorais: carrega em vm, na ordem da página, a amostra antiga, as unidades exportadas, a biblioteca,
// as fontes ../content/*.js listadas no HTML e o registro de cursos; valida a coleção completa em memória (não grava nada).
const SCRIPT_HEAD = ['learning-content.js', 'learning-unit-content.js', 'learning-course-library.js'];
const SCRIPT_TAIL = [
  'learning-courses.js', 'learning-progress.js', 'learning-audio.js',
  '../content/pedagogy-data.js', 'learning-pedagogy.js', 'welcome-motion-prototype.js',
];
function checkLibrary(exportedCode) {
  const html = fs.readFileSync(path.join(preview, 'welcome-motion-prototype.html'), 'utf8');
  const srcs = [...html.matchAll(/<script src="([^"]+)"><\/script>/g)].map(match => match[1]);
  const at = srcs.indexOf('learning-courses.js');
  assert.deepEqual(srcs.slice(0, 3), SCRIPT_HEAD, 'ordem dos scripts: conteúdo exportado e biblioteca primeiro');
  assert.deepEqual(srcs.slice(at), SCRIPT_TAIL, 'ordem dos scripts: registro, progresso, áudio, pedagogia e prévia');
  const authored = srcs.slice(3, at);
  for (const src of authored) assert.match(src, /^\.\.\/content\/[a-z0-9-]+\.js$/, `${src}: fontes autorais ficam em design/acclivitas/content/`);
  const scope = { window: {} };
  vm.createContext(scope);
  const run = (file, code) => vm.runInContext(code, scope, { filename: file });
  run('learning-content.js', fs.readFileSync(path.join(preview, 'learning-content.js'), 'utf8'));
  run('learning-unit-content.js', exportedCode);
  run('learning-course-library.js', fs.readFileSync(path.join(preview, 'learning-course-library.js'), 'utf8'));
  for (const src of authored) run(src, fs.readFileSync(path.join(preview, src), 'utf8'));
  run('learning-courses.js', fs.readFileSync(path.join(preview, 'learning-courses.js'), 'utf8'));
  const tracks = JSON.parse(JSON.stringify(scope.window.coursePreviewTracks));
  // As primeiras unidades (EN/ES Android e pilotos FR/IT) continuam sendo exatamente as exportadas.
  for (const lang of Object.keys(units)) for (const level of Object.keys(units[lang]))
    assert.equal(JSON.stringify(tracks[lang][level][0]), JSON.stringify(units[lang][level]), `${lang}/${level}: primeira unidade preservada`);
  const ids = new Set();
  let unitCount = 0, itemCount = 0;
  for (const [lang, byLevel] of Object.entries(tracks)) for (const [level, list] of Object.entries(byLevel)) {
    assert.ok(scope.window.AcclivitasCourses.has(lang, level), `${lang}/${level}: nível registrado no catálogo`);
    for (const unit of list) {
      assert.ok(!ids.has(unit.id), `${unit.id}: unidade repetida`);
      ids.add(unit.id); unitCount++;
      itemCount += unit.steps.reduce((n, step) => n + step.items.length, 0);
    }
  }
  assert.ok(scope.window.AcclivitasLibrary.isClosed(), 'learning-courses.js fecha o registro');
  return `biblioteca: ${unitCount} unidades, ${itemCount} atividades nas trilhas; ${authored.length} fonte(s) autoral(is) carregada(s)`;
}

const HEADER = '// Gerado por tools/build-preview-course.cjs. Fontes: assets/course/{english,spanish}_a1_b2.json (somente leitura) e design/acclivitas/content/pilot-a1-fr-it.js.\n// EN/ES: uma unidade por nivel. FR/IT: uma unidade piloto A1. Quatro licoes e um checkpoint cada; nao representa os cursos completos.\n';
const output = HEADER + 'window.coursePreviewUnits = ' + JSON.stringify(units, null, 2) + ';\n';
const target = path.join(preview, 'learning-unit-content.js');
const summary = `${totals.units} unidades, ${totals.steps} etapas, ${totals.items} atividades`;
if (process.argv.includes('--check')) {
  // Confere os dados exportados (valores e ordem das chaves) e o cabeçalho; fins de linha são normalizados.
  const current = fs.readFileSync(target, 'utf8').replace(/\r\n/g, '\n');
  assert.ok(current.startsWith(HEADER), 'O cabeçalho do conteúdo da prévia está desatualizado');
  const exported = loadData(current, 'coursePreviewUnits', 'learning-unit-content.js');
  assert.equal(JSON.stringify(exported), JSON.stringify(units), 'O conteúdo da prévia está desatualizado; rode o gerador sem --check');
  console.log(`Conteúdo confere: ${summary}; primeiras lições EN/ES preservadas${current === output ? '' : ' (formatação difere da saída do gerador)'}; ${checkLibrary(current)}.`);
} else {
  fs.writeFileSync(target, output);
  console.log(`Exportadas ${summary}; ${checkLibrary(output)}.`);
}
