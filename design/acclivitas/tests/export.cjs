// Export the actual HTML mockups at native scale. No external requests are needed.
const { chromium } = require('playwright');
const { pathToFileURL } = require('node:url');
const path = require('node:path');
const fs = require('node:fs');
const root=path.resolve(__dirname,'..');
const views=[['home','Dashboard'],['login','Login · futuro'],['trail','Trilha'],['exercise','Questão e correção'],['profile','Perfil'],['ranking','Ranking · futuro'],['restriction','Restrição'],['import','Prévia Anki']];
(async()=>{
  const browser=await chromium.launch({headless:true});
  try{
    const page=await browser.newPage({viewport:{width:1440,height:1150},deviceScaleFactor:1});
    const capture=await browser.newPage({viewport:{width:412,height:915},deviceScaleFactor:1});
    await capture.goto(pathToFileURL(path.join(root,'index.html')).href);
    const capturePhone=async filename=>{
      const markup=await page.locator('#phone').evaluate(el=>el.outerHTML);
      await capture.setContent(`<!doctype html><html lang="pt-BR"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><base href="${pathToFileURL(root+path.sep).href}"><link rel="stylesheet" href="tokens.css"><link rel="stylesheet" href="styles.css"><style>body{margin:0;width:412px;height:915px;overflow:hidden}.phone{width:412px;height:915px;border-radius:32px;box-shadow:none}</style></head><body class="reduce-motion">${markup}</body></html>`);
      await capture.evaluate(()=>document.fonts.ready);
      await capture.screenshot({path:path.join(root,'previews',filename)});
    };
    await page.goto(pathToFileURL(path.join(root,'index.html')).href);
    await page.evaluate(()=>document.fonts.ready);
    for(const [id,label] of views){
      await page.getByLabel('Versão do produto').selectOption(['login','ranking'].includes(id)?'future':'current');
      await page.locator('#screen-picker').getByRole('button',{name:label,exact:true}).click();
      await page.evaluate(()=>document.fonts.ready);
      await capturePhone(id+'.png');
      console.log('export',id);
    }
    await page.getByLabel('Versão do produto').selectOption('current');
    await page.locator('#screen-picker').getByRole('button',{name:'Questão e correção',exact:true}).click();
    for(const variant of ['correct','wrong','last']){
      await page.getByLabel('Estado da tela').selectOption(variant);
      await page.getByLabel('Reduzir movimento',{exact:true}).check();
      await capturePhone('exercise-'+variant+'.png');
    }
    await page.getByLabel('Formato da atividade').selectOption('listening');
    await capturePhone('exercise-listening.png');
    await page.getByLabel('Formato da atividade').selectOption('speech');
    await capturePhone('exercise-speaking.png');
    await page.locator('#phone').getByRole('button',{name:'Simular gravação',exact:true}).click();
    await capturePhone('speech-review.png');
    await page.locator('#screen-picker').getByRole('button',{name:'Trilha',exact:true}).click();
    await page.getByLabel('Estado da tela').selectOption('complete');
    await capturePhone('unit-complete.png');
    fs.writeFileSync(path.join(root,'previews','gestures.html'),`<!doctype html><html lang="pt-BR"><meta charset="utf-8"><title>Acclivitas — gestos de feedback</title><link rel="stylesheet" href="../tokens.css"><style>*{box-sizing:border-box}body{margin:0;padding:48px;background:#F4F7FA;color:#182B3A;font:18px 'Source Sans',sans-serif}h1{font:650 40px Bricolage;margin:0 0 14px;letter-spacing:-1.5px}p{margin:0 0 32px;color:#526778}.grid{display:grid;grid-template-columns:1fr 1fr;gap:32px;max-width:856px;margin:auto}figure{margin:0}img{width:100%;height:auto;border-radius:24px}figcaption{font-size:23px;font-weight:650;margin:16px 0 7px}small{font-size:15px;color:#526778}@media(max-width:600px){body{padding:24px}.grid{grid-template-columns:1fr}h1{font-size:32px}}</style><h1>A mesma mão. Dois gestos.</h1><p>Joinha no acerto. Indicador em sinal de “não” no erro. Sem faixa nas telas.<br>Explicação sempre disponível; animações breves e opcionais. <a href="../index.html#telas">Abrir painel interativo ↗</a></p><main class="grid"><figure><img src="exercise-correct.png" alt="Liva sinaliza acerto com joinha, sem faixa"><figcaption>Acertou? Um joinha.</figcaption><small>Reconhecimento sem interromper o aprendizado.</small></figure><figure><img src="exercise-wrong.png" alt="Liva sinaliza erro com indicador, sem faixa"><figcaption>Errou? Vamos conferir.</figcaption><small>Um limite claro, com orientação tranquila.</small></figure></main></html>`);
    await page.setViewportSize({width:1000,height:1250});
    await page.goto(pathToFileURL(path.join(root,'previews','gestures.html')).href);
    await page.evaluate(()=>document.fonts.ready);
    await page.screenshot({path:path.join(root,'previews','gestures.png'),fullPage:true});
    await page.setViewportSize({width:1440,height:1150});
    fs.writeFileSync(path.join(root,'previews','index.html'),`<!doctype html><html lang="pt-BR"><meta charset="utf-8"><title>Acclivitas — oito telas</title><link rel="stylesheet" href="../tokens.css"><style>*{box-sizing:border-box}body{margin:0;padding:52px;background:#EAF3FA;color:#182B3A;font-family:'Source Sans',sans-serif}header{display:flex;justify-content:space-between;align-items:end;margin-bottom:40px}h1{font:700 44px Bricolage;margin:0;letter-spacing:-2px}p{margin:8px 0 0;font-size:18px}.tag{font-size:13px;color:#526778}.grid{display:grid;grid-template-columns:repeat(4,1fr);gap:32px 28px}figure{margin:0;min-width:0}img{width:100%;height:auto;display:block;border-radius:22px;box-shadow:0 7px 25px #182b3a0d}figcaption{font-size:18px;font-weight:600;margin-top:14px}small{font-size:12px;color:#526778;display:block;font-weight:400;margin-top:4px}a{color:inherit}@media(max-width:800px){body{padding:24px}.grid{grid-template-columns:repeat(2,1fr);gap:24px 16px}h1{font-size:32px}header{display:block}.tag{margin-top:18px}}</style><header><div><h1>Acclivitas<span style="color:#EE1D23">.</span></h1><p>Pausa que vira prática.</p></div><div class="tag">PROPOSTA DE INTERFACE ANDROID · 412 × 915<br>Dados ilustrativos · <a href="../index.html#telas">Abrir painel interativo ↗</a></div></header><main class="grid">${views.map(([id,label],i)=>`<figure><img src="${id}.png" alt="Mockup autoral: ${label}" width="412" height="915"><figcaption>${String(i+1).padStart(2,'0')} / ${label}<small>${['login','ranking'].includes(id)?'CONCEITO FUTURO':'EXPERIÊNCIA LOCAL'}</small></figcaption></figure>`).join('')}</main></html>`);
    await page.goto(pathToFileURL(path.join(root,'previews','index.html')).href);
    await page.evaluate(()=>document.fonts.ready);
    await page.screenshot({path:path.join(root,'previews','overview.png'),fullPage:true});
    await page.goto(pathToFileURL(path.join(root,'index.html')).href);
    await page.evaluate(()=>document.fonts.ready);
    await page.screenshot({path:path.join(root,'previews','presentation.png')});
    const expressions=await page.locator('#expression-picker button').evaluateAll(buttons=>buttons.map(button=>({label:button.textContent.trim(),src:button.querySelector('img').getAttribute('src'),motion:button.dataset.motion,description:button.dataset.description})));
    fs.writeFileSync(path.join(root,'previews','expressions.html'),`<!doctype html><html lang="pt-BR"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Acclivitas — Liva em ação</title><link rel="stylesheet" href="../tokens.css"><link rel="stylesheet" href="../styles.css"><style>body{background:var(--paper);padding:48px}main{max-width:1120px;margin:auto}header{margin-bottom:32px}h1{font-size:44px;margin:10px 0 16px}header p{color:var(--muted);max-width:760px}.pose-grid{display:grid;grid-template-columns:repeat(3,1fr);gap:18px}.pose-card{padding:24px;border:1px solid var(--line);border-radius:20px;background:white;text-align:center}.pose-card button{display:block;min-height:180px;width:100%}.pose-card img{width:145px;height:159px}.pose-card h2{font-size:23px;margin:10px 0}.pose-card p{font-size:15px;color:var(--muted)}.pose-controls{margin:24px 0;display:flex;gap:20px;align-items:center;flex-wrap:wrap}.pose-controls label{display:flex;gap:10px;align-items:center;font-size:15px;min-height:44px}.pose-controls input{width:20px;height:20px;accent-color:var(--blue)}@media(max-width:700px){body{padding:24px}.pose-grid{grid-template-columns:repeat(2,1fr);gap:12px}h1{font-size:34px}.pose-card{padding:16px}.pose-card button{min-height:130px}.pose-card img{width:105px;height:115px}.pose-card h2{font-size:21px}.pose-card p{font-size:14px}}</style></head><body><main><header><p class="eyebrow">ACCLIVITAS · PERSONAGEM NA INTERFACE</p><h1>Um gesto para cada momento.</h1><p>Toque em uma mão para experimentar seu movimento. As poses mudam com a ação, sem faixas ou animações contínuas.</p><div class="pose-controls"><a href="../index.html#expressividade">Abrir painel completo ↗</a><label><input type="checkbox" id="motion-off">Ver gestos sem animação</label></div></header><div class="pose-grid">${expressions.map(pose=>`<article class="pose-card"><button type="button" data-motion="${pose.motion}" aria-label="Experimentar gesto: ${pose.label}"><img src="../${pose.src}" class="liva-character" alt="${pose.label}" width="145" height="159"></button><h2>${pose.label}</h2><p>${pose.description}</p></article>`).join('')}</div></main><script>document.addEventListener('click',event=>{const button=event.target.closest('button[data-motion]');if(!button)return;const old=button.querySelector('img');const next=old.cloneNode();next.className='liva-character '+button.dataset.motion;old.replaceWith(next);});document.getElementById('motion-off').addEventListener('change',event=>document.body.classList.toggle('reduce-motion',event.target.checked));</script></body></html>`);
    await page.getByLabel('Ver gestos sem animação',{exact:true}).check();
    await page.locator('#expression-lab').screenshot({path:path.join(root,'previews','expression-lab.png'),animations:'disabled'});
    await page.setViewportSize({width:360,height:800});
    await page.screenshot({path:path.join(root,'previews','mobile-presentation.png'),fullPage:true});
    await page.setViewportSize({width:1200,height:1100});
    await page.goto(pathToFileURL(path.join(root,'previews','expressions.html')).href);
    await page.evaluate(()=>document.fonts.ready);
    await page.screenshot({path:path.join(root,'previews','expressions.png'),fullPage:true,animations:'disabled'});
    console.log('exported overview and presentation');
  }finally{await browser.close();}
})().catch(error=>{console.error(error);process.exitCode=1;});
