# Segunda etapa — Pausa 0.2.0

Implementar o plano aprovado: retorno único à rede de origem, restrição por Activity normal sem novas permissões, foco diário por perfil, revisão espaçada de inglês, progresso e histórico navegável, ajuda para configurações restritas e atualização sem perda de dados.

- [x] Activity de restrição não exportada, tentativa de abertura em primeiro plano e fallback para HOME com diagnóstico.
- [x] Origem persistida na tentativa e retorno tratado uma única vez após a última correção e Concluir.
- [x] Validação de saldo, foco, controle, seleção, bônus, geração e disponibilidade de abertura do aplicativo.
- [x] Prática manual sem retorno; lição ineligível não é reutilizada como desbloqueio.
- [x] AccessDecision, janela local com travessia da meia-noite e saldo preservado no foco.
- [x] Room 1→2 sem destruição; backfill transacional de todas as respostas antigas, sem novos bônus.
- [x] Revisões 1/3/7 dias, reinício por erro e progresso idempotente por perfil.
- [x] Histórico navegável e seis temas com indicadores de aprendizado.
- [x] Ajuda para configurações restritas e quatro estados de acesso/controle.
- [x] versionCode 2, versão 0.2.0 e compatibilidade de assinatura verificada.
- [x] Concluir verificação completa: 44 testes aprovados, lint sem erros e entrega empacotada.
- [ ] Validar no celular: atualização, primeiro plano, áudio, rotação, economia de bateria e dez ciclos.

O detalhe das verificações e limites da entrega fica em `docs/verificacao.md`; os passos de atualização estão em `docs/atualizacao-0.2.0.md`.
