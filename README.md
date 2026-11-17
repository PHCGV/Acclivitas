# Acclivitas 0.8.0 — protótipo Android

[English](README.en.md)

Em **Perfil → Preferências → Idioma principal** ou nas boas-vindas, escolha seguir o Android, usar português brasileiro ou usar inglês. Em português, os cursos disponíveis são inglês e espanhol. Em inglês, são português brasileiro e espanhol. Cada trilha mantém seu progresso.

Aplicativo de aprendizagem de idiomas e uso consciente de redes sociais, com cursos de inglês, espanhol e português brasileiro A1–B2 e baralhos Anki. Kotlin, Compose, Room e regras locais de saldo/foco. Android 10 ou superior. A busca no AnkiWeb precisa de internet; curso, revisões e baralhos importados funcionam offline.

## Entrega e atualização

- [APK release assinado](artifacts/acclivitas-0.8.0-release.apk)
- [Código-fonte compactado](artifacts/acclivitas-0.8.0-codigo-fonte.zip)
- [Instruções de atualização e testes no celular](docs/atualizacao-0.8.0.md)
- [Relatório de verificação](docs/verificacao-0.8.0.md)
- [Baralho de demonstração](samples/pausa-ingles-demonstracao.apkg)

Instale **sobre o Pausa existente**, sem desinstalar nem limpar seus dados. Pacote `br.com.pausa`, versão `0.8.0`, código `8`. A assinatura foi comparada com o APK 0.7.0: é a mesma. O build release não permite depuração, mas conserva a chave de teste anterior para permitir a atualização. A chave não acompanha as fontes.

As migrações Room **1 → 2 → 3 → 4 → 5 → 6 → 7** preservam seleção, saldo, foco, respostas, histórico e o registro de retorno único à rede. Quizzes antigos continuam no histórico e não se tornam etapas concluídas do curso. A renovação diária normal continua valendo. Após o reinício do processo, retome explicitamente o controle.

## Começar a usar

