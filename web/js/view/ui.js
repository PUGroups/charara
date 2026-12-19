/*
 * VIEW (web only): small shared helpers (icons, stars, toast, modal). Kotlin: a Skin / shared Compose components.
 */
var AL = window.AL = window.AL || {};

AL.UI = (function () {
  const P = {
    back: "M20 11H7.83l5.59-5.59L12 4l-8 8 8 8 1.41-1.41L7.83 13H20v-2z",
    hint: "M9 21c0 .55.45 1 1 1h4c.55 0 1-.45 1-1v-1H9v1zm3-19C8.14 2 5 5.14 5 9c0 2.38 1.19 4.47 3 5.74V17c0 .55.45 1 1 1h6c.55 0 1-.45 1-1v-2.26c1.81-1.27 3-3.36 3-5.74 0-3.86-3.14-7-7-7z",
    sound: "M3 9v6h4l5 5V4L7 9H3zm13.5 3c0-1.77-1.02-3.29-2.5-4.03v8.05c1.48-.73 2.5-2.25 2.5-4.02zM14 3.23v2.06c2.89.86 5 3.54 5 6.71s-2.11 5.85-5 6.71v2.06c4.01-.91 7-4.49 7-8.77s-2.99-7.86-7-8.77z",
    mute: "M16.5 12c0-1.77-1.02-3.29-2.5-4.03v2.21l2.45 2.45c.03-.2.05-.41.05-.63zm2.5 0c0 .94-.2 1.82-.54 2.64l1.51 1.51A8.8 8.8 0 0 0 21 12c0-4.28-2.99-7.86-7-8.77v2.06c2.89.86 5 3.54 5 6.71zM4.27 3L3 4.27 7.73 9H3v6h4l5 5v-6.73l4.25 4.25c-.67.52-1.42.93-2.25 1.18v2.06a8.99 8.99 0 0 0 3.69-1.81L19.73 21 21 19.73l-9-9L4.27 3zM12 4L9.91 6.09 12 8.18V4z",
    menu: "M12 8a2 2 0 100-4 2 2 0 000 4zm0 2a2 2 0 100 4 2 2 0 000-4zm0 6a2 2 0 100 4 2 2 0 000-4z",
    star: "M12 2l2.9 6.9 7.5.6-5.7 4.9 1.8 7.3L12 17.8 5.5 21.7l1.8-7.3L1.6 9.5l7.5-.6z",
    lock: "M18 8h-1V6a5 5 0 00-10 0v2H6a2 2 0 00-2 2v10a2 2 0 002 2h12a2 2 0 002-2V10a2 2 0 00-2-2zm-6 9a2 2 0 110-4 2 2 0 010 4zM9 8V6a3 3 0 016 0v2H9z",
    play: "M8 5v14l11-7z",
    check: "M9 16.17L4.83 12l-1.42 1.41L9 19 21 7l-1.41-1.41z",
    shuffle: "M10.59 9.17L5.41 4 4 5.41l5.17 5.17 1.42-1.41zM14.5 4l2.04 2.04L4 18.59 5.41 20 17.96 7.46 20 9.5V4h-5.5zm.33 9.41l-1.41 1.41 3.13 3.13L14.5 20H20v-5.5l-2.04 2.04-3.13-3.13z",
    close: "M18.3 5.71L12 12l6.3 6.29-1.41 1.42L10.59 13.4 4.29 19.7 2.88 18.3 9.17 12 2.88 5.71 4.29 4.3l6.3 6.3 6.29-6.3z",
    map: "M20.5 3l-.16.03L15 5.1 9 3 3.36 4.9c-.21.07-.36.25-.36.48V20.5c0 .28.22.5.5.5l.16-.03L9 18.9l6 2.1 5.64-1.9c.21-.07.36-.25.36-.48V3.5c0-.28-.22-.5-.5-.5zM15 19l-6-2.11V5l6 2.11V19z",
    redo: "M17.65 6.35A7.96 7.96 0 0012 4a8 8 0 108 8h-2a6 6 0 11-1.76-4.24L13 11h7V4l-2.35 2.35z"
  };
  function icon(n, cls) { return '<svg viewBox="0 0 24 24"' + (cls ? ' class="' + cls + '"' : "") + '><path d="' + P[n] + '"/></svg>'; }
  function $(id) { return document.getElementById(id); }
  let toastT = 0;

  return {
    P: P, $: $, icon: icon,
    starsRow: function (n, total, cls) {
      let s = "";
      for (let i = 0; i < (total || 3); i++) s += icon("star", i < n ? "on" : "");
      return '<span class="' + (cls || "stars") + '">' + s + "</span>";
    },
    toast: function (msg, ms) {
      const t = $("toast");
      t.textContent = msg; t.classList.add("show");
      clearTimeout(toastT);
      toastT = setTimeout(function () { t.classList.remove("show"); }, ms || 2400);
    },
    hideToast: function () { clearTimeout(toastT); $("toast").classList.remove("show"); },
    /** Shows a card in the shared modal layer; returns the layer so the caller can wire buttons. */
    modal: function (html) {
      const m = $("result");
      m.innerHTML = '<div class="mcard">' + html + "</div>";
      m.hidden = false;
      return m;
    },
    closeModal: function () { $("result").hidden = true; },
    screen: function (id) {
      ["hub", "map", "play", "app"].forEach(function (s) { $(s).hidden = s !== id; });
    },
    setSoundIcon: function (el) { el.setAttribute("d", AL.Sfx.isMuted() ? P.mute : P.sound); }
  };
})();
