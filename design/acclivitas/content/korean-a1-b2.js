// Registra o curso de coreano A1–B2 na biblioteca da prévia: compila a fonte estática korean-a1-b2-data.js com o
// compilador compartilhado course-authoring.js e chama AcclivitasLibrary.registerCourse('ko', ...).
// O coreano NÃO tem unidade piloto na semente: é um idioma novo (metadata namePt/endonym/greeting/sample na fonte) e
// ko-a1-u01 é a primeira unidade do A1, também autoral.
// Ordem no HTML: learning-course-library.js → course-authoring.js → japanese-a1-b2.js → korean-a1-b2-data.js → este
// arquivo → learning-courses.js.
// Conteúdo original assistido por IA; revisão humana de idioma pendente; não certifica nível do QECR nem equivale ao TOPIK.
(function () {
  'use strict';
  const data = window.AcclivitasAuthoringData && window.AcclivitasAuthoringData.ko;
  if (!window.AcclivitasLibrary || !window.AcclivitasAuthoring || !data)
    throw new Error('korean-a1-b2.js: carregue learning-course-library.js, course-authoring.js e korean-a1-b2-data.js antes deste arquivo');
  window.AcclivitasLibrary.registerCourse('ko', window.AcclivitasAuthoring.compileCourse('ko', data));
})();
