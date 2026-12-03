# Decisões Técnicas · E0–E3a.1

Registro das decisões aplicadas no scaffold `kmp/`, alinhadas ao plano aprovado em [tasks/kmp-migration.md](../../tasks/kmp-migration.md).

## D1. Build independente e sem acoplamento às fontes originais
- `kmp/` tem seu próprio `settings.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml` e projeto Xcode `iosApp/iosApp.xcodeproj`.
- Não usa composite build (`includeBuild`), symlinks ou Git aninhado, preservando `android/`, `ios/`, `design/` e `bench/` sem alterações.

## D2. Plugin Android KMP moderno (`com.android.kotlin.multiplatform.library`) e `-PcoreOnly=true`
- `:shared` e `:core` (no modo completo) usam `com.android.kotlin.multiplatform.library` (AGP `9.3.1`), com o bloco `android { }` e `withHostTest {}` configurados explicitamente (`androidLibrary { }` foi substituído por estar deprecated no AGP `9.3.1`, e testes de host/dispositivo vêm desabilitados por padrão no novo plugin).
- `:androidApp` fica separado como aplicação `com.android.application` com built-in Kotlin do AGP 9.x e `org.jetbrains.kotlin.plugin.compose`.
- Para permitir que `:core:jvmTest` rode independente do Android SDK, `-PcoreOnly=true` omite `:shared`, `:androidApp` e `core/android-library.gradle`. Isso valida apenas lógica Kotlin JVM pura, sem reivindicar build móvel.

## D3. Compose Multiplatform `1.11.1` para `compileSdk = 36` (sem SDK 37 nem contorno de AAR)
- **Tentativa CMP `1.12.2`:** o build Android inicial (`output/kmp-migration-2026-11-27/kmp-android-initial.log`) compilou `:core` e `:shared`, mas falhou em `:androidApp:checkDebugAarMetadata` porque oito AARs `androidx.compose.*:1.12.1` exigem `compileSdk >= 37`.
- **SDK 37 indisponível:** o `sdkmanager` oficial retornou `Failed to find package platforms;android-37` (código de saída 1), inviabilizando o uso de `compileSdk = 37`.
- **Escolha técnica:** sem burlar metadados de AAR, o coordenador inspecionou os AARs oficiais em `output/kmp-migration-2026-11-27/compose-sdk-compatibility.json` (`androidx.compose.ui:ui-android:1.11.2` declara `minCompileSdk=35`), e a matriz oficial do Compose mapeia Compose Multiplatform `1.11.1` para Jetpack Compose `1.11.2`. Assim, `kmp/` fixa Compose Multiplatform `1.11.1`, retorna `compileSdk = 36` (`targetSdk = 36`, `minSdk = 29`) no catálogo e nos três módulos, e mantém Kotlin/compilador `2.4.21` e o restante da toolchain. O reteste Android foi aprovado; a execução atual consta em `output/kmp-migration-2026-11-28/host-final.log`.

## D4. Room 2.8.5 estável e ausência de fallback destrutivo
- `:shared` declara Room `2.8.5` estável (`androidx.room` + `room-runtime` + `room-compiler` via KSP) e `androidx.sqlite:sqlite-bundled:2.7.1`, seguindo a documentação oficial do Room KMP 2.8.x em vez de APIs alpha do Room 3.
- Nenhuma entidade ou tabela é criada na E0, mas o contrato de migração futura exige esquemas versionados em `shared/schemas/` e proíbe `fallbackToDestructiveMigration`.

## D5. Coordenadas explícitas do Compose e núcleo `:core` sem classes artificiais
- `:shared` declara coordenadas explícitas no catálogo usando `version.ref = "compose-multiplatform"` para `org.jetbrains.compose.runtime:runtime`, `foundation` e `ui`, mantendo o accessor `compose.material3` para acompanhar a versão própria do plugin `1.11.1` sem inventar versão derivada de outra release.
- Modelos artificiais de fase de implantação (`E0`–`E10`) e testes que apenas espelham constantes foram retirados de `:core`, `:shared` e `:androidApp`.

