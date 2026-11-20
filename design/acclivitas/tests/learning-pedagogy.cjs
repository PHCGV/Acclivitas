const { test, before, after } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const { pathToFileURL } = require('node:url');
const { chromium } = require('playwright');

const previews = path.resolve(__dirname, '../previews');
const htmlPath = path.join(previews, 'welcome-motion-prototype.html');
const markup = fs.readFileSync(htmlPath, 'utf8');
const directory = pathToFileURL(htmlPath).href;
const scope = vm.createContext({ window: {} });
for (const [, file] of markup.matchAll(/<script src="([^"]+)"/g)) {
  if (file === 'welcome-motion-prototype.js') continue;
  vm.runInContext(fs.readFileSync(path.join(previews, file), 'utf8'), scope, { filename: file });
}
const { AcclivitasPedagogy: P, AcclivitasPedagogyData: D, AcclivitasProgress: Progress } = scope.window;
const copy = value => JSON.parse(JSON.stringify(value));
const langLevels = ['A1', 'A2', 'B1', 'B2'];
const languages = ['en', 'es', 'fr', 'it', 'de', 'ja', 'ko'];

function memoryStore() {
  const data = new Map();
  const store = P.createStore({ read: key => data.get(key), write: (key, value) => data.set(key, value), remove: key => data.delete(key) });
  return { store, data };
}

test('currículo autoral de 28 perfis e modelos das etapas exportadas', () => {
  const examples = new Set(), guided = new Set(), transfer = new Set();
  let items = 0, units = 0;
  for (const lang of languages) for (const level of langLevels) {
    const profile = P.profileFor(lang, level);
    assert.ok(profile.objective && profile.translation && profile.note && profile.guided.feedback && profile.transfer.feedback);
    examples.add(profile.example);
    guided.add(profile.guided.prompt);
    transfer.add(profile.transfer.prompt);
    assert.equal(Boolean(profile.production), ['B1', 'B2'].includes(level));
    for (const unit of Progress.units(lang, level)) {
      units++;
      unit.steps.forEach((step, index) => {
        items += step.items.length;
        const plan = P.lessonPlan(lang, level, unit, index);
        if (index < 4) {
          assert.equal(plan.entries[0].model.speak, step.items.find(item => item.kind === 'SPEAK'));
          assert.equal(plan.entries[0].model.gap, step.items.find(item => item.kind === 'GAP'));
        } else {
          assert.ok(plan.entries.every(entry => !entry.model || unit.steps.slice(0, 4).some(previous => previous.items.includes(entry.model.speak))));
        }
        assert.ok(plan.entries.some(entry => entry.type === 'transfer'));
      });
    }
  }
  assert.equal(examples.size, 28);
  assert.equal(guided.size, 28);
  assert.equal(transfer.size, 28);
  assert.equal(units, 368);
  assert.equal(items, 9200);
  const unit = Progress.units('fr', 'A1')[5];
  const plan = P.lessonPlan('fr', 'A1', unit, 4);
  const state = memoryStore().store.get(plan);
  assert.doesNotMatch(P.render(plan, state, 'Francês'), /\blevons\b/iu);
});

