#!/usr/bin/env python3
"""Original English competency course. Rebuild with Python 3, no dependencies.

Square brackets identify a constrained language target, never a CEFR descriptor.
All scenarios/models are fictional and authored for Acclivitas. References are
editorial mappings, not an assertion of external validation or certification.
"""
from __future__ import annotations
import json
import hashlib
import re
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCES = [
    {"id": "CEFR-2020", "title": "Council of Europe — CEFR Companion volume", "version": "2020; ISBN 978-92-871-8621-8", "url": "https://rm.coe.int/common-european-framework-of-reference-for-languages-learning-teaching/16809ea0d4", "accessedAt": "2026-11-06"},
    {"id": "EP-public-2026", "title": "English Profile — public resource description (methodological reference)", "version": "Public web description consulted 2026-11-06; no corpus/entry data reproduced", "url": "https://englishprofile.org/?menu=english-vocabulary-profile", "accessedAt": "2026-11-06"},
]
# Published printed pages, not the PDF reader's zero-based page numbers.
SCALES = {
    "conversation": ("3.3.1.1", "Conversation", "73–74"),
    "information": ("3.3.1.1", "Information exchange", "78–79"),
    "services": ("3.3.1.1", "Obtaining goods and services", "77–78"),
    "description": ("3.2.1.1", "Sustained monologue: describing experience", "62–63"),
    "opinion": ("3.3.1.1", "Informal discussion (with friends)", "74–75"),
    "argument": ("3.2.1.1", "Sustained monologue: putting a case (e.g. in a debate)", "64–65"),
    "reading": ("3.1.1.3", "Reading for information and argument", "56–57"),
    "message": ("3.3.1.2", "Correspondence", "82–83"),
    "writing": ("3.2.1.2", "Overall written production", "66"),
    "clarification": ("3.3.2", "Asking for clarification", "89"),
    "mediation": ("3.4.1.1", "Relaying specific information", "93–95"),
    "synthesis": ("3.4.1.1", "Processing text", "98–101"),
    "cooperation": ("3.3.1.1", "Goal-oriented co-operation", "76–77"),
    "audience": ("3.2.1.1", "Addressing audiences", "65–66"),
    "creative": ("3.2.1.2", "Creative writing", "66–67"),
    "register": ("5.2", "Sociolinguistic appropriateness", "136–137"),
}
CONTEXTS = ["Convivência e vida pessoal", "Estudo e cultura", "Trabalho e colaboração", "Viagem e serviços", "Comunidade e lazer"]
CONTEXTS_EN = ['Personal life', 'Study and culture', 'Work and collaboration', 'Travel and services', 'Community and leisure']
LOCALES = ["en-US", "en-GB", "en-IN", "en-AU", "en-CA"]
UNITS = []


def add(level, title, objective, scale, grammar, rule, rows, application, example, descriptor=1):
    """Rows: background ~~ marked utterance || EN question || PT help || answer."""
    cases=[]
    for line in rows.strip().splitlines():
        text, question, help_pt, answer = [s.strip() for s in line.split("||")]
        background, marked = [s.strip() for s in text.split("~~")]
        assert len(re.findall(r"\[([^\[\]]+)\]", marked)) == 1, (title, marked)
        cases.append(dict(background=background, marked=marked, question=question, helpPt=help_pt, answer=answer))
    assert len(cases)==5, title
    assert len({c['answer'].casefold() for c in cases})==5, title
    UNITS.append(dict(level=level,title=title,objective=objective,scale=scale,grammar=grammar,rule=rule,cases=cases,application=application,example=example,descriptor=descriptor))


add("A1", "Iniciar contatos e me apresentar", "Cumprimentar e apresentar nome e papel em contatos simples.", "conversation", "PRESENT / Present simple; PRONOUNS / Subject",
"I am e my name is apresentam a pessoa. Nice to meet you é uma saudação. O nome pode ser fictício; não é necessário expor dados pessoais.", """
~~ Hello. My name [is] Maya. Nice to meet you. || What is the speaker's name? || Qual é o nome de quem fala? || Maya
~~ Hi, I [am] Leo, your classmate. || Who is your classmate? || Quem é seu colega de turma? || Leo
~~ Good morning. [I'm] Priya, the new assistant. || Who is the new assistant? || Quem é a nova assistente? || Priya
~~ Hello, my name is Sam. I am your [guide]. || What is Sam's role? || Qual é o papel de Sam? || guide
~~ Hi, I'm Alex, your [neighbour]. || What is Alex's relationship to you? || Qual é a relação de Alex com você? || neighbour
""", "Apresente-se em inglês a uma pessoa de uma atividade de sua escolha. Cumprimente, diga seu nome e seu papel e encerre o contato.", "Hello. My name is Jo. I am your classmate. Nice to meet you. See you soon.")

add("A1", "Trocar informações pessoais", "Perguntar e informar origem e lugar de residência com frases curtas.", "information", "QUESTIONS / Wh-; VERBS / Linking",
"Where pergunta sobre lugar. I'm from informa origem; I live in informa residência. Copie apenas o lugar solicitado.", """
~~ I [live] in Recife, near the beach. || Where does the speaker live? || Onde a pessoa mora? || Recife
~~ Our teacher [is] from Leeds. || Where is the teacher from? || De onde é o professor? || Leeds
~~ I [am] from Mumbai. I work here. || Where is the speaker from? || De onde é a pessoa? || Mumbai
~~ My friend lives [in] Perth. || Where does the friend live? || Onde o amigo mora? || Perth
~~ I'm [from] Toronto, but I live in Ottawa. || Where does the speaker live now? || Onde a pessoa mora agora? || Ottawa
""", "Escreva um perfil curto em inglês com nome, origem e local onde mora. Use informações reais ou inventadas.", "My name is Isa. I am from Brazil. I live in Salvador. I am a student.")

add("A1", "Localizar pessoas e objetos", "Reconhecer objetos e informar onde estão em lugares familiares.", "information", "PREPOSITIONS; VERBS / There is/are",
"On indica superfície; in indica interior; next to indica proximidade. There is apresenta um objeto. Identifique o objeto antes de localizar.", """
~~ Your [keys] are on the table. || What is on the table? || O que está sobre a mesa? || keys
~~ There is a [dictionary] in my bag. || What is in the bag? || O que está na bolsa? || dictionary
~~ The [printer] is next to the door. || What is next to the door? || O que está ao lado da porta? || printer
~~ My [ticket] is in my pocket. || What is in the pocket? || O que está no bolso? || ticket
~~ A [bicycle] is outside the café. || What is outside the café? || O que está fora do café? || bicycle
""", "Escolha casa, sala de aula ou café. Informe em inglês onde estão três objetos, usando in, on ou next to.", "My bag is on the chair. The book is in my bag. My phone is next to the book.")

add("A1", "Descrever minha rotina", "Informar ações e horários habituais com vocabulário frequente.", "description", "PRESENT / Present simple; PREPOSITIONS",
"O presente simples descreve rotina. At acompanha hora; on acompanha dia. A pergunta pode pedir a ação ou o horário, portanto leia o foco.", """
~~ I have breakfast at [seven]. || What time is breakfast? || A que horas a pessoa toma café? || seven
~~ We study on [Tuesday]. || On which day do they study? || Em que dia eles estudam? || Tuesday
~~ I start work at [nine]. || What time does work start? || A que horas começa o trabalho? || nine
~~ The bus leaves at [six]. || What time does the bus leave? || A que horas sai o ônibus? || six
~~ We meet on [Saturday]. || On which day do they meet? || Em que dia eles se encontram? || Saturday
""", "Descreva três momentos de sua rotina em inglês. Inclua uma ação, um horário e um dia.", "I get up at seven. I study English on Monday. I meet my friends on Saturday.")

add("A1", "Perguntar e dizer o que está disponível", "Reconhecer disponibilidade e negação em perguntas cotidianas simples.", "services", "VERBS / There is/are; NEGATION",
"There is e there are indicam existência. No e not negam uma informação. A resposta deve preservar o que está disponível, sem inverter a negação.", """
~~ We have [tea], but no coffee. || Which drink is available? || Qual bebida está disponível? || tea
~~ There are [pencils] on this desk, but no pens. || What is on the desk? || O que há sobre a mesa? || pencils
~~ The office has a [lift]. The stairs are outside. || What is inside the office? || O que está dentro do escritório? || lift
~~ There is a [map] at the station. || What is available at the station? || O que está disponível na estação? || map
~~ The park has [benches], but no tables. || What does the park have? || O que o parque tem? || benches
""", "Escreva um aviso curto em inglês sobre um lugar. Diga duas coisas que há ali e uma que não há.", "There is a café in the library. There are chairs. There is no car park.")

add("A1", "Fazer pedidos simples", "Pedir um item ou ajuda de forma breve e cortês.", "services", "MODALITY / Can; NOUNS / Types",
"Can I have...? pede um item. Please torna o pedido cortês. Copie o objeto pedido; a cortesia não altera qual objeto é necessário.", """
~~ Can I have some [water], please? || What does the speaker ask for? || O que a pessoa pede? || water
~~ A [notebook], please. This one is blue. || What does the speaker ask for? || Qual item a pessoa pede? || notebook
~~ Can I use your [phone], please? || What does the speaker want to use? || O que a pessoa quer usar? || phone
~~ One [ticket] to the city centre, please. || What does the traveller ask for? || O que o viajante pede? || ticket
~~ Can I have a [menu], please? || What does the customer ask for? || O que o cliente pede? || menu
""", "Faça dois pedidos em inglês em contextos diferentes de sua escolha, como café, trabalho ou biblioteca. Use please.", "Can I have some water, please? Can I use this chair, please? Thank you.")

add("A1", "Expressar gostos e preferências", "Dizer de que gosto e identificar preferências expressas claramente.", "conversation", "VERBS / Patterns with to and –ing; PRESENT / Present simple",
"Like e love expressam gosto; don't like expressa desgosto. My favourite identifica preferência. Observe a negação antes de responder.", """
~~ I like [music], but I don't like football. || What does the speaker like? || De que a pessoa gosta? || music
~~ My favourite subject is [art]. || What is the favourite subject? || Qual é a matéria favorita? || art
~~ I love [cooking] with my colleagues. || What activity does the speaker love? || Qual atividade a pessoa adora? || cooking
~~ I don't like buses. I like [trains]. || What transport does the speaker like? || De qual transporte a pessoa gosta? || trains
~~ We like [gardening] on Sunday. || Which activity do they like? || De qual atividade eles gostam? || gardening
""", "Conte em inglês dois gostos e uma coisa de que não gosta. Escolha lazer, estudo, comida ou transporte.", "I like drawing and music. My favourite activity is drawing. I don't like running.")

add("A1", "Dizer o que consigo fazer", "Informar capacidades e necessidades de apoio em situações conhecidas.", "information", "MODALITY / Can; NEGATION",
"Can indica capacidade; can't indica que a pessoa não consegue. A forma do verbo depois de can não recebe to. Capacidade não é promessa de disponibilidade.", """
~~ I can [swim], but I can't dive. || What can the speaker do? || O que a pessoa consegue fazer? || swim
~~ Ana can [draw] very well. || What can Ana do well? || O que Ana faz bem? || draw
~~ I can [type], but I need a quiet room. || What can the speaker do? || O que a pessoa consegue fazer? || type
~~ Our guide can [drive] a small bus. || What can the guide do? || O que o guia consegue fazer? || drive
~~ We can [sing], but we can't dance. || What can the group do? || O que o grupo consegue fazer? || sing
""", "Apresente em inglês duas coisas que consegue fazer e uma para a qual precisa de ajuda.", "I can cook and I can draw. I can't repair a bicycle. Can you help me, please?")

add("A1", "Entender caminhos curtos", "Seguir e transmitir uma instrução simples para encontrar um lugar.", "information", "CLAUSES / Imperatives; PREPOSITIONS",
"Turn left e turn right indicam direção. Next to localiza. Primeiro identifique o destino e depois a ação; não substitua esquerda por direita.", """
~~ Turn left. The [kitchen] is next to the hall. || Which room is next to the hall? || Qual cômodo está ao lado do corredor? || kitchen
~~ Go upstairs. The [classroom] is on the right. || What room is upstairs? || Qual sala fica no andar de cima? || classroom
~~ Go straight. The [office] is on the left. || Which place is on the left? || Qual lugar fica à esquerda? || office
~~ Turn right. The [museum] is next to the bank. || Which place is next to the bank? || O que fica ao lado do banco? || museum
~~ Go past the café. The [park] is on the right. || What place is on the right? || Qual lugar fica à direita? || park
""", "Imagine um caminho de dois passos até um lugar conhecido. Escreva as instruções em inglês e diga qual é o destino.", "Go straight. Turn left. The library is next to the café.")

add("A1", "Pedir quantidades e reconhecer preços", "Compreender quantidade e preço em uma troca simples.", "services", "DETERMINERS / Quantity; NOUNS / Plural",
"How many pergunta quantidade. Números não são intercambiáveis. Nos itens de quantidade, responda com a palavra inglesa usada no texto.", """
~~ I need [three] apples for lunch. || How many apples are needed? || Quantas maçãs são necessárias? || three
~~ There are [five] students in this group. || How many students are there? || Quantos alunos há no grupo? || five
~~ We need [eight] chairs for the meeting. || How many chairs are needed? || Quantas cadeiras são necessárias? || eight
~~ [Two] tickets cost ten pounds. || How many tickets are mentioned? || Quantas passagens são mencionadas? || Two
~~ Please bring [four] cups to the picnic. || How many cups are needed? || Quantos copos são necessários? || four
""", "Faça um pedido em inglês com dois itens e suas quantidades. Pode usar um contexto de compras, estudo ou lazer.", "Two notebooks and three pencils, please. I need them for my English class.")

add("A1", "Combinar um encontro simples", "Convidar e reconhecer dia e lugar de um encontro.", "conversation", "QUESTIONS / Yes/no; PREPOSITIONS",
"Let's propõe uma ação conjunta. On acompanha dia; at acompanha lugar ou hora. Extraia apenas o dia quando a pergunta pedir quando.", """
~~ Let's have lunch on [Monday]. || On which day is lunch? || Em qual dia é o almoço? || Monday
~~ Let's study together on [Wednesday]. || On which day will they study? || Em qual dia eles vão estudar? || Wednesday
~~ Can we meet on [Thursday] at the office? || On which day is the meeting? || Em qual dia é o encontro? || Thursday
~~ Let's visit the museum on [Friday]. || On which day is the visit? || Em qual dia é a visita? || Friday
~~ Let's play tennis on [Sunday]. || On which day is tennis? || Em qual dia é o tênis? || Sunday
""", "Convide uma pessoa em inglês para uma atividade. Informe dia, hora e lugar. Acrescente uma aceitação curta.", "Let's meet on Saturday at ten. We can meet at the park. Yes, great! See you there.")

add("A1", "Compartilhar uma informação de um aviso", "Repassar um lugar ou horário explícito de um aviso curto, com apoio.", "mediation", "PRESENT / Present simple; PREPOSITIONS",
"Ao repassar um aviso, mantenha lugar e horário. Você não precisa traduzir todas as palavras. Procure a informação específica pedida.", """
~~ Dinner is in the [garden] at six. || Where is dinner? || Onde é o jantar? || garden
~~ The reading club meets in the [library] at four. || Where does the club meet? || Onde o clube se encontra? || library
~~ The team meeting is in the [hall] at nine. || Where is the team meeting? || Onde é a reunião da equipe? || hall
~~ Your bus leaves from the [station] at eight. || Where does the bus leave from? || De onde sai o ônibus? || station
~~ The film is at the [cinema] at seven. || Where is the film? || Onde será exibido o filme? || cinema
""", "Aviso fictício: 'The music club meets in Room Green on Friday at five.' Envie uma mensagem curta em inglês a uma pessoa informando o lugar e o horário.", "Hi! The music club meets in Room Green. It is on Friday at five. See you there.")

add("A2", "Contar algo que aconteceu", "Relatar uma experiência recente curta e identificar ações no passado.", "description", "PAST / Past simple",
"O passado simples apresenta ações concluídas. Went é passado de go; bought é passado de buy. Last weekend situa o evento no passado.", """
~~ I [visited] my cousin last weekend. We cooked lunch together. || Who did the speaker visit? || Quem a pessoa visitou? || my cousin
~~ Our class [went] to the science museum yesterday. We saw a new exhibition. || Where did the class go? || Aonde a turma foi? || the science museum
~~ I [finished] the report on Tuesday. My manager read it on Wednesday. || What did the speaker finish? || O que a pessoa terminou? || the report
~~ We [bought] our tickets at the station before breakfast. || What did they buy? || O que eles compraram? || our tickets
~~ I [watched] a comedy with my neighbours on Friday. || What did the speaker watch? || O que a pessoa assistiu? || a comedy
""", "Conte em inglês uma experiência real ou inventada em quatro frases. Diga quando aconteceu, o que fez e como foi.", "Last Saturday I visited a new park. I went with my sister. We walked for an hour and had a picnic. It was a lovely day.")

add("A2", "Comparar para escolher", "Comparar duas opções e indicar uma razão simples para a escolha.", "opinion", "ADJECTIVES / Comparatives",
"Comparativos como cheaper, quieter e more comfortable contrastam opções. Than introduz a opção comparada. Identifique o critério, não apenas a escolha.", """
~~ This room is [quieter] than the kitchen, so I study here. || Why is this room better for studying? || Qual característica favorece o estudo? || quieter
~~ The online course is [cheaper] than the evening class. I can afford it. || Why does the learner choose the online course? || Qual critério explica a escolha do curso? || cheaper
~~ The new desk is [larger] than my old one. It holds both screens. || What advantage does the new desk have? || Qual é a vantagem da mesa nova? || larger
~~ The train is [faster] than the bus, so we can arrive before lunch. || Why do they choose the train? || Por que eles escolhem o trem? || faster
~~ The small café is [friendlier] than the one near the park. || How does the speaker describe the small café? || Como a pessoa descreve o café pequeno? || friendlier
""", "Compare duas opções familiares em inglês, como transporte, atividades ou locais. Diga qual prefere e por quê.", "The bus is cheaper than the train, but the train is faster. I prefer the train because I have a class at nine.")

add("A2", "Falar de planos", "Informar planos e intenções com tempo e finalidade.", "description", "FUTURE / Future with be going to",
"Be going to apresenta intenção planejada. O verbo principal vem na forma base. To pode indicar finalidade: to learn, to visit.", """
~~ I'm going to [paint] my room on Sunday. My brother will help. || What is the speaker planning to do? || O que a pessoa planeja fazer? || paint
~~ We're going to [practise] our presentation after class. || What is the group planning to do? || O que o grupo planeja fazer? || practise
~~ I'm going to [call] the supplier tomorrow to check the order. || What action is planned for tomorrow? || Qual ação está planejada para amanhã? || call
~~ We're going to [travel] by coach because the airport is far away. || What are they planning to do by coach? || O que eles planejam fazer de ônibus? || travel
~~ The club is going to [organise] a picnic next month. || What is the club planning to do? || O que o clube planeja fazer? || organise
""", "Descreva três planos em inglês para a próxima semana. Inclua quando fará uma ação e sua finalidade.", "I'm going to visit the library on Monday to get a book. I'm going to study with a friend on Tuesday. We're going to practise English together.")

add("A2", "Pedir ajuda e responder com cortesia", "Fazer um pedido cotidiano e indicar uma necessidade específica.", "services", "MODALITY / Could; QUESTIONS / Yes/no",
"Could you...? é um pedido cortês. Help me with identifica em que é necessária ajuda. Nem todo pedido é sobre capacidade literal.", """
~~ Could you help me [carry] this box upstairs, please? It is heavy. || What does the speaker need help to do? || Para qual ação a pessoa pede ajuda? || carry
~~ Could you [explain] this word, please? I don't understand it. || What should the teacher do? || O que o professor deve fazer? || explain
~~ Could you [send] the file again, please? I can't open it. || What action is requested? || Qual ação é solicitada? || send
~~ Could you [show] me the way to the platform, please? || What does the traveller ask someone to do? || O que o viajante pede que alguém faça? || show
~~ Could you [move] your chair a little, please? I need more space. || What action does the speaker request? || Qual ação a pessoa solicita? || move
""", "Escreva em inglês um pedido de ajuda em dois contextos de sua escolha. Em cada um, diga o que precisa e por quê.", "Could you explain this exercise, please? I don't understand the last question. Could you send me the timetable? I need to plan my journey.")

add("A2", "Seguir instruções em sequência", "Reconhecer a ordem de ações em uma instrução curta e simples.", "cooperation", "CLAUSES / Imperatives; DISCOURSE MARKERS",
"First, then e finally organizam etapas. Before e after alteram a ordem. Não execute a segunda etapa antes da primeira.", """
~~ First [wash] the vegetables. Then cut them into small pieces. || What is the first action? || Qual é a primeira ação? || wash
~~ First [read] the text. Then answer the questions in pairs. || What should the students do first? || O que os alunos devem fazer primeiro? || read
~~ First [save] the document. Then close the programme. || What should happen before closing the programme? || O que deve ser feito antes de fechar o programa? || save
~~ First [buy] a ticket. Then go through the gate. || What must the passenger do before entering? || O que o passageiro deve fazer antes de entrar? || buy
~~ First [choose] a game. Then ask two friends to join you. || What is the first step? || Qual é a primeira etapa? || choose
""", "Escreva em inglês três instruções para uma tarefa familiar. Use first, then e finally.", "First choose a book. Then write your name on the list. Finally take the book to the desk.")

