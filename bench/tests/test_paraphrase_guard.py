import pytest

from acclivitas_bench.paraphrase_guard import guard, rejection_reason


@pytest.mark.parametrize('lang,reference,answer,objective,expected', [
    ('en', 'She likes coffee.', 'He likes coffee.', 'Preservar pessoa.', 'pessoa'),
    ('en', 'He called her.', 'Her called he.', 'Preservar papéis.', 'pessoa'),
    ('en', 'I can swim.', 'I can not swim.', 'Preservar negação.', 'negacao'),
    ('es', 'Ella compra dos libros.', 'Ella compra tres libros.', 'Preservar quantidade.', 'quantidade'),
    ('fr', 'Je pars demain.', 'Je pars hier.', 'Preservar tempo.', 'tempo'),
    ('it', 'Lei deve partire.', 'Lei può partire.', 'Preservar obrigação.', 'modalidade'),
    ('it', 'Peso 2 kg.', 'Peso 2 g.', 'Preservar unidade.', 'quantidade'),
    ('en', 'She likes coffee.', 'He likes coffee.', 'Informar a bebida.', None),
    ('en', 'I can go.', 'I may go.', 'Preservar possibilidade.', None),
    ('en', 'I went yesterday.', 'Yesterday, I went.', 'Preservar ontem.', None),
])
def test_guard(lang, reference, answer, objective, expected):
    assert guard(dict(language=lang, reference=reference, answer=answer,
                      objective=objective, accepted=[reference])) == expected


def test_omission_is_diagnostic_and_respects_objective():
    row = dict(reference='I bought three books.', answer='I bought books.')
    assert rejection_reason(dict(row, objective='Preservar todos os detalhes.'), None) == 'omissao'
    assert rejection_reason(dict(row, objective='Informar apenas o objeto.'), None) == 'generico'


def test_feedback_cannot_override_the_decision():
    from acclivitas_bench.paraphrase_guard import feedback_text
    fallback = feedback_text('incorreto', 'omissao')
    assert feedback_text('incorreto', 'omissao', {'parecer':'equivalente','explicacao_pt':'Certo'}, elapsed_s=1) == fallback
    assert feedback_text('incorreto', 'omissao', {'parecer':'incorreto','explicacao_pt':'Falta o horário.'}, elapsed_s=11) == fallback


@pytest.mark.parametrize('lang,reference,answer', [
    ('es', 'Marta llamó a Bruno.', 'Bruno llamó a Marta.'),
    ('fr', 'Marta a appelé Bruno.', 'Bruno a appelé Marta.'),
    ('it', 'Marta ha chiamato Bruno.', 'Bruno ha chiamato Marta.'),
])
def test_swapped_names_require_an_explicit_role_objective(lang, reference, answer):
    row = dict(language=lang, reference=reference, answer=answer, accepted=[reference])
    assert guard(dict(row, objective='Preservar quem telefonou e quem recebeu a ligação.')) == 'pessoa'
    assert guard(dict(row, objective='Informar o tipo de contato.')) is None
