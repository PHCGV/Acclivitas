"""Build traceable review candidates and an evaluation-only FLORES+ challenge."""
import argparse
import json
from pathlib import Path
from xml.etree.ElementTree import iterparse
from zipfile import ZipFile

from acclivitas_bench.domain import Case, digest
from acclivitas_bench.multilingual import CAMPAIGN_ID
from acclivitas_bench.store import Store
from acclivitas_bench.training_contract import campaign_families
from acclivitas_bench.training_store import TrainingStore
from boosting_pawsx import sha

FLORES_REV = '1147e2dc59f37fbb5c22fd8478770de02cd399f9'
POLY_REV = '7dfa514'
CLASSES = ('equivalente', 'parcial', 'diferente')
TATOEBA_URL = 'https://object.pouta.csc.fi/OPUS-Tatoeba/v2021-07-22/moses/en-es.txt.zip'


def jsonl(path):
    return list(map(json.loads, path.read_text().splitlines()))


def family(start, lang, category, reference, contrasts, provenance):
    group = provenance['source_base_id']
    return [Case(id=f'AC-{start+i:03}', group=group, category=category,
                 objective=f'Preservar toda a informação em {"inglês" if lang == "en" else "espanhol"}. Permitir paráfrases.',
                 reference=reference, accepted=[reference], answer=answer, proposed_verdict=label,
                 proposed_reason=reason, provenance=dict(provenance, language=lang, template_id=group,
                     modifications='Respostas contrastivas autorais. Referência preservada.')).model_dump()
            for i, (label, (answer, reason)) in enumerate(zip(CLASSES, contrasts, strict=True))]


POLY = {
    1: ('es', 'No hablamos mucho, pero a veces nos escribimos para saber cómo estamos.',
        'A veces nos escribimos.', 'Hablamos a diario, pero nunca nos enviamos mensajes.'),
    10: ('es', 'Puedes gastar como máximo 50 euros en regalos; este año no debemos superar ese límite.',
         'No debemos gastar demasiado en regalos este año.', 'Puedes gastar como mínimo 50 euros en regalos.'),
    11: ('en', 'The garden gate was fully open, so the neighbors’ dogs walked in.',
         'The garden gate was wide open.', 'The gate was shut, so the neighbors’ dogs stayed outside.'),
    14: ('en', 'The referee might call a turnover right away if you let the ball fall while trying to catch it.',
         'The referee might call a turnover if you drop the ball.', 'If you catch the ball, the referee must call a turnover.'),
    16: ('es', 'Tu regalo me vino muy bien, era justo lo que necesitaba para mi proyecto.',
         'Tu regalo me vino muy bien.', 'El regalo que me diste no me sirvió para mi proyecto.'),
    2355: ('en', 'When the merger failed, opportunities opened up in the industry for smaller companies.',
           'The merger fell through.', 'The merger succeeded and shut smaller companies out of the industry.'),
}
FLORES = {
    6: {
        'en': ('He said he had made a Wi-Fi doorbell.', 'He said he built a doorbell.', 'He said he bought a Wi-Fi doorbell.'),
        'es': ('Dijo que había hecho un timbre con wifi.', 'Dijo que hizo un timbre.', 'Dijo que compró un timbre wifi.'),
    },
    34: {
        'en': ('According to the governor’s office, 19 of those injured were police officers.',
               'The governor’s office said police officers were among the injured.',
               'The governor’s office said no police officers were injured.'),
        'es': ('Según el gobierno, 19 de los heridos eran policías.',
               'El gobierno informó que había policías entre los heridos.',
               'El gobierno informó que no había policías entre los heridos.'),
    },
    93: {
        'en': ('TV coverage shows white smoke rising from the plant.', 'TV reports show smoke from the plant.',
               'TV reports show black smoke coming from the plant.'),
        'es': ('En la cobertura televisiva se ve salir humo blanco de la planta.',
               'En la televisión se ve humo saliendo de la planta.', 'La televisión muestra humo negro saliendo de la planta.'),
    },
}
REASONS = ('Preserva o sentido da referência com outra formulação.',
           'Preserva parte da informação, mas omite um detalhe da referência.',
           'Muda uma informação expressa na referência.')
