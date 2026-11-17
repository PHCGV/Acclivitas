"""GPU-only QLoRA subprocess. No network access or credentials are needed here."""
import gc,hashlib,json,math,os,signal,sys,time
from pathlib import Path
from .domain import dumps,digest,parse_judgment,model_input
from .training_contract import CONFIG,PROMPT_SPEC,encode_example,render_input,quality_gate
from .training_environment import environment,verified_model

PREFIX='BENCH_EVENT '
CANCELLED=False


def emit(type,**value):print(PREFIX+dumps(dict(type=type,**value)),flush=True)


def padded_examples(examples,pad_token_id):
    length=max(len(e['input_ids']) for e in examples)
    return {key:[list(e[key])+[pad]*(length-len(e[key])) for e in examples] for key,pad in [('input_ids',pad_token_id),('attention_mask',0),('labels',-100)]}


def artifact_files(folder):
    result={}
    for path in sorted(Path(folder).rglob('*')):
        if path.is_file():
            with path.open('rb') as stream:sha=hashlib.file_digest(stream,'sha256').hexdigest()
            result[str(path.relative_to(folder))]=dict(sha256=sha,size=path.stat().st_size)
    return result


def resource_check(torch):
    if CANCELLED:raise InterruptedError('Cancelamento solicitado; checkpoints concluídos preservados.')
    if torch.cuda.max_memory_reserved()/1024**2>CONFIG['max_vram_mib']:raise MemoryError('Limite de VRAM do processo atingido.')


def load_base(base):
    import torch
    from transformers import AutoTokenizer,AutoModelForCausalLM,BitsAndBytesConfig
    if not torch.cuda.is_available():raise ValueError('GPU CUDA indisponível; não haverá execução em CPU.')
    dtype=torch.bfloat16 if torch.cuda.is_bf16_supported() else torch.float16
    tokenizer=AutoTokenizer.from_pretrained(base['path'],local_files_only=True,trust_remote_code=False)
    if tokenizer.pad_token_id is None:tokenizer.pad_token=tokenizer.eos_token
    model=AutoModelForCausalLM.from_pretrained(base['path'],local_files_only=True,trust_remote_code=False,
        quantization_config=BitsAndBytesConfig(load_in_4bit=True,bnb_4bit_quant_type='nf4',bnb_4bit_use_double_quant=True,bnb_4bit_compute_dtype=dtype),
        device_map={'':0},dtype=dtype,attn_implementation='sdpa')
    model.config.use_cache=False
    emit('telemetry',values=dict(phase='loaded',dtype=str(dtype),device=torch.cuda.get_device_name(),base_revision=base['revision']))
    return model,tokenizer,dtype


def evaluate(model,tokenizer,cases,evaluator,stage,torch,previous=None,prompt_spec=None):
    model.eval();rows=[]
    for case in cases:
        resource_check(torch)
        cached=(previous or {}).get((stage,case['id'],evaluator))
        if cached:
            rows.append(dict(cached,case_id=case['id'],family_id=case['family_id'],expected=case['target']['parecer'],predicted=(cached.get('output') or {}).get('parecer')));continue
        start=time.monotonic();raw='';output=None;error='';status='ok'
        ids=tokenizer.apply_chat_template([dict(role='user',content=render_input(case,prompt_spec))],tokenize=True,add_generation_prompt=True,return_dict=False)
        if len(ids)+CONFIG['max_new_tokens']>CONFIG['max_length']:raise ValueError('Entrada de avaliação excede contexto; nenhuma truncagem foi aplicada.')
        try:
            tensor=torch.tensor([ids],device=model.device)
            with torch.inference_mode():generated=model.generate(input_ids=tensor,attention_mask=torch.ones_like(tensor),max_new_tokens=CONFIG['max_new_tokens'],do_sample=False,use_cache=True,pad_token_id=tokenizer.pad_token_id)
            raw=tokenizer.decode(generated[0,len(ids):],skip_special_tokens=True).strip();output=parse_judgment(raw)
        except (ValueError,TypeError) as exc:status='invalid_output';error=str(exc)
        result=dict(status=status,output=output,elapsed_s=time.monotonic()-start,raw=raw,error=error)
        emit('result',stage=stage,case_id=case['id'],evaluator=evaluator,value=result)
        rows.append(dict(case_id=case['id'],family_id=case['family_id'],expected=case['target']['parecer'],predicted=(output or {}).get('parecer'),**result))
    return rows


