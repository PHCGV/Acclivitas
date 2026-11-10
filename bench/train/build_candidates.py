"""Authored curriculum blueprint, fixed before any fine-tuning. No human golds."""
import json
from pathlib import Path

# Each row defines a source utterance, not a substitution of names in another partition.
# All judgments below are proposals; the workbench hides them before human review.
VALIDATION = [
('contracoes','profissão e novo local de trabalho','I am a baker at the new market.',"I'm a baker at the new market.","I'm a baker.","I'm a driver at the new market."),
('contracoes','pessoa e conclusão do relatório','They have finished the report for Monday.',"They've finished the report for Monday.",'They have finished the report.',"They haven't finished the report for Monday."),
('contracoes','ação e posição fora do cinema','We are waiting outside the cinema.',"We're waiting outside the cinema.",'We are waiting.',"We're waiting inside the cinema."),
('contracoes','local da chave e possibilidade futura','You will find your key under the sofa.',"You'll find your key under the sofa.",'You will find your key.','You will find your key on the table.'),
('parafrases_registro','compra e apartamento pequeno na cidade','They bought a small apartment in town.','They purchased a small apartment in town.','They bought a small apartment.','They sold a small apartment in town.'),
('parafrases_registro','pedido de fala lenta e situação da entrevista','Please speak slowly during the interview.','Could you speak slowly during the interview?','Please speak slowly.','Please speak quickly during the interview.'),
('parafrases_registro','pessoa, ocupação e período desta tarde','Our manager is very busy this afternoon.','Our manager is extremely busy this afternoon.','Our manager is very busy.','Our manager is free this afternoon.'),
('parafrases_registro','comparação de preço entre bolsa e mala','This bag costs less than that suitcase.','This bag is cheaper than that suitcase.','This bag is cheaper.','This bag costs more than that suitcase.'),
('negacao','negação sobre dirigir e afirmação sobre a irmã',"I never drive, but my sister drives.",'I do not drive at all, but my sister does.','I never drive.','I drive, but my sister never drives.'),
('negacao','ausência de elevador e existência de escadas','There is no lift, but there are stairs.','There is not a lift, but there are stairs.','There is no lift.','There is a lift, but there are no stairs.'),
('negacao','preferência negativa por sopa e positiva por arroz',"He doesn't like soup, but he likes rice.",'He does not like soup, but he likes rice.',"He doesn't like soup.","He likes soup, but he doesn't like rice."),
('quantidade_pessoa','quatro envelopes e destinatário no escritório','Bring four envelopes to the office.','Take 4 envelopes to the office.','Bring four envelopes.','Bring five envelopes to the office.'),
('quantidade_pessoa','a pessoa que prepara o almoço e o horário','Lia makes lunch at noon.','At noon, Lia prepares lunch.','Lia makes lunch.','Leo makes lunch at noon.'),
('quantidade_pessoa','duas bicicletas e sua cor amarela','We own two yellow bicycles.','We have 2 yellow bicycles.','We own two bicycles.','We own three yellow bicycles.'),
('tempo_ordem','passeio passado e domingo passado','We walked by the river last Sunday.','Last Sunday, we walked by the river.','We walked by the river.','We will walk by the river next Sunday.'),
('tempo_ordem','ação em curso e chegada do pai','I was drawing when Dad arrived.','When Dad arrived, I was drawing.','I was drawing.','I will draw when Dad arrives.'),
('tempo_ordem','previsão sobre calor e dia de amanhã','It will be hot tomorrow.','Tomorrow, it will be hot.','It will be hot.','It was hot yesterday.'),
('omissao_forma','local e horário de entrega','Leave the parcel at reception before five.','Before five, leave the parcel at reception.','Leave the parcel at reception.','Leave the parcel at reception after six.'),
('omissao_forma','intenção e horário; escrever I am por extenso','I am going to leave at eight.','At eight, I am going to leave.',"I'm going to leave at eight.",'I am not going to leave at eight.'),
('omissao_forma','ambos os documentos pedidos','Please bring your passport and your ticket.','Please bring both your ticket and your passport.','Please bring your passport.','Please leave your passport and your ticket at home.'),
]
TRAIN = [
('contracoes','estado de prontidão e exame','I am ready for the science exam.',"I'm ready for the science exam.","I'm ready.","I'm not ready for the science exam."),
('contracoes','pessoa e recebimento da encomenda','We have received the parcel from Lisbon.',"We've received the parcel from Lisbon.",'We have received the parcel.',"We haven't received the parcel from Lisbon."),
('contracoes','possibilidade negativa e objeto para carregar','I cannot carry this heavy box.',"I can't carry this heavy box.",'I cannot carry this box.','I can carry this heavy box.'),
('contracoes','dia da reserva e pessoa que a fará','They will book a room on Tuesday.',"They'll book a room on Tuesday.",'They will book a room.',"They won't book a room on Tuesday."),
('parafrases_registro','preferência pela jaqueta azul','I would like the blue jacket, please.',"I'd like the blue jacket, please.",'I would like a jacket, please.','I would like the green jacket, please.'),
('parafrases_registro','localização próxima da farmácia','The hotel is close to the pharmacy.','The hotel is near the pharmacy.','The hotel is close.','The hotel is far from the pharmacy.'),
('parafrases_registro','idade e nome da criança','My son Bruno is six years old.','Bruno, my son, is six.','My son Bruno is a child.','My son Bruno is sixteen years old.'),
('parafrases_registro','pedido da conta e mesa indicada','Could we have the bill for table seven?','Can we have the bill for table 7?','Could we have the bill?','Could we have the bill for table nine?'),
('negacao','ausência de açúcar e presença de leite','There is no sugar, but there is milk.','There is not any sugar, but there is milk.','There is no sugar.','There is sugar, but there is no milk.'),
('negacao','animais que a pessoa tem e não tem',"I don't have a cat, but I have a dog.",'I do not have a cat, but I have a dog.',"I don't have a cat.","I have a cat, but I don't have a dog."),
('negacao','caminhada habitual e ausência de corrida','She walks every day, but she never runs.','She walks daily, but she does not run at all.','She walks every day.','She runs every day, but she never walks.'),
('quantidade_pessoa','três chaves e seu local no bolso','He keeps three keys in his pocket.','He has 3 keys in his pocket.','He keeps three keys.','He keeps two keys in his pocket.'),
('quantidade_pessoa','quem liga e horário da ligação','My aunt calls me at seven.','At seven, my aunt phones me.','My aunt calls me.','My uncle calls me at seven.'),
('quantidade_pessoa','quantidade e material das cadeiras','The kitchen has five wooden chairs.','There are 5 wooden chairs in the kitchen.','The kitchen has five chairs.','The kitchen has four wooden chairs.'),
('tempo_ordem','viagem passada e mês anterior','They travelled to Chile last month.','Last month, they travelled to Chile.','They travelled to Chile.','They will travel to Chile next month.'),
('tempo_ordem','evento passado e atividade em andamento','While I was cleaning, the doorbell rang.','The doorbell rang while I was cleaning.','I was cleaning.','The doorbell will ring while I clean.'),
('tempo_ordem','intenção de telefonar e momento após o jantar','I will call you after dinner.','After dinner, I will call you.','I will call you.','I called you before dinner.'),
('omissao_forma','endereço e número do apartamento','She lives at 12 King Street, flat three.','She lives in flat 3 at 12 King Street.','She lives on King Street.','She lives at 21 King Street, flat three.'),
('omissao_forma','expansão obrigatória de we are e ação no presente','We are learning English together.','Together, we are learning English.',"We're learning English together.",'We are not learning English together.'),
('omissao_forma','comida e bebida pedidas','I want a sandwich and a glass of water.','I want a glass of water and a sandwich.','I want a sandwich.','I do not want a sandwich or a glass of water.'),
]
TEST = [
# Ten source families per preregistered curriculum stratum.
('contracoes','capacidade negativa de abrir e objeto indicado','We cannot open the garden gate.',"We can't open the garden gate.",'We cannot open the gate.','We can open the garden gate.'),
('contracoes','estado de fome e momento após a viagem','I am hungry after the long journey.',"I'm hungry after the long journey.","I'm hungry.","I'm not hungry after the long journey."),
('contracoes','ação em andamento e direção ao norte','They are travelling north by bus.',"They're travelling north by bus.",'They are travelling by bus.','They are travelling south by bus.'),
('contracoes','promessa futura e destino da ajuda','We will help at the school fair.',"We'll help at the school fair.",'We will help.',"We won't help at the school fair."),
('contracoes','recebimento e origem da carta','You have received a letter from Porto.',"You've received a letter from Porto.",'You have received a letter.',"You haven't received a letter from Porto."),
('contracoes','obrigação negativa e objeto que não deve ser tocado','Do not touch the wet paint.',"Don't touch the wet paint.",'Do not touch the paint.','Touch the wet paint.'),
('contracoes','veracidade negativa de toda a afirmação','That is not my red umbrella.',"That isn't my red umbrella.",'That is not my umbrella.','That is my red umbrella.'),
('contracoes','ausência da pessoa e local do encontro','You are not at the meeting point.',"You aren't at the meeting point.",'You are not there.','You are at the meeting point.'),
('contracoes','negativa passada e atividade de nadar','We did not swim in the lake yesterday.',"We didn't swim in the lake yesterday.",'We did not swim in the lake.','We swam in the lake yesterday.'),
('contracoes','ausência de reparo concluído e objeto','They have not repaired the kitchen window.',"They haven't repaired the kitchen window.",'They have not repaired the window.','They have repaired the kitchen window.'),
('parafrases_registro','pedido de lugar junto à janela','May I sit by the window?','Can I sit next to the window?','May I sit down?','May I sit far from the window?'),
('parafrases_registro','preço elevado e objeto correto','Those boots are very expensive.','Those boots cost a lot of money.','Those things are very expensive.','Those boots are very cheap.'),
('parafrases_registro','necessidade de descansar antes da aula','You need a rest before the lesson.','You need to rest before the lesson.','You need a rest.','You need a rest after the lesson.'),
('parafrases_registro','parentesco e atividade preferida','My grandmother enjoys gardening.','My grandmother likes gardening.','Someone in my family enjoys gardening.','My grandfather enjoys gardening.'),
('parafrases_registro','ausência de pessoas e local indicado','The classroom is empty.','There is nobody in the classroom.','The room is empty.','The classroom is full of people.'),
('parafrases_registro','oferta de ajuda com mala pesada','Would you like help with that heavy suitcase?','Can I help you with that heavy suitcase?','Would you like some help?','Would you like help with that light suitcase?'),
('parafrases_registro','convite para retornar à loja','Please come back to our shop tomorrow.','Please return to our shop tomorrow.','Please come back to our shop.','Please do not come back to our shop tomorrow.'),
('parafrases_registro','pessoa, sensação e estado de cansaço','The children feel tired after football.','The children are tired after playing football.','The children feel tired.','The children feel energetic after football.'),
('parafrases_registro','pedido para desligar aparelho e razão','Turn off the radio so I can sleep.','Switch off the radio so I can sleep.','Turn off the radio.','Turn on the radio so I can sleep.'),
('parafrases_registro','frequência e meio de transporte','She takes the underground every morning.','She uses the metro every morning.','She takes the underground.','She takes the underground every evening.'),
('negacao','habilidade para cozinhar e incapacidade para dirigir','I can cook, but I cannot drive.',"I can cook, but I can't drive.",'I can cook.','I can drive, but I cannot cook.'),
('negacao','ambos os itens ausentes','Neither the fan nor the lamp works.','The fan does not work and the lamp does not work.','The fan does not work.','Both the fan and the lamp work.'),
('negacao','recusa de café e preferência por chá','No coffee for me; I prefer tea.','I do not want coffee. I prefer tea.','I do not want coffee.','No tea for me; I prefer coffee.'),
('negacao','presença de um objeto e ausência do outro','The room has a mirror but no television.','There is a mirror in the room, but there is not a television.','The room has a mirror.','The room has a television but no mirror.'),
('negacao','negação de ambas as compras','We bought neither bread nor cheese.','We did not buy bread or cheese.','We did not buy bread.','We bought both bread and cheese.'),
('negacao','comida recusada e comida aceita','He eats beans, but he does not eat fish.',"He eats beans, but he doesn't eat fish.",'He eats beans.','He eats fish, but he does not eat beans.'),
('negacao','disponibilidade da mãe e indisponibilidade do pai','Mum is at home, but Dad is not.','Mum is at home, but Dad is away.','Mum is at home.','Dad is at home, but Mum is not.'),
('negacao','permissão para ler e proibição para escrever','You may read here, but you may not write here.','You can read here, but you cannot write here.','You may read here.','You may write here, but you may not read here.'),
('negacao','ambas as tarefas que não foram feitas','She did not wash or dry the dishes.','She neither washed nor dried the dishes.','She did not wash the dishes.','She washed and dried the dishes.'),
('negacao','presença de jardim e ausência de garagem','Our house has a garden, but it has no garage.','There is a garden at our house, but there is not a garage.','Our house has a garden.','Our house has a garage, but it has no garden.'),
('quantidade_pessoa','seis pratos e a mesa para recebê-los','Put six plates on the dining table.','Place 6 plates on the dining table.','Put six plates on the table.','Put seven plates on the dining table.'),
('quantidade_pessoa','metade do valor e moeda','The pen costs fifty cents.','The price of the pen is 50 cents.','The pen costs fifty.','The pen costs fifteen cents.'),
('quantidade_pessoa','quem empresta e objeto emprestado','My neighbour lent me a ladder.','I borrowed a ladder from my neighbour.','Someone lent me a ladder.','I lent my neighbour a ladder.'),
('quantidade_pessoa','quem leva qual pessoa à escola','My brother takes his daughter to school.','His daughter goes to school with my brother.','My brother goes to school.','My brother takes his son to school.'),
('quantidade_pessoa','número de dias e lugar da estadia','We stayed in Madrid for eight days.','We spent 8 days in Madrid.','We stayed in Madrid.','We stayed in Madrid for eighteen days.'),
('quantidade_pessoa','pessoa a quem pertencem os sapatos','These shoes belong to my cousin Rita.','These are my cousin Rita\'s shoes.','These shoes belong to my cousin.','These shoes belong to my cousin Rui.'),
('quantidade_pessoa','quantidade e tipo de fruta','There are nine oranges in the basket.','The basket contains 9 oranges.','There are oranges in the basket.','There are six oranges in the basket.'),
('quantidade_pessoa','direção da ajuda e pessoas envolvidas','Nina helps Paulo with his homework.','Paulo gets help with his homework from Nina.','Nina helps Paulo.','Paulo helps Nina with her homework.'),
('quantidade_pessoa','quantidade por pessoa e tipo de utensílio','Each guest needs two clean cups.','Every guest needs 2 clean cups.','Each guest needs clean cups.','Each guest needs three clean cups.'),
('quantidade_pessoa','número do andar e posição do escritório','Her office is on the fourth floor.','Her office is on floor 4.','Her office is upstairs.','Her office is on the fifth floor.'),
('tempo_ordem','ação concluída e período antes do almoço','Before lunch, I cleaned the balcony.','I cleaned the balcony before lunch.','I cleaned the balcony.','I will clean the balcony after lunch.'),
('tempo_ordem','acontecimento passado e manhã de segunda','On Monday morning, the shop opened late.','The shop opened late on Monday morning.','The shop opened late.','The shop will open late next Monday morning.'),
('tempo_ordem','ordem de chegada e início da chuva','After we arrived, it started to rain.','It started to rain after we arrived.','It started to rain.','It started to rain before we arrived.'),
('tempo_ordem','ação interrompida e evento da interrupção','He was taking a shower when I knocked.','When I knocked, he was taking a shower.','He was taking a shower.','He will take a shower when I knock.'),
('tempo_ordem','horário futuro e atividade na sexta','At ten on Friday, we will visit the zoo.','We will visit the zoo at ten on Friday.','We will visit the zoo on Friday.','At ten last Friday, we visited the zoo.'),
('tempo_ordem','duração e ação desde a semana passada','She has been here since last week.','Since last week, she has been here.','She has been here.','She will be here next week.'),
('tempo_ordem','sequência de duas ações passadas','First I paid, then I collected the shoes.','I collected the shoes after I paid.','I collected the shoes.','First I collected the shoes, then I paid.'),
('tempo_ordem','frequência passada e domingo','We used to visit the beach on Sundays.','On Sundays, we used to visit the beach.','We used to visit the beach.','We will visit the beach next Sunday.'),
('tempo_ordem','evento futuro após outro evento','I will start work when the bus arrives.','When the bus arrives, I will start work.','I will start work.','I started work before the bus arrived.'),
('tempo_ordem','ocorrência passada e estação do ano','The family moved here last winter.','Last winter, the family moved here.','The family moved here.','The family will move here next winter.'),
('omissao_forma','composição completa do pedido','Please order rice, chicken and orange juice.','Please order orange juice, chicken and rice.','Please order rice and chicken.','Please order rice, beef and orange juice.'),
('omissao_forma','meio de transporte e destino do convite',"Let's take a taxi to the museum.","Let's go to the museum by taxi.","Let's take a taxi.","Let's walk to the museum."),
('omissao_forma','cor, objeto e local para guardar','Keep the green folder in the bottom drawer.','In the bottom drawer, keep the green folder.','Keep the folder in the bottom drawer.','Keep the green folder in the top drawer.'),
('omissao_forma','expansão obrigatória de they are e local de estudo','They are studying in the quiet room.','In the quiet room, they are studying.',"They're studying in the quiet room.",'They are not studying in the quiet room.'),
('omissao_forma','expansão obrigatória de I have e objeto comprado','I have bought a new dictionary.','I have bought a dictionary, and it is new.',"I've bought a new dictionary.",'I have not bought a new dictionary.'),
('omissao_forma','escrever going to por extenso e preservar o destino','We are going to camp near the lake.','Near the lake, we are going to camp.',"We're gonna camp near the lake.",'We are not going to camp near the lake.'),
('omissao_forma','duas instruções e ordem solicitada','Close the door before you switch on the heater.','Before switching on the heater, close the door.','Close the door.','Switch on the heater before you close the door.'),
('omissao_forma','local, data e objeto da devolução','Return the book to the library on Thursday.','On Thursday, return the book to the library.','Return the book to the library.','Return the book to the library on Tuesday.'),
('omissao_forma','pedido formal de ajuda e objeto a mover','Could you please help me move this desk?','Would you please help me move this desk?','Could you please help me?','Could you please help me break this desk?'),
('omissao_forma','ambos os detalhes de identificação','The visitor has a blue coat and a brown hat.','The visitor wears a brown hat and a blue coat.','The visitor has a blue coat.','The visitor has a brown coat and a blue hat.'),
]


