'use strict';

const benchLanguageKey = 'acclivitas-bench-language';
const benchLanguagePicker = document.getElementById('main-language');
const benchLanguage = (() => {
  try {
    const saved = localStorage.getItem(benchLanguageKey);
    if (saved === 'en' || saved === 'pt-BR') return saved;
  } catch {}
  return /^en(?:-|$)/i.test(navigator.language) ? 'en' : 'pt-BR';
})();

function benchText(value) {
  if (benchLanguage !== 'en' || typeof value !== 'string') return value;
  const key = value.trim().replace(/\s+/g, ' ');
  return Object.hasOwn(benchMessages, key) ? value.replace(value.trim(), benchMessages[key]) : value;
}

document.documentElement.lang = benchLanguage;
document.title = benchText(document.title);
benchLanguagePicker.value = benchLanguage;
for (const element of document.querySelectorAll('[data-translate]')) {
  for (const child of element.childNodes) {
    if (child.nodeType === Node.TEXT_NODE) child.nodeValue = benchText(child.nodeValue);
  }
  for (const attribute of ['aria-label', 'title']) {
    if (element.hasAttribute(attribute)) element.setAttribute(attribute, benchText(element.getAttribute(attribute)));
  }
}
benchLanguagePicker.addEventListener('change', () => {
  try {
    localStorage.setItem(benchLanguageKey, benchLanguagePicker.value);
    location.reload();
  } catch {
    benchLanguagePicker.value = benchLanguage;
  }
});
