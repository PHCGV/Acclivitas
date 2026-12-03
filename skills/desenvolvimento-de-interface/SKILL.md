---
name: desenvolvimento-de-interface
description: Prototipa, implementa e verifica telas, fluxos e identidades visuais em web ou apps nativos. Use quando o pedido muda o que a pessoa vê, entende ou faz na interface.
---

# Desenvolvimento de interface

1. **Defina o fluxo.** Identifique a ação principal, o ponto de entrada e o resultado esperado. Leia as telas próximas, os componentes, os tokens e os contratos de estado. Determine pelo pedido se a entrega é um protótipo navegável ou uma mudança no produto. Se faltar uma decisão que muda o fluxo ou o custo, monte uma prévia reversível e pergunte apenas por essa decisão.
2. **Dê forma à ação.** Faça uma tela ou trecho representativo antes de replicar a direção. Concentre a identidade em tipografia, composição e elementos próprios; derive cores e espaçamento dos tokens existentes. Separe visualmente informações que significam coisas diferentes (por exemplo, saldo de tempo e progresso de estudo). Dê a cada estado relevante um rótulo e um próximo passo.
3. **Ligue o fluxo inteiro.** Modele as transições com suas condições reais: selecionar pode ser diferente de confirmar; corrigir pode vir antes de concluir. Inclua recuperação de falha, carregamento, vazio e indisponibilidade quando o fluxo puder chegar a esses estados. No protótipo, identifique dados fictícios e funções futuras. No produto, reaproveite serviços, persistência e regras existentes; conecte dados reais e preserve os contratos que a mudança visual não altera.
4. **Verifique a experiência.** Percorra a ação principal e ao menos a saída de falha relevante no ambiente disponível. Inspecione a tela renderizada em tamanho representativo e estreito, com texto longo ou ampliado. Confira foco e rótulos com teclado ou recursos da plataforma, contraste, alvos de interação e redução de movimento quando houver animação. Use texto e semântica para preservar a informação sem depender de cor, som ou gesto. Se a interface promete uso offline, abra e percorra o fluxo sem rede.
5. **Mostre o resultado.** Entregue prévia ou capturas do fluxo, de preferência da mesma fonte que será usada. Informe o que foi exercitado com dados reais, simulados ou em emulador e o que ainda exige aparelho, leitor de tela ou outro ambiente.

**Exemplo de decisão:** ao portar um protótipo de exercícios para um app nativo, preserve os componentes e a lógica de progresso do produto. Confira o caminho exercício → resposta → correção → conclusão com conteúdo real; as capturas do protótipo só validam a composição.
