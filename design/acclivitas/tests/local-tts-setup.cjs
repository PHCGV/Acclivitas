// Runner: node --test design/acclivitas/tests/local-tts-setup.cjs
// OFFLINE: bytes e processos Python/Piper simulados. Não instala nem prova síntese neural real.
'use strict';
const { test } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');
const crypto = require('node:crypto');
const { spawnSync } = require('node:child_process');
const S = require('../../../tools/setup-local-tts.cjs');
const P = require('../../../tools/local-tts-piper.cjs');
const ROOT = path.resolve(__dirname, '../../..');
const SHA = 'a'.repeat(40), HF = 'https://huggingface.co', REPO = 'rhasspy/piper-voices';
const CONFIG = '.acclivitas-local-tts.json', PRIVATE = '.acclivitas-tts-local';
const put = (file, bytes) => { fs.mkdirSync(path.dirname(file), { recursive: true }); fs.writeFileSync(file, bytes); return file; };
const sha256 = bytes => crypto.createHash('sha256').update(bytes).digest('hex');
const blob = bytes => crypto.createHash('sha1').update(`blob ${bytes.length}\0`).update(bytes).digest('hex');
// Estrutura das seções Training REAIS descritas pelo líder (16/11), em texto próprio e curto, sem copiar os cartões:
// link "See:", parágrafos, qualificadores, notas de inferência e linha Requires.
const TRAINING = {
  en: 'See: [training notes](https://example.test/notes/voice)\n\nA single-speaker voice exported for medium quality. Trained from scratch for 1000 epochs on the full dataset, then exported to ONNX.\n',
  es: 'Finetuned from the rdh base model (medium quality) for 2000 epochs, using a filtered subset of utterances.\n\nFor inference, a lower noise_scale such as 0.333 is suggested.\n\nRequires piper-tts >= 1.3.0\n',
  fr: 'Finetuned from the U.S. English hifi_tts_92 base model.\nSome utterances were left out after alignment checks.\n\nRequires piper-tts >= 1.3.0\n',
  it: 'Trained from scratch.\n',
  de: 'Finetuned from the rdh base model, keeping the original phoneme set. Training used the single speaker recordings only.\n\nInference: noise_scale 0.333, noise_w 0.333.\n\nRequires piper-tts >= 1.3.0\n',
  'base-rdh': 'Trained from scratch with MRD/SDP enabled.\nUtterances were filtered by duration and alignment score.\n\nInference: noise_scale 0.333.\n\nRequires piper-tts >= 1.3.0\n',
  'base-hifi': 'Trained from scratch with MRD/SDP.\n',
};
const card = (v, training, license = v.license) =>
  `# Model card for ${v.id}\n\n* Quality: medium\n\n## Dataset\n\n* URL: https://example.test/dataset\n* License: ${license}\n\n## Training\n\n${training}`;
