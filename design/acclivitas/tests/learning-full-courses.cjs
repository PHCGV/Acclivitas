// Cursos autorais completos da prévia (francês, italiano, alemão, japonês e coreano A1–B2): fontes reais e HTML completo.
// FR e IT começam com o piloto da semente; DE, JA e KO validam a primeira unidade do A1 como autoral.
// Run with Node and Playwright available through NODE_PATH (see docs/continuidade-beta-ios.md):
//   node --test design/acclivitas/tests/learning-full-courses.cjs
// (1) Estrutura integral em vm: carrega a cadeia de scripts do próprio HTML (sementes → biblioteca → content/*.js →
//     learning-courses.js → learning-progress.js) e valida TODAS as unidades/itens, a fonte de dados pura e o compilador.
// (2) Navegador: abre a página real (sem fixture) e, para CADA curso completo, percorre amostras reais de cada nível,
//     avanço 3/5 · 4/5, checkpoint → unidade seguinte, retomada, isolamento entre cursos, a última unidade do B2 e o
//     encaixe em 390 e 320 px.
// Validação estrutural não é revisão linguística: o conteúdo continua com revisão humana de idioma pendente.
const { test, before, after } = require('node:test');
const assert = require('node:assert/strict');
const { completeTeaching } = require('./pedagogy-test-helpers.cjs');
const { chromium } = require('playwright');
const { pathToFileURL } = require('node:url');
const path = require('node:path');
const fs = require('node:fs');
const vm = require('node:vm');

const PREVIEW = path.resolve(__dirname, '../previews');
const PAGE = path.join(PREVIEW, 'welcome-motion-prototype.html');
const BASE = pathToFileURL(PAGE).href;
const PREFIX = 'acclivitas.preview.lessonAttempt.v1';
const PROGRESS = 'acclivitas.preview.trailProgress.v1';
const SELECTION = 'acclivitas.preview.courseSelection.v1';
const UNITS_KEY = 'acclivitas.preview.courseUnits.v1';
const LEVELS = ['A1', 'A2', 'B1', 'B2'];
const KINDS = ['CHOICE', 'GAP', 'LISTEN', 'SPEAK', 'TEXT'];
const LOAD_TIMEOUT = 30000;
const json = value => JSON.parse(JSON.stringify(value)); // traz valores do realm vm para o do teste
const pad = n => String(n).padStart(2, '0');
const words = value => value.split(/\s+/).filter(Boolean).length;
// Letras dos três sistemas de escrita (inclui 々 e ー) e números; pontuação e espaços ficam fora.
const japaneseLength = value => [...value].filter(ch => /\p{N}/u.test(ch) ||
  (/\p{L}/u.test(ch) && /[\p{Script_Extensions=Han}\p{Script_Extensions=Hiragana}\p{Script_Extensions=Katakana}]/u.test(ch))).length;

// Cursos completos cobertos por esta suíte. hasPilot: a primeira unidade do A1 vem da semente (só FR e IT).
const COURSES = [
  { lang: 'fr', locale: 'fr-FR', name: 'Francês', endonym: 'Français', data: 'french-a1-b2-data.js', loader: 'french-a1-b2.js', counts: { A1: 12, A2: 12, B1: 24, B2: 24 }, first: 'fr-a1-p01', hasPilot: true },
  { lang: 'it', locale: 'it-IT', name: 'Italiano', endonym: 'Italiano', data: 'italian-a1-b2-data.js', loader: 'italian-a1-b2.js', counts: { A1: 12, A2: 12, B1: 24, B2: 24 }, first: 'it-a1-p01', hasPilot: true },
  { lang: 'de', locale: 'de-DE', name: 'Alemão', endonym: 'Deutsch', data: 'german-a1-b2-data.js', loader: 'german-a1-b2.js', counts: { A1: 12, A2: 12, B1: 24, B2: 24 }, first: 'de-a1-u01', hasPilot: false },
  { lang: 'ja', locale: 'ja-JP', name: 'Japonês', endonym: '日本語', data: 'japanese-a1-b2-data.js', loader: 'japanese-a1-b2.js', counts: { A1: 12, A2: 12, B1: 24, B2: 24 }, first: 'ja-a1-u01', hasPilot: false },
  { lang: 'ko', locale: 'ko-KR', name: 'Coreano', endonym: '한국어', data: 'korean-a1-b2-data.js', loader: 'korean-a1-b2.js', counts: { A1: 12, A2: 12, B1: 24, B2: 24 }, first: 'ko-a1-u01', hasPilot: false },
];
const FULL = COURSES.map(c => c.lang);
// 200 EN/ES (semente) + 5 × 1.800 (FR, IT, DE, JA e KO).
const PREVIEW_TOTAL = { units: 368, steps: 1840, items: 9200 };

// Cadeia de scripts na ordem do HTML, até learning-progress.js (o áudio e a interface ficam para o navegador).
const HTML = fs.readFileSync(PAGE, 'utf8');
const SRCS = [...HTML.replace(/<!--[\s\S]*?-->/g, '').matchAll(/<script src="([^"]+)"><\/script>/g)].map(m => m[1]);
const CHAIN = SRCS.slice(0, SRCS.indexOf('learning-progress.js') + 1);
function loadChain(srcs = CHAIN) {
  const scope = { window: {} };
  vm.createContext(scope);
  for (const src of srcs) vm.runInContext(fs.readFileSync(path.resolve(PREVIEW, src), 'utf8'), scope, { filename: src });
  return scope.window;
}
const W = loadChain();
const TRACKS = json(W.coursePreviewTracks);
const seedScope = { window: {} };
vm.runInNewContext(fs.readFileSync(path.join(PREVIEW, 'learning-unit-content.js'), 'utf8'), seedScope);
const SEED = json(seedScope.window.coursePreviewUnits);

// Lê a fonte autoral como dado: comentários de cabeçalho, a inicialização do espaço de nomes e UM literal JSON.
function pureData(file, lang) {
  const source = fs.readFileSync(path.resolve(__dirname, '../content', file), 'utf8').replace(/\r\n/g, '\n');
  const body = source.replace(/^(?:\/\/[^\n]*\n)+/, '');
  const head = `window.AcclivitasAuthoringData = window.AcclivitasAuthoringData || {};\nwindow.AcclivitasAuthoringData.${lang} = `;
  assert.ok(body.startsWith(head), `${file}: só a inicialização e a atribuição do literal`);
  const literal = body.slice(head.length).replace(/;\s*$/, '');
  assert.ok(/;\s*$/.test(body) && !/^\s*$/.test(literal), `${file}: termina na atribuição`);
  return JSON.parse(literal); // falha se houver função, laço, expressão ou comentário dentro dos dados
}

// Itens autorais (arrays) na ordem dos itens compilados, para comparar gabarito e alternativas com a fonte.
function authored(raw) {
  if (raw.steps) return raw.steps.map(step => step.items.map(item => ({ C: () => ({ list: item[4], index: item[5] }), L: () => ({ list: item[4], index: item[5] }), G: () => ({ bank: item[3], answer: item[4] }) })[item[0]]?.() || null));
  return raw.scenes.map(scene => [{ list: scene.c[1], index: scene.c[2] }, { list: scene.l[2], index: scene.l[3] }, { bank: scene.g[1], answer: scene.g[2] }, null, null]);
}
const bankOf = item => item.prompt.split('\n')[0].match(/Banco:\s*(.+)$/)[1].split(' · ');

