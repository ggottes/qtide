// Qtide website behaviour: paper/ink theme toggle, latest GitHub release info,
// the scroll-driven bridge animation, live console, ticker and scroll reveals.
// Everything is progressive: without JS (or with reduced motion) the page
// stays complete and readable.
(function () {
  'use strict';

  var STORAGE_KEY = 'qtide-theme';
  var root = document.documentElement;
  var reduceQuery = null;
  try { reduceQuery = window.matchMedia('(prefers-reduced-motion: reduce)'); } catch (e) { /* ignore */ }

  function prefersReduced() {
    return root.classList.contains('reduce-motion') || (reduceQuery && reduceQuery.matches);
  }

  function clamp01(value) {
    return value < 0 ? 0 : value > 1 ? 1 : value;
  }

  function smooth(edge0, edge1, value) {
    var t = clamp01((value - edge0) / (edge1 - edge0));
    return t * t * (3 - 2 * t);
  }

  // ------------------------------------------------------------------ theme

  function storedMode() {
    try {
      var value = localStorage.getItem(STORAGE_KEY);
      if (value === 'light' || value === 'dark') return value;
    } catch (e) { /* storage can be blocked */ }
    return null;
  }

  function currentMode() {
    return root.getAttribute('data-theme') === 'dark' ? 'dark' : 'light';
  }

  function applyMode(mode, persist) {
    root.setAttribute('data-theme', mode);
    var color = mode === 'dark' ? '#0a0a0a' : '#ffffff';
    var metas = document.querySelectorAll('meta[name="theme-color"]');
    for (var i = 0; i < metas.length; i++) metas[i].setAttribute('content', color);
    var buttons = document.querySelectorAll('[data-theme-toggle]');
    for (var j = 0; j < buttons.length; j++) {
      var button = buttons[j];
      var icon = button.querySelector('[data-theme-icon]');
      if (icon) icon.textContent = mode === 'dark' ? 'light_mode' : 'dark_mode';
      button.setAttribute('aria-label', mode === 'dark' ? 'Switch to light theme' : 'Switch to dark theme');
      button.setAttribute('aria-pressed', String(mode === 'dark'));
    }
    if (persist) {
      try { localStorage.setItem(STORAGE_KEY, mode); } catch (e) { /* ignore */ }
    }
  }

  applyMode(currentMode(), false);

  document.addEventListener('click', function (event) {
    var button = event.target && event.target.closest ? event.target.closest('[data-theme-toggle]') : null;
    if (!button) return;
    applyMode(currentMode() === 'dark' ? 'light' : 'dark', true);
  });

  try {
    matchMedia('(prefers-color-scheme: dark)').addEventListener('change', function (event) {
      if (storedMode()) return;
      applyMode(event.matches ? 'dark' : 'light', false);
    });
  } catch (e) { /* older browsers */ }

  var yearEls = document.querySelectorAll('[data-year]');
  for (var y = 0; y < yearEls.length; y++) yearEls[y].textContent = String(new Date().getFullYear());

  // --------------------------------------------------------- latest release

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
          : asset.name.indexOf('arm64') >= 0 ? 'arm64'
          : asset.name.indexOf('x86_64') >= 0 ? 'x86_64' : '';
        if (!key) continue;
        var size = formatBytes(asset.size);
        if (!size) continue;
        var sizeEls = document.querySelectorAll('[data-release-size="' + key + '"]');
        for (var s = 0; s < sizeEls.length; s++) sizeEls[s].textContent = size;
      }
    }).catch(function () { /* keep the static fallback values */ });
  }

  // -------------------------------------------------------- scroll reveals

  var revealEls = document.querySelectorAll('[data-reveal]');
  var ladderEl = document.querySelector('.ladder');

  if ('IntersectionObserver' in window && !prefersReduced()) {
    var revealObserver = new IntersectionObserver(function (entries) {
      for (var i = 0; i < entries.length; i++) {
        if (!entries[i].isIntersecting) continue;
        entries[i].target.classList.add('is-in');
        revealObserver.unobserve(entries[i].target);
      }
    }, { rootMargin: '0px 0px -8% 0px', threshold: 0.12 });
    for (var r = 0; r < revealEls.length; r++) revealObserver.observe(revealEls[r]);

    if (ladderEl) {
      var ladderObserver = new IntersectionObserver(function (entries) {
        for (var i = 0; i < entries.length; i++) {
          if (!entries[i].isIntersecting) continue;
          ladderEl.classList.add('is-in');
          ladderObserver.disconnect();
        }
      }, { threshold: 0.25 });
      ladderObserver.observe(ladderEl);
    }
  } else {
    for (var rr = 0; rr < revealEls.length; rr++) revealEls[rr].classList.add('is-in');
    if (ladderEl) ladderEl.classList.add('is-in');
  }

  // ------------------------------------------------------- live console log

  (function initConsole() {
    var body = document.querySelector('[data-console]');
    if (!body) return;
    var lines = [
      '[server] listening on 127.0.0.1:8765',
      '[mochy] GET /k7fq…/deezer/search 200 · 24 hits',
      '[mochy] GET /k7fq…/deezer/stream/48291 206 · flac 16/44.1',
      '[bitchord] GET /k7fq…/bc/qobuz/stream/7720 200 · 24-bit flac',
      '[lastwave] GET /k7fq…/lw/tidal/stream/51204 206 · atmos',
      '[mochy] GET /k7fq…/apple/search 200 · 18 hits',
      '[bitchord] GET /k7fq…/bc/apple/stream/14403 200 · alac 24/48',
      '[lastwave] GET /k7fq…/lw/amazon/stream/59180 206 · atmos e-ac-3 joc',
      '[bitchord] GET /k7fq…/bc/amazon/download/59182 200 · uhd flac 24/192',
      '[server] range 206 · cache hit · replayed from device',
      '[bitchord] GET /k7fq…/bc/deezer/download 200 · decrypted flac',
      '[lastwave] GET /k7fq…/lw/qobuz/stream/3307 206 · hi-res 24/96',
      '[lastwave] GET /k7fq…/lw/apple/stream/14403 206 · atmos e-ac-3',
      '[server] 404 unknown path key — rejected',
      '[server] cache hit · range 206 · nothing left the phone'
    ];
    var MAX = 9;
    var index = 0;

    function pushLine() {
      var line = document.createElement('span');
      line.className = 'console__line';
      if (index === 0) line.className += ' console__line--boot';
      line.textContent = lines[index % lines.length];
      body.appendChild(line);
      while (body.children.length > MAX) body.removeChild(body.firstChild);
      index++;
    }

    if (prefersReduced()) {
      for (var i = 0; i < 6; i++) pushLine();
      return;
    }

    pushLine();
    // Build the queue with a short timeout loop so it only runs while visible.
    var visible = true;
    var timer = null;

    function schedule() {
      window.clearTimeout(timer);
      if (!visible) return;
      timer = window.setTimeout(function () {
        pushLine();
        schedule();
      }, index < 3 ? 900 : 1500);
    }

    if ('IntersectionObserver' in window) {
      var consoleObserver = new IntersectionObserver(function (entries) {
        visible = entries[0].isIntersecting;
        if (visible) schedule(); else window.clearTimeout(timer);
      }, { threshold: 0.05 });
      consoleObserver.observe(body);
    } else {
      schedule();
    }
  })();

  // ---------------------------------------------------------------- ticker

  (function initTicker() {
    var track = document.querySelector('[data-ticker]');
    if (!track || prefersReduced()) return;
    var items = track.innerHTML;
    // Repeat the base sequence so one "loop" is wider than any viewport.
    for (var i = 0; i < 5; i++) track.insertAdjacentHTML('beforeend', items);
    var baseWidth = 0;
    var pos = 0;
    var boost = 0;
    var lastY = window.pageYOffset || 0;
    var lastT = 0;
    var baseSpeed = parseFloat(track.getAttribute('data-speed')) || 58;
    var tickerVisible = true;

    function measure() {
      // Width of one copy of the original sequence.
      var first = track.firstElementChild;
      if (!first) return;
      var perSet = Math.round(track.children.length / 6);
      var setWidth = 0;
      for (var i = 0; i < perSet; i++) setWidth += track.children[i].getBoundingClientRect().width;
      baseWidth = setWidth || track.scrollWidth / 6;
    }

    if ('IntersectionObserver' in window) {
      var tickerObserver = new IntersectionObserver(function (entries) {
        tickerVisible = entries[0].isIntersecting;
      }, { threshold: 0 });
      tickerObserver.observe(track);
    }

    window.addEventListener('resize', measure, { passive: true });
    measure();
    if (document.fonts && document.fonts.ready) {
      document.fonts.ready.then(function () { measure(); }).catch(function () { /* ignore */ });
    }

    function frame(now) {
      var dt = lastT ? Math.min(0.05, (now - lastT) / 1000) : 0.016;
      lastT = now;
      window.requestAnimationFrame(frame);
      if (!tickerVisible || baseWidth <= 0) return;
      var y = window.pageYOffset || 0;
      var velocity = Math.abs(y - lastY) / Math.max(dt, 0.001);
      lastY = y;
      boost += (Math.min(velocity * 0.18, 620) - boost) * Math.min(1, dt * 6);
      pos = (pos + (baseSpeed + boost) * dt) % baseWidth;
      track.style.transform = 'translate3d(' + (-pos).toFixed(2) + 'px, 0, 0)';
    }

    window.requestAnimationFrame(frame);
  })();

  // -------------------------------------------------- bridge (scroll driven)

  (function initBridge() {
    var section = document.querySelector('.bridge');
    var stage = document.querySelector('[data-bridge]');
    var svg = document.querySelector('[data-bridge-svg]');
    if (!section || !stage || !svg) return;

    var SVG_NS = 'http://www.w3.org/2000/svg';
    var serviceNodes = Array.prototype.slice.call(stage.querySelectorAll('[data-bnode="service"]'));
    var appNodes = Array.prototype.slice.call(stage.querySelectorAll('[data-bnode="app"]'));
    var core = stage.querySelector('[data-bnode="core"]');
    var coreBox = core ? (core.querySelector('.bcore__box') || core) : null;
    var statusEl = stage.querySelector('[data-core-status]');
    var captions = Array.prototype.slice.call(document.querySelectorAll('[data-bcap]'));
    var barEl = document.querySelector('[data-bbridge-bar]');
    var pctEl = document.querySelector('[data-bbridge-pct]');
    var hintEl = section.querySelector('.bridge__hint');

    var inWires = serviceNodes.map(function () { return null; });
    var outWires = appNodes.map(function () { return null; });
    var packets = [];
    var geomKey = '';

    svg.innerHTML = '';

    function makeWire() {
      var path = document.createElementNS(SVG_NS, 'path');
      path.setAttribute('class', 'wire');
      path.setAttribute('pathLength', '1');
      path.style.strokeDashoffset = '1';
      svg.appendChild(path);
      var packet = document.createElementNS(SVG_NS, 'rect');
      packet.setAttribute('class', 'packet');
      packet.setAttribute('width', '6');
      packet.setAttribute('height', '6');
      packet.setAttribute('opacity', '0');
      svg.appendChild(packet);
      return { path: path, packet: packet, progress: 0, len: 0, ready: false, offset: Math.random() };
    }

    for (var i = 0; i < serviceNodes.length; i++) inWires[i] = makeWire();
    for (var j = 0; j < appNodes.length; j++) outWires[j] = makeWire();

    function wirePath(a, b) {
      var dx = Math.max(26, Math.abs(b.x - a.x) * 0.46);
      return 'M' + a.x.toFixed(1) + ',' + a.y.toFixed(1) +
        ' C' + (a.x + dx).toFixed(1) + ',' + a.y.toFixed(1) +
        ' ' + (b.x - dx).toFixed(1) + ',' + b.y.toFixed(1) +
        ' ' + b.x.toFixed(1) + ',' + b.y.toFixed(1);
    }

    function layout() {
      var srect = svg.getBoundingClientRect();
      if (!srect.width || !srect.height || !coreBox) return;
      var key = [Math.round(srect.width), Math.round(srect.height), Math.round(coreBox.getBoundingClientRect().top)].join(':');
      if (key === geomKey) return;
      geomKey = key;
      svg.setAttribute('viewBox', '0 0 ' + srect.width + ' ' + srect.height);

      var box = coreBox.getBoundingClientRect();
      var coreLeft = { x: box.left - srect.left, y: box.top + box.height / 2 - srect.top };
      var coreRight = { x: box.right - srect.left, y: coreLeft.y };

      serviceNodes.forEach(function (node, k) {
        var r = node.getBoundingClientRect();
        var from = { x: r.right - srect.left, y: r.top + r.height / 2 - srect.top };
        var wire = inWires[k];
        wire.path.setAttribute('d', wirePath(from, { x: coreLeft.x - 4, y: coreLeft.y }));
        wire.path.style.strokeDashoffset = '1';
        wire.len = wire.path.getTotalLength();
        wire.ready = true;
      });

      appNodes.forEach(function (node, k) {
        var r = node.getBoundingClientRect();
        var to = { x: r.left - srect.left, y: r.top + r.height / 2 - srect.top };
        var wire = outWires[k];
        wire.path.setAttribute('d', wirePath({ x: coreRight.x + 4, y: coreRight.y }, to));
        wire.path.style.strokeDashoffset = '1';
        wire.len = wire.path.getTotalLength();
        wire.ready = true;
      });

      // Re-apply the current phase to freshly built geometry.
      if (pendingP !== null) apply(pendingP, performance.now ? performance.now() : Date.now(), true);
    }

    function setPacket(wire, progress, visible, now, speed) {
      if (!visible || !wire.ready || prefersReduced()) {
        wire.packet.setAttribute('opacity', '0');
        return;
      }
      var cycle = ((now / 1000) * speed + wire.offset) % 1;
      var point = wire.path.getPointAtLength(cycle * wire.len);
      wire.packet.setAttribute('opacity', '1');
      wire.packet.setAttribute('x', (point.x - 3).toFixed(1));
      wire.packet.setAttribute('y', (point.y - 3).toFixed(1));
    }

    var pendingP = null;
    var lastPhase = -1;
    var lastCap = -1;

    function apply(p, now, force) {
      pendingP = p;
      var coreOn = p >= 0.40;
      var capIndex = p < 0.38 ? 0 : p < 0.68 ? 1 : 2;

      serviceNodes.forEach(function (node, k) {
        var start = 0.06 + k * 0.085;
        var dur = 0.17;
        var local = smooth(start, start + dur, p);
        var wire = inWires[k];
        if (wire.ready) wire.path.style.strokeDashoffset = String(1 - local);
        var on = local > 0.02;
        if (node.classList.contains('is-on') !== on) node.classList.toggle('is-on', on);
        setPacket(wire, local, local >= 0.999 && coreOn, now, 0.55 + k * 0.06);
      });

      appNodes.forEach(function (node, k) {
        var start = 0.62 + k * 0.07;
        var dur = 0.15;
        var local = smooth(start, start + dur, p);
        var wire = outWires[k];
        if (wire.ready) wire.path.style.strokeDashoffset = String(1 - local);
        var on = coreOn && local > 0.02;
        if (node.classList.contains('is-on') !== on) node.classList.toggle('is-on', on);
        setPacket(wire, local, local >= 0.999, now, 0.5 + k * 0.05);
      });

      if (core && core.classList.contains('is-on') !== coreOn) core.classList.toggle('is-on', coreOn);
      if (statusEl && coreOn !== (statusEl.textContent === 'Server running')) {
        statusEl.textContent = coreOn ? 'Server running' : 'Standby';
      }

      if (force || capIndex !== lastCap) {
        lastCap = capIndex;
        for (var c = 0; c < captions.length; c++) {
          captions[c].classList.toggle('is-active', Number(captions[c].getAttribute('data-bcap')) === capIndex);
        }
      }

      if (force || Math.abs(p - lastPhase) > 0.0005) {
        lastPhase = p;
        if (barEl) barEl.style.transform = 'scaleX(' + p.toFixed(4) + ')';
        if (pctEl) pctEl.textContent = ('00' + Math.round(p * 100)).slice(-3);
        if (hintEl) hintEl.style.opacity = p > 0.96 ? '0' : '';
      }
    }

    function setStatic() {
      pendingP = 1;
      geomKey = '';
      layout();
      for (var a = 0; a < inWires.length; a++) {
        inWires[a].path.style.strokeDashoffset = '0';
        inWires[a].packet.setAttribute('opacity', '0');
        serviceNodes[a].classList.add('is-on');
      }
      for (var b = 0; b < outWires.length; b++) {
        outWires[b].path.style.strokeDashoffset = '0';
        outWires[b].packet.setAttribute('opacity', '0');
        appNodes[b].classList.add('is-on');
      }
      if (core) core.classList.add('is-on');
      if (statusEl) statusEl.textContent = 'Server running';
      for (var c = 0; c < captions.length; c++) captions[c].classList.add('is-active');
      if (barEl) barEl.style.transform = 'scaleX(1)';
      if (pctEl) pctEl.textContent = '100';
      if (hintEl) hintEl.style.display = 'none';
    }

    function progress() {
      var rect = section.getBoundingClientRect();
      var total = rect.height - window.innerHeight;
      if (total <= 0) return 1;
      return clamp01(-rect.top / total);
    }

    var visible = false;
    var running = false;
    var rafId = 0;

    function loop(now) {
      if (!running) return;
      apply(progress(), now, false);
      rafId = window.requestAnimationFrame(loop);
    }

    function start() {
      if (running || prefersReduced()) return;
      running = true;
      rafId = window.requestAnimationFrame(loop);
    }

    function stop() {
      running = false;
      window.cancelAnimationFrame(rafId);
    }

    var resizeTimer = null;
    window.addEventListener('resize', function () {
      window.clearTimeout(resizeTimer);
      resizeTimer = window.setTimeout(function () {
        if (prefersReduced()) { setStatic(); return; }
        geomKey = '';
        layout();
        apply(progress(), performance.now ? performance.now() : Date.now(), false);
      }, 120);
    }, { passive: true });

    if (prefersReduced()) {
      setStatic();
    } else {
      layout();
      apply(progress(), performance.now ? performance.now() : Date.now(), true);
      if ('IntersectionObserver' in window) {
        var bridgeObserver = new IntersectionObserver(function (entries) {
          visible = entries[0].isIntersecting;
          if (visible) start(); else stop();
        }, { rootMargin: '10% 0px 10% 0px', threshold: 0 });
        bridgeObserver.observe(section);
      } else {
        start();
      }
      if (document.fonts && document.fonts.ready) {
        document.fonts.ready.then(function () { geomKey = ''; layout(); }).catch(function () { /* ignore */ });
      }
    }

    if (reduceQuery && reduceQuery.addEventListener) {
      reduceQuery.addEventListener('change', function () {
        if (prefersReduced()) { root.classList.add('reduce-motion'); stop(); setStatic(); }
      });
    }
  })();
})();