add("A2", "Distinguir regras e sugestões", "Reconhecer obrigação e conselho em situações cotidianas previsíveis.", "information", "MODALITY / Have (got) to; Should",
"Have to indica uma obrigação no contexto. Should apresenta conselho. Don't have to indica falta de necessidade; não é proibição.", """
~~ You [should] take a coat. It is cold outside. || What item does the speaker recommend? || Qual item a pessoa recomenda? || a coat
~~ We [have to] bring our notebooks to the lesson. It is a class rule. || What must the students bring? || O que os alunos precisam trazer? || our notebooks
~~ You [don't have to] work late today. The office closes early. || What is not necessary today? || O que não é necessário hoje? || work late
~~ You [must] show your ticket before you get on this train. || What must the passenger show? || O que o passageiro deve mostrar? || your ticket
~~ We [shouldn't] leave rubbish in the park. Let's use the bins. || What should people avoid leaving? || O que as pessoas devem evitar deixar? || rubbish
""", "Dê em inglês uma regra, um conselho e algo que não é necessário para uma atividade familiar.", "We have to bring a ticket. We should arrive early. We don't have to bring food because there is a café.")

add("A2", "Combinar e alterar horários", "Propor um horário e entender uma alteração simples de compromisso.", "conversation", "FUTURE / Present continuous for future use",
"O presente contínuo pode expressar compromisso combinado. Instead sinaliza substituição. Confirme o horário novo para não manter a opção cancelada.", """
~~ We're meeting at [three] instead of two because lunch is late. || What is the new meeting time? || Qual é o novo horário? || three
~~ We're studying on [Thursday] instead of Wednesday. Our tutor is free then. || What is the new study day? || Qual é o novo dia de estudo? || Thursday
~~ I'm seeing the manager at [ten] instead of nine tomorrow. || What is the new appointment time? || Qual é o novo horário da reunião? || ten
~~ We're taking the [Friday] train instead of the Saturday one. || On which day will they travel? || Em qual dia eles vão viajar? || Friday
~~ The club is meeting at [six] instead of five this evening. || What time will the club meet? || A que horas o clube se encontrará? || six
""", "Escreva em inglês uma mensagem alterando um compromisso. Diga qual era a opção, proponha outra e peça confirmação.", "Hi, can we meet on Thursday instead of Tuesday? I have a class on Tuesday. Is four o'clock OK for you?")

add("A2", "Expressar sentimentos e explicar por quê", "Descrever uma reação simples e conectá-la a uma razão.", "description", "CONJUNCTIONS / Subordinating; ADJECTIVES",
"Because introduz a razão de uma reação. Excited e worried descrevem estados de pessoas. A razão pode ser boa ou ruim independentemente da intensidade.", """
~~ I'm [happy] because my sister is visiting us today. || How does the speaker feel? || Como a pessoa se sente? || happy
~~ I'm [nervous] because this is my first presentation. || How does the student feel? || Como o estudante se sente? || nervous
~~ We're [pleased] because we finished the project on time. || How does the team feel? || Como a equipe se sente? || pleased
~~ I'm [tired] because the journey was very long. || How does the traveller feel? || Como o viajante se sente? || tired
~~ I'm [excited] because our favourite band is playing tonight. || How does the speaker feel? || Como a pessoa se sente? || excited
""", "Escreva três frases em inglês sobre sentimentos em situações diferentes. Em cada uma, explique uma razão com because.", "I'm excited because I'm starting a new class. I'm a little nervous because I don't know anyone. I'm happy because my friend is coming too.")

add("A2", "Descrever pessoas e mudanças", "Comparar uma situação passada com uma atual usando descrição simples.", "description", "PAST / Past simple; ADJECTIVES / Comparatives",
"Was e were descrevem o passado; now marca o presente. A mudança pode ser de tamanho, localização ou situação. Preserve o contraste temporal.", """
~~ My hair was long last year. Now it is [short]. || What is the speaker's hair like now? || Como está o cabelo agora? || short
~~ Our class was small. Now it is [large] because ten new students joined. || What is the class like now? || Como está a turma agora? || large
~~ Our office was noisy. The new one is [quiet]. || What is the new office like? || Como é o novo escritório? || quiet
~~ The old hotel was expensive. This one is [cheap]. || What is this hotel like? || Como é este hotel? || cheap
~~ The park was dark. With the new lights it is [bright]. || What is the park like now? || Como está o parque agora? || bright
""", "Descreva em inglês como era um lugar conhecido e como é agora. Dê três detalhes simples.", "Our library was small and dark. Now it is bigger and bright. There are more chairs, and the reading room is quiet.")

add("A2", "Escrever mensagens práticas", "Compreender e produzir uma mensagem breve com uma providência clara.", "message", "CLAUSES / Imperatives; PRONOUNS / Object",
"Please e thank you ajudam no tom da mensagem. Uma mensagem prática precisa dizer o que a outra pessoa deve fazer, não só o assunto.", """
~~ Please [feed] the cat at six. The food is in the cupboard. Thanks! || What should the reader do at six? || O que a pessoa deve fazer às seis? || feed
~~ Please [bring] your drawing to class tomorrow. We will share our ideas. || What action does the teacher request? || Qual ação o professor pede? || bring
~~ Please [check] the dates in the file before our meeting. Thanks, Ravi. || What should the colleague do? || O que o colega deve fazer? || check
~~ Please [collect] your tickets at the desk before departure. || What should the passenger do? || O que o passageiro deve fazer? || collect
~~ Please [return] the ball to the club after the game. Thank you! || What should the player do afterwards? || O que o jogador deve fazer depois? || return
""", "Escreva em inglês uma mensagem de quatro frases solicitando uma providência. Inclua prazo, uma informação útil e agradecimento.", "Hi Kim. Please bring two cups to the picnic on Sunday. We are meeting at eleven near the park gate. Thank you!")

add("A2", "Explicar um problema simples", "Descrever um problema cotidiano e solicitar uma solução previsível.", "services", "NEGATION; MODALITY / Can; VERBS / Types",
"Doesn't work identifica falha; is missing identifica falta. Diga qual é o problema antes de pedir ajuda. A solução pedida deve corresponder ao problema descrito.", """
~~ The lamp [doesn't work]. Can I use the other one? || What is wrong with the lamp? || Qual é o problema da luminária? || doesn't work
~~ My name is [missing] from the class list. Can you check it? || What is wrong with the name on the list? || Qual é o problema com o nome na lista? || missing
~~ This file is [empty]. Could you send it again? || What is wrong with the file? || Qual é o problema do arquivo? || empty
~~ This ticket is for the [wrong day]. Can I change it? || What is wrong with the ticket? || Qual é o problema da passagem? || wrong day
~~ My drink is [cold]. Could I have a hot one, please? || What is wrong with the drink? || Qual é o problema da bebida? || cold
""", "Descreva em inglês um problema em casa, estudo ou serviço. Diga o que aconteceu e peça uma solução simples.", "Hello. My room key doesn't work. I can't open the door. Could you give me another key, please? My room is number twelve.")

add("A2", "Repassar informações essenciais", "Selecionar dados principais de um aviso familiar e repassá-los sem mudança.", "mediation", "PREPOSITIONS; CONJUNCTIONS / Coordinating",
"Ao repassar informações, diferencie data, lugar e instrução. Uma frase curta e fiel é mais útil que copiar dados que não foram pedidos.", """
~~ The family lunch is on Sunday at [noon]. Please bring a dessert. || At what time is lunch? || A que horas é o almoço? || noon
~~ The school trip leaves on Friday at [eight]. Bring a coat. || What time does the trip leave? || A que horas sai a excursão? || eight
~~ The team call starts at [half past two]. Use the link in your email. || At what time does the call start? || A que horas começa a chamada? || half past two
~~ The guided tour starts at [ten]. Meet at the north entrance. || At what time does the tour start? || A que horas começa a visita? || ten
~~ The community film begins at [seven]. Seats are free. || At what time does the film begin? || A que horas começa o filme? || seven
""", "Avisos fictícios: 'Art workshop: Saturday at ten, Room Blue. Bring a pencil.' 'Music club: Sunday at four, main hall.' Em inglês, convide alguém para uma das atividades e transmita as informações necessárias.", "Would you like to come to the art workshop? It is on Saturday at ten in Room Blue. Please bring a pencil. We can meet at the entrance.")

add("B1", "Narrar uma sequência de acontecimentos", "Relatar um acontecimento familiar com ordem temporal, causa e desfecho.", "description", "PAST / Past simple; DISCOURSE MARKERS",
"Afterwards e eventually ordenam acontecimentos. O passado simples mantém a linha principal da narrativa. A pergunta exige distinguir o primeiro plano do desfecho.", """
I planned a quiet evening, but my neighbour called because his dog was missing. We searched the street together. ~~ We [eventually] found the dog behind the bakery, where someone had left a bowl of water. || Where did they find the dog? || Procure o lugar em que a busca terminou. || behind the bakery
Our class wanted to record a short play. We borrowed a camera, but the battery ran out halfway through. ~~ [Afterwards], we borrowed a phone and finished recording in the courtyard. || Where did the class finish recording? || Localize o lugar usado na etapa final. || in the courtyard
The delivery arrived after the shop had closed. I called the driver and explained that nobody was at the main entrance. ~~ [Finally], he left the boxes with the security guard at the side entrance. || Who received the boxes? || Identifique quem recebeu a entrega no fim. || the security guard
We missed the coach because the underground stopped between stations. We checked the timetable and found another route. ~~ [In the end], we reached the village by local train. || How did they reach the village? || Identifique o transporte usado para chegar ao destino. || by local train
The outdoor concert stopped when it began to rain. Volunteers moved the chairs and instruments while the audience waited. ~~ [Later], the musicians performed in the school hall. || Where did the musicians perform after the rain? || Procure o novo local da apresentação. || in the school hall
""", "Tell a friend about a day when a plan changed. Explain the original plan, two things that happened, and the final result. Use time expressions to make the order clear.", "Last Saturday I planned to take a bus to the coast. First, I checked the weather and packed a picnic. Then I discovered that the bus service was cancelled. My friend suggested a walk by the river instead. We bought some sandwiches and met there at eleven. Eventually, the rain stopped and we spent a pleasant afternoon outside. The day was different from our plan, but we still enjoyed it.")

add("B1", "Situar uma ação em andamento no passado", "Distinguir contexto em andamento e acontecimento que o interrompe.", "description", "PAST / Past continuous; Past simple",
"O passado contínuo constrói o pano de fundo; o passado simples destaca o evento. While costuma introduzir a ação que já estava em andamento.", """
The family was preparing dinner when the lights went out. Nobody could see the cooker, so they decided to stop cooking. ~~ My brother [was looking] for a torch when the lights came back on. || What was the brother looking for? || Procure o objeto da ação que estava em andamento. || a torch
I was revising in the library when my tutor called. She wanted to move our appointment because a room was unavailable. ~~ I [was reading] a history article when the phone rang. || What was the student reading? || Identifique o material que o estudante lia. || a history article
We were discussing the new design when the client joined the call. He asked about a feature we had not seen before. ~~ Our colleague [was sharing] a diagram when the connection failed. || What was the colleague sharing? || Procure o material mostrado antes da falha. || a diagram
I was waiting at the station when an announcement changed our platform. The train was due in five minutes. ~~ Several passengers [were buying] snacks when the announcement started. || What were several passengers buying? || Identifique o que os passageiros compravam. || snacks
The club was setting up a small exhibition when a storm arrived. We carried everything into the nearest building. ~~ The volunteers [were hanging] photographs when the first drops fell. || What were the volunteers hanging? || Procure os itens que os voluntários penduravam. || photographs
""", "Describe a moment when something interrupted an activity. Say what you and another person were doing, what happened, and how you reacted.", "I was preparing dinner while my flatmate was working at her desk. Suddenly, we heard a loud noise outside. A branch had fallen across the road. We checked that nobody was hurt and called the building manager. While we were waiting, we warned our neighbours about the branch. Fortunately, a worker removed it before the evening traffic became busy.")

add("B1", "Conectar experiências ao presente", "Descrever uma experiência e distinguir duração até agora de evento concluído.", "description", "PAST / Present perfect simple; PREPOSITIONS",
"For acompanha duração; since acompanha ponto inicial. O presente perfeito conecta experiência ou situação ao presente. Uma data passada concluída costuma exigir passado simples.", """
I moved into this flat in 2022. I still live here and know most of the people in the building. ~~ I [have lived] here since 2022, and the neighbours have always been helpful. || Since which year has the speaker lived there? || Procure o ano de início, não uma duração. || 2022
Our reading group started two years ago and still meets every month. We have tried several kinds of books. ~~ We [have read] three novels together this term. || How many novels have they read this term? || Identifique a quantidade concluída até agora. || three novels
I joined the company in March. I work with the same team, although our office has moved. ~~ I [have worked] with this team since March. || Since which month has the speaker worked with the team? || Procure o mês que marca o início. || March
This is my first visit to Canada. Before this trip, I had only travelled within my own country. ~~ I [have never been] to Canada before, so everything feels new. || Which country is the speaker visiting for the first time? || Identifique o país da primeira visita. || Canada
The sports club opened six months ago. My friends and I joined on the first day and still go every week. ~~ We [have been] members for six months. || How long have they been members? || Procure a duração da participação. || six months
""", "Write a short update about something you have done or experienced recently. Include one unfinished period with for or since and one completed event with a past time.", "I have studied photography for six months, and I have taken pictures in several parts of my city. I have learned how to use light more carefully. Last weekend I visited the old market with my class. We took photos of the buildings and discussed our results afterwards. I have enjoyed the course so far, and I want to continue next term.")

add("B1", "Explicar planos e razões", "Apresentar um plano pessoal ou coletivo e justificar escolhas práticas.", "description", "FUTURE / Future with be going to; CONJUNCTIONS",
"To e so that conectam ação e finalidade. Um plano coerente identifica ação, motivo e condição prática. Uma intenção não equivale a resultado garantido.", """
My grandparents live far away, and we have not seen each other for months. I have saved enough money for a visit. ~~ I'm going to travel in April [so that] we can celebrate my grandmother's birthday together. || What celebration is the journey planned around? || Identifique a celebração que motiva a viagem. || my grandmother's birthday
Our study group finds the textbook difficult. We want to review the main ideas before the exam rather than read every chapter again. ~~ We're going to make a shared summary [to] organise the key points. || What will the study group make? || Procure o produto que o grupo planeja criar. || a shared summary
Our team often answers the same customer questions. A short guide could save time and make our answers more consistent. ~~ We're going to write a guide [so that] new staff can find answers quickly. || Who will especially benefit from the guide? || Identifique o público citado como beneficiário. || new staff
We want to visit several villages, but buses only run twice a day. There are four of us, so sharing a car is affordable. ~~ We're going to hire a car [to] visit the smaller villages. || What will the group hire? || Identifique o meio que o grupo pretende contratar. || a car
Our club would like more families to join. Some parents cannot attend activities that finish late in the evening. ~~ We're going to hold a morning event [so that] parents with young children can come. || When will the new event take place? || Procure o período escolhido para facilitar a participação. || a morning event
""", "Explain a plan for an activity you care about. Describe the aim, two practical choices with reasons, and one thing you still need to arrange.", "We are going to organise a small book exchange at our building. We want neighbours to meet and share books they no longer need. We will use the entrance hall because everyone passes through it. We are going to hold it on Sunday so that people who work during the week can come. We still need to ask the building manager for permission and find two tables.")

add("B1", "Prever consequências possíveis", "Explicar uma consequência futura dependente de uma condição realista.", "opinion", "CLAUSES / Conditional; FUTURE / Future simple",
"If com presente e will com verbo base descrevem uma possibilidade futura. A consequência depende da condição; não se trata de fato já ocorrido.", """
We want to cook for our friends on Saturday, but the kitchen is small. We can prepare most dishes before they arrive. ~~ If everyone arrives on time, we [will eat] together at seven. || At what time could they eat together? || Identifique o horário condicionado à chegada pontual. || at seven
The tutor can offer an extra session if enough students ask for it. We need to send our requests today. ~~ If six people sign up, the class [will have] an extra session on Friday. || On which day could the extra session happen? || Procure o dia da sessão possível. || on Friday
Our supplier has not confirmed the delivery yet. We have another supplier who can help if necessary. ~~ If the parts don't arrive tomorrow, we [will contact] the second supplier. || Who will the team contact if the parts do not arrive? || Identifique o plano dependente da falha na entrega. || the second supplier
We have booked an outdoor tour, but the weather may be poor. The visitor centre has an interesting indoor exhibition. ~~ If it rains, we [will visit] the exhibition instead. || What is the alternative in case of rain? || Localize a alternativa para o caso de chuva. || the exhibition
Our club wants to run another beginners' class. A volunteer has offered to teach if a room is available. ~~ If the hall is free, we [will start] the new class in June. || In which month could the class start? || Identifique o mês que depende da sala disponível. || in June
""", "Describe a realistic plan with two possible conditions. Explain what you will do in each case, then say which result you hope for.", "We want to have a picnic next weekend. If the weather is warm, we will meet in the park and bring lunch. If it rains, we will meet at my flat and cook together instead. I will send a message on Friday after checking the forecast. I hope we can go outside, but both plans will give us time to see each other.")

add("B1", "Dar conselhos com alternativas", "Sugerir opções para um problema familiar e explicar uma vantagem de cada uma.", "opinion", "MODALITY / Should; Could",
"Should recomenda; could oferece possibilidade. Um conselho útil considera as necessidades da outra pessoa. A atividade não pede orientação médica, jurídica ou financeira.", """
My flatmate is tired of studying at home because the house is noisy in the evening. She needs somewhere nearby and free. ~~ She [could] try the public library, which has a quiet room until eight. || Which place is suggested for studying? || Identifique o lugar recomendado para estudar. || the public library
A classmate understands grammar but rarely practises speaking. She is nervous about talking to people she does not know. ~~ She [should] begin with a conversation partner from our class. || Who is suggested as a first conversation partner? || Procure alguém familiar para a prática inicial. || a conversation partner from our class
Our colleague receives too many messages while writing reports. He wants to concentrate without missing urgent requests. ~~ He [could] set two short periods each day for checking routine messages. || What could he set aside each day? || Procure a sugestão sobre como organizar mensagens comuns. || two short periods
My friend wants to explore the city but finds guided tours expensive. She enjoys walking and learning about local buildings. ~~ She [should] look for a free walking route at the visitor centre. || What should the friend look for? || Identifique a alternativa sugerida ao passeio caro. || a free walking route
The new club member wants to join the weekly ride but is unsure about the pace. She has only recently started cycling. ~~ She [could] join the beginners' group for the first ride. || Which group is recommended for the first ride? || Procure o grupo sugerido para começar. || the beginners' group
""", "A friend wants to practise English but has little time. Suggest two options, explain a benefit of each, and ask which one fits their routine.", "You could listen to a short English recording on your way to work. That would let you practise without finding extra time. You could also send voice messages to a classmate twice a week. This might help you speak more confidently. I think you should start with one small habit rather than several activities at once. Which option would be easier for you?")

add("B1", "Comparar opções com critérios", "Explicar uma preferência levando em conta vantagens e limitações familiares.", "opinion", "ADJECTIVES / Comparatives; CONJUNCTIONS",
"Although e but permitem reconhecer uma limitação sem abandonar a escolha. Compare critérios equivalentes, como tempo, custo e ambiente.", """
We looked at two flats. One was larger, but it was far from both our workplaces and had little public transport nearby. ~~ We chose the smaller flat because it was [closer] to work. || What practical advantage decided the choice? || Identifique o critério que decidiu a escolha do apartamento. || closer
Two courses cover the same topics. The evening class has more students, while the weekend class offers more individual support. ~~ I prefer the weekend class because the groups are [smaller]. || Why does the learner prefer the weekend class? || Procure a característica dos grupos usada como razão. || smaller
We tested two ways of sharing documents. The new system takes longer to learn but makes older files easier to find. ~~ We chose it because finding the right version is [easier]. || What is easier with the chosen system? || Identifique a ação que a nova ferramenta facilita. || finding the right version
We could fly or take the train. Flying was quicker, but the airport transfer would add both time and cost. ~~ We chose the train because the station was [nearer] our hotel. || What was nearer the hotel? || Procure o ponto de transporte mais próximo do hotel. || the station
The club considered a park and an indoor hall. The hall cost more, but it offered shelter and a suitable entrance for everyone. ~~ We chose the hall because it was [more accessible]. || Which feature supported the choice of the hall? || Identifique o critério de acesso considerado na escolha. || more accessible
""", "Compare two courses, places or travel options. Explain two advantages, one disadvantage, and your final preference with a reason.", "I can take an evening class nearby or an online course at home. The evening class would give me more chances to talk to other learners. However, I sometimes finish work late. The online course is more flexible and costs less, but I would need to organise my own speaking practice. I prefer the online course because it fits my timetable. I could join a weekend conversation group as well.")

