# Da forma ao sentido — implementação no protótipo principal

Implementado em 25/11/2026 na Direção Intermediária de `previews/tres-direcoes/`. O conceito aprovado agora usa atividades e progresso reais da demonstração, com persistência da preparação por idioma.

## Experimentar

1. Abra o [protótipo principal](previews/tres-direcoes/index.html).
2. Em **Idiomas**, escolha **Japonês** ou **Coreano**, mantenha A1 e toque em **Ver trilha**.
3. Toque em **Começar escrita** ou na estação atual.
4. Explore os sinais na tela de aprendizado e toque em **Ir para a atividade**. A prática aparece em uma tela separada, seguida da recuperação. O menu **⋮ → Rever a explicação da lição** permite consultar o exemplo sem perder a resposta.
5. Ao concluir um grupo, o mapa mostra o avanço. As etapas concluídas permitem consulta e as próximas exibem o pré-requisito.
6. Depois dos fundamentos, entre nas lições. Cada lição continua oferecendo sua própria preparação antes das cinco atividades avaliadas.

Links de entrada para a apresentação:

- [Escrita japonesa](previews/tres-direcoes/index.html?direcao=middle&idioma=ja&escrita=1).
- [Escrita coreana](previews/tres-direcoes/index.html?direcao=middle&idioma=ko&escrita=1).

Os links aceitam apenas os idiomas implementados e abrem o A1. O acesso **Aprender escrita**, dentro da seleção de idioma, permite consultar essa entrada também durante outros níveis. A pessoa pode usar **Continuar lição** para passar pela preparação no fluxo de uma sessão.

## Conteúdo e progressão

| Estação | Japonês | Coreano |
|---|---|---|
| Entender a escrita | Hiragana, katakana e kanji | Hangul, jamo e bloco de sílaba |
| Conhecer os sinais | Hiragana básico em dez grupos | Vogais e consoantes, com exemplos em sílabas |
| Combinar e comparar | Katakana básico e marcas de leitura | Vogal ao lado/abaixo e papéis de ㅇ |
| Entender outra função | Kanji em palavras com leitura e significado | Consoante final e montagem em partes |
| Ler palavras | Escrita associada ao significado | Blocos associados ao significado |
| Entrar nas frases | Saudações e apresentação | Saudações e apresentação |

São **56 práticas japonesas, organizadas em 28 cartões**, e **33 coreanas, em 15 cartões**, incluindo as três escolhas de composição do bloco 한. Cada cartão apresenta um modelo e uma prática com apoio, seguidos de recuperação com o modelo recolhido. Os grupos japoneses apresentam os **46 kana básicos de cada sistema**. Os grupos coreanos apresentam as **14 consoantes e dez vogais básicas**, em pequenos conjuntos.

A apresentação de todos os sinais básicos não comprova domínio individual de cada um. As práticas atuais verificam amostras dos grupos. Consoantes duplas, outras vogais coreanas e combinações avançadas precisam de aprofundamento progressivo. O repertório de kanji continua a crescer nas lições.

## Comportamento implementado

- A estação corrente é azul e nomeada. As concluídas exibem confirmação e acesso à revisão. As futuras ficam desabilitadas, com pré-requisito explícito e guarda também no evento.
- A exploração japonesa troca forma, leitura e alvo do áudio. A coreana compara 하, 호 e 히 e indica a posição da vogal. Explorar não seleciona uma resposta nem conclui a prática.
- A resposta selecionada recebe texto/ícone além da cor. O erro explica e permite outra tentativa. Somente uma resposta correta permite continuar.
- Na entrada pelo mapa, cada grupo concluído retorna ao mapa. Na entrada por uma sessão, a preparação segue até o modelo da lição e as atividades avaliadas.
- As consultas de etapas concluídas não reabrem avaliações nem alteram o progresso. Cada cartão mantém sua exploração e seu áudio isolados dos demais.
- O som utiliza uma voz **local** do navegador no idioma correspondente, quando disponível. Na ausência dessa voz, a interface explica a indisponibilidade e mantém escrita, leitura e significado. A romanização serve de apoio e não recebe nota fonética.
- O encaixe visual responde à ação da pessoa. A configuração de movimento reduzido elimina a animação de encaixe e usa as poses estáticas da Liva.

A preparação não cria uma tentativa avaliada, sessão concluída, histórico de nota ou bônus. Depois dela, a lição conserva a contagem e as proteções já existentes de concessão única, foco e teto.

