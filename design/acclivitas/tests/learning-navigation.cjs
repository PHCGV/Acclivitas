// Navegação uniforme da prévia de idiomas (welcome-motion-prototype.html): Hoje, Idiomas (com a unidade) e Revisar.
// Run with Node and Playwright available through NODE_PATH (see README.md):
//   node --test tests/learning-navigation.cjs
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
const PROGRESS = 'acclivitas.preview.trailProgress.v1';
const SELECTION = 'acclivitas.preview.courseSelection.v1';
const LOAD_TIMEOUT = 30000;
const sandbox = { window: {} };
vm.runInNewContext(fs.readFileSync(path.resolve(__dirname, '../previews/learning-unit-content.js'), 'utf8'), sandbox);
const UNITS = JSON.parse(JSON.stringify(sandbox.window.coursePreviewUnits));
const HUBS = { dashboard: 'Hoje', languages: 'Idiomas', unit: 'Idiomas', review: 'Revisar' };
const SCREENS = { dashboard: '.today-screen', languages: '.languages-screen', unit: '.unit-screen', review: '.review-screen' };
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
const cta = page => phone(page).locator('.next .primary');
const outcome = page => phone(page).locator('.study-result').getAttribute('data-outcome');
// Troca de curso pelo catálogo (substitui os antigos botões fixos EN/ES); o nível, quando pedido, é escolhido em Idiomas.
async function chooseCourse(page, lang, level) {
  await phone(page).locator('[data-open-catalog]').click();
  await phone(page).locator(`[data-catalog-course="${lang}"]`).click();
  await phone(page).locator('.languages-screen').waitFor();
  if (level) await phone(page).locator(`[data-level="${level}"]`).click();
}
const seedOnce = seeds => {
  if (sessionStorage.getItem('seeded')) return;
  sessionStorage.setItem('seeded', '1');
  for (const [key, value] of Object.entries(seeds)) localStorage.setItem(key, value);
};
const progressRecord = (lang, level, n) => JSON.stringify({ v: 1, language: lang, level, unit: UNITS[lang][level].id, passed: UNITS[lang][level].steps.slice(0, n).map(s => s.id) });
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
}
const next = page => phone(page).locator('[data-next-exercise]').click();
async function playStep(page, lang, level, step, score) {
  const { items } = UNITS[lang][level].steps[step];
  assert.deepEqual(await position(page), { activity: 1, answered: 0, feedback: false });
  for (let i = 0; i < 5; i++) { await answer(page, items[i], i < score); await next(page); }
  await phone(page).locator('.study-result').waitFor();
}
const leaveDialog = page => page.getByRole('dialog', { name: 'Quer fazer uma pausa?' });
async function leaveWith(page, action) {
  await phone(page).getByRole('button', { name: 'Sair da lição', exact: true }).click();
  await leaveDialog(page).getByRole('button', { name: action, exact: true }).click();
  await leaveDialog(page).waitFor({ state: 'hidden' });
  await page.waitForFunction(() => new URLSearchParams(location.search).get('scene') === 'languages' && document.querySelector('#phone .chapter-card'));
}