test('preview collection: seven courses, 368 units, 1840 steps and 9200 activities; 250 seed activities stay intact', () => {
  let units = 0, steps = 0, items = 0;
  for (const byLevel of Object.values(TRACKS)) for (const list of Object.values(byLevel)) for (const unit of list) {
    units++; steps += unit.steps.length; items += unit.steps.reduce((n, step) => n + step.items.length, 0);
  }
  assert.deepEqual({ units, steps, items }, PREVIEW_TOTAL);
  let seedItems = 0;
  for (const [lang, byLevel] of Object.entries(SEED)) for (const [level, unit] of Object.entries(byLevel)) {
    assert.equal(JSON.stringify(TRACKS[lang][level][0]), JSON.stringify(unit), `${lang}/${level}: primeira unidade idêntica à semente`);
    seedItems += unit.steps.reduce((n, step) => n + step.items.length, 0);
    if (!FULL.includes(lang)) assert.equal(TRACKS[lang][level].length, 1, `${lang}/${level}: sem unidades novas nesta etapa`);
    else assert.ok(TRACKS[lang][level].length > 1, `${lang}/${level}: curso completo depois da semente`);
  }
  assert.equal(seedItems, 250);
  assert.deepEqual(Object.keys(TRACKS).filter(lang => LEVELS.every(level => TRACKS[lang][level]?.length === 1)).sort(), ['en', 'es']);
  assert.deepEqual(Object.keys(TRACKS).sort(), ['de', 'en', 'es', 'fr', 'it', 'ja', 'ko']);
  assert.deepEqual(Object.keys(SEED).sort(), ['en', 'es', 'fr', 'it']);
  for (const { lang, hasPilot, first } of COURSES) {
    assert.equal(Object.hasOwn(SEED, lang), hasPilot, `${lang}: piloto na semente = ${hasPilot}`);
    assert.equal(TRACKS[lang].A1[0].id, first, `${lang}: primeira unidade do A1`);
  }
  assert.deepEqual(json(W.AcclivitasCourses.list().map(c => [c.code, c.levels.join(' '), c.pilot])),
    [['en', 'A1 A2 B1 B2', false], ['es', 'A1 A2 B1 B2', false], ['fr', 'A1 A2 B1 B2', false], ['it', 'A1 A2 B1 B2', false], ['de', 'A1 A2 B1 B2', false], ['ja', 'A1 A2 B1 B2', false], ['ko', 'A1 A2 B1 B2', false]]);
  assert.deepEqual(json(['namePt', 'endonym', 'greeting', 'sample'].map(key => W.AcclivitasCourses.get('de')[key])), ['Alemão', 'Deutsch', 'Hallo!', 'Hallo.']);
  assert.deepEqual(json(['namePt', 'endonym', 'greeting', 'sample'].map(key => W.AcclivitasCourses.get('ja')[key])), ['Japonês', '日本語', 'こんにちは！', 'こんにちは。']);
  // Cada curso completo tem a sua própria fonte e proveniência; nenhuma unidade é compartilhada entre idiomas.
  assert.equal(new Set(COURSES.map(c => TRACKS[c.lang].A1[1].provenance.id)).size, COURSES.length);
  const allIds = COURSES.flatMap(c => LEVELS.flatMap(level => TRACKS[c.lang][level].map(unit => unit.id)));
  assert.equal(new Set(allIds).size, allIds.length, 'IDs de unidade únicos entre cursos');
  assert.equal(W.AcclivitasLibrary.isClosed(), true);
  // Ordem real do HTML: biblioteca → compilador → dados → carregador → registro.
  const at = src => SRCS.indexOf(src);
  for (const { data, loader } of COURSES)
    assert.ok(at('learning-course-library.js') < at('../content/course-authoring.js') && at('../content/course-authoring.js') < at(`../content/${data}`) && at(`../content/${data}`) < at(`../content/${loader}`) && at(`../content/${loader}`) < at('learning-courses.js'), `${loader}: ordem de carga`);
});

