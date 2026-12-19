/*
 * VIEW (web only): the "lost things" levels. A themed room fills the screen; the tray below names the things to find (a silhouette until found).
 * Tap a thing: it flies to its chip. A wrong tap makes a ripple and costs a point; the hint button circles the next missing thing (with a cooldown).
 * Rules are in AL.Hidden, the pictures come from AL.Art.hiddenScene. Taps become scene coordinates, the only thing the core needs.
 * Kotlin: a Stage with the room as one Image (or layered Actors), a Table of chips, an InputListener that unprojects the tap.
 */
var AL = window.AL = window.AL || {};
AL.Games = AL.Games || {};

AL.Games.hidden = (function () {
  const NS = "http://www.w3.org/2000/svg";
  const reduce = window.matchMedia && matchMedia("(prefers-reduced-motion: reduce)").matches;

  /** "3 seconds" in Arabic (1: واحدة, 2: مثنى, 3-10: جمع قلة, then singular) */
  function secs(n) { return n === 1 ? "ثانية واحدة" : n === 2 ? "ثانيتين" : n <= 10 ? n + " ثوانٍ" : n + " ثانية"; }

  function mount(host, level, api) {
    const cfg = AL.Data.HIDDEN[level.ref], st = AL.Hidden.create(cfg), things = AL.Hidden.place(cfg), total = things.length, timers = [], flies = [];
    let dead = false, over = false, k = 1, press = null, ring = null, lastP = 3, ro = null;

    host.innerHTML = '<div class="ho"><div class="ho-sc"><svg class="ho-svg" viewBox="0 0 ' + cfg.w + " " + cfg.h + '" role="img" aria-label="مشهد: ' + cfg.name + '"></svg></div>' +
      '<div class="ho-tray" style="--n:' + total + '" aria-label="الأشياء المطلوبة"></div></div>';
    const sc = host.querySelector(".ho-sc"), svg = host.querySelector(".ho-svg"), tray = host.querySelector(".ho-tray");

    AL.Art.mountDefs();
    const art = AL.Art.hiddenScene(cfg);
    svg.innerHTML = "<g>" + art.back + '</g><g id="hoItems">' + art.items + '</g><g pointer-events="none">' + art.front + '</g><g id="hoFx" pointer-events="none"></g>';
    const fx = svg.querySelector("#hoFx");
    tray.innerHTML = things.map(function (t) {
      return '<div class="chip"><svg viewBox="-50 -50 100 100">' + AL.Art.item(t) + '</svg><span class="nm">' + t.name + "</span></div>";
    }).join("");

    api.title(level.name);
    api.pill("");
    api.enableHint(true);
    api.goal.innerHTML = '<div class="gchip" id="hoN"><span class="gl">وجدتَ</span><b class="gv"></b></div>' +
      '<div class="gchip" id="hoS"><span class="gl">النجوم</span><span class="qs">' + [0, 1, 2].map(function () { return AL.UI.icon("star"); }).join("") + "</span></div>";
    const chipN = api.goal.querySelector("#hoN .gv"), chipS = api.goal.querySelector("#hoS .qs");

    function later(fn, ms) { timers.push(setTimeout(function () { if (!dead) fn(); }, ms)); }
    function el(tag, attrs, parent) {
      const e = document.createElementNS(NS, tag);
      Object.keys(attrs || {}).forEach(function (a) { e.setAttribute(a, attrs[a]); });
      (parent || fx).appendChild(e);
      return e;
    }
    function at(x, y) { return el("g", { transform: "translate(" + x + " " + y + ")" }); }

    function chips() {
      chipN.textContent = (total - AL.Hidden.left(st)) + "/" + total;
      const p = AL.Hidden.potential(st);
      Array.prototype.forEach.call(chipS.querySelectorAll("svg"), function (s, i) { s.classList.toggle("on", i < p); });
      if (p < lastP && !over) {
        lastP = p;
        api.toast(p === 2 ? "لن تنال النجوم الثلاث الآن، والنجمتان ما زالتا ممكنتين." : "بقيت لك نجمة واحدة على الأقل. أكمل البحث.", 2600);
      }
    }

    // ---------- fitting: the whole room is always visible ----------
    function fit() {
      if (dead) return;
      const w = sc.clientWidth, h = sc.clientHeight;
      if (!w || !h) return;
      k = Math.min(w / cfg.w, h / cfg.h);
      svg.style.width = Math.floor(cfg.w * k) + "px";
      svg.style.height = Math.floor(cfg.h * k) + "px";
    }

    // ---------- effects ----------
    function burst(x, y) {
      const g = at(x, y);
      for (let i = 0; i < 10; i++) {
        const a = i * Math.PI / 5, d = 55 + (i % 3) * 18, c = el("circle", { r: i % 2 ? 4 : 6, fill: i % 2 ? "#fff3c4" : "#ffd45a" }, g);
        if (c.animate && !reduce) c.animate([{ transform: "translate(0px,0px) scale(1)", opacity: 1 }, { transform: "translate(" + (d * Math.cos(a)) + "px," + (d * Math.sin(a)) + "px) scale(.2)", opacity: 0 }], { duration: 650, easing: "ease-out" });
      }
      later(function () { g.remove(); }, 700);
    }
    function ripple(x, y) {
      const g = at(x, y);
      el("circle", { class: "ripple", r: 40 }, g);
      later(function () { g.remove(); }, 600);
    }
    function clearRing() { if (ring) { ring.g.remove(); ring.chip.classList.remove("hl"); ring = null; } }
    function showRing(i, x, y) {
      clearRing();
      const g = at(x, y), chip = tray.children[i];
      el("circle", { class: "hring", r: 50 }, g); el("circle", { class: "hring b", r: 50 }, g);
      chip.classList.add("hl");
      ring = { i: i, g: g, chip: chip };
      later(function () { if (ring && ring.g === g) clearRing(); }, 5200);
    }

    /** The thing leaves the room and lands on its chip. */
    function collect(i) {
      const t = things[i], g = svg.querySelector("#ho-" + t.id + " .thing"), chip = tray.children[i];
      const land = function () { chip.classList.add("on", "pop"); later(function () { chip.classList.remove("pop"); }, 750); };
      if (g) { g.classList.add("got"); later(function () { g.classList.add("gone"); }, reduce ? 0 : 470); }
      burst(t.x, t.y);
      if (reduce || !chip.getBoundingClientRect || !document.body.animate) { land(); return; }
      const r = svg.getBoundingClientRect(), c = chip.getBoundingClientRect(), size = Math.max(54, 100 * k * t.s);
      const x0 = r.left + t.x * k - size / 2, y0 = r.top + t.y * k - size / 2, x1 = c.left + c.width / 2 - size / 2, y1 = c.top + c.height / 2 - size / 2;
      const fly = document.createElement("div");
      fly.style.cssText = "position:fixed;left:0;top:0;width:" + size + "px;height:" + size + "px;pointer-events:none;z-index:45";
      fly.innerHTML = '<svg viewBox="-50 -50 100 100" width="100%" height="100%" style="transform:rotate(' + t.rot + 'deg)">' + AL.Art.item(t) + "</svg>";
      document.body.appendChild(fly);
      flies.push(fly);
      const a = fly.animate([
        { transform: "translate(" + x0 + "px," + y0 + "px) scale(1)", opacity: 1 },
        { transform: "translate(" + x0 + "px," + (y0 - 30) + "px) scale(1.3)", opacity: 1, offset: 0.28 },
        { transform: "translate(" + x1 + "px," + y1 + "px) scale(.42)", opacity: 0.95 }
      ], { duration: 760, easing: "cubic-bezier(.4,.1,.2,1)", fill: "forwards" });
      a.onfinish = function () { fly.remove(); land(); };
    }

    // ---------- play ----------
    /** A tap at scene point (x, y); also the test hook. @returns {{r:string,i:number}|null} */
    function tap(x, y) {
      if (over || dead) return null;
      const r = AL.Hidden.tap(st, cfg, x, y);
      if (r.r === "found") {
        AL.Sfx.found();
        if (ring && ring.i === r.i) clearRing();
        collect(r.i);
        chips();
        if (AL.Hidden.done(st)) later(finish, reduce ? 400 : 1150);
      } else if (r.r === "miss") {
        AL.Sfx.miss();
        ripple(x, y);
        chips();
      } else {
        AL.Sfx.tick();
      }
      return r;
    }

    function finish() {
      if (over) return;
      over = true;
      clearRing();
      const stars = AL.Hidden.stars(st), parts = ["وجدتَ كل الأشياء المطلوبة."];
      if (st.misses + st.hints === 0) parts.push("بلا لمسة خاطئة ولا تلميح!");
      else parts.push("اللمسات الخاطئة: " + st.misses + "، والتلميحات: " + st.hints + ".");
      if (stars < 3) parts.push("للنجوم الثلاث: لا تتجاوز 8 نقاط (اللمسة الخاطئة نقطة والتلميح ثلاث نقاط).");
      api.win({ stars: stars, note: parts.join(" ") });
    }

    function hint() {
      if (over || dead) return;
      const h = AL.Hidden.hint(st, cfg, Date.now());
      if (h.r === "cool") { api.toast("التلميح التالي بعد " + secs(Math.ceil(h.left / 1000)) + ".", 1800); return; }
      if (h.r !== "ok") return;
      AL.Sfx.lift();
      showRing(h.i, h.x, h.y);
      chips();
    }

    function onDown(e) { press = { x: e.clientX, y: e.clientY }; }
    function onUp(e) {
      const s = press; press = null;
      if (!s || Math.hypot(e.clientX - s.x, e.clientY - s.y) > 12) return;
      const r = svg.getBoundingClientRect();
      if (!r.width) return;
      tap((e.clientX - r.left) / r.width * cfg.w, (e.clientY - r.top) / r.height * cfg.h);
    }
    svg.addEventListener("pointerdown", onDown);
    svg.addEventListener("pointerup", onUp);
    svg.addEventListener("pointercancel", function () { press = null; });

    ro = window.ResizeObserver ? new ResizeObserver(fit) : null;
    if (ro) ro.observe(sc); else window.addEventListener("resize", fit);
    fit();
    chips();

    return {
      cfg: cfg,
      state: function () { return st; },
      things: function () { return things; },
      /** test hooks */
      tap: tap,
      tapThing: function (i) { return tap(things[i].x, things[i].y); },
      scale: function () { return k; },
      hint: hint,
      destroy: function () {
        dead = true; timers.forEach(clearTimeout);
        flies.forEach(function (f) { f.remove(); });
        if (ro) ro.disconnect(); else window.removeEventListener("resize", fit);
        host.innerHTML = "";
      }
    };
  }
  return { label: "أشياء ضائعة", mount: mount };
})();
