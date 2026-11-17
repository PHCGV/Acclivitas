# Prévia: curso de alemão A1–B2

Atualizado em 17/11/2026, na etapa 4/4 da ampliação FR/IT/DE. Esta etapa traz o curso completo de alemão para a prévia web, com o mesmo compilador e o mesmo contrato do francês e do italiano ([curso-frances-a1-b2.md](curso-frances-a1-b2.md), [curso-italiano-a1-b2.md](curso-italiano-a1-b2.md), [curso-multiplas-unidades.md](curso-multiplas-unidades.md)). Francês e italiano aceitos não mudaram. Android e iOS nativo não foram alterados.

## Extensão real

O alemão é um idioma **novo** no catálogo: não há unidade piloto na semente. Todas as 72 unidades são novas, e `de-a1-u01` é a primeira unidade do A1, também autoral e validada como as demais.

| Nível | Unidades | Etapas | Atividades | IDs |
|---|---|---|---|---|
| A1 | 12 | 60 | 300 | `de-a1-u01` … `de-a1-u12` |
| A2 | 12 | 60 | 300 | `de-a2-u01` … `de-a2-u12` |
| B1 | 24 | 120 | 600 | `de-b1-u01` … `de-b1-u24` |
| B2 | 24 | 120 | 600 | `de-b2-u01` … `de-b2-u24` |
| **Alemão** | **72** | **360** | **1.800** | 72 unidades e 1.800 atividades novas |

Totais da prévia nesta etapa: **224 unidades, 1.120 etapas e 5.600 atividades**: 200 de EN/ES (primeira unidade de cada nível), 1.800 do francês, 1.800 do italiano (ambos aceitos, sem alteração) e 1.800 do alemão. As 250 atividades da semente (`learning-unit-content.js`) e os pilotos `fr-a1-p01`/`it-a1-p01` não mudaram. O catálogo passa a ter cinco cursos; o alemão aparece como **Alemão / Deutsch** (código `de`, locale `de-DE`) com os quatro níveis.

Todas as 72 unidades usam o esquema compacto de **cenas**: 5 cenários autorais por unidade (4 lições + checkpoint), e cada cenário é trabalhado nos cinco formatos CHOICE, LISTEN, GAP, TEXT e SPEAK. São **360 cenários**, e **1.800 atividades não equivalem a 1.800 situações diferentes**: cada cenário rende cinco atividades com finalidades distintas (compreender, ouvir, completar, extrair e reproduzir). A reutilização do cenário entre formatos é intencional, para que o aprendiz trabalhe a mesma situação por caminhos diferentes. O checkpoint de cada unidade traz uma situação nova; no B2, sua pergunta CHOICE pede inferência ou transferência a uma condição nova, com distratores ligados ao argumento.

### Progressão (resumo)

- **A1**: cumprimentos e apresentações, origem/profissão/contato, família, casa, horas e compromissos, rotina, comida e restaurante, compras, cidade e caminhos, transportes, lazer e convites, necessidades e revisão. Gênero e plural, `sein`/`haben`, nominativo e acusativo, verbo na segunda posição, verbos separáveis e modais básicos.
- **A2**: o que aconteceu (Perfekt com `haben`/`sein`), antes e agora (Präteritum de `sein`/`haben`/modais), planos com prazo, comparações (`als`/`so … wie`), pedidos corteses (`könnten`, dativo), viagem e reserva, descrever como estou (sem aconselhamento de saúde), instruções em sequência, marcar e remarcar encontros, serviços, problemas de compra e experiências em ordem.
- **B1**: narrar imprevistos, contexto no passado, ordenar eventos (Plusquamperfekt), mudanças e decisões, metas (`um … zu`, `damit`), hipóteses (Konjunktiv II), conselhos justificados, opiniões e contrapontos, comparar opções com critérios, reclamações, negociação, confirmar informações, processos na voz passiva, resumo, causas e consequências, condições e exceções, discurso relatado, costumes sem generalizar, vida em comunidade (orações relativas), tecnologia, ambiente, expectativas, outro desfecho no passado e projeto em grupo.
- **B2**: tese e evidência, concessão, alternativas, causas múltiplas, propostas formais, resenha, comentário de opinião, correspondência formal, negociação com contrapropostas condicionadas, registro, dados fictícios (pontos percentuais, média e mediana, associação ≠ causa), relatório, síntese de fontes autorais fictícias, perspectivas, inferência do implícito (partículas, pressupostos, ironia), fato/opinião/grau de certeza, dilemas, privacidade, medidas ambientais locais, debates sobre escola, práticas culturais, reformulação fiel, objeções e síntese integrada de um caso. Cada unidade B2 tem **cinco leituras de 30+ palavras** (o mínimo exigido pelos testes é três).

Títulos, objetivos e guias de cada unidade estão na própria fonte de dados. O curso não é tradução do francês nem do italiano: cenários, objetivos e pontos gramaticais foram escritos para o alemão (casos, posição do verbo, verbos separáveis, Konjunktiv I/II, passiva, Partizipialattribute).

## Proveniência e limites

