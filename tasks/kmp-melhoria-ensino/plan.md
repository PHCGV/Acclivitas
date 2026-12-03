# Plano de execução · ensino progressivo e tradução contextual no KMP

Data do planejamento: 01/12/2026. **Atualização de execução:** M0–M11 implementados e validados tecnicamente no host; revisão humana/eficácia e M12–M14 pendentes. [Relatório da execução](../../output/kmp-ensino-m0-m11-2026-12-01/RELATORIO.md).

## Objetivo e alcance

Aplicar as melhorias discutidas: ensinar antes de avaliar, retirar apoio progressivamente, variar contextos, explicar erros, revisar depois de intervalos e acompanhar habilidades. Acrescentar a consulta de uma palavra estrangeira durante o exercício: selecionar **Hello** e ver **Olá**, sem abandonar a atividade nem perder a resposta.

A frente principal é o catálogo e a interface compartilhada KMP. Fontes autorais e prévia web serão mantidas coerentes para evitar que a próxima exportação apague as melhorias. Android legado e iOS SwiftUI separados não são atualizados automaticamente por esta entrega; alterações nessas superfícies exigem lotes próprios. A interface Compose comum será preparada para Android e iOS, com qualificação Apple em ambiente apropriado.

Este documento detalha e amplia o [plano pedagógico anterior](/home/city/OpenBot/Shared/Acclivitas/repasses/coordenador/2026-12-01-plano-melhoria-ensino-a1/PLANO.md), incluindo consulta contextual, persistência de assistência e integração. Não substitui os aceites C7 humanos nem C9 físicos do [catálogo](../kmp-catalogo-conclusao.md). Os documentos históricos `tasks/plan.md` e `tasks/todo.md` permanecem preservados. A execução desta frente usa este arquivo e seu [checklist](todo.md).

## O que já existe e será aproveitado

Leitura do código em `refactor/kmp` em 01/12/2026; a árvore contém alterações anteriores, que serão preservadas.

| Recurso observado | Ponto existente | Extensão necessária |
| --- | --- | --- |
| Ensino, vocabulário e prática guiada | `GuidedEntry.vocabulary`, `GuidedLearningRepository`, `GuidedLearningScreen` | Cobertura explícita dos pré-requisitos e prática de aplicação em situações novas. |
| Preparação e ajuda em português | `StudyPreparation`, `StudyFlowScreen`, menu em `StudyComponents.kt` | Consulta no trecho selecionado, com tradução contextual e registro de assistência. |
| Texto da atividade | `presentStudyQuestion` e `ActivityAndFeedbackScreen`; passagens usam `Text` | Mapear os trechos visíveis a entradas editoriais e conectar seleção, consulta e fechamento. |
| Revisão e vencimentos | `QuestionProgress.answer` usa intervalos de 1, 3 e 7 dias; `ReviewRules` seleciona itens | Reaproveitar a fila; associar novas variantes às habilidades e distinguir evidência com/sem ajuda. |
| Conteúdo versionado e integridade | `CurriculumCatalog`, exportador, hashes e snapshots | Metadados aditivos de habilidade/glossário; validar versões de sessões antigas. |
| Persistência | Room KMP, versão observada 5 | Migração aditiva para eventos pedagógicos quando o contrato for definido. |
| Progresso e bônus | Repositório/domínio, avaliação determinística | Preservar regras atuais; indicadores pedagógicos ficam separados. |

Não há neste fluxo lido uma consulta de tradução por seleção de palavra. A inspeção não é uma auditoria exaustiva de todas as superfícies do projeto. A documentação pedagógica da prévia web também descreve ensino existente; este plano reforça e verifica essa implementação em vez de recomeçá-la.

## Fluxo de aprendizagem proposto

**Objetivo → exemplo explicado → prática com ajuda → aplicação em contexto novo → feedback → revisão posterior.**

- Objetivo observável: localizar um horário, responder a um convite, compreender uma despedida ou aplicar uma regra de escrita.
- Exemplo: forma, significado, situação de uso e contraste relevante, com explicações concretas.
- Prática: pistas e tradução disponíveis. Uma consulta não é tratada como erro.
- Aplicação: situação inédita e sem palavra-resposta indicada. Caso o usuário consulte a tradução, a tentativa passa a compor o conjunto com ajuda. Outra variante permite demonstrar a mesma habilidade sem ajuda.
- Feedback: indicar a pista relevante e oferecer outra tentativa; repetir o mesmo item não basta para comprovar aplicação independente.
- Revisão: integrar às datas e seleção já existentes, incluindo variantes de habilidades anteriores. A política 1/3/7 atual é a referência inicial, sujeita à avaliação do piloto.

A nova sequência pedagógica pode ocorrer antes/depois da sessão avaliada existente. Não amplia silenciosamente uma lição elegível de cinco itens nem modifica o mínimo de acertos, elegibilidade ou bônus. Se futuramente houver proposta de alterar essas regras, haverá especificação própria.

