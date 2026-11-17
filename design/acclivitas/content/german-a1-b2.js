// Registra o curso de alemão A1–B2 na biblioteca da prévia: compila a fonte estática german-a1-b2-data.js com o
// compilador compartilhado course-authoring.js e chama AcclivitasLibrary.registerCourse('de', ...).
// O alemão NÃO tem unidade piloto na semente: é um idioma novo (metadata namePt/endonym/greeting/sample na fonte) e
// de-a1-u01 é a primeira unidade do A1, também autoral.
// Ordem no HTML: learning-course-library.js → course-authoring.js → german-a1-b2-data.js → este arquivo → learning-courses.js.
// Conteúdo original assistido por IA; revisão humana de idioma pendente; não certifica nível do QECR.
(function () {
  'use strict';
  const data = window.AcclivitasAuthoringData && window.AcclivitasAuthoringData.de;
  if (!window.AcclivitasLibrary || !window.AcclivitasAuthoring || !data)
    throw new Error('german-a1-b2.js: carregue learning-course-library.js, course-authoring.js e german-a1-b2-data.js antes deste arquivo');
  window.AcclivitasLibrary.registerCourse('de', window.AcclivitasAuthoring.compileCourse('de', data));
})();
