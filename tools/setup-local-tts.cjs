// Instalador independente para a sessão NORMAL do usuário. Não executa o instalador .ps1.
// Importar este módulo não lê arquivos, abre rede ou cria processos. --plan só lê a raiz.
'use strict';
const fs = require('node:fs');
const path = require('node:path');
const crypto = require('node:crypto');
const cp = require('node:child_process');

const PYTHON_VERSION = '3.14.10';
const PYTHON_URL = `https://www.python.org/ftp/python/${PYTHON_VERSION}/python-${PYTHON_VERSION}-amd64.exe`;
const PYTHON_SHA256 = '92480239264744fe0386a1bd8275786fefa126e3129e56a68e22b52c73329965';
const PIPER = '1.8.0', ORT = '1.31.1';
const HF = 'https://huggingface.co', REPO = 'rhasspy/piper-voices';
const INSTALL = '.acclivitas-tts-local', CONFIG = '.acclivitas-local-tts.json';
const SMALL = 2 * 1024 * 1024, MODEL = 256 * 1024 * 1024;
const FAMILIES = Object.freeze({
  pd: /public[\s-]+domain/i,
  cc0: /CC[\s-]*0|publicdomain\/zero|Creative\s+Commons\s+Zero/i,
  by: /CC[\s-]*BY[\s-]*4\.0|licenses\/by\/4\.0|Creative\s+Commons\s+Attribution\s+4\.0/i,
});
// base: null = treinada do zero; senão o único modelo-base aceito na declaração "Finetuned from ...".
const VOICES = Object.freeze([
  { lang: 'en', id: 'en_US-ljspeech-medium', dir: 'en/en_US/ljspeech/medium', locale: 'en_US', dataset: 'ljspeech', license: 'public domain', family: 'pd', base: null, chain: 'treinada do zero (from scratch)' },
  { lang: 'es', id: 'es_ES-davefx-medium', dir: 'es/es_ES/davefx/medium', locale: 'es_ES', dataset: 'davefx', license: 'CC0', family: 'cc0', base: 'rdh', chain: 'base rdh' },
  { lang: 'fr', id: 'fr_FR-siwis-medium', dir: 'fr/fr_FR/siwis/medium', locale: 'fr_FR', dataset: 'siwis', license: 'CC BY 4.0', family: 'by', base: 'hifi_tts_92', chain: 'base hifi_tts_92 (CC BY 4.0)' },
  { lang: 'it', id: 'it_IT-serena-medium', dir: 'it/it_IT/serena/medium', locale: 'it_IT', dataset: 'serena', license: 'CC BY 4.0', family: 'by', base: null, chain: 'treinada do zero (from scratch)' },
  { lang: 'de', id: 'de_DE-thorsten-medium', dir: 'de/de_DE/thorsten/medium', locale: 'de_DE', dataset: 'thorsten', license: 'CC0', family: 'cc0', base: 'rdh', chain: 'base rdh' },
].map(Object.freeze));
const BASES = Object.freeze([
  { lang: 'base-rdh', id: 'nl_BE-rdh-medium', dir: 'nl/nl_BE/rdh/medium', dataset: 'rdh', license: 'CC0', family: 'cc0', base: null, chain: 'from scratch', cardOnly: true },
  { lang: 'base-hifi', id: 'en_US-hifi_tts_92-medium', dir: 'en/en_US/hifi_tts_92/medium', dataset: 'hifi_tts_92', license: 'CC BY 4.0', family: 'by', base: null, chain: 'from scratch', cardOnly: true },
].map(Object.freeze));
const LICENSES = Object.freeze([
  ['CC-BY-4.0.txt', 'https://creativecommons.org/licenses/by/4.0/legalcode.txt'],
  ['CC0-1.0.txt', 'https://creativecommons.org/publicdomain/zero/1.0/legalcode.txt'],
]);
// FIXO e somente leitura. O caminho via ambiente nunca é interpretado como código PowerShell.
const SIGNATURE_SCRIPT = "$s = Get-AuthenticodeSignature -LiteralPath $env:ACCLIVITAS_PYTHON_INSTALLER; [pscustomobject]@{Status=[string]$s.Status;Subject=[string]$s.SignerCertificate.Subject} | ConvertTo-Json -Compress";
const PY_HELPER = `import sys, struct, json, pathlib
op = sys.argv[1]
if op == 'version':
    print(json.dumps({'version': '.'.join(map(str, sys.version_info[:3])), 'bits': struct.calcsize('P') * 8}))
elif op == 'probe':
    import piper, onnxruntime, importlib.metadata as m
    print(json.dumps({'piper': m.version('piper-tts'), 'onnxruntime': m.version('onnxruntime'), 'pythonPath': sys.executable}))
elif op == 'licenses':
    import importlib.metadata as m
    d = m.distribution('piper-tts')
    files = [str(pathlib.Path(d.locate_file(f)).resolve()) for f in (d.files or []) if 'license' in f.name.lower() or 'copying' in f.name.lower()]
    assert files, 'Wheel sem licenca do motor'
    print(json.dumps(files))
else:
    raise ValueError('unknown setup operation')
`;
const hash = b => crypto.createHash('sha256').update(b).digest('hex');
const gitBlob = b => crypto.createHash('sha1').update(`blob ${b.length}\0`).update(b).digest('hex');
const exists = p => { try { fs.lstatSync(p); return true; } catch (e) { if (e.code === 'ENOENT') return false; throw e; } };
const samePath = (a, b) => process.platform === 'win32' ? a.toLowerCase() === b.toLowerCase() : a === b;
function descendant(base, file) {
  const rel = path.relative(base, file);
  return Boolean(rel) && rel !== '..' && !rel.startsWith(`..${path.sep}`) && !path.isAbsolute(rel);
}
function noLinks(file) {
  let cursor = path.parse(file).root;
  for (const component of file.slice(cursor.length).split(path.sep).filter(Boolean)) {
    cursor = path.join(cursor, component);
    if (!exists(cursor)) continue;
    const info = fs.lstatSync(cursor);
    if (info.isSymbolicLink() || (info.isFile() && info.nlink > 1) || !samePath(fs.realpathSync(cursor), cursor)) {
      throw new Error(`Link/junção não permitido: ${cursor}`);
    }
  }
}
function validateRoot(root) {
  root = path.resolve(root); noLinks(root);
  if (!fs.statSync(root).isDirectory() || !fs.statSync(path.join(root, 'design', 'acclivitas')).isDirectory() ||
      !fs.statSync(path.join(root, 'tools', 'preview-audio-server.cjs')).isFile()) throw new Error('Raiz Acclivitas não reconhecida.');
  noLinks(path.join(root, 'design', 'acclivitas'));
  noLinks(path.join(root, 'tools', 'preview-audio-server.cjs'));
  return fs.realpathSync(root);
}
async function fileHash(file) {
  const h = crypto.createHash('sha256');
  for await (const chunk of fs.createReadStream(file)) h.update(chunk);
  return h.digest('hex');
}