## Tradução por palavra: contrato de produto

### Experiência

1. A pessoa toca uma palavra consultável em um enunciado, passagem, diálogo ou alternativa textual. A indicação é discreta e não transforma cada palavra em cartão.
2. Abre um pequeno painel junto ao texto, ou diálogo compacto quando houver pouco espaço: **Hello — Olá** e ação **Fechar**. Uma nota curta aparece somente se necessária ao sentido no contexto.
3. Fechar, voltar ou tocar fora restaura o ponto de leitura e preserva texto digitado, seleção da alternativa, rolagem e progresso. Consultar não submete resposta nem toca áudio automaticamente.
4. Além do toque, oferecer **Consultar palavra** no menu da atividade, com lista acessível dos termos daquele trecho. Teclado e leitor de tela chegam à mesma tradução sem exigir gesto de precisão.
5. Fora do conjunto disponível: **Tradução ainda não disponível para este trecho.** Não inventar um sentido nem abrir serviço remoto automaticamente.

O primeiro caso de aceite é uma ocorrência real de `Hello` no catálogo inglês de entrada, não uma tela fictícia. O lote inicial também inclui as expressões da unidade EN piloto e os casos IT/JA/KO. A expansão só declara cobertura do conjunto efetivamente revisado.

### Origem da tradução e cobertura

- Traduções em português brasileiro, editoriais, empacotadas e disponíveis offline. Reaproveitar pares de vocabulário existentes após validação; não extrair tradução do gabarito ou da explicação de correção.
- Associar idioma, unidade, item, campo exibido, ocorrência e sentido. O mesmo termo pode ter significados diferentes em contextos diferentes. Usar forma flexionada e expressão completa quando necessário.
- Uma expressão como `a domani` pode ser selecionada inteira. O painel explica o conjunto; não soma traduções isoladas que mudem o sentido.
- Espaços não bastam para segmentar japonês/coreano. Marcar trechos autorais, preservando kana, kanji, jamo, blocos Hangul, acentos e limites Unicode. Não tornar uma leitura de kanji uma regra universal.
- Proposta de metadados: entrada lexical com ID, idioma, expressão, sentido em português, contexto/revisão; ocorrência com item/campo/faixa textual e ID lexical. Os nomes finais serão definidos em M1. Faixas inválidas ou traduções ausentes geram relatório de cobertura e mensagem clara; não associação por palpite.
- Cobertura inicial: texto estrangeiro fornecido pelo curso nos recortes do piloto. Respostas livres digitadas pelo aluno, textos importados de baralhos e OCR de imagens ficam para futuras ampliações com contratos próprios. O painel não oferece o verso de flashcard, referência oculta ou transcrição ausente.
- Meta de cada lote: todas as ocorrências estrangeiras previstas na matriz daquele lote resolvem a tradução revisada. Contabilizar explicitamente as demais ocorrências e distinguir “consultável”, “nome próprio”, “tradução não aplicável” e “pendente”. Sete idiomas no catálogo não significam dicionário integral pronto.

### Ajuda e avaliação

| Situação | Regra proposta |
| --- | --- |
| Aprender/praticar/revisar em modo de estudo | Tradução disponível; registrar ajuda efetivamente mostrada. |
| Lições e checkpoints atuais | Preservar regras de nota/bônus; registrar consulta e separar o indicador pedagógico com ajuda. Não reclassificar retroativamente históricos. |
| Nova atividade de aplicação independente | Começa sem tradução aberta. Solicitar ajuda continua possível e converte a evidência para “com ajuda”; oferecer variante reservada para nova tentativa independente. |
| Prova reservada sem consulta | Informar regra antes de iniciar; recurso indisponível na tentativa avaliada. Oferecer saída para prática com ajuda sem enviar respostas da prova nem marcar aprovação. Seguir as regras da instituição. |
| Correção/revisão após responder | Permitir consulta, mantendo separada a ajuda pós-resposta da assistência anterior à resposta. |

A correção continua **Correto / Equivalente / Incorreto**. “Com ajuda” é uma característica da tentativa, não uma nova decisão de correção nem uma penalidade. A atividade de leitura pode legitimamente conter a resposta na passagem; é a instrução que não deve entregar diretamente a solução.

## Registro e arquitetura propostos

Acréscimos serão versionados e compatíveis com dados antigos; nomes abaixo são propostas, não APIs já existentes.

| Contrato | Dados mínimos e responsabilidade |
| --- | --- |
| Habilidade editorial | ID estável, idioma/nível, objetivo, pré-requisitos, exemplos, atividades e variantes de revisão. |
| Resolução lexical | Item + versão congelada + campo/ocorrência → sentido revisado ou indisponibilidade; componente comum sem rede. |
| Evento de ajuda | ID idempotente, perfil, curso/versão, sessão/tentativa/item, entrada lexical, tipo de ajuda e momento antes/depois da resposta. Não registrar texto livre do aluno por padrão. |
| Evidência de habilidade | Resultado, modalidade, variante, assistência e instante; origens distintas para diagnóstico, prática, aplicação e retenção. |
| Indicadores | Contagens transparentes: sem evidência, praticado com ajuda, demonstrado sem ajuda, revisão prevista. Evitar rótulo de domínio/certificação por um único acerto. |

