// Runner: node --test design/acclivitas/tests/local-tts.cjs
// Offline: Python/Piper/vozes SIMULADOS. O browser decodifica PCM WAV real; nao prova sintese Piper.
'use strict';
const { test } = require('node:test');
const assert = require('node:assert/strict');
const { completeTeaching } = require('./pedagogy-test-helpers.cjs');
const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');
const crypto = require('node:crypto');
const { EventEmitter } = require('node:events');
const { spawnSync } = require('node:child_process');
const { chromium } = require('playwright');
const P = require('../../../tools/local-tts-piper.cjs');
const S = require('../../../tools/preview-audio-server.cjs');
const A = require('../previews/learning-audio.js');
const ROOT = path.resolve(__dirname, '../../..');
const EN = { language: 'en', level: 'A1', unit: 'en-a1-01', step: 0, index: 1 };
const TEXT = 'Hi, I am Leo, your classmate.';
const hash = b => crypto.createHash('sha256').update(b).digest('hex');

function wav(seconds = 0.1) {
  const size = Math.round(22050 * seconds) * 2, b = Buffer.alloc(44 + size);
  b.write('RIFF'); b.writeUInt32LE(b.length - 8, 4); b.write('WAVEfmt ', 8);
  b.writeUInt32LE(16, 16); b.writeUInt16LE(1, 20); b.writeUInt16LE(1, 22);
  b.writeUInt32LE(22050, 24); b.writeUInt32LE(44100, 28); b.writeUInt16LE(2, 32); b.writeUInt16LE(16, 34);
  b.write('data', 36); b.writeUInt32LE(size, 40);
  // Sinal curto deterministico; nao e voz neural.
  for (let i = 0; i < size / 2; i++) b.writeInt16LE(Math.round(100 * Math.sin(i / 20)), 44 + 2 * i);
  return b;
}
function fixture(t, options = {}) {
  const root = fs.mkdtempSync(path.join(os.tmpdir(), 'acclivitas-piper-'));
  t.after(() => fs.rmSync(root, { recursive: true, force: true }));
  const install = path.join(root, P.INSTALL_DIR), runtime = path.join(install, 'runtime', 'Scripts');
  fs.mkdirSync(runtime, { recursive: true });
  const config = { v: 1, engine: 'piper', runtimeVersion: '1.8.0', pythonPath: path.join(runtime, 'python.exe'), voices: {} };
  fs.writeFileSync(config.pythonPath, 'test-only: never executed');
  const receipt = path.join(runtime, 'acclivitas-runtime.json');
  fs.writeFileSync(receipt, JSON.stringify({ pythonPath: config.pythonPath, piper: '1.8.0', onnxruntime: '1.31.1' }));
  for (const p of ['piper/__main__.py', 'onnxruntime/__init__.py']) {
    const file = path.join(install, 'runtime', 'Lib', 'site-packages', p);
    fs.mkdirSync(path.dirname(file), { recursive: true }); fs.writeFileSync(file, '# simulated package');
  }
  for (const [lang, id] of Object.entries(P.APPROVED)) {
    const dir = path.join(install, 'voices', lang); fs.mkdirSync(dir, { recursive: true });
    const modelPath = path.join(dir, `${id}.onnx`), configPath = `${modelPath}.json`, cardPath = path.join(dir, 'MODEL_CARD');
    fs.writeFileSync(modelPath, `fake:${id}`); fs.writeFileSync(configPath, '{}'); fs.writeFileSync(cardPath, 'test fixture');
    config.voices[lang] = { id, modelPath, configPath, cardPath, sha256: hash(`fake:${id}`) };
  }
  const calls = [], children = [];
  let reply = (child, args) => { fs.writeFileSync(args[args.indexOf('-f') + 1], options.wav || wav()); child.emit('close', 0); };
  const spawn = (python, args, opts) => {
    const child = new EventEmitter(); child.stdout = new EventEmitter(); child.stderr = new EventEmitter(); child.kills = [];
    child.kill = signal => { child.kills.push(signal); setImmediate(() => child.emit('close', null)); return true; };
    calls.push({ python, args, opts }); children.push(child);
    setImmediate(() => reply(child, args));
    return child;
  };
  const adapter = P.createPiperAdapter({ root, config, spawn, timeoutMs: 2000, killGraceMs: 10, ...options.adapter });
  return { root, install, config, receipt, adapter, calls, children, setReply: fn => { reply = fn; } };
}
async function start(t, f, opts = {}) {
  const cacheDir = path.join(f.root, 'cache');
  const app = S.createAudioServer({ root: ROOT, cacheDir, provider: 'piper', localTts: f.adapter,
    fetch: () => { throw new Error('Azure/network must never be called'); }, ...opts });
  await app.listen(0); t.after(() => app.close()); return app;
}
const base = app => `http://127.0.0.1:${app.port}`;
const speech = (app, locator = EN) => fetch(`${base(app)}/api/audio/speech`, { method: 'POST',
  headers: { Origin: base(app), 'Content-Type': 'application/json' }, body: JSON.stringify(locator) });

