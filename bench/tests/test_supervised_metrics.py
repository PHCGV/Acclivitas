from acclivitas_bench.supervised_report import decision_summary


def test_abstentions_and_unavailable_predictions_cannot_inflate_cohort_quality():
    def row(expected,predicted,status='ok'):
        return dict(evaluator='vote',case_id='x',expected=expected,predicted=predicted,status=status,
                    comparable=status=='ok',elapsed_s=1,version_mismatch=False)
    rows=[row('equivalente','equivalente'),row('equivalente','diferente'),row('diferente','equivalente'),
          row('parcial',None,'abstained'),row('diferente',None,'unavailable')]
    metrics=decision_summary(rows,['vote'])['vote']
    assert metrics['coverage']==3/5 and metrics['cohort_accuracy']==1/5
    assert metrics['agreement']==1/3
    assert metrics['technical_failures']==0 and metrics['abstained']==1 and metrics['unavailable']==1
    assert metrics['per_class']['equivalente']['precision']==.5
    assert metrics['per_class']['equivalente']['recall']==.5
    assert metrics['per_class']['parcial']['precision'] is None
    assert metrics['per_class']['parcial']['f1']==0
    assert abs(metrics['macro_f1']-1/6)<1e-9


def test_empty_cohort_has_no_quality_numbers():
    m=decision_summary([],['logistic'])['logistic']
    assert m['coverage'] is None and m['cohort_accuracy'] is None and m['macro_f1'] is None


def test_pending_only_rows_do_not_look_like_measured_zero_quality():
    rows=[dict(evaluator='logistic',case_id='a',expected='equivalente',predicted=None,status='pending',
               comparable=False,elapsed_s=None,version_mismatch=False)]
    m=decision_summary(rows,['logistic'])['logistic']
    assert m['cohort_accuracy'] is None and m['macro_f1'] is None
    assert m['decision_matrix']['equivalente']['pending']==1