O repositório valida a identidade da tentativa e registra a intenção de consulta antes de autorizar a exibição; a UI confirma a apresentação. Intenção pendente não conta como acerto independente até reconciliação. Tradução ausente não é ajuda recebida. Reabertura do painel na mesma ocorrência é idempotente para classificar assistência, embora consultas totais possam ter contador próprio. Definir e testar retomada após encerramento do processo e corrida consulta/submissão.

Não inferir “sem ajuda” de históricos sem eventos: usar estado **desconhecido/legado**. Consulta pós-resposta não altera a classificação da resposta anterior. Toda evidência é isolada por perfil, idioma, versão e tentativa. O acesso lexical usa o snapshot da sessão; atualização do curso não pode misturar glossário novo com avaliação antiga.

Eventos locais em Room; exportação anonimizada para o piloto somente dentro do escopo de pesquisa autorizado. Nenhum analytics remoto ou novo modelo de correção é necessário. A migração parte do esquema efetivamente encontrado no início da implementação, observado como v5 nesta leitura.

## Recortes iniciais e expansão

| Recorte | Mudança pedagógica | Consulta a validar |
| --- | --- | --- |
| Inglês de entrada, `en-a1-01` | Verificar significado antes da primeira cobrança e demonstrar seleção no exercício real. | `Hello → Olá`, com pontuação e ocorrência em mais de um campo. |
| Inglês, `en-a1-11`, Combinar um encontro simples | Aviso, diálogo e mensagem; mudar dia/local, com resposta independente. | Termos e expressões contextuais do recorte, sem expor gabarito oculto. |
| Italiano, primeira lição | Ensinar explicitamente “até amanhã” e contrastar situações de despedida. | Expressão `a domani` como unidade de sentido. |
| Japonês, fundamentos de katakana | Demonstrar a vogal anterior a `ー`; aplicar a outra palavra de leitura conhecida. | Segmentação curada e sentido da palavra; regra de escrita acessível na explicação. |
| Coreano, fundamentos | Comparar posição inicial/final de `ㅇ` e recompor blocos conhecidos. | Palavra/bloco selecionável sem quebrar jamo ou exibir leitura inventada. |

Após o piloto: fechar A1 de EN/IT/JA/KO por lotes; incluir ES/FR/DE A1 com a mesma matriz e revisão. A2–B2 seguem em lotes próprios, reduzindo apoio inicial conforme objetivo e mantendo consulta voluntária onde permitida. Fala/escuta exigem validação real e são relatadas por modalidade.

## Execução em incrementos verificáveis

Cada incremento é uma sessão focada; se ultrapassar cinco arquivos de implementação, dividir antes de editar. Os arquivos indicados são alvos prováveis e precisam ser relidos. Arquivos novos estão identificados como propostos. Há um escritor por rodada; o coordenador integra arquivos compartilhados. Features pode receber escopo fechado somente após liberação; este planejamento não inicia delegação.

### M0 · congelar piloto e medidas

**Entrega:** matriz objetivo → ensino anterior → prática → aplicação → revisão; conjuntos autorais separados de diagnóstico, aplicação imediata e retenção, com versões congeladas.

**Aceites:** (1) cada pré-requisito cobrado tem exposição verificável ou informação na passagem; (2) conjuntos sem ajuda não reutilizam respostas ensinadas como roteiro; (3) baseline e denominadores por habilidade/modalidade registrados.

**Verificação:** revisão documental e rubricas por idioma, sem usar Cambridge já visto como conjunto reservado.

**Dependências:** nenhuma. **Escopo:** médio, documentação/dados autorais do piloto.
**Arquivos:** este plano, `pilot-matrix.json` e `measurement-protocol.md` propostos nesta pasta.

### M1 · definir metadados lexicais e compatibilidade

**Entrega:** contrato de entradas, ocorrências e revisão editorial; escolha explícita de extensão do catálogo e identidade lexical.

**Aceites:** (1) cobre Hello, expressão italiana e spans JA/KO; (2) pacotes antigos sem campos novos continuam legíveis; (3) alterações recebem versão/hash sem invalidar silenciosamente snapshots.

**Verificação:** exemplos de serialização e casos de faixa inválida, ambiguidade e ausência.

**Dependências:** M0. **Escopo:** médio.
**Arquivos:** `CurriculumCatalog.kt`, `LexicalModels.kt` proposto, exportador e teste/fixture de catálogo; mapa de caminhos abaixo.

### M2 · resolver tradução no catálogo local

**Entrega:** caminho completo ocorrência → entrada lexical → tradução contextual/indisponibilidade, sem dependência de rede. M2a cobre o resolvedor com fixtures; M2b adiciona à fonte autoral a ocorrência Hello e regenera o recorte pelo exportador, criando dados reais para M4. Não editar somente o JSON gerado.

