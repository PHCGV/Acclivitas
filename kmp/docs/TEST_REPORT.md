# Relatório de testes · KMP e Compose

## Expansão mobile dos sete cursos · 03/12/2026

Interface comum EN/ES/FR/IT/DE/JA/KO, A1–B2: trilha, preparação autoral, feedback, revisão persistida e resultado com tempo confirmado. Pré-requisitos/fundamentos, snapshots v1, respostas iniciais e concessão única preservados. Crítica UX/Motion/Features/Design Critic integrada; JA/KO mostram pergunta, pista/glosa/leitura autorais e detalhes completos. **372 testes host aprovados**, zero falhas/erros/ignorados (54+54+161+103), mais7 Node. APKs debug/nativeDebug0.0.5-ui/código6 compilados, identidades/assinaturas/533 recursos por APK conferidos. Somente o debug foi copiado para entrega, fora dos arquivos versionados.

Cobertura editorial permanece parcial:7 lições com vocabulário guiado e52 itens com consulta; contexto não foi convertido em tradução. Revisão humana, eficácia, voz/leitor/gesto físicos e Apple pendentes. Implementação validada sobre a base `9da353b5`, branch `refactor/kmp`, sem bases reais; commit e push autorizados posteriormente pelo usuário. [Escopo e evidências](MOBILE-CURRICULUM.md).

## Feedback bilíngue da primeira lição · 02/12/2026

Após análise crítica, pareceres UX/Motion e confirmação final em grilling: resultados em título/ícone, exemplo neutro INGLÊS/EN28sp/PT20sp, correspondências editoriais por unidade de sentido, explicação ligada à pergunta e **sublinhado discreto mantido pela escolha reaberta do usuário**. Cinco tarefas + alternativa de leitura, em acerto/erro/revisão. Formas alternativas válidas de Sam continuam explícitas; snapshots incompatíveis preservam o feedback original. Modelos novos não entram na questão antes da resposta.

**186 testes no host: 101 shared JVM +85 Android Robolectric/Compose; zero falhas, erros ou ignorados.** Os oito testes da primeira lição incluem consulta/modal/giro, dois temas, foco do status, fonte200/320dp, variante aceita de Sam e fala→revisão de leitura. Ensaio dirigido em classmate/assistant e vizinhos: toque no primeiro/último caractere abriu somente seu significado; não houve token dividido nesse recorte. A união geométrica de tokens que eventualmente se dividam permanece risco condicional, sem defeito reproduzido aqui.

APKs debug/nativeDebug compilados, versão0.0.4-ui/código5, identidades e assinaturas conferidas. Esta rodada não compilou/testou Apple nem executou o app em aparelho ou leitor falado real. Suíte host não prova fluidez física, anúncio único TalkBack nem eficácia pedagógica.

Comandos na raiz FJ, JAVA_HOME=/usr/lib/jvm/java-17-temurin-jdk, ANDROID_HOME=$PWD/.tooling/android-sdk, GRADLE_USER_HOME=$PWD/.tooling/kmp-gradle:

```bash
./kmp/gradlew -p kmp :shared:jvmTest :androidApp:testDebugUnitTest :androidApp:assembleDebug :androidApp:assembleNativeDebug --console=plain
./kmp/gradlew -p kmp :androidApp:testDebugUnitTest --console=plain
```

A segunda execução acrescenta o teste dirigido de palavras longas, sem mudanças posteriores no runtime dos APKs. Totais contam cada suíte final uma vez, sem somar reexecuções. Evidências: workspace coordenador feedback-hierarquia-2026-12-02/, repasse compartilhado repasses/coordenador/2026-12-02-feedback-hierarquia/. [Entendimento e aceites](../../tasks/kmp-competencias/feedback-hierarquia-grill.md).

## Piloto A1 com MiroFish · 01/12/2026

Três regressões corrigidas: glossário e fragmentos na preparação e na ajuda, situação do próprio modelo de fala e contexto antes de responder à lacuna. Casos reproduzidos na fonte HTML, no exportador, no Kotlin e em testes Compose do italiano em tema claro e escuro com fonte a 200%. Os derivados curriculares foram regenerados. Os IDs e o conteúdo das 12.600 atividades, versões dos cursos, snapshots, migrações e regras de saldo/bônus foram preservados.

Execução final com 143 tarefas refeitas: **255 testes no host**, zero falhas, erros ou ignorados (54 core JVM + 54 core Android host + 76 shared JVM + 71 Android Robolectric/Compose). **29 testes Node** passaram. A auditoria de fonte examinou 4.600 atividades, 927 preparações e 1.203 práticas preparatórias, sem ocorrências dos padrões que verifica. APKs `debug` e `nativeDebug` compilados, com manifesto do currículo conferido. [Log Gradle](../../output/kmp-mirofish-a1-2026-12-01/final-rerun-integrated.log) · [log Node](../../output/kmp-mirofish-a1-2026-12-01/final-node.log) · [resumo](../../output/kmp-mirofish-a1-2026-12-01/summary.json).

A simulação pareada de EN/IT/JA/KO usou 12 memórias fechadas, repositório de produção e bancos temporários. Todos fizeram a prova escrita de 30 itens, com 63 recombinações rastreáveis e 297 abstenções no braço corrigido. Nenhum chegou ao fim da primeira unidade. As 15 reaberturas preservaram progresso nos estados exercitados. As correções visuais têm testes Compose separados. Revisão editorial C7, fala/escuta real, Android físico e Apple seguem pendentes. [Resultados e capturas](../../output/kmp-mirofish-a1-2026-12-01/reports/RELATORIO.md) · [autorrevisão](../../output/kmp-mirofish-a1-2026-12-01/review.md).

