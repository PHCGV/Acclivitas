# Unidades piloto A1 — francês e italiano (prévia)

Atualizado em 11/11/2026. Estado editorial: **piloto — revisão humana de idioma pendente**.

## Escopo e limites

- Uma unidade introdutória A1 por idioma: quatro lições e um checkpoint, cinco atividades cada. São 25 atividades em francês e 25 em italiano, 50 no total.
- **Não é o nível A1 completo** nem há outros níveis. A interface oferece somente A1 e sinaliza "unidade piloto".
- Formatos já suportados pela prévia: escolha (CHOICE), escuta com alternativa em texto (LISTEN), lacuna com banco (GAP), cópia de trecho (TEXT) e fala na versão digitada (SPEAK). A pronúncia não é avaliada; a escuta usa apenas voz local do navegador, quando houver.
- Correção: a normalização atual ignora maiúsculas, espaços extras e ponto final, e trata ’ como '. **Acentos contam** (por exemplo, `minérale`). Variantes aceitas estão listadas item a item.

## Autoria, fontes e condições

- Elaboração original assistida por IA para o projeto Acclivitas, em 11/11/2026. Nenhuma frase, tradução, áudio ou exercício de terceiros foi importado. Tatoeba, Kaikki/Wiktionary e Français interactif **não** foram usados nesta etapa.
- Referência curricular: [descritores do QECR/CEFR (Conselho da Europa)](https://www.coe.int/en/web/common-european-framework-reference-languages/cefr-descriptors), usada somente para parafrasear objetivos A1 (cumprimentos, apresentação, trocas pessoais simples). Não é fonte das frases.
- Condições de uso: conteúdo original do projeto; nenhuma licença aberta foi declarada. As condições fora do projeto ficam a definir pelos responsáveis.
- Cada item registra `id` estável, `provenance` (referência ao bloco de proveniência da unidade) e `editorialStatus`. O gerador recusa itens sem esses campos ou com fonte externa declarada.
- Aceite técnico **não** equivale a validação pedagógica. Nenhuma revisão por especialista no idioma foi realizada até aqui.

## Lições e objetivos

| Etapa | Objetivo | Francês (exemplos) | Italiano (exemplos) |
|---|---|---|---|
| Lição 1 | Cumprimentar, despedir-se e dizer o próprio nome | bonjour, bonsoir, salut, au revoir, à demain, je m'appelle | buongiorno, buonasera, ciao, arrivederci, a domani, mi chiamo |
| Lição 2 | Perguntar nome e origem e responder | comment vous appelez-vous ?, tu viens d'où ?, je viens de/du | come si chiama?, di dove sei?, sono di, vengo da/dal |
| Lição 3 | Informações pessoais simples: cidade, idade, idiomas | j'habite à, j'ai … ans, je parle | abito a, ho … anni, parlo |
| Lição 4 | Pedidos simples e cortesia | s'il vous plaît, merci (beaucoup), de rien, excusez-moi, je voudrais | per favore, grazie (mille), prego, scusi, vorrei |
| Checkpoint | Retomar somente o que foi ensinado | origem × moradia, pedido duplo, nome informal, cidade, despedida | idem |

Registro: `tu` aparece entre colegas e amigos; `vous` (francês) e `Lei` (italiano) na recepção e em pedidos a desconhecidos. Os itens evitam adjetivos de nacionalidade e concordâncias de gênero ambíguas.

## Checklist editorial (para a revisão humana)

- [ ] Ortografia, acentos, apóstrofos e pontuação em cada frase (inclusive espaço antes de `?` e `!` em francês).
- [ ] Naturalidade e registro (tu/vous, tu/Lei) adequados à situação descrita em `context`.
- [ ] Uma única resposta correta; alternativas e banco plausíveis, sem duplo sentido.
- [ ] Enunciado não revela o gabarito; o checkpoint usa só conteúdo das lições.
- [ ] Variantes aceitas suficientes (com e sem vírgula onde fizer sentido) e coerentes com a normalização.
- [ ] Explicação e pista em português corretas e sem antecipar a resposta além do necessário.
- [ ] Adequação ao A1 (vocabulário frequente, frases curtas).
- [ ] Registrar revisor, data e decisões; só então mudar `editorialStatus` dos itens revisados.

## Edição e exportação

1. Editar `design/acclivitas/content/pilot-a1-fr-it.js`, preservando ids de unidade, etapa e item (progresso e tentativas salvos dependem deles).
2. `node tools/build-preview-course.cjs` valida e grava `design/acclivitas/previews/learning-unit-content.js`.
3. `node tools/build-preview-course.cjs --check` apenas confere os dados exportados (não escreve).

Nomes, endônimos, saudações e níveis dos cursos ficam em `design/acclivitas/previews/learning-courses.js`, que também integra os pilotos a `window.coursePreviewData` a partir da unidade exportada, sem copiar itens.
