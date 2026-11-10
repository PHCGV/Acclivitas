# Verificação do experimento supervisionado — 05/11/2026

Implementação concluída na bancada local. A execução usa CPU, StudyRules real pelo executor JVM e regressão logística com scikit-learn 1.7.2. O Gemma não foi executado novamente; seus resultados anteriores foram reutilizados. APK, notas, minutos e pesos do Gemma não foram alterados.

- Experimento final: `292011c219a44407897a8d62d2d3b704`.
- Relatório final: `e58900c7f74b4b0fa2079a6f8eefab41`.
- Python 3.12.14; Linux x86_64; quatro threads.
- Base congelada: 73 casos em 39 famílias; 23 equivalentes, 9 parciais e 41 diferentes.
- Exclusões: 23 sem revisão humana e quatro com critério pendente (AC-002, AC-005, AC-012 e AC-016). Nenhum parecer foi reclassificado.
- Hash da coorte: `666da90a4058cea280698bdbc380e601294e04506f87bdc86855e9e172a8ba90`.
- Hash das revisões: `85b377940e5bcfd80242c19485d5e0bfec1b0623b283a3bbf1488ee02691bf1a`.

## Divisões e prevenção de vazamento

Validação cruzada estratificada por grupos: três divisões, shuffle e semente 42. Famílias conectadas por grupo ou por textos completos normalizados de referência, variantes e resposta. Nenhuma família aparece simultaneamente no treinamento e na avaliação. Cada caso recebeu exatamente uma previsão fora do treinamento.

| Divisão | Treinamento | Avaliação | Classes no treinamento (E/P/D) |
|---|---:|---:|---|
| 1 | 45 | 28 | 14/5/26 |
| 2 | 51 | 22 | 14/8/29 |
| 3 | 50 | 23 | 18/5/27 |

Vocabulários TF-IDF, pesos e escalonamento foram ajustados apenas no treinamento. Testes conferem ausência de palavras exclusivas da avaliação nos vocabulários e a média do escalonamento calculada no treino. IDs, categoria, origem e justificativas humanas não são características. As probabilidades permanecem não calibradas.

## Comparação no mesmo recorte

O recorte comum contém 63 casos compatíveis com resultados válidos de regras, logística e ambas as fontes Gemma. Uma abstenção da votação permanece no denominador da coorte. A qualidade nas decisões tomadas é mostrada separadamente.

| Método | Corretas / coorte | Concordância nas decisões | Aceites indevidos | Rejeições indevidas | Abstenções |
|---|---:|---:|---:|---:|---:|
| StudyRules | 42/63 (66,7%) | 66,7% | 0 | 15 | 0 |
| Gemma teacher-v3 | 36/63 (57,1%) | 57,1% | 22 | 2 | 0 |
| Gemma teacher-v6 | 40/63 (63,5%) | 63,5% | 3 | 16 | 0 |
| Logística fora do treinamento | 42/63 (66,7%) | 66,7% | 11 | 5 | 0 |
| Votação | 41/63 (65,1%) | 66,1% | 0 | 16 | 1 |

A logística reduziu rejeições de respostas equivalentes (16 → 5), mas aumentou aceites indevidos (3 → 11). A votação zerou aceites indevidos, porém manteve as 16 rejeições e absteve-se em um caso do recorte. **Nenhuma alternativa atingiu todos os critérios exploratórios de avanço.** Isso é um resultado do experimento, não falha da bancada.

## Resultados individuais sobre os 73 elegíveis

| Método | Decisões válidas | Corretas / 73 | Falhas técnicas | Abstenções |
|---|---:|---:|---:|---:|
| StudyRules | 73 | 46 (63,0%) | 0 | 0 |
| Gemma teacher-v3 | 67 | 38 (52,1%) | 6 | 0 |
| Gemma teacher-v6 | 69 | 43 (58,9%) | 4 | 0 |
| Logística fora do treinamento | 73 | 45 (61,6%) | 0 | 0 |
| Votação | 71 | 45 (61,6%) | 0 | 2 |

As seis falhas do Gemma v3 e quatro do v6 são estados originais das rodadas reutilizadas; não houve reparo ou repetição. As entradas desta execução foram compatíveis com as fontes. Casos sem previsão compatível recebem indisponível, coberto por teste.

## Tempo e memória observados

- Soma do ajuste dos três modelos: 0.063294 s.
- Soma das previsões da logística: 0.208134 s.
- Pico de RSS amostrado do processo Python: 137.65 MiB.
- Esses tempos não incluem toda a persistência e renderização da aplicação. A memória é observada por amostragem, não uma medição exaustiva de todos os processos filhos. Mantidos watchdog de 120 s por fase e limite observado de 4 GiB do runner.
- Tempos do Gemma são históricos, medidos nas rodadas de origem; não houve carregamento dos seus pesos neste experimento.

