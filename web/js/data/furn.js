/*
 * DATA (portable): furniture as plain geometry. No DOM, no THREE; only numbers and colours.
 * Units are metres, y is up, +z faces the viewer. A generator returns { parts[], lights[] } around the slot's own origin.
 *   part: { sh:"box", s:[w,h,d] } | { sh:"cyl", r:[top,bottom], h, seg } | { sh:"sph", r, cut? (upper half) }
 *         + p:[x,y,z] centre, ro:[rx,ry,rz] degrees (optional), c:"#rrggbb", m:"matte"|"gloss"|"metal"|"glow"|"water"|"glass"
 * Web: js/view/palace3d.js turns parts into THREE meshes.  Kotlin/libGDX: ModelBuilder.createBox/createCylinder/createSphere,
 * one Model per slot variant (sphere with cut = SphereShapeBuilder angleV 0..90).
 */
var AL = window.AL = window.AL || {};
AL.Data = AL.Data || {};

AL.Furn = (function () {
  const gold = "#d6a83c";
  // bottom-based helpers: y is the underside of a box/cylinder, the centre of a sphere
  const bx = function (w, h, d, x, y, z, c, m, ro) { return { sh: "box", s: [w, h, d], p: [x, y + h / 2, z], c: c, m: m || "matte", ro: ro }; };
  const cy = function (rt, rb, h, x, y, z, c, m, seg, ro) { return { sh: "cyl", r: [rt, rb], h: h, seg: seg || 20, p: [x, y + h / 2, z], c: c, m: m || "matte", ro: ro }; };
  const sp = function (r, x, y, z, c, m, cut) { return { sh: "sph", r: r, p: [x, y, z], c: c, m: m || "matte", cut: cut ? 1 : 0 }; };
  function seeded(seed) { let s = seed | 0; return function () { s = (s + 0x6D2B79F5) | 0; let t = Math.imul(s ^ (s >>> 15), 1 | s); t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t; return ((t ^ (t >>> 14)) >>> 0) / 4294967296; }; }

  const T = {};

  T.rug = function (v) {
    const w = v.w || 3.2, d = v.d || 2.2, m = Math.min(w, d) * 0.27, p = [
      bx(w, 0.04, d, 0, 0, 0, v.c1), bx(w - 0.26, 0.05, d - 0.26, 0, 0, 0, v.c2), bx(w - 0.62, 0.06, d - 0.62, 0, 0, 0, v.c1),
      cy(m, m, 0.07, 0, 0, 0, v.c3, "matte", 8), cy(m * 0.55, m * 0.55, 0.08, 0, 0, 0, v.c2, "matte", 8)];
    [-1, 1].forEach(function (sx) { [-1, 1].forEach(function (sz) { p.push(bx(0.2, 0.07, 0.2, sx * (w / 2 - 0.3), 0, sz * (d / 2 - 0.3), v.c3, "matte", [0, 45, 0])); }); });
    return { parts: p };
  };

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
    return { parts: [
      cy(0.6, 0.6, 0.06, 0, 0.4, 0, v.top, "gloss", 30), cy(0.62, 0.62, 0.03, 0, 0.38, 0, v.metal || gold, "metal", 30),
      cy(0.07, 0.07, 0.4, 0, 0.02, 0, v.metal || gold, "metal", 10), cy(0.32, 0.22, 0.05, 0, 0, 0, v.metal || gold, "metal", 22),
      cy(0.07, 0.05, 0.1, 0.2, 0.46, 0.12, "#f4efe3", "gloss", 12), cy(0.07, 0.05, 0.1, -0.22, 0.46, 0.04, "#f4efe3", "gloss", 12),
      cy(0.2, 0.2, 0.02, 0, 0.46, -0.1, v.tray || "#b9892b", "metal", 20)] };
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

  T.bookcase = function (v) {
    const w = 1.3, h = 2.1, d = 0.38, r = seeded(v.seed || 1), p = [
      bx(0.06, h, d, -w / 2 + 0.03, 0, 0, v.wood), bx(0.06, h, d, w / 2 - 0.03, 0, 0, v.wood), bx(w, 0.06, d, 0, 0, 0, v.wood),
      bx(w + 0.06, 0.07, d + 0.04, 0, h, 0, v.wood), bx(w, h, 0.03, 0, 0, -d / 2 + 0.015, v.back || "#4b3220")];
    for (let s = 0; s < 4; s++) {
      const y = 0.06 + s * 0.5;
      if (s > 0) p.push(bx(w - 0.1, 0.04, d - 0.04, 0, y - 0.04, 0, v.wood));
      let x = -w / 2 + 0.1;
      while (x < w / 2 - 0.16) {
        const bw = 0.05 + r() * 0.06, bh = 0.26 + r() * 0.15, col = v.books[Math.floor(r() * v.books.length)];
        if (x + bw > w / 2 - 0.08) break;
        p.push(bx(bw, bh, d - 0.12, x + bw / 2, y, 0.02, col, "matte", [0, 0, r() < 0.12 ? 8 : 0]));
        x += bw + 0.012;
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
    const p = [bx(0.52, 0.07, 0.52, 0, 0.46, 0, v.c1), bx(0.52, 0.6, 0.07, 0, 0.53, -0.23, v.c1), bx(0.58, 0.05, 0.09, 0, 1.13, -0.23, v.wood)];
    [-1, 1].forEach(function (sx) { [-1, 1].forEach(function (sz) { p.push(bx(0.05, 0.46, 0.05, sx * 0.22, 0, sz * 0.22, v.wood)); }); });
    return { parts: p };
  };

  T.bed = function (v) {
    return { parts: [
      bx(1.7, 0.3, 2.1, 0, 0, 0, v.wood), bx(1.62, 0.2, 2.0, 0, 0.3, 0.02, "#f4efe2"), bx(1.66, 0.1, 1.2, 0, 0.42, 0.42, v.c1), bx(1.68, 0.05, 1.22, 0, 0.5, 0.42, v.c2),
      bx(0.62, 0.14, 0.42, -0.4, 0.5, -0.78, "#fbf7ec", "matte", [0, 4, 0]), bx(0.62, 0.14, 0.42, 0.4, 0.5, -0.78, "#fbf7ec", "matte", [0, -4, 0]),
      bx(1.8, 1.1, 0.1, 0, 0, -1.05, v.wood), cy(0.9, 0.9, 0.1, 0, 1.1, -1.05, v.wood, "matte", 24, [90, 0, 0]), bx(1.7, 0.05, 0.12, 0, 0.78, -1.05, gold, "metal"),
      sp(0.06, -0.88, 1.2, -1.05, gold, "metal"), sp(0.06, 0.88, 1.2, -1.05, gold, "metal")] };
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

  function build(slot, variant) {
    const gen = T[slot.type];
    const out = gen(variant);
    return { parts: out.parts, lights: out.lights || [] };
  }

  return { build: build, types: Object.keys(T) };
})();
