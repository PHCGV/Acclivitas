# Acclivitas Prototype · Migração KMP

## Estado atual · 03/12/2026

Implementação ativa na branch `refactor/kmp`, com a experiência mobile expandida aos sete cursos e níveis A1–B2, no protótipo Android `0.0.5-ui` (código 6). A apresentação é comum; exemplos bilíngues e consulta dependem da cobertura editorial de cada item. Os apps originais foram preservados em [`../legacy/`](../legacy/README.md); documentos e fontes de design/autoria continuam nos locais anteriores. `androidApp/` e `iosApp/` são as entradas de plataforma deste KMP.

O Gradle usa somente os módulos internos `:core`, `:shared` e `:androidApp`. A regeneração do currículo usa fontes de `../design/` e `../legacy/android/`, pelos scripts em `../tools/`; os recursos necessários ao aplicativo já estão empacotados em `shared/`. O teste de importação Anki usa a amostra pública de `../samples/`.

Verificações a partir da raiz do repositório:

```sh
node tools/build-kmp-curriculum.cjs --check
node tools/build-kmp-competency-candidates.cjs --check
node --test kmp/tests/*.cjs
./kmp/gradlew -p kmp :core:jvmTest :core:testAndroidHostTest :shared:jvmTest :androidApp:testDebugUnitTest :androidApp:assembleDebug :androidApp:assembleNativeDebug --console=plain
```

Consulte [o registro da separação](docs/REPOSITORY-ISOLATION.md) para o escopo do commit e a verificação desta reorganização. Os registros abaixo descrevem a migração por etapa e conservam seus números históricos. Testes no host, build Android, uso em aparelho e qualificação Apple têm aceites distintos.

## Histórico da migração

Diretório isolado para a migração gradual do Acclivitas para Kotlin Multiplatform e Compose Multiplatform, conforme o plano aprovado em [tasks/kmp-migration.md](../tasks/kmp-migration.md).

> **Estado conferido em 28/11/2026: E3 Android/Host (`E3-01..E3-06`) e inventário `E4-01` implementados e verificados no Linux (167 execuções de teste, 0 falhas).** O módulo `:androidApp` gera duas variantes isoladas: `debug` (`br.com.acclivitas.prototype`, monitor **SIMULATED** em `acclivitas-prototype.db`) e `nativeDebug` (`br.com.acclivitas.prototype.native`, `ANDROID_ACCESSIBILITY` real em `acclivitas-native-prototype.db` com `AcclivitasAccessibilityService`, `RestrictionActivity` e `VerifyLaunch` -> fallback `GLOBAL_ACTION_HOME`). Build/extensões iOS (`E3-07..E3-09`), validação física Android+iPhone (`E3-10`) e expansão integral de conteúdo (`E4-02..E4-12`) dependem de Mac e aparelhos físicos.

Na rodada anterior visual/E2, o alinhamento HTML → Compose e as 14 poses estáticas da Liva foram entregues com 147 testes aprovados. A rodada atual evolui o esquema para Room v3 (`native_policies`, `observer_cursors`, `apple_threshold_cursors`, `return_permits`), conecta o controle real Android e registra o inventário `E4-01` em [docs/E4-INVENTORY.md](docs/E4-INVENTORY.md), elevando a suíte aprovada para **167 execuções** (`51 + 51 + 30 + 35`).

- [Checklist de execução](../tasks/kmp-todo.md)
- [Contrato E3 e limitações](docs/E3-CONTROL.md)
- [Inventário de conteúdo E4-01](docs/E4-INVENTORY.md)
- [Relatório de testes e APKs](docs/TEST_REPORT.md)

## Estrutura

