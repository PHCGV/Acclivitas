"""Replay the reviewed development folds with contextual rules and a binary cascade."""
import argparse
import json
from pathlib import Path
import re

import numpy as np
from sklearn.linear_model import LogisticRegression
from sklearn.model_selection import StratifiedGroupKFold

from acclivitas_bench.domain import digest
from acclivitas_bench import paraphrase_guard
from acclivitas_bench.paraphrase_guard import guard, rejection_reason
from acclivitas_bench.supervised_features import text
from boosting_pawsx import sha
from four_language_benchmark import embeddings
from three_class_diagnostic import summarize

# Narrow development hypotheses. Each substitution requires an explicit objective cue.
VARIANTS = (
    ('where_is', r"\bwhere's\b", 'where is', r'localiza'),
    ('there_is', r"\bthere's\b", 'there is', r'existência'),
    ('she_is_happy', r"\bshe's happy\b", 'she is happy', r'estado emocional'),
    ('gonna', r"\b(?:i'm|i am) gonna\b", 'i am going to', r'conversa informal|aceitar contrações e gonna'),
    ('have_got', r"\bi've got\b", 'i have', r'aceitar have got'),
    ('mom', r'\bmom\b', 'mother', r'aceitar variante informal'),
    ('hi', r'^hi\b', 'hello', r'aceitar saudação informal|preservar a apresentação'),
    ('thanks', r'^thanks for\b', 'thank you for', r'agradecimento'),
    ('have_visited', r"\bi've visited\b", 'i have visited', r'experiência de visita.*permitir contração'),
)


def variant(row):
    if row['language'] != 'en':
        return None
    objective = text(row['objective'])
    if re.search(r'\b(?:por extenso|registro formal|forma obrigatória)\b', objective) and 'sem exigir' not in objective:
        return None
    clean = lambda value: text(value).rstrip('.!?')
    answer = clean(row['answer'])
    references = {clean(value) for value in [row['reference'], *row['accepted']]}
    if ('informar o próprio nome' in objective
            and not re.search(r'sauda|cumpriment|formal|obrigat|por extenso|apenas|somente', objective)):
        statement = re.sub(r'^(?:hi|hello)(?: *[,!.] *| +)', '', answer, count=1)
        expand = lambda value: re.sub(r"^i'm ", "i am ", value)
        if statement and statement != answer and expand(statement) in {expand(value) for value in references}:
            return 'optional_intro_greeting'
    for name, pattern, replacement, cue in VARIANTS:
        changed = re.sub(pattern, replacement, answer)
        if changed != answer and changed in references and re.search(cue, objective):
            return name
    match = re.fullmatch(r'yesterday,? (.+)', answer)
    if match and 'ontem' in objective and match[1]+' yesterday' in references:
        return 'fronted_yesterday'
    return None


