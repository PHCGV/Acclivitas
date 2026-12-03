#!/usr/bin/env python3
"""Build the authored Spanish course. Brackets mark an intentional gap target.

Situations and language samples are original Acclivitas material, not copied
from CEFR/PCIC. The source links identify the editorial alignment proposal.
"""
from __future__ import annotations

import json
import re
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
UNITS = []
SOURCES = [
    {"id": "CEFR-2020", "title": "Council of Europe — CEFR Companion volume", "version": "April 2020; ISBN 978-92-871-8621-8", "url": "https://rm.coe.int/common-european-framework-of-reference-for-languages-learning-teaching/16809ea0d4", "accessedAt": "2026-11-05"},
    {"id": "PCIC-2006", "title": "Instituto Cervantes — Plan curricular. Niveles de referencia para el español", "version": "2006; edição digital CVC", "url": "https://cervantes.org/es/sobre-nosotros/publicaciones/plan-curricular-instituto-cervantes-niveles-referencia-espanol", "digitalUrl": "https://cvc.cervantes.es/Ensenanza/biblioteca_ele/plan_curricular/indice.htm", "accessedAt": "2026-11-05"},
]
CONTEXTS = ["Conversa e convivência", "Estudo e cultura", "Trabalho e colaboração", "Viagem e serviços", "Organização de uma atividade"]
LOCALES = ["es-MX", "es-ES", "es-AR", "es-CO", "es-ES"]
SCALE = {
    "conversation": "3.3.1.1; Conversation; pp. 73–74",
    "information": "3.3.1.1; Information exchange; pp. 78–79",
    "services": "3.3.1.1; Obtaining goods and services; pp. 77–78",
    "description": "3.2.1.1; Sustained monologue: describing experience; pp. 62–63",
    "opinion": "3.3.1.1; Informal discussion (with friends); pp. 74–75",
    "argument": "3.2.1.1; Sustained monologue: putting a case; pp. 64–65",
    "reading": "3.1.1.3; Reading for information and argument; pp. 56–57",
    "message": "3.3.1.2; Correspondence; pp. 82–83",
    "writing": "3.2.1.2; Overall written production; p. 66",
    "clarification": "3.3.2; Asking for clarification; p. 89",
    "mediation": "3.4.1.1; Relaying specific information; pp. 93–95",
    "cooperation": "3.3.1.1; Goal-oriented co-operation; pp. 76–77",
}


def add(level, title, objective, scale, pcic, rule, intent, background, rows, application):
    """Each situation: target sentence || information question || answer.

    Five situations have different details. The fifth is reserved for the
    checkpoint and never enters practice/review candidates before that stage.
    """
    cases = []
    for line in rows.strip().splitlines():
        parts = [part.strip() for part in line.split("||")]
        assert len(parts) == 3, (title, line)
        marked, question, answer = parts
        assert len(re.findall(r"\[([^\[\]]+)\]", marked)) == 1, (title, marked)
        cases.append((marked, question, answer))
    assert len(cases) == 5, title
    assert len({case[2].casefold() for case in cases}) == 5, (title, "detail answers must be distinct")
    UNITS.append(dict(level=level, title=title, objective=objective, scale=scale, pcic=pcic,
                      rule=rule, intent=intent, background=background, cases=cases, application=application))


add("A1", "Iniciar um contato e me apresentar", "Cumprimentar, dizer meu nome e reconhecer quem se apresenta.",
    "conversation", "5. Funciones; 5. Relacionarse socialmente; apresentação e saudações",
    "Me llamo apresenta o nome. Soy informa identidade ou origem. Encantado/encantada concorda com quem fala. Na Argentina, vos pode substituir tú; conhecer a variante não exige adotá-la em toda resposta.",
    "A pessoa se apresenta e inicia o contato.", "",
    """
Hola, me [llamo] Lucía. Soy de México. || Qual é o nome de quem fala? || Lucía
Buenos días. [Soy] Pablo, el nuevo alumno. || Quem é o novo aluno? || Pablo
Hola, [vos] sos Elena, ¿verdad? Yo soy Andrés. || Quem se apresenta depois da pergunta? || Andrés
Buenas tardes. Mi nombre [es] Camila. || Qual nome foi informado? || Camila
Hola, [soy] Rafael. Es un placer conoceros. || Quem está se apresentando? || Rafael
""", "Apresente-se em espanhol a uma pessoa que vai participar de uma atividade com você. Cumprimente, informe seu nome e despeça-se.")


def unit(level, title, scale, pcic, rule, intents, background, rows, application):
    add(level, title, title + {"A1": " com frases curtas, vocabulário familiar e apoio explícito.", "A2": " em trocas cotidianas simples e situações previsíveis.", "B1": " conectando informações sobre situações familiares e explicando relações relevantes.", "B2": " distinguindo posições, condições e nuances, com organização clara para o destinatário."}[level],
        scale, "5. Funciones; " + pcic, rule, intents, background, rows, application)


unit("A1", "Perguntar e informar dados pessoais", "information", "1. Dar y pedir información; identificação e informação pessoal",
     "Soy de indica origem; vivo en informa residência. Edad se expressa com tener: tengo veinte años. Preservar nome, cidade e número ao responder.",
     "Informar um dado pessoal. ~~ Fazer uma previsão do tempo. ~~ Cancelar uma compra. ~~ Pedir uma refeição.", "", """
Vivo [en] Puebla, cerca del centro. || Em qual cidade a pessoa mora? || Puebla
Mi compañera [es] de Sevilla. || Qual é a cidade de origem da colega? || Sevilla
Mi teléfono [tiene] el código de Córdoba. || A qual cidade corresponde o código citado? || Córdoba
Soy [de] Cartagena y estoy aquí de visita. || De onde é a pessoa? || Cartagena
Nuestro grupo [vive] en Zaragoza. || Em qual cidade o grupo mora? || Zaragoza
""", "Escreva uma apresentação breve com nome e cidade. Pode usar dados fictícios. Informe onde mora ou de onde é.")

unit("A1", "Compreender números e quantidades", "services", "1. Dar y pedir información; números e quantidades",
     "Números expressam quantidade. Hay indica existência e não muda para o plural. Neste exercício, escreva números por extenso em espanhol quando solicitado.",
     "Informar uma quantidade. ~~ Descrever uma lembrança de infância. ~~ Apresentar uma opinião sobre um filme. ~~ Pedir desculpas.", "", """
En casa [hay] tres sillas libres. || Quantas cadeiras estão livres? || tres
Para la clase [necesitamos] cinco cuadernos. || Quantos cadernos são necessários? || cinco
En la oficina [tenemos] ocho mesas. || Quantas mesas há no escritório? || ocho
Quiero [dos] billetes; viajamos dos personas. || Quantas passagens a pessoa quer? || dos
Para el taller [hacen] falta cuatro pinceles. || Quantos pincéis faltam? || cuatro
""", "Faça um pedido de materiais para uma atividade. Informe o item e a quantidade usando números em espanhol.")

unit("A1", "Informar dias e horários", "information", "1. Dar y pedir información; expressão do tempo",
     "A las acompanha um horário: a las nueve. El lunes indica um dia. Por la mañana indica parte do dia. Números e datas não são intercambiáveis.",
     "Informar quando acontece uma atividade. ~~ Informar um endereço. ~~ Descrever a cor de um objeto. ~~ Manifestar uma preferência alimentar.", "", """
La cena [es] el lunes. || Em qual dia acontece o jantar? || lunes
La clase empieza [el] martes. || Em qual dia começa a aula? || martes
La reunión es [el] miércoles. || Qual é o dia da reunião? || miércoles
El tren sale [el] jueves por la mañana. || Em qual dia sai o trem? || jueves
Nos vemos [el] viernes a las seis. || Qual é o dia do encontro? || viernes
""", "Deixe um recado curto com o dia e o horário de um encontro. Use el para o dia e a las para a hora.")

unit("A1", "Identificar pessoas e objetos", "information", "1.1. Identificar",
     "Este/esta e ese/esa concordam com o nome. O adjetivo geralmente vem depois do substantivo. Útil não significa inútil: observe o sentido completo.",
     "Identificar um objeto por uma característica. ~~ Fazer um convite. ~~ Pedir confirmação de um plano. ~~ Descrever um acontecimento passado.", "", """
Esta [es] mi mochila roja. || Qual é a cor da mochila? || roja
Ese cuaderno [es] azul. || Qual é a cor do caderno? || azul
La carpeta de Julia [es] verde. || Qual é a cor da pasta de Julia? || verde
Mi maleta [es] negra. || Qual é a cor da mala? || negra
El cartel [es] amarillo. || Qual é a cor do cartaz? || amarillo
""", "Descreva um objeto que outra pessoa precisa identificar. Informe o nome do objeto e duas características simples.")

unit("A1", "Descrever pessoas e lugares familiares", "description", "1. Dar y pedir información; descrição",
     "Ser apresenta uma característica; estar localiza ou descreve um estado. Neste conjunto, a profissão aparece sem artigo após ser: es profesora.",
     "Apresentar uma pessoa e sua ocupação. ~~ Pedir um desconto. ~~ Dar uma instrução de deslocamento. ~~ Recusar um convite.", "", """
Mi hermana [es] médica y vive aquí. || Qual é a profissão da irmã? || médica
Nuestro vecino [es] profesor de historia. || Qual é a profissão do vizinho? || profesor
La nueva compañera [es] ingeniera. || Qual é a profissão da nova colega? || ingeniera
El guía [es] fotógrafo en su ciudad. || Qual é a outra profissão do guia? || fotógrafo
La coordinadora [es] bibliotecaria. || Qual é a profissão da coordenadora? || bibliotecaria
""", "Apresente uma pessoa real ou fictícia. Diga como se chama, onde vive e o que faz. Use frases simples.")

unit("A1", "Escrever sobre preferências pessoais", "writing", "3. Expresar gustos, deseos y sentimientos; gostos",
     "Com gustar, me gusta acompanha um nome singular ou infinitivo; me gustan acompanha nomes plurais. A atividade pratica expressão escrita simples, sem exigir argumentação.",
     "Expressar uma preferência pessoal. ~~ Fazer uma reclamação formal. ~~ Narrar uma viagem passada. ~~ Descrever uma obrigação.", "", """
Me [gusta] el chocolate después de comer. || De qual alimento a pessoa gosta? || chocolate
Me [gusta] la historia; es mi asignatura favorita. || Qual é a matéria favorita? || historia
Me [gusta] la música durante el descanso. || Do que a pessoa gosta durante o descanso? || música
Me [gusta] el cine y busco una sala cerca. || De qual atividade a pessoa gosta? || cine
Me [gusta] la fotografía y traigo mi cámara. || Qual é o interesse informado? || fotografía
""", "Escreva três frases sobre coisas de que você gosta. Escolha comida, lazer ou estudo. Uma preferência pode ser diferente da apresentada no modelo.")

unit("A1", "Localizar algo em um espaço", "information", "1. Dar y pedir información; localização",
     "Está/están localiza algo. Debajo de é debaixo de; encima de é em cima de. A preposição indica a relação espacial, não a propriedade do objeto.",
     "Localizar um objeto. ~~ Apresentar o preço de um serviço. ~~ Agradecer um convite. ~~ Contar uma experiência.", "", """
Las llaves están [sobre] la mesa de la entrada. || Sobre qual móvel estão as chaves? || mesa
El diccionario está [en] la estantería del aula. || Em qual móvel está o dicionário? || estantería
La impresora está [junto] al escritorio. || Junto de qual móvel está a impressora? || escritorio
El pasaporte está [dentro] de la mochila. || Dentro de qual objeto está o passaporte? || mochila
Los carteles están [debajo] del banco. || Debaixo de qual móvel estão os cartazes? || banco
""", "Explique onde está um objeto necessário a uma atividade. Use duas relações espaciais e vocabulário familiar.")

unit("A1", "Pedir um item de forma simples", "services", "4. Influir en el interlocutor; pedidos simples",
     "Por favor torna o pedido cordial. Quiero e necesito têm usos diferentes, mas ambos podem apresentar uma necessidade. Em espanhol, vaso é copo, não vaso de plantas.",
     "Pedir um item necessário. ~~ Informar um acontecimento já terminado. ~~ Discordar de uma avaliação. ~~ Prever uma possibilidade.", "", """
Quiero un vaso de agua, por [favor]. || Qual bebida foi pedida? || agua
Necesito un lápiz, por [favor]. || Qual material foi pedido? || lápiz
Necesito una carpeta, por [favor]. || Qual objeto foi pedido? || carpeta
Quiero un café, por [favor]. || Qual bebida a pessoa quer? || café
Necesitamos una cuerda, por [favor]. || Qual material o grupo precisa? || cuerda
""", "Faça um pedido curto de um item e informe a quantidade. Use uma expressão de cortesia.")

unit("A1", "Compreender uma mensagem breve", "message", "1. Dar y pedir información; mensagens práticas",
     "Trae é uma instrução dirigida a tú; traigan se dirige a ustedes; traed se dirige a vosotros. Os usos regionais são apresentados em contextos separados.",
     "Dar uma orientação prática por mensagem. ~~ Fazer uma avaliação de qualidade. ~~ Expressar uma hipótese. ~~ Apresentar uma desculpa.", "", """
Ana, [trae] las llaves. Te espero en casa. || O que Ana precisa trazer? || las llaves
Compañeros, [traed] el diccionario para la actividad. || O que os colegas precisam trazer? || el diccionario
Equipo, [traigan] la carpeta de documentos. || O que a equipe precisa trazer? || la carpeta
Luis, [trae] el pasaporte para el viaje. || O que Luis precisa trazer? || el pasaporte
Para el taller, [traed] unas tijeras. || Qual material é solicitado para o encontro? || unas tijeras
""", "Escreva um recado curto pedindo a alguém que traga um objeto. Identifique a pessoa e o objeto; escolha tú, ustedes ou vosotros de modo coerente.")

unit("A1", "Seguir uma instrução curta", "information", "4. Influir en el interlocutor; instruções",
     "O imperativo pode orientar uma ação: abre, busca, mira. Direita e esquerda são derecha e izquierda. Só há uma ação principal em cada exemplo inicial.",
     "Orientar uma ação simples. ~~ Descrever uma profissão. ~~ Dar uma opinião sobre uma notícia. ~~ Relatar uma despedida.", "", """
[Abre] la ventana de la cocina. || O que deve ser aberto? || la ventana
[Busca] la página veinte del libro. || Qual página deve ser procurada? || veinte
[Mira] el calendario de la oficina. || O que deve ser consultado? || el calendario
[Gira] a la derecha después del puente. || Para qual direção é necessário virar? || derecha
[Pon] el cartel junto a la puerta. || Junto de quê deve ficar o cartaz? || la puerta
""", "Dê duas instruções simples para preparar uma mesa, encontrar uma página ou organizar um material. Mantenha a ordem clara.")

unit("A1", "Repassar horário e local", "mediation", "1. Dar y pedir información; transmitir dados previsíveis",
     "Ao repassar uma mensagem, preservar o horário e o local é mais importante que repetir toda a frase. Son las expressa a hora; a las informa o horário de um evento.",
     "Transmitir uma informação prática a outra pessoa. ~~ Avaliar as vantagens de uma proposta. ~~ Explicar uma relação de causa. ~~ Recusar uma autorização.", "", """
El mensaje dice: la comida es [a] las dos, en casa de Rosa. || Na casa de quem será a comida? || Rosa
El aviso dice: la clase es [a] las nueve, en la sala B. || Qual é a sala da aula? || B
La nota dice: la reunión es [a] las diez, con Paula. || Com quem será a reunião? || Paula
El billete dice: salida [a] las seis, por la puerta cinco. || Qual é o número da porta de saída? || cinco
El cartel dice: el taller es [a] las cuatro, en la sala C. || Qual é a sala do encontro? || C
""", "Leia um aviso curto e escreva para outra pessoa apenas o local e o horário necessários. Pode usar um encontro fictício.")

unit("A2", "Trocar informações sobre a rotina", "information", "1. Dar y pedir información; hábitos e rotinas",
     "O presente simples descreve hábitos. Siempre, normalmente e a veces indicam frequência. Uma resposta sobre horário precisa preservar a informação da situação.",
     "Descrever uma atividade habitual. ~~ Confirmar uma reserva futura. ~~ Expressar uma hipótese sobre o passado. ~~ Pedir desculpas por uma interrupção.", "", """
Normalmente [ceno] a las ocho con mi familia. || A que horas a pessoa costuma jantar? || a las ocho
Los lunes [estudiamos] a las seis en la biblioteca. || A que horas o grupo estuda na segunda? || a las seis
Cada mañana [reviso] el correo a las nueve. || A que horas a pessoa revisa o correio? || a las nueve
Siempre [salgo] del hotel a las siete para caminar. || A que horas a pessoa sai do hotel? || a las siete
Los sábados [abrimos] el taller a las diez. || A que horas o local abre no sábado? || a las diez
""", "Descreva uma rotina sua ou fictícia. Informe duas atividades, sua frequência e um horário.")

unit("A2", "Relatar acontecimentos passados", "description", "1.7. Narrar",
     "O pretérito indefinido apresenta ações concluídas: fui, compré, visitamos. A escolha entre perfeito composto e simples varia entre regiões; preserve o contexto e as referências temporais.",
     "Relatar um acontecimento concluído. ~~ Fazer uma promessa. ~~ Pedir autorização. ~~ Apresentar um dado pessoal permanente.", "", """
Ayer [visité] a mi abuela en Querétaro. || Em qual cidade ocorreu a visita? || Querétaro
El viernes [fuimos] a una exposición en Toledo. || Em qual cidade o grupo viu a exposição? || Toledo
La semana pasada [trabajé] en Rosario. || Em qual cidade a pessoa trabalhou? || Rosario
Durante el viaje [conocí] el centro de Medellín. || Qual cidade foi visitada? || Medellín
El mes pasado [organizamos] una charla en Burgos. || Onde o grupo organizou uma palestra? || Burgos
""", "Conte um acontecimento breve. Informe quando aconteceu, onde foi e duas ações concluídas.")

unit("A2", "Informar planos e intenções", "information", "1. Dar y pedir información; planos",
     "Ir a + infinitivo apresenta um plano: voy a estudiar. O infinitivo não recebe a marca de pessoa; a concordância está em voy, vas, vamos.",
     "Comunicar um plano futuro. ~~ Narrar um acidente passado. ~~ Fazer uma crítica formal. ~~ Pedir esclarecimento sobre um preço.", "", """
El domingo [voy] a preparar sopa para mis amigos. || O que a pessoa vai preparar? || sopa
Esta tarde [vamos] a leer un poema en clase. || O que o grupo vai ler? || un poema
Mañana [voy] a enviar el informe al equipo. || O que a pessoa vai enviar? || el informe
Durante el viaje [vamos] a visitar el museo. || Qual lugar o grupo vai visitar? || el museo
El sábado [vamos] a montar una exposición de fotografías. || Que tipo de exposição o grupo vai montar? || fotografías
""", "Informe um plano para a próxima semana. Diga a atividade, quando pretende realizá-la e um detalhe de organização.")

