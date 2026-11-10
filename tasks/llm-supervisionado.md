# Classificador supervisionado e votação experimental

Plano autorizado pelo usuário e implementado em 05/11/2026, somente na bancada local.

- [x] Dependências fixadas: scikit-learn 1.7.2 e transitivas, CPU, sem embeddings ou novo modelo.
- [x] Retrato transacional de versões atuais, revisões, inclusões e exclusões, sem reclassificação automática.
- [x] Famílias transitivas; StratifiedGroupKFold com três divisões e semente 42; recusa de treino sem as três classes.
- [x] TF-IDF separado por campo e sinais numéricos; ajuste de vocabulários, pesos e escalonamento restrito ao treino.
- [x] Logística com configuração especificada; convergência inválida registrada como falha, sem busca automática.
- [x] Previsão única fora do treinamento por caso, com probabilidades não calibradas e artefatos verificáveis.
- [x] StudyRules real via JVM e fontes Gemma v3/v6 compatíveis congeladas, sem nova inferência silenciosa.
- [x] Votação de dois votos iguais; abstenção, incerto, indisponibilidade e falhas distinguidos.
- [x] Painel em Execuções e três endpoints supervisionados; mesma exclusão mútua do runner.
- [x] Revisão independente, cancelamento, preservação de resultados e recuperação após reinício.
- [x] Relatórios CSV/JSON/HTML para cinco avaliadores, classes, categorias, recorte comum, coorte inteira, votos e artefatos.
- [x] Testes automatizados e verificação real pelo navegador, em base isolada para operações de teste.
- [x] 73 casos elegíveis, 39 famílias e 27 exclusões; 64 testes passaram; probabilidades reproduzidas entre execuções reais.

O experimento não aprovou logística ou votação em todos os critérios exploratórios. O APK e os pesos do Gemma permanecem separados. Evidências e limitações: [verificação real](../bench/evidence/SUPERVISIONADO-2026-11-05.md). Uso e APIs: [README](../bench/README.md). Decisão técnica: [ADR-004](../docs/decisions/004-experimento-supervisionado.md).
