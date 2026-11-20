// Catálogo de idiomas e unidades piloto FR/IT A1 na prévia (welcome-motion-prototype.html + learning-courses.js).
// Run with Node and Playwright available through NODE_PATH (see docs/continuidade-beta-ios.md):
//   node --test design/acclivitas/tests/learning-catalog.cjs
// Cada teste usa um contexto novo do navegador; respostas certas/erradas vêm dos próprios dados exportados.
const { test, before, after } = require('node:test');
const assert = require('node:assert/strict');
const { completeTeaching } = require('./pedagogy-test-helpers.cjs');
const { chromium } = require('playwright');
const { pathToFileURL } = require('node:url');
const path = require('node:path');
const fs = require('node:fs');
const vm = require('node:vm');

const BASE = pathToFileURL(path.resolve(__dirname, '../previews/welcome-motion-prototype.html')).href;
const PREFIX = 'acclivitas.preview.lessonAttempt.v1';
const PROGRESS = 'acclivitas.preview.trailProgress.v1';
const SELECTION = 'acclivitas.preview.courseSelection.v1';
const LEVELS = 'acclivitas.preview.courseLevels.v1';
const STARTED = 'acclivitas.preview.startedCourses.v1';
const PENDING = 'piloto — revisão humana de idioma pendente';
const KINDS = ['CHOICE', 'GAP', 'LISTEN', 'SPEAK', 'TEXT'];
const LOAD_TIMEOUT = 30000;
// Mesma ordem de carga da página: amostra antiga, unidades exportadas e registro central.
const sandbox = { window: {} };
for (const file of ['learning-content.js', 'learning-unit-content.js', 'learning-courses.js'])
  vm.runInNewContext(fs.readFileSync(path.resolve(__dirname, '../previews', file), 'utf8'), sandbox);
const REGISTRY = sandbox.window.AcclivitasCourses;
// Ida e volta por JSON: traz os dados do realm vm para o realm do teste (deepStrictEqual compara protótipos).
const UNITS = JSON.parse(JSON.stringify(sandbox.window.coursePreviewUnits));
let browser;
before(async () => { browser = await chromium.launch({ headless: true }); });
after(async () => { await browser?.close(); });

