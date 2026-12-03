# Medição, referências e critérios de validação

Complemento do [plano](plan.md). Data: 01/12/2026; escopo revisado em 02/12/2026 após [grill-me](decisoes-grill.md). Esta rodada leu o parecer do usuário, inspecionou a base e verificou fontes primárias; não coletou dados de alunos nem executou novos testes/builds de produto.

## Escopo inicial e comparação

Congelar uma unidade completa por EN/ES/FR/IT/DE/JA/KO, conforme [matriz inicial](execucao-sete-idiomas.md). Reaproveitar os cinco recortes EN/IT/JA/KO e criar recortes ES/FR/DE próprios. Público: adolescentes de 13–17 anos e adultos que leem português; analisar idioma e grupo separadamente. Reutilizar o [protocolo anterior](../kmp-melhoria-ensino/measurement-protocol.md) e o [roteiro de dificuldade](</home/city/OpenBot/Shared/Acclivitas/repasses/coordenador/2026-12-01-roteiro-abstencoes/ROTEIRO.md>), em novas versões quando mudar tarefa/rubrica. Não tratar os controles do simulador como participantes independentes.

Três camadas de teste:

| Camada | Evidência que produz | Limite |
| --- | --- | --- |
| Determinística | Contrato, dependência, migração, journal, política, retomada e contagens | Não mede aquisição de idioma humano. |
| Agentes de IA exploratórios | Enunciados ambíguos, combinações de dificuldade e fluxo adverso | Conhecimento prévio do modelo contamina inferência de aprendizado; cenário artificial. |
| Pessoas | Clareza, uso, estratégias, motivação relatada e aplicação/retorno observados | Exige material adequado, amostra, comparação e análise; entrevistas não provam eficácia sozinhas. |

Cenários exploratórios da pesquisa serão fixtures explícitas: reconhecimento sem produção; esquecimento entre sessões; dependência de tradução; leitura sem escuta; pressa por concluir; confusão de regras; conhecimento prévio desigual. Fixar entradas/exposições/ações e o que cada instrumento suporta. Não simular uma deficiência auditiva apenas removendo contexto de um LLM textual. Conservar gabaritos e formas reservadas fora do acesso dos agentes.

O estudo começa com sessões exploratórias e revisão humana. Antes de uma comparação de efeito: congelar critério de inclusão, amostra, alocação/ordem, tempo de exposição, formas equivalentes e diferença de interesse. Se houver comparação pré/pós sem controle adequado, relatar mudança observada sem atribuição causal. Avaliação de respostas abertas deve desconhecer a versão estudada quando viável.

O resultado principal é aplicação independente e retorno em sete dias; 30 dias é acompanhamento secundário. Os retornos têm formas diferentes e de dificuldade comparável revisada. Exposições intermediárias e ausentes são registrados. O curso não recebe perguntas de pesquisa como treinamento. Para nova prova institucional, escolher forma não usada, adequada à faixa etária/objetivo/modalidade e cumprir a elegibilidade e regras da instituição.

## Definições de métricas

Unidade de análise: participante × competência × modalidade × versão. Tentativa e item são unidades auxiliares; múltiplas tentativas da mesma pessoa não são vários alunos. Separar baseline/novo, guiada/aplicação/revisão/reservada, modalidade planejada/efetiva e avaliação verificada/autoavaliada.

**Denominador geral de transferência:** tarefas novas elegíveis efetivamente oferecidas sob protocolo, incluindo tentativas assistidas e omissões. Numerador: respostas corretas verificadas, sem apoio específico antes do envio, com novidade/família elegível. Falhas técnicas que impeçam aferição e itens não oferecidos ficam em contagens separadas, com motivo e total de oportunidades planejadas; não podem sumir silenciosamente do relatório. Apresentar também análise conservadora com oportunidades técnicas frustradas quando isso ajudar a avaliar viés de exclusão.

`T = acertos independentes verificados em tarefas novas / tarefas novas elegíveis oferecidas e aferíveis`.

Só mostrar percentual quando denominador > 0, junto de contagem e tamanho da amostra. Se nenhuma tarefa independente foi oferecida, “Ainda não avaliado”; nunca 0% de domínio. Não excluir tentativas que pediram ajuda para inflar T.

