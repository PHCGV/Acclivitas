import pytest
from acclivitas_bench.store import Store,Conflict
from acclivitas_bench.training_store import TrainingStore
from test_store import example


@pytest.fixture
def training(tmp_path):
    s=Store(tmp_path/'db.sqlite3');s.seed([example()]);t=TrainingStore(s)
    t.create_campaign(records=[])
    return s,t


def candidate(id,role='test'):
    return dict(example(),id=id,group=id,reference='Reference '+id,answer='Answer '+id,accepted=['Reference '+id],provenance={'template_id':'template-'+id,'training_role':role,'source_base_id':'base-'+id,'type':'authorial'})


def test_training_target_requires_review_and_is_invalidated_by_revision(training):
    s,t=training
    with pytest.raises(ValueError):t.save_target('AC-001',1,0,0,'A contração mantém o sentido.','Pessoa',True,'human')
    s.review('AC-001',1,0,'equivalente','Sentido preservado','Pessoa')
    target=t.save_target('AC-001',1,1,0,'A contração mantém o sentido.','Pessoa',True,'human')
    assert target['approved'] and s.case('AC-001')['training_target']['current']
    with pytest.raises(Conflict):t.save_target('AC-001',1,1,0,'Nova explicação','Pessoa',True,'human')
    s.review('AC-001',1,1,'parcial','Outro critério','Pessoa')
    assert not s.case('AC-001')['training_target']['current']
    assert t.campaign()['roles']['train']['eligible']==0
    with pytest.raises(ValueError):t.freeze_dataset()


def test_reserved_cases_are_not_available_to_native_or_supervised_runs(training):
    s,t=training;t.add_batch('test',[candidate('AC-125')])
    assert [c['id'] for c in s.cases()]==['AC-001']
    assert len(t.campaign_cases('test'))==1
    with pytest.raises(ValueError,match='reservad'):s.create_run(['AC-125'],['rules'],{})
    assert 'proposed_verdict' not in t.campaign_cases('test')[0]


def test_flores_cannot_enter_campaign(training):
    _, t = training
    row = candidate('AC-125', 'train')
    row['provenance']['dataset'] = 'openlanguagedata/flores_plus'
    with pytest.raises(ValueError, match='avaliação externa'):
        t.add_batch('train', [row])
    assert [c['id'] for c in t.campaign_cases('train')] == ['AC-001']


def test_lineage_conflict_is_detected_before_snapshot(training):
    s,t=training
    row=candidate('AC-125');row['provenance']['source_base_id']='AC-001'
    t.add_batch('test',[row])
    assert t.campaign()['family_conflicts']
    with pytest.raises(ValueError,match='família'):t.freeze_dataset()


def test_training_and_native_jobs_share_database_exclusion(training):
    s,t=training
    job=t.create_job('smoke',{})
    with pytest.raises(Conflict):s.create_run(['AC-001'],['rules'],{})
    t.finish_job(job['id'],'cancelled','Test')
    run=s.create_run(['AC-001'],['rules'],{})
    with pytest.raises(Conflict):t.create_job('smoke',{})
    s.finish(run['id'],'completed')
    job=t.create_job('smoke',{})
    s.recover();assert t.job(job['id'])['status']=='interrupted'


def test_snapshot_is_frozen_and_test_is_locked_after_open(training,monkeypatch):
    from acclivitas_bench.training_contract import POLICY
    from acclivitas_bench.domain import dumps,digest
    s,t=training
    monkeypatch.setitem(POLICY,'minimum_train',3)
    for key in ('test_cases','validation_cases'):monkeypatch.setitem(POLICY,key,3)
    for key in ('test_families','validation_families'):monkeypatch.setitem(POLICY,key,1)
    for role,offset in [('train',130),('validation',140),('test',150)]:
        records=[candidate('AC-'+str(offset+i),role) for i in range(3)];t.add_batch(role,records)
        for record,label in zip(records,['equivalente','parcial','diferente']):
            id=record['id'];s.review(id,1,0,label,'Motivo específico','Pessoa');t.save_target(id,1,1,0,'Explicação específica aprovada.','Pessoa',True,'human')
    dev=t.freeze_dataset();sealed=t.freeze_dataset('test')
    with pytest.raises(ValueError,match='reservado'):t.snapshot(sealed['id'])
    job=t.create_job('train',{'snapshot_id':dev['id'],'candidate':'A'});t.finish_job(job['id'],'completed')
    artifact=dict(id='artifact',snapshot_id=dev['id'],candidate='A');t.save_artifact(job['id'],artifact)
    with s.db() as c:
        value=t._campaign(c);value['selected_artifact']='artifact';proof={'gate':{'approved':True}};c.execute('INSERT INTO reports VALUES (?,?,?)',('proof','now',dumps(proof)));value.update(selection_report_id='proof',selection_report_sha256=digest(proof));t._update_campaign(c,value)
    # A stale human target invalidates the seal, without modifying its snapshot.
    s.review('AC-150',1,1,'equivalente','Nova revisão','Pessoa')
    with pytest.raises(Conflict,match='mudou'):t.create_job('evaluate',{'snapshot_id':sealed['id'],'artifact_id':'artifact','role':'test'})
    assert not t.campaign()['test_opened']
    t.save_target('AC-150',1,2,1,'Explicação atualizada.','Pessoa',True,'human');sealed=t.freeze_dataset('test')
    opened=t.create_job('evaluate',{'snapshot_id':sealed['id'],'artifact_id':'artifact','role':'test'})
    assert t.campaign()['test_opened']
    with pytest.raises(Conflict,match='reservado'):s.review('AC-150',1,2,'diferente','Mudar após teste','Pessoa')
    assert len(t.snapshot(dev['id'])['cases']['train'])==3
    t.finish_job(opened['id'],'interrupted')