- Conteúdo **original assistido por IA** (projeto Acclivitas, 17/11/2026), proveniência `acclivitas-de-a1-b2-2026-11-17`, com **revisão humana de idioma pendente** em `provenance.editorialStatus` de cada unidade e item e no rodapé da descrição. Pessoas, lugares, instituições, números e dados são fictícios.
- `externalTextSources: []`: nenhum texto, exercício, corpus ou áudio externo foi copiado ou importado. A escala global do QECR orientou apenas os objetivos, parafraseados. Nenhuma licença aberta foi declarada.
- A quantidade de unidades **não certifica nível do QECR**. O curso não é Goethe-Zertifikat, telc, TestDaF nem foi validado por banca ou instituição.
- Revisão editorial automatizada: um QA separado (GPT-6.1 Sol/high) leu os guias e as cinco cenas autorais de cada unidade, incluindo os campos de CHOICE/LISTEN/GAP/TEXT/SPEAK e notas. A1/A2 foram lidos na rodada anterior; B1 e B2, nesta continuação. O líder aplicou as correções confirmadas: unicidade de GAP na própria frase, delimitação de TEXT, referências suficientes no áudio, inferência e transferência nos checkpoints, distratores relacionados e limites da evidência. Essa leitura dos dados autorais **não é revisão humana nem certificação**, nem um percurso de todas as 1.800 atividades na interface. O QA final faz amostragem de objetivo/guia e ao menos um item completo nas 72 unidades; a validação estrutural automática cobre todos os itens.
- A fala é **digitada**, e a escuta usa a voz do aparelho (`de-DE`) mais o texto exibido depois da conferência. A prévia não avalia pronúncia nem fluência. O áudio previsto para a beta será pré-gerado e entregue com ela; nenhuma voz local foi instalada ou validada nesta etapa. Não há microfone, LLM, rede, cobrança ou credenciais.
- TEXT só tem correção fechada: extração literal de um trecho do texto (`copy1`/`copyN`, resposta autoral presente literalmente no texto, com artigos, caso e maiúsculas). Não há correção automática de opinião livre.

## Arquivos

| Caminho | Papel |
|---|---|
| `design/acclivitas/content/german-a1-b2-data.js` | Fonte estática editável: **somente** um literal JSON atribuído a `window.AcclivitasAuthoringData.de` (locale `de-DE`, `languageNamePt` Alemão, `metadata` com `namePt`/`endonym`/`greeting`/`sample`, `pilot: false`, `unitCounts` 12/12/24/24) |
| `design/acclivitas/content/course-authoring.js` | Compilador compartilhado, sem alteração nesta etapa |
| `design/acclivitas/content/german-a1-b2.js` | Carregador: `registerCourse('de', AcclivitasAuthoring.compileCourse('de', data))` |
| `design/acclivitas/previews/welcome-motion-prototype.html` | Tags `german-a1-b2-data.js` e `german-a1-b2.js` depois das do italiano e antes de `learning-courses.js` |
| `design/acclivitas/tests/learning-full-courses.cjs` | Suíte escalada para FR + IT + DE, com `hasPilot` por curso |
| `design/acclivitas/tests/learning-catalog.cjs`, `learning-navigation.cjs` | Só as expectativas que mudaram de propósito (cinco cursos, alemão disponível) |

`learning-unit-content.js`, `pilot-a1-fr-it.js`, `learning-content.js` e as fontes de francês e italiano não foram alterados.

## Como editar

Mesmo esquema e regras de [curso-frances-a1-b2.md](curso-frances-a1-b2.md#como-editar): editar só `german-a1-b2-data.js`, mantendo JSON literal válido; não mudar IDs publicados; unidades novas no fim do nível com `unitCounts` atualizado. Em GAP, a própria frase precisa fixar pessoa, caso, gênero, tempo e regência, e o banco não pode ter outra forma também gramatical (por exemplo, indicativo e Konjunktiv I no discurso relatado, ou conectores que só mudam o sentido); a `note` só aparece depois da conferência. Em TEXT `copyN`, a pergunta deve dizer onde o trecho começa e termina. Ao mudar o texto de uma cena, conferir que as respostas TEXT e a frase SPEAK continuam coerentes.

## Testes (executados pelo runner de QA, não pelo desenvolvimento)

- `learning-full-courses.cjs` percorre `COURSES = [fr, it, de]`: total da prévia 224/1.120/5.600; só EN/ES com uma unidade por nível; FR e IT com o piloto da semente como primeira unidade (`hasPilot: true`); DE sem piloto (`hasPilot: false`), com **todas as 72 unidades validadas, inclusive `de-a1-u01`**, e a trilha registrada igual à compilada sem descartar a primeira unidade; metadados Alemão/Deutsch; IDs únicos entre cursos; gabaritos, alternativas, tamanhos ≤ 400, proveniência, objetivos e títulos únicos, TEXT literal, B1 15+ e B2 30+ palavras (três leituras por unidade B2); fonte só de dados e determinismo do compilador.
- Navegador com o HTML completo, repetido para os três cursos: busca pelo endônimo e níveis 12/12/24/24; 3/5 repete e 4/5 avança, revisão sem avanço; checkpoint até a unidade 2 com retomada após recarga e troca de curso, isolando EN/ES e os outros cursos; última unidade B2 (`de-b2-u24`) sem unidade 25; layout em 390 e 320 px.
- `learning-catalog.cjs`: cinco cursos, busca por Alemão/Deutsch/`de`, níveis reais; códigos inválidos (`zz`, `C1`) e controles forjados continuam recusados.
- `learning-units.cjs` continua com a fixture HTTP que remove `../content/*.js` só nesse teste.
- Nenhum teste foi executado pelo desenvolvedor; o resultado depende do runner externo e do QA.
