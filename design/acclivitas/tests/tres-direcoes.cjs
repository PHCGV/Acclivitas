// Run with Playwright available through NODE_PATH. The prototype runs from file://.
const { test, before, after } = require('node:test');
const assert = require('node:assert/strict');
const { chromium } = require('playwright');
const { resolve } = require('node:path');
const { pathToFileURL } = require('node:url');

const url = pathToFileURL(resolve(__dirname, '../previews/tres-direcoes/index.html'));
const directions = ['conservative','middle','extreme'];
let browser;
before(async () => { browser = await chromium.launch({headless:true, executablePath:process.env.ACCLIVITAS_TEST_BROWSER || undefined}); });
after(async () => { await browser?.close(); });

async function fixture(t,direction,scenario='daily',options={}) {
  const ctx=await browser.newContext({viewport:{width:390,height:844},offline:true,reducedMotion:'reduce',...options.context});
  t.after(() => ctx.close());
  const page=await ctx.newPage();
  page.setDefaultTimeout(5000);
  const errors=[];
  const network=[];
  page.on('pageerror',e=>errors.push(e.message));
  page.on('request',request=>{
    if (/^https?:/.test(request.url())) network.push(request.url());
  });
  const params=new URLSearchParams({direcao:direction,cenario:scenario});
  if (!options.viewer) params.set('embed','1');
  await page.goto(`${url.href}?${params}`);
  t.after(()=>{
    assert.deepEqual(errors,[]);
    assert.deepEqual(network,[]);
  });
  return page;
}

const app = page => page.locator('.device');
const btn = (page,name) => app(page).getByRole('button',{name,exact:true});
const tap = async (page,name) => btn(page,name).click();
const heading = (page,name) => app(page).getByRole('heading',{name,exact:true}).waitFor();
const byAction = (page,key) => app(page).locator(`[data-action="${key}"]`);

for (const direction of directions) for (const [code,name] of [['ja','Japonês'],['ko','Coreano']]) {
  test(`${direction}: ${name} abre A1–B2, conclui lição e preserva o progresso do outro idioma`,async t=>{
    const page=await fixture(t,direction);
    await app(page).getByRole('button',{name:/Inglês · A1|Inglês A1/}).click();
    await tap(page,name);
    await tap(page,'B2');
    await tap(page,'Ver trilha');
    assert.equal(await app(page).locator('.unit-card').count(),24);
    await app(page).getByRole('button',{name:new RegExp(`${name} · B2|${name} B2`)}).click();
    await tap(page,'A1');
    await tap(page,'Ver trilha');
    assert.equal(await app(page).locator('.unit-card').count(),12);
    await tap(page,'Continuar lição');
    await tap(page,'Só estudar');
    const items=await page.evaluate(code=>COURSES[code].levels.A1[0].lessons[0],code);
    for (let i=0;i<items.length;i++) {
      const q=items[i];
      if (q.options) {
        if (q.kind==='LISTEN') {
          await tap(page,'Usar versão escrita');
          await app(page).getByText(q.speakText,{exact:true}).waitFor();
          assert.equal(await btn(page,'Ouvir áudio').count(),0);
        }
        await tap(page,q.options[q.correctIndex]);
      } else {
        const answer=app(page).getByLabel('Sua resposta',{exact:true});
        assert.equal(await answer.getAttribute('maxlength'),'400');
        assert.equal(await answer.getAttribute('lang'),q.locale);
        // Exercita composição canônica do hangul e pontuação final japonesa sem alterar partículas.
        const typed=q.accepted[0].normalize(code==='ko'?'NFD':'NFKC')+'。';
        await answer.fill(typed);
      }
      await tap(page,'Conferir');
      await app(page).getByRole('region',{name:'Correção'}).getByText('Correto',{exact:true}).waitFor();
      await tap(page,i===4?'Ver resultado':'Próxima questão');
    }
    assert.equal(await app(page).locator('.result-stats strong').innerText(),'5/5');
    await tap(page,'Voltar para Hoje');
    await tap(page,'Perfil');
    const progress=app(page).locator('.language-progress-card').filter({hasText:name});
    await progress.locator('summary').click();
    await progress.getByText('0 de 12 unidades',{exact:true}).first().waitFor();
    assert.equal(await page.evaluate(code=>[...learning().completed].filter(id=>id.startsWith(code+'-')).length,code),1);
    const other=code==='ja'?'ko':'ja';
    assert.equal(await page.evaluate(code=>[...learning().completed].filter(id=>id.startsWith(code+'-')).length,other),0);
    await page.evaluate(()=>{
      if(normalize('は','ja-JP')===normalize('が','ja-JP')) throw Error('Partícula japonesa foi ignorada');
      if(normalize('한국 어','ko-KR')===normalize('한국어','ko-KR')) throw Error('Espaço coreano foi ignorado');
    });
    const images=await app(page).locator('.language-flag').evaluateAll(nodes=>nodes.map(img=>({ok:img.complete&&img.naturalWidth>0,src:img.getAttribute('src')})));
    assert.ok(images.every(img=>img.ok),JSON.stringify(images));
  });
}

