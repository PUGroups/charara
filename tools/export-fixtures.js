#!/usr/bin/env node
/*
 * Differential-test fixtures for the Kotlin rules (logic/src/test/resources/fixtures/*.json).
 * The web game's pure modules are run here on scripted playthroughs; the Kotlin tests replay the same inputs and must produce
 * the same results, bit for bit. Long outputs are stored as 32-bit FNV hashes of a canonical text (the text itself is printed by
 * `node tools/fixture-debug.js <suite> <level> <step>` when something differs).
 * Run from the repository root:  node tools/export-fixtures.js
 */
const fs = require("fs"), path = require("path");
const AL = require("./node-load.js")([
  "core/util", "core/lock", "core/gears", "core/game", "core/store", "core/campaign", "core/match", "core/words", "core/quiz",
  "core/hidden", "core/wheel", "core/geo",
  "data/items", "data/board", "data/riddles", "data/match-levels", "data/words-data", "data/quiz-data", "data/hidden-data", "data/levels",
  "data/furn", "data/rooms"
]);
const D = AL.Data;
const OUT = path.join(__dirname, "..", "logic", "src", "test", "resources", "fixtures");

const f64 = new Float64Array(1), u32 = new Uint32Array(f64.buffer);
/** A float as exact text (its IEEE bits), so floats can be compared without worrying about number formatting. */
function bits(x) { f64[0] = x; return u32[1].toString(16) + "." + u32[0].toString(16); }
function fnv(s) { let h = 0x811c9dc5; for (let i = 0; i < s.length; i++) { h ^= s.charCodeAt(i); h = Math.imul(h, 0x01000193); } return (h >>> 0).toString(16).padStart(8, "0"); }
function save(name, value) {
  fs.mkdirSync(OUT, { recursive: true });
  const text = JSON.stringify(value);
  fs.writeFileSync(path.join(OUT, name + ".json"), text);
  console.log(name + ".json", text.length + " bytes");
}

// ---------- canonical text of match results (the Kotlin side builds the same text) ----------
function sp(t) { return t.sp || ""; }
function canonEvents(events) {
  return events.map(function (e) {
    if (e.t === "bad" || e.t === "swap") return e.t + "(" + e.a.r + "," + e.a.c + ";" + e.b.r + "," + e.b.c + ")";
    if (e.t === "wave") {
      return "wave#" + e.chain + " score=" + e.score +
        " clear[" + e.clear.map(function (x) { return x.id + ":" + x.r + "," + x.c + "," + x.k + "," + (x.sp || ""); }).join(";") + "]" +
        " make[" + e.make.map(function (x) { return x.id + ":" + x.r + "," + x.c + "," + x.k + "," + (x.sp || ""); }).join(";") + "]" +
        " drop[" + e.drop.map(function (x) { return x.id + ":" + x.r + "," + x.c; }).join(";") + "]" +
        " fall[" + e.fall.map(function (x) { return x.id + ":" + x.r0 + "," + x.c0 + ">" + x.r1 + "," + x.c1; }).join(";") + "]" +
        " spawn[" + e.spawn.map(function (x) { return x.id + ":" + x.k + ":" + x.r0 + "," + x.c0 + ">" + x.r1 + "," + x.c1; }).join(";") + "]";
    }
    if (e.t === "shuffle") return "shuffle[" + e.pos.map(function (x) { return x.id + ":" + x.r + "," + x.c; }).join(";") + "]";
    if (e.t === "end") return "end:" + e.result;
    throw new Error("unknown event " + e.t);
  }).join("\n");
}
function canonMatch(s) {
  let out = "m=" + s.moves + ";sc=" + s.score + ";ov=" + (s.over || "") + ";rng=" + s.rng + ";id=" + s.nextId + ";sp=" + s.spawned +
    ";col=" + s.prog.col.join(",") + ";je=" + s.prog.jelly + ";dr=" + s.prog.drop + "\n";
  for (let r = 0; r < s.h; r++) {
    const row = [];
    for (let c = 0; c < s.w; c++) {
      if (!s.m[r][c]) { row.push("#"); continue; }
      const t = s.g[r][c];
      row.push((t ? t.k + "." + sp(t) + "." + t.id : "_") + ":" + s.jl[r][c]);
    }
    out += row.join(" ") + "\n";
  }
  return out;
}
const pos = function (m) { return m ? [m[0].r, m[0].c, m[1].r, m[1].c] : null; };

