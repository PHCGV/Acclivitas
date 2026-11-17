'use strict';

const previewLanguageKey = 'acclivitas-preview-language';
const previewLanguage = (() => {
  try {
    const saved = localStorage.getItem(previewLanguageKey);
    if (saved === 'en' || saved === 'pt-BR') return saved;
  } catch {}
  return /^en(?:-|$)/i.test(navigator.language) ? 'en' : 'pt-BR';
})();

function previewText(value) {
  if (previewLanguage !== 'en' || typeof value !== 'string') return value;
  const key = value.trim().replace(/\s+/g, ' ');
  return Object.hasOwn(previewMessages, key) ? value.replace(value.trim(), previewMessages[key]) : value;
}

function localizePreview(root) {
  if (previewLanguage !== 'en') return;
  const walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT);
  while (walker.nextNode()) {
    const node = walker.currentNode;
    if (!node.parentElement.closest('script, style, [data-language-choice]')) {
      node.nodeValue = previewText(node.nodeValue);
    }
  }
  for (const element of root.querySelectorAll('[aria-label], [alt], [placeholder], [title]')) {
    for (const attribute of ['aria-label', 'alt', 'placeholder', 'title']) {
      if (element.hasAttribute(attribute)) element.setAttribute(attribute, previewText(element.getAttribute(attribute)));
    }
  }
}

document.documentElement.lang = previewLanguage;
const previewLanguagePicker = document.getElementById('main-language');
previewLanguagePicker.value = previewLanguage;
previewLanguagePicker.addEventListener('change', () => {
  try {
    localStorage.setItem(previewLanguageKey, previewLanguagePicker.value);
    location.reload();
  } catch {
    previewLanguagePicker.value = previewLanguage;
  }
});
