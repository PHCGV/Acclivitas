# Voz local · contrato e limites

`SpeechGateway` e `TtsGateway` separam capacidades nativas da avaliação. Reconhecimento entrega somente transcrição final; a pessoa ainda precisa conferir e confirmar. Indisponibilidade, timeout e cancelamento não criam resposta, nota ou bônus.

Android usa exclusivamente `SpeechRecognizer.createOnDeviceSpeechRecognizer` (API 31+); não instancia o reconhecedor padrão. Em API 33+, consulta modelos locais instalados antes de iniciar. Android 10/11 e ausência de modelo mantêm a alternativa escrita. Nenhum download é iniciado pelo aplicativo. [API oficial de SpeechRecognizer](https://developer.android.com/reference/android/speech/SpeechRecognizer).

Síntese seleciona somente vozes do idioma sem exigência de rede e sem indicação de modelo não instalado. A aplicação não concede disponibilidade a uma voz apenas por sua presença no catálogo. [API oficial de Voice](https://developer.android.com/reference/android/speech/tts/Voice).

O microfone exige permissão solicitada por ação da pessoa na interface. Gravações não são guardadas. A transcrição confirmada integra o histórico local da resposta como `Spoken`; digitação continua sendo `Text`. A interface não mede pronúncia ou fluência.

Sair da atividade ou deixar o aplicativo em segundo plano cancela reconhecimento/reprodução. Resultados antigos são descartados por identidade da continuação e cancelamento do consumidor. Reconhecimento tem limite de 30 segundos e reprodução de 60 segundos.

`useWrittenAlternative` altera somente o item ainda não respondido da sessão atual, na transação do repositório. O snapshot conserva `originalKind`, e a troca não registra acerto nem concede saldo.

Apple permanece com portas indisponíveis por padrão. O futuro adaptador deve exigir `supportsOnDeviceRecognition` e `requiresOnDeviceRecognition`, com permissão e cancelamento equivalentes. A fonte deste contrato não é uma integração Apple entregue. [API oficial Apple](https://developer.apple.com/documentation/speech/sfspeechrecognitionrequest/requiresondevicerecognition).

Testes de seleção de voz e troca de modalidade verificam política e persistência no host. Testes com gateways falsos verificam a interface, não a qualidade ou o funcionamento de ASR/TTS em aparelho. Execução física segue pendente.
