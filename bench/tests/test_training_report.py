from acclivitas_bench.training_report import evaluation_rows, summarize


def test_missing_predictions_stay_in_denominator():
    cases=[dict(id='A',version=1,category='x',family_id='f',target={'parecer':'equivalente'}),dict(id='B',version=1,category='x',family_id='g',target={'parecer':'diferente'})]
    rows=evaluation_rows(cases,[dict(case_id='A',evaluator='finetuned',status='ok',output={'parecer':'equivalente','explicacao_pt':'Preserva.'})],'finetuned','interrupted')
    value=summarize(rows)
    assert value['cohort_count']==2 and value['cohort_accuracy']==.5
    assert value['technical_failures']==1 and value['coverage']==.5
