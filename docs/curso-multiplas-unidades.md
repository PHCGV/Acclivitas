# Prévia: cursos com várias unidades por nível

> **16/11/2026 (etapa 2/4):** o curso de francês A1–B2 (72 unidades, 1.800 atividades) agora usa este contrato, por meio de `content/course-authoring.js`, `content/french-a1-b2-data.js` e `content/french-a1-b2.js`. Com isso, a prévia passa a 81 unidades e 2.025 atividades. Ver [curso-frances-a1-b2.md](curso-frances-a1-b2.md).

> **17/11/2026 (etapa 3/4):** o curso de italiano A1–B2 (72 unidades, 1.800 atividades, piloto `it-a1-p01` preservado) usa o mesmo contrato, por meio de `content/italian-a1-b2-data.js` e `content/italian-a1-b2.js`. A prévia passa a 152 unidades, 760 etapas e 3.800 atividades. Ver [curso-italiano-a1-b2.md](curso-italiano-a1-b2.md).

> **17/11/2026 (etapa 4/4):** o alemão A1–B2 acrescenta 72 unidades novas e 1.800 atividades, sem piloto na semente. A prévia passa a cinco cursos, **224 unidades, 1.120 etapas e 5.600 atividades**. Fontes `content/german-a1-b2-data.js` e `content/german-a1-b2.js`; todas as unidades DE, inclusive `de-a1-u01`, são autorais. Francês, italiano e as 250 atividades legadas permanecem preservados. Ver [curso-alemao-a1-b2.md](curso-alemao-a1-b2.md).

O texto abaixo descreve a etapa de infraestrutura. Na fixture de navegador de `learning-units.cjs`, as fontes `../content/*.js` são retiradas do HTML servido localmente.

Atualizado em 11/11/2026. **Esta etapa entrega apenas a infraestrutura.** Nenhum curso novo foi escrito e nenhum nível novo é oferecido. O catálogo continua com EN/ES (primeira unidade de cada nível A1–B2) e os pilotos FR/IT A1, totalizando 10 unidades e 250 atividades, com os mesmos IDs. As unidades de várias etapas usadas nos testes são fixtures que só existem em `design/acclivitas/tests/learning-units.cjs`.

Meta de referência para as próximas tarefas (FR, IT e DE): 12 unidades em A1, 12 em A2, 24 em B1 e 24 em B2 por idioma, ou seja, 72 unidades e 1.800 atividades por idioma. A quantidade não certifica nível do QECR. O conteúdo é original e assistido por IA, com revisão humana de idioma pendente. A fala é digitada e a voz é local; a prévia não avalia fluência nem pronúncia.

## Ordem dos scripts (`welcome-motion-prototype.html`)

```text
learning-content.js          amostra antiga (compatibilidade)
learning-unit-content.js     gerado: primeira unidade EN/ES e pilotos FR/IT (não editar à mão)
learning-course-library.js   biblioteca: window.coursePreviewTracks + AcclivitasLibrary
../content/<curso>.js        fontes autorais: chamam AcclivitasLibrary.registerCourse(...)
learning-courses.js          registro do catálogo; fecha a biblioteca
learning-progress.js         regras puras de progresso
welcome-motion-prototype.js  telas
```

As fontes autorais ficam em `design/acclivitas/content/` e entram no HTML **entre** a biblioteca e `learning-courses.js`. Depois desse ponto, `registerCourse` lança erro de registro fechado. `node tools/build-preview-course.cjs --check` lê essa ordem no HTML, carrega a cadeia em `vm`, valida a coleção completa em memória e confirma que as primeiras unidades continuam idênticas às exportadas. Não é preciso gerar nem editar um artefato grande.

## Contrato de conteúdo

```js
window.AcclivitasLibrary.registerCourse('fr', {
  metadata: { pilot: false, note: 'Conteúdo original; revisão humana de idioma pendente.' }, // opcional para fr/it
  levels: {
    A1: [ /* fr-a1-p01 pode ser omitida (ou repetida idêntica); */ unidade02, unidade03 /* ... */ ],
    A2: [ unidade01, /* ... */ ],
  },
});
```

- **Idioma novo** (ex.: `de`): `metadata.namePt`, `endonym`, `greeting` e `sample` são obrigatórios. `pilot` (boolean) e `note` (até 160 caracteres, exibida na legenda de Idiomas) são opcionais. Para FR/IT, os metadados são opcionais. Use `pilot: false` quando o curso deixar de ser piloto.
- **Listas por nível** (`A1`–`B2`): unidades acrescentadas **depois** das que já existem. A primeira unidade existente (`fr-a1-p01`, `it-a1-p01` e as primeiras EN/ES) nunca é substituída e, se repetida no início, deve ser idêntica. Limite de 48 unidades por nível.
- **Unidade**: `id` estável `[a-z0-9-]` (ex.: `fr-a2-u03`), `title`, `objective` e `description` opcional. `provenance` contém `{ id, authorship, editorialStatus, license, externalTextSources: [] }`. `steps` tem exatamente 5 etapas: `id` `${unit.id}:0..4`, quatro `kind: 'lesson'` (`title` "Lição N") e uma `kind: 'checkpoint'` no fim. Cada etapa tem 5 itens.
- **Item**: o mesmo schema do piloto (`content/pilot-a1-fr-it.js`). Inclui `id` único global, `kind` em CHOICE/GAP/LISTEN/SPEAK/TEXT, `locale`, `context`, `prompt`, `reference`, `explanation`, `accepted[]`, `provenance` (= `provenance.id` da unidade) e `editorialStatus`, além de `helpPt` recomendado. CHOICE/LISTEN usam 4 `options` distintas, com `options[correctIndex] === accepted[0]`. LISTEN/SPEAK usam `speakText`. GAP precisa de `Banco:` e `____`. Siga também os formatos de prompt do piloto.
- A validação acontece **antes** de aplicar. Um erro lança `TypeError` com a localização (`fr/A2#3 …`) e nada do curso é aplicado. IDs de unidade e de item repetidos são recusados.

