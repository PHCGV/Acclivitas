# Verificação — Acclivitas 0.6.0

Data da conclusão: **06/11/2026**. Pacote `br.com.pausa`, versão `0.6.0`, código `6`, banco Room `6`. [APK](../artifacts/acclivitas-0.6.0-release.apk), [fontes](../artifacts/acclivitas-0.6.0-codigo-fonte.zip), [checksums](../artifacts/SHA256SUMS-0.6.0), [guia de atualização](atualizacao-0.6.0.md).

## Resultado

**121 testes aprovados, zero falhas e um teste opcional ignorado** entre 122 casos descobertos. Core: 26 aprovados. Aplicativo: 95 aprovados e um ignorado. O caso ignorado é `ApkgImporterTest.external official Anki compatibility fixtures when supplied`: a pasta externa `PAUSA_ANKI_FIXTURES` não estava disponível. Os demais testes de importação foram executados.

Lint release: **zero erros e 14 avisos**. Compilação release e APK de instrumentação concluídos. O APK de instrumentação não foi executado em aparelho; o teste existente limpa os dados do aplicativo e não deve ser usado em aparelho com dados pessoais.

Evidências: [log Gradle](evidencias-0.6.0/gradle-verificacao.txt), [suítes e contagens](evidencias-0.6.0/testes.csv), [XMLs JUnit](evidencias-0.6.0/junit/), [lint](evidencias-0.6.0/lint-release.txt).

Comando executado, usando JDK 17 e a SDK local configurada em `local.properties`:

```bash
./gradlew :core:test :app:testDebugUnitTest :app:lintRelease :app:assembleRelease :app:assembleDebugAndroidTest --console=plain
```

## Funcionalidades verificadas

- Seletor Inglês/Espanhol na apresentação, trilha e preferências; navegação principal chamada Idiomas. Inglês oferece A1/A2 e espanhol A1/A2/B1/B2.
- Nível lembrado por idioma e modo de tempo; seleção global persistida. Trocas não renovam orçamento, geração ou teto de bônus.
- Revisões e retomadas de sessões separadas pelo idioma congelado na tentativa. Histórico geral identifica idiomas e conserva snapshots.
- Catálogo espanhol com 72 unidades, 1.800 atividades verificáveis e 72 aplicações abertas. Quatro lições e checkpoint próprio por unidade, com contextos variados e referências versionadas. Totais de etapas calculados: 60 nos níveis A1/A2 de espanhol e 120 em B1/B2.
- Rubricas e produções abertas em registros próprios: rascunho, conclusão, exemplo, quatro critérios, modalidade e snapshot da tarefa. Autoavaliação não altera acertos verificados, avanço de lição ou saldo. Reiniciar Demonstração remove suas produções sem atingir o modo Normal.
- Correção espanhola preserva acentos, ñ e valores numéricos; aceita sinais invertidos opcionais e seus espaços. Contrações inglesas continuam exclusivas do inglês.
- Alternativas escritas para fala e escuta registram a modalidade substituta no snapshot; a lacuna conserva palavras Unicode inteiras. Voz e reconhecimento recebem o idioma da atividade e não selecionam inglês como substituto do espanhol.

Os testes nativos Compose/Robolectric exercitaram seleção até B2, recriação da Activity, retorno ao inglês e produção aberta concluída sem bônus. Capturas inspecionadas: [trilha espanhola B2](evidencias-0.6.0/telas/espanhol-b2.png) e [produção e rubrica](evidencias-0.6.0/telas/espanhol-producao.png). São renderizações da interface Android, não capturas de um aparelho físico.

## Migração e preservação do inglês

Testes migraram esquemas reais exportados das versões anteriores. A migração 5→6 foi exercitada com orçamento usado, nível inglês A2, conclusão anterior, tentativa incompleta com snapshot antigo e tentativa de baralho. O snapshot permaneceu idêntico, a sessão inglesa pôde ser retomada, o espanhol começou em A1 e passou a lembrar seu próprio nível. Tentativas antigas de baralho não recebem idioma inferido.

Os arquivos de conteúdo inglês do APK 0.6.0 foram comparados byte a byte com o APK 0.5.0 e com os fontes locais: **idênticos**.

| Arquivo | SHA-256 |
|---|---|
| `course/english_a1_a2.json` | `7c881fb394e5521355c19baf92720285972a86cde41ccf0672cb474401f9b62a` |
| `english.json` | `276116f18179d445fcc1e6284f266028aac979b5b7d62b45d920356237c69340` |

As 60 questões e seus IDs foram preservados. A reorganização do inglês por competências não integra esta entrega.

## Conteúdo espanhol

O [documento curricular](curriculo-espanhol-a1-b2.md) registra fontes primárias, edição, localizadores, matriz das 72 unidades e limites de cobertura. O gerador reproduziu exatamente o arquivo empacotado; o JSON extraído do APK também é idêntico ao arquivo validado.

SHA-256 de `spanish_a1_b2.json`: `5e61c71cf9fffb6b12abe5c1bb490a48fe228c9ac39e4abca432850fe3ab931d`.

A revisão editorial corrigiu passagens B1/B2 com português no texto-alvo, substituiu os modelos das 72 aplicações por respostas próprias, acrescentou materiais fictícios para tarefas que exigem fontes e delimitou lacunas e respostas de extração. O corpus combina 360 situações-base e diferentes modalidades; não contém 1.800 textos independentes.

**Limite pedagógico:** o mapeamento atual é uma associação editorial a escalas/faixas QECR e inventários PCIC candidatos. A seleção e auditoria de descritores individuais, a revisão pedagógica independente e a avaliação de eficácia permanecem pendentes. O curso não emite certificação nem comprova proficiência B2 pela conclusão. Instruções e algumas alternativas usam português como apoio; isso não equivale a um exame realizado integralmente em espanhol.

## APK, assinatura e alinhamento

- APK release: **25.357.258 bytes**; `applicationId=br.com.pausa`, `versionCode=6`, `versionName=0.6.0`, Android mínimo 29 e alvo 36.
- Release sem `application-debuggable`, conferido nos [metadados](evidencias-0.6.0/metadados.txt).
- Assinatura APK verificada, com certificado idêntico ao APK 0.5.0. SHA-256 do certificado: `efe1e98aff120a3c31f8beab838534c7fb5520c4e479d9e5c1162471680c1516`. [Verificação atual](evidencias-0.6.0/assinatura-0.6.0.txt), [comparação anterior](evidencias-0.6.0/assinatura-anterior.txt).
- `zipalign -c -P 16 4` aprovado. [Resultado](evidencias-0.6.0/alinhamento.txt).
- Fontes compactadas sem SDK, caches, `local.properties`, chaves ou dados locais de uso.

## Verificação física pendente

Ainda precisam ser executados no aparelho: instalação sobre uma base com dados reais, voz/modelos locais espanhóis, permissão de microfone, comportamento de serviços por fabricante, monitor em segundo plano e retorno à rede. Os testes de software não validam qualidade de pronúncia, sotaques de vozes instaladas nem eficácia educacional.

Não houve instalação em aparelho do usuário ou publicação em loja. A bancada de LLM não foi integrada ao aplicativo; produções abertas usam autoavaliação explícita.
