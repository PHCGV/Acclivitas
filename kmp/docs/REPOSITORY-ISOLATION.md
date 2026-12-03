# Separação dos projetos e registro KMP · 03/12/2026

Decisão confirmada pelo usuário em entrevista: utilizar a branch existente `refactor/kmp`, manter o KMP em `kmp/`, mover os apps originais para `legacy/android/` e `legacy/ios/` e preservar documentos e demais pastas em seus locais. O commit é local, sem envio ao GitHub.

## Limites

- KMP: módulos, fontes, recursos, migrações, testes, wrapper Gradle e entrada Xcode próprios.
- Legados: árvores originais Kotlin Android e Swift preservadas em `legacy/`. O histórico anterior permanece acessível no Git.
- Autoria e comparação: geradores de conteúdo e bancada apontam para os novos caminhos dos legados. O projeto Xcode legado mantém a relação relativa entre as duas árvores.
- Documentação: mapas ativos indicam os novos caminhos; relatórios históricos preservam o contexto da época.
- Alterações locais anteriores sem relação com este registro ficam fora do commit. Builds, caches, credenciais, propriedades locais, bancos privados, modelos/pesos e pacotes de distribuição não são adicionados.

As fontes externas exigidas pelos geradores e testes do KMP acompanham o commit, incluindo catálogo e recursos autorais da Liva, fontes curriculares e projetores. Isso preserva a reprodução a partir do Git sem incluir trabalhos independentes de interface, bancada ou mídia.

## Validação

O inventário antes da movimentação registrou 199 arquivos de fonte dos apps originais, todos conferidos por SHA-256 imediatamente após a mudança de diretório. O invólucro Swift de `kmp/iosApp/` não foi movido.

Verificação executada numa cópia isolada da árvore preparada para o commit, sem depender de alterações locais não incluídas:

| Verificação | Resultado |
| --- | --- |
| KMP core JVM / core Android host / shared JVM / app Robolectric | 54 + 54 + 101 + 85 = **294 testes**, zero falhas, erros ou ignorados |
| shared Android host | `NO-SOURCE`; não contabilizado como teste executado |
| APKs KMP debug e nativeDebug | Compilados offline; assinaturas verificadas |
| Node KMP | **7 testes** aprovados, currículo e quadros Liva |
| Geradores | 512 recursos curriculares, 7 pacotes candidatos, cursos FR/IT/DE e 7 bandeiras conferidos |
| Núcleo Kotlin legado via bancada | **26 testes** aprovados; `installDist` compilado e hash do comparador compatível |
| Bancada Python | **5 testes** do executor e **2 testes** de comparação aprovados |
| Swift/Xcode legado | Cinco caminhos de recursos e diretório de fixtures resolvidos estaticamente; sem compilação Apple |
| Preservação | Nenhum arquivo anterior ausente após mapear `android/` e `ios/` para `legacy/` |

O manifesto curricular mudou apenas os cinco caminhos de fonte `android/` para `legacy/android/`; os recursos pedagógicos e versões permaneceram idênticos. O inventário do índice foi inspecionado para excluir credenciais, builds, bancos, caches e pesos.

Comandos decisivos, a partir da raiz da cópia e com JDK 17, Android SDK 36 e caches locais configurados por variáveis de ambiente:

```sh
./kmp/gradlew -p kmp :core:jvmTest :core:testAndroidHostTest :shared:jvmTest :shared:testAndroidHostTest :androidApp:testDebugUnitTest :androidApp:assembleDebug :androidApp:assembleNativeDebug --offline --console=plain
node --test kmp/tests/*.cjs
node tools/build-kmp-curriculum.cjs --check
node tools/build-kmp-competency-candidates.cjs --check
node tools/build-android-courses.cjs --check
python3 tools/build-kmp-flags.py --check
./legacy/android/gradlew -p bench/baseline installDist :core:test --offline --console=plain
```

Limites encontrados fora da mudança: `tools/build-preview-course.cjs --check` falha por divergência antiga na primeira lição EN/A1; a mesma falha foi reproduzida na árvore do commit de origem `a9726cae`, antes da movimentação. A suíte web `learning-catalog.cjs` não iniciou porque Playwright não estava resolvível na cópia. Nenhuma dessas duas verificações foi declarada aprovada ou usada como aceite KMP.

A verificação de espaços das alterações aprovou fora de `legacy/android/`. Nos arquivos originais preservados, há avisos anteriores em duas licenças de fonte e no wrapper Windows com CRLF; seus bytes foram conservados.

Apple/Xcode, aparelhos físicos, voz real, leitores de tela e eficácia pedagógica não são validados por esta reorganização. Experimentos opcionais que leem evidências em `output/` continuam exigindo seus respectivos pacotes de pesquisa, preservados localmente.
