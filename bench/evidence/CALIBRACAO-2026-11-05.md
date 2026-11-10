# Calibração da bancada — 05/11/2026

## Mudanças entregues

Critério confirmado pelo usuário: uma contração ou frase mais curta que preserve o sentido deve ser aceita quando o objetivo não exigir uma forma específica; sugestões de escrita podem acompanhar a aceitação. A bancada exibe a rubrica, identifica quatro pareceres a conferir e mantém o histórico. Nenhum desses pareceres foi reclassificado pelo desenvolvimento.

Adicionadas seleção de instrução, especificação completa congelada por rodada, geração JSON guiada por esquema na candidata, hash do worker, auditoria da entrada renderizada pelo runtime, comparação pareada transacional e filtros de divergências/melhoras/regressões. As exportações CSV/JSON/HTML preservam configurações e denominadores. Há um recorte secundário sem os critérios sinalizados, explicitamente identificado.

## Auditoria técnica

A reprodução real do AC-003 confirmou que o LiteRT-LM incorporou as instruções ao turno inicial do usuário e transmitiu a resposta com negação corretamente, junto à referência sem negação. O Gemma original ainda a classificou como equivalente. Não foi encontrado campo ausente nem vazamento de parecer humano na entrada auditada.

As novas rodadas guardam `job.json` com apenas ID, versão, objetivo, referência, variantes e resposta por caso. `inputs.jsonl` contém o texto efetivamente renderizado e seu hash. Na rodada completa, foram conferidos **100 registros de entrada**, com hashes válidos e campos pedagógicos permitidos. Os arquivos completos ficam no armazenamento local da bancada; o índice técnico está em `calibracao-2026-11-05.json`.

## Tentativas preservadas

| Configuração | Casos | Resultado técnico |
|---|---:|---|
| teacher-v4, mensagem única, geração livre | 10 | 10 saídas com Markdown, recusadas pelo parser |
| teacher-v5, exemplos em turnos | 3 | 3 JSON válidos; dois aceites divergentes do humano |
| teacher-v6, primeira integração do esquema | 3 | Configuração do provedor nativo incompleta; 3 falhas técnicas |
| teacher-v6, provedor LL Guidance explícito | 3 | 3 JSON válidos; uma rejeição divergente do humano |
| teacher-v6, configuração validada, lote completo | 100 | 96 JSON válidos; 4 saídas incompletas, recusadas |

A configuração incompleta do provedor foi um defeito da integração: faltava selecionar LL Guidance ao solicitar `response_format`. A causa foi localizada no contrato do SDK, corrigida e coberta por teste. As duas especificações v6 têm hashes distintos e estão congeladas nos manifestos de suas rodadas; o código atual seleciona a configuração corrigida. Nenhuma tentativa anterior foi sobrescrita ou convertida em sucesso.

O modo guiado restringe a geração durante a execução; não faz reparo posterior. Quatro saídas do lote terminaram incompletas, repetindo espaços após uma explicação, com limite de saída de 256 tokens. O parser continuou recusando essas saídas. Não houve aumento oculto do limite, repetição automática ou aproveitamento de fragmentos como avaliação linguística.

## Rodadas e comparação

- Original: `541ea916fc2c494e8a9bacf51f865d7f`, teacher-v3.
- Candidata completa: `afeb6076a7e84eecbfcf403547a48601`, teacher-v6.
- Relatório individual da candidata: `76367286e1444ccd9bb844c8e6a83de4`.
- Comparação pareada: `54d05ae871f14d55bc524c96daacb4b2`.
- Snapshots de origem: identificados no campo `source_reports` da comparação.

Ambas as rodadas avaliaram os mesmos 100 candidatos, sem alteração de versões. Há 62 casos revisados e 38 pendentes. A comparação usa **53 casos** com parecer humano compatível e resultado válido em ambas as configurações. Cinco casos revisados falharam no formato na original e quatro na candidata; esses conjuntos não se sobrepõem, e ficam fora da concordância pareada. Falhas continuam contadas nos relatórios técnicos.

