from pathlib import Path
import json
import sys

import pytest

pytest.importorskip('sklearn')
train_dir = Path(__file__).resolve().parents[1] / 'train'
sys.path.insert(0, str(train_dir))
try:
    from gemma_random_forest import PREFIX, combine, equivalence_veto, evaluate, gemma, metrics
finally:
    sys.path.remove(str(train_dir))


@pytest.mark.parametrize('gemma,forest,expected', [
    ('equivalente', 'equivalente', 'equivalente'),
    ('equivalente', 'diferente', 'incerto'),
    ('diferente', 'equivalente', 'incerto'),
    ('incerto', None, 'incerto'),
    (None, 'equivalente', 'incerto'),
    ('parcial', 'parcial', 'parcial'),
])
def test_agreement_policy(gemma, forest, expected):
    assert combine(gemma, forest) == expected


@pytest.mark.parametrize('gemma,forest,expected', [
    ('equivalente', 'equivalente', 'equivalente'),
    ('equivalente', 'diferente', 'incerto'),
    ('equivalente', None, 'incerto'),
    ('parcial', 'diferente', 'parcial'),
    ('diferente', 'equivalente', 'diferente'),
    ('incerto', 'equivalente', 'incerto'),
    (None, 'equivalente', 'indisponível'),
])
def test_equivalence_veto(gemma, forest, expected):
    assert equivalence_veto(gemma, forest) == expected


def test_technical_failures_and_abstentions_stay_in_denominator():
    rows = [
        dict(case_id='a', family_id='a', expected='equivalente', predicted='equivalente', status='ok'),
        dict(case_id='b', family_id='b', expected='equivalente', predicted='incerto', status='ok'),
        dict(case_id='c', family_id='c', expected='diferente', predicted='indisponível', status='invalid_output'),
    ]
    result = metrics(rows, {})
    assert result['gate']['accuracy'] == 1 / 3
    assert result['gate']['valid_output_rate'] == 2 / 3
    assert result['gate']['recall']['equivalente'] == 1 / 2
    assert result['abstentions'] == result['unavailable'] == 1
    assert not result['gate']['approved']


def test_forest_does_not_fit_from_evaluation_labels():
    labels = ['equivalente', 'parcial', 'diferente']
    rows = [dict(id=str(i), version=1, family_id=str(i), reference='I have two tickets.',
                 accepted=['I have two tickets.'], answer=answer, target={'parecer': labels[i % 3]},
                 language='en', category='quantidade')
            for i, answer in enumerate(['I have a pair of tickets.', 'I have tickets.', 'I have three tickets.'] * 8)]
    events = {row['id']: dict(status='ok', output={'parecer': row['target']['parecer']}, elapsed_s=.1)
              for row in rows}
    train, test = rows[:18], rows[18:]
    fitted, _, a = evaluate(train, test, events)
    modified = [dict(row, target={'parecer':'diferente'}) for row in test]
    _, _, b = evaluate(train, modified, events)
    assert {r['id'] for r in fitted}.isdisjoint({r['id'] for r in test})
    assert [row['hybrid'] for row in a] == [row['hybrid'] for row in b]


def test_resume_only_runs_missing_cases(tmp_path, monkeypatch):
    rows = [dict(id=id, version=1, language='en', objective='Preservar sentido.') for id in ('a', 'b')]
    path = tmp_path / 'gemma.jsonl'
    original = PREFIX + json.dumps(dict(type='result', case_id='a', version=1, status='invalid_output')) + '\n'
    path.write_text(original)

    def run(*_, input, stdout, **kwargs):
        assert [row['id'] for row in json.loads(input)['cases']] == ['b']
        stdout.write(PREFIX + json.dumps(dict(type='result', case_id='b', version=1, status='ok')) + '\n')

    monkeypatch.setattr('gemma_random_forest.subprocess.run', run)
    results = gemma(tmp_path, rows, tmp_path/'model', resume=True)
    assert set(results) == {'a', 'b'}
    assert path.read_text().startswith(original)
