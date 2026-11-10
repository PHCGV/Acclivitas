"""CPU-only training and out-of-fold evaluation in the existing isolated worker."""
import hashlib
import json
import os
import sys
import time
import warnings
from pathlib import Path
import joblib
from sklearn.exceptions import ConvergenceWarning
from threadpoolctl import threadpool_limits
from .domain import dumps,digest
from .supervised import vote,CLASSES
from .supervised_features import build_pipeline
from .worker import emit,rules


def evaluate_fold(job, cases, fold, evaluator, artifacts, weights=None, audit=None, artifact_name=None, emit_results=True):
    folder=Path(job['artifact_dir'])
    emit('phase',phase='training',evaluator=evaluator,fold_id=fold['fold_id'])
    train=[cases[id] for id in fold['train_ids']];test=[cases[id] for id in fold['test_ids']]
    pipeline=build_pipeline(job['config']);start=time.perf_counter()
    labels=[job['snapshot']['labels'][id] for id in fold['train_ids']]
    if weights is not None:
        from .weighted import balanced_weights
        # Freeze class balance first; sklearn otherwise compensates class-wide sample multipliers.
        pipeline.set_params(model__class_weight=balanced_weights(labels))
    with warnings.catch_warnings(),threadpool_limits(limits=4):
        warnings.simplefilter('error',ConvergenceWarning)
        params={'model__sample_weight':weights} if weights is not None else {}
        pipeline.fit(train,labels,**params)
    train_s=time.perf_counter()-start
    name=(artifact_name or ('fold-'+str(fold['fold_id']) if evaluator=='logistic' else evaluator+'-fold-'+str(fold['fold_id'])))+'.joblib'
    path=folder/name;temporary=path.with_suffix('.part')
    try:
        joblib.dump(pipeline,temporary,compress=3);os.replace(temporary,path)
    finally:
        temporary.unlink(missing_ok=True)
    artifact=dict(fold_id=fold['fold_id'],evaluator=evaluator,filename=name,sha256=hashlib.sha256(path.read_bytes()).hexdigest(),
                  train_ids=fold['train_ids'],test_ids=fold['test_ids'],train_s=train_s,
                  train_sha256=digest([dict(c,verdict=job['snapshot']['labels'][c['id']]) for c in train]),
                  classes=[str(v) for v in pipeline.classes_],config_sha256=digest(job['config']),
                  evaluation_scope='outer_oof' if emit_results else 'inner_oof')
    if audit:artifact['weight_audit']=audit
    if weights is not None:
        artifact['sample_weights_sha256']=digest(dict(zip(fold['train_ids'],weights)))
        artifact['class_weights']=pipeline.named_steps['model'].class_weight
    artifacts.append(artifact)
    predictions={};details={};prediction_s=0.
    for c in test:
        if emit_results:emit('phase',phase='predicting',evaluator=evaluator,case_id=c['id'],version=c['version'])
        start=time.perf_counter()
        with threadpool_limits(limits=4):probabilities=pipeline.predict_proba([c])[0]
        elapsed=time.perf_counter()-start;prediction_s+=elapsed
        predicted=str(pipeline.classes_[int(probabilities.argmax())]);predictions[c['id']]=predicted
        detail=dict(prediction_scope='out_of_fold',fold_id=fold['fold_id'],family_id=job['snapshot']['families'][c['id']],
                    artifact=artifact,probabilities={str(label):float(p) for label,p in zip(pipeline.classes_,probabilities)},
                    probabilities_calibrated=False,explanation_kind='technical')
        details[c['id']]=detail
        if emit_results:
            emit('result',case_id=c['id'],version=c['version'],evaluator=evaluator,status='ok',elapsed_s=elapsed,
                 output=dict(parecer=predicted,explicacao_pt='Classificação estatística fora do treinamento; não é uma explicação pedagógica.'),raw=dumps(detail),error='')
    return predictions,details,train_s,prediction_s


def evaluate(job):
    cases={c['id']:c for c in job['cases']};snap=job['snapshot']
    folder=Path(job['artifact_dir']);folder.mkdir(parents=True,exist_ok=True)
    rule_results=rules(job['cases'],job['baseline_command'])
    for evaluator in ['gemma_v3','gemma_v6']:
        emit('phase',phase='cached_predictions',evaluator=evaluator)
        for id,c in cases.items():
            emit('result',case_id=id,version=c['version'],evaluator=evaluator,**snap['cached'][evaluator][id])
    predictions={};prediction_details={};artifacts=[];train_total=0.;prediction_total=0.
    for fold in snap['folds']:
        predicted,detail,train_s,predict_s=evaluate_fold(job,cases,fold,'logistic',artifacts)
        predictions.update(predicted);prediction_details.update(detail);train_total+=train_s;prediction_total+=predict_s
        emit('telemetry',values=dict(training_s=train_total,prediction_s=prediction_total,artifacts=artifacts))
    if set(predictions)!=set(cases):
        raise RuntimeError('As previsões fora do treinamento não cobrem todos os casos.')
    for id,c in cases.items():
        emit('phase',phase='voting',evaluator='vote',case_id=id,version=c['version'])
        start=time.perf_counter();r=rule_results[id];g=snap['cached']['gemma_v6'][id]
        ballots=dict(rules=r['output']['parecer'] if r['status']=='ok' and r['output'] else None,
                     logistic=predictions[id],gemma_v6=g['output']['parecer'] if g['status']=='ok' and g['output'] else None)
        decision=vote(ballots)
        detail=dict(decision,vote_policy='two-of-three-v1',explanation_kind='technical',
                    logistic_fold_id=prediction_details[id]['fold_id'],logistic_artifact_sha256=prediction_details[id]['artifact']['sha256'],
                    gemma_source_id=(snap['sources']['gemma_v6'] or {}).get('run_id'),
                    source_statuses=dict(rules=r['status'],logistic='ok',gemma_v6=g['status']))
        emit('result',case_id=id,version=c['version'],evaluator='vote',status=decision['status'],elapsed_s=time.perf_counter()-start,
             output=dict(parecer=decision['verdict'],explicacao_pt='Maioria de pelo menos dois votos; consulte os votos. Não é uma explicação pedagógica validada.') if decision['verdict'] else None,
             raw=dumps(detail),error='Sem dois votos concordantes; abstenção, não erro do aluno.' if not decision['verdict'] else '')
    if 'weighting' in job['config']:
        from .weighted_worker import evaluate_alternatives
        extra_train,extra_predict=evaluate_alternatives(job,cases,rule_results,artifacts)
        train_total+=extra_train;prediction_total+=extra_predict
        emit('telemetry',values=dict(training_s=train_total,prediction_s=prediction_total,artifacts=artifacts))
    (folder/'index.json').write_text(dumps(dict(artifacts=artifacts,training_s=train_total,prediction_s=prediction_total)))
    emit('done')


def main():
    job=json.loads(sys.stdin.readline())
    try:
        evaluate(job)
    except MemoryError as error:
        emit('fatal',status='memory_error',error=str(error));sys.exit(1)
    except Exception as error:
        emit('fatal',status='training_error',error=str(error));sys.exit(1)


if __name__=='__main__':
    main()