1. Abra **Configurar o Acclivitas** e siga as quatro etapas: explicação, aplicativos, consentimento/acessibilidade e verificação da conexão.
2. Ative o serviço manualmente no Android, volte ao Acclivitas e toque em **Iniciar controle**.
3. Se o Android mostrar **configuração restrita**, use a ajuda contextual e **Informações do Acclivitas**. O aviso pode permanecer na distribuição por APK; o app não o detecta automaticamente nem contorna a proteção. [Orientação do Android](https://support.google.com/android/answer/12623953?hl=pt-BR).
4. Você pode acessar **Idiomas** e **Baralhos** antes de ativar o monitor.

A interface diferencia acesso desativado, serviço aguardando conexão, controle pausado e controle ativo. A acessibilidade recebe eventos de troca de janela, sem leitura de seu conteúdo; `isAccessibilityTool=false`.

## Interface 0.8.0

A direção A aprovada foi integrada em Compose: boas-vindas azul com Liva, idiomas com próximo passo e progresso real, atividades em janelas de conversa, correções e resultados nativos. A pausa mostra a mensagem automaticamente e **Fazer uma lição** entra diretamente no estudo, preservando regras e retorno único. O painel inferior ocupa o restante da tela. No estudo manual, a escolha entre contar para o saldo e só estudar permanece. Fontes ampliadas, temas e redução de movimento continuam disponíveis.

Não há mudança no banco nem novas permissões. [Detalhes e evidências](docs/verificacao-0.8.0.md).

## Identidade, perfil e interface

A interface nativa implementa a direção [Pausa que vira prática](design/acclivitas/DESIGN.md), com azul #2074BA, vermelho #EE1D23, branco, Bricolage Grotesque e Source Sans 3 locais. **Hoje, Idiomas, Baralhos e Perfil** são os destinos principais. A **engrenagem no cartão de saldo** reúne modos de tempo, aplicativos, foco e acessibilidade, separado da identidade local. A seleção destaca redes conhecidas instaladas e mostra seus ícones do Android; nada é monitorado automaticamente.

Liva tem nove poses contextuais e movimentos únicos de 360–620 ms. Acerto recebe joinha; erro recebe indicador em sinal de não. As mãos internas permanecem azuis e sem faixa; os painéis de feedback usam cores semânticas, texto e símbolos. A faixa vermelha permanece no ícone. Redução de movimento local e animações desativadas no Android preservam poses e informações sem gestos animados.

Em **Perfil**, nome e avatar são locais, assim como objetivos e preferências de escuta/fala/movimento. **Aparência e sons** oferece tema do sistema, claro e escuro, além de efeitos sonoros opcionais; sons respeitam silêncio, vibração, Não perturbe, volume e atividade de voz. Nome/avatar/preferências são globais; estatísticas e progresso correspondem ao modo indicado. Uma sessão conta ao terminar cinco atividades independentemente da nota; metas não alteram os bônus. O histórico separa resultados verificados de declarações pessoais. Não há login, amigos ou ranking no APK.

A versão anterior entra diretamente no painel, com seus dados preservados. Uma instalação nova oferece a escolha de idioma e nível e **Começar a estudar sem monitor**. Capturas renderizadas da interface Android e limitações de validação estão no [relatório](docs/verificacao-0.8.0.md). A decisão técnica está no [ADR-002](docs/decisions/002-acclivitas-nativo.md).

## Curso e revisões

Em **Idiomas**, escolha **Espanhol** ou a trilha que corresponde ao idioma principal. A escolha também aparece nas boas-vindas e nas preferências. Cada trilha e modo de tempo preserva seu próprio nível, respostas e etapas. Ao voltar a um idioma, o último nível é retomado. A revisão e os totais da trilha correspondem ao curso selecionado. O histórico geral identifica o idioma de cada sessão e mantém seus snapshots.

**Inglês — Trilha por competências:** A1–B2, com 12 unidades A1, 12 A2, 24 B1 e 24 B2; 1.800 atividades e 72 produções abertas opcionais. Quatro lições e um checkpoint próprio por unidade, misturando contextos. B1/B2 apresentam atividades em inglês, ajuda em português sob demanda com uso registrado e explicações em português. Objetivos, fontes, localizadores e estado editorial estão no aplicativo e no [currículo](docs/curriculo-ingles-a1-b2.md). A revisão pedagógica independente permanece pendente.

**Inglês — Curso anterior — A1/A2:** preserva 24 unidades e 480 exercícios-base, incluindo as 60 questões e IDs anteriores. Seus checkpoints reutilizam conteúdo. O histórico antigo fica nesta trilha. A nova trilha é o padrão e, na atualização, herda apenas o nível selecionado, sem conclusões anteriores. Quem selecionou espanhol continua no espanhol.

**Espanhol:** A1, A2, B1 e B2; respectivamente 12, 12, 24 e 24 unidades. São 1.800 atividades: quatro lições de cinco por unidade e checkpoints próprios de cinco. Cada unidade tem um objetivo comunicativo e situações variadas, com referências QECR/MCER e Instituto Cervantes. O conteúdo pan-hispânico é autoral; quantidade de atividades não significa igual quantidade de textos diferentes. Consulte a [matriz e os limites pedagógicos](docs/curriculo-espanhol-a1-b2.md).

Em ambos, aprovação com pelo menos 4/5 libera a próxima etapa do nível. Etapas concluídas continuam disponíveis para revisão. As unidades começam recolhidas; uma pode ser ampliada por vez, e a unidade da próxima lição aparece azul com identificação textual. Escolher um nível ou concluir o percurso representa avanço no curso; não é certificação de proficiência.

Cada nova trilha de inglês e espanhol oferece **72 produções abertas opcionais**, após os checkpoints. **Aplicar o que aprendi** permite escrever ou conferir uma transcrição local, consultar um exemplo e avaliar quatro critérios. Rascunhos e produções concluídas ficam no histórico com a modalidade e versão da tarefa. Essas produções são autoavaliação, não passam pela correção binária, não liberam bônus e não bloqueiam avanço. Revisão pedagógica independente e validação de aprendizagem permanecem pendentes.

Acertos consecutivos agendam revisões em 1, 3 e 7 dias, mantendo 7 depois. Um erro reinicia a sequência e agenda para amanhã. A revisão geral prioriza exercícios já apresentados. Avanço, acertos/revisões e minutos liberados aparecem separadamente. O histórico permite reler as explicações das sessões antigas e novas.

A escuta seleciona uma voz do idioma instalada que não exija rede. Antes da sessão, **Posso falar agora** permite dispensar a fala e **Habilitar microfone** pede a permissão, quando há reconhecedor local. A gravação começa somente ao tocar em **Gravar frase no aparelho** e usa apenas `createOnDeviceSpeechRecognizer` no Android 12+. Onde a API permite, verifica o modelo local do idioma antes de ouvir. O usuário confere a transcrição final e pode gravar novamente antes de confirmar. É reconhecimento da frase, sem nota fonética de pronúncia. Sem permissão, reconhecedor/modelo ou diante de falha técnica, a repetição é trocada por uma lacuna da frase, sem microfone. **Não posso falar agora · trocar atividade** oferece a mesma opção durante a tarefa. Não há erro nem resposta registrada por falha técnica. A escuta tem alternativa escrita quando não há voz local.

No curso, contrações comuns e vírgulas fora de números são normalizadas: **I am fine, thank you / I'm fine thank you / I’m fine thank you**. A variante **I'm fine, thanks** foi cadastrada e explicada no exercício. Negação, acentos e valores numéricos são preservados. Formas ambíguas e gírias não são aceitas genericamente; baralhos continuam exigindo variantes explícitas. [Interpretação contextual com LLM local: prioridade futura](docs/evolucoes.md).

Anotações para as próximas versões: [tempo por lição configurável, mínimo de 10 minutos](tasks/tempo-por-licao.md), [plano de integração da LLM](tasks/llm-local.md), [pesquisa técnica com fontes](docs/pesquisa-llm-local.md) e [currículo por competências QECR com contextos variados](docs/curriculo-ingles-por-competencias.md). A proposta curricular inclui uma matriz A1/A2 e rastreabilidade; as unidades temáticas atuais ainda não foram substituídas. As mudanças de tempo e LLM continuam propostas futuras; esta entrega mantém as regras de bônus descritas abaixo.

O resultado é compacto; **Ver respostas e explicações** expande a revisão completa. A correção por questão e a última explicação continuam antes da conclusão.

## Meus baralhos e AnkiWeb

Use **Baralhos → Importar arquivo Anki (.apkg)**. O seletor Android concede acesso ao arquivo escolhido; não há permissão ampla de armazenamento nem dependência do AnkiDroid. A prévia apresenta quantidade, exemplos, mídias e incompatibilidades. Escolha obrigatoriamente:

- **Resposta verificável:** configure frente e resposta ou use o modelo do card. Na biblioteca, edite as variantes aceitas, uma por linha. A comparação normaliza Unicode, caixa, espaços e pontuação final, preservando acentos e diferenças internas.
- **Autoavaliação:** revele o verso e escolha **Lembrei** ou **Não lembrei**. Esses resultados são identificados como declarações pessoais nas estatísticas.

Pacotes antigos e atuais com `collection.anki2`, `collection.anki21` ou `collection.anki21b` são reconhecidos, incluindo Zstandard/protobuf. Cards básicos, invertidos e lacunas, imagens e áudio locais são lidos por componentes nativos. JavaScript não é executado nos cards. Modelos avançados, oclusões, LaTeX e filtros incompatíveis recebem aviso e podem ficar disponíveis apenas para leitura/autoavaliação.

Reimportar o mesmo baralho atualiza seus cards sem duplicar a coleção, apagar progresso ou substituir variantes cadastradas. Não são importados histórico ou intervalos do autor. Sessões guardam uma cópia do conteúdo e do modo, preservando resultados anteriores. Mídias antigas são conservadas para o histórico; apagar os dados locais também remove essas mídias.

Limites: 250 MiB por pacote, 1 GiB descompactado e 50 mil cards. Há limites adicionais de memória para textos/modelos extremos: 50 mil caracteres de campos por card, 100 mil renderizados, 16 milhões de caracteres de campos por pacote e janela Zstandard de 32 MiB. Pacotes incompatíveis ou sem espaço são rejeitados sem publicar um baralho parcial. Exporte um subconjunto menor se necessário.

Em **Buscar no AnkiWeb**, pesquise no catálogo público dentro de uma WebView isolada. Toque em **Download** para baixar e abrir a mesma prévia. Há progresso, tamanho quando informado pelo site, cancelamento e recuperação por navegador/importação manual. O catálogo pode impor login, limites ou mudanças próprias. Não há sincronização com conta AnkiWeb. A WebView não tem ponte JavaScript para o banco ou monitor e não é usada para renderizar cards.

## Saldo, foco e retorno

| Modo de tempo | Cota inicial | Bônus por aprovação | Teto |
|---|---|---|---|
| Demonstração | 60 segundos | 30 segundos | 6 bônus até reiniciar a demonstração |
| Normal | 30 ou 60 minutos/dia | 5 minutos | 6 bônus/dia |

Trilha, revisão e baralhos compartilham o teto. Antes de cada sessão, escolha **Contar para o saldo** ou **Só estudar**. Sessões que optam pelo saldo podem conceder bônus **mesmo com saldo disponível**, com cinco atividades e pelo menos quatro resultados positivos. Só estudar registra aprendizado e avanço sem conceder tempo. Baralhos com menos de cinco cards utilizáveis permitem estudo livre. A escolha e a elegibilidade ficam congeladas na sessão; tentativas anteriores não passam a receber bônus retroativamente.

O bloqueio oferece **Continuar trilha**, **Revisar** ou **Estudar baralho**. Após a correção da última atividade, **Concluir** revalida o acesso e tenta voltar à rede de origem uma única vez. Práticas abertas manualmente não abrem redes. Foco ativo, reprovação, expiração, controle pausado e teto de bônus impedem esse retorno com uma explicação.

Cada modo pode ter um foco diário opcional, incluindo travessia de meia-noite. Durante o foco não há consumo de saldo; estudar e conquistar bônus elegíveis não encerra o foco. Seleção ou modo alterados pausam o controle. Reiniciar demonstração apaga suas sessões, revisões e avanço, preservando o modo Normal e os baralhos importados.

## Compilar e testar

Abra a pasta `android/` no Android Studio. Ela contém o projeto Gradle e os módulos `app` e `core`. A pasta `ios/` está reservada para a futura versão.

Requisitos: JDK 17, SDK Platform 36, Build Tools 36.0.0, Platform Tools e internet na primeira compilação. Wrapper Gradle 8.13 incluído. Configure `sdk.dir` em `android/local.properties`, que não acompanha a distribuição.

```bash
./android/gradlew -p android :core:test :app:testDebugUnitTest :app:lintRelease :app:assembleRelease :app:assembleDebugAndroidTest
```

O APK sai em `android/app/build/outputs/apk/release/app-release.apk`. O projeto usa a configuração de assinatura `debug` também no build release para manter a chave local já existente; outra máquina com outra chave não produz um APK compatível com a instalação anterior. Preserve a chave original fora do ZIP. A opção `isDebuggable=false` é explícita no release.

A dependência `zstd-jni 1.5.7-25` inclui correções recentes. O build extrai `classes.jar` e as bibliotecas JNI oficiais do AAR, sem modificar seus bytes: o AAR declara SDK de compilação 37, indisponível no repositório SDK deste ambiente, embora seu manifesto mínimo seja 21. Essa separação permite usar o runtime corrigido com a toolchain 36 existente. Consulte o [registro técnico](docs/decisions/001-estudo-local-e-anki.md).

Os testes Android locais usam Robolectric SDK 34/SQLite LEGACY. O teste externo opcional de compatibilidade aceita a pasta `PAUSA_ANKI_FIXTURES` com pacotes públicos de referência do Anki; sem ela, apenas esse teste é ignorado. Os resultados desta entrega, incluindo eventuais testes opcionais ignorados por falta dessa pasta, estão no [relatório 0.8.0](docs/verificacao-0.8.0.md). O APK de testes instrumentados foi compilado; sua execução depende de um aparelho. **O teste instrumentado apaga os dados do Acclivitas no aparelho de teste.**

## Privacidade e limites

Apenas busca/download usa a internet. Não há servidor do Acclivitas, conta própria, anúncios, pagamentos ou envio de áudio. O catálogo AnkiWeb e seus cookies são geridos pela WebView; os dados de estudo ficam no armazenamento privado. Backup/transferência Android estão excluídos. **Apagar meus dados locais** remove dados de estudo e mídias; cookies do site pertencem à WebView e não são uma conta sincronizada do Acclivitas.

O controle voluntário pode ser desativado ou desinstalado. A Activity de restrição tira a rede do primeiro plano, mas não suspende seus serviços, não altera volume e não comanda reprodutores. Áudio independente pode continuar em segundo plano. Navegadores, clones, tela dividida/PiP e resistência à alteração de data continuam fora desta prova técnica. O APK não representa aprovação do Google Play ou garantia de ausência de avisos do Android.

Relatórios anteriores: [0.1.0](docs/verificacao-0.1.0.md), [0.2.0](docs/verificacao-0.2.0.md), [0.3.0](docs/verificacao-0.3.0.md) e [0.4.0](docs/verificacao-0.4.0.md).

## Bancada local de avaliação da LLM

O experimento independente em [bench/](bench/README.md) executa Gemma 3 1B com LiteRT-LM na CPU e compara StudyRules, regressão logística e composições experimentais. Há 124 candidatos, revisão humana com sugestões inicialmente ocultas e relatórios CSV/JSON/HTML. O protocolo de pesos usa validação interna por famílias e conserva as rodadas anteriores. Inicie com `./bench/run.sh` e abra http://127.0.0.1:8765. Consulte os [resultados de pesos e variantes](bench/evidence/PESOS-V2-2026-11-05.md). Essa bancada não modifica o APK nem concede minutos. Para inglês e espanhol, a [estratégia oficial em avaliação](bench/README.md#gemma--random-forest-para-inglês-e-espanhol) combina Gemma com Random Forest.
