/* Core tests (Node, no dependencies). Run: node tests/core.test.js */
const assert = require("assert"), fs = require("fs"), vm = require("vm"), path = require("path");
globalThis.window = globalThis;
["core/util", "core/geo", "core/gears", "core/wheel", "core/lock", "data/items", "data/board", "data/riddles", "core/game"].forEach(function (f) {
  vm.runInThisContext(fs.readFileSync(path.join(__dirname, "../js/" + f + ".js"), "utf8"), { filename: f });
});
let n = 0;
function test(name, fn) { fn(); n++; console.log("ok  " + name); }

test("rng is deterministic and in range", function () {
  const a = new AL.Rng(7), b = new AL.Rng(7);
  for (let i = 0; i < 50; i++) { const x = a.next(); assert.strictEqual(x, b.next()); assert(x >= 0 && x < 1); }
  const arr = new AL.Rng(3).shuffle([1, 2, 3, 4, 5, 6]);
  assert.deepStrictEqual(arr.slice().sort(), [1, 2, 3, 4, 5, 6]);
});

test("arabic normalisation", function () {
  assert.strictEqual(AL.Text.norm("أَحَد"), "احد");
  assert.strictEqual(AL.Text.norm("آدم"), "ادم");
  assert.strictEqual(AL.Text.norm("موسى"), "موسي");
});

test("items: 8 tags, 3 gears, unique, in bounds, spaced out", function () {
  const I = AL.Data.ITEMS, S = AL.Data.SCENE;
  assert.strictEqual(I.filter(i => i.kind === "tag").length, 8);
  assert.strictEqual(I.filter(i => i.kind === "gear").length, 3);
  assert.strictEqual(new Set(I.map(i => i.id)).size, I.length);
  const letters = I.filter(i => i.kind === "tag").map(i => i.letter);
  assert.strictEqual(new Set(letters).size, 8);
  I.forEach(i => assert(i.x > 50 && i.x < S.w - 50 && i.y > 50 && i.y < S.h - 30, i.id + " inside scene"));
  for (let a = 0; a < I.length; a++) for (let b = a + 1; b < I.length; b++) {
    assert(Math.hypot(I[a].x - I[b].x, I[a].y - I[b].y) >= 80, I[a].id + " too close to " + I[b].id);
  }
  assert.deepStrictEqual(I.filter(i => i.kind === "gear").map(i => i.r), AL.Data.BOARD.radii);
});

test("riddles are spellable from the wheel and use every letter", function () {
  const pool = AL.Data.ITEMS.filter(i => i.kind === "tag").map(i => AL.Text.norm(i.letter)), used = new Set();
  AL.Data.RIDDLES.forEach(function (r) {
    const w = AL.Text.norm(r.a).split("");
    assert.strictEqual(new Set(w).size, w.length, r.a + " repeats a letter");
    w.forEach(ch => { assert(pool.indexOf(ch) >= 0, r.a + " needs " + ch); used.add(ch); });
    assert(r.q.length > 20 && r.note.length > 10);
  });
  assert.strictEqual(used.size, pool.length, "every wheel letter is used by some answer");
  assert.strictEqual(new Set(AL.Data.RIDDLES.map(r => AL.Text.norm(r.a))).size, AL.Data.RIDDLES.length);
});

test("gear board: the answer is the only way to power the target", function () {
  const B = AL.Data.BOARD, found = [];
  (function rec(k, placed) {
    if (k === B.radii.length) { if (AL.Gears.evaluate(B, placed).solved) found.push(placed.join()); return; }
    rec(k + 1, placed);
    for (let p = 0; p < B.pegs.length; p++) if (!placed[p]) { placed[p] = B.radii[k]; rec(k + 1, placed); placed[p] = 0; }
  })(0, new Array(B.pegs.length).fill(0));
  assert.deepStrictEqual(found, [B.solution.concat(new Array(B.pegs.length - B.solution.length).fill(0)).join()]);
});

test("gears: overlapping gears jam, a gap leaves the target unpowered", function () {
  const B = AL.Data.BOARD, p = new Array(B.pegs.length).fill(0);
  p[0] = 38; p[1] = 38; // two big gears on neighbouring pegs overlap
  const r = AL.Gears.evaluate(B, p);
  assert(r.jam[0] || r.jam[1]); assert(!r.solved);
  assert(!AL.Gears.evaluate(B, new Array(B.pegs.length).fill(0)).dstPowered);
});

test("wheel: swipe, tap, backtrack and submit", function () {
  const w = new AL.Wheel(["ص", "ل", "ا", "ة"]);
  assert.strictEqual(w.down(0), true); w.move(1); w.move(2); w.move(1); // back over the second tile removes the third
  assert.strictEqual(w.word(), "صل");
  assert.strictEqual(w.up(), "submit");
  w.clear(); w.down(0); assert.strictEqual(w.up(), "none"); assert(w.tap);   // a single tap switches to tap mode
  w.down(2); w.down(3); assert.strictEqual(w.word(), "صاة");
  w.down(3); assert.strictEqual(w.word(), "صا");                              // tapping the last tile removes it
  w.clear(); assert(w.key("ل")); assert.strictEqual(w.word(), "ل"); assert(!w.key("ز"));
  const c = w.centers(300); assert.strictEqual(c.length, 4);
  assert.strictEqual(w.tileAt(c, 300, c[2].x, c[2].y), 2); assert.strictEqual(w.tileAt(c, 300, 150, 150), null);
});

