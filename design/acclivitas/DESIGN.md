# Acclivitas — Pausa que vira prática

Este documento registra a proposta inicial. A [direção Intermediária](DIRECAO-INTERMEDIARIA.md) reúne as decisões adotadas para a interface atual.

Proposta autoral de identidade e interface Android. Versão de design 1.2, 3 de novembro de 2026. Público inicial: adultos brasileiros que querem estudar inglês e usar redes com mais intenção. Slogan de referência: **Aprendendo línguas a todo momento.**

## Conceito e limites da entrega

A interrupção vira uma passagem curta e compreensível: pausar, praticar, continuar. A mão comunica escolha e limite; a faixa sinaliza a passagem; cinco módulos representam uma sessão real de cinco atividades. A marca não depende da etimologia do nome, de montanhas, escadas ou setas.

O diferencial é aplicar o mesmo gesto à identidade, à restrição e à correção, mantendo aprendizado e tempo como informações diferentes. O personagem acompanha a ação; não é a única fonte de personalidade. Tipografia, faixa, proporções e estrutura continuam funcionando sem ele.

O painel é uma especificação visual interativa, não uma implementação do produto. Dados, sessões, resultados, ranking, arquivos e downloads são fictícios. As amostras de exercício não constituem um curso ou uma avaliação; o resultado de exemplo não é calculado a partir das respostas. As ações não acessam Android, microfone, redes, contas ou dados reais. Não há persistência entre recargas, autenticação ou backend.

A base técnica consultada é o protótipo Pausa 0.3.0: Kotlin/Compose/Room, Android 10+, estudo local, acessibilidade opcional e AnkiWeb como serviço externo. Este trabalho não modifica o aplicativo, seu pacote, assinatura, versão ou dados.

## Identidade e Liva

**Símbolo:** palma aberta com quatro dedos verticais de alturas diferentes e polegar lateral. Azul, contorno escuro e faixa horizontal vermelha. Dedos arredondados oferecem acolhimento sem apagar o sinal de limite. Não usar mão realista, luva policial ou placa octogonal de trânsito.

**Personagem Liva:** companheira curiosa e direta. Olhos e boca discretos na palma, humor contido e ausência de braços/corpo acessórios. Usar no dashboard, correção, restrição e conclusão de unidade. Nunca usar expressão acusatória, choro, ameaça, dívida de sequência ou hostilidade. Não dar voz à personagem por cima de instruções necessárias.

**Aplicação por contexto:** a faixa fica restrita ao ícone, às assinaturas da marca e às peças de marketing. Dentro do aplicativo, todas as mãos aparecem sem faixa, inclusive no cabeçalho, onboarding, dashboard, avatares, restrição, correção e conclusão.

**Feedback gestual solicitado:** acerto recebe joinha; erro recebe indicador em sinal de “não”. A mão permanece azul, sem faixa vermelha ou verde. Os painéis e textos de feedback mantêm suas cores semânticas de sucesso e erro. O gesto de erro é um balanço curto, sem repetição contínua, acompanhado de explicação. Nos flashcards, a mesma sinalização descreve “Lembrei”/“Não lembrei”, com rótulo explícito de resultado declarado; nunca afirma que houve verificação. Informações continuam presentes sem movimento ou percepção das cores.

### Expressividade por ação

As poses variam na silhueta, nos dedos, nos olhos e na boca. O movimento reforça uma reação; não substitui o desenho por uma rotação genérica da mesma palma aberta.

| Momento | Pose e expressão | Movimento único |
|---|---|---|
| Boas-vindas e biblioteca vazia | Aceno, dedos soltos e sorriso | Aceno de 620 ms |
| Próxima lição, escolha pronta, verso revelado e prévia Anki | Indicador apontando para a ação abaixo | Indicação de 420 ms |
| Questão, processamento, falha técnica e conferência da transcrição | Dedos recolhidos e olhar atento à tarefa | Inclinação de 560 ms |
| Escuta | Palma curvada e expressão atenta ao som | Inclinação de 600 ms; repetir ao ouvir novamente |
| Repetição de frase antes da transcrição | Boca aberta e sinais de fala | Dois pulsos leves em 480 ms |
| Controle pausado ou foco ativo | Dois dedos marcando pausa, olhos fechados e expressão calma | Assentamento de 360 ms |
| Unidade/sessão concluída e ativação confirmada | Vitória com os dedos, sorriso aberto | Salto curto de 560 ms |
| Acerto | Joinha e sorriso | Entrada de 360 ms |
| Erro | Indicador em sinal de “não” | Balanço de 400 ms |

