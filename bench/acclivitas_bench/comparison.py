"""Paired comparisons of two immutable inference/review snapshots."""
from .domain import now, digest
from .metrics import summarize
import uuid


def compare_reports(before, after):
    maps=[{r['case_id']:r for r in report['rows'] if r['evaluator']=='gemma'} for report in (before,after)]
    common=sorted(set(maps[0]) & set(maps[1]))
    if not common:
        raise ValueError('As rodadas não têm casos Gemma em comum.')
    rows=[];improved=regressed=pending_checks=0
    for id in common:
        a,b=maps[0][id],maps[1][id]
        if a['version']!=b['version'] or a['version_mismatch'] or b['version_mismatch']:
            reason='version_mismatch'
        elif not a.get('input_sha256') or a['input_sha256']!=b.get('input_sha256'):
            reason='input_mismatch'
        elif a.get('review')!=b.get('review'):
            reason='review_mismatch'
        elif a['expected'] is None:
            reason='unreviewed'
        elif a['status']!='ok' or b['status']!='ok':
            reason='technical_failure'
        else:
            reason='paired'
        check=a.get('criteria_check') or b.get('criteria_check')
        if check: pending_checks+=1
        transition='not_comparable'
        if reason=='paired':
            old_correct=a['predicted']==a['expected'];new_correct=b['predicted']==b['expected']
            transition='improved' if new_correct and not old_correct else 'regressed' if old_correct and not new_correct else 'unchanged'
            improved+=transition=='improved';regressed+=transition=='regressed'
        for evaluator,r in zip(('baseline','candidate'),(a,b)):
            rows.append(dict(r,evaluator=evaluator,comparable=reason=='paired',paired_reason=reason,
                             transition=transition,criteria_check=check))
    evaluators=['baseline','candidate']
    clean=[dict(r,comparable=r['comparable'] and not r.get('criteria_check')) for r in rows]
    return dict(id=uuid.uuid4().hex,kind='comparison',created=now(),
        run_id=before['run_id']+' → '+after['run_id'],run_status='comparison',
        source_reports={'baseline':before['id'],'candidate':after['id']},
        manifest={'baseline':before['manifest'],'candidate':after['manifest']},telemetry={},
        evaluator_names={'baseline':'Anterior · '+before['manifest'].get('prompt_version','sem versão'),
                         'candidate':'Candidata · '+after['manifest'].get('prompt_version','sem versão')},
        rows=rows,summary=summarize(rows,evaluators),without_criteria_checks=summarize(clean,evaluators),
        by_category={cat:summarize([r for r in rows if r['category']==cat],evaluators) for cat in sorted({r['category'] for r in rows})},
        comparison=dict(shared_cases=len(common),baseline_only=sorted(set(maps[0])-set(maps[1])),
            baseline_status=before.get('run_status'),candidate_status=after.get('run_status'),
            candidate_only=sorted(set(maps[1])-set(maps[0])),improved=improved,regressed=regressed,criteria_pending=pending_checks,
            paired_cases=sum(r['comparable'] for r in rows)//2),
        review_sha256=digest([r['review'] for r in rows]),
        note='Comparação pareada de desenvolvimento. Mesmo retrato humano; apenas entradas, versões e resultados válidos compatíveis entram na concordância. Pendências de critério aparecem também em um recorte separado.')
