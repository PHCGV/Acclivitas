# Acclivitas — mão em tela cheia quando o tempo termina

Proposta visual de 07/11/2026, incorporada à mesma prévia das três direções de boas-vindas. Escopo: protótipo HTML e vídeos de demonstração; nenhum APK, serviço Android, permissão, banco ou regra de recompensa foi alterado.

## Sequência implementada

A tela do Acclivitas ocupa a área inteira do telefone demonstrado. A palma aberta cresce a partir do centro, sustenta o sinal de pare e então reduz para a composição final. A Liva usa o vetor de palma aberta existente, azul e sem faixa, conforme a identidade atual do projeto. Ela não acena durante esse sinal.

| Momento aproximado | O que acontece |
|---|---|
| 0–0,5 s | A palma aparece e se expande; o fundo da pausa já ocupa a tela |
| 0,5–0,77 s | Breve sustentação do sinal de pare |
| 0,77–1,45 s | A mão diminui e se assenta acima da mensagem |
| 1,05–1,45 s | Mensagem e ações aparecem, sem deslocamentos contínuos posteriores |

A mensagem final é **“Seu tempo acabou.”**, seguida de **“Você pode conquistar mais tempo fazendo uma lição de idiomas.”**. O botão **Fazer uma lição** abre diretamente a primeira atividade do idioma selecionado. Não existe etapa intermediária de escolha de fonte neste fluxo.

A regra continua explícita: cinco atividades e pelo menos quatro acertos em sessão elegível. As outras fontes de estudo continuam sendo recursos do aplicativo; não são apresentadas como escolhas obrigatórias antes dessa atividade. O texto não promete tempo ilimitado nem crédito por acertar uma única pergunta.

A mensagem aparece **automaticamente** com o fim da redução da mão; não há botão para revelá-la. Também foi retirado o subtítulo “Pausa nas redes · 00:00”. O usuário vê o título, a explicação e a ação principal. O foco por teclado em uma ação torna sua apresentação imediatamente legível, e botões ainda transparentes não recebem toques durante a entrada. Com redução local ou preferência do sistema, a composição final aparece diretamente.

**Percurso mínimo:** tempo esgotado → animação e mensagem automáticas → **um toque em Fazer uma lição** → primeira atividade. A prévia permite selecionar uma alternativa e conferir sua explicação. Não é uma sessão completa nem concede tempo por acertar essa primeira questão.

A saída **Voltar ao início do celular** é simulada e identificada como tal. A prévia não abre a rede e conserva o saldo demonstrativo esgotado. No aplicativo Android real, essa ação deve continuar abrindo HOME, como já faz o fluxo de restrição existente.

## Integração com A, B e C

A animação central é a mesma nas três direções, para permitir comparar a apresentação final sem mudar a semântica do bloqueio:

- **A — Imersão azul:** cenário azul, mão em área clara e superfície branca inferior revelando a mensagem. Mantém a continuidade com a recepção imersiva.
- **B — Pausa em primeiro plano:** fundo branco, título maior e faixa vermelha como separador. O gesto se resolve em uma composição editorial.
- **C — Retomar o caminho:** fundo neutro e mensagem agrupada num painel. Conserva o vocabulário do dashboard direto.

**Direção escolhida pelo usuário: A — Imersão azul**, a primeira à esquerda no comparativo. O painel branco agora preenche todo o espaço inferior, alcançando a base da tela; apenas os cantos superiores são arredondados. A área azul fica no topo. O preenchimento usa o espaço flexível disponível, sem altura fixa. Conferido em 320, 360 e 412 px. A duração continua como parâmetro de exploração para avaliação no aparelho.

## Como experimentar

1. Abra [a prévia interativa](../design/acclivitas/previews/welcome-motion-prototype.html).
2. Escolha A, B ou C pelas setas inferiores.
3. Clique em **Simular tempo esgotado**.
4. Observe a mão expandir, sustentar e reduzir; a mensagem aparece sem qualquer toque.
5. Clique em **Fazer uma lição**: a primeira questão aparece diretamente. Escolha uma alternativa e confira a resposta.
6. Alterne entre A/B/C mantendo o cenário de restrição e repita a animação.
7. Ative **Reduzir movimento** ou a preferência equivalente do sistema e repita.
8. Use **Ver boas-vindas** para retornar à composição inicial daquela proposta.

Links diretos locais aceitam `?variant=A&scene=restriction`, `?variant=B&scene=restriction` e `?variant=C&scene=restriction`.

**Simular lição concluída** permanece como controle externo do protótipo: não executa as cinco atividades nem verifica respostas. Se o cenário de tempo esgotado foi ativado, a demonstração exibe um bônus fictício de cinco minutos explicitamente identificado. Essa ação serve apenas para visualizar um estado posterior; não corresponde a uma concessão real de tempo.

## Materiais

