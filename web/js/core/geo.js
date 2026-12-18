/*
 * CORE: shared geometry. Kotlin: object Geo, gearPoints() returns a FloatArray for PolygonRegion/ShapeRenderer.
 */
var AL = window.AL = window.AL || {};

AL.Geo = {
  /** Gear outline (teeth and roots), centred on 0,0. Same pitch for every size so gears look like a family. */
  gearPoints(r) {
    const n = Math.max(6, Math.round(r / 2.6)), s = 2 * Math.PI / n, rb = r - 3.5, rt = r + 4, pts = [];
    for (let i = 0; i < n; i++) {
      const a = i * s;
      [[rb, -0.30], [rt, -0.17], [rt, 0.17], [rb, 0.30]].forEach(function (p) {
        pts.push({ x: p[0] * Math.cos(a + p[1] * s), y: p[0] * Math.sin(a + p[1] * s) });
      });
    }
    return pts;
  },
  dist(a, b) { return Math.hypot(a.x - b.x, a.y - b.y); },
  clamp(v, lo, hi) { return Math.max(lo, Math.min(hi, v)); }
};
