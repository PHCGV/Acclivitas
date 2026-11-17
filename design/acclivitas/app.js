'use strict';
(() => {
  const $ = selector => document.querySelector(selector);
  const escapeHtml = value => String(value).replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
  const paths = {
    home:'M3 11 12 3l9 8M5 10v11h5v-7h4v7h5V10',
    book:'M3 4h6q3 0 3 3v14q0-3-3-3H3zm18 0h-6q-3 0-3 3m0 14q0-3 3-3h6V4',
    decks:'M7 3h13v15H7zM4 7H3v14h13v-1',
    user:'M16 7a4 4 0 1 1-8 0 4 4 0 0 1 8 0ZM4 21v-2a8 8 0 0 1 16 0v2',
    friends:'M10 7a3 3 0 1 1-6 0 3 3 0 0 1 6 0Zm10 1a3 3 0 1 1-6 0 3 3 0 0 1 6 0ZM1 21v-4a6 6 0 0 1 12 0v4m1-8a6 6 0 0 1 9 5v3',
    clock:'M21 12a9 9 0 1 1-18 0 9 9 0 0 1 18 0ZM12 6v6l4 2',
    refresh:'M20 7a9 9 0 1 0 1 9M20 2v6h-6',
    chevron:'m9 5 7 7-7 7',
    arrow:'M5 12h14m-6-6 6 6-6 6',
    back:'M19 12H5m6-6-6 6 6 6',
    check:'m5 12 4 4L20 5',
    lock:'M6 11h12v10H6zm3 0V7a3 3 0 0 1 6 0v4',
    settings:'M4 7h16M4 17h16M8 4v6m8 4v6',
    history:'M4 7a9 9 0 1 1-1 9M4 2v6h6m2-2v6l4 2',
    shield:'m12 2 8 4v6q0 7-8 10Q4 19 4 12V6Z',
    mic:'M9 5a3 3 0 0 1 6 0v7a3 3 0 0 1-6 0Zm-3 5v2a6 6 0 0 0 12 0v-2m-6 8v4m-4 0h8',
    audio:'M4 9h4l5-5v16l-5-5H4Zm13-1q4 4 0 8m3-11q7 7 0 14',
    file:'M5 2h9l5 5v15H5Zm9 0v6h5M8 12h8m-8 4h6',
    upload:'M12 16V3m-5 5 5-5 5 5M4 16v5h16v-5',
    download:'M12 3v13m-5-5 5 5 5-5M4 17v4h16v-4',
    search:'M16 10a6 6 0 1 1-12 0 6 6 0 0 1 12 0Zm-2 4 7 7',
    offline:'m3 3 18 18M3 8q2-2 4-2m4-1q6-1 10 3M6 12q2-2 5-2m6 1 1 1M10 16q2-2 4 0m-2 4h.01',
    close:'m6 6 12 12M6 18 18 6',
    play:'m8 4 12 8-12 8Z',
    pause:'M8 4v16M16 4v16',
    spark:'m12 2 3 7 7 3-7 3-3 7-3-7-7-3 7-3Z',
    target:'M21 12a9 9 0 1 1-18 0 9 9 0 0 1 18 0Zm-4 0a5 5 0 1 1-10 0 5 5 0 0 1 10 0Zm-5 0h.01',
    trophy:'M7 3h10v7a5 5 0 0 1-10 0Zm0 2H3v4q0 4 5 4m9-8h4v4q0 4-5 4m-4 2v6m-4 0h8',
    image:'M3 3h18v18H3Zm0 13 5-5 5 5 3-3 5 5M16 7h.01',
    signal:'M4 18v2m5-7v7m5-12v12m5-17v17',
    battery:'M3 7h16v11H3zm18 4v3M6 10h10v5H6z'
  };
  const icon = name => `<svg class="svg-icon" aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="${paths[name] || paths.spark}"/></svg>`;
  const img = (name='liva',cls='',alt='') => `<img src="assets/${name.startsWith('liva')?name+'-small':name}.svg" class="${cls}" alt="${alt}" width="130" height="143">`;
  const expressions={
    wave:['liva-wave','motion-wave','Liva acena para acolher','Acolher','Um aceno de boas-vindas, com os dedos soltos e um sorriso.'],
    guide:['liva-guide','motion-point','Liva aponta o próximo passo','Guiar','O indicador aponta para a próxima ação, sem cobrir o conteúdo.'],
    think:['liva-think','motion-think','Liva pensa junto com você','Pensar','Dedos recolhidos, olhar atento e uma inclinação curta para conferir.'],
    listen:['liva-listen','motion-listen','Liva presta atenção ao som','Ouvir','A mão se curva e se inclina em direção ao som.'],
    speak:['liva-speak','motion-speak','Liva acompanha a fala','Falar','A boca se abre e a mão acompanha a frase com um pulso breve.'],
    focus:['liva-focus','motion-settle','Liva sinaliza uma pausa tranquila','Pausar','Dois dedos marcam a pausa; os olhos fechados transmitem calma.'],
    celebrate:['liva-celebrate','motion-celebrate','Liva celebra o avanço com um gesto de vitória','Concluir','Gesto de vitória, sorriso aberto e um pequeno salto ao concluir.'],
    correct:['liva-correct','gesture-yes','Liva faz joinha','Acertar','O joinha reconhece a resposta e deixa a explicação em primeiro plano.'],
    error:['liva-error','gesture-no','Liva faz sinal de não com o indicador','Rever','O indicador sinaliza “não” uma vez, com orientação tranquila.']
  };
  const character=(expression,cls='')=>{const [name,motion,alt]=expressions[expression];return img(name,`liva-character ${motion} ${cls}`,alt);};
  const replayCharacter=()=>$('#phone').querySelectorAll('.liva-character').forEach(el=>el.getAnimations().forEach(animation=>{animation.cancel();animation.play();}));
  const button = (text,action,style='primary',attrs='') => `<button type="button" class="button ${style}" data-action="${action}" ${attrs}>${text}</button>`;
  const badge = (text,style='') => `<span class="app-badge ${style}">${text}</span>`;
  const notice = (title,text,style='info',symbol='i') => `<div class="notice ${style}" role="status"><span aria-hidden="true">${symbol}</span><div><b>${title}</b>${text ? `<p>${text}</p>` : ''}</div></div>`;
  const row = (ico,title,subtitle,action) => `<button type="button" class="review-row" data-action="${action}"><span class="row-icon">${icon(ico)}</span><div><strong>${title}</strong>${subtitle?`<small>${subtitle}</small>`:''}</div>${icon('chevron')}</button>`;
  const options = {
    home:[['active','Controle ativo'],['disabled','Acesso desativado'],['connecting','Aguardando conexão'],['paused','Controle pausado'],['focus','Foco ativo'],['empty','Saldo esgotado']],
    login:[['idle','Entrar'],['create','Criar conta'],['recover','Recuperar acesso'],['loading','Carregando'],['error','Falha ao entrar'],['offline','Sem conexão']],
    trail:[['started','Em andamento'],['available','Disponível'],['blocked','Bloqueada'],['done','Concluída'],['review','Em revisão'],['complete','Conclusão de unidade']],
    exercise:[['initial','Antes de responder'],['selected','Seleção pronta'],['processing','Processando'],['correct','Acerto'],['wrong','Erro com explicação'],['technical','Falha técnica'],['last','Última correção'],['result','Resultado elegível'],['focusResult','Resultado durante foco'],['noBonus','Prática com saldo'],['ceiling','Teto de bônus'],['failed','Abaixo de 4/5'],['expired','Sessão expirada'],['pausedResult','Controle pausado'],['unavailable','Aplicativo indisponível']],
    profile:[['local','Perfil local'],['identity','Personalizar avatar'],['goals','Objetivos'],['preferences','Preferências de aprendizagem'],['privacy','Privacidade'],['history','Histórico e explicações'],['account','Conta · futuro']],
    ranking:[['week','Ranking semanal'],['empty','Sem amigos'],['off','Participação desativada'],['visibility','Visibilidade'],['invites','Convites e solicitações']],
    restriction:[['exhausted','Saldo esgotado'],['focus','Foco ativo'],['ceiling','Teto de bônus'],['unavailable','Aplicativo indisponível']],
    import:[['preview','Prévia do arquivo'],['incompatible','Incompatibilidades'],['small','Menos de cinco cards'],['empty','Biblioteca vazia'],['library','Biblioteca preenchida'],['details','Detalhes e respostas aceitas'],['catalog','Catálogo AnkiWeb'],['download','Baixando'],['cancelled','Download cancelado'],['error','Falha no download'],['imported','Importação concluída']],
    onboarding:[['welcome','Apresentação'],['level','Nível inicial'],['apps','Escolher aplicativos'],['consent','Explicar acessibilidade'],['permission','Autorização no Android'],['disabled','Acesso desativado'],['connecting','Aguardando conexão'],['paused','Pronto para iniciar'],['active','Controle ativo'],['help','Ajuda contextual']],
    control:[['normal','Modo Normal'],['demo','Modo Demonstração'],['focus','Horário de foco']],
  };
  const screens = [
    ['home','Dashboard','Uma próxima ação.','O saldo fica visível sem ocupar o lugar do estudo. A próxima lição organiza o caminho; revisões e minutos conquistados têm pesos menores.','Se o foco está ativo, seu término vem antes do saldo. Controle desativado nunca parece controle ativo.'],
    ['login','Login · futuro','Uma conta é uma opção.','A entrada online tem benefícios explícitos e estados de falha. “Continuar sem conta” mantém o caminho local disponível.','Esta tela é um conceito de evolução. Não há autenticação, sincronização ou servidor nesta entrega.'],
    ['trail','Trilha','Continuidade visível.','A unidade aberta mostra quatro lições e um checkpoint. Estados usam texto, ícone e estrutura, além da cor.','Aprovação exige 4 de 5. A celebração registra avanço no curso, sem declarar proficiência ou certificação.'],
    ['exercise','Questão e correção','Responder. Entender. Seguir.','O enunciado e a ação de confirmação mantêm posições consistentes entre formatos. A explicação aparece antes de avançar.','Fala é transcrição revisável. Flashcards distinguem declaração pessoal de resposta verificada.'],
    ['profile','Perfil','Uma pessoa, vários ajustes.','Avatar, metas e preferências descrevem a experiência local. Histórico separa aprendizado, resultados e minutos.','Normal e Demonstração ficam em Controle de tempo. Nenhum modo é apresentado como conta.'],
    ['ranking','Ranking · futuro','Consistência sem competição por tempo.','O ranking considera dias de prática, até um ponto por dia. Empates compartilham posição; participação e visibilidade são escolhas.','Acertos verificados e lembranças declaradas aparecem separados. O ranking não altera saldo ou teto.'],
    ['restriction','Restrição','Uma pausa com saída clara.','O motivo aparece primeiro. Trilha, revisão e baralhos são caminhos equivalentes para estudar; a próxima lição recebe destaque.','Foco continua até o horário escolhido, mesmo com bônus. O retorno só ocorre quando permitido e é sempre explicado.'],
    ['import','Prévia Anki','Antes de importar, entender.','Quantidade, exemplos e compatibilidade vêm antes da confirmação. O modo de resposta precisa ser escolhido explicitamente.','Importar habilita uso offline. Catálogo e download usam rede; esta demonstração não baixa ou lê arquivos.']
  ];
  const defaults={home:'active',login:'idle',trail:'started',exercise:'initial',profile:'local',ranking:'week',restriction:'exhausted',import:'preview',onboarding:'welcome',control:'normal'};
  const state={screen:'home',variant:'active',version:'current',format:'choice',selection:null,answer:'',transcript:false,revealed:false,deckMode:null,level:'A1',origin:null,focus:false,reward:'balance',avatar:'liva',reduced:false,large:false,step:2};
  let toastTimer;
  const toast=text=>{ $('#toast').textContent=previewText(text);$('#toast').classList.add('visible');clearTimeout(toastTimer);toastTimer=setTimeout(()=>$('#toast').classList.remove('visible'),4500); };
  function nav(active) {
    const items=[['home','home','Hoje'],['trail','book','Inglês'],['import','decks','Baralhos'],...(state.version==='future'?[['ranking','friends','Amigos']]:[]),['profile','user','Perfil']];
    return `<nav class="app-nav" aria-label="Navegação principal do aplicativo">${items.map(([key,ico,label])=>`<button type="button" data-action="nav:${key}" ${key===active?'aria-current="page"':''}><span class="nav-icon">${icon(ico)}</span>${label}</button>`).join('')}</nav>`;
  }
  function shell(content,active='home',{title='',back='',navigation=true,future=false}={}) {
    return `<div class="phone-inner ${state.large?'large-type':''}"><div class="statusbar" aria-hidden="true"><span>9:41</span><i class="camera"></i><span class="status-icons">${icon('signal')}${icon('battery')}</span></div>${future?'<div class="future-banner">Conceito futuro</div>':''}<div class="app-toolbar">${back?`<button type="button" class="icon-button" data-action="${back}" aria-label="Voltar">${icon('back')}</button>`:`<span class="app-brand">${img('liva')}Acclivitas</span>`}${title?`<span class="app-title">${title}</span>`:''}${!back?`<button type="button" class="icon-button" data-action="control" aria-label="Controle de tempo">${icon('settings')}</button>`:'<span style="width:40px"></span>'}</div><div class="app-content" tabindex="-1">${content}</div>${navigation?nav(active):''}<div class="android-handle" aria-hidden="true"></div></div>`;
  }
  function dashboard() {
    const v=state.variant;
    const statuses={active:['✓ Controle ativo',''],disabled:['! Acesso desativado','pause'],connecting:['◷ Aguardando conexão','neutral'],paused:['Ⅱ Controle pausado','neutral'],focus:['◷ Foco até 18:00',''],empty:['Ⅱ Saldo esgotado','pause']};
    const [status,sty]=statuses[v]||statuses.active;
    const setup=['disabled','connecting','paused'].includes(v);
    return shell(`<div class="greeting"><p>Bom dia, Marina</p><h2>Um pouco hoje.<br>Mais caminho amanhã.</h2></div>
    <div class="budget-card"><div class="app-row"><p class="eyebrow">${v==='focus'?'SEU HORÁRIO DE FOCO':'TEMPO PARA SUAS REDES'}</p></div><div class="budget-amount">${v==='empty'?'00:00':v==='focus'?'18:00':'18:40'}<span>${v==='focus'?'término':'min'}</span></div>${badge(status,sty)}<div class="daily-progress" aria-hidden="true"></div><div class="budget-apps"><span class="social-icon">◎</span><span class="social-icon">♪</span><span>${v==='focus'?'Saldo preservado: 18 min 40 s':'Instagram e TikTok · saldo compartilhado'}</span></div></div>
    ${setup?`<div class="app-section">${notice(v==='disabled'?'Você pode estudar agora':v==='connecting'?'Conferindo a conexão':'O controle está pausado',v==='disabled'?'Para controlar suas redes, autorize o acesso no Android.':v==='connecting'?'O acesso foi autorizado. Falta o serviço se conectar.':'Retome quando quiser. Suas atividades continuam disponíveis.','info',v==='connecting'?'◷':'i')}${button(v==='disabled'?'Configurar controle':v==='connecting'?'Verificar conexão':'Retomar controle','onboard:'+ (v==='disabled'?'welcome':v==='connecting'?'connecting':'paused'),'secondary','style="margin-top:12px"')}</div>`:''}
    <div class="app-section next-card app-card"><div class="next-card-top"><div><p class="eyebrow">SUA PRÓXIMA LIÇÃO</p><h3>O inglês da<br>sua rotina.</h3><small>A1 · Unidade 3 · Lição 2</small></div>${character(['focus','paused'].includes(v)?'focus':v==='connecting'?'think':v==='disabled'?'wave':'guide')}</div>${button('Continuar lição '+icon('arrow'),'study:manual')}</div>
    ${row('refresh','8 revisões para hoje','Retome o que você já encontrou.','study:review')}
    <div class="mini-stats app-section"><div><b>2 de 12</b><small>unidades A1 concluídas</small></div><div><b>10 min</b><small>conquistados hoje · 2/6 bônus</small></div></div>
    <div class="subtle-links app-section"><button type="button" class="text-link" data-action="nav:import">Meus baralhos ${icon('chevron')}</button><button type="button" class="text-link" data-action="profile:history">Histórico ${icon('chevron')}</button></div><p class="app-quiet">Curso e baralhos importados disponíveis offline.</p>`);
  }
  const titlesA1=['Primeiros encontros','Pessoas e lugares','Rotina e tempo','O que você gosta','Em casa','Pela cidade','Compras do dia a dia','Comida e pedidos','Planos simples','Histórias de ontem','Viagens e direções','Revisão e descobertas'];
  const titlesA2=['Histórias e experiências','Trabalho e projetos','Planos e possibilidades','Saúde e bem-estar','Cultura e opiniões','Cidades e caminhos','Tecnologia cotidiana','Escolhas e comparações','Imprevistos','Aprender com os outros','Conversas em viagem','Conexões e revisão'];
  function trail(){
    const v=state.variant;
    if(v==='complete')return shell(`<div class="result-card"><div class="result-art">${character('celebrate')}</div><p class="eyebrow">UNIDADE 3 CONCLUÍDA</p><h2>Mais palavras.<br>Novas possibilidades.</h2><p class="app-intro">Você terminou as quatro lições e o checkpoint de Rotina e tempo.</p><div class="app-section">${badge('✓ Próxima unidade disponível','success')}</div><div class="app-card app-section"><h3>O que você gosta</h3><p>Fale sobre preferências e coisas que fazem parte do seu dia.</p></div>${button('Conhecer próxima unidade','trail:available','primary','style="margin-top:24px"')}<p class="app-quiet">Este avanço representa a conclusão de uma unidade do curso, não uma certificação de proficiência.</p></div>`,'trail');
    const locked=v==='blocked', finished=['done','review'].includes(v), available=v==='available';
    const unit=locked?4:available?1:3;
    const names=state.level==='A1'?titlesA1:titlesA2;
    return shell(`<p class="eyebrow">SEU CAMINHO NO INGLÊS</p><h2>Uma descoberta<br>por vez.</h2><div class="segmented" role="group" aria-label="Nível de inglês"><button type="button" data-action="level:A1" aria-pressed="${state.level==='A1'}">A1 · Iniciante</button><button type="button" data-action="level:A2" aria-pressed="${state.level==='A2'}">A2 · Básico</button></div><div class="unit-header"><p class="eyebrow">UNIDADE ${String(unit).padStart(2,'0')} / 12</p><h3>${names[unit-1]}</h3><p>${unit===3?'Conte o que você faz e quando faz. Um pouco do seu dia, em inglês.':'Palavras e estruturas para conversas do dia a dia.'}</p>${badge(locked?'🔒 Conclua o checkpoint anterior':finished?'✓ Unidade concluída':available?'Disponível para começar':'1 de 4 lições concluída')}</div>
    <h3>${v==='review'?'Revisite esta unidade':'Seu próximo passo'}</h3><ol class="lesson-list">${['Palavras da rotina','Fale sobre o seu dia','Perguntas e horários','Juntando as ideias','Checkpoint da unidade'].map((name,i)=>{
      const done=finished||(!available&&!locked&&i===0),current=!locked&&!finished&&i===(available?0:1),unlocked=done||current;
      return `<li class="lesson-item ${done?'done':current?'current':'locked'}"><span class="lesson-dot" aria-hidden="true">${done?'✓':current?icon('play'):icon('lock')}</span><h4>${i===4?'Checkpoint':`Lição ${i+1}`} · ${name}</h4><small>${done?'Concluída · disponível para revisão':current?'Disponível · 5 atividades':i===4?'Bloqueado · conclua as quatro lições':'Bloqueada · conclua a etapa anterior'}</small>${unlocked?button(done?'Rever lição':'Começar lição',done?'study:review':'study:manual',current?'primary':'secondary'):''}</li>`;
    }).join('')}</ol><p class="app-small">Cada etapa exige pelo menos 4 acertos em 5 para avançar.</p><div class="app-section"><h3>Todas as unidades</h3>${names.map((name,i)=>`<button type="button" class="unit-summary" data-action="unit:${i+1}"><span>${String(i+1).padStart(2,'0')}</span><div><h4>${name}</h4><small>${i<2?'Concluída · revisar':i===2?'Em andamento':'Bloqueada · siga a sequência'}</small></div>${icon(i<2?'check':i===2?'chevron':'lock')}</button>`).join('')}</div>`,'trail');
  }
  function restriction(){
    const focus=state.variant==='focus',ceiling=state.variant==='ceiling',unavailable=state.variant==='unavailable';
    return shell(`<div class="restriction-art">${character(unavailable?'think':'focus')}${badge(focus?'◷ Até 18:00':'Ⅱ Pausa no Instagram')}</div><p class="eyebrow">UM ESPAÇO PARA APRENDER</p><h2>${focus?'Seu foco continua.<br>O estudo cabe aqui.':'Uma pausa.<br>Uma nova descoberta.'}</h2><p class="restriction-copy">${focus?'As redes ficam em pausa até 18:00. Estudar pode conquistar minutos, mas não encerra esse horário.':ceiling?'Seu saldo terminou e os 6 bônus de hoje já foram usados. Você pode continuar estudando sem liberar mais tempo.':unavailable?'O aplicativo de origem não está disponível. Você pode estudar e voltar à tela inicial.':'Seu saldo terminou. Uma sessão elegível de 5 atividades, com pelo menos 4 resultados positivos, pode liberar +5 minutos.'}</p><div class="app-stack"><button type="button" class="study-option recommended" data-action="study:restriction"><span>${icon('book')}</span><div><b>Continuar trilha</b><small>A1 · Rotina e tempo</small></div>${icon('chevron')}</button><button type="button" class="study-option" data-action="study:restriction-review"><span>${icon('refresh')}</span><div><b>Revisar</b><small>8 atividades para retomar</small></div>${icon('chevron')}</button><button type="button" class="study-option" data-action="study:restriction-deck"><span>${icon('decks')}</span><div><b>Estudar baralho</b><small>Escolha entre seus baralhos</small></div>${icon('chevron')}</button></div><p class="app-quiet">Sem pressa. As explicações continuam disponíveis.</p>${button('Ir para o início do Acclivitas','nav:home','secondary')}`,'home',{navigation:false});
  }
  function result(){
    const v=state.variant;
    const focused=v==='focusResult'||(v==='result'&&state.focus), failed=v==='failed', eligible=['result','focusResult','unavailable'].includes(v);
    const noBonus={noBonus:['Prática registrada, sem bônus','Esta sessão começou com saldo disponível. Ela continua contando para seu aprendizado.'],ceiling:['Teto de bônus atingido','Você já conquistou os 6 bônus deste período. Trilha, revisão e baralhos compartilham o mesmo teto.'],failed:['Mais uma oportunidade de praticar','Foram 3 resultados positivos em 5. Para aprovação e bônus elegível, são necessários pelo menos 4.'],expired:['Esta sessão expirou','O período de controle mudou. Seu estudo foi registrado, mas a sessão não pode liberar tempo.'],pausedResult:['Controle pausado','O controle foi pausado durante a sessão. Seu estudo fica registrado, sem retorno automático à rede.']};
    const detail=noBonus[v];
    return shell(`<div class="result-card"><div class="result-art">${character(failed?'think':focused?'focus':'celebrate')}</div><p class="eyebrow">SESSÃO CONCLUÍDA</p><h2>${failed?'Cada explicação<br>abre um caminho.':'Mais um pouco<br>de inglês com você.'}</h2><div class="result-score">${failed?'3':'4'}<span> / 5</span></div><p>${state.format==='flashcard'?'lembranças declaradas nesta sessão':'respostas verificadas corretas'}</p><div class="app-section">${eligible?notice('+5 minutos conquistados',focused?'O foco continua até 18:00. Seus minutos ficam guardados para depois.':'Sessão elegível: começou sem saldo e atingiu pelo menos 4 resultados positivos.','success','✓'):notice(detail?.[0]||'Prática registrada',detail?.[1]||'Sem bônus nesta demonstração.','info','i')}</div>${v==='unavailable'?notice('Não foi possível abrir o Instagram','O app pode ter sido removido ou estar indisponível. Seus minutos foram preservados.','info','i'):''}${eligible&&state.origin&&!focused&&v!=='unavailable'?button('Voltar ao Instagram','return-social'):''}${focused?button('Voltar ao Acclivitas','nav:home'):button(failed?'Praticar novamente':'Continuar aprendendo',failed?'study:manual':'nav:trail',eligible&&state.origin?'secondary':'primary')}${button('Reler explicações','profile:history','secondary')}<p class="app-quiet">${state.format==='flashcard'?'Autoavaliação identificada como declaração pessoal.':'Avanço, acertos e minutos registrados separadamente.'}</p></div>`,'trail',{navigation:false,back:'nav:home',title:'Seu resultado'});
  }
  function exercise(){
    const v=state.variant,format=state.format;
    if(['result','focusResult','noBonus','ceiling','failed','expired','pausedResult','unavailable'].includes(v))return result();
    const feedback=['correct','wrong','last'].includes(v),wrong=v==='wrong',last=v==='last'||(feedback&&state.step===5);
    const n=last?5:state.step;
    const head=`<div class="activity-header"><div class="activity-progress" role="progressbar" aria-label="Atividades da sessão" aria-valuenow="${n}" aria-valuemin="0" aria-valuemax="5">${[0,1,2,3,4].map(i=>`<i class="${i<n?'done':''}"></i>`).join('')}</div><span>${n} de 5</span></div><p class="eyebrow">${state.origin?'PAUSA PARA ESTUDAR':state.reward==='review'?'REVISÃO ESPAÇADA':'A1 · ROTINA E TEMPO'}</p>`;
    const hint=['balance','review'].includes(state.reward)?'Prática livre. Começou com saldo; sem bônus nesta sessão.':state.reward==='ceiling'?'Teto de bônus atingido. Você pode continuar aprendendo.':'Sessão de 5 atividades · ao menos 4 resultados positivos.';
    if(v==='technical')return shell(`${head}<div class="activity-intro"><h2>Podemos seguir<br>por escrito.</h2>${character('think')}</div><p class="app-intro">${format==='speech'?'Não foi possível reconhecer a frase no aparelho.':'O recurso de áudio não está disponível neste aparelho.'}</p><div class="app-section">${notice('Nenhuma resposta foi registrada','Uma falha técnica não conta como erro. Não enviamos áudio para um serviço online.','info','i')}</div><div class="question-card"><p class="phrase">“Eu estudo todos os dias.”</p></div>${button('Responder digitando','typed-fallback')}${button('Tentar recurso local novamente','exercise:initial','secondary','style="margin-top:12px"')}`,'trail',{navigation:false,back:'nav:trail',title:'Atividade'});
    if(v==='processing')return shell(`${head}<div class="activity-intro"><h2>Conferindo<br>sua resposta.</h2>${character('think')}</div><div class="processing-box" role="status"><span class="spinner" aria-hidden="true"></span>Processamento no aparelho</div><p class="app-intro">Neste painel, o estado é ilustrativo.</p>${button('Ver resultado da simulação','exercise:correct','secondary','style="margin-top:20px"')}`,'trail',{navigation:false,back:'nav:trail',title:'Atividade'});
    let body='',title='Como você diria?';
    const selected=state.selection??(v==='selected'?'I study every day.':null);
    let canConfirm=Boolean(selected);
    if(format==='choice'){
      body=`<div class="question-card"><p class="phrase">“Eu estudo todos os dias.”</p></div><div class="choice-list" role="group" aria-label="Escolha uma resposta">${['I study every day.','I studies every day.','I studying every day.'].map((text,i)=>`<button type="button" class="choice ${feedback&&i===0?'correct':''}" data-action="answer:${i}" aria-pressed="${selected===text}" ${feedback?'disabled':''}><span class="choice-letter">${feedback&&i===0?'✓':String.fromCharCode(65+i)}</span>${text}</button>`).join('')}</div>`;
    }else if(format==='gap'){
      title='Complete a frase.';
      body=`<div class="question-card"><p class="phrase">I <b>____</b> every day.</p><p class="app-small">Eu estudo todos os dias.</p></div><label for="answer-field">Palavra que falta<input id="answer-field" type="text" autocomplete="off" value="${escapeHtml(state.answer||(['selected','correct','last'].includes(v)?'study':''))}" placeholder="Digite em inglês" ${feedback?'readonly':''}></label>`;
      canConfirm=Boolean(state.answer.trim())||v==='selected';
    }else if(format==='typed'){
      title='Escreva em inglês.';
      body=`<div class="question-card"><p class="phrase">“Eu estudo todos os dias.”</p></div><label for="answer-field">Sua resposta<input id="answer-field" type="text" autocomplete="off" value="${escapeHtml(state.answer||(['selected','correct','last'].includes(v)?'I study every day.':''))}" placeholder="Digite a frase" ${feedback?'readonly':''}></label>`;
      canConfirm=Boolean(state.answer.trim())||v==='selected';
    }else if(format==='listening'){
      title='Ouça e complete.';
      body=`<button type="button" class="audio-button" data-action="play-audio">${icon('audio')}Ouvir frase de exemplo</button><p class="app-small">Prévia visual: a demonstração não reproduz áudio. No Android, usar voz de inglês instalada offline.</p><div class="question-card"><p class="phrase">I ____ every day.</p></div><label for="answer-field">Palavra que você ouviu<input id="answer-field" type="text" autocomplete="off" value="${escapeHtml(state.answer)}" placeholder="Digite a palavra" ${feedback?'readonly':''}></label><button type="button" class="text-link" data-action="exercise:technical">Não consigo ouvir</button>`;
      canConfirm=Boolean(state.answer.trim())||v==='selected';
    }else if(format==='speech'){
      title='Diga a frase.';
      body=`<div class="question-card"><p class="phrase" lang="en">I study every day.</p></div><p class="app-small">Reconhecimento da frase no aparelho, sem nota fonética de pronúncia.</p><div class="waveform" aria-hidden="true">${Array.from({length:21},()=>'<i></i>').join('')}</div>${state.transcript||feedback?`<div class="app-card soft" role="region" aria-label="Transcrição reconhecida"><p class="eyebrow">TRANSCRIÇÃO · CONFIRA ANTES DE ENVIAR</p><p lang="en">I study every day.</p></div><button type="button" class="text-link" data-action="record-again">${icon('mic')}Gravar novamente</button>`:button(icon('mic')+' Simular gravação','record','secondary')}<button type="button" class="text-link" data-action="exercise:technical">Digitar em vez de gravar</button>`;
      canConfirm=state.transcript;
    }else if(format==='flashcard'){
      title='O que você lembra?';
      body=`${badge('Autoavaliação · declaração pessoal','neutral')}<div class="question-card"><p class="eyebrow">FRENTE</p><p class="phrase" lang="en">Every day</p>${state.revealed||feedback?'<div class="flash-answer"><p class="eyebrow">VERSO</p><p class="phrase">Todos os dias</p></div>':''}</div>${!feedback?state.revealed?`<p class="app-small">Compare com o que você lembrou.</p><div class="flash-actions">${button('Não lembrei','self:no','secondary')}${button('Lembrei','self:yes')}</div>`:button('Revelar verso','reveal'):''}`;
    }
    if(feedback&&format==='choice')body=`<div class="question-card"><p class="phrase">“Eu estudo todos os dias.”</p></div><div class="app-card"><p class="eyebrow">SUA RESPOSTA</p><p lang="en">${escapeHtml(state.selection||(wrong?'I studies every day.':'I study every day.'))}</p></div>`;
    const explanation=format==='flashcard'?'“Every day” significa “todos os dias”. Esta marcação registra sua lembrança declarada, sem verificar uma resposta digitada.':'Com “I”, o verbo fica na forma “study”. “Studies” acompanha he, she e it no presente simples.';
    const negative=wrong||(format==='flashcard'&&state.selection==='no');
    const feedbackBody=feedback?`<div class="feedback-panel ${negative?'error':''}" role="status">${last?'<div class="last-label">Última explicação</div>':''}<div class="app-row"><div><h3>${format==='flashcard'?'Resultado declarado por você':wrong?'Vamos conferir.':'✓ É isso mesmo!'}</h3><p>${format==='flashcard'?state.selection==='no'?'Você marcou “Não lembrei”.':'Você marcou “Lembrei”.':wrong?'A forma esperada é <b lang="en">I study every day.</b>':'Você conectou a frase à sua rotina.'}</p></div>${character(negative?'error':'correct','feedback-gesture')}</div><p>${explanation}</p></div>${button(last?'Concluir sessão':'Continuar',last?'conclude':'next-question')}`:'';
    const mood=format==='listening'?'listen':format==='speech'?(state.transcript?'think':'speak'):v==='selected'||state.revealed?'guide':'think';
    const heading=feedback?`<h2>${title}</h2>`:`<div class="activity-intro"><h2>${title}</h2>${character(mood)}</div>`;
    return shell(`${head}${heading}<p class="prompt-context">${hint}</p>${body}${feedbackBody}${!feedback&&format!=='flashcard'?button('Confirmar resposta','confirm','primary',`${canConfirm?'':'disabled'} style="margin-top:24px"`):''}<p class="question-footnote">${feedback?'Você pode reler esta explicação no histórico.':'A resposta só é registrada ao confirmar.'}</p>`,'trail',{navigation:false,back:'nav:trail',title:'Atividade'});
  }

  function auth(){
    const v=state.variant,create=v==='create',recover=v==='recover';
    return shell(`${character(['loading','error','offline','recover'].includes(v)?'think':'wave','auth-art')}<div class="auth-heading"><p class="eyebrow">CONTA ONLINE · EVOLUÇÃO FUTURA</p><h2>${recover?'Vamos recuperar<br>seu acesso.':create?'Seu caminho,<br>em uma conta.':'Seu caminho<br>pode ir com você.'}</h2><p>${recover?'Informe o e-mail que você usaria na conta.':'O estudo básico continua disponível sem conta e sem internet.'}</p></div>${button('Continuar sem conta','continue-local','secondary')}${!recover?'<div class="auth-benefits"><span>Proposta: levar o progresso a outros aparelhos</span><span>Proposta: participar com amigos, se quiser</span></div>':''}<div class="auth-fields">${create?'<label>Como quer ser chamado?<input type="text" placeholder="Seu nome" autocomplete="off"></label>':''}<label>E-mail<input type="email" placeholder="voce@exemplo.com" autocomplete="off"></label>${!recover?'<label>Senha<input type="password" placeholder="Digite sua senha" autocomplete="off"></label>':''}</div>${v==='error'?notice('Não foi possível entrar','Confira os dados e tente novamente. Este é um exemplo visual de falha.','error','!'):v==='offline'?notice('Sem conexão','Entrar exige internet. Seu curso e seus baralhos locais continuam disponíveis.','info','i'):v==='loading'?'<div class="processing-box" role="status"><span class="spinner" aria-hidden="true"></span>Entrando…</div>':''}${button(recover?'Enviar instruções':create?'Criar conta':'Entrar','auth-submit','primary',v==='loading'?'disabled':'')}${!create&&!recover?'<button type="button" class="text-link" data-action="login:recover">Esqueci minha senha</button>':''}<div class="auth-divider">ESTUDO LOCAL DISPONÍVEL SEM CONTA</div>${!recover?`<button type="button" class="text-link" data-action="login:${create?'idle':'create'}">${create?'Já teria uma conta? Entrar':'Criar uma conta'}</button>`:''}<p class="app-quiet">Demonstração de interface. Nenhum dado é enviado ou armazenado.</p>`,'profile',{navigation:false,future:true,back:'nav:home',title:recover?'Recuperar acesso':create?'Criar conta':'Entrar'});
  }
  function profile(){
    const v=state.variant;
    let content='';
    if(v==='identity')content=`<h2>Um pouco de você.</h2><p class="app-intro">Escolha uma expressão para seu avatar local.</p><div class="avatar-choices">${['liva','liva-think','liva-celebrate'].map(name=>`<button type="button" data-action="avatar:${name}" aria-label="Avatar ${name==='liva'?'receptiva':name==='liva-think'?'atenta':'celebração'}" aria-pressed="${state.avatar===name}">${img(name)}</button>`).join('')}</div><label>Seu nome neste aparelho<input type="text" id="local-name" value="Marina" maxlength="40"></label>${button('Salvar personalização','save-profile','primary','style="margin-top:24px"')}<p class="app-quiet">Identidade local. Não cria uma conta online.</p>`;
    else if(v==='goals')content=`<h2>Um objetivo<br>que cabe no dia.</h2><p class="app-intro">Consistência pode começar pequena. Você pode ajustar quando quiser.</p><div class="app-list">${['Praticar um pouco todos os dias','Revisar três dias por semana','Concluir uma unidade por semana'].map((goal,i)=>`<label><input type="radio" name="goal" ${i===0?'checked':''}>${goal}</label>`).join('')}</div>${button('Salvar objetivo','save-setting')}<p class="app-quiet">O objetivo não altera os limites de tempo ou as condições de bônus.</p>`;
    else if(v==='preferences')content=`<h2>Aprender do<br>seu jeito.</h2><div class="app-section"><h3>Nível inicial</h3><div class="segmented"><button type="button" data-action="preference-level:A1" aria-pressed="${state.level==='A1'}">A1 · Iniciante</button><button type="button" data-action="preference-level:A2" aria-pressed="${state.level==='A2'}">A2 · Básico</button></div></div><div class="app-list"><label><input type="checkbox" checked>Oferecer atividades de escuta</label><label><input type="checkbox" checked>Oferecer repetição com transcrição</label><label><input type="checkbox">Reduzir animações no aplicativo</label></div><p class="app-small">Escuta usa voz local instalada. Fala requer reconhecimento local compatível e pode ser substituída por digitação.</p>${button('Salvar preferências','save-setting','primary','style="margin-top:20px"')}`;
    else if(v==='privacy')content=`<h2>Seu estudo<br>fica com você.</h2><div class="app-section">${notice('Sem conta obrigatória','Curso, revisões e baralhos importados funcionam offline.','info','i')}</div><ul class="permission-list"><li>Dados de estudo no armazenamento privado do aparelho.</li><li>Acessibilidade recebe troca de janela, sem ler o conteúdo.</li><li>Áudio não é enviado a serviços online.</li><li>Buscar e baixar no AnkiWeb exige internet e segue as condições do site.</li><li>Não há sincronização com uma conta AnkiWeb.</li></ul>${button('Ver o que o controle acessa','onboard:consent','secondary')}<button type="button" class="text-link danger-link" data-action="delete-local">Apagar dados locais</button><p class="app-small">Esta apresentação não lê nem apaga dados do aplicativo.</p>`;
    else if(v==='history')content=`<h2>Aprender também<br>é poder voltar.</h2><p class="app-intro">Histórico ilustrativo · Hoje, 3 de novembro</p><div class="mini-stats app-section"><div><b>8 / 10</b><small>respostas verificadas corretas</small></div><div><b>4 / 5</b><small>lembranças declaradas</small></div></div><div class="history-item"><b>A1 · Rotina e tempo</b><small>09:12 · 4/5 verificadas · +5 min</small><p lang="en">I study every day.</p><p class="app-small">Com “I”, use “study”. “Studies” acompanha he, she e it.</p></div><div class="history-item"><b>Baralho · Expressões do dia a dia</b><small>08:50 · 4/5 declaradas · sem bônus</small><p>“Lembrei” é sua autoavaliação, não uma resposta verificada.</p></div><div class="history-item"><b>A1 · Pessoas e lugares</b><small>Ontem · 4/5 verificadas · +5 min</small><p class="app-small">As explicações permanecem acessíveis após concluir.</p></div>`;
    else if(v==='account')content=`<h2>Conta online.</h2><p class="app-intro">Conceito futuro, separado do perfil local e do controle de tempo.</p><div class="app-section">${notice('Nenhuma conta conectada','Entrar não será necessário para o estudo básico.','info','i')}</div>${row('user','Entrar ou criar conta','Recursos online propostos','login:idle')}${row('shield','Privacidade da conta','Participação e visibilidade voluntárias','ranking:visibility')}<button type="button" class="text-link" data-action="future-signout">Sair da conta · exemplo futuro</button>`;
    else content=`<div class="profile-avatar">${img(state.avatar)}<div><p class="eyebrow">SEU ESPAÇO</p><h2>Marina</h2><small>Perfil neste aparelho · sem conta</small></div></div>${button('Personalizar avatar','profile:identity','secondary')}<div class="stats-triplet app-section"><div><b>4</b><small>dias de prática<br>nesta semana</small></div><div><b>2</b><small>unidades A1<br>concluídas</small></div><div><b>10 min</b><small>conquistados<br>hoje</small></div></div><p class="app-group-title">APRENDIZAGEM</p>${row('target','Meu objetivo','Um pouco todos os dias','profile:goals')}${row('book','Preferências','Nível, escuta e atividades','profile:preferences')}${row('history','Histórico e explicações','Verificados e declarados separados','profile:history')}<p class="app-group-title">CONTROLE DE TEMPO</p>${row('clock','Modos e horários','Normal · 30 min/dia · foco opcional','control')}<p class="app-group-title">SEUS DADOS</p>${row('shield','Privacidade','Estudo local, sem conta obrigatória','profile:privacy')}${state.version==='future'?row('user','Conta online · futuro','Opcional e independente do estudo','profile:account'):''}<p class="app-quiet">Seu ritmo não precisa de comparação.</p>`;
    return shell(content,'profile',{...(v!=='local'?{back:'profile:local',title:v==='history'?'Histórico':'Seu perfil'}:{}),future:v==='account'});
  }
  function ranking(){
    const v=state.variant;
    let content=`<p class="eyebrow">AMIGOS · PARTICIPAÇÃO VOLUNTÁRIA</p><h2>Um pouco por dia.<br>Em boa companhia.</h2><div class="segmented"><button type="button" data-action="ranking:week" aria-pressed="${['week','off','empty'].includes(v)}">Semana</button><button type="button" data-action="ranking:invites" aria-pressed="${v==='invites'}">Amigos e convites</button></div>`;
    if(v==='off')content+=`${character('wave','auth-art')}<h3>Seu estudo continua só seu.</h3><p class="app-intro">Você não participa do ranking. Nada muda no curso, saldo ou teto de bônus.</p>${button('Participar voluntariamente','ranking:week','primary','style="margin-top:24px"')}`;
    else if(v==='empty')content+=`<div class="leader-top"><h3>A primeira companhia<br>pode chegar por aqui.</h3><p>Nenhum amigo adicionado. Você pode estudar sem participar.</p></div>${button('Convidar alguém','ranking:invites')}${button('Continuar estudando','continue-local','secondary','style="margin-top:12px"')}`;
    else if(v==='visibility')content+=`<h3>Você escolhe o que aparece.</h3><div class="app-list"><label><input type="checkbox" checked>Participar do ranking semanal</label><label><input type="checkbox" checked>Mostrar dias de prática aos amigos</label><label><input type="checkbox">Mostrar resultados por tipo de resposta</label></div><p class="app-small">Convites precisam ser aceitos. Seu saldo e uso de redes não aparecem no ranking.</p>${button('Salvar visibilidade','save-setting','primary','style="margin-top:20px"')}${button('Desativar participação','ranking:off','secondary','style="margin-top:12px"')}`;
    else if(v==='invites')content+=`<h3>Convites e solicitações</h3><div class="app-card app-section"><h4>João quer estudar com você</h4><p class="app-small">Solicitação recebida · exemplo</p>${button('Aceitar convite','accept-invite')}${button('Recusar','decline-invite','secondary')}</div><div class="app-section"><label>E-mail ou nome de usuário<input type="text" placeholder="Procure alguém"></label>${button('Simular convite','send-invite','secondary','style="margin-top:12px"')}</div><p class="app-group-title">SEUS AMIGOS</p>${row('user','Ana','Amizade aceita · exemplo','ranking:week')}${row('user','Rafa','Amizade aceita · exemplo','ranking:week')}<p class="app-quiet">Convites não são enviados por esta apresentação.</p>`;
    else content+=`<div class="leader-top"><p class="eyebrow">SEMANA ILUSTRATIVA · 2–8 NOV</p><h3>4 dias de prática</h3><p class="leader-week">Máximo de 1 ponto por dia · até 7 na semana</p><div class="week-dots" aria-label="Quatro dias de prática no exemplo semanal">${['S','T','Q','Q','S','S','D'].map((d,i)=>`<span class="${i<4?'done':''}">${i<4?'✓':d}</span>`).join('')}</div></div><p class="app-small">Exemplo de uma semana em andamento. Os dias são dados fictícios, não a data do aparelho.</p><div class="app-section">${[[1,'Ana','5 dias','V + A'],[2,'Marina','4 dias','V + A'],[2,'Rafa','4 dias','V'],[4,'João','3 dias','A']].map(([pos,name,days,mode])=>`<div class="ranking-row ${name==='Marina'?'me':''}"><span class="ranking-position">${pos}</span><span class="ranking-avatar" aria-hidden="true">${name[0]}</span><div class="ranking-person"><b>${name}${name==='Marina'?' · você':''}</b><small>Tipos praticados: ${mode}</small></div><span class="ranking-score">${days}</span></div>`).join('')}</div><div class="mode-key"><span><b>V</b> Resposta verificada</span><span><b>A</b> Autoavaliação</span></div>${notice('Empates compartilham posição','Um dia conta após concluir uma sessão de 5 atividades. Não é uma medida de proficiência.','info','i')}<div class="mini-stats app-section"><div><b>8 / 10</b><small>verificadas corretas · você</small></div><div><b>4 / 5</b><small>lembranças declaradas · você</small></div></div><p class="app-quiet">Resultados de naturezas diferentes. Não somar em uma “precisão geral”.</p>${button('Visibilidade e participação','ranking:visibility','secondary')}`;
    return shell(content,'ranking',{future:true});
  }

  function anki(){
    const v=state.variant;
    let content='';
    if(['preview','incompatible','small'].includes(v)){
      const incompatible=v==='incompatible',small=v==='small';
      content=`<p class="eyebrow">ANTES DE IMPORTAR</p><div class="activity-intro"><h2>Um novo baralho.<br>Do seu jeito.</h2>${character('guide')}</div><div class="file-tile">${icon('file')}<div><strong>Expressões do dia a dia.apkg</strong><small>Arquivo de exemplo · 2,4 MB</small></div></div><div class="deck-counts"><span><b>${small?'3':'120'}</b> cards ${incompatible?'no pacote':'utilizáveis'}</span><span><b>8</b> imagens</span><span><b>12</b> áudios</span></div><div class="sample-card"><p class="eyebrow">PRÉVIA · CARD 1</p><p class="front" lang="en">Every day</p><p class="back">Todos os dias</p><div class="sample-media">${icon('audio')}Áudio local associado</div></div>${incompatible?notice('Parte do modelo não é compatível','12 cards usam recursos avançados. 108 podem ser estudados com verificação; os demais ficam para leitura/autoavaliação. JavaScript não será executado.','info','!'):notice(small?'Disponível para estudo livre':'Conteúdo pronto para estudar',small?'Com menos de 5 cards utilizáveis, este baralho não concede bônus.':'Sem incompatibilidades detectadas neste exemplo.','info','i')}<div class="app-section"><h3>Como você quer responder?</h3><p class="app-small" style="margin-top:8px">Escolha um modo para concluir a importação.</p><button type="button" class="mode-option" data-action="deck-mode:verified" aria-pressed="${state.deckMode==='verified'}"><span class="radio-mark" aria-hidden="true"></span><span><strong>Resposta verificável</strong><small>Digite e compare com respostas aceitas. Variantes podem ser editadas.</small></span></button><button type="button" class="mode-option" data-action="deck-mode:self" aria-pressed="${state.deckMode==='self'}"><span class="radio-mark" aria-hidden="true"></span><span><strong>Autoavaliação</strong><small>Revele o verso e declare “Lembrei” ou “Não lembrei”.</small></span></button></div>${button('Importar baralho','import-deck','primary',`${state.deckMode?'':'disabled'} style="margin-top:20px"`)}<p class="app-quiet">Depois de importar, estude offline neste aparelho.</p>`;
    }else if(v==='empty')content=`<p class="eyebrow">SEUS BARALHOS</p><h2>O que você quer<br>descobrir?</h2>${character('wave','auth-art')}<p class="app-intro">Importe um arquivo Anki para estudar suas palavras, frases e imagens.</p>${button('Simular escolha de arquivo .apkg','import:preview','primary','style="margin-top:24px"')}${button('Buscar no AnkiWeb','import:catalog','secondary','style="margin-top:12px"')}<p class="app-quiet">No Android, o seletor libera apenas o arquivo escolhido. Sem permissão ampla de armazenamento.</p>`;
    else if(['library','imported'].includes(v))content=`<p class="eyebrow">SUA BIBLIOTECA LOCAL</p><h2>Palavras que<br>vão com você.</h2>${v==='imported'?`<div class="app-section">${notice('Baralho importado','Seu conteúdo está disponível offline.','success','✓')}</div>`:''}<div class="app-card app-section"><div class="app-row"><span class="row-icon">${icon('decks')}</span>${badge('✓ Offline','success')}</div><h3 style="margin-top:16px">Expressões do dia a dia</h3><p>120 cards · ${state.deckMode==='self'?'Autoavaliação':'Resposta verificável'}</p><small>8 revisões disponíveis</small>${button('Estudar este baralho','study:deck')}${button('Detalhes e respostas aceitas','import:details','secondary')}</div>${button('Importar outro arquivo','import:preview','secondary','style="margin-top:20px"')}${button('Buscar no AnkiWeb','import:catalog','secondary','style="margin-top:12px"')}`;
    else if(v==='details')content=`<h2>Expressões<br>do dia a dia.</h2><p class="app-intro">120 cards · disponível offline</p><div class="app-section">${badge(state.deckMode==='self'?'Autoavaliação · declarado':'Resposta verificável')}</div><div class="sample-card"><p class="eyebrow">FRENTE</p><p class="front" lang="en">Every day</p><label for="accepted-answers">Respostas aceitas · uma por linha<textarea id="accepted-answers" rows="4">Todos os dias\nDiariamente</textarea></label></div><p class="app-small">A verificação preserva acentos e diferenças internas. Revise as variantes antes de estudar.</p>${button('Salvar respostas aceitas','save-answers')}${button('Mudar para '+(state.deckMode==='self'?'resposta verificável':'autoavaliação'),'toggle-deck-mode','secondary','style="margin-top:12px"')}<p class="app-quiet">Mudar o modo não altera sessões já iniciadas. Reimportar preserva progresso e variantes cadastradas.</p>`;
    else if(v==='catalog')content=`<p class="eyebrow">ANKIWEB · USA INTERNET</p><h2>Outras palavras,<br>novos caminhos.</h2><label style="margin-top:24px">Buscar baralhos<input id="catalog-search" type="search" placeholder="Ex.: inglês cotidiano"></label>${button('Simular busca','catalog-search','secondary','style="margin-top:12px"')}<div class="app-card app-section"><p class="eyebrow">RESULTADO FICTÍCIO PARA DEMONSTRAÇÃO</p><h3>Expressões do dia a dia</h3><p>120 cards · exemplos de inglês</p>${button('Simular download','import:download')}</div><div class="app-section">${notice('Catálogo externo','O AnkiWeb pode exigir login ou limitar downloads. Não há sincronização com conta AnkiWeb.','info','i')}</div><a class="text-link" href="https://ankiweb.net/shared/decks" target="_blank" rel="noopener noreferrer">Abrir catálogo real no navegador ↗</a>${button('Já tenho um arquivo .apkg','import:preview','secondary')}`;
    else if(v==='download')content=`<p class="eyebrow">DOWNLOAD SIMULADO</p><div class="activity-intro"><h2>Um novo baralho<br>está chegando.</h2>${character('think')}</div><div class="file-tile">${icon('download')}<div><strong>Expressões do dia a dia</strong><small>1,5 de 2,4 MB · 62%</small></div></div><progress class="import-progress" max="100" value="62" aria-label="Download do baralho: 62 por cento"></progress><p class="app-small">O tamanho aparece quando informado pelo catálogo. Este painel não realiza downloads.</p>${button('Simular conclusão','import:preview','primary','style="margin-top:24px"')}${button('Cancelar download','import:cancelled','secondary','style="margin-top:12px"')}`;
    else if(v==='error'||v==='cancelled')content=`<h2>${v==='error'?'O download<br>não terminou.':'Download<br>cancelado.'}</h2><p class="app-intro">${v==='error'?'A conexão foi interrompida. Você pode tentar novamente ou importar um arquivo pelo navegador.':'Nenhum baralho parcial foi adicionado à sua biblioteca.'}</p><div class="app-section">${notice('Seus baralhos continuam disponíveis','O conteúdo já importado pode ser estudado offline.','info','i')}</div>${button('Tentar novamente','import:download','primary','style="margin-top:24px"')}${button('Importar arquivo manualmente','import:preview','secondary','style="margin-top:12px"')}<a class="text-link" href="https://ankiweb.net/shared/decks" target="_blank" rel="noopener noreferrer">Abrir AnkiWeb no navegador ↗</a>`;
    return shell(content,'import',{...(['preview','incompatible','small','details','download','catalog','error','cancelled'].includes(v)?{back:'import:library',title:v==='details'?'Detalhes do baralho':v==='catalog'?'Catálogo':'Baralhos'}:{})});
  }

  function onboarding(){
    const v=state.variant,index=['welcome','level','apps','consent','permission','connecting','paused','active'].indexOf(v);
    let content=`<div class="onboarding-steps" aria-label="Configuração guiada">${[0,1,2,3].map(i=>`<span class="${i<=Math.floor(Math.max(index,0)/2)?'done':''}"></span>`).join('')}</div>`;
    if(v==='welcome')content+=`${character('wave','auth-art')}<h2>Inglês em<br>pequenas pausas.</h2><p class="app-intro">Escolha quando estudar e, se quiser, crie pausas nos aplicativos que mais distraem você.</p>${button('Escolher meu nível','onboard:level','primary','style="margin-top:24px"')}${button('Estudar sem ativar o controle','continue-local','secondary','style="margin-top:12px"')}<p class="app-quiet">Estudo offline. Sem conta obrigatória.</p>`;
    else if(v==='level')content+=`<h2>Por onde<br>quer começar?</h2><p class="app-intro">É uma escolha inicial, não um teste ou certificado. Você pode mudar depois.</p><div class="app-stack app-section"><button type="button" class="study-option" data-action="onboard-level:A1"><span>A1</span><div><b>Estou começando</b><small>Encontros, palavras e frases simples.</small></div>${icon('chevron')}</button><button type="button" class="study-option" data-action="onboard-level:A2"><span>A2</span><div><b>Já conheço o básico</b><small>Amplie conversas do dia a dia.</small></div>${icon('chevron')}</button></div>${button('Estudar sem configurar o monitor','continue-local','secondary','style="margin-top:24px"')}`;
    else if(v==='apps')content+=`<h2>Quais apps<br>ganham uma pausa?</h2><p class="app-intro">O saldo é compartilhado pelos aplicativos selecionados.</p><div class="app-list">${['Instagram','TikTok','Facebook'].map((name,i)=>`<label><input type="checkbox" ${i<2?'checked':''}><span class="social-icon">${name[0]}</span><span>${name}</span></label>`).join('')}</div>${button('Continuar para acessibilidade','onboard:consent')}`;
    else if(v==='consent')content+=`<h2>Você autoriza.<br>O Android confirma.</h2><p class="app-intro">O Acclivitas usa acessibilidade para perceber quando um aplicativo selecionado fica em primeiro plano e abrir a pausa.</p><ul class="permission-list"><li>Recebe eventos de troca de janela, sem ler seu conteúdo.</li><li>Não envia áudio ou conteúdo das redes para um servidor.</li><li>Você pode desativar o controle e continuar estudando.</li><li>A ativação é manual nas configurações do Android.</li></ul>${button('Entendi · ver etapa no Android','onboard:permission')}${button('Agora não · continuar estudando','continue-local','secondary','style="margin-top:12px"')}`;
    else if(v==='permission')content+=`<h2>Ative o acesso<br>nas configurações.</h2><ol class="permission-list"><li>Abra Acessibilidade no Android.</li><li>Encontre o serviço Acclivitas.</li><li>Leia o aviso do sistema e ative se concordar.</li><li>Volte para conferir a conexão.</li></ol>${notice('Demonstração visual','Este botão não abre configurações nem concede permissões.','info','i')}${button('Simular retorno ao Acclivitas','onboard:connecting','primary','style="margin-top:20px"')}${button('Não consigo ativar o acesso','onboard:help','secondary','style="margin-top:12px"')}`;
    else if(v==='help')content+=`<h2>Ajuda no<br>seu aparelho.</h2><p class="app-intro">Os caminhos variam conforme a versão e o fabricante do Android.</p><div class="app-section">${notice('Se o Android mostrar “configuração restrita”','Em Informações do app, o menu ⋮ pode oferecer “Permitir configurações restritas”. Leia as orientações do sistema antes de decidir.','info','i')}</div><p class="app-intro">O Acclivitas não detecta esse aviso apenas por encontrar o serviço desativado e não contorna a proteção.</p><a class="text-link" href="https://support.google.com/android/answer/12623953?hl=pt-BR" target="_blank" rel="noopener noreferrer">Consultar ajuda oficial do Android ↗</a>${button('Voltar à configuração guiada','onboard:permission','secondary')}`;
    else{
      const data={disabled:['Acesso desativado','O Android ainda não autorizou o serviço. Você pode estudar normalmente.','Ver como ativar','onboard:consent'],connecting:['Aguardando conexão','O acesso foi autorizado, mas o serviço ainda não confirmou a conexão.','Simular conexão do serviço','onboard:paused'],paused:['Tudo pronto.<br>Você decide quando iniciar.','Serviço conectado. O controle continua pausado até você iniciar.','Iniciar controle · simulação','onboard:active'],active:['Controle ativo.','Instagram e TikTok usam o saldo compartilhado. Você pode pausar quando quiser.','Ir para Hoje','nav:home']}[v]||['Acesso desativado','','Voltar','onboard:welcome'];
      content+=`${character(v==='active'?'celebrate':v==='paused'?'focus':'think','auth-art')}<h2>${data[0]}</h2><p class="app-intro">${data[1]}</p><div class="app-section">${badge(v==='active'?'✓ Controle ativo':v==='paused'?'Ⅱ Controle pausado':v==='connecting'?'◷ Aguardando conexão':'! Acesso desativado',v==='active'?'success':'neutral')}</div>${button(data[2],data[3],'primary','style="margin-top:24px"')}${button('Estudar agora','continue-local','secondary','style="margin-top:12px"')}`;
    }
    return shell(content,'home',{navigation:false,back:'nav:home',title:'Configuração guiada'});
  }
  function control(){
    const demo=state.variant==='demo',focus=state.variant==='focus';
    return shell(`<p class="eyebrow">ÁREA DE CONTROLE DE TEMPO</p><h2>${focus?'Um horário<br>para se concentrar.':'Seu tempo.<br>Suas escolhas.'}</h2><p class="app-intro">Normal e Demonstração são modos de controle. Não são contas ou perfis pessoais.</p><div class="segmented"><button type="button" data-action="control:normal" aria-pressed="${!demo&&!focus}">Normal</button><button type="button" data-action="control:demo" aria-pressed="${demo}">Demonstração</button></div>${focus?`<div class="app-card"><h3>Foco diário</h3><div class="control-times"><label>Início<input type="time" value="17:00"></label><label>Término<input type="time" value="18:00"></label></div><p class="app-small">Pode atravessar a meia-noite. Durante foco, o saldo não é consumido; bônus não encerram o horário.</p>${button('Salvar horário','save-setting')}</div>`:`<div class="app-card soft"><h3>${demo?'Tempo acelerado para testar':'Uma cota para cada dia'}</h3><p>${demo?'60 segundos iniciais. Cada sessão elegível libera 30 segundos.':'Escolha 30 ou 60 minutos por dia. Cada sessão elegível libera 5 minutos.'}</p><small>${demo?'Teto de 6 bônus até reiniciar a demonstração.':'Teto compartilhado de 6 bônus por dia.'}</small></div>${!demo?`<div class="control-times"><button type="button" class="button secondary" data-action="quota:30" aria-pressed="true">30 min/dia</button><button type="button" class="button secondary" data-action="quota:60" aria-pressed="false">60 min/dia</button></div>`:''}${row('clock','Horário de foco','Diário e opcional','control:focus')}${row('settings','Aplicativos selecionados','Instagram e TikTok','onboard:apps')}${row('shield','Acessibilidade','Configuração guiada e ajuda','onboard:consent')}${button('Salvar e manter controle pausado','save-control','primary','style="margin-top:20px"')}${demo?'<button type="button" class="text-link danger-link" data-action="reset-demo-warning">Reiniciar modo Demonstração</button>':''}<p class="app-quiet">Alterar modo ou aplicativos pausa o controle até nova confirmação.</p>`}`,'profile',{back:'profile:local',title:'Controle de tempo'});
  }

  function render(moveFocus=false){
    const previousScroll=$('#phone .app-content')?.scrollTop||0;
    const previousAction=document.activeElement?.closest('#phone [data-action]')?.dataset.action;
    const renderers={home:dashboard,login:auth,trail,exercise,profile,ranking,restriction,import:anki,onboarding,control};
    $('#phone').innerHTML=renderers[state.screen]();
    $('#product-version').value=state.version;
    $('#view-state').innerHTML=(options[state.screen]||[]).map(([value,label])=>`<option value="${value}">${label}</option>`).join('');
    $('#view-state').value=state.variant;
    $('#format-control').hidden=state.screen!=='exercise';
    $('#exercise-format').value=state.format;
    const index=screens.findIndex(s=>s[0]===state.screen);
    document.querySelectorAll('[data-screen]').forEach(el=>el.setAttribute('aria-pressed',String(el.dataset.screen===state.screen)));
    const details=screens[index]||[state.screen,state.screen==='control'?'Controle de tempo':'Configuração guiada','Escolha informada.',state.screen==='control'?'Modos, aplicativos e horários têm uma área própria, independente da conta.':'O acesso é opcional e manual. Cada etapa explica sua função, e estudar continua disponível.','Esta apresentação simula a interação. Nenhuma configuração ou dado do aparelho é alterado.'];
    $('#note-index').textContent=index>=0?`${String(index+1).padStart(2,'0')} / 08`:'FLUXO COMPLEMENTAR';
    $('#note-title').textContent=details[2];
    $('#screen-notes').innerHTML=`<p>${details[3]}</p><p class="note-label">COMPORTAMENTO E LIMITES</p><p>${details[4]}</p><p class="note-label">ESTADO EM EXIBIÇÃO</p><p>${escapeHtml((options[state.screen]||[]).find(o=>o[0]===state.variant)?.[1]||'')}</p>`;
    for(const id of ['phone','view-state','note-index','note-title','screen-notes']) localizePreview($('#'+id));
    if(moveFocus)$('#phone .app-content').focus({preventScroll:true});
    else{
      $('#phone .app-content').scrollTop=previousScroll;
      if(previousAction){
        const nextFocus=[...document.querySelectorAll('#phone [data-action]')].find(el=>el.dataset.action===previousAction);
        (nextFocus||$('#phone .app-content')).focus({preventScroll:true});
      }
    }
  }
  function go(screen,variant,moveFocus=true){
    if(!defaults[screen])return;
    state.screen=screen;state.variant=variant||defaults[screen];
    if(['login','ranking'].includes(screen)||(screen==='profile'&&state.variant==='account'))state.version='future';
    if(screen==='exercise'){state.selection=null;state.answer='';state.transcript=false;state.revealed=false;state.step=state.variant==='last'?5:2;}
    render(moveFocus);
  }
  function startStudy(source){
    if(source.startsWith('restriction')){
      state.origin='Instagram';state.focus=state.variant==='focus';state.reward=state.variant==='ceiling'?'ceiling':'eligible';
      if(state.variant==='unavailable')state.reward='unavailable';
    }else if(source!=='deck'||!state.origin){state.origin=null;state.focus=false;state.reward=source==='review'?'review':'balance';}
    if(source==='restriction-deck'){go('import','library');return;}
    state.format=source==='deck'&&state.deckMode==='self'?'flashcard':'choice';
    go('exercise','initial');
  }
  function action(value,element){
    const [key,param]=value.split(':');
    if(key==='nav'){if(param==='import'){state.origin=null;go('import','library');}else go(param);return;}
    if(key==='study'){startStudy(param);return;}
    if(key==='profile'||key==='login'||key==='ranking'||key==='import'||key==='trail'||key==='exercise'){go(key,param);return;}
    if(key==='onboard'){go('onboarding',param);return;}
    if(key==='control'){go('control',param||'normal');return;}
    if(key==='level'){state.level=param;go('trail','available');return;}
    if(key==='preference-level'){state.level=param;render();return;}
    if(key==='onboard-level'){state.level=param;go('onboarding','apps');return;}
    if(key==='unit'){go('trail',Number(param)<3?'review':Number(param)===3?'started':'blocked');return;}
    if(key==='answer'){state.selection=['I study every day.','I studies every day.','I studying every day.'][Number(param)];state.variant='selected';render();return;}
    if(key==='confirm'){
      const typedCorrect=state.format==='gap'||state.format==='listening'?state.answer.trim().toLowerCase()==='study':state.answer.trim().toLowerCase().replace(/[.!?]+$/,'')==='i study every day';
      const correct=state.format==='choice'?(state.selection||'I study every day.')==='I study every day.':state.format==='speech'?state.transcript:typedCorrect;
      state.variant=correct?'correct':'wrong';render(true);return;
    }
    if(key==='next-question'){state.step=Math.min(5,state.step+1);state.variant='initial';state.selection=null;state.answer='';state.transcript=false;state.revealed=false;render(true);return;}
    if(key==='conclude'){state.variant=state.reward==='ceiling'?'ceiling':state.reward==='unavailable'?'unavailable':state.focus?'focusResult':state.reward==='eligible'?'result':'noBonus';render(true);return;}
    if(key==='record'){state.transcript=true;render();return;}
    if(key==='record-again'){state.transcript=false;state.variant='initial';render();return;}
    if(key==='typed-fallback'){state.format='typed';go('exercise','initial');return;}
    if(key==='reveal'){state.revealed=true;render();return;}
    if(key==='self'){state.selection=param;state.variant='correct';render(true);return;}
    if(key==='play-audio'){replayCharacter();toast('Prévia visual de escuta. No Android, usar voz de inglês offline instalada.');return;}
    if(key==='deck-mode'){state.deckMode=param;render();return;}
    if(key==='import-deck'){if(state.deckMode)go('import','imported');return;}
    if(key==='toggle-deck-mode'){state.deckMode=state.deckMode==='self'?'verified':'self';render();return;}
    if(key==='save-answers'){toast('Exemplo de respostas aceitas atualizado apenas na apresentação.');return;}
    if(key==='catalog-search'){toast('Resultado ilustrativo. A busca real acontece no catálogo AnkiWeb.');return;}
    if(key==='avatar'){state.avatar=param;render();return;}
    if(key==='save-profile'){go('profile','local');toast('Avatar aplicado à demonstração. Nenhum dado do aplicativo foi alterado.');return;}
    if(key==='save-setting'){toast('Preferência demonstrada. Nenhum dado foi salvo no Android ou em uma conta.');return;}
    if(key==='save-control'){go('home','paused');toast('Exemplo: alterar o controle exige retomada explícita.');return;}
    if(key==='quota'){element.parentElement.querySelectorAll('button').forEach(el=>el.setAttribute('aria-pressed',String(el===element)));return;}
    if(key==='continue-local'){state.version='current';state.origin=null;go('home');toast('Estudo local disponível, sem login ou monitor obrigatório.');return;}
    if(key==='auth-submit'){toast('Conceito futuro. Nenhuma conta foi criada e nenhum e-mail foi enviado.');return;}
    if(key==='accept-invite'||key==='decline-invite'||key==='send-invite'){toast('Interação futura simulada. Nenhum convite foi enviado ou respondido.');return;}
    if(key==='future-signout'){toast('Saída futura: o estudo local permanece disponível. Nenhuma conta está conectada.');return;}
    if(key==='delete-local'){toast('No aplicativo, esta ação exige confirmação e explica o que será apagado. O painel não apaga dados.');return;}
    if(key==='reset-demo-warning'){toast('No Android, confirmar apagaria avanço, revisões e sessões da Demonstração, preservando Normal e baralhos.');return;}
    if(key==='return-social'){toast('Retorno permitido na simulação. O painel não abre nem controla redes sociais.');return;}
  }
  $('#screen-picker').innerHTML=screens.map(([key,label],i)=>`<button type="button" data-screen="${key}" aria-pressed="${key==='home'}"><span aria-hidden="true">${String(i+1).padStart(2,'0')}</span>${label}</button>`).join('');
  document.addEventListener('click',event=>{
    const expression=event.target.closest('[data-expression]');
    if(expression){renderExpression(expression.dataset.expression);return;}
    const screen=event.target.closest('[data-screen]');
    if(screen){state.origin=null;state.focus=false;state.reward='balance';go(screen.dataset.screen);if(screen.closest('#screen-gallery'))$('#telas').scrollIntoView({behavior:state.reduced?'instant':'smooth'});return;}
    const target=event.target.closest('[data-action]');
    if(target&&!target.disabled){action(target.dataset.action,target);if(target.closest('#flow-cards'))$('#telas').scrollIntoView({behavior:state.reduced?'instant':'smooth'});return;}
    const demo=event.target.closest('[data-demo]');if(demo)toast(demo.dataset.demo);
  });
  $('#view-state').addEventListener('change',event=>{state.variant=event.target.value;state.selection=null;state.answer='';state.transcript=state.variant==='selected'&&state.format==='speech';state.revealed=false;state.step=state.variant==='last'?5:2;if(state.variant==='selected'){state.selection='I study every day.';state.answer=['gap','listening'].includes(state.format)?'study':'I study every day.';}if(state.format==='flashcard'&&['wrong','correct','last'].includes(state.variant))state.selection=state.variant==='wrong'?'no':'yes';if(state.screen==='profile'&&state.variant==='account')state.version='future';render(true);});
  $('#product-version').addEventListener('change',event=>{state.version=event.target.value;if(state.version==='current'&&(['login','ranking'].includes(state.screen)||(state.screen==='profile'&&state.variant==='account')))go('home');else render();});
  $('#exercise-format').addEventListener('change',event=>{state.format=event.target.value;go('exercise','initial');});
  $('#large-type').addEventListener('change',event=>{state.large=event.target.checked;render();});
  function setReducedMotion(value){state.reduced=value;document.body.classList.toggle('reduce-motion',value);$('#reduce-motion').checked=value;$('#expression-reduce').checked=value;}
  $('#reduce-motion').addEventListener('change',event=>setReducedMotion(event.target.checked));
  $('#expression-reduce').addEventListener('change',event=>setReducedMotion(event.target.checked));
  $('#phone').addEventListener('input',event=>{if(event.target.id==='answer-field'){state.answer=event.target.value;const confirm=$('#phone [data-action="confirm"]');if(confirm)confirm.disabled=!state.answer.trim();}});
  $('#reset-prototype').addEventListener('click',()=>{Object.assign(state,{screen:'home',variant:'active',version:'current',format:'choice',selection:null,answer:'',transcript:false,revealed:false,deckMode:null,level:'A1',origin:null,focus:false,reward:'balance',avatar:'liva'});render();toast('Demonstração reiniciada.');});
  function renderExpression(key){
    if(!expressions[key])return;
    const replayFocused=Boolean(document.activeElement?.closest('#expression-stage'));
    const [,,,label,description]=expressions[key];
    $('#expression-stage').innerHTML=`${character(key)}<h4>${label}</h4><p>${description}</p><button type="button" class="text-link" data-expression="${key}" aria-label="Repetir gesto de ${label.toLowerCase()}">Repetir gesto ↺</button>`;
    localizePreview($('#expression-stage'));
    $('#expression-picker').querySelectorAll('button').forEach(el=>el.setAttribute('aria-pressed',String(el.dataset.expression===key)));
    if(replayFocused)$('#expression-stage button').focus({preventScroll:true});
  }
  $('#expression-picker').innerHTML=Object.entries(expressions).map(([key,[name,motion,alt,label,description]])=>`<button type="button" data-expression="${key}" data-motion="${motion}" data-description="${escapeHtml(description)}" aria-label="${label} · experimentar gesto" aria-pressed="${key==='wave'}">${img(name,'','')}${label}</button>`).join('');
  renderExpression('wave');
  render();
  $('#hero-preview').innerHTML=dashboard();
  // Gallery images are local exports of these same components, not fabricated app screenshots.
  $('#screen-gallery').innerHTML=screens.map(([key,label],i)=>`<button type="button" class="gallery-card" data-screen="${key}" aria-label="Abrir prancha ${label}"><div class="gallery-image"><img src="previews/${key}.png" alt="Mockup autoral: ${label}" width="412" height="915" loading="lazy"></div><b>${String(i+1).padStart(2,'0')} / ${label}</b><small>${['login','ranking'].includes(key)?'Evolução futura':'Proposta de interface local'}</small></button>`).join('');
  document.title=previewText(document.title);
  localizePreview(document.body);
})();
