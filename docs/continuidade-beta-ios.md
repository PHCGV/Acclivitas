# Continuidade da beta — frente iOS

Atualizado em 19/11/2026. Branch de referência: `feat/ios-beta`. O coreano está numa worktree local separada, sem envio ao GitHub.

Estado atual: o **coreano / 한국어** entrou com 72 unidades novas (12 A1/12 A2/24 B1/24 B2, 1.800 atividades, sem piloto, IDs `ko-a1-u01`…`ko-b2-u24`). São 360 cenas reutilizadas em cinco formatos, não 1.800 cenários independentes. A prévia passa a ter **sete cursos, com 368 unidades, 1.840 etapas e 9.200 atividades**, e as 7.400 atividades anteriores (incluindo o japonês) continuam iguais. Detalhes, autoria mista e limites em [curso-coreano-a1-b2.md](curso-coreano-a1-b2.md).

Ficam pendentes a revisão humana de idioma, o IME físico, a voz real e Safari/iPhone. Os testes de IME e de voz usam eventos e vozes simulados. O curso não tem certificação QECR/TOPIK. Os resultados da suíte e do QA final serão registrados pelo runner e pelo líder.

Histórico anterior (JA, 18/11/2026): o **japonês / 日本語** entrou com 72 unidades (1.800 atividades, sem piloto). A prévia passou a ter seis cursos, com 296 unidades, 1.480 etapas e 7.400 atividades. Detalhes em [curso-japones-a1-b2.md](curso-japones-a1-b2.md).

Histórico anterior (FR/IT/DE, 17/11/2026): cinco cursos, 224 unidades, 1.120 etapas e 5.600 atividades. As seções abaixo guardam o histórico de cada etapa.

## Estado entregue

A implementação desta frente é uma **prévia HTML/CSS/JavaScript funcional**, com persistência local. O aplicativo iOS nativo ainda não foi implementado; `ios/` continua reservado. Safari e iPhone físico ainda precisam de validação. O desenvolvimento Android é responsabilidade da outra frente e nenhum arquivo Android foi alterado nesta entrega.

Abra [`welcome-motion-prototype.html`](../design/acclivitas/previews/welcome-motion-prototype.html) no navegador depois de clonar o repositório. O GitHub apresenta o código do HTML; a prévia funciona abrindo o arquivo localmente.

Já funciona:

- Sair da lição com as opções continuar, salvar e sair ou descartar.
- Retomar atividade, alternativa/rascunho e correção, inclusive após recarregar.
- Uma unidade por idioma/nível em inglês e espanhol A1–B2: 8 unidades, 40 etapas e 200 atividades autorais.
- Quatro lições e checkpoint; aprovação com 4/5 libera a próxima etapa. Rever uma etapa não duplica o avanço.
- Progresso e tentativas separados por idioma/nível. Tentativas antigas v1 migram para a primeira lição, cujo conteúdo foi preservado.
- Navegação Hoje / Idiomas / Revisar, seleção de curso preservada, Hoje abrindo a próxima etapa ou retomando a tentativa.
- Dicas de apoio quando o item em espanhol não traz dica própria. Saldo explicitamente demonstrativo, sem monitorar aplicativos ou liberar tempo real.

### Catálogo de idiomas e pilotos FR/IT (branch local de expansão, ainda sem envio)

