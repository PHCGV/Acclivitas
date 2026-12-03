# Alinhamento visual HTML → Compose · 28/11/2026

O pedido atual é reproduzir a direção Intermediária já aprovada no HTML. Esta fatia antecipa a apresentação de E5 por decisão explícita do usuário; não encerra E3 físico nem autoriza a expansão integral de conteúdo E4.

A referência é `design/acclivitas/previews/tres-direcoes/` (`app.js`, `styles.css`, `study-flow.css`, `screen-time.css`), junto do contrato visual em `design/acclivitas/DESIGN.md`. Os arquivos web e os apps originais foram preservados. As diferenças de conteúdo abaixo são intencionais e devem permanecer claras.

## Apresentação e dados

- Hoje acompanha avatar, cartões de lição/saldo de mesma altura, painel de tempo, revisão, meta fixa da amostra e navegação Hoje/Idiomas/Baralhos/Perfil. Não existe medição real de uso: o gráfico fica neutro e os valores são “Não medido”.
- A jornada mantém escolha de bônus, preparação, cinco atividades, feedback individual, resultado e revisão. As transações e a confirmação do último feedback continuam no repositório.
- Idiomas oferece uma lição sintética de inglês A1. Revisar usa os mesmos cinco itens versionados, em outra ordem, com origem de revisão; não conclui a lição como efeito colateral.
- Redes apresenta saldo e configurações de controle explicitamente simulado. Não solicita autorização nativa ou abre um aplicativo de origem real. A barra inferior permanece visível sem aba selecionada, conforme o HTML.
- Perfil usa identidade local. Tema Sistema/Claro/Escuro e Liva 2D/3D persistem em preferências exclusivas do protótipo. Não há conta online, importação Anki, AnkiWeb ou reconhecimento de voz entregue nesta fatia.

A meta da amostra usa a conclusão persistida da única lição no perfil ativo, preservada entre períodos e ciclos. Revisão ou tentativa reprovada não preenchem essa meta; não há promessa de meta diária.

## Recursos e empacotamento

Na fatia visual desta rodada histórica foram reutilizadas sete poses estáticas aprovadas por variante da Liva (14 WebP), sem transformação. A integração posterior de E5 está registrada em [PARITY.md](PARITY.md) e [TEST_REPORT.md](TEST_REPORT.md): 17 estados animados em 2D/3D foram empacotados e conferidos no host, com acessibilidade física ainda pendente. As fontes Bricolage Grotesque e Source Sans 3 mantêm licenças OFL; cinco instâncias estáticas foram derivadas das fontes variáveis existentes para tornar os pesos utilizados explícitos no Compose.

A investigação encontrou `androidResources` desativado na biblioteca KMP Android. O APK histórico `e3a-prototype.apk` tinha zero entradas em `assets/composeResources/`; a presença das fontes nas fontes do projeto não comprovava seu uso no APK. A correção habilita `androidResources { enable = true }` em `:shared`, conforme a [estrutura recomendada do Kotlin Multiplatform](https://kotlinlang.org/docs/multiplatform/multiplatform-project-recommended-structure.html). O APK da nova rodada contém 23 recursos (14 imagens, sete arquivos de fonte e duas licenças), conferidos byte a byte contra as fontes empacotadas. O host inicializa o provider público real do Compose Resources no `TestApplication`; não substitui as imagens por painters falsos.

A versão Android desta fatia é `0.0.2-ui` / código 3, com a mesma identidade isolada `br.com.acclivitas.prototype`. Banco Room v2, regras de domínio e transações permanecem preservados.

## Evidências e limites

As evidências da rodada ficam em [output/kmp-html-parity-2026-11-28](../../output/kmp-html-parity-2026-11-28/). As capturas HTML e Robolectric são comparadas em 390 × 844 e 360 × 800, incluindo 2D/3D, escuro e fonte ampliada. Capturas no host não validam Android físico ou iOS.

A execução final aprovou **147 execuções de teste**, sem falhas, erros ou ignorados. Consulte [TEST_REPORT.md](TEST_REPORT.md) e o [fechamento da rodada](../../output/kmp-html-parity-2026-11-28/FINAL.md). Não houve instalação ou publicação. Sem Mac/Xcode, preferências e apresentação iOS têm apenas implementação em fonte, sem compilação ou execução Apple.
