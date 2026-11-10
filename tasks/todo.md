# Tarefas: MVP de idiomas e controle de redes sociais

Planejamento apenas. As tarefas ainda não foram executadas. A plataforma e os nomes dos arquivos de implementação serão definidos após a prova técnica. Os escopos abaixo são entregas pequenas; subdividir qualquer tarefa que ultrapasse uma sessão focada.

## Etapa 1 — Validar o problema e a tecnologia

- [ ] T1. Entrevistar o público e registrar hipóteses.
  - Aceite: 10–15 entrevistas; distribuição de aparelhos identificada; principais objeções e critérios de sucesso registrados.
  - Verificação: conferir notas anonimizadas e decisões sustentadas pelos relatos.
  - Dependências: nenhuma. Escopo: pesquisa, sessões individuais.
- [ ] T2. Fazer a prova de restrição e liberação no iPhone.
  - Aceite: autorização, seleção e ciclo restringir/liberar/restringir demonstrados em aparelho; caminho ao quiz validado; requisitos de distribuição registrados.
  - Verificação: repetir o ciclo com app de estudos fechado e registrar atraso e limitações.
  - Dependências: nenhuma. Escopo: experimento descartável, dividir configuração e experimento se necessário.
- [ ] T3. Fazer a prova de medição e restrição no Android.
  - Aceite: mecanismo proposto demonstrado em aparelho real; permissões justificadas; caminho de publicação e riscos documentados.
  - Verificação: alternar apps e testar segundo plano; confrontar uso de APIs com a política oficial.
  - Dependências: nenhuma. Escopo: experimento descartável, dividir por mecanismo se necessário.
- [ ] T4. Escolher uma plataforma e fechar regras do piloto.
  - Aceite: escolha fundamentada em público e resultados técnicos; tolerância do bloqueio definida; cotas, bônus e foco sem conflitos.
  - Verificação: percorrer exemplos de saldo, teto diário e horários; registrar casos inviáveis.
  - Dependências: T1–T3. Escopo: documento de decisão.

### Checkpoint 1

- [ ] Existe caminho técnico aceitável e hipótese de distribuição verificável.
- [ ] Limitações que afetam a promessa estão explícitas.
- [ ] Reavaliar a proposta caso nenhuma plataforma passe.

## Etapa 2 — Validar experiência e aprendizagem

- [ ] T5. Prototipar configuração, restrição, quiz e resultado.
  - Aceite: fluxo navegável; falha no quiz e falta de permissão representadas; 5–8 usuários compreendem o próximo passo.
  - Verificação: teste de tarefas sem conduzir respostas; registrar pontos de confusão.
  - Dependências: T4. Escopo: protótipo sem integração.
- [ ] T6. Criar e revisar um lote piloto de 50 questões.
  - Aceite: cada questão tem objetivo e justificativa; cobre revisão e conteúdo novo; revisor aprova alternativas e respostas.
  - Verificação: revisão pedagógica e simulação de quizzes por objetivo.
  - Dependências: T1, T4. Escopo: repetir em lotes até aproximadamente 300 questões.
- [ ] T7. Detalhar exemplos de aprovação, erro e revisão.
  - Aceite: regra 4/5 definida; nova tentativa não repete apenas respostas decoradas; falhas consecutivas geram apoio e ajuste de dificuldade.
  - Verificação: simular iniciante com acertos altos, intermediários e baixos, sem exigir resposta cronometrada.
  - Dependências: T5–T6. Escopo: regras com exemplos.

### Checkpoint 2

- [ ] Usuários entendem saldo compartilhado e bônus limitado.
- [ ] Conteúdo piloto revisado e fluxo de erro compreensível.
- [ ] Regras de aprendizagem e critérios de sucesso prontos para implementação.

## Etapa 3 — Construir o ciclo completo em incrementos

- [ ] T8. Permitir selecionar apps e aplicar uma cota fixa.
  - Aceite: seleção e cota persistem; medição respeita apps escolhidos; restrição ocorre na tolerância definida em T4.
  - Verificação: consumir a cota alternando dois apps e repetir após reabrir o app de estudos.
  - Dependências: T4–T5. Escopo: primeira fatia funcional na plataforma escolhida.
- [ ] T9. Oferecer quiz local com correção.
  - Aceite: cinco questões respondíveis offline; resultado correto; explicações e novas tentativas disponíveis.
  - Verificação: percorrer 0, 3, 4 e 5 acertos e interrupção de sessão.
  - Dependências: T6–T7. Escopo: uma sessão de aprendizagem completa.
- [ ] T10. Conceder bônus e voltar a restringir.
  - Aceite: aprovação elegível concede exatamente cinco minutos uma vez; consumo reaplica restrição; teto de seis concessões é respeitado.
  - Verificação: repetir submissão, reabrir resultado e consumir saldo entre apps; verificar que reprovação não concede tempo.
  - Dependências: T8–T9. Escopo: conexão entre quiz e restrição.
