# Conclusão do catálogo KMP · planejamento de 01/12/2026

Estado em 01/12/2026 após execução autorizada: C1–C6/C8 concluídos tecnicamente no host; C7 humano e C9 físicos/Apple pendentes. Este documento detalha E4 e a interface de catálogo de E5 do [plano KMP vigente](kmp-proximas-etapas-gpt.md). Os requisitos abaixo preservam o planejamento original; resultados e limites da execução constam do [relatório](../kmp/docs/TEST_REPORT.md) e de `output/kmp-catalogo-c1-c8-2026-12-01/summary.json`. [Checklist de execução](kmp-catalogo-todo.md).

## Objetivo e definição de conclusão

Disponibilizar os sete idiomas do protótipo no aplicativo KMP, com seleção, trilha, fundamentos, preparação, avaliação, produção autoavaliada e revisão utilizáveis, progresso persistente e conteúdo rastreável. O pacote já existe: a conclusão exige demonstrar as jornadas reais, resolver divergências e aprovar editorialmente os itens.

Três marcos terão aceite próprio:

| Marco | Condição de conclusão | Dependência externa |
| --- | --- | --- |
| Catálogo técnico no host | Pacote íntegro, sete idiomas navegáveis, jornadas testadas, versões/progresso preservados, capturas do catálogo real e builds Android aprovados | Nenhuma plataforma física para este marco |
| Catálogo editorial aprovado | Todas as unidades, fundamentos e produções revisados por idioma; correções regeneradas e aprovação ligada ao hash revisado | Revisores humanos com competência linguística/pedagógica |
| Catálogo qualificado em plataforma | Mesmo pacote validado em Android e Apple, incluindo Unicode, fontes, retomada e acessibilidade | Android de teste e macOS/Xcode + ambiente iOS |

O fechamento técnico no host pode ocorrer antes dos outros dois marcos. A conclusão integral do catálogo exige os três; relatórios terão estados por idioma e plataforma. Compilação Android no Linux, certificação de nível e validação em iPhone são evidências diferentes.

## Estado observado em 01/12/2026

Leitura do manifesto e dos JSONs empacotados, sem nova execução de testes nesta tarefa:

| Idioma | Unidades A1 / A2 / B1 / B2 | Lições, incluindo checkpoints | Atividades | Estado editorial observado |
| --- | --- | ---: | ---: | --- |
| Inglês | 12 / 12 / 24 / 24 | 360 | 1.800 | 72 unidades em rascunho pedagógico |
| Espanhol | 12 / 12 / 24 / 24 | 360 | 1.800 | 72 sem aprovação editorial declarada |
| Francês | 12 / 12 / 24 / 24 | 360 | 1.800 | 72 com revisão humana pendente |
| Italiano | 12 / 12 / 24 / 24 | 360 | 1.800 | 72 com revisão humana pendente |
| Alemão | 12 / 12 / 24 / 24 | 360 | 1.800 | 72 com revisão humana pendente |
| Japonês | 12 / 12 / 24 / 24 | 360 | 1.800 | 72 com revisão humana pendente |
| Coreano | 12 / 12 / 24 / 24 | 360 | 1.800 | 72 com revisão humana pendente |
| Total | 84 / 84 / 168 / 168 | 2.520 | 12.600 | 504 unidades sem aceite humano final |

Os sete fundamentos e o manifesto completam os 512 recursos JSON. Cobertura nominal A1–B2 em JSON não é certificação de adequação CEFR. Em JA/KO, a revisão inclui o percurso de escrita e leituras.

Fatos reconciliados com o código:

- `NativeAndroidApplication` e `MainViewController` compõem `LocalStudyCatalog(PackagedCurriculumCatalog(), ...)`; o wrapper implementa `CurriculumCatalog`. A navegação completa existe no aplicativo normal.
- `TestApplication` usa `PrototypeSampleCatalog`; `CurriculumTestApplication` substitui-o pelo pacote real. As capturas de “Idiomas” com uma única amostra EN não representam a interface de currículo completo. A nova prévia deve usar a composição real.
- Exportador preserva IDs e revisões das fontes; preparações têm hash próprio. Alterar texto de uma fonte pode trocar versões e recibos de preparação. Correções exigem prova de compatibilidade, inclusive quando forem apenas editoriais.
- `CurriculumUnit` não expõe todos os metadados existentes no JSON, como `application` e `references`. É necessário comparar o que a interface mostra com a pedagogia aprovada antes de concluir paridade.
- O loader valida identidades e estrutura; `sha256` existe na referência da unidade, mas não é comparado ao conteúdo lido no caminho observado. A etapa C2 definirá e verificará a responsabilidade de integridade do pacote.
- Há testes de catálogo completo, produção em sete idiomas, EN com avaliação/feedback/bônus e seleção JA/KO. Isso ainda não demonstra uma jornada completa de avaliação/revisão em cada combinação de idioma e nível.
- Os resultados das rodadas anteriores estão em [TEST_REPORT](../kmp/docs/TEST_REPORT.md). São históricos: 217 testes na rodada E4/E5 e 110 testes afetados na rodada do gate de movimento. Não somar esses números como uma nova suíte.

