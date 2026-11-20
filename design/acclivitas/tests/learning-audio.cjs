// Áudio LISTEN da prévia (learning-audio.js + welcome-motion-prototype.js):
//   node --test design/acclivitas/tests/learning-audio.cjs
// 1) Controle (sem DOM, relógio controlado): escolha de voz, espera de voiceschanged, cancelamento, prazos e voz neural.
// 2) Navegador real: speechSynthesis SIMULADO por addInitScript (contratos determinísticos; não prova som no alto-falante)
//    e voz neural pelo serviço local real com provedor FALSO (MP3 de silêncio; não avalia a qualidade do Azure).
const { test, before, after } = require('node:test');
const assert = require('node:assert/strict');
const { completeTeaching } = require('./pedagogy-test-helpers.cjs');
const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');
const { pathToFileURL } = require('node:url');
const { chromium } = require('playwright');
const A = require('../previews/learning-audio.js');
const S = require('../../../tools/preview-audio-server.cjs');

const ROOT = path.resolve(__dirname, '../../..');
const BASE = pathToFileURL(path.resolve(__dirname, '../previews/welcome-motion-prototype.html')).href;
const SELECTION = 'acclivitas.preview.courseSelection.v1';
const EN_TEXT = 'Hi, I am Leo, your classmate.';
const LOAD_TIMEOUT = 30000;
const flush = () => new Promise(resolve => setImmediate(resolve));
const MP3 = Buffer.concat(Array.from({ length: 40 }, () => { const frame = Buffer.alloc(417); frame.set([0xff, 0xfb, 0x90, 0xc0]); return frame; }));

// ---------- 1) controle ----------
function clock() {
  let now = 0, seq = 0;
  const timers = new Map();
  return {
    setTimeout: (fn, ms) => { const id = ++seq; timers.set(id, { at: now + ms, fn }); return id; },
    clearTimeout: id => { timers.delete(id); },
    tick(ms) {
      const end = now + ms;
      for (;;) {
        let next = null;
        for (const [id, t] of timers) if (t.at <= end && (!next || t.at < next[1].at)) next = [id, t];
        if (!next) break;
        timers.delete(next[0]); now = next[1].at; next[1].fn();
      }
      now = end;
    },
    get pending() { return timers.size; },
  };
}
function fakeSpeech(initial = []) {
  let voices = initial;
  const listeners = new Set(), spoken = [];
  const synth = { paused: false, cancels: 0, resumes: 0, getVoices: () => voices, addEventListener: (type, fn) => { if (type === 'voiceschanged') listeners.add(fn); },
    speak(u) { spoken.push(u); }, cancel() { this.cancels++; }, resume() { this.resumes++; this.paused = false; } };
  class Utterance { constructor(text) { this.text = text; } }
  return { synth, spoken, Utterance, setVoices(list) { voices = list; for (const fn of listeners) fn({ type: 'voiceschanged' }); } };
}
const FR = { key: 'fr|A1|fr-a1-p01|0|1', text: 'Bonjour, je suis Léa.', locale: 'fr-FR', languageName: 'francês' };
const v = (name, lang, localService = true) => ({ name, lang, localService });
function player(speech, extra = {}) {
  const c = clock(), states = [];
  const win = speech ? { speechSynthesis: speech.synth, SpeechSynthesisUtterance: speech.Utterance, ...extra.win } : { ...extra.win };
  const p = A.createPlayer({ win, setTimeout: c.setTimeout, clearTimeout: c.clearTimeout, onChange: s => states.push(s), ...extra.options });
  return { p, c, states };
}

test('voiceFor: locale exato, depois idioma-base; local antes de remota; nunca outra língua', () => {
  const list = [v('David', 'en-US'), v('Maria', 'pt-BR'), v('Online FR', 'fr-CA', false), v('Local FR', 'fr_FR'), v('Online FR2', 'fr-FR', false)];
  assert.equal(A.voiceFor(list, 'fr-FR').name, 'Local FR');
  assert.equal(A.voiceFor(list, 'fr-BE').name, 'Local FR');
  assert.equal(A.voiceFor([v('Online', 'it-IT', false)], 'it-IT').name, 'Online');
  assert.equal(A.voiceFor(list, 'it-IT'), null);
  assert.equal(A.voiceFor([v('David', 'en-US'), v('Maria', 'pt-BR')], 'fr-FR'), null);
  assert.equal(A.voiceFor(list, ''), null);
});