function temporary(t) {
  const root = fs.mkdtempSync(path.join(os.tmpdir(), 'acclivitas-voz-é-'));
  t.after(() => fs.rmSync(root, { recursive: true, force: true }));
  put(path.join(root, 'tools', 'preview-audio-server.cjs'), '// fixture only');
  fs.mkdirSync(path.join(root, 'design', 'acclivitas'), { recursive: true });
  return root;
}
function inventory(root) {
  const list = [];
  function visit(dir) {
    for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
      const file = path.join(dir, entry.name);
      list.push([path.relative(root, file), entry.isDirectory() ? 'directory' : sha256(fs.readFileSync(file))]);
      if (entry.isDirectory()) visit(file);
    }
  }
  visit(root); return list;
}
function fixture(t, options = {}) {
  const root = temporary(t), install = path.join(root, PRIVATE), configFile = path.join(root, CONFIG);
  const previous = '{"previous":"configuração preservada"}\n';
  put(configFile, previous);
  const sentinel = put(path.join(install, 'previous-snapshot', 'untouched.onnx'), 'old model never replaced');
  if (!options.newPython) put(path.join(install, 'python', 'python.exe'), 'fixture: not an executable');
  const bytes = new Map(), trees = new Map(), fetches = [], calls = [], logs = [], signatures = [];
  const installerBytes = Buffer.from('fixture Python EXE: not executable');
  bytes.set(S.PYTHON_URL, installerBytes);
  for (const [name, url] of S.LICENSES) bytes.set(url, Buffer.from(name.startsWith('CC0') ? 'Creative Commons CC0 1.0 Universal legal text fixture' : 'Creative Commons Attribution 4.0 International legal text fixture'));
  const resolveUrl = (v, name) => `${HF}/${REPO}/resolve/${SHA}/${v.dir}/${name}`;
  function setFile(v, name, content, lfs = false) {
    content = Buffer.from(content); bytes.set(resolveUrl(v, name), content);
    const entry = { type: 'file', path: `${v.dir}/${name}`, size: content.length, oid: blob(content) };
    if (lfs) entry.lfs = { oid: sha256(content), sha256: sha256(content), size: content.length };
    let tree = trees.get(v.lang);
    if (!tree) trees.set(v.lang, tree = []);
    const index = tree.findIndex(e => e.path === entry.path);
    if (index < 0) tree.push(entry); else tree[index] = entry;
    return entry;
  }
  for (const v of [...S.VOICES, ...S.BASES]) {
    setFile(v, 'MODEL_CARD', card(v, TRAINING[v.lang]));
    if (!v.cardOnly) {
      setFile(v, `${v.id}.onnx.json`, JSON.stringify({ language: { code: v.locale }, dataset: v.dataset }));
      setFile(v, `${v.id}.onnx`, Buffer.concat([Buffer.from([8, 1, 18, 4]), Buffer.from(`fixture-model-${v.id}`)]), true);
    }
  }
  const control = { revision: SHA, version: '3.14.10', bits: 64, signature: { Status: 'Valid', Subject: 'CN=Python Software Foundation, O=Python Software Foundation, C=US' } };
  async function fetch(url, opts) {
    fetches.push({ url, opts });
    assert.equal(new URL(url).protocol, 'https:');
    assert.equal(opts.redirect, 'manual');
    if (url === `${HF}/api/models/${REPO}`) return Response.json({ sha: control.revision });
    for (const v of [...S.VOICES, ...S.BASES]) {
      if (url === `${HF}/api/models/${REPO}/tree/${SHA}/${v.dir}`) return Response.json(trees.get(v.lang));
    }
    assert.ok(bytes.has(url), `unexpected URL: ${url}`);
    const contentType = url.endsWith('.onnx.json') ? 'application/json' : url.endsWith('MODEL_CARD') || url.endsWith('.txt') ? 'text/plain' : 'application/octet-stream';
    return new Response(bytes.get(url), { headers: { 'content-type': contentType, 'content-length': String(bytes.get(url).length) } });
  }
  async function run(exe, args, opts) {
    calls.push({ exe, args, opts });
    assert.equal(opts.shell, false); assert.equal(opts.windowsHide, true);
    const result = stdout => ({ code: 0, stdout: typeof stdout === 'string' ? stdout : JSON.stringify(stdout), stderr: '' });
    if (path.basename(exe).toLowerCase() === 'reg.exe') {
      if (control.registry) return control.registry(exe, args);
      return { code: 1, stdout: '', stderr: 'ERROR: The system was unable to find the specified registry key or value.' };
    }
    if (exe.endsWith(`python-3.14.10-amd64.exe`)) {
      put(path.join(install, 'python', 'python.exe'), 'fixture: Python installation simulated');
      return result('');
    }
    if (args[1] === '-c') {
      const op = args.at(-1);
      if (op === 'version') return result({ version: control.version, bits: control.bits });
      if (op === 'probe') return result({ piper: control.piper || '1.8.0', onnxruntime: '1.31.1', pythonPath: exe });
      if (op === 'licenses') return result([path.join(path.dirname(path.dirname(exe)), 'Lib', 'site-packages', 'piper_tts-1.8.0.dist-info', 'licenses', 'LICENSE.md')]);
      assert.fail(`unknown Python helper ${op}`);
    }
    if (args.includes('venv')) { put(path.join(args.at(-1), 'Scripts', 'python.exe'), 'fixture venv Python'); return result(''); }
    if (args.includes('install')) {
      if (control.pipFail) return { code: 9, stdout: '', stderr: 'private failure output; do not log this' };
      const packages = path.join(path.dirname(path.dirname(exe)), 'Lib', 'site-packages');
      for (const f of ['piper/__main__.py', 'onnxruntime/__init__.py', 'piper_tts-1.8.0.dist-info/licenses/LICENSE.md']) put(path.join(packages, f), '# fixture package / GPL license');
      put(args[args.indexOf('--report') + 1], '{"fixture":true}');
      return result('');
    }
    if (args.includes('freeze')) return result('piper-tts==1.8.0\nonnxruntime==1.31.1\n');
    if (args.includes('piper') && args.includes('--help')) return result('fixture CLI help');
    assert.fail(`unknown process arguments: ${JSON.stringify(args)}`);
  }
  const installerOptions = { root, platform: 'win32', arch: 'x64', nodeVersion: '22.0.0', fetch, run,
    signature: async file => { signatures.push(file); return control.signature; }, log: line => logs.push(line) };
  const installer = S.createInstaller(installerOptions);
  const preserved = () => { assert.equal(fs.readFileSync(configFile, 'utf8'), previous); assert.equal(fs.readFileSync(sentinel, 'utf8'), 'old model never replaced'); };
  return { root, install, configFile, previous, sentinel, bytes, trees, fetches, calls, logs, signatures, control, installerBytes,
    installerOptions, installer, setFile, resolveUrl, preserved };
}

