"""Compare independent baselines on the existing human-reviewed English cohort."""
import argparse
import json
from pathlib import Path

import numpy as np
from sklearn.linear_model import LogisticRegression
from sklearn.model_selection import StratifiedGroupKFold

from acclivitas_bench.domain import digest
from four_language_benchmark import CLASSES, embeddings, metrics, text_features
from boosting_pawsx import estimator, sha
from gemma_random_forest import read_results, verdict


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('source', type=Path)
    parser.add_argument('encoder', type=Path)
    parser.add_argument('output', type=Path)
    args = parser.parse_args()
    snapshot = json.loads((args.source/'snapshot.json').read_text())
    identity = json.loads((args.source/'inference.json').read_text())
    if digest(snapshot) != identity['snapshot_sha256']:
        parser.error('Retrato divergente.')
    rows = snapshot['train']
    events = read_results(args.source/'gemma.jsonl', rows + snapshot['evaluation'])
    y = np.array([CLASSES.index(r['target']['parecer']) for r in rows])
    groups = [r['family_id'] for r in rows]
    lexical = text_features(rows)
    semantic = embeddings(rows, args.encoder)
    folds = list(StratifiedGroupKFold(n_splits=3, shuffle=True, random_state=42).split(lexical,y,groups))
    predictions = {'gemma': [verdict(events[r['id']]) or 'indisponível' for r in rows]}
    for method, matrix in [('random_forest', lexical), ('xgboost', lexical), ('e5_logistic', semantic)]:
        labels = [None] * len(rows)
        for train,test in folds:
            assert {groups[i] for i in train}.isdisjoint(groups[i] for i in test)
            model = LogisticRegression(max_iter=1000, random_state=42) if method == 'e5_logistic' else estimator(method)
            model.fit(matrix[train],y[train])
            for index,label in zip(test,model.predict(matrix[test]),strict=True):
                assert labels[index] is None
                labels[index] = CLASSES[label]
        assert all(labels)
        predictions[method] = labels
    report = dict(scope='English development only, uncalibrated group CV', identity=identity,
                  encoder_sha256=sha(args.encoder/'model.safetensors'),
                  folds=[[rows[i]['id'] for i in test] for _,test in folds], methods={})
    for name, labels in predictions.items():
        results = [dict(case_id=r['id'], family_id=r['family_id'], expected=r['target']['parecer'],
                        predicted=label, status=events[r['id']]['status'] if name=='gemma' else 'ok')
                   for r,label in zip(rows,labels,strict=True)]
        report['methods'][name] = dict(metrics=metrics(results,{}),rows=results)
    args.output.parent.mkdir(parents=True,exist_ok=True)
    with args.output.open('x') as output:
        json.dump(report,output,ensure_ascii=False,indent=2)


if __name__ == '__main__':
    main()