for (const [locale, languageName, text] of [
  ['ja-JP', 'japonês', 'おはようございます。'],
  ['ko-KR', 'coreano', '안녕하세요.'],
]) {
  test(`${locale}: exact and base voices preserve the requested language; missing voices reveal text without speaking another language`, async () => {
    const other = v('Other CJK', locale === 'ja-JP' ? 'ko-KR' : 'ja-JP');
    const unrelated = [v('EN', 'en-US'), v('PT', 'pt-BR'), other];
    const local = v('Exact local', locale.replace('-', '_'));
    const remote = v('Exact remote', locale, false);
    const baseVoice = v('Base language', locale.split('-')[0]);
    assert.equal(A.voiceFor([...unrelated, baseVoice, remote, local], locale), local);
    assert.equal(A.voiceFor([...unrelated, baseVoice], locale), baseVoice);
    assert.equal(A.voiceFor(unrelated, locale), null);
    const request = { key: `${locale}|A1|0|1`, text, locale, languageName };
    const speech = fakeSpeech([...unrelated, local]);
    const spoken = player(speech);
    spoken.p.play(request);
    await flush();
    assert.equal(speech.spoken.length, 1);
    assert.equal(speech.spoken[0].text, text);
    assert.equal(speech.spoken[0].lang.replace(/_/g, '-'), locale);
    assert.equal(speech.spoken[0].voice, local);
    spoken.p.stop();
    const missing = fakeSpeech(unrelated);
    const unavailable = player(missing);
    unavailable.p.play(request);
    await flush();
    // Sem voz compatível, o player espera voiceschanged até voiceWaitMs (relógio controlado) e nunca fala outra língua nesse intervalo.
    assert.equal(unavailable.p.state.status, 'loading');
    assert.equal(missing.spoken.length, 0);
    unavailable.c.tick(A.DEFAULTS.voiceWaitMs);
    await flush();
    assert.equal(unavailable.p.state.status, 'unavailable');
    assert.equal(unavailable.p.state.reveal, true);
    assert.equal(unavailable.p.state.notice, A.MESSAGES.missingVoice(languageName));
    assert.equal(missing.spoken.length, 0);
    unavailable.p.stop();
  });
}

test('lista vazia: espera voiceschanged e fala com a voz remota correta, texto e locale do item', async () => {
  const speech = fakeSpeech([]);
  const { p, c } = player(speech);
  assert.equal(p.play(FR), true);
  await flush();
  assert.equal(p.state.status, 'loading');
  assert.equal(speech.spoken.length, 0);
  speech.setVoices([v('David', 'en-US'), v('Remote FR', 'fr-FR', false)]);
  await flush();
  const [u] = speech.spoken;
  assert.equal(u.text, FR.text);
  assert.equal(u.voice.name, 'Remote FR');
  assert.equal(u.lang, 'fr-FR');
  u.onstart();
  assert.deepEqual([p.state.status, p.state.engine, p.state.notice, p.state.reveal], ['playing', 'browser', '', false]);
  u.onend();
  assert.equal(p.state.status, 'ended');
  assert.equal(c.pending, 0, 'nenhum prazo pendente após o fim');
});

test('sem voz do idioma (só inglês/português) ou sem API: aviso claro, texto revelado, nada falado', async () => {
  const speech = fakeSpeech([]);
  const { p, c } = player(speech);
  p.play(FR);
  await flush();
  c.tick(A.DEFAULTS.voiceWaitMs);
  await flush();
  assert.equal(p.state.status, 'unavailable');
  assert.equal(p.state.notice, 'Não há voz em francês disponível neste navegador. Adicione uma voz desse idioma ao dispositivo ou use o texto.');
  assert.equal(p.state.reveal, true);
  const later = fakeSpeech([v('David', 'en-US'), v('Maria', 'pt-BR')]);
  const second = player(later);
  later.setVoices([v('David', 'en-US'), v('Maria', 'pt-BR')]);
  second.p.play(FR);
  await flush();
  assert.equal(second.p.state.status, 'unavailable');
  assert.equal(later.spoken.length, 0, 'francês nunca sai com voz inglesa ou portuguesa');
  const none = player(null);
  none.p.play(FR);
  await flush();
  assert.deepEqual([none.p.state.status, none.p.state.notice], ['unavailable', A.MESSAGES.noApi]);
  const broken = fakeSpeech([v('FR', 'fr-FR')]);
  broken.synth.speak = () => { throw new Error('falhou'); };
  const thrower = player(broken);
  thrower.p.play(FR);
  await flush();
  assert.deepEqual([thrower.p.state.status, thrower.p.state.notice, thrower.p.state.reveal], ['error', A.MESSAGES.failed, true]);
});

test('clique repetido substitui sem fila; eventos da fala antiga são ignorados; parar não acusa erro', async () => {
  const speech = fakeSpeech([v('FR', 'fr-FR')]);
  const { p, c } = player(speech);
  p.play(FR);
  await flush();
  const first = speech.spoken[0], { onstart, onend, onerror } = first;
  onstart();
  assert.equal(p.play(FR), true, 'tocando: novo clique recomeça');
  await flush();
  assert.equal(speech.synth.cancels, 1);
  assert.equal(speech.spoken.length, 2);
  assert.equal(first.onend, null);
  onerror({ error: 'canceled' }); onend(); onstart();
  assert.equal(p.state.status, 'loading', 'eventos antigos não mudam o pedido novo');
  assert.equal(p.play(FR), false, 'mesmo item ainda preparando: ignorado');
  const second = speech.spoken[1], handlers = { ...second };
  second.onstart();
  p.stop();
  assert.deepEqual([p.state.status, p.state.notice, p.state.reveal], ['idle', '', false]);
  assert.equal(speech.synth.cancels, 2);
  handlers.onerror({ error: 'interrupted' }); handlers.onend();
  assert.deepEqual([p.state.status, p.state.notice, p.state.reveal], ['idle', '', false]);
  assert.equal(c.pending, 0);
});

