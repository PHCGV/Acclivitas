# Contratos propostos · competências, apoio e adaptação

Complemento do [plano](plan.md). Documento de projeto, não esquema já implementado nem escala de proficiência validada. As definições abaixo serão implementadas e testadas nos incrementos indicados.

## 1. Mapa dos arquivos responsáveis

Prefixos do checkout:

- Dados comuns: `kmp/shared/src/commonMain/kotlin/br/com/acclivitas/prototype/shared/data/`.
- Interface comum: `kmp/shared/src/commonMain/kotlin/br/com/acclivitas/prototype/shared/ui/`.
- Núcleo de avaliação: `kmp/core/src/commonMain/kotlin/br/com/pausa/core/`.
- Testes de dados: `kmp/shared/src/jvmTest/kotlin/br/com/acclivitas/prototype/shared/`.
- Fontes autorais: `design/acclivitas/content/`; prévia: `design/acclivitas/previews/tres-direcoes/`.

| Responsabilidade | Arquivo atual | Extensão proposta |
| --- | --- | --- |
| Competência/variantes | [LearningEvidence.kt](../../kmp/shared/src/commonMain/kotlin/br/com/acclivitas/prototype/shared/data/LearningEvidence.kt) | Atividade tipada e metadados; manter leitura de variantes de escolha antigas. |
| Catálogo/snapshot | [CurriculumCatalog.kt](../../kmp/shared/src/commonMain/kotlin/br/com/acclivitas/prototype/shared/data/CurriculumCatalog.kt) | Contrato versionado de objetivo, modalidade e dependências. |
| Ajuda/tentativas | [LearningEvidenceRepository.kt](../../kmp/shared/src/commonMain/kotlin/br/com/acclivitas/prototype/shared/data/LearningEvidenceRepository.kt) | Rascunho, exposições, apoio gradual, resultado e consulta a funções puras. |
| Persistência | [Entities.kt](../../kmp/shared/src/commonMain/kotlin/br/com/acclivitas/prototype/shared/data/db/Entities.kt), [DAO](../../kmp/shared/src/commonMain/kotlin/br/com/acclivitas/prototype/shared/data/db/AcclivitasDao.kt), [banco](../../kmp/shared/src/commonMain/kotlin/br/com/acclivitas/prototype/shared/data/db/AcclivitasDatabase.kt) | Migrações aditivas e índices de identidade; um writer transacional. |
| Consulta | [LexicalLookup.kt](../../kmp/shared/src/commonMain/kotlin/br/com/acclivitas/prototype/shared/data/LexicalLookup.kt) | Expandir sentidos/spans revisados; sem fallback para gabarito. |
| Prática e perfil | [SkillPracticeScreen.kt](../../kmp/shared/src/commonMain/kotlin/br/com/acclivitas/prototype/shared/ui/SkillPracticeScreen.kt) | Componentes por formato e evidências por modalidade. |
| Correção/saldo | [StudyRules.kt](../../kmp/core/src/commonMain/kotlin/br/com/pausa/core/StudyRules.kt), [RoomStudyRepository.kt](../../kmp/shared/src/commonMain/kotlin/br/com/acclivitas/prototype/shared/data/RoomStudyRepository.kt) | Preservar autoridade/regras; mudanças de interpretação gerais seguem pipeline próprio. |
| Fonte e derivados | [teaching-pilot.js](../../design/acclivitas/content/teaching-pilot.js), [exportador](../../tools/build-kmp-curriculum.cjs) | Conteúdo/metadados novos entram pela fonte e exportação oficial. |

Arquivos novos propostos no pacote de dados: `KnowledgeRequirements.kt`, `CompetencyProjection.kt`, `LearningPolicy.kt` e `PedagogicalReviewPolicy.kt`. Usar nomes finais coerentes com o código da rodada; consolidar funções quando isso reduzir acoplamento. Não adicionar um novo repositório persistente só para repetir o journal existente.

## 2. Unidade de conteúdo e requisitos

Cada tarefa nova do piloto descreve:

- Identidade: item/variante, família semântica, competência, curso/idioma/nível, versão/hash.
- Objetivo comunicativo e modalidade prevista, com condições de apoio e rubrica.
- Conhecimentos requeridos e conhecimentos introduzidos, com referências ao ensino anterior ou à informação fornecida legitimamente no estímulo.
- Estágio: contexto, ensino, guiada, recuperação, aplicação, revisão ou pesquisa reservada.
- Origem/revisão/licença e partição: prática pública, diagnóstico, aplicação ou retenção reservada.

O grafo é uma lista de dependências pequenas no catálogo, não um produto de banco de grafos. Validar IDs inexistentes, ciclos, requisitos sem oportunidade de ensino e mistura de partições. Mudar apenas nome, dia ou posição da alternativa não basta para chamar uma família de nova transferência: o revisor define o que mudou e a habilidade exigida.

**Elegibilidade de tarefa:** aprendizagem exploratória admite conteúdo novo e o identifica; aplicação independente requer pré-requisitos previamente apresentados ou evidência de conhecimento prévio. Informações que a própria passagem oferece para leitura não precisam ser memorizadas antes. Conteúdo apresentado não equivale a domínio; a política define o nível necessário para cada requisito, sem exigir retenção de sete dias para toda primeira prática.

Metadados ausentes no legado → desconhecido/cobertura não aferida. Somente o piloto com cobertura revisada ativa gates novos. Não inserir bloqueio global em cursos antigos nem invalidar sessões em andamento. O usuário pode escolher ensino ou diagnóstico quando não há evidência; um acerto isolado no diagnóstico não aprova o nível inteiro.

O exportador hoje usa a primeira habilidade do recorte como `skillId` de itens da unidade. No lote novo, mapear relações por tarefa: conhecimentos requeridos podem ser múltiplos, competência-alvo precisa ser explícita. Um item que exige vocabulário para testar interpretação não concede automaticamente sucesso a todas as competências envolvidas.

## 3. Tentativa e família

Identidade da evidência: perfil + idioma/curso/versão + competência/modalidade + tentativa + item/família + política. Rascunho, consulta e envio mantêm a mesma tentativa; apenas nova tarefa explícita recebe novo ID. Resposta já confirmada tem resultado imutável; correção posterior do conteúdo cria revisão/versionamento, não reescrita silenciosa do histórico.

Novidade é relativa ao participante e ao material já exposto, incluindo exemplos, feedback e solução. Mesma tarefa com ID novo não vira evidência independente inédita. Exposição durante ajuda tira aquela família do conjunto cego daquele participante. O aluno não perde a oportunidade de praticá-la; apenas muda a interpretação da evidência.

Formatos propostos: escolha, resposta curta com rubrica, produção aberta, escuta e resposta oral. Manter campos antigos legíveis e acrescentar especificação opcional versionada. Não derivar formato apenas do texto do enunciado. Uma versão antiga do app não é obrigada a ler tarefas futuras desconhecidas: recusar pacote incompatível de forma recuperável. Compatibilidade exigida é a nova versão ler históricos anteriores, sem prometer downgrade de banco.

`planVersion` atual é hash do `planJson`; novos defaults serializados podem mudar o hash mesmo sem intenção de mudar a tarefa. Preservar e validar o JSON bruto antigo; não recalcular identidade a partir de reserialização enriquecida. A projeção atual filtra pela versão vigente: a nova interface precisa manter consulta às evidências antigas, agrupadas por versão. Agregação entre versões só com compatibilidade editorial explícita; manter origem/contagens separadas quando não houver equivalência.

## 4. Apoio e feedback

| Nível | Conteúdo mostrado | Interpretação |
| --- | --- | --- |
| Nenhum auxílio específico antes da resposta | Estímulo normal da tarefa | Pode produzir evidência independente se demais critérios forem satisfeitos. |
| Pista | Direciona a informação/posição relevante | Evidência assistida; não é erro nem perda automática de bônus. |
| Procedimento | Demonstra como executar o passo | Prática assistida. |
| Exemplo paralelo | Resolve outro caso da mesma regra | Prática assistida; futura aplicação precisa de outra tarefa. |
| Solução | Exibe a resposta/etapas do item atual | Solução vista; sucesso posterior no mesmo item não conta como recuperação independente. |