add("B1", "Resolver uma reclamação cotidiana", "Explicar um problema de serviço, fornecer detalhes e pedir uma providência possível.", "services", "PAST / Present perfect simple; MODALITY / Could",
"Uma reclamação clara distingue produto pedido, problema observado e solução solicitada. Would like ou could you mantêm a cortesia sem esconder a necessidade.", """
I ordered a small bookshelf online. The box arrived this morning, but two shelves were missing, so I could not finish putting it together. ~~ I [would like] you to send the missing shelves rather than replace the whole item. || What solution does the customer request? || Procure a solução específica solicitada. || send the missing shelves
I paid for a language workshop on Saturday. The confirmation says Sunday, when I have another appointment. ~~ [Could you] move my booking back to Saturday, please? || To which day should the booking be moved? || Identifique o dia originalmente desejado. || Saturday
We received ten printed posters, but they have the old address. I checked our email and the correct address was in the final file. ~~ We [would prefer] a corrected print run before the event. || What does the team prefer? || Procure a providência que corrige o material. || a corrected print run
My room is next to the lift, although I booked a quiet room. I have already tried closing the window, but the noise is still loud. ~~ I [would appreciate] a room further from the lift, if one is available. || What kind of room does the guest request? || Identifique a localização solicitada para o novo quarto. || a room further from the lift
The café charged me for two meals, but I only ordered one. I have the receipt and can show what I ordered. ~~ [Could you] check the bill and return the extra charge, please? || Which document can the customer show? || Identifique o comprovante disponível. || the receipt
""", "Write a polite message about a fictional service problem. Include the booking or product, what went wrong, one useful detail, and the solution you would like.", "Hello. I booked two places on the morning city tour for Saturday. My confirmation shows the afternoon tour instead. We cannot attend in the afternoon because our train leaves at three. Could you move our booking to the morning tour, please? My booking reference is ABC123. If there are no places left, please let me know what other options are available. Thank you for your help.")

add("B1", "Entender instruções com condições", "Identificar etapas e condições necessárias para realizar uma tarefa familiar.", "reading", "CLAUSES / Conditional; Imperatives",
"Before, unless e only after estabelecem condições. Uma etapa necessária não é uma sugestão opcional. Ao relatar instruções, mantenha a ordem original.", """
The plant label says to check the soil before adding water. The surface may look dry while the soil below is still wet. ~~ Add water [only if] the soil feels dry beneath the surface. || What should feel dry before adding water? || Procure o que precisa estar seco antes de regar. || the soil
The assignment asks us to choose a topic and get the tutor's approval. We should not begin the interview before that approval. ~~ Start the interview [only after] the tutor approves your topic. || What must the tutor approve first? || Identifique o requisito para começar a entrevista. || your topic
The new printer uses a code on the screen. A document stays in the queue until the person who sent it enters that code. ~~ Enter the code [before] collecting your printed pages. || What must users enter? || Procure a informação necessária para liberar a impressão. || the code
The hostel sends an entry code on the day of arrival. Guests should call reception if it has not arrived by four. ~~ Call reception [unless] you have received the entry code by four. || Who should guests call if the code is missing? || Identifique quem deve ser contatado se faltar o código. || reception
The club lends equipment after a safety introduction. Even experienced visitors need to attend the short introduction once. ~~ Borrow the equipment [only after] attending the safety introduction. || What must visitors attend first? || Identifique a etapa obrigatória antes do empréstimo. || the safety introduction
""", "Explain a familiar procedure to a new participant. Give three steps and include one condition that must be met before a later step.", "First, choose a book from the exchange shelf and check that it is complete. Then write its title and your name in the notebook. You can take the book home only after a volunteer has checked the record. When you finish reading, bring it back or replace it with another suitable book. If you are unsure whether your book is suitable, ask a volunteer before leaving it.")

add("B1", "Repassar uma mensagem recebida", "Transmitir o conteúdo principal de uma mensagem, identificando quem a enviou.", "mediation", "REPORTED SPEECH; PAST / Past simple",
"Said e asked identificam uma mensagem recebida. Ao repassar, preserve a pessoa, a providência e o prazo. Não acrescente uma aprovação que a fonte não deu.", """
My sister left a message while I was out. She cannot bring our uncle home because her car is being repaired. ~~ She [said] that our uncle needs a lift on Tuesday afternoon. || When does the uncle need a lift? || Procure o horário que deve ser repassado. || Tuesday afternoon
Our tutor sent an email about the class project. She wants to see our questions before we contact anyone. ~~ She [asked] us to send the interview questions by Thursday. || By which day should the questions be sent? || Identifique o prazo da mensagem da tutora. || Thursday
The manager called while the team was at lunch. She cannot join the morning meeting, but she still needs our update. ~~ She [said] that she wants a short written summary before noon. || What does the manager want before noon? || Procure o produto solicitado pela gerente. || a short written summary
The guesthouse owner sent a message about arriving late. Nobody will be at reception after ten, but a key can be left in a safe place. ~~ He [asked] us to confirm our arrival time this evening. || What should the guests confirm? || Identifique a informação pedida pelo anfitrião. || our arrival time
The community organiser spoke to me after the rehearsal. She likes the programme but needs to check the room before confirming the event. ~~ She [said] that the room has not been confirmed yet. || What is still unconfirmed? || Procure o detalhe que continua pendente. || the room
""", "Message from a fictional tutor: 'Please send your two topic ideas by Wednesday. I will choose one on Friday. Do not contact the interview guest yet.' Relay the message to a classmate in English without changing the instructions.", "Our tutor asked us to send two topic ideas by Wednesday. She said she would choose one on Friday. We should not contact the interview guest yet, because the topic has not been selected. Let's prepare the ideas together tomorrow and check that we can explain why each one would make an interesting interview.")

add("B1", "Pedir esclarecimento e reparar entendimento", "Identificar uma informação ambígua e formular uma pergunta para esclarecê-la.", "clarification", "QUESTIONS / Wh-; REPORTED SPEECH",
"Do you mean...? e Could you explain...? permitem conferir interpretação. Um pedido de esclarecimento deve indicar exatamente qual parte ficou incerta.", """
My neighbour asked me to put the parcel by the back door. Our building has two back entrances, one near the bins and one near the garden. ~~ [Do you mean] the entrance near the garden or the one by the bins? || What is unclear in the original request? || Identifique a informação ambígua no pedido. || the entrance
The task says to write a short response, but it does not give a word limit. Our earlier assignments had different limits. ~~ [Could you explain] how long the response should be? || Which detail does the student ask about? || Procure o detalhe da tarefa que precisa de esclarecimento. || how long the response should be
My colleague said the file should be ready soon. I need it for a client meeting and cannot tell whether soon means today or next week. ~~ [Do you mean] it will be ready today? || What does the speaker need to clarify? || Identifique o prazo que precisa ser esclarecido. || today
A sign says that the ticket covers local journeys. I am not sure whether the airport bus is included. ~~ [Could you tell me] whether this ticket includes the airport bus? || Which service is the passenger asking about? || Identifique o serviço cuja inclusão é incerta. || the airport bus
The coach asked us to wear suitable shoes. Some of us are new to the activity and do not know what suitable means here. ~~ [Could you explain] what kind of shoes we need? || What equipment needs clarification? || Procure o equipamento mencionado na dúvida. || shoes
""", "Choose a fictional message with an unclear time, place or instruction. Quote the unclear point, ask a specific question, and say how the answer will help you act.", "You said that we should meet near the library, but there are two entrances. Do you mean the main entrance on King Street or the smaller one beside the park? I will be coming from the station, so knowing the entrance will help me choose the right bus stop. Please let me know before tomorrow morning.")

add("B1", "Expressar possibilidade sem certeza", "Distinguir uma hipótese plausível de um fato confirmado em contexto familiar.", "opinion", "MODALITY / May; Might; Could",
"Might, may e could marcam possibilidade. Uma pista pode apoiar uma interpretação sem comprová-la. Não transforme talvez em certeza ao responder.", """
My flatmate's coat is on the chair, but I cannot hear her. Her bicycle is outside, so she probably has not gone far. ~~ She [might be] in the garden, but I haven't checked. || Which place is suggested as a possibility? || Procure o lugar apresentado como hipótese, sem confirmação. || the garden
Our tutor has not replied today. The timetable shows that she teaches several classes on Mondays. ~~ She [may be] busy with classes, although we don't know for sure. || What possible explanation is offered? || Identifique a explicação possível para a falta de resposta. || busy with classes
The screen went blank just after the battery warning. We have not tested another power cable yet. ~~ The battery [could be] empty, but we should check the charger as well. || What might be empty? || Identifique a hipótese que ainda precisa de verificação. || the battery
The road is closed ahead, and we can see workers near the bridge. There is no sign explaining the reason. ~~ They [might be] repairing the bridge; we need to ask about another route. || What structure might the workers be repairing? || Procure a estrutura mencionada na hipótese. || the bridge
The club garden is unusually quiet today. A message last week mentioned a possible change because of the weather. ~~ The group [may have] moved the activity indoors, but I haven't seen a confirmation. || Where might the activity have moved? || Identifique o local alternativo ainda não confirmado. || indoors
""", "Describe a fictional situation with two possible explanations. Say what you know, what you only think may be true, and how you could check.", "The library is closed this afternoon, although the usual timetable says it should be open. There is a light on inside, but I cannot see any visitors. The staff might be attending a meeting, or the building may have a maintenance problem. I do not know the reason yet. I could check the library website or call the information desk before coming back tomorrow.")

add("B1", "Defender uma opinião com razões", "Expressar uma opinião familiar e apoiá-la com razões e um exemplo.", "opinion", "CONJUNCTIONS / Subordinating; DISCOURSE MARKERS",
"In my view apresenta posição; for example acrescenta ilustração. Uma razão explica a escolha; um exemplo mostra como ela pode funcionar, sem provar uma regra universal.", """
Some friends prefer to keep all group chats open throughout the day. I find it difficult to focus when my phone keeps making a sound. ~~ [In my view], turning off routine notifications helps us concentrate during meals. || When does the speaker suggest turning off notifications? || Identifique a situação prática à qual a opinião se aplica. || during meals
Our class is discussing whether projects should always be individual. I learned useful skills when I worked with a partner last term. ~~ I [believe] some pair projects are helpful because learners can explain ideas to each other. || What can learners do for each other? || Procure a razão apresentada para trabalhar em dupla. || explain ideas
Our team is considering a weekly planning meeting. At present, people often start the same task without knowing someone else has begun it. ~~ I [think] a short meeting would help us avoid doing the same work twice. || What problem could the meeting help avoid? || Identifique o problema citado como justificativa. || doing the same work twice
A friend thinks visitors should only see the most famous attractions. I enjoy finding smaller places where local people spend time. ~~ [For me], visiting a neighbourhood café is a good way to learn about daily life. || Which place illustrates the speaker's opinion? || Procure o exemplo concreto dado pela pessoa. || a neighbourhood café
The club wants to buy new equipment before inviting more members. Some of us think we should first ask what people want to do. ~~ [In my opinion], a short survey would help us choose equipment that people will use. || What action does the speaker recommend before buying equipment? || Identifique a ação sugerida antes da compra. || a short survey
""", "Give your opinion about a familiar question, such as studying with others or spending time outdoors. Include two reasons and one example, then invite another opinion.", "I think studying with another learner can be useful. First, we can explain difficult points to each other, which helps us notice what we do not understand. Second, it is easier to continue when someone is expecting us. For example, my classmate and I meet for twenty minutes after each lesson. We compare notes and practise new expressions. Individual study is important too. What do you find most helpful?")

add("B1", "Avaliar uma experiência cultural", "Descrever uma obra ou atividade cultural e justificar uma recomendação simples.", "creative", "ADJECTIVES; CONJUNCTIONS; PAST / Past simple",
"Uma avaliação combina descrição, reação e razões. Diferencie aspectos da obra de uma preferência pessoal. A recomendação deve corresponder ao público descrito.", """
I watched a film about two sisters who open a bakery. The story moved slowly at first, but their conversations felt natural and funny. ~~ I would recommend it to people who enjoy [family stories]. || What kind of stories does the recommended audience enjoy? || Identifique o tipo de história de que o público recomendado gosta. || family stories
Our class visited a photography exhibition about city life. Each photograph had a short explanation that helped us understand the place. ~~ The exhibition was especially useful for learning about [local history]. || What subject did the exhibition help visitors learn about? || Procure o assunto que a exposição ajudou a compreender. || local history
A colleague recommended a podcast about everyday design. The hosts explain ordinary objects without using much technical language. ~~ I liked the episode about [public signs] because it made me notice details on my journey to work. || What was the topic of the episode? || Identifique o tema do episódio comentado. || public signs
We joined a walking tour through the old harbour. The guide told clear stories but left very little time for questions. ~~ I enjoyed the tour, although I wanted more time for [questions]. || What did the visitor want more time for? || Procure a limitação apontada na avaliação. || questions
The community theatre performed a comedy in a small hall. The actors used the audience's suggestions to change parts of the story. ~~ The best part was the way the actors included [the audience]. || Who did the actors include in the performance? || Identifique quem foi incorporado à apresentação. || the audience
""", "Write a short review of a real or imaginary book, film, exhibition or event. Describe it briefly, give a positive point and a limitation, and say who might enjoy it.", "I recently visited a small exhibition about the history of our market. It combined old photographs with recordings of local shopkeepers. The recordings were my favourite part because they made the history feel personal. Some signs were rather small, so they were difficult to read in a busy room. I would recommend the exhibition to anyone interested in everyday life in the city. Allow about an hour for your visit.")

add("B1", "Contar uma história e minha reação", "Relatar uma história curta, conectar eventos e explicar uma reação pessoal.", "description", "PAST / Past simple; Past perfect simple",
"O passado perfeito pode mostrar algo anterior a outro evento passado. A reação explica como a pessoa interpretou a experiência, não muda a ordem dos fatos.", """
I opened an old book while helping my aunt move. A letter fell out, and I recognised my grandfather's handwriting. ~~ He [had written] it before I was born, so finding it made me curious about his life. || Whose handwriting did the speaker recognise? || Identifique de quem era a letra reconhecida. || my grandfather's
During a class visit, our guide showed us a small painting. At first it seemed ordinary, but then she explained its story. ~~ A former pupil [had painted] it during a difficult year, and the class had kept it as a memory. || Who painted the picture? || Procure a pessoa responsável pela pintura. || a former pupil
I arrived at work expecting a normal day. My team asked me to come into the meeting room, where everyone was waiting. ~~ They [had prepared] a small celebration because I had finished my training. || What achievement did the team celebrate? || Identifique a conquista que motivou a surpresa. || finished my training
We returned to a village we had visited years earlier. The owner of a café recognised us and brought out an old photograph. ~~ She [had kept] the photograph from our first visit, which made us feel very welcome. || What had the café owner kept? || Procure o objeto guardado da visita anterior. || the photograph
At the club's anniversary, a member brought a box of handmade cards. Each one described something the club had helped someone learn. ~~ The members [had written] them in secret, and the organiser was moved by their messages. || What had the members written? || Identifique o que os membros prepararam em segredo. || handmade cards
""", "Tell a short story with a surprising or meaningful moment. Explain what happened before that moment and why it affected the people involved.", "When I visited my old school, I expected to see different teachers and unfamiliar rooms. Then I noticed a drawing outside the library. Our class had made it years earlier for a school festival, and I had forgotten about it. A teacher told me that pupils still used it to learn about local birds. I felt proud because something we had made for one event was still useful. I took a photo to share with my former classmates.")

add("B1", "Negociar um convite", "Aceitar ou recusar parcialmente um convite e propor uma alternativa viável.", "conversation", "MODALITY / Could; Would; FUTURE",
"Would love to expressa interesse; but introduz impedimento. Oferecer alternativa ajuda a manter o contato. Interesse não significa aceitar qualquer condição.", """
A friend invited me for dinner on Friday, but I promised to help my aunt that evening. I would still like to meet soon. ~~ I [could come] on Saturday instead, if that works for you. || Which alternative day is proposed? || Identifique o dia alternativo proposto. || Saturday
My study partner wants to revise before breakfast. I travel a long way and cannot arrive that early. ~~ I [would prefer] to meet after the afternoon class. || When does the learner prefer to meet? || Procure a alternativa de horário proposta. || after the afternoon class
Our team has been invited to an evening workshop. Two colleagues cannot stay late because they collect their children from school. ~~ We [could join] the online session during lunch instead. || Which session is suggested as an alternative? || Identifique a sessão que facilita a participação. || the online session
Some friends invited me on a long walk during our trip. I enjoy walking, but I need to leave the town before the afternoon. ~~ I [would be happy] to join the first part and return after breakfast. || Which part of the walk can the speaker join? || Procure a participação possível, sem ampliar a aceitação. || the first part
The club invited us to perform at a festival. We cannot bring a full band, but two musicians are available. ~~ We [could offer] a shorter performance with two musicians. || What kind of performance is offered? || Identifique a alternativa apresentada pelo grupo. || a shorter performance
""", "Reply to a friendly invitation you cannot accept exactly as proposed. Show interest, explain the difficulty briefly, and suggest a specific alternative.", "Thanks for inviting me to the museum on Sunday morning. I would love to come, but I am helping my family until lunchtime. Could we meet at two instead? The museum stays open until six, so we would still have plenty of time. If the afternoon is not convenient, I could go with you next Saturday. Let me know what works best for you.")

add("B1", "Cooperar e distribuir tarefas", "Identificar necessidades de uma tarefa conjunta, atribuir papéis e confirmar um próximo passo.", "cooperation", "MODALITY / Can; FUTURE; QUESTIONS",
"Uma cooperação clara conecta pessoa, tarefa e prazo. Can volunteer oferece participação; will take care of assume uma tarefa. Não confunda sugestão de papel com acordo confirmado.", """
We are preparing a family meal for twelve people. My aunt is cooking the main dish, but nobody has planned the drinks. ~~ I [will take care of] the drinks and bring them before noon. || What responsibility does the speaker take? || Identifique a tarefa assumida pela pessoa. || the drinks
Our group has to present a local history project. We have collected information but still need to organise the pictures. ~~ Nina [can organise] the pictures while the rest of us write the captions. || What can Nina organise? || Procure a tarefa atribuída a Nina. || the pictures
We are preparing a product demonstration. The screen is ready, but someone needs to check whether the sound works in the meeting room. ~~ Omar [will check] the sound before the guests arrive. || What will Omar check? || Identifique a tarefa técnica de Omar. || the sound
Four of us are planning a weekend trip. We have chosen the town, but accommodation is still undecided. ~~ Mei [will compare] guesthouses and send us two options tonight. || What will Mei compare? || Procure as opções que Mei verificará. || guesthouses
The community garden is opening to visitors. We need a welcome desk, signs and a person to guide small groups. ~~ Theo [can lead] the first tour while we finish the signs. || Which activity can Theo lead? || Identifique a atividade que Theo pode assumir. || the first tour
""", "Plan a small shared activity. Identify three tasks, assign each to a fictional person, and explain how you will check that everyone is ready.", "For our book exchange, I will contact the building manager and confirm the room by Wednesday. Amira can prepare the signs because she enjoys drawing. Ben will collect two folding tables from the club. We should meet for ten minutes on Friday to check that everything is ready. If anyone has a problem with their task, they can tell the group early so that we can help.")

add("B1", "Relatar resultados de uma tarefa", "Produzir um relato factual curto distinguindo o que foi feito e o que falta fazer.", "writing", "PAST / Past simple; Present perfect simple; DISCOURSE MARKERS",
"Um relato curto identifica objetivo, ações e resultado. Already e not yet diferenciam concluído e pendente. Não apresente uma etapa planejada como realizada.", """
We wanted to tidy the shared kitchen before the weekend. We cleaned the shelves and sorted the food that belonged to different people. ~~ We have finished the shelves, but we [haven't cleaned] the oven yet. || What still needs cleaning? || Identifique a tarefa que continua pendente. || the oven
Our class is making a guide to the neighbourhood. We have written about transport and shops, and two learners have checked the spelling. ~~ We [haven't added] the photographs yet, so the guide is not ready to share. || What still needs to be added? || Procure o material que ainda falta incluir. || the photographs
The team tested the new form with three colleagues. All of them completed it, but two found the final question unclear. ~~ We [need to rewrite] the final question before testing the form again. || Which part needs rewriting? || Identifique a parte que precisa de revisão. || the final question
We planned to visit two museums during our stop in the city. The first visit took longer because we joined a guided tour. ~~ We visited the history museum, but we [didn't reach] the art museum before it closed. || Which museum did they not reach in time? || Procure o local que não foi visitado. || the art museum
Our club invited local families to a trial session. Twelve people came, and several asked about the next meeting. ~~ We have collected their questions, but we [haven't chosen] a date for the next session. || What decision is still pending? || Identifique a decisão que ainda não foi tomada. || a date
""", "Write a short update on a fictional group task. Include the aim, two completed actions, one result and one remaining action.", "Our aim was to prepare a simple guide for new club members. We asked three recent members what information they needed and wrote a first version. We have already checked the opening times and contact details. The guide is clearer now, but we have not added a map yet. I will draw one this week, and we can ask a new member to try using the guide on Saturday.")

