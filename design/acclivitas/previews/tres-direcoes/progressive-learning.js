// Integra ensino explícito e prática guiada à interface completa, sem pontuar a preparação.
(function (root) {
  'use strict';
  const P = root.AcclivitasPedagogy;
  const D = root.AcclivitasPedagogyData;
  const store = P.createStore({
    read: key => root.localStorage.getItem(key),
    write: (key, value) => root.localStorage.setItem(key, value),
    remove: key => root.localStorage.removeItem(key),
  });
  const esc = value => String(value ?? '').replace(/[&<>"']/g, ch => ({
    '&':'&amp;', '<':'&lt;', '>':'&gt;', '"':'&quot;', "'":'&#39;',
  })[ch]);
  const adapt = unit => ({ ...unit, steps: unit.lessons.map((items, i) => ({
    id: `${unit.id}:${i}`, kind: i === 4 ? 'checkpoint' : 'lesson', title: i === 4 ? 'Checkpoint' : `Lição ${i+1}`, items,
  })) });
  const firstLessonWords = {
    en: [['Hello / Hi','olá / oi'], ['Good morning','bom dia'], ['My name is','meu nome é'], ["I am / I’m",'eu sou'], ['your classmate','seu/sua colega de turma'], ['the new assistant','o/a novo(a) assistente'], ['Nice to meet you','prazer em conhecer você']],
    es: [['Hola','olá'], ['Buenos días','bom dia'], ['Me llamo / Mi nombre es','eu me chamo / meu nome é'], ['Soy','eu sou'], ['el nuevo alumno','o novo aluno'], ['vos sos','você é, forma regional'], ['Encantado / Encantada','prazer, conforme quem fala']],
    fr: [['Bonjour / Bonsoir','bom dia ou olá / boa noite ao chegar'], ['Salut','oi, informal'], ['Je m’appelle','eu me chamo'], ['Comment tu t’appelles ?','como você se chama?'], ['Au revoir / À demain','até logo / até amanhã'], ['Merci','obrigado(a)'], ['votre voisin','seu vizinho']],
    it: [['Buongiorno / Buonasera','bom dia / boa tarde ou noite ao chegar'], ['Ciao','oi ou tchau, informal'], ['Mi chiamo','eu me chamo'], ['Sono','eu sou'], ['Piacere','prazer'], ['Arrivederci','até logo'], ['Grazie','obrigado(a)']],
    de: [['Hallo / Guten Morgen','olá / bom dia'], ['Mein Name ist','meu nome é'], ['Ich heiße','eu me chamo'], ['Ich bin','eu sou'], ['Danke','obrigado(a)'], ['Bitte','por favor ou de nada, conforme a situação'], ['Tschüss','tchau, informal']],
    ja: [['おはようございます','bom dia, cortês','ohayō gozaimasu'], ['はじめまして','prazer no primeiro encontro','hajimemashite'], ['マリア・ソウザ','nome Maria Souza','Maria Sōza'], ['です','final cortês desta apresentação','desu'], ['よろしくおねがいします','expressão cortês ao concluir a apresentação','yoroshiku onegai shimasu'], ['うけつけのたなか','Tanaka da recepção','uketsuke no Tanaka'], ['どうぞよろしく','resposta cortês à apresentação','dōzo yoroshiku']],
    ko: [['안녕하세요','olá, cortês','an-nyeong-ha-se-yo'], ['저는','quanto a mim; introduz quem fala','jeo-neun'], ['이름이 뭐예요?','qual é o seu nome?','i-reu-mi mwo-ye-yo'], ['반가워요','prazer em conhecer','ban-ga-wo-yo'], ['직원','funcionário(a)','ji-gwon'], ['씨','tratamento cortês depois do nome de outra pessoa','ssi'], ['마르코스 / 지나','nomes Marcos / Jina','Ma-reu-ko-seu / Ji-na']],
  };
  function foundations(lang) {
    const plan = P.foundationPlan(lang);
    return { ...plan, id: plan.id + ':progressive-v2' };
  }
  function lesson(lang, level, unit, index) {
    const plan = P.lessonPlan(lang, level, adapt(unit), index);
    if (!plan) return null;
    // Cada lição ensina seu próprio modelo. Os checkpoints retomam conteúdos anteriores.
    if (!plan.checkpoint && plan.entries.some(entry => entry.model)) plan.entries = plan.entries.filter(entry => entry.model);
    if (!plan.checkpoint && ['B1','B2'].includes(level)) {
      plan.entries.push({type:'production', model:plan.entries[0]?.model,
        prompt:`Agora use o que estudou para este objetivo: ${unit.objective || unit.title}. Escreva duas frases com suas próprias informações. Releia para conferir o sentido e a ligação entre as ideias.`});
    }
    return { ...plan, id: plan.id + ':progressive-v2' };
  }
  function pending(lang, level, unit, index) {
    if (level === 'A1') {
      const plan = foundations(lang);
      if (!P.complete(store, plan)) return plan;
    }
    const plan = lesson(lang, level, unit, index);
    return plan && !P.complete(store, plan) ? plan : null;
  }
  const foreign = (text, lang, level) => P.foreignText(text, lang, level);
  function mixed(text, lang, level) {
    // Perguntas e traduções continuam em português; só os trechos da outra escrita recebem esse idioma.
    const pattern = lang === 'ja' ? /[\p{Script=Han}\p{Script=Hiragana}\p{Script=Katakana}ー・、。！？]+/gu
      : lang === 'ko' ? /[\p{Script=Hangul}]+/gu : null;
    if (!pattern) return esc(text);
    let html='',cursor=0;
    for(const match of String(text).matchAll(pattern)) {
      html+=esc(text.slice(cursor,match.index))+foreign(match[0],lang,level);
      cursor=match.index+match[0].length;
    }
    return html+esc(text.slice(cursor));
  }
  function reading(text, lang, level) {
    if (!['ja','ko'].includes(lang) || !['A1','A2'].includes(level)) return '';
    const value = P.readingFor(lang, text);
    if (!value) return '';
    const body = `<p class="reading-aid">${esc(value)}</p>`;
    return level === 'A1' ? body : `<details><summary>Ver apoio de leitura</summary>${body}</details>`;
  }
  const audio = (text, lang) => `<button type="button" class="btn text" data-action="learn-audio" data-arg="${esc(text)}" data-language="${lang}">Ouvir o exemplo</button>`;
  function examples(list, lang, level) {
    return `<ul class="learn-examples">${list.map(([word, meaning, pronunciation]) => `<li>
      <strong>${foreign(word,lang,level)}</strong><span>${esc(meaning)}</span>
      ${pronunciation && level === 'A1' ? `<small>${esc(pronunciation)} · apoio de leitura</small>` : ''}
    </li>`).join('')}</ul>`;
  }
  function model(plan, entry) {
    if (entry.card) return `<h3>${esc(entry.card.title)}</h3><p>${esc(entry.card.note)}</p>
      ${examples(entry.card.examples,plan.lang,plan.level)}${audio(entry.card.examples[0][0],plan.lang)}`;
    if (entry.model) {
      const item = entry.model.speak;
      return `<h3>${entry.recall ? 'Retome o que já estudou' : 'Veja como a frase funciona'}</h3>
        ${plan.level === 'A1' && /-a1-(?:01|p01|u01)$/.test(plan.unit.id) && plan.step.id.endsWith(':0') ? `<details class="learn-wordlist" open><summary>Palavras e expressões desta lição</summary>${examples(firstLessonWords[plan.lang],plan.lang,plan.level)}</details>` : ''}
        ${entry.fragments ? examples(entry.fragments,plan.lang,plan.level) : ''}
        <div class="learn-model">${foreign(item.reference,plan.lang,plan.level)}</div>
        ${reading(item.reference,plan.lang,plan.level)}${audio(item.reference,plan.lang)}
        <p class="learn-lines">${esc(item.explanation)}</p>
        ${!plan.checkpoint ? `<details><summary>Explicação da unidade</summary><p class="learn-lines">${esc(plan.unit.description || plan.unit.objective)}</p></details>` : ''}`;
    }
    const profile = plan.profile;
    return `<h3>${esc(profile.objective)}</h3><div class="learn-model">${foreign(profile.example,plan.lang,plan.level)}</div>
      <p>${esc(profile.translation)}</p><p>${esc(profile.note)}</p>${reading(profile.example,plan.lang,plan.level)}`;
  }
  function render(plan, showModel = false) {
    const record = store.get(plan);
    const index = record.passed.length;
    const entry = plan.entries[index];
    if (!entry) return '';
    const correct = record.pick !== null && P.optionsFor(plan,index)[record.pick] === entry.question?.answer;
    const supported = entry.type !== 'transfer' || showModel;
    const title = plan.kind === 'foundations' ? 'Comece do zero' : plan.checkpoint ? 'Prepare sua revisão' : 'Aprenda antes de praticar';
    const options = P.optionsFor(plan,index);
    return `<div class="app-page learning-page">
      <header class="screen-heading"><button type="button" class="icon-btn" data-action="learn-back" aria-label="Voltar à escolha da sessão">←</button>
        <h2 tabindex="-1">${title}</h2></header>
      <div class="learn-meta"><span>${esc(plan.kind === 'foundations' ? 'Fundamentos · A1' : plan.level + ' · ' + (plan.checkpoint ? 'Retomada' : 'Modelo da lição'))}</span><span>${index+1}/${plan.entries.length}</span></div>
      <progress class="meter" max="${plan.entries.length}" value="${index}" aria-label="Preparação concluída"></progress>
      <p class="small muted">${entry.type === 'transfer' ? 'Agora tente lembrar. Você pode rever a explicação.' : 'Leia o exemplo e pratique com apoio, no seu ritmo.'}</p>
      <section class="learn-concept">${supported ? model(plan,entry) : `<h3>Agora use o que aprendeu</h3><button type="button" class="btn secondary" data-action="learn-show">Rever explicação</button>`}</section>
      ${entry.composition ? `<div class="hangul-build" lang="ko">${entry.composition.map(esc).join(' + ')} → ${esc(P.composeHangul(entry.composition)) || '?'}</div>` : ''}
      ${entry.type === 'production' ? `<p>${esc(entry.prompt)}</p><label class="field">Sua prática<textarea id="learn-draft" rows="3" maxlength="600">${esc(record.draft)}</textarea></label>
        <label class="setting-row"><input type="checkbox" id="learn-reviewed" ${record.reviewed ? 'checked' : ''}> Reli meu texto usando o modelo.</label>` :
      `<section class="learn-practice" aria-label="Prática guiada"><h3>${esc(entry.type === 'transfer' ? 'Sem o modelo à vista' : 'Vamos praticar juntos')}</h3>
        <p class="learn-lines">${mixed(entry.question.prompt,plan.lang,plan.level)}</p>
        <div class="answers">${options.map((option,i)=>`<button type="button" class="answer ${record.pick===i ? correct ? 'is-right' : 'is-wrong' : ''}" data-action="learn-pick" data-arg="${i}" aria-pressed="${record.pick===i}" ${correct ? 'disabled' : ''}><span>${mixed(option,plan.lang,plan.level)}</span></button>`).join('')}</div></section>`}
      ${record.pick !== null ? `<div class="learn-feedback" role="status"><strong>${correct ? 'Isso mesmo.' : 'Vamos conferir juntos.'}</strong><p>${esc(entry.question.feedback)}</p>${!correct ? '<p>Tente outra opção. Esta prática não tira pontos.</p>' : ''}</div>` : ''}
      <p class="learn-audio-status small" role="status"></p>
      <button type="button" class="btn primary" data-action="learn-next" ${entry.type === 'production' ? !record.reviewed ? 'disabled' : '' : !correct ? 'disabled' : ''}>Continuar</button>
      <p class="small muted">Preparação sem nota e sem bônus de tempo.</p>
    </div>`;
  }
  function reference(lang) {
    const cards=[...new Set(foundations(lang).entries.map(entry=>entry.card))];
    const chart=lang==='ja' ? `<div class="learn-chart"><table><caption>Kana: sinais e leituras para consultar</caption><thead><tr><th>Grupo</th><th>Hiragana</th><th>Katakana</th><th>Leitura</th></tr></thead><tbody>${D.kana.map(row=>`<tr>${row.map(cell=>`<td>${esc(cell)}</td>`).join('')}</tr>`).join('')}</tbody></table></div>`
      : lang==='ko' ? `<dl class="learn-jamo">${D.jamo.map(([label,symbols])=>`<div><dt>${esc(label)}</dt><dd lang="ko">${esc(symbols)}</dd></div>`).join('')}</dl>` : '';
    return `<div class="app-page learning-page"><header class="screen-heading"><button type="button" class="icon-btn" data-action="back" aria-label="Voltar">←</button><h2 tabindex="-1">Fundamentos</h2></header>
      <p class="muted">Consulte palavras, sons e exemplos sempre que precisar.</p>
      ${cards.map((card,i)=>`<details class="learn-concept" ${i===0?'open':''}><summary>${esc(card.title)}</summary><p>${esc(card.note)}</p>${examples(card.examples,lang,'A1')}${audio(card.examples[0][0],lang)}</details>`).join('')}
      ${chart}<p class="learn-audio-status small" role="status"></p></div>`;
  }
  function play(text, lang, onStatus) {
    const synthesizer = root.speechSynthesis;
    const voice = synthesizer?.getVoices().find(v=>v.localService && v.lang.replace('_','-').split('-')[0]===lang);
    if (!voice || !root.SpeechSynthesisUtterance) { onStatus('Sem voz disponível neste idioma. Use a leitura e o significado apresentados.'); return; }
    synthesizer.cancel();
    const utterance = new root.SpeechSynthesisUtterance(text);
    utterance.voice=voice; utterance.lang=voice.lang; utterance.rate=.85;
    utterance.onerror=()=>onStatus('Não foi possível reproduzir. A leitura continua disponível.');
    synthesizer.speak(utterance); onStatus('Ouvindo o exemplo.');
  }
  root.ProgressiveLearning = Object.freeze({ P, store, foundations, lesson, pending, render, reference, foreign, mixed, reading, play,
    choose:(plan,pick)=>P.choose(store,plan,pick), next:plan=>P.next(store,plan),
    saveDraft:(plan,text,reviewed)=>P.draft(store,plan,text,reviewed),
  });
})(window);
