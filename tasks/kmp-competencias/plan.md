# Planejamento · ensino e progressão por competências

02/12/2026 · **plano revisado após grill-me e UX; execução técnica autorizada em fatias**.

Decisões atuais: [entrevista confirmada](decisoes-grill.md), [ordem operacional das subfatias](execucao-sete-idiomas.md) e [experiência orientada pelos quatro livros](ux-e-livros.md). Público: adolescentes de 13–17 anos e adultos que leem português. Primeiro lote: uma unidade completa em EN/ES/FR/IT/DE/JA/KO, com compreensão escrita e resposta curta; JA/KO incluem fundamentos. HTML primeiro, KMP/Android depois; iOS com verificação própria. A escolha anterior de EN isolado está superada.

Base: parecer pedagógico e técnico enviado pelo usuário, preservado em [pesquisa recebida](../../output/kmp-planejamento-competencias-2026-12-01/pesquisa-recebida.txt). Este plano estende [M0–M14](../kmp-melhoria-ensino/plan.md), mantendo M0–M11 como implementação técnica existente. Não substitui seus aceites humanos, editoriais ou físicos pendentes. [Checklist](todo.md) · [Contratos de evidência](contratos.md) · [Medição e fontes](validacao.md).

## Execução autorizada após a auditoria UX · 02/12/2026

O parecer está concluído e a revisão identificou ajustes incorporados em [ajustes UX](ajustes-ux.md), com os 21 achados rastreados e a [matriz candidata P01](matriz-piloto.md). O usuário autorizou seguir ao desenvolvimento após esta conferência. Implementação técnica em fatias iniciada; nenhum incremento completo pode ser marcado somente pela existência do módulo-base. As decisões confirmadas permanecem.

## Primeiro checkpoint de implementação HTML · 02/12/2026

Composição EN02/Sam integrada, journal local/apoio/motivo e foco UX13 verificados; revisão independente UX e correções R01/R02 concluídas no recorte. 74 Node aprovados. Fontes candidatas EN/ES preparadas com auditor, sem carga dos percursos completos na UI. [Evidências e limites](/home/city/OpenBot/Shared/Acclivitas/repasses/coordenador/2026-12-02-apoio-html/REPASSE.md). Nenhum P integral concluído; sete unidades e portabilidade KMP/Android continuam em execução.

## Percurso candidato navegável · 02/12/2026

Sequência principal EN/ES/FR ligada à nova página de laboratório HTML, sem substituir sessões avaliadas. Adendos UX aplicados, rascunho/cursor/apoio/auxiliar/síntese e restrição de novidade verificados;92 Node e três percursos com dados fictícios/UNASSESSED. DE/IT staged; JA em autoria/KO pendente. Revisão independente UX atual e correção de aviso de solução IT antes de habilitar continuam abertas. [Evidências e limites](/home/city/OpenBot/Shared/Acclivitas/repasses/coordenador/2026-12-02-percurso-html-candidato/REPASSE.md). [Referências Dribbble acrescentadas pelo usuário](referencias-interface.md). Nenhum P integral, revisão humana ou porte nativo concluído.

## Resultado pretendido

O aluno entende o que precisa fazer, recebe os pré-requisitos antes de uma cobrança nova, consegue pedir apoio progressivo e demonstra a mesma competência em outra situação. O aplicativo recomenda a próxima prática com base em evidências locais por habilidade e modalidade. Conclusão, minutos e evidência de aprendizagem continuam sendo informações distintas.

Primeiro marco funcional: em uma unidade completa por cada um dos sete idiomas, com TODOS os seus objetivos mapeados, percorrer **contexto → ensino → prática guiada → recuperação → aplicação nova → revisão posterior**. A pessoa pode consultar tradução, pedir pista ou relatar dificuldade sem perder a resposta. O relato é opcional, local e compartilhado somente por exportação voluntária. Não intervir automaticamente por tempo parado. Aplicação sem dica e retenção em sete dias são os resultados principais; retorno em 30 dias é secundário. O resultado informa o apoio usado e a modalidade de fato exercitada. Uma tarefa de leitura ou escolha não aprova produção escrita, fala ou escuta.

A distribuição entre compreensão, produção, ensino explícito e fluência orienta o planejamento do curso completo; não haverá obrigação de ocupar exatamente 25% de cada sessão curta. O ciclo de seis momentos pode atravessar sessões e não aumenta silenciosamente as cinco questões da sessão elegível atual.

## O que existe e o que falta

