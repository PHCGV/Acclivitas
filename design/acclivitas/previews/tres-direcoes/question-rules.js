// Contrato de apresentação e correção da prévia. Puro, offline e compartilhado
// por lições, revisão e baralhos; não concede progresso nem saldo.
(function(root) {
  'use strict';
  function normalize(value, locale='') {
    const text=String(value??'').normalize('NFKC').toLocaleLowerCase(locale||undefined).replace(/[’‘]/g,"'").trim();
    if(/^(ja|ko)(-|$)/.test(locale))return text.replace(/[.!?。！？]+$/u,'').replace(/\s+/g,' ').trim();
    // Vírgula, ponto e dois-pontos entre dígitos podem mudar quantidade/horário.
    return text.replace(/(?<!\d)[.!?,;:¿¡]+|[.!?,;:¿¡]+(?!\d)/gu,' ').replace(/\s+/g,' ').trim();
  }
  function present(q) {
    const lines=String(q.prompt??'').split('\n');
    const mode=q.responseMode || (q.kind==='GAP'?'gap':q.kind==='SPEAK'?'repeat':
      /^(?:Copie|Copy|Copia|Extraia|Recorte)\b/i.test(lines[0])?'copy':'short');
    let view={title:lines[0],passage:lines.slice(1).join('\n'),support:'',bank:[],responseMode:mode,inputLabel:'Sua resposta'};
    if(q.kind==='GAP') {
      const [instruction,bank]=lines[0].split(/\s+(?:Banco|Bank):\s*/i);
      view={...view,title:'Complete a lacuna.',support:instruction,bank:bank?.split(' · ')||[],inputLabel:'Palavra ou expressão da lacuna'};
    } else if(q.kind==='LISTEN') {
      const match=String(q.prompt).match(/^(.*?)\bOuça\.?\s*([\s\S]*)$/i);
      view={...view,title:match?.[2]||'Ouça e responda.',passage:'',support:q.context?`Situação: ${q.context}.`:match?.[1]||''};
    } else if(q.kind==='SPEAK') {
      view={...view,title:'Repita a frase.',passage:q.speakText||q.reference,support:lines[0],inputLabel:'Transcrição de exemplo'};
    } else if(lines.length>=3) {
      view={...view,title:lines.at(-1),passage:lines.slice(1,-1).join('\n'),support:lines[0]};
    }
    return {...view,...q.presentation};
  }
  function evaluate(q,{text='',choice=null,rating,revealed=false}={}) {
    const choiceType=['CHOICE','LISTEN'].includes(q.kind)&&q.options?.length;
    const mode=present(q).responseMode;
    const accepted=q.accepted?.length?q.accepted:[q.reference];
    let ok=false,equivalent=false,completed=q.reference,given=text,expected=mode==='gap'?accepted[0]:q.reference;
    if(q.kind==='FLASH') {
      if(!revealed||!['yes','no'].includes(rating))return null;
      ok=rating==='yes';given='';
    } else if(choiceType) {
      if(!Number.isInteger(choice)||choice<0||choice>=q.options.length)return null;
      ok=choice===q.correctIndex;given=q.options[choice];expected=q.options[q.correctIndex];
    } else {
      const answer=normalize(text,q.locale);
      if(!answer)return null;
      ok=accepted.some(value=>normalize(value,q.locale)===answer);
      if(mode==='gap') {
        const sentence=present(q).passage;
        const fill=value=>/['’]$/.test(value)?sentence.replace(/____[ \t]*/,value):sentence.replace('____',value);
        const match=accepted.find(value=>normalize(value,q.locale)===answer||normalize(fill(value),q.locale)===answer);
        ok=match!==undefined;
        if(ok){completed=fill(match);equivalent=normalize(match,q.locale)!==normalize(expected,q.locale);}
      }
      if(mode==='short') {
        equivalent=ok&&normalize(expected,q.locale)!==answer;
        if(!ok)equivalent=(q.equivalents||[]).some(value=>normalize(value,q.locale)===answer);
        ok ||= equivalent;
      }
    }
    return {ok,kind:q.kind,given,expected,
      label:q.kind==='FLASH'?(ok?'Lembrei':'Não lembrei'):equivalent?'Equivalente':ok?'Correto':'Incorreto',
      ...(mode==='gap'?{completed}:{}),
      explanation:q.explanation||'',
    };
  }
  const api=Object.freeze({normalize,present,evaluate});
  root.PreviewQuestions=api;
  if(typeof module!=='undefined'&&module.exports)module.exports=api;
})(typeof window==='undefined'?globalThis:window);
