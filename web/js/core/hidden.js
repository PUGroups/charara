/*
 * CORE (portable to Kotlin): the "lost things" levels. A scene holds a few things to find; a tap either hits one, repeats one, or misses.
 * Plain data in, plain data out; the clock comes in as an argument (hints have a cooldown).
 * Level data: AL.Data.HIDDEN[i] (rows + targets), thing sizes: AL.Data.THINGS.
 * Kotlin mapping: data class Target(id, x, y, rot, s, r); class HiddenState(val found: BooleanArray, var misses: Int, var hints: Int, var lastHint: Long); object Hidden.
 */
var AL = window.AL = window.AL || {};

AL.Hidden = {
  HINT_COOLDOWN: 10000,

  /** Targets with their final positions: y puts the lowest point of the thing on its row. @returns {{id,name,x,y,rot,s,r}[]} */
  place(level) {
    return level.targets.map(function (t) {
      const th = AL.Data.THINGS[t.id], row = level.rows[t.row];
      return { id: t.id, name: th.name, x: t.x, y: row.y - th.base * t.s, rot: t.rot || 0, s: t.s, r: Math.max(38, th.r * t.s + 6) };
    });
  },

  create(level) {
    return { found: level.targets.map(function () { return false; }), misses: 0, hints: 0, lastHint: -1e9 };
  },

  /** A tap at scene point (x, y). The nearest thing within reach wins. @returns {{r:"found"|"again"|"miss", i:number}} */
  tap(state, level, x, y) {
    const ts = AL.Hidden.place(level);
    let best = -1, bd = 1e9;
    ts.forEach(function (t, i) {
      const d = Math.hypot(t.x - x, t.y - y);
      if (d <= t.r && d < bd) { bd = d; best = i; }
    });
    if (best < 0) { state.misses++; return { r: "miss", i: -1 }; }
    if (state.found[best]) return { r: "again", i: best };
    state.found[best] = true;
    return { r: "found", i: best };
  },

  /** Shows where the first thing still missing is. @returns {{r:"ok",i,x,y}|{r:"cool",left:number}|{r:"none"}} left in ms */
  hint(state, level, now) {
    const i = state.found.indexOf(false);
    if (i < 0) return { r: "none" };
    const wait = state.lastHint + AL.Hidden.HINT_COOLDOWN - now;
    if (wait > 0) return { r: "cool", left: wait };
    state.lastHint = now;
    state.hints++;
    const t = AL.Hidden.place(level)[i];
    return { r: "ok", i: i, x: t.x, y: t.y };
  },

  done(state) { return state.found.every(Boolean); },
  left(state) { return state.found.filter(function (v) { return !v; }).length; },
  /** misses count 1, hints 3 */
  penalty(state) { return state.misses + state.hints * 3; },
  /** Stars still within reach: 3 up to 8 penalty points, 2 up to 20, then 1. */
  potential(state) { const p = AL.Hidden.penalty(state); return p <= 8 ? 3 : p <= 20 ? 2 : 1; },
  stars(state) { return AL.Hidden.done(state) ? AL.Hidden.potential(state) : 0; },

  /** Data check for tests. @returns {string[]} */
  validate(level) {
    const errs = [], ts = [], names = {};
    if (level.targets.length < 6) errs.push("fewer than six targets");
    level.rows.forEach(function (r, i) {
      if (i && r.y <= level.rows[i - 1].y) errs.push("rows must go down the scene");
      if (r.y > level.h || r.x0 < 0 || r.x1 > level.w) errs.push("row " + i + " outside the scene");
    });
    level.targets.forEach(function (t, i) {
      const th = AL.Data.THINGS[t.id], row = level.rows[t.row];
      if (!th) { errs.push("target " + i + ": unknown thing " + t.id); return; }
      if (!row) { errs.push("target " + t.id + ": no row " + t.row); return; }
      if (names[th.name]) errs.push("duplicate name " + th.name);
      names[th.name] = 1;
      if (t.x - th.r * t.s < row.x0 || t.x + th.r * t.s > row.x1) errs.push("target " + t.id + " leaves its row");
      if (row.y - th.base * t.s - 50 < 0) errs.push("target " + t.id + " is above the scene");
    });
    if (errs.length) return errs;
    const placed = AL.Hidden.place(level);
    placed.forEach(function (a, i) { placed.forEach(function (b, j) { if (i < j && Math.hypot(a.x - b.x, a.y - b.y) < (a.r + b.r) * 0.75) errs.push(a.id + " and " + b.id + " overlap"); }); });
    return errs;
  }
};
