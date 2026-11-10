import json
from copy import deepcopy
import pytest
from acclivitas_bench.store import Store
from acclivitas_bench.supervised import prepare_experiment
from test_supervised_integration import dataset


def test_weights_protocol_freezes_internal_folds_entirely_inside_each_outer_training(tmp_path):
    s=Store(tmp_path/'db.sqlite3');dataset(s)
    r=prepare_experiment(s,{'available':True},protocol='weights-v2');snap=r['manifest']['snapshot']
    assert len(r['manifest']['evaluators'])==9
    assert r['manifest']['config']['weighting']['hard_multiplier']==1.5
    for outer in snap['folds']:
        inners=outer['inner_folds'];assert len(inners)==3
        assert sorted(i for f in inners for i in f['test_ids'])==sorted(outer['train_ids'])
        for f in inners:
            assert set(f['train_ids']+f['test_ids'])<=set(outer['train_ids'])
            assert not set(f['train_ids']+f['test_ids'])&set(outer['test_ids'])
            assert not {snap['families'][i] for i in f['train_ids']}&{snap['families'][i] for i in f['test_ids']}


def test_hard_weights_only_use_internal_predictions_and_training_labels():
    from acclivitas_bench.weighted import hard_weights
    rows=[{'id':'a'},{'id':'b'},{'id':'c'}];labels={'a':'equivalente','b':'diferente','c':'parcial','external':'equivalente'}
    predictions={'a':'diferente','b':'diferente','c':'equivalente'}
    assert hard_weights(rows,labels,predictions,1.5)==[1.5,1,1.5]
    labels['external']='diferente'
    assert hard_weights(rows,labels,predictions,1.5)==[1.5,1,1.5]
    with pytest.raises(ValueError):hard_weights(rows,labels,{'a':'equivalente'},1.5)


def test_class_balance_is_frozen_before_sample_multipliers():
    from acclivitas_bench.weighted import balanced_weights
    assert balanced_weights(['equivalente','diferente','diferente','parcial'])=={'equivalente':4/3,'diferente':2/3,'parcial':4/3}


def test_rules_first_preserves_gemma_when_rules_reject_or_fail_and_never_reads_gold():
    from acclivitas_bench.weighted import rules_first
    def result(label,status='ok'):return dict(status=status,output={'parecer':label,'explicacao_pt':'Original'} if status=='ok' else None,error='fail',elapsed_s=1,raw='')
    assert rules_first(result('equivalente'),result('diferente'))['output']['parecer']=='equivalente'
    assert rules_first(result('diferente'),result('parcial'))['output']['parecer']=='parcial'
    assert rules_first(result(None,'runtime_error'),result(None,'invalid_output'))['status']=='invalid_output'
    assert rules_first(result('diferente'),result('incerto'))['output']['parecer']=='incerto'


def test_weighted_worker_real_results_artifacts_and_report_preserve_all_evaluators(tmp_path):
    import hashlib
    from acclivitas_bench.runner import Runner
    s=Store(tmp_path/'db.sqlite3');dataset(s);runner=Runner(s,tmp_path)
    try:
        run=runner.start_supervised(protocol='weights-v2');runner.thread.join(30)
        saved=s.run(run['id']);assert saved['status']=='completed',saved['message']
        assert len(saved['results'])==18*9
        for row in saved['results']:
            if row['evaluator'].startswith('logistic'):
                d=json.loads(row['raw']);assert row['case_id'] not in d['artifact']['train_ids']
                p=tmp_path/'runs'/run['id']/'artifacts'/d['artifact']['filename']
                assert hashlib.sha256(p.read_bytes()).hexdigest()==d['artifact']['sha256']
                if row['evaluator']=='logistic_equivalent':
                    import joblib
                    model=joblib.load(p).named_steps['model']
                    from acclivitas_bench.weighted import balanced_weights
                    assert model.class_weight==balanced_weights([saved['manifest']['snapshot']['labels'][i] for i in d['artifact']['train_ids']])
                if row['evaluator']=='logistic_hard':
                    a=d['artifact']['weight_audit'];audit=tmp_path/'runs'/run['id']/'artifacts'/a['filename']
                    assert hashlib.sha256(audit.read_bytes()).hexdigest()==a['sha256']
                    values=json.loads(audit.read_text());assert row['case_id'] not in values['sample_weights']
        report=s.create_report(run['id']);assert set(report['summary'])==set(saved['manifest']['evaluators'])
        assert report['summary']['logistic_hard']['coverage']==1
        assert all(r['explanation_kind']=='technical' for r in report['rows'] if r['evaluator'] in ['logistic_hard','rules_first','vote_hard'])
    finally:runner.close()


def test_new_candidates_are_authorial_and_remain_hidden_without_human_review(tmp_path):
    from pathlib import Path
    from acclivitas_bench.domain import Case
    rows=json.loads(Path('bench/data/weight_candidates.json').read_text())
    assert len(rows)==24 and len({r['group'] for r in rows})==8
    assert [r['id'] for r in rows]==[f'AC-{n:03d}' for n in range(101,125)]
    s=Store(tmp_path/'db.sqlite3');s.seed([Case.model_validate(r).model_dump() for r in rows])
    assert all(c['review'] is None and 'proposed_verdict' not in c for c in s.cases())


def test_chat_clarification_creates_an_assisted_review_and_keeps_old_version(tmp_path):
    from test_store import example
    s=Store(tmp_path/'db.sqlite3');s.seed([dict(example(),id='AC-011',objective='Escrever going to por extenso.')])
    s.review('AC-011',1,0,'equivalente','Aceitar gonna','Pessoa')
    s.edit('AC-011',1,{'objective':'Preservar o sentido; aceitar gonna.'})
    s.review('AC-011',2,0,'equivalente','Avaliar o sentido e aceitar “gonna”','Usuário · chat',assisted=True)
    assert s.case('AC-011')['review']['mode']=='assisted'
    assert s.case('AC-011',1)['objective']=='Escrever going to por extenso.'
    assert len(s.reviews('AC-011',1))==1
