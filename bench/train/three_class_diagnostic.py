"""Compare the three-class correction policy on the previous human-reviewed folds."""
import argparse
from contextlib import redirect_stdout
from io import StringIO
import json
from pathlib import Path

import numpy as np
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import confusion_matrix, f1_score

from acclivitas_bench.domain import digest
from acclivitas_bench.runner import BASELINE
from acclivitas_bench.worker import rules
from boosting_pawsx import estimator, sha
from four_language_benchmark import embeddings, text_features
from gemma_random_forest import read_results, verdict

CLASSES = ('equivalente', 'correto', 'incorreto')


def classify(label, rules_accept):
    if label == 'equivalente':
        return 'correto' if rules_accept else 'equivalente'
    if label in ('parcial', 'diferente'):
        return 'incorreto'
    return 'indisponível'


def summarize(expected, predicted):
    labels = (*CLASSES, 'indisponível')
    accept = {'equivalente', 'correto'}
    return dict(correct=sum(y == p for y,p in zip(expected,predicted,strict=True)),
                count=len(expected),
                macro_f1=f1_score(expected,predicted,labels=CLASSES,average='macro',zero_division=0),
                recall={c:dict(correct=sum(y==p==c for y,p in zip(expected,predicted)), count=expected.count(c))
                        for c in CLASSES},
                false_accepts=sum(y=='incorreto' and p in accept for y,p in zip(expected,predicted)),
                false_rejects=sum(y in accept and p=='incorreto' for y,p in zip(expected,predicted)),
                unavailable=predicted.count('indisponível'),
                confusion_labels=labels, confusion=confusion_matrix(expected,predicted,labels=labels).tolist())


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ('source','previous','encoder','output'):
        parser.add_argument(name,type=Path)
    args = parser.parse_args()
    snapshot = json.loads((args.source/'snapshot.json').read_text())
    previous = json.loads(args.previous.read_text())
    identity = previous['identity']
    if digest(snapshot) != identity['snapshot_sha256'] or sha(args.encoder/'model.safetensors') != previous['encoder_sha256']:
        parser.error('Retrato ou encoder divergente.')
    rows = snapshot['train']
    cached = read_results(args.source/'gemma.jsonl',rows+snapshot['evaluation'])
    with redirect_stdout(StringIO()):
        rule_results = rules(rows,[str(BASELINE)])
    ids = [r['id'] for r in rows]
    if any(rule_results[id]['status']!='ok' for id in ids):
        raise ValueError('StudyRules não avaliou todos os casos.')
    matched = [rule_results[id]['raw']=='true' for id in ids]
    expected = [classify(r['target']['parecer'],match) for r,match in zip(rows,matched,strict=True)]
    y = np.array([CLASSES.index(label) for label in expected])
    predictions = {'gemma_mapeado':[classify(verdict(cached[id]),match) for id,match in zip(ids,matched)]}
    indices = {id:i for i,id in enumerate(ids)}
    folds = [[indices[id] for id in fold] for fold in previous['folds']]
    if sorted(i for fold in folds for i in fold) != list(range(len(rows))):
        raise ValueError('Divisões não cobrem os mesmos casos.')
    semantic = embeddings(rows,args.encoder)
    for name,matrix in [('random_forest',text_features(rows)),('xgboost',text_features(rows)),('e5_logistic',semantic)]:
        predicted = [None]*len(rows)
        for test in folds:
            held_out = set(test)
            train = [i for i in range(len(rows)) if i not in held_out]
            if {rows[i]['family_id'] for i in train} & {rows[i]['family_id'] for i in test}:
                raise ValueError('Família cruzou partições.')
            if len(set(y[train])) != len(CLASSES):
                raise ValueError('Uma divisão não contém as três classes.')
            model = LogisticRegression(max_iter=1000,random_state=42) if name=='e5_logistic' else estimator(name)
            model.fit(matrix[train],y[train])
            for index,label in zip(test,model.predict(matrix[test]),strict=True):
                predicted[index] = CLASSES[label]
        predictions[name] = predicted
    report = dict(scope='English development, unchanged grouped folds', identity=identity,
                  folds=previous['folds'], encoder_sha256=previous['encoder_sha256'],
                  rules_conflicts=[id for id,match,label in zip(ids,matched,expected) if match and label=='incorreto'],
                  methods={name:summarize(expected,predicted) for name,predicted in predictions.items()},
                  rows=[dict(id=id, expected=expected[i], original=rows[i]['target']['parecer'],
                             rules_accepted=matched[i], **{name:pred[i] for name,pred in predictions.items()})
                        for i,id in enumerate(ids)])
    args.output.parent.mkdir(parents=True,exist_ok=True)
    with args.output.open('x') as output:
        json.dump(report,output,ensure_ascii=False,indent=2)
    print(json.dumps(report['methods'],ensure_ascii=False))


if __name__ == '__main__':
    main()
