// Inspect every illustrated state, local assets, text contrast and narrow/large-type layouts.
const assert=require('node:assert/strict');
const {chromium}=require('playwright');
const {pathToFileURL}=require('node:url');
const fs=require('node:fs');const path=require('node:path');
const root=path.resolve(__dirname,'..');
const views=['Dashboard','Login · futuro','Trilha','Questão e correção','Perfil','Ranking · futuro','Restrição','Prévia Anki'];
(async()=>{
 const browser=await chromium.launch({headless:true});
 const report={date:'2026-11-03',engine:'Chromium / Playwright',states:[],layout:[],contrast:[],errors:[],missingImages:[],missingLinks:[]};
 try{
  const page=await browser.newPage({viewport:{width:1440,height:1100}});
  page.setDefaultTimeout(5000);
  page.on('pageerror',e=>report.errors.push(e.message));
  await page.goto(pathToFileURL(path.join(root,'index.html')).href);
  await page.evaluate(()=>document.fonts.ready);
  report.missingLinks=await page.locator('a[href]').evaluateAll(links=>links.map(a=>a.getAttribute('href')).filter(h=>!h.startsWith('#')&&!/^https?:/.test(h)));
  report.missingLinks=report.missingLinks.filter(link=>!fs.existsSync(path.join(root,link.split('#')[0])));
  const contrast=async(label)=>{
   const failures=await page.evaluate(()=>{
    const rgba=v=>(v.match(/[\d.]+/g)||[]).map(Number);
    const blend=(a,b)=>[0,1,2].map(i=>a[i]*(a[3]??1)+b[i]*(1-(a[3]??1)));
    const luminance=rgb=>rgb.slice(0,3).map(v=>v/255).map(v=>v<=.04045?v/12.92:((v+.055)/1.055)**2.4).reduce((v,n,i)=>v+n*[.2126,.7152,.0722][i],0);
    const backgrounds=el=>{let stack=[];for(let n=el;n;n=n.parentElement)stack.unshift(rgba(getComputedStyle(n).backgroundColor));return stack.reduce((base,c)=>blend(c,base),[255,255,255]);};
    const elements=[...document.querySelectorAll('#phone *')].filter(el=>[...el.childNodes].some(n=>n.nodeType===3&&n.textContent.trim())&&el.getClientRects().length&&!el.closest('button:disabled,[aria-hidden=true],.statusbar'));
    return elements.flatMap(el=>{const style=getComputedStyle(el);if(style.display==='none'||style.visibility==='hidden'||Number(style.opacity)<1)return[];
      const bg=backgrounds(el),fg=blend(rgba(style.color),bg),l1=luminance(fg),l2=luminance(bg),ratio=(Math.max(l1,l2)+.05)/(Math.min(l1,l2)+.05);
      const large=parseFloat(style.fontSize)>=24||(parseFloat(style.fontSize)>=18.667&&Number(style.fontWeight)>=700),minimum=large?3:4.5;
      return ratio+.01<minimum?[{text:el.textContent.trim().slice(0,90),ratio:Number(ratio.toFixed(3)),minimum,color:style.color,background:bg}]:[];
    });
   });
   report.contrast.push(...failures.map(f=>({view:label,...f})));
  };
  for(const label of views){
   await page.locator('#screen-picker').getByRole('button',{name:label,exact:true}).click();
   const variants=await page.locator('#view-state option').evaluateAll(items=>items.map(el=>({value:el.value,label:el.textContent})));
   for(const variant of variants){
    await page.getByLabel('Estado da tela').selectOption(variant.value);
    assert.ok(await page.locator('#phone h2').count(),label+' '+variant.value);
    const overflow=await page.locator('#phone .app-content').evaluate(el=>el.scrollWidth>el.clientWidth+1);
    report.states.push({view:label,state:variant.value,overflow});
    await contrast(label+' / '+variant.value);
   }
  }
  for(const [summary,button,label] of [
    ['Começar sem entregar o controle','Explorar onboarding','Configuração guiada'],
    ['Pessoa, preferências e tempo','Explorar modos de tempo','Controle de tempo']
  ]){
   await page.getByText(summary,{exact:true}).click();
   await page.getByRole('button',{name:new RegExp('^'+button)}).click();
   const variants=await page.locator('#view-state option').evaluateAll(items=>items.map(el=>el.value));
   for(const variant of variants){
    await page.getByLabel('Estado da tela').selectOption(variant);
    report.states.push({view:label,state:variant,overflow:await page.locator('#phone .app-content').evaluate(el=>el.scrollWidth>el.clientWidth+1)});
    await contrast(label+' / '+variant);
   }
  }
  await page.locator('#screen-picker').getByRole('button',{name:'Questão e correção',exact:true}).click();
  for(const format of ['choice','gap','typed','listening','speech','flashcard']){
   await page.getByLabel('Formato da atividade').selectOption(format);
   for(const variant of ['initial','correct','wrong']){
    await page.getByLabel('Estado da tela').selectOption(variant);
    report.states.push({view:'Formato '+format,state:variant,overflow:await page.locator('#phone .app-content').evaluate(el=>el.scrollWidth>el.clientWidth+1)});
    await contrast(format+' / '+variant);
   }
  }
  await page.setViewportSize({width:360,height:800});
  await page.getByLabel('Texto ampliado (200%)').check();
  await page.emulateMedia({reducedMotion:'reduce'});
  for(const label of views){
   await page.locator('#screen-picker').getByRole('button',{name:label,exact:true}).click();
   report.layout.push({view:label,width:360,fontScale:2,overflow:await page.evaluate(()=>({page:document.documentElement.scrollWidth>innerWidth+1,phone:document.querySelector('#phone .app-content').scrollWidth>document.querySelector('#phone .app-content').clientWidth+1}))});
  }
  await page.locator('#screen-picker').getByRole('button',{name:'Dashboard',exact:true}).click();
  await page.getByLabel('Texto ampliado (200%)').uncheck();
  // A clean local-file load must work with external networking disabled.
  await page.context().setOffline(true);
  await page.reload();
  await page.locator('#phone h2').waitFor();
  await page.locator('img[loading="lazy"]').evaluateAll(images=>images.forEach(img=>{img.loading='eager';}));
  await page.evaluate(()=>Promise.all([...document.images].map(img=>img.decode().catch(()=>{}))));
  report.missingImages=await page.locator('img').evaluateAll(imgs=>imgs.filter(img=>!img.complete||!img.naturalWidth).map(img=>img.getAttribute('src')));
  fs.writeFileSync(path.join(root,'tests','audit-results.json'),JSON.stringify(report,null,2));
  console.log(JSON.stringify({states:report.states.length,layoutCases:report.layout.length,contrastIssues:report.contrast.length,errors:report.errors,missingImages:report.missingImages,missingLinks:report.missingLinks,overflow:report.states.filter(s=>s.overflow),largeTypeOverflow:report.layout.filter(l=>Object.values(l.overflow).some(Boolean))},null,2));
  assert.deepEqual(report.errors,[],'JavaScript errors');
  assert.deepEqual(report.missingImages,[],'Missing local images');
  assert.deepEqual(report.missingLinks,[],'Missing local document links');
  assert.equal(report.states.some(s=>s.overflow),false,'State content overflows');
  assert.equal(report.layout.some(l=>Object.values(l.overflow).some(Boolean)),false,'Narrow large-type overflow');
  assert.equal(report.contrast.length,0,'Text contrast issues; see audit-results.json');
 }finally{await browser.close();}
})().catch(e=>{console.error(e);process.exitCode=1;});