test('CLI --plan e require reais: sem mutação, rede ou processos externos', t => {
  const root = temporary(t);
  const script = put(path.join(root, 'tools', 'setup-local-tts.cjs'), fs.readFileSync(path.join(ROOT, 'tools', 'setup-local-tts.cjs')));
  // Executado somente pelo runner. Instrumentação falha se plan/require tentar escrever/baixar/spawn.
  const preload = put(path.join(root, 'guard.cjs'), `
    const fs = require('node:fs');
    const fail = () => { throw new Error('SIDE EFFECT FORBIDDEN'); };
    for (const method of ['writeFileSync','writeFile','mkdirSync','mkdir','renameSync','rename','rmSync','rm','unlinkSync','unlink','copyFileSync','copyFile','createWriteStream']) fs[method] = fail;
    for (const method of ['writeFile','mkdir','rename','rm','unlink','copyFile','open']) fs.promises[method] = fail;
    for (const method of ['spawn','spawnSync','exec','execSync','execFile','execFileSync','fork']) require('node:child_process')[method] = fail;
    globalThis.fetch = fail;
    require('node:http').request = fail; require('node:https').request = fail;
    require('node:net').Socket.prototype.connect = fail;
  `);
  const before = inventory(root);
  for (const args of [[script, '--plan'], ['-e', `require(${JSON.stringify(script)}); process.stdout.write('import-only')`]]) {
    const child = spawnSync(process.execPath, ['--require', preload, ...args], { encoding: 'utf8', shell: false, windowsHide: true, timeout: 10000 });
    assert.equal(child.status, 0, child.stderr);
    assert.match(child.stdout, args[0] === script ? /plano sem instalação\/rede\/processos/ : /import-only/);
    assert.deepEqual(inventory(root), before);
  }
});

test('factory também planeja sem processos/fetch/download; raiz falsa e CLI inválida falham', async t => {
  const root = temporary(t), before = inventory(root);
  const fail = () => assert.fail('plan must not call dependencies');
  const installer = S.createInstaller({ root, fetch: fail, json: fail, download: fail, run: fail, signature: fail });
  assert.match(installer.plan(), /Python 3\.14\.10/); assert.deepEqual(inventory(root), before);
  assert.throws(() => S.createInstaller({ root: path.join(root, 'tools') }).plan());
  await assert.rejects(S.main(['--unknown']), /Uso:/);
});

test('MODEL_CARD: Training em parágrafos reais aceito; URL, negação, base extra e restrições rejeitadas', () => {
  const by = Object.fromEntries([...S.VOICES, ...S.BASES].map(v => [v.lang, v]));
  for (const v of Object.values(by)) assert.doesNotThrow(() => S.validateCard(card(v, TRAINING[v.lang]), v), v.id);
  const accepted = [
    [by.es, '* Finetuned from the rdh base model.\n'],
    [by.de, 'Finetuned from [rdh](https://huggingface.co/rhasspy/piper-voices/tree/main/nl/nl_BE/rdh/medium) base model.\n'],
    [by.fr, 'Finetuned from the en_US-hifi_tts_92-medium base model (Hi-Fi TTS 92, single reader).\n'],
    [by.de, 'Finetuned from the rdh base model (nl_BE-rdh-medium), which was trained from scratch.\n'],
    [by.es, 'Finetuned from the\nrdh base model for 2000 epochs.\n'],
    [by.en, 'The voice, which has no extra speakers, was trained from scratch.\n\nIt can be fine-tuned from other checkpoints later.\n'],
    [by.de, 'Finetuned from the rdh base model.\n\nThe rdh base model was trained from scratch.\n'],
  ];
  for (const [v, training] of accepted) assert.doesNotThrow(() => S.validateCard(card(v, training), v), training);
  const rejected = [
    [by.de, 'Finetuned from the base model linked here: https://huggingface.co/rhasspy/piper-voices/tree/main/nl/nl_BE/rdh/medium\n', /base esperada/],
    [by.es, 'See [base](https://example.test/rdh). Trained on the davefx recordings.\n', /declaração ausente/],
    [by.es, 'Not finetuned from the rdh base model.\n', /negada/],
    [by.de, 'This voice was not trained from scratch; it was finetuned from the rdh base model.\n', /conflita|negada/],
    [by.en, 'Not trained from scratch.\n', /negada/],
    [by.en, 'Requires piper-tts >= 1.3.0\n', /declaração ausente/],
    [by['base-rdh'], 'Inference: noise_scale 0.333.\n\nRequires piper-tts >= 1.3.0\n', /declaração ausente/],
    [by.es, 'Finetuned from the rdh base model and the libritts model.\n', /conflitante/],
    [by.fr, 'Finetuned from the hifi_tts base model.\n', /base esperada|conflitante/],
    [by.fr, 'Finetuned from the rdh base model.\n', /base esperada/],
    [by.es, 'Finetuned from the rdh base model.\n\nTrained from scratch for 500 epochs.\n', /conflita/],
    [by.en, 'Trained from scratch.\nFinetuned from the rdh base model.\n', /esperado treino do zero/],
    [by.it, 'Finetuned from lessac medium.\n', /restrita/],
    [by.de, 'Finetuned from the en_US-ryan-high base model.\n', /restrita/],
    // Achados QA: negação entre parênteses e frase de treino do zero que contradiz a base.
    [by.en, 'This voice was (not) trained from scratch.\n', /negada/],
    [by.es, '(Not) finetuned from the rdh base model.\n', /negada/],
    [by.en, 'Trained from scratch (not really).\n', /negada/],
    [by.de, 'Finetuned from the rdh base model (not used).\n', /negada/],
    [by.de, 'Finetuned from the rdh base model.\n\nUnlike the rdh base, this voice was trained from scratch.\n', /conflita/],
    [by.de, 'Finetuned from the rdh base model.\n\nThis voice and the rdh base were trained from scratch.\n', /conflita/],
    [by.es, 'Finetuned from the rdh base model.\n\nTrained from scratch, like the rdh base.\n', /conflita/],
  ];
  for (const [v, training, error] of rejected) assert.throws(() => S.validateCard(card(v, training), v), error, training);
  for (const [v, license] of [[by.es, 'CC0; CC BY 4.0'], [by.en, 'MIT'], [by.fr, 'CC BY-NC 4.0'], [by.it, 'CC0']]) {
    assert.throws(() => S.validateCard(card(v, TRAINING[v.lang], license), v), /Licença|restrita/, license);
  }
  assert.throws(() => S.validateCard(card(by.en, TRAINING.en).replace('## Training', '## Notes'), by.en), /seção Training/);
});

