# Experiência, ensino e livros · decisões aplicáveis

02/12/2026. Complemento do [plano](plan.md) e da [execução em sete idiomas](execucao-sete-idiomas.md). Consulta dirigida aos EPUBs fornecidos pelo usuário: sumários e trechos dos capítulos listados, sem alegação de leitura integral ou revisão sistemática. Caminhos, hashes e entradas internas estão no [manifesto de fontes da rodada](</home/city/OpenBot/Agents/agent-34235e3b-10d3-4f6c-be6e-95aebfad35b8/planejamento-sete-idiomas-2026-12-02/FONTES-LIVROS.json>); os EPUBs e seus textos integrais não entram no pacote de entrega.

As aplicações abaixo são propostas da equipe para o Acclivitas. Os livros orientam hipóteses; não comprovam melhora de aprendizagem no aplicativo.

## Da fonte ao comportamento verificável

| Livro e localização consultada | Ideia em paráfrase | Aplicação proposta | Verificação |
| --- | --- | --- | --- |
| Don Norman, *The Design of Everyday Things*, edição revista de 2013, capítulos 1–2; `text/part0007.html` e `text/part0008.html` | As ações disponíveis e os resultados precisam ser compreensíveis; dificuldades de interação podem ser atribuídas indevidamente à própria pessoa. | Exibir ação, contexto e requisitos antes da resposta; entrada identificável para ajuda; retorno explica o que ocorreu e o próximo passo. | Pedir que o participante explique o pedido; observar descoberta espontânea da ajuda, sem o moderador indicar onde tocar. |
| Jon Yablonski, *Laws of UX*, 2ª edição, 2024, capítulos 2 e 4; `OEBPS/ch02.html` e `OEBPS/ch04.html` | Tamanho/distância dos alvos afetam seleção; muitas escolhas ou escolhas complexas podem dificultar decisões; simplificação excessiva também prejudica entendimento. | Controles com alvos adequados, espaçamento e rótulo; apoio em etapas; requisitos essenciais continuam visíveis. | Teclado, toque, 320 px, texto 200%, conteúdo longo e ausência de sobreposição; verificar entendimento, não apenas rapidez. |
| Stephen Wendel, *Designing for Behavior Change*, 2ª edição, 2020, capítulos 2 e 4; `OEBPS/ch02.xhtml` e `OEBPS/ch04.xhtml` | O caminho até agir pode falhar por diferentes condições; contexto e capacidade importam; objetivos e autonomia do usuário orientam uma intervenção ética. | Motivo voluntário, ajuda escolhida, pausa e retomada; não chamar silêncio de desmotivação nem usar culpa para induzir resposta. | Registrar causa declarada separadamente de eventos; recusar motivo e fechar ajuda não impede estudo; nenhuma intervenção por cronômetro. |
| Julie Dirksen, *Design for How People Learn*, edição de 2011, capítulos 1 e 7; `OEBPS/html/ch01.html` e `OEBPS/html/ch07.html` | Dificuldades podem envolver conhecimento, habilidade, motivação e ambiente; desenvolver habilidade exige oportunidades de prática e feedback. | Ligar cada causa a apoio pertinente; exemplo trabalhado, retirada gradual do apoio e aplicação em outra tarefa. | Comparar resposta inicial, apoio usado, aplicação nova e retorno em sete dias; reapresentar informação não é resultado final suficiente. |

Não derivar “máximo de sete opções” de Miller, limite universal de segundos, agenda ótima ou promessa de eficácia desses capítulos. Não reduzir dificuldade linguística só para acelerar cliques. O alvo mínimo Android de 48 dp vem do contrato existente do projeto; não é uma medida extraída de Fitts neste trabalho.

## Fluxo comum do primeiro lote

1. **Compreender o objetivo:** situação breve, ação pedida e requisitos que mudam a resposta na área azul. Compreensão não exige descobrir gestos ou abrir ⋮.
2. **Aprender:** significado, uso, contraste e exemplo explicado; apresentação e atividade continuam separadas por conceito.
3. **Praticar:** tarefa com apoio apropriado ao estágio. O painel “Pergunta e explicação”, o deslize e o acesso pela Liva permanecem.
4. **Pedir ajuda:** ação textual “Preciso de ajuda” identificável no fluxo, sem substituir “Consultar palavra”, que continua primeiro na área branca. Demonstrar a posição em uma prévia antes de replicar; não acrescentar faixa decorativa.
5. **Escolher apoio:** mostrar primeiro o apoio pertinente; motivo opcional e dispensável. Esclarecer o pedido → localizar informação → demonstrar operação/exemplo paralelo → solução identificada, conforme a dificuldade.
6. **Voltar à tentativa:** preservar texto, seleção, posição e foco. Ajuda não confirma, envia ou cria outra tentativa automaticamente.
7. **Receber feedback:** explicar a pista relevante e permitir prática de recuperação em outra tarefa. Submissão final de sessão avaliada continua final.
8. **Aplicar e rever:** nova situação com condição de apoio explícita; resultado descreve evidência real; retorno posterior usa outra forma apropriada.

