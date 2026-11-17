// Compilador compartilhado das fontes autorais de cursos da prévia (francês agora; italiano e alemão depois).
// Puro, determinístico e offline: não usa rede, LLM, corpus, dependências nem API. Recebe a fonte estática de dados
// window.AcclivitasAuthoringData[lang] (somente JSON; esquema em docs/curso-frances-a1-b2.md) e devolve
// { metadata, levels } no contrato de AcclivitasLibrary.registerCourse (docs/curso-multiplas-unidades.md).
// Só formata: monta prompts nos formatos do piloto, deriva ids estáveis (unidade-l1-01 … unidade-cp-05), copia a
// proveniência e acrescenta variantes de digitação. Nenhuma frase é gerada. Tudo é validado antes de devolver: um erro
// lança TypeError com a localização (ex.: "fr/B1#3 fr-b1-u03-l2-04") e nada é registrado.
(function () {
  'use strict';
  const KINDS = Object.freeze({ C: 'CHOICE', L: 'LISTEN', G: 'GAP', T: 'TEXT', S: 'SPEAK' });
  const LEVELS = Object.freeze(['A1', 'A2', 'B1', 'B2']);
  const STEP_TITLES = Object.freeze(['Lição 1', 'Lição 2', 'Lição 3', 'Lição 4', 'Checkpoint']);
  const MAX_TYPED = 400; // limite de qualquer resposta digitável ou modelo aceito (o campo da prévia aceita até 400)
  const INSTRUCTIONS = Object.freeze({
    choice: 'Leia a situação e escolha a resposta.',
    gap: 'Complete a conversa com uma expressão do banco.',
    copy1: 'Copie do texto apenas a palavra que responde à pergunta.',
    copyN: 'Copie do texto apenas as palavras que respondem à pergunta.',
  });
  const SPEAK_HELP = 'Escreva a frase como aparece; maiúsculas e ponto final não contam. A pronúncia não é avaliada.';
  const text = value => typeof value === 'string' && value.trim() !== '';
  const plain = value => Boolean(value) && typeof value === 'object' && !Array.isArray(value);
  const strings = (list, n) => Array.isArray(list) && list.length === n && list.every(text);
  function need(ok, where, message) { if (!ok) throw new TypeError(`AcclivitasAuthoring ${where}: ${message}`); }
  const escapeRe = value => value.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  // A lacuna não pode mostrar a resposta (palavras com 4+ letras) em outro ponto da frase.
  const reveals = (line, answer) => answer.length >= 4 &&
    new RegExp(`(^|[^\\p{L}])${escapeRe(answer.toLocaleLowerCase())}($|[^\\p{L}])`, 'u').test(line.toLocaleLowerCase());
  // Variantes naturais de digitação: sem o espaço tipográfico antes de ! ? ; : e sem vírgulas.
  // A prévia já ignora caixa, espaços repetidos e ponto final; acentos continuam contando.
  function variants(list) {
    const out = [];
    for (const answer of list) {
      const tight = answer.replace(/\s+([!?;:])/g, '$1');
      for (const value of [answer, tight, tight.replace(/,/g, '').replace(/\s{2,}/g, ' ')]) if (!out.includes(value)) out.push(value);
    }
    return out;
  }

  // Só apresentação: permuta cópias pelo ID estável, sem tocar na fonte ou no gabarito.
  // A mistura final evita que IDs consecutivos concentrem a resposta na mesma posição.
  function ordered(list, id) {
    let hash = 2166136261;
    for (let i = 0; i < id.length; i++) hash = Math.imul(hash ^ id.charCodeAt(i), 16777619);
    hash ^= hash >>> 16;
    hash = Math.imul(hash, 0x85ebca6b);
    hash ^= hash >>> 13;
    const offset = (hash >>> 0) % list.length;
    const copy = list.slice();
    if (hash & 16) copy.reverse();
    return copy.slice(offset).concat(copy.slice(0, offset));
  }

  // Item compacto (arrays; posições documentadas em docs/curso-frances-a1-b2.md):
  //   ["C", contexto, texto, pergunta, [4 alternativas], índice correto, explicação, pista]
  //   ["L", contexto, frase ouvida, pergunta, [4 alternativas], índice correto, explicação, pista]
  //   ["G", contexto, frase com ____, [banco de 4], resposta, explicação, pista]
  //   ["T", contexto, modo (copy1 | copyN | instrução própria), texto, pergunta, [respostas aceitas], explicação, pista]
  //   ["S", contexto, frase-modelo, explicação, pista ou null]
  function compileItem(raw, c) {
    const at = `${c.where} ${c.id}`;
    need(Array.isArray(raw) && Object.hasOwn(KINDS, raw[0]), at, 'item deve ser um array iniciado por C, L, G, T ou S');
    const kind = KINDS[raw[0]], context = raw[1];
    need(text(context) && !/[.]\s*$/.test(context), at, 'contexto ausente (sem ponto final)');
    let prompt, reference, speakText, accepted, options, correctIndex, explanation, help;
    if (kind === 'CHOICE' || kind === 'LISTEN') {
      need(raw.length === 8, at, `${kind}: esperado [tipo, contexto, texto, pergunta, alternativas, índice, explicação, pista]`);
      const [, , body, question, list, index] = raw;
      [explanation, help] = raw.slice(6);
      need(text(body) && text(question) && !body.includes('\n') && !question.includes('\n'), at, 'texto e pergunta, cada um em uma linha');
      need(strings(list, 4) && new Set(list).size === 4, at, 'quatro alternativas distintas');
      need(Number.isInteger(index) && index >= 0 && index < 4, at, 'índice correto entre 0 e 3');
      options = ordered(list, c.id); correctIndex = options.indexOf(list[index]); accepted = [list[index]];
      if (kind === 'CHOICE') { prompt = `${INSTRUCTIONS.choice}\n${body}\n${question}`; reference = list[index]; }
      else {
        need(!body.includes('\n') && /\?$/.test(question), at, 'LISTEN: frase em uma linha e pergunta terminada em "?"');
        prompt = `Situação: ${context}. Ouça. ${question}`; reference = speakText = body;
      }
    } else if (kind === 'GAP') {
      need(raw.length === 7, at, 'GAP: esperado [tipo, contexto, frase, banco, resposta, explicação, pista]');
      const [, , sentence, bank, answer] = raw;
      [explanation, help] = raw.slice(5);
      const answers = Array.isArray(answer) ? answer : [answer];
      need(text(sentence) && !sentence.includes('\n') && sentence.split('____').length === 2, at, 'GAP: uma frase com exatamente uma lacuna ____');
      need(strings(bank, 4) && new Set(bank).size === 4 && answers.length > 0 && answers.every(text) && bank.includes(answers[0]), at, 'GAP: banco de 4 expressões distintas com a resposta');
      need(!reveals(sentence, answers[0]) && !reveals(INSTRUCTIONS.gap, answers[0]), at, 'GAP: a frase ou a instrução revela a resposta');
      prompt = `${INSTRUCTIONS.gap} Banco: ${ordered(bank, c.id).join(' · ')}\n${sentence}`;
      // Uma expressão elidida liga-se ao termo seguinte; só consome espaços junto da lacuna.
      reference = /['’]$/.test(answers[0]) ? sentence.replace(/____[ \t]*/, answers[0]) : sentence.replace('____', answers[0]);
      accepted = answers.slice();
    } else if (kind === 'TEXT') {
      need(raw.length === 8, at, 'TEXT: esperado [tipo, contexto, modo, texto, pergunta, respostas, explicação, pista]');
      const [, , mode, body, question, list] = raw;
      [explanation, help] = raw.slice(6);
      const copy = mode === 'copy1' || mode === 'copyN', instruction = copy ? INSTRUCTIONS[mode] : mode;
      need(text(instruction) && text(body) && text(question) && ![instruction, body, question].some(part => part.includes('\n')) && Array.isArray(list) && list.length > 0 && list.every(text), at, 'TEXT: instrução, texto, pergunta e respostas');
      if (copy) for (const answer of list) need(body.includes(answer), at, `TEXT de cópia: "${answer}" precisa estar no texto`);
      prompt = `${instruction}\n${body}\n${question}`; reference = list[0]; accepted = variants(list);
    } else {
      need(raw.length === 5, at, 'SPEAK: esperado [tipo, contexto, frase-modelo, explicação, pista ou null]');
      const sentence = raw[2];
      [explanation, help] = raw.slice(3);
      need(text(sentence) && !sentence.includes('\n'), at, 'SPEAK: frase-modelo em uma linha');
      help = help || SPEAK_HELP;
      prompt = `Repita a frase em ${c.languageNamePt}. Confira a transcrição antes de confirmar.\n${sentence}`;
      reference = speakText = sentence; accepted = variants([sentence]);
    }
    need(text(explanation) && explanation.length >= 40, at, 'explicação em português (40+ caracteres)');
    need(text(help) && help.length >= 20, at, 'pista em português (20+ caracteres)');
    if (!options) for (const value of [reference, ...accepted]) need(value.length <= MAX_TYPED, at, `resposta digitável com mais de ${MAX_TYPED} caracteres`);
    else for (const value of options) need(value.length <= MAX_TYPED, at, `alternativa com mais de ${MAX_TYPED} caracteres`);
    const item = { id: c.id, kind, context, locale: c.locale, prompt, reference };
    if (speakText) item.speakText = speakText;
    item.accepted = accepted;
    if (options) { item.options = options; item.correctIndex = correctIndex; }
    item.explanation = explanation; item.helpPt = help;
    item.editorialStatus = c.provenance.editorialStatus; item.provenance = c.provenance.id;
    return item;
  }

  // Cena compacta (uma por etapa): um mesmo cenário autoral trabalhado nos cinco formatos, na ordem C, L, G, T, S.
  //   { goal: objetivo da etapa, ctx: contexto curto, text: texto lido (C e T), note: nota de gramática/uso em português
  //     (acrescentada a cada explicação), c: [pergunta, [4 alternativas], índice, justificativa, pista?],
  //     l: [frase ouvida, pergunta?, [4 alternativas], índice, justificativa, pista?], g: [frase com ____, [banco de 4],
  //     resposta | [respostas], justificativa, pista?], t: [modo, pergunta, [respostas aceitas], justificativa, pista?],
  //     s: [frase-modelo, justificativa, pista?] }
  // As alternativas, lacunas, gabaritos e justificativas são todos escritos nos dados; aqui só se monta o array do item.
  const SCENE_HELP = Object.freeze({
    C: 'Releia o texto com calma e localize a frase que responde exatamente à pergunta.',
    L: 'Ouça de novo e preste atenção ao verbo e às palavras-chave; o texto aparece depois da conferência.',
    G: 'Leia a frase inteira e observe sujeito, gênero, número e tempo antes de escolher no banco.',
    copy: 'Localize no texto o trecho exato e copie-o com os acentos; não acrescente palavras.',
    guided: 'Siga a instrução e reaproveite as palavras do texto; a resposta é curta e delimitada.',
  });
  const SCENE_SHAPE = Object.freeze({ c: [4, 5], l: [5, 6], g: [4, 5], t: [4, 5], s: [2, 3] });
  function sceneStep(scene, at) {
    need(plain(scene) && ['goal', 'ctx', 'text', 'note'].every(key => text(scene[key])), at, 'cena compacta: goal, ctx, text e note');
    for (const [key, [min, max]] of Object.entries(SCENE_SHAPE))
      need(Array.isArray(scene[key]) && scene[key].length >= min && scene[key].length <= max, at, `cena compacta: ${key} com ${min} a ${max} posições`);
    need(!scene.text.includes('\n') && scene.note.length >= 30, at, 'texto da cena em uma linha e nota com 30+ caracteres');
    const why = value => { need(text(value) && value.length >= 12, at, 'justificativa do item (12+ caracteres)'); return `${value} ${scene.note}`; };
    const { ctx, text: body, c, l, g, t, s } = scene, copy = t[0] === 'copy1' || t[0] === 'copyN';
    return { objective: scene.goal, items: [
      ['C', ctx, body, c[0], c[1], c[2], why(c[3]), c[4] || SCENE_HELP.C],
      ['L', ctx, l[0], l[1], l[2], l[3], why(l[4]), l[5] || SCENE_HELP.L],
      ['G', ctx, g[0], g[1], g[2], why(g[3]), g[4] || SCENE_HELP.G],
      ['T', ctx, t[0], body, t[1], t[2], why(t[3]), t[4] || (copy ? SCENE_HELP.copy : SCENE_HELP.guided)],
      ['S', ctx, s[0], why(s[1]), s[2] || null],
    ] };
  }

  // Unidade: { id, title, objective, guide, open?, steps: [5 × { objective, items: [5 itens] }] } (quatro lições e o checkpoint)
  // ou, no esquema compacto, { id, title, objective, guide, open?, scenes: [5 cenas] }.
  function compileUnit(raw, c) {
    const where = c.where;
    need(plain(raw) && typeof raw.id === 'string' && /^[a-z0-9][a-z0-9-]{1,63}$/.test(raw.id) && raw.id.startsWith(`${c.lang}-${c.level.toLowerCase()}-`), where, `id de unidade [a-z0-9-] iniciado por ${c.lang}-${c.level.toLowerCase()}-`);
    for (const key of ['title', 'objective', 'guide']) need(text(raw[key]), `${where} ${raw.id}`, `${key} ausente`);
    need(raw.open === undefined || text(raw.open), `${where} ${raw.id}`, 'open deve ser texto');
    need((raw.steps === undefined) !== (raw.scenes === undefined), `${where} ${raw.id}`, 'use steps (itens completos) ou scenes (cenas compactas), não os dois');
    const rawSteps = raw.scenes === undefined ? raw.steps
      : Array.isArray(raw.scenes) ? raw.scenes.map((scene, s) => sceneStep(scene, `${where}:${s} ${raw.id}`)) : null;
    need(Array.isArray(rawSteps) && rawSteps.length === STEP_TITLES.length, `${where} ${raw.id}`, 'cinco etapas: quatro lições e o checkpoint');
    const provenance = { ...c.provenance, externalTextSources: [] };
    const steps = rawSteps.map((step, s) => {
      const at = `${where}:${s} ${raw.id}`, tag = s === 4 ? 'cp' : `l${s + 1}`;
      need(plain(step) && text(step.objective) && Array.isArray(step.items) && step.items.length === 5, at, 'etapa com objetivo e cinco itens');
      const items = step.items.map((item, i) => compileItem(item, { ...c, provenance, id: `${raw.id}-${tag}-0${i + 1}`, where: `${where}:${s}` }));
      need(new Set(items.map(item => item.kind)).size === 5, at, 'cada etapa usa os cinco formatos');
      return { id: `${raw.id}:${s}`, title: STEP_TITLES[s], kind: s === 4 ? 'checkpoint' : 'lesson', objective: step.objective, items };
    });
    const description = [raw.objective, raw.guide, raw.open ? `Aplicação aberta (reflexão, sem correção automática): ${raw.open}` : '', c.unitFooter].filter(Boolean).join('\n');
    return { id: raw.id, title: raw.title, objective: raw.objective, description, provenance, steps };
  }

  // Curso: { locale, languageNamePt, metadata, provenance, unitFooter, unitCounts: { A1: n, ... }, levels: { A1: [...], ... } }.
  function compileCourse(lang, data) {
    need(typeof lang === 'string' && /^[a-z]{2,3}$/.test(lang), String(lang), 'código de idioma inválido');
    need(plain(data) && plain(data.levels) && plain(data.metadata) && plain(data.provenance) && plain(data.unitCounts), lang, 'esperado { locale, languageNamePt, metadata, provenance, unitFooter, unitCounts, levels }');
    for (const key of ['locale', 'languageNamePt', 'unitFooter']) need(text(data[key]), lang, `${key} ausente`);
    const prov = data.provenance;
    need(['id', 'authorship', 'editorialStatus', 'license'].every(key => text(prov[key])) && Array.isArray(prov.externalTextSources) && prov.externalTextSources.length === 0, lang,
      'provenance precisa de id, authorship, editorialStatus, license e externalTextSources vazio (nenhum texto externo importado)');
    need(/revisão humana de idioma pendente/.test(prov.editorialStatus), lang, 'estado editorial deve declarar revisão humana de idioma pendente');
    const seenUnits = new Set(), seenItems = new Set(), seenPrompts = new Set(), seenTitles = new Set(), levels = {};
    for (const level of Object.keys(data.levels)) {
      need(LEVELS.includes(level), lang, `nível ${level} fora de A1–B2`);
      const list = data.levels[level];
      need(Array.isArray(list) && list.length === data.unitCounts[level], `${lang}/${level}`, `esperadas ${data.unitCounts[level]} unidades novas; há ${Array.isArray(list) ? list.length : 0}`);
      levels[level] = list.map((raw, u) => {
        const unit = compileUnit(raw, { lang, level, locale: data.locale, languageNamePt: data.languageNamePt, provenance: prov, unitFooter: data.unitFooter, where: `${lang}/${level}#${u + 1}` });
        need(!seenUnits.has(unit.id) && !seenTitles.has(unit.title), `${lang}/${level} ${unit.id}`, 'id ou título de unidade repetido');
        seenUnits.add(unit.id); seenTitles.add(unit.title);
        for (const step of unit.steps) for (const item of step.items) {
          need(!seenItems.has(item.id) && !seenPrompts.has(item.prompt), `${lang}/${level} ${item.id}`, 'id ou enunciado de item repetido');
          seenItems.add(item.id); seenPrompts.add(item.prompt);
        }
        return unit;
      });
    }
    for (const level of Object.keys(data.unitCounts)) need(Object.hasOwn(levels, level), lang, `nível ${level} declarado em unitCounts sem unidades`);
    return { metadata: { ...data.metadata }, levels };
  }

  window.AcclivitasAuthoring = Object.freeze({ KINDS, LEVELS, STEP_TITLES, MAX_TYPED, INSTRUCTIONS, SPEAK_HELP, SCENE_HELP, variants, compileCourse });
})();
