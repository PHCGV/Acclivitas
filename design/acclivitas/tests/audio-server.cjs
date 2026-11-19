// Serviço local de voz neural da prévia (tools/preview-audio-server.cjs), sem rede externa:
//   node --test design/acclivitas/tests/audio-server.cjs
// O provedor Azure é substituído por um fetch falso determinístico; nenhuma chave real é usada e a qualidade da voz não é avaliada.
const { test, after } = require('node:test');
const assert = require('node:assert/strict');
const http = require('node:http');
const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');
const S = require('../../../tools/preview-audio-server.cjs');

const ROOT = path.resolve(__dirname, '../../..');
const KEY = 'k'.repeat(32), REGION = 'westeurope';
const CONFIG = { key: KEY, region: REGION };
const CATALOG = S.loadCatalog(path.join(ROOT, 'design', 'acclivitas'));
const EN = { language: 'en', level: 'A1', unit: 'en-a1-01', step: 0, index: 1 }; // item legado sem id
const FR_KEY = [...CATALOG.keys()].find(key => key.startsWith('fr|A1|fr-a1-p01|'));
const [, , , frStep, frIndex] = FR_KEY.split('|');
const FR = { language: 'fr', level: 'A1', unit: 'fr-a1-p01', step: Number(frStep), index: Number(frIndex) };
// 20 quadros MPEG-1 Layer III (128 kbit/s, 44,1 kHz, mono) de silêncio.
const MP3 = Buffer.concat(Array.from({ length: 20 }, () => { const frame = Buffer.alloc(417); frame.set([0xff, 0xfb, 0x90, 0xc0]); return frame; }));
const apps = [], dirs = [];
after(async () => { for (const app of apps) await app.close(); for (const dir of dirs) fs.rmSync(dir, { recursive: true, force: true }); });

const tmp = () => { const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'acclivitas-audio-')); dirs.push(dir); return dir; };
function fakeFetch(reply = () => new Response(MP3, { status: 200, headers: { 'Content-Type': 'audio/mpeg' } })) {
  const calls = [];
  const fn = async (url, init) => { calls.push({ url, init }); return reply(calls.length, init); };
  fn.calls = calls;
  return fn;
}
async function start(options = {}) {
  const app = S.createAudioServer({ provider: 'azure', root: ROOT, cacheDir: options.cacheDir || tmp(), config: {}, catalog: CATALOG, ...options });
  apps.push(app);
  await app.listen(0);
  return app;
}
// http.request mantém o caminho cru (fetch normalizaria "..", "%2e%2e" etc. antes de enviar).
function request(app, { method = 'GET', path: target = '/', headers = {}, body } = {}) {
  return new Promise((resolve, reject) => {
    const req = http.request({ host: '127.0.0.1', port: app.port, method, path: target, headers: { Host: `127.0.0.1:${app.port}`, ...headers } }, res => {
      const chunks = [];
      res.on('data', chunk => chunks.push(chunk));
      res.on('end', () => resolve({ status: res.statusCode, headers: res.headers, body: Buffer.concat(chunks) }));
    });
    req.on('error', reject);
    if (body !== undefined) req.write(body);
    req.end();
  });
}
const speech = (app, locator, headers = {}) => request(app, { method: 'POST', path: '/api/audio/speech', body: typeof locator === 'string' ? locator : JSON.stringify(locator),
  headers: { Origin: `http://127.0.0.1:${app.port}`, 'Content-Type': 'application/json', ...headers } });
const json = res => JSON.parse(res.body.toString('utf8'));
function assertNoSecret(res) { const text = JSON.stringify(res.headers) + res.body.toString('latin1'); assert.ok(!text.includes(KEY) && !text.includes('Ocp-Apim'), 'resposta sem segredo'); }

test('vozes aprovadas por idioma-base do locale; nunca outra língua', () => {
  assert.deepEqual(Object.keys(S.VOICES), ['en', 'es', 'fr', 'it', 'de']);
  assert.equal(S.voiceFor('en-GB').voice, 'en-US-JennyNeural');
  assert.equal(S.voiceFor('es-MX').voice, 'es-ES-ElviraNeural');
  assert.equal(S.voiceFor('fr-FR').voice, 'fr-FR-DeniseNeural');
  assert.equal(S.voiceFor('it_IT').voice, 'it-IT-ElsaNeural');
  assert.equal(S.voiceFor('DE-de').voice, 'de-DE-KatjaNeural');
  for (const locale of ['pt-BR', 'ja-JP', '', null, 'constructor', '__proto__']) assert.equal(S.voiceFor(locale), null, String(locale));
});