| Método | Mediana por caso (s) | p95 (s) |
|---|---:|---:|
| StudyRules | 0.000299 | 0.000742 |
| Gemma teacher-v3 | 1.735157 | 1.908416 |
| Gemma teacher-v6 | 3.702548 | 4.094957 |
| Logística fora do treinamento | 0.002668 | 0.003644 |
| Votação | 0.000003 | 0.000004 |

## Artefatos e reprodução

Fontes congeladas:

- Gemma teacher-v3: `541ea916fc2c494e8a9bacf51f865d7f`; modelo `1325ae366d31950f137c9c357b9fa89448b176d76998180c08ceaca78bba98be`; prompt `343cc18b4aa99610c50da14594cb111ee933db2b982c287a76713a9c47cba995`.
- Gemma teacher-v6: `afeb6076a7e84eecbfcf403547a48601`; modelo `1325ae366d31950f137c9c357b9fa89448b176d76998180c08ceaca78bba98be`; prompt `57d7796dd6b38258835d86d7cbbe7ac1ecc3a4c66067830b3bd85fc7902e947e`.

Modelos das divisões (SHA-256 conferido contra cada arquivo):

- `fold-1.joblib`: `32175f390c5f2325de4705eebc9c85fa0cfe93395dbc2e2bcb24ac50b4fb2f99`.
- `fold-2.joblib`: `5aff951b211c13eedea36a9dff479226abb46c0518dba0a1969ddd1d6588719e`.
- `fold-3.joblib`: `5ab996fe9117a48df95063330d1e44a94224a4da6a585db4462a9877df813521`.

Os arquivos estão em `.tooling/llm-bench/runs/292011c219a44407897a8d62d2d3b704/artifacts/`. O `job.json` da rodada conserva entradas pedagógicas, configuração e retrato necessários ao processo. As versões de dependências, hashes dos fontes, referência do comparador, divisões e conjuntos de treinamento constam no manifesto e nas previsões.

As 73 classes e probabilidades coincidiram exatamente entre execuções reais com o mesmo retrato e configuração: rodada inicial, repetição pela interface em cópia isolada e execução final. Os testes também repetem o treinamento em uma base artificial reservada aos testes. Não foi feita busca por uma semente ou configuração com resultado melhor.

Exportações completas: `.tooling/llm-bench/exports/supervisionado-2026-11-05/292011c219a44407897a8d62d2d3b704/relatorio.{csv,json,html}`. CSV inclui métricas por categoria, recorte comum, matriz e metadados de cada previsão. JSON/HTML conservam manifesto, revisões congeladas e resultados. Os arquivos completos são locais e contêm os pareceres revisados.

[Evidência agregada em JSON](supervisionado-2026-11-05.json) e [resultado dos testes](tests-supervisionado.xml).

## Verificação de integridade e interface

- **64 testes passaram**, incluindo famílias, ajuste restrito ao treino, repetibilidade, maioria/abstenção, denominadores vazios, convergência, snapshots, revisão concorrente, cancelamento, APIs anteriores e exportações. Há um aviso de depreciação já existente da integração Starlette/httpx; não houve falha de teste.
- Comparação com o backup anterior confirmou intactos os 100 registros de casos, 78 revisões, seis rodadas, 438 resultados, 11 relatórios e a configuração do modelo existentes antes desta implementação.
- Reiniciar o servidor preservou o primeiro experimento supervisionado e seu relatório. A rodada final usa o mesmo mecanismo de persistência, também coberto por teste de reabertura do banco.
- No navegador: painel de criação, progresso até 365/365 estados, revisão pendente com sugestões ocultas, geração do relatório, filtro comum/categoria, votos, abstenção e exportações. Os testes de revisão/cancelamento e de criação de dados foram feitos em base isolada; não substituímos os pareceres do usuário para verificar a interface.
- O recorte comum de resultados individuais mostrou somente a abstenção compatível (AC-063); AC-043 fica na coorte inteira. O console não registrou erros ou avisos na verificação.
- Apenas a instância principal em `127.0.0.1:8765` fica disponível após a verificação.

![Relatório supervisionado no navegador](supervisionado.jpg)

## Limites e conclusão

A entrega técnica está concluída: treinamento por grupos, votação, persistência e comparação dos cinco métodos funcionam. O desempenho linguístico continua insuficiente para o critério exploratório estabelecido. A base é pequena, desequilibrada e já usada para orientar o desenvolvimento; validação por grupos não transforma esses dados em teste reservado. Não foi avaliada generalização em novas famílias nem desempenho Android. A próxima decisão deve partir das divergências registradas e de novos exemplos revisados, preservando o retrato desta rodada.