Leitura: `AcclivitasLibrary.units(lang, level)` devolve uma cópia da lista com os mesmos objetos. `window.coursePreviewUnits[lang][level]` continua apontando para a **primeira** unidade.

## Regras de progresso (`learning-progress.js`)

- Dentro da unidade: 4/5 libera a próxima etapa, e o checkpoint só abre depois das quatro lições. Rever ou repetir uma etapa nunca avança duas vezes.
- Entre unidades do mesmo nível: a unidade *k* só abre com a *k−1* concluída (5/5 etapas). Unidades concluídas podem ser revistas. Os níveis continuam independentes e de escolha livre.
- Contagens guardadas para unidades ainda bloqueadas valem 0 e são descartadas. Botões forjados (`data-unit`, `data-step`, `data-unit-select`) e a seleção armazenada são revalidados.
- Depois da última unidade, a prévia mostra "Nível X concluído" com o número de unidades realmente disponíveis, sem anunciar unidades inexistentes. Cursos de uma unidade mantêm os textos anteriores.

API pura: `units`, `unitFor(lang, level, index=0)`, `unitIndex`, `parse/serialize(…, index=0)`, `canOpen`, `status`, `record`, `levelProgress`, `canOpenUnit`, `unitStatus`, `nextUnit` e `fallbackUnit`.

## Armazenamento e migração

| Dado | Primeira unidade do nível | Demais unidades |
|---|---|---|
| Progresso | `acclivitas.preview.trailProgress.v1:<lang>:<nível>` (chave anterior) | mesma chave + `:<unitId>` |
| Tentativa | `acclivitas.preview.lessonAttempt.v1:<lang>:<nível>:<path\|review\|unlock>` (anterior) | mesma chave + `:<unitId>` |
| Ponteiro da última tentativa | `{language, level, source}` (anterior) | + `unit: <unitId>` |
| Unidade escolhida | — | `acclivitas.preview.courseUnits.v1` = `{"fr:A1": "<unitId>"}` (só níveis com mais de uma unidade) |

O registro de progresso continua `{v:1, language, level, unit, passed}`, e `unit` é o ID da unidade. Registros v1 e tentativas v1/v2 existentes pertencem à primeira unidade. A tentativa v1 migra para a etapa 0 da primeira unidade, e a v2 é localizada pelo `step` (`unitId:i`), sem snapshot v3. Uma tentativa nunca é restaurada em outra unidade ou etapa. A seleção `courseSelection.v1` e o nível por curso não mudaram. A unidade lembrada é revalidada a cada carga e, se for inválida, cai para a próxima unidade a fazer. Sem `localStorage`, tudo vale em memória até fechar a página, com aviso.

## Interface

- **Hoje**: mostra a unidade escolhida e retoma a tentativa dela, ou abre a próxima etapa. Quando a unidade escolhida está concluída, o botão leva à primeira unidade incompleta do nível, na próxima etapa real. Mostra "Começar a Unidade NN" ou "Continuar a Unidade NN · Lição K"; se essa unidade tiver uma tentativa guardada, pergunta se você quer retomá-la. Com todas as unidades concluídas, mostra "Nível concluído".
- **Idiomas**: o cartão mostra "UNIDADE NN DE MM". A lista "Unidades do A1" permite escolher unidades concluídas ou a próxima; as bloqueadas não são botões. O resultado do checkpoint leva à unidade seguinte.
- **Revisar**: pratica etapas da unidade escolhida e o checkpoint de outras unidades concluídas, sem mudar a trilha nem apagar a tentativa de estudo de outra unidade.
- **Resultado**: identifica idioma, nível, posição e título da unidade também após lições comuns; o texto se ajusta a 320/390 px e os botões permanecem alcançáveis por rolagem.
- **Catálogo**: em níveis com várias unidades, mostra "Disponível: A1 · 12 unidades / …" e o progresso "A1 · Unidade 03 de 12 · 2 de 5 etapas". Explorar não cria progresso.

## Limites

Prévia web local, sem conta, sincronização ou cobrança. Não há importação automática de corpus, microfone ou avaliação de pronúncia. Android e iOS nativo não foram alterados.
