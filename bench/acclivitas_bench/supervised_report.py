"""Reports use the training snapshot, never later revisions of its targets."""
import json
import uuid
from .domain import VERDICTS,digest,model_input,now,dumps
from .metrics import summarize
from .supervised import CLASSES,EVALUATORS,NAMES


def decision_summary(rows,evaluators):
    summaries=summarize(rows,evaluators)
    for evaluator,m in summaries.items():
        cohort=[r for r in rows if r['evaluator']==evaluator and r['expected'] is not None]
        decisions=[r for r in cohort if r['status']=='ok' and r['predicted'] in VERDICTS]
        count=len(cohort);correct=sum(r['predicted']==r['expected'] for r in decisions)
        measured=any(r['status'] not in ('pending','running') for r in cohort)
        m.update(cohort_count=count,coverage=len(decisions)/count if count else None,
                 cohort_accuracy=correct/count if count and measured else None,cohort_correct=correct,
                 abstained=sum(r['status']=='abstained' for r in cohort),
                 unavailable=sum(r['status']=='unavailable' for r in cohort))
        m['technical_failures']=sum(r['status'] not in ('ok','pending','running','cancelled','abstained','unavailable') for r in cohort)
        per_class={}
        for label in CLASSES:
            support=sum(r['expected']==label for r in cohort)
            predicted=sum(r['predicted']==label for r in decisions)
            tp=sum(r['expected']==label and r['predicted']==label for r in decisions)
            per_class[label]=dict(support=support,predicted=predicted,true_positive=tp,
                precision=tp/predicted if predicted else None,recall=tp/support if support else None,
                f1=2*tp/(support+predicted) if support+predicted else None)
        m['per_class']=per_class
        scores=[v['f1'] for v in per_class.values() if v['support']]
        m['macro_f1']=sum(scores)/len(scores) if scores else None
        if not measured:
            m['macro_f1']=None
            for values in per_class.values():
                values.update(precision=None,recall=None,f1=None)
        matrix={label:{key:0 for key in [*VERDICTS,'abstained','unavailable','technical_failure','pending','cancelled']} for label in CLASSES}
        for row in cohort:
            outcome=row['predicted'] if row['status']=='ok' else 'pending' if row['status'] in ('pending','running') else row['status'] if row['status'] in ('abstained','unavailable','cancelled') else 'technical_failure'
            if row['expected'] in matrix and outcome in matrix[row['expected']]:
                matrix[row['expected']][outcome]+=1
        m['decision_matrix']=matrix
    return summaries


def create_report(store,run,c):
    snap=run['manifest']['snapshot'];cases={v['id']:v for v in run['cases']};rows=[]
    evaluators=run['manifest']['evaluators'];names=run['manifest'].get('evaluator_names',NAMES)
    for result in run['results']:
        case=cases[result['case_id']];review=snap['reviews'][case['id']];output=result['output']
        detail={}
        technical=result['evaluator'] not in ('gemma_v3','gemma_v6')
        if technical and result['evaluator']!='rules' and result['raw']:
            detail=json.loads(result['raw'])
        cached=snap['cached'].get(result['evaluator'],{}).get(case['id'],{})
        explanation_review=result['explanation_review'] or cached.get('explanation_review') or {}
        rows.append(dict(case_id=case['id'],version=case['version'],category=case['category'],
            evaluator=result['evaluator'],status=result['status'],elapsed_s=result['elapsed_s'],
            expected=review['verdict'],predicted=output['parecer'] if output else None,
            explanation=output['explicacao_pt'] if output else result['error'],review=review,
            explanation_review=explanation_review if not technical else {},
            input_sha256=digest(model_input(case)),version_mismatch=False,criteria_check=None,
            comparable=bool(result['status']=='ok' and output),details=detail,
            explanation_kind='technical' if technical else 'generated',
            prediction_scope='out_of_fold' if result['evaluator'].startswith('logistic') else 'voting' if result['evaluator'].startswith('vote') else 'rules_first' if result['evaluator']=='rules_first' else 'rules' if result['evaluator']=='rules' else 'cached_inference'))
    by_case={id:{r['evaluator']:r for r in rows if r['case_id']==id} for id in cases}
    required=['rules','gemma_v3','gemma_v6']+[e for e in evaluators if e.startswith('logistic')]
    common=[id for id,values in by_case.items() if all(values[e]['status']=='ok' for e in required)]
    common_rows=[r for r in rows if r['case_id'] in common]
    for row in rows:
        row['common_case']=row['case_id'] in common
        row['transition']='not_comparable'
        if row['common_case']:
            baseline=by_case[row['case_id']]['gemma_v6']
            old=baseline['predicted']==row['expected'];new=row['status']=='ok' and row['predicted']==row['expected']
            row['transition']='improved' if new and not old else 'regressed' if old and not new else 'unchanged'
    summary=decision_summary(rows,evaluators);common_summary=decision_summary(common_rows,evaluators)
    advance={}
    for evaluator in [e for e in evaluators if e not in ('rules','gemma_v3','gemma_v6')]:
        base=common_summary['gemma_v6'];candidate=common_summary[evaluator]
        sufficient=bool(common) and run['status']=='completed'
        checks=dict(fewer_false_rejects=sufficient and candidate['false_rejects']<base['false_rejects'],
                    no_more_false_accepts=sufficient and candidate['false_accepts']<=base['false_accepts'],
                    no_lower_cohort_accuracy=bool(summary[evaluator]['cohort_accuracy'] is not None and summary['gemma_v6']['cohort_accuracy'] is not None and summary[evaluator]['cohort_accuracy']>=summary['gemma_v6']['cohort_accuracy']))
        advance[evaluator]=dict(promising=sufficient and all(checks.values()),checks=checks,
            note='Critério exploratório; não autoriza correção no APK.' if sufficient else 'Sem recorte comum suficiente para decisão.')
    categories=sorted({r['category'] for r in rows})
    report=dict(id=uuid.uuid4().hex,kind='supervised',created=now(),run_id=run['id'],run_status=run['status'],
        manifest=run['manifest'],telemetry=run['telemetry'],rows=rows,summary=summary,common_summary=common_summary,
        common_case_ids=common,advance=advance,evaluator_names=names,excluded=snap['excluded'],
        by_category={cat:decision_summary([r for r in rows if r['category']==cat],evaluators) for cat in categories},
        common_by_category={cat:decision_summary([r for r in common_rows if r['category']==cat],evaluators) for cat in categories},
        review_sha256=digest(snap['reviews']),
        note='Experimento de desenvolvimento com revisões congeladas. Logística avaliada fora do treinamento e por famílias. Abstenção não é erro do aluno. Probabilidades não calibradas; nenhuma aprovação para notas ou minutos.')
    c.execute('INSERT INTO reports VALUES (?,?,?)',(report['id'],report['created'],dumps(report)))
    return report
