"""Evaluate the official Gemma + Random Forest strategy on a frozen development snapshot."""
import argparse
import csv
import importlib.metadata
import json
from pathlib import Path
import subprocess
import sys

import numpy as np
from sklearn.metrics import confusion_matrix, f1_score

from acclivitas_bench.domain import Judgment, VERDICTS, digest, dumps
from acclivitas_bench.multilingual import CAMPAIGN_ID, INSTRUCTION, OFFICIAL_CORRECTION_STRATEGY
from acclivitas_bench.prompts import get_prompt
from acclivitas_bench.store import Store
from acclivitas_bench.supervised_features import NumericFeatures
from acclivitas_bench.training_contract import CLASSES, campaign_families, family_intervals, quality_gate
from acclivitas_bench.training_store import TrainingStore
from acclivitas_bench.worker import PREFIX
from boosting_pawsx import CONFIG, FOREST_PARAMS, estimator, sha

PROMPT = dict(instruction=INSTRUCTION, transport='conversation-v3', examples=[],
              response_schema=Judgment.model_json_schema(), constraint_provider='ll_guidance')
PROMPT['sha256'] = digest(PROMPT)
PROMPT_WITH_EXAMPLES = get_prompt('teacher-v6')
PROMPT_WITH_EXAMPLES['instruction'] = PROMPT_WITH_EXAMPLES['instruction'].replace(
    'this English exercise', 'this exercise in the indicated language')
PROMPT_WITH_EXAMPLES['sha256'] = digest({k: v for k, v in PROMPT_WITH_EXAMPLES.items() if k != 'sha256'})
PROMPTS = {'multilingual-v1': PROMPT, 'multilingual-examples-v2': PROMPT_WITH_EXAMPLES}


def inference_inputs(row):
    fields = ('id', 'version', 'objective', 'reference', 'accepted', 'answer', 'language', 'locale', 'register')
    case = {k: row[k] for k in fields if k in row}
    # The shared conversation transport serializes the four pedagogical fields.
    case['objective'] = 'Idioma: '+case['language']+'. '+case['objective']
    for field in ('locale', 'register'):
        if field in case:
            case['objective'] += f' {field}: {case[field]}.'
    return case


def load_development(database, snapshot_id, diagnostic):
    store = TrainingStore(Store(database), CAMPAIGN_ID)
    if snapshot_id:
        snapshot = store.snapshot(snapshot_id)
        if snapshot['role'] != 'development':
            raise ValueError('Use um retrato de desenvolvimento com revisão e explicação aprovadas.')
        return snapshot['cases']['train'], snapshot['cases']['validation'], snapshot['sha256']
    if not diagnostic:
        raise ValueError('Informe o retrato aprovado ou execute o diagnóstico explicitamente.')
    with store.store.db() as conn:
        rows, conflicts = store._inventory(conn)
    if conflicts:
        raise ValueError('Famílias cruzam partições.')
    train = []
    for row in rows:
        if row['role'] != 'train' or row['reason'] not in (None, 'target_missing', 'target_unapproved', 'target_stale'):
            continue
        case = row['case']
        # Diagnostic fit uses human judgments even when the explanation target is still pending.
        train.append(dict(case, language=case['provenance'].get('language', 'en'),
                          family_id=row['family_id'], review=row['review'],
                          target={'parecer': row['review']['verdict']}))
    return train, [], digest(train)


def read_results(path, rows):
    versions = {r['id']: r['version'] for r in rows}
    results = {}
    for line in path.read_text().splitlines() if path.exists() else ():
        if not line.startswith(PREFIX):
            continue
        event = json.loads(line[len(PREFIX):])
        if event['type'] != 'result':
            continue
        case_id = event['case_id']
        if case_id in results or case_id not in versions or event['version'] != versions[case_id]:
            raise ValueError('Registro duplicado ou incompatível com o retrato.')
        results[case_id] = event
    return results


def gemma(folder, rows, model, *, prompt=PROMPT, replay=False, resume=False):
    cache = folder / 'cache'
    log_path = folder/'gemma.jsonl'
    previous = read_results(log_path, rows) if replay or resume else {}
    pending = [r for r in rows if r['id'] not in previous]
    job = dict(cases=list(map(inference_inputs, pending)), evaluators=['gemma'],
               model_path=str(model.resolve()), config=CONFIG, prompt_spec=prompt,
               audit_path=str(folder/'inputs.jsonl'), cache=str(cache))
    request = dumps(job)
    if not replay and pending:
        cache.mkdir(exist_ok=resume)
        mode = 'a' if resume else 'w'
        with log_path.open(mode) as out, (folder/'worker.log').open(mode) as log:
            subprocess.run([sys.executable, '-m', 'acclivitas_bench.worker'], input=request, text=True,
                           stdout=out, stderr=log, check=True, timeout=3600)
    result = read_results(log_path, rows)
    if len(result) != len(rows):
        raise ValueError('Gemma não concluiu todos os casos. Consulte worker.log e gemma.jsonl.')
    return result