O cabeçalho e o avatar pessoal são identificadores estáveis; não precisam acompanhar cada reação. Em estudo, o personagem contextual muda ao selecionar, revelar, gravar, conferir e concluir. Durante foco, ganhar minutos mantém a pose de pausa no resultado para não sugerir acesso liberado. Autoavaliação continua identificada como declaração pessoal, qualquer que seja o gesto.

Os estados e a galeria usam os mesmos presets em `app.js`. A seção **Liva em ação** permite experimentar e repetir os nove gestos. A [galeria independente](previews/expressions.html) também funciona offline, com clique, teclado e controle de redução de movimento. Os controles de redução no painel são sincronizados; a preferência do sistema é respeitada independentemente deles.

### Versões da marca

| Uso | Composição | Regra |
|---|---|---|
| Completa | Mão, faixa com `勉強して`, Acclivitas | Apresentação da marca; slogan opcional e secundário |
| Reduzida de marca | Silhueta e faixa, sem inscrição | Ícone do aplicativo e miniaturas de marketing |
| Personagem na interface | Mão azul, expressão e gesto, sem faixa | Cabeçalhos, avatares, estudo e feedback dentro do app |
| Monocromática | Uma tinta, faixa em negativo | Impressão, gravação e ícone temático |
| Negativa | Mão/nome claros e faixa vermelha | Fundo escuro; não simular tema escuro completo do app |
| Adaptativa Android | Fundo, primeiro plano e monocromática | Camadas separadas, sem máscara ou sombra embutida |

Os quatro caracteres são exatamente **勉強して**. Na versão completa, seus glifos foram convertidos em curvas a partir de Noto Sans JP. Não estão sujeitos a substituição por fonte ausente. O ícone e as versões pequenas de marca usam faixa sem letras. Dentro do app, Liva não usa faixa; os SVGs `liva*-small.svg` são as variantes de interface. Regra inicial de tamanho: retirar inscrição abaixo de 120 px de largura do símbolo; testar leitura em 120/160/220 px antes de fechar o mínimo definitivo. Respiro mínimo de um quarto da largura da palma ao redor da assinatura.

**Hierarquia linguística:** Acclivitas é o nome. Na apresentação, dizer “Inglês em pequenas pausas”. O japonês é um detalhe da hipótese de marca e pode gerar associação indevida a um curso de japonês. A alternativa simplificada mantém mão/faixa sem inscrição, preservando a intenção de interromper para aprender. Não substituir a hipótese completa sem testar compreensão.

Ícones: testar 24, 32, 48 e 108 px; máscaras circular, quadrada arredondada e quadrada. Camadas de 108 × 108 dp, conteúdo essencial na região central de 66 × 66 dp. O primeiro plano entregue ocupa aproximadamente 45 × 58 dp nessa região. A monocromática usa recorte negativo, sem depender de duas cores. Os SVG são matrizes; a pasta `assets/android/` oferece recursos vetoriais iniciais para integração e revisão no Android Studio.

## Fundamentos visuais

`tokens.css` é a fonte de valores usada pelo painel. No Compose, converter dimensões de espaço para dp e tamanhos de texto para sp. Não converter mecanicamente toda medida de CSS para texto fixo em dp.

| Papel | Valor | Aplicação |
|---|---|---|
| Azul principal | `#2074BA` | Ação principal, avanço, navegação |
| Vermelho institucional | `#EE1D23` | Faixa da marca, sinal de pausa; não usar como sinônimo genérico de erro |
| Branco | `#FFFFFF` | Superfícies e texto sobre azul |
| Tinta | `#182B3A` | Texto principal |
| Texto secundário | `#526778` | Legendas e explicações |
| Azul de leitura | `#195F99` | Rótulos pequenos em superfícies azuis claras |
| Linha | `#C5D1DC` | Divisão decorativa e limites de cards; controles precisam de sinal de estado adicional |
| Borda de controle | `#7B8B99` | Campos e controles interativos com limite visível mais contrastante |
| Papel | `#F4F7FA` | Fundo do painel e agrupamentos |
| Superfície azul | `#EAF3FA` | Próxima atividade, estados informativos |
| Erro | `#A61B2B` | Texto, ícone e destaque de explicação de erro |
| Superfície de erro | `#FFF0EF` | Painel de correção, sem tela inteira vermelha |
| Sucesso | `#156647` | Texto de acerto, ícones e superfície de feedback; sem faixa na mão |
| Superfície de sucesso | `#E8F4ED` | Painel de acerto |

