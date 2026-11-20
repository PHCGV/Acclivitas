// Infraestrutura de múltiplas unidades por idioma/nível: learning-course-library.js, learning-progress.js e a prévia.
// Run with Node and Playwright available through NODE_PATH (see docs/continuidade-beta-ios.md):
//   node --test design/acclivitas/tests/learning-units.cjs
// A fixture (somente teste, nunca publicada) acrescenta duas unidades ao francês A1 depois do piloto fr-a1-p01, pela mesma
// API registerCourse usada pelas fontes autorais. Respostas certas/erradas vêm dos próprios dados.
// Escopo: (1) testes de componente em vm leem só a cadeia de sementes (learning-content, learning-unit-content, biblioteca);
// (2) testes de navegador abrem a página REAL por um servidor HTTP local de teste (127.0.0.1, porta aleatória) que serve os
// arquivos reais do repositório e, SOMENTE nesta fixture, tira do HTML as fontes autorais ../content/*.js (ex.: o curso
// completo de francês). Biblioteca, regras de progresso e telas continuam as reais; o produto não muda. O curso real é
// coberto por learning-full-courses.cjs, com o HTML completo.
const { test, before, after } = require('node:test');
const assert = require('node:assert/strict');
const { completeTeaching } = require('./pedagogy-test-helpers.cjs');
const { chromium } = require('playwright');
const http = require('node:http');
const path = require('node:path');
const fs = require('node:fs');
const vm = require('node:vm');

