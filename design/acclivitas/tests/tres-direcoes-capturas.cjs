const assert = require('node:assert/strict');
const { writeFile } = require('node:fs/promises');
const { resolve } = require('node:path');
const { pathToFileURL } = require('node:url');
const { chromium } = require('playwright');

const directory = resolve(__dirname, '../previews/tres-direcoes');
const url = pathToFileURL(resolve(directory, 'index.html'));
const width = 390;
const height = 844;
const directions = ['conservative', 'middle', 'extreme'];

// Transcrições das quatro capturas Compose em capturas/antes/.
const baseline = {
  hoje: 'Acclivitas Olá Uma lição para começar Inglês A1 Iniciar contatos e me apresentar Lição 1 escuta fala Continuar lição Seu objetivo 0/1 sessão hoje 0 Sessões hoje 0/7 Dias nesta semana 0 revisões para hoje Praticar vocabulário Histórico e explicações Hoje Idiomas Baralhos Perfil',
  sessao: 'Como quer estudar agora Conquistar tempo Ganhe 30 segundos com 4 resultados positivos em 5 atividades mesmo com saldo O horário de foco continua ativo Contar para o saldo Apenas estudar Registre seu aprendizado e continue no seu ritmo Só estudar Posso falar agora Habilite o microfone ou continue com outras atividades Habilitar microfone Cancelar',
  resultado: 'Sessão concluída Você avançou na prática +00:30 no saldo 5 de 5 +30 segundos conquistados O avanço na trilha é separado do saldo e não representa certificação de proficiência Voltar ao meu saldo Fazer outra lição Ver respostas e explicações',
  redes: 'Acclivitas Configurações Modelo de correção offline incluído O app o prepara na primeira questão elegível Aparência e sons Configuração guiada Modo de controle de tempo Demonstração Normal 60 segundos iniciais Cada aprovação libera 30 segundos até 6 bônus Acesso do Android Acesso desativado o Acclivitas não está restringindo aplicativos Abrir acesso de acessibilidade O acesso é ativado manualmente e pode ser revogado a qualquer momento Hoje Idiomas Baralhos Perfil',
};
const tokenize = text => text.match(/[\p{L}\p{N}]+(?:[-’':/][\p{L}\p{N}]+)*/gu) || [];

function visibleWords() {
  const words = [];
  const split = /[\p{L}\p{N}]+(?:[-’':/][\p{L}\p{N}]+)*/gu;
  for (const root of document.querySelectorAll('#screen,#app-nav')) {
    if (root.hidden) continue;
    const frame = root.getBoundingClientRect();
    const walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT);
    while (walker.nextNode()) {
      const node = walker.currentNode;
      const parent = node.parentElement;
      if (parent.closest('.sr-only,svg') || getComputedStyle(parent).visibility !== 'visible') continue;
      if (parent.closest('details:not([open])') && !parent.closest('summary')) continue;
      for (const match of node.textContent.matchAll(split)) {
        const range = document.createRange();
        range.setStart(node, match.index);
        range.setEnd(node, match.index + match[0].length);
        if ([...range.getClientRects()].some(rect => rect.width && rect.height
            && rect.right <= frame.right + 1 && rect.bottom <= frame.bottom + 1
            && rect.left >= frame.left - 1 && rect.top >= frame.top - 1)) words.push(match[0]);
      }
    }
  }
  return words;
}

async function main() {
  const browser = await chromium.launch();
  const results = Object.fromEntries(Object.entries(baseline).map(([key, text]) =>
    [key, {antes: tokenize(text).length, transcricao: text}]));
  try {
    for (const direction of directions) {
      const page = await browser.newPage({viewport:{width,height},offline:true,reducedMotion:'reduce'});
      const app = page.locator('.device');
      const tap = name => app.getByRole('button',{name,exact:true}).click();
      async function capture(scene) {
        await page.evaluate(() => { document.querySelector('#screen').scrollTop = 0; });
        await page.evaluate(() => document.fonts.ready);
        await app.locator('img').evaluateAll(images => Promise.all(images.map(image => image.decode())));
        await page.screenshot({path:resolve(directory, 'capturas', `${direction}-${scene}.png`)});
        if (results[scene]) {
          const words = await page.evaluate(visibleWords);
          results[scene][direction] = {palavras:words.length, texto:words.join(' ')};
          assert.ok(words.length > 0, `${direction}/${scene} deve ter texto visível`);
        }
      }
      const open = scenario => page.goto(`${url.href}?embed=1&direcao=${direction}&cenario=${scenario}`);
      await open('new');
      await tap('Começar a estudar');
      await capture('hoje');
      await app.getByRole('button',{name:/Redes 01:00/}).click();
      await capture('redes');
      await tap(direction === 'extreme' ? 'Estudo' : 'Hoje');
      await tap('Continuar lição');
      await capture('sessao');
      await tap('Ganhar tempo');
      const questions = await page.evaluate(() => COURSES.en.levels.A1[0].lessons[0]);
      for (let i=0; i<questions.length; i++) {
        const q = questions[i];
        if (q.options?.length) await tap(q.options[q.correctIndex]);
        else if (q.kind === 'GAP') await tap(q.accepted[0]);
        else await app.getByLabel('Sua resposta',{exact:true}).fill(q.accepted[0]);
        await tap('Conferir');
        if (!i) await capture('correcao');
        await tap(i === questions.length - 1 ? 'Ver resultado' : 'Próxima questão');
      }
      assert.equal(await app.locator('.result-stats strong').innerText(),'5/5');
      await capture('resultado');
      await open('daily');
      await tap(direction === 'extreme' ? 'Trilha' : 'Idiomas');
      await capture('trilha');
      await tap('Baralhos');
      await capture('baralhos');
      await tap('Perfil');
      await capture('perfil');
      await open('empty-balance');
      await capture('pausa');
      await page.close();
    }
  } finally {
    await browser.close();
  }
  await writeFile(resolve(directory,'medidas.js'),`globalThis.MEDIDAS = ${JSON.stringify(results,null,2)};\n`);
  console.table(Object.fromEntries(Object.entries(results).map(([scene,row]) =>
    [scene, {antes:row.antes, ...Object.fromEntries(directions.map(key => [key, row[key].palavras]))}])));
  for (const [scene,row] of Object.entries(results)) {
    for (const key of directions) assert.ok(row[key].palavras <= row.antes * .7, `${scene}/${key}: alvo de 30% não atingido`);
  }
}

main().catch(error => { console.error(error); process.exitCode = 1; });