async function lesson(page,{earn=true,equivalent=false,badLast=false}={}) {
  await tap(page,earn?'Ganhar tempo':'Só estudar');
  const fixture = await page.evaluate(() => COURSES.en.levels.A1[0].lessons[0]);
  for (let i=0;i<fixture.length;i++) {
    const q=fixture[i];
    if (['CHOICE','LISTEN'].includes(q.kind)) {
      if (q.kind==='LISTEN') {
        await tap(page,'Ler transcrição');
        await app(page).getByText(q.speakText,{exact:true}).waitFor();
      }
      await tap(page,q.options[q.correctIndex]);
    } else if(q.kind==='GAP') {
      await tap(page,q.accepted[0]);
    } else {
      const answer = equivalent && i===3 ? 'Hi, my name is Sam.' : badLast && i===4 ? 'Resposta fora do contexto' : q.accepted[0];
      await app(page).getByLabel('Sua resposta',{exact:true}).fill(answer);
    }
    await tap(page,'Conferir');
    await app(page).locator('.feedback').waitFor();
    if (equivalent && i===3) assert.equal(await app(page).locator('.feedback strong').innerText(),'Equivalente');
    if (badLast && i===4) assert.equal(await app(page).locator('.feedback strong').innerText(),'Incorreto');
    await tap(page,i===fixture.length-1?'Ver resultado':'Próxima questão');
  }
}

for (const direction of directions) {
  test(`${direction}: sessão, correção, resultado e histórico com bônus único`,async t=>{
    const page=await fixture(t,direction);
    await tap(page,'Continuar lição');
    await lesson(page,{equivalent:true,badLast:true});
    await heading(page,'Sessão concluída');
    await app(page).getByText('+30 s para redes',{exact:true}).waitFor();
    assert.equal(await app(page).locator('.result-stats strong').innerText(),'4/5');
    await tap(page,'Ver respostas');
    assert.equal(await app(page).locator('.record-list li').count(),5);
    await tap(page,'Voltar');
    await tap(page,'Voltar para Hoje');
    await app(page).getByRole('button',{name:/Redes 01:30/}).click();
    assert.equal(await app(page).locator('.balance-number').innerText(),'01:30');
    await app(page).getByText('1/6 bônus',{exact:true}).waitFor();
    await tap(page,'Perfil');
    await tap(page,'Histórico');
    assert.equal(await app(page).locator('.link-row').count(),1);
  });

  test(`${direction}: consentimento, conexão e estados do controle`,async t=>{
    const page=await fixture(t,direction,'new');
    await heading(page,'Acclivitas');
    await tap(page,'Configurar controle');
    await tap(page,'Entendi');
    await tap(page,'Escolher aplicativos');
    await app(page).getByRole('checkbox',{name:/Instagram/}).check();
    await tap(page,'Concluir');
    await tap(page,'Simular configurações do Android');
    await tap(page,'Simular autorização');
    await app(page).getByText('Aguardando conexão',{exact:true}).waitFor();
    await tap(page,'Verificar conexão');
    await tap(page,'Ativar controle');
    await app(page).getByText('Ativo',{exact:true}).waitFor();
    await tap(page,'Pausar controle');
    await app(page).getByText('Pausado',{exact:true}).waitFor();
    await tap(page,'Normal');
    assert.equal(await app(page).locator('.balance-number').innerText(),'30:00');
    await app(page).getByRole('button',{name:/Horário de foco/}).click();
    await app(page).getByLabel('Ativar foco').check();
    await app(page).getByLabel('Início').fill('18:00');
    await app(page).getByLabel('Fim').fill('18:00');
    await tap(page,'Salvar foco');
    await app(page).getByRole('alert').filter({hasText:/diferentes/}).waitFor();
    await app(page).getByLabel('Fim').fill('18:30');
    await tap(page,'Salvar foco');
    await tap(page,'Ativar controle');
    await tap(page,'Instagram');
    await heading(page,'Foco ativo');
  });

  test(`${direction}: catálogo, falha, recuperação e autoavaliação`,async t=>{
    const page=await fixture(t,direction);
    await tap(page,'Baralhos');
    await app(page).getByText('Seu primeiro baralho',{exact:true}).waitFor();
    await tap(page,'Explorar AnkiWeb');
    await app(page).getByLabel('Buscar baralho').fill('viagem');
    assert.equal(await app(page).locator('.catalog-entry').count(),1);
    await tap(page,'Testar falha de download');
    await app(page).getByText('Falha no download',{exact:true}).waitFor();
    await tap(page,'Tentar novamente');
    await app(page).getByRole('group',{name:'Como quer estudar?'}).waitFor();
    assert.equal(await btn(page,'Importar').isDisabled(),true);
    await app(page).getByLabel('Autoavaliação',{exact:true}).check();
    await tap(page,'Importar');
    await app(page).getByRole('button',{name:/Inglês do dia a dia/}).click();
    await tap(page,'Estudar baralho');
    await tap(page,'Só estudar');
    assert.equal(await btn(page,'Lembrei').count(),0);
    for(let i=0;i<5;i++) {
      await tap(page,'Revelar verso');
      await tap(page,'Lembrei');
      await tap(page,i===4?'Ver resultado':'Próxima questão');
    }
    await app(page).getByText('Sessão sem bônus',{exact:true}).waitFor();
    await app(page).getByText('lembrados',{exact:true}).waitFor();
  });
}

