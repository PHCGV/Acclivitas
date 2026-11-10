# Prioridades de evolução

Atualizado em 04/11/2026.

## Próxima implementação — Tempo por lição configurável

Requisito confirmado pelo usuário em 04/11/2026: **pelo menos 10 minutos por lição elegível**, com valor escolhido na experiência inicial. Exemplos: 10 ou 15 minutos. O usuário esclareceu que se trata de **uma lição de cinco questões**, e não de cada questão acertada. Manter a aprovação com pelo menos quatro acertos e o teto compartilhado de seis bônus.

Registrar a escolha na configuração inicial, junto à futura criação de conta; também permitir configurar ao continuar sem conta. Login continua futuro e não deve ser obrigatório para estudar ou escolher o tempo. A preferência pertence ao controle de tempo, separada do nível de inglês e da identidade pessoal.

Preservar Contar para o saldo / Só estudar, possibilidade de ganhar com saldo disponível e foco independente. Alterar a preferência vale para novas sessões, sem recreditar histórico, reiniciar o teto ou renovar a cota diária. Salvar o valor escolhido na sessão para que mudanças durante uma lição não alterem a recompensa prometida.

Com seis bônus: 10 minutos por lição permitem até 60 minutos adicionais no período; 15 permitem até 90. Isso é bônus, separado da cota inicial de redes. Faixa superior de configuração e comportamento acelerado do modo Demonstração devem ser definidos na implementação; a exceção de teste não está aprovada como mudança do requisito.

**Planejado; não implementado no APK 0.5.0.** Roteiro de implementação e critérios: [tempo configurável por lição](../tasks/tempo-por-licao.md). Implementar esta preferência antes da integração de IA, pois não depende dela.

## P1 — Interpretação contextual de respostas com LLM local

Prioridade solicitada pelo usuário para a próxima etapa de aprendizagem. **Planejada; não implementada no APK 0.5.0.** O APK já aceita contrações comuns no curso e alternativas informais cadastradas no conteúdo. Isso resolve `I am fine, thank you` / `I'm fine thank you` sem uma LLM.

Objetivo: reconhecer paráfrases, termos cotidianos e gírias simples adequados à frase e ao nível, explicando a diferença entre sentido, registro informal e estrutura gramatical. Não atribuir nota fonética à fala nem transformar uma declaração de flashcard em resposta verificada.

Ordem de desenvolvimento:

1. Montar um conjunto revisado por educador com respostas equivalentes, parcialmente corretas e incorretas; incluir negação, pessoa, tempo verbal, quantidades, erros de transcrição e gírias por contexto.
2. Comparar modelos locais e runtimes Android em aparelhos de entrada e intermediários. Medir tamanho, licença, memória, latência, bateria e funcionamento offline antes de escolher a tecnologia.
3. Implementar uma avaliação opcional sobre texto, após a comparação determinística. Uma falha ou baixa confiança oferece a regra local e explicação, sem penalidade técnica. Instalação de modelo deve ser voluntária e transparente; o estudo básico segue disponível sem modelo ou conta.
4. Validar primeiro como sugestão pedagógica, com referência e justificativa visíveis. Só depois avaliar se a decisão pode compor o bônus, usando critérios e limiares revisados. Registrar versão do avaliador e resultado na tentativa para preservar o histórico.
5. Testar instruções maliciosas em respostas e cards, respostas inventadas pelo modelo, diferenças regionais e resultados inconsistentes. Conteúdo de estudo é dado, não instrução para o avaliador. Nenhum acesso da LLM ao monitor, ao saldo ou a dados de outros aplicativos.

Critérios para liberar: manter testes de equivalência e rejeição, medir falsos positivos e negativos no conjunto revisado, explicar incerteza e permitir alternativa sem IA; não enviar texto ou áudio para nuvem; não bloquear quem não instala o modelo; definir orçamento de memória/latência após medição em aparelhos reais. A LLM não deve conceder minutos diretamente nem alterar o teto de seis bônus.

Detalhamento: [plano de integração](../tasks/llm-local.md) e [pesquisa de modelos/runtimes](pesquisa-llm-local.md). A escolha tecnológica depende do experimento em aparelhos reais.

Preparação dos dados: [fontes abertas e variantes de respostas](fontes-e-variantes-de-respostas.md). Usar exemplos externos como candidatos com proveniência, licença e revisão por objetivo, ampliando primeiro as listas locais aprovadas. Presença na internet ou mesma tradução não é autorização de aceitação automática.

## Recursos online — futuro, sem data definida

Login, sincronização, amigos e ranking continuam conceitos futuros. Estudo local sem conta permanece obrigatório. Ranking deve separar respostas verificadas de lembranças declaradas, exigir participação voluntária e nunca premiar tempo de rede nem aumentar bônus.
