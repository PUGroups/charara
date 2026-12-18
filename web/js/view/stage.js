/*
 * VIEW (web only): the room. Scales the 1400 x 800 scene to the screen, pans it, turns pointer taps into scene
 * coordinates (the only thing the core needs) and plays the visual side of events. Kotlin: a libGDX Stage + Camera.
 */
var AL = window.AL = window.AL || {};

AL.Stage = (function () {
  const NS = "http://www.w3.org/2000/svg";
  let svg, pan, fx, k = 1, onTap = null, press = null, marks = [];

  function q(sel) { return svg.querySelector(sel); }
  function el(tag, attrs, parent) {
    const e = document.createElementNS(NS, tag);
    Object.keys(attrs || {}).forEach(function (a) { e.setAttribute(a, attrs[a]); });
    (parent || fx).appendChild(e);
    return e;
  }
  function at(x, y) { return el("g", { transform: "translate(" + x + " " + y + ")" }); }

  const navs = {};
  function navUpdate() {
    const max = pan.scrollWidth - pan.clientWidth;
    navs.l.classList.toggle("off", pan.scrollLeft < 8);
    navs.r.classList.toggle("off", pan.scrollLeft > max - 8);
  }
  function fit() {
    const h = pan.clientHeight || 560;
    k = h / AL.Data.SCENE.h;
    svg.setAttribute("width", Math.round(AL.Data.SCENE.w * k));
    svg.setAttribute("height", h);
    navUpdate();
  }
  /** Two edge arrows tell the player the room continues sideways. */
  function arrows() {
    ["l", "r"].forEach(function (side) {
      const b = document.createElement("button");
      b.className = "nav " + side;
      b.setAttribute("aria-label", side === "l" ? "تحريك الغرفة إلى اليسار" : "تحريك الغرفة إلى اليمين");
      b.innerHTML = '<svg viewBox="0 0 24 24"><path d="' + (side === "l" ? "M15.4 7.4L14 6l-6 6 6 6 1.4-1.4L10.8 12z" : "M8.6 16.6L10 18l6-6-6-6-1.4 1.4L13.2 12z") + '"/></svg>';
      b.addEventListener("click", function () { pan.scrollBy({ left: (side === "l" ? -1 : 1) * pan.clientWidth * 0.6, behavior: "smooth" }); });
      pan.parentElement.appendChild(b);
      navs[side] = b;
    });
    pan.addEventListener("scroll", navUpdate, { passive: true });
  }

  function wire() {
    svg.addEventListener("pointerdown", function (e) {
      press = { x: e.clientX, y: e.clientY, sl: pan.scrollLeft, mouse: e.pointerType === "mouse", moved: false };
    });
    svg.addEventListener("pointermove", function (e) {
      if (!press || !press.mouse || !(e.buttons & 1)) return;     // mouse drag pans; touch pans natively
      const dx = e.clientX - press.x;
      if (Math.abs(dx) > 6) press.moved = true;
      if (press.moved) pan.scrollLeft = press.sl - dx;
    });
    svg.addEventListener("pointerup", function (e) {
      const s = press; press = null;
      if (!s || s.moved || Math.hypot(e.clientX - s.x, e.clientY - s.y) > 10 || Math.abs(pan.scrollLeft - s.sl) > 3) return;
      const r = svg.getBoundingClientRect();
      if (onTap) onTap((e.clientX - r.left) / k, (e.clientY - r.top) / k, k);
    });
    svg.addEventListener("pointercancel", function () { press = null; });
  }

  function burst(x, y) {
    const g = at(x, y);
    for (let i = 0; i < 10; i++) {
      const a = i * Math.PI / 5, d = 55 + (i % 3) * 18, c = el("circle", { r: i % 2 ? 4 : 6, fill: i % 2 ? "#fff3c4" : "#ffd45a" }, g);
      c.animate([{ transform: "translate(0px,0px) scale(1)", opacity: 1 }, { transform: "translate(" + (d * Math.cos(a)) + "px," + (d * Math.sin(a)) + "px) scale(.2)", opacity: 0 }], { duration: 650, easing: "ease-out" });
    }
    setTimeout(function () { g.remove(); }, 700);
  }

  function markers(state) {
    marks.forEach(function (m) { m.remove(); });
    marks = [];
    const spots = [];
    if (!state.machine && AL.Game.gearsFound(state).length > 0) spots.push([1060, 448, 88]);
    if (state.machine && !state.open) spots.push([1295, 484, 54]);
    spots.forEach(function (s) { const g = at(s[0], s[1]); el("circle", { class: "hotring", r: s[2] }, g); marks.push(g); });
  }

  return {
    init: function (svgEl, panEl, tapHandler) {
      svg = svgEl; pan = panEl; onTap = tapHandler;
      AL.Art.mountDefs();
      const sc = AL.Art.scene();
      svg.innerHTML = "<g>" + sc.back + "</g><g>" + sc.mid + "</g><g>" + sc.items + '</g><g pointer-events="none">' + sc.front + '</g><g id="layFx" pointer-events="none"></g>';
      fx = q("#layFx");
      arrows(); fit(); wire();
      if (window.ResizeObserver) new ResizeObserver(fit).observe(pan); else window.addEventListener("resize", fit);
    },
    scale: function () { return k; },

    /** Makes the picture match a game state (used on load and after every change). */
    sync: function (state) {
      AL.Data.ITEMS.forEach(function (it) {
        const g = q("#it-" + it.id + " .thing");
        if (!g) return;
        if (AL.Game.has(state, it.id)) { if (!g.classList.contains("got")) g.classList.add("gone"); } else g.classList.remove("gone", "got");
      });
      AL.Game.wheel(state).have.forEach(function (h, i) { q("#ld" + i).setAttribute("fill", h ? "#f2c14e" : "#4a3a22"); });
      q("#machine").classList.toggle("on", state.machine);
      q("#pipeOn").classList.toggle("on", state.machine);
      q("#lampM").setAttribute("fill", state.machine ? "#7dffb2" : "#4a3a22");
      q("#lampD").setAttribute("fill", state.machine ? "#ffd45a" : "#4a3a22");
      q("#doorLeaf").classList.toggle("open", state.open);
      q("#doorGlow").style.opacity = state.open ? 1 : 0;
      q("#doorLight").style.opacity = state.open ? 0.9 : 0;
      markers(state);
    },

    /** An item flies to its tray chip. done() runs on arrival. */
    collect: function (id, chip, done) {
      const it = AL.Game.item(id), g = q("#it-" + id + " .thing");
      if (g) { g.classList.add("got"); setTimeout(function () { g.classList.add("gone"); }, 470); }
      burst(it.x, it.y);
      if (!chip || !chip.getBoundingClientRect) { if (done) done(); return; }
      const r = svg.getBoundingClientRect(), c = chip.getBoundingClientRect(), size = Math.max(60, 92 * k * it.s);
      const x0 = r.left + it.x * k - size / 2, y0 = r.top + it.y * k - size / 2, x1 = c.left + c.width / 2 - size / 2, y1 = c.top + c.height / 2 - size / 2;
      const fly = document.createElement("div");
      fly.style.cssText = "position:fixed;left:0;top:0;width:" + size + "px;height:" + size + "px;pointer-events:none;z-index:45";
      fly.innerHTML = '<svg viewBox="-50 -50 100 100" width="100%" height="100%" style="transform:rotate(' + it.rot + 'deg)">' + AL.Art.item(it) + "</svg>";
      document.body.appendChild(fly);
      const a = fly.animate([
        { transform: "translate(" + x0 + "px," + y0 + "px) scale(1)", opacity: 1 },
        { transform: "translate(" + x0 + "px," + (y0 - 34) + "px) scale(1.3)", opacity: 1, offset: 0.28 },
        { transform: "translate(" + x1 + "px," + y1 + "px) scale(.42)", opacity: 0.95 }
      ], { duration: 780, easing: "cubic-bezier(.4,.1,.2,1)", fill: "forwards" });
      a.onfinish = function () { fly.remove(); if (done) done(); };
    },

    miss: function (x, y) {
      const g = at(x, y);
      el("circle", { class: "ripple", r: 40 }, g);
      setTimeout(function () { g.remove(); }, 600);
    },
    /** Pulsing rings on a spot, and the view slides there. */
    ringAt: function (x, y, ms) {
      const g = at(x, y);
      el("circle", { class: "hring", r: 46 }, g); el("circle", { class: "hring b", r: 46 }, g);
      AL.Stage.focus(x);
      setTimeout(function () { g.remove(); }, ms || 5000);
    },
    focus: function (x) { pan.scrollTo({ left: Math.max(0, x * k - pan.clientWidth / 2), behavior: "smooth" }); },
    /** Screen position of a scene point (for flying things from the door, etc.). */
    toScreen: function (x, y) { const r = svg.getBoundingClientRect(); return { x: r.left + x * k, y: r.top + y * k }; }
  };
})();
