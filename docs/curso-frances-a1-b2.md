# Prévia: curso de francês A1–B2

Atualizado em 16/11/2026, na etapa 2/4 da ampliação FR/IT/DE. Esta etapa traz o curso completo de francês para a prévia web. O italiano continua só com a unidade piloto A1 e o alemão ainda não existe. Android e iOS nativo não foram alterados.

> **17/11/2026 (etapa 3/4):** o italiano A1–B2 entrou com o mesmo compilador; o francês não mudou. Os totais da prévia passaram a 152 unidades, 760 etapas e 3.800 atividades, e `learning-full-courses.cjs` agora repete os fluxos para FR e IT. Ver [curso-italiano-a1-b2.md](curso-italiano-a1-b2.md).

## Extensão real

| Nível | Unidades | Etapas | Atividades | IDs |
|---|---|---|---|---|
| A1 | 12 (piloto + 11 novas) | 60 | 300 | `fr-a1-p01`, `fr-a1-u02` … `fr-a1-u12` |
| A2 | 12 | 60 | 300 | `fr-a2-u01` … `fr-a2-u12` |
| B1 | 24 | 120 | 600 | `fr-b1-u01` … `fr-b1-u24` |
| B2 | 24 | 120 | 600 | `fr-b2-u01` … `fr-b2-u24` |
| **Francês** | **72** | **360** | **1.800** | 71 unidades e 1.775 atividades novas |

Totais da prévia nesta etapa: **81 unidades, 405 etapas e 2.025 atividades**. São 200 de EN/ES (primeira unidade de cada nível), 25 do piloto IT, 25 do piloto FR e 1.775 do francês novo. A unidade piloto `fr-a1-p01` continua sendo a primeira do A1, com os mesmos 25 itens e IDs (fonte: `content/pilot-a1-fr-it.js`). As 250 atividades da semente (`learning-unit-content.js`) e os primeiros itens EN/ES não mudaram.

Cada unidade tem quatro lições e um checkpoint, com 5 atividades por etapa, nos formatos CHOICE, LISTEN, GAP, TEXT e SPEAK. Nas unidades no esquema de cenas, cada etapa trabalha **um cenário autoral** nos cinco formatos. São 5 cenários por unidade, e o checkpoint retoma o que a unidade ensinou em uma situação nova. Portanto, **1.800 atividades não equivalem a 1.800 situações diferentes**: cada cenário rende cinco atividades com finalidades distintas (compreender, ouvir, completar, extrair e reproduzir).

### Progressão (resumo)

- **A1**: primeiros contatos (piloto), profissões/nacionalidades, família, moradia, horas e datas, rotina, comida e pedidos, compras, cidade e direções, transportes, lazer e convites, necessidades e revisão. Presente, artigos, pronomes, preposições e negação.
- **A2**: passé composé, antes/agora (imparfait), planos (futur proche/simple), comparação, pedidos de ajuda, viagem e reservas, bem-estar (descrição, sem aconselhamento de saúde), instruções, encontros, serviços do bairro, problemas com compras e experiências em sequência.
- **B1**: narrativa, contexto no passado, ordem temporal, mudanças, metas, hipóteses (si + imparfait/condicional), conselhos justificados, opinião, concordar/discordar, alternativas, reclamações, negociação, confirmar informações, processos, resumo, causas/consequências, condições, discurso indireto, impressões culturais, comunidade, tecnologia, ambiente, reações/expectativas e projeto integrador.
- **B2**: tese e evidências, concessão, hipóteses contrafactuais, causalidade complexa, propostas coletivas, resenha, opinião organizada, correspondência formal, negociação, registro, dados fictícios, relatório, síntese de duas fontes autorais, ponto de vista, subtexto/inferência, fato × opinião, dilemas de trabalho, privacidade, ambiente, educação, perspectivas culturais, reformulação, contra-argumentos e dossiê integrador. Cada unidade B2 tem leitura contextual de pelo menos 30 palavras. As perguntas pedem inferência, comparação de argumentos e limites de conclusão, e os distratores são plausíveis.

Os títulos e objetivos de cada unidade estão na própria fonte de dados.

## Proveniência e limites

