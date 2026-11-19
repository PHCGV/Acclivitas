// Gerado por tools/build-preview-course.cjs. Fontes: assets/course/{english,spanish}_a1_b2.json (somente leitura) e design/acclivitas/content/pilot-a1-fr-it.js.
// EN/ES: uma unidade por nivel. FR/IT: uma unidade piloto A1. Quatro licoes e um checkpoint cada; nao representa os cursos completos.
window.coursePreviewUnits = {
  "en": {
    "A1": {
      "id": "en-a1-01",
      "title": "Iniciar contatos e me apresentar",
      "objective": "Cumprimentar e apresentar nome e papel em contatos simples.",
      "steps": [
        {
          "id": "en-a1-01:0",
          "title": "Lição 1",
          "kind": "lesson",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Convivência e vida pessoal",
              "locale": "en-US",
              "explanation": "I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.\nObjetivo: Cumprimentar e apresentar nome e papel em contatos simples.",
              "helpPt": "Qual é o nome de quem fala? Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Leia a situação e escolha a resposta.\nHello. My name is Maya. Nice to meet you.\nQual é o nome de quem fala?",
              "reference": "Maya",
              "accepted": [
                "Maya"
              ],
              "options": [
                "Leo",
                "Priya",
                "Mina",
                "Maya"
              ],
              "correctIndex": 3
            },
            {
              "kind": "LISTEN",
              "context": "Estudo e cultura",
              "locale": "en-GB",
              "explanation": "I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.\nObjetivo: Cumprimentar e apresentar nome e papel em contatos simples.",
              "helpPt": "Quem é seu colega de turma? Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Situação: Estudo e cultura. Ouça. Quem é seu colega de turma?",
              "reference": "Hi, I am Leo, your classmate.",
              "speakText": "Hi, I am Leo, your classmate.",
              "accepted": [
                "Leo"
              ],
              "options": [
                "Leo",
                "Priya",
                "Mina",
                "Maya"
              ],
              "correctIndex": 0
            },
            {
              "kind": "GAP",
              "context": "Trabalho e colaboração",
              "locale": "en-IN",
              "explanation": "I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.\nObjetivo: Cumprimentar e apresentar nome e papel em contatos simples.",
              "helpPt": "Esta é uma prática guiada de forma e sentido. Use exatamente a expressão indicada no banco; depois releia a frase completa. I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.",
              "prompt": "Complete a lacuna com a expressão 'I'm' do banco. Observe como ela funciona na frase. Banco: is · am · I'm · guide · neighbour\nGood morning. ____ Priya, the new assistant.",
              "reference": "Good morning. I'm Priya, the new assistant.",
              "accepted": [
                "I'm"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Viagem e serviços",
              "locale": "en-AU",
              "explanation": "I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.\nObjetivo: Cumprimentar e apresentar nome e papel em contatos simples.",
              "helpPt": "Qual é o papel de Sam? Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Copie somente as palavras exatas do texto em inglês que respondem à pergunta.\nHello, my name is Sam. I am your guide.\nQual é o papel de Sam?",
              "reference": "guide",
              "accepted": [
                "guide"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Convivência e vida pessoal",
              "locale": "en-US",
              "explanation": "I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.\nObjetivo: Cumprimentar e apresentar nome e papel em contatos simples.",
              "helpPt": "Repita a frase mostrada em inglês. A transcrição é uma ajuda de prática; ela não mede fluência ou pronúncia. I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.",
              "prompt": "Repita a frase em inglês. Confira a transcrição antes de confirmar.\nHello. My name is Maya. Nice to meet you.",
              "reference": "Hello. My name is Maya. Nice to meet you.",
              "speakText": "Hello. My name is Maya. Nice to meet you.",
              "accepted": [
                "Hello. My name is Maya. Nice to meet you."
              ]
            }
          ]
        },
        {
          "id": "en-a1-01:1",
          "title": "Lição 2",
          "kind": "lesson",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Estudo e cultura",
              "locale": "en-GB",
              "explanation": "I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.\nObjetivo: Cumprimentar e apresentar nome e papel em contatos simples.",
              "helpPt": "Quem é seu colega de turma? Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Leia a situação e escolha a resposta.\nHi, I am Leo, your classmate.\nQuem é seu colega de turma?",
              "reference": "Leo",
              "accepted": [
                "Leo"
              ],
              "options": [
                "Priya",
                "Leo",
                "Mina",
                "Maya"
              ],
              "correctIndex": 1
            },
            {
              "kind": "LISTEN",
              "context": "Trabalho e colaboração",
              "locale": "en-IN",
              "explanation": "I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.\nObjetivo: Cumprimentar e apresentar nome e papel em contatos simples.",
              "helpPt": "Quem é a nova assistente? Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Situação: Trabalho e colaboração. Ouça. Quem é a nova assistente?",
              "reference": "Good morning. I'm Priya, the new assistant.",
              "speakText": "Good morning. I'm Priya, the new assistant.",
              "accepted": [
                "Priya"
              ],
              "options": [
                "Leo",
                "Mina",
                "Priya",
                "Maya"
              ],
              "correctIndex": 2
            },
            {
              "kind": "GAP",
              "context": "Viagem e serviços",
              "locale": "en-AU",
              "explanation": "I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.\nObjetivo: Cumprimentar e apresentar nome e papel em contatos simples.",
              "helpPt": "Esta é uma prática guiada de forma e sentido. Use exatamente a expressão indicada no banco; depois releia a frase completa. I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.",
              "prompt": "Complete a lacuna com a expressão 'guide' do banco. Observe como ela funciona na frase. Banco: is · am · I'm · guide · neighbour\nHello, my name is Sam. I am your ____.",
              "reference": "Hello, my name is Sam. I am your guide.",
              "accepted": [
                "guide"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Convivência e vida pessoal",
              "locale": "en-US",
              "explanation": "I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.\nObjetivo: Cumprimentar e apresentar nome e papel em contatos simples.",
              "helpPt": "Qual é o nome de quem fala? Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Copie somente as palavras exatas do texto em inglês que respondem à pergunta.\nHello. My name is Maya. Nice to meet you.\nQual é o nome de quem fala?",
              "reference": "Maya",
              "accepted": [
                "Maya"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Estudo e cultura",
              "locale": "en-GB",
              "explanation": "I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.\nObjetivo: Cumprimentar e apresentar nome e papel em contatos simples.",
              "helpPt": "Repita a frase mostrada em inglês. A transcrição é uma ajuda de prática; ela não mede fluência ou pronúncia. I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.",
              "prompt": "Repita a frase em inglês. Confira a transcrição antes de confirmar.\nHi, I am Leo, your classmate.",
              "reference": "Hi, I am Leo, your classmate.",
              "speakText": "Hi, I am Leo, your classmate.",
              "accepted": [
                "Hi, I am Leo, your classmate."
              ]
            }
          ]
        },
        {
          "id": "en-a1-01:2",
          "title": "Lição 3",
          "kind": "lesson",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Trabalho e colaboração",
              "locale": "en-IN",
              "explanation": "I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.\nObjetivo: Cumprimentar e apresentar nome e papel em contatos simples.",
              "helpPt": "Quem é a nova assistente? Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Leia a situação e escolha a resposta.\nGood morning. I'm Priya, the new assistant.\nQuem é a nova assistente?",
              "reference": "Priya",
              "accepted": [
                "Priya"
              ],
              "options": [
                "Leo",
                "Priya",
                "Mina",
                "Maya"
              ],
              "correctIndex": 1
            },
            {
              "kind": "LISTEN",
              "context": "Viagem e serviços",
              "locale": "en-AU",
              "explanation": "I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.\nObjetivo: Cumprimentar e apresentar nome e papel em contatos simples.",
              "helpPt": "Qual é o papel de Sam? Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Situação: Viagem e serviços. Ouça. Qual é o papel de Sam?",
              "reference": "Hello, my name is Sam. I am your guide.",
              "speakText": "Hello, my name is Sam. I am your guide.",
              "accepted": [
                "guide"
              ],
              "options": [
                "neighbour",
                "teacher",
                "assistant",
                "guide"
              ],
              "correctIndex": 3
            },
            {
              "kind": "GAP",
              "context": "Convivência e vida pessoal",
              "locale": "en-US",
              "explanation": "I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.\nObjetivo: Cumprimentar e apresentar nome e papel em contatos simples.",
              "helpPt": "Esta é uma prática guiada de forma e sentido. Use exatamente a expressão indicada no banco; depois releia a frase completa. I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.",
              "prompt": "Complete a lacuna com a expressão 'is' do banco. Observe como ela funciona na frase. Banco: is · am · I'm · guide · neighbour\nHello. My name ____ Maya. Nice to meet you.",
              "reference": "Hello. My name is Maya. Nice to meet you.",
              "accepted": [
                "is"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Estudo e cultura",
              "locale": "en-GB",
              "explanation": "I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.\nObjetivo: Cumprimentar e apresentar nome e papel em contatos simples.",
              "helpPt": "Quem é seu colega de turma? Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Copie somente as palavras exatas do texto em inglês que respondem à pergunta.\nHi, I am Leo, your classmate.\nQuem é seu colega de turma?",
              "reference": "Leo",
              "accepted": [
                "Leo"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Trabalho e colaboração",
              "locale": "en-IN",
              "explanation": "I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.\nObjetivo: Cumprimentar e apresentar nome e papel em contatos simples.",
              "helpPt": "Repita a frase mostrada em inglês. A transcrição é uma ajuda de prática; ela não mede fluência ou pronúncia. I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.",
              "prompt": "Repita a frase em inglês. Confira a transcrição antes de confirmar.\nGood morning. I'm Priya, the new assistant.",
              "reference": "Good morning. I'm Priya, the new assistant.",
              "speakText": "Good morning. I'm Priya, the new assistant.",
              "accepted": [
                "Good morning. I'm Priya, the new assistant."
              ]
            }
          ]
        },
        {
          "id": "en-a1-01:3",
          "title": "Lição 4",
          "kind": "lesson",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Viagem e serviços",
              "locale": "en-AU",
              "explanation": "I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.\nObjetivo: Cumprimentar e apresentar nome e papel em contatos simples.",
              "helpPt": "Qual é o papel de Sam? Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Leia a situação e escolha a resposta.\nHello, my name is Sam. I am your guide.\nQual é o papel de Sam?",
              "reference": "guide",
              "accepted": [
                "guide"
              ],
              "options": [
                "guide",
                "neighbour",
                "teacher",
                "assistant"
              ],
              "correctIndex": 0
            },
            {
              "kind": "LISTEN",
              "context": "Convivência e vida pessoal",
              "locale": "en-US",
              "explanation": "I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.\nObjetivo: Cumprimentar e apresentar nome e papel em contatos simples.",
              "helpPt": "Qual é o nome de quem fala? Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Situação: Convivência e vida pessoal. Ouça. Qual é o nome de quem fala?",
              "reference": "Hello. My name is Maya. Nice to meet you.",
              "speakText": "Hello. My name is Maya. Nice to meet you.",
              "accepted": [
                "Maya"
              ],
              "options": [
                "Leo",
                "Priya",
                "Maya",
                "Mina"
              ],
              "correctIndex": 2
            },
            {
              "kind": "GAP",
              "context": "Estudo e cultura",
              "locale": "en-GB",
              "explanation": "I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.\nObjetivo: Cumprimentar e apresentar nome e papel em contatos simples.",
              "helpPt": "Esta é uma prática guiada de forma e sentido. Use exatamente a expressão indicada no banco; depois releia a frase completa. I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.",
              "prompt": "Complete a lacuna com a expressão 'am' do banco. Observe como ela funciona na frase. Banco: is · am · I'm · guide · neighbour\nHi, I ____ Leo, your classmate.",
              "reference": "Hi, I am Leo, your classmate.",
              "accepted": [
                "am"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Trabalho e colaboração",
              "locale": "en-IN",
              "explanation": "I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.\nObjetivo: Cumprimentar e apresentar nome e papel em contatos simples.",
              "helpPt": "Quem é a nova assistente? Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Copie somente as palavras exatas do texto em inglês que respondem à pergunta.\nGood morning. I'm Priya, the new assistant.\nQuem é a nova assistente?",
              "reference": "Priya",
              "accepted": [
                "Priya"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Viagem e serviços",
              "locale": "en-AU",
              "explanation": "I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.\nObjetivo: Cumprimentar e apresentar nome e papel em contatos simples.",
              "helpPt": "Repita a frase mostrada em inglês. A transcrição é uma ajuda de prática; ela não mede fluência ou pronúncia. I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.",
              "prompt": "Repita a frase em inglês. Confira a transcrição antes de confirmar.\nHello, my name is Sam. I am your guide.",
              "reference": "Hello, my name is Sam. I am your guide.",
              "speakText": "Hello, my name is Sam. I am your guide.",
              "accepted": [
                "Hello, my name is Sam. I am your guide."
              ]
            }
          ]
        },
        {
          "id": "en-a1-01:4",
          "title": "Checkpoint",
          "kind": "checkpoint",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Comunidade e lazer",
              "locale": "en-CA",
              "explanation": "I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.\nObjetivo: Cumprimentar e apresentar nome e papel em contatos simples.",
              "helpPt": "Qual é a relação de Alex com você? Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Leia a situação e escolha a resposta.\nHi, I'm Alex, your neighbour.\nQual é a relação de Alex com você?",
              "reference": "neighbour",
              "accepted": [
                "neighbour"
              ],
              "options": [
                "guide",
                "neighbour",
                "teacher",
                "assistant"
              ],
              "correctIndex": 1
            },
            {
              "kind": "LISTEN",
              "context": "Comunidade e lazer",
              "locale": "en-CA",
              "explanation": "I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.\nObjetivo: Cumprimentar e apresentar nome e papel em contatos simples.",
              "helpPt": "Qual é a relação de Alex com você? Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Situação: Comunidade e lazer. Ouça. Qual é a relação de Alex com você?",
              "reference": "Hi, I'm Alex, your neighbour.",
              "speakText": "Hi, I'm Alex, your neighbour.",
              "accepted": [
                "neighbour"
              ],
              "options": [
                "guide",
                "neighbour",
                "teacher",
                "assistant"
              ],
              "correctIndex": 1
            },
            {
              "kind": "GAP",
              "context": "Comunidade e lazer",
              "locale": "en-CA",
              "explanation": "I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.\nObjetivo: Cumprimentar e apresentar nome e papel em contatos simples.",
              "helpPt": "Esta é uma prática guiada de forma e sentido. Use exatamente a expressão indicada no banco; depois releia a frase completa. I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.",
              "prompt": "Complete a lacuna com a expressão 'neighbour' do banco. Observe como ela funciona na frase. Banco: is · am · I'm · guide · neighbour\nHi, I'm Alex, your ____.",
              "reference": "Hi, I'm Alex, your neighbour.",
              "accepted": [
                "neighbour"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Comunidade e lazer",
              "locale": "en-CA",
              "explanation": "I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.\nObjetivo: Cumprimentar e apresentar nome e papel em contatos simples.",
              "helpPt": "Qual é a relação de Alex com você? Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Copie somente as palavras exatas do texto em inglês que respondem à pergunta.\nHi, I'm Alex, your neighbour.\nQual é a relação de Alex com você?",
              "reference": "neighbour",
              "accepted": [
                "neighbour"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Comunidade e lazer",
              "locale": "en-CA",
              "explanation": "I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.\nObjetivo: Cumprimentar e apresentar nome e papel em contatos simples.",
              "helpPt": "Repita a frase mostrada em inglês. A transcrição é uma ajuda de prática; ela não mede fluência ou pronúncia. I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.",
              "prompt": "Repita a frase em inglês. Confira a transcrição antes de confirmar.\nHi, I'm Alex, your neighbour.",
              "reference": "Hi, I'm Alex, your neighbour.",
              "speakText": "Hi, I'm Alex, your neighbour.",
              "accepted": [
                "Hi, I'm Alex, your neighbour."
              ]
            }
          ]
        }
      ]
    },
    "A2": {
      "id": "en-a2-01",
      "title": "Contar algo que aconteceu",
      "objective": "Relatar uma experiência recente curta e identificar ações no passado.",
      "steps": [
        {
          "id": "en-a2-01:0",
          "title": "Lição 1",
          "kind": "lesson",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Convivência e vida pessoal",
              "locale": "en-US",
              "explanation": "O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.\nObjetivo: Relatar uma experiência recente curta e identificar ações no passado.",
              "helpPt": "Quem a pessoa visitou? Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Leia a situação e escolha a resposta.\nI visited my cousin last weekend. We cooked lunch together.\nQuem a pessoa visitou?",
              "reference": "my cousin",
              "accepted": [
                "my cousin"
              ],
              "options": [
                "a volunteer",
                "my cousin",
                "Mina",
                "a former pupil"
              ],
              "correctIndex": 1
            },
            {
              "kind": "LISTEN",
              "context": "Estudo e cultura",
              "locale": "en-GB",
              "explanation": "O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.\nObjetivo: Relatar uma experiência recente curta e identificar ações no passado.",
              "helpPt": "Aonde a turma foi? Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Situação: Estudo e cultura. Ouça. Aonde a turma foi?",
              "reference": "Our class went to the science museum yesterday. We saw a new exhibition.",
              "speakText": "Our class went to the science museum yesterday. We saw a new exhibition.",
              "accepted": [
                "the science museum"
              ],
              "options": [
                "the science museum",
                "Recife",
                "cinema",
                "garden"
              ],
              "correctIndex": 0
            },
            {
              "kind": "GAP",
              "context": "Trabalho e colaboração",
              "locale": "en-IN",
              "explanation": "O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.\nObjetivo: Relatar uma experiência recente curta e identificar ações no passado.",
              "helpPt": "Esta é uma prática guiada de forma e sentido. Use exatamente a expressão indicada no banco; depois releia a frase completa. O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.",
              "prompt": "Complete a lacuna com a expressão 'finished' do banco. Observe como ela funciona na frase. Banco: visited · went · finished · bought · watched\nI ____ the report on Tuesday. My manager read it on Wednesday.",
              "reference": "I finished the report on Tuesday. My manager read it on Wednesday.",
              "accepted": [
                "finished"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Viagem e serviços",
              "locale": "en-AU",
              "explanation": "O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.\nObjetivo: Relatar uma experiência recente curta e identificar ações no passado.",
              "helpPt": "O que eles compraram? Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Copie somente as palavras exatas do texto em inglês que respondem à pergunta.\nWe bought our tickets at the station before breakfast.\nO que eles compraram?",
              "reference": "our tickets",
              "accepted": [
                "our tickets"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Convivência e vida pessoal",
              "locale": "en-US",
              "explanation": "O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.\nObjetivo: Relatar uma experiência recente curta e identificar ações no passado.",
              "helpPt": "Repita a frase mostrada em inglês. A transcrição é uma ajuda de prática; ela não mede fluência ou pronúncia. O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.",
              "prompt": "Repita a frase em inglês. Confira a transcrição antes de confirmar.\nI visited my cousin last weekend. We cooked lunch together.",
              "reference": "I visited my cousin last weekend. We cooked lunch together.",
              "speakText": "I visited my cousin last weekend. We cooked lunch together.",
              "accepted": [
                "I visited my cousin last weekend. We cooked lunch together."
              ]
            }
          ]
        },
        {
          "id": "en-a2-01:1",
          "title": "Lição 2",
          "kind": "lesson",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Estudo e cultura",
              "locale": "en-GB",
              "explanation": "O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.\nObjetivo: Relatar uma experiência recente curta e identificar ações no passado.",
              "helpPt": "Aonde a turma foi? Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Leia a situação e escolha a resposta.\nOur class went to the science museum yesterday. We saw a new exhibition.\nAonde a turma foi?",
              "reference": "the science museum",
              "accepted": [
                "the science museum"
              ],
              "options": [
                "Recife",
                "cinema",
                "the science museum",
                "garden"
              ],
              "correctIndex": 2
            },
            {
              "kind": "LISTEN",
              "context": "Trabalho e colaboração",
              "locale": "en-IN",
              "explanation": "O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.\nObjetivo: Relatar uma experiência recente curta e identificar ações no passado.",
              "helpPt": "O que a pessoa terminou? Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Situação: Trabalho e colaboração. Ouça. O que a pessoa terminou?",
              "reference": "I finished the report on Tuesday. My manager read it on Wednesday.",
              "speakText": "I finished the report on Tuesday. My manager read it on Wednesday.",
              "accepted": [
                "the report"
              ],
              "options": [
                "a comedy",
                "our tickets",
                "guided tours",
                "the report"
              ],
              "correctIndex": 3
            },
            {
              "kind": "GAP",
              "context": "Viagem e serviços",
              "locale": "en-AU",
              "explanation": "O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.\nObjetivo: Relatar uma experiência recente curta e identificar ações no passado.",
              "helpPt": "Esta é uma prática guiada de forma e sentido. Use exatamente a expressão indicada no banco; depois releia a frase completa. O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.",
              "prompt": "Complete a lacuna com a expressão 'bought' do banco. Observe como ela funciona na frase. Banco: visited · went · finished · bought · watched\nWe ____ our tickets at the station before breakfast.",
              "reference": "We bought our tickets at the station before breakfast.",
              "accepted": [
                "bought"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Convivência e vida pessoal",
              "locale": "en-US",
              "explanation": "O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.\nObjetivo: Relatar uma experiência recente curta e identificar ações no passado.",
              "helpPt": "Quem a pessoa visitou? Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Copie somente as palavras exatas do texto em inglês que respondem à pergunta.\nI visited my cousin last weekend. We cooked lunch together.\nQuem a pessoa visitou?",
              "reference": "my cousin",
              "accepted": [
                "my cousin"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Estudo e cultura",
              "locale": "en-GB",
              "explanation": "O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.\nObjetivo: Relatar uma experiência recente curta e identificar ações no passado.",
              "helpPt": "Repita a frase mostrada em inglês. A transcrição é uma ajuda de prática; ela não mede fluência ou pronúncia. O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.",
              "prompt": "Repita a frase em inglês. Confira a transcrição antes de confirmar.\nOur class went to the science museum yesterday. We saw a new exhibition.",
              "reference": "Our class went to the science museum yesterday. We saw a new exhibition.",
              "speakText": "Our class went to the science museum yesterday. We saw a new exhibition.",
              "accepted": [
                "Our class went to the science museum yesterday. We saw a new exhibition."
              ]
            }
          ]
        },
        {
          "id": "en-a2-01:2",
          "title": "Lição 3",
          "kind": "lesson",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Trabalho e colaboração",
              "locale": "en-IN",
              "explanation": "O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.\nObjetivo: Relatar uma experiência recente curta e identificar ações no passado.",
              "helpPt": "O que a pessoa terminou? Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Leia a situação e escolha a resposta.\nI finished the report on Tuesday. My manager read it on Wednesday.\nO que a pessoa terminou?",
              "reference": "the report",
              "accepted": [
                "the report"
              ],
              "options": [
                "a comedy",
                "our tickets",
                "the report",
                "guided tours"
              ],
              "correctIndex": 2
            },
            {
              "kind": "LISTEN",
              "context": "Viagem e serviços",
              "locale": "en-AU",
              "explanation": "O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.\nObjetivo: Relatar uma experiência recente curta e identificar ações no passado.",
              "helpPt": "O que eles compraram? Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Situação: Viagem e serviços. Ouça. O que eles compraram?",
              "reference": "We bought our tickets at the station before breakfast.",
              "speakText": "We bought our tickets at the station before breakfast.",
              "accepted": [
                "our tickets"
              ],
              "options": [
                "a comedy",
                "the report",
                "our tickets",
                "Thursday"
              ],
              "correctIndex": 2
            },
            {
              "kind": "GAP",
              "context": "Convivência e vida pessoal",
              "locale": "en-US",
              "explanation": "O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.\nObjetivo: Relatar uma experiência recente curta e identificar ações no passado.",
              "helpPt": "Esta é uma prática guiada de forma e sentido. Use exatamente a expressão indicada no banco; depois releia a frase completa. O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.",
              "prompt": "Complete a lacuna com a expressão 'visited' do banco. Observe como ela funciona na frase. Banco: visited · went · finished · bought · watched\nI ____ my cousin last weekend. We cooked lunch together.",
              "reference": "I visited my cousin last weekend. We cooked lunch together.",
              "accepted": [
                "visited"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Estudo e cultura",
              "locale": "en-GB",
              "explanation": "O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.\nObjetivo: Relatar uma experiência recente curta e identificar ações no passado.",
              "helpPt": "Aonde a turma foi? Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Copie somente as palavras exatas do texto em inglês que respondem à pergunta.\nOur class went to the science museum yesterday. We saw a new exhibition.\nAonde a turma foi?",
              "reference": "the science museum",
              "accepted": [
                "the science museum"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Trabalho e colaboração",
              "locale": "en-IN",
              "explanation": "O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.\nObjetivo: Relatar uma experiência recente curta e identificar ações no passado.",
              "helpPt": "Repita a frase mostrada em inglês. A transcrição é uma ajuda de prática; ela não mede fluência ou pronúncia. O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.",
              "prompt": "Repita a frase em inglês. Confira a transcrição antes de confirmar.\nI finished the report on Tuesday. My manager read it on Wednesday.",
              "reference": "I finished the report on Tuesday. My manager read it on Wednesday.",
              "speakText": "I finished the report on Tuesday. My manager read it on Wednesday.",
              "accepted": [
                "I finished the report on Tuesday. My manager read it on Wednesday."
              ]
            }
          ]
        },
        {
          "id": "en-a2-01:3",
          "title": "Lição 4",
          "kind": "lesson",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Viagem e serviços",
              "locale": "en-AU",
              "explanation": "O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.\nObjetivo: Relatar uma experiência recente curta e identificar ações no passado.",
              "helpPt": "O que eles compraram? Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Leia a situação e escolha a resposta.\nWe bought our tickets at the station before breakfast.\nO que eles compraram?",
              "reference": "our tickets",
              "accepted": [
                "our tickets"
              ],
              "options": [
                "a comedy",
                "the report",
                "Thursday",
                "our tickets"
              ],
              "correctIndex": 3
            },
            {
              "kind": "LISTEN",
              "context": "Convivência e vida pessoal",
              "locale": "en-US",
              "explanation": "O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.\nObjetivo: Relatar uma experiência recente curta e identificar ações no passado.",
              "helpPt": "Quem a pessoa visitou? Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Situação: Convivência e vida pessoal. Ouça. Quem a pessoa visitou?",
              "reference": "I visited my cousin last weekend. We cooked lunch together.",
              "speakText": "I visited my cousin last weekend. We cooked lunch together.",
              "accepted": [
                "my cousin"
              ],
              "options": [
                "a volunteer",
                "my cousin",
                "Mina",
                "a former pupil"
              ],
              "correctIndex": 1
            },
            {
              "kind": "GAP",
              "context": "Estudo e cultura",
              "locale": "en-GB",
              "explanation": "O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.\nObjetivo: Relatar uma experiência recente curta e identificar ações no passado.",
              "helpPt": "Esta é uma prática guiada de forma e sentido. Use exatamente a expressão indicada no banco; depois releia a frase completa. O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.",
              "prompt": "Complete a lacuna com a expressão 'went' do banco. Observe como ela funciona na frase. Banco: visited · went · finished · bought · watched\nOur class ____ to the science museum yesterday. We saw a new exhibition.",
              "reference": "Our class went to the science museum yesterday. We saw a new exhibition.",
              "accepted": [
                "went"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Trabalho e colaboração",
              "locale": "en-IN",
              "explanation": "O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.\nObjetivo: Relatar uma experiência recente curta e identificar ações no passado.",
              "helpPt": "O que a pessoa terminou? Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Copie somente as palavras exatas do texto em inglês que respondem à pergunta.\nI finished the report on Tuesday. My manager read it on Wednesday.\nO que a pessoa terminou?",
              "reference": "the report",
              "accepted": [
                "the report"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Viagem e serviços",
              "locale": "en-AU",
              "explanation": "O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.\nObjetivo: Relatar uma experiência recente curta e identificar ações no passado.",
              "helpPt": "Repita a frase mostrada em inglês. A transcrição é uma ajuda de prática; ela não mede fluência ou pronúncia. O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.",
              "prompt": "Repita a frase em inglês. Confira a transcrição antes de confirmar.\nWe bought our tickets at the station before breakfast.",
              "reference": "We bought our tickets at the station before breakfast.",
              "speakText": "We bought our tickets at the station before breakfast.",
              "accepted": [
                "We bought our tickets at the station before breakfast."
              ]
            }
          ]
        },
        {
          "id": "en-a2-01:4",
          "title": "Checkpoint",
          "kind": "checkpoint",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Comunidade e lazer",
              "locale": "en-CA",
              "explanation": "O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.\nObjetivo: Relatar uma experiência recente curta e identificar ações no passado.",
              "helpPt": "O que a pessoa assistiu? Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Leia a situação e escolha a resposta.\nI watched a comedy with my neighbours on Friday.\nO que a pessoa assistiu?",
              "reference": "a comedy",
              "accepted": [
                "a comedy"
              ],
              "options": [
                "a comedy",
                "the report",
                "our tickets",
                "show"
              ],
              "correctIndex": 0
            },
            {
              "kind": "LISTEN",
              "context": "Comunidade e lazer",
              "locale": "en-CA",
              "explanation": "O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.\nObjetivo: Relatar uma experiência recente curta e identificar ações no passado.",
              "helpPt": "O que a pessoa assistiu? Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Situação: Comunidade e lazer. Ouça. O que a pessoa assistiu?",
              "reference": "I watched a comedy with my neighbours on Friday.",
              "speakText": "I watched a comedy with my neighbours on Friday.",
              "accepted": [
                "a comedy"
              ],
              "options": [
                "a comedy",
                "the report",
                "our tickets",
                "show"
              ],
              "correctIndex": 0
            },
            {
              "kind": "GAP",
              "context": "Comunidade e lazer",
              "locale": "en-CA",
              "explanation": "O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.\nObjetivo: Relatar uma experiência recente curta e identificar ações no passado.",
              "helpPt": "Esta é uma prática guiada de forma e sentido. Use exatamente a expressão indicada no banco; depois releia a frase completa. O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.",
              "prompt": "Complete a lacuna com a expressão 'watched' do banco. Observe como ela funciona na frase. Banco: visited · went · finished · bought · watched\nI ____ a comedy with my neighbours on Friday.",
              "reference": "I watched a comedy with my neighbours on Friday.",
              "accepted": [
                "watched"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Comunidade e lazer",
              "locale": "en-CA",
              "explanation": "O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.\nObjetivo: Relatar uma experiência recente curta e identificar ações no passado.",
              "helpPt": "O que a pessoa assistiu? Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Copie somente as palavras exatas do texto em inglês que respondem à pergunta.\nI watched a comedy with my neighbours on Friday.\nO que a pessoa assistiu?",
              "reference": "a comedy",
              "accepted": [
                "a comedy"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Comunidade e lazer",
              "locale": "en-CA",
              "explanation": "O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.\nObjetivo: Relatar uma experiência recente curta e identificar ações no passado.",
              "helpPt": "Repita a frase mostrada em inglês. A transcrição é uma ajuda de prática; ela não mede fluência ou pronúncia. O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.",
              "prompt": "Repita a frase em inglês. Confira a transcrição antes de confirmar.\nI watched a comedy with my neighbours on Friday.",
              "reference": "I watched a comedy with my neighbours on Friday.",
              "speakText": "I watched a comedy with my neighbours on Friday.",
              "accepted": [
                "I watched a comedy with my neighbours on Friday."
              ]
            }
          ]
        }
      ]
    },
    "B1": {
      "id": "en-b1-01",
      "title": "Narrar uma sequência de acontecimentos",
      "objective": "Relatar um acontecimento familiar com ordem temporal, causa e desfecho.",
      "steps": [
        {
          "id": "en-b1-01:0",
          "title": "Lição 1",
          "kind": "lesson",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Convivência e vida pessoal",
              "locale": "en-US",
              "explanation": "Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.\nObjetivo: Relatar um acontecimento familiar com ordem temporal, causa e desfecho.",
              "helpPt": "Procure o lugar em que a busca terminou. Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Read the situation and choose the answer.\nI planned a quiet evening, but my neighbour called because his dog was missing. We searched the street together. We eventually found the dog behind the bakery, where someone had left a bowl of water.\nWhere did they find the dog?",
              "reference": "behind the bakery",
              "accepted": [
                "behind the bakery"
              ],
              "options": [
                "behind the bakery",
                "in the courtyard",
                "on the opposite side",
                "in the school hall"
              ],
              "correctIndex": 0
            },
            {
              "kind": "LISTEN",
              "context": "Estudo e cultura",
              "locale": "en-GB",
              "explanation": "Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.\nObjetivo: Relatar um acontecimento familiar com ordem temporal, causa e desfecho.",
              "helpPt": "Localize o lugar usado na etapa final. Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Situation: Study and culture. Listen. Where did the class finish recording?",
              "reference": "Our class wanted to record a short play. We borrowed a camera, but the battery ran out halfway through. Afterwards, we borrowed a phone and finished recording in the courtyard.",
              "speakText": "Our class wanted to record a short play. We borrowed a camera, but the battery ran out halfway through. Afterwards, we borrowed a phone and finished recording in the courtyard.",
              "accepted": [
                "in the courtyard"
              ],
              "options": [
                "behind the bakery",
                "in the school hall",
                "in the courtyard",
                "on the opposite side"
              ],
              "correctIndex": 2
            },
            {
              "kind": "GAP",
              "context": "Trabalho e colaboração",
              "locale": "en-IN",
              "explanation": "Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.\nObjetivo: Relatar um acontecimento familiar com ordem temporal, causa e desfecho.",
              "helpPt": "Esta é uma prática guiada de forma e sentido. Use exatamente a expressão indicada no banco; depois releia a frase completa. Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.",
              "prompt": "Complete the gap with the expression 'Finally' from the bank. Notice how it works in the sentence. Bank: eventually · Afterwards · Finally · In the end · Later\n____, he left the boxes with the security guard at the side entrance.",
              "reference": "Finally, he left the boxes with the security guard at the side entrance.",
              "accepted": [
                "Finally"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Viagem e serviços",
              "locale": "en-AU",
              "explanation": "Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.\nObjetivo: Relatar um acontecimento familiar com ordem temporal, causa e desfecho.",
              "helpPt": "Identifique o transporte usado para chegar ao destino. Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Copy only the exact English words from the text that answer the question.\nWe missed the coach because the underground stopped between stations. We checked the timetable and found another route. In the end, we reached the village by local train.\nHow did they reach the village?",
              "reference": "by local train",
              "accepted": [
                "by local train"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Convivência e vida pessoal",
              "locale": "en-US",
              "explanation": "Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.\nObjetivo: Relatar um acontecimento familiar com ordem temporal, causa e desfecho.",
              "helpPt": "Repita a frase mostrada em inglês. A transcrição é uma ajuda de prática; ela não mede fluência ou pronúncia. Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.",
              "prompt": "Repeat the English sentence. Check the transcript before confirming.\nWe eventually found the dog behind the bakery, where someone had left a bowl of water.",
              "reference": "We eventually found the dog behind the bakery, where someone had left a bowl of water.",
              "speakText": "We eventually found the dog behind the bakery, where someone had left a bowl of water.",
              "accepted": [
                "We eventually found the dog behind the bakery, where someone had left a bowl of water."
              ]
            }
          ]
        },
        {
          "id": "en-b1-01:1",
          "title": "Lição 2",
          "kind": "lesson",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Estudo e cultura",
              "locale": "en-GB",
              "explanation": "Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.\nObjetivo: Relatar um acontecimento familiar com ordem temporal, causa e desfecho.",
              "helpPt": "Localize o lugar usado na etapa final. Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Read the situation and choose the answer.\nOur class wanted to record a short play. We borrowed a camera, but the battery ran out halfway through. Afterwards, we borrowed a phone and finished recording in the courtyard.\nWhere did the class finish recording?",
              "reference": "in the courtyard",
              "accepted": [
                "in the courtyard"
              ],
              "options": [
                "behind the bakery",
                "in the school hall",
                "in the courtyard",
                "on the opposite side"
              ],
              "correctIndex": 2
            },
            {
              "kind": "LISTEN",
              "context": "Trabalho e colaboração",
              "locale": "en-IN",
              "explanation": "Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.\nObjetivo: Relatar um acontecimento familiar com ordem temporal, causa e desfecho.",
              "helpPt": "Identifique quem recebeu a entrega no fim. Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Situation: Work and collaboration. Listen. Who received the boxes?",
              "reference": "The delivery arrived after the shop had closed. I called the driver and explained that nobody was at the main entrance. Finally, he left the boxes with the security guard at the side entrance.",
              "speakText": "The delivery arrived after the shop had closed. I called the driver and explained that nobody was at the main entrance. Finally, he left the boxes with the security guard at the side entrance.",
              "accepted": [
                "the security guard"
              ],
              "options": [
                "the security guard",
                "my cousin",
                "Leo",
                "Mina"
              ],
              "correctIndex": 0
            },
            {
              "kind": "GAP",
              "context": "Viagem e serviços",
              "locale": "en-AU",
              "explanation": "Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.\nObjetivo: Relatar um acontecimento familiar com ordem temporal, causa e desfecho.",
              "helpPt": "Esta é uma prática guiada de forma e sentido. Use exatamente a expressão indicada no banco; depois releia a frase completa. Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.",
              "prompt": "Complete the gap with the expression 'In the end' from the bank. Notice how it works in the sentence. Bank: eventually · Afterwards · Finally · In the end · Later\n____, we reached the village by local train.",
              "reference": "In the end, we reached the village by local train.",
              "accepted": [
                "In the end"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Convivência e vida pessoal",
              "locale": "en-US",
              "explanation": "Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.\nObjetivo: Relatar um acontecimento familiar com ordem temporal, causa e desfecho.",
              "helpPt": "Procure o lugar em que a busca terminou. Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Copy only the exact English words from the text that answer the question.\nI planned a quiet evening, but my neighbour called because his dog was missing. We searched the street together. We eventually found the dog behind the bakery, where someone had left a bowl of water.\nWhere did they find the dog?",
              "reference": "behind the bakery",
              "accepted": [
                "behind the bakery"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Estudo e cultura",
              "locale": "en-GB",
              "explanation": "Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.\nObjetivo: Relatar um acontecimento familiar com ordem temporal, causa e desfecho.",
              "helpPt": "Repita a frase mostrada em inglês. A transcrição é uma ajuda de prática; ela não mede fluência ou pronúncia. Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.",
              "prompt": "Repeat the English sentence. Check the transcript before confirming.\nAfterwards, we borrowed a phone and finished recording in the courtyard.",
              "reference": "Afterwards, we borrowed a phone and finished recording in the courtyard.",
              "speakText": "Afterwards, we borrowed a phone and finished recording in the courtyard.",
              "accepted": [
                "Afterwards, we borrowed a phone and finished recording in the courtyard."
              ]
            }
          ]
        },
        {
          "id": "en-b1-01:2",
          "title": "Lição 3",
          "kind": "lesson",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Trabalho e colaboração",
              "locale": "en-IN",
              "explanation": "Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.\nObjetivo: Relatar um acontecimento familiar com ordem temporal, causa e desfecho.",
              "helpPt": "Identifique quem recebeu a entrega no fim. Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Read the situation and choose the answer.\nThe delivery arrived after the shop had closed. I called the driver and explained that nobody was at the main entrance. Finally, he left the boxes with the security guard at the side entrance.\nWho received the boxes?",
              "reference": "the security guard",
              "accepted": [
                "the security guard"
              ],
              "options": [
                "the security guard",
                "my cousin",
                "Leo",
                "Mina"
              ],
              "correctIndex": 0
            },
            {
              "kind": "LISTEN",
              "context": "Viagem e serviços",
              "locale": "en-AU",
              "explanation": "Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.\nObjetivo: Relatar um acontecimento familiar com ordem temporal, causa e desfecho.",
              "helpPt": "Identifique o transporte usado para chegar ao destino. Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Situation: Travel and services. Listen. How did they reach the village?",
              "reference": "We missed the coach because the underground stopped between stations. We checked the timetable and found another route. In the end, we reached the village by local train.",
              "speakText": "We missed the coach because the underground stopped between stations. We checked the timetable and found another route. In the end, we reached the village by local train.",
              "accepted": [
                "by local train"
              ],
              "options": [
                "behind the bakery",
                "in the courtyard",
                "the security guard",
                "by local train"
              ],
              "correctIndex": 3
            },
            {
              "kind": "GAP",
              "context": "Convivência e vida pessoal",
              "locale": "en-US",
              "explanation": "Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.\nObjetivo: Relatar um acontecimento familiar com ordem temporal, causa e desfecho.",
              "helpPt": "Esta é uma prática guiada de forma e sentido. Use exatamente a expressão indicada no banco; depois releia a frase completa. Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.",
              "prompt": "Complete the gap with the expression 'eventually' from the bank. Notice how it works in the sentence. Bank: eventually · Afterwards · Finally · In the end · Later\nWe ____ found the dog behind the bakery, where someone had left a bowl of water.",
              "reference": "We eventually found the dog behind the bakery, where someone had left a bowl of water.",
              "accepted": [
                "eventually"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Estudo e cultura",
              "locale": "en-GB",
              "explanation": "Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.\nObjetivo: Relatar um acontecimento familiar com ordem temporal, causa e desfecho.",
              "helpPt": "Localize o lugar usado na etapa final. Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Copy only the exact English words from the text that answer the question.\nOur class wanted to record a short play. We borrowed a camera, but the battery ran out halfway through. Afterwards, we borrowed a phone and finished recording in the courtyard.\nWhere did the class finish recording?",
              "reference": "in the courtyard",
              "accepted": [
                "in the courtyard"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Trabalho e colaboração",
              "locale": "en-IN",
              "explanation": "Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.\nObjetivo: Relatar um acontecimento familiar com ordem temporal, causa e desfecho.",
              "helpPt": "Repita a frase mostrada em inglês. A transcrição é uma ajuda de prática; ela não mede fluência ou pronúncia. Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.",
              "prompt": "Repeat the English sentence. Check the transcript before confirming.\nFinally, he left the boxes with the security guard at the side entrance.",
              "reference": "Finally, he left the boxes with the security guard at the side entrance.",
              "speakText": "Finally, he left the boxes with the security guard at the side entrance.",
              "accepted": [
                "Finally, he left the boxes with the security guard at the side entrance."
              ]
            }
          ]
        },
        {
          "id": "en-b1-01:3",
          "title": "Lição 4",
          "kind": "lesson",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Viagem e serviços",
              "locale": "en-AU",
              "explanation": "Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.\nObjetivo: Relatar um acontecimento familiar com ordem temporal, causa e desfecho.",
              "helpPt": "Identifique o transporte usado para chegar ao destino. Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Read the situation and choose the answer.\nWe missed the coach because the underground stopped between stations. We checked the timetable and found another route. In the end, we reached the village by local train.\nHow did they reach the village?",
              "reference": "by local train",
              "accepted": [
                "by local train"
              ],
              "options": [
                "behind the bakery",
                "by local train",
                "in the courtyard",
                "the security guard"
              ],
              "correctIndex": 1
            },
            {
              "kind": "LISTEN",
              "context": "Convivência e vida pessoal",
              "locale": "en-US",
              "explanation": "Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.\nObjetivo: Relatar um acontecimento familiar com ordem temporal, causa e desfecho.",
              "helpPt": "Procure o lugar em que a busca terminou. Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Situation: Personal life. Listen. Where did they find the dog?",
              "reference": "I planned a quiet evening, but my neighbour called because his dog was missing. We searched the street together. We eventually found the dog behind the bakery, where someone had left a bowl of water.",
              "speakText": "I planned a quiet evening, but my neighbour called because his dog was missing. We searched the street together. We eventually found the dog behind the bakery, where someone had left a bowl of water.",
              "accepted": [
                "behind the bakery"
              ],
              "options": [
                "in the courtyard",
                "behind the bakery",
                "on the opposite side",
                "in the school hall"
              ],
              "correctIndex": 1
            },
            {
              "kind": "GAP",
              "context": "Estudo e cultura",
              "locale": "en-GB",
              "explanation": "Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.\nObjetivo: Relatar um acontecimento familiar com ordem temporal, causa e desfecho.",
              "helpPt": "Esta é uma prática guiada de forma e sentido. Use exatamente a expressão indicada no banco; depois releia a frase completa. Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.",
              "prompt": "Complete the gap with the expression 'Afterwards' from the bank. Notice how it works in the sentence. Bank: eventually · Afterwards · Finally · In the end · Later\n____, we borrowed a phone and finished recording in the courtyard.",
              "reference": "Afterwards, we borrowed a phone and finished recording in the courtyard.",
              "accepted": [
                "Afterwards"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Trabalho e colaboração",
              "locale": "en-IN",
              "explanation": "Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.\nObjetivo: Relatar um acontecimento familiar com ordem temporal, causa e desfecho.",
              "helpPt": "Identifique quem recebeu a entrega no fim. Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Copy only the exact English words from the text that answer the question.\nThe delivery arrived after the shop had closed. I called the driver and explained that nobody was at the main entrance. Finally, he left the boxes with the security guard at the side entrance.\nWho received the boxes?",
              "reference": "the security guard",
              "accepted": [
                "the security guard"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Viagem e serviços",
              "locale": "en-AU",
              "explanation": "Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.\nObjetivo: Relatar um acontecimento familiar com ordem temporal, causa e desfecho.",
              "helpPt": "Repita a frase mostrada em inglês. A transcrição é uma ajuda de prática; ela não mede fluência ou pronúncia. Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.",
              "prompt": "Repeat the English sentence. Check the transcript before confirming.\nIn the end, we reached the village by local train.",
              "reference": "In the end, we reached the village by local train.",
              "speakText": "In the end, we reached the village by local train.",
              "accepted": [
                "In the end, we reached the village by local train."
              ]
            }
          ]
        },
        {
          "id": "en-b1-01:4",
          "title": "Checkpoint",
          "kind": "checkpoint",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Comunidade e lazer",
              "locale": "en-CA",
              "explanation": "Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.\nObjetivo: Relatar um acontecimento familiar com ordem temporal, causa e desfecho.",
              "helpPt": "Procure o novo local da apresentação. Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Read the situation and choose the answer.\nThe outdoor concert stopped when it began to rain. Volunteers moved the chairs and instruments while the audience waited. Later, the musicians performed in the school hall.\nWhere did the musicians perform after the rain?",
              "reference": "in the school hall",
              "accepted": [
                "in the school hall"
              ],
              "options": [
                "in the school hall",
                "behind the bakery",
                "in the courtyard",
                "on the opposite side"
              ],
              "correctIndex": 0
            },
            {
              "kind": "LISTEN",
              "context": "Comunidade e lazer",
              "locale": "en-CA",
              "explanation": "Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.\nObjetivo: Relatar um acontecimento familiar com ordem temporal, causa e desfecho.",
              "helpPt": "Procure o novo local da apresentação. Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Situation: Community and leisure. Listen. Where did the musicians perform after the rain?",
              "reference": "The outdoor concert stopped when it began to rain. Volunteers moved the chairs and instruments while the audience waited. Later, the musicians performed in the school hall.",
              "speakText": "The outdoor concert stopped when it began to rain. Volunteers moved the chairs and instruments while the audience waited. Later, the musicians performed in the school hall.",
              "accepted": [
                "in the school hall"
              ],
              "options": [
                "behind the bakery",
                "in the courtyard",
                "on the opposite side",
                "in the school hall"
              ],
              "correctIndex": 3
            },
            {
              "kind": "GAP",
              "context": "Comunidade e lazer",
              "locale": "en-CA",
              "explanation": "Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.\nObjetivo: Relatar um acontecimento familiar com ordem temporal, causa e desfecho.",
              "helpPt": "Esta é uma prática guiada de forma e sentido. Use exatamente a expressão indicada no banco; depois releia a frase completa. Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.",
              "prompt": "Complete the gap with the expression 'Later' from the bank. Notice how it works in the sentence. Bank: eventually · Afterwards · Finally · In the end · Later\n____, the musicians performed in the school hall.",
              "reference": "Later, the musicians performed in the school hall.",
              "accepted": [
                "Later"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Comunidade e lazer",
              "locale": "en-CA",
              "explanation": "Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.\nObjetivo: Relatar um acontecimento familiar com ordem temporal, causa e desfecho.",
              "helpPt": "Procure o novo local da apresentação. Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Copy only the exact English words from the text that answer the question.\nThe outdoor concert stopped when it began to rain. Volunteers moved the chairs and instruments while the audience waited. Later, the musicians performed in the school hall.\nWhere did the musicians perform after the rain?",
              "reference": "in the school hall",
              "accepted": [
                "in the school hall"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Comunidade e lazer",
              "locale": "en-CA",
              "explanation": "Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.\nObjetivo: Relatar um acontecimento familiar com ordem temporal, causa e desfecho.",
              "helpPt": "Repita a frase mostrada em inglês. A transcrição é uma ajuda de prática; ela não mede fluência ou pronúncia. Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.",
              "prompt": "Repeat the English sentence. Check the transcript before confirming.\nLater, the musicians performed in the school hall.",
              "reference": "Later, the musicians performed in the school hall.",
              "speakText": "Later, the musicians performed in the school hall.",
              "accepted": [
                "Later, the musicians performed in the school hall."
              ]
            }
          ]
        }
      ]
    },
    "B2": {
      "id": "en-b2-01",
      "title": "Sustentar uma proposta com razões e exemplos",
      "objective": "Desenvolver uma proposta clara, relacionar razões a consequências e usar exemplos pertinentes.",
      "steps": [
        {
          "id": "en-b2-01:0",
          "title": "Lição 1",
          "kind": "lesson",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Convivência e vida pessoal",
              "locale": "en-US",
              "explanation": "Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.\nObjetivo: Desenvolver uma proposta clara, relacionar razões a consequências e usar exemplos pertinentes.",
              "helpPt": "Leia a situação e identifique a relação entre as ideias, mantendo condições e limites. Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.",
              "prompt": "Read the situation and choose the best interpretation.\nOur household wants to reduce food waste, but simply buying less could leave us short of meals. I propose planning three shared dinners before we shop. That would let us match quantities to the people who are actually at home. For instance, a shared list would stop us buying two bags of rice when we only need one.\nHow does the speaker support the proposal?",
              "reference": "By linking a practical benefit to a concrete example.",
              "accepted": [
                "By linking a practical benefit to a concrete example."
              ],
              "options": [
                "By treating one example as proof that the plan always works.",
                "By replacing the stated aim with a personal criticism.",
                "By linking a practical benefit to a concrete example.",
                "By claiming that the proposal has already been implemented."
              ],
              "correctIndex": 2
            },
            {
              "kind": "LISTEN",
              "context": "Estudo e cultura",
              "locale": "en-GB",
              "explanation": "Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.\nObjetivo: Desenvolver uma proposta clara, relacionar razões a consequências e usar exemplos pertinentes.",
              "helpPt": "Procure o exemplo que conecta público e utilidade. Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Situation: Study and culture. Listen. What topic illustrates a useful guide page?",
              "reference": "Our class could publish a short guide for next year's learners rather than keep all our project work private. Explaining ideas for a real audience would give us a reason to revise carefully. It would also leave something useful after the course ends. For example, a page on using the library could answer questions that new learners ask every term.",
              "speakText": "Our class could publish a short guide for next year's learners rather than keep all our project work private. Explaining ideas for a real audience would give us a reason to revise carefully. It would also leave something useful after the course ends. For example, a page on using the library could answer questions that new learners ask every term.",
              "accepted": [
                "using the library"
              ],
              "options": [
                "booking a classroom",
                "applying for a course",
                "borrowing sports equipment",
                "using the library"
              ],
              "correctIndex": 3
            },
            {
              "kind": "GAP",
              "context": "Trabalho e colaboração",
              "locale": "en-IN",
              "explanation": "Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.\nObjetivo: Desenvolver uma proposta clara, relacionar razões a consequências e usar exemplos pertinentes.",
              "helpPt": "Esta é uma prática guiada de forma e sentido. Use exatamente a expressão indicada no banco; depois releia a frase completa. Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.",
              "prompt": "Complete the gap with the expression 'In particular' from the bank. Notice how it works in the sentence. Bank: For instance · For example · In particular\n____, discussing a sample customer request would let everyone hear the same explanation.",
              "reference": "In particular, discussing a sample customer request would let everyone hear the same explanation.",
              "accepted": [
                "In particular"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Viagem e serviços",
              "locale": "en-AU",
              "explanation": "Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.\nObjetivo: Desenvolver uma proposta clara, relacionar razões a consequências e usar exemplos pertinentes.",
              "helpPt": "Procure a parada que funciona como ligação entre áreas. Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Copy only the exact English words from the text that answer the question.\nA walking route could give visitors a more connected view of the town than a list of separate attractions. The route should include resting places and clear signs, so that people can choose a comfortable pace. It would not need to replace guided tours. For instance, a stop by the old harbour could connect the transport museum with the fishing district.\nWhich place would connect two parts of the route?",
              "reference": "the old harbour",
              "accepted": [
                "the old harbour"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Convivência e vida pessoal",
              "locale": "en-US",
              "explanation": "Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.\nObjetivo: Desenvolver uma proposta clara, relacionar razões a consequências e usar exemplos pertinentes.",
              "helpPt": "Repita a frase mostrada em inglês. A transcrição é uma ajuda de prática; ela não mede fluência ou pronúncia. Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.",
              "prompt": "Repeat the English sentence. Check the transcript before confirming.\nFor instance, a shared list would stop us buying two bags of rice when we only need one.",
              "reference": "For instance, a shared list would stop us buying two bags of rice when we only need one.",
              "speakText": "For instance, a shared list would stop us buying two bags of rice when we only need one.",
              "accepted": [
                "For instance, a shared list would stop us buying two bags of rice when we only need one."
              ]
            }
          ]
        },
        {
          "id": "en-b2-01:1",
          "title": "Lição 2",
          "kind": "lesson",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Estudo e cultura",
              "locale": "en-GB",
              "explanation": "Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.\nObjetivo: Desenvolver uma proposta clara, relacionar razões a consequências e usar exemplos pertinentes.",
              "helpPt": "Leia a situação e identifique a relação entre as ideias, mantendo condições e limites. Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.",
              "prompt": "Read the situation and choose the best interpretation.\nOur class could publish a short guide for next year's learners rather than keep all our project work private. Explaining ideas for a real audience would give us a reason to revise carefully. It would also leave something useful after the course ends. For example, a page on using the library could answer questions that new learners ask every term.\nHow does the speaker support the proposal?",
              "reference": "By linking a practical benefit to a concrete example.",
              "accepted": [
                "By linking a practical benefit to a concrete example."
              ],
              "options": [
                "By treating one example as proof that the plan always works.",
                "By linking a practical benefit to a concrete example.",
                "By replacing the stated aim with a personal criticism.",
                "By claiming that the proposal has already been implemented."
              ],
              "correctIndex": 1
            },
            {
              "kind": "LISTEN",
              "context": "Trabalho e colaboração",
              "locale": "en-IN",
              "explanation": "Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.\nObjetivo: Desenvolver uma proposta clara, relacionar razões a consequências e usar exemplos pertinentes.",
              "helpPt": "Identifique o caso concreto proposto para a sessão. Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Situation: Work and collaboration. Listen. What example could be discussed in the shared session?",
              "reference": "I propose setting aside a short daily period for questions from new staff. At present, each question interrupts someone at a different time, and answers are sometimes inconsistent. A shared session would make support easier to find without removing informal help. In particular, discussing a sample customer request would let everyone hear the same explanation.",
              "speakText": "I propose setting aside a short daily period for questions from new staff. At present, each question interrupts someone at a different time, and answers are sometimes inconsistent. A shared session would make support easier to find without removing informal help. In particular, discussing a sample customer request would let everyone hear the same explanation.",
              "accepted": [
                "a sample customer request"
              ],
              "options": [
                "a draft staff timetable",
                "a sample customer request",
                "a sample delivery invoice",
                "an example training budget"
              ],
              "correctIndex": 1
            },
            {
              "kind": "GAP",
              "context": "Viagem e serviços",
              "locale": "en-AU",
              "explanation": "Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.\nObjetivo: Desenvolver uma proposta clara, relacionar razões a consequências e usar exemplos pertinentes.",
              "helpPt": "Esta é uma prática guiada de forma e sentido. Use exatamente a expressão indicada no banco; depois releia a frase completa. Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.",
              "prompt": "Complete the gap with the expression 'For instance' from the bank. Notice how it works in the sentence. Bank: For instance · For example · In particular\n____, a stop by the old harbour could connect the transport museum with the fishing district.",
              "reference": "For instance, a stop by the old harbour could connect the transport museum with the fishing district.",
              "accepted": [
                "For instance"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Convivência e vida pessoal",
              "locale": "en-US",
              "explanation": "Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.\nObjetivo: Desenvolver uma proposta clara, relacionar razões a consequências e usar exemplos pertinentes.",
              "helpPt": "Identifique a compra duplicada usada como exemplo. Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Copy only the exact English words from the text that answer the question.\nOur household wants to reduce food waste, but simply buying less could leave us short of meals. I propose planning three shared dinners before we shop. That would let us match quantities to the people who are actually at home. For instance, a shared list would stop us buying two bags of rice when we only need one.\nWhich duplicate purchase illustrates the problem?",
              "reference": "two bags of rice",
              "accepted": [
                "two bags of rice"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Estudo e cultura",
              "locale": "en-GB",
              "explanation": "Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.\nObjetivo: Desenvolver uma proposta clara, relacionar razões a consequências e usar exemplos pertinentes.",
              "helpPt": "Repita a frase mostrada em inglês. A transcrição é uma ajuda de prática; ela não mede fluência ou pronúncia. Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.",
              "prompt": "Repeat the English sentence. Check the transcript before confirming.\nFor example, a page on using the library could answer questions that new learners ask every term.",
              "reference": "For example, a page on using the library could answer questions that new learners ask every term.",
              "speakText": "For example, a page on using the library could answer questions that new learners ask every term.",
              "accepted": [
                "For example, a page on using the library could answer questions that new learners ask every term."
              ]
            }
          ]
        },
        {
          "id": "en-b2-01:2",
          "title": "Lição 3",
          "kind": "lesson",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Trabalho e colaboração",
              "locale": "en-IN",
              "explanation": "Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.\nObjetivo: Desenvolver uma proposta clara, relacionar razões a consequências e usar exemplos pertinentes.",
              "helpPt": "Leia a situação e identifique a relação entre as ideias, mantendo condições e limites. Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.",
              "prompt": "Read the situation and choose the best interpretation.\nI propose setting aside a short daily period for questions from new staff. At present, each question interrupts someone at a different time, and answers are sometimes inconsistent. A shared session would make support easier to find without removing informal help. In particular, discussing a sample customer request would let everyone hear the same explanation.\nHow does the speaker support the proposal?",
              "reference": "By linking a practical benefit to a concrete example.",
              "accepted": [
                "By linking a practical benefit to a concrete example."
              ],
              "options": [
                "By treating one example as proof that the plan always works.",
                "By replacing the stated aim with a personal criticism.",
                "By claiming that the proposal has already been implemented.",
                "By linking a practical benefit to a concrete example."
              ],
              "correctIndex": 3
            },
            {
              "kind": "LISTEN",
              "context": "Viagem e serviços",
              "locale": "en-AU",
              "explanation": "Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.\nObjetivo: Desenvolver uma proposta clara, relacionar razões a consequências e usar exemplos pertinentes.",
              "helpPt": "Procure a parada que funciona como ligação entre áreas. Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Situation: Travel and services. Listen. Which place would connect two parts of the route?",
              "reference": "A walking route could give visitors a more connected view of the town than a list of separate attractions. The route should include resting places and clear signs, so that people can choose a comfortable pace. It would not need to replace guided tours. For instance, a stop by the old harbour could connect the transport museum with the fishing district.",
              "speakText": "A walking route could give visitors a more connected view of the town than a list of separate attractions. The route should include resting places and clear signs, so that people can choose a comfortable pace. It would not need to replace guided tours. For instance, a stop by the old harbour could connect the transport museum with the fishing district.",
              "accepted": [
                "the old harbour"
              ],
              "options": [
                "the central market",
                "the town square",
                "the old harbour",
                "the railway station"
              ],
              "correctIndex": 2
            },
            {
              "kind": "GAP",
              "context": "Convivência e vida pessoal",
              "locale": "en-US",
              "explanation": "Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.\nObjetivo: Desenvolver uma proposta clara, relacionar razões a consequências e usar exemplos pertinentes.",
              "helpPt": "Esta é uma prática guiada de forma e sentido. Use exatamente a expressão indicada no banco; depois releia a frase completa. Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.",
              "prompt": "Complete the gap with the expression 'For instance' from the bank. Notice how it works in the sentence. Bank: For instance · For example · In particular\n____, a shared list would stop us buying two bags of rice when we only need one.",
              "reference": "For instance, a shared list would stop us buying two bags of rice when we only need one.",
              "accepted": [
                "For instance"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Estudo e cultura",
              "locale": "en-GB",
              "explanation": "Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.\nObjetivo: Desenvolver uma proposta clara, relacionar razões a consequências e usar exemplos pertinentes.",
              "helpPt": "Procure o exemplo que conecta público e utilidade. Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Copy only the exact English words from the text that answer the question.\nOur class could publish a short guide for next year's learners rather than keep all our project work private. Explaining ideas for a real audience would give us a reason to revise carefully. It would also leave something useful after the course ends. For example, a page on using the library could answer questions that new learners ask every term.\nWhat topic illustrates a useful guide page?",
              "reference": "using the library",
              "accepted": [
                "using the library"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Trabalho e colaboração",
              "locale": "en-IN",
              "explanation": "Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.\nObjetivo: Desenvolver uma proposta clara, relacionar razões a consequências e usar exemplos pertinentes.",
              "helpPt": "Repita a frase mostrada em inglês. A transcrição é uma ajuda de prática; ela não mede fluência ou pronúncia. Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.",
              "prompt": "Repeat the English sentence. Check the transcript before confirming.\nIn particular, discussing a sample customer request would let everyone hear the same explanation.",
              "reference": "In particular, discussing a sample customer request would let everyone hear the same explanation.",
              "speakText": "In particular, discussing a sample customer request would let everyone hear the same explanation.",
              "accepted": [
                "In particular, discussing a sample customer request would let everyone hear the same explanation."
              ]
            }
          ]
        },
        {
          "id": "en-b2-01:3",
          "title": "Lição 4",
          "kind": "lesson",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Viagem e serviços",
              "locale": "en-AU",
              "explanation": "Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.\nObjetivo: Desenvolver uma proposta clara, relacionar razões a consequências e usar exemplos pertinentes.",
              "helpPt": "Leia a situação e identifique a relação entre as ideias, mantendo condições e limites. Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.",
              "prompt": "Read the situation and choose the best interpretation.\nA walking route could give visitors a more connected view of the town than a list of separate attractions. The route should include resting places and clear signs, so that people can choose a comfortable pace. It would not need to replace guided tours. For instance, a stop by the old harbour could connect the transport museum with the fishing district.\nHow does the speaker support the proposal?",
              "reference": "By linking a practical benefit to a concrete example.",
              "accepted": [
                "By linking a practical benefit to a concrete example."
              ],
              "options": [
                "By treating one example as proof that the plan always works.",
                "By replacing the stated aim with a personal criticism.",
                "By linking a practical benefit to a concrete example.",
                "By claiming that the proposal has already been implemented."
              ],
              "correctIndex": 2
            },
            {
              "kind": "LISTEN",
              "context": "Convivência e vida pessoal",
              "locale": "en-US",
              "explanation": "Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.\nObjetivo: Desenvolver uma proposta clara, relacionar razões a consequências e usar exemplos pertinentes.",
              "helpPt": "Identifique a compra duplicada usada como exemplo. Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Situation: Personal life. Listen. Which duplicate purchase illustrates the problem?",
              "reference": "Our household wants to reduce food waste, but simply buying less could leave us short of meals. I propose planning three shared dinners before we shop. That would let us match quantities to the people who are actually at home. For instance, a shared list would stop us buying two bags of rice when we only need one.",
              "speakText": "Our household wants to reduce food waste, but simply buying less could leave us short of meals. I propose planning three shared dinners before we shop. That would let us match quantities to the people who are actually at home. For instance, a shared list would stop us buying two bags of rice when we only need one.",
              "accepted": [
                "two bags of rice"
              ],
              "options": [
                "two bags of rice",
                "three packets of pasta",
                "two bottles of milk",
                "four loaves of bread"
              ],
              "correctIndex": 0
            },
            {
              "kind": "GAP",
              "context": "Estudo e cultura",
              "locale": "en-GB",
              "explanation": "Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.\nObjetivo: Desenvolver uma proposta clara, relacionar razões a consequências e usar exemplos pertinentes.",
              "helpPt": "Esta é uma prática guiada de forma e sentido. Use exatamente a expressão indicada no banco; depois releia a frase completa. Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.",
              "prompt": "Complete the gap with the expression 'For example' from the bank. Notice how it works in the sentence. Bank: For instance · For example · In particular\n____, a page on using the library could answer questions that new learners ask every term.",
              "reference": "For example, a page on using the library could answer questions that new learners ask every term.",
              "accepted": [
                "For example"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Trabalho e colaboração",
              "locale": "en-IN",
              "explanation": "Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.\nObjetivo: Desenvolver uma proposta clara, relacionar razões a consequências e usar exemplos pertinentes.",
              "helpPt": "Identifique o caso concreto proposto para a sessão. Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Copy only the exact English words from the text that answer the question.\nI propose setting aside a short daily period for questions from new staff. At present, each question interrupts someone at a different time, and answers are sometimes inconsistent. A shared session would make support easier to find without removing informal help. In particular, discussing a sample customer request would let everyone hear the same explanation.\nWhat example could be discussed in the shared session?",
              "reference": "a sample customer request",
              "accepted": [
                "a sample customer request"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Viagem e serviços",
              "locale": "en-AU",
              "explanation": "Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.\nObjetivo: Desenvolver uma proposta clara, relacionar razões a consequências e usar exemplos pertinentes.",
              "helpPt": "Repita a frase mostrada em inglês. A transcrição é uma ajuda de prática; ela não mede fluência ou pronúncia. Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.",
              "prompt": "Repeat the English sentence. Check the transcript before confirming.\nFor instance, a stop by the old harbour could connect the transport museum with the fishing district.",
              "reference": "For instance, a stop by the old harbour could connect the transport museum with the fishing district.",
              "speakText": "For instance, a stop by the old harbour could connect the transport museum with the fishing district.",
              "accepted": [
                "For instance, a stop by the old harbour could connect the transport museum with the fishing district."
              ]
            }
          ]
        },
        {
          "id": "en-b2-01:4",
          "title": "Checkpoint",
          "kind": "checkpoint",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Comunidade e lazer",
              "locale": "en-CA",
              "explanation": "Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.\nObjetivo: Desenvolver uma proposta clara, relacionar razões a consequências e usar exemplos pertinentes.",
              "helpPt": "Leia a situação e identifique a relação entre as ideias, mantendo condições e limites. Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.",
              "prompt": "Read the situation and choose the best interpretation.\nThe club could hold a monthly open rehearsal to welcome people who are unsure about joining. Watching for a short time would help them understand the activity before making a commitment. Current members could explain how beginners are supported. For example, a visitor could try a simple rhythm alongside an experienced player.\nHow does the speaker support the proposal?",
              "reference": "By linking a practical benefit to a concrete example.",
              "accepted": [
                "By linking a practical benefit to a concrete example."
              ],
              "options": [
                "By treating one example as proof that the plan always works.",
                "By replacing the stated aim with a personal criticism.",
                "By claiming that the proposal has already been implemented.",
                "By linking a practical benefit to a concrete example."
              ],
              "correctIndex": 3
            },
            {
              "kind": "LISTEN",
              "context": "Comunidade e lazer",
              "locale": "en-CA",
              "explanation": "Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.\nObjetivo: Desenvolver uma proposta clara, relacionar razões a consequências e usar exemplos pertinentes.",
              "helpPt": "Identifique a participação concreta que ilustra a proposta. Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Situation: Community and leisure. Listen. What could a visitor try?",
              "reference": "The club could hold a monthly open rehearsal to welcome people who are unsure about joining. Watching for a short time would help them understand the activity before making a commitment. Current members could explain how beginners are supported. For example, a visitor could try a simple rhythm alongside an experienced player.",
              "speakText": "The club could hold a monthly open rehearsal to welcome people who are unsure about joining. Watching for a short time would help them understand the activity before making a commitment. Current members could explain how beginners are supported. For example, a visitor could try a simple rhythm alongside an experienced player.",
              "accepted": [
                "a simple rhythm"
              ],
              "options": [
                "a short melody",
                "a breathing exercise",
                "a simple rhythm",
                "a dance step"
              ],
              "correctIndex": 2
            },
            {
              "kind": "GAP",
              "context": "Comunidade e lazer",
              "locale": "en-CA",
              "explanation": "Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.\nObjetivo: Desenvolver uma proposta clara, relacionar razões a consequências e usar exemplos pertinentes.",
              "helpPt": "Esta é uma prática guiada de forma e sentido. Use exatamente a expressão indicada no banco; depois releia a frase completa. Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.",
              "prompt": "Complete the gap with the expression 'For example' from the bank. Notice how it works in the sentence. Bank: For instance · For example · In particular\n____, a visitor could try a simple rhythm alongside an experienced player.",
              "reference": "For example, a visitor could try a simple rhythm alongside an experienced player.",
              "accepted": [
                "For example"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Comunidade e lazer",
              "locale": "en-CA",
              "explanation": "Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.\nObjetivo: Desenvolver uma proposta clara, relacionar razões a consequências e usar exemplos pertinentes.",
              "helpPt": "Identifique a participação concreta que ilustra a proposta. Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.",
              "prompt": "Copy only the exact English words from the text that answer the question.\nThe club could hold a monthly open rehearsal to welcome people who are unsure about joining. Watching for a short time would help them understand the activity before making a commitment. Current members could explain how beginners are supported. For example, a visitor could try a simple rhythm alongside an experienced player.\nWhat could a visitor try?",
              "reference": "a simple rhythm",
              "accepted": [
                "a simple rhythm"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Comunidade e lazer",
              "locale": "en-CA",
              "explanation": "Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.\nObjetivo: Desenvolver uma proposta clara, relacionar razões a consequências e usar exemplos pertinentes.",
              "helpPt": "Repita a frase mostrada em inglês. A transcrição é uma ajuda de prática; ela não mede fluência ou pronúncia. Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.",
              "prompt": "Repeat the English sentence. Check the transcript before confirming.\nFor example, a visitor could try a simple rhythm alongside an experienced player.",
              "reference": "For example, a visitor could try a simple rhythm alongside an experienced player.",
              "speakText": "For example, a visitor could try a simple rhythm alongside an experienced player.",
              "accepted": [
                "For example, a visitor could try a simple rhythm alongside an experienced player."
              ]
            }
          ]
        }
      ]
    }
  },
  "es": {
    "A1": {
      "id": "es-a1-01",
      "title": "Iniciar um contato e me apresentar",
      "objective": "Cumprimentar, dizer meu nome e reconhecer quem se apresenta.",
      "steps": [
        {
          "id": "es-a1-01:0",
          "title": "Lição 1",
          "kind": "lesson",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Conversa e convivência",
              "locale": "es-MX",
              "explanation": "Me llamo apresenta o nome. Soy informa identidade ou origem. Encantado/encantada concorda com quem fala. Na Argentina, vos pode substituir tú; conhecer a variante não exige adotá-la em toda resposta.\nObjetivo: Cumprimentar, dizer meu nome e reconhecer quem se apresenta.",
              "prompt": "Leia a situação em espanhol.\nHola, me llamo Lucía. Soy de México.\nQual é o nome de quem fala?",
              "reference": "Lucía",
              "accepted": [
                "Lucía"
              ],
              "options": [
                "Lucía",
                "Pablo",
                "Andrés",
                "Camila"
              ],
              "correctIndex": 0
            },
            {
              "kind": "LISTEN",
              "context": "Estudo e cultura",
              "locale": "es-ES",
              "explanation": "Me llamo apresenta o nome. Soy informa identidade ou origem. Encantado/encantada concorda com quem fala. Na Argentina, vos pode substituir tú; conhecer a variante não exige adotá-la em toda resposta.\nObjetivo: Cumprimentar, dizer meu nome e reconhecer quem se apresenta.",
              "prompt": "Situação: Estudo e cultura. Ouça. Qual alternativa descreve a intenção comunicativa principal?",
              "reference": "Buenos días. Soy Pablo, el nuevo alumno.",
              "speakText": "Buenos días. Soy Pablo, el nuevo alumno.",
              "accepted": [
                "A pessoa se apresenta e inicia o contato."
              ],
              "options": [
                "Pedir que alguém repita uma informação.",
                "A pessoa se apresenta e inicia o contato.",
                "Expressar desacordo com uma proposta.",
                "Convidar alguém para uma atividade."
              ],
              "correctIndex": 1
            },
            {
              "kind": "GAP",
              "context": "Trabalho e colaboração",
              "locale": "es-AR",
              "explanation": "Me llamo apresenta o nome. Soy informa identidade ou origem. Encantado/encantada concorda com quem fala. Na Argentina, vos pode substituir tú; conhecer a variante não exige adotá-la em toda resposta.\nObjetivo: Cumprimentar, dizer meu nome e reconhecer quem se apresenta.",
              "prompt": "Complete com UMA expressão do banco, preservando a concordância e o sentido. Pista de informação: Andrés. Banco: llamo · Soy · vos · es · soy\nHola, ____ sos Elena, ¿verdad? Yo soy Andrés.",
              "reference": "Hola, vos sos Elena, ¿verdad? Yo soy Andrés.",
              "accepted": [
                "vos"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Viagem e serviços",
              "locale": "es-CO",
              "explanation": "Me llamo apresenta o nome. Soy informa identidade ou origem. Encantado/encantada concorda com quem fala. Na Argentina, vos pode substituir tú; conhecer a variante não exige adotá-la em toda resposta.\nObjetivo: Cumprimentar, dizer meu nome e reconhecer quem se apresenta.",
              "prompt": "Copie do texto apenas a expressão em espanhol que contém a informação solicitada. Não acrescente outras informações.\nBuenas tardes. Mi nombre es Camila.\nQual nome foi informado?",
              "reference": "Camila",
              "accepted": [
                "Camila"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Conversa e convivência",
              "locale": "es-MX",
              "explanation": "Me llamo apresenta o nome. Soy informa identidade ou origem. Encantado/encantada concorda com quem fala. Na Argentina, vos pode substituir tú; conhecer a variante não exige adotá-la em toda resposta.\nObjetivo: Cumprimentar, dizer meu nome e reconhecer quem se apresenta.",
              "prompt": "Repita a frase em espanhol. Confira a transcrição antes de confirmar.\nHola, me llamo Lucía. Soy de México.",
              "reference": "Hola, me llamo Lucía. Soy de México.",
              "speakText": "Hola, me llamo Lucía. Soy de México.",
              "accepted": [
                "Hola, me llamo Lucía. Soy de México."
              ]
            }
          ]
        },
        {
          "id": "es-a1-01:1",
          "title": "Lição 2",
          "kind": "lesson",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Estudo e cultura",
              "locale": "es-ES",
              "explanation": "Me llamo apresenta o nome. Soy informa identidade ou origem. Encantado/encantada concorda com quem fala. Na Argentina, vos pode substituir tú; conhecer a variante não exige adotá-la em toda resposta.\nObjetivo: Cumprimentar, dizer meu nome e reconhecer quem se apresenta.",
              "prompt": "Leia a situação em espanhol.\nBuenos días. Soy Pablo, el nuevo alumno.\nQuem é o novo aluno?",
              "reference": "Pablo",
              "accepted": [
                "Pablo"
              ],
              "options": [
                "Lucía",
                "Pablo",
                "Andrés",
                "Camila"
              ],
              "correctIndex": 1
            },
            {
              "kind": "LISTEN",
              "context": "Trabalho e colaboração",
              "locale": "es-AR",
              "explanation": "Me llamo apresenta o nome. Soy informa identidade ou origem. Encantado/encantada concorda com quem fala. Na Argentina, vos pode substituir tú; conhecer a variante não exige adotá-la em toda resposta.\nObjetivo: Cumprimentar, dizer meu nome e reconhecer quem se apresenta.",
              "prompt": "Situação: Trabalho e colaboração. Ouça. Qual alternativa descreve a intenção comunicativa principal?",
              "reference": "Hola, vos sos Elena, ¿verdad? Yo soy Andrés.",
              "speakText": "Hola, vos sos Elena, ¿verdad? Yo soy Andrés.",
              "accepted": [
                "A pessoa se apresenta e inicia o contato."
              ],
              "options": [
                "Pedir que alguém repita uma informação.",
                "Expressar desacordo com uma proposta.",
                "A pessoa se apresenta e inicia o contato.",
                "Convidar alguém para uma atividade."
              ],
              "correctIndex": 2
            },
            {
              "kind": "GAP",
              "context": "Viagem e serviços",
              "locale": "es-CO",
              "explanation": "Me llamo apresenta o nome. Soy informa identidade ou origem. Encantado/encantada concorda com quem fala. Na Argentina, vos pode substituir tú; conhecer a variante não exige adotá-la em toda resposta.\nObjetivo: Cumprimentar, dizer meu nome e reconhecer quem se apresenta.",
              "prompt": "Complete com UMA expressão do banco, preservando a concordância e o sentido. Pista de informação: Camila. Banco: llamo · Soy · vos · es · soy\nBuenas tardes. Mi nombre ____ Camila.",
              "reference": "Buenas tardes. Mi nombre es Camila.",
              "accepted": [
                "es"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Conversa e convivência",
              "locale": "es-MX",
              "explanation": "Me llamo apresenta o nome. Soy informa identidade ou origem. Encantado/encantada concorda com quem fala. Na Argentina, vos pode substituir tú; conhecer a variante não exige adotá-la em toda resposta.\nObjetivo: Cumprimentar, dizer meu nome e reconhecer quem se apresenta.",
              "prompt": "Copie do texto apenas a expressão em espanhol que contém a informação solicitada. Não acrescente outras informações.\nHola, me llamo Lucía. Soy de México.\nQual é o nome de quem fala?",
              "reference": "Lucía",
              "accepted": [
                "Lucía"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Estudo e cultura",
              "locale": "es-ES",
              "explanation": "Me llamo apresenta o nome. Soy informa identidade ou origem. Encantado/encantada concorda com quem fala. Na Argentina, vos pode substituir tú; conhecer a variante não exige adotá-la em toda resposta.\nObjetivo: Cumprimentar, dizer meu nome e reconhecer quem se apresenta.",
              "prompt": "Repita a frase em espanhol. Confira a transcrição antes de confirmar.\nBuenos días. Soy Pablo, el nuevo alumno.",
              "reference": "Buenos días. Soy Pablo, el nuevo alumno.",
              "speakText": "Buenos días. Soy Pablo, el nuevo alumno.",
              "accepted": [
                "Buenos días. Soy Pablo, el nuevo alumno."
              ]
            }
          ]
        },
        {
          "id": "es-a1-01:2",
          "title": "Lição 3",
          "kind": "lesson",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Trabalho e colaboração",
              "locale": "es-AR",
              "explanation": "Me llamo apresenta o nome. Soy informa identidade ou origem. Encantado/encantada concorda com quem fala. Na Argentina, vos pode substituir tú; conhecer a variante não exige adotá-la em toda resposta.\nObjetivo: Cumprimentar, dizer meu nome e reconhecer quem se apresenta.",
              "prompt": "Leia a situação em espanhol.\nHola, vos sos Elena, ¿verdad? Yo soy Andrés.\nQuem se apresenta depois da pergunta?",
              "reference": "Andrés",
              "accepted": [
                "Andrés"
              ],
              "options": [
                "Lucía",
                "Pablo",
                "Andrés",
                "Camila"
              ],
              "correctIndex": 2
            },
            {
              "kind": "LISTEN",
              "context": "Viagem e serviços",
              "locale": "es-CO",
              "explanation": "Me llamo apresenta o nome. Soy informa identidade ou origem. Encantado/encantada concorda com quem fala. Na Argentina, vos pode substituir tú; conhecer a variante não exige adotá-la em toda resposta.\nObjetivo: Cumprimentar, dizer meu nome e reconhecer quem se apresenta.",
              "prompt": "Situação: Viagem e serviços. Ouça. Qual alternativa descreve a intenção comunicativa principal?",
              "reference": "Buenas tardes. Mi nombre es Camila.",
              "speakText": "Buenas tardes. Mi nombre es Camila.",
              "accepted": [
                "A pessoa se apresenta e inicia o contato."
              ],
              "options": [
                "Pedir que alguém repita uma informação.",
                "Expressar desacordo com uma proposta.",
                "Convidar alguém para uma atividade.",
                "A pessoa se apresenta e inicia o contato."
              ],
              "correctIndex": 3
            },
            {
              "kind": "GAP",
              "context": "Conversa e convivência",
              "locale": "es-MX",
              "explanation": "Me llamo apresenta o nome. Soy informa identidade ou origem. Encantado/encantada concorda com quem fala. Na Argentina, vos pode substituir tú; conhecer a variante não exige adotá-la em toda resposta.\nObjetivo: Cumprimentar, dizer meu nome e reconhecer quem se apresenta.",
              "prompt": "Complete com UMA expressão do banco, preservando a concordância e o sentido. Pista de informação: Lucía. Banco: llamo · Soy · vos · es · soy\nHola, me ____ Lucía. Soy de México.",
              "reference": "Hola, me llamo Lucía. Soy de México.",
              "accepted": [
                "llamo"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Estudo e cultura",
              "locale": "es-ES",
              "explanation": "Me llamo apresenta o nome. Soy informa identidade ou origem. Encantado/encantada concorda com quem fala. Na Argentina, vos pode substituir tú; conhecer a variante não exige adotá-la em toda resposta.\nObjetivo: Cumprimentar, dizer meu nome e reconhecer quem se apresenta.",
              "prompt": "Copie do texto apenas a expressão em espanhol que contém a informação solicitada. Não acrescente outras informações.\nBuenos días. Soy Pablo, el nuevo alumno.\nQuem é o novo aluno?",
              "reference": "Pablo",
              "accepted": [
                "Pablo"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Trabalho e colaboração",
              "locale": "es-AR",
              "explanation": "Me llamo apresenta o nome. Soy informa identidade ou origem. Encantado/encantada concorda com quem fala. Na Argentina, vos pode substituir tú; conhecer a variante não exige adotá-la em toda resposta.\nObjetivo: Cumprimentar, dizer meu nome e reconhecer quem se apresenta.",
              "prompt": "Repita a frase em espanhol. Confira a transcrição antes de confirmar.\nHola, vos sos Elena, ¿verdad? Yo soy Andrés.",
              "reference": "Hola, vos sos Elena, ¿verdad? Yo soy Andrés.",
              "speakText": "Hola, vos sos Elena, ¿verdad? Yo soy Andrés.",
              "accepted": [
                "Hola, vos sos Elena, ¿verdad? Yo soy Andrés."
              ]
            }
          ]
        },
        {
          "id": "es-a1-01:3",
          "title": "Lição 4",
          "kind": "lesson",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Viagem e serviços",
              "locale": "es-CO",
              "explanation": "Me llamo apresenta o nome. Soy informa identidade ou origem. Encantado/encantada concorda com quem fala. Na Argentina, vos pode substituir tú; conhecer a variante não exige adotá-la em toda resposta.\nObjetivo: Cumprimentar, dizer meu nome e reconhecer quem se apresenta.",
              "prompt": "Leia a situação em espanhol.\nBuenas tardes. Mi nombre es Camila.\nQual nome foi informado?",
              "reference": "Camila",
              "accepted": [
                "Camila"
              ],
              "options": [
                "Lucía",
                "Pablo",
                "Andrés",
                "Camila"
              ],
              "correctIndex": 3
            },
            {
              "kind": "LISTEN",
              "context": "Conversa e convivência",
              "locale": "es-MX",
              "explanation": "Me llamo apresenta o nome. Soy informa identidade ou origem. Encantado/encantada concorda com quem fala. Na Argentina, vos pode substituir tú; conhecer a variante não exige adotá-la em toda resposta.\nObjetivo: Cumprimentar, dizer meu nome e reconhecer quem se apresenta.",
              "prompt": "Situação: Conversa e convivência. Ouça. Qual alternativa descreve a intenção comunicativa principal?",
              "reference": "Hola, me llamo Lucía. Soy de México.",
              "speakText": "Hola, me llamo Lucía. Soy de México.",
              "accepted": [
                "A pessoa se apresenta e inicia o contato."
              ],
              "options": [
                "A pessoa se apresenta e inicia o contato.",
                "Pedir que alguém repita uma informação.",
                "Expressar desacordo com uma proposta.",
                "Convidar alguém para uma atividade."
              ],
              "correctIndex": 0
            },
            {
              "kind": "GAP",
              "context": "Estudo e cultura",
              "locale": "es-ES",
              "explanation": "Me llamo apresenta o nome. Soy informa identidade ou origem. Encantado/encantada concorda com quem fala. Na Argentina, vos pode substituir tú; conhecer a variante não exige adotá-la em toda resposta.\nObjetivo: Cumprimentar, dizer meu nome e reconhecer quem se apresenta.",
              "prompt": "Complete com UMA expressão do banco, preservando a concordância e o sentido. Pista de informação: Pablo. Banco: llamo · Soy · vos · es · soy\nBuenos días. ____ Pablo, el nuevo alumno.",
              "reference": "Buenos días. Soy Pablo, el nuevo alumno.",
              "accepted": [
                "Soy"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Trabalho e colaboração",
              "locale": "es-AR",
              "explanation": "Me llamo apresenta o nome. Soy informa identidade ou origem. Encantado/encantada concorda com quem fala. Na Argentina, vos pode substituir tú; conhecer a variante não exige adotá-la em toda resposta.\nObjetivo: Cumprimentar, dizer meu nome e reconhecer quem se apresenta.",
              "prompt": "Copie do texto apenas a expressão em espanhol que contém a informação solicitada. Não acrescente outras informações.\nHola, vos sos Elena, ¿verdad? Yo soy Andrés.\nQuem se apresenta depois da pergunta?",
              "reference": "Andrés",
              "accepted": [
                "Andrés"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Viagem e serviços",
              "locale": "es-CO",
              "explanation": "Me llamo apresenta o nome. Soy informa identidade ou origem. Encantado/encantada concorda com quem fala. Na Argentina, vos pode substituir tú; conhecer a variante não exige adotá-la em toda resposta.\nObjetivo: Cumprimentar, dizer meu nome e reconhecer quem se apresenta.",
              "prompt": "Repita a frase em espanhol. Confira a transcrição antes de confirmar.\nBuenas tardes. Mi nombre es Camila.",
              "reference": "Buenas tardes. Mi nombre es Camila.",
              "speakText": "Buenas tardes. Mi nombre es Camila.",
              "accepted": [
                "Buenas tardes. Mi nombre es Camila."
              ]
            }
          ]
        },
        {
          "id": "es-a1-01:4",
          "title": "Checkpoint",
          "kind": "checkpoint",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Organização de uma atividade",
              "locale": "es-ES",
              "explanation": "Me llamo apresenta o nome. Soy informa identidade ou origem. Encantado/encantada concorda com quem fala. Na Argentina, vos pode substituir tú; conhecer a variante não exige adotá-la em toda resposta.\nObjetivo: Cumprimentar, dizer meu nome e reconhecer quem se apresenta.",
              "prompt": "Leia a situação em espanhol.\nHola, soy Rafael. Es un placer conoceros.\nQuem está se apresentando?",
              "reference": "Rafael",
              "accepted": [
                "Rafael"
              ],
              "options": [
                "Rafael",
                "Lucía",
                "Pablo",
                "Andrés"
              ],
              "correctIndex": 0
            },
            {
              "kind": "LISTEN",
              "context": "Organização de uma atividade",
              "locale": "es-ES",
              "explanation": "Me llamo apresenta o nome. Soy informa identidade ou origem. Encantado/encantada concorda com quem fala. Na Argentina, vos pode substituir tú; conhecer a variante não exige adotá-la em toda resposta.\nObjetivo: Cumprimentar, dizer meu nome e reconhecer quem se apresenta.",
              "prompt": "Situação: Organização de uma atividade. Ouça. Qual alternativa descreve a intenção comunicativa principal?",
              "reference": "Hola, soy Rafael. Es un placer conoceros.",
              "speakText": "Hola, soy Rafael. Es un placer conoceros.",
              "accepted": [
                "A pessoa se apresenta e inicia o contato."
              ],
              "options": [
                "Pedir que alguém repita uma informação.",
                "A pessoa se apresenta e inicia o contato.",
                "Expressar desacordo com uma proposta.",
                "Convidar alguém para uma atividade."
              ],
              "correctIndex": 1
            },
            {
              "kind": "GAP",
              "context": "Organização de uma atividade",
              "locale": "es-ES",
              "explanation": "Me llamo apresenta o nome. Soy informa identidade ou origem. Encantado/encantada concorda com quem fala. Na Argentina, vos pode substituir tú; conhecer a variante não exige adotá-la em toda resposta.\nObjetivo: Cumprimentar, dizer meu nome e reconhecer quem se apresenta.",
              "prompt": "Complete com UMA expressão do banco, preservando a concordância e o sentido. Pista de informação: Rafael. Banco: llamo · Soy · vos · es · soy\nHola, ____ Rafael. Es un placer conoceros.",
              "reference": "Hola, soy Rafael. Es un placer conoceros.",
              "accepted": [
                "soy"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Organização de uma atividade",
              "locale": "es-ES",
              "explanation": "Me llamo apresenta o nome. Soy informa identidade ou origem. Encantado/encantada concorda com quem fala. Na Argentina, vos pode substituir tú; conhecer a variante não exige adotá-la em toda resposta.\nObjetivo: Cumprimentar, dizer meu nome e reconhecer quem se apresenta.",
              "prompt": "Copie do texto apenas a expressão em espanhol que contém a informação solicitada. Não acrescente outras informações.\nHola, soy Rafael. Es un placer conoceros.\nQuem está se apresentando?",
              "reference": "Rafael",
              "accepted": [
                "Rafael"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Organização de uma atividade",
              "locale": "es-ES",
              "explanation": "Me llamo apresenta o nome. Soy informa identidade ou origem. Encantado/encantada concorda com quem fala. Na Argentina, vos pode substituir tú; conhecer a variante não exige adotá-la em toda resposta.\nObjetivo: Cumprimentar, dizer meu nome e reconhecer quem se apresenta.",
              "prompt": "Repita a frase em espanhol. Confira a transcrição antes de confirmar.\nHola, soy Rafael. Es un placer conoceros.",
              "reference": "Hola, soy Rafael. Es un placer conoceros.",
              "speakText": "Hola, soy Rafael. Es un placer conoceros.",
              "accepted": [
                "Hola, soy Rafael. Es un placer conoceros."
              ]
            }
          ]
        }
      ]
    },
    "A2": {
      "id": "es-a2-01",
      "title": "Trocar informações sobre a rotina",
      "objective": "Trocar informações sobre a rotina em trocas cotidianas simples e situações previsíveis.",
      "steps": [
        {
          "id": "es-a2-01:0",
          "title": "Lição 1",
          "kind": "lesson",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Conversa e convivência",
              "locale": "es-MX",
              "explanation": "O presente simples descreve hábitos. Siempre, normalmente e a veces indicam frequência. Uma resposta sobre horário precisa preservar a informação da situação.\nObjetivo: Trocar informações sobre a rotina em trocas cotidianas simples e situações previsíveis.",
              "prompt": "Leia a situação em espanhol.\nNormalmente ceno a las ocho con mi familia.\nA que horas a pessoa costuma jantar?",
              "reference": "a las ocho",
              "accepted": [
                "a las ocho"
              ],
              "options": [
                "a las ocho",
                "a las seis",
                "a las nueve",
                "a las siete"
              ],
              "correctIndex": 0
            },
            {
              "kind": "LISTEN",
              "context": "Estudo e cultura",
              "locale": "es-ES",
              "explanation": "O presente simples descreve hábitos. Siempre, normalmente e a veces indicam frequência. Uma resposta sobre horário precisa preservar a informação da situação.\nObjetivo: Trocar informações sobre a rotina em trocas cotidianas simples e situações previsíveis.",
              "prompt": "Situação: Estudo e cultura. Ouça. Qual alternativa descreve a intenção comunicativa principal?",
              "reference": "Los lunes estudiamos a las seis en la biblioteca.",
              "speakText": "Los lunes estudiamos a las seis en la biblioteca.",
              "accepted": [
                "Descrever uma atividade habitual."
              ],
              "options": [
                "Confirmar uma reserva futura.",
                "Descrever uma atividade habitual.",
                "Expressar uma hipótese sobre o passado.",
                "Pedir desculpas por uma interrupção."
              ],
              "correctIndex": 1
            },
            {
              "kind": "GAP",
              "context": "Trabalho e colaboração",
              "locale": "es-AR",
              "explanation": "O presente simples descreve hábitos. Siempre, normalmente e a veces indicam frequência. Uma resposta sobre horário precisa preservar a informação da situação.\nObjetivo: Trocar informações sobre a rotina em trocas cotidianas simples e situações previsíveis.",
              "prompt": "Complete com UMA expressão do banco, preservando a concordância e o sentido. Pista de informação: a las nueve. Banco: ceno · estudiamos · reviso · salgo · abrimos\nCada mañana ____ el correo a las nueve.",
              "reference": "Cada mañana reviso el correo a las nueve.",
              "accepted": [
                "reviso"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Viagem e serviços",
              "locale": "es-CO",
              "explanation": "O presente simples descreve hábitos. Siempre, normalmente e a veces indicam frequência. Uma resposta sobre horário precisa preservar a informação da situação.\nObjetivo: Trocar informações sobre a rotina em trocas cotidianas simples e situações previsíveis.",
              "prompt": "Copie do texto apenas a expressão em espanhol que contém a informação solicitada. Não acrescente outras informações.\nSiempre salgo del hotel a las siete para caminar.\nA que horas a pessoa sai do hotel?",
              "reference": "a las siete",
              "accepted": [
                "a las siete"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Conversa e convivência",
              "locale": "es-MX",
              "explanation": "O presente simples descreve hábitos. Siempre, normalmente e a veces indicam frequência. Uma resposta sobre horário precisa preservar a informação da situação.\nObjetivo: Trocar informações sobre a rotina em trocas cotidianas simples e situações previsíveis.",
              "prompt": "Repita a frase em espanhol. Confira a transcrição antes de confirmar.\nNormalmente ceno a las ocho con mi familia.",
              "reference": "Normalmente ceno a las ocho con mi familia.",
              "speakText": "Normalmente ceno a las ocho con mi familia.",
              "accepted": [
                "Normalmente ceno a las ocho con mi familia."
              ]
            }
          ]
        },
        {
          "id": "es-a2-01:1",
          "title": "Lição 2",
          "kind": "lesson",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Estudo e cultura",
              "locale": "es-ES",
              "explanation": "O presente simples descreve hábitos. Siempre, normalmente e a veces indicam frequência. Uma resposta sobre horário precisa preservar a informação da situação.\nObjetivo: Trocar informações sobre a rotina em trocas cotidianas simples e situações previsíveis.",
              "prompt": "Leia a situação em espanhol.\nLos lunes estudiamos a las seis en la biblioteca.\nA que horas o grupo estuda na segunda?",
              "reference": "a las seis",
              "accepted": [
                "a las seis"
              ],
              "options": [
                "a las ocho",
                "a las seis",
                "a las nueve",
                "a las siete"
              ],
              "correctIndex": 1
            },
            {
              "kind": "LISTEN",
              "context": "Trabalho e colaboração",
              "locale": "es-AR",
              "explanation": "O presente simples descreve hábitos. Siempre, normalmente e a veces indicam frequência. Uma resposta sobre horário precisa preservar a informação da situação.\nObjetivo: Trocar informações sobre a rotina em trocas cotidianas simples e situações previsíveis.",
              "prompt": "Situação: Trabalho e colaboração. Ouça. Qual alternativa descreve a intenção comunicativa principal?",
              "reference": "Cada mañana reviso el correo a las nueve.",
              "speakText": "Cada mañana reviso el correo a las nueve.",
              "accepted": [
                "Descrever uma atividade habitual."
              ],
              "options": [
                "Confirmar uma reserva futura.",
                "Expressar uma hipótese sobre o passado.",
                "Descrever uma atividade habitual.",
                "Pedir desculpas por uma interrupção."
              ],
              "correctIndex": 2
            },
            {
              "kind": "GAP",
              "context": "Viagem e serviços",
              "locale": "es-CO",
              "explanation": "O presente simples descreve hábitos. Siempre, normalmente e a veces indicam frequência. Uma resposta sobre horário precisa preservar a informação da situação.\nObjetivo: Trocar informações sobre a rotina em trocas cotidianas simples e situações previsíveis.",
              "prompt": "Complete com UMA expressão do banco, preservando a concordância e o sentido. Pista de informação: a las siete. Banco: ceno · estudiamos · reviso · salgo · abrimos\nSiempre ____ del hotel a las siete para caminar.",
              "reference": "Siempre salgo del hotel a las siete para caminar.",
              "accepted": [
                "salgo"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Conversa e convivência",
              "locale": "es-MX",
              "explanation": "O presente simples descreve hábitos. Siempre, normalmente e a veces indicam frequência. Uma resposta sobre horário precisa preservar a informação da situação.\nObjetivo: Trocar informações sobre a rotina em trocas cotidianas simples e situações previsíveis.",
              "prompt": "Copie do texto apenas a expressão em espanhol que contém a informação solicitada. Não acrescente outras informações.\nNormalmente ceno a las ocho con mi familia.\nA que horas a pessoa costuma jantar?",
              "reference": "a las ocho",
              "accepted": [
                "a las ocho"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Estudo e cultura",
              "locale": "es-ES",
              "explanation": "O presente simples descreve hábitos. Siempre, normalmente e a veces indicam frequência. Uma resposta sobre horário precisa preservar a informação da situação.\nObjetivo: Trocar informações sobre a rotina em trocas cotidianas simples e situações previsíveis.",
              "prompt": "Repita a frase em espanhol. Confira a transcrição antes de confirmar.\nLos lunes estudiamos a las seis en la biblioteca.",
              "reference": "Los lunes estudiamos a las seis en la biblioteca.",
              "speakText": "Los lunes estudiamos a las seis en la biblioteca.",
              "accepted": [
                "Los lunes estudiamos a las seis en la biblioteca."
              ]
            }
          ]
        },
        {
          "id": "es-a2-01:2",
          "title": "Lição 3",
          "kind": "lesson",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Trabalho e colaboração",
              "locale": "es-AR",
              "explanation": "O presente simples descreve hábitos. Siempre, normalmente e a veces indicam frequência. Uma resposta sobre horário precisa preservar a informação da situação.\nObjetivo: Trocar informações sobre a rotina em trocas cotidianas simples e situações previsíveis.",
              "prompt": "Leia a situação em espanhol.\nCada mañana reviso el correo a las nueve.\nA que horas a pessoa revisa o correio?",
              "reference": "a las nueve",
              "accepted": [
                "a las nueve"
              ],
              "options": [
                "a las ocho",
                "a las seis",
                "a las nueve",
                "a las siete"
              ],
              "correctIndex": 2
            },
            {
              "kind": "LISTEN",
              "context": "Viagem e serviços",
              "locale": "es-CO",
              "explanation": "O presente simples descreve hábitos. Siempre, normalmente e a veces indicam frequência. Uma resposta sobre horário precisa preservar a informação da situação.\nObjetivo: Trocar informações sobre a rotina em trocas cotidianas simples e situações previsíveis.",
              "prompt": "Situação: Viagem e serviços. Ouça. Qual alternativa descreve a intenção comunicativa principal?",
              "reference": "Siempre salgo del hotel a las siete para caminar.",
              "speakText": "Siempre salgo del hotel a las siete para caminar.",
              "accepted": [
                "Descrever uma atividade habitual."
              ],
              "options": [
                "Confirmar uma reserva futura.",
                "Expressar uma hipótese sobre o passado.",
                "Pedir desculpas por uma interrupção.",
                "Descrever uma atividade habitual."
              ],
              "correctIndex": 3
            },
            {
              "kind": "GAP",
              "context": "Conversa e convivência",
              "locale": "es-MX",
              "explanation": "O presente simples descreve hábitos. Siempre, normalmente e a veces indicam frequência. Uma resposta sobre horário precisa preservar a informação da situação.\nObjetivo: Trocar informações sobre a rotina em trocas cotidianas simples e situações previsíveis.",
              "prompt": "Complete com UMA expressão do banco, preservando a concordância e o sentido. Pista de informação: a las ocho. Banco: ceno · estudiamos · reviso · salgo · abrimos\nNormalmente ____ a las ocho con mi familia.",
              "reference": "Normalmente ceno a las ocho con mi familia.",
              "accepted": [
                "ceno"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Estudo e cultura",
              "locale": "es-ES",
              "explanation": "O presente simples descreve hábitos. Siempre, normalmente e a veces indicam frequência. Uma resposta sobre horário precisa preservar a informação da situação.\nObjetivo: Trocar informações sobre a rotina em trocas cotidianas simples e situações previsíveis.",
              "prompt": "Copie do texto apenas a expressão em espanhol que contém a informação solicitada. Não acrescente outras informações.\nLos lunes estudiamos a las seis en la biblioteca.\nA que horas o grupo estuda na segunda?",
              "reference": "a las seis",
              "accepted": [
                "a las seis"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Trabalho e colaboração",
              "locale": "es-AR",
              "explanation": "O presente simples descreve hábitos. Siempre, normalmente e a veces indicam frequência. Uma resposta sobre horário precisa preservar a informação da situação.\nObjetivo: Trocar informações sobre a rotina em trocas cotidianas simples e situações previsíveis.",
              "prompt": "Repita a frase em espanhol. Confira a transcrição antes de confirmar.\nCada mañana reviso el correo a las nueve.",
              "reference": "Cada mañana reviso el correo a las nueve.",
              "speakText": "Cada mañana reviso el correo a las nueve.",
              "accepted": [
                "Cada mañana reviso el correo a las nueve."
              ]
            }
          ]
        },
        {
          "id": "es-a2-01:3",
          "title": "Lição 4",
          "kind": "lesson",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Viagem e serviços",
              "locale": "es-CO",
              "explanation": "O presente simples descreve hábitos. Siempre, normalmente e a veces indicam frequência. Uma resposta sobre horário precisa preservar a informação da situação.\nObjetivo: Trocar informações sobre a rotina em trocas cotidianas simples e situações previsíveis.",
              "prompt": "Leia a situação em espanhol.\nSiempre salgo del hotel a las siete para caminar.\nA que horas a pessoa sai do hotel?",
              "reference": "a las siete",
              "accepted": [
                "a las siete"
              ],
              "options": [
                "a las ocho",
                "a las seis",
                "a las nueve",
                "a las siete"
              ],
              "correctIndex": 3
            },
            {
              "kind": "LISTEN",
              "context": "Conversa e convivência",
              "locale": "es-MX",
              "explanation": "O presente simples descreve hábitos. Siempre, normalmente e a veces indicam frequência. Uma resposta sobre horário precisa preservar a informação da situação.\nObjetivo: Trocar informações sobre a rotina em trocas cotidianas simples e situações previsíveis.",
              "prompt": "Situação: Conversa e convivência. Ouça. Qual alternativa descreve a intenção comunicativa principal?",
              "reference": "Normalmente ceno a las ocho con mi familia.",
              "speakText": "Normalmente ceno a las ocho con mi familia.",
              "accepted": [
                "Descrever uma atividade habitual."
              ],
              "options": [
                "Descrever uma atividade habitual.",
                "Confirmar uma reserva futura.",
                "Expressar uma hipótese sobre o passado.",
                "Pedir desculpas por uma interrupção."
              ],
              "correctIndex": 0
            },
            {
              "kind": "GAP",
              "context": "Estudo e cultura",
              "locale": "es-ES",
              "explanation": "O presente simples descreve hábitos. Siempre, normalmente e a veces indicam frequência. Uma resposta sobre horário precisa preservar a informação da situação.\nObjetivo: Trocar informações sobre a rotina em trocas cotidianas simples e situações previsíveis.",
              "prompt": "Complete com UMA expressão do banco, preservando a concordância e o sentido. Pista de informação: a las seis. Banco: ceno · estudiamos · reviso · salgo · abrimos\nLos lunes ____ a las seis en la biblioteca.",
              "reference": "Los lunes estudiamos a las seis en la biblioteca.",
              "accepted": [
                "estudiamos"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Trabalho e colaboração",
              "locale": "es-AR",
              "explanation": "O presente simples descreve hábitos. Siempre, normalmente e a veces indicam frequência. Uma resposta sobre horário precisa preservar a informação da situação.\nObjetivo: Trocar informações sobre a rotina em trocas cotidianas simples e situações previsíveis.",
              "prompt": "Copie do texto apenas a expressão em espanhol que contém a informação solicitada. Não acrescente outras informações.\nCada mañana reviso el correo a las nueve.\nA que horas a pessoa revisa o correio?",
              "reference": "a las nueve",
              "accepted": [
                "a las nueve"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Viagem e serviços",
              "locale": "es-CO",
              "explanation": "O presente simples descreve hábitos. Siempre, normalmente e a veces indicam frequência. Uma resposta sobre horário precisa preservar a informação da situação.\nObjetivo: Trocar informações sobre a rotina em trocas cotidianas simples e situações previsíveis.",
              "prompt": "Repita a frase em espanhol. Confira a transcrição antes de confirmar.\nSiempre salgo del hotel a las siete para caminar.",
              "reference": "Siempre salgo del hotel a las siete para caminar.",
              "speakText": "Siempre salgo del hotel a las siete para caminar.",
              "accepted": [
                "Siempre salgo del hotel a las siete para caminar."
              ]
            }
          ]
        },
        {
          "id": "es-a2-01:4",
          "title": "Checkpoint",
          "kind": "checkpoint",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Organização de uma atividade",
              "locale": "es-ES",
              "explanation": "O presente simples descreve hábitos. Siempre, normalmente e a veces indicam frequência. Uma resposta sobre horário precisa preservar a informação da situação.\nObjetivo: Trocar informações sobre a rotina em trocas cotidianas simples e situações previsíveis.",
              "prompt": "Leia a situação em espanhol.\nLos sábados abrimos el taller a las diez.\nA que horas o local abre no sábado?",
              "reference": "a las diez",
              "accepted": [
                "a las diez"
              ],
              "options": [
                "a las diez",
                "a las ocho",
                "a las seis",
                "a las nueve"
              ],
              "correctIndex": 0
            },
            {
              "kind": "LISTEN",
              "context": "Organização de uma atividade",
              "locale": "es-ES",
              "explanation": "O presente simples descreve hábitos. Siempre, normalmente e a veces indicam frequência. Uma resposta sobre horário precisa preservar a informação da situação.\nObjetivo: Trocar informações sobre a rotina em trocas cotidianas simples e situações previsíveis.",
              "prompt": "Situação: Organização de uma atividade. Ouça. Qual alternativa descreve a intenção comunicativa principal?",
              "reference": "Los sábados abrimos el taller a las diez.",
              "speakText": "Los sábados abrimos el taller a las diez.",
              "accepted": [
                "Descrever uma atividade habitual."
              ],
              "options": [
                "Confirmar uma reserva futura.",
                "Descrever uma atividade habitual.",
                "Expressar uma hipótese sobre o passado.",
                "Pedir desculpas por uma interrupção."
              ],
              "correctIndex": 1
            },
            {
              "kind": "GAP",
              "context": "Organização de uma atividade",
              "locale": "es-ES",
              "explanation": "O presente simples descreve hábitos. Siempre, normalmente e a veces indicam frequência. Uma resposta sobre horário precisa preservar a informação da situação.\nObjetivo: Trocar informações sobre a rotina em trocas cotidianas simples e situações previsíveis.",
              "prompt": "Complete com UMA expressão do banco, preservando a concordância e o sentido. Pista de informação: a las diez. Banco: ceno · estudiamos · reviso · salgo · abrimos\nLos sábados ____ el taller a las diez.",
              "reference": "Los sábados abrimos el taller a las diez.",
              "accepted": [
                "abrimos"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Organização de uma atividade",
              "locale": "es-ES",
              "explanation": "O presente simples descreve hábitos. Siempre, normalmente e a veces indicam frequência. Uma resposta sobre horário precisa preservar a informação da situação.\nObjetivo: Trocar informações sobre a rotina em trocas cotidianas simples e situações previsíveis.",
              "prompt": "Copie do texto apenas a expressão em espanhol que contém a informação solicitada. Não acrescente outras informações.\nLos sábados abrimos el taller a las diez.\nA que horas o local abre no sábado?",
              "reference": "a las diez",
              "accepted": [
                "a las diez"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Organização de uma atividade",
              "locale": "es-ES",
              "explanation": "O presente simples descreve hábitos. Siempre, normalmente e a veces indicam frequência. Uma resposta sobre horário precisa preservar a informação da situação.\nObjetivo: Trocar informações sobre a rotina em trocas cotidianas simples e situações previsíveis.",
              "prompt": "Repita a frase em espanhol. Confira a transcrição antes de confirmar.\nLos sábados abrimos el taller a las diez.",
              "reference": "Los sábados abrimos el taller a las diez.",
              "speakText": "Los sábados abrimos el taller a las diez.",
              "accepted": [
                "Los sábados abrimos el taller a las diez."
              ]
            }
          ]
        }
      ]
    },
    "B1": {
      "id": "es-b1-01",
      "title": "Narrar uma sequência de acontecimentos",
      "objective": "Narrar uma sequência de acontecimentos conectando informações sobre situações familiares e explicando relações relevantes.",
      "steps": [
        {
          "id": "es-b1-01:0",
          "title": "Lição 1",
          "kind": "lesson",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Conversa e convivência",
              "locale": "es-MX",
              "explanation": "Use primeiro um marco temporal e depois conectores como después e finalmente. O pretérito descreve os acontecimentos; a ordem do relato deve conservar a sequência dos fatos.\nObjetivo: Narrar uma sequência de acontecimentos conectando informações sobre situações familiares e explicando relações relevantes.",
              "prompt": "Leia a situação em espanhol.\nLa persona cuenta a alguien que no estuvo presente cómo se desarrolló una actividad. El relato distingue el comienzo y el resultado. No se trata de un horario habitual, sino de un episodio ya terminado. El oyente necesita reconstruir la secuencia sin confundir lo que ocurrió antes con lo que pasó después. Primero buscamos los ingredientes; después preparamos las tortillas.\nO que foi preparado depois da compra?",
              "reference": "las tortillas",
              "accepted": [
                "las tortillas"
              ],
              "options": [
                "las tortillas",
                "el archivo",
                "el informe",
                "el barrio"
              ],
              "correctIndex": 0
            },
            {
              "kind": "LISTEN",
              "context": "Estudo e cultura",
              "locale": "es-ES",
              "explanation": "Use primeiro um marco temporal e depois conectores como después e finalmente. O pretérito descreve os acontecimentos; a ordem do relato deve conservar a sequência dos fatos.\nObjetivo: Narrar uma sequência de acontecimentos conectando informações sobre situações familiares e explicando relações relevantes.",
              "prompt": "Situação: Estudo e cultura. Ouça. Qual alternativa descreve a intenção comunicativa principal?",
              "reference": "La persona cuenta a alguien que no estuvo presente cómo se desarrolló una actividad. El relato distingue el comienzo y el resultado. No se trata de un horario habitual, sino de un episodio ya terminado. El oyente necesita reconstruir la secuencia sin confundir lo que ocurrió antes con lo que pasó después. Primero leímos el relato; después visitamos el archivo del escritor.",
              "speakText": "La persona cuenta a alguien que no estuvo presente cómo se desarrolló una actividad. El relato distingue el comienzo y el resultado. No se trata de un horario habitual, sino de un episodio ya terminado. El oyente necesita reconstruir la secuencia sin confundir lo que ocurrió antes con lo que pasó después. Primero leímos el relato; después visitamos el archivo del escritor.",
              "accepted": [
                "Contar ações concluídas em sequência."
              ],
              "options": [
                "Prometer uma mudança futura.",
                "Contar ações concluídas em sequência.",
                "Pedir uma autorização.",
                "Definir uma regra geral."
              ],
              "correctIndex": 1
            },
            {
              "kind": "GAP",
              "context": "Trabalho e colaboração",
              "locale": "es-AR",
              "explanation": "Use primeiro um marco temporal e depois conectores como después e finalmente. O pretérito descreve os acontecimentos; a ordem do relato deve conservar a sequência dos fatos.\nObjetivo: Narrar uma sequência de acontecimentos conectando informações sobre situações familiares e explicando relações relevantes.",
              "prompt": "Complete com UMA expressão do banco, preservando a concordância e o sentido. Pista de informação: el informe. Banco: después\nPrimero comprobamos los datos; ____ publicamos el informe.",
              "reference": "Primero comprobamos los datos; después publicamos el informe.",
              "accepted": [
                "después"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Viagem e serviços",
              "locale": "es-CO",
              "explanation": "Use primeiro um marco temporal e depois conectores como después e finalmente. O pretérito descreve os acontecimentos; a ordem do relato deve conservar a sequência dos fatos.\nObjetivo: Narrar uma sequência de acontecimentos conectando informações sobre situações familiares e explicando relações relevantes.",
              "prompt": "Copie do texto apenas a expressão em espanhol que contém a informação solicitada. Não acrescente outras informações.\nLa persona cuenta a alguien que no estuvo presente cómo se desarrolló una actividad. El relato distingue el comienzo y el resultado. No se trata de un horario habitual, sino de un episodio ya terminado. El oyente necesita reconstruir la secuencia sin confundir lo que ocurrió antes con lo que pasó después. Primero dejamos las maletas; después recorrimos el barrio.\nO que foi percorrido depois de deixar as malas?",
              "reference": "el barrio",
              "accepted": [
                "el barrio"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Conversa e convivência",
              "locale": "es-MX",
              "explanation": "Use primeiro um marco temporal e depois conectores como después e finalmente. O pretérito descreve os acontecimentos; a ordem do relato deve conservar a sequência dos fatos.\nObjetivo: Narrar uma sequência de acontecimentos conectando informações sobre situações familiares e explicando relações relevantes.",
              "prompt": "Repita a frase em espanhol. Confira a transcrição antes de confirmar.\nPrimero buscamos los ingredientes; después preparamos las tortillas.",
              "reference": "Primero buscamos los ingredientes; después preparamos las tortillas.",
              "speakText": "Primero buscamos los ingredientes; después preparamos las tortillas.",
              "accepted": [
                "Primero buscamos los ingredientes; después preparamos las tortillas."
              ]
            }
          ]
        },
        {
          "id": "es-b1-01:1",
          "title": "Lição 2",
          "kind": "lesson",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Estudo e cultura",
              "locale": "es-ES",
              "explanation": "Use primeiro um marco temporal e depois conectores como después e finalmente. O pretérito descreve os acontecimentos; a ordem do relato deve conservar a sequência dos fatos.\nObjetivo: Narrar uma sequência de acontecimentos conectando informações sobre situações familiares e explicando relações relevantes.",
              "prompt": "Leia a situação em espanhol.\nLa persona cuenta a alguien que no estuvo presente cómo se desarrolló una actividad. El relato distingue el comienzo y el resultado. No se trata de un horario habitual, sino de un episodio ya terminado. El oyente necesita reconstruir la secuencia sin confundir lo que ocurrió antes con lo que pasó después. Primero leímos el relato; después visitamos el archivo del escritor.\nQual lugar foi visitado depois da leitura?",
              "reference": "el archivo",
              "accepted": [
                "el archivo"
              ],
              "options": [
                "las tortillas",
                "el archivo",
                "el informe",
                "el barrio"
              ],
              "correctIndex": 1
            },
            {
              "kind": "LISTEN",
              "context": "Trabalho e colaboração",
              "locale": "es-AR",
              "explanation": "Use primeiro um marco temporal e depois conectores como después e finalmente. O pretérito descreve os acontecimentos; a ordem do relato deve conservar a sequência dos fatos.\nObjetivo: Narrar uma sequência de acontecimentos conectando informações sobre situações familiares e explicando relações relevantes.",
              "prompt": "Situação: Trabalho e colaboração. Ouça. Qual alternativa descreve a intenção comunicativa principal?",
              "reference": "La persona cuenta a alguien que no estuvo presente cómo se desarrolló una actividad. El relato distingue el comienzo y el resultado. No se trata de un horario habitual, sino de un episodio ya terminado. El oyente necesita reconstruir la secuencia sin confundir lo que ocurrió antes con lo que pasó después. Primero comprobamos los datos; después publicamos el informe.",
              "speakText": "La persona cuenta a alguien que no estuvo presente cómo se desarrolló una actividad. El relato distingue el comienzo y el resultado. No se trata de un horario habitual, sino de un episodio ya terminado. El oyente necesita reconstruir la secuencia sin confundir lo que ocurrió antes con lo que pasó después. Primero comprobamos los datos; después publicamos el informe.",
              "accepted": [
                "Contar ações concluídas em sequência."
              ],
              "options": [
                "Prometer uma mudança futura.",
                "Pedir uma autorização.",
                "Contar ações concluídas em sequência.",
                "Definir uma regra geral."
              ],
              "correctIndex": 2
            },
            {
              "kind": "GAP",
              "context": "Viagem e serviços",
              "locale": "es-CO",
              "explanation": "Use primeiro um marco temporal e depois conectores como después e finalmente. O pretérito descreve os acontecimentos; a ordem do relato deve conservar a sequência dos fatos.\nObjetivo: Narrar uma sequência de acontecimentos conectando informações sobre situações familiares e explicando relações relevantes.",
              "prompt": "Complete com UMA expressão do banco, preservando a concordância e o sentido. Pista de informação: el barrio. Banco: después\nPrimero dejamos las maletas; ____ recorrimos el barrio.",
              "reference": "Primero dejamos las maletas; después recorrimos el barrio.",
              "accepted": [
                "después"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Conversa e convivência",
              "locale": "es-MX",
              "explanation": "Use primeiro um marco temporal e depois conectores como después e finalmente. O pretérito descreve os acontecimentos; a ordem do relato deve conservar a sequência dos fatos.\nObjetivo: Narrar uma sequência de acontecimentos conectando informações sobre situações familiares e explicando relações relevantes.",
              "prompt": "Copie do texto apenas a expressão em espanhol que contém a informação solicitada. Não acrescente outras informações.\nLa persona cuenta a alguien que no estuvo presente cómo se desarrolló una actividad. El relato distingue el comienzo y el resultado. No se trata de un horario habitual, sino de un episodio ya terminado. El oyente necesita reconstruir la secuencia sin confundir lo que ocurrió antes con lo que pasó después. Primero buscamos los ingredientes; después preparamos las tortillas.\nO que foi preparado depois da compra?",
              "reference": "las tortillas",
              "accepted": [
                "las tortillas"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Estudo e cultura",
              "locale": "es-ES",
              "explanation": "Use primeiro um marco temporal e depois conectores como después e finalmente. O pretérito descreve os acontecimentos; a ordem do relato deve conservar a sequência dos fatos.\nObjetivo: Narrar uma sequência de acontecimentos conectando informações sobre situações familiares e explicando relações relevantes.",
              "prompt": "Repita a frase em espanhol. Confira a transcrição antes de confirmar.\nPrimero leímos el relato; después visitamos el archivo del escritor.",
              "reference": "Primero leímos el relato; después visitamos el archivo del escritor.",
              "speakText": "Primero leímos el relato; después visitamos el archivo del escritor.",
              "accepted": [
                "Primero leímos el relato; después visitamos el archivo del escritor."
              ]
            }
          ]
        },
        {
          "id": "es-b1-01:2",
          "title": "Lição 3",
          "kind": "lesson",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Trabalho e colaboração",
              "locale": "es-AR",
              "explanation": "Use primeiro um marco temporal e depois conectores como después e finalmente. O pretérito descreve os acontecimentos; a ordem do relato deve conservar a sequência dos fatos.\nObjetivo: Narrar uma sequência de acontecimentos conectando informações sobre situações familiares e explicando relações relevantes.",
              "prompt": "Leia a situação em espanhol.\nLa persona cuenta a alguien que no estuvo presente cómo se desarrolló una actividad. El relato distingue el comienzo y el resultado. No se trata de un horario habitual, sino de un episodio ya terminado. El oyente necesita reconstruir la secuencia sin confundir lo que ocurrió antes con lo que pasó después. Primero comprobamos los datos; después publicamos el informe.\nO que foi publicado ao final?",
              "reference": "el informe",
              "accepted": [
                "el informe"
              ],
              "options": [
                "las tortillas",
                "el archivo",
                "el informe",
                "el barrio"
              ],
              "correctIndex": 2
            },
            {
              "kind": "LISTEN",
              "context": "Viagem e serviços",
              "locale": "es-CO",
              "explanation": "Use primeiro um marco temporal e depois conectores como después e finalmente. O pretérito descreve os acontecimentos; a ordem do relato deve conservar a sequência dos fatos.\nObjetivo: Narrar uma sequência de acontecimentos conectando informações sobre situações familiares e explicando relações relevantes.",
              "prompt": "Situação: Viagem e serviços. Ouça. Qual alternativa descreve a intenção comunicativa principal?",
              "reference": "La persona cuenta a alguien que no estuvo presente cómo se desarrolló una actividad. El relato distingue el comienzo y el resultado. No se trata de un horario habitual, sino de un episodio ya terminado. El oyente necesita reconstruir la secuencia sin confundir lo que ocurrió antes con lo que pasó después. Primero dejamos las maletas; después recorrimos el barrio.",
              "speakText": "La persona cuenta a alguien que no estuvo presente cómo se desarrolló una actividad. El relato distingue el comienzo y el resultado. No se trata de un horario habitual, sino de un episodio ya terminado. El oyente necesita reconstruir la secuencia sin confundir lo que ocurrió antes con lo que pasó después. Primero dejamos las maletas; después recorrimos el barrio.",
              "accepted": [
                "Contar ações concluídas em sequência."
              ],
              "options": [
                "Prometer uma mudança futura.",
                "Pedir uma autorização.",
                "Definir uma regra geral.",
                "Contar ações concluídas em sequência."
              ],
              "correctIndex": 3
            },
            {
              "kind": "GAP",
              "context": "Conversa e convivência",
              "locale": "es-MX",
              "explanation": "Use primeiro um marco temporal e depois conectores como después e finalmente. O pretérito descreve os acontecimentos; a ordem do relato deve conservar a sequência dos fatos.\nObjetivo: Narrar uma sequência de acontecimentos conectando informações sobre situações familiares e explicando relações relevantes.",
              "prompt": "Complete com UMA expressão do banco, preservando a concordância e o sentido. Pista de informação: las tortillas. Banco: después\nPrimero buscamos los ingredientes; ____ preparamos las tortillas.",
              "reference": "Primero buscamos los ingredientes; después preparamos las tortillas.",
              "accepted": [
                "después"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Estudo e cultura",
              "locale": "es-ES",
              "explanation": "Use primeiro um marco temporal e depois conectores como después e finalmente. O pretérito descreve os acontecimentos; a ordem do relato deve conservar a sequência dos fatos.\nObjetivo: Narrar uma sequência de acontecimentos conectando informações sobre situações familiares e explicando relações relevantes.",
              "prompt": "Copie do texto apenas a expressão em espanhol que contém a informação solicitada. Não acrescente outras informações.\nLa persona cuenta a alguien que no estuvo presente cómo se desarrolló una actividad. El relato distingue el comienzo y el resultado. No se trata de un horario habitual, sino de un episodio ya terminado. El oyente necesita reconstruir la secuencia sin confundir lo que ocurrió antes con lo que pasó después. Primero leímos el relato; después visitamos el archivo del escritor.\nQual lugar foi visitado depois da leitura?",
              "reference": "el archivo",
              "accepted": [
                "el archivo"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Trabalho e colaboração",
              "locale": "es-AR",
              "explanation": "Use primeiro um marco temporal e depois conectores como después e finalmente. O pretérito descreve os acontecimentos; a ordem do relato deve conservar a sequência dos fatos.\nObjetivo: Narrar uma sequência de acontecimentos conectando informações sobre situações familiares e explicando relações relevantes.",
              "prompt": "Repita a frase em espanhol. Confira a transcrição antes de confirmar.\nPrimero comprobamos los datos; después publicamos el informe.",
              "reference": "Primero comprobamos los datos; después publicamos el informe.",
              "speakText": "Primero comprobamos los datos; después publicamos el informe.",
              "accepted": [
                "Primero comprobamos los datos; después publicamos el informe."
              ]
            }
          ]
        },
        {
          "id": "es-b1-01:3",
          "title": "Lição 4",
          "kind": "lesson",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Viagem e serviços",
              "locale": "es-CO",
              "explanation": "Use primeiro um marco temporal e depois conectores como después e finalmente. O pretérito descreve os acontecimentos; a ordem do relato deve conservar a sequência dos fatos.\nObjetivo: Narrar uma sequência de acontecimentos conectando informações sobre situações familiares e explicando relações relevantes.",
              "prompt": "Leia a situação em espanhol.\nLa persona cuenta a alguien que no estuvo presente cómo se desarrolló una actividad. El relato distingue el comienzo y el resultado. No se trata de un horario habitual, sino de un episodio ya terminado. El oyente necesita reconstruir la secuencia sin confundir lo que ocurrió antes con lo que pasó después. Primero dejamos las maletas; después recorrimos el barrio.\nO que foi percorrido depois de deixar as malas?",
              "reference": "el barrio",
              "accepted": [
                "el barrio"
              ],
              "options": [
                "las tortillas",
                "el archivo",
                "el informe",
                "el barrio"
              ],
              "correctIndex": 3
            },
            {
              "kind": "LISTEN",
              "context": "Conversa e convivência",
              "locale": "es-MX",
              "explanation": "Use primeiro um marco temporal e depois conectores como después e finalmente. O pretérito descreve os acontecimentos; a ordem do relato deve conservar a sequência dos fatos.\nObjetivo: Narrar uma sequência de acontecimentos conectando informações sobre situações familiares e explicando relações relevantes.",
              "prompt": "Situação: Conversa e convivência. Ouça. Qual alternativa descreve a intenção comunicativa principal?",
              "reference": "La persona cuenta a alguien que no estuvo presente cómo se desarrolló una actividad. El relato distingue el comienzo y el resultado. No se trata de un horario habitual, sino de un episodio ya terminado. El oyente necesita reconstruir la secuencia sin confundir lo que ocurrió antes con lo que pasó después. Primero buscamos los ingredientes; después preparamos las tortillas.",
              "speakText": "La persona cuenta a alguien que no estuvo presente cómo se desarrolló una actividad. El relato distingue el comienzo y el resultado. No se trata de un horario habitual, sino de un episodio ya terminado. El oyente necesita reconstruir la secuencia sin confundir lo que ocurrió antes con lo que pasó después. Primero buscamos los ingredientes; después preparamos las tortillas.",
              "accepted": [
                "Contar ações concluídas em sequência."
              ],
              "options": [
                "Contar ações concluídas em sequência.",
                "Prometer uma mudança futura.",
                "Pedir uma autorização.",
                "Definir uma regra geral."
              ],
              "correctIndex": 0
            },
            {
              "kind": "GAP",
              "context": "Estudo e cultura",
              "locale": "es-ES",
              "explanation": "Use primeiro um marco temporal e depois conectores como después e finalmente. O pretérito descreve os acontecimentos; a ordem do relato deve conservar a sequência dos fatos.\nObjetivo: Narrar uma sequência de acontecimentos conectando informações sobre situações familiares e explicando relações relevantes.",
              "prompt": "Complete com UMA expressão do banco, preservando a concordância e o sentido. Pista de informação: el archivo. Banco: después\nPrimero leímos el relato; ____ visitamos el archivo del escritor.",
              "reference": "Primero leímos el relato; después visitamos el archivo del escritor.",
              "accepted": [
                "después"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Trabalho e colaboração",
              "locale": "es-AR",
              "explanation": "Use primeiro um marco temporal e depois conectores como después e finalmente. O pretérito descreve os acontecimentos; a ordem do relato deve conservar a sequência dos fatos.\nObjetivo: Narrar uma sequência de acontecimentos conectando informações sobre situações familiares e explicando relações relevantes.",
              "prompt": "Copie do texto apenas a expressão em espanhol que contém a informação solicitada. Não acrescente outras informações.\nLa persona cuenta a alguien que no estuvo presente cómo se desarrolló una actividad. El relato distingue el comienzo y el resultado. No se trata de un horario habitual, sino de un episodio ya terminado. El oyente necesita reconstruir la secuencia sin confundir lo que ocurrió antes con lo que pasó después. Primero comprobamos los datos; después publicamos el informe.\nO que foi publicado ao final?",
              "reference": "el informe",
              "accepted": [
                "el informe"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Viagem e serviços",
              "locale": "es-CO",
              "explanation": "Use primeiro um marco temporal e depois conectores como después e finalmente. O pretérito descreve os acontecimentos; a ordem do relato deve conservar a sequência dos fatos.\nObjetivo: Narrar uma sequência de acontecimentos conectando informações sobre situações familiares e explicando relações relevantes.",
              "prompt": "Repita a frase em espanhol. Confira a transcrição antes de confirmar.\nPrimero dejamos las maletas; después recorrimos el barrio.",
              "reference": "Primero dejamos las maletas; después recorrimos el barrio.",
              "speakText": "Primero dejamos las maletas; después recorrimos el barrio.",
              "accepted": [
                "Primero dejamos las maletas; después recorrimos el barrio."
              ]
            }
          ]
        },
        {
          "id": "es-b1-01:4",
          "title": "Checkpoint",
          "kind": "checkpoint",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Organização de uma atividade",
              "locale": "es-ES",
              "explanation": "Use primeiro um marco temporal e depois conectores como después e finalmente. O pretérito descreve os acontecimentos; a ordem do relato deve conservar a sequência dos fatos.\nObjetivo: Narrar uma sequência de acontecimentos conectando informações sobre situações familiares e explicando relações relevantes.",
              "prompt": "Leia a situação em espanhol.\nLa persona cuenta a alguien que no estuvo presente cómo se desarrolló una actividad. El relato distingue el comienzo y el resultado. No se trata de un horario habitual, sino de un episodio ya terminado. El oyente necesita reconstruir la secuencia sin confundir lo que ocurrió antes con lo que pasó después. Primero montamos las mesas; después abrimos la exposición.\nO que foi aberto depois da montagem?",
              "reference": "la exposición",
              "accepted": [
                "la exposición"
              ],
              "options": [
                "la exposición",
                "las tortillas",
                "el archivo",
                "el informe"
              ],
              "correctIndex": 0
            },
            {
              "kind": "LISTEN",
              "context": "Organização de uma atividade",
              "locale": "es-ES",
              "explanation": "Use primeiro um marco temporal e depois conectores como después e finalmente. O pretérito descreve os acontecimentos; a ordem do relato deve conservar a sequência dos fatos.\nObjetivo: Narrar uma sequência de acontecimentos conectando informações sobre situações familiares e explicando relações relevantes.",
              "prompt": "Situação: Organização de uma atividade. Ouça. Qual alternativa descreve a intenção comunicativa principal?",
              "reference": "La persona cuenta a alguien que no estuvo presente cómo se desarrolló una actividad. El relato distingue el comienzo y el resultado. No se trata de un horario habitual, sino de un episodio ya terminado. El oyente necesita reconstruir la secuencia sin confundir lo que ocurrió antes con lo que pasó después. Primero montamos las mesas; después abrimos la exposición.",
              "speakText": "La persona cuenta a alguien que no estuvo presente cómo se desarrolló una actividad. El relato distingue el comienzo y el resultado. No se trata de un horario habitual, sino de un episodio ya terminado. El oyente necesita reconstruir la secuencia sin confundir lo que ocurrió antes con lo que pasó después. Primero montamos las mesas; después abrimos la exposición.",
              "accepted": [
                "Contar ações concluídas em sequência."
              ],
              "options": [
                "Prometer uma mudança futura.",
                "Contar ações concluídas em sequência.",
                "Pedir uma autorização.",
                "Definir uma regra geral."
              ],
              "correctIndex": 1
            },
            {
              "kind": "GAP",
              "context": "Organização de uma atividade",
              "locale": "es-ES",
              "explanation": "Use primeiro um marco temporal e depois conectores como después e finalmente. O pretérito descreve os acontecimentos; a ordem do relato deve conservar a sequência dos fatos.\nObjetivo: Narrar uma sequência de acontecimentos conectando informações sobre situações familiares e explicando relações relevantes.",
              "prompt": "Complete com UMA expressão do banco, preservando a concordância e o sentido. Pista de informação: la exposición. Banco: después\nPrimero montamos las mesas; ____ abrimos la exposición.",
              "reference": "Primero montamos las mesas; después abrimos la exposición.",
              "accepted": [
                "después"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Organização de uma atividade",
              "locale": "es-ES",
              "explanation": "Use primeiro um marco temporal e depois conectores como después e finalmente. O pretérito descreve os acontecimentos; a ordem do relato deve conservar a sequência dos fatos.\nObjetivo: Narrar uma sequência de acontecimentos conectando informações sobre situações familiares e explicando relações relevantes.",
              "prompt": "Copie do texto apenas a expressão em espanhol que contém a informação solicitada. Não acrescente outras informações.\nLa persona cuenta a alguien que no estuvo presente cómo se desarrolló una actividad. El relato distingue el comienzo y el resultado. No se trata de un horario habitual, sino de un episodio ya terminado. El oyente necesita reconstruir la secuencia sin confundir lo que ocurrió antes con lo que pasó después. Primero montamos las mesas; después abrimos la exposición.\nO que foi aberto depois da montagem?",
              "reference": "la exposición",
              "accepted": [
                "la exposición"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Organização de uma atividade",
              "locale": "es-ES",
              "explanation": "Use primeiro um marco temporal e depois conectores como después e finalmente. O pretérito descreve os acontecimentos; a ordem do relato deve conservar a sequência dos fatos.\nObjetivo: Narrar uma sequência de acontecimentos conectando informações sobre situações familiares e explicando relações relevantes.",
              "prompt": "Repita a frase em espanhol. Confira a transcrição antes de confirmar.\nPrimero montamos las mesas; después abrimos la exposición.",
              "reference": "Primero montamos las mesas; después abrimos la exposición.",
              "speakText": "Primero montamos las mesas; después abrimos la exposición.",
              "accepted": [
                "Primero montamos las mesas; después abrimos la exposición."
              ]
            }
          ]
        }
      ]
    },
    "B2": {
      "id": "es-b2-01",
      "title": "Distinguir tese, argumento e exemplo",
      "objective": "Distinguir tese, argumento e exemplo distinguindo posições, condições e nuances, com organização clara para o destinatário.",
      "steps": [
        {
          "id": "es-b2-01:0",
          "title": "Lição 1",
          "kind": "lesson",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Conversa e convivência",
              "locale": "es-MX",
              "explanation": "A tese apresenta o que se defende; o argumento sustenta essa posição; o exemplo ilustra sem necessariamente provar uma regra geral. Observe o alcance de cada afirmação.\nObjetivo: Distinguir tese, argumento e exemplo distinguindo posições, condições e nuances, com organização clara para o destinatário.",
              "prompt": "Leia a situação em espanhol.\nEn una mesa de trabajo se comparan propuestas para mejorar una actividad colectiva. Una participante sostiene que la decisión debería basarse en un criterio explícito y no únicamente en la costumbre. Para apoyar su postura, relaciona una razón general con un ejemplo observado. Los demás distinguen entre lo que la experiencia permite afirmar y lo que todavía necesitaría comprobarse. El grupo no busca una frase llamativa, sino una explicación que pueda examinarse. Un caso concreto resulta útil para ilustrar el argumento, aunque por sí solo no demuestra que la misma solución funcione siempre. Defiendo comprar productos de temporada porque suelen ajustarse al presupuesto; por ejemplo, el menú del mes pasado redujo el desperdicio.\nO que o exemplo permite concluir?",
              "reference": "Ele ilustra uma possibilidade favorável, sem demonstrar que funcione sempre.",
              "accepted": [
                "Ele ilustra uma possibilidade favorável, sem demonstrar que funcione sempre."
              ],
              "options": [
                "Ele ilustra uma possibilidade favorável, sem demonstrar que funcione sempre.",
                "Ele comprova que todas as atividades devem usar a mesma regra.",
                "Ele substitui a necessidade de explicar o critério da proposta.",
                "Ele mostra que a proposta já foi adotada definitivamente."
              ],
              "correctIndex": 0
            },
            {
              "kind": "LISTEN",
              "context": "Estudo e cultura",
              "locale": "es-ES",
              "explanation": "A tese apresenta o que se defende; o argumento sustenta essa posição; o exemplo ilustra sem necessariamente provar uma regra geral. Observe o alcance de cada afirmação.\nObjetivo: Distinguir tese, argumento e exemplo distinguindo posições, condições e nuances, com organização clara para o destinatário.",
              "prompt": "Situação: Estudo e cultura. Ouça. Qual alternativa descreve a intenção comunicativa principal?",
              "reference": "En una mesa de trabajo se comparan propuestas para mejorar una actividad colectiva. Una participante sostiene que la decisión debería basarse en un criterio explícito y no únicamente en la costumbre. Para apoyar su postura, relaciona una razón general con un ejemplo observado. Los demás distinguen entre lo que la experiencia permite afirmar y lo que todavía necesitaría comprobarse. El grupo no busca una frase llamativa, sino una explicación que pueda examinarse. Un caso concreto resulta útil para ilustrar el argumento, aunque por sí solo no demuestra que la misma solución funcione siempre. Defiendo alternar lecturas porque amplía las perspectivas; por ejemplo, incluir cuentos de distintas regiones facilitó la comparación de voces.",
              "speakText": "En una mesa de trabajo se comparan propuestas para mejorar una actividad colectiva. Una participante sostiene que la decisión debería basarse en un criterio explícito y no únicamente en la costumbre. Para apoyar su postura, relaciona una razón general con un ejemplo observado. Los demás distinguen entre lo que la experiencia permite afirmar y lo que todavía necesitaría comprobarse. El grupo no busca una frase llamativa, sino una explicación que pueda examinarse. Un caso concreto resulta útil para ilustrar el argumento, aunque por sí solo no demuestra que la misma solución funcione siempre. Defiendo alternar lecturas porque amplía las perspectivas; por ejemplo, incluir cuentos de distintas regiones facilitó la comparación de voces.",
              "accepted": [
                "Sustentar uma proposta por meio de uma razão e um exemplo."
              ],
              "options": [
                "Afirmar que um exemplo isolado prova todos os casos.",
                "Sustentar uma proposta por meio de uma razão e um exemplo.",
                "Retirar a proposta por falta de qualquer justificativa.",
                "Solicitar apenas a repetição de um nome."
              ],
              "correctIndex": 1
            },
            {
              "kind": "GAP",
              "context": "Trabalho e colaboração",
              "locale": "es-AR",
              "explanation": "A tese apresenta o que se defende; o argumento sustenta essa posição; o exemplo ilustra sem necessariamente provar uma regra geral. Observe o alcance de cada afirmação.\nObjetivo: Distinguir tese, argumento e exemplo distinguindo posições, condições e nuances, com organização clara para o destinatário.",
              "prompt": "Complete com UMA expressão do banco, preservando a concordância e o sentido. Pista de informação: comprobar responsabilidades. Banco: porque\nDefiendo documentar los acuerdos ____ evita confusiones; por ejemplo, el acta permitió comprobar quién había aceptado cada tarea.",
              "reference": "Defiendo documentar los acuerdos porque evita confusiones; por ejemplo, el acta permitió comprobar quién había aceptado cada tarea.",
              "accepted": [
                "porque"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Viagem e serviços",
              "locale": "es-CO",
              "explanation": "A tese apresenta o que se defende; o argumento sustenta essa posição; o exemplo ilustra sem necessariamente provar uma regra geral. Observe o alcance de cada afirmação.\nObjetivo: Distinguir tese, argumento e exemplo distinguindo posições, condições e nuances, com organização clara para o destinatário.",
              "prompt": "Copie do texto apenas a expressão em espanhol que contém a informação solicitada. Não acrescente outras informações.\nEn una mesa de trabajo se comparan propuestas para mejorar una actividad colectiva. Una participante sostiene que la decisión debería basarse en un criterio explícito y no únicamente en la costumbre. Para apoyar su postura, relaciona una razón general con un ejemplo observado. Los demás distinguen entre lo que la experiencia permite afirmar y lo que todavía necesitaría comprobarse. El grupo no busca una frase llamativa, sino una explicación que pueda examinarse. Un caso concreto resulta útil para ilustrar el argumento, aunque por sí solo no demuestra que la misma solución funcione siempre. Defiendo comparar itinerarios porque mejora la planificación; por ejemplo, revisar dos rutas permitió evitar una conexión imposible.\nQual problema foi evitado com a comparação?",
              "reference": "una conexión imposible",
              "accepted": [
                "una conexión imposible"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Conversa e convivência",
              "locale": "es-MX",
              "explanation": "A tese apresenta o que se defende; o argumento sustenta essa posição; o exemplo ilustra sem necessariamente provar uma regra geral. Observe o alcance de cada afirmação.\nObjetivo: Distinguir tese, argumento e exemplo distinguindo posições, condições e nuances, com organização clara para o destinatário.",
              "prompt": "Repita a frase em espanhol. Confira a transcrição antes de confirmar.\nDefiendo comprar productos de temporada porque suelen ajustarse al presupuesto; por ejemplo, el menú del mes pasado redujo el desperdicio.",
              "reference": "Defiendo comprar productos de temporada porque suelen ajustarse al presupuesto; por ejemplo, el menú del mes pasado redujo el desperdicio.",
              "speakText": "Defiendo comprar productos de temporada porque suelen ajustarse al presupuesto; por ejemplo, el menú del mes pasado redujo el desperdicio.",
              "accepted": [
                "Defiendo comprar productos de temporada porque suelen ajustarse al presupuesto; por ejemplo, el menú del mes pasado redujo el desperdicio."
              ]
            }
          ]
        },
        {
          "id": "es-b2-01:1",
          "title": "Lição 2",
          "kind": "lesson",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Estudo e cultura",
              "locale": "es-ES",
              "explanation": "A tese apresenta o que se defende; o argumento sustenta essa posição; o exemplo ilustra sem necessariamente provar uma regra geral. Observe o alcance de cada afirmação.\nObjetivo: Distinguir tese, argumento e exemplo distinguindo posições, condições e nuances, com organização clara para o destinatário.",
              "prompt": "Leia a situação em espanhol.\nEn una mesa de trabajo se comparan propuestas para mejorar una actividad colectiva. Una participante sostiene que la decisión debería basarse en un criterio explícito y no únicamente en la costumbre. Para apoyar su postura, relaciona una razón general con un ejemplo observado. Los demás distinguen entre lo que la experiencia permite afirmar y lo que todavía necesitaría comprobarse. El grupo no busca una frase llamativa, sino una explicación que pueda examinarse. Un caso concreto resulta útil para ilustrar el argumento, aunque por sí solo no demuestra que la misma solución funcione siempre. Defiendo alternar lecturas porque amplía las perspectivas; por ejemplo, incluir cuentos de distintas regiones facilitó la comparación de voces.\nQual resultado do exemplo apoia alternar leituras?",
              "reference": "comparar voces",
              "accepted": [
                "comparar voces"
              ],
              "options": [
                "reducir el desperdicio",
                "comparar voces",
                "comprobar responsabilidades",
                "una conexión imposible"
              ],
              "correctIndex": 1
            },
            {
              "kind": "LISTEN",
              "context": "Trabalho e colaboração",
              "locale": "es-AR",
              "explanation": "A tese apresenta o que se defende; o argumento sustenta essa posição; o exemplo ilustra sem necessariamente provar uma regra geral. Observe o alcance de cada afirmação.\nObjetivo: Distinguir tese, argumento e exemplo distinguindo posições, condições e nuances, com organização clara para o destinatário.",
              "prompt": "Situação: Trabalho e colaboração. Ouça. Qual alternativa descreve a intenção comunicativa principal?",
              "reference": "En una mesa de trabajo se comparan propuestas para mejorar una actividad colectiva. Una participante sostiene que la decisión debería basarse en un criterio explícito y no únicamente en la costumbre. Para apoyar su postura, relaciona una razón general con un ejemplo observado. Los demás distinguen entre lo que la experiencia permite afirmar y lo que todavía necesitaría comprobarse. El grupo no busca una frase llamativa, sino una explicación que pueda examinarse. Un caso concreto resulta útil para ilustrar el argumento, aunque por sí solo no demuestra que la misma solución funcione siempre. Defiendo documentar los acuerdos porque evita confusiones; por ejemplo, el acta permitió comprobar quién había aceptado cada tarea.",
              "speakText": "En una mesa de trabajo se comparan propuestas para mejorar una actividad colectiva. Una participante sostiene que la decisión debería basarse en un criterio explícito y no únicamente en la costumbre. Para apoyar su postura, relaciona una razón general con un ejemplo observado. Los demás distinguen entre lo que la experiencia permite afirmar y lo que todavía necesitaría comprobarse. El grupo no busca una frase llamativa, sino una explicación que pueda examinarse. Un caso concreto resulta útil para ilustrar el argumento, aunque por sí solo no demuestra que la misma solución funcione siempre. Defiendo documentar los acuerdos porque evita confusiones; por ejemplo, el acta permitió comprobar quién había aceptado cada tarea.",
              "accepted": [
                "Sustentar uma proposta por meio de uma razão e um exemplo."
              ],
              "options": [
                "Afirmar que um exemplo isolado prova todos os casos.",
                "Retirar a proposta por falta de qualquer justificativa.",
                "Sustentar uma proposta por meio de uma razão e um exemplo.",
                "Solicitar apenas a repetição de um nome."
              ],
              "correctIndex": 2
            },
            {
              "kind": "GAP",
              "context": "Viagem e serviços",
              "locale": "es-CO",
              "explanation": "A tese apresenta o que se defende; o argumento sustenta essa posição; o exemplo ilustra sem necessariamente provar uma regra geral. Observe o alcance de cada afirmação.\nObjetivo: Distinguir tese, argumento e exemplo distinguindo posições, condições e nuances, com organização clara para o destinatário.",
              "prompt": "Complete com UMA expressão do banco, preservando a concordância e o sentido. Pista de informação: una conexión imposible. Banco: porque\nDefiendo comparar itinerarios ____ mejora la planificación; por ejemplo, revisar dos rutas permitió evitar una conexión imposible.",
              "reference": "Defiendo comparar itinerarios porque mejora la planificación; por ejemplo, revisar dos rutas permitió evitar una conexión imposible.",
              "accepted": [
                "porque"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Conversa e convivência",
              "locale": "es-MX",
              "explanation": "A tese apresenta o que se defende; o argumento sustenta essa posição; o exemplo ilustra sem necessariamente provar uma regra geral. Observe o alcance de cada afirmação.\nObjetivo: Distinguir tese, argumento e exemplo distinguindo posições, condições e nuances, com organização clara para o destinatário.",
              "prompt": "Copie do texto apenas a expressão em espanhol que contém a informação solicitada. Não acrescente outras informações.\nEn una mesa de trabajo se comparan propuestas para mejorar una actividad colectiva. Una participante sostiene que la decisión debería basarse en un criterio explícito y no únicamente en la costumbre. Para apoyar su postura, relaciona una razón general con un ejemplo observado. Los demás distinguen entre lo que la experiencia permite afirmar y lo que todavía necesitaría comprobarse. El grupo no busca una frase llamativa, sino una explicación que pueda examinarse. Un caso concreto resulta útil para ilustrar el argumento, aunque por sí solo no demuestra que la misma solución funcione siempre. Defiendo comprar productos de temporada porque suelen ajustarse al presupuesto; por ejemplo, el menú del mes pasado redujo el desperdicio.\nQual resultado do exemplo apoia a proposta?",
              "reference": "reducir el desperdicio",
              "accepted": [
                "reducir el desperdicio"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Estudo e cultura",
              "locale": "es-ES",
              "explanation": "A tese apresenta o que se defende; o argumento sustenta essa posição; o exemplo ilustra sem necessariamente provar uma regra geral. Observe o alcance de cada afirmação.\nObjetivo: Distinguir tese, argumento e exemplo distinguindo posições, condições e nuances, com organização clara para o destinatário.",
              "prompt": "Repita a frase em espanhol. Confira a transcrição antes de confirmar.\nDefiendo alternar lecturas porque amplía las perspectivas; por ejemplo, incluir cuentos de distintas regiones facilitó la comparación de voces.",
              "reference": "Defiendo alternar lecturas porque amplía las perspectivas; por ejemplo, incluir cuentos de distintas regiones facilitó la comparación de voces.",
              "speakText": "Defiendo alternar lecturas porque amplía las perspectivas; por ejemplo, incluir cuentos de distintas regiones facilitó la comparación de voces.",
              "accepted": [
                "Defiendo alternar lecturas porque amplía las perspectivas; por ejemplo, incluir cuentos de distintas regiones facilitó la comparación de voces."
              ]
            }
          ]
        },
        {
          "id": "es-b2-01:2",
          "title": "Lição 3",
          "kind": "lesson",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Trabalho e colaboração",
              "locale": "es-AR",
              "explanation": "A tese apresenta o que se defende; o argumento sustenta essa posição; o exemplo ilustra sem necessariamente provar uma regra geral. Observe o alcance de cada afirmação.\nObjetivo: Distinguir tese, argumento e exemplo distinguindo posições, condições e nuances, com organização clara para o destinatário.",
              "prompt": "Leia a situação em espanhol.\nEn una mesa de trabajo se comparan propuestas para mejorar una actividad colectiva. Una participante sostiene que la decisión debería basarse en un criterio explícito y no únicamente en la costumbre. Para apoyar su postura, relaciona una razón general con un ejemplo observado. Los demás distinguen entre lo que la experiencia permite afirmar y lo que todavía necesitaría comprobarse. El grupo no busca una frase llamativa, sino una explicación que pueda examinarse. Un caso concreto resulta útil para ilustrar el argumento, aunque por sí solo no demuestra que la misma solución funcione siempre. Defiendo documentar los acuerdos porque evita confusiones; por ejemplo, el acta permitió comprobar quién había aceptado cada tarea.\nO que o exemplo permite concluir?",
              "reference": "Ele ilustra uma possibilidade favorável, sem demonstrar que funcione sempre.",
              "accepted": [
                "Ele ilustra uma possibilidade favorável, sem demonstrar que funcione sempre."
              ],
              "options": [
                "Ele comprova que todas as atividades devem usar a mesma regra.",
                "Ele substitui a necessidade de explicar o critério da proposta.",
                "Ele ilustra uma possibilidade favorável, sem demonstrar que funcione sempre.",
                "Ele mostra que a proposta já foi adotada definitivamente."
              ],
              "correctIndex": 2
            },
            {
              "kind": "LISTEN",
              "context": "Viagem e serviços",
              "locale": "es-CO",
              "explanation": "A tese apresenta o que se defende; o argumento sustenta essa posição; o exemplo ilustra sem necessariamente provar uma regra geral. Observe o alcance de cada afirmação.\nObjetivo: Distinguir tese, argumento e exemplo distinguindo posições, condições e nuances, com organização clara para o destinatário.",
              "prompt": "Situação: Viagem e serviços. Ouça. Qual alternativa descreve a intenção comunicativa principal?",
              "reference": "En una mesa de trabajo se comparan propuestas para mejorar una actividad colectiva. Una participante sostiene que la decisión debería basarse en un criterio explícito y no únicamente en la costumbre. Para apoyar su postura, relaciona una razón general con un ejemplo observado. Los demás distinguen entre lo que la experiencia permite afirmar y lo que todavía necesitaría comprobarse. El grupo no busca una frase llamativa, sino una explicación que pueda examinarse. Un caso concreto resulta útil para ilustrar el argumento, aunque por sí solo no demuestra que la misma solución funcione siempre. Defiendo comparar itinerarios porque mejora la planificación; por ejemplo, revisar dos rutas permitió evitar una conexión imposible.",
              "speakText": "En una mesa de trabajo se comparan propuestas para mejorar una actividad colectiva. Una participante sostiene que la decisión debería basarse en un criterio explícito y no únicamente en la costumbre. Para apoyar su postura, relaciona una razón general con un ejemplo observado. Los demás distinguen entre lo que la experiencia permite afirmar y lo que todavía necesitaría comprobarse. El grupo no busca una frase llamativa, sino una explicación que pueda examinarse. Un caso concreto resulta útil para ilustrar el argumento, aunque por sí solo no demuestra que la misma solución funcione siempre. Defiendo comparar itinerarios porque mejora la planificación; por ejemplo, revisar dos rutas permitió evitar una conexión imposible.",
              "accepted": [
                "Sustentar uma proposta por meio de uma razão e um exemplo."
              ],
              "options": [
                "Afirmar que um exemplo isolado prova todos os casos.",
                "Retirar a proposta por falta de qualquer justificativa.",
                "Solicitar apenas a repetição de um nome.",
                "Sustentar uma proposta por meio de uma razão e um exemplo."
              ],
              "correctIndex": 3
            },
            {
              "kind": "GAP",
              "context": "Conversa e convivência",
              "locale": "es-MX",
              "explanation": "A tese apresenta o que se defende; o argumento sustenta essa posição; o exemplo ilustra sem necessariamente provar uma regra geral. Observe o alcance de cada afirmação.\nObjetivo: Distinguir tese, argumento e exemplo distinguindo posições, condições e nuances, com organização clara para o destinatário.",
              "prompt": "Complete com UMA expressão do banco, preservando a concordância e o sentido. Pista de informação: reducir el desperdicio. Banco: porque\nDefiendo comprar productos de temporada ____ suelen ajustarse al presupuesto; por ejemplo, el menú del mes pasado redujo el desperdicio.",
              "reference": "Defiendo comprar productos de temporada porque suelen ajustarse al presupuesto; por ejemplo, el menú del mes pasado redujo el desperdicio.",
              "accepted": [
                "porque"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Estudo e cultura",
              "locale": "es-ES",
              "explanation": "A tese apresenta o que se defende; o argumento sustenta essa posição; o exemplo ilustra sem necessariamente provar uma regra geral. Observe o alcance de cada afirmação.\nObjetivo: Distinguir tese, argumento e exemplo distinguindo posições, condições e nuances, com organização clara para o destinatário.",
              "prompt": "Copie do texto apenas a expressão em espanhol que contém a informação solicitada. Não acrescente outras informações.\nEn una mesa de trabajo se comparan propuestas para mejorar una actividad colectiva. Una participante sostiene que la decisión debería basarse en un criterio explícito y no únicamente en la costumbre. Para apoyar su postura, relaciona una razón general con un ejemplo observado. Los demás distinguen entre lo que la experiencia permite afirmar y lo que todavía necesitaría comprobarse. El grupo no busca una frase llamativa, sino una explicación que pueda examinarse. Un caso concreto resulta útil para ilustrar el argumento, aunque por sí solo no demuestra que la misma solución funcione siempre. Defiendo alternar lecturas porque amplía las perspectivas; por ejemplo, incluir cuentos de distintas regiones facilitó la comparación de voces.\nQual resultado do exemplo apoia alternar leituras?",
              "reference": "comparar voces",
              "accepted": [
                "comparar voces"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Trabalho e colaboração",
              "locale": "es-AR",
              "explanation": "A tese apresenta o que se defende; o argumento sustenta essa posição; o exemplo ilustra sem necessariamente provar uma regra geral. Observe o alcance de cada afirmação.\nObjetivo: Distinguir tese, argumento e exemplo distinguindo posições, condições e nuances, com organização clara para o destinatário.",
              "prompt": "Repita a frase em espanhol. Confira a transcrição antes de confirmar.\nDefiendo documentar los acuerdos porque evita confusiones; por ejemplo, el acta permitió comprobar quién había aceptado cada tarea.",
              "reference": "Defiendo documentar los acuerdos porque evita confusiones; por ejemplo, el acta permitió comprobar quién había aceptado cada tarea.",
              "speakText": "Defiendo documentar los acuerdos porque evita confusiones; por ejemplo, el acta permitió comprobar quién había aceptado cada tarea.",
              "accepted": [
                "Defiendo documentar los acuerdos porque evita confusiones; por ejemplo, el acta permitió comprobar quién había aceptado cada tarea."
              ]
            }
          ]
        },
        {
          "id": "es-b2-01:3",
          "title": "Lição 4",
          "kind": "lesson",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Viagem e serviços",
              "locale": "es-CO",
              "explanation": "A tese apresenta o que se defende; o argumento sustenta essa posição; o exemplo ilustra sem necessariamente provar uma regra geral. Observe o alcance de cada afirmação.\nObjetivo: Distinguir tese, argumento e exemplo distinguindo posições, condições e nuances, com organização clara para o destinatário.",
              "prompt": "Leia a situação em espanhol.\nEn una mesa de trabajo se comparan propuestas para mejorar una actividad colectiva. Una participante sostiene que la decisión debería basarse en un criterio explícito y no únicamente en la costumbre. Para apoyar su postura, relaciona una razón general con un ejemplo observado. Los demás distinguen entre lo que la experiencia permite afirmar y lo que todavía necesitaría comprobarse. El grupo no busca una frase llamativa, sino una explicación que pueda examinarse. Un caso concreto resulta útil para ilustrar el argumento, aunque por sí solo no demuestra que la misma solución funcione siempre. Defiendo comparar itinerarios porque mejora la planificación; por ejemplo, revisar dos rutas permitió evitar una conexión imposible.\nQual problema foi evitado com a comparação?",
              "reference": "una conexión imposible",
              "accepted": [
                "una conexión imposible"
              ],
              "options": [
                "reducir el desperdicio",
                "comparar voces",
                "comprobar responsabilidades",
                "una conexión imposible"
              ],
              "correctIndex": 3
            },
            {
              "kind": "LISTEN",
              "context": "Conversa e convivência",
              "locale": "es-MX",
              "explanation": "A tese apresenta o que se defende; o argumento sustenta essa posição; o exemplo ilustra sem necessariamente provar uma regra geral. Observe o alcance de cada afirmação.\nObjetivo: Distinguir tese, argumento e exemplo distinguindo posições, condições e nuances, com organização clara para o destinatário.",
              "prompt": "Situação: Conversa e convivência. Ouça. Qual alternativa descreve a intenção comunicativa principal?",
              "reference": "En una mesa de trabajo se comparan propuestas para mejorar una actividad colectiva. Una participante sostiene que la decisión debería basarse en un criterio explícito y no únicamente en la costumbre. Para apoyar su postura, relaciona una razón general con un ejemplo observado. Los demás distinguen entre lo que la experiencia permite afirmar y lo que todavía necesitaría comprobarse. El grupo no busca una frase llamativa, sino una explicación que pueda examinarse. Un caso concreto resulta útil para ilustrar el argumento, aunque por sí solo no demuestra que la misma solución funcione siempre. Defiendo comprar productos de temporada porque suelen ajustarse al presupuesto; por ejemplo, el menú del mes pasado redujo el desperdicio.",
              "speakText": "En una mesa de trabajo se comparan propuestas para mejorar una actividad colectiva. Una participante sostiene que la decisión debería basarse en un criterio explícito y no únicamente en la costumbre. Para apoyar su postura, relaciona una razón general con un ejemplo observado. Los demás distinguen entre lo que la experiencia permite afirmar y lo que todavía necesitaría comprobarse. El grupo no busca una frase llamativa, sino una explicación que pueda examinarse. Un caso concreto resulta útil para ilustrar el argumento, aunque por sí solo no demuestra que la misma solución funcione siempre. Defiendo comprar productos de temporada porque suelen ajustarse al presupuesto; por ejemplo, el menú del mes pasado redujo el desperdicio.",
              "accepted": [
                "Sustentar uma proposta por meio de uma razão e um exemplo."
              ],
              "options": [
                "Sustentar uma proposta por meio de uma razão e um exemplo.",
                "Afirmar que um exemplo isolado prova todos os casos.",
                "Retirar a proposta por falta de qualquer justificativa.",
                "Solicitar apenas a repetição de um nome."
              ],
              "correctIndex": 0
            },
            {
              "kind": "GAP",
              "context": "Estudo e cultura",
              "locale": "es-ES",
              "explanation": "A tese apresenta o que se defende; o argumento sustenta essa posição; o exemplo ilustra sem necessariamente provar uma regra geral. Observe o alcance de cada afirmação.\nObjetivo: Distinguir tese, argumento e exemplo distinguindo posições, condições e nuances, com organização clara para o destinatário.",
              "prompt": "Complete com UMA expressão do banco, preservando a concordância e o sentido. Pista de informação: comparar voces. Banco: porque\nDefiendo alternar lecturas ____ amplía las perspectivas; por ejemplo, incluir cuentos de distintas regiones facilitó la comparación de voces.",
              "reference": "Defiendo alternar lecturas porque amplía las perspectivas; por ejemplo, incluir cuentos de distintas regiones facilitó la comparación de voces.",
              "accepted": [
                "porque"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Trabalho e colaboração",
              "locale": "es-AR",
              "explanation": "A tese apresenta o que se defende; o argumento sustenta essa posição; o exemplo ilustra sem necessariamente provar uma regra geral. Observe o alcance de cada afirmação.\nObjetivo: Distinguir tese, argumento e exemplo distinguindo posições, condições e nuances, com organização clara para o destinatário.",
              "prompt": "Copie do texto apenas a expressão em espanhol que contém a informação solicitada. Não acrescente outras informações.\nEn una mesa de trabajo se comparan propuestas para mejorar una actividad colectiva. Una participante sostiene que la decisión debería basarse en un criterio explícito y no únicamente en la costumbre. Para apoyar su postura, relaciona una razón general con un ejemplo observado. Los demás distinguen entre lo que la experiencia permite afirmar y lo que todavía necesitaría comprobarse. El grupo no busca una frase llamativa, sino una explicación que pueda examinarse. Un caso concreto resulta útil para ilustrar el argumento, aunque por sí solo no demuestra que la misma solución funcione siempre. Defiendo documentar los acuerdos porque evita confusiones; por ejemplo, el acta permitió comprobar quién había aceptado cada tarea.\nQual resultado ilustra a utilidade da ata?",
              "reference": "comprobar responsabilidades",
              "accepted": [
                "comprobar responsabilidades"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Viagem e serviços",
              "locale": "es-CO",
              "explanation": "A tese apresenta o que se defende; o argumento sustenta essa posição; o exemplo ilustra sem necessariamente provar uma regra geral. Observe o alcance de cada afirmação.\nObjetivo: Distinguir tese, argumento e exemplo distinguindo posições, condições e nuances, com organização clara para o destinatário.",
              "prompt": "Repita a frase em espanhol. Confira a transcrição antes de confirmar.\nDefiendo comparar itinerarios porque mejora la planificación; por ejemplo, revisar dos rutas permitió evitar una conexión imposible.",
              "reference": "Defiendo comparar itinerarios porque mejora la planificación; por ejemplo, revisar dos rutas permitió evitar una conexión imposible.",
              "speakText": "Defiendo comparar itinerarios porque mejora la planificación; por ejemplo, revisar dos rutas permitió evitar una conexión imposible.",
              "accepted": [
                "Defiendo comparar itinerarios porque mejora la planificación; por ejemplo, revisar dos rutas permitió evitar una conexión imposible."
              ]
            }
          ]
        },
        {
          "id": "es-b2-01:4",
          "title": "Checkpoint",
          "kind": "checkpoint",
          "items": [
            {
              "kind": "CHOICE",
              "context": "Organização de uma atividade",
              "locale": "es-ES",
              "explanation": "A tese apresenta o que se defende; o argumento sustenta essa posição; o exemplo ilustra sem necessariamente provar uma regra geral. Observe o alcance de cada afirmação.\nObjetivo: Distinguir tese, argumento e exemplo distinguindo posições, condições e nuances, com organização clara para o destinatário.",
              "prompt": "Leia a situação em espanhol.\nEn una mesa de trabajo se comparan propuestas para mejorar una actividad colectiva. Una participante sostiene que la decisión debería basarse en un criterio explícito y no únicamente en la costumbre. Para apoyar su postura, relaciona una razón general con un ejemplo observado. Los demás distinguen entre lo que la experiencia permite afirmar y lo que todavía necesitaría comprobarse. El grupo no busca una frase llamativa, sino una explicación que pueda examinarse. Un caso concreto resulta útil para ilustrar el argumento, aunque por sí solo no demuestra que la misma solución funcione siempre. Defiendo reservar plazas flexibles porque facilita la participación; por ejemplo, una lista de espera permitió incorporar a quienes confirmaron tarde.\nO que o exemplo permite concluir?",
              "reference": "Ele ilustra uma possibilidade favorável, sem demonstrar que funcione sempre.",
              "accepted": [
                "Ele ilustra uma possibilidade favorável, sem demonstrar que funcione sempre."
              ],
              "options": [
                "Ele ilustra uma possibilidade favorável, sem demonstrar que funcione sempre.",
                "Ele comprova que todas as atividades devem usar a mesma regra.",
                "Ele substitui a necessidade de explicar o critério da proposta.",
                "Ele mostra que a proposta já foi adotada definitivamente."
              ],
              "correctIndex": 0
            },
            {
              "kind": "LISTEN",
              "context": "Organização de uma atividade",
              "locale": "es-ES",
              "explanation": "A tese apresenta o que se defende; o argumento sustenta essa posição; o exemplo ilustra sem necessariamente provar uma regra geral. Observe o alcance de cada afirmação.\nObjetivo: Distinguir tese, argumento e exemplo distinguindo posições, condições e nuances, com organização clara para o destinatário.",
              "prompt": "Situação: Organização de uma atividade. Ouça. Qual alternativa descreve a intenção comunicativa principal?",
              "reference": "En una mesa de trabajo se comparan propuestas para mejorar una actividad colectiva. Una participante sostiene que la decisión debería basarse en un criterio explícito y no únicamente en la costumbre. Para apoyar su postura, relaciona una razón general con un ejemplo observado. Los demás distinguen entre lo que la experiencia permite afirmar y lo que todavía necesitaría comprobarse. El grupo no busca una frase llamativa, sino una explicación que pueda examinarse. Un caso concreto resulta útil para ilustrar el argumento, aunque por sí solo no demuestra que la misma solución funcione siempre. Defiendo reservar plazas flexibles porque facilita la participación; por ejemplo, una lista de espera permitió incorporar a quienes confirmaron tarde.",
              "speakText": "En una mesa de trabajo se comparan propuestas para mejorar una actividad colectiva. Una participante sostiene que la decisión debería basarse en un criterio explícito y no únicamente en la costumbre. Para apoyar su postura, relaciona una razón general con un ejemplo observado. Los demás distinguen entre lo que la experiencia permite afirmar y lo que todavía necesitaría comprobarse. El grupo no busca una frase llamativa, sino una explicación que pueda examinarse. Un caso concreto resulta útil para ilustrar el argumento, aunque por sí solo no demuestra que la misma solución funcione siempre. Defiendo reservar plazas flexibles porque facilita la participación; por ejemplo, una lista de espera permitió incorporar a quienes confirmaron tarde.",
              "accepted": [
                "Sustentar uma proposta por meio de uma razão e um exemplo."
              ],
              "options": [
                "Afirmar que um exemplo isolado prova todos os casos.",
                "Sustentar uma proposta por meio de uma razão e um exemplo.",
                "Retirar a proposta por falta de qualquer justificativa.",
                "Solicitar apenas a repetição de um nome."
              ],
              "correctIndex": 1
            },
            {
              "kind": "GAP",
              "context": "Organização de uma atividade",
              "locale": "es-ES",
              "explanation": "A tese apresenta o que se defende; o argumento sustenta essa posição; o exemplo ilustra sem necessariamente provar uma regra geral. Observe o alcance de cada afirmação.\nObjetivo: Distinguir tese, argumento e exemplo distinguindo posições, condições e nuances, com organização clara para o destinatário.",
              "prompt": "Complete com UMA expressão do banco, preservando a concordância e o sentido. Pista de informação: incorporar participantes tardíos. Banco: porque\nDefiendo reservar plazas flexibles ____ facilita la participación; por ejemplo, una lista de espera permitió incorporar a quienes confirmaron tarde.",
              "reference": "Defiendo reservar plazas flexibles porque facilita la participación; por ejemplo, una lista de espera permitió incorporar a quienes confirmaron tarde.",
              "accepted": [
                "porque"
              ]
            },
            {
              "kind": "TEXT",
              "context": "Organização de uma atividade",
              "locale": "es-ES",
              "explanation": "A tese apresenta o que se defende; o argumento sustenta essa posição; o exemplo ilustra sem necessariamente provar uma regra geral. Observe o alcance de cada afirmação.\nObjetivo: Distinguir tese, argumento e exemplo distinguindo posições, condições e nuances, com organização clara para o destinatário.",
              "prompt": "Copie do texto apenas a expressão em espanhol que contém a informação solicitada. Não acrescente outras informações.\nEn una mesa de trabajo se comparan propuestas para mejorar una actividad colectiva. Una participante sostiene que la decisión debería basarse en un criterio explícito y no únicamente en la costumbre. Para apoyar su postura, relaciona una razón general con un ejemplo observado. Los demás distinguen entre lo que la experiencia permite afirmar y lo que todavía necesitaría comprobarse. El grupo no busca una frase llamativa, sino una explicación que pueda examinarse. Un caso concreto resulta útil para ilustrar el argumento, aunque por sí solo no demuestra que la misma solución funcione siempre. Defiendo reservar plazas flexibles porque facilita la participación; por ejemplo, una lista de espera permitió incorporar a quienes confirmaron tarde.\nO que a lista de espera permitiu?",
              "reference": "incorporar participantes tardíos",
              "accepted": [
                "incorporar participantes tardíos"
              ]
            },
            {
              "kind": "SPEAK",
              "context": "Organização de uma atividade",
              "locale": "es-ES",
              "explanation": "A tese apresenta o que se defende; o argumento sustenta essa posição; o exemplo ilustra sem necessariamente provar uma regra geral. Observe o alcance de cada afirmação.\nObjetivo: Distinguir tese, argumento e exemplo distinguindo posições, condições e nuances, com organização clara para o destinatário.",
              "prompt": "Repita a frase em espanhol. Confira a transcrição antes de confirmar.\nDefiendo reservar plazas flexibles porque facilita la participación; por ejemplo, una lista de espera permitió incorporar a quienes confirmaron tarde.",
              "reference": "Defiendo reservar plazas flexibles porque facilita la participación; por ejemplo, una lista de espera permitió incorporar a quienes confirmaron tarde.",
              "speakText": "Defiendo reservar plazas flexibles porque facilita la participación; por ejemplo, una lista de espera permitió incorporar a quienes confirmaron tarde.",
              "accepted": [
                "Defiendo reservar plazas flexibles porque facilita la participación; por ejemplo, una lista de espera permitió incorporar a quienes confirmaron tarde."
              ]
            }
          ]
        }
      ]
    }
  },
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
