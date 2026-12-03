# Integração dos recursos mobile · v1

Escopo confirmado: consulta em **toda a primeira lição, inclusive questões**. O coordenador integra o checkout; esta pasta contém apenas recursos, autoria e evidência de formato. Nenhuma dependência instalada ou execução no player/aparelho é alegada.

## Relógio

- `reward-clock.json`: 96 × 96 unidades, 30 fps, frames `[0,30)`, **1.000 ms**. Renderizar em **32–40 dp**, sugerido 36 dp. Margem transparente já incluída.
- Ponteiro curto fica a −60°; ponteiro longo vai de −55° a +60° nos primeiros 700 ms e fica estável. A borda cresce no máximo 3% e volta ao tamanho original em 800 ms. Últimos 200 ms têm geometria final estável.
- `iterations=1`, sem loop ou reprodução automática por recomposição. Não é um cronômetro: a posição dos ponteiros não codifica bônus, saldo, duração de lição ou hora atual.
- Na **entrada**, usar a imagem estática pequena junto do valor; relógio + valor abrem o balão da regra já aprovada. Na **conclusão**, animar uma vez junto ao tempo confirmado, sem adiar o botão.
- Movimento reduzido, background, fora da tela, retomada de resultado ou falha de composição: fallback estático. Nunca aguardar animação para conceder tempo ou permitir sair. Se o mesmo evento já foi visto, não reiniciar ao trocar tema.
- `reward-clock-still.svg` e `reward-clock-still.png`: final estático azul claro. Arquivos `-dark` usam o azul do tema escuro. PNGs têm 192 × 192 px transparentes; SVGs, viewBox 96 × 96.
- Cor-base **#17649F**, igual ao `accent` claro atual. O recurso é monocromático: pode receber tint `tokens.accent` no componente Image, preservando alpha. No escuro, usar **#82BEFF**. Não trocar azul por verde/coral nem substituir a Liva.
- Ícone decorativo no resultado: sem foco próprio ou anúncio por quadro. Valor textual pertence ao Compose. Na entrada, a ação do controle externo tem nome acessível e alvo mínimo de 48 dp; o desenho pode continuar pequeno.

## Virada do cartão

- `card-turn.json`: **340 × 260 unidades**, 60 fps, frames `[0,30)`, **500 ms**. Overlay transparente: três camadas de contorno/realce, **nenhum preenchimento**, palavra, face opaca ou imagem.
- Opacidade máxima do contorno: 18%; do realce lateral: 40%. Realce à esquerda antes do meio; à direita após o meio. Overlay integralmente transparente no início, no meio e no fim. Não varre o centro das palavras.
- O mesmo progresso normalizado **p ∈ [0,1]** controla overlay e transformação Compose. Não aplicar outro easing/temporizador só ao texto. O overlay traz easing próprio apenas para sua intensidade, não para a rotação externa.
- Frente: `rotationY = 180*p`, para `p < 0,5` (0°→90°). Segunda face: `rotationY = 180*p − 180`, para `p ≥ 0,5` (−90°→0°). Selecionar uma única face por vez: nunca texto espelhado, faces sobrepostas ou 180° adicionais no overlay. A propriedade de rotação pertence ao Compose, não ao arquivo Lottie.
- Na segunda face, inglês permanece nativo acima da tradução. **Tradução só aparece após completar p=1**; durante o giro a face pode conter apenas inglês. Só a face ativa compõe a árvore acessível, sem duplicação dos textos ocultos.
- Ordem: intenção REVEAL → confirmação de gravação → animação → verso estável. Falha de gravação conserva frente; falha do player após gravação conserva verso. Retomada com `revealed=true` entra no verso sem giro. Não mudar fila, respostas ou revisão em callback de animação.
- Aplicar overlay e face ao mesmo contêiner transformado e com o mesmo centro; não rotacionar ambos separadamente. Não adicionar superfície opaca no overlay. O tamanho de referência não fixa a altura do cartão: adaptar ao layout real/200%, recortar na forma do card e preservar texto inteiro. O brilho é decorativo; não usar clipping para esconder conteúdo.
- Toque em palavra abre só o balão. Área livre/botão acionam revelação; regiões não podem sobrepor-se. Toque que fecha balão não pode também virar/avançar o cartão. Durante giro, ignorar novas intenções e abrir consulta apenas ao estabilizar, sem perder texto/foco.
- Fallback do card é **ausência do overlay** e a superfície Compose estável. Não há segunda imagem de cartão: isso evita duplicar/encobrir o texto e mantém o tema nativo.

## Sentidos editoriais

`sentidos-en-primeira-licao.json` contém **24 entradas candidatas**: 19 palavras/contração e cinco nomes próprios. `meaningPt` é o balão recomendado; `commonMeaningsPt` e `editorialNotePt` são apoio de revisão, não texto a inserir inteiro no balão. Em especial, `to` nesta expressão marca ligação com o verbo: não substituir automaticamente por “para”.

Vincular por **ocorrência visível**, conferindo campo, intervalo e substring. A lista não é um resolvedor nem um dicionário geral. Não procurar em gabaritos, `accepted`, `reference` ou explicação ainda oculta. Maiúsculas/pontuação não viram entradas independentes; contração `I'm`/`I’m` é unidade; apóstrofo não é palavra. Nome próprio recebe identificação, nunca tradução ou indicação de resposta correta.

Campos de questões podem conter consultas com rascunho/seleção/IME: preservar todos. Registrar ajuda conforme o contrato de evidência vigente; os recursos não alteram nota, critérios, bônus ou geração. Cobrir novas palavras visíveis que o integrador acrescente exige nova autoria; a lista não autoriza fallback por tradução literal global.

## Aceites ainda pendentes no produto

Decodificar em compottie-lite 2.2.4; conferir 1x/tema/alpha/tempo real; compatibilizar escala e clipping com a face Compose; mostrar tradução só ao final; testar interrupção e retomada; verificar fonte acessível, teclado/TalkBack e toque por palavra; nenhum bloqueio do CTA da conclusão. Arquivos passam por schema/perfil estático nesta entrega; isso não substitui esses aceites.