- [Comparativo animado das três propostas](../design/acclivitas/previews/welcome-motion/comparativo-pausa.mp4), da esquerda para a direita A, B e C.
- [Vídeo A](../design/acclivitas/previews/welcome-motion/pausa-proposta-A.mp4), [vídeo B](../design/acclivitas/previews/welcome-motion/pausa-proposta-B.mp4) e [vídeo C](../design/acclivitas/previews/welcome-motion/pausa-proposta-C.mp4).
- [Comparativo estático](../design/acclivitas/previews/welcome-motion/comparativo-pausa.png).
- [Pacote completo atualizado](../design/acclivitas/acolhimento-animado-prototipo.zip).

Os vídeos têm 5,5 segundos e mostram boas-vindas/painel → tempo esgotado e mensagem automática → primeira atividade. Não representam a duração de uma lição, o fim real de um temporizador ou a troca entre outros aplicativos.

## Verificação

Inspeção local com Playwright e revisão visual das capturas; não foi acrescentada uma suíte permanente ao projeto Android.

Verificado nas três propostas: a mensagem aparece com a conclusão natural da animação, sem clique, foco ou avanço artificial do relógio. Conferida a ausência de botão de revelação e do subtítulo removido. Um único toque na ação principal leva à primeira atividade, que aceita seleção e conferência. Saída simulada, troca de propostas, redução local e do sistema continuam funcionando. Em 320/360 px, não há transbordamento horizontal, o alvo principal tem pelo menos 48 px e a primeira atividade cabe com sua confirmação na área do telefone.

Evidências em [verificacao-pausa.json](../design/acclivitas/previews/welcome-motion/verificacao-pausa.json) e [verificacao.json](../design/acclivitas/previews/welcome-motion/verificacao.json). Os estados intermediários e finais têm capturas na mesma pasta. Não houve erros de JavaScript nem falhas de carregamento nos percursos inspecionados.

## Integração nativa posterior

A animação deve começar somente depois de a Activity de restrição estar em primeiro plano; não se propõe uma sobreposição animada sobre a rede social. O acesso já está restrito pela regra existente, independentemente do fim do efeito visual. A Activity mantém a alternativa HOME quando o Android não permitir sua abertura, conforme o controle atual.

Usar uma chave estável por ocorrência de restrição para evitar reiniciar a expansão com atualizações de saldo, recomposição ou rotação. Reaproveitar a redução de movimento do Acclivitas. O toque, o estudo e o retorno único não podem depender de callbacks de animação. O atalho deve usar a trilha e o idioma já selecionados, sem pedir novamente informações conhecidas. Outras fontes podem continuar disponíveis em suas áreas, sem bloquear a entrada direta na lição.

Quando a restrição for por **foco** ou **teto de bônus**, a mensagem deverá usar o motivo real e não prometer liberação imediata. Este protótipo explora o cenário específico de **saldo esgotado com possibilidade de bônus**; não modifica as mensagens dos outros estados.

Ainda não testados: comportamento da Activity Android, interrupção do aplicativo social, desempenho e consumo no aparelho, rotação do Android e leitor de tela real. Nenhuma permissão nova é necessária para a proposta, mas isso deve ser conferido na implementação nativa antes de entregar um APK atualizado.

## Galeria completa e ajuste aprovado

A [galeria de interfaces](../design/acclivitas/previews/todas-as-interfaces.html) reúne 48 telas: três propostas interativas atualizadas, 27 capturas renderizadas da versão Android 0.7, 13 estudos visuais complementares e cinco conceitos futuros. Login, cadastro, recuperação, ranking e convites permanecem conceitos, sem backend ou contas implementados. As capturas atuais não foram redesenhadas artificialmente para sugerir implantação da nova proposta.

As três propostas interativas são boas-vindas A, pausa A com painel branco completo e entrada direta na primeira atividade. A galeria permite busca, filtros, ampliação, navegação e redução de movimento. Abre localmente, com fontes e imagens incluídas. O vídeo A e o comparativo animado foram regenerados após o ajuste.

[Geometria do painel](../design/acclivitas/previews/interfaces/painel-inferior.json), [verificação da galeria](../design/acclivitas/previews/interfaces/verificacao-galeria.json) e [pacote completo](../design/acclivitas/preview-completo-proposta-A.zip). O arquivo de verificação registra inspeção no navegador; não representa validação física em Android. Esta entrega não altera o APK.

## Continuação em idiomas e atividades

A proposta A agora inclui idiomas, unidade e cinco atividades demonstrativas com correções e resultado calculado. A mensagem da pausa e seu painel branco completo foram preservados. O atalho continua direto à primeira atividade. Veja [a extensão visual e seus limites](prototipo-idiomas-atividades.md). A galeria atual reúne 57 telas; as contagens de 48 descrevem a entrega anterior. O pacote completo foi atualizado.
