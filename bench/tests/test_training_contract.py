import pytest
from acclivitas_bench.training_contract import encode_example,quality_gate,campaign_families
from test_store import example


class Tokenizer:
    eos_token_id=2
    def apply_chat_template(self,messages,**kwargs):return [10,11]+[ord(c)+100 for c in messages[0]['content']]+[12]
    def __call__(self,text,**kwargs):return {'input_ids':[ord(c)+100 for c in text]}


def test_only_completion_tokens_receive_labels_and_prompt_has_no_gold():
    c=dict(example(),proposed_reason='SECRET',review={'reason':'SECRET','verdict':'parcial'})
    t={'parecer':'equivalente','explicacao_pt':'A contração preserva o sentido.'}
    row=encode_example(Tokenizer(),c,t,10000)
    assert all(v==-100 for v in row['labels'][:row['prompt_tokens']])
    assert row['labels'][row['prompt_tokens']:]==row['input_ids'][row['prompt_tokens']:]
    assert row['input_ids'][-1]==2
    from acclivitas_bench.training_contract import render_input
    assert 'SECRET' not in render_input(c) and 'proposed' not in render_input(c)
    with pytest.raises(ValueError,match='contexto'):encode_example(Tokenizer(),c,t,5)


def test_family_lineage_and_templates_prevent_cross_partition_leakage():
    rows=[dict(example(),id='AC-001',group='a',reference='First.',accepted=['First.'],answer='A.',provenance={'template_id':'shared'}),
          dict(example(),id='AC-002',group='b',reference='Second.',accepted=['Second.'],answer='B.',provenance={'template_id':'shared'}),
          dict(example(),id='AC-003',group='c',reference='Third.',accepted=['Third.'],answer='C.',provenance={'source_base_id':'AC-002'})]
    groups=campaign_families(rows)
    assert len(set(groups.values()))==1


def rows(correct=144):
    data=[]
    for i in range(180):
        gold=['equivalente','parcial','diferente'][i%3]
        pred=gold if i<correct else ('parcial' if gold=='equivalente' else 'diferente' if gold=='parcial' else 'parcial')
        data.append(dict(case_id=f'AC-{i+1:03d}',family_id=f'f{i//3}',expected=gold,status='ok',predicted=pred))
    return data


def test_gate_counts_every_case_and_requires_human_explanation_grades():
    data=rows();gate=quality_gate(data,{},'test')
    assert gate['accuracy']==.8 and gate['classification_passed']
    assert not gate['approved'] and gate['explanations_pending']==180
    grades={r['case_id']:'adequada' for r in data}
    assert quality_gate(data,grades,'test')['approved']
    data[0].update(status='abstained',predicted=None)
    assert quality_gate(data,grades,'test')['accuracy']==143/180
    assert not quality_gate(data,grades,'test')['approved']


def test_protections_and_unfinished_test_cannot_be_bypassed():
    data=rows(180)
    for row in [r for r in data if r['expected']=='parcial'][:7]:row['predicted']='equivalente'
    g=quality_gate(data,{r['case_id']:'adequada' for r in data},'test')
    assert g['false_accepts']==7 and not g['classification_passed']
    assert not quality_gate(data[:3],{},'test')['approved']
    assert quality_gate([],{},'test')['accuracy'] is None


def test_gate_refuses_wrong_class_counts_even_with_enough_cases():
    data=rows(180)
    for row in data:row['expected']='equivalente';row['predicted']='equivalente'
    assert not quality_gate(data,{r['case_id']:'adequada' for r in data},'test')['complete']


def test_unstarted_cohort_has_no_quality_estimate():
    data=rows(180)
    for row in data:row.update(status='pending',predicted=None)
    gate=quality_gate(data,{},'test')
    assert gate['accuracy'] is None and gate['valid_output_rate'] is None
    assert gate['false_accept_rate'] is None and not gate['approved']


def test_authored_pack_has_300_candidates_and_100_separate_families():
    import json
    from pathlib import Path
    from collections import Counter,defaultdict
    from acclivitas_bench.domain import Case
    records=json.loads(Path('bench/data/qlora_candidates.json').read_text())
    records=[Case.model_validate(c).model_dump() for c in records]
    assert len(records)==300 and len({c['id'] for c in records})==300
    assert Counter(c['provenance']['training_role'] for c in records)=={'train':60,'validation':60,'test':180}
    families=campaign_families(records);roles=defaultdict(set)
    for c in records:roles[families[c['id']]].add(c['provenance']['training_role'])
    assert len(roles)==100 and all(len(v)==1 for v in roles.values())
    assert all(c['provenance']['status']=='candidate' for c in records)