unit("A2", "Fazer e responder a convites", "conversation", "5. Relacionarse socialmente; convites",
     "¿Te gustaría...? e ¿Quieres...? podem introduzir convites. Para recusar cordialmente, é possível agradecer e dar uma razão breve.",
     "Convidar alguém para uma atividade. ~~ Indicar um defeito em um serviço. ~~ Comunicar uma obrigação. ~~ Fazer uma comparação de preços.", "", """
¿[Quieres] venir a cenar el martes? || Para qual dia foi feito o convite? || el martes
¿Os [gustaría] visitar la biblioteca el miércoles? || Em qual dia seria a visita? || el miércoles
¿[Querés] tomar un café el jueves después del trabajo? || Para qual dia é o café? || el jueves
¿Te [gustaría] caminar por el centro el viernes? || Em qual dia seria o passeio? || el viernes
¿[Queréis] participar en el taller el sábado? || Qual é o dia do encontro? || el sábado
""", "Convide alguém para uma atividade e escreva uma possível resposta. Inclua uma aceitação ou recusa cordial e um detalhe prático.")

unit("A2", "Comparar opções familiares", "opinion", "2. Expresar opiniones, actitudes y conocimientos; valoración",
     "Más... que e menos... que comparam características. Mejor e peor são formas comparativas próprias. A alternativa escolhida deve seguir a informação expressa.",
     "Comparar opções para escolher uma delas. ~~ Agradecer uma ajuda. ~~ Pedir desculpas por um atraso. ~~ Anunciar o encerramento de uma reunião.", "", """
Prefiero la bicicleta porque es [más] barata que el autobús. || Qual opção a pessoa prefere? || la bicicleta
Elijo el libro digital porque pesa [menos] que el de papel. || Qual formato de livro a pessoa escolhe? || el digital
La reunión por video es [más] práctica que viajar hoy. || Qual formato de reunião é considerado mais prático? || por video
El tren es [más] rápido que el autobús en esta ruta. || Qual transporte é mais rápido nessa rota? || el tren
La sala pequeña es [mejor] para nuestro grupo de cinco. || Qual sala é melhor para esse grupo? || la pequeña
""", "Compare duas opções conhecidas, como dois transportes ou duas atividades. Escolha uma e dê uma razão simples.")

unit("A2", "Confirmar uma compra ou serviço", "services", "1. Dar y pedir información; transações cotidianas",
     "Quisiera e me gustaría são formas cordiais de pedido. A confirmação deve manter quantidade, data ou item solicitado. Billete e boleto variam regionalmente.",
     "Solicitar um serviço e confirmar seus detalhes. ~~ Descrever um hábito antigo. ~~ Discordar de uma interpretação. ~~ Pedir a palavra em um debate.", "", """
Quisiera reservar una mesa para [tres] personas; somos tres. || Para quantas pessoas é a reserva? || tres
Quisiera [dos] entradas para la lectura; vamos dos personas. || Quantas entradas são solicitadas? || dos
Necesitamos [cuatro] copias del documento; somos cuatro. || Quantas cópias o grupo precisa? || cuatro
Me gustaría una habitación para [una] persona; viajo solo. || Para quantas pessoas é o quarto? || una
Necesitamos [cinco] sillas para los cinco participantes. || Quantas cadeiras são necessárias? || cinco
""", "Solicite um serviço e confirme dois detalhes: quantidade, data, horário ou item. Use uma forma de cortesia.")

unit("A2", "Indicar um problema concreto", "services", "4. Influir en el interlocutor; pedir ajuda diante de um problema",
     "No funciona indica uma falha. Está roto/rota descreve algo quebrado. Indicar o problema não exige negociar indenização ou sustentar uma reclamação complexa.",
     "Informar um problema para obter ajuda. ~~ Manifestar entusiasmo por um convite. ~~ Narrar uma conquista. ~~ Dar uma opinião sobre uma obra cultural.", "", """
La lámpara no [funciona]; no hay luz en la sala. || Qual objeto apresenta falha? || la lámpara
El ordenador no [funciona]; no puedo abrir el texto. || Qual equipamento apresenta falha? || el ordenador
La impresora no [funciona]; el papel no sale. || Qual equipamento precisa de ajuda? || la impresora
La ducha no [funciona]; no sale agua. || O que não funciona na hospedagem? || la ducha
El proyector no [funciona]; no vemos la imagen. || Qual equipamento não mostra a imagem? || el proyector
""", "Escreva uma mensagem curta informando um problema em um objeto ou serviço e peça ajuda. Não precisa propor uma solução técnica.")

unit("A2", "Pedir esclarecimento e repetição", "clarification", "1. Dar y pedir información; pedir confirmação",
     "¿Puedes repetir...? pede repetição; ¿Qué significa...? pede significado. Evite responder a uma pergunta diferente da que foi feita.",
     "Pedir repetição para conferir um dado. ~~ Criticar o comportamento de alguém. ~~ Oferecer um presente. ~~ Relatar um acontecimento passado.", "", """
¿Puedes [repetir] la dirección? ¿Es calle Roble? || Qual rua a pessoa deseja confirmar? || Roble
¿Podéis [repetir] la página? ¿Es la treinta? || Qual página está sendo confirmada? || treinta
¿Podés [repetir] el nombre? ¿Es Martina? || Qual nome a pessoa deseja confirmar? || Martina
¿Puede [repetir] el número de la puerta? ¿Es la doce? || Qual é o número que a pessoa quer confirmar? || doce
¿Podéis [repetir] la fecha? ¿Es el quince de mayo? || Qual mês aparece na confirmação? || mayo
""", "Imagine que não entendeu um dado. Peça repetição e formule uma pergunta para confirmar o que ouviu.")

unit("A2", "Compreender informações para decidir", "reading", "1. Dar y pedir información; informação factual",
     "Uma decisão pode depender de um dado explícito, como dia ou horário. Ler o texto inteiro evita confundir a data de inscrição com a data do evento.",
     "Informar uma condição prática de participação. ~~ Dar conselhos de saúde. ~~ Relatar uma lembrança infantil. ~~ Pedir uma opinião pessoal.", "", """
La comida empieza a las dos, [pero] hay que llegar el lunes para preparar la mesa. || Qual dia é citado para a preparação? || lunes
El club de lectura abre el martes, [pero] la inscripción es el miércoles. || Em qual dia ocorre a inscrição? || miércoles
La reunión es a las diez, [pero] el documento llega el jueves. || Em qual dia o documento chega? || jueves
El paseo sale el sábado, [pero] los boletos se recogen el viernes. || Em qual dia os bilhetes devem ser retirados? || viernes
El taller empieza el domingo, [pero] se monta la sala el sábado. || Em qual dia a sala será montada? || sábado
""", "Compare dois avisos breves e escolha uma atividade compatível com sua disponibilidade. Escreva qual escolheu e o dado que orientou a decisão.")

unit("A2", "Escrever um recado com propósito", "message", "5. Relacionarse socialmente; mensagens e contato",
     "Um recado claro informa o que mudou e o que o destinatário precisa saber. Lo siento pode acompanhar uma mudança ou atraso, mas não substitui a informação prática.",
     "Comunicar uma mudança em um compromisso. ~~ Pedir a descrição de uma pessoa. ~~ Expressar dúvida sobre uma notícia. ~~ Apresentar um produto à venda.", "", """
Lo siento, no puedo ir el lunes; [podemos] cenar el martes. || Para qual dia se propõe mudar o jantar? || martes
La biblioteca cierra hoy; [podemos] estudiar el miércoles. || Qual é o novo dia sugerido para estudar? || miércoles
Tengo otra tarea mañana; [podemos] reunirnos el jueves. || Qual é o novo dia sugerido para a reunião? || jueves
El viaje cambia de fecha; [podemos] salir el viernes. || Para qual dia se propõe a saída? || viernes
Faltan materiales; [podemos] hacer el taller el sábado. || Qual é o novo dia proposto para o encontro? || sábado
""", "Escreva um recado para alterar um compromisso. Informe o compromisso, a mudança e uma alternativa simples.")

unit("A2", "Selecionar e repassar uma informação", "mediation", "1. Dar y pedir información; transmissão de dados",
     "Ao mediar um aviso, selecione a informação útil ao destinatário. Não acrescente dados que não aparecem na fonte. Según el aviso identifica a origem do dado.",
     "Repassar uma informação de um aviso. ~~ Fazer uma avaliação negativa de uma pessoa. ~~ Expressar uma preferência alimentar. ~~ Formular uma promessa.", "", """
Según el aviso, la cena [será] en el patio, no en la cocina. || Em qual lugar será a cena? || el patio
Según la nota, la clase [será] en el laboratorio, no en la biblioteca. || Em qual lugar ocorrerá a aula? || el laboratorio
Según el correo, la reunión [será] en recepción, no en la oficina. || Onde será a reunião? || recepción
Según el billete, la salida [será] en la terminal, no en el hotel. || Onde será a saída? || la terminal
Según el cartel, el taller [será] en el jardín, no en la sala. || Onde será o encontro? || el jardín
""", "Leia um aviso e envie a outra pessoa apenas as informações necessárias para participar. Identifique a fonte e preserve o local e a data.")

unit("A2", "Combinar informações e organizar uma ação", "cooperation", "4. Influir en el interlocutor; propostas e organização",
     "Primero, después e al final indicam ordem. Para organizar uma atividade, deixe claro o que precisa acontecer antes de outra ação.",
     "Organizar uma sequência de ações simples. ~~ Descrever uma característica permanente. ~~ Relatar um acontecimento concluído. ~~ Pedir desculpas por uma opinião.", "", """
[Primero] compramos pan y después preparamos la cena. || O que deve ser comprado antes da cena? || pan
[Primero] leemos el poema y después comentamos las palabras. || O que o grupo lê antes de comentar? || el poema
[Primero] revisamos el informe y después lo enviamos. || O que precisa ser revisado antes do envio? || el informe
[Primero] compramos los boletos y después vamos a la estación. || O que deve ser comprado antes de ir à estação? || los boletos
[Primero] colocamos las sillas y después abrimos la sala. || O que deve ser colocado antes de abrir a sala? || las sillas
""", "Organize uma atividade com outra pessoa. Escreva três ações em ordem e uma informação de horário ou lugar.")


unit("B1", "Narrar uma sequência de acontecimentos", "description", "1.7. Narrar",
     "Use primeiro um marco temporal e depois conectores como después e finalmente. O pretérito descreve os acontecimentos; a ordem do relato deve conservar a sequência dos fatos.",
     "Contar ações concluídas em sequência. ~~ Prometer uma mudança futura. ~~ Pedir uma autorização. ~~ Definir uma regra geral.",
     "La persona cuenta a alguien que no estuvo presente cómo se desarrolló una actividad. El relato distingue el comienzo y el resultado. No se trata de un horario habitual, sino de un episodio ya terminado. El oyente necesita reconstruir la secuencia sin confundir lo que ocurrió antes con lo que pasó después.", """
Primero buscamos los ingredientes; [después] preparamos las tortillas. || O que foi preparado depois da compra? || las tortillas
Primero leímos el relato; [después] visitamos el archivo del escritor. || Qual lugar foi visitado depois da leitura? || el archivo
Primero comprobamos los datos; [después] publicamos el informe. || O que foi publicado ao final? || el informe
Primero dejamos las maletas; [después] recorrimos el barrio. || O que foi percorrido depois de deixar as malas? || el barrio
Primero montamos las mesas; [después] abrimos la exposición. || O que foi aberto depois da montagem? || la exposición
""", "Conte a outra pessoa como aconteceu uma atividade. Apresente o contexto, três ações em ordem e o resultado.")

unit("B1", "Descrever o cenário de uma experiência", "description", "1.7. Narrar; descrição e circunstâncias",
     "O imperfeito descreve o cenário e ações em andamento; o indefinido apresenta um acontecimento que ocorre nesse cenário. Estaba lloviendo e empezó a llover não são equivalentes.",
     "Descrever as circunstâncias de um acontecimento. ~~ Fazer uma exigência imediata. ~~ Apresentar uma regra permanente. ~~ Marcar um encontro futuro.",
     "El relato combina una situación de fondo con un hecho que cambió el desarrollo de la actividad. Para entender lo sucedido, no basta con identificar un verbo en pasado: es necesario separar la circunstancia que ya existía y el acontecimiento nuevo. La persona que escucha puede pedir una aclaración si se pierde esa relación.", """
[Estábamos] cenando en la terraza cuando empezó a llover. || Onde as pessoas estavam jantando? || en la terraza
[Estábamos] leyendo en la biblioteca cuando se fue la luz. || Onde o grupo estava lendo? || en la biblioteca
[Estábamos] reunidos en el despacho cuando llegó el aviso. || Onde a equipe estava reunida? || en el despacho
[Estábamos] esperando en el andén cuando anunciaron el retraso. || Onde as pessoas aguardavam? || en el andén
[Estábamos] preparando el taller en el patio cuando llegaron los vecinos. || Onde o grupo preparava o encontro? || en el patio
""", "Relate um episódio breve. Descreva o cenário, diga o que estava acontecendo e apresente o fato que mudou a situação.")

unit("B1", "Explicar causas e consequências", "argument", "2. Expresar opiniones, actitudes y conocimientos; explicações",
     "Porque introduz causa; por eso introduz consequência. Inverter essa relação muda a explicação. Embora seja possível usar várias formas, nesta tarefa observe o conector indicado no contexto.",
     "Explicar por que uma decisão foi tomada. ~~ Fazer uma pergunta sobre identidade. ~~ Cumprimentar uma pessoa. ~~ Recusar-se a fornecer qualquer explicação.",
     "Se comunica una decisión que afecta a otras personas. Quien escribe considera importante explicar el motivo, ya que la decisión, por sí sola, podría parecer arbitraria. El destinatario necesita identificar qué circunstancia provocó el cambio y cuál fue su consecuencia práctica. La explicación no convierte una posibilidad en un hecho confirmado.", """
Cambiamos la cena al interior [porque] el patio está mojado. || O que está molhado e motivou a mudança? || el patio
La lectura será mañana [porque] la biblioteca está cerrada hoy. || Qual lugar está fechado hoje? || la biblioteca
Enviamos el archivo por otra vía [porque] el correo no funciona. || Qual serviço deixou de funcionar? || el correo
Viajaremos en tren [porque] la carretera está cortada. || O que está interditado? || la carretera
El taller empezará más tarde [porque] el material aún no ha llegado. || O que ainda não chegou? || el material
""", "Explique uma mudança de plano. Apresente o motivo e a consequência sem inverter a relação entre eles.")

unit("B1", "Relacionar experiências e situação atual", "description", "1.7. Narrar; experiências",
     "He visitado e visité podem distribuir-se de formas diferentes entre regiões. Identifique o marco temporal e a relação com o presente. Não existe uma regra de que toda ação de hoje exige o perfeito composto em todo o mundo hispânico.",
     "Relacionar uma experiência anterior a uma decisão atual. ~~ Dar uma ordem sem justificativa. ~~ Formular uma acusação. ~~ Pedir confirmação de um número.",
     "Durante la conversación se explica por qué una experiencia anterior resulta útil ahora. Los participantes no necesitan contar toda su biografía: seleccionan un episodio relacionado con la decisión actual. La forma verbal puede variar según la región, pero la relación temporal y el sentido de la experiencia deben mantenerse al transmitir el mensaje.", """
Ya he preparado ese plato; [por] eso puedo ayudar con la salsa. || Em qual parte da refeição a pessoa pode ajudar? || la salsa
He leído esa novela; [por] eso puedo presentar al autor. || Quem a pessoa pode apresentar? || al autor
Ya revisé ese programa; [por] eso puedo explicar la instalación. || Qual processo a pessoa pode explicar? || la instalación
Ya visité la ciudad; [por] eso puedo indicar la estación. || Qual lugar a pessoa pode indicar? || la estación
He organizado otros encuentros; [por] eso puedo coordinar la recepción. || Qual parte do evento a pessoa pode coordenar? || la recepción
""", "Conte uma experiência que possa ajudar em uma tarefa atual. Explique o que você fez e por que isso é útil agora.")

unit("B1", "Apresentar planos e suas razões", "description", "1. Dar y pedir información; planos e intenções",
     "Para + infinitivo apresenta uma finalidade: estudiar para aprender. Não confunda finalidade com causa. Voy a e pensamos combinam planos com recursos de tempo e disponibilidade.",
     "Explicar a finalidade de um plano. ~~ Relatar um plano que já foi cancelado. ~~ Expressar uma certeza sobre o passado. ~~ Pedir uma desculpa.",
     "Un grupo prepara una actividad con tiempo limitado. Al presentar el plan, cada persona explica qué quiere conseguir y qué recurso necesita. La finalidad permite evaluar si una propuesta resulta adecuada. Los demás pueden sugerir otra forma de alcanzar el mismo objetivo sin cambiar la información que ya se ha confirmado.", """
Voy a comprar verduras [para] preparar una sopa. || Qual prato a pessoa pretende preparar? || una sopa
Vamos a reservar la sala [para] ensayar la presentación. || O que o grupo pretende ensaiar? || la presentación
Pensamos reunir los datos [para] terminar el presupuesto. || O que a equipe quer terminar? || el presupuesto
Voy a consultar el mapa [para] encontrar el alojamiento. || O que a pessoa quer encontrar? || el alojamiento
Vamos a preparar carteles [para] anunciar el taller. || O que o grupo pretende anunciar? || el taller
""", "Apresente um plano e explique sua finalidade. Informe o que fará, de que precisa e o que pretende alcançar.")

unit("B1", "Explicar sentimentos e reações", "description", "3. Expresar gustos, deseos y sentimientos",
     "Me alegró e me preocupó relacionam uma reação ao fato que a provocou. A emoção não deve ser inferida só por uma palavra isolada: observe a explicação e o acontecimento.",
     "Comunicar uma reação emocional e seu motivo. ~~ Exigir uma compensação. ~~ Dar uma instrução técnica. ~~ Descrever uma característica de fabricação.",
     "Una persona comparte cómo vivió una noticia o una experiencia. Su reacción ayuda al interlocutor a comprender la importancia personal del acontecimiento. El relato no solicita necesariamente una solución. Escuchar con atención permite distinguir alegría, alivio o preocupación y responder sin atribuir a la persona sentimientos que no ha expresado.", """
Me [alegró] recibir la visita de mi hermana. || A visita de quem provocou alegria? || mi hermana
Me [alegró] saber que publicaron el poema de Clara. || O texto de quem foi publicado? || Clara
Me [alegró] que aprobaran la propuesta de Lucía. || De quem era a proposta aprovada? || Lucía
Me [alegró] encontrar a mi amigo Daniel durante el viaje. || Qual amigo foi encontrado? || Daniel
Me [alegró] ver a los vecinos participar en el taller. || Quem participou do encontro? || los vecinos
""", "Conte uma reação sua a uma notícia ou acontecimento. Nomeie o sentimento e explique a razão com detalhes suficientes para outra pessoa compreender.")

