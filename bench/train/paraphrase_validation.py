"""Audit candidates and evaluate the paraphrase cascade on separate reviewed families."""
import argparse
from collections import Counter
from contextlib import redirect_stdout
from io import StringIO
import json
from pathlib import Path

import numpy as np
from sklearn.linear_model import LogisticRegression

from acclivitas_bench.domain import digest
from acclivitas_bench.four_languages import FourLanguages, LANGUAGES, QUOTAS, usable
from acclivitas_bench.multilingual import input_v2, language
from acclivitas_bench.paraphrase_guard import guard, rejection_reason
from acclivitas_bench.runner import BASELINE
from acclivitas_bench.store import Store
from acclivitas_bench.training_contract import campaign_families
from acclivitas_bench.worker import rules
from boosting_pawsx import sha
from four_language_benchmark import embeddings
from paraphrase_recovery import variant
from three_class_diagnostic import classify, summarize

CLASSES = ('correto', 'equivalente', 'incorreto')


def calibrate(probabilities, rows, guarded):
    best = (-1, 0, 2.)
    feasible = False
    for threshold in [*np.unique(probabilities), 2.]:
        labels = decide(rows, probabilities, threshold, guarded)
        scores = summarize([r['expected'] for r in rows], labels)
        if scores['false_accepts'] <= .05 * scores['recall']['incorreto']['count']:
            feasible = True
            best = max(best, (scores['recall']['equivalente']['correct'], -scores['false_accepts'], float(threshold)))
    return best[-1], feasible


def decide(rows, scores, threshold, guarded=False):
    return ['correto' if r['direct'] else 'incorreto' if guarded and r['veto']
            else 'equivalente' if r['variant'] or score >= threshold else 'incorreto'
            for r,score in zip(rows,scores,strict=True)]