## Ordem e responsabilidades

C1 → C2 → C3 → C4/C5/C6 → C8 → C9. C7 começa após C1, acompanha os lotes e retorna correções para C2/C8. A qualificação C9 depende do ambiente; não bloqueia C1–C8 no host. A aprovação editorial final depende de C7.

Coordenador integra e escreve o checkout. Features poderá receber um lote explícito com caminhos e aceites, após liberação de escrita; não existe delegação implícita. Mídia e Marketing seguem ociosos. Revisão humana não será atribuída a um agente como se fosse um especialista humano. Cada sublote abaixo deve caber em uma rodada focal, preferencialmente até cinco arquivos de implementação/teste; lotes maiores serão divididos antes de editar.

## C1 · Inventário de cobertura e contrato de paridade

Dependência: nenhuma. Escopo médio, documental/auditoria de dados.

Entrega: matriz por idioma/nível com unidades, lições, tipos, fundamentos, produção, autoria/licença, status editorial e origem efetivamente usada pelo exportador. Acrescentar matriz HTML → JSON → modelo Kotlin → tela para aplicação, rubrica, exemplos, leituras, contexto e feedback.

Aceites:

- Os 12.600 IDs de atividade, 2.520 lições e sete fundamentos são rastreáveis à fonte/versão; lacunas, duplicatas ou metadados perdidos ficam identificados por ID.
- Cada discrepância tem evidência, responsável e destino: correção técnica, revisão editorial ou dependência de plataforma.
- Capturas/testes da amostra e do catálogo real ficam claramente identificados.

Caminhos prováveis: `tools/build-kmp-curriculum.cjs`, `kmp/tests/curriculum-export.cjs`, `kmp/docs/E4-CURRICULUM.md`; registrar resultados em pasta própria de `output/`. Verificação: reconciliar inventário com manifesto/fontes e conferir os links da matriz. Não editar os cursos para adequá-los aos números esperados.

## C2 · Integridade, proveniência e atualização compatível

Dependência: C1. Escopo médio por sublote: integridade; depois compatibilidade.

Entrega: contrato explícito de validação de arquivos/hash, esquema e identidades; casos de troca de versão de curso/plano com sessão e progresso anteriores. Completar o modelo de metadados apenas quando C1 demonstrar perda necessária à experiência.

Aceites:

- Pacote ausente, corrompido ou de identidade/versão incompatível gera erro utilizável e não libera avaliação, progresso ou conteúdo de outro idioma.
- Sessão iniciada com versão anterior mantém itens e preparação congelados; nova versão não reaproveita aprovação guiada incompatível, nem reconcede bônus histórico.
- Mudança editorial tem diff de IDs/versões e hash final; originais e histórico permanecem legíveis, com migração aditiva somente se necessária.

Caminhos prováveis: `CurriculumCatalog.kt`, `GuidedLearningRepository.kt`, testes `CurriculumCatalogTest.kt`/`GuidedLearningRepositoryTest.kt`; persistência em rodada separada se necessária. Verificação: falhas injetadas na leitura, abertura de banco isolado após atualização e regressões do repositório. Evitar criar uma segunda regra de correção nos testes.

## C3 · Prévia e seleção do catálogo real

Dependência: C2. Escopo médio.

Entrega: fluxo de seleção persistente dos sete idiomas e níveis, acessível a partir de Hoje/Idiomas, com trilha e entrada dos fundamentos. Atualizar a galeria de prévias usando o catálogo real e sua integração com baralhos.

Aceites:

- Cada idioma pode ser escolhido e continua selecionado após recriar/fechar e reabrir o app; a trilha mostra dados corretos e nunca cai silenciosamente em EN.
- Idioma/nível e perfis de controle preservam seus contratos de isolamento; trocar a seleção ou Liva não apaga rascunho, progresso ou saldo.
- Capturas mostram seletor dos sete idiomas, trilhas EN e JA/KO, nível avançado e erro recuperável de conteúdo; claro/escuro/texto 200% verificados na superfície alterada.

Caminhos prováveis: `App.kt`, `ui/CurriculumScreens.kt`, `CurriculumJourneyUiTest.kt` e configuração de teste com `LocalStudyCatalog`. Verificação: testes Compose na composição real + inspeção das imagens. Não usar somente capturas de `TestApplication` como prova desta etapa.

## C4 · Jornada dos cursos EN/ES/FR/IT/DE

Dependência: C3. Repetir um sublote por idioma; não reexportar os cinco cursos de uma vez sem necessidade.