def add_adapter(model,candidate):
    from peft import prepare_model_for_kbit_training,get_peft_model,LoraConfig
    value=CONFIG['candidates'][candidate]
    model=prepare_model_for_kbit_training(model,use_gradient_checkpointing=True)
    model=get_peft_model(model,LoraConfig(r=value['rank'],lora_alpha=value['alpha'],lora_dropout=CONFIG['dropout'],target_modules=CONFIG['target_modules'],bias='none',task_type='CAUSAL_LM'))
    trainable=[n for n,p in model.named_parameters() if p.requires_grad]
    if not trainable or any('lora_' not in n for n in trainable):raise ValueError('A base deve permanecer congelada; somente LoRA é treinável.')
    return model


def train(job,base,model,tokenizer,dtype,torch):
    from transformers import Trainer,TrainingArguments,TrainerCallback
    from datasets import Dataset
    cases=job['snapshot']['cases'];candidate=job['spec']['candidate'];folder=Path(job['folder']);attempt=job.get('attempt',0)
    prompt_spec = job.get('prompt', PROMPT_SPEC)
    multilingual = candidate in ('joint', 'en', 'es')
    if multilingual:
        from .multilingual import training_cases
        cases = dict(cases, train=training_cases(cases['train'], candidate),
                     validation=[c for c in cases['validation'] if candidate == 'joint' or c['language'] == candidate])
        emit('telemetry', values={'training_case_ids': [c['id'] for c in cases['train']]})
    encoded={partition:[encode_example(tokenizer,c,c['target'],CONFIG['max_length'],prompt_spec) for c in cases[partition]] for partition in ('train','validation')}
    model=add_adapter(model,'A' if multilingual else candidate)
    class Collator:
        def __call__(self,examples):return {k:torch.tensor(v) for k,v in padded_examples(examples,tokenizer.pad_token_id).items()}
    class Progress(TrainerCallback):
        def __init__(self):self.best=max([-1.]+[a['validation_gate']['accuracy'] for a in job.get('previous_artifacts',[]) if a['validation_gate']['classification_passed']]);self.stale=0
        def on_save(self,args,state,control,**kwargs):
            path=folder/'checkpoints'/f'checkpoint-{state.global_step}'
            emit('checkpoint',value=dict(path=str(path),files=artifact_files(path)))
        def on_step_end(self,args,state,control,**kwargs):
            resource_check(torch)
            emit('telemetry',values=dict(phase='training',step=state.global_step,steps=state.max_steps,epoch=state.epoch,vram_peak_mib=torch.cuda.max_memory_reserved()/1024**2))
        def on_log(self,args,state,control,logs=None,**kwargs):emit('telemetry',values=dict(phase='training',step=state.global_step,log=logs or {}))
        def on_epoch_end(self,args,state,control,**kwargs):
            epoch=round(state.epoch);start=time.monotonic()
            rows=evaluate(model,tokenizer,cases['validation'],'finetuned',f'epoch{epoch}_validation',torch,prompt_spec=prompt_spec)
            gate=quality_gate(rows,role='validation')
            if multilingual:
                by_id = {c['id']: c['language'] for c in cases['validation']}
                gates = {lang: quality_gate([r for r in rows if by_id[r['case_id']] == lang], role='validation')
                         for lang in sorted(set(by_id.values()))}
                gate.update(by_language=gates, accuracy=min(g['accuracy'] for g in gates.values()),
                            classification_passed=all(g['classification_passed'] for g in gates.values()))
            f1=[]
            for label in ('equivalente','parcial','diferente'):
                tp=sum(r['expected']==label and r['predicted']==label for r in rows)
                support=sum(r['expected']==label for r in rows);pred=sum(r['predicted']==label for r in rows)
                f1.append(2*tp/(support+pred) if support+pred else 0.)
            path=folder/(f'adapter-epoch-{epoch}'+(f'-attempt-{attempt}' if attempt else ''));model.save_pretrained(path,safe_serialization=True);tokenizer.save_pretrained(path)
            metadata=dict(training_job_id=job['id'],attempt=attempt,snapshot_id=job['snapshot']['id'],snapshot_sha256=job['snapshot']['sha256'],candidate=candidate,epoch=epoch,
                base={k:v for k,v in base.items() if k!='path'},config=job.get('config',CONFIG),prompt=prompt_spec,validation_gate=gate,macro_f1=sum(f1)/3)
            (path/'experiment.json').write_text(dumps(metadata))
            files=artifact_files(path);value=dict(metadata,path=str(path),files=files,id=digest(dict(files=files,metadata=metadata)))
            emit('artifact',value=value)
            emit('telemetry',values=dict(phase='checkpoint_saved',epoch=epoch,validation=gate,macro_f1=value['macro_f1'],validation_s=time.monotonic()-start))
            score=gate['accuracy'] if gate['classification_passed'] else -1.
            if score>self.best:self.best=score;self.stale=0
            else:self.stale+=1
            if self.stale>=2:control.should_training_stop=True
            model.train()
    args=TrainingArguments(output_dir=str(folder/'checkpoints'),per_device_train_batch_size=1,per_device_eval_batch_size=1,
        gradient_accumulation_steps=CONFIG['gradient_accumulation_steps'],learning_rate=CONFIG['learning_rate'],weight_decay=CONFIG['weight_decay'],
        num_train_epochs=CONFIG['num_train_epochs'],optim=CONFIG['optimizer'],max_grad_norm=CONFIG['max_grad_norm'],
        bf16=dtype==torch.bfloat16,fp16=dtype==torch.float16,gradient_checkpointing=True,seed=42,data_seed=42,
        save_strategy='epoch',save_total_limit=2,eval_strategy='epoch',prediction_loss_only=True,logging_steps=1,
        report_to=[],push_to_hub=False,dataloader_num_workers=0,remove_unused_columns=True)
    validation = Dataset.from_list(encoded['validation'])
    if multilingual:
        validation = {
            lang: Dataset.from_list([row for row, case in zip(encoded['validation'], cases['validation'])
                                     if case['language'] == lang])
            for lang in sorted({case['language'] for case in cases['validation']})
        }
    trainer=Trainer(model=model,args=args,train_dataset=Dataset.from_list(encoded['train']),eval_dataset=validation,data_collator=Collator(),callbacks=[Progress()])
    started=time.monotonic()
    try:trainer.train(resume_from_checkpoint=job.get('resume_checkpoint'))
    except InterruptedError:
        path=folder/'cancelled-checkpoint';trainer.save_model(str(path));tokenizer.save_pretrained(path)
        emit('telemetry',values=dict(phase='cancelled_checkpoint_saved',checkpoint=str(path)));raise
    emit('telemetry',values=dict(phase='training_complete',training_s=time.monotonic()-started,log_history=trainer.state.log_history))