def verdict(event):
    return (event['output'] or {}).get('parecer') if event['status'] == 'ok' else None


def features(rows, events):
    signals = [[verdict(events[row['id']]) == label for label in (*VERDICTS, None)] for row in rows]
    return np.column_stack((NumericFeatures().transform(rows), signals))


def combine(gemma_label, forest_label):
    # Only joint evidence may grant credit. No Gemma explanation is shown for a conflicting decision.
    return gemma_label if gemma_label == forest_label and gemma_label in CLASSES else 'incerto'


def equivalence_veto(gemma_label, forest_label):
    if gemma_label is None:
        return 'indisponível'
    if gemma_label == 'equivalente' and forest_label != 'equivalente':
        return 'incerto'
    return gemma_label


def metrics(rows, grades):
    expected = [row['expected'] for row in rows]
    predicted = [row['predicted'] for row in rows]
    labels = [*CLASSES, 'incerto', 'indisponível']
    return dict(gate=quality_gate(rows, grades, 'validation'),
                macro_f1=f1_score(expected, predicted, labels=CLASSES, average='macro', zero_division=0),
                confusion_labels=labels, confusion=confusion_matrix(expected, predicted, labels=labels).tolist(),
                intervals=family_intervals(rows), abstentions=predicted.count('incerto'),
                false_rejections=sum(r['expected'] == 'equivalente' and r['predicted'] in ('parcial', 'diferente') for r in rows),
                missed_equivalences=sum(r['expected'] == 'equivalente' and r['predicted'] != 'equivalente' for r in rows),
                unavailable=predicted.count('indisponível'))


