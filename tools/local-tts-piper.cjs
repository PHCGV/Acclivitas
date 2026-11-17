// Voz neural LOCAL da prévia: Piper 1.8.0 (GPL-3.0) executado como processo separado, sem rede, chave ou cobrança.
// Lê a configuração administrativa .acclivitas-local-tts.json (gerada por tools/setup-local-tts.ps1), aceita só as 5 vozes
// aprovadas com arquivos reais dentro de .acclivitas-tts-local/ e chama:
//   <python> -I -X utf8 -m piper -m <modelo.onnx absoluto> -f <wav temporário> -- <texto exato>
// O Piper lê <modelo>.onnx.json ao lado do modelo; nenhuma flag além de -m/-f é usada. Sem shell, sem download, uma geração por vez.
'use strict';
const fs = require('node:fs');
const fsp = require('node:fs/promises');
const path = require('node:path');
const crypto = require('node:crypto');
const childProcess = require('node:child_process');

const CONFIG_FILE = '.acclivitas-local-tts.json';
const INSTALL_DIR = '.acclivitas-tts-local';
const RUNTIME_VERSION = '1.8.0';
// Slots fixos idioma -> voz aprovada. Nada vindo do HTTP escolhe caminho, comando ou voz.
const APPROVED = Object.freeze({
  en: 'en_US-ljspeech-medium', es: 'es_ES-davefx-medium', fr: 'fr_FR-siwis-medium', it: 'it_IT-serena-medium', de: 'de_DE-thorsten-medium',
});
const TIMEOUT_MS = 60000;
const KILL_GRACE_MS = 3000;
const MAX_LOG = 64 * 1024;            // stdout+stderr do Piper (descartados; acima disso o processo é encerrado)
const MAX_WAV = 16 * 1024 * 1024;
const MAX_TEXT = 4000;
const CONTROL = /[\u0000-\u001F\u007F]/;
const PY_NAME = /^python(3(\.\d+)?)?(\.exe)?$/i;
const SHA256 = /^[0-9a-f]{64}$/;

class LocalTtsError extends Error { constructor(code) { super(code); this.code = code; } }

// WAV PCM (RIFF/WAVE) com tamanhos coerentes; devolve metadados ou null. Arquivo truncado, JSON ou texto nunca passam.
function parseWav(buf) {
  if (!Buffer.isBuffer(buf) || buf.length < 44 || buf.toString('latin1', 0, 4) !== 'RIFF' || buf.toString('latin1', 8, 12) !== 'WAVE') return null;
  const end = buf.readUInt32LE(4) + 8;
  if (end !== buf.length) return null;
  let fmt = null, dataBytes = null, at = 12;
  while (at + 8 <= end) {
    const id = buf.toString('latin1', at, at + 4), size = buf.readUInt32LE(at + 4), body = at + 8;
    if (body + size > end) return null;
    if (id === 'fmt ') {
      if (size < 16 || fmt) return null;
      fmt = { format: buf.readUInt16LE(body), channels: buf.readUInt16LE(body + 2), sampleRate: buf.readUInt32LE(body + 4),
        byteRate: buf.readUInt32LE(body + 8), blockAlign: buf.readUInt16LE(body + 12), bits: buf.readUInt16LE(body + 14) };
      if (fmt.format !== 1 || fmt.channels < 1 || fmt.channels > 2 || fmt.sampleRate < 8000 || fmt.sampleRate > 96000 || ![8, 16, 24, 32].includes(fmt.bits)) return null;
      if (fmt.blockAlign !== fmt.channels * fmt.bits / 8 || fmt.byteRate !== fmt.sampleRate * fmt.blockAlign) return null;
    } else if (id === 'data') {
      if (!fmt || dataBytes !== null || size === 0 || size % fmt.blockAlign !== 0) return null;
      dataBytes = size;
    }
    at = body + size + (size % 2);
  }
  return at === end && fmt && dataBytes !== null
    ? Object.freeze({ sampleRate: fmt.sampleRate, channels: fmt.channels, bits: fmt.bits, dataBytes, seconds: dataBytes / fmt.byteRate }) : null;
}

function readConfigFile(root) {
  try { return JSON.parse(fs.readFileSync(path.join(root, CONFIG_FILE), 'utf8').replace(/^﻿/, '')); } catch { return null; }
}
const isFile = file => { try { return fs.statSync(file).isFile(); } catch { return false; } };
function inside(dir, file) {
  let rel;
  try { rel = path.relative(fs.realpathSync(dir), fs.realpathSync(file)); } catch { return false; }
  return Boolean(rel) && !rel.startsWith('..') && !path.isAbsolute(rel);
}
const configOk = c => Boolean(c && typeof c === 'object' && !Array.isArray(c) && c.v === 1 && c.engine === 'piper' && c.runtimeVersion === RUNTIME_VERSION);
const voiceEntry = (c, lang) => configOk(c) && c.voices && typeof c.voices === 'object' && Object.hasOwn(c.voices, lang) ? c.voices[lang] : null;

