'use strict';
function percent(value){return value===null||value===undefined?'—':num(value*100,1)+'%';}
async function startSupervised(protocol){const run=await api('/supervised/experiments',{protocol});state.runId=run.id;await refresh();await view('runs');notify('Retrato congelado. Você pode continuar revisando durante o processamento.');}
function supervisedSetup(main){
  const eligible=state.cases.filter(c=>!c.discarded&&c.review&&!c.criteria_check&&['equivalente','parcial','diferente'].includes(c.review.verdict));
  const card=panel('Experimento supervisionado');
  add(card,n('p',`${eligible.length} casos disponíveis para um retrato de treinamento e avaliação. As novas revisões poderão continuar em paralelo.`),
    note('Três divisões por famílias de frases. Cada caso é previsto por um modelo que não foi treinado com sua família. A votação exige dois votos iguais entre regras, logística e Gemma teacher-v6.'),
    actions(button('Criar e executar experimento',()=>startSupervised('supervised-v1'),'secondary'),button('Executar pesos e variantes',()=>startSupervised('weights-v2'))),
    note('Pesos e variantes: compara alternativas fixas de peso 1,5, validação interna por famílias e prioridade às variantes cadastradas. Não altera os pesos do Gemma. Novos candidatos aguardam sua revisão.'),
    detail('Como funciona a avaliação',n('p','Usa somente casos revisados, ativos e sem critério pendente. Incerto não é uma classe de treinamento nesta etapa. Os pareceres históricos são preservados.'),n('p','Os resultados anteriores do Gemma são reutilizados apenas para a mesma entrada e versão. Não há nova inferência silenciosa. A rejeição binária de StudyRules não comprova diferença de sentido.')));
  main.append(card);
}

function supervisedRunInfo(card,run){
  const snapshot=run.manifest.snapshot;
  if(run.manifest.config.weighting)add(card,note('weights-v2 · os pesos das falhas vêm de divisões internas inteiramente contidas no treinamento externo. Nenhum caso avaliado determina seu próprio peso.'));
  add(card,n('p',`${run.cases.length} casos no retrato · ${snapshot.folds.length} divisões · ${snapshot.excluded.length} casos excluídos.`),
    note('Regressão logística: previsão fora do treinamento. Votação: decisão experimental, separada de nota ou saldo.'),
    detail('Famílias, divisões e exclusões',n('pre',JSON.stringify({folds:snapshot.folds,families:snapshot.families,excluded:snapshot.excluded},null,2))));
  if(run.snapshot_updates?.changed_case_ids.length)add(card,note(`Revisões ou versões alteradas depois do retrato: ${run.snapshot_updates.changed_case_ids.join(', ')}. Crie outro experimento para considerá-las.`,true));
}

