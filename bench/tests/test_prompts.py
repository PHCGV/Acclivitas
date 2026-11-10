import pytest
from acclivitas_bench.prompts import get_prompt, conversation_input
from acclivitas_bench.domain import digest
from test_store import example


def test_v4_serializes_current_answer_and_instructions_without_private_labels():
    case=example();case['review']={'verdict':'different-secret'}
    prompt=get_prompt('teacher-v4')
    request=conversation_input(case,prompt)
    assert request['system_message'] is None and request['messages']==[]
    assert case['answer'] in request['message'] and case['reference'] in request['message']
    assert 'different-secret' not in request['message'] and 'proposed_verdict' not in request['message']
    assert 'NEGATION' in request['message'] and 'QUANTITY' in request['message']
    assert prompt['version']=='teacher-v4' and prompt['sha256']==digest({k:v for k,v in prompt.items() if k!='sha256'})


def test_original_prompt_is_selectable_and_unknown_version_is_rejected():
    original=get_prompt('teacher-v3');request=conversation_input(example(),original)
    assert request['system_message'] and len(request['messages'])==4
    assert 'dados_da_questao' in request['message']
    with pytest.raises(ValueError): get_prompt('unknown')


def test_constrained_candidate_declares_schema_and_preserves_student_text():
    from acclivitas_bench.domain import Judgment
    spec=get_prompt('teacher-v6')
    assert spec['response_schema']==Judgment.model_json_schema()
    request=conversation_input(example(),spec)
    assert example()['answer'] in request['message'] and spec['transport']=='single-user-v4'
