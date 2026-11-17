import csv
import html
import io
from .domain import dumps


def report_csv(report):
    out = io.StringIO()
    w = csv.writer(out)
    headers = ["case_id", "version", "category", "language", "evaluator", "status", "expected", "predicted", "comparable", "version_mismatch", "elapsed_s", "explanation", "paired_reason", "transition", "criteria_check", "prediction_scope", "details"]
    metadata = ["report_id", "created", "run_id", "review_sha256", "model_sha256", "prompt_sha256", "baseline_sha256", "input_sha256", "config_json", "evaluator_total", "comparable_count", "valid_expected", "non_equivalent_expected", "technical_failures", "cohort_count", "coverage", "cohort_accuracy", "abstained", "unavailable", "macro_f1", "per_class_json", "common_metrics_json", "category_metrics_json", "common_category_metrics_json", "decision_matrix_json", "gate_json", "family_intervals_json", "evaluator_type", "artifact_json"]
    w.writerow(metadata+headers)
    def safe(v):
        if isinstance(v, str) and v.lstrip().startswith(("=", "+", "-", "@", "\t", "\r")):
            return "'"+v
        return v
    for row in report["rows"]:
        manifest = report["manifest"][row["evaluator"]] if report.get("kind")=="comparison" else report["manifest"]
        if report.get("kind")=="supervised" and row["evaluator"] in ("gemma_v3", "gemma_v6"):
            source=manifest["snapshot"]["sources"][row["evaluator"]]
            if source: manifest=source["manifest"]
        language_metrics = report.get("by_language", {}).get(row.get("language"), {})
        summary = language_metrics.get("summary", report["summary"])[row["evaluator"]]
        values = [report["id"], report["created"], report["run_id"], report["review_sha256"],
            manifest.get("model", {}).get("sha256"), manifest.get("prompt_sha256"),
            manifest.get("baseline", {}).get("source_sha256"), manifest.get("input_sha256"), dumps(manifest.get("config", {})),
            summary["total"], summary["comparable"], summary["valid_expected"], summary["non_equivalent_expected"], summary["technical_failures"],
            *[summary.get(k) for k in ["cohort_count","coverage","cohort_accuracy","abstained","unavailable","macro_f1"]],
            dumps(summary.get("per_class")),dumps(report.get("common_summary",{}).get(row["evaluator"])),
            dumps(report.get("by_category",{}).get(row["category"],{}).get(row["evaluator"])),
            dumps(report.get("common_by_category",{}).get(row["category"],{}).get(row["evaluator"])),
            dumps(summary.get("decision_matrix")),dumps(language_metrics.get("gate",report.get("gate"))),dumps(language_metrics.get("intervals",report.get("intervals",{})).get(row["evaluator"])),manifest.get("evaluator_types",{}).get(row["evaluator"]),dumps(manifest.get("artifact"))]
        w.writerow(values+[safe(dumps(row[h]) if isinstance(row.get(h), dict) else row.get(h)) for h in headers])
    return "\ufeff"+out.getvalue()


def report_html(report):
    esc = lambda x: html.escape(str(x if x is not None else "Não disponível"))
    rows = "".join("<tr>"+"".join("<td>"+esc(r.get(k))+"</td>" for k in ("case_id", "version", "category", "language", "evaluator", "status", "expected", "predicted", "comparable", "explanation", "prediction_scope", "details"))+"</tr>" for r in report["rows"])
    return """<!doctype html><html lang="pt-BR"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Acclivitas · relatório</title>
    <style>body{font:16px/1.5 system-ui;margin:32px;color:#182b3a}h1{color:#195f99}table{border-collapse:collapse;width:100%}td,th{border-bottom:1px solid #c5d1dc;padding:10px;text-align:left;vertical-align:top}pre{white-space:pre-wrap;overflow-wrap:anywhere;background:#f0f7fc;padding:16px}small{color:#526778}</style>
    <h1>Acclivitas · avaliação local</h1><p>"""+esc(report["note"])+"</p><small>Relatório "+esc(report["id"])+" · "+esc(report["created"])+"</small><h2>Resumo e denominadores</h2><pre>"+esc(dumps(report["summary"]))+"</pre><h2>Comparação e pendências de critério</h2><pre>"+esc(dumps(dict(by_language=report.get("by_language"),gate=report.get("gate"),family_intervals=report.get("intervals"),comparison=report.get("comparison"),without_criteria_checks=report.get("without_criteria_checks"),common_summary=report.get("common_summary"),advance=report.get("advance"),by_category=report.get("by_category"),common_by_category=report.get("common_by_category"))))+"</pre><h2>Resultados</h2><table><thead><tr>"+"".join("<th>"+v+"</th>" for v in ("Caso", "Versão", "Categoria", "Idioma", "Avaliador", "Estado", "Humano", "Obtido", "Comparável", "Explicação", "Escopo da previsão", "Modelo / votos"))+"</tr></thead><tbody>"+rows+"</tbody></table><h2>Artefatos e versões</h2><pre>"+esc(dumps(report["manifest"]))+"</pre><h2>Revisões</h2><pre>"+esc(report["review_sha256"])+"</pre><h2>Telemetria do computador</h2><pre>"+esc(dumps(report["telemetry"]))+"</pre></html>"
