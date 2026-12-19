/*
 * VIEW (web only): the palace. A garden seen from above with four rooms on a terrace: the overview shows all of them (the ones you have not
 * reached yet are grey and say so when touched); touching an open room walks the camera in and lifts its walls, a bar lists its places and
 * a panel lets you choose a look and pay for it with stars. The rules (what is owned, what it costs) live in AL.Store; this file only shows them.
 * Kotlin: HubScreen: a libGDX 3D scene plus drawn bars and panels.
 */
var AL = window.AL = window.AL || {};

AL.Hub = (function () {
  const $ = AL.UI.$;
  // room: -1 = overview of the whole palace, otherwise the open room
  let ctx = null, room = -1, sel = null, pick = null, gl = null, wired = false, welcomed = false, lastOpen = null;

  const S = function () { return ctx.store(); };
  const ROOMS = function () { return AL.Data.ROOMS; };
  const R = function () { return ROOMS()[room]; };
  const slotOf = function (id) { return R().slots.filter(function (s) { return s.id === id; })[0]; };
  const isOpen = function (i) { return AL.Campaign.roomOpen(S(), i); };
  const unlockHint = function (i) { return "تُفتح بإنهاء المرحلة " + AL.Campaign.chapterStart(i); };
  const lockedMsg = function (i) { return "ما زالت «" + ROOMS()[i].name + "» مقفلة. أمامك مراحل لتفتحها: أنهِ المرحلة " + AL.Campaign.chapterStart(i) + "."; };
  function ownedMap(r) { const o = {}; r.slots.forEach(function (s) { if (S().own[s.id]) o[s.id] = S().own[s.id]; }); return o; }
  function totals() {
    let owned = 0, total = 0, open = 0;
    ROOMS().forEach(function (r, i) { const p = AL.Store.roomProgress(S(), r); owned += p.owned; total += p.total; if (isOpen(i)) open++; });
    return { owned: owned, total: total, open: open };
  }

  const SW = ["c1", "glass", "top", "wall", "wood", "frame", "field", "c2", "metal", "shade", "panel", "c3", "star", "band", "trim", "sky", "stone", "pot", "seat", "dome", "leaf", "iron", "wood2", "bloom", "stone2", "pot2", "trunk", "leaf2"];
  function swatch(v) {
    const out = [];
    SW.forEach(function (k) { if (typeof v[k] === "string" && v[k][0] === "#" && out.indexOf(v[k]) < 0 && out.length < 3) out.push(v[k]); });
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
    $("hubRooms").innerHTML = ROOMS().map(function (r, i) {
      const p = AL.Store.roomProgress(S(), r), op = isOpen(i);
      return '<button class="rtab' + (i === room ? " on" : "") + (op ? "" : " lock") + (op && p.owned === p.total ? " full" : "") + '" data-i="' + i + '"><span>' + r.name + "</span><small>" +
        (op ? p.owned + "/" + p.total : AL.UI.icon("lock")) + "</small></button>";
    }).join("");
  }
  function renderSlots() {
    const box = $("hubSlots");
    if (room < 0) {
      const t = totals(), pc = t.total ? Math.round(t.owned / t.total * 100) : 0;
      box.className = "slotbar card";
      box.innerHTML = '<div class="pcard"><b>المسّ غرفة لتجهّزها</b><div class="pbar"><i style="width:' + pc + '%"></i></div><small>تجهيز القصر ' + t.owned + " من " + t.total + " · الغرف المفتوحة " + t.open + " من " + ROOMS().length + "</small></div>";
      return;
    }
    const r = R(), bal = AL.Store.balance(S());
    box.className = "slotbar";
    box.innerHTML = r.slots.map(function (s) {
      const own = S().own[s.id];
      return '<button class="sbtn' + (own ? " own" : bal >= s.cost ? " can" : "") + '" data-id="' + s.id + '"><span>' + s.name + "</span><small>" +
        (own ? AL.UI.icon("check") + "مجهّز" : AL.UI.icon("star") + s.cost) + "</small></button>";
    }).join("");
  }
  function renderTitle() {
    const el = $("roomTitle");
    if (room < 0) {
      const t = totals();
      el.classList.remove("lock");
      el.innerHTML = "قصر شرارة<small>" + t.owned + " من " + t.total + " مجهّزة</small>";
      return;
    }
    const r = R(), p = AL.Store.roomProgress(S(), r);
    el.classList.remove("lock");
    el.innerHTML = r.name + "<small>" + r.sub + " · " + p.owned + "/" + p.total + "</small>";
  }
  function renderBar() {
    const i = AL.Campaign.current(S());
    $("btnPlay").innerHTML = i < 0 ? "أكملتَ كل المراحل" : "العب المرحلة " + (i + 1) + "<small>" + AL.Data.TYPES[AL.Data.LEVELS[i].type].label + "</small>";
    $("btnMap").innerHTML = AL.UI.icon("map") + "المراحل";
    $("btnHouse").hidden = room < 0;
  }
  function renderLabels() {
    $("rlabels").innerHTML = ROOMS().map(function (r, i) {
      const p = AL.Store.roomProgress(S(), r), op = isOpen(i);
      return '<button class="rlab' + (op ? "" : " lock") + (op && p.owned === p.total ? " full" : "") + '" data-i="' + i + '"><b>' + r.name + "</b><small>" + (op ? p.owned + "/" + p.total : AL.UI.icon("lock") + "مقفلة") + "</small></button>";
    }).join("");
    placeLabels();
  }
  function placeLabels() {
    const box = $("rlabels");
    if (room >= 0 || !gl) { box.hidden = true; return; }
    box.hidden = false;
    Array.prototype.forEach.call(box.children, function (el, i) {
      const p = AL.Palace3D.labelPos(i);
      el.hidden = !p;
      if (p) el.style.transform = "translate(" + Math.round(p.x) + "px," + Math.round(p.y) + "px) translate(-50%,-100%)";
    });
  }
  function renderAll() { renderTop(); renderRooms(); renderSlots(); renderTitle(); renderBar(); renderLabels(); }

  // ---------- the panel for one place ----------
  function renderDecor() {
    const sl = slotOf(sel), own = S().own[sel], bal = AL.Store.balance(S()), d = $("decor");
    let label, cls = "btn main go", why = "";
    if (!own) {
      if (bal >= sl.cost) label = "اشترِ بـ " + sl.cost + " ★";
      else { label = "تحتاج " + sl.cost + " ★"; cls += " dis"; why = "ينقصك " + (sl.cost - bal) + " نجمة. العب مرحلة لتكسبها."; }
    } else if (pick === own) { label = "مُثبَّت"; cls += " dis"; why = "اختر شكلًا آخر لتبدّله مجانًا."; }
    else label = "ثبّت هذا الشكل مجانًا";
    d.innerHTML = '<h3><span>' + sl.name + "</span>" + (own ? "" : '<span class="sp">' + AL.UI.icon("star") + "<b>" + sl.cost + "</b></span>") +
      '<button class="ib" id="dcX" aria-label="إغلاق">' + AL.UI.icon("close") + "</button></h3>" +
      '<div class="looks" style="--n:' + sl.variants.length + '">' + sl.variants.map(function (v) {
        return '<button class="look' + (v.id === pick ? " on" : "") + (v.id === own ? " cur" : "") + '" data-v="' + v.id + '"><span class="sw">' + swatch(v) + "</span><span>" + v.name + "</span></button>";
      }).join("") + '</div><button class="' + cls + '" id="dcGo" data-why="' + why + '">' + label + '</button><p class="why">' + why + "</p>";
    d.hidden = false;
  }
  function revert(id) {
    if (!gl || !id) return;
    AL.Palace3D.setSlot(room, id, S().own[id] || null, {});
  }
  function openDecor(id) {
    if (room < 0 || !isOpen(room)) return;
    if (sel && sel !== id) revert(sel);
    sel = id;
    const sl = slotOf(id);
    pick = S().own[id] || sl.variants[0].id;
    if (gl) { AL.Palace3D.setSlot(room, id, pick, { noMarker: true }); AL.Palace3D.focus(room, id); }
    $("hubSlots").querySelectorAll(".sbtn").forEach(function (b) { b.classList.toggle("sel", b.dataset.id === id); });
    renderDecor();
  }
  function closeDecor(leaving) {
    if (sel) { revert(sel); if (gl && !leaving) AL.Palace3D.focus(room, null); }
    sel = null; pick = null;
    $("decor").hidden = true;
    $("hubSlots").querySelectorAll(".sbtn.sel").forEach(function (b) { b.classList.remove("sel"); });
  }

  function commit() {
    const sl = slotOf(sel), first = !S().own[sel];
    const r = AL.Store.buy(S(), sl, pick);
    if (!r.ok) { AL.UI.toast(r.reason === "stars" ? "ينقصك " + r.need + " نجمة. العب مرحلة لتكسبها." : "تعذّر ذلك."); AL.Sfx.miss(); return; }
    ctx.save();
    if (gl) AL.Palace3D.setSlot(room, sel, pick, { pop: first, noMarker: true });
    AL.Sfx.chime();
    renderTop(true); renderRooms(); renderSlots(); renderTitle(); renderLabels(); renderDecor();
    const p = AL.Store.roomProgress(S(), R());
    if (first && p.owned === p.total) { AL.Sfx.win(); AL.UI.toast("اكتمل تجهيز «" + R().name + "»! ما أجملها.", 3200); }
    else if (first) AL.UI.toast("جُهِّز: " + sl.name);
  }

  // ---------- moving between the overview and the rooms ----------
  function enterRoom(i) {
    if (sel) closeDecor(true);
    room = i; S().room = i;
    if (gl) { AL.Palace3D.select(i); AL.Palace3D.focus(i, null); }
    renderAll();
  }
  function toOverview() {
    if (sel) closeDecor(true);
    room = -1;
    if (gl) { AL.Palace3D.select(-1); AL.Palace3D.focus(-1, null); }
    renderAll();
  }
  /** A room was chosen (tab, label or a touch in the garden): open rooms are entered, the others say that levels are still ahead. */
  function chooseRoom(i) {
    if (!isOpen(i)) { AL.UI.toast(lockedMsg(i), 3200); AL.Sfx.miss(); return; }
    if (i === room) return;
    AL.Sfx.tick(); enterRoom(i);
  }
  function syncRooms() {
    if (!gl) return;
    ROOMS().forEach(function (r, i) { AL.Palace3D.setRoom(i, ownedMap(r), !isOpen(i)); });
  }

  function welcome() {
    welcomed = true;
    AL.UI.modal('<h1 class="big" style="font-size:40px">قصر شرارة</h1><p class="sub">قصرٌ فارغ في حديقة، ينتظر من يجهّزه.</p>' +
      '<ol class="steps"><li><b>١</b><span>العب مراحل متنوعة: جواهر، كلمات، ألغاز، وأشياء ضائعة.</span></li>' +
      '<li><b>٢</b><span>كل مرحلة تمنحك حتى ثلاث نجمات وتفتح غرفة جديدة.</span></li>' +
      '<li><b>٣</b><span>اشترِ بالنجوم أثاثًا ثلاثي الأبعاد وجهّز غرف القصر.</span></li></ol>' +
      '<div class="col"><button class="btn main" id="wcGo">هيا نبدأ</button><button class="btn" id="wcLook">ألقِ نظرة على القصر</button></div>');
    $("wcGo").addEventListener("click", function () { AL.UI.closeModal(); ctx.onPlay(); });
    $("wcLook").addEventListener("click", function () { AL.UI.closeModal(); });
  }

  function wire() {
    wired = true;
    $("hubRooms").addEventListener("click", function (e) {
      const b = e.target.closest(".rtab");
      if (b) chooseRoom(+b.dataset.i);
    });
    $("rlabels").addEventListener("click", function (e) {
      const b = e.target.closest(".rlab");
      if (b) chooseRoom(+b.dataset.i);
    });
    $("btnHouse").addEventListener("click", function () { AL.Sfx.tick(); toOverview(); });
    $("hubSlots").addEventListener("click", function (e) {
      const b = e.target.closest(".sbtn");
      if (b) { AL.Sfx.tick(); openDecor(b.dataset.id); }
    });
    $("decor").addEventListener("click", function (e) {
      if (e.target.closest("#dcX")) { closeDecor(); return; }
      const lk = e.target.closest(".look");
      if (lk) {
        pick = lk.dataset.v;
        if (gl) AL.Palace3D.setSlot(room, sel, pick, { noMarker: true });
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
    // a tap (not a drag) in the garden: choose a room, or open the place under the finger
    const cv = $("pc");
    let down = null;
    cv.addEventListener("pointerdown", function (e) { down = { x: e.clientX, y: e.clientY, t: performance.now() }; });
    cv.addEventListener("pointerup", function (e) {
      if (!down || !gl) return;
      const far = Math.hypot(e.clientX - down.x, e.clientY - down.y), dt = performance.now() - down.t;
      down = null;
      if (far > 8 || dt > 550) return;
      tapAt(AL.Palace3D.pick(e.clientX, e.clientY));
    });
    cv.addEventListener("pointercancel", function () { down = null; });
  }
  function tapAt(hit) {
    if (room < 0) { if (hit) chooseRoom(hit.room); return; }
    if (!hit) { if (sel) closeDecor(); else { AL.Sfx.tick(); toOverview(); } return; }
    if (hit.room !== room) { if (sel) closeDecor(true); chooseRoom(hit.room); return; }
    if (hit.slot) { AL.Sfx.tick(); openDecor(hit.slot); } else if (sel) closeDecor();
  }

  return {
    /** c = { store(), save(), onPlay(), onMap(), onMenu() } */
    init: function (c) { ctx = c; },
    /** The screen must already be visible: the 3D view measures its canvas. Always starts with the whole palace in view. */
    show: function (opt) {
      if (!wired) wire();
      if (gl === null) {
        gl = AL.Palace3D.init($("pc"));
        $("pcMsg").hidden = gl;
        if (!gl) $("pcMsg").textContent = "تعذّر عرض القصر ثلاثي الأبعاد على هذا الجهاز. ما زال بإمكانك تجهيزه من الأزرار أدناه.";
        else { AL.Palace3D.setup(ROOMS()); AL.Palace3D.onFrame(placeLabels); }
      }
      AL.UI.setSoundIcon($("hubSoundIc"));
      if (sel) closeDecor(true);
      room = -1;
      if (gl) { syncRooms(); AL.Palace3D.select(-1); AL.Palace3D.focus(-1, null, true); }
      const open = ROOMS().map(function (r, i) { return isOpen(i); });
      renderAll();
      if (gl) { AL.Palace3D.resize(); AL.Palace3D.draw(); placeLabels(); }
      if (opt && opt.bump) renderTop(true);
      if (lastOpen) {
        const fresh = open.map(function (o, i) { return o && !lastOpen[i] ? i : -1; }).filter(function (i) { return i >= 0; });
        if (fresh.length) { AL.Sfx.win(); AL.UI.toast("فُتحت «" + ROOMS()[fresh[fresh.length - 1]].name + "»! ادخلها وجهّزها.", 3600); }
      }
      lastOpen = open;
      if (!welcomed && !Object.keys(S().lv).length) welcome();
    },
    refresh: function () { renderAll(); },
    /** For tests. */
    room: function () { return room; },
    enter: function (i) { chooseRoom(i); },
    overview: function () { toOverview(); },
    select: function (id) { openDecor(id); },
    tap: tapAt,
    gl: function () { return !!gl; }
  };
})();