- [ ] T11. Preservar o compromisso após interrupções.
  - Aceite: saldo persiste após reinício; mudança de dia segue política definida; alteração de relógio não gera crédito indevido conhecido.
  - Verificação: testes direcionados de persistência e transição de dia em dispositivo real.
  - Dependências: T10. Escopo: estado e ciclo diário.
- [ ] T12. Configurar uma janela diária de foco.
  - Aceite: saldo não remove foco ativo; o fim do foco respeita saldo; horários persistem.
  - Verificação: ganhar bônus durante foco e atravessar início/fim da janela com app fechado.
  - Dependências: T11. Escopo: uma janela, sem agenda semanal complexa.

### Checkpoint 3

- [ ] Ciclo de uso → restrição → aprendizagem → bônus → restrição funciona em aparelho real.
- [ ] Nenhuma concessão duplicada conhecida.
- [ ] Reinício e horário de foco não anulam o compromisso por erro do produto.

## Etapa 4 — Preparar e executar o piloto

- [ ] T13. Adicionar revisão por objetivo e progresso.
  - Aceite: erros alimentam revisões; próximas sessões usam o histórico; saldo e aprendizagem aparecem separados.
  - Verificação: simular vários dias e conferir itens devidos e progresso sem contabilizar saldo como aprendizado.
  - Dependências: T9–T11. Escopo: agendamento simples e resumo local.
- [ ] T14. Tratar permissões, acessibilidade e exclusão.
  - Aceite: permissão revogada aparece como controle inativo; quiz funciona com leitor de tela/fonte maior; dados locais podem ser apagados.
  - Verificação: revogar permissão, usar ferramentas de acessibilidade e excluir dados em dispositivo de teste.
  - Dependências: T12–T13. Escopo: dividir em três sessões se necessário.
- [ ] T15. Concluir conteúdo e ensaio de confiabilidade.
  - Aceite: cerca de 300 questões revisadas; matriz de dispositivos e versões definida; sem defeito crítico conhecido no ciclo central.
  - Verificação: conteúdo revisado em lotes; ensaio com segundo plano, reinício, economia de bateria, relógio e falta de rede.
  - Dependências: T6, T14. Escopo: lotes de conteúdo e sessões por dispositivo.
- [ ] T16. Executar piloto com consentimento e coleta mínima.
  - Aceite: 20–30 adultos acompanhados por 3–4 semanas; referência inicial registrada; uso, retenção e frustração avaliados separadamente.
  - Verificação: conferir completude e limitações dos dados sem coletar conteúdo de outras aplicações.
  - Dependências: T15 e caminho de distribuição autorizado aplicável. Escopo: operação de pesquisa em rodadas semanais.
- [ ] T17. Decidir continuidade e próximo orçamento.
  - Aceite: resultados comparados aos critérios de plan.md; falhas e incertezas explícitas; decisão de avançar, ajustar ou parar documentada.
  - Verificação: revisão dos resultados sem alegar eficácia causal com amostra exploratória.
  - Dependências: T16. Escopo: relatório e revisão do plano.

### Checkpoint final

- [ ] Público consegue configurar e entender o ciclo.
- [ ] O bloqueio tem confiabilidade documentada na plataforma escolhida.
- [ ] Há sinais avaliáveis de aprendizagem posterior e uso compatível com o limite.
- [ ] Expansões só entram no próximo ciclo se forem justificadas pelo piloto.

## Próximo experimento LLM — 05/11/2026

Detalhes e critérios: [plano do experimento](llm-proximo-experimento.md). Checklist de trabalho futuro, preservando os registros humanos atuais.

- [ ] L1. Alinhar equivalência de sentido, exigência do objetivo e sugestão de escrita; conferir AC-002, AC-005, AC-012 e AC-016.
- [x] L2. Auditar a entrada efetiva, as falhas de formato e as divergências semânticas por ID/versão.
- [x] L3. Versionar uma instrução candidata e executar uma rodada curta real, com exemplos distintos dos casos avaliados.
- [x] L4. Comparar rodadas completas com o mesmo retrato humano e as mesmas versões; registrar aceites, rejeições, falhas e avaliações das explicações.
- [ ] L5. Concluir os 38 pareceres pendentes e a avaliação humana das explicações em paralelo ao trabalho técnico.
- [ ] L6. Após o relatório, decidir novo conjunto independente e eventual experimento de treinamento ou outro modelo.

Calibração executada: comparação pareada de 53 casos, concordância 56,6% → 66,0%, acompanhada de aumento de rejeições indevidas. Não aprovada para nota/bônus. L1 foi parcialmente implementada: critérios confirmados e avisos entregues; quatro pareceres aguardam conferência do usuário. Ver [registro](../bench/evidence/CALIBRACAO-2026-11-05.md).
