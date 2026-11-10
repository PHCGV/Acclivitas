import json
import time
import sys
from acclivitas_bench.store import Store,Conflict
from acclivitas_bench.supervised import prepare_experiment
from acclivitas_bench.runner import Runner
from test_store import example


def dataset(store):
    rows=[]
    for n in range(1,101):
        row=dict(example(),id=f'AC-{n:03d}',group=f'original-{n}',reference=f'Unreviewed statement {n}',accepted=[f'Unreviewed statement {n}'],answer=f'Unreviewed answer {n}')
        if 20<=n<38:
            g=(n-20)//3;part=(n-20)%3
            row.update(group=f'family-{g}',reference=f'Family {g} statement {part}',accepted=[f'Family {g} statement {part}'],answer=f'Family {g} answer {part}')
        rows.append(row)
    store.seed(rows)
    for n in range(20,38):
        store.review(f'AC-{n:03d}',1,0,['equivalente','parcial','diferente'][(n-20)%3],'Private reason','Human')
    for version in ['teacher-v3','teacher-v6']:
        run=store.create_run([r['id'] for r in rows],['gemma'],{'prompt_version':version})
        for r in rows:store.result(run['id'],r['id'],1,'gemma','ok',{'parecer':'equivalente','explicacao_pt':'Cache'},1)
        store.finish(run['id'],'completed')
    return rows


def test_snapshot_freezes_labels_folds_sources_and_exclusions(tmp_path):
    store=Store(tmp_path/'db.sqlite3');dataset(store)
    run=prepare_experiment(store,{'available':True})
    assert len(run['cases'])==18
    snap=run['manifest']['snapshot'];assert len(snap['excluded'])==82
    assert len(snap['folds'])==3 and all(snap['sources'].values())
    store.review('AC-020',1,1,'diferente','Changed after snapshot','Human')
    assert store.run(run['id'])['manifest']['snapshot']['labels']['AC-020']=='equivalente'
    store.finish(run['id'],'cancelled')
    store.edit('AC-020',1,{'answer':'Changed input'})
    store.review('AC-020',2,0,'diferente','New input','Human')
    new=prepare_experiment(store,{'available':True})
    assert new['manifest']['snapshot']['cached']['gemma_v6']['AC-020']['status']=='unavailable'


def test_supervised_and_native_runs_share_exclusion_and_cancel_preserves_reviews(tmp_path):
    store=Store(tmp_path/'db.sqlite3');dataset(store)
    runner=Runner(store,tmp_path,worker_command=[sys.executable,'-c','import time;time.sleep(20)'])
    run=runner.start_supervised()
    try:
        try:runner.start(['AC-020'],['rules'])
        except Conflict:pass
        else:raise AssertionError('Concurrent run was allowed')
        store.review('AC-020',1,1,'diferente','Can review while processing','Human')
        runner.cancel(run['id']);runner.thread.join(5)
        assert store.run(run['id'])['status']=='cancelled'
        assert store.case('AC-020')['review']['revision']==2
    finally:runner.close()


def test_real_training_records_one_oof_prediction_artifacts_and_frozen_report(tmp_path):
    import hashlib
    store=Store(tmp_path/'db.sqlite3');dataset(store);runner=Runner(store,tmp_path)
    run=runner.start_supervised()
    store.review('AC-020',1,1,'diferente','Revised while training','Human')
    runner.thread.join(20)
    try:
        saved=store.run(run['id']);assert saved['status']=='completed',saved['message']
        predictions=[r for r in saved['results'] if r['evaluator']=='logistic']
        assert len(predictions)==18 and all(r['status']=='ok' for r in predictions)
        for row in predictions:
            info=json.loads(row['raw']);artifact=info['artifact']
            assert row['case_id'] not in artifact['train_ids']
            assert row['case_id'] in artifact['test_ids']
            path=tmp_path/'runs'/run['id']/'artifacts'/artifact['filename']
            assert hashlib.sha256(path.read_bytes()).hexdigest()==artifact['sha256']
            assert abs(sum(info['probabilities'].values())-1)<1e-9
        report=store.create_report(run['id'])
        assert report['kind']=='supervised'
        assert all(r['expected']=='equivalente' for r in report['rows'] if r['case_id']=='AC-020')
        assert report['manifest']['snapshot']['reviews']['AC-020']['revision']==1
        again=store.create_report(run['id']);assert again['summary']==report['summary']
    finally:runner.close()


def test_same_snapshot_and_configuration_repeat_the_oof_predictions(tmp_path):
    store=Store(tmp_path/'db.sqlite3');dataset(store);runner=Runner(store,tmp_path)
    outputs=[]
    try:
        for _ in range(2):
            run=runner.start_supervised();runner.thread.join(20)
            saved=store.run(run['id']);assert saved['status']=='completed',saved['message']
            outputs.append({r['case_id']:(r['output']['parecer'],json.loads(r['raw'])['probabilities'])
                            for r in saved['results'] if r['evaluator']=='logistic'})
        assert outputs[0]==outputs[1]
    finally:runner.close()


def test_convergence_warning_is_a_training_failure_without_retry(tmp_path,monkeypatch,capsys):
    import warnings
    import pytest
    from sklearn.exceptions import ConvergenceWarning
    from acclivitas_bench import supervised_worker
    store=Store(tmp_path/'db.sqlite3');dataset(store)
    run=prepare_experiment(store,{'available':True})
    monkeypatch.setattr(supervised_worker,'rules',lambda *args:{})
    class NonConverging:
        def fit(self,*args):warnings.warn('did not converge',ConvergenceWarning)
    monkeypatch.setattr(supervised_worker,'build_pipeline',lambda *args:NonConverging())
    job=dict(cases=run['cases'],snapshot=run['manifest']['snapshot'],config=run['manifest']['config'],
             artifact_dir=str(tmp_path/'artifacts'),baseline_command=[])
    monkeypatch.setattr(sys,'stdin',__import__('io').StringIO(json.dumps(job)+'\n'))
    with pytest.raises(SystemExit):supervised_worker.main()
    events=[json.loads(line.split(' ',1)[1]) for line in capsys.readouterr().out.splitlines()]
    assert events[-1]['type']=='fatal' and events[-1]['status']=='training_error'
    assert not list((tmp_path/'artifacts').glob('*.joblib'))
