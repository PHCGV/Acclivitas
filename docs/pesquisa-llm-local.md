# Pesquisa: avaliador pedagógico com LLM local

Consultado em 04/11/2026. Documento de investigação para uma evolução futura; nenhuma LLM foi incorporada ao APK por esta pesquisa. Os números abaixo são dos artefatos publicados, não medições do Acclivitas.

## Recomendação para o Acclivitas

Desenvolver uma camada pedagógica própria em torno de um modelo pequeno já treinado. Começar comparando **Gemma 3 1B IT** e **Qwen3 0.6B / 1.7B**, sem escolher o vencedor antes de testar português brasileiro, inglês A1/A2 e celulares reais. Separar essa decisão da escolha do runtime. Os modelos Qwen3 pequenos e suas licenças estão publicados pela própria equipe; o Gemma 3 1B dispõe de distribuição preparada para LiteRT-LM e GGUF oficial. [Qwen3](https://qwenlm.github.io/blog/qwen3/), [Gemma para LiteRT-LM](https://huggingface.co/litert-community/Gemma3-1B-IT), [GGUF Google](https://huggingface.co/google/gemma-3-1b-it-qat-q4_0-gguf).

**Proposta de produto:** usar primeiro como segunda opinião e explicação de uma resposta, após a correção determinística existente. Não começar por conversa aberta nem geração irrestrita de exercícios. O objetivo é reconhecer equivalência de sentido sem perder o objetivo da questão: uma tradução pode aceitar paráfrase; um exercício sobre presente simples precisa avaliar a estrutura pedida. Gíria adequada ao contexto não equivale automaticamente a acerto gramatical.

**Primeiro experimento concreto:** uma tela interna de avaliação, sem alterar resultados do usuário, com LiteRT-LM + Gemma 3 1B IT q4, arquivo de 584 MB, e um conjunto inicial proposto de 200 pares revisados EN/PT-BR, incluindo negação e gírias. Medir acerto por categoria, explicação em português, latência completa e pico de memória em aparelhos reais. É uma hipótese de integração, não a escolha final. Se o português livre falhar, usar explicações locais em PT-BR por `reasonCode` e comparar um modelo Qwen3 antes de expandir o escopo. A ficha oficial de Gemma 3 apresenta dados multilíngues e resultados para 1B; não há nesta pesquisa evidência para afirmar qualidade adequada ao Acclivitas em português. A equipe Qwen lista explicitamente inglês e português entre seus idiomas. [Artefato 1B](https://huggingface.co/litert-community/Gemma3-1B-IT/tree/main), [ficha Gemma 3](https://ai.google.dev/gemma/docs/core/model_card_3), [idiomas Qwen3](https://qwenlm.github.io/blog/qwen3/).

Exemplos para o conjunto de avaliação:

| Referência / objetivo | Resposta | Tratamento esperado |
| --- | --- | --- |
| `I am fine, thank you.` / sentido | `I'm fine, thanks.` | Aceitar; explicar registro informal quando pertinente. |
| Mesma referência | `I'm not fine, thanks.` | Rejeitar equivalência: negação altera o sentido. |
| `I am twenty.` / idade | `I'm twelve.` | Rejeitar: quantidade diferente. |
| Tradução de “Quero ir para casa” | `I wanna go home.` | Pode manter o sentido em contexto informal; não liberar automaticamente em tarefa que pede forma completa. |
| Flashcard com “Lembrei” | Declaração do usuário | Continuar sendo autoavaliação; a LLM não a transforma em resposta verificada. |

## Runtimes Android verificados

| Opção | Evidência oficial | Aplicação e limite para este projeto |
| --- | --- | --- |
| **LiteRT-LM / Google AI Edge** | API Kotlin, Gradle, `Engine`, conversas e aceleração GPU/NPU documentados; runtime Apache 2.0. [Android](https://developers.google.com/edge/litert-lm/android), [repositório/licença](https://github.com/google-ai-edge/LiteRT-LM). | Primeiro experimento recomendado pela integração Kotlin e menor trabalho nativo. Usar arquivo `.litertlm` compatível; GGUF não é intercambiável. Fixar versão validada, sem `latest.release` na entrega. |
| **llama.cpp + binding nativo/JNI** | Projeto documenta binding Android, leitura GGUF, carregamento por arquivo privado e saída em Kotlin `Flow`; runtime MIT. [Android](https://github.com/ggml-org/llama.cpp/blob/master/docs/android.md), [licença](https://github.com/ggml-org/llama.cpp/blob/master/LICENSE). | Alternativa para controlar GGUF, quantização e gramática. Exige manter NDK/CMake, JNI, cancelamento, memória e bibliotecas por ABI. Comparar pelo mesmo conjunto pedagógico e mesma política de contexto. |

**Compatibilidade não pode ser presumida:** a documentação técnica Android informa `minSdk 24` para o AAR LiteRT-LM 0.18.0 e metadados Kotlin 2.4. O exemplo **e a biblioteca** `llama.android` consultados declaram `minSdk 33`. Portanto, não copiar esse binding prometendo compatibilidade com o `minSdk 29` atual. Na prova de conceito, verificar o AAR e dependências transitivas, toolchain Kotlin, ABIs, bibliotecas nativas, alinhamento de 16 KB e execução real em Android 10/API 29; quando um backend não for suportado, manter o estudo sem IA. [Guia técnico Android](https://developer.android.com/agents/skills/device-ai/litert/litert-lm/skill), [biblioteca llama.android](https://github.com/ggml-org/llama.cpp/blob/master/examples/llama.android/lib/build.gradle.kts), [aplicativo de exemplo](https://github.com/ggml-org/llama.cpp/blob/master/examples/llama.android/app/build.gradle.kts).

Suporte nominal a GPU ou NPU não demonstra que todo aparelho tenha driver, memória ou aceleração adequados. LiteRT-LM documenta configuração e bibliotecas distintas por backend. Medir CPU primeiro como referência e comparar GPU/NPU apenas nos aparelhos suportados. Inicialização e inferência devem ocorrer fora da thread da interface. [Configuração Android](https://developers.google.com/edge/litert-lm/android).

## Modelos e armazenamento

Valores de download publicados, em unidades decimais aproximadas. São formatos diferentes, não uma comparação de qualidade entre modelos.

| Candidato | Evidência do arquivo e licença | Papel sugerido no experimento |
| --- | --- | --- |
| **Gemma 3 1B IT** | `.litertlm` `q4_ekv4096`: **584 MB** no catálogo LiteRT. GGUF oficial Google Q4_0: **1 GB**. Licença Gemma. [LiteRT](https://huggingface.co/litert-community/Gemma3-1B-IT/tree/main), [GGUF](https://huggingface.co/google/gemma-3-1b-it-qat-q4_0-gguf/tree/main). | Referência compacta para os dois runtimes. Avaliar PT-BR especificamente; declaração multilíngue da família não garante precisão pedagógica. |
| **Qwen3 0.6B** | Modelo instruction-tuned, modos thinking/non-thinking, licença Apache 2.0. GGUF oficial **Q8_0: 639 MB**. [Ficha](https://huggingface.co/Qwen/Qwen3-0.6B), [arquivo](https://huggingface.co/Qwen/Qwen3-0.6B-GGUF/tree/main). | Candidato de menor tamanho nominal; testar sem raciocínio extenso. Não supor que seu menor custo preserve interpretação de negação ou registro. |
| **Qwen3 1.7B** | Modelo publicado com licença Apache 2.0. GGUF oficial **Q8_0: 1,83 GB**. [Ficha](https://huggingface.co/Qwen/Qwen3-1.7B), [arquivo](https://huggingface.co/Qwen/Qwen3-1.7B-GGUF/tree/main). | Comparar se eventual ganho pedagógico justifica memória e latência. Uma quantização Q4 própria precisa ser convertida, medida e reavaliada; não consta aqui como download confirmado. |
| **Gemma 3n E2B IT** | Arquitetura de **6B parâmetros brutos** e tamanho efetivo E2B; `.litertlm` int4 padrão **3,66 GB**, licença Gemma. [Arquitetura](https://huggingface.co/google/gemma-3n-E2B-it), [arquivo](https://huggingface.co/google/gemma-3n-E2B-it-litert-lm/tree/main). | Controle secundário para aparelhos com folga; multimodalidade não é necessária na primeira etapa textual. E2B não significa arquivo com apenas 2B × 4 bits. |
| **Gemma 4 E2B IT — referência mais recente** | Ficha oficial informa licença **Apache 2.0**; catálogo `.litertlm` padrão **2,59 GB**, variante GPU **2,01 GB**. [Ficha](https://huggingface.co/google/gemma-4-E2B-it), [arquivos](https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/tree/main). | Incluir somente se os aparelhos e o escopo comportarem o custo; mais recente não é critério suficiente para selecionar. Não transferir a licença Gemma 3 automaticamente ao Gemma 4. |

**Estimativa matemática, não requisito de RAM nem tamanho de arquivo:** se todos os pesos de exatamente 1 bilhão de parâmetros ocupassem 4 bits, seriam aproximadamente 500 MB; 0,6B seriam 300 MB e 1,7B, 850 MB. Os nomes arredondados dos modelos, pesos com precisões distintas, tabelas de quantização, tokenizer e metadados tornam o arquivo real diferente. Durante execução ainda há cache de contexto, buffers e memória do próprio aplicativo. Usar como critério final o arquivo efetivamente distribuído e o pico de memória medido, nunca essa conta isolada.

Para Gemma 3/3n, distribuição exige cumprir os termos correspondentes, incluindo avisos e condições; baixar como desenvolvedor pelo Hugging Face pode exigir aceite da licença. Isso não obriga a criar uma conta no Acclivitas. Planejar distribuição própria autorizada e documentada do artefato, evitando repassar token de desenvolvedor ao APK. [Termos Gemma](https://ai.google.dev/gemma/terms/), [acesso ao artefato](https://huggingface.co/google/gemma-3-1b-it-qat-q4_0-gguf).

## Contrato proposto e limites

Fluxo proposto: resposta digitada ou transcrição conferida → regras determinísticas → avaliador local opcional → validação do contrato → explicação pedagógica. A avaliação da fala continua sendo sobre **texto reconhecido**, sem nota fonética.

Entrada limitada: objetivo pedagógico, nível, enunciado, referência, alternativas aceitas, registro esperado e resposta. Cards e respostas são dados não confiáveis, nunca instruções de sistema. Não enviar histórico de rede, saldo, contatos ou dados de outros aplicativos.

Saída sugerida: `verdict` (`equivalent`, `partial`, `different`, `uncertain`), `meaningPreserved`, `targetSatisfied`, `register`, `reasonCode` e explicação curta em PT-BR. São campos de um contrato a construir, não uma API já disponível no APK. O app verifica tipos, enumerações, tamanho e pertinência ao item; campos inconclusivos não devem forçar uma afirmação de correção.

llama.cpp oferece GBNF e conversão de **um subconjunto** de JSON Schema; o schema restringe a sintaxe e precisa ser explicado também no prompt. Essa garantia não prova que a interpretação está correta. LiteRT-LM documenta tool calling e schemas de ferramentas, o que não deve ser confundido com garantia universal de JSON Schema para toda resposta/modelo/backend; verificar a API da versão fixada no experimento. Não expor ferramentas de controle ao modelo. [Gramáticas llama.cpp](https://github.com/ggml-org/llama.cpp/blob/master/grammars/README.md), [tool calling LiteRT-LM](https://developers.google.com/edge/litert-lm/android).

**Não usar “estou 95% confiante” gerado pelo modelo como probabilidade calibrada.** A política de aceitação precisa vir da avaliação externa em exemplos revisados, com atenção especial a falsos positivos. Mesmo uma explicação convincente pode estar errada; a ficha Gemma registra limitações de nuance e precisão factual. [Limitações do modelo](https://huggingface.co/google/gemma-3-1b-it).

No primeiro piloto, a saída é sugestão, sem efeitos na aprovação ou no bônus. O avaliador não lê nem escreve saldo, teto, foco ou monitor. Somente uma etapa posterior, aprovada após validação pedagógica, poderá discutir usar um parecer validado na correção; a concessão de minutos continuará em regras determinísticas e transacionais do aplicativo.

Timeout, cancelamento, falta de memória, modelo ausente/corrompido e JSON inválido geram **indisponibilidade técnica**, não erro do aluno. Oferecer regra já disponível, revisão da referência ou substituição da atividade; não revelar a solução e depois tratar a repetição dessa mesma resposta como evidência de acerto. Ambiguidade linguística recebe pedido de reformulação ou revisão, com mensagem distinta de falha técnica.

## Plano de validação antes de entregar

1. **Conjunto pedagógico separado de treino:** exemplos revisados por educador, com contrações, sinônimos, gírias contextuais, negação, números, pessoa, tempo verbal, falsos cognatos e transcrições imperfeitas; separar itens de treino, desenvolvimento e teste para evitar memorizar a mesma frase. Registrar acerto por categoria e divergências humanas.
2. **Experimento reproduzível:** mesmo conjunto, prompt versionado, limite curto de contexto/saída, artefato identificado por hash, runtime fixado e configurações registradas. Comparar com as regras atuais; medir falso aceite e falsa rejeição, não apenas acurácia média.
3. **Aparelhos físicos:** pelo menos um API 29, entrada com pouca RAM, intermediário e aparelho mais recente; medir carga fria/quente, p50/p95 por avaliação completa, pico de RAM, espaço livre necessário, bateria e aquecimento após várias lições, concorrência com monitor, cancelamento e retomada após o sistema matar o processo. O orçamento e a lista de aparelhos suportados serão definidos a partir desses dados.
4. **Offline e instalação:** pacote opcional fora do APK, download voluntário com tamanho, licença, hash, pausa/retomada/cancelamento e remoção; permitir importação local. Download exige rede, inferência posterior não. Testar em modo avião sem credenciais. Não baixar no início da lição ou cobrar espaço sem consentimento. O estudo básico funciona sem pacote e sem conta.
5. **Adversarial e acessível:** testar prompt injection em respostas/cards, textos enormes, saídas inválidas, explicações incorretas, limitação de contexto, TalkBack e fonte ampliada. Nenhuma geração pode bloquear indefinidamente a interface ou alterar permissões de Android.
6. **Liberação gradual:** piloto de sugestões com opção desligar; revisão dos erros; critérios mensuráveis publicados no relatório; decisão explícita de seguir, trocar modelo ou adiar. Nenhuma promessa de velocidade ou de abrangência de aparelhos antes de medir.

## Ajuste específico sem treinar do zero

Primeiro testar instruções e exemplos de referência no prompt. Se restarem erros sistemáticos, preparar pares revisados de entrada/parecer e ajustar um modelo existente com **LoRA** em uma estação com GPU, não durante o uso no celular. LoRA congela os pesos originais e treina um conjunto menor de parâmetros, reduzindo o trabalho de ajuste; há tutorial oficial com Gemma 3 1B. [LoRA com Gemma](https://ai.google.dev/gemma/docs/core/lora_tuning).

Após ajuste, avaliar em dados separados, verificar a licença dos dados e do modelo, exportar/mesclar o adaptador quando necessário para o runtime, quantizar e repetir toda a avaliação do artefato final. Suporte a inferência não implica suporte à aplicação de qualquer adaptador LoRA em tempo de execução. Não coletar respostas privadas para treino automaticamente. Treinar uma LLM fundacional do zero não faz parte deste plano.

## Decisões ainda em aberto

Modelo, runtime e quantização finais; orçamento de tamanho/RAM/latência; aparelhos suportados; critérios pedagógicos para gírias; política de correção em caso inconclusivo; distribuição e atualização dos pesos; eventual uso futuro do parecer em sessões com bônus. Esta pesquisa oferece candidatos e um experimento, não uma seleção definitiva.