## Catálogo C1–C8 · fechamento técnico no host · 01/12/2026

C1–C6/C8 concluídos no host; C7 preparado, sem aprovação humana. Catálogo: sete idiomas, 504 unidades, 2.520 lições, 12.600 atividades, sete fundamentos e 1.344 produções guiadas B1/B2; 512 JSONs. Fonte/exportação conferidos; 14.455 registros de revisão com hash permanecem pendentes (não são 14.455 exercícios novos). [Resumo verificável](../../output/kmp-catalogo-c1-c8-2026-12-01/summary.json), [matriz C1](../../output/kmp-catalogo-c1-c8-2026-12-01/C1-PARIDADE.md), [autorrevisão](../../output/kmp-catalogo-c1-c8-2026-12-01/review.md).

| Execução por alvo | Testes | Falhas / erros / ignorados |
| --- | ---: | --- |
| Core JVM | 54 | 0 / 0 / 0 |
| Core Android host | 54 | 0 / 0 / 0 |
| Shared JVM | 66 | 0 / 0 / 0 |
| Android Robolectric/Compose | 69 | 0 / 0 / 0 |
| Total de execuções por alvo | 243 | 0 / 0 / 0 |

Os totais contam as suítes finais uma vez por alvo, sem somar reexecuções focais. XMLs preservados em `output/kmp-catalogo-c1-c8-2026-12-01/test-results/`. A execução integral anterior desta mesma tarefa refez 143 tarefas; o fechamento após novos testes executou 7 tarefas e reaproveitou 136 atualizadas, `BUILD SUCCESSFUL in 1m 33s`. Código de saída 0; [log final](../../output/kmp-catalogo-c1-c8-2026-12-01/resume/c8-close-integrated.log). A ação interrompida foi conferida concluída (`c5-writing-complete-ui.log`, sucesso em 1m25s) antes de qualquer nova execução. Teste adicional C6 passou após corrigir referência de campo no próprio teste (`drafts` → `currentDraft`); tentativa inválida preservada no log de compilação.

Comando final, na raiz FJ:

```bash
GRADLE_USER_HOME="$PWD/.tooling/kmp-gradle" \
ANDROID_HOME="$PWD/.tooling/android-sdk" \
JAVA_HOME=/usr/lib/jvm/java-17-temurin-jdk \
./kmp/gradlew -p kmp :core:jvmTest :core:testAndroidHostTest \
:shared:jvmTest :androidApp:testDebugUnitTest \
:androidApp:assembleDebug :androidApp:assembleNativeDebug \
--no-daemon --console=plain
```

Verificações auxiliares desta tarefa, código 0: `node tools/build-kmp-curriculum.cjs --check`, `python3 tools/build-kmp-flags.py --check`, `node --test kmp/tests/catalog-audit.cjs kmp/tests/curriculum-export.cjs kmp/tests/liva-frames.cjs` (4/4) e `node tools/audit-kmp-catalog.cjs output/kmp-catalogo-c1-c8-2026-12-01/audit`. Logs de export/flags/C1/Node preservados na pasta da rodada; não são contagens das rodadas E4/E5 anteriores.

Aceites exercitados:

- C1/C2: auditoria de fontes/versões/IDs; hash de unidade/fundamentos antes de carregar; erro recuperável sem fallback de idioma; atualização de curso/plano preserva sessão/preparação congeladas e não reaproveita avanço incompatível. Curso e identidades de lição preservados; 34 unidades JA/KO receberam auxílios de leitura já existentes na fonte e novos hashes de plano.
- C3: composição real `LocalStudyCatalog` com baralhos, seleção dos sete idiomas nos quatro níveis e recriação; trilhas B2, ausência de recurso e tentativa de recuperação. Não se usa a amostra EN como prova do catálogo real.
- C4/C5: uma unidade completa por idioma/nível (28 combinações), lições/checkpoint, erro/acerto, preparação, produção e retomada no repositório. UI: avaliação nos sete idiomas; JA/KO percorrem 56/33 práticas pela interface antes da avaliação. Fixtures congeladas de 28 questões verificam referência/aceitas/equivalentes na regra real, sem aprovação linguística humana.
- Aplicação de unidade: prompt/modelo/rubrica preservados de EN/ES (72 por idioma); fluxo e persistência próprios após conclusão, com perfil/hash e sem sessão/nota/bônus. As outras fontes não possuem esse campo; suas produções guiadas B1/B2 continuam preservadas.
- C6: revisão com cinco IDs distintos e vencidos prioritários no idioma/nível; não retoma A1 como A2. Snapshot/rascunho resistem à troca de seleção/data/reabertura. Falha injetada em banco temporário na gravação do bônus reverte resposta/progresso/saldo; nova tentativa e repetição concedem uma única vez.
- C8/UI: 43 capturas da composição real copiadas para a rodada; inspeção de seletor/trilhas, preparo/avaliação, conclusões de escrita, aplicação e falha. Escuro/texto 200% cobrem seletor/trilha e aplicação; salvar/recriar preserva texto/rubrica. [Painel de inspeção](../../output/kmp-catalogo-c1-c8-2026-12-01/capture-review.jpg). Autorrevisão em duas passagens, sem alegar revisão independente.