test('kana, hangul, leitura contextual e manifesto comum ao navegador', () => {
  const examples = P.furigana('日本語と日本人、今日と明日、何時、上映と十分。');
  assert.match(examples.html, /日本語<rp>\(<\/rp><rt>にほんご<\/rt>/);
  assert.match(examples.html, /日本人<rp>\(<\/rp><rt>にほんじん<\/rt>/);
  assert.match(examples.html, /明日<rp>\(<\/rp><rt>あした<\/rt>/);
  assert.match(examples.html, /上映と十分。$/);
  assert.equal(examples.missing, true);
  assert.match(P.furigana('ソファの下にいます。').html, /<rt>した<\/rt>/);
  assert.equal(P.furigana('上がる、下りる、半ば。').html, '上がる、下りる、半ば。');
  assert.equal(P.furigana('十分ぐらいおくれるかもしれません。').html,
    '<ruby>十分<rp>(</rp><rt>じゅっぷん</rt><rp>)</rp></ruby>ぐらいおくれるかもしれません。');
  assert.doesNotMatch(P.furigana('十分です。十分な時間があります。').html, /<ruby>十分/);
  assert.equal(P.furigana('<script>').html, '&lt;script&gt;');
  assert.match(P.readingFor('ja', 'はじめまして、マリア・ソウザです。'), /hajimemashite/);
  assert.match(P.readingFor('ko', '안녕하세요. 저는 마르코스예요.'), /an-nyeong-ha-se-yo/);
  assert.equal(P.composeHangul(['ㅎ', 'ㅏ']), '하');
  assert.equal(P.composeHangul(['ㅎ', 'ㅏ', 'ㄴ']), '한');
  assert.equal(P.composeHangul(['ㅎ', 'ㅏ', 'ㅇ']), '항');
  const stages = P.foundationPlan('ko').entries;
  assert.deepEqual(Array.from(stages.filter(e => e.composition), e => e.question.answer), ['ㅎ', 'ㅏ', 'ㄴ']);
  assert.equal(stages[6].type, 'transfer');
  const manifest = JSON.parse(fs.readFileSync(path.join(__dirname, '../content/pedagogy-images.json'), 'utf8').replace(/^\uFEFF/, ''));
  assert.deepEqual(manifest, copy(D.images));
  assert.ok(manifest.every(photo => !photo.AIgenerated && photo.license === 'CC0-1.0' && photo.altPT && photo.remoteURL.startsWith('https://')));
  // Duas fotos novas entram no fim; as três primeiras continuam ligadas às palavras dos fundamentos.
  assert.deepEqual(manifest.map(photo => photo.id), ['apple', 'water', 'book', 'coffee', 'station']);
  assert.deepEqual(manifest.map(photo => photo.author), ['Sprinno', 'Alabama Extension / Margaret Barse', 'LingLass', 'Douglas Perkins', 'Tomwsulcer']);
  assert.ok(manifest.every(photo => photo.AIgenerated === false && photo.verifiedAt === '2026-11-20' &&
    photo.licenseURL === 'https://creativecommons.org/publicdomain/zero/1.0/' &&
    photo.sourcePage.startsWith('https://commons.wikimedia.org/wiki/File:') && photo.remoteURL.startsWith('https://upload.wikimedia.org/')));
  for (const lang of languages) {
    const photos = P.foundationPlan(lang).entries.filter(entry => entry.card.photo && entry.type === 'guided').map(entry => entry.card.photo.id);
    assert.deepEqual(copy(photos), ['apple', 'water', 'book'], lang);
  }
});

const blank = (count = 0) => ({ v: 1, passed: Array(count).fill(0), pick: null, errors: 0, draft: '', reviewed: false });
// Texto realmente visível: remove painéis <details> (todos recolhidos aqui), opções e marcação.
function visibleText(html) {
  let out = html, previous;
  do {
    previous = out;
    out = out.replace(/<details\b[^>]*>(?:(?!<details\b)[\s\S])*?<\/details>/g, '');
  } while (out !== previous);
  return out.replace(/<div class="ped-options"[\s\S]*?<\/div>/, '').replace(/<[^>]+>/g, ' ');
}

test('foto da lição vem só de termos curados dos modelos reais no idioma', () => {
  const fake = (speak, gap = '') => ({ speak: { reference: speak }, gap: { reference: gap } });
  const id = (lang, speak, gap) => P.visualFor(lang, fake(speak, gap))?.id || null;
  assert.equal(id('en', 'We met at Waterloo.', 'I booked a table for two.'), null);
  assert.equal(id('en', 'Can I have some water?'), 'water');
  assert.equal(id('en', 'I booked the book you wanted.'), 'book');
  assert.equal(id('en', 'The radio station plays jazz.'), null);
  assert.equal(id('en', 'Where is the train station?'), 'station');
  assert.equal(id('en', 'Hello.', 'Nice to meet you.'), null);
  assert.equal(id('es', 'Está a dos manzanas de aquí.'), null);
  assert.equal(id('es', 'Quiero una manzana.'), 'apple');
  assert.equal(id('es', 'Está a una manzana.'), null);
  assert.equal(id('es', 'Camine una manzana al este.'), null);
  assert.equal(id('es', 'Gire después de la manzana.'), null);
  assert.equal(id('es', 'Recorra las manzanas del centro.'), null);
  assert.equal(id('es', 'Me gustan las manzanas rojas.'), 'apple');
  assert.equal(id('es', 'Dos manzanas al este.'), null);
  assert.equal(id('es', 'Está a seis manzanas.'), null);
  assert.equal(id('es', 'Al lado del café.'), null);
  assert.equal(id('es', 'La primavera es mi estación favorita.'), null);
  assert.equal(id('fr', 'Des pommes de terre, s’il vous plaît.'), null);
  assert.equal(id('fr', 'Un café et de l’eau, s’il vous plaît.'), 'coffee');
  assert.equal(id('fr', 'Je buvais du café.'), 'coffee');
  assert.notEqual(id('fr', 'Voici Théo. Il est serveur dans un café.'), 'coffee');
  assert.equal(id('fr', 'Il travaille dans le café.'), null);
  assert.equal(id('fr', 'Il attend au café.'), null);
  assert.equal(id('es', 'Trabaja en un café.'), null);
  assert.equal(id('es', 'Está en el café.'), null);
  assert.equal(id('it', 'Un caffè, per favore.'), 'coffee');
  assert.equal(id('de', 'Ich buche ein Zimmer.'), null);
  assert.equal(id('de', 'Wo ist der Hauptbahnhof?'), 'station');
  assert.equal(id('de', 'Der Zug hält am Bahnsteig.'), null);
  assert.equal(id('ja', '水曜日に日本へ行きます。'), null);
  assert.equal(id('ja', 'お水をください。'), 'water');
  assert.equal(id('ja', '水とうを持ってきました。'), null);
  assert.equal(id('ja', '水筒を持ってきました。'), null);
  assert.equal(id('ja', '水とうをわすれないようにしてください。'), null);
  assert.equal(id('ja', '駅カフェが便利です。'), null);
  assert.equal(id('ja', '駅前で会いましょう。'), 'station');
  assert.equal(id('ja', 'この本はいくらですか。'), 'book');
  assert.equal(id('ko', '선물을 샀어요. 책임이 있어요. 지역에 살아요.'), null);
  assert.equal(id('ko', '늦어서 사과드립니다.'), null);
  assert.equal(id('ko', '물 좀 주세요.'), 'water');
  assert.equal(id('ko', '서울역에서 만나요.'), 'station');
  assert.equal(id('ko', '지하철역에서 만나요.'), null);
  assert.equal(id('ko', '커피 주세요.'), 'coffee');
  assert.equal(id('ko', '커피숍에서 만나요.'), null);
  assert.equal(id('ko', '커피점에서 만나요.'), null);
  // Texto em português (objetivo, perfil) nunca escolhe foto.
  assert.equal(id('en', 'Peça uma água e um café na estação.'), null);

  const covered = Object.fromEntries(languages.map(lang => [lang, new Set()]));
  let checkpoints = 0;
  for (const lang of languages) for (const level of langLevels) {
    for (const unit of Progress.units(lang, level)) unit.steps.forEach((step, index) => {
      const plan = P.lessonPlan(lang, level, unit, index);
      if (plan.checkpoint) {
        checkpoints++;
        assert.ok(plan.entries.every(entry => !P.lessonVisual(plan, entry)));
        const html = P.render(plan, blank(), lang);
        assert.ok(!html.includes('data-ped-visual') && !html.includes('data-ped-glossary'), 'checkpoint sem foto nem glossário');
        return;
      }
      const entry = plan.entries[0];
      const visual = P.lessonVisual(plan, entry);
      if (!visual) return;
      assert.equal(visual.id, P.visualFor(lang, { speak: entry.model.speak, gap: entry.model.gap }).id);
      covered[lang].add(visual.id);
      const html = P.render(plan, blank(), lang);
      assert.ok(html.includes('data-ped-visual="' + visual.id + '"'));
      assert.ok(html.includes('data-ped-glossary'));
      if (['ja', 'ko'].includes(lang) && visual.reading) {
        const visualHtml = html.slice(html.indexOf('data-ped-visual="' + visual.id + '"'));
        const reading = visualHtml.match(/<details class="ped-reading"[^>]*>/)?.[0] || '';
        assert.ok(reading, lang + ' apoio de leitura presente');
        assert.equal(reading.includes(' open'), level === 'A1', lang + ' ' + level + ' estado do apoio de leitura');
      }
      const wrapped = /<details class="ped-visual-support"[^>]*><summary>[^<]+<\/summary><div class="ped-visual"/.test(html);
      assert.equal(wrapped, ['B1', 'B2'].includes(level), lang + ' ' + level + ': A1/A2 visível, B1/B2 sob pedido');
      const failed = P.render(plan, blank(), lang, new Set([visual.photo.id]));
      const figure = failed.match(/<div class="ped-visual"[\s\S]*?<\/figure>/)[0];
      assert.ok(!figure.includes('<img') && figure.includes('<figcaption data-ped-photo-fallback>'));
    });
  }
  assert.equal(checkpoints, 368);
  const jaA2U11 = Progress.units('ja', 'A2').find(unit => unit.id === 'ja-a2-u11');
  const bottleStep = jaA2U11.steps.findIndex(step => step.items.some(item => item.reference?.includes('水とう')));
  const bottlePlan = P.lessonPlan('ja', 'A2', jaA2U11, bottleStep);
  assert.equal(P.lessonVisual(bottlePlan, bottlePlan.entries[0]), null, 'garrafa não recebe foto de água');
  assert.equal(covered.es.size, 0, 'os modelos espanhóis atuais não têm termos visuais curados');
  for (const lang of languages.filter(lang => lang !== 'es')) assert.ok(covered[lang].size >= 1, lang + ' tem ao menos um modelo real ilustrado');
});

test('fundamentos: recuperação independente não mostra a palavra antes de pedir revisão', () => {
  const { store } = memoryStore();
  for (const lang of languages) {
    const plan = P.foundationPlan(lang);
    plan.entries.forEach((entry, index) => {
      const html = P.render(plan, blank(index), 'Teste');
      if (entry.type === 'guided') {
        assert.match(html, /· Com apoio</);
        assert.ok(!html.includes('data-ped-review'));
        return;
      }
      assert.match(html, /· Agora sem o modelo</);
      assert.ok(html.includes('<details class="ped-review" data-ped-review><summary>Rever o exemplo</summary>'));
      assert.ok(!/<details class="ped-review"[^>]*open/.test(html));
      if (!entry.card.photo) return;
      const word = entry.question.answer;
      assert.ok(html.includes('data-ped-photo="' + entry.card.photo.id + '"'), 'a foto continua na prática independente');
      assert.ok(!visibleText(html).toLowerCase().includes(word.toLowerCase()), lang + ': ' + word + ' só aparece nas opções ou na revisão');
      const start = html.indexOf('<details class="ped-review"');
      const review = html.slice(start, html.indexOf('</ul></details>', start));
      assert.ok(review.includes(word), 'a revisão sob pedido traz o exemplo');
      const options = P.optionsFor(plan, index);
      assert.equal(options.length, 3);
      assert.equal(options.filter(option => option === word).length, 1);
    });
  }
  const en = P.foundationPlan('en');
  assert.equal(P.choose(store, en, P.optionsFor(en, 0).indexOf(en.entries[0].question.answer)), true);
  assert.equal(P.next(store, en), true);
  assert.match(P.render(en, store.get(en), 'Inglês'), /data-ped-stage="1"/);
});

test('persistência exige sequência válida de acertos e separa idioma, nível e etapa', () => {
  const { store, data } = memoryStore();
  const en = P.foundationPlan('en'), ja = P.foundationPlan('ja');
  const options = P.optionsFor(en, 0), correct = options.indexOf(en.entries[0].question.answer);
  const wrong = (correct + 1) % options.length;
  assert.equal(P.next(store, en), false);
  assert.equal(P.choose(store, en, wrong), true);
  assert.equal(P.next(store, en), false);
  assert.equal(store.get(en).errors, 1);
  assert.equal(store.get(ja).pick, null);
  assert.equal(P.choose(store, en, correct), true);
  assert.equal(P.next(store, en), true);
  assert.equal(store.get(en).passed.length, 1);
  const key = P.KEY + ':' + en.id;
  data.set(key, JSON.stringify({ ...store.get(en), passed: [wrong] }));
  assert.equal(store.get(en).passed.length, 0);
  data.set(key, '{invalid');
  assert.equal(P.complete(store, en), false);
  const a2 = P.lessonPlan('en', 'A2', Progress.unitFor('en', 'A2'), 0);
  const b1 = P.lessonPlan('en', 'B1', Progress.unitFor('en', 'B1'), 0);
  P.choose(store, a2, P.optionsFor(a2, 0).indexOf(a2.entries[0].question.answer));
  P.next(store, a2);
  assert.equal(store.get(a2).passed.length, 1);
  assert.equal(store.get(b1).passed.length, 0);
  assert.equal(store.get(P.lessonPlan('en', 'A2', Progress.unitFor('en', 'A2'), 1)).passed.length, 0);

  const blocked = () => { throw Error('Storage indisponível'); };
  const privateStore = P.createStore({ read: blocked, write: blocked, remove: blocked });
  assert.equal(P.choose(privateStore, en, correct), true);
  assert.equal(P.next(privateStore, en), true);
  assert.equal(privateStore.get(en).passed.length, 1);
});


test('renderiza instruções em português separadas das nove frases alvo JA/KO', () => {
  const prefixes = [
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
  const found = new Set();
  let renderedModels = 0, protectedCheckpoints = 0;
  for (const lang of ['ja', 'ko']) for (const level of ['B1', 'B2']) {
    for (const unit of Progress.units(lang, level)) unit.steps.forEach((step, index) => {
      const gap = step.items.find(item => item.kind === 'GAP');
      const prefix = prefixes.find(value => gap?.reference.startsWith(value));
      if (!prefix) return;
      found.add(prefix);
      const plan = P.lessonPlan(lang, level, unit, index);
      const html = P.render(plan, memoryStore().store.get(plan), lang);
      const target = gap.reference.slice(prefix.length);
      if (index === 4) {
        assert.ok(plan.entries.every(entry => entry.model?.gap !== gap), 'preparação não usa o GAP do próprio checkpoint');
        assert.ok(!html.includes('data-ped-audio="' + target + '"'), 'a resposta do checkpoint não vira modelo de áudio');
        protectedCheckpoints++;
        return;
      }
      renderedModels++;
      assert.match(html, /<p lang="pt-BR">/);
      assert.ok(html.includes('<p lang="pt-BR">' + prefix.trim() + '</p>'));
      assert.ok(html.includes('<span lang="' + lang + '">' + target + '</span>'));
      assert.ok(html.includes('data-ped-audio="' + target + '"'));
      assert.doesNotMatch(html.match(/data-ped-audio="[^"]+"/g).join(' '), /Apresente|funcionários|permissão|medição|contraste|duração|autoriza afirmar|terminação/);
    });
  }
  assert.equal(found.size, 9);
  assert.equal(renderedModels, 8);
  assert.equal(protectedCheckpoints, 1);
});

let browser;
before(async () => { browser = await chromium.launch({ headless: true }); });
after(async () => { await browser?.close(); });

const trailKey = 'acclivitas.preview.trailProgress.v1';
const attemptKey = 'acclivitas.preview.lessonAttempt.v1';
const stage = page => page.locator('[data-ped-stage]');

async function withPage(width, action) {
  const context = await browser.newContext({ viewport: { width, height: 820 }, isMobile: true, hasTouch: true, deviceScaleFactor: 1 });
  const page = await context.newPage();
  const errors = [];
  page.on('pageerror', error => errors.push(error.message));
  // A associação palavra/descrição funciona com as três fotos indisponíveis.
  await page.route('https://upload.wikimedia.org/**', route => route.abort());
  await page.addInitScript(() => Object.defineProperty(window, 'speechSynthesis', { value: undefined }));
  try {
    await page.goto(directory + '?scene=languages&embed=1&reduced=1');
    await action(page);
    assert.deepEqual(errors, []);
  } finally {
    await context.close();
  }
}

async function select(page, lang) {
  await page.locator('.course-current [data-open-catalog]').click();
  await page.locator('[data-catalog-course="' + lang + '"]').click();
}

async function current(page) {
  return stage(page).evaluate(el => {
    const { pedLang: lang, pedLevel: level, pedUnit: unit, pedStep: step, pedStage: index, pedKind: kind } = el.dataset;
    const P = window.AcclivitasPedagogy, Track = window.AcclivitasProgress;
    const target = unit ? Track.units(lang, level).find(value => value.id === unit) : null;
    const plan = kind === 'foundations' ? P.foundationPlan(lang) : P.lessonPlan(lang, level, target, target.steps.findIndex(s => s.id === step));
    const entry = plan.entries[Number(index)];
    const options = P.optionsFor(plan, Number(index));
    return {
      index: Number(index), answer: options.indexOf(entry.question?.answer), count: options.length, type: entry.type,
      photo: entry.card?.photo?.id, text: entry.question?.answer,
    };
  });
}

async function answer(page) {
  const { answer, type } = await current(page);
  assert.notEqual(type, 'production');
  assert.ok(answer >= 0);
  await page.locator('[data-ped-choose="' + answer + '"]').click();
  await page.locator('[data-ped-feedback="correct"]').waitFor();
  await page.locator('[data-ped-next]').click();
}

async function finishQuestions(page, max = 30) {
  let count = 0;
  while (await stage(page).isVisible()) {
    if (await page.locator('[data-ped-production]').isVisible()) return;
    assert.ok(count++ < max);
    await answer(page);
  }
}

test('JA A1 em 320 px ensina antes de abrir a atividade, com erros, volta e fallback de áudio e imagem', { timeout: 60000 }, async () => {
  await withPage(320, async page => {
    await select(page, 'ja');
    const reference = page.locator('.language-body > .ped-support');
    const referenceAudio = reference.locator('[data-ped-audio]');
    assert.ok(await referenceAudio.count() > 0);
    const noRects = controls => controls.evaluateAll(elements => elements.every(el => el.getClientRects().length === 0));
    assert.equal(await noRects(referenceAudio), true, 'apoio recolhido não deixa caixas de botões');
    await reference.locator(':scope > summary').click();
    assert.equal(await noRects(referenceAudio), true, 'o detalhe aninhado ainda está recolhido');
    const card = reference.locator('.ped-support-inner > details').nth(1);
    await card.locator(':scope > summary').click();
    const audio = card.locator('[data-ped-audio]').first();
    const target = await audio.evaluate(button => {
      button.scrollIntoView({ block: 'end' });
      const box = button.getBoundingClientRect();
      const nav = document.getElementById('app-nav').getBoundingClientRect();
      const hit = document.elementFromPoint(box.left + box.width / 2, box.top + box.height / 2);
      return { width: box.width, height: box.height, aboveNav: box.bottom <= nav.top + 0.5, hittable: button.contains(hit) };
    });
    assert.ok(target.width >= 44 && target.height >= 44);
    assert.equal(target.aboveNav && target.hittable, true);
    await reference.locator(':scope > summary').click();
    assert.equal(await noRects(referenceAudio), true);
    await page.locator('.chapter-card [data-begin]').click();
    await stage(page).waitFor();
    assert.equal(await stage(page).getAttribute('data-ped-kind'), 'foundations');
    assert.match(await stage(page).locator('h2').innerText(), /Hiragana/);
    for (const selector of ['[data-ped-back]', '[data-ped-stage] > .ped-examples [data-ped-audio]', '[data-ped-choose]', '[data-ped-next]']) {
      const target = await page.locator(selector).first().boundingBox();
      assert.ok(target && target.width >= 44 && target.height >= 44, selector);
    }
    assert.equal(await page.locator('[data-ped-next]').isDisabled(), true);
    assert.equal(await page.locator('.lesson-screen').count(), 0);

    const state = await current(page);
    await page.locator('[data-ped-choose="' + ((state.answer + 1) % state.count) + '"]').click();
    await page.locator('[data-ped-feedback="incorrect"]').waitFor();
    await page.reload();
    await page.locator('[data-ped-feedback="incorrect"]').waitFor();
    assert.equal(await stage(page).getAttribute('data-ped-errors'), '1');
    assert.equal(await page.locator('[data-ped-next]').isDisabled(), true);
    await page.getByRole('button', { name: 'Ouvir あ', exact: true }).click();
    await page.locator('.ped-screen > [data-ped-audio-status]').filter({ hasText: /Use o texto|Voz indisponível/ }).waitFor();

    await page.locator('[data-ped-back]').click();
    await select(page, 'ko');
    await page.locator('.chapter-card [data-begin]').click();
    assert.equal(await stage(page).getAttribute('data-ped-errors'), '0');
    assert.match(await stage(page).locator('h2').innerText(), /Jamo/);
    await page.locator('[data-ped-back]').click();
    await select(page, 'ja');
    await page.locator('.chapter-card [data-begin]').click();
    await page.locator('[data-ped-feedback="incorrect"]').waitFor();

    let photoCount = 0, modelSeen = false;
    for (let n = 0; n < 22 && await stage(page).isVisible(); n++) {
      const { photo, type } = await current(page);
      if (photo && type === 'guided') {
        photoCount++;
        const fallback = page.locator('[data-ped-photo-fallback]');
        await fallback.waitFor();
        assert.match(await fallback.innerText(), /Use a descrição/);
        await page.locator('.ped-credit summary').click();
        assert.match(await page.locator('.ped-credit').innerText(), /CC0 1.0/);
      }
      if (await page.locator('.ped-breakdown').isVisible()) {
        modelSeen = true;
        assert.match(await page.locator('.ped-breakdown').innerText(), /hajimemashite/);
        assert.match(await page.locator('.ped-model').first().innerText(), /はじめまして、マリア・ソウザです。/);
        await page.locator('.ped-screen > .ped-support summary').first().click();
        await page.getByText('Tabela de kana', { exact: true }).click();
        const fits = await page.locator('.ped-screen').evaluate(el => el.scrollWidth <= el.clientWidth);
        assert.equal(fits, true);
      }
      await answer(page);
    }
    assert.equal(photoCount, 3);
    assert.equal(modelSeen, true);
    await page.locator('.lesson-screen').waitFor();
    assert.equal(await page.locator('.lesson-progress').getAttribute('aria-valuenow'), '0');
    assert.equal(await page.evaluate(key => localStorage.getItem(key), trailKey + ':ja:A1'), null);

    const items = copy(Progress.unitFor('ja', 'A1').steps[0].items);
    for (const [index, item] of items.entries()) {
      if (item.options) await page.locator('[data-study-answer="' + (index === 0 ? (item.correctIndex + 1) % item.options.length : item.correctIndex) + '"]').click();
      else {
        await page.locator('#study-text').fill(item.accepted[0]);
        if (item.kind === 'GAP') {
          await page.locator('.exercise-prompt .ped-support > summary').click();
          assert.equal(await page.locator('#study-text').inputValue(), item.accepted[0]);
          await page.reload();
          assert.equal(await page.locator('#study-text').inputValue(), item.accepted[0]);
        }
      }
      await page.locator('[data-confirm-study]').click();
      await page.locator('[data-next-exercise]').click();
    }
    const raw = await page.evaluate(key => localStorage.getItem(key), trailKey + ':ja:A1');
    assert.equal(Progress.parse(raw, 'ja', 'A1'), 1);
  });
});


test('B2 em 390 px guarda produção, consulta sob demanda e diferencia níveis', { timeout: 30000 }, async () => {
  await withPage(390, async page => {
    await select(page, 'ko');
    await page.locator('[data-level="B2"]').click();
    await page.locator('.chapter-card [data-begin]').click();
    assert.equal(await stage(page).getAttribute('data-ped-level'), 'B2');
    assert.equal(await page.locator('.ped-model-support').getAttribute('open'), null);
    const geometry = await page.evaluate(() => {
      const status = document.querySelector('#phone > .status').getBoundingClientRect();
      const back = document.querySelector('[data-ped-back]').getBoundingClientRect();
      return { statusBottom: status.bottom, backTop: back.top };
    });
    assert.ok(geometry.backTop >= geometry.statusBottom, JSON.stringify(geometry));
    const models = page.locator('.ped-model-support').first();
    await models.locator(':scope > summary').click();
    const secondModelAudio = models.locator('.ped-model').nth(1).locator('[data-ped-audio]').first();
    assert.ok(await secondModelAudio.getAttribute('data-ped-audio'));
    assert.doesNotMatch(await secondModelAudio.getAttribute('data-ped-audio'), /^(Apresente|A loja|Dê|Indique|Introduza|Use a terminação)/);
    await models.locator(':scope > summary').click();
    await finishQuestions(page);
    const field = page.locator('[data-ped-production]');
    await field.waitFor();
    assert.equal(await page.locator('[data-ped-next]').isDisabled(), true);
    const response = '장점은 있지만 안전을 검토해야 합니다. <img src=x>';
    await field.fill(response);
    await page.reload();
    assert.equal(await field.inputValue(), response);
    assert.equal(await page.locator('[data-ped-production] img').count(), 0);

    await field.dispatchEvent('compositionstart');
    await field.dispatchEvent('keydown', { key: 'Escape', isComposing: true, keyCode: 229, bubbles: true });
    assert.equal(await field.isVisible(), true);
    await field.dispatchEvent('compositionend');
    await page.locator('[data-ped-back]').click();
    await page.locator('[data-level="B1"]').click();
    await page.locator('.chapter-card [data-begin]').click();
    assert.equal(await stage(page).getAttribute('data-ped-stage'), '0');
    assert.equal(await stage(page).getAttribute('data-ped-level'), 'B1');
    await page.locator('[data-ped-back]').click();
    await page.locator('[data-level="B2"]').click();
    await page.locator('.chapter-card [data-begin]').click();
    assert.equal(await field.inputValue(), response);
    await page.locator('[data-ped-self-review]').check();
    await page.locator('[data-ped-next]').click();
    await page.locator('.lesson-screen').waitFor();
    assert.equal(await page.evaluate(key => localStorage.getItem(key), trailKey + ':ko:B2'), null);
  });
});

test('EN A1 em 320 px: prática sem modelo, revisão sob pedido, erro, recarga e glossário ilustrado sem rede', { timeout: 60000 }, async () => {
  await withPage(320, async page => {
    await select(page, 'en');
    await page.locator('.chapter-card [data-begin]').click();
    await stage(page).waitFor();
    let checked = false;
    for (let n = 0; n < 30 && await stage(page).getAttribute('data-ped-kind') === 'foundations'; n++) {
      const state = await current(page);
      const subtitle = await page.locator('.ped-header > p:last-child').innerText();
      assert.match(subtitle, state.type === 'guided' ? /Com apoio/ : /Agora sem o modelo/);
      if (state.type !== 'transfer' || !state.photo || checked) { await answer(page); continue; }
      checked = true;
      const review = page.locator('[data-ped-review]');
      assert.equal(await review.getAttribute('open'), null);
      assert.equal(await review.locator('.ped-examples').isVisible(), false);
      const outside = await stage(page).evaluate(el => {
        const clone = el.cloneNode(true);
        clone.querySelectorAll('details, .ped-options, figure').forEach(node => node.remove());
        return clone.textContent.toLowerCase();
      });
      assert.ok(!outside.includes(state.text.toLowerCase()), 'a palavra não aparece antes da resposta');
      assert.equal(await stage(page).locator('[data-ped-photo]').count(), 1);
      await page.locator('[data-ped-photo-fallback]').waitFor();
      assert.match(await page.locator('[data-ped-photo-fallback]').innerText(), /Use a descrição/);

      await page.locator('[data-ped-choose="' + ((state.answer + 1) % state.count) + '"]').click();
      await page.locator('[data-ped-feedback="incorrect"]').waitFor();
      await page.reload();
      await page.locator('[data-ped-feedback="incorrect"]').waitFor();
      assert.equal(await stage(page).getAttribute('data-ped-type'), 'transfer');
      assert.equal(await stage(page).getAttribute('data-ped-errors'), '1');
      const summary = review.locator(':scope > summary');
      const box = await summary.boundingBox();
      assert.ok(box && box.height >= 44);
      await summary.click();
      assert.equal(await review.locator('.ped-examples').isVisible(), true);
      assert.ok((await review.innerText()).toLowerCase().includes(state.text.toLowerCase()));
      await answer(page);
    }
    assert.equal(checked, true);
    assert.equal(await stage(page).getAttribute('data-ped-kind'), 'lesson');

    await page.locator('.ped-screen > .ped-support > summary').click();
    const glossary = page.locator('.ped-screen [data-ped-glossary]');
    assert.equal(await glossary.getAttribute('open'), null);
    await glossary.locator(':scope > summary').click();
    const words = glossary.locator('[data-ped-glossary-word]');
    assert.deepEqual(await words.evaluateAll(items => items.map(item => item.dataset.pedGlossaryWord)),
      ['apple', 'water', 'book', 'coffee', 'station']);
    assert.equal(await glossary.locator('.ped-credit').count(), 5);
    assert.equal(await glossary.locator('[data-ped-audio]').count(), 5);
    await words.nth(1).scrollIntoViewIfNeeded();
    await words.nth(1).locator('[data-ped-photo-fallback]').waitFor();
    const fits = await page.locator('.ped-screen').evaluate(el => el.scrollWidth <= el.clientWidth);
    assert.equal(fits, true);
    for (const target of await glossary.locator('[data-ped-audio]').all()) {
      await target.scrollIntoViewIfNeeded();
      const size = await target.boundingBox();
      assert.ok(size && size.width >= 44 && size.height >= 44);
    }
    await page.reload();
    await stage(page).waitFor();
    assert.equal(await stage(page).getAttribute('data-ped-kind'), 'lesson');
    assert.equal(await page.locator('.ped-screen [data-ped-glossary] [data-ped-glossary-word]').count(), 5);
    assert.equal(await page.evaluate(key => localStorage.getItem(key), trailKey + ':en:A1'), null);
  });
});

test('retoma tentativa v1 e recusa URL direta sem tentativa nem preparação', { timeout: 30000 }, async () => {
  await withPage(390, async page => {
    await page.goto(directory + '?scene=study&embed=1');
    await stage(page).waitFor();
    assert.equal(await stage(page).getAttribute('data-ped-kind'), 'foundations');
    await page.evaluate(key => {
      const unit = window.AcclivitasProgress.unitFor('ja', 'A1');
      const items = unit.steps[0].items, index = items.findIndex(item => !item.options);
      localStorage.setItem(key + ':last', JSON.stringify({ language: 'ja', level: 'A1', source: 'trilha' }));
      localStorage.setItem(key + ':ja:A1:path', JSON.stringify({
        v: 1, language: 'ja', level: 'A1', source: 'trilha',
        index, selected: -1, typed: '保存する下書き', checked: false,
        answers: items.slice(0, index).map((item, index) => ({ index, answer: item.options[0] })), savedAt: Date.now(),
      }));
    }, attemptKey);
    await page.goto(directory + '?scene=study&embed=1');
    await page.locator('.lesson-screen').waitFor();
    assert.equal(await page.locator('#study-text').inputValue(), '保存する下書き');
    await page.locator('.exercise-prompt .ped-support > summary').click();
    assert.equal(await page.locator('#study-text').inputValue(), '保存する下書き');
  });
});
