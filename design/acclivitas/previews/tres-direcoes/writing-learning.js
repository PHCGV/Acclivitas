// Fundamentos versionados da escrita. A preparação usa o mesmo armazenamento validado.
(function(root) {
  'use strict';
  const P=root.AcclivitasPedagogy,D=root.AcclivitasPedagogyData;
  const supported=lang=>['ja','ko'].includes(lang);
  const groups={
    ja:[
      ['systems','As três escritas','あ','Sons, formas e usos',['Antes de ler: as três escritas']],
      ['hiragana','Hiragana','あ','Comece pelas vogais',['Hiragana · três vogais']],
      ['katakana','Katakana e marcas','ア','Novas formas e combinações',['Katakana · vogais e duração','Marcas que mudam a leitura']],
      ['kanji','Kanji em palavras','本','Significado e leitura juntos',['O que é um kanji?']],
      ['words','Ler pequenas palavras','本','Junte escrita e significado',['Uma palavra para maçã','Uma palavra para água','Uma palavra para livro']],
      ['phrases','Primeiras frases','あ','Saudações e apresentação',['Hiragana · uma saudação em partes','Da expressão à apresentação']],
    ],
    ko:[
      ['systems','Como o hangul funciona','한','Letras em blocos de sílabas',['Antes de ler: o alfabeto hangul']],
      ['letters','Vogais e consoantes','ㅏ','Reconheça as letras',['Vogais e consoantes']],
      ['blocks','Montar sílabas','하','Ao lado ou abaixo',['Jamo · uma vogal ao lado','Vogal abaixo e dois papéis de ㅇ']],
      ['final','Consoante final','한','Um novo lugar no bloco',['Acrescente uma consoante final']],
      ['words','Ler pequenas palavras','책','Dos blocos ao significado',['Uma palavra para maçã','Uma palavra para água','Uma palavra para livro']],
      ['phrases','Primeiras frases','하','Saudações e apresentação',['Uma saudação em blocos','Da palavra à apresentação']],
    ],
  };
  const pair=(card,stage)=>[
    {card,type:'guided',question:card.guided,writingStage:stage},
    {card,type:'transfer',question:card.transfer,writingStage:stage},
  ];
  function alphabetGroups(lang) {
    if(lang==='ja')return ['hiragana','katakana'].flatMap((stage,column)=>D.kana.slice(1,10).flatMap(([group,hira,kata,readings])=>{
      const glyphs=(column===0?hira:kata).split(' '),sounds=readings.split(' '),title=(column===0?'Hiragana':'Katakana')+' · grupo '+group;
      const last=glyphs.length-1;
      return pair({title,writingAlphabet:true,examples:glyphs.map((glyph,i)=>[glyph,'leitura '+sounds[i],sounds[i]]),
        note:glyphs.map((glyph,i)=>glyph+' se lê '+sounds[i]).join('; ')+'.'+(group==='W e nasal'?' を e ヲ se leem o quando são partículas. ん e ン representam uma unidade nasal.':''),
        guided:D.question('Qual sinal representa '+sounds[0]+'?',glyphs[0],glyphs.slice(1,3),'Neste grupo, '+glyphs[0]+' representa '+sounds[0]+'.'),
        transfer:D.question('Qual sinal representa '+sounds[last]+'?',glyphs[last],glyphs.slice(0,2),'Neste grupo, '+glyphs[last]+' representa '+sounds[last]+'.'),
      },stage);
    }));
    const vowelRows=[
      [['ㅏ','아','a'],['ㅑ','야','ya'],['ㅓ','어','eo'],['ㅕ','여','yeo'],['ㅗ','오','o']],
      [['ㅛ','요','yo'],['ㅜ','우','u'],['ㅠ','유','yu'],['ㅡ','으','eu'],['ㅣ','이','i']],
    ];
    const consonantRows=[
      [['ㄱ','가','ga'],['ㄴ','나','na'],['ㄷ','다','da'],['ㄹ','라','ra'],['ㅁ','마','ma']],
      [['ㅂ','바','ba'],['ㅅ','사','sa'],['ㅇ','아','a'],['ㅈ','자','ja']],
      [['ㅊ','차','cha'],['ㅋ','카','ka'],['ㅌ','타','ta'],['ㅍ','파','pa'],['ㅎ','하','ha']],
    ];
    return [...vowelRows.map((rows,i)=>({rows,vowels:true,index:i})),...consonantRows.map((rows,i)=>({rows,vowels:false,index:i}))].flatMap(({rows,vowels,index})=>{
      const [first,second,third]=rows,last=rows.at(-1);
      const title=(vowels?'Vogais básicas':'Consoantes em sílabas')+' · grupo '+(index+1);
      return pair({title,writingAlphabet:true,
        examples:rows.map(([letter,block,reading])=>[letter+' → '+block,vowels?'Vogal em um bloco com ㅇ inicial mudo.':'Consoante neste bloco com a vogal ㅏ.',reading]),
        note:vowels?'A vogal fica em um bloco com ㅇ inicial mudo. A romanização é apoio para comparar os sons; eo e eu representam vogais próprias do coreano.':'Veja a consoante no começo de cada bloco. A leitura apresentada pertence a esse bloco. Algumas consoantes mudam de som conforme a posição. O ㅇ inicial de 아 é mudo.',
        guided:D.question('Qual '+(vowels?'vogal está em ':'consoante inicia ')+first[1]+'?',first[0],[second[0],third[0]],first[1]+' contém '+first[0]+' nesta posição.'),
        transfer:D.question('Qual letra aparece '+(vowels?'como vogal em ':'no início de ')+last[1]+'?',last[0],[first[0],second[0]],last[0]+' é a letra pedida em '+last[1]+'.'),
      },'letters');
    });
  }
  function plan(lang,legacy) {
    if(!supported(lang))return legacy;
    let entries=legacy.entries.map(entry=>({...entry}));
    if(lang==='ja')entries=entries.map(entry=>entry.card.title!=='Hiragana · três vogais'?entry:{...entry,card:{...entry.card,
      examples:[['あ','vogal a','a'],['い','vogal i','i'],['う','vogal u','u'],['え','vogal e','e'],['お','vogal o','o'],['あい','amor','ai']],
    }});
    if(lang==='ja')entries=entries.map(entry=>entry.card.title!=='Katakana · vogais e duração'?entry:{...entry,card:{...entry.card,
      examples:[['ア','vogal a','a'],['イ','vogal i','i'],['ウ','vogal u','u'],['エ','vogal e','e'],['オ','vogal o','o'],['コーヒー','café','kōhī']],
    }});
    if(lang==='ko') {
      const card={title:'Vogais e consoantes',
        examples:[['ㅎ','consoante h','h'],['ㄴ','consoante n','n'],['ㅏ','vogal a','a'],['ㅗ','vogal o','o'],['ㅣ','vogal i','i']],
        note:'As letras do hangul se chamam jamo. ㅎ e ㄴ são consoantes. ㅏ, ㅗ e ㅣ são vogais. Com ㅏ ou ㅣ, a vogal fica à direita. Com ㅗ, fica abaixo. Vamos observar cada forma antes de montar um bloco.',
        guided:D.question('Qual vogal representa a?','ㅏ',['ㅗ','ㅣ'],'ㅏ representa a. ㅗ representa o e ㅣ representa i.'),
        transfer:D.question('Qual destas letras é uma consoante?','ㄴ',['ㅏ','ㅗ'],'ㄴ é a consoante n. As outras duas letras são vogais.'),
      };
      entries.push({card,type:'guided',question:card.guided},{card,type:'transfer',question:card.transfer});
    }
    const extra=alphabetGroups(lang);
    const ordered=groups[lang].flatMap(([id,,,,titles])=>titles.flatMap((title,i)=>[
      ...entries.filter(entry=>entry.card.title===title).map(entry=>({...entry,writingStage:id})),
      ...(i===0?extra.filter(entry=>entry.writingStage===id):[]),
    ]));
    if(ordered.length!==entries.length+extra.length)throw Error('Fundamento sem estação de escrita: '+lang);
    return {...legacy,id:lang+':A1:foundations:writing-v1',writing:true,entries:ordered,cardCount:new Set(ordered.map(entry=>entry.card.title)).size};
  }
  const signature=entry=>JSON.stringify([entry.card.title,entry.type,entry.question,entry.composition||null]);
  function sync(store,current,legacy) {
    // Reaproveita somente respostas comprovadas na versão anterior. Novos conteúdos ficam pendentes.
    const old=store.get(legacy),record=store.get(current);
    const proofs=new Set(legacy.entries.slice(0,old.passed.length).map(signature));
    let changed=false;
    while(record.passed.length<current.entries.length && proofs.has(signature(current.entries[record.passed.length]))) {
      const index=record.passed.length;
      record.passed.push(P.optionsFor(current,index).indexOf(current.entries[index].question.answer));
      record.pick=null;
      changed=true;
    }
    if(changed) {record.errors=Math.max(record.errors,old.errors);store.save(current,record);}
    return current;
  }
  function stages(current,record) {
    return groups[current.lang].map(([id,title,glyph,detail])=>{
      const indexes=current.entries.flatMap((entry,index)=>entry.writingStage===id?[index]:[]);
      const start=indexes[0],end=indexes.at(-1)+1;
      const passed=Math.min(indexes.length,Math.max(0,record.passed.length-start));
      return {id,title,glyph,detail,start,end,passed,total:indexes.length,
        state:record.passed.length>=end?'done':record.passed.length>=start?'current':'locked'};
    });
  }
  root.WritingLearning=Object.freeze({supported,plan,sync,stages});
})(typeof window==='undefined'?globalThis:window);
