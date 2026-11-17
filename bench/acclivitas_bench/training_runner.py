"""One GPU subprocess, using the existing runner's mutex and cancellation channel."""
import hashlib,json,os,queue,signal,subprocess,threading,time
from pathlib import Path
from .domain import dumps,digest
from .store import Conflict
from .training_store import TrainingStore
from .training_contract import CONFIG
from .training_environment import environment,TRAIN_PYTHON
from .training_worker import PREFIX,artifact_files


def fingerprint():
    from .runner import ROOT,baseline_metadata
    files=['bench/acclivitas_bench/multilingual.py','bench/train/requirements.lock.txt','bench/acclivitas_bench/training_contract.py','bench/acclivitas_bench/training_worker.py']
    return dict(files={f:hashlib.sha256((ROOT/f).read_bytes()).hexdigest() for f in files},baseline=baseline_metadata())


def start(runner,kind,spec,resume_id=None,campaign_id=None):
    with runner.lock:
        if runner.thread and runner.thread.is_alive():raise Conflict('Já existe um processamento em andamento.')
        info=environment()
        if not runner.test_worker and not info['ready']:raise ValueError('Pré-verificação recusada. Confira pesos oficiais, GPU e pelo menos 6 GiB de RAM/5 GiB de VRAM disponíveis no painel.')
        training=TrainingStore(runner.store,campaign_id) if campaign_id else TrainingStore(runner.store)
        if resume_id:
            original=training.job(resume_id)
            old_fingerprint=original['telemetry'].get('runtime_manifest')
            if old_fingerprint and old_fingerprint!=fingerprint():raise ValueError('Código ou dependências mudaram; restaure as versões registradas antes de retomar.')
            old_environment=original['telemetry'].get('environment')
            if old_environment and old_environment.get('model')!=info['model']:raise ValueError('Os pesos oficiais mudaram desde a execução; não é possível retomar o mesmo experimento.')
            job=training.resume_job(resume_id)
        else:job=training.create_job(kind,spec)
        runner.active=job['id'];runner.active_kind='training';runner.stop_event.clear()
        runner.thread=threading.Thread(target=execute,args=(runner,training,job),daemon=True);runner.thread.start()
        return job


