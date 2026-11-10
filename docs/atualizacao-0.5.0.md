# Acclivitas 0.5.0 — atualização e teste no celular

Data: 04/11/2026. Android 10 ou superior.

[APK assinado](../artifacts/acclivitas-0.5.0-release.apk) · [Fontes](../artifacts/acclivitas-0.5.0-codigo-fonte.zip) · [Checksums](../artifacts/SHA256SUMS-0.5.0) · [Verificação](verificacao-0.5.0.md).

## Atualizar preservando dados

1. Anote modo, saldo, seleção de aplicativos, foco, nível, baralhos e uma sessão no histórico.
2. Instale o APK **sobre o aplicativo existente**, sem desinstalar e sem apagar dados. O nome continua Acclivitas; o pacote permanece `br.com.pausa` e o banco `pausa.db`.
3. Abra e compare os dados. A renovação diária do modo Normal continua valendo. As preferências novas começam em tema do sistema e efeitos sonoros habilitados.
4. Confira o acesso de acessibilidade e toque em **Iniciar controle** quando quiser retomá-lo. A atualização/reinício do processo retorna com o controle pausado.

Versão `0.5.0`, código `5`, Room `5`. Migrações 1→2→3→4→5 preservam os dados; a assinatura é a mesma do APK 0.4.0. A chave privada não acompanha as fontes. Não instale o APK de instrumentação no celular pessoal: os testes instrumentados apagam os dados do aplicativo de teste.

## O que mudou

- **Escolha antes da sessão:** Contar para o saldo ou Só estudar. Ao optar pelo saldo, cinco atividades e pelo menos quatro resultados positivos liberam 5 minutos no Normal ou 30 segundos na Demonstração, mesmo com saldo disponível. Teto compartilhado de seis bônus, sem encerrar foco. Só estudar continua avançando no curso sem bônus.
- **Fala opcional:** o diálogo informa o estado do microfone e oferece habilitação quando há reconhecedor local. Desmarque Posso falar agora para trocar fala por lacunas. Permissão ausente, falta de reconhecedor/modelo e falhas técnicas também têm substituição, sem registrar erro. A atividade permite escolher Não posso falar agora mesmo com microfone habilitado. Android 10/11 usa alternativa sem reconhecimento de fala.
- **Redes sugeridas:** a seleção destaca Instagram, TikTok, Facebook, X, YouTube, Snapchat, Reddit e Pinterest quando instalados. Os ícones vêm do Android. Selecionar redes sugeridas exige toque e não inicia o monitor. Outras redes podem ser escolhidas manualmente.
- **Configurações:** a engrenagem no cartão Tempo para suas redes abre modos, aplicativos, foco e acesso. A escrita Controle saiu do cabeçalho. Aparência e sons também fica em Perfil.
- **Tema e sons:** escolha tema do sistema, claro ou escuro em Aparência e sons, e salve. Efeitos locais de clique, avanço, correção e conclusão podem ser desligados; respeitam silêncio, vibração, Não perturbe e volume. Não tocam durante gravação/escuta.
- **Trilha:** unidades começam recolhidas. Toque no cabeçalho para ampliar uma; a unidade da próxima lição é azul e tem o texto Sua unidade atual. A sequência de desbloqueio permanece.
- **Resultado compacto:** leia a correção de cada questão e a última explicação. No resultado, escolha Ver respostas e explicações para expandir a revisão completa.
- **Variações do inglês:** o curso aceita contrações comuns e pequenas variações de pontuação: I am fine, thank you / I'm fine thank you / I’m fine thank you. A alternativa informal I'm fine, thanks foi cadastrada e explicada nesse exercício. Isso não é interpretação semântica geral. Nos baralhos, cadastre variantes aceitas nos detalhes do card.

A mão mantém poses e expressões sem faixa dentro do aplicativo. Login/amigos/ranking não foram implementados. [LLM local está priorizada para uma etapa futura](evolucoes.md).

## Roteiro de validação no aparelho

| Verificação | Resultado no aparelho |
|---|---|
| Atualização conserva saldo, foco, seleção, baralhos, variantes e histórico | Pendente |
| Com saldo positivo, Contar para o saldo + 4/5 acrescenta um bônus | Pendente |
| Só estudar, inclusive com saldo zero, registra aprendizagem sem minutos | Pendente |
| Sétima sessão não ultrapassa o teto; foco continua após aprovação | Pendente |
| Microfone negado e Posso falar agora desmarcado usam outra atividade | Pendente |
| Com serviço/modelo de inglês local, Gravar frase ativa mic; transcrição pode ser refeita e só é enviada após confirmar | Pendente |
| Modelo local ausente, silêncio ou falha trocam tarefa sem erro/áudio remoto | Pendente |
| Redes instaladas aparecem com seus ícones; selecionar não liga controle | Pendente |
| Engrenagem, tema claro/escuro/sistema e preferências persistem ao reabrir | Pendente |
| Sons: clique/avanço/acerto/erro/conclusão; sem som no silêncio/DND e durante voz | Pendente |
| Resultado fica compacto; botão revela todas as respostas/explicações | Pendente |
| Unidades ampliam/recolhem e a atual continua identificada ao trocar A1/A2 | Pendente |
| Texto 200%, TalkBack, redução de movimento, teclado e orientação reais | Pendente |
| Dez ciclos de saldo esgotado → estudo → última correção → retorno único | Pendente |

Os testes locais não substituem captura de áudio, acessibilidade e comportamento de fabricantes no aparelho. Não há telefone conectado neste ambiente.
