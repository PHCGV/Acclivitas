// Progresso real da trilha na prévia de idiomas (welcome-motion-prototype.html + learning-progress.js).
// Run with Node and Playwright available through NODE_PATH (see README.md):
//   node --test tests/learning-progress.cjs
// Cada teste usa um contexto novo do navegador; as respostas certas/erradas vêm dos próprios dados exportados.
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
const LOAD_TIMEOUT = 30000;
const sandbox = { window: {} };
vm.runInNewContext(fs.readFileSync(path.resolve(__dirname, '../previews/learning-unit-content.js'), 'utf8'), sandbox);
// Os objetos criados no contexto vm têm protótipos de outro realm; deepStrictEqual os rejeitaria mesmo com valores iguais.
// A ida e volta por JSON traz os dados (somente JSON: strings, números, arrays) para o realm do teste sem alterar conteúdo.
const UNITS = JSON.parse(JSON.stringify(sandbox.window.coursePreviewUnits));
let browser;
before(async () => { browser = await chromium.launch({ headless: true }); });
after(async () => { await browser?.close(); });

async function open({ scene = 'languages', init = [] } = {}) {
  const context = await browser.newContext({ viewport: { width: 390, height: 844 }, reducedMotion: 'reduce' });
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
async function settle(page) {
  await page.locator('#phone .scene > section').first().waitFor({ timeout: LOAD_TIMEOUT });
  await page.waitForFunction(() => document.fonts.ready.then(() => new Promise(done => requestAnimationFrame(() => requestAnimationFrame(() => done(true))))), null, { timeout: LOAD_TIMEOUT });
}
async function reload(page) { await page.reload(); await settle(page); }
const phone = page => page.locator('#phone');
const routeStates = page => phone(page).locator('.chapter-route .route-mark').evaluateAll(marks => marks.map(m => m.dataset.stepState));
const states = completed => Array.from({ length: 5 }, (_, i) => i < completed ? 'complete' : i === completed ? 'current' : 'locked');
const outcome = page => phone(page).locator('.study-result').getAttribute('data-outcome');
const stored = (page, key) => page.evaluate(k => localStorage.getItem(k), key);
const backToTrail = page => phone(page).locator('.study-result [data-open="languages"]').click();
const openUnit = page => phone(page).locator('.course-heading [data-open="unit"]').click();
// Troca de curso pelo catálogo (substitui os antigos botões fixos EN/ES); o nível, quando pedido, é escolhido em Idiomas.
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
// Confere que a tela mostra exatamente o item desta etapa e responde certo ou errado conforme o gabarito exportado.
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
async function playStep(page, lang, level, step, score) {
  const { title, items } = UNITS[lang][level].steps[step];
  assert.deepEqual(await position(page), { activity: 1, answered: 0, feedback: false });
  assert.match(await phone(page).locator('.lesson-context').textContent(), new RegExp(title));
  for (let i = 0; i < 5; i++) { await answer(page, items[i], i < score); await phone(page).locator('[data-next-exercise]').click(); }
  await phone(page).locator('.study-result').waitFor();
  assert.match(await phone(page).locator('.result-score strong').textContent(), new RegExp(`^${score}\\s*/\\s*5$`));
}
const seedOnce = seeds => {
  if (sessionStorage.getItem('seeded')) return;
  sessionStorage.setItem('seeded', '1');
  for (const [key, value] of Object.entries(seeds)) localStorage.setItem(key, value);
};
const progressRecord = (lang, level, n, extra = {}) => JSON.stringify({ v: 1, language: lang, level, unit: UNITS[lang][level].id, passed: UNITS[lang][level].steps.slice(0, n).map(s => s.id), ...extra });

test('exported data: 8 units with four lessons and a checkpoint, 200 distinct authored activities', () => {
  let total = 0;
  for (const lang of ['en', 'es']) for (const level of ['A1', 'A2', 'B1', 'B2']) {
    const unit = UNITS[lang][level];
    assert.deepEqual(unit.steps.map(s => s.kind), ['lesson', 'lesson', 'lesson', 'lesson', 'checkpoint']);
    assert.deepEqual(unit.steps.map(s => s.id), [0, 1, 2, 3, 4].map(i => `${unit.id}:${i}`));
    for (const step of unit.steps) { assert.equal(step.items.length, 5); total += step.items.length; }
    assert.equal(new Set(unit.steps.map(s => JSON.stringify(s.items))).size, 5, `${lang} ${level}: etapas com itens próprios`);
  }
  assert.equal(total, 200);
});

test('four lessons then the checkpoint unlock in order with 4/5, each with its own items', async () => {
  const { context, page, errors } = await open();
  try {
    assert.deepEqual(await routeStates(page), states(0));
    assert.match(await phone(page).locator('.chapter-meta').textContent(), /0 DE 5/);
    assert.equal(await stored(page, `${PROGRESS}:en:A1`), null);
    await openUnit(page);
    assert.deepEqual(await phone(page).locator('.lesson-route li').evaluateAll(ls => ls.map(l => [l.dataset.stepState, l.querySelectorAll('[data-begin]').length])),
      [['current', 1], ['locked', 0], ['locked', 0], ['locked', 0], ['locked', 0]]);
    await phone(page).locator('.unit-screen [data-open="languages"]').click();

    for (let step = 0; step < 4; step++) {
      if (step < 3 || !(await phone(page).locator('.study-result').count())) { await phone(page).locator('.chapter-card [data-begin]').click(); await completeTeaching(page); }
      await playStep(page, 'en', 'A1', step, 4);
      assert.equal(await outcome(page), 'advanced');
      if (step === 3) break;
      await backToTrail(page);
      assert.deepEqual(await routeStates(page), states(step + 1));
      assert.equal(await phone(page).locator('.chapter-card [data-begin]').textContent().then(t => t.trim()), step + 1 === 4 ? 'Fazer o checkpoint' : `Continuar com a ${UNITS.en.A1.steps[step + 1].title}`);
    }
    // Do resultado da lição 4, o próximo passo é o checkpoint, agora liberado.
    const toCheckpoint = phone(page).locator('.study-result [data-begin][data-step="4"]');
    assert.equal((await toCheckpoint.textContent()).trim(), 'Fazer o checkpoint');
    { await toCheckpoint.click(); await completeTeaching(page); }
    await playStep(page, 'en', 'A1', 4, 4);
    assert.equal(await outcome(page), 'unit-complete');
    assert.match(await phone(page).locator('.result-status').textContent(), /Unidade concluída/);
    await backToTrail(page);
    assert.deepEqual(await routeStates(page), states(5));
    assert.equal(await phone(page).locator('.chapter-card [data-begin]').count(), 0);
    assert.match(await phone(page).locator('.chapter-card .unit-done').textContent(), /Unidade concluída/);
    assert.deepEqual(JSON.parse(await stored(page, `${PROGRESS}:en:A1`)).passed, UNITS.en.A1.steps.map(s => s.id));
    await openUnit(page);
    assert.deepEqual(await phone(page).locator('.lesson-route li').evaluateAll(ls => ls.map(l => l.dataset.stepState)), Array(5).fill('complete'));
    assert.equal(await phone(page).locator('.lesson-route [data-begin]').count(), 5);
    assert.equal(await phone(page).locator('.next-unit button').count(), 0, 'nenhuma unidade fora do escopo é liberada');
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

test('below 4/5 repeats without advancing; redoing or reviewing a completed step never counts twice', async () => {
  const { context, page, errors } = await open();
  try {
    { await phone(page).locator('.chapter-card [data-begin]').click(); await completeTeaching(page); }
    await playStep(page, 'en', 'A1', 0, 3);
    assert.equal(await outcome(page), 'retry');
    assert.match(await phone(page).locator('.result-status').textContent(), /Lição 1 continua como próxima etapa/);
    assert.equal(await stored(page, `${PROGRESS}:en:A1`), null);
    { await phone(page).locator('.study-result [data-begin][data-step="0"]').click(); await completeTeaching(page); }
    await playStep(page, 'en', 'A1', 0, 5);
    assert.equal(await outcome(page), 'advanced');
    await backToTrail(page);
    assert.deepEqual(await routeStates(page), states(1));

    await openUnit(page);
    { await phone(page).getByRole('button', { name: 'Rever Lição 1', exact: true }).click(); await completeTeaching(page); }
    await playStep(page, 'en', 'A1', 0, 5);
    assert.equal(await outcome(page), 'passed');
    assert.match(await phone(page).locator('.result-status').textContent(), /já estava concluída/);
    await backToTrail(page);
    assert.deepEqual(await routeStates(page), states(1));

    // Revisão avulsa: pratica a última etapa concluída e não conclui a próxima.
    { await phone(page).locator('.review-banner[data-review]').click(); await completeTeaching(page); }
    assert.match(await phone(page).locator('.lesson-context').textContent(), /Revisão · Lição 1/);
    await playStep(page, 'en', 'A1', 0, 5);
    assert.equal(await outcome(page), 'passed');
    await backToTrail(page);
    assert.deepEqual(await routeStates(page), states(1));
    assert.equal(JSON.parse(await stored(page, `${PROGRESS}:en:A1`)).passed.length, 1);

    // Lição de desbloqueio: faz a próxima etapa real (Lição 2) e avança somente ela.
    await go(page, 'restriction');
    { await phone(page).locator('[data-study-choice]').click(); await completeTeaching(page); }
    assert.match(await phone(page).locator('.lesson-context').textContent(), /Lição para mais tempo · Lição 2/);
    await playStep(page, 'en', 'A1', 1, 4);
    assert.equal(await outcome(page), 'advanced');
    await backToTrail(page);
    assert.deepEqual(await routeStates(page), states(2));
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

test('progress is kept per language and level, survives reload, and tampered records are discarded', async () => {
  const seeds = {
    [`${PROGRESS}:es:A2`]: progressRecord('es', 'A2', 4),
    [`${PROGRESS}:en:B1`]: JSON.stringify({ v: 1, language: 'en', level: 'B1', unit: UNITS.en.B1.id, passed: [UNITS.en.B1.steps[1].id] }),
    [`${PROGRESS}:en:B2`]: 'not json{',
    [`${PROGRESS}:es:B1`]: progressRecord('es', 'B1', 2, { unit: 'outra-unidade' }),
    [`${PROGRESS}:es:A1`]: progressRecord('es', 'A1', 1, { language: 'en' }),
  };
  const { context, page, errors } = await open({ init: [[seedOnce, seeds]] });
  try {
    { await phone(page).locator('.chapter-card [data-begin]').click(); await completeTeaching(page); }
    await playStep(page, 'en', 'A1', 0, 5);
    await backToTrail(page);
    await reload(page);
    assert.deepEqual(await routeStates(page), states(1));

    // Painel Hoje mostra a mesma próxima etapa, sem valores fixos. (Incremento 3: a ação do Hoje abre a etapa
    // diretamente — coberto em learning-navigation.cjs —, então a volta a Idiomas usa a navegação única.)
    await phone(page).locator('#app-nav [data-nav="dashboard"]').click();
    assert.match(await phone(page).locator('.course-strip').textContent(), /INGLÊS · A1.*1 de 5 etapas/);
    assert.equal(await phone(page).locator('.progress-marks').getAttribute('aria-label'), '1 de cinco etapas concluídas');
    assert.equal((await phone(page).locator('.next [data-begin]').textContent()).trim(), 'Continuar com a Lição 2');
    await phone(page).locator('#app-nav [data-nav="languages"]').click();

    for (const [lang, level] of [['es', 'A1'], ['en', 'B1'], ['en', 'B2'], ['es', 'B1']]) {
      await chooseCourse(page, lang, level);
      assert.deepEqual(await routeStates(page), states(0), `${lang} ${level}`);
      assert.equal(await stored(page, `${PROGRESS}:${lang}:${level}`), null, `${lang} ${level} removido`);
    }
    await chooseCourse(page, 'es', 'A2');
    assert.deepEqual(await routeStates(page), states(4));
    const begin = phone(page).locator('.chapter-card [data-begin]');
    assert.equal((await begin.textContent()).trim(), 'Fazer o checkpoint');
    { await begin.click(); await completeTeaching(page); }
    assert.match(await phone(page).locator('.lesson-context').textContent(), /Espanhol · A2.*Checkpoint/);
    assert.equal(await phone(page).locator('.context-caption').textContent(), UNITS.es.A2.steps[4].items[0].context);
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

test('without storage, progress still advances within the page and says so', async () => {
  const block = () => { try { Object.defineProperty(window, 'localStorage', { configurable: true, get() { throw new DOMException('Storage blocked', 'SecurityError'); } }); } catch {} };
  const { context, page, errors } = await open({ init: [[block]] });
  try {
    { await phone(page).locator('.chapter-card [data-begin]').click(); await completeTeaching(page); }
    await playStep(page, 'en', 'A1', 0, 4);
    await backToTrail(page);
    assert.deepEqual(await routeStates(page), states(1));
    assert.match(await phone(page).locator('.chapter-card .progress-volatile').textContent(), /até você fechar esta página/);
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

test('an interrupted attempt keeps its step across reloads and is never restored as another step', async () => {
  const { context, page, errors } = await open();
  try {
    { await phone(page).locator('.chapter-card [data-begin]').click(); await completeTeaching(page); }
    await playStep(page, 'en', 'A1', 0, 5);
    { await phone(page).locator('.study-result [data-begin][data-step="1"]').click(); await completeTeaching(page); }
    const items = UNITS.en.A1.steps[1].items;
    await answer(page, items[0], true); await phone(page).locator('[data-next-exercise]').click();
    await answer(page, items[1], true); await phone(page).locator('[data-next-exercise]').click();
    const draft = items[2].options ? null : 'rascunho';
    if (draft) await phone(page).locator('#study-text').fill(draft); else await phone(page).locator('[data-study-answer="0"]').click();

    await reload(page);
    assert.deepEqual(await position(page), { activity: 3, answered: 2, feedback: false });
    assert.match(await phone(page).locator('.lesson-context').textContent(), /Lição 2/);
    assert.equal(await phone(page).locator('.context-caption').textContent(), items[2].context);
    if (draft) assert.equal(await phone(page).locator('#study-text').inputValue(), draft);
    else assert.equal(await phone(page).locator('[data-study-answer="0"]').getAttribute('aria-pressed'), 'true');
    const saved = JSON.parse(await stored(page, `${PREFIX}:en:A1:path`));
    assert.equal(saved.v, 2);
    assert.equal(saved.step, UNITS.en.A1.steps[1].id);

    await phone(page).getByRole('button', { name: 'Sair da lição', exact: true }).click();
    const leave = page.getByRole('dialog', { name: 'Quer fazer uma pausa?' });
    await leave.getByRole('button', { name: 'Salvar e sair', exact: true }).click();
    const card = phone(page).locator('.resume-card');
    await card.waitFor();
    assert.match(await card.textContent(), /Lição 2.*Atividade 3 de 5, com 2 respostas conferidas\./);

    // Pedir para rever a Lição 1 com a Lição 2 em andamento: pergunta antes; recomeçar abre a Lição 1, nunca a tentativa como Lição 1.
    await openUnit(page);
    { await phone(page).getByRole('button', { name: 'Rever Lição 1', exact: true }).click(); await completeTeaching(page); }
    const dialog = page.getByRole('dialog', { name: 'Você tem uma lição em andamento.' });
    await dialog.waitFor();
    assert.match(await dialog.textContent(), /Lição 2: atividade 3 de 5/);
    await dialog.getByRole('button', { name: 'Descartar e recomeçar', exact: true }).click();
    assert.deepEqual(await position(page), { activity: 1, answered: 0, feedback: false });
    assert.match(await phone(page).locator('.lesson-context').textContent(), /Lição 1/);
    assert.equal(await phone(page).locator('.context-caption').textContent(), UNITS.en.A1.steps[0].items[0].context);
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

test('v1 attempts migrate to the first step without losing answers; locked or unknown steps are dropped', async () => {
  const seeds = {
    [`${PREFIX}:en:A1:path`]: JSON.stringify({ v: 1, language: 'en', level: 'A1', source: 'trilha', index: 2, selected: -1, typed: "I'm", checked: false, savedAt: 5, answers: [{ index: 0, answer: 'Maya' }, { index: 1, answer: 'Leo' }] }),
    [`${PREFIX}:en:A2:path`]: JSON.stringify({ v: 2, language: 'en', level: 'A2', source: 'trilha', step: UNITS.en.A2.steps[2].id, index: 0, selected: -1, typed: '', checked: false, answers: [] }),
    [`${PREFIX}:es:A1:path`]: JSON.stringify({ v: 2, language: 'es', level: 'A1', source: 'trilha', step: 'es-xx-99:0', index: 0, selected: -1, typed: '', checked: false, answers: [] }),
    [`${PREFIX}:last`]: JSON.stringify({ language: 'en', level: 'A1', source: 'trilha' }),
  };
  const { context, page, errors } = await open({ init: [[seedOnce, seeds]] });
  try {
    assert.match(await phone(page).locator('.resume-card').textContent(), /Lição 1.*Atividade 3 de 5, com 2 respostas conferidas\./);
    const migrated = JSON.parse(await stored(page, `${PREFIX}:en:A1:path`));
    assert.deepEqual({ v: migrated.v, step: migrated.step, typed: migrated.typed, savedAt: migrated.savedAt, answers: migrated.answers },
      { v: 2, step: UNITS.en.A1.steps[0].id, typed: "I'm", savedAt: 5, answers: [{ index: 0, answer: 'Maya' }, { index: 1, answer: 'Leo' }] });

    for (const [lang, level] of [['en', 'A2'], ['es', 'A1']]) {
      await chooseCourse(page, lang, level);
      assert.equal(await phone(page).locator('.resume-card').count(), 0, `${lang} ${level}`);
      assert.equal(await stored(page, `${PREFIX}:${lang}:${level}:path`), null);
    }
    await chooseCourse(page, 'en', 'A1');
    await phone(page).locator('.resume-card [data-resume]').click();
    assert.deepEqual(await position(page), { activity: 3, answered: 2, feedback: false });
    assert.equal(await phone(page).locator('#study-text').inputValue(), "I'm");
    await phone(page).locator('[data-confirm-study]').click();
    await phone(page).locator('[data-next-exercise]').click();
    const items = UNITS.en.A1.steps[0].items;
    await answer(page, items[3], true); await phone(page).locator('[data-next-exercise]').click();
    await answer(page, items[4], true); await phone(page).locator('[data-next-exercise]').click();
    await phone(page).locator('.study-result').waitFor();
    assert.match(await phone(page).locator('.result-score strong').textContent(), /^5\s*\/\s*5$/);
    assert.equal(await outcome(page), 'advanced');
    assert.deepEqual(JSON.parse(await stored(page, `${PROGRESS}:en:A1`)).passed, [UNITS.en.A1.steps[0].id]);
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});
