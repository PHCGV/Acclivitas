# Acclivitas interactive design prototype

[Português (Brasil)](README.md) · [Acclivitas](../../README.en.md)

Open `index.html` in a browser to explore Acclivitas’s visual identity and Android interaction examples. The prototype also works through a static server:

```sh
python3 -m http.server 8765 --bind 127.0.0.1
```

Use the **Main language** selector in the header to choose English or Brazilian Portuguese. The prototype follows the browser language before you choose, with Portuguese as the fallback, and remembers your choice in that browser.

Select a screen, then choose a screen state to see its behavior. The activity format control lets you try reading, writing, listening, speaking, and flashcards. Use the larger-text and reduced-motion controls to explore accessibility. The prototype uses sample content and simulated interactions. The Android app provides the actual course, accessibility service, and offline audio.

Run the smoke suite with Node.js, Playwright, and Chromium available:

```sh
node --test tests/smoke.cjs
```

See the [Portuguese design documentation](README.md) for the design system, verification report, and asset licenses.