Branco/azul principal: **4,92:1**. Branco/vermelho institucional: **4,34:1**; não atende texto comum pequeno. A inscrição é parte do logotipo, mas ainda deve ser legível. Não reutilizar a mesma combinação em instruções. O painel de cores usa preto sobre vermelho para sua legenda. Branco/erro: **7,47:1**; branco/sucesso: **6,95:1**. Medidas calculadas em sRGB, não estimadas visualmente. Estados desativados não são a única maneira de explicar uma ação indisponível.

### Tipo, forma e composição

- **Bricolage Grotesque:** marca e títulos, 600–750; personalidade concentrada em títulos curtos.
- **Source Sans 3:** textos, controles e números, 400–650; conteúdo longo com entrelinha 1,4–1,5.
- **Noto Sans JP:** apenas os caracteres da assinatura; não transformar a interface em uma estética japonesa.
- Escala Android: títulos 24–32 sp, corpo 16–18 sp, rótulos/legendas 14 sp. A prancha usa algumas legendas técnicas menores; não copiar seu tamanho para informação essencial do produto.
- Grade de 4 dp; margens 20 dp; espaços usuais 8/12/16/24/32 dp. Raio de controles 14 dp, cards 22 dp e composições grandes 32 dp.
- Controles com alvo mínimo de 48 dp. Conteúdo e altura flexíveis; evitar limitar enunciado ou explicação a número fixo de linhas.
- Ícones autorais de traço arredondado, grade de 24, com rótulo visível ou descrição semântica. Não usar somente emoji para estados essenciais.
- Padrões derivados da faixa são horizontais e segmentados; cada segmento significa atividade quando houver progresso real. Não associar cada dedo a um resultado.
- Evitar gradientes, superfícies brilhantes, sombras pesadas, confetes permanentes e cards de igual destaque para todos os indicadores.

### Componentes e movimento

Botão primário azul com branco; secundário branco com tinta azul; ações destrutivas usam texto de erro e confirmação contextual. Campos com rótulos persistentes, explicação de erro abaixo e valores que não desaparecem em falhas. Cards distinguem próxima lição, resumo e aviso por estrutura, não apenas cor. Seleção de resposta combina contorno, símbolo/estado e confirmação separada.

Feedback inclui título, resposta esperada quando pertinente, explicação e ação de continuidade. Carregamento inclui texto; falha oferece recuperação. Indicadores de saldo usam unidade de tempo; curso usa unidades/lições; revisão usa quantidade pendente. Nunca fundir os três em uma barra única.

Transições de interface: 160–240 ms. Gestos: 360–620 ms por ação, sem loop. O indicador de “não” balança somente uma vez; o joinha faz entrada breve. Redução de movimento remove animações e transições, mantendo as poses distintas, texto e símbolos. Não disparar áudio, vibração ou animação obrigatória para concluir uma etapa.

## Arquitetura da informação

**Hoje / Inglês / Baralhos / Perfil** são os quatro destinos atuais. Hoje organiza estado/saldo, próxima lição, revisões e resumos. Inglês reúne A1/A2, unidades e revisão contextual. Baralhos concentra biblioteca, importação, catálogo e edição. Perfil reúne identidade local, objetivos, preferências, histórico e privacidade.

**Controle de tempo** é uma área própria, acessível pelo dashboard e Perfil. Normal e Demonstração são modos dessa área. Preservar o enum interno existente se necessário; corrigir a nomenclatura de apresentação não exige migração dos dados.

**Amigos** é uma quinta aba somente no conceito futuro, contendo convites, solicitações e ranking. Login não integra onboarding obrigatório. Conta, preferências de aprendizagem e modos de tempo não compartilham um seletor.

No painel, o seletor externo “Versão do produto” alterna produto local e evolução futura. Clicar numa prancha futura também abre essa versão, sempre com faixa “Conceito futuro”. As exportações PNG das telas atuais usam os quatro destinos atuais.

## Telas, fluxos e contratos de comportamento

### Onboarding e monitor

Apresentação → escolha inicial A1/A2 → opção de estudar imediatamente ou configurar controle → aplicativos → explicação/consentimento → ativação manual no Android → retorno e verificação → iniciar controle explicitamente.

Exibir quatro estados diferentes: acesso desativado; autorizado mas aguardando conexão; conectado com controle pausado; ativo. Explicar por que o saldo pode não estar sendo controlado. Após reinício de processo, respeitar a retomada explícita da base atual. Ajuda sobre configurações restritas não deve alegar diagnóstico automático nem contornar proteções do sistema.