Entrega por idioma: fundamentos → preparação → prática/recuperação → cinco atividades → última correção → resultado → revisão. Exercitar A1, A2, B1 e B2, incluindo checkpoint e produção autoavaliada quando aplicável.

Aceites:

- Jornada completa de pelo menos uma lição por nível/idioma no repositório real; erro e acerto, retomada entre etapas e desbloqueio sequencial cobertos. O catálogo inteiro continua passando pela auditoria estrutural.
- Referência, variantes autorizadas e resposta diferente produzem decisões esperadas; fixtures congeladas vêm da fonte revisada, sem simplesmente copiar o retorno da função de correção.
- Fundamentos, consulta e produção não criam nota/sessão/bônus; só avaliação elegível usa a regra de domínio existente. Checkpoint não revela seu próprio gabarito antecipadamente.

Caminhos prováveis: testes do catálogo/repositório/apresentação e `CurriculumJourneyUiTest.kt`; corrigir a fonte responsável apenas quando houver divergência reproduzida. Verificação: matriz de 20 cenários repositório (5 idiomas × 4 níveis) e ao menos uma jornada Compose por idioma; reutilizar casos já suficientes em vez de duplicá-los.

## C5 · Jornada de escrita e cursos JA/KO

Dependência: C3; executar JA e KO em rodadas separadas. Escopo médio por rodada.

Entrega: fundamentos de escrita, exploração, prática, recuperação, consulta, lições e revisão. Comparar as 56 práticas JA e 33 KO e a cobertura dos sinais com a fonte aprovada.

Aceites:

- Selecionar/explorar um sinal não responde a questão nem conclui etapa; pré-requisitos, consulta de concluídas e retomada funcionam. Leituras ausentes não são inventadas nem substituídas por inglês.
- Kana/jamo/composição e leituras são preservados na apresentação; caracteres do pacote e fundamentos têm fonte disponível, incluindo tema escuro e texto 200%.
- Ao menos uma lição por nível/idioma é exercitada no repositório e uma jornada de escrita até avaliação por idioma em Compose, preservando saldo durante fundamentos/produção.

Caminhos prováveis: `WritingScreens.kt`, `CurriculumText.kt`, fundamentos JSON gerados e testes de escrita/currículo. Verificação: paridade com `writing-learning.js`, testes de Unicode/fontes e capturas do mapa/exploração/atividade. A composição exaustiva de Hangul já testada é reutilizada; não constitui sozinha aceite de leitura/pedagogia.

## C6 · Revisão real e isolamento do progresso

Dependências: C4/C5 por lote. Escopo médio em dois sublotes: seleção/revisão e persistência/versões.

Aceites:

- Revisão respeita idioma/nível selecionados, cinco IDs distintos e prioridade dos vencidos; ausência de histórico tem caminho declarado. Não escolhe itens de outro idioma para preencher a sessão.
- Conjunto e ordem da revisão permanecem congelados após retomada, mudança de seleção e virada de data; calendário do estudo não renova indevidamente o orçamento Demo.
- Atualização de conteúdo, repetição de comandos, dois perfis e falha de escrita preservam conclusões e concessão única; progresso guiado e produção permanecem separados da avaliação.

Caminhos prováveis: `RoomStudyRepository.kt`, `GuidedLearningRepository.kt` e testes de jornadas/concorrência. Verificação: dados isolados com relógio injetado, interrupção/reabertura e testes de regressão de snapshots; cobrir apenas cenários não demonstrados pelos testes existentes.

## C7 · Revisão editorial em lotes rastreáveis

Dependência: C1; acompanha C4/C5. Primeiro lote: uma unidade A1 por idioma para calibrar a ficha de revisão; depois lotes de até seis unidades por idioma/nível, ajustados à capacidade do revisor.

A ficha deve guardar ID, idioma/nível/objetivo, texto e hash revisados, fonte/licença, parecer, problema, correção, revisor/data e estado (pendente, em revisão, corrigir, aprovado). A aprovação é por conteúdo/versionamento, nunca por existir uma referência bibliográfica.

Aceites:

- Revisão humana cobre todas as 504 unidades/12.600 atividades, sete fundamentos e 1.344 produções, incluindo contexto, variantes, distratores, explicações, naturalidade, nível, vieses e licença/autoria. Sem contagem duplicada entre revisão de unidade e itens.
- Imprecisões técnicas/editoriais detectadas pelo coordenador são propostas de correção; não recebem rótulo de aprovação humana. Divergências de resposta/objetivo voltam à fonte pertinente e à fixture correspondente.
- Zero pendências que ensinem resposta errada, aceitem sentido indevido, bloqueiem resposta autorizada, misturem idioma ou percam autoria. A aprovação não se estende automaticamente a texto modificado após a revisão.

