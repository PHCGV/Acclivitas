# ADR-008 — Inglês por competências A1–B2 e preservação do curso anterior

Data: 06/11/2026. Estado: implementado em 0.7.0; revisão pedagógica independente pendente.

## Decisão

Publicar `english-cefr-1` como trilha padrão de inglês, com 12 unidades A1, 12 A2, 24 B1 e 24 B2. Preservar `english-legacy` (A1/A2) como curso separado, com seus IDs, conteúdo e conclusões. O espanhol conserva `spanish-cefr-1` e seu conteúdo distribuído em 0.6.0.

A competência organiza cada unidade, com situações variadas. Cada unidade contém quatro lições de cinco itens, um checkpoint próprio de cinco itens e uma produção aberta opcional com exemplo e quatro critérios. Os localizadores e fontes do conteúdo estão no [currículo](../curriculo-ingles-a1-b2.md). Quantidade de unidades e nota de avanço são decisões editoriais do aplicativo, sem equivalência automática com certificação QECR.

## Dados e migração

Room 6→7 acrescenta `englishCourse` às preferências, `courseId` às tentativas e produções e altera a chave do nível para `(profile, courseId)`. Tentativas de baralhos continuam sem curso inferido. `helpedItemIds` registra consultas à ajuda e a resposta registra `helpUsed`. Snapshots históricos `itemsJson` e `taskJson` não são reescritos.

Na atualização, o nível inglês anterior é copiado para as duas trilhas, sem gerar conclusões na nova. A seleção de espanhol permanece. Nível é local ao curso e ao modo Normal/Demonstração; a seleção de idioma e da trilha inglesa é global. Conclusões e progresso continuam usando IDs estáveis distintos: `a1-*`/`a2-*` no legado e `en-*` no curso novo. Revisões, retomadas e totais consultam a identidade do curso. Todos compartilham o orçamento e o teto de seis bônus.

## Ensino e avaliação

A1/A2 oferecem instruções em português. B1/B2 apresentam atividades em inglês e ajuda em português sob demanda, com uso registrado por item. Explicações permanecem em português. O conteúdo é autoral e as associações ao QECR são editoriais; não há alegação de endosso nem validação externa. A interface informa que a revisão pedagógica está pendente.

O carregador estruturado atende inglês e espanhol. Checkpoints independentes e alternativas de compreensão escrita dependem do formato da atividade, em vez de uma regra exclusiva do espanhol. A correção objetiva verifica respostas delimitadas. Repetição com transcrição não avalia pronúncia nem interação espontânea. Produções abertas usam autoavaliação explícita, não alteram saldo e não bloqueiam avanço.

## Consequências e verificação

A duplicação visual de opções de inglês é intencional para preservar o acesso ao histórico. O catálogo básico anterior permanece acessível pelas APIs de compatibilidade; as telas passam explicitamente o curso selecionado. Sem dependências novas e sem serviço remoto de correção. Testes cobrem migração, isolamento, uso de ajuda, catálogo e fluxo de estudo. O [relatório](../verificacao-0.7.0.md) registra resultados e limitações de aparelho e revisão pedagógica.
