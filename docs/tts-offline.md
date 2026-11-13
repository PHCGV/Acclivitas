# TTS offline — branch tts

Base: master `14eed94`, sem alterar banco, currículo, correção, bônus ou reconhecimento de fala.

## Implementação

As atividades Android LISTEN e SPEAK usam Piper/VITS em ONNX através de sherpa-onnx 1.12.32. `LocalVoice` mantém sua interface e passa a usar `PiperSpeech`. A fala de referência deixa de depender de uma voz instalada pelo sistema. O microfone continua com o reconhecedor local existente; TTS não avalia pronúncia.

| Idioma | Modelo | Saída |
|---|---|---|
| Inglês dos EUA | `en_US-ljspeech-medium` | mono, 22.050 Hz |
| Espanhol da Espanha | `es_ES-carlfm-x_low` | mono, 16.000 Hz |

Uma voz fica carregada por controlador. Inferência CPU com duas threads e operações de arquivo ficam fora da UI. O modelo, tokens e dados eSpeak são locais; não existe endpoint HTTP no caminho de síntese. O download acontece no computador durante a preparação do build. Nenhum download de voz começa no aparelho. A escolha prefere o locale exato e, se ausente, outra voz do mesmo idioma; idiomas sem pacote ficam indisponíveis.

Android copia a voz para armazenamento privado excluído de backup, com diretório identificado pelo checksum da distribuição. O marcador é escrito depois da cópia. A reprodução usa AudioTrack e foco de áudio. Parar, sair da tela, começar uma gravação ou perder foco invalida a geração e impede callbacks antigos de afetarem a próxima atividade. Erros seguem a alternativa escrita já existente, sem registrar uma resposta errada.

No iOS, `ios/LocalTTS` é um pacote Swift local, com adaptador C para a mesma família de modelos, reprodução AVAudioPlayer e `ActivityAudioButton` em SwiftUI. O pacote interrompe ao sair, trocar atividade, perder a cena ativa ou receber interrupção de áudio. A síntese serial retém só a voz selecionada e cancela pedidos obsoletos. O aplicativo iOS completo ainda não existe neste repositório: o componente está pronto para ser incorporado à futura tela nativa, e não foi ligado à prévia HTML.

## Preparação e execução

Python 3.9+ e acesso à internet são necessários só para preparar as dependências. Arquivos grandes e SDKs não são versionados. Os dois modelos e os runtimes têm versão/URL/SHA-256 em `tts/models.lock.json`; checksum divergente interrompe a preparação. A extração rejeita caminhos e links que escapem da pasta de destino.

Android, na raiz do repositório:

```sh
python3 tools/prepare-tts.py --platform android
./android/gradlew -p android :core:test :app:testDebugUnitTest :app:assembleDebug
```

O build exige JDK 17 e Android SDK 36 conforme o README. `preBuild` informa o comando de preparação se faltarem os arquivos TTS. Os modelos são assets do APK, com ONNX sem compressão. O pacote acrescenta aproximadamente 117 MiB de modelos/dados descompactados, além das bibliotecas nativas; o tamanho final do APK ainda precisa ser medido. A inspeção dos quatro ELF arm64 do AAR fixado encontrou segmentos LOAD alinhados em 16 KiB; isso não substitui a inspeção do APK final.

iOS, na raiz:

```sh
python3 tools/prepare-tts.py --platform ios
```

Depois adicione `ios/LocalTTS` como pacote local no Xcode e vincule o produto `AcclivitasTTS` ao target iOS 15+. A preparação copia os XCFrameworks oficiais de iOS/simulador para `Vendor/`, adiciona module maps de texto e copia os recursos para o pacote; não modifica os binários. Não use a distribuição `ios-no-tts`.

```swift
import AcclivitasTTS

ActivityAudioButton(text: item.speakText, language: "es", locale: "es-ES") {
    // Mostrar a versão escrita, sem contar falha técnica como erro do aluno.
}
```