// ---------- RNG and text ----------
function rngFixture() {
  const seeds = [0, 1, 42, -1, 123456789, 2147483647, -2147483648, 0x9e3779b9 | 0, 7 + 5 * 131, 99991];
  return {
    cases: seeds.map(function (seed) {
      const a = new AL.Rng(seed), b = new AL.Rng(seed), c = new AL.Rng(seed);
      const list = [];
      for (let i = 0; i < 24; i++) list.push(a.next());
      const ints = [];
      for (let i = 0; i < 24; i++) ints.push(b.int(1 + (i % 9)));
      return { seed: seed, next: list, ints: ints, shuffle: c.shuffle([0, 1, 2, 3, 4, 5, 6, 7, 8, 9]), after: a.s };
    })
  };
}
function textFixture() {
  const samples = new Set(["", "abc", "أحمد", "إسلام", "آمن", "مُحَمَّد", "ٱلله", "مدرسة", "على", "عَلَى", "هدى", "كتــاب", "ذهب", "الله", "رَبّ", "ىي", "أأإآ"]);
  D.WORDS.forEach(function (l) { l.letters.forEach(function (x) { samples.add(x); }); l.words.forEach(function (w) { samples.add(w.w); }); l.accept.forEach(function (w) { samples.add(w); }); });
  D.QUIZ.forEach(function (l) { l.riddles.forEach(function (r) { samples.add(r.a); samples.add(r.q); samples.add(r.note); }); });
  D.RIDDLES.forEach(function (r) { samples.add(r.a); samples.add(r.q); });
  return { cases: Array.from(samples).map(function (s) { return [s, AL.Text.norm(s)]; }) };
}

