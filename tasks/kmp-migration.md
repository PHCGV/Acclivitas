# Migração Acclivitas para KMP e Compose Multiplatform

Estado: em execução na branch `refactor/kmp`. Plano aprovado em 27/11/2026.

> Decisão atual de 28/11/2026: [continuidade com agente GPT único](kmp-proximas-etapas-gpt.md). O usuário autorizou implementação, testes e autorrevisão pelo próprio GPT, sem Antigravity/subagentes, e antecipação de E4 no host antes do gate físico E3. As restrições históricas correspondentes abaixo foram substituídas. Aceites Apple e físicos continuam obrigatórios para conclusão.

## Objetivo e critérios de conclusão

Compartilhar domínio, persistência, conteúdo e UI entre Android 10+ e iOS 17.4+, preservando os recursos dos apps e incorporando a pedagogia, japonês/coreano e Liva da prévia. A atualização futura deve preservar dados instalados. A conclusão depende de builds identificados, integridade das migrações e validação física nas duas plataformas.

O roteiro externo de prova de conceito é referência. As decisões atuais situam o projeto em `kmp/`, no mesmo Git, e ampliam seu alcance para migração completa. Os apps atuais, conteúdo, bancada e alterações locais são preservados durante a preparação.

## Decisões aprovadas

- Estudo local sem conta, monitor ou servidor obrigatório.
- Android 10+ e iOS 17.4+; projetos existentes preservados como baseline.
- Sessão elegível de cinco atividades, com pelo menos quatro resultados positivos. Bônus depende da escolha anterior de contar para saldo; pode ser conquistado com monitor inativo, sem autorizar retorno quando pausado.
- Normal: cota de 30/60 minutos, bônus de cinco minutos, seis concessões por dia. Demonstração: 60 segundos de cota e 30 segundos por bônus; aplicação real depende da capacidade da plataforma.
- Foco novo/editado com pelo menos 15 minutos. Foco histórico mais curto é preservado ao importar. Foco prevalece sobre saldo e pode atravessar meia-noite.
- Fundamentos e produções autoavaliadas não concedem bônus. Preservar contratos de baralhos verificáveis e revisão em 1/3/7 dias.
- Liva 2D/3D usa os 17 clipes e poses existentes, sem engine 3D em tempo real.
- Correção complementar continua experimental. Manifestos sem aprovação não podem promover resposta nem conceder saldo.
- Identidades próprias no protótipo; identidades e assinaturas atuais somente na etapa final de atualização.
- Fora do escopo: contas, sincronização, ranking, amigos, backend obrigatório, treinamento e publicação automática.

## Arquitetura

Build próprio em `kmp/`, sem Git aninhado e sem dependência de fontes originais por symlink/composite build.

| Componente | Contrato |
| --- | --- |
| `core` | Kotlin multiplataforma puro. Regras e modelos; targets JVM, Android e iOS. Sem Room, Compose ou SDKs nativos. |
| `shared` | Aplicação, Room KMP, catálogos, StateFlow imutável e Compose Multiplatform. |
| `androidApp` | Activity, serviço de acessibilidade, permissões, voz e arquivos. |
| `iosApp` | Hospedagem Compose e integrações Swift; extensões pequenas de Tempo de Uso. |

Estado inicial de domínio: orçamento por modo/período/geração, tentativa com snapshot de conteúdo e elegibilidade congelada, respostas por item, concessão única por sessão, progresso de revisão e decisão de acesso. IDs, relógio, calendário e normalização são portas explícitas. UI emite intenções; repositório transacional concede bônus e revalida tentativa após avaliações assíncronas.

Portas previstas: `StudyRepository`, `ScreenTimeGateway`, `SpeechGateway`, `TtsGateway`, `ContextualEvaluator`, `DeckImporter`, `LegacyDataImporter`, relógio, calendário, normalização e arquivos. Implementar cada porta somente quando sua fatia precisar dela.