- **Catálogo** como subvista de Idiomas, aberto por "Trocar idioma" em Idiomas e no acolhimento. Mostra Inglês/English, Espanhol/Español, Francês/Français e Italiano/Italiano, com busca por nome em português, endônimo ou código, sem acento nem caixa. Lista vazia explica o que existe; Escape limpa a busca e depois volta à tela de origem.
- **Meus cursos** reúne idiomas com atividade já aberta, ou com progresso/tentativa salvos (inclusive registros EN/ES anteriores). Apenas conhecer ou selecionar não inicia um curso. **Explorar** mostra os demais com "Conhecer".
- Cada curso lembra o próprio nível; escolher FR/IT depois de ES B2 abre A1 e voltar ao espanhol mantém B2. Só níveis com conteúdo aparecem; níveis forjados são recusados.
- **Francês e italiano: uma unidade piloto A1 cada**, quatro lições e checkpoint, 25 atividades por idioma (50 no total). Conteúdo original, com proveniência e estado editorial por item; **revisão humana de idioma pendente**. Detalhes, objetivos e checklist em [piloto-frances-italiano-a1.md](piloto-frances-italiano-a1.md).
- Exportação total: 10 unidades, 50 etapas, 250 atividades. As 200 EN/ES continuam iguais às fontes Android.
- Hoje / Idiomas / Revisar, regra 4/5, checkpoint após quatro lições, revisão sem avanço e tentativas por idioma/nível/origem foram mantidos.

### Infraestrutura de várias unidades por nível (etapa 1/4 da ampliação FR/IT/DE A1–B2, ainda sem envio)

- **Somente infraestrutura; nenhum curso novo.** `learning-course-library.js` mantém trilhas de unidades por idioma/nível e expõe `registerCourse` para as fontes autorais das próximas tarefas (FR, IT e DE, referência 12/12/24/24 unidades). Contrato, ordem dos scripts, chaves e limites estão em [curso-multiplas-unidades.md](curso-multiplas-unidades.md).
- O progresso libera unidades em sequência dentro do nível (4/5 por etapa, checkpoint após quatro lições, unidade seguinte após o checkpoint). Hoje, Idiomas, Revisar e o catálogo mostram a unidade escolhida. A revisão de outra unidade não muda a trilha.
- As chaves anteriores continuam válidas para a primeira unidade, e as demais unidades usam chaves com `unitId`. O catálogo, as 250 atividades e todos os IDs permanecem iguais. O gerador `--check` também valida a cadeia biblioteca + fontes autorais.
- Testes: `design/acclivitas/tests/learning-units.cjs`, com fixture de teste de três unidades no francês A1 injetada por `registerCourse`. A execução fica a cargo do runner de QA.

### Curso de francês A1–B2 (etapa 2/4 da ampliação, prévia local)

- **Francês completo na prévia: 12 unidades no A1, 12 no A2, 24 no B1 e 24 no B2, totalizando 72 unidades e 1.800 atividades.** O piloto `fr-a1-p01` continua sendo a primeira unidade, intacto, e há 71 unidades/1.775 atividades novas. Total da prévia: 81 unidades, 405 etapas e 2.025 atividades. EN/ES (200), o piloto IT (25) e a semente de 250 atividades não mudaram.
- Fonte estática só de dados `content/french-a1-b2-data.js`, compilador compartilhado `content/course-authoring.js` (determinístico, offline, ordem das opções/banco por ID) e carregador `content/french-a1-b2.js`, com as três tags no HTML antes de `learning-courses.js`. Esquema, edição e limites estão em [curso-frances-a1-b2.md](curso-frances-a1-b2.md).
- Conteúdo original assistido por IA, com dados fictícios; **revisão humana de idioma pendente**. A quantidade não certifica nível do QECR. O QA linguístico foi por amostragem, com correções editoriais aplicadas. A fala é digitada e não há avaliação de pronúncia.
- Testes: nova suíte `learning-full-courses.cjs` (estrutura integral + navegador com HTML real). `learning-units.cjs` isola a fixture de navegador sem as fontes `../content/*.js`. `learning-catalog.cjs` só ajusta as expectativas que mudaram (FR além do A1; nível inválido = C1). O resultado fica a cargo do runner de QA.
- Próxima etapa depois do francês: italiano (abaixo) e, em seguida, alemão A1–B2 com o mesmo compilador.

### Curso de italiano A1–B2 (etapa 3/4 da ampliação, prévia local)