def train_and_calibrate(matrix, y, groups, train):
    # Calibration sees only out-of-fold predictions from the outer training families.
    probabilities = np.zeros(len(train))
    inner = StratifiedGroupKFold(n_splits=3, shuffle=True, random_state=42)
    for fit, calibration in inner.split(matrix[train], y[train], groups[train]):
        if set(y[train[fit]]) != {0, 1}:
            raise ValueError('Uma divisão interna perdeu uma classe.')
        estimator = LogisticRegression(class_weight='balanced', max_iter=1000)
        estimator.fit(matrix[train[fit]], y[train[fit]])
        probabilities[calibration] = estimator.decision_function(matrix[train[calibration]])
    calibrator = LogisticRegression(max_iter=1000).fit(probabilities[:, None], y[train])
    calibrated = calibrator.predict_proba(probabilities[:, None])[:, 1]
    positive = y[train] == 1
    best = (-1, 0, 2.)
    for threshold in [*np.unique(calibrated), 2.]:
        accepted = calibrated >= threshold
        false_accepts = int(sum(accepted & ~positive))
        if false_accepts <= .05 * sum(~positive):
            best = max(best, (int(sum(accepted & positive)), -false_accepts, float(threshold)))
    estimator = LogisticRegression(class_weight='balanced', max_iter=1000).fit(matrix[train], y[train])
    return estimator, calibrator, best[-1]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for field in ('snapshot', 'previous', 'encoder', 'output'):
        parser.add_argument(field, type=Path)
    args = parser.parse_args()
    snapshot = json.loads(args.snapshot.read_text())
    baseline = json.loads(args.previous.read_text())
    if (digest(snapshot) != baseline['identity']['snapshot_sha256']
            or sha(args.encoder/'model.safetensors') != baseline['encoder_sha256']):
        parser.error('Retrato ou encoder divergente.')
    indexed = {r['id']:r for r in snapshot['train']}
    rows = [dict(indexed[r['id']], **r) for r in baseline['rows']]
    indices = {r['id']:i for i,r in enumerate(rows)}
    expected = [r['expected'] for r in rows]
    groups = np.asarray([r['family_id'] for r in rows])
    flags = [None if r['rules_accepted'] else variant(r) for r in rows]
    direct = ['correto' if r['rules_accepted'] else 'equivalente' if flag else 'incorreto'
              for r,flag in zip(rows,flags,strict=True)]
    matrix = embeddings(rows,args.encoder)
    y = np.asarray([int(label=='equivalente') for label in expected])
    cascade = direct.copy()
    thresholds = []
    seen = set()
    for fold in baseline['folds']:
        test = {indices[id] for id in fold}
        if seen & test:
            raise ValueError('Caso duplicado nas divisões.')
        seen |= test
        train = np.array([i for i in range(len(rows)) if i not in test and direct[i]=='incorreto'])
        if set(groups[train]) & set(groups[list(test)]):
            raise ValueError('Família cruzou partições.')
        model, calibration, threshold = train_and_calibrate(matrix,y,groups,train)
        thresholds.append(threshold)
        for i in sorted(test):
            if direct[i] != 'incorreto':
                continue
            score = calibration.predict_proba(model.decision_function(matrix[i:i+1])[:,None])[0,1]
            if score >= threshold:
                cascade[i] = 'equivalente'
    if len(seen) != len(rows):
        raise ValueError('Casos ausentes nas divisões.')
    predictions = dict(e5=[r['e5_logistic'] for r in rows], contextual=direct, cascade=cascade)
    vetoes = [None if r['rules_accepted'] else guard(r) for r in rows]
    protected = ['incorreto' if veto else label for label,veto in zip(cascade,vetoes,strict=True)]
    predictions['guarded_cascade'] = protected
    rules_source = Path(__file__).resolve().parents[2]/'android/core/src/main/kotlin/br/com/pausa/core/StudyRules.kt'
    report = dict(study_rules_sha256=sha(rules_source), variants_sha256=sha(Path(__file__)),
                  guard_sha256=sha(Path(paraphrase_guard.__file__)), contextual_languages=['en'],
                  source_report_sha256=sha(args.previous),
                  scope='English development; contextual rules designed after inspecting this cohort',
                  identity=baseline['identity'], encoder_sha256=baseline['encoder_sha256'],
                  folds=baseline['folds'], thresholds=thresholds,
                  methods={name:summarize(expected, values) for name,values in predictions.items()},
                  rows=[dict(id=r['id'], family_id=r['family_id'], expected=expected[i], variant=flags[i], veto=vetoes[i],
                             reason=rejection_reason(r,vetoes[i]) if protected[i]=='incorreto' else None,
                             **{name:values[i] for name,values in predictions.items()})
                        for i,r in enumerate(rows)])
    args.output.parent.mkdir(parents=True,exist_ok=True)
    with args.output.open('x') as out:
        json.dump(report,out,ensure_ascii=False,indent=2)


if __name__ == '__main__':
    main()
