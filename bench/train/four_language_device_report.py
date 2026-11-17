"""Summarize physical-device capture for the four-language validation sample."""
import argparse
import json
from math import ceil, isfinite
from pathlib import Path

from acclivitas_bench.domain import digest, parse_judgment
from acclivitas_bench.four_languages import CAMPAIGN, CLASSES, LANGUAGES
from boosting_pawsx import sha


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ('snapshot', 'capture', 'model', 'apk'):
        parser.add_argument(name,type=Path)
    args = parser.parse_args()
    snapshot = json.loads(args.snapshot.read_text())
    checksum = snapshot.pop('sha256')
    capture = json.loads(args.capture.read_text())
    model_sha = sha(args.model)
    if (snapshot['campaign'] != CAMPAIGN or digest(snapshot) != checksum
            or capture['snapshot_sha256'] != checksum or capture['sha256'] != model_sha):
        parser.error('Captura, retrato ou modelo incompatível.')
    validation = snapshot['partitions']['validation']
    expected = [case for lang in LANGUAGES for label in CLASSES
                for case in [c for c in validation if c['language']==lang and c['expected']==label][:10]]
    observations = capture['rows']
    if (len(expected) != 120 or [(r['case_id'],r['version']) for r in observations]
            != [(r['id'],r['version']) for r in expected]):
        parser.error('A captura deve cobrir a amostra ordenada de 120 casos.')
    report = {}
    for lang in LANGUAGES:
        timings, pss = [], []
        fallback = correct = false_accepts = 0
        for case,row in zip(expected,observations,strict=True):
            if case['language'] != lang:
                continue
            elapsed = row['elapsed_s']
            if not isfinite(elapsed) or elapsed < 0:
                parser.error('Latência inválida.')
            timings.append(elapsed)
            pss.append(row['pss_kib'])
            try:
                label = parse_judgment(row.get('raw'))['parecer'] if row['status']=='ok' and elapsed<=10 else None
            except ValueError:
                label = None
            fallback += label is None
            accepted = row['rules_accepted'] is True or label=='equivalente'
            correct += accepted == (case['expected']=='equivalente')
            false_accepts += accepted and case['expected']!='equivalente'
        ordered = sorted(timings)
        report[lang] = dict(cases=len(timings), p95_s=ordered[ceil(.95*len(ordered))-1],
                            peak_pss_kib=max(pss), complementary_unavailable=fallback,
                            binary_correct=correct,false_accepts=false_accepts, non_equivalent=20)
    print(json.dumps(dict(device=capture['device'], apk_sha256=sha(args.apk), model_sha256=model_sha,
                          snapshot_sha256=checksum, languages=report,
                          scope='instrumentation validation sample'),ensure_ascii=False,indent=2))


if __name__ == '__main__':
    main()
