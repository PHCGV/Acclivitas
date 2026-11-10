# Exemplos da internet e variantes aceitas

Data: 04/11/2026. Proposta para evolução do Acclivitas, sem importação de conteúdo nem mudança do APK nesta etapa.

## Proposta

Usar fontes abertas como matéria-prima de curadoria. Uma ocorrência na internet demonstra um uso, mas não garante que a frase seja correta, adequada ao nível ou equivalente à resposta de uma questão. Cada variante aprovada precisa estar ligada ao objetivo específico do exercício.

O primeiro resultado útil pode ser uma coleção pequena de variantes revisadas nas lições existentes. Isso aproveita a lista de respostas aceitas do aplicativo e não depende de instalar uma LLM. O modelo local poderá ajudar na triagem e, após validação, na análise de paráfrases inéditas.

## Fontes verificadas

| Fonte | Uso proposto | Condições e limites |
|---|---|---|
| [Tatoeba: exportações](https://tatoeba.org/en/downloads) e [guia de reutilização](https://en.wiki.tatoeba.org/articles/show/using-the-tatoeba-corpus) | Selecionar frases em inglês, traduções em português e possíveis formulações alternativas. | O guia informa licença textual padrão CC BY 2.0 FR, com atribuição; há contribuições originais em CC0. Conferir a licença do conteúdo selecionado. O projeto recomenda revisão das frases para material didático, pois avaliações e etiquetas não eliminam todos os erros. |
| [WordNet](https://wordnet.princeton.edu/) e [licença oficial](https://wordnet.princeton.edu/license-and-commercial-use) | Encontrar sentidos, categorias gramaticais e candidatos lexicais. | Preservar os avisos exigidos na distribuição. Uma relação lexical não autoriza substituir palavras em qualquer contexto. O Princeton WordNet não recebe desenvolvimento novo; continua útil como referência, com atualização avaliada separadamente. |
| [Wiktionary](https://en.wiktionary.org/) e [extração estruturada Kaikki](https://kaikki.org/dictionary/English/index.html) | Consultar formas, sentidos, classe gramatical e etiquetas de uso informal/regional. | Kaikki disponibiliza dados extraídos sob as licenças do Wiktionary. Verificar atribuição e requisitos da licença escolhida, incluindo ShareAlike quando aplicável. Citações de terceiros e mídias podem ter condições diferentes das definições. Não presumir que todo exemplo citado esteja liberado para redistribuição. |

Fontes complementares de licença: [CC0 no Tatoeba](https://en.wiki.tatoeba.org/articles/show/cc0-contributions), [licenciamento da extração Kaikki](https://kaikki.org/dictionary/#copyright-and-license), [termos da Wikimedia](https://foundation.wikimedia.org/wiki/Policy:Terms_of_Use/en) e [direitos no Wiktionary](https://en.wiktionary.org/wiki/Wiktionary:Copyrights). Licença de um extrator de software não substitui a licença dos dados extraídos. Não tratar acesso público, atribuição isolada ou robots.txt como autorização genérica de reprodução.

Prioridade proposta: começar com um recorte do Tatoeba e variantes autorais revisadas. Consultar as outras fontes conforme as dúvidas lexicais aparecerem. Preferir exportações oficiais a raspagem de páginas. Não baixar um corpus inteiro para dentro do APK.

## Processo de preparação

1. **Selecionar:** partir das frases/objetivos já usados no curso A1/A2. Procurar variantes que atendam àquele contexto. Não assumir que a fonte já tenha classificação CEFR compatível com o curso.
2. **Guardar proveniência:** fonte, ID/URL e revisão/data do registro, autor/atribuição quando exigidos, idioma, licença específica, alterações feitas e versão da coleção. Conferir também a tradução usada.
3. **Limpar sem alterar sentido:** remover marcação, padronizar Unicode, espaços e apóstrofos quando apropriado; manter texto original. Não apagar negação, números ou sinais que diferenciem respostas.
4. **Gerar candidatos:** agrupar por objetivo, sentido, registro e variante regional. Mesma tradução portuguesa, semelhança textual ou proximidade por embeddings servem para buscar candidatos, não para aprová-los automaticamente. A relação entre traduções não é uma prova transitiva de equivalência.
5. **Revisar:** uma pessoa com domínio de inglês decide se a formulação preserva informação e cumpre a tarefa. A LLM pode sugerir etiquetas/justificativas, mas não produz sozinha o gabarito validado. Estado inicial: pendente.
6. **Testar:** para cada variante aceita, acrescentar casos de rejeição relevantes, como inversão de negação, pessoa ou quantidade. Usar a [avaliação comparativa](avaliacao-comparativa.md), preservando um conjunto reservado que não foi usado na curadoria ou no ajuste do modelo.
7. **Publicar:** empacotar apenas variantes aprovadas, notas pedagógicas e os créditos necessários. Versionar a coleção e manter snapshots de sessões antigas. Atualização de conteúdo não reclassifica respostas já concluídas nem concede bônus retroativo.

Uma variante pode ter aceitação diferente em exercícios distintos. A classificação é por idioma, sentido e tarefa, não uma substituição global.

## Exemplo autoral de aceitação por exercício

Este exemplo ilustra a política; não é uma frase importada ou atribuída a um registro específico das fontes.

Referência: **I am fine, thank you.** Objetivo: traduzir uma resposta cordial, permitindo conversa informal.

| Resposta | Tratamento proposto |
|---|---|
| I'm fine, thank you. | Aceitar contração. |
| I’m fine thank you | Aceitar apóstrofo/pontuação normalizados. |
| I'm fine, thanks. | Aceitar variante informal aprovada para este objetivo. |
| I'm not fine, thank you. | Rejeitar equivalência: a negação altera o sentido. |
| I'm okay, thanks. | Candidata a revisão; okay pode expressar nuance diferente de fine conforme o contexto. Não aprovar globalmente. |

Em uma tarefa que exige escrever I am por extenso, I'm deixa de cumprir o objetivo, mesmo com o sentido preservado.

Outra regra precisa de contexto: gonna representa going to em construções de futuro informal, mas não substitui livremente go + to indicando deslocamento. O verbete apresenta essa distinção. [Fonte lexical](https://en.wiktionary.org/wiki/gonna). Por isso, uma regra geral que transforme qualquer ocorrência de going to em gonna pode ensinar uma construção inadequada.

## Armazenamento e integração propostos

Na preparação de conteúdo, cada candidato deve ter: identificador estável, objetivo/ID do exercício, texto original e normalizado, idioma, registro, sentido, proveniência/licença, parecer, justificativa, revisor e versão. Informações externas ausentes não devem receber autores, URLs ou licenças inventados; o candidato permanece pendente.

O curso já compara respostas com listas explícitas e tem alternativas informais cadastradas no conteúdo. Uma primeira implementação pode ampliar essas listas com material revisado e notas de registro, acrescentando proveniência/créditos à coleção. Gírias ambíguas não entram na normalização global. Em baralhos Anki, conservar as variantes escolhidas pelo usuário e o idioma do baralho.

Depois, a LLM local pode receber um pequeno conjunto de exemplos revisados pertinentes ao exercício para ajudar a avaliar uma resposta nova. Trata-se de contexto local fornecido ao modelo, não de pesquisa aberta na internet durante a correção. Isso não exige treinar pesos nem adicionar um banco vetorial na primeira etapa. Se um ajuste fino vier a ser necessário, usar apenas dados com direitos e permissões compatíveis e manter o teste reservado fora do ajuste.

Estudo e comparação continuam offline. O modelo não pode autorizar uma variante permanentemente no banco a partir de uma única resposta, nem acessar o monitor ou conceder tempo diretamente.

## Primeiro lote sugerido

Selecionar uma unidade do curso, reunir um pequeno conjunto de candidatos pertinentes, revisar cada um e registrar créditos. Só então gerar o pacote de aceitação e executar a regressão. O tamanho do lote será definido pelo esforço de revisão, não pelo maior número de frases que for possível baixar.

Esta anotação não executou downloads de corpora, revisão pedagógica externa, treinamento ou integração automática de respostas.
