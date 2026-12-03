# Execução · conclusão do catálogo KMP

Plano detalhado e aceites: [kmp-catalogo-conclusao.md](kmp-catalogo-conclusao.md). Status em 01/12/2026: C1–C6 implementados/verificados no host; C8 concluído nesta rodada. C7 humano e C9 de plataforma permanecem pendentes. Evidências: `output/kmp-catalogo-c1-c8-2026-12-01/`.

- [x] C1: matriz de cobertura, fontes/versões e paridade HTML → JSON → Kotlin → tela.
- [x] C2a: contrato e validação de integridade/identidades; erros de pacote utilizáveis.
- [x] C2b: atualização de curso/plano preservando sessão, progresso e bônus históricos.
- [x] C3: seleção/retomada sete idiomas e prévia do catálogo real com baralhos.
- [x] C4-EN: A1/A2/B1/B2, checkpoint, produção e jornada UI.
- [x] C4-ES: A1/A2/B1/B2, checkpoint, produção e jornada UI.
- [x] C4-FR: A1/A2/B1/B2, checkpoint, produção e jornada UI.
- [x] C4-IT: A1/A2/B1/B2, checkpoint, produção e jornada UI.
- [x] C4-DE: A1/A2/B1/B2, checkpoint, produção e jornada UI.
- [x] C5-JA: escrita, leituras, fundamentos e A1/A2/B1/B2; jornada UI.
- [x] C5-KO: escrita/composição, fundamentos e A1/A2/B1/B2; jornada UI.
- [x] C6a: revisão real por idioma/nível, vencimentos e cinco IDs congelados.
- [x] C6b: retomada, perfis, versões, falhas e concessão única.
- [ ] C7a: piloto editorial humano de uma unidade A1 por idioma; medir capacidade.
- [ ] C7b: lotes editoriais por idioma/nível; fundamentos/produções incluídos e hash aprovado.
- [x] C8: export, suíte/builds, capturas reais, revisão em duas passagens e repasse.
- [x] Marco: catálogo técnico concluído no host (C1–C6/C8).
- [ ] Marco: catálogo editorial aprovado (C7, correções integradas e C8 atualizado).
- [ ] C9-Android: qualificação em aparelho de teste, inclusive acessibilidade/offline/retomada.
- [ ] C9-Apple: build/testes no Mac e execução iOS/VoiceOver.
- [ ] Marco: catálogo integral qualificado nas plataformas.

Antes de cada lote: reler contexto vivo, capturar baseline incluindo não rastreados, conferir agentes e registrar posse no controle de escrita. Ao fechar: evidências novas e repasse; não marcar aceite por mera existência de código ou JSON.

Fechamento 01/12/2026: 243 execuções finais por alvo (54 + 54 + 66 + 69), zero falhas/erros/ignorados; Node 4/4 e ambos APKs. C7 tem fichas/piloto preparados, zero aprovações; executar revisão humana e reintegrar correções C2/C8. C9 não executado: zero Android conectado, sem Xcode. Detalhes e limites em [TEST_REPORT](../kmp/docs/TEST_REPORT.md).

Atualização do piloto MiroFish de 01/12/2026: três correções de paridade integradas, com 255 execuções host e 29 testes Node aprovados e dois APKs compilados. Quatro idiomas simulados com cobertura parcial. C7a, C7b e C9 seguem pendentes. [Relatório por idioma e perfil](../output/kmp-mirofish-a1-2026-12-01/reports/RELATORIO.md).