test('SSML fiel: texto escapado, voz, locale e prosódia', () => {
  const ssml = S.buildSsml(`Tom & "Ana" <b>'oui'</b>`, S.VOICES.fr);
  assert.equal(ssml, `<speak version='1.0' xmlns='http://www.w3.org/2001/10/synthesis' xml:lang='fr-FR'><voice name='fr-FR-DeniseNeural'><prosody rate='-10%'>Tom &amp; &quot;Ana&quot; &lt;b&gt;&apos;oui&apos;&lt;/b&gt;</prosody></voice></speak>`);
  assert.notEqual(S.cacheKey('a', S.VOICES.fr), S.cacheKey('a', S.VOICES.it));
  assert.match(S.cacheKey('a', S.VOICES.fr), /^[0-9a-f]{64}$/);
});

test('catálogo real: frases LISTEN de EN legado (sem id) e FR (com id) por posição', () => {
  assert.equal(CATALOG.get('en|A1|en-a1-01|0|1').text, 'Hi, I am Leo, your classmate.');
  assert.equal(CATALOG.get('en|A1|en-a1-01|0|1').id, null);
  const fr = CATALOG.get(FR_KEY);
  assert.ok(fr.text && fr.id && /^fr/i.test(fr.locale));
  for (const [key, entry] of CATALOG) assert.ok(entry.text.length > 0 && entry.text.length <= S.MAX_TEXT, key);
  assert.equal(S.parseLocator(EN), 'en|A1|en-a1-01|0|1');
  for (const bad of [{ ...EN, text: 'Hack' }, { ...EN, step: 5 }, { ...EN, index: '1' }, { ...EN, level: 'C1' }, { ...EN, unit: '../x' }, { language: 'en' }, [EN], null, 'en'])
    assert.equal(S.parseLocator(bad), null, JSON.stringify(bad));
});

test('sem chave: status sem segredo e 503 sem chamar o provedor', async () => {
  const fetch = fakeFetch();
  const app = await start({ fetch });
  const status = await request(app, { path: '/api/audio/status' });
  assert.equal(status.status, 200);
  assert.deepEqual(json(status), { provider: 'azure', configured: false, cache: true, languages: ['en', 'es', 'fr', 'it', 'de'], format: S.FORMAT });
  assert.equal(status.headers['access-control-allow-origin'], undefined);
  const res = await speech(app, EN);
  assert.equal(res.status, 503);
  assert.equal(json(res).error, 'not-configured');
  assert.equal(fetch.calls.length, 0);
});

test('gera EN legado e FR com a requisição REST esperada; repetir usa o cache em disco', async () => {
  const fetch = fakeFetch(), cacheDir = tmp();
  const app = await start({ fetch, config: CONFIG, cacheDir });
  const status = json(await request(app, { path: '/api/audio/status' }));
  assert.equal(status.configured, true);
  assert.ok(!JSON.stringify(status).includes(KEY));
  for (const [locator, voice, text] of [[EN, 'en-US-JennyNeural', 'Hi, I am Leo, your classmate.'], [FR, 'fr-FR-DeniseNeural', CATALOG.get(FR_KEY).text]]) {
    const res = await speech(app, locator);
    assert.equal(res.status, 200);
    assert.equal(res.headers['content-type'], 'audio/mpeg');
    assert.equal(res.headers['x-acclivitas-audio'], 'azure');
    assert.deepEqual(res.body, MP3);
    const { url, init } = fetch.calls.at(-1);
    assert.equal(url, `https://${REGION}.tts.speech.microsoft.com/cognitiveservices/v1`);
    assert.equal(init.method, 'POST');
    assert.deepEqual(init.headers, { 'Ocp-Apim-Subscription-Key': KEY, 'Content-Type': 'application/ssml+xml', 'X-Microsoft-OutputFormat': 'audio-24khz-48kbitrate-mono-mp3', 'User-Agent': 'AcclivitasPreview' });
    assert.equal(init.body, S.buildSsml(text, S.voiceFor(voice.slice(0, 5))));
    assert.ok(init.body.includes(`<voice name='${voice}'>`));
    assertNoSecret(res);
  }
  assert.equal(fetch.calls.length, 2);
  const again = await speech(app, EN);
  assert.equal(again.status, 200);
  assert.equal(again.headers['x-acclivitas-audio'], 'cache');
  assert.equal(fetch.calls.length, 2, 'repetir não chama o provedor');
  assert.equal(fs.readdirSync(cacheDir).filter(f => f.endsWith('.mp3')).length, 2);
  assert.equal(fs.readdirSync(cacheDir).filter(f => f.endsWith('.tmp')).length, 0);
});