| Frente | Código/entrega atual conferida | Incremento necessário |
| --- | --- | --- |
| Objetivos e habilidades | `StudyItem.objective/skillId`, `CurriculumUnit.objective`, cinco `SkillPracticePlan` e 15 variantes autorais | Dependências explícitas, modalidade, família de itens e critérios de evidência por objetivo. |
| Assistência | `LearningHelp` WORD/EXPLANATION/PORTUGUESE; journal BEFORE/AFTER e tentativas assistidas | Níveis de pista, solução revelada, motivo voluntário e conservação de rascunho para novos formatos. |
| Aplicação | `SkillVariant` exige opções/correctIndex e produz CHOICE; repetição separada por índice | Texto curto/produção com avaliação apropriada; família semântica e exposição anterior, além de índice. |
| Progresso | `SkillEvidence` com contagens, auxílio, legado desconhecido e revisão | Projeção explicável por competência × modalidade, com insuficiência/contradição e política versionada. |
| Revisão | `LearningEvidenceRepository.answer` calcula vencimento com `QuestionProgress`, base 1/3/7 | Política pedagógica própria por tipo de dificuldade, sem mudar agendador avaliado ou bônus. |
| Persistência | Room v6, `learning_help`, `skill_attempts`, snapshots e migrações 1→6 | Extensão aditiva para exposições, formatos, pistas e evidência; confirmar esquema no início da execução. |
| Interface | Consulta lexical nos recortes; painel pergunta/explicação por deslize ou Liva no HTML; práticas KMP próprias | Acesso textual claro à explicação proposto em prévia; novos estados/fluxos com teste de uso. Não presumir portabilidade automática HTML/KMP. |
| Fala/escuta | Portas locais e alternativas escritas existentes; validação real/física ainda limitada | Conteúdo sonoro revisado, modalidade efetiva registrada e rubrica própria; reconhecimento de fala não certifica pronúncia. |
| Simulação e pessoas | Memória determinística histórica; nove controles posteriores; roteiro humano pronto | Calibração M12 completa, cenários exploratórios de IA separados e comparação M13 com pessoas. |

## Decisões técnicas propostas

1. **Reaproveitar o módulo comum.** A seleção pedagógica, dependências e projeção de evidências ficam em Kotlin comum. Portas de áudio e controles de redes permanecem em seus módulos. Sem servidor novo, banco de grafos ou rede neural para esta primeira versão.
2. **Usar registros como fonte e estados como projeção.** Histórico imutável, idempotente e versionado; estados recalculáveis. Nenhuma barra percentual sem denominador e cobertura suficientes. Ausência de histórico continua desconhecida.
3. **Validar pré-requisitos no conteúdo e na sessão nova do piloto.** Ensino disponível, ensino mostrado e sucesso demonstrado são evidências distintas. Itens legados não recebem bloqueios retroativos por metadados ausentes. Exploração pode introduzir conteúdo; avaliação independente exige requisito coberto ou diagnóstico adequado.
4. **Manter a autoridade existente de avaliação.** `StudyRules` e repositório continuam decidindo nota/eligibilidade/minutos. Tutor, recomendação e estado de competência não concedem acerto ou bônus. Produção aberta sem avaliação validada permanece prática/reflexão, sem promoção automática de competência verificada.
5. **Tornar ajuda progressiva editorial.** Liva apresenta pistas revisadas: localizar a informação, explicar a operação, mostrar exemplo paralelo e, por último, solução. Não precisa de geração em tempo real. Revelação de solução contamina aquela tentativa para evidência independente.
6. **Preservar a referência visual aprovada.** A proposta de explicação visível será demonstrada em uma tela HTML, mantendo área azul/branca e Consultar palavra no início da resposta. Validar descoberta do controle e composição antes de replicar. Sem substituir o padrão por uma nova faixa em todo o catálogo por inferência.
7. **Recomendar com explicação e autonomia.** Política determinística inicial; indicar por que uma tarefa foi sugerida e permitir estudar outra opção elegível. Não transformar a adaptação em uma nova restrição de acesso ao estudo básico.
8. **Avançar por lotes revisados.** Primeiro uma unidade completa nos sete idiomas, reaproveitando os recortes existentes e criando ES/FR/DE próprios. A1 completo e A2–B2 entram em lotes posteriores. Sete idiomas estruturais não significam sete cursos linguisticamente aprovados.

## Arquitetura de destino

Os nomes novos abaixo são propostos, não APIs existentes.

```mermaid
flowchart TD
    A[Fontes autorais e rubricas] --> B[Validador de conteúdo e dependências]
    B --> C[Catálogo versionado e snapshots]
    C --> D[Política de pré-requisitos]
    E[Journal existente e novas evidências locais] --> F[Estado por competência e modalidade]
    F --> D
    D --> G[Seletor determinístico da próxima prática]
    F --> H[Agenda pedagógica de revisão]
    H --> G
    G --> I[Exercício e tutor com pistas editoriais]
    I --> E
    J[Regras atuais de avaliação e saldo] --> K[Nota e minutos]
    I --> J
```

`KnowledgeRequirements` descreve dependências em JSON e Kotlin; `LearningPolicy` recomenda uma ação; `CompetencyProjection` resume evidências; `PedagogicalReviewPolicy` calcula a próxima oportunidade. Preferir funções puras e interfaces pequenas a criar um serviço por nome conceitual. Fonte de dados: o Room/journal atual, ampliado; não criar outro banco de aluno.

## Fases, dependências e marcos