Caminhos prováveis: fontes em `design/acclivitas/content/`, fontes Android de EN/ES conforme o gerador, registro de revisão e exportador. Verificação: aceite humano e regeneração/check das saídas, com teste de regressão de cada correção de gabarito. Estimar prazo total após medir o primeiro lote; não atribuir data final fictícia sem capacidade de revisão definida.

## C8 · Congelamento técnico e pacote de evidências

Dependências: C2–C6; repetir para correções recebidas de C7. Escopo médio documental/validação.

Aceites:

- Exportação reproduzível, IDs/proveniência/fontes conferidos; matriz C1 fechada tecnicamente, sem divergências críticas abertas. Marcar explicitamente idiomas ainda sem aceite humano.
- Testes afetados e suíte integrada passam; ambos APKs identificados por pacote/versão/hash. Prévia completa mostra catálogo real, sem restringir evidência à amostra EN.
- Relatório de duas passagens (comportamento/contratos e dados/permissões/recuperação), comandos/exit codes, logs novos, hashes, capturas inspecionadas e repasse persistente. Não usar contagens históricas como execução nova.

Marco alcançável: **catálogo técnico concluído no host**. O marco editorial só fecha com C7 aprovado para a versão congelada.

## C9 · Qualificação Android e Apple

Dependência: C8; acesso a ambientes adequados e autorização específica antes de instalar. Planejar roteiro agora; executar quando os recursos estiverem disponíveis.

Aceites:

- Android de teste: abertura offline, sete idiomas, entrada CJK, fontes, permissões/indisponibilidade oral, retorno/retomada, TalkBack, texto ampliado e movimento reduzido em aparelho. Fala/áudio local precisam de prova real; alternativa escrita deve permanecer explícita.
- macOS/Xcode: compilar framework/app e executar testes do alvo, incluindo NFKC/regex Unicode, recursos empacotados, persistência e UI do catálogo. VoiceOver e fluxo em iOS recebem evidência própria; JVM não os substitui.
- Registrar resultados por build/OS/aparelho e limitações de desempenho. Se houver medição E9, usar o protocolo e baseline do mesmo hardware; sem baseline, resultado inconclusivo.

Esta rodada não confirmou disponibilidade atual desses ambientes. Últimos repasses registram Mac/Xcode e Android físico pendentes; confirmar recursos antes de agendar execução. E3 físico/Apple, E6 oral e E9 conservam seus gates próprios.

## Verificações previstas para implementação

Executar primeiro os casos afetados; ampliar ao fechar lotes e após correções relevantes. Nenhum comando abaixo foi executado para elaborar este plano.

```bash
node tools/build-kmp-curriculum.cjs --check
node --test kmp/tests/curriculum-export.cjs
python3 tools/build-kmp-flags.py --check
```

Para lotes Kotlin/UI, usar o wrapper e o ambiente local já documentado; não instalar ferramentas nem trocar versões por padrão:

```bash
GRADLE_USER_HOME="$PWD/.tooling/kmp-gradle" \
ANDROID_HOME="$PWD/.tooling/android-sdk" \
JAVA_HOME=/usr/lib/jvm/java-17-temurin-jdk \
./kmp/gradlew -p kmp :core:jvmTest :core:testAndroidHostTest \
:shared:jvmTest :androidApp:testDebugUnitTest \
:androidApp:assembleDebug :androidApp:assembleNativeDebug \
--no-daemon --console=plain
```

Se tocar fontes HTML, executar também os testes de perguntas/escrita correspondentes descritos em `AGENTS.md`. Apple terá comandos confirmados no Mac; não inventar execução no Linux.

## Riscos e decisões de execução

| Risco | Tratamento no plano |
| --- | --- |
| Confundir volume do pacote com ensino validado | C1 inventaria, C7 exige aprovação por conteúdo/hash |
| Demo esconder integração real | C3 usa a composição de catálogo + baralhos do app normal |
| Fonte corrigida invalidar progresso | C2 prova versões/recibos e snapshots antes da revisão em escala |
| Modelo Kotlin omitir aplicação/rubrica/leituras | C1 rastreia campos e C2/C4/C5 fecham a paridade necessária |
| Amostra de testes dar impressão de revisão completa | C4/C5 declaram amostragem de jornadas; C7 cobre revisão humana integral |
| Ausência de revisor/Mac/aparelho | C1–C8 avançam no host; C7/C9 recebem estado pendente com requisito explícito |

Primeiro incremento recomendado: **C1**, seguido de **C2 e C3**, para fixar cobertura/compatibilidade e produzir uma prévia representativa dos sete idiomas. C4–C6 são repetidos por idioma; a cadência será definida pelo primeiro lote. Este planejamento não altera as restrições de branch, escritor único, fontes, domínio de saldo/bônus ou publicação do plano KMP vigente.
