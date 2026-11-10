"""Frozen supervised experiments: families, folds, source predictions and voting."""
import re
import unicodedata
import hashlib
import importlib.metadata
import platform
import sys
from copy import deepcopy
from pathlib import Path
from collections import Counter
from .domain import digest, model_input, now
from .criteria import check_for

CLASSES = ('diferente', 'equivalente', 'parcial')
EVALUATORS = ('rules', 'gemma_v3', 'gemma_v6', 'logistic', 'vote')
NAMES = {'rules':'Regras atuais', 'gemma_v3':'Gemma · teacher-v3', 'gemma_v6':'Gemma · teacher-v6',
         'logistic':'Regressão logística · fora do treinamento', 'vote':'Votação experimental'}


def normalized(value):
    return ' '.join(re.findall(r'\w+', unicodedata.normalize('NFKC', value).casefold()))


def family_groups(cases):
    parent={c['id']:c['id'] for c in cases};seen={}
    def find(id):
        while parent[id]!=id:
            parent[id]=parent[parent[id]];id=parent[id]
        return id
    for case in sorted(cases,key=lambda c:c['id']):
        keys=[('group',case['group'])]+[('text',normalized(v)) for v in [case['reference'],case['answer'],*case['accepted']]]
        for key in keys:
            if not key[1]:continue
            if key in seen:
                a,b=find(case['id']),find(seen[key]);parent[max(a,b)]=min(a,b)
            seen[key]=case['id']
    return {id:find(id) for id in sorted(parent)}


def make_folds(cases, labels, families):
    from sklearn.model_selection import StratifiedGroupKFold
    ids=sorted(c['id'] for c in cases)
    if set(labels.values())!=set(CLASSES) or len({families[id] for id in ids})<3:
        raise ValueError('Base insuficiente: são necessárias três classes e pelo menos três famílias.')
    split=StratifiedGroupKFold(n_splits=3,shuffle=True,random_state=42)
    folds=[]
    for n,(train,test) in enumerate(split.split(ids,[labels[id] for id in ids],[families[id] for id in ids]),1):
        train_ids=[ids[int(i)] for i in train];test_ids=[ids[int(i)] for i in test]
        if set(labels[id] for id in train_ids)!=set(CLASSES):
            raise ValueError('Base insuficiente: uma divisão não contém as três classes no treinamento.')
        folds.append(dict(fold_id=n,train_ids=train_ids,test_ids=test_ids))
    return folds


def vote(votes):
    valid=Counter(v for v in votes.values() if v in CLASSES)
    winners=[v for v,n in valid.items() if n>=2]
    verdict=winners[0] if winners else None
    return dict(status='ok' if verdict else 'abstained',verdict=verdict,votes=votes,
                reason='majority' if verdict else 'no_majority')


def prepare_experiment(store, baseline, test_worker=False, protocol='supervised-v1'):
    from .supervised_features import CONFIG
    if protocol not in ('supervised-v1','weights-v2'):
        raise ValueError('Protocolo supervisionado inválido.')
    config=deepcopy(CONFIG);names=dict(NAMES)
    with store.db() as c:
        c.execute('BEGIN IMMEDIATE')
        all_cases=[store.latest(c,r[0]) for r in c.execute('SELECT DISTINCT id FROM cases ORDER BY id')]
        protected_roles={r[0]:r[1] for r in c.execute("SELECT case_id,role FROM training_members WHERE role IN ('validation','test')")}
        protected=[v for v in all_cases if v['id'] in protected_roles]
        all_cases=[v for v in all_cases if v['id'] not in protected_roles]
        families=family_groups(all_cases);cohort=[];excluded=[];reviews={}
        excluded.extend(dict(case_id=v['id'],version=v['version'],reason='reserved_test' if protected_roles[v['id']]=='test' else 'held_out_validation') for v in protected)
        for case in all_cases:
            review=store.review_at(c,case['id'],case['version'])
            reason='discarded' if case['discarded'] else 'unreviewed' if review is None else 'criteria_pending' if check_for(dict(case,review=review)) else 'unsupported_label' if review['verdict'] not in CLASSES else None
            if reason:
                excluded.append(dict(case_id=case['id'],version=case['version'],reason=reason));continue
            cohort.append(case);reviews[case['id']]=review
        labels={id:r['verdict'] for id,r in reviews.items()}
        folds=make_folds(cohort,labels,families)
        if protocol=='weights-v2':
            from .weighted import configure, WEIGHTING
            names=configure(cohort,labels,families,folds)
            config['weighting']=deepcopy(WEIGHTING)
        sources={};cached={}
        for evaluator,version in [('gemma_v3','teacher-v3'),('gemma_v6','teacher-v6')]:
            source=None
            for row in c.execute("SELECT id FROM runs WHERE status='completed' ORDER BY created DESC"):
                run=store.run(row[0],connection=c)
                if run['manifest'].get('kind')!='supervised' and run['manifest'].get('prompt_version')==version and 'gemma' in run['manifest'].get('evaluators',[]) and len(run['cases'])>=100:
                    source=run;break
            sources[evaluator]=dict(run_id=source['id'],manifest=source['manifest']) if source else None
            outputs={r['case_id']:r for r in source['results'] if r['evaluator']=='gemma'} if source else {}
            inputs={v['id']:v for v in source['cases']} if source else {}
            cached[evaluator]={}
            for case in cohort:
                id=case['id'];result=outputs.get(id);original=inputs.get(id)
                compatible=bool(original and original['version']==case['version'] and digest(model_input(original))==digest(model_input(case)))
                if result and compatible:
                        cached[evaluator][id]={k:result[k] for k in ['status','output','raw','elapsed_s','error','explanation_review']}
                else:
                    cached[evaluator][id]=dict(status='unavailable',output=None,raw='',elapsed_s=None,error='Previsão ausente ou entrada/versão incompatível.')
        snapshot=dict(created=now(),reviews=reviews,labels=labels,excluded=excluded,folds=folds,
                      families={v['id']:families[v['id']] for v in cohort},sources=sources,cached=cached,
                      cohort_sha256=digest([dict(model_input(v),id=v['id'],version=v['version'],review=reviews[v['id']]) for v in cohort]))
        manifest=dict(kind='supervised',prompt_version=protocol,config=config,snapshot=snapshot,baseline=baseline,
                      evaluators=list(names),evaluator_names=names,mode='software_test' if test_worker else 'real',backend='CPU',timeout_s=120,
                      python=sys.version.split()[0],platform=platform.system()+' '+platform.machine(),
                      dependencies={name:importlib.metadata.version(name) for name in ['scikit-learn','numpy','scipy','joblib','threadpoolctl']},
                      source_sha256={name:hashlib.sha256(Path(__file__).with_name(name+'.py').read_bytes()).hexdigest()
                                     for name in ['supervised','supervised_features','supervised_worker','criteria']+(['weighted','weighted_worker'] if protocol=='weights-v2' else [])})
        return store.create_run([v['id'] for v in cohort],list(names),manifest,connection=c)
