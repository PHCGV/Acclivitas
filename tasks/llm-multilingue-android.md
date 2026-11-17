# Campanha inglês/espanhol e correção local no Android

## Aplicação dos livros

- Goodfellow, Bengio e Courville, *Deep Learning*, caps. 5, 7 e 11. Congele famílias antes do treino, acompanhe perda de treino e validação, compare com a base e investigue erros por idioma e classe. Se a perda de treino cair e a validação piorar, compare com um checkpoint anterior. Se ambos errarem nos mesmos fenômenos, confira cobertura, objetivo e consistência dos rótulos antes de ajustar hiperparâmetros.
- Raschka, *Build a Reasoning Model (From Scratch)*, cap. 3. O verificador automático mede a validade do JSON. O parecer humano mede equivalência, adequação ao objetivo e qualidade da explicação. Os capítulos 4 e 5 sugerem medir votação ou autorrevisão em validação. Só considere o custo em produção se houver ganho observado. O cap. 8 sugere destilar respostas curtas revisadas para preservar uma única geração no aparelho. Os caps. 6 e 7 dependem de recompensas verificáveis. Validade de JSON por si só não fornece recompensa linguística suficiente.

## Dados

Abra Treinamento → Campanha de inglês e espanhol. A campanha reaproveita as partições elegíveis de inglês. Há 420 candidatos autorais de espanhol e 12 pares de treino PAWS-X. O lote autoral usa 14 construções com variações lexicais e nomes. É um conjunto inicial de revisão, com diversidade de construções limitada. Aumente a diversidade com frases independentes, especialmente no teste, antes de interpretar o resultado como evidência para o currículo inteiro.

Os pares PAWS-X vêm da configuração espanhola de treino no Hugging Face. O README da origem declara permissão de uso e pede reconhecimento do Google. Conserve revisão, ID original, partição, fonte e termos. O treino espanhol do dataset foi traduzido por máquina e usa classificação binária. Cada candidato passa pela mesma revisão humana e aprovação de explicação do Acclivitas. O ID de origem une futuras traduções da mesma família. O teste do Acclivitas continua reservado.

- [Ficha PAWS-X no Hugging Face](https://huggingface.co/datasets/google-research-datasets/paws-x)
- [Documentação e termos do PAWS-X](https://github.com/google-research-datasets/paws/tree/master/pawsx)

## Exportação e aparelho

Execute a seleção de validação na bancada. Em um ambiente de exportação separado, instale uma versão compatível do LiteRT Torch e registre sua versão. Use o Python de treino para incorporar o adaptador e chamar o exportador.

```sh
PYTHONPATH=bench .tooling/llm-train-venv/bin/python bench/train/export_android.py ID_ADAPTADOR SAIDA --exporter /caminho/venv/bin/litert-torch
PYTHONPATH=bench .tooling/bench-venv/bin/python bench/train/android_device_inputs.py ID_AVALIACAO SAIDA/candidate.json > /tmp/llm-device-input.json
```

Para um APK de bancada debug, coloque `{"models":[...]}` em `llm/approved.json` dentro de uma pasta de assets de benchmark, usando os metadados do candidato fixado. Compile com `-PbenchmarkModelAssets=/caminho/absoluto`. A substituição só se aplica ao build debug. Instale o APK debug e o APK de instrumentação no aparelho. Ative modo avião, envie o JSON e o modelo à pasta privada com ADB e capture o resultado.

```sh
adb shell run-as br.com.pausa mkdir -p files
adb shell -T run-as br.com.pausa sh -c 'cat > files/llm-device-input.json' < /tmp/llm-device-input.json
adb shell -T run-as br.com.pausa sh -c 'cat > files/llm-device-model.litertlm' < SAIDA/model.litertlm
adb shell am instrument -w -e class br.com.pausa.LocalModelDeviceTest br.com.pausa.test/androidx.test.runner.AndroidJUnitRunner
adb exec-out run-as br.com.pausa cat files/llm-device-output.json > /tmp/llm-device-output.json
```

Preencha `explanation_grade` e `reviewer` nas saídas após conferência humana. Execute `bench/train/evaluate_android.py ID_AVALIACAO CAPTURA SAIDA/candidate.json` com `PYTHONPATH=bench` no ambiente da bancada. Para liberar a abertura dos testes, registre cada relatório de validação com a opção `--register-validation` e salve o JSON produzido. A bancada fixa o hash do pacote validado para o teste. Registre PSS, p95, disponibilidade, a versão Android, ABI, memória do aparelho e SHA-256 do APK. Repita a demonstração do quarto acerto no fluxo de lição. Após aprovação dos critérios do teste e da verificação física, preencha o manifesto do aplicativo com os hashes dos arquivos aprovados e gere a entrega distribuível.
