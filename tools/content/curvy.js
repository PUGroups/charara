/*
 * The flowing style: rounded furniture and walls with arches and a waving top, for the palaces whose theme says `curvy`.
 * Same plain parts as furn.js (box, cyl, sph). Every piece stays inside the footprint of the straight one it replaces.
 */
var AL = window.AL;

(function () {
  const F = AL.Furn, h = F.h, bx = h.bx, cy = h.cy, sp = h.sp, disc = h.disc, tag = h.tag, gold = "#d6a83c";
  const straight = F.build;

  /** A round bar lying along x, with domed ends; y is its axis. */
  const rollX = function (p, len, r, x, y, z, c, m) {
    p.push(cy(r, r, len - 2 * r, x, y - (len - 2 * r) / 2, z, c, m, 16, [0, 0, 90]), sp(r, x - len / 2 + r, y, z, c, m), sp(r, x + len / 2 - r, y, z, c, m));
  };
  /** The same along z. */
  const rollZ = function (p, len, r, x, y, z, c, m) {
    p.push(cy(r, r, len - 2 * r, x, y - (len - 2 * r) / 2, z, c, m, 16, [90, 0, 0]), sp(r, x, y, z - len / 2 + r, c, m), sp(r, x, y, z + len / 2 - r, c, m));
  };
  /** A slab with rounded corners; y is its underside. */
  const slab = function (p, w, t, d, x, y, z, c, m, r) {
    r = Math.min(r || 0.18, w / 2, d / 2);
    // the corner discs are a hair thinner than the bars, so that their tops do not flicker
    p.push(bx(w - 2 * r, t, d, x, y, z, c, m), bx(w, t, d - 2 * r, x, y, z, c, m));
    [-1, 1].forEach(function (a) { [-1, 1].forEach(function (b) { p.push(cy(r, r, t - 0.002, x + a * (w / 2 - r), y, z + b * (d / 2 - r), c, m, 16)); }); });
  };
  /** A curved leg: a knee that swells outwards and narrows to a ball foot. */
  const leg = function (p, x, z, top, c, m) {
    const s = x < 0 ? -1 : 1;
    p.push(sp(0.05, x, 0.045, z, gold, "metal"), cy(0.04, 0.028, top * 0.55, x + s * 0.012, 0.06, z, c, m, 10, [0, 0, -s * 8]),
      cy(0.055, 0.04, top * 0.45, x, top * 0.55, z, c, m, 10, [0, 0, s * 10]), sp(0.065, x - s * 0.012, top - 0.03, z, c, m));
  };
  /** A horseshoe arch in relief on a wall: `along` is "b" (back) or "l" (left), centre (a, y), radius r. */
  const arch = function (p, along, a, y, r, depth, c, m) {
    const n = 18, from = -25, to = 205, len = r * (to - from) / n * Math.PI / 180 + 0.025;
    for (let i = 0; i < n; i++) {
      const g = from + (i + 0.5) * (to - from) / n, q = g * Math.PI / 180, u = a + Math.cos(q) * r, v = y + Math.sin(q) * r;
      if (along === "b") p.push(bx(len, 0.1, 0.07, u, v - 0.05, depth, c, m, [0, 0, g + 90]));
      else p.push(bx(0.07, 0.1, len, depth, v - 0.05, u, c, m, [-(g + 90), 0, 0]));
    }
  };
  const column = function (p, x, z, top, c) {
    p.push(cy(0.13, 0.15, 0.12, x, 0, z, c, "matte", 14), cy(0.075, 0.09, top - 0.3, x, 0.12, z, "#f1ebdc", "gloss", 14),
      sp(0.11, x, top - 0.17, z, gold, "metal"), cy(0.14, 0.08, 0.16, x, top - 0.14, z, c, "matte", 14));
  };
  /** The walls meet in a quarter circle of this radius (to the middle of the wall) round the point (C, C). */
  const C0 = -2.2, RAD = 0.95;
  /** A quarter ring from the left wall to the back wall: `r` to its middle, `t` thick, `ht` high, underside at `y`. */
  const arc = function (p, r, t, ht, y, c, m) {
    const n = 12;
    for (let i = 0; i < n; i++) {
      const q = Math.PI + (i + 0.5) * Math.PI / 2 / n;
      p.push(bx(r * Math.PI / 2 / n + 0.05, ht, t, C0 + Math.cos(q) * r, y, C0 + Math.sin(q) * r, c, m, [0, Math.atan2(-Math.cos(q), -Math.sin(q)) * 180 / Math.PI, 0]));
    }
  };
  /** Stops the straight wall parts where the curve begins. */
  const trimCorner = function (parts) {
    const out = [];
    parts.forEach(function (q) {
      const back = q.p[2] < -2.6, left = q.p[0] < -2.6;
      if (!back && !left) { out.push(q); return; }
      const i = back ? 0 : 2;
      if (back && left && !(q.sh === "box" && Math.max(q.s[0], q.s[2]) > 1)) return;
      if (q.sh !== "box" || q.ro) { if (q.p[i] > C0) out.push(q); return; }
      const j = q.s[0] >= q.s[2] ? 0 : 2, from = Math.max(C0, q.p[j] - q.s[j] / 2), to = q.p[j] + q.s[j] / 2;
      if (to - from < 0.02) return;
      const o = Object.assign({}, q, { s: q.s.slice(), p: q.p.slice() });
      o.s[j] = to - from; o.p[j] = (from + to) / 2;
      out.push(o);
    });
    return out;
  };
  /** The round corner with the colours of the wall, and rounded ends where the two walls stop. */
  const bend = function (p, v, H, dado) {
    arc(p, RAD, 0.3, H, 0, v.wall);
    arc(p, RAD - 0.17, 0.07, dado, 0, v.band);
    arc(p, RAD - 0.18, 0.08, 0.05, dado, v.trim, "metal");
    arc(p, RAD, 0.38, 0.1, H, v.trim, "metal");
    [[3.15, -3.15], [-3.15, 3.15]].forEach(function (e) { p.push(cy(0.19, 0.19, H, e[0], 0, e[1], v.wall, "matte", 20), sp(0.21, e[0], H + 0.08, e[1], v.trim, "metal")); });
  };
  /** A waving top: half rounds with a golden rim along the straight part of both walls. */
  const crest = function (p, y, r, n, wall, trim) {
    const step = (3.0 - C0) / n;
    for (let i = 0; i < n; i++) {
      const a = C0 + step * (i + 0.5);
      p.push(disc(r + 0.06, 0.2, a, y, -3.15, trim, "metal"), disc(r, 0.3, a, y, -3.15, wall),
        { sh: "cyl", r: [r + 0.06, r + 0.06], h: 0.2, seg: 28, p: [-3.15, y, a], ro: [0, 0, 90], c: trim, m: "metal" },
        { sh: "cyl", r: [r, r], h: 0.3, seg: 28, p: [-3.15, y, a], ro: [0, 0, 90], c: wall, m: "matte" });
      p.push(sp(0.07, a + step / 2, y + 0.12, -3.15, gold, "metal"), sp(0.07, -3.15, y + 0.12, a + step / 2, gold, "metal"));
    }
  };

  const C = {};

  C.walls = function (v) {
    const base = trimCorner(straight({ type: "walls" }, v).parts), out = !!v.outdoor, hi = [], lo = [];
    const H = out ? (v.H || 1.25) : (v.H || 3.2);
    // the walls every room starts with: the same curve, with nothing on them yet
    if (v.id === "base") {
      bend(hi, v, H, 0.95);
      if (out) return { parts: base.concat(hi) };
      tag(hi, "tall");
      bend(lo, v, 0.55, 0.3);
      tag(lo, "low");
      return { parts: base.concat(hi, lo) };
    }
    if (out) {
      bend(hi, v, H, 0.95);
      if (v.pat !== "hedge") crest(hi, H, 0.4, 6, v.wall, v.trim);
      return { parts: base.concat(hi) };
    }
    bend(hi, v, H, 0.95);
    crest(hi, H, 0.46, 5, v.wall, v.trim);
    // a slender arcade in front of the walls: horseshoe arches on columns
    [-1.3, 0.4, 2.1].forEach(function (a) { arch(hi, "b", a, 2.2, 0.75, -2.95, v.trim, "metal"); arch(hi, "l", a, 2.2, 0.75, -2.95, v.trim, "metal"); });
    [-2.12, -0.45, 1.25, 2.92].forEach(function (a) { column(hi, -2.91, a, 1.95, v.band); });
    [-2.12, 2.92].forEach(function (a) { column(hi, a, -2.91, 1.95, v.band); });
    tag(hi, "tall");
    bend(lo, v, 0.55, 0.3);
    crest(lo, 0.55, 0.22, 9, v.wall, v.trim);
    tag(lo, "low");
    return { parts: base.concat(hi, lo) };
  };

  /** The towers and posts of the corners come in to stand on the rounded plinth. */
  C.shape = function (v, slot) {
    const out = straight(slot, v);
    out.parts.forEach(function (q) {
      if (Math.abs(q.p[0]) > 2.6 && Math.abs(q.p[2]) > 2.6) { q.p[0] -= Math.sign(q.p[0]) * 0.3; q.p[2] -= Math.sign(q.p[2]) * 0.3; }
    });
    return out;
  };

  C.diwan = function (v) {
    const L = v.L || 2.8, p = [], trim = v.trim || gold;
    slab(p, L, 0.16, 0.95, 0, 0.18, 0, v.wood, "matte", 0.3);
    rollX(p, L - 0.2, 0.035, 0, 0.26, 0.47, trim, "metal");
    [-1, 1].forEach(function (s) { leg(p, s * (L / 2 - 0.2), 0.3, 0.2, v.wood); leg(p, s * (L / 2 - 0.2), -0.3, 0.2, v.wood); });
    slab(p, L - 0.14, 0.14, 0.86, 0, 0.32, 0.02, v.c1, "matte", 0.3);
    rollX(p, L - 0.2, 0.09, 0, 0.42, 0.34, v.c1);
    // the back: three swelling humps, the middle one highest
    [[-L * 0.3, 0.34, 0.66], [0, 0.44, 0.72], [L * 0.3, 0.34, 0.66]].forEach(function (q) {
      p.push(disc(q[1] + 0.035, 0.12, q[0], q[2], -0.39, trim, "metal"), disc(q[1], 0.2, q[0], q[2], -0.36, v.c1), sp(0.045, q[0], q[2] - 0.04, -0.24, trim, "metal"));
    });
    rollX(p, L - 0.1, 0.13, 0, 0.62, -0.34, v.c1);
    // rolled arms
    [-1, 1].forEach(function (s) {
      rollZ(p, 0.92, 0.17, s * (L / 2 - 0.17), 0.58, 0.01, v.c1);
      p.push(bx(0.26, 0.24, 0.8, s * (L / 2 - 0.17), 0.34, 0.01, v.c1), disc(0.1, 0.02, s * (L / 2 - 0.17), 0.58, 0.47, trim, "metal"), sp(0.04, s * (L / 2 - 0.17), 0.58, 0.485, v.c2));
    });
    rollX(p, 0.5, 0.14, -L / 4, 0.62, -0.14, v.c2);
    rollX(p, 0.5, 0.14, L / 4, 0.62, -0.14, v.c3);
    p.push(sp(0.19, 0.02, 0.62, -0.15, v.c2));
    return { parts: p };
  };

  C.table = function (v, slot) {
    if (v.style === "long") return straight(slot, v);
    const m = v.metal || gold, p = [], low = v.style === "low", y = low ? 0.28 : 0.42;
    const lobes = v.style === "square" ? 4 : v.style === "hex" ? 6 : v.style === "low" ? 8 : 0;
    p.push(cy(0.56, 0.56, 0.06, 0, y, 0, v.top, "gloss", 32), cy(0.6, 0.6, 0.025, 0, y - 0.02, 0, m, "metal", 32));
    // a scalloped rim: the looks differ by the number of petals
    for (let i = 0; i < lobes; i++) { const a = i / lobes * Math.PI * 2; p.push(cy(0.22, 0.22, 0.055, Math.cos(a) * 0.48, y - 0.002, Math.sin(a) * 0.48, v.top, "gloss", 20)); }
    p.push(sp(0.13, 0, y * 0.55, 0, m, "metal"), cy(0.04, 0.07, y, 0, 0, 0, m, "metal", 12), cy(0.2, 0.3, 0.07, 0, 0, 0, m, "metal", 24), cy(0.34, 0.1, 0.08, 0, y - 0.08, 0, m, "metal", 24));
    p.push(cy(0.2, 0.2, 0.02, 0, y + 0.06, -0.08, v.tray || "#b9892b", "metal", 24), sp(0.1, 0, y + 0.16, -0.08, "#f4efe3", "gloss"), cy(0.0, 0.05, 0.07, 0, y + 0.24, -0.08, m, "metal", 10),
      cy(0.05, 0.035, 0.09, 0.22, y + 0.06, 0.14, "#f4efe3", "gloss", 12), cy(0.05, 0.035, 0.09, -0.22, y + 0.06, 0.12, "#f4efe3", "gloss", 12));
    return { parts: p };
  };

  C.desk = function (v) {
    const p = [], w2 = v.wood2 || v.wood;
    slab(p, 1.6, 0.06, 0.8, 0, 0.7, 0, v.wood, "gloss", 0.3);
    slab(p, 1.5, 0.08, 0.72, 0, 0.62, 0, w2, "matte", 0.28);
    [-1, 1].forEach(function (s) { leg(p, s * 0.64, 0.27, 0.64, v.wood); leg(p, s * 0.64, -0.27, 0.64, v.wood); });
    p.push(sp(0.03, 0, 0.66, 0.37, gold, "metal"),
      bx(0.3, 0.05, 0.22, -0.35, 0.76, 0.02, "#e8dfc6", "matte", [0, 8, 0]), bx(0.28, 0.05, 0.2, -0.35, 0.81, 0.02, v.book || "#7b1f2e", "matte", [0, -6, 0]),
      cy(0.1, 0.12, 0.03, 0.55, 0.76, -0.18, gold, "metal", 14), cy(0.015, 0.015, 0.32, 0.55, 0.79, -0.18, gold, "metal", 8), sp(0.12, 0.55, 1.1, -0.18, v.shade || "#1f8a8a", "glow", true));
    return { parts: p, lights: [{ p: [0.55, 1.05, -0.1], c: "#ffd890", i: 0.5, d: 4 }] };
  };

  C.wardrobe = function (v) {
    const p = [], w2 = v.wood2 || v.wood, panel = v.panel || w2, inset = v.inset || gold;
    slab(p, 1.5, 1.95, 0.6, 0, 0.14, 0, v.wood, "matte", 0.22);
    slab(p, 1.58, 0.09, 0.68, 0, 2.09, 0, w2, "matte", 0.26);
    slab(p, 1.56, 0.08, 0.66, 0, 0.08, 0, w2, "matte", 0.24);
    p.push(disc(0.5, 0.5, 0, 2.12, 0, v.wood), disc(0.36, 0.52, 0, 2.12, 0, inset, "metal"), disc(0.3, 0.54, 0, 2.12, 0, panel), sp(0.08, 0, 2.66, 0, gold, "metal"));
    [-1, 1].forEach(function (s) {
      leg(p, s * 0.6, 0.2, 0.1, v.wood);
      // each door: an arched panel
      p.push(bx(0.56, 1.45, 0.03, s * 0.33, 0.28, 0.305, panel), disc(0.28, 0.03, s * 0.33, 1.73, 0.305, panel),
        bx(0.36, 0.55, 0.035, s * 0.33, 1.18, 0.318, inset, "metal"), disc(0.18, 0.035, s * 0.33, 1.73, 0.318, inset, "metal"), sp(0.04, s * 0.07, 1.05, 0.34, gold, "metal"),
        sp(0.09, s * 0.66, 2.24, 0.2, gold, "metal"));
    });
    return { parts: p };
  };

  C.nightstand = function (v) {
    const p = [], w2 = v.wood2 || v.wood, shade = v.shade || "#e9b86a";
    p.push(sp(0.25, 0, 0.36, 0, v.wood), cy(0.2, 0.25, 0.2, 0, 0.36, 0, v.wood, "matte", 24), cy(0.28, 0.28, 0.05, 0, 0.6, 0, w2, "gloss", 28), cy(0.29, 0.29, 0.02, 0, 0.58, 0, gold, "metal", 28), sp(0.025, 0, 0.4, 0.25, gold, "metal"));
    [-1, 1].forEach(function (s) { leg(p, s * 0.15, 0.12, 0.2, v.wood); leg(p, s * 0.15, -0.12, 0.2, v.wood); });
    p.push(sp(0.08, 0, 0.72, 0, gold, "metal"), cy(0.015, 0.015, 0.2, 0, 0.75, 0, gold, "metal", 8), sp(0.16, 0, 0.95, 0, shade, "glow", true), sp(0.03, 0, 1.13, 0, gold, "metal"));
    return { parts: p, lights: [{ p: [0, 1.0, 0.1], c: shade, i: 0.5, d: 4 }] };
  };

  C.sideboard = function (v) {
    const p = [], w2 = v.wood2 || v.wood;
    slab(p, 1.9, 0.72, 0.5, 0, 0.19, 0, v.wood, "matte", 0.24);
    slab(p, 2.0, 0.06, 0.56, 0, 0.91, 0, v.top || v.wood, "gloss", 0.27);
    [-1, 1].forEach(function (s) {
      leg(p, s * 0.76, 0.16, 0.2, v.wood); leg(p, s * 0.76, -0.16, 0.2, v.wood);
      p.push(bx(0.6, 0.34, 0.03, s * 0.36, 0.26, 0.25, w2), disc(0.3, 0.03, s * 0.36, 0.6, 0.25, w2), sp(0.035, s * 0.08, 0.5, 0.29, gold, "metal"));
    });
    p.push(sp(0.17, -0.55, 1.13, 0, v.vase, "gloss"), cy(0.05, 0.09, 0.2, -0.55, 1.24, 0, v.vase, "gloss", 14), cy(0.09, 0.05, 0.05, -0.55, 1.44, 0, gold, "metal", 14), cy(0.14, 0.08, 0.08, 0.5, 0.97, 0, gold, "metal", 18));
    return { parts: p };
  };

  C.bench = function (v) {
    const p = [];
    slab(p, 1.8, 0.1, 0.55, 0, 0.36, 0, v.seat, "gloss", 0.27);
    [-1, 1].forEach(function (s) {
      p.push(cy(0.11, 0.17, 0.36, s * 0.6, 0, 0, v.base, "matte", 18), disc(0.2, 0.08, s * 0.8, 0.54, -0.02, v.base), disc(0.09, 0.1, s * 0.8, 0.54, -0.02, gold, "metal"));
    });
    [-0.45, 0, 0.45].forEach(function (x, i) { p.push(disc(i === 1 ? 0.3 : 0.25, 0.08, x, i === 1 ? 0.62 : 0.57, -0.23, v.seat, "gloss")); });
    rollX(p, 1.6, 0.06, 0, 0.56, -0.21, v.base);
    return { parts: p };
  };

  C.chair = function (v, slot) {
    const st = v.style || "wood";
    if (st === "pouf" || st === "highback") return straight(slot, v);
    const p = [], c2 = v.c2 || v.c1;
    if (st === "armchair") {
      slab(p, 0.82, 0.2, 0.7, 0, 0.24, 0.02, v.c1, "matte", 0.24);
      p.push(disc(0.36, 0.16, 0, 0.86, -0.27, v.c1), bx(0.72, 0.42, 0.16, 0, 0.44, -0.27, v.c1), sp(0.05, 0, 1.24, -0.27, gold, "metal"));
      [-1, 1].forEach(function (s) { rollZ(p, 0.7, 0.11, s * 0.34, 0.6, 0.02, v.c1); p.push(bx(0.14, 0.2, 0.6, s * 0.34, 0.4, 0.02, v.c1), leg(p, s * 0.31, 0.26, 0.26, v.wood) || sp(0.03, s * 0.34, 0.6, 0.38, gold, "metal"), leg(p, s * 0.31, -0.24, 0.26, v.wood) || sp(0.03, s * 0.34, 0.6, -0.34, gold, "metal")); });
      slab(p, 0.54, 0.1, 0.52, 0, 0.44, 0.06, c2, "matte", 0.2);
    } else {
      p.push(cy(0.29, 0.27, 0.08, 0, 0.45, 0, v.c1, "matte", 24), cy(0.3, 0.3, 0.02, 0, 0.44, 0, v.wood, "matte", 24), disc(0.25, 0.06, 0, 0.93, -0.23, v.wood), disc(0.18, 0.07, 0, 0.93, -0.23, v.c1));
      [-1, 1].forEach(function (sx) { p.push(cy(0.025, 0.03, 0.42, sx * 0.16, 0.5, -0.23, v.wood, "matte", 8)); [-1, 1].forEach(function (sz) { leg(p, sx * 0.19, sz * 0.19, 0.46, v.wood); }); });
    }
    return { parts: p };
  };

  /** The floor body and plinth with rounded corners. */
  const flatShell = F.shell;
  F.shell = function (r) {
    if (!r.round) return flatShell(r);
    const p = [];
    slab(p, 6.4, 0.297, 6.4, 0, -0.3, 0, r.floor.b, "matte", 1.0);
    slab(p, 7.0, 0.32, 7.0, 0, -0.62, 0, r.plinth || "#d8c8a0", "matte", 1.3);
    slab(p, 6.8, 0.06, 6.8, 0, -0.32, 0, r.trim, "metal", 1.2);
    return p;
  };

  F.build = function (slot, v, curvy) {
    const gen = curvy && C[slot.type];
    if (!gen) return straight(slot, v);
    const out = gen(v, slot);
    return { parts: out.parts, lights: out.lights || [] };
  };
})();