TATOEBA = {
    52: (1311, 2517, 'É aconselhável preservar a recomendação de dormir.',
         'Te conviene dormir.', 'Dormir.', 'No deberías dormir.'),
    90: (1333, 2753029, 'Preservar a dependência do contexto.',
         'Eso depende del contexto.', 'Depende.', 'Es independiente del contexto.'),
    151: (1373, 942405, 'Preservar a pergunta sobre a duração de uma estadia passada.',
          '¿Cuánto tiempo permaneciste allí?', '¿Te quedaste?', '¿Cuánto tiempo te quedarás?'),
    164: (1385, 1023611, 'Preservar a negação e o referente.',
          'Esto carece de importancia.', 'No importa.', 'Esto es importante.'),
    192: (1403, 2609, 'Agradecer pela explicação da pessoa.',
          'Te agradezco que me lo hayas explicado.', 'Gracias.', 'Gracias por tu invitación.'),
    37894: (257759, 1881025, 'Preservar a ida à escola e quando ocorreu.',
            'Fui al colegio ayer.', 'Fui a la escuela.', 'Hoy fui a la escuela.'),
    58624: (313573, 959903, 'Preservar a pessoa e seu estado de felicidade.',
            'Ella se siente feliz.', 'Feliz.', 'Ella está triste.'),
}


def tatoeba_cases(folder):
    path = folder / 'tatoeba.zip'
    source_hash = sha(path)
    if source_hash != 'a7aca4a52bf86d7bd606eb03a292c359f700c5969bab04279710f17604057120':
        raise ValueError('Arquivo Tatoeba incompatível com a seleção editorial.')
    references, links = {}, {}
    with ZipFile(path) as archive:
        with archive.open('Tatoeba.en-es.es') as sentences:
            for i, line in enumerate(sentences):
                if i in TATOEBA:
                    references[i] = line.decode().strip()
                if i == max(TATOEBA):
                    break
        with archive.open('Tatoeba.en-es.xml') as index:
            elements = (element for _, element in iterparse(index, events=['end']) if element.tag == 'link')
            for i, element in enumerate(elements):
                if i in TATOEBA:
                    links[i] = tuple(map(int, element.attrib['xtargets'].split(';')))
                if i == max(TATOEBA):
                    break
                element.clear()
    cases = []
    for i, (en_id, es_id, objective, *answers) in TATOEBA.items():
        evidence = json.loads((folder / f'tatoeba-{es_id}.json').read_text())['data']
        if (links[i] != (en_id, es_id) or evidence['text'] != references[i]
                or evidence['id'] != es_id or evidence['license'] != 'CC BY 2.0 FR'
                or not evidence['owner'] or evidence['is_unapproved']):
            raise ValueError(f'Proveniência incompleta para Tatoeba {es_id}.')
        group = f'tatoeba-{en_id}'
        rows = family(875+len(cases), 'es', 'paráfrase em contexto', references[i], zip(answers, REASONS), dict(
            dataset='Helsinki-NLP/tatoeba', revision='00476f0f7e251c934e14f6e88c42a15e1b67c5a5',
            source_release='v2021-07-22', source_sha256=source_hash, archive_url=TATOEBA_URL,
            row_index=i, source_base_id=group, sentence_id=es_id, linked_english_sentence_id=en_id,
            source_url=f'https://tatoeba.org/en/sentences/show/{es_id}', license=evidence['license'],
            license_url='https://creativecommons.org/licenses/by/2.0/fr/',
            author=evidence['owner'], author_role='Titular na API Tatoeba',
            evidence_url=f'https://api.tatoeba.org/v1/sentences/{es_id}', evidence_sha256=digest(evidence),
            training_role='train'))
        cases.extend(dict(row, objective=objective) for row in rows)
    return cases