Na aplicação que mede independência, apoio específico antes do envio torna a tentativa assistida. A pessoa continua podendo aprender; outra tarefa elegível verifica independência. Não contar esconder novamente a solução como remoção da exposição anterior.

## Dificuldade → resposta do sistema

Categorias são rótulos candidatos, a validar nas sessões; não diagnósticos psicológicos.

| Motivo declarado | Apoio inicial | O que observar depois | Incrementos |
| --- | --- | --- | --- |
| Não entendi o que fazer | Reformulação em português com ação e requisito, sem resposta pronta | Explica o pedido e resolve tarefa equivalente | P04/P08/P09 |
| Não entendi uma palavra/expressão | Tradução contextual revisada; ausência explícita quando faltar | Uso da expressão em contexto novo | P04/P07/P12 |
| Não sei aplicar a regra | Demonstração dos passos e exemplo paralelo | Aplica operação a combinação diferente | P07/P18/P19 |
| Não me lembro | Recuperação breve com pista opcional e revisão posterior | Apoio necessário agora e retorno em sete dias | P07/P15 |
| Sei parte, mas não consigo escrever | Modelo parcial da construção e prática curta | Produção com apoio reduzido em outro item | P11/P12 |
| Não consegui usar a tela/teclado | Caminho alternativo e retomada; registrar falha técnica | Consegue concluir a ação sem perder resposta | P08/P26 |
| Quero pausar / prefiro não informar / outro | Ajuda disponível, saída e retomada sem exigir justificativa | Continuidade escolhida pelo usuário | P09/P24 |

Uma causa pode coexistir com outra; escolher categoria não deve alterar nota ou declarar habilidade ausente. “Receio de errar” só é registrado quando relatado, nunca inferido de latência.

## Estados e mensagens

| Estado | Mensagem candidata e ação |
| --- | --- |
| Sem tradução revisada | “Ainda não há tradução para este trecho.” Voltar sem perder resposta; não gerar tradução improvisada. |
| Ajuda aberta | Informar “Resposta salva” somente após confirmação de gravação; caso contrário, dizer que a resposta permanece na aba. Fechar e retomar com foco no controle de origem. |
| Solução exibida | “Você viu uma solução para esta questão. Vamos praticar em outra situação.” Registrar assistência. |
| Resposta fora da rubrica verificável | Explicar limite da avaliação; oferecer prática/reflexão identificada, sem atribuir automaticamente erro linguístico. |
| Falha técnica | Informar recurso indisponível e caminho alternativo; não diminuir competência linguística. |
| Sem evidência suficiente | “Ainda não avaliado nesta habilidade.” Não mostrar zero de domínio ou competência oral derivada de leitura. |
| Retorno ausente | Não há medida tardia daquela pessoa; manter ausência no relatório, sem converter em erro. |

Textos são candidatos editoriais, não alteração já aplicada. Evitar “você deveria saber”, comparações públicas, punição por ajuda e promessas de domínio. Adolescentes e adultos compartilham controles, mas os cenários devem funcionar para ambos; não exigir experiência de emprego, consumo ou redes sociais para compreender a situação.

## Verificação de experiência por superfície

HTML: claro/escuro, 320 px, texto 200%, teclado/foco, movimento reduzido, Liva 2D/3D, offline e resposta longa. Rolar a tela não deve abrir ajuda acidentalmente; selecionar palavra e abrir ajuda não devem disputar o mesmo gesto. Verificar entrada textual além do deslize e da personagem.

KMP/Android: repetir os contratos com persistência real em base isolada, teclado aberto, retomada e encerramento do processo. Compilar ambos APKs não encerra TalkBack, toque ou desempenho em aparelho. iOS: composição, seleção, VoiceOver e ciclo de vida exigem aceites próprios; HTML não os valida.

Pesquisa: observar sem ensinar a usar a interface antes da tarefa; perguntar “O que esta questão pede?” e “O que aconteceu aqui?”. Separar problemas de interface, conteúdo, prática e avaliação. Recrutar e analisar os dois grupos etários e cada idioma; adaptar participação/assentimento e procedimentos de responsável à pesquisa proposta, sem coletar idade exata ou identificadores desnecessários no aplicativo.

## Auditoria dedicada incorporada

A [auditoria UX de 02/12](</home/city/OpenBot/Shared/Acclivitas/repasses/ux/2026-12-02-auditoria-inicial/REPASSE.md>) aprofundou seletivamente os livros e produziu 21 achados. [Disposição no plano](ajustes-ux.md). Mantém-se a distinção entre leitura seletiva e integral e entre princípio de livro, evidência estática e resultado com pessoas.

## Referências visuais adicionais solicitadas

O usuário acrescentou as duas coleções Dribbble de aprendizagem de idiomas. [Fontes, observações e aceites](referencias-interface.md). São inspiração visual junto aos livros, sem alterar a direção azul/branco nem constituir evidência de eficácia.