test('WAV: valida RIFF inteiro, PCM, tamanhos, alinhamento e chunks finais', () => {
  const good = wav(); assert.ok(P.parseWav(good));
  for (const b of [Buffer.from('not audio'), good.subarray(0, -1)]) assert.equal(P.parseWav(b), null);
  for (const [offset, value] of [[4, 1], [16, 999999], [24, 0], [28, 1], [40, 999999]]) {
    const b = Buffer.from(good); b.writeUInt32LE(value, offset); assert.equal(P.parseWav(b), null, String(offset));
  }
  const b = Buffer.concat([good, Buffer.from('x')]); b.writeUInt32LE(b.length - 8, 4);
  assert.equal(P.parseWav(b), null, 'lixo final nao ignorado');
});

test('config ausente/recibo ausente/voz ausente e selecao fixa sem caminhos externos', async t => {
  const f = fixture(t);
  const empty = P.createPiperAdapter({ root: f.root });
  assert.deepEqual(empty.status().missing, ['en', 'es', 'fr', 'it', 'de']);
  await assert.rejects(empty.synthesize('en', 'Hi'), { code: 'local-not-installed' });
  assert.equal(f.adapter.status().configured, true);
  assert.deepEqual(Object.values(P.APPROVED), ['en_US-ljspeech-medium', 'es_ES-davefx-medium', 'fr_FR-siwis-medium', 'it_IT-serena-medium', 'de_DE-thorsten-medium']);
  for (const field of ['modelPath', 'configPath', 'cardPath']) {
    const v = f.config.voices.fr, old = v[field]; v[field] = path.join(f.root, path.basename(old));
    fs.writeFileSync(v[field], 'outside install');
    assert.ok(f.adapter.status().missing.includes('fr')); v[field] = old;
  }
  const id = f.config.voices.fr.id; f.config.voices.fr.id = 'en_US-lessac-medium';
  await assert.rejects(f.adapter.synthesize('fr', 'Bonjour'), { code: 'local-voice-missing' }); f.config.voices.fr.id = id;
  const model = f.config.voices.fr.modelPath; fs.unlinkSync(model);
  await assert.rejects(f.adapter.synthesize('fr', 'Bonjour'), { code: 'local-voice-missing' });
  fs.unlinkSync(f.receipt); assert.equal(f.adapter.status().runtime, false);
  await assert.rejects(f.adapter.synthesize('__proto__', 'x'), { code: 'local-not-installed' });
  assert.equal(f.calls.length, 0);
});

test('config administrativo UTF8/BOM, hashes opcionais e import ausente nao fica pronto', t => {
  const f = fixture(t);
  fs.writeFileSync(path.join(f.root, P.CONFIG_FILE), '\ufeff' + JSON.stringify(f.config));
  const local = P.createPiperAdapter({ root: f.root }); assert.equal(local.status().configured, true);
  delete f.config.voices.en.sha256;
  assert.equal(f.adapter.identity('en').model, hash(`fake:${P.APPROVED.en}`));
  fs.unlinkSync(path.join(f.install, 'runtime', 'Lib', 'site-packages', 'piper', '__main__.py'));
  assert.equal(local.status().runtime, false);
});

