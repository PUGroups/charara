/*
 * VIEW (web only): the door lock. A letter wheel (swipe or tap, like Kalimat Crash) answers religious riddles.
 * Wheel rules are in AL.Wheel, answer rules in AL.Lock; this file draws and forwards.
 * Kotlin: a Screen; the wheel is a custom Actor that calls Wheel.down/move/up from an InputListener.
 */
var AL = window.AL = window.AL || {};

AL.LockSheet = (function () {
  let root, api, wheel, box, S = 280, centers = [], have = [], tiles = [], line, active = 0, clearT = 0;
  const $ = function (id) { return document.getElementById(id); };

  function place() {
    centers = wheel.centers(S);
    const ts = wheel.tileSize(S);
    tiles.forEach(function (t, i) { t.style.left = (centers[i].x - ts / 2) + "px"; t.style.top = (centers[i].y - ts / 2) + "px"; });
  }

  function paint() {
    tiles.forEach(function (t, i) {
      t.textContent = have[i] ? wheel.letters[i] : "؟";
      t.classList.toggle("lock", !have[i]);
      t.classList.toggle("sel", wheel.sel.indexOf(i) >= 0);
    });
    line.setAttribute("points", wheel.sel.map(function (i) { return centers[i].x.toFixed(1) + "," + centers[i].y.toFixed(1); }).join(" "));
    const pv = $("preview");
    pv.textContent = wheel.word();
    if (!clearT) pv.className = "preview";
  }

  function riddle() {
    const st = api.state(), R = AL.Data.RIDDLES, r = R[active], lock = st.lock, ans = Array.from(AL.Text.norm(r.a)), done = lock.solved[active];
    $("tabs").innerHTML = R.map(function (_, i) { return '<button class="tab' + (i === active ? " on" : "") + (lock.solved[i] ? " done" : "") + '" data-i="' + i + '">' + (i + 1) + "</button>"; }).join("");
    $("rq").textContent = r.q;
    $("slots").innerHTML = ans.map(function (ch, j) {
      if (done) return '<div class="slot ok">' + ch + "</div>";
      return '<div class="slot' + (j < lock.reveal[active] ? " hint" : "") + '">' + (j < lock.reveal[active] ? ch : "") + "</div>";
    }).join("");
    const known = {};
    wheel.letters.forEach(function (c, i) { if (have[i]) known[AL.Text.norm(c)] = 1; });
    const miss = ans.filter(function (c) { return !known[c]; }).length;
    $("rnote").textContent = done ? r.note : (miss ? "ينقصك " + miss + (miss === 1 ? " حرف" : " حروف") + " لهذا اللغز. ابحث عن بقية الأشياء في الغرفة." : "");
  }

  function build() {
    const st = api.state(), w = AL.Game.wheel(st);
    if (!wheel) wheel = new AL.Wheel(w.letters);
    have = w.have;
    const body = root.querySelector(".sh-body");
    S = Math.max(200, Math.min(320, body.clientWidth - 28, Math.round(window.innerHeight * 0.42)));
    box.style.width = box.style.height = S + "px";
    const ts = wheel.tileSize(S);
    box.innerHTML = '<svg viewBox="0 0 ' + S + " " + S + '"><polyline id="lkLine" fill="none" stroke="#43bdae" stroke-width="12" stroke-linecap="round" stroke-linejoin="round" opacity=".55" points=""/></svg>' +
      w.letters.map(function () { return '<div class="tile" style="width:' + ts + "px;height:" + ts + "px;font-size:" + Math.round(ts * 0.5) + 'px"></div>'; }).join("");
    tiles = Array.prototype.slice.call(box.querySelectorAll(".tile"));
    line = box.querySelector("#lkLine");
    place(); paint(); riddle();
  }

  function submit() {
    const w = wheel.word();
    if (!w || clearT) return;
    api.run({ t: "word", word: w, now: Date.now() });
  }
  function hit(e) {
    const r = box.getBoundingClientRect(), id = wheel.tileAt(centers, S, e.clientX - r.left, e.clientY - r.top);
    return id != null && have[id] ? id : null;
  }
  function keyOk(i) { return !!have[i]; }

  return {
    init: function (a) {
      api = a; root = $("sheetLock"); box = $("wheelBox");
      root.querySelector("[data-close]").addEventListener("click", AL.LockSheet.close);
      $("tabs").addEventListener("click", function (e) { const b = e.target.closest(".tab"); if (b) { active = +b.dataset.i; riddle(); AL.Sfx.tick(); } });
      $("lkShuffle").addEventListener("click", function () { wheel.shuffle(new AL.Rng(Date.now() & 0xffff)); place(); paint(); AL.Sfx.tick(); });
      $("lkBack").addEventListener("click", function () { wheel.backspace(); paint(); });
      $("lkOk").addEventListener("click", submit);
      $("lkHint").addEventListener("click", function () { api.hint("lock", active); });
      box.addEventListener("pointerdown", function (e) {
        e.preventDefault(); if (clearT) return;
        box.setPointerCapture(e.pointerId);
        const n = wheel.sel.length, started = wheel.down(hit(e));
        if (started || wheel.sel.length !== n) AL.Sfx.letter();
        paint();
      });
      box.addEventListener("pointermove", function (e) { if (wheel.move(hit(e))) { AL.Sfx.letter(); paint(); } });
      box.addEventListener("pointerup", function () { if (wheel.up() === "submit") submit(); paint(); });
      box.addEventListener("pointercancel", function () { wheel.drag = false; });
      document.addEventListener("keydown", function (e) {
        if (root.hidden) return;
        if (e.key === "Escape") AL.LockSheet.close();
        else if (e.key === "Enter") submit();
        else if (e.key === "Backspace") { wheel.backspace(); paint(); }
        else if (wheel.key(e.key, keyOk)) { AL.Sfx.letter(); paint(); }
      });
    },
    open: function () {
      root.hidden = false; AL.Hud.hideToast();
      const st = api.state(), next = AL.Lock.nextOpen(st.lock, 0);
      if (st.lock.solved[active] && next >= 0) active = next;
      if (wheel) wheel.clear();
      build();
    },
    close: function () { root.hidden = true; if (wheel) wheel.clear(); },
    isOpen: function () { return !!root && !root.hidden; },
    active: function () { return active; },
    refresh: function () { if (AL.LockSheet.isOpen()) { build(); } },
    /** Reacts to a word result so the player sees why. */
    result: function (e) {
      const pv = $("preview");
      clearT = 1;
      if (e.t === "solved") { active = e.i; pv.className = "preview good"; AL.Sfx.right(); }
      else if (e.t === "again") { pv.className = "preview bad"; pv.textContent = "وجدتَ هذه من قبل"; AL.Sfx.wrong(); }
      else { pv.className = "preview bad"; AL.Sfx.wrong(); }
      riddle();
      setTimeout(function () { clearT = 0; wheel.clear(); paint(); }, e.t === "solved" ? 800 : 650);
    },
    /** A letter was revealed in riddle e.i. */
    hint: function (e) { active = e.i; riddle(); AL.Sfx.tick(); }
  };
})();
