"""Versioned Spanish/English experiment, sharing the existing training pipeline."""
from collections import defaultdict
from random import Random

from .domain import digest, model_input
from .training_contract import CONFIG, PROMPT

CAMPAIGN_ID = 'gemma-qlora-en-es-v2'
LANGUAGES = ('en', 'es')
CANDIDATES = ('joint', 'en', 'es')
OFFICIAL_CORRECTION_STRATEGY = 'gemma-random-forest-v1'
CONFIG_V2 = dict(CONFIG, version=CAMPAIGN_ID, candidates={name: CONFIG['candidates']['A'] for name in CANDIDATES})
INSTRUCTION = PROMPT.replace('exercício de inglês', 'exercício no idioma informado')
PROMPT_V2 = dict(version='teacher-multilingual-v2', instruction=INSTRUCTION, sha256=digest(INSTRUCTION))


def language(case):
    return case.get('language', case.get('provenance', {}).get('language', 'en'))


def input_v2(case):
    payload = dict(model_input(case), language=language(case))
    for field in ('locale', 'register'):
        value = case.get(field) or case.get('provenance', {}).get(field)
        if value:
            payload[field] = value
    return payload


def training_cases(cases, candidate):
    if candidate in LANGUAGES:
        return [case for case in cases if language(case) == candidate]
    buckets = defaultdict(list)
    for case in cases:
        buckets[language(case), case['target']['parecer']].append(case)
    languages = {language(case) for case in cases}
    if not languages or len(buckets) != 3 * len(languages):
        raise ValueError('O ajuste conjunto exige três classes em cada idioma.')
    rng = Random(42)
    size = max(map(len, buckets.values()))
    balanced = []
    for key in sorted(buckets):
        bucket = buckets[key]
        rng.shuffle(bucket)
        balanced.extend(bucket[i % len(bucket)] for i in range(size))
    rng.shuffle(balanced)
    return balanced
