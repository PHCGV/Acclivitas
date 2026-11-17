"""Generate controlled authorial contrast sets. Each construction belongs to one split."""
import json
from pathlib import Path

# Ten independent situations per construction. The whole construction stays in one partition.
SETS = [
    ('train','negacao','{x} no compró pan por la mañana.','Por la mañana, {x} no compró pan.','{x} no compró pan.','{x} compró pan por la mañana.','Quién compró o no compró y cuándo.'),
    ('train','pessoa','{x} me prestó dos libros.','Recibí dos libros prestados de {x}.','{x} me prestó libros.','Le presté dos libros a {x}.','Quién presta a quién y cuántos libros.'),
    ('train','tempo','{x} abrió la tienda ayer.','Ayer {x} abrió la tienda.','{x} abrió la tienda.','Mañana {x} abrirá la tienda.','Quién abre la tienda y cuándo.'),
    ('train','variante','{x} tomó el autobús a las ocho.','{x} tomó el colectivo a las ocho.','{x} tomó el autobús.','{x} tomó el tren a las ocho.','Transporte y hora. Se admiten variantes regionales.'),
    ('train','falso_cognato','{x} lleva un saco negro.','{x} lleva una chaqueta negra.','{x} lleva una chaqueta.','{x} lleva una bolsa negra.','Prenda y color. Saco se usa en el sentido de prenda.'),
    ('train','registro','¿Podría {x} enviar el informe hoy?','¿Sería posible que {x} enviara hoy el informe?','¿Puede {x} enviar el informe?','¿Podría {x} enviar la factura hoy?','Pedido cortés, documento y plazo.'),
    ('validation','quantidade','{x} necesita tres vasos limpios.','{x} requiere 3 vasos limpios.','{x} necesita tres vasos.','{x} necesita cuatro vasos limpios.','Cantidad y estado de los vasos.'),
    ('validation','falso_cognato','{x} está embarazada de cinco meses.','{x} lleva cinco meses de embarazo.','{x} está embarazada.','{x} siente vergüenza desde hace cinco meses.','Estado y duración.'),
    ('test','negacao','{x} dejó la llave, pero no dejó el dinero.','{x} dejó la llave y se quedó con el dinero.','{x} dejó la llave.','{x} dejó el dinero y se quedó con la llave.','Qué dejó y qué no dejó.'),
    ('test','pessoa','{x} llevó a su hermana al museo.','{x} acompañó a su hermana al museo.','{x} llevó a su hermana.','{x} llevó a su hermano al museo.','Persona acompañada y lugar.'),
    ('test','tempo','{x} llamó después de la cena.','Después de cenar, {x} llamó.','{x} llamó.','{x} llamó antes de la cena.','Orden entre la llamada y la cena.'),
    ('test','variante','{x} dejó el ordenador en la oficina.','{x} dejó la computadora en la oficina.','{x} dejó el ordenador.','{x} dejó el teléfono en la oficina.','Objeto y lugar. Se admiten variantes regionales.'),
    ('test','falso_cognato','{x} almorzó en el comedor al mediodía.','{x} comió el almuerzo en el comedor a las doce del día.','{x} almorzó en el comedor.','{x} desayunó en el comedor al mediodía.','Comida, lugar y hora.'),
    ('test','registro','{x} escribió: «Le agradezco su pronta respuesta».','{x} escribió: «Muchas gracias por responder tan pronto».','{x} escribió: «Gracias por su respuesta».','{x} escribió: «Lamento que no haya respondido».','Agradecimiento, rapidez y trato cortés.'),
]
NAMES = 'Lucía Pablo Inés Mateo Alba Diego Sara Bruno Elena Marcos'.split()
# The pregnancy construction uses distinct female names.
WOMEN = 'Irene Sofía Marta Rita Eva Ana Clara Julia Rosa Nadia'.split()
NOUNS = {
    0: ('pan','arroz','queso','leche','fruta','café','té','sal','harina','azúcar'),
    1: ('libros','revistas','cuadernos','lápices','reglas','mapas','guías','juegos','discos','manuales'),
    2: ('tienda','farmacia','oficina','biblioteca','panadería','cafetería','escuela','galería','floristería','librería'),
    6: ('vasos','platos','cubiertos','tenedores','cuchillos','cuencos','paños','tarros','recipientes','utensilios'),
}
SOURCES = {
    'variante': 'https://dle.rae.es/',
    'falso_cognato': 'https://dle.rae.es/',
    'registro': 'https://cvc.cervantes.es/ensenanza/biblioteca_ele/plan_curricular/',
}

def build():
    rows = []
    for index, (role, category, ref, equivalent, partial, different, objective) in enumerate(SETS):
        for offset, name in enumerate(WOMEN if index == 7 else NAMES):
            family = f'es-v2-{index:02}-{offset:02}'
            phrases = [v.format(x=name) for v in (ref, equivalent, partial, different)]
            if index in NOUNS:
                phrases = [v.replace(NOUNS[index][0], NOUNS[index][offset]) for v in phrases]
            for label, answer in zip(('equivalente','parcial','diferente'), phrases[1:]):
                rows.append(dict(id=f'AC-{425+len(rows):03}', group=family, category=category,
                    objective=objective, reference=phrases[0], accepted=[phrases[0]], answer=answer,
                    proposed_verdict=label, proposed_reason='Contraste autoral. Conferir sentido e objetivo antes de aprovar.',
                    provenance=dict(type='authorial', status='candidate', author='Acclivitas', language='es',
                        training_role=role, template_id=family, source_base_id=family,
                        source=SOURCES.get(category, 'Matriz autoral de espanhol A1/A2'),
                        license='Exemplos autorais do projeto')))
    return rows

if __name__ == '__main__':
    Path(__file__).resolve().parents[1].joinpath('data/spanish_qlora_candidates.json').write_text(
        json.dumps(build(), ensure_ascii=False, indent=2)+'\n')
