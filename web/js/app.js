/*
 * CONTROLLER (web only): the router. Palace <-> level map <-> a level; keeps the save; shows the result card.
 * Games plug in through AL.Games.<type>.mount(host, level, api) -> { destroy(), hint() } (the attic is the one exception: AL.Attic).
 * Kotlin: the Game class holding the Screens and the Store; Screen.show(), setScreen().
 */
var AL = window.AL = window.AL || {};

AL.App = (function () {
  const KEY = "qasr.v1";
  const $ = AL.UI.$;
  let store = null, cur = null, resultFor = -1;

  function save() { try { localStorage.setItem(KEY, JSON.stringify(store)); } catch (e) { /* storage may be unavailable */ } }
  function load() { try { return AL.Store.restore(JSON.parse(localStorage.getItem(KEY) || "null")); } catch (e) { return AL.Store.create(); } }
  const L = function () { return AL.Data.LEVELS; };

  // ---------- screens ----------
  function stopLevel() {
    if (cur) {
      if (cur.attic) AL.Attic.stop();
      else if (cur.game && cur.game.destroy) cur.game.destroy();
    }
    cur = null;
    AL.UI.hideToast();
  }
  function goHub(o) { stopLevel(); AL.UI.closeModal(); AL.UI.screen("hub"); AL.Hub.show(o); }
  function goMap() { stopLevel(); AL.UI.closeModal(); AL.UI.screen("map"); AL.MapView.show(store); }
  function playCurrent() {
    const i = AL.Campaign.current(store);
    if (i < 0) goMap(); else startLevel(i);
  }

  // ---------- a level ----------
  function startLevel(i) {
    const lv = L()[i];
    if (!lv || !AL.Campaign.unlocked(store, i)) return;
    stopLevel(); AL.UI.closeModal();
    const token = {};
    if (lv.type === "attic") {
      AL.UI.screen("app");
      cur = { i: i, attic: true, token: token };
      AL.Attic.enter({
        onExit: goMap,
        onWin: function (st) { if (cur && cur.token === token) finish(i, st.stars, "فتحتَ باب العلّية بعد رحلة بحث وتروس وألغاز."); }
      });
      return;
    }
    const G = AL.Games[lv.type];
    if (!G) { AL.UI.toast("هذه المرحلة غير متاحة بعد."); return; }
    AL.UI.screen("play");
    $("plGoal").innerHTML = ""; $("plPill").textContent = ""; $("plHint").hidden = true; $("plTitle").textContent = lv.name;
    AL.UI.setSoundIcon($("plSoundIc"));
    const live = function () { return cur && cur.token === token; };
    const api = {
      goal: $("plGoal"),
      title: function (t) { $("plTitle").textContent = t; },
      pill: function (t) { $("plPill").textContent = t || ""; },
      enableHint: function (on) { $("plHint").hidden = !on; },
      win: function (o) { if (live()) finish(i, (o && o.stars) || 1, o && o.note); },
      lose: function (o) { if (live()) failed(i, o); },
      exit: goMap,
      toast: function (m, ms) { if (live()) AL.UI.toast(m, ms); }
    };
    cur = { i: i, token: token };
    cur.game = G.mount($("plBody"), lv, api);
  }

  function affordable() {
    const bal = AL.Store.balance(store);
    return AL.Data.ROOMS.some(function (r, ri) {
      return AL.Campaign.roomOpen(store, ri) && r.slots.some(function (s) { return !store.own[s.id] && s.cost <= bal; });
    });
  }

  function finish(i, stars, note) {
    const lv = L()[i], best0 = AL.Store.stars(store, lv.id), r = AL.Store.record(store, lv.id, stars);
    save();
    const next = i + 1 < L().length ? i + 1 : -1, last = next < 0;
    const newRoom = !last && L()[next].ch !== lv.ch;
    const head = stars >= 3 ? "ممتاز!" : stars === 2 ? "أحسنت!" : "نجحتَ!";
    let h = '<h1 class="rt">' + head + '</h1><p class="sub">' + (note || "") + "</p>" +
      '<div class="stars">' + [0, 1, 2].map(function (k) { return AL.UI.icon("star", k < stars ? "on" : ""); }).join("") + "</div>" +
      (r.gain > 0 ? '<div class="gain">' + AL.UI.icon("star") + "+" + r.gain + "</div>" : '<div class="gain none">لا نجوم جديدة. أفضل نتيجة لك: ' + Math.max(best0, stars) + "</div>");
    if (newRoom) h += '<p class="sub" style="margin-top:0">فُتحت غرفة جديدة في القصر: «' + AL.Data.ROOMS[L()[next].ch].name + "».</p>";
    else if (r.gain > 0 && affordable()) h += '<p class="sub" style="margin-top:0">رصيدك ' + AL.Store.balance(store) + " ★ يكفي لتجهيز شيء جديد في القصر.</p>";
    else if (last) h += '<p class="sub" style="margin-top:0">أنهيتَ كل المراحل. يمكنك إعادة أي مرحلة لتكسب نجومًا أكثر.</p>';
    h += '<div class="col">' + (!last ? '<button class="btn main" id="rsNext">المرحلة التالية</button>' : "") +
      (stars < 3 ? '<button class="btn" id="rsAgain">أعد المحاولة لنجوم أكثر</button>' : "") +
      '<div class="row"><button class="btn" id="rsHub">القصر</button><button class="btn" id="rsMap">المراحل</button></div></div>';
    AL.UI.modal(h);
    resultFor = i;
    AL.Sfx.win();
    $("result").querySelectorAll(".stars svg").forEach(function (s, k) { setTimeout(function () { s.classList.add("in"); if (k < stars) AL.Sfx.star(k); }, 300 + k * 330); });
    wireResult(i, next);
  }

  function failed(i, o) {
    AL.UI.modal('<h1 class="rt lose">لم تنجح هذه المرة</h1><p class="sub">' + ((o && o.note) || "حاول مرة أخرى، ستنجح.") + "</p>" +
      '<div class="col"><button class="btn main" id="rsAgain">حاول مرة أخرى</button><div class="row"><button class="btn" id="rsHub">القصر</button><button class="btn" id="rsMap">المراحل</button></div></div>');
    resultFor = i;
    wireResult(i, -1);
  }

  function wireResult(i, next) {
    const on = function (id, fn) { const b = $(id); if (b) b.addEventListener("click", fn); };
    on("rsNext", function () { startLevel(next); });
    on("rsAgain", function () { startLevel(i); });
    on("rsHub", function () { goHub({ bump: true }); });
    on("rsMap", goMap);
  }

  // ---------- menus ----------
  function pauseMenu() {
    if (!cur) return;
    AL.Dialogs.menu({ exitLabel: "العودة إلى الخريطة", onExit: goMap, newLabel: "إعادة المرحلة من البداية", onNew: function () { startLevel(cur.i); } });
  }
  function homeMenu() {
    AL.Dialogs.menu({ newLabel: "مسح كل التقدّم والبدء من جديد", onNew: function () {
      store = AL.Store.create(); save();
      try { localStorage.removeItem("alillya.v1"); } catch (e) { /* ignore */ }
      goHub();
    } });
  }

  function start(data) {
    store = data && data.v ? AL.Store.restore(data) : load();
    AL.Gems.mount();
    AL.Hub.init({ store: function () { return store; }, save: save, onPlay: playCurrent, onMap: goMap, onMenu: homeMenu });
    AL.MapView.init({ onBack: goHub, onLevel: startLevel });
    $("plBack").innerHTML = AL.UI.icon("back");
    $("plHint").innerHTML = AL.UI.icon("hint");
    $("plBack").addEventListener("click", pauseMenu);
    $("plHint").addEventListener("click", function () { if (cur && cur.game && cur.game.hint) cur.game.hint(); });
    $("plSound").addEventListener("click", function () { AL.Sfx.setMuted(!AL.Sfx.isMuted()); AL.UI.setSoundIcon($("plSoundIc")); });
    document.addEventListener("visibilitychange", function () { if (document.hidden) save(); });
    if (window.claude && window.claude.hot && window.claude.hot.snapshot) window.claude.hot.snapshot(function () { return store; });
    goHub();
  }

  return {
    start: start,
    /** For tests and the console. */
    store: function () { return store; },
    startLevel: startLevel, goHub: goHub, goMap: goMap,
    cur: function () { return cur; },
    save: save
  };
})();

(function boot() {
  const go = function (d) { AL.App.start(d); };
  const run = function () {
    if (window.claude && window.claude.hot && window.claude.hot.ready) window.claude.hot.ready(go);
    else go((window.claude && window.claude.hot && window.claude.hot.data) || {});
  };
  if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", run); else run();
})();
