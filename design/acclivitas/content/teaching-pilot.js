// Authored pilot support. Candidate content; human language review remains pending.
(function (root) {
  'use strict';
  const lexicons = {
    en: { Hello: 'Olá', Hi: 'Oi', 'Good morning': 'Bom dia', Monday: 'segunda-feira', Tuesday: 'terça-feira',
      Wednesday: 'quarta-feira', Thursday: 'quinta-feira', Friday: 'sexta-feira', Saturday: 'sábado', Sunday: 'domingo',
      "Let's": 'Vamos; convite para fazer algo juntos', lunch: 'almoço', office: 'escritório', museum: 'museu',
      library: 'biblioteca', park: 'parque', meet: 'encontrar', study: 'estudar' },
    it: { 'A domani': 'Até amanhã', 'a domani': 'até amanhã', Ciao: 'Oi; tchau, conforme a situação',
      Buongiorno: 'Bom dia', Arrivederci: 'Até logo', domani: 'amanhã' },
    ja: { 'ケーキ': 'bolo', 'コーヒー': 'café', 'ノート': 'caderno' },
    ko: { '오': 'bloco lido o; ㅇ inicial mudo', '강': 'rio; ㅇ final com som ng', '아': 'bloco lido a; ㅇ inicial mudo', '공': 'bola; ㅇ final com som ng' },
  };
  function eligible(language, unitId) {
    return language === 'en' ? ['en-a1-01', 'en-a1-11'].includes(unitId)
      : language === 'it' ? /^it-a1-(?:[up]0?1|0?1)$/.test(unitId) : language === 'ko' ? unitId === 'ko-a1-foundation' : language === 'ja' && /a1/.test(unitId);
  }
  function hintsFor(language, unitId, item) {
    if (!eligible(language, unitId)) return [];
    const fields = { prompt: item.prompt, context: item.context, ...Object.fromEntries((item.options || []).map((v,i)=>[`option:${i}`,v])) };
    const hints = [];
    for (const [field, text] of Object.entries(fields)) {
      if (!text) continue;
      const occupied = [];
      for (const [surface, translation] of Object.entries(lexicons[language] || {}).sort((a,b)=>b[0].length-a[0].length)) {
        let from = 0, at;
        while ((at = text.indexOf(surface, from)) >= 0) {
          from = at + surface.length;
          if (occupied.some(([a,b])=>at < b && from > a)) continue;
          // Require complete visible tokens. Attached particles/compounds need authored contextual spans in a later lot.
          if (/[\p{L}\p{M}\p{N}]/u.test(text[at-1] || '') || /[\p{L}\p{M}\p{N}]/u.test(text[from] || '')) continue;
          occupied.push([at,from]);
          hints.push({ id: `${field}:${at}:${from}`, field, start: at, end: from, surface, translation,
            senseId: `${language}:${surface}`, editorialStatus: 'CANDIDATE_REQUIRES_HUMAN_REVIEW' });
        }
      }
    }
    return hints.sort((a,b)=>a.field.localeCompare(b.field) || a.start-b.start);
  }
  const skills = [
    { id: 'en-greeting', language: 'en', unitId: 'en-a1-01', title: 'Cumprimentar em uma conversa',
      teaching: 'Hello significa olá. Hi significa oi e é mais informal. Ambos podem iniciar uma conversa.',
      examples: [['Hello, Maya!', 'Olá, Maya!'], ['Hi, Sam!', 'Oi, Sam!']],
      variants: [
        ['Um colega chega e diz Hello. O que ele está fazendo?', ['Cumprimentando', 'Pedindo o horário', 'Se despedindo'], 0],
        ['Você vai iniciar uma conversa informal. Qual expressão serve?', ['Goodbye', 'Hi', 'Thank you'], 1],
        ['Em outra conversa, alguém diz Hello, Alex! Qual é a intenção?', ['Agradecer', 'Pedir desculpa', 'Cumprimentar'], 2],
      ] },
    { id: 'en-meeting', language: 'en', unitId: 'en-a1-11', title: 'Entender dia e lugar de um encontro',
      teaching: "Let's propõe fazer algo juntos. On acompanha dia; at pode acompanhar lugar ou hora. Em Let's meet on Monday at the library, o encontro é na segunda-feira, na biblioteca. Monday = segunda-feira; Tuesday = terça-feira; Wednesday = quarta-feira; Thursday = quinta-feira; Friday = sexta-feira. Library = biblioteca; office = escritório; park = parque; museum = museu; lunch = almoço; meet = encontrar. Yes significa sim: Yes, Thursday at the museum aceita o convite para quinta-feira no museu.",
      examples: [["Let's have lunch on Monday at the office.", 'Vamos almoçar na segunda-feira no escritório.'], ["Let's meet on Friday at the park.", 'Vamos nos encontrar na sexta-feira no parque.']],
      variants: [
        ["Aviso: Let's meet on Tuesday at the library.\nEm qual dia será o encontro?", ['Monday', 'Tuesday', 'Friday'], 1],
        ["Mensagem: Let's have lunch on Wednesday at the office.\nOnde será o almoço?", ['at the park', 'at the library', 'at the office'], 2],
        ["Diálogo: Let's meet on Thursday at the museum.\nQual resposta aceita esse encontro sem mudar dia e lugar?", ['Yes, Thursday at the museum.', 'Yes, Friday at the museum.', 'Yes, Thursday at the office.'], 0],
      ] },
    { id: 'it-farewell', language: 'it', unitId: 'it-a1-p01', title: 'Entender uma despedida com reencontro',
      teaching: 'A domani significa até amanhã: as pessoas esperam se ver no dia seguinte. Arrivederci é uma despedida cortês, sem fixar que o reencontro será amanhã. Ciao pode ser oi ou tchau, conforme a situação.',
      examples: [['A domani!', 'Até amanhã!'], ['Arrivederci!', 'Até logo!']],
      variants: [
        ['Ao sair da aula, Luca diz A domani! Quando ele espera rever a turma?', ['Hoje à noite', 'Amanhã', 'Não informa uma data'], 1],
        ['Na saída do escritório, Anna diz Arrivederci! Isso marca necessariamente um encontro amanhã?', ['Sim', 'Não'], 1],
        ['Paolo termina outra conversa com A domani! Qual sentido combina?', ['Até amanhã', 'Bom dia', 'Obrigado'], 0],
      ] },
    { id: 'ja-long-vowel', language: 'ja', unitId: 'foundation', title: 'Aplicar o prolongamento no katakana',
      teaching: 'O sinal ー prolonga a vogal anterior. ケ tem vogal e: ケー mantém e por mais tempo, como em ケーキ (bolo). コ tem vogal o: コー mantém o, como em コーヒー (café). ノ tem vogal o; em ノート (caderno), prolongue esse o.',
      examples: [['ケ → ケー → ケーキ', 'e prolongado; bolo'], ['コ → コー → コーヒー', 'o prolongado; café'], ['ノ → ノー → ノート', 'o prolongado; caderno']],
      variants: [
        ['Em コーヒー (café), qual vogal o primeiro ー prolonga?', ['a', 'e', 'o'], 2],
        ['Em ノート (caderno), qual vogal é prolongada?', ['o', 'i', 'a'], 0],
        ['Em ケーキ (bolo), qual vogal deve durar mais?', ['u', 'e', 'o'], 1],
      ] },
    { id: 'ko-ieung', language: 'ko', unitId: 'foundation', title: 'Reconhecer a posição do ㅇ',
      teaching: 'No início do bloco, ㅇ não tem som: 아 se lê a e 오 se lê o. No fim do bloco, ㅇ tem som ng: 강 termina em ng; 공 também termina em ng. Em 공, ㄱ é inicial, ㅗ é a vogal o e ㅇ está no fim.',
      examples: [['ㅇ + ㅏ → 아', 'a; ㅇ inicial mudo'], ['ㄱ + ㅏ + ㅇ → 강', 'gang; rio; ㅇ final ng'], ['ㄱ + ㅗ + ㅇ → 공', 'gong; bola; ㅇ final ng']],
      variants: [
        ['Em 아, o ㅇ inicial tem qual função sonora?', ['Som ng', 'Não tem som', 'Som g'], 1],
        ['Em 공 (bola), o ㅇ está no final. Qual som ele representa?', ['ng', 'Sem som', 'm'], 0],
        ['Compare 오 e 강. Em qual deles o ㅇ tem som ng?', ['Em 오', 'Nos dois', 'Em 강'], 2],
      ] },
  ];
  function practice(language, unitId) {
    return skills.filter(s => s.language === language && s.unitId === unitId).map(s => ({
      id: s.id, language, unitId, title: s.title, teaching: s.teaching, examples: s.examples,
      editorialStatus: 'CANDIDATE_REQUIRES_HUMAN_REVIEW',
      variants: s.variants.map(([prompt, options, correctIndex], i) => ({
        id: `${s.id}:variant:${i}`, prompt, options, correctIndex,
        feedback: s.teaching,
        lexicalHints: hintsFor(language, unitId === 'foundation' ? `${language}-a1-foundation` : unitId, { prompt, options }),
      })),
    }));
  }
  function enhance(plan, language, unitId) {
    const support = practice(language, unitId);
    if (!support.length) return plan;
    // Extend the explanation before the existing question without changing assessment IDs/answers.
    return { ...plan, entries: plan.entries.map(entry => {
      const text = JSON.stringify(entry);
      const relevant = support.filter(s => s.id === 'it-farewell' ? /[Dd]omani/.test(text)
        : s.id === 'ja-long-vowel' ? /ー/.test(text) : s.id === 'ko-ieung' ? /ㅇ|오|강/.test(text) : s.id === 'en-meeting');
      if (!relevant.length) return entry;
      const extra = relevant.map(s => s.teaching).join(' ');
      return { ...entry, ...(entry.card ? { card: { ...entry.card, note: `${entry.card.note || ''} ${extra}` } } : {}),
        ...(entry.model ? { model: { ...entry.model, speak: { ...entry.model.speak,
          explanation: `${entry.model.speak.explanation || ''} ${extra}` } } } : {}) };
    }) };
  }
  // Candidate authored support for the first HTML composition (EN02), not a
  // generator of hints from an answer key and not coverage of the whole unit.
  const nameSupport = {
    id:'en-name-sam-v1',objectiveIds:['EN02'],familyId:'en-name-statement-sam',
    editorialStatus:'CANDIDATE_REQUIRES_HUMAN_REVIEW',
    levels:[
      'Você vai apresentar o nome de quem fala. Qual expressão estudada serve para dizer o próprio nome?',
      '1. Escolha uma expressão estudada para se apresentar. 2. Complete com Sam. 3. Confira se a frase apresenta quem está falando.',
      'Outra pessoa, Maya, se apresenta: My name is Maya. A expressão apresenta quem fala; Maya é o nome dessa pessoa.',
      'Uma resposta possível: My name is Sam. Você viu uma solução desta questão. Depois, poderá praticar em outra situação.',
    ],
  };
  function supportFor(language,unitId,itemId,item){
    return language==='en'&&unitId==='en-a1-01'&&itemId==='en-a1-01:0:3'&&
      item?.prompt==='Escreva em inglês que seu nome é Sam.'&&item.kind==='TEXT'
      ? nameSupport : null;
  }
  const api = { version: 'teaching-pilot-1', supportVersion:'html-support-1', supportFor, lexicons, eligible, hintsFor, skills, practice, enhance };
  root.AcclivitasTeachingPilot = api;
  if (typeof module === 'object') module.exports = api;
})(typeof window === 'object' ? window : globalThis);