test('cache gerado continua disponível sem chave e sem rede', async () => {
  const cacheDir = tmp();
  const first = await start({ fetch: fakeFetch(), config: CONFIG, cacheDir });
  assert.equal((await speech(first, FR)).status, 200);
  const offline = fakeFetch(() => { throw new Error('sem rede'); });
  const app = await start({ fetch: offline, config: {}, cacheDir });
  const res = await speech(app, FR);
  assert.equal(res.status, 200);
  assert.equal(res.headers['x-acclivitas-audio'], 'cache');
  assert.deepEqual(res.body, MP3);
  assert.equal(offline.calls.length, 0);
  assert.equal((await speech(app, EN)).status, 503, 'frase sem cache ainda exige configuração');
});

test('pedidos simultâneos da mesma frase fazem uma única chamada; frases diferentes respeitam o limite', async () => {
  let release;
  const gate = new Promise(resolve => { release = resolve; });
  const fetch = fakeFetch(async () => { await gate; return new Response(MP3, { headers: { 'Content-Type': 'audio/mpeg' } }); });
  const app = await start({ fetch, config: CONFIG, maxConcurrent: 1 });
  const same = [speech(app, EN), speech(app, EN), speech(app, EN)];
  while (fetch.calls.length < 1) await new Promise(resolve => setImmediate(resolve));
  const busy = await speech(app, FR);
  assert.equal(busy.status, 429);
  assert.equal(json(busy).error, 'busy');
  release();
  const results = await Promise.all(same);
  assert.deepEqual(results.map(r => r.status), [200, 200, 200]);
  for (const r of results) assert.deepEqual(r.body, MP3);
  assert.equal(fetch.calls.length, 1);
});

test('erros do provedor viram mensagens seguras e nada é gravado no cache', async () => {
  const cases = [
    [() => new Response('{"error":"bad key ' + KEY + '"}', { status: 401, headers: { 'Content-Type': 'application/json' } }), 502, 'auth'],
    [() => new Response('denied', { status: 403 }), 502, 'auth'],
    [() => new Response('slow down', { status: 429 }), 503, 'rate-limited'],
    [() => new Response('bad ssml', { status: 400 }), 502, 'rejected'],
    [() => new Response('oops', { status: 500 }), 502, 'unavailable'],
    [() => new Response('{"ok":true}', { status: 200, headers: { 'Content-Type': 'application/json' } }), 502, 'bad-audio'],
    [() => new Response('<html>not audio</html>', { status: 200, headers: { 'Content-Type': 'audio/mpeg' } }), 502, 'bad-audio'],
    [() => new Response(Buffer.alloc(S.MAX_AUDIO + 1, 0xff), { status: 200, headers: { 'Content-Type': 'audio/mpeg' } }), 502, 'bad-audio'],
    [() => { throw new TypeError('network ' + KEY); }, 502, 'unavailable'],
  ];
  for (const [reply, status, error] of cases) {
    const cacheDir = tmp(), fetch = fakeFetch(reply);
    const app = await start({ fetch, config: CONFIG, cacheDir });
    const res = await speech(app, EN);
    assert.equal(res.status, status, error);
    assert.equal(json(res).error, error);
    assertNoSecret(res);
    assert.deepEqual(fs.existsSync(cacheDir) ? fs.readdirSync(cacheDir) : [], [], `${error}: sem cache`);
    await speech(app, EN);
    assert.equal(fetch.calls.length, 2, `${error}: falha não é reaproveitada como áudio`);
  }
});

test('prazo do provedor: a chamada é abortada e responde 504', async () => {
  const fetch = fakeFetch((n, init) => new Promise((resolve, reject) => init.signal.addEventListener('abort', () => reject(new DOMException('aborted', 'AbortError')))));
  const app = await start({ fetch, config: CONFIG, timeoutMs: 30 });
  const res = await speech(app, EN);
  assert.equal(res.status, 504);
  assert.equal(json(res).error, 'timeout');
  assert.equal(fetch.calls[0].init.signal.aborted, true);
});