async function open({ width = 390, height = 844, scene = 'languages', init = [] } = {}) {
  const context = await browser.newContext({ viewport: { width, height }, reducedMotion: 'reduce' });
  for (const [script, arg] of init) await context.addInitScript(script, arg);
  const page = await context.newPage();
  page.setDefaultTimeout(5000);
  page.setDefaultNavigationTimeout(LOAD_TIMEOUT);
  const errors = [];
  page.on('pageerror', error => errors.push(error.message));
  await go(page, scene);
  return { context, page, errors };
}
async function go(page, scene) { await page.goto(`${BASE}?variant=A&scene=${scene}&embed=1`); await settle(page); }
// Espera determinística: tela renderizada, fontes prontas e dois quadros pintados.
async function settle(page, ready = '#phone .scene > section') {
  await page.locator(ready).first().waitFor({ timeout: LOAD_TIMEOUT });
  await page.waitForFunction(() => document.fonts.ready.then(() => new Promise(done => requestAnimationFrame(() => requestAnimationFrame(() => done(true))))), null, { timeout: LOAD_TIMEOUT });
}
async function reload(page) { await page.reload(); await settle(page); }
const phone = page => page.locator('#phone');
const nav = page => page.locator('#app-nav');
const navButton = (page, name) => nav(page).getByRole('button', { name, exact: true });
const current = page => nav(page).locator('[aria-current="page"]').evaluateAll(bs => bs.map(b => b.textContent.trim()));
const sceneParam = page => new URL(page.url()).searchParams.get('scene');
const activeIs = (page, selector) => page.waitForFunction(sel => document.activeElement?.matches(sel), selector);
const stored = (page, key) => page.evaluate(k => localStorage.getItem(k), key);
const text = async locator => (await locator.textContent()).trim();
const outcome = page => phone(page).locator('.study-result').getAttribute('data-outcome');
const routeStates = page => phone(page).locator('.chapter-route .route-mark').evaluateAll(marks => marks.map(m => m.dataset.stepState));
const states = completed => Array.from({ length: 5 }, (_, i) => i < completed ? 'complete' : i === completed ? 'current' : 'locked');
const levelButtons = page => phone(page).locator('.level-selector [data-level]').evaluateAll(bs => bs.map(b => [b.dataset.level, b.getAttribute('aria-pressed')]));
const codes = page => phone(page).locator('#catalog-results [data-catalog-course]').evaluateAll(bs => bs.map(b => b.dataset.catalogCourse));
const group = (page, id) => phone(page).locator(`[aria-labelledby="${id}"] [data-catalog-course]`).evaluateAll(bs => bs.map(b => [b.dataset.catalogCourse, b.textContent.trim()]));
const cardProgress = (page, code) => text(phone(page).locator(`.catalog-card:has([data-catalog-course="${code}"]) .catalog-progress`));
const backToTrail = page => phone(page).locator('.study-result [data-open="languages"]').click();
const block = () => { try { Object.defineProperty(window, 'localStorage', { configurable: true, get() { throw new DOMException('Storage blocked', 'SecurityError'); } }); } catch {} };
const seedOnce = seeds => {
  if (sessionStorage.getItem('seeded')) return;
  sessionStorage.setItem('seeded', '1');
  for (const [key, value] of Object.entries(seeds)) localStorage.setItem(key, value);
};
const progressRecord = (lang, level, n) => JSON.stringify({ v: 1, language: lang, level, unit: UNITS[lang][level].id, passed: UNITS[lang][level].steps.slice(0, n).map(s => s.id) });
// Troca de curso pelo catálogo; o nível, quando pedido, é escolhido em Idiomas.
async function chooseCourse(page, lang, level) {
  await phone(page).locator('[data-open-catalog]').click();
  await phone(page).locator(`[data-catalog-course="${lang}"]`).click();
  await phone(page).locator('.languages-screen').waitFor();
  if (level) await phone(page).locator(`[data-level="${level}"]`).click();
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
// Confere que a tela mostra exatamente o item da etapa e responde certo ou errado conforme o gabarito exportado.
async function answer(page, item, correct) {
  await completeTeaching(page);
  assert.equal(await phone(page).locator('.context-caption').textContent(), item.context);
  const options = phone(page).locator('[data-study-answer]');
  if (item.options) {
    assert.deepEqual(await options.evaluateAll(bs => bs.map(b => b.querySelector('span[lang]').textContent)), item.options);
    await phone(page).locator(`[data-study-answer="${correct ? item.correctIndex : (item.correctIndex + 1) % item.options.length}"]`).click();
  } else {
    assert.equal(await options.count(), 0);
    await phone(page).locator('#study-text').fill(correct ? item.accepted[0] : 'resposta propositalmente errada');
  }
  await phone(page).locator('[data-confirm-study]').click();
  await phone(page).locator('.answer-panel').waitFor();
  assert.equal(await phone(page).locator('.answer-panel').getAttribute('aria-label'), correct ? 'Resposta correta' : 'Revisão da resposta');
}
const next = page => phone(page).locator('[data-next-exercise]').click();
async function playStep(page, lang, level, step, score) {
  const { title, items } = UNITS[lang][level].steps[step];
  assert.deepEqual(await position(page), { activity: 1, answered: 0, feedback: false });
  assert.match(await phone(page).locator('.lesson-context').textContent(), new RegExp(title));
  for (let i = 0; i < 5; i++) { await answer(page, items[i], i < score); await next(page); }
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

test('exported data: 10 units, 50 steps, 250 activities; FR/IT pilots are traceable and coherent; EN/ES match their authored sources', () => {
  const units = Object.values(UNITS).flatMap(byLevel => Object.values(byLevel));
  assert.deepEqual(Object.keys(UNITS), ['en', 'es', 'fr', 'it']);
  assert.deepEqual({ units: units.length, steps: units.flatMap(u => u.steps).length, items: units.flatMap(u => u.steps.flatMap(s => s.items)).length }, { units: 10, steps: 50, items: 250 });

  for (const [lang, locale] of [['fr', 'fr-FR'], ['it', 'it-IT']]) {
    assert.deepEqual(Object.keys(UNITS[lang]), ['A1'], `${lang}: somente A1`);
    const unit = UNITS[lang].A1, prov = unit.provenance;
    assert.equal(unit.pilot, true);
    assert.match(prov.authorship, /original.*Acclivitas/i);
    assert.deepEqual(prov.externalTextSources, []);
    assert.equal(prov.editorialStatus, PENDING);
    assert.equal(prov.curricularReferenceUrl, 'https://www.coe.int/en/web/common-european-framework-reference-languages/cefr-descriptors');
    assert.doesNotMatch(prov.license, /CC BY|CC0|Creative Commons|domínio público/i, 'nenhuma licença aberta inventada');
    assert.match(unit.description, /Unidade piloto A1: não representa o nível A1 completo/);
    const ids = new Set(), prompts = new Set(), references = new Set();
    unit.steps.forEach((step, s) => {
      assert.equal(step.id, `${unit.id}:${s}`);
      assert.equal(step.kind, s === 4 ? 'checkpoint' : 'lesson');
      assert.equal(step.items.length, 5);
      assert.deepEqual([...new Set(step.items.map(i => i.kind))].sort(), KINDS, `${step.id}: cinco formatos`);
      step.items.forEach((item, i) => {
        const at = item.id;
        assert.equal(item.id, `${unit.id}-${s === 4 ? 'cp' : `l${s + 1}`}-0${i + 1}`);
        assert.equal(item.provenance, prov.id, at);
        assert.equal(item.editorialStatus, PENDING, at);
        assert.equal(item.locale, locale, at);
        assert.ok(item.explanation.length >= 40 && item.helpPt.length >= 20, `${at}: explicação e pista em português`);
        if (item.options) {
          assert.equal(item.options[item.correctIndex], item.accepted[0], at);
          assert.equal(new Set(item.options).size, 4, `${at}: alternativas distintas`);
        }
        if (item.kind === 'GAP') {
          const [head, sentence] = item.prompt.split('\n');
          assert.ok(head.match(/Banco:\s*(.+)$/)[1].split(' · ').includes(item.accepted[0]), at);
          assert.ok(!head.split('Banco:')[0].toLowerCase().includes(item.accepted[0].toLowerCase()), `${at}: enunciado não revela a resposta`);
          assert.equal(sentence.replace('____', item.accepted[0]), item.reference, at);
        }
        if (item.kind === 'TEXT') for (const accepted of item.accepted) assert.ok(item.prompt.split('\n')[1].includes(accepted), `${at}: resposta presente no texto`);
        if (item.kind === 'SPEAK') assert.equal(item.accepted[0], item.reference, at);
        ids.add(item.id); prompts.add(item.prompt); references.add(item.reference);
      });
    });
    assert.equal(ids.size, 25); assert.equal(prompts.size, 25); assert.ok(references.size >= 23, `${lang}: itens semanticamente distintos`);
  }

  for (const [lang, file] of [['en', 'english_a1_b2.json'], ['es', 'spanish_a1_b2.json']]) {
    const source = JSON.parse(fs.readFileSync(path.resolve(__dirname, '../../../android/app/src/main/assets/course', file), 'utf8'));
    for (const level of ['A1', 'A2', 'B1', 'B2']) {
      const unit = source.units.find(u => u.level === level);
      assert.equal(UNITS[lang][level].id, unit.id);
      assert.deepEqual(UNITS[lang][level].steps.map(s => s.items), [...unit.lessons.map(l => l.items), unit.checkpoint], `${lang} ${level}: 25 itens preservados`);
    }
  }

  // Registro central: quatro cursos reais, níveis exportados; pilotos integrados a coursePreviewData sem cópia de itens.
  assert.deepEqual(JSON.parse(JSON.stringify(REGISTRY.list().map(c => [c.code, c.namePt, c.endonym, c.levels.join(' '), c.pilot]))),
    [['en', 'Inglês', 'English', 'A1 A2 B1 B2', false], ['es', 'Espanhol', 'Español', 'A1 A2 B1 B2', false], ['fr', 'Francês', 'Français', 'A1', true], ['it', 'Italiano', 'Italiano', 'A1', true]]);
  for (const lang of ['fr', 'it']) {
    assert.deepEqual(Object.keys(sandbox.window.coursePreviewData[lang]), ['A1']);
    assert.equal(sandbox.window.coursePreviewData[lang].A1.items, sandbox.window.coursePreviewUnits[lang].A1.steps[0].items, `${lang}: mesma referência, sem duplicação`);
  }
  for (const [query, expected] of [['frances', ['fr']], ['FRANÇAIS', ['fr']], ['espanol', ['es']], ['Español', ['es']], ['ingles', ['en']], ['English', ['en']],
    ['ES', ['es']], ['it', ['it']], ['  italiano ', ['it']], ['', ['en', 'es', 'fr', 'it']], ['alemão', []], ['deutsch', []], ['xyz', []]])
    assert.deepEqual([...REGISTRY.search(query).map(c => c.code)], expected, `busca "${query}"`);
  assert.equal(REGISTRY.has('fr', 'A2'), false);
  assert.equal(REGISTRY.has('de', 'A1'), false);
});

test('the catalog lists seven real courses, searches native names and codes, keeps focus while filtering and explains an empty result', async () => {
  const listen = () => { window.__closeMessages = 0; addEventListener('message', e => { if (e.data === 'acclivitas-preview-close') window.__closeMessages++; }); };
  const { context, page, errors } = await open({ init: [[listen]] });
  try {
    await phone(page).locator('[data-open-catalog]').click();
    await phone(page).locator('.catalog-screen').waitFor();
    assert.equal(sceneParam(page), 'catalog');
    assert.deepEqual(await current(page), ['Idiomas']);
    await activeIs(page, '#catalog-title');
    assert.deepEqual(await group(page, 'catalog-mine'), []);
    assert.match(await text(phone(page).locator('[aria-labelledby="catalog-mine"] .catalog-note')), /quando você abre a primeira atividade/);
    assert.deepEqual(await group(page, 'catalog-explore'), [['en', 'Conhecer'], ['es', 'Conhecer'], ['fr', 'Conhecer'], ['it', 'Conhecer'], ['de', 'Conhecer'], ['ja', 'Conhecer'], ['ko', 'Conhecer']]);
    const cards = await phone(page).locator('.catalog-card').evaluateAll(cs => cs.map(c => [c.querySelector('h4 span').textContent, c.querySelector('.catalog-endonym').textContent, c.querySelector('.catalog-endonym').lang, c.querySelector('.catalog-levels').textContent]));
    assert.deepEqual(cards.map(c => c.slice(0, 3)), [['Inglês', 'English', 'en'], ['Espanhol', 'Español', 'es'], ['Francês', 'Français', 'fr'], ['Italiano', 'Italiano', 'it'], ['Alemão', 'Deutsch', 'de'], ['Japonês', '日本語', 'ja'], ['Coreano', '한국어', 'ko']]);
    assert.match(cards[0][3], /A1 · A2 · B1 · B2/);
    // Francês e italiano deixaram de ser só o piloto A1 (cursos autorais A1–B2, content/french-a1-b2*.js e italian-a1-b2*.js).
    assert.equal(cards[2][3], 'Disponível: A1 · 12 unidades / A2 · 12 unidades / B1 · 24 unidades / B2 · 24 unidades');
    assert.equal(cards[3][3], 'Disponível: A1 · 12 unidades / A2 · 12 unidades / B1 · 24 unidades / B2 · 24 unidades');
    // Alemão: idioma novo, sem piloto na semente (content/german-a1-b2*.js), com as mesmas contagens 12/12/24/24.
    assert.equal(cards[4][3], 'Disponível: A1 · 12 unidades / A2 · 12 unidades / B1 · 24 unidades / B2 · 24 unidades');
    assert.equal(cards[5][3], 'Disponível: A1 · 12 unidades / A2 · 12 unidades / B1 · 24 unidades / B2 · 24 unidades');
    // Coreano: idioma novo, sem piloto na semente (content/korean-a1-b2*.js), também 12/12/24/24.
    assert.equal(cards[6][3], 'Disponível: A1 · 12 unidades / A2 · 12 unidades / B1 · 24 unidades / B2 · 24 unidades');
    assert.match(await text(phone(page).locator('.catalog-card.is-current')), /Inglês.*Curso atual/);
    assert.equal(await phone(page).getByRole('button', { name: 'Conhecer Francês', exact: true }).count(), 1);
    assert.equal(await phone(page).getByRole('button', { name: 'Conhecer Alemão', exact: true }).count(), 1);
    assert.equal(await phone(page).getByRole('button', { name: 'Conhecer Japonês', exact: true }).count(), 1);
    assert.equal(await phone(page).getByRole('button', { name: 'Conhecer Coreano', exact: true }).count(), 1);
    assert.doesNotMatch(await phone(page).locator('#catalog-results').textContent(), /Mandarim|undefined/);

    const search = phone(page).getByRole('searchbox', { name: 'Buscar idioma' });
    await search.click();
    await page.keyboard.type('frances');
    await activeIs(page, '#catalog-search');
    assert.equal(await search.inputValue(), 'frances');
    assert.deepEqual(await codes(page), ['fr']);
    assert.equal(await text(phone(page).locator('#catalog-status')), '1 idioma encontrado.');
    for (const [query, expected] of [['ESPAÑOL', ['es']], ['english', ['en']], ['Italiano', ['it']], ['fr', ['fr']], ['EN', ['en']], ['alemao', ['de']], ['DEUTSCH', ['de']], ['de', ['de']], ['japones', ['ja']], ['日本語', ['ja']], ['JA', ['ja']], ['coreano', ['ko']], ['Coreano', ['ko']], ['한국어', ['ko']], ['한국어'.normalize('NFD'), ['ko']], ['KO', ['ko']], ['ko', ['ko']], ['', ['en', 'es', 'fr', 'it', 'de', 'ja', 'ko']]]) {
      await search.fill(query);
      assert.deepEqual(await codes(page), expected, query);
    }
    await page.keyboard.type('xyz');
    await activeIs(page, '#catalog-search');
    assert.deepEqual(await codes(page), []);
    assert.equal(await text(phone(page).locator('#catalog-status')), 'Nenhum idioma encontrado.');
    assert.match(await text(phone(page).locator('.catalog-empty')), /Nenhum curso disponível corresponde a “xyz”\. Nesta prévia há inglês, espanhol, francês, italiano, alemão, japonês ou coreano\..*código/);

    // Escape limpa a busca; com o campo vazio, volta a Idiomas com foco em "Trocar idioma". Não fecha a prévia incorporada.
    await page.keyboard.press('Escape');
    assert.equal(await search.inputValue(), '');
    await activeIs(page, '#catalog-search');
    assert.equal((await codes(page)).length, 7);
    await page.keyboard.press('Escape');
    await phone(page).locator('.languages-screen').waitFor();
    await activeIs(page, '.language-body [data-open-catalog]');
    assert.equal(await page.evaluate(() => window.__closeMessages), 0);

    // No acolhimento, o mesmo seletor abre o catálogo; voltar retorna às boas-vindas e escolher leva a Idiomas.
    await page.goto(`${BASE}?variant=A&embed=1`);
    await settle(page, '#phone .welcome-a');
    assert.match(await text(phone(page).locator('.copy-a p')), /inglês, espanhol, francês, italiano, alemão, japonês ou coreano/);
    assert.match(await text(phone(page).locator('.welcome-a [data-open-catalog]')), /Inglês\s*English\s*Trocar idioma/);
    await phone(page).locator('.welcome-a [data-open-catalog]').click();
    await phone(page).getByRole('button', { name: 'Voltar às boas-vindas', exact: true }).click();
    await phone(page).locator('.welcome-a').waitFor();
    await activeIs(page, '.welcome-a [data-open-catalog]');
    await phone(page).locator('.welcome-a [data-open-catalog]').click();
    await phone(page).getByRole('button', { name: 'Conhecer Italiano', exact: true }).click();
    await phone(page).locator('.languages-screen').waitFor();
    assert.match(await text(phone(page).locator('.course-current')), /Italiano/);
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

test('each course keeps its own level: ES B2 → FR A1 → ES B2; Italian shows its four authored levels and forged levels are refused', async () => {
  const { context, page, errors } = await open();
  try {
    await chooseCourse(page, 'es', 'B2');
    await chooseCourse(page, 'fr');
    // Francês agora é o curso autoral A1–B2 (12/12/24/24 unidades); a primeira unidade do A1 continua sendo o piloto.
    assert.match(await text(phone(page).locator('.course-current')), /Francês\s*Français\s*Níveis A1 · A2 · B1 · B2/);
    assert.deepEqual(await levelButtons(page), [['A1', 'true'], ['A2', 'false'], ['B1', 'false'], ['B2', 'false']]);
    assert.match(await text(phone(page).locator('.chapter-meta')), /Francês · A1\s*UNIDADE 01 DE 12 · 0 DE 5/);
    assert.match(await text(phone(page).locator('.language-body > .course-caption')), /^12 unidades disponíveis neste nível nesta prévia.*revisão humana de idioma pendente/);
    assert.equal(await phone(page).locator('.hello-slip [lang="fr"]').textContent(), 'Bonjour !');
    assert.deepEqual(JSON.parse(await stored(page, SELECTION)), { v: 1, language: 'fr', level: 'A1' });
    assert.deepEqual(JSON.parse(await stored(page, LEVELS)), { en: 'A1', es: 'B2', fr: 'A1' });
    assert.equal(await stored(page, `${PROGRESS}:fr:A1`), null);
    assert.equal(await stored(page, STARTED), null, 'selecionar não inicia o curso');

    // Botão de nível forjado no DOM (C1 não existe na prévia): ignorado, a seleção continua válida.
    await page.evaluate(() => { const b = document.createElement('button'); b.dataset.level = 'C1'; b.id = 'forged'; b.textContent = 'C1'; document.querySelector('.level-selector').append(b); });
    await page.locator('#forged').click();
    assert.deepEqual(JSON.parse(await stored(page, SELECTION)), { v: 1, language: 'fr', level: 'A1' });

    // Nomes corretos em Hoje, Revisar e na unidade.
    await navButton(page, 'Hoje').click();
    assert.match(await text(phone(page).locator('.course-strip')), /FRANCÊS · A1.*0 de 5 etapas/);
    await navButton(page, 'Revisar').click();
    assert.match(await text(phone(page).locator('.review-hero')), /Francês · A1.*0 de 5 etapas concluídas/);
    await navButton(page, 'Idiomas').click();
    await phone(page).locator('.course-heading [data-open="unit"]').click();
    assert.match(await text(phone(page).locator('.unit-hero')), /Francês · A1\s*UNIDADE 01 DE 12/);
    assert.equal(await phone(page).locator('.next-unit, .next-unit-label').count(), 0, 'nenhuma unidade "fora desta prévia" anunciada');
    assert.match(await text(phone(page).locator('.unit-body > .course-caption')), /^Unidade 01 de 12 · progresso guardado neste navegador\.$/);
    await navButton(page, 'Idiomas').click();

    // Italiano agora é o curso autoral A1–B2 (12/12/24/24 unidades); a primeira unidade do A1 continua sendo o piloto.
    await chooseCourse(page, 'it');
    assert.match(await text(phone(page).locator('.course-current')), /Italiano\s*Italiano\s*Níveis A1 · A2 · B1 · B2/);
    assert.deepEqual(await levelButtons(page), [['A1', 'true'], ['A2', 'false'], ['B1', 'false'], ['B2', 'false']]);
    assert.match(await text(phone(page).locator('.chapter-meta')), /Italiano · A1\s*UNIDADE 01 DE 12 · 0 DE 5/);
    assert.match(await text(phone(page).locator('.language-body > .course-caption')), /^12 unidades disponíveis neste nível nesta prévia.*revisão humana de idioma pendente/);
    assert.equal(await phone(page).locator('.hello-slip [lang="it"]').textContent(), 'Ciao!');
    await phone(page).locator('.course-heading [data-open="unit"]').click();
    assert.match(await text(phone(page).locator('.unit-hero')), /Italiano · A1\s*UNIDADE 01 DE 12/);
    assert.equal(await phone(page).locator('.next-unit, .next-unit-label').count(), 0, 'nenhuma unidade inexistente anunciada');
    await navButton(page, 'Idiomas').click();

    await chooseCourse(page, 'es');
    assert.deepEqual(await levelButtons(page), [['A1', 'false'], ['A2', 'false'], ['B1', 'false'], ['B2', 'true']]);
    assert.match(await text(phone(page).locator('.chapter-meta')), /Espanhol · B2/);
    await reload(page);
    assert.match(await text(phone(page).locator('.course-current')), /Espanhol/);
    assert.deepEqual((await levelButtons(page)).find(([, pressed]) => pressed === 'true'), ['B2', 'true']);

    // Registros forjados: nível inexistente (FR C1, IT C1, DE C1, KO C1 — o coreano agora existe de A1 a B2) e curso não habilitado (zz) são descartados ao carregar.
    await page.evaluate(([s, l]) => { localStorage.setItem(s, JSON.stringify({ v: 1, language: 'fr', level: 'C1' })); localStorage.setItem(l, JSON.stringify({ es: 'B2', fr: 'C1', it: 'C1', de: 'C1', ko: 'C1', zz: 'A1' })); }, [SELECTION, LEVELS]);
    await reload(page);
    assert.match(await text(phone(page).locator('.course-current')), /Inglês/);
    assert.deepEqual(JSON.parse(await stored(page, LEVELS)), { es: 'B2', en: 'A1' });
    assert.deepEqual(JSON.parse(await stored(page, SELECTION)), { v: 1, language: 'en', level: 'A1' });
    await chooseCourse(page, 'fr');
    assert.deepEqual(await levelButtons(page), [['A1', 'true'], ['A2', 'false'], ['B1', 'false'], ['B2', 'false']]);
    await chooseCourse(page, 'it');
    assert.deepEqual(await levelButtons(page), [['A1', 'true'], ['A2', 'false'], ['B1', 'false'], ['B2', 'false']]);
    await chooseCourse(page, 'es');
    assert.deepEqual((await levelButtons(page)).find(([, pressed]) => pressed === 'true'), ['B2', 'true']);
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

test('Meus cursos holds only courses whose activity was opened or that already have progress or attempts, including legacy EN/ES', async () => {
  const seeds = {
    [`${PROGRESS}:es:A2`]: progressRecord('es', 'A2', 2),
    [`${PREFIX}:en:A1:path`]: JSON.stringify({ v: 1, language: 'en', level: 'A1', source: 'trilha', index: 1, selected: -1, typed: '', checked: false, savedAt: 5, answers: [{ index: 0, answer: 'Maya' }] }),
  };
  const { context, page, errors } = await open({ init: [[seedOnce, seeds]] });
  try {
    await phone(page).locator('[data-open-catalog]').click();
    assert.deepEqual(await group(page, 'catalog-mine'), [['en', 'Continuar'], ['es', 'Continuar']]);
    assert.deepEqual(await group(page, 'catalog-explore'), [['fr', 'Conhecer'], ['it', 'Conhecer'], ['de', 'Conhecer'], ['ja', 'Conhecer'], ['ko', 'Conhecer']]);
    assert.equal(await cardProgress(page, 'en'), 'A1 · 0 de 5 etapas · em andamento: Lição 1');
    assert.equal(await cardProgress(page, 'es'), 'A2 · 2 de 5 etapas');
    assert.equal(await phone(page).locator('.catalog-card:has([data-catalog-course="fr"]) .catalog-progress').count(), 0);

    // Apenas conhecer/selecionar não inicia.
    await phone(page).getByRole('button', { name: 'Conhecer Italiano', exact: true }).click();
    await phone(page).locator('[data-open-catalog]').click();
    assert.deepEqual(await group(page, 'catalog-explore'), [['fr', 'Conhecer'], ['it', 'Conhecer'], ['de', 'Conhecer'], ['ja', 'Conhecer'], ['ko', 'Conhecer']]);
    assert.match(await text(phone(page).locator('.catalog-card.is-current')), /Italiano.*Curso atual/);
    assert.equal(await stored(page, STARTED), null);

    // Abrir a primeira atividade inicia, mesmo que a tentativa seja descartada depois.
    await phone(page).getByRole('button', { name: 'Conhecer Italiano', exact: true }).click();
    { await phone(page).locator('.chapter-card [data-begin]').click(); await completeTeaching(page); }
    assert.deepEqual(await position(page), { activity: 1, answered: 0, feedback: false });
    assert.match(await phone(page).locator('.lesson-context').textContent(), /Italiano · A1.*Lição 1/);
    await leaveWith(page, 'Descartar tentativa');
    assert.deepEqual(JSON.parse(await stored(page, STARTED)), ['it']);
    await reload(page);
    await phone(page).locator('[data-open-catalog]').click();
    assert.deepEqual(await group(page, 'catalog-mine'), [['en', 'Continuar'], ['es', 'Continuar'], ['it', 'Continuar']]);
    assert.equal(await cardProgress(page, 'it'), 'A1 · Unidade 01 de 12 · 0 de 5 etapas');

    // Curso legado sem nível lembrado abre no nível com progresso; a tentativa legada continua intacta.
    await phone(page).getByRole('button', { name: 'Continuar Espanhol', exact: true }).click();
    assert.match(await text(phone(page).locator('.chapter-meta')), /Espanhol · A2\s*UNIDADE 01 · 2 DE 5/);
    await chooseCourse(page, 'en');
    assert.match(await phone(page).locator('.resume-card').textContent(), /Atividade 2 de 5, com 1 resposta conferida\./);
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

test('French and Italian attempts save and resume separately with drafts and open feedback', async () => {
  const { context, page, errors } = await open();
  try {
    const fr = UNITS.fr.A1.steps[0].items, it = UNITS.it.A1.steps[0].items;
    await chooseCourse(page, 'fr');
    { await phone(page).locator('.chapter-card [data-begin]').click(); await completeTeaching(page); }
    await answer(page, fr[0], true); await next(page);
    await phone(page).locator('[data-study-answer="0"]').click();
    assert.match(await phone(page).locator('.lesson-context').textContent(), /Francês · A1.*Lição 1/);
    await leaveWith(page, 'Salvar e sair');
    assert.match(await phone(page).locator('.resume-card').textContent(), /Atividade 2 de 5, com 1 resposta conferida\./);

    await chooseCourse(page, 'it');
    assert.equal(await phone(page).locator('.resume-card').count(), 0);
    { await phone(page).locator('.chapter-card [data-begin]').click(); await completeTeaching(page); }
    assert.equal(await page.locator('#attempt-dialog').evaluate(d => d.open), false, 'outro curso: sem pergunta');
    await answer(page, it[0], true); await next(page);
    await answer(page, it[1], false);
    await reload(page);
    assert.deepEqual(await position(page), { activity: 2, answered: 2, feedback: true });
    assert.match(await phone(page).locator('.lesson-context').textContent(), /Italiano · A1.*Lição 1/);
    assert.equal(await phone(page).locator('.answer-panel').getAttribute('aria-label'), 'Revisão da resposta');
    await leaveWith(page, 'Salvar e sair');

    await chooseCourse(page, 'fr');
    await phone(page).locator('.resume-card [data-resume]').click();
    assert.deepEqual(await position(page), { activity: 2, answered: 1, feedback: false });
    assert.equal(await phone(page).locator('[data-study-answer="0"]').getAttribute('aria-pressed'), 'true');
    assert.match(await phone(page).locator('.lesson-context').textContent(), /Francês · A1/);
    await phone(page).locator('[data-confirm-study]').click(); await next(page);
    await answer(page, fr[2], true); await next(page);
    assert.equal(fr[3].kind, 'TEXT');
    await phone(page).locator('#study-text').fill('Sal');
    await reload(page);
    assert.deepEqual(await position(page), { activity: 4, answered: 3, feedback: false });
    assert.equal(await phone(page).locator('#study-text').inputValue(), 'Sal');
    const saved = JSON.parse(await stored(page, `${PREFIX}:fr:A1:path`));
    assert.deepEqual({ v: saved.v, step: saved.step, index: saved.index, typed: saved.typed }, { v: 2, step: UNITS.fr.A1.steps[0].id, index: 3, typed: 'Sal' });
    assert.equal(JSON.parse(await stored(page, `${PREFIX}:it:A1:path`)).answers.length, 2);
    assert.deepEqual(JSON.parse(await stored(page, STARTED)).sort(), ['fr', 'it']);
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

test('pilot progress: 3/5 repeats, 4/5 advances, review never advances, and other courses stay untouched', async () => {
  const { context, page, errors } = await open();
  try {
    await chooseCourse(page, 'fr');
    { await phone(page).locator('.chapter-card [data-begin]').click(); await completeTeaching(page); }
    await playStep(page, 'fr', 'A1', 0, 3);
    assert.equal(await outcome(page), 'retry');
    assert.equal(await stored(page, `${PROGRESS}:fr:A1`), null);
    { await phone(page).locator('.study-result [data-begin][data-step="0"]').click(); await completeTeaching(page); }
    await playStep(page, 'fr', 'A1', 0, 4);
    assert.equal(await outcome(page), 'advanced');
    assert.match(await phone(page).locator('.result-status').textContent(), /Lição 2 liberada/);
    assert.deepEqual(JSON.parse(await stored(page, `${PROGRESS}:fr:A1`)).passed, [UNITS.fr.A1.steps[0].id]);
    await backToTrail(page);
    assert.deepEqual(await routeStates(page), states(1));
    assert.equal(await text(phone(page).locator('.chapter-card [data-begin]')), 'Continuar com a Lição 2');

    await navButton(page, 'Revisar').click();
    assert.match(await text(phone(page).locator('.review-hero')), /Francês · A1 · Unidade 01 · 1 de 5 etapas concluídas/);
    await phone(page).locator('.review-body > .primary').click();
    assert.match(await phone(page).locator('.lesson-context').textContent(), /Revisão · Unidade 01 · Lição 1/);
    await playStep(page, 'fr', 'A1', 0, 5);
    assert.equal(await outcome(page), 'passed');
    assert.equal(JSON.parse(await stored(page, `${PROGRESS}:fr:A1`)).passed.length, 1);
    await backToTrail(page);
    assert.deepEqual(await routeStates(page), states(1));

    await chooseCourse(page, 'it');
    assert.deepEqual(await routeStates(page), states(0));
    await chooseCourse(page, 'en');
    assert.deepEqual(await routeStates(page), states(0));
    for (const lang of ['it', 'en', 'es']) for (const level of Object.keys(UNITS[lang]))
      assert.equal(await stored(page, `${PROGRESS}:${lang}:${level}`), null, `${lang} ${level}`);
    await chooseCourse(page, 'fr');
    assert.deepEqual(await routeStates(page), states(1));
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

test('without storage the catalog, course choice and pilot progress keep working within the page', async () => {
  const { context, page, errors } = await open({ init: [[block]] });
  try {
    assert.equal(await page.evaluate(() => { try { window.localStorage; return false; } catch { return true; } }), true, 'storage failure simulated');
    await chooseCourse(page, 'it');
    { await phone(page).locator('.chapter-card [data-begin]').click(); await completeTeaching(page); }
    await playStep(page, 'it', 'A1', 0, 4);
    await backToTrail(page);
    assert.deepEqual(await routeStates(page), states(1));
    assert.match(await phone(page).locator('.chapter-card .progress-volatile').textContent(), /até você fechar esta página/);
    await phone(page).locator('[data-open-catalog]').click();
    assert.deepEqual(await group(page, 'catalog-mine'), [['it', 'Continuar']]);
    await phone(page).locator('#catalog-search').fill('ital');
    assert.deepEqual(await codes(page), ['it']);
    await phone(page).getByRole('button', { name: 'Continuar Italiano', exact: true }).click();
    assert.deepEqual(await routeStates(page), states(1));
    await chooseCourse(page, 'es', 'B2');
    assert.deepEqual(await routeStates(page), states(0));
    await chooseCourse(page, 'it');
    assert.deepEqual(await routeStates(page), states(1));
    await chooseCourse(page, 'es');
    assert.deepEqual((await levelButtons(page)).find(([, pressed]) => pressed === 'true'), ['B2', 'true']);
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

// Mesma verificação de cobertura de learning-navigation.cjs: nenhum controle da cena fica sob a navegação ou coberto.
const coverage = page => page.evaluate(() => {
  const navBox = document.getElementById('app-nav').getBoundingClientRect(), scene = document.getElementById('scene');
  const covered = [];
  for (const el of scene.querySelectorAll('button, a[href], input')) {
    if (!el.getClientRects().length) continue;
    el.scrollIntoView({ block: 'end' });
    const r = el.getBoundingClientRect(), hit = document.elementFromPoint(r.left + r.width / 2, r.top + r.height / 2);
    if (r.bottom > navBox.top + 0.5 || !hit || !el.contains(hit)) covered.push(`${el.textContent.trim().slice(0, 30) || el.id}: ${Math.round(r.bottom)} > ${Math.round(navBox.top)}`);
    if (r.height < 44) covered.push(`${el.textContent.trim().slice(0, 30) || el.id}: alvo ${Math.round(r.height)}px`);
  }
  return { navTop: navBox.top, navVisible: !document.getElementById('app-nav').hidden, sceneBottom: scene.getBoundingClientRect().bottom, covered, overflow: document.documentElement.scrollWidth > innerWidth + 1 };
});
for (const viewport of [{ width: 390, height: 844 }, { width: 320, height: 568 }]) {
  test(`catalog and pilot screens fit ${viewport.width}x${viewport.height}: navigation never covers controls and typing keeps focus`, async () => {
    const { context, page, errors } = await open({ ...viewport, init: [[seedOnce, { [`${PROGRESS}:es:A2`]: progressRecord('es', 'A2', 1) }]] });
    try {
      await chooseCourse(page, 'fr');
      for (const scene of ['catalog', 'languages', 'unit', 'dashboard', 'review']) {
        await go(page, scene);
        const report = await coverage(page);
        assert.equal(report.navVisible, true, scene);
        assert.ok(report.sceneBottom <= report.navTop + 1, `${scene}: área rolável termina acima da navegação`);
        assert.deepEqual(report.covered, [], scene);
        assert.equal(report.overflow, false, scene);
      }
      await go(page, 'catalog');
      await phone(page).locator('#catalog-search').click();
      await page.keyboard.type('zz');
      await activeIs(page, '#catalog-search');
      assert.equal(await phone(page).locator('.catalog-empty').count(), 1);
      const box = await phone(page).locator('#catalog-search').boundingBox(), navTop = (await nav(page).boundingBox()).y;
      assert.ok(box.x >= 0 && box.x + box.width <= viewport.width + 1 && box.y + box.height <= navTop, `busca visível: ${JSON.stringify(box)}`);
      const report = await coverage(page);
      assert.deepEqual(report.covered, [], 'catálogo vazio');
      assert.equal(report.overflow, false);
      assert.deepEqual(errors, []);
    } finally { await context.close(); }
  });
}
