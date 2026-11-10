# Planejamento: aprendizado de idiomas para liberar redes sociais

Status: proposta de produto, sem implementação. Elaborado em 2 de novembro de 2026.

Atualização de 3 de novembro de 2026: o recorte de protótipo Android foi implementado separadamente; consulte `android-prototype.md` e `../README.md`. Este documento conserva o planejamento mais amplo do produto.

## 1. Objetivo e premissas

Transformar parte do impulso de abrir redes sociais em oportunidades curtas de aprender um idioma. O usuário define quanto pode usar os aplicativos selecionados e ganha pequenas extensões de tempo ao demonstrar aprendizado em quizzes.

Premissas iniciais, a validar: público adulto brasileiro; inglês para falantes de português; iniciantes; uso voluntário no próprio celular; um aparelho por usuário no MVP. “Linguagens” é interpretado como idiomas. Programação exigiria outra trilha pedagógica.

A hipótese de valor é dupla: aumentar a prática regular e ajudar a respeitar limites de redes sociais. Acertar um quiz imediatamente não demonstra, sozinho, retenção nem fluência. Essas duas dimensões precisam de avaliação posterior.

## 2. Público e descoberta

Entrevistar de 10 a 15 adultos que desejam reduzir distrações e já tentaram estudar inglês. Investigar uso atual, razões de abandono, disposição para conceder permissões e reação a falhas no quiz. Recrutar usuários de Android e iPhone antes de escolher a plataforma inicial.

Testar um protótipo navegável com 5 a 8 pessoas: configurar uma cota, atingir o limite, responder, errar, revisar e entender a recompensa. Registrar se o bloqueio é percebido como apoio, castigo ou simples obstáculo a contornar.

## 3. Regras propostas para o primeiro experimento

Todos os valores abaixo são parâmetros experimentais, não resultados comprovados.

| Regra | Proposta inicial |
|---|---|
| Cota básica | 30, 45 ou 60 minutos por dia; padrão de 30 |
| Abrangência | Uma cota compartilhada entre os aplicativos escolhidos |
| Consumo | Apenas o uso em primeiro plano dos apps selecionados, conforme precisão validada na plataforma |
| Quando exigir lição | Depois de consumir a cota disponível, antes de voltar às redes |
| Quiz | 5 questões, duração esperada de 1 a 3 minutos, sem prazo obrigatório para responder |
| Aprovação | Pelo menos 4 acertos em 5 |
| Recompensa | 5 minutos por quiz aprovado |
| Teto de bônus | 30 minutos por dia, até 6 concessões |
| Teto de uso | Cota básica + bônus; no máximo 90 minutos no perfil de 60 minutos |
| Validade | Saldo expira no fim do dia; não acumula para o dia seguinte |
| Horário de foco | Impede o uso mesmo com saldo; bônus fica disponível depois, dentro do mesmo dia |
| Após o teto | É possível continuar estudando, mas sem ganhar novos minutos naquele dia |

O quiz não será exigido a cada abertura enquanto houver saldo. Um modo que pede lição no primeiro acesso do dia pode ser estudado posteriormente, separado do experimento inicial.

Exemplo: Ana escolhe Instagram e TikTok e uma cota conjunta de 30 minutos. Usa 20 minutos no Instagram e 10 no TikTok. O acesso é restringido. Ela abre o aplicativo de estudos, acerta 4 das 5 questões e recebe 5 minutos para usar em qualquer um dos dois. Consumido o bônus, ambos voltam ao estado restrito. Se estiver dentro de um horário de foco, a recompensa não remove a restrição de horário.

O usuário poderá encerrar o compromisso e alterar configurações de maneira explícita. Ele continua controlando as permissões do aparelho; o produto não promete impedir desinstalação ou ser impossível de contornar. Mudanças de cota, pausas e permissões revogadas devem aparecer no histórico local, sem mensagens de culpa.

## 4. Fluxo de uso