unit("B1", "Lidar com uma mudança durante uma viagem", "services", "4. Influir en el interlocutor; pedir soluções",
     "Diante de uma mudança, explique o problema e peça uma alternativa concreta. ¿Sería posible...? permite formular um pedido cordial sem pressupor que já foi aceito.",
     "Pedir uma alternativa diante de um imprevisto. ~~ Confirmar que tudo aconteceu como previsto. ~~ Recusar qualquer ajuda oferecida. ~~ Dar uma opinião sobre uma obra literária.",
     "El servicio previsto no está disponible y la persona necesita reorganizar una actividad. En lugar de repetir solamente que existe un problema, comunica qué necesita conservar: una fecha, un destino o un recurso. La respuesta adecuada debe proponer una alternativa compatible con esa necesidad, sin inventar una confirmación que todavía no se ha recibido.", """
El reparto no llegó. ¿[Sería] posible recoger la compra en la tienda? || Onde a pessoa propõe retirar a compra? || en la tienda
La sala está ocupada. ¿[Sería] posible reunirnos en la biblioteca? || Onde a pessoa propõe reunir o grupo? || en la biblioteca
La oficina está cerrada. ¿[Sería] posible entregar el sobre en recepción? || Onde se propõe entregar o envelope? || en recepción
Han cancelado el autobús. ¿[Sería] posible viajar en el tren de las seis? || Qual alternativa de transporte é solicitada? || el tren
Falta una mesa. ¿[Sería] posible usar la del patio para el taller? || De onde viria a mesa alternativa? || del patio
""", "Explique um imprevisto em uma atividade ou viagem. Peça uma alternativa e informe o que precisa manter no novo plano.")

unit("B1", "Fazer uma reclamação compreensível", "services", "4. Influir en el interlocutor; reclamações e pedidos",
     "Uma reclamação útil distingue o que foi combinado, o que aconteceu e a solução solicitada. Aponte o problema sem atribuir intenção ou culpa não demonstrada.",
     "Reclamar de uma diferença entre o combinado e o recebido. ~~ Agradecer por um serviço concluído corretamente. ~~ Anunciar uma visita pessoal. ~~ Pedir o significado de uma palavra.",
     "El mensaje se dirige a alguien que puede corregir un servicio. La persona evita una descripción vaga y presenta un dato comprobable. No exige que el destinatario adivine cuál sería la solución. El tono puede ser firme y cordial a la vez: la claridad del pedido es más importante que acumular expresiones de enfado.", """
Pedí pan sin semillas, [pero] recibí pan con sésamo; quisiera cambiarlo. || Qual ingrediente veio apesar do pedido? || sésamo
Reservé un libro en español, [pero] me entregaron uno en italiano. || Em qual idioma veio o livro? || italiano
Solicité una copia en color, [pero] salió en blanco y negro. || Como saiu a cópia? || en blanco y negro
Reservé una habitación tranquila, [pero] da a una calle muy ruidosa. || O que produz o ruído mencionado? || una calle
Pedimos mesas plegables, [pero] trajeron mesas fijas. || Que tipo de mesa foi entregue? || mesas fijas
""", "Escreva uma reclamação sobre uma situação fictícia. Informe o combinado, o problema observado e a solução que gostaria de solicitar.")

unit("B1", "Pedir ajuda e propor uma solução", "cooperation", "4. Influir en el interlocutor; ajuda e propostas",
     "Podríamos apresenta uma possibilidade para o grupo. Não descreve uma obrigação nem uma decisão já confirmada. A solução precisa responder ao problema informado.",
     "Sugerir uma solução para um problema prático. ~~ Explicar uma regra de ortografia. ~~ Fazer uma acusação pessoal. ~~ Comunicar uma lembrança sem relação com o problema.",
     "Los participantes han identificado una dificultad y buscan una salida realizable. La propuesta se presenta para que los demás puedan evaluarla. Es importante comprobar si respeta los recursos y el tiempo disponibles. Una sugerencia todavía puede modificarse: formularla en condicional deja espacio para la respuesta de los interlocutores.", """
No cabemos en la cocina; [podríamos] comer en el patio. || Qual local é proposto para a refeição? || el patio
No oímos bien la lectura; [podríamos] usar un micrófono. || Qual recurso é sugerido? || un micrófono
Falta información del proyecto; [podríamos] consultar el archivo. || Qual fonte é sugerida para buscar informação? || el archivo
El camino está cerrado; [podríamos] tomar la ruta del río. || Qual rota alternativa é proposta? || la ruta del río
Las sillas no alcanzan; [podríamos] pedir bancos a la escuela. || O que o grupo sugere pedir à escola? || bancos
""", "Apresente um problema simples e sugira uma solução. Diga também qual recurso seria necessário e peça a opinião da outra pessoa.")

unit("B1", "Dar um conselho com justificativa", "opinion", "4. Influir en el interlocutor; aconselhar",
     "Te convendría e sería mejor podem introduzir conselhos. Indique a razão e respeite a autonomia do interlocutor. As situações são práticas, sem prescrever condutas médicas.",
     "Recomendar uma ação e explicar sua utilidade. ~~ Fazer uma ameaça. ~~ Confirmar um fato histórico. ~~ Comunicar uma proibição legal.",
     "La persona recibe una consulta sobre cómo organizar mejor una tarea. Su respuesta ofrece una recomendación, no una garantía de resultado. La explicación relaciona la sugerencia con una necesidad concreta del interlocutor. Para ayudar de verdad, el consejo debe conservar las restricciones mencionadas y evitar presentar una preferencia personal como una obligación.", """
Te [convendría] hacer una lista para no olvidar los ingredientes. || O que se recomenda fazer? || una lista
Te [convendría] tomar notas para recordar los argumentos del texto. || O que se recomenda registrar? || los argumentos
Te [convendría] guardar una copia para no perder el informe. || O que se recomenda guardar? || una copia
Te [convendría] consultar el horario antes de ir a la estación. || O que se recomenda consultar? || el horario
Te [convendría] comprobar los materiales antes de abrir el taller. || O que deve ser conferido? || los materiales
""", "Dê um conselho prático sobre estudo, organização ou deslocamento. Explique por que ele pode ajudar, sem apresentá-lo como obrigação.")

unit("B1", "Explicar obrigações e permissões", "information", "4. Influir en el interlocutor; permissão e obrigação",
     "Hay que expressa necessidade geral; tener que liga obrigação a alguém. Se puede indica permissão e no se puede indica proibição. A negação muda a regra.",
     "Informar uma obrigação prática. ~~ Fazer um convite facultativo. ~~ Narrar uma experiência pessoal. ~~ Expressar uma comparação estética.",
     "Una actividad tiene condiciones de participación que deben comunicarse con claridad. El mensaje distingue lo obligatorio de lo opcional. Quien recibe la información necesita saber qué debe llevar o hacer antes de comenzar. Cambiar una obligación por una sugerencia, o añadir una prohibición inexistente, alteraría el sentido del aviso.", """
Para cocinar en grupo [hay] que traer un delantal. || O que é obrigatório levar? || un delantal
Para usar el archivo [hay] que mostrar el carné. || O que precisa ser mostrado? || el carné
Para entrar en la oficina [hay] que presentar la identificación. || O que deve ser apresentado? || la identificación
Para recoger el billete [hay] que mostrar el pasaporte. || Qual documento deve ser mostrado? || el pasaporte
Para participar en el taller [hay] que llevar unas tijeras. || O que cada participante deve levar? || unas tijeras
""", "Escreva orientações para participar de uma atividade. Inclua uma obrigação, uma permissão e algo opcional, sem confundir essas categorias.")

unit("B1", "Aceitar uma proposta com uma condição", "cooperation", "2. Expresar opiniones, actitudes y conocimientos; acordo condicionado",
     "Si pode apresentar uma condição real. A aceitação depende dessa condição; não deve ser repassada como um acordo sem ressalvas.",
     "Aceitar uma proposta sob uma condição. ~~ Rejeitar a proposta em qualquer circunstância. ~~ Declarar que a atividade já terminou. ~~ Fazer uma avaliação sem relação com o plano.",
     "El grupo intenta cerrar un acuerdo, pero una persona necesita indicar una condición antes de comprometerse. El interlocutor debe identificar esa condición y comprobar si puede cumplirla. La respuesta no rechaza necesariamente la propuesta. Al resumir el acuerdo, es esencial conservar a la vez la aceptación y el requisito que la limita.", """
Puedo preparar la comida [si] alguien compra el arroz. || O que outra pessoa precisa comprar? || el arroz
Puedo presentar el libro [si] me enviáis el resumen. || O que a pessoa precisa receber? || el resumen
Puedo terminar el trabajo [si] me pasás el presupuesto. || Qual documento a pessoa precisa receber? || el presupuesto
Puedo reservar el viaje [si] confirmamos la fecha. || Qual informação precisa ser confirmada? || la fecha
Puedo coordinar la actividad [si] contamos con voluntarios. || Com quem o grupo precisa contar? || voluntarios
""", "Responda a uma proposta aceitando-a com uma condição razoável. Explique o que precisa acontecer e confirme o próximo passo.")


unit("B1", "Expressar uma opinião com razões", "argument", "2.2. Dar una opinión",
     "Creo que e en mi opinión identificam um ponto de vista. A razão apresentada deve apoiar a opinião; não basta acrescentar porque a uma informação sem relação.",
     "Defender uma opinião com uma razão. ~~ Confirmar um número de reserva. ~~ Pedir desculpas por interromper. ~~ Dar uma instrução de localização.",
     "En una conversación sobre una decisión compartida, cada participante puede tener una preferencia diferente. La persona presenta su punto de vista y una razón que los demás pueden considerar. No afirma que su opinión sea un hecho indiscutible. El intercambio permite comparar razones antes de decidir qué propuesta responde mejor a las necesidades del grupo.", """
Creo que cocinar juntos es útil [porque] compartimos las tareas. || O que as pessoas compartilham? || las tareas
Creo que leer en voz alta ayuda [porque] practicamos la pronunciación. || O que é praticado com a leitura em voz alta? || la pronunciación
Creo que reunirnos hoy conviene [porque] resolvemos las dudas. || O que pode ser resolvido na reunião? || las dudas
Creo que viajar en tren es cómodo [porque] evitamos los atascos. || O que a viagem de trem permite evitar? || los atascos
Creo que abrir un taller ayuda [porque] conocemos a los vecinos. || Quem o grupo pode conhecer no encontro? || los vecinos
""", "Dê sua opinião sobre uma atividade cotidiana. Apresente uma razão e reconheça que outras pessoas podem preferir uma alternativa.")

unit("B1", "Concordar e discordar com cortesia", "opinion", "2.9. Expresar acuerdo; 2.10. Expresar desacuerdo",
     "Entiendo tu idea, pero... pode reconhecer o argumento antes de apresentar uma ressalva. A pessoa pode concordar com uma parte e discordar de outra.",
     "Apresentar uma ressalva a uma proposta. ~~ Aceitar todos os detalhes sem qualquer restrição. ~~ Encerrar o assunto sem responder. ~~ Pedir uma apresentação pessoal.",
     "Los interlocutores están decidiendo cómo realizar una actividad. Una de las personas reconoce la intención de la propuesta, pero señala un problema concreto. Esa intervención no supone un rechazo personal a quien habló. Para responder adecuadamente, conviene identificar la objeción y comprobar si se puede modificar el plan sin perder su objetivo.", """
Entiendo tu idea, [pero] cocinar fuera será difícil por la lluvia. || Qual condição dificulta cozinhar fora? || la lluvia
Entiendo vuestra idea, [pero] leer todo el libro hoy llevará demasiado tiempo. || Qual recurso é insuficiente? || tiempo
Entiendo tu idea, [pero] imprimir tantas páginas aumentará el gasto de papel. || O consumo de qual material aumentaria? || papel
Entiendo su idea, [pero] ir en coche puede causar problemas de aparcamiento. || Qual dificuldade é apontada para o carro? || aparcamiento
Entiendo vuestra idea, [pero] el taller necesita más espacio. || O que está faltando para o encontro? || espacio
""", "Responda a uma proposta com uma discordância cordial. Reconheça uma vantagem e apresente uma ressalva concreta.")

unit("B1", "Justificar uma preferência por critérios", "argument", "3. Expresar gustos, deseos y sentimientos; preferências",
     "Prefiero... porque... permite justificar uma escolha. O critério deve estar explícito: custo, tempo, acessibilidade ou finalidade. A melhor opção depende desse critério.",
     "Escolher uma opção explicando o critério. ~~ Proibir todas as alternativas. ~~ Informar uma mudança de nome. ~~ Pedir a repetição de uma palavra.",
     "Hay varias alternativas posibles y ninguna es mejor en todos los aspectos. La persona explica qué criterio considera prioritario para esta situación. El destinatario necesita distinguir entre una preferencia general y una elección ligada a una necesidad concreta. Cambiar el criterio podría llevar a una decisión distinta sin que exista una contradicción.", """
Prefiero comer en casa [porque] cuesta menos. || Qual critério orienta a escolha? || el coste
Prefiero la edición con letra grande [porque] facilita la lectura. || Qual necessidade é priorizada? || la legibilidad
Prefiero la reunión breve [porque] tenemos poco tiempo. || Qual recurso é limitado? || el tiempo
Prefiero el hotel céntrico [porque] está cerca de la estación. || Qual critério é destacado para a hospedagem? || la ubicación
Prefiero la sala sin escaleras [porque] todo el grupo puede entrar. || Qual critério de participação é priorizado? || la accesibilidad
""", "Compare duas opções e escolha uma. Explique qual critério foi decisivo e em que situação a outra opção poderia ser útil.")

unit("B1", "Expressar uma possibilidade sem certeza", "opinion", "2.14. Expresar falta de certeza y evidencia",
     "Quizá, puede que e es posible que indicam graus de possibilidade. Uma hipótese não deve ser transmitida como confirmação. Preserve expressões de dúvida ao resumir.",
     "Apresentar uma explicação possível, ainda não confirmada. ~~ Confirmar uma causa com prova definitiva. ~~ Dar uma ordem imediata. ~~ Oferecer uma garantia de resultado.",
     "Falta una información y los participantes intentan explicar lo ocurrido. Una persona propone una posibilidad, pero reconoce que todavía no la ha comprobado. El siguiente paso razonable sería buscar confirmación. En este tipo de intercambio, la certeza forma parte del significado: eliminar una palabra de duda puede transformar una suposición en una afirmación que nadie ha autorizado.", """
Quizá Ana esté [ocupada] y por eso no responde al mensaje. || Qual estado é apresentado como possível para Ana? || ocupada
Quizá la biblioteca esté [cerrada] por una actividad interna. || Qual situação da biblioteca é apenas uma hipótese? || cerrada
Quizá el correo esté [saturado] y tarde en llegar. || Qual condição do correio é sugerida? || saturado
Quizá el tren esté [retrasado] por la lluvia. || Qual condição do trem ainda precisa ser confirmada? || retrasado
Quizá el grupo esté [reunido] en otra sala. || Qual situação do grupo é apenas possível? || reunido
""", "Apresente uma hipótese sobre um atraso ou ausência de informação. Indique que não há certeza e diga como poderia confirmar.")

unit("B1", "Identificar a informação principal de uma notícia", "reading", "1. Dar y pedir información; compreensão factual",
     "A informação principal explica o que mudou ou aconteceu. Um detalhe secundário, como o nome de uma pessoa citada, não substitui a ideia central.",
     "Anunciar uma mudança de interesse coletivo. ~~ Apresentar um pedido pessoal de desculpas. ~~ Dar uma opinião sobre a aparência de alguém. ~~ Cumprimentar uma pessoa que acaba de chegar.",
     "Un boletín local comunica una novedad que afecta a quienes participan en actividades del barrio. El texto combina una información principal con detalles que ayudan a comprenderla. Antes de reenviar el aviso, conviene identificar qué cambia de manera efectiva y qué consecuencia tiene para las personas interesadas. No todos los datos ocupan el mismo lugar en la noticia.", """
Desde el lunes el mercado [amplía] su horario; abrirá hasta las ocho. || Qual estabelecimento terá um horário maior? || el mercado
Desde el martes la biblioteca [amplía] su horario para estudiantes. || Qual serviço aumenta o horário de atendimento? || la biblioteca
Desde el miércoles la oficina [amplía] su atención a última hora. || Qual local atenderá por mais tempo? || la oficina
Desde el jueves el museo [amplía] las visitas de la tarde. || Qual instituição aumenta as visitas? || el museo
Desde el viernes el centro cultural [amplía] las actividades gratuitas. || Qual espaço aumenta a programação gratuita? || el centro cultural
""", "Escreva um aviso breve com uma informação principal e dois detalhes úteis. Depois indique qual frase contém a novidade central.")

unit("B1", "Distinguir uma avaliação de um fato", "reading", "2. Expresar opiniones, actitudes y conocimientos; valoración",
     "Uma avaliação expressa julgamento, como me parece cómodo. Uma informação verificável pode mencionar horário, preço ou quantidade. Uma frase pode combinar os dois.",
     "Apresentar uma avaliação pessoal de uma opção. ~~ Comunicar apenas uma medição objetiva. ~~ Fazer um pedido de autorização. ~~ Negar que existe qualquer informação disponível.",
     "La conversación incluye datos comprobables y valoraciones personales. Una persona puede considerar atractivo algo que otra no elegiría. Identificar la parte valorativa ayuda a no presentar como consenso lo que es solo una preferencia. La presencia de un número en la misma frase no convierte automáticamente toda la afirmación en un hecho objetivo.", """
El restaurante abre a las ocho y me [parece] acogedor. || Qual palavra expressa uma avaliação do ambiente? || acogedor
El libro tiene cien páginas y me [parece] entretenido. || Qual palavra apresenta uma avaliação da leitura? || entretenido
La reunión dura una hora y me [parece] productiva. || Como a pessoa avalia a reunião? || productiva
El viaje dura dos horas y me [parece] cómodo. || Qual palavra apresenta uma avaliação da viagem? || cómodo
La sala admite veinte personas y me [parece] luminosa. || Qual é a avaliação pessoal da sala? || luminosa
""", "Escreva duas frases sobre um lugar ou atividade: uma informação que possa ser conferida e uma avaliação sua. Identifique a diferença.")

unit("B1", "Escrever uma mensagem pessoal conectada", "message", "5. Relacionarse socialmente; correspondência pessoal",
     "Em uma mensagem pessoal, ligue acontecimentos e reações com conectores simples. O registro pode ser próximo, mas precisa deixar claras as referências de pessoa, tempo e lugar.",
     "Compartilhar uma experiência pessoal com alguém próximo. ~~ Publicar uma instrução obrigatória. ~~ Negociar uma cláusula de contrato. ~~ Exigir uma indenização.",
     "La persona escribe a alguien con quien ya tiene confianza. El mensaje recupera un acontecimiento y cuenta un detalle relevante, sin exigir que el destinatario conozca todo el contexto. El registro es cercano y el relato puede incluir una reacción. La organización permite seguir la experiencia sin confundir las personas o los lugares mencionados.", """
Hola, Marta: ayer preparé la cena [y] recordé nuestro viaje a Oaxaca. || Qual cidade aparece na lembrança? || Oaxaca
Hola, Pablo: terminé el libro [y] pensé en aquella visita a Salamanca. || Qual cidade é lembrada na mensagem? || Salamanca
Hola, Julia: acabamos el proyecto [y] celebramos en Mendoza. || Em qual cidade ocorreu a celebração? || Mendoza
Hola, Andrés: llegué bien [y] mañana conoceré el centro de Cali. || Qual cidade a pessoa vai conhecer? || Cali
Hola, Inés: abrimos la exposición [y] vinieron amigos de León. || De qual cidade vieram amigos? || León
""", "Escreva a uma pessoa próxima contando uma experiência. Inclua o contexto, dois acontecimentos ligados entre si e sua reação.")

