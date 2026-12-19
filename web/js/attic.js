/*
 * CONTROLLER (web only): the attic level (hidden things -> gears -> letter lock). It was the whole game before the palace existed;
 * now AL.App starts it like any other level: enter({ onExit, onWin(stats) }).
 * Kotlin: the AtticScreen's render()/input handlers play this role.
 */
AL.Attic = (function () {
  const KEY = "alillya.v1";
  let S = null, flying = {}, inited = false, opts = null, ticker = 0, active = false;
  const $ = function (id) { return document.getElementById(id); };

  function seed() { return Date.now() & 0x7fffffff; }
  function save() { try { localStorage.setItem(KEY, JSON.stringify(S)); } catch (e) { /* storage may be unavailable */ } }
  function load() { try { return AL.Game.restore(JSON.parse(localStorage.getItem(KEY) || "null")); } catch (e) { return null; } }
  function wipe() { try { localStorage.removeItem(KEY); } catch (e) { /* ignore */ } }

  function views() {
    AL.Stage.sync(S);
    AL.Hud.update(S, flying);
    AL.GearSheet.refresh();
  }

  function run(intent) {
    const ev = AL.Game.dispatch(S, intent);
    save();
    ev.forEach(handle);
    views();
    return ev;
  }

  function hint(scope, i) {
    if (scope === "scene") {
      if (AL.GearSheet.isOpen()) scope = "gears";
      else if (AL.LockSheet.isOpen()) { scope = "lock"; i = AL.LockSheet.active(); }
    }
    run({ t: "hint", scope: scope, i: i == null ? -1 : i, now: Date.now() });
  }

  function newGame() {
    S = AL.Game.create(seed(), Date.now());
    flying = {}; wipe(); save();
    AL.GearSheet.close(); AL.LockSheet.close();
    views();
    AL.Stage.focus(0);
  }

  function handle(e) {
    const T = AL.Hud.toast;
    switch (e.t) {
      case "found": {
        const it = AL.Game.item(e.id);
        AL.Sfx.found();
        flying[e.id] = 1;
        AL.Stage.collect(e.id, AL.Hud.chip(e.id), function () { delete flying[e.id]; AL.Hud.update(S, flying); AL.Hud.pop(e.id); });
        T(e.kind === "gear" ? it.name + "! سيفيد الآلة." : it.name + ": عليه حرف «" + e.letter + "»", 2200);
        break;
      }
      case "allFound":
        setTimeout(function () {
          if (!AL.GearSheet.isOpen() && !AL.LockSheet.isOpen() && active) T(S.machine ? "اكتملت الحروف! افتح الباب." : "وجدتَ كل شيء! اذهب إلى الآلة.", 3200);
        }, 2400);
        break;
      case "miss": AL.Stage.miss(e.x, e.y); AL.Sfx.miss(); break;
      case "hot":
        AL.Sfx.tick();
        if (e.id === "machine") { if (e.ok) AL.GearSheet.open(); else T("الآلة بلا تروس. ابحث عنها بين الأشياء."); }
        else if (e.ok) AL.LockSheet.open(); else T("الباب لا يتحرك: الطاقة مقطوعة. شغّل الآلة بالتروس أولًا.");
        break;
      case "placed": if (e.r > 0) { if (e.res.jam[e.peg]) AL.Sfx.jam(); else AL.Sfx.snap(); } else AL.Sfx.lift(); break;
      case "machine":
        AL.Sfx.power();
        setTimeout(function () { AL.GearSheet.close(); AL.Stage.focus(1230); T("وصلت الطاقة إلى الباب. اضغط عليه.", 3200); }, 1800);
        break;
      case "solved": case "again": case "wrong": case "short": AL.LockSheet.result(e); break;
      case "nopower": T("الباب بلا طاقة. شغّل الآلة أولًا."); break;
      case "open":
        AL.Sfx.open();
        setTimeout(function () { AL.LockSheet.close(); AL.Stage.focus(1230); }, 900);
        setTimeout(function () { if (active && opts) opts.onWin(AL.Game.stats(S)); }, 4200);
        break;
      case "hint":
        if (e.kind === "item") { AL.Stage.ringAt(e.x, e.y); T("ابحث هنا.", 2000); }
        else if (e.kind === "machine") { AL.Stage.ringAt(1060, 448); T("الآلة تنتظر تروسك.", 2200); }
        else if (e.kind === "door") { AL.Stage.ringAt(1295, 484); T("الباب ينتظرك.", 2200); }
        else if (e.kind === "gear") AL.GearSheet.hint(e.peg, e.r);
        else if (e.kind === "letter") AL.LockSheet.hint(e);
        break;
      case "cool": T("انتظر " + Math.ceil(e.ms / 1000) + " ثانية للتلميح التالي."); break;
      case "nohint": T("لا يوجد تلميح الآن."); break;
    }
  }

  function init() {
    const api = { state: function () { return S; }, run: run, hint: hint };
    $("atBack").innerHTML = AL.UI.icon("back");
    $("atBack").addEventListener("click", leave);
    AL.Stage.init($("scene"), $("pan"), function (x, y, k) { run({ t: "tap", x: x, y: y, k: k, now: Date.now() }); });
    AL.Hud.init({
      onHint: function () { hint("scene"); },
      onSound: function () { AL.Sfx.setMuted(!AL.Sfx.isMuted()); },
      onMenu: function () { AL.Dialogs.menu({ onNew: newGame, onExit: leave }); }
    });
    AL.GearSheet.init(api); AL.LockSheet.init(api);
    inited = true;
  }

  /** Stops everything the attic started (timers, sheets, toasts) without telling anyone. */
  function stop() {
    active = false; clearInterval(ticker);
    if (inited) { AL.GearSheet.close(); AL.LockSheet.close(); }
    AL.Hud.hideToast();
    $("intro").hidden = true;
  }
  function leave() { stop(); if (opts) opts.onExit(); }

  return {
    /** Starts (or resumes) the attic. */
    enter: function (o) {
      opts = o; active = true;
      if (!inited) init();
      const saved = load();
      S = saved && !saved.open ? saved : AL.Game.create(seed(), Date.now());
      flying = {};
      views();
      AL.Stage.focus(0);
      clearInterval(ticker);
      ticker = setInterval(function () {
        const left = AL.Hud.cooldown(S, Date.now());
        ["gearHint", "lkHint"].forEach(function (id) { $(id).classList.toggle("cool", left > 0); });
      }, 500);
      if (!(saved && !saved.open && (S.found.length > 0 || S.machine))) AL.Dialogs.intro({ hasSave: false, onContinue: function () { views(); }, onNew: newGame });
    },
    leave: leave,
    stop: stop,
    /** For tests: a way to read the current state. */
    state: function () { return S; }
  };
})();
