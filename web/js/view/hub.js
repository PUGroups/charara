/*
 * VIEW (web only): the palace. A 3D room you can turn with a finger, a bar of the places in it, and a panel to choose a look and
 * pay for it with stars. The rules (what is owned, what it costs) live in AL.Store; this file only shows them.
 * Kotlin: a HubScreen: a libGDX 3D scene plus a Scene2D table for the bars and the panel.
 */
var AL = window.AL = window.AL || {};

AL.Hub = (function () {
  const $ = AL.UI.$;
  let ctx = null, room = 0, sel = null, pick = null, gl = null, wired = false, welcomed = false;

  const S = function () { return ctx.store(); };
  const R = function () { return AL.Data.ROOMS[room]; };
  const slotOf = function (id) { return R().slots.filter(function (s) { return s.id === id; })[0]; };
  const isOpen = function (i) { return AL.Campaign.roomOpen(S(), i); };
  const unlockHint = function (i) { return "تُفتح بإنهاء المرحلة " + AL.Campaign.chapterStart(i); };
  function ownedMap(r) { const o = {}; r.slots.forEach(function (s) { if (S().own[s.id]) o[s.id] = S().own[s.id]; }); return o; }

  function swatch(v) {
    const out = [];
    ["c1", "glass", "top", "wood", "frame", "field", "c2", "metal", "shade", "panel", "c3", "star"].forEach(function (k) {
      if (typeof v[k] === "string" && v[k][0] === "#" && out.indexOf(v[k]) < 0 && out.length < 3) out.push(v[k]);
    });
    while (out.length < 3) out.push(out[out.length - 1] || "#888");
    return out.map(function (c) { return '<i style="background:' + c + '"></i>'; }).join("");
  }

  // ---------- drawing the lists ----------
  function renderTop(bump) {
    const el = $("hubStars");
    el.innerHTML = AL.UI.icon("star") + "<b>" + AL.Store.balance(S()) + "</b>";
    if (bump) { el.classList.remove("bump"); void el.offsetWidth; el.classList.add("bump"); }
  }
  function renderRooms() {
    $("hubRooms").innerHTML = AL.Data.ROOMS.map(function (r, i) {
      const p = AL.Store.roomProgress(S(), r), op = isOpen(i);
      return '<button class="rtab' + (i === room ? " on" : "") + (op ? "" : " lock") + (op && p.owned === p.total ? " full" : "") + '" data-i="' + i + '"><span>' + r.name + "</span><small>" +
        (op ? p.owned + "/" + p.total : AL.UI.icon("lock")) + "</small></button>";
    }).join("");
  }
  function renderSlots() {
    const r = R(), op = isOpen(room), bal = AL.Store.balance(S());
    $("hubSlots").innerHTML = r.slots.map(function (s) {
      const own = S().own[s.id];
      return '<button class="sbtn' + (own ? " own" : op && bal >= s.cost ? " can" : "") + (op ? "" : " off") + '" data-id="' + s.id + '"><span>' + s.name + "</span><small>" +
        (own ? AL.UI.icon("check") + "مجهّز" : AL.UI.icon("star") + s.cost) + "</small></button>";
    }).join("");
  }
  function renderTitle() {
    const r = R(), p = AL.Store.roomProgress(S(), r), op = isOpen(room), el = $("roomTitle");
    el.classList.toggle("lock", !op);
    el.innerHTML = r.name + "<small>" + (op ? r.sub + " · " + p.owned + "/" + p.total : unlockHint(room)) + "</small>";
  }
  function renderBar() {
    const i = AL.Campaign.current(S());
    $("btnPlay").innerHTML = i < 0 ? "أكملتَ كل المراحل" : "العب المرحلة " + (i + 1) + "<small>" + AL.Data.TYPES[AL.Data.LEVELS[i].type].label + "</small>";
    $("btnMap").innerHTML = AL.UI.icon("map") + "المراحل";
  }
  function renderAll() { renderTop(); renderRooms(); renderSlots(); renderTitle(); renderBar(); }

  // ---------- the panel for one place ----------
  function renderDecor() {
    const sl = slotOf(sel), own = S().own[sel], op = isOpen(room), bal = AL.Store.balance(S()), d = $("decor");
    let label, cls = "btn main go", why = "";
    if (!op) { label = "الغرفة مقفلة"; cls += " dis"; why = unlockHint(room) + "."; }
    else if (!own) {
      if (bal >= sl.cost) label = "اشترِ بـ " + sl.cost + " ★";
      else { label = "تحتاج " + sl.cost + " ★"; cls += " dis"; why = "ينقصك " + (sl.cost - bal) + " نجمة. العب مرحلة لتكسبها."; }
    } else if (pick === own) { label = "مُثبَّت"; cls += " dis"; why = "اختر شكلًا آخر لتبدّله مجانًا."; }
    else label = "ثبّت هذا الشكل مجانًا";
    d.innerHTML = '<h3><span>' + sl.name + "</span>" + (own ? "" : '<span class="sp">' + AL.UI.icon("star") + "<b>" + sl.cost + "</b></span>") +
      '<button class="ib" id="dcX" aria-label="إغلاق">' + AL.UI.icon("close") + "</button></h3>" +
      '<div class="looks">' + sl.variants.map(function (v) {
        return '<button class="look' + (v.id === pick ? " on" : "") + (v.id === own ? " cur" : "") + '" data-v="' + v.id + '"><span class="sw">' + swatch(v) + "</span><span>" + v.name + "</span></button>";
      }).join("") + '</div><button class="' + cls + '" id="dcGo" data-why="' + why + '">' + label + '</button><p class="why">' + why + "</p>";
    d.hidden = false;
  }
  function revert(id) {
    if (!gl || !id) return;
    AL.Palace3D.setSlot(id, S().own[id] || null, {});
  }
  function openDecor(id) {
    if (sel && sel !== id) revert(sel);
    sel = id;
    const sl = slotOf(id);
    pick = S().own[id] || sl.variants[0].id;
    if (gl) { AL.Palace3D.setSlot(id, pick, { noMarker: true }); AL.Palace3D.focus(id); }
    $("hubSlots").querySelectorAll(".sbtn").forEach(function (b) { b.classList.toggle("sel", b.dataset.id === id); });
    renderDecor();
  }
  function closeDecor() {
    if (sel) { revert(sel); if (gl) AL.Palace3D.focus(null); }
    sel = null; pick = null;
    $("decor").hidden = true;
  }

  function commit() {
    const sl = slotOf(sel), first = !S().own[sel];
    if (!isOpen(room)) { AL.UI.toast(unlockHint(room)); AL.Sfx.miss(); return; }
    const r = AL.Store.buy(S(), sl, pick);
    if (!r.ok) { AL.UI.toast(r.reason === "stars" ? "ينقصك " + r.need + " نجمة. العب مرحلة لتكسبها." : "تعذّر ذلك."); AL.Sfx.miss(); return; }
    ctx.save();
    if (gl) AL.Palace3D.setSlot(sel, pick, { pop: first, noMarker: true });
    AL.Sfx.chime();
    renderTop(true); renderRooms(); renderSlots(); renderTitle(); renderDecor();
    const p = AL.Store.roomProgress(S(), R());
    if (first && p.owned === p.total) { AL.Sfx.win(); AL.UI.toast("اكتمل تجهيز «" + R().name + "»! ما أجملها.", 3200); }
    else if (first) AL.UI.toast("جُهِّز: " + sl.name);
  }

  function showRoom(i) {
    if (sel) closeDecor();
    room = i; S().room = i;
    $("palace").classList.toggle("out", !!R().outdoor);
    if (gl) AL.Palace3D.show(R(), ownedMap(R()));
    renderAll();
  }

  function welcome() {
    welcomed = true;
    AL.UI.modal('<h1 class="big" style="font-size:40px">قصر شرارة</h1><p class="sub">قصرٌ فارغ ينتظر من يجهّزه.</p>' +
      '<ol class="steps"><li><b>١</b><span>العب مراحل متنوعة: جواهر، كلمات، ألغاز، وأشياء ضائعة.</span></li>' +
      '<li><b>٢</b><span>كل مرحلة تمنحك حتى ثلاث نجمات.</span></li>' +
      '<li><b>٣</b><span>اشترِ بالنجوم أثاثًا ثلاثي الأبعاد وجهّز غرف القصر.</span></li></ol>' +
      '<div class="col"><button class="btn main" id="wcGo">هيا نبدأ</button><button class="btn" id="wcLook">ألقِ نظرة على القصر</button></div>');
    $("wcGo").addEventListener("click", function () { AL.UI.closeModal(); ctx.onPlay(); });
    $("wcLook").addEventListener("click", function () { AL.UI.closeModal(); });
  }

  function wire() {
    wired = true;
    $("hubRooms").addEventListener("click", function (e) {
      const b = e.target.closest(".rtab");
      if (!b) return;
      const i = +b.dataset.i;
      if (i !== room) { AL.Sfx.tick(); showRoom(i); }
    });
    $("hubSlots").addEventListener("click", function (e) {
      const b = e.target.closest(".sbtn");
      if (b) { AL.Sfx.tick(); openDecor(b.dataset.id); }
    });
    $("decor").addEventListener("click", function (e) {
      if (e.target.closest("#dcX")) { closeDecor(); return; }
      const lk = e.target.closest(".look");
      if (lk) {
        pick = lk.dataset.v;
        if (gl) AL.Palace3D.setSlot(sel, pick, { noMarker: true });
        AL.Sfx.tick();
        renderDecor();
        return;
      }
      const go = e.target.closest("#dcGo");
      if (go) { if (go.classList.contains("dis")) { if (go.dataset.why) AL.UI.toast(go.dataset.why); AL.Sfx.miss(); } else commit(); }
    });
    $("btnPlay").addEventListener("click", function () { ctx.onPlay(); });
    $("btnMap").addEventListener("click", function () { ctx.onMap(); });
    $("hubMenu").addEventListener("click", function () { ctx.onMenu(); });
    $("hubSound").addEventListener("click", function () { AL.Sfx.setMuted(!AL.Sfx.isMuted()); AL.UI.setSoundIcon($("hubSoundIc")); });
    // a tap on the furniture (not a drag) opens its panel
    const cv = $("pc");
    let down = null;
    cv.addEventListener("pointerdown", function (e) { down = { x: e.clientX, y: e.clientY, t: performance.now() }; });
    cv.addEventListener("pointerup", function (e) {
      if (!down || !gl) return;
      const far = Math.hypot(e.clientX - down.x, e.clientY - down.y), dt = performance.now() - down.t;
      down = null;
      if (far > 8 || dt > 550) return;
      const id = AL.Palace3D.pick(e.clientX, e.clientY);
      if (id) { AL.Sfx.tick(); openDecor(id); } else if (sel) closeDecor();
    });
    cv.addEventListener("pointercancel", function () { down = null; });
  }

  return {
    /** c = { store(), save(), onPlay(), onMap(), onMenu() } */
    init: function (c) { ctx = c; },
    /** The screen must already be visible: the 3D view measures its canvas. */
    show: function (opt) {
      if (!wired) wire();
      if (gl === null) {
        gl = AL.Palace3D.init($("pc"));
        $("pcMsg").hidden = gl;
        if (!gl) $("pcMsg").textContent = "تعذّر عرض القصر ثلاثي الأبعاد على هذا الجهاز. ما زال بإمكانك تجهيزه من الأزرار أدناه.";
      }
      AL.UI.setSoundIcon($("hubSoundIc"));
      let i = Math.min(AL.Data.ROOMS.length - 1, Math.max(0, S().room | 0));
      if (!isOpen(i)) i = 0;
      showRoom(i);
      if (gl) { AL.Palace3D.resize(); AL.Palace3D.draw(); }
      if (opt && opt.bump) renderTop(true);
      if (!welcomed && !Object.keys(S().lv).length) welcome();
    },
    refresh: function () { renderAll(); },
    /** For tests. */
    room: function () { return room; },
    select: function (id) { openDecor(id); },
    gl: function () { return !!gl; }
  };
})();
