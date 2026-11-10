import sys
import time
import pytest
from acclivitas_bench.runner import Runner
from acclivitas_bench.store import Store, Conflict
from test_store import example


def wait_done(store, id):
    deadline = time.monotonic()+10
    while time.monotonic()<deadline:
        run = store.run(id)
        if run["status"] != "running":
            return run
        time.sleep(.025)
    raise AssertionError("Runner did not finish")


@pytest.fixture
def setup(tmp_path):
    store = Store(tmp_path/"bench.sqlite3")
    store.seed([example()])
    return store, tmp_path


def test_review_remains_available_while_a_worker_runs_and_cancellation_preserves_it(setup):
    store, folder = setup
    runner = Runner(store, folder, worker_command=[sys.executable, "-c", "import time; time.sleep(20)"])
    run = runner.start(["AC-001"], ["rules"])
    with pytest.raises(Conflict):
        runner.start(["AC-001"], ["rules"])
    store.review("AC-001", 1, 0, "equivalente", "Mesmo sentido", "Pessoa")
    runner.cancel(run["id"])
    assert wait_done(store, run["id"])["results"][0]["status"] == "cancelled"
    assert store.case("AC-001")["review"]["verdict"] == "equivalente"
    runner.close()


def test_worker_timeout_is_a_technical_failure(setup):
    store, folder = setup
    runner = Runner(store, folder, timeout=.2, worker_command=[sys.executable, "-c", "import time; time.sleep(20)"])
    run = runner.start(["AC-001"], ["rules"])
    saved = wait_done(store, run["id"])
    assert saved["status"] == "timeout"
    assert saved["results"][0]["status"] == "timeout"
    assert saved["results"][0]["output"] is None
    runner.close()


def test_worker_memory_failure_remains_technical_and_review_survives(setup):
    store, folder = setup
    code = 'print(\'BENCH_EVENT {"type":"fatal","status":"memory_error","error":"fixture"}\',flush=True)'
    runner = Runner(store, folder, worker_command=[sys.executable, "-c", code])
    run = runner.start(["AC-001"], ["gemma"])
    store.review("AC-001", 1, 0, "equivalente", "Mesmo sentido", "Pessoa")
    saved = wait_done(store, run["id"])
    assert saved["status"] == saved["results"][0]["status"] == "memory_error"
    assert store.case("AC-001")["review"] is not None


def test_worker_cannot_claim_completion_without_recording_every_case(setup):
    store, folder = setup
    runner = Runner(store, folder, worker_command=[sys.executable, "-c", 'print(\'BENCH_EVENT {"type":"done"}\',flush=True)'])
    run = runner.start(["AC-001"], ["rules"])
    assert wait_done(store, run["id"])["status"] == "interrupted"


def test_selected_prompt_and_exact_inputs_are_frozen_in_the_worker_job(setup):
    import json
    store,folder=setup
    runner=Runner(store,folder,worker_command=[sys.executable,'-c','import time;time.sleep(20)'])
    run=runner.start(['AC-001'],['gemma'],prompt_version='teacher-v3')
    deadline=time.monotonic()+5
    path=folder/'runs'/run['id']/'job.json'
    while not path.exists() and time.monotonic()<deadline: time.sleep(.01)
    job=json.loads(path.read_text())
    assert job['prompt_spec']['version']=='teacher-v3'
    assert job['prompt_spec']==run['manifest']['prompt_spec']
    assert 'review' not in job['cases'][0] and 'proposed_verdict' not in job['cases'][0]
    assert job['cases'][0]['answer']=="I'm fine thank you"
    runner.cancel(run['id']);wait_done(store,run['id']);runner.close()
