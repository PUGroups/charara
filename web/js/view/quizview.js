/*
 * VIEW (web only): the riddle levels. One riddle at a time: read the clue, form the answer on the letter wheel (swipe or tap).
 * The slots above the wheel show the letters as they are chosen; a full selection is checked at once. Hints reveal letters in the slots.
 * Rules are in AL.Quiz, the wheel in AL.WheelView.
 * Kotlin: a RiddleScreen (clue Label, slot Table, WheelActor); the "next" panel is a second Table swapped in.
 */
var AL = window.AL = window.AL || {};
AL.Games = AL.Games || {};

AL.Games.riddle = (function () {
  const reduce = window.matchMedia && matchMedia("(prefers-reduced-motion: reduce)").matches;

  function mount(host, level, api) {
    const cfg = AL.Data.QUIZ[level.ref], st = AL.Quiz.create(cfg), total = cfg.riddles.length, timers = [];
    let dead = false, over = false, wv = null, ro = null, wheelH = 0;

    host.innerHTML = '<div class="qz"><div class="qz-card"><div class="qz-no"></div><p class="qz-q"></p></div>' +
      '<div class="qz-slots" dir="rtl"></div><div class="qz-wheel"></div></div>';
    const card = host.querySelector(".qz-q"), no = host.querySelector(".qz-no"), slotsEl = host.querySelector(".qz-slots"), wheelHost = host.querySelector(".qz-wheel");

    api.title(level.name);
    api.pill("");
    api.enableHint(true);
    api.goal.innerHTML = '<div class="gchip" id="qzN"><span class="gl">اللغز</span><b class="gv"></b></div>' +
      '<div class="gchip" id="qzS"><span class="gl">النجوم</span><span class="qs">' + [0, 1, 2].map(function () { return AL.UI.icon("star"); }).join("") + "</span></div>";
    const chipN = api.goal.querySelector("#qzN .gv"), chipS = api.goal.querySelector("#qzS .qs");

    function later(fn, ms) { timers.push(setTimeout(function () { if (!dead) fn(); }, ms)); }
    function ans() { return Array.from(AL.Quiz.answer(cfg, st.at)); }

    function chips() {
      chipN.textContent = (st.at + 1) + "/" + total;
      const p = AL.Quiz.potential(st);
      Array.prototype.forEach.call(chipS.querySelectorAll("svg"), function (s, i) { s.classList.toggle("on", i < p); });
    }

    // ---------- slots ----------
    function paintSlots(word) {
      const a = ans(), solved = st.solved[st.at], typed = Array.from(word || "");
      slotsEl.innerHTML = a.map(function (ch, k) {
        if (solved) return '<div class="qz-s ok" style="animation-delay:' + (k * 70) + 'ms">' + ch + "</div>";
        if (k < typed.length) return '<div class="qz-s typed">' + typed[k] + "</div>";
        if (k < st.reveal[st.at]) return '<div class="qz-s hint">' + ch + "</div>";
        return '<div class="qz-s"></div>';
      }).join("");
    }

    // ---------- one riddle ----------
    function fit() {
      if (dead || !wv) return;
      const w = wheelHost.clientWidth, h = wheelHost.clientHeight;
      if (!w || !h) return;
      wv.resize(Math.max(150, Math.min(300, w - 24, h - 8 - 46)));
    }
    function buildWheel() {
      wheelHost.style.minHeight = "";
      const a = ans();
      wv = AL.WheelView.create(wheelHost, {
        letters: AL.Quiz.ring(cfg, st.at), preview: false, seed: level.ref * 17 + st.at, size: 240,
        onChange: function (word) {
          paintSlots(word);
          if (wv && wv.wheel.tap && wv.wheel.sel.length === a.length) later(function () { if (wv && !over) wv.submit(); }, 260);
        },
        onSubmit: judged
      });
      wv.wheel.max = a.length;
      fit();
    }
    function showRiddle() {
      const r = cfg.riddles[st.at];
      no.textContent = "اللغز " + (st.at + 1) + " من " + total;
      card.textContent = r.q;
      host.querySelector(".qz-card").classList.remove("in"); void host.offsetWidth; host.querySelector(".qz-card").classList.add("in");
      paintSlots("");
      chips();
      buildWheel();
    }

    function judged(word) {
      if (over) return null;
      const r = AL.Quiz.submit(st, cfg, word);
      chips();
      if (r.r === "right") {
        AL.Sfx.right();
        paintSlots("");
        later(solvedPanel, reduce ? 200 : 650);
        wv.lock(true);
        return null;
      }
      if (r.r === "wrong" || r.r === "short") {
        AL.Sfx.wrong();
        slotsEl.classList.remove("bad"); void slotsEl.offsetWidth; slotsEl.classList.add("bad");
        return "bad";
      }
      return null;
    }

    function solvedPanel() {
      wheelH = wheelHost.offsetHeight;
      wv.destroy(); wv = null;
      const last = AL.Quiz.done(st), r = cfg.riddles[st.at];
      wheelHost.style.minHeight = wheelH + "px";
      wheelHost.innerHTML = '<div class="qz-done"><p class="qz-nt">' + r.note + '</p><button class="btn main" id="qzNext">' + (last ? "عرض النتيجة" : "اللغز التالي") + "</button></div>";
      wheelHost.querySelector("#qzNext").addEventListener("click", function () {
        if (last) finish();
        else { AL.Quiz.next(st); showRiddle(); }
      });
    }

    function finish() {
      if (over) return;
      over = true;
      const stars = AL.Quiz.stars(st), m = AL.Quiz.mistakes(st), parts = ["أجبتَ عن كل الألغاز."];
      parts.push(m === 0 ? "بلا أخطاء ولا تلميحات!" : "عدد الأخطاء والتلميحات: " + m + ".");
      if (stars < 3) parts.push("للنجوم الثلاث: لا تزد على خطأ أو تلميح واحد.");
      api.win({ stars: stars, note: parts.join(" ") });
    }

    function hint() {
      if (over || st.solved[st.at]) return;
      const h = AL.Quiz.hint(st, cfg);
      if (!h) { api.toast("لا مزيد من التلميحات لهذا اللغز."); return; }
      AL.Sfx.lift();
      paintSlots(wv ? wv.word() : "");
      chips();
      if (AL.Quiz.mistakes(st) === 2) api.toast("بعد خطأ أو تلميح واحد لن تنال النجوم الثلاث.", 2600);
    }

    ro = window.ResizeObserver ? new ResizeObserver(fit) : null;
    if (ro) ro.observe(host); else window.addEventListener("resize", fit);
    showRiddle();

    return {
      cfg: cfg,
      state: function () { return st; },
      /** test hook: answers as if typed; returns the verdict */
      type: function (w) { return judged(w); },
      next: function () { const b = host.querySelector("#qzNext"); if (b) b.click(); },
      hint: hint,
      destroy: function () {
        dead = true; timers.forEach(clearTimeout);
        if (ro) ro.disconnect(); else window.removeEventListener("resize", fit);
        if (wv) wv.destroy();
        host.innerHTML = "";
      }
    };
  }
  return { label: "ألغاز", mount: mount };
})();
