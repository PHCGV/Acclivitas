# Prévia: curso de italiano A1–B2

Atualizado em 17/11/2026, na etapa 3/4 da ampliação FR/IT/DE. Esta etapa traz o curso completo de italiano para a prévia web, com o mesmo compilador e o mesmo contrato do francês ([curso-frances-a1-b2.md](curso-frances-a1-b2.md), [curso-multiplas-unidades.md](curso-multiplas-unidades.md)). O alemão ainda não existe. Android e iOS nativo não foram alterados.

## Extensão real

| Nível | Unidades | Etapas | Atividades | IDs |
|---|---|---|---|---|
| A1 | 12 (piloto + 11 novas) | 60 | 300 | `it-a1-p01`, `it-a1-u02` … `it-a1-u12` |
| A2 | 12 | 60 | 300 | `it-a2-u01` … `it-a2-u12` |
| B1 | 24 | 120 | 600 | `it-b1-u01` … `it-b1-u24` |
| B2 | 24 | 120 | 600 | `it-b2-u01` … `it-b2-u24` |
| **Italiano** | **72** | **360** | **1.800** | 71 unidades e 1.775 atividades novas |

Totais da prévia nesta etapa: **152 unidades, 760 etapas e 3.800 atividades**: 200 de EN/ES (primeira unidade de cada nível), 1.800 do francês (aceito na etapa 2, sem alteração) e 1.800 do italiano. O piloto `it-a1-p01` continua sendo a primeira unidade do A1, com os mesmos 25 itens e IDs (fonte: `content/pilot-a1-fr-it.js`). As 250 atividades da semente (`learning-unit-content.js`) não mudaram. EN/ES não receberam unidades novas.

Todas as 71 unidades novas usam o esquema compacto de **cenas**: 5 cenários autorais por unidade (4 lições + checkpoint), e cada cenário é trabalhado nos cinco formatos CHOICE, LISTEN, GAP, TEXT e SPEAK. São, portanto, **355 cenários**, e **1.800 atividades não equivalem a 1.800 situações diferentes**: cada cenário rende cinco atividades com finalidades distintas (compreender, ouvir, completar, extrair e reproduzir). O checkpoint de cada unidade apresenta uma situação nova que retoma o que foi ensinado.

### Progressão (resumo)

- **A1**: primeiros contatos (piloto), origem e dados de contato, família, casa, horas e datas, rotina com verbos reflexivos, comida/bar/restaurante, compras, cidade e direções, transportes, lazer e convites, necessidades e revisão. Artigos, gênero e número, `essere`/`avere`, preposições articuladas e presente.
- **A2**: acontecimentos recentes (passato prossimo com `avere`/`essere` e concordância), antes e agora (imperfetto), planos e previsões (futuro, `pensare di`), comparações, pedidos de ajuda (condicional de cortesia, pronomes), viagem e reservas, bem-estar descritivo (sem aconselhamento de saúde), instruções (imperativo), encontros e mudanças de plano, serviços, problemas com compras e experiências (`già`, `non… ancora`).
- **B1**: narrativas do passado e enganos (trapassato prossimo), mudanças e decisões, metas e suposições (futuro anteriore), conselhos justificados, hipóteses reais e imaginárias, pedidos delicados, opinião e graus de certeza (congiuntivo), comparar e decidir, reclamações formais, negociação, confirmar informações, processos (voz passiva, `si` passivante), resumo, causas e consequências, condições e exceções, discurso relatado, tradições (relativos), comunidade, tecnologia, ambiente, sentimentos e expectativas, projeto em grupo e avaliação de experiências.
- **B2**: tese e evidência, concessão, avaliar alternativas, causas de um fenômeno, propostas e objeções, resenhas, artigo de opinião, cartas formais, negociação com contrapartidas, registro, dados fictícios, relatórios, síntese de duas fontes autorais fictícias, mudança de perspectiva, inferência do não dito, fato/rumor/opinião, dilemas, privacidade, políticas ambientais, educação, cultura e identidade, reformulação fiel, contra-argumentação e síntese integrada. Cada unidade B2 tem pelo menos três leituras de 30+ palavras; as perguntas de checkpoint pedem inferência e transferência, com distratores plausíveis.

Títulos, objetivos e guias de cada unidade estão na própria fonte de dados. O curso não é tradução do francês: cenários, objetivos e pontos gramaticais foram escritos para o italiano.

## Proveniência e limites

