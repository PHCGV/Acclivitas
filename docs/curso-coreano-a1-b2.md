# Curso de coreano / 한국어 A1–B2 (prévia web)

Atualizado em 19/11/2026. Branch/worktree local de trabalho, sem envio ao GitHub, merge ou publicação.

## Resumo

| Item | Valor |
| --- | --- |
| Código / locale | `ko` / `ko-KR` |
| Nome / endônimo | Coreano / 한국어 |
| Saudação / exemplo | 안녕하세요! / 안녕하세요. |
| Piloto na semente | **não** (`pilot: false`) |
| Unidades | **72**: 12 A1, 12 A2, 24 B1, 24 B2 |
| IDs | `ko-a1-u01..u12`, `ko-a2-u01..u12`, `ko-b1-u01..u24`, `ko-b2-u01..u24` |
| Etapas | 360 (4 lições + 1 checkpoint por unidade) |
| Atividades | **1.800** (25 por unidade) |
| Cenas autorais | 360 (5 por unidade) |

Com o coreano, a prévia tem **sete cursos: 368 unidades, 1.840 etapas e 9.200 atividades**. As 7.400 atividades anteriores (EN, ES, FR, IT, DE e JA, incluindo as 250 legadas da semente e as 1.800 do japonês) foram mantidas sem alteração. As fontes, o loader e a documentação do japonês não foram editados. Não existe unidade piloto coreana: `ko-a1-u01` é autoral e passa pela mesma validação das demais.

## Estrutura: cenas reutilizadas em cinco formatos

Cada unidade tem **cinco cenas autorais** (quatro lições + checkpoint). Cada cena é trabalhada nos cinco formatos C/L/G/T/S, então as 1.800 atividades vêm de **360 cenas reutilizadas em cinco formatos, não de 1.800 cenários independentes**.

- **C (compreensão)**: múltipla escolha com quatro alternativas plausíveis e uma correta sustentada pelo texto.
- **L (LISTEN)**: o áudio da própria cena basta para responder à pergunta.
- **G (GAP)**: uma lacuna, quatro opções, e a frase antes do feedback já fixa a resposta.
- **T (TEXT)**: extração literal de um trecho delimitado da própria cena.
- **S (SPEAK)**: fala **digitada** (≤ 400 caracteres) comparada a um modelo. Não grava áudio e não avalia pronúncia.

Cada formato tem pergunta, resposta e justificativa próprias. Explicações, instruções, justificativas e pistas ficam em português. Frases, diálogos e modelos ficam em hangul.

## Arquivos

- `design/acclivitas/content/korean-a1-b2-data.js`: só dados. Comentários iniciais, `window.AcclivitasAuthoringData = window.AcclivitasAuthoringData || {};` e uma atribuição JSON literal à chave `ko`. Sem funções, loops, importações ou geração por template.
- `design/acclivitas/content/korean-a1-b2.js`: loader com `compileCourse`/`registerCourse`, seguindo o mesmo padrão do japonês.
- `design/acclivitas/previews/welcome-motion-prototype.html`: as tags de dados e do loader coreano vêm **depois das do japonês e antes de `learning-courses.js`**.
- Testes ajustados: `design/acclivitas/tests/learning-full-courses.cjs`, `learning-catalog.cjs` e `learning-audio.cjs`.

O compilador comum (puro, offline e determinístico) não foi alterado para o coreano. Estado congelado da fonte KO: SHA-256 `74e4030fcc6ae5921cb18a385f74ceaa60f24a3927526396c9bc253d9f8b4c4e`.

## Escrita e progressão

