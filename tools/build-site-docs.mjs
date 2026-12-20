// Builds the static documentation pages for the GitHub Pages site from docs/*.md.
// Usage: node tools/build-site-docs.mjs
// Generates docs/setup.html, docs/troubleshooting.html and docs/privacy.html.

import { readFileSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = join(dirname(fileURLToPath(import.meta.url)), '..');
const DOCS = join(ROOT, 'docs');
const REPO = 'https://github.com/ggottes/qtide';
const SITE = 'https://ggottes.github.io/qtide/';

const PAGES = [
  {
    source: 'SETUP.md',
    out: 'setup.html',
    eyebrow: 'Documentation · Setup',
    lede: 'Install Qtide, sign in to your services and connect Mochy, BitChord and LastWave — step by step.',
  },
  {
    source: 'TROUBLESHOOTING.md',
    out: 'troubleshooting.html',
    eyebrow: 'Documentation · Troubleshooting',
    lede: 'Quick fixes for the most common server, account, addon, playback and cache problems.',
  },
  {
    source: 'PRIVACY.md',
    out: 'privacy.html',
    eyebrow: 'Documentation · Privacy',
    lede: 'What Qtide stores, where it lives and how it is protected — on your phone only.',
  },
];

const DOC_LINKS = {
  'SETUP.md': 'setup.html',
  'TROUBLESHOOTING.md': 'troubleshooting.html',
  'PRIVACY.md': 'privacy.html',
};

function escapeHtml(value) {
  return String(value)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function slugify(text) {
  return text
    .replace(/`/g, '')
    .toLowerCase()
    .replace(/[^\p{L}\p{N}\s_-]/gu, '')
    .trim()
    .replace(/\s/g, '-');
}

function plainText(text) {
  return text.replace(/`/g, '').replace(/\*\*/g, '').replace(/\[([^\]]+)\]\([^)]+\)/g, '$1');
}

