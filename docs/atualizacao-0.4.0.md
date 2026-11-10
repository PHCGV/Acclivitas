# Acclivitas 0.4.0 — atualização e teste no celular

Data da entrega: 04/11/2026. Nome anterior: Pausa. Android 10 ou superior.

Arquivos: [APK assinado](../artifacts/acclivitas-0.4.0-release.apk), [fontes](../artifacts/acclivitas-0.4.0-codigo-fonte.zip), [checksums](../artifacts/SHA256SUMS-0.4.0), [capturas nativas](evidencias-0.4.0/telas/), [baralho de exemplo](../samples/pausa-ingles-demonstracao.apkg).

## Atualizar preservando os dados

1. Anote seu modo de tempo, saldo, aplicativos selecionados, foco, baralhos e uma sessão do histórico.
2. Abra o APK no mesmo aparelho e aceite **Atualizar**. Não desinstale nem limpe os dados.
3. O nome passará a **Acclivitas**. Confira os dados anotados. A renovação diária do modo Normal continua válida.
4. Após reiniciar o processo, o controle fica pausado. Abra **Controle → Configuração guiada**, confira a acessibilidade e toque em **Iniciar controle**.

Pacote preservado: `br.com.pausa`. Versão `0.4.0`, código `4`. Banco Room: migrações **1→2→3→4**, sem recriação destrutiva. O certificado esperado continua sendo:

```text
efe1e98aff120a3c31f8beab838534c7fb5520c4e479d9e5c1162471680c1516
```

O release não permite depuração e conserva a chave de teste da instalação anterior. A chave privada não acompanha as fontes. Se aparecer incompatibilidade de pacote, conserve a instalação e compare o certificado; desinstalar apagaria os dados locais. Uma compilação em outra máquina com outra chave não atualiza essa instalação.

## Primeiro uso e navegação

Uma instalação nova apresenta o produto e permite começar em A1 ou A2, com **Começar a estudar sem monitor**. Instalações atualizadas entram diretamente no painel e mantêm a configuração guiada disponível.

- **Hoje:** saldo e estado do controle, próxima lição, revisões, histórico e progresso separados.
- **Inglês:** A1/A2, 12 unidades por nível, quatro lições e um checkpoint por unidade.
- **Baralhos:** biblioteca, arquivo APKG, prévia, respostas aceitas e catálogo AnkiWeb.
- **Perfil:** nome/avatar locais, objetivo, preferências, estatísticas, histórico e privacidade.
- **Controle:** Normal/Demonstração, cota, aplicativos, foco, acessibilidade e diagnóstico.

Normal e Demonstração são modos de tempo, não contas. A instalação nova mantém Demonstração para testar os ciclos com 60 segundos iniciais e bônus de 30 segundos. Normal oferece 30 ou 60 minutos/dia e bônus de cinco minutos. Ambos mantêm o teto compartilhado de seis bônus, com os períodos próprios de cada modo.

## Liva, perfil e acessibilidade visual

A mão tem nove expressões contextuais. Acerto usa joinha; erro usa indicador em sinal de “não”, com explicação. A mão fica azul e sem faixa dentro das telas; sucesso e erro usam painéis, texto e símbolos distintos. Faixa vermelha permanece no ícone. Gestos são breves, sem loop ou espera obrigatória para continuar.

Em **Perfil → Preferências de aprendizagem**, desligue escuta ou repetição para usar a alternativa escrita. Ative **Reduzir animações no aplicativo** e confira que as poses continuam distintas. As animações desativadas no Android também são respeitadas.

Nome e avatar são globais no aparelho. Estatísticas e progresso pertencem ao modo indicado. Metas: uma sessão de cinco atividades por dia, revisão em três dias da semana ou uma unidade por semana; a semana vai de segunda a domingo. Meta não exige nota nem altera bônus. Revisitar uma lição preserva a data do primeiro avanço.

## Ativação manual do monitor

Em **Controle → Configuração guiada**, escolha os aplicativos, leia o consentimento e abra a acessibilidade do Android. Ative **Acclivitas — limite de aplicativos** e retorne para verificar a conexão. O aplicativo diferencia acesso desativado, aguardando conexão, controle pausado e ativo.