test('erro e depois sucesso; interrupção externa; prazo de início com uma única retomada', async () => {
  const speech = fakeSpeech([v('FR', 'fr-FR')]);
  const { p, c } = player(speech);
  p.play(FR); await flush();
  speech.spoken[0].onerror({ error: 'synthesis-failed' });
  assert.deepEqual([p.state.status, p.state.notice, p.state.reveal], ['error', A.MESSAGES.failed, true]);
  p.play(FR); await flush();
  assert.equal(p.state.notice, '', 'novo pedido limpa o aviso');
  speech.spoken[1].onstart();
  speech.spoken[1].onerror({ error: 'interrupted' });
  assert.deepEqual([p.state.status, p.state.reveal], ['idle', false]);
  p.play(FR); await flush();
  c.tick(A.DEFAULTS.startTimeoutMs);
  assert.deepEqual([p.state.status, p.state.notice], ['error', A.MESSAGES.noStart]);
  speech.synth.paused = true;
  p.play(FR); await flush();
  speech.synth.paused = true;
  c.tick(A.DEFAULTS.startTimeoutMs);
  assert.equal(speech.synth.resumes, 2, 'retomada antes de falar e uma única retomada no prazo');
  assert.equal(p.state.status, 'loading');
  speech.synth.paused = true;
  c.tick(A.DEFAULTS.startTimeoutMs);
  assert.equal(speech.synth.resumes, 2, 'sem repetição infinita');
  assert.equal(p.state.status, 'error');
  assert.equal(c.pending, 0);
});

function neuralWin({ speechStatus = 200, gate = null } = {}) {
  const calls = [], audios = [], revoked = [];
  const fetch = async (url, init) => {
    calls.push({ url, init });
    if (url.endsWith('/status')) return { ok: true, status: 200, json: async () => ({ provider: 'azure', configured: true }) };
    if (gate) await gate;
    if (init.signal?.aborted) throw new DOMException('aborted', 'AbortError');
    return { ok: speechStatus === 200, status: speechStatus, headers: { get: () => speechStatus === 200 ? 'audio/mpeg' : 'application/json' }, blob: async () => new Blob([MP3], { type: 'audio/mpeg' }) };
  };
  class FakeAudio { constructor() { audios.push(this); this.paused = true; } play() { this.paused = false; return Promise.resolve(); } pause() { this.paused = true; } removeAttribute() {} load() {} }
  return { calls, audios, revoked, options: { fetch, neural: 'auto', Audio: FakeAudio }, win: { URL: { createObjectURL: () => `blob:${audios.length}`, revokeObjectURL: url => revoked.push(url) } } };
}
const NEURAL = { ...FR, locator: { language: 'fr', level: 'A1', unit: 'fr-a1-p01', step: 0, index: 1 } };

test('voz neural: envia só o localizador, toca o MP3, revoga a URL e reaproveita o clipe', async () => {
  const n = neuralWin(), speech = fakeSpeech([v('FR', 'fr-FR')]);
  const { p } = player(speech, n);
  p.play(NEURAL);
  for (let i = 0; i < 5; i++) await flush();
  const post = n.calls.find(call => call.url === '/api/audio/speech');
  assert.deepEqual(JSON.parse(post.init.body), NEURAL.locator);
  assert.equal(n.audios.length, 1);
  n.audios[0].onplaying();
  assert.deepEqual([p.state.status, p.state.engine], ['playing', 'neural']);
  n.audios[0].onended();
  assert.equal(p.state.status, 'ended');
  assert.ok(n.audios[0].src.startsWith('blob:'));
  assert.deepEqual(n.revoked, [n.audios[0].src]);
  assert.equal(n.audios[0].onended, null, 'handlers soltos após o fim');
  p.play(NEURAL);
  for (let i = 0; i < 5; i++) await flush();
  assert.equal(n.calls.filter(call => call.url === '/api/audio/speech').length, 1, 'replay sem nova geração');
  assert.equal(speech.spoken.length, 0);
});

test('voz neural indisponível: cai para voz do navegador do mesmo idioma com aviso; resposta obsoleta é descartada', async () => {
  const n = neuralWin({ speechStatus: 503 }), speech = fakeSpeech([v('FR', 'fr-FR')]);
  const { p } = player(speech, n);
  p.play(NEURAL);
  for (let i = 0; i < 5; i++) await flush();
  assert.equal(speech.spoken.length, 1);
  speech.spoken[0].onstart();
  assert.deepEqual([p.state.status, p.state.engine, p.state.notice], ['playing', 'browser', A.MESSAGES.neuralFallback]);
  let open;
  const gated = neuralWin({ gate: new Promise(resolve => { open = resolve; }) });
  const late = player(fakeSpeech([v('FR', 'fr-FR')]), gated);
  late.p.play(NEURAL);
  for (let i = 0; i < 3; i++) await flush();
  late.p.stop();
  const signal = gated.calls.find(call => call.url === '/api/audio/speech').init.signal;
  assert.equal(signal.aborted, true);
  open();
  for (let i = 0; i < 5; i++) await flush();
  assert.equal(gated.audios.length, 0);
  assert.deepEqual([late.p.state.status, late.p.state.notice], ['idle', '']);
});