function rewriteUrl(url) {
  if (url.startsWith('#') || /^https?:\/\//.test(url)) return url;
  const hashIndex = url.indexOf('#');
  const base = hashIndex >= 0 ? url.slice(0, hashIndex) : url;
  const hash = hashIndex >= 0 ? url.slice(hashIndex) : '';
  if (DOC_LINKS[base]) return DOC_LINKS[base] + hash;
  if (base.startsWith('../')) return `${REPO}/blob/main/${base.slice(3)}${hash}`;
  return url;
}

const QUALITY_ICONS = {
  'Hi-Res': { symbol: 'lossless', glyph: 'wave' },
  'Lossless': { symbol: 'lossless', glyph: 'wave' },
  'Dolby Atmos': { symbol: 'atmos', glyph: 'atmos' },
};

function qualityWord(word) {
  const { symbol, glyph } = QUALITY_ICONS[word];
  return `<svg class="q-ic q-ic--${glyph}" aria-hidden="true" focusable="false"><use href="assets/quality-icons.svg#q-${symbol}"></use></svg>${word}`;
}

function renderInline(text) {
  const codeSpans = [];
  let out = text.replace(/`([^`]+)`/g, (_, code) => {
    codeSpans.push(`<code>${escapeHtml(code)}</code>`);
    return `\u0000${codeSpans.length - 1}\u0000`;
  });
  out = escapeHtml(out);
  out = out.replace(/\[([^\]]+)\]\(([^)]+)\)/g, (_, label, href) => {
    const url = rewriteUrl(href.replace(/&amp;/g, '&'));
    const external = /^https?:\/\//.test(url) && !url.startsWith(SITE);
    const attrs = external ? ' target="_blank" rel="noopener"' : '';
    return `<a href="${escapeHtml(url)}"${attrs}>${label}</a>`;
  });
  out = out.replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>');
  // Quality words carry their glyph on the left (the same wave and double-D as the app):
  // the lossless wave before "Hi-Res" and "Lossless", Dolby's double-D before "Dolby Atmos".
  out = out.replace(/\b(Dolby Atmos|Hi-Res|Lossless)\b/g, (word) => qualityWord(word));
  out = out.replace(/\u0000(\d+)\u0000/g, (_, index) => codeSpans[Number(index)]);
  return out;
}

function splitRow(row) {
  let value = row.trim();
  if (value.startsWith('|')) value = value.slice(1);
  if (value.endsWith('|')) value = value.slice(0, -1);
  return value.split('|').map((cell) => cell.trim());
}

function isSeparatorRow(row) {
  const cells = splitRow(row);
  return cells.length > 0 && cells.every((cell) => /^:?-{3,}:?$/.test(cell));
}

function renderTable(rows) {
  const hasHeader = rows.length > 1 && isSeparatorRow(rows[1]);
  const head = hasHeader ? splitRow(rows[0]) : [];
  const body = rows.slice(hasHeader ? 2 : 0).map(splitRow);
  const thead = hasHeader
    ? `<thead><tr>${head.map((cell) => `<th scope="col">${renderInline(cell)}</th>`).join('')}</tr></thead>`
    : '';
  const tbody = `<tbody>${body
    .map((cells) => `<tr>${cells.map((cell) => `<td>${renderInline(cell)}</td>`).join('')}</tr>`)
    .join('')}</tbody>`;
  return `<div class="table-wrap"><table>${thead}${tbody}</table></div>`;
}

const LIST_ITEM = /^(\s*)([-*+]|\d+\.)\s+(.*)$/;

function parseList(lines, start) {
  let html = '';
  const stack = [];
  let pending = null; // raw markdown of the open <li>, rendered once the item ends

  function flushPending() {
    if (pending !== null) {
      html += renderInline(pending);
      pending = null;
    }
  }

  function closeFrame() {
    flushPending();
    const frame = stack.pop();
    if (frame.liOpen) html += '</li>';
    html += `</${frame.type}>`;
  }

  function openItem(text) {
    let content = text;
    let extra = '';
    const task = content.match(/^\[ \]\s+(.*)$/);
    if (task) {
      content = task[1];
      extra = '<span class="material-symbols-rounded task-box" aria-hidden="true">check_box_outline_blank</span>';
    }
    html += `<li${task ? ' class="task"' : ''}>${extra}`;
    pending = content;
    stack[stack.length - 1].liOpen = true;
  }

  let i = start;
  while (i < lines.length) {
    const line = lines[i];
    if (line.trim() === '') break;
    const item = line.match(LIST_ITEM);
    if (item) {
      const indent = item[1].length;
      const type = /\d/.test(item[2]) ? 'ol' : 'ul';
      while (stack.length && indent < stack[stack.length - 1].indent) closeFrame();
      if (!stack.length) {
        html += `<${type}>`;
        stack.push({ indent, type, liOpen: false });
      } else if (indent > stack[stack.length - 1].indent) {
        flushPending();
        html += `<${type}>`;
        stack.push({ indent, type, liOpen: false });
      } else {
        const top = stack[stack.length - 1];
        if (top.type !== type) {
          closeFrame();
          html += `<${type}>`;
          stack.push({ indent, type, liOpen: false });
        } else if (top.liOpen) {
          flushPending();
          html += '</li>';
          top.liOpen = false;
        }
      }
      openItem(item[3]);
      i++;
      continue;
    }
    if (/^\s+/.test(line) && stack.length && stack[stack.length - 1].liOpen) {
      pending = pending === null ? line.trim() : `${pending} ${line.trim()}`;
      i++;
      continue;
    }
    break;
  }
  while (stack.length) closeFrame();
  return { html, next: i };
}

function convertMarkdown(markdown) {
  const lines = markdown.replace(/\r\n?/g, '\n').split('\n');
  const htmlParts = [];
  const toc = [];
  let title = '';
  let i = 0;

  while (i < lines.length) {
    const line = lines[i];
    if (line.trim() === '') {
      i++;
      continue;
    }

    const heading = line.match(/^(#{1,4})\s+(.*)$/);
    if (heading) {
      const level = heading[1].length;
      const text = heading[2].trim();
      if (level === 1) {
        title = plainText(text);
      } else {
        const id = slugify(text);
        if (level === 2) toc.push({ id, text: plainText(text) });
        htmlParts.push(`<h${level} id="${id}">${renderInline(text)}</h${level}>`);
      }
      i++;
      continue;
    }

    if (line.startsWith('```')) {
      i++;
      const code = [];
      while (i < lines.length && !lines[i].startsWith('```')) {
        code.push(lines[i]);
        i++;
      }
      if (i < lines.length) i++;
      htmlParts.push(`<pre><code>${escapeHtml(code.join('\n'))}</code></pre>`);
      continue;
    }

    if (line.trim().startsWith('|')) {
      const rows = [];
      while (i < lines.length && lines[i].trim().startsWith('|')) {
        rows.push(lines[i].trim());
        i++;
      }
      htmlParts.push(renderTable(rows));
      continue;
    }

    if (line.startsWith('> ')) {
      const quote = [];
      while (i < lines.length && lines[i].startsWith('> ')) {
        quote.push(lines[i].slice(2));
        i++;
      }
      htmlParts.push(`<blockquote><p>${renderInline(quote.join(' '))}</p></blockquote>`);
      continue;
    }

    if (LIST_ITEM.test(line)) {
      const list = parseList(lines, i);
      htmlParts.push(list.html);
      i = list.next;
      continue;
    }

    const paragraph = [line.trim()];
    i++;
    while (
      i < lines.length &&
      lines[i].trim() !== '' &&
      !/^(#{1,4}\s|```|\||>\s)/.test(lines[i]) &&
      !LIST_ITEM.test(lines[i])
    ) {
      paragraph.push(lines[i].trim());
      i++;
    }
    htmlParts.push(`<p>${renderInline(paragraph.join(' '))}</p>`);
  }

  return { title, toc, html: htmlParts.join('\n') };
}

