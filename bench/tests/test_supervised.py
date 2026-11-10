import pytest
from acclivitas_bench.supervised import family_groups, make_folds, vote


def case(id,reference,answer,group):
    return dict(id=id,version=1,objective='Compare meanings',reference=reference,answer=answer,accepted=[reference],group=group)


def test_families_join_transitively_across_groups_references_variants_and_answers():
    rows=[case('AC-001','Hello world.','Hi world.','a'),case('AC-002','HELLO WORLD!','Other','b'),case('AC-003','Other','Third','c'),case('AC-004','Independent','Different','d')]
    groups=family_groups(rows)
    assert groups['AC-001']==groups['AC-002']==groups['AC-003']
    assert groups['AC-004']!=groups['AC-001']
    assert family_groups(list(reversed(rows)))==groups


def test_three_folds_cover_every_case_once_and_never_share_families():
    rows=[];labels={}
    for g in range(6):
        for index,label in enumerate(['equivalente','parcial','diferente']):
            id=f'AC-{g*3+index+1:03d}'
            rows.append(case(id,f'Family {g} statement {index}',f'Family {g} answer {index}',f'family-{g}'))
            labels[id]=label
    groups=family_groups(rows);folds=make_folds(rows,labels,groups)
    assert len(folds)==3
    assert sorted(id for f in folds for id in f['test_ids'])==sorted(labels)
    for fold in folds:
        assert not {groups[id] for id in fold['train_ids']} & {groups[id] for id in fold['test_ids']}
    assert make_folds(rows,labels,groups)==folds
    with pytest.raises(ValueError,match='classes|base|Base'):
        make_folds(rows,{id:'equivalente' for id in labels},groups)


@pytest.mark.parametrize('values,expected',[
    (['equivalente','equivalente','diferente'],'equivalente'),
    (['diferente','parcial','parcial'],'parcial'),
    (['equivalente','parcial','diferente'],None),
    (['equivalente','equivalente','incerto'],'equivalente'),
    (['equivalente',None,'equivalente'],'equivalente'),
    ([None,'parcial','incerto'],None),([None,None,None],None)])
def test_voting_requires_two_equal_linguistic_votes(values,expected):
    result=vote(dict(zip(['rules','logistic','gemma_v6'],values)))
    assert result['verdict']==expected
    assert result['status']==('ok' if expected else 'abstained')
