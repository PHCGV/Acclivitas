'use strict';
(() => {
  const references=[
    {id:'duolingo',name:'Duolingo',category:'identity',group:'Identidade',url:'https://blog.duolingo.com/shape-language-duolingos-art-style/',element:'Artigo oficial sobre a linguagem de formas das ilustrações.',principle:'Uma família de formas aproxima marca, personagens e produto.',application:'Construir Liva, avatares e ilustrações a partir da mesma mão e da faixa.',limit:'Não copiar silhuetas, tipografia, trilha sinuosa ou mecanismos de pressão por sequência.',image:'duolingo.jpg'},
    {id:'headspace',name:'Headspace',category:'identity',group:'Identidade',url:'https://www.headspace.com/',element:'Página institucional: composição, ilustrações e tom acolhedor.',principle:'Geometria simples e espaço de leitura podem conviver com expressão lúdica.',application:'Conter a expressividade em Liva e deixar enunciados e explicações tranquilos.',limit:'Acolhimento não basta: a pausa do Acclivitas precisa explicitar condição, horário e próxima ação.',image:'headspace.jpg'},
    {id:'material',name:'Material Design 3',category:'composition',group:'Composição',url:'https://m3.material.io/',element:'Sistema oficial: hierarquia tipográfica, navegação e componentes.',principle:'Papéis consistentes reduzem o esforço de reconhecer controles e estados.',application:'Mapear os tokens e componentes para Material 3/Compose, com formas próprias.',limit:'Não depender de componentes Expressive ainda ausentes da versão instalada nem de cores dinâmicas que apaguem a marca.',image:'material.jpg'},
    {id:'opal',name:'Opal',category:'composition',group:'Composição',url:'https://opalapp.com/',element:'Página oficial: apresentação de regras e horários de foco.',principle:'Estado e duração tornam uma regra de tempo concreta.',application:'Dar destaque ao término do foco e separar saldo, estudo e revisões.',limit:'Não importar o indicador agregado Opal Score nem promessas de controle mais amplas que o protótipo.',image:'opal.jpg'},
    {id:'busuu',name:'Busuu',category:'learning',group:'Aprendizagem',url:'https://help.busuu.com/hc/en-us/articles/16097312171153-What-s-a-Study-Plan-How-do-I-make-one',element:'Ajuda oficial do plano de estudo: objetivos e preferências.',principle:'A pessoa entende melhor uma rotina quando nível, intenção e frequência são explícitos.',application:'Separar objetivo local e preferências de aprendizagem dos modos de tempo.',limit:'Não importar assinatura obrigatória, previsão de fluência ou certificação. A captura é de ajuda, não da tela Android.',image:'busuu-documental.svg',documental:true},
    {id:'khan',name:'Khan Academy',category:'learning',group:'Aprendizagem',url:'https://www.khanacademy.org/downloads',element:'Página oficial de aplicativos, com apresentação de cursos e exercícios.',principle:'Conteúdo e continuidade têm hierarquia própria, independente da recompensa.',application:'Mostrar próxima lição e unidades concluídas sem confundir progresso com minutos.',limit:'Aprendizado offline citado pela fonte inclui vídeos baixados; não presumir que todos os recursos funcionam offline como no Acclivitas.',image:'khan.jpg'},
    {id:'anki',name:'AnkiDroid',category:'interaction',group:'Interação',url:'https://docs.ankidroid.org/manual.html',element:'Manual oficial: biblioteca, cards, importação e edição.',principle:'Coleção, estudo e edição são tarefas distintas, com acesso contextual.',application:'Prévia antes de importar, escolha do modo e edição de variantes aceitas.',limit:'Não prometer todos os modelos, sincronização AnkiWeb ou equivalência entre autoavaliação e verificação.',image:'anki.jpg'},
    {id:'onesec',name:'one sec · Android',category:'interaction',group:'Interação',url:'https://feedback.one-sec.app/en/help/articles/7507890-customize-the-intervention-android',element:'Ajuda oficial de personalização da intervenção para Android.',principle:'Uma interrupção contextual pode comunicar intenção com poucas palavras.',application:'Pausa com motivo claro e três caminhos de estudo, sem culpa.',limit:'Aqui a elegibilidade depende de cinco atividades e quatro resultados positivos; não basta aguardar uma intervenção.',image:'onesec.jpg'}
  ];
  document.querySelector('#reference-grid').innerHTML=references.map(r=>`<article class="reference-card" data-category="${r.category}"><div class="reference-image"><img src="assets/references/${r.image}" alt="${r.documental?'Síntese autoral da documentação de Busuu; não é captura do aplicativo':'Captura da página oficial de '+r.name+', usada como referência'}" width="720" height="400" loading="lazy"><span class="source-tag">${r.documental?'SÍNTESE AUTORAL · REFERÊNCIA DOCUMENTAL':'CAPTURA DE FONTE OFICIAL · 03.11.2026'}</span></div><div class="reference-body"><p class="eyebrow">${r.group}</p><h3><a href="${r.url}" target="_blank" rel="noopener noreferrer">${r.name}<span aria-hidden="true">↗</span></a></h3><dl><dt>Elemento observado</dt><dd>${r.element}</dd><dt>Princípio visual</dt><dd>${r.principle}</dd><dt>No Acclivitas · proposta autoral</dt><dd>${r.application}</dd><dt>Limite</dt><dd>${r.limit}</dd></dl><small>${r.documental?'A página oficial confirmou o conteúdo, mas impediu captura automática. O diagrama é nosso.':'A captura é da página indicada; não representa uma tela produzida para o Acclivitas.'}</small></div></article>`).join('');
  document.querySelectorAll('[data-filter]').forEach(button=>button.addEventListener('click',()=>{
    document.querySelectorAll('[data-filter]').forEach(b=>b.setAttribute('aria-pressed',String(b===button)));
    document.querySelectorAll('.reference-card').forEach(card=>{card.hidden=button.dataset.filter!=='all'&&card.dataset.category!==button.dataset.filter;});
  }));
  const flows=[
    ['Começar sem entregar o controle',[
      '<b>Apresentação → nível A1 ou A2.</b> Começar a estudar sem ativar o monitor é uma ação visível.',
      '<b>Escolher aplicativos → ler a explicação → consentir.</b> A autorização é manual no Android.',
      '<b>Ao retornar:</b> acesso desativado, aguardando conexão, serviço conectado com controle pausado ou controle ativo. Autorizar não significa iniciar.',
      '<b>Ajuda contextual:</b> explicar caminhos do sistema e configurações restritas somente quando pertinentes, sem alegar detecção automática.'
    ],'onboard:welcome','Explorar onboarding'],
    ['Cinco atividades, com explicação até o fim',[
      '<b>Antes → selecionar/digitar → confirmar → correção.</b> A seleção não registra resposta sozinha.',
      '<b>Fala:</b> gravar localmente, conferir transcrição, gravar de novo se necessário e só então confirmar. Sem nota fonética.',
      '<b>Falha técnica:</b> oferecer digitação equivalente; não contabilizar como erro.',
      '<b>Última explicação → Concluir → resultado.</b> Bônus exige elegibilidade e ao menos quatro resultados positivos; estudo sem bônus continua registrado.'
    ],'exercise:initial','Explorar atividades'],
    ['Da pausa ao retorno à rede',[
      '<b>Saldo esgotado:</b> escolher trilha, revisão ou baralho. As fontes compartilham o teto.',
      '<b>Foco ativo:</b> informar o término. Uma sessão elegível pode gerar bônus sem encerrar o foco.',
      '<b>Concluir:</b> revalidar condições e, quando permitido, tentar retornar uma vez ao aplicativo de origem.',
      '<b>Sem retorno:</b> explicar teto, foco, reprovação, expiração, controle pausado ou aplicativo indisponível. Prática aberta manualmente não abre redes.'
    ],'restriction:exhausted','Explorar restrição'],
    ['Do arquivo Anki à prática offline',[
      '<b>Biblioteca → arquivo ou catálogo.</b> O catálogo usa internet; importação usa o arquivo escolhido no Android.',
      '<b>Prévia:</b> quantidade, exemplos, mídias e incompatibilidades. Escolher resposta verificável ou autoavaliação antes de importar.',
      '<b>Download:</b> progresso, cancelamento, nova tentativa e alternativa pelo navegador/importação manual.',
      '<b>Após importar:</b> uso offline, respostas aceitas editáveis e aviso de estudo livre sem bônus se houver menos de cinco cards utilizáveis.'
    ],'import:empty','Explorar biblioteca'],
    ['Pessoa, preferências e tempo',[
      '<b>Perfil local:</b> avatar, nome, objetivos, estatísticas e histórico.',
      '<b>Preferências de aprendizagem:</b> nível, formatos e recursos locais de áudio.',
      '<b>Controle de tempo:</b> Normal, Demonstração, aplicativos e foco em área própria. Alterar modo ou aplicativos pausa o controle.',
      '<b>Conta futura:</b> entrada, recuperação e saída não alteram a disponibilidade do estudo básico local.'
    ],'control:normal','Explorar modos de tempo'],
    ['Amigos sem transformar tudo em pontuação',[
      '<b>Conceito futuro:</b> amizade aceita, convite, solicitação, lista vazia e participação desativada.',
      '<b>Ranking:</b> um dia de prática após concluir sessão de cinco atividades. Máximo de um ponto por dia; empates compartilham posição.',
      '<b>Verificação e autoavaliação:</b> identificar os modos praticados, mostrar resultados em medidas separadas e não criar precisão agregada.',
      '<b>Autonomia:</b> participação voluntária, visibilidade configurável, sem pontos por uso de redes e sem alterar teto de bônus.'
    ],'ranking:week','Explorar evolução social']
  ];
  document.querySelector('#flow-cards').innerHTML=flows.map(([title,steps,action,label])=>`<details><summary>${title}</summary><div class="flow-body"><ol>${steps.map(step=>`<li>${step}</li>`).join('')}</ol><button type="button" class="text-link" data-action="${action}">${label} ↗</button></div></details>`).join('');
  localizePreview(document.querySelector('#flow-cards'));
})();