Persistência nova em Room KMP com esquemas versionados e sem fallback destrutivo. Não abrir bancos reais no protótipo. Extensões iOS recebem política mínima versionada e publicam eventos idempotentes pelo App Group; não compartilham banco completo nem concedem bônus.

Consumo usa tempo monotônico. Calendário local rege foco/período; data retrocedida não renova cota. Eventos de geração anterior não consomem orçamento novo. Não cobrar intervalos desconhecidos após reinício como se tivessem sido observados.

## Sequência e aceites

| Etapa | Entrega | Verificação para concluir |
| --- | --- | --- |
| E0 | Baseline, inventário, ferramentas e template | Build Android e iOS reproduzíveis; matriz de paridade e versões verificadas. Falta de Mac mantém o gate iOS pendente. |
| E1 | Domínio comum e fixtures | Testes JVM/Android/iOS das regras críticas; comparar referências Swift/JVM e registrar diferenças aprovadas. |
| E2 | Jornada vertical persistida | Hoje, preparação, cinco respostas, correção, resultado, progresso e saldo offline; retomada e idempotência; monitor simulado identificado. |
| E3 | Controle real antecipado | Android e iPhone restringem, concedem e restringem novamente com app fechado; foco e revogação preservados. Gate antes de expansão integral. |
| E4 | Conteúdo e pedagogia | Cinco cursos A1–B2, japonês/coreano, preparação, escrita, checkpoints, produção e revisão; IDs e versões preservados. |
| E5 | UI e Liva completas | Hoje, Idiomas, Baralhos, Perfil e Redes; temas, duas representações, 17 estados, movimento reduzido e sessão preservada. |
| E6 | Baralhos, mídia e voz | Anki seguro/atômico, reimportação, prévia e variantes; voz local com alternativa escrita. |
| E7 | Avaliação complementar | Portas/diagnóstico autorizado, timeout/cancelamento, decisão padrão em falha e nenhuma promoção experimental. |
| E8 | Migração histórica | Android esquemas 1–8, SQLite iOS e preferências/mídia; importação retomável sem perda ou reconcessão. |
| E9 | Qualificação | Testes físicos, acessibilidade, comparação de desempenho e bancada JVM com proveniência versionada. |
| E10 | Substituição controlada | Builds com identidades/assinaturas atuais e migração validada; distribuição interna preparada. Publicação não automática. |

Cada incremento termina em evidência conferida. Não contar código escrito como build aprovado nem simulação como controle real. Não expandir conteúdo integral antes do gate físico E3. Atividades independentes de especificação e testes locais podem avançar com gates Apple pendentes, sem declarar a etapa concluída.

## Dados e recuperação

Converter bases históricas para armazenamento separado. Validar contagens, IDs, integridade e mídia antes de marcar a troca. Interromper/coordenar o monitor antigo para evitar duas autoridades. Preservar sessões, rascunhos, saldo, progresso, revisões, baralhos e preferências; não recalcular notas/bonificações. Não importar localStorage do navegador automaticamente.

A recuperação após a troca será um build corretivo compatível com o banco novo. Downgrade do binário antigo não é rollback seguro. Nenhum teste deve apagar dados reais.

## Divergências confirmadas na implementação de origem

- O Android atual concede bônus também a baralhos autoavaliados (`StudyRepository.startStudy` e `StudySessionsTest`). O contrato KMP aprovado exclui essa concessão. Preservar bônus históricos na importação, sem repetir esse comportamento em novas sessões.
- O Android renova o orçamento quando o dia difere, inclusive ao retroceder a data. O contrato KMP só avança períodos; a mudança exige fixtures explícitas.
- O iOS condiciona bônus ao monitor ativo; o KMP segue a decisão aprovada de permitir a conquista com monitor inativo.
- O retorno Android concluído e negado por foco já consome a reivindicação de retorno. Preservar concessão única e separar esse comando do bônus; uma nova chamada não deve abrir outro aplicativo.

