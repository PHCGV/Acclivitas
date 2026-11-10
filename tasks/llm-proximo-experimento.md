# Próximo experimento da LLM — critérios e instrução

Proposta registrada em 05/11/2026. Escopo: bancada local, mesmo Gemma 3 1B e CPU. Não inicia treinamento ou muda correção, APK ou saldo. Este documento não altera os pareceres humanos.

## Ponto de partida

Banco principal: 62 casos revisados e 38 pendentes. Na rodada `541ea916fc2c494e8a9bacf51f865d7f`, há 57 saídas Gemma válidas entre os casos revisados; cinco desses casos falharam no formato. Concordância: 32/57. Aceites divergentes do parecer humano: 20/40 casos comparáveis considerados não equivalentes pelo humano. Rejeições explícitas: 2/17 casos comparáveis considerados equivalentes pelo humano. Relatório parcial salvo: `5527fef54fcf4252a6725963a5581989`.

Essas medidas são de desenvolvimento, não de um teste independente. Divergir do humano não prova automaticamente erro do modelo: objetivo, referência e parecer humano também precisam ser consistentes.

## 1. Alinhar os critérios de correção

Dependências: nenhuma. Escopo: critérios documentados e lista de casos para conferência.

Proposta de rubrica:

- Equivalente: sentido essencial e objetivo explícito satisfeitos. Contração ou forma mais curta, por si só, não deve ser tratada como mudança de sentido.
- Parcial: parte do objetivo ou informação obrigatória foi atendida, mas falta uma parte necessária; a explicação precisa identificar o que falta.
- Diferente: informação essencial foi contradita ou alterada, ou a resposta não atende ao pedido.
- Incerto: falta contexto para uma conclusão sustentada.

Separar na análise **sentido**, **cumprimento do objetivo** e **sugestão de escrita**. Essa separação é inicialmente um critério de revisão; não exige mudar já o contrato JSON. Uma sugestão de forma mais completa não precisa transformar automaticamente uma resposta semanticamente equivalente em erro. Se o produto pretende exigir a forma completa, isso deve constar no objetivo.

Casos para conferência com o usuário:

- AC-002: “I'm fine, thanks.” recebeu parcial por mudar o sentido; é necessário explicitar se a preferência é de registro/forma ou se há outra exigência na atividade.
- AC-005: “I'm twenty.” recebeu parcial, com observação de que o sentido é igual. Decidir se a frase completa é requisito ou apenas sugestão de escrita.
- AC-012: objetivo pede “Expandir I am por extenso”, mas a revisão aceita “I'm happy.” pela equivalência. Definir qual tarefa o caso representa, sem mudar a intenção do usuário por inferência.
- AC-016: objetivo envolve expansão de contração sem contexto; conferir a referência e a justificativa antes de usar como exemplo pedagógico.

Aceite: rubrica compreensível com exemplos; divergências entre objetivo e parecer identificadas; decisões humanas preservadas. Caso ou objetivo alterado recebe nova versão e precisa de nova revisão. Não reclassificar automaticamente os 62 pareceres.

Verificação: leitura comparada de objetivo, referência, resposta e justificativa humana nos casos sinalizados.

## 2. Auditar as falhas e a entrada efetiva

Dependências: tarefa 1 para a classificação pedagógica; auditoria técnica pode começar antes. Escopo: análise reproduzível, sem alterar pesos.

Conferir o conteúdo efetivamente enviado ao runtime: instruções, papéis de conversa, exemplos, objetivo, referência, variantes e resposta. Conferir a adaptação do template Gemma pelo LiteRT-LM; o uso de `system_message` no SDK não permite concluir, sozinho, que um papel system incompatível chegou ao modelo. Confirmar também limites e separação entre conversas.

Analisar as seis falhas de formato como problemas técnicos, sem reparar suas saídas. Exemplos claros para investigar: AC-003 (negação), AC-004 (idade), AC-006 (tempo verbal), AC-013 (pessoa), AC-017 (currently/actually) e AC-018 (destino omitido). A explicação de vários desses casos afirma que a referência está correta, sem demonstrar que comparou a resposta do aluno; esta é uma hipótese a testar.

Aceite: cada divergência revisada recebe causa provável — critério humano/objetivo a conferir, avaliação semântica, explicação, formato ou falha de execução. Modelo nunca recebe o parecer humano do caso avaliado.

Verificação: exemplos reproduzíveis por ID/versão e configuração; auditoria de que a entrada contém a resposta correta do aluno e não contém o gabarito humano/proposto.

## 3. Criar uma instrução candidata e testar uma rodada curta

Dependências: tarefas 1–2. Escopo: um único candidato de instrução, mesmo modelo e configuração de execução.