test('spawn sem shell, UTF8, texto Unicode exato apos --, uma geracao e limpeza privada', async t => {
  const f = fixture(t); const text = 'Élève: "ciao" & $(noop); --model 漢字 — mañana!';
  const out = await f.adapter.synthesize('fr', text); assert.ok(P.parseWav(out));
  const { python, args, opts } = f.calls[0];
  assert.equal(python, f.config.pythonPath); assert.equal(opts.shell, false); assert.equal(opts.windowsHide, true);
  assert.deepEqual(opts.stdio, ['ignore', 'pipe', 'pipe']); assert.equal(opts.env.PYTHONUTF8, '1');
  assert.deepEqual(args.slice(0, 7), ['-I', '-X', 'utf8', '-m', 'piper', '-m', f.config.voices.fr.modelPath]);
  assert.deepEqual(args.slice(-2), ['--', text]); assert.equal(args.length, 11);
  assert.equal(path.isAbsolute(args[8]), true); assert.equal(fs.existsSync(args[8]), false);
  assert.deepEqual(fs.readdirSync(path.join(f.install, 'tmp')), []);
  await assert.rejects(f.adapter.synthesize('pt', text), { code: 'local-voice-missing' });
  for (const bad of ['', 'x\0y', 'a'.repeat(4001)]) await assert.rejects(f.adapter.synthesize('en', bad), { code: 'local-failed' });
});

test('timeout mata somente o proprio filho; concorrencia sem fila; stderr limitado', async t => {
  const f = fixture(t, { adapter: { timeoutMs: 20 } }); f.setReply(() => {});
  const job = f.adapter.synthesize('en', 'one');
  await assert.rejects(f.adapter.synthesize('fr', 'deux'), { code: 'busy' });
  await assert.rejects(job, { code: 'timeout' });
  assert.equal(f.children.length, 1); assert.equal(f.children[0].kills.length, 1); assert.equal(f.adapter.busy, false);
  f.setReply(child => child.stderr.emit('data', Buffer.alloc(65537)));
  await assert.rejects(f.adapter.synthesize('en', 'two'), { code: 'local-failed' });
  assert.equal(f.children[1].kills.length, 1);
});

test('WAV ausente/corrompido ou exitcode falho nunca vira sucesso', async t => {
  const f = fixture(t);
  for (const reply of [child => child.emit('close', 0), (child, args) => { fs.writeFileSync(args[8], 'broken'); child.emit('close', 0); }, child => child.emit('close', 7)]) {
    f.setReply(reply); await assert.rejects(f.adapter.synthesize('en', 'Hi'), error => ['bad-audio', 'local-failed'].includes(error.code));
  }
  assert.deepEqual(fs.readdirSync(path.join(f.install, 'tmp')), []);
});

test('default local mesmo com chave Azure; 503 especifico sem fetch nem vazamento', async t => {
  const f = fixture(t); fs.unlinkSync(f.receipt);
  assert.equal(S.resolveProvider(undefined, { AZURE_SPEECH_KEY: 'k'.repeat(32) }), 'piper');
  assert.equal(S.resolveProvider(undefined, { ACCLIVITAS_TTS_PROVIDER: 'azure' }), 'azure');
  const app = await start(t, f, { config: { key: 'k'.repeat(32), region: 'westeurope' } });
  assert.equal(app.provider, 'piper');
  const st = await (await fetch(`${base(app)}/api/audio/status`)).json();
  assert.equal(st.provider, 'piper'); assert.equal(st.configured, false);
  const res = await speech(app), body = await res.json(); assert.equal(res.status, 503);
  assert.equal(body.error, 'local-not-installed'); assert.match(body.message, /vozes locais/);
  assert.ok(!JSON.stringify({ st, body }).includes(f.root)); assert.equal(app.stats.upstreamCalls, 0);
});

