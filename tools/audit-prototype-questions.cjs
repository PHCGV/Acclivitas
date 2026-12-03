// Auditoria reproduzível do catálogo realmente carregado pelo protótipo principal.
// Os checks estruturais não substituem revisão de sentido ou revisão linguística.
const fs=require('node:fs');
const path=require('node:path');
const vm=require('node:vm');
const root=path.resolve(__dirname,'..');
function loadPrototype() {
  const state={localStorage:{getItem(){return null;},setItem(){},removeItem(){}}};
  state.window=state;vm.createContext(state);
  for(const file of [
    'previews/tres-direcoes/data.js','content/course-authoring.js',
    'content/japanese-a1-b2-data.js','content/korean-a1-b2-data.js',
    'previews/tres-direcoes/asian-courses.js','content/pedagogy-data.js',
    'content/teaching-pilot.js','previews/learning-pedagogy.js','previews/tres-direcoes/writing-learning.js',
    'previews/tres-direcoes/progressive-learning.js','previews/tres-direcoes/question-rules.js',
  ])vm.runInContext(fs.readFileSync(path.join(root,'design/acclivitas',file),'utf8'),state,{filename:file});
  return {courses:vm.runInContext('COURSES',state),L:state.ProgressiveLearning,Q:state.PreviewQuestions};
}
function audit() {
  const {courses,L,Q}=loadPrototype(),items=[],preparations=[],issues=[],languages={};
  const check=(ok,id,message)=>{if(!ok)issues.push({id,message});};
  function preparation(plan) {
    for(const [i,entry] of plan.entries.entries()) {
      if(!entry.question)continue;
      const id=plan.id+':'+i,q=entry.question;
      check(new Set(q.options).size===q.options.length,id,'Alternativas repetidas na preparação');
      check(q.options.filter(value=>value===q.answer).length===1,id,'Gabarito ausente ou duplicado');
      check(Boolean(q.feedback),id,'Preparação sem explicação');
      check(!plan.checkpoint||Boolean(entry.model),id,'Retomada sem modelo relacionado à unidade');
    }
    preparations.push({id:plan.id,kind:plan.kind,entries:plan.entries.length,questions:plan.entries.filter(e=>e.question).length});
  }
  for(const [lang,course] of Object.entries(courses)) {
    languages[lang]={units:0,lessons:0,items:0,kinds:{}};
    preparation(L.foundations(lang));
    for(const [level,units] of Object.entries(course.levels))for(const unit of units) {
      languages[lang].units++;
      for(const [step,lesson] of unit.lessons.entries()) {
        languages[lang].lessons++;preparation(L.lesson(lang,level,unit,step));
        for(const [index,q] of lesson.entries()) {
          const id=q.id||`${unit.id}:${step}:${index}`,p=Q.present(q);
          languages[lang].items++;languages[lang].kinds[q.kind]=(languages[lang].kinds[q.kind]||0)+1;
          check(Boolean(q.prompt&&q.reference&&q.explanation),id,'Enunciado, referência ou explicação ausente');
          const choices=Boolean(q.options?.length);
          if(choices) {
            check(new Set(q.options).size===q.options.length,id,'Alternativas repetidas');
            check(q.options[q.correctIndex]===q.accepted[0],id,'Índice e resposta aceita divergem');
            check(Q.evaluate(q,{choice:q.correctIndex})?.ok,id,'Gabarito de escolha rejeitado');
          } else {
            for(const answer of q.accepted||[])check(Q.evaluate(q,{text:answer})?.ok,id,'Variante cadastrada rejeitada');
            check(!Q.evaluate(q,{text:'Resposta sem relação com a atividade 𐀀'})?.ok,id,'Resposta alheia aceita');
          }
          if(q.kind==='GAP') {
            check(p.passage.split('____').length===2,id,'Lacuna ausente ou múltipla');
            check(p.bank.includes(q.accepted[0]),id,'Resposta principal fora do banco');
            check(new Set(p.bank.map(value=>Q.normalize(value,q.locale))).size>=3,id,'Banco com menos de três alternativas distintas');
            check(Q.evaluate(q,{text:q.reference})?.ok,id,'Frase preenchida rejeitada');
          }
          if(p.responseMode==='copy')check(Q.normalize(p.passage,q.locale).includes(Q.normalize(q.reference,q.locale)),id,'Trecho para copiar ausente do texto');
          if(q.prompt.split('\n').length>=3)check(Boolean(p.support),id,'Instrução omitida da apresentação');
          if(q.kind==='SPEAK')check(q.reference===q.speakText,id,'Frase de fala e referência divergem');
          items.push({id,lang,level,unit:unit.id,step,index,kind:q.kind,responseMode:p.responseMode,
            structuralReview:'checked',semanticReview:'see Luna report; no specialist certification',
            audio:q.kind==='LISTEN'?(q.audio?'file':'local voice or written alternative'):undefined});
        }
      }
    }
  }
  return {scope:'protótipo principal; dados carregados pelo index; nenhuma avaliação nativa',
    method:'verificação estrutural e de execução por item; coerência semântica independente documentada por Luna',
    languages,totals:{items:items.length,preparations:preparations.length,preparationQuestions:preparations.reduce((n,p)=>n+p.questions,0)},
    issues,items,preparations};
}
if(require.main===module) {
  const result=audit(),target=path.join(root,'output/revisao-atividades/coverage.json');
  fs.mkdirSync(path.dirname(target),{recursive:true});fs.writeFileSync(target,JSON.stringify(result,null,2)+'\n');
  console.log(JSON.stringify({totals:result.totals,languages:result.languages,issues:result.issues},null,2));
  if(result.issues.length)process.exitCode=1;
}
module.exports={loadPrototype,audit};
