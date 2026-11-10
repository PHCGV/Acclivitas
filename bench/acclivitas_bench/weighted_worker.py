"""Prespecified weighted alternatives evaluated on untouched external families."""
import hashlib
import time
from pathlib import Path
from .domain import dumps,digest
from .supervised import vote
from .weighted import hard_weights,rules_first
from .supervised_worker import evaluate_fold
from .worker import emit


def evaluate_alternatives(job,cases,rule_results,artifacts):
    snap=job['snapshot'];config=job['config']['weighting'];folder=Path(job['artifact_dir'])
    train_total=0.;predict_total=0.;hard_predictions={};hard_details={};audits=[]
    for fold in snap['folds']:
        inner_predictions={};inner_artifacts=[]
        for inner in fold['inner_folds']:
            before=len(artifacts)
            predictions,_,fit_s,predict_s=evaluate_fold(job,cases,inner,'logistic_hard',artifacts,
                artifact_name=f'inner-{fold["fold_id"]}-{inner["fold_id"]}',emit_results=False)
            inner_predictions.update(predictions);train_total+=fit_s;predict_total+=predict_s
            inner_artifacts.extend(artifacts[before:])
        train=[cases[id] for id in fold['train_ids']]
        weights=hard_weights(train,snap['labels'],inner_predictions,config['hard_multiplier'])
        audit=dict(outer_fold_id=fold['fold_id'],inner_folds=fold['inner_folds'],
                   inner_predictions=inner_predictions,inner_artifacts=inner_artifacts,
                   sample_weights=dict(zip(fold['train_ids'],weights)),policy=config['hard_policy'],
                   labels_sha256=digest({id:snap['labels'][id] for id in fold['train_ids']}))
        path=folder/f'weights-fold-{fold["fold_id"]}.json';path.write_text(dumps(audit))
        ref=dict(filename=path.name,sha256=hashlib.sha256(path.read_bytes()).hexdigest(),
                 increased_count=sum(v>1 for v in weights),training_count=len(weights))
        audits.append(dict(audit,artifact=ref))
        predictions,details,fit_s,predict_s=evaluate_fold(job,cases,fold,'logistic_hard',artifacts,weights=weights,audit=ref)
        hard_predictions.update(predictions);hard_details.update(details);train_total+=fit_s;predict_total+=predict_s
        equivalent_weights=[config['equivalent_multiplier'] if snap['labels'][id]=='equivalente' else 1. for id in fold['train_ids']]
        _,_,fit_s,predict_s=evaluate_fold(job,cases,fold,'logistic_equivalent',artifacts,weights=equivalent_weights)
        train_total+=fit_s;predict_total+=predict_s
        emit('telemetry',values=dict(weighted_training_s=train_total,weighted_prediction_s=predict_total,artifacts=artifacts,weight_audits=audits))
    if set(hard_predictions)!=set(cases):raise RuntimeError('Cobertura externa incompleta na alternativa ponderada.')
    for id,c in cases.items():
        rule=rule_results[id];gemma=snap['cached']['gemma_v6'][id];start=time.perf_counter()
        result=rules_first(rule,gemma)
        details=dict(policy=config['variants_policy'],source=result.pop('source'),explanation_kind='technical',
                     gemma_source_id=(snap['sources']['gemma_v6'] or {}).get('run_id'),
                     source_statuses=dict(rules=rule['status'],gemma_v6=gemma['status']))
        emit('result',case_id=id,version=c['version'],evaluator='rules_first',elapsed_s=time.perf_counter()-start,raw=dumps(details),**result)
        start=time.perf_counter()
        ballots=dict(rules=rule['output']['parecer'] if rule['status']=='ok' and rule['output'] else None,
                     logistic_hard=hard_predictions[id],gemma_v6=gemma['output']['parecer'] if gemma['status']=='ok' and gemma['output'] else None)
        decision=vote(ballots)
        detail=dict(decision,explanation_kind='technical',vote_policy='two-of-three-v1',
                    logistic_fold_id=hard_details[id]['fold_id'],logistic_artifact_sha256=hard_details[id]['artifact']['sha256'],
                    source_statuses=dict(rules=rule['status'],logistic_hard='ok',gemma_v6=gemma['status']))
        emit('result',case_id=id,version=c['version'],evaluator='vote_hard',status=decision['status'],elapsed_s=time.perf_counter()-start,
             output=dict(parecer=decision['verdict'],explicacao_pt='Maioria de dois votos entre regras, logística com pesos e Gemma v6; justificativa técnica.') if decision['verdict'] else None,
             raw=dumps(detail),error='' if decision['verdict'] else 'Sem dois votos concordantes; abstenção, não erro do aluno.')
    return train_total,predict_total
