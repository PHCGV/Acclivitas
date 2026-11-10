# Roteiro da exibição técnica

## Preparação

1. Atualize para o APK 0.5.0 sem desinstalar e instale em aparelho de teste com Android 10 ou superior.
2. Registre fabricante, modelo, versão do Android e versão do APK.
3. Habilite o serviço de acessibilidade após ler a explicação do Acclivitas.
4. Na engrenagem do saldo, desative o horário de foco para a primeira demonstração, escolha **Demonstração**, reinicie-a e selecione dois aplicativos, como Instagram e TikTok.
5. Confira **Serviço conectado**, saldo **01:00** e **0/6 bônus**. Toque em **Iniciar controle**.

Não execute o teste automatizado enquanto estiver fazendo a apresentação manual. Prepare autenticação e conteúdo das redes antes do início; os quizzes não precisam de rede.

## Demonstração

| Passo | Ação | Resultado esperado |
|---|---|---|
| 1 | Abrir a primeira rede por cerca de 20 segundos | A cota compartilhada começa a diminuir |
| 2 | Abrir o Acclivitas ou um aplicativo não escolhido | A contagem pausa |
| 3 | Abrir a segunda rede até consumir o saldo restante | Surge a tela “Seu tempo terminou” |
| 4 | Tocar em “Continuar trilha” e depois “Contar para o saldo” | A sessão abre com cinco atividades |
| 5 | Responder corretamente três questões e errar duas | Resultado 3/5, explicações e nenhum bônus |
| 6 | Iniciar nova lição e acertar ao menos quatro | Concessão única de 30 segundos |
| 7 | Ler a última explicação e tocar em **Concluir** | Retorno automático à mesma rede; consumir o bônus faz a restrição reaparecer |
| 8 | Voltar ao Acclivitas e abrir engrenagem → Diagnóstico | Eventos de término de saldo, quiz e bônus aparecem em sequência |

O número de questões pode fazer a exibição ultrapassar cinco minutos se forem lidas todas as explicações. É possível demonstrar somente a tentativa aprovada em uma apresentação mais curta.

## Demonstrar a segunda etapa

- Abra **Inglês**: confira A1/A2, unidades recolhíveis e a unidade atual azul e toque em uma lição do histórico para revisar as explicações.
- Na **engrenagem do saldo**, habilite um foco que inclua o horário atual e salve. Inicie o controle e tente abrir uma rede com saldo positivo: a restrição deve informar o fim do foco e preservar o saldo.
- Estude durante o foco: um bônus elegível não deve encerrar a restrição. Desative o foco e salve para voltar à demonstração de cota.
- Se necessário, mostre **Não consigo ativar o acesso → Informações do Acclivitas**, sem alterar permissões automaticamente.

## Checklist de homologação no aparelho

- [ ] Dois aplicativos selecionados compartilham a cota.
- [ ] Um aplicativo não selecionado continua acessível e não consome saldo.
- [ ] Bloquear a tela pausa a contagem; desbloquear e retornar à rede retoma.
- [ ] O acesso é restringido em até dois segundos após esgotar a cota no aparelho de teste.
- [ ] O botão de lição abre o Acclivitas; o botão de início permite sair sem responder.
- [ ] Três acertos não concedem bônus; quatro e cinco concedem exatamente um bônus.
- [ ] Reabrir o resultado não repete o crédito.
- [ ] O sexto bônus é permitido; o sétimo não concede tempo.
- [ ] Não há crédito de uma tentativa iniciada antes de reiniciar a demonstração.
- [ ] Fechar e reabrir conserva saldo e respostas.
- [ ] Reiniciar o celular conserva o saldo e exige retomada explícita do controle.
- [ ] Revogar o serviço interrompe a restrição e é indicado na interface ao retornar ao Acclivitas.
- [ ] Mudar de modo não altera o saldo do outro perfil.
- [ ] Sem internet, o quiz, o saldo e a restrição continuam operando.
- [ ] Fonte ampliada e leitor de tela permitem responder e sair da restrição.
- [ ] O APK atualiza a versão anterior sem perder configurações, saldo ou lições.
- [ ] A rede sai do primeiro plano quando a Activity do Acclivitas abre.
- [ ] Registrar se áudio/vídeo pausa ou continua por um reprodutor independente; não confundir com a rede apenas permanecer nos recentes.
- [ ] Concluir um quiz aprovado retorna à rede que originou o bloqueio.
- [ ] Rotacionar, reabrir o resultado e consultar o histórico não repetem o retorno.
- [ ] Falha no quiz, prática manual, teto de bônus, tentativa expirada, controle pausado, origem removida ou foco ativo mantêm o resultado.
- [ ] Início e término do foco, inclusive 22:00–07:00, funcionam no horário local e preservam saldo durante a restrição.
- [ ] O painel e a restrição exibem até quando o foco estará ativo.
- [ ] As explicações do histórico e o progresso persistem após reabrir o app.
- [ ] Dez ciclos de restrição, quiz, bônus e nova restrição passam sem falha crítica. Como há teto de seis bônus, reinicie a demonstração após o sexto ciclo e retome o controle para completar os dez.

Meça e anote os atrasos observados, o comportamento com economia de bateria e qualquer interrupção pelo fabricante. Não marque estes itens como aprovados apenas com os testes locais do projeto.

## Encerrar

Pause o controle na engrenagem do saldo. O proprietário pode desabilitar o serviço nas configurações Android ou remover o APK normalmente. Antes de um novo apresentador usar o mesmo aparelho, apague os dados locais ou reinicie apenas a demonstração, conforme a necessidade.

Para fala opcional, tema escuro, sons e variantes do inglês, siga também o [roteiro 0.5.0](atualizacao-0.5.0.md).