test('voz neural falha depois de começar: cai para a voz do navegador do mesmo idioma; sem voz do idioma, aviso', async () => {
  const n = neuralWin(), speech = fakeSpeech([v('David', 'en-US'), v('FR', 'fr-FR', false)]);
  const { p, c } = player(speech, n);
  p.play(NEURAL);
  for (let i = 0; i < 5; i++) await flush();
  const clip = n.audios[0], { onended } = clip;
  clip.onplaying();
  assert.deepEqual([p.state.status, p.state.engine], ['playing', 'neural']);
  clip.onerror();
  assert.deepEqual([p.state.status, p.state.notice, p.state.reveal], ['loading', A.MESSAGES.neuralFallback, false], 'não acusa erro: troca de voz');
  assert.deepEqual(n.revoked, [clip.src], 'mídia neural liberada');
  assert.equal(clip.onerror, null);
  await flush();
  assert.equal(speech.spoken.length, 1);
  const [u] = speech.spoken;
  assert.deepEqual([u.text, u.lang, u.voice.name], [FR.text, 'fr-FR', 'FR'], 'mesma frase, mesmo idioma');
  onended();
  assert.equal(p.state.status, 'loading', 'evento tardio do clipe neural não encerra a fala do navegador');
  u.onstart();
  assert.deepEqual([p.state.status, p.state.engine, p.state.notice], ['playing', 'browser', A.MESSAGES.neuralFallback]);
  u.onend();
  assert.deepEqual([p.state.status, p.state.notice, p.state.reveal], ['ended', A.MESSAGES.neuralFallback, false]);
  assert.equal(c.pending, 0);
  p.play(NEURAL);
  for (let i = 0; i < 5; i++) await flush();
  assert.equal(n.calls.filter(call => call.url === '/api/audio/speech').length, 2, 'clipe defeituoso não é reaproveitado');

  const m = neuralWin(), only = fakeSpeech([]);
  const q = player(only, m);
  only.setVoices([v('David', 'en-US'), v('Maria', 'pt-BR')]);
  q.p.play(NEURAL);
  for (let i = 0; i < 5; i++) await flush();
  m.audios[0].onplaying();
  m.audios[0].onerror();
  await flush();
  assert.deepEqual([q.p.state.status, q.p.state.notice, q.p.state.reveal], ['unavailable', A.MESSAGES.missingVoice('francês'), true]);
  assert.equal(only.spoken.length, 0, 'francês nunca sai com voz inglesa ou portuguesa');
  assert.equal(q.c.pending, 0);
});

// ---------- 2) navegador real ----------
let browser, app;
const cacheDir = fs.mkdtempSync(path.join(os.tmpdir(), 'acclivitas-ui-audio-'));
const upstream = [];
before(async () => {
  browser = await chromium.launch({ headless: true });
  app = S.createAudioServer({ provider: 'azure', root: ROOT, cacheDir, config: { key: 'k'.repeat(32), region: 'westeurope' },
    fetch: async (url, init) => { upstream.push(init.body); return new Response(MP3, { headers: { 'Content-Type': 'audio/mpeg' } }); } });
  await app.listen(0);
});
after(async () => { await browser?.close(); await app?.close(); fs.rmSync(cacheDir, { recursive: true, force: true }); });