APKs preservados em `output/kmp-catalogo-c1-c8-2026-12-01/apks/`; identidade por `aapt2 dump badging`, bytes do manifesto curricular no APK conferidos contra o pacote fonte:

- `debug`: package: name='br.com.acclivitas.prototype' versionCode='3' versionName='0.0.2-ui' platformBuildVersionName='16' platformBuildVersionCode='36' compileSdkVersion='36' compileSdkVersionCodename='16'; 80,264,198 bytes; SHA-256 `c4aadf9a4c8e20998c573dd37b1124416a35797c03a3b3e011d8bfab13eea950`.
- `nativeDebug`: package: name='br.com.acclivitas.prototype.native' versionCode='3' versionName='0.0.2-ui-native' platformBuildVersionName='16' platformBuildVersionCode='36' compileSdkVersion='36' compileSdkVersionCodename='16'; 80,263,971 bytes; SHA-256 `83348d0c1fb58d2d4e1e35ae3cc596b1cc6ce82d1e864e1406123ad939340876`.

Limites: Linux, SDK local/adb disponível e zero aparelhos Android autorizados conectados; sem `xcodebuild`. Nenhuma instalação. Fontes Apple de hashing ainda sem compilação; fala real, desempenho físico, TalkBack/VoiceOver e C9 pendentes. C7a/C7b e marco editorial dependem de revisão humana rastreável; zero aprovações até aqui. Avisos de API de teste depreciada e ImageDecoder do host foram preservados nos logs; não impediram os testes/asserts nem os builds.

`refactor/kmp` preservada; baseline original e de retomada incluem não rastreados. Nenhum caminho anterior de status foi perdido; inventário final: 274 grupos locais. Sem commit, limpeza/restauração, checkout, publicação, bases reais, instalação ou mudança de runtime. E6 não foi reimplementada.


Registro consolidado das verificações executadas localmente no Linux sobre o projeto isolado `kmp/`.

## E5 · gate de movimento reduzido e Liva · 01/12/2026 · rodada adicional

O gate de animação foi centralizado em `LivaMotionState.permitsAnimation(visible)` e passou a exigir simultaneamente visibilidade, foreground e movimento permitido. O teste compartilhado verifica que redução de movimento, componente oculto e app em background mantêm o recurso estático; ao habilitar movimento em foreground, o player retorna o primeiro quadro.

- Teste focal: `:shared:jvmTest --tests br.com.acclivitas.prototype.shared.presentation.LivaPlaybackTest` — aprovado.
- Verificação afetada final com `--rerun-tasks`: `:shared:jvmTest` 52 e `:androidApp:testDebugUnitTest` 58 — **110 execuções, 0 falhas/erros/ignorados**.
- `:androidApp:assembleDebug` e `:androidApp:assembleNativeDebug` concluídos; identidades continuam `br.com.acclivitas.prototype` (`0.0.2-ui`) e `br.com.acclivitas.prototype.native` (`0.0.2-ui-native`), compileSdk 36. Hashes e comandos em `output/kmp-gpt-implementation-2026-11-28/2026-12-01-e5-motion-gate/summary.json`.
- Isso é validação comum/JVM + Robolectric no host e compilação Android. O gate físico de TalkBack/desempenho não foi executado (`adb` indisponível); Apple/VoiceOver não foram compilados (`xcodebuild` indisponível). A revisão editorial humana E4 não pertence a esta fatia e segue pendente.

## Continuidade E4/E5 no host · 01/12/2026 · rodada adicional

Esta rodada ampliou a prova de produção guiada aos sete idiomas e a cobertura E5 dos recursos animados realmente empacotados. Não altera o estado de E3 físico/Apple nem equivale a revisão linguística independente.

- **E4:** um exercício de produção B1 por idioma (`en`, `es`, `fr`, `it`, `de`, `ja`, `ko`) exige reflexão para avançar; depois de avançar, saldo, sessão, conclusão e bônus continuam intactos. Um teste estrutural percorre as 1.344 produções autorais B1/B2 e confere fase, presença de instrução e ausência em checkpoints. A checagem do export confirma 512 recursos, 7 idiomas, 504 unidades e 12.600 atividades. O teste de catálogo percorre respostas aceitas/equivalentes de todas as atividades; revisão editorial humana item a item não foi realizada.
- **E5/Liva:** o teste Android lê o manifesto empacotado e abre os **1.044 PNGs** dos 34 clipes (17 estados × 2 variantes), verificando dimensões 320 × 320 e a presença dos 34 fallbacks WebP. O Node também confere fontes, catálogo, duração e todos os quadros. A galeria Compose percorreu os 17 rótulos, trocou 3D/2D e preservou saldo/sessão/bônus; capturas 3D e 2D inspecionadas. Os testes JVM já exercitam pausa, retomada estática e loop do estado Repouso.

| Tarefa | Execuções | Falhas / erros / ignorados |
| --- | ---: | ---: |
| `:core:jvmTest` | 54 | 0 / 0 / 0 |
| `:core:testAndroidHostTest` | 54 | 0 / 0 / 0 |
| `:shared:jvmTest` | 51 | 0 / 0 / 0 |
| `:androidApp:testDebugUnitTest` | 58 | 0 / 0 / 0 |
| **Total** | **217** | **0 / 0 / 0** |

