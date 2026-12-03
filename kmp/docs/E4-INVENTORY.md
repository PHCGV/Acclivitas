# E4-01 · Inventário e Proveniência de Conteúdo e Pedagogia

> Atualização de execução: o usuário autorizou E4 no host antes do gate físico E3. O inventário abaixo é histórico; consulte [currículo implementado](E4-CURRICULUM.md) e [plano atual](../../tasks/kmp-proximas-etapas-gpt.md). A validação física permanece pendente.

> **Estado histórico do inventário:** esta auditoria era o aceite inicial `E4-01`. A continuidade em host foi autorizada sem aguardar os gates físicos; em 01/12/2026 foram aceitas fatias de equivalências/produção e trilha/Hangul. A expansão completa `E4-02..E4-12` continua aberta. Consulte o plano e o [relatório de execução atual](TEST_REPORT.md).

Evidência JSON gerada em: `output/kmp-e3-2026-11-28/e4-inventory.json`.

---

## 1. Cursos compilados no Android original (`android/app/src/main/assets/course/`)

Observação compartilhada com `ios/Sources/AcclivitasCore/Catalog.swift` (`[12, 12, 24, 24]` unidades = 72 unidades por idioma para `en`, `es`, `fr`, `de`, `it`).

| Arquivo | Idioma | Unidades (A1/A2/B1/B2) | Blocos de lição | Itens totais | Distribuição por tipo | SHA-256 (12 chars) |
| --- | --- | --- | --- | --- | --- | --- |
| `english_a1_b2.json` | `en` | 72 (`12/12/24/24`) | 288 | 1.800 | `CHOICE` 360, `LISTEN` 360, `GAP` 360, `TEXT` 360, `SPEAK` 360 | `f0fbe8296ea8` |
| `spanish_a1_b2.json` | `es` | 72 (`12/12/24/24`) | 288 | 1.800 | `CHOICE` 360, `LISTEN` 360, `GAP` 360, `TEXT` 360, `SPEAK` 360 | `e210b3160926` |
| `french_a1_b2.json` | `fr` | 72 (`12/12/24/24`) | 288 | 1.800 | `CHOICE` 360, `LISTEN` 360, `GAP` 360, `TEXT` 360, `SPEAK` 360 | `1c830b406e51` |
| `german_a1_b2.json` | `de` | 72 (`12/12/24/24`) | 288 | 1.800 | `CHOICE` 360, `LISTEN` 360, `GAP` 360, `TEXT` 360, `SPEAK` 360 | `a9371a503156` |
| `italian_a1_b2.json` | `it` | 72 (`12/12/24/24`) | 288 | 1.800 | `CHOICE` 360, `LISTEN` 360, `GAP` 360, `TEXT` 360, `SPEAK` 360 | `34826d85c950` |
| `english_a1_a2.json` | legado (`en`) | 24 (`pairs`) | — | legado por `pairs` | catálogo histórico A1/A2 | `7c881fb394e5` |

Total ativo nos 5 cursos CEFR Android/iOS: **360 unidades** e **9.000 atividades**, dos quais **3.600 itens (40%)** dependem de `LISTEN` (1.800) ou `SPEAK` (1.800).

---

## 2. Catálogo da prévia e fontes autorais de 7 idiomas (`design/acclivitas/content/` + `tools/`)

Inspeção via `tools/audit-prototype-questions.cjs` (`loadPrototype()`) e `design/acclivitas/content/pedagogy-data.js`:

