"""Prepare a four-language QLoRA job using the existing isolated worker."""
import argparse
import json
from pathlib import Path
import subprocess

from acclivitas_bench.domain import digest
from acclivitas_bench.four_languages import FourLanguages
from acclivitas_bench.multilingual import CONFIG_V2, PROMPT_V2
from acclivitas_bench.store import Store
from acclivitas_bench.training_environment import TRAIN_PYTHON, environment


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('database', type=Path)
    parser.add_argument('output', type=Path)
    parser.add_argument('--execute', action='store_true')
    args = parser.parse_args()
    try:
        data = FourLanguages(Store(args.database)).development(require_targets=True)
    except ValueError as error:
        parser.error(str(error))
    snapshot = dict(id=data['sha256'], sha256=data['sha256'],
                    cases={role:data['partitions'][role] for role in ('train','validation')})
    args.output.mkdir(parents=True)
    job = dict(id=digest(snapshot), kind='train', spec={'candidate':'joint'}, snapshot=snapshot,
               config=CONFIG_V2, prompt=PROMPT_V2, folder=str(args.output.resolve()))
    request = json.dumps(job, ensure_ascii=False)
    (args.output/'job.json').write_text(request+'\n')
    if args.execute:
        if not environment()['ready']:
            parser.error('A pré-verificação de GPU, memória ou pesos falhou.')
        with (args.output/'worker.jsonl').open('w') as output:
            subprocess.run([str(TRAIN_PYTHON), '-m', 'acclivitas_bench.training_worker'],
                           input=request+'\n', text=True, stdout=output, check=True,
                           timeout=CONFIG_V2['wall_time_s'])


if __name__ == '__main__':
    main()