// ---------- match-3 playthroughs ----------
const coverage = { make_h: 0, make_v: 0, make_b: 0, make_c: 0, combo_cc: 0, combo_cs: 0, combo_ss: 0, drops: 0, shuffles: 0, win: 0, lose: 0, bad: 0, cascades: 0, steps: 0 };
function chooser(policy, seed) {
  const rng = new AL.Rng(seed);
  return function (s) {
    const ms = AL.Match.moves(s);
    if (!ms.length) return null;
    if (policy === "noisy" && rng.next() < 0.3) {          // a random adjacent pair, often refused
      const r = rng.int(s.h), c = rng.int(s.w), horizontal = rng.next() < 0.5;
      return [{ r: r, c: c }, { r: r + (horizontal ? 0 : 1), c: c + (horizontal ? 1 : 0) }];
    }
    if (policy === "hint" || (policy === "noisy" && rng.next() < 0.4)) { const h = AL.Match.hint(s); if (h) return h; }
    if (policy === "special") {
      const both = ms.filter(function (m) { return s.g[m[0].r][m[0].c].sp && s.g[m[1].r][m[1].c].sp; });
      if (both.length) return both[rng.int(both.length)];
      const sp = ms.filter(function (m) { return s.g[m[0].r][m[0].c].sp || s.g[m[1].r][m[1].c].sp; });
      if (sp.length) return sp[rng.int(sp.length)];
    }
    return ms[rng.int(ms.length)];
  };
}
/** Extra boards that stress what the shipped levels rarely reach: few moves (shuffles), 5-in-a-row bombs, many lanterns, odd shapes. */
function syntheticConfigs() {
  const out = [], goalScore = [{ t: "score", n: 9999999 }];
  for (let i = 0; i < 6; i++) out.push({ name: "tiny" + i, w: 4, h: 4, kinds: 6, moves: 60, seed: 100 + i, goals: goalScore });
  for (let i = 0; i < 5; i++) out.push({ name: "narrow" + i, w: 4, h: 9, kinds: 5, moves: 60, seed: 200 + i, goals: goalScore });
  for (let i = 0; i < 6; i++) out.push({ name: "bombs" + i, w: 9, h: 9, kinds: 3, moves: 80, seed: 300 + i, goals: goalScore });
  for (let i = 0; i < 4; i++) out.push({ name: "lanterns" + i, w: 5, h: 9, kinds: 4, moves: 50, seed: 400 + i, goals: [{ t: "drop", n: 4 }, { t: "score", n: 9999999 }] });
  out.push({ name: "ring", w: 6, h: 6, kinds: 4, moves: 60, seed: 500, mask: ["..##..", "......", "#....#", "#....#", "......", "..##.."], jelly: ["......", ".3333.", ".3223.", ".3223.", ".3333.", "......"], goals: [{ t: "jelly" }] });
  return out;
}
function matchFixture() {
  const levels = [];
  const runs = [];
  D.MATCH.forEach(function (cfg0, li) {
    [[cfg0.seed, "random"], [4242 + li, "noisy"], [91 * li + 5, "special"], [777 + li, "hint"]].forEach(function (pl, pi) { runs.push({ li: li, cfg0: cfg0, seed: pl[0], policy: pl[1], pi: pi, synthetic: false }); });
  });
  syntheticConfigs().forEach(function (cfg0, k) {
    ["random", "special", "noisy"].forEach(function (policy, pi) { runs.push({ li: 1000 + k, cfg0: cfg0, seed: cfg0.seed + pi * 17, policy: policy, pi: pi, synthetic: true }); });
  });
  runs.forEach(function (run) {
    {
      const li = run.li, pi = run.pi, pl = [run.seed, run.policy];
      const cfg = JSON.parse(JSON.stringify(run.cfg0));
      cfg.seed = pl[0];
      const s = AL.Match.create(cfg), pick = chooser(pl[1], 1000 + li * 10 + pi);
      const rec = { level: li, seed: cfg.seed, policy: pl[1], init: fnv(canonMatch(s)), initMoves: AL.Match.moves(s).length, initHint: pos(AL.Match.hint(s)), steps: [] };
      if (run.synthetic) rec.cfg = cfg;
      for (let n = 0; n < (run.synthetic ? 120 : 60) && !s.over; n++) {
        const m = pick(s);
        if (!m) break;
        const had = [s.g[m[0].r] && s.g[m[0].r][m[0].c], s.g[m[1].r] && s.g[m[1].r][m[1].c]];
        const res = AL.Match.swap(s, m[0], m[1]);
        coverage.steps++;
        if (!res.ok) coverage.bad++;
        if (res.ok && had[0] && had[1]) {
          const a = had[0], b = had[1];
          if (a.sp === "c" && b.sp === "c") coverage.combo_cc++;
          else if (a.sp === "c" || b.sp === "c") coverage.combo_cs++;
          else if (a.sp && b.sp) coverage.combo_ss++;
        }
        res.events.forEach(function (e) {
          if (e.t === "wave") { e.make.forEach(function (x) { coverage["make_" + x.sp]++; }); coverage.drops += e.drop.length; if (e.chain > 1) coverage.cascades++; }
          if (e.t === "shuffle") coverage.shuffles++;
          if (e.t === "end") coverage[e.result]++;
        });
        rec.steps.push({ a: [m[0].r, m[0].c], b: [m[1].r, m[1].c], ok: res.ok, ev: fnv(canonEvents(res.events)), st: fnv(canonMatch(s)),
          mv: AL.Match.moves(s).length, hint: s.over ? null : pos(AL.Match.hint(s)) });
      }
      rec.goals = AL.Match.goals(s).map(function (g) { return g.t + ":" + (g.k || 0) + ":" + g.have + "/" + g.need; });
      rec.stars = AL.Match.stars(s);
      rec.over = s.over || "";
      levels.push(rec);
    }
  });
  return { levels: levels, validate: D.MATCH.map(function (c) { return AL.Match.validate(c); }) };
}

