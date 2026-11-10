# ADR-003 — Escolha de saldo, fala opcional e variantes de inglês

Status: aceita. Data: 04/11/2026. Versão: 0.5.0.

O usuário escolheu explicitamente permitir bônus com saldo disponível, mantendo o teto de seis. Também pediu uma atividade alternativa quando não puder falar, reconhecimento de contrações e uma evolução futura com LLM local.

## Decisão

Antes de iniciar trilha, revisão, baralho ou atalho legado, apresentar **Contar para o saldo** e **Só estudar**. Persistir a escolha na tentativa. Cinco atividades e pelo menos quatro resultados positivos continuam necessários; o teto é compartilhado pelas fontes. O modo Normal mantém seis bônus/dia; Demonstração mantém seis até reiniciar. Foco e autorização de retorno são revalidados independentemente do bônus. Tentativas anteriores mantêm `rewardEligible` congelado e não recebem bônus retroativo.

Persistir também se a sessão permite fala. Sem permissão, sem reconhecedor local ou com a escolha de não falar, converter SPEAK em uma lacuna da frase, conservando ID, explicação, cinco atividades e elegibilidade. Uma falha durante a fala pode fazer a mesma troca apenas na atividade atual ainda não respondida; não cria resposta, erro, crédito nem progresso. Gravação exige toque explícito. A transcrição final é conferida antes de enviar e não produz nota fonética. Não usar reconhecedor remoto nem baixar modelo automaticamente.

A correção do curso usa uma tabela pequena de contrações não ambíguas, normaliza apóstrofo tipográfico e vírgulas fora de números. Preserva negações, acentos, números e palavras. `I'm fine thank you` e `I am fine, thank you.` são equivalentes. `I'm fine, thanks.` é uma alternativa explícita do exemplo, com nota de informalidade. Formas ambíguas como `he's` e expressões como `gonna`, `wanna` ou gírias regionais não são expandidas genericamente. Em baralhos importados, continuam valendo as alternativas cadastradas pelo usuário; não aplicar regras de inglês a baralhos de outros idiomas.

Room 5 acrescenta `countForBalance` e `speakingAllowed` em tentativas, `themeMode` e `soundEffects` em configurações. A migração preserva snapshots, respostas e elegibilidade. Tema/som são preferências globais, separados dos modos de tempo e da identidade local. O aplicativo continua offline e sem conta.

Sons breves são PCM autoral gerado por script, reproduzidos com SoundPool. Um controle global respeita modo silencioso/vibração, Não perturbe e volume de sistema; interrompe efeitos enquanto há voz. Nenhuma dependência nova de áudio ou de IA foi adicionada.

## Evolução

A interpretação contextual com LLM local está registrada como **P1 da próxima etapa de aprendizagem**, com critérios de aceitação em [evoluções](../evolucoes.md). Não faz parte deste APK. A regra determinística cobre o exemplo solicitado sem aumentar tamanho, uso de memória ou tempo de correção por inferência.