// Não retorna stdout/stderr de falhas na CLI: pip/rede podem incluir dados locais.
function runProcess(exe, args, options) {
  return new Promise((resolve, reject) => {
    let child, total = 0, stdout = '', stderr = '', failure = null;
    const stop = message => { failure ||= new Error(message); child.kill(); };
    try { child = cp.spawn(exe, args, options); } catch { return reject(new Error('Não foi possível iniciar o executável.')); }
    const timer = setTimeout(() => stop('Tempo limite do processo excedido.'), options.timeoutMs || 20 * 60 * 1000);
    for (const [stream, append] of [[child.stdout, s => { stdout += s; }], [child.stderr, s => { stderr += s; }]]) {
      stream.setEncoding('utf8');
      stream.on('data', chunk => { total += Buffer.byteLength(chunk); if (total > 8 * SMALL) stop('Saída do processo excedeu o limite.'); else append(chunk); });
    }
    child.on('error', e => { clearTimeout(timer); reject(new Error(e.code === 'ENOENT' ? 'Executável ausente.' : 'Falha ao iniciar processo.')); });
    child.on('close', code => { clearTimeout(timer); if (failure) reject(failure); else resolve({ code, stdout, stderr }); });
  });
}
function querySignature(file, execFile = cp.execFile) {
  const exe = path.join(process.env.SystemRoot || 'C:\\Windows', 'System32', 'WindowsPowerShell', 'v1.0', 'powershell.exe');
  return new Promise((resolve, reject) => execFile(exe, ['-NoProfile', '-NonInteractive', '-Command', SIGNATURE_SCRIPT], {
    shell: false, windowsHide: true, encoding: 'utf8', timeout: 60000, maxBuffer: SMALL,
    env: { ...process.env, ACCLIVITAS_PYTHON_INSTALLER: file },
  }, (error, stdout) => {
    if (error) return reject(new Error('Não foi possível verificar Authenticode; instalador não executado.'));
    try { resolve(JSON.parse(stdout.replace(/^\uFEFF/, '').trim())); } catch { reject(new Error('Resposta Authenticode inválida.')); }
  }));
}
async function verifyPythonInstaller(file, signature, expected = PYTHON_SHA256) {
  if (await fileHash(file) !== expected) throw new Error('SHA-256 do Python divergente; instalador não executado.');
  const sig = await signature(file);
  if (sig?.Status !== 'Valid' || typeof sig.Subject !== 'string' || !/(?:^|,\s*)O=Python Software Foundation(?:,|$)/.test(sig.Subject)) {
    throw new Error('Assinatura PSF inválida; instalador não executado.');
  }
}