for (const course of COURSES) {
  test(`${course.lang}: every unit and activity is complete, traceable and answerable (${Object.values(course.counts).join('/')})`, () => {
    const track = TRACKS[course.lang], ids = new Set(), prompts = new Set(), titles = new Set(), objectives = new Set();
    assert.deepEqual(Object.fromEntries(LEVELS.map(level => [level, track[level].length])), course.counts);
    assert.equal(track.A1[0].id, course.first);
    let total = 0, ownUnits = 0;
    for (const level of LEVELS) track[level].forEach((unit, u) => {
      // Só em FR/IT a primeira unidade do A1 é o piloto, validado pela semente.
      const own = !(course.hasPilot && level === 'A1' && u === 0);
      if (own) ownUnits++;
      const where = `${course.lang}/${level} ${unit.id}`;
      assert.ok(!titles.has(unit.title), `${where}: título repetido`); titles.add(unit.title);
      if (own) {
        assert.equal(unit.id, `${course.lang}-${level.toLowerCase()}-u${pad(level === 'A1' ? u + 1 : u + 1)}`, where);
        const prov = unit.provenance;
        assert.match(prov.authorship, /original.*Acclivitas/i, where);
        assert.deepEqual(prov.externalTextSources, [], where);
        assert.match(prov.editorialStatus, /revisão humana de idioma pendente/, where);
        assert.doesNotMatch(prov.license, /CC BY|CC0|Creative Commons|domínio público/i, `${where}: nenhuma licença aberta inventada`);
        assert.match(unit.description, /revisão humana de idioma pendente.*não certifica nível do QECR/, where);
        assert.ok(unit.objective.length >= 30 && unit.description.startsWith(unit.objective), where);
        assert.ok(!objectives.has(unit.objective), `${where}: objetivo repetido`); objectives.add(unit.objective);
      }
      assert.equal(unit.steps.length, 5, where);
      const contexts = new Set(), texts = [];
      unit.steps.forEach((step, s) => {
        assert.equal(step.id, `${unit.id}:${s}`);
        assert.equal(step.kind, s === 4 ? 'checkpoint' : 'lesson');
        assert.equal(step.title, s === 4 ? 'Checkpoint' : `Lição ${s + 1}`);
        assert.equal(step.items.length, 5);
        assert.deepEqual([...new Set(step.items.map(i => i.kind))].sort(), KINDS, `${step.id}: cinco formatos`);
        step.items.forEach((item, i) => {
          const at = item.id;
          total++;
          assert.ok(!ids.has(item.id) && !prompts.has(item.prompt), `${at}: id/enunciado repetido`);
          ids.add(item.id); prompts.add(item.prompt); contexts.add(item.context);
          assert.equal(item.locale, course.locale, at);
          assert.equal(item.provenance, unit.provenance.id, at);
          assert.equal(item.editorialStatus, unit.provenance.editorialStatus, at);
          assert.ok(item.explanation.length >= 40 && item.helpPt.length >= 20, `${at}: explicação e pista em português`);
          if (!own) return;
          assert.equal(item.id, `${unit.id}-${s === 4 ? 'cp' : `l${s + 1}`}-0${i + 1}`);
          assert.ok(Array.isArray(item.accepted) && item.accepted.length > 0, at);
          if (item.options) {
            assert.ok(['CHOICE', 'LISTEN'].includes(item.kind), at);
            assert.equal(item.options.length, 4, at);
            assert.equal(new Set(item.options).size, 4, `${at}: alternativas distintas`);
            if (course.lang === 'ja') assert.ok(item.options.every(value => value.length <= 400), `${at}: alternativas com até 400 caracteres`);
            assert.ok(Number.isInteger(item.correctIndex) && item.correctIndex >= 0 && item.correctIndex < 4, at);
            assert.equal(item.options[item.correctIndex], item.accepted[0], at);
            assert.equal(item.reference, item.kind === 'CHOICE' ? item.accepted[0] : item.speakText, at);
            if (item.kind === 'CHOICE') texts.push(item.prompt.split('\n')[1]);
          } else {
            assert.ok(['GAP', 'TEXT', 'SPEAK'].includes(item.kind), at);
            for (const value of [item.reference, ...item.accepted]) assert.ok(value.trim() && value.length <= 400, `${at}: resposta digitável 1–400 caracteres`);
          }
          if (item.kind === 'LISTEN' || item.kind === 'SPEAK') assert.ok(item.speakText && item.speakText === item.reference, `${at}: speakText`);
          if (item.kind === 'GAP') {
            const [head, sentence, extra] = item.prompt.split('\n');
            assert.equal(extra, undefined, `${at}: banco na 1ª linha e frase na última`);
            assert.equal(sentence.split('____').length, 2, `${at}: uma lacuna`);
            assert.ok(bankOf(item).includes(item.accepted[0]) && bankOf(item).length === 4, `${at}: banco de 4 com a resposta`);
            const rest = sentence.replace('____', ' ').toLowerCase(), answer = item.accepted[0].toLowerCase();
            const instruction = head.split('Banco:')[0].toLowerCase();
            // Partículas curtas podem coincidir com letras da instrução em português; procurar a expressão inteira.
            assert.ok(answer.length < 4 || !new RegExp(`(^|[^\\p{L}])${answer.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}($|[^\\p{L}])`, 'u').test(instruction), `${at}: instrução não revela a resposta`);
            assert.ok(answer.length < 4 || !new RegExp(`(^|[^\\p{L}])${answer.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}($|[^\\p{L}])`, 'u').test(rest), `${at}: a frase não revela a resposta`);
            const completed = sentence.replace('____', item.accepted[0]);
            assert.equal(/['’]$/.test(item.accepted[0]) ? completed.replace(/(['’])[ \t]+(?=\p{L})/u, '$1') : completed, item.reference, `${at}: frase completa`);
          }
          if (item.kind === 'TEXT') {
            const [instruction, body] = item.prompt.split('\n');
            if (course.lang === 'ja') assert.match(instruction, /trecho/i, `${at}: instrução própria para copiar um trecho`);
            if (own && /^Copie do texto/.test(instruction)) {
              const raw = W.AcclivitasAuthoringData[course.lang].levels[level].find(source => source.id === unit.id);
              const sourceAnswers = raw.scenes ? raw.scenes[s].t[2] : raw.steps[s].items[i][5];
              for (const value of sourceAnswers) assert.ok(body.includes(value), `${at}: resposta autoral "${value}" está literalmente no texto`);
              assert.deepEqual(item.accepted, json(W.AcclivitasAuthoring.variants(sourceAnswers)), `${at}: variantes de digitação derivam das respostas autorais`);
            }
          }
        });
      });
      if (!own) return;
      assert.ok(contexts.size >= 5, `${where}: pelo menos cinco contextos`);
      if (course.lang === 'ja') {
        const lengths = texts.map(japaneseLength);
        assert.equal(lengths.length, 5, `${where}: um texto por cena`);
        if (level === 'B1') assert.ok(lengths.every(n => n >= 60), `${where}: 60+ caracteres significativos em cada cena (${lengths})`);
        if (level === 'B2') assert.ok(lengths.filter(n => n >= 120).length >= 3, `${where}: 120+ caracteres significativos em pelo menos três cenas (${lengths})`);
      } else {
        const longest = Math.max(...texts.map(words));
        if (level === 'B1') assert.ok(longest >= 15, `${where}: texto B1 com 15+ palavras (${longest})`);
        if (course.lang === 'ko' && level === 'B1') {
          // Coreano: piso por cena (espaços naturais), não apenas no texto mais longo.
          const lengths = texts.map(words);
          assert.equal(lengths.length, 5, `${where}: um texto por cena`);
          assert.ok(lengths.every(n => n >= 15), `${where}: 15+ palavras coreanas em cada cena B1 (${lengths})`);
        }
        if (level === 'B2') {
          assert.ok(longest >= 30, `${where}: texto B2 com 30+ palavras (${longest})`);
          assert.ok(texts.filter(t => words(t) >= 30).length >= 3, `${where}: leitura contextual em várias etapas`);
        }
      }
    });
    assert.equal(total, Object.values(course.counts).reduce((a, b) => a + b, 0) * 25);
    // Unidades autorais validadas integralmente: 71 em FR/IT e 72 em DE/JA.
    assert.equal(ownUnits, Object.values(course.counts).reduce((a, b) => a + b, 0) - (course.hasPilot ? 1 : 0));
    if (!course.hasPilot) assert.equal(W.AcclivitasAuthoringData[course.lang].levels.A1[0].id, `${course.lang}-a1-u01`, 'a fonte começa em u01');
  });

  test(`${course.lang}: the static source is pure JSON data and the compiler is deterministic, only reorders options and keeps every answer`, () => {
    const data = pureData(course.data, course.lang);
    const registered = json(W.AcclivitasAuthoringData[course.lang]);
    assert.deepEqual(registered, data, 'o navegador recebe exatamente o literal da fonte');
    const input = json(data), before = JSON.stringify(input);
    const compile = W.AcclivitasAuthoring.compileCourse;
    const first = json(compile(course.lang, input)), second = json(compile(course.lang, json(data)));
    assert.equal(JSON.stringify(first), JSON.stringify(second), 'compilar duas vezes dá o mesmo resultado, inclusive a ordem');
    assert.equal(JSON.stringify(input), before, 'o objeto passado ao compilador não é alterado');
    const expectedMetadata = { pilot: false, note: 'Conteúdo original; revisão humana de idioma pendente.' };
    if (course.lang === 'de') Object.assign(expectedMetadata, { namePt: 'Alemão', endonym: 'Deutsch', greeting: 'Hallo!', sample: 'Hallo.' });
    if (course.lang === 'ja') Object.assign(expectedMetadata, { namePt: 'Japonês', endonym: '日本語', greeting: 'こんにちは！', sample: 'こんにちは。' });
    if (course.lang === 'ko') Object.assign(expectedMetadata, { namePt: 'Coreano', endonym: '한국어', greeting: '안녕하세요!', sample: '안녕하세요.' });
    assert.deepEqual(first.metadata, expectedMetadata);
    // FR/IT registram as unidades compiladas depois do piloto; em DE/JA a trilha começa na primeira unidade compilada.
    for (const level of LEVELS) assert.equal(JSON.stringify(first.levels[level]), JSON.stringify(TRACKS[course.lang][level].slice(course.hasPilot && level === 'A1' ? 1 : 0)), `${level}: mesmas unidades registradas${course.hasPilot ? ', depois do piloto' : ''}`);

    // Gabarito da fonte preservado após a permutação; as quatro posições aparecem, também quando a fonte põe a correta primeiro.
    const positions = new Set(), fromFirst = new Set(), gapSlots = new Set();
    let reordered = 0;
    for (const level of LEVELS) data.levels[level].forEach((raw, u) => {
      const source = authored(raw), unit = first.levels[level][u];
      unit.steps.forEach((step, s) => step.items.forEach((item, i) => {
        const src = source[s][i];
        if (!src) return;
        if (item.options) {
          assert.deepEqual([...item.options].sort(), [...src.list].sort(), `${item.id}: mesmas alternativas`);
          assert.equal(item.options[item.correctIndex], src.list[src.index], `${item.id}: mesma resposta correta`);
          positions.add(item.correctIndex);
          if (src.index === 0) fromFirst.add(item.correctIndex);
          if (item.options.some((o, k) => o !== src.list[k])) reordered++;
        } else if (item.kind === 'GAP') {
          const bank = bankOf(item), answer = Array.isArray(src.answer) ? src.answer[0] : src.answer;
          assert.deepEqual([...bank].sort(), [...src.bank].sort(), `${item.id}: mesmo banco`);
          assert.equal(item.accepted[0], answer, `${item.id}: mesma resposta`);
          gapSlots.add(bank.indexOf(answer));
        }
      }));
    });
    assert.deepEqual([...positions].sort(), [0, 1, 2, 3]);
    assert.deepEqual([...fromFirst].sort(), [0, 1, 2, 3]);
    assert.deepEqual([...gapSlots].sort(), [0, 1, 2, 3]);
    assert.ok(reordered > 0);
  });
}

