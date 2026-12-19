/*
 * VIEW (web only): plays AL.Match. The core already knows the whole result of a move; this file replays the event list as animation
 * (swap, clear, specials, fall, spawn, shuffle) and, when the last wave ends, checks the picture against the state.
 * Kotlin: a MatchScreen with Actors and Actions (moveTo / scaleTo / fadeOut) fed by the same events.
 */
var AL = window.AL = window.AL || {};
AL.Games = AL.Games || {};

AL.Games.match3 = (function () {
  const reduce = window.matchMedia && matchMedia("(prefers-reduced-motion: reduce)").matches;
  const SP = reduce ? 0.35 : 1;

  function mount(host, level, api) {
    AL.Gems.mount();
    const cfg = AL.Data.MATCH[level.ref];
    const s = AL.Match.create(Object.assign({}, cfg, { seed: (Date.now() ^ (level.id * 7919)) & 0x7fffffff }));
    const W = s.w, H = s.h;
    const els = {}, timers = [];
    const jl = s.jl.map(function (r) { return r.slice(); });
    const jTotal = AL.Match.goals(s).reduce(function (a, g) { return g.t === "jelly" ? g.need : a; }, 0);
    const vp = { score: 0, col: s.prog.col.map(function () { return 0; }), jelly: 0, drop: 0 };
    let cell = 48, dead = false, busy = false, sel = null, press = null, idleT = 0, hintT = 0, over = null, movesLeft = s.moves;

    host.innerHTML = '<div class="mv"><div class="mv-top"><div class="mv-st"><small>الحركات</small><b id="mvMoves"></b></div>' +
      '<div class="mv-st"><small>النقاط</small><b id="mvScore">0</b></div></div><div class="mv-board" dir="ltr"><div class="mv-layer" id="mvCells"></div><div class="mv-layer" id="mvTiles"></div><div class="mv-layer fx" id="mvFx"></div></div></div>';
    const root = host.firstChild, board = root.querySelector(".mv-board"), cellsL = root.querySelector("#mvCells"), tilesL = root.querySelector("#mvTiles"), fxL = root.querySelector("#mvFx");
    const movesEl = root.querySelector("#mvMoves"), scoreEl = root.querySelector("#mvScore"), top = root.querySelector(".mv-top");

    function wait(ms) { return new Promise(function (res) { timers.push(setTimeout(res, ms * SP)); }); }

    // ---------- goals header ----------
    api.title(level.name);
    api.pill("");
    api.goal.innerHTML = cfg.goals.map(function (g, i) {
      const icon = g.t === "score" ? "star" : g.t === "color" ? g.k : g.t === "jelly" ? "jelly" : "lantern";
      const label = g.t === "score" ? "نقاط" : g.t === "color" ? AL.Gems.NAMES[g.k] : g.t === "jelly" ? "هلام" : "فوانيس";
      return '<div class="gchip" data-i="' + i + '">' + AL.Gems.icon(icon) + '<span class="gl">' + label + '</span><b class="gv"></b><i class="ck"></i></div>';
    }).join("");
    const chips = api.goal.querySelectorAll(".gchip");
    function have(g) { return g.t === "score" ? Math.min(vp.score, g.n) : g.t === "color" ? Math.min(vp.col[g.k], g.n) : g.t === "jelly" ? Math.min(vp.jelly, jTotal) : Math.min(vp.drop, g.n); }
    function need(g) { return g.t === "jelly" ? jTotal : g.n; }
    function showGoals() {
      cfg.goals.forEach(function (g, i) {
        const h = have(g), n = need(g), c = chips[i];
        c.querySelector(".gv").textContent = h + "/" + n;
        c.classList.toggle("done", h >= n);
      });
      movesEl.textContent = movesLeft;
      movesEl.parentNode.classList.toggle("low", movesLeft <= 3);
      scoreEl.textContent = vp.score;
    }

    // ---------- board ----------
    function pos(el, r, c) { el.style.transform = "translate(" + (c * cell) + "px," + (r * cell) + "px)"; el.dataset.r = r; el.dataset.c = c; }
    function paint(el, t) { el.dataset.k = t.k; el.dataset.sp = t.sp || 0; el.firstChild.innerHTML = AL.Gems.tile(t.k, t.sp); }
    function addTile(t, r, c, cls) {
      const el = document.createElement("div");
      el.className = "mv-tile" + (cls ? " " + cls : "");
      el.innerHTML = '<div class="g"></div>';
      paint(el, t);
      pos(el, r, c);
      tilesL.appendChild(el);
      els[t.id] = el;
      return el;
    }
    function drawCells() {
      cellsL.innerHTML = "";
      for (let r = 0; r < H; r++) for (let c = 0; c < W; c++) {
        if (!s.m[r][c]) continue;
        const d = document.createElement("div");
        d.className = "mv-cell " + ((r + c) % 2 ? "b" : "a");
        d.style.transform = "translate(" + (c * cell) + "px," + (r * cell) + "px)";
        d.dataset.r = r; d.dataset.c = c;
        cellsL.appendChild(d);
      }
      for (let r = 0; r < H; r++) for (let c = 0; c < W; c++) setJelly(r, c);
    }
    function setJelly(r, c) {
      const d = cellsL.querySelector('[data-r="' + r + '"][data-c="' + c + '"]');
      if (!d) return;
      const n = jl[r][c];
      d.classList.remove("j1", "j2", "j3");
      if (n > 0) d.classList.add("j" + n);
    }
    function layout() {
      const hw = host.clientWidth, hh = host.clientHeight;
      if (!hw || !hh) return;
      const next = Math.max(26, Math.min(66, Math.floor(Math.min((hw - 18) / W, (hh - top.offsetHeight - 30) / H))));
      if (next === cell && board.style.width) return;
      cell = next;
      board.style.width = W * cell + "px"; board.style.height = H * cell + "px";
      board.style.setProperty("--cell", cell + "px");
      root.classList.add("still");
      drawCells();
      Object.keys(els).forEach(function (id) { const el = els[id]; pos(el, +el.dataset.r, +el.dataset.c); });
      void root.offsetWidth;
      root.classList.remove("still");
    }
    for (let r = 0; r < H; r++) for (let c = 0; c < W; c++) if (s.g[r][c]) addTile(s.g[r][c], r, c);
    layout();
    const ro = window.ResizeObserver ? new ResizeObserver(layout) : null;
    if (ro) ro.observe(host);
    showGoals();

    // ---------- effects ----------
    function fxEl(cls, x, y, w, h, ms) {
      const d = document.createElement("div");
      d.className = "mv-fx " + cls;
      d.style.cssText = "left:" + x + "px;top:" + y + "px;width:" + w + "px;height:" + h + "px";
      fxL.appendChild(d);
      timers.push(setTimeout(function () { d.remove(); }, ms));
      return d;
    }
    function special(t) {
      if (t.sp === "h") fxEl("beam h", 0, t.r * cell + cell * 0.15, W * cell, cell * 0.7, 520);
      else if (t.sp === "v") fxEl("beam v", t.c * cell + cell * 0.15, 0, cell * 0.7, H * cell, 520);
      else if (t.sp === "b") fxEl("ring", (t.c - 1) * cell, (t.r - 1) * cell, cell * 3, cell * 3, 520);
      else if (t.sp === "c") fxEl("flash", 0, 0, W * cell, H * cell, 600);
    }
    function floatText(txt, c, r, cls) {
      const d = fxEl("ftxt " + (cls || ""), c * cell - cell, r * cell - cell * 0.3, cell * 3, cell, 900);
      d.textContent = txt;
    }

    // ---------- playing the events ----------
    function reconcile() {
      const seen = {};
      for (let r = 0; r < H; r++) for (let c = 0; c < W; c++) {
        const t = s.g[r][c];
        if (!t) continue;
        seen[t.id] = 1;
        let el = els[t.id];
        if (!el) el = addTile(t, r, c);
        else {
          if (el.dataset.k !== String(t.k) || el.dataset.sp !== String(t.sp || 0)) paint(el, t);
          if (el.dataset.r !== String(r) || el.dataset.c !== String(c)) pos(el, r, c);
        }
      }
      Object.keys(els).forEach(function (id) { if (!seen[id]) { els[id].remove(); delete els[id]; } });
      for (let r = 0; r < H; r++) for (let c = 0; c < W; c++) { if (jl[r][c] !== s.jl[r][c]) { jl[r][c] = s.jl[r][c]; setJelly(r, c); } }
      const gs = AL.Match.goals(s);
      cfg.goals.forEach(function (g, i) { if (g.t === "score") vp.score = Math.max(vp.score, s.score); if (g.t === "jelly") vp.jelly = gs[i].have; if (g.t === "drop") vp.drop = gs[i].have; if (g.t === "color") vp.col[g.k] = Math.max(vp.col[g.k], gs[i].have); });
      vp.score = s.score; movesLeft = s.moves;
      showGoals();
    }

    async function doWave(ev) {
      let sx = 0, sy = 0, n = 0;
      ev.clear.forEach(function (t) {
        const el = els[t.id];
        if (el) { el.classList.add("out"); delete els[t.id]; timers.push(setTimeout(function () { el.remove(); }, 300)); }
        if (t.sp) special(t);
        if (t.k >= 0) vp.col[t.k]++;
        if (jl[t.r][t.c] > 0) { jl[t.r][t.c]--; vp.jelly++; setJelly(t.r, t.c); }
        sx += t.c; sy += t.r; n++;
      });
      if (n) {
        if (ev.make.length || ev.clear.some(function (t) { return t.sp; })) AL.Sfx.combo(); else AL.Sfx.pop(ev.chain);
        vp.score += ev.score;
        floatText("+" + ev.score + (ev.chain > 1 ? "  ×" + ev.chain : ""), Math.round(sx / n), Math.round(sy / n), ev.chain > 1 ? "chain" : "");
      }
      ev.drop.forEach(function (d) {
        const el = els[d.id];
        if (el) { el.classList.add("land"); delete els[d.id]; timers.push(setTimeout(function () { el.remove(); }, 700)); }
        vp.drop++;
        AL.Sfx.chime();
        fxEl("ring gold", (d.c - 0.5) * cell, (d.r - 0.5) * cell, cell * 2, cell * 2, 600);
      });
      showGoals();
      await wait(n ? 230 : 330);
      if (dead) return;
      ev.make.forEach(function (m) { addTile({ id: m.id, k: m.k, sp: m.sp }, m.r, m.c, "born"); });
      let rows = 0;
      ev.fall.forEach(function (f) {
        const el = els[f.id];
        if (!el) return;
        const d = f.r1 - f.r0;
        rows = Math.max(rows, d);
        el.style.transitionDuration = (0.13 + 0.065 * d) * SP + "s";
        pos(el, f.r1, f.c1);
      });
      ev.spawn.forEach(function (sp) {
        const el = addTile({ id: sp.id, k: sp.k, sp: 0 }, sp.r0, sp.c0, "nt");
        void el.offsetWidth;
        el.classList.remove("nt");
        const d = sp.r1 - sp.r0;
        rows = Math.max(rows, d);
        el.style.transitionDuration = (0.13 + 0.065 * d) * SP + "s";
        pos(el, sp.r1, sp.c1);
      });
      await wait(rows ? 130 + 65 * rows + 40 : 120);
    }

    async function doShuffle(ev) {
      api.toast("لا توجد حركات متاحة. خُلطت الجواهر.");
      ev.pos.forEach(function (p) { const el = els[p.id]; if (el) { el.style.transitionDuration = 0.4 * SP + "s"; pos(el, p.r, p.c); } });
      await wait(480);
    }

    async function play(events, ia, ib, a, b) {
      for (let i = 0; i < events.length && !dead; i++) {
        const ev = events[i];
        if (ev.t === "swap") {
          AL.Sfx.swap();
          movesLeft--; showGoals();
          const ea = els[ia], eb = els[ib];
          ea.style.transitionDuration = eb.style.transitionDuration = 0.17 * SP + "s";
          pos(ea, b.r, b.c); pos(eb, a.r, a.c);
          await wait(190);
        } else if (ev.t === "wave") await doWave(ev);
        else if (ev.t === "shuffle") await doShuffle(ev);
        else if (ev.t === "end") over = ev.result;
      }
      if (dead) return;
      Object.keys(els).forEach(function (id) { els[id].style.transitionDuration = ""; });
      reconcile();
    }

    async function bad(ia, ib, a, b) {
      AL.Sfx.miss();
      const ea = els[ia], eb = els[ib];
      if (!ea || !eb) return;
      ea.style.transitionDuration = eb.style.transitionDuration = 0.11 * SP + "s";
      pos(ea, b.r, b.c); pos(eb, a.r, a.c);
      await wait(130);
      pos(ea, a.r, a.c); pos(eb, b.r, b.c);
      await wait(130);
      ea.style.transitionDuration = eb.style.transitionDuration = "";
    }

    async function attempt(a, b) {
      if (busy || dead || s.over) return;
      if (b.r < 0 || b.c < 0 || b.r >= H || b.c >= W || !s.m[b.r][b.c] || !s.g[b.r][b.c] || !s.g[a.r][a.c]) return;
      busy = true; stopIdle(); clearHint();
      const ia = s.g[a.r][a.c].id, ib = s.g[b.r][b.c].id;
      const res = AL.Match.swap(s, a, b);
      if (!res.ok) await bad(ia, ib, a, b);
      else await play(res.events, ia, ib, a, b);
      busy = false;
      if (dead) return;
      if (over) { finish(); return; }
      startIdle();
    }

    function finish() {
      const result = over;
      busy = true;
      if (result === "win") {
        AL.Sfx.win();
        timers.push(setTimeout(function () { api.win({ stars: AL.Match.stars(s), note: s.moves > 0 ? "تبقّت " + s.moves + " حركات" : "في آخر حركة!" }); }, 650 * SP));
      } else {
        AL.Sfx.lose();
        timers.push(setTimeout(function () { api.lose({ note: "نفدت الحركات قبل أن تكتمل الأهداف." }); }, 650 * SP));
      }
    }

    // ---------- selection, drag, hints ----------
    function selectEl(p, on) {
      const t = s.g[p.r] && s.g[p.r][p.c], el = t && els[t.id];
      if (el) el.classList.toggle("sel", on);
    }
    function clearSel() { if (sel) selectEl(sel, false); sel = null; }
    function cellAt(e) {
      const rc = board.getBoundingClientRect();
      const c = Math.floor((e.clientX - rc.left) / cell), r = Math.floor((e.clientY - rc.top) / cell);
      if (r < 0 || c < 0 || r >= H || c >= W || !s.m[r][c] || !s.g[r][c]) return null;
      return { r: r, c: c };
    }
    function tap(p) {
      if (sel && sel.r === p.r && sel.c === p.c) { clearSel(); return; }
      if (sel && Math.abs(sel.r - p.r) + Math.abs(sel.c - p.c) === 1) { const a = sel; clearSel(); attempt(a, p); return; }
      clearSel(); sel = p; selectEl(p, true);
      AL.Sfx.tick();
    }
    board.addEventListener("pointerdown", function (e) {
      if (busy || dead || s.over) return;
      const p = cellAt(e);
      if (!p) return;
      clearHint(); stopIdle();
      press = { p: p, x: e.clientX, y: e.clientY };
      try { board.setPointerCapture(e.pointerId); } catch (x) { /* some browsers refuse */ }
    });
    board.addEventListener("pointermove", function (e) {
      if (!press) return;
      const dx = e.clientX - press.x, dy = e.clientY - press.y;
      if (Math.hypot(dx, dy) < cell * 0.38) return;
      const from = press.p;
      press = null;
      clearSel();
      attempt(from, Math.abs(dx) > Math.abs(dy) ? { r: from.r, c: from.c + (dx > 0 ? 1 : -1) } : { r: from.r + (dy > 0 ? 1 : -1), c: from.c });
    });
    board.addEventListener("pointerup", function () { if (!press) return; const p = press.p; press = null; tap(p); startIdle(); });
    board.addEventListener("pointercancel", function () { press = null; });

    function clearHint() { clearTimeout(hintT); root.querySelectorAll(".mv-tile.hint").forEach(function (e) { e.classList.remove("hint"); }); }
    function showHint() {
      if (busy || dead || s.over) return;
      const h = AL.Match.hint(s);
      if (!h) return;
      clearHint();
      h.forEach(function (q) { const t = s.g[q.r][q.c], el = t && els[t.id]; if (el) el.classList.add("hint"); });
      hintT = setTimeout(clearHint, 2600);
    }
    function stopIdle() { clearTimeout(idleT); }
    function startIdle() { stopIdle(); idleT = setTimeout(showHint, 7500); }

    api.enableHint(true);
    startIdle();
    return {
      hint: showHint,
      destroy: function () {
        dead = true; stopIdle(); clearHint();
        timers.forEach(clearTimeout);
        if (ro) ro.disconnect();
        host.innerHTML = "";
      },
      /** For tests: the live core state. */
      state: function () { return s; },
      busy: function () { return busy; },
      swap: function (a, b) { return attempt(a, b); }
    };
  }

  return { label: "تطابق الجواهر", icon: "gem", mount: mount };
})();
