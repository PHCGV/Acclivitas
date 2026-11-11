// Progresso da trilha na prévia: lógica pura (sem DOM nem armazenamento).
// Uma unidade por idioma/nível (window.coursePreviewUnits): quatro lições e um checkpoint, liberados em sequência.
(function () {
  'use strict';
  const STEP_COUNT = 5, ITEM_COUNT = 5, PASS_SCORE = 4, RAW_LIMIT = 2000;
  const isCount = n => Number.isInteger(n) && n >= 0 && n <= STEP_COUNT;
  const isStep = i => Number.isInteger(i) && i >= 0 && i < STEP_COUNT;

  // Só aceita a forma exportada: ids estáveis unitId:0..4, quatro "lesson" e um "checkpoint" no fim, cinco itens cada.
  function unitFor(lang, level) {
    const units = window.coursePreviewUnits;
    if (!units || typeof lang !== 'string' || typeof level !== 'string' || !Object.hasOwn(units, lang) || !Object.hasOwn(units[lang], level)) return null;
    const unit = units[lang][level];
    if (!unit || typeof unit.id !== 'string' || !Array.isArray(unit.steps) || unit.steps.length !== STEP_COUNT) return null;
    const valid = unit.steps.every((step, i) => step && step.id === `${unit.id}:${i}` && step.kind === (i === STEP_COUNT - 1 ? 'checkpoint' : 'lesson') && Array.isArray(step.items) && step.items.length === ITEM_COUNT);
    return valid ? unit : null;
  }

  // Registro guardado: {v:1, language, level, unit, passed:[ids]}; "passed" precisa ser prefixo exato da sequência.
  function parse(raw, lang, level) {
    const unit = unitFor(lang, level);
    if (!unit || typeof raw !== 'string' || raw.length > RAW_LIMIT) return null;
    let data; try { data = JSON.parse(raw); } catch { return null; }
    if (!data || typeof data !== 'object' || Array.isArray(data) || data.v !== 1 || data.language !== lang || data.level !== level || data.unit !== unit.id) return null;
    if (!Array.isArray(data.passed) || data.passed.length > STEP_COUNT) return null;
    return data.passed.every((id, i) => id === unit.steps[i].id) ? data.passed.length : null;
  }

  function serialize(lang, level, completed) {
    const unit = unitFor(lang, level);
    if (!unit || !isCount(completed)) throw new TypeError('Progresso inválido');
    return JSON.stringify({ v: 1, language: lang, level, unit: unit.id, passed: unit.steps.slice(0, completed).map(step => step.id) });
  }

  // Etapas concluídas podem ser revistas; a seguinte é a única nova liberada; o checkpoint só depois das quatro lições.
  const canOpen = (completed, step) => isCount(completed) && isStep(step) && step <= completed;
  const status = (completed, step) => step < completed ? 'complete' : step === completed ? 'current' : 'locked';
  const nextStep = completed => isCount(completed) && completed < STEP_COUNT ? completed : null;

  // Avança no máximo uma etapa, e só quando a etapa feita é exatamente a próxima: rever não duplica nem pula.
  function record(completed, step, score) {
    if (!isCount(completed) || !isStep(step) || !Number.isInteger(score)) return completed;
    return score >= PASS_SCORE && step === completed ? completed + 1 : completed;
  }

  window.AcclivitasProgress = Object.freeze({ STEP_COUNT, PASS_SCORE, unitFor, parse, serialize, canOpen, status, nextStep, record });
})();