test('HTTP WAV, deduplicacao, cache offline antes do runtime e versoes separadas', async t => {
  const f = fixture(t), app = await start(t, f);
  f.setReply((child, args) => setTimeout(() => { fs.writeFileSync(args[8], wav()); child.emit('close', 0); }, 30));
  const pair = await Promise.all([speech(app), speech(app)]);
  for (const res of pair) { assert.equal(res.status, 200); assert.equal(res.headers.get('content-type'), 'audio/wav'); assert.ok(P.parseWav(Buffer.from(await res.arrayBuffer()))); }
  assert.equal(f.calls.length, 1);
  const identity = f.adapter.identity('en'), key = S.localCacheKey(TEXT, identity);
  for (const change of [{ provider: 'azure' }, { model: 'b'.repeat(64) }, { runtime: 'next' }, { voice: P.APPROVED.fr }, { rate: 'other' }, { format: 'mp3' }])
    assert.notEqual(key, S.localCacheKey(TEXT, { ...identity, ...change }));
  assert.notEqual(key, S.cacheKey(TEXT, S.VOICES.en));
  fs.unlinkSync(f.receipt); fs.unlinkSync(f.config.voices.en.modelPath);
  const cached = await speech(app); assert.equal(cached.status, 200); assert.equal(cached.headers.get('x-acclivitas-audio'), 'cache'); await cached.arrayBuffer();
  f.config.voices.en.sha256 = 'b'.repeat(64);
  const changed = await speech(app); assert.equal(changed.status, 503); assert.equal((await changed.json()).error, 'local-not-installed');
  assert.equal(f.calls.length, 1); assert.equal(app.stats.upstreamCalls, 0);
});

test('HTTP voz ausente/erro/corrupto nao cacheia nem revela logs', async t => {
  const f = fixture(t), app = await start(t, f);
  delete f.config.voices.en;
  let res = await speech(app); assert.equal(res.status, 503); assert.equal((await res.json()).error, 'local-voice-missing');
  f.config.voices.en = { ...f.config.voices.fr, id: P.APPROVED.en }; // slot trocado continua invalido
  res = await speech(app); assert.equal(res.status, 503); await res.arrayBuffer();
  const g = fixture(t); const bad = await start(t, g, { cacheDir: path.join(g.root, 'bad-cache') });
  g.setReply((child, args) => { fs.writeFileSync(args[8], 'broken'); child.stderr.emit('data', Buffer.from('secret internal path')); child.emit('close', 0); });
  res = await speech(bad); assert.equal(res.status, 502); assert.deepEqual(await res.json(), { error: 'bad-audio', message: 'A voz local gerou um áudio inválido.' });
  assert.equal(fs.existsSync(bad.cacheDir), false);
});