## D6. Identidades isoladas e ausência de autorização simulada
- Android e iOS usam `br.com.acclivitas.prototype` e nome de exibição **Acclivitas Prototype** até o portão **E10**.
- O estado E2 é explicitamente `SIMULATED`; não há detecção `PlatformRuntimeInfo` no código atual nem inferência de autorização por tipo de aparelho. E3a.1 adiciona tipos distintos `MonitorAuthorization.Simulated` e `Native`, ainda sem adapter nativo.

## D7. Wrapper SwiftUI fino e postergação de targets de extensão iOS
- `iosApp` contém apenas o target de aplicativo (`IPHONEOS_DEPLOYMENT_TARGET = 17.4`), `AcclivitasPrototypeApp.swift` e `ContentView.swift` envolvendo `MainViewControllerKt.MainViewController()`.
- `ENABLE_USER_SCRIPT_SANDBOXING = NO` foi configurado em `Configuration/Build.xcconfig` para permitir a fase de build `:shared:embedAndSignAppleFrameworkForXcode` no Xcode.
- Targets de extensão (`ActivityMonitor`, `ShieldConfiguration`, `ShieldAction`) e credenciais privadas de assinatura ficaram fora da E0 por não haver Mac disponível para compilação/validação.

## D8. Limites seguros de memória no Gradle e integridade do wrapper
- `gradle.properties` limita o build a `-Xmx2048m`, `org.gradle.workers.max=2` e `org.gradle.parallel=false`.
- `gradle-wrapper.properties` fixa `distributionSha256Sum` oficial do `gradle-9.5.0-bin.zip`, acompanhado dos scripts e JAR confiáveis copiados de `android/` pelo coordenador.

## D9. Preservação do contrato `br.com.pausa.core` e portabilidade `kotlinx.datetime` (E1a)
- `:core` preserva o package `br.com.pausa.core` e as formas de dados da origem (`StudyItem`, `StudyAnswer`, `StudySource`, `Budget`, `Profile`, `Reward`, `FocusWindow`, `AccessDecision`, `QuestionProgress`, `Question`, `QuizRules`, `ReviewRules`, `StudyRules`, `TimeRules`) para reduzir quebra futura com a bancada JVM.
- `java.time` foi portado para `org.jetbrains.kotlinx:kotlinx-datetime:0.7.1`, exposto via `api(libs.kotlinx.datetime)` em `core/build.gradle.kts` (`commonMain`) porque `LocalDate` e `LocalDateTime` compõem assinaturas públicas do núcleo.

## D10. Normalização Unicode NFKC e lowercase sem locale do aparelho (E1a)
- `StudyRules.normalize` usa `expect internal fun normalizeCompatibility(value: String): String` com `actual` em `jvmMain` e `androidMain` (`java.text.Normalizer.Form.NFKC`) e `actual` em `iosMain` (`Foundation` `NSString.precomposedStringWithCompatibilityMapping`), seguido de `.lowercase()` sem `Locale`.
- Acentos, `ñ`, números/vírgulas e proteções de regex existentes são preservados sem transliteração.

## D11. `FocusWindow` com factories `create`/`restore` e validação compartilhada (E1a)
- `FocusWindow` usa construtor privado para impedir criação direta de novas janelas abaixo do mínimo aprovado de 15 minutos, mantendo `equals`/`hashCode`/`toString` e `withEnabled`.
- O bloco `init` valida uma única vez os limites (`0..1439` e `startMinute != endMinute`); `FocusWindow.restore` preserva janelas históricas menores que 15 minutos e `FocusWindow.create` delega a `restore` adicionando a exigência de `durationMinutes >= 15`.

## D12. Determinismo em `ReviewRules.select` e correção de retrocesso em `Budget.forDay` (E1a)
- `ReviewRules.select` recebe `random: Random = Random.Default` para permitir testes determinísticos preservando a seleção de 3 devidas e 2 inéditas sem duplicar IDs.
- Na fase RED da E1a, `Budget.forDay` manteve `period != day` e `:core:jvmTest -PcoreOnly=true` registrou `30 tests completed, 1 failed` em `TimeRulesTest.kt:59` (`output/kmp-migration-2026-11-27/kmp-core-red.log`).
- Na fase GREEN da E1a, `Budget.forDay` passou a renovar `Profile.NORMAL` apenas quando `day > period` (datas ISO canônicas), preservando objeto, geração, saldo e contagem em mesma data, retrocesso ou `Profile.DEMO`, com execução GREEN confirmada nos testes JVM/Android host (relatório atual em `TEST_REPORT.md`).

