/* Match-3 core tests (Node, no dependencies). Run: node tests/match.test.js */
const assert = require("assert");
require("./load.js")(["core/util", "core/match"]);
let n = 0;
function test(name, fn) { fn(); n++; console.log("ok  " + name); }

const BASE = { w: 6, h: 6, kinds: 5, moves: 10, seed: 5, goals: [{ t: "score", n: 999999 }] };
/** a board with no runs: colour = (r + c) % 5, then overrides { "r,c": k | [k, sp] } */
function board(over, cfg) {
  const s = AL.Match.create(Object.assign({}, BASE, cfg || {}));
  let id = 1000;
  for (let r = 0; r < s.h; r++) for (let c = 0; c < s.w; c++) {
    const o = over && over[r + "," + c], k = o == null ? (r + c) % 5 : (Array.isArray(o) ? o[0] : o), sp = Array.isArray(o) ? o[1] : 0;
    s.g[r][c] = { id: id++, k: k, sp: sp };
  }
  return s;
}
const wave = (res, i) => res.events.filter(e => e.t === "wave")[i || 0];

test("config validation", function () {
  assert.deepStrictEqual(AL.Match.validate(BASE), []);
  assert(AL.Match.validate(Object.assign({}, BASE, { mask: ["......", "......", "..#...", "..#...", "......", "......"] })).length);
  assert.deepStrictEqual(AL.Match.validate(Object.assign({}, BASE, { mask: ["#....#", "......", "......", "......", "......", "......"] })), []);
});

test("create: no runs, a move exists, deterministic", function () {
  for (let seed = 1; seed < 40; seed++) {
    const s = AL.Match.create({ w: 8, h: 8, kinds: 5, moves: 20, seed: seed, goals: [{ t: "score", n: 500 }] });
    assert.strictEqual(AL.Match._groups(s).length, 0, "no run at start, seed " + seed);
    assert(AL.Match.moves(s).length > 0);
    assert.strictEqual(JSON.stringify(s), JSON.stringify(AL.Match.create({ w: 8, h: 8, kinds: 5, moves: 20, seed: seed, goals: [{ t: "score", n: 500 }] })));
  }
});

test("a refused swap changes nothing and costs nothing", function () {
  const s = board(), before = JSON.stringify(s);
  const res = AL.Match.swap(s, { r: 0, c: 0 }, { r: 0, c: 1 });
  assert.strictEqual(res.ok, false);
  assert.strictEqual(res.events[0].t, "bad");
  assert.strictEqual(JSON.stringify(s), before);
  assert.strictEqual(AL.Match.swap(s, { r: 0, c: 0 }, { r: 2, c: 2 }).ok, false, "not adjacent");
});

test("4 in a row makes a striped tile, 5 a colour bomb, an L a bomb", function () {
  let s = board({ "2,0": 1, "2,1": 1, "2,2": 3, "2,3": 1, "2,4": 0, "1,2": 1 });
  let res = AL.Match.swap(s, { r: 1, c: 2 }, { r: 2, c: 2 });
  assert(res.ok);
  let w = wave(res);
  assert.strictEqual(w.make.length, 1);
  assert.strictEqual(w.make[0].sp, "v", "horizontal four -> column clearer");
  assert.deepStrictEqual([w.make[0].r, w.make[0].c], [2, 2], "appears where the player moved");

  s = board({ "2,0": 1, "2,1": 1, "2,2": 3, "2,3": 1, "2,4": 1, "1,2": 1 });
  w = wave(AL.Match.swap(s, { r: 1, c: 2 }, { r: 2, c: 2 }));
  assert.strictEqual(w.make[0].sp, "c");
  assert.strictEqual(w.make[0].k, AL.Match.WILD);

  s = board({ "2,0": 1, "2,1": 1, "2,2": 3, "2,3": 1, "3,2": 1, "4,2": 1 });
  w = wave(AL.Match.swap(s, { r: 2, c: 2 }, { r: 2, c: 3 }));
  assert.strictEqual(w.make[0].sp, "b");
});

