'use strict';
const trainingState={jobId:null,role:'train',caseId:null};
const trainingNames={base:'Gemma oficial',finetuned:'Gemma QLoRA · isolado',rules:'StudyRules',rules_first:'Regras → QLoRA · secundário'};
function trainingTarget(card,c,redraw,targetPath='/cases/'+c.id+'/training-targets'){
  if(!c.review)return;
  const box=panel('Explicação para treinamento'),target=c.training_target;
  const text=textarea(target?.explicacao_pt||'');text.maxLength=600;
  const reviewer=input(target?.reviewer||localStorage.getItem('bench-reviewer')||'');
  const origin=select([['assisted','Revisada após ver sugestões'],['human','Elaborada por mim, sem sugestão']],target?.origin||'assisted');
  const approved=n('input');approved.type='checkbox';approved.checked=Boolean(target?.current&&target?.approved);
  add(box,note('Uma justificativa de revisão não vira alvo automaticamente. Escreva até 40 palavras, específicas para esta resposta, e confira o parecer antes de aprovar.'),
    target?pill(target.current?(target.approved?'Alvo aprovado':'Rascunho'):'Alvo desatualizado',target.current&&target.approved?'success':'pending'):null,
    field('Explicação em português brasileiro',text),field('Responsável pela explicação',reviewer),field('Origem da explicação',origin),field('Revisei e aprovo este alvo para o parecer atual',approved),
    button('Salvar explicação de treinamento',async()=>{await api(targetPath,{version:c.version,review_revision:c.review.revision,expected_revision:target?.version===c.version?target.revision:0,text:text.value,reviewer:reviewer.value,approved:approved.checked,origin:origin.value});await redraw();notify('Alvo salvo com versão e aprovação explícitas.');},'secondary'));
  card.append(box);
}
let multilingualTraining=false;
function trainingPath(path){return (multilingualTraining?'/training/gemma-qlora-en-es-v2':'/training')+path;}
async function training(main){
  add(main,button("Campanha de quatro idiomas",()=>fourLanguageReview(main),"secondary"));
  add(main,actions(button(multilingualTraining?'Campanha original de inglês':'Campanha de inglês e espanhol',async()=>{
    multilingualTraining=!multilingualTraining;trainingState.jobId=null;trainingState.caseId=null;await view('training');
  },'secondary')));
  const [campaign,env,jobs,artifacts]=await Promise.all([api(trainingPath('/campaign')),api(trainingPath('/environment')),api(trainingPath('/jobs')),api(trainingPath('/artifacts'))]);
  add(main,head('Treinamento local',multilingualTraining?'Gemma + Random Forest':'Campanha original de inglês',multilingualTraining?'Estratégia oficial de correção em avaliação. O ajuste do Gemma e os relatórios QLoRA continuam disponíveis nesta campanha.':'QLoRA no Gemma 3 1B. Treinamento, validação e teste reservado têm famílias separadas.'));
  if(!campaign){add(main,add(panel('Preparar campanha'),n('p',multilingualTraining?'Adicionar 420 candidatos autorais e 12 do PAWS-X em espanhol e reutilizar os casos elegíveis de inglês.':'Adicionar 300 candidatos de inglês.'),button('Criar campanha e adicionar candidatos',async()=>{await api(trainingPath('/campaign'),{});await refresh();await view('training');})));return;}
  const overview=n('div',null,'training-partitions');
  const roleNames={train:'Treinamento',validation:'Validação',test:'Teste reservado'};
  for(const [role,m]of Object.entries(campaign.roles)){
    const p=panel(roleNames[role]);add(p,n('p',`${m.eligible} / ${m.count}`,'training-count'),n('p','casos com parecer e explicação aprovados'),n('p',`${m.reviewed} pareceres salvos · ${m.families} famílias elegíveis`,'muted'),
      button('Revisar '+roleNames[role].toLowerCase(),async()=>{trainingState.role=role;trainingState.caseId=null;await trainingReview($('trainingReview'));},'secondary'),detail('Pendências e classes',n('pre',JSON.stringify({classes:m.labels,pendencias:m.exclusions},null,2))));overview.append(p);
  }
  main.append(overview);
  add(main,note(campaign.test_opened?'Teste já aberto. Este artefato e o gabarito estão fixados para a campanha.':'O teste reservado fica fora dos lotes comuns e do treinamento. Abri-lo exige artefato escolhido e explicações aprovadas na validação.'));
  if(campaign.family_conflicts.length)main.append(note('Há famílias cruzando partições. O congelamento será recusado até corrigir a ancestralidade.',true));
  const review=n('div');review.id='trainingReview';main.append(detail('Revisão da campanha',review));
  if(campaign.correction_strategy){
    const hybrid=panel('Gemma + Random Forest');
    add(hybrid,n('p','Abra a partição de treinamento para revisar os candidatos PolyIdiom (AC-857 a AC-874), Tatoeba (AC-875 a AC-895) e os contrastes de omissão (AC-896 a AC-907). O FLORES+ é usado em uma avaliação externa.'),
      note('A ativação da correção no Android depende da avaliação com parecer humano em inglês e espanhol e da validação em aparelho.'),
      detail('Execução local',n('pre','PYTHONPATH=bench .tooling/bench-venv/bin/python bench/train/gemma_random_forest.py --help')));
    main.append(hybrid);
  }
  const prepare=panel('1 · Ambiente e retratos'),grid=n('div',null,'grid-two'),machine=n('div'),data=n('div');
  add(machine,pill(env.ready?'Pré-verificação pronta':'Há pré-requisitos pendentes',env.ready?'success':'pending'),kv([['Base oficial',env.model_available?'Pesos disponíveis':'Preparar pesos'],['Revisão da base',env.model?.revision||'—'],['GPU',env.gpu?.name||'Indisponível neste processo'],['VRAM livre',num(env.gpu?.free_mib,0)+' MiB · mínimo 5.120'],['RAM disponível',num(env.ram.MemAvailable,0)+' MiB · mínimo 6.144']]),
    detail('Comandos de preparação',n('pre','./bench/train/setup.sh\n./.tooling/llm-train-venv/bin/hf auth login\n./.tooling/llm-train-venv/bin/python bench/train/prepare_model.py --download'),n('p','Aceite a licença na fonte oficial. Credenciais ficam no mecanismo local do Hugging Face, fora da bancada.')),
    button('Executar teste técnico na GPU',()=>trainingStart('smoke',{}),'secondary'));
  add(data,n('p','Treino: pelo menos 180 casos, três classes. Validação: 60 casos / 20 famílias. Teste: 180 casos / 60 famílias. Validação e teste precisam de classes equilibradas.'),
    actions(button('Congelar treino e validação',async()=>{const r=await api(trainingPath('/datasets'),{role:'development'});notify('Retrato criado: '+r.id.slice(0,8));await view('training');},'secondary'),button('Selar teste reservado',async()=>{await api(trainingPath('/datasets'),{role:'test'});await view('training');},'quiet')));
  const development=campaign.snapshots.filter(s=>s.role==='development');
  if(development.length){const choice=select(development.map(s=>[s.id,date(s.created)+' · '+s.id.slice(0,8)]),development.at(-1).id);add(data,field('Retrato de desenvolvimento',choice),actions(...(multilingualTraining?['joint','en','es']:['A','B']).map(candidate=>button('Treinar candidato '+candidate,()=>trainingStart('train',{snapshot_id:choice.value,candidate})))));}
  add(data,detail('Configuração fixa e proteções',n('pre',JSON.stringify({config:campaign.config,criterios:campaign.policy},null,2))));
  add(grid,machine,data);prepare.append(grid);main.append(prepare);
  const batchRole=select([['train','Treino'],['validation','Validação'],['test','Teste reservado']],'train');
  const batchBox=detail('Ampliar candidatos de treinamento');const batchFile=n('input');batchFile.type='file';batchFile.accept='.json';const batchPreview=n('p','Escolha um JSON com até 60 novos casos e IDs inéditos.');let batchRows=null;
  batchFile.addEventListener('change',guard(async()=>{batchRows=JSON.parse(await batchFile.files[0].text());if(!Array.isArray(batchRows)||batchRows.length<1||batchRows.length>60){batchRows=null;throw new Error('O arquivo deve conter um array de 1 a 60 candidatos.');}batchPreview.textContent=batchRows.length+' candidatos: '+batchRows.map(c=>c.id).join(', ');}));
  add(batchBox,multilingualTraining?field('Partição',batchRole):null,note(' Informe proveniência, template_id e source_base_id. Nenhum registro é aprovado automaticamente; a ancestralidade será conferida antes do próximo retrato.'),field('Arquivo JSON de candidatos autorais',batchFile),batchPreview,button('Adicionar candidatos ao treinamento',async()=>{if(!batchRows)throw new Error('Escolha e confira primeiro um arquivo JSON.');await api(trainingPath('/batches'),{role:multilingualTraining?batchRole.value:'train',records:batchRows});await refresh();await view('training');},'secondary'));main.append(batchBox);
  const checkpoints=panel('2 · Checkpoints e seleção');
  add(checkpoints,n('p','Compare os candidatos no mesmo retrato. A seleção usa apenas validação: proteções de classificação, acurácia, macro F1 e época mais antiga. A explicação precisa da sua avaliação.'));
  if(!artifacts.length)checkpoints.append(blank('Os adaptadores aparecerão após cada época concluída.'));
  for(const a of artifacts){const row=add(n('div',null,'training-artifact'),n('strong',`Candidato ${a.candidate} · época ${a.epoch}`),n('span',`${num(a.validation_gate.accuracy*100,1)}% · F1 ${num(a.macro_f1,3)} · ${a.id.slice(0,10)}`),
    button('Avaliar na validação',()=>trainingStart('evaluate',{snapshot_id:a.snapshot_id,artifact_id:a.id,role:'validation'}),'secondary'));checkpoints.append(row);}
  if(campaign.selected_artifact){add(checkpoints,pill('Artefato fixado · '+campaign.selected_artifact.slice(0,12),'success'));const sealed=campaign.snapshots.filter(s=>s.role==='test').at(-1);if(sealed && (!campaign.test_opened || multilingualTraining)) for (const id of campaign.selected_artifacts||[campaign.selected_artifact]) add(checkpoints,button('Executar teste reservado · '+id.slice(0,8),()=>trainingStart('evaluate',{snapshot_id:sealed.id,artifact_id:id,role:'test'})));
  }
  main.append(checkpoints);
  const processing=panel('3 · Processamentos'),list=n('div',null,'run-list'),work=n('div');work.id='trainingJobDetail';
  for(const job of jobs){list.append(button(`${date(job.created)} · ${job.kind} · ${statuses[job.status]||job.status} · ${job.id.slice(0,8)}`,async()=>{trainingState.jobId=job.id;await drawTrainingJob(work,job.id);},'quiet'));}
  add(processing,list,work);main.append(processing);
  if(trainingState.jobId||jobs.length){trainingState.jobId=trainingState.jobId||jobs[0].id;await drawTrainingJob(work,trainingState.jobId);}
}
async function trainingStart(kind,spec){const job=await api(trainingPath('/jobs'),{kind,spec});trainingState.jobId=job.id;await view('training');notify('Processamento iniciado. A revisão continua disponível.');}
async function trainingReview(work){
  work.closest('details').open=true;const rows=await api(trainingPath('/cases?role=')+trainingState.role);work.replaceChildren();
  const choice=select(rows.map(c=>[c.id,`${c.id} · ${c.review?(c.training_target?.current&&c.training_target.approved?'Alvo aprovado':'Explicação pendente'):'Parecer pendente'}`]),trainingState.caseId||rows.find(c=>!c.training_target?.current||!c.training_target.approved)?.id||rows[0]?.id);
  choice.setAttribute('aria-label',benchText('Caso da partição'));const editor=n('div');editor.dataset.trainingRole=trainingState.role;editor.dataset.trainingCases=trainingPath('/cases?role=')+trainingState.role;
  async function draw(){trainingState.caseId=choice.value;await drawCase(editor,choice.value);}
  choice.addEventListener('change',guard(draw));add(work,field('Caso de '+({train:'treinamento',validation:'validação',test:'teste reservado'}[trainingState.role]),choice),editor);if(rows.length)await draw();work.scrollIntoView({block:'start'});
}
async function drawTrainingJob(work,id,poll=false){
  if(poll&&(work.querySelector('details[open]')||work.contains(document.activeElement)))return;
  const job=await api(trainingPath('/jobs/')+id);if(state.view!=='training'||trainingState.jobId!==id)return;
  work.replaceChildren();add(work,n('h3',(statuses[job.status]||job.status)+' · '+job.id.slice(0,8)),n('p',job.message||'Processando em processo separado.'),kv([['Fase',job.telemetry.phase||'—'],['Passos',`${job.telemetry.step||0} / ${job.telemetry.steps||'—'}`],['RSS máximo',num(job.telemetry.rss_peak_mib,0)+' MiB'],['VRAM do processo',num(job.telemetry.gpu_process_peak_mib,0)+' MiB'],['Reserva máxima PyTorch',num(job.telemetry.vram_peak_mib,0)+' MiB']]),
    actions(job.status==='running'?button('Cancelar processamento',async()=>{await api(trainingPath('/jobs/')+id+'/cancel',{});notify('Cancelamento solicitado. Checkpoints concluídos ficam preservados.');},'danger'):null,['interrupted','cancelled','timeout','memory_error','runtime_error'].includes(job.status)?button('Retomar processamento',async()=>{await api(trainingPath('/jobs/')+id+'/resume',{});await view('training');},'secondary'):null,button('Atualizar processamento',()=>drawTrainingJob(work,id),'quiet')));
  const history=job.telemetry.history||[];
  if(history.length){const {wrap,body}=table(['Época / passo','Perda treino','Perda validação','Acurácia validação']);for(const h of history){const row=n('tr');[h.epoch??h.step,num(h.log?.loss,4),num(h.log?.eval_loss,4),h.validation?num(h.validation.accuracy*100,1)+'%':'—'].forEach(v=>row.append(n('td',v)));body.append(row);}work.append(detail('Curvas de aprendizagem · valores por época e passo',wrap));}
  if(job.kind!=='evaluate'){if(job.telemetry.scope)work.append(note('Teste técnico de atualização e recarga do adaptador. Não mede qualidade linguística.'));return;}
  trainingReport(work,job.evaluation);
  add(work,actions(button('Gerar relatório congelado',async()=>{const report=await api(trainingPath('/jobs/')+id+'/reports',{});state.reportId=report.id;await refresh();await view('reports');}),job.spec.role==='validation'?button('Fixar artefato após esta validação',async()=>{await api(trainingPath('/selection'),{evaluation_id:id});await view('training');},'secondary'):null));
  const {wrap,body}=table(['Caso','Modelo','Humano → obtido','Explicação / avaliação']);
  for(const row of job.evaluation.rows.filter(r=>['base','finetuned'].includes(r.evaluator))){
    const tr=n('tr'),grade=row.explanation_review||{},cell=n('td');add(cell,n('p',row.explanation));
    if(row.status==='ok'){const choice=select([['','Conferir explicação'],['adequada','Adequada'],['inadequada','Inadequada']],grade.verdict||'');const reviewer=input(grade.reviewer||localStorage.getItem('bench-reviewer')||'');add(cell,detail('Avaliar explicação '+row.case_id+' · '+trainingNames[row.evaluator],field('Qualidade da explicação',choice),field('Revisor',reviewer),button('Salvar avaliação',async()=>{await api(trainingPath('/jobs/')+id+'/grades',{case_id:row.case_id,evaluator:row.evaluator,verdict:choice.value,reviewer:reviewer.value,expected_revision:grade.revision||0});await drawTrainingJob(work,id);},'secondary')));}
    add(tr,n('td',row.case_id),n('td',trainingNames[row.evaluator]),n('td',`${verdicts[row.expected]} → ${verdicts[row.predicted]||statuses[row.status]||row.status}`),cell);body.append(tr);
  }
  work.append(detail('Conferir resultados e explicações da LLM',wrap));
}
function trainingReport(card,report){
  const percent=v=>v==null?'—':num(v*100,1)+'%';
  const gate=report.gate;
  if(Object.keys(report.by_language||{}).length) add(card,detail('Resultados por idioma',n('pre',JSON.stringify(report.by_language,null,2))));add(card,n('h3','Meta do Gemma ajustado isolado'),pill(gate.approved?(report.manifest.role==='test'?'Critérios atingidos no teste':'Validação aprovada'):'Avaliação parcial ou critérios pendentes',gate.approved?'success':'pending'),
    kv([['Acurácia na coorte',percent(gate.accuracy)+' · '+gate.correct+'/'+gate.count],['Aceites indevidos',`${gate.false_accepts}/${gate.non_equivalent_count} · ${percent(gate.false_accept_rate)}`],['JSON válido',`${gate.valid_outputs}/${gate.count}`],['Explicações pendentes',gate.explanations_pending],['Explicações adequadas entre acertos',`${gate.adequate_correct_explanations}/${gate.explanation_correct_denominator}`]]),note(report.note));
  const {wrap,body}=table(['Avaliador','Acertos / todos','Cobertura','Aceites indevidos','Rejeições indevidas','Macro F1']);
  for(const [name,m]of Object.entries(report.summary)){const row=n('tr');[trainingNames[name],`${m.cohort_correct}/${m.cohort_count}`,percent(m.coverage),m.false_accepts??'—',m.false_rejects??'—',num(m.macro_f1,3)].forEach(v=>row.append(n('td',v)));body.append(row);}card.append(wrap);
  add(card,detail('Critérios, intervalos e métricas por classe',n('pre',JSON.stringify({gate:report.gate,intervalos:report.intervals,classes:report.summary,categorias:report.by_category},null,2))));
}
setInterval(()=>{if(typeof state!=='undefined'&&state.view==='training'&&trainingState.jobId&&$('trainingJobDetail'))guard(()=>drawTrainingJob($('trainingJobDetail'),trainingState.jobId,true))();},2500);