test('Hoje, Idiomas, unidade e Revisar share one working navigation with the right current destination', async () => {
  const { context, page, errors } = await open({ scene: 'dashboard' });
  try {
    for (const [scene, label] of Object.entries(HUBS)) {
      await go(page, scene);
      assert.equal(sceneParam(page), scene);
      assert.equal(await phone(page).locator(SCREENS[scene]).count(), 1, scene);
      assert.equal(await nav(page).isVisible(), true, scene);
      assert.equal(await page.locator('#phone nav').count(), 1, `${scene}: uma só navegação`);
      assert.deepEqual(await nav(page).getByRole('button').evaluateAll(bs => bs.map(b => b.textContent.trim())), ['Hoje', 'Idiomas', 'Revisar']);
      assert.deepEqual(await current(page), [label], scene);
      const content = await phone(page).textContent();
      for (const stale of [/Baralhos/, /Perfil/, /\bAna\b/, /undefined/, /Android/]) assert.doesNotMatch(content, stale, `${scene}: ${stale}`);
    }
    // Revisar sem etapas concluídas: escopo claro, pratica a Lição 1.
    assert.match(await phone(page).locator('.review-scope').textContent(), /ainda não concluiu etapas.*Lição 1.*não conta/);
    assert.equal(await text(phone(page).locator('.review-body > .primary')), 'Praticar Lição 1');
    // Hoje: saudação genérica e saldo apenas demonstrativo.
    await go(page, 'dashboard');
    assert.match(await phone(page).locator('.time-row').textContent(), /Saldo demonstrativo/);
    assert.match(await phone(page).locator('.today-screen').textContent(), /Valor fictício.*não monitora apps nem libera tempo real/);

    for (const [name, scene] of [['Idiomas', 'languages'], ['Revisar', 'review'], ['Hoje', 'dashboard']]) {
      await navButton(page, name).click();
      await phone(page).locator(SCREENS[scene]).waitFor();
      assert.equal(sceneParam(page), scene);
      assert.deepEqual(await current(page), [name]);
      await activeIs(page, '#phone .scene [data-screen-title]');
    }
    // A unidade pertence a Idiomas; o botão Idiomas volta ao hub.
    await navButton(page, 'Idiomas').click();
    await phone(page).locator('.course-heading [data-open="unit"]').click();
    assert.equal(sceneParam(page), 'unit');
    assert.deepEqual(await current(page), ['Idiomas']);
    await activeIs(page, '.unit-hero [data-screen-title]');
    await navButton(page, 'Idiomas').click();
    await phone(page).locator('.languages-screen').waitFor();

    // Pausa, boas-vindas e atividade escondem a navegação.
    await go(page, 'restriction');
    assert.equal(await nav(page).isHidden(), true, 'pausa');
    await page.goto(`${BASE}?variant=A&embed=1`);
    await settle(page, '#phone .welcome-a');
    assert.equal(await nav(page).isHidden(), true, 'boas-vindas');
    await go(page, 'languages');
    { await phone(page).locator('.chapter-card [data-begin]').click(); await completeTeaching(page); }
    await position(page);
    assert.equal(await nav(page).isHidden(), true, 'atividade');
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

test('Hoje opens the next real step directly and offers to resume without losing the attempt', async () => {
  const { context, page, errors } = await open({ scene: 'dashboard' });
  try {
    assert.match(await phone(page).locator('.course-strip').textContent(), /INGLÊS · A1.*0 de 5 etapas/);
    assert.equal(await text(cta(page)), 'Começar a Lição 1');
    { await cta(page).click(); await completeTeaching(page); }
    assert.deepEqual(await position(page), { activity: 1, answered: 0, feedback: false });
    assert.match(await phone(page).locator('.lesson-context').textContent(), /Inglês · A1.*Lição 1/);
    const items = UNITS.en.A1.steps[0].items;
    await answer(page, items[0], true); await next(page);
    await leaveWith(page, 'Salvar e sair');

    await navButton(page, 'Hoje').click();
    assert.equal(await text(cta(page)), 'Retomar Lição 1');
    assert.match(await phone(page).locator('.next').textContent(), /Em andamento: atividade 2 de 5, com 1 resposta conferida\./);
    await reload(page);
    assert.equal(await text(cta(page)), 'Retomar Lição 1');
    { await cta(page).click(); await completeTeaching(page); }
    assert.deepEqual(await position(page), { activity: 2, answered: 1, feedback: false });
    for (let i = 1; i < 5; i++) { await answer(page, items[i], i < 4); await next(page); }
    await phone(page).locator('.study-result').waitFor();
    assert.equal(await outcome(page), 'advanced');
    assert.equal(await nav(page).isHidden(), true, 'resultado');

    await go(page, 'dashboard');
    assert.match(await phone(page).locator('.course-strip').textContent(), /1 de 5 etapas/);
    assert.equal(await text(cta(page)), 'Continuar com a Lição 2');
    { await cta(page).click(); await completeTeaching(page); }
    assert.match(await phone(page).locator('.lesson-context').textContent(), /Lição 2/);
    assert.equal(await phone(page).locator('.context-caption').textContent(), UNITS.en.A1.steps[1].items[0].context);
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

test('the chosen language and level follow Hoje, Idiomas and Revisar, survive reload, and an activity reload keeps its attempt', async () => {
  const { context, page, errors } = await open({ init: [[seedOnce, { [`${PROGRESS}:es:A2`]: progressRecord('es', 'A2', 2) }]] });
  try {
    await chooseCourse(page, 'es', 'A2');
    await activeIs(page, '[data-level="A2"]');
    assert.deepEqual(JSON.parse(await stored(page, SELECTION)), { v: 1, language: 'es', level: 'A2' });
    await navButton(page, 'Revisar').click();
    assert.match(await phone(page).locator('.review-hero').textContent(), /Espanhol · A2 · 2 de 5 etapas concluídas/);
    assert.equal(await text(phone(page).locator('.review-body > .primary')), 'Praticar Lição 2');
    assert.equal(await phone(page).getByRole('button', { name: 'Praticar Lição 1', exact: true }).count(), 1);
    await navButton(page, 'Hoje').click();
    assert.match(await phone(page).locator('.course-strip').textContent(), /ESPANHOL · A2.*2 de 5 etapas/);

    await reload(page);
    assert.equal(sceneParam(page), 'dashboard');
    assert.match(await phone(page).locator('.course-strip').textContent(), /ESPANHOL · A2.*2 de 5 etapas/);
    assert.equal(await text(cta(page)), 'Continuar com a Lição 3');
    await navButton(page, 'Idiomas').click();
    assert.match(await phone(page).locator('.course-current').textContent(), /Espanhol/);
    assert.equal(await phone(page).locator('[data-level="A2"]').getAttribute('aria-pressed'), 'true');

    await navButton(page, 'Hoje').click();
    { await cta(page).click(); await completeTeaching(page); }
    assert.match(await phone(page).locator('.lesson-context').textContent(), /Espanhol · A2.*Lição 3/);
    await answer(page, UNITS.es.A2.steps[2].items[0], true);
    // Uma seleção diferente gravada fora da página não vence a tentativa ao recarregar a atividade.
    await page.evaluate(k => localStorage.setItem(k, JSON.stringify({ v: 1, language: 'en', level: 'B2' })), SELECTION);
    await reload(page);
    assert.deepEqual(await position(page), { activity: 1, answered: 1, feedback: true });
    assert.match(await phone(page).locator('.lesson-context').textContent(), /Espanhol · A2.*Lição 3/);
    // Seleção inválida (curso não habilitado nesta prévia) é descartada: o hub abre no curso da última tentativa e regrava uma seleção válida.
    // (O alemão passou a ser curso real na etapa 4/4; o código inexistente zz representa o curso não habilitado.)
    await page.evaluate(k => localStorage.setItem(k, JSON.stringify({ v: 1, language: 'zz', level: 'A1' })), SELECTION);
    await go(page, 'review');
    assert.match(await phone(page).locator('.review-hero').textContent(), /Espanhol · A2/);
    assert.deepEqual(JSON.parse(await stored(page, SELECTION)), { v: 1, language: 'es', level: 'A2' });
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

test('navigation and course choice keep working when storage is blocked', async () => {
  const block = () => { try { Object.defineProperty(window, 'localStorage', { configurable: true, get() { throw new DOMException('Storage blocked', 'SecurityError'); } }); } catch {} };
  const { context, page, errors } = await open({ init: [[block]] });
  try {
    await chooseCourse(page, 'es', 'B1');
    await navButton(page, 'Hoje').click();
    assert.match(await phone(page).locator('.course-strip').textContent(), /ESPANHOL · B1/);
    await navButton(page, 'Revisar').click();
    assert.match(await phone(page).locator('.review-hero').textContent(), /Espanhol · B1/);
    await navButton(page, 'Idiomas').click();
    assert.equal(await phone(page).locator('[data-level="B1"]').getAttribute('aria-pressed'), 'true');
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

test('Revisar practises a completed step without advancing the trail or touching the saved lesson', async () => {
  const { context, page, errors } = await open({ scene: 'review', init: [[seedOnce, { [`${PROGRESS}:en:A1`]: progressRecord('en', 'A1', 3) }]] });
  try {
    assert.match(await phone(page).locator('.review-scope').textContent(), /não muda o progresso da trilha/);
    assert.equal(await text(phone(page).locator('.review-body > .primary')), 'Praticar Lição 3');
    for (const name of ['Praticar Lição 1', 'Praticar Lição 2'])
      assert.equal(await phone(page).getByRole('button', { name, exact: true }).count(), 1, name);

    await navButton(page, 'Hoje').click();
    assert.equal(await text(cta(page)), 'Continuar com a Lição 4');
    { await cta(page).click(); await completeTeaching(page); }
    await answer(page, UNITS.en.A1.steps[3].items[0], true); await next(page);
    await leaveWith(page, 'Salvar e sair');

    await navButton(page, 'Revisar').click();
    { await phone(page).getByRole('button', { name: 'Praticar Lição 1', exact: true }).click(); await completeTeaching(page); }
    assert.equal(await page.locator('#attempt-dialog').evaluate(d => d.open), false, 'outra origem: sem pergunta');
    assert.match(await phone(page).locator('.lesson-context').textContent(), /Revisão · Lição 1/);
    await playStep(page, 'en', 'A1', 0, 5);
    assert.equal(await outcome(page), 'passed');
    assert.match(await phone(page).locator('.result-status').textContent(), /progresso da trilha não muda/);
    assert.deepEqual(JSON.parse(await stored(page, `${PROGRESS}:en:A1`)).passed, UNITS.en.A1.steps.slice(0, 3).map(s => s.id));

    await go(page, 'dashboard');
    assert.equal(await text(cta(page)), 'Retomar Lição 4');
    assert.match(await phone(page).locator('.next').textContent(), /atividade 2 de 5, com 1 resposta conferida/);
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

test('keyboard reaches the navigation, focus lands on the new screen, and the study dialog keeps keys inside', async () => {
  const listen = () => { window.__closeMessages = 0; addEventListener('message', e => { if (e.data === 'acclivitas-preview-close') window.__closeMessages++; }); };
  const { context, page, errors } = await open({ init: [[listen]] });
  try {
    await navButton(page, 'Hoje').focus();
    await page.keyboard.press('Enter');
    await activeIs(page, '#today-title');
    assert.equal(sceneParam(page), 'dashboard');
    assert.deepEqual(await current(page), ['Hoje']);
    await page.keyboard.press('Tab');
    await activeIs(page, '.next .primary');

    await navButton(page, 'Revisar').focus();
    await page.keyboard.press('Space');
    await activeIs(page, '#review-title');
    await page.keyboard.press('Tab');
    await activeIs(page, '.review-body > .primary');
    await page.keyboard.press('Enter');
    assert.deepEqual(await position(page), { activity: 1, answered: 0, feedback: false });
    assert.equal(await nav(page).isHidden(), true);

    await phone(page).locator('[data-leave-study]').focus();
    await page.keyboard.press('Enter');
    await leaveDialog(page).waitFor();
    await page.keyboard.press('Escape');
    await leaveDialog(page).waitFor({ state: 'hidden' });
    await activeIs(page, '[data-leave-study]');
    assert.equal(sceneParam(page), 'study');
    assert.equal(await nav(page).isHidden(), true);
    assert.equal(await page.evaluate(() => window.__closeMessages), 0);

    await page.keyboard.press('Enter');
    await leaveDialog(page).waitFor();
    await page.keyboard.press('Tab');
    await page.keyboard.press('Enter');
    await leaveDialog(page).waitFor({ state: 'hidden' });
    await activeIs(page, '[data-resume]');
    assert.deepEqual(await current(page), ['Idiomas']);
    assert.equal(await page.evaluate(() => window.__closeMessages), 0);
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

for (const viewport of [{ width: 390, height: 844 }, { width: 320, height: 568 }]) {
  test(`the navigation stays visible at ${viewport.width}x${viewport.height} and never covers screen controls`, async () => {
    const { context, page, errors } = await open({ ...viewport, scene: 'dashboard', init: [[seedOnce, { [`${PROGRESS}:en:A1`]: progressRecord('en', 'A1', 2) }]] });
    try {
      for (const scene of Object.keys(HUBS)) {
        await go(page, scene);
        const report = await page.evaluate(() => {
          const navBox = document.getElementById('app-nav').getBoundingClientRect(), scene = document.getElementById('scene');
          const covered = [];
          for (const el of scene.querySelectorAll('button, a[href], input')) {
            if (!el.getClientRects().length) continue;
            el.scrollIntoView({ block: 'end' });
            const r = el.getBoundingClientRect(), hit = document.elementFromPoint(r.left + r.width / 2, r.top + r.height / 2);
            if (r.bottom > navBox.top + 0.5 || !hit || !el.contains(hit)) covered.push(`${el.textContent.trim().slice(0, 30)}: ${Math.round(r.bottom)} > ${Math.round(navBox.top)}`);
          }
          return {
            nav: { top: navBox.top, bottom: navBox.bottom, left: navBox.left, right: navBox.right },
            sceneBottom: scene.getBoundingClientRect().bottom,
            buttons: [...document.querySelectorAll('#app-nav button')].map(b => { const r = b.getBoundingClientRect(); return [r.width, r.height]; }),
            covered, overflow: document.documentElement.scrollWidth > innerWidth + 1,
          };
        });
        assert.ok(report.nav.bottom <= viewport.height + 1 && report.nav.top >= viewport.height - 100, `${scene} nav: ${JSON.stringify(report.nav)}`);
        assert.ok(report.nav.left >= 0 && report.nav.right <= viewport.width + 1, `${scene} nav horizontal`);
        assert.ok(report.sceneBottom <= report.nav.top + 1, `${scene}: área rolável termina acima da navegação`);
        for (const [w, h] of report.buttons) assert.ok(w >= 44 && h >= 44, `${scene} alvo ${w}x${h}`);
        assert.deepEqual(report.covered, [], scene);
        assert.equal(report.overflow, false, scene);
      }
      assert.deepEqual(errors, []);
    } finally { await context.close(); }
  });
}

test('Spanish activities show a short format hint and English keeps its authored hint; never "undefined"', async () => {
  const kinds = new Set();
  for (const level of Object.keys(UNITS.es)) for (const step of UNITS.es[level].steps) for (const item of step.items) kinds.add(item.kind);
  assert.deepEqual([...kinds].filter(kind => !['CHOICE', 'LISTEN', 'GAP', 'TEXT', 'SPEAK'].includes(kind)), [], 'todo formato espanhol tem pista');
  const { context, page, errors } = await open();
  try {
    await chooseCourse(page, 'es');
    { await phone(page).locator('.chapter-card [data-begin]').click(); await completeTeaching(page); }
    const items = UNITS.es.A1.steps[0].items;
    for (let i = 0; i < 5; i++) {
      const help = phone(page).getByRole('button', { name: 'Precisa de uma pista?', exact: true });
      assert.equal(await help.getAttribute('aria-expanded'), 'false');
      await help.click();
      assert.equal(await help.getAttribute('aria-expanded'), 'true');
      const hint = await text(phone(page).locator('#exercise-help'));
      assert.ok(hint.length >= 20 && hint.length <= 140 && !/undefined|null/.test(hint), `${items[i].kind}: ${hint}`);
      assert.doesNotMatch(await phone(page).textContent(), /undefined/);
      await answer(page, items[i], true); await next(page);
    }
    await phone(page).locator('.study-result').waitFor();

    await go(page, 'languages');
    await chooseCourse(page, 'en');
    { await phone(page).locator('.chapter-card [data-begin]').click(); await completeTeaching(page); }
    await phone(page).getByRole('button', { name: 'Precisa de uma pista?', exact: true }).click();
    assert.equal(await text(phone(page).locator('#exercise-help')), UNITS.en.A1.steps[0].items[0].helpPt.trim());
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});