test('pipeline offline: 5 vozes + 2 bases, revisão única, hashes reais, recibo e contrato ready', async t => {
  const f = fixture(t), config = await f.installer.setup();
  assert.equal(config.v, 1); assert.equal(config.engine, 'piper'); assert.equal(config.revision, SHA);
  assert.equal(config.pythonVersion, '3.14.10-64'); assert.equal(config.runtimeVersion, '1.8.0'); assert.equal(config.onnxruntimeVersion, '1.31.1');
  assert.equal(P.createPiperAdapter({ root: f.root }).status().configured, true);
  assert.deepEqual(Object.keys(config.voices), ['en', 'es', 'fr', 'it', 'de']);
  for (const v of S.VOICES) {
    const entry = config.voices[v.lang];
    assert.equal(entry.id, v.id); assert.equal(entry.license, v.license); assert.equal(entry.chain, v.chain);
    for (const [file, digest] of [['modelPath', 'sha256'], ['configPath', 'configSha256'], ['cardPath', 'cardSha256']]) assert.equal(sha256(fs.readFileSync(entry[file])), entry[digest]);
  }
  const snapshot = path.dirname(path.dirname(config.voices.en.modelPath));
  const provenance = JSON.parse(fs.readFileSync(path.join(snapshot, 'PROVENANCE.json')));
  assert.equal(Object.keys(provenance.entries).length, 7);
  for (const base of S.BASES) assert.equal(provenance.entries[base.lang].cardSha256, sha256(fs.readFileSync(path.join(snapshot, base.lang, 'MODEL_CARD'))));
  for (const [file, digest] of Object.entries(provenance.licenses)) assert.equal(sha256(fs.readFileSync(path.join(snapshot, 'licenses', file))), digest);
  assert.match(fs.readFileSync(path.join(snapshot, 'ATTRIBUTIONS.txt'), 'utf8'), /Cori Samuel[\s\S]*Marco Baccarani[\s\S]*Tatoeba/);
  assert.equal(fs.existsSync(path.join(snapshot, 'reports', 'pip-install.json')), true);
  assert.match(fs.readFileSync(path.join(snapshot, 'reports', 'pip-freeze.txt'), 'utf8'), /piper-tts==1\.8\.0/);
  const receipt = JSON.parse(fs.readFileSync(path.join(path.dirname(config.pythonPath), 'acclivitas-runtime.json')));
  assert.deepEqual(receipt, { pythonPath: config.pythonPath, piper: '1.8.0', onnxruntime: '1.31.1' });
  assert.equal(f.fetches.filter(r => r.url === `${HF}/api/models/${REPO}`).length, 1);
  assert.equal(f.fetches.filter(r => r.url.includes(`/tree/${SHA}/`)).length, 7);
  assert.equal(f.fetches.filter(r => r.url.endsWith('/MODEL_CARD')).length, 7);
  assert.ok(f.fetches.filter(r => r.url.includes('/resolve/')).every(r => r.url.includes(`/resolve/${SHA}/`)));
  const firstModel = f.fetches.findIndex(r => r.url.endsWith('.onnx'));
  assert.ok(f.fetches.slice(0, firstModel).filter(r => r.url.endsWith('/MODEL_CARD')).length === 7);
  assert.ok(f.calls.every(c => c.opts.shell === false && c.opts.windowsHide === true && !c.args.some(a => /\.ps1|ExecutionPolicy/i.test(a))));
  const pip = f.calls.find(c => c.args.includes('install'));
  assert.ok(pip.args.includes('--isolated')); assert.ok(pip.args.includes('--only-binary=:all:'));
  assert.ok(pip.args.includes('piper-tts==1.8.0')); assert.ok(pip.args.includes('onnxruntime==1.31.1'));
  assert.match(pip.exe, /runtime-[^/\\]+[/\\]Scripts[/\\]python\.exe$/);
  assert.equal(f.signatures.length, 0, 'private Python reused, no installer');
  assert.equal(fs.readFileSync(f.sentinel, 'utf8'), 'old model never replaced');
  fs.unlinkSync(path.join(path.dirname(config.pythonPath), 'acclivitas-runtime.json'));
  assert.equal(P.createPiperAdapter({ root: f.root }).status().configured, false, 'receipt is mandatory');
});