unit("B1", "Formular uma solicitação escrita cordial", "message", "4. Influir en el interlocutor; pedidos escritos",
     "Les escribo para... indica a finalidade do contato. Podrían e agradecería ajudam a formular pedidos cordiais. A mensagem deve especificar o que o destinatário precisa enviar ou fazer.",
     "Solicitar uma informação ou documento por escrito. ~~ Relatar uma conversa informal sem pedido. ~~ Comunicar uma decisão já executada. ~~ Expressar uma ameaça.",
     "El destinatario es una institución o una persona con quien no existe una relación cercana. El mensaje presenta el motivo del contacto y una petición concreta. Un tono cordial no exige frases complicadas: basta con identificar la necesidad, aportar el contexto relevante y facilitar una respuesta. Omitir el objeto del pedido haría la solicitud poco útil.", """
Les escribo [para] solicitar la lista de ingredientes del menú. || Qual lista é solicitada? || la lista de ingredientes
Les escribo [para] solicitar el catálogo de la biblioteca. || Qual documento é solicitado? || el catálogo
Les escribo [para] solicitar el presupuesto del proyecto. || Qual documento a equipe precisa receber? || el presupuesto
Les escribo [para] solicitar la confirmación de mi reserva. || Qual confirmação é solicitada? || la confirmación de la reserva
Les escribo [para] solicitar el programa del taller. || Qual documento ajudará a organizar a participação? || el programa
""", "Escreva uma solicitação cordial a uma instituição. Explique o motivo, peça um documento ou informação e encerre a mensagem.")

unit("B1", "Repassar instruções selecionando o essencial", "mediation", "1. Dar y pedir información; transmissão de instruções",
     "Na mediação, selecione os passos necessários ao destinatário e preserve a ordem. Resumir não autoriza apagar um requisito que muda a execução da tarefa.",
     "Transmitir uma instrução recebida de outra fonte. ~~ Apresentar uma preferência sem relação com a tarefa. ~~ Negar a existência de etapas. ~~ Fazer um convite sem informar como participar.",
     "Una persona recibe instrucciones y debe explicarlas a alguien que no ha leído la fuente original. El destinatario necesita actuar, de modo que la información importante no es necesariamente la más llamativa. El resumen conserva el orden y los requisitos. Cuando falta un dato, es mejor señalarlo que completarlo con una suposición presentada como instrucción oficial.", """
La receta indica que primero [hay] que lavar el arroz y luego cocinarlo. || O que precisa ser lavado? || el arroz
La guía indica que primero [hay] que abrir el índice y luego elegir un capítulo. || O que deve ser aberto primeiro? || el índice
El correo indica que primero [hay] que revisar el contrato y luego firmarlo. || O que deve ser revisado antes da assinatura? || el contrato
El aviso indica que primero [hay] que validar el billete y luego entrar. || O que deve ser validado? || el billete
La nota indica que primero [hay] que comprobar la lista y luego repartir materiales. || O que precisa ser conferido? || la lista
""", "Transforme instruções breves em um recado útil para outra pessoa. Preserve a ordem de duas etapas e qualquer requisito necessário.")

unit("B1", "Transmitir o que outra pessoa informou", "mediation", "1. Dar y pedir información; palavras de outros",
     "Según e dice que identificam uma fonte. Ao transmitir palavras de outra pessoa, preserve nomes, lugares e grau de certeza, sem converter sua interpretação em fala atribuída.",
     "Atribuir uma informação à sua fonte. ~~ Apresentar uma ordem própria sem fonte. ~~ Inventar uma conclusão para encerrar o assunto. ~~ Expressar uma emoção pessoal.",
     "En el grupo circulan varios mensajes y alguien necesita saber de dónde procede cada dato. La persona que transmite la información identifica a quien la proporcionó. De ese modo, el destinatario puede pedir una aclaración o comprobarla. Añadir una opinión sin marcarla como propia podría atribuir al autor de la fuente algo que nunca dijo.", """
Rosa dice [que] la cena será en el patio. || Quem informou o local da cena? || Rosa
Pablo dice [que] la lectura será en el salón. || Quem informou o local da leitura? || Pablo
Lucía dice [que] el informe estará listo mañana. || Quem informou o prazo do relatório? || Lucía
Camilo dice [que] el autobús sale a las seis. || Quem informou o horário de saída? || Camilo
Inés dice [que] el taller necesita más mesas. || Quem informou a necessidade de mesas? || Inés
""", "Reconte uma informação recebida de outra pessoa. Identifique a fonte e separe o que ela informou de qualquer comentário seu.")

unit("B1", "Distribuir responsabilidades em grupo", "cooperation", "4. Influir en el interlocutor; cooperação",
     "Mientras pode organizar ações simultâneas. Deixar explícito quem faz o quê evita que uma atividade seja confundida com responsabilidade de todo o grupo.",
     "Distribuir tarefas para realizar uma atividade conjunta. ~~ Contar um sonho sem ação prática. ~~ Descrever somente uma opinião estética. ~~ Recusar todas as responsabilidades.",
     "El grupo ya acordó un objetivo y necesita repartir el trabajo. La propuesta identifica responsables y permite realizar algunas acciones al mismo tiempo. Para comprobar si el plan es viable, los participantes pueden repetir su parte o señalar una dificultad. Un reparto claro no supone que todos deban hacer todas las tareas ni que los nombres puedan intercambiarse.", """
Rosa prepara la sopa [mientras] Diego pone la mesa. || Quem coloca a mesa? || Diego
Clara presenta al autor [mientras] Elena reparte los textos. || Quem distribui os textos? || Elena
Julia revisa los datos [mientras] Mateo prepara las diapositivas. || Quem prepara os slides? || Mateo
Camilo consulta la ruta [mientras] Paula compra los billetes. || Quem compra as passagens? || Paula
Inés recibe al grupo [mientras] Bruno organiza los materiales. || Quem organiza os materiais? || Bruno
""", "Proponha uma divisão de tarefas entre duas ou três pessoas. Deixe claro quem fará cada ação e como o grupo conferirá o resultado.")

unit("B1", "Integrar plano, justificativa e comunicação", "cooperation", "4. Influir en el interlocutor; propostas; 1. Dar y pedir información",
     "Uma proposta integrada explica objetivo, motivo e próximo passo. A sequência de conectores precisa refletir essas relações, sem omitir o que o destinatário deve fazer.",
     "Propor uma ação e indicar seu próximo passo. ~~ Relatar apenas uma característica física. ~~ Proibir a troca de informações. ~~ Declarar um acordo que ainda não foi discutido.",
     "La organización de una actividad depende de la información de varias personas. El mensaje reúne una propuesta, su razón principal y la gestión siguiente. No hace falta presentar un plan complejo, pero el destinatario debe poder actuar con lo que recibe. Una síntesis útil distingue las tareas pendientes de las ya terminadas y no presenta una sugerencia como si fuera una confirmación.", """
Propongo cenar en casa [porque] llueve; confirmaré la compra esta tarde. || O que será confirmado esta tarde? || la compra
Propongo leer un texto corto [porque] tenemos poco tiempo; enviaré el enlace. || O que será enviado ao grupo? || el enlace
Propongo reunirnos por video [porque] estamos lejos; compartiré la agenda. || O que será compartilhado? || la agenda
Propongo viajar en tren [porque] es directo; comprobaré el horario. || O que será conferido antes da viagem? || el horario
Propongo dividir el taller [porque] somos muchos; prepararé la lista. || O que será preparado para organizar o grupo? || la lista
""", "Escreva uma proposta completa para uma atividade compartilhada. Inclua objetivo, justificativa, uma informação prática e o próximo passo.")


unit("B2", "Distinguir tese, argumento e exemplo", "argument", "2. Expresar opiniones, actitudes y conocimientos; argumentação",
     "A tese apresenta o que se defende; o argumento sustenta essa posição; o exemplo ilustra sem necessariamente provar uma regra geral. Observe o alcance de cada afirmação.",
     "Sustentar uma proposta por meio de uma razão e um exemplo. ~~ Afirmar que um exemplo isolado prova todos os casos. ~~ Retirar a proposta por falta de qualquer justificativa. ~~ Solicitar apenas a repetição de um nome.",
     "En una mesa de trabajo se comparan propuestas para mejorar una actividad colectiva. Una participante sostiene que la decisión debería basarse en un criterio explícito y no únicamente en la costumbre. Para apoyar su postura, relaciona una razón general con un ejemplo observado. Los demás distinguen entre lo que la experiencia permite afirmar y lo que todavía necesitaría comprobarse. El grupo no busca una frase llamativa, sino una explicación que pueda examinarse. Un caso concreto resulta útil para ilustrar el argumento, aunque por sí solo no demuestra que la misma solución funcione siempre.", """
Defiendo comprar productos de temporada [porque] suelen ajustarse al presupuesto; por ejemplo, el menú del mes pasado redujo el desperdicio. || Qual resultado do exemplo apoia a proposta? || reducir el desperdicio
Defiendo alternar lecturas [porque] amplía las perspectivas; por ejemplo, incluir cuentos de distintas regiones facilitó la comparación de voces. || Qual resultado do exemplo apoia alternar leituras? || comparar voces
Defiendo documentar los acuerdos [porque] evita confusiones; por ejemplo, el acta permitió comprobar quién había aceptado cada tarea. || Qual resultado ilustra a utilidade da ata? || comprobar responsabilidades
Defiendo comparar itinerarios [porque] mejora la planificación; por ejemplo, revisar dos rutas permitió evitar una conexión imposible. || Qual problema foi evitado com a comparação? || una conexión imposible
Defiendo reservar plazas flexibles [porque] facilita la participación; por ejemplo, una lista de espera permitió incorporar a quienes confirmaron tarde. || O que a lista de espera permitiu? || incorporar participantes tardíos
""", "Defenda uma proposta para uma atividade coletiva. Apresente uma tese, um argumento e um exemplo; indique o que o exemplo não permite concluir.")

unit("B2", "Avaliar a relevância de uma evidência", "reading", "2.13. Expresar certeza y evidencia",
     "Um dado só sustenta uma conclusão quando se relaciona com ela. Participação, satisfação e resultado são medidas distintas; não troque uma pela outra ao interpretar um relatório.",
     "Limitar uma conclusão ao que o dado realmente mede. ~~ Tratar toda medida como prova de satisfação. ~~ Rejeitar qualquer informação numérica. ~~ Apresentar uma hipótese como resultado confirmado.",
     "El grupo recibe un resumen con cifras y comentarios sobre una experiencia. Antes de utilizarlos para justificar una decisión, una persona pregunta qué se midió y a quiénes se observó. Un número preciso puede producir una impresión de seguridad, pero no resuelve por sí mismo esas preguntas. La discusión se centra en la relación entre el dato y la conclusión propuesta. Se acepta que la información es útil, al tiempo que se reconoce su alcance. La ausencia de una medida específica no autoriza a completarla con una suposición favorable o desfavorable.", """
Sabemos cuántas personas compraron, [pero] no si quedaron satisfechas; el registro solo mide ventas. || O que esse registro permite medir diretamente? || las ventas
Sabemos cuántos alumnos asistieron, [pero] no cuánto aprendieron; el registro solo mide asistencia. || O que esse registro mede diretamente? || la asistencia
Sabemos cuántos correos salieron, [pero] no si se comprendieron; el sistema solo mide envíos. || O que o sistema mede nesse caso? || los envíos
Sabemos cuántos viajeros reservaron, [pero] no si viajarán; el informe solo mide reservas. || O que o relatório contabiliza? || las reservas
Sabemos cuántas plazas se ofrecieron, [pero] no cuántas se ocuparon; la lista solo mide oferta. || O que a lista permite medir? || la oferta
""", "Analise um pequeno conjunto de dados real ou fictício. Escreva uma conclusão sustentada por ele e outra que exigiria informação adicional.")

unit("B2", "Ponderar vantagens e limitações", "argument", "2.4. Valorar; comparação de alternativas",
     "Una ventaja es... e sin embargo permitem ponderar alternativas. Reconhecer uma limitação não elimina toda a utilidade de uma proposta; explicite o critério de decisão.",
     "Reconhecer uma vantagem e apontar uma limitação relevante. ~~ Afirmar que uma opção é perfeita em qualquer situação. ~~ Negar que existam diferenças entre as opções. ~~ Dar uma ordem sem apresentar critérios.",
     "Las personas interesadas coinciden en el objetivo, pero atribuyen distinta importancia al coste, al tiempo y a la participación. Una propuesta resuelve parte del problema y crea otra dificultad. Para tomar una decisión razonada, el grupo necesita escuchar ambas dimensiones. Enumerar ventajas sin explicar su relevancia sería tan insuficiente como rechazar una alternativa por una sola limitación. La intervención siguiente relaciona el beneficio con una condición que debe tenerse en cuenta antes de elegir. El resultado puede cambiar si cambian las prioridades de quienes participan.", """
Comprar en cantidad reduce el precio; [sin] embargo, puede aumentar el desperdicio si no conservamos bien los alimentos. || Qual é o risco apontado para a compra em quantidade? || aumentar el desperdicio
Leer en formato digital facilita el transporte; [sin] embargo, algunas personas necesitan una edición accesible en papel. || Qual necessidade pode limitar a escolha exclusivamente digital? || una edición accesible en papel
Reunirse a distancia evita viajes; [sin] embargo, exige una conexión estable para que todos puedan participar. || Qual requisito limita a reunião a distância? || una conexión estable
Elegir un vuelo temprano ahorra tiempo; [sin] embargo, puede exigir alojamiento cerca del aeropuerto la noche anterior. || Qual necessidade adicional deve ser considerada? || alojamiento cerca del aeropuerto
Ampliar el taller admite más personas; [sin] embargo, requiere materiales y coordinación adicionales. || O que precisa aumentar junto com as vagas? || materiales y coordinación
""", "Compare duas alternativas para uma decisão coletiva. Apresente uma vantagem e uma limitação de cada uma e justifique sua recomendação final.")

unit("B2", "Responder a um argumento com uma ressalva", "argument", "2.12. Presentar un contraargumento",
     "Reconhecer a validade parcial de um argumento permite formular uma objeção precisa. No obstante e aun así relacionam a concessão com a ressalva; não são sinais automáticos de oposição total.",
     "Reconhecer um argumento e contestar seu alcance. ~~ Repetir o argumento como concordância integral. ~~ Mudar de assunto sem responder. ~~ Atribuir uma intenção ofensiva ao interlocutor.",
     "Durante una discusión, una propuesta recibe apoyo por una razón que resulta válida, pero incompleta. Otra persona no niega ese motivo: señala una condición que el argumento inicial no había considerado. La respuesta debe dirigirse a la idea y no a las características personales de quien la formuló. Para comprender la intervención, hay que identificar tanto la parte aceptada como el límite señalado. Así puede modificarse la propuesta sin interpretar toda objeción como una ruptura del diálogo o una negativa a colaborar.", """
Es cierto que cocinar en casa cuesta menos; [no] obstante, el tiempo de preparación también debe contarse. || Qual fator havia sido omitido na comparação de custo? || el tiempo de preparación
Es cierto que el resumen es breve; [no] obstante, omite la objeción principal del autor. || O que o resumo deixou de incluir? || la objeción principal
Es cierto que automatizar ahorra esfuerzo; [no] obstante, hace falta revisar los casos excepcionales. || O que ainda requer revisão? || los casos excepcionales
Es cierto que la ruta es directa; [no] obstante, el último tramo no tiene transporte por la noche. || Qual condição limita a vantagem da rota? || la falta de transporte nocturno
Es cierto que la sala es amplia; [no] obstante, la acústica dificulta escuchar a quienes hablan bajo. || Qual aspecto precisa ser considerado? || la acústica
""", "Responda a uma proposta reconhecendo uma razão válida e apresentando uma ressalva. Explique como essa ressalva pode mudar a decisão.")

unit("B2", "Graduar certeza e probabilidade", "opinion", "2.13. Expresar certeza y evidencia; 2.14. Expresar falta de certeza",
     "Los datos sugieren e cabe la posibilidad de limitam o grau de certeza. Es seguro que tem alcance diferente. Uma conclusão responsável conserva as reservas presentes na fonte.",
     "Apresentar uma conclusão provisória com uma limitação. ~~ Garantir um resultado sem qualquer reserva. ~~ Negar que os dados tenham utilidade alguma. ~~ Formular uma ordem dirigida ao grupo.",
     "Se han recibido indicios favorables, aunque todavía no se dispone de información suficiente para confirmar todas las previsiones. La persona responsable debe comunicar lo que parece probable sin crear una garantía que no puede ofrecer. Para ello distingue entre observación, interpretación y confirmación pendiente. El destinatario necesita saber qué puede planificar ahora y qué conviene dejar abierto. Al reenviar el mensaje, eliminar una reserva alteraría el compromiso asumido. La prudencia no equivale a desconocerlo todo, sino a expresar con precisión el grado de seguridad disponible.", """
Los datos [sugieren] que el menú funciona, aunque falta comprobar el coste de conservación. || Qual custo ainda precisa ser verificado? || el coste de conservación
Los datos [sugieren] que el club crece, aunque falta conocer la continuidad de los lectores. || Qual aspecto da participação ainda precisa ser conhecido? || la continuidad de los lectores
Los datos [sugieren] que el plazo es viable, aunque falta confirmar la entrega del proveedor. || O que ainda precisa ser confirmado? || la entrega del proveedor
Los datos [sugieren] que habrá plazas, aunque falta recibir la confirmación del alojamiento. || Qual confirmação ainda falta? || la del alojamiento
Los datos [sugieren] que la actividad interesa, aunque falta estimar la disponibilidad de voluntarios. || Qual disponibilidade ainda precisa ser estimada? || la de voluntarios
""", "Escreva uma conclusão provisória sobre uma situação. Diga quais indícios a apoiam, qual grau de certeza é adequado e o que ainda precisa ser confirmado.")

unit("B2", "Explorar uma situação hipotética", "argument", "2.15. Invitar a formular una hipótesis; condições",
     "Si + imperfeito do subjuntivo e condicional permite explorar uma situação hipotética: si tuviéramos, podríamos. Não transforme essa possibilidade em recurso já disponível.",
     "Explorar o resultado de uma condição hipotética. ~~ Confirmar que a condição já foi cumprida. ~~ Relatar uma obrigação jurídica. ~~ Pedir apenas a tradução de uma palavra.",
     "El equipo imagina cómo cambiaría una decisión si dispusiera de un recurso diferente. El objetivo no es anunciar una inversión ni prometer un resultado, sino explorar la relación entre una condición y su consecuencia posible. La conversación permite comparar escenarios y decidir qué información merece investigarse. Al interpretar la intervención, conviene separar el mundo imaginado de la situación actual. Una propuesta condicional puede ser razonable sin que exista todavía la posibilidad material de ponerla en práctica.", """
Si [tuviéramos] más tiempo, podríamos preparar el pan en casa; hoy tendremos que comprarlo. || Qual recurso falta para preparar o pão em casa? || tiempo
Si [tuviéramos] más ejemplares, podríamos leer todos a la vez; hoy compartiremos los libros. || Qual recurso permitiria leitura simultânea? || ejemplares
Si [tuviéramos] más personal, podríamos revisar los expedientes hoy; habrá que priorizarlos. || Qual recurso permitiria revisar todos os processos hoje? || personal
Si [tuviéramos] otra conexión, podríamos llegar antes; por ahora mantenemos este itinerario. || Qual mudança permitiria antecipar a chegada? || otra conexión
Si [tuviéramos] una sala mayor, podríamos ampliar las plazas; ahora conservaremos el límite. || Qual recurso permitiria ampliar as vagas? || una sala mayor
""", "Compare a situação atual com um cenário hipotético. Use uma condição e explique uma consequência possível, deixando claro o que ainda não existe.")