Também é possível usar `PiperSynthesizer` para obter PCM local e ligar ao reprodutor do host. Chamadas retornam no main thread; uma nova solicitação ou `cancel()` suprime callbacks anteriores. As APIs limitam o texto a 2.000 caracteres e a velocidade a 0,5–1,5.

## Verificação desta branch

- Nove cenários do harness Swift/C passaram no Mac arm64: PCM inglês/espanhol, idioma sem suporte, vazio, texto longo, velocidade NaN, pedido obsoleto, cancelamento e modelo ausente. Dados medidos em `tts/evidence/macos-smoke.json`; são resultados do Mac, não de celulares.
- Quatro testes Python passaram: asset válido, bloqueio de traversal, bloqueio de link externo e suporte a link interno de XCFramework.
- O harness compila também o componente SwiftUI/AVFoundation. A suíte XCTest do pacote fica disponível para execução em simulador iOS com Xcode.
- A compilação Android neste Mac chegou à configuração do projeto com o Java 21 do IntelliJ, mas foi bloqueada pela ausência do toolchain JDK 17. Também não há Android SDK instalado. Não foi gerado ou testado APK novo.
- `swift test` encontrou uma instalação local de SwiftPM/llbuild incompatível. O harness com `swiftc` e SDK macOS 15.5 compatível foi usado; build/link iOS e teste em iPhone ainda estão pendentes.

Reproduzir os testes locais:

```sh
python3 -m unittest discover -s tts/tests -p 'test_*.py'
python3 tools/prepare-tts.py --platform all
ACCLIVITAS_SWIFT_SDK=/Library/Developer/CommandLineTools/SDKs/MacOSX15.5.sdk zsh tools/test-tts-macos.sh
```

Em um Mac com toolchain consistente, omita `ACCLIVITAS_SWIFT_SDK`: o script usa o SDK ativo. O harness macOS desta versão requer Apple Silicon.

Antes de aceitar a integração móvel: testar instalação limpa em modo avião; ambos os idiomas e repetição; entrada/saída rápida; interrupção por chamada e troca de fones; gravação sem áudio concorrente; locale sem pacote; pouco espaço e falha de cópia; confirmar que falha técnica não muda nota, progresso ou saldo. Medir carregamento frio/quente, memória, duração, tamanho de APK/app e testar Android com páginas de 16 KiB. Validar acentos/números e qualidade pedagógica das vozes. A voz espanhola x_low é uma opção inicial compacta, sujeita a avaliação de qualidade.

## Dependências e distribuição

Os cartões MODEL_CARD das duas vozes acompanham os recursos. Ambos indicam dataset em domínio público. Isso não substitui a conferência dos termos dos modelos e dependências antes de uma distribuição.

O código do runtime sherpa-onnx usa Apache-2.0; a cadeia Piper inclui eSpeak NG, cuja licença é GPL-3.0. Usar um runtime Apache não elimina os termos do fonetizador. O Piper mantido pela OHF também usa GPL-3.0. Esta é uma branch de desenvolvimento: a compatibilidade da composição e do canal de distribuição iOS/App Store não foi validada, nem foi atribuída uma nova licença ao aplicativo.

Fontes técnicas consultadas:

- [Plataformas e APIs sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx/blob/master/README.md).
- [Modelos Piper e dados de fonetização](https://k2-fsa.github.io/sherpa/onnx/tts/piper.html).
- [Release fixada 1.12.32](https://github.com/k2-fsa/sherpa-onnx/releases/tag/v1.12.32).
- [Distribuições dos modelos](https://github.com/k2-fsa/sherpa-onnx/releases/tag/tts-models).
- [Cartões das vozes originais](https://huggingface.co/rhasspy/piper-voices).
- [Licença sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx/blob/v1.12.32/LICENSE), [eSpeak NG](https://github.com/espeak-ng/espeak-ng/blob/master/COPYING) e [Piper OHF](https://github.com/OHF-Voice/piper1-gpl).