- **Italiano completo na prévia: 12/12/24/24 unidades, 72 unidades e 1.800 atividades.** O piloto `it-a1-p01` continua sendo a primeira unidade do A1, intacto; há 71 unidades/1.775 atividades novas (`it-a1-u02`…`it-b2-u24`), todas no esquema de 5 cenas × 5 formatos (355 cenários, não 1.800 situações). Total da prévia: **152 unidades, 760 etapas e 3.800 atividades**. Francês aceito, EN/ES (200) e a semente de 250 atividades não mudaram.
- Fonte só de dados `content/italian-a1-b2-data.js` (locale `it-IT`) e carregador `content/italian-a1-b2.js`, com as tags no HTML depois do francês e antes de `learning-courses.js`; compilador compartilhado sem alteração. Detalhes em [curso-italiano-a1-b2.md](curso-italiano-a1-b2.md).
- Conteúdo original assistido por IA, dados fictícios, `externalTextSources` vazio; **revisão humana de idioma pendente** e sem certificação QECR. Correções editoriais de QA separado (não humano) foram aplicadas durante a autoria.
- Testes: `learning-full-courses.cjs` escalado para FR + IT (estrutura integral e fluxos reais no navegador para os dois cursos); `learning-catalog.cjs` só ajusta as expectativas do italiano, que deixou de ser piloto só A1. O resultado fica a cargo do runner de QA.
- Etapa seguinte: alemão A1–B2, descrito abaixo.

### Curso de alemão A1–B2 (etapa 4/4 da ampliação, prévia local)

- **Alemão/Deutsch completo nos dados da prévia: 12/12/24/24 unidades, 72 unidades e 1.800 atividades novas.** Não existe piloto alemão na semente: `de-a1-u01` é autoral e validada como as demais. A coleção total passa a **224 unidades, 1.120 etapas e 5.600 atividades**, com francês, italiano, EN/ES e as 250 atividades legadas preservados.
- Fonte JSON literal `content/german-a1-b2-data.js`, locale `de-DE`, e carregador `content/german-a1-b2.js`, depois do italiano e antes do catálogo. Metadados incluem nome, endônimo, saudação e exemplo. Compilador e regras de progresso são os existentes. Detalhes em [curso-alemao-a1-b2.md](curso-alemao-a1-b2.md).
- São 360 cenas autorais, cinco por unidade, trabalhadas em cinco formatos; 1.800 atividades não significam 1.800 situações. Textos e dados são fictícios, `externalTextSources` vazio, revisão humana de idioma pendente e sem certificação QECR. Revisão editorial automatizada separada cobriu guias/cenas autorais, com correções aplicadas; o QA final amostra as 72 unidades.
- `learning-full-courses.cjs` cobre FR + IT + DE, com `hasPilot` explícito: DE valida todas as unidades, incluindo a primeira A1. Catálogo testa cinco idiomas e busca por Alemão/Deutsch/de; códigos inválidos e controles forjados continuam recusados. Fluxos de navegador usam HTML completo, progresso/recarga/troca de curso, repetição 3/5, avanço 4/5 e última B2 sem unidade 25, em 320/390 px. Resultados dependem do runner externo e do QA.

O armazenamento é deste navegador e endereço, sem conta ou sincronização entre aparelhos. Quando indisponível, a cópia em memória dura enquanto a página permanece aberta. EN/ES oferecem a primeira unidade de cada nível; francês, italiano e alemão oferecem o curso A1–B2 completo.

## Arquivos principais

