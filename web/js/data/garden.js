/*
 * DATA (portable): the garden around the palace. Four rooms of 7 x 7 m stand on a terrace (+-8.6 m) with a cross-shaped path between them;
 * outside the terrace there are four paths with water channels, gates, a pavilion, hedges, flower beds, a pond, trees and lamps.
 * Like the furniture it is plain parts (box / cylinder / sphere) in world metres, y up; the lawn is at y = WORLD.lawn.y.
 * The default camera looks from +x +z, 45 degrees down. Tall things are therefore kept away from the near sides of the rooms (hides()).
 * Web: js/view/palace3d.js. Kotlin/libGDX: the same parts become meshes (core/Palace3D.kt).
 */
var AL = window.AL = window.AL || {};
AL.Data = AL.Data || {};

AL.Data.WORLD = {
  lawn: { y: -0.7, r: 90, a: "#6fa84a", b: "#639a41", stripe: 2.4 },
  terrace: { half: 8.6, y: -0.5, h: 0.2, a: "#efe2c0", b: "#e0cfa2", c: "#cdb27a" },
  sky: { top: "#86bde6", horizon: "#e3f0f3" },
  light: { sky: "#eaf3ff", ground: "#7d7650", sun: "#fff0d2" }
};

AL.Garden = (function () {
  const H = AL.Furn.h, bx = H.bx, cy = H.cy, sp = H.sp, seeded = H.seeded;
  const W = AL.Data.WORLD, Y = W.lawn.y, TY = W.terrace.y, TH = W.terrace.half;
  const R2D = 180 / Math.PI, gold = "#d6a83c", sand = "#e6d8b4", edge = "#c4b084", stone = "#e9e2d0", water = "#59c3e8";
  const ROOMS = [[0.8, 7.8, 0.8, 7.8], [-7.8, -0.8, 0.8, 7.8], [0.8, 7.8, -7.8, -0.8], [-7.8, -0.8, -7.8, -0.8]];
  const TAN = 1.15, VX = -0.659, VZ = -0.752;     // the default view: from +x +z, about 49 degrees down

  /** Would something h metres above the lawn at (x, z) hide part of a room, seen from the default camera? */
  function hides(x, z, h) {
    const len = Math.max(0, h - 0.7) / TAN;
    for (let s = 0; s <= len + 0.01; s += 0.35) {
      const px = x + VX * s, pz = z + VZ * s;
      for (let i = 0; i < 4; i++) { const r = ROOMS[i]; if (px > r[0] - 0.6 && px < r[1] + 0.6 && pz > r[2] - 0.6 && pz < r[3] + 0.6) return true; }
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

  function roundTree(P, x, z, k, a, b) {
    P.push(cy(0.13 * k, 0.2 * k, 1.7 * k, x, Y, z, "#6b4a2a", "matte", 8),
      sp(1.45 * k, x, Y + 2.55 * k, z, a, "matte", false, 10), sp(1.05 * k, x + 0.75 * k, Y + 2.2 * k, z + 0.35 * k, b, "matte", false, 10),
      sp(1.0 * k, x - 0.7 * k, Y + 2.25 * k, z - 0.45 * k, b, "matte", false, 10), sp(0.85 * k, x + 0.1 * k, Y + 3.45 * k, z - 0.1 * k, a, "matte", false, 10));
  }
  function orangeTree(P, x, z, k, r) {
    roundTree(P, x, z, k * 0.72, "#4b9a3e", "#3d8a36");
    for (let i = 0; i < 7; i++) { const a = r() * 6.28, d = 0.7 + r() * 0.5; P.push(sp(0.12 * k, x + Math.cos(a) * d * k, Y + (1.9 + r() * 1.0) * k, z + Math.sin(a) * d * k, "#f08a1c", "matte", false, 6)); }
  }
  function blossomTree(P, x, z, k) { roundTree(P, x, z, k * 0.85, "#f2b3c8", "#e89ab6"); }
  function cypress(P, x, z, k) {
    P.push(cy(0.1 * k, 0.14 * k, 0.8 * k, x, Y, z, "#5a3f24", "matte", 6), cy(0, 0.85 * k, 3.4 * k, x, Y + 0.6 * k, z, "#2c6636", "matte", 8), cy(0, 0.62 * k, 2.5 * k, x, Y + 2.2 * k, z, "#357a40", "matte", 8));
  }
  function bush(P, x, z, k, c) { P.push(sp(0.7 * k, x, Y + 0.45 * k, z, c || "#3f8a3a", "matte", false, 8), sp(0.5 * k, x + 0.55 * k, Y + 0.32 * k, z + 0.2 * k, "#4c9a44", "matte", false, 8)); }
  function hedge(P, cx, cz, len, alongX, h) {
    const w = 0.55;
    P.push(bx(alongX ? len : w, h, alongX ? w : len, cx, Y, cz, "#3d7d3a"), bx(alongX ? len - 0.12 : w - 0.12, 0.1, alongX ? w - 0.12 : len - 0.12, cx, Y + h, cz, "#4f9a46"));
  }
  function topiary(P, x, z, y0, k) {
    P.push(cy(0.2 * k, 0.26 * k, 0.4 * k, x, y0, z, "#c9a24a", "metal", 8), cy(0.05 * k, 0.07 * k, 0.4 * k, x, y0 + 0.4 * k, z, "#5a3f24", "matte", 6), sp(0.42 * k, x, y0 + 0.95 * k, z, "#3f8a3a", "matte", false, 9));
  }
  function bed(P, cx, cz, w, d, blooms) {
    P.push(bx(w, 0.24, d, cx, Y, cz, "#d9cdb0"), bx(w - 0.18, 0.05, d - 0.18, cx, Y + 0.24, cz, "#4a3220"));
    const nx = Math.round(w / 0.5), nz = Math.max(1, Math.round(d / 0.5));
    for (let i = 0; i < nx; i++) for (let j = 0; j < nz; j++) {
      const x = cx - w / 2 + (i + 0.5) * w / nx, z = cz - d / 2 + (j + 0.5) * d / nz;
      P.push(sp(0.13, x, Y + 0.36, z, "#3f8a3a", "matte", false, 6), sp(0.1, x, Y + 0.52, z, blooms[(i + j) % blooms.length], "matte", false, 6));
    }
  }
  function pond(P, x, z, R, r) {
    const n = 22;
    P.push(cy(R, R, 0.2, x, Y, z, "#2a6a7a", "matte", 28), cy(R - 0.05, R - 0.05, 0.03, x, Y + 0.2, z, water, "water", 28));
    for (let i = 0; i < n; i++) {
      const a = i / n * Math.PI * 2, len = 2 * Math.PI * (R + 0.2) / n + 0.05;
      P.push(bx(len, 0.3 + (i % 3) * 0.04, 0.46, x + Math.cos(a) * (R + 0.18), Y, z + Math.sin(a) * (R + 0.18), i % 2 ? "#d7cdb3" : "#cbbf9f", "matte", [0, 90 - a * R2D, 0]));
    }
    for (let i = 0; i < 7; i++) {
      const a = r() * 6.28, d = r() * (R - 0.9), px = x + Math.cos(a) * d, pz = z + Math.sin(a) * d;
      P.push(cy(0.34, 0.34, 0.015, px, Y + 0.21, pz, "#3f9a45", "matte", 10));
      if (i % 2) P.push(sp(0.1, px + 0.05, Y + 0.28, pz, "#f6a0c0", "matte", false, 6));
    }
    for (let i = 0; i < 5; i++) { const a = 0.6 + i * 1.25, px = x + Math.cos(a) * (R + 0.75), pz = z + Math.sin(a) * (R + 0.75); P.push(bx(0.75, 0.42, 0.55, px, Y, pz, "#9d9a90", "matte", [0, a * 40, 0])); }
    for (let i = 0; i < 9; i++) { const a = 3.4 + i * 0.12, px = x + Math.cos(a) * (R - 0.25), pz = z + Math.sin(a) * (R - 0.25); P.push(cy(0.015, 0.02, 1.0 + (i % 3) * 0.2, px, Y + 0.2, pz, "#7a9a45", "matte", 4), cy(0.04, 0.04, 0.2, px, Y + 1.0 + (i % 3) * 0.2, pz, "#6b4a2a", "matte", 6)); }
  }
  function kiosk(P, x, z) {
    P.push(cy(2.4, 2.5, 0.3, x, Y, z, "#e0d3b4", "matte", 6), cy(2.1, 2.1, 0.04, x, Y + 0.3, z, "#7b1f2e", "matte", 6));
    for (let i = 0; i < 6; i++) { const a = i / 6 * Math.PI * 2; P.push(cy(0.09, 0.11, 2.4, x + Math.sin(a) * 1.9, Y + 0.34, z + Math.cos(a) * 1.9, "#f1e9d2", "matte", 8)); }
    P.push(cy(2.15, 2.15, 0.2, x, Y + 2.74, z, gold, "metal", 6), sp(2.05, x, Y + 2.94, z, "#2f8a8e", "gloss", true, 16), cy(0.04, 0.04, 0.5, x, Y + 4.9, z, gold, "metal", 6), sp(0.1, x, Y + 5.45, z, gold, "metal", false, 8),
      cy(0.5, 0.5, 0.06, x, Y + 0.34, z, "#b9892b", "metal", 12), cy(0.07, 0.1, 0.34, x, Y + 0.34, z, "#b9892b", "metal", 8));
  }
  function gate(P, x, z, alongX) {
    [-1, 1].forEach(function (s) {
      const px = alongX ? x : x + s * 1.75, pz = alongX ? z + s * 1.75 : z;
      P.push(bx(0.74, 0.3, 0.74, px, Y, pz, "#d7cdb3"), bx(0.6, 2.2, 0.6, px, Y + 0.3, pz, "#e9e2d0"), bx(0.86, 0.16, 0.86, px, Y + 2.5, pz, "#c9a24a", "metal"), sp(0.2, px, Y + 2.85, pz, "#ffcf70", "glow", false, 8), cy(0.0, 0.2, 0.3, px, Y + 3.0, pz, gold, "metal", 8));
    });
  }
  /** One path of 1.6 m with a water channel in the middle, from `from` to `to` metres along the direction (dx, dz). */
  function arm(P, dx, dz, from, to) {
    const len = to - from, mid = (from + to) / 2, ax = dx !== 0;
    const B = function (w, h, d, off, y, c, m) { P.push(ax ? bx(w, h, d, dx * mid, y, off, c, m) : bx(d, h, w, off, y, dz * mid, c, m)); };
    B(len, 0.07, 0.62, 0.49, Y, sand); B(len, 0.07, 0.62, -0.49, Y, sand);
    B(len, 0.02, 0.36, 0, Y, water, "water");
    B(len, 0.1, 0.07, 0.2, Y, edge); B(len, 0.1, 0.07, -0.2, Y, edge);
    B(len, 0.09, 0.1, 0.86, Y, edge); B(len, 0.09, 0.1, -0.86, Y, edge);
  }

  function build() {
    const P = [], r = seeded(7);

    // the cross-shaped path on the terrace, with its channels, and the little fountain in the middle
    P.push(bx(1.6, 0.02, 2 * TH, 0, TY, 0, "#f1e7cc"), bx(2 * TH, 0.02, 1.6, 0, TY, 0, "#f1e7cc"));
    [-0.78, 0.78].forEach(function (o) { P.push(bx(0.05, 0.026, 2 * TH, o, TY, 0, "#c9a24a"), bx(2 * TH, 0.026, 0.05, 0, TY, o, "#c9a24a")); });
    P.push(bx(0.36, 0.03, 2 * TH, 0, TY, 0, water, "water"), bx(2 * TH, 0.03, 0.36, 0, TY, 0, water, "water"));
    [-0.2, 0.2].forEach(function (o) { P.push(bx(0.06, 0.05, 2 * TH, o, TY, 0, edge), bx(2 * TH, 0.05, 0.06, 0, TY, o, edge)); });
    P.push(cy(2.0, 2.0, 0.035, 0, TY, 0, "#2a8f95", "matte", 8), cy(1.62, 1.62, 0.045, 0, TY, 0, "#f1e7cc", "matte", 8),
      cy(1.0, 1.05, 0.34, 0, TY, 0, stone, "matte", 8), cy(0.86, 0.86, 0.04, 0, TY + 0.25, 0, water, "water", 8),
      cy(0.1, 0.15, 0.5, 0, TY + 0.2, 0, stone, "matte", 8), cy(0.42, 0.14, 0.14, 0, TY + 0.66, 0, stone, "matte", 10), cy(0.38, 0.38, 0.02, 0, TY + 0.8, 0, water, "water", 10),
      cy(0.02, 0.045, 0.6, 0, TY + 0.2, 0, "#d7f1ff", "water", 6), sp(0.09, 0, TY + 1.0, 0, gold, "metal", false, 10));

    // the four paths out into the garden and what stands at their ends
    arm(P, 1, 0, TH, 21); arm(P, -1, 0, TH, 21); arm(P, 0, 1, TH, 21); arm(P, 0, -1, TH, 21);
    gate(P, 19.5, 0, true); gate(P, 0, 19.5, false); gate(P, -19.5, 0, true); gate(P, 0, -19.5, false);
    kiosk(P, -13.5, -13.5);
    pond(P, 13.5, 13.5, 3.3, r);

    // low things along the near edges of the terrace (they must not hide the rooms), taller hedges on the far edges
    [[1.5, 8.4], [-8.4, -1.5]].forEach(function (s) {
      const len = s[1] - s[0], c = (s[0] + s[1]) / 2;
      hedge(P, c, 9.45, len, true, 0.5); hedge(P, 9.45, c, len, false, 0.5);
      hedge(P, c, -9.45, len, true, 1.0); hedge(P, -9.45, c, len, false, 1.0);
    });
    [[1.0, 9.45], [9.45, 1.0], [-1.0, 9.45], [9.45, -1.0]].forEach(function (q) { topiary(P, q[0], q[1], Y, 1); });
    [[-1.0, -9.45], [-9.45, -1.0], [1.0, -9.45], [-9.45, 1.0]].forEach(function (q) { topiary(P, q[0], q[1], Y, 1.3); });
    const bloom = [["#e0443a", "#f08fa0", "#fff0f0"], ["#f6c64a", "#ff9a3c", "#fff0f0"], ["#7a4bc8", "#b98ae8", "#fff0f0"], ["#f08fa0", "#e0443a", "#f6c64a"]];
    let bi = 0;
    [11.8, 15.2].forEach(function (d) {
      [-6.8, -3.4, 3.4, 6.8].forEach(function (c) {
        bed(P, c, d, 2.6, 1.2, bloom[bi++ % 4]);
        bed(P, d, c, 1.2, 2.6, bloom[bi++ % 4]);
      });
    });

    // lamps and benches
    const post = make("post", { stone: "#cdb783", metal: "#7a5a26", glass: "#ffb347" });
    [[-8.1, -8.1], [8.1, -8.1], [-8.1, 8.1]].forEach(function (q) { P.push.apply(P, place(post, q[0], TY, q[1], 1)); });
    [[12.5, 1.5], [12.5, -1.5], [1.5, 12.5], [-1.5, 12.5], [-12.5, 1.5], [-12.5, -1.5], [1.5, -12.5], [-1.5, -12.5]].forEach(function (q) { P.push.apply(P, place(post, q[0], Y, q[1], 1)); });
    const bench = make("bench", { seat: "#a2733c", base: "#d7cdb3" });
    [[17.5, -2.2, 0], [-17.5, -2.2, 0], [-2.2, 17.5, 90], [-2.2, -17.5, 90]].forEach(function (q) { P.push.apply(P, place(bench, q[0], Y, q[1], 0.9, q[2])); });

    // palms at the corners that cannot hide a room, and trees everywhere else
    const palm = make("palm", { leaf: "#3f8a3a", leaf2: "#58a848", trunk: "#7a5a36" });
    [[-10.8, -10.8], [10.8, -10.8], [-10.8, 10.8], [-6.5, -10.9], [-10.9, -6.5], [6.5, -10.9], [-10.9, 6.5]].forEach(function (q) { P.push.apply(P, place(palm, q[0], Y, q[1], 1.5)); });
    const rt = seeded(21), taken = [[13.5, 13.5, 6.2], [-13.5, -13.5, 5.2], [19.5, 0, 3.4], [-19.5, 0, 3.4], [0, 19.5, 3.4], [0, -19.5, 3.4]];
    for (let gx = -25; gx <= 25; gx += 4.1) for (let gz = -25; gz <= 25; gz += 4.1) {
      const x = gx + (rt() - 0.5) * 2.4, z = gz + (rt() - 0.5) * 2.4, k = 0.85 + rt() * 0.5, kind = rt();
      if (Math.abs(x) < 3.6 || Math.abs(z) < 3.6) continue;                       // the paths and their channels
      if (Math.abs(x) < 10.9 && Math.abs(z) < 10.9) continue;                     // the palace, its hedges and palms
      if (x > 10.2 && x < 16.9 && Math.abs(z) < 8.2) continue;                    // the flower beds on the near sides
      if (z > 10.2 && z < 16.9 && Math.abs(x) < 8.2) continue;
      if (taken.some(function (t) { return Math.hypot(x - t[0], z - t[1]) < t[2]; })) continue;
      const q = (x > 0 ? 1 : 0) + (z > 0 ? 2 : 0), h = (kind < 0.55 ? 4.6 : 4.4) * k;
      if (hides(x, z, h)) { bush(P, x, z, k, kind < 0.5 ? "#3f8a3a" : "#4a9a42"); continue; }
      if (q === 3) { if (kind < 0.7) orangeTree(P, x, z, k, rt); else cypress(P, x, z, k); }
      else if (q === 2) { if (kind < 0.45) blossomTree(P, x, z, k); else if (kind < 0.8) roundTree(P, x, z, k, "#4b9a3e", "#3d8a36"); else cypress(P, x, z, k); }
      else { if (kind < 0.5) roundTree(P, x, z, k, kind < 0.25 ? "#3f8a3a" : "#4f9a42", "#3d7d36"); else cypress(P, x, z, k); }
    }

    // the garden wall: low on the near sides, high on the far ones
    P.push(bx(53, 1.0, 0.6, 0, Y, 26.4, "#e4d6b4"), bx(53.6, 0.12, 0.8, 0, Y + 1.0, 26.4, gold, "metal"),
      bx(0.6, 1.0, 53, 26.4, Y, 0, "#e4d6b4"), bx(0.8, 0.12, 53.6, 26.4, Y + 1.0, 0, gold, "metal"),
      bx(53, 2.4, 0.6, 0, Y, -26.4, "#e4d6b4"), bx(53.6, 0.14, 0.9, 0, Y + 2.4, -26.4, gold, "metal"),
      bx(0.6, 2.4, 53, -26.4, Y, 0, "#e4d6b4"), bx(0.9, 0.14, 53.6, -26.4, Y + 2.4, 0, gold, "metal"));
    return { parts: P, lights: [] };
  }

  return { build: build, hides: hides };
})();
