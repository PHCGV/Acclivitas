import json
import pytest
from acclivitas_bench.worker import gemma,PREFIX,parse_output
from acclivitas_bench.prompts import get_prompt
from acclivitas_bench.runner import DEFAULT_CONFIG
from test_store import example


def test_label_only_requires_a_json_string_from_the_enum():
    assert parse_output('"parcial"', 'verdict_only') == {'parecer': 'parcial'}
    for raw in ('parcial', '"outro"', '{"parecer":"parcial"}', '"parcial" explicação'):
        with pytest.raises(ValueError):
            parse_output(raw, 'verdict_only')


def test_json_constraints_use_the_required_native_provider(tmp_path,monkeypatch,capsys):
    import litert_lm
    class Conversation:
        def __enter__(self): return self
        def __exit__(self,*args): pass
        def render_message_to_string(self,message): return message
        def send_message(self,message,**kwargs):
            assert kwargs['response_format'] is not None
            return {'content':[{'type':'text','text':'{"parecer":"equivalente","explicacao_pt":"Mesmo sentido."}'}]}
    class Engine:
        def __init__(self,*args,**kwargs): pass
        def __enter__(self): return self
        def __exit__(self,*args): pass
        def create_conversation(self,**kwargs):
            assert kwargs['constrained_decoding_config'].provider==litert_lm.LiteRtLmConstraintProviderType.LL_GUIDANCE
            return Conversation()
    monkeypatch.setattr(litert_lm,'Engine',Engine)
    gemma([dict(example(),version=1)],'test',DEFAULT_CONFIG,str(tmp_path),get_prompt('teacher-v6'),str(tmp_path/'audit.jsonl'))
    events=[json.loads(line[len(PREFIX):]) for line in capsys.readouterr().out.splitlines() if line.startswith(PREFIX)]
    assert events[-1]['status']=='ok'
    assert len((tmp_path/'audit.jsonl').read_text().splitlines())==1
