# Acclivitas — direção Intermediária

A Intermediária é a base visual para evoluir o Acclivitas. Ela mantém a ideia de **Pausa que vira prática** e a traduz em um fluxo curto que ajuda a encontrar a próxima atividade, estudar, entender o resultado e saber quanto tempo foi conquistado. É possível percorrer esse fluxo no protótipo e comparar as propostas no painel. [Protótipo navegável](previews/tres-direcoes/index.html?direcao=middle) · [Painel das três direções](previews/tres-direcoes/comparacao.html)

## Visões projetadas

| Direção | O que explorou | Decisão |
| --- | --- | --- |
| **Conservadora** | Navegação familiar, cartões claros e indicadores discretos. | A barra com Hoje, Idiomas, Baralhos e Perfil é uma referência de previsibilidade. |
| **Intermediária** | Uma ação principal por etapa, próxima lição em um cartão azul, informações secundárias agrupadas e gestos da Liva vinculados aos estados de estudo. | Base para as novas telas. O saldo fica acessível e o cartão de aprendizagem abre a tela Hoje. |
| **Extremista** | Tipografia maior, composição de alto contraste e acesso direto a Redes na barra de navegação. | A escala mais expressiva ajudou a testar os limites de destaque. Redes continua acessível pelo cartão de saldo na direção adotada. |

O teste comparou as mesmas situações em todas as propostas. Na Intermediária, a primeira vista passou de 44 para 23 palavras em Hoje, de 55 para 22 na escolha da sessão, de 40 para 15 no resultado e de 69 para 28 no controle de redes. A medição usa capturas em largura de 390 e inclui rótulos, números e navegação visíveis antes da primeira rolagem. A facilidade de uso ainda depende de avaliação com pessoas. [Capturas e método](previews/tres-direcoes/comparacao.html#copy-title)

## Inspirações e aplicação

| Referência | Aplicação no Acclivitas |
| --- | --- |
| **Daily Word Cards**, de Marina Minchukova | O cartão concentra a atenção em uma tarefa. A questão destaca o enunciado, com ajuda e explicação abertas sob demanda. [Referência](https://dribbble.com/shots/27026338-Language-Learning-App-Daily-Word-Cards-UI) |
| **Edlino**, de Asiq M. para Netro Systems | Lições agrupadas por etapas e progresso visível orientaram a trilha recolhível e os cartões por idioma. [Referência](https://dribbble.com/shots/26442643-Edlino-Language-Learning-Mobile-App-UI-UX) |
| **Lumen**, de sleek.design | A hierarquia tipográfica e o uso de cor por função inspiraram a comparação entre as propostas. O tratamento mais enfático aparece na Extremista, e a Intermediária usa o destaque no próximo passo e no resultado. [Referência](https://dribbble.com/shots/27657662-Lumen-E-Learning-App-UI) |
| **Language Learning Mobile App**, da Ronas IT | A barra de etapas e as transições entre atividades orientaram a marcação do progresso da sessão. A Liva reage a eventos específicos com gestos curtos. [Referência](https://dribbble.com/shots/25025802-Language-Learning-Mobile-App-animation) |
| **Trilha do Duolingo** | A proposta de indicar o próximo passo orientou o atalho para continuar a lição. O Acclivitas organiza a trilha em unidades recolhíveis. [Referência](https://blog.duolingo.com/new-duolingo-home-screen-design/) |
| **Player do Pimsleur** | O agrupamento dos controles de áudio orientou a escuta e a fala. O Acclivitas permite conferir a transcrição e oferece uma alternativa escrita. [Referência](https://www.pimsleur.com/pimsleur-app/) |
| **Language Learning Mobile iOS App**, da Purrweb | O cartão em primeiro plano orientou o flashcard, com revelação explícita do verso antes da autoavaliação. [Referência](https://dribbble.com/shots/23214544-Language-Learning-Mobile-iOS-App) |

## Sistema visual adotado

- **Hierarquia.** Hoje destaca a próxima lição e agrupa revisão, meta e saldo. O controle de redes tem uma área própria. O resultado separa desempenho, tempo conquistado e consulta às respostas.
- **Tipografia e cor.** Bricolage Grotesque é usada nos títulos e nos números em destaque. Source Sans 3 é usada em textos e rótulos. O azul identifica a marca e as ações primárias. Verde, coral e dourado acompanham, respectivamente, acerto, revisão e tempo conquistado. Texto e símbolos acompanham os estados nos temas claro e escuro.
- **Liva.** A mão interna tem superfície contínua e aparece sem faixa. Joinha indica acerto e o indicador convida a rever. A orientação esquerda ou direita escolhida no perfil também vale nos gestos. Pose, cor e acessório personalizam o avatar. O movimento reduzido preserva as poses estáticas e as mensagens. [Gestos e animações](motion/README.md)
- **Progresso e reconhecimento.** As bandeiras acompanham os nomes dos idiomas. O perfil mostra unidades concluídas por idioma e nível, com as duas trilhas de inglês separadas. Uma unidade conta após a aprovação no checkpoint, no modo ativo. A seleção de redes mostra ícones lidos no Android e usa a inicial como alternativa.
- **Validação.** O Android usa Compose, com testes de interface e migração local. A prévia funciona offline com dados simulados para permissões e aplicativos instalados. A conferência no navegador incluiu texto a 200%, modo escuro e movimento reduzido. A verificação de ícones, gestos e leitura de tela em aparelho físico segue pendente.

A [proposta original de identidade](DESIGN.md) registra a origem da marca, da faixa e da personagem. Este documento registra a direção adotada para as telas.
