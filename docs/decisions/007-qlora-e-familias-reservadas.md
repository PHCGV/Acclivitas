# ADR-007: QLoRA local e teste por famílias reservadas

Status: implementação da bancada concluída; validação linguística pendente. Data: 06/11/2026. Complementa ADR-004 e ADR-005.

A meta solicitada pertence ao Gemma ajustado isolado: pelo menos 80% de acertos em famílias que não entraram no treinamento. As avaliações anteriores orientaram o desenvolvimento e não podem ser reutilizadas como teste independente. Por isso mantemos os 124 casos anteriores no desenvolvimento e acrescentamos 100 famílias autorais, com três contrastes candidatos por família: 20 famílias para treino, 20 para validação e 60 reservadas para teste.

Uma campanha fixa preserva as partições. A conexão entre grupos, textos completos normalizados, templates e ancestrais impede congelar uma família em mais de uma partição. A validação e o teste também ficam fora de novos treinamentos dos classificadores clássicos. O teste não aparece nos lotes comuns. As classes propostas são sugestões editoriais; apenas o parecer humano e uma explicação específica aprovada tornam o caso elegível. Uma nova versão começa com sugestões e alvos antigos ocultos até a primeira revisão.

O runtime QLoRA fica em ambiente virtual separado. Usa os pesos oficiais `google/gemma-3-1b-it`, fixados por revisão e hashes; o arquivo LiteRT existente continua exclusivamente para inferência da bancada anterior. O processo web não importa PyTorch. Reutilizamos o runner e a exclusão mútua SQLite, mantendo revisão humana independente do processamento.

As configurações A e B são fixas, sem busca automática: NF4 com dupla quantização, LoRA em q/k/v/o, rank8/alpha16 ou rank4/alpha8, dropout 0,1 e até três épocas. Somente a conclusão JSON recebe perda. Entradas longas causam diagnóstico, sem truncagem. A parada por dois checkpoints sem melhora elegível evita continuar indefinidamente. Perdas de treino/validação e previsões da validação são registradas separadamente.

Após completar A e B no mesmo retrato, o checkpoint elegível é ordenado por acurácia, macro F1, época mais antiga e candidato. Sua avaliação de validação precisa passar pelas proteções e pela revisão humana das explicações. A seleção grava um relatório imutável e seu hash. Só esse artefato pode abrir o teste selado; a abertura fixa o gabarito e bloqueia novas alterações e treinamentos na campanha. Uma retomada explícita conserva a mesma execução e as saídas anteriores, sem trocar artefato ou coorte.

Os critérios usam toda a coorte: acurácia ≥80%, falso aceite ≤5% entre não equivalentes, recall ≥70% por classe, JSON válido ≥99% e explicações adequadas ≥90% entre respostas corretas/válidas, com todas as explicações válidas conferidas. Bootstrap por famílias fornece intervalos de 95%, com 2.000 reamostragens e semente 42. Os limites são aplicados às estimativas pontuais. Falhas, ausências e abstenções permanecem nos denominadores; uma coorte sem previsões não recebe estimativa de qualidade.

Regras JVM e composição regras→QLoRA são comparadores secundários. A rejeição de StudyRules significa ausência de correspondência. A composição produz justificativa técnica própria. Não substitui a meta do modelo isolado nem recebe explicação pedagógica incompatível com a decisão.

Pré-verificação exige 6 GiB de RAM disponível e 5 GiB de VRAM livre. O watchdog observa RSS, memória do processo reportada pelo driver e reserva PyTorch, com teto de 6 GiB/5,5 GiB e uma hora por tentativa. Checkpoints completos têm hashes; retomadas conservam resultados, registram tentativas e recusam mudanças de base, código ou dependências. Não há queda silenciosa para CPU ou nuvem.

A alternativa de iniciar imediatamente com as sugestões como gabarito foi descartada: mediria a concordância com o autor dos candidatos. O treino também não depende de completar o teste reservado; este só precisa estar revisado e selado antes da abertura. A avaliação autoral controlada mede generalização dentro da matriz construída, e não garante desempenho em respostas espontâneas do público.

Os pesos oficiais foram obtidos após autenticação local do usuário. Os testes de software incluem NF4, atualização/recarga do adaptador e interrupção/retomada em uma arquitetura Gemma pequena aleatória. Esses resultados não demonstram qualidade linguística do Gemma oficial. Nesta entrega, o treino oficial permanece dependente das revisões/alvos aprovados e da RAM disponível. Não há promoção para Android, notas ou minutos.