Logs finais: [Gradle](../../output/kmp-gpt-implementation-2026-11-28/2026-12-01-e4-e5-followup/final-integrated.log) e [export/Node](../../output/kmp-gpt-implementation-2026-11-28/2026-12-01-e4-e5-followup/final-node.log). Capturas: [Liva 3D](../../output/kmp-gpt-implementation-2026-11-28/2026-12-01-e4-e5-followup/liva-gallery-3d-360.png) e [Liva 2D](../../output/kmp-gpt-implementation-2026-11-28/2026-12-01-e4-e5-followup/liva-gallery-2d-360.png). Ambos APKs foram recompilados. Teste físico de TalkBack/VoiceOver e validação iOS continuam pendentes; sem aparelho Android, Mac ou Xcode nesta máquina.

## Continuidade E3 Android + aceites E4/E5 no host · 01/12/2026

Esta rodada fechou aceites de E3 Android no host e fatias de paridade E4/E5, sem reinstalar ou alterar o projeto original. Os testes afetados foram reexecutados com `--rerun-tasks`; os dois APKs foram compilados no host. A rodada não conclui E3 físico/Apple nem E4/E5 integral.

- **E3:** testes de retorno único recusam autorização emitida antes de o foco começar; autorização do dia anterior expira ao cruzar o dia e reinicializa o orçamento diário; o serviço não debita durante foco ativo e reavalia o foreground ao término de foco na virada da meia-noite. A suíte existente continua exercitando autorização e revogação, ciclo de vida, bloqueio, lacunas de observação, IME e `VerifyLaunch`.
- **E4:** fixture de equivalências EN/ES extraída de `design/acclivitas/previews/tres-direcoes/data.js` confere IDs, locale, resposta de referência, aceitas, equivalentes e `StudyRules`; o catálogo completo também valida as respostas equivalentes. Teste de produção authored exige reflexão e avança apenas progresso guiado, sem avaliação ou bônus.
- **E5:** trilha coreana usa a ilustração HTML byte a byte (`curriculum_path.png`, SHA-256 `32c6d03ba9774ae13dbdd8ae849b402adce5f9df9e636af4c28c9d9b5bd2ae8b`), mantém revisão e continuação depois das unidades; o teste Compose verifica navegação e composição `ㅎ + ㅏ → 하`, `ㅎ + ㅗ → 호` sem sessão, débito ou bônus. `HangulSyllableComposer` cobre combinação de jamo inicial/vogal/final e entradas inválidas.

| Tarefa | Execuções | Falhas / erros / ignorados |
| --- | ---: | ---: |
| `:core:jvmTest` | 54 | 0 / 0 / 0 |
| `:core:testAndroidHostTest` | 54 | 0 / 0 / 0 |
| `:shared:jvmTest` | 49 | 0 / 0 / 0 |
| `:androidApp:testDebugUnitTest` | 56 | 0 / 0 / 0 |
| **Total** | **213** | **0 / 0 / 0** |

Log da execução final: [final-integrated.log](../../output/kmp-gpt-implementation-2026-11-28/2026-12-01-e3-e4-e5/final-integrated.log). As capturas inspecionadas estão em [curriculum-ko-trail-e5-390.png](../../output/kmp-gpt-implementation-2026-11-28/2026-12-01-e3-e4-e5/curriculum-ko-trail-e5-390.png) e [curriculum-ko-hangul-builder-e5-390.png](../../output/kmp-gpt-implementation-2026-11-28/2026-12-01-e3-e4-e5/curriculum-ko-hangul-builder-e5-390.png). A captura e os testes Compose são Robolectric no host, não validação de acessibilidade física.

- **APKs (`aapt2 dump badging`):** debug `br.com.acclivitas.prototype`, versionCode `3`, versionName `0.0.2-ui`, compileSdk `36`, SHA-256 `be217767b1be131bc20318ac91139bd60bee36da60cacb75079034de0fb0191e`; nativeDebug `br.com.acclivitas.prototype.native`, versionCode `3`, versionName `0.0.2-ui-native`, compileSdk `36`, SHA-256 `f7487852a7a32895eed30a1ce86c532be99547a13719da91e8a4e92afe509c6d`.
- **Conteúdo:** `node tools/build-kmp-curriculum.cjs --check` conferiu 512 recursos, 7 idiomas, 504 unidades e 12.600 atividades; `node --test kmp/tests/curriculum-export.cjs kmp/tests/liva-frames.cjs` aprovou 2/2.
- **Gates pendentes:** `adb` não está instalado/conectado e não há confirmação de Mac/Xcode. A validação física Android (incluindo TalkBack, permissão real, BAL/OEM, Doze e ciclo de vida) e Apple/iOS permanecem pendentes. E4 expansão/revisão e E5 integral não são declarados concluídos.

## Rodada de consolidação E6 (Android host) · 29/11/2026

Consolidados os aceites de E6 (voz local e baralhos `.apkg`/mídia local/AnkiWeb) no host Android. Durante a execução integrada foram reproduzidas e corrigidas duas regressões na interface/testes de shell (`App.kt` passando `"Lição"` em vez do título da lição na escolha de sessão e `AcclivitasShellAndParityUiTest` ainda esperando `"Explorar AnkiWeb"` desabilitado após a ligação do navegador do sistema em `MainActivity.kt`). Também foram adicionados 3 testes de aceite E6 (`ApkgImporterTest` cobrindo HTML ativo/mídia remota e limite de >50 mil cards; `DeckImportIntegrationTest` cobrindo mapeamento de campos e rejeição de campo inválido).