| Medida | Numerador / denominador ou formato | Cuidado |
| --- | --- | --- |
| Aplicação independente | Acertos verificados sem auxílio / aplicações novas oferecidas e aferíveis | Mostrar assistidas, omissões e exclusões técnicas. |
| Recuperação após feedback | Sucessos em OUTRA tarefa equivalente / episódios com nova oportunidade após feedback | Acertar o mesmo item depois de ver solução não conta. Mostrar apoios combinados. |
| Retenção 7/30 dias | Acertos independentes na forma posterior / itens oferecidos e aferíveis entre retornantes | Relatar número convidado, retornante, ausente e estudo intermediário. |
| Dificuldade/abstenção | Omissões e motivos declarados / tarefas oferecidas | Tempo de silêncio não prova desconhecimento ou ansiedade. |
| Modalidade | Resultados separados por leitura, escrita, escuta, oralidade e acesso alternativo | Não misturar texto com áudio efetivamente compreendido. |
| Estudo sem recompensa | Sessões voluntárias em modo só estudar / sessões voluntárias com modo conhecido | Não equivale sozinho a motivação intrínseca. |
| Uso de redes | Tempo local com cobertura/autorização válida, em janela comparável | Dado parcial não vira zero; associação não prova bem-estar ou efeito clínico. |

Indicadores de aquisição individual são descrições de evidência; nenhum percentual ilustrativo do parecer (85%, 62% etc.) entra como valor real. Métricas de aprendizado não substituem saldo nem são nova moeda de recompensa.

## Referências da pesquisa: uso e limites

As fontes abaixo foram localizadas em editora, instituição ou repositório do autor. A conferência foi direcionada à decisão de projeto, não uma revisão sistemática nova. Não copiar exercícios, imagens ou áudios desses materiais sem verificar licença. DOI é identificador persistente de publicação.

