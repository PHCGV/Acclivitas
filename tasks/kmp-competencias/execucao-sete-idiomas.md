# Execução do primeiro lote · sete percursos completos

02/12/2026 · **execução técnica autorizada em fatias; lote ainda não concluído**. Este documento detalha a ordem operacional do [plano P00–P27](plan.md), sem criar um segundo backlog concorrente. [Decisões do usuário](decisoes-grill.md) · [Experiência e livros](ux-e-livros.md) · [Checklist](todo.md).

## Execução autorizada após a auditoria UX · 02/12/2026

O parecer está concluído e a revisão identificou ajustes incorporados em [ajustes UX](ajustes-ux.md), com os 21 achados rastreados e a [matriz candidata P01](matriz-piloto.md). O usuário autorizou seguir ao desenvolvimento após esta conferência. Implementação técnica em fatias iniciada; nenhum incremento completo pode ser marcado somente pela existência do módulo-base. As decisões confirmadas permanecem.

## Estado técnico atual · 02/12/2026

As sete fontes candidatas estão na rota HTML. Sequências principais, alternativas, revisões públicas, sínteses e práticas opcionais têm evidências no host. UX revisou as sessões, a retomada e a exportação nos recortes observados e liberou o porte. O relógio local informa intervalos com cobertura intermediária desconhecida. Revisão linguística e humana, porte e qualificação nativos seguem em andamento. O [checklist](todo.md) e o [parecer UX](/home/city/OpenBot/Shared/Acclivitas/repasses/ux/2026-12-02-revisao-sessoes-intervalos-relatorio/REPASSE.md) detalham os recortes.

## Primeiro resultado utilizável

Em cada um dos sete idiomas, uma pessoa iniciante de 13 anos ou mais que lê português consegue aprender o objetivo, praticar com apoio, pedir ajuda voluntariamente, escrever uma resposta curta apropriada, aplicar a habilidade em outra situação e retomar uma revisão posterior. A equipe demonstra primeiro no HTML e integra depois no KMP/Android. iOS mantém verificação própria. Pesquisa formativa de clareza/descoberta ocorre no HTML; aplicação e retorno principal em sete dias ocorrem no Android após integração estável, conforme Q10.

“Completo” descreve esse percurso, não todo o A1 nem certificação linguística. JA/KO incluem preparação de escrita e seus pré-requisitos dentro de uma unidade delimitada. Os recursos de escuta/fala atuais são preservados; ampliação e medição dessas modalidades ficam para depois. Nenhuma unidade entra no lote tecnicamente fechado antes de satisfazer o mesmo contrato de apoio, evidência e retomada.

## Matriz de autoria inicial

Cada unidade cobre TODOS os seus objetivos; a matriz os decompõe em competências avaliáveis, sem encerrar a unidade com um único acerto ou uma única subcompetência. Os vínculos abaixo são candidatos técnicos conferidos nas fontes existentes, não conteúdo novo aprovado por revisores humanos. P01/P04 precisam fechar objetivo, requisitos e rubrica de cada idioma antes da integração correspondente.

