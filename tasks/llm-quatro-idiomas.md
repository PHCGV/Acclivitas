# Classificação e feedback em quatro idiomas

Na bancada, abra **Treinamento → Campanha de quatro idiomas**, selecione o idioma e a partição. A campanha reutiliza os casos em inglês e espanhol e acrescenta 2.040 candidatos autorais pendentes, incluindo a calibração e as primeiras coortes de francês e italiano. A geração inicial cobre contrastes de quantidade dependentes do objetivo. Amplie a diversidade antes de interpretar resultados como evidência de generalização. A revisão mantém propostas ocultas até o primeiro parecer.

Na raiz do repositório, `PYTHONPATH=bench .tooling/bench-venv/bin/python bench/train/four_language_candidates.py .tooling/llm-bench/bench.sqlite3` reproduz a carga inicial sem duplicar registros.

Depois de completar os pareceres por classe nas três partições de desenvolvimento, execute a comparação em CPU. Forneça a pasta local de uma revisão fixada de `intfloat/multilingual-e5-small` obtida do Hugging Face. O benchmark usa o ambiente de treino existente para extrair embeddings e registra hashes dos arquivos do encoder.

```sh
PYTHONPATH=bench .tooling/bench-venv/bin/python bench/train/four_language_benchmark.py \
  .tooling/llm-bench/bench.sqlite3 .tooling/llm-bench/models/gemma3-1b.litertlm \
  .tooling/four-language-v1 --encoder .tooling/e5
```

O relatório mede classificação, abstenções, falhas e latência por idioma. A calibração usa sua partição própria. O feedback condicionado não pode mudar o parecer. O relatório aponta um vencedor de classificação apenas quando os limites forem atingidos nos quatro idiomas. A adequação das explicações ainda exige revisão humana.

Para preparar entradas da instrumentação LiteRT em quatro idiomas, execute `PYTHONPATH=bench .tooling/bench-venv/bin/python bench/train/android_device_inputs.py --four-language-snapshot .tooling/four-language-v1/snapshot.json`. O JSON contém somente os dados de inferência de 10 casos de validação por classe e idioma.

## Estado verificado

- A importação registrou zero conflitos entre famílias. A segunda execução adicionou zero duplicatas.
- A inferência técnica do Gemma terminou com 12 JSONs válidos em 12 candidatos autorais, três por idioma. Esses candidatos aguardam parecer humano.
- O benchmark recusou o ajuste oficial ao encontrar 31 dos 110 pareceres equivalentes exigidos no treino em inglês. As partições de calibração e validação ainda aguardam pareceres em todos os idiomas.
- Os pesos oficiais do Gemma estão disponíveis. A pré-verificação do QLoRA não detectou GPU.
- A execução reservada, a promoção de um candidato e o teste em aparelho dependem da validação humana. A aprovação para Android permanece indisponível.

## Continuação das três etapas

### Comparação em CPU

O encoder E5 foi baixado na revisão `614241f622f53c4eeff9890bdc4f31cfecc418b3`. O diagnóstico em inglês usa 95 casos humanos já disponíveis e três divisões por família. As previsões dos classificadores são produzidas fora do treino, sem calibração. A comparação de referência reaproveita as saídas do Gemma já gravadas no mesmo retrato.

| Método | Acertos / 95 | Macro-F1 | Aceites indevidos / 64 | Recall de parcial |
|---|---:|---:|---:|---:|
| Gemma | 11 | 0,109 | 25 | 0/12 |
| Random Forest | 60 | 0,431 | 7 | 0/12 |
| XGBoost | 56 | 0,418 | 11 | 0/12 |
| E5 + regressão logística | 63 | 0,471 | 12 | 0/12 |

O E5 teve mais acertos, com mais aceites indevidos que a floresta. A comparação permanece exploratória e a calibração oficial exige pareceres na partição própria nos quatro idiomas. [Resultados por caso](../.tooling/four-language-diagnostic/report.json)

O prompt contrastivo foi executado nos mesmos 12 casos humanos em inglês do piloto anterior. Produziu 12/12 JSONs válidos, 4/12 acertos e 0/4 em parcial. O controle com exemplos havia obtido 11/12 JSONs válidos, 5/12 acertos e 0/4 em parcial. [Resultados por caso](../.tooling/hf-rf/four-language-contrast-en-reviewed-v1/report.json)

### QLoRA

A preparação do trabalho conjunto usa o worker existente e requer explicações aprovadas para treino e validação. O comando prepara o trabalho em uma pasta nova. Acrescente `--execute` para chamar o worker quando a pré-verificação estiver pronta e a comparação de validação justificar o ajuste.

```sh
PYTHONPATH=bench .tooling/bench-venv/bin/python bench/train/four_language_qlora.py \
  .tooling/llm-bench/bench.sqlite3 .tooling/four-language-qlora-v1
```

A preparação parou com 0/110 alvos aprovados para equivalentes em inglês. A pré-verificação confirmou que os pesos estão disponíveis e nenhuma GPU está detectada.

### Android

A captura LiteRT é lida por `bench/train/four_language_device_report.py RETRATO CAPTURA MODELO APK`, com `PYTHONPATH=bench`. O relatório confere o hash do retrato, o hash do modelo e as versões dos 120 casos, e registra hash do APK, p95, pico de PSS e resultado binário com StudyRules. O teste do fluxo de arquivos passou com dados sintéticos. O ADB funcionou e listou zero aparelhos. A medição física, a quantização do vencedor e a demonstração de bônus seguem pendentes.

## Recuperação de paráfrases