// speechSynthesis simulado: vozes controladas pelo teste e registro de speak/cancel; eventos disparados pelo teste.
function fakeSynthesis({ voices = [], api = true } = {}) {
  if (!api) { Object.defineProperty(window, 'speechSynthesis', { value: undefined, configurable: true }); return; }
  const listeners = new Set(), log = { spoken: [], cancels: 0 };
  let list = voices;
  const synth = { paused: false, getVoices: () => list, addEventListener: (type, fn) => { if (type === 'voiceschanged') listeners.add(fn); }, removeEventListener: () => {},
    speak(u) { log.spoken.push(u); }, cancel() { log.cancels++; }, resume() { this.paused = false; }, pause() {} };
  Object.defineProperty(window, 'speechSynthesis', { value: synth, configurable: true });
  window.SpeechSynthesisUtterance = class { constructor(text) { this.text = text; } };
  window.__speech = {
    log,
    setVoices(next) { list = next; for (const fn of listeners) fn({ type: 'voiceschanged' }); },
    fire(type, payload) { const u = log.spoken.at(-1); if (u && typeof u[`on${type}`] === 'function') u[`on${type}`](payload); },
    summary: () => ({ count: log.spoken.length, cancels: log.cancels, last: log.spoken.at(-1) && { text: log.spoken.at(-1).text, lang: log.spoken.at(-1).lang, voice: log.spoken.at(-1).voice?.name } }),
  };
}
async function open({ synth = {}, language = 'en', http = false } = {}) {
  const context = await browser.newContext({ viewport: { width: 390, height: 844 }, reducedMotion: 'reduce' });
  await context.addInitScript(fakeSynthesis, synth);
  await context.addInitScript(([key, lang]) => { if (!sessionStorage.getItem('seeded')) { sessionStorage.setItem('seeded', '1'); localStorage.setItem(key, JSON.stringify({ v: 1, language: lang, level: 'A1' })); } }, [SELECTION, language]);
  const page = await context.newPage();
  page.setDefaultTimeout(5000);
  page.setDefaultNavigationTimeout(LOAD_TIMEOUT);
  const errors = [];
  page.on('pageerror', error => errors.push(error.message));
  const url = http ? `http://127.0.0.1:${app.port}${S.ENTRY}` : BASE;
  await page.goto(`${url}?variant=A&scene=languages&embed=1`);
  await page.locator('#phone .scene > section').first().waitFor({ timeout: LOAD_TIMEOUT });
  return { context, page, errors };
}
const phone = page => page.locator('#phone');
const playButton = page => phone(page).locator('[data-play]');
const status = page => phone(page).locator('[data-audio-status]');
async function answer(page, text) {
  await completeTeaching(page);
  const options = phone(page).locator('[data-study-answer]');
  if (await options.count()) {
    const texts = await options.evaluateAll(buttons => buttons.map(b => b.querySelector('span[lang]').textContent));
    assert.ok(texts.includes(text), `alternativa ${text}`);
    await options.nth(texts.indexOf(text)).click();
  } else await phone(page).locator('#study-text').fill(text);
}
// Abre a primeira lição do curso selecionado e avança (respondendo certo) até a primeira atividade LISTEN.
// Usa a biblioteca de cursos (primeira unidade A1 real), válida tanto para cursos com piloto na semente quanto para os sem piloto (DE/JA).
async function toFirstListen(page, language) {
  { await phone(page).locator('.chapter-card [data-begin]').click(); await completeTeaching(page); }
  await phone(page).locator('.lesson-screen').waitFor();
  const items = await page.evaluate(lang => window.AcclivitasLibrary.units(lang, 'A1')[0].steps[0].items.map(i => ({ kind: i.kind, answer: i.accepted[0], text: i.speakText || i.reference, locale: i.locale })), language);
  const at = items.findIndex(item => item.kind === 'LISTEN');
  assert.ok(at >= 0, 'lição 1 tem atividade LISTEN');
  for (let i = 0; i < at; i++) {
    await answer(page, items[i].answer);
    await phone(page).locator('[data-confirm-study]').click();
    await phone(page).locator('[data-next-exercise]').click();
  }
  await playButton(page).waitFor();
  return { ...items[at], index: at };
}
const summary = page => page.evaluate(() => window.__speech.summary());

test('UI (arquivo local): vozes chegam depois, voz do idioma do item, estados acessíveis, resposta preservada', async () => {
  const { context, page, errors } = await open();
  const item = await toFirstListen(page, 'en');
  assert.equal(item.text, EN_TEXT);
  await assert.doesNotReject(phone(page).locator('[data-audio-guidance]').waitFor({ state: 'visible' }));
  await answer(page, item.answer);
  await playButton(page).click();
  await page.waitForFunction(() => document.querySelector('[data-play]').getAttribute('aria-busy') === 'true');
  assert.equal(await playButton(page).getAttribute('aria-label'), 'Preparando a frase');
  assert.equal((await summary(page)).count, 0);
  await page.evaluate(() => window.__speech.setVoices([{ name: 'Fake Zira', lang: 'en-US', localService: true }, { name: 'Fake Maria', lang: 'pt-BR', localService: true }, { name: 'Online GB', lang: 'en-GB', localService: false }]));
  await page.waitForFunction(() => window.__speech.log.spoken.length === 1);
  assert.deepEqual((await summary(page)).last, { text: EN_TEXT, lang: 'en-GB', voice: 'Online GB' });
  await page.evaluate(() => window.__speech.fire('start'));
  await page.waitForFunction(() => document.querySelector('[data-play-text]').textContent === 'Tocando…');
  assert.equal(await status(page).textContent(), 'Reproduzindo a frase.');
  await page.evaluate(() => window.__speech.fire('end'));
  await page.waitForFunction(() => document.querySelector('[data-play-text]').textContent === 'Ouvir de novo');
  assert.equal(await phone(page).locator('.audio-transcript').count(), 0, 'fim normal não revela o texto');
  assert.equal(await phone(page).locator('[data-transcript]').textContent(), 'Prefiro ler a frase');
  await phone(page).locator('[data-confirm-study]').click();
  await phone(page).locator('.answer-panel').waitFor();
  assert.deepEqual(errors, []);
  await context.close();
});

