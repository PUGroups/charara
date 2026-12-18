/*
 * CONTROLLER (web only): wires input -> AL.Game.dispatch -> events -> views, and saves progress.
 * Kotlin: the Game screen's render()/input handlers play this role.
 */
(function () {
  const KEY = "alillya.v1";
  let S = null, flying = {};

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
    document.getElementById("ending").hidden = true;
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
          if (!AL.GearSheet.isOpen() && !AL.LockSheet.isOpen()) T(S.machine ? "اكتملت الحروف! افتح الباب." : "وجدتَ كل شيء! اذهب إلى الآلة.", 3200);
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
        setTimeout(function () { AL.Dialogs.ending(AL.Game.stats(S), { onAgain: newGame }); }, 4200);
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

  function start(data) {
    const api = { state: function () { return S; }, run: run, hint: hint };
    AL.Stage.init(document.getElementById("scene"), document.getElementById("pan"), function (x, y, k) { run({ t: "tap", x: x, y: y, k: k, now: Date.now() }); });
    AL.Hud.init({
      onHint: function () { hint("scene"); },
      onSound: function () { AL.Sfx.setMuted(!AL.Sfx.isMuted()); },
      onMenu: function () { AL.Dialogs.menu({ onNew: newGame }); }
    });
    AL.GearSheet.init(api); AL.LockSheet.init(api);
    document.addEventListener("pointerdown", function () { AL.Sfx.unlock(); }, { once: true });

    const hot = AL.Game.restore(data && data.v ? data : null), saved = hot || load();
    S = saved || AL.Game.create(seed(), Date.now());
    if (S.open && !hot) S = AL.Game.create(seed(), Date.now());
    views();
    if (window.claude && window.claude.hot && window.claude.hot.snapshot) window.claude.hot.snapshot(function () { return S; });
    setInterval(function () {
      const left = AL.Hud.cooldown(S, Date.now());
      ["gearHint", "lkHint"].forEach(function (id) { document.getElementById(id).classList.toggle("cool", left > 0); });
    }, 500);

    if (!hot) AL.Dialogs.intro({
      hasSave: !!saved && (S.found.length > 0 || S.machine),
      onContinue: function () { views(); },
      onNew: newGame
    });
  }

  if (window.claude && window.claude.hot && window.claude.hot.ready) window.claude.hot.ready(start);
  else start((window.claude && window.claude.hot && window.claude.hot.data) || {});
})();
