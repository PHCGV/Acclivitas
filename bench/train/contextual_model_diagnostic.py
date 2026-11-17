"""Measure a retrained E5 head on multilingual contrast families."""
import argparse
from collections import Counter
import json
from pathlib import Path

import numpy as np
from sklearn.linear_model import LogisticRegression

from acclivitas_bench.four_languages import FourLanguages, LANGUAGES
from acclivitas_bench.multilingual import input_v2
from acclivitas_bench.store import Store
from acclivitas_bench.training_contract import campaign_families
from boosting_pawsx import sha
from four_language_benchmark import embeddings
from paraphrase_recovery import variant


# Authorial hypotheses. Each aligned family stays together during evaluation.
ADDITIONS = {
    'apresentacao': (
        ('My name is Nadia.', 'Hello, my name is Nadia.', 'Hello, my name is Julia.', 'Hello.'),
        ('Me llamo Nadia.', 'Hola, me llamo Nadia.', 'Hola, me llamo Julia.', 'Hola.'),
        ('Je m’appelle Nadia.', 'Bonjour, je m’appelle Nadia.', 'Bonjour, je m’appelle Julia.', 'Bonjour.'),
        ('Mi chiamo Nadia.', 'Ciao, mi chiamo Nadia.', 'Ciao, mi chiamo Julia.', 'Ciao.'),
    ),
    'pedido': (
        ('Can I have some water?', 'Can I have some water, please?', 'Can I have some juice, please?', 'Can I have something?'),
        ('¿Me puede dar agua?', '¿Me puede dar agua, por favor?', '¿Me puede dar jugo, por favor?', '¿Me puede dar algo?'),
        ('Puis-je avoir de l’eau ?', 'Puis-je avoir de l’eau, s’il vous plaît ?', 'Puis-je avoir du jus, s’il vous plaît ?', 'Puis-je avoir quelque chose ?'),
        ('Posso avere dell’acqua?', 'Posso avere dell’acqua, per favore?', 'Posso avere del succo, per favore?', 'Posso avere qualcosa?'),
    ),
}


def optional_additions():
    goals = {'apresentacao':'Informar o próprio nome. A saudação é opcional.',
             'pedido':'Pedir água. A marca de cortesia é opcional.'}
    for category, translations in ADDITIONS.items():
        group = f'authorial-optional-{category}-v1'
        for lang, (reference, *answers) in zip(LANGUAGES, translations, strict=True):
            for label, answer in zip(('equivalente','diferente','parcial'), answers, strict=True):
                yield dict(id=f'{group}-{lang}-{label}', group=group, language=lang, category=category,
                           objective=goals[category], reference=reference, accepted=[reference],
                           answer=answer, expected=label, human=False,
                           provenance={'type':'authorial','source_base_id':group})


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ('database', 'history', 'baseline', 'encoder', 'output'):
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    history = json.loads(args.history.read_text())
    previous = json.loads(args.baseline.read_text())
    indexed = {row['id']: row for row in history['train']}
    assert sha(args.encoder/'model.safetensors') == previous['encoder_sha256']
    legacy = [dict(indexed[row['id']], **row) for row in previous['rows']]
    legacy = [row for row in legacy if row['id'] != 'AC-049'
              and not (row['rules_accepted'] or variant(row))]
    campaign = FourLanguages(Store(args.database))
    with campaign.store.db() as connection:
        inventory, conflicts = campaign._inventory(connection)
    if conflicts:
        raise ValueError('Famílias cruzam partições.')
    candidates = []
    for item in inventory:
        case = item['case']
        if item['role'] != 'train' or not case['group'].startswith('paraphrase-contrast-v1-') or case['discarded']:
            continue
        if case['answer'] in case['accepted']:
            continue
        verdict = (item['review'] or {}).get('verdict', case['proposed_verdict'])
        if verdict not in ('equivalente', 'parcial', 'diferente'):
            continue
        candidates.append(dict(input_v2(case), id=case['id'], group=case['group'], provenance=case['provenance'],
                               category=case['category'], expected=verdict, human=bool(item['review'])))
    candidates.extend(optional_additions())
    groups = campaign_families(legacy + candidates)
    if {groups[r['id']] for r in legacy} & {groups[r['id']] for r in candidates}:
        raise ValueError('Há famílias compartilhadas entre a base antiga e os contrastes.')
    matrix = embeddings(legacy + candidates, args.encoder)
    y = np.asarray([r['expected'] == 'equivalente' for r in legacy + candidates], dtype=int)
    indices = np.arange(len(legacy))
    family = np.asarray([groups[r['id']] for r in candidates])

    def fit(train):
        return LogisticRegression(class_weight='balanced', max_iter=1000, random_state=42).fit(matrix[train], y[train])

    control = fit(indices)
    rows = []
    for group in sorted(set(family)):
        held = np.flatnonzero(family == group)
        train = np.r_[indices, len(legacy) + np.flatnonzero(family != group)]
        updated = fit(train)
        for i in held:
            row = candidates[i]
            vector = matrix[len(legacy)+i:len(legacy)+i+1]
            rows.append(dict(row, family_id=group, control=float(control.predict_proba(vector)[0,1]),
                             retrained=float(updated.predict_proba(vector)[0,1])))
    summary = {}
    for lang in LANGUAGES:
        subset = [r for r in rows if r['language'] == lang]
        positives = sum(r['expected']=='equivalente' for r in subset)
        summary[lang] = {method: dict(
            recovered=sum(r[method]>=.5 and r['expected']=='equivalente' for r in subset),
            equivalents=positives,
            false_accepts=sum(r[method]>=.5 and r['expected']!='equivalente' for r in subset),
            negatives=len(subset)-positives) for method in ('control','retrained')}
    report = dict(scope='unapproved development, leave-one-family-out, fixed uncalibrated threshold 0.5',
                  history_sha256=sha(args.history), baseline_sha256=sha(args.baseline),
                  encoder_sha256=previous['encoder_sha256'], history_count=len(legacy),
                  human_reviewed=sum(r['human'] for r in rows), families=len(set(family)),
                  types=dict(Counter(r['category'] for r in rows)), languages=summary, rows=rows)
    args.output.parent.mkdir(parents=True, exist_ok=True)
    with args.output.open('x') as output:
        json.dump(report, output, ensure_ascii=False, indent=2)
    print(json.dumps(summary, ensure_ascii=False))


if __name__ == '__main__':
    main()