### Dashboard e trilha

Na situação normal, estado/saldo ocupam um bloco; próxima lição é a ação principal. Foco ativo coloca o horário de término em evidência. Revisões vêm em linha própria; progresso e minutos em indicadores menores. Entradas para baralhos e histórico são secundárias.

A1 e A2 têm 12 unidades cada. Cada unidade: explicação curta, quatro lições de cinco exercícios e um checkpoint de cinco. Aprovado com ao menos 4/5, liberando a próxima etapa daquele nível. Disponível, bloqueada, iniciada, concluída e em revisão têm rótulo e sinal próprio. Atividades concluídas continuam acessíveis. Conclusão não é certificação de proficiência.

### Exercícios e resultado

Múltipla escolha, lacuna, digitação, escuta, fala e flashcard compartilham cabeçalho de progresso, tarefa, área de resposta, confirmação e correção. A versão atual do painel apresenta exemplos repetidos para inspecionar esses estados; não implementa o banco de 480 exercícios do produto.

Selecionar não equivale a responder. Confirmar leva à correção. “Continuar” segue à próxima amostra; no final, “Concluir sessão” aparece somente depois da última explicação. Estado de processamento e falhas técnicas são inspecionáveis. O app real deve anunciar o feedback de forma sucinta e tornar a explicação navegável; não depender de foco visual.

Fala é reconhecimento local da frase. Microfone só após ação explícita; permitir conferir a transcrição e gravar novamente antes de confirmar. Sem nota fonética, envio remoto ou erro automático por falha técnica. Escuta depende de voz local de inglês. Oferecer digitação equivalente quando indisponível.

Flashcard: revelar verso → “Lembrei”/“Não lembrei” → feedback identificado como **resultado declarado pelo usuário**. Não chamar de resposta correta verificada. Sessões mantêm o modo que tinham ao iniciar.

### Elegibilidade, foco e retorno

| Modo | Cota | Bônus elegível | Teto |
|---|---|---|---|
| Normal | 30 ou 60 min/dia | 5 min | 6 bônus/dia |
| Demonstração | 60 s iniciais | 30 s | 6 até reiniciar a demonstração |

Elegibilidade exige saldo esgotado no início, cinco atividades utilizáveis e ao menos quatro resultados positivos. Trilha, revisão e baralhos compartilham o teto. Prática iniciada com saldo não se torna desbloqueio retroativo. Menos de cinco cards permite estudo livre, sem bônus. A interface mostra o motivo específico de não conceder tempo.

Durante foco não há consumo de saldo. Ganhar bônus não encerra o foco. Ao concluir, revalidar o contexto antes de tentar o retorno único à rede de origem. Práticas abertas manualmente nunca abrem redes. Mostrar foco, reprovação, expiração, controle pausado, teto ou indisponibilidade do aplicativo quando impedirem o retorno. Um bônus já concedido não deve desaparecer porque o aplicativo de origem está indisponível.

### Anki

Biblioteca vazia/preenchida → arquivo local ou catálogo → prévia → escolha explícita de modo → importação → estudo offline. A prévia mostra quantidade, exemplos, mídias e incompatibilidades. Downloads mostram progresso, tamanho quando conhecido, cancelamento e tentativa/recurso ao navegador. Falha não publica baralho parcial.

Resposta verificável permite configurar/editar respostas aceitas, uma por linha. Autoavaliação identifica declaração pessoal. Recursos incompatíveis recebem aviso; não executar JavaScript de cards. Reimportar preserva progresso e variantes. Não importar agenda do autor nem prometer sincronização com conta AnkiWeb. Reaproveitar os limites e validações do importador existente, sem substituí-los por validação visual.

### Conta, amigos e ranking — exclusivamente futuros

Entrar, criar e recuperar devem exibir carregamento, falhas e ausência de rede. Benefícios como levar progresso a outro aparelho são propostas futuras; não promessas do produto local. Continuar sem conta aparece antes do formulário. Recursos locais não ficam atrás de um erro de autenticação.

Convites precisam de aceitação, com recusa e estado vazio. Ranking semanal: um ponto por dia em que uma sessão de cinco atividades foi concluída; máximo sete pontos/semana. Empates recebem a mesma posição (exemplo: 1, 2, 2, 4). Esse critério mede consistência declarada de prática, não domínio de idioma. Respostas verificadas e autoavaliações aparecem como categorias diferentes, com numeradores/denominadores próprios, sem média agregada de precisão.

