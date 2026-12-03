# Matriz de Paridade e Arquitetura Futura · E3 Android/Host e E4-01

As colunas dos originais preservam o inventário inicial. A matriz foi iniciada em 28/11/2026; o estado KMP atual e os aceites de host de 01/12/2026 estão no [TEST_REPORT.md](TEST_REPORT.md). Cada plataforma exige sua própria evidência. Consulte também [E3-CONTROL.md](E3-CONTROL.md) e [E4-INVENTORY.md](E4-INVENTORY.md).

> **Distinção obrigatória:** `E3-01..E3-06` têm validação Android no host e builds; aparelho físico, Apple (`E3-07..E3-10`), expansão/revisão E4 e E5 integral continuam pendentes. Fatias de equivalências/produção E4 e trilha/Hangul E5 foram aceitas no host em 01/12/2026; veja [relatório](TEST_REPORT.md).

## Matriz de paridade por capacidade

| Capacidade | Android (`android/`) | iOS (`ios/`) | Protótipo Web (`design/acclivitas/previews/tres-direcoes/`) | `kmp/` em 28/11/2026 | Portão planejado |
| --- | --- | --- | --- | --- | --- |
| Domínio de estudo, saldo e foco | `StudyRules.kt`, `TimeRules.kt` | `AcclivitasCore` (`StudyRules.swift`, `StudyStore.swift`) | Lógica demonstrativa JS | Regras comuns + `core/monitor` (`ObservedUsageRules`, `AppleThresholdRules`, `ReturnPermitRules`); 51 casos em JVM e Android host; fixtures Swift/Apple pendentes | **E1** |
| Persistência local | Room v8 (`PausaDatabase.kt`, migrações 1–8) | SQLite via `CSQLite` (`StudyStore.swift`) | `localStorage` / memória por recurso | Room v3, migrações `1→2→3`, cursor monotônico/limiar Apple/`ReturnPermit` e isolamento nativo vs simulado; importação histórica pendente | **E2/E3** (esquema novo) / **E8** (migração histórica) |
| Fluxo principal de estudo offline | 5 atividades, 4/5 para bônus, revisão e saldo | 5 atividades, 4/5, revisão e Tempo de Uso | Preparação + 5 atividades + revisão | Amostra EN sintética de 5 atividades, preparação/feedback/resultado, rascunhos, retorno único nativo e simulado verificados no host | **E2** |
| Controle real de redes | `PausaAccessibilityService` + `RestrictionActivity` | `FamilyControls` + `DeviceActivity` + `ManagedSettings` + 3 extensões | Simulado no navegador | Android validado no host e APKs compilados em 01/12; Apple Xcode/extensões e validação física Android+iPhone pendentes | **E3** (gates físicos pendentes, E4 host pode avançar) |
| Cursos A1–B2 e escrita JA/KO | 5 idiomas A1–B2 + inglês anterior; sem escrita JA/KO | 5 idiomas A1–B2; sem escrita JA/KO | 7 idiomas (inclui escrita JA/KO e preparação antes da avaliação) | Catálogo, proveniência e fatias de equivalência/produção; trilha coreana e Hangul conferidos no host; expansão/revisão integral pendentes | **E4** |
| UI Intermediária e Liva 2D/3D | Compose nativo (sem toda a coleção 17 estados da web) | SwiftUI básico (asset estático `Liva`) | 17 estados (`liva-dual-v4`) em 2D e 3D, claro/escuro, movimento reduzido | Compose usa galeria de 17 gestos 2D/3D; 34 fallbacks e 1.044 quadros no APK verificados no host; gate compartilhado exige visibilidade/foreground e movimento permitido; acessibilidade física e desempenho permanecem pendentes | **E5** |
| Baralhos Anki e voz local | `.apkg` (`anki2`/`21`/`21b`, Zstd), AnkiWeb, `SpeechRecognizer` on-device / TTS | Não inclui importador `.apkg` completo da versão Android | Biblioteca demonstrativa; fala simulada | Não incluído | **E6** |
| Avaliação complementar local | Cascata experimental com `approved_languages: []` | Não incluída | Não incluída | Não incluída | **E7** |
| Qualificação e substituição | `br.com.pausa` (`versionCode 10`) | `br.com.pausa.ios` (beta `0.0.1`) | Prévia estática | `br.com.acclivitas.prototype` (`debug` simulado) e `br.com.acclivitas.prototype.native` (`nativeDebug`) | **E9** (qualificação) / **E10** (substituição controlada) |

## Arquitetura futura das extensões nativas iOS (pendente de Mac/Xcode — `E3-07..E3-09`)

1. **Targets nativos pequenos em Swift:** as extensões (`.monitor`, `.shieldconfiguration`, `.shieldaction`) permanecem em Swift dentro de `iosApp`, sem vincular Room KMP completo ou `ComposeUIViewController`.
2. **Contratos prontos em Kotlin compartilhado:** `AppleAppGroupCodec` (`ApplePolicySnapshotPayload`, `ApplePendingEventPayload`), `AppleThresholdRules` e `RoomStudyRepository.reconcileAppleThresholds` / `issueReturnPermit` já modelam a política versionada e eventos cumulativos idempotentes para sincronização via `App Group`.
3. **Requisitos Apple:** requer macOS, Xcode, conta Apple Developer com entitlement `Family Controls` para os quatro App IDs e validação física em iPhone (o simulador iOS não executa bloqueio real do Tempo de Uso).
