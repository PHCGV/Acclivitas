# Movimento de boas-vindas no Acclivitas — viabilidade em Compose

Pesquisa em 07/11/2026. Escopo: fontes oficiais Android/Compose e inspeção do código da versão atual 0.7.0. Este documento não analisa os quadros do vídeo de referência e não altera o APK; as sugestões abaixo são de implementação futura, não funcionalidades entregues.

## O que já existe no projeto

- `app/src/main/java/br/com/pausa/ui/AcclivitasTheme.kt:67`: `LocalReducedMotion` centraliza a preferência. O tema combina a opção local com a escala global de animação igual a zero e observa alterações dessa configuração em tempo de execução.
- No mesmo arquivo, `LivaExpression` define nove gestos contextuais de 360–620 ms, além de uma pose de identidade estática. `Liva` usa `Animatable`, `LaunchedEffect(eventKey, …)` e `rememberSaveable(eventKey)` para executar um gesto por evento e preservar o estado. Na redução de movimento, vai diretamente ao estado final.
- `app/src/main/java/br/com/pausa/ui/ProfileScreens.kt:23`: a apresentação já possui Liva acenando em 144 dp, título, explicação, seleção de idioma/nível e entrada no estudo ou configuração do controle. Esses blocos não têm uma entrada visual conjunta.
- `app/src/main/java/br/com/pausa/ui/PausaApp.kt`: o painel usa uma Liva contextual no cartão da próxima lição. A expressão considera acessibilidade, conexão, controle e foco. A animação decorativa não deve substituir essa informação real.

Esses achados são observações do repositório, não inferências sobre a referência externa.

## Entradas coordenadas

`AnimatedVisibility` atende aparição/desaparição de blocos e permite combinar fade e deslocamento. Os filhos podem ter entradas próprias com `animateEnterExit`. Se houver animações de saída relacionadas, devem participar da mesma transição para que a remoção do conteúdo aguarde sua conclusão; animações externas independentes não são acompanhadas automaticamente. [Documentação oficial de composables e modificadores](https://developer.android.com/develop/ui/compose/animation/composables-modifiers).

`updateTransition` permite que um estado conduza múltiplas propriedades, útil para sincronizar escala, posição e opacidade da composição principal. `Animatable` com corrotinas atende encadeamentos, e `spring`, `tween` ou `keyframes` permitem ajustar curvas e duração. A documentação alerta que `LaunchedEffect` dentro de itens de listas pode executar novamente quando o item volta à composição; o estado de reprodução deve ficar acima da lista. [Guia oficial de animações](https://developer.android.com/develop/ui/compose/animation/quick-guide).

**Aplicação sugerida:** uma entrada por visita elegível, com hierarquia Liva → mensagem → próxima ação. Manter a chave da apresentação separada do relógio/saldo que atualiza frequentemente. Não atrelar disponibilidade dos botões ou concessão de bônus ao fim de uma animação.

## Desempenho

Compose pode executar composição, layout e desenho em momentos diferentes; adiar leituras de estados que variam a cada quadro permite evitar trabalho nas fases anteriores. Preferir mudanças de transformação/opacidade quando não é necessário reorganizar o layout. [Fases e desempenho](https://developer.android.com/develop/ui/compose/performance/phases).

**Oportunidade observada no código:** a Liva usa `graphicsLayer`, mas lê `progress.value` e calcula `wave` antes desse bloco. Uma evolução deve avaliar mover essa leitura e o cálculo para o bloco de transformação, reduzindo recomposições por quadro. Não foi feito perfil de desempenho nem se afirma que exista travamento atualmente.

Deslocar um card por transformação não deve mover sua área final de interação durante a tarefa. Evitar decorar o painel inteiro com efeitos simultâneos, superfícies grandes com blur e loops permanentes. Essas escolhas são recomendações de projeto, a validar no aparelho.

## Redução de movimento e escala

`MotionDurationScale` representa o multiplicador temporal do movimento no Compose: 1 corresponde à duração normal e 0 conclui o movimento no próximo callback de quadro. A API também permite fornecer um fator no contexto de testes. A coordenação futura deve funcionar com escala normal, zero e valores mais lentos, sem usar um atraso fixo como condição de acesso ao conteúdo. [Referência oficial](https://developer.android.com/reference/kotlin/androidx/compose/ui/MotionDurationScale).

`ValueAnimator.areAnimatorsEnabled()` oferece uma consulta global, incluindo situações em que o sistema desabilita animações. É uma opção para revisar a cobertura da experiência estática; não é necessário trocar a arquitetura existente por uma implementação baseada em ValueAnimator. [Referência oficial](https://developer.android.com/reference/android/animation/ValueAnimator#areAnimatorsEnabled()).

**Aplicação sugerida:** reaproveitar `LocalReducedMotion`; com redução ativa, mostrar imediatamente os estados finais e conservar as mesmas ações, rótulos e explicações. Na versão animada, o toque em Continuar deve interromper/encerrar a apresentação sem espera. Suspender efeitos quando a tela deixa de estar visível. Fala e escuta não devem competir com sons decorativos.

## Recorte recomendado para uma implementação posterior

1. Prototipar uma composição de boas-vindas e uma variação curta de retorno ao painel usando os vetores existentes e a paleta aprovada.
2. Aplicar a entrada coordenada à apresentação e ao bloco da próxima lição; manter questões e restrição visualmente mais calmas.
3. Testar navegação rápida, rotação, retorno do segundo plano, redução local, escala do sistema zero/mais lenta e leitura com fonte ampliada.
4. Medir fluidez em build release no aparelho e conferir que saldo, lições e retorno à rede permanecem corretos.

Um eventual tempo de entrada e suas amplitudes são parâmetros autorais a prototipar. Não são medições do vídeo nem valores recomendados oficialmente pelo Android. Para transformações simples, os recursos nativos atuais são um primeiro caminho viável; a necessidade de um motor adicional só deve ser discutida se a direção aprovada exigir animação vetorial ou deformação mais complexa.
