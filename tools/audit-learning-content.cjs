// Revisão editorial por padrões: não certifica cada tradução ou explicação.
const fs=require('node:fs');
const path=require('node:path');
const {loadPrototype}=require('./audit-prototype-questions.cjs');
const patterns=[
  ['definição genérica de alfabetização',/Uma palavra é uma unidade|Uma expressão junta palavras|Uma frase comunica uma ideia|As letras formam blocos; os blocos formam palavras|Não são desenhos para adivinhar/i],
  ['instrução de estudo no lugar do conteúdo',/Associe a palavra ao objeto\.|Observe os sinais deste grupo e associe cada forma/i],
  ['teoria abstrata sem as expressões do idioma',/Uma argumentação útil conecta afirmação|A tese apresenta o que se defende|Um dado só sustenta uma conclusão/i],
];
function audit(){
  const {L,courses}=loadPrototype(),blocks=[],issues=[],languages={};let preparations=0,items=0;
  const check=(id,text)=>{for(const [reason,pattern]of patterns)if(pattern.test(text||''))issues.push({id,reason,text});};
  function plan(p){
    preparations++;
    p.entries.forEach((entry,index)=>{
      const id=p.id+':'+index;
      for(const text of [entry.card?.note,entry.model?.speak?.explanation,entry.question?.prompt,entry.question?.feedback])check(id,text);
      if(entry.type!=='guided')return;
      blocks.push({id,lang:p.lang,level:p.level,checkpoint:!!p.checkpoint,title:entry.card?.title||p.unit?.title,
        note:entry.card?.note||entry.model?.speak?.explanation||p.profile?.note,
        reference:entry.card?.examples||entry.model?.speak?.reference,question:entry.question?.prompt});
    });
  }
  for(const [lang,course]of Object.entries(courses)){
    languages[lang]={items:0,preparations:1};plan(L.foundations(lang));
    for(const [level,units]of Object.entries(course.levels))for(const unit of units){
      check(unit.id,unit.description);
      for(const [step,lesson]of unit.lessons.entries()){
        plan(L.lesson(lang,level,unit,step));languages[lang].preparations++;
        for(const [index,item]of lesson.entries()){
          items++;languages[lang].items++;
          for(const text of [item.prompt,item.helpPt,item.explanation])check(item.id||unit.id+':'+step+':'+index,text);
        }
      }
    }
  }
  return {date:'2026-11-27',scope:'Catálogo carregado pelo protótipo HTML; não altera Android/iOS',
    method:'Varredura completa dos padrões declarados e revisão editorial das famílias afetadas; ausência de alerta não equivale a validação linguística individual.',
    patterns:patterns.map(([reason,pattern])=>({reason,pattern:pattern.source})),totals:{items,preparations,teachingBlocks:blocks.length,uniqueTeachingNotes:new Set(blocks.map(x=>x.note)).size},languages,issues,blocks};
}
if(require.main===module){
  const result=audit(),folder=path.resolve(__dirname,'../output/revisao-ensino-2026-11-27');fs.mkdirSync(folder,{recursive:true});
  fs.writeFileSync(path.join(folder,'auditoria.json'),JSON.stringify(result,null,2)+'\n');
  console.log(JSON.stringify({totals:result.totals,issues:result.issues},null,2));
  if(result.issues.length)process.exitCode=1;
}
module.exports={audit};
