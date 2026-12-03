# Integração da escrita no piloto · JA/KO

02/12/2026 · integração técnica HTML candidata, com limites abaixo.

## Estado atual após revisão UX

JA/KO admitidos na prévia candidata com seus campos próprios:19/23 políticas de entrada,74/71 requisitos por tarefa e sete introduções por idioma. O gerador conserva catálogo/requisitos como metadados internos; não monta tabelas de sinais ou leituras a partir do apoio na pergunta inicial. Romaji ausente por trecho não é inventado. O inventário autoral de blocos coreanos não é projetado.

Cópia é opcional no ensino e pode ser abandonada sem resposta inicial; alvos vazios permanecem vazios. A composição do teclado é protegida também na síntese: eventos sintéticos confirmaram bloqueio de envio durante composição e preservação do texto bruto Unicode, sem NFKC/transliteração. Não demonstra IME físico.

Efeito SOLUTION da família atual, mesmo adicional/nível visual3, fica ligado à oportunidade e registra máximo4 autorizado/apresentado. O aviso precede a ação explícita; reabrir o nível não revela silenciosamente. Exemplos de outra família mantêm seu alcance contextual. Identificadores distinguem conteúdo, família, intenção, efeito, nível e escopo, evitando descartar a exposição forte como duplicada.

Sete sequências principais/sínteses exercitadas com dados fictícios. Revisão independente final, alternativas/revisões diferidas, revisão linguística, pesquisa, aparelhos/IME/leitores e portabilidade permanecem pendentes. [Repasse](/home/city/OpenBot/Shared/Acclivitas/repasses/coordenador/2026-12-02-correcoes-nv-sete-idiomas/REPASSE.md).

## Diagnóstico anterior e contrato de adaptação preservados

02/12/2026 · contrato de adaptação pendente, preservando a prévia sob revisão UX. [Plano](plan.md) · [Contratos gerais](contratos.md).

A fonte japonesa candidata está preparada em [ja-a1-u01.json](../../design/acclivitas/content/competency-pilot/ja-a1-u01.json), mas não admitida no gerador da prévia. O coreano está em autoria por Features. Este documento orienta a próxima integração; não implementa teclado, leitura ou aprovação de escrita.

## Base japonesa conferida

JA00–JA06,74 tarefas,23 famílias e35 componentes previstos;52 sinais usados (44 hiragana,7 katakana eー). Há18 composições curtas,55 escolhas e1 cópia opcional. Ensino em sete blocos projetáveis já contém significado/sinais. Nenhum kanji obrigatório ou leitura gerada de kanji; não acrescentar caracteres somente para preencher um campo.

A política da nova unidade não exige as56 entradas do percurso legado. requiredLegacyEntryIds é vazio e allKanaMasteryRequired é false. Isso não remove ou altera gates das lições legadas. Exposição a um sinal não demonstra domínio; requisitos e oportunidades de ensino permanecem distintos.

A verificação do coordenador confirmou:19 políticas de entrada em response.inputPolicy,74 requisitos em writingReadiness.perTask, mas zero desses campos na projeção atual de tarefa. O texto dos sete ensinos continua projetado. O auditor estrutural passou, porém **não demonstra essa cobertura do consumidor**. Fonte fica sem habilitação até a adaptação e verificação próprias.

## Campos que precisam atravessar o consumidor

