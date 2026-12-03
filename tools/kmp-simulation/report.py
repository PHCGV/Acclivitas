"""Report every observation and distinguish unsupported simulation from confirmed app defects."""
from pathlib import Path
import json,csv,hashlib,collections
ROOT=Path(__file__).resolve().parents[2]
OUT=ROOT/'output/kmp-mirofish-a1-2026-12-01'
REPORT=OUT/'reports'
REPORT.mkdir(exist_ok=True)
load=lambda p:json.loads(p.read_text())
sha=lambda p:hashlib.sha256(p.read_bytes()).hexdigest()
freeze=load(OUT/'exam/freeze.json')
assert all(sha(OUT/'exam'/n)==h for n,h in freeze['files'].items()),'Exam changed after freeze'
prompts=load(OUT/'exam/questions.json')
manifest=load(ROOT/'kmp/shared/src/commonMain/composeResources/files/curriculum/manifest.json')
rows=[];examrows=[];coverage=[];audit=[];all_events=[]
for folder in sorted((OUT/'paired-after').iterdir()):
    if not (folder/'summary.json').exists():continue
    after=load(folder/'summary.json');before=load(OUT/'paired-before'/folder.name/'summary.json')
    events=[json.loads(x) for x in (folder/'events.jsonl').read_text().splitlines()]
    exposures={e['id']:e['details'] for e in events if e['type']=='exposure'}
    graded=load(folder/'exam-graded.json')
    expected_prompts=[(q['id'], q['prompt']) for q in prompts if q['language']==after['language']]
    before_graded=load(OUT/'paired-before'/folder.name/'exam-graded.json')
    assert len(expected_prompts)==30
    for arm in (before_graded, graded):
        assert [(q['id'], q['prompt']) for q in arm]==expected_prompts, folder.name
    errors=[]
    for q in graded:
        answer=q['answer'];text=answer['text'];ids=answer['evidence']
        if text is not None:
            received=[t for id in ids for t in exposures.get(id,{}).get('examples',[])]
            if not ids or not all(line in received for line in text.splitlines()):errors.append(q['id'])
        examrows.append(dict(learner=folder.name,language=after['language'],question=q['id'],prompt=q['prompt'],result=q['result'],
            response=text or '',evidence=' | '.join(ids),humanApproval=False))
    assert not errors,(folder.name,errors)
    all_events.extend(events)
    audit.append(dict(learner=folder.name,finalAnswersChecked=30,unsupportedFinalAnswers=errors,preLearningControl='30 abstentions',
        knowledgeBoundary='No learner access to catalog/scoring objects; trusted deterministic code, not an OS security sandbox'))
    shown={e['target'] for e in events if e['type']=='assessment_question'}
    answered={e['target'] for e in events if e['type']=='assessment_answer'}
    course=next(c for c in manifest['courses'] if c['language']==after['language'])
    for ref in [r for r in course['units'] if r['level']=='A1']:
        unit=load(ROOT/'kmp/shared/src/commonMain/composeResources/files/curriculum'/ref['resource'])
        for lesson in unit['lessons']:
            for item in lesson['items']:
                status='not_reached'
                if item['id'] in shown:
                    status='shown_unanswered'
                    if item['id'] in answered:
                        status='answered_at_least_once'
                coverage.append(dict(learner=folder.name,language=after['language'],unit=unit['id'],lesson=lesson['id'],item=item['id'],
                    status=status,
                    note='Read-only coverage inventory; unvisited content is not a passing result.'))
    row=dict(learner=folder.name,language=after['language'],persona=after['persona'],unitsBefore=before['unitsCompleted'],unitsAfter=after['unitsCompleted'],
        lessonsBefore=before['lessonsCompleted'],lessonsAfter=after['lessonsCompleted'],examBefore=before['examSupportedRecombinations'],
        examAfter=after['examSupportedRecombinations'],examAbstentions=after['examAbstentions'],trainingAnswers=after['assessmentAnswers'],
        trainingCorrect=after['assessmentCorrect'],blocked=after['blocked'],events=after['events'],reopens=after.get('reopens',0))
    rows.append(row)
    report=f'''# Aprendiz {folder.name} · A1 · resultado parcial

Idioma: {after['language']}; política: {after['persona']}. Simulação determinística de memória extrativa, orientada pelo roteiro MiroFish comunitário. Não é uma pessoa, uma rede neural treinada do zero ou uma comprovação de eficácia educacional.

| Indicador | Pacote anterior | Pacote corrigido |
| --- | ---: | ---: |
| Unidades concluídas / 12 | {row['unitsBefore']} | {row['unitsAfter']} |
| Lições concluídas / 60 | {row['lessonsBefore']} | {row['lessonsAfter']} |
| Questões finais com recombinação sustentada / 30 | {row['examBefore']} | {row['examAfter']} |

Na rodada corrigida: {row['trainingAnswers']} respostas avaliativas de treino, {row['trainingCorrect']} corretas no repositório; {row['examAbstentions']} abstenções finais. Bloqueio: `{row['blocked']}`. Reaberturas efetivamente exercitadas: {row['reopens']}. A1 integral **não concluído**; dados de unidades não alcançadas não autorizam conclusão sobre a qualidade dessas unidades.

## Limites e evidência

A comparação usa o mesmo aprendiz/código e a mesma prova, com banco e memória novos em cada braço. Pacote anterior extraído do APK C8 preservado; pacote novo lido dos recursos atuais. É replay do repositório de produção com projeção dos campos visíveis, não execução de todos os cliques em Compose ou instalação do APK antigo. Testes Compose separados reproduzem as correções visuais.

As respostas finais foram congeladas antes de carregar a rubrica do avaliador. A auditoria percorreu os 30 resultados. Cada linha respondida aparece nos modelos recebidos e citados. A rubrica verifica recuperação e recombinação escrita. Proficiência A1, naturalidade, interpretação livre, escuta e fala exigem outra avaliação.

Eventos completos: `../paired-after/{folder.name}/events.jsonl`. Memória recebida: `../paired-after/{folder.name}/memory-final.json`. Prova respondida/corrigida: `../paired-after/{folder.name}/exam-graded.json`. Arquivos CSV consolidados listam cada resultado e cada atividade não alcançada. Nenhum bônus foi concedido e orçamento/progresso não foram forçados.

## Cada questão final

| Questão | Resultado | Resposta | Origem |
| --- | --- | --- | --- |
'''
    for q in graded:
        a=q['answer'];response=(a['text'] or 'Não aprendi').replace('|',' / ').replace('\n',' / ')
        report+=f"| {q['id']} | {q['result']} | {response} | {', '.join(a['evidence']) or 'sem suporte'} |\n"
    (REPORT/f'{folder.name}.md').write_text(report)