const PREVIEW = path.resolve(__dirname, '../previews');
const REPO = path.resolve(__dirname, '../../..');
const PAGE = path.join(PREVIEW, 'welcome-motion-prototype.html');
const AUTHORED = /<script src="\.\.\/content\/(?!pedagogy-data\.js")[a-z0-9-]+\.js"><\/script>\r?\n?/g;
const FIXTURE_HTML = fs.readFileSync(PAGE, 'utf8').replace(AUTHORED, '');
assert.ok(FIXTURE_HTML.includes('<script src="learning-course-library.js"></script>') && !/\.\.\/content\//.test(FIXTURE_HTML.replace(/<!--[\s\S]*?-->/g, '').replace('<script src="../content/pedagogy-data.js"></script>', '')), 'fixture: página real sem fontes autorais');
const TYPES = { '.html': 'text/html; charset=utf-8', '.js': 'text/javascript; charset=utf-8', '.css': 'text/css; charset=utf-8', '.json': 'application/json', '.svg': 'image/svg+xml',
  '.png': 'image/png', '.jpg': 'image/jpeg', '.jpeg': 'image/jpeg', '.webp': 'image/webp', '.gif': 'image/gif', '.woff2': 'font/woff2', '.woff': 'font/woff', '.ttf': 'font/ttf',
  '.wav': 'audio/wav', '.mp3': 'audio/mpeg', '.ogg': 'audio/ogg' };
function serve(request, response) {
  let file;
  try { file = path.resolve(REPO, `.${decodeURIComponent(new URL(request.url, 'http://127.0.0.1').pathname)}`); } catch { file = ''; }
  if (!file.startsWith(REPO + path.sep) || !fs.existsSync(file) || !fs.statSync(file).isFile()) { response.writeHead(404); response.end(); return; }
  const body = file === PAGE ? Buffer.from(FIXTURE_HTML) : fs.readFileSync(file);
  response.writeHead(200, { 'content-type': TYPES[path.extname(file).toLowerCase()] || 'application/octet-stream', 'cache-control': 'no-store' });
  response.end(body);
}
let server, BASE;
const PREFIX = 'acclivitas.preview.lessonAttempt.v1';
const PROGRESS = 'acclivitas.preview.trailProgress.v1';
const SELECTION = 'acclivitas.preview.courseSelection.v1';
const UNITS_KEY = 'acclivitas.preview.courseUnits.v1';
const KINDS = ['CHOICE', 'GAP', 'LISTEN', 'SPEAK', 'TEXT'];
const LOAD_TIMEOUT = 30000;
const read = file => fs.readFileSync(path.join(PREVIEW, file), 'utf8');
const json = value => JSON.parse(JSON.stringify(value)); // traz valores do realm vm para o do teste
const seedScope = { window: {} };
vm.runInNewContext(read('learning-unit-content.js'), seedScope);
const UNITS = json(seedScope.window.coursePreviewUnits);
const PILOT = UNITS.fr.A1, EN = UNITS.en.A1;

function fixtureItem(lang, unitId, prov, s, i, kind) {
  const tag = `${unitId} e${s + 1} a${i + 1}`, word = `palavra${s}${i}${unitId.slice(-1)}`;
  const base = { id: `${unitId}-e${s + 1}-a${i + 1}`, kind, locale: `${lang}-XX`, provenance: prov.id, editorialStatus: prov.editorialStatus, context: `Contexto ${tag}.`, explanation: `Explicação ${tag}.`, helpPt: `Pista ${tag}.` };
  const options = ['A', 'B', 'C', 'D'].map(letter => `Opção ${letter} ${tag}`), correctIndex = (s + i) % 4, right = options[correctIndex];
  if (kind === 'CHOICE') return { ...base, prompt: `Leia.\nTexto ${tag}.\nQual opção ${tag}?`, options, correctIndex, accepted: [right], reference: right };
  if (kind === 'LISTEN') return { ...base, prompt: `Situação: ${tag}. Ouça. Qual frase ${tag}?`, options, correctIndex, accepted: [right], reference: right, speakText: right };
  if (kind === 'GAP') return { ...base, prompt: `Complete. Banco: ${word} · outra · mais\nFrase ____ ${tag}.`, accepted: [word], reference: `Frase ${word} ${tag}.` };
  if (kind === 'TEXT') return { ...base, prompt: `Leia.\nO nome é ${word}.\nQual é o nome?`, accepted: [word], reference: word };
  const sentence = `Frase falada ${tag}.`;
  return { ...base, prompt: `Reescreva.\n${sentence}`, accepted: [sentence], reference: sentence, speakText: sentence };
}
function fixtureUnit(lang, id, n) {
  const prov = { id: `${id}-fixture`, authorship: 'Fixture original de teste (Acclivitas), não publicada', editorialStatus: 'fixture de teste', license: 'uso restrito aos testes', externalTextSources: [] };
  const steps = [0, 1, 2, 3, 4].map(s => ({ id: `${id}:${s}`, title: s === 4 ? 'Checkpoint' : `Lição ${s + 1}`, kind: s === 4 ? 'checkpoint' : 'lesson', items: KINDS.map((kind, i) => fixtureItem(lang, id, prov, s, i, kind)) }));
  return { id, title: `Unidade de teste ${n}`, objective: `Objetivo de teste da unidade ${n}.`, description: `Descrição de teste da unidade ${n}.`, provenance: prov, steps };
}
const T2 = fixtureUnit('fr', 'fr-a1-t02', 2), T3 = fixtureUnit('fr', 'fr-a1-t03', 3);
const FIXTURE = [['fr', { levels: { A1: [T2, T3] } }]];

// Carrega a cadeia da página em vm. Sem "close", para em learning-course-library.js (registro ainda aberto).
function loadChain(defs = [], close = true) {
  const scope = { window: {} };
  vm.createContext(scope);
  for (const file of ['learning-content.js', 'learning-unit-content.js', 'learning-course-library.js']) vm.runInContext(read(file), scope, { filename: file });
  const results = defs.map(([lang, def]) => json(scope.window.AcclivitasLibrary.registerCourse(lang, def)));
  if (close) for (const file of ['learning-courses.js', 'learning-progress.js']) vm.runInContext(read(file), scope, { filename: file });
  return { w: scope.window, results };
}

test('the library seeds each exported unit as the first of its track; 250 activities and every id stay intact; registration closes', () => {
  const { w } = loadChain();
  let items = 0;
  for (const [lang, byLevel] of Object.entries(UNITS)) for (const level of Object.keys(byLevel)) {
    assert.equal(w.coursePreviewTracks[lang][level].length, 1, `${lang}/${level}`);
    assert.ok(w.coursePreviewTracks[lang][level][0] === w.coursePreviewUnits[lang][level], `${lang}/${level}: mesma unidade, sem cópia`);
    assert.equal(JSON.stringify(w.AcclivitasProgress.units(lang, level)[0]), JSON.stringify(byLevel[level]));
    items += byLevel[level].steps.reduce((n, step) => n + step.items.length, 0);
  }
  assert.equal(items, 250);
  assert.deepEqual(json(w.AcclivitasCourses.list().map(c => [c.code, c.levels.join(' '), c.pilot])), [['en', 'A1 A2 B1 B2', false], ['es', 'A1 A2 B1 B2', false], ['fr', 'A1', true], ['it', 'A1', true]]);
  assert.equal(w.AcclivitasLibrary.isClosed(), true);
  assert.throws(() => w.AcclivitasLibrary.registerCourse('fr', { levels: { A1: [T2] } }), /registro fechado/);
});

test('registerCourse: real tracks, identical first unit accepted, broken or duplicated content rejected atomically', () => {
  const { w, results } = loadChain(FIXTURE);
  const P = w.AcclivitasProgress;
  assert.deepEqual(results, [{ A1: 3 }]);
  assert.deepEqual(json(P.units('fr', 'A1').map(u => u.id)), ['fr-a1-p01', 'fr-a1-t02', 'fr-a1-t03']);
  assert.equal(JSON.stringify(w.coursePreviewUnits.fr.A1), JSON.stringify(PILOT), 'coursePreviewUnits continua com a primeira unidade');
  assert.equal(P.unitFor('fr', 'A1').id, 'fr-a1-p01');
  assert.equal(P.unitIndex('fr', 'A1', 'fr-a1-t03'), 2);
  assert.equal(w.coursePreviewData.fr.A1.unitCount, 3);
  assert.equal(P.units('it', 'A1').length, 1, 'italiano intacto');
  assert.deepEqual(loadChain([['fr', { levels: { A1: [PILOT, T2] } }]]).results, [{ A1: 2 }], 'piloto idêntico repetido no início é aceito');

  const changed = json(PILOT); changed.title = 'Outro título';
  const short = json(T2); short.steps = short.steps.slice(0, 4);
  const wrong = json(T2); wrong.steps[0].items[0].correctIndex = (wrong.steps[0].items[0].correctIndex + 1) % 4;
  const unsourced = json(T2); delete unsourced.provenance.editorialStatus;
  const cases = [
    [['fr', { levels: { A1: [changed, T2] } }], /difere da unidade já existente/],
    [['fr', { levels: { A1: [T2, T2] } }], /repetida/],
    [['fr', { levels: { A1: [short] } }], /forma inválida/],
    [['fr', { levels: { A1: [wrong] } }], /gabarito/],
    [['fr', { levels: { A1: [unsourced] } }], /provenance/],
    [['fr', { levels: { C1: [T2] } }], /fora de A1–B2/],
    [['de', { levels: { A1: [fixtureUnit('de', 'de-a1-t01', 1)] } }], /metadata\.namePt obrigatório/],
    [['fr', { levels: { A1: [T2], A2: [short] } }], /forma inválida/],
  ];
  for (const [[lang, def], error] of cases) {
    const { w: fresh } = loadChain([], false);
    assert.throws(() => fresh.AcclivitasLibrary.registerCourse(lang, def), error);
    assert.deepEqual(json(fresh.AcclivitasLibrary.units('fr', 'A1').map(u => u.id)), ['fr-a1-p01'], 'nada aplicado após erro');
    assert.equal(fresh.AcclivitasLibrary.units('fr', 'A2').length, 0);
  }

  // Idioma novo com metadados: aparece no registro só com os níveis que têm unidades.
  const { w: de } = loadChain([['de', { metadata: { namePt: 'Alemão (teste)', endonym: 'Deutsch', greeting: 'Hallo!', sample: 'Hallo.' }, levels: { A1: [fixtureUnit('de', 'de-a1-t01', 1), fixtureUnit('de', 'de-a1-t02', 2)] } }]]);
  assert.deepEqual(json([de.AcclivitasCourses.get('de').endonym, de.AcclivitasCourses.get('de').levels]), ['Deutsch', ['A1']]);
  assert.equal(de.AcclivitasCourses.has('de', 'A2'), false);
  assert.equal(de.coursePreviewUnits.de.A1.id, 'de-a1-t01');
  assert.equal(de.AcclivitasProgress.units('de', 'A1').length, 2);
});

test('progress rules: 4/5 advances exactly one step; a unit opens only after the previous one; forged counts are ignored', () => {
  const { w } = loadChain(FIXTURE);
  const P = w.AcclivitasProgress;
  assert.deepEqual([P.record(0, 0, 3), P.record(0, 0, 4), P.record(1, 0, 5), P.record(1, 2, 5), P.record(4, 4, 4)], [0, 1, 1, 1, 5]);
  assert.deepEqual(json(P.levelProgress([5, 3, 0])), [5, 3, 0]);
  assert.deepEqual(json(P.levelProgress([4, 5, 5])), [4, 0, 0], 'unidades depois de uma incompleta não contam');
  assert.deepEqual(json(P.levelProgress([0, 5, 9])), [0, 0, 0]);
  assert.deepEqual([P.canOpenUnit([5, 0, 0], 1), P.canOpenUnit([4, 5, 0], 1), P.canOpenUnit([5, 5, 5], 2), P.canOpenUnit([5, 5, 5], 3), P.canOpenUnit([5, 0, 0], -1), P.canOpenUnit([5, 0, 0], 1.5)], [true, false, true, false, false, false]);
  assert.deepEqual([0, 1, 2].map(i => P.unitStatus([5, 2, 0], i)), ['complete', 'current', 'locked']);
  assert.deepEqual([P.nextUnit([5, 5, 5]), P.fallbackUnit([5, 5, 5]), P.fallbackUnit([5, 2, 0]), P.fallbackUnit([])], [null, 2, 1, 0]);
  const second = P.serialize('fr', 'A1', 2, 1);
  assert.deepEqual(JSON.parse(second), { v: 1, language: 'fr', level: 'A1', unit: 'fr-a1-t02', passed: ['fr-a1-t02:0', 'fr-a1-t02:1'] });
  assert.deepEqual([P.parse(second, 'fr', 'A1', 1), P.parse(second, 'fr', 'A1', 0), P.parse(second, 'fr', 'A1', 2)], [2, null, null]);
  const legacy = JSON.stringify({ v: 1, language: 'fr', level: 'A1', unit: PILOT.id, passed: PILOT.steps.slice(0, 3).map(s => s.id) });
  assert.deepEqual([P.parse(legacy, 'fr', 'A1'), P.parse(legacy, 'fr', 'A1', 1)], [3, null], 'registro v1 antigo pertence à primeira unidade');
});

let browser;
before(async () => {
  server = http.createServer(serve);
  await new Promise((resolve, reject) => { server.once('error', reject); server.listen(0, '127.0.0.1', resolve); });
  BASE = `http://127.0.0.1:${server.address().port}/${path.relative(REPO, PAGE).split(path.sep).join('/')}`;
  browser = await chromium.launch({ headless: true });
});
after(async () => {
  await browser?.close();
  if (server) { server.closeAllConnections?.(); await new Promise(resolve => server.close(resolve)); }
});
// Mesma API do produto: a fixture é registrada no instante em que a biblioteca se publica, antes de learning-courses.js.
const install = defs => {
  let api;
  Object.defineProperty(window, 'AcclivitasLibrary', { configurable: true, enumerable: true, get: () => api, set(value) { api = value; for (const [lang, def] of defs) value.registerCourse(lang, def); } });
};
const block = () => { try { Object.defineProperty(window, 'localStorage', { configurable: true, get() { throw new DOMException('Storage blocked', 'SecurityError'); } }); } catch {} };
const seedOnce = seeds => {
  if (sessionStorage.getItem('seeded')) return;
  sessionStorage.setItem('seeded', '1');
  for (const [key, value] of Object.entries(seeds)) localStorage.setItem(key, value);
};
async function open({ width = 390, height = 844, scene = 'languages', init = [] } = {}) {
  const context = await browser.newContext({ viewport: { width, height }, reducedMotion: 'reduce' });
  for (const [script, arg] of [[install, FIXTURE], ...init]) await context.addInitScript(script, arg);
  const page = await context.newPage();
  page.setDefaultTimeout(5000);
  page.setDefaultNavigationTimeout(LOAD_TIMEOUT);
  const errors = [];
  page.on('pageerror', error => errors.push(error.message));
  await go(page, scene);
  return { context, page, errors };
}
async function go(page, scene) { await page.goto(`${BASE}?variant=A&scene=${scene}&embed=1`); await settle(page); }
async function settle(page) {
  await page.locator('#phone .scene > section').first().waitFor({ timeout: LOAD_TIMEOUT });
  await page.waitForFunction(() => document.fonts.ready.then(() => new Promise(done => requestAnimationFrame(() => requestAnimationFrame(() => done(true))))), null, { timeout: LOAD_TIMEOUT });
}
async function reload(page) { await page.reload(); await settle(page); }
const phone = page => page.locator('#phone');
const navButton = (page, name) => page.locator('#app-nav').getByRole('button', { name, exact: true });
const activeIs = (page, selector) => page.waitForFunction(sel => document.activeElement?.matches(sel), selector);
const stored = (page, key) => page.evaluate(k => localStorage.getItem(k), key);
const text = async locator => (await locator.textContent()).trim();
const outcome = page => phone(page).locator('.study-result').getAttribute('data-outcome');
const cta = page => phone(page).locator('.next .primary');
const meta = page => text(phone(page).locator('.chapter-meta'));
const unitStates = page => phone(page).locator('.unit-list li').evaluateAll(ls => ls.map(l => l.dataset.unitState));
const routeStates = page => phone(page).locator('.chapter-route .route-mark').evaluateAll(marks => marks.map(m => m.dataset.stepState));
const record = (unit, n, lang = 'fr', level = 'A1') => JSON.stringify({ v: 1, language: lang, level, unit: unit.id, passed: unit.steps.slice(0, n).map(s => s.id) });
const frSelected = { [SELECTION]: JSON.stringify({ v: 1, language: 'fr', level: 'A1' }) };
async function chooseCourse(page, lang) {
  await phone(page).locator('[data-open-catalog]').click();
  await phone(page).locator(`[data-catalog-course="${lang}"]`).click();
  await phone(page).locator('.languages-screen').waitFor();
}
async function position(page) {
  await completeTeaching(page);
  await phone(page).locator('.lesson-screen').waitFor();
  return page.evaluate(() => ({
    activity: Number(document.querySelector('.question-count').firstChild.textContent),
    answered: Number(document.querySelector('.lesson-progress').getAttribute('aria-valuenow')),
    feedback: Boolean(document.querySelector('.answer-panel')),
  }));
}
async function answer(page, item, correct) {
  await completeTeaching(page);
  assert.equal(await phone(page).locator('.context-caption').textContent(), item.context);
  if (item.options) await phone(page).locator(`[data-study-answer="${correct ? item.correctIndex : (item.correctIndex + 1) % item.options.length}"]`).click();
  else await phone(page).locator('#study-text').fill(correct ? item.accepted[0] : 'resposta propositalmente errada');
  await phone(page).locator('[data-confirm-study]').click();
  await phone(page).locator('.answer-panel').waitFor();
  assert.equal(await phone(page).locator('.answer-panel').getAttribute('aria-label'), correct ? 'Resposta correta' : 'Revisão da resposta');
}
const next = page => phone(page).locator('[data-next-exercise]').click();
async function playStep(page, unit, step, score) {
  assert.deepEqual(await position(page), { activity: 1, answered: 0, feedback: false });
  assert.match(await phone(page).locator('.lesson-context').textContent(), new RegExp(unit.steps[step].title));
  for (let i = 0; i < 5; i++) { await answer(page, unit.steps[step].items[i], i < score); await next(page); }
  await phone(page).locator('.study-result').waitFor();
  assert.match(await phone(page).locator('.result-score strong').textContent(), new RegExp(`^${score}\\s*/\\s*5$`));
}
async function leaveWith(page, action) {
  await phone(page).getByRole('button', { name: 'Sair da lição', exact: true }).click();
  const dialog = page.getByRole('dialog', { name: 'Quer fazer uma pausa?' });
  await dialog.getByRole('button', { name: action, exact: true }).click();
  await dialog.waitFor({ state: 'hidden' });
  await page.waitForFunction(() => new URLSearchParams(location.search).get('scene') === 'languages' && document.querySelector('#phone .chapter-card'));
}
// Botão forjado inserido na tela, com os mesmos atributos que a prévia usa.
async function forge(page, html) {
  await page.evaluate(markup => { document.querySelector('#forged')?.remove(); document.querySelector('#phone .language-body').insertAdjacentHTML('afterbegin', markup); }, html);
  await phone(page).locator('#forged').click();
  await phone(page).locator('.languages-screen').waitFor();
}

test('3/5 keeps the step, 4/5 unlocks; the four lessons and checkpoint of unit 1 unlock unit 2; forged controls never open a locked unit', async () => {
  const { context, page, errors } = await open({ init: [[seedOnce, { ...frSelected, [`${PROGRESS}:fr:A1`]: record(PILOT, 4) }]] });
  try {
    assert.match(await meta(page), /Francês · A1\s*UNIDADE 01 DE 03 · 4 DE 5/);
    assert.deepEqual(await unitStates(page), ['current', 'locked', 'locked']);
    assert.equal(await phone(page).locator('.unit-list [data-unit-select]').count(), 1, 'unidades bloqueadas não são botões');
    assert.match(await text(phone(page).locator('.language-body > .course-caption')), /^3 unidades disponíveis neste nível/);
    await forge(page, '<button id="forged" data-begin data-unit="1" data-step="0">x</button>');
    assert.equal(await phone(page).locator('.lesson-screen').count(), 0);
    await forge(page, '<button id="forged" data-unit-select="2">x</button>');
    assert.match(await meta(page), /UNIDADE 01 DE 03/);
    await forge(page, '<button id="forged" data-review data-unit="1" data-step="0">x</button>');
    assert.equal(await phone(page).locator('.lesson-screen').count(), 0);

    { await phone(page).locator('.chapter-card [data-begin]').click(); await completeTeaching(page); }
    await playStep(page, PILOT, 4, 3);
    assert.equal(await outcome(page), 'retry');
    assert.equal(JSON.parse(await stored(page, `${PROGRESS}:fr:A1`)).passed.length, 4);
    { await phone(page).locator('.study-result [data-begin][data-step="4"]').click(); await completeTeaching(page); }
    await playStep(page, PILOT, 4, 4);
    assert.equal(await outcome(page), 'unit-complete');
    assert.match(await text(phone(page).locator('.result-status')), /^Unidade 01 concluída: quatro lições e checkpoint\. Unidade 02 liberada\.$/);
    assert.deepEqual(JSON.parse(await stored(page, `${PROGRESS}:fr:A1`)), JSON.parse(record(PILOT, 5)), 'chave v1 anterior para a primeira unidade');

    const toUnit2 = phone(page).locator('.study-result .primary[data-unit="1"][data-step="0"]');
    assert.equal(await text(toUnit2), 'Começar a Unidade 02');
    { await toUnit2.click(); await completeTeaching(page); }
    assert.match(await phone(page).locator('.lesson-context').textContent(), /Francês · A1.*Unidade 02 · Lição 1/);
    await playStep(page, T2, 0, 3);
    assert.equal(await outcome(page), 'retry');
    assert.equal(await stored(page, `${PROGRESS}:fr:A1:${T2.id}`), null);
    { await phone(page).locator('.study-result [data-begin][data-step="0"]').click(); await completeTeaching(page); }
    await playStep(page, T2, 0, 4);
    assert.equal(await outcome(page), 'advanced');
    assert.deepEqual(JSON.parse(await stored(page, `${PROGRESS}:fr:A1:${T2.id}`)), JSON.parse(record(T2, 1)));
    await phone(page).locator('.study-result [data-open="languages"]').click();
    assert.deepEqual(await unitStates(page), ['complete', 'current', 'locked']);
    assert.match(await meta(page), /UNIDADE 02 DE 03 · 1 DE 5/);
    assert.deepEqual(await routeStates(page), ['complete', 'current', 'locked', 'locked', 'locked']);
    assert.deepEqual(JSON.parse(await stored(page, UNITS_KEY)), { 'fr:A1': T2.id });
    assert.deepEqual(JSON.parse(await stored(page, `${PROGRESS}:fr:A1`)), JSON.parse(record(PILOT, 5)), 'unidade 1 intacta');
    for (const key of [`${PROGRESS}:fr:A1:${T3.id}`, `${PROGRESS}:it:A1`, `${PROGRESS}:en:A1`]) assert.equal(await stored(page, key), null, key);
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

test('seeded impostors cannot skip: locked-unit records, a forged remembered unit and attempts of other units are discarded; v1 migrates to unit 1', async () => {
  const pilotAnswer = PILOT.steps[0].items[0].options ? PILOT.steps[0].items[0].options[PILOT.steps[0].items[0].correctIndex] : PILOT.steps[0].items[0].accepted[0];
  const seeds = {
    ...frSelected,
    [`${PROGRESS}:fr:A1:${T3.id}`]: record(T3, 5),
    [`${PROGRESS}:fr:A1:${T2.id}`]: JSON.stringify({ v: 1, language: 'fr', level: 'A1', unit: T2.id, passed: [T2.steps[1].id] }),
    [UNITS_KEY]: JSON.stringify({ 'fr:A1': T3.id, 'en:A1': 'en-inexistente', 'xx:A1': 'y' }),
    [`${PREFIX}:fr:A1:path:${T2.id}`]: JSON.stringify({ v: 2, language: 'fr', level: 'A1', source: 'trilha', step: T2.steps[0].id, index: 1, selected: -1, typed: '', checked: false, answers: [{ index: 0, answer: T2.steps[0].items[0].accepted[0] }], savedAt: 9 }),
    [`${PREFIX}:fr:A1:path`]: JSON.stringify({ v: 2, language: 'fr', level: 'A1', source: 'trilha', step: T2.steps[0].id, index: 0, selected: -1, typed: '', checked: false, answers: [], savedAt: 8 }),
    [`${PREFIX}:fr:A1:review`]: JSON.stringify({ v: 1, language: 'fr', level: 'A1', source: 'revisão', index: 1, selected: -1, typed: '', checked: false, savedAt: 7, answers: [{ index: 0, answer: pilotAnswer }] }),
    [`${PREFIX}:last`]: JSON.stringify({ language: 'fr', level: 'A1', source: 'trilha', unit: T2.id }),
  };
  const { context, page, errors } = await open({ init: [[seedOnce, seeds]] });
  try {
    assert.match(await meta(page), /UNIDADE 01 DE 03 · 0 DE 5/);
    assert.deepEqual(await unitStates(page), ['current', 'locked', 'locked']);
    for (const key of [`${PROGRESS}:fr:A1:${T3.id}`, `${PROGRESS}:fr:A1:${T2.id}`, `${PREFIX}:fr:A1:path:${T2.id}`, `${PREFIX}:fr:A1:path`])
      assert.equal(await stored(page, key), null, key);
    // O ponteiro antigo pode ficar (comportamento legado), mas nunca restaura a tentativa descartada (ver a atividade abaixo).
    assert.deepEqual(JSON.parse(await stored(page, UNITS_KEY)), { 'fr:A1': PILOT.id }, 'lembrança forjada saneada');
    assert.match(await text(phone(page).locator('.resume-card')), /Revisão · Unidade 01 · Lição 1.*Atividade 2 de 5, com 1 resposta conferida\./);
    const migrated = JSON.parse(await stored(page, `${PREFIX}:fr:A1:review`));
    assert.deepEqual([migrated.v, migrated.step, migrated.answers], [2, PILOT.steps[0].id, [{ index: 0, answer: pilotAnswer }]]);

    await go(page, 'study');
    assert.deepEqual(await position(page), { activity: 1, answered: 0, feedback: false });
    assert.match(await phone(page).locator('.lesson-context').textContent(), /Francês · A1.*Unidade 01 · Lição 1/);
    assert.equal(await phone(page).locator('.context-caption').textContent(), PILOT.steps[0].items[0].context);
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

test('unit 2 keeps draft and feedback across reloads; reviewing unit 1 never touches unit 2; the chosen unit follows Hoje, Idiomas, Revisar and course switches', async () => {
  const seeds = { ...frSelected, [`${PROGRESS}:fr:A1`]: record(PILOT, 5), [`${PROGRESS}:fr:A1:${T2.id}`]: record(T2, 1), [`${PROGRESS}:en:A1`]: record(EN, 2, 'en') };
  const { context, page, errors } = await open({ scene: 'dashboard', init: [[seedOnce, seeds]] });
  const attemptKey = `${PREFIX}:fr:A1:path:${T2.id}`, items = T2.steps[1].items;
  try {
    assert.match(await text(phone(page).locator('.course-strip')), /FRANCÊS · A1 · UNIDADE 02.*1 de 5 etapas/);
    assert.equal(await text(cta(page)), 'Continuar com a Lição 2');
    { await cta(page).click(); await completeTeaching(page); }
    assert.match(await phone(page).locator('.lesson-context').textContent(), /Unidade 02 · Lição 2/);
    await answer(page, items[0], true);
    await reload(page);
    assert.deepEqual(await position(page), { activity: 1, answered: 1, feedback: true });
    assert.match(await phone(page).locator('.lesson-context').textContent(), /Unidade 02 · Lição 2/);
    assert.equal(JSON.parse(await stored(page, attemptKey)).step, T2.steps[1].id);
    assert.equal(await stored(page, `${PREFIX}:fr:A1:path`), null, 'a chave da primeira unidade não recebe a tentativa da segunda');
    await next(page);
    assert.equal(items[1].kind, 'GAP');
    await phone(page).locator('#study-text').fill('rascunho');
    await reload(page);
    assert.deepEqual(await position(page), { activity: 2, answered: 1, feedback: false });
    assert.equal(await phone(page).locator('#study-text').inputValue(), 'rascunho');
    await leaveWith(page, 'Salvar e sair');
    assert.match(await text(phone(page).locator('.resume-card')), /Unidade 02 · Lição 2.*Atividade 2 de 5, com 1 resposta conferida\./);

    await navButton(page, 'Revisar').click();
    assert.match(await text(phone(page).locator('.review-hero')), /Francês · A1 · Unidade 02 · 1 de 5 etapas concluídas/);
    await phone(page).getByRole('button', { name: 'Praticar o checkpoint da Unidade 01', exact: true }).click();
    assert.equal(await page.locator('#attempt-dialog').evaluate(d => d.open), false, 'outra unidade/origem: sem pergunta');
    await completeTeaching(page);
    assert.match(await phone(page).locator('.lesson-context').textContent(), /Revisão · Unidade 01 · Checkpoint/);
    await playStep(page, PILOT, 4, 5);
    assert.equal(await outcome(page), 'passed');
    assert.match(await text(phone(page).locator('.result-status')), /progresso da trilha não muda/);
    assert.deepEqual(JSON.parse(await stored(page, `${PROGRESS}:fr:A1`)), JSON.parse(record(PILOT, 5)));
    assert.deepEqual(JSON.parse(await stored(page, `${PROGRESS}:fr:A1:${T2.id}`)), JSON.parse(record(T2, 1)));
    assert.deepEqual(JSON.parse(await stored(page, attemptKey)).typed, 'rascunho', 'tentativa da unidade 2 preservada');

    await go(page, 'dashboard');
    assert.equal(await text(cta(page)), 'Retomar Unidade 02 · Lição 2');
    await navButton(page, 'Idiomas').click();
    await phone(page).locator('[data-unit-select="0"]').click();
    await activeIs(page, '[data-unit-select="0"][aria-pressed="true"]');
    assert.match(await meta(page), /UNIDADE 01 DE 03 · 5 DE 5/);
    assert.match(await text(phone(page).locator('.chapter-card .unit-done')), /Unidade concluída\. Unidade 02 liberada/);
    assert.deepEqual(JSON.parse(await stored(page, UNITS_KEY)), { 'fr:A1': PILOT.id });
    await navButton(page, 'Hoje').click();
    assert.match(await text(phone(page).locator('.course-strip')), /UNIDADE 01/);
    assert.equal(await text(cta(page)), 'Continuar a Unidade 02 · Lição 2', 'unidade 2 já tem 1 de 5: abre a próxima etapa real');
    assert.equal(await cta(page).getAttribute('data-step'), '1');
    await navButton(page, 'Revisar').click();
    assert.match(await text(phone(page).locator('.review-hero')), /Unidade 01 · 5 de 5 etapas concluídas/);
    await navButton(page, 'Idiomas').click();

    await chooseCourse(page, 'en');
    assert.match(await meta(page), /Inglês · A1\s*UNIDADE 01 · 2 DE 5/);
    assert.equal(await phone(page).locator('.unit-picker').count(), 0, 'curso de uma unidade sem seletor');
    await chooseCourse(page, 'fr');
    assert.match(await meta(page), /UNIDADE 01 DE 03 · 5 DE 5/);
    await reload(page);
    assert.match(await meta(page), /UNIDADE 01 DE 03/);

    await navButton(page, 'Hoje').click();
    { await cta(page).click(); await completeTeaching(page); }
    const dialog = page.getByRole('dialog', { name: 'Você tem uma lição em andamento.' });
    await dialog.getByRole('button', { name: 'Retomar de onde parei', exact: true }).click();
    assert.deepEqual(await position(page), { activity: 2, answered: 1, feedback: false });
    assert.match(await phone(page).locator('.lesson-context').textContent(), /Unidade 02 · Lição 2/);
    assert.equal(await phone(page).locator('#study-text').inputValue(), 'rascunho');
    assert.deepEqual(JSON.parse(await stored(page, `${PROGRESS}:en:A1`)), JSON.parse(record(EN, 2, 'en')), 'inglês intacto');
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

test('with a completed unit selected, Hoje and Idiomas open the next real step of the first unfinished unit, never its Lição 1 again', async () => {
  const seeds = { ...frSelected, [`${PROGRESS}:fr:A1`]: record(PILOT, 5), [`${PROGRESS}:fr:A1:${T2.id}`]: record(T2, 2), [UNITS_KEY]: JSON.stringify({ 'fr:A1': PILOT.id }) };
  const { context, page, errors } = await open({ scene: 'dashboard', init: [[seedOnce, seeds]] });
  try {
    assert.match(await text(phone(page).locator('.course-strip')), /FRANCÊS · A1 · UNIDADE 01.*5 de 5 etapas/);
    assert.equal(await text(phone(page).locator('.next h3')), 'Unidade concluída.');
    assert.equal(await text(cta(page)), 'Continuar a Unidade 02 · Lição 3');
    assert.deepEqual([await cta(page).getAttribute('data-unit'), await cta(page).getAttribute('data-step')], ['1', '2']);
    await navButton(page, 'Idiomas').click();
    const card = phone(page).locator('.chapter-card .primary[data-unit="1"]');
    assert.deepEqual([await text(card), await card.getAttribute('data-step')], ['Continuar a Unidade 02 · Lição 3', '2']);
    await navButton(page, 'Hoje').click();
    { await cta(page).click(); await completeTeaching(page); }
    assert.equal(await page.locator('#attempt-dialog').evaluate(d => d.open), false, 'sem tentativa pendente: sem pergunta');
    assert.match(await phone(page).locator('.lesson-context').textContent(), /Francês · A1.*Unidade 02 · Lição 3/);
    await playStep(page, T2, 2, 4);
    assert.equal(await outcome(page), 'advanced');
    assert.deepEqual(JSON.parse(await stored(page, `${PROGRESS}:fr:A1:${T2.id}`)), JSON.parse(record(T2, 3)));
    await phone(page).locator('.study-result [data-open="languages"]').click();
    assert.match(await meta(page), /UNIDADE 02 DE 03 · 3 DE 5/);
    assert.deepEqual(JSON.parse(await stored(page, UNITS_KEY)), { 'fr:A1': T2.id });

    // Unidades 1 e 2 concluídas, 3 com 1 de 5, unidade 1 escolhida: o CTA salta para a Unidade 03 · Lição 2.
    await page.evaluate(([p, k, t2, t3, u]) => { localStorage.setItem(`${p}:fr:A1:fr-a1-t02`, t2); localStorage.setItem(`${p}:fr:A1:fr-a1-t03`, t3); localStorage.setItem(k, u); },
      [PROGRESS, UNITS_KEY, record(T2, 5), record(T3, 1), JSON.stringify({ 'fr:A1': PILOT.id })]);
    await go(page, 'dashboard');
    assert.match(await text(phone(page).locator('.course-strip')), /UNIDADE 01/);
    assert.equal(await text(cta(page)), 'Continuar a Unidade 03 · Lição 2');
    assert.deepEqual([await cta(page).getAttribute('data-unit'), await cta(page).getAttribute('data-step')], ['2', '1']);
    // Nível inteiro concluído: nada de "Começar a Unidade NN" para uma unidade já feita.
    await page.evaluate(([key, value]) => localStorage.setItem(key, value), [`${PROGRESS}:fr:A1:${T3.id}`, record(T3, 5)]);
    await go(page, 'dashboard');
    assert.equal(await text(phone(page).locator('.next h3')), 'Nível concluído.');
    assert.equal(await phone(page).locator('.next [data-unit]').count(), 0);
    assert.match(await text(phone(page).locator('.next .lesson-note')), /^Nível A1 concluído: você fez as 3 unidades disponíveis nesta prévia\.$/);
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

test('without storage, units unlock and the chosen unit is kept in memory while the page is open', async () => {
  const { context, page, errors } = await open({ init: [[block]] });
  try {
    await chooseCourse(page, 'fr');
    for (let step = 0; step < 5; step++) {
      { await phone(page).locator(step ? `.study-result [data-begin][data-step="${step}"]` : '.chapter-card [data-begin]').click(); await completeTeaching(page); }
      await playStep(page, PILOT, step, 4);
    }
    assert.equal(await outcome(page), 'unit-complete');
    await phone(page).locator('.study-result .primary[data-unit="1"]').click();
    await answer(page, T2.steps[0].items[0], true); await next(page);
    await leaveWith(page, 'Salvar e sair');
    assert.match(await text(phone(page).locator('.resume-card .resume-note')), /até você fechar esta página/);
    assert.deepEqual(await unitStates(page), ['complete', 'current', 'locked']);
    await phone(page).locator('[data-unit-select="0"]').click();
    assert.match(await meta(page), /UNIDADE 01 DE 03 · 5 DE 5/);
    assert.match(await text(phone(page).locator('.chapter-card .progress-volatile')), /até você fechar esta página/);
    await navButton(page, 'Hoje').click();
    assert.match(await text(phone(page).locator('.course-strip')), /FRANCÊS · A1 · UNIDADE 01/);
    await navButton(page, 'Idiomas').click();
    assert.equal(await phone(page).locator('[data-unit-select="0"]').getAttribute('aria-pressed'), 'true');
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

for (const viewport of [{ width: 390, height: 844 }, { width: 320, height: 568 }]) {
  test(`multi-unit screens keep every control clear of the navigation at ${viewport.width}x${viewport.height}; unit choice works by keyboard`, async () => {
    const seeds = { ...frSelected, [`${PROGRESS}:fr:A1`]: record(PILOT, 5), [`${PROGRESS}:fr:A1:${T2.id}`]: record(T2, 2) };
    const { context, page, errors } = await open({ ...viewport, scene: 'dashboard', init: [[seedOnce, seeds]] });
    try {
      for (const scene of ['dashboard', 'languages', 'unit', 'review']) {
        await go(page, scene);
        const report = await page.evaluate(() => {
          const navBox = document.getElementById('app-nav').getBoundingClientRect(), scene = document.getElementById('scene'), covered = [];
          for (const el of scene.querySelectorAll('button, a[href], input')) {
            if (!el.getClientRects().length) continue;
            el.scrollIntoView({ block: 'end' });
            const r = el.getBoundingClientRect(), hit = document.elementFromPoint(r.left + r.width / 2, r.top + r.height / 2);
            if (r.bottom > navBox.top + 0.5 || !hit || !el.contains(hit)) covered.push(`${el.textContent.trim().slice(0, 30)}: ${Math.round(r.bottom)} > ${Math.round(navBox.top)}`);
            if (el.matches('.unit-choice') && r.height < 44) covered.push(`${el.textContent.trim().slice(0, 30)}: alvo ${Math.round(r.height)}px`);
          }
          return { covered, overflow: document.documentElement.scrollWidth > innerWidth + 1 };
        });
        assert.deepEqual(report.covered, [], scene);
        assert.equal(report.overflow, false, scene);
      }
      await go(page, 'languages');
      assert.deepEqual(await unitStates(page), ['complete', 'current', 'locked']);
      await phone(page).locator('[data-unit-select="0"]').focus();
      await page.keyboard.press('Enter');
      await activeIs(page, '[data-unit-select="0"][aria-pressed="true"]');
      await page.keyboard.press('Tab');
      await activeIs(page, '[data-unit-select="1"]');
      await page.keyboard.press('Space');
      await activeIs(page, '[data-unit-select="1"][aria-pressed="true"]');
      assert.match(await meta(page), /UNIDADE 02 DE 03 · 2 DE 5/);
      assert.deepEqual(errors, []);
    } finally { await context.close(); }
  });
}


// Contexto do resultado e CTAs em cada largura: resultado de uma lição comum da Unidade 02.
for (const viewport of [{ width: 390, height: 844 }, { width: 320, height: 568 }]) {
  test('result identifies language, level and unit and keeps CTAs reachable at ' + viewport.width + 'x' + viewport.height, async () => {
    const seeds = { ...frSelected, [PROGRESS + ':fr:A1']: record(PILOT, 5), [UNITS_KEY]: JSON.stringify({ 'fr:A1': T2.id }) };
    const { context, page, errors } = await open({ ...viewport, init: [[seedOnce, seeds]] });
    try {
      { await phone(page).locator('.chapter-card [data-begin]').click(); await completeTeaching(page); }
      await playStep(page, T2, 0, 4);
      const label = await text(phone(page).locator('.result-course-context'));
      assert.match(label, /Francês · A1 · Unidade 02 de 03/);
      assert.ok(label.includes(T2.title));
      assert.equal(await phone(page).locator('#app-nav').isHidden(), true);
      const layout = await page.evaluate(() => {
        const context = document.querySelector('.result-course-context').getBoundingClientRect(), covered = [];
        for (const button of document.querySelectorAll('.study-result button')) {
          button.scrollIntoView({ block: 'end' });
          const box = button.getBoundingClientRect(), hit = document.elementFromPoint(box.left + box.width / 2, box.top + box.height / 2);
          if (box.left < -0.5 || box.right > innerWidth + 0.5 || box.top < -0.5 || box.bottom > innerHeight + 0.5 || !hit || !button.contains(hit)) covered.push(button.textContent.trim());
        }
        return { covered, overflow: document.documentElement.scrollWidth > innerWidth + 1, context: { left: context.left, right: context.right } };
      });
      assert.deepEqual(layout.covered, []);
      assert.equal(layout.overflow, false);
      assert.ok(layout.context.left >= 0 && layout.context.right <= viewport.width + 1);
      { await phone(page).locator('.study-result .primary[data-begin]').click(); await completeTeaching(page); }
      assert.match(await text(phone(page).locator('.lesson-context')), /Unidade 02 · Lição 2/);
      assert.deepEqual(errors, []);
    } finally { await context.close(); }
  });
}
