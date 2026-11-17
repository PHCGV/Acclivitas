"""Export a selected adapter locally. Export alone grants no Android approval."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import subprocess
import tempfile

from acclivitas_bench.multilingual import CAMPAIGN_ID
from acclivitas_bench.store import Store
from acclivitas_bench.training_environment import verified_model
from acclivitas_bench.training_store import TrainingStore
from acclivitas_bench.training_worker import artifact_files


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('artifact_id')
    parser.add_argument('output', type=Path)
    parser.add_argument('--data-dir', type=Path, default=Path('.tooling/llm-bench'))
    parser.add_argument('--exporter', required=True, help='Absolute path to litert-torch in its export environment')
    args = parser.parse_args()
    training = TrainingStore(Store(args.data_dir / 'bench.sqlite3'), CAMPAIGN_ID)
    campaign = training.campaign()
    if not campaign or args.artifact_id not in campaign.get('selected_artifacts', []):
        parser.error('Selecione o adaptador pela validação antes de exportar.')
    artifact = training.artifact(args.artifact_id)
    base = verified_model()
    if artifact['base'] != {k: v for k, v in base.items() if k != 'path'}:
        parser.error('A revisão da base difere do treinamento.')
    adapter = Path(artifact['path']).resolve()
    if not adapter.is_relative_to((args.data_dir / 'training').resolve()) or artifact_files(adapter) != artifact['files']:
        parser.error('Adaptador alterado ou ausente.')
    args.output.mkdir(parents=True, exist_ok=False)
    from transformers import AutoModelForCausalLM, AutoTokenizer
    from peft import PeftModel
    with tempfile.TemporaryDirectory(prefix='merged-', dir=args.output) as tmp:
        model = AutoModelForCausalLM.from_pretrained(base['path'], local_files_only=True, dtype='auto')
        merged = PeftModel.from_pretrained(model, adapter, is_trainable=False).merge_and_unload(safe_merge=True)
        merged.save_pretrained(tmp, safe_serialization=True)
        AutoTokenizer.from_pretrained(base['path'], local_files_only=True).save_pretrained(tmp)
        del model, merged
        subprocess.run([args.exporter, 'export_hf', '--model='+tmp, '--output_dir='+str(args.output),
                        '--quantization_recipe=dynamic_wi8_afp32', '--cache_length=1024'],
                       env=dict(os.environ, HF_HUB_OFFLINE='1'), check=True)
    bundle, = args.output.glob('*.litertlm')
    with bundle.open('rb') as f:
        sha = hashlib.file_digest(f, 'sha256').hexdigest()
    metadata = dict(id=args.artifact_id, filename=bundle.name, size=bundle.stat().st_size, sha256=sha,
                    languages=['en','es'] if artifact['candidate']=='joint' else [artifact['candidate']],
                    base=artifact['base'], prompt=artifact['prompt'], config=artifact['config'],
                    quantization='dynamic_wi8_afp32', backend='CPU', approved_for_android=False)
    (args.output/'candidate.json').write_text(json.dumps(metadata, ensure_ascii=False, indent=2)+'\n')

if __name__ == '__main__':
    main()
