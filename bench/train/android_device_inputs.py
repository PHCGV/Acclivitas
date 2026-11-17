"""Build input-only files for a physical-device benchmark."""
import argparse
import json
from pathlib import Path

from acclivitas_bench.multilingual import CAMPAIGN_ID, input_v2
from acclivitas_bench.store import Store
from acclivitas_bench.training_store import TrainingStore


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('evaluation', nargs='?')
    parser.add_argument('candidate', type=Path, nargs='?')
    parser.add_argument('--four-language-snapshot', type=Path)
    parser.add_argument('--data-dir', type=Path, default=Path('.tooling/llm-bench'))
    args = parser.parse_args()
    if args.four_language_snapshot:
        from acclivitas_bench.domain import digest
        from acclivitas_bench.four_languages import CAMPAIGN, CLASSES, LANGUAGES
        snapshot = json.loads(args.four_language_snapshot.read_text())
        checksum = snapshot.pop('sha256')
        if snapshot['campaign'] != CAMPAIGN or digest(snapshot) != checksum:
            parser.error('Retrato de quatro idiomas incompatível.')
        validation = snapshot['partitions']['validation']
        cases = []
        for lang in LANGUAGES:
            for label in CLASSES:
                subset = [c for c in validation if c['language'] == lang and c['expected'] == label]
                if len(subset) < 10:
                    parser.error('São necessárias 10 correções por classe e idioma.')
                cases.extend(dict(input_v2(c), id=c['id'], version=c['version']) for c in subset[:10])
        print(json.dumps(dict(role='validation', snapshot_sha256=checksum, cases=cases), ensure_ascii=False))
        return
    if not args.evaluation or not args.candidate:
        parser.error('Informe a avaliação e o arquivo do candidato.')
    training = TrainingStore(Store(args.data_dir / 'bench.sqlite3'), CAMPAIGN_ID)
    candidate = json.loads(args.candidate.read_text())
    run = training.job(args.evaluation)
    if run['kind'] != 'evaluate' or run['spec']['artifact_id'] != candidate['id']:
        parser.error('Escolha uma avaliação do mesmo adaptador.')
    if candidate['id'] not in training.campaign().get('selected_artifacts', []):
        parser.error('O adaptador deve ter sido fixado pela validação.')
    role = run['spec']['role']
    snapshot = training.snapshot(run['spec']['snapshot_id'], allow_test=role == 'test')
    cases = [dict(input_v2(c), id=c['id'], version=c['version']) for c in snapshot['cases'][role]
             if c['language'] in candidate['languages']]
    print(json.dumps(dict(role=role, snapshot_sha256=snapshot['sha256'], cases=cases), ensure_ascii=False))

if __name__ == '__main__':
    main()