| Tarefa | Execuções | Falhas / erros / ignorados |
| --- | ---: | --- |
| `:core:jvmTest` | 54 | 0 / 0 / 0 |
| `:core:testAndroidHostTest` | 54 | 0 / 0 / 0 |
| `:shared:jvmTest` | 42 | 0 / 0 / 0 |
| `:androidApp:testDebugUnitTest` | 54 | 0 / 0 / 0 |
| **Total** | **204** | **0 / 0 / 0** |

Log completo em [e6-host-integrado-2026-11-29.log](../../output/kmp-gpt-implementation-2026-11-28/e6-host-integrado-2026-11-29.log) e resumo JSON em [e6-host-integrado-summary-2026-11-29.json](../../output/kmp-gpt-implementation-2026-11-28/e6-host-integrado-summary-2026-11-29.json).

- **Verificações auxiliares (Node):** `node tools/build-kmp-curriculum.cjs --check` (512 recursos KMP, 7 idiomas, 504 unidades, 12.600 atividades) e `node --test kmp/tests/curriculum-export.cjs kmp/tests/liva-frames.cjs` (2 testes aprovados, 0 falhas).
- **APKs recompilados e conferidos por `aapt2` (sem aparelho físico conectado em `adb devices -l`):**
  - `kmp/androidApp/build/outputs/apk/debug/androidApp-debug.apk`: `80.152.952` bytes, SHA-256 `dba24160c1f228237d876c4da25fe45b34516917c8028c79bbf98a2d56d583a7`, `br.com.acclivitas.prototype`, `versionCode='3'`, `versionName='0.0.2-ui'`, `compileSdkVersion='36'`.
  - `kmp/androidApp/build/outputs/apk/nativeDebug/androidApp-nativeDebug.apk`: `80.152.820` bytes, SHA-256 `81a4700ab69b5ebfd3b0b4ddeecd16a258e2a1b08a749df06cd2ae205a94001a`, `br.com.acclivitas.prototype.native`, `versionCode='3'`, `versionName='0.0.2-ui-native'`, `compileSdkVersion='36'`.
- **Capturas Robolectric inspecionadas:** `deck-import-preview-390.png`, `deck-self-rating-390.png`, `baralhos-390.png`, `baralhos-escuro-font200.png`, `escolha-390.png` e `voice-confirmation-fake-port-390.png` em `kmp/androidApp/build/reports/kmp-screenshots/`.
- **Limitações mantidas:** sem Mac/Xcode (alvos iOS não compilados/testados; `swiftc` não instalado), sem aparelho Android conectado (`adb devices -l` vazio) e testes de fala na UI executados com gateways falsos.

## Rodada E3 host (E3-01..E3-06) + Auditoria E4-01 · 28/11/2026

Implementados os contratos comuns (`core/monitor`), Room v3 + livro-razão atômico (`E3-02`/`E3-04`), gateway/seletor Android (`E3-03`), `AcclivitasAccessibilityService` (`E3-05`), `RestrictionActivity` + `VerifyLaunch` -> `GLOBAL_ACTION_HOME` fallback (`E3-06`) e inventário `E4-01` (sem ativação de cursos integrais). Apple (`E3-07..E3-09`) e validação física (`E3-10`) permanecem pendentes (sem Mac e sem aparelho Android conectado em `adb devices -l`).

| Tarefa | Execuções | Falhas / erros / ignorados |
| --- | ---: | --- |
| `:core:jvmTest` | 51 | 0 / 0 / 0 |
| `:core:testAndroidHostTest` | 51 | 0 / 0 / 0 |
| `:shared:jvmTest` | 30 | 0 / 0 / 0 |
| `:androidApp:testDebugUnitTest` | 35 | 0 / 0 / 0 |
| **Total** | **167** | **0 / 0 / 0** |

Contagens extraídas dos XMLs de teste em [e3-final-test-summary.json](../../output/kmp-e3-2026-11-28/e3-final-test-summary.json). Nota: `:core:jvmTest` e `:core:testAndroidHostTest` executam os mesmos 51 casos de núcleo em JVM e Android host; `:shared:testAndroidHostTest` permanece `NO-SOURCE`.

- **Novos casos adicionados e aprovados:**
  - `:core` (`AppleThresholdRulesTest`, `ReturnPermitRulesTest`): limiar cumulativo Apple idempotente, rollback/troca de geração/revisão, ciclo e expiração/revogação de `ReturnPermit`.
  - `:shared` (`ScreenTimeGatewayTest`, `NativeMonitorLedgerTest`, `PrototypeGraphTest`): isolamento de bancos `acclivitas-prototype.db` vs `acclivitas-native-prototype.db`, migrações Room `1 -> 3` e `2 -> 3`, 6 escritas concorrentes em `consumeObservedInterval`, epoch monotônico em reconexão, `ReturnPermit` consumido antes da abertura e tratamento de falha/revogação sem re-conceder bônus.
  - `:androidApp` (`AndroidMonitorServiceTest`, `AndroidMonitorIntegrationTest`): estados `DISABLED` / `ENABLED_DISCONNECTED` / `CONNECTED` / `UNAVAILABLE`, filtro de pacotes protegidos + IME, ignora teclado durante uso em primeiro plano, preserva saldo sob tela bloqueada (`KeyguardManager`/`PowerManager`), mantém `nativePolicy.active` após `onInterrupt`, aciona `RestrictionActivity` ao zerar saldo, cai em `GLOBAL_ACTION_HOME` sem `onResume` (`VerifyLaunch`) e conclui estudo em UI nativa consumindo retorno único uma só vez.