test('duas rodadas mantêm snapshots/runtime anteriores e criam VENV novo', async t => {
  const f = fixture(t), first = await f.installer.setup();
  const model = fs.readFileSync(first.voices.fr.modelPath), python = fs.readFileSync(first.pythonPath);
  const second = await f.installer.setup();
  assert.notEqual(first.pythonPath, second.pythonPath); assert.notEqual(first.voices.fr.modelPath, second.voices.fr.modelPath);
  assert.deepEqual(fs.readFileSync(first.voices.fr.modelPath), model); assert.deepEqual(fs.readFileSync(first.pythonPath), python);
});

test('SHA oficial do Python fixo; hash divergente bloqueia assinatura e execução', async t => {
  assert.equal(S.PYTHON_SHA256, '92480239264744fe0386a1bd8275786fefa126e3129e56a68e22b52c73329965');
  const f = fixture(t, { newPython: true });
  await assert.rejects(f.installer.setup(), /SHA-256 do Python divergente/);
  assert.equal(f.signatures.length, 0); assert.ok(!f.calls.some(c => c.exe.endsWith('amd64.exe') || c.args.includes('install')));
  f.preserved();
});

test('certificado inválido ou outro emissor bloqueia EXE, mesmo com hash correto da fixture', async t => {
  for (const sig of [{ Status: 'NotSigned', Subject: '' }, { Status: 'Valid', Subject: 'O=Other Company' }, { Status: 'Valid', Subject: 'O=Python Software Foundation Fake' }]) {
    await t.test(sig.Subject || sig.Status, async t => {
      const f = fixture(t, { newPython: true }); f.control.signature = sig;
      // Digest esperado injetado só na factory; bytes da fixture são realmente verificados com crypto.
      const installer = S.createInstaller({ ...f.installerOptions, pythonSha256: sha256(f.installerBytes) });
      await assert.rejects(installer.setup(), /Assinatura PSF inválida/);
      assert.equal(f.signatures.length, 1); assert.ok(!f.calls.some(c => c.exe.endsWith('amd64.exe'))); f.preserved();
    });
  }
});

test('novo Python simulado: hash+assinatura antes do EXE e argv privado sem admin/PATH/launcher', async t => {
  const f = fixture(t, { newPython: true });
  const installer = S.createInstaller({ ...f.installerOptions, pythonSha256: sha256(f.installerBytes) });
  const config = await installer.setup();
  const call = f.calls.find(c => c.exe.endsWith('amd64.exe'));
  assert.ok(call); assert.equal(f.signatures.length, 1);
  for (const arg of ['/quiet', 'InstallAllUsers=0', 'PrependPath=0', 'Include_launcher=0', 'Include_pip=1', 'Include_test=0', 'Include_doc=0', 'Include_tcltk=0', 'Shortcuts=0', 'AssociateFiles=0']) assert.ok(call.args.includes(arg), arg);
  assert.ok(call.args.includes(`TargetDir=${path.join(f.install, 'python')}`));
  assert.equal(call.opts.shell, false); assert.equal(call.opts.windowsHide, true);
  assert.equal(config.pythonVersion, '3.14.10-64');
});

test('--python externo só cria VENV; pip nunca recebe o Python externo', async t => {
  const f = fixture(t, { newPython: true });
  const external = put(path.join(f.root, 'Python de outro projeto é', 'python.exe'), 'external untouched');
  await f.installer.setup({ python: external });
  assert.ok(f.calls.filter(c => c.exe === external).every(c => c.args.includes('version') || c.args.includes('venv')));
  assert.ok(f.calls.filter(c => c.args.includes('install')).every(c => c.exe !== external));
  assert.equal(fs.readFileSync(external, 'utf8'), 'external untouched');
  assert.ok(!f.fetches.some(c => c.url === S.PYTHON_URL)); assert.equal(fs.existsSync(path.join(f.install, 'python')), false);
});