for name,data in [('exam-results.csv',examrows),('planned-activity-coverage.csv',coverage),('learners.csv',rows)]:
    with (REPORT/name).open('w',newline='') as f:
        w=csv.DictWriter(f,fieldnames=list(data[0]));w.writeheader();w.writerows(data)
with (REPORT/'interactions.jsonl').open('w') as f:
    for e in all_events:f.write(json.dumps(e,ensure_ascii=False)+'\n')
(OUT/'knowledge-audit.json').write_text(json.dumps(audit,ensure_ascii=False,indent=2)+'\n')
assert len(rows)==12 and len(examrows)==360 and len(coverage)==3600
bylang={}
for lang in ['en','it','ja','ko']:
    group=[r for r in rows if r['language']==lang]
    bylang[lang]=dict(learners=3,unitsCompleted=sum(r['unitsAfter'] for r in group),examQuestions=90,
        supportedRecombinations=sum(r['examAfter'] for r in group),abstentions=sum(r['examAbstentions'] for r in group),
        fullA1Completed=False)
    text=f'# {lang.upper()} · resultado consolidado A1\n\nTrês perfis simulados. Nenhum completou A1 integral; as 90 respostas finais medem somente memória parcial do material recebido.\n\n| Perfil | Lições concluídas | Recombinações sustentadas / 30 | Abstenções |\n| --- | ---: | ---: | ---: |\n'
    for r in group:text+=f"| {r['persona']} | {r['lessonsAfter']} | {r['examAfter']} | {r['examAbstentions']} |\n"
    text+='\nAbrir os três relatórios individuais para cada resposta, origem e bloqueio. Não transformar o placar em eficácia pedagógica ou proficiência. A falta de divergência entre perfis não prova que a ajuda do aplicativo seja inútil: o simulador tem capacidade de interpretação muito limitada.\n'
    (REPORT/f'idioma-{lang}.md').write_text(text)
summary=dict(stage='completed_experiment_with_partial_learning_coverage',learners=12,languages=['en','it','ja','ko'],levelRequested='A1',
    fullA1LearnersCompleted=sum(r['unitsAfter']==12 for r in rows),finalQuestionsPerLanguage=30,finalAnswers=360,
    supportedWrittenRecombinations=sum(r['examAfter'] for r in rows),finalAbstentions=sum(r['examAbstentions'] for r in rows),
    trainingAnswers=sum(r['trainingAnswers'] for r in rows),plannedActivityRecords=len(coverage),
    uniqueLearnerActivitiesReached=sum(r['status']!='not_reached' for r in coverage),
    uniqueLearnerActivitiesAnswered=sum(r['status']=='answered_at_least_once' for r in coverage),
    uniqueLearnerActivitiesShownUnanswered=sum(r['status']=='shown_unanswered' for r in coverage),
    pairedComparisonHasSameExam=True,examFiles=freeze['files'],byLanguage=bylang,knowledgeAuditPassed=True,
    allInteractionsRenderedInUi=False,humanEditorialApproval=False,oralAssessment=False,certifiesCEFR=False,
    notes=['Counts are observations of a deliberately extractive simulation, not human learning outcomes',
    'The plan allowed explicit terminal blockage and a final test using only the memory actually obtained',
    'Do not use preliminary calibration rounds as product effectiveness evidence'])
(OUT/'experiment-summary.json').write_text(json.dumps(summary,ensure_ascii=False,indent=2)+'\n')
print(json.dumps(summary,ensure_ascii=False,indent=2))
