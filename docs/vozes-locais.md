# Voz neural local da beta

Piper 1.8.0 é o provedor padrão do serviço de áudio da prévia. Após a instalação, gera WAV PCM na CPU Windows x64, sem API, conta, chave ou cobrança por chamada. Há consumo de CPU, energia e armazenamento; isso não significa custo total zero. O primeiro download ocupa algumas centenas de MB. O modelo é carregado a cada geração; só uma geração local roda por vez.

Na raiz deste projeto, numa sessão normal do Windows, revise e execute:

```text
node tools/setup-local-tts.cjs --plan
node tools/setup-local-tts.cjs
node tools/preview-audio-server.cjs
```

Use Node 22 ou posterior, Windows x64. `--plan` apenas mostra o plano: não cria arquivos, processos ou conexões. Importar o módulo também não inicia a instalação. O instalador Node é um programa próprio, com APIs Node e executáveis chamados sem shell; não executa nem transforma o arquivo PowerShell. Na máquina avaliada, a política padrão Restricted bloqueou `.ps1`. Ela deve permanecer como está. `tools/setup-local-tts.ps1` continua apenas como alternativa opcional para ambientes cuja política já permita scripts; o caminho padrão acima dispensa sua execução. A única consulta PowerShell do instalador Node é o comando fixo e somente leitura `Get-AuthenticodeSignature`, com caminho transportado por variável de ambiente.

Abra `http://127.0.0.1:8787/` e clique em **Ouvir a frase** numa atividade LISTEN. Sem instalação, a mensagem é “As vozes locais ainda precisam ser instaladas neste computador.” O navegador pode oferecer uma voz do mesmo idioma como alternativa. Nunca se usa inglês para ler francês.

O setup Node baixa Python 3.14.10 x64 de python.org quando não encontra Python 3.14 x64 compatível, confere o SHA-256 oficial `92480239264744fe0386a1bd8275786fefa126e3129e56a68e22b52c73329965` e Authenticode válido com assinante Python Software Foundation antes de executá-lo e instala sem administrador, launcher ou PATH global. Um Python registrado existente só cria o ambiente virtual privado. Se a descoberta pelo registro não for conclusiva, o setup interrompe antes de executar o instalador; pode-se selecionar um Python 3.14 x64 existente com `node tools/setup-local-tts.cjs --python "C:\caminho\python.exe"`. Python incompatível ou pasta privada incompleta causa interrupção, sem atualização automática. Piper 1.8.0 e ONNX Runtime 1.31.1 entram num ambiente novo por execução, somente com wheels e pip isolado. Conserva relatório pip, freeze e recibo de importação/versões. Não altera pacotes de outro projeto nem apaga instalações anteriores.

Tudo fica em `.acclivitas-tts-local/`; a configuração administrativa `.acclivitas-local-tts.json` contém caminhos absolutos e não é servida ao navegador. Ambos são ignorados pelo Git. O setup rejeita links/junções e arquivos com hardlinks nos caminhos usados. Uma revisão SHA do Hugging Face é resolvida antes dos downloads de vozes; os sete cartões, configs e pesos usam essa revisão. Tamanho e hash LFS SHA-256 dos pesos são conferidos; arquivos pequenos usam hash Git e recebem também SHA-256 no manifesto. Divergências abortam a ativação. Downloads usam `.part` em staging exclusivo; snapshots e runtimes são versionados. A configuração anterior só é substituída por rename atômico no mesmo volume após as verificações e a inspeção do contrato do adaptador. Pastas incompletas podem permanecer para diagnóstico; não há remoção recursiva nem exclusão de instalações anteriores.

## Proveniência e atribuição