| Origem | Uso necessário | Regra de preservação |
| --- | --- | --- |
| response.inputPolicy | Distinguir cópia japonesa de composição digitada, permitir IME e esperar composição concluída | Whitelist explícita dos campos, sem copiar gabarito/authorOnly; não transliterar/normalizar resposta automaticamente |
| response.responseMode | COPY_VISIBLE_MODEL ou SHORT_COMPOSITION | Cópia tem modelo legítimo visível e não comprova produção própria |
| writingReadiness.perTask | IDs de sinais/operações pertinentes e tipo de evidência da tarefa | Manter referência por taskId; não preencher alvos ausentes por herança do objetivo |
| writingReadiness.perObjective | Sinais usados/introduzidos e requisitos do trecho | Oferecer ensino pertinente, sem impor todo o fundamento legado |
| teaching.scriptIntroduction | Introdução estruturada dos sinais antes das atividades | Preservar parágrafos e referências; apresentado não equivale a dominado |
| writingReadiness.glyphCatalog | Sinais e apoio de leitura contextual | Leituras/romaji são conteúdo de ensino/consulta, não resposta japonesa automaticamente aceita |
| writingReadiness.readingSupportPolicy | Consulta explícita e registrada | Não exibir leituras automaticamente na tentativa; autorizar exposição antes de revelar |
| evidence.mayClaimNewIndependent | Limite editorial de novidade | Preservar false; true condicional não supera histórico desconhecido ou revisão pendente |

`usedGlyphIds` inclui sinais de apoios consultáveis. Essa lista é metadado de requisitos, **não autorização para despejar toda a tabela de leitura na pergunta inicial**: pode conter conteúdo dos níveis posteriores. A projeção inicial deve separar metadados internos de conteúdo revelável. Consulta usa o mesmo mecanismo de autorização/apresentação e o efeito editorial apropriado, sem assumir que toda leitura é apoio neutro.

## Entrada, resposta e evidência

A composição digitada permite IME; abrir ajuda, mudar etapa ou enviar precisa preservar texto/cursor/seleção e esperar o término da composição. Eventos sintéticos já ensaiados no fluxo geral não comprovam teclado físico japonês/coreano, reconversão, seleção no SO ou leitor de tela.

Não converter automaticamente romaji para kana/kanji, não aplicar NFKC/transliteração silenciosa e não promover uma romanização comprometida a escrita japonesa aprovada. Texto bruto preservado no rascunho. Nome japonês fornecido na ficha é estímulo legítimo e pode ser reutilizado, sem provar grafia autônoma daquele nome.

JA00-G-copy tem assessedKnowledgeIds vazio e NO_COPY_CREDIT. Manter COPY/WRITING e ausência de alvos; não herdar todos os alvos JA00 nem criar avaliação verificada para preencher a lista. SHORT usa SCOPED_TYPED_COMPOSITION, CHOICE usa READING_ONLY; não projetar escolha/cópia como fala, caligrafia ou produção autônoma.

73 tarefas japonesas têm possibilidade de novidade explicitamente negada; somente JA01-A-read mantém possibilidade editorial condicional. A prévia candidata continua conservadora e não concede evidência nova verificada enquanto famílias/avaliação/histórico não permitirem. Respostas fora da rubrica são UNASSESSED, sem erro linguístico por ausência em lista.

## Critérios da próxima fatia

1. Projeção/gerador preservam as19 políticas e os74 requisitos sem gabarito no estado inicial; consumidores sem esses campos mantêm o comportamento anterior.
2. Cópia opcional continua sem alvos/produção própria; texto curto e escolha mantêm formatos/modalidades reais.
3. Ensino pertinente é alcançável antes da cobrança, com fronteira entre sinal apresentado e sinal dominado; o legado não recebe bloqueio retroativo.
4. Leituras e exemplos que resolvem um item são consultas explícitas com efeito/rótulo corretos. Aplicar também actionLabelPt/preRevealNoticePt/explicitSolutionRevealRequired dos exemplos italianos antes de habilitá-los.
5. Ensaiar composição Unicode, rascunho, retorno de apoio e falha; teste físico/IME/leitor, revisão linguística humana e eficácia permanecem gates próprios.
6. Admitir JA/KO somente após seus campos reais serem reconciliados e a rota exercitada. KO precisa ser conferido pelo artefato próprio; este esquema japonês não é prova de compatibilidade Hangul.

A revisão UX atual observa arquivos congelados EN/ES/FR; esta fatia escreveu fonte/documentação e evidências, sem alterar projeção, gerador, catálogo, UI ou journal durante sua observação. Nenhuma nota/minuto, fonte antiga, banco real, prova reservada ou portabilidade nativa foi alterada.