// ---------- words, riddles, lost things ----------
function wordsState(st, level) {
  const sh = AL.Words.shown(st, level);
  return "f=" + st.found.map(function (v) { return v ? 1 : 0; }).join("") + ";b=" + st.bonus.join(",") + ";h=" + st.hints + ";w=" + st.wrong +
    ";hin=" + Object.keys(st.hinted).sort().join(",") + ";sh=" + Object.keys(sh).map(Number).sort(function (a, b) { return a - b; }).map(function (k) { return k + ":" + sh[k]; }).join(",") +
    ";st=" + AL.Words.stars(st, level);
}
function wordsFixture() {
  return D.WORDS.map(function (level, li) {
    const rng = new AL.Rng(500 + li), scenarios = [];
    const ring = level.letters;
    const junk = [ring[0] + ring[1], ring[0] + ring[1] + ring[2] + ring[0] + ring[0] + ring[0], ring.slice(0, 3).join("")];
    const plans = [
      level.words.map(function (x) { return { op: "submit", w: x.w }; }),
      [],
      level.words.slice().reverse().map(function (x) { return { op: "submit", w: x.w }; })
    ];
    plans[0] = junk.map(function (w) { return { op: "submit", w: w }; }).concat([{ op: "submit", w: level.accept[0] || "x" }, { op: "submit", w: level.accept[0] || "x" }],
      level.words.map(function (x) { return { op: "submit", w: x.w }; }), [{ op: "submit", w: level.words[0].w }], level.accept.map(function (w) { return { op: "submit", w: w }; }));
    for (let i = 0; i < level.words.length * 3; i++) plans[1].push({ op: "hint" });
    plans[2].splice(1, 0, { op: "hint" }, { op: "submit", w: "اب" });
    plans.push(level.words.map(function (x) { return rng.next() < 0.5 ? { op: "hint" } : { op: "submit", w: x.w }; }).concat(level.words.map(function (x) { return { op: "submit", w: x.w }; })));
    plans.forEach(function (plan) {
      const st = AL.Words.create(level), steps = [];
      plan.forEach(function (op) {
        let out;
        if (op.op === "submit") { const r = AL.Words.submit(st, level, op.w); out = r.r + ":" + r.i + ":" + r.auto.join(","); }
        else { const h = AL.Words.hint(st, level); out = h ? h.r + "," + h.c + "," + h.ch + ":" + h.auto.join(",") : "null"; }
        steps.push(Object.assign({}, op, { out: out, st: fnv(wordsState(st, level)) }));
      });
      scenarios.push({ steps: steps, final: wordsState(st, level), stars: AL.Words.stars(st, level) });
    });
    return { validate: AL.Words.validate(level), scenarios: scenarios };
  });
}
function quizState(st) { return "at=" + st.at + ";s=" + st.solved.map(function (v) { return v ? 1 : 0; }).join("") + ";r=" + st.reveal.join(",") + ";w=" + st.wrong + ";h=" + st.hints + ";p=" + AL.Quiz.potential(st) + ";st=" + AL.Quiz.stars(st); }
function quizFixture() {
  return D.QUIZ.map(function (level, li) {
    const rings = level.riddles.map(function (_, i) { return AL.Quiz.ring(level, i); });
    const scenarios = [];
    [0, 1, 2].forEach(function (variant) {
      const st = AL.Quiz.create(level), steps = [];
      let guard = 0;
      while (!AL.Quiz.done(st) && guard++ < 60) {
        const ops = variant === 0 ? [{ op: "submit", w: "ب" }, { op: "submit", w: "مممم" }, { op: "submit", w: level.riddles[st.at].a }]
          : variant === 1 ? [{ op: "hint" }, { op: "hint" }, { op: "submit", w: level.riddles[st.at].a }, { op: "submit", w: level.riddles[st.at].a }]
          : [{ op: "hint" }, { op: "hint" }, { op: "hint" }, { op: "hint" }, { op: "hint" }, { op: "hint" }, { op: "hint" }, { op: "submit", w: level.riddles[st.at].a }];
        ops.forEach(function (op) {
          let out;
          if (op.op === "submit") { const r = AL.Quiz.submit(st, level, op.w); out = r.r + ":" + r.i; }
          else { const h = AL.Quiz.hint(st, level); out = h ? h.i + "," + h.k + "," + h.ch : "null"; }
          steps.push(Object.assign({}, op, { out: out, st: quizState(st) }));
        });
        out2: { const n = AL.Quiz.next(st); steps.push({ op: "next", out: String(n), st: quizState(st) }); }
      }
      scenarios.push({ steps: steps, stars: AL.Quiz.stars(st) });
    });
    return { rings: rings, validate: AL.Quiz.validate(level), scenarios: scenarios };
  });
}
function hiddenFixture() {
  return D.HIDDEN.map(function (level, li) {
    const placed = AL.Hidden.place(level), rng = new AL.Rng(900 + li), steps = [], st = AL.Hidden.create(level);
    const taps = [];
    placed.forEach(function (t) { taps.push([t.x, t.y]); taps.push([t.x + t.r * 0.9, t.y]); taps.push([t.x, t.y - t.r * 1.2]); });
    for (let i = 0; i < 25; i++) taps.push([rng.next() * level.w, rng.next() * level.h]);
    taps.sort(function () { return 0; });
    const order = taps.map(function (_, i) { return i; });
    rng.shuffle(order);
    order.forEach(function (k, n) {
      const t = taps[k];
      const r = AL.Hidden.tap(st, level, t[0], t[1]);
      let hint = null;
      if (n % 5 === 4) { const now = n * 3000; const h = AL.Hidden.hint(st, level, now); hint = h.r + ":" + (h.i == null ? "" : h.i) + ":" + (h.x == null ? "" : bits(h.x)) + ":" + (h.y == null ? "" : bits(h.y)) + ":" + (h.left == null ? "" : h.left); }
      steps.push({ x: t[0], y: t[1], out: r.r + ":" + r.i, hint: hint, now: n * 3000, st: st.found.map(function (v) { return v ? 1 : 0; }).join("") + ";" + st.misses + ";" + st.hints + ";" + st.lastHint });
    });
    return { placed: placed.map(function (p) { return [p.id, p.name, p.x, p.y, p.rot, p.s, p.r]; }), validate: AL.Hidden.validate(level), steps: steps,
      penalty: AL.Hidden.penalty(st), potential: AL.Hidden.potential(st), stars: AL.Hidden.stars(st) };
  });
}