async function fourLanguageReview(main){
  const path='/training/classification-en-es-fr-it-v1';
  const campaign=await api(path+'/campaign');
  main.replaceChildren(head('Treinamento local','Classificação em quatro idiomas','Parecer humano para comparar o Gemma e os classificadores independentes.'));
  main.append(button('Voltar às campanhas',()=>view('training'),'secondary'));
  if(!campaign){
    main.append(button('Preparar campanha',async()=>{await api(path+'/campaign',{});await fourLanguageReview(main);}));
    return;
  }
  const lang=select([['en','Inglês'],['es','Espanhol'],['fr','Francês'],['it','Italiano']],'en');
  const role=select([['train','Treino'],['calibration','Calibração'],['validation','Validação'],['test','Teste reservado'],['ambiguity','Ambiguidade']],'train');
  const box=panel('Revisão cega'), editor=n('div');
  editor.dataset.trainingRole='four-language';
  editor.dataset.trainingTarget=path+'/targets/';
  const summary=n('p'), picker=n('div');
  async function load(){
    const url=path+'/cases?role='+role.value+'&language='+lang.value;
    editor.dataset.trainingCases=url;
    const rows=await api(url);
    const progress=campaign.languages[lang.value][role.value];
    summary.textContent=progress?progress.reviewed+' pareceres elegíveis de '+progress.goal+' previstos · '+progress.candidates+' candidatos':rows.length+' casos de ambiguidade';
    editor.replaceChildren();
    picker.replaceChildren();
    if(!rows.length){picker.append(note('Esta partição está vazia.'));return;}
    const choice=select(rows.map(row=>[row.id,row.id+' · '+(row.review?'Revisado':'Pendente')]),(rows.find(row=>!row.review)||rows[0]).id);
    choice.addEventListener('change',guard(()=>drawCase(editor,choice.value)));
    picker.append(field('Caso',choice));
    await drawCase(editor,choice.value);
  }
  lang.addEventListener('change',guard(load));
  role.addEventListener('change',guard(load));
  add(box,field('Idioma',lang),field('Partição',role),summary,picker,editor);
  main.append(box);
  await load();
}