## D13. Esquema relacional Room v1 e `RoomStudyRepository` transacional (E2a)
- `:shared` adiciona o target `jvm()` com `kspJvm` e `BundledSQLiteDriver` para testes reais em arquivos SQLite temporários isolados (sem app desktop). As factories `createAcclivitasDatabaseBuilder` em `androidMain`, `iosMain` (diretório `NSDocumentDirectory` privado do protótipo, sem App Group ou banco original) e `jvmMain` permanecem isoladas das bases originais.
- `:core` recebe apenas `kotlinx.serialization.Serializable` em `ExerciseKind`, `StudyMedia` e `StudyItem` (`kotlin-serialization` + `kotlinx-serialization-core` em `:core`; `kotlinx-serialization-json` em `:shared`) para persistir o snapshot imutável de conteúdo da sessão sem DTOs duplicados e sem importar Room em `:core`.
- O banco v1 (`AcclivitasDatabase`) usa entidades relacionais separadas (`settings`, `budgets`, `study_sessions`, `active_sessions` com PK `profile` e FK `sessionId`, `session_answers` com PK `(sessionId, itemId)` e índice único `(sessionId, position)`, `bonus_grants` com PK `sessionId`, `question_progress` separando métricas verificadas de `declaredSeen`/`declaredCorrect`, e `lesson_completions` com PK `(profile, lessonId)`), sem duplicar lista de respostas editável na sessão e sem buscar o catálogo atual ao reabrir. `activeSession` é resolvida exclusivamente pelo ponteiro explícito validado por `profile`/`generation`, sem preferir pendente antiga nem inferir por timestamp/UUID.
- A conversão de relógio no iOS (`StudyTime.ios.kt`) converte epoch milissegundos de `NSDate` via `Instant.toLocalDateTime(TimeZone.currentSystemDefault())` (helper comum `localDateTimeFromEpochMillis`), evitando dependência de `NSCalendar.currentCalendar` não gregoriano (revisão estática; compilação Apple pendente sem Mac).
- Todas as mutações e leituras consistentes de comando executam em `database.useWriterConnection { connection -> ... connection.immediateTransaction { ... } }` com `PRAGMA busy_timeout = 5000` e publicação explícita no `StateFlow<StudySnapshot?>`, sem depender de invalidação multi-instância de `Flow` fora do Android.
- `SimulatedScreenTimePolicy` e `ReturnOutcome` identificam explicitamente o monitor simulado (`isSimulatedOnly` / `isSimulated = true`), sem anunciar permissão real nem abrir aplicativo real. `PrototypeSampleCatalog` oferece apenas uma amostra sintética EN A1 de 5 itens (`choice`/`text`/`gap`, `proto-e2a-v1`) com preparação e explicações curtas, sem portar cursos integrais antes do portão E3.

