"""Grade captured Android runs against frozen human targets, with full denominators."""
import argparse
import json
from pathlib import Path

from acclivitas_bench.domain import digest, dumps, parse_judgment
from acclivitas_bench.training_contract import family_intervals, quality_gate
from acclivitas_bench.training_report import evaluation_rows, summarize
from acclivitas_bench.multilingual import CAMPAIGN_ID
from acclivitas_bench.store import Store
from acclivitas_bench.training_store import TrainingStore


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('test_job', help='Existing isolated test run with the selected artifact')
    parser.add_argument('capture', type=Path, help='JSON with model hash, device and rows from Android')
    parser.add_argument('candidate', type=Path, help='candidate.json from export_android')
    parser.add_argument('--data-dir', type=Path, default=Path('.tooling/llm-bench'))
    parser.add_argument('--register-validation', action='store_true')
    args = parser.parse_args()
    training = TrainingStore(Store(args.data_dir / 'bench.sqlite3'), CAMPAIGN_ID)
    job = training.job(args.test_job)
    candidate = json.loads(args.candidate.read_text())
    capture = json.loads(args.capture.read_text())
    if job['kind'] != 'evaluate' or job['spec']['artifact_id'] != candidate['id']:
        parser.error('A captura precisa corresponder ao teste reservado e ao adaptador fixado.')
    if job['status'] != 'completed':
        parser.error('Conclua primeiro a avaliação isolada do adaptador.')
    if capture['sha256'] != candidate['sha256']:
        parser.error('O SHA-256 da captura difere do pacote exportado.')
    role = job['spec']['role']
    campaign = training.campaign()
    if role == 'test' and campaign.get('android_validation_exports', {}).get(candidate['id'], {}).get('sha256') != candidate['sha256']:
        parser.error('O teste deve usar o mesmo pacote validado antes da abertura.')
    snapshot = training.snapshot(job['spec']['snapshot_id'], allow_test=role == 'test')
    if capture.get('snapshot_sha256') != snapshot['sha256']:
        parser.error('A captura pertence a outro retrato.')
    results = {}
    for row in capture['rows']:
        if row['case_id'] in results:
            parser.error('A captura contém casos duplicados.')
        results[row['case_id']] = row
    reports = {}
    for lang in candidate['languages']:
        cases = [case for case in snapshot['cases'][role] if case['language'] == lang]
        isolated, combined, grades = [], [], {}
        for case in cases:
            row = results.get(case['id'], {})
            if row and row['version'] != case['version']:
                parser.error('Versão de caso incompatível com o retrato.')
            output = None
            status = row.get('status', 'unavailable')
            elapsed = row.get('elapsed_s')
            if status == 'ok' and elapsed is not None and elapsed <= 10:
                try:
                    output = parse_judgment(row.get('raw'))
                except ValueError:
                    status = 'invalid_output'
            elif status == 'ok':
                status = 'timeout'
            identifier = case['id']
            isolated.append(dict(case_id=identifier, evaluator='exported', status=status,
                                 output=output, elapsed_s=elapsed))
            if output and row.get('explanation_grade') in ('adequada', 'inadequada') and row.get('reviewer'):
                grades[identifier] = row['explanation_grade']
            accepted = row.get('rules_accepted') is True or (output or {}).get('parecer') == 'equivalente'
            if row:
                combined.append(dict(case_id=identifier, evaluator='android', status='ok', elapsed_s=elapsed,
                                     output={'parecer': 'equivalente' if accepted else 'diferente'}))
        predictions = evaluation_rows(cases, isolated, 'exported', 'completed')
        final = evaluation_rows(cases, combined, 'android', 'completed')
        for row in final:
            if row['expected'] == 'parcial':
                row['expected'] = 'diferente'
        durations = sorted(r['elapsed_s'] for r in predictions if r['elapsed_s'] is not None)
        final_summary = summarize(final)
        binary_passed = (final_summary['cohort_accuracy'] is not None and final_summary['cohort_accuracy'] >= .8
                         and (final_summary['false_accepts'] or 0) <= .05 * sum(r['expected'] != 'equivalente' for r in final))
        reports[lang] = dict(android_classification_passed=binary_passed,
                             p95_s=durations[(95 * len(durations) + 99) // 100 - 1] if durations else None,
                             captured=len(durations),gate=quality_gate(predictions, grades, role),
                             isolated=summarize(predictions), android=summarize(final),
                             intervals=family_intervals(predictions), rows=predictions,
                             android_rows=final)
    report = dict(role=role, model=candidate, snapshot_sha256=snapshot['sha256'], device=capture.get('device'),
                  by_language=reports)
    if args.register_validation:
        if role != 'validation' or not all(v['gate']['approved'] and v['android_classification_passed']
                                           and v['captured'] >= 30 and v['p95_s'] <= 10 for v in reports.values()):
            parser.error('Somente capturas completas que passam os critérios da validação podem ser registradas.')
        with training.store.db() as connection:
            connection.execute('BEGIN IMMEDIATE')
            current = training._campaign(connection)
            if current['test_opened'] or candidate['id'] not in current.get('selected_artifacts', []) or snapshot['id'] != current.get('selected_snapshot'):
                parser.error('A seleção mudou ou o teste já foi aberto.')
            current.setdefault('android_validation_exports', {})[candidate['id']] = {
                'sha256': candidate['sha256'], 'report_sha256': digest(report),
            }
            training._update_campaign(connection, current)
    print(json.dumps(report, ensure_ascii=False, indent=2))

if __name__ == '__main__':
    main()
