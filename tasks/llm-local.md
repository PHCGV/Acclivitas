# Plano de integração — Avaliador local de respostas

Status: integração Android futura; bancada experimental implementada com Gemma 3 1B/LiteRT-LM. Atualizado em 04/11/2026. Prioridade P1 da etapa de aprendizagem, após a preferência de minutos por lição.

## Objetivo

Aceitar paráfrases, contrações e linguagem informal que preservem o sentido **e o objetivo pedagógico da questão**, explicando diferenças em português. Não construir uma LLM do zero nesta etapa. Começar com um modelo pequeno já treinado, instruções específicas e referências locais. Ajuste fino é uma opção posterior se os resultados medidos justificarem.

Um exercício de tradução pode aceitar uma paráfrase informal; um exercício que pede a forma completa de uma contração deve continuar exigindo a forma completa. Semelhança de sentido não basta em todos os tipos de questão. Negação, pessoa, tempo verbal, quantidades e registro solicitado são critérios de correção.

As comparações e fontes para escolher o primeiro experimento ficam em [pesquisa técnica](../docs/pesquisa-llm-local.md). O primeiro experimento selecionado usa Gemma 3 1B/LiteRT-LM exclusivamente na bancada; a escolha Android depende dos resultados.

## Fluxo proposto

1. **Correção existente:** manter alternativas, contrações e respostas cadastradas. Uma correspondência explícita pode ser aceita sem carregar modelo. Ausência de correspondência textual não prova que o sentido esteja errado.
2. **Consulta pedagógica:** quando pertinente, fornecer à LLM apenas enunciado, objetivo da questão, idioma, nível, referência/alternativas, nota de registro e resposta do aluno. Cards e respostas são dados delimitados, nunca instruções do sistema.
3. **Resposta limitada:** obter `equivalente`, `parcial`, `diferente` ou `incerto`, mais uma justificativa curta em português e indicação de registro. Validar formato, valores e tamanho. A confiança declarada pelo modelo não é um limiar de qualidade confiável por si só.
4. **Decisão do aplicativo:** mostrar referência e explicação. Na fase inicial a LLM só sugere feedback, sem mudar nota/bônus. Depois da validação pedagógica, definir quais decisões poderão contribuir para uma resposta verificada. Modelo, prompt, política e resultado devem ser identificados no snapshot da sessão.
5. **Falhas:** modelo ausente, saída inválida, pouca memória, cancelamento, demora ou incerteza não são resposta incorreta. Manter estudo por regras ou oferecer outra atividade antes de registrar uma nota. Não converter lembranças autoavaliadas em respostas verificadas.

Apenas o mecanismo determinístico de tempo concede bônus após avaliar a sessão elegível. A LLM não terá acesso a saldo, permissões, monitoramento, aplicativos selecionados ou ferramentas externas. A regra futura de 10/15 minutos por lição é independente da IA.

## Integração Android proposta

- Criar uma interface pequena de avaliação de texto, separando a política pedagógica do adaptador Android do runtime. Evitar dependências Android no módulo puro de regras.
- Executar inferência fora da thread principal, com cancelamento, limite de contexto e uma consulta por vez. Carregar modelo apenas quando necessário e liberar recursos quando o aplicativo não precisar deles.
- Manter apenas o contexto da questão atual; não precisa de histórico de chat, memória do usuário, banco vetorial ou acesso a todo o baralho para esta primeira versão.
- Oferecer instalação voluntária de modelo fora do APK, mostrando tamanho real, compatibilidade e progresso/cancelamento. Verificar versão e integridade; respeitar licença e condições de distribuição do artefato. Depois de instalado, o uso não deve precisar de internet ou conta.
- Quem não instalar ou tiver aparelho incompatível continua usando o curso e as regras atuais. Preservar Android mínimo 29 do aplicativo; dependências opcionais com mínimo superior precisam de outro adaptador/variante ou devem ser descartadas.
- Fala continua usando reconhecimento de voz local separado: gravação por toque, transcrição conferida e só então avaliação de texto. Uma LLM de texto não resolve acesso ao microfone nem oferece nota fonética.

## Etapas e critérios

1. **Conjunto pedagógico:** preparar um lote piloto de respostas revisadas, com equivalentes e não equivalentes, negação, tempo verbal, números, registro e ambiguidades. Separar treino/ajuste e avaliação por frases/unidades para não medir memorização do próprio conjunto.

   Material inicial: [roteiro e planilha de comparação](../docs/avaliacao-comparativa.md), com 20 casos propostos para revisão humana e campos de execução ainda vazios.
2. **Experimento técnico:** comparar candidatos pequenos quantizados em aparelhos reais. Medir instalação, RAM de pico, latência inicial e por questão, qualidade de português/inglês, consumo térmico/bateria e erro por tipo de atividade. Não estimar RAM apenas pelo tamanho dos pesos.
3. **Protótipo de feedback:** integrar a um pequeno conjunto de questões do curso, com a função de sugestões. Não começar por qualquer idioma/baralho arbitrário nem por ranking ou crédito automático.
4. **Ajuste opcional:** se instruções e exemplos não bastarem, avaliar ajuste fino leve com pares revisados. Verificar se o runtime escolhido aceita o modelo/quantização e eventual adaptador resultante. Revalidar a versão ajustada em dados não usados no ajuste.
5. **Liberação gradual:** manter uma política versionada e testes de regressão. Medir separadamente aceitação indevida, rejeição indevida e abstenção; definir critérios de aprovação antes de permitir participação na nota. Não prometer 100% de acerto ou desempenho idêntico em todos os aparelhos.

Atualização: o arquivo Gemma fornecido em Downloads foi importado e executado na CPU deste computador. A [bancada local](../bench/README.md) contém 100 candidatos e a [evidência técnica](../bench/evidence/VERIFICACAO.md) registra o lote real. Não houve treinamento, incorporação ao APK ou teste em telefone. O APK 0.5.0 permanece inalterado.
