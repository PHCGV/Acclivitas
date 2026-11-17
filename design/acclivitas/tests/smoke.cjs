// Run with Node and Playwright available through NODE_PATH (see README.md).
const { test, before, after } = require('node:test');
const assert = require('node:assert/strict');
const { chromium } = require('playwright');
const { pathToFileURL } = require('node:url');
const path = require('node:path');
let browser;
before(async () => { browser = await chromium.launch({ headless: true }); });
after(async () => { await browser?.close(); });
const url = pathToFileURL(path.resolve(__dirname, '../index.html')).href;
async function open(viewport = { width: 1440, height: 1100 }) {
  const page = await browser.newPage({ viewport, locale: 'pt-BR' });
  page.setDefaultTimeout(5000);
  await page.goto(url);
  await page.locator('#phone .app-content').waitFor();
  return page;
}

test('current product stays local; future navigation is explicitly separated', async () => {
  const page = await open();
  assert.equal(await page.locator('#phone nav').getByRole('button', { name: 'Amigos', exact: true }).count(), 0);
  await page.getByLabel('Versão do produto').selectOption('future');
  await page.locator('#phone nav').getByRole('button', { name: 'Amigos', exact: true }).click();
  await page.locator('#phone').getByText('Conceito futuro', { exact: true }).waitFor();
  await page.getByLabel('Versão do produto').selectOption('current');
  assert.equal(await page.locator('#phone nav').getByRole('button', { name: 'Amigos', exact: true }).count(), 0);
  await page.close();
});

test('the next-lesson action keeps a compact touch target with its arrow icon', async () => {
  const page = await open();
  const action = page.locator('#phone').getByRole('button', { name: /Continuar lição/ });
  const bounds = await action.boundingBox();
  assert.ok(bounds.height >= 48 && bounds.height <= 80, `Button height: ${bounds.height}`);
  await page.close();
});

test('last correction precedes conclusion; focus can grant eligible minutes without returning to a social app', async () => {
  const page = await open();
  await page.getByRole('button', { name: 'Restrição', exact: true }).click();
  await page.getByLabel('Estado da tela').selectOption('focus');
  await page.locator('#phone').getByRole('button', { name: /Continuar trilha/ }).click();
  await page.getByLabel('Estado da tela').selectOption('last');
  await page.locator('#phone').getByText('Última explicação', { exact: true }).waitFor();
  await page.locator('#phone').getByRole('button', { name: 'Concluir sessão', exact: true }).click();
  await page.locator('#phone').getByText('+5 minutos conquistados', { exact: true }).waitFor();
  await page.locator('#phone').getByText(/O foco continua até 18:00/).waitFor();
  assert.equal(await page.locator('#phone').getByRole('button', { name: /Voltar ao Instagram/ }).count(), 0);
  await page.close();
});

test('speech is transcribed and reviewed before confirmation; flashcard results are declared', async () => {
  const page = await open();
  await page.getByRole('button', { name: 'Questão e correção', exact: true }).click();
  await page.getByLabel('Formato da atividade').selectOption('speech');
  assert.equal(await page.locator('#phone').getByRole('button', { name: 'Confirmar resposta', exact: true }).isEnabled(), false);
  await page.locator('#phone').getByRole('button', { name: 'Simular gravação', exact: true }).click();
  await page.locator('#phone').getByRole('region', { name: 'Transcrição reconhecida' }).getByText('I study every day.', { exact: true }).waitFor();
  assert.equal(await page.locator('#phone').getByRole('button', { name: 'Confirmar resposta', exact: true }).isEnabled(), true);
  await page.locator('#phone').getByRole('button', { name: 'Gravar novamente', exact: true }).click();
  assert.equal(await page.locator('#phone').getByRole('button', { name: 'Confirmar resposta', exact: true }).isEnabled(), false);
  await page.getByLabel('Formato da atividade').selectOption('flashcard');
  await page.locator('#phone').getByRole('button', { name: 'Revelar verso', exact: true }).click();
  await page.locator('#phone').getByRole('button', { name: 'Lembrei', exact: true }).click();
  await page.locator('#phone').getByText('Resultado declarado por você', { exact: true }).waitFor();
  await page.close();
});

test('correct and incorrect answers use distinct hand gestures and keep the explanation', async () => {
  const page = await open();
  await page.getByRole('button', { name: 'Questão e correção', exact: true }).click();
  await page.locator('#phone').getByRole('button', { name: 'A I study every day.', exact: true }).click();
  await page.locator('#phone').getByRole('button', { name: 'Confirmar resposta', exact: true }).click();
  await page.locator('#phone').getByRole('img', { name: 'Liva faz joinha' }).waitFor();
  await page.getByLabel('Estado da tela').selectOption('wrong');
  await page.locator('#phone').getByRole('img', { name: 'Liva faz sinal de não com o indicador' }).waitFor();
  await page.locator('#phone').getByText(/Com “I”, o verbo fica na forma/).waitFor();
  await page.getByLabel('Reduzir movimento', { exact: true }).check();
  assert.equal(await page.locator('#phone .feedback-gesture').evaluate(el => getComputedStyle(el).animationName), 'none');
  await page.close();
});

