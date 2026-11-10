# QLoRA local — implementação da campanha

Plano autorizado: Gemma 3 1B IT, GPU local RTX 4050 de 6 GB, três classes e explicações em português aprovadas. Meta do modelo isolado: acurácia ≥80% de toda a coorte reservada, falso aceite ≤5% dos não equivalentes, recall ≥70% por classe, JSON válido ≥99% e explicações adequadas ≥90% entre pareceres corretos/válidos. Intervalos de confiança por famílias, 2.000 reamostragens, semente 42.

Dados: 124 legados para treinamento quando elegíveis; novos 60 de validação (20 famílias), 60 de treinamento (20 famílias), 180 de teste reservado (60 famílias). Até duas ampliações de 60 para treino, em ciclos distintos. Revisão humana e explicação-alvo aprovada são obrigatórias; nenhuma revisão existente será automaticamente promovida a explicação de treino.

QLoRA NF4 dupla quantização, base oficial google/gemma-3-1b-it fixada por revisão/hash. Candidatos A rank8/alpha16 e B rank4/alpha8; atenção q/k/v/o, dropout0.1, lr1e-4, decay0.01, AdamW8bit, batch1/acumulação8, clip1, contexto1024, três épocas, seed42. Apenas resposta-alvo participa da perda. Prompt teacher-sft-v1 curto, sem demonstrações, mesmo formato no controle e ajustado.

Manter o ambiente da bancada separado do treinamento. Revisão disponível durante os processos, uma execução por vez, RAM/VRAM observadas, cancelamento/checkpoints, preservação após reinício. Teste só abre para artefato selecionado e fixado após validação; não serve para escolher modelo. Conversão LiteRT/Android não integra esta etapa.

Etapas:
- [x] Contratos, banco, alvos de treinamento e snapshots por partição.
- [x] Preparação dos novos candidatos, ancestralidade e isolamento do teste reservado.
- [x] Ambiente GPU e acesso oficial aos pesos, sem credenciais no repositório.
- [x] Worker QLoRA, avaliação, checkpoints e limites de recursos.
- [x] APIs, interface e exportações com tipos explícitos de avaliador.
- [x] Testes automatizados, revisão pela interface e ensaio pequeno NF4/LoRA na GPU.
- [ ] Teste técnico com os pesos oficiais e avaliação linguística: dependem de RAM disponível e alvos humanos aprovados.

A meta de qualidade depende das revisões humanas e do teste reservado completo; resultados simulados não contam como evidência linguística. Pesos oficiais e alvos aprovados são pré-requisitos do treinamento real.

06/11/2026: pesos oficiais baixados na revisão dcc83ea841ab6100d6b47a070329e1ba4cf78752, com hashes fixados. NF4/LoRA, recarga, interrupção e retomada verificados em fixture pequena aleatória na GPU. O treino oficial não foi iniciado: faltam alvos humanos e RAM disponível mínima. Os casos antigos e registros de revisão/execução/relatório foram comparados com o backup e preservados. A meta de 80% continua pendente de avaliação real.
