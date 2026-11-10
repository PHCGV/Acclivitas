import json
import pytest
from acclivitas_bench.domain import parse_judgment, user_message
from acclivitas_bench.metrics import summarize


@pytest.mark.parametrize("raw", ['```json\n{}\n```', '{} extra', '[]', '{"parecer":"yes","explicacao_pt":"ok"}',
    '{"parecer":"incerto","explicacao_pt":""}', '{"parecer":"incerto","parecer":"equivalente","explicacao_pt":"ok"}',
    '{"parecer":"incerto","explicacao_pt":"ok","bonus":10}'])
def test_invalid_model_text_is_never_repaired_or_accepted(raw):
    with pytest.raises(ValueError):
        parse_judgment(raw)


def test_prompt_never_includes_human_label_or_proposed_reason():
    c = dict(objective="Sentido", reference="I am fine.", accepted=["I am fine."], answer="I'm fine.",
             proposed_verdict="private label", proposed_reason="private reason", review={"secret": True})
    prompt = user_message(c)
    assert "private" not in prompt and "secret" not in prompt
    assert json.loads(prompt.split('\n')[1])["answer"] == "I'm fine."


def test_metrics_keep_uncertainty_and_failures_separate():
    def row(expected, predicted, status="ok", seconds=1):
        return dict(evaluator="gemma", comparable=expected is not None and status == "ok", expected=expected,
                    predicted=predicted, status=status, elapsed_s=seconds, version_mismatch=False)
    rows = [row("equivalente", "equivalente", seconds=1), row("equivalente", "diferente", seconds=2),
            row("equivalente", "incerto", seconds=3), row("diferente", "equivalente", seconds=4),
            row(None, None, "timeout", 120)]
    m = summarize(rows, ["gemma"])["gemma"]
    assert m["comparable"] == 4 and m["agreement"] == .25
    assert m["false_accepts"] == 1 and m["false_rejects"] == 1
    assert m["uncertain"] == 1 and m["technical_failures"] == 1
    assert m["median_s"] == 2.5 and m["p95_s"] == 4
