/* Word wheel core + data tests (Node, no dependencies). Run: node tests/words.test.js */
const assert = require("assert");
require("./load.js")(["core/util", "core/wheel", "core/words", "data/words-data"]);
let n = 0;
function test(name, fn) { fn(); n++; console.log("ok  " + name); }

const LV = AL.Data.WORDS;
/** a tiny hand-made level: two crossing words and one bonus word. Cells (r,c): across سحر at row 0, down حفر from its last... */
const MINI = {
  name: "t", letters: ["س", "ف", "ح", "ر"], w: 3, h: 3,
  words: [{ w: "فرس", r: 0, c: 0, d: "v" }, { w: "فرح", r: 0, c: 0, d: "h" }, { w: "حفر", r: 0, c: 2, d: "v" }, { w: "سحر", r: 2, c: 0, d: "h" }],
  accept: ["حرف", "سفر"]
};

test("every shipped level is sound", function () {
  assert.strictEqual(LV.length, 8, "eight word levels");
  LV.forEach(function (lv, i) {
    assert.deepStrictEqual(AL.Words.validate(lv), [], "level " + i + " " + lv.name);
    assert(lv.accept.length >= 2, "level " + i + " has at least two bonus words so three stars are reachable");
  });
});

test("difficulty rises: ring and word counts never fall", function () {
  for (let i = 1; i < LV.length; i++) {
    assert(LV[i].letters.length >= LV[i - 1].letters.length, "ring " + i);
    assert(LV[i].words.length >= LV[i - 1].words.length, "words " + i);
  }
  assert.strictEqual(LV[0].letters.length, 4);
  assert.strictEqual(LV[7].letters.length, 7);
});

test("no word is repeated across levels more than twice, and every ring fits the wheel", function () {
  const uses = {};
  LV.forEach(function (lv) { lv.words.forEach(function (x) { uses[x.w] = (uses[x.w] || 0) + 1; }); });
  Object.keys(uses).forEach(function (w) { assert(uses[w] <= 2, w + " appears " + uses[w] + " times"); });
  LV.forEach(function (lv) {
    const wh = new AL.Wheel(lv.letters), cs = wh.centers(300);
    assert.strictEqual(cs.length, lv.letters.length);
    cs.forEach(function (a, i) { cs.forEach(function (b, j) { if (i < j) assert(Math.hypot(a.x - b.x, a.y - b.y) > wh.tileSize(300) * 1.05, "tiles do not overlap"); }); });
  });
});

test("validate catches bad data", function () {
  const bad = JSON.parse(JSON.stringify(MINI));
  assert.deepStrictEqual(AL.Words.validate(bad), []);
  bad.words[3].w = "سحب";
  assert(AL.Words.validate(bad).length, "a letter that is not on the ring");
  const clash = JSON.parse(JSON.stringify(MINI)); clash.words[3].w = "حسر";
  assert(AL.Words.validate(clash).length, "clash with the crossing letters");
  const out = JSON.parse(JSON.stringify(MINI)); out.words[1].c = 2;
  assert(AL.Words.validate(out).length, "outside the grid");
  const touch = JSON.parse(JSON.stringify(MINI)); touch.words.push({ w: "سرح", r: 1, c: 0, d: "h" });
  assert(AL.Words.validate(touch).length, "a word touching others forms unplanned runs");
  const dup = JSON.parse(JSON.stringify(MINI)); dup.accept.push("فرس");
  assert(AL.Words.validate(dup).length, "a bonus word equal to a crossword word");
});

test("submit: word, again, bonus, no, short", function () {
  const s = AL.Words.create(MINI);
  assert.deepStrictEqual(AL.Words.submit(s, MINI, "فر").r, "short");
  assert.strictEqual(AL.Words.submit(s, MINI, "سفر").r, "bonus");
  assert.strictEqual(AL.Words.submit(s, MINI, "سفر").r, "again");
  assert.strictEqual(AL.Words.submit(s, MINI, "رفس").r, "no");
  assert.strictEqual(s.wrong, 1);
  const a = AL.Words.submit(s, MINI, "فرس");
  assert.strictEqual(a.r, "word"); assert.strictEqual(a.i, 0);
  assert.strictEqual(AL.Words.submit(s, MINI, "فرس").r, "again");
  assert.strictEqual(AL.Words.left(s), 3);
});

