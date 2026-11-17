#!/usr/bin/env node
// Serviço local da prévia Acclivitas: serve SOMENTE os arquivos da prévia (design/acclivitas) e gera a voz neural das
// atividades LISTEN. Sem dependências além do Node 22.
//   node tools/preview-audio-server.cjs [--port 8787]
// Provedor PADRÃO: Piper LOCAL (tools/local-tts-piper.cjs), WAV gerado na CPU deste computador, sem API, chave ou rede.
// Azure Speech (MP3, pago por uso) só com opção EXPLÍCITA: ACCLIVITAS_TTS_PROVIDER=azure ou createAudioServer({ provider: 'azure' });
// nesse caso as credenciais ficam só no servidor (AZURE_SPEECH_KEY/AZURE_SPEECH_REGION, ambiente ou .acclivitas-audio.env).
// O navegador envia apenas o localizador do item {language, level, unit, step, index}; o texto vem do conteúdo carregado.
// Áudio gerado fica em .acclivitas-audio-cache/ (ignorado pelo Git); repetir a frase não gera de novo.
// require() não abre porta: use createAudioServer(...) (testes injetam root, cacheDir, provider, config, fetch e localTts).
'use strict';
const http = require('node:http');
const fs = require('node:fs');
const fsp = require('node:fs/promises');
const path = require('node:path');
const vm = require('node:vm');
const crypto = require('node:crypto');
const { createPiperAdapter, parseWav, APPROVED: LOCAL_VOICES } = require('./local-tts-piper.cjs');

const REPO_ROOT = path.resolve(__dirname, '..');
const ENV_FILE = '.acclivitas-audio.env';
const CACHE_DIR = '.acclivitas-audio-cache';
const ENTRY = '/previews/welcome-motion-prototype.html';
const DEFAULT_PORT = 8787;
const HOST = '127.0.0.1';
const LEVELS = Object.freeze(['A1', 'A2', 'B1', 'B2']);
const FORMAT = 'audio-24khz-48kbitrate-mono-mp3';
const RATE = '-10%';
const CACHE_VERSION = 1;
const MAX_TEXT = 4000;            // caracteres do texto do item; acima disso a voz neural recusa (sem cortar a frase).
const MAX_BODY = 1024;            // bytes do pedido JSON (só o localizador).
const MAX_AUDIO = 8 * 1024 * 1024; // bytes do MP3 aceito do provedor.
const MAX_LOCAL_AUDIO = 16 * 1024 * 1024; // bytes do WAV PCM local (sem compressão).
const MAX_STATIC = 16 * 1024 * 1024;
const UPSTREAM_TIMEOUT_MS = 20000;
const MAX_CONCURRENT = 2;         // gerações simultâneas (frases diferentes); acima disso responde 429, sem fila.

// Vozes neurais aprovadas (uma por idioma). O idioma-base de item.locale escolhe a voz; nunca outra língua.
const VOICES = Object.freeze({
  en: Object.freeze({ voice: 'en-US-JennyNeural', locale: 'en-US' }),
  es: Object.freeze({ voice: 'es-ES-ElviraNeural', locale: 'es-ES' }),
  fr: Object.freeze({ voice: 'fr-FR-DeniseNeural', locale: 'fr-FR' }),
  it: Object.freeze({ voice: 'it-IT-ElsaNeural', locale: 'it-IT' }),
  de: Object.freeze({ voice: 'de-DE-KatjaNeural', locale: 'de-DE' }),
});
function voiceFor(locale) {
  const lang = typeof locale === 'string' ? locale.trim().replace(/_/g, '-').toLowerCase().split('-')[0] : '';
  return lang && Object.hasOwn(VOICES, lang) ? VOICES[lang] : null;
}