function head({ title, description, canonical }) {
  return `<!DOCTYPE html>
<html lang="en" data-theme="light">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">
  <title>${escapeHtml(title)}</title>
  <meta name="description" content="${escapeHtml(description)}">
  <meta name="color-scheme" content="light dark">
  <meta name="theme-color" content="#ffffff">
  <meta property="og:title" content="${escapeHtml(title)}">
  <meta property="og:description" content="${escapeHtml(description)}">
  <meta property="og:type" content="article">
  <meta property="og:url" content="${canonical}">
  <meta property="og:image" content="https://ggottes.github.io/qtide/assets/qtide-icon.png">
  <link rel="icon" href="favicon.svg" type="image/svg+xml">
  <link rel="apple-touch-icon" href="assets/qtide-icon.png">
  <script>
    (function () {
      var root = document.documentElement;
      root.classList.add('js');
      try {
        if (matchMedia('(prefers-reduced-motion: reduce)').matches) root.classList.add('reduce-motion');
      } catch (e) { /* ignore */ }
      var mode = 'light';
      try {
        var saved = localStorage.getItem('qtide-theme');
        if (saved === 'light' || saved === 'dark') mode = saved;
        else if (matchMedia('(prefers-color-scheme: dark)').matches) mode = 'dark';
      } catch (e) { /* storage can be blocked */ }
      root.setAttribute('data-theme', mode);
    })();
  </script>
  <link rel="preload" href="assets/fonts/anton-latin.woff2" as="font" type="font/woff2" crossorigin>
  <link rel="preload" href="assets/fonts/jetbrains-mono-latin-var.woff2" as="font" type="font/woff2" crossorigin>
  <link rel="preconnect" href="https://materialwebunofficial.github.io" crossorigin>
  <link rel="stylesheet" href="https://materialwebunofficial.github.io/dist/tokens.css">
  <link rel="stylesheet" href="assets/site.css">
  <script src="assets/site.js" defer></script>
</head>`;
}

