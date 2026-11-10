from acclivitas_bench.criteria import check_for
from acclivitas_bench.store import Store
from test_store import example


def test_checks_never_hint_at_a_verdict_before_review_and_clear_after_new_revision(tmp_path):
    c=dict(example(),id='AC-002');s=Store(tmp_path/'test.sqlite3');s.seed([c])
    assert check_for(s.case('AC-002')) is None
    s.review('AC-002',1,0,'parcial','Conferir forma curta','Pessoa')
    c=s.case('AC-002');assert check_for(c)['status']=='pending'
    assert s.case('AC-002')['review']['verdict']=='parcial'
    s.review('AC-002',1,1,'equivalente','Forma curta permitida','Pessoa')
    assert check_for(s.case('AC-002')) is None
    assert len(s.reviews('AC-002',1))==2


def test_checks_are_bound_to_case_version():
    c=dict(example(),id='AC-012',version=2,review={'revision':1})
    assert check_for(c) is None