- Conteúdo **original assistido por IA** (projeto Acclivitas, 12/11/2026), com **revisão humana de idioma pendente** registrada em `provenance.editorialStatus` de cada unidade e item e no rodapé da descrição. Pessoas, lugares, números e dados são fictícios.
- `externalTextSources: []`: nenhum texto, exercício, corpus ou áudio externo foi copiado ou importado. A escala global do QECR (Conselho da Europa) orientou apenas os objetivos, parafraseados. Nenhuma licença aberta foi declarada.
- A quantidade de unidades **não certifica nível do QECR**. O curso não é DELF/DALF nem foi validado por banca ou instituição. Correções editoriais do QA separado foram aplicadas a GAP, CHOICE de checkpoint e pistas, mas isso não substitui a revisão de um falante qualificado. O QA linguístico foi feito por **amostragem**: todas as 72 unidades foram amostradas (objetivo/regra e ao menos um item completo por unidade), mas nem todas as 1.800 atividades foram revisadas. A validação estrutural automática, por sua vez, cobre todos os itens.
- A fala é **digitada**, e a escuta usa a voz local do aparelho mais o texto exibido depois da conferência. A prévia não avalia pronúncia nem fluência. Não há microfone, LLM, rede, cobrança ou credenciais.
- TEXT só tem correção fechada: extração de um trecho do texto (`copy1`/`copyN`) ou produção guiada bem delimitada. A "Aplicação aberta" (`open`) aparece apenas na descrição da unidade, como reflexão **sem correção automática**.

## Arquivos

| Caminho | Papel |
|---|---|
| `design/acclivitas/content/french-a1-b2-data.js` | Fonte estática editável: **somente** um literal JSON atribuído a `window.AcclivitasAuthoringData.fr`, sem funções, laços ou lógica |
| `design/acclivitas/content/course-authoring.js` | Compilador compartilhado (FR agora, IT/DE depois): puro, determinístico e offline |
| `design/acclivitas/content/french-a1-b2.js` | Carregador: `registerCourse('fr', AcclivitasAuthoring.compileCourse('fr', data))` |
| `design/acclivitas/previews/welcome-motion-prototype.html` | As 3 tags acima, nessa ordem, entre `learning-course-library.js` e `learning-courses.js` |
| `design/acclivitas/tests/learning-full-courses.cjs` | Suíte escalável: estrutura integral + navegador real |

## Esquema da fonte

Topo: `locale`, `languageNamePt`, `metadata` (`pilot: false`, `note`), `provenance` (`id`, `authorship`, `editorialStatus` com "revisão humana de idioma pendente", `license` e `externalTextSources: []`), `unitFooter`, `unitCounts` (unidades **novas** por nível: 11/12/24/24) e `levels`.

Unidade: `{ id, title, objective, guide, open?, steps | scenes }`. O `id` começa por `fr-<nível>-`, e o título e o ID são únicos. Use um dos dois esquemas:

- `steps`: 5 etapas `{ objective, items: [5 itens] }`, com itens em arrays compactos (usado em `fr-a1-u02`…`u04`):
  - `["C", contexto, texto, pergunta, [4 alternativas], índice, explicação, pista]`
  - `["L", contexto, frase ouvida, pergunta?, [4 alternativas], índice, explicação, pista]`
  - `["G", contexto, frase com ____, [banco de 4], resposta | [respostas], explicação, pista]`
  - `["T", contexto, "copy1" | "copyN" | instrução própria, texto, pergunta, [respostas aceitas], explicação, pista]`
  - `["S", contexto, frase-modelo, explicação, pista | null]`
- `scenes`: 5 cenas (as outras 68 unidades), cada uma gerando os itens C, L, G, T e S nessa ordem:

```json
{ "goal": "objetivo da etapa", "ctx": "contexto curto sem ponto final", "text": "texto lido por C e T",
  "note": "nota de uso em português (30+), acrescentada a cada explicação",
  "c": ["pergunta", ["a", "b", "c", "d"], 2, "justificativa", "pista opcional"],
  "l": ["frase ouvida", "pergunta?", ["a", "b", "c", "d"], 0, "justificativa"],
  "g": ["frase com ____ e contexto suficiente", ["x", "y", "z", "w"], "x", "justificativa"],
  "t": ["copy1", "pergunta", ["trecho do texto"], "justificativa"],
  "s": ["frase-modelo curta", "justificativa"] }
```