| Caminho | Responsabilidade |
|---|---|
| `design/acclivitas/previews/welcome-motion-prototype.html` | Entrada da prévia |
| `design/acclivitas/previews/welcome-motion-prototype.js` | Telas, navegação, tentativas e integração do progresso |
| `design/acclivitas/previews/learning-prototype.css` | Estilos |
| `design/acclivitas/previews/learning-progress.js` | Regras e validação do progresso |
| `design/acclivitas/previews/learning-content.js` | Metadados e amostra anterior, mantida para compatibilidade |
| `design/acclivitas/previews/learning-course-library.js` | Trilhas de unidades por idioma/nível e API `registerCourse` para fontes autorais |
| `design/acclivitas/previews/learning-courses.js` | Registro central dos cursos: nomes, endônimos, saudação e níveis disponíveis |
| `design/acclivitas/previews/learning-unit-content.js` | Conteúdo exportado; gerar pelo script, sem edição manual |
| `design/acclivitas/content/pilot-a1-fr-it.js` | Fonte editável das unidades piloto FR/IT A1 |
| `design/acclivitas/content/course-authoring.js` | Compilador compartilhado das fontes autorais (FR e IT; depois DE) |
| `design/acclivitas/content/french-a1-b2-data.js` | Fonte estática, só dados, do francês A1–B2 (71 unidades novas) |
| `design/acclivitas/content/french-a1-b2.js` | Carregador: compila e chama `registerCourse('fr', …)` |
| `design/acclivitas/content/italian-a1-b2-data.js` | Fonte estática, só dados, do italiano A1–B2 (71 unidades novas) |
| `design/acclivitas/content/italian-a1-b2.js` | Carregador: compila e chama `registerCourse('it', …)` |
| `tools/build-preview-course.cjs` | Exportação determinística e validação do conteúdo |
| `design/acclivitas/tests/learning-*.cjs` | Testes da prévia |

Os JSONs em `android/app/src/main/assets/course/` foram apenas fonte de leitura para a exportação. Mudanças futuras do formato devem considerar as tentativas já salvas e os identificadores estáveis das etapas e itens.

## Validação e reprodução

Infraestrutura multiunidade validada em 11/11/2026: **48 testes aprovados, zero falhas e zero ignorados**, incluindo os 36 cenários anteriores e 12 de unidades/resultado/layout. Gerador, sintaxe e diff passaram; as 250 atividades existentes e seus IDs foram preservados. Desenvolvimento principal Claude Opus high; após limite de uso, Codex Sol high concluiu a revisão em execuções separadas, com independência por provedor reduzida nessa parte. A auditoria adicional do líder percorreu avanço de unidade, retomada após recarga e revisão sem apagar outra tentativa em 320×568 e 390×844. Os cursos ampliados ainda são a próxima etapa desta base.

Validação da expansão em 11/11/2026: **36 testes aprovados, zero falhas e zero ignorados** — 11 de retomada, 7 de progresso, 9 de navegação e 9 de catálogo. Os 27 cenários anteriores foram preservados; a troca de curso agora usa o catálogo. Também passaram o gerador `--check`, a verificação de sintaxe e `git diff --check`.

Desenvolvimento por Claude Opus high e QA técnico por Codex Sol high em execuções separadas, com aceite do líder. A auditoria adicional em Edge/Chromium a 390×844 e 320×568 verificou catálogo, busca, foco e navegação; percorreu todas as etapas de francês e italiano, incluindo 3/5 sem avanço, 4/5 com avanço, retomada após recarga e revisão sem mudar o progresso. As 200 atividades EN/ES foram comparadas integralmente com a versão anterior. A revisão humana dos idiomas permanece pendente.

Ambiente utilizado: Node.js 24.19.0 e Playwright 1.62.1. As dependências de teste podem ficar na pasta `.tooling/`, já ignorada pelo Git. Exemplo de preparação, sem instalar dependências na raiz do produto:

```text
npm install --prefix .tooling/preview-qa --no-audit --no-fund playwright@1.62.1
node .tooling/preview-qa/node_modules/playwright/cli.js install chromium
```

No PowerShell, a partir da raiz do repositório:

```powershell
$env:NODE_PATH = (Resolve-Path '.tooling/preview-qa/node_modules').Path
node tools/build-preview-course.cjs --check
node --check design/acclivitas/previews/welcome-motion-prototype.js
node --check design/acclivitas/previews/learning-courses.js
node --check design/acclivitas/previews/learning-course-library.js
node --test design/acclivitas/tests/learning-session.cjs design/acclivitas/tests/learning-progress.cjs design/acclivitas/tests/learning-navigation.cjs design/acclivitas/tests/learning-catalog.cjs design/acclivitas/tests/learning-units.cjs
```

Em um shell macOS/Linux, defina `NODE_PATH` para o mesmo diretório de módulos antes de rodar os comandos Node:

```sh
export NODE_PATH="$PWD/.tooling/preview-qa/node_modules"
```

`node tools/build-preview-course.cjs` valida as fontes e atualiza o conteúdo exportado; `--check` apenas confere os dados exportados, sem escrever. Os testes precisam encontrar o módulo `playwright` e o Chromium instalado. A auditoria deste histórico usou Edge; os comandos acima preparam o Chromium do Playwright em outra máquina, ainda a validar nela.

A suíte antiga `design/acclivitas/tests/smoke.cjs`, do painel `index.html`, apresentava uma falha preexistente antes das mudanças (10/11, timeout no botão Amigos do conceito futuro). Os 27 aprovados referem-se à prévia de idiomas, não a todo o repositório ou aos testes Android.

## Próximo trabalho aceito: mais idiomas antes do iOS nativo

1. Francês e italiano primeiro; alemão na sequência.
2. Para cada novo idioma, começar com **uma unidade introdutória A1**, quatro lições e um checkpoint: 25 atividades por idioma, 50 para francês + italiano. Isso não representa um A1 completo nem um curso A1–B2 pronto.
3. Substituir o seletor fixo de dois idiomas por um catálogo com busca, cursos iniciados e idiomas disponíveis. Cada cartão mostra nome em português e no próprio idioma, conteúdo realmente disponível e ação Continuar/Conhecer.
4. Preservar a navegação Hoje / Idiomas / Revisar e o progresso, nível e tentativa independentes de cada idioma. Oferecer outros níveis somente quando houver conteúdo revisado.
5. Japonês e mandarim ficam para uma fase posterior, com atividades próprias de escrita e pronúncia.

**Itens 1 (francês e italiano), 2, 3 e 4 foram implementados na prévia** (ver "Catálogo de idiomas e pilotos FR/IT" acima), com revisão humana de idioma ainda pendente. Alemão, japonês e mandarim continuam fora; nenhum curso foi criado para eles. A ordem é uma recomendação de produto, não uma pesquisa quantitativa de demanda.

Fontes pesquisadas em 11/11/2026:

- [Tatoeba](https://tatoeba.org/en/downloads): frases e traduções. Textos majoritariamente CC BY 2.0 FR, uma parte CC0; conferir créditos e a licença da frase, tradução e áudio separadamente.
- [Kaikki](https://kaikki.org/) / [Wiktionary](https://en.wiktionary.org/wiki/Wiktionary:Copyrights): vocabulário, significados e flexões. Muitas definições são em inglês; preparar explicações em português e cumprir as condições do material selecionado, inclusive atribuição e CC BY-SA quando aplicável.
- [Français interactif / Universidade do Texas](https://utexas.pressbooks.pub/francais-interactif/): referência pedagógica para francês. A edição atual consultada usa CC BY-NC-SA; não presumir autorização para incorporar seu conteúdo em um produto comercial. Confirmar a licença da edição e dos itens específicos.
- [QECR/CEFR — Conselho da Europa](https://www.coe.int/en/web/common-european-framework-reference-languages/cefr-descriptors): referência para objetivos e progressão por nível, não um banco de perguntas pronto.

As fontes são matéria-prima. Elaborar perguntas, alternativas, gabaritos, variantes aceitas e explicações, com revisão por alguém competente no idioma. Registrar fonte, autoria, licença, adaptações e estado editorial; confirmar licenças antes de importar conteúdo. Não classificar o nível apenas pelo tamanho de uma frase nem transformar um corpus em curso automaticamente.

## Histórico desta entrega

- `eaba2ee`: retomada de lições interrompidas.
- `8993344` e `f71c9e8`: exportação dos dados e verificação portátil dos fins de linha.
- `2c9325b`: progresso da trilha.
- `4399b2a`: navegação e contraste dos marcadores de Hoje.

Para continuar, use a branch `feat/ios-beta` e preserve o trabalho da frente Android. Este documento não contém credenciais, logs privados da máquina ou configurações de cobrança.