unit("B2", "Usar uma concessão para qualificar uma proposta", "argument", "2.12. Presentar un contraargumento; concessão",
     "Aunque reconhece uma circunstância que não impede o resultado. O modo verbal depende de como o falante apresenta essa circunstância. Preserve a oposição entre a dificuldade e a ação mantida.",
     "Reconhecer uma dificuldade e manter uma ação justificada. ~~ Afirmar que não existe dificuldade alguma. ~~ Cancelar obrigatoriamente toda a proposta. ~~ Apresentar uma sequência sem relação de contraste.",
     "Una dificultad real no siempre obliga a abandonar el objetivo. En el intercambio, la persona reconoce una objeción y explica qué parte del plan considera conveniente mantener. La concesión tiene sentido porque la dificultad podría llevar a esperar otro resultado. Comprenderla exige observar la relación completa y no solo traducir un conector. El grupo todavía puede ajustar la forma de actuar para reducir el inconveniente, sin negar que existe. Reconocer ese límite favorece una discusión más precisa que una defensa incondicional de la propuesta.", """
[Aunque] preparar la comida lleva tiempo, mantendremos el menú porque admite ingredientes de temporada. || Qual característica justifica manter o menu? || los ingredientes de temporada
[Aunque] el texto es largo, mantendremos la lectura porque ofrece perspectivas que el resumen elimina. || O que a versão longa preserva? || perspectivas que el resumen elimina
[Aunque] revisar el proceso exige esfuerzo, mantendremos la revisión porque detecta errores costosos. || Qual benefício justifica a revisão? || detectar errores costosos
[Aunque] el trayecto dura más, mantendremos la ruta porque permite viajar sin transbordos. || Qual vantagem justifica manter a rota? || viajar sin transbordos
[Aunque] preparar materiales requiere trabajo, mantendremos el taller porque facilita la participación de todo el grupo. || Qual benefício justifica o encontro? || la participación de todo el grupo
""", "Defenda a continuidade de uma proposta reconhecendo uma dificuldade real. Explique o benefício que considera suficiente e sugira um ajuste para reduzir o inconveniente.")

unit("B2", "Reconhecer uma intenção indireta", "reading", "6. Tácticas y estrategias pragmáticas; significado contextual",
     "Uma formulação indireta pode realizar um pedido sem usar o imperativo. A interpretação depende de quem fala, para quem e em que situação. Não atribua intenção com base apenas na forma interrogativa.",
     "Fazer um pedido de forma indireta e cordial. ~~ Perguntar apenas sobre uma capacidade física sem solicitar ação. ~~ Declarar que a ação já foi realizada. ~~ Fazer uma crítica sem possibilidade de resposta.",
     "En la situación descrita, dos personas comparten una tarea y una de ellas tiene el objeto o la información que la otra necesita. La pregunta no aparece en una encuesta sobre capacidades: se formula en ese momento para conseguir una acción concreta. El destinatario puede aceptarla, explicar una dificultad o proponer otra solución. Para reconocer la intención hay que relacionar la frase con ese contexto. Una interpretación puramente literal dejaría sin atender la necesidad práctica que ha motivado el intercambio.", """
¿Te [importaría] pasarme la jarra? Estoy sirviendo el agua y la tienes junto a ti. || Qual objeto é solicitado indiretamente? || la jarra
¿Os [importaría] enviar el texto? Necesito prepararlo y vosotros tenéis la versión completa. || Qual material é solicitado? || el texto
¿Te [importaría] compartir la clave del proyecto? Sin ella no puedo abrir la carpeta. || Qual informação é solicitada? || la clave del proyecto
¿Le [importaría] confirmar el andén? La pantalla no se ve desde aquí. || Qual dado é solicitado? || el andén
¿Os [importaría] acercar las sillas? Tenemos que despejar el paso antes de abrir la sala. || Qual objeto precisa ser movido? || las sillas
""", "Crie um pedido indireto em um contexto concreto. Explique quem precisa de quê e escreva duas possíveis respostas, incluindo uma alternativa cordial.")

unit("B2", "Separar informação de interpretação", "reading", "2. Expresar opiniones, actitudes y conocimientos; evidência e interpretação",
     "O fato relatado e a explicação proposta têm estatutos diferentes. Puede deberse a indica interpretação causal possível; a fonte pode não confirmar essa causa.",
     "Distinguir um fato observado de uma explicação possível. ~~ Apresentar a explicação como prova definitiva. ~~ Negar o fato observado. ~~ Dar uma instrução sem relação com a observação.",
     "El informe presenta un resultado y una persona propone cómo podría explicarse. Los participantes deben conservar la diferencia entre esos dos planos. La observación puede estar bien documentada sin que su causa se conozca todavía. Aceptar una explicación porque parece razonable no sustituye la comprobación. Cuando el mensaje se resume para otra persona, conviene marcar qué procede del registro y qué constituye una interpretación. Esa distinción permite seguir investigando sin convertir la incertidumbre en una afirmación falsa.", """
Han aumentado los pedidos; puede [deberse] a la promoción, pero el registro no confirma esa causa. || Qual é a explicação possível para o aumento? || la promoción
Han aumentado los préstamos; puede [deberse] a la exposición, pero faltan datos sobre los nuevos lectores. || Qual evento é sugerido como explicação? || la exposición
Han disminuido los errores; puede [deberse] a la revisión, pero también cambió el tipo de tarea. || Qual intervenção é apresentada como possível causa? || la revisión
Han aumentado las reservas; puede [deberse] al festival, aunque no se preguntó el motivo del viaje. || Qual evento é sugerido como causa? || el festival
Han aumentado las inscripciones; puede [deberse] a la difusión, pero todavía no conocemos su alcance. || Qual ação é apresentada como explicação? || la difusión
""", "Escreva um comentário sobre um resultado observado. Separe o dado registrado de uma hipótese explicativa e indique uma informação que permitiria investigá-la.")

unit("B2", "Resumir perspectivas diferentes com fidelidade", "mediation", "1. Dar y pedir información; transmitir palavras de outros",
     "Mediar pontos de vista exige atribuir cada posição à fonte correta. Resumir não significa escolher a posição com que se concorda ou apresentar uma diferença como conflito pessoal.",
     "Apresentar duas prioridades diferentes sem apagar nenhuma. ~~ Afirmar que as duas partes têm a mesma prioridade. ~~ Atribuir uma das posições a uma pessoa que não a defendeu. ~~ Encerrar a discussão por decisão unilateral.",
     "Dos personas participan en una decisión y valoran dimensiones distintas del problema. Ambas consideran importante que la actividad funcione, pero no evalúan las alternativas con el mismo criterio. Quien resume el intercambio debe conservar esa diferencia y permitir que un tercero comprenda de dónde procede cada argumento. El resumen no necesita reproducir todas las palabras, pero sí respetar las prioridades y las reservas. Tomar partido sin señalarlo haría que una opinión del mediador pareciera una posición expresada por las fuentes.", """
Ana prioriza el precio, [mientras] Diego considera decisiva la calidad de los ingredientes. || Qual critério Diego prioriza? || la calidad de los ingredientes
Elena prioriza la brevedad, [mientras] Pablo considera decisiva la diversidad de voces. || Qual critério Pablo prioriza? || la diversidad de voces
Julia prioriza la rapidez, [mientras] Mateo considera decisiva la trazabilidad de los cambios. || Qual critério Mateo prioriza? || la trazabilidad de los cambios
Camila prioriza la cercanía, [mientras] Luis considera decisiva la facilidad de conexión. || Qual critério Luis prioriza? || la facilidad de conexión
Inés prioriza ampliar plazas, [mientras] Bruno considera decisiva la atención individual. || Qual critério Bruno prioriza? || la atención individual
""", "Resuma duas opiniões diferentes sobre uma decisão. Identifique cada posição, apresente um ponto comum e evite acrescentar uma conclusão que as fontes não deram.")

unit("B2", "Interpretar o alcance de um relatório", "reading", "7. Géneros discursivos y productos textuales; relatórios",
     "A conclusão de um relatório depende de sua amostra e de suas condições. En este grupo limita o alcance; não equivale a en todos los casos. Um resultado local pode ser útil sem ser universal.",
     "Apresentar o alcance e a limitação de um resultado. ~~ Generalizar o resultado para todos sem ressalvas. ~~ Afirmar que a observação nunca ocorreu. ~~ Fazer uma previsão sem ligação com os dados.",
     "Un documento describe los resultados de una prueba realizada en condiciones concretas. La persona que lo presenta reconoce lo que se observó y evita extenderlo a situaciones no examinadas. Para utilizarlo al decidir, conviene conocer qué grupo participó, qué se comparó y durante cuánto tiempo. Un resultado favorable no elimina esas preguntas. La discusión no busca desacreditar el informe, sino situar su aportación: distinguir su alcance permite aprovechar la información disponible y planificar qué habría que comprobar antes de aplicarla en otro contexto.", """
En este grupo disminuyó el desperdicio, [aunque] solo se observaron comidas de fin de semana. || Qual foi o limite temporal da observação? || comidas de fin de semana
En este grupo aumentó la lectura, [aunque] solo participaron personas ya inscritas en el club. || Quem foi incluído na observação? || personas ya inscritas en el club
En este grupo se redujo el tiempo, [aunque] solo se midieron tareas administrativas. || Qual tipo de tarefa foi medido? || tareas administrativas
En este grupo mejoró la puntualidad, [aunque] solo se estudiaron viajes directos. || Qual tipo de viagem foi estudado? || viajes directos
En este grupo hubo más participación, [aunque] solo se observaron talleres gratuitos. || Qual tipo de encontro foi observado? || talleres gratuitos
""", "Apresente o resultado de um relatório fictício. Informe uma observação, sua condição de realização e uma situação para a qual seria precipitado generalizá-la.")

unit("B2", "Comparar fontes que destacam dados diferentes", "mediation", "1. Dar y pedir información; fontes e síntese",
     "Fontes podem destacar dados distintos sem se contradizer. Una fuente... la otra... permite atribuir informações. Antes de afirmar contradição, compare objeto, período e critério.",
     "Comparar os diferentes focos de duas fontes. ~~ Afirmar contradição sem comparar os critérios. ~~ Misturar os dados e atribuí-los à mesma fonte. ~~ Rejeitar ambas apenas porque destacam aspectos diferentes.",
     "Dos textos describen la misma actividad, pero no responden exactamente a la misma pregunta. Uno puede centrarse en la cantidad y el otro en la experiencia de quienes participaron. El lector necesita conservar la atribución de cada dato para producir una síntesis útil. Las diferencias no deben ocultarse, pero tampoco interpretarse automáticamente como incompatibilidad. La comparación se vuelve más precisa cuando se explicita qué mide o destaca cada fuente y qué información común permite relacionarlas sin inventar una conclusión adicional.", """
Una fuente destaca el precio del menú; la otra, [en] cambio, analiza su valor nutricional. || Qual aspecto é analisado pela segunda fonte? || el valor nutricional
Una fuente cuenta ejemplares; la otra, [en] cambio, analiza los hábitos de lectura. || Qual aspecto é analisado pela segunda fonte? || los hábitos de lectura
Una fuente mide rapidez; la otra, [en] cambio, analiza la calidad del resultado. || Qual aspecto é analisado pela segunda fonte? || la calidad del resultado
Una fuente informa distancias; la otra, [en] cambio, analiza la accesibilidad de la ruta. || Qual aspecto é analisado pela segunda fonte? || la accesibilidad de la ruta
Una fuente cuenta inscripciones; la otra, [en] cambio, analiza la continuidad de la participación. || Qual aspecto é analisado pela segunda fonte? || la continuidad de la participación
""", "Compare dois textos breves sobre a mesma situação. Diga o que cada um destaca, apresente uma informação complementar e explique se há ou não contradição.")


unit("B2", "Justificar uma solicitação formal", "message", "4. Influir en el interlocutor; solicitações formais",
     "Uma solicitação formal precisa apresentar pedido, razão e resultado esperado. Les agradecería que + subjuntivo pode formular um pedido cordial. Um prazo solicitado não é um prazo já aceito.",
     "Solicitar uma providência e justificar por que é necessária. ~~ Informar que a providência já foi executada. ~~ Ameaçar o destinatário para obter resposta. ~~ Declarar que a justificativa dispensa qualquer pedido.",
     "Un grupo prepara una actividad y necesita una respuesta de la entidad que proporciona un recurso. El plazo para organizarla se acerca, pero la petición anterior no indicaba qué información faltaba. La persona responsable decide escribir de nuevo. Explica el motivo del contacto, concreta la información solicitada y relaciona esa respuesta con la decisión pendiente. Mantiene un tono cordial sin ocultar la necesidad. La entidad todavía puede aceptar el plazo, proponer otro o explicar una limitación; el mensaje no presenta ninguna de esas respuestas como recibida.", """
Les agradecería que [confirmaran] los ingredientes del menú para que podamos atender las necesidades del grupo. || Qual informação é necessária para organizar a refeição? || los ingredientes del menú
Les agradecería que [confirmaran] la disponibilidad de los ejemplares para que podamos organizar la lectura compartida. || O que precisa ser confirmado para a leitura? || la disponibilidad de los ejemplares
Les agradecería que [confirmaran] la fecha de entrega para que podamos ajustar el calendario del proyecto. || Qual informação permite ajustar o calendário? || la fecha de entrega
Les agradecería que [confirmaran] las condiciones de cancelación para que podamos reservar con conocimiento de los costes. || Qual informação é solicitada antes da reserva? || las condiciones de cancelación
Les agradecería que [confirmaran] el aforo de la sala para que podamos distribuir las plazas del taller. || Qual informação permite distribuir as vagas? || el aforo de la sala
""", "Escreva uma solicitação formal a uma instituição. Apresente o pedido, justifique sua necessidade, indique uma resposta esperada e encerre cordialmente sem presumir aceitação.")

unit("B2", "Responder a uma reclamação propondo reparação", "services", "4. Influir en el interlocutor; resposta a reclamações",
     "Reconhecer um problema não exige atribuir responsabilidade por fatos ainda não verificados. Uma resposta útil identifica o que pode ser feito agora e qual passo depende de confirmação.",
     "Reconhecer um problema e oferecer uma providência concreta. ~~ Negar o relato sem verificar o ocorrido. ~~ Prometer que qualquer pedido será atendido sem condições. ~~ Transferir toda a responsabilidade ao destinatário.",
     "Una persona ha comunicado una diferencia entre lo contratado y lo recibido. Quien responde dispone de algunos datos, pero todavía debe verificar otros. La respuesta busca reparar el efecto práctico sin inventar una explicación. Distingue la medida que ya puede ofrecerse y el plazo en que se informará sobre lo pendiente. El destinatario necesita comprender cómo aceptar la propuesta y a quién dirigirse si no resuelve el problema. Una fórmula de cortesía, por sí sola, no sustituiría esa información ni justificaría una promesa imposible de cumplir.", """
Lamentamos la confusión; podemos cambiar el pedido [mientras] comprobamos por qué no se registró la restricción alimentaria. || Qual providência imediata é oferecida? || cambiar el pedido
Lamentamos el error; podemos enviar la edición correcta [mientras] revisamos la ficha del catálogo. || Qual providência imediata é oferecida ao leitor? || enviar la edición correcta
Lamentamos la incidencia; podemos restaurar la copia anterior [mientras] identificamos el cambio que causó el problema. || Qual providência imediata é oferecida à equipe? || restaurar la copia anterior
Lamentamos el cambio; podemos ofrecer otra habitación [mientras] comprobamos la reserva original. || Qual providência imediata é oferecida ao hóspede? || ofrecer otra habitación
Lamentamos la falta de material; podemos prestar otro equipo [mientras] revisamos el inventario. || Qual providência imediata é oferecida ao grupo? || prestar otro equipo
""", "Responda a uma reclamação fictícia. Reconheça o problema, ofereça uma medida concreta e indique o que ainda precisa verificar. Evite promessas que não pode sustentar.")

unit("B2", "Organizar uma mensagem profissional", "message", "7. Géneros discursivos y productos textuales; correspondência formal",
     "Uma mensagem profissional clara separa contexto, pedido e prazo. Para que + subjuntivo pode explicar o resultado esperado. A informação acessória não deve esconder a ação solicitada.",
     "Pedir uma ação profissional com finalidade e prazo definidos. ~~ Relatar uma atividade sem pedir nenhuma providência. ~~ Confirmar que o prazo já foi prorrogado. ~~ Formular uma crítica pessoal ao destinatário.",
     "La coordinación recibe varias respuestas parciales y necesita una comunicación que permita cerrar la organización. La persona que escribe resume el contexto en una frase, concreta el pedido y explica para qué necesita la respuesta. No reproduce todo el intercambio anterior. También distingue el plazo solicitado de la fecha de la actividad, pues confundirlos dejaría al grupo sin tiempo de preparación. El tono se mantiene profesional: se pide una acción verificable y se ofrece la posibilidad de informar una dificultad antes de que el plazo venza.", """
Envíen la lista de ingredientes antes del lunes [para] que podamos revisar las necesidades de la comida colectiva. || Qual é o prazo solicitado para o envio? || antes del lunes
Enviad la selección de textos antes del martes [para] que podamos preparar las copias de lectura. || Qual é o prazo solicitado para a seleção? || antes del martes
Mandá el estado del proyecto antes del miércoles [para] que podamos ajustar las tareas de la semana. || Qual é o prazo solicitado para o relatório de situação? || antes del miércoles
Envíen los datos de la reserva antes del jueves [para] que podamos confirmar el itinerario. || Qual é o prazo solicitado para os dados? || antes del jueves
Enviad la relación de materiales antes del viernes [para] que podamos organizar el taller. || Qual é o prazo solicitado para a lista? || antes del viernes
""", "Escreva uma mensagem profissional para organizar uma atividade. Separe contexto, ação solicitada e prazo; explique a finalidade e ofereça um canal para comunicar dificuldades.")

