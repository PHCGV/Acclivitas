# Comparação de XGBoost com o Gemma do Acclivitas

O experimento trata a correção como uma decisão binária de equivalência. O XGBoost recebe as características de comparação textual já implementadas na bancada. Na combinação, recebe também o parecer categórico do Gemma, incluindo a ausência de saída válida. O Gemma é executado com os pesos locais existentes. O XGBoost treina em CPU com árvores rasas e parâmetros fixos. A combinação não foi implantada no aplicativo.

## Coortes

- PAWS-X espanhol. Cada partição usa 24 pares, com 12 por classe, amostrados com semente 42 das linhas 100 a 199 da partição oficial correspondente. O filtro de treino exclui IDs e qualquer frase normalizada que ocorra no teste, inclusive com a ordem invertida. A revisão do repositório é `4cd8187c404bda33cb1f62b49b001115862acf37`. Os autores informam que o treino em espanhol foi traduzido por máquina e a avaliação por pessoas. As classes públicas medem paráfrase, sem avaliar o objetivo de uma lição. [Dataset](https://huggingface.co/datasets/google-research-datasets/paws-x) · [Documentação da origem](https://github.com/google-research-datasets/paws/tree/master/pawsx)
- Acclivitas. São 73 casos do retrato congelado de `weights-v2`, com as mesmas três divisões por família e as previsões compatíveis de `teacher-v6` que já haviam sido registradas. Para a pergunta binária “deve contar como equivalente?”, parcial e diferente pertencem à classe não equivalente. Saídas incertas ou inválidas contam como abstenções e permanecem no denominador da acurácia.

O piloto em espanhol usa um prompt de paráfrase com JSON guiado, saída de até 128 tokens e duas threads de CPU. Em uma verificação preliminar de treino, 64 tokens truncaram explicações. O limite foi ajustado antes da rodada comparativa. A rubrica espanhola usa os rótulos do PAWS-X e a inglesa usa revisões congeladas do projeto. Cada comparação é pareada dentro da própria coorte.

## Reprodução

Use o ambiente da bancada e instale `bench/train/requirements-boosting.txt`. Guarde os arquivos das duas partições em uma pasta local como `train.json` e `test.json`. Consulte a API `/rows` do Dataset Viewer com `dataset=google-research-datasets/paws-x`, `config=es`, `split=train` ou `split=test`, `offset=100` e `length=100`. A saída registra SHA-256 dos arquivos efetivamente usados.

```bash
PYTHONPATH=bench OPENBLAS_NUM_THREADS=2 OMP_NUM_THREADS=2 .tooling/bench-venv/bin/python bench/train/boosting_pawsx.py .tooling/xgboost-pawsx-v1 --revision 4cd8187c404bda33cb1f62b49b001115862acf37 --model .tooling/llm-bench/models/1325ae366d31950f137c9c357b9fa89448b176d76998180c08ceaca78bba98be.litertlm
PYTHONPATH=bench OPENBLAS_NUM_THREADS=2 OMP_NUM_THREADS=2 .tooling/bench-venv/bin/python bench/train/boosting_acclivitas.py .tooling/llm-bench/bench.sqlite3 .tooling/xgboost-pawsx-v1/acclivitas.json
```

Os artefatos da rodada ficam em `.tooling/xgboost-pawsx-v1/`. O CSV contém previsões por par. O JSON inclui métricas, parâmetros e denominadores. Os dois classificadores treinados em PAWS-X são salvos no formato JSON do XGBoost.

## Comparação com Random Forest

Reutilize as previsões e os IDs congelados do PAWS-X e as três divisões por família do Acclivitas. A Random Forest usa 300 árvores, profundidade 3, pelo menos 3 amostras por folha, amostragem com reposição, seleção de atributos por raiz quadrada e semente 42. O teste teve uma configuração fixa.

```bash
PYTHONPATH=bench OPENBLAS_NUM_THREADS=2 OMP_NUM_THREADS=2 .tooling/bench-venv/bin/python bench/train/boosting_pawsx.py .tooling/xgboost-pawsx-v1 --reuse-inference .tooling/random-forest-v1
PYTHONPATH=bench OPENBLAS_NUM_THREADS=2 OMP_NUM_THREADS=2 .tooling/bench-venv/bin/python bench/train/boosting_acclivitas.py .tooling/llm-bench/bench.sqlite3 .tooling/random-forest-v1/acclivitas.json --method random_forest
```

No Acclivitas, ambas as versões acertaram 59 de 73. A floresta isolada aceitou indevidamente 2 de 50 e rejeitou 12 de 23 equivalentes. Com o Gemma, aceitou indevidamente 0 de 50 e rejeitou 14 de 23 equivalentes. No PAWS-X, os acertos foram 15 de 24 e 16 de 24, respectivamente. O XGBoost havia acertado 17 de 24. A avaliação binária exploratória do Acclivitas exige uma coorte inédita para confirmar o desempenho antes da promoção ao aplicativo.