test('pedido aceita só o localizador: texto, tipos, tamanho, mídia, origem e host são validados', async () => {
  const fetch = fakeFetch();
  const app = await start({ fetch, config: CONFIG });
  const origin = `http://127.0.0.1:${app.port}`;
  const cases = [
    [{ ...EN, text: 'Texto arbitrário' }, {}, 400],
    [{ ...EN, url: 'https://exemplo.invalid' }, {}, 400],
    [{ ...EN, step: '0' }, {}, 400],
    [{ ...EN, index: 9 }, {}, 400],
    [{ ...EN, unit: 'en-a1-99' }, {}, 404],
    [{ ...EN, index: 0 }, {}, 404], // CHOICE: não é frase para ouvir
    ['{not json', {}, 400],
    [JSON.stringify({ ...EN, pad: 'x'.repeat(2000) }), {}, 413],
    [EN, { 'Content-Type': 'text/plain' }, 415],
    [EN, { Origin: 'https://site-externo.example' }, 403],
    [EN, { Origin: `http://localhost:${app.port}` }, 403], // Origin diferente do Host usado
    [EN, { Origin: origin, 'Sec-Fetch-Site': 'cross-site' }, 403],
  ];
  for (const [body, headers, status] of cases) assert.equal((await speech(app, body, headers)).status, status, `${JSON.stringify(body).slice(0, 60)} ${JSON.stringify(headers)}`);
  const noOrigin = await request(app, { method: 'POST', path: '/api/audio/speech', body: JSON.stringify(EN), headers: { 'Content-Type': 'application/json' } });
  assert.equal(noOrigin.status, 403);
  assert.equal((await request(app, { path: '/api/audio/speech' })).status, 405);
  assert.equal((await request(app, { path: '/api/audio/status', headers: { Origin: 'https://site-externo.example' } })).status, 403);
  assert.equal((await request(app, { path: '/api/audio/status', headers: { Host: 'evil.example' } })).status, 421);
  assert.equal((await speech(app, EN, { Host: `attacker.example:${app.port}`, Origin: `http://attacker.example:${app.port}` })).status, 421);
  assert.equal(fetch.calls.length, 0, 'nenhum pedido inválido chegou ao provedor');
});

test('arquivos: só a prévia é servida; raiz, docs, testes, segredos, cache e travessias são negados', async () => {
  const app = await start();
  const root = await request(app, { path: '/' });
  assert.equal(root.status, 302);
  assert.equal(root.headers.location, S.ENTRY);
  const page = await request(app, { path: S.ENTRY });
  assert.equal(page.status, 200);
  assert.match(page.headers['content-type'], /^text\/html/);
  assert.match(page.body.toString('utf8'), /learning-audio\.js/);
  assert.equal((await request(app, { path: '/previews/learning-audio.js' })).status, 200);
  assert.equal((await request(app, { path: '/content/pilot-a1-fr-it.js' })).status, 200);
  for (const target of ['/.gitignore', '/../.gitignore', '/previews/../../.gitignore', '/%2e%2e/%2e%2e/.git/config', '/previews/%2e%2e/%2e%2e/%2e%2e/.acclivitas-audio.env',
    '/previews/..%2f..%2f..%2fREADME.md', '/previews/..%5c..%5cREADME.md', '/previews%2fwelcome-motion-prototype.html', '/.acclivitas-audio.env', '/.acclivitas-audio-cache/x.mp3',
    '/tests/audio-server.cjs', '/README.md', '/DESIGN.md', '/preview-completo-proposta-A.zip', '/tools/preview-audio-server.cjs', '/docs/audio-da-previa.md',
    '/previews/.hidden.js', '/previews/%00.js', '/previews/C:/Windows/win.ini', '/previews/%E0%A4%A.js', '/android/app/build.gradle'])
    assert.equal((await request(app, { path: target })).status, 404, target);
  assert.equal((await request(app, { method: 'POST', path: S.ENTRY })).status, 405);
  assert.equal((await request(app, { path: S.ENTRY, headers: { Host: 'evil.example' } })).status, 421);
});

test('configuração: arquivo local simples, só as duas chaves, validação de formato', () => {
  const dir = tmp(), file = path.join(dir, '.acclivitas-audio.env');
  fs.writeFileSync(file, `\uFEFF# comentário\nAZURE_SPEECH_KEY="${KEY}"\nAZURE_SPEECH_REGION=WestEurope\nOUTRA=$(rm -rf /)\n`);
  assert.deepEqual(S.readEnvFile(file), { AZURE_SPEECH_KEY: KEY, AZURE_SPEECH_REGION: 'WestEurope' });
  assert.deepEqual({ ...S.loadConfig(dir, {}) }, { key: KEY, region: 'westeurope', configured: true });
  assert.equal(S.loadConfig(dir, { AZURE_SPEECH_REGION: 'east us' }).configured, false);
  assert.equal(S.normalizeConfig({ key: 'curta', region: REGION }).configured, false);
  assert.equal(S.normalizeConfig({ key: KEY, region: '' }).key, '');
});
