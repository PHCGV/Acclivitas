# Execução KMP

> Continuidade atual: [E3–E10 com agente GPT único](kmp-proximas-etapas-gpt.md). E4 autorizada no host antes do aceite físico E3; revisão pelo mesmo agente, sem Antigravity/subagentes. Gates físicos e Apple permanecem pendentes.

Checklist do plano em [kmp-migration.md](kmp-migration.md). Itens só são concluídos com evidência.

Planejamento detalhado de implementação: [E3 — controle real e E4 — conteúdo e pedagogia](kmp-e3-e4.md). As tarefas desse plano permanecem pendentes até sua execução e verificação.

## Método da rodada

- [x] Read the Principles section in full.
- [x] Phase A: Frame. Objetivo e contratos aprovados; migração completa depende de gates físicos e preservação de dados.
- [x] Phase B: Design the workflow. Incrementos E0–E10; harness e baseline antes da edição.
- [ ] Phase C: Run the loop. Cada unidade termina em verificação de artefatos.
- [ ] Phase D: Keep the audit trail. Decisões e evidências por rodada.
- [ ] Phase E: Verify and hand back. Parecer independente e estado real de cada gate.

Arquitetura comparativa adicional: dispensada nesta rodada porque módulos, fluxo e isolamento já foram escolhidos no plano aprovado. Nenhuma porta irreversível será executada.

## E0 — Preparação

- [x] Confirmar `refactor/kmp` e preservar alterações locais.
- [x] Capturar HEAD, status, hashes e snapshots das fontes relevantes.
- [x] Registrar plano aprovado sem sobrescrever planos históricos.
- [x] Confirmar limitação Apple: usuário sem Mac, dispositivo iOS disponível.
- [x] Inventariar paridade e proveniência iniciais em `kmp/docs/`.
- [x] Resolver ferramentas no Linux: Gradle 9.5, Kotlin 2.4.21, Compose 1.11.1 e SDK 36. Registro final de ambiente acompanha os testes de domínio.
- [x] Criar build KMP isolado, módulos e entrypoints.
- [x] Compilar template Android. APK com identidade `br.com.acclivitas.prototype` conferida por aapt2; nenhuma instalação.
- [ ] Compilar template iOS em Mac. **Pendente: não há Mac disponível.**

## E1 — Domínio

- [x] Baseline original: 26 testes Kotlin/JVM e oito testes Swift/Linux aprovados nesta rodada.
- [x] Portar modelos/regras e testes JVM existentes. 31 testes JVM e 31 host Android aprovados.
- [x] Provar RED/GREEN do retrocesso de data e a validação/restauração de foco curto.
- [x] Testar elegibilidade de sessão, transações de concessão e idempotência no repositório E2. 15 testes JVM de persistência/datas e dois de grafo aprovados na rodada atual.
- [ ] Comparar fixtures com as implementações atuais.
- [ ] Executar testes nativos Apple. **Pendente de Mac.**

## Próximos gates