| Fase | Incrementos | Entrega utilizável | Gate para ampliar |
| --- | --- | --- | --- |
| A · diagnóstico e contratos | P00–P03 | Baseline atual, matriz e validador do piloto | Laboratório calibrado; rubricas e pré-requisitos revisados. |
| B · percurso comum e sete recortes | P04–P10 | Sete idiomas com ciclo, ajuda gradual, relato e evidência honesta | HTML demonstrado antes da integração KMP; resposta/progresso preservados. |
| C · escrita e adaptação | P11–P16 | Texto curto e revisão mínima integram o primeiro lote; produção aberta/recomendação vêm depois | Regras reproduzíveis e migração/snapshots compatíveis. |
| D · aprofundamentos e modalidades | P17–P22 | Aprofundar IT/JA/KO; ampliar áudio/fala/fluência com contratos próprios | Conteúdo aprovado por idioma/modalidade, sem equivalência falsa entre elas. |
| E · objetivos e avaliação | P23–P26 | Objetivos pessoais, métricas e estudo com retornos 7/30 dias | Evidência humana e gates de plataforma documentados. |
| F · ampliação | P27 | Expansão A1 e depois lotes superiores | Resultado do piloto analisado, correções integradas e novo escopo dimensionado. |

Marcos: **A** contrato e conteúdo; **B** base comum em sete idiomas; **C1** primeiro lote completo com escrita curta, relato e revisão/medição mínimas; **C2** adaptação explicável; **D** modalidades qualificadas; **E** aprendizagem medida; **F** expansão. Nenhum marco técnico aprova sozinho os demais.

A dependência técnica de P01 é a matriz e o protocolo candidatos completos. Desenvolvimento isolado pode avançar com material identificado como candidato; revisão editorial humana é gate separado para coleta/uso como conteúdo aprovado. Não marcar P01 editorial ou M13a como concluídos enquanto essa revisão faltar.

### P00 · calibrar a versão atual e fechar a baseline

**Entrega:** executar M12 no escopo atual, separar falha do instrumento de falha do curso e congelar superfícies/versões. Preservar o piloto antigo como histórico.

**Aceites:** controles positivos/negativos por formato; passagem com resposta disponível não recusada só por falta literal na memória; resultados sem ajuda/gabarito oculto rastreáveis. Se o agente não suporta a tarefa, classificá-lo como instrumento inadequado, não falta de aprendizagem.

**Dependências:** nenhuma. **Escopo:** M. **Alvos:** `ClosedLessonMemoryTest.kt`, `MirofishStudySimulationTest.kt` e relatório próprio, sem sobrescrever dados de 01/12. **Verificação:** shared JVM focal e relatório de calibração. IA exploratória não mede aquisição; M12 não vira aprovação humana.

### P01 · revisar os objetivos dos sete percursos e o desenho de avaliação

**Entrega:** sete matrizes objetivo → pré-requisitos → ensino → prática → aplicação → retorno, com modalidade e rubrica, reaproveitando os cinco recortes atuais sem confundi-los com sete unidades completas. Revisar o conteúdo com profissionais de idioma; preparar sessões exploratórias na versão atual usando o roteiro existente.

**Aceites:** conhecimentos cobrados rastreáveis; formas de pesquisa separadas de práticas e Cambridge já exposto; amostra/alocação e critérios definidos antes de comparar versões.

**Dependências:** P00 para fechar diagnóstico de simulação; matriz/autoria candidata pode avançar independentemente. **Escopo:** M documental/editorial por idioma. **Alvos:** nova matriz nesta pasta, `pilot-matrix.json` existente e protocolo de pesquisa em nova versão; não abrir formas reservadas a simuladores. **Verificação:** revisão humana registrada, ou estado pendente sem substituí-la por parecer de IA. Encerra parte de M13a quando os requisitos humanos forem atendidos.

### P02 · adicionar contrato de competência e pré-requisitos

**Entrega:** metadados opcionais versionados de objetivo, conhecimento requerido/novo, modalidade, estágio e família. A primeira fatia cobre somente os cinco recortes.

**Aceites:** pacotes antigos decodificam sem mudanças; IDs e snapshots preservados; uma tarefa pode exigir vários conhecimentos, mas só atribui resultado às competências realmente aferidas. Uma habilidade pode ter evidência escrita e nenhuma auditiva. Substituir a atribuição genérica ao primeiro `skillId` da unidade por mapeamento editorial do lote.

**Dependências:** P01. **Escopo:** M. **Alvos:** `LearningEvidence.kt`, `CurriculumCatalog.kt`, `KnowledgeRequirements.kt` novo e testes de serialização. **Verificação:** shared JVM com fixtures antigas/novas. Só tocar `StudyItem` se o vínculo por ID/snapshot não bastar; uma mudança no core é fatia separada antes do exportador.

### P03 · validar dependências no pipeline de conteúdo

**Entrega:** auditoria antes de empacotar: referências existentes, ciclos, ordem de introdução, requisitos não cobertos e famílias de pesquisa expostas.

**Aceites:** cada erro aponta item/campo/origem; ciclo e requisito ausente falham no lote novo; legado sem metadados é relatado como cobertura pendente, sem certificar nem apagar catálogo.

**Dependências:** P02. **Escopo:** M. **Alvos:** fonte `teaching-pilot.js`, exportador `build-kmp-curriculum.cjs`, validador novo e teste Node. **Verificação:** fixtures com ausência/ciclo/mudança de ordem e `--check` do exportador. Não editar só JSON gerado.