test('Python incompatível, registro incerto e runtime importado incorreto preservam configuração', async t => {
  for (const which of ['version', 'bits', 'registry', 'probe', 'pip']) await t.test(which, async t => {
    const f = fixture(t, { newPython: which === 'registry' });
    if (which === 'version') f.control.version = '3.13.18';
    if (which === 'bits') f.control.bits = 32;
    if (which === 'registry') f.control.registry = () => ({ code: 1, stdout: '', stderr: 'Access is denied.' });
    if (which === 'probe') f.control.piper = '0.0.0';
    if (which === 'pip') f.control.pipFail = true;
    await assert.rejects(f.installer.setup()); f.preserved();
    assert.ok(!f.calls.some(c => c.exe.endsWith('amd64.exe')));
    assert.ok(!f.logs.join('\n').includes('private failure output'));
  });
});

// Mensagem REAL desta máquina (reg.exe, Windows PT-BR) para HKCU/HKLM 64/32; e a mesma saída
// em cp850 decodificada como UTF-8 (acentos viram U+FFFD), como chega pelo pipe do Node.
const PT_ABSENT = 'ERRO: O sistema não pôde localizar a chave do Registro ou valor especificado.\r\n';
const PT_ABSENT_OEM = 'ERRO: O sistema n�o p�de localizar a chave do Registro ou valor especificado.\r\n';
test('registro PT-BR ausente em HKCU/HKLM 64/32 prossegue só até hash/assinatura do Python', async t => {
  for (const message of [PT_ABSENT, PT_ABSENT_OEM]) await t.test(JSON.stringify(message.slice(14, 26)), async t => {
    // Hash oficial: bytes da fixture divergem; download ocorre, assinatura e EXE nunca.
    const f = fixture(t, { newPython: true });
    f.control.registry = () => ({ code: 1, stdout: '', stderr: message });
    await assert.rejects(f.installer.setup(), /SHA-256 do Python divergente/);
    const queries = f.calls.filter(c => path.basename(c.exe).toLowerCase() === 'reg.exe').map(c => `${c.args[1]} ${c.args.at(-1)}`);
    assert.deepEqual(queries, ['HKCU\\Software\\Python\\PythonCore /reg:64', 'HKCU\\Software\\Python\\PythonCore /reg:32',
      'HKLM\\Software\\Python\\PythonCore /reg:64', 'HKLM\\Software\\Python\\PythonCore /reg:32']);
    assert.equal(f.fetches.filter(r => r.url === S.PYTHON_URL).length, 1); assert.equal(f.signatures.length, 0);
    assert.ok(!f.calls.some(c => c.exe.endsWith('amd64.exe'))); f.preserved();
    // Hash da fixture injetado: chega à assinatura; assinatura inválida bloqueia o EXE.
    const g = fixture(t, { newPython: true });
    g.control.registry = () => ({ code: 1, stdout: '', stderr: message });
    g.control.signature = { Status: 'NotSigned', Subject: '' };
    await assert.rejects(S.createInstaller({ ...g.installerOptions, pythonSha256: sha256(g.installerBytes) }).setup(), /Assinatura PSF inválida/);
    assert.equal(g.signatures.length, 1); assert.ok(!g.calls.some(c => c.exe.endsWith('amd64.exe'))); g.preserved();
  });
});

test('erro desconhecido/acesso negado do registro (EN/PT-BR) nunca vira ausência', async t => {
  const unknown = [
    [1, 'ERRO: Acesso negado.\r\n'], [1, 'Access is denied.'], [1, 'ERRO: Sintaxe inválida.\r\n'],
    [1, 'ERRO: O sistema não pôde localizar o caminho especificado.\r\n'], [5, PT_ABSENT],
  ];
  for (const [code, message] of unknown) await t.test(`${code} ${message.trim()}`, async t => {
    const f = fixture(t, { newPython: true });
    f.control.registry = () => ({ code, stdout: '', stderr: message });
    await assert.rejects(f.installer.setup(), /Não foi possível confirmar ausência/);
    assert.equal(f.fetches.length, 0); assert.equal(f.signatures.length, 0);
    assert.ok(!f.calls.some(c => c.exe.endsWith('amd64.exe'))); f.preserved();
  });
});

test('Python registrado compatível é reutilizado; família ambígua impede instalação', async t => {
  const f = fixture(t, { newPython: true });
  const external = put(path.join(f.root, 'registered', 'python.exe'), 'registered fixture');
  f.control.registry = () => ({ code: 0, stdout: `HKEY_CURRENT_USER\\Software\\Python\\PythonCore\\3.14\\InstallPath\n    ExecutablePath    REG_SZ    ${external}\n`, stderr: '' });
  await f.installer.setup();
  assert.ok(f.calls.some(c => c.exe === external && c.args.includes('venv')));
  const ambiguous = fixture(t, { newPython: true });
  ambiguous.control.registry = () => ({ code: 0, stdout: 'HKEY_CURRENT_USER\\Software\\Python\\PythonCore\\3.14\n', stderr: '' });
  await assert.rejects(ambiguous.installer.setup(), /registrado sem executável/); ambiguous.preserved();
  assert.ok(!ambiguous.fetches.some(c => c.url === S.PYTHON_URL));
});