| Idioma | Âncora existente | Objetivo candidato do percurso | Trabalho adicional |
| --- | --- | --- | --- |
| EN | `en-a1-01`; `en-greeting` reaproveitável | Cumprimentar e apresentar nome e papel em contatos simples | Completar todos os objetivos, escrita curta e retorno; `en-a1-11`/`en-meeting` permanecem controle e aprofundamento, sem exigir alcançar a unidade 11. |
| ES | `es-a1-01` em `previews/tres-direcoes/data.js` | Cumprimentar, dizer o nome e reconhecer quem se apresenta | Autorar prática por habilidade e metadados; não há recorte ES em `teaching-pilot.js` atual. |
| FR | `fr-a1-p01` em `content/pilot-a1-fr-it.js` | Cumprimentar, apresentar-se, perguntar nome/origem, informar dados simples e fazer pedidos corteses | Criar recorte e rubrica próprios; não traduzir automaticamente o EN. |
| IT | `it-a1-p01`; habilidade `it-farewell` | Cumprimentar, apresentar-se, perguntar nome/origem, informar dados simples e fazer pedidos corteses | Reaproveitar despedida como parte da unidade; criar práticas e rubricas para os demais objetivos, escrita e retorno. |
| DE | `de-a1-u01` em `content/german-a1-b2-data.js` | Cumprimentar por horário, apresentar-se, perguntar nome e distinguir du/Sie | Criar recorte próprio, sentidos e equivalências revisados. |
| JA | `ja-a1-u01` + fundamentos pertinentes | Cumprimentar por horário, apresentar-se com nome + です, reconhecer expressões iniciais e despedir-se | Matriz de todos os objetivos e requisitos de kana; `ja-long-vowel` é recurso pertinente quando exigido, não substituto da unidade comunicativa. |
| KO | `ko-a1-u01` + fundamentos pertinentes | Montar blocos Hangul, cumprimentar, apresentar-se e distinguir despedidas de quem fica/sai | Matriz de todos os objetivos, composição Hangul/jamo; `ko-ieung` é subcompetência, não aprovação automática da unidade. |

O EN `en-meeting` permanece como recurso de controle técnico e aprofundamento, fora da contagem das sete unidades iniciais. As duas habilidades EN e as três IT/JA/KO atuais são cinco recortes, não cinco unidades completas nem cobertura dos sete idiomas. Em JA/KO, letras ou blocos completados demonstram o objetivo escrito delimitado; não equivalem a produção comunicativa livre ou compreensão auditiva.

## Contrato mínimo por percurso

- Objetivo observável e modalidade; ensino dos pré-requisitos, vocabulário e operação antes da cobrança.
- Prática guiada, recuperação com menos apoio, aplicação em família/contexto diferente e forma posterior de retenção. As formas de pesquisa permanecem fora do catálogo de prática e do acesso dos simuladores.
- Glossário contextual revisável e pista editorial em níveis. Ausência de tradução ou de rubrica deve ser explícita.
- Ajuda com motivo opcional, resposta preservada, sem punição própria e sem inferência por tempo parado.
- Resposta curta com critério limitado verificável; fora do alcance da avaliação, identificar prática/reflexão ou revisão humana. Não habilitar corretor sem aprovação para completar artificialmente o contrato.
- Evidência por modalidade, assistência, família e versão; relatório de oportunidade, omissão, falha técnica e retorno ausente.
- Versão de conteúdo/snapshot e migração compatíveis com legado; contratos atuais de aprovação, foco, saldo e bônus permanecem intactos.

## Ordem das rodadas e repasses

Cada linha é dividida nos subpassos indicados; não autoriza uma alteração maciça. Antes de editar, confirmar no controle de escrita o único escritor, arquivos concretos e teste focal. Se exceder cerca de cinco arquivos de implementação, subdividir novamente.

