/*
 * VIEW (web only): header, goal line, the tray of wanted things, toasts. Kotlin: a Scene2D / Compose HUD.
 */
var AL = window.AL = window.AL || {};

AL.Hud = (function () {
  let tray, count, goal, hintBtn, toastEl, toastT = 0, chips = {};

  function goalText(state) {
    const o = AL.Game.objective(state);
    if (o.t === "done") return "انفتح الباب!";
    if (o.t === "machine") return "وجدتَ كل التروس. اضغط على <b>الآلة</b> وركّبها.";
    if (o.t === "lock") return "الآلة تعمل. اضغط على <b>الباب</b> وحلّ الألغاز (تبقّى <b>" + o.left + "</b>).";
    return state.machine ? "ابحث عن بقية الأشياء لتكتمل حروف القفل (تبقّى <b>" + o.left + "</b>)."
      : "ابحث عن الأشياء الضائعة في الغرفة (تبقّى <b>" + o.left + "</b>).";
  }

  return {
    init: function (h) {
      tray = document.getElementById("tray"); count = document.getElementById("count"); goal = document.getElementById("goal");
      hintBtn = document.getElementById("btnHint"); toastEl = document.getElementById("toast");
      tray.innerHTML = "";
      AL.Data.ITEMS.forEach(function (it) {
        const b = document.createElement("div");
        b.className = "chip"; b.dataset.id = it.id;
        b.innerHTML = '<svg viewBox="-50 -50 100 100">' + AL.Art.item(it) + '</svg><span class="nm">' + it.name + "</span>" + (it.kind === "tag" ? '<i class="tg"></i>' : "");
        tray.appendChild(b); chips[it.id] = b;
      });
      hintBtn.addEventListener("click", h.onHint);
      document.getElementById("btnSound").addEventListener("click", function () { h.onSound(); AL.Hud.sound(); });
      document.getElementById("btnMenu").addEventListener("click", h.onMenu);
      AL.Hud.sound();
    },
    chip: function (id) { return chips[id]; },
    pop: function (id) {
      const c = chips[id];
      if (!c) return;
      c.classList.remove("pop"); void c.offsetWidth; c.classList.add("pop");
    },
    /** @param skip ids still flying to the tray: their chip lights up on arrival */
    update: function (state, skip) {
      AL.Data.ITEMS.forEach(function (it) {
        const on = AL.Game.has(state, it.id) && !(skip && skip[it.id]), c = chips[it.id];
        c.classList.toggle("on", on);
        if (it.letter) c.querySelector(".tg").textContent = on ? it.letter : "";
      });
      count.textContent = state.found.length + "/" + AL.Data.ITEMS.length;
      goal.innerHTML = "<i></i><span>" + goalText(state) + "</span>";
    },
    /** Hint button shows the seconds left of the cooldown. */
    cooldown: function (state, now) {
      const left = Math.ceil((state.hintAt + AL.Game.HINT_COOLDOWN - now) / 1000);
      hintBtn.classList.toggle("cool", left > 0);
      hintBtn.querySelector(".cd").textContent = left > 0 ? left : "";
      return left;
    },
    sound: function () {
      document.getElementById("icSound").setAttribute("d", AL.Sfx.isMuted()
        ? "M16.5 12c0-1.77-1.02-3.29-2.5-4.03v2.21l2.45 2.45c.03-.2.05-.41.05-.63zm2.5 0c0 .94-.2 1.82-.54 2.64l1.51 1.51A8.8 8.8 0 0 0 21 12c0-4.28-2.99-7.86-7-8.77v2.06c2.89.86 5 3.54 5 6.71zM4.27 3L3 4.27 7.73 9H3v6h4l5 5v-6.73l4.25 4.25c-.67.52-1.42.93-2.25 1.18v2.06a8.99 8.99 0 0 0 3.69-1.81L19.73 21 21 19.73l-9-9L4.27 3zM12 4L9.91 6.09 12 8.18V4z"
        : "M3 9v6h4l5 5V4L7 9H3zm13.5 3c0-1.77-1.02-3.29-2.5-4.03v8.05c1.48-.73 2.5-2.25 2.5-4.02zM14 3.23v2.06c2.89.86 5 3.54 5 6.71s-2.11 5.85-5 6.71v2.06c4.01-.91 7-4.49 7-8.77s-2.99-7.86-7-8.77z");
    },
    hideToast: function () { clearTimeout(toastT); toastEl.classList.remove("show"); },
    toast: function (msg, ms) {
      toastEl.textContent = msg;
      toastEl.classList.add("show");
      clearTimeout(toastT);
      toastT = setTimeout(function () { toastEl.classList.remove("show"); }, ms || 2600);
    }
  };
})();
