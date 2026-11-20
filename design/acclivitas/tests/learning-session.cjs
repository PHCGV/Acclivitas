// Retomada da lição na prévia de idiomas (welcome-motion-prototype.html).
// Run with Node and Playwright available through NODE_PATH (see README.md):
//   node --test tests/learning-session.cjs
// Cada teste usa um contexto novo do navegador: o armazenamento local começa vazio e nada é gravado no repositório.
const { test, before, after } = require('node:test');
const assert = require('node:assert/strict');
const { completeTeaching } = require('./pedagogy-test-helpers.cjs');
const { chromium } = require('playwright');
const { pathToFileURL } = require('node:url');
const path = require('node:path');

const BASE = pathToFileURL(path.resolve(__dirname, '../previews/welcome-motion-prototype.html')).href;
const PREFIX = 'acclivitas.preview.lessonAttempt.v1';
const EN_A1 = ['Maya', 'Leo', "I'm", 'guide', 'Hello. My name is Maya. Nice to meet you.'];
const LOAD_TIMEOUT = 30000;
let browser;
before(async () => { browser = await chromium.launch({ headless: true }); });
after(async () => { await browser?.close(); });

async function open({ width = 390, height = 844, scene = 'languages', embed = true, init = [] } = {}) {
  const context = await browser.newContext({ viewport: { width, height }, reducedMotion: 'reduce' });
  for (const [script, arg] of init) await context.addInitScript(script, arg);
  const page = await context.newPage();
  // Interações têm 5 s; carregar a página (incluindo a primeira, com o navegador ainda frio) tem orçamento próprio.
  page.setDefaultTimeout(5000);
  page.setDefaultNavigationTimeout(LOAD_TIMEOUT);
  const errors = [];
  page.on('pageerror', error => errors.push(error.message));
  await page.goto(`${BASE}?variant=A&scene=${scene}${embed ? '&embed=1' : ''}`);
  await settle(page);
  return { context, page, errors };
}
// Espera determinística de carga: tela renderizada, fontes prontas e dois quadros pintados (layout estável).
async function settle(page) {
  await page.locator('#phone .scene > section').first().waitFor({ timeout: LOAD_TIMEOUT });
  await page.waitForFunction(() => document.fonts.ready.then(() => new Promise(done => requestAnimationFrame(() => requestAnimationFrame(() => done(true))))), null, { timeout: LOAD_TIMEOUT });
}
async function reload(page) {
  await page.reload();
  await settle(page);
}
const phone = page => page.locator('#phone');
const startLesson = async page => { await phone(page).locator('.chapter-card [data-begin]').click(); await completeTeaching(page); };
async function position(page) {
  await completeTeaching(page);
  await phone(page).locator('.lesson-screen').waitFor();
  return page.evaluate(() => ({
    activity: Number(document.querySelector('.question-count').firstChild.textContent),
    answered: Number(document.querySelector('.lesson-progress').getAttribute('aria-valuenow')),
    feedback: Boolean(document.querySelector('.answer-panel')),
  }));
}
const choose = (page, index) => phone(page).locator(`[data-study-answer="${index}"]`).click();
const confirm = page => phone(page).locator('[data-confirm-study]').click();
const next = page => phone(page).locator('[data-next-exercise]').click();
async function answerCorrectly(page, index, lesson = EN_A1) {
  const options = phone(page).locator('[data-study-answer]');
  if (await options.count()) {
    const texts = await options.evaluateAll(buttons => buttons.map(b => b.querySelector('span[lang]').textContent));
    await choose(page, texts.indexOf(lesson[index]));
  } else {
    await phone(page).locator('#study-text').fill(lesson[index]);
  }
  await confirm(page);
  await phone(page).locator('.answer-panel').waitFor();
}
const leaveDialog = page => page.getByRole('dialog', { name: 'Quer fazer uma pausa?' });
const resumeDialog = page => page.getByRole('dialog', { name: 'Você tem uma lição em andamento.' });
const activeIs = (page, selector) => page.waitForFunction(sel => document.activeElement?.matches(sel), selector);
const activeName = page => page.evaluate(() => document.activeElement?.textContent.trim());
const storedKeys = page => page.evaluate(prefix => Object.keys(localStorage).filter(key => key.startsWith(prefix)), PREFIX);
// Troca de curso pelo catálogo (substitui os antigos botões fixos EN/ES); o nível, quando pedido, é escolhido em Idiomas.
async function chooseCourse(page, lang, level) {
  await phone(page).locator('[data-open-catalog]').click();
  await phone(page).locator(`[data-catalog-course="${lang}"]`).click();
  await phone(page).locator('.languages-screen').waitFor();
  if (level) await phone(page).locator(`[data-level="${level}"]`).click();
}
async function leaveWith(page, action) {
  await phone(page).getByRole('button', { name: 'Sair da lição', exact: true }).click();
  await leaveDialog(page).waitFor();
  await leaveDialog(page).getByRole('button', { name: action, exact: true }).click();
  await leaveDialog(page).waitFor({ state: 'hidden' });
  // O evento "close" do <dialog> é assíncrono: esperar o resultado real da escolha antes de seguir (ou recarregar).
  if (action === 'Continuar estudando') await activeIs(page, '[data-leave-study]');
  else await page.waitForFunction(() => new URLSearchParams(location.search).get('scene') === 'languages' && document.querySelector('#phone .chapter-card'));
}

