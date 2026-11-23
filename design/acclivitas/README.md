# Acclivitas — painel de identidade e interface

Abra **[index.html](index.html)** em um navegador. A apresentação principal, as fontes, vetores, capturas e mockups funcionam sem internet e sem instalar dependências. Os links para referências externas naturalmente exigem conexão.

Alternativa opcional: nesta pasta, execute `python -m http.server 8765 --bind 127.0.0.1` e abra `http://127.0.0.1:8765`. O painel não precisa de servidor ou build para funcionar.

## Direção Intermediária adotada

A [direção Intermediária](DIRECAO-INTERMEDIARIA.md) é a base visual para evoluir o aplicativo. O documento registra as visões projetadas, as inspirações e os critérios de aplicação nas telas.

O [protótipo navegável](previews/tres-direcoes/index.html) permite alternar entre Conservadora, Intermediária e Extremista durante a mesma demonstração. O [painel comparativo](previews/tres-direcoes/comparacao.html) reúne capturas em 390 × 844, a contagem de texto comparada ao Android e as referências do Dribbble. Ambos abrem offline pelo navegador.

O protótipo usa as duas primeiras unidades de cada nível disponível nos cinco idiomas e na trilha anterior de inglês. Em **Perfil**, edite a pose, cor, acessório e mão da Liva. Abra os cartões de idioma para acompanhar os checkpoints de cada nível no modo atual. O progresso e o avatar ficam na aba.

Em **Redes → Aplicativos**, a lista simulada inclui ícones locais. O Android lê os ícones instalados no aparelho. Permissões, microfone, AnkiWeb e correção complementar usam demonstrações locais na prévia. A primeira atividade de escuta de cada idioma tem uma amostra de áudio local.

Para verificar o fluxo ou reproduzir as capturas com Playwright instalado, execute a partir desta pasta:

```bash
node --test tests/tres-direcoes.cjs
node tests/tres-direcoes-capturas.cjs
```

## Continuação aprovada: idiomas e atividades

A [galeria completa](previews/todas-as-interfaces.html) e o [protótipo atualizado](previews/welcome-motion-prototype.html) continuam a proposta A da boas-vindas nos idiomas, unidades, exercícios e correções. A lição de demonstração responde e calcula cinco atividades. [Escopo e verificação](../../docs/prototipo-idiomas-atividades.md). Este preview não altera o APK.

## O que foi entregue

- Direção **Pausa que vira prática**, personagem Liva e sistema visual.
- Marca completa, reduzida, monocromática, negativa e camadas de ícone Android em SVG; recursos vetoriais iniciais em `assets/android/`.
- Oito telas em 412 × 915 e estados navegáveis, mais onboarding e controle de tempo.
- Gestos na interface: joinha no acerto e indicador em sinal de “não” no erro, sem faixas e com redução de movimento. Faixas ficam restritas à marca, ao ícone e ao marketing.
- Nove poses com reações por contexto: acenar, guiar, pensar, ouvir, falar, pausar, celebrar, acertar e rever. [Experimente a galeria](previews/expressions.html): toque ou use o teclado para repetir os movimentos.
- Oito referências verificáveis: sete capturas oficiais e uma síntese documental autoral identificada.
- [Especificação para implementação](DESIGN.md), [fontes de pesquisa](REFERENCES.md), [tokens CSS](tokens.css) e [visão geral das telas](previews/index.html).

## Como explorar

1. Em **Telas**, escolha uma das oito pranchas e um **Estado da tela**.
2. Na questão, alterne os seis formatos de atividade. Selecione uma resposta, confirme e confira a explicação.
3. A fala é simulada: gravação → transcrição → conferir/gravar novamente → confirmar. Não há uso de microfone.
4. Na restrição, escolha foco ou saldo esgotado e siga para estudar. O seletor permite ir diretamente à última correção e ao resultado para comparar exceções.
5. Em Anki, escolha um modo antes de importar. Biblioteca, catálogo, download e falhas são estados de demonstração.
6. Teste texto a 200% e redução de movimento. Role dentro do telefone para acessar conteúdo longo.
7. Login/ranking abrem a versão **Evolução futura**, marcada no telefone. Voltar para **Produto atual** remove Amigos da navegação.
8. Em **Liva em ação**, experimente cada pose. Durante o estudo, observe a troca de gesto ao escolher uma resposta, ouvir, conferir uma transcrição e concluir. Os movimentos são breves, sem loops; os controles de redução são sincronizados.

Os exemplos não medem aprendizagem: o resultado de sessão é ilustrativo e não é calculado a partir das respostas da pessoa. Não há importação real, download, autenticação, persistência, envio de convites, acesso a apps Android ou alteração dos dados do Pausa. Recarregar reinicia a demonstração. Nome e avatar são amostras locais; a seleção do avatar muda a demonstração, sem persistência.

As variantes `assets/liva*-small.svg` são as mãos sem faixa para uso dentro do aplicativo. As versões completas e os símbolos com faixa são reservados à marca e ao marketing.

## Estrutura

| Arquivo/pasta | Função |
|---|---|
| `index.html` | Apresentação e navegação do painel |
| `tokens.css` / `styles.css` | Fundamentos semânticos e composição |
| `app.js` | Estados e interações da demonstração |
| `content.js` | Referências, análise e fluxos complementares |
| `assets/` | Marca, Liva, fontes e camadas de ícone |
| `assets/references/sources.json` | Proveniência das capturas, incluindo a indisponibilidade da captura Busuu |
| `previews/` | Oito telas, estados de correção, visão geral e apresentação em PNG |
| `tests/` | Testes funcionais, auditoria e exportação visual |

## Verificação

Requer Node.js e Playwright com Chromium **apenas para executar testes/exportações**. Não são dependências do painel. Com Playwright instalado no ambiente:

```bash
node --test tests/smoke.cjs
node tests/audit.cjs
node tests/export.cjs
```

Se Playwright estiver em outro projeto, use `NODE_PATH=/caminho/para/node_modules` antes do comando. Nenhum arquivo ou dependência do outro projeto é modificado. No ambiente de criação foi usada a instalação existente em Portfolio. Relatório concreto em [VERIFICATION.md](VERIFICATION.md).

As exportações usam o próprio HTML, não imagens geradas que tentam reproduzir interfaces. `tests/export.cjs` atualiza as telas e a prancha; depois de alterar o design, exporte novamente.

As capturas do painel documentam o protótipo. A interface nativa tem testes próprios no módulo Android. A validação em telefone real, com TalkBack e em pesquisa com usuários, permanece pendente.

## Licenças e autoria

Conceito, marca, gestos, ícones, interface e diagrama documental foram desenhados para esta proposta. As capturas de referência pertencem aos respectivos titulares e são usadas para análise comparativa, com atribuição e link. Não reutilizar esses screenshots no aplicativo ou em campanhas como se fossem ativos da marca.

Fontes obtidas do repositório oficial [Google Fonts](https://github.com/google/fonts), distribuídas sob SIL Open Font License: Bricolage Grotesque, Source Sans 3 e Noto Sans JP. As licenças originais acompanham os arquivos em `assets/fonts/`. Bricolage foi compactada em WOFF2 com caracteres latinos; o subconjunto japonês contém `勉強して`. Source Sans 3 acompanha a versão TTF original, preservando o nome reservado previsto em sua licença. As assinaturas SVG completas têm textos convertidos em curvas.
