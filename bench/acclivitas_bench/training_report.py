"""Immutable evaluation reports with full-cohort denominators and family intervals."""
import uuid
from .domain import now,digest,dumps
from .supervised_report import decision_summary
from .training_contract import quality_gate,family_intervals

EVALUATORS={'base':'Gemma oficial · teacher-sft-v1','finetuned':'Gemma QLoRA · isolado','rules':'StudyRules · correspondência binária','rules_first':'StudyRules → Gemma QLoRA · composição secundária'}


def evaluation_rows(cases,results,evaluator,status,grades=None):
    indexed={r['case_id']:r for r in results if r['evaluator']==evaluator};grades=grades or {};rows=[]
    for case in cases:
        r=indexed.get(case['id'],{});output=r.get('output') or {}
        state=r.get('status','pending' if status=='running' else status if status in ('cancelled','interrupted','timeout','memory_error') else 'unavailable')
        rows.append(dict(case_id=case['id'],version=case['version'],family_id=case['family_id'],category=case['category'],language=case.get('language','en'),evaluator=evaluator,
            expected=case['target']['parecer'],predicted=output.get('parecer'),status=state,comparable=state=='ok',version_mismatch=False,
            elapsed_s=r.get('elapsed_s'),explanation=output.get('explicacao_pt',r.get('error','')),
            explanation_review=grades.get((case['id'],evaluator),{}),explanation_kind='generated' if evaluator in ('base','finetuned') else 'technical',
            prediction_scope='held_out_families',details=r.get('details',{})))
    return rows


def summarize(rows):
    return decision_summary(rows,[rows[0]['evaluator']])[rows[0]['evaluator']] if rows else {}


def build_report(training,id,intervals=True):
    job=training.job(id)
    if job['kind']!='evaluate':raise ValueError('Relatórios comparativos exigem uma avaliação de validação ou teste.')
    snapshot=training.snapshot(job['spec']['snapshot_id'],allow_test=True)
    artifact=training.artifact(job['spec']['artifact_id'])
    cases=snapshot['cases'][job['spec']['role']]
    if artifact.get('candidate') in ('en','es'):
        cases=[c for c in cases if c.get('language')==artifact['candidate']]
    results=training.results(id,'evaluation');grades=training.grades(id)
    rows=[r for e in EVALUATORS for r in evaluation_rows(cases,results,e,job['status'],grades)]
    summaries=decision_summary(rows,EVALUATORS)
    primary=[r for r in rows if r['evaluator']=='finetuned']
    gate=quality_gate(primary,{case:grade['verdict'] for (case,e),grade in grades.items() if e=='finetuned'},job['spec']['role'])
    by_language={}
    if training.multilingual:
        for lang in sorted({r['language'] for r in rows}):
            subset=[r for r in rows if r['language']==lang]
            by_language[lang]=dict(summary=decision_summary(subset,EVALUATORS),
                gate=quality_gate([r for r in subset if r['evaluator']=='finetuned'],
                    {case:grade['verdict'] for (case,e),grade in grades.items() if e=='finetuned'},job['spec']['role']),
                intervals={e:family_intervals([r for r in subset if r['evaluator']==e]) for e in EVALUATORS} if intervals else {})
        gate.update(approved=all(v['gate']['approved'] for v in by_language.values()),
                    classification_passed=all(v['gate']['classification_passed'] for v in by_language.values()),
                    accuracy=min((v['gate']['accuracy'] for v in by_language.values()),key=lambda v:-1 if v is None else v))
    if job['status']!='completed':gate.update(approved=False,classification_passed=False,complete=False)
    common={c['id'] for c in cases if all(any(r['case_id']==c['id'] and r['evaluator']==e and r['status']=='ok' for r in rows) for e in EVALUATORS)}
    for row in rows:
        baseline=next(r for r in rows if r['case_id']==row['case_id'] and r['evaluator']=='base')
        before=baseline['status']=='ok' and baseline['predicted']==baseline['expected']
        after=row['status']=='ok' and row['predicted']==row['expected']
        row['transition']='improved' if after and not before else 'regressed' if before and not after else 'unchanged'
    artifact=training.artifact(job['spec']['artifact_id'])
    base=artifact.get('base',{});files=base.get('files',{});model=dict(base,sha256=files.get('model.safetensors',{}).get('sha256') or digest(files))
    trained=training.job(artifact['training_job_id']) if artifact.get('training_job_id') else None
    manifest=dict(kind='training',evaluators=list(EVALUATORS),evaluator_types={e:'llm' if e in ('base','finetuned') else 'technical' for e in EVALUATORS},
        config=job['config'],prompt=job['prompt'],prompt_sha256=job['prompt']['sha256'],input_sha256=snapshot['sha256'],
        artifact=artifact,model=model,baseline=job['telemetry'].get('baseline',{}),training_run=trained,snapshot_id=snapshot['id'],role=job['spec']['role'],policy=snapshot['policy'])
    return dict(id=uuid.uuid4().hex,kind='training',created=now(),run_id=id,run_status=job['status'],manifest=manifest,
        telemetry=job['telemetry'],rows=rows,summary=summaries,by_language=by_language,evaluator_names=EVALUATORS,gate=gate,
        intervals={e:family_intervals([r for r in rows if r['evaluator']==e]) for e in EVALUATORS} if intervals else {},
        common_summary=decision_summary([r for r in rows if r['case_id'] in common],EVALUATORS),common_case_ids=sorted(common),
        by_category={cat:decision_summary([r for r in rows if r['category']==cat],EVALUATORS) for cat in sorted({c['category'] for c in cases})},
        review_sha256=digest(dict(reviews=[c['review'] for c in cases],explanation_grades=[dict(case_id=c,evaluator=e,**v) for (c,e),v in sorted(grades.items())])),
        note='A meta de 80% pertence ao Gemma ajustado isolado em famílias reservadas. Falhas e ausências permanecem no denominador. A validação orienta a seleção; apenas o teste reservado mede o avanço. StudyRules rejeita por ausência de correspondência, sem comprovar diferença semântica.')


def save_report(training,id):
    report=build_report(training,id)
    with training.store.db() as c:c.execute('INSERT INTO reports VALUES (?,?,?)',(report['id'],report['created'],dumps(report)))
    return report
