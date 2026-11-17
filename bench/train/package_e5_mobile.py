"""Package the diagnostic cascade without granting any production language approval."""
import argparse
from pathlib import Path
import json
from zipfile import ZipFile

import numpy as np

from acclivitas_bench.domain import digest
from acclivitas_bench.paraphrase_guard import CUES, NUMBERS, UNITS, VALUES
from boosting_pawsx import sha
from four_language_benchmark import embeddings
from paraphrase_recovery import VARIANTS, train_and_calibrate, variant


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ('snapshot','baseline','encoder','export','output'):
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    snapshot = json.loads(args.snapshot.read_text())
    baseline = json.loads(args.baseline.read_text())
    if (digest(snapshot) != baseline['identity']['snapshot_sha256']
            or sha(args.encoder/'model.safetensors') != baseline['encoder_sha256']):
        parser.error('Retrato ou encoder divergente.')
    indexed = {r['id']: r for r in snapshot['train']}
    rows = [dict(indexed[r['id']], **r) for r in baseline['rows']]
    matrix = embeddings(rows, args.encoder)
    y = np.array([r['expected']=='equivalente' for r in rows], dtype=int)
    groups = np.array([r['family_id'] for r in rows])
    models = []
    for fold in baseline['folds']:
        train = np.array([i for i,r in enumerate(rows) if r['id'] not in fold and r['id']!='AC-049'
                          and not (r['rules_accepted'] or variant(r))])
        model, calibration, threshold = train_and_calibrate(matrix,y,groups,train)
        models.append(dict(weights=model.coef_[0].tolist(), intercept=float(model.intercept_[0]),
                           calibration_weight=float(calibration.coef_[0,0]),
                           calibration_intercept=float(calibration.intercept_[0]), threshold=threshold))
    config = dict(schema=1, feature_contract='pair-features-v1-e5-384', models=models,
                  languages=['en','es','fr','it'], variants=VARIANTS,
                  cues=CUES, values=VALUES, numbers=NUMBERS, units=list(UNITS),
                  snapshot_sha256=digest(snapshot), source_encoder_sha256=baseline['encoder_sha256'])
    files = ('encoder.onnx','tokenizer.onnx')
    manifest = dict(id='e5-cascade-diagnostic-v1', approved_languages=[],
                    files={f:dict(sha256=sha(args.export/f),size=(args.export/f).stat().st_size) for f in files})
    raw = json.dumps(config,ensure_ascii=False).encode()
    import hashlib
    manifest['files']['config.json'] = dict(sha256=hashlib.sha256(raw).hexdigest(),size=len(raw))
    with ZipFile(args.output, 'x') as package:
        for f in files:
            package.write(args.export/f,f)
        package.writestr('config.json',raw)
    manifest.update(sha256=sha(args.output),size=args.output.stat().st_size)
    print(json.dumps(manifest,ensure_ascii=False))


if __name__ == '__main__':
    main()