**Aceites:** (1) Hello retorna Olá na ocorrência correta; (2) sentido não atravessa idioma/versão; (3) não consulta referência/gabarito oculto como fallback.

**Verificação:** testes de resolução com pontuação, repetição, Unicode, expressão composta, versão antiga e ausência.

**Dependências:** M1. **Escopo:** médio.
**Arquivos:** M2a: `LexicalLookup.kt` e `LexicalLookupTest.kt` propostos, `CurriculumCatalog.kt`. M2b: fonte pedagógica lexical proposta ou existente, exportador e fixture de cobertura; recursos gerados pelo fluxo oficial.

### M3 · persistir assistência por tentativa

**Entrega:** eventos locais e migração aditiva; distinguir desconhecido, sem ajuda, com ajuda e consulta pós-resposta.

**Aceites:** (1) isolamento por perfil/versão e idempotência; (2) consulta/submissão concorrente ou retomada não produz falsa independência; (3) abertura não altera nota, saldo, conclusão nem bônus.

**Verificação:** teste de migração a partir do esquema atual e cenários transacionais consulta → encerramento → retomada, indisponibilidade e submissão repetida.

**Dependências:** M1. **Escopo:** médio; redividir migração se necessário.
**Arquivos:** `Entities.kt`, `AcclivitasDao.kt`, `AcclivitasDatabase.kt`, `LearningEvidenceRepository.kt` e teste propostos. Integração ao `RoomStudyRepository` fica em M5.

### M4 · selecionar palavra e abrir tradução no exercício

**Entrega:** componente de texto consultável, painel compacto e opção acessível no menu; primeiro percurso com Hello no catálogo real.

**Aceites:** (1) tocar Hello mostra Olá offline; (2) fechar mantém rascunho, alternativa e foco; (3) termos não disponíveis explicam o estado, sem tradução inventada.

**Verificação:** teste Compose da passagem e alternativa textual, teclado/menu, texto 200%, tema claro/escuro e consulta repetida. Teste de leitura de tela em aparelho em M14.

**Dependências:** M2, M3. **Escopo:** médio.
**Arquivos:** `ConsultableText.kt` proposto, `StudyActivityScreen.kt`, `StudyComponents.kt`, teste UI proposto. `ChoiceAnswersBlock` é privado em `StudyActivityScreen.kt`; integrar sem duplicar o componente.

### M5 · conectar modos de ajuda ao fluxo

**Entrega:** política de consulta nos exercícios e nas novas aplicações, com evidência persistida e uma variante sem ajuda após prática assistida.

**Aceites:** (1) nenhuma tentativa consultada é contada como independente; (2) modo reservado informa restrição e oferece prática; (3) regras legadas de aprovação e bônus preservadas.

**Verificação:** jornadas repositório/UI com consulta antes/depois, explicação geral, rascunho e retomada. Incluir ajuda já existente, não apenas a nova tradução, no classificador pedagógico.

**Dependências:** M3, M4. **Escopo:** médio.
**Arquivos:** `RoomStudyRepository.kt`, `StudyFlowScreens.kt`, política de ajuda proposta e testes de jornada. Se contrato novo exigir mudança adicional no `StudyRepository.kt`, separar a ligação da UI.

**Checkpoint A:** caminho real exercício → seleção → tradução → retorno → resposta → resultado verificado; migração e regressão de bônus aprovadas. Não ampliar glossário antes desse caminho funcionar.

### M6 · corrigir despedida italiana e demonstrar regra japonesa

**Entrega:** significado/contexto italiano antes da pergunta; exemplo anotado de duração japonesa seguido de aplicação em outra palavra conhecida.

**Aceites:** (1) explicação aparece antes da cobrança; (2) tarefa inédita tem pré-requisitos ensinados; (3) sentido, leituras e variantes recebem revisão do idioma.

**Verificação:** paridade da fonte e sequência guiada; reproduzir os bloqueios antigos com as novas variantes, distinguindo falha do simulador e conteúdo.

**Dependências:** M0. **Escopo:** médio, até cinco arquivos; pode ser dividido por idioma.
**Arquivos:** `learning-pedagogy.js`, `pedagogy-data.js`, fonte japonesa pertinente e testes de conteúdo.

### M7 · reforçar posição do ㅇ no coreano

**Entrega:** contraste inicial/final, composição guiada e aplicação em blocos diferentes dos exemplos.

**Aceites:** (1) posição e som/silêncio explicitados; (2) grafia não fragmentada pela seleção; (3) exercício novo e feedback revisados.

**Verificação:** jornada guiada e testes existentes de escrita; avaliação escrita não vale como teste de percepção sonora.

**Dependências:** M0. **Escopo:** médio.
**Arquivos:** `learning-pedagogy.js`, `pedagogy-data.js`, fonte coreana pertinente, teste de escrita afetado.