(Exemplo de formato, sem conteúdo do curso.) Todas as alternativas, gabaritos, lacunas e justificativas ficam escritos nos dados.

## O que o compilador faz (e não faz)

- Monta prompts nos formatos do piloto e deriva IDs estáveis `<unidade>-l1-01` … `<unidade>-cp-05` e etapas `<unidade>:0..4`. Copia a proveniência da unidade para cada item e monta a descrição com objetivo, guia, aplicação aberta e rodapé.
- **Permutação determinística por ID do item**: ordena as 4 alternativas de CHOICE/LISTEN e o banco de GAP sem `Math.random` nem estado global, e recalcula `correctIndex` para que a resposta continue a mesma do dado autoral. Por isso, a posição na fonte (muitas vezes a correta é a primeira) não aparece na tela.
- Acrescenta variantes de digitação (sem espaço antes de `! ? ; :` e sem vírgulas). Acentos continuam contando. Em GAP com resposta elidida (`d'`, `qu'`, `l'`), a referência junta a expressão à palavra seguinte, sem espaço.
- Valida tudo **antes** de registrar e lança `TypeError` com a localização (ex.: `fr/B1#3 fr-b1-u03-l2-04`): 5 formatos por etapa, 4 alternativas distintas, índice válido, lacuna única que não revela a resposta (4+ letras), resposta TEXT de cópia presente no texto, explicação (40+) e pista (20+) em português, **respostas digitáveis e alternativas ≤ 400 caracteres**, IDs e enunciados sem repetição e contagem igual a `unitCounts`.
- Não gera frases, não lê corpus, não usa rede, LLM ou dependências.

## Como editar

1. Edite somente `french-a1-b2-data.js`, mantendo-o como JSON literal válido (sem comentários dentro do objeto nem vírgula final). Altere no máximo algumas unidades por vez.
2. Não mude IDs de unidades já publicadas: progresso e tentativas usam `unitId` e o ID da etapa. Unidades novas entram **no fim** do nível; atualize `unitCounts`.
3. Em GAP, a própria frase precisa tornar UMA resposta inequívoca (tempo, gênero, conector). A `note` só aparece depois da conferência e não serve para desambiguar. Em CHOICE B2, a correta deve depender do texto, e os distratores devem ser plausíveis, sem absolutos fáceis de descartar.
4. Confirme com `node tools/build-preview-course.cjs --check` (carrega a cadeia do HTML em `vm`, sem gravar nada) e com a suíte `design/acclivitas/tests/learning-full-courses.cjs`. Os testes são executados pelo runner de QA.
5. Para IT/DE, crie `<idioma>-a1-b2-data.js` + carregador e acrescente as tags antes de `learning-courses.js`. A suíte já está organizada por curso. Para um idioma novo (DE), `metadata` precisa de `namePt`, `endonym`, `greeting` e `sample` (ver `curso-multiplas-unidades.md`).

## Testes

- `learning-full-courses.cjs` usa o HTML e as fontes **reais**. Valida estruturalmente todos os itens: IDs, contagens, gabaritos, opções, tamanhos, proveniência, fonte só de dados, determinismo do compilador (a permutação preserva a resposta autoral e usa as quatro posições), elisão em GAP, rejeição de entrada inválida e preservação integral das 250 atividades da semente. No navegador: busca por Français e níveis A1–B2 com unidades reais; 3/5 sem avanço e 4/5 com avanço; checkpoint até a unidade 2 com retomada após recarga e troca de curso, isolando EN/ES/IT; última unidade B2 sem oferta de unidade inexistente; layout em 320 e 390 px. Os 1.800 itens não são percorridos na interface.
- `learning-units.cjs`: os testes de componente carregam só a cadeia da semente. Os testes de navegador servem a página real por um servidor HTTP de teste (`127.0.0.1`, porta aleatória) que, **só nessa fixture**, remove do HTML as fontes `../content/*.js` e registra as unidades de teste `fr-a1-t02/t03` pela mesma API. O produto não muda para o teste.
- `learning-catalog.cjs`: só as expectativas que mudaram de propósito (o francês deixou de ser piloto só A1; o teste de nível inválido usa C1).