- Conteúdo **original assistido por IA** (projeto Acclivitas, 16–17/11/2026), proveniência `acclivitas-it-a1-b2-2026-11-16`, com **revisão humana de idioma pendente** em `provenance.editorialStatus` de cada unidade e item e no rodapé da descrição. Pessoas, lugares, números e dados são fictícios.
- `externalTextSources: []`: nenhum texto, exercício, corpus ou áudio externo foi copiado ou importado, e não houve pesquisa externa na autoria. A escala global do QECR orientou apenas os objetivos, parafraseados. Nenhuma licença aberta foi declarada.
- A quantidade de unidades **não certifica nível do QECR**. O curso não é CILS/CELI/PLIDA nem foi validado por banca ou instituição.
- Revisão editorial: QA separado (Codex Sol high) revisou o conteúdo durante a autoria, e as correções propostas foram aplicadas pelo líder em lotes (GAP sem soluções naturais concorrentes, auxiliares do passato prossimo, posição de `non`, uso de `ne`, TEXT com trecho exatamente delimitado, sujeitos explícitos no LISTEN, checkpoints com inferência a partir de dados do texto). Essa revisão **não é humana nem certificação**: todas as 72 unidades devem ser amostradas no QA final (objetivo/guia e ao menos um item completo por unidade), mas nem todas as 1.800 atividades foram revisadas linguisticamente. A validação estrutural automática cobre todos os itens.
- A fala é **digitada**, e a escuta usa a voz do aparelho (`it-IT`) mais o texto exibido depois da conferência. A prévia não avalia pronúncia. O áudio previsto para a beta será pré-gerado e entregue com ela; nenhuma voz local foi instalada ou validada nesta etapa. Não há microfone, LLM, rede, cobrança ou credenciais.
- TEXT só tem correção fechada: extração literal de um trecho do texto (`copy1`/`copyN`, resposta autoral presente literalmente no texto) ou produção guiada bem delimitada. A "Aplicação aberta" (`open`) aparece apenas na descrição da unidade, como reflexão **sem correção automática**.

## Arquivos

| Caminho | Papel |
|---|---|
| `design/acclivitas/content/italian-a1-b2-data.js` | Fonte estática editável: **somente** um literal JSON atribuído a `window.AcclivitasAuthoringData.it` (locale `it-IT`, `unitCounts` 11/12/24/24 novas) |
| `design/acclivitas/content/course-authoring.js` | Compilador compartilhado, sem alteração nesta etapa |
| `design/acclivitas/content/italian-a1-b2.js` | Carregador: `registerCourse('it', AcclivitasAuthoring.compileCourse('it', data))` |
| `design/acclivitas/previews/welcome-motion-prototype.html` | Tags `italian-a1-b2-data.js` e `italian-a1-b2.js` depois das do francês e antes de `learning-courses.js` |
| `design/acclivitas/tests/learning-full-courses.cjs` | Suíte escalada para FR + IT |
| `design/acclivitas/tests/learning-catalog.cjs` | Só as expectativas que mudaram de propósito (italiano deixa de ser piloto só A1) |

## Como editar

Mesmo esquema e regras de [curso-frances-a1-b2.md](curso-frances-a1-b2.md#como-editar): editar só `italian-a1-b2-data.js`, mantendo JSON literal válido; não mudar IDs publicados; unidades novas no fim do nível com `unitCounts` atualizado. Em GAP, a própria frase precisa excluir alternativas naturais (tempo, pessoa, gênero, regência); a `note` só aparece depois da conferência. Em TEXT `copyN`, a pergunta deve delimitar exatamente o trecho esperado. Ao mudar o texto de uma cena, conferir que as respostas TEXT e a frase SPEAK continuam coerentes.

## Testes (executados pelo runner de QA, não pelo desenvolvimento)

- `learning-full-courses.cjs` agora percorre `COURSES = [fr, it]`: total da prévia 152/760/3.800; só EN/ES com uma unidade por nível; FR e IT com a primeira unidade igual à semente; IDs únicos entre cursos; para cada curso, todas as unidades/itens (IDs, contagens, gabaritos, alternativas, tamanhos ≤ 400, proveniência, objetivos e títulos únicos, TEXT literal, B1 15+ e B2 30+ palavras), fonte só de dados e determinismo/não mutação do compilador. Os testes de elisão e de rejeição do francês ficam iguais; um teste novo cobre elisão italiana (`dell'`, `l’`, `un'`) e recusa de ID de outro idioma.
- Navegador com o HTML completo, repetido para francês e italiano: busca pelo endônimo e níveis 12/12/24/24; 3/5 repete e 4/5 avança no A2, revisão sem avanço; checkpoint B1 até a unidade 2 com retomada após recarga e troca de curso, isolando EN/ES e o outro curso completo; última unidade B2 (`it-b2-u24`) sem unidade 25; layout em 390 e 320 px.
- `learning-units.cjs` continua com a fixture HTTP que remove `../content/*.js` só nesse teste; não mudou.
- Nenhum teste foi executado pelo desenvolvedor nesta etapa; o resultado depende do runner externo e do QA.