def test_validation_selection_freezes_report_and_exports(training,monkeypatch):
    from acclivitas_bench.training_contract import POLICY,CONFIG
    from acclivitas_bench.training_report import build_report,save_report
    from acclivitas_bench.exports import report_csv,report_html
    s,t=training
    monkeypatch.setitem(POLICY,'minimum_train',3)
    for key in ('test_cases','validation_cases'):monkeypatch.setitem(POLICY,key,3)
    for key in ('test_families','validation_families'):monkeypatch.setitem(POLICY,key,1)
    for role,offset in [('train',130),('validation',140),('test',150)]:
        records=[candidate('AC-'+str(offset+i),role) for i in range(3)];t.add_batch(role,records)
        for record,label in zip(records,['equivalente','parcial','diferente']):
            id=record['id'];s.review(id,1,0,label,'Motivo específico','Pessoa');t.save_target(id,1,1,0,'Explicação específica aprovada.','Pessoa',True,'human')
    dev=t.freeze_dataset()
    for name in ('A','B'):
        train=t.create_job('train',{'snapshot_id':dev['id'],'candidate':name})
        t.save_artifact(train['id'],dict(id=name,snapshot_id=dev['id'],candidate=name,epoch=1,base={},validation_gate=dict(classification_passed=True,accuracy=1 if name=='A' else .9),macro_f1=1))
        t.finish_job(train['id'],'completed')
    job=t.create_job('evaluate',{'snapshot_id':dev['id'],'artifact_id':'A','role':'validation'})
    for c in t.snapshot(dev['id'])['cases']['validation']:
        for e in ('base','finetuned','rules','rules_first'):t.result(job['id'],'evaluation',c['id'],e,dict(status='ok',output=dict(parecer=c['target']['parecer'],explicacao_pt='Explicação.'),elapsed_s=.1))
    t.finish_job(job['id'],'completed')
    assert not build_report(t,job['id'],False)['gate']['approved']
    for c in t.snapshot(dev['id'])['cases']['validation']:t.save_grade(job['id'],c['id'],'finetuned',0,'adequada','Pessoa')
    report=save_report(t,job['id']);assert report['gate']['approved']
    assert report['summary']['finetuned']['cohort_count']==3 and report['intervals']['finetuned']['accuracy']['repeats']==2000
    assert 'gate_json' in report_csv(report) and 'family_intervals' in report_html(report)
    selected=t.select_artifact(job['id']);assert selected['selected_artifact']=='A'
    assert s.report(selected['selection_report_id'])['gate']['approved']
    t.save_grade(job['id'],'AC-140','finetuned',1,'inadequada','Pessoa')
    assert s.report(report['id'])['gate']['approved']


def test_explicit_resume_preserves_completed_results_and_attempt_history(training):
    s,t=training;job=t.create_job('smoke',{})
    t.result(job['id'],'evaluation','AC-001','base',{'status':'invalid_output','output':None})
    t.finish_job(job['id'],'interrupted','Reinício')
    resumed=t.resume_job(job['id'])
    assert resumed['status']=='running' and len(t.results(job['id']))==1
    assert resumed['telemetry']['attempts'][-1]['previous_status']=='interrupted'
    with pytest.raises(Conflict):t.resume_job(job['id'])
    t.finish_job(job['id'],'completed')
    with pytest.raises(ValueError):t.resume_job(job['id'])


def test_old_target_is_hidden_before_first_review_of_new_version(training):
    s,t=training;s.review('AC-001',1,0,'equivalente','Preserva','Pessoa')
    t.save_target('AC-001',1,1,0,'Explicação secreta da versão anterior.','Pessoa',True,'human')
    changed=s.edit('AC-001',1,{'answer':'A different answer.'})
    assert not changed.get('training_target')