O experimento reaproveitou os 95 casos humanos de inglês e as mesmas três divisões externas por família. A etapa contextual testou hipóteses formuladas depois de examinar os erros desse conjunto. Na cascata, a regressão logística binária com E5 só avaliou respostas que passaram pelas duas primeiras etapas sem aceite. O ajuste sigmoide e o limiar foram definidos usando previsões internas por família, sem consultar os casos da divisão externa. O teto de 5% orientou o limiar na calibração interna.

| Método | Acertos | Equivalências reconhecidas | Aceites indevidos |
|---|---:|---:|---:|
| E5 de três classes | 68/95 | 2/19 | 2/64 |
| StudyRules + variantes contextuais | 87/95 | 12/19 | 1/64 |
| StudyRules + variantes + classificador binário | 88/95 | 14/19 | 2/64 |

A cascata recuperou AC-045 e AC-047 em relação às variantes contextuais. O aceite indevido adicional foi AC-013, que troca `She` por `He`. Ambas as variantes novas aceitaram AC-049, cujo objetivo permite conversa informal, mas cujo parecer histórico penaliza `gonna`. O parecer histórico foi preservado e a divergência contou como erro. Em uma divisão externa, a calibração interna escolheu um limiar sem aceites complementares.

Nenhuma partição de calibração, validação ou teste tem pareceres humanos elegíveis nos quatro idiomas. Os resultados são diagnósticos. As regras contextuais foram elaboradas sobre exemplos desta amostra, o que impede interpretar o ganho como estimativa em famílias inéditas. O experimento foi executado na bancada. [Resultados por caso](../.tooling/paraphrase-recovery-v1/report.json)

```sh
PYTHONPATH=bench .tooling/bench-venv/bin/python bench/train/paraphrase_recovery.py \
  .tooling/hf-rf/diagnostic-v1/snapshot.json .tooling/three-class-v1/report.json \
  .tooling/e5 .tooling/paraphrase-recovery-v1/report.json
```

Use um novo caminho de saída para preservar o relatório anterior ao reproduzir.

## Validação da cascata com verificações de alto impacto

A comparação diagnóstica congelou o retrato de inglês e registrou hashes das regras, das variantes, do encoder e da proteção. A cascata protegida acertou **89/95**, manteve **14/19 equivalências** e reduziu os aceites indevidos de **2/64 para 1/64**. O veto impediu o aceite da troca de sujeito em AC-013. AC-049 continua com o parecer histórico no diagnóstico, está sinalizado para revisão na bancada e fica fora do novo ajuste até o parecer ser revisado. [Reprodução por caso](../.tooling/paraphrase-recovery-guard-v2/report.json)

A triagem estrutural examinou 2.040 candidatos e encontrou zero duplicatas exatas de idioma, objetivo, referência e resposta. A geração original está concentrada em quantidade e contém zero respostas literalmente iguais às variantes aceitas. Foram adicionados 96 candidatos de treino (AC-4000 a AC-4095), com correspondências diretas, variantes, alterações e possíveis omissões. As quatro traduções de cada conjunto ficam na mesma família. A triagem de significado e a aprovação dos pareceres continuam na revisão humana. [Auditoria](../.tooling/paraphrase-validation-v1/candidate-audit.json)

O comando abaixo registra as cotas pendentes ou, com base suficiente, ajusta o E5 no treino, calibra na partição própria e compara as três abordagens na validação. O teste reservado permanece fechado. As variantes contextuais históricas são de inglês. As verificações de alto impacto são conservadoras e tratam alterações explícitas em padrões locais nos quatro idiomas. A razão de rejeição é heurística nesta etapa. A política de feedback tem fallback para falhas e parecer incompatível.

```sh
PYTHONPATH=bench .tooling/bench-venv/bin/python bench/train/paraphrase_validation.py \
  .tooling/llm-bench/bench.sqlite3 .tooling/hf-rf/diagnostic-v1/snapshot.json \
  .tooling/e5 .tooling/paraphrase-validation-v2/report.json
```

Use uma pasta de saída nova para repetir a rodada. A validação atual ainda aguarda 60 pareceres na calibração e 60 na validação de cada idioma, além das cotas de treino. A comparação em aparelho e o classificador auxiliar de omissão não foram executados. A integração no APK segue pendente de validação.

### Transferência para espanhol, francês e italiano

A comparação exploratória aplicou por maioria os três classificadores reconstruídos das divisões inglesas, com os limiares ajustados em inglês. A avaliação usou 24 candidatos autorais por idioma, em seis famílias alinhadas entre idiomas e sem sobreposição detectada com o retrato inglês. Os pareceres são propostos. As variantes contextuais continuam restritas ao inglês.

| Idioma | StudyRules | Cascata original | Cascata protegida | Equivalências protegidas | Aceites indevidos antes → depois |
|---|---:|---:|---:|---:|---:|
| Espanhol | 18/24 | 18/24 | 19/24 | 1/6 | 1/12 → 0/12 |
| Francês | 18/24 | 18/24 | 19/24 | 1/6 | 1/12 → 0/12 |
| Italiano | 18/24 | 18/24 | 19/24 | 1/6 | 1/12 → 0/12 |

A equivalência recuperada em cada idioma foi a antecipação de “ontem”. A proteção acrescentada identificou a inversão dos dois nomes na mesma frase quando o objetivo exige preservar os papéis. A regra foi criada após observar esse erro, então sua correção ainda precisa ser confirmada em famílias novas. As traduções representam três versões do mesmo padrão, com somente seis famílias subjacentes. [Resultados por caso](../.tooling/paraphrase-transfer-v2/report.json)
