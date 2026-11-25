// Fontes originais: PHCGV/Acclivitas, feat/ios-beta, commit 1698823cda94e132581abd3d518e00122f3dadcf.
// Adapta as 72 unidades de cada curso ao mesmo contrato de COURSES, preservando IDs e gabaritos.
// Compilador compartilhado e dados funcionam offline; não há geração de conteúdo nesta interface.
(function () {
  'use strict';
  for (const code of ['ja', 'ko']) {
    const source = window.AcclivitasAuthoringData[code];
    const compiled = window.AcclivitasAuthoring.compileCourse(code, source);
    COURSES[code] = {
      name: compiled.metadata.namePt,
      mark: code.toUpperCase(),
      locale: source.locale,
      levels: Object.fromEntries(Object.entries(compiled.levels).map(([level, units]) => [
        level,
        units.map(unit => ({
          id: unit.id,
          title: unit.title,
          objective: unit.objective,
          description: unit.description,
          provenance: unit.provenance,
          lessons: unit.steps.map(step => step.items),
        })),
      ])),
    };
  }
})();