test("a striped tile in a match clears its whole row", function () {
  const s = board({ "2,2": [1, "h"], "3,2": 1, "4,2": 3, "4,1": 1 });
  const w = wave(AL.Match.swap(s, { r: 4, c: 1 }, { r: 4, c: 2 }));
  const row2 = w.clear.filter(t => t.r === 2).length;
  assert.strictEqual(row2, 6, "all six tiles of row 2");
});

test("a colour bomb swapped with a tile clears every tile of that colour", function () {
  const s = board({ "2,2": [-1, "c"] });
  const target = s.g[2][3].k;
  let count = 0;
  s.g.forEach(row => row.forEach(t => { if (t.k === target) count++; }));
  const res = AL.Match.swap(s, { r: 2, c: 2 }, { r: 2, c: 3 });
  assert(res.ok);
  const w = wave(res);
  assert(w.clear.filter(t => t.k === target).length >= count, "all of colour " + target);
  assert(w.clear.some(t => t.sp === "c"), "the bomb is used up");
});

test("after any move the board is full, has no runs, and ids are unique", function () {
  for (let seed = 1; seed <= 30; seed++) {
    const s = AL.Match.create({ w: 7, h: 8, kinds: 5, moves: 40, seed: seed, goals: [{ t: "score", n: 999999 }] });
    for (let i = 0; i < 40 && !s.over; i++) {
      const m = AL.Match.hint(s), before = s.moves;
      if (!m) break;
      assert(AL.Match.swap(s, m[0], m[1]).ok);
      assert.strictEqual(s.moves, before - 1);
      const ids = {};
      s.g.forEach((row, r) => row.forEach((t, c) => { assert(t, "no hole at " + r + "," + c); assert(!ids[t.id]); ids[t.id] = 1; }));
      assert.strictEqual(AL.Match._groups(s).length, 0, "settled board has no runs");
      assert(AL.Match.moves(s).length > 0 || s.over, "a move always exists (shuffled otherwise)");
    }
  }
});

test("masks: tiles stay inside the shape and the board refills", function () {
  const mask = ["#....#", "......", "......", "......", "......", "#....#"];
  const s = AL.Match.create(Object.assign({}, BASE, { mask: mask, moves: 30 }));
  for (let i = 0; i < 30 && !s.over; i++) {
    const m = AL.Match.hint(s); if (!m) break;
    AL.Match.swap(s, m[0], m[1]);
    for (let r = 0; r < 6; r++) for (let c = 0; c < 6; c++) assert.strictEqual(!!s.g[r][c], mask[r][c] !== "#", "cell " + r + "," + c);
  }
});

test("jelly goal: cells clear and the goal counts them", function () {
  const cfg = { w: 6, h: 6, kinds: 4, moves: 40, seed: 3, jelly: ["......", "......", "11....", "11....", "......", "......"], goals: [{ t: "jelly" }] };
  const s = AL.Match.create(cfg);
  assert.strictEqual(AL.Match.goals(s)[0].need, 4);
  for (let i = 0; i < 40 && !s.over; i++) { const m = AL.Match.hint(s); if (!m) break; AL.Match.swap(s, m[0], m[1]); }
  assert.strictEqual(s.over, "win", "a greedy bot clears a small jelly patch");
  assert(AL.Match.stars(s) >= 1);
});

test("drop goal: lanterns spawn, fall and are collected", function () {
  const cfg = { w: 6, h: 7, kinds: 4, moves: 60, seed: 9, goals: [{ t: "drop", n: 2 }] };
  const s = AL.Match.create(cfg);
  for (let i = 0; i < 60 && !s.over; i++) { const m = AL.Match.hint(s); if (!m) break; AL.Match.swap(s, m[0], m[1]); }
  assert.strictEqual(s.over, "win");
  assert.strictEqual(s.prog.drop, 2);
});

console.log(n + " test groups passed");