def evaluate(train, evaluation, events):
    usable = [row for row in train if verdict(events[row['id']]) in CLASSES]
    labels = [row['target']['parecer'] for row in usable]
    if set(labels) != set(CLASSES):
        raise ValueError('O treino com parecer Gemma válido precisa conter as três classes humanas.')
    forest = estimator('random_forest').fit(features(usable, events), labels)
    eligible = [row for row in evaluation if verdict(events[row['id']]) in CLASSES]
    forest_labels = dict(zip([row['id'] for row in eligible], forest.predict(features(eligible, events)))) if eligible else {}
    outcomes = []
    for row in evaluation:
        event = events[row['id']]
        base = verdict(event)
        random_forest = forest_labels.get(row['id'])
        outcomes.append(dict(case_id=row['id'], version=row['version'], family_id=row['family_id'], language=row['language'],
                             category=row['category'], expected=row['target']['parecer'],
                             status=event['status'], gemma=base or 'indisponível', random_forest=random_forest,
                             hybrid=combine(base, random_forest) if base else 'indisponível',
                             equivalence_veto=equivalence_veto(base, random_forest),
                             elapsed_s=event['elapsed_s']))
    return usable, forest, outcomes


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('database', type=Path)
    parser.add_argument('model', type=Path)
    parser.add_argument('output', type=Path)
    parser.add_argument('--snapshot')
    parser.add_argument('--flores', type=Path)
    parser.add_argument('--diagnostic', action='store_true')
    parser.add_argument('--prompt', choices=PROMPTS, default='multilingual-v1')
    continuation = parser.add_mutually_exclusive_group()
    continuation.add_argument('--replay', action='store_true', help='Recalcule o relatório usando os registros da mesma execução.')
    continuation.add_argument('--resume', action='store_true', help='Processe somente casos ainda sem resultado na mesma execução.')
    args = parser.parse_args()
    prompt = PROMPTS[args.prompt]
    if bool(args.snapshot) == args.diagnostic:
        parser.error('Escolha exatamente um modo: --snapshot ou --diagnostic.')
    if args.resume or args.replay:
        frozen_input = json.loads((args.output/'snapshot.json').read_text())
        train = frozen_input['train']
        validation = [row for row in frozen_input['evaluation'] if not row.get('provenance', {}).get('evaluation_only')]
        snapshot_hash = frozen_input['campaign_snapshot_sha256']
        if args.snapshot:
            stored = TrainingStore(Store(args.database), CAMPAIGN_ID).snapshot(args.snapshot)
            if stored['sha256'] != snapshot_hash or stored['role'] != 'development':
                parser.error('O ID informado não corresponde ao retrato de desenvolvimento da execução.')
        elif validation:
            parser.error('A execução original usou um retrato de desenvolvimento.')
    else:
        train, validation, snapshot_hash = load_development(args.database, args.snapshot, args.diagnostic)
    external = json.loads(args.flores.read_text()) if args.flores else []
    if any(not row['provenance'].get('evaluation_only') for row in external):
        parser.error('O arquivo externo deve conter somente casos de avaliação.')
    challenge = [dict(row, version=1, language=row['provenance']['language'],
                      target={'parecer': row['proposed_verdict']}) for row in external]
    evaluation = validation + challenge
    all_rows = train + evaluation
    if not train or not evaluation or len({r['id'] for r in all_rows}) != len(all_rows):
        parser.error('Treino e avaliação precisam ter casos únicos e disponíveis.')
    # Retain the frozen campaign families and merge any links introduced by the external challenge.
    grouped = campaign_families([dict(row, group=row.get('family_id', row.get('group'))) for row in all_rows])
    if {grouped[r['id']] for r in train} & {grouped[r['id']] for r in evaluation}:
        parser.error('Sobreposição de famílias entre treino e avaliação.')
    evaluation = [dict(r, family_id=grouped[r['id']]) for r in evaluation]
    frozen = dict(train=train, evaluation=evaluation, campaign_snapshot_sha256=snapshot_hash)
    model_hash = sha(args.model)
    identity = dict(model_sha256=model_hash, prompt_sha256=prompt['sha256'], model_configuration=CONFIG,
                    snapshot_sha256=digest(frozen))
    identity_path = args.output/'inference.json'
    if args.replay or args.resume:
        if json.loads(identity_path.read_text()) != identity:
            parser.error('Modelo, prompt ou retrato diferem da execução original.')
    else:
        args.output.mkdir(parents=True)
        identity_path.write_text(dumps(identity)+'\n')
        (args.output/'snapshot.json').write_text(dumps(frozen)+'\n')
    events = gemma(args.output, train + evaluation, args.model, prompt=prompt, replay=args.replay, resume=args.resume)
    usable, forest, rows = evaluate(train, evaluation, events)
    # Only an approved development snapshot can produce a fitted artifact for further validation.
    if args.snapshot:
        import joblib
        joblib.dump(forest, args.output/'forest.joblib')
    cohorts = {}
    for name, ids in [('validação humana', {r['id'] for r in validation}),
                      ('FLORES+ com pareceres propostos', {r['id'] for r in challenge})]:
        for lang in ('en', 'es'):
            subset = [r for r in rows if r['case_id'] in ids and r['language'] == lang]
            if subset:
                cohorts[f'{name} / {lang}'] = {
                    key: metrics([dict(r, predicted=r[key]) for r in subset], {})
                    for key in ('gemma', 'hybrid', 'equivalence_veto')
                }
    report = dict(strategy=OFFICIAL_CORRECTION_STRATEGY, mode='diagnostic' if args.diagnostic else 'development',
                  model_sha256=model_hash, snapshot_sha256=digest(frozen),
                  model_configuration=CONFIG, prompt=prompt, forest_configuration=FOREST_PARAMS,
                  forest_sha256=sha(args.output/'forest.joblib') if args.snapshot else None,
                  external_sha256=sha(args.flores) if args.flores else None,
                  features=NumericFeatures.names+list(VERDICTS)+['unavailable'],
                  versions={name: importlib.metadata.version(name) for name in ('scikit-learn','litert-lm-api')},
                  fitted_ids=[r['id'] for r in usable], train_count=len(train), cohorts=cohorts, rows=rows,
                  approved_for_android=False)
    (args.output/'report.json').write_text(json.dumps(report, ensure_ascii=False, indent=2)+'\n')
    with (args.output/'predictions.csv').open('w', newline='') as output:
        writer = csv.DictWriter(output, fieldnames=list(rows[0]))
        writer.writeheader()
        writer.writerows(rows)
    print(json.dumps({name: {key: v['gate']['accuracy'] for key, v in values.items()}
                      for name, values in cohorts.items()}, ensure_ascii=False, indent=2))


if __name__ == '__main__':
    main()
