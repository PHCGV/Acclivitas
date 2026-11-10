"""Cheap local environment inspection; CUDA probing belongs to the training process."""
import hashlib,json,subprocess
from pathlib import Path
from .training_contract import CONFIG,MODEL_ID
ROOT=Path(__file__).resolve().parents[2]
TRAIN_PYTHON=ROOT/'.tooling/llm-train-venv/bin/python'
LOCK=ROOT/'.tooling/llm-training/model.lock.json'


def environment():
    ram={r.split(':')[0]:int(r.split()[1])/1024 for r in Path('/proc/meminfo').read_text().splitlines() if r.startswith(('MemTotal:','MemAvailable:'))}
    gpu=None
    try:
        r=subprocess.run(['nvidia-smi','--query-gpu=name,memory.total,memory.free,memory.used','--format=csv,noheader,nounits'],capture_output=True,text=True,timeout=5,check=True)
        name,total,free,used=r.stdout.splitlines()[0].rsplit(',',3);gpu=dict(name=name.strip(),total_mib=int(total),free_mib=int(free),used_mib=int(used))
    except (OSError,subprocess.SubprocessError,ValueError,IndexError):pass
    model=json.loads(LOCK.read_text()) if LOCK.is_file() else None
    available=bool(model and all((Path(model['path'])/f).is_file() for f in model['files']))
    return dict(runtime_available=TRAIN_PYTHON.is_file(),model_available=available,model_id=MODEL_ID,model={k:v for k,v in (model or {}).items() if k!='path'},
        ram=ram,gpu=gpu,ready=bool(TRAIN_PYTHON.is_file() and available and gpu and gpu['free_mib']>=CONFIG['min_vram_free_mib'] and ram['MemAvailable']>=CONFIG['min_ram_available_mib']))


def verified_model():
    if not LOCK.is_file():raise ValueError('Prepare primeiro os pesos oficiais com bench/train/prepare_model.py.')
    value=json.loads(LOCK.read_text());base=Path(value['path'])
    for name,info in value['files'].items():
        path=base/name
        if not path.is_file() or path.stat().st_size!=info['size']:raise ValueError('Artefato base ausente ou alterado: '+name)
        with path.open('rb') as stream:
            if hashlib.file_digest(stream,'sha256').hexdigest()!=info['sha256']:raise ValueError('Hash da base divergente: '+name)
    return value