### M8 · aplicar a sequência à unidade inglesa piloto

**Entrega:** en-a1-11 com exemplo explicado, prática assistida, aviso/diálogo novo e feedback dirigido ao erro.

**Aceites:** (1) novo contexto exige a habilidade ensinada; (2) enunciado independente não indica palavra-resposta; (3) há variante para reaplicação após ajuda/erro.

**Verificação:** rubrica editorial e testes do fluxo nos estados aprender/praticar/aplicar. Confirmar onde está a fonte efetiva antes de editar ativos gerados.

**Dependências:** M0, M5. **Escopo:** médio.
**Arquivos:** `tools/generate-english-course.py` (fonte inglesa observada), `learning-pedagogy.js`, `progressive-learning.js`, teste de conteúdo/jornada. O gerador produz `android/app/src/main/assets/course/english_a1_b2.json`; `tools/build-preview-course.cjs` sincroniza as amostras da prévia. Conferir esse encadeamento e os overlays antes de regenerar para preservar correções já presentes.

### M9 · exportar recortes e integrar apresentação KMP

**Entrega:** metadados lexicais, habilidades e revisões exportados; interface ensina o mesmo material que a fonte.

**Aceites:** (1) regeneração reproduz o pacote e os hashes; (2) preparação/glossário e ocorrências aparecem nos recortes; (3) sessões antigas permanecem legíveis e progresso não é reconcedido.

**Verificação:** exportador em modo de conferência, auditoria de catálogo, testes de integridade e capturas Compose dos recortes.

**Dependências:** M1, M4–M8. **Escopo:** dividir em M9a exportador/fixtures e M9b UI; saídas JSON geradas não são reautoria manual.
**Arquivos:** `tools/build-kmp-curriculum.cjs`, modelos de catálogo, `CurriculumScreens.kt`, testes afetados e recursos gerados.

**Checkpoint B:** cinco recortes executáveis, revisões linguísticas identificadas, erros com nova tentativa e nenhuma exposição de referência oculta. Confirmar cobertura lexical do lote; material ainda sem revisão fica explicitamente candidato.

### M10 · revisar habilidades com variantes

**Entrega:** ligação entre habilidade e itens/variantes, reaproveitando seleção e vencimentos 1/3/7 atuais. Consulta sugere prática/revisão; não é erro automático.

**Aceites:** (1) habilidade consultada reaparece em outra situação; (2) fila/retomada por perfil e idioma preservadas; (3) prática pedagógica sem nota não altera revisões recompensadas ou bônus indevidamente.

**Verificação:** relógio de teste nos vencimentos, erro/acerto assistido/independente, revisão atrasada e duplicação de sessão.

**Dependências:** M5, M9. **Escopo:** médio; integrar sem reescrever o agendador.
**Arquivos:** repositório de evidência proposto, `RoomStudyRepository.kt`, `CurriculumProgress.kt`, testes de revisão; `FocusReviewRules.kt` só se uma necessidade concreta justificar mudança.

### M11 · mostrar evidência por habilidade

**Entrega:** visão simples com habilidades praticadas com ajuda, demonstradas sem ajuda e previstas para revisão.

**Aceites:** (1) resultados exibem contagens e modalidade; (2) histórico legado não vira independência presumida; (3) progresso da trilha e saldo continuam distintos.

**Verificação:** estados vazio, somente legado, ajuda, mistura de modalidades e reinício; capturas claro/escuro/200%.

**Dependências:** M10. **Escopo:** médio.
**Arquivos:** consulta no repositório de evidência, apresentação proposta, `CurriculumScreens.kt`, teste UI.

### M12 · calibrar o laboratório sem contaminar provas

**Entrega:** leitor de memória fechada com aplicações verificáveis de regras e extração de fatos; nova bateria autoral separada das amostras já abertas.

**Aceites:** (1) cada resposta cita o ensino/estímulo que a sustenta; (2) controles sem ensino impedem conhecimento linguístico não recebido; (3) itens de leitura permitem fatos da própria passagem sem exigir resposta literal na memória.

**Verificação:** controles negativos por tipo de tarefa: memória vazia pode extrair fato se o estímulo e as operações explicitamente fornecidas bastarem; não pode demonstrar conhecimento de idioma não ensinado. Testar mudança de negação, pessoa, tempo e posição. Registrar causa de abstenção em separado.

**Dependências:** M0, M9. **Escopo:** médio por comportamento, laboratório JVM de simulação.
**Arquivos:** `ClosedLessonMemory*.kt` existentes e regressões da simulação. Sem treinamento/promoção de modelos de produção.

**Checkpoint C:** relatório técnico por recorte e habilidade, ajuda e modalidades separados; correções de laboratório não são alegadas como eficácia do curso.

### M13 · medir com iniciantes e revisão editorial

**Entrega:** comparar lição atual e revisada com diagnóstico, tarefa inédita imediata e retenção após uma semana, como janela proposta.