add("B1", "Pedir desculpas e explicar um imprevisto", "Reconhecer um problema causado e propor uma reparação adequada.", "conversation", "PAST / Past simple; MODALITY / Could; FUTURE",
"Uma desculpa útil reconhece o efeito, explica sem culpar o destinatário e oferece reparação possível. O plano de reparação é diferente da explicação do atraso.", """
I borrowed my neighbour's ladder and promised to return it on Sunday. I was delayed while helping my parents and forgot to send a message. ~~ I'm sorry I [didn't return] the ladder; I can bring it round this evening. || What can the speaker return this evening? || Identifique o objeto que será devolvido. || the ladder
I missed our study meeting because I wrote the wrong time in my diary. My partner waited for half an hour before leaving. ~~ I'm sorry I [kept you waiting]; I can send my notes now and meet tomorrow. || What can the student send now? || Procure a reparação imediata proposta. || my notes
I sent a client an older version of a document. The correct version was in a different folder, and I did not check the date. ~~ I apologise for [sending the wrong file]; I'll send the corrected version straight away. || What will the colleague send straight away? || Identifique o material corrigido que será enviado. || the corrected version
I reached the guesthouse after the agreed arrival time. The road was closed, but I should have called as soon as I knew. ~~ I'm sorry for [arriving late]; I should have contacted you from the road. || What should the guest have done from the road? || Identifique a ação que faltou durante a viagem. || contacted you
I promised to help at the club entrance but became confused about which day I had chosen. The organiser had to ask someone else. ~~ I'm sorry I [missed my turn]; I can help at the next event if you still need someone. || When does the speaker offer to help? || Procure o momento proposto para reparar a ausência. || the next event
""", "Write a message apologising for a fictional missed commitment. Acknowledge the effect on the other person, explain briefly, and offer a realistic next step.", "Hi Ella. I'm sorry I missed our study session this afternoon. I put the wrong time in my diary, and I realise you waited for me. I should have checked your message this morning. I can send you my notes now, and I am free tomorrow after four if you would still like to meet. Please let me know whether that would be helpful.")

add("B1", "Comparar hábitos sem generalizar", "Descrever diferenças entre experiências culturais reconhecendo variação entre pessoas.", "description", "DETERMINERS / Quantity; ADVERBS; CONJUNCTIONS",
"Some, often e in my experience evitam transformar uma observação em regra de todo um povo. Uma comparação respeitosa descreve a prática e seu contexto.", """
In my family, we usually eat dinner quite late. My friend's family often eats earlier because several people start work at six in the morning. ~~ [In my experience], meal times depend on people's routines as well as local habits. || What practical factor affects the friend's meal time? || Identifique o fator de rotina que explica o horário. || start work at six
In one class I attended, learners called the tutor by her first name. In another, learners usually used a title. Both tutors encouraged questions. ~~ [Some] classrooms use different forms of address without having different levels of respect. || What differed between the classrooms? || Procure o aspecto que variava sem concluir falta de respeito. || forms of address
My new colleague prefers a short message before a phone call. I used to call without warning, but I asked what worked better for her. ~~ We [usually] send a message first because our daily schedules are different. || What do the colleagues send before calling? || Identifique a prática combinada entre os colegas. || a message
During my trip, some shops closed for part of the afternoon. The owner of our guesthouse said this varied by neighbourhood and season. ~~ I learned to [check] opening times rather than assume every shop followed the same pattern. || What did the traveller learn to check? || Procure a informação que deve ser verificada localmente. || opening times
Our community group includes people who celebrate different holidays. We ask about availability before fixing a date instead of guessing from people's names. ~~ [Not everyone] celebrates the same dates, so asking is more useful than making assumptions. || What does the group ask about before choosing a date? || Identifique a informação perguntada antes de marcar o encontro. || availability
""", "Compare two familiar routines or customs using examples from your experience. Mention one similarity, one difference and a reason not to generalise about everyone.", "In my family, we often invite friends for a meal at home. In a group I joined abroad, people usually suggested meeting at a café first. Both routines helped people spend time together, but the location was different. I do not think this describes everyone in either place. Cost, space and personal preference can affect the choice, so I usually ask what the other person would enjoy.")

add("B1", "Reformular instruções para outra pessoa", "Repassar pontos relevantes de uma instrução familiar em linguagem acessível.", "mediation", "CLAUSES / Imperatives; DISCOURSE MARKERS",
"Reformular é explicar de modo útil mantendo a condição prática da fonte. Não omita um requisito porque ele parece inconveniente, nem acrescente um que não foi informado.", """
The building notice says: 'Residents must reserve the laundry room online before using a machine. Each booking lasts one hour.' My neighbour is unfamiliar with the system. ~~ You need to [book online] first, and your time in the laundry room is one hour. || How must residents book? || Identifique o meio de reserva que deve ser preservado. || online
Our tutor writes: 'Upload a PDF copy by six on Thursday. Bring the printed original to class on Friday.' A classmate asks what to do first. ~~ First [upload] the PDF on Thursday; bring the original the next day. || Which version must be uploaded? || Procure o formato que deve ser enviado pela internet. || a PDF copy
The equipment note says: 'Do not unplug the device during an update. A green light indicates that the update is complete.' A new colleague asks when it is safe to disconnect. ~~ Wait for [a green light] before unplugging the device. || What signal shows the update is complete? || Identifique o sinal que permite a ação seguinte. || a green light
The tour email says: 'Please be at the east gate fifteen minutes before departure. Digital tickets are accepted.' My friend asks whether we need to print our tickets. ~~ We [don't need to print] them; we can show the digital tickets at the east gate. || Which gate should they use? || Preserve o ponto de encontro indicado pela fonte. || the east gate
The club notice says: 'Loaned rackets must be returned to a volunteer before leaving the building.' A visitor asks whether leaving a racket by the door is enough. ~~ Please [give it to a volunteer] before you leave; don't leave it by the door. || Who should receive the racket? || Identifique quem deve receber o equipamento. || a volunteer
""", "Source message: 'The workshop starts at ten. Please arrive fifteen minutes early. Bring a reusable cup; materials are included. Tell us by Tuesday if you cannot attend.' Explain the important practical points to a friend in English without adding requirements.", "The workshop starts at ten, but we should arrive at a quarter to ten. We need to bring a reusable cup. We do not need to buy materials because they are included. If either of us cannot go, we should tell the organisers by Tuesday. We can meet near the entrance a few minutes before the arrival time.")

add("B1", "Resumir uma conversa familiar", "Selecionar os pontos principais de uma conversa curta e distinguir opiniões individuais.", "synthesis", "REPORTED SPEECH; CONJUNCTIONS; DISCOURSE MARKERS",
"Um resumo não precisa repetir toda a conversa, mas deve manter quem disse o quê. Concordância em um ponto não significa acordo em todas as opções.", """
Lia wants a quiet birthday meal at home. Her brother suggests a restaurant because he does not want her to cook. They both want to invite their grandparents. ~~ They agree about inviting [their grandparents], but they haven't chosen the place. || What do both people agree on? || Procure o ponto de acordo sem inventar decisão sobre o local. || their grandparents
In an interview, Amir says that recorded lessons help him review difficult ideas. Beth prefers live lessons because she can ask questions immediately. ~~ Amir values [recorded lessons], while Beth values the chance to ask questions live. || Which kind of lesson does Amir value? || Identifique a preferência atribuída a Amir. || recorded lessons
The manager suggests shorter weekly meetings. A colleague worries that less discussion time may leave questions unanswered. Both want clearer planning. ~~ They share the goal of [clearer planning], but differ about the best meeting format. || What goal do both colleagues share? || Procure o objetivo comum, não a proposta de apenas uma pessoa. || clearer planning
One traveller wants to visit the harbour first; another wants to rest before going out. They agree to meet again at the hotel at four. ~~ Their confirmed arrangement is to meet at [the hotel] at four. || Where have the travellers agreed to meet? || Identifique o local efetivamente combinado. || the hotel
Two club members discuss attracting new people. One suggests a free trial, while the other suggests a demonstration in the park. Neither idea has been approved. ~~ They are considering [a free trial] and a public demonstration, with no final decision yet. || What trial option is being considered? || Procure a opção de teste ainda em discussão. || a free trial
""", "Conversation: Jo says, 'I want our club to meet earlier because I take the last bus home.' Pat says, 'Earlier is difficult after work, but I could attend online.' Both agree to keep a weekly meeting. Summarise their positions and the shared point without inventing an agreement.", "Jo would like the club meeting to start earlier because of the last bus home. Pat finds an earlier start difficult after work but could join online. They both want to keep meeting every week. They have not agreed on a time or format yet. A useful next step would be to compare possible times and check whether an online option is practical.")

add("B1", "Apresentar uma ideia de forma organizada", "Fazer uma apresentação breve com objetivo, pontos principais e conclusão.", "audience", "DISCOURSE MARKERS; FUTURE; CONJUNCTIONS",
"First, next e finally orientam a audiência. Uma apresentação curta precisa explicitar a proposta e seu propósito. Dê razões em linguagem que o público conheça.", """
I am speaking to my housemates about reducing waste. We already separate paper, but much of our food is thrown away at the end of the week. ~~ First, I suggest making [a shared shopping list] so that we do not buy the same food twice. || What is the first suggestion? || Procure a proposta inicial da apresentação. || a shared shopping list
Our class is choosing a project for the final month. I want us to create something that future learners can use. ~~ My proposal is [a welcome guide] for new students, with a map and useful contacts. || What product does the learner propose? || Identifique o produto proposto para ajudar novos alunos. || a welcome guide
I am presenting a small change to the team. We often spend time searching old messages for basic contact information. ~~ I suggest [a shared contact page] that everyone can keep up to date. || What shared resource is proposed? || Procure o recurso que facilitaria encontrar contatos. || a shared contact page
Our group is planning a visit for friends who have never been to the city. I am explaining a route that does not require a car. ~~ The main idea is [a walking route] linking the market, museum and river. || What kind of route is proposed? || Identifique o formato do trajeto apresentado. || a walking route
I am speaking at the community club about welcoming beginners. At present, newcomers have to join a full session without knowing the activity. ~~ I propose [a short introduction] before the regular session each month. || What should take place before the regular session? || Procure a atividade preparatória proposta. || a short introduction
""", "Prepare a one-minute presentation proposing a small improvement in a place you know. Introduce the aim, give two reasons and end with a practical next step.", "Today I would like to suggest a welcome guide for new members of our club. First, it would explain when we meet and how to borrow equipment. Second, it would help people find someone to ask for support. We could make a one-page version with a simple map and a few contact details. I suggest asking three new members what they found confusing, then writing a draft for the group to check.")

add("B1", "Integrar informação para um plano comum", "Combinar informações familiares de fontes curtas para propor um plano explicável.", "cooperation", "CLAUSES / Conditional; CONJUNCTIONS; MODALITY",
"Um plano integrado respeita disponibilidade, lugar e necessidade das pessoas. Identifique restrições reais e explique como a proposta atende a elas, sem prometer o que ainda depende de confirmação.", """
My sister is free after two on Saturday. My father needs a place near a bus stop. The café by the library is open until six and has a stop outside. ~~ We [could meet] at the café at three, if a table is available. || Which place fits the family's transport need? || Procure o local compatível com o transporte e o horário. || the café by the library
Our group needs a place to practise a presentation. The library room is free on Thursday, but only one learner can book it with a membership card. ~~ Mina [will book] the library room because she has the required card. || Who will make the booking? || Identifique quem atende ao requisito de reserva. || Mina
The client needs the sample by Friday. Our usual delivery takes three days, and a nearby colleague can deliver it tomorrow. ~~ We [could ask] the colleague to deliver the sample, after checking that she has time. || Who could deliver the sample sooner? || Procure a opção mais rápida que ainda exige confirmação. || a nearby colleague
We arrive in town at ten and leave at four. The museum closes at one, while the garden stays open until six. ~~ We [should visit] the museum first and go to the garden after lunch. || Which place should be visited first? || Identifique a ordem que respeita os horários. || the museum
The club wants an outdoor activity. Some members prefer a short walk, and others cannot attend before eleven. The park has a short route and a picnic area. ~~ We [could start] the short park walk at eleven and have lunch afterwards. || At what time could the walk start? || Procure o horário que respeita a disponibilidade citada. || eleven
""", "Information: Kim is free on Saturday after noon. Dev needs a place near public transport. The library room is open until four and must be booked; the park café is open until six with no booking guarantee. Propose a study plan, explain your choice and identify one detail to confirm.", "I suggest studying in the library room on Saturday from one to three. Kim will be free by then, and the library is near the bus station, which should help Dev. A booked room would be more reliable than hoping for a table at the café. We need to check whether the room is available and who can make the booking. If it is full, we could try the café, but we should agree on a backup place.")


def choice_options(answer, alternatives, correct):
    wrong=list(dict.fromkeys(a for a in alternatives if a.casefold()!=answer.casefold()))[:3]
    assert len(wrong)==3, (answer,alternatives)
    wrong.insert(correct,answer)
    return wrong



def question_type(question):
    q=question.casefold()
    if 'name' in q and any(q.startswith(x) for x in ('what','who')):
        return 'person'
    if 'role' in q or 'relationship' in q:
        return 'role'
    if q.startswith('where') or any(x in q for x in ('which place','which room','which gate','where should','what room')):
        return 'place'
    if q.startswith('who') or 'whose' in q:
        return 'person'
    if any(x in q for x in ('what time','at what time','which day','on which day','which month','which year','by which day','when does','when will')):
        return 'time'
    if q.startswith('how many'):
        return 'quantity'
    if q.startswith('how long'):
        return 'duration'
    if q.startswith('how did'):
        return 'method'
    if any(x in q for x in ('how does','what is the','what is this')) and any(x in q for x in ('feel','like now','class like','office like','hotel like','park like')):
        return 'quality'
    return 'detail'


def literal_distractors(seed, case):
    """Select answer-shaped alternatives, not unrelated answers from one unit.

    This is an editorial candidate selection, not a psychometric calibration.
    Questions with a location/person/time/count focus draw only from that class.
    Otherwise lexical overlap between authored questions supplies candidates.
    """
    answer=case['answer']; kind=question_type(case['question'])
    if seed['level']=='B2' and answer in AUTHORED_DISTRACTORS:
        return AUTHORED_DISTRACTORS[answer]
    stop={'what','which','does','did','will','should','could','would','must','the','a','an','is','are','do','they','speaker','for','of','in','to','be','has','have','with','can','and','at','it','their','this','that'}
    words=set(re.findall(r"[a-z]+",case['question'].casefold()))-stop
    candidates=[]
    for unit in UNITS:
        for other in unit['cases']:
            candidate=other['answer']
            if answer.casefold() in candidate.casefold() or candidate.casefold() in answer.casefold():
                continue
            if question_type(other['question'])!=kind:
                continue
            if kind=='person' and answer[:1].isupper() and not candidate[:1].isupper():
                continue
            if kind=='place':
                prepositions=('in ','at ','on ','behind ','outside ','by ','near ','from ')
                if answer.casefold().startswith(prepositions)!=candidate.casefold().startswith(prepositions):
                    continue
            # Avoid short count options against a count plus noun, or vice versa.
            if kind in ('quantity','duration') and (len(candidate.split())==1)!=(len(answer.split())==1):
                continue
            other_words=set(re.findall(r"[a-z]+",other['question'].casefold()))-stop
            overlap=len(words&other_words)/max(1,len(words|other_words))
            same_unit=0.05 if unit is seed else 0
            tie=hashlib.sha256((seed['title']+'|'+case['question']+'|'+candidate).encode()).hexdigest()
            candidates.append((-overlap-same_unit,tie,candidate))
    ranked=list(dict.fromkeys(c[2] for c in sorted(candidates)))
    # All question classes have multiple authored alternatives in the full corpus.
    if len(ranked)<3 and kind=='role':
        ranked.extend(a for a in ['teacher','assistant','driver','guide','organiser','neighbour'] if a.casefold()!=answer.casefold())
    if len(ranked)<3:
        ranked.extend(c['answer'] for c in seed['cases'] if c['answer']!=answer)
    assert len(set(ranked))>=3, (seed['title'],case)
    return ranked

def item(seed, case_index, kind, serial):
    case=seed['cases'][case_index]
    marked=case['marked']; target=re.search(r'\[([^\[\]]+)\]',marked).group(1)
    phrase=marked.replace('[','').replace(']','')
    passage=(case['background']+' '+phrase).strip()
    advanced=seed['level'].startswith('B')
    basic_question=case['helpPt']
    correct=int.from_bytes(hashlib.sha256(f"{seed['title']}|{case_index}|{serial}".encode()).digest()[:4],'big')%4
    result={'kind':kind,'context':CONTEXTS[case_index],'locale':LOCALES[case_index],
            'explanation':seed['rule']+'\nObjetivo: '+seed['objective'],
            'helpPt':basic_question+' Leia ou ouça a situação antes de responder. Você pode voltar ao texto para conferir.'}
    if kind=='CHOICE' and seed['level']=='B2':
        b2=[u for u in UNITS if u['level']=='B2']
        q,answer,*wrong=B2_INTERPRETATIONS[b2.index(seed)]
        result.update(prompt='Read the situation and choose the best interpretation.\n'+passage+'\n'+q,reference=answer,accepted=[answer],options=choice_options(answer,wrong,correct),correctIndex=correct,helpPt='Leia a situação e identifique a relação entre as ideias, mantendo condições e limites. '+seed['rule'])
    elif kind=='CHOICE':
        result.update(prompt=('Read the situation and choose the answer.\n' if advanced else 'Leia a situação e escolha a resposta.\n')+passage+'\n'+(case['question'] if advanced else basic_question),reference=case['answer'],accepted=[case['answer']],options=choice_options(case['answer'],literal_distractors(seed,case),correct),correctIndex=correct)
    elif kind=='LISTEN':
        result.update(prompt=('Situation: '+CONTEXTS_EN[case_index]+'. Listen. '+case['question'] if advanced else 'Situação: '+CONTEXTS[case_index]+'. Ouça. '+basic_question),reference=passage,speakText=passage,accepted=[case['answer']],options=choice_options(case['answer'],literal_distractors(seed,case),correct),correctIndex=correct)
    elif kind=='TEXT':
        result.update(prompt=('Copy only the exact English words from the text that answer the question.\n' if advanced else 'Copie somente as palavras exatas do texto em inglês que respondem à pergunta.\n')+passage+'\n'+(case['question'] if advanced else basic_question),reference=case['answer'],accepted=[case['answer']])
    elif kind=='GAP':
        # The bank and explicit requested expression make exact matching honest.
        # This is guided retrieval, not evaluation of unrestricted writing.
        bank=list(dict.fromkeys(re.search(r'\[([^\[\]]+)\]',c['marked']).group(1) for c in seed['cases']))
        result.update(prompt=("Complete the gap with the expression '"+target+"' from the bank. Notice how it works in the sentence. Bank: " if advanced else "Complete a lacuna com a expressão '"+target+"' do banco. Observe como ela funciona na frase. Banco: ")+' · '.join(bank)+'\n'+re.sub(r'\[[^\[\]]+\]','____',marked),reference=phrase,accepted=[target],helpPt='Esta é uma prática guiada de forma e sentido. Use exatamente a expressão indicada no banco; depois releia a frase completa. '+seed['rule'])
    else:
        result.update(prompt=('Repeat the English sentence. Check the transcript before confirming.\n' if advanced else 'Repita a frase em inglês. Confira a transcrição antes de confirmar.\n')+phrase,reference=phrase,speakText=phrase,accepted=[phrase],helpPt='Repita a frase mostrada em inglês. A transcrição é uma ajuda de prática; ela não mede fluência ou pronúncia. '+seed['rule'])
    return result


def build():
    units=[]; counts=Counter()
    for seed in UNITS:
        level=seed['level']; counts[level]+=1; uid=f"en-{level.lower()}-{counts[level]:02d}"
        section,scale,pages=SCALES[seed['scale']]
        # Row and ordinal are a reproducible editorial locator, not an official descriptor ID.
        lower={'A2':'A1','B1':'A2','B2':'B1'}.get(level)
        band=(f'bloco inferior da faixa {level}, imediatamente acima da faixa {lower}; primeiro descritor desse bloco, excluindo a subfaixa {level}+' if lower else 'faixa A1; primeiro descritor do bloco A1')
        column='; coluna da esquerda (speech or sign)' if seed['scale'] in ('mediation','synthesis') else ''
        locator=f"§{section}; quadro '{scale}'; páginas impressas {pages}; descritor-alvo: {band}{column}; associação editorial: {seed['objective']}"
        kinds=['CHOICE','LISTEN','GAP','TEXT','SPEAK']
        lessons=[{'items':[item(seed,(lesson+j)%4,kind,lesson*5+j) for j,kind in enumerate(kinds)]} for lesson in range(4)]
        refs=[{'sourceId':'CEFR-2020','locator':locator},{'sourceId':'EP-public-2026','locator':f"Página pública 'English Vocabulary Profile'; seções 'Much more than a list of words!' e 'SUPER CATEGORIES'; comparação metodológica de sentidos e usos por nível; categorias para conferência editorial: {seed['grammar']}. Não é classificação de entrada nem validação de nível pelo English Profile."}]
        application_prompt=seed['application']+ ('\nChoose a familiar context. You may use fictional details. Plan your response, compare it with the model and assess each criterion. The model is one possible response, not a required script.' if level.startswith('B') else '\nEscolha um contexto familiar. Pode usar dados fictícios. Planeje, compare com o modelo e avalie cada critério. O modelo é uma possibilidade, não um roteiro obrigatório.')
        units.append({'id':uid,'language':'en','level':level,'title':seed['title'],'description':seed['objective']+'\n'+seed['rule'],'objective':seed['objective'],'editorialStatus':'DRAFT_REQUIRES_PEDAGOGICAL_REVIEW','references':refs,'contexts':CONTEXTS,'lessons':lessons,'checkpoint':[item(seed,4,kind,20+j) for j,kind in enumerate(kinds)],'application':{'prompt':application_prompt,'example':seed['example'],'rubric':['Realizei a ação comunicativa solicitada e adaptei a mensagem ao destinatário.','Preservei informações, condições e distinções importantes para o objetivo.','Organizei as ideias com conexões e detalhes adequados à tarefa.','Usei formas e registro compreensíveis e identifiquei algo concreto para revisar.'],'modality':'SPEECH' if counts[level]%3==0 else 'TEXT','locale':'en-GB' if counts[level]%2==0 else 'en-US'}})
    return {'version':1,'language':'en','sources':SOURCES,'units':units}