test('falhas de proveniência/hash/licença/config nunca ativam nem removem a instalação anterior', async t => {
  const cases = {
    'revision inválida': f => { f.control.revision = 'main'; },
    'hash do cartão': f => { f.bytes.set(f.resolveUrl(S.VOICES[0], 'MODEL_CARD'), Buffer.from('corrupt card')); },
    'hash da config': f => { const v = S.VOICES[0], url = f.resolveUrl(v, `${v.id}.onnx.json`), b = Buffer.from(f.bytes.get(url)); b[1] ^= 1; f.bytes.set(url, b); },
    'hash do peso': f => { const v = S.VOICES[0], url = f.resolveUrl(v, `${v.id}.onnx`), b = Buffer.from(f.bytes.get(url)); b[b.length - 1] ^= 1; f.bytes.set(url, b); },
    'LFS conflitante': f => { f.trees.get('en').at(-1).lfs.sha256 = 'b'.repeat(64); },
    'LFS sem hash': f => { const lfs = f.trees.get('en').at(-1).lfs; delete lfs.oid; delete lfs.sha256; },
    'LFS tamanho conflitante': f => { f.trees.get('en').at(-1).lfs.size++; },
    'modelo sem LFS': f => { delete f.trees.get('en').at(-1).lfs; },
    'hash Git ausente': f => { delete f.trees.get('en')[0].oid; },
    'metadata duplicada': f => { f.trees.get('en').push(f.trees.get('en')[0]); },
    'card ausente': f => { f.trees.get('en').shift(); },
    'Missing Training': f => { f.setFile(S.VOICES[0], 'MODEL_CARD', '## Dataset\n* License: public domain\n'); },
    'licença fora do Dataset': f => { f.setFile(S.VOICES[0], 'MODEL_CARD', 'License: public domain\n## Dataset\nMIT\n## Training\nTrained from scratch.\n'); },
    'dataset BY-NC': f => { f.setFile(S.VOICES[0], 'MODEL_CARD', '## Dataset\n* License: public domain; CC BY-NC 4.0\n## Training\nTrained from scratch.\n'); },
    'base BY-SA': f => { f.setFile(S.BASES[0], 'MODEL_CARD', '## Dataset\n* License: CC0; CC BY-SA\n## Training\nTrained from scratch.\n'); },
    'Lessac': f => { f.setFile(S.VOICES[0], 'MODEL_CARD', '## Dataset\n* License: public domain\n## Training\nFine-tuned from lessac.\n'); },
    'ryan': f => { f.setFile(S.VOICES[0], 'MODEL_CARD', '## Dataset\n* License: public domain\n## Training\nFine-tuned from ryan.\n'); },
    'base inesperada': f => { f.setFile(S.VOICES[2], 'MODEL_CARD', '## Dataset\n* License: CC BY 4.0\n## Training\nTrained from scratch.\n'); },
    'locale divergente': f => { const v = S.VOICES[0]; f.setFile(v, `${v.id}.onnx.json`, JSON.stringify({ language: { code: 'fr_FR' } })); },
    'dataset divergente': f => { const v = S.VOICES[0]; f.setFile(v, `${v.id}.onnx.json`, JSON.stringify({ language: { code: v.locale }, dataset: 'lessac' })); },
    'JSON fingindo ONNX com hash válido': f => { const v = S.VOICES[0]; f.setFile(v, `${v.id}.onnx`, '{"error":"not a model"}', true); },
  };
  for (const [name, mutate] of Object.entries(cases)) await t.test(name, async t => {
    const f = fixture(t); mutate(f);
    await assert.rejects(f.installer.setup()); f.preserved();
    assert.equal(fs.readFileSync(f.configFile, 'utf8'), f.previous);
  });
});

test('LFS sha256 sem oid também é aceito e verificado', async t => {
  const f = fixture(t); for (const v of S.VOICES) delete f.trees.get(v.lang).at(-1).lfs.oid;
  await f.installer.setup(); assert.equal(P.createPiperAdapter({ root: f.root }).status().configured, true);
});

test('falha do rename final mantém bytes/config anteriores; sem remoção como fallback', async t => {
  const f = fixture(t), original = fs.renameSync;
  t.mock.method(fs, 'renameSync', (from, to) => {
    if (to === f.configFile) throw Object.assign(new Error('fixture: atomic rename denied'), { code: 'EACCES' });
    return original(from, to);
  });
  await assert.rejects(f.installer.setup(), /atomic rename denied/); f.preserved();
});

