/*
 * ART (web only): the four rooms of the "lost things" levels, drawn from the level data (rows, seed, cover) with the shared kit.
 * Each theme paints a backdrop, a board (shelf, ledge, counter) on every row and fills the rows with clutter; the things go on top,
 * and a little more clutter stands in front of some of them, so a few are only partly visible. Props are drawn in local units:
 * left edge at x = 0, standing on y = 0. No characters anywhere: only rooms, furniture and objects.
 */
var AL = window.AL = window.AL || {};
AL.Art = AL.Art || {};

(function () {
  const A = AL.Art, R = A.R, C = A.C, E = A.E, P = A.P, L = A.L, G = A.G;
  const S = ' stroke="#1a0e06" stroke-width="2.4" stroke-linejoin="round"';
  const pick = function (rng, a) { return a[rng.int(a.length)]; };
  const n1 = function (v) { return Math.round(v * 10) / 10; };

  // ---------- props: fn(rng, hmax) -> { svg, w } ----------
  const BOOKS = ["#8d2f27", "#35927a", "#2f5f8f", "#a87445", "#6a4a7a", "#c4913a", "#3f6b3a", "#7a3a52", "#b8553f", "#2e5f6b"];
  const CLAY = ["#c8704a", "#a95a3a", "#d98c5f"], LEAF = ["#4f9a52", "#6bb868", "#3f8545"];
  const CUSH = ["#b0423a", "#2d7f78", "#d49a3a", "#6a4a8a", "#3a6ea5"];

  function bookRun(rng, hmax) {
    let s = "", x = 0;
    const n = 3 + rng.int(5);
    for (let i = 0; i < n; i++) {
      const w = 14 + rng.int(14), h = Math.min(hmax, 66 + rng.int(54)), c = pick(rng, BOOKS), lean = i === n - 1 && rng.next() < 0.4;
      let b = R(x, -h, w, h, c, S) + R(x, -h + 9, w, 4, "#e8c36a", ' opacity=".8"') + R(x, -17, w, 3, "#e8c36a", ' opacity=".6"') + R(x + 3, -h * 0.62, w - 6, 13, "#f2e5c1", ' opacity=".55"');
      if (lean) b = G(b, 'transform="rotate(13 ' + (x + w) + ' 0)"');
      s += b; x += w + (lean ? 13 : 1);
    }
    return { svg: s, w: x };
  }
  function bookStack(rng) {
    const n = 2 + rng.int(3), w = 54 + rng.int(28);
    let s = "", acc = 0;
    for (let i = 0; i < n; i++) {
      const bh = 12 + rng.int(7), off = rng.int(9) - 4, bw = w - rng.int(12);
      s += R(off, -acc - bh, bw, bh, pick(rng, BOOKS), S) + R(off + 3, -acc - bh + 3, bw - 6, 2, "#f2e5c1", ' opacity=".7"');
      acc += bh;
    }
    return { svg: s, w: w + 6 };
  }
  function vase(rng, hmax) {
    const h = Math.min(hmax, 56 + rng.int(30)), c = pick(rng, ["#5e7a6b", "#4f6a86", "#8f5a3c", "#7b5a3a"]);
    return { svg: P("M8 0 Q-4 " + (-h * 0.45) + " 7 " + (-h * 0.8) + " L3 " + (-h) + " H25 L21 " + (-h * 0.8) + " Q32 " + (-h * 0.45) + " 24 0Z", c, S) + L(9, -h * 0.5, 23, -h * 0.5, "#e8c36a", 2.4, ' opacity=".6"'), w: 32 };
  }
  function scrolls(rng) {
    // a small pile of rolled papers lying down, tied with red ribbons
    const n = 2 + rng.int(2), w = 58 + rng.int(20);
    let s = "";
    for (let i = 0; i < n; i++) {
      const y = -i * 15, off = (i % 2) * 7;
      s += R(off, y - 15, w, 15, pick(rng, ["#d9c28a", "#c9ad6c", "#e3d3a0"]), ' rx="7"' + S) + E(off + 5, y - 7.5, 3.6, 6.4, "#8d764f", S) +
        R(off + w * 0.3, y - 15, 5, 15, "#b8553f", S) + R(off + w * 0.72, y - 15, 5, 15, "#b8553f", S);
    }
    return { svg: s, w: w + 8 };
  }
  function crate(rng, hmax) {
    const w = 44 + rng.int(34), h = Math.min(hmax, 30 + rng.int(26));
    return { svg: R(0, -h, w, h, "url(#gWood)", S) + L(0, -h * 0.5, w, -h * 0.5, "#2a1a0f", 2.4) + L(w * 0.5, -h, w * 0.5, 0, "#2a1a0f", 2.4) + R(0, -h, w, 5, "#2f353b", ' opacity=".5"'), w: w };
  }
  function box(rng, hmax) {
    const w = 36 + rng.int(34), h = Math.min(hmax, 24 + rng.int(28)), c = pick(rng, ["#7b5a3a", "#5e7a6b", "#8a6a2f", "#6a4a5a"]);
    return { svg: R(0, -h, w, h, c, S) + R(0, -h * 0.55, w, 5, "#2a1a0f", ' opacity=".6"') + R(w * 0.4, -h * 0.7, w * 0.2, 9, "#e8c36a", S), w: w };
  }
  function potPlant(rng, hmax) {
    const w = 38 + rng.int(26), h = 34 + rng.int(22), c = pick(rng, CLAY), g = pick(rng, LEAF);
    const top = Math.min(hmax, h + 34 + rng.int(26));
    return { svg: P("M" + w * 0.5 + " " + (-h) + " Q" + (w * 0.1) + " " + (-top * 0.7) + " " + (w * 0.15) + " " + (-top) + " Q" + (w * 0.45) + " " + (-top * 0.8) + " " + w * 0.5 + " " + (-h) + "Q" + (w * 0.6) + " " + (-top) + " " + (w * 0.85) + " " + (-top * 0.85) + " Q" + (w * 0.8) + " " + (-h * 1.3) + " " + w * 0.5 + " " + (-h) + "Z", g, S) +
      R(-2, -h, w + 4, 11, c, ' rx="3"' + S) + P("M3 " + (-h + 11) + " H" + (w - 3) + " L" + (w - 9) + " 0 H9Z", c, S), w: w + 4 };
  }
  function jug(rng, hmax) {
    const h = Math.min(hmax, 58 + rng.int(30)), c = pick(rng, CLAY);
    return { svg: tubeH(-2, -h * 0.62, c) + tubeH(34, -h * 0.62, c, true) + E(16, -h * 0.4, 19, h * 0.4, c, S) + R(9, -h * 0.95, 14, h * 0.3, c, S) + E(16, -h * 0.95, 9, 3.4, "#7a3a22", S) + L(5, -h * 0.5, 12, -h * 0.2, "#f1b793", 2.4, ' opacity=".5"'), w: 44 };
  }
  function tubeH(x, y, c, right) { return P("M" + (x + (right ? -2 : 2)) + " " + (y - 14) + " Q" + (x + (right ? 14 : -14)) + " " + (y - 8) + " " + (x + (right ? 0 : 0)) + " " + (y + 16), "none", ' stroke="' + c + '" stroke-width="5" stroke-linecap="round"'); }
  function bricks(rng) {
    let s = "";
    for (let r = 0; r < 3; r++) for (let i = 0; i < 3 - (r === 2 ? 1 : 0); i++) s += R(i * 22 + (r % 2) * 10, -(r + 1) * 14, 21, 13, pick(rng, ["#b8553f", "#a24a35", "#c8704a"]), S);
    return { svg: s, w: 70 };
  }
  function sack(rng, hmax) {
    const w = 40 + rng.int(14), h = Math.min(hmax, 46 + rng.int(18));
    return { svg: P("M2 0 Q-4 " + (-h * 0.55) + " " + w * 0.2 + " " + (-h * 0.85) + " L" + w * 0.3 + " " + (-h) + " H" + w * 0.7 + " L" + w * 0.8 + " " + (-h * 0.85) + " Q" + (w + 4) + " " + (-h * 0.55) + " " + (w - 2) + " 0Z", "#8a7f64", S) + L(w * 0.3, -h + 2, w * 0.7, -h + 2, "#4e4a3b", 3), w: w };
  }
  function jar(rng, hmax) {
    const w = 26 + rng.int(14), h = Math.min(hmax, 40 + rng.int(30)), c = pick(rng, ["#c4513f", "#e0a23a", "#6a8f3a", "#8a5a33", "#d9d0b0"]);
    return { svg: R(0, -h, w, h, "url(#gGlass)", ' rx="6"' + S) + R(2.5, -h * 0.72, w - 5, h * 0.7, c, ' rx="4" opacity=".85"') + R(-1, -h - 7, w + 2, 8, "#3a2616", ' rx="2"' + S) + L(5, -h + 8, 5, -h * 0.4, "#fff", 2, ' opacity=".5"'), w: w + 2 };
  }
  function bowls(rng) {
    const n = 2 + rng.int(3), w = 46 + rng.int(14);
    let s = "";
    for (let i = 0; i < n; i++) s += P("M" + (i * 1) + " " + (-i * 12 - 22) + " H" + (w - i) + " Q" + (w - 6) + " " + (-i * 12) + " " + w * 0.5 + " " + (-i * 12) + " Q6 " + (-i * 12) + " " + i + " " + (-i * 12 - 22) + "Z", i % 2 ? "#f6f1e2" : "#e7efe9", S) + L(4 + i, -i * 12 - 16, w - 4 - i, -i * 12 - 16, "#2a5fa8", 2.4);
    return { svg: s, w: w + 4 };
  }
  function plates(rng) {
    let s = "";
    const n = 3 + rng.int(3);
    for (let i = 0; i < n; i++) s += E(i * 9 + 7, -30, 6, 30, "#fbf7ea", S) + E(i * 9 + 7, -30, 2.6, 21, "none", ' stroke="#2a5fa8" stroke-width="1.6"');
    return { svg: s, w: n * 9 + 8 };
  }
  function pan(rng, hmax) {
    const w = 52 + rng.int(18), h = Math.min(hmax, 34 + rng.int(14));
    return { svg: L(w, -h * 0.7, w + 28, -h * 0.9, "#2e353c", 6) + P("M0 " + (-h) + " H" + w + " L" + (w - 6) + " 0 H6Z", "url(#gCopper)", S) + E(w / 2, -h, w / 2, 5, "#74381a", S) + L(10, -h * 0.7, 14, -8, "#fff", 2, ' opacity=".4"'), w: w + 30 };
  }
  function bottle(rng, hmax) {
    const h = Math.min(hmax, 60 + rng.int(34)), c = pick(rng, ["#3f6b3a", "#7a3a52", "#2e5f6b", "#8a5a33"]);
    return { svg: P("M2 0 V" + (-h * 0.5) + " Q2 " + (-h * 0.62) + " 8 " + (-h * 0.7) + " V" + (-h + 6) + " H16 V" + (-h * 0.7) + " Q22 " + (-h * 0.62) + " 22 " + (-h * 0.5) + " V0Z", c, S) + R(7, -h - 4, 10, 10, "#c9b98a", S) + R(2, -h * 0.4, 20, h * 0.22, "#f2e5c1", ' opacity=".85"') + L(5, -h * 0.5, 5, -6, "#fff", 2, ' opacity=".35"'), w: 24 };
  }
  function cushion(rng) {
    const w = 52 + rng.int(30), h = 26 + rng.int(14), c = pick(rng, CUSH);
    return { svg: P("M4 0 Q-4 " + (-h * 0.5) + " 4 " + (-h) + " Q" + w / 2 + " " + (-h - 8) + " " + (w - 4) + " " + (-h) + " Q" + (w + 4) + " " + (-h * 0.5) + " " + (w - 4) + " 0 Q" + w / 2 + " 6 4 0Z", c, S) + L(w * 0.5, -h - 4, w * 0.5, 3, "#fff", 1.6, ' opacity=".35"') + C(w * 0.5, -h * 0.5, 3, "#e8c36a"), w: w + 6 };
  }
  function rug(rng) {
    const w = 70 + rng.int(30);
    return { svg: R(0, -26, w, 26, pick(rng, ["#8a3d34", "#2d5f78", "#7a5a2a"]), ' rx="13"' + S) + L(16, -22, 16, -4, "#d9b46a", 3, ' opacity=".7"') + L(w * 0.5, -22, w * 0.5, -4, "#d9b46a", 3, ' opacity=".7"') + L(w - 16, -22, w - 16, -4, "#d9b46a", 3, ' opacity=".7"') + E(8, -13, 8, 12, "#b2574b", S) + E(8, -13, 3.6, 6, "#6d2a24"), w: w };
  }
  function tray(rng) {
    let s = E(40, -4, 42, 6, "url(#gBrass)", S);
    for (let i = 0; i < 3; i++) s += R(14 + i * 22, -26, 14, 22, "url(#gGlass)", ' rx="3"' + S) + R(16 + i * 22, -14, 10, 10, "#b8553f", ' opacity=".8"');
    return { svg: s, w: 84 };
  }
  function stool(rng, hmax) {
    const h = Math.min(hmax, 36 + rng.int(12));
    return { svg: L(8, -h, 4, 0, "#2a1a0f", 5) + L(36, -h, 40, 0, "#2a1a0f", 5) + L(22, -h, 22, 0, "#2a1a0f", 5) + R(0, -h - 7, 44, 9, "url(#gWood)", ' rx="3"' + S), w: 46 };
  }

  // ---------- themes ----------
  const THEMES = {
    library: {
      props: [[4, bookRun], [2, bookStack], [1, vase], [1, scrolls], [1, box]],
      back: function (def) {
        let s = R(0, 0, def.w, def.h, "#24160d") + R(30, 40, 640, 720, "#1a0f07");
        for (let i = 0; i < 16; i++) s += R(30 + i * 40, 40, 20, 720, "#000", ' opacity=".07"');
        s += R(14, 18, 672, 34, "url(#gWoodD)", S) + R(18, 52, 24, 710, "url(#gWood)", S) + R(658, 52, 24, 710, "url(#gWood)", S) + R(14, 760, 672, 30, "url(#gWoodD)", S);
        s += R(0, 790, def.w, 110, "url(#gFloor)") + R(120, 800, 460, 40, "#6d2a24", ' rx="14" opacity=".8"') + R(140, 808, 420, 24, "none", ' rx="10" stroke="#d9b46a" stroke-width="2" opacity=".55"');
        return s;
      },
      board: function (row, ri, def) {
        if (ri === def.rows.length - 1) return "";
        return R(row.x0 - 22, row.y, row.x1 - row.x0 + 44, 13, "url(#gWood)", S) + R(row.x0 - 22, row.y + 13, row.x1 - row.x0 + 44, 14, "#000", ' opacity=".28"');
      },
      light: function (def) { return C(560, 120, 330, "url(#gGlow)", ' opacity=".35"'); }
    },
    courtyard: {
      props: [[4, potPlant], [2, jug], [1, bricks], [1, crate], [1, sack]],
      back: function (def) {
        let s = R(0, 0, def.w, def.h, "#d2b488");
        const rng = new AL.Rng(5);
        for (let i = 0; i < 14; i++) s += E((rng.next() * 700).toFixed(0), (60 + rng.next() * 560).toFixed(0), (30 + rng.next() * 50).toFixed(0), (14 + rng.next() * 30).toFixed(0), "#a88b5e", ' opacity="' + (0.08 + rng.next() * 0.1).toFixed(2) + '"');
        // tiled band
        for (let c = 0; c < 25; c++) for (let r = 0; r < 4; r++) s += R(c * 28, 640 + r * 28, 28, 28, (c + r) % 2 ? "#2a5fa8" : "#f1ece0", ' stroke="#1a3d6e" stroke-width="1" opacity=".92"') + (((c + r) % 2) ? C(c * 28 + 14, 654 + r * 28, 5, "#f1ece0", ' opacity=".8"') : "");
        // arch window
        s += P("M230 250 V120 Q230 40 350 40 Q470 40 470 120 V250Z", "#1b2a54", ' stroke="#8d764f" stroke-width="10" stroke-linejoin="round"') +
          L(350, 40, 350, 250, "#8d764f", 5) + L(230, 150, 470, 150, "#8d764f", 5) + C(350, 100, 34, "none", ' stroke="#8d764f" stroke-width="4"') +
          [[290, 90], [410, 90], [290, 200], [410, 200]].map(function (p) { return C(p[0], p[1], 3, "#ffd88a"); }).join("");
        s += R(0, 800, def.w, 100, "#a89268") + [0, 1, 2, 3, 4].map(function (i) { return L(i * 160 - 20, 800, i * 160 + 40, 900, "#6f5c3a", 3, ' opacity=".6"'); }).join("");
        return s;
      },
      board: function (row, ri, def) {
        if (ri === def.rows.length - 1) return R(0, row.y + 4, def.w, 6, "#000", ' opacity=".25"');
        return R(row.x0 - 20, row.y, row.x1 - row.x0 + 40, 16, "#bda27a", S) + R(row.x0 - 20, row.y + 16, row.x1 - row.x0 + 40, 9, "#8d764f", S);
      },
      light: function () { return P("M0 0 H520 L120 700 H0Z", "url(#gBeam)", ' opacity=".55"'); }
    },
    kitchen: {
      props: [[3, jar], [2, bowls], [2, jug], [2, pan], [2, bottle]],
      back: function (def) {
        let s = R(0, 0, def.w, def.h, "#244a54");
        for (let r = 0; r < 18; r++) for (let c = 0; c < 14; c++) s += R(c * 50, r * 50, 50, 50, "none", ' stroke="#3a6671" stroke-width="2"');
        const rng = new AL.Rng(9);
        for (let i = 0; i < 30; i++) { const c = rng.int(14), r = rng.int(16); s += R(c * 50 + 4, r * 50 + 4, 42, 42, "#d9b46a", ' opacity=".09"') + C(c * 50 + 25, r * 50 + 25, 8, "none", ' stroke="#e8c36a" stroke-width="2" opacity=".3"'); }
        s += R(0, 840, def.w, 60, "#7a5126") + R(0, 888, def.w, 12, "#4a2f14");
        return s;
      },
      board: function (row, ri, def) {
        if (ri === def.rows.length - 1) return R(0, row.y, def.w, 24, "#a87445", S) + R(0, row.y + 24, def.w, 10, "#000", ' opacity=".3"');
        return R(row.x0 - 24, row.y, row.x1 - row.x0 + 48, 13, "#a87445", S) + R(row.x0 - 24, row.y + 13, row.x1 - row.x0 + 48, 12, "#000", ' opacity=".22"');
      },
      light: function () { return C(350, 80, 360, "url(#gGlow)", ' opacity=".28"'); }
    },
    roof: {
      props: [[3, cushion], [2, crate], [2, rug], [1, tray], [2, stool], [1, vase]],
      back: function (def) {
        const rng = new AL.Rng(31);
        let s = R(0, 0, def.w, 520, "url(#gSky)");
        for (let i = 0; i < 70; i++) s += C((rng.next() * 700).toFixed(0), (rng.next() * 380).toFixed(0), (0.8 + rng.next() * 1.6).toFixed(1), "#fff", ' opacity="' + (0.4 + rng.next() * 0.6).toFixed(2) + '"');
        // skyline: domes and minarets
        s += P("M0 520 V440 H40 V400 Q70 350 100 400 V440 H150 V380 L158 330 L166 380 V440 H230 V410 Q270 340 310 410 V440 H380 V390 Q420 330 460 390 V440 H520 V370 L528 310 L536 370 V440 H600 V410 Q640 360 680 410 V440 H700 V520Z", "#14183a") +
          [[70, 372], [158, 322], [270, 372], [420, 352], [528, 302], [640, 380]].map(function (p) { return R(p[0] - 1.5, p[1] - 26, 3, 24, "#14183a"); }).join("") +
          [[100, 424], [300, 424], [450, 410], [620, 428]].map(function (p) { return R(p[0], p[1], 5, 7, "#ffcf6b"); }).join("");
        // string lights
        s += P("M0 150 Q175 230 350 150 T700 150", "none", ' stroke="#2a1a0f" stroke-width="3"');
        for (let i = 0; i <= 14; i++) { const x = i * 50, y = 150 + Math.sin(i * Math.PI / 7) * 40 + (i % 7 === 0 ? 0 : 0); s += C(x, n1(150 + 44 * Math.sin(Math.PI * (x / 350 % 1))), 6, "#ffd88a") + C(x, n1(150 + 44 * Math.sin(Math.PI * (x / 350 % 1))), 18, "url(#gGlow)", ' opacity=".6"'); }
        // parapet wall
        s += R(0, 520, def.w, 380, "#3a3d58");
        for (let r = 0; r < 12; r++) for (let c = 0; c < 8; c++) s += R(c * 90 + (r % 2) * 45 - 45, 520 + r * 32, 90, 32, "none", ' stroke="#262842" stroke-width="2.4"') + (((r * 7 + c * 3) % 5 === 0) ? R(c * 90 + (r % 2) * 45 - 43, 522 + r * 32, 86, 28, "#fff", ' opacity=".04"') : "");
        s += R(0, 520, def.w, 8, "#555880");
        return s;
      },
      board: function (row, ri, def) {
        if (ri === def.rows.length - 1) return R(0, row.y, def.w, 30, "#2a2c44", S) + R(0, row.y, def.w, 5, "#555880");
        return R(row.x0 - 20, row.y, row.x1 - row.x0 + 40, 14, "#555880", S) + R(row.x0 - 20, row.y + 14, row.x1 - row.x0 + 40, 9, "#262842", S);
      },
      light: function () { return C(350, 150, 380, "url(#gGlow)", ' opacity=".14"'); }
    }
  };

  /** One prop for a theme, within a width and a height. @returns {{svg:string,w:number}} drawn at the origin */
  function prop(th, rng, hmax, wmax) {
    const tot = th.props.reduce(function (a, p) { return a + p[0]; }, 0);
    for (let t = 0; t < 8; t++) {
      let k = rng.int(tot), fn = th.props[0][1];
      for (let i = 0; i < th.props.length; i++) { if (k < th.props[i][0]) { fn = th.props[i][1]; break; } k -= th.props[i][0]; }
      const p = fn(rng, hmax);
      if (!wmax || p.w <= wmax) return p;
    }
    return null;
  }
  function row(th, r, hmax, rng) {
    let s = "", x = r.x0 + rng.int(10);
    while (x < r.x1 - 26) {
      const p = prop(th, rng, hmax, r.x1 - x);
      if (!p) break;
      s += '<g transform="translate(' + n1(x) + " " + r.y + ')">' + p.svg + "</g>";
      x += p.w + 3 + rng.int(14);
    }
    return s;
  }

  /** @returns {{back:string, items:string, front:string}} SVG fragments of one level's scene (700 x 900 units) */
  A.hiddenScene = function (def) {
    const th = THEMES[def.theme], rng = new AL.Rng(def.seed), ts = AL.Hidden.place(def);
    let back = th.back(def, rng);
    def.rows.forEach(function (r, i) {
      const hmax = (i ? r.y - def.rows[i - 1].y : 190) - 30;
      back += th.board(r, i, def) + row(th, r, Math.max(70, Math.min(124, hmax)), rng);
    });
    const items = ts.map(function (t) {
      return '<g id="ho-' + t.id + '" transform="translate(' + t.x + " " + n1(t.y) + ") rotate(" + t.rot + ") scale(" + t.s + ')"><g class="thing">' + A.item(t) + "</g></g>";
    }).join("");
    let front = "";
    ts.forEach(function (t, i) {
      if (rng.next() > def.cover + 0.2) return;
      const r = def.rows[def.targets[i].row], side = rng.next() < 0.5 ? -1 : 1, p = prop(th, rng, 70, t.r * 0.95);
      if (!p) return;
      front += '<g transform="translate(' + n1(t.x + side * t.r * 0.5 - p.w / 2) + " " + (r.y + 3) + ')">' + p.svg + "</g>";
    });
    return { back: back, items: items, front: front + th.light(def) + R(0, 0, def.w, def.h, "url(#gVig)") };
  };
})();