// ---------- the attic ----------
function evText(e) {
  switch (e.t) {
    case "found": return "found:" + e.id + ":" + e.kind + ":" + (e.letter || "") + ":" + e.left;
    case "hot": return "hot:" + e.id + ":" + e.ok + ":" + e.why;
    case "miss": return "miss:" + bits(e.x) + ":" + bits(e.y);
    case "placed": return "placed:" + e.peg + ":" + e.r + ":" + e.res.solved + ":" + e.res.dstPowered + ":" + e.res.dstDepth + ":" + e.res.jam.join(",") + ":" + e.res.powered.join(",") + ":" + e.res.depth.join(",");
    case "cool": return "cool:" + e.ms;
    case "hint": return "hint:" + e.kind + ":" + (e.peg == null ? "" : e.peg) + ":" + (e.r == null ? "" : e.r) + ":" + (e.i == null ? "" : e.i) + ":" + (e.n == null ? "" : e.n) + ":" + (e.id || "") + ":" + (e.x == null ? "" : bits(e.x)) + ":" + (e.y == null ? "" : bits(e.y));
    case "solved": case "again": case "wrong": case "short": return e.t + ":" + e.i;
    default: return e.t;
  }
}
function atticText(s) {
  return "found=" + s.found.join(",") + ";placed=" + s.placed.join(",") + ";machine=" + s.machine + ";solved=" + s.lock.solved.map(Number).join("") + ";reveal=" + s.lock.reveal.join(",") +
    ";open=" + s.open + ";hintAt=" + s.hintAt + ";hints=" + s.hints + ";misses=" + s.misses + ";t0=" + s.t0 + ";t1=" + s.t1 + ";seed=" + s.seed;
}
function atticFixture() {
  const scenarios = [];
  function run(seed, intents) {
    const st = AL.Game.create(seed, 1000), steps = [];
    intents.forEach(function (it) {
      const ev = AL.Game.dispatch(st, it);
      steps.push({ it: it, ev: ev.map(evText).join("|"), st: atticText(st) });
    });
    const stats = AL.Game.stats(st), obj = AL.Game.objective(st);
    const json = JSON.stringify(st), back = AL.Game.restore(JSON.parse(json));
    return { seed: seed, steps: steps, final: atticText(st), stats: [stats.ms, stats.hints, stats.misses, stats.stars], objective: obj.t + ":" + (obj.left == null ? "" : obj.left), json: json, restored: back ? atticText(back) : null };
  }
  const B = D.BOARD, items = D.ITEMS;
  // A: honest play: find everything, place the solution, answer the riddles
  let a = [], t = 2000;
  items.forEach(function (m) { a.push({ t: "tap", x: m.x, y: m.y, k: 1, now: t += 500 }); });
  a.push({ t: "word", word: "x", now: t += 500 });
  B.solution.forEach(function (r, i) { a.push({ t: "place", peg: i, r: r }); });
  a.push({ t: "word", word: "ابج", now: t += 500 });
  D.RIDDLES.forEach(function (r) { a.push({ t: "word", word: r.a, now: t += 500 }); a.push({ t: "word", word: r.a, now: t += 500 }); });
  scenarios.push(run(11, a));
  // B: misses, hot spots, hints with cooldowns, wrong placements
  const rng = new AL.Rng(77), b = [];
  for (let i = 0; i < 40; i++) b.push({ t: "tap", x: rng.next() * D.SCENE.w, y: rng.next() * D.SCENE.h, k: 0.5 + rng.next(), now: 3000 + i * 400 });
  b.push({ t: "tap", x: D.HOT.machine.x + 3, y: D.HOT.machine.y + 3, k: 1, now: 30000 }, { t: "tap", x: D.HOT.door.x + 3, y: D.HOT.door.y + 3, k: 1, now: 30001 });
  for (let i = 0; i < 12; i++) b.push({ t: "hint", scope: i % 3 === 0 ? "gears" : i % 3 === 1 ? "lock" : "item", i: -1, now: 40000 + i * 9000 });
  items.forEach(function (m, i) { if (i % 2 === 0) b.push({ t: "tap", x: m.x + 5, y: m.y - 5, k: 1, now: 200000 + i }); });
  for (let i = 0; i < B.pegs.length; i++) { b.push({ t: "place", peg: i, r: B.radii[(i * 3) % B.radii.length] }); }
  b.push({ t: "place", peg: 0, r: 0 }, { t: "place", peg: 99, r: 3 });
  for (let i = 0; i < 6; i++) b.push({ t: "hint", scope: "gears", i: -1, now: 400000 + i * 21000 });
  scenarios.push(run(-5, b));
  // C: everything found, solved by hints along the way
  const c = [];
  items.forEach(function (m) { c.push({ t: "tap", x: m.x, y: m.y, k: 2, now: 5000 }); });
  for (let i = 0; i < 30; i++) c.push({ t: "hint", scope: i < 10 ? "gears" : "lock", i: i % 4 === 3 ? 2 : -1, now: 100000 + i * 25000 });
  B.solution.forEach(function (r, i) { c.push({ t: "place", peg: i, r: r }); });
  for (let i = 0; i < 40; i++) c.push({ t: "hint", scope: "lock", i: -1, now: 900000 + i * 21000 });
  D.RIDDLES.forEach(function (r) { c.push({ t: "word", word: r.a, now: 2000000 }); });
  c.push({ t: "hint", scope: "item", i: -1, now: 3000000 });
  scenarios.push(run(123456, c));
  const sample = AL.Game.create(5, 77);
  sample.found = [items[0].id, items[1].id, items[0].id, "ghost"];
  sample.placed = sample.placed.map(function (_, i) { return i === 1 ? B.radii[0] : i === 2 ? 4.5 : 0; });
  sample.machine = 1;
  sample.lock.solved = D.RIDDLES.map(function () { return 1; });
  sample.lock.reveal = D.RIDDLES.map(function (_, i) { return i + 0.7; });
  sample.open = 1;
  sample.hints = 3.9; sample.misses = -2.2; sample.t1 = 5000;
  const damaged = [
    sample, { v: 1 }, { v: 2, found: [], placed: [] }, { v: 1, found: "x", placed: [] }, { v: 1, found: [], placed: [] }, null,
    { v: 1, seed: 9, found: [items[2].id], placed: [], lock: { solved: [true], reveal: [] }, open: true, machine: 0 },
    { v: 1, seed: 2147483648, found: [], placed: [], t0: 12, t1: null, hints: 2, misses: 4 }
  ].map(function (o) { const r = AL.Game.restore(o); return { in: o, out: r ? atticText(r) : null }; });
  return { scenarios: scenarios, damaged: damaged };
}
function gearsFixture() {
  const rng = new AL.Rng(31), cases = [];
  for (let n = 0; n < 60; n++) {
    const placed = B_PEGS().map(function () { return rng.next() < 0.5 ? 0 : D.BOARD.radii[rng.int(D.BOARD.radii.length)]; });
    if (n === 0) D.BOARD.solution.forEach(function (r, i) { placed[i] = r; });
    const r = AL.Gears.evaluate(D.BOARD, placed);
    cases.push({ placed: placed, out: [r.solved, r.dstPowered, r.dstDepth, r.jam.join(","), r.powered.join(","), r.depth.join(",")].join("|") });
  }
  return { cases: cases, gearPoints: [8, 14, 20, 27, 33].map(function (r) { return [r, AL.Geo.gearPoints(r).reduce(function (a, p) { a.push(p.x, p.y); return a; }, [])]; }) };
}
function B_PEGS() { return D.BOARD.pegs; }

