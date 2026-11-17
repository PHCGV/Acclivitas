// Registro central dos cursos da prévia: nome em português, endônimo, saudação e níveis com unidades disponíveis.
// Carregar depois de learning-content.js, learning-unit-content.js, learning-course-library.js e das fontes autorais que
// chamam registerCourse; este arquivo fecha o registro da biblioteca. Sem a biblioteca (testes em vm), usa só
// window.coursePreviewUnits. Níveis sem amostra em learning-content.js recebem metadados da primeira unidade (sem cópia de itens).
(function () {
  'use strict';
  const ALL_LEVELS = ['A1', 'A2', 'B1', 'B2'], FIELDS = ['namePt', 'endonym', 'greeting', 'sample', 'pilot', 'note'];
  const DECLARED = [
    { code: 'en', namePt: 'Inglês', endonym: 'English', greeting: 'Hello!', sample: 'Hello.', pilot: false },
    { code: 'es', namePt: 'Espanhol', endonym: 'Español', greeting: '¡Hola!', sample: 'Hola.', pilot: false },
    { code: 'fr', namePt: 'Francês', endonym: 'Français', greeting: 'Bonjour !', sample: 'Bonjour.', pilot: true },
    { code: 'it', namePt: 'Italiano', endonym: 'Italiano', greeting: 'Ciao!', sample: 'Ciao.', pilot: true },
  ];
  const library = window.AcclivitasLibrary || null;
  // Metadados das fontes autorais ajustam cursos declarados (ex.: pilot:false quando o curso deixa de ser piloto) e acrescentam idiomas.
  if (library) for (const code of library.languages()) {
    const meta = library.metadata(code);
    let course = DECLARED.find(item => item.code === code);
    if (!course) DECLARED.push(course = { code, pilot: false });
    for (const key of FIELDS) if (Object.hasOwn(meta, key)) course[key] = meta[key];
  }
  const data = window.coursePreviewData || (window.coursePreviewData = {});
  const units = window.coursePreviewUnits || {};
  const unitOf = (code, level) => Object.hasOwn(units, code) && Object.hasOwn(units[code], level) && Array.isArray(units[code][level]?.steps) && units[code][level].steps.length ? units[code][level] : null;
  const trackLength = (code, level) => library ? library.units(code, level).length : unitOf(code, level) ? 1 : 0;
  for (const course of DECLARED) for (const level of ALL_LEVELS) {
    const unit = unitOf(course.code, level);
    if (!unit) continue;
    if (!Object.hasOwn(data, course.code)) data[course.code] = {};
    if (Object.hasOwn(data[course.code], level)) continue;
    data[course.code][level] = { title: unit.title, objective: unit.objective, description: unit.description || unit.objective, unitCount: trackLength(course.code, level), nextUnits: [], items: unit.steps[0].items, pilot: unit.pilot === true };
  }
  // Só entram níveis com unidade disponível e metadados; um curso sem nenhum nível não aparece.
  const COURSES = Object.freeze(DECLARED
    .map(course => Object.freeze({ ...course, levels: Object.freeze(ALL_LEVELS.filter(level => unitOf(course.code, level) && Object.hasOwn(data[course.code] || {}, level))) }))
    .filter(course => course.levels.length));
  library?.close();
  const fold = text => String(text ?? '').normalize('NFD').replace(/\p{M}+/gu, '').toLocaleLowerCase('pt-BR').trim();
  const words = text => fold(text).split(/[^\p{L}\p{N}]+/u).filter(Boolean);
  const get = code => COURSES.find(course => course.code === code) || null;
  const has = (code, level) => Boolean(get(code)?.levels.includes(level));
  // Busca sem acento e sem caixa: cada termo precisa iniciar uma palavra do nome em português, do endônimo ou o código.
  function matches(course, query) {
    const terms = words(query);
    if (!terms.length) return true;
    const pool = [...words(course.namePt), ...words(course.endonym), course.code];
    return terms.every(term => pool.some(word => word.startsWith(term)));
  }
  const search = query => COURSES.filter(course => matches(course, query));
  window.AcclivitasCourses = Object.freeze({ list: () => COURSES, get, has, fold, matches, search });
})();