## Preservação do progresso

O currículo de escrita usa o identificador `:writing-v1`. Os registros anteriores `:progressive-v2` permanecem intactos.

A migração reaproveita somente práticas cuja pergunta, resposta, opções, tipo e composição correspondem às da versão anterior. A posição de uma opção é recalculada porque a ordem é determinística por plano. Novos grupos e novas perguntas ficam pendentes. Provas de perguntas antigas posicionadas adiante na sequência são aproveitadas quando seus pré-requisitos forem concluídos.

O armazenamento continua sendo o `createStore` validado da preparação. `localStorage` permite retomar após recarregar. Quando o navegador bloqueia esse armazenamento, a alternativa em memória mantém o fluxo durante a aba atual.

## Base pedagógica e recursos

- As tabelas de kana e o conteúdo introdutório já existentes em `content/pedagogy-data.js` foram reaproveitados. As novas práticas por grupo são autorais e versionadas no módulo de escrita.
- A [Japan Foundation, Irodori](https://www.irodori.jpf.go.jp/en/resources.html) fundamenta a associação entre escrita, palavras e significado.
- O [National Institute of Korean Language](https://m.korean.go.kr/eng_hangeul/principle/001.html) fundamenta a composição em blocos. Sua [romanização oficial](https://www.korean.go.kr/front_eng/roman/roman_01.do) orienta as leituras dos exemplos coreanos. As leituras das consoantes são apresentadas dentro dos blocos, respeitando a dependência da posição.
- A Liva, as bandeiras e a ilustração do caminho são os recursos existentes da direção aprovada.
- Os subconjuntos locais **Noto Sans CJK JP/KR**, sob OFL, cobrem os caracteres da preparação. A licença acompanha as fontes. Novos exemplos exigem regenerar a cobertura.

## Arquivos e verificação

| Arquivo | Responsabilidade |
|---|---|
| `previews/tres-direcoes/writing-learning.js` | Sequência, grupos, estados e migração |
| `previews/tres-direcoes/writing-interface.js` | Modelos visuais, prática, consulta e exploração |
| `previews/tres-direcoes/writing-learning.css` | Peças, mapa, contraste e reorganização responsiva |
| `previews/tres-direcoes/progressive-learning.js` | Integração com o armazenamento e a preparação existentes |
| `previews/tres-direcoes/app.js` | Navegação entre mapa, preparação e lição |
| `tests/writing-learning.cjs` | Sequência, cobertura básica, migração e bloqueios |
| `tests/tres-direcoes.cjs` | Fluxos pelo navegador e regressões do produto |
| `tests/writing-capturas.cjs` | Capturas da implementação e verificações de layout |
| `tests/writing-fonts.cjs` | Regeneração dos subconjuntos de fontes |

Com Playwright disponível no ambiente de autoria:

```bash
node --test design/acclivitas/tests/writing-learning.cjs design/acclivitas/tests/tres-direcoes.cjs design/acclivitas/tests/tres-direcoes-asian-data.cjs
node design/acclivitas/tests/writing-capturas.cjs
```

`NODE_PATH` pode apontar para uma instalação externa de Playwright. `ACCLIVITAS_TEST_BROWSER` seleciona o executável Chromium. As capturas e seu registro ficam em `output/escritas-implementadas/`.

Verificação desta entrega: **52 testes aprovados** na regressão de conteúdo, preparação e interface. A inspeção visual produziu **12 capturas verificadas**, incluindo temas claro/escuro, texto a 200%, 320/360 px e alvos de kana de pelo menos 44 px. O navegador foi mantido offline. O áudio foi verificado quanto à seleção do idioma e ao retorno textual quando não há voz local; a qualidade de uma voz instalada exige escuta e revisão próprias.

Para regenerar fontes, execute `node design/acclivitas/tests/writing-fonts.cjs`, com `hb-subset` e Noto Sans CJK VF instalados. Um caminho para a coleção pode ser passado como primeiro argumento.

## Limites desta entrega

A implementação está no **protótipo web principal**. O APK e seus bancos permanecem nas versões anteriores. Reconhecimento de traços, avaliação de pronúncia e agendamento de revisão dos sinais ficam para etapas próprias. O fluxo precisa de revisão linguística independente e teste de retenção com iniciantes antes de ser apresentado como curso validado.