def candidates(folder):
    poly_path = folder / 'poly.jsonl'
    poly_hash = sha(poly_path)
    if poly_hash != '162d0555880340bc7f1b4af6d49ebf96dc8790b84402989b814262d510c2042f':
        raise ValueError('Arquivo PolyIdiom incompatível com a seleção editorial.')
    poly = jsonl(poly_path)
    train, challenge = [], []
    for index, (lang, *answers) in POLY.items():
        row = poly[index]
        train.extend(family(857+len(train), lang, 'expressão idiomática', row['sentence'], zip(answers, REASONS), dict(
            dataset='Justarandomperson/PolyIdiom', revision=POLY_REV, row_index=index, split='train',
            source_base_id='polyidiom-'+row['idiom_id'], source_sha256=poly_hash, idiomaticity=row['idiomaticity'],
            source_register=row['register'], source_region=row['region'], author='Shishir Maddineni',
            source_url=f'https://huggingface.co/datasets/Justarandomperson/PolyIdiom/blob/{POLY_REV}/train.jsonl',
            license='CC BY-SA 4.0', training_role='train')))
    for lang, iso in [('en', 'eng'), ('es', 'spa')]:
        path = folder / 'flores' / 'devtest' / f'{iso}_Latn.jsonl'
        source_hash = sha(path)
        expected = {'en': 'afa116a2ffb7de95aa320c11c229301d76a8108cba3125744c10304ffaa128bd',
                    'es': 'df42db724eb1fb68787c7c7ca487855495464cf8e6a9a4d257c289154b0eff3b'}
        if source_hash != expected[lang]:
            raise ValueError('Arquivo FLORES+ incompatível com a seleção editorial.')
        rows = {row['id']: row for row in jsonl(path)}
        for index, answers in FLORES.items():
            row = rows[index]
            challenge.extend(family(950+len(challenge), lang, 'preservação de sentido', row['text'], zip(answers[lang], REASONS), dict(
                dataset='openlanguagedata/flores_plus', revision=FLORES_REV, row_index=index, split='devtest',
                source_base_id=f'flores-plus-devtest-{index}', source_sha256=source_hash,
                author='Open Language Data Initiative / Meta FAIR', original_url=row['url'],
                source_url=f'https://huggingface.co/datasets/openlanguagedata/flores_plus/blob/{FLORES_REV}/devtest/{iso}_Latn.jsonl',
                license='CC BY-SA 4.0', evaluation_only=True)))
    return train, tatoeba_cases(folder), challenge


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('folder', type=Path)
    parser.add_argument('--database', type=Path)
    args = parser.parse_args()
    poly, tatoeba, challenge = candidates(args.folder)
    for name, rows in [('poly-candidates', poly), ('tatoeba-candidates', tatoeba), ('flores-challenge', challenge)]:
        (args.folder / f'{name}.json').write_text(json.dumps(rows, ensure_ascii=False, indent=2)+'\n')
    if args.database:
        store = TrainingStore(Store(args.database), CAMPAIGN_ID)
        with store.store.db() as connection:
            connection.execute('BEGIN IMMEDIATE')
            if store._campaign(connection)['test_opened']:
                raise ValueError('O teste reservado já foi aberto.')
            inventory, conflicts = store._inventory(connection)
            existing = {r['case']['id']: r['case'] for r in inventory if r['role'] == 'train'}
            pending = []
            for row in poly + tatoeba:
                prior = existing.get(row['id'])
                if prior is None:
                    pending.append(row)
                elif prior['provenance'].get('source_sha256') != row['provenance']['source_sha256']:
                    raise ValueError('ID já usado por outro candidato: '+row['id'])
            active = [r for r in inventory if not r['case']['discarded']]
            groups = campaign_families([r['case'] for r in active] + pending)
            held_out = {groups[r['case']['id']] for r in active if r['role'] != 'train'}
            if conflicts or held_out & {groups[r['id']] for r in pending}:
                raise ValueError('A importação precisa preservar as partições por família.')
            store._insert_cases(connection, pending, 'train')
        print(f'{len(pending)} candidatos importados.')
    print(f'{len(poly)} candidatos PolyIdiom, {len(tatoeba)} Tatoeba e {len(challenge)} casos FLORES+ de avaliação externa.')


if __name__ == '__main__':
    main()