unit("B2", "Adaptar o registro ao destinatário", "message", "6. Tácticas y estrategias pragmáticas; registro e cortesia",
     "Escolha tú, vos, usted, ustedes ou vosotros de forma coerente com a relação e a variedade. Formalidade não é sinônimo de uma região: cada variedade dispõe de registros próximos e formais.",
     "Adequar um pedido à relação com o destinatário. ~~ Tratar uma variedade regional como erro de gramática. ~~ Mudar o conteúdo do pedido para parecer mais formal. ~~ Misturar formas de tratamento sem motivo contextual.",
     "Antes de enviar una petición, la persona considera quién la recibirá y qué relación existe entre ambos. El mismo contenido puede formularse de manera cercana o institucional sin cambiar el objeto solicitado. Las formas de tratamiento pertenecen a variedades y relaciones distintas; no conviene mezclarlas mecánicamente. El mensaje debe resultar coherente en su conjunto. Reconocer una forma diferente a la propia permite comprender al interlocutor sin suponer que toda diferencia regional representa falta de cortesía o desconocimiento de la lengua.", """
A una persona de atención al público en México: ¿Podría [usted] enviarme la confirmación por correo, por favor? || Qual forma de tratamento aparece no pedido? || usted
A un grupo de amigos en España: ¿Podéis [vosotros] pasarme la lista cuando la tengáis? || Qual forma de tratamento é usada com os amigos? || vosotros
A un colega de confianza en Argentina: ¿Podés [vos] mandarme el archivo cuando puedas? || Qual forma de tratamento aparece no pedido ao colega? || vos
A varias personas de una institución en Colombia: ¿Podrían [ustedes] comunicarme la fecha prevista? || Qual forma de tratamento aparece no pedido ao grupo? || ustedes
A una amiga en España: ¿Puedes [tú] ayudarme a revisar el cartel esta tarde? || Qual forma de tratamento é usada com a amiga? || tú
""", "Escreva duas versões do mesmo pedido: uma para pessoa próxima e outra para uma instituição. Preserve o conteúdo e mantenha coerência na forma de tratamento escolhida.")

unit("B2", "Formular uma crítica construtiva", "opinion", "2.4. Valorar; 2.10. Expresar desacuerdo",
     "Sería útil revisar e quizá convendría permitem focar a crítica em uma ação modificável. Uma crítica construtiva identifica o efeito do problema e propõe um caminho, sem rotular a pessoa.",
     "Apontar uma melhoria possível de modo construtivo. ~~ Desqualificar uma pessoa em vez de examinar seu trabalho. ~~ Declarar que tudo está incorreto sem explicar por quê. ~~ Elogiar todos os aspectos sem qualquer ressalva.",
     "El grupo ha preparado una primera versión y la comparte para recibir comentarios. La persona que responde reconoce el trabajo realizado, pero observa un aspecto que dificulta el objetivo. En lugar de atribuir incompetencia a quien lo preparó, explica el efecto para el destinatario y propone una revisión concreta. El comentario permite actuar porque señala qué cambiar y para qué. Una crítica vaga o personal no ofrecería esa orientación y podría bloquear una conversación que todavía necesita colaboración.", """
La propuesta está bien organizada; quizá [convendría] revisar las cantidades para evitar que sobre comida. || O que a crítica sugere revisar? || las cantidades
La selección es interesante; quizá [convendría] revisar la extensión para que podamos comentarla en una sesión. || O que precisa ser ajustado para caber na sessão? || la extensión
El informe es claro; quizá [convendría] revisar las fuentes para que el equipo pueda comprobar los datos. || O que a crítica sugere conferir? || las fuentes
El itinerario es atractivo; quizá [convendría] revisar los transbordos para reducir el riesgo de perder la conexión. || O que a crítica sugere revisar? || los transbordos
El programa es variado; quizá [convendría] revisar las pausas para que los participantes puedan descansar. || Qual aspecto da programação merece revisão? || las pausas
""", "Dê feedback sobre uma proposta fictícia. Reconheça um mérito, indique um problema e seu efeito e sugira uma melhoria realizável.")

unit("B2", "Negociar condições sem perder o objetivo", "services", "4. Influir en el interlocutor; negociação e condições",
     "Siempre que + subjuntivo pode indicar uma condição. A negociação distingue o objetivo principal dos detalhes que podem ser ajustados. Não anuncie um acordo antes de ambas as partes o confirmarem.",
     "Aceitar uma alternativa condicionada a um requisito. ~~ Aceitar qualquer mudança sem limite. ~~ Rejeitar todas as alternativas antes de examiná-las. ~~ Declarar que uma condição pendente já foi cumprida.",
     "Dos partes intentan resolver una diferencia sin abandonar el objetivo compartido. Una de ellas ofrece flexibilidad en un detalle, pero mantiene un requisito que considera esencial. El interlocutor debe identificar ambas cosas para proponer una respuesta compatible. Negociar no consiste simplemente en repetir la petición inicial, sino en explorar qué puede cambiar y qué necesita conservarse. Una vez que la condición se aclare, todavía será necesario confirmar el acuerdo; la formulación siguiente expresa una disposición y no una aceptación incondicional.", """
Podemos cambiar el menú [siempre] que se mantengan las opciones sin frutos secos acordadas. || Qual requisito deve ser preservado? || las opciones sin frutos secos
Podemos cambiar la lectura [siempre] que se mantenga una edición accesible para todo el grupo. || Qual requisito deve ser preservado na edição? || una edición accesible
Podemos cambiar la fecha [siempre] que se mantenga el tiempo de revisión necesario. || Qual requisito deve ser preservado no calendário? || el tiempo de revisión
Podemos cambiar de alojamiento [siempre] que se mantenga la cercanía al transporte público. || Qual requisito deve ser preservado na hospedagem? || la cercanía al transporte público
Podemos cambiar de sala [siempre] que se mantenga el acceso sin escaleras. || Qual requisito de acesso deve ser preservado? || el acceso sin escaleras
""", "Negocie uma mudança de plano por escrito. Indique o que aceita modificar, qual requisito precisa preservar e como as partes confirmarão o acordo.")

unit("B2", "Relatar posições preservando suas reservas", "mediation", "1. Dar y pedir información; discurso referido",
     "Atribua a posição ao interlocutor e preserve ressalvas como siempre que. Apagar uma reserva transforma uma aceitação condicionada em apoio irrestrito.",
     "Transmitir uma posição sem eliminar sua condição. ~~ Apresentar apoio condicionado como apoio irrestrito. ~~ Atribuir ao interlocutor a posição contrária. ~~ Substituir a posição recebida por uma opinião própria.",
     "Una persona debe comunicar a un grupo la posición de alguien que no participará en la siguiente reunión. La fuente aceptó una posibilidad bajo una condición explícita. El mediador no puede eliminar ese requisito para simplificar el mensaje. Su resumen debe indicar quién intervino, qué aceptó y qué queda por garantizar. Solo así los demás podrán actuar de acuerdo con la información realmente recibida, en lugar de apoyarse en una versión que modifica el compromiso de la fuente.", """
Rosa dijo que aceptaría el cambio [siempre] que se informara previamente de los ingredientes. || Sobre o que Rosa quer informação prévia? || los ingredientes
Pablo dijo que aceptaría el cambio [siempre] que todos recibieran el texto con antelación. || O que Pablo quer que todos recebam antes? || el texto
Julia dijo que aceptaría el cambio [siempre] que se revisara el calendario del proyecto. || O que Julia quer que seja revisado? || el calendario
Camilo dijo que aceptaría el cambio [siempre] que se confirmara el transporte de regreso. || O que Camilo quer que seja confirmado? || el transporte de regreso
Inés dijo que aceptaría el cambio [siempre] que se conservara la distribución de tareas. || O que Inés quer que seja preservado? || la distribución de tareas
""", "Reconte uma posição recebida de outra pessoa. Preserve a autoria, a decisão e sua condição; indique separadamente qualquer comentário seu.")

unit("B2", "Explicar uma informação para outro público", "mediation", "1. Dar y pedir información; explicar e reformular",
     "Reformular exige adaptar a expressão sem alterar a informação relevante. Es decir e en otras palabras podem introduzir uma explicação, mas não legitimam acrescentar uma conclusão ausente.",
     "Reformular um termo para facilitar a compreensão. ~~ Acrescentar uma condição que não existe no original. ~~ Apagar uma informação essencial para simplificar. ~~ Tratar o termo técnico como uma opinião pessoal.",
     "Un aviso emplea una expresión conocida por los organizadores, pero poco familiar para algunos participantes. Quien la explica debe conservar su consecuencia práctica y elegir palabras accesibles al destinatario. El objetivo no es repetir todo el lenguaje de la fuente ni sustituirlo por una opinión. Después de la explicación, alguien que no conozca el término debe comprender qué necesita comprobar o hacer. Si falta una condición específica, el mediador debe señalar esa ausencia en vez de inventar una respuesta.", """
El pedido exige cadena de frío; [es] decir, hay que mantener la temperatura indicada durante el transporte. || O que precisa ser mantido no transporte? || la temperatura indicada
El libro está en préstamo restringido; [es] decir, solo puede consultarse dentro de la biblioteca. || Onde o livro pode ser consultado? || dentro de la biblioteca
El documento tiene acceso limitado; [es] decir, solo pueden abrirlo las personas autorizadas. || Quem pode abrir o documento? || las personas autorizadas
La tarifa no es reembolsable; [es] decir, el aviso no ofrece devolución si se cancela el viaje. || O que a tarifa não oferece na situação descrita? || devolución
La sala tiene aforo limitado; [es] decir, no puede superarse el número autorizado de participantes. || O que não pode ser ultrapassado? || el número autorizado de participantes
""", "Explique um aviso a alguém que não conhece um de seus termos. Reformule a expressão, preserve sua consequência prática e diga o que o destinatário deve conferir.")

unit("B2", "Explicar consequências e precauções", "argument", "2. Expresar opiniones, actitudes y conocimientos; consequências",
     "Una medida puede... pero conviene... relaciona benefício possível e precaução. A ressalva deve responder a um risco concreto, e não simplesmente contradizer o benefício.",
     "Apontar um benefício possível e uma precaução relacionada. ~~ Garantir que o benefício elimina qualquer risco. ~~ Recusar a medida sem examinar suas consequências. ~~ Apresentar uma precaução como prova de que o risco já ocorreu.",
     "El grupo considera un cambio que puede aportar una ventaja y, al mismo tiempo, afectar a otras condiciones de la actividad. La persona responsable evita presentarlo como solución universal. Explica un beneficio posible e identifica una precaución necesaria para no crear otro problema. La evaluación permite decidir si vale la pena probar el cambio y qué observar después. Recomendar una comprobación no significa afirmar que el problema ya haya ocurrido: el mensaje distingue un riesgo de un hecho observado.", """
Comprar con antelación puede ahorrar dinero, [pero] conviene revisar las condiciones de conservación de los alimentos. || Qual precaução acompanha a compra antecipada? || revisar las condiciones de conservación
Compartir libros puede ampliar el acceso, [pero] conviene organizar los turnos de lectura. || Qual precaução facilita o compartilhamento? || organizar los turnos de lectura
Automatizar el envío puede ahorrar tiempo, [pero] conviene comprobar los destinatarios antes de activarlo. || Qual precaução acompanha a automação? || comprobar los destinatarios
Reservar pronto puede ampliar las opciones, [pero] conviene revisar las condiciones de cancelación. || Qual precaução acompanha a reserva antecipada? || revisar las condiciones de cancelación
Ampliar plazas puede aumentar la participación, [pero] conviene comprobar los recursos disponibles. || Qual precaução acompanha a ampliação de vagas? || comprobar los recursos disponibles
""", "Analise uma mudança prática. Explique um benefício possível, um risco e uma precaução coerente com esse risco. Distinga previsão de resultado já observado.")

unit("B2", "Evitar confundir associação e causa", "reading", "2.13. Expresar certeza y evidencia; raciocínio causal",
     "Que duas mudanças ocorram juntas não prova que uma causou a outra. Coincidir con marca simultaneidade ou associação; demonstrar causa exige informação adicional.",
     "Distinguir uma associação observada de uma causa demonstrada. ~~ Afirmar que toda coincidência prova causalidade. ~~ Negar que os dois acontecimentos tenham ocorrido. ~~ Escolher uma causa apenas por preferência pessoal.",
     "Después de un cambio en la organización aparece un resultado favorable. Algunas personas lo atribuyen de inmediato a la medida adoptada. Un análisis más cuidadoso observa que otro factor también cambió durante el mismo periodo. Esto no demuestra que la primera medida fuera inútil; indica que los datos disponibles no aíslan su efecto. Quien comenta el resultado debe expresar esa limitación con claridad e indicar qué sería necesario comparar antes de defender una conclusión causal.", """
La reducción de desperdicio [coincidió] con el nuevo menú y con menos comensales; no sabemos qué factor fue decisivo. || Qual outro fator mudou junto com o menu? || menos comensales
El aumento de lectura [coincidió] con el nuevo horario y con una exposición; no podemos separar sus efectos. || Qual outro evento ocorreu junto com o novo horário? || una exposición
La mejora del resultado [coincidió] con la nueva herramienta y con más personal; falta aislar sus efectos. || Qual outro recurso aumentou? || más personal
El aumento de reservas [coincidió] con la promoción y con un festival; no conocemos el peso de cada factor. || Qual evento pode ter influenciado as reservas? || un festival
La mayor asistencia [coincidió] con el nuevo programa y con la gratuidad; habría que comparar ambas condiciones. || Qual condição mudou além do programa? || la gratuidad
""", "Descreva um resultado que ocorreu junto com duas mudanças. Explique por que ainda não é possível atribuí-lo a uma única causa e proponha uma comparação útil.")

unit("B2", "Estruturar uma apresentação e reconhecer limites", "argument", "2. Expresar opiniones, actitudes y conocimientos; exposição argumentada",
     "Una presentación puede organizarse em proposta, justificativa e limite. Por último permite sinalizar uma conclusão. Reconhecer limites torna o alcance claro; não invalida automaticamente a proposta.",
     "Apresentar uma proposta com justificativa e limite explícito. ~~ Afirmar que a proposta resolve qualquer situação. ~~ Substituir a justificativa por uma crítica pessoal. ~~ Encerrar sem indicar o que se recomenda.",
     "Una presentación breve debe permitir que el público identifique la propuesta, sus razones y las condiciones en que puede funcionar. Quien habla organiza los datos para que la conclusión no quede desligada de la explicación. Al reconocer un límite, evita prometer más de lo que puede sostener. El público puede entonces hacer preguntas pertinentes y comparar la recomendación con sus necesidades, en lugar de depender únicamente de una afirmación general sobre las ventajas de la idea.", """
Propongo planificar el menú para reducir compras innecesarias; [por] último, aclaro que habrá que adaptarlo a la disponibilidad de ingredientes. || A qual condição o plano precisa se adaptar? || la disponibilidad de ingredientes
Propongo alternar géneros para ampliar la lectura; [por] último, aclaro que habrá que adaptar la extensión al tiempo del grupo. || Qual aspecto precisa respeitar o tempo disponível? || la extensión
Propongo documentar tareas para mejorar la coordinación; [por] último, aclaro que habrá que mantener actualizados los acuerdos. || O que precisa continuar atualizado? || los acuerdos
Propongo comparar rutas para evitar transbordos; [por] último, aclaro que habrá que comprobar los horarios reales. || Qual informação precisa ser conferida? || los horarios reales
Propongo ampliar la programación para incluir más intereses; [por] último, aclaro que habrá que confirmar la capacidad de las salas. || Qual capacidade precisa ser confirmada? || la capacidad de las salas
""", "Prepare uma apresentação curta em espanhol. Organize proposta, duas razões, exemplo e limite. Conclua com uma recomendação que respeite esse limite.")

unit("B2", "Integrar análise, negociação e síntese", "cooperation", "4. Influir en el interlocutor; acordo; 1. Dar y pedir información; síntese",
     "Uma síntese para agir distingue decisões, condições e pendências. Uma proposta de consenso ainda precisa de confirmação dos participantes; não atribua acordo a quem não se pronunciou.",
     "Sintetizar um acordo proposto e uma pendência necessária. ~~ Anunciar consenso completo apesar das pendências. ~~ Eliminar o objetivo para encerrar a conversa. ~~ Apresentar uma opinião individual como decisão de todos.",
     "El grupo ya ha comparado beneficios, costes y necesidades de participación. Hay puntos de coincidencia, pero falta una información que impide cerrar la decisión. Una persona resume la propuesta de consenso para comprobar si todos la entienden. La síntesis conserva el objetivo y la condición pendiente, indica la gestión siguiente y deja claro quién debe responder. No se trata de repetir todo el debate, sino de ofrecer una base fiel para actuar. Convertir la propuesta en una decisión definitiva borraría la condición que todavía necesita verificarse.", """
Coincidimos en mantener la comida colectiva [siempre] que se confirme el coste de los ingredientes; Rosa consultará al proveedor. || Qual pendência impede fechar a organização da comida? || el coste de los ingredientes
Coincidimos en mantener la lectura compartida [siempre] que se confirme la disponibilidad de libros; Pablo consultará a la biblioteca. || Qual pendência precisa ser resolvida para a leitura? || la disponibilidad de libros
Coincidimos en mantener el proyecto [siempre] que se confirme el plazo de revisión; Julia hablará con el equipo. || Qual pendência precisa ser confirmada no projeto? || el plazo de revisión
Coincidimos en mantener el viaje [siempre] que se confirme la conexión de regreso; Camilo revisará el itinerario. || Qual pendência impede confirmar a viagem? || la conexión de regreso
Coincidimos en mantener el taller [siempre] que se confirme la accesibilidad de la sala; Inés consultará al centro. || Qual pendência precisa ser confirmada no encontro? || la accesibilidad de la sala
""", "Produza uma síntese de uma decisão coletiva fictícia. Apresente duas perspectivas, um ponto de acordo, uma condição pendente e o próximo passo com responsável definido.")


