# Limitações conhecidas e pendências · KMP

## Expansão mobile dos sete cursos · 03/12/2026

Interface comum EN/ES/FR/IT/DE/JA/KO, A1–B2: trilha, preparação autoral, feedback, revisão persistida e resultado com tempo confirmado. Pré-requisitos/fundamentos, snapshots v1, respostas iniciais e concessão única preservados. Crítica UX/Motion/Features/Design Critic integrada; JA/KO mostram pergunta, pista/glosa/leitura autorais e detalhes completos. **372 testes host aprovados**, zero falhas/erros/ignorados (54+54+161+103), mais7 Node. APKs debug/nativeDebug0.0.5-ui/código6 compilados, identidades/assinaturas/533 recursos por APK conferidos. Somente o debug foi copiado para entrega, fora dos arquivos versionados.

Cobertura editorial permanece parcial:7 lições com vocabulário guiado e52 itens com consulta; contexto não foi convertido em tradução. Revisão humana, eficácia, voz/leitor/gesto físicos e Apple pendentes. Implementação validada sobre a base `9da353b5`, branch `refactor/kmp`, sem bases reais; commit e push autorizados posteriormente pelo usuário. [Escopo e evidências](MOBILE-CURRICULUM.md).

Este documento registra o que já foi observado na execução local no Linux e o que permanece pendente após a consolidação E6 no host Android (29/11/2026).

## Piloto A1 com MiroFish · 01/12/2026

EN, IT, JA e KO tiveram três percursos simulados por idioma, todos com cobertura parcial. O repositório KMP executou as transições e a persistência. Os dados de ensino foram projetados das superfícies do app, com reproduções Compose pontuais da interface. A prova final revisada mediu recuperação e recombinação escrita com memória fechada. O laboratório não alcançou nenhuma unidade A1 completa. O C7 continua sem aprovações humanas. Fala, escuta, Android físico, Apple e validação linguística da prova permanecem pendentes. [Relatório](../../output/kmp-mirofish-a1-2026-12-01/reports/RELATORIO.md).

## Atualização adicional E4/E5 · 01/12/2026

- Produção guiada foi exercitada em um lesson B1 de cada um dos sete idiomas: reflexão obrigatória e sem avaliação/bônus. Teste estrutural percorre as 1.344 produções autorais B1/B2; catálogo percorre todas as atividades e respostas aceitas/equivalentes. Revisão editorial/linguística humana item a item permanece pendente.
- Liva E5 validada no host: 17 gestos na galeria, 2 variantes, 34 fallbacks WebP e 1.044 quadros PNG legíveis no APK; pausa, estado estático e loop são cobertos em teste. Isso não confirma taxa de quadros ou desempenho em aparelho.
- Suíte final da rodada: 217 testes sem falhas/erros/ignorados; compositor Hangul cobre as 11.172 combinações modernas; export de currículo e testes Node aprovados. Log e capturas estão em `output/kmp-gpt-implementation-2026-11-28/2026-12-01-e4-e5-followup/`.
- E5 host para galeria/animações concluída. TalkBack/VoiceOver físico, Apple/iOS e teste Android em aparelho permanecem pendentes. E4 ainda requer revisão editorial independente.

## E5 · gate de movimento reduzido · 01/12/2026

- O componente Compose usa a política comum que exige visibilidade, foreground e movimento não reduzido antes de avançar quadros; teste JVM/Robolectric confirma o fallback estático nos estados bloqueados.
- O estado reduzido é alimentado pela integração Android do runtime, mas testes no host não certificam a resposta à configuração de acessibilidade em aparelho. TalkBack, VoiceOver, desempenho físico Android e build Apple permanecem pendentes (`adb` e `xcodebuild` indisponíveis).
- A validação final desta fatia executou 52 testes shared JVM + 58 Robolectric e recompilou os dois APKs. Evidências em `output/kmp-gpt-implementation-2026-11-28/2026-12-01-e5-motion-gate/`.

## Atualização da continuidade · E3 Android + fatias E4/E5 · 01/12/2026

- E3 Android (E3-01..E3-06) recebeu aceites adicionais no host para foco, autorização de retorno, revogação/calendário e foreground durante mudança de dia. Dois APKs foram compilados; nenhum foi instalado.
- Fatias verificadas de E4/E5 nesta rodada: equivalências EN/ES contra fixtures da fonte HTML, produção que exige reflexão sem criar avaliação/bônus, igualdade byte a byte da ilustração da trilha e composição Hangul. Isso não fecha expansão/revisão E4 nem E5 integral.
- Suíte final: 213 testes no host, sem falhas/erros/ignorados; currículo export e quadros Liva: 2/2. Consulte [TEST_REPORT.md](TEST_REPORT.md) e os artefatos datados em `output/kmp-gpt-implementation-2026-11-28/2026-12-01-e3-e4-e5/`.
- `adb` não instalado/conectado e Mac/Xcode indisponível/não confirmado. A validação Android física, TalkBack real e compilação/execução Apple continuam pendentes; nenhum resultado do host substitui esses gates.