def validate(course, complete=True):
    if complete:
        assert Counter(u['level'] for u in course['units'])=={'A1':12,'A2':12,'B1':24,'B2':24}
    assert len({u['id'] for u in course['units']})==len(course['units'])
    for unit in course['units']:
        assert len(unit['lessons'])==4 and len(unit['checkpoint'])==5
        practice=[i for lesson in unit['lessons'] for i in lesson['items']]
        assert len(practice)==20 and len(unit['application']['rubric'])==4
        assert len(unit['application']['example'].split())>=8
        for lesson in unit['lessons']:
            assert len(lesson['items'])==5
            assert len({i['context'] for i in lesson['items']})>=2
        assert not {i['prompt'] for i in practice}&{i['prompt'] for i in unit['checkpoint']}, unit['id']
        for q in practice+unit['checkpoint']:
            assert q['accepted'] and q['reference'] and q['helpPt']
            if q['kind'] in ('CHOICE','LISTEN'):
                assert len(set(q['options']))==4
                assert q['options'][q['correctIndex']] in q['accepted']
            if q['kind'] in ('LISTEN','SPEAK'):
                assert q['speakText']==q['reference']
                assert not re.search(r'[ãõç]|\b(?:pessoa|também|informações|não)\b',q['speakText']), unit['id']
            if unit['level'].startswith('B'):
                assert not re.search(r'[ãõç]|\b(?:pessoa|também|informações|não)\b',q['prompt']), unit['id']
        assert not re.search(r'[ãõç]|\b(?:pessoa|também|informações|não)\b',unit['application']['example']), unit['id']

add("B2", "Sustentar uma proposta com razões e exemplos", "Desenvolver uma proposta clara, relacionar razões a consequências e usar exemplos pertinentes.", "argument", "DISCOURSE MARKERS; CONJUNCTIONS / Subordinating",
"Uma argumentação útil conecta afirmação, razão e exemplo. For instance ilustra um ponto; não demonstra que uma proposta funcionará em todos os casos. O destinatário deve conseguir acompanhar por que a recomendação atende ao objetivo.", """
Our household wants to reduce food waste, but simply buying less could leave us short of meals. I propose planning three shared dinners before we shop. That would let us match quantities to the people who are actually at home. ~~ [For instance], a shared list would stop us buying two bags of rice when we only need one. || Which duplicate purchase illustrates the problem? || Identifique a compra duplicada usada como exemplo. || two bags of rice
Our class could publish a short guide for next year's learners rather than keep all our project work private. Explaining ideas for a real audience would give us a reason to revise carefully. It would also leave something useful after the course ends. ~~ [For example], a page on using the library could answer questions that new learners ask every term. || What topic illustrates a useful guide page? || Procure o exemplo que conecta público e utilidade. || using the library
I propose setting aside a short daily period for questions from new staff. At present, each question interrupts someone at a different time, and answers are sometimes inconsistent. A shared session would make support easier to find without removing informal help. ~~ [In particular], discussing a sample customer request would let everyone hear the same explanation. || What example could be discussed in the shared session? || Identifique o caso concreto proposto para a sessão. || a sample customer request
A walking route could give visitors a more connected view of the town than a list of separate attractions. The route should include resting places and clear signs, so that people can choose a comfortable pace. It would not need to replace guided tours. ~~ [For instance], a stop by the old harbour could connect the transport museum with the fishing district. || Which place would connect two parts of the route? || Procure a parada que funciona como ligação entre áreas. || the old harbour
The club could hold a monthly open rehearsal to welcome people who are unsure about joining. Watching for a short time would help them understand the activity before making a commitment. Current members could explain how beginners are supported. ~~ [For example], a visitor could try a simple rhythm alongside an experienced player. || What could a visitor try? || Identifique a participação concreta que ilustra a proposta. || a simple rhythm
""", "Propose a small improvement in a familiar setting. Develop two reasons and a concrete example, explain how the example supports your proposal, and identify a practical next step.", "I propose a monthly introduction session for new members of our club. At present, visitors have to join a full rehearsal before they understand how it works. A short introduction would make expectations clearer and give them a chance to ask questions. It could also reduce interruptions during the main rehearsal. For example, an experienced player could demonstrate a simple rhythm and then invite visitors to try it. This would make the explanation concrete without requiring a full lesson. We should first ask two volunteers to run a trial session and invite feedback from visitors.")

add("B2", "Reconhecer uma ressalva sem abandonar a posição", "Integrar uma objeção relevante e explicar por que uma posição ainda é defensável.", "argument", "CLAUSES / Subordinated; CONJUNCTIONS / Subordinating",
"Although, even though e nevertheless articulam concessão. Reconhecer um custo não equivale a retirar uma proposta. A conclusão precisa mostrar por que o benefício continua relevante diante da limitação admitida.", """
A shared kitchen timetable might feel too formal for a household. I understand that concern, especially because we want to remain flexible. However, our repeated clashes have made evenings stressful, and a loose plan could help us coordinate. ~~ [Although] a timetable would need occasional changes, I still favour trying it for two weeks. || How long should the initial trial last? || Identifique a duração limitada do teste proposto. || two weeks
Some learners find peer feedback uncomfortable because they worry about giving incorrect advice. That is a reasonable concern, and the tutor should explain what to look for. Working with clear questions could make the process more useful. ~~ [Even though] learners are not professional editors, they can tell a writer which part they found unclear. || What can a learner identify in another person's writing? || Procure a contribuição possível apesar da limitação reconhecida. || which part they found unclear
A shorter working meeting might leave less time for unexpected questions. We should not ignore that risk. Still, our current meetings often repeat updates that could be read beforehand, leaving little energy for difficult decisions. ~~ [Nevertheless], I support a shorter meeting with a separate question period afterwards. || What additional period is proposed? || Identifique como a proposta acomoda a objeção. || a separate question period
Travelling by train takes longer than flying on this route. However, the station is central, and we could work during much of the journey. The comparison should include transfers rather than flight time alone. ~~ [Despite] the longer journey, I would choose the train for this particular trip. || Which form of transport does the speaker prefer? || Preserve a escolha final mesmo com a limitação reconhecida. || the train
Outdoor performances depend on the weather, and moving equipment is inconvenient. Yet they can reach people who would not enter a concert hall. A small trial with a clear backup plan could test whether that benefit is worthwhile. ~~ [Although] rain remains a risk, I support a trial with an indoor backup venue. || What backup is proposed? || Identifique a medida que responde ao risco sem eliminar a proposta. || an indoor backup venue
""", "Defend a proposal while acknowledging a serious objection. Explain what is valid in the objection, why you still support the proposal, and how you would reduce the difficulty.", "I support holding one club meeting outdoors each month, although the weather will make planning less predictable. Members who worry about carrying equipment have a valid point, especially if we need to move at short notice. Nevertheless, an outdoor meeting could make the club more visible and let interested neighbours watch informally. I suggest beginning with a small event using only portable equipment. We should reserve the usual hall as a backup and announce the final location that morning. This would not remove every inconvenience, but it would let us assess the benefit without committing to a permanent change.")

add("B2", "Ponderar prioridades e compromissos", "Comparar opções segundo critérios distintos e justificar um compromisso adequado ao objetivo.", "opinion", "ADJECTIVES / Comparatives; DISCOURSE MARKERS; MODALITY",
"Uma escolha ponderada explica qual critério prevalece e qual limitação é aceita. Whereas contrasta prioridades; on balance apresenta avaliação conjunta. A melhor opção depende das necessidades descritas, não de uma qualidade isolada.", """
We are choosing a new flat. One has an extra room, while the other is close to both workplaces. The larger flat would suit visitors, but the longer journey would affect us every day. We do not expect guests often. ~~ [On balance], we prefer the smaller flat because reducing daily travel matters more to us. || Which daily issue carries greater weight? || Identifique o critério que prevalece na decisão. || reducing daily travel
The intensive course finishes sooner, whereas the weekly course allows more time for practice between lessons. I work full time and want a routine I can maintain. Finishing quickly would be attractive, but only if I could keep up. ~~ [For that reason], I prefer the weekly course despite its later finishing date. || Which course does the learner prefer? || Procure a escolha ligada à rotina sustentável. || the weekly course
Our team can choose a cheap tool with limited support or a more expensive one with reliable help. We have little technical experience, so a low price alone could be misleading. Time spent fixing problems also has a cost. ~~ [Taking both factors into account], we favour the tool with reliable support. || What feature is decisive for the team? || Identifique a característica prioritária para esta equipe. || reliable support
A central hotel would shorten our journeys, but it would use most of our budget. A guesthouse farther away has a direct bus connection and a kitchen. We plan to stay a week rather than a single night. ~~ [On balance], the guesthouse gives us a better compromise between cost and convenience. || Which accommodation offers the preferred compromise? || Procure a opção escolhida considerando mais de um critério. || the guesthouse
The club could buy advanced equipment for experienced members or basic equipment that more beginners can share. Both groups matter, but our immediate aim is to welcome newcomers. We can review advanced equipment later. ~~ [Given that priority], we recommend buying the basic equipment first. || What is the club's immediate aim? || Identifique o objetivo que orienta a prioridade de compra. || to welcome newcomers
""", "Compare two possible choices using at least three criteria. Explain which criterion matters most in this situation and what disadvantage you are willing to accept.", "For our weekend workshop, we can use a central studio or a larger hall outside town. The studio is easier to reach by public transport and would reduce travel time. The hall is cheaper and offers more space, but several participants would need lifts. Since our main aim is to make the first session easy for newcomers to attend, accessibility should carry the most weight. On balance, I recommend the studio. We would have to limit numbers and simplify the activities, but that seems an acceptable compromise for a trial. If demand grows, we can reconsider the larger venue.")

add("B2", "Negociar condições e manter requisitos", "Demonstrar flexibilidade em uma negociação sem omitir uma condição essencial.", "services", "CLAUSES / Conditional; MODALITY / Would",
"Provided that e as long as condicionam aceitação. Ceder em um detalhe não significa abrir mão do requisito principal. Um relato fiel diferencia proposta, condição e acordo confirmado.", """
My housemate would like to use the living room for a rehearsal on Friday. I can study elsewhere for part of the evening, but I have an early shift the next day. We need to protect both uses of the shared space. ~~ I [would agree] provided that the rehearsal finishes by nine. || By what time must the rehearsal finish? || Identifique a condição essencial da aceitação. || by nine
Our group can present on a different day if necessary. However, two learners will be away on Monday, so changing to that day would exclude them. We want everyone to take part. ~~ We [could move] to Thursday as long as all members can attend. || Which alternative day is offered? || Procure a alternativa condicionada à presença de todos. || Thursday
The client asks for an earlier demonstration. We can show the main features sooner, but presenting unfinished sections as complete would create false expectations. A limited demonstration is possible. ~~ We [would accept] an earlier date provided that the invitation clearly describes it as a preview. || How must the invitation describe the demonstration? || Identifique a condição sobre como comunicar o evento. || a preview
The guesthouse offers to move us to another building because of repairs. We do not mind a different location, but one traveller needs a room without stairs. The replacement must meet that requirement. ~~ We [could accept] the move as long as a step-free room is confirmed. || What kind of room must be confirmed? || Procure o requisito de acesso que não pode ser retirado. || a step-free room
A festival organiser asks the club to shorten its performance. We can remove one piece, but we need enough time to set up safely. The organiser has not yet confirmed the revised schedule. ~~ We [would be willing] to shorten the programme provided that setup time is protected. || What time must remain protected? || Identifique a condição ainda pendente na negociação. || setup time
""", "Write a negotiation response. Accept one possible change, explain a requirement you need to preserve, and make a conditional offer that the other person can answer clearly.", "Thank you for suggesting an earlier workshop date. We could move the session to Thursday, provided that the room with a step-free entrance is available. Several participants chose this workshop because they could use that entrance, so we cannot confirm a room that requires stairs. We would also be willing to shorten the break to fit the building's opening hours. Could you confirm the room and the time allowed for setting up? Once those points are clear, we can give you a final answer and inform the participants.")

add("B2", "Explorar situações hipotéticas", "Desenvolver uma hipótese presente ou futura e explicar consequências plausíveis sem tratá-las como realidade.", "opinion", "CLAUSES / Conditional; MODALITY / Would; Could",
"If com passado e would com verbo base explora situação imaginada. A forma passada não indica necessariamente passado temporal. A consequência precisa ser coerente com a condição e não é uma promessa.", """
We cannot currently use the empty room next door. The owner has not decided what to do with it, but our household is discussing possibilities. We want to separate a useful idea from an available option. ~~ If we [had] access to that room, we could create a shared workspace. || What could the extra room become? || Identifique a consequência imaginada, ainda indisponível. || a shared workspace
The course has no evening conversation group at present. A tutor asked what would help learners who work during the day. We can suggest a possibility without assuming staff are available. ~~ If there [were] an evening group, more working learners could practise regularly. || Which learners might especially benefit? || Procure o público favorecido na situação hipotética. || working learners
Our team cannot change the product's main design this month. Still, discussing alternatives may help us prepare the next version and understand the trade-offs. The current interface requires several separate steps. ~~ If we [simplified] the menu, new users would probably find the main task more easily. || What part of the product could be simplified? || Identifique o elemento da hipótese de melhoria. || the menu
The old railway line is closed, and reopening it would require a separate decision. Residents are imagining how local travel might change if it returned. No new service has been announced. ~~ If the railway [reopened], visitors could reach the villages without hiring a car. || What would visitors no longer need to hire? || Procure a consequência condicional para o visitante. || a car
The club has a small stage and cannot hold large productions. Members are considering a future grant, although there is no application result yet. They want a plan ready if space becomes available. ~~ If we [had] a larger stage, we could include more performers in each show. || Who could take part in greater numbers? || Identifique quem poderia participar mais na hipótese. || more performers
""", "Imagine a change that is not currently available in a familiar setting. Explain two possible benefits and one new difficulty. Make clear that you are exploring a hypothetical situation.", "If our library had a separate room for conversation practice, learners could speak without disturbing readers. We could also invite volunteers to run small discussion groups. However, the room would need booking rules, and someone would have to organise the timetable. At present, no extra room is available, so this is only a possibility for future planning. It might still be useful to ask learners what kind of space they would use. Their answers could help the library assess the idea if the building is rearranged later.")

add("B2", "Refletir sobre alternativas no passado", "Explicar um resultado passado imaginando uma condição diferente, sem alterar o relato do que ocorreu.", "description", "CLAUSES / Conditional; PAST / Past perfect simple",
"If com had e particípio, seguido de would have e particípio, imagina um passado diferente. Diferencie a hipótese retrospectiva dos fatos que realmente aconteceram.", """
I left my keys inside and had to wait outside until my flatmate returned. I had noticed that my bag was unusually light, but I was in a hurry. The delay made me miss a family call. ~~ If I [had checked] my bag before leaving, I would have noticed the missing keys. || What should have been checked before leaving? || Identifique a condição passada que poderia mudar o resultado. || my bag
Our group used the wrong presentation file and spent time searching for the final version. We had agreed to check it together but postponed that step. The tutor let us finish later. ~~ If we [had opened] the file before class, we could have corrected the mistake in time. || What should have been opened before class? || Procure a ação preventiva que não ocorreu. || the file
The team sent invitations without checking the room capacity. Several guests had to stand, although a larger room had been available earlier. We need to change our planning sequence. ~~ If we [had confirmed] capacity first, we would have booked the larger room. || What would the team have booked? || Identifique o resultado imaginado da verificação anterior. || the larger room
We missed the last ferry because we followed an old timetable. The current timetable was displayed at the harbour, but we did not stop to read it. We stayed another night on the island. ~~ If we [had read] the harbour notice, we would have reached the ferry before departure. || Which notice could have prevented the delay? || Procure a fonte disponível que não foi consultada. || the harbour notice
The club rehearsal ran late because nobody had agreed how long each group could use the stage. We discussed the issue afterwards and decided to assign times in advance. ~~ If we [had set] time limits, the final group would have had a full rehearsal. || Which group lost rehearsal time? || Identifique quem foi prejudicado no acontecimento real. || the final group
""", "Describe a fictional problem from a past event. State what actually happened, explore how one different action might have changed it, and propose a lesson for next time.", "Our exhibition opened late because we discovered that several display boards were missing only after the visitors arrived. We had assumed that the venue would provide them, but the booking did not include equipment. If we had checked the equipment list in advance, we could have borrowed boards from the school. That would probably have prevented the delay, although we cannot know exactly how smoothly everything else would have gone. For the next event, I suggest assigning one person to confirm the room and equipment in writing a week beforehand.")

add("B2", "Expressar posição com grau de segurança", "Distinguir fato, interpretação e previsão usando linguagem que represente o grau de certeza.", "argument", "MODALITY / Might; Could; ADVERBS / Modifying",
"Appears to, suggests e may indicam graus de segurança. Uma observação pode justificar investigação sem provar uma causa. Explique também o que falta saber, sem transformar incerteza em ausência de informação.", """
The shared kitchen has been tidier since we added labelled shelves. However, two housemates were away for most of that week, so there were fewer people using it. Both changes may matter. ~~ The labels [may have helped], but we cannot yet separate their effect from the quieter week. || What other change may have affected tidiness? || Identifique o fator alternativo além das etiquetas. || fewer people using it
Several learners said they felt more confident after a practice presentation. We did not compare their speaking before and after, and their confidence may not match every aspect of performance. Their comments are still useful feedback. ~~ The comments [suggest] a positive experience, rather than proving a measured improvement in speaking. || What kind of experience do the comments suggest? || Preserve o alcance da conclusão sem alegar medida de proficiência. || a positive experience
The new help page received fewer follow-up questions during its first week. It is tempting to assume that the page solved the problem, but fewer customers used the service at the same time. We need more information. ~~ The page [appears to] be useful, although the lower number of customers limits that conclusion. || Which simultaneous change limits the conclusion? || Procure a mudança que dificulta atribuir o resultado à página. || fewer customers
The café near the station was full on both days of our visit. That may reflect a busy weekend rather than its usual demand. We should not advise every visitor to book solely on our brief experience. ~~ It [might be] wise to check availability, especially at weekends. || What should future visitors check? || Identifique a recomendação prudente derivada da observação limitada. || availability
More people came to the club after a free demonstration, but the weather also improved and a local festival was taking place nearby. The increase is real; its cause is less clear. ~~ The demonstration [could have contributed], but it is not the only plausible explanation. || Which nearby event was another possible factor? || Procure outro fator citado para a presença maior. || a local festival
""", "Use this fictional observation: a club received more visitors during a free trial week, which also had better weather and extra publicity. Write a cautious interpretation, distinguish what is known from what is uncertain, and suggest what to check next.", "The club received more visitors during the trial week, so there was a clear increase in attendance. The free sessions may have contributed, but better weather and extra publicity occurred at the same time. We therefore cannot attribute the whole increase to the price change. This does not mean that free sessions had no effect. A useful next step would be to ask visitors how they heard about the club and compare several similar weeks. The club should also check whether new visitors return, because a first visit and continued participation are different outcomes.")