| Idioma | Modo no protótipo HTML (`loadPrototype`) | Unidades / Itens no protótipo | Fundamentos (`foundations`) | Tipos | Dependências de áudio/voz (`LISTEN` + `SPEAK`) |
| --- | --- | --- | --- | --- | --- |
| `en` | recorte A1/A2 de prévia | 8 unidades / 200 itens | 14 entradas | 40 cada (`CHOICE/LISTEN/GAP/TEXT/SPEAK`) | 80 (40 + 40) |
| `es` | recorte A1/A2 de prévia | 8 unidades / 200 itens | 14 entradas | 40 cada | 80 (40 + 40) |
| `fr` | recorte de prévia (`french-a1-b2-data.js` contém a trilha completa) | 8 unidades / 200 itens | 14 entradas | 40 cada | 80 (40 + 40) |
| `it` | recorte de prévia (`italian-a1-b2-data.js` contém a trilha completa) | 8 unidades / 200 itens | 14 entradas | 40 cada | 80 (40 + 40) |
| `de` | recorte de prévia (`german-a1-b2-data.js` contém a trilha completa) | 8 unidades / 200 itens | 14 entradas | 40 cada | 80 (40 + 40) |
| `ja` | trilha completa A1–B2 (`japanese-a1-b2-data.js`) | 72 unidades / 1.800 itens | 56 entradas + `kana` (15), `japaneseReadings` (62) | 360 cada | 720 (360 + 360) |
| `ko` | trilha completa A1–B2 (`korean-a1-b2-data.js`) | 72 unidades / 1.800 itens | 33 entradas + `jamo` (8) | 360 cada | 720 (360 + 360) |

As sete trilhas completas A1–B2 (`en`, `es`, `fr`, `de`, `it`, `ja`, `ko`, 72 unidades × 25 itens) totalizam **504 unidades e 12.600 itens**, sendo **2.520 `LISTEN` + 2.520 `SPEAK` = 5.040 itens (40%)** dependentes de fala/escuta ou fallback explícito. Esta contagem estrutural não certifica qualidade editorial nem depende do gate físico para testes no host.

### Arquivos de autoria e geração inventariados (somente leitura)

- Fontes HTML/autoria (`design/acclivitas/content/`): `course-authoring.js` (`2d5355fadb7e`), `french-a1-b2-data.js` (`7ef22da4ba04`), `french-a1-b2.js` (`7c18f03c3b47`), `german-a1-b2-data.js` (`44df91dc369a`), `german-a1-b2.js` (`9ed3828804d7`), `italian-a1-b2-data.js` (`9485cecb98b7`), `italian-a1-b2.js` (`b79511ee8003`), `japanese-a1-b2-data.js` (`dce341b5d04e`), `korean-a1-b2-data.js` (`74e4030fcc6a`), `pedagogy-data.js` (`1539adc7eeb8`), `pilot-a1-fr-it.js` (`192016370932`).
- Geradores e auditores (`tools/`): `build-android-courses.cjs` (`f305188c4653`), `build-preview-course.cjs` (`ab006c411343`), `generate-english-course.py` (`bf4b2f5f39ae`), `generate-spanish-course.py` (`6363782c5cc6`), `audit-learning-content.cjs` (`ac60b651807b`), `audit-prototype-questions.cjs` (`5873cd9d7831`).
- Pedagogia e escrita asiática (`AcclivitasPedagogyData`): 7 perfis de ensino (`profiles`), 7 blocos de `foundations`, 15 grupos em `kana`, 8 grupos em `jamo`, 62 leituras japonesas (`japaneseReadings`), leituras `readings` para `ja` e `ko`, 7 conjuntos em `visualVocabulary` e 5 referências de imagem em `images`.

---

## 3. Contrato editorial e de compatibilidade para E4-02..E4-12 (desenvolvimento no host autorizado)

1. **IDs estáveis de progresso:** En/Es seguem `course:${unit.id}:${position * 5 + offset}` conforme `ios/Sources/AcclivitasCore/Catalog.swift`; Fr/De/It e fontes `design/acclivitas/content/` usam `item.id` explícito; `ja`/`ko` devem manter IDs imutáveis entre gerações.
2. **Proveniência e revisão editorial:** Todo pacote empacotado no KMP preserva `sources[]` (`editorialStatus`, autoria, `version`) e `curriculumVersion` no nível do item/unidade.
3. **`LISTEN` / `SPEAK` sem falsa conclusão:** 40% dos itens dependem de áudio/microfone. Quando `TtsGateway` / `SpeechGateway` estiver indisponível no aparelho/emulador/desktop, a UI/domínio (E4) deve declarar indisponibilidade ou fallback explícito sem marcar acerto automático.
4. **Regra de escrita JA/KO:** Teoria/escrita orientadora e `Audio`/`Fala` devem respeitar o contrato de não conceder bônus automático fora das sessões avaliadas (sessões normais elegíveis exigem avaliação verificada).