APPLICATION_EXAMPLES = {'es-a1-01': 'Hola, me llamo Laura. Soy de Brasil. Encantada de conocerte. Hasta luego.',
 'es-a1-02': 'Me llamo Pedro. Soy de Brasil y vivo en Recife.',
 'es-a1-03': 'Necesitamos seis cuadernos y tres lápices para la actividad, por favor.',
 'es-a1-04': 'Hola, Ana. Nos vemos el jueves a las cinco en el parque.',
 'es-a1-05': 'Es una mochila verde y pequeña. Está aquí.',
 'es-a1-06': 'Mi amiga se llama Sara. Vive en Lima y es profesora.',
 'es-a1-07': 'Me gusta el arroz. Me gusta bailar. Me gustan los libros.',
 'es-a1-08': 'El cuaderno está en la mochila, junto al diccionario.',
 'es-a1-09': 'Quiero dos vasos de agua, por favor.',
 'es-a1-10': 'Lucía, trae un cuaderno para la clase, por favor.',
 'es-a1-11': 'Primero abre el libro. Después busca la página diez.',
 'es-a1-12': 'El encuentro es el viernes a las cinco, en la sala Azul.',
 'es-a2-01': 'De lunes a viernes estudio por la mañana. A las ocho tomo el autobús. Por la tarde trabajo en '
             'una tienda y los sábados descanso.',
 'es-a2-02': 'El domingo fui al parque con mi hermana. Caminamos junto al río y después comimos en una '
             'cafetería. Volvimos a casa por la tarde.',
 'es-a2-03': 'La próxima semana voy a visitar a unos amigos. Llegaré el miércoles y llevaré algo de comida. '
             'Tenemos que confirmar la hora antes del martes.',
 'es-a2-04': '—¿Quieres venir al cine el sábado? Podemos ver la película de las seis. —Gracias por '
             'invitarme. Sí, me gustaría ir. Nos vemos en la entrada a las cinco y media.',
 'es-a2-05': 'El tren es más rápido que el autobús, pero cuesta más. Prefiero el autobús porque no tengo '
             'prisa y puedo ahorrar dinero.',
 'es-a2-06': 'Buenas tardes. Quisiera reservar una mesa para cuatro personas el domingo a las dos. ¿Puede '
             'confirmar el número de personas y la hora, por favor?',
 'es-a2-07': 'Hola. El ventilador de mi habitación no funciona y hace mucho calor. ¿Puede ayudarme, por '
             'favor? Estoy en la habitación doce.',
 'es-a2-08': 'Perdona, no entendí bien la hora. ¿Puedes repetirla más despacio? ¿Has dicho que empieza a las '
             'siete y media?',
 'es-a2-09': 'Elijo la visita del parque del sábado a las cuatro. Estoy libre esa tarde. La charla del '
             'domingo es a las once y a esa hora trabajo.',
 'es-a2-10': 'Hola, Elena. No puedo ir a nuestra reunión del viernes porque tengo que trabajar. ¿Podemos '
             'vernos el sábado por la mañana en el mismo café?',
 'es-a2-11': 'Según el aviso del centro, la visita será el martes doce de mayo en el museo municipal. La '
             'entrada está en la calle Norte. Nos vemos allí a las diez.',
 'es-a2-12': 'Primero compramos los materiales. Después ponemos las mesas en la sala. Por último abrimos la '
             'puerta. Tenemos que terminar antes de las cuatro.',
 'es-b1-01': 'El sábado organizamos una comida en el barrio. Primero colocamos las mesas en el patio. '
             'Después llegaron los vecinos y repartimos los platos. Al final recogimos todo entre varias '
             'personas. Aunque empezó a llover, pudimos entrar en la sala y terminar la actividad sin '
             'cancelar nada.',
 'es-b1-02': 'La biblioteca estaba tranquila y algunas personas estaban leyendo. Yo buscaba un libro junto a '
             'la ventana cuando se apagaron las luces. La encargada nos pidió que esperáramos. Unos minutos '
             'después volvió la electricidad y pudimos continuar. Me sorprendió que todos mantuvieran la '
             'calma.',
 'es-b1-03': 'Vamos a empezar la reunión media hora más tarde porque el autobús de varios compañeros sufrió '
             'un retraso. Así podrán participar desde el principio. La hora de terminar no cambia: '
             'reduciremos la pausa para respetar el horario de quienes deben volver al trabajo.',
 'es-b1-04': 'El año pasado ayudé a organizar una exposición en la escuela. Preparé carteles y recibí a las '
             'familias. Esa experiencia puede ser útil ahora para coordinar la entrada al encuentro del '
             'barrio. Ya conozco algunas dificultades y puedo proponer una lista de tareas para evitarlas.',
 'es-b1-05': 'Quiero organizar un intercambio de libros para que más personas puedan leer sin comprar tantos '
             'ejemplares. Voy a pedir permiso para usar una mesa y necesito que cada participante traiga dos '
             'libros. Después podremos anotar los préstamos y decidir cuándo devolverlos.',
 'es-b1-06': 'Me alegró saber que mi amiga había conseguido una beca. Llevaba varios meses preparando los '
             'documentos y estaba preocupada por el resultado. La llamé para felicitarla. Sentí también '
             'alivio porque ahora podrá continuar sus estudios sin trabajar tantas horas durante la semana.',
 'es-b1-07': 'Buenas tardes. Nuestro autobús se ha cancelado y necesitamos llegar antes de las ocho. ¿Sería '
             'posible cambiar los billetes por otro servicio? Podemos salir desde otra estación, pero '
             'debemos mantener el destino. Agradecería que nos indicaran las alternativas y cualquier '
             'diferencia de precio.',
 'es-b1-08': 'Buenas tardes. Reservé una habitación con dos camas, pero la que recibimos solo tiene una. La '
             'confirmación de la reserva indica dos camas. ¿Podrían cambiarnos a una habitación que cumpla '
             'lo acordado? Si no hay ninguna disponible, quisiera conocer otra solución antes de decidir.',
 'es-b1-09': 'Nos faltan sillas para la actividad de mañana. Podríamos pedir prestados algunos bancos a la '
             'escuela, porque está cerca y no tenemos presupuesto para alquilarlos. Necesitaríamos una '
             'persona que los recogiera. ¿Os parece una solución posible o conocéis otra alternativa?',
 'es-b1-10': 'Te recomendaría preparar los documentos la noche anterior, porque así tendrás tiempo para '
             'comprobar que no falta ninguno. Puedes hacer una lista y marcar lo que guardes en la mochila. '
             'No garantiza que todo salga perfecto, pero puede evitar un retraso innecesario al salir.',
 'es-b1-11': 'Para participar hay que inscribirse antes del jueves. Se puede llevar un ordenador propio, '
             'pero no es obligatorio: el centro prestará varios. No hace falta imprimir el programa. Quienes '
             'quieran pueden traer una bebida para la pausa, siempre que la mantengan lejos de los equipos.',
 'es-b1-12': 'Puedo aceptar la reunión del viernes si terminamos antes de las cinco, porque después tengo '
             'otra cita. Si ese horario os sirve, confirmaré la reserva de la sala esta tarde. Si necesitáis '
             'más tiempo, prefiero que busquemos otra fecha antes de cerrar el acuerdo.',
 'es-b1-13': 'Creo que conviene hacer la actividad en el parque porque permite participar a más personas y '
             'no cuesta dinero. Entiendo que algunas prefieran una sala por el ruido o la lluvia. Podemos '
             'consultar el tiempo y tener una alternativa cubierta antes de decidir.',
 'es-b1-14': 'Entiendo que queráis reunir al grupo en vuestro piso: es cómodo y está cerca. Sin embargo, me '
             'preocupa que no haya espacio para todos. Podríamos usar la sala del centro y mantener la misma '
             'hora. Así conservaríamos la idea de encontrarnos sin dejar a nadie fuera.',
 'es-b1-15': 'Prefiero el lugar con entrada sin escaleras porque una compañera usa silla de ruedas. El otro '
             'local es más barato y podría servir para otra reunión con necesidades distintas. En esta '
             'ocasión considero más importante que todas las personas puedan entrar y participar.',
 'es-b1-16': 'Tal vez el mensaje no haya llegado porque la conexión falló. Todavía no lo he confirmado y '
             'también puede haber otra explicación. Voy a llamar a Elena para saber si lo recibió. Hasta '
             'entonces no diré al resto del grupo que ella lo ha rechazado.',
 'es-b1-17': 'El centro cultural abrirá también los domingos a partir del próximo mes. Las actividades serán '
             'de diez a dos y la entrada seguirá siendo gratuita. Esa ampliación del horario es la novedad '
             'principal; los demás datos explican cómo podrá aprovecharla el público.',
 'es-b1-18': 'La sala tiene treinta sillas: podemos contarlas y comprobar el dato. A mí me parece acogedora, '
             'pero eso es una valoración personal. Otra persona puede preferir un espacio distinto sin que '
             'por ello cambie la cantidad de asientos disponibles.',
 'es-b1-19': 'Hola, Marcos. El domingo participamos en un paseo por la costa. Salimos temprano y después '
             'paramos en un pueblo para comer. Me gustó mucho el paisaje, aunque terminamos cansados. La '
             'próxima vez podríamos ir juntos. ¿Cómo te fue en la excursión de tu escuela?',
 'es-b1-20': 'Estimado equipo del centro: les escribo para solicitar información sobre los cursos de '
             'fotografía. Me gustaría saber las fechas, el precio y si es necesario llevar cámara propia. '
             'Estoy disponible por las tardes. Muchas gracias por su atención. Quedo pendiente de su '
             'respuesta. Un saludo, Alicia.',
 'es-b1-21': 'Para empezar, hay que comprobar que la caja contenga todos los materiales de la lista. Después '
             'se reparten entre las mesas. No se debe abrir la sala hasta terminar ambas tareas. Esta '
             'información procede de las instrucciones de la coordinadora; no añade ninguna tarea nueva.',
 'es-b1-22': 'Luis informó de que la visita empieza a las diez y de que debemos llevar la entrada impresa. '
             'Esa es la información que recibimos de él. Por mi parte, sugiero llegar unos minutos antes '
             'para encontrarnos, pero esa recomendación no forma parte de su mensaje.',
 'es-b1-23': 'Propongo que Carla compre los materiales mientras David prepara las mesas. Yo recibiré a las '
             'personas en la entrada. Antes de abrir revisaremos juntos que todo esté listo. Si alguien no '
             'puede completar su parte, deberá avisar al grupo para que podamos ayudarnos.',
 'es-b1-24': 'Propongo preparar una merienda en el patio porque así podemos conversar sin pagar una sala. '
             'Cada persona traería algo sencillo y necesitaríamos dos mesas. Yo consultaré mañana si el '
             'patio está disponible. Cuando tenga la respuesta, enviaremos un mensaje para confirmar el día '
             'y repartir las tareas.',
 'es-b2-01': 'Defiendo que el centro reserve algunas plazas para quienes no pueden confirmar con mucha '
             'antelación. Esto facilitaría la participación de personas con horarios variables. En el último '
             'encuentro, por ejemplo, la lista de espera permitió incorporar a dos asistentes cuando '
             'quedaron puestos libres. Ese caso muestra que la medida puede ser útil, pero no demuestra que '
             'debamos reservar la misma cantidad en todas las actividades. Propongo empezar con un cupo '
             'pequeño y revisar su uso.',
 'es-b2-02': 'Los datos muestran que se registraron cien personas, pero solo conocemos la asistencia de '
             'sesenta. Por tanto, podemos describir el alcance de la inscripción; no podemos afirmar que '
             'cien personas completaran la actividad. Para valorar la continuidad necesitaríamos saber quién '
             'asistió a cada sesión y con qué criterio se considera terminada. Una conclusión sobre '
             'satisfacción exigiría además una consulta distinta. La cifra disponible es útil siempre que se '
             'mantenga clara la pregunta que responde.',
 'es-b2-03': 'La sala grande permite reunir a más participantes y facilita una actividad conjunta, aunque '
             'cuesta más y exige mayor coordinación. La pequeña resulta económica y favorece la atención '
             'individual, pero deja fuera a parte de quienes quieren asistir. Recomiendo comenzar en la sala '
             'pequeña con dos turnos si el equipo puede atender ambos. Esta opción conserva el presupuesto y '
             'amplía el acceso; dejaría de ser adecuada si las personas solo pudieran venir a una misma '
             'hora.',
 'es-b2-04': 'Es cierto que trasladar la actividad al sábado permitiría venir a quienes trabajan de lunes a '
             'viernes. No obstante, algunas personas tienen responsabilidades familiares ese día y quedarían '
             'excluidas. Esa limitación puede cambiar la decisión, aunque no invalida la ventaja inicial. '
             'Antes de confirmar el traslado, propongo consultar la disponibilidad del grupo y considerar '
             'dos fechas. Así responderíamos al problema concreto sin convertir una objeción razonable en un '
             'rechazo a la propuesta completa.',
 'es-b2-05': 'Las primeras respuestas sugieren que existe interés por el curso, porque varias personas '
             'pidieron información adicional. Sin embargo, aún no sabemos cuántas podrán asistir en el '
             'horario propuesto ni si aceptarán el precio. Considero probable que formemos un grupo, pero '
             'sería prematuro garantizarlo. Enviaremos una consulta con esas condiciones y fijaremos una '
             'fecha para confirmar las plazas. Hasta entonces, comunicaremos que la apertura está pendiente '
             'de un número suficiente de inscripciones.',
 'es-b2-06': 'Si dispusiéramos de una sala más amplia, podríamos admitir a todo el grupo en un solo turno y '
             'evitar repetir la actividad. Actualmente tenemos un límite de veinte personas, por lo que '
             'mantendremos dos horarios. El escenario hipotético ayuda a valorar una posible mejora, pero no '
             'anuncia que el centro vaya a conseguir otro local. Antes de solicitarlo, tendríamos que '
             'comparar el coste adicional con la cantidad real de participantes que lo necesitarían.',
 'es-b2-07': 'Aunque preparar materiales accesibles requiere trabajo adicional, considero conveniente '
             'mantener el taller porque permite participar a personas que de otro modo quedarían fuera. El '
             'esfuerzo es una dificultad real y no conviene ocultarlo. Para reducirlo, propongo reutilizar '
             'formatos que ya hayan funcionado y repartir la revisión entre varias personas. La continuidad '
             'no significa aceptar cualquier coste: después del primer encuentro deberíamos comprobar el '
             'tiempo empleado y ajustar la organización si fuera necesario.',
 'es-b2-08': 'Estamos montando una exposición y necesito revisar los textos antes de imprimirlos. Le '
             'pregunto a una compañera: «¿Te importaría comprobar los nombres esta tarde?». No busco saber '
             'si le molesta leer en general, sino pedirle esa acción concreta. Podría responder: «Claro, te '
             'los envío revisados a las seis» o «Hoy no puedo, pero puedo mirarlos mañana por la mañana». '
             'Ambas respuestas atienden al pedido; la segunda ofrece una alternativa sin fingir '
             'disponibilidad.',
 'es-b2-09': 'El registro muestra que las inscripciones pasaron de veinte a treinta después de difundirse el '
             'anuncio. Ese aumento es el dato observado. Mi hipótesis es que la difusión contribuyó, pero '
             'también cambiamos el horario durante ese periodo. Para investigar la explicación '
             'necesitaríamos comparar consultas e inscripciones antes y después de cada cambio, o examinar '
             'grupos en condiciones similares. Presentaría la hipótesis como provisional y evitaría escribir '
             'que el anuncio fue la única causa del aumento.',
 'es-b2-10': 'Marta propone ampliar el grupo para que más personas puedan participar. Daniel prefiere '
             'mantenerlo pequeño porque considera prioritaria la atención individual. Ambos quieren que la '
             'actividad funcione y que el equipo pueda acompañar a quienes asisten. Coinciden en revisar los '
             'recursos disponibles antes de decidir, pero todavía no han acordado el número de plazas. Mi '
             'síntesis conserva sus criterios distintos; no sería fiel afirmar que Daniel rechaza el acceso '
             'o que Marta considera innecesario el acompañamiento.',
 'es-b2-11': 'En un grupo de veinte personas que participó en dos talleres gratuitos aumentó la asistencia '
             'al segundo encuentro. Esa es la observación del informe. El resultado se obtuvo con '
             'actividades gratuitas y un grupo concreto; no permite asegurar que ocurra lo mismo en cursos '
             'de pago o durante un año completo. Aprovecharía el dato para diseñar una prueba más extensa, '
             'registrando también abandonos y motivos de participación. Reconocer ese límite no elimina el '
             'valor de lo observado.',
 'es-b2-12': 'El primer texto informa de que se inscribieron veinticuatro personas; el segundo señala que '
             'dieciséis asistieron al encuentro. Ambos describen la misma actividad, pero distinguen '
             'registro y asistencia efectiva. Los datos son complementarios y no constituyen por sí solos '
             'una contradicción. Podemos afirmar que hubo menos asistentes que inscritos. Para explicar la '
             'diferencia necesitaríamos preguntar por las ausencias; no sería correcto deducir '
             'automáticamente falta de interés o problemas de organización.',
 'es-b2-13': 'Estimado equipo del centro: les agradecería que confirmaran antes del viernes el aforo de la '
             'sala y la disponibilidad de acceso sin escaleras. Necesitamos esos datos para distribuir las '
             'plazas y comunicar condiciones exactas a los participantes. Si no pueden responder dentro de '
             'ese plazo, les ruego que indiquen una fecha aproximada. Mientras esperamos su confirmación, '
             'mantendremos la reserva como provisional y no anunciaremos la apertura de inscripciones. '
             'Muchas gracias por su colaboración. Atentamente, Inés Romero.',
 'es-b2-14': 'Lamentamos que el equipo entregado no coincida con el modelo confirmado en su reserva. Podemos '
             'facilitarle uno equivalente esta tarde o devolverle el importe del alquiler si esa alternativa '
             'no le sirve. Estamos revisando cómo se produjo el cambio y le informaremos mañana antes de las '
             'doce. Para solicitar la sustitución, responda a este mensaje indicando dónde debemos '
             'entregarla. Comprendemos las molestias ocasionadas y evitaremos dar por resuelto el asunto '
             'hasta conocer si la medida responde a su necesidad.',
 'es-b2-15': 'Buenos días, equipo. Estamos preparando la actividad del próximo martes y necesitamos cerrar '
             'la distribución de materiales. Por favor, enviadme antes del viernes una lista con las '
             'cantidades y cualquier recurso que falte. Ese plazo nos permitirá comprobar el inventario y '
             'buscar alternativas. Si todavía no tenéis un dato, indicad qué queda pendiente y cuándo '
             'podréis confirmarlo. No hace falta repetir los acuerdos anteriores; basta con responder a esos '
             'puntos. Gracias por vuestra colaboración.',
 'es-b2-16': 'A una amiga: «Hola, Ana. ¿Puedes enviarme el programa cuando tengas un momento? Quiero elegir '
             'a qué charla ir. ¡Gracias!». A una institución: «Estimado equipo: les agradecería que me '
             'enviaran el programa actualizado del encuentro para organizar mi participación. Si aún no está '
             'disponible, ¿podrían indicarme cuándo prevén publicarlo? Muchas gracias por su atención. Un '
             'saludo». Las dos versiones solicitan el mismo documento; cambian el tratamiento y la '
             'formulación para adecuarse a la relación con el destinatario.',
 'es-b2-17': 'La propuesta presenta actividades variadas y ofrece varias formas de participar, lo que '
             'considero un punto fuerte. Sin embargo, el horario no incluye pausas entre las sesiones; esto '
             'puede dificultar que los asistentes cambien de sala o descansen. Sugiero añadir diez minutos '
             'después de cada bloque y comprobar si así se mantiene la duración prevista. Mi comentario se '
             'dirige a un aspecto revisable del programa y a su efecto práctico, sin atribuir falta de '
             'capacidad a quienes lo prepararon.',
 'es-b2-18': 'Podemos aceptar el cambio de fecha y adaptar el orden de las actividades, siempre que se '
             'mantenga una sala accesible sin escaleras. Para nuestro grupo, ese requisito es esencial '
             'porque todos deben poder entrar. Estamos dispuestos a revisar la hora de comienzo si facilita '
             'conseguir el espacio. Propongo que cada parte compruebe su disponibilidad y que confirmemos '
             'por escrito la opción elegida antes del jueves. Hasta recibir ambas respuestas, el acuerdo '
             'seguirá siendo provisional.',
 'es-b2-19': 'Clara dijo que aceptaría trasladar el encuentro al sábado siempre que se mantuviera la '
             'posibilidad de participar a distancia. Esa condición forma parte de su aceptación, de modo que '
             'no podemos comunicar al grupo que confirmó sin reservas. Primero debemos comprobar el recurso '
             'técnico. Por mi parte, considero útil probar la conexión el día anterior; esa recomendación es '
             'mía y no debe atribuirse a Clara. Cuando tengamos la información pendiente, podremos pedirle '
             'una confirmación definitiva.',
 'es-b2-20': 'El aviso indica que la sala tiene un aforo máximo de cuarenta personas. Esto significa que no '
             'pueden entrar más de cuarenta a la vez; no se refiere a la cantidad total de inscripciones '
             'durante toda la semana. Antes de acudir conviene comprobar si hace falta reservar y si quedan '
             'plazas en el turno elegido. El aviso no informa de esas dos condiciones, por lo que sería '
             'mejor preguntarlas al centro en vez de dar por hecho que la entrada está garantizada.',
 'es-b2-21': 'Ampliar las plazas podría permitir que participara más gente, pero también aumentaría la '
             'necesidad de materiales y acompañamiento. Recomiendo comprobar esos recursos antes de anunciar '
             'el cambio y fijar un máximo compatible con el equipo disponible. El beneficio y el riesgo son '
             'posibilidades que debemos observar, no resultados ya demostrados. Si hacemos una prueba, '
             'registraremos asistencia, tiempos de espera y dificultades para decidir después si conviene '
             'mantener la ampliación o revisar la organización.',
 'es-b2-22': 'La asistencia aumentó al mismo tiempo que se cambió el programa y se eliminó el precio de '
             'entrada. No podemos atribuir el aumento únicamente al nuevo programa porque las dos '
             'condiciones variaron juntas. Esto tampoco demuestra que el programa no influyera. Sería útil '
             'comparar actividades de contenido parecido con distintos precios, o mantener el precio '
             'mientras se prueba otro programa. Cualquier conclusión debería reconocer además diferencias de '
             'horario, público y difusión que pudieran afectar al resultado.',
 'es-b2-23': 'Propongo ampliar la programación del centro para incluir más intereses. Una razón es que las '
             'personas tendrán más oportunidades de encontrar una actividad relevante; otra es que podremos '
             'conectar grupos que ahora participan por separado. Por ejemplo, un encuentro de lectura con '
             'fotografía permitiría colaborar a ambos talleres. Este ejemplo ilustra una posibilidad, pero '
             'no garantiza mayor asistencia. Recomiendo una prueba pequeña y consultar antes la capacidad de '
             'las salas y la disponibilidad del equipo.',
 'es-b2-24': 'Marta considera importante ampliar las plazas para mejorar el acceso; Bruno teme que eso '
             'reduzca el acompañamiento individual. Ambos coinciden en mantener la actividad y revisar si '
             'hay recursos suficientes. La propuesta provisional es abrir un segundo turno, siempre que el '
             'centro confirme otra persona de apoyo. Inés consultará esa disponibilidad y responderá el '
             'jueves. Todavía no hay una decisión definitiva: debemos comunicar la propuesta y su condición, '
             'sin convertir el acuerdo sobre el objetivo en aprobación de todos los detalles.'}

