# Liva comum · quadros derivados e reprodução

Os 34 clipes das fontes aprovadas (17 estados × 2 representações) são extraídos por `python3 tools/build-kmp-liva-frames.py` sem alterar os originais. O extrator usa ImageMagick para compor os frames WebP e os tempos ANMF para restaurar 20 fps. Quadros repetidos que o WebP compacta permanecem pelo tempo previsto no catálogo: 1.044 PNGs de 320×320.

`files/liva/manifest.json` registra hashes de origem, quantidade de quadros codificados, duração e repetição. Apenas `idle` repete. As imagens estáticas aprovadas acompanham todos os estados e são a alternativa para movimento reduzido, indisponibilidade ou falha.

O player Compose lê quadros sob demanda e mantém no máximo três imagens decodificadas por instância. Uma reação é identificada por pose/evento; recomposição não recria sua reprodução. Trocar representação ou interromper uma reação já iniciada conserva a imagem estática. A espera contínua pode retomar. Invisibilidade e segundo plano interrompem o player.

Android observa ciclo de vida das Activities e preferência nativa de animação. Apple possui ligação em fonte com `scenePhase` e `UIAccessibility.isReduceMotionEnabled`; não foi compilada nem validada sem Mac/Xcode.

Verificação: `node kmp/tests/liva-frames.cjs`, `LivaPlaybackTest`, compilação Android e testes de UI afetados. TalkBack, VoiceOver, consumo físico, memória em aparelho e todos os gatilhos específicos de voz/baralhos continuam sujeitos aos respectivos aceites E5/E6/E9.