| Ordem | Incrementos do plano | Entrega de uma rodada | Responsável proposto | Aceite e dependência |
| --- | --- | --- | --- | --- |
| 1 | P00; preparação P01 | Baseline atual e calibração do instrumento; inventário de autoria dos sete percursos | Features lê/testa laboratório; coordenador integra | Controles distinguem limite do instrumento e ensino; nenhum resultado de simulação vira evidência humana. |
| 2 | P01a–g | Uma matriz objetivo → requisitos → ensino → prática → aplicação → retorno por idioma | Coordenador com propostas de Features; revisão humana por idioma pendente | Rubrica candidata rastreável e partições separadas; revisão editorial é gate humano próprio. |
| 3 | P02 e P03, sequenciais | Metadados/versionamento e validador de dependências | Coordenador integra modelos/exportador; Features propõe fixtures | IDs inválidos, ciclos, modalidades e mistura de partições rejeitados. Usa matriz candidata, sem alegar aprovação humana. |
| 4 | P04a–g, sete rodadas | Autoria do ciclo completo de cada idioma na fonte correta | Features pode escrever uma fonte liberada; coordenador exporta e integra | Cada recorte tem os seis momentos e critérios; editar fonte, não apenas derivados. Depende do contrato 3. |
| 5 | P05a; P07a | Journal de exposição/apoio/oportunidade com identidade e idempotência; contrato mínimo P24 antecipado, em subrodadas de migração e repositório | Coordenador integra esquema e transações | Legado, duplicidade e apoio antes/depois do envio cobertos. Depende de 3, usa conteúdo candidato de 4. |
| 6 | P08a e P09a | Fluxo HTML: pedido claro, ajuda progressiva e relato opcional | Features em módulo isolado; coordenador integra `app.js`/CSS | Sem perder texto/foco; ajuda sem motivo; restrições de avaliação preservadas; claro/escuro/200%/teclado. P09 não fica para depois do primeiro marco. |
| 7 | P11a e P12a | Prévia HTML de resposta curta e feedback com rubrica, um idioma de cada vez | Features propõe conteúdo/fixtures; coordenador integra | Equivalências válidas e contrastes errados; fora da rubrica não recebe erro automático. Depende de 4 e 6. |
| 7b | P26-HTML; P25-UX | Estabilidade e sessões formativas de clareza/descoberta no HTML, com conteúdo revisado | Coordenador prepara; participantes/revisores a confirmar | Não depende de Android ou eficácia; corrigir o fluxo antes do porte. Medida principal de retenção fica no Android. |
| 8 | P06 e P10 | Pré-requisitos e projeção de evidência, em duas rodadas | Coordenador integra política comum; Features testa casos | Sem bloqueio retroativo; ajuda/repetição não vira independência; modalidade efetiva preservada. Depende de 3 e 5. |
| 9 | P11b, subrodadas | Persistência do rascunho/formato/snapshot e modelo de resposta curta KMP | Coordenador integra migração/repositório | Encerramento e retomada com Unicode; CHOICE antigo legível; snapshot antigo não é reescrito. Depende de 5 e 8. |
| 10 | P08b; P09b | Interface KMP de apoio/relato e integração dos sete percursos, por módulo e idioma | Features em componentes liberados; coordenador integra compartilhados | Mesmo contrato demonstrado no HTML; dados locais, resposta/foco preservados. Migração de relato, se necessária, precede sua habilitação. Depende de 6 e 9. |
| 11 | P12b | Resposta curta no repositório KMP com avaliação autorizada por idioma | Coordenador integra pipeline; Features propõe casos positivos/negativos | Mesma rubrica do HTML, sem exceção superficial por palavra; preserva negação, pessoa, dia e intenção. Depende de 7 e 9. |
| 12 | P15 mínimo; P24 mínimo | Revisão acessível após sete dias e relatório/exportação local, em rodadas separadas | Coordenador integra agenda/evidência; Features testa relógio/contagens | Mantém 1/3/7 como base; janelas explícitas, sem agendar rotina OpenBot. Exportação voluntária com prévia; sem envio. Depende de 8, 10 e 11. |
| 13 | P26a | Estabilidade do HTML e qualificação técnica Android do lote de sete | Coordenador; Features revisa testes/contratos | Todos os sete percursos Android passam; APKs identificados, migração/retomada/offline e limites físicos documentados. Depende de 10–12. |
| 14 | P25a; gates editoriais | Aplicação imediata e retorno principal em sete dias no Android estável | Pesquisa preparada pela equipe; alunos/revisores a confirmar | Revisão humana do material, participação adequada por idade e resultados por idioma/grupo. Depende de Android estável em 13 e dos gates humanos/editoriais; não depende de iOS. Sessões formativas HTML foram antecipadas em 7b. |
| 15 | Correções dos P afetados | Corrigir achados, repetir aceites atingidos e fechar lote | Um escritor por rodada; coordenador faz revisão final | Problema observado tem correção ou limite explícito; evidências vinculadas à versão. Lote técnico, editorial e humano têm estados distintos. |