function httpsUrl(value) {
  const u = new URL(value);
  if (u.protocol !== 'https:' || u.username || u.password) throw new Error('Fonte/redirecionamento precisa ser HTTPS sem credenciais.');
  return u.href;
}
// Timeout cobre cabeçalhos E streaming. Redirecionamentos CDN somente HTTPS, no máximo seis.
async function withResponse(fetchImpl, url, consume) {
  const controller = new AbortController(), timer = setTimeout(() => controller.abort(), 10 * 60 * 1000);
  try {
    for (let redirects = 0; redirects <= 6; redirects++) {
      const response = await fetchImpl(httpsUrl(url), { redirect: 'manual', signal: controller.signal });
      if ([301, 302, 303, 307, 308].includes(response.status)) {
        const location = response.headers.get('location'); await response.body?.cancel();
        if (!location) throw new Error('Redirecionamento sem destino.');
        url = httpsUrl(new URL(location, url).href); continue;
      }
      if (!response.ok) { await response.body?.cancel(); throw new Error(`Download HTTP ${response.status}.`); }
      return await consume(response);
    }
    throw new Error('Limite de redirecionamentos excedido.');
  } finally { clearTimeout(timer); }
}
async function consumeBytes(response, maxBytes, consume) {
  const declared = response.headers.get('content-length');
  if (declared !== null && (!/^\d+$/.test(declared) || Number(declared) > maxBytes)) throw new Error('Resposta excede o limite.');
  let size = 0;
  if (!response.body) throw new Error('Resposta sem conteúdo.');
  for await (const chunk of response.body) {
    const bytes = Buffer.from(chunk); size += bytes.length;
    if (size > maxBytes) throw new Error('Resposta excede o limite.');
    await consume(bytes);
  }
  return size;
}
function transport(fetchImpl) {
  return {
    json: url => withResponse(fetchImpl, url, async response => {
      const chunks = []; await consumeBytes(response, SMALL, b => chunks.push(b));
      try { return JSON.parse(Buffer.concat(chunks).toString('utf8')); } catch { throw new Error('Metadados JSON inválidos.'); }
    }),
    download: (url, dest, { maxBytes }) => withResponse(fetchImpl, url, async response => {
      const file = await fs.promises.open(dest, 'wx');
      try { await consumeBytes(response, maxBytes, b => file.writeFile(b)); } finally { await file.close(); }
      return { contentType: response.headers.get('content-type') || '' };
    }),
  };
}
function section(card, name) {
  const matches = [...card.matchAll(new RegExp(`^##[ \\t]+${name}[ \\t]*\\r?\\n([\\s\\S]*?)(?=^##[ \\t]+|(?![\\s\\S]))`, 'gmi'))];
  if (matches.length !== 1) throw new Error(`MODEL_CARD precisa de uma seção ${name}.`);
  return matches[0][1];
}
// Seção Training real: parágrafos, link "See:", qualificadores, notas de inferência e "Requires".
// Reconhece a DECLARAÇÃO (trained from scratch / finetuned from <base>), não a seção inteira.
// Links/URLs não contam como declaração; negação, base extra/diferente ou declaração ausente falham.
const NEGATION = /\b(?:not|never|no|without|instead|rather|neither|nor|unlike)\b|n['’]t\b/i;
const MODAL = /\b(?:can|could|may|might|should|would|will|must)\b/i;
const SCRATCH_STATEMENT = /\btrained\s+from\s+scratch\b/i;
const FINETUNE_STATEMENT = /\bfine[\s-]?tuned\s+from\b/i;
const BASE_NAME = /(?<![a-z0-9])(?:hi[\s-]?fi[\s_-]*tts(?:[\s_-]*(\d+))?|(rdh|lessac|ryan|libritts(?:[\s_-]*r)?|l2arctic|arctic|ljspeech|vctk|amy|kathleen|kusal|joe|danny|jenny|alan|alba|norman|john|bryce|kristin|sam|paola|riccardo|mls|upmc|gilles|tom|siwis|thorsten|davefx|serena|pavoque|kerstin|ramona|karlsson|eva_k))(?![a-z0-9])/gi;
function baseNames(text) {
  return [...text.matchAll(BASE_NAME)].map(m => ({ index: m.index, end: m.index + m[0].length,
    name: m[2] ? m[2].toLowerCase().replace(/^libritts.*$/, 'libritts') : `hifi_tts_${m[1] || '?'}` }));
}
function trainingSentences(training) {
  const text = training
    .replace(/\[([^\]\r\n]*)\]\([^)\r\n]*\)/g, '$1')
    .replace(/<\s*https?:\/\/[^>\s]*>|https?:\/\/\S+/gi, ' ')
    .replace(/\b(?:[a-z]\.){2,}/gi, m => m.replace(/\./g, ''))
    .replace(/\b(approx|etc|vs|cf|ca)\./gi, '$1');
  const chunks = []; let current = '';
  for (const raw of text.split(/\r?\n/)) {
    const line = raw.trim(), item = /^(?:[*+-]|\d+[.)])\s|^#/.test(line);
    // Linha quebrada no meio da frase continua a mesma frase; parágrafo/lista/maiúscula inicia outra.
    if (line && current && !item && !/[.!?:]$/.test(current) && /^[a-z0-9(]/.test(line)) { current += ` ${line}`; continue; }
    if (current) chunks.push(current);
    current = line;
  }
  if (current) chunks.push(current);
  return chunks.flatMap(c => c.replace(/^(?:[*+-]|\d+[.)])\s+/, '').replace(/[*`]/g, '').split(/(?<=[.!?])\s+/))
    .map(s => s.trim()).filter(Boolean);
}
// Parêntese logo após a declaração/base ("from scratch (not ...)", "rdh base model (no ...)").
const parenthetical = text => /^[\w-]*\s*(?:base\s+)?(?:model\s*)?\(([^()\r\n]*)\)/i.exec(text)?.[1] || '';
const mentionsBase = (text, voice) => /\bbase\b/i.test(text) || baseNames(text).some(n => n.name === voice.base);
function validateTraining(training, voice) {
  const fail = reason => { throw new Error(`Training não confirma a cadeia: ${voice.id} (${reason}).`); };
  let finetuned = 0, scratch = 0;
  for (const sentence of trainingSentences(training)) {
    for (const [statement, kind] of [[FINETUNE_STATEMENT, 'base'], [SCRATCH_STATEMENT, 'scratch']]) {
      const m = statement.exec(sentence); if (!m) continue;
      // Parênteses NÃO separam cláusulas: "(not) trained from scratch" continua negado.
      const prefix = sentence.slice(0, m.index), clauses = prefix.split(/[,;:—]/), clause = clauses.at(-1);
      const tail = sentence.slice(m.index + m[0].length);
      if (MODAL.test(clause)) continue; // possibilidade ("can be ..."), não declaração sobre este modelo
      if (NEGATION.test(clause) || NEGATION.test(parenthetical(tail))) fail('declaração negada/ambígua');
      if (kind === 'base') {
        const names = baseNames(tail);
        const target = names.find(n => n.name === voice.base);
        if (!voice.base) fail('cartão declara base, esperado treino do zero');
        if (!target) fail('base esperada não declarada');
        if (names.some(n => n.name !== voice.base && n.name !== voice.dataset)) fail('base adicional/conflitante');
        if (NEGATION.test(tail.slice(0, target.index)) || NEGATION.test(parenthetical(tail.slice(target.end)))) fail('base negada/ambígua');
        finetuned++;
      } else if (voice.base) {
        // Em voz derivada, "trained from scratch" só é aceito quando o SUJEITO da cláusula é a base:
        // "the rdh base model was ..." ou "... rdh base model (...), which was ...". Menção à base em
        // outra cláusula ("Unlike the rdh base, this voice was ...") ou à própria voz é contradição.
        const relative = /^\s*(?:which|that)\s+(?:was|were|is|has\s+been)\s*$/i.test(clause) && clauses.length > 1 && mentionsBase(clauses.at(-2), voice);
        const self = /\b(?:this|the|our)\s+(?:voice|model|checkpoint)\b/i.test(clause) || /\b(?:voice|it)\b/i.test(clause.replace(/\bbase\s+(?:voice|model)\b/gi, ''));
        if (self || !(relative || mentionsBase(clause, voice))) fail('treino do zero conflita com base');
      } else scratch++;
    }
  }
  if (voice.base ? finetuned === 0 : scratch === 0) fail('declaração ausente');
}
function validateCard(card, voice) {
  if (/lessac|paola|riccardo|(?<![a-z])ryan(?![a-z])|\bNC\b|\bSA\b|non[\s-]*commercial|share[\s-]*alike/i.test(card)) throw new Error(`Cadeia/licença restrita: ${voice.id}.`);
  const dataset = section(card, 'Dataset'), training = section(card, 'Training');
  const licenses = [...dataset.matchAll(/^[ \t]*(?:[*+-][ \t]*)?\**License\**[ \t]*:[^\r\n]*/gmi)].map(m => m[0]);
  // Cada linha License precisa ser da família esperada; CC0/domínio público podem coexistir, CC BY não.
  const allowed = voice.family === 'by' ? ['by'] : ['pd', 'cc0'];
  const licenseOk = line => {
    const found = Object.keys(FAMILIES).filter(k => FAMILIES[k].test(line));
    return found.includes(voice.family) && found.every(k => allowed.includes(k)) && !/\b(?:MIT|Apache|L?GPL|BSD|MPL|proprietary|unknown)\b/i.test(line);
  };
  if (!licenses.length || !licenses.every(licenseOk)) throw new Error(`Licença não confirmada: ${voice.id}.`);
  validateTraining(training, voice);
}
// Ausência de chave no reg.exe (EN e PT-BR). Saída PT-BR vem na página OEM (cp850) e, decodificada
// como UTF-8, vira "n�o p�de": por isso \S{1,2} nas letras acentuadas. Acesso negado e
// qualquer outra mensagem continuam bloqueando (não viram "ausência").
const REGISTRY_ABSENT = [
  /unable to find|cannot find|n[aã]o.*encontr|specified.*not.*found/i,
  /\bn\S{1,2}o\s+p\S{1,2}de\s+localizar\s+a\s+chave\s+do\s+registro\s+ou\s+valor\s+especificado\b/i,
];
function metadata(entry, name, maxBytes) {
  if (!entry || entry.type !== 'file') throw new Error(`Arquivo ausente: ${name}.`);
  const isSize = n => Number.isSafeInteger(n) && n > 0 && n <= maxBytes;
  if (!isSize(entry.size)) throw new Error(`Tamanho ambíguo: ${name}.`);
  if (entry.lfs != null) {
    const { oid, sha256, size } = entry.lfs;
    if ((oid !== undefined && !/^[0-9a-f]{64}$/.test(oid)) || (sha256 !== undefined && !/^[0-9a-f]{64}$/.test(sha256)) ||
        (oid && sha256 && oid !== sha256) || !/^[0-9a-f]{64}$/.test(oid || sha256 || '') || !isSize(size) || size !== entry.size) {
      throw new Error(`Metadados LFS ambíguos: ${name}.`);
    }
    return { size, sha256: oid || sha256 };
  }
  if (name.endsWith('.onnx') || typeof entry.oid !== 'string' || !/^[0-9a-f]{40}$/.test(entry.oid)) throw new Error(`Hash ausente/ambíguo: ${name}.`);
  return { size: entry.size, blob: entry.oid };
}

function createInstaller(options = {}) {
  const rootInput = options.root || path.resolve(__dirname, '..');
  const runtimePlatform = options.platform || process.platform, arch = options.arch || process.arch;
  const nodeVersion = options.nodeVersion || process.versions.node;
  const run = options.run || runProcess, signature = options.signature || querySignature;
  // Dependências de I/O e digest esperado são injetáveis APENAS na factory offline, nunca via CLI/HTTP.
  const io = transport(options.fetch || globalThis.fetch);
  const getJson = options.json || io.json, download = options.download || io.download;
  const log = options.log || (() => {});
  let root, install;
  function initialize() { root = validateRoot(rootInput); install = path.join(root, INSTALL); }
  function guard(file) {
    file = path.resolve(file);
    if (!samePath(file, install) && !descendant(install, file)) throw new Error('Caminho fora da área privada.');
    noLinks(file); return file;
  }
  function mkdir(file) { guard(file); fs.mkdirSync(file); return file; }
  function write(file, value) { guard(file); fs.writeFileSync(file, value, { flag: 'wx', encoding: 'utf8' }); }
  function move(from, to) {
    guard(from); guard(to);
    if (exists(to)) throw new Error('Destino existente; nada será sobrescrito.');
    fs.renameSync(from, to);
  }
  async function execute(exe, args, allowFailure = false) {
    if (args.some(a => typeof a !== 'string' || a.includes('\0'))) throw new Error('Argumento inválido.');
    const result = await run(exe, args, { shell: false, windowsHide: true, stdio: ['ignore', 'pipe', 'pipe'], cwd: root,
      env: { ...process.env, PYTHONUTF8: '1', PYTHONIOENCODING: 'utf-8' }, timeoutMs: 20 * 60 * 1000 });
    if (!result || (!allowFailure && result.code !== 0)) throw new Error('Processo falhou; configuração anterior preservada.');
    return result;
  }
  async function pyJson(python, op) {
    const out = await execute(python, ['-I', '-c', PY_HELPER, op]);
    try { return JSON.parse(out.stdout); } catch { throw new Error('Probe Python inválido.'); }
  }
  async function compatible(python) {
    if (!path.isAbsolute(python) || !fs.statSync(python).isFile()) throw new Error('Python precisa ser um executável absoluto existente.');
    noLinks(python);
    const version = await pyJson(python, 'version');
    if (!/^3\.14\.\d+$/.test(version.version) || version.bits !== 64) throw new Error('Python existente incompatível; requerido 3.14 x64. Nada será alterado.');
    return `${version.version}-64`;
  }
  async function discover() {
    const reg = path.join(process.env.SystemRoot || 'C:\\Windows', 'System32', 'reg.exe');
    const candidates = new Set(); let family = false;
    // Não inferir ausência se a consulta falhar por permissão ou por motivo desconhecido.
    for (const hive of ['HKCU', 'HKLM']) for (const view of ['64', '32']) {
      const result = await execute(reg, ['query', `${hive}\\Software\\Python\\PythonCore`, '/s', `/reg:${view}`], true);
      if (result.code !== 0) {
        if (result.code === 1 && REGISTRY_ABSENT.some(re => re.test(`${result.stdout}\n${result.stderr}`))) continue;
        throw new Error('Não foi possível confirmar ausência de Python registrado. Use --python CAMINHO de um Python 3.14 x64 existente.');
      }
      let relevant = false, installKey = false;
      for (const line of result.stdout.split(/\r?\n/)) {
        if (/^HKEY_/i.test(line.trim())) {
          relevant = /\\PythonCore\\3\.14(?:-32|-64)?(?:\\|$)/i.test(line.trim());
          installKey = relevant && /\\InstallPath$/i.test(line.trim());
          family ||= relevant;
        } else if (relevant) {
          const value = line.match(/\sREG_(?:EXPAND_)?SZ\s+(.+?)\s*$/i)?.[1];
          if (value && !value.includes('%') && /python\.exe$/i.test(value)) candidates.add(value);
          else if (installKey && value && !value.includes('%') && /[\\/]$/.test(value)) candidates.add(path.join(value, 'python.exe'));
        }
      }
    }
    // ExecutablePath é o valor usual. Registro 3.14 sem caminho inequívoco bloqueia o instalador.
    if (candidates.size > 1) throw new Error('Mais de um Python 3.14 registrado; selecione --python CAMINHO.');
    if (candidates.size === 1) return [...candidates][0];
    if (family) throw new Error('Python 3.14 já registrado sem executável inequívoco; use --python. Nada foi sobrescrito.');
    return null;
  }
  async function save(url, dest, maxBytes, expected = {}) {
    const part = guard(`${dest}.part`); guard(dest);
    if (exists(dest) || exists(part)) throw new Error('Download não sobrescreve arquivos existentes.');
    const response = await download(httpsUrl(url), part, { maxBytes, expectedSize: expected.size });
    guard(part);
    if (!fs.lstatSync(part).isFile()) throw new Error('Download não é arquivo regular.');
    const size = fs.statSync(part).size;
    if (size <= 0 || size > maxBytes || (expected.size !== undefined && size !== expected.size)) throw new Error('Tamanho do download divergente.');
    const sha256 = await fileHash(part);
    if (expected.sha256 && sha256 !== expected.sha256) throw new Error('SHA-256 divergente no download.');
    if (expected.blob && gitBlob(fs.readFileSync(part)) !== expected.blob) throw new Error('Hash Git divergente no download.');
    if (dest.endsWith('.onnx')) {
      const handle = fs.openSync(part, 'r'), prefix = Buffer.alloc(256); let bytes;
      try { bytes = fs.readSync(handle, prefix, 0, prefix.length, 0); } finally { fs.closeSync(handle); }
      if (/json|text\/|html/i.test(response?.contentType || '') || /^\s*(?:[\[{<]|version https:\/\/git-lfs)/.test(prefix.subarray(0, bytes).toString('utf8'))) {
        throw new Error('Resposta de erro/texto não é modelo ONNX.');
      }
    }
    move(part, dest); return sha256;
  }
  function plan() {
    initialize();
    return `Acclivitas — plano sem instalação/rede/processos\nNode 22+ / Windows x64; pasta privada: ${install}\n` +
      `1. Python ${PYTHON_VERSION} x64: reutilizar compatível ou baixar ${PYTHON_URL}\nSHA-256: ${PYTHON_SHA256}; assinatura PSF válida obrigatória (consulta somente leitura).\n` +
      `2. VENV novo runtime-UUID: pip --isolated --only-binary=:all: piper-tts==${PIPER} onnxruntime==${ORT}; probe, report, freeze, recibo e licença.\n` +
      `3. Uma revisão SHA de ${REPO}; cinco vozes: ${VOICES.map(v => v.id).join(', ')}; dois cartões-base.\n` +
      `4. Verificar cartões, cadeia, licenças e hashes; snapshot novo; ativar ${path.join(root, CONFIG)} por rename atômico.\n` +
      'Sem administrador, PATH global, conta ou chave. Instalações anteriores preservadas. Síntese real ainda pendente.\n';
  }
  async function setup({ python: explicitPython } = {}) {
    initialize();
    if (runtimePlatform !== 'win32' || arch !== 'x64' || Number(nodeVersion.split('.')[0]) < 22) throw new Error('Instalação requer Windows x64 e Node 22 ou posterior.');
    guard(install);
    // Negar configuração vinculada ANTES de qualquer instalação, e conferir de novo ao ativar.
    const configFile = path.join(root, CONFIG); noLinks(configFile);
    if (exists(configFile) && !fs.lstatSync(configFile).isFile()) throw new Error('Configuração ativa não é arquivo regular.');
    if (!exists(install)) mkdir(install);
    if (!fs.statSync(install).isDirectory()) throw new Error('Área privada não é diretório.');
    const uuid = crypto.randomUUID(), stage = mkdir(path.join(install, `staging-${uuid}`));
    const reports = mkdir(path.join(stage, 'reports'));
    let python = explicitPython, pythonVersion;
    const privateDir = path.join(install, 'python'), privatePython = path.join(privateDir, 'python.exe');
    if (!python && exists(privateDir)) {
      guard(privatePython);
      if (!exists(privatePython)) throw new Error('Python privado incompleto; revise a pasta. Nada foi apagado.');
      python = privatePython;
    }
    if (!python) python = await discover();
    if (python) pythonVersion = await compatible(python);
    else {
      const exe = path.join(stage, `python-${PYTHON_VERSION}-amd64.exe`);
      await save(PYTHON_URL, exe, 64 * 1024 * 1024);
      await verifyPythonInstaller(exe, signature, options.pythonSha256 || PYTHON_SHA256);
      guard(privateDir);
      if (exists(privateDir)) throw new Error('Destino Python já existe; nada será sobrescrito.');
      await execute(exe, ['/quiet', 'InstallAllUsers=0', `TargetDir=${privateDir}`, 'PrependPath=0', 'Include_launcher=0', 'InstallLauncherAllUsers=0',
        'Include_pip=1', 'Include_test=0', 'Include_doc=0', 'Include_tcltk=0', 'Shortcuts=0', 'AssociateFiles=0', '/log', path.join(reports, 'python-install.log')]);
      python = privatePython; pythonVersion = await compatible(python);
      if (pythonVersion !== `${PYTHON_VERSION}-64`) throw new Error('Versão Python instalada inesperada.');
    }
    const runtime = path.join(install, `runtime-${uuid}`); guard(runtime);
    if (exists(runtime)) throw new Error('Destino runtime já existe.');
    await execute(python, ['-I', '-m', 'venv', runtime]); guard(runtime);
    python = path.join(runtime, 'Scripts', 'python.exe'); guard(python);
    if (!fs.statSync(python).isFile()) throw new Error('VENV não criou Python privado.');
    const report = path.join(reports, 'pip-install.json');
    await execute(python, ['-I', '-m', 'pip', 'install', '--isolated', '--disable-pip-version-check', '--no-input', '--no-warn-script-location',
      '--only-binary=:all:', '--index-url', 'https://pypi.org/simple', '--report', report, `piper-tts==${PIPER}`, `onnxruntime==${ORT}`]);
    guard(report);
    if (!fs.statSync(report).isFile()) throw new Error('Relatório pip ausente.');
    const probe = await pyJson(python, 'probe');
    if (probe.piper !== PIPER || probe.onnxruntime !== ORT || !samePath(probe.pythonPath || '', python)) throw new Error('Probe do runtime divergente.');
    for (const f of ['piper/__main__.py', 'onnxruntime/__init__.py']) {
      const packageFile = guard(path.join(runtime, 'Lib', 'site-packages', f));
      if (!fs.statSync(packageFile).isFile()) throw new Error('Pacote real ausente no VENV.');
    }
    await execute(python, ['-I', '-m', 'piper', '--help']);
    const freeze = await execute(python, ['-I', '-m', 'pip', 'freeze', '--all', '--isolated']);
    write(path.join(reports, 'pip-freeze.txt'), freeze.stdout);
    write(path.join(path.dirname(python), 'acclivitas-runtime.json'), JSON.stringify({ pythonPath: python, piper: PIPER, onnxruntime: ORT }, null, 2));

    const revision = (await getJson(`${HF}/api/models/${REPO}`))?.sha;
    if (typeof revision !== 'string' || !/^[0-9a-f]{40}$/.test(revision)) throw new Error('Revisão HF não é um commit SHA válido.');
    const active = {}, trees = new Map();
    // Todos os SETE cartões validados antes de qualquer peso, inclusive as bases.
    for (const voice of [...VOICES, ...BASES]) {
      const dir = mkdir(path.join(stage, voice.lang));
      const entries = await getJson(`${HF}/api/models/${REPO}/tree/${revision}/${voice.dir}`);
      if (!Array.isArray(entries) || entries.length > 1000) throw new Error('Árvore HF inválida/ambígua.');
      const files = new Map();
      for (const e of entries) {
        if (e?.type !== 'file') continue;
        if (typeof e.path !== 'string' || !e.path.startsWith(`${voice.dir}/`) || files.has(e.path)) throw new Error('Metadados HF duplicados/ambíguos.');
        files.set(e.path, e);
      }
      trees.set(voice.lang, files);
      const cardSha256 = await save(`${HF}/${REPO}/resolve/${revision}/${voice.dir}/MODEL_CARD`, path.join(dir, 'MODEL_CARD'), SMALL,
        metadata(files.get(`${voice.dir}/MODEL_CARD`), 'MODEL_CARD', SMALL));
      validateCard(fs.readFileSync(path.join(dir, 'MODEL_CARD'), 'utf8'), voice);
      active[voice.lang] = { id: voice.id, cardSha256, revision, license: voice.license, chain: voice.chain, source: `${HF}/${REPO}/tree/${revision}/${voice.dir}` };
    }
    for (const voice of VOICES) {
      const dir = path.join(stage, voice.lang), files = trees.get(voice.lang);
      const configName = `${voice.id}.onnx.json`, modelName = `${voice.id}.onnx`;
      active[voice.lang].configSha256 = await save(`${HF}/${REPO}/resolve/${revision}/${voice.dir}/${configName}`, path.join(dir, configName), SMALL,
        metadata(files.get(`${voice.dir}/${configName}`), configName, SMALL));
      let cfg;
      try { cfg = JSON.parse(fs.readFileSync(path.join(dir, configName), 'utf8')); } catch { throw new Error('Config de voz não é JSON válido.'); }
      if (cfg?.language?.code !== voice.locale || (cfg.dataset !== undefined && cfg.dataset !== voice.dataset)) throw new Error(`Idioma/dataset divergente: ${voice.id}.`);
      active[voice.lang].sha256 = await save(`${HF}/${REPO}/resolve/${revision}/${voice.dir}/${modelName}`, path.join(dir, modelName), MODEL,
        metadata(files.get(`${voice.dir}/${modelName}`), modelName, MODEL));
      log(`Verificado: ${voice.id}`);
    }
    const legal = mkdir(path.join(stage, 'licenses'));
    for (const [name, url] of LICENSES) {
      await save(url, path.join(legal, name), SMALL);
      const text = fs.readFileSync(path.join(legal, name), 'utf8');
      if (!/Creative Commons/i.test(text) || (name.startsWith('CC0') ? !/CC0|Universal/i.test(text) : !/Attribution 4\.0/i.test(text)) || /^\s*[<{]/.test(text)) throw new Error('Texto de licença CC inválido.');
    }
    const wheelLicenses = await pyJson(python, 'licenses');
    if (!Array.isArray(wheelLicenses) || wheelLicenses.length === 0 || wheelLicenses.length > 50) throw new Error('Wheel sem licença do motor.');
    for (const [i, source] of wheelLicenses.entries()) {
      if (typeof source !== 'string' || !descendant(path.join(runtime, 'Lib', 'site-packages'), source) || !/license|copying/i.test(path.basename(source))) throw new Error('Licença fora do runtime privado.');
      guard(source);
      if (!fs.statSync(source).isFile() || fs.statSync(source).size > SMALL || fs.statSync(source).size === 0) throw new Error('Licença do motor inválida.');
      write(path.join(legal, `engine-${i}-${path.basename(source)}`), fs.readFileSync(source));
    }
    write(path.join(legal, 'SOURCES.txt'), `Engine GPL-3.0-or-later: https://github.com/OHF-Voice/piper1-gpl/tree/v${PIPER}\nSource archive: https://github.com/OHF-Voice/piper1-gpl/archive/refs/tags/v${PIPER}.tar.gz\nVoices: ${HF}/${REPO}/tree/${revision}\nPython: ${PYTHON_URL}\nPython installer SHA256: ${PYTHON_SHA256}\nPyPI: piper-tts==${PIPER}, onnxruntime==${ORT}\n`);
    write(path.join(stage, 'ATTRIBUTIONS.txt'), [
      `Vozes Piper para Acclivitas; ${REPO}@${revision}. Motor GPL-3.0-or-later separado.`,
      ...[...VOICES, ...BASES].map(v => `${v.lang}: ${v.id}; ${v.license}; ${v.chain}; ${active[v.lang].source}; cartão ${v.lang}/MODEL_CARD.`),
      'SIWIS: corpus francês SIWIS/Idiap; créditos completos em fr/MODEL_CARD.',
      'Hi-Fi TTS: NVIDIA, Hi-Fi Multi-Speaker English TTS Dataset, OpenSLR 109; leitor 92 Cori Samuel. CC BY 4.0. https://www.openslr.org/109/',
      'Serena: Marco Baccarani / Committa; committa/serena-synthetic-it-27h, CC BY 4.0. https://huggingface.co/datasets/committa/serena-synthetic-it-27h',
      'Tatoeba: conservar créditos e fontes indicados no cartão Serena e no dataset, quando aplicáveis.',
      'Modelos/cartões copiados sem alterações. WAVs são síntese por IA. Sem endosso dos autores.',
      'Conservar cartões, licenças, fontes e atribuições com arquivos/áudios distribuídos. Não é parecer jurídico nem custo total zero.',
    ].join('\n'));
    const legalHashes = {};
    for (const name of fs.readdirSync(legal)) legalHashes[name] = await fileHash(guard(path.join(legal, name)));
    write(path.join(stage, 'PROVENANCE.json'), JSON.stringify({ revision, entries: active, licenses: legalHashes,
      attributionSha256: await fileHash(path.join(stage, 'ATTRIBUTIONS.txt')), pythonInstaller: { url: PYTHON_URL, sha256: PYTHON_SHA256 } }, null, 2));

    const final = path.join(install, `voices-${revision}-${uuid}`); move(stage, final);
    const voices = {};
    for (const voice of VOICES) {
      const modelPath = path.join(final, voice.lang, `${voice.id}.onnx`);
      voices[voice.lang] = { ...active[voice.lang], modelPath, configPath: `${modelPath}.json`, cardPath: path.join(final, voice.lang, 'MODEL_CARD') };
    }
    const config = { v: 1, engine: 'piper', pythonPath: python, runtimeVersion: PIPER, onnxruntimeVersion: ORT,
      pythonVersion, revision, installedAt: new Date().toISOString(), voices };
    // Pré-validação do mesmo contrato usado pelo serviço, sem síntese nem processos adicionais.
    const checked = require('./local-tts-piper.cjs').inspectConfig(config, install);
    if (!checked.python || VOICES.some(v => !checked.voices[v.lang])) throw new Error('Contrato do adaptador não ficou pronto; configuração anterior preservada.');
    const temporary = path.join(install, `config-${uuid}.json.part`); write(temporary, JSON.stringify(config, null, 2));
    noLinks(configFile); guard(temporary);
    if (exists(configFile) && !fs.lstatSync(configFile).isFile()) throw new Error('Configuração ativa inválida.');
    // Mesmo volume: rename substitui atomicamente. Não remover o destino como fallback em caso de erro.
    fs.renameSync(temporary, configFile);
    log('Configuração local ativada. O adaptador relê o arquivo ao clicar em Ouvir a frase.');
    return config;
    // Sem cleanup recursivo: qualquer falha conserva config, instalações anteriores e diagnóstico privado.
  }
  return Object.freeze({ plan, setup });
}
async function main(argv = process.argv.slice(2)) {
  let plan = false, python;
  for (let i = 0; i < argv.length; i++) {
    if (argv[i] === '--plan' && !plan) plan = true;
    else if (argv[i] === '--python' && !python && argv[i + 1] && !argv[i + 1].startsWith('--')) python = argv[++i];
    else throw new Error('Uso: node tools/setup-local-tts.cjs [--plan] [--python CAMINHO_ABSOLUTO]');
  }
  const installer = createInstaller({ log: message => process.stdout.write(`${message}\n`) });
  if (plan) process.stdout.write(installer.plan());
  else await installer.setup({ python });
}
module.exports = { createInstaller, main, validateRoot, validateCard, validateTraining, metadata, verifyPythonInstaller, querySignature,
  runProcess, transport, hash, gitBlob, VOICES, BASES, LICENSES, SIGNATURE_SCRIPT, PY_HELPER, PYTHON_SHA256, PYTHON_URL };
if (require.main === module) main().catch(error => { process.stderr.write(`Setup interrompido: ${error.message}\n`); process.exitCode = 1; });