test("a word whose cells are all shown completes by itself", function () {
  const s = AL.Words.create(MINI);
  AL.Words.submit(s, MINI, "فرس");   // down at c=0: ف ر س (r 0..2)
  AL.Words.submit(s, MINI, "حفر");   // down at c=2: ح ف ر
  // across row 0 is ف ر ح: its cells (0,0)=ف from the first word and (0,2)=ح from the second, (0,1) is still hidden
  assert.strictEqual(s.found[1], false);
  const r = AL.Words.submit(s, MINI, "سحر");   // across row 2: س ح ر -> (2,1) = ح is new; (0,1) still hidden
  assert.strictEqual(r.r, "word");
  assert.strictEqual(AL.Words.done(s), false);
  const h = AL.Words.hint(s, MINI);
  assert(h && h.r === 0 && h.c === 1 && h.ch === "ر", "the only hidden cell");
  assert.deepStrictEqual(h.auto, [1], "the hint completes the last word");
  assert.strictEqual(AL.Words.done(s), true);
});

test("hint prefers a cell crossed by two unfound words and never repeats", function () {
  const s = AL.Words.create(MINI);
  const h1 = AL.Words.hint(s, MINI);
  const cover = {};
  MINI.words.forEach(function (x, i) { AL.Words.cells(MINI, i).forEach(function (p) { const k = AL.Words.key(p.r, p.c); cover[k] = (cover[k] || 0) + 1; }); });
  assert.strictEqual(cover[AL.Words.key(h1.r, h1.c)], 2, "a crossing cell first");
  const seen = {};
  seen[AL.Words.key(h1.r, h1.c)] = 1;
  for (let i = 0; i < 20; i++) {
    const h = AL.Words.hint(s, MINI);
    if (!h) break;
    assert(!seen[AL.Words.key(h.r, h.c)], "a hint never reveals the same cell twice");
    seen[AL.Words.key(h.r, h.c)] = 1;
  }
  assert.strictEqual(AL.Words.hint(s, MINI), null, "nothing left to reveal");
  assert.strictEqual(AL.Words.done(s), true, "hints alone can finish the level");
  assert.strictEqual(AL.Words.stars(s, MINI), 1, "but not with a star bonus");
});

test("stars: 1 finished, 2 with at most one hint, 3 with two bonus words", function () {
  function play(hints, bonus) {
    const s = AL.Words.create(MINI);
    for (let i = 0; i < hints; i++) AL.Words.hint(s, MINI);
    bonus.forEach(function (b) { AL.Words.submit(s, MINI, b); });
    MINI.words.forEach(function (x) { AL.Words.submit(s, MINI, x.w); });
    return AL.Words.stars(s, MINI);
  }
  assert.strictEqual(play(0, []), 2);
  assert.strictEqual(play(0, ["سفر"]), 2);
  assert.strictEqual(play(0, ["سفر", "حرف"]), 3);
  assert.strictEqual(play(1, ["سفر", "حرف"]), 3);
  assert.strictEqual(play(2, ["سفر", "حرف"]), 1);
  const s = AL.Words.create(MINI);
  assert.strictEqual(AL.Words.stars(s, MINI), 0, "nothing before the end");
});

test("hamza and alef forms are accepted as the same letters", function () {
  const lv = LV.find(function (l) { return l.words.some(function (x) { return x.w.indexOf("\u0627") >= 0; }); });
  const x = lv.words.find(function (y) { return y.w.indexOf("\u0627") >= 0; });
  const s = AL.Words.create(lv);
  assert.strictEqual(AL.Words.submit(s, lv, x.w.replace(/\u0627/g, "\u0623")).r, "word");
  const s2 = AL.Words.create(lv);
  assert.strictEqual(AL.Words.submit(s2, lv, x.w.replace(/\u0627/g, "\u0622")).r, "word");
});

test("every level can be finished from its own word list, with and without bonus words", function () {
  LV.forEach(function (lv, i) {
    const s = AL.Words.create(lv);
    lv.accept.slice(0, 2).forEach(function (b) { assert.strictEqual(AL.Words.submit(s, lv, b).r, "bonus", "level " + i + " bonus " + b); });
    lv.words.forEach(function (x) { const r = AL.Words.submit(s, lv, x.w); assert(r.r === "word" || r.r === "again", "level " + i + " " + x.w + " -> " + r.r); });
    assert.strictEqual(AL.Words.done(s), true);
    assert.strictEqual(AL.Words.stars(s, lv), 3, "level " + i);
  });
});

test("a wheel swipe produces the word the core expects", function () {
  const lv = LV[1], wh = new AL.Wheel(lv.letters);
  const target = lv.words[0].w;
  wh.down(lv.letters.indexOf(target[0]));
  Array.from(target).slice(1).forEach(function (ch) {
    const used = wh.sel.slice();
    const idx = lv.letters.findIndex(function (c, j) { return c === ch && used.indexOf(j) < 0; });
    wh.move(idx);
  });
  assert.strictEqual(wh.up(), "submit");
  assert.strictEqual(wh.word(), target);
  const s = AL.Words.create(lv);
  assert.strictEqual(AL.Words.submit(s, lv, wh.word()).r, "word");
});

console.log(n + " test groups passed");
