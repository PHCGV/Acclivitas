import sys
from pathlib import Path

import pytest

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / 'train'))
from boosting_pawsx import split_without_overlap


def test_filter_excludes_shared_pair_ids_and_reversed_normalized_sentences():
    test = [dict(id='test-4', source_id=4, reference='Él llegó.', answer='Llegó ayer.')]
    train = [
        dict(id='train-4', source_id=4, reference='Otra frase.', answer='Una respuesta.'),
        dict(id='train-8', source_id=8, reference='Llegó ayer!', answer='Otro sentido.'),
        dict(id='train-9', source_id=9, reference='Una puerta.', answer='Una ventana.'),
    ]
    assert [r['id'] for r in split_without_overlap(train, test)] == ['train-9']


def test_filter_rejects_duplicate_row_ids():
    row = dict(id='train-1', source_id=1, reference='Uno.', answer='Dos.')
    with pytest.raises(AssertionError):
        split_without_overlap([row, row], [dict(id='test-9', source_id=9, reference='Tres.', answer='Cuatro.')])
