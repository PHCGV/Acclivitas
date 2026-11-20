'use strict';
const assert = require('node:assert/strict');

// Os testes legados continuam avaliando as lições. Antes delas, este helper percorre
// a preparação REAL pela interface, com o currículo como gabarito. Não grava storage,
// não desliga o ensino e não altera a contagem ou os gabaritos dos exercícios.
async function completeTeaching(page) {
  let answered = 0;
  for (let guard = 0; guard < 100; guard++) {
    const screen = page.locator('#phone [data-ped-plan][data-ped-stage]');
    if (!await screen.count()) return answered;
    const item = await screen.evaluate(el => {
      const id = el.dataset.pedPlan, api = window.AcclivitasPedagogy;
      const lang = el.dataset.pedLang || id.split(':')[0];
      const level = el.dataset.pedLevel || id.split(':')[1];
      let plan;
      if (id === `${lang}:A1:foundations`) plan = api.foundationPlan(lang);
      else {
        const units = window.AcclivitasLibrary.units(lang, level);
        const unit = units.find(u => id.startsWith(`${lang}:${level}:${u.id}:`));
        const step = unit?.steps.findIndex(s => `${lang}:${level}:${unit.id}:${s.id}` === id);
        if (unit && step >= 0) plan = api.lessonPlan(lang, level, unit, step);
      }
      if (!plan) throw Error('Preparação não corresponde a um plano real: ' + id);
      const index = Number(el.dataset.pedStage), entry = plan.entries[index];
      if (!entry) throw Error('Etapa de preparação desconhecida: ' + id + '/' + index);
      return { id, index, type: entry.type, answer: entry.question?.answer,
        options: api.optionsFor(plan, index), example: plan.profile?.example || '' };
    });
    if (item.type === 'production') {
      await screen.locator('[data-ped-production]').fill(item.example);
      await screen.locator('[data-ped-self-review]').check();
    } else {
      const correct = item.options.indexOf(item.answer);
      assert.ok(correct >= 0, `${item.id}/${item.index}: gabarito presente nas alternativas`);
      await screen.locator(`[data-ped-choose="${correct}"]`).click();
      assert.equal(await screen.locator('[data-ped-feedback="correct"]').count(), 1,
        `${item.id}/${item.index}: a escolha foi conferida pelo motor da interface`);
    }
    assert.equal(await screen.locator('[data-ped-next]').isEnabled(), true,
      `${item.id}/${item.index}: ensino permite continuar depois da resposta/autoavaliação`);
    await screen.locator('[data-ped-next]').click();
    answered++;
  }
  throw Error('Preparação não terminou após 100 etapas reais');
}

module.exports = { completeTeaching };
