/*
 * CORE (portable): the match-3 puzzle. All randomness comes from state.rng (an AL.Rng seed kept inside the state),
 * so a level replays identically. The state is plain JSON.
 *
 *   create(cfg)          -> state
 *   swap(state, a, b)    -> { ok, events }   a, b = {r, c}; events are what the view animates, in order:
 *       {t:"bad", a, b}                       swap refused (nothing changed, no move spent)
 *       {t:"swap", a, b}
 *       {t:"wave", chain, clear[], make[], drop[], fall[], spawn[], score}   one cascade step
 *       {t:"shuffle", pos[]}                  no move was left: tiles were rearranged
 *       {t:"end", result:"win"|"lose"}
 *   moves(state), hint(state), goals(state), stars(state)
 *
 * Tile: {id, k, sp}. k >= 0 colour, WILD (-1) colour bomb, DROP (-2) lantern that must reach the bottom.
 * sp: 0 | "h" (clears its row) | "v" (clears its column) | "b" (3x3 blast) | "c" (colour bomb, k = WILD).
 * Kotlin: object Match with the same functions; Tile is a data class; events a sealed class.
 */
var AL = window.AL = window.AL || {};

AL.Match = (function () {
  const WILD = -1, DROP = -2;

  // ---------- helpers ----------
  function clone(s) { return JSON.parse(JSON.stringify(s)); }
  function rngOf(s) { const r = new AL.Rng(0); r.s = s.rng; return r; }
  function ok(s, r, c) { return r >= 0 && c >= 0 && r < s.h && c < s.w && s.m[r][c] === 1; }
  function at(s, r, c) { return ok(s, r, c) ? s.g[r][c] : null; }
  function key(r, c) { return r * 64 + c; }

  /** Checks a level config; returns a list of problems (empty = fine). Each column must be one contiguous run of cells. */
  function validate(cfg) {
    const bad = [];
    if (!(cfg.w >= 4 && cfg.w <= 9 && cfg.h >= 4 && cfg.h <= 9)) bad.push("size");
    if (!(cfg.kinds >= 3 && cfg.kinds <= 6)) bad.push("kinds");
    if (!(cfg.moves > 0)) bad.push("moves");
    if (!cfg.goals || !cfg.goals.length) bad.push("goals");
    const mask = cfg.mask || [];
    if (mask.length && (mask.length !== cfg.h || mask.some(function (r) { return r.length !== cfg.w; }))) bad.push("mask size");
    for (let c = 0; c < cfg.w; c++) {
      let state = 0;
      for (let r = 0; r < cfg.h; r++) {
        const cell = mask.length ? mask[r][c] !== "#" : true;
        if (cell && state === 0) state = 1; else if (!cell && state === 1) state = 2; else if (cell && state === 2) { bad.push("column " + c + " is split"); break; }
      }
    }
    (cfg.goals || []).forEach(function (g) {
      if (g.t === "color" && !(g.k >= 0 && g.k < cfg.kinds)) bad.push("goal colour");
      if (g.t === "drop" && !(g.n > 0)) bad.push("goal drop");
    });
    return bad;
  }

  // ---------- creation ----------
  function create(cfg) {
    const s = { cfg: clone(cfg), w: cfg.w, h: cfg.h, m: [], g: [], jl: [], moves: cfg.moves, score: 0, nextId: 1, rng: cfg.seed | 0, over: null, spawned: 0,
      prog: { col: [], jelly: 0, drop: 0 } };
    for (let k = 0; k < cfg.kinds; k++) s.prog.col.push(0);
    for (let r = 0; r < cfg.h; r++) {
      s.m.push([]); s.g.push([]); s.jl.push([]);
      for (let c = 0; c < cfg.w; c++) {
        s.m[r].push(cfg.mask && cfg.mask.length && cfg.mask[r][c] === "#" ? 0 : 1);
        s.g[r].push(null);
        const j = cfg.jelly && cfg.jelly[r] ? cfg.jelly[r][c] : ".";
        const n = s.m[r][c] && j >= "1" && j <= "3" ? +j : 0;
        s.jl[r].push(n); s.prog.jelly += n;
      }
    }
    const rng = rngOf(s);
    for (let tries = 0; tries < 80; tries++) {
      fill(s, rng);
      if (moves(s).length) break;
    }
    // lantern levels start with their lanterns already hanging in the top row, in different columns
    const want = cfg.goals.reduce(function (a, g) { return g.t === "drop" ? a + g.n : a; }, 0);
    if (want) {
      const cols = [];
      for (let c = 0; c < s.w; c++) for (let r = 0; r < s.h; r++) if (s.m[r][c]) { cols.push([r, c]); break; }
      rng.shuffle(cols);
      cols.slice(0, want).forEach(function (p) { s.g[p[0]][p[1]] = { id: s.nextId++, k: DROP, sp: 0 }; s.spawned++; });
    }
    s.rng = rng.s;
    return s;
  }

  /** Random fill with no ready-made run of three. */
  function fill(s, rng) {
    for (let r = 0; r < s.h; r++) for (let c = 0; c < s.w; c++) {
      if (!s.m[r][c]) { s.g[r][c] = null; continue; }
      const ban = {};
      const a = at(s, r, c - 1), b = at(s, r, c - 2), u = at(s, r - 1, c), v = at(s, r - 2, c);
      if (a && b && a.k === b.k) ban[a.k] = 1;
      if (u && v && u.k === v.k) ban[u.k] = 1;
      let k, n = 0;
      do { k = rng.int(s.cfg.kinds); n++; } while (ban[k] && n < 30);
      s.g[r][c] = { id: s.nextId++, k: k, sp: 0 };
    }
  }

  // ---------- matching ----------
  /** Runs of 3+ equal colours, merged into groups that share a tile. */
  function groups(s) {
    const runs = [];
    for (let r = 0; r < s.h; r++) {
      let c = 0;
      while (c < s.w) {
        const t = at(s, r, c);
        if (!t || t.k < 0) { c++; continue; }
        let e = c + 1;
        while (e < s.w && at(s, r, e) && at(s, r, e).k === t.k) e++;
        if (e - c >= 3) { const cells = []; for (let x = c; x < e; x++) cells.push([r, x]); runs.push({ d: "h", k: t.k, cells: cells }); }
        c = e;
      }
    }
    for (let c = 0; c < s.w; c++) {
      let r = 0;
      while (r < s.h) {
        const t = at(s, r, c);
        if (!t || t.k < 0) { r++; continue; }
        let e = r + 1;
        while (e < s.h && at(s, e, c) && at(s, e, c).k === t.k) e++;
        if (e - r >= 3) { const cells = []; for (let y = r; y < e; y++) cells.push([y, c]); runs.push({ d: "v", k: t.k, cells: cells }); }
        r = e;
      }
    }
    const par = runs.map(function (_, i) { return i; });
    const find = function (i) { while (par[i] !== i) { par[i] = par[par[i]]; i = par[i]; } return i; };
    const owner = {};
    runs.forEach(function (run, i) {
      run.cells.forEach(function (p) {
        const q = key(p[0], p[1]);
        if (owner[q] == null) owner[q] = i; else par[find(i)] = find(owner[q]);
      });
    });
    const out = {};
    runs.forEach(function (run, i) { const f = find(i); (out[f] = out[f] || []).push(run); });
    return Object.keys(out).map(function (f) {
      const rs = out[f], seen = {}, cells = [];
      rs.forEach(function (run) { run.cells.forEach(function (p) { const q = key(p[0], p[1]); if (!seen[q]) { seen[q] = 1; cells.push(p); } }); });
      return { k: rs[0].k, runs: rs, cells: cells };
    });
  }

  /** What a group turns into (4 in a row: striped, 5: colour bomb, L/T/+: 3x3 bomb) and where it appears. */
  function makeOf(g, pref) {
    let longest = g.runs[0];
    g.runs.forEach(function (r) { if (r.cells.length > longest.cells.length) longest = r; });
    const hasH = g.runs.some(function (r) { return r.d === "h"; }), hasV = g.runs.some(function (r) { return r.d === "v"; });
    let sp = 0, k = g.k;
    if (longest.cells.length >= 5) { sp = "c"; k = WILD; }
    else if (hasH && hasV) sp = "b";
    else if (longest.cells.length === 4) sp = longest.d === "h" ? "v" : "h";
    if (!sp) return null;
    let where = null;
    (pref || []).forEach(function (p) { if (!where && g.cells.some(function (q) { return q[0] === p.r && q[1] === p.c; })) where = [p.r, p.c]; });
    if (!where && sp === "b") {
      g.cells.forEach(function (p) {
        if (where) return;
        const inH = g.runs.some(function (r) { return r.d === "h" && r.cells.some(function (q) { return q[0] === p[0] && q[1] === p[1]; }); });
        const inV = g.runs.some(function (r) { return r.d === "v" && r.cells.some(function (q) { return q[0] === p[0] && q[1] === p[1]; }); });
        if (inH && inV) where = p;
      });
    }
    if (!where) where = longest.cells[Math.floor((longest.cells.length - 1) / 2)];
    return { r: where[0], c: where[1], k: k, sp: sp };
  }

  // ---------- clearing ----------
  function mostCommon(s) {
    const n = [];
    for (let k = 0; k < s.cfg.kinds; k++) n.push(0);
    for (let r = 0; r < s.h; r++) for (let c = 0; c < s.w; c++) { const t = at(s, r, c); if (t && t.k >= 0) n[t.k]++; }
    let best = 0;
    n.forEach(function (v, k) { if (v > n[best]) best = k; });
    return best;
  }

  /** Adds the blast of every special tile in the set (and of the specials those blasts hit). skip = tile ids to leave alone. */
  function expand(s, set, skip) {
    const queue = [], used = {};
    Object.keys(set).forEach(function (q) { queue.push(set[q]); });
    const add = function (r, c) {
      if (!ok(s, r, c)) return;
      const q = key(r, c);
      if (!set[q]) { set[q] = [r, c]; if (at(s, r, c) && at(s, r, c).sp) queue.push([r, c]); }
    };
    while (queue.length) {
      const p = queue.pop(), t = at(s, p[0], p[1]);
      if (!t || !t.sp || used[t.id] || (skip && skip[t.id])) continue;
      used[t.id] = 1;
      if (t.sp === "h") for (let c = 0; c < s.w; c++) add(p[0], c);
      else if (t.sp === "v") for (let r = 0; r < s.h; r++) add(r, p[1]);
      else if (t.sp === "b") for (let dr = -1; dr <= 1; dr++) for (let dc = -1; dc <= 1; dc++) add(p[0] + dr, p[1] + dc);
      else if (t.sp === "c") {
        const k = mostCommon(s);
        for (let r = 0; r < s.h; r++) for (let c = 0; c < s.w; c++) { const u = at(s, r, c); if (u && u.k === k) add(r, c); }
      }
    }
  }

  function clearCells(s, set, makes, wave, chain) {
    let n = 0;
    Object.keys(set).forEach(function (q) {
      const r = set[q][0], c = set[q][1], t = s.g[r][c];
      if (!t) return;
      if (t.k >= 0) s.prog.col[t.k]++;
      if (s.jl[r][c] > 0) { s.jl[r][c]--; s.prog.jelly--; }
      wave.clear.push({ id: t.id, r: r, c: c, k: t.k, sp: t.sp });
      s.g[r][c] = null; n++;
    });
    makes.forEach(function (m) {
      const t = { id: s.nextId++, k: m.k, sp: m.sp };
      s.g[m.r][m.c] = t;
      wave.make.push({ id: t.id, r: m.r, c: m.c, k: m.k, sp: m.sp });
    });
    const gain = n * 10 * chain + makes.length * 40;
    s.score += gain; wave.score = gain;
  }

  // ---------- gravity ----------
  function lanternWanted(s) {
    const need = s.cfg.goals.reduce(function (a, g) { return g.t === "drop" ? a + g.n : a; }, 0);
    if (!need) return 0;
    let onBoard = 0;
    for (let r = 0; r < s.h; r++) for (let c = 0; c < s.w; c++) { const t = at(s, r, c); if (t && t.k === DROP) onBoard++; }
    return need - s.prog.drop - onBoard;
  }

  /** Longest line of colour k through (r, c) if a tile of that colour stood there (counts only tiles already in place). */
  function lineThrough(s, r, c, k) {
    let best = 1;
    [[0, 1], [1, 0]].forEach(function (d) {
      let n = 1;
      for (let sg = -1; sg <= 1; sg += 2) {
        let rr = r + sg * d[0], cc = c + sg * d[1], t = at(s, rr, cc);
        while (t && t.k === k) { n++; rr += sg * d[0]; cc += sg * d[1]; t = at(s, rr, cc); }
      }
      if (n > best) best = n;
    });
    return best;
  }

  /** Gravity first (every column), then refill from the bottom row up. Most new tiles dodge ready-made runs, a few do not,
   *  so cascades happen now and then instead of every move. */
  function settle(s, rng, wave) {
    const fresh = [];
    for (let c = 0; c < s.w; c++) {
      const rows = [];
      for (let r = 0; r < s.h; r++) if (s.m[r][c]) rows.push(r);
      if (!rows.length) continue;
      let wi = rows.length - 1;
      for (let i = rows.length - 1; i >= 0; i--) {
        const t = s.g[rows[i]][c];
        if (!t) continue;
        if (i !== wi) { wave.fall.push({ id: t.id, r0: rows[i], c0: c, r1: rows[wi], c1: c }); s.g[rows[wi]][c] = t; s.g[rows[i]][c] = null; }
        wi--;
      }
      const n = wi + 1;
      for (let i = wi; i >= 0; i--) fresh.push({ r: rows[i], c: c, i: i, n: n, top: rows[0] });
    }
    fresh.sort(function (a, b) { return b.r - a.r || a.c - b.c; });
    fresh.forEach(function (f) {
      let k = rng.int(s.cfg.kinds);
      const want = lanternWanted(s);
      if (want > 0 && (f.r === f.top || f.i === 0) && (rng.next() < 0.22 || s.spawned % 9 === 8)) k = DROP;
      else if (rng.next() < 0.9) {
        for (let tries = 0; tries < 8 && lineThrough(s, f.r, f.c, k) >= 3; tries++) k = rng.int(s.cfg.kinds);
      }
      s.spawned++;
      const t = { id: s.nextId++, k: k, sp: 0 };
      s.g[f.r][f.c] = t;
      wave.spawn.push({ id: t.id, k: k, r0: f.top - (f.n - f.i), c0: f.c, r1: f.r, c1: f.c });
    });
  }

  function collect(s, wave) {
    let any = false;
    for (let c = 0; c < s.w; c++) {
      let last = -1;
      for (let r = 0; r < s.h; r++) if (s.m[r][c]) last = r;
      const t = last >= 0 ? s.g[last][c] : null;
      if (t && t.k === DROP) { wave.drop.push({ id: t.id, r: last, c: c }); s.g[last][c] = null; s.prog.drop++; any = true; }
    }
    return any;
  }

  // ---------- one move ----------
  function swapTiles(s, a, b) { const t = s.g[a.r][a.c]; s.g[a.r][a.c] = s.g[b.r][b.c]; s.g[b.r][b.c] = t; }
  function adjacent(a, b) { return Math.abs(a.r - b.r) + Math.abs(a.c - b.c) === 1; }

  /** Is swapping a and b a real move? Returns {combo} for special combinations, true for a plain match, else false. */
  function probe(s, a, b) {
    if (!adjacent(a, b) || !ok(s, a.r, a.c) || !ok(s, b.r, b.c)) return false;
    const x = s.g[a.r][a.c], y = s.g[b.r][b.c];
    if (!x || !y) return false;
    if (x.sp === "c" || y.sp === "c") return (x.sp === "c" && y.sp === "c") || x.k >= 0 || y.k >= 0 ? { combo: true } : false;
    if (x.sp && y.sp) return { combo: true };
    swapTiles(s, a, b);
    // a plain match, or a lantern stepping down: swapping it with the tile under it needs no match, so it can never get stuck
    const good = groups(s).length > 0 || sank(s, a, b);
    swapTiles(s, a, b);
    return good;
  }

  /** After the swap: did a lantern just move one cell down? */
  function sank(s, a, b) {
    if (a.c !== b.c) return false;
    const low = a.r > b.r ? a : b, t = s.g[low.r][low.c];
    return !!t && t.k === DROP;
  }

  function moves(s) {
    const out = [];
    for (let r = 0; r < s.h; r++) for (let c = 0; c < s.w; c++) {
      if (!s.m[r][c]) continue;
      [[r, c + 1], [r + 1, c]].forEach(function (q) {
        const a = { r: r, c: c }, b = { r: q[0], c: q[1] };
        if (probe(s, a, b)) out.push([a, b]);
      });
    }
    return out;
  }

  function resolve(s, rng, events, first) {
    let chain = 0, guard = 0;
    while (guard++ < 60) {
      const wave = { t: "wave", chain: 0, clear: [], make: [], drop: [], fall: [], spawn: [], score: 0 };
      const gs = groups(s), set = {}, makes = [];
      let skip = null;
      if (first && first.all) { skip = first.skip; Object.keys(first.all).forEach(function (q) { set[q] = first.all[q]; }); }
      gs.forEach(function (g) {
        g.cells.forEach(function (p) { set[key(p[0], p[1])] = p; });
        const m = makeOf(g, first ? first.pref : null);
        if (m) makes.push(m);
      });
      first = null;
      if (Object.keys(set).length) {
        chain++; wave.chain = chain;
        expand(s, set, skip);
        clearCells(s, set, makes, wave, chain);
        settle(s, rng, wave);
        events.push(wave);
        continue;
      }
      if (collect(s, wave)) { wave.chain = chain; settle(s, rng, wave); events.push(wave); continue; }
      break;
    }
  }

  function goalsMet(s) { return goals(s).every(function (g) { return g.have >= g.need; }); }

  function swap(s, a, b) {
    if (s.over) return { ok: false, events: [] };
    const p = probe(s, a, b);
    if (!p) return { ok: false, events: [{ t: "bad", a: a, b: b }] };
    const rng = rngOf(s), events = [{ t: "swap", a: a, b: b }];
    swapTiles(s, a, b);
    s.moves--;
    let first = { pref: [a, b] };
    if (p.combo) {
      const x = s.g[a.r][a.c], y = s.g[b.r][b.c], all = {}, skip = {};
      const bombs = [x, y].filter(function (t) { return t.sp === "c"; });
      if (bombs.length) {
        const other = x.sp === "c" ? y : x;
        bombs.forEach(function (t) { skip[t.id] = 1; });
        [a, b].forEach(function (q) { if (s.g[q.r][q.c].sp === "c") all[key(q.r, q.c)] = [q.r, q.c]; });
        for (let r = 0; r < s.h; r++) for (let c = 0; c < s.w; c++) {
          const t = at(s, r, c);
          if (t && (bombs.length === 2 || (other.k >= 0 && t.k === other.k))) all[key(r, c)] = [r, c];
        }
      } else { all[key(a.r, a.c)] = [a.r, a.c]; all[key(b.r, b.c)] = [b.r, b.c]; }
      first.all = all; first.skip = skip;
    }
    resolve(s, rng, events, first);
    if (goalsMet(s)) s.over = "win";
    else if (s.moves <= 0) s.over = "lose";
    else if (!moves(s).length) shuffle(s, rng, events);
    if (s.over) events.push({ t: "end", result: s.over });
    s.rng = rng.s;
    return { ok: true, events: events };
  }

  function shuffle(s, rng, events) {
    const cells = [];
    for (let r = 0; r < s.h; r++) for (let c = 0; c < s.w; c++) { const t = at(s, r, c); if (t && t.k >= 0) cells.push([r, c]); }
    for (let n = 0; n < 120; n++) {
      if (n < 60) {
        const tiles = cells.map(function (p) { return s.g[p[0]][p[1]]; });
        rng.shuffle(tiles);
        cells.forEach(function (p, i) { s.g[p[0]][p[1]] = tiles[i]; });
      } else {
        cells.forEach(function (p) { const t = s.g[p[0]][p[1]]; t.k = rng.int(s.cfg.kinds); t.sp = 0; });
      }
      if (!groups(s).length && moves(s).length) break;
    }
    events.push({ t: "shuffle", pos: cells.map(function (p) { const t = s.g[p[0]][p[1]]; return { id: t.id, r: p[0], c: p[1] }; }) });
  }

  // ---------- information for the view ----------
  function goals(s) {
    return s.cfg.goals.map(function (g) {
      if (g.t === "score") return { t: "score", have: Math.min(s.score, g.n), need: g.n };
      if (g.t === "color") return { t: "color", k: g.k, have: Math.min(s.prog.col[g.k], g.n), need: g.n };
      if (g.t === "jelly") { let total = 0; (s.cfg.jelly || []).forEach(function (row) { for (let i = 0; i < row.length; i++) if (row[i] >= "1" && row[i] <= "3") total += +row[i]; }); return { t: "jelly", have: total - s.prog.jelly, need: total }; }
      return { t: "drop", have: Math.min(s.prog.drop, g.n), need: g.n };
    });
  }

  /** The best simple move: the one that clears the most tiles right now (specials get a bonus). Deterministic. */
  function lanternDepth(s) {
    let d = s.prog.drop * s.h;   // a collected lantern counts as having reached the floor
    for (let r = 0; r < s.h; r++) for (let c = 0; c < s.w; c++) { const t = at(s, r, c); if (t && t.k === DROP) d += r; }
    return d;
  }

  /** A good move, judged on a copy that is dealt a DIFFERENT future than the real one: it is advice, not a prophecy. */
  function hint(s) {
    let best = null, bv = -1e9;
    const blind = (s.rng ^ 0x9e3779b9) >>> 0, was = goals(s), depth0 = lanternDepth(s);
    const hasDrop = s.cfg.goals.some(function (g) { return g.t === "drop"; });
    moves(s).forEach(function (m) {
      const c = clone(s);
      c.rng = blind;
      const res = swap(c, m[0], m[1]);
      let v = c.score - s.score + (res.events.some(function (e) { return e.t === "wave" && e.make.length; }) ? 40 : 0);
      goals(c).forEach(function (g, i) { v += (g.have - was[i].have) * (g.t === "score" ? 0.2 : g.t === "drop" ? 100 : g.t === "jelly" ? 25 : 12); });
      if (hasDrop) v += (lanternDepth(c) - depth0) * 45;
      if (v > bv) { bv = v; best = m; }
    });
    return best;
  }

  /** 3 stars with plenty of moves left, 2 with some, 1 for a close win. */
  function stars(s) {
    if (s.over !== "win") return 0;
    const r = s.moves / s.cfg.moves;
    return r >= 0.3 ? 3 : r >= 0.12 ? 2 : 1;
  }

  return { WILD: WILD, DROP: DROP, _groups: groups, create: create, validate: validate, swap: swap, moves: moves, hint: hint, goals: goals, stars: stars, clone: clone };
})();
