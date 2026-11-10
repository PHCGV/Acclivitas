# ADR-005: Pesos obtidos dentro do treinamento e prioridade às variantes

Status: aceita e implementada em 05/11/2026. Complementa ADR-004; o protocolo original continua disponível.

O usuário solicitou o próximo experimento após discutir maior peso às falhas. O experimento anterior mostrou trocas importantes entre rejeições e aceites indevidos; usar seus erros externos diretamente para escolher pesos e divulgar a mesma avaliação como independente introduziria seleção baseada no resultado.

O protocolo `weights-v2` usa alternativas fixas, definidas em `tasks/llm-pesos-v2.md` antes da execução: peso 1,5 nos equivalentes e peso 1,5 nos erros da logística base encontrados em três divisões internas por famílias. Cada treinamento interno está totalmente contido no treinamento externo. As previsões dos nove modelos internos identificam dificuldade apenas nos casos que podem entrar naquele treinamento externo. Não é treinamento do Gemma nem implementação de AdaBoost.

Para não cancelar o peso extra por classe ao reequilibrar frequências ponderadas, as alternativas fixam o balanceamento pelas frequências não ponderadas do próprio treino e depois aplicam os multiplicadores individuais. Os pesos efetivos, modelos, divisões e hashes ficam auditáveis; nenhum peso é escolhido usando as respostas externas.

Acrescentamos `rules_first`: um aceite determinístico nas variantes cadastradas prevalece; sem ele, o fluxo mantém o Gemma v6 compatível. A rejeição binária não comprova diferença semântica. A decisão não consulta o parecer humano da resposta avaliada nem cria uma lista de exceções com os erros da avaliação. O fluxo oferece justificativa técnica e não copia uma explicação Gemma contraditória.

Os nove avaliadores compartilham a coorte e divisões externas da mesma rodada. Mantemos relatórios congelados, abstenções no denominador e o runner único. Evitamos busca automática de pesos, um segundo agendador, alterações Android e novo download. A tentativa de ponderar votos também fica para outra hipótese: esta rodada mede as alternativas especificadas, sem selecionar um vencedor operacional.

O usuário resolveu explicitamente o conflito de AC-011: avaliar sentido e aceitar gonna. Nova versão e revisão assistida preservam o registro original; a entrada nova não herda inferências antigas. Os 24 contrastes autorais adicionais ficam pendentes de revisão humana, fora do treino. São desenvolvimento; generalização exige novas famílias independentes.
