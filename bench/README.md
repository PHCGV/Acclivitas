# Acclivitas · bancada local de avaliação

[English](README.en.md)

Use o seletor **Idioma principal** no cabeçalho para alternar entre português brasileiro e inglês. A primeira abertura segue o idioma do navegador quando compatível, com português como padrão para os demais idiomas.

Aplicação independente para revisar candidatos A1/A2 e comparar Gemma 3 1B, `StudyRules`, regressão logística e votação experimental, sem alterar o Android. A revisão humana funciona durante o processamento. Sugestões, saídas e explicações ficam ocultas até salvar o primeiro parecer da mesma versão do caso.

## Abrir neste computador

O ambiente já está preparado e o modelo da pasta Downloads foi importado e verificado. Inicie na raiz do projeto:

```bash
./bench/run.sh
```

Abra **http://127.0.0.1:8765**. Use Ctrl+C no terminal para encerrar. A aplicação aceita apenas endereços locais; não há conta, credenciais ou envio das respostas a servidores externos. Depois da preparação e importação, não requer internet.

Se a porta estiver ocupada, use `./bench/run.sh --port 8767`. Execute somente uma instância por pasta de dados; para testes isolados, use `--data-dir /tmp/acclivitas-bench-teste`.

## Preparar novamente

Requisitos: Linux x86_64, Python **3.12**, JDK **17** e internet para instalar os pacotes e preparar o Gradle. O Android SDK não é necessário. Todos os pacotes Python estão fixados em `requirements.txt`, incluindo `litert-lm-api==0.19.0`. Neste computador o script encontra o Python 3.12 do ambiente Codex; em outro ambiente, informe o executável:

```bash
ACCLIVITAS_PYTHON=/caminho/python3.12 JAVA_HOME=/caminho/jdk17 ./bench/setup.sh
./bench/run.sh
```

O script cria `.tooling/bench-venv`, compila o comparador em um projeto Gradle independente, executa os testes de `core` e da bancada. Não altera dependências Android. O comparador fica em `bench/baseline/build/install/acclivitas-baseline/`. Refaça a preparação se editar `StudyRules` ou o executor JVM: a bancada verifica o hash dos fontes contra o registro da compilação.

Para importar o arquivo oficial, use **Preparação → Arquivo do Gemma → Importar** ou:

```bash
./bench/run.sh --import-model '/caminho/Gemma3-1B-IT_multi-prefill-seq_q4_ekv4096.litertlm'
```

