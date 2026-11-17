"""Paired binary comparison using frozen human reviews and Gemma v6."""
import argparse
import json
from pathlib import Path
import sqlite3

import numpy as np
from sklearn.metrics import accuracy_score, confusion_matrix, f1_score

from acclivitas_bench.supervised_features import NumericFeatures
from boosting_pawsx import PARAMS, VERDICTS, estimator

RUN = '07774d3d3bd742058877c22773726f31'


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('database', type=Path)
    parser.add_argument('output', type=Path)
    parser.add_argument('--method', choices=['xgboost', 'random_forest'], default='xgboost')
    args = parser.parse_args()
    method = args.method
    with sqlite3.connect(args.database.resolve().as_uri()+'?mode=ro', uri=True) as connection:
        raw_manifest, raw_cases = connection.execute('SELECT manifest,cases FROM runs WHERE id=? AND status=?',
                                                      (RUN, 'completed')).fetchone()
    snapshot = json.loads(raw_manifest)['snapshot']
    cases = json.loads(raw_cases)
    ids = [c['id'] for c in cases]
    matrix = NumericFeatures().transform(cases)
    cache = snapshot['cached']['gemma_v6']
    verdicts = [(cache.get(id, {}).get('output') or {}).get('parecer') for id in ids]
    signals = np.asarray([[verdict == label for label in (*VERDICTS, None)] for verdict in verdicts], dtype=float)
    truth = np.array([int(snapshot['labels'][id] == 'equivalente') for id in ids])
    predictions = {'gemma': [int(v == 'equivalente') if v in VERDICTS[:3] else -1 for v in verdicts]}
    indices = {id: i for i, id in enumerate(ids)}
    for name, features in [(method, matrix), ('gemma+' + method, np.column_stack((matrix, signals)))]:
        values = np.full(len(ids), -1)
        for fold in snapshot['folds']:
            train = [indices[id] for id in fold['train_ids']]
            test = [indices[id] for id in fold['test_ids']]
            groups = snapshot['families']
            assert {groups[ids[i]] for i in train}.isdisjoint(groups[ids[i]] for i in test)
            assert np.all(values[test] == -1)
            classifier = estimator(method).fit(features[train], truth[train])
            values[test] = classifier.predict(features[test])
        assert np.all(values != -1)
        predictions[name] = values.tolist()
    def metrics(pred):
        return dict(accuracy=accuracy_score(truth, pred), macro_f1=f1_score(truth, pred, labels=[0,1], average='macro'),
                    false_accepts=sum(int(y == 0 and p == 1) for y,p in zip(truth,pred)),
                    false_rejects=sum(int(y == 1 and p == 0) for y,p in zip(truth,pred)),
                    abstentions=pred.count(-1), confusion=confusion_matrix(truth,pred,labels=[0,1,-1]).tolist())
    report = dict(run=RUN, gemma_source=snapshot['sources']['gemma_v6']['run_id'],
                  snapshot_sha256=snapshot['cohort_sha256'], count=len(ids), equivalent=int(truth.sum()),
                  fold_count=len(snapshot['folds']), parameters=PARAMS if method == "xgboost" else estimator(method).get_params(), metrics={k:metrics(v) for k,v in predictions.items()},
                  rows=[dict(id=id, expected=int(truth[i]), **{k:v[i] for k,v in predictions.items()}) for i,id in enumerate(ids)])
    args.output.write_text(json.dumps(report, ensure_ascii=False, indent=2)+'\n')
    print(json.dumps(report['metrics'], ensure_ascii=False, indent=2))

if __name__ == '__main__':
    main()
