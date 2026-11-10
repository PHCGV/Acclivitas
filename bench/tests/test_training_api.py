from fastapi.testclient import TestClient
from acclivitas_bench.api import create_app
from acclivitas_bench.training_store import TrainingStore
from test_store import example


def test_training_campaign_does_not_approve_candidates_or_break_old_review(tmp_path):
    app=create_app(tmp_path,seed=[example()])
    with TestClient(app,base_url='http://127.0.0.1:8765') as client:
        assert client.get('/api/training/campaign').status_code==200
        campaign=client.post('/api/training/campaign',json={}).json()
        assert campaign['roles']['test']['count']==180
        assert campaign['roles']['validation']['count']==60
        assert campaign['roles']['test']['eligible']==0
        cases=client.get('/api/training/cases?role=test').json()
        assert len(cases)==180 and 'proposed_verdict' not in cases[0]
        assert len(client.get('/api/cases').json())==121
        result=client.post('/api/training/datasets',json={'role':'development'})
        assert result.status_code==400 and 'insuficiente' in result.json()['detail']
        assert client.post('/api/training/jobs',json={'kind':'evaluate','spec':{'role':'invented'}}).status_code==422
        body=dict(version=1,expected_revision=0,verdict='equivalente',reason='Mantém o sentido',reviewer='Pessoa')
        assert client.post('/api/cases/AC-001/reviews',json=body).status_code==200
        target=dict(version=1,review_revision=1,expected_revision=0,text='A contração preserva pessoa e estado.',reviewer='Pessoa',approved=True,origin='human')
        assert client.post('/api/cases/AC-001/training-targets',json=target).status_code==200
        assert client.post('/api/cases/AC-001/training-targets',json=target).status_code==409