A instrução candidata deve distinguir a resposta do aluno da referência e verificar pessoa, quantidade, negação, tempo, informações obrigatórias e forma exigida. Adicionar poucos exemplos autorais equilibrados, diferentes dos casos avaliados. Manter a saída curta no contrato atual (`parecer`, `explicacao_pt`), incluindo a diferença concreta quando houver. Não solicitar raciocínio longo ou campos de confiança. Preservar validação estrita e ausência de reparos/repetições ocultas.

Aceite: instrução e exemplos versionados, orçamento de contexto conferido e conversas independentes. Rodada curta cobre tanto paráfrases válidas quanto mudanças de sentido. Não escolher o melhor resultado entre repetições não declaradas.

Verificação: parser, snapshots e ausência de vazamento passam nos testes; execução real registra estado técnico e resultado de cada caso. Testes de software não substituem inferência real.

## 4. Comparar a rodada completa

Dependências: tarefa 3. Em paralelo, o usuário pode concluir os 38 pareceres e avaliar explicações já disponíveis.

Executar a instrução candidata nos 100 casos ativos, preservando a rodada anterior. Comparar as configurações em exatamente os mesmos casos, versões e retrato de revisões. Se o alinhamento da rubrica criar novas versões de casos, executar também a instrução original nessas versões; a rodada histórica antiga continua preservada e não serve como comparação direta de entradas diferentes.

Aceite: relatório por categoria mostra transições de resultado, denominadores, falhas e abstenções. Priorizar redução de aceites indevidos, acompanhando rejeições para impedir que o modelo simplesmente passe a recusar tudo. Classificar as explicações como adequadas/inadequadas e indicar quantas ainda não foram avaliadas. Definir os limiares antes de executar, após fechar a rubrica; não usar apenas concordância total como decisão.

Verificação: comparação no recorte comum e compatível; casos sem revisão ficam fora de qualidade; métricas de desempenho usam o mesmo computador/configuração. Mostrar limitações da amostra.

## 5. Decidir o experimento seguinte

Dependências: tarefa 4. Sem treinamento automático autorizado por este planejamento.

Se o comportamento melhorar, repetir a avaliação em novas famílias de frases revisadas que não tenham sido usadas para orientar a instrução. Os 100 casos atuais já são desenvolvimento; não renomeá-los como teste reservado. Agrupar referências e suas variantes para evitar que apareçam nos dois lados de uma separação futura. Um conjunto realmente reservado não participa dos ajustes da instrução.

Se a instrução continuar insuficiente, usar o relatório para decidir entre ajuste fino leve ou comparação com outro modelo em uma etapa nova. Ajuste fino exige dados e política consistentes, pesos em formato treinável, ambiente de treinamento e caminho de conversão/exportação validado para o runtime final. Não supor que o `.litertlm` quantizado utilizado na inferência seja o artefato de treinamento. Não há quantidade universal de exemplos que garanta qualidade; ampliar o conjunto conforme as falhas e validar em dados independentes.

A integração Android permanece posterior à validação pedagógica e aos testes em aparelho. A primeira integração proposta continua sendo feedback opcional, separado da decisão determinística de nota e bônus.

## Fundamentação consultada

- [Formatação e instruções Gemma](https://ai.google.dev/gemma/docs/core/prompt-structure): consistência de formato e papéis de conversa; conferir o tratamento feito pelo SDK.
- [Instruções e exemplos sem alterar parâmetros](https://developers.google.com/machine-learning/crash-course/llm/tuning): diferencia ajuste de instrução de treinamento.
- [Ajuste fino Gemma](https://ai.google.dev/gemma/docs/tune): dados, treinamento/avaliação e compatibilidade do formato de implantação.

As etapas acima são uma proposta específica para as evidências locais; as fontes não garantem que o Gemma 1B atingirá a qualidade desejada.

## Execução autorizada — 05/11/2026

O usuário solicitou efetuar os ajustes e confirmou: contrações e frases mais curtas equivalentes são aceitas, com sugestão de escrita quando útil, salvo exigência explícita do exercício. Critérios foram registrados na bancada e quatro casos receberam sinalização editorial após revisão; o desenvolvimento não alterou seus pareceres.

A auditoria nativa reproduziu a falha de negação e confirmou que a resposta correta do aluno chegou ao modelo, sem gabarito humano. Foram preservadas tentativas de diagnóstico: v4 falhou em formato; v5 manteve aceites semânticos indevidos na verificação curta; a configuração v6 acrescentou geração JSON por esquema. Uma configuração inicial do provedor nativo falhou tecnicamente e foi registrada, corrigida e coberta por teste. As configurações efetivamente usadas permanecem nos manifestos das rodadas, incluindo o hash da especificação e do worker.

Implementadas seleção de instrução, arquivos de auditoria, comparação pareada transacional, sinalização dos critérios pendentes, recorte adicional sem essas pendências e filtros de evolução dos casos. A rodada de 100 casos usa a mesma base, sem reclassificar registros humanos. Ver o [registro da calibração](../bench/evidence/CALIBRACAO-2026-11-05.md) para resultados, limitações e verificação.
