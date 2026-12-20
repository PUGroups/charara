/*
 * DATA (portable): furniture as plain geometry. No DOM, no THREE; only numbers and colours.
 * Units are metres, y is up, +z faces the viewer. A generator returns { parts[], lights[] } around the slot's own origin.
 *   part: { sh:"box", s:[w,h,d] } | { sh:"cyl", r:[top,bottom], h, seg } | { sh:"sph", r, cut? (upper half) }
 *         + p:[x,y,z] centre, ro:[rx,ry,rz] degrees (optional), c:"#rrggbb", m:"matte"|"gloss"|"metal"|"glow"|"water"|"glass"
 *         + t:"tall"|"low" (optional): a piece of wall that is only drawn while its room is open ("tall") or closed ("low").
 * Web: js/view/palace3d.js turns parts into THREE meshes.  Kotlin/libGDX: the same parts become meshes (core/Palace3D.kt).
 * Most places have several looks that differ in shape (style) and not only in colour: rugs, beds, chairs, bookcases, tables, walls, windows.
 */
var AL = window.AL = window.AL || {};
AL.Data = AL.Data || {};

AL.Furn = (function () {
  const gold = "#d6a83c";
  const R2D = 180 / Math.PI;
  // bottom-based helpers: y is the underside of a box/cylinder, the centre of a sphere
  const bx = function (w, h, d, x, y, z, c, m, ro) { return { sh: "box", s: [w, h, d], p: [x, y + h / 2, z], c: c, m: m || "matte", ro: ro }; };
  const cy = function (rt, rb, h, x, y, z, c, m, seg, ro) { return { sh: "cyl", r: [rt, rb], h: h, seg: seg || 20, p: [x, y + h / 2, z], c: c, m: m || "matte", ro: ro }; };
  const sp = function (r, x, y, z, c, m, cut, seg) { const o = { sh: "sph", r: r, p: [x, y, z], c: c, m: m || "matte", cut: cut ? 1 : 0 }; if (seg) o.seg = seg; return o; };
  /** A disc standing upright in the xy plane (the round top of an arch): centre (x, y), radius r, thickness t at depth z. */
  const disc = function (r, t, x, y, z, c, m, seg) { return { sh: "cyl", r: [r, r], h: t, seg: seg || 28, p: [x, y, z], ro: [90, 0, 0], c: c, m: m || "matte" }; };
  const tag = function (parts, t) { parts.forEach(function (p) { p.t = t; }); return parts; };
  function seeded(seed) { let s = seed | 0; return function () { s = (s + 0x6D2B79F5) | 0; let t = Math.imul(s ^ (s >>> 15), 1 | s); t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t; return ((t ^ (t >>> 14)) >>> 0) / 4294967296; }; }
  /** Fills a shelf board with standing books between x0 and x1. */
  function shelfBooks(p, r, x0, x1, y, d, cols, hmin, hmax, zc) {
    let x = x0;
    while (x < x1 - 0.06) {
      const bw = 0.05 + r() * 0.06, bh = hmin + r() * (hmax - hmin), col = cols[Math.floor(r() * cols.length)];
      if (x + bw > x1) break;
      p.push(bx(bw, bh, d, x + bw / 2, y, zc === undefined ? 0.02 : zc, col, "matte", [0, 0, r() < 0.12 ? 8 : 0]));
      x += bw + 0.012;
    }
  }

  const T = {};

  // ---------------------------------------------------------------- rugs
  T.rug = function (v) {
    const w = v.w || 3.2, d = v.d || 2.2, st = v.style || "classic", p = [];
    if (st === "round") {
      const R = Math.min(w, d) / 2;
      p.push(cy(R, R, 0.04, 0, 0, 0, v.c1, "matte", 44), cy(R - 0.14, R - 0.14, 0.05, 0, 0, 0, v.c2, "matte", 44), cy(R - 0.34, R - 0.34, 0.06, 0, 0, 0, v.c1, "matte", 44),
        cy(R * 0.52, R * 0.52, 0.07, 0, 0, 0, v.c3, "matte", 8), cy(R * 0.33, R * 0.33, 0.08, 0, 0, 0, v.c2, "matte", 8), cy(R * 0.13, R * 0.13, 0.09, 0, 0, 0, v.c3, "matte", 16));
      for (let i = 0; i < 18; i++) {
        const a = i / 18 * Math.PI * 2;
        p.push(bx(0.05, 0.03, 0.2, Math.cos(a) * (R + 0.08), 0, Math.sin(a) * (R + 0.08), v.c3, "matte", [0, 90 - a * R2D, 0]));
      }
    } else if (st === "kilim") {
      const sx = (w - 1.5) / 2.4, ds = Math.min(0.6, sx / 1.45);
      p.push(bx(w, 0.04, d, 0, 0, 0, v.c1), bx(w - 0.18, 0.05, d - 0.18, 0, 0, 0, v.c2), bx(w - 0.34, 0.06, d - 0.34, 0, 0, 0, v.c1));
      [-1, 1].forEach(function (s) { p.push(bx(0.34, 0.07, d - 0.5, s * (w / 2 - 0.42), 0, 0, v.c3), bx(0.12, 0.08, d - 0.5, s * (w / 2 - 0.42), 0, 0, v.c2)); });
      [-1, 0, 1].forEach(function (k) { p.push(bx(ds, 0.07, ds, k * sx, 0, 0, v.c3, "matte", [0, 45, 0]), bx(ds * 0.5, 0.08, ds * 0.5, k * sx, 0, 0, v.c2, "matte", [0, 45, 0])); });
      [-1, 1].forEach(function (s) { [-1, 1].forEach(function (u) { p.push(bx(0.5, 0.07, 0.08, s * (sx * 0.5) , 0, u * (d / 2 - 0.3), v.c3), bx(0.5, 0.07, 0.08, s * (sx * 1.5), 0, u * (d / 2 - 0.3), v.c2)); }); });
      for (let i = 0; i < 12; i++) { const z = -d / 2 + 0.12 + i * (d - 0.24) / 11; [-1, 1].forEach(function (s) { p.push(bx(0.16, 0.02, 0.05, s * (w / 2 + 0.07), 0, z, v.c3)); }); }
    } else if (st === "star") {
      const s = Math.min(w, d);
      p.push(bx(w, 0.04, d, 0, 0, 0, v.c1), bx(w - 0.22, 0.05, d - 0.22, 0, 0, 0, v.c2), bx(w - 0.42, 0.06, d - 0.42, 0, 0, 0, v.c1),
        bx(s * 0.64, 0.07, s * 0.64, 0, 0, 0, v.c3), bx(s * 0.64, 0.075, s * 0.64, 0, 0, 0, v.c3, "matte", [0, 45, 0]),
        bx(s * 0.42, 0.085, s * 0.42, 0, 0, 0, v.c2, "matte", [0, 22.5, 0]), cy(s * 0.13, s * 0.13, 0.095, 0, 0, 0, v.c3, "matte", 16));
      [-1, 1].forEach(function (a) { [-1, 1].forEach(function (b) { p.push(bx(0.26, 0.07, 0.26, a * (w / 2 - 0.5), 0, b * (d / 2 - 0.5), v.c3, "matte", [0, 45, 0])); }); });
    } else {
      const m = Math.min(w, d) * 0.27;
      p.push(bx(w, 0.04, d, 0, 0, 0, v.c1), bx(w - 0.26, 0.05, d - 0.26, 0, 0, 0, v.c2), bx(w - 0.62, 0.06, d - 0.62, 0, 0, 0, v.c1),
        cy(m, m, 0.07, 0, 0, 0, v.c3, "matte", 8), cy(m * 0.55, m * 0.55, 0.08, 0, 0, 0, v.c2, "matte", 8));
      [-1, 1].forEach(function (sx) { [-1, 1].forEach(function (sz) { p.push(bx(0.2, 0.07, 0.2, sx * (w / 2 - 0.3), 0, sz * (d / 2 - 0.3), v.c3, "matte", [0, 45, 0])); }); });
    }
    return { parts: p };
  };

  // ---------------------------------------------------------------- seating and tables
  T.diwan = function (v) {
    const L = v.L || 2.8;
    return { parts: [
      bx(L, 0.32, 0.95, 0, 0, 0, v.wood), bx(L + 0.02, 0.04, 0.97, 0, 0.26, 0, v.trim || gold, "metal"),
      bx(L - 0.08, 0.2, 0.86, 0, 0.32, 0.02, v.c1), bx(L - 0.08, 0.62, 0.24, 0, 0.5, -0.36, v.c1),
      bx(0.24, 0.46, 0.86, -L / 2 + 0.12, 0.32, 0.02, v.c1), bx(0.24, 0.46, 0.86, L / 2 - 0.12, 0.32, 0.02, v.c1),
      bx(0.44, 0.4, 0.13, -L / 4, 0.52, -0.16, v.c2, "matte", [-14, 10, 0]), bx(0.44, 0.4, 0.13, L / 4, 0.52, -0.16, v.c3, "matte", [-14, -12, 0]),
      bx(0.36, 0.34, 0.12, 0.05, 0.52, -0.18, v.c2, "matte", [-14, 4, 8])] };
  };

  T.table = function (v) {
    const m = v.metal || gold, st = v.style || "round", tray = v.tray || "#b9892b", p = [];
    const set = function (y) {
      p.push(cy(0.07, 0.05, 0.1, 0.2, y, 0.12, "#f4efe3", "gloss", 12), cy(0.07, 0.05, 0.1, -0.22, y, 0.04, "#f4efe3", "gloss", 12), cy(0.2, 0.2, 0.02, 0, y, -0.1, tray, "metal", 20));
    };
    if (st === "square") {
      p.push(bx(1.0, 0.06, 1.0, 0, 0.4, 0, v.top, "gloss"), bx(1.07, 0.035, 1.07, 0, 0.375, 0, m, "metal"),
        bx(0.66, 0.012, 0.66, 0, 0.46, 0, m, "metal", [0, 45, 0]), bx(0.42, 0.014, 0.42, 0, 0.46, 0, v.top, "gloss", [0, 45, 0]));
      [-1, 1].forEach(function (a) { [-1, 1].forEach(function (b) { p.push(cy(0.04, 0.05, 0.4, a * 0.42, 0, b * 0.42, m, "metal", 8)); }); });
      p.push(bx(0.84, 0.03, 0.03, 0, 0.12, 0.42, m, "metal"), bx(0.84, 0.03, 0.03, 0, 0.12, -0.42, m, "metal"), bx(0.03, 0.03, 0.84, 0.42, 0.12, 0, m, "metal"), bx(0.03, 0.03, 0.84, -0.42, 0.12, 0, m, "metal"));
      set(0.472);
    } else if (st === "hex") {
      p.push(cy(0.62, 0.62, 0.06, 0, 0.4, 0, v.top, "gloss", 6), cy(0.67, 0.67, 0.03, 0, 0.38, 0, m, "metal", 6), cy(0.08, 0.12, 0.4, 0, 0.0, 0, m, "metal", 6),
        cy(0.42, 0.3, 0.06, 0, 0, 0, m, "metal", 6), cy(0.3, 0.3, 0.012, 0, 0.46, 0, m, "metal", 6));
      set(0.472);
    } else if (st === "long") {
      // a dining table, 2.6 m long: top, apron, four turned legs, a runner with a bowl of fruit and two candlesticks
      const L = v.L || 2.6, Wd = 1.0, wd = v.wood || m;
      p.push(bx(L, 0.07, Wd, 0, 0.72, 0, v.top, "gloss"), bx(L + 0.1, 0.035, Wd + 0.1, 0, 0.69, 0, m, "metal"), bx(L - 0.3, 0.12, Wd - 0.3, 0, 0.57, 0, wd),
        bx(L - 0.5, 0.05, 0.05, 0, 0.12, 0, wd), bx(L * 0.64, 0.012, 0.38, 0, 0.79, 0, v.cloth || "#7b1f2e"), bx(L * 0.64 + 0.08, 0.012, 0.05, 0, 0.792, 0, m, "metal"));
      [-1, 1].forEach(function (a) { [-1, 1].forEach(function (b) { p.push(cy(0.055, 0.08, 0.69, a * (L / 2 - 0.2), 0, b * (Wd / 2 - 0.15), wd, "matte", 10), sp(0.07, a * (L / 2 - 0.2), 0.62, b * (Wd / 2 - 0.15), m, "metal")); }); });
      p.push(cy(0.22, 0.1, 0.11, 0, 0.8, 0, m, "metal", 18), sp(0.085, -0.07, 0.96, 0.02, "#e0443a"), sp(0.085, 0.08, 0.96, -0.03, "#f6c64a"), sp(0.08, 0.0, 0.99, 0.08, "#58a848"), sp(0.075, 0.03, 1.0, -0.07, "#b5452a"));
      [-1, 1].forEach(function (s) {
        p.push(cy(0.055, 0.065, 0.04, s * 0.78, 0.8, 0, m, "metal", 10), cy(0.016, 0.016, 0.3, s * 0.78, 0.84, 0, "#f4efe3", "gloss", 6), sp(0.028, s * 0.78, 1.17, 0, "#ffcf70", "glow"));
        [-1, 1].forEach(function (z) { p.push(cy(0.15, 0.15, 0.015, s * 0.45, 0.8, z * 0.3, "#f4efe3", "gloss", 18)); });
      });
    } else if (st === "low") {
      p.push(cy(0.72, 0.72, 0.07, 0, 0.27, 0, v.top, "gloss", 8), cy(0.76, 0.76, 0.03, 0, 0.25, 0, m, "metal", 8), cy(0.5, 0.42, 0.25, 0, 0, 0, m, "metal", 8),
        cy(0.34, 0.34, 0.02, 0, 0.34, 0, tray, "metal", 24), sp(0.12, -0.04, 0.46, 0.02, "#f4efe3", "gloss"), cy(0.025, 0.04, 0.16, 0.1, 0.38, 0.02, "#f4efe3", "gloss", 8, [0, 0, -50]),
        cy(0.0, 0.1, 0.08, -0.04, 0.55, 0.02, m, "metal", 12), cy(0.06, 0.045, 0.08, 0.2, 0.36, 0.2, "#f4efe3", "gloss", 12));
    } else {
      p.push(cy(0.6, 0.6, 0.06, 0, 0.4, 0, v.top, "gloss", 30), cy(0.62, 0.62, 0.03, 0, 0.38, 0, m, "metal", 30),
        cy(0.07, 0.07, 0.4, 0, 0.02, 0, m, "metal", 10), cy(0.32, 0.22, 0.05, 0, 0, 0, m, "metal", 22));
      set(0.46);
    }
    return { parts: p };
  };

  T.fanous = function (v) {
    return { parts: [
      cy(0.24, 0.26, 0.06, 0, 0, 0, v.metal, "metal", 16), cy(0.035, 0.045, 0.92, 0, 0.06, 0, v.metal, "metal", 8),
      cy(0.15, 0.15, 0.04, 0, 0.96, 0, v.metal, "metal", 12), cy(0.2, 0.15, 0.46, 0, 1.0, 0, v.glass, "glow", 8),
      cy(0.0, 0.25, 0.22, 0, 1.46, 0, v.metal, "metal", 8), sp(0.045, 0, 1.72, 0, v.metal, "metal"),
      bx(0.025, 0.46, 0.025, 0.16, 1.0, 0.16, v.metal, "metal"), bx(0.025, 0.46, 0.025, -0.16, 1.0, 0.16, v.metal, "metal"),
      bx(0.025, 0.46, 0.025, 0.16, 1.0, -0.16, v.metal, "metal"), bx(0.025, 0.46, 0.025, -0.16, 1.0, -0.16, v.metal, "metal")],
      lights: [{ p: [0, 1.25, 0.1], c: v.glass, i: 0.8, d: 6 }] };
  };

  T.curtains = function (v) {
    const p = [{ sh: "cyl", r: [0.03, 0.03], h: 2.5, seg: 8, p: [0, 2.28, 0], ro: [0, 0, 90], c: gold, m: "metal" }, sp(0.07, -1.25, 2.28, 0, gold, "metal"), sp(0.07, 1.25, 2.28, 0, gold, "metal")];
    [-1, 1].forEach(function (s) {
      p.push(bx(0.7, 2.2, 0.1, s * 0.95, 0.05, 0, v.c1));
      [-0.2, 0, 0.2].forEach(function (o) { p.push(bx(0.06, 2.2, 0.13, s * 0.95 + o, 0.05, 0, v.c2)); });
      p.push(bx(0.16, 0.08, 0.18, s * 0.62, 1.1, 0.01, gold, "metal"));
    });
    return { parts: p };
  };

  // ---------------------------------------------------------------- bookcases
  T.bookcase = function (v) {
    const st = v.style || "tall", r = seeded(v.seed || 1), p = [], back = v.back || "#4b3220";
    if (st === "low") {
      const w = 2.0, h = 0.95, d = 0.44;
      p.push(bx(w, h, d, 0, 0.05, 0, v.wood), bx(w + 0.08, 0.06, d + 0.05, 0, h + 0.05, 0, v.wood2 || v.wood), bx(w, 0.05, d, 0, 0, 0, v.wood2 || v.wood));
      [-1, 0, 1].forEach(function (k) {
        p.push(bx(0.62, 0.72, 0.03, k * 0.66, 0.15, d / 2 + 0.005, v.wood2 || v.wood), bx(0.5, 0.58, 0.035, k * 0.66, 0.22, d / 2 + 0.008, v.panel || v.wood), sp(0.03, k * 0.66 + 0.2, 0.5, d / 2 + 0.04, gold, "metal"));
      });
      shelfBooks(p, r, -0.92, -0.1, h + 0.11, 0.26, v.books, 0.2, 0.34, 0);
      p.push(cy(0.07, 0.1, 0.26, 0.55, h + 0.11, 0, v.books[1], "gloss", 14), sp(0.1, 0.55, h + 0.5, 0, v.books[1], "gloss"), cy(0.1, 0.12, 0.03, 0.82, h + 0.11, 0.05, gold, "metal", 14));
    } else if (st === "arched") {
      const w = 1.5, h = 1.85, d = 0.4;
      p.push(bx(0.07, h, d, -w / 2 + 0.035, 0, 0, v.wood), bx(0.07, h, d, w / 2 - 0.035, 0, 0, v.wood), bx(w, 0.07, d, 0, 0, 0, v.wood), bx(w, h, 0.03, 0, 0, -d / 2 + 0.015, back),
        disc(w / 2 + 0.035, d, 0, h, 0, v.wood), disc(w / 2 - 0.08, 0.03, 0, h, -d / 2 + 0.03, back), disc(w / 2 - 0.2, 0.05, 0, h, d / 2 - 0.04, v.wood2 || v.wood),
        sp(0.1, 0, h + 0.05, d / 2 - 0.02, gold, "metal"), bx(w + 0.08, 0.06, d + 0.04, 0, h, 0, v.wood));
      [0.55, 1.05, 1.5].forEach(function (y) { p.push(bx(w - 0.1, 0.04, d - 0.04, 0, y, 0, v.wood)); });
      [0.07, 0.59, 1.09].forEach(function (y, i) { shelfBooks(p, r, -w / 2 + 0.1, w / 2 - 0.12, y, d - 0.12, v.books, 0.26, i === 2 ? 0.36 : 0.4); });
      p.push(cy(0.06, 0.09, 0.2, -0.3, 1.54, 0, v.books[2], "gloss", 12), sp(0.07, -0.3, 1.8, 0, v.books[2], "gloss"));
    } else if (st === "steps") {
      // three open tiers that get narrower and shallower: a display cabinet that climbs like a stair
      const tiers = [[1.7, 0.55, 0.46], [1.3, 0.55, 0.36], [0.9, 0.55, 0.26]];
      let y = 0;
      tiers.forEach(function (t, i) {
        const w = t[0], h = t[1], d = t[2], zc = (0.46 - d) / 2 * -1;
        p.push(bx(0.06, h, d, -w / 2 + 0.03, y, zc, v.wood), bx(0.06, h, d, w / 2 - 0.03, y, zc, v.wood), bx(w, 0.06, d, 0, y + h - 0.06, zc, v.wood2 || v.wood), bx(w, h, 0.03, 0, y, zc - d / 2 + 0.015, back));
        if (i === 0) p.push(bx(w, 0.05, d, 0, 0, zc, v.wood2 || v.wood));
        shelfBooks(p, r, -w / 2 + 0.09, w / 2 - 0.09, y + 0.05, d - 0.1, v.books, 0.22, 0.4, zc + 0.01);
        y += h - 0.06;
      });
      p.push(cy(0.07, 0.1, 0.22, 0.0, y + 0.06, -0.1, v.books[1], "gloss", 12), sp(0.09, 0.0, y + 0.38, -0.1, v.books[1], "gloss"));
    } else {
      const w = 1.3, h = 2.1, d = 0.38;
      p.push(bx(0.06, h, d, -w / 2 + 0.03, 0, 0, v.wood), bx(0.06, h, d, w / 2 - 0.03, 0, 0, v.wood), bx(w, 0.06, d, 0, 0, 0, v.wood),
        bx(w + 0.06, 0.07, d + 0.04, 0, h, 0, v.wood), bx(w, h, 0.03, 0, 0, -d / 2 + 0.015, back));
      for (let s = 0; s < 4; s++) {
        const y = 0.06 + s * 0.5;
        if (s > 0) p.push(bx(w - 0.1, 0.04, d - 0.04, 0, y - 0.04, 0, v.wood));
        shelfBooks(p, r, -w / 2 + 0.1, w / 2 - 0.08, y, d - 0.12, v.books, 0.26, 0.41);
      }
    }
    return { parts: p };
  };

  T.desk = function (v) {
    return { parts: [
      bx(1.6, 0.06, 0.8, 0, 0.7, 0, v.wood), bx(0.06, 0.7, 0.74, -0.74, 0, 0, v.wood), bx(0.06, 0.7, 0.74, 0.74, 0, 0, v.wood),
      bx(0.5, 0.42, 0.7, 0.46, 0.2, 0, v.wood2 || v.wood), bx(0.44, 0.16, 0.02, 0.46, 0.4, 0.36, v.wood, "matte"), sp(0.03, 0.46, 0.5, 0.375, gold, "metal"),
      bx(0.3, 0.05, 0.22, -0.35, 0.76, 0.02, "#e8dfc6", "matte", [0, 8, 0]), bx(0.28, 0.05, 0.2, -0.35, 0.81, 0.02, v.book || "#7b1f2e", "matte", [0, -6, 0]),
      cy(0.1, 0.12, 0.03, 0.55, 0.76, -0.18, gold, "metal", 14), cy(0.015, 0.015, 0.32, 0.55, 0.79, -0.18, gold, "metal", 8), cy(0.0, 0.12, 0.12, 0.55, 1.1, -0.18, v.shade || "#1f8a8a", "glow", 14)],
      lights: [{ p: [0.55, 1.05, -0.1], c: "#ffd890", i: 0.5, d: 4 }] };
  };

  T.chair = function (v) {
    const st = v.style || "wood", c2 = v.c2 || v.c1, p = [];
    if (st === "armchair") {
      p.push(bx(0.8, 0.2, 0.7, 0, 0.26, 0.02, v.c1), bx(0.8, 0.72, 0.16, 0, 0.46, -0.3, v.c1), bx(0.16, 0.34, 0.66, -0.4, 0.3, 0.02, v.c1), bx(0.16, 0.34, 0.66, 0.4, 0.3, 0.02, v.c1),
        bx(0.62, 0.1, 0.54, 0, 0.46, 0.06, c2), bx(0.6, 0.4, 0.1, 0, 0.58, -0.2, c2, "matte", [-8, 0, 0]), bx(0.2, 0.05, 0.7, -0.4, 0.64, 0.02, v.wood), bx(0.2, 0.05, 0.7, 0.4, 0.64, 0.02, v.wood));
      [-1, 1].forEach(function (sx) { [-1, 1].forEach(function (sz) { p.push(bx(0.06, 0.26, 0.06, sx * 0.34, 0, sz * 0.28, v.wood)); }); });
    } else if (st === "pouf") {
      p.push(cy(0.36, 0.34, 0.4, 0, 0.05, 0, v.c1, "matte", 22), cy(0.3, 0.3, 0.03, 0, 0.45, 0, c2, "matte", 22), cy(0.34, 0.34, 0.05, 0, 0, 0, gold, "metal", 22), sp(0.045, 0, 0.5, 0, gold, "metal"));
      for (let i = 0; i < 8; i++) { const a = i / 8 * Math.PI * 2; p.push(bx(0.025, 0.4, 0.025, Math.cos(a) * 0.345, 0.05, Math.sin(a) * 0.345, c2)); }
    } else if (st === "highback") {
      p.push(bx(0.52, 0.07, 0.52, 0, 0.46, 0, v.c1), bx(0.5, 1.15, 0.07, 0, 0.53, -0.23, v.c1), disc(0.25, 0.07, 0, 1.68, -0.23, v.c1), bx(0.34, 0.8, 0.08, 0, 0.72, -0.23, gold, "metal"), disc(0.14, 0.085, 0, 1.68, -0.23, gold, "metal", 20),
        bx(0.58, 0.05, 0.09, 0, 0.44, 0.0, v.wood));
      [-1, 1].forEach(function (s) { p.push(cy(0.03, 0.03, 1.5, s * 0.27, 0, -0.23, v.wood, "matte", 8), sp(0.055, s * 0.27, 1.55, -0.23, gold, "metal")); });
      [-1, 1].forEach(function (sx) { [-1, 1].forEach(function (sz) { p.push(bx(0.05, 0.46, 0.05, sx * 0.22, 0, sz * 0.22, v.wood)); }); });
    } else {
      p.push(bx(0.52, 0.07, 0.52, 0, 0.46, 0, v.c1), bx(0.52, 0.6, 0.07, 0, 0.53, -0.23, v.c1), bx(0.58, 0.05, 0.09, 0, 1.13, -0.23, v.wood));
      [-1, 1].forEach(function (sx) { [-1, 1].forEach(function (sz) { p.push(bx(0.05, 0.46, 0.05, sx * 0.22, 0, sz * 0.22, v.wood)); }); });
    }
    return { parts: p };
  };

  // ---------------------------------------------------------------- the bedroom
  T.bed = function (v) {
    const st = v.style || "classic", c2 = v.c2, p = [];
    const base = function (w, l, zc) { p.push(bx(w, 0.3, l, 0, 0, zc, v.wood), bx(w - 0.08, 0.2, l - 0.1, 0, 0.3, zc + 0.02, "#f4efe2")); };
    if (st === "canopy") {
      base(1.7, 2.1, 0);
      p.push(bx(1.66, 0.1, 1.2, 0, 0.42, 0.42, v.c1), bx(1.68, 0.05, 1.22, 0, 0.5, 0.42, c2), bx(0.62, 0.14, 0.42, -0.4, 0.5, -0.78, "#fbf7ec", "matte", [0, 4, 0]), bx(0.62, 0.14, 0.42, 0.4, 0.5, -0.78, "#fbf7ec", "matte", [0, -4, 0]),
        bx(1.7, 0.8, 0.1, 0, 0, -1.05, v.wood));
      [-1, 1].forEach(function (sx) { [-1, 1].forEach(function (sz) {
        p.push(cy(0.05, 0.05, 2.4, sx * 0.88, 0, sz * 1.03, v.wood, "matte", 10), sp(0.07, sx * 0.88, 2.44, sz * 1.03, gold, "metal"), bx(0.09, 1.3, 0.3, sx * 0.9, 1.05, sz * 1.0, c2));
      }); });
      p.push(bx(1.86, 0.07, 0.07, 0, 2.33, -1.03, v.wood), bx(1.86, 0.07, 0.07, 0, 2.33, 1.03, v.wood), bx(0.07, 0.07, 2.1, -0.88, 2.33, 0, v.wood), bx(0.07, 0.07, 2.1, 0.88, 2.33, 0, v.wood), bx(1.84, 0.04, 2.08, 0, 2.4, 0, v.c1));
    } else if (st === "platform") {
      p.push(bx(1.95, 0.26, 2.25, 0, 0, 0, v.wood), bx(2.0, 0.04, 2.3, 0, 0.26, 0, gold, "metal"), bx(1.8, 0.22, 2.1, 0, 0.3, 0.02, "#f4efe2"), bx(1.84, 0.1, 1.3, 0, 0.52, 0.4, v.c1), bx(1.86, 0.05, 0.34, 0, 0.62, 0.52, c2),
        bx(0.7, 0.16, 0.46, -0.45, 0.52, -0.78, "#fbf7ec", "matte", [0, 3, 0]), bx(0.7, 0.16, 0.46, 0.45, 0.52, -0.78, "#fbf7ec", "matte", [0, -3, 0]),
        bx(2.3, 1.0, 0.16, 0, 0.1, -1.17, v.c1), bx(2.34, 0.06, 0.2, 0, 1.1, -1.17, gold, "metal"), cy(0.12, 0.12, 1.5, 0, 0.74, -0.86, c2, "matte", 14, [0, 0, 90]));
      for (let i = 0; i < 4; i++) for (let j = 0; j < 2; j++) p.push(sp(0.04, -0.75 + i * 0.5, 0.45 + j * 0.4, -1.08, gold, "metal"));
    } else if (st === "carved") {
      base(1.7, 2.1, 0);
      p.push(bx(1.66, 0.1, 1.2, 0, 0.42, 0.42, v.c1), bx(1.68, 0.05, 1.22, 0, 0.5, 0.42, c2), bx(0.62, 0.14, 0.42, -0.4, 0.5, -0.78, "#fbf7ec", "matte", [0, 4, 0]), bx(0.62, 0.14, 0.42, 0.4, 0.5, -0.78, "#fbf7ec", "matte", [0, -4, 0]),
        bx(1.7, 1.25, 0.1, 0, 0.2, -1.05, v.wood), bx(1.3, 0.8, 0.11, 0, 0.55, -1.05, gold, "metal"), bx(1.1, 0.6, 0.12, 0, 0.65, -1.05, v.c1), disc(0.55, 0.1, 0, 1.45, -1.05, v.wood),
        disc(0.4, 0.11, 0, 1.45, -1.05, gold, "metal"), bx(1.8, 0.06, 0.14, 0, 1.45, -1.05, gold, "metal"),
        bx(1.76, 0.5, 0.08, 0, 0, 1.06, v.wood), bx(1.8, 0.05, 0.12, 0, 0.5, 1.06, gold, "metal"), cy(0.1, 0.1, 1.5, 0, 0.55, 0.9, c2, "matte", 14, [0, 0, 90]));
      [-1, 1].forEach(function (s) { p.push(cy(0.07, 0.07, 1.9, s * 0.88, 0, -1.05, v.wood, "matte", 10), sp(0.11, s * 0.88, 1.98, -1.05, gold, "metal"), cy(0.0, 0.06, 0.2, s * 0.88, 2.07, -1.05, gold, "metal", 8)); });
    } else {
      base(1.7, 2.1, 0);
      p.push(bx(1.66, 0.1, 1.2, 0, 0.42, 0.42, v.c1), bx(1.68, 0.05, 1.22, 0, 0.5, 0.42, c2), bx(0.62, 0.14, 0.42, -0.4, 0.5, -0.78, "#fbf7ec", "matte", [0, 4, 0]), bx(0.62, 0.14, 0.42, 0.4, 0.5, -0.78, "#fbf7ec", "matte", [0, -4, 0]),
        bx(1.8, 1.1, 0.1, 0, 0, -1.05, v.wood), cy(0.9, 0.9, 0.1, 0, 1.1, -1.05, v.wood, "matte", 24, [90, 0, 0]), bx(1.7, 0.05, 0.12, 0, 0.78, -1.05, gold, "metal"),
        sp(0.06, -0.88, 1.2, -1.05, gold, "metal"), sp(0.06, 0.88, 1.2, -1.05, gold, "metal"));
    }
    return { parts: p };
  };

  T.wardrobe = function (v) {
    return { parts: [
      bx(1.5, 2.3, 0.62, 0, 0.08, 0, v.wood), bx(1.6, 0.1, 0.7, 0, 2.38, 0, v.wood2 || v.wood), bx(1.6, 0.08, 0.7, 0, 0, 0, v.wood2 || v.wood),
      bx(0.66, 2.0, 0.04, -0.36, 0.2, 0.32, v.panel || v.wood2 || v.wood), bx(0.66, 2.0, 0.04, 0.36, 0.2, 0.32, v.panel || v.wood2 || v.wood),
      bx(0.5, 0.7, 0.05, -0.36, 1.3, 0.34, v.inset || gold, "metal"), bx(0.5, 0.7, 0.05, 0.36, 1.3, 0.34, v.inset || gold, "metal"),
      sp(0.04, -0.06, 1.2, 0.36, gold, "metal"), sp(0.04, 0.06, 1.2, 0.36, gold, "metal")] };
  };

  T.nightstand = function (v) {
    return { parts: [
      bx(0.5, 0.55, 0.42, 0, 0.06, 0, v.wood), bx(0.56, 0.05, 0.48, 0, 0.61, 0, v.wood2 || v.wood), bx(0.4, 0.18, 0.02, 0, 0.3, 0.22, v.wood2 || v.wood), sp(0.025, 0, 0.4, 0.235, gold, "metal"),
      cy(0.08, 0.1, 0.03, 0, 0.66, 0, gold, "metal", 14), cy(0.015, 0.015, 0.26, 0, 0.69, 0, gold, "metal", 8), cy(0.05, 0.15, 0.2, 0, 0.9, 0, v.shade || "#e9b86a", "glow", 14),
      bx(0.04, 0.06, 0.04, 0.18, 0, 0.14, v.wood), bx(0.04, 0.06, 0.04, -0.18, 0, 0.14, v.wood)],
      lights: [{ p: [0, 1.0, 0.1], c: v.shade || "#ffcf80", i: 0.5, d: 4 }] };
  };

  // ---------------------------------------------------------------- the court
  T.fountain = function (v) {
    return { parts: [
      cy(1.3, 1.4, 0.38, 0, 0, 0, v.stone, "matte", 16), cy(1.32, 1.32, 0.05, 0, 0.38, 0, v.rim || gold, "metal", 16), cy(1.16, 1.16, 0.04, 0, 0.32, 0, v.water, "water", 16),
      cy(0.2, 0.28, 0.72, 0, 0.3, 0, v.stone, "matte", 12), cy(0.62, 0.22, 0.2, 0, 0.96, 0, v.stone, "matte", 16), cy(0.58, 0.58, 0.03, 0, 1.14, 0, v.water, "water", 16),
      cy(0.07, 0.1, 0.3, 0, 1.12, 0, v.stone, "matte", 10), sp(0.14, 0, 1.46, 0, v.rim || gold, "metal"), cy(0.025, 0.045, 0.7, 0, 0.5, 0, "#d7f1ff", "water", 8)] };
  };

  T.palm = function (v) {
    const p = [], g = v.leaf || "#3f8a3a";
    for (let i = 0; i < 5; i++) p.push(cy(0.15 - i * 0.014, 0.17 - i * 0.014, 0.52, i * 0.04, i * 0.5, 0, v.trunk || "#7a5a36", "matte", 10, [0, 0, -4]));
    for (let k = 0; k < 8; k++) {
      const a = k * 45;
      p.push({ sh: "box", s: [1.5, 0.04, 0.3], p: [0.2 + 0.62 * Math.cos(a * Math.PI / 180), 2.62, 0.62 * Math.sin(a * Math.PI / 180)], ro: [0, -a, -22], c: k % 2 ? g : v.leaf2 || "#58a848", m: "matte" });
    }
    p.push(sp(0.2, 0.2, 2.6, 0, v.trunk || "#7a5a36"));
    p.push(sp(0.07, 0.12, 2.4, 0.12, "#c98a2c"), sp(0.07, 0.27, 2.4, -0.1, "#c98a2c"));
    return { parts: p };
  };

  T.planter = function (v) {
    const p = [cy(0.34, 0.24, 0.5, 0, 0, 0, v.pot, "gloss", 16), cy(0.36, 0.36, 0.06, 0, 0.5, 0, v.pot2 || v.pot, "gloss", 16)];
    [[0, 0.95, 0, 0.34], [0.2, 0.75, 0.1, 0.26], [-0.2, 0.8, -0.08, 0.28], [0.05, 1.22, 0.04, 0.22]].forEach(function (b) { p.push(sp(b[3], b[0], b[1], b[2], v.leaf || "#3c8a3c")); });
    (v.blooms || []).forEach(function (c, i) { p.push(sp(0.07, Math.cos(i * 2.1) * 0.3, 1.0 + (i % 2) * 0.2, Math.sin(i * 2.1) * 0.3, c)); });
    return { parts: p };
  };

  T.bench = function (v) {
    return { parts: [
      bx(1.7, 0.1, 0.55, 0, 0.45, 0, v.seat), bx(0.12, 0.45, 0.5, -0.72, 0, 0, v.base), bx(0.12, 0.45, 0.5, 0.72, 0, 0, v.base), bx(1.7, 0.5, 0.08, 0, 0.55, -0.26, v.seat),
      bx(1.8, 0.04, 0.6, 0, 0.55, 0, v.trim || gold, "metal")] };
  };

  T.post = function (v) {
    return { parts: [
      cy(0.14, 0.18, 0.2, 0, 0, 0, v.stone, "matte", 8), cy(0.06, 0.08, 1.6, 0, 0.2, 0, v.metal, "metal", 8), cy(0.12, 0.12, 0.05, 0, 1.78, 0, v.metal, "metal", 8),
      cy(0.17, 0.12, 0.36, 0, 1.83, 0, v.glass, "glow", 8), cy(0.0, 0.2, 0.16, 0, 2.19, 0, v.metal, "metal", 8), sp(0.04, 0, 2.38, 0, v.metal, "metal")],
      lights: [{ p: [0, 2.0, 0.1], c: v.glass, i: 0.9, d: 6 }] };
  };

  T.flowerbed = function (v) {
    const p = [bx(2.0, 0.28, 0.7, 0, 0, 0, v.stone), bx(1.8, 0.06, 0.5, 0, 0.28, 0, "#4a3220")], r = seeded(v.seed || 3);
    for (let i = 0; i < 16; i++) {
      const x = -0.85 + (i % 8) * 0.24 + r() * 0.06, z = i < 8 ? -0.12 : 0.14;
      p.push(cy(0.012, 0.012, 0.3, x, 0.3, z, "#3f8a3a", "matte", 5), sp(0.07 + r() * 0.03, x, 0.64 + r() * 0.06, z, v.blooms[i % v.blooms.length]));
    }
    return { parts: p };
  };

  /** A shade over the bench in the court: a stone arch, a vine pergola, a small dome or an iron gate. Stands 2.3 m wide, 1 m deep. */
  T.pergola = function (v) {
    const st = v.style || "arch", p = [], leaf = v.leaf || "#3f8a3a", r = seeded(v.seed || 4), W = 1.25;
    if (st === "arch") {
      // two stone pillars and a half ring of stones above them; roses climb up the ring
      [-1, 1].forEach(function (s) { p.push(bx(0.5, 2.0, 0.55, s * W, 0, 0, v.stone), bx(0.62, 0.12, 0.66, s * W, 0, 0, v.stone2 || v.stone), bx(0.6, 0.1, 0.64, s * W, 2.0, 0, v.stone2 || v.stone)); });
      const n = 11;
      for (let k = 0; k < n; k++) {
        const a = Math.PI * (k + 0.5) / n;
        p.push(bx(0.42, 0.5, 0.55, Math.cos(a) * W, 2.1 + Math.sin(a) * W - 0.25, 0, k % 2 ? v.stone : (v.stone2 || v.stone), "matte", [0, 0, a * R2D + 90]));
      }
      p.push(bx(0.3, 0.3, 0.62, 0, 2.1 + W + 0.2, 0, gold, "metal"), sp(0.09, 0, 2.1 + W + 0.46, 0.2, gold, "metal"));
      for (let i = 0; i < 12; i++) { const a = Math.PI * (0.06 + 0.88 * i / 11); p.push(sp(0.12, Math.cos(a) * (W + 0.28), 2.1 + Math.sin(a) * (W + 0.28), 0.3, i % 3 ? leaf : v.bloom || "#e0443a")); }
      [-1, 1].forEach(function (s) { for (let k = 0; k < 4; k++) p.push(sp(0.14, s * (W + 0.22), 0.3 + k * 0.45, 0.32, k % 2 ? leaf : v.bloom || "#e0443a")); });
    } else if (st === "wood") {
      [-1, 1].forEach(function (sx) { [-1, 1].forEach(function (sz) { p.push(cy(0.07, 0.07, 2.3, sx * W, 0, sz * 0.45, v.wood, "matte", 10)); }); });
      [-1, 1].forEach(function (sz) { p.push(bx(2 * W + 0.5, 0.1, 0.1, 0, 2.3, sz * 0.45, v.wood)); });
      for (let i = 0; i < 9; i++) p.push(bx(0.08, 0.08, 1.1, -W - 0.1 + i * (2 * W + 0.2) / 8, 2.4, 0, v.wood));
      for (let i = 0; i < 14; i++) p.push(sp(0.13, -1.3 + r() * 2.6, 2.45 + r() * 0.1, -0.5 + r() * 1.0, leaf));
      for (let i = 0; i < 6; i++) { const x = -1.2 + r() * 2.4, z = -0.4 + r() * 0.8; p.push(cy(0.01, 0.01, 0.34, x, 2.0, z, leaf, "matte", 4), sp(0.06, x, 1.94, z, v.bloom || "#7a4bc8"), sp(0.055, x + 0.07, 1.86, z + 0.03, v.bloom || "#7a4bc8")); }
    } else if (st === "dome") {
      for (let i = 0; i < 6; i++) { const a = i / 6 * Math.PI * 2 + Math.PI / 6; p.push(cy(0.06, 0.06, 2.1, Math.cos(a) * 1.0, 0, Math.sin(a) * 0.5, v.stone, "matte", 10)); }
      p.push(cy(1.12, 1.12, 0.1, 0, 0, 0, v.stone2 || v.stone, "matte", 6), cy(1.2, 1.2, 0.1, 0, 2.1, 0, v.stone, "matte", 6), sp(1.0, 0, 2.2, 0, v.dome || "#2f8a8e", "gloss", true), cy(0.03, 0.03, 0.4, 0, 3.15, 0, gold, "metal", 6), sp(0.07, 0, 3.58, 0, gold, "metal"));
      [-1, 1].forEach(function (s) { p.push(sp(0.12, s * 0.55, 2.12, 0.5, leaf)); });
    } else {
      [-1, 1].forEach(function (s) { p.push(cy(0.05, 0.05, 2.1, s * W, 0, 0, v.iron || "#2f2b27", "metal", 8), sp(0.09, s * W, 2.15, 0, v.iron || "#2f2b27", "metal")); });
      for (let i = 0; i < 9; i++) {
        const a = Math.PI * i / 8, x = Math.cos(a) * W, y = 2.1 + Math.sin(a) * 0.75;
        p.push(bx(0.05, 0.05, 0.05, x, y, 0, v.iron || "#2f2b27", "metal"));
        if (i < 8) { const b = Math.PI * (i + 1) / 8, x2 = Math.cos(b) * W, y2 = 2.1 + Math.sin(b) * 0.75, L = Math.hypot(x2 - x, y2 - y); p.push(bx(L, 0.05, 0.05, (x + x2) / 2, (y + y2) / 2 - 0.025, 0, v.iron || "#2f2b27", "metal", [0, 0, Math.atan2(y2 - y, x2 - x) * R2D])); }
      }
      for (let i = 0; i < 10; i++) { const a = Math.PI * (0.04 + 0.92 * i / 9); p.push(sp(0.09, Math.cos(a) * W, 2.1 + Math.sin(a) * 0.75 - 0.05, 0.05, i % 2 ? leaf : v.bloom || "#e0443a")); }
      [-1, 1].forEach(function (s) { for (let k = 0; k < 5; k++) p.push(sp(0.1, s * W + 0.06, 0.25 + k * 0.42, 0.05, k % 2 ? leaf : v.bloom || "#e0443a")); });
    }
    return { parts: p };
  };

  T.art = function (v) {
    return { parts: [
      bx(1.0, 1.0, 0.06, 0, 0, 0, v.frame, "metal"), bx(0.86, 0.86, 0.07, 0, 0.07, 0, v.field), bx(0.52, 0.52, 0.08, 0, 0.24, 0, v.star, "metal", [0, 0, 45]),
      bx(0.52, 0.52, 0.09, 0, 0.24, 0, v.star2 || v.field, "matte"), bx(0.34, 0.34, 0.1, 0, 0.33, 0, v.star, "metal", [0, 0, 45]), cy(0.07, 0.07, 0.11, 0, 0.43, 0, v.field, "matte", 10, [90, 0, 0])] };
  };

  T.sideboard = function (v) {
    return { parts: [
      bx(1.9, 0.85, 0.5, 0, 0.06, 0, v.wood), bx(2.0, 0.06, 0.56, 0, 0.91, 0, v.top || v.wood), bx(0.86, 0.66, 0.03, -0.45, 0.14, 0.26, v.wood2 || v.wood), bx(0.86, 0.66, 0.03, 0.45, 0.14, 0.26, v.wood2 || v.wood),
      sp(0.035, -0.05, 0.5, 0.29, gold, "metal"), sp(0.035, 0.05, 0.5, 0.29, gold, "metal"),
      cy(0.12, 0.16, 0.34, -0.55, 0.97, 0, v.vase, "gloss", 14), sp(0.13, -0.55, 1.33, 0, v.vase, "gloss"), cy(0.08, 0.08, 0.04, 0.5, 0.97, 0, gold, "metal", 12)] };
  };

  // ---------------------------------------------------------------- dining chairs (six round a long table of 2.6 m)
  T.chairset = function (v) {
    const wood = v.wood, seat = v.c1, L = v.L || 2.6, p = [];
    /** One plain chair at (cx, cz), looking along (fx, fz) = one of the four axes; its back is on the other side. */
    const chair = function (cx, cz, fx, fz) {
      const B = function (a, b, wl, h, dd, y, c, m) {
        const x = cx + a * (-fz) + b * fx, z = cz + a * fx + b * fz;
        p.push(fx !== 0 ? bx(dd, h, wl, x, y, z, c, m) : bx(wl, h, dd, x, y, z, c, m));
      };
      [-1, 1].forEach(function (a) { [-1, 1].forEach(function (b) { B(a * 0.2, b * 0.2, 0.05, 0.45, 0.05, 0, wood); }); });
      B(0, 0, 0.5, 0.06, 0.5, 0.45, wood); B(0, 0, 0.44, 0.07, 0.44, 0.51, seat);
      B(-0.2, -0.23, 0.05, 0.5, 0.05, 0.51, wood); B(0.2, -0.23, 0.05, 0.5, 0.05, 0.51, wood);
      B(0, -0.23, 0.46, 0.09, 0.04, 0.94, wood); B(0, -0.23, 0.4, 0.2, 0.03, 0.66, seat);
      B(-0.2, -0.23, 0.06, 0.05, 0.06, 1.01, v.c2 || gold, "metal"); B(0.2, -0.23, 0.06, 0.05, 0.06, 1.01, v.c2 || gold, "metal");
    };
    [-0.85, 0, 0.85].forEach(function (x) { chair(x, -0.98, 0, 1); chair(x, 0.98, 0, -1); });
    chair(-(L / 2 + 0.42), 0, 1, 0); chair(L / 2 + 0.42, 0, -1, 0);
    return { parts: p };
  };

  // ---------------------------------------------------------------- the floor (a place without geometry: the look is a tile pattern the game paints) and the shape of the room
  T.floor = function () { return { parts: [] }; };

  /**
   * What the walls of a room look like from outside: corner turrets, merlons, corner domes or a balustrade. They stand beyond the inner face of the
   * walls (x, z = +-3.3), so nothing in the room can touch them. Indoors there are two sets: tall ones for the open room, low ones for the closed room.
   * v: style, c1 (stone), c2 (roofs), c3 (gold), outdoor.
   */
  T.shape = function (v) {
    if (v.style === "none") return { parts: [] };
    const st = v.style || "turrets", out = !!v.outdoor, H = out ? 1.25 : 3.2, c1 = v.c1 || "#e6dcc0", c2 = v.c2 || "#2f8a8e", c3 = v.c3 || gold;
    const hi = [], lo = [];
    const C = 3.3, corners = [[-C, -C], [C, -C], [-C, C], [C, C]];
    /** The stone and roof of one tower from the plinth up to `top`. */
    const turret = function (list, x, z, top, capH, r) {
      list.push(cy(r + 0.1, r + 0.12, 0.34, x, -0.3, z, c1, "matte", 14), cy(r, r, top + 0.3, x, -0.3, z, c1, "matte", 14),
        cy(r + 0.06, r + 0.06, 0.1, x, top - 0.34, z, c3, "metal", 14), cy(r + 0.13, r + 0.13, 0.1, x, top - 0.04, z, c1, "matte", 14),
        cy(0, r + 0.15, capH, x, top + 0.06, z, c2, "gloss", 14), sp(0.08, x, top + capH + 0.1, z, c3, "metal"));
      for (let k = 0; k < 4; k++) { const a = k * Math.PI / 2 + Math.PI / 4; list.push(bx(0.1, 0.36, 0.1, x + Math.cos(a) * r, top - 0.9, z + Math.sin(a) * r, "#2b2018")); }
    };
    const dome = function (list, x, z, top) {
      list.push(bx(0.62, 0.34, 0.62, x, -0.3, z, c1), cy(0.2, 0.24, top + 0.2, x, 0.04, z, c1, "matte", 12), cy(0.3, 0.2, 0.14, x, top - 0.1, z, c3, "metal", 12),
        bx(0.62, 0.1, 0.62, x, top + 0.04, z, c1), sp(0.4, x, top + 0.14, z, c2, "gloss", true, 14), cy(0.03, 0.03, 0.28, x, top + 0.5, z, c3, "metal", 6), sp(0.07, x, top + 0.82, z, c3, "metal"));
    };
    if (st === "turrets") {
      if (out) corners.forEach(function (q) { turret(hi, q[0], q[1], 2.0, 0.8, 0.38); });
      else {
        corners.forEach(function (q) { turret(lo, q[0], q[1], 1.3, 0.7, 0.4); });
        [corners[0], corners[1]].forEach(function (q) { turret(hi, q[0], q[1], H + 0.55, 1.0, 0.42); });
        [corners[2]].forEach(function (q) { turret(hi, q[0], q[1], 1.3, 0.7, 0.4); });
      }
    } else if (st === "domes") {
      if (out) corners.forEach(function (q) { dome(hi, q[0], q[1], 1.9); });
      else {
        corners.forEach(function (q) { dome(lo, q[0], q[1], 1.2); });
        [corners[0], corners[1]].forEach(function (q) { dome(hi, q[0], q[1], H + 0.3); });
        dome(hi, corners[2][0], corners[2][1], 1.2);
      }
    } else if (st === "merlons") {
      const run = function (list, y, sides) {
        for (let i = -3; i <= 3; i++) {
          sides.forEach(function (sd) {
            list.push(sd === "b" ? bx(0.4, 0.42, 0.34, i * 0.95, y, -3.15, c1) : sd === "l" ? bx(0.34, 0.42, 0.4, -3.15, y, i * 0.95, c1)
              : sd === "f" ? bx(0.4, 0.42, 0.34, i * 0.95, y, 3.15, c1) : bx(0.34, 0.42, 0.4, 3.15, y, i * 0.95, c1));
            list.push(sd === "b" ? bx(0.44, 0.06, 0.38, i * 0.95, y + 0.42, -3.15, c3, "metal") : sd === "l" ? bx(0.38, 0.06, 0.44, -3.15, y + 0.42, i * 0.95, c3, "metal")
              : sd === "f" ? bx(0.44, 0.06, 0.38, i * 0.95, y + 0.42, 3.15, c3, "metal") : bx(0.38, 0.06, 0.44, 3.15, y + 0.42, i * 0.95, c3, "metal"));
          });
        }
      };
      const post = function (list, x, z, y) { list.push(bx(0.5, 0.5, 0.5, x, y, z, c1), sp(0.2, x, y + 0.7, z, c3, "metal")); };
      if (out) { run(hi, H + 0.35, ["b", "l"]); corners.forEach(function (q) { post(hi, q[0], q[1], 0.9); }); }
      else {
        run(hi, H + 0.1, ["b", "l"]); run(lo, 0.63, ["b", "l", "f", "r"]);
        [corners[0], corners[1], corners[2]].forEach(function (q) { post(hi, q[0], q[1], H - 0.15); });
        corners.forEach(function (q) { post(lo, q[0], q[1], 0.45); });
      }
    } else {                                                          // balustrade
      const run = function (list, y, sides) {
        sides.forEach(function (sd) {
          const along = sd === "b" || sd === "f", fixed = sd === "b" ? -3.15 : sd === "f" ? 3.15 : sd === "l" ? -3.15 : 3.15;
          const B = function (w, h, d, a, yy, c, m) { list.push(along ? bx(w, h, d, a, yy, fixed, c, m) : bx(d, h, w, fixed, yy, a, c, m)); };
          B(6.5, 0.08, 0.3, 0, y, c1); B(6.5, 0.07, 0.26, 0, y + 0.55, c3, "metal");
          for (let i = -10; i <= 10; i++) { const a = i * 0.3; B(0.1, 0.47, 0.1, a, y + 0.08, c1); }
          for (let i = -3; i <= 3; i++) B(0.2, 0.62, 0.2, i * 1.0, y, c1), B(0.12, 0.1, 0.12, i * 1.0, y + 0.62, c2, "gloss");
        });
      };
      if (out) run(hi, H + 0.12, ["b", "l"]);
      else { run(hi, H + 0.1, ["b", "l"]); run(lo, 0.63, ["b", "l", "f", "r"]); }
    }
    if (!out) { hi.forEach(function (q) { q.t = "tall"; }); lo.forEach(function (q) { q.t = "low"; }); }
    return { parts: hi.concat(lo) };
  };

  // ---------------------------------------------------------------- the walls and windows (they are places too)
  /**
   * The two walls of a room (back and left), as tall parts for the open room and low parts for the closed one.
   * v: wall, band, trim, acc (the colour of the pattern), pat: plain|stripes|tiles|panels|arches, H, skip: {b:[[x0,x1]], l:[[z0,z1]]} where there is a window or a picture.
   * An outdoor room (v.outdoor) has one low wall for both states, with merlons or a hedge on top.
   */
  T.walls = function (v) {
    const out = !!v.outdoor, H = out ? (v.H || 1.25) : (v.H || 3.2), W = v.wall, B = v.band, TR = v.trim, A = v.acc || TR, pat = v.pat || "plain";
    const at = v.at || {}, atB = at.b || [-2.25, -0.75, 0.75, 2.25], atL = at.l || [-2.25, -0.75, 0.75, 2.25];
    const hi = [], lo = [];
    hi.push(bx(6.4, H, 0.3, 0, 0, -3.15, W), bx(0.3, H, 6.4, -3.15, 0, 0, W), bx(6.0, 0.95, 0.06, 0, 0, -2.98, B), bx(0.06, 0.95, 6.0, -2.98, 0, 0, B),
      bx(6.0, 0.05, 0.08, 0, 0.95, -2.97, TR, "metal"), bx(0.08, 0.05, 6.0, -2.97, 0.95, 0, TR, "metal"), bx(6.5, 0.1, 0.38, 0, H, -3.15, TR, "metal"), bx(0.38, 0.1, 6.5, -3.15, H, 0, TR, "metal"));
    if (out) {
      if (pat === "hedge") {
        for (let i = -3; i <= 3; i++) { hi.push(sp(0.34, i * 0.95, H + 0.1, -3.15, A, "matte", true), sp(0.34, -3.15, H + 0.1, i * 0.95, A, "matte", true)); }
        hi.push(bx(6.2, 0.5, 0.5, 0, H, -3.15, W), bx(0.5, 0.5, 6.2, -3.15, H, 0, W));
      } else {
        for (let i = -3; i <= 3; i++) hi.push(bx(0.34, 0.26, 0.34, i * 0.95, H + 0.1, -3.15, W), bx(0.34, 0.26, 0.34, -3.15, H + 0.1, i * 0.95, W));
      }
      [-1, 1].forEach(function (s) { hi.push(bx(0.7, 1.6, 0.7, s * 3.15, 0, -3.15, TR), bx(0.5, 0.1, 0.5, s * 3.15, 1.6, -3.15, A, "metal")); });
      if (pat === "tiles") {
        for (let i = 0; i < 15; i++) for (let j = 0; j < 2; j++) if ((i + j) % 2 === 0) hi.push(bx(0.36, 0.36, 0.03, -2.8 + i * 0.4, 0.1 + j * 0.42, -2.935, A), bx(0.03, 0.36, 0.36, -2.935, 0.1 + j * 0.42, -2.8 + i * 0.4, A));
      } else if (pat === "arches") {
        [-2.25, -0.75, 0.75, 2.25].forEach(function (c) {
          hi.push(bx(0.9, 0.5, 0.03, c, 0.5, -2.985, A), disc(0.45, 0.03, c, 1.0, -2.985, A), bx(0.7, 0.5, 0.04, c, 0.5, -2.975, v.niche || B), disc(0.35, 0.04, c, 1.0, -2.975, v.niche || B));
          hi.push(bx(0.03, 0.5, 0.9, -2.985, 0.5, c, A), { sh: "cyl", r: [0.45, 0.45], h: 0.03, seg: 28, p: [-2.985, 1.0, c], ro: [0, 0, 90], c: A, m: "matte" }, bx(0.04, 0.5, 0.7, -2.975, 0.5, c, v.niche || B), { sh: "cyl", r: [0.35, 0.35], h: 0.04, seg: 28, p: [-2.975, 1.0, c], ro: [0, 0, 90], c: v.niche || B, m: "matte" });
        });
      }
      tag(lo, undefined);
      return { parts: hi };
    }
    // patterns on the inner faces of the tall walls
    if (pat === "stripes") {
      for (let k = 0; k < 12; k++) {
        const c = -2.75 + k * 0.5;
        hi.push(bx(0.16, H - 1.4, 0.03, c, 1.05, -2.985, A), bx(0.03, H - 1.4, 0.16, -2.985, 1.05, c, A));
      }
    } else if (pat === "tiles") {
      for (let i = 0; i < 15; i++) for (let j = 0; j < 2; j++) {
        const c = -2.8 + i * 0.4;
        hi.push(bx(0.36, 0.36, 0.03, c, 0.1 + j * 0.42, -2.935, (i + j) % 2 ? A : v.tile2 || W), bx(0.03, 0.36, 0.36, -2.935, 0.1 + j * 0.42, c, (i + j) % 2 ? A : v.tile2 || W));
      }
      hi.push(bx(6.0, 0.05, 0.1, 0, 0.99, -2.97, A, "metal"), bx(0.1, 0.05, 6.0, -2.97, 0.99, 0, A, "metal"));
    } else if (pat === "panels") {
      const frame = function (along, c) {     // a lighter panel inside four thin gold bars; along = the wall it hangs on
        const pw = 1.24, ph = 1.5, y = 1.2, t = 0.05, w2 = v.wall2 || W;
        if (along === "b") hi.push(bx(pw, ph, 0.03, c, y, -2.985, w2), bx(pw + 0.1, t, 0.04, c, y - t, -2.98, A, "metal"), bx(pw + 0.1, t, 0.04, c, y + ph, -2.98, A, "metal"), bx(t, ph, 0.04, c - pw / 2 - t / 2, y, -2.98, A, "metal"), bx(t, ph, 0.04, c + pw / 2 + t / 2, y, -2.98, A, "metal"));
        else hi.push(bx(0.03, ph, pw, -2.985, y, c, w2), bx(0.04, t, pw + 0.1, -2.98, y - t, c, A, "metal"), bx(0.04, t, pw + 0.1, -2.98, y + ph, c, A, "metal"), bx(0.04, ph, t, -2.98, y, c - pw / 2 - t / 2, A, "metal"), bx(0.04, ph, t, -2.98, y, c + pw / 2 + t / 2, A, "metal"));
      };
      atB.forEach(function (c) { frame("b", c); });
      atL.forEach(function (c) { frame("l", c); });
    } else if (pat === "arches") {
      const niche = function (along, c) {
        if (along === "b") hi.push(bx(0.9, 1.3, 0.03, c, 1.05, -2.985, A), disc(0.45, 0.03, c, 2.35, -2.985, A), bx(0.74, 1.3, 0.04, c, 1.05, -2.975, v.niche || B), disc(0.37, 0.04, c, 2.35, -2.975, v.niche || B));
        else hi.push(bx(0.03, 1.3, 0.9, -2.985, 1.05, c, A), { sh: "cyl", r: [0.45, 0.45], h: 0.03, seg: 28, p: [-2.985, 2.35, c], ro: [0, 0, 90], c: A, m: "matte" },
          bx(0.04, 1.3, 0.74, -2.975, 1.05, c, v.niche || B), { sh: "cyl", r: [0.37, 0.37], h: 0.04, seg: 28, p: [-2.975, 2.35, c], ro: [0, 0, 90], c: v.niche || B, m: "matte" });
      };
      atB.forEach(function (c) { niche("b", c); });
      atL.forEach(function (c) { niche("l", c); });
    }
    tag(hi, "tall");
    // the closed room: a low wall with the same colours
    lo.push(bx(6.4, 0.55, 0.3, 0, 0, -3.15, W), bx(0.3, 0.55, 6.4, -3.15, 0, 0, W), bx(6.0, 0.3, 0.06, 0, 0, -2.98, B), bx(0.06, 0.3, 6.0, -2.98, 0, 0, B),
      bx(6.5, 0.08, 0.38, 0, 0.55, -3.15, TR, "metal"), bx(0.38, 0.08, 6.5, -3.15, 0.55, 0, TR, "metal"));
    tag(lo, "low");
    return { parts: hi.concat(lo) };
  };

  /** A window in the back wall, drawn from its sill (y = 0) up; the slot puts it on the wall. All its parts are tall (the closed room has no window). */
  T.window = function (v) {
    const w = v.w || 1.3, h = v.h || 1.6, tr = v.trim, sky = v.sky, st = v.style || "arch", p = [];
    const archWin = function (x, ww, hh) {
      p.push(bx(ww + 0.3, hh + 0.3, 0.08, x, -0.15, 0, tr, "metal"), disc((ww + 0.3) / 2, 0.08, x, hh - 0.15, 0, tr, "metal", 24), bx(ww, hh, 0.1, x, 0, 0.01, sky, "glow"), disc(ww / 2, 0.1, x, hh, 0.01, sky, "glow", 24),
        bx(0.05, hh + ww / 2, 0.12, x, 0, 0.03, tr, "metal"), bx(ww, 0.05, 0.12, x, hh * 0.45, 0.03, tr, "metal"));
    };
    if (st === "plain") {
      p.push(bx(w + 0.2, h + 0.2, 0.08, 0, -0.1, 0, tr), bx(w, h, 0.1, 0, 0, 0.01, sky, "glow"), bx(0.05, h, 0.12, 0, 0, 0.03, tr), bx(w, 0.05, 0.12, 0, h * 0.5, 0.03, tr), bx(w + 0.4, 0.06, 0.24, 0, -0.16, 0.06, tr));
    } else if (st === "round") {
      const R = Math.max(w, h) / 2 + 0.05;
      p.push(disc(R + 0.16, 0.09, 0, R + 0.1, 0, tr, "metal", 40), disc(R, 0.11, 0, R + 0.1, 0.01, sky, "glow", 40), disc(R + 0.16, 0.05, 0, R + 0.1, -0.02, v.sill || tr, "metal", 40),
        bx(2 * R, 0.05, 0.13, 0, R + 0.075, 0.03, tr, "metal"), bx(0.05, 2 * R, 0.13, 0, 0.1, 0.03, tr, "metal"), bx(2 * R, 0.04, 0.13, 0, R + 0.08, 0.03, tr, "metal", [0, 0, 45]), bx(2 * R, 0.04, 0.13, 0, R + 0.08, 0.03, tr, "metal", [0, 0, -45]),
        disc(0.1, 0.15, 0, R + 0.1, 0.03, tr, "metal", 16), bx(2 * R + 0.5, 0.07, 0.3, 0, -0.04, 0.08, tr, "metal"));
    } else if (st === "twin") {
      const ww = w * 0.4;
      archWin(-w * 0.28, ww, h * 0.92);
      archWin(w * 0.28, ww, h * 0.92);
      p.push(bx(0.14, h * 0.92 + 0.2, 0.14, 0, -0.1, 0.02, tr, "metal"), bx(w + 0.5, 0.07, 0.3, 0, -0.22, 0.08, tr, "metal"));
    } else if (st === "lattice") {
      p.push(bx(w + 0.34, h + 0.34, 0.1, 0, -0.17, 0, v.wood || tr), bx(w, h, 0.1, 0, 0, 0.01, sky, "glow"));
      const nx = 9, ny = 10, wd = v.wood || tr;
      for (let i = 0; i <= nx; i++) p.push(bx(0.035, h, 0.1, -w / 2 + i * w / nx, 0, 0.06, wd));
      for (let j = 0; j <= ny; j++) p.push(bx(w, 0.035, 0.1, 0, j * (h - 0.035) / ny, 0.06, wd));
      p.push(bx(w * 0.5, 0.045, 0.13, 0, h / 2, 0.08, wd, "matte", [0, 0, 45]), bx(w * 0.5, 0.045, 0.13, 0, h / 2, 0.08, wd, "matte", [0, 0, -45]), bx(w + 0.5, 0.07, 0.3, 0, -0.22, 0.08, wd));
    } else {
      archWin(0, w, h);
    }
    return { parts: tag(p, "tall") };
  };

  /** The floor body and plinth of a room: always there. */
  function shell(r) {
    return [bx(6.4, 0.297, 6.4, 0, -0.3, 0, r.floor.b), bx(7.0, 0.32, 7.0, 0, -0.62, 0, r.plinth || "#d8c8a0"), bx(6.8, 0.06, 6.8, 0, -0.32, 0, r.trim, "metal")];
  }

  function build(slot, variant) {
    const gen = T[slot.type];
    const out = gen(variant);
    return { parts: out.parts, lights: out.lights || [] };
  }

  return { build: build, shell: shell, types: Object.keys(T), h: { bx: bx, cy: cy, sp: sp, disc: disc, seeded: seeded, tag: tag } };
})();