test('UI: francês sem voz francesa mostra o aviso e o texto; nunca fala com voz inglesa/portuguesa', async () => {
  const { context, page, errors } = await open({ language: 'fr' });
  const item = await toFirstListen(page, 'fr');
  await page.evaluate(() => window.__speech.setVoices([{ name: 'David', lang: 'en-US', localService: true }, { name: 'Maria', lang: 'pt-BR', localService: true }]));
  await playButton(page).click();
  await page.waitForFunction(() => document.querySelector('[data-audio-status]').textContent.startsWith('Não há voz em francês'));
  assert.equal(await status(page).textContent(), 'Não há voz em francês disponível neste navegador. Adicione uma voz desse idioma ao dispositivo ou use o texto.');
  assert.equal(await phone(page).locator('.audio-transcript').textContent(), item.text);
  assert.equal((await summary(page)).count, 0);
  assert.equal(await playButton(page).getAttribute('aria-label'), 'Ouvir a frase novamente');
  assert.deepEqual(errors, []);
  await context.close();
});

// JA/KO: vozes e reprodução SIMULADAS (fakeSynthesis); nenhum motor/voz real é usado ou instalado.
for (const course of [
  { lang: 'ja', locale: 'ja-JP', label: 'japonês', voice: 'Fake Japanese', script: /[぀-ヿ一-鿿]/u, otherLocale: 'ko-KR' },
  { lang: 'ko', locale: 'ko-KR', label: 'coreano', voice: 'Fake Korean', script: /[가-힣]/u, otherLocale: 'ja-JP' },
]) {
test(`UI: ${course.label} com voz ${course.locale} simulada fala o texto real do item`, async () => {
  const voices = [{ name: 'Fake David', lang: 'en-US', localService: true }, { name: 'Fake Maria', lang: 'pt-BR', localService: true },
    { name: 'Fake Korean', lang: 'ko-KR', localService: true }, { name: 'Fake Japanese', lang: 'ja-JP', localService: true }];
  const { context, page, errors } = await open({ language: course.lang, synth: { voices } });
  const item = await toFirstListen(page, course.lang);
  assert.equal(item.locale, course.locale, 'item LISTEN usa o locale do curso');
  assert.match(item.text, course.script, 'texto do áudio na escrita do idioma');
  assert.doesNotMatch(item.text, /[A-Za-z]/, 'sem romanização no texto falado');
  await playButton(page).click();
  await page.waitForFunction(() => window.__speech.log.spoken.length === 1);
  assert.deepEqual((await summary(page)).last, { text: item.text, lang: course.locale, voice: course.voice });
  await page.evaluate(() => window.__speech.fire('start'));
  await page.waitForFunction(() => document.querySelector('[data-play-text]').textContent === 'Tocando…');
  await page.evaluate(() => window.__speech.fire('end'));
  await page.waitForFunction(() => document.querySelector('[data-play-text]').textContent === 'Ouvir de novo');
  assert.equal(await phone(page).locator('.audio-transcript').count(), 0, 'fim normal não revela o texto');
  assert.deepEqual(errors, []);
  await context.close();
});

test(`UI: ${course.label} sem voz ${course.locale} não usa EN/PT nem o outro idioma CJK`, async () => {
  const { context, page, errors } = await open({ language: course.lang });
  const item = await toFirstListen(page, course.lang);
  await page.evaluate(otherLocale => window.__speech.setVoices([{ name: 'David', lang: 'en-US', localService: true }, { name: 'Maria', lang: 'pt-BR', localService: true }, { name: 'Other CJK', lang: otherLocale, localService: true }]), course.otherLocale);
  await playButton(page).click();
  await page.waitForFunction(label => document.querySelector('[data-audio-status]').textContent.startsWith(`Não há voz em ${label}`), course.label);
  assert.equal(await status(page).textContent(), A.MESSAGES.missingVoice(course.label));
  assert.equal(await phone(page).locator('.audio-transcript').textContent(), item.text);
  assert.equal((await summary(page)).count, 0, 'nunca usa uma voz de outro idioma');
  assert.equal(await playButton(page).getAttribute('aria-label'), 'Ouvir a frase novamente');
  assert.deepEqual(errors, []);
  await context.close();
});
}

test('UI: sem API de síntese, aviso e texto; erro seguido de sucesso mantém o texto aberto', async () => {
  const none = await open({ synth: { api: false } });
  await toFirstListen(none.page, 'en');
  await playButton(none.page).click();
  await none.page.waitForFunction(text => document.querySelector('[data-audio-status]').textContent === text, A.MESSAGES.noApi);
  await none.page.locator('.audio-transcript').waitFor();
  await none.context.close();

  const { context, page, errors } = await open({ synth: { voices: [{ name: 'Zira', lang: 'en-US', localService: true }] } });
  await toFirstListen(page, 'en');
  await playButton(page).click();
  await page.waitForFunction(() => window.__speech.log.spoken.length === 1);
  await page.evaluate(() => window.__speech.fire('error', { error: 'synthesis-failed' }));
  await page.waitForFunction(text => document.querySelector('[data-audio-status]').textContent === text, A.MESSAGES.failed);
  await phone(page).locator('.audio-transcript').waitFor();
  await playButton(page).click();
  await page.waitForFunction(() => window.__speech.log.spoken.length === 2);
  await page.evaluate(() => window.__speech.fire('start'));
  await page.waitForFunction(() => document.querySelector('[data-play-text]').textContent === 'Tocando…');
  assert.equal(await status(page).textContent(), 'Reproduzindo a frase.', 'aviso de falha limpo');
  assert.equal(await phone(page).locator('.audio-transcript').textContent(), EN_TEXT, 'texto aberto continua aberto');
  assert.deepEqual(errors, []);
  await context.close();
});

