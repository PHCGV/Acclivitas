# Acclivitas — boas-vindas e pausa em tela cheia

Exploração visual de 07/11/2026, inspirada no vídeo de Breeje Anadkat enviado pelo usuário. Não faz parte do APK e usa dados fictícios.

- Abra `../welcome-motion-prototype.html` para comparar A/B/C. Clique em **Simular tempo esgotado** para ver a palma expandir, sinalizar pare e reduzir antes de revelar a mensagem. A mensagem aparece automaticamente, sem botão para revelá-la e sem o subtítulo de saldo.
- `comparativo-pausa.mp4`: boas-vindas/painel → mensagem automática de tempo esgotado → primeira atividade, em A/B/C lado a lado (esquerda/centro/direita).
- `pausa-proposta-A.mp4`, `pausa-proposta-B.mp4`, `pausa-proposta-C.mp4`: os mesmos fluxos separados.
- `comparativo-pausa.png`: composição final das três pausas.
- `verificacao-pausa.json`: inspeção da nova sequência, cenários e acessibilidade no navegador.
- `acolhimento-proposta.mp4`: demonstração autoral de sete segundos, sem som; abertura A, painel e conclusão simulada. Não representa uma lição real.
- `comparativo.png`: propostas A, B e C lado a lado.
- `verificacao.json`: resumo da inspeção local do navegador. Não é um relatório Android.
- Análise completa em `../../../../docs/referencia-boas-vindas-animadas.md`.

A: cenário azul imersivo para primeiro contato. B: composição editorial centrada na pausa. C: painel direto para retorno diário. Recomendação inicial: A no primeiro acesso e C nos seguintes, sujeita à avaliação visual do usuário.

A página depende apenas de fontes e SVGs locais já incluídos no projeto/pacote. Não exige servidor, login, armazenamento ou internet. Valores e nomes são demonstrativos. Os SVGs da Liva são assets do Acclivitas, não extraídos da publicação externa. A referência externa não é redistribuída neste pacote.

A proposta de interrupção está detalhada em `../../../../docs/prototipo-pausa-tela-cheia.md`. Um toque em **Fazer uma lição** abre a primeira atividade, sem menus intermediários. A mensagem explica uma lição de cinco atividades e aprovação com quatro acertos; nenhum saldo real é concedido. O botão de início do celular é somente uma simulação de navegação. Na redução de movimento, a composição final aparece diretamente.

Fluxo revisado para reduzir ações: a explicação aparece sozinha e a entrada no estudo exige apenas um toque. Não existe seleção obrigatória entre trilha/revisão/baralho neste atalho. As questões da prévia são exemplos de demonstração.

## Direção selecionada e painel inferior

O usuário escolheu a proposta A (primeira à esquerda). Seu painel branco foi estendido até a base da tela, preenchendo todo o espaço restante. O vídeo A e o comparativo animado foram regenerados com esse ajuste. A galeria completa está em `../todas-as-interfaces.html`; o pacote `../../preview-completo-proposta-A.zip` reúne os materiais locais. As propostas B/C continuam disponíveis como comparação.
