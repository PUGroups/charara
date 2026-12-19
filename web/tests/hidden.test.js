/* "Lost things" levels: core + data tests (Node, no dependencies). Run: node tests/hidden.test.js */
const assert = require("assert");
require("./load.js")(["core/util", "core/hidden", "data/hidden-data"]);
let n = 0;
function test(name, fn) { fn(); n++; console.log("ok  " + name); }
const H = AL.Data.HIDDEN;

test("four levels, all sound, seven things each", function () {
  assert.strictEqual(H.length, 4);
  H.forEach(function (lv, i) { assert.deepStrictEqual(AL.Hidden.validate(lv), [], "level " + i); assert.strictEqual(lv.targets.length, 7); });
});

test("things are named once across a level and cover several themes", function () {
  const themes = {};
  H.forEach(function (lv) { themes[lv.theme] = 1; });
  assert.deepStrictEqual(Object.keys(themes).sort(), ["courtyard", "kitchen", "library", "roof"]);
});

test("tap: found, again, miss; the nearest thing wins", function () {
  const lv = H[0], s = AL.Hidden.create(lv), ts = AL.Hidden.place(lv);
  assert.deepStrictEqual(AL.Hidden.tap(s, lv, 1, 1), { r: "miss", i: -1 });
  assert.strictEqual(s.misses, 1);
  const a = AL.Hidden.tap(s, lv, ts[2].x + 5, ts[2].y - 4);
  assert.strictEqual(a.r, "found"); assert.strictEqual(a.i, 2);
  assert.strictEqual(AL.Hidden.tap(s, lv, ts[2].x, ts[2].y).r, "again");
  assert.strictEqual(s.misses, 1, "a repeat tap is not a miss");
  assert.strictEqual(AL.Hidden.left(s), 6);
});

test("hint: first missing thing, with a cooldown", function () {
  const lv = H[1], s = AL.Hidden.create(lv);
  const h1 = AL.Hidden.hint(s, lv, 1000);
  assert.strictEqual(h1.r, "ok"); assert.strictEqual(h1.i, 0);
  const h2 = AL.Hidden.hint(s, lv, 4000);
  assert.strictEqual(h2.r, "cool"); assert.strictEqual(h2.left, 7000);
  assert.strictEqual(s.hints, 1);
  AL.Hidden.tap(s, lv, h1.x, h1.y);
  const h3 = AL.Hidden.hint(s, lv, 12000);
  assert.strictEqual(h3.r, "ok"); assert.strictEqual(h3.i, 1, "moves on to the next thing");
  const all = AL.Hidden.place(lv);
  all.forEach(function (t) { AL.Hidden.tap(s, lv, t.x, t.y); });
  assert.strictEqual(AL.Hidden.hint(s, lv, 99999).r, "none");
});

test("stars from misses and hints", function () {
  const lv = H[2];
  function play(misses, hints) {
    const s = AL.Hidden.create(lv);
    s.misses = misses; s.hints = hints;
    AL.Hidden.place(lv).forEach(function (t) { AL.Hidden.tap(s, lv, t.x, t.y); });
    return AL.Hidden.stars(s);
  }
  assert.strictEqual(play(0, 0), 3);
  assert.strictEqual(play(8, 0), 3);
  assert.strictEqual(play(9, 0), 2);
  assert.strictEqual(play(2, 2), 3);   // 2 + 6 = 8
  assert.strictEqual(play(3, 2), 2);
  assert.strictEqual(play(21, 0), 1);
  assert.strictEqual(AL.Hidden.stars(AL.Hidden.create(lv)), 0);
});

test("every thing can be found by tapping its centre, and no tap point picks two", function () {
  H.forEach(function (lv, li) {
    const s = AL.Hidden.create(lv);
    AL.Hidden.place(lv).forEach(function (t, i) {
      const r = AL.Hidden.tap(s, lv, t.x, t.y);
      assert.strictEqual(r.r, "found", "level " + li + " " + t.id);
      assert.strictEqual(r.i, i);
    });
    assert.strictEqual(AL.Hidden.done(s), true);
  });
});

test("validate catches bad data", function () {
  const bad = JSON.parse(JSON.stringify(H[0]));
  bad.targets[1].x = bad.targets[0].x + 10; bad.targets[1].row = bad.targets[0].row;
  assert(AL.Hidden.validate(bad).length, "overlap");
  const off = JSON.parse(JSON.stringify(H[0])); off.targets[0].x = 5;
  assert(AL.Hidden.validate(off).length, "off the row");
  const unk = JSON.parse(JSON.stringify(H[0])); unk.targets[0].id = "nope";
  assert(AL.Hidden.validate(unk).length, "unknown thing");
});

console.log(n + " test groups passed");
