/* Riddle levels: core + data tests (Node, no dependencies). Run: node tests/quiz.test.js */
const assert = require("assert");
require("./load.js")(["core/util", "core/wheel", "core/quiz", "data/riddles", "data/quiz-data"]);
let n = 0;
function test(name, fn) { fn(); n++; console.log("ok  " + name); }
const Q = AL.Data.QUIZ;

test("six levels, all sound", function () {
  assert.strictEqual(Q.length, 6);
  Q.forEach(function (lv, i) { assert.deepStrictEqual(AL.Quiz.validate(lv), [], "level " + i); });
});

test("no answer repeats across the levels or the attic's door riddles", function () {
  const seen = {};
  AL.Data.RIDDLES.forEach(function (r) { seen[AL.Text.norm(r.a)] = "attic"; });
  Q.forEach(function (lv, i) {
    lv.riddles.forEach(function (r) {
      const a = AL.Text.norm(r.a);
      assert(!seen[a], a + " already used in " + seen[a] + " (level " + i + ")");
      seen[a] = "quiz " + i;
    });
  });
});

test("levels grow: 3, 3, 4, 4, 4, 5 riddles", function () {
  assert.deepStrictEqual(Q.map(function (l) { return l.riddles.length; }), [3, 3, 4, 4, 4, 5]);
});

test("the wheel is fixed per riddle and always holds the answer", function () {
  Q.forEach(function (lv) {
    lv.riddles.forEach(function (r, i) {
      assert.deepStrictEqual(AL.Quiz.ring(lv, i), AL.Quiz.ring(lv, i));
      const ring = AL.Quiz.ring(lv, i).slice();
      Array.from(AL.Text.norm(r.a)).forEach(function (ch) { const k = ring.indexOf(ch); assert(k >= 0, r.a + " missing " + ch); ring.splice(k, 1); });
      assert(ring.length >= 2, "at least two decoys left");
    });
  });
});

test("submit: right, wrong, short; hints never reveal the whole word", function () {
  const lv = Q[0], s = AL.Quiz.create(lv);
  assert.strictEqual(AL.Quiz.submit(s, lv, "ق").r, "short");
  assert.strictEqual(AL.Quiz.submit(s, lv, "قلب").r, "wrong");
  assert.strictEqual(s.wrong, 1);
  const h1 = AL.Quiz.hint(s, lv), h2 = AL.Quiz.hint(s, lv), h3 = AL.Quiz.hint(s, lv);
  assert.strictEqual(h1.ch, "ص"); assert.strictEqual(h2.ch, "ي");
  assert(h1 && h2 && h3 && !AL.Quiz.hint(s, lv), "four letters: three hints at most");
  assert.strictEqual(AL.Quiz.submit(s, lv, "صيام").r, "right");
  assert.strictEqual(AL.Quiz.submit(s, lv, "صيام").r, "again");
  assert.strictEqual(AL.Quiz.mistakes(s), 4);
});

test("next skips solved riddles and ends with -1; stars from mistakes", function () {
  const lv = Q[2], s = AL.Quiz.create(lv);
  assert.strictEqual(AL.Quiz.stars(s), 0);
  lv.riddles.forEach(function (r, k) {
    assert.strictEqual(s.at, k);
    assert.strictEqual(AL.Quiz.submit(s, lv, r.a).r, "right");
    AL.Quiz.next(s);
  });
  assert.strictEqual(AL.Quiz.done(s), true);
  assert.strictEqual(AL.Quiz.next(s), -1);
  assert.strictEqual(AL.Quiz.stars(s), 3);
  s.wrong = 2; assert.strictEqual(AL.Quiz.stars(s), 2);
  s.wrong = 4; s.hints = 1; assert.strictEqual(AL.Quiz.stars(s), 1);
  s.wrong = 0; s.hints = 1; assert.strictEqual(AL.Quiz.stars(s), 3);
});

test("out-of-order progress: a wrong answer on riddle 2 then the rest", function () {
  const lv = Q[5], s = AL.Quiz.create(lv);
  AL.Quiz.submit(s, lv, lv.riddles[0].a); AL.Quiz.next(s);
  AL.Quiz.submit(s, lv, "كتاب");   // wrong for riddle 1
  assert.strictEqual(s.wrong, 1);
  for (let k = 0; k < 4; k++) { AL.Quiz.submit(s, lv, lv.riddles[s.at].a); AL.Quiz.next(s); }
  assert.strictEqual(AL.Quiz.done(s), true);
  assert.strictEqual(AL.Quiz.stars(s), 3);
});

test("a wheel limited to the answer length refuses extra letters", function () {
  const lv = Q[1], i = 0, ring = AL.Quiz.ring(lv, i), wh = new AL.Wheel(ring), len = AL.Quiz.answer(lv, i).length;
  wh.max = len;
  wh.down(0);
  for (let k = 1; k < ring.length; k++) wh.move(k);
  assert.strictEqual(wh.sel.length, len);
});

console.log(n + " test groups passed");