add("B2", "Adaptar o registro ao destinatário", "Reformular uma mensagem preservando o pedido e ajustando cortesia e grau de formalidade.", "register", "MODALITY / Could; Would; QUESTIONS / Wh-",
"Registro depende da relação e do propósito. Uma mensagem formal pode ser direta e clara sem ser ríspida. Reformular o tratamento não autoriza mudar objeto, prazo ou compromisso do pedido.", """
I need my flatmate to move a box from the shared hallway before visitors arrive. We know each other well, so a brief friendly request is suitable. The need is practical rather than a criticism of her character. ~~ [Could you] move your box into the cupboard before six? || Where should the box be moved? || Preserve o destino do pedido ao avaliar a cortesia. || into the cupboard
A learner is writing to a tutor she has not met. She needs clarification about the word limit, not permission to ignore it. The message should identify the assignment and ask one clear question. ~~ I [would appreciate] confirmation of the word limit for the final reflection. || What information is requested? || Identifique o conteúdo que deve ser mantido na versão formal. || the word limit
Our team is asking an external supplier to confirm a delivery date. A friendly internal message would be too vague for a request that affects another organisation. We should give the order reference and the precise need. ~~ [Would you be able to] confirm whether order A17 will arrive by Thursday? || What is the order reference? || Procure o identificador necessário para responder ao pedido. || A17
I am emailing a guesthouse before booking a room. I need to know whether the entrance is step-free. I should not assume that a general claim about comfort answers that specific question. ~~ [Could you please] confirm whether there are any steps between the street and the room? || Between which two places should the route be step-free? || Identifique o percurso específico sobre o qual se pergunta. || the street and the room
The club wants permission to use a school hall. The letter is going to the head teacher, and it should clearly describe the activity and date. Politeness should make the request easy to answer, not hide it. ~~ We [would be grateful] for permission to use the hall on Saturday morning. || When does the club want to use the hall? || Preserve o período solicitado na mensagem formal. || Saturday morning
""", "Write two versions of the same request: one to a close colleague or friend and one to an organisation. Preserve the requested action and deadline while adjusting the relationship and tone.", "Friendly version: Hi Asha, could you send me the room plan by Thursday? I need to check where the tables will fit before we order them. Thanks for your help. Formal version: Dear Events Team, I am writing about our workshop booking for 18 June. Would you be able to send the room plan by Thursday? We need to confirm the table arrangement before placing our equipment order. Please let me know if that deadline is difficult, so that we can discuss an alternative. Thank you for your assistance. Kind regards, Jordan.")

add("B2", "Responder a uma reclamação complexa", "Reconhecer um problema, distinguir providência disponível de informação pendente e propor uma solução clara.", "services", "PAST / Present perfect simple; MODALITY; FUTURE",
"Uma resposta profissional reconhece o impacto e explica o próximo passo. Não invente a causa de uma falha nem prometa resultado fora do seu controle. Distinguir medida imediata e investigação mantém o destinatário informado.", """
My housemate says the repair appointment was missed twice and she lost time waiting. I arranged the appointment but do not yet know why the contractor failed to attend. I can contact the office and ask for a named contact. ~~ I [will request] a written appointment confirmation, but I cannot yet guarantee their arrival time. || What confirmation will the speaker request? || Identifique a providência possível sem confundi-la com garantia de chegada. || a written appointment confirmation
A learner complains that feedback arrived after she had submitted the next assignment. The tutor agrees that this reduced its usefulness. The department is reviewing the schedule, but that review has not produced a decision. ~~ We [can offer] a short meeting to discuss how the feedback applies to your next draft. || What immediate support is offered? || Procure a medida disponível enquanto o calendário é revisto. || a short meeting
A client reports that a delivered item does not match the approved design. We have the approval email but need the production team to check where the difference occurred. Meanwhile, we can collect the item for inspection. ~~ We [will arrange] collection and confirm the available replacement options after inspection. || What must happen before replacement options are confirmed? || Identifique a verificação necessária antes de confirmar alternativas. || inspection
A guest complains that the advertised quiet room was beside ongoing repairs. The guesthouse can move them tonight, but it cannot stop work on a neighbouring building. The response should not promise silence everywhere. ~~ We [can move] you to a room on the opposite side of the building this evening. || Where is the alternative room? || Procure a mudança concreta que o estabelecimento pode oferecer. || on the opposite side
A participant says that a club event ended early without explanation. The organiser knows the hall closed unexpectedly but has not yet received the venue's written account. The club can offer a place at a replacement session. ~~ We [would like to offer] you a place at the replacement session while we clarify what happened. || What is offered to the participant? || Identifique a reparação disponível independentemente da investigação. || a place at the replacement session
""", "A fictional customer says their workshop was shortened and the materials arrived late. You can offer a replacement session, but the cause of the delivery delay is not confirmed. Write a response that acknowledges the impact, offers a practical remedy and states what will be checked.", "Thank you for explaining what happened at Saturday's workshop. I understand that the late materials and shortened session prevented you from completing the activity you booked. I am sorry for that experience. We can offer you a place at the replacement session next month, with materials available at the start. We are still checking the delivery records, so I cannot yet give a reliable explanation for the delay. I will send an update by Friday, even if the investigation is not complete. Please let us know whether you would like to attend the replacement session or discuss another available option.")

add("B2", "Inferir atitude sem exagerar o sentido", "Interpretar posição e reserva do falante apoiando a leitura em pistas linguísticas e contexto.", "reading", "ADVERBS / Modifying; DISCOURSE MARKERS; MODALITY",
"A atitude pode aparecer em palavras como useful, cautiously e reluctant. Uma ressalva não equivale a rejeição total. Apoie a inferência no texto e mantenha a diferença entre avaliação e fato.", """
My flatmate says the shared cleaning plan is 'a useful start', but she adds that nobody has agreed what happens during holidays. She has followed the plan this week and wants us to review it next month. ~~ She is [cautiously positive] rather than fully satisfied with every detail. || Which issue still needs agreement? || Identifique a pendência que limita o entusiasmo. || what happens during holidays
A reviewer calls the course 'engaging, though sometimes rushed'. She praises the practical tasks but says learners need more time to reflect before moving on. She recommends it to people who can study between lessons. ~~ Her recommendation is [qualified], because it depends partly on learners having time outside class. || What does the reviewer say learners need more time for? || Procure a necessidade que explica a reserva da avaliação. || to reflect
A colleague says the new tool is 'promising' and volunteers for a trial. However, he refuses to recommend a company-wide change before the support team has tested it. He sees potential rather than a proven solution. ~~ He remains [open-minded] while asking for evidence from a practical trial. || Which team should test the tool? || Identifique quem deve verificar a ferramenta antes da expansão. || the support team
The travel writer describes the town as lively but warns that the centre is noisy at night. She enjoyed her visit and says she would stay outside the centre next time. Her criticism concerns accommodation choices, not the whole town. ~~ Her attitude is [mostly favourable], with a specific reservation about nighttime noise. || Where would the writer stay next time? || Procure a escolha que responde à ressalva específica. || outside the centre
A club member says he is 'not entirely convinced' by the new timetable. He accepts the aim of welcoming families but worries that some current members will be excluded. He suggests a rotating schedule rather than cancelling the change. ~~ He is [constructively doubtful], offering an alternative instead of rejecting the aim. || What alternative schedule does the member suggest? || Identifique a alternativa que mostra disposição para colaborar. || a rotating schedule
""", "Read this fictional review: 'The exhibition is an imaginative introduction to local history, although the crowded layout makes some labels difficult to read. I would happily recommend it to visitors who can go at a quieter time.' Explain the reviewer's attitude and support your interpretation with two details.", "The reviewer is generally positive but gives a qualified recommendation. Calling the exhibition imaginative suggests that they value its approach to local history. The phrase 'happily recommend' also shows a favourable overall response. However, the crowded layout creates a practical problem because some labels are hard to read. The recommendation therefore depends on visiting at a quieter time. It would be inaccurate to say that the reviewer rejects the exhibition or recommends it without reservations. Their main point is that the content is worthwhile, while the experience may depend on how busy the space is.")

add("B2", "Ler condições em um aviso detalhado", "Relacionar requisitos, exceções e prazos em um texto prático mais longo.", "reading", "CLAUSES / Conditional; MODALITY / Must; Need",
"Only, unless e except limitam o alcance de uma regra. Leia condições em conjunto: uma possibilidade geral pode ter exceção específica. Não acrescente garantias que o aviso não oferece.", """
The building notice allows residents to book the common room for private events. Bookings must end by ten, and visitors must leave through the front entrance. Events involving amplified music require separate approval, even if they finish earlier. ~~ [Unless] separate approval is granted, amplified music is not allowed. || What activity requires separate approval? || Identifique a exceção que exige autorização adicional. || amplified music
The course allows learners to change groups during the first two weeks, provided that a place is available. After that period, changes are considered only if the timetable has been altered by the school. A request is not an automatic confirmation. ~~ Learners need an [available place] even when applying within the first two weeks. || What availability condition applies to an early change request? || Procure a condição que limita a troca nas duas primeiras semanas. || an available place
The supplier accepts design changes until three working days before printing. Changes after that point may require a new quotation and a later delivery date. Correcting a supplier error is handled separately from a customer-requested design change. ~~ A late customer change [may require] a new quotation rather than keeping the original price. || What financial document may be required for a late change? || Identifique o que pode mudar após o prazo. || a new quotation
The visitor pass covers the permanent exhibition and one guided tour. Special evening events require a separate ticket. Tour places must be booked in advance, and the pass does not guarantee a place on a particular date. ~~ The pass includes [one guided tour], subject to an advance booking being available. || How many guided tours does the pass cover? || Preserve a quantidade incluída e lembre a condição de reserva. || one guided tour
The club hall can be hired by members, but equipment storage is not included. A request for storage must name the items and be approved before the event. Leaving items afterwards without approval may delay another group's use of the hall. ~~ Members must obtain [prior approval] before storing equipment after an event. || What is needed before storing equipment? || Procure a autorização que precisa anteceder o armazenamento. || prior approval
""", "Notice: 'The room fee covers three hours, including setup. Extra time must be requested a week in advance and is subject to availability. Equipment can be borrowed separately. Cancellation within two days does not qualify for a refund unless the venue cancels the event.' Explain the practical implications to an organiser without inventing rights or guarantees.", "The three-hour booking includes setup, so we should not plan three full hours of activities plus preparation. If we need longer, we must ask at least a week ahead, and approval will depend on availability. Equipment is not automatically included, so we should confirm what can be borrowed and whether there is a separate cost. Under this fictional notice, cancelling within two days normally gives no refund; the stated exception is cancellation by the venue. We should ask about any unclear details before confirming the booking rather than assume extra time or equipment will be provided.")

add("B2", "Comparar fontes que respondem perguntas diferentes", "Distinguir escopo e propósito de duas fontes antes de tratá-las como concordantes ou contraditórias.", "synthesis", "DISCOURSE MARKERS; CONJUNCTIONS / Subordinating",
"Duas fontes podem parecer discordar porque descrevem períodos, grupos ou perguntas diferentes. Uma síntese cuidadosa identifica o que cada fonte efetivamente informa e onde falta comparação equivalente.", """
One housemate says the heating was on every evening last week. Another says it was usually off while she was home. The first works during the day, while the second leaves for a night shift before evening. They may be describing different times. ~~ Their accounts are [not necessarily contradictory], because their time at home differs. || What difference may explain the two accounts? || Identifique a diferença de período entre as experiências. || their time at home
The course brochure describes the full programme, including optional workshops. A learner's review discusses only the weekly classroom lessons. The review does not mention workshops, but that omission does not show that the brochure is false. ~~ The sources have [different scopes]: the whole programme and one part of it. || Which part does the learner's review discuss? || Procure o limite do relato pessoal em comparação ao programa. || the weekly classroom lessons
The delivery log records when a parcel reached the building. The client's email records when it reached the correct department. The times differ by several hours, but both could be accurate. We need to trace the internal handover. ~~ The two records describe [different stages] of the same delivery. || Which handover still needs tracing? || Identifique a etapa intermediária que explica a diferença. || the internal handover
The guidebook says the museum is open daily during summer. A recent notice says it closes on Mondays from October. Before calling this a contradiction, we should compare the dates covered by each statement. ~~ The apparent difference concerns [the season], not necessarily an error about the same period. || Which time factor explains the apparent difference? || Identifique o recorte temporal diferente. || the season
The club report lists registered members, while the event sheet lists people who attended one rehearsal. These are different measures of participation. Neither number alone tells us how often each member attends over a year. ~~ Registration and [attendance at one rehearsal] should not be treated as the same measure. || What does the event sheet measure? || Preserve a distinção entre cadastro e presença pontual. || attendance at one rehearsal
""", "Source A: a club newsletter says forty people registered for a series. Source B: a volunteer says twenty-six people attended the first meeting. Explain whether the statements conflict, what each tells us, and what they cannot establish on their own.", "The statements do not necessarily conflict. The newsletter describes registration for the series, while the volunteer describes attendance at one meeting. Someone may register and miss the first session, so the two figures answer different questions. Neither statement tells us how many people completed the series or why some registered participants were absent. We should preserve the distinction rather than call one source wrong or combine the numbers into a single measure. To understand participation over time, the club would need attendance records for later meetings and a clear definition of completion.")

add("B2", "Sintetizar perspectivas sem inventar consenso", "Integrar argumentos de duas pessoas, preservar divergências e identificar um ponto comum real.", "synthesis", "REPORTED SPEECH; CONJUNCTIONS; DISCOURSE MARKERS",
"Uma síntese justa atribui razões a quem as apresentou. Both pode indicar um objetivo compartilhado, mas não significa acordo sobre todos os meios. A proposta do mediador deve aparecer como proposta própria.", """
Rosa wants to use the living room as a workspace during the day because her bedroom is too small. Eli wants it to remain available for rest between shifts. Both agree that everyone needs some quiet time, but their schedules overlap. ~~ They share the need for [quiet time], while disagreeing about how to use the shared room. || What need do both people recognise? || Identifique o ponto comum sem apagar o conflito de uso. || quiet time
One learner prefers recorded lectures because she can pause and review them. Another prefers live sessions because immediate questions help him follow difficult ideas. Both want better access to explanations. Neither has rejected the other's need. ~~ The shared aim is [access to explanations], though their preferred formats differ. || What shared aim links the two preferences? || Procure o objetivo comum que não resolve sozinho a escolha de formato. || access to explanations
The sales team wants a quick launch to meet a seasonal opportunity. The support team wants more testing to avoid problems after release. Both care about customers, but they focus on different risks. A summary should not label one side careless. ~~ They differ about timing while sharing concern for [customers]. || Who is the shared concern of both teams? || Preserve o interesse comum sem julgar uma das equipes. || customers
One traveller wants a flexible itinerary with room for spontaneous visits. Another wants key bookings confirmed because some places sell out. They both want to avoid wasting time, but define that risk differently. ~~ Their shared concern is [wasting time], not agreement on a fully fixed schedule. || What concern do both travellers share? || Identifique a preocupação comum apesar dos planos diferentes. || wasting time
Mira wants more places in the club to improve access. Jon worries that larger groups will reduce individual support. Both agree to examine available volunteers before deciding whether a second session is possible. ~~ They have agreed to [examine available volunteers], rather than approve expansion immediately. || What next step has actually been agreed? || Procure a decisão confirmada em vez da expansão ainda pendente. || examine available volunteers
""", "Source A: 'We should add more places so newcomers can join.' Source B: 'Larger groups could reduce personal support; I would consider a second session if another volunteer is available.' Write a neutral synthesis, identify the shared aim and keep any unresolved condition visible.", "Both speakers are concerned with making the club useful to participants, but they emphasise different aspects. The first prioritises access for newcomers and proposes more places. The second worries that larger groups may weaken personal support and is open to a second session only if another volunteer is available. They have not agreed to expand the existing group or confirmed that a volunteer can help. A useful next step would be to check volunteer availability and discuss whether a second session could protect both access and support. That is a possible way forward, not a decision already made.")

add("B2", "Conduzir uma discussão de modo cooperativo", "Retomar pontos, convidar contribuições e formular uma pergunta que ajude um grupo a decidir.", "cooperation", "QUESTIONS / Wh-; DISCOURSE MARKERS; MODALITY",
"Facilitar uma discussão envolve resumir sem distorcer e abrir espaço para quem ainda não falou. Uma pergunta útil relaciona a divergência a uma decisão concreta, em vez de repetir opiniões indefinidamente.", """
Our household is divided between a strict cleaning rota and a flexible system. We have heard from two people, but the person who works nights has not spoken. Her timetable may change what is practical. ~~ [Before we decide], could we hear how the options would work for someone on night shifts? || Whose perspective has not yet been heard? || Identifique a experiência que falta na discussão. || someone on night shifts
Our study group has spent ten minutes discussing presentation topics. Two ideas are popular, but nobody has checked whether enough sources are available. We need a criterion for choosing rather than another vote on personal preference. ~~ [Could we compare] the available sources before choosing a topic? || What should the group compare before choosing? || Procure o critério que ajudaria a decidir. || the available sources
The team is debating whether to move a deadline. The client contact has not explained which parts are essential for the first delivery. Without that information, we may argue about work that could be scheduled later. ~~ [Could you clarify] which features the client needs in the first delivery? || Which person holds a missing piece of information? || Identifique quem pode esclarecer a necessidade do cliente. || the client contact
Our friends disagree about visiting the coast or staying in town. One person has mentioned cost, another travel time, but nobody has summarised both concerns. We could look for an option that respects them together. ~~ [So far], we have identified cost and travel time as the main concerns. || What two concerns have emerged? || Procure os dois critérios já apresentados. || cost and travel time
The club meeting is becoming repetitive. Members agree on the need to welcome beginners but disagree about dates. We can separate that agreement from the unresolved practical issue. ~~ [Can we agree] to check two possible dates and bring the results to the next meeting? || How many possible dates should be checked? || Identifique a providência delimitada que pode destravar a discussão. || two possible dates
""", "A fictional group agrees it needs a beginner session but disagrees about the time and format. Write a short facilitator contribution that summarises agreement, names the remaining questions, invites an unheard perspective and proposes a next step.", "It sounds as though we agree on offering a session that helps beginners understand the club before joining a full activity. The unresolved questions are when to hold it and whether part of it could be online. We have heard several views from regular evening members. Could someone who usually works evenings explain which option would be practical for them? After that, I suggest checking two possible times against room and volunteer availability. We could bring those details to the next meeting rather than make a final decision without knowing whether either option is feasible.")

add("B2", "Desenvolver a contribuição de outra pessoa", "Relacionar uma nova ideia a uma contribuição anterior, preservando sua intenção e acrescentando uma consequência.", "cooperation", "DISCOURSE MARKERS; CLAUSES / Conditional",
"Building on e that would also conectam uma contribuição a outra. Desenvolver uma ideia não é atribuir ao primeiro falante uma sugestão que ele não fez. Nomeie a base e sua própria extensão.", """
My housemate suggests labelling shared food so that nobody uses something reserved for a meal. I think the idea could also help us notice what needs to be eaten soon. That extra purpose is my addition, not part of her original request. ~~ [Building on that], we could add a small shelf for food that should be used first. || What extra shelf is proposed? || Identifique a extensão feita à ideia original. || food that should be used first
A classmate suggests sharing presentation slides before class so that everyone can read key terms. I agree and see another way to make the shared material useful. We could identify unclear points beforehand. ~~ [That would also] let us collect questions before the presentation begins. || What could be collected in advance? || Procure a consequência adicional da proposta do colega. || questions
A colleague proposes a checklist for new requests. It would help us collect the necessary details before work starts. I want to add a review step without making the checklist much longer. ~~ [To develop that idea], we could test the checklist on two recent requests before using it routinely. || On what should the checklist be tested? || Identifique o teste proposto como extensão da ideia. || two recent requests
My friend suggests leaving one afternoon free during our trip. That would give us flexibility if a visit takes longer than expected. I want to connect that flexibility with a specific travel need. ~~ [Building on your suggestion], we could use that afternoon for any place we miss because of the weather. || What disruption could the free afternoon help manage? || Procure o risco que a extensão da proposta acomoda. || the weather
A member suggests displaying beginners' work at the club entrance. I agree that this could show newcomers what they might learn. I would also like to include short comments about the learning process. ~~ [That could be extended] with notes explaining what each person found difficult at first. || What should the added notes explain? || Identifique a nova informação sugerida além da exposição. || what each person found difficult at first
""", "A colleague suggests a shared list of common questions for new members. Respond by recognising the purpose, adding one useful extension and proposing a small test. Make clear which idea was the colleague's and which is your addition.", "Your suggestion of a shared list would help new members find answers without having to ask the same questions repeatedly. Building on that, I would add a short section showing who to contact when the list does not answer a question. That is an extra step rather than something your original proposal required. We could test both parts with the next three newcomers and ask where they still need help. If the contact section becomes too long, we could replace it with one named welcome volunteer. This would let us improve the idea through use rather than make the first version unnecessarily complicated.")