**Checkpoint A:** contratos e validação aprovados no host; revisão editorial pode continuar pendente, impedindo coleta/expansão como material aprovado.

### P04 · escrever um percurso completo em cada idioma

**Entrega:** sete subfatias P04a–g, uma por EN/ES/FR/IT/DE/JA/KO: contexto, ensino, prática guiada, recuperação, aplicação e retorno. EN começa em `en-a1-01`, mantendo `en-a1-11` como controle técnico; ES/FR/DE exigem recortes novos; IT/JA/KO integram e ampliam o que existe. Ver [matriz e ordem operacional](execucao-sete-idiomas.md).

**Aceites:** cada percurso cobre pré-requisitos e significado antes da cobrança, possui rubrica própria e formas de aplicação/retorno distintas; cenas adequadas a adolescentes e adultos; ensino não antecipa a solução da avaliação independente. Não confundir quantidade de alternativas com escrita produzida.

**Dependências:** P03 e matriz candidata de P01 para o idioma. **Escopo:** M por subfatia; não editar sete idiomas em uma rodada única. **Alvos:** fontes autorais, `teaching-pilot.js`, matriz e testes de conteúdo; exportação separada pelo coordenador. **Verificação:** auditoria de requisito/objetivo/forma, revisão humana registrada ou status candidato explícito.

### P05 · registrar exposições e evidências com compatibilidade

**Entrega:** registro de conteúdo realmente apresentado, identidade da variante/família e versão da política, com leitura do histórico atual.

**Aceites:** migração aditiva do esquema encontrado (v6 nesta leitura); idempotência/isolamento por perfil/idioma; histórico sem exposição conhecida fica desconhecido. Hash de `planJson` antigo é calculado sobre bytes preservados, sem reserializar com novos defaults; indicadores mantêm acesso às versões anteriores e não as escondem ao atualizar o curso.

**Dependências:** P02. **Escopo:** M. **Alvos:** `Entities.kt`, `AcclivitasDao.kt`, `AcclivitasDatabase.kt`, export de esquema e teste de migração. **Verificação:** fixture v6 em banco isolado → nova versão; sessões e journal existentes legíveis. Se exceder cinco arquivos de implementação, separar entidades/DAO da migração antes de editar.

### P06 · conectar pré-requisitos à prática nova

**Entrega:** oferecer ensino/diagnóstico quando faltar evidência de requisito no piloto; não confundir ausência de dado com erro.

**Aceites:** avaliação independente nova só usa dependências satisfeitas sob política declarada; exploração continua possível; sessões antigas em andamento conservam o snapshot/regra original.

**Dependências:** P03, P04, P05. **Escopo:** M. **Alvos:** `LearningEvidenceRepository.kt`, `KnowledgeRequirements.kt`, `SkillPracticeScreen.kt` e teste de jornada. **Verificação:** iniciante, conhecimento prévio diagnosticado, legado e troca de perfil/versão.

### P07 · persistir níveis progressivos de apoio

**Entrega:** pista leve → procedimento → exemplo paralelo → solução; estados se somam ao journal existente. Na prática, distinguir resposta inicial de resgate/autocorreção; não reabrir submissão final de sessão avaliada para oferecer novas chances de pontuação.

**Aceites:** auxílio máximo antes do envio acompanha a tentativa; reabertura é idempotente; resposta inicial e resgate posterior permanecem distinguíveis, sem sobrescrever erro inicial ou contar autocorreção como aplicação inédita. Ajuda posterior não altera a resposta já enviada e ajuda proibida é recusada no repositório.

**Dependências:** P04, P05. **Escopo:** M. **Alvos:** modelos de evidência, repositório, fonte autoral e testes. **Verificação:** consulta/submissão concorrentes, interrupção antes de exibir, solução revelada e retomada.

### P08 · apresentar a tutoria e o acesso claro à explicação

**Entrega:** Liva e controles mostram as pistas revisadas e permitem retomar a resposta. Validar uma composição HTML representativa antes de replicar em KMP.

**Aceites:** ajuda localizável sem depender só do gesto; rascunho/seleção/rolagem/foco preservados; padrão visual aprovado continua referência e novas pistas têm rótulo acessível.

**Dependências:** P07. **Escopo:** M por superfície, em rodadas sequenciais. **Alvos HTML:** `study-question-sheet.js`, `study-flow.css`, teste do painel e integração mínima. **Alvos KMP posteriores:** `SkillPracticeScreen.kt`, componente de apoio novo e teste UI. **Verificação:** navegador/capturas claro/escuro/200%/teclado/2D/3D; KMP e aparelho têm aceites próprios.

### P09 · oferecer relato voluntário de dificuldade

**Entrega:** “Preciso de ajuda”/relato equivalente encaminha a apoio por causa, aproveitando o roteiro de pesquisa anterior.

**Aceites:** motivo opcional com outro/não informar; nenhuma inferência de medo/desconhecimento a partir de pausa; estado de resposta preservado, pesquisa separada de nota/minutos.