- **APKs conferidos por `aapt2` (sem instalação física):**
  - `kmp/androidApp/build/outputs/apk/debug/androidApp-debug.apk`: `br.com.acclivitas.prototype`, `versionCode=3`, `versionName=0.0.2-ui`, `minSdkVersion=29`, `targetSdkVersion=36`, SHA-256 `20afbcfb15e72ec272aec36e7b9c0fb0e54ef7056ae560664f0d3a0fe505ee16`.
  - `kmp/androidApp/build/outputs/apk/nativeDebug/androidApp-nativeDebug.apk`: `br.com.acclivitas.prototype.native`, `versionCode=3`, `versionName=0.0.2-ui-native`, `minSdkVersion=29`, `targetSdkVersion=36`, SHA-256 `e9dd22fbb8b57b442b7d07c4db877e88d694811ada4838aa5c2c77b2704e294d`.
- **Inventário E4-01:** registrado em [E4-INVENTORY.md](E4-INVENTORY.md) e [e4-inventory.json](../../output/kmp-e3-2026-11-28/e4-inventory.json), sem alterar nenhum arquivo original.

## Rodada visual HTML → Compose · 28/11/2026

As principais telas foram alinhadas à direção HTML, com as capacidades reais da amostra. [Escopo e decisões](UI-HTML-PARITY.md). O controle continua simulado e o iOS continua sem compilação Apple.

| Tarefa | Execuções | Falhas / erros / ignorados |
| --- | ---: | --- |
| `:core:jvmTest` | 48 | 0 / 0 / 0 |
| `:core:testAndroidHostTest` | 48 | 0 / 0 / 0 |
| `:shared:jvmTest` | 21 | 0 / 0 / 0 |
| `:androidApp:testDebugUnitTest` | 30 | 0 / 0 / 0 |
| **Total** | **147** | **0 / 0 / 0** |

O [log final](../../output/kmp-html-parity-2026-11-28/ui-delivery.log) registra a reexecução completa com `--rerun-tasks`. [XMLs, contagens e hashes](../../output/kmp-html-parity-2026-11-28/ui-delivery-summary.json). O total conta as mesmas regras comuns em JVM e Android host separadamente; shared Android host sem fontes não acrescenta casos.

- Cobertura nova: navegação sem criar sessão ou conceder saldo, aparência persistida/recriada e fallback de dados inválidos, preservação de sessão/rascunho ao mudar aparência, revisão sem concluir lição, meta da amostra baseada na conclusão real e persistente, barra Redes sem seleção, rodapé sem sobrepor alternativas e carregamento dos recursos reais.
- [APK Android 0.0.2-ui, código 3](../../output/kmp-html-parity-2026-11-28/ui-delivery.apk): 38155809 bytes; SHA-256 `5470e4d090ae6f98a36743ed65d342a11ca0c7822ab2241c632a550f1fe54f0f`. Identidade isolada `br.com.acclivitas.prototype`, minSdk 29 e target/compileSdk 36. Nenhuma instalação.
- 32 [capturas do host](../../output/kmp-html-parity-2026-11-28/ui-delivery-captures/), com 390 × 844 e 360 × 800, duas variantes, escuro e texto 200%. [Inspeção visual Codex](../../output/kmp-html-parity-2026-11-28/visual-review.json).
- 23 recursos Compose no APK conferidos byte a byte. Correção histórica: o APK E3a.1 não tinha entradas de Compose Resources; presença de fontes no projeto não demonstrava empacotamento.
- Ocorrência anterior preservada: `ui-release.log` teve um timeout isolado no teste de falha de rascunho; `draft-race-probe` passou 12 testes com cenário controlado e a suíte completa acima passou. Hipótese de perda de banner não reproduzida, sem alteração de produto para hipótese não confirmada; [diagnóstico e limite](../../output/kmp-html-parity-2026-11-28/draft-diagnosis.json).
- [Revisão e fechamento](../../output/kmp-html-parity-2026-11-28/FINAL.md) distinguem inspeção estática, execução no host e gates pendentes. Domínio, banco/repositório e 1.256 arquivos originais preservados.

## Rodada histórica E2/E3a.1 · 28/11/2026

Fontes congeladas em [code-final-manifest.json](../../output/kmp-migration-2026-11-28/code-final-manifest.json), com diff contra o baseline que inclui arquivos não rastreados. [Revisão independente](../../output/kmp-migration-2026-11-28/code-review.result.json) e [parecer Codex do código](../../output/kmp-migration-2026-11-28/code-final-review.json) aprovam somente E2 host e E3a.1.

| Tarefa | Execuções | Falhas / erros / ignorados |
| --- | ---: | --- |
| `:core:jvmTest` | 48 | 0 / 0 / 0 |
| `:core:testAndroidHostTest` | 48 | 0 / 0 / 0 |
| `:shared:jvmTest` | 17 | 0 / 0 / 0 |
| `:androidApp:testDebugUnitTest` | 14 | 0 / 0 / 0 |
| **Total** | **127** | **0 / 0 / 0** |

