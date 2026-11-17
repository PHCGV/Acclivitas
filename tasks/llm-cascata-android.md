# Cascata protegida no Android

Instale o APK técnico e abra **Configurações → Importar pacote de correção offline**. Selecione o ZIP sem extrair. Em uma questão digitada elegível de inglês ou espanhol, uma resposta rejeitada por StudyRules recebe a avaliação complementar. A correção mostra o parecer experimental da cascata. O manifesto deste APK tem zero idiomas aprovados e a prévia usa apenas StudyRules para pontuação e bônus.

O ZIP contém o encoder ONNX INT8, o tokenizador SentencePiece em ONNX e a configuração versionada. O APK confere o tamanho e SHA-256 do ZIP e de cada entrada antes de instalar. O pacote técnico usa os três modelos do diagnóstico inglês com votação por maioria. AC-049 foi excluído do ajuste. As variantes contextuais são de inglês. O modelo permanece indisponível na correção oficial até haver calibração por idioma e validação.

## Evidência disponível

| Idioma | Concordância das decisões PyTorch e ONNX INT8 em desktop |
|---|---:|
| Inglês | 95/95 |
| Espanhol | 24/24 |
| Francês | 24/24 |
| Italiano | 24/24 |

A comparação usa as amostras de desenvolvimento. Os casos de espanhol, francês e italiano têm pareceres propostos. Esta medição avalia paridade entre encoders no desktop, com a lógica da cascata em Python. A paridade de tokenização em quatro entradas também passou no desktop. A paridade de ponta a ponta entre Python e Kotlin em aparelho permanece pendente.

Os três testes Robolectric de correção passaram. O teste com um avaliador simulado aprovado confirmou que uma equivalência completa quatro acertos e concede o bônus uma única vez. Outro teste verificou que a mesma previsão em prévia conserva três acertos e zero bônus. O teste usa uma lição real do curso em banco em memória.

## Captura offline em aparelho

Instale também o APK de instrumentação. Prepare a entrada de validação com `bench/train/android_device_inputs.py --four-language-snapshot RETRATO`, conforme o [guia da bancada](llm-quatro-idiomas.md). Em modo avião, envie a entrada e o ZIP para o armazenamento privado do APK técnico e capture os resultados.

```sh
adb shell run-as br.com.pausa mkdir -p files
adb shell -T run-as br.com.pausa sh -c 'cat > files/llm-device-input.json' < entrada.json
adb shell -T run-as br.com.pausa sh -c 'cat > files/cascade-device-package.zip' < artifacts/acclivitas-cascata-tecnica.zip
adb shell am instrument -w -e class br.com.pausa.CascadeDeviceTest br.com.pausa.test/androidx.test.runner.AndroidJUnitRunner
adb exec-out run-as br.com.pausa cat files/llm-device-output.json > captura-cascata.json
```

O ADB listou zero aparelhos. A medição física, a validação independente e o ensaio com feedback assíncrono do Gemma seguem pendentes. A integração atual exibe feedback padrão e usa o Gemma apenas no teste anterior de referência. A abertura do teste reservado e a promoção dependem das revisões e dos critérios do piloto.