## Verificação

- Domínio: 3/5, 4/5, 5/5, só estudar, autoavaliação, teto, foco noturno, mudança de dia/fuso e relógio retrocedido.
- Concorrência: dupla submissão, avaliação atrasada, tentativa expirada, retorno repetido e callbacks duplicados.
- Persistência: interrupção de gravação/importação, reabertura, conversão repetida e mídia preservada.
- Conteúdo/UI: sete idiomas, Unicode, equivalências autorizadas, fundamentos sem nota/saldo, última correção antes do resultado, temas e texto 200%.
- Anki: formatos suportados, corrupção, limites, traversal, expansão excessiva, HTML ativo e reimportação.
- Aparelhos: offline, permissão negada/revogada, segundo plano, reinício, foco, consumo, TalkBack/VoiceOver e movimento reduzido.
- Benchmark: builds equivalentes no mesmo aparelho; 20 cold starts, 30 respostas e três sessões de 60 segundos. Metas iniciais: mediana de partida até 2 s, feedback p95 até 100 ms e memória de estudo até +20% do nativo. Sem baseline, resultado inconclusivo.

## Execução e limitações atuais

Codex coordena arquitetura, baseline e revisão final. Antigravity é o escritor de código e executa a primeira revisão em conversa separada, conforme `colaboracao-antigravity.md`. Escrita serializada; sem commits, troca de branch, limpeza ou publicação nesta rodada.

O usuário esclareceu durante a execução que **não possui Mac disponível**, apenas dispositivo iOS. Portanto, build, assinatura, execução de Compose iOS e integração física de Tempo de Uso ficam pendentes até haver macOS/Xcode acessível. Testes de domínio no Linux não os substituem.

Baseline e evidências desta rodada: `../output/kmp-migration-2026-11-27/`. A estimativa de 184–328 h do roteiro descreve uma prova menor e não é orçamento da migração completa.

Referências oficiais a reconferir antes de fixar ferramentas: [KMP](https://kotlinlang.org/docs/multiplatform/multiplatform-compatibility-guide.html), [Compose](https://kotlinlang.org/docs/multiplatform/compose-compatibility-and-versioning.html), [Room](https://developer.android.com/kotlin/multiplatform/room), [plugin Android KMP](https://developer.android.com/kotlin/multiplatform/plugin).

## Avanço verificado em 28/11/2026

A continuidade conferiu o trabalho anterior, reexecutou a baseline E2 (88 execuções), corrigiu os achados R1–R4 e aprovou E2 no host. E3a.1 acrescentou o núcleo monotônico e a porta de autorização, com 127 execuções finais (`48 + 48 + 17 + 14`) sem falhas. Código revisado e originais preservados em [code-final-review.json](../output/kmp-migration-2026-11-28/code-final-review.json). [Checklist atual](kmp-todo.md) e [contrato da próxima integração](../kmp/docs/E3-CONTROL.md).

O aplicativo continua simulado. E3a.2/E3b e os gates físicos não foram concluídos; E4 integral permanece aguardando E3. Ajustes iOS tiveram somente revisão estática/parse Swift no Linux, com Mac/Xcode ainda indisponíveis.

## Continuidade visual solicitada · 28/11/2026

Por pedido explícito do usuário, a apresentação das principais telas foi antecipada para acompanhar o HTML aprovado: Hoje, Idiomas, Baralhos, Perfil/Aparência, estudo e Redes simuladas. Foram reutilizados recursos existentes e preservadas as capacidades reais da amostra; o gate físico E3 e a expansão integral E4 não foram encerrados. [Paridade, decisões e limites](../kmp/docs/UI-HTML-PARITY.md); [testes atuais](../kmp/docs/TEST_REPORT.md). E5 integral ainda exige os 17 estados animados e qualificação de acessibilidade nas plataformas.
