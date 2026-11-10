import pytest
from acclivitas_bench.store import Store, Conflict


def example():
    return dict(id="AC-001", group="saudacao", category="contracao", objective="Traduzir o sentido",
                reference="I am fine, thank you.", accepted=["I am fine, thank you."],
                answer="I'm fine thank you", proposed_verdict="equivalente", proposed_reason="Contração",
                provenance={"type": "authorial", "status": "verified", "author": "Acclivitas"})


@pytest.fixture
def store(tmp_path):
    s = Store(tmp_path / "bench.sqlite3")
    s.seed([example()])
    return s


def test_pending_case_does_not_expose_suggestion(store):
    c = store.case("AC-001")
    assert "proposed_verdict" not in c and "proposed_reason" not in c
    assert c["review"] is None


def test_first_review_is_preserved_and_next_is_assisted(store):
    store.review("AC-001", 1, 0, "equivalente", "Mesmo sentido", "Pessoa")
    c = store.case("AC-001")
    assert c["proposed_verdict"] == "equivalente"
    assert c["review"]["mode"] == "hidden"
    store.review("AC-001", 1, 1, "parcial", "Revisão posterior", "Pessoa")
    history = store.reviews("AC-001", 1)
    assert [r["mode"] for r in history] == ["hidden", "assisted"]
    assert history[0]["verdict"] == "equivalente"


def test_stale_review_or_edit_is_rejected(store):
    store.review("AC-001", 1, 0, "equivalente", "Mesmo sentido", "Pessoa")
    with pytest.raises(Conflict):
        store.review("AC-001", 1, 0, "diferente", "Outra aba", "Pessoa")
    store.edit("AC-001", 1, {"answer": "I'm not fine"})
    assert store.case("AC-001")["version"] == 2
    assert store.case("AC-001")["review"] is None
    with pytest.raises(Conflict):
        store.edit("AC-001", 1, {"answer": "old tab"})


def test_running_inputs_and_report_reviews_are_immutable(store):
    run = store.create_run(["AC-001"], ["rules"], {"prompt": "v1"})
    store.review("AC-001", 1, 0, "equivalente", "Mesmo sentido", "Pessoa")
    store.result(run["id"], "AC-001", 1, "rules", "ok", {"parecer": "equivalente", "explicacao_pt": "Lista"}, .01)
    first = store.create_report(run["id"])
    store.review("AC-001", 1, 1, "diferente", "Corrigir gabarito", "Pessoa")
    second = store.create_report(run["id"])
    assert first["id"] != second["id"]
    assert store.report(first["id"])["summary"]["rules"]["agreement"] == 1
    assert second["summary"]["rules"]["false_accepts"] == 1
    store.edit("AC-001", 1, {"answer": "different text"})
    assert store.run(run["id"])["cases"][0]["answer"] == "I'm fine thank you"
    assert store.create_report(run["id"])["rows"][0]["version_mismatch"]


def test_unreviewed_or_failed_rows_never_become_quality_zero(store):
    run = store.create_run(["AC-001"], ["gemma"], {})
    store.result(run["id"], "AC-001", 1, "gemma", "timeout", None, 120)
    summary = store.create_report(run["id"])["summary"]["gemma"]
    assert summary["agreement"] is None
    assert summary["technical_failures"] == 1
    assert summary["comparable"] == 0
    assert summary["false_accepts"] is None
    assert summary["false_rejects"] is None


def test_restart_preserves_reviews_and_marks_unfinished_run_interrupted(store):
    store.review("AC-001", 1, 0, "equivalente", "Mesmo sentido", "Pessoa")
    run = store.create_run(["AC-001"], ["rules", "gemma"], {})
    reopened = Store(store.path)
    reopened.recover()
    assert reopened.case("AC-001")["review"]["verdict"] == "equivalente"
    assert reopened.run(run["id"])["status"] == "interrupted"
    assert {r["status"] for r in reopened.run(run["id"])["results"]} == {"interrupted"}


def test_comparison_freezes_one_human_snapshot_and_keeps_old_reports(store):
    store.review('AC-001',1,0,'equivalente','Primeiro parecer','Pessoa')
    before=store.create_run(['AC-001'],['gemma'],{'prompt_version':'teacher-v3'})
    store.result(before['id'],'AC-001',1,'gemma','ok',{'parecer':'equivalente','explicacao_pt':'Mesmo sentido'},1)
    store.finish(before['id'],'completed')
    old_report=store.create_report(before['id'])
    after=store.create_run(['AC-001'],['gemma'],{'prompt_version':'teacher-v6'})
    store.result(after['id'],'AC-001',1,'gemma','ok',{'parecer':'diferente','explicacao_pt':'Sentido diferente'},1)
    store.finish(after['id'],'completed')
    store.review('AC-001',1,1,'diferente','Revisão assistida','Pessoa')
    comparison=store.create_comparison(before['id'],after['id'])
    assert comparison['comparison']['improved']==1
    assert all(r['review']['revision']==2 for r in comparison['rows'])
    assert store.report(old_report['id'])['rows'][0]['review']['revision']==1
    store.review('AC-001',1,2,'equivalente','Outro parecer','Pessoa')
    assert store.report(comparison['id'])['summary']['candidate']['agreement']==1