## Registro histórico após E6 (Android host) · 29/11/2026 — atualizado em 01/12/2026 acima

- **204 execuções finais no host (`54 + 54 + 42 + 54`)**, sem falhas, erros ou ignorados, mais checks de currículo e quadros Liva; ambos os APKs (`debug` e `nativeDebug`) foram recompilados e conferidos por `aapt2`. Consulte [TEST_REPORT.md](TEST_REPORT.md).
- **Voz local e mídia E6:** testes de interface de fala (`VoiceJourneyUiTest`) usam portas falsas; `LocalVoicePolicyTest` verifica seleção/política, e `LocalMediaSafetyTest` valida decodificação de imagem e bloqueio de links/traversal em host Robolectric. Funcionamento real de `SpeechRecognizer` on-device, `TextToSpeech`, `MediaPlayer`, permissão de microfone e seletor de documentos (`ACTION_OPEN_DOCUMENT`) em aparelho físico permanecem **pendentes (`adb devices -l` vazio)**.
- **Apple / iOS:** continuam pendentes sem Mac/Xcode (`UnavailableDeckImportService`, `UnavailableLocalMediaGateway`, `SpeechGateway`/`TtsGateway` indisponíveis no iOS e extensão `FamilyControls`/`ManagedSettings` não compilada).
- **Pendências mantidas:** consolidação completa de E4 expansão (revisão de equivalentes/trilha ilustrada e certificação linguística), E5 integral (acessibilidade física), E7 (avaliação complementar condicionada), E8 (migração histórica Android 1–8 / iOS SQLite), E9 (qualificação física/benchmark) e E10 (distribuição interna).

## Estado atual após E3 Android/Host (E3-01..E3-06) + E4-01 · 28/11/2026

- **167 execuções finais no host (`51 + 51 + 30 + 35`)**, sem falhas, erros ou ignorados; [relatório atual](TEST_REPORT.md) e [detalhamento E3](E3-CONTROL.md).
- **APKs compilados (`debug` simulado e `nativeDebug` com `DEFAULT_NATIVE_MONITOR = true`):** testados apenas via host JVM e Robolectric. `adb devices -l` não encontrou aparelhos Android conectados; portanto comportamento real em aparelho (bloqueio sob restrição real de BAL / OEMs, remoção das tarefas recentes, Doze, TalkBack e abertura de apps externos em aparelho físico) permanece **pendente de teste físico (`E3-10`)**.
- **Apple / iOS (`E3-07..E3-09`):** apenas contrato compartilhado (`AppleThresholdRules`, `AppleAppGroupCodec`, `RoomStudyRepository.reconcileAppleThresholds`) implementado em Kotlin comum/JVM; sem Mac/Xcode nesta máquina. Targets nativos Apple (`ActivityMonitor`, `ShieldConfiguration`, `ShieldAction`), bridge `FamilyControls`/`ManagedSettings` e validação em iPhone real permanecem **pendentes de macOS**.
- **Expansão de conteúdo E4 (`E4-02..E4-12`):** o bloqueio físico descrito aqui era o estado de 29/11 e foi substituído pela autorização de avançar no host. Permanecem pendentes expansão/revisão integral, certificação linguística e aceite físico; veja atualização de 01/12 e [E4-INVENTORY.md](E4-INVENTORY.md). 40% dos itens dos cursos completos dependem de áudio/fala (`LISTEN` + `SPEAK`) cuja camada de voz integra em etapas posteriores.
- **Limitações das fatias anteriores:** sem importação Anki/AnkiWeb/voz real, sem avaliação complementar (`E7`), sem migração histórica de bancos legados Android v8/iOS SQLite (`E8`) e nota UI-R3 (projeção do contador de revisão em Demonstração na virada do dia). As 17 animações Liva, antes pendentes, foram aceitas no host em 01/12; desempenho e acessibilidade em aparelho permanecem pendentes. Timeout antigo não reproduzido de `ui-release` permanece documentado em [draft-diagnosis.json](../../output/kmp-html-parity-2026-11-28/draft-diagnosis.json).

## Estado após a fatia visual HTML → Compose