**Dependências:** P07, P08. **Escopo:** M. **Alvos:** modelo/repositório de relato, componente UI e teste; persistência nova só após categoria validada, em migração própria se necessária. **Verificação:** omissão, falha técnica, leitura longa, interrupção e recusa de relato. Sem texto livre em telemetria automática.

### P10 · projetar evidência por competência e modalidade

**Entrega:** estados apresentados/apoiados/independentes/transferência/retenção com origem, recência e insuficiência de dados; preservar dados brutos e contagens atuais.

**Aceites:** acerto assistido não promove independência; mesma família não finge novidade; revisão atrasada e novo erro sinalizam necessidade de revisão sem apagar demonstrações anteriores.

**Dependências:** P05, P06, P07. **Escopo:** M. **Alvos:** `CompetencyProjection.kt` novo, `LearningEvidence.kt`, `LearningEvidenceRepository.kt` e testes puros. **Verificação:** casos limite descritos em [contratos](contratos.md), inclusive legado e modalidade alternativa.

**Checkpoint B:** base de percurso comum funciona nos sete idiomas com os formatos atuais. Não encerra o primeiro lote: P11/P12, P09 e P15/P24 mínimos devem entrar para cumprir escrita, relato e retorno. Sem apresentar múltipla escolha como produção escrita.

### P11 · suportar rascunho e resposta curta nas práticas

**Entrega:** estender a prática hoje limitada a CHOICE para texto curto com snapshot de formato e rascunho durável.

**Aceites:** respostas aceitas seguem rubrica/regras autorizadas; escolha antiga permanece legível; editar ou reabrir não cria nova tentativa nem perde texto.

**Dependências:** P05, P10. **Escopo:** M por fatia de dados e UI. **Alvos:** modelos de prática, repositório, `SkillPracticeScreen.kt` e testes de persistência/UI. Se formato exigir migração, fazê-la como subetapa antes de habilitar UI. **Verificação:** Unicode, retorno, encerramento, idioma e apoio concorrente.

### P12 · aplicar transferência escrita com objetivo limitado

**Entrega:** escrita curta em nova situação nos sete percursos, com rubricas delimitadas por idioma. EN trabalha os objetivos da unidade inicial de contato/apresentação; encontros permanecem controle posterior; outros idiomas usam seus objetivos, incluindo forma/bloco em JA/KO. HTML primeiro e depois repositório KMP, com equivalências e contrastes revisáveis.

**Aceites:** respostas alternativas válidas são cobertas pela rubrica; negação/dia/pessoa incorretos não são aceitos por semelhança superficial; resultado informa qual objetivo foi avaliado.

**Dependências:** P04, P11. **Escopo:** M. **Alvos:** conteúdo do piloto, integração do avaliador autorizado e fixtures positivas/negativas compartilhadas. **Verificação:** enunciados novos com resultados esperados revisados. Ajuste de correção geral pertence ao pipeline compartilhado, não a exceção por questão.

### P13 · tratar produção aberta com avaliação honesta

**Entrega:** escrita livre/comunicação com rubrica, autoavaliação ou revisão humana identificada. Sem corretor validado, fica prática, não aprovação automática.

**Aceites:** origem da avaliação visível; incapacidade técnica de julgar não vira erro do aluno; nenhum contador de domínio verificado/minutos é alimentado por autoavaliação.

**Dependências:** P11, P12. **Escopo:** M. **Alvos:** fluxo de produção guiada existente, modelos de evidência, UI e teste. **Verificação:** rubrica insuficiente, resposta válida fora de lista, autoavaliação e indisponibilidade. Avaliação semântica futura depende dos manifestos próprios, sem promoção nesta frente.

### P14 · recomendar a próxima prática por regras

**Entrega:** selecionar recuperar, aplicar, revisar ou avançar segundo dificuldade/evidência e conteúdo elegível; fornecer justificativa curta.

**Aceites:** decisão reproduzível por versão/entradas; não confundir reconhecimento com produção; usuário pode escolher outra prática elegível e política tem fallback para catálogo existente.

**Dependências:** P06, P10, P12. **Escopo:** M. **Alvos:** `LearningPolicy.kt` novo, ponto de integração no repositório/UI e testes de decisão. **Verificação:** matriz da pesquisa com aluno sem dados, dependente de ajuda, acerto independente, retenção frágil e falta de item adequado.

### P15 · adaptar a revisão pedagógica existente

**Entrega:** ajustar tarefa/intervalo à evidência, mantendo 1/3/7 como política-base e parametrização versionada. Incluir revisão de habilidade de nível anterior no mesmo idioma: `available()` hoje só lista o nível ativo, portanto essa ampliação precisa de resolução explícita por identidade, sem trocar silenciosamente o idioma/nível selecionado.

**Aceites:** solução revelada leva a prática com apoio reduzido; erro técnico não diminui estado linguístico; expansão de intervalo depende de aplicação/retorno adequados, sem alegar curva quantitativa de esquecimento.

