# Acclivitas — referência de boas-vindas em movimento

Análise e proposta em 07/11/2026. Status: exploração visual, ainda não aprovada nem integrada ao Android. Nenhuma alteração no aplicativo, regras, banco ou APK 0.7.0.

## Referência inspecionada

[Publicação de Breeje Anadkat no X](https://x.com/BreejeAnadkat/status/2119040284088787421). O arquivo público vinculado à publicação tem aproximadamente 5,1 segundos e resolução 1200 × 1080. A publicação e a URL do MP4 foram recuperadas também pelo endpoint público de incorporação do próprio X. Foram extraídos 20 quadros, a quatro quadros por segundo, e inspecionados quadros individuais em resolução original. As observações abaixo são do vídeo, não de acesso ao código ou a um aplicativo funcional do autor.

O vídeo apresenta duas telas lado a lado. Não é possível concluir que sejam do mesmo aplicativo ou que haja uma navegação entre elas:

- À esquerda, uma apresentação intitulada Baller, com fundo azul/ciano e nuvens. Objetos com aparência tridimensional — bola, avião, comida, tênis, ingresso e elementos esportivos — ocupam as bordas. Mensagem e ações de entrada têm uma área central/inferior relativamente livre.
- Nos quadros iniciais, texto e controles ganham presença; elementos periféricos mudam levemente de posição/orientação ao longo do trecho. O contraste entre um centro estável e uma periferia expressiva dá movimento sem deslocar o texto inteiro.
- À direita, um painel de hábitos tem saudação, sequência de dias, progresso por etapas e tarefas. Por volta da metade do trecho, a marcação de uma tarefa provoca realce, check, alteração de contadores e partículas locais. Isso ilustra feedback associado a uma ação, sem demonstrar a existência de persistência ou de uma regra real de recompensa.
- Há aproximação e afastamento dos enquadramentos dos telefones na montagem. Esse movimento de apresentação não deve ser tratado automaticamente como comportamento interno do aplicativo.

Não foram obtidos tempos exatos de easing, código, formato dos assets ou técnica de renderização. “3D” descreve a aparência visual dos objetos, não comprova o uso de um motor 3D em tempo real. Durações propostas abaixo são decisões autorais para o Acclivitas.

## Princípios que vale adaptar

| Observação na referência | Adaptação proposta |
|---|---|
| Fundo azul amplo e composição envolvente | Azul #2074BA como cenário inicial, mantendo branco e vermelho institucionais |
| Objetos periféricos com profundidade | Cards bilíngues, pequenos livros e elementos de estudo; sem copiar os objetos ou arquivos do autor |
| Área central mais legível | Liva e uma mensagem curta como foco; ações em posição estável |
| Entrada em camadas | Personagem, título e escolha/ação entram em uma sequência coordenada |
| Tarefa concluída gera reação próxima | Check, pequena mudança do progresso e gesto de Liva após persistir o resultado real |
| Cenário exuberante | Usar na recepção; durante questões, foco e leitura das explicações, reduzir estímulos |

A riqueza visual não precisa ocupar toda a interface. A primeira experiência pode ser imersiva; o retorno diário precisa colocar a próxima atividade ao alcance imediato.

## Relação com a identidade existente

O projeto atual já possui Bricolage Grotesque, Source Sans 3, paleta aprovada e Liva em nove gestos. A apresentação nativa usa uma Liva de 144 dp e depois mostra título, explicação e escolhas. O próximo passo seria coordenar esses elementos e ampliar a composição de entrada.

Preservar a regra atual: Liva dentro da interface permanece azul e **sem faixa**. A faixa vermelha pertence ao símbolo de marca; um detalhe vermelho de composição pode aparecer separado do personagem. Não usar verde/vermelho para recolorir a mão em acertos e erros. A informação de resultado continua em texto, símbolos e painéis semânticos.

A experiência existente de estudar sem conta continua evidente. Os botões de login Google/Apple presentes na referência não fazem parte desta proposta. Inglês e espanhol são os cursos já presentes na versão 0.7.0; a escolha de nível, recursos locais e configuração do monitor continuam sendo funções separadas.

## Três propostas concretas

[Comparativo visual](../design/acclivitas/previews/welcome-motion/comparativo.png).

### A — Imersão azul

Abertura com cenário azul, Liva central e cards de palavras nas bordas, em camadas de profundidade. Uma superfície branca inferior apresenta idioma e ação. Mensagem: “Uma pausa. Um novo começo.”

É a proposta mais próxima da energia da referência. A prévia usa os vetores existentes, sombras e transformações simples. Não entrega o acabamento tridimensional dos objetos do vídeo: esse acabamento exigiria uma etapa de direção de arte e produção de assets próprios, coerentes com a Liva.

Entrada sugerida em aproximadamente 900 ms, gesto único e duas oscilações ambientais que se encerram em cerca de dez segundos. O gesto da Liva e o texto não ficam pulsando continuamente. Ação disponível desde o início.

### B — Pausa em primeiro plano

Composição branca e tipográfica: “Pare. Respire. Aprenda.” A faixa vermelha atravessa a hierarquia como separador e a Liva indica a escolha do idioma. A mensagem, e não uma coleção de cards, organiza a tela.

É uma alternativa mais editorial e sóbria. Entrada aproximada de 700 ms, sem movimento ambiente. Boa opção para uma identidade mais adulta ou aparelhos nos quais se prefira uma composição simples.

### C — Retomar o caminho

Painel com saudação curta e Liva pequena, próxima lição em primeiro plano, revisões abaixo e saldo separado. Entrada aproximada de 500 ms. A simulação de conclusão mostra check/progresso e uma reação curta da personagem.

É a alternativa recomendada para uso recorrente. Contadores não são incrementados ao abrir a tela para criar um efeito; mostram o estado disponível. A animação acompanha mudanças reais posteriores.

**Recomendação de composição:** A no primeiro contato; C no retorno diário. B continua como alternativa de direção visual. A animação não deve criar uma espera obrigatória antes de começar a estudar.

## Sequência proposta para a primeira visita

| Instante sugerido | Acontecimento |
|---|---|
| 0 ms | Estrutura, identificação e ação já estão disponíveis para toque e acessibilidade |
| 0–250 ms | Cenário e elementos periféricos se assentam com deslocamento curto |
| 100–750 ms | Liva faz um aceno e encerra na pose estável |
| 120–700 ms | Mensagem entra por opacidade e leve deslocamento |
| 230–900 ms | Escolha e ação completam a entrada visual; o toque pode encerrar a apresentação antes |
| Até aproximadamente 10 s | Movimento periférico discreto encerra; nada exige loops permanentes |

Esses valores são parâmetros de protótipo, não medições da referência. Não encadear delays obrigatórios na navegação. Com movimento reduzido ou escala zero, apresentar imediatamente a composição final.

Na primeira experiência real, a escolha de nível e as opções de estudar/configurar controle devem permanecer acessíveis no passo seguinte. A prévia simplifica esse fluxo para avaliar somente a recepção e a transição ao painel.

## Escopo da prévia entregue

Abra [welcome-motion-prototype.html](../design/acclivitas/previews/welcome-motion-prototype.html). O arquivo usa fontes e SVGs já existentes no projeto; pode ser aberto localmente, sem servidor ou internet. Para compartilhar, mantenha a estrutura de arquivos ou use o ZIP entregue.

- Alterne A/B/C pelas setas inferiores ou pelo teclado, fora dos campos de entrada.
- A URL aceita `?variant=A`, `?variant=B` ou `?variant=C`.
- Escolha inglês/espanhol, repita a entrada, pause e reduza o movimento.
- “Começar a estudar” leva ao painel fictício; não inicia uma lição real.
- “Simular lição concluída” é um controle de demonstração fora da interface do telefone.
- Saldo, pessoa, etapas e revisões são fictícios; nenhuma escolha grava dados ou concede tempo.

[Vídeo da proposta autoral](../design/acclivitas/previews/welcome-motion/acolhimento-proposta.mp4): sete segundos, sem som, mostrando abertura A → painel de exemplo → conclusão simulada. A sequência comprime uma navegação de demonstração; não representa a duração de uma lição nem uma implementação Android.

## Verificação realizada

Inspeção automatizada local com Playwright e revisão visual das capturas. Não foi criada uma suíte permanente de testes para o protótipo descartável.

- Três composições renderizadas e sem transbordamento horizontal.
- Largura de 360 px e alvos principais de pelo menos 48 px.
- Seleção do idioma, entrada no painel, navegação por setas e pausa verificadas.
- Preferência de movimento reduzido do sistema e controle local verificados.
- Simulação de conclusão mantém saldo separado.
- Nenhum erro JavaScript ou falha de carregamento observada nos percursos inspecionados.

[Evidência resumida](../design/acclivitas/previews/welcome-motion/verificacao.json). As capturas e o vídeo são do navegador, não do aparelho Android.

## Caminho para implementação posterior

A [pesquisa técnica](pesquisa-movimento-compose.md) mapeia APIs oficiais e recursos atuais. Primeiro, integrar a entrada em camadas à apresentação, reaproveitando a redução de movimento e as chaves por evento já presentes. Depois, considerar assets com camadas separadas se a direção aprovada exigir movimento independente dos dedos, olhos ou boca. Uma rotação do SVG inteiro não equivale a animar essas partes.

A conclusão de sessão deve persistir primeiro; a reação visual apenas representa o resultado confirmado. A animação não determina acerto, bônus ou retorno à rede. Não acrescentar moedas, dias consecutivos ou ranking fictícios ao produto funcional para imitar a referência.

Antes de liberar no Android, validar: primeiro acesso e atualização, rotação, navegação rápida, retorno do segundo plano, fonte ampliada, TalkBack, preferência reduzida/escala zero, tema claro/escuro e fluidez em build release no aparelho. Evitar trabalho por quadro na composição da tela inteira e medir o comportamento nos aparelhos atendidos.

O presente trabalho entrega observação, direção e uma prévia comparável. A implementação nativa e as medições físicas continuam fora desta entrega.

## Extensão: tempo esgotado em tela cheia

A mesma prévia agora inclui a mão expandindo em sinal de pare e reduzindo para revelar a mensagem de tempo esgotado. O cenário pode ser comparado em A/B/C; veja [a sequência, os vídeos e a verificação](prototipo-pausa-tela-cheia.md). Continua sendo uma exploração visual, sem alterações no APK.