def build():
    assert len(VALIDATION)==20 and len(TRAIN)==20 and len(TEST)==60
    rows=[]
    for role,items in [('validation',VALIDATION),('train',TRAIN),('test',TEST)]:
        for index,(category,facts,reference,equivalent,partial,different) in enumerate(items,1):
            template=f'qlora-v1-{role}-{index:02d}'
            objective='Preservar '+facts+'.'
            for label,answer in zip(('equivalente','parcial','diferente'),(equivalent,partial,different)):
                rows.append(dict(id=f'AC-{125+len(rows):03d}',group=template,category=category,objective=objective,
                    reference=reference,accepted=[reference],answer=answer,proposed_verdict=label,
                    proposed_reason='Proposta autoral para revisão; conferir sentido, informações e forma exigida.',
                    provenance=dict(type='authorial',status='candidate',author='Acclivitas · elaboração assistida',license='Conteúdo autoral do projeto',
                        source='Campanha QLoRA v1 · matriz curricular pré-definida',training_role=role,template_id=template,
                        source_base_id=template,created='2026-11-05',selection='curriculum blueprint before candidate training')))
    return rows


if __name__=='__main__':
    Path(__file__).resolve().parents[1].joinpath('data/qlora_candidates.json').write_text(json.dumps(build(),ensure_ascii=False,indent=2)+'\n')
