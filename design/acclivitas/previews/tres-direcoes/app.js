'use strict';

const screen = document.querySelector('#screen');
const device = document.querySelector('.device');
const appNav = document.querySelector('#app-nav');
const announcement = document.querySelector('#announce');
const scenarioControl = document.querySelector('#scenario');
const themeControl = document.querySelector('#theme');
const motionControl = document.querySelector('#reduce');
const reducedMotion = matchMedia('(prefers-reduced-motion: reduce)');
const Learning = window.ProgressiveLearning;

const GLYPHS = {
  home: 'M3 10 12 3l9 7v10a1 1 0 0 1-1 1h-5v-7H9v7H4a1 1 0 0 1-1-1z',
  book: 'M12 6c-3-2-6-2-9-1v14c3-1 6-1 9 1 3-2 6-2 9-1V5c-3-1-6-1-9 1zm0 0v14',
  decks: 'M7 3h11a2 2 0 0 1 2 2v12M4 7h12a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V9a2 2 0 0 1 2-2zm2 5h8m-8 4h5',
  person: 'M12 13a4.5 4.5 0 1 0 0-9 4.5 4.5 0 0 0 0 9zm-8 8a8 8 0 1 1 16 0',
  clock: 'M12 8v5l3 2m6-3a9 9 0 1 1-18 0 9 9 0 0 1 18 0z',
  arrow: 'M4 12h15m-6-6 6 6-6 6',
  back: 'm14 6-6 6 6 6',
  chevron: 'm9 6 6 6-6 6',
  check: 'm5 12 4 4L19 6',
  cross: 'm6 6 12 12M18 6 6 18',
  lock: 'M6 11h12a2 2 0 0 1 2 2v6a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2v-6a2 2 0 0 1 2-2zm2 0V8a4 4 0 0 1 8 0v3',
  review: 'M4 15a8 8 0 1 1 2 4m-2 1v-5h5',
  headphones: 'M4 13v-1a8 8 0 0 1 16 0v1M4 12h2a2 2 0 0 1 2 2v4H6a2 2 0 0 1-2-2zm16 0h-2a2 2 0 0 0-2 2v4h2a2 2 0 0 0 2-2z',
  mike: 'M9 6a3 3 0 0 1 6 0v6a3 3 0 0 1-6 0zM6 11v1a6 6 0 0 0 12 0v-1m-6 7v4',
  play: 'm9 5 11 7-11 7z',
  settings: 'M3 7h18M3 17h18M8 4v6m8 4v6',
  add: 'M4 12h16M12 4v16',
  history: 'M5 5h14v15H5zm3 4h8m-8 4h8m-8 4h5',
  flag: 'M5 21V4c4-3 9 3 14 0v10c-5 3-10-3-14 0',
  pause: 'M9 5v14m6-14v14',
  edit: 'm4 20 5-1 10-10-4-4L5 15zm9-13 4 4',
  download: 'M12 3v12m-5-5 5 5 5-5M4 17v4h16v-4',
  sun: 'M12 3v2m0 14v2M3 12h2m14 0h2M6 6l1.5 1.5m9 9L18 18M6 18l1.5-1.5m9-9L18 6m-2 6a4 4 0 1 1-8 0 4 4 0 0 1 8 0z',
};

