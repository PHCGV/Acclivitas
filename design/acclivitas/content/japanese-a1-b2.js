// Registra o curso de japonês A1–B2 na biblioteca da prévia: compila a fonte estática japanese-a1-b2-data.js com o
// compilador compartilhado course-authoring.js e chama AcclivitasLibrary.registerCourse('ja', ...).
// O japonês NÃO tem unidade piloto na semente: é um idioma novo (metadata namePt/endonym/greeting/sample na fonte) e
// ja-a1-u01 é a primeira unidade do A1, também autoral.
// Ordem no HTML: learning-course-library.js → course-authoring.js → japanese-a1-b2-data.js → este arquivo → learning-courses.js.
// Conteúdo original assistido por IA; revisão humana de idioma pendente; não certifica nível do QECR nem equivale ao JLPT.
(function () {
  'use strict';
  const data = window.AcclivitasAuthoringData && window.AcclivitasAuthoringData.ja;
  if (!window.AcclivitasLibrary || !window.AcclivitasAuthoring || !data)
    throw new Error('japanese-a1-b2.js: carregue learning-course-library.js, course-authoring.js e japanese-a1-b2-data.js antes deste arquivo');
  window.AcclivitasLibrary.registerCourse('ja', window.AcclivitasAuthoring.compileCourse('ja', data));
})();