**Aceites:** (1) tempo de exposição comparável e conjuntos equivalentes; (2) avaliador de respostas abertas desconhece a versão estudada; (3) divulgar denominadores, perdas de acompanhamento, uso de ajuda e incerteza.

**Verificação:** protocolo congelado antes da coleta, revisão por idioma e relatório anonimizado. Definir recrutamento, tamanho da amostra e diferença mínima relevante antes do estudo principal, com base na viabilidade e variabilidade do piloto. Não inventar uma taxa de sucesso ou um tamanho suficiente sem esses dados.

**Dependências:** M9–M12 e disponibilidade de revisores/iniciantes. **Escopo:** pesquisa humana; não é fechada por simulação.
**Arquivos:** protocolo de M0 e relatório por idioma em saída própria.

### M14 · qualificar plataformas e ampliar por lotes

**Entrega:** testes/builds/capturas novos, qualificação Android/iOS e ampliação editorial A1 por idioma; somente depois, A2–B2.

**Aceites:** (1) fluxo offline e retomada em aparelho, TalkBack/VoiceOver, seleção JA/KO e painel com texto ampliado; (2) cada lote com cobertura lexical e ensino/avaliação revisados; (3) prova institucional nova e reservada somente depois da conclusão interna, com regra de consulta explícita.

**Verificação:** suíte e builds abaixo; Apple em Mac/Xcode e iPhone; relatório por modalidade e instituição. Cambridge já exposto não serve como avaliação cega futura. Escolher outra forma oficial ainda não aberta, com condições de uso conferidas. Não submeter formulários institucionais ou publicar resultados em nome do usuário nesta tarefa.

**Dependências:** M13 para alegar melhora; aceites técnicos de M9/M11 podem avançar antes da pesquisa, identificados como técnicos. **Escopo:** um lote/idioma por rodada; Android físico e Apple têm marcos próprios.
**Arquivos:** fontes de cada lote, recursos regenerados, testes afetados, `TEST_REPORT.md`, limitações e repasse.

## Mapa de arquivos para quem implementar

Prefixo comum de dados: `kmp/shared/src/commonMain/kotlin/br/com/acclivitas/prototype/shared/data/`.
Prefixo comum de UI: `kmp/shared/src/commonMain/kotlin/br/com/acclivitas/prototype/shared/ui/`.

- [Modelos/catálogo](../../kmp/shared/src/commonMain/kotlin/br/com/acclivitas/prototype/shared/data/CurriculumCatalog.kt), [preparação/sessão](../../kmp/shared/src/commonMain/kotlin/br/com/acclivitas/prototype/shared/data/StudyModels.kt), [ensino guiado](../../kmp/shared/src/commonMain/kotlin/br/com/acclivitas/prototype/shared/data/GuidedLearningRepository.kt).
- [Repositório](../../kmp/shared/src/commonMain/kotlin/br/com/acclivitas/prototype/shared/data/RoomStudyRepository.kt), [interface do repositório](../../kmp/shared/src/commonMain/kotlin/br/com/acclivitas/prototype/shared/data/StudyRepository.kt), [entidades](../../kmp/shared/src/commonMain/kotlin/br/com/acclivitas/prototype/shared/data/db/Entities.kt), [DAO](../../kmp/shared/src/commonMain/kotlin/br/com/acclivitas/prototype/shared/data/db/AcclivitasDao.kt), [banco](../../kmp/shared/src/commonMain/kotlin/br/com/acclivitas/prototype/shared/data/db/AcclivitasDatabase.kt).
- [Atividade](../../kmp/shared/src/commonMain/kotlin/br/com/acclivitas/prototype/shared/ui/StudyActivityScreen.kt), [fluxo](../../kmp/shared/src/commonMain/kotlin/br/com/acclivitas/prototype/shared/ui/StudyFlowScreens.kt), [menu/ajuda](../../kmp/shared/src/commonMain/kotlin/br/com/acclivitas/prototype/shared/ui/StudyComponents.kt), [trilha/ensino](../../kmp/shared/src/commonMain/kotlin/br/com/acclivitas/prototype/shared/ui/CurriculumScreens.kt), [apresentação da questão](../../kmp/shared/src/commonMain/kotlin/br/com/acclivitas/prototype/shared/presentation/QuestionPresentation.kt).
- [Revisão comum](../../kmp/core/src/commonMain/kotlin/br/com/pausa/core/FocusReviewRules.kt), [progresso apresentado](../../kmp/shared/src/commonMain/kotlin/br/com/acclivitas/prototype/shared/presentation/CurriculumProgress.kt).
- [Pedagogia autoral](../../design/acclivitas/previews/learning-pedagogy.js), [dados pedagógicos](../../design/acclivitas/content/pedagogy-data.js), [preparação da prévia](../../design/acclivitas/previews/tres-direcoes/progressive-learning.js), [autoria](../../design/acclivitas/content/course-authoring.js), [japonês](../../design/acclivitas/content/japanese-a1-b2-data.js), [coreano](../../design/acclivitas/content/korean-a1-b2-data.js).
- [Gerador inglês](../../tools/generate-english-course.py), [sincronizador da prévia](../../tools/build-preview-course.cjs).
- [Exportador](../../tools/build-kmp-curriculum.cjs), [auditor do catálogo](../../tools/audit-kmp-catalog.cjs), [recursos empacotados](../../kmp/shared/src/commonMain/composeResources/files/curriculum/manifest.json).
- [Jornada de repositório](../../kmp/shared/src/jvmTest/kotlin/br/com/acclivitas/prototype/shared/data/StudyRepositoryJourneyTest.kt), [catálogo](../../kmp/shared/src/jvmTest/kotlin/br/com/acclivitas/prototype/shared/data/CurriculumCatalogTest.kt), [jornada Compose Android](../../kmp/androidApp/src/test/kotlin/br/com/acclivitas/prototype/CurriculumJourneyUiTest.kt).