test('X opens a modal choice; continuing keeps the selection and saving offers to resume', async () => {
  const { context, page, errors } = await open();
  try {
    await startLesson(page);
    await answerCorrectly(page, 0);
    await next(page);
    await choose(page, 2);
    assert.deepEqual(await position(page), { activity: 2, answered: 1, feedback: false });

    await phone(page).getByRole('button', { name: 'Sair da lição', exact: true }).click();
    const dialog = leaveDialog(page);
    await dialog.waitFor();
    assert.equal(await dialog.evaluate(el => el.matches(':modal')), true);
    for (const name of ['Continuar estudando', 'Salvar e sair', 'Descartar tentativa'])
      assert.equal(await dialog.getByRole('button', { name, exact: true }).count(), 1, name);
    assert.equal(await activeName(page), 'Continuar estudando');
    await dialog.getByRole('button', { name: 'Continuar estudando', exact: true }).click();
    await dialog.waitFor({ state: 'hidden' });
    await activeIs(page, '[data-leave-study]');
    assert.deepEqual(await position(page), { activity: 2, answered: 1, feedback: false });
    assert.equal(await phone(page).locator('[data-study-answer="2"]').getAttribute('aria-pressed'), 'true');

    await leaveWith(page, 'Salvar e sair');
    const card = phone(page).locator('.resume-card');
    await card.waitFor();
    assert.match(await card.textContent(), /Atividade 2 de 5, com 1 resposta conferida\./);
    await activeIs(page, '[data-resume]');
    await card.getByRole('button', { name: 'Retomar lição', exact: true }).click();
    assert.deepEqual(await position(page), { activity: 2, answered: 1, feedback: false });
    assert.equal(await phone(page).locator('[data-study-answer="2"]').getAttribute('aria-pressed'), 'true');
    assert.equal(await phone(page).locator('[data-confirm-study]').isEnabled(), true);
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

test('typed drafts and current feedback survive reloads without counting an answer twice', async () => {
  const { context, page, errors } = await open();
  try {
    await startLesson(page);
    await answerCorrectly(page, 0); await next(page);
    await answerCorrectly(page, 1); await next(page);
    await phone(page).locator('#study-text').fill("I'm");

    // Recarregar durante o estudo (scene=study) restaura a lição diretamente, com o rascunho.
    await reload(page);
    assert.deepEqual(await position(page), { activity: 3, answered: 2, feedback: false });
    assert.equal(await phone(page).locator('#study-text').inputValue(), "I'm");

    // Depois de "Salvar e sair" a página fica em Idiomas; recarregar ali mostra o convite para retomar.
    await leaveWith(page, 'Salvar e sair');
    await reload(page);
    assert.equal(new URL(page.url()).searchParams.get('scene'), 'languages');
    assert.match(await phone(page).locator('.resume-card').textContent(), /Atividade 3 de 5, com 2 respostas conferidas\./);
    await phone(page).locator('.resume-card [data-resume]').click();
    assert.deepEqual(await position(page), { activity: 3, answered: 2, feedback: false });
    assert.equal(await phone(page).locator('#study-text').inputValue(), "I'm");
    await confirm(page);
    assert.deepEqual(await position(page), { activity: 3, answered: 3, feedback: true });

    // Feedback aberto sobrevive a recarga no estudo e a salvar/recarregar/retomar, sem nova contagem.
    await reload(page);
    assert.deepEqual(await position(page), { activity: 3, answered: 3, feedback: true });
    await leaveWith(page, 'Salvar e sair');
    await reload(page);
    await phone(page).locator('.resume-card [data-resume]').click();
    assert.deepEqual(await position(page), { activity: 3, answered: 3, feedback: true });
    await activeIs(page, '.answer-panel');
    assert.equal(await phone(page).locator('.answer-panel').getAttribute('aria-label'), 'Resposta correta');
    assert.equal(await phone(page).locator('#study-text').isDisabled(), true);
    assert.equal(await phone(page).locator('[data-confirm-study]').count(), 0);

    await next(page);
    await answerCorrectly(page, 3); await next(page);
    await answerCorrectly(page, 4); await next(page);
    await phone(page).locator('.study-result').waitFor();
    assert.match(await phone(page).locator('.result-score strong').textContent(), /^5\s*\/\s*5$/);
    assert.equal(await phone(page).locator('.session-review details').count(), 5);
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

test('attempts are isolated by language, level and session origin', async () => {
  const { context, page, errors } = await open();
  try {
    await startLesson(page);
    await answerCorrectly(page, 0); await next(page);
    await leaveWith(page, 'Salvar e sair');
    await phone(page).locator('.resume-card').waitFor();

    await phone(page).locator('[data-level="A2"]').click();
    assert.equal(await phone(page).locator('.resume-card').count(), 0);
    // Cada curso lembra o próprio nível: o espanhol é escolhido explicitamente em A2.
    await chooseCourse(page, 'es', 'A2');
    assert.equal(await phone(page).locator('.resume-card').count(), 0);
    await startLesson(page);
    assert.equal(await resumeDialog(page).count(), 0);
    assert.deepEqual(await position(page), { activity: 1, answered: 0, feedback: false });
    assert.match(await phone(page).locator('.lesson-context').textContent(), /Espanhol · A2/);
    await choose(page, 0); await confirm(page);
    await leaveWith(page, 'Salvar e sair');
    assert.match(await phone(page).locator('.resume-card').textContent(), /Atividade 1 de 5, com 1 resposta conferida\./);

    await chooseCourse(page, 'en', 'A1');
    assert.match(await phone(page).locator('.resume-card').textContent(), /Atividade 2 de 5, com 1 resposta conferida\./);

    // A revisão é outra origem: começa limpa e não substitui a lição guardada.
    { await phone(page).locator('.review-banner[data-review]').click(); await completeTeaching(page); }
    assert.deepEqual(await position(page), { activity: 1, answered: 0, feedback: false });
    assert.match(await phone(page).locator('.lesson-context').textContent(), /Revisão/);
    await leaveWith(page, 'Descartar tentativa');
    await phone(page).locator('.resume-card [data-resume]').click();
    assert.deepEqual(await position(page), { activity: 2, answered: 1, feedback: false });
    assert.match(await phone(page).locator('.lesson-context').textContent(), /Inglês · A1.*Lição 1/); // rótulo fictício "Uma conversa começa" substituído pela etapa real
    assert.equal((await storedKeys(page)).filter(key => key.endsWith(':path')).length, 2);
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

test('starting again asks explicitly; discarded and completed attempts do not come back', async () => {
  const { context, page, errors } = await open();
  try {
    await startLesson(page);
    await answerCorrectly(page, 0); await next(page);
    await leaveWith(page, 'Salvar e sair');

    const begin = phone(page).locator('.chapter-card [data-begin]');
    { await begin.click(); await completeTeaching(page); }
    const dialog = resumeDialog(page);
    await dialog.waitFor();
    for (const name of ['Retomar de onde parei', 'Descartar e recomeçar', 'Agora não'])
      assert.equal(await dialog.getByRole('button', { name, exact: true }).count(), 1, name);
    assert.equal(await activeName(page), 'Retomar de onde parei');
    await page.keyboard.press('Escape');
    await dialog.waitFor({ state: 'hidden' });
    await activeIs(page, '.chapter-card [data-begin]');
    assert.equal(await phone(page).locator('.resume-card').count(), 1);

    { await begin.click(); await completeTeaching(page); }
    await dialog.getByRole('button', { name: 'Descartar e recomeçar', exact: true }).click();
    assert.deepEqual(await position(page), { activity: 1, answered: 0, feedback: false });
    await leaveWith(page, 'Descartar tentativa');
    await activeIs(page, '.chapter-card [data-begin]');
    assert.equal(await phone(page).locator('.resume-card').count(), 0);
    assert.deepEqual(await storedKeys(page), []);
    await page.reload();
    assert.equal(await phone(page).locator('.resume-card').count(), 0);

    await startLesson(page);
    assert.equal(await dialog.isVisible(), false);
    for (let i = 0; i < 5; i++) { await answerCorrectly(page, i); await next(page); }
    await phone(page).locator('.study-result').waitFor();
    assert.deepEqual(await storedKeys(page), []);
    await phone(page).locator('.study-result [data-open="languages"]').click();
    assert.equal(await phone(page).locator('.resume-card').count(), 0);
    await startLesson(page);
    assert.equal(await dialog.isVisible(), false);
    assert.deepEqual(await position(page), { activity: 1, answered: 0, feedback: false });
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

const seedOnce = seeds => {
  if (sessionStorage.getItem('seeded')) return;
  sessionStorage.setItem('seeded', '1');
  for (const [key, value] of Object.entries(seeds)) localStorage.setItem(key, value);
};

test('invalid or incompatible stored attempts are ignored and removed', async () => {
  const seeds = {
    [`${PREFIX}:en:A1:path`]: 'not json{',
    [`${PREFIX}:en:A2:path`]: JSON.stringify({ v: 1, language: 'en', level: 'A2', source: 'trilha', index: 9, selected: -1, typed: '', checked: false, answers: [] }),
    [`${PREFIX}:en:B2:path`]: JSON.stringify({ v: 1, language: 'en', level: 'B2', source: 'trilha', index: 2, selected: -1, typed: '', checked: false, answers: [{ index: 0, answer: 'x' }] }),
    [`${PREFIX}:es:A1:path`]: JSON.stringify({ v: 1, language: 'en', level: 'A1', source: 'trilha', index: 0, selected: 0, typed: '', checked: false, answers: [] }),
    [`${PREFIX}:es:A2:path`]: JSON.stringify({ v: 2, language: 'es', level: 'A2', source: 'trilha', index: 0, selected: 0, typed: '', checked: false, answers: [] }),
    [`${PREFIX}:last`]: '{"language":"xx","level":"A1","source":"trilha"}',
  };
  const { context, page, errors } = await open({ init: [[seedOnce, seeds]] });
  try {
    for (const [lang, level] of [['en', 'A1'], ['en', 'A2'], ['en', 'B2'], ['es', 'A1'], ['es', 'A2']]) {
      await chooseCourse(page, lang, level);
      assert.equal(await phone(page).locator('.resume-card').count(), 0, `${lang} ${level}`);
    }
    assert.deepEqual(await storedKeys(page), [`${PREFIX}:last`]);
    await startLesson(page);
    assert.equal(await resumeDialog(page).isVisible(), false);
    assert.deepEqual(await position(page), { activity: 1, answered: 0, feedback: false });
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

test('restored text is treated as data and correctness is recomputed from the lesson', async () => {
  const hostile = '<img id="pwn" src="x" onerror="window.__pwned=1">';
  const seeds = {
    [`${PREFIX}:en:B1:path`]: JSON.stringify({
      v: 1, language: 'en', level: 'B1', source: 'trilha', index: 3, selected: -1, typed: hostile, checked: false, savedAt: 1,
      answers: [{ index: 0, answer: 'behind the bakery', correct: true }, { index: 1, answer: 'in the school hall', correct: true }, { index: 2, answer: '<b id="bold">x</b>', correct: true }],
    }),
    [`${PREFIX}:last`]: JSON.stringify({ language: 'en', level: 'B1', source: 'trilha' }),
  };
  const { context, page, errors } = await open({ init: [[seedOnce, seeds]] });
  try {
    await phone(page).locator('.resume-card [data-resume]').click();
    assert.deepEqual(await position(page), { activity: 4, answered: 3, feedback: false });
    assert.equal(await phone(page).locator('#study-text').inputValue(), hostile);
    assert.equal(await page.locator('#pwn, #bold').count(), 0);
    await phone(page).locator('#study-text').fill('by local train');
    await confirm(page); await next(page);
    await phone(page).locator('#study-text').fill('We eventually found the dog behind the bakery, where someone had left a bowl of water.');
    await confirm(page); await next(page);
    await phone(page).locator('.study-result').waitFor();
    assert.match(await phone(page).locator('.result-score strong').textContent(), /^3\s*\/\s*5$/);
    assert.equal(await page.evaluate(() => window.__pwned), undefined);
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

for (const [label, script, probe] of [
  ['unavailable', () => { try { Object.defineProperty(window, 'localStorage', { configurable: true, get() { throw new DOMException('Storage blocked', 'SecurityError'); } }); } catch {} },
    () => { try { window.localStorage; return false; } catch { return true; } }],
  ['full', () => { Storage.prototype.setItem = function () { throw new DOMException('Quota exceeded', 'QuotaExceededError'); }; },
    () => { try { localStorage.setItem('probe', '1'); return false; } catch { return true; } }],
]) {
  test(`study keeps working and resumes within the page when storage is ${label}`, async () => {
    const { context, page, errors } = await open({ init: [[script]] });
    try {
      assert.equal(await page.evaluate(probe), true, 'storage failure simulated');
      await startLesson(page);
      await answerCorrectly(page, 0); await next(page);
      await choose(page, 1);
      await leaveWith(page, 'Salvar e sair');
      const card = phone(page).locator('.resume-card');
      await card.waitFor();
      assert.match(await card.textContent(), /Guardada até você fechar esta página\./);
      await card.locator('[data-resume]').click();
      assert.deepEqual(await position(page), { activity: 2, answered: 1, feedback: false });
      assert.equal(await phone(page).locator('[data-study-answer="1"]').getAttribute('aria-pressed'), 'true');
      await leaveWith(page, 'Descartar tentativa');
      assert.equal(await phone(page).locator('.resume-card').count(), 0);
      assert.deepEqual(errors, []);
    } finally { await context.close(); }
  });
}

test('the dialog is keyboard operable and keys do not leak to the preview while it is open', async () => {
  const listen = () => { window.__closeMessages = 0; addEventListener('message', e => { if (e.data === 'acclivitas-preview-close') window.__closeMessages++; }); };
  const { context, page, errors } = await open({ init: [[listen]] });
  try {
    await startLesson(page);
    await phone(page).locator('#study-text').waitFor({ state: 'detached' });
    await choose(page, 3);
    const leave = phone(page).locator('[data-leave-study]');
    await leave.focus();
    await page.keyboard.press('Enter');
    await leaveDialog(page).waitFor();
    assert.equal(await activeName(page), 'Continuar estudando');
    await page.keyboard.press('Tab');
    assert.equal(await activeName(page), 'Salvar e sair');
    await page.keyboard.press('Tab');
    assert.equal(await activeName(page), 'Descartar tentativa');
    await page.keyboard.press('Shift+Tab');
    assert.equal(await activeName(page), 'Salvar e sair');

    await page.keyboard.press('Escape');
    await leaveDialog(page).waitFor({ state: 'hidden' });
    await activeIs(page, '[data-leave-study]');
    assert.deepEqual(await position(page), { activity: 1, answered: 0, feedback: false });
    assert.equal(await phone(page).locator('[data-study-answer="3"]').getAttribute('aria-pressed'), 'true');
    // Controle positivo: sem diálogo, Escape continua fechando a prévia incorporada.
    await page.keyboard.press('Escape');
    await page.waitForFunction(() => window.__closeMessages === 1);

    await page.keyboard.press('Enter');
    await leaveDialog(page).waitFor();
    await page.keyboard.press('Tab');
    await page.keyboard.press('Enter');
    await leaveDialog(page).waitFor({ state: 'hidden' });
    await activeIs(page, '[data-resume]');
    assert.equal(await page.evaluate(() => window.__closeMessages), 1);
    await page.keyboard.press('Enter');
    assert.deepEqual(await position(page), { activity: 1, answered: 0, feedback: false });
    assert.equal(await phone(page).locator('[data-study-answer="3"]').getAttribute('aria-pressed'), 'true');
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

for (const viewport of [{ width: 390, height: 844 }, { width: 320, height: 568 }]) {
  test(`dialog, resume card and lesson fit a ${viewport.width}x${viewport.height} viewport`, async () => {
    const { context, page, errors } = await open(viewport);
    try {
      const fits = async (locator, name) => {
        const box = await locator.boundingBox();
        assert.ok(box, name);
        assert.ok(box.x >= 0 && box.x + box.width <= viewport.width + 1, `${name} horizontal: ${JSON.stringify(box)}`);
        assert.ok(box.y >= 0 && box.y + box.height <= viewport.height + 1, `${name} vertical: ${JSON.stringify(box)}`);
        assert.ok(box.height >= 44, `${name} height: ${box.height}`);
      };
      const noOverflow = () => page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1);
      await startLesson(page);
      await answerCorrectly(page, 0); await next(page);
      await phone(page).getByRole('button', { name: 'Sair da lição', exact: true }).click();
      await leaveDialog(page).waitFor();
      for (const name of ['Continuar estudando', 'Salvar e sair', 'Descartar tentativa'])
        await fits(leaveDialog(page).getByRole('button', { name, exact: true }), name);
      assert.ok(await noOverflow());
      await leaveDialog(page).getByRole('button', { name: 'Salvar e sair', exact: true }).click();

      const card = phone(page).locator('.resume-card');
      await card.waitFor();
      await card.scrollIntoViewIfNeeded();
      await fits(card.locator('[data-resume]'), 'Retomar lição');
      assert.ok(await card.evaluate(el => el.scrollWidth <= el.clientWidth + 1));
      assert.ok(await noOverflow());

      { await phone(page).locator('.chapter-card [data-begin]').click(); await completeTeaching(page); }
      await resumeDialog(page).waitFor();
      for (const name of ['Retomar de onde parei', 'Descartar e recomeçar', 'Agora não'])
        await fits(resumeDialog(page).getByRole('button', { name, exact: true }), name);
      await resumeDialog(page).getByRole('button', { name: 'Retomar de onde parei', exact: true }).click();
      assert.deepEqual(await position(page), { activity: 2, answered: 1, feedback: false });
      await choose(page, 0);
      await fits(phone(page).locator('[data-confirm-study]'), 'Conferir resposta');
      assert.ok(await noOverflow());
      assert.deepEqual(errors, []);
    } finally { await context.close(); }
  });
}