## D14. Rascunhos v2, UI Compose E2b e separação de drivers no host Robolectric
- `AcclivitasDatabase` avança para `version = 2` adicionando `DraftEntity` (`session_drafts`, PK `(sessionId, itemId)`, apenas Choice/Text sem nota) com `ACCLIVITAS_MIGRATION_1_2` aplicada nas factories Android/iOS/JVM (sem fallback destrutivo). `RoomStudyRepository.saveDraft` persiste o rascunho apenas para a sessão/geração e item atual válidos, é apagado na mesma transação de `submitAnswer` e nunca ressuscita rascunho de item já respondido.
- `App(repository, ...)` recebe `StudyRepository` por parâmetro, observa `StateFlow<StudySnapshot?>`, emite intenções e usa `composeResources` (`bricolage.ttf`, `source_sans.ttf`) com tokens claro/escuro (`AcclivitasTokens.toLightColorScheme` / `toDarkColorScheme`) e fluxo azul/branco (`#2074BA` / `#FFFFFF` no claro). `resolveDisplayedSession` valida `profile` e `generation` ativos; `onSaveDraftSync` retorna `Boolean` para não sair nem apagar erro se `saveDraft` falhar; `SystemBackHandler` (`expect`/`actual` via `androidx.activity.compose.BackHandler` no Android) garante flush antes de sair pelo Back e `StudyFlowScreen` isola `ActivityAndFeedbackScreen` com `key(session.id, item.id)`. `NativeAndroidApplication` mantém um único `PrototypeGraph` por processo (com `createRepository` sobrescrevível em testes) para `MainActivity`; `MainViewController` cria `PrototypeGraph` privado no iOS com ciclo de vida explícito via `DisposableEffect`.
- Material3 foi substituído do accessor deprecated `compose.material3` para a coordenada explícita `org.jetbrains.compose.material3:material3:1.9.0` confirmada na árvore de dependências resolvida.
- Produção (Android/iOS) e `:shared:jvmTest` mantêm `BundledSQLiteDriver`; apenas `TestApplication` em `androidApp/src/test/` usa `AndroidSQLiteDriver` (`androidx.sqlite:sqlite-framework:2.7.1`) para testes Robolectric (`sdk = 34`, `pt-rBR-w360dp-h800dp`) e capturas reais via `Canvas` em `androidApp/build/reports/kmp-screenshots`. Identificação do protótipo atualizada para `0.0.1-e2` (`versionCode = 2` no Android; `MARKETING_VERSION = 0.0.1` com display `0.0.1-e2` no iOS).

## D15. Recuperação E2 e propriedade do grafo (28/11/2026)
- Falha de rascunho provoca refresh best effort para publicar eventual geração renovada; cancelamento propaga e erro real em sessão válida preserva campo/retry. A UI não subtrai saldos de gerações diferentes ao informar consumo.
- `refreshError` é separado de `startupError`, com limpeza em sucesso/dispensa e handlers associados ao banner exibido.
- O grafo iOS pertence ao processo; não fecha com descarte da composição e atualiza por `scenePhase`/`onAppear`. Apenas revisão estática e parse Swift no Linux, com build/header/runtime Apple pendentes.

## D16. E3a.1: consumo observado sem autoridade nativa implícita
- `core/monitor` produz e valida intervalos monotônicos com perfil, geração, revisão de política, epoch e sequência; apenas `TimeRules.consume` desconta saldo. Nenhum bônus/retorno é concedido pelo rastreador.
- Sequência é contígua no epoch. Após rejeição, o integrador precisa reentregar o evento esperado ou alocar epoch maior persistido; não pular cursor nem cobrar silêncio. Reinício e mudanças de contexto descartam referência; gap maior que 2.500 ms não é cobrado pelo rastreador padrão.
- Cursor + orçamento exigirão transação Room única em E3b. A função pura não implementa persistência ou concorrência. Esquema v2 e simulação E2 permanecem isolados dessa futura integração.
- `ScreenTimeGateway` é uma porta declarativa; backend nativo e autorização são distintos de simulação. Implementações Android/Apple, seleção real, serviço e retorno transacional ficam pendentes, conforme [E3-CONTROL.md](E3-CONTROL.md).

## D17. Apresentação fiel ao HTML com capacidades reais da amostra (28/11/2026)

O usuário pediu que as telas Compose acompanhassem o protótipo HTML. A apresentação de E5 foi antecipada sem encerrar o gate físico E3 ou expandir os cursos E4. Reutilizamos identidade, fontes e poses aprovadas; os dados demonstrativos de uso do HTML não foram transportados como medições. A revisão da amostra reutiliza os itens existentes com origem `Review`, preservando a concessão no repositório e separando conclusão de lição.

Tema e variante são preferências de apresentação em adapters privados Android/iOS; não exigem migração Room. O grafo injeta o store de plataforma, e os testes usam bases e preferências isoladas. O iOS continua sem build Apple.

A presença de fontes em `composeResources` mencionada em D14 não comprovava empacotamento Android: o APK histórico estava sem esses recursos. `androidResources.enable = true` foi necessário no plugin Android KMP; esta rodada confere os bytes de todos os recursos no APK e exercita o carregamento pelo provider público real do Compose no host. Os detalhes e limites estão em [UI-HTML-PARITY.md](UI-HTML-PARITY.md).

