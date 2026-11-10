# ADR-006: Cursos por idioma e espanhol A1–B2

Data: 05/11/2026. Decisão aprovada pelo usuário no plano de implementação.

O aplicativo oferecia somente inglês A1/A2, com estado de nível por modo de tempo, voz inglesa fixa e comparação de respostas com normalização específica de inglês. O usuário solicitou espanhol até B2, com mais prática intermediária, abordagem pan-hispânica, contextos variados e rastreabilidade curricular. Inglês deve conservar seu conteúdo e histórico.

## Decisão

Manter um catálogo local com idioma explícito. Inglês conserva todos os IDs e as 480 atividades-base; espanhol possui IDs próprios, 72 unidades e atividades explícitas. A seleção de idioma é uma preferência global; nível e progresso continuam separados pelos modos Normal/Demonstração e pelo idioma. Cada nível mantém sua própria sequência e permite escolha do ponto de partida.

Room 6 acrescenta idioma das tentativas, chave de estado por modo/idioma e registros separados de produções abertas. A migração atribui inglês às tentativas anteriores de curso, revisão e quiz legado, conserva os snapshots sem reescrevê-los e deixa o idioma dos baralhos antigos sem inferência. IDs distintos permitem conservar a chave existente das conclusões e dos exercícios. Escolher outro idioma não altera orçamento, geração ou teto.

Tentativas congelam idioma, itens e metadados. Revisões selecionam apenas conteúdo do idioma pedido. Voz e reconhecimento recebem o idioma da atividade; indisponibilidade local oferece alternativa escrita e muda a modalidade registrada no snapshot. A normalização de espanhol preserva acentos, números e ñ; as contrações inglesas não se aplicam ao espanhol.

Produções abertas têm snapshot da tarefa, resposta escrita ou transcrição conferida e autoavaliação por rubrica. Ficam em uma tabela própria, fora do cálculo de acertos verificados, conclusão de lições e bônus. A aplicação é opcional após o checkpoint. Não integrar a bancada de LLM, serviços externos ou correção semântica automática nesta entrega.

O currículo espanhol usa QECR 2020 e PCIC como referências editoriais, com proveniência e localizadores. O percurso contém contextos e exemplos autorais, checkpoints próprios e atividades de aplicação. Conclusão do percurso não equivale a certificação ou validação independente de proficiência.

## Consequências

- Instalações antigas começam com inglês e mantêm seu nível; espanhol começa em A1 e lembra mudanças posteriores.
- Histórico geral identifica idioma; trilha e revisão mostram o idioma selecionado. Produções permanecem identificadas como autoavaliação.
- Reaproveitar o conteúdo inglês evita atribuir novos significados às conquistas anteriores. A reorganização do inglês por competências permanece uma proposta separada.
- Voz regional depende dos recursos locais instalados e precisa de teste físico. A interface informa a voz efetivamente usada no espanhol; uma troca por escrita não produz evidência oral.
- Revisão pedagógica independente e estudo de eficácia permanecem distintos dos testes de software e da revisão editorial desta entrega.