test('setup PowerShell: argumentos nativos exatos e exitcode, sem Python/rede/instalacao', () => {
  const expected = [
    'import m;print(m.version("piper-tts"))', 'café «voix» 漢字 😀',
    'C:\\pasta com espaço\\', "apóstrofo ' e aspas \"duplas\"", '',
    ' ', 'tab\taqui', 'linha\nseguinte', '\\', '\\\\',
    'barra\\"aspas', 'barras\\\\"aspas', '"', '"fim\\',
    '$(throw "nao executar"); & | > %PATH%'
  ];
  const command = `
    $ErrorActionPreference = 'Stop'
    [Console]::OutputEncoding = New-Object Text.UTF8Encoding $false
    $tokens = $null; $errors = $null
    $ast = [System.Management.Automation.Language.Parser]::ParseFile($env:ACCLIVITAS_PARSE_FILE, [ref]$tokens, [ref]$errors)
    if ($errors.Count) { throw 'Erros de sintaxe no instalador' }
    $defs = $ast.FindAll({param($n) $n -is [System.Management.Automation.Language.FunctionDefinitionAst]}, $false)
    foreach ($def in $defs) { Invoke-Expression $def.Extent.Text }
    $PyExe = $env:ACCLIVITAS_TEST_EXECUTABLE
    $cases = ConvertFrom-Json -InputObject $env:ACCLIVITAS_ARGUMENT_CASES
    $nativeArgs = @('-e', 'process.stdout.write(JSON.stringify(process.argv.slice(1)))') + @($cases)
    Invoke-Py $nativeArgs
    $failed = $false
    try { Invoke-Py @('-e', 'process.stderr.write(String.fromCharCode(120));process.exit(7)') | Out-Null }
    catch { if ($_.Exception.Message -like 'Python falhou (7):*') { $failed = $true } else { throw } }
    if (-not $failed) { throw 'Exitcode nao propagado' }
    $lines = @(Invoke-Py @('-e', 'process.stderr.write(String.fromCharCode(120).repeat(131072));process.stdout.write(String.fromCharCode(97,10,98,10))'))
    if ($lines.Count -ne 2 -or $lines[0] -ne 'a' -or $lines[1] -ne 'b') { throw 'Saida de probe/freeze alterada' }
  `;
  const run = spawnSync('powershell.exe', ['-NoProfile', '-NonInteractive', '-Command', command], {
    shell: false, windowsHide: true, encoding: 'utf8', timeout: 15000,
    env: { ...process.env, ACCLIVITAS_PARSE_FILE: path.join(ROOT, 'tools', 'setup-local-tts.ps1'),
      ACCLIVITAS_TEST_EXECUTABLE: process.execPath, ACCLIVITAS_ARGUMENT_CASES: JSON.stringify(expected) }
  });
  assert.equal(run.error, undefined); assert.equal(run.status, 0, run.stdout + run.stderr);
  assert.deepEqual(JSON.parse(run.stdout.trim()), expected);
});

test('setup PowerShell: parse offline, sem executar o instalador', () => {
  const script = path.join(ROOT, 'tools', 'setup-local-tts.ps1');
  const command = '$tokens=$null; $errors=$null; [void][System.Management.Automation.Language.Parser]::ParseFile($args[0],[ref]$tokens,[ref]$errors); if($errors.Count){$errors | ForEach-Object {Write-Output $_.Message}; exit 1}';
  // Passa caminho por variavel de ambiente para evitar quoting de -Command em caminhos com espacos.
  const run = spawnSync('powershell.exe', ['-NoProfile', '-NonInteractive', '-Command', command.replace('$args[0]', '$env:ACCLIVITAS_PARSE_FILE')],
    { shell: false, windowsHide: true, encoding: 'utf8', timeout: 15000, env: { ...process.env, ACCLIVITAS_PARSE_FILE: script } });
  assert.equal(run.error, undefined); assert.equal(run.status, 0, run.stdout + run.stderr);
});

