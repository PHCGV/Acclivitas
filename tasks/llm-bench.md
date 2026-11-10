# Bancada local LLM — execução do plano

Data: 04/11/2026. Implementação e validação técnica concluídas. A revisão humana continua pendente, por decisão do usuário.

- [x] Projeto independente `bench/`, Python 3.12, dependências fixadas, FastAPI e interface sem framework.
- [x] Importar modelo fornecido em Downloads e conferir tamanho, SHA-256 e revisão publicada.
- [x] Worker isolado em CPU, conversa por caso, limites, cancelamento e persistência por resultado.
- [x] Reutilizar StudyRules em executor JVM e verificar paridade por integração.
- [x] Preparar 100 candidatos: 20 anteriores, 40 autorais e 40 derivados de 20 referências Tatoeba com evidências e atribuição.
- [x] Revisão cega inicial, revisões assistidas posteriores, histórico e proteção contra sobrescrita.
- [x] Versionamento dos casos, snapshots de execução e relatórios imutáveis com denominadores.
- [x] Execução individual real válida e lote real dos 100 casos com estado de cada avaliador.
- [x] Verificar pelo navegador revisão simultânea, revelação após salvar, avaliação da explicação, nova versão, cancelamento e reinício.
- [x] Relatórios CSV/JSON/HTML, 29 testes Python e compilação/testes do módulo core.
- [x] Guia reproduzível e evidências em `bench/evidence/`.
- [ ] Usuário revisar os 100 candidatos e as explicações: atividade humana posterior, sem preenchimento automático.

Resultado técnico inicial: 94 saídas Gemma com contrato válido e 6 falhas de formato. Qualidade linguística ainda não avaliada. Ver [guia](../bench/README.md) e [verificação](../bench/evidence/VERIFICACAO.md). APK 0.5.0 permanece inalterado.
