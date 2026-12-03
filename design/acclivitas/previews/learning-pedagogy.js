/* Currículo, persistência e interface da preparação na prévia. Pode ser carregado em VM. */
(function (root) {
  'use strict';
  const D = root.AcclivitasPedagogyData;
  if (!D) return;
  const KEY = 'acclivitas.preview.pedagogy.v1';
  const LOCALES = { en: 'en-US', es: 'es-ES', fr: 'fr-FR', it: 'it-IT', de: 'de-DE', ja: 'ja-JP', ko: 'ko-KR' };
  const esc = text => String(text).replace(/[&<>"']/g, ch => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;',
  })[ch]);
  const plain = value => value && typeof value === 'object' && !Array.isArray(value);
  const isIndex = (value, length) => Number.isInteger(value) && value >= 0 && value < length;
  const isID = value => typeof value === 'string' && /^[a-zA-Z0-9:_-]{1,96}$/.test(value);
  const han = /\p{Script=Han}/u;
  const counterReadings = {
    '4時': 'よじ', '5時': 'ごじ', '7時': 'しちじ', '9時': 'くじ',
    '5分': 'ごふん', '10分': 'じゅっぷん', '15分': 'じゅうごふん', '5番': 'ごばん',
    '150円': 'ひゃくごじゅうえん', '1,500円': 'せんごひゃくえん', '2,000円': 'にせんえん',
  };
  const japaneseReadings = {
    ...D.japaneseReadings, ...counterReadings, ポルトガル人: 'ぽるとがるじん', ポルトガル語: 'ぽるとがるご',
    ブラジル人: 'ぶらじるじん', フランス語: 'ふらんすご', 何分: 'なんぷん', 何人: 'なんにん',
    十分ぐらいおくれるかもしれません: 'じゅっぷんぐらいおくれるかもしれません',
    行きたい: 'いきたい', 行きましょう: 'いきましょう', 行きません: 'いきません', 見ません: 'みません',
  };
  const kanaSuffix = /^[\p{Script=Hiragana}ー]+/u;
  // Partículas e locuções em que o kanji isolado funciona como a palavra ensinada.
  // Por exemplo, ソファの下にいます usa した; o verbo 下りる tem outra leitura.
  const singleWordContext = {
    上: /^(?:にあります|にいます|はさむい|のほう)/,
    下: /^(?:にいます|にあります|のほう)/,
    中: /^(?:にあります|にいます|です)/,
    人: /^(?:です|がいます|がきます)/,
    今: /^(?:から|すぐ|のところ)/,
    半: /^(?:です|から|まで|ごろ)/,
    水: /^(?:です|をのみ|をください|がほしい)/,
    円: /^(?:です|になります|から)/,
    右: /^(?:にまが|にあります|です)/,
    左: /^(?:にまが|にあります|です)/,
    駅: /^(?:のまえ|をでて|にあつまり|から|です|のちかく|まで)/,
    雨: /^(?:です|がふ|のひ|になり)/,
    本: /^(?:です|をよ|があります|があり)/,
  };

  const rubyNode = (word, reading) => '<ruby>' + esc(word) + '<rp>(</rp><rt>' + esc(reading) + '</rt><rp>)</rp></ruby>';
  const entryLength = (a, b) => b.length - a.length;
  const rubyKeys = Object.keys(japaneseReadings).sort(entryLength);
  const romaji = ['はじめまして、マリア・ソウザです。', 'はじめまして、わたしはマリアです。'];
  Object.assign(D.readings.ja, {
    [romaji[0]]: 'hajimemashite, Maria Sōza desu',
    [romaji[1]]: 'hajimemashite, watashi wa Maria desu',
    'マリア・ソウザ': 'Maria Sōza', 'マリア': 'Maria', 'うけつけのたなか': 'uketsuke no Tanaka',
  });
  Object.assign(D.readings.ko, {
    '안녕하세요. 저는 마르코스예요.': 'an-nyeong-ha-se-yo. jeo-neun Ma-reu-ko-seu-ye-yo.',
    '마르코스': 'Ma-reu-ko-seu', '반가워요': 'ban-ga-wo-yo', '이름이 뭐예요?': 'i-reu-mi mwo-ye-yo?',
  });

  function furigana(text) {
    const wordPattern = /(?:[0-9]+(?:,[0-9]{3})?|[\p{Script=Katakana}ー]+)?\p{Script=Han}+/gu;
    let html = '', cursor = 0, missing = false;
    for (const { 0: run, index } of text.matchAll(wordPattern)) {
      if (index < cursor) continue;
      html += esc(text.slice(cursor, index));
      const after = text.slice(index + run.length).match(kanaSuffix)?.[0] || '';
      // O prefixo numérico/katakana e o grupo inteiro de kanji formam a unidade mínima.
      const key = rubyKeys.find(word => {
        if (word !== run) return word.startsWith(run) && after.startsWith(word.slice(run.length));
        return run.length !== 1 || !after || singleWordContext[run]?.test(after);
      });
      const reading = japaneseReadings[key];
      if (reading && run.length === key.length) html += rubyNode(run, reading);
      else if (reading) {
        const suffix = key.slice(run.length);
        html += reading.endsWith(suffix) ? rubyNode(run, reading.slice(0, -suffix.length)) + esc(suffix) : rubyNode(key, reading);
      } else {
        missing = true;
        html += esc(run);
      }
      cursor = index + (key?.length || run.length);
    }
    return { html: html + esc(text.slice(cursor)), missing };
  }

  function readingFor(lang, text) {
    const dictionary = D.readings[lang];
    if (!dictionary) return '';
    if (Object.hasOwn(dictionary, text)) return dictionary[text];
    const keys = Object.keys(dictionary).sort(entryLength);
    const fragments = [];
    let index = 0;
    while (index < text.length) {
      const key = keys.find(value => text.startsWith(value, index));
      if (!key) { index++; continue; }
      fragments.push([key, dictionary[key]]);
      index += key.length;
    }
    return fragments.length ? [...new Map(fragments)].map(([key, value]) => key + ' · ' + value).join(' / ') : '';
  }

  const intro = {
    en: [['Hello.', 'Olá.'], ['My name is Maya.', 'Meu nome é Maya.'], ['Nice to meet you.', 'Prazer em conhecer você.']],
    es: [['Hola', 'olá'], ['me llamo Lucía', 'eu me chamo Lucía'], ['Soy de México.', 'Sou do México.']],
    fr: [['Bonjour', 'olá, bom dia'], ["je m'appelle Paul", 'eu me chamo Paul']],
    it: [['Buongiorno', 'bom dia'], ['mi chiamo Luca', 'eu me chamo Luca']],
    de: [['Guten Morgen', 'bom dia'], ['mein Name ist Paula Rocha', 'meu nome é Paula Rocha']],
    ja: [['おはようございます', 'bom dia, dito de manhã', 'ohayō gozaimasu'],
      ['はじめまして', 'prazer em conhecer você', 'hajimemashite'], ['わたしは', 'quanto a mim', 'watashi wa'],
      ['マリア・ソウザです', 'eu sou Maria Souza', 'Maria Sōza desu'],
      ['よろしくおねがいします', 'cumprimento cortês no fim da apresentação', 'yoroshiku onegai shimasu']],
    ko: [['안녕하세요', 'olá, cortês', 'an-nyeong-ha-se-yo'], ['이름이 뭐예요', 'qual é o seu nome?', 'i-reu-mi mwo-ye-yo'],
      ['저는', 'eu, ao me apresentar', 'jeo-neun'], ['마르코스예요', 'sou Marcos', 'Ma-reu-ko-seu-ye-yo'],
      ['반가워요', 'prazer em conhecer você', 'ban-ga-wo-yo']],
  };
  const isCourse = (lang, level) => Object.hasOwn(D.profiles, lang) && Object.hasOwn(D.profiles[lang], level);
  const profileFor = (lang, level) => isCourse(lang, level) ? D.profiles[lang][level] : null;

  function foundationCards(lang) {
    if (!isCourse(lang, 'A1')) return [];
    const words = D.vocabulary[lang];
    return [...D.foundations[lang], ...words.map(([word, reading], i) => {
      const meaning = D.meanings[i];
      const photo = D.images[i];
      const uses=['Use ao falar da fruta, por exemplo para pedir ou comprar uma maçã.','Use ao pedir água ou falar sobre o que vai beber.','Use ao falar de um livro que você lê, procura ou quer comprar.'];
      const note = word + ' significa “' + meaning + '”. ' + uses[i];
      return {
        title: 'Uma palavra para ' + meaning, examples: [[word, meaning, reading]], note, photo,
        guided: D.question('Que objeto esta palavra nomeia?', meaning, D.meanings.filter(x => x !== meaning),
          word + ' quer dizer ' + meaning + '.'),
        transfer: D.question('Qual destas expressões quer dizer “' + meaning + '”?', word,
          words.filter(([value]) => value !== word).map(([value]) => value), word + ' é ' + meaning + '.'),
      };
    })];
  }

  const jamoParts = [
    ['consoante inicial', 'ㅎ', ['ㄴ', 'ㅇ']], ['vogal à direita', 'ㅏ', ['ㅗ', 'ㅣ']], ['consoante final', 'ㄴ', ['ㅇ', 'ㅎ']],
  ];
  const composeHangul = ([initial, vowel, final = '']) => {
    const leading = 'ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ'.indexOf(initial || '_');
    const medial = 'ㅏㅐㅑㅒㅓㅔㅕㅖㅗㅘㅙㅚㅛㅜㅝㅞㅟㅠㅡㅢㅣ'.indexOf(vowel || '_');
    const trailing = (' ㄱㄲㄳㄴㄵㄶㄷㄹㄺㄻㄼㄽㄾㄿㅀㅁㅂㅄㅅㅆㅇㅈㅊㅋㅌㅍㅎ').indexOf(final || ' ');
    return leading < 0 || medial < 0 || trailing < 0 ? '' : String.fromCharCode(0xac00 + (leading * 21 + medial) * 28 + trailing);
  };

  function foundationPlan(lang) {
    const cards = foundationCards(lang);
    const entries = cards.flatMap((card, i) => {
      const guided = { card, type: 'guided', question: card.guided, ordinal: i + 1 };
      const transfer = { card, type: 'transfer', question: card.transfer, ordinal: i + 1 };
      if (lang !== 'ko' || card.title !== 'Acrescente uma consoante final') return [guided, transfer];
      const composition = jamoParts.map(([role, answer, alternatives], j) => ({
        ...transfer, composition: jamoParts.slice(0, j).map(([, part]) => part),
        question: D.question('Para construir 한, escolha a ' + role + '.', answer, alternatives,
          j === 2 ? 'ㅎ + ㅏ + ㄴ forma ' + composeHangul(['ㅎ', 'ㅏ', 'ㄴ']) + '.' : answer + ' ocupa a posição de ' + role + '.'),
      }));
      return [guided, ...composition, transfer];
    });
    return { id: lang + ':A1:foundations', lang, level: 'A1', kind: 'foundations', entries, cardCount: cards.length };
  }


  function modelFrom(step) {
    if (!step || step.kind === 'checkpoint') return null;
    const speak = step.items.find(item => item.kind === 'SPEAK');
    const gap = step.items.find(item => item.kind === 'GAP');
    if (!speak || !gap) return null;
    const bank = gap.prompt.match(/(?:Banco|Bank):\s*([^\n]+)/i)?.[1].split(' · ').map(word => word.trim()) || [];
    return {
      speak, gap, bank,
      line: gap.prompt.split('\n').at(-1),
      brief: speak.explanation.split('\n')[0].match(/^.+?(?:[.!?](?:\s|$)|$)/u)?.[0] || speak.explanation,
    };
  }

  function gapQuestion(model) {
    const { gap, bank, line } = model;
    const answer = gap.accepted[0];
    const accepted=gap.accepted.map(word=>word.normalize('NFKC').toLowerCase());
    const alts = [...new Set(bank.filter(word => !accepted.includes(word.normalize('NFKC').toLowerCase())))].slice(0, 3);
    if (alts.length === 0) {
      return D.question('Qual frase inteira corresponde à situação “' + gap.context + '”?', gap.reference,
        ['Uma informação sobre o lugar que não aparece na fala.', 'Uma pergunta diferente da apresentada.'], gap.explanation);
    }
    const instruction=gap.prompt.split('\n')[0].split(/\s+(?:Banco|Bank):/i)[0];
    return D.question(instruction + '\n' + (gap.context ? 'Situação: ' + gap.context + '\n' : '') + line, answer, alts,
      gap.reference + '\n' + gap.explanation);
  }

  const comparison = text => String(text).normalize('NFKC').replace(/[\p{P}\s]/gu, '').toLowerCase();
  const wordTokens = text => String(text).normalize('NFKC').toLowerCase().replace(/[’']/g, '')
    .replace(/[^\p{L}\p{N}]+/gu, ' ').trim();
  function recallModels(step, before) {
    const answers = step.items.flatMap(item => item.accepted || []).map(answer =>
      foreignScript.test(answer) ? comparison(answer) : wordTokens(answer)).filter(Boolean);
    const forbidden = text => {
      const wordLine = ' ' + wordTokens(text) + ' ';
      const joined = comparison(text);
      return answers.some(answer => foreignScript.test(answer) ? joined.includes(answer) : wordLine.includes(' ' + answer + ' '));
    };
    const earlier = before.map(step => ({ title: step.title, model: modelFrom(step) })).filter(entry => entry.model);
    const models = earlier.map(entry => entry.model).filter(model =>
      [model.speak.reference, model.speak.explanation, model.gap.reference, model.gap.explanation,
        model.line, model.gap.context, ...model.bank].every(value => !forbidden(value)));
    const excerpts = earlier.flatMap(({ title, model }) => model.speak.reference.split(/[.!?。！？；;,、，]/)
      .map(phrase => phrase.trim()).filter(phrase => phrase.length >= 3 && !forbidden(phrase))
      .map(phrase => ({ title, phrase })));
    const summary = excerpts[0] || (earlier[0] && { title: earlier[0].title, phrase: '' });
    return { models, summary };
  }

  function lessonPlan(lang, level, unit, stepIndex) {
    const profile = profileFor(lang, level);
    const step = unit?.steps[stepIndex];
    if (!profile || !step) return null;
    const entries = [];
    const checkpoint = step.kind === 'checkpoint';
    if (checkpoint) {
      const { models, summary } = recallModels(step, unit.steps.slice(0, stepIndex));
      if (models.length) {
        entries.push({ type: 'guided', model: models[0], question: gapQuestion(models[0]), recall: true });
        if (models.length > 1) entries.push({ type: 'transfer', model: models[1], question: gapQuestion(models[1]), recall: true });
      }
      // Sem um modelo seguro desta unidade, a avaliação começa diretamente.
      // Um perfil genérico do nível pode ensinar outro assunto ou antecipar respostas.
    } else {
      const model = modelFrom(step);
      const choicePrompt = step.items.find(item => item.kind === 'CHOICE')?.prompt || '';
      const fragments = level === 'A1' && stepIndex === 0 && model && intro[lang].every(([word]) =>
        model.speak.reference.includes(word) || model.gap.reference.includes(word) || choicePrompt.includes(word)) ? intro[lang] : null;
      if (model) entries.push({ type: 'guided', model, fragments, question: gapQuestion(model) });
      entries.push({ type: 'guided', profile: true, question: profile.guided });
      entries.push({ type: 'transfer', question: profile.transfer });
    }
    if (!checkpoint && profile.production) entries.push({ type: 'production', profile: true, prompt: profile.production });
    return { id: [lang, level, unit.id, step.id].join(':'), lang, level, kind: 'lesson', entries, profile, unit, step, checkpoint };
  }

  function optionsFor(plan, index) {
    const question = plan.entries[index]?.question;
    if (!question) return [];
    // A ordem depende do enunciado e da preparação, e se mantém ao recarregar.
    let order = 0;
    for (const letter of plan.id + ':' + index + question.prompt) order = (Math.imul(order, 31) + letter.codePointAt(0)) >>> 0;
    const start = order % question.options.length;
    return [...question.options.slice(start), ...question.options.slice(0, start)];
  }

  function correctChoice(plan, index, pick) {
    const answer = plan.entries[index]?.question?.answer;
    return typeof answer === 'string' && optionsFor(plan, index)[pick] === answer;
  }

  const empty = () => ({ v: 1, passed: [], pick: null, errors: 0, draft: '', reviewed: false });
  function validate(record, plan) {
    if (!plain(record) || record.v !== 1 || !Array.isArray(record.passed) || record.passed.length > plan.entries.length ||
        !Number.isInteger(record.errors) || record.errors < 0 || record.errors > 999 ||
        typeof record.draft !== 'string' || record.draft.length > 600 || typeof record.reviewed !== 'boolean') return empty();
    const { passed, pick, errors, draft, reviewed } = record;
    if (reviewed && !draft.trim()) return empty();
    if (!passed.every((choice, i) => plan.entries[i].type === 'production'
      ? choice === null && reviewed && draft.trim() : isIndex(choice, optionsFor(plan, i).length) && correctChoice(plan, i, choice))) return empty();
    if (pick !== null && !isIndex(pick, optionsFor(plan, passed.length).length)) return empty();
    if ((draft || reviewed) && !plan.entries.some((entry, index) => entry.type === 'production' && index <= passed.length)) return empty();
    return { v: 1, passed: passed.slice(), pick, errors, draft, reviewed };
  }

  function createStore(io) {
    const memory = new Map();
    const read = (key, limit) => {
      let raw = null;
      if (memory.has(key)) raw = memory.get(key);
      else {
        try { raw = io.read(key); } catch { return null; }
      }
      if (typeof raw !== 'string' || raw.length > limit) return null;
      try { return JSON.parse(raw); } catch { return null; }
    };
    const write = (key, data) => {
      const value = JSON.stringify(data);
      try {
        if (io.write(key, value) !== false) { memory.delete(key); return; }
      } catch { /* O navegador pode bloquear armazenamento. */ }
      memory.set(key, value);
    };
    const remove = key => {
      try {
        if (io.remove(key) !== false) { memory.delete(key); return; }
      } catch { /* A limpeza em memória também vale durante a sessão. */ }
      memory.set(key, null);
    };
    const slot = plan => KEY + ':' + plan.id;
    return {
      get(plan) { return validate(read(slot(plan), 5000), plan); },
      save(plan, record) { write(slot(plan), validate(record, plan)); },
      setTarget(target) { write(KEY + ':active', { v: 1, ...target }); },
      clearTarget() { remove(KEY + ':active'); },
      target() {
        const value = read(KEY + ':active', 500);
        if (!plain(value) || value.v !== 1 || !isCourse(value.lang, value.level) ||
          !['trilha', 'revisão', 'desbloqueio'].includes(value.source) || !isID(value.unitId) ||
          !isID(value.stepId) || !['languages', 'unit', 'review', 'dashboard', 'restriction', 'result', 'welcome'].includes(value.back)) return null;
        const { lang, level, source, unitId, stepId, back } = value;
        return { lang, level, source, unitId, stepId, back };
      },
    };
  }

  function choose(store, plan, pick) {
    const record = store.get(plan);
    const index = record.passed.length;
    if (!isIndex(pick, optionsFor(plan, index).length) ||
        (record.pick !== null && correctChoice(plan, index, record.pick)) || record.pick === pick) return false;
    record.pick = pick;
    if (!correctChoice(plan, index, pick)) record.errors = Math.min(999, record.errors + 1);
    store.save(plan, record);
    return true;
  }

  function next(store, plan) {
    const record = store.get(plan);
    const index = record.passed.length;
    const entry = plan.entries[index];
    if (!entry || (entry.type === 'production' ? !record.reviewed || !record.draft.trim()
      : record.pick === null || !correctChoice(plan, index, record.pick))) return false;
    record.passed.push(record.pick);
    record.pick = null;
    store.save(plan, record);
    return true;
  }

  function draft(store, plan, text, reviewed) {
    const record = store.get(plan);
    if (plan.entries[record.passed.length]?.type !== 'production') return false;
    record.draft = typeof text === 'string' ? text.slice(0, 600) : record.draft;
    record.reviewed = Boolean(reviewed && record.draft.trim());
    store.save(plan, record);
    return record.reviewed;
  }

  const complete = (store, plan) => store.get(plan).passed.length === plan.entries.length;

  function nextPlan(store, lang, level, unit, step) {
    if (level === 'A1') {
      const foundations = foundationPlan(lang);
      if (!complete(store, foundations)) return foundations;
    }
    const lesson = lessonPlan(lang, level, unit, step);
    return lesson && !complete(store, lesson) ? lesson : null;
  }


  const foreignScript = /[\p{Script=Han}\p{Script=Hiragana}\p{Script=Katakana}\p{Script=Hangul}]/u;
  function foreignText(text, lang, level) {
    const value = lang === 'ja' && level === 'A1' ? furigana(text) : { html: esc(text), missing: false };
    return '<span lang="' + lang + '">' + value.html + '</span>' +
      (value.missing ? '<small class="ped-reading-note">Os kanji sem anotação ainda não têm leitura neste apoio.</small>' : '');
  }

  function audioButton(text, lang, locale) {
    return '<button type="button" class="ped-audio" data-ped-audio="' + esc(text) + '" data-ped-locale="' +
      esc(locale || LOCALES[lang]) + '" aria-label="Ouvir ' + esc(text) + '">Ouvir</button>';
  }

  function readingBlock(lang, level, reading) {
    if (!reading || level === 'B2') return '';
    if (level === 'A1') return '<details class="ped-reading" open><summary>Apoio de leitura</summary><span>' + esc(reading) + '</span></details>';
    return '';
  }

  function modelReading(lang, level, text) {
    if (lang === 'ja' && level === 'A2' && han.test(text))
      return '<details class="ped-reading"><summary>Ver leitura em kana</summary><p>' + foreignText(text, lang, 'A1') + '</p></details>';
    return readingBlock(lang, level, readingFor(lang, text));
  }

  function examplesBlock(examples, lang, level) {
    return '<ul class="ped-examples">' + examples.map(([word, meaning, reading]) => (
      '<li><div class="ped-example"><strong>' + foreignText(word, lang, level) + '</strong>' +
      audioButton(word, lang) + '</div><p>' + esc(meaning) + '</p>' + readingBlock(lang, level, reading) + '</li>'
    )).join('') + '</ul>';
  }

  function referenceChart(lang) {
    if (lang === 'ja') {
      return '<div class="ped-chart"><table><caption>Hiragana e katakana</caption><thead><tr>' +
        '<th scope="col">Grupo</th><th scope="col">Hiragana</th><th scope="col">Katakana</th><th scope="col">Leitura</th></tr></thead><tbody>' +
        D.kana.map(([row, hira, kata, reading]) => '<tr><th scope="row">' + esc(row) + '</th><td lang="ja">' + esc(hira) +
          '</td><td lang="ja">' + esc(kata) + '</td><td>' + esc(reading) + '</td></tr>').join('') + '</tbody></table></div>';
    }
    if (lang === 'ko') return '<dl class="ped-jamo-chart">' + D.jamo.map(([label, terms]) =>
      '<div><dt>' + esc(label) + '</dt><dd lang="ko">' + esc(terms) + '</dd></div>').join('') + '</dl>';
    return '';
  }

  function bibliography(photo) {
    return '<details class="ped-credit"><summary>Crédito da fotografia</summary><p>' +
      '<a href="' + esc(photo.sourcePage) + '" target="_blank" rel="noopener noreferrer">' + esc(photo.title) + '</a> · ' +
      esc(photo.author) + ', ' + esc(photo.date) + ' · <a href="' + esc(photo.licenseURL) +
      '" target="_blank" rel="noopener noreferrer">CC0 1.0</a></p></details>';
  }

  function photoBlock(photo, failed, lazy = false) {
    return '<figure class="ped-photo" data-ped-photo="' + esc(photo.id) + '">' +
      (failed ? '' : '<img data-ped-image src="' + esc(photo.remoteURL) + '" alt="' + esc(photo.altPT) + '" width="272" height="148"' +
        (lazy ? ' loading="lazy"' : '') + ' referrerpolicy="no-referrer">') +
      '<figcaption data-ped-photo-fallback' + (failed ? '' : ' hidden') + '>' + esc(photo.altPT) +
      ' Use a descrição e a palavra para praticar.</figcaption>' + bibliography(photo) + '</figure>';
  }

  function support(lang, level, reference = '', fragments = null, extra = '') {
    if (!profileFor(lang, level)) return '';
    const reading = level === 'A1' && reference ? readingFor(lang, reference) : '';
    const chart = referenceChart(lang);
    const cards = D.foundations[lang];
    return '<details class="ped-support"><summary>Consultar fundamentos</summary><div class="ped-support-inner">' +
      (reading || fragments ? '<h3>Leitura da conversa</h3>' +
        (fragments ? examplesBlock(fragments, lang, level) : readingBlock(lang, level, reading)) : '') +
      (chart ? '<details><summary>' + (lang === 'ja' ? 'Tabela de kana' : 'Letras e blocos de hangul') + '</summary>' + chart + '</details>' : '') +
      cards.map(card => '<details><summary>' + esc(card.title) + '</summary><p>' + esc(card.note) +
        '</p>' + examplesBlock(card.examples, lang, 'A1') + '</details>').join('') + extra +
      '<p class="ped-audio-status" role="status" data-ped-audio-status></p></div></details>';
  }

  // Vocabulário ilustrado ligado só a termos curados presentes nos modelos reais.
  const photoById = id => D.images.find(photo => photo.id === id) || null;
  const latinLine = text => ' ' + String(text).normalize('NFKC').toLowerCase().replace(/[’'`]/g, ' ')
    .replace(/[^\p{L}\p{N}]+/gu, ' ').trim() + ' ';
  const hanOrDigit = /[\p{Script=Han}\p{N}]/u, hangulLetter = /\p{Script=Hangul}/u;
  function termPosition(lang, spec, text) {
    let best = -1;
    const keep = index => { if (index >= 0 && (best < 0 || index < best)) best = index; };
    if (!['ja', 'ko'].includes(lang)) {
      const line = latinLine(text);
      if (spec.exclude?.some(phrase => line.includes(latinLine(phrase)))) return -1;
      spec.terms.forEach(term => keep(line.indexOf(latinLine(term))));
      return best;
    }
    const raw = String(text).normalize('NFC');
    if (spec.exclude?.some(phrase => raw.includes(phrase))) return -1;
    for (const term of spec.terms) {
      for (let index = raw.indexOf(term); index >= 0; index = raw.indexOf(term, index + 1)) {
        const before = raw[index - 1] || '', after = raw[index + term.length] || '';
        const ok = lang === 'ko' ? !hangulLetter.test(before)
          : !(spec.isolated && (hanOrDigit.test(before) || hanOrDigit.test(after)));
        if (ok) { keep(index); break; }
      }
    }
    return best;
  }

  function visualEntry(lang, id) {
    const spec = D.visualVocabulary[lang]?.[id];
    const photo = photoById(id);
    return spec && photo ? { id, photo, word: spec.word, reading: spec.reading || '', meaning: D.visualMeanings[id], note: D.visualNotes[id] } : null;
  }

  function visualFor(lang, model) {
    const table = D.visualVocabulary[lang];
    if (!table || !model?.speak || !model?.gap) return null;
    const instruction = ['ja', 'ko'].includes(lang) ? gapInstructions.find(prefix => model.gap.reference.startsWith(prefix)) : null;
    const texts = [model.speak.reference, instruction ? model.gap.reference.slice(instruction.length) : model.gap.reference];
    for (const text of texts) {
      let found = null, position = -1;
      for (const id of Object.keys(table)) {
        const at = termPosition(lang, table[id], text);
        if (at >= 0 && (position < 0 || at < position)) { found = id; position = at; }
      }
      if (found) return visualEntry(lang, found);
    }
    return null;
  }

  // Checkpoints não recebem foto: a palavra poderia antecipar o gabarito.
  const lessonVisual = (plan, entry) =>
    plan?.kind === 'lesson' && !plan.checkpoint && !entry?.recall && entry?.model ? visualFor(plan.lang, entry.model) : null;

  function visualCard(lang, level, visual, failed, lazy) {
    return photoBlock(visual.photo, failed, lazy) +
      '<div class="ped-example"><strong>' + foreignText(visual.word, lang, level) + '</strong>' + audioButton(visual.word, lang) + '</div>' +
      '<p>' + esc(visual.meaning) + '. ' + esc(visual.note) + '</p>' +
      (visual.reading && ['ja', 'ko'].includes(lang) ? '<details class="ped-reading"' + (level === 'A1' ? ' open' : '') +
        '><summary>Apoio de leitura</summary><span>' + esc(visual.reading) + '</span></details>' : '');
  }

  function visualBlock(plan, visual, failed) {
    const html = '<div class="ped-visual" data-ped-visual="' + esc(visual.id) + '"><span class="ped-model-name">Palavra da fala</span>' +
      visualCard(plan.lang, plan.level, visual, failed, false) + '</div>';
    return ['A1', 'A2'].includes(plan.level) ? html
      : '<details class="ped-visual-support" data-ped-visual-support><summary>Ver a palavra ilustrada</summary>' + html + '</details>';
  }

  function glossary(lang, level, failedPhotos) {
    const entries = Object.keys(D.visualVocabulary[lang] || {}).map(id => visualEntry(lang, id)).filter(Boolean);
    if (!entries.length) return '';
    return '<details class="ped-glossary" data-ped-glossary><summary>Vocabulário ilustrado</summary><ul>' +
      entries.map(visual => '<li data-ped-glossary-word="' + esc(visual.id) + '">' +
        visualCard(lang, level, visual, failedPhotos.has(visual.photo.id), true) + '</li>').join('') + '</ul></details>';
  }

  const gapInstructions = [
    'Apresente a chuva como causa da interrupção, no registro de um aviso. ',
    'A loja tinha menos funcionários do que precisava. ',
    'Apresente o aviso só por cartazes como a causa provável. ',
    'Dê permissão para beber no local indicado. ',
    'Indique que a medição vem antes da avaliação. ',
    'Introduza o contraste entre as propostas com um conector entre as orações. ',
    'Apresente a duração da demonstração como um fator possível. ',
    'Indique que a fala não autoriza afirmar que já houve uma decisão. ',
    'Use a terminação adequada à classe da palavra e à forma de citação. ',
  ];

  function modelBlock(plan, entry) {
    const { speak, gap, brief } = entry.model;
    const { lang, level } = plan;
    const instruction = ['ja', 'ko'].includes(lang) ? gapInstructions.find(prefix => gap.reference.startsWith(prefix)) : null;
    const target = instruction ? gap.reference.slice(instruction.length) : gap.reference;
    const html = (entry.fragments ? '<div class="ped-breakdown"><h3>Leia a conversa em partes</h3>' +
      examplesBlock(entry.fragments, lang, level) + '</div>' : '') +
      '<div class="ped-model"><span class="ped-model-name">' + (entry.recall ? 'Modelo estudado' : 'Modelo da lição') + '</span>' +
      '<div class="ped-example"><strong>' + foreignText(speak.reference, lang, level) + '</strong>' +
      audioButton(speak.reference, lang, speak.locale) + '</div>' +
      '<p>' + esc(brief) + '</p>' + modelReading(lang, level, speak.reference) +
      '<details><summary>Como a fala funciona</summary><p class="ped-lines">' + esc(speak.explanation) + '</p></details></div>' +
      '<div class="ped-model"><span class="ped-model-name">Complete a mesma conversa</span><p>' + esc(gap.context) + '</p>' +
      (instruction ? '<p lang="pt-BR">' + esc(instruction.trim()) + '</p>' : '') +
      '<div class="ped-example"><strong>' + foreignText(target, lang, level) + '</strong>' +
      audioButton(target, lang, gap.locale) + '</div>' + modelReading(lang, level, target) +
      '<details><summary>Como a expressão entra na frase</summary><p class="ped-lines">' + esc(gap.explanation) + '</p></details></div>';
    return level === 'B2' ? '<details class="ped-model-support"><summary>Consultar os modelos da etapa</summary>' + html + '</details>' : html;
  }

  function profileBlock(plan, entry) {
    const { profile, lang, level } = plan;
    const html = '<div class="ped-model"><div class="ped-example"><strong>' + foreignText(profile.example, lang, level) +
      '</strong>' + audioButton(profile.example, lang) + '</div>' +
      (level === 'A1' ? '<p>' + esc(profile.translation) + '</p>' :
        '<details><summary>Ver tradução</summary><p>' + esc(profile.translation) + '</p></details>') +
      modelReading(lang, level, profile.example) + '<p>' + esc(profile.note) + '</p></div>';
    return level === 'B2' || entry.type === 'production'
      ? '<details class="ped-model-support"><summary>Consultar exemplo e explicação</summary>' + html + '</details>' : html;
  }

  function quizBlock(plan, entry, record) {
    const index = record.passed.length;
    const { question } = entry;
    const ok = record.pick !== null && correctChoice(plan, index, record.pick);
    const choices = optionsFor(plan, index).map((option, j) => {
      const chosen = record.pick === j;
      return '<button type="button" class="ped-option' + (chosen ? ok ? ' correct' : ' incorrect' : '') + '" data-ped-choose="' + j +
        '" aria-pressed="' + chosen + '"' + (ok || chosen ? ' disabled' : '') + '>' +
        (entry.model || foreignScript.test(option) ? '<span lang="' + plan.lang + '">' + esc(option) + '</span>' : esc(option)) + '</button>';
    }).join('');
    const [prompt, line] = question.prompt.split('\n');
    return '<section class="ped-practice" aria-labelledby="ped-question"><p class="ped-kicker">' +
      (entry.type === 'guided' ? 'Prática guiada' : 'Agora, tente por conta própria') + '</p>' +
      '<h3 id="ped-question">' + esc(prompt) + '</h3>' +
      (line ? '<p class="ped-gap">' + foreignText(line.replace(/____/g, '…'), plan.lang, plan.level) + '</p>' : '') +
      (entry.composition ? '<p class="ped-composition" data-ped-composition aria-label="Bloco em formação"><span lang="ko">' +
        esc(entry.composition.join(' + ') || '▢') + (entry.composition.length >= 2 ? ' → ' + composeHangul(entry.composition) : '') + '</span></p>' : '') +
      '<div class="ped-options" role="group" aria-labelledby="ped-question">' + choices + '</div>' +
      (record.pick === null ? '' : '<div class="ped-feedback ' + (ok ? 'correct' : 'incorrect') +
        '" role="status" tabindex="-1" data-ped-feedback="' + (ok ? 'correct' : 'incorrect') + '"><strong>' +
        (ok ? 'Isso mesmo.' : 'Tente outra opção.') + '</strong><p class="ped-lines">' + esc(question.feedback) + '</p></div>') +
      '<button type="button" class="primary ped-next" data-ped-next' + (ok ? '' : ' disabled') + '>Continuar</button></section>';
  }

  function productionBlock(plan, entry, record) {
    const criteria = plan.level === 'B2'
      ? 'Indiquei um mérito e uma ressalva, com linguagem apropriada à situação.'
      : 'Expressei uma ideia e liguei a ela uma razão ou consequência.';
    return '<section class="ped-practice" aria-labelledby="ped-production-title"><p class="ped-kicker">Sua própria resposta</p>' +
      '<h3 id="ped-production-title">' + esc(entry.prompt) + '</h3><p>Considere a situação desta etapa. Sua resposta fica neste navegador. Faça a sua própria revisão.</p>' +
      '<label for="ped-production">Rascunho em ' + esc(plan.lang.toUpperCase()) + '</label>' +
      '<textarea id="ped-production" name="production" data-ped-production lang="' + plan.lang +
      '" maxlength="600" rows="4" spellcheck="false">' + esc(record.draft) + '</textarea>' +
      '<label class="ped-self-review"><input type="checkbox" data-ped-self-review' + (record.reviewed ? ' checked' : '') + '>' + esc(criteria) + '</label>' +
      '<button type="button" class="primary ped-next" data-ped-next' + (record.reviewed ? '' : ' disabled') + '>Concluir preparação</button></section>';
  }

  function render(plan, record, courseName, failedPhotos = new Set()) {
    const stage = record.passed.length;
    const entry = plan.entries[stage];
    if (!entry) return '';
    const lesson = plan.kind === 'lesson';
    const title = lesson ? plan.checkpoint ? 'Retome o que aprendeu' : 'Prepare-se para a lição' : entry.card.title;
    const independent = !lesson && entry.type !== 'guided';
    const subheading = lesson ? plan.unit.title + ' · ' + plan.step.title
      : 'Fundamentos · ' + entry.ordinal + ' de ' + plan.cardCount + ' · ' + (independent ? 'Agora sem o modelo' : 'Com apoio');
    const { lang, level } = plan;
    let model = '';
    const cardPhoto = entry.card?.photo ? photoBlock(entry.card.photo, failedPhotos.has(entry.card.photo.id)) : '';
    if (entry.card && entry.type === 'guided') {
      model = '<p>' + esc(entry.card.note) + '</p>' + cardPhoto + examplesBlock(entry.card.examples, lang, level);
    } else if (entry.card) {
      // Recuperação independente: a palavra e a nota ficam recolhidas até a pessoa pedir.
      model = '<p class="ped-independent" data-ped-mode="independent">Responda de memória. Se precisar, abra o exemplo.</p>' + cardPhoto +
        '<details class="ped-review" data-ped-review><summary>Rever o exemplo</summary><p>' + esc(entry.card.note) + '</p>' +
        examplesBlock(entry.card.examples, lang, level) + '</details>';
    }
    if (entry.model) {
      const visual = lessonVisual(plan, entry);
      model = modelBlock(plan, entry) + (visual ? visualBlock(plan, visual, failedPhotos.has(visual.photo.id)) : '');
    }
    if (entry.profile) model = '<p class="ped-objective">' + esc(plan.profile.objective) + '</p>' + profileBlock(plan, entry);
    if (entry.summary) {
      const { title, phrase } = entry.summary;
      model = '<div class="ped-model"><span class="ped-model-name">Retomada · ' + esc(title) + '</span>' +
        (phrase ? '<div class="ped-example"><strong>' + foreignText(phrase, lang, level) + '</strong>' +
          audioButton(phrase, lang) + '</div>' : '') + '<p>Lembre quem falava e com que intenção.</p></div>' + model;
    }
    return '<section class="ped-screen" aria-labelledby="ped-title" data-ped-stage="' + stage +
      '" data-ped-plan="' + esc(plan.id) + '" data-ped-kind="' + plan.kind + '" data-ped-lang="' + lang +
      '" data-ped-level="' + level + '" data-ped-unit="' + esc(plan.unit?.id || '') + '" data-ped-step="' + esc(plan.step?.id || '') +
      '" data-ped-type="' + entry.type + '" data-ped-errors="' + record.errors + '">' +
      '<header class="ped-header"><button type="button" class="ped-back" data-ped-back>← Voltar</button>' +
      '<p class="ped-kicker">' + esc(courseName) + ' · ' + level + '</p>' +
      '<h2 id="ped-title" data-screen-title tabindex="-1">' + esc(title) + '</h2><p>' + esc(subheading) + '</p></header>' +
      (lesson && entry.model && !plan.checkpoint ? '<p class="ped-objective">' + esc(plan.unit.objective) + '</p>' : '') +
      model + '<p class="ped-audio-status" role="status" data-ped-audio-status></p>' +
      (entry.type === 'production' ? productionBlock(plan, entry, record) : quizBlock(plan, entry, record)) +
      support(lang, level, '', null, lesson && !plan.checkpoint ? glossary(lang, level, failedPhotos) : '') + '</section>';
  }


  function attach(scene, { win, getPlan, getLanguage, onBack, onUpdate, beforeAudio, store }) {
    let status = null, composing = false;
    const failedPhotos = new Set();
    const player = win.AcclivitasAudio.createPlayer({
      win, neural: 'off',
      onChange(state) {
        if (!status?.isConnected) return;
        status.textContent = state.status === 'loading' ? 'Preparando o áudio…'
          : state.status === 'playing' ? 'Reproduzindo.' : ['fallback', 'unavailable'].includes(state.status)
            ? 'Voz indisponível neste idioma. Use a frase em texto.' : state.notice || '';
      },
    });

    scene.addEventListener('error', event => {
      const image = event.target;
      if (!image.matches?.('[data-ped-image]')) return;
      const figure = image.closest('[data-ped-photo]');
      failedPhotos.add(figure.dataset.pedPhoto);
      image.hidden = true;
      figure.querySelector('[data-ped-photo-fallback]').hidden = false;
    }, true);

    scene.addEventListener('click', event => {
      const button = event.target.closest('[data-ped-audio],[data-ped-choose],[data-ped-next],[data-ped-back]');
      if (!button) return;
      if (button.matches('[data-ped-audio]')) {
        const { code } = getLanguage();
        if (button.dataset.pedLocale.split('-')[0] !== code) return;
        beforeAudio?.();
        if (status) status.textContent = '';
        status = (button.closest('.ped-support') || button.closest('.ped-screen'))?.querySelector('[data-ped-audio-status]');
        player.play({
          key: code + ':' + button.dataset.pedAudio, text: button.dataset.pedAudio,
          locale: button.dataset.pedLocale,
        });
        return;
      }
      const plan = getPlan();
      if (composing) return;
      if (button.matches('[data-ped-back]')) { onBack(); return; }
      if (!plan) return;
      const visible = button.closest('[data-ped-stage]');
      if (visible?.dataset.pedPlan !== plan.id || Number(visible.dataset.pedStage) !== store.get(plan).passed.length) {
        onUpdate('[data-screen-title]');
        return;
      }
      if (button.matches('[data-ped-choose]')) {
        if (choose(store, plan, Number(button.dataset.pedChoose))) onUpdate('[data-ped-feedback]');
      } else if (next(store, plan)) onUpdate('[data-screen-title]');
    });

    function syncDraft(event) {
      if (!event.target.matches('[data-ped-production],[data-ped-self-review]')) return;
      const plan = getPlan();
      if (!plan) return;
      const field = scene.querySelector('[data-ped-production]');
      const check = scene.querySelector('[data-ped-self-review]');
      const nextButton = scene.querySelector('[data-ped-next]');
      if (event.target === field) check.checked = false;
      nextButton.disabled = !draft(store, plan, field.value, check.checked);
    }
    scene.addEventListener('input', syncDraft);
    scene.addEventListener('change', syncDraft);
    scene.addEventListener('compositionstart', event => {
      if (event.target.matches('[data-ped-production]')) composing = true;
    });
    scene.addEventListener('compositionend', event => {
      if (!event.target.matches('[data-ped-production]')) return;
      composing = false;
      syncDraft(event);
    });
    scene.addEventListener('focusout', event => {
      if (event.target.matches('[data-ped-production]')) composing = false;
    });
    return { stop: () => player.stop(), isComposing: () => composing, failedPhotos };
  }

  root.AcclivitasPedagogy = Object.freeze({
    KEY, profileFor, foundationPlan, lessonPlan, nextPlan, optionsFor, complete, createStore,
    choose, next, draft, furigana, readingFor, foreignText, composeHangul, support, render, attach,
    visualFor, lessonVisual,
  });
})(typeof window === 'object' ? window : globalThis);
