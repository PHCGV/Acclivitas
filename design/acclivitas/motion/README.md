# Acclivitas em movimento

A Liva usa um único modelo 3D com palma, dedos de superfície contínua, rosto e luz suave. Os controles de pose deformam a malha com transições suaves entre eles. O material azul tem acabamento fosco. O polegar verde marca o acerto, o indicador coral convida a rever a resposta, e dois dedos levantados comemoram o avanço. A moeda dourada usa um relógio gravado para representar tempo.

## Gestos da Liva

A versão atual usa três momentos. Os dedos formam uma silhueta, o pulso orienta a palma para o movimento e a mão sustenta a pose final por cinco quadros. Na revisão, o indicador já está levantado quando a mão se desloca de um lado para o outro. Na escuta, a palma em concha se inclina e sobe. Na fala, os dedos se aproximam do polegar no ritmo da expressão. São gestos autorais da mascote, inspirados no papel da configuração da mão, da orientação e do movimento. [Material didático de Libras no eduCAPES](https://educapes.capes.gov.br/bitstream/capes/176804/2/Livro_Linguagem%20Brasileira%20de%20Sinais_Libras.PDF)

## Eventos na interface

| Evento | Movimento |
| --- | --- |
| Abrir as boas-vindas ou a tela Hoje | Aceno ou gesto para a lição, com uma piscada ao acomodar. |
| Selecionar uma aba | Ponteiro gira, livro abre, pilha de cartões desliza ou avatar inclina. |
| Abrir a unidade depois de avançar | O trecho concluído do conector preenche e a próxima etapa pulsa. |
| Conferir, ouvir ou gravar | A Liva recolhe os dedos enquanto pensa, vira a palma para escutar e aproxima os dedos ao falar. Os ícones e as ondas acompanham os estados de áudio. |
| Receber o parecer | Em Correto e Equivalente, o punho gira e o polegar sobe. Em Incorreto, o indicador coral balança de um lado para o outro. |
| Concluir unidade ou receber tempo | A Liva celebra a unidade. A ficha gira junto ao tempo quando a sessão tem bônus persistido. |
| Revelar flashcard ou selecionar avatar | O cartão muda de face no centro da rotação. A prévia da Liva reproduz o gesto selecionado. |

Os clipes são reproduzidos uma vez por evento. Ao suspender a tela, a reprodução é interrompida e a pose estática volta. Na configuração de movimento reduzido, a interface exibe diretamente os estados finais. As ondas avançam enquanto há reprodução ou captura de áudio. A logo conserva o vetor da marca.

## Gerar as cenas e empacotar

Requisitos de autoria. Blender 4.5.0 e FFmpeg com `libwebp` e `libwebp_anim`. A receita gera os arquivos `.blend` com as articulações e as chaves de cada clipe na pasta de trabalho. O Android usa apenas o WebP. As 10 sequências têm 320 × 320 px a 20 fps, quadros finais separados e fundo transparente.

```bash
blender -b --python-exit-code 1 --python design/acclivitas/motion/render.py -- \
  --work .tooling/motion/source --assets android/app/src/main/assets/motion
```

```bash
./android/gradlew -p android :core:test :app:testDebugUnitTest :app:assembleDebug \
  -PbenchmarkModelAssets="$PWD/.tooling/cascade-embedded/assets"
```

O pacote local de E5 segue o manifesto diagnóstico, com hashes verificados dentro do APK. Em caso de falha na arte, o drawable estático ou o vetor de reserva ocupa o mesmo espaço. A decisão pedagógica e o saldo vêm do fluxo de estudo existente.

## Entrega com gestos expressivos

- [APK Android](../../../output/interface-motion-expressoes/acclivitas-liva-expressoes.apk) · [SHA-256](../../../output/interface-motion-expressoes/SHA256SUMS.txt)
- [Prévia animada](../../../output/interface-motion-expressoes/liva-expressoes.gif) · [Cenas Blender editáveis](../../../output/interface-motion-expressoes/liva-3d-cenas-blender.zip)

## Primeira versão com gestos

- [APK Android](../../../output/interface-motion-gestos/acclivitas-liva-gestos.apk) · [SHA-256](../../../output/interface-motion-gestos/SHA256SUMS.txt)
- [Prévia animada](../../../output/interface-motion-gestos/liva-gestos.gif) · [Cenas Blender editáveis](../../../output/interface-motion-gestos/liva-3d-cenas-blender.zip)

## Primeira versão com dedos lisos

- [APK Android atualizado](../../../output/interface-motion-suave/acclivitas-liva-suave.apk) · [SHA-256](../../../output/interface-motion-suave/SHA256SUMS.txt)
- [Prévia das poses](../../../output/interface-motion-suave/liva-dedos-lisos.png) · [Cenas Blender editáveis](../../../output/interface-motion-suave/liva-3d-cenas-blender.zip)

## Entrega inicial

- [APK Android](../../../output/interface-motion/acclivitas-movimento.apk) · [SHA-256](../../../output/interface-motion/SHA256SUMS.txt)
- [Demonstração](../../../output/interface-motion/acclivitas-movimento.mp4) com capturas de testes em execução e os clipes originais ampliados.
- [Cenas Blender e receita de exportação](../../../output/interface-motion/liva-3d-cenas-blender.zip)

A validação local cobre as poses estáticas, o início e a interrupção dos clipes, a regravação, a equivalência, a troca de face do flashcard e a concessão única do bônus. Ela inclui telas de 360 a 430 dp em modo claro e escuro e fonte a 200%. A consulta ao ADB retornou a lista de aparelhos vazia. Fluidez e reprodução no aparelho físico seguem pendentes.