test('UI: clique repetido substitui, trocar de atividade cancela e eventos antigos não alcançam a atividade nova', async () => {
  const { context, page, errors } = await open({ synth: { voices: [{ name: 'Zira', lang: 'en-US', localService: true }] } });
  const item = await toFirstListen(page, 'en');
  await playButton(page).click();
  await page.waitForFunction(() => window.__speech.log.spoken.length === 1);
  await page.evaluate(() => { window.__old = window.__speech.log.spoken[0]; window.__oldHandlers = { onend: window.__old.onend, onerror: window.__old.onerror }; window.__speech.fire('start'); });
  await playButton(page).click();
  await page.waitForFunction(() => window.__speech.log.spoken.length === 2);
  assert.equal((await summary(page)).cancels, 1);
  await page.evaluate(() => { window.__oldHandlers.onerror({ error: 'canceled' }); window.__oldHandlers.onend(); });
  assert.equal(await status(page).textContent(), 'Preparando o áudio…', 'eventos da fala substituída ignorados');
  await page.evaluate(() => { window.__current = { ...window.__speech.log.spoken[1] }; window.__speech.fire('start'); });
  await answer(page, item.answer);
  await phone(page).locator('[data-confirm-study]').click();
  await phone(page).locator('[data-next-exercise]').click();
  await page.waitForFunction(() => window.__speech.log.cancels === 2);
  await page.evaluate(() => { window.__current.onerror?.({ error: 'interrupted' }); window.__current.onend?.(); });
  assert.equal(await phone(page).locator('.audio-notice').count(), 0, 'atividade seguinte não herda estado de áudio');
  assert.deepEqual(errors, []);
  await context.close();
});

// Começa a tocar (voz do navegador simulada) e guarda os handlers da fala para disparar eventos tardios depois do cancelamento.
async function startPlaying(page, count) {
  await playButton(page).click();
  await page.waitForFunction(n => window.__speech.log.spoken.length === n, count);
  await page.evaluate(() => { window.__old = { ...window.__speech.log.spoken.at(-1) }; window.__speech.fire('start'); });
  await page.waitForFunction(() => document.querySelector('[data-play-text]').textContent === 'Tocando…');
}
// Cancelamento intencional: a síntese é cancelada; eventos antigos (erro "interrupted", fim) não geram aviso nem revelam texto.
async function assertCancelled(page, cancels) {
  await page.waitForFunction(n => window.__speech.log.cancels === n, cancels);
  await page.evaluate(() => { window.__old.onerror?.({ error: 'interrupted' }); window.__old.onend?.(); });
  if (await playButton(page).count()) {
    assert.equal(await phone(page).locator('[data-play-text]').textContent(), 'Ouvir a frase');
    assert.equal(await playButton(page).getAttribute('aria-busy'), 'false');
    assert.equal(await status(page).textContent(), '');
    assert.equal(await phone(page).locator('.audio-transcript').count(), 0);
  } else assert.equal(await phone(page).locator('.audio-notice').count(), 0);
}
const chosen = page => page.evaluate(() => {
  const typed = document.querySelector('#phone #study-text');
  if (typed) return typed.value;
  return document.querySelector('#phone [data-study-answer][aria-pressed="true"] span[lang]')?.textContent ?? null;
});

test('UI: ocultar a página (visibilitychange) e sair dela (pagehide) com áudio tocando cancelam sem aviso de falha', async () => {
  const { context, page, errors } = await open({ synth: { voices: [{ name: 'Zira', lang: 'en-US', localService: true }] } });
  await toFirstListen(page, 'en');
  await startPlaying(page, 1);
  await page.evaluate(() => {
    Object.defineProperty(document, 'visibilityState', { value: 'hidden', configurable: true });
    document.dispatchEvent(new Event('visibilitychange'));
  });
  await assertCancelled(page, 1);
  await page.evaluate(() => {
    Object.defineProperty(document, 'visibilityState', { value: 'visible', configurable: true });
    document.dispatchEvent(new Event('visibilitychange'));
  });
  assert.equal((await summary(page)).cancels, 1, 'voltar a ficar visível não cancela nem toca sozinho');
  assert.equal((await summary(page)).count, 1);
  await startPlaying(page, 2);
  await page.evaluate(() => window.dispatchEvent(new Event('pagehide')));
  await assertCancelled(page, 2);
  await startPlaying(page, 3);
  assert.equal(await status(page).textContent(), 'Reproduzindo a frase.', 'replay continua disponível');
  assert.deepEqual(errors, []);
  await context.close();
});

