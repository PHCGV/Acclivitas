// Progresso da trilha na prévia: lógica pura (sem DOM nem armazenamento).
// Trilha = unidades de um idioma/nível (AcclivitasLibrary.units; sem biblioteca, só window.coursePreviewUnits).
// Cada unidade: quatro lições e um checkpoint, liberados em sequência; a unidade seguinte abre quando a anterior termina.
(function () {
  'use strict';
  const STEP_COUNT = 5, ITEM_COUNT = 5, PASS_SCORE = 4, RAW_LIMIT = 2000;
  const isCount = n => Number.isInteger(n) && n >= 0 && n <= STEP_COUNT;
  const isStep = i => Number.isInteger(i) && i >= 0 && i < STEP_COUNT;
  // Só aceita a forma exportada: ids estáveis unitId:0..4, quatro "lesson" e um "checkpoint" no fim, cinco itens cada.
  const valid = unit => Boolean(unit) && typeof unit.id === 'string' && Array.isArray(unit.steps) && unit.steps.length === STEP_COUNT &&
    unit.steps.every((step, i) => step && step.id === `${unit.id}:${i}` && step.kind === (i === STEP_COUNT - 1 ? 'checkpoint' : 'lesson') && Array.isArray(step.items) && step.items.length === ITEM_COUNT);

  // Unidades do nível, na ordem; uma unidade inválida encerra a lista (nunca se pula para as seguintes).
  function units(lang, level) {
    if (typeof lang !== 'string' || typeof level !== 'string') return [];
    const library = window.AcclivitasLibrary, seed = window.coursePreviewUnits;
    const list = library ? library.units(lang, level)
      : seed && Object.hasOwn(seed, lang) && seed[lang] && Object.hasOwn(seed[lang], level) ? [seed[lang][level]] : [];
    const out = [];
    for (const unit of list) { if (!valid(unit)) break; out.push(unit); }
    return out;
  }
  // unitFor(lang, level) sem índice = primeira unidade (compatível com a prévia de uma unidade por nível).
  const unitFor = (lang, level, index = 0) => Number.isInteger(index) && index >= 0 ? units(lang, level)[index] || null : null;
  const unitIndex = (lang, level, id) => typeof id === 'string' ? units(lang, level).findIndex(unit => unit.id === id) : -1;

  // Registro guardado: {v:1, language, level, unit, passed:[ids]}; "unit" é o id da unidade e "passed" precisa ser
  // prefixo exato das etapas dela. O mesmo formato vale para todas as unidades; a chave de armazenamento as separa.
  function parse(raw, lang, level, index = 0) {
    const unit = unitFor(lang, level, index);
    if (!unit || typeof raw !== 'string' || raw.length > RAW_LIMIT) return null;
    let data; try { data = JSON.parse(raw); } catch { return null; }
    if (!data || typeof data !== 'object' || Array.isArray(data) || data.v !== 1 || data.language !== lang || data.level !== level || data.unit !== unit.id) return null;
    if (!Array.isArray(data.passed) || data.passed.length > STEP_COUNT) return null;
    return data.passed.every((id, i) => id === unit.steps[i].id) ? data.passed.length : null;
  }
  function serialize(lang, level, completed, index = 0) {
    const unit = unitFor(lang, level, index);
    if (!unit || !isCount(completed)) throw new TypeError('Progresso inválido');
    return JSON.stringify({ v: 1, language: lang, level, unit: unit.id, passed: unit.steps.slice(0, completed).map(step => step.id) });
  }

  // Dentro da unidade: etapas concluídas podem ser revistas; a seguinte é a única nova liberada; o checkpoint só depois das quatro lições.
  const canOpen = (completed, step) => isCount(completed) && isStep(step) && step <= completed;
  const status = (completed, step) => step < completed ? 'complete' : step === completed ? 'current' : 'locked';
  const nextStep = completed => isCount(completed) && completed < STEP_COUNT ? completed : null;
  // Avança no máximo uma etapa, e só quando a etapa feita é exatamente a próxima: rever não duplica nem pula.
  function record(completed, step, score) {
    if (!isCount(completed) || !isStep(step) || !Number.isInteger(score)) return completed;
    return score >= PASS_SCORE && step === completed ? completed + 1 : completed;
  }

  // Entre unidades do mesmo nível: a unidade k só abre com a k-1 concluída (5 etapas). Contagens guardadas para unidades
  // ainda bloqueadas (forjadas ou órfãs) valem 0. Cada nível é independente.
  function levelProgress(counts) {
    if (!Array.isArray(counts)) return [];
    let open = true;
    return counts.map(n => { const done = open && isCount(n) ? n : 0; open = open && done === STEP_COUNT; return done; });
  }
  function canOpenUnit(counts, index) {
    const done = levelProgress(counts);
    return Number.isInteger(index) && index >= 0 && index < done.length && (index === 0 || done[index - 1] === STEP_COUNT);
  }
  const unitStatus = (counts, index) => !canOpenUnit(counts, index) ? 'locked' : levelProgress(counts)[index] === STEP_COUNT ? 'complete' : 'current';
  // Próxima unidade a fazer (sempre liberada); null quando todas foram concluídas.
  function nextUnit(counts) { const i = levelProgress(counts).findIndex(n => n < STEP_COUNT); return i < 0 ? null : i; }
  const fallbackUnit = counts => nextUnit(counts) ?? Math.max(0, (Array.isArray(counts) ? counts.length : 1) - 1);

  window.AcclivitasProgress = Object.freeze({ STEP_COUNT, PASS_SCORE, units, unitFor, unitIndex, parse, serialize, canOpen, status, nextStep, record,
    levelProgress, canOpenUnit, unitStatus, nextUnit, fallbackUnit });
})();