test('GAP references join elided expressions and preserve spaces for complete words', () => {
  const data = pureData('french-a1-b2-data.js', 'fr');
  const examples = [
    ["Elle propose ____ ajouter un exemple.", "d'", "Elle propose d'ajouter un exemple."],
    ["Elle propose ____\t  ajouter un exemple.", 'd’', 'Elle propose d’ajouter un exemple.'],
    ["Il confirme ____ une salle est libre.", "qu'", "Il confirme qu'une salle est libre."],
    ["Il demande ____ confirmer sa venue.", 'de', 'Il demande de confirmer sa venue.'],
    ["L'ami propose ____ ajouter un exemple.", "d'", "L'ami propose d'ajouter un exemple."],
  ];
  for (const [sentence, answer, expected] of examples) {
    const unit = json(data.levels.B1[0]);
    unit.scenes[0].g = [sentence, [answer, 'dont', 'sur', 'avec'], answer, 'A forma escolhida conecta os elementos da frase com a construção adequada.'];
    const course = { ...json(data), unitCounts: { B1: 1 }, levels: { B1: [unit] } };
    const item = W.AcclivitasAuthoring.compileCourse('fr', course).levels.B1[0].steps[0].items.find(item => item.kind === 'GAP');
    assert.equal(item.reference, expected);
    assert.equal(item.accepted[0], answer);
  }
});

test('Japanese B2 checkpoints: all 24 CHOICE items keep their own authored Portuguese hint instead of the default one', () => {
  const data = pureData('japanese-a1-b2-data.js', 'ja');
  const DEFAULT_HINT = 'Releia o texto com calma e localize a frase que responde exatamente à pergunta.';
  assert.equal(data.levels.B2.length, 24);
  assert.equal(TRACKS.ja.B2.length, 24);
  const hints = new Set();
  data.levels.B2.forEach((raw, u) => {
    const at = `ja/B2/u${pad(u + 1)} checkpoint`;
    const unit = TRACKS.ja.B2[u];
    assert.equal(unit.id, raw.id, `${at}: unidade compilada na mesma ordem da fonte`);
    const c = raw.scenes[4].c;
    assert.equal(c.length, 5, `${at}: c tem cinco posições, a última é a pista`);
    assert.equal(typeof c[4], 'string', `${at}: pista própria é texto`);
    assert.ok(c[4].trim().length >= 20, `${at}: pista própria com 20+ caracteres`);
    assert.notEqual(c[4].trim(), DEFAULT_HINT, `${at}: não repete a pista padrão`);
    const item = unit.steps[4].items.find(item => item.kind === 'CHOICE');
    assert.ok(item, `${at}: CHOICE compilado`);
    assert.equal(item.helpPt, c[4], `${at}: CHOICE compilado usa a pista autoral`);
    assert.notEqual(item.helpPt, DEFAULT_HINT, `${at}: CHOICE compilado sem pista padrão`);
    hints.add(c[4]);
  });
  assert.equal(hints.size, 24, '24 pistas distintas');
});

test('the compiler rejects broken authoring input with its location and registers nothing', () => {
  const data = pureData('french-a1-b2-data.js', 'fr');
  const compile = W.AcclivitasAuthoring.compileCourse;
  const unit = json(data.levels.B1[0]);
  assert.ok(unit.scenes, 'B1 usa o esquema compacto de cenas');
  const course = mutate => { const copy = json({ ...data, unitCounts: { B1: 1 }, levels: { B1: [json(unit)] } }); mutate(copy, copy.levels.B1[0]); return copy; };
  assert.equal(json(compile('fr', course(() => {}))).levels.B1.length, 1, 'controle: a unidade isolada compila');
  const cases = [
    [(c, u) => { u.scenes[0].c[2] = 4; }, /índice correto/],
    [(c, u) => { u.scenes[1].c[1][1] = u.scenes[1].c[1][0]; }, /quatro alternativas distintas/],
    [(c, u) => { u.scenes[2].g = ['Je voudrais ____, je voudrais vraiment.', ['voudrais', 'peux', 'dois', 'sais'], 'voudrais', 'Justificativa suficiente.']; }, /revela a resposta/],
    [(c, u) => { u.scenes[2].g[0] = u.scenes[2].g[0].replace('____', '...'); }, /exatamente uma lacuna/],
    [(c, u) => { u.scenes[3].t = ['Escreva a frase pedida.', 'Pergunta?', ['x'.repeat(401)], 'Justificativa suficiente.']; }, /mais de 400/],
    [(c, u) => { u.scenes[3].t = ['copyN', 'Pergunta?', ['expression absente du texte'], 'Justificativa suficiente.']; }, /precisa estar no texto/],
    [(c, u) => { u.scenes.pop(); }, /cinco etapas/],
    [(c, u) => { u.id = 'fr-a1-u99'; }, /iniciado por fr-b1-/],
    [c => { c.provenance.editorialStatus = 'revisado'; }, /revisão humana de idioma pendente/],
    [c => { c.provenance.externalTextSources = ['corpus']; }, /externalTextSources vazio/],
    [c => { c.unitCounts.B1 = 2; }, /esperadas 2 unidades/],
    [c => { c.levels.C1 = []; c.unitCounts.C1 = 0; }, /fora de A1–B2/],
  ];
  for (const [mutate, error] of cases) assert.throws(() => compile('fr', course(mutate)), error);
  const twice = course(c => { c.unitCounts.B1 = 2; c.levels.B1.push(json(unit)); });
  assert.throws(() => compile('fr', twice), /repetido/);
});