const XML_ESCAPES = { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&apos;' };
const escapeXml = text => String(text).replace(/[&<>"']/g, c => XML_ESCAPES[c]);
// Caracteres proibidos em XML 1.0: o item com eles não vai ao provedor.
const XML_INVALID = /[\u0000-\u0008\u000B\u000C\u000E-\u001F￾￿]/;
function buildSsml(text, voice) {
  return `<speak version='1.0' xmlns='http://www.w3.org/2001/10/synthesis' xml:lang='${voice.locale}'>` +
    `<voice name='${voice.voice}'><prosody rate='${RATE}'>${escapeXml(text)}</prosody></voice></speak>`;
}
function cacheKey(text, voice) {
  const material = JSON.stringify({ v: CACHE_VERSION, provider: 'azure', voice: voice.voice, locale: voice.locale, rate: RATE, format: FORMAT, text });
  return crypto.createHash('sha256').update(material, 'utf8').digest('hex');
}
// Piper: provedor, voz, hash do modelo, versão do motor, formato e velocidade entram na chave (separa de MP3 Azure e de outras versões).
function localCacheKey(text, identity) {
  const material = JSON.stringify({ v: CACHE_VERSION, ...identity, text });
  return crypto.createHash('sha256').update(material, 'utf8').digest('hex');
}
const LOCAL_FORMAT = 'wav';
const LOCAL_ERRORS = Object.freeze({ 'local-not-installed': 'localNotInstalled', 'local-voice-missing': 'localVoiceMissing', busy: 'busy', timeout: 'localTimeout', 'bad-audio': 'localBadAudio', 'local-failed': 'localFailed' });
const baseLang = locale => typeof locale === 'string' ? locale.trim().replace(/_/g, '-').toLowerCase().split('-')[0] : '';
function resolveProvider(value, env = process.env) {
  const raw = value !== undefined ? value : env.ACCLIVITAS_TTS_PROVIDER;
  return typeof raw === 'string' && raw.trim().toLowerCase() === 'azure' ? 'azure' : 'piper';
}
// MP3: cabeçalho ID3 ou quadro MPEG (11 bits de sincronia). JSON/HTML de erro nunca passa.
function looksLikeMp3(buf) {
  if (!buf || buf.length < 4) return false;
  if (buf[0] === 0x49 && buf[1] === 0x44 && buf[2] === 0x33) return true;
  return buf[0] === 0xff && (buf[1] & 0xe0) === 0xe0;
}

// ---------- configuração ----------
const KEY_RE = /^[A-Za-z0-9]{16,128}$/;
const REGION_RE = /^[a-z0-9]{2,40}$/;
// Arquivo KEY=VALUE simples (sem expansão nem execução). Só as duas chaves conhecidas são lidas.
function readEnvFile(file) {
  let raw;
  try { raw = fs.readFileSync(file, 'utf8'); } catch { return {}; }
  const out = {};
  for (const line of raw.replace(/^﻿/, '').split(/\r?\n/)) {
    const m = /^\s*(AZURE_SPEECH_KEY|AZURE_SPEECH_REGION)\s*=\s*(.*?)\s*$/.exec(line);
    if (!m) continue;
    let value = m[2];
    if (value.length >= 2 && (value[0] === '"' || value[0] === "'") && value.at(-1) === value[0]) value = value.slice(1, -1);
    out[m[1]] = value.trim();
  }
  return out;
}
function normalizeConfig(input) {
  const c = input && typeof input === 'object' ? input : {};
  const key = typeof c.key === 'string' ? c.key.trim() : '';
  const region = typeof c.region === 'string' ? c.region.trim().toLowerCase() : '';
  const configured = KEY_RE.test(key) && REGION_RE.test(region);
  return Object.freeze({ key: configured ? key : '', region: configured ? region : '', configured });
}
// Ambiente do processo tem precedência sobre o arquivo local.
function loadConfig(root = REPO_ROOT, env = process.env) {
  const file = readEnvFile(path.join(root, ENV_FILE));
  return normalizeConfig({ key: env.AZURE_SPEECH_KEY || file.AZURE_SPEECH_KEY, region: env.AZURE_SPEECH_REGION || file.AZURE_SPEECH_REGION });
}

// ---------- catálogo de frases LISTEN ----------
// Executa em vm a mesma cadeia de conteúdo do HTML (dados + biblioteca + fontes autorais + learning-courses.js).
// Scripts depois de learning-courses.js (progresso, áudio e a prévia) não são carregados.
function loadCatalog(designDir) {
  const previews = path.join(designDir, 'previews');
  const html = fs.readFileSync(path.join(previews, 'welcome-motion-prototype.html'), 'utf8');
  const srcs = [...html.matchAll(/<script\b[^>]*\bsrc="([^"]+)"[^>]*><\/script>/g)].map(m => m[1]);
  const end = srcs.indexOf('learning-courses.js');
  if (end < 0) throw new Error('learning-courses.js ausente no HTML da prévia');
  const scope = { window: {} };
  vm.createContext(scope);
  for (const src of srcs.slice(0, end + 1)) {
    if (!/^(\.\.\/content\/)?[a-z0-9-]+\.js$/.test(src)) throw new Error(`script de conteúdo inesperado: ${src}`);
    const file = path.resolve(previews, src);
    if (!file.startsWith(designDir + path.sep)) throw new Error(`script fora da prévia: ${src}`);
    vm.runInContext(fs.readFileSync(file, 'utf8'), scope, { filename: src, timeout: 10000 });
  }
  const w = scope.window;
  const tracks = w.coursePreviewTracks && typeof w.coursePreviewTracks === 'object' ? w.coursePreviewTracks : null;
  const firsts = w.coursePreviewUnits && typeof w.coursePreviewUnits === 'object' ? w.coursePreviewUnits : {};
  const entries = new Map();
  const langs = tracks ? Object.keys(tracks) : Object.keys(firsts);
  for (const lang of langs) for (const level of LEVELS) {
    const list = tracks ? (Object.hasOwn(tracks[lang] || {}, level) ? tracks[lang][level] : []) : (Object.hasOwn(firsts[lang] || {}, level) ? [firsts[lang][level]] : []);
    for (const unit of Array.isArray(list) ? list : []) {
      if (!unit || typeof unit.id !== 'string' || !Array.isArray(unit.steps)) continue;
      unit.steps.forEach((step, s) => (Array.isArray(step?.items) ? step.items : []).forEach((item, i) => {
        if (!item || item.kind !== 'LISTEN') return;
        const text = String(item.speakText || item.reference || '').trim();
        const locale = typeof item.locale === 'string' ? item.locale : '';
        // Chave estável por posição: EN/ES legados não têm item.id.
        if (text) entries.set(`${lang}|${level}|${unit.id}|${s}|${i}`, Object.freeze({ text, locale, id: typeof item.id === 'string' ? item.id : null }));
      }));
    }
  }
  return entries;
}

// O pedido traz exatamente estas cinco chaves, com tipos e faixas fixas; nada de texto, URL ou gabarito.
const LOCATOR_KEYS = ['language', 'level', 'unit', 'step', 'index'];
function parseLocator(value) {
  if (!value || typeof value !== 'object' || Array.isArray(value)) return null;
  const keys = Object.keys(value);
  if (keys.length !== LOCATOR_KEYS.length || !LOCATOR_KEYS.every(k => keys.includes(k))) return null;
  const { language, level, unit, step, index } = value;
  if (typeof language !== 'string' || !/^[a-z]{2,3}$/.test(language)) return null;
  if (!LEVELS.includes(level)) return null;
  if (typeof unit !== 'string' || !/^[a-z0-9][a-z0-9-]{1,63}$/.test(unit)) return null;
  if (!Number.isInteger(step) || step < 0 || step > 4 || !Number.isInteger(index) || index < 0 || index > 4) return null;
  return `${language}|${level}|${unit}|${step}|${index}`;
}

// Mensagens seguras: nunca incluem chave, cabeçalhos ou corpo do provedor.
const ERRORS = Object.freeze({
  badRequest: [400, 'bad-request', 'Pedido de áudio inválido.'],
  notFound: [404, 'not-found', 'Esta atividade não tem frase para ouvir.'],
  noVoice: [404, 'no-voice', 'Não há voz neural aprovada para este idioma.'],
  tooLong: [422, 'too-long', 'A frase é longa demais para a voz neural.'],
  notConfigured: [503, 'not-configured', 'A voz neural não está configurada neste computador.'],
  busy: [429, 'busy', 'Muitas frases sendo preparadas; tente de novo em instantes.'],
  auth: [502, 'auth', 'O serviço de voz recusou a credencial configurada.'],
  rate: [503, 'rate-limited', 'O serviço de voz atingiu o limite de uso; tente mais tarde.'],
  rejected: [502, 'rejected', 'O serviço de voz recusou esta frase.'],
  timeout: [504, 'timeout', 'O serviço de voz demorou demais para responder.'],
  unavailable: [502, 'unavailable', 'O serviço de voz está indisponível agora.'],
  badAudio: [502, 'bad-audio', 'O serviço de voz devolveu um áudio inválido.'],
  forbidden: [403, 'forbidden', 'Origem não permitida.'],
  method: [405, 'method', 'Método não permitido.'],
  mediaType: [415, 'media-type', 'Envie JSON.'],
  tooLarge: [413, 'too-large', 'Pedido grande demais.'],
  localNotInstalled: [503, 'local-not-installed', 'As vozes locais ainda precisam ser instaladas neste computador.'],
  localVoiceMissing: [503, 'local-voice-missing', 'A voz local deste idioma ainda precisa ser instalada neste computador.'],
  localFailed: [502, 'local-failed', 'A voz local não conseguiu gerar esta frase.'],
  localTimeout: [504, 'timeout', 'A voz local demorou demais para gerar a frase.'],
  localBadAudio: [502, 'bad-audio', 'A voz local gerou um áudio inválido.'],
});
function upstreamError(status) {
  if (status === 401 || status === 403) return 'auth';
  if (status === 429) return 'rate';
  if (status === 400) return 'rejected';
  return 'unavailable';
}
class AudioError extends Error { constructor(code) { super(code); this.code = code; } }

// ---------- arquivos estáticos ----------
const TYPES = Object.freeze({
  '.html': 'text/html; charset=utf-8', '.js': 'text/javascript; charset=utf-8', '.css': 'text/css; charset=utf-8',
  '.svg': 'image/svg+xml', '.png': 'image/png', '.jpg': 'image/jpeg', '.jpeg': 'image/jpeg', '.webp': 'image/webp', '.gif': 'image/gif', '.ico': 'image/x-icon',
  '.woff': 'font/woff', '.woff2': 'font/woff2', '.ttf': 'font/ttf', '.otf': 'font/otf',
  '.wav': 'audio/wav', '.mp3': 'audio/mpeg', '.ogg': 'audio/ogg', '.m4a': 'audio/mp4',
});
// Só estas pastas/arquivos de design/acclivitas são públicos (testes, documentos, zips e o restante do repositório não).
const PUBLIC_DIRS = new Set(['previews', 'content', 'assets']);
const PUBLIC_FILES = new Set(['tokens.css', 'styles.css']);
// Converte o caminho da URL em arquivo dentro da prévia, ou null. Rejeita %2F/%5C, "..", ".", dotfiles, NUL e barras invertidas.
function staticTarget(designDir, pathname) {
  if (typeof pathname !== 'string' || !pathname.startsWith('/') || /%(2f|5c|00)/i.test(pathname)) return null;
  let decoded;
  try { decoded = decodeURIComponent(pathname); } catch { return null; }
  if (/[\\\0]/.test(decoded) || decoded.includes('%')) return null;
  const parts = decoded.split('/').slice(1);
  if (!parts.length || parts.some(p => !p || p === '.' || p === '..' || p.startsWith('.') || p.includes(':'))) return null;
  if (parts.length === 1 ? !PUBLIC_FILES.has(parts[0]) : !PUBLIC_DIRS.has(parts[0])) return null;
  if (!Object.hasOwn(TYPES, path.extname(parts.at(-1)).toLowerCase())) return null;
  const file = path.resolve(designDir, ...parts);
  return file.startsWith(designDir + path.sep) ? file : null;
}

// ---------- servidor ----------
function createAudioServer(options = {}) {
  const root = path.resolve(options.root || REPO_ROOT);
  const designDir = path.join(root, 'design', 'acclivitas');
  const realDesign = fs.realpathSync(designDir);
  const cacheDir = path.resolve(options.cacheDir || path.join(root, CACHE_DIR));
  const provider = resolveProvider(options.provider);
  // Chave Azure só é lida com o provedor Azure escolhido explicitamente; o padrão local nunca chama a rede.
  const config = normalizeConfig(provider !== 'azure' ? {} : options.config === undefined ? loadConfig(root) : options.config);
  const local = provider !== 'piper' ? null : options.localTts && typeof options.localTts.synthesize === 'function'
    ? options.localTts : createPiperAdapter({ root, ...(options.localTts && typeof options.localTts === 'object' ? options.localTts : {}) });
  const fetchImpl = typeof options.fetch === 'function' ? options.fetch : globalThis.fetch;
  const timeoutMs = Number.isFinite(options.timeoutMs) && options.timeoutMs > 0 ? options.timeoutMs : UPSTREAM_TIMEOUT_MS;
  const maxConcurrent = Number.isInteger(options.maxConcurrent) && options.maxConcurrent > 0 ? options.maxConcurrent : MAX_CONCURRENT;
  const log = typeof options.log === 'function' ? options.log : () => {};
  const catalog = options.catalog instanceof Map ? options.catalog : loadCatalog(designDir);
  const inflight = new Map();
  const stats = { upstreamCalls: 0, localCalls: 0, cacheHits: 0 };
  let active = 0, port = null;

  const allowedHosts = () => port === null ? [] : [`127.0.0.1:${port}`, `localhost:${port}`];
  const hostOk = req => allowedHosts().includes(String(req.headers.host || '').toLowerCase());
  // API só para a própria prévia: Origin (quando enviado; obrigatório no POST) igual ao host local; Sec-Fetch-Site same-origin.
  function sameOrigin(req, required) {
    const origin = req.headers.origin;
    if (origin === undefined) { if (required) return false; }
    else if (!allowedHosts().some(h => origin === `http://${h}`) || origin !== `http://${String(req.headers.host).toLowerCase()}`) return false;
    const site = req.headers['sec-fetch-site'];
    return site === undefined || site === 'same-origin' || (!required && site === 'none');
  }

  const baseHeaders = { 'X-Content-Type-Options': 'nosniff', 'Referrer-Policy': 'no-referrer', 'Cross-Origin-Resource-Policy': 'same-origin' };
  function sendJson(res, status, body) {
    const data = Buffer.from(JSON.stringify(body));
    res.writeHead(status, { ...baseHeaders, 'Content-Type': 'application/json; charset=utf-8', 'Content-Length': data.length, 'Cache-Control': 'no-store' });
    res.end(data);
  }
  function sendError(res, code) { const [status, error, message] = ERRORS[code]; sendJson(res, status, { error, message }); }
  function sendAudio(res, buf, source, type = 'audio/mpeg') {
    res.writeHead(200, { ...baseHeaders, 'Content-Type': type, 'Content-Length': buf.length, 'Cache-Control': 'no-store', 'X-Acclivitas-Audio': source });
    res.end(buf);
  }

  function readBody(req) {
    return new Promise((resolve, reject) => {
      const chunks = []; let size = 0, failed = false;
      req.on('data', chunk => {
        if (failed) return;
        size += chunk.length;
        if (size > MAX_BODY) { failed = true; reject(new AudioError('tooLarge')); req.resume(); return; }
        chunks.push(chunk);
      });
      req.on('end', () => { if (!failed) resolve(Buffer.concat(chunks)); });
      req.on('error', () => { if (!failed) { failed = true; reject(new AudioError('badRequest')); } });
    });
  }

  async function readCache(file, wav = false) {
    try {
      const buf = await fsp.readFile(file);
      if (wav) return buf.length <= MAX_LOCAL_AUDIO && parseWav(buf) ? buf : null;
      return buf.length && buf.length <= MAX_AUDIO && looksLikeMp3(buf) ? buf : null;
    } catch { return null; }
  }
  // Gravação atômica: arquivo temporário no mesmo diretório e rename. Falha de disco não impede a resposta.
  async function writeCache(file, buf) {
    const tmp = `${file}.${process.pid}.${crypto.randomBytes(6).toString('hex')}.tmp`;
    try {
      await fsp.mkdir(cacheDir, { recursive: true });
      await fsp.writeFile(tmp, buf, { flag: 'wx' });
      await fsp.rename(tmp, file);
    } catch {
      log('aviso: não foi possível gravar o cache de áudio');
      await fsp.rm(tmp, { force: true }).catch(() => {});
    }
  }
  async function readLimited(response) {
    const declared = Number(response.headers.get('content-length'));
    if (Number.isFinite(declared) && declared > MAX_AUDIO) throw new AudioError('badAudio');
    if (!response.body || typeof response.body.getReader !== 'function') {
      const buf = Buffer.from(await response.arrayBuffer());
      if (buf.length > MAX_AUDIO) throw new AudioError('badAudio');
      return buf;
    }
    const reader = response.body.getReader(), chunks = [];
    let size = 0;
    for (;;) {
      const { done, value } = await reader.read();
      if (done) break;
      size += value.length;
      if (size > MAX_AUDIO) { try { await reader.cancel(); } catch { /* ignorado */ } throw new AudioError('badAudio'); }
      chunks.push(Buffer.from(value));
    }
    return Buffer.concat(chunks);
  }
  // Uma chamada ao Azure, sem novas tentativas automáticas.
  async function synthesize(text, voice) {
    const ctrl = new AbortController();
    const timer = setTimeout(() => ctrl.abort(), timeoutMs);
    stats.upstreamCalls++;
    try {
      let response;
      try {
        response = await fetchImpl(`https://${config.region}.tts.speech.microsoft.com/cognitiveservices/v1`, {
          method: 'POST',
          headers: { 'Ocp-Apim-Subscription-Key': config.key, 'Content-Type': 'application/ssml+xml', 'X-Microsoft-OutputFormat': FORMAT, 'User-Agent': 'AcclivitasPreview' },
          body: buildSsml(text, voice),
          signal: ctrl.signal,
        });
      } catch { throw new AudioError(ctrl.signal.aborted ? 'timeout' : 'unavailable'); }
      if (!response.ok) {
        try { await response.body?.cancel?.(); } catch { /* ignorado */ }
        throw new AudioError(upstreamError(response.status));
      }
      if (!/^audio\/mpeg\b/i.test(response.headers.get('content-type') || '')) throw new AudioError('badAudio');
      let buf;
      try { buf = await readLimited(response); } catch (error) { throw error instanceof AudioError ? error : new AudioError(ctrl.signal.aborted ? 'timeout' : 'unavailable'); }
      if (!looksLikeMp3(buf)) throw new AudioError('badAudio');
      return buf;
    } finally { clearTimeout(timer); }
  }
  // Piper local: cache WAV primeiro (funciona sem runtime); depois exige runtime + voz do idioma. Erro local nunca chama Azure.
  async function localAudio(entry) {
    const lang = baseLang(entry.locale);
    if (!lang || !Object.hasOwn(LOCAL_VOICES, lang)) throw new AudioError('noVoice');
    if (entry.text.length > MAX_TEXT || /[\u0000-\u001F\u007F]/.test(entry.text)) throw new AudioError('tooLong');
    const identity = local.identity(lang);
    const key = identity ? localCacheKey(entry.text, identity) : null, file = key && path.join(cacheDir, `${key}.wav`);
    const cached = file ? await readCache(file, true) : null;
    if (cached) { stats.cacheHits++; return { buf: cached, source: 'cache', type: 'audio/wav' }; }
    const st = local.status();
    if (!st.runtime) throw new AudioError('localNotInstalled');
    if (!key || !st.ready.includes(lang)) throw new AudioError('localVoiceMissing');
    if (inflight.has(key)) return { buf: await inflight.get(key), source: 'shared', type: 'audio/wav' };
    if (active >= maxConcurrent) throw new AudioError('busy');
    active++;
    const job = (async () => {
      try {
        stats.localCalls++;
        let buf;
        try { buf = await local.synthesize(lang, entry.text); } catch (error) { throw new AudioError(LOCAL_ERRORS[error?.code] || 'localFailed'); }
        if (!Buffer.isBuffer(buf) || buf.length > MAX_LOCAL_AUDIO || !parseWav(buf)) throw new AudioError('localBadAudio');
        await writeCache(file, buf);
        return buf;
      } finally { active--; inflight.delete(key); }
    })();
    inflight.set(key, job);
    return { buf: await job, source: 'local', type: 'audio/wav' };
  }
  // Cache primeiro (funciona sem chave e sem rede); depois deduplicação por chave e limite de gerações simultâneas.
  async function audioFor(entry) {
    if (provider === 'piper') return localAudio(entry);
    const voice = voiceFor(entry.locale);
    if (!voice) throw new AudioError('noVoice');
    if (entry.text.length > MAX_TEXT || XML_INVALID.test(entry.text)) throw new AudioError('tooLong');
    const key = cacheKey(entry.text, voice), file = path.join(cacheDir, `${key}.mp3`);
    const cached = await readCache(file);
    if (cached) { stats.cacheHits++; return { buf: cached, source: 'cache' }; }
    if (!config.configured) throw new AudioError('notConfigured');
    if (inflight.has(key)) return { buf: await inflight.get(key), source: 'shared' };
    if (active >= maxConcurrent) throw new AudioError('busy');
    active++;
    const job = (async () => {
      try {
        const buf = await synthesize(entry.text, voice);
        await writeCache(file, buf);
        return buf;
      } finally { active--; inflight.delete(key); }
    })();
    inflight.set(key, job);
    return { buf: await job, source: 'azure' };
  }

  async function handleSpeech(req, res) {
    if (req.method !== 'POST') return sendError(res, 'method');
    if (!sameOrigin(req, true)) return sendError(res, 'forbidden');
    if (!/^application\/json(\s*;|$)/i.test(String(req.headers['content-type'] || ''))) return sendError(res, 'mediaType');
    let locator;
    try {
      const body = await readBody(req);
      locator = parseLocator(JSON.parse(body.toString('utf8')));
    } catch (error) { return sendError(res, error instanceof AudioError ? error.code : 'badRequest'); }
    if (!locator) return sendError(res, 'badRequest');
    const entry = catalog.get(locator);
    if (!entry) return sendError(res, 'notFound');
    try {
      const { buf, source, type } = await audioFor(entry);
      sendAudio(res, buf, source, type);
    } catch (error) {
      const code = error instanceof AudioError && Object.hasOwn(ERRORS, error.code) ? error.code : 'unavailable';
      if (!(error instanceof AudioError)) log('aviso: falha interna ao preparar áudio');
      sendError(res, code);
    }
  }

  async function handleStatic(req, res, pathname) {
    if (req.method !== 'GET' && req.method !== 'HEAD') { res.writeHead(405, { ...baseHeaders, Allow: 'GET, HEAD' }); return res.end(); }
    const notFound = () => { res.writeHead(404, { ...baseHeaders, 'Content-Type': 'text/plain; charset=utf-8' }); res.end('Não encontrado.'); };
    const target = staticTarget(designDir, pathname);
    if (!target) return notFound();
    let real, info;
    // realpath: links simbólicos/junções que saem da prévia são negados.
    try { real = await fsp.realpath(target); info = await fsp.stat(real); } catch { return notFound(); }
    if (!real.startsWith(realDesign + path.sep) || !info.isFile() || info.size > MAX_STATIC) return notFound();
    const headers = { ...baseHeaders, 'Content-Type': TYPES[path.extname(real).toLowerCase()], 'Content-Length': info.size, 'Cache-Control': 'no-cache' };
    res.writeHead(200, headers);
    if (req.method === 'HEAD') return res.end();
    fs.createReadStream(real).on('error', () => res.destroy()).pipe(res);
  }

  async function handle(req, res) {
    if (!hostOk(req)) { res.writeHead(421, { ...baseHeaders, 'Content-Type': 'text/plain; charset=utf-8' }); return res.end('Host não permitido.'); }
    let url;
    try { url = new URL(req.url, 'http://127.0.0.1'); } catch { res.writeHead(400, baseHeaders); return res.end(); }
    const pathname = url.pathname;
    if (pathname === '/api/audio/status') {
      if (req.method !== 'GET') return sendError(res, 'method');
      if (!sameOrigin(req, false)) return sendError(res, 'forbidden');
      // Nenhuma chamada ao provedor; sem segredo nem caminhos. Áudio já gerado continua disponível (cache).
      if (provider === 'piper') {
        const st = local.status();
        return sendJson(res, 200, { provider: 'piper', configured: st.configured, cache: true, languages: st.ready, missing: st.missing, reason: st.reason, format: LOCAL_FORMAT });
      }
      return sendJson(res, 200, { provider: 'azure', configured: config.configured, cache: true, languages: Object.keys(VOICES), format: FORMAT });
    }
    if (pathname === '/api/audio/speech') return handleSpeech(req, res);
    if (pathname.startsWith('/api/')) return sendError(res, 'notFound');
    if (pathname === '/' || pathname === '') {
      if (req.method !== 'GET' && req.method !== 'HEAD') { res.writeHead(405, { ...baseHeaders, Allow: 'GET, HEAD' }); return res.end(); }
      res.writeHead(302, { ...baseHeaders, Location: ENTRY });
      return res.end();
    }
    return handleStatic(req, res, pathname);
  }

  const server = http.createServer((req, res) => {
    handle(req, res).catch(() => { if (!res.headersSent) sendError(res, 'unavailable'); else res.destroy(); });
  });
  server.headersTimeout = 15000;
  server.requestTimeout = 30000;

  function listen(wanted = DEFAULT_PORT, host = HOST) {
    return new Promise((resolve, reject) => {
      server.once('error', reject);
      server.listen(wanted, host, () => {
        server.off('error', reject);
        port = server.address().port;
        resolve({ port, url: `http://${host}:${port}${ENTRY}` });
      });
    });
  }
  const close = () => new Promise(resolve => { server.closeAllConnections?.(); server.close(() => resolve()); });
  return Object.freeze({ server, listen, close, stats, provider, catalogSize: catalog.size, cacheDir, get port() { return port; },
    get configured() { return provider === 'piper' ? local.status().configured : config.configured; },
    get localStatus() { return local ? local.status() : null; } });
}

function parsePort(argv, env) {
  const at = argv.indexOf('--port');
  const raw = at >= 0 ? argv[at + 1] : env.ACCLIVITAS_AUDIO_PORT;
  if (raw === undefined) return DEFAULT_PORT;
  const value = Number(raw);
  if (!Number.isInteger(value) || value < 1 || value > 65535) throw new Error('Porta inválida.');
  return value;
}

if (require.main === module) {
  (async () => {
    const port = parsePort(process.argv.slice(2), process.env);
    const app = createAudioServer({ log: message => console.warn(message) });
    const { url } = await app.listen(port);
    console.log(`Prévia Acclivitas: ${url}`);
    console.log(`Frases para ouvir no catálogo: ${app.catalogSize}`);
    if (app.provider === 'piper') {
      const st = app.localStatus;
      console.log(st.configured ? 'Voz neural local (Piper): pronta para EN, ES, FR, IT e DE.'
        : !st.runtime ? 'Voz neural local (Piper): não instalada. Rode tools\\setup-local-tts.ps1 (veja docs/vozes-locais.md). Áudios já gerados (cache) continuam disponíveis.'
        : `Voz neural local (Piper): faltam vozes para ${st.missing.join(', ')}. Rode tools\\setup-local-tts.ps1 de novo.`);
    } else console.log(app.configured ? 'Voz neural: configurada (Azure Speech, opção explícita; uso pago por chamada).' : `Voz neural Azure: não configurada. Áudios já gerados (cache) continuam disponíveis; veja docs/audio-da-previa.md.`);
    const stop = () => app.close().then(() => process.exit(0));
    process.on('SIGINT', stop);
    process.on('SIGTERM', stop);
  })().catch(error => { console.error(`Não foi possível iniciar o serviço de áudio: ${error.message}`); process.exit(1); });
}

module.exports = {
  createAudioServer, loadCatalog, loadConfig, readEnvFile, normalizeConfig, parseLocator, staticTarget,
  voiceFor, buildSsml, escapeXml, cacheKey, localCacheKey, resolveProvider, looksLikeMp3, upstreamError,
  VOICES, LOCAL_VOICES, ERRORS, FORMAT, LOCAL_FORMAT, RATE, MAX_TEXT, MAX_BODY, MAX_AUDIO, MAX_LOCAL_AUDIO, ENTRY, DEFAULT_PORT,
};
