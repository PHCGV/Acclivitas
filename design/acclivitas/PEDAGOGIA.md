# Ensino progressivo na prévia completa

Implementado em 24/11/2026 em `previews/tres-direcoes/`. O objetivo é ensinar antes de avaliar, nos sete cursos disponíveis. A preparação usa os fundamentos e os exemplos autorais de `feat/ios-beta` (commit `1698823cda94e132581abd3d518e00122f3dadcf`), com introduções e integração próprias desta interface.

## Pesquisa e decisões

- O [QECR, descritores pré-A1/A1](https://www.coe.int/en/web/common-european-framework-reference-languages/cefr-descriptors-search) descreve capacidades de comunicação progressivas. Um rótulo A1 não autoriza pressupor que a pessoa saiba ler outra escrita. Por isso a entrada oferece fundamentos e significado antes de respostas independentes.
- O [Irodori, Japan Foundation](https://www.irodori.jpf.go.jp/assets/data/starter/pdf/X_howto_en.pdf) articula objetivos comunicativos, vocabulário, modelos e apoio de escrita. Na prévia, hiragana, katakana e kanji são explicados, palavras recebem significado e apoio de leitura, e o aluno aprende uma apresentação em partes. Não se atribui uma leitura única a todo uso de um kanji.
- A [trilha introdutória do King Sejong Institute](https://nuri.iksi.or.kr/front/page/siteguide/learning/roadmap/main.do) distingue introdução e curso iniciante. A sequência implementada apresenta jamo, posições das letras, bloco de sílaba, palavra e frase. A composição de 한 só aparece depois da explicação da consoante final.
- O [British Council](https://learnenglish.britishcouncil.org/free-resources/vocabulary/a1-a2) associa significado, pronúncia, escrita e prática por tema. O [percurso Première classe do TV5MONDE](https://enseigner.tv5monde.com/articles-dossiers/articles/premiere-classe-avec-tv5monde-des-exercices-concus-pour-debuter-en) combina compreensão, observação, explicação, treino e reutilização. Isso orientou palavras explicadas, grupos de palavras, modelo contextual e prática com retirada do apoio.
- O [Goethe-Institut, estrutura A1](https://lernen.goethe.de/deutschonline/A1/PDF/DE/deutschonline_Ihr_Kurs_im_U%CC%88berblick.pdf), a [RAI, italiano para estrangeiros](https://www.raiscuola.rai.it/italianoperstranieri) e o [Plano Curricular do Instituto Cervantes](https://cvc.cervantes.es/ensenanza/biblioteca_ele/plan_curricular/) organizam comunicação e recursos linguísticos por objetivos. As introduções de alemão, italiano e espanhol ensinam cumprimentos e apresentações com significado explícito.
- O [guia de aprendizagem do IES/WWC](https://ies.ed.gov/ncee/wwc/PracticeGuide/1) recomenda alternar exemplos resolvidos e problemas, recuperar conteúdo e distribuir o estudo no tempo. A aplicação usa exemplos seguidos de prática guiada e recuperação sem modelo visível. Isso é uma decisão de implementação inspirada na pesquisa, sem alegar que esta interface foi validada por esses estudos.

As fontes orientam o método. Textos e exercícios de terceiros não foram copiados.

## Fluxo e regras

1. No A1, os fundamentos aparecem antes da primeira avaliação: escrita/sons, palavra e significado, expressão e frase. Cada conceito oferece exemplo explicado, uma tentativa com apoio e uma tentativa sem o modelo à vista. É possível consultar a explicação novamente.
2. Toda lição tem preparação com seu próprio modelo e explicação. A primeira lição A1 também oferece vocabulário traduzido dos diálogos. A2 reduz o apoio de leitura; B1/B2 incluem produção com informações próprias e releitura, sem correção automática dessa produção.
3. Só respostas corretas liberam o próximo passo de prática guiada. O erro explica e permite tentar novamente, sem registrar nota, sessão, conclusão de curso, saldo ou bônus. A preparação é salva por idioma, nível e etapa, com alternativa em memória quando o navegador bloqueia o armazenamento.
4. Depois da preparação, as cinco atividades mantêm suas regras anteriores. O checkpoint retoma material de etapas anteriores, sem exibir o próprio gabarito antes da avaliação. Há consulta à explicação durante as lições comuns.
5. No A1 japonês, o apoio utiliza leituras curadas e furigana quando disponíveis. Leituras ausentes não são inventadas. O áudio de preparação usa somente voz local compatível com o idioma; quando indisponível, o texto continua utilizável. Romanização é apoio de entrada, não gabarito alternativo nem avaliação de pronúncia.

## Escopo da entrega

Esta mudança é da prévia web completa. Ela não recompila o APK Android. Os exercícios e seus IDs permanecem; a preparação é uma camada anterior, com dados separados da avaliação. Não houve reautoria nem revisão linguística independente dos milhares de exercícios, teste de retenção com alunos, certificação de nível ou implantação de um novo agendador de revisão espaçada. A retirada de apoio é por etapa e nível; não é um diagnóstico automático de proficiência.

Validação: cenários de iniciante nos sete idiomas, progressão japonesa/coreana até a avaliação, erro sem penalidade, retomada da preparação, isolamento por idioma, checkpoint, escrita, pontuação e regressões das funções anteriores.
