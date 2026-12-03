# Decisões de produto · grill-me · 02/12/2026

Estado: entendimento confirmado pelo usuário após três rodadas, confirmação do entendimento e uma decisão adicional motivada pela revisão técnica. Autoriza consolidar o planejamento; nenhuma implementação foi iniciada. O [plano vivo](plan.md) incorpora estas decisões; o plano de 01/12 permanece preservado no snapshot documental da rodada.

## Decisões confirmadas

| Questão | Resposta do usuário | Consequência no desenvolvimento |
| --- | --- | --- |
| Q1 · público e idiomas | “Atender todos os sete idiomas desde o início concentrando em adultos e jovens iniciantes que leem português” | EN/ES/FR/IT/DE/JA/KO pertencem ao primeiro lote; inglês deixa de ser a única entrega inicial. |
| Q2 · resultado principal | “Sim, priorizar aplicação e retenção” | Medir tarefa nova sem dica e retorno em sete dias; conclusão e redução de omissões são indicadores complementares. |
| Q3 · superfícies | “Sim, HTML primeiro e depois KMP/Android” | Contrato de experiência demonstrado no HTML; implementação e aceite próprios no KMP/Android; iOS com verificação separada. |
| Q4 · extensão inicial | “Sim, uma unidade completa por idioma primeiro” | Primeiro lote com sete percursos completos; expansão do A1 aguarda verificação do lote. |
| Q5 · faixa etária | “Sim, adolescentes de 13–17 anos e adultos” | Situações apropriadas aos dois grupos e análise separada na pesquisa; crianças abaixo de 13 anos fora deste recorte. |
| Q6 · dificuldade | “Sim, ajuda explícita e motivo opcional” | Ação “Preciso de ajuda”; motivo dispensável; apoio gradual; sem intervenção automática por tempo parado. |
| Q7 · modalidades | “Sim, primeiro compreensão e escrita” | Compreensão escrita e resposta escrita curta; fundamentos JA/KO; ampliação de escuta/fala posterior. |
| Q8 · dados | “Sim, dados locais e exportação voluntária” | Relatos locais; prévia de exportação e compartilhamento por iniciativa do usuário; nenhum envio automático. |
| Q10 · superfície da pesquisa | “Sim, clareza no HTML e aprendizagem no Android” | Testes formativos de clareza/descoberta no HTML; aplicação e retenção principal no Android estável. |
| Q9 · confirmação | “Sim, consolidar o plano com esse entendimento” | Encerrar entrevista e escrever documentos com estas decisões; padrão visual e regras de nota/minutos preservados. |

## Árvore de decisões encerrada

```mermaid
flowchart TD
    A[Aprendizado com aplicação e retenção] --> B[13 a 17 anos e adultos; leitura em português]
    A --> C[Sete idiomas no primeiro lote]
    C --> D[Uma unidade completa por idioma]
    D --> E[Compreensão e escrita; fundamentos JA e KO]
    E --> F[HTML primeiro; KMP e Android depois; iOS próprio]
    A --> G[Ajuda explícita e motivo opcional]
    G --> H[Apoio gradual e resposta preservada]
    G --> I[Relatos locais e exportação voluntária]
    A --> J[Situação inédita sem dica e retorno em sete dias]
    F --> K[Clareza no HTML; aprendizagem principal no Android]
```

## Escolhas técnicas atribuídas à equipe

O coordenador e Features detalharão esquemas aditivos, componentes, IDs novos, política determinística e testes. Essas escolhas implementam as decisões acima e não reabrem questões de produto já respondidas. Valores de domínio verificado não serão inventados; parâmetros candidatos terão versão e validação própria.

Revisores de idioma, participantes, aparelhos e ambiente Apple ainda não têm disponibilidade confirmada. A equipe prepara os materiais e registra essas dependências; uma pendência humana não bloqueia automaticamente contratos e desenvolvimento isolado, nem pode ser marcada como aprovação.

Nenhum agente UX novo foi criado nesta rodada: o coordenador responde pela síntese de experiência e dos livros, e Features pela revisão técnica. Na implementação, uma necessidade concreta de especialização adicional poderá usar a autorização condicional do usuário, com escopo separado e sem outro escritor concorrente no checkout.

## Mudanças em relação ao plano anterior

O primeiro lote EN isolado e a expansão tardia para ES/FR/DE estão superados. P04 passa a ser executado em sete subfatias; P11/P12, P09 e o mínimo de P15/P24 pertencem ao primeiro marco completo, pois escrita, relato e retenção não podem ficar apenas para depois. Os cinco recortes existentes são base reaproveitável, não sete percursos já prontos. P17–P19 passam a aprofundar IT/JA/KO depois do piloto inicial. Retorno em 30 dias permanece acompanhamento secundário planejado, sem substituir o resultado principal em sete dias.

A decisão adicional Q10 confirma a divisão de pesquisa sem reabrir as anteriores. Os IDs de unidades e a decomposição em objetivos são escolhas técnicas da equipe: preferir a primeira unidade EN para iniciantes, preservando encontros como controle técnico e aprofundamento. Cada unidade deve ter TODOS os seus objetivos cobertos; uma habilidade isolada não encerra a unidade.

## Atualização de equipe · 02/12/2026

Após novo pedido do usuário, foi criado **Acclivitas · UX**, especialista persistente de experiência e aprendizagem. A dispensa de agente adicional registrada na entrega anterior descreve aquela rodada e está superada. Papel vigente: [UX](</home/city/OpenBot/Shared/Acclivitas/papeis/ux.md>). Primeira auditoria dos livros e fluxos em andamento, sem implementação ou alteração do escopo confirmado. O coordenador avaliará o repasse antes de integrar novas recomendações ao plano.
