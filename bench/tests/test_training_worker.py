import pytest
from acclivitas_bench.training_worker import padded_examples,artifact_files


def test_completion_padding_does_not_train_on_prompt_or_padding():
    rows=[dict(input_ids=[2,3,4],attention_mask=[1,1,1],labels=[-100,-100,4]),dict(input_ids=[2,5],attention_mask=[1,1],labels=[-100,5])]
    batch=padded_examples(rows,0)
    assert batch['input_ids']==[[2,3,4],[2,5,0]]
    assert batch['labels']==[[-100,-100,4],[-100,5,-100]]
    assert batch['attention_mask']==[[1,1,1],[1,1,0]]


def test_artifact_manifest_detects_weights_changes(tmp_path):
    (tmp_path/'adapter_model.safetensors').write_bytes(b'first')
    a=artifact_files(tmp_path)
    (tmp_path/'adapter_model.safetensors').write_bytes(b'second')
    assert a!=artifact_files(tmp_path)


def test_resume_does_not_recompute_completed_predictions():
    from types import SimpleNamespace
    from acclivitas_bench.training_worker import evaluate
    class Model:
        def eval(self):pass
    case=dict(id='A',family_id='f',target={'parecer':'equivalente'})
    output=dict(parecer='equivalente',explicacao_pt='Preserva.')
    previous={('evaluation','A','base'):dict(status='ok',output=output,elapsed_s=.1)}
    torch=SimpleNamespace(cuda=SimpleNamespace(max_memory_reserved=lambda:0))
    rows=evaluate(Model(),None,[case],'base','evaluation',torch,previous)
    assert rows[0]['predicted']=='equivalente' and rows[0]['elapsed_s']==.1
