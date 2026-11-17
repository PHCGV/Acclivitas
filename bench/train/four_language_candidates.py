"""Seed objective-sensitive candidates from authored parallel exercise templates."""
import argparse
from itertools import product
from random import Random

from acclivitas_bench.domain import Case
from acclivitas_bench.four_languages import FourLanguages, LANGUAGES, QUOTAS
from acclivitas_bench.store import Store

# Each row contains four natural realizations of the same authored exercise.
TEMPLATES = [
    ('compra', ('I bought','Compré','J’ai acheté','Ho comprato')),
    ('reserva', ('I reserved','Reservé','J’ai réservé','Ho prenotato')),
    ('procura', ('I am looking for','Busco','Je cherche','Cerco')),
    ('entrega', ('I delivered','Entregué','J’ai livré','Ho consegnato')),
]
OBJECTS = [
    ('books','libros','livres','libri'),
    ('tickets','billetes','billets','biglietti'),
    ('notebooks','cuadernos','cahiers','quaderni'),
    ('maps','mapas','cartes','mappe'),
    ('bags','bolsas','sacs','borse'),
    ('boxes','cajas','boîtes','scatole'),
    ('lamps','lámparas','lampes','lampade'),
    ('pens','bolígrafos','stylos','penne'),
    ('bottles','botellas','bouteilles','bottiglie'),
    ('chairs','sillas','chaises','sedie'),
    ('tablets','tabletas','tablettes','tablet'),
    ('posters','carteles','affiches','manifesti'),
]
QUANTITY = [
    ('two','dos','deux','due'), ('three','tres','trois','tre'),
    ('four','cuatro','quatre','quattro'), ('five','cinco','cinq','cinque'),
    ('six','seis','six','sei'), ('seven','siete','sept','sette'),
    ('eight','ocho','huit','otto'), ('nine','nueve','neuf','nove'),
]
NARROW = 'Informar a ação, o objeto e o local. A quantidade é opcional.'
FULL = 'Informar a ação, o objeto, o local e a quantidade.'


def generate():
    families = list(product(range(len(TEMPLATES)), range(len(OBJECTS)), range(len(QUANTITY))))
    Random(42).shuffle(families)
    offset = 0
    for role, quota in QUOTAS.items():
        for action_index, object_index, number_index in families[offset:offset+quota]:
            topic, verbs = TEMPLATES[action_index]
            group = f'quantity-v1-{action_index}-{object_index}-{number_index}'
            for language_index, lang in enumerate(LANGUAGES):
                verb, item = verbs[language_index], OBJECTS[object_index][language_index]
                quantity = QUANTITY[number_index][language_index]
                other = QUANTITY[(number_index+1) % len(QUANTITY)][language_index]
                location = ('at shop', 'en la tienda', 'au magasin', 'al negozio')[language_index]
                location += f' {action_index*96 + object_index*8 + number_index + 101}'
                reference = f'{verb} {quantity} {item} {location}.'
                reduced = f'{verb} {item} {location}.' if lang != 'fr' else f'{verb} des {item} {location}.'
                for label, objective, answer, reason in [
                    ('equivalente', NARROW, reduced, 'A ação e o objeto foram preservados.'),
                    ('parcial', FULL, reduced, 'Falta a quantidade solicitada.'),
                    ('diferente', FULL, f'{verb} {other} {item} {location}.', 'A quantidade informada mudou.'),
                ]:
                    yield dict(group=group, category=f'quantidade · {topic}', objective=objective,
                               reference=reference, accepted=[reference], answer=answer,
                               proposed_verdict=label, proposed_reason=reason,
                               provenance=dict(language=lang, type='authorial', author='Acclivitas',
                                               source_base_id=group, template_id=group, training_role=role))
        offset += quota


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('database')
    args = parser.parse_args()
    campaign = FourLanguages(Store(args.database))
    campaign.create_campaign()
    records = []
    existing = {lang: values for lang, values in campaign.campaign()['languages'].items()}
    for index, candidate in enumerate(generate(), start=1000):
        lang, role = (candidate['provenance'][key] for key in ('language', 'training_role'))
        # Existing English and Spanish validation/test remain the source for those cohorts.
        if lang in ('en', 'es') and role in ('validation', 'test') and existing[lang][role]['candidates'] >= QUOTAS[role]*3:
            continue
        records.append(Case(id=f'AC-{index}', **candidate).model_dump())
    with campaign.store.db() as connection:
        connection.execute('BEGIN IMMEDIATE')
        if campaign._campaign(connection)['test_opened']:
            raise ValueError('Teste reservado já aberto.')
        existing = {r[0] for r in connection.execute(
            'SELECT case_id FROM training_members WHERE campaign_id=?', (campaign.campaign_id,))}
        pending = [r for r in records if r['id'] not in existing]
        campaign._insert_cases(connection, pending)
        if campaign._inventory(connection)[1]:
            raise ValueError('Há famílias em mais de uma partição. Nenhum candidato foi adicionado.')
    print(f'{len(pending)} candidatos adicionados.')


if __name__ == '__main__':
    main()