async function firstListen(page, lang) {
  { await page.locator('#phone .chapter-card [data-begin]').click(); await completeTeaching(page); }
  const items = await page.evaluate(l => window.coursePreviewUnits[l].A1.steps[0].items.map(i => ({ kind: i.kind, answer: i.accepted[0], text: i.speakText || i.reference })), lang);
  const at = items.findIndex(i => i.kind === 'LISTEN'); assert.ok(at >= 0);
  for (let i = 0; i < at; i++) { await answer(page, items[i].answer); await page.locator('[data-confirm-study]').click(); await page.locator('[data-next-exercise]').click(); }
  return items[at];
}
async function answer(page, text) {
  await completeTeaching(page);
  const options = page.locator('#phone [data-study-answer]');
  if (await options.count()) {
    const texts = await options.locator('span[lang]').allTextContents(); await options.nth(texts.indexOf(text)).click();
  } else await page.locator('#study-text').fill(text);
}
test('browser REAL + server + CLI simulada: WAV playing/end/replay/cancel, input/progresso e instalacao', async t => {
  const f = fixture(t, { wav: wav(1.5) }), app = await start(t, f);
  const browser = await chromium.launch({ headless: true }); t.after(() => browser.close());
  async function open(lang) {
    const ctx = await browser.newContext({ viewport: { width: 390, height: 844 }, reducedMotion: 'reduce' });
    t.after(() => ctx.close());
    await ctx.addInitScript(l => {
      localStorage.setItem('acclivitas.preview.courseSelection.v1', JSON.stringify({ v: 1, language: l, level: 'A1' }));
      window.__spoken = []; window.__media = [];
      Object.defineProperty(window, 'speechSynthesis', { configurable: true, value: { getVoices: () => [{ name: 'English', lang: 'en-US' }, { name: 'Portuguese', lang: 'pt-BR' }], addEventListener() {}, cancel() {}, speak(u) { window.__spoken.push(u.lang); } } });
      // Mantem Audio/HTMLAudioElement e play nativos. Observa os eventos reais do elemento fora do DOM.
      const play = HTMLMediaElement.prototype.play;
      HTMLMediaElement.prototype.play = function (...args) {
        window.__audio = this;
        for (const event of ['playing', 'ended', 'pause', 'error']) this.addEventListener(event, () => window.__media.push(event));
        return play.apply(this, args);
      };
    }, lang);
    const page = await ctx.newPage(); page.setDefaultTimeout(15000);
    const errors = []; page.on('pageerror', e => errors.push(e.message));
    await page.goto(`${base(app)}${S.ENTRY}?variant=A&scene=languages&embed=1`);
    const item = await firstListen(page, lang); return { page, item, errors };
  }
  const { page, item, errors } = await open('en');
  await answer(page, item.answer);
  const stored = await page.evaluate(() => JSON.stringify({ ...localStorage }));
  const chosen = () => page.evaluate(() => document.querySelector('#study-text')?.value || document.querySelector('[data-study-answer][aria-pressed="true"] span[lang]')?.textContent);
  const button = page.locator('#phone [data-play]');
  await button.click();
  await page.waitForFunction(() => window.__media.includes('playing'));
  assert.equal(await page.evaluate(() => window.__audio instanceof HTMLAudioElement), true);
  assert.equal(await page.locator('[data-audio-credit]').textContent(), A.MESSAGES.aiCredit);
  await page.waitForFunction(() => window.__media.includes('ended'));
  assert.equal(await page.locator('[data-play-text]').textContent(), 'Ouvir de novo');
  assert.equal(await chosen(), item.answer); assert.equal(await page.evaluate(() => JSON.stringify({ ...localStorage })), stored);
  await button.click(); await page.waitForFunction(() => window.__media.filter(e => e === 'playing').length >= 2);
  assert.equal(f.calls.length, 1, 'replay reaproveita WAV');
  await page.evaluate(() => window.dispatchEvent(new Event('pagehide')));
  assert.equal(await page.evaluate(() => window.__audio.paused), true);
  assert.equal(await page.locator('[data-audio-status]').textContent(), '');
  assert.equal(await chosen(), item.answer); assert.equal(await page.locator('.audio-transcript').count(), 0);
  assert.deepEqual(await page.evaluate(() => window.__spoken), []); assert.deepEqual(errors, []);
  fs.unlinkSync(f.receipt);
  const fr = await open('fr'); await fr.page.locator('[data-play]').click();
  await fr.page.waitForFunction(() => document.querySelector('[data-audio-status]').textContent.includes('vozes locais ainda precisam'));
  await fr.page.locator('.audio-transcript').waitFor();
  assert.equal(await fr.page.locator('.audio-transcript').textContent(), fr.item.text);
  assert.deepEqual(await fr.page.evaluate(() => window.__spoken), [], 'FR nunca usa EN/PT'); assert.deepEqual(fr.errors, []);
  fs.writeFileSync(f.receipt, JSON.stringify({ pythonPath: f.config.pythonPath, piper: '1.8.0', onnxruntime: '1.31.1' }));
  fs.unlinkSync(f.config.voices.fr.modelPath);
  const missing = await open('fr'); await missing.page.locator('[data-play]').click();
  await missing.page.waitForFunction(() => document.querySelector('[data-audio-status]').textContent.includes('A voz local em francês ainda precisa'));
  await missing.page.locator('.audio-transcript').waitFor();
  assert.deepEqual(await missing.page.evaluate(() => window.__spoken), []);
});