// ---------- store, campaign, wheel ----------
function sortKeys(v) {
  if (Array.isArray(v)) return v.map(sortKeys);
  if (v && typeof v === "object") { const o = {}; Object.keys(v).sort().forEach(function (k) { o[k] = sortKeys(v[k]); }); return o; }
  return v;
}
function storeFixture() {
  const ids = D.LEVELS.map(function (l) { return l.id; });
  const inputs = [
    null, "x", {}, { v: 2 }, { v: 1 }, { v: 1, lv: null }, { v: 1, lv: [] },
    { v: 1, lv: { a: { s: 3, n: 4 }, b: { s: 4, n: 1 }, c: { s: -1 }, d: null, e: { s: 2 }, f: { s: 0, n: 0 } }, spent: 2, own: { x: "y", z: 5, w: "" }, room: 2, mute: 1 },
    { v: 1, lv: { a: { s: 1, n: 1 } }, spent: 99, own: {}, room: -4, mute: false },
    { v: 1, lv: {}, spent: -7, own: { s1: "v1" }, room: 1.9, mute: true }
  ];
  const restores = inputs.map(function (inp) { return { in: inp === undefined ? null : inp, out: sortKeys(AL.Store.restore(inp)) }; });
  // a play session: record results, buy things, try to cheat
  const st = AL.Store.create(), rng = new AL.Rng(5), steps = [];
  const slots = [];
  D.ROOMS.forEach(function (room) { room.slots.forEach(function (sl) { slots.push(sl); }); });
  for (let n = 0; n < 120; n++) {
    if (rng.next() < 0.6) {
      const id = ids[rng.int(ids.length)], stars = rng.int(5) - 1, r = AL.Store.record(st, id, stars);
      steps.push({ op: "record", id: id, stars: stars, out: r.gain + ":" + r.first, bal: AL.Store.balance(st), earned: AL.Store.earned(st) });
    } else {
      const sl = slots[rng.int(slots.length)], v = rng.next() < 0.1 ? "nope" : sl.variants[rng.int(sl.variants.length)].id, r = AL.Store.buy(st, sl, v);
      steps.push({ op: "buy", slot: sl.id, variant: v, out: r.ok + ":" + (r.free ? 1 : 0) + ":" + (r.reason || "") + ":" + (r.need || 0), bal: AL.Store.balance(st), earned: AL.Store.earned(st) });
    }
  }
  const camp = [];
  for (let n = 0; n < 12; n++) {
    const s = AL.Store.create();
    ids.forEach(function (id, i) { if (rng.next() < 0.9 - n * 0.06) AL.Store.record(s, id, 1 + rng.int(3)); });
    camp.push({ store: sortKeys(s), out: [D.LEVELS.map(function (_, i) { return AL.Campaign.unlocked(s, i) ? 1 : 0; }).join(""), AL.Campaign.current(s), [0, 1, 2, 3, 4].map(function (r) { return AL.Campaign.roomOpen(s, r) ? 1 : 0; }).join("")].join("|") });
  }
  return { restores: restores, steps: steps, final: sortKeys(st), campaign: camp, indexOf: ids.map(function (id) { return AL.Campaign.indexOf(id); }), total: AL.Campaign.totalStars(),
    chapterStart: [0, 1, 2, 3, 4].map(function (c) { return AL.Campaign.chapterStart(c); }) };
}
function wheelFixture() {
  const letters = ["ا", "ب", "ت", "ث", "ج", "ح"], cases = [];
  const rng = new AL.Rng(8);
  [[6, 99], [8, 3], [5, 99]].forEach(function (cfg) {
    const ls = ["ا", "ب", "ت", "ث", "ج", "ح", "خ", "د"].slice(0, cfg[0]), w = new AL.Wheel(ls), steps = [];
    w.max = cfg[1];
    w.shuffle(new AL.Rng(cfg[0]));
    for (let n = 0; n < 150; n++) {
      const x = rng.next(), id = rng.next() < 0.1 ? null : rng.int(ls.length);
      let out;
      if (x < 0.25) { out = String(w.down(id)); steps.push({ op: "down", id: id, out: out }); }
      else if (x < 0.55) { out = String(w.move(id)); steps.push({ op: "move", id: id, out: out }); }
      else if (x < 0.75) { out = w.up(); steps.push({ op: "up", out: out === "submit" ? "true" : "false" }); }
      else if (x < 0.9) { const ch = ls[rng.int(ls.length)], even = rng.next() < 0.3; out = String(w.key(ch, even ? function (j) { return j % 2 === 0; } : null)); steps.push({ op: "key", ch: ch, even: even, out: out }); }
      else { w.backspace(); steps.push({ op: "backspace", out: "" }); }
      const last = steps[steps.length - 1];
      last.st = w.sel.join(",") + "|" + w.tap + "|" + w.drag + "|" + w.word();
    }
    const cs = w.centers(300), at = [];
    for (let i = 0; i < 20; i++) at.push([rng.next() * 300, rng.next() * 300, w.tileAt(cs, 300, 0, 0)]);
    at.forEach(function (t, i) { t[2] = w.tileAt(cs, 300, t[0], t[1]); });
    cases.push({ letters: ls, max: cfg[1], order: w.order.slice(), steps: steps, centers: cs.map(function (c) { return [c.x, c.y]; }), tileSize: w.tileSize(300), at: at.map(function (t) { return [t[0], t[1], t[2] == null ? -1 : t[2]]; }) });
  });
  return { cases: cases };
}

save("rng", rngFixture());
save("text", textFixture());
save("match", matchFixture());
save("words", wordsFixture());
save("quiz", quizFixture());
save("hidden", hiddenFixture());
save("attic", atticFixture());
save("gears", gearsFixture());
save("store", storeFixture());
save("wheel", wheelFixture());
console.log("coverage", JSON.stringify(coverage));