| Métrica no mesmo recorte de 53 casos | Original | Candidata |
|---|---:|---:|
| Concordância exata com o humano | 30/53 — 56,6% | 35/53 — 66,0% |
| Aceites de casos humanos não equivalentes | 19/36 | 1/36 |
| Rejeições explícitas de casos humanos equivalentes | 2/17 | 12/17 |

Dezesseis casos passaram a concordar e onze deixaram de concordar. Portanto, há redução de aceites indevidos acompanhada de aumento expressivo de rejeições indevidas. **A candidata não está aprovada para decidir notas ou tempo no aplicativo.** Alguns casos rejeitados envolvem contrações/paráfrases válidas, contrariando a política desejada apesar de ela estar explícita na instrução.

No recorte secundário sem as quatro pendências editoriais, são 49 casos: concordância de 61,2% para 69,4%; aceites de 17 para 1 e rejeições de 0 para 11. As pendências foram sinalizadas antes da comparação e continuam disponíveis no resultado principal. Não houve seleção silenciosa de um recorte favorável.

No relatório individual da candidata, 58 casos possuem revisão e saída válida, com 37/58 concordâncias (63,8%), dois aceites e 14 rejeições divergentes. Esse denominador é diferente do pareado: não comparar esse percentual diretamente com o percentual individual da original.

Ainda não há avaliações humanas das explicações. A validade do JSON não avalia coerência, precisão ou qualidade do português. A inspeção técnica encontrou explicações inadequadas; não foram preenchidas notas humanas automaticamente.

## Desempenho deste computador

Mesmo Gemma 3 1B quantizado, LiteRT-LM 0.19.0, CPU com quatro threads e máximo de 256 tokens. Mediana/p95 entre saídas válidas: original **1,717/1,943 s** (n=94); candidata **3,683/4,092 s** (n=96). O pico RSS observado no processo da candidata foi **1.379,9 MiB**; carregamento medido de **0,263 s**, com cache já existente. Esses números não preveem desempenho Android.

Instrução, exemplos e modo de geração mudaram entre configurações. A comparação é exploratória e não isola causalmente cada mudança. Este conjunto foi usado para desenvolvimento; não é teste reservado nem prova de generalização. Não foi estabelecido um limiar prévio de liberação pedagógica para esta calibração.

## Verificação e preservação

**41 testes Python passaram**, sem ignorados; JUnit em `tests-calibracao.xml`. O aviso de depreciação do cliente HTTP de testes permanece sem falha. JavaScript validado por `node --check`; módulos Python compilados. As regras Kotlin e dependências Android permaneceram inalteradas.

Os testes incluem congelamento da configuração e da entrada do worker, seleção de versão, provedor de geração guiada, pendências editoriais ligadas à revisão/versão, comparação de entradas compatíveis, mesmo retrato humano nas duas rodadas, relatórios imutáveis, exportações sem revelar candidatos pendentes, persistência e falhas técnicas.

Comparação direta do banco com o backup anterior à calibração confirmou preservação exata das **63 linhas de revisão** e das **100 versões de casos**. As 63 linhas correspondem a 62 casos revisados, pois um deles já tinha histórico. Novos dados são rodadas, resultados e relatórios.

A interface foi conferida em cópia SQLite isolada: filtro com quatro critérios, salvamento assistido retirando a pendência sem apagar o primeiro registro, seleção de rodadas, geração da comparação e filtro de casos que deixaram de concordar. O console não apresentou erros ou avisos. As revisões sintéticas ficaram exclusivamente na cópia de teste. O servidor principal foi reiniciado após concluir o lote, preservando os resultados.

Exportações completas com os pareceres humanos ficam em `.tooling/llm-bench/exports/calibracao-2026-11-05/`, além de estarem disponíveis na interface. O arquivo técnico público desta pasta conserva agregados, configuração e hashes de entrada; não divulga predições dos casos ainda sem revisão.

## Próxima decisão

Concluir os 38 pareceres e conferir os quatro critérios sinalizados. Avaliar as explicações e investigar os onze casos que regrediram. A forte tendência a rejeitar respostas válidas impede tratar a melhora agregada como suficiente. Esses resultados devem orientar a preparação de exemplos e a escolha de outro experimento, antes de treinamento ou integração ao Android. Os pesos não foram modificados.
