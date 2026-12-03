/* Conteúdo original de ensino. Os exercícios avaliados permanecem nos cursos. */
(function (root) {
  'use strict';
  const q = (prompt, answer, alternatives, feedback) => ({ prompt, answer, options: [answer, ...alternatives], feedback });
  const profile = (objective, example, translation, note, guided, transfer, production = '') =>
    ({ objective, example, translation, note, guided, transfer, production });

  const profiles = {
    en: {
      A1: profile('Faça um pedido gentil.', 'Water, please.', 'Água, por favor.',
        'Em um pedido curto, diga o nome da coisa e acrescente please.',
        q('Qual palavra deixa o pedido mais gentil?', 'please', ['water', 'hello'], 'Please quer dizer “por favor”.'),
        q('Como você pediria um livro?', 'A book, please.', ['It is a book.', 'The book is here.'], 'O nome da coisa seguido de please funciona como pedido.')),
      A2: profile('Combine outro horário.', 'Can we meet at six instead? — Sure, that works for me.', 'Podemos nos encontrar às seis em vez disso? — Claro, funciona para mim.',
        'Instead aponta para uma alternativa. That works for me aceita a proposta.',
        q('O que Sure, that works for me comunica?', 'Aceita a proposta.', ['Pede o endereço.', 'Recusa o encontro.'], 'A proposta é conveniente.'),
        q('Você quer remarcar para terça. Qual frase faz a proposta?', 'Can we meet on Tuesday instead?', ['Tuesday was busy.', 'I can show you the calendar.'], 'Can we… instead? propõe a troca.')),
      B1: profile('Relate uma experiência e explique a decisão.', 'I missed the bus, so I walked home. It took longer, but I enjoyed it.', 'Perdi o ônibus, então voltei a pé. Demorou mais, mas gostei.',
        'So introduz a consequência. But contrasta a demora com a avaliação positiva.',
        q('Por que a pessoa voltou a pé?', 'Porque perdeu o ônibus.', ['Porque gostou da caminhada.', 'Porque o caminho era mais curto.'], 'Depois de so aparece a decisão que resultou do imprevisto.'),
        q('Em “The shop was closed, so I ordered online”, qual foi a consequência?', 'A pessoa comprou pela internet.', ['A loja fechou depois da compra.', 'A pessoa desistiu da compra.'], 'A decisão aparece depois de so.'),
        'Relate uma mudança de planos e explique o motivo. Confira o conector que liga a decisão ao motivo.'),
      B2: profile('Pese uma proposta antes de defendê-la.', 'Although the plan is affordable, it may shift costs onto tenants. I would support it only if rents were protected.', "Embora o plano tenha um custo acessível, ele pode repassar despesas aos inquilinos. Eu só o apoiaria se os aluguéis fossem protegidos.",
        "Neste exemplo, although reconhece que o preço é uma vantagem. May indica possibilidade e only if introduz a condição para apoiar o plano.",
        q('Qual é a condição para o apoio?', 'Proteger os aluguéis.', ['Reduzir todos os custos.', 'Eliminar o plano.'], 'Only if introduz a condição que precisa ser atendida.'),
        q("Um plano faz sentido, mas você só o apoiaria com dados melhores. Qual frase comunica isso?", "Although the plan makes sense, I would support it only if we had better data.", ["Although the plan makes sense, I would support it even without better data.","Although we have better data, I would not support the plan."], "Although reconhece uma vantagem. Only if torna os dados melhores uma condição para o apoio."),
        'Dê sua opinião em duas frases. Reconheça uma vantagem e explicite um limite em registro adequado ao interlocutor.'),
    },
    es: {
      A1: profile('Apresente-se com uma frase.', 'Hola, me llamo Ana.', 'Olá, eu me chamo Ana.',
        'Hola abre a conversa. Me llamo vem antes do seu nome.',
        q('Qual parte informa o nome da pessoa?', 'me llamo Ana', ['hola', 'por favor'], 'Me llamo apresenta o nome de quem fala.'),
        q('Como Pablo diria o próprio nome?', 'Me llamo Pablo.', ['¿Cómo te llamas, Pablo?', 'Hasta luego, Pablo.'], 'Depois de me llamo vem o seu nome.')),
      A2: profile('Peça orientações na rua.', 'Perdone, ¿queda lejos la estación? — No, está a dos calles.', 'Com licença, a estação fica longe? — Não, está a duas quadras.',
        "Perdone inicia o pedido com cortesia. A pergunta ¿Queda lejos…? serve para saber se o local fica longe.",
        q('A estação está a que distância?', 'A duas quadras.', ['A duas horas.', 'Do outro lado da cidade.'], 'A dos calles dá uma distância aproximada em quadras.'),
        q('Como perguntar se o museu fica longe?', '¿Queda lejos el museo?', ['¿Cierra temprano el museo?', '¿Cuánto cuesta el museo?'], 'Lejos é “longe”.')),
      B1: profile('Explique uma mudança de rotina.', 'Antes iba en coche, pero ahora voy en bici porque ahorro tiempo.', 'Antes eu ia de carro, mas agora vou de bicicleta porque economizo tempo.',
        'Antes e ahora situam a mudança. Porque introduz a razão da escolha atual.',
        q('Por que a pessoa mudou de transporte?', 'Para economizar tempo.', ['Para gastar menos dinheiro.', 'Porque vendeu o carro.'], 'Ahorro tiempo é “economizo tempo”.'),
        q('Em “Ahora cocino en casa porque gasto menos”, o que vem depois de porque?', 'A razão do novo hábito.', ['O horário das refeições.', 'Um hábito antigo.'], 'Porque dá o motivo de a pessoa cozinhar em casa.'),
        'Compare dois hábitos seus. Explique a mudança e confira se o leitor distingue o antes do agora.'),
      B2: profile('Faça uma concessão e preserve uma ressalva.', 'Si bien el proyecto reduciría el tráfico, convendría evaluar su impacto en los comercios.', 'Embora o projeto reduzisse o trânsito, seria aconselhável avaliar seu impacto nos comércios.',
        'Si bien introduz uma concessão. Convendría faz uma recomendação cautelosa.',
        q('O que o autor recomenda?', 'Avaliar o impacto nos comércios.', ['Aprovar o projeto já.', 'Desconsiderar o trânsito.'], 'Convendría evaluar é uma recomendação de análise.'),
        q("Qual frase recomenda revisar os dados em tom formal e prudente?", "Convendría revisar los datos antes de decidir.", ["Hay que aprobarlo ya, sin más.","Los datos no sirven para nada."], "Convendría apresenta uma recomendação antes da decisão."),
        'Escreva uma recomendação para uma reunião. Reconheça um benefício e qualifique o grau de certeza da conclusão.'),
    },
    fr: {
      A1: profile('Diga o que quer beber.', 'Je voudrais de l’eau, s’il vous plaît.', 'Eu gostaria de água, por favor.',
        'Je voudrais equivale a “eu gostaria”. S’il vous plaît indica cortesia.',
        q('O que a pessoa pede?', 'Água.', ['Um livro.', 'Uma maçã.'], 'De l’eau é “água”, aqui sem quantidade definida.'),
        q('Como pedir um chá?', 'Je voudrais un thé.', ['Voilà votre thé.', 'Le thé est froid.'], 'Je voudrais introduz o que você quer.')),
      A2: profile('Explique um pequeno imprevisto.', 'Je suis en retard parce que le métro est en panne.', 'Estou atrasado porque o metrô está com defeito.',
        'Être en retard indica atraso. Parce que explica a causa.',
        q('O que causou o atraso?', 'Uma falha no metrô.', ['Um engarrafamento.', 'Um erro de endereço.'], 'En panne é quando o transporte deixa de funcionar.'),
        q('Como avisar que perdeu o ônibus e se atrasou?', 'Je suis en retard parce que j’ai raté le bus.', ['Le bus arrive et je suis à l’heure.', 'Je cherche l’arrêt de bus.'], 'Parce que liga o atraso à perda do ônibus.')),
      B1: profile('Justifique uma escolha com dois motivos.', 'J’ai repris le vélo pour gagner du temps. En plus, j’arrive de meilleure humeur.', 'Voltei a andar de bicicleta para ganhar tempo. Além disso, chego de melhor humor.',
        'Pour + infinitivo indica finalidade. En plus acrescenta outra razão.',
        q('Que vantagem vem depois de En plus?', 'A pessoa chega de melhor humor.', ['A pessoa ganha tempo.', 'A pessoa evita chuva.'], 'En plus acrescenta uma segunda vantagem.'),
        q('Em “Je loue un vélo pour visiter la ville”, o que pour visiter explica?', 'Para que a pessoa aluga a bicicleta.', ['Como ela pagou.', 'Quando o aluguel acaba.'], 'Pour + infinitivo indica o objetivo da ação.'),
        'Conte uma pequena decisão e justifique-a. Ligue a razão à decisão e acrescente um segundo ponto.'),
      B2: profile('Qualifique uma posição em registro formal.', 'Certes, la mesure est ambitieuse. Reste à savoir si elle sera applicable dans les petites communes.', 'É verdade que a medida é ambiciosa. Resta saber se será aplicável nos municípios pequenos.',
        'Certes reconhece um ponto. Reste à savoir si deixa em aberto uma questão decisiva.',
        q('O que ainda se precisa verificar?', 'Se municípios pequenos conseguem aplicar a medida.', ['Se a medida é ambiciosa.', 'Se existem municípios pequenos.'], 'A dúvida aparece depois de si.'),
        q("Você reconhece que o projeto é útil e ainda precisa saber se a equipe terá tempo para executá-lo. Qual formulação cabe numa nota formal?", "Certes, le projet est utile. Reste à savoir si l’équipe aura le temps de le mettre en œuvre.", ["Certes, le projet est utile. L’équipe aura le temps de le mettre en œuvre.","Le projet est inutile. Reste à savoir si l’équipe aura le temps de le mettre en œuvre."], "Certes reconhece a utilidade do projeto. Reste à savoir si mantém em aberto a questão do tempo."),
        'Escreva duas frases para uma nota formal. Reconheça um mérito e indique o que ainda precisa ser verificado.'),
    },
    it: {
      A1: profile('Diga o que procura.', 'Cerco la stazione.', 'Estou procurando a estação.',
        'Cerco significa “procuro”. Diga o lugar logo depois.',
        q('Que lugar a pessoa procura?', 'A estação.', ['A escola.', 'A praça.'], 'La stazione é “a estação”.'),
        q('Como dizer que procura o museu?', 'Cerco il museo.', ['Il museo è chiuso.', 'Vado al museo domani.'], 'Cerco introduz o lugar que você procura.')),
      A2: profile('Convide alguém para sair.', 'Ti va un caffè dopo il lavoro? — Volentieri!', 'Que tal um café depois do trabalho? — Com prazer!',
        'Ti va…? faz um convite informal. Volentieri responde com disposição.',
        q('Como a outra pessoa recebe o convite?', 'Aceita com prazer.', ['Pede outro horário.', 'Recusa sem explicar.'], 'Volentieri equivale a “com prazer”.'),
        q('Qual frase convida um amigo para um passeio?', 'Ti va una passeggiata?', ['La passeggiata è lunga.', 'Mi piace camminare da solo.'], 'Ti va…? oferece uma atividade ao interlocutor.')),
      B1: profile('Relate um problema e sua solução.', 'Non trovavo le chiavi, quindi ho chiamato mia sorella. Per fortuna aveva una copia.', 'Eu não achava as chaves, então liguei para minha irmã. Por sorte, ela tinha uma cópia.',
        'Quindi mostra o que foi feito em seguida. Per fortuna apresenta a solução como alívio.',
        q('O que resolveu o problema?', 'A irmã tinha uma cópia das chaves.', ['Compraram outra fechadura.', 'A pessoa achou o telefone.'], 'Una copia retoma o objeto já mencionado, le chiavi.'),
        q('Em “Ero stanco, quindi sono tornato a casa”, o que quindi liga?', 'Cansaço e decisão de ir para casa.', ['Dois horários simultâneos.', 'Duas pessoas da família.'], 'Quindi liga uma situação à sua consequência.'),
        'Narre um imprevisto em duas frases. Diga o que fez e como o problema terminou.'),
      B2: profile('Ajuste uma crítica ao contexto profissional.', 'Pur riconoscendo i vantaggi della proposta, ritengo opportuno discuterne i costi.', 'Mesmo reconhecendo as vantagens da proposta, considero oportuno discutir seus custos.',
        'Pur + gerúndio introduz concessão. Ritengo opportuno faz uma recomendação formal.',
        q('Qual ponto a pessoa quer discutir?', 'Os custos da proposta.', ['Quem redigiu a proposta.', 'O calendário de reuniões.'], 'I costi ainda precisam ser discutidos.'),
        q("Qual frase propõe esclarecer dúvidas antes de seguir, em registro profissional?", "Ritengo opportuno chiarire alcuni punti prima di procedere.", ["Questa proposta non vale niente.","Approviamola subito, senza discutere."], "Ritengo opportuno indica que o esclarecimento é aconselhável antes de prosseguir."),
        'Redija uma resposta profissional. Reconheça um benefício e formule uma ressalva que mantenha a conversa aberta.'),
    },
    de: {
      A1: profile('Identifique um objeto.', 'Das ist ein Buch.', 'Isto é um livro.',
        'Das ist aponta para algo e diz o que é. Buch é substantivo e começa com maiúscula.',
        q('O que a pessoa mostra?', 'Um livro.', ['Um copo.', 'Uma maçã.'], 'Ein Buch é “um livro”.'),
        q('Qual frase identifica uma maçã?', 'Das ist ein Apfel.', ['Ich esse einen Apfel.', 'Der Apfel ist rot.'], 'Das ist + nome do objeto apresenta o objeto.')),
      A2: profile('Encontre a plataforma certa.', 'Von welchem Gleis fährt der Zug? — Von Gleis drei.', 'De qual plataforma sai o trem? — Da plataforma três.',
        'Von welchem Gleis pergunta de qual via sai o trem. Responda com von Gleis seguido do número.',
        q('De onde sai esse trem?', 'Da plataforma três.', ['Da plataforma dois.', 'Da saída três.'], 'Gleis drei é a via três, indicada nas placas da estação.'),
        q('Como avisar que o trem sai da plataforma cinco?', 'Der Zug fährt von Gleis fünf.', ['Der Zug kommt um fünf Uhr.', 'Der Zug hält fünf Minuten.'], 'Von Gleis indica o ponto de partida.')),
      B1: profile('Justifique uma escolha em uma conversa.', 'Ich nehme den Zug, weil ich unterwegs arbeiten kann. Außerdem komme ich direkt im Zentrum an.', 'Vou de trem porque posso trabalhar no caminho. Além disso, chego diretamente ao centro.',
        "Weil apresenta a causa. Nesta estrutura, o verbo conjugado fica no fim da oração com weil. Außerdem acrescenta um argumento.",
        q('Qual é o primeiro motivo para ir de trem?', 'Poder trabalhar no caminho.', ['Chegar ao centro.', 'Pagar menos pela passagem.'], 'O primeiro motivo está na oração com weil.'),
        q('Qual frase justifica uma compra pelo preço?', 'Ich kaufe es, weil es günstiger ist.', ['Ich kaufe es. Es ist angekommen.', 'Ich kaufe es, dann bezahle ich.'], 'Weil es günstiger ist é “porque é mais barato”.'),
        'Apresente uma escolha e explique por que a faria. Confira a posição do verbo na oração com weil.'),
      B2: profile('Construa um contraste com tom contido.', 'Die Maßnahme ist zwar sinnvoll, dürfte aber in kleinen Betrieben schwer umzusetzen sein.', 'A medida faz sentido, mas provavelmente será difícil de implementar em pequenas empresas.',
        'Zwar … aber concede o primeiro ponto e contrapõe o segundo. Dürfte marca uma suposição.',
        q('O que se prevê com cautela?', 'Dificuldade de implementação em pequenas empresas.', ['Encerramento imediato das atividades.', 'Benefícios exclusivos para pequenas empresas.'], 'Dürfte schwer umzusetzen sein é uma previsão de dificuldade.'),
        q("Qual frase apresenta os atrasos como uma previsão provável?", "Das dürfte zu Verzögerungen führen.", ["Das führt in jedem Fall zu Verzögerungen.","Die Verzögerungen stehen bereits fest."], "Dürfte apresenta os atrasos como prováveis."),
        'Escreva duas frases para um e-mail profissional. Conceda um ponto e diferencie um fato de uma previsão.'),
    },
    ja: {
      A1: profile('Cumprimente e agradeça.', 'こんにちは。ありがとうございます。', 'Olá. Muito obrigado(a).',
        'こんにちは é uma saudação diurna. ありがとうございます agradece com cortesia. O は final da saudação soa como wa.',
        q('Qual expressão agradece?', 'ありがとうございます', ['こんにちは', 'はじめまして'], 'ありがとうございます agradece com cortesia.'),
        q('Ao chegar à tarde, antes de receber ajuda, qual saudação cabe?', 'こんにちは', ['おやすみなさい', 'ありがとうございます'], 'こんにちは é “olá” neste contexto.')),
      A2: profile('Entenda a hora de um encontro.', '何時に駅で会いますか。― 午後三時に会いましょう。', 'A que horas nos encontramos na estação? — Vamos nos encontrar às três da tarde.',
        '何時 pergunta a hora. に marca o horário e で indica onde acontece a ação.',
        q('Qual horário é proposto?', 'Três da tarde.', ['Três da manhã.', 'Meio-dia.'], '午後 indica tarde e 三時 indica três horas.'),
        q('Em “五時に公園で会いましょう”, onde é o encontro?', 'No parque.', ['Na estação.', 'Em casa.'], '公園 é parque e で marca o local.')),
      B1: profile('Explique uma mudança de planos.', '雨が降っていたので、散歩の代わりに家で映画を見ました。', 'Como estava chovendo, em vez de passear vi um filme em casa.',
        'ので indica a causa da decisão. の代わりに apresenta a ação substituída.',
        q('O que foi substituído pelo filme?', 'O passeio.', ['O trabalho.', 'Uma ida ao cinema.'], '散歩の代わりに é “em vez do passeio”.'),
        q('Em “店が閉まっていたので、家で料理しました”, qual é a causa?', 'O estabelecimento estava fechado.', ['A comida já estava pronta.', 'As compras chegaram tarde.'], 'ので liga o fechamento à decisão de cozinhar.'),
        'Relate uma mudança de planos com duas ideias ligadas por ので. Identifique na releitura qual trecho dá a causa.'),
      B2: profile('Reconheça um benefício e faça uma ressalva.', '確かに便利ですが、個人情報の扱いにはもう少し慎重になるべきでしょう。', 'Sem dúvida é conveniente, mas seria sensato ter um pouco mais de cautela com o tratamento de dados pessoais.',
        '確かに reconhece o argumento anterior. べきでしょう formula uma recomendação com cautela.',
        q('Onde o autor quer mais cautela?', 'No tratamento de dados pessoais.', ['No preço do serviço.', 'Na velocidade de acesso.'], '個人情報の扱い é o aspecto que o autor destaca.'),
        q("Qual opção reconhece a conveniência e recomenda avaliar melhor antes de decidir? 検討 significa “avaliar com atenção”.", "確かに便利ですが、決定する前にもう少し検討すべきでしょう。", ["確かに便利ですが、今すぐ決定すべきでしょう。","確かに便利ですから、これ以上検討する必要はありません。"], "確かに便利ですが reconhece a conveniência e abre a ressalva. 検討すべきでしょう recomenda avaliar melhor."),
        'Responda a uma proposta em registro cortês. Admita uma vantagem e dê uma razão para manter uma ressalva.'),
    },
    ko: {
      A1: profile('Cumprimente e diga seu nome.', '안녕하세요. 저는 민수예요.', 'Olá. Eu sou Minsu.',
        "안녕하세요 é um cumprimento cortês. 저는 introduz a apresentação. Em 민수예요, 예요 vem depois do nome 민수, que termina em vogal.",
        q('Qual parte é a saudação?', '안녕하세요', ['저는 민수예요', '민수'], '안녕하세요 vem antes da apresentação.'),
        q('Qual frase apresenta Jisu?', '저는 지수예요.', ['안녕하세요.', '감사합니다.'], '저는 지수예요 quer dizer “eu sou Jisu”.')),
      A2: profile('Negocie quando se encontrar.', '토요일에 시간 있어요? — 오전에는 바쁘고 오후에는 괜찮아요.', 'Tem tempo no sábado? — De manhã estou ocupado(a), mas à tarde está bom.',
        '오전 é manhã e 오후 é tarde. A marca 는 põe os períodos em contraste.',
        q('Quando a pessoa tem disponibilidade?', 'À tarde.', ['De manhã.', 'O dia inteiro.'], '오후에는 괜찮아요 significa que à tarde funciona.'),
        q('Como perguntar se a pessoa tem tempo no domingo?', '일요일에 시간 있어요?', ['일요일이 며칠이에요?', '토요일까지 바빠요.'], '일요일에 dá o dia e 시간 있어요? pergunta pela disponibilidade.')),
      B1: profile('Ligue um imprevisto à sua decisão.', '길이 많이 막혀서 지하철을 탔어요. 덕분에 제시간에 도착했어요.', 'Como havia muito trânsito, peguei o metrô. Graças a isso, cheguei na hora.',
        '막혀서 liga o trânsito à escolha. 덕분에 apresenta um resultado favorável.',
        q('Por que a pessoa pegou o metrô?', 'Porque havia muito trânsito.', ['Porque perdeu a passagem.', 'Porque o metrô estava vazio.'], 'A oração que termina em 막혀서 dá o motivo.'),
        q('Em “친구가 도와준 덕분에 일을 끝냈어요”, o que ajudou?', 'A ajuda de um amigo.', ['Um prazo maior.', 'Uma pausa no trabalho.'], '덕분에 atribui o resultado a uma circunstância favorável.'),
        'Conte um imprevisto e a solução que escolheu. Use um conector causal e diga o resultado.'),
      B2: profile('Faça uma concessão e recomende reavaliar.', '효율이 높아진다는 점은 인정하지만, 안전 문제를 먼저 검토할 필요가 있습니다.', 'Reconheço que a eficiência aumentaria, mas é preciso avaliar primeiro a questão da segurança.',
        '인정하지만 reconhece uma vantagem e introduz contraste. 필요가 있습니다 apresenta necessidade em registro formal.',
        q('Qual aspecto precisa ser examinado primeiro?', 'A segurança.', ['O ganho de eficiência.', 'A divulgação do plano.'], '안전 문제 é “questão da segurança”.'),
        q("Qual frase recomenda examinar dados adicionais antes da decisão, em registro formal? 추가 자료 significa “dados adicionais”.", "결정에 앞서 추가 자료를 검토할 필요가 있습니다.", ["당장 결정해요.","더 볼 필요는 전혀 없어요."], "검토할 필요가 있습니다 indica a necessidade de examinar os dados. 결정에 앞서 situa o exame antes da decisão."),
        'Redija uma intervenção breve para uma reunião. Reconheça um argumento e indique o que precisa ser examinado antes da decisão.'),
    },
  };

  const card = (title, examples, note, guided, transfer) => ({ title, examples, note, guided, transfer });
  // Texto, significado e, quando útil, apoio de leitura curado.
  const foundations = {
    en: [
      card('O som de th', [['think', 'pensar'], ['this', 'isto']], 'Toque a ponta da língua de leve nos dentes superiores e deixe o ar passar. Em think o som não vibra. Em this há vibração.',
        q('Qual palavra começa com th sem vibração?', 'think', ['this', 'water'], 'Think começa com o th sem vibração.'),
        q('Qual palavra tem o th com vibração?', 'this', ['think', 'water'], 'O começo de this tem vibração.')),
      card('Lábios arredondados para w', [['water', 'água'], ['wine', 'vinho'], ['vine', 'videira']], 'No w de water, arredonde os lábios e passe à vogal. No v de vine, os dentes superiores tocam o lábio inferior.',
        q('Em qual palavra você começa arredondando os lábios?', 'water', ['vine', 'think'], 'Water começa com w.'),
        q('Qual palavra do par wine / vine significa vinho?', 'wine', ['vine', 'water'], 'Wine tem w. Vine significa videira.')),
    ],
    es: [
      card('Ñ tem som parecido com nh', [['mañana', 'amanhã'], ['niño', 'menino'], ['nada', 'nada']], 'O til é parte da letra ñ. Em niño, o som de ñ lembra o nh de “ninho”.',
        q('Qual palavra contém ñ?', 'niño', ['nada', 'hola'], 'Ñ aparece no meio de niño.'),
        q("Qual escrita em espanhol usa a letra que soa como o nh de “banho”?", "baño", ["bano","baho"], "Baño significa “banheiro”. A letra ñ tem o som parecido com nh.")),
      card('J em espanhol', [['jugo', 'suco'], ['jardín', 'jardim'], ['gato', 'gato']], 'O j de jugo e jardín costuma soar como um sopro áspero. A intensidade varia conforme a região.',
        q('Qual palavra tem o j inicial de jugo?', 'jardín', ['gato', 'niño'], 'Jardín começa com a mesma letra e o mesmo tipo de som.'),
        q('No cardápio, qual palavra aponta para suco?', 'jugo', ['jardín', 'gato'], 'Jugo é “suco”, sobretudo na América Latina.')),
    ],
    fr: [
      card('U e ou soam diferente', [['tu', 'tu, você informal'], ['tout', 'tudo'], ['rue', 'rua']], 'Para o u de tu, faça a língua de “i” com os lábios arredondados. Ou, como em tout, soa perto do “u” português.',
        q('Qual escrita representa o som mais próximo de “u” em tout?', 'ou', ['u', 't'], "Em tout dito sozinho, ou corresponde a esse som e o t final fica mudo."),
        q('Qual palavra significa rua e acaba no som de tu?', 'rue', ['tout', 'bon'], 'Rue e tu têm o mesmo u francês.')),
      card('Vogais nasais', [['bon', 'bom'], ['vin', 'vinho'], ['un bon vin', 'um bom vinho']], 'Em bon e vin, o n indica que a vogal é nasal. Escute a diferença entre as vogais das palavras, sem acrescentar n ao fim.',
        q('Qual palavra significa vinho?', 'vin', ['bon', 'rue'], 'Vin tem vogal nasal e significa “vinho”.'),
        q('Qual expressão diz “um bom vinho”?', 'un bon vin', ['une rue', 'une pomme'], 'Bon descreve o vinho nesta expressão.')),
    ],
    it: [
      card('Ci e chi', [['cibo', 'comida'], ['chi', 'quem'], ['chiave', 'chave']], 'Em ci, o c de cibo lembra “tch”. Em chi, o h mantém o som de k.',
        q('Em qual palavra c tem som perto de “tch”?', 'cibo', ['chi', 'chiave'], 'O c antes de i, sem h, tem o som de cibo.'),
        q('Qual escrita conserva o som de k antes de i?', 'chi', ['ci', 'gn'], 'O h de chi indica o som de k.')),
      card('Gn soa como nh', [['bagno', 'banheiro'], ['gnocchi', 'nhoque']], 'Em banho e bagno, o som central é parecido. O italiano escreve gn. Gnocchi começa com esse som.',
        q('Em bagno, que duas letras fazem um som parecido com “nh”?', 'gn', ['ch', 'bg'], 'Gn transmite esse som como um grupo.'),
        q('Qual palavra você procuraria na placa do banheiro?', 'bagno', ['cibo', 'chiave'], 'Bagno significa banheiro neste contexto.')),
    ],
    de: [
      card('Ü e u', [['Tür', 'porta'], ['tut', 'faz'], ['müde', 'cansado(a)']], 'Faça a língua de “i” e arredonde os lábios para o ü de Tür. Em tut, o u se aproxima do “u” português.',
        q('Em qual palavra a vogal tem trema?', 'Tür', ['tut', 'Buch'], 'Tür escreve-se com ü.'),
        q('Qual palavra significa cansado(a) e tem ü?', 'müde', ['tut', 'Buch'], 'Müde descreve alguém cansado.')),
      card('Ch e ß', [['ich', 'eu'], ['Buch', 'livro'], ['Straße', 'rua']], 'Em ich, o ch é um sopro com a língua perto do céu da boca. Em Buch o sopro vem mais atrás. ß, como em Straße, tem som de s.',
        q('Qual palavra é escrita com ß?', 'Straße', ['ich', 'Buch'], 'Straße usa ß para o som de s depois de vogal longa.'),
        q('Qual palavra é livro e termina em ch?', 'Buch', ['Straße', 'ich'], 'Buch termina no ch produzido mais atrás.')),
    ],
    ja: [
      card('Hiragana · três vogais', [['あ', 'vogal a', 'a'], ['い', 'vogal i', 'i'], ['う', 'vogal u', 'u'], ['あい', 'amor', 'ai']], "Cada sinal representa uma unidade rítmica. Junte あ e い para ler あい. As letras pequenas junto de um kanji se chamam furigana. Em 本 (“livro”), mostram a leitura ほん.",
        q('Qual é o hiragana para a?', 'あ', ['い', 'う'], 'あ representa a.'),
        q('Que palavra junta a + i para dizer “amor”?', 'あい', ['うい', 'いあ'], 'Leia da esquerda para a direita: あ + い.')),
      card('Hiragana · uma saudação em partes', [['こ', 'sinal ko', 'ko'], ['ん', 'sinal nasal', 'n'], ['にち', 'parte da saudação', 'nichi'], ['こんにちは', 'olá, durante o dia', 'konnichiwa']], 'Leia こ・ん・に・ち・は em partes. Nesta saudação, は final é pronunciado wa.',
        q('Como soa o último sinal em こんにちは?', 'wa', ['ha', 'ko'], 'Nesta expressão, は soa como wa.'),
        q('Que expressão você usaria como “olá” à tarde?', 'こんにちは', ['おやすみなさい', 'ありがとうございます'], 'こんにちは é uma saudação diurna.')),
      card('Katakana · vogais e duração', [['ア', 'vogal a', 'a'], ['イ', 'vogal i', 'i'], ['コーヒー', 'café', 'kōhī']], 'O katakana aparece em muitas palavras emprestadas. O traço ー prolonga a vogal anterior. Escute os dois prolongamentos em コーヒー.',
        q('Em コーヒー, que sinal marca duração?', 'ー', ['コ', 'イ'], 'ー alonga a vogal que vem antes dele.'),
        q("Em ケーキ (“bolo”), ケ se lê ke e キ se lê ki. Qual vogal o traço ー prolonga?", "O e de ケ.", ["O i de キ.","O e e o i."], "ー fica depois de ケ e prolonga a vogal e. Leia kēki.")),
      card('Marcas que mudam a leitura', [['か', 'sinal ka', 'ka'], ['が', 'sinal ga', 'ga'], ['きゃく', 'cliente, visitante', 'kyaku'], ['きって', 'selo postal', 'kitte']], '゛ muda か para が. Em きゃ, o ゃ pequeno se junta ao sinal anterior. Antes de て, o っ pequeno marca uma breve pausa que alonga a consoante t.',
        q('O que muda ao acrescentar ゛ a か?', 'ka passa a ga', ['ka vira uma vogal longa', 'ka vira kya'], 'Os dois traços de dakuten mudam a consoante.'),
        q('Qual palavra tem っ pequeno antes de て?', 'きって', ['きゃく', 'コーヒー'], 'きって tem uma pausa antes de t.')),
    ],
    ko: [
      card('Jamo · uma vogal ao lado', [['ㅎ', 'consoante h'], ['ㅏ', 'vogal a'], ['하', 'bloco com ㅎ e ㅏ', 'ha']], "A vogal vertical ㅏ vai à direita de ㅎ. Leia 하 como uma unidade, com um sopro leve antes da vogal.",
        q('Onde está ㅏ em 하?', 'À direita de ㅎ.', ['Abaixo de ㅎ.', 'Acima de ㅎ.'], 'Com ㅏ, a posição da vogal é à direita.'),
        q("Forme outro bloco. Qual opção junta ㄴ e ㅏ lado a lado?", "나", ["니","노"], "Em 나, ㅏ fica à direita da consoante ㄴ, na mesma posição que em 하.")),
      card('Acrescente uma consoante final', [['하', 'bloco ha', 'ha'], ['ㄴ', 'consoante n'], ['한', 'bloco com final n', 'han']], 'Em 한, a vogal fica à direita e o ㄴ final entra embaixo. O bloco termina com som de n.',
        q('Que letra ocupa a parte de baixo em 한?', 'ㄴ', ['ㅏ', 'ㅎ'], 'ㄴ é a consoante final.'),
        q("Vimos que ㄴ + ㅏ forma 나. Qual bloco acrescenta ㄴ embaixo de 나?", "난", ["나","낭"], "O ㄴ final fica embaixo do bloco e forma 난.")),
      card('Vogal abaixo e dois papéis de ㅇ', [['오', 'bloco o', 'o'], ['아', 'bloco a', 'a'], ['앙', 'bloco com final ng', 'ang']], 'ㅇ inicial ocupa o lugar da consoante e fica mudo. A vogal horizontal ㅗ entra abaixo em 오. No fim do bloco, ㅇ soa ng.',
        q('Qual som tem o ㅇ inicial de 오?', 'Ele fica mudo.', ['ng', 'n'], '오 começa direto pela vogal o.'),
        q('Qual bloco tem ㅇ final com som ng?', '앙', ['오', '아'], 'Em 앙, o ㅇ embaixo tem som ng.')),
      card('Uma saudação em blocos', [["안녕","oi, informal","an-nyeong"],["안녕하세요","olá, cortês","an-nyeong-ha-se-yo"],["저는 민수예요","eu sou Minsu","jeo-neun Min-su-ye-yo"],["감사합니다","obrigado(a)","gam-sa-ham-ni-da"]], "Em 안・녕・하・세・요, separe os blocos e depois leia a saudação inteira. Em 감사합니다, o ㅂ final de 합 soa como ㅁ antes do ㄴ de 니. A escrita continua com ㅂ.",
        q('Qual expressão é um olá cortês?', '안녕하세요', ['안녕', '저는 민수예요'], '안녕하세요 é a saudação cortês apresentada aqui.'),
        q("Em 감사합니다, como soa o ㅂ final de 합 antes de ㄴ?", "Como ㅁ.", ["Como ㄴ.","Como ㅂ."], "Nesta expressão, 합 soa 함 por vir antes do ㄴ de 니.")),
    ],
  };

  // A entrada não presume que o aluno conheça a escrita ou o que as expressões significam.
  // Estes exemplos são autorais; as referências metodológicas ficam em PEDAGOGIA.md.
  const firstWords = {
    en: ['Hello', 'olá', 'My name is Maya.', 'Meu nome é Maya.', 'My name is', 'meu nome é', 'Maya'],
    es: ['Hola', 'olá', 'Me llamo Ana.', 'Eu me chamo Ana.', 'Me llamo', 'eu me chamo'],
    fr: ['Bonjour', 'olá, bom dia', "Je m’appelle Ana.", 'Eu me chamo Ana.', 'Je m’appelle', 'eu me chamo'],
    it: ['Ciao', 'oi, tchau em situações informais', 'Mi chiamo Ana.', 'Eu me chamo Ana.', 'Mi chiamo', 'eu me chamo'],
    de: ['Hallo', 'olá', 'Ich heiße Ana.', 'Eu me chamo Ana.', 'Ich heiße', 'eu me chamo'],
  };
  const firstUses = {
    en: {title:'Cumprimente com Hello',other:['Hi','oi, mais informal'],greeting:'Use Hello para cumprimentar alguém ao chegar ou começar uma conversa. Hi é uma alternativa mais informal.',intro:'My name is significa “meu nome é”. My quer dizer “meu/minha”, name é “nome” e is é “é”. Use My name is seguido do seu nome: My name is Maya.'},
    es: {title:'Cumprimente com Hola',other:['Buenos días','bom dia'],greeting:'Use Hola para cumprimentar alguém ao chegar ou começar uma conversa. Pela manhã, você também pode dizer Buenos días.',intro:'Me llamo significa “eu me chamo”. Use Me llamo seguido do seu nome: Me llamo Ana. Me se refere à própria pessoa; a expressão completa serve para dizer como você se chama.'},
    fr: {title:'Cumprimente com Bonjour',other:['Salut','oi, informal'],greeting:'Use Bonjour para cumprimentar durante o dia. Salut é uma opção informal entre amigos e pessoas próximas.',intro:'Je m’appelle significa “eu me chamo”. Je é “eu” e m’appelle, com Je, diz “me chamo”. Use a expressão seguida do nome: Je m’appelle Ana.'},
    it: {title:'Cumprimente com Ciao',other:['Buongiorno','bom dia, cumprimento mais formal'],greeting:'Use Ciao para dizer “oi” ou “tchau” a amigos e pessoas próximas. Para cumprimentar com mais formalidade durante o dia, use Buongiorno.',intro:'Mi chiamo significa “eu me chamo”. Use Mi chiamo seguido do seu nome: Mi chiamo Ana. Mi se refere à própria pessoa; a expressão completa apresenta seu nome.'},
    de: {title:'Cumprimente com Hallo',other:['Guten Tag','bom dia/boa tarde, cumprimento mais formal'],greeting:'Use Hallo para dizer “olá” ao encontrar alguém. Guten Tag é uma alternativa mais formal durante o dia.',intro:'Ich heiße significa “eu me chamo”. Ich é “eu”; heiße informa como essa pessoa se chama. Use a expressão seguida do nome: Ich heiße Ana.'},
  };
  for (const [lang, [word, meaning, sentence, translation, expression, expressionMeaning, name = 'Ana']] of Object.entries(firstWords)) {
    const use=firstUses[lang];
    foundations[lang].unshift(
      card(use.title, [[word, meaning], use.other],
        use.greeting,
        q('O que ' + word + ' comunica neste exemplo?', meaning, ['um número', 'um pedido de desculpas'], word + ' é usado como cumprimento aqui.'),
        q('Você acabou de encontrar alguém. Qual expressão abre a conversa?', word, ['42', 'Ana'], 'Use o cumprimento que acabou de aprender.')),
      card('Diga seu nome', [[expression, expressionMeaning], [sentence, translation]],
        use.intro,
        q('Na frase ' + sentence + ', qual é o nome da pessoa?', name, [word, expression], 'Nesta frase, o nome é ' + name + '. Ele vem depois da expressão de apresentação.'),
        q('Qual expressão você usa antes do seu nome?', expression, [word, name], expression + ' significa “' + expressionMeaning + '”.')),
    );
  }
  foundations.ja.unshift(card('Antes de ler: as três escritas',
    [['あ', 'hiragana: sinal para a unidade rítmica a', 'a'], ['ア', 'katakana: outro sinal para a', 'a'], ['本', 'kanji usado na palavra livro', 'ほん · hon']],
    'あ, em hiragana, e ア, em katakana, se leem a. 本 é a palavra “livro”, lida ほん (hon) neste exemplo. Você encontrará essas três escritas ao ler japonês.',
    q('Qual destes sinais é hiragana?', 'あ', ['ア', '本'], 'あ é hiragana. ア é katakana e 本 é kanji.'),
    q('Em qual sistema está o sinal ア?', 'Katakana', ['Hiragana', 'Kanji'], 'ア pertence ao katakana; aqui representa a.')));
  foundations.ja.push(
    card('O que é um kanji?', [['本', 'livro, nesta palavra', 'ほん · hon'], ['水', 'água, nesta palavra', 'みず · mizu']],
      'Um kanji é um caractere usado para escrever palavras. A leitura depende da palavra e do contexto: não existe uma única pronúncia fixa para todo uso. Aqui 本 é a palavra hon, “livro”, e 水 é mizu, “água”. O furigana é a leitura em kana que aparece junto do kanji.',
      q('Nesta palavra, o que 本 significa?', 'livro', ['água', 'olá'], '本, lido ほん (hon), é “livro” neste exemplo.'),
      q('Qual palavra aprendida significa água?', '水', ['本', 'あ'], '水, lido みず (mizu), é “água”.')),
    card('Da expressão à apresentação', [['はじめまして', 'prazer em conhecer você no primeiro encontro', 'hajimemashite'], ['マリア', 'nome Maria em katakana', 'Maria'], ['です', 'final cortês usado nesta apresentação', 'desu'], ['マリアです', 'sou Maria, neste contexto', 'Maria desu']],
      'Em um primeiro encontro, comece com はじめまして. Nome + です apresenta você com cortesia. O contexto pode mostrar quem fala; não é preciso começar toda frase com “eu”. Aqui aprendemos a expressão pronta antes de analisar frases maiores.',
      q('Que parte é o nome em マリアです?', 'マリア', ['です', 'はじめまして'], 'マリア é o nome; です encerra esta apresentação.'),
      q('Você está se apresentando como Maria. Qual expressão serve?', 'マリアです', ['本', '水'], 'Nome + です forma a apresentação ensinada.')),
  );
  foundations.ko.unshift(card('Antes de ler: o alfabeto hangul',
    [['ㅎ', 'uma letra consoante'], ['ㅏ', 'uma letra vogal'], ['하', 'duas letras reunidas em um bloco de sílaba', 'ha']],
    'ㅎ representa a consoante h e ㅏ, a vogal a. Juntas, formam 하, lido ha. Essas letras se chamam jamo e fazem parte do hangul, o alfabeto coreano.',
    q('O que forma o bloco 하?', 'ㅎ + ㅏ', ['ㅏ + ㄴ', 'ㅇ + ㅗ'], 'A consoante ㅎ e a vogal ㅏ formam 하.'),
    q('Como se chamam as letras usadas para montar esses blocos?', 'Jamo', ['Kanji', 'Katakana'], 'Jamo são as letras do hangul.')));
  foundations.ko.push(card('Da palavra à apresentação',
    [['저', 'eu, forma modesta', 'jeo'], ['는', 'partícula que marca o tema neste exemplo', 'neun'], ['저는', 'quanto a mim, nesta apresentação', 'jeo-neun'], ['민수예요', 'sou Minsu, neste contexto', 'Min-su-ye-yo']],
    '저는 introduz quem fala, como “eu” nesta apresentação. 민수 é o nome Minsu. Depois desse nome, 예요 completa a apresentação: 저는 민수예요 significa “eu sou Minsu”. A partícula 는 fica junto de 저.',
    q('Na apresentação 저는 민수예요, qual é o nome?', '민수', ['저는', '는'], '민수 é Minsu. As outras partes organizam a apresentação.'),
    q('Qual frase apresenta Minsu?', '저는 민수예요.', ['감사합니다.', '안녕하세요.'], 'A primeira frase diz “eu sou Minsu”; as outras agradecem e cumprimentam.')));

  const vocabulary = {
    en: [['an apple'], ['water'], ['a book']],
    es: [['una manzana'], ['agua'], ['un libro']],
    fr: [['une pomme'], ['de l’eau'], ['un livre']],
    it: [['una mela'], ['acqua'], ['un libro']],
    de: [['ein Apfel'], ['Wasser'], ['ein Buch']],
    ja: [['りんご', 'ringo'], ['水', 'mizu'], ['本', 'hon']],
    ko: [['사과', 'sa-gwa'], ['물', 'mul'], ['책', 'chaek']],
  };
  const meanings = ['maçã', 'água', 'livro'];
  const images = [
    {
      "id": "apple",
      "title": "Red apple on white background.jpg",
      "author": "Sprinno",
      "date": "2010 (envio em 2014)",
      "sourcePage": "https://commons.wikimedia.org/wiki/File:Red_apple_on_white_background.jpg",
      "remoteURL": "https://upload.wikimedia.org/wikipedia/commons/1/1f/Red_apple_on_white_background.jpg",
      "altPT": "Uma maçã vermelha sobre fundo branco.",
      "license": "CC0-1.0",
      "licenseURL": "https://creativecommons.org/publicdomain/zero/1.0/",
      "verifiedAt": "2026-11-20",
      "AIgenerated": false
    },
    {
      "id": "water",
      "title": "Glass of Water (50838445027).jpg",
      "author": "Alabama Extension / Margaret Barse",
      "date": "2020",
      "sourcePage": "https://commons.wikimedia.org/wiki/File:Glass_of_Water_(50838445027).jpg",
      "remoteURL": "https://upload.wikimedia.org/wikipedia/commons/d/d2/Glass_of_Water_%2850838445027%29.jpg",
      "altPT": "Um copo com água.",
      "license": "CC0-1.0",
      "licenseURL": "https://creativecommons.org/publicdomain/zero/1.0/",
      "verifiedAt": "2026-11-20",
      "AIgenerated": false
    },
    {
      "id": "book",
      "title": "Book from the Special Collections.jpg",
      "author": "LingLass",
      "date": "2024",
      "sourcePage": "https://commons.wikimedia.org/wiki/File:Book_from_the_Special_Collections.jpg",
      "remoteURL": "https://upload.wikimedia.org/wikipedia/commons/9/9c/Book_from_the_Special_Collections.jpg",
      "altPT": "Um livro do acervo de coleções especiais.",
      "license": "CC0-1.0",
      "licenseURL": "https://creativecommons.org/publicdomain/zero/1.0/",
      "verifiedAt": "2026-11-20",
      "AIgenerated": false
    },
    {
      "id": "coffee",
      "title": "Coffee and white saucer.jpg",
      "author": "Douglas Perkins",
      "date": "2015-07-19",
      "sourcePage": "https://commons.wikimedia.org/wiki/File:Coffee_and_white_saucer.jpg",
      "remoteURL": "https://upload.wikimedia.org/wikipedia/commons/6/62/Coffee_and_white_saucer.jpg",
      "altPT": "Uma xícara branca com café sobre um pires branco.",
      "license": "CC0-1.0",
      "licenseURL": "https://creativecommons.org/publicdomain/zero/1.0/",
      "verifiedAt": "2026-11-20",
      "AIgenerated": false
    },
    {
      "id": "station",
      "title": "Santa Clara California CalTrain station and tracks.jpg",
      "author": "Tomwsulcer",
      "date": "2012-03-15",
      "sourcePage": "https://commons.wikimedia.org/wiki/File:Santa_Clara_California_CalTrain_station_and_tracks.jpg",
      "remoteURL": "https://upload.wikimedia.org/wikipedia/commons/2/24/Santa_Clara_California_CalTrain_station_and_tracks.jpg",
      "altPT": "Uma estação ferroviária em Santa Clara, com plataformas e trilhos.",
      "license": "CC0-1.0",
      "licenseURL": "https://creativecommons.org/publicdomain/zero/1.0/",
      "verifiedAt": "2026-11-20",
      "AIgenerated": false
    }
  ];

  // Vocabulário ilustrado: a foto só aparece quando um destes termos curados
  // está no modelo real da etapa no idioma do curso. Latinos comparam palavras
  // inteiras; JA evita kanji/número vizinho quando isolated; KO exige início de
  // palavra. Termos longos e exclusões evitam homógrafos (pomme de terre, 사과
  // como desculpa, 물건, 책임, 지역, 水曜日, 日本, estación do ano etc.).
  const visualMeanings = { apple: 'maçã', water: 'água', book: 'livro', coffee: 'café (a bebida)', station: 'estação de trem' };
  const visualNotes = {
    apple: 'Uma fruta que se pede ou compra pelo nome.',
    water: 'Bebida comum em pedidos simples.',
    book: 'Objeto que se lê, empresta ou compra.',
    coffee: 'Bebida pedida em cafés e restaurantes.',
    station: 'Lugar onde se pega o trem.',
  };
  const v = (word, terms, extra = {}) => ({ word, terms, ...extra });
  const visualVocabulary = {
    en: {
      apple: v('an apple', ['apple', 'apples']),
      water: v('water', ['water']),
      // Só formas nominais: “book a table” e “booked” falam de reserva.
      book: v('a book', ['a book', 'the book', 'this book', 'that book', 'my book', 'your book', 'his book', 'her book',
        'the books', 'my books', 'these books', 'those books', 'new book', 'good book']),
      coffee: v('coffee', ['coffee', 'coffees']),
      station: v('the train station', ['train station', 'railway station', 'station platform']),
    },
    es: {
      // Manzana também é quarteirão em indicações de caminho.
      apple: v('una manzana', ['quiero una manzana', 'comer una manzana', 'una manzana roja', 'kilo de manzanas', 'las manzanas rojas']),
      water: v('agua', ['agua']),
      book: v('un libro', ['libro', 'libros']),
      coffee: v('un café', ['un café', 'del café', 'café con leche', 'café solo', 'dos cafés', 'taza de café'], { exclude: ['en un café', 'en el café', 'al lado del café'] }),
      station: v('la estación de tren', ['estación de tren', 'estación de trenes', 'estación central']),
    },
    fr: {
      apple: v('une pomme', ['pomme', 'pommes'], { exclude: ['pomme de terre', 'pommes de terre'] }),
      water: v('de l’eau', ['eau', 'eaux']),
      book: v('un livre', ['un livre', 'le livre', 'ce livre', 'mon livre', 'ton livre', 'son livre', 'des livres', 'les livres', 'mes livres']),
      coffee: v('un café', ['un café', 'du café', 'deux cafés', 'café crème', 'café au lait', 'tasse de café'], { exclude: ['dans un café', 'dans le café', 'au café'] }),
      station: v('la gare', ['la gare', 'une gare', 'gare de', 'gares']),
    },
    it: {
      apple: v('una mela', ['mela', 'mele']),
      water: v('acqua', ['acqua']),
      book: v('un libro', ['libro', 'libri']),
      coffee: v('un caffè', ['caffè', 'caffe', 'caffè latte']),
      station: v('la stazione', ['la stazione', 'alla stazione', 'in stazione', 'della stazione', 'dalla stazione', 'stazione ferroviaria', 'stazione centrale']),
    },
    de: {
      apple: v('ein Apfel', ['apfel', 'äpfel']),
      water: v('Wasser', ['wasser', 'mineralwasser']),
      book: v('ein Buch', ['buch', 'bücher', 'buches']),
      coffee: v('ein Kaffee', ['kaffee', 'kaffees']),
      station: v('der Bahnhof', ['bahnhof', 'hauptbahnhof', 'bahnhofs']),
    },
    ja: {
      apple: v('りんご', ['りんご', 'リンゴ'], { reading: 'ringo' }),
      water: v('水', ['お水', '水'], { reading: 'みず · mizu', isolated: true, exclude: ['水とう', '水筒'] }),
      book: v('本', ['本'], { reading: 'ほん · hon', isolated: true }),
      coffee: v('コーヒー', ['コーヒー'], { reading: 'kōhī' }),
      station: v('駅', ['駅'], { reading: 'えき · eki', exclude: ['駅カフェ', '駅員'] }),
    },
    ko: {
      apple: v('사과', ['사과 한', '사과 두', '사과 세', '사과 하나', '사과를 먹', '사과를 사', '사과가 맛', '사과는 얼마'], { reading: 'sa-gwa' }),
      water: v('물', ['물 한', '물 좀', '물 두', '물 하나', '물을', '물이', '물은', '물도', '물 주세요'], { reading: 'mul' }),
      book: v('책', ['책을', '책이', '책은', '책도', '책 한', '책 두', '책 좀'], { reading: 'chaek' }),
      coffee: v('커피', ['커피'], { reading: 'keo-pi', exclude: ['커피숍', '커피점'] }),
      station: v('역', ['역에서', '역으로', '역까지', '역 앞', '역에', '역은', '역이', '기차역', '서울역'], { reading: 'yeok', exclude: ['지하철역'] }),
    },
  };


  const kana = [
    ['Vogais', 'あ い う え お', 'ア イ ウ エ オ', 'a i u e o'],
    ['K', 'か き く け こ', 'カ キ ク ケ コ', 'ka ki ku ke ko'],
    ['S', 'さ し す せ そ', 'サ シ ス セ ソ', 'sa shi su se so'],
    ['T', 'た ち つ て と', 'タ チ ツ テ ト', 'ta chi tsu te to'],
    ['N', 'な に ぬ ね の', 'ナ ニ ヌ ネ ノ', 'na ni nu ne no'],
    ['H', 'は ひ ふ へ ほ', 'ハ ヒ フ ヘ ホ', 'ha hi fu he ho'],
    ['M', 'ま み む め も', 'マ ミ ム メ モ', 'ma mi mu me mo'],
    ['Y', 'や ゆ よ', 'ヤ ユ ヨ', 'ya yu yo'],
    ['R', 'ら り る れ ろ', 'ラ リ ル レ ロ', 'ra ri ru re ro'],
    ['W e nasal', 'わ を ん', 'ワ ヲ ン', 'wa o n'],
    ["Dakuten · exemplos", 'が ざ だ ば', 'ガ ザ ダ バ', 'ga za da ba'],
    ['Handakuten', 'ぱ ぴ ぷ ぺ ぽ', 'パ ピ プ ペ ポ', 'pa pi pu pe po'],
    ["Combinações com ゃ, ゅ e ょ pequenos · exemplos", 'きゃ しゅ ちょ', 'キャ シュ チョ', 'kya shu cho'],
    ['Consoante longa', 'きって', 'キット', 'kitte, kitto'],
    ['Vogal longa', 'おばあさん', 'コーヒー', 'obāsan, kōhī'],
  ];
  const jamo = [
    ['Consoantes básicas', 'ㄱ ㄴ ㄷ ㄹ ㅁ ㅂ ㅅ ㅇ ㅈ ㅊ ㅋ ㅌ ㅍ ㅎ'],
    ['Consoantes duplas', 'ㄲ ㄸ ㅃ ㅆ ㅉ'],
    ['Vogais simples', 'ㅏ ㅑ ㅓ ㅕ ㅗ ㅛ ㅜ ㅠ ㅡ ㅣ'],
    ['Outras vogais', 'ㅐ ㅒ ㅔ ㅖ ㅘ ㅙ ㅚ ㅝ ㅞ ㅟ ㅢ'],
    ['Vogal à direita', 'ㅎ + ㅏ → 하'],
    ['Vogal abaixo', 'ㅇ + ㅗ → 오'],
    ['Consoante final embaixo', 'ㅎ + ㅏ + ㄴ → 한'],
    ['ㅇ mudo no início, ng no final', '아 → 앙'],
  ];

  const japaneseReadings = {
    日本: 'にほん', 日本語: 'にほんご', 日本人: 'にほんじん', 英語: 'えいご', 上: 'うえ', 下: 'した',
    中: 'なか', 時間: 'じかん', 何時: 'なんじ', 何時半: 'なんじはん', 半: 'はん', 水: 'みず', お水: 'おみず',
    一杯: 'いっぱい', 二杯: 'にはい', 何杯: 'なんばい', 何円: 'なんえん', 百円: 'ひゃくえん', 千円: 'せんえん',
    円: 'えん', 百: 'ひゃく', 千: 'せん', 右: 'みぎ', 左: 'ひだり', 駅: 'えき', 電車: 'でんしゃ',
    行き: 'いき', 行きます: 'いきます', 行く: 'いく', 出口: 'でぐち', 出ます: 'でます', 番線: 'ばんせん', 何番線: 'なんばんせん',
    今: 'いま', 今日: 'きょう', 明日: 'あした', 雨: 'あめ', 見ます: 'みます', 見る: 'みる',
    映画: 'えいが', 映画館: 'えいがかん', 新館: 'しんかん', 本: 'ほん', 名前: 'なまえ', 人: 'ひと',
    一時: 'いちじ', 二時: 'にじ', 三時: 'さんじ', 四時: 'よじ', 五時: 'ごじ', 六時: 'ろくじ',
    七時: 'しちじ', 八時: 'はちじ', 九時: 'くじ', 十時: 'じゅうじ', 午後: 'ごご', 公園: 'こうえん',
    一分: 'いっぷん', 二分: 'にふん', 三分: 'さんぷん', 四分: 'よんぷん', 五分: 'ごふん',
  };
  const readings = {
    ja: {
      'こんにちは': 'konnichiwa', 'はじめまして': 'hajimemashite', 'よろしくおねがいします': 'yoroshiku onegai shimasu',
      'わたしは': 'watashi wa', 'です': 'desu', 'ありがとうございます': 'arigatō gozaimasu', 'おはようございます': 'ohayō gozaimasu',
      'こんばんは': 'konbanwa', 'すみません': 'sumimasen', 'ですか': 'desu ka',
    },
    ko: {
      '안녕하세요': 'an-nyeong-ha-se-yo', '안녕': 'an-nyeong', '저는': 'jeo-neun', '이에요': 'i-e-yo',
      '예요': 'ye-yo', '입니다': 'im-ni-da', '감사합니다': 'gam-sa-ham-ni-da', '반갑습니다': 'ban-gap-seum-ni-da',
      '만나서 반가워요': 'man-na-seo ban-ga-wo-yo', '이름이 뭐예요?': 'i-reu-mi mwo-ye-yo?',
      '저는 민수예요.': 'jeo-neun Min-su-ye-yo', '저는 지수예요.': 'jeo-neun Ji-su-ye-yo',
    },
  };

  root.AcclivitasPedagogyData = { profiles, foundations, vocabulary, meanings, images, visualVocabulary, visualMeanings, visualNotes, kana, jamo, japaneseReadings, readings, question: q };
})(typeof window === 'object' ? window : globalThis);