- [x] E2a. Room KMP v1, repositório, concessão única, seleção de sessão persistida e factories; build Android aprovado.
- [x] E2b. Conectar UI, persistir rascunhos (v2) e validar jornada/capturas no host (`11` testes Robolectric + `15` `:shared:jvmTest` + APK `0.0.1-e2` aprovados; capturas claro e escuro/200% inspecionadas).
- [x] E2 (escopo Linux/Android host). Jornada compartilhada persistida e monitor simulado identificado; build/execução iOS permanecem pendentes de Mac.
- [x] E3a.1. Núcleo de consumo observado monotônico, cursor explícito, rastreador serial e porta `ScreenTimeGateway`; 17 casos novos comuns verificados no JVM/Android host. **Ainda sem ligação nativa ou persistência do cursor.**
- [x] E3a.2. Gateway Android observado (`AndroidScreenTimeGateway`) e seleção de aplicativos reais excluindo sistema/launcher/IME/próprio app; autorização nunca inferida da simulação.
- [x] E3b (Android host). Composição `nativeDebug` com banco isolado (`acclivitas-native-prototype.db`), Room v3 (`native_policies`, `observer_cursors`, `apple_threshold_cursors`, `return_permits`), alocação monotônica de epoch, `AcclivitasAccessibilityService`, `RestrictionActivity` + `VerifyLaunch` (`GLOBAL_ACTION_HOME` fallback) e retorno único (`167` execuções host aprovadas).
- [ ] E3 Apple (`E3-07..E3-09`) e Gate físico Android + iPhone (`E3-10`). **Pendente: sem aparelho Android conectado (`adb devices -l` vazio) e sem Mac/Xcode.**
- [x] E4-01. Inventário e mapa de proveniência/dependências nos 7 idiomas (`kmp/docs/E4-INVENTORY.md` e `output/kmp-e3-2026-11-28/e4-inventory.json`).
- [x] E4 aceites técnicos host em sete idiomas: catálogo completo, equivalências aceitas e produção B1 guiada sem avaliação/bônus; export conferido.
- [ ] E4 (`E4-02..E4-12`) revisão editorial/linguística humana, auditoria pedagógica e aceites restantes. O avanço no host não aguarda E3 físico.
- [x] E5 host da galeria e recursos Liva: 17 gestos em 2D/3D, todos os quadros do APK conferidos, trilha/Hangul aceitos; veja `kmp/docs/TEST_REPORT.md`.
- [ ] E5 acessibilidade e validação física Android/Apple (TalkBack/VoiceOver e desempenho em aparelho).
- [x] E6 (Android host). Voz local (ASR/TTS on-device por política + alternativa escrita), importação `.apkg` (`Anki2`/`21`/`21b`, prévia, mapeamento, cancelamento, publicação atômica, reimportação, limites/HTML/traversal), mídia local isolada e navegador externo para AnkiWeb (`204` execuções no host e APKs `debug`/`nativeDebug` compilados em 29/11/2026).
- [ ] E6 Apple e validação física (voz/áudio/seletor de documentos/APKG em aparelho). **Pendente: sem aparelho Android conectado (`adb devices -l` vazio) e sem Mac/Xcode.**
- [ ] E7. Avaliação complementar sem promoção experimental.
- [ ] E8. Migrações históricas retomáveis e sem perda.
- [ ] E9. Qualificação física, bancada e desempenho.
- [ ] E10. Preparar substituição controlada; nenhuma publicação automática.

## Revisão da rodada host E2 / E3a.1 (28/11/2026)

- [x] Primeira revisão Antigravity em conversa separada e somente leitura.
- [x] Corrigir achados por ID e retestar os arquivos alterados.
- [x] Revisão final Codex e verificação de preservação do baseline.
- [x] Entregar relatórios distinguindo implementado, simulado, testado e pendente.

R1–R4 tratados; R3 é ajuste de fonte com validação Apple pendente. Revisão de código e preservação de 1.256 arquivos em [code-final-review.json](../output/kmp-migration-2026-11-28/code-final-review.json); suíte de 127 execuções em [host-final-test-summary.json](../output/kmp-migration-2026-11-28/host-final-test-summary.json). Fechamento desta rodada não significa conclusão E0–E10. [Próxima integração](../kmp/docs/E3-CONTROL.md).

## Fatia visual solicitada após E3a.1 · HTML → Compose

O usuário relatou divergência entre as telas KMP e HTML. A apresentação E5 foi antecipada por esse pedido explícito; o gate físico E3 e a expansão integral E4 seguem abertos.

- [x] Reutilizar fontes e poses estáticas aprovadas; corrigir e conferir empacotamento de recursos Android.
- [x] Hoje, navegação raiz, preferência de tema/variante e revisão da amostra com origem separada.
- [x] Reorganizar escolha, preparação, atividade, feedback, resultado e gestão simulada na direção HTML.
- [x] Fechar organização dos destinos restantes e rodapé de atividade/preparação.
- [x] Verificação completa, capturas, revisão independente e aprovação final da fatia visual. Parecer e hashes no [fechamento](../output/kmp-html-parity-2026-11-28/FINAL.md).
- [ ] E5 integral: 17 estados animados, acessibilidade e validação física em cada plataforma.

Registro de escopo e evidências: [UI-HTML-PARITY.md](../kmp/docs/UI-HTML-PARITY.md).
