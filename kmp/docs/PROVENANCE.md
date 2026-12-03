# Proveniência e Baseline · E0

Este documento registra a origem da árvore de trabalho a partir da qual o scaffold `kmp/` foi criado, preservando todas as frentes existentes sem alterações.

## Baseline de origem

- **Branch:** `refactor/kmp`
- **Commit HEAD:** `a9726cae02e35f3417214d91263d5d1ef19c1bad`
- **Manifesto de baseline capturado pelo coordenador:** `output/kmp-migration-2026-11-27/baseline.json` (registrado em `2026-11-27T22:26:43.400477+00:00`)
- **Evidências de ambiente capturadas pelo coordenador:** `output/kmp-migration-2026-11-27/kmp-android-initial.log` e `output/kmp-migration-2026-11-27/compose-sdk-compatibility.json`
- **Árvore de trabalho:** o baseline inclui alterações locais prévias e arquivos não rastreados em `README.md`, `AGENTS.md`, `DESIGN.md`, `artifacts/`, `bench/`, `design/`, `ios/`, `output/`, `skills/`, `tasks/` e `tools/`. Todas essas alterações e arquivos foram preservados intactos; a preservação das fontes originais é comprovada por hashes externos no manifesto de baseline.
- **Limpeza de caminhos:** nenhum caminho absoluto pessoal é registrado em `kmp/`; todas as referências são relativas à raiz do repositório.

## Proveniência do wrapper Gradle em `kmp/`

Copiados de `android/` pelo coordenador, com distribuição Gradle `9.5.0` verificada por `distributionSha256Sum`:

- `kmp/gradlew`: SHA-256 `734b3879d3501dce471cf0522d3bcbafe76873d9fc5129345b67fb43bd15e933`
- `kmp/gradlew.bat`: SHA-256 `57931b17dd228e5c24dac90e815d0bf82477e831a4618dfab4136f5446b42a9f`
- `kmp/gradle/wrapper/gradle-wrapper.jar`: SHA-256 `81a82aaea5abcc8ff68b3dfcb58b3c3c429378efd98e7433460610fecd7ae45f`
- `gradle-9.5.0-bin.zip` (`distributionSha256Sum`): `553c78f50dafcd54d65b9a444649057857469edf836431389695608536d6b746`

## Garantias de isolamento da E0

- `kmp/` possui build Gradle independente (`kmp/settings.gradle.kts`) e projeto Xcode próprio presente em `kmp/iosApp/iosApp.xcodeproj`.
- Não há repositório Git aninhado dentro de `kmp/`.
- Não há `includeBuild`, links simbólicos ou cópias de código apontando de `kmp/` para `android/`, `ios/` ou `design/`.
- Nenhum arquivo original fora de `kmp/` foi editado durante a preparação E0.

## Inventário das fontes de origem para futuras etapas (E1–E10)

| Frente de origem | Caminhos principais de referência | O que fornece às próximas etapas | Situação na E0 |
| --- | --- | --- | --- |
| Domínio Android | `android/core/src/main/kotlin/br/com/pausa/core/StudyRules.kt`, `TimeRules.kt` | Regras puras de correção, normalização, saldo, bônus e foco | Referência preservada; portado na etapa **E1a** (ver tabela abaixo; E1 em aberto) |
| Dados e App Android | `android/app/src/main/java/br/com/pausa/data/PausaDatabase.kt`, `StudyRepository.kt`, `MainActivity.kt`, `android/app/src/main/AndroidManifest.xml` | Esquema Room v8 (migrações 1–8), repositório transacional, acessibilidade, Anki, TTS/voz e cascata experimental | Referência preservada; jornada vertical em **E2**, controle em **E3**, migração de dados em **E8** |
| Núcleo e App iOS | `ios/Package.swift`, `ios/Sources/AcclivitasCore/StudyStore.swift`, `StudyRules.swift`, `ios/App/AcclivitasApp.swift`, `ios/ScreenTime/ScreenTimeRuntime.swift`, `ScreenTimeController.swift`, `ios/Extensions/` | Núcleo Swift/SQLite, fluxo iOS 17.4+, `FamilyControls` / `DeviceActivity` / `ManagedSettings` e extensões | Referência preservada; wrapper mínimo na E0; controle físico previsto em **E3** |
| Protótipo web e pedagogia | `design/acclivitas/DESIGN.md`, `PEDAGOGIA.md`, `ESCRITA-JAPONES-COREANO.md`, `previews/tres-direcoes/` | Direção visual Intermediária, ensino antes da avaliação, escrita japonesa/coreana e fluxos de revisão | Referência preservada; conteúdo em **E4**, UI completa em **E5** |
| Liva 2D/3D | `design/acclivitas/motion/catalog.json` (`version: liva-dual-v4`, `defaultVariant: 3d`, `fps: 20`, 17 estados), `LIVA-2D-3D.md`, `vectors/` | 17 estados compartilhados entre 2D e 3D, poses estáticas e fallback de movimento reduzido | Referência preservada; integração prevista em **E5** |
| Bancada de avaliação | `bench/baseline/src/main/kotlin/br/com/pausa/bench/Main.kt`, `bench/acclivitas_bench/` | Comparador JVM sobre regras Kotlin e avaliação contextual experimental | Referência preservada; qualificação prevista em **E9** |

## Proveniência da etapa E1a (`kmp/core/`)

Hashes SHA-256 e tamanhos obtidos do manifesto preservado em `output/kmp-migration-2026-11-27/e1-source-provenance.json` (sem alteração dos originais em `android/core/`):