test('Liva changes gesture with the activity and transcription instead of holding one open pose', async () => {
  const page = await open();
  await page.locator('#phone').getByRole('img', { name: 'Liva aponta o próximo passo' }).waitFor();
  await page.locator('#phone').getByRole('button', { name: /Continuar lição/ }).click();
  await page.locator('#phone').getByRole('img', { name: 'Liva pensa junto com você' }).waitFor();
  await page.getByLabel('Formato da atividade').selectOption('listening');
  await page.locator('#phone').getByRole('img', { name: 'Liva presta atenção ao som' }).waitFor();
  assert.equal(await page.locator('#phone .liva-character').evaluate(el => getComputedStyle(el).animationIterationCount), '1');
  await page.getByLabel('Formato da atividade').selectOption('speech');
  await page.locator('#phone').getByRole('img', { name: 'Liva acompanha a fala' }).waitFor();
  await page.locator('#phone').getByRole('button', { name: 'Simular gravação', exact: true }).click();
  await page.locator('#phone').getByRole('img', { name: 'Liva pensa junto com você' }).waitFor();
  await page.getByLabel('Reduzir movimento', { exact: true }).check();
  assert.equal(await page.locator('#phone .liva-character').evaluate(el => getComputedStyle(el).animationName), 'none');
  await page.getByLabel('Reduzir movimento', { exact: true }).uncheck();
  await page.emulateMedia({ reducedMotion: 'reduce' });
  assert.equal(await page.locator('#phone .liva-character').evaluate(el => getComputedStyle(el).animationName), 'none');
  await page.close();
});

test('the expression gallery replays each gesture and remains band-free', async () => {
  const page = await open();
  await page.getByRole('button', { name: 'Ouvir · experimentar gesto', exact: true }).click();
  assert.match(await page.locator('#expression-stage img').getAttribute('src'), /liva-listen-small\.svg$/);
  await page.getByRole('button', { name: 'Concluir · experimentar gesto', exact: true }).click();
  assert.match(await page.locator('#expression-stage img').getAttribute('src'), /liva-celebrate-small\.svg$/);
  assert.equal(await page.getByRole('button', { name: 'Concluir · experimentar gesto', exact: true }).getAttribute('aria-pressed'), 'true');
  await page.close();
});

test('Anki import requires an explicit answer mode before confirmation', async () => {
  const page = await open();
  await page.getByRole('button', { name: 'Prévia Anki', exact: true }).click();
  const importButton=page.locator('#phone').getByRole('button', { name: 'Importar baralho', exact: true });
  assert.equal(await importButton.isEnabled(),false);
  await page.locator('#phone').getByRole('button', { name: /Autoavaliação Revele o verso/ }).click();
  assert.equal(await importButton.isEnabled(),true);
  await importButton.click();
  await page.locator('#phone').getByText('Baralho importado', { exact: true }).waitFor();
  await page.locator('#phone').getByText('Seu conteúdo está disponível offline.', { exact: true }).waitFor();
  await page.close();
});

test('keyboard selection keeps focus on the chosen answer', async () => {
  const page = await open();
  await page.getByRole('button', { name: 'Questão e correção', exact: true }).click();
  const answer=page.locator('#phone').getByRole('button', { name: 'A I study every day.', exact: true });
  await answer.focus();
  await page.keyboard.press('Enter');
  assert.equal(await answer.evaluate(el=>el===document.activeElement),true);
  await page.close();
});

test('a selected typed-answer preview confirms the answer actually displayed', async () => {
  const page = await open();
  await page.getByRole('button', { name: 'Questão e correção', exact: true }).click();
  await page.getByLabel('Formato da atividade').selectOption('typed');
  await page.getByLabel('Estado da tela').selectOption('selected');
  assert.equal(await page.locator('#phone').getByLabel('Sua resposta',{exact:true}).inputValue(),'I study every day.');
  await page.locator('#phone').getByRole('button', { name: 'Confirmar resposta', exact: true }).click();
  await page.locator('#phone').getByRole('img', { name: 'Liva faz joinha' }).waitFor();
  await page.close();
});

test('all eight views render offline and narrow layouts do not overflow', async () => {
  const page = await open({ width: 360, height: 800 });
  const errors = [];
  page.on('pageerror', error => errors.push(error.message));
  await page.context().setOffline(true);
  for (const name of ['Dashboard', 'Login · futuro', 'Trilha', 'Questão e correção', 'Perfil', 'Ranking · futuro', 'Restrição', 'Prévia Anki']) {
    await page.getByRole('button', { name, exact: true }).click();
    assert.ok(await page.locator('#phone h2').count(), name);
    assert.ok(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1), name);
  }
  await page.getByRole('button', { name: 'Dashboard', exact: true }).click();
  await page.getByLabel('Texto ampliado (200%)').check();
  assert.ok(await page.locator('#phone').evaluate(el => el.scrollWidth <= el.clientWidth + 1));
  await page.emulateMedia({ reducedMotion: 'reduce' });
  await page.locator('#phone').getByRole('button', { name: /Continuar lição/ }).click();
  await page.locator('#phone h2').getByText('Como você diria?').waitFor();
  assert.deepEqual(errors, []);
  await page.close();
});

test('language follows the browser, and explicit choices survive reloads', async () => {
  const page = await browser.newPage({ locale: 'en-GB', viewport: { width: 390, height: 844 } });
  await page.goto(url);
  assert.equal(await page.locator('html').getAttribute('lang'), 'en');
  await page.locator('#phone').getByRole('button', { name: /Continue lesson/ }).waitFor();
  const picker = page.getByLabel('Main language');
  await picker.focus();
  await picker.press('Home');
  await page.waitForFunction(() => document.documentElement.lang === 'pt-BR');
  await page.reload();
  assert.equal(await page.locator('html').getAttribute('lang'), 'pt-BR');
  await page.getByLabel('Idioma principal').selectOption('en');
  await page.waitForFunction(() => document.documentElement.lang === 'en');
  assert.equal(await page.getByLabel('Main language').inputValue(), 'en');
  await page.close();
});
