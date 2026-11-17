"""Build objective-sensitive contrast pairs from existing Tatoeba candidates."""
import argparse
import json
from pathlib import Path

from acclivitas_bench.domain import Case
from acclivitas_bench.multilingual import CAMPAIGN_ID
from acclivitas_bench.store import Store
from acclivitas_bench.training_contract import campaign_families
from acclivitas_bench.training_store import TrainingStore

# Source candidate, omitted detail, shortened response, narrow objective, full objective.
CONTRASTS = (
    ('AC-061', 'posse', 'Two tickets.', 'Informar apenas a quantidade de bilhetes.',
     'Declarar que possui dois bilhetes.'),
    ('AC-071', 'destino', 'I went yesterday.', 'Informar quando foi.',
     'Informar quando foi e que o destino era a escola.'),
    ('AC-099', 'motivo do agradecimento', 'Thanks.', 'Expressar agradecimento.',
     'Agradecer especificamente pela explicação.'),
    ('AC-887', 'motivo do agradecimento', 'Gracias.', 'Expressar agradecimento.',
     'Agradecer especificamente pela explicação.'),
    ('AC-890', 'destino', 'Fui ayer.', 'Informar quando foi.',
     'Informar quando foi e que o destino era a escola.'),
    ('AC-878', 'contexto', 'Depende.', 'Informar se a situação é condicional.',
     'Informar que a situação depende do contexto.'),
)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('database', type=Path)
    parser.add_argument('output', type=Path)
    parser.add_argument('--import-cases', action='store_true')
    args = parser.parse_args()
    training = TrainingStore(Store(args.database), CAMPAIGN_ID)
    sources = {row['id']: row for row in training.campaign_cases('train')}
    candidates = []
    for source_id, detail, answer, narrow, full in CONTRASTS:
        source = sources[source_id]
        for label, objective in [('equivalente', narrow), ('parcial', full)]:
            provenance = dict(source['provenance'], source_base_id=source_id,
                              language=source['provenance'].get('language', 'en'),
                              template_id=source['group'], training_role='train',
                              omitted_information=[detail], transformation='objective-sensitive-omission-v1')
            reason = ('Preserva a informação exigida pelo objetivo.' if label == 'equivalente'
                      else f'Preserva parte do sentido e omite {detail}, que o objetivo exige.')
            candidates.append(Case(id=f'AC-{896+len(candidates)}', group=source['group'],
                                   category='omissão dependente do objetivo', objective=objective,
                                   reference=source['reference'], accepted=[source['reference']],
                                   answer=answer, proposed_verdict=label,
                                   proposed_reason=reason, provenance=provenance).model_dump())
    args.output.write_text(json.dumps(candidates, ensure_ascii=False, indent=2)+'\n')
    if args.import_cases:
        pending = [r for r in candidates if r['id'] not in sources]
        for row in candidates:
            prior = sources.get(row['id'])
            if prior and prior['provenance'].get('transformation') != row['provenance']['transformation']:
                parser.error(f'ID ocupado por outro candidato: {row["id"]}.')
        if pending:
            with training.store.db() as connection:
                connection.execute('BEGIN IMMEDIATE')
                if training._campaign(connection)['test_opened']:
                    raise ValueError('O teste reservado já foi aberto.')
                inventory, conflicts = training._inventory(connection)
                active = [r for r in inventory if not r['case']['discarded']]
                groups = campaign_families([r['case'] for r in active] + pending)
                held_out = {groups[r['case']['id']] for r in active if r['role'] != 'train'}
                if conflicts or held_out & {groups[r['id']] for r in pending}:
                    raise ValueError('Foram encontradas famílias cruzando partições.')
                training._insert_cases(connection, pending, 'train')
        print(f'{len(pending)} novos candidatos pendentes de revisão.')


if __name__ == '__main__':
    main()
