import sys,time
import pytest
from fastapi.testclient import TestClient
from acclivitas_bench.api import create_app
from test_supervised_integration import dataset


@pytest.fixture
def client(tmp_path):
    app=create_app(tmp_path,seed=[]);dataset(app.state.store)
    with TestClient(app,base_url='http://127.0.0.1:8765') as client:yield client


def test_new_endpoints_and_cancel_share_the_existing_runner(client):
    runner=client.app.state.runner;runner.worker_command=[sys.executable,'-c','import time;time.sleep(20)'];runner.test_worker=True
    response=client.post('/api/supervised/experiments',json={})
    assert response.status_code==200
    id=response.json()['id']
    assert client.get('/api/supervised/experiments/'+id).json()['manifest']['kind']=='supervised'
    assert client.post('/api/runs',json={'case_ids':['AC-020'],'evaluators':['rules']}).status_code==409
    body=dict(version=1,expected_revision=1,verdict='diferente',reason='Review during training',reviewer='Human')
    assert client.post('/api/cases/AC-020/reviews',json=body).status_code==200
    assert client.get('/api/supervised/experiments/'+id).json()['snapshot_updates']['changed_case_ids']==['AC-020']
    assert client.post('/api/supervised/experiments/'+id+'/cancel',json={}).status_code==200
    runner.thread.join(5)
    assert client.get('/api/supervised/experiments/'+id).json()['status']=='cancelled'
    assert client.post('/api/supervised/experiments',json={'unapproved_parameter':1}).status_code==422


def test_real_experiment_report_exports_and_restart_preserve_frozen_targets(client,tmp_path):
    response=client.post('/api/supervised/experiments',json={});assert response.status_code==200
    id=response.json()['id'];client.app.state.runner.thread.join(20)
    assert client.get('/api/supervised/experiments/'+id).json()['status']=='completed'
    report=client.post('/api/reports',json={'run_id':id}).json()
    assert report['kind']=='supervised' and report['summary']['logistic']['cohort_count']==18
    assert report['summary']['logistic']['coverage']==1
    for format in ['csv','json','html']:
        result=client.get(f'/api/reports/{report["id"]}/export/{format}')
        assert result.status_code==200, result.text
        assert 'out_of_fold' in result.text and 'artifact' in result.text
        if format=='csv':
            import csv,io,json
            rows=list(csv.DictReader(io.StringIO(result.text.lstrip('\ufeff'))))
            assert len(rows)==18*5 and all(None not in row for row in rows)
            assert all(json.loads(row['category_metrics_json'])['cohort_count']==18 for row in rows)
            assert all(json.loads(row['decision_matrix_json']) for row in rows)
        if format=='html':assert 'by_category' in result.text
    from acclivitas_bench.store import Store
    restarted=Store(tmp_path/'bench.sqlite3');restarted.recover()
    assert restarted.report(report['id'])['summary']==report['summary']
    assert len([r for r in restarted.run(id)['results'] if r['evaluator']=='logistic'])==18


def test_insufficient_labels_reject_without_creating_an_experiment(client):
    store=client.app.state.store
    for number in range(20,38):
        store.review(f'AC-{number:03d}',1,1,'equivalente','One-class software fixture','Test')
    before=len(store.runs())
    result=client.post('/api/supervised/experiments',json={})
    assert result.status_code==400 and 'Base insuficiente' in result.json()['detail']
    assert len(store.runs())==before


def test_weights_protocol_api_reports_exports_and_technical_outputs(client):
    response=client.post('/api/supervised/experiments',json={'protocol':'weights-v2'})
    assert response.status_code==200,response.text
    id=response.json()['id'];client.app.state.runner.thread.join(30)
    run=client.get('/api/supervised/experiments/'+id).json()
    assert run['status']=='completed',run['message']
    assert len(run['results'])==18*9
    assert len(run['telemetry']['weight_audits'])==3
    report=client.post('/api/reports',json={'run_id':id}).json()
    for format in ['csv','json','html']:
        result=client.get(f'/api/reports/{report["id"]}/export/{format}')
        assert result.status_code==200
        assert 'logistic_hard' in result.text and 'sample_weights' in result.text
    assert client.post('/api/runs/'+id+'/explanations',json=dict(case_id='AC-020',evaluator='rules_first',verdict='adequada',note='',expected_revision=0)).status_code==400
    assert client.post('/api/supervised/experiments',json={'protocol':'choose_best_silently'}).status_code==422
