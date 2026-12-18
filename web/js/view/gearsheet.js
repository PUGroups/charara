/*
 * VIEW (web only): the machine's gear board. All rules live in AL.Gears / AL.Game; this only draws and forwards taps.
 * Kotlin: a second Screen. Board units are 400 x 260.
 */
var AL = window.AL = window.AL || {};

AL.GearSheet = (function () {
  let root, board, tray, note, api, sel = 0, hintPeg = -1;
  const B = function () { return AL.Data.BOARD; };

  function body(r, fill, stroke) {
    const hole = r * 0.28;
    return '<path d="' + AL.Art.gearPath(r) + '" fill="' + fill + '" stroke="' + (stroke || "#1a0e06") + '" stroke-width="1.8" stroke-linejoin="round"/>' +
      '<circle r="' + hole + '" fill="#10161b" stroke="#1a0e06" stroke-width="1.2"/><circle r="' + r * 0.62 + '" fill="none" stroke="#fff" stroke-width="1.2" opacity=".18"/>';
  }
  function at(x, y, cls, style, inner) { return '<g transform="translate(' + x + " " + y + ')"><g class="' + cls + '" style="' + style + '">' + inner + "</g></g>"; }
  function spinStyle(r, depth) { return "--t:" + (7 * r / 34).toFixed(2) + "s;--dir:" + (depth % 2 ? "reverse" : "normal"); }

  function status(state, res) {
    const have = AL.Game.gearsFound(state).length, used = state.placed.filter(Boolean).length;
    if (state.machine) return ["good", "اشتغلت الآلة! الطاقة تسري الآن إلى الباب."];
    if (res.jam.some(Boolean)) return ["bad", "ترسان يتصادمان لأن أسنانهما متداخلة. حرّك أحدهما إلى مسمار آخر."];
    if (used === 0) return ["", have < 3 ? "معك " + have + " من 3 تروس. ابحث عن الباقي في الغرفة." : "صِل الترس الأيسر بالأيمن: اختر ترسًا ثم المسمار الذي تتلامس عنده الأسنان."];
    const pw = res.powered.filter(Boolean).length;
    return ["", pw ? "الحركة وصلت إلى " + pw + " من التروس، ولم تصل إلى الترس الأيمن بعد." : "لم يلامس أي ترس الترس الأيسر بعد. قرّب ترسًا منه."];
  }

  function refresh() {
    const state = api.state(), b = B(), res = AL.Gears.evaluate(b, state.placed);
    let s = '<rect width="400" height="260" fill="#10161b"/>';
    [[12, 12], [388, 12], [12, 248], [388, 248]].forEach(function (p) { s += '<circle cx="' + p[0] + '" cy="' + p[1] + '" r="3.4" fill="#5d6a75"/>'; });
    s += '<rect x="3" y="3" width="394" height="254" rx="10" fill="none" stroke="#26303a" stroke-width="3"/>';
    s += at(b.src.x, b.src.y, "spin", spinStyle(34, 0), body(34, "url(#gCopper)")) + '<path transform="translate(' + b.src.x + " " + b.src.y + ')" d="M-4 -13 L6 -13 L1 -2 L7 -2 L-5 14 L-2 3 L-8 3Z" fill="#ffe08a" stroke="#6b4511" stroke-width="1"/>';
    s += at(b.dst.x, b.dst.y, res.dstPowered ? "spin" : "", res.dstPowered ? spinStyle(34, res.dstDepth) : "", body(34, "url(#gSteel)", res.dstPowered ? "#43bdae" : null)) +
      '<path transform="translate(' + b.dst.x + " " + b.dst.y + ')" d="M-9 0 H9 M3 -7 L9 0 L3 7" fill="none" stroke="#ffe08a" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"/>';
    s += '<text x="' + b.src.x + '" y="' + (b.src.y + 56) + '" text-anchor="middle" font-size="12" fill="#8fa0ad">مصدر الحركة</text><text x="' + b.dst.x + '" y="' + (b.dst.y + 56) + '" text-anchor="middle" font-size="12" fill="#8fa0ad">إلى الباب</text>';
    b.pegs.forEach(function (p, i) {
      const r = state.placed[i];
      if (r > 0) {
        const jam = res.jam[i], pw = res.powered[i];
        s += at(p.x, p.y, jam ? "jamg" : (pw ? "spin" : ""), pw ? spinStyle(r, res.depth[i]) : "", body(r, jam ? "#c85a4a" : "url(#gSteel)", pw ? "#43bdae" : null));
      }
    });
    b.pegs.forEach(function (p, i) {
      const h = hintPeg === i, up = sel > 0 && !state.placed[i];
      s += (state.placed[i] ? "" : '<circle cx="' + p.x + '" cy="' + p.y + '" r="11" fill="none" stroke="' + (h ? "#ffe08a" : (up ? "#e9bb62" : "#7b6532")) + '" stroke-width="' + (h ? 3 : 1.6) + '" stroke-dasharray="3 3"/>') +
        '<circle cx="' + p.x + '" cy="' + p.y + '" r="4.2" fill="' + (h ? "#ffe08a" : "#d4a23c") + '" stroke="#1a0e06" stroke-width="1"/>';
      if (h) s += '<g transform="translate(' + p.x + " " + p.y + ')"><circle class="hring" r="20"/></g>';
    });
    if (state.machine) s += '<g transform="translate(' + b.src.x + " " + b.src.y + ')"><circle class="gglow" r="40"/></g><g transform="translate(' + b.dst.x + " " + b.dst.y + ')"><circle class="gglow" r="40"/></g>';
    board.innerHTML = s;

    const have = AL.Game.gearsFound(state);
    tray.innerHTML = b.radii.map(function (r) {
      const found = have.indexOf(r) >= 0;
      return '<button class="gbtn' + (found ? "" : " miss") + (state.placed.indexOf(r) >= 0 ? " used" : "") + (sel === r ? " sel" : "") + '" data-r="' + r + '" aria-label="ترس"><svg viewBox="-46 -46 92 92">' + AL.Art.item({ kind: "gear", r: r }) + "</svg></button>";
    }).join("");
    const st = status(state, res);
    note.className = "note " + st[0];
    if (!note.dataset.hold || state.machine) note.textContent = st[1];
  }

  function say(cls, msg) {
    note.className = "note " + cls; note.textContent = msg; note.dataset.hold = "1";
    setTimeout(function () { delete note.dataset.hold; if (AL.GearSheet.isOpen()) refresh(); }, 2200);
  }

  return {
    init: function (a) {
      api = a; root = document.getElementById("sheetGears"); board = document.getElementById("board"); tray = document.getElementById("gearTray"); note = document.getElementById("gearNote");
      root.querySelector("[data-close]").addEventListener("click", AL.GearSheet.close);
      document.getElementById("gearHint").addEventListener("click", function () { api.hint("gears"); });
      document.getElementById("gearReset").addEventListener("click", function () {
        const st = api.state();
        st.placed.forEach(function (r, i) { if (r > 0) api.run({ t: "place", peg: i, r: 0 }); });
        sel = 0; hintPeg = -1; refresh();
      });
      tray.addEventListener("click", function (e) {
        const b = e.target.closest(".gbtn");
        if (!b) return;
        const r = +b.dataset.r, st = api.state();
        if (AL.Game.gearsFound(st).indexOf(r) < 0) { say("", "لم تجد هذا الترس بعد. ابحث عنه في الغرفة."); return; }
        const peg = st.placed.indexOf(r);
        if (peg >= 0) { api.run({ t: "place", peg: peg, r: 0 }); return; }
        sel = sel === r ? 0 : r; hintPeg = -1; AL.Sfx.tick(); refresh();
      });
      board.addEventListener("click", function (e) {
        const rc = board.getBoundingClientRect(), x = (e.clientX - rc.left) * 400 / rc.width, y = (e.clientY - rc.top) * 260 / rc.height, st = api.state();
        let best = -1, bd = 1e9;
        B().pegs.forEach(function (p, i) {
          const d = Math.hypot(p.x - x, p.y - y), lim = st.placed[i] > 0 ? st.placed[i] : 26;
          if (d < lim && d < bd) { bd = d; best = i; }
        });
        if (best < 0) { sel = 0; refresh(); return; }
        if (sel > 0) { const r = sel; sel = 0; hintPeg = -1; api.run({ t: "place", peg: best, r: r }); }
        else if (st.placed[best] > 0) api.run({ t: "place", peg: best, r: 0 });
        else say("", "اختر ترسًا من الأسفل أولًا، ثم المسمار.");
      });
    },
    open: function () { root.hidden = false; sel = 0; hintPeg = -1; AL.Hud.hideToast(); refresh(); },
    close: function () { root.hidden = true; },
    isOpen: function () { return !!root && !root.hidden; },
    refresh: function () { if (AL.GearSheet.isOpen()) refresh(); },
    /** The hint says which gear goes on which peg: select it and light the peg. */
    hint: function (peg, r) { sel = r; hintPeg = peg; refresh(); say("", "ضع الترس المحدد على المسمار المضيء."); }
  };
})();
