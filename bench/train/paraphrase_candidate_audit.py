"""Audit the contrast generator before candidates are considered for review."""
import argparse
from collections import Counter
import json

from acclivitas_bench.domain import digest
from acclivitas_bench.four_languages import FourLanguages, QUOTAS
from acclivitas_bench.store import Store
from paraphrase_recovery import variant


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('database')
    args = parser.parse_args()
    campaign = FourLanguages(Store(args.database))
    candidates = [r for role in QUOTAS for r in campaign.campaign_cases(role)
                  if 1000 <= int(r['id'].removeprefix('AC-')) < 3520]
    counts = Counter()
    hashes = set()
    for row in candidates:
        provenance = row['provenance']
        signature = digest([provenance['language'], row['objective'], row['reference'], row['answer']])
        if signature in hashes:
            raise ValueError('Contraste duplicado.')
        hashes.add(signature)
        counts[(provenance['language'], provenance['training_role'], ('direct' if row['answer'] in row['accepted'] else 'variant'))] += 1
    print(json.dumps(dict(audited=len(candidates), duplicates=0,
                          exact_match_candidates=sum(r['answer'] in r['accepted'] for r in candidates),
                          contextual_variant_candidates=sum(bool(variant(dict(r, language=r['provenance']['language'])))
                                                            for r in candidates),
                          categories=sorted({r['category'] for r in candidates}),
                          distribution={'/'.join(key):count for key,count in sorted(counts.items())}),
                     ensure_ascii=False, indent=2))


if __name__ == '__main__':
    main()
