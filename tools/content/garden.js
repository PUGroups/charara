/*
 * DATA (portable): the garden around one palace. Six rooms of 7 x 7 m stand on a terrace of 17.2 x 25.8 m (x -8.6..8.6, z -17.2..8.6) with a cross-shaped
 * path between them; outside the terrace there are paths with water channels, gates, a pavilion, hedges, flower beds, a pond, trees and lamps.
 * Like the furniture it is plain parts (box / cylinder / sphere) in world metres, y up; the lawn is at y = WORLD.lawn.y.
 * The default camera looks from +x +z, 45 degrees down. Tall things are therefore kept away from the near sides of the rooms (hides()).
 * A theme (see palaces.js) says what the palace looks like: colours, the pavilion, the gates and the trees.
 * Kotlin/libGDX: the parts become meshes (core/Palace3D.kt).
 */
var AL = window.AL = window.AL || {};
AL.Data = AL.Data || {};

/** The size of the terrace. The rooms keep the places they always had; the two new ones stand behind them (z -12.9). */
AL.Data.TERRACE = { x: 8.6, z0: -17.2, z1: 8.6, y: -0.5, h: 0.2 };

AL.Garden = (function () {
  const H = AL.Furn.h, bx = H.bx, cy = H.cy, sp = H.sp, seeded = H.seeded;
  const T = AL.Data.TERRACE, Y = -0.7, TY = T.y, TX = T.x;
  const R2D = 180 / Math.PI, gold = "#d6a83c";
  const ROOMS = [[0.8, 7.8, 0.8, 7.8], [-7.8, -0.8, 0.8, 7.8], [0.8, 7.8, -7.8, -0.8], [-7.8, -0.8, -7.8, -0.8], [0.8, 7.8, -16.4, -9.4], [-7.8, -0.8, -16.4, -9.4]];
  const TAN = 1.15, VX = -0.659, VZ = -0.752;     // the default view: from +x +z, about 49 degrees down
  const SHIFT = 8.6;                              // the far half of the old garden moved back by this much when the third row of rooms was added

  /** Would something h metres above the lawn at (x, z) hide part of a room, seen from the default camera? */
  function hides(x, z, h) {
    const len = Math.max(0, h - 0.7) / TAN;
    for (let s = 0; s <= len + 0.01; s += 0.35) {
      const px = x + VX * s, pz = z + VZ * s;
      for (let i = 0; i < ROOMS.length; i++) { const r = ROOMS[i]; if (px > r[0] - 0.6 && px < r[1] + 0.6 && pz > r[2] - 0.6 && pz < r[3] + 0.6) return true; }
    }
    return false;
  }

  /** Copies parts to another place: moved by (dx, dy, dz), scaled by k, turned by `turn` degrees about y (parts that have their own rotation are not turned). */
  function place(parts, dx, dy, dz, k, turn) {
    k = k || 1;
    const t = (turn || 0) / R2D, c = Math.cos(t), s = Math.sin(t);
    return parts.map(function (q) {
      const o = Object.assign({}, q), x = q.p[0] * k, z = q.p[2] * k;
      o.p = [x * c + z * s + dx, q.p[1] * k + dy, -x * s + z * c + dz];
      if (turn && !q.ro) o.ro = [0, turn, 0];
      if (q.s) o.s = [q.s[0] * k, q.s[1] * k, q.s[2] * k];
      if (q.sh === "cyl") { o.r = [q.r[0] * k, q.r[1] * k]; o.h = q.h * k; }
      if (q.sh === "sph") o.r = q.r * k;
      return o;
    });
  }
  const make = function (type, v) { return AL.Furn.build({ type: type }, v).parts; };

  // ---------------------------------------------------------------- the plants
  function roundTree(P, x, z, k, a, b) {
    P.push(cy(0.13 * k, 0.2 * k, 1.7 * k, x, Y, z, "#6b4a2a", "matte", 8),
      sp(1.45 * k, x, Y + 2.55 * k, z, a, "matte", false, 10), sp(1.05 * k, x + 0.75 * k, Y + 2.2 * k, z + 0.35 * k, b, "matte", false, 10),
      sp(1.0 * k, x - 0.7 * k, Y + 2.25 * k, z - 0.45 * k, b, "matte", false, 10), sp(0.85 * k, x + 0.1 * k, Y + 3.45 * k, z - 0.1 * k, a, "matte", false, 10));
  }
  /** A tree with fruit dots (oranges, lemons, pomegranates). */
  function fruitTree(P, x, z, k, r, a, b, fruit) {
    roundTree(P, x, z, k * 0.72, a, b);
    for (let i = 0; i < 7; i++) { const t = r() * 6.28, d = 0.7 + r() * 0.5; P.push(sp(0.12 * k, x + Math.cos(t) * d * k, Y + (1.9 + r() * 1.0) * k, z + Math.sin(t) * d * k, fruit, "matte", false, 6)); }
  }
  function blossomTree(P, x, z, k, a, b) { roundTree(P, x, z, k * 0.85, a || "#f2b3c8", b || "#e89ab6"); }
  /** An olive tree: a short, thick trunk and a wide, grey-green crown. */
  function oliveTree(P, x, z, k) {
    P.push(cy(0.22 * k, 0.3 * k, 1.1 * k, x, Y, z, "#7a6a50", "matte", 7), cy(0.1 * k, 0.14 * k, 0.9 * k, x + 0.18 * k, Y + 0.8 * k, z, "#7a6a50", "matte", 6, [0, 0, -18]),
      sp(1.25 * k, x, Y + 2.0 * k, z, "#8da36a", "matte", false, 10), sp(0.95 * k, x + 0.85 * k, Y + 1.75 * k, z + 0.3 * k, "#7a9360", "matte", false, 10),
      sp(0.9 * k, x - 0.8 * k, Y + 1.8 * k, z - 0.3 * k, "#9bb078", "matte", false, 10), sp(0.7 * k, x + 0.1 * k, Y + 2.7 * k, z, "#8da36a", "matte", false, 9));
  }
  function cypress(P, x, z, k) {
    P.push(cy(0.1 * k, 0.14 * k, 0.8 * k, x, Y, z, "#5a3f24", "matte", 6), cy(0, 0.85 * k, 3.4 * k, x, Y + 0.6 * k, z, "#2c6636", "matte", 8), cy(0, 0.62 * k, 2.5 * k, x, Y + 2.2 * k, z, "#357a40", "matte", 8));
  }
  function bush(P, x, z, k, c) { P.push(sp(0.7 * k, x, Y + 0.45 * k, z, c || "#3f8a3a", "matte", false, 8), sp(0.5 * k, x + 0.55 * k, Y + 0.32 * k, z + 0.2 * k, "#4c9a44", "matte", false, 8)); }
  function hedge(P, th, cx, cz, len, alongX, h) {
    const w = 0.55;
    P.push(bx(alongX ? len : w, h, alongX ? w : len, cx, Y, cz, th.hedge), bx(alongX ? len - 0.12 : w - 0.12, 0.1, alongX ? w - 0.12 : len - 0.12, cx, Y + h, cz, th.hedgeTop));
  }
  function topiary(P, th, x, z, y0, k) {
    P.push(cy(0.2 * k, 0.26 * k, 0.4 * k, x, y0, z, "#c9a24a", "metal", 8), cy(0.05 * k, 0.07 * k, 0.4 * k, x, y0 + 0.4 * k, z, "#5a3f24", "matte", 6), sp(0.42 * k, x, y0 + 0.95 * k, z, th.topiary, "matte", false, 9));
  }
  function bed(P, th, cx, cz, w, d, blooms) {
    P.push(bx(w, 0.24, d, cx, Y, cz, th.bedStone), bx(w - 0.18, 0.05, d - 0.18, cx, Y + 0.24, cz, "#4a3220"));
    const nx = Math.round(w / 0.5), nz = Math.max(1, Math.round(d / 0.5));
    for (let i = 0; i < nx; i++) for (let j = 0; j < nz; j++) {
      const x = cx - w / 2 + (i + 0.5) * w / nx, z = cz - d / 2 + (j + 0.5) * d / nz;
      P.push(sp(0.13, x, Y + 0.36, z, "#3f8a3a", "matte", false, 6), sp(0.1, x, Y + 0.52, z, blooms[(i + j) % blooms.length], "matte", false, 6));
    }
  }
  function pond(P, th, x, z, R, r) {
    const n = 22;
    P.push(cy(R, R, 0.2, x, Y, z, th.pondWall, "matte", 28), cy(R - 0.05, R - 0.05, 0.03, x, Y + 0.2, z, th.water, "water", 28));
    for (let i = 0; i < n; i++) {
      const a = i / n * Math.PI * 2, len = 2 * Math.PI * (R + 0.2) / n + 0.05;
      P.push(bx(len, 0.3 + (i % 3) * 0.04, 0.46, x + Math.cos(a) * (R + 0.18), Y, z + Math.sin(a) * (R + 0.18), i % 2 ? th.pondA : th.pondB, "matte", [0, 90 - a * R2D, 0]));
    }
    for (let i = 0; i < 7; i++) {
      const a = r() * 6.28, d = r() * (R - 0.9), px = x + Math.cos(a) * d, pz = z + Math.sin(a) * d;
      P.push(cy(0.34, 0.34, 0.015, px, Y + 0.21, pz, "#3f9a45", "matte", 10));
      if (i % 2) P.push(sp(0.1, px + 0.05, Y + 0.28, pz, th.lily, "matte", false, 6));
    }
    for (let i = 0; i < 5; i++) { const a = 0.6 + i * 1.25, px = x + Math.cos(a) * (R + 0.75), pz = z + Math.sin(a) * (R + 0.75); P.push(bx(0.75, 0.42, 0.55, px, Y, pz, "#9d9a90", "matte", [0, a * 40, 0])); }
    for (let i = 0; i < 9; i++) { const a = 3.4 + i * 0.12, px = x + Math.cos(a) * (R - 0.25), pz = z + Math.sin(a) * (R - 0.25); P.push(cy(0.015, 0.02, 1.0 + (i % 3) * 0.2, px, Y + 0.2, pz, "#7a9a45", "matte", 4), cy(0.04, 0.04, 0.2, px, Y + 1.0 + (i % 3) * 0.2, pz, "#6b4a2a", "matte", 6)); }
  }

  // ---------------------------------------------------------------- the pavilion in a far corner of the lawn
  const KIOSKS = {
    /** Six slender columns under a golden ring and a turquoise dome. */
    dome: function (P, th, x, z) {
      P.push(cy(2.4, 2.5, 0.3, x, Y, z, "#e0d3b4", "matte", 6), cy(2.1, 2.1, 0.04, x, Y + 0.3, z, th.kioskFloor, "matte", 6));
      for (let i = 0; i < 6; i++) { const a = i / 6 * Math.PI * 2; P.push(cy(0.09, 0.11, 2.4, x + Math.sin(a) * 1.9, Y + 0.34, z + Math.cos(a) * 1.9, "#f1e9d2", "matte", 8)); }
      P.push(cy(2.15, 2.15, 0.2, x, Y + 2.74, z, gold, "metal", 6), sp(2.05, x, Y + 2.94, z, th.dome, "gloss", true, 16), cy(0.04, 0.04, 0.5, x, Y + 4.9, z, gold, "metal", 6), sp(0.1, x, Y + 5.45, z, gold, "metal", false, 8),
        cy(0.5, 0.5, 0.06, x, Y + 0.34, z, "#b9892b", "metal", 12), cy(0.07, 0.1, 0.34, x, Y + 0.34, z, "#b9892b", "metal", 8));
    },
    /** A white cube with a white dome, a blue band and a blue door: a little qubba. */
    qubba: function (P, th, x, z) {
      P.push(bx(5.0, 0.3, 5.0, x, Y, z, "#e6e0d0"), bx(3.8, 2.7, 3.8, x, Y + 0.3, z, "#f7f4ec"), bx(3.9, 0.22, 3.9, x, Y + 3.0, z, th.blue), bx(4.0, 0.12, 4.0, x, Y + 3.22, z, "#f7f4ec"));
      P.push(sp(1.85, x, Y + 3.34, z, "#fbf9f2", "gloss", true, 18), cy(1.9, 1.9, 0.16, x, Y + 3.34, z, th.blue, "matte", 18), cy(0.04, 0.04, 0.5, x, Y + 5.2, z, gold, "metal", 6), sp(0.12, x, Y + 5.75, z, gold, "metal", false, 8));
      // the door and two windows on the side that faces the viewer
      P.push(bx(1.0, 1.5, 0.12, x, Y + 0.3, z + 1.9, th.blue), { sh: "cyl", r: [0.5, 0.5], h: 0.12, seg: 20, p: [x, Y + 1.8, z + 1.9], ro: [90, 0, 0], c: th.blue, m: "matte" },
        bx(0.7, 1.2, 0.14, x, Y + 0.3, z + 1.9, "#2a2018"), { sh: "cyl", r: [0.35, 0.35], h: 0.14, seg: 20, p: [x, Y + 1.5, z + 1.9], ro: [90, 0, 0], c: "#2a2018", m: "matte" });
      [-1, 1].forEach(function (s) { P.push(bx(0.5, 0.7, 0.12, x + s * 1.3, Y + 1.5, z + 1.9, th.blue), bx(0.3, 0.5, 0.14, x + s * 1.3, Y + 1.6, z + 1.9, "#2a2018")); });
      P.push(bx(1.2, 0.18, 0.7, x, Y + 0.3, z + 2.35, "#e6e0d0"), bx(1.6, 0.18, 0.5, x, Y + 0.12, z + 2.7, "#e6e0d0"));
    },
    /** Papyrus columns holding a stepped slab with a gold edge. */
    pavilion: function (P, th, x, z) {
      P.push(bx(5.4, 0.3, 5.4, x, Y, z, th.stoneB), bx(5.0, 0.2, 5.0, x, Y + 0.3, z, th.stoneA));
      [-1, 1].forEach(function (a) { [-1, 0, 1].forEach(function (b) {
        const cx = x + a * 2.0, cz = z + b * 2.0;
        P.push(cy(0.3, 0.3, 0.16, cx, Y + 0.5, cz, th.stoneB, "matte", 8), cy(0.2, 0.24, 2.3, cx, Y + 0.66, cz, th.stoneA, "matte", 10), cy(0.32, 0.2, 0.4, cx, Y + 2.96, cz, th.accent, "matte", 10), bx(0.7, 0.18, 0.7, cx, Y + 3.36, cz, th.stoneB));
      }); });
      P.push(bx(5.1, 0.3, 5.1, x, Y + 3.54, z, th.stoneA), bx(4.6, 0.2, 4.6, x, Y + 3.84, z, th.stoneB), bx(3.6, 0.2, 3.6, x, Y + 4.04, z, th.stoneA), bx(5.2, 0.1, 5.2, x, Y + 3.5, z, gold, "metal"));
      P.push(cy(0.9, 1.0, 0.3, x, Y + 0.5, z, th.stoneB, "matte", 12), cy(0.8, 0.8, 0.04, x, Y + 0.78, z, th.water, "water", 12), cy(0.1, 0.14, 0.7, x, Y + 0.5, z, th.stoneA, "matte", 8), sp(0.1, x, Y + 1.3, z, gold, "metal"));
    },
    /** Four stone piers under a flat roof and a low grey dome, with a basin of water in the middle: a loggia. */
    loggia: function (P, th, x, z) {
      P.push(bx(5.0, 0.3, 5.0, x, Y, z, th.stoneB), bx(4.6, 0.12, 4.6, x, Y + 0.3, z, th.kioskFloor));
      [-1, 1].forEach(function (a) { [-1, 1].forEach(function (b) {
        const px = x + a * 2.0, pz = z + b * 2.0;
        P.push(bx(0.7, 0.3, 0.7, px, Y + 0.42, pz, th.stoneB), bx(0.52, 2.3, 0.52, px, Y + 0.72, pz, th.stoneA), bx(0.74, 0.22, 0.74, px, Y + 3.02, pz, th.stoneB));
      }); });
      [-1, 1].forEach(function (s) { P.push(bx(4.0, 0.34, 0.4, x, Y + 3.0, z + s * 2.0, th.stoneA), bx(0.4, 0.34, 4.0, x + s * 2.0, Y + 3.0, z, th.stoneA)); });
      P.push(bx(5.2, 0.24, 5.2, x, Y + 3.34, z, th.stoneB), bx(5.3, 0.08, 5.3, x, Y + 3.58, z, gold, "metal"), sp(1.5, x, Y + 3.66, z, th.dome, "gloss", true, 16),
        cy(0.04, 0.04, 0.5, x, Y + 5.1, z, gold, "metal", 6), sp(0.1, x, Y + 5.65, z, gold, "metal", false, 8));
      P.push(cy(0.9, 1.0, 0.3, x, Y + 0.42, z, th.stoneB, "matte", 12), cy(0.8, 0.8, 0.04, x, Y + 0.7, z, th.water, "water", 12), cy(0.1, 0.14, 0.7, x, Y + 0.42, z, th.stoneA, "matte", 8),
        sp(0.1, x, Y + 1.22, z, gold, "metal"));
    },
    /** Eight columns ringed in black and white stone under a pointed grey dome. */
    ablaq: function (P, th, x, z) {
      P.push(cy(2.5, 2.6, 0.3, x, Y, z, "#efe9da", "matte", 8), cy(2.1, 2.1, 0.04, x, Y + 0.3, z, th.kioskFloor, "matte", 8));
      for (let i = 0; i < 8; i++) {
        const a = i / 8 * Math.PI * 2, cx = x + Math.sin(a) * 1.95, cz = z + Math.cos(a) * 1.95;
        for (let k = 0; k < 6; k++) P.push(cy(0.15, 0.15, 0.4, cx, Y + 0.34 + k * 0.4, cz, k % 2 ? "#2a2a2e" : "#f2eee2", "matte", 8));
        P.push(cy(0.22, 0.15, 0.14, cx, Y + 2.74, cz, gold, "metal", 8));
      }
      P.push(cy(2.25, 2.25, 0.22, x, Y + 2.88, z, "#2a2a2e", "matte", 8), cy(2.1, 2.1, 0.14, x, Y + 3.1, z, "#f2eee2", "matte", 8), sp(1.9, x, Y + 3.24, z, "#8e949a", "gloss", true, 16),
        cy(0, 0.7, 1.0, x, Y + 5.0, z, "#7c838a", "gloss", 12), cy(0.03, 0.03, 0.5, x, Y + 5.9, z, gold, "metal", 6), sp(0.1, x, Y + 6.4, z, gold, "metal", false, 8),
        cy(0.6, 0.6, 0.06, x, Y + 0.34, z, "#b9892b", "metal", 12), cy(0.06, 0.1, 0.34, x, Y + 0.34, z, "#b9892b", "metal", 8));
    },
    /** A mud-brick tower house of four storeys, as in Sana'a and Shibam: white bands, white-framed windows with a coloured fan light, a little room on the roof. */
    tower: function (P, th, x, z) {
      P.push(bx(5.0, 0.3, 5.0, x, Y, z, th.stoneB), bx(4.2, 0.2, 4.2, x, Y + 0.3, z, th.kioskFloor));
      const W = [3.4, 3.3, 3.2, 3.1], fan = ["#d6402f", "#2f8a4a", "#2a6fb0", "#f2c64a"], white = "#f7f4ec", dark = "#2a2018";
      let y = Y + 0.5;
      for (let i = 0; i < 4; i++) {
        const w = W[i], h = 1.2, e = w / 2;
        P.push(bx(w, h, w, x, y, z, th.stoneA), bx(w + 0.16, 0.14, w + 0.16, x, y + h, z, white));
        [-0.8, 0.8].forEach(function (o, j) {
          P.push(bx(0.62, 0.86, 0.1, x + o, y + 0.18, z + e, white), bx(0.4, 0.5, 0.12, x + o, y + 0.2, z + e, dark), cy(0.26, 0.26, 0.12, x + o, y + 0.7, z + e, fan[(i + j) % 4], "gloss", 12, [90, 0, 0]));
          P.push(bx(0.1, 0.86, 0.62, x + e, y + 0.18, z + o, white), bx(0.12, 0.5, 0.4, x + e, y + 0.2, z + o, dark), cy(0.26, 0.26, 0.12, x + e, y + 0.7, z + o, fan[(i + j + 2) % 4], "gloss", 12, [0, 0, 90]));
        });
        y += h + 0.14;
      }
      const q = W[3] / 2 - 0.22;
      [[-1, -1], [-1, 0], [-1, 1], [0, -1], [0, 1], [1, -1], [1, 0], [1, 1]].forEach(function (c) { P.push(bx(0.42, 0.36, 0.42, x + c[0] * q, y, z + c[1] * q, white)); });
      P.push(bx(1.3, 0.8, 1.3, x, y, z, th.stoneB), bx(1.44, 0.12, 1.44, x, y + 0.8, z, white), bx(0.5, 0.4, 0.1, x, y + 0.2, z + 0.66, dark), cy(0.25, 0.25, 0.12, x, y + 0.5, z + 0.66, fan[1], "gloss", 12, [90, 0, 0]));
    },
    /** Four pillars with coloured bands under a green-tiled pyramid roof, a gold finial and a basin inside: a Moroccan pavilion. */
    hiproof: function (P, th, x, z) {
      P.push(bx(5.0, 0.3, 5.0, x, Y, z, th.stoneB), bx(4.6, 0.12, 4.6, x, Y + 0.3, z, th.kioskFloor));
      [-1, 1].forEach(function (a) { [-1, 1].forEach(function (b) {
        const px = x + a * 2.0, pz = z + b * 2.0;
        P.push(bx(0.62, 0.3, 0.62, px, Y + 0.42, pz, th.stoneB), bx(0.46, 2.3, 0.46, px, Y + 0.72, pz, th.stoneA), bx(0.52, 0.14, 0.52, px, Y + 1.2, pz, th.accent), bx(0.52, 0.14, 0.52, px, Y + 2.2, pz, th.accent), bx(0.66, 0.2, 0.66, px, Y + 3.02, pz, th.stoneB));
      }); });
      [-1, 1].forEach(function (s) { P.push(bx(4.0, 0.3, 0.36, x, Y + 3.0, z + s * 2.0, th.stoneA), bx(0.36, 0.3, 4.0, x + s * 2.0, Y + 3.0, z, th.stoneA)); });
      P.push(bx(5.5, 0.2, 5.5, x, Y + 3.3, z, th.stoneB), bx(5.6, 0.08, 5.6, x, Y + 3.5, z, gold, "metal"), cy(0, 3.85, 2.3, x, Y + 3.58, z, th.dome, "gloss", 4, [0, 45, 0]),
        cy(0.04, 0.04, 0.6, x, Y + 5.8, z, gold, "metal", 6), sp(0.12, x, Y + 6.5, z, gold, "metal", false, 8));
      P.push(cy(0.9, 1.0, 0.3, x, Y + 0.42, z, th.stoneB, "matte", 12), cy(0.8, 0.8, 0.04, x, Y + 0.7, z, th.water, "water", 12), cy(0.1, 0.14, 0.7, x, Y + 0.42, z, th.stoneA, "matte", 8), sp(0.1, x, Y + 1.22, z, gold, "metal"));
    },
    /** A Najdi mud-brick house: tapering walls, stepped triangles along the roof, small dark windows, a door framed in white and palm beams that stick out. */
    najdi: function (P, th, x, z) {
      const white = "#f4efe0", dark = "#2a2018";
      P.push(bx(5.0, 0.3, 5.0, x, Y, z, th.stoneB), bx(4.0, 1.5, 4.0, x, Y + 0.3, z, th.stoneA), bx(3.8, 1.3, 3.8, x, Y + 1.8, z, th.stoneA), bx(3.92, 0.14, 3.92, x, Y + 3.1, z, th.stoneB));
      for (let i = -2; i <= 2; i++) {
        const o = i * 0.8;
        [[o, 1.84], [o, -1.84], [1.84, o], [-1.84, o]].forEach(function (c) { P.push(bx(0.5, 0.22, 0.5, x + c[0], Y + 3.24, z + c[1], white), bx(0.26, 0.22, 0.26, x + c[0], Y + 3.46, z + c[1], white)); });
      }
      P.push(bx(0.9, 1.5, 0.12, x - 0.9, Y + 0.3, z + 2.0, white), bx(0.64, 1.3, 0.14, x - 0.9, Y + 0.3, z + 2.0, "#5a3a1f"));
      [0.5, 1.2].forEach(function (o) {
        P.push(bx(0.4, 0.6, 0.1, x + o, Y + 1.5, z + 1.9, white), bx(0.26, 0.44, 0.12, x + o, Y + 1.58, z + 1.9, dark));
        P.push(bx(0.1, 0.6, 0.4, x + 1.95, Y + 1.5, z + o - 0.4, white), bx(0.12, 0.44, 0.26, x + 1.95, Y + 1.58, z + o - 0.4, dark));
      });
      [-1.2, 0, 1.2].forEach(function (o) { P.push(cy(0.09, 0.09, 0.9, x + 1.6, Y + 2.6, z + o, "#6b4a2a", "matte", 6, [0, 0, 90])); });
      P.push(bx(1.1, 0.14, 0.6, x - 0.9, Y + 0.16, z + 2.4, th.stoneB));
    }

  };

  // ---------------------------------------------------------------- the gates at the ends of the paths
  const GATES = {
    lantern: function (P, th, px, pz) {
      P.push(bx(0.74, 0.3, 0.74, px, Y, pz, "#d7cdb3"), bx(0.6, 2.2, 0.6, px, Y + 0.3, pz, "#e9e2d0"), bx(0.86, 0.16, 0.86, px, Y + 2.5, pz, "#c9a24a", "metal"), sp(0.2, px, Y + 2.85, pz, "#ffcf70", "glow", false, 8), cy(0.0, 0.2, 0.3, px, Y + 3.0, pz, gold, "metal", 8));
    },
    arch: function (P, th, px, pz) {
      P.push(bx(0.8, 0.3, 0.8, px, Y, pz, "#e6e0d0"), bx(0.6, 2.3, 0.6, px, Y + 0.3, pz, "#f7f4ec"), bx(0.66, 0.14, 0.66, px, Y + 1.0, pz, th.blue), bx(0.7, 0.2, 0.7, px, Y + 2.6, pz, th.blue),
        cy(0, 0.55, 0.55, px, Y + 2.8, pz, th.blue, "gloss", 4, [0, 45, 0]), sp(0.09, px, Y + 3.4, pz, gold, "metal", false, 8));
    },
    pylon: function (P, th, px, pz) {
      P.push(bx(1.1, 0.5, 1.1, px, Y, pz, th.stoneB), bx(0.95, 0.9, 0.95, px, Y + 0.5, pz, th.stoneA), bx(0.8, 0.9, 0.8, px, Y + 1.4, pz, th.stoneB), bx(0.66, 0.8, 0.66, px, Y + 2.3, pz, th.stoneA),
        bx(0.86, 0.14, 0.86, px, Y + 3.1, pz, gold, "metal"), bx(0.1, 0.5, 0.1, px, Y + 1.0, pz + (pz > 0 ? 0.43 : 0), th.accent), cy(0, 0.3, 0.5, px, Y + 3.24, pz, gold, "metal", 4, [0, 45, 0]));
    },
    stripe: function (P, th, px, pz) {
      P.push(bx(0.8, 0.3, 0.8, px, Y, pz, "#efe9da"));
      for (let k = 0; k < 6; k++) P.push(bx(0.6, 0.38, 0.6, px, Y + 0.3 + k * 0.38, pz, k % 2 ? "#2a2a2e" : "#f2eee2"));
      P.push(bx(0.86, 0.14, 0.86, px, Y + 2.6, pz, gold, "metal"), sp(0.2, px, Y + 2.95, pz, "#ffcf70", "glow", false, 8), cy(0.0, 0.2, 0.3, px, Y + 3.1, pz, gold, "metal", 8));
    }
  };
  function gate(P, th, x, z, alongX) {
    const g = GATES[th.gate] || GATES.lantern;
    [-1, 1].forEach(function (s) { g(P, th, alongX ? x : x + s * 1.75, alongX ? z + s * 1.75 : z); });
  }

  /** One path of 1.6 m with a water channel in the middle, from `from` to `to` metres along the direction (dx, dz), starting at (ox, oz). */
  function arm(P, th, ox, oz, dx, dz, from, to) {
    const len = to - from, mid = (from + to) / 2, ax = dx !== 0;
    const B = function (w, h, d, off, y, c, m) { P.push(ax ? bx(w, h, d, ox + dx * mid, y, oz + off, c, m) : bx(d, h, w, ox + off, y, oz + dz * mid, c, m)); };
    B(len, 0.07, 0.62, 0.49, Y, th.sand); B(len, 0.07, 0.62, -0.49, Y, th.sand);
    B(len, 0.02, 0.36, 0, Y, th.water, "water");
    B(len, 0.1, 0.07, 0.2, Y, th.edge); B(len, 0.1, 0.07, -0.2, Y, th.edge);
    B(len, 0.09, 0.1, 0.86, Y, th.edge); B(len, 0.09, 0.1, -0.86, Y, th.edge);
  }

  /** The little fountain where two paths cross on the terrace. */
  function crossFountain(P, th, x, z) {
    P.push(cy(2.0, 2.0, 0.035, x, TY, z, th.ring, "matte", 8), cy(1.62, 1.62, 0.045, x, TY, z, th.path, "matte", 8),
      cy(1.0, 1.05, 0.34, x, TY, z, th.stone, "matte", 8), cy(0.86, 0.86, 0.04, x, TY + 0.25, z, th.water, "water", 8),
      cy(0.1, 0.15, 0.5, x, TY + 0.2, z, th.stone, "matte", 8), cy(0.42, 0.14, 0.14, x, TY + 0.66, z, th.stone, "matte", 10), cy(0.38, 0.38, 0.02, x, TY + 0.8, z, th.water, "water", 10),
      cy(0.02, 0.045, 0.6, x, TY + 0.2, z, "#d7f1ff", "water", 6), sp(0.09, x, TY + 1.0, z, gold, "metal", false, 10));
  }

  // ---------------------------------------------------------------- the whole garden
  function build(th) {
    const P = [], r = seeded(7);
    const zc = (T.z0 + T.z1) / 2, zl = T.z1 - T.z0;                   // centre and length of the terrace
    const HZ = -8.6;                                                  // the second horizontal path, between the two rows at the back

    // the cross-shaped path on the terrace (one long path along z and two across), its channels, and the fountains where they meet
    P.push(bx(1.6, 0.02, zl, 0, TY, zc, th.path));
    [0, HZ].forEach(function (z) { P.push(bx(2 * TX, 0.02, 1.6, 0, TY, z, th.path)); });
    [-0.78, 0.78].forEach(function (o) { P.push(bx(0.05, 0.026, zl, o, TY, zc, "#c9a24a")); [0, HZ].forEach(function (z) { P.push(bx(2 * TX, 0.026, 0.05, 0, TY, z + o, "#c9a24a")); }); });
    P.push(bx(0.36, 0.03, zl, 0, TY, zc, th.water, "water"));
    [0, HZ].forEach(function (z) { P.push(bx(2 * TX, 0.03, 0.36, 0, TY, z, th.water, "water")); });
    [-0.2, 0.2].forEach(function (o) { P.push(bx(0.06, 0.05, zl, o, TY, zc, th.edge)); [0, HZ].forEach(function (z) { P.push(bx(2 * TX, 0.05, 0.06, 0, TY, z + o, th.edge)); }); });
    crossFountain(P, th, 0, 0);
    crossFountain(P, th, 0, HZ);

    // the paths out into the garden and what stands at their ends
    arm(P, th, 0, 0, 1, 0, TX, 21); arm(P, th, 0, 0, -1, 0, TX, 21); arm(P, th, 0, 0, 0, 1, T.z1, 21);
    arm(P, th, 0, 0, 0, -1, -T.z0, 21 + SHIFT);
    arm(P, th, 0, HZ, 1, 0, TX, 21); arm(P, th, 0, HZ, -1, 0, TX, 21);
    gate(P, th, 19.5, 0, true); gate(P, th, 0, 19.5, false); gate(P, th, -19.5, 0, true); gate(P, th, 0, -19.5 - SHIFT, false);
    gate(P, th, 19.5, HZ, true); gate(P, th, -19.5, HZ, true);
    (KIOSKS[th.kiosk] || KIOSKS.dome)(P, th, -13.5, -13.5 - SHIFT);
    pond(P, th, 13.5, 13.5, 3.3, r);
    pond(P, th, 13.5, -13.5 - SHIFT, 2.7, r);

    // low things along the near edges of the terrace (they must not hide the rooms), taller hedges on the far edges
    const zf = T.z0 - 0.85;                                           // far edge of the terrace plus the hedge
    [[1.5, 8.4], [-8.4, -1.5]].forEach(function (s) {
      const len = s[1] - s[0], c = (s[0] + s[1]) / 2;
      hedge(P, th, c, 9.45, len, true, 0.5);
      hedge(P, th, c, zf, len, true, 1.0);
    });
    [[1.5, 8.4], [-7.1, -1.5], [-16.9, -10.1]].forEach(function (s) {
      const len = s[1] - s[0], c = (s[0] + s[1]) / 2;
      hedge(P, th, 9.45, c, len, false, 0.5);
      hedge(P, th, -9.45, c, len, false, 1.0);
    });
    [[1.0, 9.45], [-1.0, 9.45], [9.45, 1.0], [9.45, -1.0], [9.45, HZ + 1.0], [9.45, HZ - 1.0]].forEach(function (q) { topiary(P, th, q[0], q[1], Y, 1); });
    [[-1.0, zf], [1.0, zf], [-9.45, 1.0], [-9.45, -1.0], [-9.45, HZ + 1.0], [-9.45, HZ - 1.0]].forEach(function (q) { topiary(P, th, q[0], q[1], Y, 1.3); });
    let bi = 0;
    [11.8, 15.2].forEach(function (d) {
      [-6.8, -3.4, 3.4, 6.8].forEach(function (c) { bed(P, th, c, d, 2.6, 1.2, th.blooms[bi++ % th.blooms.length]); });
      [5.8, 2.8, -2.8, -5.8, -11.4, -14.4].forEach(function (c) { bed(P, th, d, c, 1.2, 2.6, th.blooms[bi++ % th.blooms.length]); });
    });

    // lamps and benches
    const post = make("post", { stone: "#cdb783", metal: th.lampMetal, glass: th.lampGlass });
    [[-8.1, zf + 0.75], [8.1, zf + 0.75], [-8.1, 8.1]].forEach(function (q) { P.push.apply(P, place(post, q[0], TY, q[1], 1)); });
    [[12.5, 1.5], [12.5, -1.5], [1.5, 12.5], [-1.5, 12.5], [-12.5, 1.5], [-12.5, -1.5], [1.5, -12.5 - SHIFT], [-1.5, -12.5 - SHIFT],
      [12.5, HZ + 1.5], [12.5, HZ - 1.5], [-12.5, HZ + 1.5], [-12.5, HZ - 1.5]].forEach(function (q) { P.push.apply(P, place(post, q[0], Y, q[1], 1)); });
    const bench = make("bench", { seat: "#a2733c", base: "#d7cdb3" });
    [[17.5, -2.2, 0], [-17.5, -2.2, 0], [-2.2, 17.5, 90], [-2.2, -17.5 - SHIFT, 90], [17.5, HZ - 2.2, 0], [-17.5, HZ - 2.2, 0]].forEach(function (q) { P.push.apply(P, place(bench, q[0], Y, q[1], 0.9, q[2])); });

    // palms at the corners that cannot hide a room
    const palm = make("palm", { leaf: th.palmA, leaf2: th.palmB, trunk: "#7a5a36" });
    [[-10.8, 10.8], [-10.9, 6.5], [-10.9, -4.5], [-10.9, -12.5], [-10.9, -16.5], [-10.8, -19.4], [10.8, -19.4], [-6.5, -19.5], [6.5, -19.5]].forEach(function (q) { P.push.apply(P, place(palm, q[0], Y, q[1], 1.5)); });

    // trees everywhere else
    const rt = seeded(21);
    const taken = [[13.5, 13.5, 6.2], [13.5, -13.5 - SHIFT, 5.0], [-13.5, -13.5 - SHIFT, 5.2], [19.5, 0, 3.4], [-19.5, 0, 3.4], [0, 19.5, 3.4], [0, -19.5 - SHIFT, 3.4], [19.5, HZ, 3.4], [-19.5, HZ, 3.4]];
    for (let gx = -25; gx <= 25; gx += 4.1) for (let gz = -33.6; gz <= 25; gz += 4.1) {
      const x = gx + (rt() - 0.5) * 2.4, z = gz + (rt() - 0.5) * 2.4, k = 0.85 + rt() * 0.5, kind = rt();
      if (Math.abs(x) < 3.6 || Math.abs(z) < 3.6 || Math.abs(z - HZ) < 3.6) continue;     // the paths and their channels
      if (Math.abs(x) < 10.9 && z > T.z0 - 2.3 && z < 10.9) continue;                      // the palace, its hedges and palms
      if (x > 10.2 && x < 16.9 && z > T.z0 - 0.4 && z < 8.2) continue;                     // the flower beds on the right side
      if (z > 10.2 && z < 16.9 && Math.abs(x) < 8.2) continue;                              // and on the near side
      if (taken.some(function (t) { return Math.hypot(x - t[0], z - t[1]) < t[2]; })) continue;
      const q = (x > 0 ? 1 : 0) + (z > 0 ? 2 : 0), h = (kind < 0.55 ? 4.6 : 4.4) * k;
      if (hides(x, z, h)) { bush(P, x, z, k, kind < 0.5 ? th.bushA : th.bushB); continue; }
      th.tree(P, { roundTree: roundTree, fruitTree: fruitTree, blossomTree: blossomTree, oliveTree: oliveTree, cypress: cypress, palm: palm, place: place, Y: Y }, x, z, k, kind, q, rt);
    }

    // the garden wall: low on the near sides, high on the far ones
    const wz0 = T.z0 - 17.8, wz1 = 26.4, wl = wz1 - wz0 + 0.6, wc = (wz0 + wz1) / 2;
    P.push(bx(53, 1.0, 0.6, 0, Y, wz1, th.wall), bx(53.6, 0.12, 0.8, 0, Y + 1.0, wz1, th.wallTop, "metal"),
      bx(0.6, 1.0, wl, 26.4, Y, wc, th.wall), bx(0.8, 0.12, wl + 0.6, 26.4, Y + 1.0, wc, th.wallTop, "metal"),
      bx(53, 2.4, 0.6, 0, Y, wz0, th.wall), bx(53.6, 0.14, 0.9, 0, Y + 2.4, wz0, th.wallTop, "metal"),
      bx(0.6, 2.4, wl, -26.4, Y, wc, th.wall), bx(0.9, 0.14, wl + 0.6, -26.4, Y + 2.4, wc, th.wallTop, "metal"));
    return { parts: P, lights: [] };
  }

  return { build: build, hides: hides };
})();
