/*
 * VIEW (web only): the letter wheel as a reusable component, used by the word levels and the riddle levels.
 * Swipe across the tiles or tap them one by one (like Kalimat Crash); the rules are in AL.Wheel, this file draws and forwards input.
 *   const wv = AL.WheelView.create(host, { letters, preview, placeholder, keyboard, onChange(word, sel), onSubmit(word) -> kind|null })
 *   kind = "good" | "bad" | "again" | "bonus": the view flashes it, then clears the selection.
 * Kotlin: a WheelActor (custom Actor) whose InputListener calls Wheel.down/move/up; the row of buttons is three TextButtons.
 */
var AL = window.AL = window.AL || {};

AL.WheelView = (function () {
  function create(host, o) {
    const opts = Object.assign({ preview: true, keyboard: true, buttons: true }, o);
    const wheel = new AL.Wheel(opts.letters), rng = new AL.Rng(opts.seed || 11), timers = [];
    let S = 240, centers = [], tiles = [], locked = false, dead = false, maxS = 300;

    host.innerHTML = '<div class="wv">' + (opts.preview ? '<div class="wv-pv"></div>' : "") +
      '<div class="wv-box" dir="ltr"><svg><polyline class="wv-line" fill="none" stroke="#43bdae" stroke-width="12" stroke-linecap="round" stroke-linejoin="round" opacity=".55" points=""/></svg></div>' +
      (opts.buttons ? '<div class="wv-row"><button class="btn main wv-b" data-a="ok">' + AL.UI.icon("check") + '<span>تأكيد</span></button>' +
        '<button class="btn wv-b" data-a="shuffle">' + AL.UI.icon("shuffle") + '<span>خلط</span></button>' +
        '<button class="btn wv-b" data-a="back">' + AL.UI.icon("redo") + '<span>حذف</span></button></div>' : "") + "</div>";
    const box = host.querySelector(".wv-box"), svg = box.querySelector("svg"), line = box.querySelector("polyline"), pv = host.querySelector(".wv-pv");

    function later(fn, ms) { timers.push(setTimeout(function () { if (!dead) fn(); }, ms)); }

    function place() {
      centers = wheel.centers(S);
      const ts = wheel.tileSize(S);
      tiles.forEach(function (t, i) {
        t.style.width = t.style.height = ts + "px"; t.style.fontSize = Math.round(ts * 0.5) + "px";
        t.style.left = (centers[i].x - ts / 2) + "px"; t.style.top = (centers[i].y - ts / 2) + "px";
      });
    }
    function build() {
      box.style.width = box.style.height = S + "px";
      svg.setAttribute("viewBox", "0 0 " + S + " " + S);
      tiles.forEach(function (t) { t.remove(); });
      tiles = wheel.letters.map(function (ch) {
        const d = document.createElement("div");
        d.className = "tile"; d.textContent = ch;
        box.appendChild(d);
        return d;
      });
      place(); paint();
    }
    function paint() {
      tiles.forEach(function (t, i) { t.classList.toggle("sel", wheel.sel.indexOf(i) >= 0); });
      line.setAttribute("points", wheel.sel.map(function (i) { return centers[i].x.toFixed(1) + "," + centers[i].y.toFixed(1); }).join(" "));
      if (pv && !pv.classList.contains("msg")) {
        pv.innerHTML = wheel.sel.length ? wheel.sel.map(function (i) { return "<i>" + wheel.letters[i] + "</i>"; }).join("") :
          (opts.placeholder ? '<span class="ph">' + opts.placeholder + "</span>" : "");
      }
      if (opts.onChange) opts.onChange(wheel.word(), wheel.sel.slice());
    }
    function hit(e) {
      const r = box.getBoundingClientRect();
      return wheel.tileAt(centers, S, (e.clientX - r.left) * (S / r.width), (e.clientY - r.top) * (S / r.height));
    }

    const api = {
      wheel: wheel,
      word: function () { return wheel.word(); },
      size: function () { return S; },
      /** fits the wheel into a square of at most `px` pixels */
      resize: function (px) { maxS = px; S = Math.round(Math.max(150, Math.min(320, px))); build(); },
      clear: function () { wheel.clear(); pv && (pv.className = "wv-pv"); paint(); },
      backspace: function () { if (locked) return; wheel.backspace(); AL.Sfx.tick(); paint(); },
      shuffle: function () { if (locked) return; wheel.shuffle(rng); place(); paint(); AL.Sfx.tick(); },
      submit: function () {
        if (locked) return;
        const w = wheel.word();
        if (!w) return;
        const kind = opts.onSubmit ? opts.onSubmit(w) : null;
        if (kind) api.flash(kind); else api.clear();
      },
      /** shows how the word was judged, then clears: kind "good" | "bad" | "again" | "bonus", text replaces the letters while it shows */
      flash: function (kind, text, ms) {
        locked = true;
        if (pv) {
          pv.className = "wv-pv " + kind + (text ? " msg" : "");
          if (text) pv.textContent = text;
        }
        tiles.forEach(function (t, i) { if (wheel.sel.indexOf(i) >= 0) t.classList.add(kind === "bad" ? "wrong" : "flash"); });
        later(function () {
          locked = false; wheel.clear();
          tiles.forEach(function (t) { t.classList.remove("wrong", "flash"); });
          if (pv) pv.className = "wv-pv";
          paint();
        }, ms || (kind === "good" || kind === "bonus" ? 750 : 650));
      },
      lock: function (on) { locked = !!on; },
      destroy: function () { dead = true; timers.forEach(clearTimeout); document.removeEventListener("keydown", onKey); }
    };

    box.addEventListener("pointerdown", function (e) {
      e.preventDefault();
      if (locked) return;
      try { box.setPointerCapture(e.pointerId); } catch (x) { /* synthetic events have no active pointer */ }
      const n = wheel.sel.length, started = wheel.down(hit(e));
      if (started || wheel.sel.length !== n) AL.Sfx.letter();
      paint();
    });
    box.addEventListener("pointermove", function (e) { if (!locked && wheel.move(hit(e))) { AL.Sfx.letter(); paint(); } });
    box.addEventListener("pointerup", function () { if (locked) return; const r = wheel.up(); paint(); if (r === "submit") api.submit(); });
    box.addEventListener("pointercancel", function () { wheel.drag = false; });
    if (opts.buttons) {
      host.querySelector(".wv-row").addEventListener("click", function (e) {
        const b = e.target.closest("[data-a]");
        if (!b) return;
        if (b.dataset.a === "ok") api.submit(); else if (b.dataset.a === "shuffle") api.shuffle(); else api.backspace();
      });
    }
    function onKey(e) {
      if (dead || locked || !host.isConnected || host.offsetParent === null) return;
      if (e.ctrlKey || e.metaKey || e.altKey) return;
      if (e.key === "Enter") { e.preventDefault(); api.submit(); }
      else if (e.key === "Backspace") { wheel.backspace(); paint(); }
      else if (e.key === "Escape") { wheel.clear(); paint(); }
      else if (e.key.length === 1 && wheel.key(AL.Text.norm(e.key))) { AL.Sfx.letter(); paint(); }
    }
    if (opts.keyboard) document.addEventListener("keydown", onKey);

    api.resize(opts.size || 260);
    return api;
  }
  return { create: create };
})();