## Dependências e ordem recomendada

```mermaid
flowchart TD
  M0["M0 · matriz e medidas"] --> M1["M1 · contrato lexical"]
  M1 --> M2["M2 · resolução offline"]
  M1 --> M3["M3 · assistência persistida"]
  M2 --> M4["M4 · seleção e painel"]
  M3 --> M4
  M4 --> M5["M5 · modos de ajuda"]
  M0 --> P["M6–M8 · recortes de ensino"]
  M5 --> P
  P --> M9["M9 · exportar e integrar"]
  M9 --> M10["M10 · revisão por habilidade"]
  M10 --> M11["M11 · indicadores"]
  M9 --> M12["M12 · laboratório calibrado"]
  M11 --> M13["M13 · avaliação humana"]
  M12 --> M13
  M13 --> M14["M14 · qualificação e lotes"]
```

O diagrama agrupa recortes; M6/M7 podem ser preparados após M0, enquanto M8 exige M5. As escritas de fontes compartilhadas permanecem sequenciais. Primeiro executar M0–M5 com Hello; depois fechar os recortes M6–M9. Revisores humanos podem avaliar candidatos antes da qualificação física, sem declarar integração aprovada.

## Verificações e evidências previstas

Comandos abaixo são para a implementação futura, **não foram executados como validação de produto nesta tarefa documental**. Conferir ambiente/tarefas no início da rodada. O auditor escreve evidências no diretório passado; escolher pasta nova por rodada para preservar resultados anteriores.

A partir da raiz do repositório:

```bash
node tools/build-kmp-curriculum.cjs --check
node tools/audit-kmp-catalog.cjs output/kmp-melhoria-ensino/rodada-01/catalog-audit
node --test design/acclivitas/tests/question-rules.cjs design/acclivitas/tests/writing-learning.cjs design/acclivitas/tests/tres-direcoes-asian-data.cjs
```

A partir de `kmp/`, testes pertinentes a cada incremento e integração/build no fechamento:

```bash
./gradlew :core:jvmTest :core:testAndroidHostTest :shared:jvmTest :shared:testAndroidHostTest :androidApp:testDebugUnitTest
./gradlew :androidApp:assembleDebug :androidApp:assembleNativeDebug
```

Com Mac/Xcode, validar fonte comum e aplicação iOS pelo [guia KMP](../../kmp/README.md). Compilação ou teste no host Android não valida seleção nativa, gesto, VoiceOver, TalkBack ou comportamento físico.

Pacote de cada rodada: baseline incluindo não rastreados, matriz/versões, testes e builds com resultados novos, capturas, cobertura lexical por campo, cenários indisponíveis e relatório por achado. Autorrevisão em duas passagens: comportamento/ensino; depois dados/retomada/assistência/bônus. Não declarar revisão independente feita pelo mesmo agente.

## Medição de sucesso e decisões de expansão

| Indicador | Denominador e interpretação |
| --- | --- |
| Aplicação independente | Acertos sem ajuda / tarefas inéditas oferecidas sem ajuda; ajuda solicitada, omissão e indisponibilidade aparecem em categorias próprias. |
| Retenção | Acertos independentes no acompanhamento / tarefas oferecidas nessa sessão; informar também participantes previstos e ausentes. |
| Dependência de ajuda | Tentativas com ajuda / tentativas elegíveis; separar consulta de palavra, explicação e dica. Menor consulta isolada não prova melhora. |
| Conclusão e esforço | Participantes que concluem / iniciados, tempo comparável e abandonos por etapa. |
| Cobertura editorial | Ocorrências previstas com tradução revisada / ocorrências elegíveis do lote; pré-requisitos ensinados / pré-requisitos cobrados. |
| Integridade | Sessões antigas legíveis, isolamento de perfis e ausência de reconcessão/duplicação nas regressões pertinentes. |

Manter o denominador das tarefas ofertadas mesmo quando há pedido de ajuda; não melhorar artificialmente a taxa removendo dificuldades. Relatar também a precisão entre respostas independentes emitidas, com denominador explícito. Métricas por habilidade, idioma e modalidade, sem somar texto, fala e escuta como se fossem equivalentes.

