// Qtide website behaviour: theme toggle (Material 3 Expressive theme element),
// latest GitHub release info and the footer year. Everything is progressive:
// the page stays readable if any request fails.
(function () {
  'use strict';

  var STORAGE_KEY = 'qtide-theme';
  var root = document.documentElement;
  var themeEl = document.getElementById('qtide-theme');

  function storedMode() {
    try {
      var value = localStorage.getItem(STORAGE_KEY);
      if (value === 'light' || value === 'dark') return value;
    } catch (e) { /* storage can be blocked */ }
    return null;
  }

  function systemMode() {
    try {
      return matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light';
    } catch (e) {
      return 'light';
    }
  }

  function currentMode() {
    return root.getAttribute('data-theme') === 'dark' ? 'dark' : 'light';
  }

  function applyMode(mode, persist) {
    root.setAttribute('data-theme', mode);
    if (themeEl) themeEl.setAttribute('color-mode', mode);
    var color = mode === 'dark' ? '#141018' : '#fef7ff';
    var metas = document.querySelectorAll('meta[name="theme-color"]');
    for (var i = 0; i < metas.length; i++) metas[i].setAttribute('content', color);
    var buttons = document.querySelectorAll('[data-theme-toggle]');
    for (var j = 0; j < buttons.length; j++) {
      var button = buttons[j];
      button.setAttribute('icon', mode === 'dark' ? 'light_mode' : 'dark_mode');
      button.setAttribute('aria-label', mode === 'dark' ? 'Switch to light theme' : 'Switch to dark theme');
      button.setAttribute('aria-pressed', String(mode === 'dark'));
    }
    if (persist) {
      try { localStorage.setItem(STORAGE_KEY, mode); } catch (e) { /* ignore */ }
    }
  }

  if (themeEl) themeEl.setAttribute('color-mode', currentMode());
  applyMode(currentMode(), false);

  document.addEventListener('click', function (event) {
    var button = event.target && event.target.closest ? event.target.closest('[data-theme-toggle]') : null;
    if (!button) return;
    applyMode(currentMode() === 'dark' ? 'light' : 'dark', true);
  });

  // Follow the system preference until the visitor chooses a mode themselves.
  try {
    matchMedia('(prefers-color-scheme: dark)').addEventListener('change', function (event) {
      if (storedMode()) return;
      applyMode(event.matches ? 'dark' : 'light', false);
    });
  } catch (e) { /* older browsers */ }

  var yearEls = document.querySelectorAll('[data-year]');
  for (var y = 0; y < yearEls.length; y++) yearEls[y].textContent = String(new Date().getFullYear());

  // Latest release: keeps version and download sizes current without a build step.
  function formatBytes(bytes) {
    if (typeof bytes !== 'number' || !isFinite(bytes) || bytes <= 0) return '';
    var mb = bytes / (1024 * 1024);
    if (mb >= 100) return Math.round(mb).toString() + ' MB';
    return mb.toFixed(1) + ' MB';
  }

  if (window.fetch) {
    fetch('https://api.github.com/repos/ggottes/qtide/releases/latest', {
      headers: { Accept: 'application/vnd.github+json' }
    }).then(function (response) {
      if (!response.ok) throw new Error('release request failed');
      return response.json();
    }).then(function (release) {
      if (!release || !release.tag_name) return;
      var versionEls = document.querySelectorAll('[data-latest-version]');
      for (var i = 0; i < versionEls.length; i++) versionEls[i].textContent = release.tag_name;
      var assets = Array.isArray(release.assets) ? release.assets : [];
      for (var a = 0; a < assets.length; a++) {
        var asset = assets[a];
        if (!asset || typeof asset.name !== 'string') continue;
        var key = asset.name.indexOf('universal') >= 0 ? 'universal'
          : asset.name.indexOf('arm64') >= 0 ? 'arm64' : '';
        if (!key) continue;
        var size = formatBytes(asset.size);
        if (!size) continue;
        var sizeEls = document.querySelectorAll('[data-release-size="' + key + '"]');
        for (var s = 0; s < sizeEls.length; s++) sizeEls[s].textContent = size;
      }
    }).catch(function () { /* keep the static fallback values */ });
  }
})();
