# Atualização e testes — Pausa 0.2.0

Entregas: [APK](../artifacts/pausa-0.2.0-debug.apk), [fontes](../artifacts/pausa-0.2.0-codigo-fonte.zip) e [checksums](../artifacts/SHA256SUMS-0.2.0).

## Atualizar no seu celular

1. Anote ou fotografe o saldo, o perfil e as lições atuais para comparar depois da instalação.
2. Transfira e abra `pausa-0.2.0-debug.apk`. Aceite **Atualizar**. **Não desinstale o Pausa nem limpe seus dados**: essas ações apagam o banco local.
3. Abra o Pausa e confira saldo, seleção e histórico. No perfil Normal, a cota continua sendo renovada no próximo dia; isso não é perda da migração.
4. Confira o acesso de acessibilidade e toque em **Iniciar controle**. O app retoma pausado após o reinício do processo, preservando o saldo.
5. Se o acesso aparecer como configuração restrita, use **Ajustes → Não consigo ativar o acesso → Informações do Pausa**. No menu ⋮ do Android, permita as configurações restritas quando a opção existir; volte e ative o serviço manualmente.

Os dois APKs foram verificados com `apksigner`: têm o mesmo certificado SHA-256 `efe1e98aff120a3c31f8beab838534c7fb5520c4e479d9e5c1162471680c1516`. Pacote `br.com.pausa`, versão `0.2.0`, código `2`. A chave de assinatura não acompanha as fontes: compilar em outra máquina com uma nova chave de depuração não produz um APK apto a atualizar essa instalação.

## O que conferir

A restrição agora é uma tela normal do Pausa. Na lição iniciada por ela, leia a explicação da última resposta e toque em **Concluir**: uma aprovação com bônus, fora do foco e com controle ativo, abre a rede de origem. Uma tentativa só trata esse retorno uma vez. Se a rede foi removida ou o Android impedir sua abertura, o resultado continua disponível com uma mensagem. Lições iniciadas manualmente em Inglês não abrem redes.

Em **Ajustes → Horário de foco**, configure e salve início e fim. O foco é diário e separado por perfil; 22:00–07:00 termina no dia seguinte. Não aceita horários iguais. Durante a janela, as redes ficam restritas mesmo com saldo positivo e o saldo não é consumido. O bônus não encerra o foco.

Em **Inglês**, cada tema mostra questões estudadas, acertos e revisões pendentes. Toque no histórico para consultar as explicações. As 60 questões e seus IDs foram mantidos. Respostas antigas alimentam essas estatísticas uma única vez, usando a data da lição; bônus históricos não são recalculados.

## Registrar a validação física

Não havia aparelho conectado ao ambiente de desenvolvimento. Use o [checklist completo](apresentacao.md) e registre:

| Campo | Preencher no celular |
|---|---|
| Fabricante/modelo | |
| Versão do Android | |
| Atualização preservou os dados? | |
| Rede social testada e versão | |
| Rede saiu do primeiro plano? | |
| Áudio/vídeo pausou? Se continuou, havia reprodução em segundo plano? | |
| Retorno automático à origem funcionou? | |
| Rotação/reabertura repetiu o retorno? | |
| Foco de início/fim/meia-noite e saldo preservado | |
| Ciclos 1–10, falhas e atrasos medidos | |

Para dez ciclos, reinicie o perfil Demonstração após o sexto bônus e toque novamente em Iniciar controle. A reinicialização apaga somente as lições e o progresso da demonstração; o perfil Normal permanece preservado.

O Pausa não solicita acesso às notificações nem comanda reprodutores ou volume global. A Activity faz a transição normal de saída da rede; um serviço independente de mídia pode continuar tocando. Essa limitação deve ser registrada separadamente. [Documentação Android](https://developer.android.com/media/media3/session/background-playback).