1. Explicar a proposta e os dados necessários, com exemplo concreto de cota e bônus.
2. Escolher o idioma e fazer um diagnóstico curto, com opção de começar do básico.
3. Selecionar apps, cota diária e horários de foco opcionais.
4. Autorizar os recursos necessários do sistema, com explicação contextual.
5. Usar as redes dentro do saldo disponível.
6. Ao atingir o limite, exibir a restrição permitida pela plataforma e orientar o acesso à lição.
7. Responder ao quiz dentro do aplicativo de estudos.
8. Receber correções; se aprovado e elegível, ganhar o bônus uma única vez.
9. Reaplicar a restrição ao consumir o saldo.
10. Consultar progresso, revisões e uso no resumo diário.

Não pressupor que um quiz completo possa aparecer sobre Instagram/TikTok nem que um botão da tela de bloqueio possa abrir o app de estudos em todas as versões. Validar essa transição na prova técnica e oferecer orientação para abertura manual quando necessário.

## 5. Proposta pedagógica

Começar com cerca de 300 questões revisadas, organizadas em 30 a 40 objetivos pequenos: saudações, apresentação, números, rotina, alimentação e situações cotidianas. Cada questão precisa de objetivo, resposta, justificativa, nível, alternativas plausíveis e versão de conteúdo.

Tipos iniciais: escolher significado em contexto, completar frases e montar frases curtas. Combinar reconhecimento e produção simples para não depender apenas de reconhecimento de alternativas. Áudio e avaliação de fala ficam para outra etapa.

Proposta de composição do quiz: 3 questões de revisão e 2 de conteúdo atual, ajustando quando ainda não houver histórico. Agendar revisões de acordo com acertos e erros, testando inicialmente intervalos de 1, 3 e 7 dias. Esses intervalos deverão ser calibrados no piloto.

Ao errar, mostrar a resposta e uma explicação breve. Se ficar abaixo de 4/5, oferecer revisão guiada e depois outro quiz com formulações equivalentes. Após falhas consecutivas, reduzir a dificuldade e apresentar exemplo resolvido. Uma resposta copiada imediatamente do exemplo não deve ser tratada como domínio: a nova tentativa precisa de transferência para outra frase.

Tentativas não gastam “vidas”, dinheiro ou o saldo já conquistado. Permitir parar e voltar depois. Não transformar dificuldade de aprendizagem em sequência interminável obrigatória. O bloqueio decorre do compromisso escolhido, não de uma punição adicional por errar.

Medir retenção em questões equivalentes depois de alguns dias. As revisões diagnósticas devem ser identificadas separadamente para que a recompensa não esconda resultados de aprendizagem.

## 6. Escopo do MVP

Incluir:

- Inglês básico para adultos falantes de português.
- Uma plataforma móvel, escolhida depois da validação técnica e das entrevistas.
- Seleção de aplicativos, cota conjunta e uma janela diária opcional de foco.
- Restrição, quiz, bônus limitado e nova restrição.
- Conteúdo revisado, correção e revisões simples.
- Tela inicial com saldo, estado das permissões e próxima revisão.
- Histórico e resumo de aprendizagem e uso, preferencialmente locais.
- Operação sem conexão para questões baixadas, regras e saldo.
- Configurações, explicação de permissões e exclusão dos dados locais.

Adiar: múltiplos idiomas, contas obrigatórias, sincronização entre aparelhos, ranking, rede social, tutor de IA, fala, controle parental, integração com escolas, assinaturas e bloqueio de sites. Acessar redes pelo navegador ou por outro aparelho fica fora da garantia do MVP e deve ser explicado.

## 7. Viabilidade por plataforma

### iPhone