Se o próprio Android mostrar configuração restrita, use **Não consigo ativar o acesso → Informações do Acclivitas**, menu ⋮ e **Permitir configurações restritas**, quando a opção existir. Depois volte à acessibilidade. O aplicativo não presume esse aviso pelo serviço desativado. Os passos variam por fabricante; a autorização continua manual. [Ajuda oficial do Android](https://support.google.com/android/answer/12623953?hl=pt-BR).

O serviço recebe troca de aplicativo sem solicitar conteúdo de janelas. O controle é voluntário, pode ser pausado/desativado e não impede desinstalação.

## Roteiro de validação física

A compilação e os testes locais não substituem este roteiro. Execute em um celular Android 12+; para Android 10/11, use a digitação como alternativa à fala.

1. **Atualização:** compare saldo, seleção, foco, curso, baralhos, variantes e histórico com a versão anterior.
2. **Estudo sem monitor:** conclua cinco atividades, leia a última explicação e confira resultado, avanço e ausência de bônus quando a sessão começou com saldo.
3. **Perfil:** salve nome/avatar, meta e preferências; feche e abra o aplicativo; confirme persistência. Reiniciar Demonstração deve preservar personalização e dados do Normal.
4. **Escuta e fala:** com voz/modelo inglês previamente instalados, ouça e grave. Confira a transcrição, grave novamente e confirme. Negue o microfone e teste ausência de modelo: deve haver alternativa digitada, sem resposta errada automática. Não há nota fonética, reconhecimento remoto ou download automático de modelo.
5. **Anki offline:** importe a amostra, confira cinco cards e duas mídias. O WAV é um tom de teste de 0,3 segundo, não uma fala. Importe também um APKG real antigo/atual. Teste estudo em modo avião, variantes, reimportação sem duplicação e histórico. Autoavaliação deve continuar rotulada como declaração pessoal.
6. **Catálogo:** pesquise no AnkiWeb, baixe, cancele e tente novamente. Teste falha de conexão e alternativa pelo navegador/importação manual. Não há sincronização de conta AnkiWeb.
7. **Dez ciclos:** em Demonstração, selecione uma rede, desative foco e inicie o controle. Consuma os 60 segundos; escolha trilha, revisão ou baralho; faça cinco atividades com quatro resultados positivos; leia a última explicação e toque em Concluir. O retorno deve ocorrer uma única vez. Repita até o sexto bônus, confira o teto, reinicie Demonstração e continue até dez ciclos.
8. **Exceções:** foco ativo, resultado abaixo de quatro, teto, controle pausado, aplicativo removido, rotação/reabertura e processo reiniciado. O foco não termina ao ganhar bônus; um retorno indisponível mantém o resultado e a explicação. Prática manual não deve abrir rede social.
9. **Acessibilidade:** fonte a 200%, teclado aberto, orientação, TalkBack, ordem de foco, ícone com máscaras diferentes e animações desativadas. Acerto/erro devem ser compreendidos sem depender da cor ou do movimento.

| Registro do teste | Resultado |
|---|---|
| Aparelho, Android e versão da rede | A preencher |
| Atualização e preservação dos dados | A preencher |
| Ativação e eventual configuração restrita | A preencher |
| Ciclos 1–6 e teto compartilhado | A preencher |
| Ciclos 7–10 após reiniciar Demonstração | A preencher |
| Foco, indisponibilidade da rede e retorno único | A preencher |
| Voz local, transcrição e alternativa digitada | A preencher |
| APKG real, mídia, reimportação e modo avião | A preencher |
| Texto ampliado, TalkBack e redução de movimento | A preencher |

Não há login, amigos ou ranking neste APK. Esses conceitos permanecem no painel de design. Tema escuro completo e publicação em loja não fazem parte desta entrega.

A restrição retira a rede do primeiro plano; não suspende serviços nem controla áudio de outros aplicativos. Navegadores, clones, tela dividida/PiP e resistência à alteração de data permanecem fora do protótipo.
