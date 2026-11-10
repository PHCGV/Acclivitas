from acclivitas_bench.comparison import compare_reports


def row(id,expected,predicted,status='ok',version=1,check=None,revision=1):
    return dict(case_id=id,version=version,category='teste',evaluator='gemma',status=status,expected=expected,
                predicted=predicted,explanation='Explicação' if expected else None,elapsed_s=1,review={'verdict':expected,'revision':revision} if expected else None,
                explanation_review={},version_mismatch=False,comparable=bool(expected and status=='ok'),input_sha256='same-input',criteria_check=check)


def report(id,rows):
    return dict(id=id,run_id=id,manifest={'prompt_version':id},rows=rows)


def test_comparison_uses_same_reviewed_valid_cases_and_keeps_failures_and_checks_explicit():
    before=report('v3',[row('AC-001','equivalente','diferente'),row('AC-002','diferente','equivalente',check={'status':'pending'}),row('AC-003','equivalente','equivalente'),row('AC-004','diferente',None,'invalid_output'),row('AC-005',None,None)])
    after=report('v5',[row('AC-001','equivalente','equivalente'),row('AC-002','diferente','diferente',check={'status':'pending'}),row('AC-003','equivalente','diferente'),row('AC-004','diferente','diferente'),row('AC-005',None,None)])
    result=compare_reports(before,after)
    assert result['summary']['baseline']['comparable']==result['summary']['candidate']['comparable']==3
    assert result['summary']['baseline']['false_accepts']==1
    assert result['comparison']['improved']==2 and result['comparison']['regressed']==1
    assert result['summary']['baseline']['technical_failures']==1
    assert result['comparison']['criteria_pending']==1
    assert result['without_criteria_checks']['candidate']['comparable']==2
    assert all(r['predicted'] is None for r in result['rows'] if r['case_id']=='AC-005')


def test_changed_versions_inputs_or_human_revisions_never_compare_silently():
    before=report('v3',[row('AC-001','equivalente','equivalente'),row('AC-002','equivalente','equivalente'),row('AC-003','equivalente','equivalente')])
    after=report('v5',[row('AC-001','equivalente','equivalente',version=2),row('AC-002','equivalente','equivalente',revision=2),row('AC-003','equivalente','equivalente')])
    after['rows'][2]['input_sha256']='changed-input'
    result=compare_reports(before,after)
    assert result['summary']['candidate']['comparable']==0
    assert result['summary']['candidate']['agreement'] is None
    assert all(r['paired_reason'] in ('version_mismatch','review_mismatch','input_mismatch') for r in result['rows'])
