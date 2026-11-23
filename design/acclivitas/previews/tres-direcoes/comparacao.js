const scene = document.querySelector('#compare-scene');
const baseline = document.querySelector('.comparison-baseline');
const baselineImage = baseline.querySelector('img');
const directions = [...document.querySelectorAll('[data-look]')];

scene.addEventListener('change', () => {
  const label = scene.selectedOptions[0].textContent;
  for (const card of directions) {
    const image = card.querySelector('img');
    image.src = `capturas/${card.dataset.look}-${scene.value}.png`;
    image.alt = `${label}, direção ${card.querySelector('h3').textContent}`;
  }
  baseline.hidden = !MEDIDAS[scene.value];
  if (!baseline.hidden) {
    baselineImage.alt = `${label} no Android atual`;
    baselineImage.height = scene.value === 'sessao' ? 712 : 844;
    baselineImage.src = `capturas/antes/${scene.value}.png`;
  }
});

const labels = Object.fromEntries([...scene.options].map(option => [option.value, option.textContent]));
const header = directions.map(card => `<th scope="col">${card.querySelector('h3').textContent}</th>`).join('');
const rows = Object.entries(MEDIDAS).map(([key, row]) =>
  `<tr><th scope="row">${labels[key]}</th><td>${row.antes} palavras</td>${directions.map(card => {
    const after = row[card.dataset.look].palavras;
    const reduction = 1 - after / row.antes;
    const percentage = reduction.toLocaleString('pt-BR', {style:'percent', maximumFractionDigits:1});
    return `<td><strong>${percentage} a menos</strong><span>${after} palavras</span></td>`;
  }).join('')}</tr>`).join('');
document.querySelector('#copy-results').innerHTML = `<table aria-labelledby="copy-title"><thead><tr><th scope="col">Tela</th><th scope="col">Android atual</th>${header}</tr></thead><tbody>${rows}</tbody></table>`;
