# Relatório dos testes do Acclivitas · Gemma, Random Forest e XGBoost

Data de consolidação: 12/11/2026. A correção híbrida segue desativada no Android. O teste reservado da campanha multilíngue permanece fechado.

## Diagnóstico de três classes no FLORES+

Os métodos foram comparados nos mesmos 18 casos (9 em inglês e 9 em espanhol), com pareceres propostos. São três famílias de frases alinhadas entre os dois idiomas. Cada família tem exemplos de equivalência, omissão e mudança de sentido. O FLORES+ foi usado exclusivamente na avaliação. O ajuste aproveitou 36 dos 95 casos de desenvolvimento revisados, todos em inglês, com 11 equivalentes, 2 parciais e 23 diferentes. Os outros 59 produziram JSON inválido. Os dois classificadores receberam as mesmas características textuais e os mesmos pareceres do Gemma. A política híbrida exigiu concordância na classe.

| Método | Acertos | Aceites indevidos | Abstenções | JSON inválido |
|---|---:|---:|---:|---:|
| Gemma | 1/18 | 8/12 | 0 | 9 |
| Gemma + Random Forest | 0/18 | 3/12 | 6 | 9 |
| Gemma + XGBoost | 0/18 | 2/12 | 7 | 9 |

O Gemma classificou os nove JSONs válidos como equivalentes. O XGBoost vetou dois aceites indevidos de casos parciais que a floresta liberou (AC-951 e AC-960) e aceitou um caso diferente que a floresta vetou (AC-958). As falhas técnicas e as abstenções permaneceram no denominador dos acertos. A coorte pequena e os pareceres propostos limitam a comparação à exploração. [Relatório Random Forest](../.tooling/hf-rf/diagnostic-v1/report.json) · [Relatório XGBoost](../.tooling/hf-rf/xgboost-matched-v1/report.json) · [Previsões pareadas](../.tooling/hf-rf/xgboost-matched-v1/predictions.csv)

## Comparação de prompts em 12 casos de inglês

| Prompt | JSON válido | Parecer correto | Recall de parcial |
|---|---:|---:|---:|
| Multilíngue inicial | 6/12 | 2/12 | 0/4 |
| Com exemplos | 11/12 | 5/12 | 0/4 |

O teste usou quatro casos revisados por classe, todos do conjunto de desenvolvimento. Os cinco acertos do prompt com exemplos foram quatro casos diferentes e um equivalente. A geração ficou mais estável, mas ainda houve confusão entre omissão e contradição. A geração restrita ao rótulo ainda é uma proposta. [Comparação por caso](../.tooling/hf-rf/prompt-examples-smoke-v2/comparison.json)

## Rodadas anteriores de decisão binária

Estas rodadas mediram equivalência contra rejeição. Na coorte do Acclivitas, parcial e diferente foram agrupados como não equivalentes e as divisões respeitaram famílias. No PAWS-X, o rótulo é de paráfrase, sem objetivo pedagógico específico.

| Método | Acclivitas, acertos / 73 | Acclivitas, aceites indevidos / 50 | PAWS-X espanhol, acertos / 24 |
|---|---:|---:|---:|
| Gemma | 47 | 4 | 9 |
| Random Forest | 59 | 2 | 15 |
| Gemma + Random Forest | 59 | 0 | 16 |
| XGBoost | 48 | 7 | 17 |
| Gemma + XGBoost | 48 | 7 | 17 |

O híbrido com Random Forest acertou 80,8% no Acclivitas, com recall de equivalência de 9/23 (39,1%). A taxa global dessa rodada binária de desenvolvimento não cumpre os critérios da avaliação reservada de três classes por idioma. [Metodologia das rodadas anteriores](llm-xgboost.md) · [Resultados Random Forest](../.tooling/random-forest-v1/acclivitas.json) · [Resultados XGBoost](../.tooling/xgboost-pawsx-v1/acclivitas.json)

## Situação da revisão

Os 39 novos candidatos de PolyIdiom e Tatoeba estavam sem parecer humano salvo no momento desta consolidação. Os IDs AC-857 a AC-895 estão disponíveis na campanha de inglês e espanhol. Os 20 testes de software direcionados passaram na rodada de retomada e cobriram, entre outros pontos, a preservação dos resultados e a avaliação do híbrido. A próxima rodada está descrita no [plano de trabalho](llm-hibrido-proxima-etapa.md).

## Execução da próxima etapa · 13/11/2026

O Gemma rodou em CPU nos mesmos 12 casos revisados de inglês, com quatro casos por classe. A terceira variante gerou uma string JSON com o parecer, sem explicação. A latência mediana abaixo é por caso e exclui o carregamento.

| Saída | Formato válido | Acertos | Aceites indevidos | Recall de parcial | Mediana |
|---|---:|---:|---:|---:|---:|
| JSON inicial | 6/12 | 2/12 | 4/8 | 0/4 | 6,14 s |
| JSON com exemplos | 11/12 | 5/12 | 2/8 | 0/4 | 5,35 s |
| Apenas rótulo | 12/12 | 0/12 | 0/8 | 0/4 | 2,26 s |

A saída restrita melhorou formato e latência, com perda de todos os acertos. O prompt com exemplos teve o melhor resultado de classificação neste piloto. A política de veto apenas de equivalência foi implementada e reproduzida nos 18 casos históricos do FLORES+. Ela empatou com a concordância total em 0/18 acertos, 3/12 aceites indevidos, 6 abstenções e 9 falhas técnicas. Os pareceres válidos do Gemma naquela rodada eram todos `equivalente`, então as políticas tomaram as mesmas decisões. [Piloto de prompts](../.tooling/hf-rf/omission-pilot-v1/report.json) · [Reprodução do veto](../.tooling/hf-rf/veto-flores-replay-v1/report.json)

Foram importados 12 candidatos de omissão dependente do objetivo (AC-896 a AC-907), seis por idioma, para revisão cega no treino. A importação foi repetida sem duplicatas e a bancada confirmou que não há famílias cruzando partições. A pré-verificação confirmou pesos disponíveis, nenhuma GPU detectada e zero casos elegíveis com parecer e explicação aprovados. A validação humana bilíngue, o QLoRA, o teste reservado e a liberação Android seguem pendentes. Passaram 34 testes de software direcionados.
