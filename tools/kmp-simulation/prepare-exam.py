"""Freeze prompts and a separate evaluator rubric for a paired simulation."""
from pathlib import Path
import json,hashlib,os
ROOT=Path(__file__).resolve().parents[2]
PACKAGE=Path(os.environ.get('ACCLIVITAS_EXAM_PACKAGE',str(ROOT/'kmp/shared/src/commonMain/composeResources/files/curriculum')))
if not PACKAGE.is_absolute(): PACKAGE=ROOT/PACKAGE
OUT=ROOT/'output/kmp-mirofish-a1-2026-12-01/exam'
OUT.mkdir(parents=True,exist_ok=True)
manifest=json.loads((PACKAGE/'manifest.json').read_text())
questions=[];rubrics=[]
for course in manifest['courses']:
    lang=course['language']
    if lang not in ['en','it','ja','ko']:continue
    for ref in [u for u in course['units'] if u['level']=='A1']:
        unit=json.loads((PACKAGE/ref['resource']).read_text())
        models=list(dict.fromkeys(x[0] for l in unit['lessons'] for e in l['guided']['entries'] for x in e['examples'] if x))
        for variant in range(2):
            id=f"{lang}-A1-final-{ref['id']}-{variant+1}"
            task=('Em uma nova troca escrita, recupere duas formulações diferentes que você aprendeu para este objetivo: '
                if variant==0 else 'Prepare duas mensagens independentes, escolhendo outras formulações aprendidas quando possível, para este objetivo: ')
            prompt=task+unit['objective']+' Escreva uma formulação por linha, sem consultar as lições.'
            questions.append(dict(id=id,language=lang,unitId=unit['id'],prompt=prompt,requestedModels=2,reverse=bool(variant)))
            rubrics.append(dict(id=id,language=lang,unitId=unit['id'],allowedModels=models,minimumDistinct=2,
                assessment='written_retrieval_and_recombination',sourceSha256=ref['sha256'],
                limitation='Mechanical support/coverage rubric; does not independently establish communicative adequacy or CEFR proficiency.'))
    foundation=json.loads((PACKAGE/course['foundationResource']).read_text())
    groups=[]
    for entry in foundation['entries']:
        if entry['phase']=='guided' and not any(e['title']==entry['title'] for e in groups):groups.append(entry)
    # Spread six questions across foundation concepts, rather than repeating the first card.
    for index in range(6):
        first=groups[index*len(groups)//6]; second=groups[min(len(groups)-1,index*len(groups)//6+1)]
        allowed=list(dict.fromkeys(x[0] for e in [first,second] for x in e['examples'] if x))
        id=f'{lang}-A1-final-foundation-{index+1}'
        scope=f"foundation:{lang}"
        questions.append(dict(id=id,language=lang,unitId=scope,
            prompt=f"Sem consulta, componha uma resposta de duas linhas com formas diferentes ensinadas nestes fundamentos: {first['title']} / {second['title']}. Use apenas o que estudou.",
            requestedModels=2,reverse=False,concepts=[first['title'],second['title']]))
        rubrics.append(dict(id=id,language=lang,unitId=scope,allowedModels=allowed,minimumDistinct=2,
            titles=[first['title'],second['title']],assessment='written_foundations_recombination',
            sourceSha256=hashlib.sha256((PACKAGE/course['foundationResource']).read_bytes()).hexdigest(),
            limitation='Written signs/expressions only; no listening or pronunciation assessment.'))
assert len(questions)==120
for q in questions:
    assert sum(x['language']==q['language'] for x in questions)==30
for name,data in [('questions.json',questions),('evaluator-only.json',rubrics)]:
    target=OUT/name
    content=(json.dumps(data,ensure_ascii=False,indent=2)+'\n').encode()
    if target.exists() and target.read_bytes()!=content:raise SystemExit('Frozen exam differs; create a new version instead of overwriting it.')
    target.write_bytes(content)
(OUT/'freeze.json').write_text(json.dumps({'questions':120,'answersPlanned':360,
    'catalogManifestSha256':hashlib.sha256((PACKAGE/'manifest.json').read_bytes()).hexdigest(),
    'files':{n:hashlib.sha256((OUT/n).read_bytes()).hexdigest() for n in ['questions.json','evaluator-only.json']},
    'assessmentLimits':['Controlled written retrieval/recombination, not a certified CEFR exam','No human learning efficacy or pronunciation inference','Rubrics isolated from learners']},indent=2)+'\n')
print('Frozen: 120 questions, four languages, evaluator separated; no simulations executed.')
