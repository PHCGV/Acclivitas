# Atualização e validação — Pausa 0.3.0

Arquivos: [APK](../artifacts/pausa-0.3.0-release.apk), [fontes](../artifacts/pausa-0.3.0-codigo-fonte.zip), [checksums](../artifacts/SHA256SUMS-0.3.0), [baralho de demonstração](../samples/pausa-ingles-demonstracao.apkg).

## Instalar preservando os dados

1. Anote perfil, saldo, redes selecionadas e foco atuais. Confira uma lição no histórico para comparar depois.
2. Abra `pausa-0.3.0-release.apk` no mesmo celular e aceite **Atualizar**. **Não desinstale nem limpe os dados**.
3. Abra o Pausa e compare saldo, seleção, foco e histórico. Na virada do dia, a renovação da cota Normal continua válida. As lições anteriores não serão marcadas como unidades concluídas.
4. Use **Configurar o Pausa** ou **Ajustes → Configuração guiada**. Verifique a acessibilidade e toque em **Iniciar controle**. O reinício do processo mantém o controle pausado até essa retomada.

Pacote `br.com.pausa`, código `3`, versão `0.3.0`. A comparação dos APKs 0.2 e 0.3 confirmou o certificado SHA-256:

```text
efe1e98aff120a3c31f8beab838534c7fb5520c4e479d9e5c1162471680c1516
```

O release está sem depuração e conserva a chave de teste usada anteriormente. A chave privada não acompanha as fontes. Um APK compilado em outra máquina com outra chave não consegue atualizar essa instalação. Se o Android disser que o pacote é incompatível, conserve a instalação e seus dados; compare a assinatura do APK recebido, sem desinstalar para “resolver”.

## Acessibilidade e configuração restrita

A configuração guiada explica o serviço, permite escolher redes, mostra consentimento e abre o Android. Ao retornar, diferencia acesso desativado, aguardando conexão, controle pausado e controle ativo.

Se **o Android mostrar configuração restrita**, abra **Não consigo ativar o acesso → Informações do Pausa**, use o menu ⋮ e **Permitir configurações restritas**, quando essa opção existir no seu aparelho. Depois volte à acessibilidade e ative o Pausa. Os caminhos variam por fabricante. O app não declara ter detectado esse aviso apenas por encontrar o serviço desativado. A distribuição por APK pode manter essa etapa manual; ela não equivale, por si só, a uma classificação de malware. [Ajuda oficial](https://support.google.com/android/answer/12623953?hl=pt-BR).

Você pode estudar e importar antes de conceder o acesso. O serviço não lê conteúdo de janelas e não impede desinstalação.

## Curso, importação e recursos locais

1. Em **Inglês**, escolha A1 ou A2. Conclua a primeira lição com 4/5 e confirme a liberação da segunda. Só depois das quatro lições o checkpoint fica disponível. A aprovação nele libera a próxima unidade. Confira o histórico e as explicações.
2. Em **Baralhos**, importe o exemplo `.apkg` entregue. A prévia deve mostrar cinco cards e duas mídias. Escolha **Resposta verificável** e confirme. O exemplo relaciona red/vermelho, blue/azul, bread/pão, water/água e house/casa.
3. Confira a imagem vermelha e o áudio. **O áudio do exemplo é um tom de teste de 0,3 segundo, não uma fala em inglês.** Desconecte a internet e repita o estudo e a reprodução.
4. Edite uma variante, reimporte o mesmo arquivo e confirme que continua havendo um baralho e que seu progresso/variante persistem. Reabra o histórico anterior.
5. Altere para **Autoavaliação**, inicie outra sessão, revele o verso e marque Lembrei/Não lembrei. O resultado deve aparecer como declarado. Uma sessão já iniciada mantém seu modo anterior.
6. Importe também um `.apkg` real seu, incluindo o formato atual se possível. Confira prévia, lacunas e mídia. Recursos não suportados devem gerar aviso. Um baralho menor que cinco cards utilizáveis permite estudo livre sem bônus.
7. Em **Buscar no AnkiWeb**, pesquise e escolha um download público. Verifique progresso e abertura da prévia. Cancele um download e tente novamente. Se o site impedir, use **Abrir no navegador** e importe o arquivo baixado. O catálogo pode impor suas próprias condições; não há sincronização de conta nesta versão.
8. Para a escuta, deixe previamente instalada uma voz offline de inglês nas configurações do aparelho. Para fala, use Android 12+ com reconhecedor local e modelo inglês instalado. No exercício, toque em **Gravar frase no aparelho** para solicitar o microfone. Confira a transcrição, grave novamente e só então confirme. Negar o microfone ou não ter o modelo deve oferecer digitação, sem contar falha técnica como resposta errada. O app não inicia download de modelo nem reconhecimento remoto.

## Dez ciclos de bloqueio e retorno — executar no celular

Ainda não executados no ambiente de desenvolvimento: nenhum aparelho estava conectado. O sucesso confirmado pelo usuário na versão 0.2 não substitui a validação desta versão.

Use Demonstração, uma rede selecionada e foco desativado. Inicie o controle, consuma 60 segundos e confira a saída da rede do primeiro plano. Escolha uma fonte de estudo, faça cinco atividades e obtenha pelo menos quatro resultados positivos. Leia a última explicação e toque em **Concluir**. A rede de origem deve abrir uma vez. Consuma o bônus de 30 segundos e repita.

Alterne trilha, revisão e baralho ao longo dos ciclos. Depois do sexto bônus, o teto é compartilhado e não deve ser ultrapassado. Para completar dez ciclos, reinicie a demonstração após verificar o teto e inicie novamente o controle. Isso apaga sessões, revisão e avanço da Demonstração, preservando o perfil Normal e os baralhos.

Teste também foco ativo, rotação/reabertura do resultado, rede removida, microfone negado e ausência de internet. Não haverá retorno quando a sessão não conceder bônus, o foco estiver ativo ou o controle estiver pausado. Um reprodutor independente da rede pode continuar em segundo plano; registre isso separadamente da saída do primeiro plano.

| Registro no aparelho | Resultado a preencher |
|---|---|
| Modelo, Android e versão da rede social | |
| Atualização preservou saldo, seleção, foco e histórico? | |
| Ativação e eventuais passos de configuração restrita | |
| Importação real antiga/atual e mídias em modo avião | |
| Catálogo, download, cancelamento e alternativa pelo navegador | |
| Voz offline, reconhecedor/modelo inglês e permissão de microfone | |
| Foco, saldo preservado e ausência de retorno durante foco | |
| Ciclos 1–5: fonte, retorno, atrasos ou falhas | |
| Sexto bônus e teto compartilhado | |
| Ciclos 7–10 após reiniciar Demonstração | |
| Áudio independente que continuou em segundo plano | |

O relatório de desenvolvimento está em [verificacao.md](verificacao.md), com evidências locais e limitações de validação.
