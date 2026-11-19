// Fonte editável das unidades piloto A1 de francês e italiano da prévia (não é carregada pelo navegador).
// Exportação: node tools/build-preview-course.cjs (confere com --check, sem escrever). O gerador valida estrutura,
// ids estáveis, gabaritos, proveniência e estado editorial de cada item antes de exportar para learning-unit-content.js.
// Conteúdo original elaborado para o Acclivitas com assistência de IA. Nenhuma frase, tradução ou áudio de terceiros foi
// importado. Referência curricular (QECR/CEFR) usada apenas para objetivos parafraseados. Revisão humana de idioma pendente.
// Ao editar: preserve os ids de unidade, etapa e item (tentativas e progresso salvos dependem deles).
window.coursePilotSource = {
  "fr": {
    "A1": {
      "id": "fr-a1-p01",
      "title": "Primeiros contatos em francês",
      "objective": "Cumprimentar, apresentar-se, perguntar nome e origem, dar informações pessoais simples e fazer pedidos corteses.",
      "description": "Cumprimentar, apresentar-se, perguntar nome e origem, dar informações pessoais simples e fazer pedidos corteses.\nBonjour cumprimenta durante o dia; bonsoir, à noite; salut é informal. Je m'appelle apresenta o nome. Tu é usado entre colegas e amigos; vous, com quem você trata formalmente. S'il vous plaît e merci tornam os pedidos corteses.\nUnidade piloto A1: não representa o nível A1 completo. Conteúdo original ainda sem revisão de um especialista no idioma.",
      "pilot": true,
      "provenance": {
        "id": "acclivitas-original-2026-11-11",
        "authorship": "Elaboração original assistida por IA para o projeto Acclivitas, em 11/11/2026.",
        "externalTextSources": [],
        "curricularReference": "QECR/CEFR, descritores do nível A1 (Conselho da Europa): objetivos parafraseados; não é fonte das frases.",
        "curricularReferenceUrl": "https://www.coe.int/en/web/common-european-framework-reference-languages/cefr-descriptors",
        "license": "Conteúdo original do projeto Acclivitas. Nenhuma licença aberta foi declarada; as condições de uso fora do projeto ficam a definir pelos responsáveis.",
        "editorialStatus": "piloto — revisão humana de idioma pendente"
      },
      "steps": [
        {
          "id": "fr-a1-p01:0",
          "title": "Lição 1",
          "kind": "lesson",
          "objective": "Cumprimentar, despedir-se e dizer o próprio nome.",
          "items": [
            {
              "id": "fr-a1-p01-l1-01",
              "kind": "CHOICE",
              "context": "Primeiro dia de aula",
              "locale": "fr-FR",
              "prompt": "Leia a situação e escolha a resposta.\nBonjour, Julien ! Je m'appelle Claire. Et toi, comment tu t'appelles ?\nQual é o nome de quem fala?",
              "reference": "Claire",
              "accepted": [
                "Claire"
              ],
              "options": [
                "Julien",
                "Claire",
                "Sophie",
                "Marc"
              ],
              "correctIndex": 1,
              "explanation": "Je m'appelle Claire = eu me chamo Claire: o nome de quem fala vem depois de je m'appelle. Julien é a pessoa cumprimentada. Comment tu t'appelles ? pergunta o nome de forma informal.",
              "helpPt": "Procure o nome que aparece logo depois de je m'appelle.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "fr-a1-p01-l1-02",
              "kind": "LISTEN",
              "context": "Fim do expediente",
              "locale": "fr-FR",
              "prompt": "Situação: Fim do expediente. Ouça. O que a pessoa faz?",
              "reference": "Au revoir, Marc ! À demain.",
              "speakText": "Au revoir, Marc ! À demain.",
              "accepted": [
                "Despede-se até o dia seguinte."
              ],
              "options": [
                "Despede-se até o dia seguinte.",
                "Cumprimenta Marc pela manhã.",
                "Pergunta o nome de Marc.",
                "Agradece a Marc."
              ],
              "correctIndex": 0,
              "explanation": "Au revoir é uma despedida; à demain significa até amanhã. Por isso a pessoa se despede até o dia seguinte.",
              "helpPt": "Ouça a primeira e a última expressão e pense no momento em que elas são usadas.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "fr-a1-p01-l1-03",
              "kind": "GAP",
              "context": "Na rua, à noite",
              "locale": "fr-FR",
              "prompt": "Complete a conversa com uma expressão do banco. Banco: Merci · Au revoir · Bonsoir · À demain\n____, madame. Je m'appelle Hugo, votre voisin.",
              "reference": "Bonsoir, madame. Je m'appelle Hugo, votre voisin.",
              "accepted": [
                "Bonsoir"
              ],
              "explanation": "Bonsoir cumprimenta à noite e combina com uma apresentação. Au revoir e à demain são despedidas; merci agradece.",
              "helpPt": "Hugo está começando a conversa, à noite. Qual expressão abre um encontro?",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "fr-a1-p01-l1-04",
              "kind": "TEXT",
              "context": "Mensagem no grupo da turma",
              "locale": "fr-FR",
              "prompt": "Copie do texto apenas a palavra que responde à pergunta.\nSalut ! Moi, c'est Léa. Je suis dans le groupe de français.\nQue palavra informal Léa usa para cumprimentar?",
              "reference": "Salut",
              "accepted": [
                "Salut"
              ],
              "explanation": "Salut é um cumprimento informal, comum entre amigos e colegas. Moi, c'est Léa também apresenta o nome de modo informal.",
              "helpPt": "Releia o começo da mensagem; maiúsculas e ponto final não contam.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "fr-a1-p01-l1-05",
              "kind": "SPEAK",
              "context": "Apresentação na aula",
              "locale": "fr-FR",
              "prompt": "Repita a frase em francês. Confira a transcrição antes de confirmar.\nBonjour, je m'appelle Paul.",
              "reference": "Bonjour, je m'appelle Paul.",
              "speakText": "Bonjour, je m'appelle Paul.",
              "accepted": [
                "Bonjour, je m'appelle Paul.",
                "Bonjour je m'appelle Paul"
              ],
              "explanation": "Bonjour cumprimenta durante o dia e je m'appelle + nome apresenta você. Em appelle, o ll soa como um l só.",
              "helpPt": "Escreva a frase como aparece; maiúsculas e ponto final não contam. A pronúncia não é avaliada.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            }
          ]
        },
        {
          "id": "fr-a1-p01:1",
          "title": "Lição 2",
          "kind": "lesson",
          "objective": "Perguntar o nome e a origem de alguém e responder.",
          "items": [
            {
              "id": "fr-a1-p01-l2-01",
              "kind": "CHOICE",
              "context": "Intercâmbio na universidade",
              "locale": "fr-FR",
              "prompt": "Leia a situação e escolha a resposta.\nJe m'appelle Ana. Je viens du Brésil, de Recife.\nDe que país Ana vem?",
              "reference": "Do Brasil",
              "accepted": [
                "Do Brasil"
              ],
              "options": [
                "Da França",
                "Do Brasil",
                "De Portugal",
                "Da Itália"
              ],
              "correctIndex": 1,
              "explanation": "Je viens du Brésil = venho do Brasil. Du é a junção de de + le, usada antes de le Brésil. De Recife informa a cidade.",
              "helpPt": "Procure o país que vem depois de je viens.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "fr-a1-p01-l2-02",
              "kind": "LISTEN",
              "context": "Recepção de um curso",
              "locale": "fr-FR",
              "prompt": "Situação: Recepção de um curso. Ouça. O que a recepcionista pergunta?",
              "reference": "Bonjour, monsieur. Comment vous appelez-vous ?",
              "speakText": "Bonjour, monsieur. Comment vous appelez-vous ?",
              "accepted": [
                "O nome da pessoa."
              ],
              "options": [
                "A idade da pessoa.",
                "O nome da pessoa.",
                "De onde a pessoa vem.",
                "Onde a pessoa mora."
              ],
              "correctIndex": 1,
              "explanation": "Comment vous appelez-vous ? pergunta o nome com vous, forma usada com quem se trata formalmente. Entre colegas, a mesma pergunta é comment tu t'appelles ?",
              "helpPt": "A pergunta usa o mesmo verbo de je m'appelle.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "fr-a1-p01-l2-03",
              "kind": "GAP",
              "context": "Conversa entre colegas",
              "locale": "fr-FR",
              "prompt": "Complete a conversa com uma expressão do banco. Banco: appelle · viens · habite · parle\n— Tu ____ d'où ? — De Montréal, au Canada.",
              "reference": "— Tu viens d'où ? — De Montréal, au Canada.",
              "accepted": [
                "viens"
              ],
              "explanation": "Tu viens d'où ? pergunta a origem de modo informal, comum na fala. Viens é a forma de venir (vir) com tu: je viens, tu viens.",
              "helpPt": "A resposta informa uma cidade de origem. Qual verbo combina com tu e com d'où?",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "fr-a1-p01-l2-04",
              "kind": "TEXT",
              "context": "Ficha de inscrição",
              "locale": "fr-FR",
              "prompt": "Copie do texto apenas a palavra que responde à pergunta.\nJe m'appelle Inès. Je viens de Dakar, au Sénégal.\nDe que cidade Inès vem?",
              "reference": "Dakar",
              "accepted": [
                "Dakar"
              ],
              "explanation": "Je viens de + cidade indica a origem: je viens de Dakar = venho de Dakar. Au Sénégal informa o país.",
              "helpPt": "A cidade aparece depois de je viens de; o país vem em seguida.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "fr-a1-p01-l2-05",
              "kind": "SPEAK",
              "context": "Primeira conversa",
              "locale": "fr-FR",
              "prompt": "Repita a frase em francês. Confira a transcrição antes de confirmar.\nJe m'appelle Marina et je viens de São Paulo.",
              "reference": "Je m'appelle Marina et je viens de São Paulo.",
              "speakText": "Je m'appelle Marina et je viens de São Paulo.",
              "accepted": [
                "Je m'appelle Marina et je viens de São Paulo."
              ],
              "explanation": "Et liga duas informações: o nome e a cidade de origem. Je viens de + cidade diz de onde você vem.",
              "helpPt": "Escreva a frase como aparece; maiúsculas e ponto final não contam. A pronúncia não é avaliada.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            }
          ]
        },
        {
          "id": "fr-a1-p01:2",
          "title": "Lição 3",
          "kind": "lesson",
          "objective": "Dar e localizar informações pessoais simples: cidade, idade e idiomas.",
          "items": [
            {
              "id": "fr-a1-p01-l3-01",
              "kind": "CHOICE",
              "context": "Perfil em um aplicativo de intercâmbio",
              "locale": "fr-FR",
              "prompt": "Leia a situação e escolha a resposta.\nJ'habite à Lyon. J'ai vingt-deux ans. Je parle portugais et anglais.\nQuantos anos a pessoa tem?",
              "reference": "22 anos",
              "accepted": [
                "22 anos"
              ],
              "options": [
                "20 anos",
                "12 anos",
                "22 anos",
                "32 anos"
              ],
              "correctIndex": 2,
              "explanation": "J'ai vingt-deux ans = tenho 22 anos. Em francês, a idade usa o verbo avoir (ter): j'ai … ans.",
              "helpPt": "A idade aparece com j'ai e ans. Vingt = 20; deux = 2.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "fr-a1-p01-l3-02",
              "kind": "LISTEN",
              "context": "Reunião on-line",
              "locale": "fr-FR",
              "prompt": "Situação: Reunião on-line. Ouça. Em que cidade a pessoa mora?",
              "reference": "J'habite à Bordeaux, mais je travaille à Paris.",
              "speakText": "J'habite à Bordeaux, mais je travaille à Paris.",
              "accepted": [
                "Bordeaux"
              ],
              "options": [
                "Paris",
                "Bordeaux",
                "Lyon",
                "Nice"
              ],
              "correctIndex": 1,
              "explanation": "J'habite à indica onde a pessoa mora; je travaille à indica onde ela trabalha. Mais (mas) separa as duas informações.",
              "helpPt": "Duas cidades aparecem. Lembre qual verbo informa onde alguém mora.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "fr-a1-p01-l3-03",
              "kind": "GAP",
              "context": "Conversa no intervalo",
              "locale": "fr-FR",
              "prompt": "Complete a conversa com uma expressão do banco. Banco: habite · parle · ai · viens\nJe ____ espagnol et un peu de français.",
              "reference": "Je parle espagnol et un peu de français.",
              "accepted": [
                "parle"
              ],
              "explanation": "Je parle + idioma diz que língua você fala: je parle espagnol = falo espanhol. Em francês, nomes de idiomas se escrevem com minúscula.",
              "helpPt": "A frase fala de idiomas. Qual verbo combina com eles?",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "fr-a1-p01-l3-04",
              "kind": "TEXT",
              "context": "Cartão de identificação do curso",
              "locale": "fr-FR",
              "prompt": "Copie do texto apenas a palavra que responde à pergunta.\nJe m'appelle Tom. J'ai trente ans. Je parle anglais et allemand.\nQue outro idioma Tom fala, além do inglês?",
              "reference": "allemand",
              "accepted": [
                "allemand"
              ],
              "explanation": "Je parle anglais et allemand = falo inglês e alemão. Et (e) liga os dois idiomas.",
              "helpPt": "Procure os idiomas depois de je parle; anglais é o inglês.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "fr-a1-p01-l3-05",
              "kind": "SPEAK",
              "context": "Apresentação pessoal",
              "locale": "fr-FR",
              "prompt": "Repita a frase em francês. Confira a transcrição antes de confirmar.\nJ'habite à Porto Alegre et je parle portugais.",
              "reference": "J'habite à Porto Alegre et je parle portugais.",
              "speakText": "J'habite à Porto Alegre et je parle portugais.",
              "accepted": [
                "J'habite à Porto Alegre et je parle portugais."
              ],
              "explanation": "J'habite à + cidade diz onde você mora; je parle + idioma diz que língua você fala.",
              "helpPt": "Escreva a frase como aparece; maiúsculas e ponto final não contam. A pronúncia não é avaliada.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            }
          ]
        },
        {
          "id": "fr-a1-p01:3",
          "title": "Lição 4",
          "kind": "lesson",
          "objective": "Fazer pedidos simples e responder com cortesia.",
          "items": [
            {
              "id": "fr-a1-p01-l4-01",
              "kind": "CHOICE",
              "context": "Na cafeteria",
              "locale": "fr-FR",
              "prompt": "Leia a situação e escolha a resposta.\nBonjour. Un café, s'il vous plaît.\nO que a pessoa faz?",
              "reference": "Pede um café com educação.",
              "accepted": [
                "Pede um café com educação."
              ],
              "options": [
                "Agradece por um café.",
                "Recusa um café.",
                "Pergunta o preço do café.",
                "Pede um café com educação."
              ],
              "correctIndex": 3,
              "explanation": "S'il vous plaît = por favor, na forma usada com quem se trata formalmente. Un café, s'il vous plaît é um pedido curto e educado.",
              "helpPt": "Pense no sentido de s'il vous plaît.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "fr-a1-p01-l4-02",
              "kind": "LISTEN",
              "context": "Na padaria",
              "locale": "fr-FR",
              "prompt": "Situação: Na padaria. Ouça. Como a segunda pessoa responde ao agradecimento?",
              "reference": "Merci beaucoup ! — De rien.",
              "speakText": "Merci beaucoup ! — De rien.",
              "accepted": [
                "Responde que não foi nada."
              ],
              "options": [
                "Pede desculpas.",
                "Despede-se.",
                "Responde que não foi nada.",
                "Cumprimenta a outra pessoa."
              ],
              "correctIndex": 2,
              "explanation": "Merci beaucoup = muito obrigado(a). De rien = de nada, resposta comum a um agradecimento.",
              "helpPt": "A primeira pessoa agradece. Ouça a resposta curta que vem depois.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "fr-a1-p01-l4-03",
              "kind": "GAP",
              "context": "Na rua, procurando a estação",
              "locale": "fr-FR",
              "prompt": "Complete a conversa com uma expressão do banco. Banco: Merci · Excusez-moi · De rien · Au revoir\n____, où est la gare, s'il vous plaît ?",
              "reference": "Excusez-moi, où est la gare, s'il vous plaît ?",
              "accepted": [
                "Excusez-moi"
              ],
              "explanation": "Excusez-moi chama a atenção de alguém com educação antes de uma pergunta. Où est la gare ? = onde fica a estação?",
              "helpPt": "A pessoa vai interromper alguém na rua para perguntar algo.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "fr-a1-p01-l4-04",
              "kind": "TEXT",
              "context": "Pedido no restaurante",
              "locale": "fr-FR",
              "prompt": "Copie do texto apenas as palavras que dizem o que é pedido.\nBonsoir. Je voudrais une eau minérale, s'il vous plaît.\nO que a cliente pede?",
              "reference": "une eau minérale",
              "accepted": [
                "une eau minérale",
                "eau minérale"
              ],
              "explanation": "Je voudrais = eu gostaria; é uma forma educada de pedir. Une eau minérale = uma água mineral.",
              "helpPt": "O pedido vem depois de je voudrais. Copie com o acento.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "fr-a1-p01-l4-05",
              "kind": "SPEAK",
              "context": "Na bilheteria",
              "locale": "fr-FR",
              "prompt": "Repita a frase em francês. Confira a transcrição antes de confirmar.\nJe voudrais un billet, s'il vous plaît.",
              "reference": "Je voudrais un billet, s'il vous plaît.",
              "speakText": "Je voudrais un billet, s'il vous plaît.",
              "accepted": [
                "Je voudrais un billet, s'il vous plaît.",
                "Je voudrais un billet s'il vous plaît"
              ],
              "explanation": "Je voudrais + o que você quer + s'il vous plaît forma um pedido educado. Un billet = um bilhete ou ingresso.",
              "helpPt": "Escreva a frase como aparece; maiúsculas e ponto final não contam. A pronúncia não é avaliada.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            }
          ]
        },
        {
          "id": "fr-a1-p01:4",
          "title": "Checkpoint",
          "kind": "checkpoint",
          "objective": "Retomar o que foi ensinado nas quatro lições.",
          "items": [
            {
              "id": "fr-a1-p01-cp-01",
              "kind": "CHOICE",
              "context": "Novo colega de curso",
              "locale": "fr-FR",
              "prompt": "Leia a situação e escolha a resposta.\nSalut ! Moi, c'est Nico. Je viens de Lille et j'habite à Nantes.\nOnde Nico mora?",
              "reference": "Em Nantes",
              "accepted": [
                "Em Nantes"
              ],
              "options": [
                "Em Lille",
                "Em Nantes",
                "Em Lyon",
                "Em Paris"
              ],
              "correctIndex": 1,
              "explanation": "Je viens de Lille indica a origem; j'habite à Nantes indica onde Nico mora agora.",
              "helpPt": "Lembre a diferença entre je viens de e j'habite à.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "fr-a1-p01-cp-02",
              "kind": "LISTEN",
              "context": "Café, à noite",
              "locale": "fr-FR",
              "prompt": "Situação: Café, à noite. Ouça. O que a pessoa pede?",
              "reference": "Bonsoir. Une eau minérale et un café, s'il vous plaît.",
              "speakText": "Bonsoir. Une eau minérale et un café, s'il vous plaît.",
              "accepted": [
                "Uma água mineral e um café."
              ],
              "options": [
                "Só um café.",
                "Uma água mineral e um café.",
                "Um café e um bilhete.",
                "Só uma água mineral."
              ],
              "correctIndex": 1,
              "explanation": "Et liga os dois pedidos: une eau minérale et un café. S'il vous plaît mantém o pedido educado.",
              "helpPt": "Ouça tudo o que vem antes de s'il vous plaît.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "fr-a1-p01-cp-03",
              "kind": "GAP",
              "context": "Festa da turma",
              "locale": "fr-FR",
              "prompt": "Complete a conversa com uma expressão do banco. Banco: viens · t'appelles · parles · habites\n— Comment tu ____ ? — Je m'appelle Chloé.",
              "reference": "— Comment tu t'appelles ? — Je m'appelle Chloé.",
              "accepted": [
                "t'appelles"
              ],
              "explanation": "Comment tu t'appelles ? pergunta o nome de modo informal. A resposta usa je m'appelle + nome.",
              "helpPt": "Observe a resposta: ela informa um nome.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "fr-a1-p01-cp-04",
              "kind": "TEXT",
              "context": "Ficha do curso",
              "locale": "fr-FR",
              "prompt": "Copie do texto apenas a palavra que responde à pergunta.\nJe m'appelle Emma. J'ai vingt ans. J'habite à Bruxelles et je parle français et portugais.\nEm que cidade Emma mora?",
              "reference": "Bruxelles",
              "accepted": [
                "Bruxelles"
              ],
              "explanation": "J'habite à Bruxelles = moro em Bruxelas. J'habite à + cidade informa onde a pessoa mora.",
              "helpPt": "Procure o verbo que informa onde alguém mora.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "fr-a1-p01-cp-05",
              "kind": "SPEAK",
              "context": "Saída da aula",
              "locale": "fr-FR",
              "prompt": "Repita a frase em francês. Confira a transcrição antes de confirmar.\nMerci beaucoup. Au revoir et à demain.",
              "reference": "Merci beaucoup. Au revoir et à demain.",
              "speakText": "Merci beaucoup. Au revoir et à demain.",
              "accepted": [
                "Merci beaucoup. Au revoir et à demain.",
                "Merci beaucoup, au revoir et à demain.",
                "Merci beaucoup au revoir et à demain"
              ],
              "explanation": "Merci beaucoup agradece; au revoir e à demain encerram o encontro até o dia seguinte.",
              "helpPt": "Escreva a frase como aparece; maiúsculas e ponto final não contam. A pronúncia não é avaliada.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            }
          ]
        }
      ]
    }
  },
  "it": {
    "A1": {
      "id": "it-a1-p01",
      "title": "Primeiros contatos em italiano",
      "objective": "Cumprimentar, apresentar-se, perguntar nome e origem, dar informações pessoais simples e fazer pedidos corteses.",
      "description": "Cumprimentar, apresentar-se, perguntar nome e origem, dar informações pessoais simples e fazer pedidos corteses.\nBuongiorno cumprimenta de manhã e durante o dia; buonasera, do fim da tarde em diante; ciao é informal. Mi chiamo apresenta o nome. Tu é usado entre colegas e amigos; Lei, com quem você trata formalmente. Per favore e grazie tornam os pedidos corteses.\nUnidade piloto A1: não representa o nível A1 completo. Conteúdo original ainda sem revisão de um especialista no idioma.",
      "pilot": true,
      "provenance": {
        "id": "acclivitas-original-2026-11-11",
        "authorship": "Elaboração original assistida por IA para o projeto Acclivitas, em 11/11/2026.",
        "externalTextSources": [],
        "curricularReference": "QECR/CEFR, descritores do nível A1 (Conselho da Europa): objetivos parafraseados; não é fonte das frases.",
        "curricularReferenceUrl": "https://www.coe.int/en/web/common-european-framework-reference-languages/cefr-descriptors",
        "license": "Conteúdo original do projeto Acclivitas. Nenhuma licença aberta foi declarada; as condições de uso fora do projeto ficam a definir pelos responsáveis.",
        "editorialStatus": "piloto — revisão humana de idioma pendente"
      },
      "steps": [
        {
          "id": "it-a1-p01:0",
          "title": "Lição 1",
          "kind": "lesson",
          "objective": "Cumprimentar, despedir-se e dizer o próprio nome.",
          "items": [
            {
              "id": "it-a1-p01-l1-01",
              "kind": "CHOICE",
              "context": "Primeiro dia de aula",
              "locale": "it-IT",
              "prompt": "Leia a situação e escolha a resposta.\nCiao, Marco! Mi chiamo Giulia. E tu, come ti chiami?\nQual é o nome de quem fala?",
              "reference": "Giulia",
              "accepted": [
                "Giulia"
              ],
              "options": [
                "Marco",
                "Sara",
                "Giulia",
                "Luca"
              ],
              "correctIndex": 2,
              "explanation": "Mi chiamo Giulia = eu me chamo Giulia: o nome de quem fala vem depois de mi chiamo. Marco é a pessoa cumprimentada. Come ti chiami? pergunta o nome de forma informal.",
              "helpPt": "Procure o nome que aparece logo depois de mi chiamo.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "it-a1-p01-l1-02",
              "kind": "LISTEN",
              "context": "Fim do expediente",
              "locale": "it-IT",
              "prompt": "Situação: Fim do expediente. Ouça. O que a pessoa faz?",
              "reference": "Arrivederci, signora Rossi! A domani.",
              "speakText": "Arrivederci, signora Rossi! A domani.",
              "accepted": [
                "Despede-se até o dia seguinte."
              ],
              "options": [
                "Cumprimenta a senhora Rossi pela manhã.",
                "Despede-se até o dia seguinte.",
                "Pergunta o nome da senhora Rossi.",
                "Agradece à senhora Rossi."
              ],
              "correctIndex": 1,
              "explanation": "Arrivederci é uma despedida educada; a domani significa até amanhã. Por isso a pessoa se despede até o dia seguinte.",
              "helpPt": "Ouça a primeira e a última expressão e pense no momento em que elas são usadas.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "it-a1-p01-l1-03",
              "kind": "GAP",
              "context": "Na rua, à noite",
              "locale": "it-IT",
              "prompt": "Complete a conversa com uma expressão do banco. Banco: Grazie · Buonasera · Arrivederci · A domani\n____, signora. Sono Paolo, il nuovo vicino.",
              "reference": "Buonasera, signora. Sono Paolo, il nuovo vicino.",
              "accepted": [
                "Buonasera"
              ],
              "explanation": "Buonasera cumprimenta do fim da tarde em diante e combina com uma apresentação. Arrivederci e a domani são despedidas; grazie agradece.",
              "helpPt": "Paolo está começando a conversa, à noite. Qual expressão abre um encontro?",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "it-a1-p01-l1-04",
              "kind": "TEXT",
              "context": "Mensagem no grupo da turma",
              "locale": "it-IT",
              "prompt": "Copie do texto apenas a palavra que responde à pergunta.\nCiao a tutti! Sono Elena, del corso di italiano.\nQue palavra informal Elena usa para cumprimentar?",
              "reference": "Ciao",
              "accepted": [
                "Ciao"
              ],
              "explanation": "Ciao é informal e serve para cumprimentar e para se despedir de amigos e colegas. Sono Elena = sou a Elena.",
              "helpPt": "Releia o começo da mensagem; maiúsculas e ponto final não contam.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "it-a1-p01-l1-05",
              "kind": "SPEAK",
              "context": "Apresentação na aula",
              "locale": "it-IT",
              "prompt": "Repita a frase em italiano. Confira a transcrição antes de confirmar.\nBuongiorno, mi chiamo Luca.",
              "reference": "Buongiorno, mi chiamo Luca.",
              "speakText": "Buongiorno, mi chiamo Luca.",
              "accepted": [
                "Buongiorno, mi chiamo Luca.",
                "Buongiorno mi chiamo Luca"
              ],
              "explanation": "Buongiorno cumprimenta de manhã e durante o dia; mi chiamo + nome apresenta você. Em chiamo, ch soa como o c de casa.",
              "helpPt": "Escreva a frase como aparece; maiúsculas e ponto final não contam. A pronúncia não é avaliada.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            }
          ]
        },
        {
          "id": "it-a1-p01:1",
          "title": "Lição 2",
          "kind": "lesson",
          "objective": "Perguntar o nome e a origem de alguém e responder.",
          "items": [
            {
              "id": "it-a1-p01-l2-01",
              "kind": "CHOICE",
              "context": "Intercâmbio na universidade",
              "locale": "it-IT",
              "prompt": "Leia a situação e escolha a resposta.\nMi chiamo Ana. Vengo dal Brasile, da Recife.\nDe que país Ana vem?",
              "reference": "Do Brasil",
              "accepted": [
                "Do Brasil"
              ],
              "options": [
                "Da Itália",
                "Da França",
                "Do Brasil",
                "De Portugal"
              ],
              "correctIndex": 2,
              "explanation": "Vengo dal Brasile = venho do Brasil. Dal é a junção de da + il, usada antes de il Brasile. Da Recife informa a cidade.",
              "helpPt": "Procure o país que vem depois de vengo.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "it-a1-p01-l2-02",
              "kind": "LISTEN",
              "context": "Recepção de um curso",
              "locale": "it-IT",
              "prompt": "Situação: Recepção de um curso. Ouça. O que a recepcionista pergunta?",
              "reference": "Buongiorno, signore. Come si chiama?",
              "speakText": "Buongiorno, signore. Come si chiama?",
              "accepted": [
                "O nome da pessoa."
              ],
              "options": [
                "A idade da pessoa.",
                "De onde a pessoa vem.",
                "O nome da pessoa.",
                "Onde a pessoa mora."
              ],
              "correctIndex": 2,
              "explanation": "Come si chiama? pergunta o nome na forma de cortesia (Lei), usada com quem se trata formalmente. Entre colegas, a pergunta é come ti chiami?",
              "helpPt": "A pergunta usa o mesmo verbo de mi chiamo.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "it-a1-p01-l2-03",
              "kind": "GAP",
              "context": "Conversa entre colegas",
              "locale": "it-IT",
              "prompt": "Complete a conversa com uma expressão do banco. Banco: chiami · abiti · sei · parli\n— Di dove ____? — Sono di Torino.",
              "reference": "— Di dove sei? — Sono di Torino.",
              "accepted": [
                "sei"
              ],
              "explanation": "Di dove sei? pergunta a origem de modo informal. Sei é a forma de essere (ser) com tu; a resposta usa sono di + cidade.",
              "helpPt": "A resposta informa uma cidade de origem. Qual forma combina com tu e com di dove?",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "it-a1-p01-l2-04",
              "kind": "TEXT",
              "context": "Ficha de inscrição",
              "locale": "it-IT",
              "prompt": "Copie do texto apenas a palavra que responde à pergunta.\nMi chiamo Omar. Sono di Tunisi, in Tunisia.\nDe que cidade Omar é?",
              "reference": "Tunisi",
              "accepted": [
                "Tunisi"
              ],
              "explanation": "Sono di + cidade indica a origem: sono di Tunisi = sou de Túnis. In Tunisia informa o país.",
              "helpPt": "A cidade aparece depois de sono di; o país vem em seguida.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "it-a1-p01-l2-05",
              "kind": "SPEAK",
              "context": "Primeira conversa",
              "locale": "it-IT",
              "prompt": "Repita a frase em italiano. Confira a transcrição antes de confirmar.\nMi chiamo Marina e sono di Belo Horizonte.",
              "reference": "Mi chiamo Marina e sono di Belo Horizonte.",
              "speakText": "Mi chiamo Marina e sono di Belo Horizonte.",
              "accepted": [
                "Mi chiamo Marina e sono di Belo Horizonte."
              ],
              "explanation": "E liga duas informações: o nome e a cidade de origem. Sono di + cidade diz de onde você é.",
              "helpPt": "Escreva a frase como aparece; maiúsculas e ponto final não contam. A pronúncia não é avaliada.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            }
          ]
        },
        {
          "id": "it-a1-p01:2",
          "title": "Lição 3",
          "kind": "lesson",
          "objective": "Dar e localizar informações pessoais simples: cidade, idade e idiomas.",
          "items": [
            {
              "id": "it-a1-p01-l3-01",
              "kind": "CHOICE",
              "context": "Perfil em um aplicativo de intercâmbio",
              "locale": "it-IT",
              "prompt": "Leia a situação e escolha a resposta.\nAbito a Bologna. Ho ventidue anni. Parlo portoghese e inglese.\nQuantos anos a pessoa tem?",
              "reference": "22 anos",
              "accepted": [
                "22 anos"
              ],
              "options": [
                "22 anos",
                "20 anos",
                "12 anos",
                "32 anos"
              ],
              "correctIndex": 0,
              "explanation": "Ho ventidue anni = tenho 22 anos. Em italiano, a idade usa o verbo avere (ter): ho … anni.",
              "helpPt": "A idade aparece com ho e anni. Venti = 20; due = 2.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "it-a1-p01-l3-02",
              "kind": "LISTEN",
              "context": "Reunião on-line",
              "locale": "it-IT",
              "prompt": "Situação: Reunião on-line. Ouça. Em que cidade a pessoa mora?",
              "reference": "Abito a Firenze, ma lavoro a Roma.",
              "speakText": "Abito a Firenze, ma lavoro a Roma.",
              "accepted": [
                "Firenze"
              ],
              "options": [
                "Roma",
                "Bologna",
                "Firenze",
                "Napoli"
              ],
              "correctIndex": 2,
              "explanation": "Abito a indica onde a pessoa mora; lavoro a indica onde ela trabalha. Ma (mas) separa as duas informações.",
              "helpPt": "Duas cidades aparecem. Lembre qual verbo informa onde alguém mora.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "it-a1-p01-l3-03",
              "kind": "GAP",
              "context": "Conversa no intervalo",
              "locale": "it-IT",
              "prompt": "Complete a conversa com uma expressão do banco. Banco: Abito · Ho · Vengo · Parlo\n____ spagnolo e un po' di italiano.",
              "reference": "Parlo spagnolo e un po' di italiano.",
              "accepted": [
                "Parlo"
              ],
              "explanation": "Parlo + idioma diz que língua você fala: parlo spagnolo = falo espanhol. Em italiano, nomes de idiomas se escrevem com minúscula.",
              "helpPt": "A frase fala de idiomas. Qual verbo combina com eles?",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "it-a1-p01-l3-04",
              "kind": "TEXT",
              "context": "Cartão de identificação do curso",
              "locale": "it-IT",
              "prompt": "Copie do texto apenas a palavra que responde à pergunta.\nMi chiamo Tom. Ho trent'anni. Parlo inglese e tedesco.\nQue outro idioma Tom fala, além do inglês?",
              "reference": "tedesco",
              "accepted": [
                "tedesco"
              ],
              "explanation": "Parlo inglese e tedesco = falo inglês e alemão. E liga os dois idiomas.",
              "helpPt": "Procure os idiomas depois de parlo; inglese é o inglês.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "it-a1-p01-l3-05",
              "kind": "SPEAK",
              "context": "Apresentação pessoal",
              "locale": "it-IT",
              "prompt": "Repita a frase em italiano. Confira a transcrição antes de confirmar.\nAbito a Porto Alegre e parlo portoghese.",
              "reference": "Abito a Porto Alegre e parlo portoghese.",
              "speakText": "Abito a Porto Alegre e parlo portoghese.",
              "accepted": [
                "Abito a Porto Alegre e parlo portoghese."
              ],
              "explanation": "Abito a + cidade diz onde você mora; parlo + idioma diz que língua você fala.",
              "helpPt": "Escreva a frase como aparece; maiúsculas e ponto final não contam. A pronúncia não é avaliada.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            }
          ]
        },
        {
          "id": "it-a1-p01:3",
          "title": "Lição 4",
          "kind": "lesson",
          "objective": "Fazer pedidos simples e responder com cortesia.",
          "items": [
            {
              "id": "it-a1-p01-l4-01",
              "kind": "CHOICE",
              "context": "Na cafeteria",
              "locale": "it-IT",
              "prompt": "Leia a situação e escolha a resposta.\nBuongiorno. Un caffè, per favore.\nO que a pessoa faz?",
              "reference": "Pede um café com educação.",
              "accepted": [
                "Pede um café com educação."
              ],
              "options": [
                "Agradece por um café.",
                "Pede um café com educação.",
                "Recusa um café.",
                "Pergunta o preço do café."
              ],
              "correctIndex": 1,
              "explanation": "Per favore = por favor. Un caffè, per favore é um pedido curto e educado. Em italiano, caffè leva acento grave.",
              "helpPt": "Pense no sentido de per favore.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "it-a1-p01-l4-02",
              "kind": "LISTEN",
              "context": "Na padaria",
              "locale": "it-IT",
              "prompt": "Situação: Na padaria. Ouça. Como a segunda pessoa responde ao agradecimento?",
              "reference": "Grazie mille! — Prego.",
              "speakText": "Grazie mille! — Prego.",
              "accepted": [
                "Responde que não foi nada."
              ],
              "options": [
                "Pede desculpas.",
                "Responde que não foi nada.",
                "Despede-se.",
                "Cumprimenta a outra pessoa."
              ],
              "correctIndex": 1,
              "explanation": "Grazie mille = muito obrigado(a). Prego = de nada, resposta comum a um agradecimento.",
              "helpPt": "A primeira pessoa agradece. Ouça a resposta curta que vem depois.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "it-a1-p01-l4-03",
              "kind": "GAP",
              "context": "Na rua, procurando a estação",
              "locale": "it-IT",
              "prompt": "Complete a conversa com uma expressão do banco. Banco: Grazie · Prego · Scusi · Arrivederci\n____, dov'è la stazione, per favore?",
              "reference": "Scusi, dov'è la stazione, per favore?",
              "accepted": [
                "Scusi"
              ],
              "explanation": "Scusi chama a atenção de alguém com educação, na forma de cortesia, antes de uma pergunta. Dov'è la stazione? = onde fica a estação?",
              "helpPt": "A pessoa vai interromper alguém na rua para perguntar algo.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "it-a1-p01-l4-04",
              "kind": "TEXT",
              "context": "Pedido no restaurante",
              "locale": "it-IT",
              "prompt": "Copie do texto apenas as palavras que dizem o que é pedido.\nBuonasera. Vorrei un'acqua minerale, per favore.\nO que a cliente pede?",
              "reference": "un'acqua minerale",
              "accepted": [
                "un'acqua minerale",
                "acqua minerale"
              ],
              "explanation": "Vorrei = eu gostaria; é uma forma educada de pedir. Un'acqua minerale = uma água mineral; un' aparece antes de palavra feminina que começa por vogal.",
              "helpPt": "O pedido vem depois de vorrei. Copie com o apóstrofo.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "it-a1-p01-l4-05",
              "kind": "SPEAK",
              "context": "Na bilheteria",
              "locale": "it-IT",
              "prompt": "Repita a frase em italiano. Confira a transcrição antes de confirmar.\nVorrei un biglietto, per favore.",
              "reference": "Vorrei un biglietto, per favore.",
              "speakText": "Vorrei un biglietto, per favore.",
              "accepted": [
                "Vorrei un biglietto, per favore.",
                "Vorrei un biglietto per favore"
              ],
              "explanation": "Vorrei + o que você quer + per favore forma um pedido educado. Un biglietto = um bilhete ou ingresso.",
              "helpPt": "Escreva a frase como aparece; maiúsculas e ponto final não contam. A pronúncia não é avaliada.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            }
          ]
        },
        {
          "id": "it-a1-p01:4",
          "title": "Checkpoint",
          "kind": "checkpoint",
          "objective": "Retomar o que foi ensinado nas quatro lições.",
          "items": [
            {
              "id": "it-a1-p01-cp-01",
              "kind": "CHOICE",
              "context": "Novo colega de curso",
              "locale": "it-IT",
              "prompt": "Leia a situação e escolha a resposta.\nCiao! Sono Nico. Sono di Verona e abito a Padova.\nOnde Nico mora?",
              "reference": "Em Padova",
              "accepted": [
                "Em Padova"
              ],
              "options": [
                "Em Verona",
                "Em Bologna",
                "Em Padova",
                "Em Roma"
              ],
              "correctIndex": 2,
              "explanation": "Sono di Verona indica a origem; abito a Padova indica onde Nico mora agora.",
              "helpPt": "Lembre a diferença entre sono di e abito a.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "it-a1-p01-cp-02",
              "kind": "LISTEN",
              "context": "Café, à noite",
              "locale": "it-IT",
              "prompt": "Situação: Café, à noite. Ouça. O que a pessoa pede?",
              "reference": "Buonasera. Un'acqua minerale e un caffè, per favore.",
              "speakText": "Buonasera. Un'acqua minerale e un caffè, per favore.",
              "accepted": [
                "Uma água mineral e um café."
              ],
              "options": [
                "Só um café.",
                "Um café e um bilhete.",
                "Uma água mineral e um café.",
                "Só uma água mineral."
              ],
              "correctIndex": 2,
              "explanation": "E liga os dois pedidos: un'acqua minerale e un caffè. Per favore mantém o pedido educado.",
              "helpPt": "Ouça tudo o que vem antes de per favore.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "it-a1-p01-cp-03",
              "kind": "GAP",
              "context": "Festa da turma",
              "locale": "it-IT",
              "prompt": "Complete a conversa com uma expressão do banco. Banco: sei · parli · chiami · abiti\n— Come ti ____? — Mi chiamo Chiara.",
              "reference": "— Come ti chiami? — Mi chiamo Chiara.",
              "accepted": [
                "chiami"
              ],
              "explanation": "Come ti chiami? pergunta o nome de modo informal. A resposta usa mi chiamo + nome.",
              "helpPt": "Observe a resposta: ela informa um nome.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "it-a1-p01-cp-04",
              "kind": "TEXT",
              "context": "Ficha do curso",
              "locale": "it-IT",
              "prompt": "Copie do texto apenas a palavra que responde à pergunta.\nMi chiamo Emma. Ho vent'anni. Abito a Genova e parlo italiano e portoghese.\nEm que cidade Emma mora?",
              "reference": "Genova",
              "accepted": [
                "Genova"
              ],
              "explanation": "Abito a Genova = moro em Gênova. Abito a + cidade informa onde a pessoa mora.",
              "helpPt": "Procure o verbo que informa onde alguém mora.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            },
            {
              "id": "it-a1-p01-cp-05",
              "kind": "SPEAK",
              "context": "Saída da aula",
              "locale": "it-IT",
              "prompt": "Repita a frase em italiano. Confira a transcrição antes de confirmar.\nGrazie mille. Arrivederci e a domani.",
              "reference": "Grazie mille. Arrivederci e a domani.",
              "speakText": "Grazie mille. Arrivederci e a domani.",
              "accepted": [
                "Grazie mille. Arrivederci e a domani.",
                "Grazie mille, arrivederci e a domani.",
                "Grazie mille arrivederci e a domani"
              ],
              "explanation": "Grazie mille agradece; arrivederci e a domani encerram o encontro até o dia seguinte.",
              "helpPt": "Escreva a frase como aparece; maiúsculas e ponto final não contam. A pronúncia não é avaliada.",
              "editorialStatus": "piloto — revisão humana de idioma pendente",
              "provenance": "acclivitas-original-2026-11-11"
            }
          ]
        }
      ]
    }
  }
};
