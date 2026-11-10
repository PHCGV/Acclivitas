# Verificação — Acclivitas 0.7.0

Data: **06/11/2026**. Pacote `br.com.pausa`, versão `0.7.0`, código `7`, Room `7`. [APK](../artifacts/acclivitas-0.7.0-release.apk), [fontes](../artifacts/acclivitas-0.7.0-codigo-fonte.zip), [checksums](../artifacts/SHA256SUMS-0.7.0), [atualização](atualizacao-0.7.0.md).

## Resultado automatizado

**126 testes aprovados, zero falhas e um teste opcional ignorado**, entre 127 casos descobertos. Core: 26 aprovados; aplicativo: 100 aprovados e um ignorado. O teste opcional `ApkgImporterTest.external official Anki compatibility fixtures when supplied` não executou porque a pasta externa `PAUSA_ANKI_FIXTURES` não foi fornecida. Os demais testes de importação executaram.

Lint release: **zero erros e 14 avisos**. APK release e APK de testes instrumentados compilados com sucesso. Não houve execução de instrumentação em aparelho.

Comando da verificação completa:

```bash
./gradlew :core:test :app:testDebugUnitTest :app:lintRelease :app:assembleRelease :app:assembleDebugAndroidTest --console=plain
```

JDK 17, Gradle 8.13, SDK local, Robolectric SDK 34 e SQLite LEGACY nos testes Android. [Log](evidencias-0.7.0/gradle-verificacao.txt), [contagens por suíte](evidencias-0.7.0/testes.csv), [JUnit](evidencias-0.7.0/junit/), [lint](evidencias-0.7.0/lint-release.txt).

## Comportamento e dados

- Nova trilha padrão de inglês A1–B2, com seleção separada do **Curso anterior — A1/A2**. Apresentação, preferências, curso e próximas sessões usam o curso selecionado.
- Nível separado por curso e modo Normal/Demonstração. Revisão, retomada, etapas e totais consultam `courseId`. Orçamento e teto de seis bônus continuam compartilhados.
- Migrações dos esquemas anteriores até Room 7. O teste específico 6→7 usa dados reais do esquema exportado, duas opções de idioma selecionado, níveis nos dois modos, saldo utilizado, conclusões e snapshots históricos. Preserva `itemsJson` e `taskJson` byte a byte, atribui curso ao histórico conhecido e mantém baralhos sem inferência.
- Na atualização, inglês novo herda apenas o nível. Conclusões antigas continuam no legado. Seleção de espanhol permanece.
- Ajuda em português é opcional, persiste em `helpedItemIds` e `helpUsed` e aparece no detalhe da resposta. Consultar ajuda não reescreve o conteúdo congelado nem concede bônus.
- Checkpoints próprios nos cursos estruturados. Alternativa sem áudio conserva texto, pergunta e escolhas de compreensão. A alternativa sem microfone do inglês novo fornece a palavra delimitada para não exigir adivinhar um nome ou dado omitido.
- Produções abertas em inglês e espanhol têm snapshot, idioma, curso, modalidade, rascunho, exemplo e quatro critérios de autoavaliação. Não alteram acertos verificados, saldo ou avanço de lições. Exclusão dos dados e reinício da Demonstração continuam respeitando seus escopos.

Os fluxos Compose/Robolectric verificam sessão B1 concluída com alternativas escritas e ajuda, retorno ao curso anterior sem conclusões misturadas, B2 com objetivo/fontes e produção aberta inglesa concluída sem bônus, além das regressões existentes de espanhol, Anki, saldo, foco e navegação.

## Conteúdo e rastreabilidade

A nova trilha contém **72 unidades: 12 A1, 12 A2, 24 B1 e 24 B2**, com quatro lições de cinco itens e um checkpoint próprio de cinco itens por unidade: **1.800 atividades verificáveis**. Inclui **72 aplicações abertas opcionais**. Situações-base são retomadas em diferentes modalidades; o total de itens não representa 1.800 textos independentes.

O [currículo inglês](curriculo-ingles-a1-b2.md) registra fontes primárias, edição, quadro, faixa e localizador do descritor selecionado, matriz das unidades e limites da associação editorial. O conteúdo é autoral. QECR é uma referência para planejamento e descrição de competências, sem prescrever o número de unidades ou a nota de avanço do aplicativo. English Profile é referência metodológica pública, sem reprodução de seu banco ou alegação de endosso. A interface identifica revisão pedagógica pendente.

Os testes conferem contagens, identificadores, referências, contextos por unidade/lição, respostas, codec e independência dos checkpoints. O gerador reproduz o JSON empacotado. A [conferência de conteúdo](evidencias-0.7.0/conteudo-validacao.txt) registra contagens, localidades e hash. Esses testes não comprovam adequação psicométrica ou domínio global do nível.

Os arquivos de inglês anterior e espanhol foram comparados byte a byte com o APK 0.6.0 e os fontes locais. [Hashes dos conteúdos](evidencias-0.7.0/conteudos-sha256.txt).

| Conteúdo preservado | SHA-256 |
|---|---|
| `english_a1_a2.json` | `7c881fb394e5521355c19baf92720285972a86cde41ccf0672cb474401f9b62a` |
| `english.json` | `276116f18179d445fcc1e6284f266028aac979b5b7d62b45d920356237c69340` |
| `spanish_a1_b2.json` | `5e61c71cf9fffb6b12abe5c1bb490a48fe228c9ac39e4abca432850fe3ab931d` |

## Telas e pacote

Renderizações da interface Android inspecionadas: [inglês B1](evidencias-0.7.0/telas/ingles-b1.png), [atividade e ajuda](evidencias-0.7.0/telas/ingles-ajuda.png), [curso anterior](evidencias-0.7.0/telas/ingles-anterior.png), [fontes B2](evidencias-0.7.0/telas/ingles-b2-fontes.png) e [produção B2](evidencias-0.7.0/telas/ingles-b2-producao.png). Textos longos usam tipografia de leitura e largura inteira; são telas nativas renderizadas pelo Robolectric, não capturas de aparelho físico.

Assinatura verificada com apksigner, mesmo certificado SHA-256 de 0.6.0: `efe1e98aff120a3c31f8beab838534c7fb5520c4e479d9e5c1162471680c1516`. Verificação de alinhamento de páginas de 16 KB aprovada. APK release sem `application-debuggable`, Android mínimo 29 e alvo 36. Evidências: [assinatura](evidencias-0.7.0/assinatura.txt), [alinhamento](evidencias-0.7.0/zipalign.txt), [metadados](evidencias-0.7.0/apk-metadata.txt).

O pacote de fontes foi descompactado logicamente e comparado com os arquivos locais. Exclui SDK/cache/builds, `local.properties`, chaves e bancos locais. A bancada independente em `bench/` não é integrada à correção do aplicativo; alterações preexistentes nessa bancada não fizeram parte desta implementação.

## Limitações

Não houve instalação ou execução em aparelho físico nesta entrega. Voz offline, disponibilidade de modelos por região, transcrição local e atualização sobre dados de um aparelho precisam de verificação física. O APK de instrumentação foi compilado; o teste existente limpa dados e não foi executado.

Revisão pedagógica independente, análise de dificuldade/distrações e estudo de aprendizagem com alunos permanecem pendentes. Repetição com transcrição não mede pronúncia, fluência ou interação espontânea; tarefas objetivas apoiam competências, e autoavaliação de produção não constitui validação externa. Concluir etapas não certifica A1, A2, B1 ou B2.
