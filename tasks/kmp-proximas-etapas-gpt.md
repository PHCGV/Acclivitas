# Continuidade KMP · E3–E10 · agente GPT único

Planejamento adicional de 01/12/2026 com base na pesquisa do usuário: [progressão por competências, pré-requisitos, tutoria e adaptação](kmp-competencias/plan.md), com [checklist P00–P27](kmp-competencias/todo.md), [contratos](kmp-competencias/contratos.md) e [medição/fontes](kmp-competencias/validacao.md). Somente planejamento; M0–M11 anteriores são reaproveitados. M12 completo, revisão editorial, estudo humano M13 e qualificação M14 continuam pendentes. A frente não altera regras de nota/minutos.

Planejamento adicional de 01/12/2026: [ensino progressivo e tradução por seleção de palavra](kmp-melhoria-ensino/plan.md), com [checklist M0–M14](kmp-melhoria-ensino/todo.md). M0–M11 implementados e validados tecnicamente no host em 01/12/2026: consulta lexical, assistência persistida, recortes e revisão por habilidade; [relatório](../output/kmp-ensino-m0-m11-2026-12-01/RELATORIO.md). M12–M14, revisão humana e validação física permanecem pendentes.

Plano aprovado pelo usuário em 28/11/2026. Execução na branch `refactor/kmp`.

Planejamento detalhado de conclusão do catálogo, elaborado em 01/12/2026: [etapas C1–C9 e aceites](kmp-catalogo-conclusao.md), com [checklist próprio](kmp-catalogo-todo.md). Execução C1–C6/C8 concluída no host em 01/12 (243 execuções finais sem falhas, dois APKs); C7 humano e C9 físico/Apple pendentes. Os gates editoriais e de plataforma abaixo permanecem abertos.

## Continuidade autorizada · 01/12/2026