| Fonte primária | O que orienta no plano | Limite da aplicação |
| --- | --- | --- |
| [Nation, The Four Strands, 2007](https://doi.org/10.2167/illt039.0) | Auditar equilíbrio entre compreensão, produção, ensino explícito e fluência no curso | Registro localizado no repositório institucional; texto integral não recuperado nesta rodada. Aproximação 25/25/25/25 não será gate técnico por sessão. |
| [IES/WWC, Organizing Instruction and Study, 2007](https://ies.ed.gov/ncee/wwc/Docs/PracticeGuide/20072004.pdf) | Exemplos alternados com problemas, recuperação e estudo distribuído | Recomendações gerais; não validam especificamente o Acclivitas ou a agenda 1/3/7. |
| [Sweller, van Merriënboer e Paas, 2019](https://link.springer.com/article/10.1007/s10648-019-09465-5) | Reduzir carga irrelevante e retirar apoio conforme experiência | Não permite diagnosticar carga cognitiva individual a partir de uma omissão. |
| [Lyster e Saito, 2010](https://www.cambridge.org/core/journals/studies-in-second-language-acquisition/article/abs/oral-feedback-in-classroom-sla/4999EE1C8379B2BF026B148EAF373CA1) | Tentar pista de autocorreção antes da solução | Síntese de feedback ORAL em sala; transferência para escrita digital é hipótese a testar. |
| [Conselho da Europa, descritores CEFR](https://www.coe.int/en/web/common-european-framework-reference-languages/cefr-descriptors) | Objetivos comunicativos “consegue fazer” por atividade/modalidade | Mapeamento editorial não certifica curso ou aluno. |
| [Webb, Yanagisawa e Uchihara, 2020](https://onlinelibrary.wiley.com/doi/10.1111/modl.12671) | Separar reconhecimento/recuperação e medir retorno de vocabulário | Resultados de atividades de palavras não bastam para comunicação geral. |
| [Kim e Webb, 2022](https://onlinelibrary.wiley.com/doi/10.1111/lang.12479) | Manter espaçamento e medir desempenho tardio | Não estabelece sequência universal; não exige que intervalos crescentes superem os iguais. |
| [Abdelrahman, Wang e Nunes, Knowledge Tracing: A Survey, 2023](https://doi.org/10.1145/3569576) | Organizar estado/evidência e recomendação explicável; começar com regras | O survey não valida o modelo heurístico nem determina limiares para o Acclivitas. |
| [Li, Hew e Du, gamificação, 2024](https://link.springer.com/article/10.1007/s11423-023-10337-7) | Medir autonomia/competência além de conclusão | Competência percebida é diferente de proficiência linguística demonstrada; não extrapolar efeito para desbloqueio de redes. |
| [Jiang, Wang e Oga-Baldwin, 2026](https://www.cambridge.org/core/journals/studies-in-second-language-acquisition/article/relationship-between-selfdetermination-theorybased-l2-motivation-and-l2-achievement-a-multilevel-metaanalysis/2087AECB97019DB62425C897EE85C6A9) | Objetivos pessoais e autonomia, medidos separadamente da recompensa | A fonte confirma publicação em 29/09/2026. Distingue motivação extrínseca global, associada positivamente, de regulação externa/controlada, sem associação significativa. São associações, não prova de dano ou benefício da regra atual. |
| [TUFS, vogais longas japonesas](https://www.coelang.tufs.ac.jp/ja/en/pmod/practical/02-02-01.php) | Referência para contraste escrito/sonoro JA | Referência linguística, sem autorização implícita para copiar áudio nem escala de avaliação do app. |

Os dados históricos citados no parecer (242/300, 60/242, 72 abstenções e 33 exclusões) são do simulador anterior, não benchmark humano da versão nova. Os cálculos 80,7% e 24,8% são arredondamentos desses denominadores distintos, não taxas de transferência.

Referências a Duolingo, Pimsleur, Anki e Mimo são inspiração no parecer, sem ranking de eficácia ou funcionalidades atuais tomadas como requisitos. As propostas implementáveis foram derivadas das necessidades e do código local; não dependem de copiar esses produtos.

## Critério de encerramento por tipo de entrega

- **Implementado:** caminho completo e testes pertinentes; código e conteúdo versionados.
- **Validado no host:** cenários especificados passaram no computador; não implica aparelho.
- **Compilado Android/Apple:** build identificado daquela plataforma; não implica uso físico.
- **Validado em aparelho:** cenário e dispositivo reais documentados, incluindo acesso e áudio quando pertinentes.
- **Editorial aprovado:** revisor humano/idioma/rubrica/versão registrados; IA não assina no lugar da pessoa.
- **Aprendizagem medida:** participantes e dados coletados sob protocolo, resultados/limites relatados; eficácia causal exige desenho adequado.

M12, M13, M14 e C7/C9 antigos só serão marcados pelos respectivos aceites, sem encerramento automático porque existe um plano novo. Publicação, alteração de minutos e distribuição ficam fora desta entrega.

## Condições do lote e dos relatos · 02/12/2026

Compreensão escrita e escrita curta entram primeiro; fundamentos JA/KO têm objetivos próprios. Estabilidade P26-HTML precede sessões formativas de clareza/descoberta; P26-Android estável e adequado à participação precede a medida principal de aplicação/retorno em sete dias, conforme Q10; qualificação Apple e aprofundamentos P17–P22 não bloqueiam uma pesquisa exclusivamente textual em superfície adequada. Conteúdo precisa da revisão humana pertinente antes de ser usado como aprovado. Disponibilidade de revisores/participantes ainda não confirmada.

Relato voluntário por categoria, inclusive não informar/outro; nenhuma causa inferida de silêncio. Armazenar no aparelho, com identidade local de tentativa/versão sem coletar nome, idade exata, contato ou gravação para essa função. Exportação explícita, com prévia, seleção do que compartilhar e minimização. Compartilhar externamente é ação posterior do usuário; nenhuma transmissão automática ou serviço online é criado por este plano.

Pesquisa com adolescentes inclui processo apropriado de participação/assentimento e responsável conforme o protocolo aplicável; isso não exige novo cadastro sensível no fluxo de estudo. Amostra e comparação precisam distinguir os dois públicos. As fontes EPUB e limites da consulta estão em [experiência e livros](ux-e-livros.md).

O esquema de eventos P24a nasce junto de P02/P05 e da primeira prévia integrada, sem esperar agenda adaptativa ou perfil completo. Registrar oportunidade oferecida, apresentada, respondida, omitida, interrompida e indisponível de forma distinta; `begin()` não demonstra exposição visual. Ensino/feedback/exemplos também podem revelar solução: a novidade depende de família e histórico de exposição, não apenas de índice de variante.
