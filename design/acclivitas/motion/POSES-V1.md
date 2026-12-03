# Liva — catálogo ampliado e reprodução no protótipo

Implementado em 26/11/2026 a partir da referência de 12 poses fornecida pelo usuário. A coleção utiliza o gerador 3D original, com palma e dedos de superfície contínua, rosto, sobrancelhas e material fosco. As mãos da interface permanecem sem faixa.

## Experimentar

- [Galeria offline de poses](../previews/tres-direcoes/liva.html).
- [Protótipo integrado](../previews/tres-direcoes/index.html).
- [Prancha das 12 poses](../../../output/liva-poses-v1/liva-12-poses.png).
- [Modelo, clipes e prévia em pacote](../../../output/liva-poses-v1/liva-modelo-e-clipes.zip).

A galeria permite reproduzir cada gesto, interromper o repouso, parar todas as animações, espelhar a mão e conferir fundo escuro. O repouso repete durante a demonstração até ser interrompido. O seletor de avatar reúne 13 poses estáticas: as 12 da referência e a celebração anterior.

O catálogo também está dentro do protótipo principal em **Perfil → Liva**, logo abaixo do cartão da pessoa. A tela reúne os 17 estados, com reprodução por toque e **Parar prévias**. As 11 poses de avatar oferecem **Usar no perfil**; a escolha altera somente a pose, mantendo cor, acessório e orientação. A moeda e as demais reações contextuais continuam disponíveis para experimentar. Sair do catálogo interrompe as prévias. O atalho **Catálogo da Liva**, nos controles externos da prévia, abre essa mesma tela sem recarregar o aplicativo.

## Catálogo versionado

`catalog.json` é a fonte de nomes, durações, aliases e agrupamento. O gerador exporta `assets/liva-catalog.js` para carregamento offline pelo navegador, sem requisição de JSON por `fetch`.

| Estado | Identificador | Duração |
|---|---|---:|
| Stop | `stop` | 0,7 s |
| Pensando | `think`, alias `thinking` | 2 s |
| Correto | `correct` | 0,8 s |
| Quase | `almost` | 1 s |
| High five | `high_five` | 0,8 s |
| Recompensa da mão | `reward_hand` | 1,5 s |
| Aguardando | `finger_tap` | 2 s |
| Relaxar | `relax` | 3 s |
| Aceno / Tchau | `wave` | 1,5 s |
| Repouso | `idle` | 6 s, repetível |

Também permanecem `guide`, `listen`, `speak`, `focus`, `celebrate`, `error` e `reward`. Este último continua sendo a **moeda de tempo**, separada da reação da mão. São 17 estados, cada um com WebP animado e estático, totalizando 34 arquivos.

O joinha mantém o mesmo azul das demais poses e o indicador coral permanece na correção incorreta. Os demais gestos da mão são azuis. Os movimentos são autorais da mascote; não constituem material de ensino de uma língua de sinais.

## Comportamento na interface

O controlador `liva-motion.js` recebe pose, identificador de evento e modo `once`, `waiting` ou `still`. A função `liva()` do protótipo mantém seus argumentos anteriores. A fonte de dados de notas e bônus continua sendo o fluxo de estudo.

- O repouso aparece nas questões pendentes e continua durante digitação e seleção. Áudio, gravação e feedback substituem esse estado. A prática guiada usa o mesmo comportamento.
- O personagem só anima quando está visível. Aba oculta, saída da página ou rolagem para fora do espaço visível interrompem a reprodução. Ao retornar, o repouso recomeça se a resposta continuar pendente.
- Um redesenho conserva o elemento de imagem em andamento e sua reprodução. Gestos pontuais já apresentados não reiniciam no mesmo evento.
- Na redução de movimento, usar diretamente a pose estática. Uma falha no clipe também utiliza o arquivo estático e permite continuar respondendo.
- A orientação esquerda/direita vale para os novos gestos. A moeda conserva sua orientação. As prévias do perfil são estáticas.
- O mapa de tarefas não recebe novas poses; a remoção da mão sobre a ilustração foi preservada.

