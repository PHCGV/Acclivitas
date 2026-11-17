// Áudio das atividades LISTEN da prévia (sem dependências; também carregável por require() nos testes).
// Ordem de preferência: voz neural do serviço local (tools/preview-audio-server.cjs: Piper local em WAV por padrão,
// Azure em MP3 só se escolhido explicitamente no servidor), quando a prévia é aberta por ele;
// depois, uma voz do navegador (speechSynthesis) do MESMO idioma do item. Nunca usa voz de outro idioma.
// Cada reprodução recebe um token: eventos de fala, respostas de rede e eventos de mídia antigos são ignorados.
// Não há fila: um novo pedido cancela o anterior. Não há reprodução automática nem pré-geração.
(function (root, factory) {
  'use strict';
  const api = factory();
  if (typeof module === 'object' && module && module.exports) module.exports = api;
  if (root && typeof root === 'object' && root.document) root.AcclivitasAudio = api;
})(typeof globalThis !== 'undefined' ? globalThis : this, function () {
  'use strict';
  const MESSAGES = Object.freeze({
    noApi: 'Este navegador não lê frases em voz alta. Use o texto e continue.',
    missingVoice: name => `Não há voz ${name ? `em ${name}` : 'neste idioma'} disponível neste navegador. Adicione uma voz desse idioma ao dispositivo ou use o texto.`,
    failed: 'Não foi possível reproduzir a voz. Você pode usar o texto.',
    noStart: 'A voz não começou a tocar. Tente de novo ou use o texto.',
    neuralFallback: 'Voz natural indisponível agora; usando uma voz do navegador.',
    neuralGuidance: 'Abra a prévia com o serviço de áudio para usar a voz neural.',
    localMissing: 'As vozes locais ainda precisam ser instaladas neste computador.',
    localVoiceMissing: name => `A voz local ${name ? `em ${name} ` : 'deste idioma '}ainda precisa ser instalada neste computador.`,
    aiCredit: 'Voz gerada por IA',
    loading: 'Preparando o áudio…',
    playing: 'Reproduzindo a frase.',
  });
  const DEFAULTS = Object.freeze({ voiceWaitMs: 1500, startTimeoutMs: 6000, neuralTimeoutMs: 65000, statusTimeoutMs: 3000, rate: 0.9 });

  // "fr_FR", "FR-fr" e "fr-FR" são a mesma etiqueta; o idioma-base é a primeira parte.
  const tag = value => typeof value === 'string' ? value.trim().replace(/_/g, '-').toLowerCase() : '';
  const base = value => tag(value).split('-')[0];
  // Voz do navegador para o locale do item: primeiro o locale exato, depois o idioma-base; em cada grupo, a local antes da remota.
  // Sem voz do idioma, devolve null (nunca outra língua).
  function voiceFor(voices, locale) {
    const want = tag(locale), lang = base(locale);
    if (!lang) return null;
    let list;
    try { list = Array.from(voices || []).filter(v => v && typeof v.lang === 'string'); } catch { return null; }
    const pick = group => group.find(v => v.localService === true) || group[0] || null;
    return pick(list.filter(v => tag(v.lang) === want)) || pick(list.filter(v => base(v.lang) === lang));
  }

  function createPlayer(options) {
    const o = options || {}, win = o.win || {};
    const cfg = { ...DEFAULTS };
    for (const key of Object.keys(DEFAULTS)) if (Number.isFinite(o[key]) && o[key] > 0) cfg[key] = o[key];
    const setTimer = o.setTimeout || ((fn, ms) => setTimeout(fn, ms));
    const clearTimer = o.clearTimeout || (id => clearTimeout(id));
    const fetchImpl = typeof o.fetch === 'function' ? o.fetch : typeof win.fetch === 'function' ? win.fetch.bind(win) : null;
    const endpoint = typeof o.endpoint === 'string' ? o.endpoint : '/api/audio';
    const onChange = typeof o.onChange === 'function' ? o.onChange : () => {};
    // neural: 'off' (arquivo local), 'unknown' (ainda não consultado), 'available' (serviço local respondeu) ou 'absent'.
    // local: null (sem serviço Piper), 'ready' ou 'missing' (Piper sem runtime/vozes instalados neste computador).
    let neural = o.neural === 'auto' && fetchImpl ? 'unknown' : 'off', probing = null, local = null;
    let token = 0, job = null, voicesSettled = false, lastClip = null;
    let state = Object.freeze({ key: null, status: 'idle', engine: null, notice: '', reveal: false, neural, local });
    const waiters = new Set();
    const synth = () => { try { return win.speechSynthesis || null; } catch { return null; } };
    const voices = () => { try { return Array.from(synth()?.getVoices?.() || []); } catch { return []; } };
    const set = patch => { state = Object.freeze({ ...state, ...patch }); onChange(state); };
    const live = t => t === token;

    // Catálogo de vozes: o navegador pode preenchê-lo depois (voiceschanged). getVoices() também inicia a carga em alguns navegadores.
    const onVoices = () => { voicesSettled = true; for (const wake of [...waiters]) wake(); };
    const s0 = synth();
    if (s0) {
      try {
        if (typeof s0.addEventListener === 'function') s0.addEventListener('voiceschanged', onVoices);
        else { const previous = s0.onvoiceschanged; s0.onvoiceschanged = function (event) { onVoices(); if (typeof previous === 'function') previous.call(this, event); }; }
      } catch { /* sem eventos: o prazo de espera decide */ }
      voices();
    }

    function after(j, ms, fn) { const id = setTimer(() => { j.timers.delete(id); fn(); }, ms); j.timers.add(id); return id; }
    function cancelTimer(j, id) { if (j.timers.delete(id)) clearTimer(id); }
    function dropMedia(j) {
      const audio = j.audio;
      if (audio) {
        audio.onplaying = audio.onended = audio.onerror = null;
        try { audio.pause(); } catch { /* já parado */ }
        try { audio.removeAttribute('src'); audio.load(); } catch { /* elemento simples */ }
        j.audio = null;
      }
      if (j.url) { try { win.URL.revokeObjectURL(j.url); } catch { /* já revogada */ } j.url = null; }
    }
    // Libera tudo o que pertence a um pedido: prazos, espera de vozes, rede, mídia e fala (handlers zerados antes do cancel).
    function release(j) {
      if (!j) return;
      for (const id of j.timers) clearTimer(id);
      j.timers.clear();
      if (j.wake) { waiters.delete(j.wake); j.wake = null; }
      if (j.abort) { try { j.abort.abort(); } catch { /* ignorado */ } j.abort = null; }
      dropMedia(j);
      if (j.utterance) {
        const u = j.utterance;
        u.onstart = u.onend = u.onerror = null;
        j.utterance = null;
        if (j.spoke) { j.spoke = false; try { synth()?.cancel(); } catch { /* ignorado */ } }
      }
    }
    function halt() { token++; const j = job; job = null; release(j); }
    // Encerramento de um pedido vivo: novo token, recursos liberados e um único estado final.
    function close(j, patch) { if (!live(j.token)) return; halt(); set(patch); }
    const finish = (j, patch = {}) => close(j, { status: 'ended', reveal: false, ...patch });
    const fail = (j, notice, patch = {}) => close(j, { status: 'error', notice, reveal: true, ...patch });
    const unavailable = (j, notice) => close(j, { status: 'unavailable', engine: null, notice, reveal: true });

    function normalize(r) {
      if (!r || typeof r !== 'object' || typeof r.key !== 'string' || !r.key) return null;
      const text = typeof r.text === 'string' ? r.text.trim() : '';
      if (!text || !base(r.locale)) return null;
      const locator = r.locator && typeof r.locator === 'object' ? { ...r.locator } : null;
      return { key: r.key, text, locale: r.locale, languageName: typeof r.languageName === 'string' ? r.languageName : '', locator };
    }
    // Pedido igual ainda em preparo: ignorado (sem fila). Qualquer outro caso cancela o anterior e começa do início.
    function play(request) {
      const r = normalize(request);
      if (!r) return false;
      if (job && job.key === r.key && state.key === r.key && state.status === 'loading') return false;
      halt();
      const j = { token: token, key: r.key, timers: new Set(), wake: null, abort: null, audio: null, url: null, utterance: null, spoke: false, localNotice: '' };
      job = j;
      set({ key: r.key, status: 'loading', engine: null, notice: '', reveal: false });
      run(j, r).catch(() => fail(j, MESSAGES.failed));
      return true;
    }
    // Cancelamento intencional (troca de item, saída, página oculta): volta a "parado", sem aviso e sem revelar texto.
    function stop() {
      const active = job !== null;
      halt();
      if (active || state.status === 'loading' || state.status === 'playing') set({ status: 'idle', engine: null, notice: '', reveal: false });
    }

    async function run(j, r) {
      let notice = '';
      if (r.locator && neural !== 'off') {
        const mode = await neuralMode();
        if (!live(j.token)) return;
        if (mode === 'available') {
          const result = await playNeural(j, r);
          if (result === 'ok' || !live(j.token)) return;
          // Voz local não instalada: aviso específico (nunca "navegador sem idioma"); o fallback continua no MESMO idioma.
          notice = j.localNotice || MESSAGES.neuralFallback;
        }
      }
      await playBrowser(j, r, notice);
    }

    function neuralMode() {
      if (neural !== 'unknown') return Promise.resolve(neural);
      if (!probing) probing = probe().then(mode => {
        probing = null;
        // Falha de rede não é definitiva: só 'available' e 'absent' (404 ou outro serviço) ficam memorizados.
        if (mode) { neural = mode; set({ neural, local }); }
        return mode || 'absent';
      });
      return probing;
    }
    async function probe() {
      const ctrl = typeof AbortController === 'function' ? new AbortController() : null;
      const id = setTimer(() => ctrl?.abort(), cfg.statusTimeoutMs);
      try {
        const res = await fetchImpl(`${endpoint}/status`, { method: 'GET', headers: { Accept: 'application/json' }, credentials: 'same-origin', cache: 'no-store', signal: ctrl?.signal });
        if (!res.ok) return res.status === 404 || res.status === 405 ? 'absent' : null;
        const data = await res.json();
        if (data && data.provider === 'piper') local = data.configured === true ? 'ready' : 'missing';
        return data && (data.provider === 'azure' || data.provider === 'piper') ? 'available' : 'absent';
      } catch { return null; } finally { clearTimer(id); }
    }

    // Resposta de erro do serviço local: só os códigos de instalação do Piper viram aviso específico; o resto é falha genérica.
    async function localFailure(j, r, res) {
      if (res.status !== 503 || typeof res.json !== 'function') return;
      let code = '';
      try { const data = await res.json(); code = data && typeof data.error === 'string' ? data.error : ''; } catch { return; }
      if (!live(j.token)) return;
      if (code === 'local-not-installed') j.localNotice = MESSAGES.localMissing;
      else if (code === 'local-voice-missing') j.localNotice = MESSAGES.localVoiceMissing(r.languageName);
      else return;
      if (local !== 'missing') { local = 'missing'; set({ local }); }
    }
    // Voz neural: só o localizador do item vai ao serviço local; o áudio (WAV do Piper local ou MP3 do Azure opcional)
    // vira URL de objeto tocada por um <audio> fora do DOM.
    // Antes de começar a tocar, qualquer falha devolve 'failed' (o chamador cai para a voz do navegador). Erro de mídia
    // depois de começar também cai, uma única vez, para a voz do navegador do MESMO idioma, lendo a frase do início.
    async function playNeural(j, r) {
      let blob = lastClip && lastClip.key === r.key ? lastClip.blob : null;
      if (!blob) {
        const ctrl = typeof AbortController === 'function' ? new AbortController() : null;
        j.abort = ctrl;
        const timer = after(j, cfg.neuralTimeoutMs, () => ctrl?.abort());
        try {
          const res = await fetchImpl(`${endpoint}/speech`, { method: 'POST', headers: { 'Content-Type': 'application/json', Accept: 'audio/wav, audio/mpeg' }, body: JSON.stringify(r.locator), credentials: 'same-origin', cache: 'no-store', signal: ctrl?.signal });
          if (!live(j.token)) return 'stale';
          if (!res.ok) { await localFailure(j, r, res); return live(j.token) ? 'failed' : 'stale'; }
          if (!/^audio\/(mpeg|wav|x-wav|wave)\b/i.test(res.headers.get('content-type') || '')) return 'failed';
          blob = await res.blob();
        } catch { return live(j.token) ? 'failed' : 'stale'; } finally { cancelTimer(j, timer); j.abort = null; }
        if (!live(j.token)) return 'stale';
        if (!blob || !blob.size) return 'failed';
        lastClip = { key: r.key, blob };
      }
      const AudioCtor = o.Audio || win.Audio, urls = win.URL;
      if (typeof AudioCtor !== 'function' || !urls || typeof urls.createObjectURL !== 'function') return 'failed';
      try { j.url = urls.createObjectURL(blob); j.audio = new AudioCtor(); } catch { dropMedia(j); return 'failed'; }
      const audio = j.audio;
      return new Promise(resolve => {
        let started = false, settled = false;
        const settle = value => { if (!settled) { settled = true; resolve(value); } };
        const begin = () => { started = true; cancelTimer(j, startTimer); set({ status: 'playing', engine: 'neural', notice: '', reveal: false }); settle('ok'); };
        const bail = () => {
          if (!live(j.token)) return settle('stale');
          if (lastClip && lastClip.blob === blob) lastClip = null;
          cancelTimer(j, startTimer); dropMedia(j); settle('failed');
        };
        // Eventos só valem para o clipe ainda ligado a este pedido (depois do fallback, o mesmo token segue com a voz do navegador).
        const mine = () => live(j.token) && j.audio === audio;
        audio.onplaying = () => { if (mine() && !started) begin(); };
        audio.onended = () => { if (!mine()) return; if (!started) begin(); finish(j, { engine: 'neural' }); };
        // Clipe defeituoso não é reaproveitado; o mesmo pedido (mesmo token) segue com a voz do navegador.
        const midway = () => {
          if (lastClip && lastClip.blob === blob) lastClip = null;
          dropMedia(j);
          set({ status: 'loading', engine: null, notice: MESSAGES.neuralFallback, reveal: false });
          playBrowser(j, r, MESSAGES.neuralFallback).catch(() => fail(j, MESSAGES.failed));
        };
        audio.onerror = () => { if (!mine()) return; if (!started) bail(); else midway(); };
        const startTimer = after(j, cfg.startTimeoutMs, () => { if (mine() && !started) bail(); });
        try {
          audio.src = j.url;
          const promise = audio.play();
          if (promise && typeof promise.then === 'function') promise.then(null, () => { if (mine() && !started) bail(); });
        } catch { bail(); }
      });
    }

    // Espera finita pelo catálogo de vozes: só quando a lista ainda não tem o idioma e o navegador não avisou que terminou.
    function waitVoice(j, locale) {
      const pick = () => voiceFor(voices(), locale);
      const found = pick();
      if (found || voicesSettled) return Promise.resolve(found);
      return new Promise(resolve => {
        let done = false;
        const wake = timedOut => {
          if (done) return;
          done = true;
          if (timedOut === true) voicesSettled = true;
          waiters.delete(wake);
          if (j.wake === wake) j.wake = null;
          cancelTimer(j, timer);
          resolve(pick());
        };
        j.wake = wake;
        waiters.add(wake);
        const timer = after(j, cfg.voiceWaitMs, () => wake(true));
      });
    }

    async function playBrowser(j, r, notice) {
      const s = synth(), Utterance = o.Utterance || win.SpeechSynthesisUtterance;
      // Aviso de instalação local precede o aviso do navegador (a causa principal é a voz local ausente).
      const install = notice && notice !== MESSAGES.neuralFallback ? `${notice} ` : '';
      if (!s || typeof s.speak !== 'function' || typeof Utterance !== 'function') return unavailable(j, install + MESSAGES.noApi);
      const voice = await waitVoice(j, r.locale);
      if (!live(j.token)) return;
      if (!voice) return unavailable(j, install + MESSAGES.missingVoice(r.languageName));
      let u;
      try { u = new Utterance(r.text); u.voice = voice; u.lang = voice.lang; u.rate = cfg.rate; } catch { return fail(j, MESSAGES.failed); }
      // A referência fica no pedido até o fim (evita coleta da fala antes de onend em alguns navegadores).
      j.utterance = u;
      let started = false, resumed = false;
      u.onstart = () => { if (!live(j.token) || started) return; started = true; set({ status: 'playing', engine: 'browser', notice, reveal: false }); };
      u.onend = () => { if (!live(j.token)) return; j.spoke = false; finish(j, { engine: 'browser', notice }); };
      u.onerror = event => {
        if (!live(j.token)) return;
        j.spoke = false;
        const code = event && event.error;
        // Interrupção que não partiu desta prévia (outra fala do sistema): para sem acusar erro nem revelar o texto.
        if (code === 'interrupted' || code === 'canceled') return close(j, { status: 'idle', engine: null, notice: '', reveal: false });
        fail(j, MESSAGES.failed, { engine: 'browser' });
      };
      // Sem início dentro do prazo: se a síntese estiver pausada, uma única retomada; depois, erro (o botão não fica "tocando").
      const arm = () => after(j, cfg.startTimeoutMs, () => {
        if (!live(j.token) || started) return;
        let paused = false;
        try { paused = Boolean(s.paused); } catch { paused = false; }
        if (paused && !resumed) { resumed = true; try { s.resume(); } catch { /* ignorado */ } arm(); return; }
        fail(j, MESSAGES.noStart, { engine: 'browser' });
      });
      try { if (s.paused) s.resume(); } catch { /* ignorado */ }
      try { j.spoke = true; s.speak(u); } catch { j.spoke = false; return fail(j, MESSAGES.failed); }
      if (live(j.token) && !started) arm();
    }

    return Object.freeze({ play, stop, get state() { return state; }, get neural() { return neural; }, get local() { return local; } });
  }

  return Object.freeze({ MESSAGES, DEFAULTS, voiceFor, createPlayer });
});
