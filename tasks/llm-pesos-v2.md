# Experimento weights-v2 — protocolo pré-definido

Autorizado pelo usuário em 05/11/2026: seguir com o próximo experimento após discutir pesos nas falhas. Este protocolo foi definido antes da execução de resultados novos.

## Hipóteses e configurações

Preservar os cinco avaliadores de supervised-v1 na mesma coorte e divisões do novo retrato. Acrescentar quatro alternativas, sem escolher automaticamente um vencedor:

1. `logistic_hard`: class_weight balanced e peso individual 1,5 para exemplos de treinamento que a logística base errou em validação interna por famílias; peso 1 nos demais. Três divisões internas, semente 42, inteiramente contidas no treinamento de cada divisão externa. Não usar erros da avaliação externa para atribuir pesos. Registrar divisões, previsões internas e pesos num arquivo com hash.
2. `logistic_equivalent`: mesma base, peso individual 1,5 para equivalentes do treinamento e 1 para as demais classes. É uma alternativa fixa para medir a troca entre rejeições e aceites indevidos.
3. `rules_first`: quando StudyRules aceita uma resposta segundo referência/variantes cadastradas, usar equivalente; caso contrário preservar o resultado do Gemma v6. Não usar o parecer humano para montar uma lista de respostas da avaliação. Não expandir contrações ambíguas, alterar regras Android ou tratar variantes editoriais como homologadas por humanos.
4. `vote_hard`: maioria simples de StudyRules, logistic_hard e Gemma v6, mantendo abstenção sem dois votos iguais. Não ajustar pesos de votação com a avaliação externa.

Manter L2, C=1, lbfgs, balanceamento de classes, max_iter=1000, tol=1e-4, características, limites de memória/tempo e probabilidades não calibradas. Nos ajustes ponderados, calcular os pesos de classe pelas frequências não ponderadas do treinamento e fixá-los num dicionário antes dos multiplicadores individuais. Isso evita que a recomputação automática de balanced compense o peso extra por classe. Falta de classes em qualquer treinamento interno recusa o experimento sem nova divisão oculta. Os pesos não serão escolhidos usando o resultado externo; nenhuma configuração será promovida para uso no aplicativo nesta rodada.

## Dados e critérios

O usuário esclareceu no chat: “Avaliar o sentido e aceitar ‘gonna’”. Registrada uma nova versão do objetivo de AC-011 e um parecer equivalente assistido atribuído ao esclarecimento do usuário. Versão e revisão anteriores preservadas. Previsões Gemma da versão antiga ficam incompatíveis, sem serem reutilizadas para o novo objetivo.

Preparar 24 novos candidatos autorais (AC-101–AC-124), em oito famílias, cobrindo contração, negação, pessoa, quantidade, ordem, informação omitida e exigência de forma. Parecer proposto continua oculto até a primeira revisão humana. Sem revisão, ficam fora do treinamento e de métricas; não são um teste reservado, pois foram desenhados a partir dos erros observados.

Congelar base, revisões, critérios editoriais, configuração, divisões internas e externas, fontes Gemma, artefatos e hashes. Fontes nativas existentes compatíveis são reutilizadas; não há inferência oculta ou alteração do Gemma. As revisões continuam disponíveis durante o processamento.

## Avaliação e entrega

Comparar alternativas e referências no mesmo recorte da nova rodada. Não atribuir a pesos mudanças de resultado causadas apenas por mudança de coorte ou divisão entre rodadas. Relatórios CSV/JSON/HTML conservam precisão/recall/F1, coorte inteira, cobertura, abstenções, erros, votos, recursos e dados de reprodução.

Critério exploratório mantido: reduzir rejeições indevidas frente ao Gemma v6 no recorte comum, sem aumentar aceites indevidos e sem reduzir corretas/coorte. Avaliar também a troca frente à logística e votação base, sem selecionar vencedor só por acurácia. Novas famílias independentes serão necessárias para confirmar generalização.

Verificar por testes: nenhum dado externo influencia pesos internos; um resultado externo por candidato/caso; vocabulários e escalonamento ajustados somente no respectivo treino; divergências de critério preservadas; candidato pendente continua oculto; APIs, cancelamento, reinício e exportações compatíveis. Executar CPU real, conferir navegador e salvar evidências, mesmo se o resultado linguístico não melhorar.

## Execução concluída

Implementados protocolo selecionável, nove avaliadores, validação interna por famílias, pesos e artefatos auditáveis, prioridade às variantes cadastradas, relatórios, exportações e 24 novos candidatos com filtro próprio de revisão. A decisão do usuário sobre AC-011 foi registrada na versão 2 como revisão assistida, preservando o histórico.

O experimento real usou 73 casos em 39 famílias. No recorte comum de 63, pesos nas falhas passaram de 42 para 43 acertos frente à logística base; pesos nos equivalentes passaram de 42 para 40. Priorizar variantes antes do Gemma passou de 40 para 44 acertos, mantendo três aceites indevidos e reduzindo rejeições de 16 para 12. Essa alternativa atingiu o critério exploratório, sem aprovação para o aplicativo.

72 testes passaram. Reprodução real pelo navegador confirmou exatamente as 219 classes/probabilidades das três logísticas. Reinício preservou os registros, e o banco principal continua com os 24 candidatos novos sem revisão. A revisão humana desses exemplos é a próxima entrada de dados, não foi simulada no banco principal.

[Verificação e resultados](../bench/evidence/PESOS-V2-2026-11-05.md), [evidência JSON](../bench/evidence/pesos-v2-2026-11-05.json), [uso da bancada](../bench/README.md).