test('troca de direção conserva resposta, tema e posição durante a lição',async t=>{
  const page=await fixture(t,'middle','daily',{viewer:true,context:{viewport:{width:1280,height:900}}});
  await tap(page,'Continuar lição');
  await tap(page,'Só estudar');
  await tap(page,'Maya');
  await page.getByRole('radio',{name:/Extremista/}).check();
  assert.equal(await btn(page,'Maya').getAttribute('aria-pressed'),'true');
  await tap(page,'Conferir');
  await app(page).getByRole('region',{name:'Correção'}).getByText('Correto',{exact:true}).waitFor();
  await page.getByRole('button',{name:'Modo escuro'}).click();
  assert.equal(await app(page).getAttribute('data-theme'),'dark');
  await page.getByRole('radio',{name:/Conservadora/}).check();
  assert.equal(await byAction(page,'next').count(),1);
  await tap(page,'Próxima questão');
  await tap(page,'Pausar lição');
  await tap(page,'Retomar lição');
  await heading(page,'Inglês · 2/5');
});

test('teto bloqueia bônus e saldo esgotado permite retornar após a sessão',async t=>{
  const capped=await fixture(t,'middle','cap');
  await tap(capped,'Continuar lição');
  assert.equal(await btn(capped,'Ganhar tempo').isDisabled(),true);
  await tap(capped,'Só estudar');
  await heading(capped,'Inglês · 1/5');
  const empty=await fixture(t,'extreme','empty-balance');
  await heading(empty,'Saldo esgotado');
  await tap(empty,'Continuar lição');
  await lesson(empty);
  await tap(empty,'Voltar ao Instagram');
  await app(empty).getByText('Rede simulada',{exact:true}).waitFor();
});

test('microfone indisponível apresenta alternativa escrita e microfone permitido simula transcrição',async t=>{
  const noMic=await fixture(t,'middle','microphone');
  await tap(noMic,'Continuar lição');
  await app(noMic).getByText('Microfone indisponível. Use a versão escrita.',{exact:true}).waitFor();
  await lesson(noMic,{earn:false});
  const mic=await fixture(t,'middle');
  await tap(mic,'Continuar lição');
  await tap(mic,'Habilitar microfone');
  await tap(mic,'Permitir na demonstração');
  await tap(mic,'Só estudar');
  const first=await mic.evaluate(()=>COURSES.en.levels.A1[0].lessons[0]);
  for(const q of first.slice(0,4)) {
    if(q.options?.length) await tap(mic,q.options[q.correctIndex]);
    else if(q.kind==='GAP') await tap(mic,q.accepted[0]);
    else await app(mic).getByLabel('Sua resposta',{exact:true}).fill(q.accepted[0]);
    await tap(mic,'Conferir');
    await tap(mic,'Próxima questão');
  }
  await tap(mic,'Simular gravação');
  await tap(mic,'Pausar lição');
  await tap(mic,'Retomar lição');
  await tap(mic,'Simular gravação');
  await btn(mic,'Gravar novamente').waitFor();
  assert.equal(await app(mic).getByLabel('Transcrição',{exact:true}).inputValue(),first[4].reference);
  await tap(mic,'Conferir');
  await app(mic).getByRole('region',{name:'Correção'}).getByText('Correto',{exact:true}).waitFor();
});