// Voz pronta: id aprovado do slot, hash declarado, modelo/config/cartão absolutos, reais e contidos na pasta privada.
function checkVoice(v, id, installDir) {
  if (!v || typeof v !== 'object' || v.id !== id || (v.sha256 !== undefined && (typeof v.sha256 !== 'string' || !SHA256.test(v.sha256)))) return null;
  const { modelPath, configPath, cardPath } = v, files = [modelPath, configPath, cardPath];
  if (!files.every(p => typeof p === 'string' && path.isAbsolute(p))) return null;
  if (path.basename(modelPath) !== `${id}.onnx` || configPath !== `${modelPath}.json` || path.basename(cardPath) !== 'MODEL_CARD' || path.dirname(cardPath) !== path.dirname(modelPath)) return null;
  if (!files.every(p => isFile(p) && inside(installDir, p))) return null;
  return Object.freeze({ id, modelPath: path.resolve(modelPath), sha256: v.sha256 });
}
function inspectConfig(raw, installDir) {
  let python = configOk(raw) && typeof raw.pythonPath === 'string' && path.isAbsolute(raw.pythonPath) && PY_NAME.test(path.basename(raw.pythonPath)) && isFile(raw.pythonPath) && inside(installDir, raw.pythonPath) ? raw.pythonPath : null;
  // O setup só escreve este recibo após importar Piper/ONNX e conferir as versões no ambiente privado.
  if (python) {
    try {
      const receipt = JSON.parse(fs.readFileSync(path.join(path.dirname(python), 'acclivitas-runtime.json'), 'utf8'));
      if (receipt.pythonPath !== python || receipt.piper !== RUNTIME_VERSION || receipt.onnxruntime !== '1.31.1') python = null;
      else {
        const packages = path.join(path.dirname(path.dirname(python)), 'Lib', 'site-packages');
        if (!['piper/__main__.py', 'onnxruntime/__init__.py'].every(p => isFile(path.join(packages, p)) && inside(installDir, path.join(packages, p)))) python = null;
      }
    } catch { python = null; }
  }
  const voices = {};
  for (const [lang, id] of Object.entries(APPROVED)) voices[lang] = checkVoice(voiceEntry(raw, lang), id, installDir);
  return { python, voices };
}
const buildArgs = (modelPath, outFile, text) => ['-I', '-X', 'utf8', '-m', 'piper', '-m', modelPath, '-f', outFile, '--', text];