def smoke(job,base,model,tokenizer,torch):
    from peft import PeftModel
    model=add_adapter(model,'A');model.train()
    case=dict(objective='Preservar pessoa e profissão.',reference='My uncle is a dentist.',accepted=['My uncle is a dentist.'],answer="My uncle's a dentist.")
    row=encode_example(tokenizer,case,dict(parecer='equivalente',explicacao_pt='A contração mantém a pessoa e a profissão.'),CONFIG['max_length'])
    tensors={k:torch.tensor([row[k]],device=model.device) for k in ('input_ids','attention_mask','labels')}
    optimizer=torch.optim.AdamW([p for p in model.parameters() if p.requires_grad],lr=1e-4)
    before={n:p.detach().clone() for n,p in model.named_parameters() if p.requires_grad}
    loss=model(**tensors).loss
    if not torch.isfinite(loss):raise ValueError('Perda não finita no teste técnico.')
    loss.backward();resource_check(torch);optimizer.step();optimizer.zero_grad()
    changed=any(not torch.equal(before[n],p.detach()) for n,p in model.named_parameters() if p.requires_grad)
    if not changed:raise ValueError('O teste técnico não atualizou o adaptador.')
    path=Path(job['folder'])/'smoke-adapter';model.save_pretrained(path,safe_serialization=True);tokenizer.save_pretrained(path)
    del tensors,optimizer,before;model=model.unload();gc.collect();torch.cuda.empty_cache()
    restored=PeftModel.from_pretrained(model,path,is_trainable=False)
    if not any('lora_' in n for n,_ in restored.named_parameters()):raise ValueError('Recarga do adaptador falhou.')
    emit('telemetry',values=dict(phase='smoke_complete',loss=float(loss.detach()),adapter_changed=changed,reloaded=True,completion_tokens=sum(x!=-100 for x in row['labels']),base_revision=base['revision'],vram_peak_mib=torch.cuda.max_memory_reserved()/1024**2,scope='technical_only_not_quality'))


