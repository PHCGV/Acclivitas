# Inglês A1–B2 — trilha por competências, edição en-1

Estado editorial: **DRAFT_REQUIRES_PEDAGOGICAL_REVIEW** em todas as unidades. Material autoral implementado para revisão e uso formativo; a associação a níveis é uma proposta editorial. Não houve pilotagem com alunos, calibração de dificuldade, estudo de resultados ou validação externa. Concluir esta trilha não certifica proficiência A1, A2, B1 ou B2.

Consulta de fontes primárias: 6 de novembro de 2026. Geração: `python tools/generate-english-course.py`. Arquivo: `android/app/src/main/assets/course/english_a1_b2.json`. SHA-256 do corpus desta edição: `ab851643c3ad31f6efd9d68fbf2f7f5baf27a6349a344741c91cbb8285ba2660`.

## Fontes e decisões de alinhamento

O **Conselho da Europa, CEFR Companion volume, 2020**, é a referência de competências. Foram consultados o PDF oficial, o índice de escalas e os quadros de atividades/estratégias. O capítulo 2 explica a abordagem orientada à ação e o uso contextual de descritores; o capítulo 3 apresenta recepção, produção, interação e mediação. O currículo adota objetivos comunicativos e tarefas com destinatário e finalidade, em vez de considerar uma sequência de tópicos gramaticais como definição do QECR. [Companion volume 2020, §§2.2, 2.8–2.9 e capítulo 3](https://rm.coe.int/common-european-framework-of-reference-for-languages-learning-teaching/16809ea0d4).

O recurso **English Profile** foi consultado como referência metodológica pública para distinguir nível, sentido e uso. A apresentação pública do EVP diferencia sentidos e expressões e disponibiliza perspectivas britânica e americana. O texto introdutório de Cambridge esclarece que o projeto descreve repertórios, sem impor um inventário único a todo curso. Não foram importadas listas, exemplos, entradas, números de descritores nem dados do corpus EVP/EGP. As categorias gramaticais registradas nas referências são tópicos para conferência editorial, não uma afirmação de que determinada entrada foi consultada ou classificada por Cambridge. [Apresentação pública do EVP](https://englishprofile.org/?menu=english-vocabulary-profile), [Cambridge — introdução ao English Profile, pp. 2–3](https://assets.cambridge.org/97811074/93988/excerpt/9781107493988_excerpt.pdf).

A página do projeto restringe o uso comercial dos dados e o uso de sua marca para promover materiais. Esta edição não reivindica licença de dados, aprovação, endosso ou classificação lexical automática pelo English Profile. A referência metodológica não deve ser convertida em selo promocional. [English Profile — contato e licenças](https://englishprofile.org/?menu=contact-us), [condições indicadas na apresentação pública](https://englishprofile.org/?menu=english-vocabulary-profile).

Como apoio à implementação curricular, o **ECML/Conselho da Europa, CEFR Companion Volume implementation toolbox, 2023**, trata explicitamente de alinhamento entre ensino, aprendizagem e avaliação e dos quatro modos de comunicação. Esse recurso fundamenta a decisão de vincular objetivo, prática, tarefa e critérios, sem supor que uma tarefa objetiva isolada represente uma competência inteira. [ECML — apresentação oficial e módulos](https://www.ecml.at/en/ECML-Programme/Programme-2020-2023/CEFR-Companion-Volume-implementation-toolbox).

## Como localizar o descritor selecionado

Cada unidade registra fonte, edição, seção, **nome do quadro**, **página impressa**, faixa e posição do descritor-alvo. Páginas impressas são as páginas numeradas na obra; não são índices começando em zero de um visualizador. Para quadros de duas colunas de mediação/processamento, a coluna indicada é a esquerda, referente à modalidade de fala/sinais. A prática correspondente no aplicativo usa inglês oral/escrito.

Nos níveis A2, B1 e B2, o localizador seleciona o primeiro descritor do **bloco inferior da respectiva faixa**, imediatamente acima da faixa anterior. Isso exclui o bloco superior que representa A2+, B1+ ou B2+. Em quadros sem subdivisão, usa-se o primeiro descritor da faixa. Para A1, usa-se o primeiro descritor do bloco A1. Esses são localizadores editoriais de posição; não foram inventados identificadores oficiais. A subdivisão é relevante, por exemplo, no quadro de argumentação da p. 64: a linha superior B2 é mais exigente do que o bloco inferior escolhido. As características das subfaixas também são discutidas no apêndice 1. [Companion volume 2020, pp. 36–37, 64 e 173–175](https://rm.coe.int/common-european-framework-of-reference-for-languages-learning-teaching/16809ea0d4).

O descritor selecionado fornece uma referência geral para a ação da unidade. O campo `objective` e os exemplos são adaptações autorais, não traduções oficiais. A associação ainda precisa de revisão por especialista: conferir a correspondência entre a ação, o nível, as condições de realização e a tarefa aberta. As tarefas curtas de reconhecimento e prática não reproduzem todas as condições do descritor. Escalas de interação pressupõem interlocução; o aplicativo não simula uma pessoa real reagindo livremente.

## Organização e progressão

| Faixa | Unidades | Atividades verificáveis | Aplicações abertas |
|---|---:|---:|---:|
| A1 | 12 | 300 | 12 |
| A2 | 12 | 300 | 12 |
| B1 | 24 | 600 | 24 |
| B2 | 24 | 600 | 24 |
| Total | 72 | 1.800 | 72 |

Cada unidade contém quatro lições de cinco itens e um checkpoint de cinco itens. As quatro situações de prática distribuem convivência, estudo/cultura, trabalho/colaboração e viagem/serviços. A quinta situação, reservada ao checkpoint, aborda comunidade/lazer e não aparece nas lições. Cada lição mistura pelo menos dois contextos. O checkpoint é novo em relação à prática, mas seus cinco itens exploram uma mesma situação, com demandas diferentes. Não constitui uma amostra independente de cinco situações.

Os contextos variam dentro da competência: narrar, pedir esclarecimento, negociar ou sintetizar pode ser exercitado em atividades pessoais, culturais, de trabalho ou de viagem. A escolha de contexto da aplicação aberta fica com o aluno, respeitando as informações-fonte quando a tarefa apresentar um aviso ou diálogo.

Em A1/A2, as instruções são em português e os exemplos/respostas em inglês. Em B1/B2, instruções, textos e respostas estão em inglês; o campo `helpPt` oferece apoio em português e as explicações de correção permanecem em português. A ajuda é apoio à aprendizagem e seu uso não representa falha. A interpretação de qualquer evidência deve considerar o apoio utilizado.

Há cinco tipos de prática, com 360 itens de cada tipo: escolha, escuta, lacuna guiada, extração de informação e repetição oral. Em B2, a escolha inclui interpretação de relações discursivas, condições, atitude, registro e síntese. As demais respostas escritas são deliberadamente fechadas: o enunciado solicita palavras exatas da fonte. Isso permite verificação local sem fingir avaliar livremente qualquer resposta semanticamente válida.

A lacuna é uma **recuperação guiada de forma**, com expressão-alvo explicitada e banco; não mede produção espontânea. A repetição oral compara transcrição com uma frase e não avalia pronúncia, fluência ou capacidade de interação. A escuta utiliza texto autoral falado pela voz local disponível, não gravações de falantes naturais. O modo sem áudio mostra a fonte escrita e passa a praticar leitura; essa evidência não deve ser interpretada como compreensão auditiva.

O inglês busca compreensão internacional. Os metadados alternam `en-US`, `en-GB`, `en-IN`, `en-AU` e `en-CA` como solicitações de voz local e incluem usos reconhecíveis, como *neighbour*, *flat*, *lift*, *coach* e *practise*. A redação atual predomina na convenção britânica; a alternância de etiquetas de voz não significa equilíbrio entre variedades nem revisão específica por falantes dessas regiões. Uma etiqueta de locale não demonstra autenticidade sociolinguística nem garante uma voz instalada. Os textos são autorais em registro internacional e não devem ser apresentados como amostras naturais representativas de uma população.

## Avaliação e evidências

A cadeia de rastreabilidade implementada é: **fonte/edição → quadro/faixa/descritor selecionado → objetivo autoral → itens → checkpoint e aplicação → critérios → respostas e autoavaliação**. Os identificadores novos `en-a1-01` a `en-b2-24` distinguem esta edição do curso anterior. O histórico antigo não deve ser reinterpretado como conclusão desta trilha.

O checkpoint segue a regra operacional do aplicativo de quatro acertos em cinco. Isso decide avanço dentro do produto, sem atribuir nível de proficiência. O uso de uma mesma situação em cinco formas e a presença de prática guiada limitam a interpretação desse resultado. O nível de uma pessoa precisaria ser verificado com tarefas mais extensas, interlocução e julgamento apropriado de desempenho.

A aplicação é opcional e tem modelo autoral específico, instrução, destinatário/situação e quatro critérios: ação comunicativa; preservação de informações e condições; organização; formas/registro compreensíveis e ponto de revisão. O aluno salva texto ou transcrição, compara com o modelo e registra autoavaliação. Essa evidência é formativa; não há corretor automático de qualidade, nota de examinador ou bônus por julgar a própria produção.

B1 desenvolve relato conectado, experiências, explicações de planos, opiniões, problemas cotidianos, colaboração e mediação simples. B2 trabalha argumentos, concessões, prioridades, condições, hipóteses, registro, reclamações, inferências, comparação de fontes, síntese e decisões. Não é uma promessa de cobertura exaustiva dos descritores: textos de prática são curtos e controlados; tarefas abertas oferecem espaço para produção mais desenvolvida, mas dependem de realização e reflexão do aluno.

## Verificação editorial automatizada e pendências

O gerador valida distribuição 12/12/24/24, contagens, IDs únicos, tamanho das lições, diversidade de contextos, separação entre prática e checkpoint, quatro opções distintas, resposta correta entre as aceitas, referências e ajuda. Foi conferido que todas as respostas de extração são trechos das respectivas fontes. Não há texto em português nos alvos de escuta/repetição nem nos modelos em inglês. A posição da resposta é determinada por SHA-256 de unidade/caso/item: as primeiras escolhas distribuem-se entre índices 0/1/2/3 em 14/23/18/17 unidades, respectivamente. Isso evita uma posição fixa por tipo de exercício; não prova dificuldade equilibrada.

Os 120 casos de escuta B2 possuem três distratores autorais cada, com natureza coerente com a pergunta. Em A1–B1, o gerador seleciona alternativas entre respostas autorais com atenção a tipo de pergunta e forma, como pessoa/lugar/tempo. Essa seleção ainda pode produzir distratores fáceis ou desiguais e deve ser revista. A validação automatizada verifica estrutura e consistência, não eficácia de ensino.

Antes de afirmar qualidade pedagógica medida, faltam revisão profissional de adequação por faixa, controle lexical mais fino, análise de distratores, revisão de acessibilidade das tarefas, teste de vozes em aparelhos reais e pilotagem com aprendizes. A pilotagem deve registrar apoios utilizados, desempenho em tarefa nova e transferência entre contextos, além de taxas de conclusão. Nenhuma instituição foi classificada como tendo a maior taxa de sucesso com base neste trabalho.

## Mapa de unidades para revisão

Os números de página e quadro abaixo complementam os localizadores completos presentes no JSON. Cada linha usa o descritor-base e a regra de bloco/coluna descritos acima.

| ID | Objetivo da unidade | Quadro QECR 2020 | Páginas impressas |
|---|---|---|---|
| en-a1-01 | Cumprimentar e apresentar nome e papel em contatos simples. | Conversation | 73–74 |
| en-a1-02 | Perguntar e informar origem e lugar de residência com frases curtas. | Information exchange | 78–79 |
| en-a1-03 | Reconhecer objetos e informar onde estão em lugares familiares. | Information exchange | 78–79 |
| en-a1-04 | Informar ações e horários habituais com vocabulário frequente. | Sustained monologue: describing experience | 62–63 |
| en-a1-05 | Reconhecer disponibilidade e negação em perguntas cotidianas simples. | Obtaining goods and services | 77–78 |
| en-a1-06 | Pedir um item ou ajuda de forma breve e cortês. | Obtaining goods and services | 77–78 |
| en-a1-07 | Dizer de que gosto e identificar preferências expressas claramente. | Conversation | 73–74 |
| en-a1-08 | Informar capacidades e necessidades de apoio em situações conhecidas. | Information exchange | 78–79 |
| en-a1-09 | Seguir e transmitir uma instrução simples para encontrar um lugar. | Information exchange | 78–79 |
| en-a1-10 | Compreender quantidade e preço em uma troca simples. | Obtaining goods and services | 77–78 |
| en-a1-11 | Convidar e reconhecer dia e lugar de um encontro. | Conversation | 73–74 |
| en-a1-12 | Repassar um lugar ou horário explícito de um aviso curto, com apoio. | Relaying specific information | 93–95 |
| en-a2-01 | Relatar uma experiência recente curta e identificar ações no passado. | Sustained monologue: describing experience | 62–63 |
| en-a2-02 | Comparar duas opções e indicar uma razão simples para a escolha. | Informal discussion (with friends) | 74–75 |
| en-a2-03 | Informar planos e intenções com tempo e finalidade. | Sustained monologue: describing experience | 62–63 |
| en-a2-04 | Fazer um pedido cotidiano e indicar uma necessidade específica. | Obtaining goods and services | 77–78 |
| en-a2-05 | Reconhecer a ordem de ações em uma instrução curta e simples. | Goal-oriented co-operation | 76–77 |
| en-a2-06 | Reconhecer obrigação e conselho em situações cotidianas previsíveis. | Information exchange | 78–79 |
| en-a2-07 | Propor um horário e entender uma alteração simples de compromisso. | Conversation | 73–74 |
| en-a2-08 | Descrever uma reação simples e conectá-la a uma razão. | Sustained monologue: describing experience | 62–63 |
| en-a2-09 | Comparar uma situação passada com uma atual usando descrição simples. | Sustained monologue: describing experience | 62–63 |
| en-a2-10 | Compreender e produzir uma mensagem breve com uma providência clara. | Correspondence | 82–83 |
| en-a2-11 | Descrever um problema cotidiano e solicitar uma solução previsível. | Obtaining goods and services | 77–78 |
| en-a2-12 | Selecionar dados principais de um aviso familiar e repassá-los sem mudança. | Relaying specific information | 93–95 |
| en-b1-01 | Relatar um acontecimento familiar com ordem temporal, causa e desfecho. | Sustained monologue: describing experience | 62–63 |
| en-b1-02 | Distinguir contexto em andamento e acontecimento que o interrompe. | Sustained monologue: describing experience | 62–63 |
| en-b1-03 | Descrever uma experiência e distinguir duração até agora de evento concluído. | Sustained monologue: describing experience | 62–63 |
| en-b1-04 | Apresentar um plano pessoal ou coletivo e justificar escolhas práticas. | Sustained monologue: describing experience | 62–63 |
| en-b1-05 | Explicar uma consequência futura dependente de uma condição realista. | Informal discussion (with friends) | 74–75 |
| en-b1-06 | Sugerir opções para um problema familiar e explicar uma vantagem de cada uma. | Informal discussion (with friends) | 74–75 |
| en-b1-07 | Explicar uma preferência levando em conta vantagens e limitações familiares. | Informal discussion (with friends) | 74–75 |
| en-b1-08 | Explicar um problema de serviço, fornecer detalhes e pedir uma providência possível. | Obtaining goods and services | 77–78 |
| en-b1-09 | Identificar etapas e condições necessárias para realizar uma tarefa familiar. | Reading for information and argument | 56–57 |
| en-b1-10 | Transmitir o conteúdo principal de uma mensagem, identificando quem a enviou. | Relaying specific information | 93–95 |
| en-b1-11 | Identificar uma informação ambígua e formular uma pergunta para esclarecê-la. | Asking for clarification | 89 |
| en-b1-12 | Distinguir uma hipótese plausível de um fato confirmado em contexto familiar. | Informal discussion (with friends) | 74–75 |
| en-b1-13 | Expressar uma opinião familiar e apoiá-la com razões e um exemplo. | Informal discussion (with friends) | 74–75 |
| en-b1-14 | Descrever uma obra ou atividade cultural e justificar uma recomendação simples. | Creative writing | 66–67 |
| en-b1-15 | Relatar uma história curta, conectar eventos e explicar uma reação pessoal. | Sustained monologue: describing experience | 62–63 |
| en-b1-16 | Aceitar ou recusar parcialmente um convite e propor uma alternativa viável. | Conversation | 73–74 |
| en-b1-17 | Identificar necessidades de uma tarefa conjunta, atribuir papéis e confirmar um próximo passo. | Goal-oriented co-operation | 76–77 |
| en-b1-18 | Produzir um relato factual curto distinguindo o que foi feito e o que falta fazer. | Overall written production | 66 |
| en-b1-19 | Reconhecer um problema causado e propor uma reparação adequada. | Conversation | 73–74 |
| en-b1-20 | Descrever diferenças entre experiências culturais reconhecendo variação entre pessoas. | Sustained monologue: describing experience | 62–63 |
| en-b1-21 | Repassar pontos relevantes de uma instrução familiar em linguagem acessível. | Relaying specific information | 93–95 |
| en-b1-22 | Selecionar os pontos principais de uma conversa curta e distinguir opiniões individuais. | Processing text | 98–101 |
| en-b1-23 | Fazer uma apresentação breve com objetivo, pontos principais e conclusão. | Addressing audiences | 65–66 |
| en-b1-24 | Combinar informações familiares de fontes curtas para propor um plano explicável. | Goal-oriented co-operation | 76–77 |
| en-b2-01 | Desenvolver uma proposta clara, relacionar razões a consequências e usar exemplos pertinentes. | Sustained monologue: putting a case (e.g. in a debate) | 64–65 |
| en-b2-02 | Integrar uma objeção relevante e explicar por que uma posição ainda é defensável. | Sustained monologue: putting a case (e.g. in a debate) | 64–65 |
| en-b2-03 | Comparar opções segundo critérios distintos e justificar um compromisso adequado ao objetivo. | Informal discussion (with friends) | 74–75 |
| en-b2-04 | Demonstrar flexibilidade em uma negociação sem omitir uma condição essencial. | Obtaining goods and services | 77–78 |
| en-b2-05 | Desenvolver uma hipótese presente ou futura e explicar consequências plausíveis sem tratá-las como realidade. | Informal discussion (with friends) | 74–75 |
| en-b2-06 | Explicar um resultado passado imaginando uma condição diferente, sem alterar o relato do que ocorreu. | Sustained monologue: describing experience | 62–63 |
| en-b2-07 | Distinguir fato, interpretação e previsão usando linguagem que represente o grau de certeza. | Sustained monologue: putting a case (e.g. in a debate) | 64–65 |
| en-b2-08 | Reformular uma mensagem preservando o pedido e ajustando cortesia e grau de formalidade. | Sociolinguistic appropriateness | 136–137 |
| en-b2-09 | Reconhecer um problema, distinguir providência disponível de informação pendente e propor uma solução clara. | Obtaining goods and services | 77–78 |
| en-b2-10 | Interpretar posição e reserva do falante apoiando a leitura em pistas linguísticas e contexto. | Reading for information and argument | 56–57 |
| en-b2-11 | Relacionar requisitos, exceções e prazos em um texto prático mais longo. | Reading for information and argument | 56–57 |
| en-b2-12 | Distinguir escopo e propósito de duas fontes antes de tratá-las como concordantes ou contraditórias. | Processing text | 98–101 |
| en-b2-13 | Integrar argumentos de duas pessoas, preservar divergências e identificar um ponto comum real. | Processing text | 98–101 |
| en-b2-14 | Retomar pontos, convidar contribuições e formular uma pergunta que ajude um grupo a decidir. | Goal-oriented co-operation | 76–77 |
| en-b2-15 | Relacionar uma nova ideia a uma contribuição anterior, preservando sua intenção e acrescentando uma consequência. | Goal-oriented co-operation | 76–77 |
| en-b2-16 | Apresentar etapas, razões, exceções e verificações de um procedimento em linguagem clara. | Information exchange | 78–79 |
| en-b2-17 | Analisar uma escolha de uma obra cultural e explicar seu efeito, apoiando a opinião em detalhes. | Creative writing | 66–67 |
| en-b2-18 | Comparar práticas e interpretações reconhecendo diversidade interna e limites da própria experiência. | Informal discussion (with friends) | 74–75 |
| en-b2-19 | Reformular informação especializada familiar em linguagem acessível sem alterar condições relevantes. | Relaying specific information | 93–95 |
| en-b2-20 | Estruturar uma proposta para um destinatário específico com objetivo, justificativa, condições e próximo passo. | Overall written production | 66 |
| en-b2-21 | Relacionar um aspecto revisável ao efeito no destinatário e propor uma melhoria respeitosa. | Goal-oriented co-operation | 76–77 |
| en-b2-22 | Antecipar dificuldades plausíveis, propor respostas proporcionais e manter visíveis as condições do plano. | Goal-oriented co-operation | 76–77 |
| en-b2-23 | Organizar uma apresentação desenvolvida e responder a uma objeção com justificativa e limite claros. | Addressing audiences | 65–66 |
| en-b2-24 | Sintetizar informações e posições, avaliar condições e propor um próximo passo que respeite incertezas e responsabilidades. | Processing text | 98–101 |
