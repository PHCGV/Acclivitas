# Verificação do Acclivitas 0.8.0

Entrega da direção A aprovada para as telas nativas de boas-vindas, idiomas, atividades, correções, resultado e pausa. Kotlin/Compose; pacote `br.com.pausa`; versão 0.8.0, código 8. Não é uma WebView do protótipo: usa os dados, o curso, as mídias e as respostas reais do aplicativo.

## Mudanças verificáveis

- Composição azul com a Liva existente, cards de conversa, superfície de resposta contínua e gesto específico para acerto/revisão.
- Progresso real, unidade atual, histórico, cursos anteriores e inglês/espanhol A1–B2 mantidos. A ação inicial da trilha fica visível na configuração de telefone do teste.
- Confirmação e avanço fixos no rodapé; alternativas curtas em duas colunas e textos longos/fonte ampliada em uma coluna; banco de expressões nas lacunas que o oferecem.
- Escuta, reconhecimento local, fallback escrito, Anki, produção aberta e rubricas preservados pelos testes existentes.
- Pausa com animação única por ocorrência, redução de movimento e controles disponíveis independentemente da animação. Sem botão para revelar mensagem e sem subtítulo de temporizador. Painel inferior contínuo.
- Início direto do estudo quando existe origem de bloqueio válida. Mantém seleção de sessão no estudo manual. O motor existente revalida origem, elegibilidade, foco e retorno único; a última explicação permanece antes de concluir.

## Resultado final

- **128 testes aprovados:** 26 no módulo de regras e 102 no aplicativo; um caso externo opcional do Anki foi ignorado. Zero falhas ou erros.
- **Lint:** zero erros e 14 avisos registrados no relatório.
- **APK release:** 24,48 MiB, versão 0.8.0/código 8, depuração desativada. Pacote, certificado e permissões conferidos. Certificado SHA-256: `efe1e98aff120a3c31f8beab838534c7fb5520c4e479d9e5c1162471680c1516`, idêntico ao 0.7.0.
- **Dados:** doze fontes de armazenamento, regras e monitor comparadas byte a byte com o pacote 0.7.0, sem alteração. Banco permanece no esquema 7, sem nova migração.
- **Celular:** nenhuma validação física realizada; instalação sobre a versão anterior e dez ciclos no aparelho continuam pendentes.

[Capturas da interface Android](evidencias-0.8.0/visao-geral.png) · [APK](../artifacts/acclivitas-0.8.0-release.apk) · [Fontes](../artifacts/acclivitas-0.8.0-codigo-fonte.zip) · [Checksums](../artifacts/acclivitas-0.8.0-SHA256SUMS.txt).

## Testes locais

Comando usado (JDK 17):

```sh
./gradlew :core:test :app:testDebugUnitTest :app:lintRelease :app:assembleRelease :app:assembleDebugAndroidTest --console=plain
```

O teste inicial da nova interface falhou na ausência da nova boas-vindas e passou depois da integração. Os testes antigos foram adaptados aos seletores acessíveis dos níveis, à ação fixa do rodapé e ao início direto pelo bloqueio; suas verificações de saldo, histórico, produção, mídia e retorno foram mantidas.

Resultados e contagens finais em [entrega.json](evidencias-0.8.0/entrega.json), [log Gradle](evidencias-0.8.0/gradle-verificacao.txt) e [resultados JUnit](evidencias-0.8.0/junit/). O caso opcional de pacotes oficiais externos do Anki depende de `PAUSA_ANKI_FIXTURES`; sem essa pasta, somente esse caso é ignorado, como já ocorria antes.

Inclui teste novo do caminho boas-vindas → curso real → resposta → correção e da presença da ação principal. Inclui teste da mão que expande, estabiliza, não reinicia com recomposição e respeita redução de movimento. Os testes existentes cobrem migrações, teto compartilhado, isolamento dos cursos/perfis, respostas repetidas, foco, importação e retorno único. O APK de teste instrumentado foi compilado, não executado no aparelho.

O lint e as capturas nativas renderizadas estão em [evidencias-0.8.0](evidencias-0.8.0/). As capturas usam Robolectric/SDK 34; não são fotos de um telefone. Não houve mudança nas permissões ou no esquema de banco nesta versão visual. O relatório de entrega compara certificado, permissões e fontes do armazenamento/regras com a entrega anterior.

## Revisão e limitações

Revisão local de correção, arquitetura, legibilidade, segurança e custo de renderização. Reutiliza a tipografia, vetores, temas, serviços e repositórios existentes, sem dependência nova. A lógica de persistência e de bônus não foi reimplementada na apresentação. A animação termina e não mantém um loop de composição.

Nenhum aparelho conectado foi encontrado por `adb devices -l`. Não foram validados dez ciclos físicos, comportamento de apps sociais e áudio, desempenho/consumo no telefone, TalkBack real, instalação por cima no dispositivo ou o reconhecimento de voz específico de um aparelho. A compatibilidade criptográfica da atualização é verificada localmente; a preservação de dados é sustentada pelos testes e pela ausência de alteração no armazenamento.

A chave de teste anterior é mantida para atualização. O release tem depuração desativada; isso não garante ausência de avisos de instalação/configuração restrita no Android. A chave privada não acompanha as fontes.