Ampliação depende de revisão editorial, funcionamento técnico e evidência humana favorável conforme protocolo congelado. Sem amostra suficiente, classificar como exploratório. Caso não haja ganho, revisar o recorte e repetir com novo conjunto reservado, em vez de ajustar o conteúdo à prova institucional.

## Riscos e limites

| Risco | Tratamento previsto |
| --- | --- |
| Consultar entrega a resposta de uma questão simples | Permitido no estudo e registrado como ajuda; nova variante verifica independência. Provas reservadas têm política própria anunciada. |
| Tradução literal enganosa ou expressão polissêmica | Sentido por ocorrência/contexto, revisão humana e mensagem de ausência. |
| Dependência permanente de tradução | Retirada progressiva do apoio inicial, tarefas inéditas e revisão posterior; consulta voluntária não recebe punição. |
| Glossário parcial anunciado como completo | Relatório por lote e idioma, com pendências visíveis. |
| Atualização muda identidade e perde progresso | Snapshots, hashes e migração testada; identidade de item preservada quando objetivo não muda; nova atividade recebe ID próprio. |
| Ajuda esquecida ao reiniciar ou submeter simultaneamente | Persistência transacional/idempotente e estado pendente conservador. |
| Repetir Cambridge aberto inflaciona aferição | Novo conjunto institucional reservado e correção separada; respeitar condições de uso. |
| Simulador literal confundido com aprendiz humano | Calibrar controles por tarefa e manter resultados simulados e humanos separados. |
| Palavra pequena ou seleção JA/KO inacessível | Alternativa por menu/lista, foco, Unicode e validação física de leitores de tela. |

## Fontes e duração

O [IES/WWC](https://ies.ed.gov/ncee/wwc/PracticeGuide/1) orienta espaçamento, exemplos resolvidos e recuperação ativa; a aplicação específica é uma proposta a testar no Acclivitas. Os [descritores do QECR](https://www.coe.int/en/web/common-european-framework-reference-languages/cefr-descriptors-search) orientam capacidades comunicativas e condições de apoio. Consulta em 01/12/2026. Nenhuma fonte citada comprova eficácia deste app.

Não há prazo total confiável antes de medir o lote inicial e obter disponibilidade editorial/humana/Apple. Dimensionamento: 15 incrementos M0–M14, com M9 dividido por exportação/UI e M14 por idioma/plataforma. M0–M5 formam o primeiro marco técnico; M6–M11 completam o piloto de ensino; M12–M13 avaliam instrumento e aprendizagem; M14 qualifica e amplia. Medir esforço real no primeiro marco para estimar os demais. A retenção exige ao menos o intervalo de acompanhamento proposto após a primeira sessão, além de recrutamento e análise.

## Primeiro trabalho executável

Executar M0 e M1; em seguida M2–M5 até o aluno consultar **Hello → Olá** no exercício real com resposta preservada e assistência registrada. Fechar M6–M9 com os recortes de ensino antes de ampliar o catálogo. Esse foi o primeiro incremento proposto na entrega de planejamento. O usuário autorizou posteriormente executar M0–M11; a rodada correspondente implementou o escopo técnico sem mudar as regras de nota/bônus, acessar bases reais, publicar ou instalar. Aceites humanos e físicos continuam separados.

## Registro da execução M0–M11

Em 01/12/2026: 272 execuções de testes host (54 core JVM + 54 core Android host + 88 shared JVM + 76 Android/Compose host), zero falhas/erros/ignorados reportados; 17 testes Node aprovados. `shared:testAndroidHostTest` não possui fontes de teste e não acrescenta casos a essa soma. Dois APKs compilados e catálogo embutido conferido. 18 capturas reais de composição, com inspeção visual por amostra. As suítes incluem métodos de experimento opt-in que retornam sem executar a simulação; nenhuma nova rodada MiroFish/prova externa foi aplicada.

A consulta lexical inicial contém 193 ocorrências autorais em EN/IT/JA/KO, com mensagem de ausência para conteúdo não cadastrado. O lote tem cinco habilidades e 15 variantes de prática; três formas escritas candidatas por habilidade foram congeladas separadamente e não são exportadas ao app. Traduções e material continuam candidatos à revisão humana. A consulta foi implementada no KMP; a prévia web recebeu as explicações compartilhadas, sem novo mecanismo de consulta.

Revisão por habilidade usa `QuestionProgress` 1/3/7 em uma fila pedagógica sem bônus, acessível em **Idiomas → Minhas habilidades**. A revisão avaliada original permanece funcionando. Ajuda numa questão da trilha com habilidade vinculada também programa uma revisão pedagógica. Indicadores separam aplicação inédita, repetição, revisão, atividade guiada e histórico desconhecido.

Conferir o relatório para arquivos, comandos, hashes, cenários e limites. O checkpoint editorial B, M12, M13 e qualificação física/Apple continuam abertos.
