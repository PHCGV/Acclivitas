"""Small random Gemma architecture fixture. Software evidence only, never a quality run."""
import contextlib,json,tempfile,gc
from pathlib import Path
import torch
from transformers import Gemma3TextConfig,Gemma3ForCausalLM,PreTrainedTokenizerFast
from tokenizers import Tokenizer,models,pre_tokenizers
from acclivitas_bench.training_worker import load_base,train,smoke
import acclivitas_bench.training_worker as worker
from acclivitas_bench.training_contract import CONFIG


def main():
    if not torch.cuda.is_available():raise RuntimeError('CUDA indisponível para este teste de software.')
    with tempfile.TemporaryDirectory(prefix='acclivitas-qlora-fixture-') as temp:
        root=Path(temp);base=root/'base';base.mkdir()
        config=Gemma3TextConfig(vocab_size=128,hidden_size=32,intermediate_size=64,num_hidden_layers=2,num_attention_heads=4,num_key_value_heads=2,head_dim=8,max_position_embeddings=1024,sliding_window=256,pad_token_id=0,eos_token_id=2,bos_token_id=1,query_pre_attn_scalar=8)
        model=Gemma3ForCausalLM(config);model.save_pretrained(base);del model
        vocab={'[PAD]':0,'[BOS]':1,'[EOS]':2,'[UNK]':3};vocab.update({str(i):i for i in range(4,128)})
        backend=Tokenizer(models.WordLevel(vocab,unk_token='[UNK]'));backend.pre_tokenizer=pre_tokenizers.Whitespace()
        tokenizer=PreTrainedTokenizerFast(tokenizer_object=backend,pad_token='[PAD]',bos_token='[BOS]',eos_token='[EOS]',unk_token='[UNK]')
        tokenizer.chat_template="{{ bos_token }}{% for message in messages %}{{ message['content'] }}{% endfor %}{% if add_generation_prompt %}4{% endif %}"
        tokenizer.save_pretrained(base)
        descriptor=dict(path=str(base),model_id='software_test_random_gemma',revision='fixture_only')
        model,tokenizer,dtype=load_base(descriptor)
        job=dict(folder=str(root/'smoke'))
        smoke(job,descriptor,model,tokenizer,torch)
        del model;torch.cuda.empty_cache()
        model,tokenizer,dtype=load_base(descriptor)
        cases=[dict(id=f'FIX-{i}',version=1,family_id=f'f{i}',category='software_test',objective='Software fixture.',reference='4 5',accepted=['4 5'],answer='4',target=dict(parecer=label,explicacao_pt='Software fixture.')) for i,label in enumerate(('equivalente','parcial','diferente'))]
        snapshot=dict(id='fixture',sha256='fixture_only',cases=dict(train=cases,validation=cases))
        original=CONFIG.copy();CONFIG.update(num_train_epochs=3,max_new_tokens=2,gradient_accumulation_steps=1)
        try:
            original_emit=worker.emit;artifacts=[]
            def interrupted_emit(type,**value):
                original_emit(type,**value)
                if type=='artifact':artifacts.append(value['value'])
                if type=='checkpoint':worker.CANCELLED=True
            worker.emit=interrupted_emit
            try:
                train(dict(id='software_fixture',folder=str(root/'train'),snapshot=snapshot,spec={'candidate':'A'}),descriptor,model,tokenizer,dtype,torch)
                raise AssertionError('A interrupção técnica deveria ter ocorrido.')
            except InterruptedError:pass
            finally:worker.emit=original_emit;worker.CANCELLED=False
            assert (root/'train/adapter-epoch-1/adapter_model.safetensors').is_file()
            checkpoints=list((root/'train/checkpoints').glob('checkpoint-*'));assert checkpoints
            del model;gc.collect();torch.cuda.empty_cache()
            model,tokenizer,dtype=load_base(descriptor)
            train(dict(id='software_fixture',folder=str(root/'train'),snapshot=snapshot,spec={'candidate':'A'},resume_checkpoint=str(checkpoints[-1]),attempt=1,previous_artifacts=artifacts),descriptor,model,tokenizer,dtype,torch)
            assert (root/'train/adapter-epoch-3-attempt-1/adapter_model.safetensors').is_file()
        finally:CONFIG.clear();CONFIG.update(original)
        print(json.dumps(dict(scope='software_test_random_architecture_only',cuda=True,nf4=True,trainer_completed=True,adapter_reloaded=True,interrupted_and_resumed=True)))

if __name__=='__main__':main()