- **A1**: introdução real ao hangul, sem supor que o aluno já conheça o alfabeto. Cobre os blocos consoante-vogal e consoante final, vogais e consoantes básicas e compostas e a leitura de 받침, sempre com notas em contexto. A romanização aparece só como apoio pontual em guia ou nota, nunca nos áudios, gabaritos ou modelos. Temas: cumprimentos e apresentações, 이에요/예요, 은/는 e 이/가, 을/를, 에/에서, 있어요/없어요, rotina em 해요체, horas, contadores, casa, transporte e convites. As notas explicam quando se usa o número nativo e quando se usa o sino-coreano, sem generalizar.
- **A2**: passado com 았/었어요, negação com 안/못, planos com (으)ㄹ 거예요, experiências com 아/어 보다, pedidos com 아/어 주세요 e (으)세요, ligações com 고, 아/어서 e 지만, comparação com 보다/더, além de causa, intenção, obrigação e permissão em contexto. As notas tratam de 받침 e contrações.
- **B1**: 24 objetivos distintos, entre eles narrativa, relativas (으)ㄴ/는/(으)ㄹ, citação indireta, razões e hipóteses, proposta e negociação, relato de informação, registro, restrições e projeto. Cada cena tem **15+ palavras** com espaçamento natural.
- **B2**: 24 objetivos distintos, entre eles tese, evidência, objeção, concessão, síntese, dados fictícios, gêneros formais e troca de registro, grau de certeza, condições, perspectivas e pressupostos. Cada unidade tem **pelo menos 3 cenas com 30+ palavras** (o ideal são 5). Os **24 checkpoints B2** exigem inferência ou transferência, têm distratores ligados ao argumento e uma pista própria em `c[4]` (20+ caracteres).

Os guias não tratam uma forma gramatical como equivalente universal de outra nem transformam todos os usos de 은/는/이/가 em regra rígida. Cenários e dados são fictícios. Não há aconselhamento médico, jurídico ou financeiro nem regras culturais universais.

## Entrada de texto, IME e normalização

- A correção usa a normalização existente (NFKC e remoção da pontuação final). Hangul composto (NFC) e decomposto em jamo (NFD) canônicos chegam à mesma sílaba. **Espaços e partículas continuam significativos**: a correção não apaga o espaçamento coreano e não aceita sílaba ou partícula errada.
- Enter e Escape durante a composição IME (`isComposing`, keyCode 229 e estado de `compositionstart`/`compositionend`) não confirmam nem cancelam. O Enter seguinte funciona. As chaves e o formato do armazenamento não mudaram.
- Na busca do catálogo, quando o valor provisório vira o valor final em `compositionend`, sem novo `input`, a consulta final é aplicada e o foco se mantém. Essa cobertura existe para japonês e coreano.
- Toda a cobertura de IME é **simulação de eventos** nos testes. **Nenhum IME físico foi validado.**

## Áudio

- O áudio usa somente uma voz compatível com `ko-KR`. Sem voz compatível, a tela mostra o texto e um aviso, **nunca** uma voz inglesa ou portuguesa.
- As vozes dos testes são **simuladas**. Não houve síntese real validada, instalação de voz, API paga nem expansão do backend Piper/Azure para coreano.

## Proveniência, autoria e revisão

- Material original do Acclivitas, criado com assistência de IA. `externalTextSources: []`. Não há licença aberta nem certificação ou mapeamento oficial QECR/TOPIK. Os níveis A1–B2 servem só como referência curricular de objetivos, sem textos copiados, e isso é diferente de `externalTextSources`.
- **Autoria mista e real**:
  - 48 unidades A1/A2/B1: Claude Opus (high).
  - B2 u01–u15: Codex Sol 6.2 (high), por falta de cota do Claude.
  - B2 u16–u24: Claude Opus (high), depois da retomada.
- **Revisão editorial por IA**, em execução separada do Codex Sol 6.2 (high). Cobriu os 72 guias, as 360 cenas, todos os campos das 1.800 atividades e os 24 checkpoints. O líder aplicou, com backup, **559 caminhos corrigidos + 6 traduções de metainstruções para o português**.
- A independência vale **por execução**. Ela é **menor por provedor** nos trechos em que o Codex escreveu o conteúdo e nos ajustes feitos pelo líder.
- **Revisão humana de idioma pendente.** Também não foram validados IME físico, voz real e Safari/iPhone.

## Validação

A validação estrutural dos dados já passou na verificação do líder. Este documento não registra resultados da suíte de testes nem do QA final: o runner externo (`qa-task.cjs ko validate` + `sources 0..6`) e o QA separado vêm depois, e o aceite é decisão do líder.
