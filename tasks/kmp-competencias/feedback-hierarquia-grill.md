# Feedback da primeira lição · hierarquia confirmada

02/12/2026, America/Bahia. Entendimento final confirmado pelo usuário em grilling antes da implementação. Continuidade do redesenho mobile; primeira lição apenas.

## Análise e direção

A composição anterior colocava resultado, resposta e explicação numa grande superfície de acerto/erro. Inglês azul e sublinhado não estabeleciam uma hierarquia suficiente e faziam a consulta dominar a leitura. Alternativas consideradas: só cor/peso no texto corrido, bloco bilíngue ou revelação animada. Escolhido bloco bilíngue estático: posição, tamanho, espaçamento e correspondência editorial distinguem o idioma; movimento não é necessário.

## Decisões confirmadas

- Feedback de acerto, erro e revisão: título/ícone de resultado; exemplo neutro com INGLÊS, frase maior e tradução abaixo; motivo ligado à pergunta.
- Destaque por unidade de sentido, incluindo grupos I'm ↔ Eu sou e Nice to meet you ↔ Prazer em conhecer você; nunca alinhamento automático por posição ou dicionário.
- A pergunta de sublinhado foi reaberta pelo usuário: **manter sublinhado discreto nas palavras consultáveis**. A resposta anterior favorável à remoção foi substituída. Indicação discreta junto ao exemplo e foco visível continuam.
- Seis casos editoriais: cinco tarefas e alternativa de leitura. Sam tem duas formas válidas apresentadas, sem transformar o exemplo em solução exclusiva.
- Modelos/traduções novos só no feedback, após a resposta; consulta e ajuda voluntária já aprovadas permanecem.
- Composição estática recomendada por UX/Motion; preservar giro, relógio, CTA imediato, avaliação, sessões, revisão, nota e concessão única.

## Implementação e aceites

Coordenador é único escritor. Modelo de apresentação em presentation/MobileLessonFeedback.kt; componente ui/MobileLessonFeedbackPanel.kt; integração em MobileFirstLessonScreen.kt e destaque/foco em MobileWordText.kt. Sem alteração de currículo/Room/repositório ou avaliação.

- [x] Pareceres UX/Motion e confirmação final do entendimento.
- [x] Modelo editorial/pares explícitos e composição bilíngue integrados.
- [x] Testes finais de seis casos, revisão, variantes válidas e fallback para snapshots incompatíveis.
- [x] Consulta sem mudar resposta/nota/saldo; foco imediato; temas/200%/320dp; ausência de novos modelos antes de responder.
- [x] Revisões concretas UX/Motion e autorrevisão final.
- [x] APKs debug/nativeDebug compilados, identidade/versão/assinatura e artefatos conferidos.
- [ ] Avaliação visual no aparelho pelo usuário; leitor falado físico e Apple seguem gates separados.

Baseline e comandos: workspace do coordenador feedback-hierarquia-2026-12-02/. Pareceres: acervo repasses/ux/2026-12-02-feedback-hierarquia e repasses/motion/2026-12-02-feedback-hierarquia. Repasse final será registrado após as verificações; presença de implementação não declara aceite físico.
