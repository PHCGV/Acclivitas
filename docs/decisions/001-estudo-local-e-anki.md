# ADR-001 — sessões locais, importação Anki e runtime Zstandard

Status: aceito para o protótipo 0.3.0. Data: 03/11/2026.

## Contexto

O plano aprovado exige atualização sem perda de dados, estudo offline, conteúdo de terceiros não confiável e retorno único à rede. Baralhos e seus modelos podem mudar depois de uma sessão. Não há backend do Pausa nem sincronização Anki nesta etapa.

## Decisão

Manter Room e o módulo de regras. `startStudy(StudySource, originPackage?)` recebe lição, revisão ou baralho. Tentativas novas guardam fonte, modo, conteúdo serializado e respostas tipadas. Tentativas antigas preservam sua representação e renderer. Resposta, revisão, conclusão da etapa e bônus são transacionais. O registro persistido de retorno único continua comum às fontes.

Cards têm ID derivado de GUID/ordem do Anki; revisões usam também o ID do baralho e perfil para não misturar pacotes. A identidade do pacote usa criação da coleção e raízes de baralhos exportadas. Variantes editadas ficam separadas do conteúdo importado. Uma reimportação conserva essas variantes e o progresso; não carrega intervalos do autor. Renomear/recriar uma coleção ou mudar suas raízes pode representar outro pacote.

Importações são preparadas em cache privado e publicadas somente depois da validação. Mídias são movidas para uma pasta de importação exclusiva; falhas anteriores ao commit removem a pasta. Pastas antigas permanecem para servir os snapshots históricos. Temporários abandonados são limpos no próximo processo. Não há leitura arbitrária de caminhos: nomes do ZIP e caminhos de mídia são validados. Texto de cards é convertido para texto nativo, sem execução de scripts ou carregamento de mídia remota.

O catálogo usa outra superfície, uma WebView sem ponte JavaScript, acesso a arquivos ou conteúdo local. Downloads usam HTTPS e hosts oficiais permitidos, validam novamente redirecionamentos, não propagam cookies a outro host e obedecem limites/cancelamento. Falhas do site têm alternativa por navegador e seletor de arquivo. Nenhum URL com ticket ou cookie é registrado no diagnóstico.

A voz é opcional. TTS escolhe apenas vozes inglesas sem rede. O reconhecedor é criado exclusivamente pela API local 31+, com consulta de suporte/modelo instalado em 33+. Em 31/32 o serviço local é solicitado em inglês e erros de idioma/modelo levam à digitação. O app não baixa modelos nem cria o reconhecedor padrão remoto. Callbacks antigos/duplicados não submetem respostas; a confirmação fica com o usuário.

## Dependência Zstandard

Pacotes `.anki21b` precisam de Zstandard. Usar `zstd-jni 1.5.7-25`, que contém correções posteriores às versões até 1.5.7-13 e às correções de dicionários de outubro de 2026. Não usar uma versão antiga apenas para satisfazer a toolchain.

O AAR oficial mais recente declara `minCompileSdk=37`, enquanto seu manifesto declara `minSdk=21`. O SDK manager deste ambiente não oferece a plataforma 37. O build resolve o AAR oficial fixado, extrai seu `classes.jar` e suas JNI e os empacota sem mudanças, mantendo compile/target 36 e min 29 do aplicativo. Os testes JVM usam o JAR oficial da mesma versão para carregar JNI Linux. O APK contém as JNI Android, incluindo arm64 com segmentos de 16 KiB. Essa opção é explícita no Gradle; deve ser substituída pela dependência AAR direta quando a toolchain 37 estiver disponível e validada.

Licenças BSD do wrapper e Zstandard estão em `docs/licencas`. É a única nova dependência de runtime desta etapa. Componentes existentes não foram atualizados em bloco. [Avisos oficiais de segurança](https://github.com/luben/zstd-jni/security/advisories), [código e empacotamento](https://github.com/luben/zstd-jni).

## Alternativas e consequências

Executar templates Anki em WebView aumentaria a superfície de acesso a arquivos/scripts; foi escolhido texto e mídia nativos, com avisos para recursos avançados. Depender do AnkiDroid excluiria aparelhos sem ele instalado. Reconhecimento online contrariaria o funcionamento local aprovado. Substituir Room por sincronização remota aumentaria o escopo sem resolver esses requisitos.

Snapshots e mídias históricas ocupam espaço adicional, mas evitam resultados que mudam depois da importação. Limites de arquivo, texto e janela de descompressão protegem a memória do aparelho; pacotes extremos precisam ser divididos. Conteúdo A1/A2 continua sujeito a revisão pedagógica. O runtime Android e os serviços de voz precisam de validação física, separada dos testes JVM.