add("B2", "Explicar um procedimento com precisão", "Apresentar etapas, razões, exceções e verificações de um procedimento em linguagem clara.", "information", "CLAUSES / Conditional; PASSIVES / Passives: form; DISCOURSE MARKERS",
"Um procedimento claro distingue ações obrigatórias, verificações e exceções. Explique por que uma condição importa e indique a quem recorrer quando ela não é satisfeita. Clareza não depende de usar vocabulário técnico desnecessário.", """
We share a washing machine with several flats. To avoid two bookings overlapping, the person who finishes must leave the door open and mark the slot as complete. If the machine stops with water inside, nobody should begin another load. ~~ In that case, the fault [must be reported] to the building contact before the next booking. || To whom must the fault be reported? || Identifique o contato definido para a exceção. || the building contact
Our class archive contains interview recordings. A recording may be shared only if the speaker has agreed to that use. A file with unclear permission should be kept out of the public folder until the tutor checks it. ~~ Permission [must be checked] before any recording is added to the public archive. || Which folder should exclude files with unclear permission? || Procure a pasta que não pode receber o arquivo sem verificação. || the public folder
The team sends a draft for review before producing a final document. Changes should be collected in one file to avoid conflicting versions. If two reviewers disagree, the author asks for a decision rather than silently choosing one instruction. ~~ Conflicting comments [should be resolved] before the final version is approved. || What should be resolved before final approval? || Identifique o tipo de conflito que exige decisão. || conflicting comments
The guesthouse has a key box for late arrivals. Guests receive a code on the arrival day and should close the box after removing the key. If the code fails, they must call the listed contact rather than try other boxes. ~~ The listed contact [should be called] if the code does not open the box. || What should guests do if the code fails? || Procure a ação definida para a falha do código. || call the listed contact
The club lends microphones after checking the cables and recording the borrower's name. Returned equipment goes to a volunteer, who checks it before marking the loan complete. A damaged cable should not be put back into circulation. ~~ Any damage [must be recorded] before the microphone is lent again. || What must be recorded before another loan? || Identifique a informação necessária antes de reemprestar. || any damage
""", "Explain a fictional equipment-loan procedure to a new volunteer. Include normal steps, a check that must happen before another step, one exception and what to do when that exception occurs.", "First, ask the borrower which microphone they need and check that its cable works. Record the borrower's name and the expected return time before handing over the equipment. When it comes back, a volunteer should inspect it before closing the loan record. If the cable is damaged, mark the item as unavailable and tell the equipment coordinator. It must not be lent again until the problem has been checked. The purpose of the final inspection is to ensure that the next borrower receives working equipment and that any problem can be traced to the correct loan.")

add("B2", "Avaliar uma obra relacionando forma e efeito", "Analisar uma escolha de uma obra cultural e explicar seu efeito, apoiando a opinião em detalhes.", "creative", "CONJUNCTIONS; ADJECTIVES / Modifying; DISCOURSE MARKERS",
"Uma avaliação desenvolvida liga uma escolha de forma ao efeito sobre o público. Uma preferência pessoal pode ser explicitada, mas precisa de exemplos quando sustenta uma recomendação. Crítica da obra não é ataque ao autor.", """
The novel moves between two sisters' accounts of the same family argument. At first, the repeated events seem unnecessary, but each version reveals information the other sister avoids. This structure made me reconsider who I trusted. ~~ The alternating voices [create] uncertainty rather than a single clear judgment about the family. || What does the structure make the reader reconsider? || Identifique o efeito produzido pelas duas versões. || who I trusted
The exhibition places an old street photograph beside a recent image taken from the same position. Instead of giving a long explanation, it lets visitors notice what has changed and what remains. A few captions provide dates and context. ~~ The paired images [encourage] visitors to compare the city for themselves. || What two kinds of image are paired? || Procure os materiais visuais que sustentam a interpretação. || an old street photograph
The documentary follows one worker through an ordinary day rather than interviewing many experts. This creates a strong personal connection, but it also limits how much the film can say about the whole industry. Both effects matter in a review. ~~ The narrow focus [makes] the story personal while leaving wider conditions less explored. || What broader subject remains less explored? || Identifique o limite associado à escolha de foco. || wider conditions
The audio tour uses short recordings of residents between the guide's explanations. Their different memories make the harbour feel lived in rather than simply historic. However, some recordings are hard to hear when traffic is loud. ~~ The residents' voices [give] the tour a personal quality that the practical sound problem sometimes weakens. || Whose voices give the tour a personal quality? || Procure a escolha de conteúdo que produz o efeito. || the residents' voices
The play leaves an important disagreement unresolved at the end. Some audience members found this frustrating, but I thought it suited a story about people who struggle to listen. An easy agreement would have weakened that theme. ~~ The unfinished ending [reinforces] the difficulty of communication rather than offering a comforting solution. || What difficulty does the ending reinforce? || Identifique a relação entre final e tema. || the difficulty of communication
""", "Review a real or imaginary creative work. Discuss one choice of form or structure, explain its effect with a specific detail, acknowledge a limitation and recommend it to a suitable audience.", "The imaginary exhibition 'A Street Through Time' pairs old photographs with recent images from the same viewpoints. This simple structure encourages visitors to compare details rather than receive a fixed explanation. In one pair, an old workshop has become a café, while the entrance and upper windows remain unchanged. That contrast makes the history feel connected to everyday life. The approach is engaging, although it leaves some social questions unexplored because the captions are brief. I would recommend it to visitors who enjoy observing places closely, but anyone seeking a detailed history would need additional material.")

add("B2", "Discutir diferenças culturais com nuance", "Comparar práticas e interpretações reconhecendo diversidade interna e limites da própria experiência.", "opinion", "DETERMINERS / Quantity; ADVERBS / Modifying; CONJUNCTIONS",
"In some settings e from my experience limitam o alcance de uma afirmação. Uma prática pode ter interpretações diferentes conforme relação e contexto. Perguntar sobre preferências evita tratar grupo cultural como comportamento uniforme.", """
In one household I visited, guests were encouraged to help clear the table. In another, the hosts preferred guests to remain seated. I initially worried that one response might seem rude, but both families were trying to be welcoming in different ways. ~~ Rather than generalise, I now [ask] whether help would be useful. || What does the speaker ask about now? || Procure a estratégia que substitui a generalização cultural. || whether help would be useful
In two courses I attended, learners handled disagreement differently. One group interrupted freely, while another waited for a clear invitation. The difference also reflected the tutors' styles and the learners' familiarity with each other. ~~ It would be [misleading] to attribute the whole difference to nationality. || What explanation should not be treated as the only cause? || Identifique a explicação cultural simplificadora que o texto questiona. || nationality
My colleagues have different preferences about direct feedback. Some value a quick correction, while others prefer a private conversation with more context. These preferences do not follow a simple division between countries or age groups. ~~ We [check] how each person prefers to receive feedback instead of guessing. || What preference does the team check individually? || Procure a pergunta sobre a pessoa, em vez de uma suposição sobre o grupo. || how each person prefers to receive feedback
A travel article says that bargaining is common in the region's markets. That does not mean every seller expects it for every product. Fixed-price shops, local rules and the relationship between people can change the interaction. ~~ Visitors should [observe] the setting and ask politely rather than assume bargaining is always appropriate. || What should visitors observe? || Identifique o contexto que limita a orientação geral. || the setting
Our club includes members with different ideas about punctuality. Transport, caring responsibilities and the kind of event affect what each person can manage. We agreed on a start time and a way to inform the group about delays. ~~ A shared arrangement [helps] more than labelling some members as naturally careless. || What did the group agree about delays? || Procure a providência prática acordada sem julgar identidades. || a way to inform the group
""", "Discuss a difference in communication or routine that you have observed or can imagine. Offer at least two possible influences, explain the limits of your experience and suggest a respectful way to find out what individuals prefer.", "In two groups I joined, people handled disagreement differently. One group challenged ideas immediately, while the other waited until the speaker had finished. It would be too simple to explain this only through cultural background. The tutors' expectations, the task and how well members knew each other probably mattered as well. My experience involved only a few people, so it cannot represent everyone from either place. In a new group, I would ask how members prefer to organise discussion and agree on a clear way to contribute. That would make expectations visible without treating anyone's habits as the only correct approach.")

add("B2", "Explicar um termo e sua consequência prática", "Reformular informação especializada familiar em linguagem acessível sem alterar condições relevantes.", "mediation", "CLAUSES / Relative; VERBS / Linking; MODALITY",
"Explicar um termo exige ligar a definição à ação que a pessoa precisa realizar. Uma simplificação útil preserva restrições; não pode acrescentar garantias. Confirme o sentido no texto-fonte apresentado.", """
The building notice says that the room is available on a 'first-come, first-served' basis. A neighbour thinks this means residents have reserved places automatically. The notice actually describes how available places are allocated when people arrive. ~~ In this notice, the phrase [means] that earlier arrivals receive the available places before later arrivals. || Who receives available places first? || Identifique a consequência prática do termo no aviso. || earlier arrivals
The assignment asks for 'peer feedback', which worries a learner who thinks classmates will decide her final grade. The tutor's note says classmates only comment on a draft, while the tutor awards the grade. ~~ Here, peer feedback [means] comments from classmates, not the final assessment. || Who gives the comments in peer feedback? || Preserve a distinção entre comentário e nota final. || classmates
The equipment guide calls the first version a 'prototype'. A client assumes that it is ready for everyday use. The guide says it is a trial model used to explore a design and identify changes before production. ~~ In this guide, a prototype [is] a trial model rather than a finished product. || What kind of model is a prototype here? || Identifique a definição que evita tratá-lo como produto final. || a trial model
The guesthouse email says a booking is 'provisional' until a confirmation message arrives. A traveller thinks sending the request has already secured the room. The wording explicitly separates a request from confirmed availability. ~~ Here, provisional [means] not yet finally confirmed. || What message is needed before the traveller can treat the booking as confirmed? || Procure a etapa que transforma pedido em reserva confirmada. || a confirmation message
The club notice describes a 'waiting list'. A new member assumes that everyone on it can attend the next session. The notice says people will be contacted if a booked place becomes free. ~~ Being on this list [means] waiting for a possible vacancy, not holding a confirmed place. || What must become available before someone may be contacted? || Identifique a condição prática para chamar alguém da lista. || a booked place
""", "Source note: 'Places are allocated on a first-come, first-served basis. Joining the waiting list does not guarantee a place; we will contact you if a vacancy becomes available.' Explain both terms to a newcomer and say what they should and should not assume.", "The first phrase means that available places are given to earlier applicants before later ones. If all places are taken, joining the waiting list records your interest in a possible vacancy. It does not mean that a place has been reserved for you. The organisers will contact you if someone withdraws and a place becomes available according to their process. You should therefore wait for a confirmation before making plans that depend on attendance. The note does not explain exactly how the waiting list is ordered, so that detail would need to be checked rather than assumed.")

add("B2", "Redigir uma proposta fundamentada", "Estruturar uma proposta para um destinatário específico com objetivo, justificativa, condições e próximo passo.", "writing", "DISCOURSE MARKERS; CLAUSES / Conditional; MODALITY",
"Uma proposta distingue o problema, a medida e a decisão solicitada. Razões e condições devem permitir ao leitor avaliar viabilidade. Um próximo passo limitado é diferente de exigir aprovação irrestrita de todo o plano.", """
Our household spends time arguing about small shared purchases. A short monthly budget discussion could make priorities clearer without requiring agreement on every personal expense. The proposal should focus only on items that everyone uses. ~~ I [recommend] a monthly review of shared household purchases, beginning with a one-month trial. || What kind of purchases would the review cover? || Identifique o escopo limitado da proposta. || shared household purchases
The student council wants better support for new learners. A welcome guide would help, but it needs someone to maintain it after the current class leaves. The proposal should include that responsibility rather than only the first draft. ~~ We [propose] assigning a named contact to review the guide at the start of each term. || When should the guide be reviewed? || Procure a frequência de manutenção proposta. || at the start of each term
Our team wants to reduce repeated customer questions. We propose a short help page, tested with real users before it becomes the main source of guidance. The first decision should approve a small test rather than a permanent replacement. ~~ We [request] approval for a two-week pilot with five volunteer users. || How long would the pilot last? || Identifique o período solicitado para o teste. || two-week
The town group wants visitors to explore beyond the central square. A self-guided route could help, but it needs clear directions and a way to report mistakes. Volunteers can draft it before any public printing expense. ~~ We [suggest] testing a digital draft before producing printed copies. || What should be tested before printing? || Procure a etapa preliminar que reduz o compromisso inicial. || a digital draft
The club hopes to offer a beginner session without weakening support for current members. A second session may be feasible if two volunteers agree to lead it. The proposal should identify that dependence clearly. ~~ We [recommend] a trial session only after two volunteer leaders are confirmed. || How many volunteer leaders must be confirmed? || Identifique a condição de pessoal antes da execução. || two volunteer leaders
""", "Write a proposal to a fictional club committee for a small beginner activity. Explain the need, proposed action, two reasons, a condition for running it and the specific decision you want the committee to make.", "I propose a short monthly introduction for people interested in joining the club. Newcomers currently have to enter a full session without knowing the equipment or routines, which can be discouraging. An introduction would clarify expectations and let them try one manageable activity. It could also reduce repeated explanations during the main session. I suggest a one-session trial with no more than eight participants. The trial should run only if two experienced volunteers are available and the usual room can be booked. I am asking the committee to approve planning for this limited trial, after which we would report feedback before proposing any regular programme.")

add("B2", "Dar feedback específico e construtivo", "Relacionar um aspecto revisável ao efeito no destinatário e propor uma melhoria respeitosa.", "cooperation", "MODALITY / Could; Would; CONJUNCTIONS",
"Feedback construtivo descreve algo observável, explica seu efeito e propõe revisão. Critique a mensagem ou o procedimento, evitando atribuir incompetência ou intenção à pessoa. Uma sugestão precisa deixar claro o que melhoraria.", """
My housemate wrote a notice about shared cleaning. It lists tasks clearly but does not say whether the dates are fixed or suggested. Readers may treat a draft as a final rule. I want to improve the notice without dismissing the work. ~~ You [could add] a sentence inviting comments before the timetable becomes final. || What should the added sentence invite? || Identifique como tornar visível o estado de rascunho. || comments
A classmate's presentation has useful examples, but the main point appears only at the end. The audience may not understand why the examples matter while listening. A small change in order could make the talk easier to follow. ~~ You [could state] the main idea near the beginning and return to it after the examples. || Where should the main idea first appear? || Procure a mudança de organização proposta. || near the beginning
The draft customer email explains the delay but gives no date for the next update. Even if the cause remains uncertain, a clear update time would help the customer know what to expect. I want to comment on the missing detail rather than the writer's attitude. ~~ It [would help] to add when we will contact the customer again. || What timing detail is missing? || Identifique a informação concreta que o destinatário precisa. || when we will contact the customer again
My friend has written directions from the station to our guesthouse. The instructions are accurate but use a café as a landmark without saying its name. A visitor could stop at the wrong café. The fix can be brief. ~~ You [could include] the café's name so that the landmark is unambiguous. || What should be added to identify the landmark? || Procure o detalhe que reduz ambiguidade nas instruções. || the café's name
A club poster looks attractive but uses a small pale font for the starting time. People may notice the image without being able to find the practical information quickly. The problem concerns readability rather than taste alone. ~~ I [would suggest] making the starting time larger and increasing its contrast. || Which information should be made larger? || Identifique o dado cuja leitura precisa melhorar. || the starting time
""", "Give feedback on this fictional notice: 'Come to our workshop next month! Bring what you need. Ask someone for details.' Identify two specific problems, explain their effect and suggest clear revisions while keeping a respectful tone.", "The invitation sounds friendly, but two practical details need to be clearer. First, 'next month' does not give a date or time, so readers cannot check whether they are available. I suggest adding the full date and the starting and finishing times. Second, 'bring what you need' assumes that newcomers already know the activity. A short list of required items would make the notice more useful. It would also help to replace 'ask someone' with a named contact or an email address. These changes would preserve the welcoming tone while giving people enough information to decide whether to attend.")

add("B2", "Planejar contingências e avaliar riscos", "Antecipar dificuldades plausíveis, propor respostas proporcionais e manter visíveis as condições do plano.", "cooperation", "CLAUSES / Conditional; MODALITY / Might; Should",
"Um plano de contingência responde a uma possibilidade sem afirmar que o problema vai ocorrer. Diferencie probabilidade, impacto e medida disponível. A resposta precisa ser proporcional e ter responsável ou gatilho claro.", """
We are hosting a meal for relatives, and the oven has been unreliable. It may work perfectly, but relying on it for every dish would leave us with few alternatives. We can prepare one cold dish and identify a nearby place that sells ready-made food. ~~ If the oven [fails], we will use the prepared dishes and order the main course. || What event would trigger the backup plan? || Identifique a condição que ativa a alternativa. || the oven fails
Our class is presenting to a visiting group. The room has a screen, but the connection has failed before. We can save a local copy and bring a short printed outline rather than assume there will be no problem. ~~ If the screen [stops working], we can present from the printed outline. || What backup material can the class use? || Procure o material disponível para a falha técnica. || the printed outline
The team has one colleague who knows the full delivery process. She may be available all week, but her absence would create a serious gap. We should document the steps and let another colleague practise them. ~~ If she [is unavailable], the trained colleague can manage the routine delivery steps. || Who could manage routine steps during her absence? || Identifique a pessoa preparada para a contingência. || the trained colleague
Our ferry may be delayed by weather. We have a train connection that cannot be changed at short notice, so the delay could affect the rest of the trip. Staying near the port the previous night would reduce that dependence. ~~ If the ferry [is delayed], we should contact the rail operator before the train departs. || Who should be contacted before train departure? || Procure o contato indicado para lidar com a conexão. || the rail operator
The club plans an outdoor performance. A rain forecast alone does not cancel it, but the organisers will check conditions before equipment is moved. The hall is reserved as a backup, and one person will announce any change. ~~ If the conditions [are unsuitable], the event coordinator will confirm the move indoors. || Who confirms a move indoors? || Identifique o responsável pela decisão de contingência. || the event coordinator
""", "Plan a fictional outdoor event. Identify two plausible difficulties, explain their potential effects, and define a proportionate backup with a trigger and a responsible person.", "For the outdoor reading event, the main risks are unsuitable weather and a failed sound system. Rain could damage equipment and make the space uncomfortable, so we should reserve the library hall as a backup. The coordinator will check conditions at nine and announce any move before volunteers carry equipment outside. A sound failure would make a large audience difficult to reach. We should test the microphone beforehand and keep the audience small enough for an unamplified reading if necessary. These measures do not imply that either problem will occur; they give the team clear actions if the relevant conditions arise.")

add("B2", "Apresentar e responder a objeções", "Organizar uma apresentação desenvolvida e responder a uma objeção com justificativa e limite claros.", "audience", "DISCOURSE MARKERS; CONJUNCTIONS; MODALITY",
"Uma apresentação eficaz antecipa uma dúvida relevante e responde sem prometer demais. Separe o objetivo da medida e indique o limite da resposta. Uma objeção pode ajudar a ajustar uma proposta sem invalidar seu propósito.", """
I am presenting a plan for shared household purchases. Someone asks whether a common list will stop people buying things they personally enjoy. The proposal only covers shared essentials, so I should clarify its scope rather than defend control over all shopping. ~~ The list [would cover] shared essentials, not personal choices. || What is excluded from the proposed list? || Identifique o limite que responde à objeção. || personal choices
Our class is proposing a welcome guide. A listener worries that it will become outdated quickly. We cannot guarantee that every detail will stay correct, but we can explain how updates would be managed. ~~ A named editor [would review] dates and contacts at the start of each term. || Who would review the guide? || Procure o responsável proposto para manter o conteúdo. || a named editor
I am presenting a trial customer-help page. A colleague asks whether this means customers will no longer be able to call. That was not the proposal: the page is an additional route for routine questions. ~~ Telephone support [would remain] available while we test the page. || Which support route would remain available? || Identifique a opção que a proposta preserva. || telephone support
Our group is proposing a self-guided town walk. Someone asks whether it will replace professional guides. We should explain that it offers a basic route for visitors who prefer to explore independently. ~~ The route [would complement] guided tours rather than replace their detailed interpretation. || What would the route complement? || Procure a relação proposta com o serviço existente. || guided tours
The club is considering a beginner session. A member asks whether experienced players will lose rehearsal time. The proposed session uses a separate slot and depends on extra volunteers, so that concern needs a specific answer. ~~ The trial [would use] a separate slot, provided that volunteers and the room are available. || What kind of time slot would the trial use? || Identifique como a proposta responde à preocupação sobre tempo atual. || a separate slot
""", "Prepare a short presentation for a proposal you choose. Include an aim, two reasons, a likely objection and a response that explains the scope or limit of your proposal. End with a clear decision request.", "I propose a two-week trial of a shared page for routine customer questions. The aim is to make simple information easier to find and reduce repeated explanations. It would also help us keep standard answers consistent. One reasonable concern is that customers might feel forced to use the page instead of speaking to someone. That is not the proposal: telephone support would remain available, and the page would offer an additional option. We would review questions and user comments before deciding whether to continue. I am asking for approval to prepare and test the page with a small group, rather than replace any existing service immediately.")

