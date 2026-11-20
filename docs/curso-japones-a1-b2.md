# Curso de japonês / 日本語 A1–B2 (prévia web)

Atualizado em 18/11/2026. Branch local de trabalho, sem envio ao GitHub, merge ou publicação.

## Resumo

| Item | Valor |
| --- | --- |
| Código / locale | `ja` / `ja-JP` |
| Nome / endônimo | Japonês / 日本語 |
| Saudação / exemplo | こんにちは！ / こんにちは。 |
| Piloto na semente | **não** (`pilot: false`) |
| Unidades | **72**: 12 A1, 12 A2, 24 B1, 24 B2 |
| Etapas | 360 (4 lições + 1 checkpoint por unidade) |
| Atividades | **1.800** (25 por unidade) |
| Cenas autorais | 360 (5 por unidade) |

Com o japonês, a prévia tem **seis cursos: 296 unidades, 1.480 etapas e 7.400 atividades**. As 5.600 atividades anteriores (EN, ES, FR, IT e DE, já incluindo as 250 legadas da semente) foram mantidas sem alteração. Não existe unidade piloto japonesa: `ja-a1-u01` é autoral e passa pela mesma validação das demais.

## Estrutura: cenas reutilizadas em cinco formatos

Cada unidade tem **cinco cenas autorais**, sendo quatro lições e o checkpoint. Cada cena é trabalhada nos cinco formatos C/L/G/T/S:

- **C (compreensão)**: pergunta de múltipla escolha com quatro alternativas plausíveis.
- **L (LISTEN)**: o áudio da própria cena basta para responder à pergunta, sem depender de texto que o aluno não ouve.
- **G (GAP)**: uma lacuna e um banco de quatro opções. A própria frase define a resposta antes de o feedback aparecer.
- **T (TEXT)**: o aluno copia um trecho literal, que a instrução em português delimita com clareza.
- **S (SPEAK)**: o aluno digita a frase a partir de um modelo. Não há gravação nem avaliação de pronúncia.

Portanto, as 1.800 atividades **não são 1.800 textos ou situações diferentes**: são 360 cenas, cada uma em cinco formatos, e cada formato tem pergunta, resposta e justificativa próprias.

IDs estáveis: `ja-a1-u01`…`ja-a1-u12`, `ja-a2-u01`…`ja-a2-u12`, `ja-b1-u01`…`ja-b1-u24`, `ja-b2-u01`…`ja-b2-u24`.

## Fonte, carregador e ordem de carga

- `design/acclivitas/content/japanese-a1-b2-data.js`: **somente dados**. Tem comentários iniciais, `window.AcclivitasAuthoringData = window.AcclivitasAuthoringData || {};` e uma atribuição de literal JSON à chave `ja`. Não contém funções, laços, importações, corpus nem placeholders, e não contém geração de frases em tempo de execução (a autoria foi assistida por IA, com revisão humana de idioma pendente). Inclui `unitCounts` 12/12/24/24, os níveis completos e os metadados `namePt`, `endonym`, `greeting`, `sample`, `pilot: false` e `note`.
- `design/acclivitas/content/japanese-a1-b2.js`: carregador. Chama `compileCourse` do compilador compartilhado `course-authoring.js`, que é determinístico e funciona offline, e depois `registerCourse` na biblioteca de cursos.
- No HTML da prévia, as tags do japonês vêm depois das do alemão e antes de `learning-courses.js`.
- Progresso, chaves de armazenamento, regra 4/5, checkpoint e sequência de unidades são os mesmos dos outros cursos ([curso-multiplas-unidades.md](curso-multiplas-unidades.md)).

Para editar, altere só o literal JSON da fonte e mantenha os IDs. Para trocar a ordem das opções, use o compilador, que ordena por ID; não embaralhe à mão.

## Escrita e progressão

- **Não se presume que o aluno já lê japonês.** Os guias e as notas iniciais do A1 apresentam hiragana e katakana com prática dentro de contexto. Quando um kanji novo e relevante aparece, a leitura em kana fica no guia ou na nota. O romaji aparece só como apoio no guia, nunca no texto de áudio, no modelo digitado ou no gabarito.
- As frases não têm espaços artificiais. Explicações, instruções e pistas são escritas em português.
- **A1**: escrita introdutória e comunicação básica (apresentações, rotina, família, casa, tempo, comida, compras, caminhos, transporte, convites, necessidades). Inclui partículas は/が/を/に/で/へ/と, contadores, です/ます, adjetivos e あります/います.
- **A2**: passado, planos, comparações, pedidos de ajuda, viagens, descrições, instruções, encontros, serviços, problemas em compras e sequências de ações (formas て/ない/た, experiência, aspecto).
- **B1**: 24 objetivos distintos, como narrativa, processos, metas, hipóteses e condições, conselhos com justificativa, opinião e contraponto, reclamação, negociação, discurso relatado, orações relativas e nuances de benefício, permissão e obrigação.
- **B2**: 24 objetivos distintos, como tese, evidência, concessão, alternativas, propostas, resenha, cartas formais, registro, dados fictícios, relatório, síntese, inferência e distinção entre fato e opinião. Passiva e causativa aparecem onde fazem sentido.
- A gramática segue categorias do japonês. As categorias portuguesas de gênero, plural e conjugação não são tratadas como regras japonesas.