function header() {
  return `    <header class="site-header">
      <div class="wrap site-header__inner">
        <a class="brand" href="index.html" aria-label="Qtide home">
          <img class="brand__logo brand__logo--light" src="assets/qtide-logo-light.png" alt="Qtide" width="497" height="160">
          <img class="brand__logo brand__logo--dark" src="assets/qtide-logo.png" alt="Qtide" width="497" height="160">
        </a>
        <span class="site-header__tag micro" aria-hidden="true">Local music bridge</span>
        <nav class="site-nav" aria-label="Primary">
          <a href="index.html#bridge"><span class="site-nav__num" aria-hidden="true">01</span>Bridge</a>
          <a href="index.html#features"><span class="site-nav__num" aria-hidden="true">02</span>Features</a>
          <a href="index.html#wiring"><span class="site-nav__num" aria-hidden="true">04</span>Wiring</a>
          <a href="index.html#manual"><span class="site-nav__num" aria-hidden="true">06</span>Manual</a>
          <a href="${REPO}" target="_blank" rel="noopener">GitHub <span class="material-symbols-rounded site-nav__ext" aria-hidden="true">open_in_new</span></a>
        </nav>
        <div class="site-header__actions">
          <button class="icon-btn" type="button" data-theme-toggle aria-label="Switch to dark theme" aria-pressed="false">
            <span class="material-symbols-rounded" data-theme-icon aria-hidden="true">dark_mode</span>
          </button>
          <a class="btn btn--solid btn--sm" href="index.html#download"><span class="material-symbols-rounded" aria-hidden="true">download</span>Get app</a>
        </div>
      </div>
    </header>`;
}

function footer() {
  return `    <footer class="site-footer">
      <div class="wrap">
        <div class="site-footer__top">
          <div class="site-footer__brand">
            <a class="brand brand--footer" href="index.html" aria-label="Qtide home">
              <img class="brand__logo brand__logo--light" src="assets/qtide-logo-light.png" alt="Qtide" width="497" height="160">
              <img class="brand__logo brand__logo--dark" src="assets/qtide-logo.png" alt="Qtide" width="497" height="160">
            </a>
            <p class="site-footer__tagline">Your music accounts, bridged to the apps you already use. On-device, open source, AGPLv3.</p>
            <p class="site-footer__addr micro">127.0.0.1:8765 — loopback only</p>
          </div>
          <div class="site-footer__cols">
            <div class="site-footer__col">
              <h2 class="micro">Product</h2>
              <ul>
                <li><a href="index.html#download">Download</a></li>
                <li><a href="index.html#features">Features</a></li>
                <li><a href="index.html#wiring">Wiring</a></li>
                <li><a href="${REPO}/releases" target="_blank" rel="noopener">Releases</a></li>
              </ul>
            </div>
            <div class="site-footer__col">
              <h2 class="micro">Manual</h2>
              <ul>
                <li><a href="setup.html">Setup Guide</a></li>
                <li><a href="troubleshooting.html">Troubleshooting</a></li>
                <li><a href="privacy.html">Privacy &amp; Security</a></li>
                <li><a href="${REPO}/blob/main/CHANGELOG.md" target="_blank" rel="noopener">Changelog</a></li>
              </ul>
            </div>
            <div class="site-footer__col">
              <h2 class="micro">Project</h2>
              <ul>
                <li><a href="${REPO}" target="_blank" rel="noopener">GitHub</a></li>
                <li><a href="${REPO}/issues" target="_blank" rel="noopener">Issues</a></li>
                <li><a href="${REPO}/blob/main/CONTRIBUTING.md" target="_blank" rel="noopener">Contributing</a></li>
                <li><a href="${REPO}/blob/main/THIRD_PARTY_NOTICES.md" target="_blank" rel="noopener">Third-party notices</a></li>
                <li><a href="${REPO}/blob/main/LICENSE" target="_blank" rel="noopener">AGPLv3 License</a></li>
              </ul>
            </div>
          </div>
        </div>
        <div class="site-footer__bottom micro">
          <p>© <span data-year>2026</span> Qtide contributors — AGPLv3. Not affiliated with any third-party music service or target app.</p>
          <p>Type: Anton, Instrument Serif, JetBrains Mono (OFL) · Roboto &amp; Material Symbols via <a href="https://github.com/materialwebunofficial/materialwebunofficial.github.io" target="_blank" rel="noopener">md3e-web</a>, GitHub-hosted.</p>
        </div>
      </div>
    </footer>`;
}