Os mesmos 48 casos comuns rodam em JVM e Android host; o total representa execuções, não casos únicos. `:shared:testAndroidHostTest` retornou `NO-SOURCE` e não soma testes. O [log final](../../output/kmp-migration-2026-11-28/host-final.log) registra `BUILD SUCCESSFUL`, com 96 tarefas reexecutadas (`--rerun-tasks`), incluindo `:androidApp:assembleDebug`. XMLs e contagens estão em [host-final-test-summary.json](../../output/kmp-migration-2026-11-28/host-final-test-summary.json).

### Mudanças verificadas

- **R1:** sessão Normal expirada durante digitação volta para Hoje por Back ou menu, sem refresh prévio, preservando histórico e sem resposta ou bônus extra; falha de gravação em sessão válida mantém campo e tentativa de recuperação.
- **R2:** renovação de `35:00` para `30:00` não anuncia desconto de `05:00`; a mensagem usa a decisão de foco atual.
- **R4:** erro de refresh separado de inicialização, limpo em sucesso/dispensa; dois testes de grafo com banco temporário.
- **E3a.1:** 17 casos comuns novos cobrem consumo limitado ao saldo, idempotência por cursor, sequência/epoch, perfil/geração/revisão, sobreposição, foco/pausa/tela, reconexão, intervalos desconhecidos, rollback e overflow. Não demonstram persistência atômica do cursor nem observação física.
- Provas RED: 17 falhas novas no core, três na UI e duas no grafo antes das implementações, em [red-test-summary.json](../../output/kmp-migration-2026-11-28/red-test-summary.json). Os testes antigos de recuperação foram sincronizados com a condição mensagem + botão de retry, mantendo timeout e asserções; [diagnóstico](../../output/kmp-migration-2026-11-28/debugging-note.json).

### Artefatos e limites desta rodada

- [APK E3a](../../output/kmp-migration-2026-11-28/e3a-prototype.apk) — 36.590.171 bytes; SHA-256 `4d01c8c4ccc87d7a76ef8009f4ebc0b599c4f786cb302fcb8beff836ee4244d5`. Identidade `br.com.acclivitas.prototype`, versão `0.0.1-e2` / código 2, minSdk 29, target/compileSdk 36, conferidos por `aapt2`; a jornada visível continua E2 simulada. Nenhuma instalação.
- Quatro [capturas Robolectric](../../output/kmp-migration-2026-11-28/host-final-screenshots.json), incluindo tema claro e escuro com texto 200%; inspeção visual pelo Codex.
- **R3 (iOS):** grafo único por processo e refresh ao voltar ao primeiro plano revisados estaticamente. `swiftc -frontend -parse` aprovou apenas a sintaxe de `ContentView.swift` no Linux; [evidência e hash](../../output/kmp-migration-2026-11-28/swift-syntax-parse.json). Sem typecheck de SwiftUI/Shared, conferência do símbolo exportado, framework, Xcode, assinatura ou execução Apple.
- Android: testes de UI no host com `AndroidSQLiteDriver`; driver de produção empacotado e exercitado no JVM, sem aparelho Android conectado. Sem bloqueio real, TalkBack físico ou benchmark.
- Banco continua v2; cursor e autorização nativa ainda não são persistidos/conectados. [Próximos contratos](E3-CONTROL.md).
- Preservação de 1.256 arquivos protegidos conferida na revisão Codex; nenhuma troca de branch, commit, instalação ou publicação.

## Registro histórico de 27/11/2026

Os números e artefatos abaixo pertencem à rodada anterior; não são a contagem atual.

## 1. Resumo dos resultados observados

| Escopo | Tarefa Gradle | Executados | Falhas | Erros | Ignorados | Log de evidência |
| --- | --- | ---: | ---: | ---: | ---: | --- |
| Domínio comum (JVM) | `:core:jvmTest` | 31 | 0 | 0 | 0 | `output/kmp-migration-2026-11-27/e2-final-verified.log` |
| Domínio comum (Android Host) | `:core:testAndroidHostTest` | 31 | 0 | 0 | 0 | `output/kmp-migration-2026-11-27/e2-final-verified.log` |
| Persistência Room KMP + datas (JVM) | `:shared:jvmTest` | 15 | 0 | 0 | 0 | `output/kmp-migration-2026-11-27/e2-final-verified.log` |
| UI Compose + fluxo + rascunhos (Robolectric) | `:androidApp:testDebugUnitTest` | 11 | 0 | 0 | 0 | `output/kmp-migration-2026-11-27/e2-final-verified.log` |
| Build APK de depuração | `:androidApp:assembleDebug` | — | — | — | — | `output/kmp-migration-2026-11-27/e2-final-verified.log` |

- **Total executado na rodada final E2:** 88 testes (`31 + 31 + 15 + 11`), 0 falhas, 0 erros, 0 ignorados.
- **Baselines originais executados no início da migração:** 26 testes Kotlin JVM (`android/core`) e 8 testes Swift Linux (`ios/Package.swift`), todos aprovados sem alterar os originais.
- **Preservação do repositório original:** verificada via `output/kmp-migration-2026-11-27/verify-baseline.py` (1.256 arquivos originais intactos na branch `refactor/kmp`).

## 2. Artefatos gerados e conferidos

