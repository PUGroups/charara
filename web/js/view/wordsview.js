/*
 * VIEW (web only): the word levels. A small crossword fills in as the player forms words on the letter wheel (swipe or tap),
 * extra words from the same letters count as bonus words. The rules are in AL.Words, the wheel in AL.WheelView.
 * Grid columns are mirrored for right-to-left reading: x = (w - 1 - c) * cell.
 * Kotlin: a WordsScreen (a Table of cell Actors + the WheelActor); reveal() is a SequenceAction per letter.
 */
var AL = window.AL = window.AL || {};
AL.Games = AL.Games || {};

AL.Games.words = (function () {
  const reduce = window.matchMedia && matchMedia("(prefers-reduced-motion: reduce)").matches;

  function plural(n) {
    if (n === 1) return "كلمة إضافية واحدة";
    if (n === 2) return "كلمتين إضافيتين";
    return n + (n <= 10 ? " كلمات إضافية" : " كلمة إضافية");
  }

  function mount(host, level, api) {
    const cfg = AL.Data.WORDS[level.ref], st = AL.Words.create(cfg), W = cfg.w, H = cfg.h;
    const timers = [], els = {}, owners = {};
    let dead = false, over = false, cell = 40, wv = null, ro = null;

    host.innerHTML = '<div class="wd"><div class="wd-gridbox"><div class="wd-grid" dir="ltr"></div></div><div class="wd-wheel"></div></div>';
    const grid = host.querySelector(".wd-grid"), wheelHost = host.querySelector(".wd-wheel");

    api.title(level.name);
    api.pill("");
    api.enableHint(true);
    api.goal.innerHTML = '<div class="gchip" id="wdW"><span class="gl">الكلمات</span><b class="gv"></b><i class="ck"></i></div>' +
      '<button class="gchip" id="wdB"><span class="gl">كلمات إضافية</span><b class="gv">0</b></button>';
    const chipW = api.goal.querySelector("#wdW"), chipB = api.goal.querySelector("#wdB");

    function later(fn, ms) { timers.push(setTimeout(function () { if (!dead) fn(); }, ms)); }

    // ---------- the crossword ----------
    cfg.words.forEach(function (x, i) {
      AL.Words.cells(cfg, i).forEach(function (p) {
        const k = AL.Words.key(p.r, p.c);
        (owners[k] = owners[k] || []).push(i);
        if (els[k]) return;
        const d = document.createElement("div");
        d.className = "wd-c";
        grid.appendChild(d);
        els[k] = d;
      });
    });
    function layoutGrid() {
      grid.style.width = W * cell + "px"; grid.style.height = H * cell + "px";
      Object.keys(els).forEach(function (k) {
        const r = Math.floor(k / 32), c = k % 32, d = els[k];
        d.style.left = ((W - 1 - c) * cell + 1) + "px"; d.style.top = (r * cell + 1) + "px";
        d.style.width = d.style.height = (cell - 2) + "px";
        d.style.fontSize = Math.round(cell * 0.56) + "px";
        d.style.borderRadius = Math.round(cell * 0.2) + "px";
      });
    }
    /** writes every newly visible letter into the grid, one after another (the cascade makes a found word easy to follow) */
    function sync(step) {
      const sh = AL.Words.shown(st, cfg);
      let n = 0;
      Object.keys(els).forEach(function (k) {
        const d = els[k], isFound = owners[k].some(function (i) { return st.found[i]; });
        d.classList.toggle("on", isFound);
        d.classList.toggle("hint", !isFound && !!st.hinted[k]);
      });
      // order the new letters by word, first letter first
      const order = [];
      cfg.words.forEach(function (x, i) {
        AL.Words.cells(cfg, i).forEach(function (p) { const k = AL.Words.key(p.r, p.c); if (sh[k] != null && !els[k].textContent && order.indexOf(k) < 0) order.push(k); });
      });
      order.forEach(function (k) {
        const d = els[k], at = (n++) * (step == null ? 70 : step) * (reduce ? 0.3 : 1);
        later(function () {
          d.textContent = sh[k];
          d.classList.remove("pop"); void d.offsetWidth; d.classList.add("pop");
        }, at);
      });
      return order.length;
    }
    function chips() {
      const f = cfg.words.length - AL.Words.left(st);
      chipW.querySelector(".gv").textContent = f + "/" + cfg.words.length;
      chipW.classList.toggle("done", f === cfg.words.length);
      chipB.querySelector(".gv").textContent = st.bonus.length;
    }

    // ---------- the wheel ----------
    function fit() {
      if (dead) return;
      const bw = host.clientWidth, bh = host.clientHeight;
      if (!bw || !bh) return;
      cell = Math.min(56, Math.floor((bw - 28) / W));
      let S = Math.min(300, bw - 40);
      const Smin = cfg.letters.length > 6 ? 212 : 192;   // keeps every tile at least ~42 px wide
      const extra = 44 + 8 + 8 + 44 + 22;                 // preview + gaps + button row + paddings
      const need = function () { return H * cell + 18 + S + extra; };
      while (need() > bh && cell > 40) cell--;
      while (need() > bh && S > Smin) S -= 4;
      while (need() > bh && cell > 30) cell--;
      while (need() > bh && S > 150) S -= 4;
      layoutGrid();
      wv.resize(S);
    }

    function judged(word) {
      if (over) return null;
      const r = AL.Words.submit(st, cfg, word);
      if (r.r === "word") {
        AL.Sfx.found();
        sync(); chips();
        if (AL.Words.done(st)) finish();
        return "good";
      }
      if (r.r === "bonus") {
        AL.Sfx.chime(); chips();
        chipB.classList.remove("bump"); void chipB.offsetWidth; chipB.classList.add("bump");
        wv.flash("bonus", "كلمة إضافية!", 900);
        return null;
      }
      if (r.r === "again") { AL.Sfx.miss(); wv.flash("again", "وجدتَها من قبل", 800); return null; }
      if (r.r === "short") { AL.Sfx.wrong(); wv.flash("bad", "ثلاثة حروف على الأقل", 800); return null; }
      AL.Sfx.wrong();
      return "bad";
    }

    function finish() {
      over = true;
      wv.lock(true);
      const stars = AL.Words.stars(st, cfg), nb = st.bonus.length, parts = ["أتممتَ كل كلمات الشبكة."];
      if (nb) parts.push("وعثرتَ على " + plural(nb) + ".");
      if (stars === 1) parts.push("لنجوم أكثر: أنهِ المرحلة بتلميح واحد على الأكثر.");
      else if (stars === 2) parts.push("للنجمة الثالثة: ابحث عن كلمتين إضافيتين من الحروف نفسها.");
      later(function () { api.win({ stars: stars, note: parts.join(" ") }); }, reduce ? 500 : 1100);
    }

    function hint() {
      if (over) return;
      const h = AL.Words.hint(st, cfg);
      if (!h) { api.toast("لا توجد حروف مخفية."); return; }
      AL.Sfx.lift();
      sync(); chips();
      const d = els[AL.Words.key(h.r, h.c)];
      d.classList.remove("glow"); void d.offsetWidth; d.classList.add("glow");
      if (AL.Words.done(st)) finish();
      else if (st.hints === 2) api.toast("بعد تلميحين لن تنال أكثر من نجمة واحدة.", 2600);
    }

    chipB.addEventListener("click", function () {
      api.toast(st.bonus.length ? "الكلمات الإضافية: " + st.bonus.join("، ") : "ابحث عن كلمات أخرى تُكوَّن من الحروف نفسها لتكسب كلمات إضافية.", 3200);
    });

    wv = AL.WheelView.create(wheelHost, { letters: cfg.letters, seed: level.ref * 31 + 5, onSubmit: judged, size: 240, placeholder: "مرّر فوق الحروف أو المسها لتكوين كلمة" });
    ro = window.ResizeObserver ? new ResizeObserver(fit) : null;
    if (ro) ro.observe(host); else window.addEventListener("resize", fit);
    fit(); chips();

    return {
      cfg: cfg,
      state: function () { return st; },
      /** test hook: forms a word as if swiped */
      type: function (w) { return judged(w); },
      hint: hint,
      destroy: function () {
        dead = true; timers.forEach(clearTimeout);
        if (ro) ro.disconnect(); else window.removeEventListener("resize", fit);
        wv.destroy();
        host.innerHTML = "";
      }
    };
  }
  return { label: "عجلة الكلمات", mount: mount };
})();