A Apple oferece Family Controls para autorização, Managed Settings para restrições e Device Activity para monitorar horários e limiares. A autorização individual permite casos de autocontrole. A distribuição exige solicitar o entitlement de Family Controls; a autorização individual pode ser revogada pelo dono do aparelho e não impede a exclusão do app. Fontes: [Family Controls](https://developer.apple.com/documentation/familycontrols?language=swift), [Screen Time frameworks](https://developer.apple.com/documentation/screentimeapidocumentation/), [WWDC22: Screen Time API](https://developer.apple.com/videos/play/wwdc2022/110336/).

### Android

UsageStatsManager disponibiliza estatísticas e eventos; grande parte da API exige acesso de uso concedido nas configurações. Essa API não deve ser confundida com um mecanismo de suspensão de outros apps. Fonte: [UsageStatsManager](https://developer.android.com/reference/android/app/usage/UsageStatsManager).

Se a solução depender de AccessibilityService, justificar a necessidade e conferir as exigências de declaração, consentimento e aprovação do Google Play. Não apresentar o produto como ferramenta de acessibilidade se essa não for sua finalidade. A política não constitui aprovação antecipada da solução. Fonte: [política de AccessibilityService](https://support.google.com/googleplay/android-developer/answer/10964491?hl=en).

### Decisão de plataforma

Fazer uma prova curta nas duas plataformas e implementar o MVP apenas naquela que reunir acesso ao público-alvo, caminho de distribuição aceitável e confiabilidade suficiente. Um site ou PWA não será a base do bloqueio de aplicativos nativos. Se nenhuma abordagem passar, revisar a promessa do produto antes de investir no app completo.

## 8. Arquitetura proposta

Primeira versão com interface móvel e integração nativa para controle do sistema. Definir o framework após a prova técnica, evitando escolher por conveniência antes de conhecer as extensões e permissões necessárias.

Quatro módulos: controle de acesso e permissões; regras de cota e recompensas; conteúdo e revisão; progresso local. O sistema operacional aplica a restrição; o módulo de regras decide quando ela deve existir. Persistir progresso e saldo no aparelho. Conteúdo inicial versionado e distribuído com o app, sem painel administrativo obrigatório.

Dados mínimos: configurações, referência local dos apps selecionados, objetivos pedagógicos, questões, tentativas, estado de revisão e registro de créditos e consumo. Cada aprovação gera um identificador único para impedir crédito duplicado ao reabrir a tela, repetir uma operação ou reiniciar o aplicativo.

Não depender de um temporizador JavaScript em primeiro plano. Validar callbacks, execução em segundo plano e persistência nos aparelhos reais. Estabelecer comportamento para reinício, meia-noite, mudança de fuso e alteração de relógio, evitando reinicialização indevida de cota. Se não houver medição confiável, mostrar o problema e não apresentar um saldo fictício como preciso.

Sem conexão, o conteúdo local continua disponível. Sem permissão de controle, o app informa claramente que o bloqueio está inativo. Não tentar recuperar permissões silenciosamente.

## 9. Privacidade e acessibilidade

Manter dados de uso no dispositivo por padrão; não ler mensagens, senhas, publicações ou conteúdo dos outros apps. Não enviar identificadores de aplicativos ou histórico detalhado para serviços externos. Se for preciso telemetria no piloto, limitar a eventos necessários, consentidos e compatíveis com a plataforma. Preferir coleta voluntária de resultados agregados quando possível.

Planejar fonte ajustável, leitor de tela, contraste, feedback que não dependa apenas de cor e ausência de cronômetro obrigatório nos quizzes. O recorte adulto evita misturar o MVP com fluxos de responsáveis e controle parental.

## 10. Cronograma e responsáveis

Estimativa de planejamento: 10 a 14 semanas, com uma pessoa de desenvolvimento móvel experiente, apoio parcial de design/produto, revisão pedagógica de inglês e testes. Aprovações das lojas e acesso a aparelhos podem ampliar o prazo. Sem equipe definida e plataforma validada, não há estimativa financeira defensável.

| Etapa | Duração indicativa | Entrega e critério de avanço |
|---|---|---|
| Descoberta e prova técnica | 1–2 semanas | Entrevistas, bloqueio/liberação em aparelho real e decisão documentada de plataforma |
| Fluxos, regras e conteúdo piloto | 2 semanas | Protótipo compreensível, regras fechadas e primeiro lote revisado |
| Construção incremental do MVP | 5–7 semanas | Ciclo completo operando, com persistência e tratamento de falhas |
| Piloto e ajustes | 2–3 semanas | Resultados de uso e retenção; decisão de continuar, ajustar ou parar |

Orçamento futuro deve separar desenvolvimento, design, conteúdo, revisão, aparelhos de teste, contas de distribuição, testes e suporte. Backend e serviços de IA não são despesas obrigatórias do primeiro MVP.

## 11. Plano de validação

Piloto de 20 a 30 adultos por 3 a 4 semanas, com alguns dias iniciais de observação consentida para estabelecer referência de uso. Essa amostra fornece sinais iniciais; não comprova eficácia populacional nem causalidade por si só.

Indicadores: conclusão da configuração; permissões concedidas; dias ativos; pessoas que chegam ao limite e iniciam/concluem lição; acertos imediatos e posteriores; uso diário comparado ao próprio início; desativação de permissões; frustração relatada; falhas e consumo de bateria.

Separar saldo concedido, saldo consumido, total de uso e tempo de estudo. Não usar minutos de redes “vendidos” pelo quiz como medida de sucesso.

Critérios provisórios para avançar: pelo menos 80% dos participantes configuram sem ajuda; ao menos metade dos usuários ativados pratica em 3 dias da semana final; retenção posterior mostra evolução em relação ao diagnóstico; mediana de uso não aumenta contra o período inicial; nenhum defeito crítico conhecido em concessão duplicada ou reaplicação da restrição. Registrar resultados inconclusivos e rever esses limiares antes de ampliar o lançamento.

Validar restrição com app aberto e fechado, alternância entre redes, reinício do celular, falta de internet, mudança de dia, relógio alterado, permissão revogada e modos de economia de bateria. Medir atraso de aplicação e seu impacto; definir tolerância por plataforma com a prova técnica, antes de prometer precisão ao público.

## 12. Riscos e decisões

| Risco | Resposta proposta |
|---|---|
| Usuário estuda só para desbloquear e não retém | Questões de transferência, revisão posterior e métricas separadas |
| Recompensa aumenta uso de redes | Teto fixo de bônus e comparação com linha de base |
| Frustração leva à desinstalação | Feedback claro, revisão guiada, dificuldade adaptada e controle voluntário |
| Bloqueio falha ou loja rejeita abordagem | Prova técnica primeiro; reavaliar escopo antes de construir |
| Conteúdo errado ou repetitivo | Revisão humana, versionamento e variedade por objetivo |
| Contorno via navegador/outro aparelho | Escopo transparente; não prometer cobertura fora do dispositivo |

Monetização é uma hipótese posterior: assinatura por mais trilhas e relatórios, preservando os limites de bem-estar. Não vender minutos extras nem usar anúncios como forma de desbloqueio.

Decisões pendentes: plataforma inicial; acesso à equipe e aparelhos; idiomas futuros; quais valores de cota e bônus os usuários aceitam; se haverá modo de lição antes do primeiro acesso. As premissas acima permitem testar o conceito sem depender dessas expansões.

## 13. Próximo marco

Executar descoberta e prova técnica. Só então fechar orçamento e compromisso de desenvolvimento. A lista operacional e os critérios de aceite estão em [todo.md](todo.md).

## Atualização de 05/11/2026 — bancada LLM

O protótipo Android e a bancada local avançaram além do plano original acima. A próxima etapa experimental está em [critérios e instrução da LLM](llm-proximo-experimento.md): conferir a rubrica dos 62 casos revisados, auditar divergências, testar uma instrução candidata no mesmo Gemma e comparar rodadas com versões compatíveis. A revisão dos 38 casos restantes pode continuar em paralelo. Esta anotação não inicia treinamento nem integração ao APK.