Somente estas vozes **medium** são aceitas. A cadeia precisa constar no MODEL_CARD da cópia baixada; o nome do arquivo sozinho não comprova a versão. Na seção Training, que nos cartões atuais tem parágrafos, link, notas de inferência e `Requires`, o setup procura a declaração “Trained from scratch” ou “Finetuned from” seguida da base esperada. Links/URLs não contam como declaração; negação, base adicional ou diferente, declaração ausente, Lessac/Ryan e licenças NC/SA abortam antes de qualquer peso.

| Slot | Modelo | Dataset e cadeia esperados |
|---|---|---|
| EN | `en_US-ljspeech-medium` | LJSpeech, domínio público; treinamento do zero |
| ES | `es_ES-davefx-medium` | DaveFX CC0; base RDH CC0 |
| FR | `fr_FR-siwis-medium` | SIWIS CC BY 4.0; base `hifi_tts_92`, Hi-Fi TTS CC BY 4.0 |
| IT | `it_IT-serena-medium` | Serena CC BY 4.0; treinamento do zero |
| DE | `de_DE-thorsten-medium` | Thorsten CC0; base RDH CC0 |

O setup conserva os cinco MODEL_CARD e os dois cartões das bases, textos CC BY 4.0/CC0, licença instalada do motor e `SOURCES.txt`/`ATTRIBUTIONS.txt`/`PROVENANCE.json`, com revisão e hashes. Para SIWIS, conservar crédito ao corpus SIWIS/Idiap e fonte do cartão. Para a base francesa, creditar NVIDIA/Hi-Fi Multi-Speaker English TTS Dataset ([OpenSLR 109](https://www.openslr.org/109/)), leitor 92 Cori Samuel. Para Serena, creditar Marco Baccarani/Committa e [committa/serena-synthetic-it-27h](https://huggingface.co/datasets/committa/serena-synthetic-it-27h), incluindo Tatoeba e as fontes indicadas no cartão/dataset quando aplicáveis. Modelos são copiados sem alteração; WAVs são síntese por IA. Manter fontes, licenças, cartões e atribuições junto dos arquivos e áudios distribuídos, sem sugerir endosso dos autores.

Fontes oficiais: [Commercial use](https://github.com/OHF-Voice/piper1-gpl/blob/main/docs/COMMERCIAL_USE.md) e [Voice licensing](https://github.com/OHF-Voice/piper1-gpl/blob/main/docs/LICENSING.md). Elas distinguem direitos dos datasets/modelos da licença do motor e alertam que versões antigas podem ter outra cadeia. Lessac, Paola, Riccardo e bases antigas não fazem parte desta instalação.

O motor é GPL-3.0-or-later e permanece ferramenta separada de autoria/serviço local. Esta tarefa não o embute, nem embute pesos ONNX, em Android/iOS. Áudios gerados são reutilizáveis; uma futura distribuição deve preservar os avisos aplicáveis. Não há parecer jurídico nem declaração de licença irrestrita do produto inteiro. A licença MIT genérica do repositório de vozes não substitui a cadeia de cada modelo.

## Validação pendente

O agente não executou o setup nem testes, não baixou runtime/modelos (rede da sessão restrita) e não testou síntese Piper real. O usuário precisa executar o setup na sua sessão normal do Windows. Os testes offline novos em `design/acclivitas/tests/local-tts-setup.cjs` ficam para o runner: plano/importação reais em Node, pipeline com fixtures e processos simulados, hashes reais, falhas e preservação da configuração. A cobertura existente usa também WAV PCM decodificado por HTMLAudioElement real; isso não prova qualidade da voz ou som no alto-falante. Depois de instalar, mantenha a prévia no servidor local com o código Piper já carregado; o adaptador relê a configuração ao clicar, sem precisar reiniciar por causa do setup. Validar as cinco vozes, replay, cancelamento, primeira geração e repetição offline continua pendente. Referências da chamada: [CLI oficial](https://github.com/OHF-Voice/piper1-gpl/blob/main/docs/CLI.md) e [fonte 1.8.0](https://github.com/OHF-Voice/piper1-gpl/blob/v1.8.0/src/piper/__main__.py).