**Dependências:** mínimo do primeiro lote usa P10 e agenda existente; adaptação completa depende de P14. **Escopo:** M por subfatia. **Alvos:** `PedagogicalReviewPolicy.kt` novo, `LearningEvidenceRepository.kt` e testes com relógio falso. **Verificação:** fronteiras de dia/fuso, retomada, mudança de política e revisão A1 sugerida enquanto A2 está selecionado; agenda avaliada de bônus fica preservada. 14/30 dias são opções de experimento futuro, não padrão cientificamente obrigatório.

### P16 · mostrar perfil de aprendizagem e próximo passo

**Entrega:** painel por modalidade/competência com evidência, necessidade de revisão e explicação da recomendação.

**Aceites:** sem dados aparece “Ainda não avaliado”; porcentagens ilustrativas da pesquisa nunca viram dados reais; conclusão/tempo ficam visualmente distintos de aprendizagem.

**Dependências:** P10, P14, P15. **Escopo:** M. **Alvos:** `SkillPracticeScreen.kt`, componente de indicadores e teste UI. **Verificação:** vazio, legado, habilidades desiguais, texto longo e acessibilidade. Prévia aprovada antes de replicar.

**Checkpoint C:** política determinística e rascunhos qualificados no host; sem rede neural, alteração de bônus ou certificação de nível.

### P17 · aprofundar o percurso italiano após o lote inicial

**Entrega:** reaproveitar `it-farewell`, contrastar a domani/arrivederci e exigir interpretação em outro diálogo.

**Aceites:** sentido ensinável rastreado; nova situação não é repetição literal; tradução editorial da expressão preservada.

**Dependências:** P03, P08, P10, P14. **Escopo:** M editorial/exportação. **Alvos:** fonte do piloto, matriz e testes. **Verificação:** revisão humana italiana e jornada sem ajuda/com ajuda; exportar derivados em rodada própria.

### P18 · aprofundar o procedimento japonês após o lote inicial

**Entrega:** destacar vogal anterior ao ー, retirar destaque e aplicar a outra combinação conhecida.

**Aceites:** leitura e significado previamente disponíveis; posição/duração escrita corretamente explicadas; evidência escrita não implica discriminação auditiva.

**Dependências:** P03, P08, P10. **Escopo:** M. **Alvos:** fonte JA, componente visual comum e teste de conteúdo/UI. **Verificação:** revisão japonesa, Unicode, fonte e glossário sem fragmentos; áudio entra em P20.

### P19 · aprofundar posição e função de ㅇ após o lote inicial

**Entrega:** inicial/final destacadas em blocos, comparação e nova composição conhecida.

**Aceites:** não atribuir ng ao início; blocos/jamo e sentido contextual preservados; romanização não substitui avaliação auditiva.

**Dependências:** P03, P08, P10. **Escopo:** M. **Alvos:** fonte KO, composição visual comum e testes. **Verificação:** revisão coreana, posição explícita, fonte, seleção e retomada; áudio entra em P20.

### P20 · oferecer escuta e contrastes sonoros revisados

**Entrega:** áudio local revisado para situações EN e contrastes JA/KO, com direitos/proveniência e vocabulário conhecido.

**Aceites:** capacidade/arquivo realmente disponíveis; repetição/velocidade/transcrição registradas como apoio definido; alternativa escrita muda modalidade efetiva e não conta como escuta.

**Dependências:** P12, P18, P19. **Escopo:** M por idioma e depois integração. **Alvos:** catálogo de mídia/porta existente, metadados de modalidade, UI e testes. **Verificação:** qualidade linguística humana, offline/falha/interrupção e aparelho autorizado. Não importar áudio de terceiros só porque foi citado na pesquisa.

### P21 · praticar produção oral e interação

**Entrega:** intenção comunicativa em resposta oral, com transcrição conferível, tentativa novamente e alternativa acessível.

**Aceites:** ASR não é avaliação completa de pronúncia/interação; falha de permissão/áudio é técnica; produção autoavaliada tem origem identificada e não promove domínio verificado.

**Dependências:** P13, P20. **Escopo:** M por integração de porta e UI. **Alvos:** fluxo/portas de fala existentes, evidência e testes. **Verificação:** aparelho e gravações autorizadas com rubrica humana; mocks qualificam apenas contrato. Não ligar gravação remota.

### P22 · praticar fluência com material familiar

**Entrega:** reutilizar linguagem já conhecida em situação comunicativa, com prática opcional de continuidade/eficiência.

**Aceites:** sem introduzir vocabulário novo como se fosse fluência; velocidade não bloqueia estudo nem penaliza necessidade de acesso; tempo técnico de interface não vira medida de proficiência.

**Dependências:** P12, P20, P21. **Escopo:** M editorial/UI. **Alvos:** planos/variantes, modo de prática e testes. **Verificação:** familiaridade e qualidade por modalidade; medir latência de aprendizagem separada de atraso técnico.

**Checkpoint D:** leitura, escrita, escuta e oralidade têm evidências próprias. Equilíbrio curricular é auditado ao longo do lote, sem quota rígida por sessão.

### P23 · permitir objetivos pessoais e estudo autônomo

**Entrega:** objetivo local opcional (viagem/trabalho/conversa/interesse ou próprio rótulo local), com sugestões pertinentes e opção de só estudar já existente preservada.