O trabalho de autoria, contratos e protótipo com status candidato pode avançar enquanto a revisão humana é preparada. Coleta com alunos e uso como conteúdo aprovado exigem seus gates editoriais. Uma falha do simulador em P00 exige corrigir ou restringir o instrumento; não congela desenvolvimento isolado que possa ser validado por testes adequados.

## Dependências sem ciclo

```mermaid
flowchart TD
    A[P00 e matriz candidata P01] --> B[P02 e P03]
    B --> C[P04 em sete subfatias]
    B --> D[P05 e P07 dados]
    C --> E[P08a e P09a HTML]
    E --> F[P11a e P12a HTML]
    F --> U[P26 HTML e pesquisa formativa de clareza]
    D --> G[P06 e P10]
    G --> H[P11b rascunho e formato KMP]
    U --> I[P08b P09b P12b KMP]
    H --> I
    I --> J[P15 e P24 mínimos]
    J --> K[P26 Android e acesso para pesquisa]
    L[Revisão humana P01 por idioma] --> M[P25 Android e retorno sete dias]
    L --> U
    K --> M
    M --> N[Correções e fechamento do piloto]
    N --> O[Adaptação ampliada e expansão]
```

P24a define eventos e denominadores já em P02/P05 e no primeiro HTML integrado; não depende de P15/P16 nem do recomendador P14. O relatório inicial usa esses eventos e a evidência P10; revisão entra na análise quando implementada. P24b amplia painéis/exportação integrada. P15 mínimo reaproveita a base de revisão atual; adaptação completa depende de P14/P15 completos. P26-HTML antecede pesquisa formativa no HTML; P26-Android antecede a medida principal Android; P26b amplia a qualificação física/Apple, por plataforma. A qualificação de segurança e acesso necessária à coleta Android deve estar concluída antes dela, mesmo se o restante de P26b continuar aberto. P25 não bloqueia nenhuma estabilidade de superfície. O fechamento geral continua exigindo as qualificações da superfície efetivamente entregue.

## Rodadas posteriores

Após verificar o lote: P13 produção aberta com avaliação identificada; P14 recomendação explicável; P15 completo revisão adaptada; P16 perfil; P17–P19 aprofundamentos IT/JA/KO; P20–P22 expansão de escuta/fala/fluência; P23 objetivos pessoais opcionais; P24 completo análises; P25b retorno secundário em 30 dias e eventual comparação confirmatória dimensionada; P26b Apple/físico conforme ambiente; P27 expansão do A1 dos sete idiomas e depois planos próprios A2–B2.

ES/FR/DE entram no lote inicial, não só em P27. Não aguardar fala/escuta para verificar compreensão escrita e escrita curta; não chamar os resultados iniciais de competência oral.

## Casos obrigatórios de aceite

| Caso | Resultado esperado |
| --- | --- |
| Aluno não entende a pergunta | Obtém esclarecimento sem gabarito, continua com a resposta preservada. |
| Seleção lexical no campo versus estímulo | Não traduz resposta do aluno nem fragmento inadequado; contexto/idioma/versão corretos. |
| Fecha ajuda sem informar motivo | Continua normalmente; nenhum motivo inventado ou penalidade própria. |
| Consulta apoio e envia quase ao mesmo tempo | Estado transacional determina assistência; nenhum envio duplicado ou bônus duplicado. |
| Vê solução e tenta novamente | Mantém tentativa inicial e exposição; nova tarefa pode verificar aplicação, a mesma não vira inédita. |
| Resposta válida fora da rubrica | Limite identificado; encaminhamento para prática/revisão, sem promoção ou reprovação indevidas. |
| Alterna idioma/perfil ou retoma snapshot antigo | Identidade, histórico e rascunho corretos; não mistura idiomas nem reinterpreta legado como nova evidência. |
| Offline, falha e encerramento do processo | Caminho de retomada documentado; falha técnica separada de aprendizagem. |
| Retorno em sete dias sem comparecimento | Ausência permanece na análise de perdas; não vira erro nem some do total de convidados. |
| Retorno com estudo intermediário | Exposição intermediária registrada; análise não chama o resultado de retenção sem prática. |

