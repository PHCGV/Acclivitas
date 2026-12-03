# Aplicativos nativos anteriores ao KMP

Os projetos originais foram preservados aqui por decisão confirmada em 03/12/2026. A implementação em desenvolvimento fica em [`../kmp/`](../kmp/README.md).

| Projeto | Conteúdo preservado |
| --- | --- |
| [`android/`](android/) | App Android original em Kotlin/Compose, domínio JVM, Room e recursos de conteúdo. |
| [`ios/`](ios/README.md) | App original em Swift/SwiftUI, núcleo Swift/SQLite e extensões de Tempo de Uso. |

Os diretórios foram movidos integralmente, incluindo arquivos locais ignorados pelo Git. Fontes, recursos e histórico são preservados; caches, builds, propriedades locais e assinatura continuam fora do commit.

O build Gradle de `kmp/` usa seus próprios módulos. `kmp/androidApp/` e `kmp/iosApp/` são as entradas de plataforma do KMP e permanecem no projeto ativo. A variante KMP `nativeDebug` também permanece ativa: seu nome identifica o controle Android real, não o aplicativo legado.

Os geradores em `tools/` ainda usam os cursos autorais em `legacy/android/app/src/main/assets/course/`; a bancada continua comparando as regras de `legacy/android/core/`. Essa dependência de autoria/comparação está explícita e não participa do build do aplicativo KMP. Não remova esses arquivos sem substituir seus consumidores.

Comandos a partir da raiz do repositório:

```sh
./legacy/android/gradlew -p legacy/android :core:test :app:testDebugUnitTest
swift test --package-path legacy/ios
```

O projeto Xcode legado conserva os caminhos relativos entre `legacy/ios/` e `legacy/android/`. Compilação Apple e validação em aparelhos exigem seus ambientes próprios. Documentos históricos conservam os caminhos da época; leia `android/` e `ios/` nesses registros como os projetos agora em `legacy/`.