- 147 execuções finais no host, sem falhas, erros ou ignorados; [relatório atual](TEST_REPORT.md).
- Registro da fatia visual HTML → Compose: principais telas, navegação e temas alinhados com uma lição sintética e revisão dos mesmos cinco itens. Naquela data, Liva tinha sete poses estáticas por variante; o aceite posterior das 17 animações está documentado acima.
- Tempo de uso não medido, controle simulado, importação Anki/AnkiWeb/voz indisponíveis. A meta da amostra representa a conclusão persistente da única lição no perfil ativo; não é meta diária.
- iOS: adapters e UI em fonte, sem framework, build Xcode, assinatura, execução ou validação VoiceOver. Sem Mac disponível. Android: APK e Robolectric no host, sem instalação, monitor real, TalkBack físico ou benchmark.
- Contador de revisões em Demonstração: compara vencimentos à data fixa do ciclo (`budget.period`), podendo ficar defasado após a virada do dia. O atalho Revisar continua disponível; projeção da data atual sem alterar o orçamento é pendência registrada (UI-R3, prioridade baixa).
- Um timeout no teste de erro/retry de rascunho ocorreu em `ui-release`; a classe isolada (12 testes, incluindo gate controlado) e a reexecução completa posterior passaram. A hipótese de sucesso antigo apagar o banner não foi reproduzida, e a causa original continua não confirmada. Diagnóstico foi adicionado aos testes; nenhum conserto de produto é reivindicado para essa ocorrência. [Registro](../../output/kmp-html-parity-2026-11-28/draft-diagnosis.json).
- [Escopo visual e recursos](UI-HTML-PARITY.md). E3 físico, E4 integral e E5 integral continuam pendentes.

## Histórico E3a.1 · 28/11/2026

- Suíte atual: **127 execuções** (`48 JVM core + 48 Android host core + 17 JVM shared + 14 UI Robolectric`), sem falhas/erros/ignorados, APK aprovado. Detalhes e histórico em [TEST_REPORT.md](TEST_REPORT.md).
- E2 corrigida e revisada no host. O ciclo de vida iOS foi ajustado em fonte; parse Swift no Linux não comprova integração Kotlin/Native/SwiftUI ou execução iOS.
- **E3a.1 implementada:** regras puras de consumo observado, rastreador serial e porta declarativa `ScreenTimeGateway`. Nenhum adapter nativo ou serviço foi conectado; a UI permanece **SIMULATED**.
- **Integração real pendente:** banco isolado para a composição real, migração aditiva/cursor + orçamento em transação única, alocação persistente de epoch, gateway Android, seleção de pacotes, serviço, restrição e retorno único. O cursor atual é um valor explícito em memória, não evidência de idempotência durável sob concorrência.
- Autorização real deve vir do sistema; abrir configurações ou manter intenção no banco não concede permissão. `Native.CONNECTED` representa capacidade de observação, não autorização de retorno.
- Sem aparelho Android conectado na nova consulta ADB; usuário sem Mac, apenas dispositivo iOS. Gate físico Android e gate Apple continuam pendentes e impedem declarar E3 concluída ou iniciar expansão integral E4.
- Na rodada E3a.1 histórica não houve cursos completos, Liva, Anki/voz, importação histórica ou benchmarks; a fatia visual posterior está descrita acima.

## Evidência histórica E2 (27/11/2026)

## 1. Estado das verificações Android e Gradle
- **Observado na execução final E2 (`output/kmp-migration-2026-11-27/e2-final-verified.log`):**
  - `./kmp/gradlew --version` executou com **Gradle 9.5.0** e **JDK 17** usando o wrapper copiado de `android/`.
  - `:core:jvmTest`: **31 testes aprovados**, 0 falhas.
  - `:core:testAndroidHostTest`: **31 testes aprovados**, 0 falhas.
  - `:shared:jvmTest`: **15 testes aprovados**, 0 falhas (inclui concorrência em duas instâncias, sessão ativa por modo, fuso/calendário e smoke test de migração `1 -> 2` sobre `1.json` com `BundledSQLiteDriver`).
  - `:androidApp:testDebugUnitTest`: **11 testes aprovados**, 0 falhas (fluxo de 5 atividades, só estudar, diálogo/rascunhos, recriação de `Activity`, saldo/simulação, `Back` seguro, expiração por virada de dia, falha em `saveDraft` e captura em tema escuro com fonte 200%).
  - `:androidApp:assembleDebug`: APK `br.com.acclivitas.prototype` (`versionCode = 2`, `versionName = 0.0.1-e2`) compilado e conferido via `aapt2` (`output/kmp-migration-2026-11-27/e2-prototype.apk`).
  - Material3 resolvido no grafo como `org.jetbrains.compose.material3:material3:1.9.0` e fixado no catálogo (`libs.compose.material3`).