test('sete idiomas, modo escuro, teclado e conteúdo a 200% em telas de 360 a 430 px',async t=>{
  for(const [i,direction] of directions.entries()) {
    const page=await fixture(t,direction,'daily',{context:{viewport:{width:[360,390,430][i],height:844}}});
    await page.evaluate(()=>{document.documentElement.style.fontSize='200%';});
    await app(page).getByRole('button',{name:/Inglês · A1|Inglês A1/}).click();
    assert.equal(await app(page).locator('.language-option').count(),7);
    await tap(page,'Francês');
    await tap(page,'B2');
    await tap(page,'Ver trilha');
    await heading(page,'Trilha');
    assert.equal(await app(page).getByRole('button',{name:/Francês · B2/}).count(),1);
    assert.equal(await page.locator('#screen').evaluate(node=>node.scrollWidth-node.clientWidth),0);
    await tap(page,'Perfil');
    await tap(page,'Aparência e sons');
    await tap(page,'Escuro');
    assert.equal(await app(page).getAttribute('data-theme'),'dark');
    await page.keyboard.press('Tab');
    assert.equal(await page.evaluate(()=>document.activeElement.matches('button, input, summary, textarea')),true);
    assert.equal(await page.evaluate(()=>matchMedia('(prefers-reduced-motion: reduce)').matches),true);
  }
});

test('painel offline permite comparar as capturas e as 12 reduções de texto',async t=>{
  const page=await fixture(t,'middle');
  await page.goto(new URL('comparacao.html',url).href);
  const images = page.locator('.compare-grid img');
  assert.equal(await images.count(),3);
  await page.getByLabel('Tela',{exact:true}).selectOption('correcao');
  assert.equal(await page.locator('.comparison-baseline').isHidden(),true);
  for (const direction of directions) {
    await page.locator(`[data-look="${direction}"] img`).evaluate(image=>image.decode());
    assert.equal(await page.locator(`[data-look="${direction}"] img`).getAttribute('src'),`capturas/${direction}-correcao.png`);
  }
  await page.getByLabel('Tela',{exact:true}).selectOption('sessao');
  await page.getByText('Ver a tela Android usada como referência',{exact:true}).click();
  await page.locator('.comparison-baseline img').evaluate(image=>image.decode());
  assert.equal(await page.locator('.copy-table td strong').count(),12);
  const counts=await page.evaluate(()=>MEDIDAS);
  for (const row of Object.values(counts)) {
    for (const key of directions) assert.ok(row[key].palavras <= row.antes*.7);
  }
  await page.getByRole('link',{name:/Experimentar Extremista/}).click();
  assert.equal(await app(page).getAttribute('data-direction'),'extreme');
});

test('controles externos em celular a 200% e movimento reduzido usam poses estáticas',async t=>{
  const page=await fixture(t,'middle','daily',{viewer:true,context:{viewport:{width:360,height:844},reducedMotion:'no-preference'}});
  assert.match(await page.locator('.hero-art img').getAttribute('src'),/guide\.webp$/);
  await page.getByRole('button',{name:'Reduzir movimento',exact:true}).click();
  assert.match(await page.locator('.hero-art img').getAttribute('src'),/guide-still\.webp$/);
  await page.evaluate(()=>{document.documentElement.style.fontSize='200%';});
  assert.equal(await page.evaluate(()=>document.documentElement.scrollWidth),360);
  await page.keyboard.press('Tab');
  assert.equal(await page.evaluate(()=>document.activeElement.matches('button, input, summary, select')),true);
});

