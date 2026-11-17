import pytest

from acclivitas_bench.four_languages import FourLanguages
from acclivitas_bench.multilingual import CAMPAIGN_ID
from acclivitas_bench.multilingual import training_cases
from acclivitas_bench.four_languages import CLASSES, LANGUAGES
from acclivitas_bench.store import Store
from acclivitas_bench.training_store import TrainingStore
from test_training_store import candidate


def test_new_campaign_rejects_cross_language_family_and_hides_proposals(tmp_path):
    store = Store(tmp_path/'bench.sqlite3')
    TrainingStore(store).create_campaign(records=[])
    TrainingStore(store, CAMPAIGN_ID).create_campaign(records=[])
    campaign = FourLanguages(store)
    campaign.create_campaign()
    first = candidate('AC-1000', 'train')
    first['provenance']['language'] = 'fr'
    campaign.add_batch('train', [first])
    other = candidate('AC-1001', 'calibration')
    other['provenance'].update(language='it', source_base_id=first['provenance']['source_base_id'])
    with pytest.raises(ValueError, match='cruza'):
        campaign.add_batch('calibration', [other])
    assert campaign.campaign_cases('calibration') == []
    assert 'proposed_verdict' not in campaign.campaign_cases('train')[0]
    with pytest.raises(ValueError, match='pareceres elegíveis'):
        campaign.development()


def test_joint_qlora_balances_all_four_languages():
    rows = [dict(id=f'{lang}-{label}', language=lang, target={'parecer':label})
            for lang in LANGUAGES for label in CLASSES]
    selected = training_cases(rows, 'joint')
    assert {row['id'] for row in selected} == {row['id'] for row in rows}
    assert len(selected) == 12
    with pytest.raises(ValueError, match='três classes'):
        training_cases(rows[:-1], 'joint')
