"""Fixed experiments; weights never consult the external evaluation targets."""
from collections import Counter
from .supervised import NAMES, make_folds

EXTRA_NAMES = {
    'logistic_hard':'Logística · erros internos ×1,5',
    'logistic_equivalent':'Logística · equivalentes ×1,5',
    'rules_first':'Variantes cadastradas → Gemma v6',
    'vote_hard':'Votação · logística com pesos',
}
WEIGHTING = dict(version='weights-v2',hard_multiplier=1.5,equivalent_multiplier=1.5,
    inner_folds=3,seed=42,selection='none; fixed alternatives, no external-label tuning',
    class_balance='unweighted training counts, frozen before sample multipliers',
    variants_policy='StudyRules accepts -> equivalente; otherwise preserve Gemma v6 state',
    hard_policy='misclassified inner out-of-fold training examples only')


def configure(cohort, labels, families, folds):
    for fold in folds:
        train=[c for c in cohort if c['id'] in fold['train_ids']]
        try:
            fold['inner_folds']=make_folds(train,{c['id']:labels[c['id']] for c in train},families)
        except ValueError as error:
            raise ValueError(f'Base insuficiente na validação interna da divisão externa {fold["fold_id"]}: {error}') from error
    return dict(NAMES,**EXTRA_NAMES)


def hard_weights(train, labels, predictions, multiplier):
    if set(predictions)!={c['id'] for c in train}:
        raise ValueError('As previsões internas não cobrem exatamente o treinamento externo.')
    return [multiplier if predictions[c['id']]!=labels[c['id']] else 1. for c in train]


def balanced_weights(labels):
    counts=Counter(labels)
    return {label:len(labels)/(len(counts)*count) for label,count in counts.items()}


def rules_first(rule, gemma):
    accepted=rule['status']=='ok' and rule['output'] and rule['output']['parecer']=='equivalente'
    output=dict(parecer='equivalente',explicacao_pt='Correspondência aceita pelo StudyRules nas variantes cadastradas; resultado técnico.') if accepted else (
        dict(parecer=gemma['output']['parecer'],explicacao_pt='Sem aceite determinístico; mantém o parecer original do Gemma v6. Consulte a fonte para a explicação gerada.') if gemma['output'] else None)
    return dict(status='ok' if accepted else gemma['status'],output=output,
                source='rules' if accepted else 'gemma_v6',error='' if accepted else gemma['error'])