test("lock: any order, repeats, wrong and short words", function () {
  const L = AL.Lock.create(AL.Data.RIDDLES), R = AL.Data.RIDDLES;
  assert.strictEqual(AL.Lock.submit(L, R, "صب").r, "short");
  assert.strictEqual(AL.Lock.submit(L, R, "ربص").r, "wrong");
  assert.deepStrictEqual(AL.Lock.submit(L, R, "قدر"), { r: "solved", i: 2 });
  assert.strictEqual(AL.Lock.submit(L, R, "قدر").r, "again");
  assert.strictEqual(AL.Lock.reveal(L, R, 0), 1); assert.strictEqual(AL.Lock.reveal(L, R, 0), 2);
  assert.strictEqual(AL.Lock.reveal(L, R, 2), -1);
  assert.strictEqual(AL.Lock.nextOpen(L, 2), 3);
});

test("game: a full playthrough, then save and restore", function () {
  const s = AL.Game.create(5, 1000);
  assert.deepStrictEqual(AL.Game.objective(s), { t: "find", left: 11 });
  assert.strictEqual(AL.Game.dispatch(s, { t: "tap", x: 10, y: 10, k: 1, now: 1 })[0].t, "miss");
  let hot = AL.Game.dispatch(s, { t: "tap", x: 1000, y: 500, k: 1, now: 1 })[0];
  assert.deepStrictEqual([hot.t, hot.id, hot.ok], ["hot", "machine", false]);
  hot = AL.Game.dispatch(s, { t: "tap", x: 1300, y: 500, k: 1, now: 1 })[0];
  assert.deepStrictEqual([hot.id, hot.ok], ["door", false]);
  assert.strictEqual(AL.Game.dispatch(s, { t: "word", word: "قدر", now: 2 })[0].t, "nopower");

  const order = AL.Data.ITEMS.slice();
  order.forEach(function (m, k) {
    const e = AL.Game.dispatch(s, { t: "tap", x: m.x + 20, y: m.y - 15, k: 0.6, now: 10 + k });
    assert.strictEqual(e[0].t, "found"); assert.strictEqual(e[0].id, m.id);
    assert.strictEqual(AL.Game.dispatch(s, { t: "tap", x: m.x, y: m.y, k: 0.6, now: 10 }).some(x => x.t === "found"), false);
  });
  assert.deepStrictEqual(AL.Game.objective(s), { t: "machine" });
  assert.strictEqual(s.misses, 12);  // one stray tap plus eleven taps on spots whose item was already taken
  s.misses = 3;

  const B = AL.Data.BOARD;
  assert.strictEqual(AL.Game.dispatch(s, { t: "place", peg: 5, r: 99 }).length, 0);               // unknown gear
  AL.Game.dispatch(s, { t: "place", peg: 5, r: 28 });                                              // wrong peg
  let e = AL.Game.dispatch(s, { t: "place", peg: 0, r: 28 });                                      // moving it lifts it off peg 5
  assert.strictEqual(s.placed[5], 0); assert.strictEqual(e.some(x => x.t === "machine"), false);
  AL.Game.dispatch(s, { t: "place", peg: 1, r: 20 });
  e = AL.Game.dispatch(s, { t: "place", peg: 2, r: 38 });
  assert(e.some(x => x.t === "machine")); assert(s.machine);
  assert.deepStrictEqual(AL.Game.objective(s), { t: "lock", left: 6 });

  const words = ["صلاة", "بدر", "قدر", "بقرة", "قبلة", "صبر"];
  words.forEach(function (w, k) {
    const ev = AL.Game.dispatch(s, { t: "word", word: w, now: 5000 + k });
    assert.strictEqual(ev[0].t, "solved");
    assert.strictEqual(ev.some(x => x.t === "open"), k === words.length - 1);
  });
  assert(s.open); assert.strictEqual(AL.Game.objective(s).t, "done");
  const st = AL.Game.stats(s); assert.strictEqual(st.stars, 3); assert.strictEqual(st.ms, 5005 - 1000);

  const back = AL.Game.restore(JSON.parse(JSON.stringify(s)));
  assert.deepStrictEqual(back, s);
  assert.strictEqual(AL.Game.restore({ v: 99 }), null);
  assert.strictEqual(AL.Game.restore(null), null);
});

test("hints: scene, gear board, lock and cooldown", function () {
  const s = AL.Game.create(9, 0);
  let e = AL.Game.dispatch(s, { t: "hint", scope: "scene", now: 100 });
  assert.strictEqual(e[0].kind, "item");
  assert.strictEqual(AL.Game.dispatch(s, { t: "hint", scope: "scene", now: 5000 })[0].t, "cool");
  AL.Data.ITEMS.forEach(m => AL.Game.dispatch(s, { t: "tap", x: m.x, y: m.y, k: 1, now: 0 }));
  e = AL.Game.dispatch(s, { t: "hint", scope: "gears", now: 30000 });
  assert.deepStrictEqual([e[0].kind, e[0].peg, e[0].r], ["gear", 0, 28]);
  [28, 20, 38].forEach((r, i) => AL.Game.dispatch(s, { t: "place", peg: i, r: r }));
  e = AL.Game.dispatch(s, { t: "hint", scope: "lock", i: 3, now: 60000 });
  assert.deepStrictEqual([e[0].kind, e[0].i, e[0].n], ["letter", 3, 1]);
  assert.strictEqual(s.hints, 3);
});

console.log("\n" + n + " groups passed");
