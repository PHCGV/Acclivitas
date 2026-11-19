# Áudio da prévia (atividades LISTEN)

O botão **Ouvir a frase** usa Piper local por padrão ao abrir a prévia pelo serviço Node. Depois da [instalação das vozes locais](vozes-locais.md), gera WAV na CPU, sem API, conta ou chave. O crédito é **Voz gerada por IA**. Se não estiver instalado, informa isso e tenta uma voz do navegador no mesmo idioma da frase; nunca usa inglês para francês. **Prefiro ler a frase** está sempre disponível e áudio não é obrigatório para avançar.

```text
node tools/setup-local-tts.cjs --plan
node tools/setup-local-tts.cjs
node tools/preview-audio-server.cjs
```

Revise o setup antes de executá-lo numa sessão normal do Windows x64, com Node 22 ou posterior. `--plan` não baixa nem modifica arquivos. O instalador Node é independente: não executa `.ps1` nem altera políticas Windows. A política padrão que bloqueou scripts PowerShell permanece como está; o instalador PowerShell no repositório é apenas alternativa opcional onde scripts já forem permitidos. A consulta fixa `Get-AuthenticodeSignature` verifica o EXE oficial em modo somente leitura.

Abra `http://127.0.0.1:8787/`. Porta alternativa: `--port 8790`. Se houver um servidor antigo sem o código Piper, encerre-o e inicie novamente. Com o servidor Piper já carregado, o adaptador relê a configuração ao clicar após o setup, sem reinício adicional.

Só o setup baixa arquivos. A geração local é offline; o gerador não instala nada. O HTTP recebe apenas o localizador da atividade, nunca texto, caminho ou comando. O servidor busca a frase exata no catálogo e escolhe uma das cinco vozes aprovadas. Não há microfone, avaliação de pronúncia, chat LLM, reprodução automática ou pré-geração.

O serviço escuta em `127.0.0.1`, confere Host/Origin e serve só arquivos da prévia. A API não expõe caminhos, logs do processo ou segredos. Sem runtime responde 503 `local-not-installed`; sem voz do idioma, 503 `local-voice-missing`. Nenhum erro local chama Azure.

## Cache e reprodução

O cache `.acclivitas-audio-cache/` é ignorado pelo Git. Sua chave inclui provedor, voz, modelo/versão, formato, velocidade e texto: WAV Piper e MP3 Azure ficam separados. Cache válido é lido antes de exigir runtime ou credenciais. Preserve a configuração administrativa para identificar a versão dos WAVs gerados. Pedidos simultâneos iguais compartilham a geração; Piper admite uma frase por vez e responde ocupado às demais, sem fila infinita. Erros e WAVs inválidos não entram no cache.

Repetir começa do início. Trocar de item, sair da lição, ocultar ou sair da página cancela o áudio sem aviso de erro. Resposta, foco e progresso são preservados. Se a mídia falhar, tenta a frase do início com voz do navegador do mesmo idioma; sem essa voz, exibe texto e aviso. Vozes online do navegador podem precisar de rede. Abrir o HTML por `file://` usa apenas esse fallback e orienta abrir o serviço local.

## Azure opcional, com uso pago

Credenciais existentes não ativam Azure. Somente uma escolha explícita habilita o provedor:

```powershell
$env:ACCLIVITAS_TTS_PROVIDER = 'azure'
node tools/preview-audio-server.cjs
```

Nesse modo, configure `AZURE_SPEECH_KEY`/`AZURE_SPEECH_REGION` no servidor ou `.acclivitas-audio.env`, usando `tools/configure-preview-audio.ps1` ou `docs/audio.env.example`. Nunca envie chaves ao chat. O servidor envia texto em SSML, velocidade −10%, e recebe MP3. As vozes são Jenny/Elvira/Denise/Elsa/Katja para EN/ES/FR/IT/DE. Há cobrança conforme o recurso Azure; este projeto não estima preços. Remova a variável para voltar ao padrão local.

## Cobertura preparada

`audio-server.cjs` e `learning-audio.cjs` mantêm as regressões Azure com provedor explicitamente selecionado. `local-tts.cjs` cobre instalação ausente, limites do processo, Unicode, modelos, WAV, cache e navegador real com CLI simulada. `local-tts-setup.cjs` prepara cobertura offline do instalador Node com hashes reais e dependências simuladas. O runner executará os testes; o agente não os executou. Runtime e vozes reais não foram baixados pelo agente, cuja sessão tem rede restrita. O usuário precisa executar o setup normal; nenhuma síntese Piper real foi validada. Veja [vozes locais](vozes-locais.md) para licenças, atribuições e limites.