function createPiperAdapter(options = {}) {
  const root = path.resolve(options.root || path.resolve(__dirname, '..'));
  const installDir = path.resolve(options.installDir || path.join(root, INSTALL_DIR));
  const tmpDir = path.join(installDir, 'tmp');
  const spawnImpl = typeof options.spawn === 'function' ? options.spawn : childProcess.spawn;
  const num = (value, fallback) => Number.isFinite(value) && value > 0 ? value : fallback;
  const timeoutMs = num(options.timeoutMs, TIMEOUT_MS), graceMs = num(options.killGraceMs, KILL_GRACE_MS), maxLog = num(options.maxLog, MAX_LOG);
  // Relido a cada uso: instalar/atualizar as vozes não exige reiniciar o serviço.
  const readRaw = () => options.config !== undefined ? options.config : readConfigFile(root);
  const stats = { spawns: 0, kills: 0 };
  const hashes = new Map();
  let running = false, lingering = false;
  const inspect = () => inside(root, installDir) ? inspectConfig(readRaw(), installDir) : { python: null, voices: {} };

  function status() {
    const s = inspect(), langs = Object.keys(APPROVED);
    if (!s.python) return { configured: false, runtime: false, ready: [], missing: langs, reason: 'local-not-installed' };
    const ready = langs.filter(l => s.voices[l]), missing = langs.filter(l => !s.voices[l]);
    return { configured: missing.length === 0, runtime: true, ready, missing, reason: missing.length ? 'local-voice-missing' : null };
  }
  // Identidade de cache sem exigir runtime: voz aprovada + hash do modelo declarado + versão do Piper + formato.
  function identity(lang) {
    if (!Object.hasOwn(APPROVED, lang)) return null;
    const v = voiceEntry(readRaw(), lang);
    if (!v || v.id !== APPROVED[lang]) return null;
    let hash = typeof v.sha256 === 'string' && SHA256.test(v.sha256) ? v.sha256 : null;
    if (!hash) {
      const checked = inside(root, installDir) && checkVoice(v, APPROVED[lang], installDir);
      if (!checked) return null;
      const info = fs.statSync(checked.modelPath), stamp = `${checked.modelPath}:${info.size}:${info.mtimeMs}`;
      hash = hashes.get(stamp);
      if (!hash) { hash = crypto.createHash('sha256').update(fs.readFileSync(checked.modelPath)).digest('hex'); hashes.clear(); hashes.set(stamp, hash); }
    }
    return { provider: 'piper', voice: v.id, model: hash, config: v.configSha256 || null, runtime: RUNTIME_VERSION, format: 'wav-pcm', rate: 'model-default' };
  }

  function run(python, modelPath, outFile, text) {
    return new Promise((resolve, reject) => {
      let child, timer = null, grace = null, monitor = null, failure = null, logged = 0, done = false;
      const settle = error => { if (done) return; done = true; clearTimeout(timer); clearTimeout(grace); clearInterval(monitor); if (error) reject(error); else resolve(); };
      // Encerra SOMENTE o processo criado aqui (nunca por nome de imagem).
      const kill = code => {
        if (failure || done) return;
        failure = code; stats.kills++;
        grace = setTimeout(() => {
          // Sem confirmação de saída, conserva o bloqueio de CPU até close.
          lingering = true;
          try { child.kill('SIGKILL'); } catch { /* somente este filho */ }
          settle(new LocalTtsError(code));
        }, graceMs);
        try { child.kill(); } catch { /* já terminou */ }
      };
      try {
        child = spawnImpl(python, buildArgs(modelPath, outFile, text), {
          cwd: tmpDir, shell: false, windowsHide: true, stdio: ['ignore', 'pipe', 'pipe'],
          env: { ...process.env, PYTHONUTF8: '1', PYTHONIOENCODING: 'utf-8' },
        });
      } catch { return reject(new LocalTtsError('local-failed')); }
      stats.spawns++;
      const count = chunk => { logged += chunk.length; if (logged > maxLog) kill('local-failed'); };
      child.stdout?.on('data', count);
      child.stderr?.on('data', count);
      child.on('error', () => settle(new LocalTtsError(failure || 'local-failed')));
      child.on('close', code => {
        if (lingering) {
          lingering = false; running = false;
          fsp.rm(outFile, { force: true }).then(() => fsp.rmdir(path.dirname(outFile))).catch(() => {});
        }
        settle(failure ? new LocalTtsError(failure) : code === 0 ? null : new LocalTtsError('local-failed'));
      });
      timer = setTimeout(() => kill('timeout'), timeoutMs);
      monitor = setInterval(() => {
        fsp.stat(outFile).then(info => { if (!done && info.size > MAX_WAV) kill('bad-audio'); }).catch(() => {});
      }, 100);
    });
  }

  // Uma geração por vez (CPU): outra chamada simultânea recebe 'busy', sem fila.
  async function synthesize(lang, text) {
    if (typeof text !== 'string' || !text.trim() || text.length > MAX_TEXT || CONTROL.test(text)) throw new LocalTtsError('local-failed');
    const s = inspect();
    if (!s.python) throw new LocalTtsError('local-not-installed');
    const voice = Object.hasOwn(APPROVED, lang) ? s.voices[lang] : null;
    if (!voice) throw new LocalTtsError('local-voice-missing');
    if (running) throw new LocalTtsError('busy');
    running = true;
    let outFile = null, workDir = null;
    try {
      await fsp.mkdir(tmpDir, { recursive: true });
      if (!inside(installDir, tmpDir)) throw new LocalTtsError('local-failed');
      workDir = await fsp.mkdtemp(path.join(tmpDir, 'piper-'));
      outFile = path.join(workDir, `${crypto.randomBytes(12).toString('hex')}.wav`);
      await run(s.python, voice.modelPath, outFile, text);
      const info = await fsp.lstat(outFile).catch(() => null);
      if (!info || !info.isFile() || info.size > MAX_WAV) throw new LocalTtsError('bad-audio');
      const buf = await fsp.readFile(outFile);
      if (!parseWav(buf)) throw new LocalTtsError('bad-audio');
      return buf;
    } finally {
      running = lingering;
      if (!lingering) {
        if (outFile) await fsp.rm(outFile, { force: true }).catch(() => {}); // um arquivo, nunca recursivo
        if (workDir) await fsp.rmdir(workDir).catch(() => {});
      }
    }
  }

  return Object.freeze({ engine: 'piper', status, identity, synthesize, stats, installDir, get busy() { return running; } });
}

module.exports = { createPiperAdapter, parseWav, readConfigFile, inspectConfig, buildArgs, LocalTtsError, APPROVED, CONFIG_FILE, INSTALL_DIR, RUNTIME_VERSION, MAX_WAV };