def execute(runner,training,job):
    from .runner import ROOT,BASELINE,baseline_metadata
    folder=(runner.data_dir/'training'/job['id']).resolve();folder.mkdir(parents=True,exist_ok=True)
    payload=dict(job,folder=str(folder),baseline_command=[str(BASELINE)],baseline=baseline_metadata())
    process=None;events=queue.Queue();status='runtime_error';message='Processo terminou sem confirmar conclusão.'
    telemetry=dict(job.get('telemetry',{}));telemetry.update(phase='starting',baseline=payload['baseline']);telemetry.setdefault('environment',environment());telemetry.update(rss_peak_mib=0.,vram_peak_mib=0.,gpu_process_peak_mib=0.);telemetry.setdefault('history',[]);telemetry.setdefault('runtime_manifest',fingerprint())
    started=last_event=time.monotonic();cancel_at=None;last_sample=0
    try:
        if job['kind'] in ('train','evaluate'):payload['snapshot']=training.snapshot(job['spec']['snapshot_id'],allow_test=job['kind']=='evaluate')
        if job['kind']=='evaluate':payload['artifact']=training.artifact(job['spec']['artifact_id'])
        if job['kind']=='evaluate' and payload['artifact']['candidate'] in ('en','es'):
            role=job['spec']['role']
            payload['snapshot']['cases'][role]=[c for c in payload['snapshot']['cases'][role] if c['language']==payload['artifact']['candidate']]
        payload['previous_results']=training.results(job['id']);payload['previous_artifacts']=training.artifacts(job['id']);payload['attempt']=len(telemetry.get('attempts',[]))
        training.telemetry(job['id'],telemetry)
        if job['kind']=='train' and telemetry.get('checkpoint'):
            checkpoint=telemetry['checkpoint'];path=Path(checkpoint['path']).resolve()
            if not path.is_relative_to(folder) or artifact_files(path)!=checkpoint['files']:raise ValueError('Checkpoint de retomada ausente ou alterado.')
            payload['resume_checkpoint']=str(path)
        if 'artifact' in payload:
            artifact=payload['artifact'];path=Path(artifact['path']).resolve()
            if not path.is_relative_to((runner.data_dir/'training').resolve()) or artifact_files(path)!=artifact['files']:raise ValueError('Adaptador ausente, alterado ou fora da pasta de experimentos.')
        env=dict(os.environ,PYTHONPATH=str(ROOT/'bench'),OPENBLAS_NUM_THREADS='4',OMP_NUM_THREADS='4',MKL_NUM_THREADS='4',HF_HUB_OFFLINE='1',HF_HUB_DISABLE_TELEMETRY='1',TOKENIZERS_PARALLELISM='false')
        env.setdefault('JAVA_HOME','/usr/lib/jvm/java-17-temurin-jdk')
        command=runner.worker_command if runner.test_worker else [str(TRAIN_PYTHON),'-m','acclivitas_bench.training_worker']
        job_path=folder/f"job-attempt-{payload['attempt']}.json"
        job_path.write_text(dumps(payload));job_path.chmod(0o600)
        with (folder/f"worker-attempt-{payload['attempt']}.log").open('w') as log:
            process=subprocess.Popen(command,stdin=subprocess.PIPE,stdout=subprocess.PIPE,stderr=log,text=True,bufsize=1,env=env,start_new_session=True,cwd=ROOT);runner.process=process
            def read():
                try:
                    for line in process.stdout:
                        if line.startswith(PREFIX):events.put(json.loads(line[len(PREFIX):]))
                except (ValueError,OSError):events.put(dict(type='fatal',status='runtime_error',error='Protocolo do worker inválido.'))
                finally:events.put(None)
            threading.Thread(target=read,daemon=True).start();process.stdin.write(dumps(payload)+'\n');process.stdin.close()
            while True:
                elapsed=time.monotonic()-started
                if runner.stop_event.is_set() and cancel_at is None:
                    cancel_at=time.monotonic();os.killpg(process.pid,signal.SIGTERM)
                if cancel_at and (process.poll() is not None or time.monotonic()-cancel_at>30):status='cancelled';message='Cancelado; resultados e checkpoints concluídos preservados.';break
                if elapsed>CONFIG['wall_time_s']:status='timeout';message='Limite de uma hora atingido.';break
                if time.monotonic()-last_event>CONFIG['stall_time_s']:status='timeout';message='Worker sem progresso dentro do limite.';break
                if time.monotonic()-last_sample>=1:
                    last_sample=time.monotonic()
                    try:
                        rss=next(float(line.split()[1])/1024 for line in Path(f'/proc/{process.pid}/status').read_text().splitlines() if line.startswith('VmRSS:'))
                        telemetry['rss_peak_mib']=max(telemetry['rss_peak_mib'],rss)
                    except (OSError,StopIteration):pass
                    if not runner.test_worker:
                        try:
                            measured=subprocess.run(['nvidia-smi','--query-compute-apps=pid,used_gpu_memory','--format=csv,noheader,nounits'],capture_output=True,text=True,timeout=3,check=True)
                            used=[float(line.split(',')[1].strip()) for line in measured.stdout.splitlines() if line.split(',')[0].strip()==str(process.pid)]
                            if used:telemetry['gpu_process_peak_mib']=max(telemetry.get('gpu_process_peak_mib',0),used[0])
                            if used and used[0]>CONFIG['max_vram_mib']:status='memory_error';message='Limite observado de 5,5 GiB de VRAM do processo atingido.';break
                        except (OSError,subprocess.SubprocessError,ValueError,IndexError):pass
                    if telemetry['rss_peak_mib']>CONFIG['max_rss_mib']:status='memory_error';message='Limite de 6 GiB de RAM do processo atingido.';break
                try:event=events.get(timeout=.2)
                except queue.Empty:continue
                if event is None:
                    if cancel_at:status='cancelled';message='Cancelamento solicitado.'
                    break
                last_event=time.monotonic();kind=event['type']
                if kind=='telemetry':
                    value=event['values'];telemetry.update(value)
                    if 'validation' in value or 'log' in value:telemetry['history'].append(value)
                elif kind=='result':training.result(job['id'],event['stage'],event['case_id'],event['evaluator'],event['value'])
                elif kind=='checkpoint':
                    value=event['value'];path=Path(value['path']).resolve()
                    if not path.is_relative_to(folder) or artifact_files(path)!=value['files']:raise ValueError('Checkpoint de retomada inválido.')
                    telemetry['checkpoint']=value
                elif kind=='artifact':
                    value=event['value'];path=Path(value['path']).resolve()
                    if not path.is_relative_to(folder) or artifact_files(path)!=value['files'] or value['id']!=digest(dict(files=value['files'],metadata={k:v for k,v in value.items() if k not in ('id','path','files')})):raise ValueError('Checkpoint não passou na verificação de integridade.')
                    training.save_artifact(job['id'],value)
                elif kind=='fatal':status=event['status'];message=event.get('error','Falha no worker.');break
                elif kind=='done':status='completed';message='Processamento concluído.';break
                if telemetry.get('vram_peak_mib',0)>CONFIG['max_vram_mib']:status='memory_error';message='Limite de VRAM atingido.';break
                training.telemetry(job['id'],telemetry)
    except Exception as exc:message=str(exc)
    finally:
        if process:runner._kill(process)
        if status=='completed':
            complete=(bool(telemetry.get('adapter_changed') and telemetry.get('reloaded')) if job['kind']=='smoke' else bool(training.artifacts(job['id'])) if job['kind']=='train' else len(training.results(job['id'],'evaluation'))==4*len(payload['snapshot']['cases'][job['spec']['role']]))
            if not complete:status='interrupted';message='O worker não entregou todos os resultados ou evidências técnicas esperados.'
        if runner.stop_event.is_set():status='cancelled'
        telemetry.update(phase=status,elapsed_s=time.monotonic()-started);training.telemetry(job['id'],telemetry)
        training.finish_job(job['id'],status,message);runner.process=None