test('editor conserva personalização salva e espelha as duas reações',async t=>{
  const page=await fixture(t,'middle');
  await tap(page,'Perfil');
  await tap(page,'Editar');
  await app(page).getByLabel('Nome',{exact:true}).fill('Marina');
  await tap(page,'Joinha');
  await tap(page,'Violeta');
  await tap(page,'Pulseira');
  await tap(page,'Mão esquerda');
  const preview = app(page).locator('.avatar-preview .avatar-disc');
  assert.equal(await preview.getAttribute('data-pose'),'correct');
  assert.equal(await preview.getAttribute('data-accessory'),'bracelet');
  assert.equal(await preview.getAttribute('data-hand'),'left');
  assert.match(await preview.locator('img').getAttribute('style'),/118deg/);
  await tap(page,'Salvar perfil');
  await heading(page,'Marina');
  await tap(page,'Editar');
  await tap(page,'Mão direita');
  await tap(page,'Voltar');
  assert.equal(await app(page).locator('.profile-card .avatar-disc').getAttribute('data-hand'),'left');
  await tap(page,'Hoje');
  assert.equal(await app(page).locator('.home-avatar .avatar-disc').getAttribute('data-hand'),'left');
  await tap(page,'Continuar lição');
  await tap(page,'Só estudar');
  await tap(page,'Maya');
  await tap(page,'Conferir');
  const reaction = app(page).locator('.feedback img');
  assert.equal(await reaction.getAttribute('data-hand'),'left');
  assert.match(await reaction.getAttribute('src'),/correct-still/);
  await tap(page,'Próxima questão');
  const wrong = await page.evaluate(()=>app.attempt.items[1].options.find((_,i)=>i!==app.attempt.items[1].correctIndex));
  await tap(page,wrong);
  await tap(page,'Conferir');
  assert.equal(await reaction.getAttribute('data-hand'),'left');
  assert.match(await reaction.getAttribute('src'),/error-still/);
});

test('lista simulada filtra por nome e usa ícones locais e a inicial de reserva',async t=>{
  const page=await fixture(t,'middle','new');
  await tap(page,'Configurar controle');
  await tap(page,'Escolher aplicativos');
  await app(page).getByText('Lista simulada',{exact:true}).waitFor();
  const picker = app(page).getByLabel('Buscar aplicativo',{exact:true});
  const images = app(page).locator('.app-badge img');
  assert.equal(await images.count(),4);
  await images.evaluateAll(items=>Promise.all(items.map(image=>image.decode())));
  assert.equal(await app(page).locator('.app-badge').last().innerText(),'C');
  await picker.fill('reddit');
  assert.equal(await images.count(),1);
  await app(page).getByRole('checkbox',{name:'Reddit',exact:true}).check();
  await picker.fill('');
  assert.equal(await app(page).getByRole('checkbox',{name:'Reddit',exact:true}).isChecked(),true);
  assert.equal(await app(page).getByRole('checkbox',{name:'Instagram',exact:true}).isChecked(),false);
});

test('checkpoint avança o perfil na trilha e no modo em que foi concluído',async t=>{
  const page=await fixture(t,'middle');
  await tap(page,'Continuar lição');
  for (let session=0; session<5; session++) {
    await tap(page,'Só estudar');
    const items = await page.evaluate(()=>app.attempt.items);
    for (const [index,q] of items.entries()) {
      if (q.options?.length) await tap(page,q.options[q.correctIndex]);
      else await app(page).getByLabel('Sua resposta',{exact:true}).fill(q.accepted[0]);
      await tap(page,'Conferir');
      await tap(page,index===4?'Ver resultado':'Próxima questão');
    }
    await tap(page,session===4?'Voltar para Hoje':'Outra lição');
  }
  await tap(page,'Perfil');
  const english = app(page).locator('.language-progress-card').filter({hasText:'Trilha por competências'});
  await english.getByText('Trilha por competências · 1 de 8 unidades',{exact:true}).waitFor();
  await english.getByText('Curso anterior — A1/A2 · 0 de 4 unidades',{exact:true}).waitFor();
  await english.locator('summary').click();
  await english.getByText('1 de 2 unidades',{exact:true}).waitFor();
  assert.equal(await app(page).locator('.language-progress-card .language-flag').count(),7);
  await tap(page,'Hoje');
  await app(page).getByRole('button',{name:/Redes 01:00/}).click();
  await tap(page,'Normal');
  await tap(page,'Perfil');
  await english.getByText('Trilha por competências · 0 de 8 unidades',{exact:true}).waitFor();
  await tap(page,'Hoje');
  await tap(page,'Inglês · A1');
  await tap(page,'Curso anterior — A1/A2');
  await tap(page,'Ver trilha');
  await app(page).getByText('Saudações e apresentação',{exact:true}).waitFor();
});
