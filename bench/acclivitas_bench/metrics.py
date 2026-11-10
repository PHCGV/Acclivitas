import math
import statistics
from .domain import VERDICTS


def summarize(rows, evaluators):
    summaries = {}
    for evaluator in evaluators:
        selected = [r for r in rows if r["evaluator"] == evaluator]
        comparable = [r for r in selected if r["comparable"]]
        count = len(comparable)
        ok = [r for r in selected if r["status"] == "ok"]
        durations = sorted(r["elapsed_s"] for r in ok if r["elapsed_s"] is not None)
        agree = sum(r["expected"] == r["predicted"] for r in comparable)
        summaries[evaluator] = dict(total=len(selected), ok=len(ok), comparable=count,
            unreviewed=sum(r["expected"] is None for r in selected),
            version_mismatch=sum(r["version_mismatch"] for r in selected),
            technical_failures=sum(r["status"] not in ("ok", "pending", "running", "cancelled") for r in selected),
            cancelled=sum(r["status"] == "cancelled" for r in selected),
            pending=sum(r["status"] in ("pending", "running") for r in selected),
            agreement=agree/count if count else None, agree_count=agree,
            false_accepts=sum(r["predicted"] == "equivalente" and r["expected"] != "equivalente" for r in comparable) if count else None,
            false_rejects=sum(r["expected"] == "equivalente" and r["predicted"] in ("parcial", "diferente") for r in comparable) if count else None,
            uncertain=sum(r["predicted"] == "incerto" for r in comparable) if count else None,
            valid_expected=sum(r["expected"] == "equivalente" for r in comparable),
            non_equivalent_expected=sum(r["expected"] != "equivalente" for r in comparable),
            median_s=statistics.median(durations) if durations else None,
            p95_s=durations[max(0, math.ceil(.95*len(durations))-1)] if durations else None,
            explanations_reviewed=sum(r.get("explanation_review", {}).get("verdict") in ("adequada", "inadequada") for r in comparable),
            explanations_pending=sum(r.get("explanation_review", {}).get("verdict") not in ("adequada", "inadequada") for r in comparable),
            explanations_adequate=sum(r.get("explanation_review", {}).get("verdict") == "adequada" for r in comparable),
            explanations_inadequate=sum(r.get("explanation_review", {}).get("verdict") == "inadequada" for r in comparable))
        summaries[evaluator]["confusion"] = {
            expected: {predicted: sum(r["expected"] == expected and r["predicted"] == predicted for r in comparable)
                       for predicted in VERDICTS} for expected in VERDICTS}
    return summaries
