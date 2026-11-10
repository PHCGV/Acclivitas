"""Download only the authorized official repository; never persist credentials here."""
import argparse,hashlib,json,os,re,sys
from pathlib import Path
from huggingface_hub import HfApi,snapshot_download

ROOT=Path(__file__).resolve().parents[2]
MODEL='google/gemma-3-1b-it'

def lock_model(path,revision):
    path=Path(path).resolve()
    if not re.fullmatch(r'[a-f0-9]{40}',revision):raise ValueError('Informe a revisão oficial completa (40 caracteres).')
    config=json.loads((path/'config.json').read_text())
    if config.get('model_type')!='gemma3_text' or config.get('hidden_size')!=1152:raise ValueError('A pasta não corresponde à arquitetura do Gemma 3 1B.')
    required=['config.json','tokenizer_config.json','tokenizer.json']
    if any(not (path/f).is_file() for f in required) or not list(path.glob('*.safetensors')):raise ValueError('Pesos ou tokenizer incompletos.')
    files={}
    for p in sorted(path.rglob('*')):
        if p.is_file() and '.cache' not in p.parts and p.suffix in ('.json','.safetensors','.model'):
            with p.open('rb') as stream:sha=hashlib.file_digest(stream,'sha256').hexdigest()
            files[str(p.relative_to(path))]=dict(sha256=sha,size=p.stat().st_size)
    pin_path=ROOT/'bench/train/base.lock.json'
    if pin_path.is_file():
        pin=json.loads(pin_path.read_text())
        if revision==pin['revision'] and files!=pin['files']:raise ValueError('Os arquivos diferem dos hashes oficiais fixados para esta revisão.')
    value=dict(model_id=MODEL,revision=revision,path=str(path),files=files)
    dest=ROOT/'.tooling/llm-training/model.lock.json';dest.parent.mkdir(parents=True,exist_ok=True)
    dest.write_text(json.dumps(value,indent=2));dest.chmod(0o600)
    return dict(model_id=MODEL,revision=revision,files=len(files),weights_bytes=sum(v['size'] for k,v in files.items() if k.endswith('.safetensors')))


def main():
    parser=argparse.ArgumentParser();parser.add_argument('--source');parser.add_argument('--revision');parser.add_argument('--download',action='store_true');args=parser.parse_args()
    if args.download:
        try:
            pin=json.loads((ROOT/'bench/train/base.lock.json').read_text())
            info=HfApi().model_info(MODEL,revision=args.revision or pin['revision'])
            # Authorization is checked by the server; no license acceptance or token management here.
            path=snapshot_download(MODEL,revision=info.sha,local_dir=ROOT/'.tooling/llm-training/base',allow_patterns=['*.json','*.model','*.safetensors'])
            print(json.dumps(lock_model(path,info.sha)))
        except Exception:
            print('Não foi possível obter os pesos oficiais. Confira acesso à licença, hf auth login e conexão. Nenhuma credencial foi registrada.',file=sys.stderr);sys.exit(1)
    elif args.source and args.revision:print(json.dumps(lock_model(args.source,args.revision)))
    else:parser.error('Use --download ou --source PASTA --revision SHA_OFICIAL.')

if __name__=='__main__':main()
