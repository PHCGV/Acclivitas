# Verificação — Pausa 0.3.0

Data: 03/11/2026. Pacote `br.com.pausa`, `versionCode=3`, versão `0.3.0`, Room 3. Implementação do plano de trilha A1/A2, Anki e ativação guiada. Relatórios anteriores: [0.1.0](verificacao-0.1.0.md) e [0.2.0](verificacao-0.2.0.md).

## Resultado local

**74 testes aprovados, zero falhas, zero erros e zero ignorados**, preservando a cobertura dos 44 anteriores e acrescentando 30 testes. APK release e APK de testes instrumentados compilados. Lint release: **zero erros e 14 avisos**. Assinatura compatível com o APK 0.2 e depuração desabilitada, verificadas no arquivo final de entrega.

| Conjunto | Testes | Verificação |
|---|---:|---|
| TimeRulesTest | 7 | Saldo, consumo, renovação, recompensa e teto originais |
| QuizTest | 4 | Seleção e pontuação originais |
| FocusReviewTest | 5 | Foco, limites/meia-noite, preservação do saldo, revisão 1/3/7 e seleção |
| StudyRulesTest | 4 | Respostas tipadas, normalização, acentos, transcrição final e autoavaliação |
| StudyRepositoryTest | 17 | Regressões: crédito/progresso idempotentes, retorno único, expiração, prática, foco e perfis |
| StudySessionsTest | 8 | Sequência/checkpoint, reprovação, perfis/níveis, snapshots, baralhos pequenos, variantes/reimportação, teto entre fontes e callbacks inválidos/repetidos |
| MigrationTest | 2 | Bancos reais nos esquemas 1 e 2, abertura em Room 3, dados preservados, sem bônus retroativos ou conclusão artificial de unidades |
| CourseBankTest | 1 | 24 unidades, 480 exercícios, IDs das 60 questões originais e composição das lições/checkpoints |
| ApkgImporterTest | 5 | Três contêineres, básico/invertido/lacuna, mídias, referência externa, amostra com PNG/WAV reais, arquivos inseguros/limites e cancelamento |
| DeckDownloaderTest | 4 | HTTPS/hosts, redirecionamentos e cookies, bytes/progresso, offline, HTTP/HTML inválidos, truncamento/tamanho e cancelamento |
| LocalSpeechTest | 4 | Reconhecedor local, transcrição final única, callbacks obsoletos, erros de permissão/modelo/silêncio e ausência de download de modelo |
| MonitorFlowTest | 3 | Restrição privada, confirmação, fallback HOME e foco com saldo |
| PausaUiTest | 7 | Lição/expiração, ajuda de ativação, foco, origem inválida, estudo sem monitor e prévia obrigatória/modo/revelação/autoavaliação |
| RestrictionUiTest | 2 | Restrição → escolha da fonte → última explicação → retorno à origem, recriação/histórico e app removido |
| VisualScreensTest | 1 | Renderização de início, curso, baralhos e configuração guiada em tamanho de telefone |
| **Total** | **74** | **Todos aprovados** |

Asserções e resultados JUnit estão em [evidências](evidencias-0.3.0/testes.json) e `evidencias-0.3.0/junit/`. Capturas renderizadas pelo Robolectric foram inspecionadas: [Hoje](evidencias-0.3.0/hoje.png), [trilha](evidencias-0.3.0/trilha.png), [baralhos](evidencias-0.3.0/baralhos.png), [ativação](evidencias-0.3.0/ativacao.png). São renderizações locais, não capturas de um celular físico.

## Dados e compatibilidade

As migrações 1→2→3 e 2→3 foram exercitadas a partir dos esquemas JSON reais exportados. Os arquivos dos esquemas 1 e 2 e `assets/english.json` foram comparados byte a byte com o ZIP 0.2 e permanecem iguais. O cenário v1 mantém 31 tentativas e suas 155 respostas, reconstrói progresso uma vez e não concede créditos antigos. O cenário v2 conserva saldo, seleção, geração, foco atravessando meia-noite, revisão existente, histórico e retorno já tratado. O processo retorna pausado conforme a regra anterior.

Tentativas antigas permanecem `LEGACY`. Tentativas novas preservam conteúdo e modo em snapshots. Resposta, progresso, conclusão e eventual bônus são registrados na mesma transação. A primeira confirmação grava o tratamento do retorno, impedindo outro retorno após recriação ou abertura pelo histórico. Variantes explicitamente editadas e progresso são conservados em reimportações da mesma coleção. Cards de pacotes distintos usam namespaces separados nas revisões.

## Importação e rede

Os formatos `collection.anki2`, `collection.anki21` e `collection.anki21b` foram testados com fixtures autorais. A fixture atual usa tabelas normalizadas, configurações protobuf e Zstandard, incluindo mídia também comprimida. A amostra distribuída tem cinco cards, PNG decodificável e WAV válido.