| Módulo / Pasta | Papel atual |
| --- | --- |
| `:core` | Kotlin Multiplatform puro (`jvm`, `iosArm64`, `iosSimulatorArm64`, e `android` via `com.android.kotlin.multiplatform.library` quando `-PcoreOnly=true` não estiver ativo). Inclui `@Serializable` em `ExerciseKind`, `StudyMedia` e `StudyItem` via `kotlinx-serialization-core`. Inclui também `core/monitor`: rastreador serial, intervalos monotônicos e cursor explícito. Sem Room, Compose ou SDKs nativos. |
| `:shared` | Biblioteca KMP (`jvm`, `android`, `iosArm64`, `iosSimulatorArm64`) com Compose Multiplatform `1.11.1`, `components-resources` (fontes Bricolage/Source Sans 3, instâncias estáticas, licenças OFL e 14 poses WebP da Liva), Room `2.8.5` + `sqlite-bundled` `2.7.1`, `kotlinx-serialization-json` `1.9.0`, esquema v2 (`AcclivitasDatabase` + `DraftEntity` + `ACCLIVITAS_MIGRATION_1_2`), `RoomStudyRepository`, `PrototypeSampleCatalog` (EN sintético) e UI compartilhada `App(repository, ...)` / `PrototypeGraph`. |
| `:androidApp` | Aplicativo Android (`br.com.acclivitas.prototype`, **Acclivitas Prototype**) com `NativeAndroidApplication` mantendo um banco/repositório por processo, `MainActivity` e suíte Robolectric (`TestApplication` com `AndroidSQLiteDriver` somente no teste). |
| `iosApp/` | Projeto Xcode presente (`br.com.acclivitas.prototype`, **Acclivitas Prototype**, alvo mínimo iOS 17.4) com wrapper SwiftUI mínimo para `Shared.framework`. Sem targets de extensão vazios na E0; build Apple pendente sem Mac. |
| `docs/` | Ambiente, proveniência, paridade, decisões e limitações conhecidas. |

## Pré-requisitos e estado do ambiente

1. **Wrapper Gradle presente:** `gradlew`, `gradlew.bat` e `gradle/wrapper/gradle-wrapper.jar` foram copiados de `android/` pelo coordenador e `gradle/wrapper/gradle-wrapper.properties` fixa `distributionSha256Sum` para `gradle-9.5.0-bin.zip`.
2. **JDK e Android SDK:** JDK 17; para alvos Android (`:shared`, `:androidApp` e `:core` completo), Android SDK com `compileSdk = 36`, `targetSdk = 36`, `minSdk = 29` e `ANDROID_HOME` (ou `local.properties`). A tentativa inicial com Compose Multiplatform `1.12.2` falhou na checagem de metadados AAR exigindo API 37 e o `sdkmanager` oficial não encontrou `platforms;android-37`; por isso `kmp/` usa Compose Multiplatform `1.11.1` (com `org.jetbrains.compose.material3:material3:1.9.0`) para SDK 36, com build e suíte de testes Android aprovados no host.
3. **macOS / Xcode (pendente):** não há Mac disponível; compilação Apple, geração de `Shared.framework` e execução em simulador ou iPhone permanecem pendentes.

## Comandos de verificação

### 1. Domínio `:core` isolado do Android SDK (somente JVM)

```bash
./gradlew -PcoreOnly=true :core:jvmTest
```

Observação: `-PcoreOnly=true` exclui `:shared`, `:androidApp` e o alvo Android de `:core` para permitir testes JVM sem Android SDK; **não** valida compilação Android nem iOS.

### 2. Testes host e build debug Android (requer JDK 17, SDK 36 e rede)

```bash
./gradlew :core:jvmTest :core:testAndroidHostTest :shared:jvmTest :shared:testAndroidHostTest :androidApp:testDebugUnitTest :androidApp:assembleDebug
```

### 3. Alvos iOS e Xcode (pendente — requer macOS + Xcode)

```bash
./gradlew :shared:iosSimulatorArm64Test
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp \
  -destination "generic/platform=iOS Simulator" \
  CODE_SIGNING_ALLOWED=NO build
```

## Documentação da migração

- [Ambiente e versões observadas vs configuradas](docs/ENVIRONMENT.md)
- [Proveniência e baseline preservado](docs/PROVENANCE.md)
- [Matriz de paridade e arquitetura futura de extensões](docs/PARITY.md)
- [Decisões técnicas da migração](docs/DECISIONS.md)
- [Limitações conhecidas e pendências](docs/KNOWN_LIMITATIONS.md)
- [Relatório de testes E0–E2](docs/TEST_REPORT.md)