- **APK protótipo E2:** `output/kmp-migration-2026-11-27/e2-prototype.apk` (`36.540.901` bytes, SHA-256 `d2792a874c30096df3df022cae35e9d2472a817b5fd9bd9ba1c4c71f92777545`).
  - Conferido via `aapt2 dump badging`: `package: name='br.com.acclivitas.prototype' versionCode='2' versionName='0.0.1-e2'`, `compileSdkVersion='36'`.
- **Capturas Robolectric (`Canvas` nativo em `sdk = 34`, `pt-rBR-w360dp-h800dp`):** salvas em `kmp/androidApp/build/reports/kmp-screenshots/` e copiadas para `output/kmp-migration-2026-11-27/e2-screenshots/`:
  - `home-claro.png`
  - `feedback-claro.png`
  - `resultado-claro.png`
  - `home-escuro-font200.png` (tema escuro + escala de fonte `2.0x`)

## 3. Cobertura verificada em E1 e E2

- **Regras de domínio (`:core`):** correção determinística, normalização Unicode NFKC, proteção contra retrocesso de data (`Budget.forDay` renova apenas quando `day > period`), concessão e teto (6 bônus), foco mínimo de 15 min para criação (`FocusWindow.create`) e restauração de janelas históricas curtas (`FocusWindow.restore`).
- **Persistência Room KMP v2 (`:shared`):** snapshot imutável da sessão, `useWriterConnection` + `immediateTransaction`, idempotência sob concorrência em duas instâncias no mesmo arquivo SQLite, seleção explícita por modo (`active_sessions`), rascunhos (`session_drafts`) e smoke test de migração `1 -> 2` a partir do esquema exportado `1.json` com `BundledSQLiteDriver`.
- **Interface Compose (`:androidApp` Robolectric):**
  - Jornada completa de 5 itens com preparação separada, feedback individual antes do resultado, bônus único (`+30s` em Demonstração), retorno explicitamente **SIMULATED**, revisão de respostas e retorno `Back` da revisão para o resultado.
  - Modo **Só estudar** sem concessão de saldo/bônus.
  - Diálogo de ajuda preservando texto digitado, saída da lição persistindo rascunho e retomada sem nova escolha de bônus.
  - Recriação da `Activity` preservando o último feedback pendente sem pular ao resultado nem conceder bônus duplicado.
  - Alternância de modo (`Normal` / `Demonstração`), seleção simulada e consumo simulado de 15s.
  - `SystemBackHandler` na atividade salvando rascunho imediatamente após digitar sem fechar a `Activity` e mantendo isolamento por `(sessionId, itemId)`.
  - Expiração por virada de dia em modo `Normal` com retorno automático para Hoje, aviso explícito e preservação do histórico (verificado com repositório isolado e com `MainActivity`/`TestApplication`).
  - Injeção de falha em `saveDraft` mantendo texto, tela e banner de erro, com retomada e saída após restabelecer a persistência (verificado com repositório isolado e com `MainActivity`/`TestApplication`).
  - Renderização em tema escuro com escala de fonte 200% (`home-escuro-font200.png`).

## 4. Limitações explícitas (o que NÃO foi validado)

- **Driver em Robolectric:** `TestApplication` usa `AndroidSQLiteDriver` (`sqlite-framework:2.7.1`) apenas nos testes Robolectric; `BundledSQLiteDriver` é validado nos testes JVM de `:shared` e empacotado no APK, mas não executado em aparelho físico.
- **Dispositivo Android físico:** `adb devices -l` não detectou aparelhos conectados; instalação do APK, controle real de Acessibilidade (E3), comportamento com app fechado, reinício e TalkBack físico permanecem pendentes.
- **macOS / Xcode / iOS:** não há Mac disponível nesta máquina; compilação de `Shared.framework`, testes `iosSimulatorArm64Test`, projeto `iosApp`, VoiceOver e integração `FamilyControls` / `DeviceActivity` (E3) permanecem pendentes.
- **Escopo futuro:** cursos integrais (E4), Liva 2D/3D (E5), Anki/voz (E6), avaliação complementar (E7), migração histórica Android 1–8 / iOS SQLite (E8), benchmarks/bancada (E9) e substituição controlada (E10) ainda não foram iniciados.

## Ensino e tradução contextual M0–M11 · 01/12/2026

Implementação técnica validada no host. Suíte integrada: 54 core JVM, 54 core Android host, 88 shared JVM e 76 Android/Compose host = **272 execuções**, zero falhas/erros/ignorados reportados; 17 testes Node. `shared:testAndroidHostTest` é NO-SOURCE. Métodos de experimento opt-in não executam novas rodadas de aprendizagem sem suas variáveis; não interpretar a contagem como novo experimento MiroFish.

Migração aditiva Room 5→6, auxílio antes/depois da resposta, idempotência, corrida consulta/submissão, reabertura física do arquivo com escolha/ajuda preservadas, isolamento de perfil/idioma, ausência de alteração de bônus e vencimentos 1/3/7 verificados. Hello → Olá exercitado na passagem real e via menu; rascunho preservado, claro/escuro e texto 200%. Cinco recortes e 15 variantes disponíveis; 18 capturas. Os APKs debug/nativeDebug recompilados e manifestos curriculares conferidos dentro dos arquivos.

[Relatório, comandos e limites](../../output/kmp-ensino-m0-m11-2026-12-01/RELATORIO.md) · [Resumo verificável](../../output/kmp-ensino-m0-m11-2026-12-01/summary.json). Zero aprovações editoriais humanas e zero alunos reais nesta rodada. Android físico/Apple não validados.
