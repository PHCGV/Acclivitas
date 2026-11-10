# Verificação da bancada · 04/11/2026

## Execução real

Modelo fornecido na pasta Downloads, importado após conferir o tamanho **584.417.280 bytes** e o SHA-256 publicado:

`1325ae366d31950f137c9c357b9fa89448b176d76998180c08ceaca78bba98be`

Repositório: `litert-community/Gemma3-1B-IT`, revisão `d448835d84411a08f577e25f3afebe528402d73b`. Runtime LiteRT-LM Python **0.19.0**, Python **3.12.14**, CPU Intel Core i5-13420H, quatro threads. Memória física disponível no computador: aproximadamente 16 GB. Nenhum reparo de GPU foi realizado.

Rodada real: **541ea916fc2c494e8a9bacf51f865d7f**. Relatório entregue: **f972501a153d4fed90f7882e7a113cda**. Os arquivos JSON, CSV e HTML nesta pasta são exportações desse retrato.

| Medida | Gemma | StudyRules/JVM |
|---|---:|---:|
| Casos selecionados | 100 | 100 |
| Resultados com contrato válido | 94 | 100 |
| Falhas técnicas | 6, todas de formato | 0 |
| Casos comparáveis com revisão humana | 0 | 0 |
| Mediana por resultado válido | 1,717 s | 0,288 ms |
| p95 por resultado válido | 1,943 s | 0,675 ms |
| Carregamento da rodada | 2,174 s | 0,029 s |

Pico RSS observado no processo Python de avaliação: **1.243,0 MiB**. A amostragem não inclui memória de outros aplicativos ou do subprocesso JVM. Os tempos incluem a avaliação e validação do contrato por caso; a primeira carga pode variar com cache. Os tempos Android não foram medidos.

**94 saídas válidas não significam 94% de acurácia.** Não existem pareceres humanos salvos no banco principal. Concordância, aceites/rejeições indevidos e qualidade das explicações permanecem sem avaliação. A matriz vazia e denominadores zero não são evidência de qualidade. Todas as propostas por caso continuam ocultas na interface e nas exportações até a revisão correspondente.

Antes dessa rodada, duas instruções de diagnóstico falharam no contrato em uma execução individual. A instrução `teacher-v3` adicionou duas demonstrações autorais de formato, distintas dos 100 candidatos. Uma execução individual real produziu JSON válido, seguida do lote registrado. Cada tentativa usou instrução explícita; nenhuma saída inválida foi reparada ou repetida silenciosamente. Os casos são de desenvolvimento e não constituem teste reservado.

O manifesto da primeira rodada conserva a receita inicial de hash do comparador. A preparação final acrescentou um registro de compilação verificado por hash dos bytes de `StudyRules.kt` e do executor JVM; a identificação atual está em `ambiente.json`. O código de `StudyRules` não foi modificado nesta entrega e o teste de integração invoca a compilação atual. Manifestos históricos não foram reescritos.

## Testes de software

**29 testes Python passaram**, sem ignorados, com registro JUnit em `tests.xml`. A dependência Starlette emite um aviso de depreciação de `httpx` no cliente de testes; não houve falha. Os testes HTTP foram executados com permissão de socket local no ambiente de trabalho, pois o sandbox restrito impedia o mecanismo de comunicação do cliente de testes.

Cobertura: parser estrito e dados delimitados; métricas calculadas a partir de exemplos independentes; origem e quantidade dos 100 candidatos; verificação SHA e importação atômica; ponte JVM real para contração, negação e variante explícita; primeira revisão oculta e histórico assistido; conflito entre abas; versões e relatórios imutáveis; concorrência entre revisão e worker; cancelamento, timeout, falha de memória e recuperação de interrupção; integridade do CSV e escape HTML; host/origem local; exportações HTTP sem vazar sugestões.

O projeto Gradle isolado compilou `installDist` e executou os **22 testes de core** com sucesso. O JavaScript passou em `node --check`. Nenhuma dependência ou regra do Android foi modificada.

## Verificação pelo navegador

Usada uma cópia SQLite obtida pela API de backup em `/tmp/acclivitas-bench-ui`, servida apenas em `127.0.0.1:8766`. Os pareceres sintéticos ficaram exclusivamente nessa cópia.

- Preparação reconheceu Python, runtime, comparador compilado e modelo verificado.
- Lote real de Gemma e regras foi iniciado pela interface. Com o indicador “Modelo em execução”, foi possível revisar e salvar um caso.
- Antes do primeiro salvamento, proposta e resultados estavam ocultos; depois, a proposta e a saída foram reveladas. Uma segunda revisão ficou registrada como assistida, preservando a primeira.
- Avaliação da explicação foi salva e apareceu no relatório parcial durante a execução. A atualização automática preserva formulários abertos.
- Edição de AC-002 criou versão 2 e revisão pendente; o resultado da versão 1 apareceu como “versão alterada”.
- Cancelamento preservou 100 resultados das regras e 38 resultados Gemma finalizados, marcando os 62 restantes como cancelados.
- Reiniciar o servidor preservou revisão, histórico, versão editada, execução cancelada e resultados válidos. O console não apresentou erros ou avisos durante o fluxo.
- A instância principal permaneceu com 100 candidatos pendentes e o lote real completo preservado.

`ui-relatorio-teste.jpg` mostra o relatório parcial com **um parecer sintético**; seus números não são métricas pedagógicas. `bancada.jpg` mostra a instância principal entregue.

## Limites

Sem avaliação humana de qualidade, treinamento, LoRA, integração Android ou medição em telefone. O modelo pode produzir português inadequado ou avaliação semântica incorreta mesmo com JSON válido. A próxima etapa é revisar os candidatos e as explicações, gerar outro relatório sobre as mesmas inferências e investigar divergências antes de definir outro experimento.