A importação confere tamanho e SHA-256 e guarda uma cópia independente. O arquivo original é preservado. `model.lock.json` identifica o artefato publicado e sua revisão. A obtenção deve respeitar a [licença Gemma na fonte](https://huggingface.co/litert-community/Gemma3-1B-IT/tree/d448835d84411a08f577e25f3afebe528402d73b). A interface não recebe tokens ou senhas. Importar um arquivo diferente gera erro de integridade, sem substituir o registro verificado.

## Seu fluxo de revisão

1. **Casos:** escolha um candidato, leia objetivo, referência e resposta. Marque equivalente, parcial, diferente ou incerto e escreva uma justificativa e seu nome de revisor. **Salvar e ir ao próximo** percorre as pendências. Há busca e filtros.
2. Após salvar, consulte **Parecer proposto e histórico** e os resultados em **Execuções**. O primeiro registro é preservado; revisões seguintes são identificadas como assistidas. Os 20 casos da planilha já foram expostos anteriormente e não se tornam teste reservado por terem sugestões ocultas agora.
3. **Execuções:** escolha regras, Gemma ou ambos e execute todos, pendentes ou revisados. **Executar este caso**, em Casos, faz execução individual com a seleção atual de avaliadores. Um processo atende uma execução por vez; a revisão permanece disponível. O progresso registra cada caso/avaliador.
4. **Avaliar a explicação**, no resultado revisado, permite registrar adequada/inadequada e comentário. Uma saída estruturalmente válida não garante explicação correta ou em português: essa avaliação também é humana.
5. Gere um relatório durante ou após a execução. O relatório conserva as revisões e resultados daquele momento. Depois de revisar mais casos, gere outro sobre a mesma rodada, sem repetir a inferência. Exporte CSV, JSON ou HTML.
6. Editar objetivo, referência, variantes ou resposta cria uma nova versão com revisão pendente. Resultados antigos continuam identificados e não entram silenciosamente na comparação da versão nova. Descartar/reativar preserva o histórico. Se outra aba salvar antes, o servidor recusa sobrescrever e pede atualização.

É possível revisar com modelo ausente. Falha de formato, demora, memória, cancelamento e interrupção são estados técnicos, separados de avaliação linguística. Cancelar encerra o processo de inferência e preserva resultados finalizados e revisões. Após reiniciar, uma rodada interrompida fica identificada; executar novamente cria outra rodada, sem retomar ou alterar a anterior.

## Dados, origem e interpretação

Os 100 itens de `data/cases.json` são **candidatos de desenvolvimento**, sem gabarito humano aprovado:

- AC-001 a AC-020: planilha anterior, preservando IDs e pareceres propostos.
- AC-021 a AC-060: 40 casos autorais ligados aos objetivos do curso A1/A2.
- AC-061 a AC-100: 40 variantes de 20 referências Tatoeba. Texto, proprietário atual, licença, links, alterações e evidências da API estão registrados em `data/tatoeba_sources.json`; veja [atribuição e limites](data/TATOEBA.md).

`prepare_data.py` reproduz o recorte a partir da planilha, do curso e das evidências locais, sem preencher revisões humanas. Não execute para alterar o banco em uso; o carregamento inicial apenas insere IDs ausentes. Frases de um mesmo grupo devem permanecer juntas em eventual separação futura de dados. Este conjunto foi usado para desenvolvimento e não mede generalização em um teste independente.

A concordância usa apenas resultados válidos com revisão humana e versão compatível. O relatório informa o denominador por avaliador e categoria; sem comparação disponível, a qualidade aparece como não avaliada. Aceite indevido é `equivalente` para um humano não equivalente; rejeição indevida é `parcial/diferente` para um humano equivalente; `incerto` fica separado. As regras possuem somente duas saídas, equivalente/diferente: não oferecem a mesma granularidade do modelo. Autoavaliação do aluno e correção verificada continuam conceitos distintos no aplicativo.

## Execução e decisões técnicas

- FastAPI/Uvicorn e HTML/CSS/JavaScript sem framework; fontes e ilustrações locais da identidade Acclivitas. Sem serviço externo ou telemetria remota.
- SQLite em WAL permite a revisão enquanto outro processo calcula. Revisões usam controle de versão entre abas. Relatórios fazem leitura transacional de casos, resultados e revisões e recebem identificação própria. A saída bruta só é revelada após a revisão da versão correspondente.
- O processo Python nativo carrega Gemma uma vez por rodada e cria conversa independente para cada caso. Backend CPU, quatro threads, contexto 4096, saída máxima 256 tokens, amostragem determinística. Há limite de 120 s por carregamento/caso e monitor de RSS com limite de 4 GiB.
- A instrução `teacher-v3` contém duas demonstrações autorais de formato, externas aos 100 casos. Não recebe pareceres propostos ou humanos. Saídas JSON com campos extras, enum inválido, cercas Markdown, duplicação ou texto adicional são recusadas. Não há reparo, nova tentativa ou correção linguística automática.
- O executor JVM chama o código real de `core/StudyRules.kt`, com normalização de respostas de curso (`TEXT`, ID `course:bench:…`). Referência, variantes e resposta são transmitidas por protocolo Base64. Não existe cópia dessas regras em Python.
- Cada rodada congela dados, prompt, configuração, hash do modelo, runtime e identificação do comparador. Cada relatório congela as revisões e tem um hash desse retrato. Alterações posteriores não reescrevem relatórios salvos.

O processo local foi escolhido para isolar travamentos e permitir cancelamento sem derrubar a revisão. SQLite atende este uso individual e evita um serviço de banco adicional. O comparador JVM evita divergência entre uma imitação Python e as regras reais do APK. A etapa supervisionada treina somente o classificador auxiliar: não altera pesos do Gemma, APK, notas ou concessão de minutos.

## Verificação entregue

Veja [registro de verificação](evidence/VERIFICACAO.md), [relatório técnico JSON](evidence/primeiro-lote.json), [CSV](evidence/primeiro-lote.csv) e [HTML](evidence/primeiro-lote.html). As sugestões por caso permanecem ocultas nesses arquivos, pois ainda não há revisão humana.

```bash
PYTHONPATH=bench .tooling/bench-venv/bin/python -m pytest bench/tests -q
```

São cobertos: contrato de entrada/saída, comparador real JVM, integridade do modelo, origem dos 100 candidatos, persistência, conflitos entre abas, snapshots, métricas, cancelamento, timeout e exportação sem revelar sugestões pendentes. Os processos simulados dos testes são identificados como `software_test`; o lote entregue usa `mode=real`.

## Armazenamento e cópia de segurança

Dados próprios ficam em `.tooling/llm-bench/`: `bench.sqlite3`, `models/`, `cache/` e `runs/` com os registros técnicos. Essa pasta está ignorada pelo controle de fontes. Para uma cópia simples, encerre a bancada e copie toda a pasta, incluindo eventuais arquivos SQLite `-wal` e `-shm`. Não copie somente o `.sqlite3` enquanto estiver em uso; prefira a API de backup do SQLite nesse caso. Não compartilhe revisões e saídas brutas sem decidir quais dados deseja divulgar. Não abra duas instâncias apontando para o mesmo banco.

Pesos, banco e ambiente virtual não acompanham o código. O tempo medido neste computador não é uma previsão Android; instalação e avaliação no telefone continuam uma etapa futura.

## Atualização de calibração — 05/11/2026

O critério confirmado pelo usuário aceita contrações e frases mais curtas quando preservam o sentido e o exercício não exige forma específica. **Critérios de correção**, na tela do caso, separa sentido, objetivo obrigatório e sugestão de escrita. O filtro **Critério a conferir** reúne AC-002, AC-005, AC-012 e AC-016 enquanto seus pareceres originais ainda estiverem na primeira revisão. Conferir e salvar uma nova revisão preserva o histórico e registra a decisão; editar um objetivo continua criando uma nova versão. Nenhum parecer humano foi alterado pelo desenvolvimento.

Em **Execuções**, escolha a instrução original `teacher-v3` ou a candidata `teacher-v6`. As versões de diagnóstico `teacher-v4` e `teacher-v5` também permanecem disponíveis. A candidata usa o recurso de geração JSON por esquema do LiteRT-LM com provedor LL Guidance; isso limita o formato durante a geração e não repara uma resposta pronta. O parser estrito continua validando a saída; uma geração incompleta continua sendo falha técnica. O esquema não garante que o parecer ou a explicação estejam corretos.

Cada rodada nativa do Gemma agora guarda a especificação inteira da instrução, exemplos autorais, configuração do esquema e hash do worker. Nessas rodadas nativas, `runs/<id>/job.json` contém exatamente os dados pedagógicos enviados ao processo, sem pareceres humanos ou propostos. O job supervisionado inclui os rótulos de treinamento e seu retrato de revisões; esses dados não são enviados ao Gemma. `inputs.jsonl` conserva o texto renderizado pelo template nativo e seu hash para auditar o que chegou ao modelo. Esses arquivos são locais. A execução original conserva seu manifesto histórico; o registro de auditoria foi acrescentado nas novas rodadas.

Em **Relatórios → Comparar duas rodadas**, selecione anterior e candidata. A comparação cria dois relatórios dentro da mesma transação SQLite e usa o mesmo retrato de revisões. A concordância é calculada no recorte em que ambos os modelos têm resultados válidos, mesma versão, mesma entrada e mesma revisão humana. As falhas técnicas continuam visíveis fora da concordância. As pendências de critério aparecem no resultado principal e em um recorte adicional que as exclui explicitamente. Não se usa a acurácia de recortes diferentes para declarar melhora.

**Resultados por caso → Exibir casos** permite filtrar divergências, casos que passaram a concordar e casos que deixaram de concordar. CSV, JSON e HTML identificam configurações e denominadores. Relatórios já salvos permanecem imutáveis; gere uma nova comparação após revisar mais casos. Uma comparação de rodadas ainda incompletas é parcial e identifica seus estados.

As tentativas desta calibração são exploratórias. Instrução, exemplos e modo de geração variaram entre configurações; a comparação não isola causalmente o efeito de cada mudança. Não houve treinamento, troca de pesos, integração Android ou aprovação para alterar notas e minutos. O resultado da execução completa está no registro `evidence/CALIBRACAO-2026-11-05.md`.

## Experimento supervisionado — 05/11/2026

Se o ambiente foi preparado antes desta atualização, instale as versões adicionais no mesmo ambiente virtual:

```bash
.tooling/bench-venv/bin/python -m pip install -r bench/requirements.txt
./bench/run.sh
```

`requirements.txt` fixa `scikit-learn==1.7.2` e suas dependências. O treinamento usa CPU, quatro threads e nenhum download adicional. O arquivo do Gemma pode estar ausente: esta etapa reutiliza resultados salvos e não carrega seus pesos.

1. Em **Execuções → Experimento supervisionado**, clique em **Criar e executar experimento**. A criação congela casos, revisões, exclusões, famílias, divisões, configuração e fontes das previsões. Revisar ou editar depois não modifica esse retrato.
2. Continue em **Casos** durante o processamento. Só existe um processamento ativo, compartilhado com as execuções nativas. Cancelamento preserva resultados finalizados; reiniciar identifica uma execução interrompida sem apagar revisões.
3. Na rodada, consulte **Famílias, divisões e exclusões**. Base sem três classes em algum treinamento é recusada antes de criar a rodada. Não há reorganização ou nova tentativa oculta. Alterações posteriores em versões ou revisões aparecem em um aviso na rodada.
4. Gere o relatório e selecione **Coorte inteira** ou **Mesmo recorte compatível para todos**. O filtro de categoria também se aplica aos resultados individuais. Consulte métricas por classe, matriz, latências e votos; exporte CSV, JSON ou HTML.
5. Para incorporar novas revisões, crie outro experimento. Um novo relatório da rodada antiga continua usando os pareceres congelados do treinamento; mudar o gabarito depois não produz uma avaliação aparentemente independente.

São elegíveis somente versões atuais, ativas, revisadas, sem pendência de critério, com parecer `equivalente`, `parcial` ou `diferente`. `Incerto` fica fora deste treinamento, identificado nas exclusões. Famílias são componentes conectados pelo grupo ou por coincidência de textos completos normalizados de referência, variantes e resposta, inclusive conexões transitivas por outros casos. A formação das famílias não usa rótulos.

A avaliação usa três divisões de `StratifiedGroupKFold`, embaralhamento e semente 42. TF-IDF de palavras e pares de palavras (até 2.000 características por campo), indicadores numéricos e escalonamento são ajustados somente no treinamento de cada divisão. Objetivo, referência, variantes e resposta são os únicos campos usados como características. IDs, categoria, proveniência, parecer proposto e justificativa humana não entram no modelo. A regressão usa L2, C=1, lbfgs, pesos balanceados, 1.000 iterações e tolerância 1e-4; falta de convergência encerra o treinamento como falha técnica. As probabilidades são **não calibradas**.

Cada previsão da logística identifica divisão, família, IDs e hash do treinamento, probabilidades e arquivo/hash do modelo. Os três modelos são específicos das divisões; não se treina um quarto modelo com a base inteira nesta etapa. `runs/<id>/artifacts/` conserva os arquivos locais `fold-*.joblib` e `index.json`. Não carregue arquivos joblib obtidos de terceiros: a bancada não oferece importação desses objetos.

As fontes do Gemma são as últimas rodadas completas de 100 casos de `teacher-v3` e `teacher-v6`, com identificadores e manifestos congelados. O resultado só é reutilizado com mesma versão e hash da entrada pedagógica. Ausência ou incompatibilidade recebe `unavailable`; falha técnica original mantém seu estado. Não há inferência adicional para preencher lacunas. A logística é prevista **fora do treinamento**; Gemma é **inferência anterior reutilizada**; votação é **decisão experimental**.

A votação exige dois votos iguais entre StudyRules, logística e Gemma v6. `Incerto`, ausência e falha não votam. Sem maioria, há `abstained`, separada de erro do aluno. Rejeição de StudyRules significa falta de correspondência binária, não prova de diferença semântica. Logística e votação apresentam informação técnica e votos; não fabricam explicações pedagógicas.

**Denominadores:** concordância considera decisões válidas; `corretas/coorte` considera todos os casos elegíveis do recorte, de modo que abstenções, indisponibilidades e falhas não viram acertos. Recall e F1 por classe também usam o suporte humano da coorte inteira, incluindo casos sem decisão. A matriz da coorte mostra essas saídas separadas. Métricas sem denominador ou sem processamento aparecem sem valor, não como evidência de qualidade zero. Tempos do Gemma são históricos das fontes; memória observada pertence ao processo atual, não inclui uma nova execução do Gemma.

O critério exploratório exige menos rejeições indevidas no recorte comum, sem aumentar aceites indevidos nesse recorte e sem reduzir corretas sobre toda a coorte elegível. Atingir esse critério não autoriza integração ao APK: são necessários novos dados de famílias ainda não usadas para orientar o desenvolvimento.

### API local adicionada

| Método e caminho | Uso |
|---|---|
| `POST /api/supervised/experiments` | Corpo `{}`; congela a base e inicia; retorna a rodada. Base insuficiente: 400; processamento ativo: 409; campos extras: 422. |
| `GET /api/supervised/experiments/{id}` | Manifesto, retrato, divisões, progresso, resultados e alterações posteriores ao retrato. |
| `POST /api/supervised/experiments/{id}/cancel` | Solicita interrupção do processo, preservando registros concluídos. |

Os endpoints anteriores continuam disponíveis. `POST /api/reports` com `run_id` reconhece a rodada supervisionada e cria outro relatório imutável. Modelos, jobs, resultados completos e revisões continuam na pasta privada `.tooling/llm-bench/`. Consulte [a decisão técnica](../docs/decisions/004-experimento-supervisionado.md) e [a verificação real](evidence/SUPERVISIONADO-2026-11-05.md).

## Pesos e variantes — protocolo `weights-v2`

Em **Execuções**, a opção **Executar pesos e variantes** executa o protocolo novo; **Criar e executar experimento** conserva o protocolo original. Pela API, envie `{"protocol":"weights-v2"}` ao mesmo `POST /api/supervised/experiments`; `{}` continua significando `supervised-v1`. Nenhuma dependência adicional é necessária.

O protocolo mantém os cinco avaliadores anteriores na mesma coorte da nova rodada e acrescenta:

| Avaliador | Alternativa fixa |
|---|---|
| `logistic_hard` | Peso individual 1,5 nos erros encontrados em previsões internas fora do treinamento; peso 1 nos demais. |
| `logistic_equivalent` | Peso individual 1,5 nos equivalentes do treinamento; peso 1 nas demais classes. |
| `rules_first` | Aceite de StudyRules nas referências/variantes cadastradas prevalece; sem aceite, conserva o estado e o parecer Gemma v6 compatível. |
| `vote_hard` | Dois votos iguais entre StudyRules, logística com pesos nas falhas e Gemma v6; sem maioria, abstenção. |

Cada divisão externa tem três divisões internas por famílias, congeladas antes do processamento. Somente os casos do treinamento externo podem fornecer erros e receber pesos. Nenhuma revisão ou falha da avaliação externa determina seu próprio peso. Na falta de classes em algum treino interno, o protocolo é recusado com diagnóstico; não tenta outra semente ou divisão. Os vocabulários e o escalonamento são ajustados separadamente em cada treinamento interno e externo.

Nas alternativas ponderadas, os pesos de balanceamento das classes são calculados pelas frequências **não ponderadas** do treinamento e fixados num dicionário. Só depois são aplicados os multiplicadores individuais. Passar simplesmente `balanced` junto com multiplicadores por classe permitiria que o balanceamento automático compensasse parte do efeito pretendido. As probabilidades continuam não calibradas e não são garantia de correção.

Os pesos 1,5 e as duas políticas foram definidos antecipadamente. Não há busca automática, escolha de vencedor ou promoção para o APK. A comparação dos nove métodos é feita na mesma rodada, evitando atribuir aos pesos diferenças causadas apenas por mudanças de coorte ou divisão entre rodadas.

São gravados 18 modelos: três externos base, nove internos para detectar erros e seis externos ponderados. Os arquivos `weights-fold-*.json` registram previsões internas, modelos internos, pesos individuais e divisões, com hashes nas previsões finais. **Pesos e previsões internas por divisão**, no relatório, permite consultar essa auditoria. Tempos de variantes/votação medem apenas a decisão sobre resultados já calculados; não representam o tempo completo de uma chamada ao Gemma.

`rules_first` usa as variantes editoriais já cadastradas; não transforma a revisão humana da própria resposta avaliada em uma lista de respostas aceitas. Não acrescenta normalizações, não expande `'s`/`'d` indiscriminadamente e não altera o código Android. O resultado tem justificativa técnica, sem fabricar explicação pedagógica ou herdar uma explicação Gemma incompatível com a decisão.

O conjunto inicial de 100 casos foi preservado. Mais **24 candidatos autorais**, AC-101 a AC-124, ficam em `data/weight_candidates.json`: oito famílias com contrastes corretos, parciais e diferentes. Em **Casos → Filtrar casos → Novos contrastes · pesos v2**, os 24 ficam reunidos; **Salvar e ir ao próximo** permanece nesse grupo. A bancada passa a disponibilizar 124 candidatos; os novos continuam sem revisão e fora do treinamento até o parecer humano. Foram elaborados a partir das falhas observadas e são desenvolvimento, não teste reservado. A API de execução nativa aceita até 300 IDs e as fontes reutilizadas são rodadas completas com pelo menos 100 casos, sempre verificando versão e entrada por caso.

O usuário esclareceu o AC-011 no chat: avaliar o sentido e aceitar “gonna”. Foi criada a versão 2 do objetivo e registrada uma revisão equivalente assistida atribuída a esse esclarecimento. A versão 1 e sua revisão permanecem intactas. A mudança de objetivo invalida a reutilização das previsões Gemma antigas nesse caso; não houve inferência silenciosa para preenchê-las.

Consulte o [protocolo definido antes da execução](../tasks/llm-pesos-v2.md), a [decisão técnica](../docs/decisions/005-pesos-internos-e-variantes.md) e os [resultados reais](evidence/PESOS-V2-2026-11-05.md).

## Campanha QLoRA local — famílias fora do treinamento

A área **Treinamento** implementa a próxima etapa. Os registros antigos permanecem disponíveis. Foram adicionados 300 candidatos autorais, sem parecer humano ou alvo aprovado automático:

| Partição | Casos | Famílias novas | IDs novos |
|---|---:|---:|---|
| Treino | 124 anteriores + 60 novos | 20 | AC-185–AC-244 |
| Validação | 60 | 20 | AC-125–AC-184 |
| Teste reservado | 180 | 60 | AC-245–AC-424 |

O teste fica fora de lotes comuns e do treinamento; a validação também não entra em novos classificadores clássicos. IDs/grupos, textos completos normalizados, `template_id` e `source_base_id` conectam famílias. Qualquer conexão entre partições recusa o retrato. A matriz autoral cobre contrações, paráfrases/registro, negação, quantidade/pessoa, tempo/ordem e omissão/forma. Os rótulos propostos precisam de conferência: não são um gabarito independente.

### Preparar o ambiente separado

Na pasta do projeto, com Python 3.12 e driver CUDA funcional:

```bash
./bench/train/setup.sh
./.tooling/llm-train-venv/bin/hf auth login
./.tooling/llm-train-venv/bin/python bench/train/prepare_model.py --download
./bench/run.sh
```

A licença deve ser aceita pelo usuário na fonte oficial. A ferramenta usa a autenticação local do Hugging Face; não coloque tokens em comandos versionados, na interface ou no chat. O download usa a revisão de `train/base.lock.json` e confere seus hashes. Para importar uma pasta já obtida oficialmente:

```bash
./.tooling/llm-train-venv/bin/python bench/train/prepare_model.py --source /caminho/da/pasta --revision SHA_OFICIAL_COMPLETO
```

`train/requirements.lock.txt` fixa as dependências do treinamento, inclusive transitivas; a bancada e as dependências Android permanecem separadas. Pesos/cache/ambiente/SQLite ficam em `.tooling/`. O arquivo `.litertlm` anterior não contém os pesos adequados para QLoRA e continua preservado.

A pré-verificação exige GPU CUDA, 5.120MiB livres de VRAM e 6.144MiB disponíveis de RAM. Em caso de memória insuficiente, feche programas que você não esteja usando e atualize o painel. Não altere os limites para apresentar uma verificação aprovada. A bancada continua permitindo revisão com o processamento indisponível.

### Ordem de uso

1. Em **Treinamento → Revisar treinamento/validação**, salve primeiro seu parecer e justificativa. Sugestões e alvos antigos ficam ocultos antes da primeira revisão da versão.
2. Escreva uma **explicação para treinamento**, até 40 palavras, específica para aquela resposta. Informe a origem e aprove explicitamente. A justificativa anterior não é copiada automaticamente. Alterar caso ou parecer invalida o alvo.
3. Corrija pendências de critério. Congele treino/validação quando houver ≥180 casos de treino, três classes e validação com 60 casos/≥20 famílias, 20 de cada classe. O retrato preserva entradas, versões, revisões, alvos, prompt e configuração.
4. Execute o teste técnico na GPU, depois treine A e B no mesmo retrato. Cada época salva adaptador, tokenizer, hashes e resultados de validação; a interface mostra perdas e acurácia. O botão **Retomar processamento** usa checkpoints completos ou reinicia o treino da mesma configuração se ainda não havia checkpoint completo. O histórico identifica a tentativa. Saídas já concluídas da avaliação não são refeitas.
5. Avalie o checkpoint mais bem classificado na validação. Confira as explicações do modelo isolado. **Fixar artefato** exige as proteções aprovadas e os dois candidatos concluídos. A seleção grava um relatório imutável.
6. Revise os casos reservados e suas explicações sem treinar com eles. Sele seu retrato e abra o teste apenas com o artefato fixado. Não é necessário terminar o teste para começar a treinar. Depois da abertura, o gabarito e o artefato não podem mudar; uma falha técnica permite retomar a mesma execução.
7. Gere relatórios CSV, JSON e HTML. Os relatórios preservam as revisões de explicações daquele momento. Novas avaliações humanas podem gerar outro relatório sem alterar o anterior.

Há até três ciclos de dados. O importador JSON em **Ampliar candidatos de treinamento** aceita até 60 casos por arquivo, IDs inéditos e ancestralidade; há espaço para mais 120 casos de treino. São candidatos sem aprovação automática. A mesma combinação de candidato/retrato não abre outro experimento; use a retomada explícita para falhas técnicas.

### Contrato e seleção

Prompt `teacher-sft-v1`, sem demonstrações e sem parecer humano nos dados enviados ao modelo. O JSON deve conter `parecer` (`equivalente`, `parcial`, `diferente`, `incerto`) e `explicacao_pt`. Geração gulosa, até 128 tokens; saídas inválidas não são reparadas. O treino usa a mesma instrução e mascara todos os tokens do prompt e padding; entradas acima de 1.024 tokens são recusadas.

QLoRA: NF4/dupla quantização, BF16 quando suportado, senão FP16; LoRA em q/k/v/o, A rank8/alpha16 e B rank4/alpha8; dropout 0,1; lr1e-4; AdamW8bit; decay0,01; batch 1/acumulação 8; clip 1; até 3 épocas; semente 42. Não há busca automática. Dois checkpoints sem melhora elegível encerram o treinamento. Checkpoints elegíveis são ordenados por acurácia, macro F1, época mais antiga e candidato.

A meta é do **Gemma ajustado isolado** no teste completo de 180 casos/≥60 famílias, 60 por classe:

- Pelo menos144 acertos, sobre todos os 180 casos.
- Até6 aceites indevidos entre 120 não equivalentes.
- Pelo menos42 acertos em cada classe.
- JSON válido em pelo menos179 casos.
- Explicações adequadas em≥90% dos acertos válidos, com todas as explicações válidas avaliadas; também é mostrada a taxa na coorte inteira.

O relatório inclui intervalos por bootstrap de famílias (2.000 reamostragens, semente 42, percentis 2,5/97,5), matriz, precisão/recall/F1, denominadores, cobertura, falhas, categorias e comparação no recorte comum. Abstenções/ausências não aumentam a acurácia. Os critérios usam estimativas pontuais; os intervalos mostram incerteza. Nenhuma previsão produz uma estimativa de qualidade ausente apresentada como zero.

Além da base e do modelo ajustado, são executados StudyRules pelo JVM atual e a composição secundária regras→QLoRA. A composição oferece justificativa técnica própria; não deve ser confundida com o modelo isolado. A rejeição de StudyRules não comprova diferença semântica.

### Persistência e recursos

Tabelas `training_*` são aditivas no SQLite da bancada. O runner compartilha a exclusão mútua com lotes LiteRT e experimentos clássicos; revisão usa conexões separadas. Revisões, alvos e avaliações de explicações têm revisão otimista contra sobrescrita entre abas. Arquivos de cada tentativa e checkpoints ficam em `training/<job-id>/` dentro da pasta de dados.

O watchdog limita cada tentativa a1 hora, observa RSS (teto6 GiB), memória do processo pelo driver (teto5,5 GiB) e reserva PyTorch. Cancelamento permite até 30 s de saída cooperativa e depois encerra somente o grupo daquele processo. Checkpoints/saídas concluídos sobrevivem. Reinício marca o processamento como interrompido. A retomada verifica hashes de checkpoint/adaptador, base, código/dependências e comparador. Uma mudança exige restaurar a versão registrada ou criar um novo experimento, sem misturar resultados.

### APIs adicionais

| Método/caminho | Função |
|---|---|
| GET/POST `/api/training/campaign` | Estado/criação idempotente da campanha |
| GET `/api/training/environment` | Pesos, GPU, RAM e pré-requisitos |
| GET `/api/training/cases?role=train\|validation\|test` | Revisão da partição, sugestões ocultas antes do parecer |
| POST `/api/cases/{id}/training-targets` | Alvo versionado e aprovação explícita |
| POST `/api/training/batches` | Adicionar candidatos somente ao treino |
| POST `/api/training/datasets` | Retrato `development` ou selo `test` |
| GET/POST `/api/training/jobs` | Consultar/iniciar `smoke`, `train` ou `evaluate` |
| GET `/api/training/jobs/{id}` | Progresso, saídas, artefatos e avaliação parcial |
| POST `/api/training/jobs/{id}/cancel` | Cancelamento cooperativo |
| POST `/api/training/jobs/{id}/resume` | Retomada explícita do mesmo registro |
| POST `/api/training/jobs/{id}/grades` | Avaliação humana da explicação da base/ajustado |
| POST `/api/training/jobs/{id}/reports` | Relatório imutável com intervalos |
| GET `/api/training/artifacts` | Adaptadores registrados |
| POST `/api/training/selection` | Fixar artefato da avaliação de validação |

Corpo de treino: `{"kind":"train","spec":{"snapshot_id":"...","candidate":"A"}}`. Avaliação: `{"kind":"evaluate","spec":{"snapshot_id":"...","artifact_id":"...","role":"validation"}}`. A seleção recebe `{"evaluation_id":"..."}`. Erros de contrato retornam400/422; conflitos de versão/processamento retornam409. As APIs e exportações antigas permanecem disponíveis.

### Verificação reproduzível

```bash
PYTHONPATH=bench OPENBLAS_NUM_THREADS=4 OMP_NUM_THREADS=4 .tooling/bench-venv/bin/python -m pytest bench/tests -q
PYTHONPATH=bench OPENBLAS_NUM_THREADS=4 OMP_NUM_THREADS=4 .tooling/llm-train-venv/bin/python bench/train/software_self_test.py
```

O segundo comando usa uma arquitetura Gemma pequena com pesos aleatórios, criada temporariamente. Verifica NF4, perda na conclusão, atualização/recarga do adaptador, checkpoint e retomada; não é inferência do Gemma oficial nem evidência de acurácia. A validação real depende dos alvos humanos e recursos livres. Consulte [o protocolo](../tasks/llm-qlora.md), [a decisão](../docs/decisions/007-qlora-e-familias-reservadas.md) e [as evidências da entrega](evidence/QLORA-2026-11-06.md).

### Gemma + Random Forest para inglês e espanhol

A estratégia oficial de correção em avaliação é `gemma-random-forest-v1`. O Gemma emite o parecer e a explicação. A floresta usa o parecer como sinal junto com características textuais da referência, das variantes e da resposta. Na política inicial, os dois precisam concordar sobre a classe. Divergências viram abstenções e falhas do Gemma permanecem falhas técnicas. Esta política é conservadora e pode reduzir a recuperação de respostas equivalentes. A aprovação no Android exige avaliação reservada por idioma e medição em aparelho.

- [PolyIdiom](https://huggingface.co/datasets/Justarandomperson/PolyIdiom) fornece referências para 18 candidatos de treino em inglês e espanhol, `AC-857` a `AC-874`. O rótulo literal/idiomático da fonte descreve o uso da expressão. O parecer sobre cada resposta contrastiva exige revisão própria.
- [Helsinki-NLP/tatoeba](https://huggingface.co/datasets/Helsinki-NLP/tatoeba) fornece 21 candidatos novos de treino em espanhol, `AC-875` a `AC-895`. A seleção usa o pacote inglês–espanhol publicado pelo OPUS e confirma o texto, o titular informado pela API e a licença de cada sentença espanhola. A referência espanhola compartilha a família da sentença inglesa já cadastrada.
- [FLORES+](https://huggingface.co/datasets/openlanguagedata/flores_plus) fornece 18 casos externos com contrastes autorais, reservados exclusivamente à avaliação. As traduções inglês–espanhol com o mesmo ID pertencem à mesma família. A amostra pública e seus pareceres propostos servem ao diagnóstico exploratório. O teste reservado do Acclivitas continua separado.

Os candidatos de treino foram inseridos como pendentes de parecer e explicação. A revisão está em **Treinamento → Campanha de inglês e espanhol → Revisar treinamento**. A receita registra revisão dos datasets, licença, autoria e hashes. Os arquivos externos e os relatórios locais ficam em `.tooling/hf-rf/`.

Para reproduzir a preparação na raiz do repositório, use a sessão local autorizada do Hugging Face para o FLORES+.

```bash
mkdir -p .tooling/hf-rf
curl -fL 'https://huggingface.co/datasets/Justarandomperson/PolyIdiom/resolve/7dfa514/train.jsonl' -o .tooling/hf-rf/poly.jsonl
curl -fL 'https://object.pouta.csc.fi/OPUS-Tatoeba/v2021-07-22/moses/en-es.txt.zip' -o .tooling/hf-rf/tatoeba.zip
for id in 2517 2753029 942405 1023611 2609 1881025 959903; do
  curl -fL "https://api.tatoeba.org/v1/sentences/$id" -o ".tooling/hf-rf/tatoeba-$id.json"
done
.tooling/llm-train-venv/bin/hf download openlanguagedata/flores_plus --repo-type dataset \
  --revision 1147e2dc59f37fbb5c22fd8478770de02cd399f9 \
  --local-dir .tooling/hf-rf/flores devtest/eng_Latn.jsonl devtest/spa_Latn.jsonl
PYTHONPATH=bench .tooling/bench-venv/bin/python bench/train/hf_candidates.py .tooling/hf-rf \
  --database .tooling/llm-bench/bench.sqlite3
```

Execute a comparação em CPU com a bancada livre de outros processamentos do Gemma. O modo de desenvolvimento recebe um retrato de treino e validação com pareceres e explicações aprovados. O modo diagnóstico usa os pareceres humanos já disponíveis no treino, com a avaliação externa proposta, e não produz um modelo distribuível. Cada execução escreve em uma pasta nova.

```bash
PYTHONPATH=bench .tooling/bench-venv/bin/python bench/train/gemma_random_forest.py \
  .tooling/llm-bench/bench.sqlite3 \
  .tooling/llm-bench/models/1325ae366d31950f137c9c357b9fa89448b176d76998180c08ceaca78bba98be.litertlm \
  .tooling/hf-rf/diagnostic-v1 --diagnostic --flores .tooling/hf-rf/flores-challenge.json
```

Para executar o modo de desenvolvimento, substitua `--diagnostic` por `--snapshot ID_DO_RETRATO`. O relatório traz as duas previsões por caso, as matrizes, o recall, os aceites indevidos e os intervalos por famílias. A avaliação humana das explicações, a exportação da floresta para o runtime Android e a verificação em aparelho são etapas de liberação do pacote.

Acrescente `--resume` para concluir apenas casos sem resultado após uma interrupção, usando a mesma pasta e os mesmos argumentos. Use `--replay` para recalcular o relatório sem nova inferência. A bancada confere os hashes do modelo, do prompt e do retrato antes das duas operações. Para comparar o prompt com exemplos de resposta, use `--prompt multilingual-examples-v2` em outra pasta.

### Piloto de omissão dependente do objetivo

O piloto compara três contratos de saída sobre os mesmos 12 casos de inglês revisados. O modo de rótulo usa uma string JSON restrita aos quatro pareceres e registra o resultado sem explicação. É um diagnóstico de desenvolvimento. A avaliação da explicação e a validação em espanhol exigem coortes revisadas próprias.

```bash
PYTHONPATH=bench .tooling/bench-venv/bin/python bench/train/omission_pilot.py \
  .tooling/hf-rf/diagnostic-v1 .tooling/hf-rf/prompt-examples-smoke-v2 \
  .tooling/llm-bench/models/1325ae366d31950f137c9c357b9fa89448b176d76998180c08ceaca78bba98be.litertlm \
  .tooling/hf-rf/omission-pilot-v1
```

Os casos AC-896 a AC-907 são pares autorais derivados de referências Tatoeba já cadastradas. Em cada par, a mesma resposta é avaliada contra um objetivo restrito e um objetivo que exige a informação omitida. O importador conserva a proveniência e a família e recusa vínculos com validação ou teste. Use `--import-cases` para adicionar os candidatos à partição de treino como pendentes de revisão.

```bash
PYTHONPATH=bench .tooling/bench-venv/bin/python bench/train/build_omission_candidates.py \
  .tooling/llm-bench/bench.sqlite3 .tooling/hf-rf/omission-candidates.json --import-cases
```
