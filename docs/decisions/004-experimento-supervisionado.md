# ADR-004: Avaliação supervisionada por famílias na bancada

Status: aceita e implementada em 05/11/2026, conforme plano autorizado pelo usuário.

A bancada precisa medir se um classificador leve e a votação reduzem os erros do Gemma, com revisões humanas ainda em andamento. Um teste aleatório por linhas separaria variantes da mesma frase entre treinamento e avaliação. Reavaliar com novos pareceres depois do treinamento mudaria os alvos de um experimento já executado.

Adotamos um retrato transacional e imutável no manifesto de uma rodada supervisionada. O retrato conserva entradas, revisões, inclusões/exclusões, famílias transitivas, três divisões estratificadas por grupos com semente 42 e resultados Gemma compatíveis. Modelos TF-IDF + regressão logística são ajustados integralmente dentro de cada divisão; cada caso recebe uma previsão fora do treinamento. Não há ajuste de hiperparâmetros nem tentativa automática de outra divisão em caso de insuficiência.

A rodada usa o runner e o armazenamento SQLite existentes, com processo separado, cancelamento, monitor de memória e uma execução por vez. Evitamos um segundo agendador ou banco: eles criariam concorrência com o Gemma e dificultariam preservar revisões. O executor JVM continua usando StudyRules real; reproduzi-lo em Python criaria outro comparador com risco de divergência.

Votação exige dois votos iguais entre regras binárias, logística e Gemma teacher-v6. Ausência, falha e incerto não votam. Sem maioria, o resultado é abstenção. Relatórios guardam os alvos do treinamento, apresentam métricas na coorte inteira e no recorte comum, e preservam as abstenções no denominador. Uma explicação técnica da votação não se torna feedback pedagógico por herdar uma explicação do Gemma.

Não usamos embeddings, outro modelo, treinamento do Gemma, GPU, ajuste automático, nem um modelo final treinado com todos os casos. Essas alternativas extrapolam a rodada autorizada. Os três artefatos locais registram hashes, dados de treinamento e versões; a bancada não aceita importar objetos joblib externos.

Consequências: mais revisões exigem outro experimento. Um novo relatório da rodada antiga conserva os alvos congelados. A base atual continua sendo desenvolvimento, mesmo com validação por grupos; a decisão de uso no Android depende de novas famílias avaliadas separadamente. Tempos do computador não são previsão de desempenho Android.