test('Italian GAP references join elided articles/prepositions and keep spaces for full words; foreign unit ids are refused', () => {
  const data = pureData('italian-a1-b2-data.js', 'it');
  const compile = W.AcclivitasAuthoring.compileCourse;
  const single = unit => ({ ...json(data), unitCounts: { B1: 1 }, levels: { B1: [unit] } });
  const examples = [
    ['Abbiamo parlato ____ esame finale.', "dell'", "Abbiamo parlato dell'esame finale."],
    ['Ho lasciato ____\t  ombrello in macchina.', 'l’', 'Ho lasciato l’ombrello in macchina.'],
    ['Cerco ____ amica di Marta.', "un'", "Cerco un'amica di Marta."],
    ['Domani vado ____ stazione con Marta.', 'alla', 'Domani vado alla stazione con Marta.'],
  ];
  for (const [sentence, answer, expected] of examples) {
    const unit = json(data.levels.B1[0]);
    assert.ok(unit.scenes, 'B1 italiano usa o esquema compacto de cenas');
    unit.scenes[0].g = [sentence, [answer, 'nel', 'sul', 'col'], answer, 'A forma escolhida liga o artigo ou a preposição à palavra seguinte da frase.'];
    const item = compile('it', single(unit)).levels.B1[0].steps[0].items.find(item => item.kind === 'GAP');
    assert.equal(item.reference, expected);
    assert.equal(item.accepted[0], answer);
  }
  assert.equal(json(compile('it', single(json(data.levels.B1[0])))).levels.B1.length, 1, 'controle: a unidade isolada compila');
  const foreign = json(data.levels.B1[0]); foreign.id = 'fr-b1-u01';
  assert.throws(() => compile('it', single(foreign)), /iniciado por it-b1-/);
});

let browser;
before(async () => { browser = await chromium.launch({ headless: true }); });
after(async () => { await browser?.close(); });

const seedOnce = seeds => {
  if (sessionStorage.getItem('seeded')) return;
  sessionStorage.setItem('seeded', '1');
  for (const [key, value] of Object.entries(seeds)) localStorage.setItem(key, value);
};
async function open({ width = 390, height = 844, scene = 'languages', init = [] } = {}) {
  const context = await browser.newContext({ viewport: { width, height }, reducedMotion: 'reduce' });
  for (const [script, arg] of init) await context.addInitScript(script, arg);
  const page = await context.newPage();
  page.setDefaultTimeout(5000);
  page.setDefaultNavigationTimeout(LOAD_TIMEOUT);
  const errors = [];
  page.on('pageerror', error => errors.push(error.message));
  await go(page, scene);
  return { context, page, errors };
}
async function go(page, scene) { await page.goto(`${BASE}?variant=A&scene=${scene}&embed=1`); await settle(page); }
async function settle(page) {
  await page.locator('#phone .scene > section').first().waitFor({ timeout: LOAD_TIMEOUT });
  await page.waitForFunction(() => document.fonts.ready.then(() => new Promise(done => requestAnimationFrame(() => requestAnimationFrame(() => done(true))))), null, { timeout: LOAD_TIMEOUT });
}
async function reload(page) { await page.reload(); await settle(page); }
const phone = page => page.locator('#phone');
const navButton = (page, name) => page.locator('#app-nav').getByRole('button', { name, exact: true });
const stored = (page, key) => page.evaluate(k => localStorage.getItem(k), key);
const text = async locator => (await locator.textContent()).trim();
const outcome = page => phone(page).locator('.study-result').getAttribute('data-outcome');
const meta = page => text(phone(page).locator('.chapter-meta'));
const unitStates = page => phone(page).locator('.unit-list li').evaluateAll(ls => ls.map(l => l.dataset.unitState));
const routeStates = page => phone(page).locator('.chapter-route .route-mark').evaluateAll(marks => marks.map(m => m.dataset.stepState));
const levelButtons = page => phone(page).locator('.level-selector [data-level]').evaluateAll(bs => bs.map(b => [b.dataset.level, b.getAttribute('aria-pressed')]));
const codes = page => phone(page).locator('#catalog-results [data-catalog-course]').evaluateAll(bs => bs.map(b => b.dataset.catalogCourse));
const states = completed => Array.from({ length: 5 }, (_, i) => i < completed ? 'complete' : i === completed ? 'current' : 'locked');
// Chave de progresso: a primeira unidade do nível usa a chave v1 anterior; as demais acrescentam o id da unidade.
const progressKey = (level, u, lang = 'fr') => `${PROGRESS}:${lang}:${level}${u ? `:${TRACKS[lang][level][u].id}` : ''}`;
const record = (level, u, n, lang = 'fr') => { const unit = TRACKS[lang][level][u]; return JSON.stringify({ v: 1, language: lang, level, unit: unit.id, passed: unit.steps.slice(0, n).map(s => s.id) }); };
const selected = (level, lang = 'fr') => ({ [SELECTION]: JSON.stringify({ v: 1, language: lang, level }) });
async function chooseCourse(page, lang, level) {
  await phone(page).locator('[data-open-catalog]').click();
  await phone(page).locator(`[data-catalog-course="${lang}"]`).click();
  await phone(page).locator('.languages-screen').waitFor();
  if (level) await phone(page).locator(`[data-level="${level}"]`).click();
}
async function position(page) {
  await completeTeaching(page);
  await phone(page).locator('.lesson-screen').waitFor();
  return page.evaluate(() => ({
    activity: Number(document.querySelector('.question-count').firstChild.textContent),
    answered: Number(document.querySelector('.lesson-progress').getAttribute('aria-valuenow')),
    feedback: Boolean(document.querySelector('.answer-panel')),
  }));
}
// Confere que a tela mostra o item real e responde conforme o gabarito compilado (alternativas na ordem compilada).
async function answer(page, item, correct) {
  await completeTeaching(page);
  assert.equal(await phone(page).locator('.context-caption').textContent(), item.context);
  const options = phone(page).locator('[data-study-answer]');
  if (item.options) {
    assert.deepEqual(await options.evaluateAll(bs => bs.map(b => b.querySelector('span[lang]').textContent)), item.options);
    await phone(page).locator(`[data-study-answer="${correct ? item.correctIndex : (item.correctIndex + 1) % item.options.length}"]`).click();
  } else {
    assert.equal(await options.count(), 0);
    await phone(page).locator('#study-text').fill(correct ? item.accepted[0] : 'resposta propositalmente errada');
  }
  await phone(page).locator('[data-confirm-study]').click();
  await phone(page).locator('.answer-panel').waitFor();
  assert.equal(await phone(page).locator('.answer-panel').getAttribute('aria-label'), correct ? 'Resposta correta' : 'Revisão da resposta');
}
const next = page => phone(page).locator('[data-next-exercise]').click();
async function playStep(page, unit, step, score) {
  assert.deepEqual(await position(page), { activity: 1, answered: 0, feedback: false });
  assert.match(await phone(page).locator('.lesson-context').textContent(), new RegExp(unit.steps[step].title));
  for (let i = 0; i < 5; i++) { await answer(page, unit.steps[step].items[i], i < score); await next(page); }
  await phone(page).locator('.study-result').waitFor();
  assert.match(await phone(page).locator('.result-score strong').textContent(), new RegExp(`^${score}\\s*/\\s*5$`));
}
async function leaveWith(page, action) {
  await phone(page).getByRole('button', { name: 'Sair da lição', exact: true }).click();
  const dialog = page.getByRole('dialog', { name: 'Quer fazer uma pausa?' });
  await dialog.getByRole('button', { name: action, exact: true }).click();
  await dialog.waitFor({ state: 'hidden' });
  await page.waitForFunction(() => new URLSearchParams(location.search).get('scene') === 'languages' && document.querySelector('#phone .chapter-card'));
}