Esta continuação foi autorizada para primeiro consolidar E3 Android no host e, em seguida, avançar aceites E4/E5 sem esperar os gates físicos. Na rodada de 01/12 foram validados: retorno único/foco/calendário no host; fixtures EN/ES de equivalência contra a fonte HTML e produção sem avaliação/bônus; paridade da ilustração coreana e composição Hangul. **Essas fatias não declaram E3 físico/Apple, expansão E4/revisão completa ou E5 integral concluídos.** Resultados e limites: [relatório desta rodada](../kmp/docs/TEST_REPORT.md#continuidade-e3-android--aceites-e4e5-no-host--01122026).

## Decisões atuais

- Este agente implementa, testa, corrige e faz autorrevisão. Sem Antigravity, subagentes ou revisão declarada independente.
- E4 pode avançar integralmente no host antes do aceite físico E3. Esta decisão substitui o bloqueio histórico dos planos anteriores, sem encerrar E3.
- Sem Mac disponível: fontes e testes comuns podem avançar; build, assinatura e funcionamento Apple permanecem pendentes. Testes Android no host não validam aparelho.
- Preservar fontes originais, alterações locais, identidades isoladas e versões das ferramentas. Sem commits, troca de branch, limpeza, publicação ou acesso a bases reais nesta execução.

## Incrementos e aceites

| Incremento | Entrega | Aceite |
| --- | --- | --- |
| E3 Android | Revisar serviço/gateway/repositório; ícones; validade do foreground; retorno único com autorização/foco revalidados | Testes de interrupção, lacuna, bloqueio, revogação, calendário e concorrência; dois APKs; comportamento físico separado |
| E4 piloto | Manifesto versionado, fixtures de paridade, loader por unidade, uma unidade real EN A1 | Preparar → praticar → recuperar → avaliar → último feedback → resultado; retomada e snapshots históricos |
| E6 mídia antecipada | Capacidades locais de fala/escuta, cancelamento e alternativa escrita editorial | Sem transmissão remota silenciosa nem transcrição simulada; atividades sem alternativa permanecem indisponíveis |
| E4 expansão | EN/ES e FR/IT/DE A1–B2; fundamentos/lições JA/KO; progresso guiado e revisão real | IDs, versões, autoria/licenças; equivalências autorizadas; fundamentos/produções sem bônus; sem fallback para inglês |
| E5 | Telas com currículo real e referência HTML; 17 estados Liva em 2D/3D | Quadros derivados das fontes aprovadas, cache limitado, pausa fora de tela, movimento reduzido; temas/texto 200%; TalkBack/VoiceOver físicos pendentes |
| E6 baralhos | APKG com prévia/mapeamento/cancelamento; publicação atômica e reimportação | Anki2/21/21b, limites 250 MiB/1 GiB/50 mil cards, corrupção/traversal/HTML ativo; navegador do sistema para AnkiWeb |
| E7 | Avaliação complementar condicionada a manifestos, timeout e cancelamento | Determinístico primeiro; manifestos vazios não alteram notas/saldo; diagnóstico separado; nenhum treinamento/promoção |
| E8 | Importação histórica Android 1–8 e SQLite iOS para banco novo | Bases isoladas, retomada/idempotência, integridade/mídia/saldo sem reconcessão; troca somente após validação; origem preservada |
| E3 Apple | Gateway, tokens, App Group e extensões mínimas | Aplicativo é autoridade de bônus; eventos idempotentes por período/geração; política com app fechado; build assinado e teste iPhone |
| E9 | Qualificação física, offline, ciclo de vida, permissões e acessibilidade | Android/iPhone; comparação no mesmo hardware: 20 partidas/30 respostas/3×60 s; metas 2 s mediana/100 ms p95/memória +20%; sem baseline: inconclusivo |
| E10 | Preparar atualização/distribuição interna com identidades/assinaturas compatíveis | E3/E8/E9 aprovados; versão superior à instalada; recuperação por build corretivo; sem publicação automática |

## Contratos

- `CurriculumCatalog`: listar idiomas/níveis/unidades/etapas e resolver IDs/versões, com recursos carregados por unidade e snapshots imutáveis nas sessões.
- `GuidedLearningRepository`: progresso separado de nota/saldo, por perfil/curso/idioma/versão/etapa; pré-requisitos e retomada persistidos.
- `SpeechGateway`, `TtsGateway`, `DeckImporter`, `ContextualEvaluator`, `LegacyDataImporter`: implementar quando o incremento exigir; capacidades e erros explícitos.
- Room: migrações aditivas após v3; sem fallback destrutivo. Domínio/repositório mantém elegibilidade, foco, saldo e concessão única.
- Apple: snapshots mínimos e outbox idempotente; extensões sem banco completo/Compose ou autoridade de bônus. Tokens não são pacotes Android.

## Verificação e evidências

Cada incremento termina com testes pertinentes e build afetado. Revisão pelo próprio agente em duas passagens: comportamento/contratos e dados/permissões/recuperação. Registrar comandos, resultados, hashes e limitações em `../output/kmp-gpt-implementation-2026-11-28/`.

Estados distintos: **implementado**, **validado no host**, **compilado na plataforma**, **validado em aparelho**. Não marcar etapas completas por presença de fontes ou simulação.

## Execução

- [x] Plano e baseline de arquivos registrados.
- [x] E3 Android validado no host e compilado em `debug`/`nativeDebug`; gates físico/Apple permanecem pendentes.
- [x] E4 piloto integrado e validado no host (`CurriculumJourneyUiTest`: preparação → cinco respostas → última correção → resultado → bônus único).
- [x] E6 mídia local (validado no host Android com portas falsas para fala/áudio e testes de política/persistência; aparelho físico e Apple pendentes).
- [x] E4 aceites técnicos host em 7 idiomas: catálogo/aceitas/equivalentes de todas as atividades; uma produção B1 por idioma com reflexão obrigatória, sem avaliação/bônus; 1.344 produções B1/B2 conferidas estruturalmente; export estrutural conferido.
- [ ] E4 revisão editorial/linguística humana e auditoria pedagógica por item; os testes automáticos não certificam qualidade de cada curso.
- [x] E5 host: trilha ilustrada e Hangul verificados, com teste exaustivo das 11.172 sílabas modernas; galeria percorre 17 estados em 2D/3D; APK contém 34 fallbacks e 1.044 quadros; cache limitado/pausa/loop; gate comum só anima com visibilidade, foreground e movimento permitido.
- [ ] E5 aceitação física de acessibilidade/desempenho (TalkBack/VoiceOver; Android real e Apple/iOS).
- [x] E6 baralhos (validado no host Android: `ApkgImporter`, `RoomDeckRepository`, `AndroidDeckImportService`, `AndroidLocalMediaGateway` e navegador do sistema para AnkiWeb; aparelho físico e Apple pendentes).
- [ ] E7 integração condicionada.
- [ ] E8 conversão histórica isolada.
- [ ] E3 Apple compilada e validada em iPhone.
- [ ] E9 qualificação física.
- [ ] E10 distribuição interna preparada.