function supervisedReport(card,report){
  const label=e=>report.evaluator_names[e]||e;
  const snap=report.manifest.snapshot;
  if(report.manifest.config.weighting)add(card,note('weights-v2 · três alternativas logísticas pré-definidas, sem seleção automática de vencedor. Pesos individuais 1,5 com balanceamento de classes fixado antes dos multiplicadores. Comparação na coorte desta rodada.'));
  add(card,n('p',`${report.summary.logistic.cohort_count} casos elegíveis · ${report.common_case_ids.length} no recorte comum · ${report.excluded.length} excluídos do treinamento.`),
    note('As revisões deste relatório são as do retrato de treinamento. Novas revisões entram somente em outro experimento. O conjunto continua sendo de desenvolvimento.'),
    note('A rejeição das regras significa ausência de correspondência binária, não comprovação de diferença semântica. Probabilidades da logística são estimativas não calibradas.'));
  if(report.run_status!=='completed')card.append(note('Relatório parcial: '+(statuses[report.run_status]||report.run_status)+'. A conclusão de avanço fica pendente.',true));
  const scope=select([['all','Coorte inteira'],['common','Mesmo recorte compatível para todos']],'all');scope.setAttribute('aria-label',benchText('Recorte supervisionado'));
  const category=select([['all','Todas as categorias'],...Object.keys(report.by_category).map(v=>[v,v])],'all');category.setAttribute('aria-label',benchText('Categoria supervisionada'));
  const summary=n('div'),classes=n('div'),matrix=n('div');
  function draw(){
    summary.replaceChildren();classes.replaceChildren();matrix.replaceChildren();
    const data=scope.value==='common'?(category.value==='all'?report.common_summary:report.common_by_category[category.value]):(category.value==='all'?report.summary:report.by_category[category.value]);
    const {wrap,body}=table(['Avaliador','Decisões / coorte','Cobertura','Corretas / coorte','Concordância nas decisões','Aceites indevidos','Rejeições indevidas','F1 macro']);
    const ct=table(['Avaliador','Classe','Casos humanos','Precisão','Recall na coorte','F1']);
    for(const [e,m]of Object.entries(data)){
      const row=n('tr');[label(e),`${m.ok} / ${m.cohort_count}`,percent(m.coverage),`${m.cohort_correct} / ${m.cohort_count} · ${percent(m.cohort_accuracy)}`,percent(m.agreement),m.comparable?m.false_accepts:'—',m.comparable?m.false_rejects:'—',num(m.macro_f1,3)].forEach(v=>row.append(n('td',v)));body.append(row);
      summary.append(note(`${label(e)}: ${m.abstained} abstenções, ${m.unavailable} indisponíveis, ${m.technical_failures} falhas técnicas e ${m.pending} aguardando e ${m.uncertain??0} incertos.`));
      for(const [value,p]of Object.entries(m.per_class)){const r=n('tr');[label(e),verdicts[value],p.support,percent(p.precision),percent(p.recall),num(p.f1,3)].forEach(v=>r.append(n('td',v)));ct.body.append(r);}
      matrix.append(detail(label(e),n('pre',JSON.stringify(m.decision_matrix,null,2))));
    }
    summary.prepend(wrap);classes.append(ct.wrap);
  }
  scope.addEventListener('change',()=>{draw();results();});category.addEventListener('change',()=>{draw();results();});
  add(card,actions(field('Recorte das métricas',scope),field('Categoria',category)),summary,
    note('Concordância considera decisões válidas. Corretas/coorte usa todos os casos do recorte; abstenção, falha e indisponibilidade não contam como acerto. O recall por classe também usa todos os casos humanos dessa classe.'),
    detail('Precisão, recall e F1 por classe',classes),detail('Matriz da coorte e resultados sem decisão',matrix));draw();
  const advance=panel('Critério exploratório de avanço');
  const messages={fewer_false_rejects:'Menos rejeições indevidas no recorte comum',no_more_false_accepts:'Sem aumento de aceites indevidos no recorte comum',no_lower_cohort_accuracy:'Sem redução de corretas sobre a coorte inteira'};
  for(const [e,result]of Object.entries(report.advance)){add(advance,n('h3',label(e)),pill(result.promising?'Critério atingido':'Critério não atingido',result.promising?'success':'pending'));for(const [k,v]of Object.entries(result.checks))advance.append(n('p',(v?'✓ ':'○ ')+messages[k]));advance.append(note(result.note));}
  card.append(advance);
  const timing=table(['Avaliador','Latência mediana','Latência p95']);for(const [e,m]of Object.entries(report.summary)){const row=n('tr');[label(e),num(m.median_s,4)+' s',num(m.p95_s,4)+' s'].forEach(v=>row.append(n('td',v)));timing.body.append(row);}card.append(detail('Latência por avaliador',note('As latências do Gemma são as registradas nas rodadas de origem; o modelo não foi executado novamente.'),timing.wrap));
  const t=report.telemetry;
  if(t.weight_audits)card.append(detail('Pesos e previsões internas por divisão',n('pre',JSON.stringify(t.weight_audits,null,2))));
  add(card,n('p',`Treinamento total: ${num(t.training_s,3)} s · Previsões da logística: ${num(t.prediction_s,3)} s · Pico RSS observado: ${num(t.rss_peak_mib,1)} MiB.`,'muted'));
  const filter=select([['all','Todos'],['different','Divergências'],['improved','Melhoras em relação ao Gemma v6'],['regressed','Regressões em relação ao Gemma v6'],['abstained','Abstenções']],'all');filter.setAttribute('aria-label',benchText('Resultados supervisionados'));
  const evaluator=select([['all','Todos os avaliadores'],...Object.entries(report.evaluator_names)],'all');evaluator.setAttribute('aria-label',benchText('Avaliador supervisionado'));
  const tableRows=table(['Caso','Avaliador','Estado','Humano','Obtido','Origem / modelo / votos']);
  function results(){tableRows.body.replaceChildren();for(const r of report.rows){
    if(scope.value==='common'&&!r.common_case)continue;
    if(category.value!=='all'&&r.category!==category.value)continue;
    if(evaluator.value!=='all'&&r.evaluator!==evaluator.value)continue;
    if(filter.value==='different'&&(!r.predicted||r.predicted===r.expected))continue;
    if(['improved','regressed'].includes(filter.value)&&r.transition!==filter.value)continue;
    if(filter.value==='abstained'&&r.status!=='abstained')continue;
    const tr=n('tr');[r.case_id+' · v'+r.version,label(r.evaluator),statuses[r.status]||r.status,verdicts[r.expected],r.predicted?verdicts[r.predicted]:'Sem decisão'].forEach(v=>tr.append(n('td',v)));
    const info=n('td');info.append(n('p',r.explanation||''));if(r.prediction_scope==='out_of_fold')info.append(n('strong','Fora do treinamento · divisão '+r.details.fold_id));if(Object.keys(r.details).length)info.append(detail('Modelo e dados técnicos',n('pre',JSON.stringify(r.details,null,2))));if(r.common_case)info.append(n('small',transitions[r.transition]||''));tr.append(info);tableRows.body.append(tr);
  }}
  filter.addEventListener('change',results);evaluator.addEventListener('change',results);results();
  add(card,detail('Resultados supervisionados por caso',actions(field('Exibir',filter),field('Avaliador',evaluator)),tableRows.wrap),
    detail('Retrato, fontes e artefatos',n('pre',JSON.stringify({config:report.manifest.config,source_sha256:report.manifest.source_sha256,dependencies:report.manifest.dependencies,cohort_sha256:snap.cohort_sha256,review_sha256:report.review_sha256,folds:snap.folds,sources:Object.fromEntries(Object.entries(snap.sources).map(([k,v])=>[k,v?.run_id])),artifacts:t.artifacts,excluded:report.excluded},null,2))));
}
