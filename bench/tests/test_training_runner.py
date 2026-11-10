import sys,time
import pytest
from acclivitas_bench.runner import Runner
from acclivitas_bench.store import Store,Conflict
from acclivitas_bench.training_store import TrainingStore
from test_store import example


def test_gpu_processing_shares_mutex_and_review_survives_cancel(tmp_path):
    s=Store(tmp_path/'db.sqlite3');s.seed([example()]);t=TrainingStore(s);t.create_campaign([])
    runner=Runner(s,tmp_path,worker_command=[sys.executable,'-c','import time; time.sleep(20)'])
    job=runner.start_training('smoke',{})
    with pytest.raises(Conflict):runner.start(['AC-001'],['rules'])
    s.review('AC-001',1,0,'equivalente','Mantém o sentido','Pessoa')
    runner.cancel(job['id']);runner.thread.join(5)
    assert t.job(job['id'])['status']=='cancelled'
    assert s.case('AC-001')['review']['verdict']=='equivalente'
    assert TrainingStore(Store(tmp_path/'db.sqlite3')).job(job['id'])['status']=='cancelled'
    runner.close()


def test_done_without_smoke_evidence_is_not_success(tmp_path):
    s=Store(tmp_path/'db.sqlite3');s.seed([example()]);t=TrainingStore(s);t.create_campaign([])
    runner=Runner(s,tmp_path,worker_command=[sys.executable,'-c','print(\'BENCH_EVENT {"type":"done"}\',flush=True)'])
    job=runner.start_training('smoke',{});runner.thread.join(5)
    assert t.job(job['id'])['status']=='interrupted'
    runner.close()