function docNav(index) {
  const links = [];
  if (index > 0) {
    const prev = PAGES[index - 1];
    links.push(
      `<a class="doc-next__link doc-next__link--prev" href="${prev.out}"><span class="doc-next__label"><span class="material-symbols-rounded" aria-hidden="true">arrow_back</span>Previous</span><span class="doc-next__title">${escapeHtml(prev.title)}</span></a>`,
    );
  }
  if (index < PAGES.length - 1) {
    const next = PAGES[index + 1];
    links.push(
      `<a class="doc-next__link doc-next__link--next" href="${next.out}"><span class="doc-next__label">Next<span class="material-symbols-rounded" aria-hidden="true">arrow_forward</span></span><span class="doc-next__title">${escapeHtml(next.title)}</span></a>`,
    );
  }
  if (!links.length) return '';
  return `      <nav class="wrap doc-next" aria-label="More documentation">
${links.join('\n')}
      </nav>`;
}

for (const page of PAGES) {
  const markdown = readFileSync(join(DOCS, page.source), 'utf8');
  const heading = markdown.match(/^#\s+(.*)$/m);
  page.title = heading ? plainText(heading[1].trim()) : page.out;
}

let generated = 0;
PAGES.forEach((page, index) => {
  const markdown = readFileSync(join(DOCS, page.source), 'utf8');
  const { title, toc, html } = convertMarkdown(markdown);
  const pageTitle = `${title.replace(/^Qtide\s+/, '')} — Qtide`;
  const tocLinks = toc
    .map((entry) => `        <li><a href="#${entry.id}">${escapeHtml(entry.text)}</a></li>`)
    .join('\n');

  const document = `${head({ title: pageTitle, description: page.lede, canonical: `${SITE}${page.out}` })}
<body>
  <a class="skip-link" href="#main">Skip to content</a>
${header()}

  <main id="main">
    <div class="doc-hero">
      <div class="wrap">
        <a class="back-link" href="index.html"><span class="material-symbols-rounded" aria-hidden="true">arrow_back</span>Home</a>
        <p class="doc-hero__eyebrow">${escapeHtml(page.eyebrow)}</p>
        <h1>${escapeHtml(title)}</h1>
        <p class="doc-hero__lede">${escapeHtml(page.lede)}</p>
      </div>
    </div>
    <div class="wrap doc-layout">
      <aside class="doc-toc" aria-label="On this page">
        <p class="doc-toc__title">On this page</p>
        <ul>
${tocLinks}
        </ul>
        <div class="doc-toc__edit"><a href="${REPO}/blob/main/docs/${page.source}" target="_blank" rel="noopener"><span class="material-symbols-rounded" aria-hidden="true">code</span>Edit on GitHub</a></div>
      </aside>
      <article class="prose">
${html}
      </article>
    </div>
${docNav(index)}
  </main>

${footer()}
</body>
</html>
`;

  writeFileSync(join(DOCS, page.out), document, 'utf8');
  generated++;
  console.log(`Wrote docs/${page.out} (${title}, ${toc.length} sections)`);
});

console.log(`Generated ${generated} documentation pages.`);
