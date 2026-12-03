# Ambiente e Ferramentas · E0

Registro comparativo entre o estado **observado** no repositório de referência, as verificações já executadas pelo coordenador e a configuração em `kmp/`.

## Observado no coordenador e no baseline vs Configurado em `kmp/`

| Componente | Observado no baseline / coordenador | Configurado em `kmp/` | Referência / Observação |
| --- | --- | --- | --- |
| Branch e commit base | `refactor/kmp` @ `a9726cae02e35f3417214d91263d5d1ef19c1bad` (+ árvore suja) | Mesmo repositório; código isolado em `kmp/` | `output/kmp-migration-2026-11-27/baseline.json` |
| Wrapper Gradle | `gradlew`, `gradlew.bat` e `gradle-wrapper.jar` copiados de `android/` pelo coordenador | `gradle-9.5.0-bin.zip` com `distributionSha256Sum` fixado | Hashes: `gradlew` `734b3879d3501dce471cf0522d3bcbafe76873d9fc5129345b67fb43bd15e933`; `gradlew.bat` `57931b17dd228e5c24dac90e815d0bf82477e831a4618dfab4136f5446b42a9f`; `gradle-wrapper.jar` `81a82aaea5abcc8ff68b3dfcb58b3c3c429378efd98e7433460610fecd7ae45f`; `distributionSha256Sum` `553c78f50dafcd54d65b9a444649057857469edf836431389695608536d6b746` |
| Gradle e JDK em execução | `./kmp/gradlew --version` observou **Gradle 9.5.0** e **JDK 17**; prova RED inicial em `:core:jvmTest` registrou `30 tests, 1 failed`; suíte final E2 aprovou 88 testes (`31+31+15+11`) e build `:androidApp:assembleDebug` (`output/kmp-migration-2026-11-27/e2-final-verified.log`) | `jvmToolchain(17)` | Correção GREEN de `Budget.forDay` (`day > period`), persistência v2 e UI E2b verificadas localmente |
| AGP | `8.13.2` em `android/build.gradle.kts` | `9.3.1` (`com.android.application` e `com.android.kotlin.multiplatform.library`) | Plugin KMP atualizado para bloco `android { }` (`androidLibrary { }` deprecated em AGP 9.3.1), com `withHostTest {}` |
| Kotlin | `2.2.21` em `android/build.gradle.kts` | `2.4.21` | `org.jetbrains.kotlin.multiplatform` |
| Compilador Compose | `2.2.21` (`org.jetbrains.kotlin.plugin.compose`) | `2.4.21` (`org.jetbrains.kotlin.plugin.compose`) | Mesmo número de versão do Kotlin |
| Compose Multiplatform | `androidx.compose:compose-bom:2025.11.01` em `android/app/`; tentativa com `1.12.2` falhou metadata 37; `androidx.compose.ui:ui-android:1.11.2` inspecionado com `minCompileSdk=35`; grafo resolvido confirmou `org.jetbrains.compose.material3:material3:1.9.0` | `1.11.1` (`org.jetbrains.compose`, mapeado para Jetpack Compose `1.11.2`) + `compose-material3 = "1.9.0"` | `runtime`, `foundation`, `ui` e `material3` fixados explicitamente no catálogo (`libs.versions.toml`) |
| KSP | `2.2.21-2.0.4` em `android/build.gradle.kts` | `2.3.14` (`com.google.devtools.ksp`) | `:shared:kspAndroidMain` executou no build inicial (`output/kmp-migration-2026-11-27/kmp-android-initial.log`) |
| Room | `2.8.5` em `android/app/build.gradle.kts` | `2.8.5` estável (`androidx.room` + `room-runtime` + `room-compiler`) | Não copia guia alpha do Room 3; KSP ligado em `kspAndroid`, `kspIosArm64`, `kspIosSimulatorArm64` |
| SQLite KMP | SQLite Android + `CSQLite` no Swift (`ios/Package.swift`) | `2.7.1` (`androidx.sqlite:sqlite-bundled`) | Driver multiplataforma para Room KMP em `:shared` |
| Android SDK | `android/` usa `compileSdk = 36`; tentativa com CMP `1.12.2` falhou `:androidApp:checkDebugAarMetadata` exigindo 37; `sdkmanager` retornou `Failed to find package platforms;android-37` (exit 1) | `compileSdk = 36`, `targetSdk = 36`, `minSdk = 29` no catálogo e nos três módulos | Retornado para `compileSdk = 36` com CMP `1.11.1` (`ui-android:1.11.2` tem `minCompileSdk=35` em `output/kmp-migration-2026-11-27/compose-sdk-compatibility.json`); reteste aprovado em `output/kmp-migration-2026-11-28/host-final.log` |
| iOS Deployment Target | `17.4` (`ios/Configuration/Build.xcconfig`, `ios/Package.swift`) | `17.4` (`iosArm64`, `iosSimulatorArm64`, `IPHONEOS_DEPLOYMENT_TARGET = 17.4`) | Projeto Xcode presente em `kmp/iosApp/`; build e execução Apple pendentes sem Mac |
| Suporte Kotlinx (E1+) | `kotlinx-coroutines-android:1.10.2` (`android/app/`) | `coroutines 1.10.2`, `serialization 1.9.0`, `datetime 0.7.1` | `kotlinx-datetime:0.7.1` (`api`) e `kotlinx-serialization-core:1.9.0` (`implementation` + plugin `kotlin-serialization:2.4.21`) em `:core`; `kotlinx-coroutines-core/test` e `kotlinx-serialization-json:1.9.0` em `:shared` (compilação e testes JVM/Android host verificados; Apple pendente) |
| Target JVM em `:shared` (E2a) | Não existente na E0 | `jvm()` + `kspJvm` em `:shared` | Adicionado apenas para testes reais de persistência Room/SQLite em arquivos temporários isolados (`:shared:jvmTest`), sem app desktop |

## Isolamento de `-PcoreOnly=true`

- Quando `-PcoreOnly=true` é passado ao Gradle, `settings.gradle.kts` inclui somente `:core` e `core/build.gradle.kts` não aplica `core/android-library.gradle`.
- Isso permite executar `:core:jvmTest` sem Android SDK configurado, mantendo `:core` livre de dependências móveis.
- Esse modo **não** valida compilação Android nem iOS.

## Referências oficiais

- Compatibilidade Kotlin Multiplatform: <https://kotlinlang.org/docs/multiplatform/multiplatform-compatibility-guide.html>
- Compatibilidade e versionamento Compose Multiplatform: <https://kotlinlang.org/docs/multiplatform/compose-compatibility-and-versioning.html>
- Room KMP (estável 2.8.x): <https://developer.android.com/kotlin/multiplatform/room>
- Plugin Android KMP (`com.android.kotlin.multiplatform.library`): <https://developer.android.com/kotlin/multiplatform/plugin>

## Verificação de 28/11/2026

Mesma toolchain, sem atualização de dependências nesta rodada: `host-final.log` registra 96 tarefas executadas, 127 execuções de teste e APK debug aprovado. O ADB não encontrou dispositivo conectado. Swift Linux foi usado somente para parse sintático de `ContentView.swift`; não fornece SDK Apple nem valida o app iOS. Consulte [TEST_REPORT.md](TEST_REPORT.md).