| Arquivo de origem | SHA-256 (origem) | Bytes | Destino em `kmp/core/` | Adaptações aplicadas |
| --- | --- | --- | --- | --- |
| `android/core/src/main/kotlin/br/com/pausa/core/FocusReviewRules.kt` | `fd7bfb943d879af538f40d7b3bde7dcbb456aff51964e364e5ef89a03eeb9160` | 2966 | `kmp/core/src/commonMain/kotlin/br/com/pausa/core/FocusReviewRules.kt` | `java.time` portado para `kotlinx.datetime` `0.7.1`; `FocusWindow` com construtor privado, `create` (`>= 15` min) e `restore` (preserva históricos `< 15` min); `Random` injetado em `ReviewRules.select` (padrão `Random.Default`) |
| `android/core/src/main/kotlin/br/com/pausa/core/QuizRules.kt` | `48f028613614f15260bccb1257e2f324f2ab5c63b02580c911f3e455c3d0850c` | 1261 | `kmp/core/src/commonMain/kotlin/br/com/pausa/core/QuizRules.kt` | Cópia direta mantendo package `br.com.pausa.core` |
| `android/core/src/main/kotlin/br/com/pausa/core/StudyRules.kt` | `8bfc2498726abc99313b3198067fd0e1f0ef42c649f36ddcb6a8992eabfebf1e` | 6919 | `kmp/core/src/commonMain/kotlin/br/com/pausa/core/StudyRules.kt` | `java.text.Normalizer` substituído por `normalizeCompatibility`; `Locale.ROOT` substituído por `.lowercase()` comum sem locale; regex e regras preservadas |
| `android/core/src/main/kotlin/br/com/pausa/core/TimeRules.kt` | `b085a6b04d0446358b4b833a7ea157765eec1633a7ce953f64de68e7e9e80102` | 1763 | `kmp/core/src/commonMain/kotlin/br/com/pausa/core/TimeRules.kt` | Cópia direta; `Budget.forDay` mantido com `period != day` nesta etapa E1a para prova TDD RED |
| `android/core/src/test/kotlin/br/com/pausa/core/FocusReviewTest.kt` | `cec8680ead6463a7dca03d2f9e646d2dc8db755359c611cfbf13116c111bafb0` | 3221 | `kmp/core/src/commonTest/kotlin/br/com/pausa/core/FocusReviewTest.kt` | Portado para `kotlin.test` e `kotlinx.datetime`; testes originais preservados + 3 testes de `create` (14/15 min) e `restore` (5 min, `endsAt`, meia-noite); `ReviewRules.select` com `Random(1)` |
| `android/core/src/test/kotlin/br/com/pausa/core/QuizTest.kt` | `32a01bbff15ef893b1ecbf6fd9f81d98ee800b6de8315710690a769bcdee1fbc` | 1100 | `kmp/core/src/commonTest/kotlin/br/com/pausa/core/QuizTest.kt` | Portado para `kotlin.test` com `assertFailsWith<IllegalArgumentException>` |
| `android/core/src/test/kotlin/br/com/pausa/core/SpanishRulesTest.kt` | `6e0849d60f00d60e17d5c5537c75acde65b7bcb21777f9e954361344ea4ff598` | 2178 | `kmp/core/src/commonTest/kotlin/br/com/pausa/core/SpanishRulesTest.kt` | Portado para `kotlin.test` |
| `android/core/src/test/kotlin/br/com/pausa/core/StudyRulesTest.kt` | `de197cfa3b39ade0f14f915f51d3bed8afbc8cabcb2aef0ce1a353f83f5a6a4a` | 3632 | `kmp/core/src/commonTest/kotlin/br/com/pausa/core/StudyRulesTest.kt` | Portado para `kotlin.test` |
| `android/core/src/test/kotlin/br/com/pausa/core/TimeRulesTest.kt` | `297d627a42582b2f0aca5faa161bfa3642aadd6123a9c4fee11fb742094be7b9` | 2525 | `kmp/core/src/commonTest/kotlin/br/com/pausa/core/TimeRulesTest.kt` | Portado para `kotlin.test` + teste TDD RED de retrocesso de dia (`2026-11-27` -> `2026-11-26` -> `2026-11-27`) |

Arquivos novos de infraestrutura multiplataforma criados em `kmp/core/`:

- `kmp/core/src/commonMain/kotlin/br/com/pausa/core/UnicodeNormalizer.kt` (`expect internal fun normalizeCompatibility`)
- `kmp/core/src/jvmMain/kotlin/br/com/pausa/core/UnicodeNormalizer.jvm.kt` (`java.text.Normalizer.Form.NFKC`)
- `kmp/core/src/androidMain/kotlin/br/com/pausa/core/UnicodeNormalizer.android.kt` (`java.text.Normalizer.Form.NFKC`)
- `kmp/core/src/iosMain/kotlin/br/com/pausa/core/UnicodeNormalizer.ios.kt` (`Foundation` `NSString.precomposedStringWithCompatibilityMapping`)

## Fatia visual HTML → Compose (28/11/2026)

Fontes e 14 stills existentes foram reutilizados com proveniência/hashes em [liva-assets.json](../../output/kmp-html-parity-2026-11-28/liva-assets.json) e [font-instances.json](../../output/kmp-html-parity-2026-11-28/font-instances.json). As instâncias estáticas foram geradas localmente a partir dos TTF variáveis, mantendo licenças OFL; as fontes originais não foram alteradas. [Escopo e limitações](UI-HTML-PARITY.md).
