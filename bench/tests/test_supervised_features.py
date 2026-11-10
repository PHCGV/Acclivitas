import numpy as np
from acclivitas_bench.supervised_features import build_pipeline, NumericFeatures, CONFIG
from test_supervised import case


def samples():
    rows=[];labels=[]
    for i,label in enumerate(['equivalente','parcial','diferente']*3):
        rows.append(case(f'AC-{i+1:03d}',f'I have {i+1} books.',f'I have {i+2} books.',f'group-{i}'));labels.append(label)
    return rows,labels


def test_features_ignore_labels_metadata_and_private_justifications():
    rows,labels=samples();pipe=build_pipeline();pipe.fit(rows,labels)
    changed=[dict(c,proposed_reason='private',review={'verdict':'private'},category='private',id='private',group='private') for c in rows]
    a=pipe.named_steps['features'].transform(rows).toarray();b=pipe.named_steps['features'].transform(changed).toarray()
    np.testing.assert_allclose(a,b)


def test_vocabulary_and_scaler_fit_only_the_training_inputs():
    rows,labels=samples();pipe=build_pipeline();pipe.fit(rows,labels)
    heldout=dict(rows[0],answer='zzvalidationonly not he tomorrow 999 books')
    pipe.predict([heldout])
    for name,transformer in pipe.named_steps['features'].transformer_list:
        if name!='numeric':assert 'zzvalidationonly' not in transformer.named_steps['tfidf'].vocabulary_
    scale=dict(pipe.named_steps['features'].transformer_list)['numeric'].named_steps['scale']
    np.testing.assert_allclose(scale.mean_,NumericFeatures().transform(rows).mean(axis=0))
    assert CONFIG['model']['C']==1 and CONFIG['model']['max_iter']==1000


def test_numeric_signals_preserve_negation_and_recognize_pronouns_numbers_and_time():
    ref=case('AC-001','She has twenty books today.',"He doesn't have twelve books tomorrow.",'a')
    numbers=NumericFeatures().transform([ref])[0]
    assert np.isfinite(numbers).all()
    assert all(numbers[NumericFeatures.names.index(name)]==1 for name in ['numbers_differ','negation_differ','pronouns_differ','time_differ'])
