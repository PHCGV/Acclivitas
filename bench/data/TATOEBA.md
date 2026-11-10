# Recorte Tatoeba para a bancada Acclivitas

Preparado em 04/11/2026. Este recorte contém 20 frases-base em inglês e duas respostas propostas por frase, formando 40 candidatos de desenvolvimento. Nenhuma proposta foi revisada ou aprovada por um professor ou pelo usuário.

## Fonte e licença

As frases foram selecionadas em um recorte pequeno da [API oficial Tatoeba](https://api.tatoeba.org/) e verificadas individualmente em `https://api.tatoeba.org/v1/sentences/{id}`. O [contrato OpenAPI](https://api.tatoeba.org/openapi.json) documenta os campos de texto, idioma, licença e proprietário atual. O arquivo `tatoeba_sources.json` registra a resposta original da API, a URL verificável e o dia de coleta.

Todos os 20 registros informam **CC BY 2.0 FR** no campo `license` e **CK** no campo `owner`. `author` guarda esse nome para atribuição, acompanhado por `authorRole`: trata-se do proprietário/contribuidor atual informado pela API, não de uma alegação sobre o criador histórico de cada frase. A pesquisa não consultou todo o histórico editorial. Preservar essa distinção ao exibir os créditos.

- [Licença CC BY 2.0 FR](https://creativecommons.org/licenses/by/2.0/fr/)
- [Guia oficial de reutilização do corpus](https://en.wiki.tatoeba.org/articles/show/using-the-tatoeba-corpus)
- [Regras de contribuições CC0 e traduções](https://en.wiki.tatoeba.org/articles/show/cc0-contributions)

O guia do Tatoeba recomenda revisão de frases e traduções antes do uso em material didático. Etiquetas, avaliação de outros usuários e autoria declarada não garantem correção. A marca de proveniência verificada no JSON significa que texto, licença e proprietário foram conferidos na API; **não significa validação pedagógica**.

Não foram importados áudios, imagens ou traduções de outros colaboradores. O recorte não é um corpus completo nem uma classificação CEFR fornecida pelo Tatoeba.

## Atribuição e alterações

Modelo de crédito para cada exemplo:

> Frase de Tatoeba.org, registro [ID], contribuída/atribuída a CK conforme proprietário informado pela API na coleta de 04/11/2026. Licença CC BY 2.0 FR. Link: [URL do registro]. Respostas alternativas e alterações pedagógicas preparadas para o Acclivitas; pendentes de revisão humana.

Preservar o crédito e o link da licença nas exportações que reproduzam as frases. Os campos `modifications`, `validAnswer`, `invalidAnswer` e respectivas justificativas registram adaptações autorais propostas para a bancada. A licença CC BY da referência permanece identificada; essas variantes não devem ser apresentadas como citações literais do Tatoeba nem automaticamente relicenciadas como CC0.

As propostas válidas incluem controles idênticos, contrações e algumas paráfrases. As propostas diferentes alteram quantidade, pessoa, lugar, tempo, negação ou intenção. A decisão final cabe à revisão humana, considerando o objetivo do exercício. A interface deve ocultar os pareceres e justificativas propostos até o primeiro parecer humano ser salvo.

Cada referência e suas duas respostas compartilham um grupo. O grupo não deve ser dividido entre desenvolvimento e eventual teste reservado. Todos estes dados já estão expostos e pertencem ao conjunto de desenvolvimento.

## Consulta reproduzível

A busca inicial usou filtros `lang=eng`, `owner=CK`, `word_count=3-8`, `limit=30`, `sort=-created`, `is_unapproved=no` e `is_orphan=no`. Buscas adicionais pequenas por termos como `two tickets`, `She is happy`, `I work at home` e `I went to school` ampliaram os temas. O esquema de busca é documentado na API oficial; nenhuma raspagem de corpus integral foi usada.

As 20 referências selecionadas são conferidas por ID individual no arquivo JSON. Autoria histórica, adequação ao A1/A2 e equivalência das paráfrases continuam questões de revisão; não preencher dados ausentes por inferência.