const icon = name => `<svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.65" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="${GLYPHS[name]}"/></svg>`;
const flag = code => `<img class="language-flag" src="assets/flag-${code}.svg" width="27" height="18" alt="">`;
const safe = value => String(value ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const button = (label, action, {kind = 'primary', glyph, flagCode, arg = '', disabled = false} = {}) =>
  `<button type="button" class="btn ${kind}" data-action="${action}" data-arg="${safe(arg)}"${disabled ? ' disabled' : ''}>${flagCode ? flag(flagCode) : glyph ? icon(glyph) : ''}<span>${safe(label)}</span></button>`;
const goButton = (label, to, options) => button(label, 'go', {...options, arg: to});
const row = (label, to, glyph, detail = '') =>
  `<button type="button" class="link-row" data-action="go" data-arg="${to}"><span class="row-icon">${icon(glyph)}</span><span><strong>${safe(label)}</strong>${detail ? `<small>${safe(detail)}</small>` : ''}</span>${icon('chevron')}</button>`;
const heading = (title, {back = true, backAction = 'back', backLabel = 'Voltar', tail = '', language} = {}) =>
  `<header class="screen-heading">${back ? `<button type="button" class="icon-btn back-btn" data-action="${backAction}" aria-label="${backLabel}">${icon('back')}</button>` : ''}<h2 tabindex="-1">${language ? flag(language) : ''}${safe(title)}</h2>${tail}</header>`;
const pulse = (value,total,label) => `<progress class="meter" value="${value}" max="${total}" aria-label="${safe(label)}"></progress>`;
const liva = (pose, animated = false, hand = app.avatar.hand, hue = 0) =>
  `<img class="liva-art" src="assets/${pose}${animated && !view.reduce && !reducedMotion.matches ? '' : '-still'}.webp" alt="" width="320" height="320"
    data-hand="${pose === 'reward' ? 'right' : hand}" style="--avatar-hue:${hue}deg">`;
function avatarArt(style) {
  const hue = {blue:0, mint:-53, violet:65}[style.color] + (style.pose === 'correct' ? 53 : 0);
  return `<span class="avatar-disc" data-pose="${style.pose}" data-accessory="${style.accessory}" data-hand="${style.hand}">
    ${liva(style.pose, false, style.hand, hue)}<span class="avatar-accessory" aria-hidden="true"></span></span>`;
}
const details = (label, text) => `<details class="explain"><summary>${safe(label)}</summary><p>${safe(text)}</p></details>`;
const formatTime = s => `${Math.floor(s / 60).toString().padStart(2, '0')}:${(s % 60).toString().padStart(2, '0')}`;
const shortTime = s => s >= 60 ? `${Math.floor(s / 60)} min` : `${s} s`;

const APPS = [
  ['Instagram', 'instagram'], ['TikTok', 'tiktok'], ['YouTube', 'youtube'], ['Reddit', 'reddit'], ['Calculadora', null],
];
const ENGLISH_TRACKS = {current:'Trilha por competências', legacy:'Curso anterior — A1/A2'};
const AVATAR_OPTIONS = {
  pose: ['Pose', {wave:'Aceno',think:'Pensando',celebrate:'Celebração',correct:'Joinha'}],
  color: ['Cor', {blue:'Azul',mint:'Menta',violet:'Violeta'}],
  accessory: ['Acessório', {none:'Sem acessório',bracelet:'Pulseira',star:'Estrela'}],
  hand: ['Mão', {right:'Mão direita',left:'Mão esquerda'}],
};
const DECK_SAMPLE = [
  ['Good morning', 'Bom dia'], ['Thank you', 'Obrigado'], ['See you tomorrow', 'Até amanhã'],
  ['Nice to meet you', 'Prazer em conhecer você'], ['How are you?', 'Como você está?'],
];
const view = {direction: 'middle', theme: 'light', reduce: false, scenario: 'daily'};
let app;
let route = 'home';
let historyStack = [];
let panel = '';
let speaker;
let operation = 0;

function initial(scenario) {
  const restricted = scenario === 'empty-balance' || scenario === 'focus';
  const emptyLearning = () => ({sessions:0, reviews:0, completed:new Set(), records:[]});
  return {
    language: 'en', englishTrack:'current', level: 'A1', mode: 'demo', name: 'Ana',
    avatar: {pose:'wave',color:'blue',accessory:'none',hand:'right'}, draft:null,
    access: scenario === 'new' ? 'off' : 'active', apps: new Set(scenario === 'new' ? [] : ['Instagram','TikTok']),
    budgets: {demo: {balance: scenario === 'empty-balance' ? 0 : 60, cap: 60, grants: scenario === 'cap' ? 6 : 0},
      normal: {balance: 1800, cap: 1800, grants: 0}},
    focus: scenario === 'focus', focusStart: '18:00', focusEnd: '18:30', origin: restricted ? 'Instagram' : null,
    microphone: scenario === 'microphone' ? 'unavailable' : 'ask',
    allowSpeech: true, allowListen: true, soundEffects: false,
    goal: 1, learning:{demo:emptyLearning(), normal:emptyLearning()}, expandedUnits: new Set(),
    decks: scenario === 'library' ? [newDeck()] : [], deck: null,
    nextDeckId: 2, import: null, wizardStep: 'intro',
    attempt: null, selectedLesson: null, application: '', rubric: new Set(), status: null,
  };
}

function newDeck(id = 1, mode = 'self') {
  return {id, title: 'Inglês do dia a dia', cards: DECK_SAMPLE.map(pair => [...pair]), mode, seen: new Set()};
}

const course = () => app.language === 'en' && app.englishTrack === 'legacy' ? LEGACY_ENGLISH : COURSES[app.language];
const units = () => course().levels[app.level];
const budget = () => app.budgets[app.mode];
const learning = (mode = app.mode) => app.learning[mode];
const awardSeconds = (mode = app.mode) => mode === 'demo' ? 30 : 300;
const activeUnit = () => units().find(unit => !learning().completed.has(`${unit.id}:4`)) || units().at(-1);
const currentStep = unit => {
  const step = Array.from({length: unit.lessons.length}, (_, i) => i).find(i => !learning().completed.has(`${unit.id}:${i}`));
  return step ?? 0;
};
const selectedDeck = () => app.decks.find(deck => deck.id === app.deck);
const lessonLabel = i => i === 4 ? 'Checkpoint' : `Lição ${i + 1}`;
const accessStatus = () => ({off:'Desativado', waiting:'Aguardando conexão', paused:'Pausado', active:'Ativo'})[app.access];
const tab = () => route === 'home' ? 'home' : ['trail','courses','fundamentals','application'].includes(route) ? 'trail'
  : ['library','deck','catalog','import','answers'].includes(route) ? 'library'
  : ['control','apps','network','restriction','wizard','permission','diagnostics','offline-model'].includes(route) ? 'control' : 'profile';

function stopAudio() {
  if (speaker) { speaker.pause(); speaker = null; }
  if (window.speechSynthesis?.speaking) window.speechSynthesis.cancel();
}

function navigate(to, root = false) {
  if (route === to) return;
  operation++;
  stopAudio();
  if (route === 'exercise' && app.attempt && ['playing', 'recording'].includes(app.attempt.voice)) app.attempt.voice = 'idle';
  if (root) historyStack = [];
  else historyStack.push(route);
  if (to === 'identity') app.draft = {name:app.name,...app.avatar};
  route = to;
  panel = '';
  render({focusHeading:true});
}

function back() {
  if (panel) { panel = ''; render({keepScroll:true, focusHeading:true}); return; }
  const previous = historyStack.pop() || 'home';
  operation++;
  stopAudio();
  if (route === 'exercise' && app.attempt && ['playing', 'recording'].includes(app.attempt.voice)) app.attempt.voice = 'idle';
  route = previous;
  render({focusHeading:true});
}

function note(text) {
  announcement.textContent = text;
}

function resetScenario(scenario) {
  operation++;
  stopAudio();
  view.scenario = scenario;
  app = initial(scenario);
  historyStack = [];
  panel = '';
  route = ['empty-balance','focus'].includes(scenario) ? 'restriction' : scenario === 'new' ? 'welcome'
    : scenario === 'library' ? 'library' : 'home';
  render();
}

function renderNav() {
  const invisible = ['welcome','session','prepare','microphone','exercise','result','restriction','permission','network'].includes(route) || Boolean(panel);
  appNav.hidden = invisible;
  if (invisible) return;
  const items = view.direction === 'extreme'
    ? [['home','Estudo','home'],['control','Redes','clock'],['library','Baralhos','decks'],['profile','Perfil','person']]
    : [['home','Hoje','home'],['trail','Idiomas','book'],['library','Baralhos','decks'],['profile','Perfil','person']];
  appNav.innerHTML = items.map(([to,label,glyph]) => `<button type="button" data-action="tab" data-arg="${to}"${tab() === to ? ' aria-current="page"' : ''}>${icon(glyph)}<span>${label}</span></button>`).join('');
}

function render({keepScroll=false,focusHeading=false,restore=null}={}) {
  const offset = keepScroll ? screen.scrollTop : 0;
  device.dataset.direction = view.direction;
  device.dataset.theme = view.theme;
  device.dataset.route = route;
  device.classList.toggle('reduce-motion', view.reduce);
  themeControl.setAttribute('aria-pressed', view.theme === 'dark');
  motionControl.setAttribute('aria-pressed', view.reduce);
  screen.innerHTML = (panel ? panels[panel] : pages[route])();
  renderNav();
  screen.scrollTop = offset;
  if (focusHeading) screen.querySelector('h2')?.focus({preventScroll:true});
  else if (restore) {
    const target = [...screen.querySelectorAll('[data-action]')].find(node =>
      node.dataset.action === restore.action && node.dataset.arg === restore.arg);
    target?.focus({preventScroll:true});
  }
}

function home() {
  const between = view.direction === 'middle';
  const extreme = view.direction === 'extreme';
  const unit = activeUnit();
  const progress = Math.min(learning().sessions, app.goal);
  const hasDraft = app.attempt && app.attempt.mode === app.mode && !app.attempt.result;
  const beginning = app.level === 'A1' && !Learning.P.complete(Learning.store,Learning.foundations(app.language));
  const time = `<button type="button" class="summary-tile time-tile" data-action="go" data-arg="control">${icon('clock')}<span>Redes</span><strong>${formatTime(budget().balance)}</strong>${icon('chevron')}</button>`;
  const reviews = `<button type="button" class="summary-tile review-tile" data-action="study" data-arg="review">${icon('review')}<span>Revisar</span><strong>${learning().reviews}</strong>${icon('chevron')}</button>`;
  const goal = `<section class="goal-card" aria-label="Meta diária"><div><span>Meta diária</span><strong>${progress}/${app.goal}</strong></div>${pulse(progress, app.goal, 'Sessões de hoje')}</section>`;
  return `<div class="app-page home-page">${heading(extreme ? 'Estudo' : 'Hoje', {back:false,
    tail:`<button type="button" class="icon-btn icon-soft home-avatar" aria-label="Abrir perfil" data-action="go" data-arg="profile">${avatarArt(app.avatar)}</button>`})}
    ${extreme ? `<div class="study-bar">${goButton(`${course().name} ${app.level}`, 'courses',{kind:'compact',flagCode:app.language})}${goButton('Trilha','trail',{kind:'compact',glyph:'book'})}</div>` : ''}
    <section class="learning-hero">
      <div class="hero-copy">${extreme ? '' : `<button type="button" class="course-pill" data-action="go" data-arg="courses">${flag(app.language)}${course().name} · ${app.level}${icon('chevron')}</button>`}
        <h3>${safe(unit.title)}</h3><p class="lesson-index">${lessonLabel(currentStep(unit))}</p>
      </div>
      <div class="hero-art">${liva('guide', between || extreme)}</div>
      ${button(hasDraft ? 'Retomar lição' : beginning ? 'Aprender do zero' : 'Continuar lição', hasDraft ? 'resume' : 'study',{glyph:'arrow',arg:'lesson'})}
    </section>
    <div class="home-summary">${extreme ? reviews + time : time + reviews}</div>
    ${goal}
    ${between || extreme ? '' : row('Ver trilha','trail','book')}
  </div>`;
}

function courseSelector() {
  return `<div class="app-page"><div class="sheet-grip" aria-hidden="true"></div>${heading('Idiomas')}
    <div class="language-list">${Object.entries(COURSES).map(([key,c]) =>
      `<button type="button" class="language-option" data-action="language" data-arg="${key}" aria-pressed="${app.language === key}">${flag(key)}<strong>${c.name}</strong>${app.language === key ? icon('check') : ''}</button>`).join('')}</div>
    ${app.language === 'en' ? `<fieldset class="avatar-options"><legend>Trilha de inglês</legend>
      ${Object.entries(ENGLISH_TRACKS).map(([key,label]) => `<button type="button" data-action="english-track" data-arg="${key}" aria-pressed="${app.englishTrack === key}">${label}</button>`).join('')}</fieldset>` : ''}
    ${goButton('Consultar fundamentos','fundamentals',{kind:'secondary',glyph:'book'})}
    <h3 class="section-title">Nível</h3><div class="segmented path-levels">${Object.keys(course().levels).map(level =>
      `<button type="button" data-action="level" data-arg="${level}" aria-pressed="${app.level === level}">${level}</button>`).join('')}</div>
    ${goButton('Ver trilha','trail',{glyph:'arrow'})}
  </div>`;
}

function trail() {
  const list = units();
  const active = activeUnit();
  return `<div class="app-page trail-page">${heading('Trilha',{back: view.direction === 'extreme'})}
    ${goButton(`${course().name} · ${app.level}`,'courses',{kind:'compact',flagCode:app.language})}
    <div class="journey">${list.map((unit, index) => {
      const complete = unit.lessons.filter((_,i) => learning().completed.has(`${unit.id}:${i}`)).length;
      const open = app.expandedUnits.has(unit.id);
      const available = index === 0 || learning().completed.has(`${list[index - 1].id}:4`);
      return `<section class="unit-card${unit.id === active.id ? ' unit-current' : ''}">
        <button type="button" class="unit-toggle" data-action="unit" data-arg="${unit.id}" aria-expanded="${open}">
          <span class="unit-number">${available ? String(index + 1).padStart(2,'0') : icon('lock')}</span>
          <span><small>Unidade ${index + 1}</small><strong>${safe(unit.title)}</strong></span>${icon('chevron')}</button>
        ${open ? `<div class="unit-body">${pulse(complete, unit.lessons.length, `Etapas da unidade ${index + 1}`)}
          <p class="muted small">${complete}/${unit.lessons.length} etapas</p>
          ${details('Objetivo da unidade', unit.objective || unit.description)}
          <ol class="lesson-list">${unit.lessons.map((_,i) => {
            const done = learning().completed.has(`${unit.id}:${i}`);
            const unlocked = available && (!i || learning().completed.has(`${unit.id}:${i - 1}`));
            return `<li>${button(lessonLabel(i), 'study', {kind:'lesson', arg:`${unit.id}:${i}`, glyph: done ? 'check' : unlocked ? 'play' : 'lock', disabled:!unlocked})}</li>`;
          }).join('')}</ol>
          ${unit.application ? button('Aplicar o que aprendi','production',{kind:'secondary',arg:unit.id,disabled:complete < unit.lessons.length}) : ''}
        </div>` : ''}
      </section>`;
    }).join('')}</div>
    ${button('Continuar lição','study',{arg:'lesson',glyph:'arrow'})}
    ${button('Revisar','study',{arg:'review',kind:'secondary',glyph:'review'})}
  </div>`;
}

function session() {
  const capped = budget().grants >= 6;
  const title = app.selectedLesson.source === 'review' ? 'Revisar' : app.selectedLesson.source === 'deck' ? 'Estudar baralho' : lessonLabel(app.selectedLesson.index);
  return `<div class="app-page session-page"><div class="sheet-grip" aria-hidden="true"></div>${heading(title)}
    ${app.selectedLesson.source !== 'deck' ? '<p class="muted">Primeiro, entenda o exemplo e pratique com apoio. Depois, faça as cinco atividades.</p>' : ''}
    <div class="session-choices">
      <div class="session-tile gain"><span class="row-icon">${icon('clock')}</span><div><strong>+${shortTime(awardSeconds())}</strong><p>${capped ? 'Teto de 6 bônus atingido' : '4 de 5 resultados positivos'}</p></div>
        ${button('Ganhar tempo','start',{arg:'gain',disabled:capped})}</div>
      <div class="session-tile"><span class="row-icon">${icon('book')}</span>${button('Só estudar','start',{arg:'free',kind:'secondary'})}</div>
    </div>
    <div class="mic-row"><label><input type="checkbox" id="speech" ${app.allowSpeech ? 'checked' : ''}> Posso falar agora</label>
    ${app.allowSpeech && app.microphone === 'ask' ? goButton('Habilitar microfone','microphone',{kind:'text',glyph:'mike'}) : ''}</div>
    ${app.allowSpeech && app.microphone === 'unavailable' ? '<p class="small muted">Microfone indisponível. Use a versão escrita.</p>' : ''}
    ${details('Como funciona o saldo?', 'O bônus vale mesmo com saldo disponível. O horário de foco continua ativo. Uma sessão com autoavaliação usa os resultados declarados por você.')}
  </div>`;
}

function welcome() {
  return `<div class="app-page welcome-page">${heading('Acclivitas',{back:false})}
    <div class="welcome-art">${liva('wave',true)}</div><h3>Uma pausa para aprender.</h3>
    <p class="muted">${course().name} · ${app.level}</p>
    ${button('Começar a estudar','welcome-start',{glyph:'arrow'})}
    ${goButton('Escolher idioma','courses',{kind:'secondary',glyph:'book'})}
    ${goButton('Configurar controle','wizard',{kind:'text',glyph:'settings'})}
  </div>`;
}

function itemParts(q) {
  const lines = q.prompt.split('\n');
  if (q.kind === 'GAP') {
    const [lead, ...rest] = lines;
    const [title, bank] = lead.split(/\s+(?:Banco|Bank):\s*/);
    return {title:'Complete a frase.', passage:rest.join('\n'), bank:bank?.split(' · ') || [],
      support:rest.length ? '' : title};
  }
  if (q.kind === 'LISTEN') return {title:q.prompt.replace(/^.*?\bOuça\.?\s*/i, '') || 'Ouça e responda.', passage:''};
  if (q.kind === 'SPEAK') return {title:'Repita a frase.', passage:q.speakText || q.reference};
  if (lines.length >= 3) return {title:lines.at(-1), passage:lines.slice(1,-1).join('\n'), support:/^Copie/i.test(lines[0]) ? lines[0] : ''};
  return {title:lines[0], passage:lines.slice(1).join('\n')};
}

function studySource(source) {
  if (route === 'exercise') return;
  let unit = activeUnit(), index = currentStep(unit), items;
  const origin = ['restriction','library','deck'].includes(route) ? app.origin : null;
  if (source === 'review') {
    items = [...unit.lessons[index]].reverse();
  } else if (source === 'deck') {
    const deck = selectedDeck();
    if (!deck) { navigate('library'); return; }
    items = deck.cards.map(([front,answer], i) => ({
      kind:deck.mode === 'self' ? 'FLASH' : 'TEXT', prompt:front, reference:answer, accepted:[answer],
      explanation:'Resposta cadastrada no baralho.', card:i,
    }));
  } else if (source !== 'lesson') {
    const [id, step] = source.split(':');
    unit = units().find(u => u.id === id) || unit;
    index = Number(step) || 0;
  }
  app.selectedLesson = {source:source === 'review' || source === 'deck' ? source : 'lesson', unit, index,
    items:items || unit.lessons[index], origin};
  navigate('session');
}

function startAttempt(earn) {
  const selected = app.selectedLesson;
  const source = selected.source;
  const preparation = source === 'deck' ? null : Learning.pending(app.language,app.level,selected.unit,selected.index);
  if (preparation) {
    app.preparation = {plan:preparation,earn,showModel:false};
    navigate('prepare');
    return;
  }
  const replaceSpeech = !app.allowSpeech || app.microphone !== 'granted';
  const items = selected.items.map(q => {
    if (q.kind === 'SPEAK' && replaceSpeech) return {...q, kind:'TEXT', prompt:`Escreva a frase.\n${q.reference}`};
    if (q.kind === 'LISTEN' && !app.allowListen) return {...q, kind:'CHOICE', prompt:`Leia.\n${q.speakText || q.reference}\n${itemParts(q).title}`};
    return q;
  });
  app.attempt = {...selected, items, earn, mode:app.mode, language:app.language, position:0, answers:[], response:null,
    choice:null, typed:'', revealed:false, voice:'idle', textAudio:false, result:null, source, deck:app.deck};
  navigate('exercise');
}

function exercise() {
  const a = app.attempt;
  const q = a.items[a.position];
  const part = itemParts(q);
  const answered = Boolean(a.response);
  const choiceType = ['CHOICE', 'LISTEN'].includes(q.kind) && q.options?.length;
  const hasInput = q.kind !== 'FLASH' && !choiceType;
  const verdict = a.response?.label;
  const passed = verdict !== 'Incorreto' && verdict !== 'Não lembrei';
  const phaseArt = answered ? (passed ? 'correct' : 'error') : a.voice === 'playing' ? 'listen' : a.voice === 'recording' ? 'speak' : 'think';
  const caption = `${a.source === 'deck' ? 'Baralho' : COURSES[a.language].name} · ${a.position + 1}/${a.items.length}`;
  const hasAnswer = choiceType ? a.choice !== null : Boolean(a.typed.trim()) && a.voice !== 'recording';
  const passage = part.passage && `<div class="example-text">${Learning.foreign(part.passage,a.language,app.level)}</div>`;
  let inputs = '';
  if (q.kind === 'FLASH') {
    inputs = `<div class="flashcard ${a.revealed && !answered ? 'flipped' : ''}"><small>${a.revealed ? 'Verso' : 'Frente'}</small><strong>${safe(a.revealed ? q.reference : q.prompt)}</strong></div>
      ${!a.revealed ? button('Revelar verso','flip',{glyph:'review'}) : ''}
      ${a.revealed && !answered ? `<div class="two-actions">${button('Não lembrei','rate',{kind:'secondary',arg:'no'})}${button('Lembrei','rate',{glyph:'check',arg:'yes'})}</div>` : ''}`;
  } else {
    if (q.kind === 'LISTEN') {
      inputs += `<div class="voice-controls ${a.voice === 'playing' ? 'playing' : ''}">
        ${q.audio ? button(a.voice === 'playing' ? 'Pausar áudio' : 'Ouvir áudio', 'audio',{glyph:a.voice === 'playing' ? 'pause' : 'play',kind:'secondary'}) : ''}
        ${!a.textAudio ? button(q.audio ? 'Ler transcrição' : 'Usar versão escrita', 'transcript',{kind:'text'}) : ''}
        ${a.textAudio ? `<div class="example-text">${safe(q.speakText || q.reference)}</div>` : ''}
      </div>`;
    }
    if (choiceType) {
      inputs += `<div class="answers" role="group" aria-label="Opções de resposta">${q.options.map((option,i) => {
        const selected = a.choice === i;
        const outcome = answered && i === q.correctIndex ? ' is-right' : answered && selected ? ' is-wrong' : '';
        return `<button type="button" class="answer${outcome}" data-action="choose" data-arg="${i}" aria-pressed="${selected}"${answered ? ' disabled' : ''}>
          <span class="letter" aria-hidden="true">${String.fromCharCode(65+i)}</span><span>${Learning.mixed(option,a.language,app.level)}</span>${outcome ? icon(i === q.correctIndex ? 'check' : 'cross') : ''}</button>`;
      }).join('')}</div>`;
    } else if (hasInput) {
      if (q.kind === 'SPEAK' && !answered) {
        inputs += `<div class="voice-controls ${a.voice === 'recording' ? 'playing' : ''}">
          ${button(a.voice === 'recording' ? 'Gravando…' : a.typed ? 'Gravar novamente' : 'Simular gravação', 'record',{glyph:'mike',kind:'secondary',disabled:a.voice === 'recording'})}
          ${button('Responder por escrito','written',{kind:'text'})}</div>`;
      }
      if (part.bank?.length && !answered) inputs += `<div class="word-bank">${part.bank.map(word => button(word,'word',{kind:'compact',arg:word})).join('')}</div>`;
      inputs += `<div class="field"><label for="answer">${q.kind === 'SPEAK' ? 'Transcrição' : 'Sua resposta'}</label>
        <textarea id="answer" rows="2" maxlength="400" lang="${safe(q.locale || a.language)}"${answered ? ' readonly' : ''}${q.kind === 'SPEAK' && !a.typed ? ' placeholder="A transcrição aparece aqui"' : ''}>${safe(a.typed)}</textarea></div>`;
    }
  }
  const feedback = answered ? `<section class="feedback ${passed ? 'positive' : 'negative'}" aria-label="Correção">
    ${liva(phaseArt,true)}<div><strong>${icon(passed ? 'check' : 'cross')}${safe(verdict)}</strong>
    ${a.response.expected ? `<p>${safe(a.response.expected)}</p>` : ''}</div>
    ${q.explanation ? details('Ver explicação', q.explanation) : ''}
  </section>` : '';
  const next = answered ? button(a.position === a.items.length - 1 ? 'Ver resultado' : 'Próxima questão','next',{glyph:'arrow'})
    : q.kind !== 'FLASH' ? button('Conferir','grade',{glyph:'check',disabled:!hasAnswer}) : '';
  return `<div class="app-page exercise-page">
    ${heading(caption,{backAction:'pause-study',backLabel:'Pausar lição',language:a.source === 'deck' ? null : a.language})}
    ${pulse(a.position+Number(answered),a.items.length,'Progresso da sessão')}
    <div class="question-body">
      ${q.kind !== 'FLASH' ? `<div class="prompt"><h3>${safe(part.title)}</h3>${!answered && (q.kind === 'SPEAK' || a.voice === 'playing') ? liva(phaseArt,a.voice !== 'idle') : ''}</div>` : ''}
      ${part.support ? `<p class="small muted">${safe(part.support)}</p>` : ''}${passage || ''}
      ${a.source !== 'deck' && a.index !== 4 ? `<details class="lesson-support"><summary>Rever a explicação da lição</summary><p>${safe(a.unit.description || a.unit.objective)}</p></details>` : ''}
      ${q.helpPt && !answered ? details('Ajuda em português', q.helpPt) : ''}
      ${inputs}${feedback}
    </div>
    ${next ? `<div class="exercise-footer">${next}</div>` : ''}
  </div>`;
}

const normalize = (value, locale = '') => {
  const text = String(value ?? '').normalize('NFKC').toLocaleLowerCase().replace(/[’‘]/g,"'");
  // Preserva partículas, kana/kanji e os espaços naturais do coreano.
  if (/^(ja|ko)(-|$)/.test(locale)) return text.trim().replace(/[.!?。！？]+$/u, '').replace(/\s+/g, ' ').trim();
  return text.replace(/[.!?¿¡,;:]+/g,' ').replace(/\s+/g,' ').trim();
};

function grade(rating) {
  const a = app.attempt;
  if (a.response) return;
  const q = a.items[a.position];
  const usesChoices = ['CHOICE','LISTEN'].includes(q.kind) && q.options?.length;
  let ok, equivalent = false;
  if (q.kind === 'FLASH') {
    if (!a.revealed || !rating) return;
    ok = rating === 'yes';
  } else if (usesChoices) {
    if (a.choice === null) return;
    ok = a.choice === q.correctIndex;
  } else {
    if (!a.typed.trim() || a.voice === 'recording') return;
    const answer = normalize(a.typed, q.locale);
    const accepted = q.accepted?.length ? q.accepted : [q.reference];
    ok = accepted.some(value => normalize(value, q.locale) === answer);
    const sample = normalize(q.reference) === 'my name is sam' && /^(hi|hello) my name is sam$/.test(answer);
    equivalent = Boolean(sample && !ok);
    ok ||= equivalent;
  }
  a.response = {
    ok, kind: q.kind,
    label: q.kind === 'FLASH' ? (ok ? 'Lembrei' : 'Não lembrei') : equivalent ? 'Equivalente' : ok ? 'Correto' : 'Incorreto',
    given: q.kind === 'FLASH' ? '' : usesChoices ? q.options[a.choice] : a.typed,
    expected: usesChoices ? q.options[q.correctIndex] : q.reference,
    explanation: q.explanation || '',
  };
  a.answers.push(a.response);
  render({keepScroll:true});
  const correction = screen.querySelector('.feedback');
  if (correction) {
    correction.tabIndex = -1;
    correction.focus({preventScroll:true});
    correction.scrollIntoView({block:'nearest',behavior:'instant'});
    note(a.response.label);
  }
}

function nextQuestion() {
  const a = app.attempt;
  if (!a.response) return;
  if (a.position < a.items.length - 1) {
    stopAudio();
    a.position++;
    Object.assign(a,{response:null,choice:null,typed:'',revealed:false,voice:'idle',textAudio:false});
    render({focusHeading:true});
    return;
  }
  if (!a.result) {
    const score = a.answers.filter(answer => answer.ok).length;
    const b = app.budgets[a.mode];
    const grant = score >= 4 && a.earn && a.items.length === 5 && b.grants < 6 ? awardSeconds(a.mode) : 0;
    if (grant) { b.grants++; b.balance += grant; }
    const progress = learning(a.mode);
    if (score >= 4 && a.source === 'lesson') progress.completed.add(`${a.unit.id}:${a.index}`);
    if (a.source === 'review') progress.reviews = Math.max(0, progress.reviews - score);
    if (a.source === 'deck') {
      const deck = app.decks.find(d => d.id === a.deck);
      a.answers.forEach((answer,i) => { if (answer.ok) deck?.seen.add(i); });
    }
    progress.sessions++;
    a.result = {score,grant,total:a.items.length, reason:grant ? '' : !a.earn ? 'Sessão sem bônus' :
      b.grants >= 6 ? 'Teto de bônus atingido' : a.items.length < 5 ? 'São necessárias 5 atividades' : 'São necessários 4 acertos'};
    progress.records.unshift({result:a.result, title:a.source === 'lesson' ? a.unit.title : a.source === 'deck' ? 'Baralho' : 'Revisão', answers:[...a.answers]});
  }
  navigate('result');
}

function result() {
  const a = app.attempt;
  const r = a.result;
  const passed = r.score >= 4;
  return `<div class="app-page result-page">${heading(a.index === 4 && a.source === 'lesson' && passed ? 'Unidade concluída' : 'Sessão concluída',{back:false})}
    <div class="result-hero">${liva(passed ? 'celebrate' : 'think',true)}
      <div class="result-stats"><strong>${r.score}/${r.total}</strong><small>${a.answers[0]?.kind === 'FLASH' ? 'lembrados' : 'acertos'}</small></div>
    </div>
    <section class="reward-strip${r.grant ? ' awarded' : ''}">${r.grant ? liva('reward',true) : icon('clock')}
      <div><strong>${r.grant ? `+${shortTime(r.grant)} para redes` : safe(r.reason)}</strong>${app.focus ? `<small>Foco até ${safe(app.focusEnd)}</small>` : ''}</div>
    </section>
    ${a.origin && budget().balance > 0 && !app.focus ? button(`Voltar ao ${a.origin}`,'open-network',{arg:a.origin,glyph:'arrow'})
      : goButton('Voltar para Hoje','home',{glyph:'arrow'})}
    <div class="two-actions">${button('Ver respostas','show-record',{kind:'secondary',arg:'0'})}
      ${button('Outra lição','study',{kind:'secondary',arg:'lesson'})}</div>
  </div>`;
}

function microphone() {
  return `<div class="app-page">${heading('Microfone')}${liva('speak')}
    <div class="callout"><strong>Simulação</strong><p>O aplicativo usa o microfone só ao gravar. Aqui a transcrição é demonstrativa.</p></div>
    ${button('Permitir na demonstração','allow-mic',{glyph:'mike'})}
    ${button('Continuar por escrito','skip-mic',{kind:'secondary'})}
  </div>`;
}

function control() {
  const b = budget();
  const toggleLabel = app.access === 'active' ? 'Pausar controle' : 'Ativar controle';
  return `<div class="app-page control-page">${heading('Redes',{back:view.direction !== 'extreme'})}
    <section class="budget-card">
      <div>${icon('clock')}<span>Saldo de redes</span></div>
      <strong class="balance-number">${formatTime(b.balance)}</strong>
      <div class="balance-meta"><span class="status-chip"><i></i>${accessStatus()}</span><span>${b.grants}/6 bônus</span></div>
      ${pulse(b.balance, b.cap + b.grants * awardSeconds(), 'Saldo disponível')}
    </section>
    <div class="segmented mode-choice" aria-label="Modo do controle">${[['demo','Demonstração'],['normal','Normal']].map(([value,label]) =>
      `<button type="button" data-action="mode" data-arg="${value}" aria-pressed="${app.mode === value}">${label}</button>`).join('')}</div>
    ${app.access === 'off' || app.access === 'waiting' ? goButton('Configurar acesso','wizard',{glyph:'settings'})
      : button(toggleLabel,'toggle-access',{glyph:app.access === 'active' ? 'pause' : 'play',disabled:!app.apps.size})}
    <div class="card-list">
      ${row('Aplicativos','apps','decks',app.apps.size ? `${app.apps.size} selecionados` : 'Escolha ao menos um')}
      ${button(app.focus ? `Foco até ${app.focusEnd}` : 'Horário de foco','panel',{kind:'menu',glyph:'flag',arg:'focus'})}
      ${app.mode === 'normal' ? button('Cota diária','panel',{kind:'menu',glyph:'clock',arg:'quota'}) : ''}
    </div>
    ${app.apps.size ? `<section class="try-network"><h3>Abrir rede</h3><div class="app-pills">${[...app.apps].map(name => button(name,'open-network',{kind:'compact',arg:name})).join('')}</div></section>` : ''}
    ${row('Diagnóstico','diagnostics','settings')}
    ${app.mode === 'demo' ? button('Reiniciar modo Demonstração','panel',{kind:'text',arg:'reset'}) : ''}
  </div>`;
}

function apps() {
  return `<div class="app-page">${heading('Aplicativos')}
    <p class="small muted">Lista simulada</p>
    <div class="field"><label for="app-search">Buscar aplicativo</label><input id="app-search" type="search"></div>
    <div id="installed-apps" class="card-list">${appRows('')}</div>
    ${app.access === 'active' ? '<p class="small muted">Alterar a seleção pausa o controle.</p>' : ''}
    ${button('Concluir','done-apps',{glyph:'arrow'})}
  </div>`;
}

function appRows(search) {
  const filtered = APPS.filter(([name]) => normalize(name).includes(normalize(search)));
  if (!filtered.length) return '<p>Nenhum aplicativo encontrado.</p>';
  const rowHtml = ([name,image]) => `<label class="setting-row"><span class="app-badge" aria-hidden="true">
    ${image ? `<img src="assets/social-${image}.svg" width="35" height="35" alt="">` : name[0]}</span>
    <strong>${name}</strong><input type="checkbox" data-app="${name}"${app.apps.has(name) ? ' checked' : ''}></label>`;
  const groups = [
    ['Redes sugeridas',filtered.filter(([,image])=>image)],
    ['Outros aplicativos',filtered.filter(([,image])=>!image)],
  ];
  return groups.filter(([,items])=>items.length).map(([title,items]) =>
    `<h3>${title}</h3>${title === 'Redes sugeridas' && !search.trim() ? button('Selecionar sugeridos','suggest-apps',{kind:'secondary',glyph:'check'}) : ''}
    <div class="choice-list">${items.map(rowHtml).join('')}</div>`).join('');
}

function wizard() {
  const next = app.wizardStep === 'intro' ? button('Entendi','wizard-consent',{glyph:'arrow'})
    : app.access === 'off' ? goButton('Simular configurações do Android','permission',{glyph:'settings'})
    : app.access === 'waiting' ? button('Verificar conexão','connect',{glyph:'review'})
    : button('Ativar controle','finish-activation',{glyph:'check',disabled:!app.apps.size});
  return `<div class="app-page">${heading('Controle de redes')}
    <div class="setup-steps" aria-label="Etapas da ativação"><span class="done">Aplicativos</span><span class="${app.access !== 'off' ? 'done' : ''}">Permissão</span><span class="${app.access === 'paused' || app.access === 'active' ? 'done' : ''}">Conexão</span></div>
    <section class="callout"><strong>${app.wizardStep === 'intro' ? 'Acesso de acessibilidade' : accessStatus()}</strong><p>${app.wizardStep === 'intro'
      ? 'O Android informa qual aplicativo está aberto para aplicar o limite escolhido. Você autoriza e desativa esse acesso nas configurações do aparelho.'
      : app.access === 'waiting' ? 'Confirme a conexão ao retornar do Android.' : app.access === 'off' ? 'A autorização é manual.' : 'Conexão verificada.'}</p></section>
    ${next}
    ${goButton(app.apps.size ? 'Rever aplicativos' : 'Escolher aplicativos','apps',{kind:'secondary',glyph:'decks'})}
    ${details('Não encontrou o acesso?', 'No Android, abra Acessibilidade, selecione Acclivitas e confirme o acesso. Esta etapa é simulada nesta prévia.')}
    ${goButton('Estudar sem controle','home',{kind:'text'})}
  </div>`;
}

function permission() {
  return `<div class="app-page">${heading('Acessibilidade')}
    <section class="callout"><strong>Simulação do Android</strong><p>Autorize a leitura do aplicativo em primeiro plano para esta demonstração.</p></section>
    ${button('Simular autorização','grant-access',{glyph:'check'})}
    ${button('Agora não','back',{kind:'secondary'})}
  </div>`;
}

function restriction() {
  const origin = app.origin || 'Instagram';
  return `<div class="app-page restriction-page">${heading(origin)}
    <div class="stop-art">${liva('focus',true)}</div>
    <h3>${app.focus ? 'Foco ativo' : 'Saldo esgotado'}</h3>
    <p class="muted">${app.focus ? `Até ${safe(app.focusEnd)}` : '00:00 para redes'}</p>
    ${button('Continuar lição','study',{arg:'lesson',glyph:'arrow'})}
    <div class="two-actions">${button('Revisar','study',{arg:'review',kind:'secondary',glyph:'review'})}${goButton('Baralhos','library',{kind:'secondary',glyph:'decks'})}</div>
    ${button('Sair da pausa','leave-restriction',{kind:'text'})}
  </div>`;
}

function network() {
  return `<div class="app-page">${heading(app.origin || 'Rede social')}
    <section class="callout"><strong>Rede simulada</strong><p>Para redes: ${formatTime(budget().balance)}</p></section>
    ${button('Simular uso do saldo','use-time',{glyph:'clock'})}
    ${goButton('Voltar ao Acclivitas','home',{kind:'secondary'})}
  </div>`;
}

function diagnostics() {
  return `<div class="app-page">${heading('Diagnóstico')}
    <dl class="fact-list"><div><dt>Acesso</dt><dd>${accessStatus()}</dd></div><div><dt>Aplicativos escolhidos</dt><dd>${app.apps.size}</dd></div><div><dt>Foco</dt><dd>${app.focus ? 'Ativo' : 'Inativo'}</dd></div></dl>
    ${goButton('Ver configuração','wizard',{kind:'secondary'})}
    ${goButton('Pacote de correção local','offline-model',{kind:'text'})}
  </div>`;
}

function offlineModel() {
  return `<div class="app-page">${heading('Correção local')}
    <div class="callout"><strong>Pacote E5 de demonstração</strong><p>Prévia de correção. A nota deste protótipo usa respostas de exemplo.</p></div>
    ${button('Simular importação de pacote','simulate-model',{kind:'secondary',glyph:'download'})}
    ${app.status ? `<p role="status">${safe(app.status)}</p>` : ''}
  </div>`;
}

function library() {
  return `<div class="app-page library-page">${heading('Baralhos',{back:false})}
    ${app.decks.length ? `<div class="deck-list">${app.decks.map(deck => `<button type="button" class="deck-item" data-action="deck" data-arg="${deck.id}">
      <span class="deck-icon">${icon('decks')}</span><span><strong>${safe(deck.title)}</strong><small>${deck.cards.length} cartões · ${deck.seen.size} vistos</small></span>${icon('chevron')}</button>`).join('')}</div>`
      : `<div class="empty-state">${liva('wave',true)}<h3>Seu primeiro baralho</h3><p class="muted">Importe um exemplo ou explore o catálogo.</p></div>`}
    ${button('Importar baralho','import-open',{glyph:'add'})}
    ${goButton('Explorar AnkiWeb','catalog',{kind:'secondary',glyph:'decks'})}
  </div>`;
}

const CATALOG = ['Inglês do dia a dia','Frases para viagem','Espanhol básico'];
function catalogResults(query) {
  const results = CATALOG.filter(title => normalize(title).includes(normalize(query)));
  return results.length ? results.map(title =>
    `<div class="catalog-entry"><div><strong>${safe(title)}</strong><small>5 cartões • exemplo</small></div>${button('Baixar','download-deck',{arg:title,kind:'compact',glyph:'download'})}</div>`).join('')
    : '<p>Nenhum baralho encontrado.</p>';
}

function catalog() {
  return `<div class="app-page">${heading('AnkiWeb')}
    <label class="field">Buscar baralho<input type="search" id="deck-search" placeholder="Ex.: viagem"></label>
    <p class="muted small">Catálogo de demonstração</p><div class="card-list" id="catalog-results">${catalogResults('')}</div>
    ${button('Testar falha de download','catalog-fail',{kind:'text'})}
  </div>`;
}

function importDeck() {
  const current = app.import;
  let body;
  if (!current) {
    body = `<div class="empty-state">${liva('guide')}<h3>Arquivo de exemplo</h3><p class="muted">Use a amostra .apkg da demonstração.</p></div>
      ${button('Abrir arquivo de exemplo','import-sample',{glyph:'decks'})}${goButton('Abrir catálogo','catalog',{kind:'text'})}`;
  } else if (current.phase === 'loading') {
    body = `<div class="callout"><strong>Preparando baralho…</strong><p role="status">Download simulado.</p></div>
      ${button('Cancelar','import-cancel',{kind:'secondary'})}
      ${button('Simular falha','import-fail',{kind:'text'})}`;
  } else if (current.phase === 'error') {
    body = `<div class="callout"><strong>Falha no download</strong><p>Tente baixar o exemplo novamente.</p></div>
      ${button('Tentar novamente','download-deck',{arg:current.title,glyph:'review'})}${goButton('Voltar ao catálogo','catalog',{kind:'secondary'})}`;
  } else {
    body = `<div class="deck-item"><span class="deck-icon">${icon('decks')}</span><span><strong>${safe(current.title)}</strong><small>5 cartões · 0 mídias</small></span></div>
      <div class="example-text"><strong>Good morning</strong><br>Bom dia</div>
      <fieldset class="import-modes"><legend>Como quer estudar?</legend>
        <label class="setting-row"><input type="radio" name="deck-mode" value="self"${current.mode === 'self' ? ' checked' : ''}><span>Autoavaliação</span></label>
        <label class="setting-row"><input type="radio" name="deck-mode" value="typed"${current.mode === 'typed' ? ' checked' : ''}><span>Resposta digitada</span></label>
      </fieldset>
      ${button('Importar','import-confirm',{glyph:'check',disabled:!current.mode})}
      ${button('Cancelar','import-cancel',{kind:'text'})}`;
  }
  return `<div class="app-page">${heading('Importar baralho')}${body}</div>`;
}

function deckScreen() {
  const deck = selectedDeck();
  if (!deck) return library();
  return `<div class="app-page">${heading(deck.title)}
    <div class="deck-status"><span>${deck.cards.length} cartões</span><strong>${deck.seen.size}/${deck.cards.length} vistos</strong></div>
    ${pulse(deck.seen.size,deck.cards.length,'Progresso do baralho')}
    ${button('Estudar baralho','study',{arg:'deck',glyph:'play'})}
    <div class="segmented mode-choice">${[['self','Autoavaliação'],['typed','Resposta digitada']].map(([mode,label]) =>
      `<button type="button" data-action="deck-mode" data-arg="${mode}" aria-pressed="${deck.mode === mode}">${label}</button>`).join('')}</div>
    ${goButton('Editar respostas aceitas','answers',{kind:'secondary',glyph:'edit'})}
    <ul class="clean-list">${deck.cards.map(([front,back]) => `<li><strong>${safe(front)}</strong><span>${safe(back)}</span></li>`).join('')}</ul>
  </div>`;
}

function deckAnswers() {
  const deck = selectedDeck();
  if (!deck) return library();
  return `<div class="app-page">${heading('Respostas aceitas')}
    <form data-form="answers">${deck.cards.map(([front,back],i) =>
      `<label class="field">${safe(front)}<input name="card-${i}" value="${safe(back)}" maxlength="120" required></label>`).join('')}
      <button class="btn primary" type="submit">${icon('check')}<span>Salvar respostas</span></button></form>
  </div>`;
}

function profile() {
  const verified = learning().records.flatMap(r => r.answers).filter(a => a.kind !== 'FLASH');
  const remembered = learning().records.flatMap(r => r.answers).filter(a => a.kind === 'FLASH');
  return `<div class="app-page profile-page">${heading('Perfil',{back:false})}
    <div class="profile-card">${avatarArt(app.avatar)}<div><h3>${safe(app.name || 'Seu perfil')}</h3><span>Perfil local</span></div>${button('Editar','go',{arg:'identity',kind:'compact',glyph:'edit'})}</div>
    ${row('Meta diária','goal','flag',`${Math.min(learning().sessions, app.goal)}/${app.goal} sessões`)}
    ${profileProgress()}
    <div class="stat-pair"><div><strong>${learning().sessions}</strong><span>Sessões</span></div><div><strong>${shortTime(learning().records.reduce((s,r)=>s+r.result.grant,0))}</strong><span>Conquistados</span></div></div>
    <div class="card-list">
      ${row('Histórico','history','history')}
      ${row('Preferências','preferences','settings')}
      ${row('Aparência e sons','appearance','sun')}
      ${row('Privacidade','privacy','lock')}
    </div>
    ${verified.length || remembered.length ? `<dl class="fact-list">${verified.length ? `<div><dt>Acertos verificados</dt><dd>${verified.filter(a=>a.ok).length}/${verified.length}</dd></div>` : ''}${remembered.length ? `<div><dt>Lembranças declaradas</dt><dd>${remembered.filter(a=>a.ok).length}/${remembered.length}</dd></div>` : ''}</dl>` : ''}
  </div>`;
}

function profileProgress() {
  const completed = learning().completed;
  const count = units => units.filter(unit => completed.has(`${unit.id}:4`)).length;
  return `<section class="language-progress"><h3>Progresso por idioma</h3>
    <p class="small muted">Modo ${app.mode === 'demo' ? 'Demonstração' : 'Normal'}</p>
    ${Object.entries(COURSES).map(([code, course]) => {
      const tracks = code === 'en' ? [[ENGLISH_TRACKS.current,course],[ENGLISH_TRACKS.legacy,LEGACY_ENGLISH]] : [['',course]];
      return `<details class="language-progress-card"><summary><span class="progress-title">
        ${flag(code)}<strong>${course.name}</strong>${icon('chevron')}</span>
        ${tracks.map(([label,track]) => {
          const units = Object.values(track.levels).flat();
          const complete = count(units);
          return `<span class="progress-track"><small>${label ? `${label} · ` : ''}${complete} de ${units.length} unidades</small>
            ${pulse(complete,units.length,`Unidades concluídas de ${course.name} ${label}`.trim())}</span>`;
        }).join('')}</summary>
        <div class="progress-levels">${tracks.map(([label,track]) => `${label ? `<strong>${label}</strong>` : ''}
          <dl>${Object.entries(track.levels).map(([level,units])=>`<div><dt>${level}</dt><dd>${count(units)} de ${units.length} unidades</dd></div>`).join('')}</dl>`).join('')}</div>
      </details>`;
    }).join('')}</section>`;
}

function identity() {
  const draft = app.draft;
  return `<div class="app-page">${heading('Editar perfil')}
    <section class="avatar-preview">${avatarArt(draft)}<h3 id="avatar-name">${safe(draft.name || 'Seu perfil')}</h3></section>
    <div class="field"><label for="display-name">Nome</label><input id="display-name" maxlength="40" value="${safe(draft.name)}"></div>
    ${Object.entries(AVATAR_OPTIONS).map(([key,[label,options]]) =>
      `<fieldset class="avatar-options"><legend>${label}</legend>${Object.entries(options).map(([value,text]) =>
        `<button type="button" data-action="avatar" data-arg="${key}:${value}" aria-pressed="${draft[key] === value}">
          ${key === 'color' ? `<span class="avatar-swatch" data-color="${value}" aria-hidden="true"></span>` : ''}${text}</button>`).join('')}</fieldset>`).join('')}
    ${button('Salvar perfil','save-avatar',{glyph:'check'})}
  </div>`;
}

function goal() {
  return `<div class="app-page">${heading('Meta diária')}
    <div class="choice-list">${[1,2,3].map(count =>
      `<label class="setting-row"><input type="radio" name="goal" value="${count}"${app.goal === count ? ' checked' : ''}>${count} ${count === 1 ? 'sessão' : 'sessões'}</label>`).join('')}</div>
    ${button('Concluir','back',{glyph:'check'})}
  </div>`;
}

function preferences() {
  return `<div class="app-page">${heading('Preferências')}
    ${row('Idioma e nível','courses','book',`${course().name} · ${app.level}`)}
    <div class="choice-list">
      <label class="setting-row"><span>${icon('headphones')} Escuta</span><input type="checkbox" data-pref="allowListen"${app.allowListen ? ' checked' : ''}></label>
      <label class="setting-row"><span>${icon('mike')} Fala</span><input type="checkbox" data-pref="allowSpeech"${app.allowSpeech ? ' checked' : ''}></label>
    </div>
    ${goButton('Microfone','microphone',{kind:'secondary',glyph:'mike'})}
  </div>`;
}

function appearance() {
  return `<div class="app-page">${heading('Aparência e sons')}
    <div class="segmented">${[['light','Claro'],['dark','Escuro']].map(([value,label]) =>
      `<button type="button" data-action="theme" data-arg="${value}" aria-pressed="${view.theme === value}">${label}</button>`).join('')}</div>
    <div class="choice-list">
      <label class="setting-row"><span>Reduzir movimento</span><input type="checkbox" id="reduce-inside"${view.reduce || reducedMotion.matches ? ' checked' : ''}${reducedMotion.matches ? ' disabled' : ''}></label>
      <label class="setting-row"><span>Efeitos sonoros</span><input type="checkbox" data-pref="soundEffects"${app.soundEffects ? ' checked' : ''}></label>
    </div>
  </div>`;
}

function privacy() {
  return `<div class="app-page">${heading('Privacidade')}
    <section class="callout"><strong>Estudo local</strong><p>O protótipo mantém seus dados de demonstração nesta aba. As permissões são simuladas.</p></section>
    ${details('Controle de redes', 'No Android, o controle verifica qual aplicativo está em primeiro plano com sua autorização. Você pode revogar esse acesso nas configurações.')}
    ${details('Microfone', 'No Android, a gravação começa quando você toca em gravar. Aqui a transcrição é demonstrativa.')}
    ${button('Limpar dados de demonstração','panel',{kind:'secondary',arg:'clear'})}
  </div>`;
}

function historyPage() {
  return `<div class="app-page">${heading('Histórico')}
    ${learning().records.length ? `<div class="card-list">${learning().records.map((record,i) => `<button type="button" class="link-row" data-action="show-record" data-arg="${i}">
      <span class="row-icon">${icon('history')}</span><span><strong>${safe(record.title)}</strong><small>${record.result.total ? `${record.result.score}/${record.result.total} · ${record.answers[0]?.kind === 'FLASH' ? 'Autoavaliação' : 'Verificado'}` : 'Produção'}${record.result.grant ? ` · +${shortTime(record.result.grant)}` : ''}</small></span>${icon('chevron')}</button>`).join('')}</div>`
      : `<div class="empty-state">${liva('think')}<h3>Nenhuma sessão ainda</h3>${goButton('Começar a estudar','home',{glyph:'arrow'})}</div>`}
  </div>`;
}

function recordScreen() {
  const record = learning().records[app.recordIndex];
  if (!record) return historyPage();
  return `<div class="app-page">${heading('Respostas')}<h3>${safe(record.title)}</h3>
    <ol class="record-list">${record.answers.map(answer => `<li><strong class="${answer.ok ? 'good-text' : 'error-text'}">${safe(answer.label)}</strong>
      ${answer.given ? `<p>${safe(answer.given)}</p>` : ''}${answer.expected && answer.expected !== answer.given ? `<p class="muted">Referência · ${safe(answer.expected)}</p>` : ''}
      ${answer.explanation ? details('Ver explicação',answer.explanation) : ''}</li>`).join('')}</ol>
  </div>`;
}

function application() {
  const unit = units().find(u => u.id === app.productionUnit);
  const data = unit?.application;
  if (!data) return trail();
  return `<div class="app-page">${heading('Aplicar o que aprendi')}
    <p>${safe(data.prompt)}</p>${details('Ver exemplo',data.example)}
    <label class="field">Sua produção<textarea id="production-text" rows="4" maxlength="600">${safe(app.application)}</textarea></label>
    <fieldset class="import-modes"><legend>Autoavaliação</legend>${(data.rubric || []).map((criterion,i) =>
      `<label class="setting-row"><input type="checkbox" data-rubric="${i}"${app.rubric.has(i) ? ' checked' : ''}><span>${safe(typeof criterion === 'object' ? criterion.label || criterion.text || criterion.criterion || JSON.stringify(criterion) : criterion)}</span></label>`).join('')}</fieldset>
    ${button('Salvar produção','save-production',{glyph:'check',disabled:!app.application.trim()})}
  </div>`;
}

function focusPanel() {
  return `<div class="app-page detail-sheet"><div class="sheet-grip" aria-hidden="true"></div>${heading('Horário de foco')}
    <form data-form="focus">
      <label class="setting-row"><span>Ativar foco</span><input type="checkbox" name="focus"${app.focus ? ' checked' : ''}></label>
      <div class="two-actions"><label class="field">Início<input type="time" name="from" value="${safe(app.focusStart)}" required></label>
      <label class="field">Fim<input type="time" name="to" value="${safe(app.focusEnd)}" required></label></div>
      <p class="muted small">Durante o foco, o saldo fica reservado para depois.</p>
      <p id="focus-error" class="error-text" role="alert"></p>
      <button class="btn primary" type="submit">${icon('check')}<span>Salvar foco</span></button>
    </form>
  </div>`;
}

function quota() {
  return `<div class="app-page detail-sheet">${heading('Cota diária')}
    <div class="choice-list">${[30,60].map(minutes => button(`${minutes} minutos`,'quota',{arg:minutes,kind:budget().cap === minutes*60 ? 'primary' : 'secondary'})).join('')}</div>
  </div>`;
}

function confirmPanel(title,action,label) {
  return `<div class="app-page detail-sheet">${heading(title)}
    <p class="muted">Esta ação é aplicada aos dados da demonstração.</p>
    ${button(label,action,{glyph:'check'})}
    ${button('Cancelar','back',{kind:'secondary'})}
  </div>`;
}

const pages = {
  prepare:() => Learning.render(app.preparation.plan,app.preparation.showModel),
  fundamentals:() => Learning.reference(app.language),
  home, welcome, courses:courseSelector, trail, session, exercise, result, microphone,
  control, apps, wizard, permission, restriction, network, diagnostics, 'offline-model':offlineModel,
  library, catalog, import:importDeck, deck:deckScreen, answers:deckAnswers,
  profile, identity, goal, preferences, appearance, privacy, history:historyPage, record:recordScreen, application,
};
const panels = {
  focus:focusPanel, quota,
  clear:() => confirmPanel('Limpar demonstração?','clear','Limpar dados'),
  reset:() => confirmPanel('Reiniciar Demonstração?','reset','Reiniciar'),
};

function rerenderButton(node) {
  render({keepScroll:true,restore:{action:node.dataset.action,arg:node.dataset.arg}});
}

function openNetwork(name) {
  app.origin = name;
  navigate(app.access === 'active' && (app.focus || budget().balance === 0) ? 'restriction' : 'network');
}

function startImport(title) {
  app.import = {title, phase:'loading', mode:null};
  if (route === 'import') render({focusHeading:true});
  else navigate('import');
  const ticket = ++operation;
  window.setTimeout(() => {
    if (operation !== ticket || app.import?.phase !== 'loading') return;
    app.import.phase = 'preview';
    if (route === 'import') render({focusHeading:true});
  }, 1100);
}

function playReference() {
  const attempt = app.attempt;
  const q = attempt.items[attempt.position];
  if (attempt.voice === 'playing') {
    stopAudio();
    attempt.voice = 'idle';
    render({keepScroll:true});
    return;
  }
  const audio = new Audio(q.audio);
  speaker = audio;
  attempt.voice = 'playing';
  render({keepScroll:true});
  const settled = failed => {
    if (speaker !== audio || app.attempt !== attempt) return;
    speaker = null;
    attempt.voice = 'idle';
    if (failed) attempt.textAudio = true;
    if (route === 'exercise') render({keepScroll:true});
  };
  audio.addEventListener('ended', () => settled(false), {once:true});
  audio.addEventListener('error', () => settled(true), {once:true});
  audio.play().catch(() => settled(true));
}

function recordSample() {
  const attempt = app.attempt;
  const q = attempt.items[attempt.position];
  attempt.voice = 'recording';
  attempt.typed = '';
  render({keepScroll:true});
  const ticket = ++operation;
  window.setTimeout(() => {
    if (operation !== ticket || app.attempt !== attempt || route !== 'exercise') return;
    attempt.voice = 'idle';
    attempt.typed = q.speakText || q.reference;
    render({keepScroll:true});
    screen.querySelector('#answer')?.focus({preventScroll:true});
    note('Confira a transcrição de exemplo.');
  }, 850);
}

const actions = {
  'learn-back'() { back(); },
  'learn-show'() { app.preparation.showModel=true; render({keepScroll:true}); },
  'learn-pick'(value) {
    if (!Learning.choose(app.preparation.plan,Number(value))) return;
    render({keepScroll:true});
    screen.querySelector('.learn-feedback')?.scrollIntoView({block:'nearest'});
  },
  'learn-next'() {
    const preparation=app.preparation;
    if (!Learning.next(preparation.plan)) return;
    if (!Learning.P.complete(Learning.store,preparation.plan)) {
      preparation.showModel=false;
      stopAudio(); render({focusHeading:true}); return;
    }
    const selected=app.selectedLesson;
    const next=Learning.pending(app.language,app.level,selected.unit,selected.index);
    if (next) { preparation.plan=next; preparation.showModel=false; stopAudio(); render({focusHeading:true}); }
    else startAttempt(preparation.earn);
  },
  'learn-audio'(text,node) {
    Learning.play(text,node.dataset.language,status=>{ const field=screen.querySelector('.learn-audio-status'); if(field)field.textContent=status; });
  },
  go(value) { if (value === 'home') app.origin = null; navigate(value); },
  tab(value) { if (value === 'home') app.origin = null; navigate(value,true); },
  back,
  panel(value) { panel = value; render({focusHeading:true}); },
  study:studySource,
  resume() { navigate('exercise'); },
  start(value) { if (value !== 'gain' || budget().grants < 6) startAttempt(value === 'gain'); },
  choose(value,node) { app.attempt.choice = Number(value); rerenderButton(node); },
  word(value) { app.attempt.typed = value; render({keepScroll:true}); screen.querySelector('#answer').focus({preventScroll:true}); },
  grade() { grade(); },
  rate:grade,
  flip() { app.attempt.revealed = true; render({keepScroll:true}); screen.querySelector('.two-actions button')?.focus({preventScroll:true}); },
  next:nextQuestion,
  'pause-study'() { navigate('home',true); },
  audio:playReference,
  transcript(_value,node) { app.attempt.textAudio = true; rerenderButton(node); },
  record:recordSample,
  written() {
    const attempt = app.attempt;
    const q = attempt.items[attempt.position];
    operation++;
    attempt.items[attempt.position] = {...q,kind:'TEXT',prompt:`Escreva a frase.\n${q.reference}`};
    attempt.voice = 'idle';
    attempt.typed = '';
    render({focusHeading:true});
  },
  'allow-mic'() { app.microphone = 'granted'; back(); note('Microfone de demonstração permitido.'); },
  'skip-mic'() { app.microphone = 'denied'; back(); },
  language(value,node) {
    app.language = value;
    if (!course().levels[app.level]) app.level = 'A1';
    rerenderButton(node);
  },
  'english-track'(value,node) {
    app.englishTrack = value;
    if (!course().levels[app.level]) app.level = 'A1';
    rerenderButton(node);
  },
  level(value,node) { app.level = value; rerenderButton(node); },
  unit(value,node) {
    if (app.expandedUnits.has(value)) app.expandedUnits.delete(value);
    else app.expandedUnits.add(value);
    rerenderButton(node);
  },
  'welcome-start'() { navigate('home',true); },
  production(value) { app.productionUnit = value; app.application = ''; app.rubric.clear(); navigate('application'); },
  'save-production'() {
    const given = app.application.trim();
    if (!given) return;
    learning().records.unshift({title:'Aplicar o que aprendi',result:{score:0,total:0,grant:0},
      answers:[{label:'Autoavaliação',given,ok:true,kind:'FLASH',explanation:`${app.rubric.size} critérios marcados.`}]});
    navigate('history',true);
  },
  mode(value,node) { app.mode = value; rerenderButton(node); },
  'suggest-apps'(_v,node) {
    for (const [name, image] of APPS) if (image) app.apps.add(name);
    if (app.access === 'active') app.access = 'paused';
    rerenderButton(node);
  },
  'done-apps'() { back(); },
  'wizard-consent'(_v,node) { app.wizardStep = 'access'; rerenderButton(node); },
  'grant-access'() { app.access = 'waiting'; back(); },
  connect(_v,node) { app.access = 'paused'; rerenderButton(node); },
  'finish-activation'() { if (app.apps.size) { app.access = 'active'; navigate('control',true); } },
  'toggle-access'(_v,node) { app.access = app.access === 'active' ? 'paused' : 'active'; rerenderButton(node); },
  'open-network':openNetwork,
  'use-time'() { budget().balance = 0; openNetwork(app.origin); },
  'leave-restriction'() { app.origin = null; navigate('home',true); },
  'simulate-model'(_v,node) { app.status = 'Pacote de exemplo conferido.'; rerenderButton(node); },
  quota(value) { const b = budget(); b.cap = Number(value) * 60; b.balance = b.cap; back(); },
  reset() {
    app.budgets.demo = {cap:60,balance:60,grants:0};
    app.learning.demo = initial('daily').learning.demo;
    app.attempt = null;
    back();
  },
  clear() { resetScenario('daily'); note('Demonstração reiniciada.'); },
  'import-open'() { app.import = null; navigate('import'); },
  'import-sample'() { app.import = {title:'Inglês do dia a dia',phase:'preview',mode:null}; render({focusHeading:true}); },
  'download-deck':startImport,
  'catalog-fail'() { app.import = {title:CATALOG[0],phase:'error',mode:null}; navigate('import'); },
  'import-fail'() { operation++; app.import.phase = 'error'; render({focusHeading:true}); },
  'import-cancel'() { app.import = null; back(); },
  'import-confirm'() {
    const current = app.import;
    if (!current || current.phase !== 'preview' || !current.mode) return;
    const deck = newDeck(app.nextDeckId++,current.mode);
    deck.title = current.title;
    app.decks.push(deck);
    app.import = null;
    navigate('library',true);
    note('Baralho importado na demonstração.');
  },
  deck(value) { app.deck = Number(value); navigate('deck'); },
  'deck-mode'(value,node) { selectedDeck().mode = value; rerenderButton(node); },
  avatar(value,node) {
    const [key, option] = value.split(':');
    app.draft[key] = option;
    rerenderButton(node);
  },
  'save-avatar'() {
    const {name, ...style} = app.draft;
    app.name = name.trim();
    app.avatar = style;
    back();
    note('Perfil salvo na demonstração.');
  },
  theme(value,node) { view.theme = value; if (node) rerenderButton(node); else render({keepScroll:true}); },
  'show-record'(value) { app.recordIndex = Number(value); navigate('record'); },
};

device.addEventListener('click',event => {
  const node = event.target.closest('button[data-action]');
  if (!node || node.disabled) return;
  const handler = actions[node.dataset.action];
  if (handler) {
    if (app.soundEffects && node.dataset.action !== 'audio' && node.dataset.action !== 'record' && !speaker) {
      playTap();
    }
    handler(node.dataset.arg,node);
  }
});

function playTap() {
  if (!window.AudioContext) return;
  const context = new AudioContext();
  const oscillator = context.createOscillator();
  const volume = context.createGain();
  oscillator.frequency.value = 440;
  volume.gain.setValueAtTime(.025, context.currentTime);
  volume.gain.exponentialRampToValueAtTime(.001, context.currentTime+.055);
  oscillator.connect(volume).connect(context.destination);
  oscillator.start();
  oscillator.stop(context.currentTime+.06);
  oscillator.onended = () => context.close();
}

device.addEventListener('input', event => {
  const field = event.target;
  if (field.id === 'learn-draft') {
    const check=screen.querySelector('#learn-reviewed');
    check.checked=false;
    Learning.saveDraft(app.preparation.plan,field.value,false);
    screen.querySelector('[data-action="learn-next"]').disabled=true;
  }
  if (field.id === 'answer') {
    app.attempt.typed = field.value;
    const submit = screen.querySelector('[data-action="grade"]');
    if (submit) submit.disabled = !field.value.trim() || app.attempt.voice === 'recording';
  }
  if (field.id === 'deck-search') screen.querySelector('#catalog-results').innerHTML = catalogResults(field.value);
  if (field.id === 'app-search') screen.querySelector('#installed-apps').innerHTML = appRows(field.value);
  if (field.id === 'display-name') {
    app.draft.name = field.value;
    screen.querySelector('#avatar-name').textContent = field.value || 'Seu perfil';
  }
  if (field.id === 'production-text') {
    app.application = field.value;
    screen.querySelector('[data-action="save-production"]').disabled = !field.value.trim();
  }
});

device.addEventListener('change',event => {
  const field = event.target;
  if (field.id === 'learn-reviewed') {
    const text=screen.querySelector('#learn-draft').value;
    screen.querySelector('[data-action="learn-next"]').disabled=!Learning.saveDraft(app.preparation.plan,text,field.checked);
  }
  if (field.id === 'speech') { app.allowSpeech = field.checked; render({keepScroll:true}); screen.querySelector('#speech')?.focus(); }
  if (field.id === 'reduce-inside') { view.reduce = field.checked; render({keepScroll:true}); screen.querySelector('#reduce-inside')?.focus(); }
  if (field.dataset.pref) app[field.dataset.pref] = field.checked;
  if (field.dataset.app) {
    if (app.access === 'active') app.access = 'paused';
    if (field.checked) app.apps.add(field.dataset.app);
    else app.apps.delete(field.dataset.app);
  }
  if (field.dataset.rubric) {
    if (field.checked) app.rubric.add(field.dataset.rubric);
    else app.rubric.delete(field.dataset.rubric);
  }
  if (field.name === 'goal') app.goal = Number(field.value);
  if (field.name === 'deck-mode') {
    app.import.mode = field.value;
    screen.querySelector('[data-action="import-confirm"]').disabled = false;
  }
});

device.addEventListener('submit',event => {
  const type = event.target.dataset.form;
  if (!type) return;
  event.preventDefault();
  const data = new FormData(event.target);
  if (type === 'focus') {
    if (data.has('focus') && data.get('from') === data.get('to')) {
      screen.querySelector('#focus-error').textContent = 'Escolha horários de início e fim diferentes.';
      return;
    }
    app.focus = data.has('focus');
    app.focusStart = data.get('from');
    app.focusEnd = data.get('to');
  }
  if (type === 'answers') {
    const deck = selectedDeck();
    deck.cards.forEach((pair,i) => {
      const answer = data.get(`card-${i}`).trim();
      if (answer) pair[1] = answer;
    });
  }
  back();
  note('Alterações salvas na demonstração.');
});

document.querySelector('.directions').addEventListener('change', event => {
  view.direction = event.target.value;
  device.dataset.direction = view.direction;
  if (!panel && ['home','trail'].includes(route)) render({keepScroll:true});
  else renderNav();
});
scenarioControl.addEventListener('change',()=>resetScenario(scenarioControl.value));
document.querySelector('#restart').addEventListener('click',()=>resetScenario(scenarioControl.value));
themeControl.addEventListener('click',()=>actions.theme(view.theme === 'light' ? 'dark' : 'light'));
motionControl.addEventListener('click',()=>{ view.reduce = !view.reduce; render({keepScroll:true}); });
reducedMotion.addEventListener('change',()=>render({keepScroll:true}));

const params = new URLSearchParams(window.location.search);
const selectedDirection = [...document.querySelectorAll('[name=direction]')].find(node => node.value === params.get('direcao'));
if (selectedDirection) { view.direction = selectedDirection.value; selectedDirection.checked = true; }
if (params.get('tema') === 'escuro') view.theme = 'dark';
if (params.get('embed') === '1') document.body.classList.add('embed');
if ([...scenarioControl.options].some(option => option.value === params.get('cenario'))) scenarioControl.value = params.get('cenario');
resetScenario(scenarioControl.value);