Participação desligada por padrão até consentimento explícito. Visibilidade de resultados é opcional; saldo e tempo em redes não são públicos. Ranking não concede bônus, aumenta teto ou premia uso de redes. Antes de lançar, definir backend, proteção de identidade e modelo de confiança: esta proposta não resolve fraude, validação remota ou segurança de contas.

## Implementação em Kotlin/Compose

Complexidade visual moderada. Criar tema próprio com papéis semânticos de `ColorScheme` e `Typography`, manter formas consistentes e agrupar os vetores em recursos. Usar componentes Material 3 existentes para scaffold, botões, campos, navegação e diálogos, com wrappers apenas onde há comportamento ou desenho próprio repetido.

Usar estado existente do monitor para acesso/conexão/pausa/ativo. Renderizar curso e elegibilidade a partir do repositório; não calcular aprovação ou bônus em um componente visual. O resultado deve distinguir avanço, tipo de resposta, elegibilidade, tempo concedido e possibilidade de retorno. Manter a tentativa única de retorno no fluxo atual, fora da ilustração/animação.

Para fala, reaproveitar reconhecimento local e revisão de transcrição. Para Anki, manter prévia, importador seguro e WebView isolada. Nenhuma API pública ou schema persistido é alterado por este pacote de design. Avatar/objetivos são propostas de apresentação local que precisam ser ligados a armazenamento se implementados; não afirmar que já existem no APK.

Evitar dependência de bibliotecas de animação. Vetores e transformações leves bastam; `animateFloatAsState` ou uma transição simples pode fazer o gesto, com alternativa estática. Na implementação Android, associar o preset ao estado da ação e disparar a transição por um identificador estável do evento, evitando reinício a cada recomposição. Não bloquear confirmação ou navegação até a animação terminar. Cores dinâmicas do sistema não devem substituir a paleta institucional; tema escuro completo exige trabalho próprio, ainda não entregue.

## Acessibilidade, validação e pesquisa com pessoas

Aplicar contraste mínimo de 4,5:1 em texto comum e 3:1 em texto grande, e contraste de 3:1 nos sinais gráficos essenciais. Bordas decorativas claras não podem ser o único sinal de controle ou seleção. Validar textos a 200%, telas de 360 dp, teclado aberto, leitura por TalkBack, ordem de foco, orientação e áreas seguras do sistema. Explicações não devem depender de toast temporário. Usar rótulos de estado e semântica de progresso com valores reais.

O painel oferece ampliação e redução de movimento, mas isso não certifica o aplicativo Android. Testes de navegador demonstram os fluxos do painel; integração de acessibilidade e controle exige aparelho real. As telas têm área rolável para manter acesso a conteúdo longo e mídia.

Pesquisa sugerida: 5–8 adultos brasileiros com experiência variada em inglês; incluir pessoas que ampliam texto e usam tecnologia assistiva. Testar tarefas, sem explicar previamente o símbolo:

1. Identificar objetivo do aplicativo em cinco segundos; verificar associação indevida ao japonês.
2. Diferenciar saldo disponível, avanço no curso e revisões pendentes.
3. Começar a estudar sem conta e sem ativar acessibilidade.
4. Explicar por que uma sessão concede ou não bônus, e por que foco pode continuar.
5. Conferir transcrição e corrigir antes de enviar; interpretar “Lembrei” como declaração.
6. Interpretar joinha no acerto e indicador no erro, sem faixas, avaliando se o gesto de erro parece amigável ou repreensivo.
7. Importar baralho com incompatibilidade e escolher o modo apropriado.
8. Entender empates, visibilidade e separação entre medidas do ranking futuro.

Critérios de aceite do design: oito telas e estados complementares acessíveis; fonte e imagem locais; referências rastreáveis; nenhuma tela futura confundida com recurso entregue; marca reconhecível sem letras minúsculas; estados compreensíveis sem cor ou movimento; regras atuais preservadas na especificação. Resultados desses testes com pessoas ainda não foram coletados.

## Fontes normativas e entregáveis

- [Contraste — W3C](https://www.w3.org/WAI/WCAG22/Understanding/contrast-minimum.html).
- [Ícones adaptativos — Android Developers](https://developer.android.com/develop/ui/compose/system/icon_design_adaptive).
- [Configurações restritas — ajuda Android](https://support.google.com/android/answer/12623953?hl=pt-BR).
- Pesquisa e autoria: [REFERENCES.md](REFERENCES.md).
- Abertura, testes e limites: [README.md](README.md).
- Valores executados: [tokens.css](tokens.css).
- Visão geral das telas: [previews/index.html](previews/index.html).
