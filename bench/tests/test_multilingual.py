from collections import Counter
import json
from pathlib import Path

from acclivitas_bench.multilingual import CAMPAIGN_ID, PROMPT_V2, training_cases
from acclivitas_bench.store import Store
from acclivitas_bench.training_contract import render_input
from acclivitas_bench.training_store import TrainingStore


def test_campaign_seeds_spanish_and_keeps_review_blind(tmp_path):
    store = Store(tmp_path / 'bench.sqlite3')
    english = TrainingStore(store)
    english.create_campaign()
    bilingual = TrainingStore(store, CAMPAIGN_ID)
    campaign = bilingual.create_campaign()
    assert not campaign['family_conflicts']
    expected = {'train': 192, 'validation': 60, 'test': 180}
    for role, count in expected.items():
        cases = [c for c in bilingual.campaign_cases(role) if c['provenance'].get('language') == 'es']
        assert len(cases) == count
        assert len({c['group'] for c in cases}) == (72 if role == 'train' else count // 3)
        assert all('proposed_verdict' not in c and not c['review'] for c in cases)
    assert all(c['id'] < 'AC-425' for c in english.campaign_cases('train'))


def test_balancing_is_deterministic_and_language_is_in_prompt():
    cases = [dict(id=f'{lang}-{label}-{i}', language=lang, objective='Objetivo', reference='Ref.',
                  accepted=['Ref.'], answer='Resposta', target={'parecer': label})
             for lang in ('en', 'es') for label in ('equivalente', 'parcial', 'diferente')
             for i in range(2 if lang == 'en' else 1)]
    selected = training_cases(cases, 'joint')
    assert selected == training_cases(cases, 'joint')
    assert set(Counter((c['language'], c['target']['parecer']) for c in selected).values()) == {2}
    assert all(c['language'] == 'es' for c in training_cases(cases, 'es'))
    assert '"language":"es"' in render_input(cases[-1], PROMPT_V2)
    assert '"target"' not in render_input(cases[-1], PROMPT_V2)
    assert Path('android/app/src/main/assets/llm/instruction.txt').read_text() == PROMPT_V2['instruction']
