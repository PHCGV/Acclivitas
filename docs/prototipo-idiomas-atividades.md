# Acclivitas — idiomas e atividades na direção A

07/11/2026. Entrega de preview visual e navegável. A proposta A da boas-vindas aprovada pelo usuário orienta a continuação do fluxo. Não modifica código Android, APK, banco, saldo ou permissões.

## Referências e decisões

- [Mimo — aplicativo oficial](https://mimo.org/mimo-coding-app): referência para exercícios curtos, currículo organizado e feedback imediato. Não foram reutilizados telas, personagens, cores ou assets do Mimo.
- [Duolingo — explicação oficial da trilha](https://blog.duolingo.com/new-duolingo-home-screen-design/): referência para próximo passo inequívoco, unidades menores e revisão acessível. O caminho serpenteado, a cor verde, a coruja, vidas e moedas não foram reproduzidos.
- [Vídeo de Breeje Anadkat enviado pelo usuário](https://x.com/BreejeAnadkat/status/2119040284088787421): composição já inspecionada na pesquisa anterior; cenários expressivos, foco central estável e entrada coordenada. Nesta consulta, o perfil e a publicação responderam 403. Nenhum vídeo adicional foi inspecionado nesta etapa. Não foram inferidas técnicas internas do autor a partir dos agregadores encontrados na pesquisa.

**Sistema visual:** azul #2074BA como cenário, vermelho #EE1D23 em pequenos acentos e branco #FFFFFF nas superfícies de leitura e resposta. Tinta #182B3A, apoio #526778 e azul claro #EAF3FA completam os papéis. Bricolage Grotesque para títulos e expressões; Source Sans 3 para leitura, instruções e controles. Cores semânticas existentes continuam identificando acerto/revisão, acompanhadas por palavras e símbolos.

**Assinatura própria:** janelas de conversa. A expressão Hello/Hola aparece em uma superfície inclinada junto à Liva no curso; durante a atividade, a janela se estabiliza e contém a conversa que precisa ser compreendida. A personagem permanece azul e sem faixa vermelha. Sua pose muda no acerto, na revisão, na escuta e na conclusão.

```text
Idiomas                         Atividade
┌ Azul: título + Hello + Liva ┐ ┌ Azul: progresso + pergunta ┐
└────────────────────────────┘ │ Liva + janela de conversa  │
┌ Branco: idioma + nível      ┐ └────────────────────────────┘
│ Unidade + próximas etapas  │ ┌ Branco: respostas + pista   ┐
│ Continuar lição            │ │ Confirmação estável        │
│ Revisão separada           │ │ Correção e explicação      │
└────────────────────────────┘ └────────────────────────────┘
```

A composição de atividades foi revisada após a primeira captura: ampliou-se o cenário azul e criou-se a superfície branca contínua, aproximando o estudo da boas-vindas sem manter uma lista de campos neutros.

## O que funciona na prévia

Abra [a galeria](../design/acclivitas/previews/todas-as-interfaces.html) ou [o protótipo](../design/acclivitas/previews/welcome-motion-prototype.html) e use **Explorar idiomas** / **Experimentar atividades**.

- Boas-vindas → idiomas, sem nova confirmação da escolha já feita. Pausa → primeira atividade em um toque.
- Inglês e espanhol; seleção A1, A2, B1 e B2; unidade, explicação recolhível, quatro lições e checkpoint representados visualmente.
- Lição demonstrativa com cinco atividades, conteúdo autoral já presente no projeto e explicações originais. Há uma unidade (a primeira) de cada nível/idioma; não é o curso inteiro no navegador.
- Alternativas em duas colunas para respostas curtas e uma coluna para textos longos; lacunas com banco de expressões; escrita; escuta com texto equivalente; fala com alternativa digitada explicitamente identificada.
- Conferência por alternativa ou texto normalizado; cada resposta é registrada uma vez, inclusive após retomar a tentativa. Continuar mantém a explicação da questão anterior disponível antes do avanço. Resultado calculado a partir das cinco respostas, meta de quatro acertos, revisão das explicações e tentativa nova.
- Progresso da trilha (real nesta prévia): a primeira unidade de cada idioma/nível vem de `learning-unit-content.js`, exportado por `tools/build-preview-course.cjs` a partir dos JSONs autorais (4 lições + checkpoint, 5 atividades cada; 8 unidades, 200 atividades). Começa em zero; acertar pelo menos 4 de 5 libera a próxima etapa; abaixo disso a etapa pode ser repetida sem avançar. O checkpoint só abre depois das quatro lições; ao concluí-lo a unidade aparece como concluída, e as unidades seguintes continuam fora da prévia. Etapas concluídas podem ser revistas sem contar de novo; **Revisar** pratica a última etapa concluída (ou a lição 1) e nunca grava progresso; a lição de desbloqueio só avança a própria etapa, quando ela é a próxima. Idiomas, unidade, resultado e o painel Hoje mostram a mesma próxima etapa. O progresso fica no `localStorage` por idioma/nível (`acclivitas.preview.trailProgress.v1:<idioma>:<nível>`), validado contra a unidade exportada; registros inválidos são descartados e, sem armazenamento, vale só até fechar a página. Regras em `learning-progress.js`. Não há revisão espaçada, bônus ou retorno real à rede; saldo e monitor continuam fictícios.
- Retomada da lição: o X abre um diálogo com **Continuar estudando**, **Salvar e sair** e **Descartar tentativa** (Escape equivale a continuar). Começar uma lição com tentativa interrompida pergunta se deve retomar ou descartar e recomeçar; nada é sobrescrito sem escolha. A tentativa guarda atividade atual, alternativa marcada ou texto digitado, respostas já conferidas e o feedback aberto, e é salva no `localStorage` deste navegador, uma por idioma, nível e origem (trilha, revisão ou desbloqueio). Ao recarregar, os dados são validados contra o conteúdo da lição antes de exibir; o acerto é recalculado e texto salvo é tratado como texto. Registros inválidos ou de outra versão são descartados. A tentativa identifica a etapa (formato v2) e só é restaurada nela, se a etapa ainda estiver liberada; tentativas v1, anteriores às etapas, são migradas para a lição 1 (idêntica à antiga lição demonstrativa) com as respostas preservadas. Descartar ou concluir as cinco atividades apaga a tentativa.
- Navegação (incremento 3): uma única barra com **Hoje**, **Idiomas** e **Revisar**, fora da área rolável do telefone e fixa no rodapé; a cena termina acima dela, então não cobre botões. A unidade pertence a Idiomas. A barra some nas boas-vindas, na pausa, na atividade/feedback e no resultado; o diálogo do X continua modal. O destino atual tem `aria-current="page"`; ao navegar, o foco vai para o título da nova tela. `?scene=dashboard|languages|unit|review` abre a tela correspondente. **Hoje** usa o mesmo curso, nível e progresso de Idiomas: a ação principal retoma a tentativa guardada ou abre diretamente a próxima etapa real (unidade concluída leva à unidade). A saudação é genérica e o saldo é rotulado como demonstrativo; não há monitor de apps nem tempo real. **Revisar** é uma tela própria: mostra curso/nível, explica o escopo e pratica a última etapa concluída (ou outra concluída; a Lição 1 quando nada foi concluído) como revisão avulsa, sem gravar progresso e sem tocar na tentativa da trilha. Idioma e nível escolhidos ficam em `acclivitas.preview.courseSelection.v1`, validados contra os cursos exportados; ao recarregar uma atividade, a tentativa guardada tem precedência. Os itens em espanhol exportados não têm `helpPt`; a pista mostra uma orientação curta do próprio formato (escolha, escuta, lacuna, escrita, fala digitada) e, sem pista conhecida, o botão não aparece. Os JSONs autorais e os dados gerados não foram alterados.
- Limites: o armazenamento é local ao navegador e ao endereço do arquivo, sem conta nem sincronização entre aparelhos, e pode ser apagado pelo navegador ou pela limpeza de dados do site. Se o armazenamento estiver bloqueado ou cheio, a retomada e a seleção de curso funcionam só até fechar a página. Os testes automatizados rodam em Chromium/Edge (`design/acclivitas/tests/learning-session.cjs`, `learning-progress.cjs` e `learning-navigation.cjs`); Safari e iPhone não foram testados, e esta prévia HTML não é o app iOS nativo (não implementado).
- A reprodução só usa uma voz local disponível no navegador, após toque. Sem voz ou em falha, mostra texto; não usa voz remota nem pede microfone. A fala é digitada, sem transcrição ou nota fonética. Isso não substitui os recursos Android já implementados.
- Entrada breve das janelas, gesto único da Liva e reação na correção/conclusão. Sem movimentos contínuos durante a leitura. Respostas e navegação não aguardam callbacks de animação. Preferência de movimento reduzido e controle local continuam ativos.

As APIs do navegador foram conferidas em [getVoices](https://developer.mozilla.org/en-US/docs/Web/API/SpeechSynthesis/getVoices) e [localService](https://developer.mozilla.org/en-US/docs/Web/API/SpeechSynthesisVoice/localService). Sua disponibilidade depende do navegador e das vozes instaladas. Não há garantia de áudio em todos os computadores.

## Materiais

- [Visão geral](../design/acclivitas/previews/learning/visao-geral.png).
- [Vídeo dos novos idiomas e atividades](../design/acclivitas/previews/learning/idiomas-e-atividades.mp4): montagem da navegação, com respostas abreviadas para exibição; não representa o tempo de uma lição.
- [Galeria de 57 telas](../design/acclivitas/previews/todas-as-interfaces.html): 12 estados visuais atualizados (cinco interativos), 27 capturas renderizadas do APK, 13 estudos complementares e cinco conceitos futuros. Login, ranking e convites continuam identificados como futuros.
- [Pacote completo](../design/acclivitas/preview-completo-proposta-A.zip): extraia antes de abrir a galeria; inclui fontes, imagens, scripts e vídeo.

Arquivos de implementação da prévia: `welcome-motion-prototype.html`, `welcome-motion-prototype.js`, `learning-prototype.css` e `learning-content.js`. Conteúdo extraído dos cursos autorais existentes; não altera seus arquivos originais. A organização anterior A/B/C da abertura é mantida para consulta, mas o novo trabalho continua a direção A selecionada. As novas telas não introduzem outras propostas concorrentes.

## Verificação e limites

[Relatório das atividades](../design/acclivitas/previews/learning/verificacao.json) e [relatório da galeria](../design/acclivitas/previews/learning/verificacao-galeria.json). Inspeção com Chromium local e revisão visual das capturas:

- Troca de idioma e dos quatro níveis; unidade, ajuda e início da lição.
- Cinco formatos; acerto e erro; explicações; resultado real de 4/5; normalização de texto; resposta repetida ignorada.
- Escuta sem voz local apresenta texto; falha técnica não registra erro de resposta.
- Pausa mantém mensagem automática, ausência de botão de revelação, painel branco até a base e uma ação até a primeira atividade.
- Layout em 320, 360 e 412 px; botões de confirmação/continuidade visíveis; redução de movimento do sistema; ampliação das 57 telas; busca/filtros; Escape com foco na prévia incorporada; ausência de erros JavaScript e falhas de arquivos nos percursos verificados.

Não houve validação física no Android, medição de frames no aparelho, teste com TalkBack real ou certificação pedagógica nesta entrega. O APK permanece inalterado.
