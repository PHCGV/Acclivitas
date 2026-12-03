# Pesquisa recebida → decisões e incrementos

[Fonte integral preservada](../../output/kmp-planejamento-competencias-2026-12-01/pesquisa-recebida.txt). Numeração S01–S14 acompanha as seções do parecer; P00–P27 são as tarefas do [plano](plan.md).

| Seção da pesquisa | Decisão de planejamento | Incrementos / evidência de aceite |
| --- | --- | --- |
| S01 · diagnóstico de seis problemas | Validar versão atual e separar instrumento, ensino e interface; números históricos não são baseline humano | P00/P01/P09/P24/P25; motivo, tarefa e modalidade ligados ao episódio. |
| S02 · seis fundamentos científicos | Traduzir fundamentos em objetivos, apoio gradual, revisão e autonomia; não transformar 25% ou associações em regra inflexível | P01/P04/P07/P10/P15/P22/P23; [fontes e limites](validacao.md). |
| S03 · ciclo de seis etapas | Percurso vertical em cada um dos sete idiomas com contexto, ensino, guia, recuperação, aplicação e retorno | P04/P06/P08/P11/P12/P15; seis momentos distribuídos em sessões sem mudar a sessão elegível. |
| S04.1 · conteúdo não ensinado | Mapa de conhecimentos, competências-alvo e dependências por tarefa | P02/P03/P05/P06; requisito ausente/ciclo/exposição rastreáveis. |
| S04.2 · aplicar regra | Demonstração procedural, redução de pistas e áudio em etapa própria | P07/P18/P19/P20; aplicar a combinação nova sem assumir evidência auditiva da escrita. |
| S04.3 · clareza do pedido | Ação e requisitos visíveis; testar acesso à explicação preservando referência visual | P04/P08/P09; entendimento do pedido e descoberta espontânea do apoio. |
| S04.4 · Liva tutora | Pistas editoriais graduais, autocorreção assistida e solução com rótulo | P07/P08/P10; resposta inicial e resgate separados, sem alterar bônus. |
| S05 · adaptação e seis estados | Projeção por competência × modalidade com política determinística; desconhecido explícito | P05/P10/P14/P16; sem domínio por um acerto ou porcentagem fictícia. |
| S06 · revisão adaptativa | Reaproveitar 1/3/7 e mudar tipo/intervalo de prática por evidência, incluindo revisão entre níveis | P15; relógio falso, falha/ajuda/solução/retorno e política versionada. |
| S07 · minutos e autonomia | Tempo/conclusão/aprendizagem separados; objetivos pessoais opcionais; concessão de minutos fora desta mudança | P16/P23/P24/P25; domínio de bônus intacto e motivação medida como hipótese. |
| S08 · inspiração em apps | Usar necessidades e fontes locais; sem cópia de produto ou ranking de eficácia | P04/P08/P15/P20/P22; implementação própria e direitos de material. |
| S09 · componentes arquiteturais | Estender catálogo/journal/repositório e funções puras comuns; sem novo backend/banco de grafos | P02/P03/P05/P07/P10/P14/P15; [mapa de arquivos](contratos.md). |
| S10 · testes de IA | Três camadas separadas; cenários artificiais e conhecimento prévio do LLM declarados | P00/P24/P25; avaliação reservada fora de agentes/runtime. |
| S11 · medidas e retornos | Transferência independente com denominador correto, feedback em nova tarefa, retorno 7/30, modalidade e bem-estar separados | P24/P25; oportunidades/exclusões/ausentes e estudo intermediário explícitos. |
| S12 · fases de desenvolvimento | Ordenação por dependência e fatias verticais; primeiro sete unidades completas com escrita/apoio/revisão mínimos, depois adaptação/modalidades e expansão | P00–P27; checkpoints A–F, sem prazo inventado de equipe. |
| S13 · referências | Conferir fontes primárias e registrar alcance/lacunas da consulta | [Validação](validacao.md); sem inferir que o artigo aprova o aplicativo. |
| S14 · metodologia própria | Evoluir sem reescrever integralmente KMP; conteúdo/progressão/seleção primeiro | Arquitetura e marcos do plano; pesquisa humana e plataforma não viram concluídas por documento. |

## Contribuição técnica de Features incorporada

Revisão somente leitura do estado atual em [repasse de Features](</home/city/OpenBot/Shared/Acclivitas/repasses/features/2026-12-01-planejamento-competencias/REPASSE.md>). Foi revisão da base/recomendações, não execução do plano final.

Pontos incorporados: CHOICE como limite atual; vínculo genérico ao primeiro `skillId` da unidade; ajuda de nível único e finalização imediata; Room v6 e hashes de snapshots; indicadores que filtram só a versão atual; revisão limitada ao nível ativo; produção livre autoavaliada existente; isolamento de nota e minutos. Coordenador conferiu os pontos centrais em `LearningEvidence*`, `CurriculumCatalog`, DB e exportador e consolidou a sequência.

Divergências resolvidas: manter política pedagógica em dados comuns sem obrigar modelo no core; estado derivado de evidência em vez de porcentagem psicométrica; não fixar 14/30 como intervalo obrigatório; não criar reconhecimento automático de produção livre só com uma checagem superficial de palavras.

## Revisão de 02/12/2026 · pedido atual e livros

As [dez respostas confirmadas](decisoes-grill.md) substituem o lançamento EN isolado e a entrada tardia ES/FR/DE. [Execução](execucao-sete-idiomas.md) mapeia cada rodada aos mesmos P00–P27; [experiência e livros](ux-e-livros.md) identifica capítulos consultados, aplicações propostas e verificações. A [revisão atual de Features](</home/city/OpenBot/Shared/Acclivitas/repasses/features/2026-12-02-grill-planejamento/REPASSE.md>) foi recebida e incorporada. O coordenador conferiu painel HTML sem callback, SkillVariant CHOICE, cálculo de novidade, chave de ajuda, exportador e âncoras de unidade. As demais recomendações de execução continuam propostas, não testes executados.

Achados → incrementos: exposição/família P05/P10/P12; journal de níveis P02/P05/P07; painel e demais caminhos de ajuda P08; rascunho/formato P11; alvos versus requisitos P02/P03; snapshot bruto e revisão entre níveis P05/P15; eventos antecipados P24a; estabilidade por superfície P26. Q10 define pesquisa formativa HTML e principal Android.