APPLICATION_INPUTS = {'es-a1-12': 'Aviso fictício: «El encuentro es el viernes a las cinco, en la sala Azul».',
 'es-a2-09': 'Avisos fictícios: «Visita al parque: sábado a las cuatro»; «Charla: domingo a las once». Você '
             'está livre no sábado à tarde e trabalha no domingo de manhã.',
 'es-a2-11': 'Aviso fictício do centro: «La visita será el martes doce de mayo en el museo municipal. '
             'Entrada por la calle Norte. Nos vemos a las diez».',
 'es-b1-21': 'Instruções fictícias da coordenadora: «Primero comprobad que la caja contiene todos los '
             'materiales de la lista. Después repartidlos entre las mesas. No abráis la sala hasta '
             'terminar».',
 'es-b1-22': 'Mensagem fictícia de Luis: «La visita empieza a las diez. Hay que llevar la entrada impresa».',
 'es-b2-02': 'Dados fictícios de uma atividade: cem inscrições; dados de presença disponíveis para sessenta '
             'pessoas; sem informação sobre conclusão ou satisfação.',
 'es-b2-09': 'Registro fictício: vinte inscrições antes de um anúncio e trinta depois; o horário da '
             'atividade também mudou no mesmo período.',
 'es-b2-10': 'Fontes fictícias: Marta quer ampliar as vagas para melhorar o acesso; Daniel prioriza '
             'acompanhamento individual em grupos pequenos. Ambos querem revisar os recursos antes de '
             'decidir.',
 'es-b2-11': 'Relatório fictício: vinte participantes, dois encontros gratuitos; a assistência foi maior no '
             'segundo encontro. Não foram observados cursos pagos ou períodos mais longos.',
 'es-b2-12': 'Fontes fictícias sobre o mesmo encontro: texto A registra vinte e quatro inscrições; texto B '
             'registra dezesseis participantes presentes.',
 'es-b2-19': 'Mensagem fictícia de Clara: «Aceptaría trasladar el encuentro al sábado siempre que se '
             'mantenga la posibilidad de participar a distancia».',
 'es-b2-20': 'Aviso fictício: «Sala con aforo máximo de cuarenta personas». O aviso não informa as regras de '
             'reserva nem a disponibilidade por turno.',
 'es-b2-22': 'Situação fictícia: a presença aumentou quando ocorreram simultaneamente duas mudanças — novo '
             'programa e gratuidade. Não há comparação que isole seus efeitos.',
 'es-b2-24': 'Perspectivas fictícias: Marta propõe ampliar as vagas; Bruno teme perda de acompanhamento. '
             'Ambos aceitam avaliar um segundo turno se houver uma pessoa de apoio; Inés verificará isso até '
             'quinta-feira.'}

B2_INTERPRETATIONS = dict(zip([seed["title"] for seed in UNITS if seed["level"] == "B2"], [('O que o exemplo permite concluir?', 'Ele ilustra uma possibilidade favorável, sem demonstrar que funcione sempre.', 'Ele comprova que todas as atividades devem usar a mesma regra.', 'Ele substitui a necessidade de explicar o critério da proposta.', 'Ele mostra que a proposta já foi adotada definitivamente.'), ('Qual conclusão respeita os limites dos dados?', 'É necessário distinguir o que foi medido do resultado que se quer avaliar.', 'Uma cifra exata permite concluir qualquer resultado favorável.', 'A ausência de uma medida demonstra que o resultado foi negativo.', 'Quantidade de oferta e utilização efetiva são a mesma informação.'), ('Qual atitude é coerente com a comparação?', 'Ponderar o benefício e a condição que pode limitar a escolha.', 'Escolher a opção com uma vantagem sem considerar os demais fatores.', 'Tratar qualquer limitação como prova de que o objetivo é impossível.', 'Concluir que prioridades distintas impedem toda decisão conjunta.'), ('Como deve ser interpretada a ressalva?', 'Ela reconhece uma razão válida e acrescenta uma condição relevante.', 'Ela rejeita a competência pessoal de quem fez a proposta.', 'Ela demonstra que a vantagem inicial nunca existiu.', 'Ela encerra o diálogo sem permitir ajustes.'), ('O que se deve preservar ao transmitir a conclusão?', 'O grau de segurança e a informação que ainda precisa ser confirmada.', 'Somente a parte favorável, eliminando toda reserva.', 'Uma promessa definitiva que não aparece na fonte.', 'A afirmação de que nenhum dado é conhecido.'), ('Qual leitura distingue hipótese de situação atual?', 'A consequência imaginada depende de uma condição ainda não disponível.', 'A condição imaginada já foi confirmada como realidade.', 'A frase anuncia um compromisso de execução imediata.', 'A exploração de cenários garante o resultado previsto.'), ('Qual relação a concessão estabelece?', 'Reconhece uma dificuldade e explica por que ainda se mantém a proposta.', 'Afirma que a dificuldade foi inventada pelos participantes.', 'Conclui que qualquer custo adicional deve ser aceito.', 'Anula o objetivo sem examinar os benefícios.'), ('Por que a pergunta funciona como pedido?', 'No contexto compartilhado, pretende obter uma ação concreta do interlocutor.', 'É apenas uma pesquisa geral sobre a capacidade de alguém.', 'Confirma que o interlocutor já realizou a ação.', 'Dispensa qualquer resposta prática da pessoa que escuta.'), ('Qual resumo é fiel à situação?', 'Há uma observação registrada e uma explicação que ainda precisa ser investigada.', 'A explicação proposta já foi demonstrada como causa única.', 'Como a causa é incerta, a observação não ocorreu.', 'Qualquer interpretação razoável equivale a um dado registrado.'), ('Qual cuidado deve orientar a síntese?', 'Preservar quem defende cada critério, sem acrescentar consenso inexistente.', 'Transformar a preferência do mediador na opinião das duas pessoas.', 'Eliminar diferenças para afirmar que já houve decisão.', 'Atribuir à pessoa que discorda falta de interesse pelo objetivo.'), ('Como o relatório pode ser utilizado com precisão?', 'Situando a observação nas condições examinadas e indicando o que falta testar.', 'Generalizando imediatamente para qualquer público e duração.', 'Tratando o resultado favorável como garantia permanente.', 'Descartando o resultado apenas porque ele tem limites.'), ('A diferença entre as fontes indica necessariamente contradição?', 'Não; elas podem medir aspectos complementares da mesma atividade.', 'Sim; dois números distintos sempre se excluem.', 'Sim; a fonte com menos participantes deve estar errada.', 'Não; por isso é possível fundir os números sem identificar o que medem.'), ('Qual resposta a solicitação formal procura obter?', 'Uma confirmação específica que permita resolver uma decisão ainda pendente.', 'O reconhecimento de um acordo que a entidade já confirmou.', 'A aprovação irrestrita de toda a programação.', 'A aceitação de um prazo sem possibilidade de outra resposta.'), ('O que torna a resposta à reclamação útil?', 'Distinguir uma medida disponível daquilo que ainda precisa ser verificado.', 'Usar uma fórmula de desculpa no lugar de uma providência concreta.', 'Inventar uma causa para eliminar a incerteza.', 'Declarar o problema resolvido antes da resposta do destinatário.'), ('Por que o prazo deve aparecer claramente?', 'Porque permite preparar a atividade e não se confunde com a data de sua realização.', 'Porque substitui a explicação do que precisa ser enviado.', 'Porque demonstra que todas as respostas já chegaram.', 'Porque torna desnecessário comunicar qualquer dificuldade.'), ('Qual mudança preserva o conteúdo do pedido?', 'Adaptar o tratamento à relação com o destinatário sem mudar o objeto solicitado.', 'Trocar o documento pedido para tornar o texto mais formal.', 'Misturar formas de tratamento de qualquer variedade sem coerência.', 'Eliminar a finalidade para que o destinatário tenha de adivinhá-la.'), ('Qual característica torna a crítica construtiva?', 'Ela relaciona um aspecto revisável ao efeito prático e sugere uma melhoria.', 'Ela atribui incompetência a quem preparou o material.', 'Ela evita identificar o que deve ser alterado.', 'Ela apresenta preferência pessoal como regra impossível de discutir.'), ('Qual conclusão respeita a negociação?', 'Há flexibilidade em um detalhe, condicionada à preservação de um requisito.', 'A parte aceitou qualquer mudança sem condições.', 'O requisito essencial já foi retirado da proposta.', 'A disposição para negociar equivale a um acordo definitivo.'), ('O que seria infiel ao relato da posição?', 'Transmitir a aceitação eliminando a condição que fazia parte dela.', 'Identificar a pessoa que forneceu a informação.', 'Separar um comentário próprio da fala recebida.', 'Explicar ao grupo que ainda há um requisito pendente.'), ('Qual explicação cumpre a função de mediação?', 'Reformular o termo sem alterar sua consequência prática nem inventar condições.', 'Repetir o termo desconhecido sem explicar seu uso.', 'Substituir o aviso por uma preferência pessoal.', 'Acrescentar garantias que a fonte não fornece.'), ('Como interpretar a precaução recomendada?', 'Ela responde a um risco possível, sem afirmar que o problema já ocorreu.', 'Ela prova que a mudança já causou o problema.', 'Ela elimina qualquer benefício possível.', 'Ela garante que não haverá nenhuma dificuldade.'), ('Qual conclusão causal é justificada?', 'As mudanças simultâneas não permitem atribuir o resultado a um único fator.', 'A primeira mudança mencionada é necessariamente a causa.', 'A falta de causa isolada prova ausência de qualquer efeito.', 'A preferência do observador decide qual fator foi responsável.'), ('Por que reconhecer o limite fortalece a apresentação?', 'Porque ajusta a recomendação às condições em que ela pode funcionar.', 'Porque substitui a necessidade de apresentar razões.', 'Porque promete que a proposta funciona em qualquer situação.', 'Porque impede o público de formular perguntas.'), ('Qual síntese permite agir sem alterar o acordo?', 'Conservar objetivo, condição pendente, responsável e próximo passo.', 'Apresentar como definitiva uma proposta ainda condicionada.', 'Apagar a perspectiva discordante para simplificar.', 'Repetir toda a discussão sem identificar a providência necessária.')]))


def options(answer, alternatives, position):
    wrong = list(dict.fromkeys(x for x in alternatives if x.casefold() != answer.casefold()))[:3]
    assert len(wrong) == 3, (answer, alternatives)
    wrong.insert(position, answer)
    return wrong


def situation(seed, index):
    marked, question, answer = seed["cases"][index]
    target = re.search(r"\[([^\[\]]+)\]", marked).group(1)
    phrase = marked.replace("[", "").replace("]", "")
    if seed["level"] in ("A1", "A2"):
        passage = phrase
    else:
        # The surrounding paragraph supplies discourse context, not a translation.
        passage = seed["background"] + " " + phrase
    return marked, target, phrase, question, answer, passage


def make_item(seed, index, kind, serial):
    marked, target, phrase, question, answer, passage = situation(seed, index)
    correct = serial % 4
    base = {"kind": kind, "context": CONTEXTS[index], "locale": LOCALES[index],
            "explanation": seed["rule"] + "\nObjetivo: " + seed["objective"]}
    if kind == "CHOICE":
        if seed["level"] == "B2" and serial % 2 == 0:
            interpretation = B2_INTERPRETATIONS[seed["title"]]
            base.update(prompt="Leia a situação em espanhol.\n" + passage + "\n" + interpretation[0],
                        reference=interpretation[1], accepted=[interpretation[1]],
                        options=options(interpretation[1], interpretation[2:], correct), correctIndex=correct)
            return base
        base.update(prompt="Leia a situação em espanhol.\n" + passage + "\n" + question,
                    reference=answer, accepted=[answer],
                    options=options(answer, [case[2] for case in seed["cases"]], correct), correctIndex=correct)
    elif kind == "LISTEN":
        intents = seed["intent"].split(" ~~ ")
        answer_intent = intents[0]
        distractors = intents[1:] if len(intents) == 4 else ["Pedir que alguém repita uma informação.", "Expressar desacordo com uma proposta.", "Convidar alguém para uma atividade."]
        base.update(prompt="Situação: " + CONTEXTS[index] + ". Ouça. Qual alternativa descreve a intenção comunicativa principal?",
                    reference=passage, speakText=passage, accepted=[answer_intent],
                    options=options(answer_intent, distractors, correct), correctIndex=correct)
    elif kind == "GAP":
        base.update(prompt="Complete com UMA expressão do banco, preservando a concordância e o sentido. Pista de informação: " + answer + ". Banco: " + " · ".join(dict.fromkeys(re.search(r"\[([^\[\]]+)\]", case[0]).group(1) for case in seed["cases"])) + "\n" + re.sub(r"\[[^\[\]]+\]", "____", marked),
                    reference=phrase, accepted=[target])
    elif kind == "TEXT":
        base.update(prompt="Copie do texto apenas a expressão em espanhol que contém a informação solicitada. Não acrescente outras informações.\n" + passage + "\n" + question,
                    reference=answer, accepted=[answer])
    else:
        base.update(prompt="Repita a frase em espanhol. Confira a transcrição antes de confirmar.\n" + phrase,
                    reference=phrase, speakText=phrase, accepted=[phrase])
    return base


def build():
    counts = Counter()
    units = []
    for seed in UNITS:
        level = seed["level"]
        counts[level] += 1
        uid = f"es-{level.lower()}-{counts[level]:02d}"
        lessons = []
        kinds = ["CHOICE", "LISTEN", "GAP", "TEXT", "SPEAK"]
        for lesson in range(4):
            lessons.append({"items": [make_item(seed, (lesson + j) % 4, kind, lesson * 5 + j)
                                      for j, kind in enumerate(kinds)]})
        checkpoint = [make_item(seed, 4, kind, 20 + j) for j, kind in enumerate(kinds)]
        example = APPLICATION_EXAMPLES[uid]
        unit = {"id": uid, "language": "es", "level": level, "title": seed["title"],
                "description": seed["objective"] + "\n" + seed["rule"], "objective": seed["objective"],
                "references": [{"sourceId": "CEFR-2020", "locator": SCALE[seed["scale"]] + f"; faixa {level}; associação editorial à ação descrita no objetivo"},
                               {"sourceId": "PCIC-2006", "locator": f"Inventário {'A1-A2' if level.startswith('A') else 'B1-B2'}; coluna {level}; " + seed["pcic"]}],
                "contexts": CONTEXTS, "lessons": lessons, "checkpoint": checkpoint,
                "application": {"prompt": seed["application"] + "\n" + APPLICATION_INPUTS.get(uid, "Você pode criar uma situação fictícia usando vocabulário já estudado.") + "\nEscolha um contexto familiar. Planeje, escreva ou fale, confira o exemplo e avalie cada critério. O modelo ilustra uma possibilidade; não precisa ser copiado.",
                                "example": example,
                                "rubric": ["Realizei a ação comunicativa solicitada.", "Preservei as informações necessárias ao objetivo.", "Organizei a mensagem de modo compreensível para o destinatário.", "Usei formas e registro adequados à situação; identifiquei o que preciso revisar."],
                                "modality": "SPEECH" if counts[level] % 3 == 0 else "TEXT", "locale": "es-ES"}}
        units.append(unit)
    return {"version": 1, "language": "es", "sources": SOURCES, "units": units}


def validate(course):
    assert Counter(unit["level"] for unit in course["units"]) == {"A1": 12, "A2": 12, "B1": 24, "B2": 24}
    assert len(APPLICATION_EXAMPLES) == 72
    for unit in course["units"]:
        assert len(unit["lessons"]) == 4
        practice = [i for lesson in unit["lessons"] for i in lesson["items"]]
        assert len(practice) == 20 and len(unit["checkpoint"]) == 5
        assert len(unit["application"]["rubric"]) == 4
        assert unit["application"]["example"] and unit["references"]
        assert unit["application"]["example"] != unit["checkpoint"][0]["reference"]
        for lesson in unit["lessons"]:
            assert len({i["context"] for i in lesson["items"]}) >= 2
        assert not {i["prompt"] for i in practice} & {i["prompt"] for i in unit["checkpoint"]}, unit["id"]
        for item in practice + unit["checkpoint"]:
            assert item["reference"] and item["accepted"]
            if item["kind"] in ("LISTEN", "SPEAK"):
                assert item["speakText"] == item["reference"]
                assert not re.search(r"[ãõç]|\b(?:não|também|pessoa|informações|organização|Duas)\b", item["speakText"]), unit["id"]
            assert not re.search(r"[ãõç]|\b(?:não|também|pessoa)\b", unit["application"]["example"]), unit["id"]
            if item["kind"] in ("CHOICE", "LISTEN"):
                assert len(set(item["options"])) == 4
                assert item["options"][item["correctIndex"]] in item["accepted"]


if __name__ == "__main__":
    course = build()
    validate(course)
    output = ROOT / "legacy/android/app/src/main/assets/course/spanish_a1_b2.json"
    output.write_text(json.dumps(course, ensure_ascii=False, indent=2) + "\n")
    print(f"{len(course['units'])} unidades; {len(course['units']) * 25} atividades; {len(course['units'])} tarefas abertas")