def collect(store, prior):
    campaign = FourLanguages(store)
    with store.db() as connection:
        if campaign._campaign(connection)['test_opened']:
            raise ValueError('A campanha já abriu o teste reservado.')
        inventory, conflicts = campaign._inventory(connection)
    if conflicts:
        raise ValueError('Famílias cruzam partições.')
    active = [r for r in inventory if not r['case']['discarded'] and r['role'] in ('train','calibration','validation')]
    reviewed = [r for r in active if usable(r) and (r['case']['id'] != 'AC-049' or r['review']['revision'] > 1)]
    # Distinct synthetic IDs allow linking the historic versions even when IDs recur.
    old = [dict(r,id=f'historic-{r["id"]}') for r in prior]
    groups = campaign_families([r['case'] for r in active]+old)
    historic = {groups[r['id']] for r in old}
    frozen = [dict(input_v2(r['case']), id=r['case']['id'], version=r['case']['version'],
                   family_id=groups[r['case']['id']], role=r['role'], original=r['review']['verdict'],
                   review_revision=r['review']['revision'], category=r['case']['category'])
              for r in reviewed if r['role']=='train' or groups[r['case']['id']] not in historic]
    with redirect_stdout(StringIO()):
        results = rules(frozen,[str(BASELINE)]) if frozen else {}
    partitions = {role:{lang:[] for lang in LANGUAGES} for role in ('train','calibration','validation')}
    conflicts = []
    for row in frozen:
        event = results[row['id']]
        if event['status'] != 'ok':
            raise ValueError(f'StudyRules falhou em {row["id"]}.')
        row['direct'] = event['raw']=='true'
        row['expected'] = classify(row['original'],row['direct'])
        if row['direct'] and row['expected']=='incorreto':
            conflicts.append(row['id'])
        row['variant'] = variant(row)
        row['veto'] = guard(row)
        partitions[row['role']][row['language']].append(row)
    pending = {}
    for role,languages in partitions.items():
        pending[role] = {}
        for lang,rows in languages.items():
            counts = Counter(r['expected'] for r in rows)
            pending[role][lang] = {label:max(0,QUOTAS[role]-counts[label]) for label in CLASSES}
            languages[lang] = [r for label in CLASSES for r in [v for v in rows if v['expected']==label][:QUOTAS[role]]]
    return partitions,pending,conflicts


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ('database','history','encoder','output'):
        parser.add_argument(name,type=Path)
    args = parser.parse_args()
    history = json.loads(args.history.read_text())
    partitions,pending,conflicts = collect(Store(args.database), history['train']+history['evaluation'])
    report = dict(pending=pending, review_conflicts=conflicts, reserved_opened=False, approved=False,
                  snapshot_sha256=digest(partitions), historic_sha256=sha(args.history),
                  encoder_sha256=sha(args.encoder/'model.safetensors'),
                  contextual_languages=['en'])
    if conflicts or any(n for roles in pending.values() for counts in roles.values() for n in counts.values()):
        report['status'] = 'awaiting_human_reviews'
    else:
        train = [r for rows in partitions['train'].values() for r in rows if not (r['direct'] or r['variant'])]
        calibration = [r for rows in partitions['calibration'].values() for r in rows]
        validation = [r for rows in partitions['validation'].values() for r in rows]
        matrix = embeddings(train+calibration+validation,args.encoder)
        x,c,v = np.split(matrix,[len(train),len(train)+len(calibration)])
        model = LogisticRegression(class_weight='balanced',max_iter=1000).fit(
            x,[r['expected']=='equivalente' for r in train])
        eligible = np.array([not (r['direct'] or r['variant']) for r in calibration])
        sigmoid = LogisticRegression(max_iter=1000).fit(model.decision_function(c[eligible])[:,None],
            [r['expected']=='equivalente' for r,keep in zip(calibration,eligible,strict=True) if keep])
        scores = sigmoid.predict_proba(model.decision_function(v)[:,None])[:,1]
        calibration_scores = sigmoid.predict_proba(model.decision_function(c)[:,None])[:,1]
        report.update(status='validation_complete',languages={},rows=[])
        for lang in LANGUAGES:
            dev = [i for i,r in enumerate(calibration) if r['language']==lang]
            test = [i for i,r in enumerate(validation) if r['language']==lang]
            rows = [validation[i] for i in test]
            expected = [r['expected'] for r in rows]
            report['languages'][lang] = {}
            for name,guarded in [('contextual',False),('cascade',False),('guarded',True)]:
                threshold, feasible = calibrate(calibration_scores[dev],[calibration[i] for i in dev],guarded)
                if name=='contextual':
                    threshold = 2.
                prediction = decide(rows,scores[test],threshold,guarded)
                report['languages'][lang][name] = dict(summarize(expected,prediction),threshold=threshold,
                                                       calibration_feasible=feasible)
                report['rows'].extend(dict(id=r['id'],language=lang,category=r['category'],method=name,
                                           expected=r['expected'],predicted=p,
                                           reason=rejection_reason(r,r['veto'] if guarded else None) if p=='incorreto' else None)
                                      for r,p in zip(rows,prediction,strict=True))
        report['validation_passed'] = all(
            m['calibration_feasible'] and m['correct'] >= .8*m['count'] and m['correct']>=base['correct']
            and m['false_accepts'] <= .05*m['recall']['incorreto']['count']
            and all(v['correct']>=.7*v['count'] for v in m['recall'].values())
            for methods in report['languages'].values()
            for m,base in [(methods['guarded'],methods['contextual'])])
        report['validation_passed'] &= sum(m['guarded']['recall']['equivalente']['correct']
                                          -m['contextual']['recall']['equivalente']['correct']
                                          for m in report['languages'].values()) > 0
        report['partitions'] = partitions
        report['binary_model'] = dict(coef=model.coef_.tolist(), intercept=model.intercept_.tolist(),
                                      calibration_coef=sigmoid.coef_.tolist(), calibration_intercept=sigmoid.intercept_.tolist())
    args.output.parent.mkdir(parents=True,exist_ok=True)
    with args.output.open('x') as file:
        json.dump(report,file,ensure_ascii=False,indent=2)
    print(report['status'])


if __name__ == '__main__':
    main()