## D18. E3-01..E3-06: controle nativo Android isolado, Room v3 e VerifyLaunch (28/11/2026)

- **Bancos e buildTypes isolados (`D18a`):** `debug` (`br.com.acclivitas.prototype`) permanece em `MonitorBackendKind.SIMULATED` com `acclivitas-prototype.db`; `nativeDebug` (`br.com.acclivitas.prototype.native`) ativa `DEFAULT_NATIVE_MONITOR = true` (`ANDROID_ACCESSIBILITY`) com banco próprio `acclivitas-native-prototype.db`. Não há transferência automática de saldo, seleção ou concessão entre os modos.
- **Livro-razão v3 (`D18b`):** `AcclivitasDatabase` avança para `version = 3` com `ACCLIVITAS_MIGRATION_2_3`, preservando os bancos v1 e v2 existentes e adicionando `native_policies`, `observer_cursors`, `apple_threshold_cursors` e `return_permits`. Epochs avançam monotonicamente no banco; consumo observado deduz orçamento e atualiza cursor na mesma transação; `ReturnPermit` é marcado como consumido antes de disparar `startActivity` externo e falhas de abertura não reconcedem bônus.
- **Serviço Android sem conteúdo de tela (`D18c`):** `AcclivitasAccessibilityService` consome somente `TYPE_WINDOW_STATE_CHANGED`, filtra pacotes de IME ativos (`InputMethodManager.enabledInputMethodList`), valida tela interativa e desbloqueada (`PowerManager`/`KeyguardManager` + `BroadcastReceiver` não exportado), roda fila serial `Channel` em `Dispatchers.IO` sem bloquear o main looper, nunca altera `nativePolicy.active` em `onInterrupt`/`onDestroy`, e lança `RestrictionActivity` (`exported="false"`) com confirmação em `onResume` (`VerifyLaunch`, timeout 600 ms -> fallback `GLOBAL_ACTION_HOME` + `Toast`).
- **Inventário E4-01 sem ativar cursos (`D18d`, decisão de 28/11):** auditados os 5 JSONs CEFR Android (`9.000` itens, 40% `LISTEN`/`SPEAK`), o catálogo estendido `design/acclivitas/content/` (`72` unidades completas também em `ja` e `ko`, totalizando `12.600` itens potenciais em 7 idiomas) e fundações `kana`/`jamo`. A condição histórica de aguardar E3-10 foi substituída pela decisão aprovada em 01/12 abaixo.
- **D19 — E4/E5 podem avançar no host antes dos gates físicos (01/12/2026):** conservar validações Apple/aparelho como pendentes, mas não bloquear implementação e aceites host de conteúdo/interface. Nesta data foram aceitas fatias E4 de equivalências/produção e E5 de trilha ilustrada/Hangul; expansão/revisão E4 e E5 integral ainda não foram encerradas. Ver [TEST_REPORT.md](TEST_REPORT.md).
- **D20 — Aceites técnicos E4/E5 ampliados no host (01/12/2026):** o catálogo inteiro teve respostas aceitas/equivalentes verificadas; produção B1 foi exercitada em um idioma de cada uma das 7 línguas, sem alterar saldo/bônus, e 1.344 produções B1/B2 passaram verificação estrutural; Hangul foi validado em 11.172 combinações; galeria Compose alcançou os 17 estados em 2D/3D e o APK abriu os 1.044 quadros/34 fallbacks. E5 host para galeria/animação está concluída. Revisão linguística independente E4 e acessibilidade/desempenho físico E5 continuam pendentes; contagens e hashes no [relatório](TEST_REPORT.md).
- **D21 — Gate compartilhado de animação Liva (01/12/2026):** a composição só avança quadros quando está visível, em foreground e sem movimento reduzido; os estados bloqueados usam recurso estático. Cobertura JVM/Robolectric não encerra acessibilidade nem desempenho físico Android/Apple. [Repasse](../../../../OpenBot/Shared/Acclivitas/repasses/coordenador/2026-12-01-e5-motion-gate/REPASSE.md).
