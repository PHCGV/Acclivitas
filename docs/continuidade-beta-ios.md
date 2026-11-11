# Continuidade da beta — frente iOS

Atualizado em 11/11/2026. Branch de trabalho: `feat/ios-beta`.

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

O armazenamento é deste navegador e endereço, sem conta ou sincronização entre aparelhos. Quando indisponível, a cópia em memória dura enquanto a página permanece aberta. Só a primeira unidade de cada idioma/nível foi disponibilizada, não o curso completo.

## Arquivos principais

| Caminho | Responsabilidade |
|---|---|
| `design/acclivitas/previews/welcome-motion-prototype.html` | Entrada da prévia |
| `design/acclivitas/previews/welcome-motion-prototype.js` | Telas, navegação, tentativas e integração do progresso |
| `design/acclivitas/previews/learning-prototype.css` | Estilos |
| `design/acclivitas/previews/learning-progress.js` | Regras e validação do progresso |
| `design/acclivitas/previews/learning-content.js` | Metadados e amostra anterior, mantida para compatibilidade |
| `design/acclivitas/previews/learning-unit-content.js` | Conteúdo exportado; gerar pelo script, sem edição manual |
| `tools/build-preview-course.cjs` | Exportação determinística dos JSONs autorais existentes |
| `design/acclivitas/tests/learning-*.cjs` | Testes da prévia |

Os JSONs em `android/app/src/main/assets/course/` foram apenas fonte de leitura para a exportação. Mudanças futuras do formato devem considerar as tentativas já salvas e os identificadores estáveis das etapas.

## Validação e reprodução

Última execução conjunta após a integração e o ajuste visual final: **27 testes aprovados, zero falhas e zero ignorados** (11 de retomada, 7 de progresso e 9 de navegação). Também passaram a verificação do gerador, sintaxe e `git diff --check`. Houve auditoria visual e funcional em Edge/Chromium a 390×844 e 320×568.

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
node --test design/acclivitas/tests/learning-session.cjs design/acclivitas/tests/learning-progress.cjs design/acclivitas/tests/learning-navigation.cjs
```

Em um shell macOS/Linux, defina `NODE_PATH` para o mesmo diretório de módulos antes de rodar os comandos Node:

```sh
export NODE_PATH="$PWD/.tooling/preview-qa/node_modules"
```

`node tools/build-preview-course.cjs` atualiza o conteúdo exportado; `--check` apenas confere, sem escrever. Os testes precisam encontrar o módulo `playwright` e o Chromium instalado. A auditoria deste histórico usou Edge; os comandos acima preparam o Chromium do Playwright em outra máquina, ainda a validar nela.

A suíte antiga `design/acclivitas/tests/smoke.cjs`, do painel `index.html`, apresentava uma falha preexistente antes das mudanças (10/11, timeout no botão Amigos do conceito futuro). Os 27 aprovados referem-se à prévia de idiomas, não a todo o repositório ou aos testes Android.

## Próximo trabalho aceito: mais idiomas antes do iOS nativo

1. Francês e italiano primeiro; alemão na sequência.
2. Para cada novo idioma, começar com **uma unidade introdutória A1**, quatro lições e um checkpoint: 25 atividades por idioma, 50 para francês + italiano. Isso não representa um A1 completo nem um curso A1–B2 pronto.
3. Substituir o seletor fixo de dois idiomas por um catálogo com busca, cursos iniciados e idiomas disponíveis. Cada cartão mostra nome em português e no próprio idioma, conteúdo realmente disponível e ação Continuar/Conhecer.
4. Preservar a navegação Hoje / Idiomas / Revisar e o progresso, nível e tentativa independentes de cada idioma. Oferecer outros níveis somente quando houver conteúdo revisado.
5. Japonês e mandarim ficam para uma fase posterior, com atividades próprias de escrita e pronúncia.

**Esse próximo trabalho está planejado, ainda não implementado.** A ordem é uma recomendação de produto, não uma pesquisa quantitativa de demanda.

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
