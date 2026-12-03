# Liva · duas representações, uma experiência

A interface aprovada é a Intermediária. As opções visuais agora são **Liva 2D** e **Liva 3D**, com a mesma navegação, conteúdo, hierarquia e catálogo de 17 estados. A pasta `tres-direcoes` foi mantida para preservar os links existentes.

## Referência 2D oficial

A base é a Liva de [pr.acclivitas.app](https://pr.acclivitas.app/), usando os SVGs em `design/acclivitas/assets/`. Em 27/11/2026, o contrato anterior que mantinha os SVGs originais intocáveis foi superado para corrigir a anatomia de 6 para **5 dedos (4 dedos superiores + 1 polegar lateral)**:

- **Contrato 5 = 4 + 1:** todas as mãos abertas (incluindo `liva.svg`, `liva-small.svg`, `liva-think.svg`, `liva-celebrate.svg`, `liva-wave-small.svg`, `liva-think-small.svg`, `liva-speak-small.svg`, marca/logotipos, ícones adaptativos, `marca.svg` e vetores Android em `assets/android/`) têm exatamente **4 dedos superiores + 1 polegar lateral**, removendo o sexto dedo na lateral direita. A pose `liva-celebrate-small.svg` também foi corrigida para 5 dedos (polegar + 2 dedos elevados em V + 2 dedos dobrados).
- **Poses fechadas e específicas:** `liva-guide-small.svg`, `liva-listen-small.svg`, `liva-focus-small.svg`, `liva-correct.svg`, `liva-correct-small.svg`, `liva-error.svg`, `liva-error-small.svg` e a silhueta `CURL` de `export_2d.py` preservam seus 5 dedos visíveis coerentes.
- **Preservação visual e proveniência:** rosto, azul `#2074BA`, contorno `#182B3A`, punho e `viewBox` permanecem preservados. Os derivados da interface continuam removendo apenas as linhas de articulações. Ao executar `export_2d.py`, `motion/vectors/provenance.json` e os hashes de `website_assets` / `sources` são atualizados a partir dos SVGs corrigidos.

A tabela abaixo registra os hashes do retrato histórico publicado em 26/11/2026 (anterior à correção de `liva-wave-small.svg` para 5 dedos; superado pelos hashes correntes em `motion/vectors/provenance.json` após regeneração 2D):

| Recurso publicado (histórico 26/11/2026) | SHA-256 anterior à correção |
| --- | --- |
| `/media/liva-wave-small.svg` | `0f96bc5f56429b5f847fe6e9ab27957a47bb0a17703a362cff59bc72a3ade396` |
| `/media/liva-correct-small.svg` | `15e2629b75206be05e8b8fa5ae70f2e4d45c751a686371dcc95c6eaa9400fad0` |

A silhueta 4+1, o azul `#2074BA`, o contorno `#182B3A`, os olhos, a boca e o punho seguem essa família gráfica. As poses adicionais partem dos mesmos SVGs, com deformações vetoriais e expressões próprias. A versão 2D não é uma projeção achatada do modelo 3D. Os derivados para interface removem as linhas de articulações. O joinha de acerto usa o mesmo azul das demais poses e o indicador de correção usa coral, acompanhados dos textos da interface. Não há faixa na mão dentro do app.

Os SVGs finais editáveis e a proveniência estão em `motion/vectors/`. `export_2d.py` gera todos os quadros a partir dos vetores, sem Blender. `tools/export-liva-2d.cjs` rasteriza esses quadros no Chromium e codifica os WebPs com FFmpeg. A receita 3D e suas cenas são preservadas.

## Catálogo e reprodução

Os gestos Peek e Vem cá foram retirados das duas representações, incluindo catálogo, personalização, fontes de geração e recursos distribuídos. Seus identificadores não possuem aliases nem versões renomeadas. A tela inicial usa o Aceno original já existente, e flashcards revelados mantêm Repouso. A exclusão deve continuar sendo verificada nos testes para impedir que a mesma animação reapareça com outro nome.

As duas versões compartilham `catalog.json`: mesmos identificadores, duração, 20 fps e eventos. Cada versão tem 17 animações e 17 imagens estáticas transparentes de 320 × 320, totalizando 68 WebPs. A versão 2D adapta a coreografia à anatomia gráfica dos SVGs; não exige coincidência de pixels com o 3D.

- Stop, Pensando, Correto, Quase, High five, Recompensa, Aguardando, Relaxar, Aceno e Repouso formam o conjunto principal.
- Guiar, Ouvir, Falar, Foco, Celebrar unidade, Rever resposta e Moeda de tempo completam os 17 estados.
- Apenas Repouso repete, enquanto há resposta pendente. Eventos pontuais não reiniciam ao trocar a representação.
- Mão esquerda, cor e acessórios do avatar são preservados na troca. A moeda não é espelhada.
- Redução de movimento, aba oculta e elemento fora da área visível usam imagens estáticas. Falha do clipe usa sua imagem estática.
- O mapa de tarefas de escrita continua sem a mascote.

Os gestos são expressões autorais da personagem, sem promessa de tradução ou equivalência com uma língua de sinais.

## Escolha da representação

O padrão é 3D. A seleção está nos controles externos e em Perfil → Aparência e sons; a galeria também oferece o seletor. A preferência fica em `acclivitas.liva.variant`, com fallback em memória se o navegador bloquear o armazenamento. A URL `?mascote=2d` ou `?mascote=3d` prevalece na abertura; mudar a opção atualiza a URL e salva a escolha sem recarregar. Links antigos com `?direcao=` abrem a interface unificada.

A troca de representação altera somente as imagens e sua reprodução. Resposta digitada, opção selecionada, posição, histórico, saldo e personalização permanecem na sessão. Uma animação pontual já iniciada passa à pose estática da versão escolhida, sem repetir o evento; a espera contínua pode retomar no novo estilo.

## Reprodução local

```bash
python3 design/acclivitas/motion/export_2d.py
node tools/export-liva-2d.cjs
node design/acclivitas/tests/tres-direcoes-capturas.cjs
```

As ferramentas Node exigem Playwright disponível e Chromium instalado; `ACCLIVITAS_TEST_BROWSER` permite indicar o executável local. O protótipo e a galeria entregues funcionam por `file://`, sem instalação nem acesso à rede.

Esta entrega modifica o protótipo web e os recursos de design. A integração das duas representações ao Android exige uma etapa própria; não foi gerado novo APK nesta alteração.
