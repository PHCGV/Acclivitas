"""Add human-review candidates for gaps in the quantity-only corpus."""
import argparse

from acclivitas_bench.four_languages import FourLanguages, LANGUAGES
from acclivitas_bench.store import Store

# Reference, alternate formulation, meaning change, omission. Aligned across languages.
FAMILIES = (
    ('pessoa', 'Preservar quem telefonou e quem recebeu a ligação.', (
        ('Marta called Bruno.', 'Bruno received a call from Marta.', 'Bruno called Marta.', 'Marta called.'),
        ('Marta llamó a Bruno.', 'Bruno recibió una llamada de Marta.', 'Bruno llamó a Marta.', 'Marta llamó.'),
        ('Marta a appelé Bruno.', 'Bruno a reçu un appel de Marta.', 'Bruno a appelé Marta.', 'Marta a téléphoné.'),
        ('Marta ha chiamato Bruno.', 'Bruno ha ricevuto una chiamata da Marta.', 'Bruno ha chiamato Marta.', 'Marta ha telefonato.'))),
    ('negacao', 'Preservar a negação e o meio de transporte.', (
        ('Nina did not take the train.', 'Nina did not travel by train.', 'Nina took the train.', 'Nina did not travel.'),
        ('Nina no viajó en tren.', 'Nina no tomó el tren.', 'Nina viajó en tren.', 'Nina no viajó.'),
        ('Nina n’a pas pris le train.', 'Nina n’a pas voyagé en train.', 'Nina a pris le train.', 'Nina n’a pas voyagé.'),
        ('Nina non ha preso il treno.', 'Nina non ha viaggiato in treno.', 'Nina ha preso il treno.', 'Nina non ha viaggiato.'))),
    ('unidade', 'Preservar o produto, a quantidade e a unidade.', (
        ('We bought two kilos of apples.', 'We bought 2 kilograms of apples.', 'We bought two grams of apples.', 'We bought apples.'),
        ('Compramos dos kilos de manzanas.', 'Compramos 2 kilogramos de manzanas.', 'Compramos dos gramos de manzanas.', 'Compramos manzanas.'),
        ('Nous avons acheté deux kilos de pommes.', 'Nous avons acheté 2 kilogrammes de pommes.', 'Nous avons acheté deux grammes de pommes.', 'Nous avons acheté des pommes.'),
        ('Abbiamo comprato due chili di mele.', 'Abbiamo comprato 2 chilogrammi di mele.', 'Abbiamo comprato due grammi di mele.', 'Abbiamo comprato delle mele.'))),
    ('tempo_ordem', 'Preservar a ação e a referência temporal.', (
        ('Leo cleaned the kitchen yesterday.', 'Yesterday Leo cleaned the kitchen.', 'Leo cleaned the kitchen today.', 'Leo cleaned the kitchen.'),
        ('Leo limpió la cocina ayer.', 'Ayer Leo limpió la cocina.', 'Leo limpió la cocina hoy.', 'Leo limpió la cocina.'),
        ('Léo a nettoyé la cuisine hier.', 'Hier Léo a nettoyé la cuisine.', 'Léo a nettoyé la cuisine aujourd’hui.', 'Léo a nettoyé la cuisine.'),
        ('Leo ha pulito la cucina ieri.', 'Ieri Leo ha pulito la cucina.', 'Leo ha pulito la cucina oggi.', 'Leo ha pulito la cucina.'))),
    ('modalidade', 'Preservar obrigação, ação e horário.', (
        ('We must leave at noon.', 'We have to leave at noon.', 'We may leave at noon.', 'We must leave.'),
        ('Debemos salir al mediodía.', 'Tenemos que salir al mediodía.', 'Podemos salir al mediodía.', 'Debemos salir.'),
        ('Nous devons partir à midi.', 'Il faut que nous partions à midi.', 'Nous pouvons partir à midi.', 'Nous devons partir.'),
        ('Dobbiamo partire a mezzogiorno.', 'È necessario partire a mezzogiorno.', 'Possiamo partire a mezzogiorno.', 'Dobbiamo partire.'))),
    ('registro', 'Fazer um pedido formal e educado para fechar a porta.', (
        ('Could you please close the door?', 'Would you mind closing the door?', 'Shut the door!', 'Could you please close it?'),
        ('¿Podría cerrar la puerta, por favor?', '¿Le importaría cerrar la puerta?', '¡Cierra la puerta!', '¿Podría cerrarla, por favor?'),
        ('Pourriez-vous fermer la porte, s’il vous plaît ?', 'Auriez-vous l’amabilité de fermer la porte ?', 'Ferme la porte !', 'Pourriez-vous la fermer ?'),
        ('Potrebbe chiudere la porta, per favore?', 'Le dispiacerebbe chiudere la porta?', 'Chiudi la porta!', 'Potrebbe chiuderla?'))),
)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('database')
    args = parser.parse_args()
    campaign = FourLanguages(Store(args.database))
    current = {r['id'] for r in campaign.campaign_cases('train')}
    records = []
    for index,(category,objective,translations) in enumerate(FAMILIES):
        group = 'paraphrase-contrast-v1-'+category
        for lang,(reference,alternate,changed,omitted) in zip(LANGUAGES,translations,strict=True):
            for label,answer,reason in (
                ('equivalente',reference,'Correspondência direta.'),
                ('equivalente',alternate,'Formulação alternativa para revisão.'),
                ('diferente',changed,'Alteração de informação ou forma obrigatória.'),
                ('parcial',omitted,'Possível omissão de informação exigida.'),
            ):
                records.append(dict(id=f'AC-{4000+len(records)}', group=group, category=category,
                                    objective=objective, reference=reference, accepted=[reference],
                                    answer=answer, proposed_verdict=label, proposed_reason=reason,
                                    provenance=dict(language=lang, author='Acclivitas', type='authorial',
                                                    source_base_id=group, template_id=group, training_role='train')))
    missing = [r for r in records if r['id'] not in current]
    for i in range(0,len(missing),16):
        campaign.add_batch('train',missing[i:i+16])
    print(f'{len(missing)} candidatos autorais para revisão.')


if __name__ == '__main__':
    main()