- **Limitação do host Android:**
  - `TestApplication` usa `AndroidSQLiteDriver` apenas nos testes Robolectric; `BundledSQLiteDriver` foi exercitado em `:shared:jvmTest` e empacotado no APK, sem execução em aparelho físico.
  - `adb devices -l` não encontrou aparelhos Android conectados; instalação física, Acessibilidade (E3) e TalkBack real estão pendentes.

## 2. Ausência de macOS / Xcode (portões Apple pendentes)
- O usuário confirmou que **não há Mac disponível** (apenas dispositivo iOS físico).
- O projeto Xcode em `kmp/iosApp/iosApp.xcodeproj` está apenas presente no repositório; **não** foi aberto, compilado nem verificado no Xcode.
- `:shared:embedAndSignAppleFrameworkForXcode`, `:shared:iosSimulatorArm64Test`, execução em simulador iOS, assinatura com `Signing.local.xcconfig` e integração física de `FamilyControls` / `DeviceActivity` / `ManagedSettings` (prevista para **E3**) permanecem pendentes de acesso a macOS + Xcode.

## 3. Escopo atual e próximas etapas (E3–E10)
- **E0, E1 (JVM/Android) e E2 (Room v2 + UI Compose Android host) concluídas no escopo local; portões Apple e físico seguem abertos:**
  - **Normalização e regex em Apple pendentes de revisão/Mac:** `iosMain` usa `NSString.precomposedStringWithCompatibilityMapping`, e `StudyRules` mantém expressões regulares com classes Unicode (`\p{L}`, `\p{M}`) e lookbehind (`(?<![0-9])`). Sem macOS/Xcode, não se presume equivalência idêntica de NFKC nem de regex em Kotlin/Native até compilação e execução em alvo Apple.
  - **Comparação de fixtures cross-platform:** fixtures comuns entre Swift/JVM na bancada ficam pendentes de execução conjunta.
- Ainda não estão implementados em `kmp/`:
- Monitoramento real de aplicativos Android e iPhone (**E3** — gate físico para validação do controle; a implementação/validação de E4 no host pode avançar conforme a decisão de 01/12/2026).
  - Cursos A1–B2, japonês/coreano e preparação pedagógica (**E4**).
  - UI completa da direção Intermediária, acessibilidade completa e 17 estados da Liva 2D/3D (**E5**).
  - Importação `.apkg` / AnkiWeb / mídia e voz local (**E6**).
  - Avaliação complementar controlada (**E7**).
  - Migração histórica dos bancos Android v1–8 e SQLite iOS (**E8**).
  - Qualificação física, bancada JVM e substituição controlada (**E9**–**E10**).
- Nenhum benchmark de inicialização, latência ou memória foi medido.

## Atualização catálogo C1–C8 · 01/12/2026

C1–C6/C8 estão verificados no host (243 execuções finais, dois APKs), conforme TEST_REPORT e output/kmp-catalogo-c1-c8-2026-12-01/summary.json. Hashes de unidades/fundamentos são conferidos; aplicações existentes em EN/ES e leitura curada JA/KO estão integradas. Jornadas são amostradas por unidade/nível e não equivalem a revisão humana de cada item. C7 tem pacote de 14.455 registros de revisão, zero aprovações humanas. Android físico/TalkBack/fala/performance e Apple/VoiceOver permanecem pendentes; SDK local adb disponível, zero aparelhos conectados, sem Xcode. Não houve instalação. Esta atualização complementa os limites históricos, sem certificar qualidade linguística/CEFR ou apagar gates de E3/E6/E9.

## M0–M11 · tradução e ensino · 01/12/2026

Consulta por palavra é um glossário editorial inicial de 193 ocorrências em recortes EN/IT/JA/KO, não um tradutor geral: ES/FR/DE, termos ausentes, texto livre, OCR e baralhos importados não recebem tradução automática. As 193 ocorrências e os cinco planos de habilidade estão como candidatos à revisão humana. A UI oferece mensagem de indisponibilidade; não faz chamada remota.

Indicadores novos são de prática escrita no piloto e não certificam nível. Repetições e revisões não contam como aplicação inédita; históricos sem rastreamento são desconhecidos. Journal de ajuda é gravado antes da exibição: encerramento entre gravação e renderização pode conservar classificação assistida, de forma conservadora. A fila pedagógica de habilidades é distinta da revisão avaliada que pode render bônus.

M12 laboratório calibrado, M13 avaliação humana/retenção e M14 expansão/qualificação não realizados. Nenhum aparelho Android conectado na conferência; Xcode indisponível. Testes Compose/Robolectric não validam gestos físicos, TalkBack ou VoiceOver. A prévia web recebeu explicações compartilhadas; a consulta lexical foi integrada somente ao KMP.