Foram baixados e lidos adicionalmente três pequenos pacotes públicos do próprio repositório Anki: [`media.apkg`](https://github.com/ankitects/anki/blob/main/pylib/tests/support/media.apkg), [`diffmodeltemplates-1.apkg`](https://github.com/ankitects/anki/blob/main/pylib/tests/support/diffmodeltemplates-1.apkg) e [`update1.apkg`](https://github.com/ankitects/anki/blob/main/pylib/tests/support/update1.apkg). Esses pacotes externos foram usados temporariamente e não são redistribuídos no ZIP. O teste opcional recebeu `PAUSA_ANKI_FIXTURES=/tmp/pausa3-real-anki` nesta execução; por isso não houve teste ignorado.

Os limites incluem arquivo de 250 MiB, descompactação efetiva de 1 GiB, 50 mil cards e proteção adicional de memória para textos/modelos extremos e janela Zstandard. O teste de pacote inseguro tenta travessia `../`; o de tamanho reduz artificialmente o limite para exercitar a rejeição. O cancelamento fecha o input e remove a área temporária. Não foram feitos ensaios de carga com um pacote real de 50 mil cards ou 1 GiB em um celular.

Não há execução de HTML/JavaScript nos cards. O leitor usa texto e mídia nativos com caminho limitado ao armazenamento privado. O catálogo é uma WebView separada, sem ponte JavaScript, acesso a arquivos/conteúdo ou permissão web de microfone. HTTPS/certificado inválido não é contornado. O cliente de download valida hosts e redirecionamentos, limita tamanho, cancela e apaga arquivos incompletos; cookies não são enviados a outro host.

Falhas de download e suporte local de fala foram testadas com conexões simuladas/shadows Android. **O download real dentro da WebView, os modelos de voz de fabricantes e a reprodução física não foram validados em aparelho.** O catálogo pode exigir login ou impor outras condições; o fluxo oferece navegador e importação manual quando o download integrado falhar.

## Compilação e APK

Ambiente: Linux, JDK 17, Gradle 8.13, AGP 8.13.2, Kotlin 2.2.21, SDK de compilação/alvo 36, mínimo 29. Testes locais Android: Robolectric 4.16, SDK 34, SQLite LEGACY; renderização visual nativa para as capturas.

```bash
./gradlew :core:test :app:testDebugUnitTest :app:lintRelease :app:assembleRelease :app:assembleDebugAndroidTest
```

[Log da execução](evidencias-0.3.0/gradle-verificacao.txt). O teste externo foi ativado pela variável citada acima. O teste instrumentado foi compilado, mas não executado por ausência de dispositivo.

O runtime novo é `zstd-jni 1.5.7-25`. A versão inicial candidata foi descartada depois da consulta aos [avisos oficiais de segurança](https://github.com/luben/zstd-jni/security/advisories). O AAR corrigido declara compilação 37, indisponível no SDK manager do ambiente. O build extrai e empacota os bytes oficiais de classes/JNI com a toolchain 36; seu manifesto mínimo é 21. A decisão, consequências e licenças estão no [registro técnico](decisions/001-estudo-local-e-anki.md). Não há atualização coletiva dos componentes existentes.

Verificações sobre `artifacts/pausa-0.3.0-release.apk`:

- `apksigner verify`: assinatura v2 válida e mesmo certificado do APK 0.2.
- Certificado SHA-256: `efe1e98aff120a3c31f8beab838534c7fb5520c4e479d9e5c1162471680c1516`.
- `apkanalyzer manifest debuggable`: `false`. Pacote/versões e SDKs conferidos no manifesto final.
- `zipalign -c -P 16 -v 4`: aprovado. JNI arm64 do Zstandard e Compose com segmentos ELF alinhados em 16 KiB.
- Permissões novas: internet e microfone. Microfone é opcional e solicitado somente ao iniciar gravação; sem permissão ampla de armazenamento, acesso a notificações ou leitura de conteúdo de janelas.

Evidências: [assinatura](evidencias-0.3.0/apksigner.txt), [depuração](evidencias-0.3.0/debuggable.txt), [manifesto](evidencias-0.3.0/manifest-release.xml), [alinhamento ZIP](evidencias-0.3.0/zipalign.txt), [ELF](evidencias-0.3.0/alinhamento-elf.txt) e [lint](evidencias-0.3.0/lint-release.txt). Os 14 avisos de lint são atualização sugerida de dependências existentes, atributo de acessibilidade usado a partir do SDK 31, falso positivo de ortografia em português, JavaScript deliberado apenas no catálogo isolado e sugestão de API alternativa de espaço disponível. Zero erros; os avisos foram revistos, sem supressão global.

## Revisão técnica

Foram revistos os caminhos conectados de origem/retorno, saldo e bônus, migração, renderização de conteúdo externo, separação de perfis, cancelamento e histórico. Durante a implementação foram corrigidos: compartilhamento indevido de IDs entre baralhos, mistura de sessões antigas e novas no caminho legado, aceitação de tipos de resposta incompatíveis, perda de variantes na reimportação e callbacks de reconhecedores anteriores. Os cenários relacionados têm cobertura automatizada.

O teste de interface do novo baralho precisou aguardar o carregamento assíncrono antes de clicar em Estudar, como o estado habilitado do botão exige. A captura via PixelCopy não é suportada adequadamente neste ambiente simulado; as capturas entregues usam desenho nativo da janela. Esses ajustes são de infraestrutura de teste e não substituem observação em aparelho.

## Validação no celular — pendente

`adb devices -l` retornou lista vazia. Não foi possível executar neste ambiente a ativação real, restrição de outras aplicações, download integrado real, mídia em modo avião, fala local do fabricante ou dez ciclos de bloqueio/liberação. O sucesso relatado pelo usuário na versão anterior é contexto, não evidência desses testes para 0.3.0.

Use o [guia e tabela de registro](atualizacao-0.3.0.md). Registre separadamente saída da rede do primeiro plano e qualquer reprodução por serviço independente. O Pausa não altera volume nem envia comandos globais de mídia. O aviso de configuração restrita pode continuar na distribuição por APK; não houve tentativa de contornar proteções ou garantia de aprovação pelo Google. [Orientação Android](https://support.google.com/android/answer/12623953?hl=pt-BR), [API de reconhecimento local](https://developer.android.com/reference/android/speech/SpeechRecognizer).
