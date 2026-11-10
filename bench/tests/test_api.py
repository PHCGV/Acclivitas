import pytest
from fastapi.testclient import TestClient
from acclivitas_bench.api import create_app
from test_store import example


@pytest.fixture
def client(tmp_path):
    app = create_app(tmp_path, seed=[example()])
    with TestClient(app, base_url="http://127.0.0.1:8765") as client:
        yield client


def test_api_and_exports_do_not_expose_pending_suggestions(client):
    assert client.get("/api/cases").status_code == 200
    case = client.get("/api/cases/AC-001").json()
    assert "proposed_verdict" not in case
    body = dict(version=1, expected_revision=0, verdict="equivalente", reason="Mantém o sentido", reviewer="Pessoa")
    response = client.post("/api/cases/AC-001/reviews", json=body)
    assert response.status_code == 200
    assert client.get("/api/cases/AC-001").json()["proposed_verdict"] == "equivalente"
    assert client.post("/api/cases/AC-001/reviews", json=body).status_code == 409


def test_non_local_host_or_cross_origin_write_is_rejected(client):
    assert client.get("/api/cases", headers={"host": "evil.example"}).status_code == 403
    assert client.post("/api/reports", json={"run_id": "x"}, headers={"origin": "https://evil.example"}).status_code == 403


def test_edit_changes_version_and_resets_review_without_replacing_original(client):
    response = client.patch("/api/cases/AC-001", json={"version": 1, "changes": {"answer": "I'm not fine"}})
    assert response.status_code == 200
    assert response.json()["version"] == 2
    assert client.patch("/api/cases/AC-001", json={"version": 1, "changes": {"answer": "stale"}}).status_code == 409


def test_missing_model_does_not_prevent_review_or_claim_success(client):
    assert client.get("/api/health").json()["model"] is None
    response = client.post("/api/runs", json={"case_ids": ["AC-001"], "evaluators": ["gemma"]})
    assert response.status_code == 400
    assert client.get("/api/cases/AC-001").status_code == 200


def test_duplicate_evaluators_and_malformed_length_are_rejected(client):
    assert client.post("/api/runs", json={"case_ids": ["AC-001"], "evaluators": ["rules", "rules"]}).status_code == 400
    assert client.post("/api/reports", content="{}", headers={"content-length": "bad"}).status_code == 400


def test_report_routes_preserve_blinding_and_export_all_formats(client):
    store = client.app.state.store
    run = store.create_run(["AC-001"], ["gemma"], {})
    store.result(run["id"], "AC-001", 1, "gemma", "ok", {"parecer": "equivalente", "explicacao_pt": "Segredo"}, 1)
    report = client.post("/api/reports", json={"run_id": run["id"]}).json()
    for format in ("json", "csv", "html"):
        response = client.get(f'/api/reports/{report["id"]}/export/{format}')
        assert response.status_code == 200 and "Segredo" not in response.text
        assert "attachment" in response.headers["content-disposition"]


def test_criteria_are_explicit_and_unknown_prompt_does_not_start_a_run(client):
    result=client.get('/api/criteria').json()
    assert result['default_prompt']=='teacher-v6'
    assert 'forma' in result['rubric']
    response=client.post('/api/runs',json={'case_ids':['AC-001'],'evaluators':['rules'],'prompt_version':'unknown'})
    assert response.status_code==400
    assert client.get('/api/runs').json()==[]


def test_comparison_and_its_exports_remain_blind_for_pending_cases(client):
    store=client.app.state.store
    ids=[]
    for prompt in ['teacher-v3','teacher-v6']:
        r=store.create_run(['AC-001'],['gemma'],{'prompt_version':prompt,'model':{'sha256':'model-id'}})
        store.result(r['id'],'AC-001',1,'gemma','ok',{'parecer':'equivalente','explicacao_pt':'Hidden explanation'},1)
        store.finish(r['id'],'completed');ids.append(r['id'])
    result=client.post('/api/comparisons',json={'baseline_id':ids[0],'candidate_id':ids[1]})
    assert result.status_code==200
    report=result.json();assert report['summary']['candidate']['comparable']==0
    assert all(row['predicted'] is None for row in report['rows'])
    for format in ['csv','html','json']:
        response=client.get(f'/api/reports/{report["id"]}/export/{format}')
        assert response.status_code==200 and 'Hidden explanation' not in response.text
        assert 'model-id' in response.text