add("B2", "Integrar perspectivas em uma decisão fundamentada", "Sintetizar informações e posições, avaliar condições e propor um próximo passo que respeite incertezas e responsabilidades.", "synthesis", "REPORTED SPEECH; CLAUSES / Conditional; DISCOURSE MARKERS",
"Uma decisão fundamentada distingue fatos, posições, condições e ações. A síntese precisa preservar divergências e responsabilidades. Se falta informação essencial, pode propor um passo de verificação em vez de apresentar a decisão como concluída.", """
Our household wants a quieter shared space. One person suggests fixed quiet hours; another needs flexibility because of changing shifts. Both agree that late-night music should be discussed in advance. We have not compared the next month's schedules yet. ~~ We [could begin] with an agreed notice period and review quiet hours after checking everyone's shifts. || What information should be checked before fixing quiet hours? || Identifique a informação necessária para ajustar a decisão. || everyone's shifts
The class wants to publish interview extracts. Some learners favour a public website, while others prefer a class-only archive. The interview guests agreed to classroom use, but public use has not been confirmed. That permission matters before choosing the final format. ~~ We [should keep] the extracts in the class archive unless wider permission is obtained. || What kind of use has already been agreed? || Preserve o alcance da autorização existente. || classroom use
The sales team wants an early launch, while support staff want more testing. The main features work in the trial, but the help process has not been checked with new users. A limited preview could meet part of the sales aim without claiming a finished service. ~~ We [could offer] a preview to a small group while testing the help process. || What process still needs testing? || Identifique a condição de qualidade que continua aberta. || the help process
Two travellers prefer a flexible route, while another needs confirmed step-free accommodation. These aims can be combined only if suitable rooms are secured first. The group has found possible towns but has not confirmed any room. ~~ We [should confirm] accessible accommodation before leaving the rest of the daily route flexible. || What should be confirmed first? || Identifique o requisito que antecede a flexibilidade do trajeto. || accessible accommodation
The club wants to welcome more beginners without reducing individual support. Mira proposes a second session; Jon would support it if another leader is available. A coordinator will check that availability by Thursday, and no final expansion has been approved. ~~ The next step [is to wait] for the coordinator's confirmation before deciding whether the second session can run. || By which day will availability be checked? || Preserve o prazo e o caráter pendente da decisão. || Thursday
""", "Fictional sources: The club chair wants more beginner places. A tutor warns that larger groups may reduce individual support. A volunteer could lead a second session if the hall is free. The coordinator will check the hall by Thursday. Write a synthesis and conditional recommendation, preserving what is agreed and what remains unresolved.", "The chair prioritises giving more beginners access, while the tutor is concerned about maintaining individual support. These aims are compatible in principle, but simply enlarging the existing group may not meet both. A second session is a possible alternative because a volunteer may be available to lead it. However, that option depends on the hall being free, which the coordinator will check by Thursday. I recommend waiting for that confirmation before announcing any extra places. If the hall is available and the volunteer confirms, the club could run a limited second-session trial and review participation and support afterwards. No expansion has been finally approved yet.")

B2_INTERPRETATIONS = [
    ("How does the speaker support the proposal?", "By linking a practical benefit to a concrete example.", "By treating one example as proof that the plan always works.", "By replacing the stated aim with a personal criticism.", "By claiming that the proposal has already been implemented."),
    ("How should the reservation be interpreted?", "It recognises a difficulty while retaining support for the proposal.", "It withdraws the proposal and rejects its original aim.", "It claims that the difficulty is imaginary.", "It guarantees that the suggested adjustment removes every problem."),
    ("What guides the final preference?", "The relative importance of the criteria in this situation.", "A rule that the cheapest option is always the best.", "An assumption that a disadvantage makes every option impossible.", "A claim that all participants have identical priorities."),
    ("What does the conditional offer mean?", "There is flexibility in one detail if an essential requirement is met.", "Every proposed change has been accepted without limits.", "The essential requirement has already been withdrawn.", "A final agreement exists even though the condition is unconfirmed."),
    ("What is the status of the imagined outcome?", "It depends on a condition that is not currently available or confirmed.", "It is an announcement of a change that has already happened.", "It is a guarantee that the speaker will implement the change.", "It proves that the present arrangement has no value."),
    ("What is the speaker doing with the alternative past?", "Considering how a different earlier action might have changed the result.", "Claiming that the preventive action actually happened.", "Changing the reported facts to remove responsibility.", "Guaranteeing that every future attempt will succeed."),
    ("Which reading respects the degree of certainty?", "An observation supports a possibility, while other explanations remain open.", "The preferred explanation has been proved to be the only cause.", "Uncertainty means that the reported observation did not occur.", "A cautious recommendation guarantees the predicted outcome."),
    ("What should a more formal version preserve?", "The requested action and its practical conditions.", "Only the polite opening, with the actual request removed.", "A new deadline chosen without telling the recipient.", "A claim that the recipient has already agreed."),
    ("What makes the proposed response useful?", "It distinguishes an available action from details still being checked.", "It gives an unconfirmed cause as a definite explanation.", "It uses an apology instead of offering any next step.", "It promises a result outside the speaker's control."),
    ("How is the attitude best characterised?", "It combines a position with a specific reservation or limit.", "It rejects the entire aim without considering an alternative.", "It approves every detail without qualification.", "It reports a final decision made by all participants."),
    ("What matters when applying the notice?", "The general option must be read together with its conditions and exceptions.", "A general option cancels every later restriction.", "A request always guarantees that the requested place is available.", "A condition may be ignored when it is inconvenient."),
    ("Why might both accounts be accurate?", "They can describe different periods, stages or scopes.", "Any two different statements necessarily contradict each other.", "A personal account always overrules a written record.", "Different measures can be merged without naming what they measure."),
    ("What must a fair synthesis preserve?", "Each person's reasons and the distinction between shared aims and unresolved choices.", "An invented agreement that removes the disagreement.", "The mediator's preference as if both people had expressed it.", "A final decision that the source discussion has not made."),
    ("What does the contribution do for the discussion?", "It connects the current disagreement to missing information or a concrete next step.", "It ends the discussion by assuming everyone agrees.", "It repeats a personal preference without considering other needs.", "It excludes people whose schedules differ from the majority."),
    ("How is the second idea related to the first?", "It acknowledges the original purpose and adds a clearly identified extension.", "It attributes a new requirement to the first speaker without saying so.", "It rejects the first idea without explaining why.", "It claims that an untested extension has already succeeded."),
    ("What makes the procedure clear?", "It links normal steps to a check or exception and explains what to do next.", "It treats every check as optional even when the source requires it.", "It replaces a specific contact with an unspecified promise.", "It assumes an exception can never occur."),
    ("What supports the evaluation of the work?", "A connection between a specific creative choice and its effect on the audience.", "A personal attack on the creator's competence.", "An unsupported claim that everyone will react in the same way.", "A summary that avoids discussing any feature of the work."),
    ("What avoids an oversimplified cultural explanation?", "Considering context and individual preferences rather than assigning one rule to everyone.", "Treating a small personal sample as a complete description of a population.", "Assuming nationality is the only influence on behaviour.", "Labelling unfamiliar practices as automatically less respectful."),
    ("What should the explanation of the term achieve?", "Connect its meaning to the practical consequence without inventing guarantees.", "Repeat the unfamiliar word without explaining it.", "Replace the source condition with the speaker's preferred rule.", "Promise an outcome that the notice does not promise."),
    ("What decision does the proposal seek?", "A defined next step whose scope and conditions are visible.", "Unrestricted approval for every possible later expansion.", "Confirmation that a proposed trial has already happened.", "Permission to omit the condition that makes the plan feasible."),
    ("Why is the feedback constructive?", "It connects a specific revisable feature to its effect and a possible improvement.", "It blames the writer's character instead of discussing the work.", "It offers a personal preference without identifying any change.", "It declares the whole task worthless because one detail needs revision."),
    ("How should the backup plan be understood?", "It defines a response to a possible difficulty without claiming that it will occur.", "It proves that the original plan is certain to fail.", "It guarantees that no further problem can arise.", "It replaces every practical action with a warning."),
    ("What makes the response to the objection relevant?", "It clarifies the proposal's scope or conditions in relation to the specific concern.", "It dismisses the listener without addressing the concern.", "It promises benefits beyond the proposal's stated scope.", "It changes a limited trial into a final permanent decision."),
    ("What should the recommendation keep visible?", "Confirmed information, differing priorities and the condition still awaiting a check.", "Only the most enthusiastic view, presented as everyone's agreement.", "A promise that the unresolved condition has already been satisfied.", "A final outcome that is unrelated to the sources."),
]


AUTHORED_DISTRACTORS = {
    "two bags of rice": [
        "three packets of pasta",
        "two bottles of milk",
        "four loaves of bread"
    ],
    "using the library": [
        "booking a classroom",
        "applying for a course",
        "borrowing sports equipment"
    ],
    "a sample customer request": [
        "a draft staff timetable",
        "a sample delivery invoice",
        "an example training budget"
    ],
    "the old harbour": [
        "the central market",
        "the town square",
        "the railway station"
    ],
    "a simple rhythm": [
        "a short melody",
        "a breathing exercise",
        "a dance step"
    ],
    "two weeks": [
        "one month",
        "three days",
        "six weeks"
    ],
    "which part they found unclear": [
        "which mark the tutor will award",
        "which source the writer must cite",
        "which topic the tutor has approved"
    ],
    "a separate question period": [
        "a longer written report",
        "an extra planning day",
        "a weekly training session"
    ],
    "the train": [
        "the coach",
        "the plane",
        "the ferry"
    ],
    "an indoor backup venue": [
        "a second outdoor stage",
        "a larger sound system",
        "a later finishing time"
    ],
    "reducing daily travel": [
        "having space for frequent visitors",
        "avoiding shared facilities",
        "gaining a private garden"
    ],
    "the weekly course": [
        "the intensive course",
        "the self-study option",
        "the summer workshop"
    ],
    "reliable support": [
        "the lowest initial price",
        "the largest number of features",
        "a familiar brand name"
    ],
    "the guesthouse": [
        "the central hotel",
        "an airport hotel",
        "a rented room by the harbour"
    ],
    "to welcome newcomers": [
        "to prepare advanced performers",
        "to replace all existing equipment",
        "to reduce the number of sessions"
    ],
    "by nine": [
        "by eight",
        "by ten",
        "by midnight"
    ],
    "Thursday": [
        "Monday",
        "Tuesday",
        "Friday"
    ],
    "a preview": [
        "a finished service",
        "a final approval session",
        "a public product launch"
    ],
    "a step-free room": [
        "a room on the top floor",
        "a room beside the stairs",
        "a larger shared room"
    ],
    "setup time": [
        "travel time",
        "the interval",
        "rehearsal time"
    ],
    "a shared workspace": [
        "a private guest bedroom",
        "a storage room",
        "a laundry room"
    ],
    "working learners": [
        "visiting tutors",
        "full-time school pupils",
        "retired teachers"
    ],
    "the menu": [
        "the login screen",
        "the pricing page",
        "the help button"
    ],
    "a car": [
        "a bicycle",
        "a boat",
        "a private guide"
    ],
    "more performers": [
        "more stage technicians",
        "fewer experienced members",
        "visiting photographers"
    ],
    "my bag": [
        "my coat",
        "my diary",
        "my pocket"
    ],
    "the file": [
        "the timetable",
        "the microphone",
        "the classroom door"
    ],
    "the larger room": [
        "a second printer",
        "a different caterer",
        "a later delivery"
    ],
    "the harbour notice": [
        "the hotel brochure",
        "the station map",
        "the coach timetable"
    ],
    "the final group": [
        "the first group",
        "the visiting audience",
        "the equipment volunteers"
    ],
    "fewer people using it": [
        "more frequent cleaning",
        "a new rubbish collection day",
        "a longer cooking schedule"
    ],
    "a positive experience": [
        "a measured rise in exam scores",
        "a confirmed improvement in pronunciation",
        "a change in attendance rules"
    ],
    "fewer customers": [
        "more support staff",
        "shorter opening hours",
        "a new payment system"
    ],
    "availability": [
        "the history of the building",
        "the owner's qualifications",
        "the size of the kitchen"
    ],
    "a local festival": [
        "a transport strike",
        "a school closure",
        "a change of club venue"
    ],
    "into the cupboard": [
        "into the kitchen",
        "onto the balcony",
        "beside the stairs"
    ],
    "the word limit": [
        "the marking deadline",
        "the required reading list",
        "the course fee"
    ],
    "A17": [
        "A71",
        "B17",
        "A27"
    ],
    "the street and the room": [
        "the station and the hotel",
        "the room and the restaurant",
        "the car park and the café"
    ],
    "Saturday morning": [
        "Saturday afternoon",
        "Friday evening",
        "Sunday morning"
    ],
    "a written appointment confirmation": [
        "an immediate refund",
        "a new repair contract",
        "a replacement key"
    ],
    "a short meeting": [
        "an automatic higher mark",
        "a different final assignment",
        "a refund of course fees"
    ],
    "inspection": [
        "payment of a new fee",
        "approval of a new design",
        "completion of the next order"
    ],
    "on the opposite side": [
        "on the same corridor",
        "beside the reception desk",
        "above the repair area"
    ],
    "a place at the replacement session": [
        "a confirmed refund for every participant",
        "a free annual membership",
        "a private lesson the next day"
    ],
    "what happens during holidays": [
        "who buys the cleaning products",
        "when the rota was first written",
        "whether the kitchen is shared"
    ],
    "to reflect": [
        "to travel between classrooms",
        "to take a final examination",
        "to complete registration"
    ],
    "the support team": [
        "the sales team",
        "the finance team",
        "the design supplier"
    ],
    "outside the centre": [
        "beside the main square",
        "near the late-night cafés",
        "above the harbour restaurant"
    ],
    "a rotating schedule": [
        "cancelling all beginner sessions",
        "a permanently earlier start",
        "two simultaneous performances"
    ],
    "amplified music": [
        "printed invitations",
        "refreshments",
        "non-resident guests"
    ],
    "an available place": [
        "a tutor's recommendation",
        "a new membership card",
        "proof of a higher language level"
    ],
    "a new quotation": [
        "a signed attendance record",
        "an equipment loan form",
        "a travel receipt"
    ],
    "one guided tour": [
        "two guided tours",
        "every evening event",
        "an unlimited number of tours"
    ],
    "prior approval": [
        "a receipt after the event",
        "a larger room booking",
        "a new membership card"
    ],
    "their time at home": [
        "their use of different heating systems",
        "the outside temperature on the same evening",
        "their choice of rooms"
    ],
    "the weekly classroom lessons": [
        "the optional workshops",
        "the whole programme",
        "the final examination only"
    ],
    "the internal handover": [
        "the original production process",
        "the international transport stage",
        "the client's payment"
    ],
    "the season": [
        "the visitor's age",
        "the ticket category",
        "the size of the tour group"
    ],
    "attendance at one rehearsal": [
        "registration for the whole series",
        "completion of a full course",
        "weekly attendance over a year"
    ],
    "quiet time": [
        "more storage space",
        "lower heating costs",
        "separate cooking facilities"
    ],
    "access to explanations": [
        "shorter assessments",
        "lower course fees",
        "fewer learning topics"
    ],
    "customers": [
        "shareholders",
        "outside suppliers",
        "government inspectors"
    ],
    "wasting time": [
        "avoiding all reservations",
        "choosing identical attractions",
        "spending more on accommodation"
    ],
    "examine available volunteers": [
        "approve a larger existing group",
        "announce all the extra places",
        "cancel the current session"
    ],
    "someone on night shifts": [
        "someone who works only mornings",
        "someone who has already supported the rota",
        "someone visiting for one afternoon"
    ],
    "the available sources": [
        "the learners' travel times",
        "the final slide colours",
        "the number of classroom chairs"
    ],
    "the client contact": [
        "the building manager",
        "the training tutor",
        "the external designer"
    ],
    "cost and travel time": [
        "food and accommodation",
        "weather and clothing",
        "ticket prices and opening dates"
    ],
    "two possible dates": [
        "three confirmed dates",
        "every day next month",
        "the previous year's dates"
    ],
    "food that should be used first": [
        "food reserved for visitors",
        "unopened cleaning products",
        "items belonging to one person"
    ],
    "questions": [
        "final grades",
        "attendance certificates",
        "finished scripts"
    ],
    "two recent requests": [
        "every request from last year",
        "a completed annual report",
        "a list of future clients"
    ],
    "the weather": [
        "the hotel's decoration",
        "the price of souvenirs",
        "the length of the train"
    ],
    "what each person found difficult at first": [
        "which member won a competition",
        "what equipment the organiser owns",
        "which visitors already plan to join"
    ],
    "the building contact": [
        "the last machine user",
        "a neighbouring flat",
        "the equipment borrower"
    ],
    "the public folder": [
        "the private review folder",
        "the tutor's draft folder",
        "the local backup folder"
    ],
    "conflicting comments": [
        "all earlier drafts",
        "customer contact details",
        "the final delivery invoice"
    ],
    "call the listed contact": [
        "try the other key boxes",
        "wait for another guest's code",
        "leave the box open"
    ],
    "any damage": [
        "the audience size",
        "the next event's theme",
        "the borrower's favourite song"
    ],
    "who I trusted": [
        "where the novel was set",
        "how long the chapters were",
        "which year the book was published"
    ],
    "an old street photograph": [
        "a historical map of another city",
        "an interview with a photographer",
        "a painted portrait"
    ],
    "wider conditions": [
        "the worker's daily routine",
        "the worker's individual voice",
        "a single working day"
    ],
    "the residents' voices": [
        "the guide's uniform",
        "the harbour's lighting",
        "the length of the route"
    ],
    "the difficulty of communication": [
        "the certainty of a final agreement",
        "the success of every character",
        "the simplicity of the conflict"
    ],
    "whether help would be useful": [
        "whether every visitor must clear the table",
        "which family has better manners",
        "why one custom is always correct"
    ],
    "nationality": [
        "familiarity between learners",
        "the tutor's discussion style",
        "the kind of classroom task"
    ],
    "how each person prefers to receive feedback": [
        "which country each person represents",
        "how quickly everyone should accept criticism",
        "which age group deserves direct comments"
    ],
    "the setting": [
        "the visitor's own usual practice only",
        "the seller's nationality alone",
        "the lowest advertised price"
    ],
    "a way to inform the group": [
        "a rule excluding all late members",
        "a fixed judgment about each culture",
        "a decision to stop meeting"
    ],
    "earlier arrivals": [
        "later arrivals",
        "residents regardless of arrival time",
        "people already on another list"
    ],
    "classmates": [
        "external examiners",
        "course administrators",
        "future employers"
    ],
    "a trial model": [
        "a finished product",
        "an approved final specification",
        "a routine replacement item"
    ],
    "a confirmation message": [
        "a travel advertisement",
        "a request sent by the traveller",
        "an old booking receipt"
    ],
    "a booked place": [
        "a new membership rule",
        "a second equipment set",
        "an extra payment deadline"
    ],
    "shared household purchases": [
        "all personal purchases",
        "every visitor's spending",
        "only holiday expenses"
    ],
    "at the start of each term": [
        "only when the course closes",
        "every two years",
        "after the guide is printed once"
    ],
    "two-week": [
        "six-month",
        "one-day",
        "four-week"
    ],
    "a digital draft": [
        "a final printed edition",
        "a completed advertising campaign",
        "an approved permanent route"
    ],
    "two volunteer leaders": [
        "one visiting performer",
        "three equipment suppliers",
        "every current member"
    ],
    "comments": [
        "immediate payment",
        "automatic agreement",
        "a report of completed cleaning"
    ],
    "near the beginning": [
        "only in the final sentence",
        "after every detail has been removed",
        "in a separate unshared file"
    ],
    "when we will contact the customer again": [
        "why the customer should wait indefinitely",
        "how many other clients complained",
        "which colleague made the mistake"
    ],
    "the café's name": [
        "the menu prices",
        "the owner's home address",
        "the traveller's seat number"
    ],
    "the starting time": [
        "the decorative image",
        "the photographer's name",
        "the background pattern"
    ],
    "the oven fails": [
        "the guests arrive on time",
        "the cold dishes are ready",
        "a relative brings dessert"
    ],
    "the printed outline": [
        "a live remote recording",
        "a borrowed sound system",
        "the visiting group's notes"
    ],
    "the trained colleague": [
        "an unbriefed visitor",
        "the newest customer",
        "an external courier"
    ],
    "the rail operator": [
        "the hotel cleaner",
        "the restaurant owner",
        "the local museum guide"
    ],
    "the event coordinator": [
        "any audience member",
        "the equipment supplier alone",
        "a visiting performer"
    ],
    "personal choices": [
        "shared essentials",
        "the monthly review",
        "the household's common supplies"
    ],
    "a named editor": [
        "every new learner independently",
        "an external exam board",
        "the building's visitors"
    ],
    "telephone support": [
        "printed advertising",
        "home visits",
        "a permanent online-only service"
    ],
    "guided tours": [
        "train services",
        "hotel bookings",
        "private transport"
    ],
    "a separate slot": [
        "the current members' rehearsal slot",
        "every existing break",
        "the final performance interval"
    ],
    "everyone's shifts": [
        "the price of kitchen equipment",
        "the previous year's visitors",
        "the building's storage capacity"
    ],
    "classroom use": [
        "unrestricted public publication",
        "commercial distribution",
        "use in any future project"
    ],
    "the help process": [
        "the completed main features",
        "the agreed logo",
        "the sales team's holiday dates"
    ],
    "accessible accommodation": [
        "every restaurant reservation",
        "all daily sightseeing stops",
        "a fixed shopping route"
    ]
}

if __name__ == '__main__':
    course=build()
    validate(course)
    output=ROOT/'legacy/android/app/src/main/assets/course/english_a1_b2.json'
    output.write_text(json.dumps(course,ensure_ascii=False,indent=2)+'\n')
    print(f"{len(course['units'])} unidades; {len(course['units'])*25} atividades; {len(course['units'])} tarefas abertas")
