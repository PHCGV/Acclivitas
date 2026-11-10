# Acclivitas 0.5.0

Solicitação: substituir fala quando não puder usar microfone; redes sugeridas com ícones; escolha de bônus antes de cada sessão; engrenagem no saldo; sons opcionais; resultado com revisão sob demanda; modo escuro; unidades recolhíveis e unidade atual azul.

Decisão confirmada pelo usuário: “Contar para o saldo” permite conquistar minutos mesmo com saldo disponível, mantendo cinco atividades, quatro resultados positivos e teto compartilhado de seis bônus. “Só estudar” não altera o saldo. Foco não é encerrado por bônus.

- [x] Domínio e Room 5: escolha persistida, substituição sem microfone e preferências de aparência/som.
- [x] Diálogo anterior à sessão e fluxo de fala com alternativa real.
- [x] Sugestões instaladas, ícones e engrenagem no painel.
- [x] Resultado compacto, unidades recolhíveis, tema claro/escuro/sistema e sons locais.
- [x] Migrações, regressões, capturas, lint, APK assinado e fontes.

Compatibilidade: manter `br.com.pausa`, banco `pausa.db` e assinatura. Não alterar tentativas antigas nem suas condições congeladas. Microfone nunca abre sem ação explícita. Sem reconhecedor remoto/download automático. Sons respeitam silêncio/Não perturbe/volume e podem ser desligados.

Adição solicitada durante o desenvolvimento: contrações comuns do inglês e pontuação simples no curso; variante informal explícita e explicada. LLM local priorizada em `docs/evolucoes.md`, sem inclusão neste APK.
