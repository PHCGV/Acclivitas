---
name: desenvolvimento-de-codigo-e-interpretacao
description: Interpreta pedidos técnicos a partir do repositório, implementa e diagnostica código, executa comandos locais e valida prompts ou regras de interpretação automatizada. Use em tarefas de engenharia que exigem evidência do comportamento.
---

# Desenvolvimento de código e interpretação

1. **Traduza o pedido em comportamento observável.** Identifique a entrada, o resultado esperado e o que deve continuar funcionando. Consulte instruções locais, arquivos e testes existentes antes de decidir a abordagem. Verifique as mudanças já presentes no diretório de trabalho e preserve as do usuário. Se a pessoa pediu só diagnóstico ou explicação, entregue evidência e aponte o ponto da decisão sem editar.
2. **Siga o caminho real.** Rastreie o fluxo da entrada até a regra, o efeito e a saída. Para um defeito, reproduza o sintoma no menor cenário representativo e compare com o esperado antes de corrigir. Separe observações de hipóteses. Quando uma dúvida muda o contrato do produto ou causa retrabalho relevante, investigue primeiro o que puder e pergunte pela decisão que falta; prossiga com escolhas locais reversíveis.
3. **Mude o ponto responsável.** Prefira uma alteração pequena e completa no dono da regra. Reuse o código de produção nos comparadores e integrações; uma cópia de regra pode passar num teste enquanto o produto continua divergindo. Para mudança de comportamento com risco de regressão, capture um caso que falha antes e passa depois, preservando um caso vizinho que já funcionava.
4. **Execute com contexto.** Use os comandos do repositório na pasta e no ambiente corretos. Faça buscas independentes em paralelo quando possível e mantenha em ordem os comandos que dependem de resultados ou escrevem nos mesmos arquivos. Confira código de saída e mensagem de erro. Antes de repetir uma falha, mude uma hipótese ou condição concreta. Use uma cópia ou ambiente isolado para experimentos que escrevam em dados importantes; mantenha credenciais fora de argumentos, logs e artefatos.
5. **Verifique e relate.** Rode primeiro a checagem específica, depois as verificações mais amplas justificadas pela mudança. Para um pacote de atualização, compare versão, identidade do pacote e contratos de dados com a entrega anterior, conforme o risco. Informe o comportamento entregue, o comando decisivo e as limitações: compilado, simulado, executado em ambiente real e não verificado são resultados distintos.

Se o produto interpreta texto com um modelo, leia [Prompts e avaliação](references/prompts-e-avaliacao.md) para escrever o contrato de saída e comparar versões.