for (const { lang, endonym } of COURSES.filter(c => ['ja', 'ko'].includes(c.lang))) {
test(`${lang}: real-course IME conversion keeps catalog search and embedded lesson open; normal Enter submits the final text`, async () => {
  const { context, page, errors } = await open();
  try {
    await page.evaluate(() => {
      window.__imeCloseMessages = 0;
      addEventListener('message', e => { if (e.data === 'acclivitas-preview-close') window.__imeCloseMessages++; });
    });
    const key = (selector, key, isComposing = false, keyCode = 0) => page.locator(selector).evaluate((el, event) => {
      el.dispatchEvent(new KeyboardEvent('keydown', { ...event, bubbles: true, cancelable: true }));
    }, { key, isComposing, keyCode });
    const composition = (selector, type) => page.locator(selector).evaluate((el, type) => {
      el.dispatchEvent(new CompositionEvent(type, { bubbles: true }));
    }, type);
    await phone(page).locator('[data-open-catalog]').click();
    const search = page.locator('#catalog-search');
    await search.fill('zz-sem-curso');
    await composition('#catalog-search', 'compositionstart');
    for (const name of ['Enter', 'Escape']) await key('#catalog-search', name);
    assert.equal(await search.inputValue(), 'zz-sem-curso');
    assert.deepEqual(await codes(page), []);
    // A conversão final muda a busca sem emitir input: compositionend deve atualizar os resultados.
    await search.evaluate((el, value) => { el.value = value; }, endonym);
    await composition('#catalog-search', 'compositionend');
    assert.deepEqual(await codes(page), [lang]);
    assert.equal(await search.evaluate(el => document.activeElement === el), true, 'busca mantém o foco');
    await key('#catalog-search', 'Escape', true);
    await key('#catalog-search', 'Escape', false, 229);
    assert.equal(await search.inputValue(), endonym);
    await key('#catalog-search', 'Escape');
    assert.equal(await search.inputValue(), '');
    await phone(page).locator(`[data-catalog-course="${lang}"]`).click();
    await phone(page).locator('[data-level="A1"]').click();
    { await phone(page).locator('.chapter-card [data-begin]').click(); await completeTeaching(page); }
    const items = TRACKS[lang].A1[0].steps[0].items;
    for (const item of items.slice(0, 2)) { await answer(page, item, true); await page.locator('[data-next-exercise]').click(); }
    assert.equal(items[2].kind, 'GAP');
    const input = page.locator('#study-text');
    await input.fill('texto ainda em conversão');
    await composition('#study-text', 'compositionstart');
    await key('#study-text', 'Enter');
    await key('#study-text', 'Escape');
    assert.equal(await page.locator('.answer-panel').count(), 0);
    // O valor final pode chegar em compositionend sem um novo evento input.
    await input.evaluate((el, value) => { el.value = value; }, items[2].accepted[0]);
    await composition('#study-text', 'compositionend');
    for (const name of ['Enter', 'Escape']) {
      await key('#study-text', name, true);
      await key('#study-text', name, false, 229);
    }
    await page.evaluate(() => new Promise(resolve => requestAnimationFrame(resolve)));
    assert.equal(await page.locator('.answer-panel').count(), 0);
    assert.equal(await page.evaluate(() => window.__imeCloseMessages), 0);
    await key('#study-text', 'Enter');
    await page.locator('.answer-panel').waitFor();
    assert.equal(await page.locator('.answer-panel').getAttribute('aria-label'), 'Resposta correta');
    await key('#study-text', 'Escape');
    await page.waitForFunction(() => window.__imeCloseMessages === 1);
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});
}

// Regressão adicional entre idiomas: simula hangul no GAP japonês A1 para conferir o Enter e a preservação
// do texto exato numa resposta incorreta. Os gabaritos reais JA/KO são exercitados no teste acima.
for (const lang of ['ja', 'ko']) {
test(`${lang}: hangul jamo-to-syllable composition never submits early; normal Enter submits the exact text with its space`, async () => {
  const { context, page, errors } = await open();
  try {
    const TYPED = '한국어 배워요';
    await chooseCourse(page, lang, 'A1');
    { await phone(page).locator('.chapter-card [data-begin]').click(); await completeTeaching(page); }
    const items = TRACKS[lang].A1[0].steps[0].items;
    for (const item of items.slice(0, 2)) { await answer(page, item, true); await next(page); }
    assert.equal(items[2].kind, 'GAP');
    assert.ok(!items[2].accepted.includes(TYPED), 'o texto composto é uma resposta incorreta intencional');
    const field = page.locator('#study-text');
    const key = (key, isComposing = false, keyCode = 0) => field.evaluate((el, event) => {
      el.dispatchEvent(new KeyboardEvent('keydown', { ...event, bubbles: true, cancelable: true }));
    }, { key, isComposing, keyCode });
    const composition = (type, data = '') => field.evaluate((el, event) => {
      el.dispatchEvent(new CompositionEvent(event.type, { bubbles: true, data: event.data }));
    }, { type, data });
    const input = (value, data, composing) => field.evaluate((el, event) => {
      el.value = event.value;
      el.dispatchEvent(new InputEvent('input', { bubbles: true, data: event.data, isComposing: event.composing, inputType: event.composing ? 'insertCompositionText' : 'insertText' }));
    }, { value, data, composing });
    const noPanel = async () => {
      await page.evaluate(() => new Promise(resolve => requestAnimationFrame(resolve)));
      assert.equal(await page.locator('.answer-panel').count(), 0, 'Enter durante a composição não confere a resposta');
    };
    // Cada sílaba passa por jamo e sílabas parciais (ㅎ → 하 → 한), como no teclado coreano de dois conjuntos.
    const syllables = [['ㅎ', '하', '한'], ['ㄱ', '구', '국'], ['ㅇ', '어'], ' ', ['ㅂ', '배'], ['ㅇ', '우', '워'], ['ㅇ', '요']];
    let committed = '';
    await field.click();
    for (const syllable of syllables) {
      if (typeof syllable === 'string') { committed += syllable; await input(committed, syllable, false); continue; }
      await composition('compositionstart');
      for (const stage of syllable) { await key('Process', true, 229); await input(committed + stage, stage, true); }
      await key('Enter', true, 229);
      await key('Enter');
      await noPanel();
      committed += syllable.at(-1);
      await composition('compositionend', syllable.at(-1));
    }
    assert.equal(committed, TYPED);
    assert.equal(await field.inputValue(), TYPED, 'hangul e espaço natural preservados');
    // Alguns navegadores ainda entregam um keydown 229 logo depois de compositionend.
    await key('Enter', false, 229);
    await noPanel();
    assert.equal(await phone(page).locator('[data-confirm-study]').isEnabled(), true);
    const attempts = () => page.evaluate(prefix => Object.keys(localStorage).filter(k => k.startsWith(prefix)).map(k => JSON.parse(localStorage.getItem(k))), PREFIX);
    assert.ok((await attempts()).some(record => record.typed === TYPED), 'rascunho salvo com o texto final composto');
    await key('Enter');
    await page.locator('.answer-panel').waitFor();
    assert.equal(await page.locator('.answer-panel').getAttribute('aria-label'), 'Revisão da resposta', 'a resposta intencionalmente incorreta é conferida');
    assert.ok((await attempts()).some(record => JSON.stringify(record.answers || []).includes(JSON.stringify(TYPED))), 'resposta conferida guarda o hangul exato, com o espaço');
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});
}

test('typed CJK answers normalize Unicode and final punctuation while preserving meaningful characters and Korean word spacing', async () => {
  const { context, page, errors } = await open();
  try {
    const cases = [
      ['ja', 'ガイド', 'ｶﾞｲﾄﾞ。', true],
      ['ja', 'がくせい', 'がくせい'.normalize('NFD'), true],
      ['ja', '学生です。', '学生です！？', true],
      ['ja', '学生です。', '学生でした。', false],
      ['ja', 'がくせい', 'かくせい', false],
      ['ko', '한국어를 배워요.', '한국어를 배워요.'.normalize('NFD'), true],
      ['ko', '한국어를 배워요.', '  한국어를   배워요！ ', true],
      ['ko', '한국어를 배워요.', '한국어를배워요.', false],
      ['ko', '한국어를 배워요.', '한국어가 배워요.', false],
    ];
    for (const [locale, expected, typed, correct] of cases) {
      assert.equal(await page.evaluate(({ locale, expected, typed }) => correctFor({ accepted: [expected] }, typed, locale), { locale, expected, typed }), correct, `${locale}: ${typed}`);
    }
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

// Fluxos reais repetidos para cada curso completo, sempre no HTML completo.
for (const course of COURSES) {
const { lang, name, endonym } = course;
const TRACK = TRACKS[lang];
const others = FULL.filter(code => code !== lang);

test(`${endonym} is found in the catalog; A1, A2, B1 and B2 show their real units and each level opens its own first activity`, async () => {
  const { context, page, errors } = await open();
  try {
    await phone(page).locator('[data-open-catalog]').click();
    await phone(page).getByRole('searchbox', { name: 'Buscar idioma' }).fill(endonym);
    assert.deepEqual(await codes(page), [lang]);
    await phone(page).locator(`[data-catalog-course="${lang}"]`).click();
    await phone(page).locator('.languages-screen').waitFor();
    assert.match(await text(phone(page).locator('.course-current')), new RegExp(`${name}\\s*${endonym}\\s*Níveis A1 · A2 · B1 · B2`));
    for (const level of LEVELS) {
      const track = TRACK[level], n = track.length;
      assert.equal(n, course.counts[level], `${lang}/${level}: contagem real`);
      await phone(page).locator(`[data-level="${level}"]`).click();
      assert.deepEqual(await levelButtons(page), LEVELS.map(l => [l, String(l === level)]));
      assert.match(await meta(page), new RegExp(`${name} · ${level}\\s*UNIDADE 01 DE ${pad(n)} · 0 DE 5`));
      assert.deepEqual(await unitStates(page), ['current', ...Array(n - 1).fill('locked')]);
      const list = await phone(page).locator('.unit-list li').evaluateAll(ls => ls.map(l => l.textContent));
      assert.ok(list[0].includes(track[0].title) && list[n - 1].includes(track[n - 1].title), `${level}: títulos reais da primeira e da última unidade`);
      assert.match(await text(phone(page).locator('.language-body > .course-caption')), new RegExp(`^${n} unidades disponíveis neste nível nesta prévia`));
      assert.equal(await phone(page).locator('.next-unit, .next-unit-label').count(), 0, 'sem oferta de unidades fora da prévia');
      { await phone(page).locator('.chapter-card [data-begin]').click(); await completeTeaching(page); }
      assert.match(await phone(page).locator('.lesson-context').textContent(), new RegExp(`${name} · ${level}.*Unidade 01 · Lição 1`));
      await answer(page, track[0].steps[0].items[0], true);
      await leaveWith(page, 'Descartar tentativa');
      assert.equal(await stored(page, progressKey(level, 0, lang)), null, `${level}: abrir e descartar não registra progresso`);
    }
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

test(`${name} A2 unit 1: 3/5 repeats the lesson, 4/5 unlocks Lição 2 and review never advances the trail`, async () => {
  const A2 = TRACK.A2[0];
  const { context, page, errors } = await open({ init: [[seedOnce, selected('A2', lang)]] });
  try {
    assert.match(await meta(page), new RegExp(`${name} · A2\\s*UNIDADE 01 DE 12 · 0 DE 5`));
    { await phone(page).locator('.chapter-card [data-begin]').click(); await completeTeaching(page); }
    await playStep(page, A2, 0, 3);
    assert.equal(await outcome(page), 'retry');
    assert.equal(await stored(page, progressKey('A2', 0, lang)), null);
    { await phone(page).locator('.study-result [data-begin][data-step="0"]').click(); await completeTeaching(page); }
    await playStep(page, A2, 0, 4);
    assert.equal(await outcome(page), 'advanced');
    assert.match(await phone(page).locator('.result-status').textContent(), /Lição 2 liberada/);
    assert.deepEqual(JSON.parse(await stored(page, progressKey('A2', 0, lang))), JSON.parse(record('A2', 0, 1, lang)));
    await phone(page).locator('.study-result [data-open="languages"]').click();
    assert.deepEqual(await routeStates(page), states(1));

    await navButton(page, 'Revisar').click();
    assert.match(await text(phone(page).locator('.review-hero')), new RegExp(`${name} · A2 · Unidade 01 · 1 de 5 etapas concluídas`));
    await phone(page).locator('.review-body > .primary').click();
    assert.match(await phone(page).locator('.lesson-context').textContent(), /Revisão · .*Lição 1/);
    await playStep(page, A2, 0, 5);
    assert.equal(await outcome(page), 'passed');
    assert.deepEqual(JSON.parse(await stored(page, progressKey('A2', 0, lang))), JSON.parse(record('A2', 0, 1, lang)), 'revisão não avança');
    for (const level of ['A1', 'B1', 'B2']) assert.equal(await stored(page, progressKey(level, 0, lang)), null, level);
    for (const other of others) for (const level of LEVELS) assert.equal(await stored(page, progressKey(level, 0, other)), null, `${other} ${level} intacto`);
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

test(`${name} B1: the checkpoint of unit 1 unlocks unit 2; its attempt resumes after reload and course switches; EN, ES and ${others.join(', ').toUpperCase()} stay isolated`, async () => {
  const [U1, U2] = TRACK.B1;
  const seeds = { ...selected('B1', lang), [progressKey('B1', 0, lang)]: record('B1', 0, 4, lang), [`${PROGRESS}:en:A1`]: record('A1', 0, 2, 'en') };
  const { context, page, errors } = await open({ init: [[seedOnce, seeds]] });
  const attemptKey = `${PREFIX}:${lang}:B1:path:${U2.id}`;
  try {
    assert.match(await meta(page), new RegExp(`${name} · B1\\s*UNIDADE 01 DE 24 · 4 DE 5`));
    { await phone(page).locator('.chapter-card [data-begin]').click(); await completeTeaching(page); }
    assert.match(await phone(page).locator('.lesson-context').textContent(), /Unidade 01 · Checkpoint/);
    await playStep(page, U1, 4, 3);
    assert.equal(await outcome(page), 'retry');
    { await phone(page).locator('.study-result [data-begin][data-step="4"]').click(); await completeTeaching(page); }
    await playStep(page, U1, 4, 4);
    assert.equal(await outcome(page), 'unit-complete');
    assert.match(await text(phone(page).locator('.result-status')), /^Unidade 01 concluída: quatro lições e checkpoint\. Unidade 02 liberada\.$/);
    assert.deepEqual(JSON.parse(await stored(page, progressKey('B1', 0, lang))), JSON.parse(record('B1', 0, 5, lang)));

    const toUnit2 = phone(page).locator('.study-result .primary[data-unit="1"][data-step="0"]');
    assert.equal(await text(toUnit2), 'Começar a Unidade 02');
    { await toUnit2.click(); await completeTeaching(page); }
    assert.match(await phone(page).locator('.lesson-context').textContent(), new RegExp(`${name} · B1.*Unidade 02 · Lição 1`));
    await answer(page, U2.steps[0].items[0], true); await next(page);
    await answer(page, U2.steps[0].items[1], false);
    await reload(page);
    assert.deepEqual(await position(page), { activity: 2, answered: 2, feedback: true });
    assert.equal(JSON.parse(await stored(page, attemptKey)).step, U2.steps[0].id);
    assert.equal(await stored(page, `${PREFIX}:${lang}:B1:path`), null, 'a chave da unidade 1 não recebe a tentativa da unidade 2');
    await leaveWith(page, 'Salvar e sair');
    assert.match(await text(phone(page).locator('.resume-card')), /Unidade 02 · Lição 1/);
    assert.deepEqual(JSON.parse(await stored(page, UNITS_KEY)), { [`${lang}:B1`]: U2.id });

    // O outro curso completo abre do zero, sem herdar a tentativa nem o progresso deste curso.
    for (const other of others) {
      await chooseCourse(page, other);
      assert.equal(await phone(page).locator('.resume-card').count(), 0, other);
      assert.deepEqual(await routeStates(page), states(0), other);
    }
    await chooseCourse(page, 'es');
    assert.equal(await phone(page).locator('.resume-card').count(), 0);
    await chooseCourse(page, 'en');
    assert.match(await meta(page), /Inglês · A1\s*UNIDADE 01 · 2 DE 5/);
    assert.deepEqual(JSON.parse(await stored(page, `${PROGRESS}:en:A1`)), JSON.parse(record('A1', 0, 2, 'en')), 'inglês intacto');
    for (const [code, byLevel] of Object.entries(TRACKS)) if (code !== lang && code !== 'en') for (const level of Object.keys(byLevel))
      assert.equal(await stored(page, progressKey(level, 0, code)), null, `${code} ${level}`);

    await chooseCourse(page, lang);
    assert.match(await meta(page), new RegExp(`${name} · B1\\s*UNIDADE 02 DE 24 · 0 DE 5`));
    await phone(page).locator('.resume-card [data-resume]').click();
    assert.deepEqual(await position(page), { activity: 2, answered: 2, feedback: true });
    assert.match(await phone(page).locator('.lesson-context').textContent(), new RegExp(`${name} · B1.*Unidade 02 · Lição 1`));
    assert.equal(await phone(page).locator('.answer-panel').getAttribute('aria-label'), 'Revisão da resposta');
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

test(`${name} B2 unit 24 is the real last unit: its checkpoint completes the level without offering a unit that does not exist`, async () => {
  const last = TRACK.B2.length - 1, LAST = TRACK.B2[last];
  const seeds = { ...selected('B2', lang), [UNITS_KEY]: JSON.stringify({ [`${lang}:B2`]: LAST.id }) };
  for (let u = 0; u < last; u++) seeds[progressKey('B2', u, lang)] = record('B2', u, 5, lang);
  seeds[progressKey('B2', last, lang)] = record('B2', last, 4, lang);
  const { context, page, errors } = await open({ init: [[seedOnce, seeds]] });
  try {
    assert.equal(LAST.id, `${lang}-b2-u24`);
    assert.match(await meta(page), new RegExp(`${name} · B2\\s*UNIDADE 24 DE 24 · 4 DE 5`));
    assert.deepEqual(await unitStates(page), [...Array(last).fill('complete'), 'current']);
    { await phone(page).locator('.chapter-card [data-begin]').click(); await completeTeaching(page); }
    assert.match(await phone(page).locator('.lesson-context').textContent(), new RegExp(`${name} · B2.*Unidade 24 · Checkpoint`));
    await playStep(page, LAST, 4, 4);
    assert.equal(await outcome(page), 'unit-complete');
    assert.match(await text(phone(page).locator('.result-status')), /Nível B2 concluído: você fez as 24 unidades disponíveis nesta prévia\./);
    assert.equal(await phone(page).locator(`.study-result [data-unit="${last + 1}"]`).count(), 0, 'nenhuma unidade 25');
    assert.doesNotMatch(await text(phone(page).locator('.study-result')), /Unidade 25|Fora desta prévia|Começar a Unidade/);
    assert.deepEqual(JSON.parse(await stored(page, progressKey('B2', last, lang))), JSON.parse(record('B2', last, 5, lang)));
    await go(page, 'dashboard');
    assert.equal(await text(phone(page).locator('.next h3')), 'Nível concluído.');
    assert.equal(await phone(page).locator('.next [data-unit]').count(), 0);
    assert.match(await text(phone(page).locator('.next .lesson-note')), /^Nível B2 concluído: você fez as 24 unidades disponíveis nesta prévia\.$/);
    assert.deepEqual(errors, []);
  } finally { await context.close(); }
});

for (const viewport of [{ width: 390, height: 844 }, { width: 320, height: 568 }]) {
  test(`${name} B2 with 24 units fits ${viewport.width}x${viewport.height}: no control under the navigation, no horizontal overflow`, async () => {
    const seeds = { ...selected('B2', lang), [progressKey('B2', 0, lang)]: record('B2', 0, 5, lang), [progressKey('B2', 1, lang)]: record('B2', 1, 2, lang) };
    const { context, page, errors } = await open({ ...viewport, init: [[seedOnce, seeds]] });
    try {
      assert.match(await meta(page), /UNIDADE 02 DE 24 · 2 DE 5/);
      for (const scene of ['languages', 'unit', 'dashboard', 'review']) {
        await go(page, scene);
        const report = await page.evaluate(() => {
          const navBox = document.getElementById('app-nav').getBoundingClientRect(), scene = document.getElementById('scene'), covered = [];
          for (const el of scene.querySelectorAll('button, a[href], input')) {
            if (!el.getClientRects().length) continue;
            el.scrollIntoView({ block: 'end' });
            const r = el.getBoundingClientRect(), hit = document.elementFromPoint(r.left + r.width / 2, r.top + r.height / 2);
            if (r.bottom > navBox.top + 0.5 || !hit || !el.contains(hit)) covered.push(`${el.textContent.trim().slice(0, 30)}: ${Math.round(r.bottom)} > ${Math.round(navBox.top)}`);
            if (el.matches('.unit-choice') && r.height < 44) covered.push(`${el.textContent.trim().slice(0, 30)}: alvo ${Math.round(r.height)}px`);
          }
          return { covered, overflow: document.documentElement.scrollWidth > innerWidth + 1 };
        });
        assert.deepEqual(report.covered, [], scene);
        assert.equal(report.overflow, false, scene);
      }
      await go(page, 'languages');
      { await phone(page).locator('.chapter-card [data-begin]').click(); await completeTeaching(page); }
      await answer(page, TRACK.B2[1].steps[2].items[0], true);
      const box = await phone(page).locator('[data-next-exercise]').boundingBox();
      assert.ok(box && box.x >= 0 && box.x + box.width <= viewport.width + 1, `próxima atividade visível: ${JSON.stringify(box)}`);
      assert.equal(await page.evaluate(() => document.documentElement.scrollWidth > innerWidth + 1), false, 'texto B2 longo sem rolagem horizontal');
      assert.deepEqual(errors, []);
    } finally { await context.close(); }
  });
}
} // fim dos fluxos por curso
