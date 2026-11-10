# Próxima implementação — Tempo configurável por lição

Status: requisito confirmado, implementação pendente. Data: 04/11/2026.

## Regra solicitada

- Uma recompensa corresponde à **lição de cinco questões**, aprovada com pelo menos quatro resultados positivos. Não conceder 10/15 minutos por questão.
- O valor deve ser **no mínimo 10 minutos**, escolhido pelo usuário ao iniciar o aplicativo/configurar a experiência. Exemplos dados: 10 e 15 minutos.
- Apresentar na futura criação de conta, com a mesma configuração disponível para quem continua sem conta. Não tornar login dependência desta melhoria.
- Preservar a escolha por sessão Contar para o saldo / Só estudar. É permitido ganhar com saldo disponível. Permanecem seis bônus compartilhados no período e foco independente do crédito.

O APK 0.5.0 ainda usa 5 minutos no modo Normal e 30 segundos na Demonstração. Esta anotação não altera o APK entregue. A nova política substituirá o valor de 5 minutos quando implementada; não muda retroativamente tentativas anteriores.

## Experiência proposta

Na apresentação inicial, após a escolha de nível, adicionar a pergunta **Quanto tempo você quer conquistar por lição?**. Mostrar 10 e 15 minutos e a explicação **Uma lição tem cinco questões. Com pelo menos quatro resultados positivos, você recebe o tempo escolhido se optar por contar para o saldo.**

Confirmar a política de valores personalizados antes de implementar: mínimo 10 já está definido; não há limite superior aprovado. A preferência poderá ser editada na engrenagem do cartão de saldo. Mostrar o valor atual no diálogo antes da sessão e no resultado. A conta futura poderá sincronizar a preferência se houver consentimento; isso não implica sincronizar o saldo ou permitir créditos duplicados entre aparelhos.

## Implementação proposta

1. **Domínio:** retirar o bônus Normal fixo de `Profile.bonusMs`. Fazer o cálculo receber o valor congelado na sessão, validar mínimo e limite definido, e manter a concessão única/transacional e o teto de seis.
2. **Persistência:** acrescentar preferência de minutos e valor prometido na tentativa. Definir migração preservando saldo, geração, teto, histórico, tentativas pendentes e recompensa antiga congelada. Quem atualiza escolhe o novo valor para sessões futuras, sem apagar dados ou reiniciar o onboarding completo.
3. **Interface:** configurar na primeira experiência e nas configurações de tempo, com exibição consistente no diálogo, na lição, no resultado, na restrição e no histórico. A cota diária inicial permanece um controle separado.
4. **Demonstração:** decidir explicitamente se haverá recompensa simulada acelerada ou se deve reproduzir o valor real; não aplicar silenciosamente a exceção antiga de 30 segundos à nova regra.
5. **Regressão:** aprovar 4/5 e reprovar 3/5; 10 e 15 minutos; saldo positivo e zero; Só estudar; foco ativo; seis/sétimo bônus; troca de valor durante a lição; reinício do processo; concorrência entre fontes; retorno único; migrações e tentativas antigas.

Critérios: alterar minutos não pode gerar crédito sozinho, renovar cota nem zerar a contagem de bônus. Reabrir o resultado não concede de novo. Um valor inválido não pode ser salvo. O mecanismo de tempo continua independente de qualquer LLM.