## Medidas e critérios de avanço

Resultado principal: aplicação inédita correta e verificada sem apoio específico antes do envio, com denominador de todas as tarefas novas elegíveis oferecidas e aferíveis, incluindo assistidas e omissões. Retenção em sete dias usa formas diferentes e apropriadas; convidados, retornantes e ausentes aparecem separadamente. Mostrar sempre contagens, idioma, modalidade e grupo etário; detalhes em [validação](validacao.md).

Não fixar uma porcentagem de melhora sem baseline humano e desenho de estudo. Primeiro gate técnico: nenhum defeito conhecido que impeça entender o pedido, acessar apoio, preservar resposta ou reconciliar evidência no lote. Primeiro gate humano: problemas e resultados observados analisados por idioma/grupo, sem promover poucas entrevistas a comprovação causal. Uma comparação de eficácia exige estimativa amostral e diferença relevante predefinidas.

Revisores, participantes e aparelhos não estão confirmados; esses prazos dependem de disponibilidade real. Tamanho de fatia não é estimativa de calendário. Nenhuma contratação, publicação, instalação em aparelho, comunicação externa ou envio de relatos fica autorizado por este documento.

## Repasses verificáveis

Ao abrir cada rodada: objetivo, P/subfatia, arquivos concretos, baseline, escritor e teste focal. Ao fechar: arquivos/hashes, comando/resultado, fonte editorial, cenários observados, limitações e próximo passo. Features escreve apenas no escopo liberado e entrega repasse; coordenador integra esquema, fontes compartilhadas, exportador e revisão final. Revisão de código feita pela própria pessoa deve ser identificada como autorrevisão.

## Correções técnicas incorporadas de Features

[Repasse técnico de 02/12](</home/city/OpenBot/Shared/Acclivitas/repasses/features/2026-12-02-grill-planejamento/REPASSE.md>), conferido pelo coordenador nos símbolos centrais:

- O painel HTML revela explicação sem callback de registro equivalente ao lexical. P08a deve instrumentar painel, menu, Liva e deslize ANTES da revelação; tradução sozinha não cobre assistência.
- Ensino e feedback podem antecipar a solução de outra variante. P05 registra a exposição com família e versão; variante de índice novo não basta para declarar novidade. Conteúdo visto em ensino/feedback também conta.
- `learning_help` deduplica por tipo/tempo/identidade lexical; sequência de níveis requer novo contrato de evento idempotente, preservando o journal antigo.
- `SkillVariant`/`answer()` e persistência da prática são de escolha; escrita exige formato, rascunho e origem de julgamento em dados, não apenas novo campo visual.
- `skillId` atual do exportador usa a primeira habilidade da unidade. P02/P03 devem distinguir alvos avaliados, conhecimentos usados e apresentados, inclusive quando uma tarefa envolve mais de um.
- Hash de snapshot usa bytes salvos: adicionar defaults não autoriza reserializar e mudar a identidade histórica. Preservar JSON/hash bruto e testar legado.

No HTML, propor um módulo isolado de evidência e uma porta de armazenamento local versionada, ligada ao fluxo existente. Recuperar rascunho e máximo de apoio ao recarregar; falha de armazenamento tem estado explícito. Dados demonstrativos do navegador nunca são importados como histórico real no Room. O protótipo não é usado para a medida principal de retenção.