test('hardlink da configuração ativa bloqueia antes da rede; junção privada nunca é seguida', async t => {
  const f = fixture(t);
  fs.linkSync(f.configFile, path.join(f.root, 'config-linked.json'));
  await assert.rejects(f.installer.setup(), /Link\/junção/); assert.equal(f.fetches.length, 0); f.preserved();
  const j = fixture(t);
  const saved = path.join(j.root, 'outside-private'); fs.renameSync(j.install, saved);
  try { fs.symlinkSync(saved, j.install, process.platform === 'win32' ? 'junction' : 'dir'); }
  catch (e) { if (['EPERM', 'EACCES', 'ENOTSUP'].includes(e.code)) { t.diagnostic('junção indisponível; hardlink validado'); return; } throw e; }
  const before = inventory(saved);
  await assert.rejects(j.installer.setup(), /Link\/junção/);
  assert.equal(j.fetches.length, 0); assert.deepEqual(inventory(saved), before);
});

test('platform/arquitetura/Node incompatíveis não criam área privada', async t => {
  for (const override of [{ platform: 'linux' }, { arch: 'arm64' }, { nodeVersion: '20.0.0' }]) {
    const root = temporary(t), before = inventory(root);
    await assert.rejects(S.createInstaller({ root, platform: 'win32', arch: 'x64', nodeVersion: '22.0.0', ...override }).setup(), /Windows x64 e Node 22/);
    assert.deepEqual(inventory(root), before);
  }
});

test('Authenticode usa execFile: comando fixo readonly, caminho Unicode/aspas só no ambiente', async () => {
  const file = 'C:\\usuário é\\quoted " & $(noop)\\python.exe';
  const signature = await S.querySignature(file, (exe, args, opts, callback) => {
    assert.ok(exe.endsWith('powershell.exe')); assert.deepEqual(args, ['-NoProfile', '-NonInteractive', '-Command', S.SIGNATURE_SCRIPT]);
    assert.match(S.SIGNATURE_SCRIPT, /Get-AuthenticodeSignature -LiteralPath \$env:/);
    assert.ok(!S.SIGNATURE_SCRIPT.includes(file)); assert.ok(!/ExecutionPolicy|Invoke-Expression|\.ps1/i.test(args.join(' ')));
    assert.equal(opts.env.ACCLIVITAS_PYTHON_INSTALLER, file); assert.equal(opts.shell, false); assert.equal(opts.windowsHide, true);
    callback(null, JSON.stringify({ Status: 'Valid', Subject: 'O=Python Software Foundation' }));
  });
  assert.equal(signature.Status, 'Valid');
  await assert.rejects(S.querySignature(file, (_e, _a, _o, cb) => cb(new Error('fixture failure'))), /não executado/);
});

test('transporte real offline: HTTPS CDN, limites de streaming e rejeição de downgrade', async t => {
  const root = temporary(t), dest = path.join(root, 'download.part'), urls = [];
  const io = S.transport(async url => {
    urls.push(url);
    return urls.length === 1 ? new Response(null, { status: 302, headers: { location: 'https://cdn.example.test/weight' } }) : new Response(Buffer.from('abcd'));
  });
  await io.download('https://huggingface.co/fixed', dest, { maxBytes: 4 });
  assert.equal(fs.readFileSync(dest, 'utf8'), 'abcd'); assert.equal(urls.length, 2);
  const bad = S.transport(async () => new Response(null, { status: 302, headers: { location: 'http://bad.example.test/weight' } }));
  await assert.rejects(bad.json('https://huggingface.co/fixed'), /HTTPS/);
  const large = S.transport(async () => new Response(Buffer.alloc(9)));
  await assert.rejects(large.download('https://example.test/fixed', path.join(root, 'large.part'), { maxBytes: 8 }), /limite/);
  const hugeMetadata = S.transport(async () => new Response('{}', { headers: { 'content-length': String(3 * 1024 * 1024) } }));
  await assert.rejects(hugeMetadata.json('https://huggingface.co/fixed'), /limite/);
});

test('download injetável continua sujeito aos hashes reais e não ativa dados corrompidos', async t => {
  const f = fixture(t);
  const installer = S.createInstaller({ ...f.installerOptions, download: async (_url, dest) => { fs.writeFileSync(dest, 'corrupt offline fixture'); return {}; } });
  await assert.rejects(installer.setup()); f.preserved();
});

test('argv real Node conserva Unicode, aspas, barras e metacaracteres sem shell', async () => {
  const values = ['Élève 漢字', 'C:\\pasta com espaços\\', '"quoted" & $(noop); | >', '--literal'];
  const result = await S.runProcess(process.execPath, ['-e', 'process.stdout.write(JSON.stringify(process.argv.slice(1)))', '--', ...values], {
    shell: false, windowsHide: true, stdio: ['ignore', 'pipe', 'pipe'], env: process.env, timeoutMs: 10000,
  });
  assert.equal(result.code, 0); assert.deepEqual(JSON.parse(result.stdout), values);
});
