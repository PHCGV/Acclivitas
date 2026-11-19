// Registra o curso de francês A1–B2 na biblioteca da prévia: compila a fonte estática french-a1-b2-data.js com o
// compilador compartilhado course-authoring.js e chama AcclivitasLibrary.registerCourse('fr', ...).
// As unidades entram DEPOIS da unidade piloto fr-a1-p01, que continua a primeira do A1 e não é repetida aqui.
// Ordem no HTML: learning-course-library.js → course-authoring.js → french-a1-b2-data.js → este arquivo → learning-courses.js.
// Conteúdo original assistido por IA; revisão humana de idioma pendente; não certifica nível do QECR.
(function () {
  'use strict';
  const data = window.AcclivitasAuthoringData && window.AcclivitasAuthoringData.fr;
  if (!window.AcclivitasLibrary || !window.AcclivitasAuthoring || !data)
    throw new Error('french-a1-b2.js: carregue learning-course-library.js, course-authoring.js e french-a1-b2-data.js antes deste arquivo');
  window.AcclivitasLibrary.registerCourse('fr', window.AcclivitasAuthoring.compileCourse('fr', data));
})();