Tradução e explicação existentes continuam tipos de ajuda; os níveis acrescentam o quanto foi oferecido. Guardar o maior apoio efetivamente autorizado antes do envio, sem permitir “voltar para nenhum” ao fechar painel. Ausência de tradução é indisponibilidade, não ajuda recebida. Consulta após envio permanece AFTER e não altera retrospectivamente o resultado. Journal conservador antes de revelar continua impedindo um acerto falsamente independente se o processo for interrompido.

Feedback primeiro identifica uma pista de autocorreção quando a causa puder ser determinada com segurança. Se o avaliador não consegue localizar o erro, usar orientação neutra/rubrica; não inventar causa. Solução final fica disponível na prática; em avaliação reservada, repositório aplica a política e UI informa limites antes de começar.

O envio atual finaliza a tentativa e revela feedback; não basta acrescentar um botão de pista depois para implementar autocorreção antes da solução. Modelar resposta inicial e resgate na prática pedagógica, preservando o primeiro resultado e o apoio recebido. Sessão avaliada mantém envio único e regra existente; resgate não aumenta sua nota nem gera tentativa independente nova do mesmo item.

## 5. Resultados e origem da avaliação

Correção linguística mantém CORRECT/EQUIVALENT/INCORRECT no contrato atual. Evidência pedagógica acrescenta: modalidade efetiva; apoio; novidade; estágio; origem da avaliação (regra autorizada, revisão humana, autoavaliação ou não avaliada); atraso de retenção; estado técnico. Não usar o mesmo booleano para autoavaliação e acerto verificado.

Resultado técnico indisponível, falta de áudio ou falha de reconhecimento não é incorreção linguística. Resposta válida fora da rubrica em produção aberta exige revisão/estado não aferido; não acrescentar exceções por nome/palavra para aumentar o placar. Nenhum modelo novo ou manifesto sem aprovação altera nota.

## 6. Estados por competência e modalidade

Os seis estados sugeridos na pesquisa serão rótulos de evidência. Armazenar observações separadas e projetar um resumo; não usar uma escada irreversível única para o aluno inteiro.

| Estado | Evidência mínima qualitativa | O que não permite concluir |
| --- | --- | --- |
| Não apresentada | Rastreamento atual confirma que o conteúdo ainda não foi mostrado | Ausência de log legado não basta: nesse caso é desconhecido. |
| Apresentada | Conteúdo pertinente realmente apresentado sob identidade conhecida | Aprendizado ou compreensão. |
| Assistida | Resolução com apoio específico registrado | Uso independente. |
| Independente | Resolução avaliada adequadamente sem apoio específico, naquela tarefa/modalidade | Generalização, retenção ou proficiência A1. |
| Transferível | Evidência convergente em situações de famílias distintas revisadas | Transferência para toda situação ou outra modalidade. |
| Retida | Recuperação adequada após intervalo observado e conhecido | Memória permanente ou curva quantitativa individual. |

Rótulos mais honestos na interface: “demonstrou sem ajuda nesta tarefa”, “aplicou em outras situações” e “recuperou após X dias”, acompanhados de contagem/contexto. A política v0 deve congelar antes da coleta quantas famílias, ocasiões e respostas sustentam o rótulo resumido; limiares são heurísticas a calibrar em P01/P25, não parâmetros estabelecidos pela literatura. Enquanto faltarem esses critérios, mostrar evidências descritivas e não promover “domínio”.

Evidência em nova tarefa pode coexistir com necessidade de revisão. Erro posterior não apaga a demonstração anterior e tampouco é ignorado: indicador mostra recência/contradição e oferece revisão. Falha técnica não degrada estado. CEFR serve à escolha do objetivo; estes rótulos não concedem certificação CEFR.

## 7. Política inicial de recomendação

Ordem determinística proposta:

1. Se houver falha técnica que impeça a modalidade, oferecer recuperação/alternativa e registrar a modalidade de fato usada.
2. Se o pedido não foi entendido, esclarecer a ação sem trocar o objetivo linguístico.
3. Se faltarem pré-requisitos, oferecer ensino ou diagnóstico apropriado.
4. Se a solução foi vista, oferecer prática com apoio reduzido e depois tarefa diferente.
5. Se há evidência só de reconhecimento, sugerir recuperação; se falta uso, sugerir aplicação contextual.
6. Se a revisão está vencida ou houve dificuldade posterior, sugerir recuperação da habilidade afetada.
7. Se há aplicação independente e retorno adequado, oferecer próximo objetivo elegível ou revisão em intervalo maior.

Empates têm desempate estável documentado; recomendações não dependem de sorte oculta. Sem atividade elegível, dizer que falta material e manter acesso à trilha/estudo existente. Escolha pessoal pode mudar a prioridade entre atividades elegíveis, mas não fabricar evidência ou alterar regras do foco.

## 8. Revisão e janelas

Manter a fila pedagógica separada do saldo/agenda avaliada. A base 1/3/7 permanece como fallback; política nova varia tipo de tarefa e vencimento conforme apoio, novidade, resultado e recência. Não precisar redesenhar o agendador inteiro para recomendar uma aplicação em vez de tradução.

A fila adaptativa pode localizar habilidade de nível anterior no mesmo idioma; `available()` hoje limita o conjunto ao nível selecionado. A proposta amplia essa busca por contexto/versionamento explícitos, preservando preferências do aluno e sem cruzar idiomas. A revisão transversal não significa liberar atividade avançada sem requisitos.

Retorno de pesquisa em 7/30 dias é oportunidade de medição, não promessa de intervalo ideal. Não inserir o item reservado na revisão do app. Registrar exposições intermediárias; quem estudou a habilidade no intervalo não representa retenção sem reexposição. Horário/fuso e dia de referência são explícitos; testar fronteira de dia e reabertura.

## 9. Regressões obrigatórias da nova frente

- Consulta simultânea ao envio não produz acerto falsamente independente; duplicação/reabertura não cria evidência dupla.
- Rascunho/alternativa/foco preservados em ajuda, retorno, troca de aparência e encerramento/reabertura.
- Perfil/idioma/curso/versão isolados; snapshots antigos usam conteúdo/rubrica antigos.
- Variante repetida, solução vista e tarefa com família equivalente não viram transferência inédita.
- Autoavaliação, reconhecimento de fala e alternativa escrita não promovem habilidade que não avaliaram.
- Estado sem dados fica desconhecido/não avaliado; falha técnica e ausência não viram resposta incorreta.
- Migração aditiva preserva sessões/journal; tentativa antiga sem dados novos mantém semântica anterior.
- Recomendação não concede minutos, não encerra foco e não muda o mínimo atual de acertos.

As verificações serão implementadas junto de cada mudança de comportamento; esta rodada só confere o plano documental.

## Adendo de escopo · 02/12/2026

[Decisões confirmadas](decisoes-grill.md): contrato comum do primeiro lote aplicado a sete percursos, com rubricas específicas por idioma e modalidade. Compreensão escrita e escrita curta não promovem escuta/fala. Motivo de dificuldade opcional e local, com exportação voluntária; pausa não permite inferir causa. Tentativa assistida permanece no denominador e não vira independência após fechar o painel. P24 mínimo pode consumir projeção/evidência sem depender do painel completo P16; P15 mínimo reaproveita agenda atual antes da adaptação completa. P26a estabilidade precede P25; P26b físico/Apple tem gates próprios. Ver [ordem operacional](execucao-sete-idiomas.md).

Eventos mínimos de oportunidade/exposição são antecipados a P02/P05/P24a; P15 não é requisito para registrá-los. Deduplicar comandos por identidade de evento, preservando os registros antigos. Autorizar revelação e confirmar apresentação são estados distintos; interrupção entre eles mantém classificação conservadora. Registrar solução vista em ensino/exemplo/feedback, não apenas no botão de solução; nenhuma ausência de registro legado equivale a ausência de exposição.