**Aceites:** escolha editável/dispensável; não muda saldo ou política de foco; interesse e retenção não são inferidos automaticamente de estudar sem recompensa.

**Dependências:** P14, P16. **Escopo:** M. **Alvos:** preferências e migração se necessária, seletor/justificativa e testes. **Verificação:** sem objetivo, troca de objetivo e idioma, isolamento de perfil e metas realistas. Pesquisa não comprova efeito do incentivo atual.

### P24 · implementar medidas e relatório local

**Entrega:** indicadores com denominadores e modalidade, ajuda, novidade/família e janelas temporais explícitas.

**Aceites:** tentativa assistida permanece no denominador geral; falha técnica/não oferecido/ausência são separados; exportação de pesquisa é explícita, local e minimiza dados.

**Dependências:** contrato mínimo/eventos P24a acompanha P02/P05 e o primeiro HTML integrado, sem depender de P15/P16; relatório consome P09/P10 e revisões quando disponíveis; P16 só para integração posterior ao painel completo. **Escopo:** M por subfatia. **Alvos:** projeção/relatório de evidência, serialização local e testes com exemplos sintéticos. **Verificação:** reconciliação de contagens, sem duplicar eventos e sem reaproveitar porcentagens fictícias da pesquisa. Ver [definições](validacao.md).

### P25 · pesquisa formativa HTML e aprendizagem/retorno Android

**Entrega:** pesquisa formativa de clareza/descoberta no HTML estável; M13 de aplicação e retorno principal de sete dias no Android estável. Acompanhamento de 30 dias é secundário planejado. Tarefas novas revisadas e metodologia congelada por superfície/versão.

**Aceites:** recrutamento/participação e critérios definidos antes da coleta; avaliador não vê a versão usada quando viável; retornos ausentes e estudo intermediário relatados, sem promessa de melhora percentual.

**Dependências:** revisão humana P01 dos sete percursos, P12, P24 mínimo e P26-Android de estabilidade/acesso para a coleta principal; P17/P18/P19 aprofundados não bloqueiam a pesquisa inicial; P20/P21/P22 somente se sua modalidade entrar no estudo. **Escopo:** pesquisa humana em lotes, fora de estimativa de sessões de programação. **Alvos:** protocolo versionado, relatórios de estudo e conjuntos reservados separados. **Verificação:** análise de episódios e contagens; efeito confirmatório exige cálculo amostral/diferença relevante, não um número arbitrário de entrevistas. Janela de 30 dias começa na exposição de cada participante.

### P26 · qualificar plataformas e recuperação

**Entrega:** P26-HTML estabilidade antes das sessões formativas; P26-Android estabilidade/acesso antes da coleta principal; P26b qualificação física/Apple por plataforma. Builds, offline, retomada, seleção/apoio, acessibilidade e evidências físicas são estados próprios, sem ciclo entre pesquisa e estabilidade.

**Aceites:** migrações/snapshots antigos compatíveis; ambos APKs passam; Apple só marcado compilado/testado mediante ambiente correspondente, sem equiparar host a aparelho.

**Dependências:** P26-HTML usa P08a/P09a/P11a/P12a/P24a; P26-Android usa P08b/P09b/P11b/P12b e dados/revisão/medidas implementados no lote. P16 completo e P25 não bloqueiam estabilidade. **Escopo:** M por plataforma/cenário. **Alvos:** testes compartilhados/Android/iOS e documentação; não alterar infraestrutura de distribuição automaticamente. **Verificação:** suites/builds pertinentes e TalkBack/VoiceOver/teclado em aparelhos autorizados. Preparação do estudo humano exige superfície estável adequada, mesmo quando outros gates ainda estiverem abertos.

### P27 · ampliar o catálogo por lotes

**Entrega:** ampliar A1 nos sete idiomas após verificar o lote de uma unidade por idioma; A2–B2 em planos próprios por competência. ES/FR/DE já integram o primeiro lote, com revisão própria.

**Aceites:** revisão humana por idioma; grafo/cobertura/itens de aplicação auditados; nova versão passa regressões e achados do estudo são resolvidos antes de escalar.

**Dependências:** P25, P26 e gates editoriais/modalidade do lote. **Escopo:** séries de tarefas M, sem exportação maciça única. **Alvos:** fontes autorais/exportadores/manifestos/testes de cada lote. **Verificação:** evidência do lote, sem promover cobertura estrutural a eficácia ou certificação CEFR.

## Execução e colaboração

O usuário autorizou colaboração, não uma implementação irrestrita nesta mensagem: a entrega atual é planejamento. Coordenador integra arquitetura, migrações, fontes compartilhadas, correção, exportação e revisão final. Features participa da investigação e revisão do plano em leitura e pode receber uma fatia fechada de implementação em rodada futura. Contribuições e limites desta rodada ficam registrados na rastreabilidade. Revisores humanos por idioma validam sentidos/áudio/rubricas; agentes não os substituem. Mídia entra quando houver brief de áudio/visual com fontes e direitos; Marketing pode revisar clareza de objetivos/textos quando necessário, sem definir eficácia.

