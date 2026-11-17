// Biblioteca de cursos da prévia: trilhas de unidades por idioma e nível (window.coursePreviewTracks).
// Ordem dos scripts (ver docs/curso-multiplas-unidades.md):
//   learning-content.js → learning-unit-content.js → learning-course-library.js → ../content/*.js (registerCourse)
//   → learning-courses.js (fecha o registro) → learning-progress.js → welcome-motion-prototype.js
// window.coursePreviewUnits[lang][level] continua sendo a PRIMEIRA unidade de cada trilha (compatível com a prévia anterior).
// As unidades exportadas (EN/ES e pilotos FR/IT) entram como primeira unidade e nunca são substituídas.
(function () {
  'use strict';
  const LEVELS = Object.freeze(['A1', 'A2', 'B1', 'B2']), KINDS = Object.freeze(['CHOICE', 'GAP', 'LISTEN', 'SPEAK', 'TEXT']);
  const STEP_COUNT = 5, ITEM_COUNT = 5, MAX_UNITS = 48, REQUIRED_META = ['namePt', 'endonym', 'greeting', 'sample'];
  const first = window.coursePreviewUnits || (window.coursePreviewUnits = {});
  const tracks = window.coursePreviewTracks = {};
  const metadata = {};
  let closed = false;
  const plain = value => Boolean(value) && typeof value === 'object' && !Array.isArray(value);
  const own = (obj, key) => plain(obj) && Object.hasOwn(obj, key);
  const text = value => typeof value === 'string' && value.trim() !== '';
  function check(ok, where, message) { if (!ok) throw new TypeError(`registerCourse ${where}: ${message}`); }

  // Forma comum a toda unidade: quatro lições e um checkpoint, ids unitId:0..4, cinco itens por etapa.
  // Unidades registradas também precisam de id em [a-z0-9-] (o id entra nas chaves de armazenamento).
  function shapeOk(unit, strict) {
    return plain(unit) && typeof unit.id === 'string' && (!strict || /^[a-z0-9][a-z0-9-]{1,63}$/.test(unit.id)) &&
      Array.isArray(unit.steps) && unit.steps.length === STEP_COUNT &&
      unit.steps.every((step, i) => plain(step) && step.id === `${unit.id}:${i}` && step.kind === (i === STEP_COUNT - 1 ? 'checkpoint' : 'lesson') &&
        text(step.title) && Array.isArray(step.items) && step.items.length === ITEM_COUNT);
  }
  function checkItem(item, where, prov) {
    check(plain(item) && text(item.id), where, 'item sem id');
    const at = `${where} ${item.id}`;
    check(KINDS.includes(item.kind), at, `kind deve ser ${KINDS.join('/')}`);
    for (const key of ['context', 'prompt', 'reference', 'explanation', 'locale', 'editorialStatus']) check(text(item[key]), at, `${key} ausente`);
    check(item.provenance === prov.id, at, 'provenance deve ser o id da proveniência da unidade');
    check(Array.isArray(item.accepted) && item.accepted.length > 0 && item.accepted.every(text), at, 'accepted vazio');
    if (item.kind === 'CHOICE' || item.kind === 'LISTEN') {
      check(Array.isArray(item.options) && item.options.length === 4 && item.options.every(text) && new Set(item.options).size === 4, at, 'quatro alternativas distintas');
      check(Number.isInteger(item.correctIndex) && item.accepted.length === 1 && item.options[item.correctIndex] === item.accepted[0], at, 'gabarito: options[correctIndex] === accepted[0]');
    } else check(item.options === undefined, at, 'alternativas só em CHOICE/LISTEN');
    if (item.kind === 'LISTEN' || item.kind === 'SPEAK') check(text(item.speakText), at, 'speakText ausente');
    if (item.kind === 'GAP') check(/Banco:\s*\S/.test(item.prompt) && item.prompt.includes('____'), at, 'GAP precisa de "Banco:" e "____"');
  }
  function checkUnit(unit, where) {
    check(shapeOk(unit, true), where, 'forma inválida: id [a-z0-9-], quatro lições + checkpoint (ids id:0..4), cinco itens por etapa');
    for (const key of ['title', 'objective']) check(text(unit[key]), where, `${key} ausente`);
    const prov = unit.provenance;
    check(plain(prov) && ['id', 'authorship', 'editorialStatus', 'license'].every(key => text(prov[key])) && Array.isArray(prov.externalTextSources), where,
      'provenance precisa de id, authorship, editorialStatus, license e externalTextSources');
    unit.steps.forEach((step, s) => step.items.forEach(item => checkItem(item, `${where}:${s}`, prov)));
  }
  // Semente: a unidade exportada de cada idioma/nível vira a trilha de uma unidade.
  for (const lang of Object.keys(first)) if (plain(first[lang])) for (const level of LEVELS)
    if (own(first[lang], level) && shapeOk(first[lang][level], false)) (tracks[lang] || (tracks[lang] = {}))[level] = [first[lang][level]];

  function knownIds() {
    const units = new Set(), items = new Set();
    for (const byLevel of Object.values(tracks)) for (const list of Object.values(byLevel)) for (const unit of list) {
      units.add(unit.id);
      for (const step of unit.steps) for (const item of step.items) if (item && typeof item.id === 'string') items.add(item.id);
    }
    return { units, items };
  }
  // registerCourse(lang, { metadata, levels: { A1: [unidade, ...], ... } })
  // - Idioma novo exige metadata.namePt, endonym, greeting e sample; opcionais: pilot (boolean) e note (texto curto).
  // - Cada lista é ACRESCENTADA depois das unidades já existentes no nível. A primeira unidade existente (ex.: piloto)
  //   pode ser repetida no início da lista somente se idêntica; nunca é substituída.
  // - Tudo é validado antes de aplicar: um erro lança TypeError e não deixa o curso pela metade.
  function registerCourse(lang, definition) {
    check(!closed, String(lang), 'registro fechado: carregue a fonte antes de learning-courses.js');
    check(typeof lang === 'string' && /^[a-z]{2,3}$/.test(lang), String(lang), 'código de idioma inválido');
    check(plain(definition) && plain(definition.levels), lang, 'esperado { metadata, levels: { A1: [...] } }');
    const meta = definition.metadata === undefined ? {} : definition.metadata;
    check(plain(meta), lang, 'metadata inválida');
    const known = own(tracks, lang) || own(metadata, lang);
    for (const key of REQUIRED_META) check(own(meta, key) ? text(meta[key]) : known, lang, `metadata.${key} obrigatório para idioma novo`);
    check(!own(meta, 'pilot') || typeof meta.pilot === 'boolean', lang, 'metadata.pilot deve ser boolean');
    check(!own(meta, 'note') || (text(meta.note) && meta.note.length <= 160), lang, 'metadata.note: texto de até 160 caracteres');
    const seen = knownIds(), staged = {};
    for (const level of Object.keys(definition.levels)) {
      check(LEVELS.includes(level), lang, `nível ${level} fora de A1–B2`);
      const list = definition.levels[level], current = own(tracks, lang) && own(tracks[lang], level) ? tracks[lang][level] : [];
      check(Array.isArray(list) && list.length > 0, `${lang}/${level}`, 'lista de unidades vazia');
      let added = list;
      if (current.length && plain(list[0]) && list[0].id === current[0].id) {
        check(list[0] === current[0] || JSON.stringify(list[0]) === JSON.stringify(current[0]), `${lang}/${level}`, `${current[0].id} difere da unidade já existente`);
        added = list.slice(1);
      }
      check(current.length + added.length <= MAX_UNITS, `${lang}/${level}`, `no máximo ${MAX_UNITS} unidades por nível`);
      added.forEach((unit, i) => {
        const where = `${lang}/${level}#${current.length + i + 1}`;
        checkUnit(unit, where);
        check(!seen.units.has(unit.id), where, `unidade ${unit.id} repetida`);
        seen.units.add(unit.id);
        for (const step of unit.steps) for (const item of step.items) { check(!seen.items.has(item.id), where, `item ${item.id} repetido`); seen.items.add(item.id); }
      });
      staged[level] = current.concat(added);
    }
    if (!own(tracks, lang)) tracks[lang] = {};
    if (!own(first, lang)) first[lang] = {};
    for (const level of Object.keys(staged)) {
      tracks[lang][level] = staged[level];
      if (!own(first[lang], level)) first[lang][level] = staged[level][0];
    }
    const picked = {};
    for (const key of [...REQUIRED_META, 'pilot', 'note']) if (own(meta, key)) picked[key] = meta[key];
    metadata[lang] = { ...(metadata[lang] || {}), ...picked };
    return Object.freeze(Object.fromEntries(LEVELS.filter(level => own(tracks[lang], level)).map(level => [level, tracks[lang][level].length])));
  }
  // Leitura: cópia da lista (os objetos de unidade são os mesmos, sem duplicar itens).
  const units = (lang, level) => own(tracks, lang) && own(tracks[lang], level) ? tracks[lang][level].slice() : [];
  const languages = () => Object.keys(metadata);
  const metadataOf = lang => own(metadata, lang) ? { ...metadata[lang] } : null;
  window.AcclivitasLibrary = Object.freeze({ LEVELS, KINDS, STEP_COUNT, ITEM_COUNT, MAX_UNITS, registerCourse, units, languages,
    metadata: metadataOf, close: () => { closed = true; }, isClosed: () => closed });
})();