### Uso contextual

Aceno acompanha a tela inicial. Stop acompanha a restrição. Ao revelar um flashcard, Repouso continua enquanto a pessoa decide sua autoavaliação. Peek e Vem cá foram retirados do catálogo. Aguardando acompanha a importação em andamento. Relaxar aparece ao pausar voluntariamente a lição.

Na correção, Correto e Equivalente mantêm o joinha azul; Incorreto conserva o indicador coral. Na prática guiada, Quase acolhe uma nova tentativa e depois volta ao repouso. **Quase é uma reação visual**, sem criar uma classificação, conceder acerto ou mudar a nota.

Na conclusão, a celebração da unidade tem prioridade. Nas demais sessões, um bônus realmente concedido exibe a reação `reward_hand`; uma sessão aprovada sem bônus exibe High five. A moeda existente acompanha os minutos efetivamente registrados. Essa prioridade mantém uma reação principal por contexto.

Pensando permanece disponível para estados de atenção e processamento. A correção síncrona do protótipo não foi atrasada para apresentar uma animação. Os clipes podem ser interrompidos quando a pessoa avança.

## Autoria e reprodução

Blender 4.5.0 e FFmpeg com `libwebp` e `libwebp_anim`. Renderização local em CPU, sequencial, mantendo a configuração do modelo original. Cada cena é salva com seus controles e quadros-chave antes de renderizar.

```bash
blender -b --python-exit-code 1 --python design/acclivitas/motion/render.py -- \
  --work .tooling/motion/poses-v1/source \
  --assets design/acclivitas/previews/tres-direcoes/assets
```

`--clips` seleciona estados e `--still-only` produz apenas as poses finais. Os arquivos têm 320 × 320 px, fundo transparente e origem a 20 fps. O codificador pode juntar quadros idênticos; a soma das durações conserva o tempo especificado. Somente o repouso recebe repetição infinita no arquivo.

```bash
blender -b --python-exit-code 1 --python design/acclivitas/motion/verify_scene.py -- \
  --source .tooling/motion/poses-v1/source \
  --output output/liva-poses-v1/cenas-verificadas.json
node --test design/acclivitas/tests/liva-assets.cjs design/acclivitas/tests/liva-catalog.cjs
node --test design/acclivitas/tests/liva-motion.cjs design/acclivitas/tests/tres-direcoes.cjs
node design/acclivitas/tests/liva-capturas.cjs
```

Os comandos de navegador requerem Playwright no ambiente de autoria. `NODE_PATH` pode apontar para uma instalação externa e `ACCLIVITAS_TEST_BROWSER` pode selecionar o executável Chromium.

## Evidências e limites

O manifesto dos recursos registra bytes e SHA-256 dos 38 arquivos. O relatório de cenas confere intervalos de quadros, objetos animados e a continuidade das transformações entre primeiro e último quadro do repouso. As capturas são derivadas da galeria e das telas reais com poses estáticas para reprodução consistente.

Os testes cobrem seleção, digitação, correção, áudio, gravação simulada, nova tentativa guiada, saída da área visível, ocultação/retorno da página, movimento reduzido, falha de arquivo, perfil e galeria. A regressão cobre também progressão, saldo, foco e bônus único.

Resultado da verificação: **85 testes aprovados**, 19 cenas Blender verificadas e oito capturas da galeria e do fluxo real, incluindo acesso pelo Perfil e catálogo integrado. Os testes de áudio/gravação usam eventos controlados e não medem qualidade de voz. Os hashes e as durações são conferidos nos arquivos WebP efetivamente exportados. O relatório de cenas registra a diferença máxima das transformações no fechamento do ciclo de repouso, inferior a `1e-5`.

Esta entrega integra o **protótipo web**. Os recursos e a implementação Android permanecem na versão anterior, conforme o escopo escolhido. As gravações de fala do protótipo são simulações. Fluidez e consumo em dispositivos móveis físicos precisam de medição na futura integração nativa.