test('UI: sair da lição com áudio tocando cancela; depois, trocar nível e curso não deixa fala antiga nem voz de outro idioma', async () => {
  const { context, page, errors } = await open({ synth: { voices: [{ name: 'Zira', lang: 'en-US', localService: true }] } });
  const item = await toFirstListen(page, 'en');
  await answer(page, item.answer);
  await startPlaying(page, 1);
  await phone(page).locator('[data-leave-study]').click();
  await assertCancelled(page, 1);
  await page.getByRole('button', { name: 'Continuar estudando', exact: true }).click();
  assert.equal(await chosen(page), item.answer, 'resposta em andamento preservada');
  assert.equal(await status(page).textContent(), '');

  await startPlaying(page, 2);
  await phone(page).locator('[data-leave-study]').click();
  await page.waitForFunction(() => window.__speech.log.cancels === 2);
  await page.getByRole('button', { name: 'Salvar e sair', exact: true }).click();
  await phone(page).locator('[data-resume]').first().waitFor();
  await assertCancelled(page, 2);

  await phone(page).locator('[data-level="A2"]').click();
  await page.waitForFunction(() => document.querySelector('#phone [data-level="A2"]').getAttribute('aria-pressed') === 'true');
  await assertCancelled(page, 2);

  await phone(page).locator('[data-open-catalog]').click();
  await phone(page).locator('[data-catalog-course="fr"]').click();
  await phone(page).locator('.chapter-card [data-begin]').waitFor();
  await assertCancelled(page, 2);
  const fr = await toFirstListen(page, 'fr');
  assert.equal(await phone(page).locator('[data-play-text]').textContent(), 'Ouvir a frase', 'atividade francesa começa sem estado herdado');
  assert.equal(await status(page).textContent(), '');
  await page.evaluate(() => window.__speech.setVoices([{ name: 'Zira', lang: 'en-US', localService: true }]));
  await playButton(page).click();
  await page.waitForFunction(() => document.querySelector('[data-audio-status]').textContent.startsWith('Não há voz em francês'));
  assert.equal(await phone(page).locator('.audio-transcript').textContent(), fr.text);
  assert.deepEqual([(await summary(page)).count, (await summary(page)).cancels], [2, 2], 'nada mais foi falado; francês nunca com voz inglesa');
  assert.deepEqual(errors, []);
  await context.close();
});

test('UI (serviço local + provedor falso): voz neural toca e termina; repetir não gera de novo; sem chave cai para o navegador', async () => {
  const { context, page, errors } = await open({ http: true, synth: { voices: [{ name: 'Zira', lang: 'en-US', localService: true }] } });
  const posts = [];
  page.on('request', request => { if (request.url().endsWith('/api/audio/speech')) posts.push(request.postDataJSON()); });
  await toFirstListen(page, 'en');
  await playButton(page).click();
  await page.waitForFunction(() => document.querySelector('[data-play-text]').textContent === 'Tocando…', null, { timeout: 15000 });
  assert.equal(await phone(page).locator('[data-audio-credit]').isVisible(), true);
  assert.equal(await phone(page).locator('[data-audio-guidance]').isVisible(), false);
  await page.waitForFunction(() => document.querySelector('[data-play-text]').textContent === 'Ouvir de novo', null, { timeout: 15000 });
  assert.deepEqual(posts, [{ language: 'en', level: 'A1', unit: 'en-a1-01', step: 0, index: 1 }]);
  assert.equal(upstream.length, 1);
  assert.ok(upstream[0].includes(`<voice name='en-US-JennyNeural'>`) && upstream[0].includes(EN_TEXT));
  await playButton(page).click();
  await page.waitForFunction(() => document.querySelector('[data-play-text]').textContent === 'Ouvir de novo', null, { timeout: 15000 });
  assert.equal(upstream.length, 1, 'repetir não chama o provedor');
  assert.equal((await summary(page)).count, 0, 'voz do navegador não usada');
  assert.deepEqual(errors, []);
  await context.close();

  const plain = S.createAudioServer({ provider: 'azure', root: ROOT, cacheDir: fs.mkdtempSync(path.join(os.tmpdir(), 'acclivitas-ui-empty-')), config: {} });
  await plain.listen(0);
  try {
    const ctx = await browser.newContext({ viewport: { width: 390, height: 844 }, reducedMotion: 'reduce' });
    await ctx.addInitScript(fakeSynthesis, { voices: [{ name: 'Zira', lang: 'en-US', localService: true }] });
    const p2 = await ctx.newPage();
    p2.setDefaultTimeout(5000);
    await p2.goto(`http://127.0.0.1:${plain.port}${S.ENTRY}?variant=A&scene=languages&embed=1`, { timeout: LOAD_TIMEOUT });
    await p2.locator('#phone .scene > section').first().waitFor({ timeout: LOAD_TIMEOUT });
    await toFirstListen(p2, 'en');
    await playButton(p2).click();
    await p2.waitForFunction(() => window.__speech.log.spoken.length === 1, null, { timeout: 15000 });
    await p2.evaluate(() => window.__speech.fire('start'));
    await p2.waitForFunction(text => document.querySelector('[data-audio-status]').textContent === text, A.MESSAGES.neuralFallback);
    assert.equal(await phone(p2).locator('[data-audio-credit]').isVisible(), false);
    await ctx.close();
  } finally { await plain.close(); fs.rmSync(plain.cacheDir, { recursive: true, force: true }); }
});