### Pisos de extensão (métrica própria)

A extensão em japonês conta **caracteres nativos significativos** (Han, hiragana, katakana e números), sem dividir por espaços:

- **B1**: cada cena tem pelo menos 60 desses caracteres.
- **B2**: pelo menos 3 cenas por unidade com 120 ou mais (o ideal são 5), com conectores e desenvolvimento do argumento.

Esses números são pisos de extensão verificados por teste e pela validação externa. **Não certificam nível.** Os pisos de FR/IT/DE continuam os mesmos.

### Checkpoints B2

Os 24 checkpoints B2 cobram **inferência ou transferência**. Os distratores se ligam ao argumento do texto, e as questões evitam resposta literal trivial, absolutos absurdos, tratar associação como causa e tratar custo omitido como custo zero.

A questão de escolha de cada um dos 24 checkpoints B2 traz uma **pista própria em português** (quinta posição de `c` na cena do checkpoint), que orienta o raciocínio de inferência ou transferência em vez da pista padrão de localizar a frase literal. O teste `learning-full-courses.cjs` verifica as 24 pistas: presença e extensão mínima, uso no item compilado, ausência da pista padrão e distinção entre elas.

## Interface: IME, normalização e voz

- **IME**: um Enter dado durante a composição (`isComposing`, `keyCode` 229 ou o estado entre `compositionstart` e `compositionend`) não confirma a resposta nem aciona o Escape. Depois de `compositionend`, o Enter volta a funcionar. Isso vale para o campo de estudo e para a busca do catálogo. Os testes simulam a conversão japonesa e a composição de hangul sílaba por sílaba (ㅎ → 하 → 한). O IME físico não foi testado.
- **Normalização**: NFKC e remoção da pontuação final (`.!?。！？`). Kana, kanji, partículas e os espaços naturais do coreano continuam distintos. Chaves e formato de armazenamento não mudaram.
- **Voz**: as atividades LISTEN usam `ja-JP` e a voz que o navegador já oferece. Sem voz japonesa, a prévia mostra o texto e um aviso e **nunca** usa uma voz inglesa, portuguesa ou de outro idioma. Os testes usam vozes simuladas. Nenhuma voz foi instalada ou habilitada, nenhuma API paga é usada, e o backend local (Piper/Azure) não ganhou vozes ja/ko.

## Proveniência e limites

- Conteúdo original do Acclivitas, **escrito com assistência de IA**, com cenários e dados fictícios. `externalTextSources: []`, sem licença aberta declarada.
- Os objetivos por nível seguem referências curriculares públicas de objetivos comunicativos, **sem copiar textos**. Essa referência de objetivos não é fonte textual e não entra em `externalTextSources`.
- Uma revisão editorial automatizada, feita por IA em execução separada, leu as 72 unidades, e as correções foram aplicadas pelo líder. **Isso não equivale a revisão humana: a revisão humana de idioma está pendente.**
- Não há certificação, equivalência ou mapeamento oficial de QECR/CEFR, JLPT ou outro exame. Os níveis A1–B2 organizam a prévia.
- A fala é digitada: não há gravação nem avaliação de pronúncia ou fluência, e nenhuma síntese de voz real foi validada.
- A prévia ainda não foi validada no Safari nem em iPhone físico, e o app iOS nativo não foi implementado. Nada foi alterado no Android.

## Testes

A cobertura do japonês está nos arquivos existentes:

- `learning-full-courses.cjs`: estrutura integral, contagens 296/1.480/7.400, métrica CJK, IME japonês e composição hangul simulada (fixture no campo real de uma lição, sem curso coreano), NFKC, kana e pontuação, além de fluxos no HTML real a 320/390 px.
- `learning-catalog.cjs`: seis cursos e busca por Japonês, 日本語 e `ja`.
- `learning-audio.cjs`: controles ja/ko e interface real do japonês com voz `ja-JP` simulada, e também sem voz japonesa.

Os resultados ficam com o runner externo e o QA separado. Este documento não afirma que os testes passaram.