def evaluation(job,base,model,tokenizer,torch):
    from peft import PeftModel
    import subprocess
    cases=job['snapshot']['cases'][job['spec']['role']]
    candidate = job['artifact']['candidate']
    if candidate in ('en', 'es'):
        cases = [c for c in cases if c['language'] == candidate]
    previous={(r['stage'],r['case_id'],r['evaluator']):r for r in job.get('previous_results',[])}
    evaluate(model,tokenizer,cases,'base','evaluation',torch,previous,job.get('prompt'))
    model=PeftModel.from_pretrained(model,job['artifact']['path'],is_trainable=False)
    rows=evaluate(model,tokenizer,cases,'finetuned','evaluation',torch,previous,job.get('prompt'))
    # This protocol is identical to the existing JVM worker; no Python copy of StudyRules.
    from .worker import rules
    captured=[]
    def collect(event):captured.append(event)
    # rules() emits standard BENCH_EVENT results; capture those to add explicit stages/composition.
    import contextlib,io
    stream=io.StringIO()
    with contextlib.redirect_stdout(stream):rules([c for c in cases if ('evaluation',c['id'],'rules') not in previous],job['baseline_command'])
    for line in stream.getvalue().splitlines():
        if line.startswith(PREFIX):captured.append(json.loads(line[len(PREFIX):]))
    by_id={r['case_id']:r for r in rows}
    captured += [dict(type='result',case_id=c['id'],**{k:v for k,v in previous[('evaluation',c['id'],'rules')].items() if k not in ('type','case_id')}) for c in cases if ('evaluation',c['id'],'rules') in previous]
    for event in captured:
        if event['type']!='result':continue
        result={k:event.get(k) for k in ('status','output','elapsed_s','raw','error')}
        emit('result',stage='evaluation',case_id=event['case_id'],evaluator='rules',value=result)
        if ('evaluation',event['case_id'],'rules_first') in previous:continue
        first=result['status']=='ok' and (result.get('output') or {}).get('parecer')=='equivalente'
        chosen=result if first else {k:by_id[event['case_id']].get(k) for k in ('status','output','elapsed_s','raw','error')}
        chosen=dict(chosen,details=dict(source='rules' if first else 'finetuned'),output=dict(chosen['output'],explicacao_pt='Aceite por correspondência explícita nas regras.' if first else 'Sem aceite pelas regras; parecer do Gemma ajustado.') if chosen.get('output') else None)
        emit('result',stage='evaluation',case_id=event['case_id'],evaluator='rules_first',value=chosen)


def main():
    if '--probe' in sys.argv:
        import importlib.metadata
        value=environment();value['versions']={p:importlib.metadata.version(p) for p in ('torch','transformers','peft','trl','bitsandbytes','accelerate','datasets')}
        print(dumps(value));return
    job=json.loads(sys.stdin.readline());base=verified_model()
    from .multilingual import CONFIG_V2, PROMPT_V2
    if (job['config'], job['prompt']) not in ((CONFIG, PROMPT_SPEC), (CONFIG_V2, PROMPT_V2)):raise ValueError('O contrato do worker mudou; esta execução não é reproduzível.')
    if job['kind']=='evaluate' and job['artifact']['base']!={k:v for k,v in base.items() if k!='path'}:raise ValueError('O adaptador pertence a outra revisão ou conteúdo da base.')
    info=environment()
    if not info['ready']:raise ValueError('Pré-verificação recusada: GPU, pesos, 5 GiB livres de VRAM e 6 GiB disponíveis de RAM são obrigatórios.')
    import torch
    from transformers import set_seed
    torch.set_num_threads(4);set_seed(42)
    model,tokenizer,dtype=load_base(base);start=time.monotonic()
    if job['kind']=='train':train(job,base,model,tokenizer,dtype,torch)
    elif job['kind']=='smoke':smoke(job,base,model,tokenizer,torch)
    else:evaluation(job,base,model,tokenizer,torch)
    emit('telemetry',values=dict(process_s=time.monotonic()-start,vram_peak_mib=torch.cuda.max_memory_reserved()/1024**2));emit('done')


def stop(signum,frame):
    global CANCELLED
    CANCELLED=True

if __name__=='__main__':
    signal.signal(signal.SIGTERM,stop)
    try:main()
    except InterruptedError as exc:emit('fatal',status='cancelled',error=str(exc))
    except (MemoryError,) as exc:emit('fatal',status='memory_error',error=str(exc))
    except Exception as exc:
        status='memory_error' if 'out of memory' in str(exc).lower() else 'runtime_error'
        emit('fatal',status=status,error=str(exc));sys.exit(1)