Um escritor de checkout por rodada. Leituras, propostas e produção fora do checkout podem ser paralelas. Não assumir que existam dois desenvolvedores humanos disponíveis só porque o parecer cita esse cenário; o plano funciona com o coordenador e Features em turnos sequenciais.

Ordem operacional vigente: [rodadas de execução](execucao-sete-idiomas.md). Matriz candidata e calibração podem avançar em paralelo; contratos → sete autorias → dados/apoio → HTML com relato/escrita → KMP → revisão/relatório mínimos → estabilidade → sessões/retorno. P09, P11/P12 e P15/P24 mínimos são obrigatórios no primeiro lote; recomendação completa e P23 ficam para depois. Checkpoints a cada 2–3 incrementos para conferir contrato, regressões e material; revisão de produto/editorial usa resultado concreto, sem perguntar novamente por passos já autorizados.

Não há datas prometidas: pesquisa humana, revisão de sete idiomas, material sonoro e aparelhos não têm disponibilidade confirmada. S/M indicam tamanho de fatia, não prazo ou comprovação de custo. Se uma fatia superar cinco arquivos de implementação ou uma sessão focada, quebrá-la antes de editar e registrar dependências novas no checklist.

## Verificações na execução futura

Somente documentação foi alterada nesta rodada; comandos abaixo são verificações futuras, não testes executados agora.

```bash
node tools/build-kmp-curriculum.cjs --check
node --test design/acclivitas/tests/teaching-pilot.cjs design/acclivitas/tests/question-rules.cjs
node --test design/acclivitas/tests/study-question-sheet.cjs design/acclivitas/tests/study-translation.cjs
```

```bash
JAVA_HOME=/usr/lib/jvm/java-17-temurin-jdk ANDROID_HOME="$PWD/.tooling/android-sdk" GRADLE_USER_HOME="$PWD/.tooling/kmp-gradle" ./kmp/gradlew -p kmp :core:jvmTest :shared:jvmTest :shared:testAndroidHostTest :androidApp:testDebugUnitTest
```

```bash
JAVA_HOME=/usr/lib/jvm/java-17-temurin-jdk ANDROID_HOME="$PWD/.tooling/android-sdk" GRADLE_USER_HOME="$PWD/.tooling/kmp-gradle" ./kmp/gradlew -p kmp :androidApp:assembleDebug :androidApp:assembleNativeDebug
```

Conferir ambiente/tarefas no início de cada rodada e executar primeiro teste focal. Os novos validadores/testes serão acrescentados pelos incrementos responsáveis. Navegador deve ser o embutido do OpenBot quando a verificação usar navegação assistida; capturas web não validam Compose. Apple exige ambiente Mac/Xcode conforme os guias vivos.

## Riscos e decisões que precisam de evidência

| Risco | Tratamento e momento |
| --- | --- |
| Um acerto virar “domínio” | Projeção com origem/modalidade/recência e cobertura; não certificado nem probabilidade psicométrica. |
| Grafo bloquear indevidamente aluno/legado | Piloto opt-in/versionado; diagnóstico de conhecimento prévio; continuidade dos snapshots antigos. |
| Pistas contaminarem prova | Registro máximo de ajuda por tentativa; famílias reservadas fora do runtime e dos agentes exploratórios. |
| Produção válida receber incorreto | Rubrica e equivalências antes do modo verificado; prática aberta com revisão identificada. |
| Nova UI contrariar referência aprovada | Uma prévia concreta para escolher a apresentação da explicação; nenhuma replicação automática de faixa. |
| Usar áudio sem qualidade/direito ou medir fala via texto | Material próprio/licenciado, revisão humana e modalidade efetiva explícita. |
| Pesquisa virar mudança de concessão de minutos | Frente separada; nenhuma alteração na regra atual neste plano de competência. |
| Tamanho de catálogo esconder trabalho editorial | Publicação por lotes revisados; fonte gerada não aprova material. |

Questões para fechar na etapa correspondente: revisores e participantes disponíveis (P01/P25); composição do acesso textual à explicação (P08); política e rubrica da produção aberta (P13); parâmetros e diferença relevante da comparação (P25); aparelhos/ambiente Apple (P26). Essas dependências não impedem concluir este planejamento, mas impedem declarar as respectivas validações concluídas.

A revisão técnica de Features de 02/12 foi incorporada às subfatias e contratos de eventos/exposição, novidade, escrita e snapshots; ver [rastreabilidade](rastreabilidade.md). A decisão Q10 localiza clareza/descoberta no HTML e aprendizagem principal no Android estável. Não é necessário criar novo agente UX para esta entrega documental.

## Atualização de equipe · 02/12/2026

Após novo pedido do usuário, foi criado **Acclivitas · UX**, especialista persistente de experiência e aprendizagem. A dispensa de agente adicional registrada na entrega anterior descreve aquela rodada e está superada. Papel vigente: [UX](</home/city/OpenBot/Shared/Acclivitas/papeis/ux.md>). Primeira auditoria dos livros e fluxos em andamento, sem implementação ou alteração do escopo confirmado. O coordenador avaliará o repasse antes de integrar novas recomendações ao plano.
