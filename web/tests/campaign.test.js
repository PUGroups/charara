/* The whole campaign: level list, star economy, palace data. Run: node tests/campaign.test.js (Node, no dependencies) */
const assert = require("assert");
require("./load.js")(["core/util", "core/geo", "core/store", "core/campaign", "core/hidden", "data/riddles", "data/match-levels", "data/words-data", "data/quiz-data", "data/hidden-data", "data/levels", "data/furn", "data/rooms"]);
let n = 0;
function test(name, fn) { fn(); n++; console.log("ok  " + name); }
const LV = AL.Data.LEVELS, ROOMS = AL.Data.ROOMS;

test("32 levels, four chapters of eight, unique ids", function () {
  assert.strictEqual(LV.length, 32);
  assert.strictEqual(new Set(LV.map(function (l) { return l.id; })).size, 32);
  for (let c = 0; c < 4; c++) assert.strictEqual(LV.filter(function (l) { return l.ch === c; }).length, 8, "chapter " + c);
  LV.forEach(function (l, i) { assert.strictEqual(l.id, "L" + (i + 1)); assert.strictEqual(l.ch, Math.floor(i / 8)); assert(l.name && l.name.length, "name of " + l.id); });
  assert.strictEqual(ROOMS.length, 4, "one room per chapter");
});

test("every level points at data that exists, and every data item is played once", function () {
  const used = {};
  LV.forEach(function (l) {
    const t = AL.Data.TYPES[l.type];
    assert(t, "type " + l.type);
    if (t.data) {
      assert(AL.Data[t.data][l.ref], l.id + ": no " + t.data + "[" + l.ref + "]");
      const key = l.type + ":" + l.ref;
      assert(!used[key], l.id + ": " + key + " used twice");
      used[key] = 1;
    }
  });
  Object.keys(AL.Data.TYPES).forEach(function (type) {
    const t = AL.Data.TYPES[type];
    if (!t.data) return;
    assert.strictEqual(LV.filter(function (l) { return l.type === type; }).length, AL.Data[t.data].length, type + ": data items and levels differ");
  });
  assert.strictEqual(LV.filter(function (l) { return l.type === "attic"; }).length, 1);
});

test("each chapter mixes at least three kinds of game, and the game types are spread out", function () {
  for (let c = 0; c < 4; c++) {
    const kinds = new Set(LV.filter(function (l) { return l.ch === c; }).map(function (l) { return l.type; }));
    assert(kinds.size >= 3, "chapter " + c + " has " + kinds.size + " kinds");
  }
  const runs = LV.map(function (l, i) { return i && l.type === LV[i - 1].type && l.type !== "match3" ? 1 : 0; });
  assert.strictEqual(runs.reduce(function (a, b) { return a + b; }, 0), 0, "two levels of the same non-match game in a row");
});

test("store: only an improvement earns stars; a damaged save is repaired", function () {
  const s = AL.Store.create();
  assert.deepStrictEqual(AL.Store.record(s, "L1", 2), { gain: 2, first: true });
  assert.strictEqual(AL.Store.record(s, "L1", 1).gain, 0);
  assert.strictEqual(AL.Store.record(s, "L1", 3).gain, 1);
  assert.strictEqual(AL.Store.stars(s, "L1"), 3);
  assert.strictEqual(AL.Store.balance(s), 3);
  const junk = [null, 5, "x", {}, { v: 2 }, { v: 1, lv: null }, { v: 1, lv: { L1: { s: 9 } } }, { v: 1, lv: { L1: { s: 2, n: 1 } }, spent: 50 }];
  junk.forEach(function (j) { const r = AL.Store.restore(j); assert(AL.Store.balance(r) >= 0, JSON.stringify(j)); });
  assert.strictEqual(AL.Store.stars(AL.Store.restore({ v: 1, lv: { L1: { s: 9 } } }), "L1"), 0, "out-of-range stars are dropped");
});

test("campaign: a level opens after one star on the one before; rooms open with their chapter", function () {
  const s = AL.Store.create();
  assert.strictEqual(AL.Campaign.current(s), 0);
  assert(AL.Campaign.unlocked(s, 0)); assert(!AL.Campaign.unlocked(s, 1));
  AL.Store.record(s, "L1", 1);
  assert(AL.Campaign.unlocked(s, 1)); assert.strictEqual(AL.Campaign.current(s), 1);
  assert(AL.Campaign.roomOpen(s, 0)); assert(!AL.Campaign.roomOpen(s, 1));
  for (let i = 0; i < 8; i++) AL.Store.record(s, LV[i].id, 1);
  assert(AL.Campaign.roomOpen(s, 1), "chapter 2 opens after chapter 1");
  assert(!AL.Campaign.roomOpen(s, 2));
  LV.forEach(function (l) { AL.Store.record(s, l.id, 3); });
  assert.strictEqual(AL.Campaign.current(s), -1);
  assert.strictEqual(AL.Campaign.totalStars(), 96);
  assert.strictEqual(AL.Store.earned(s), 96);
});

test("palace data: four rooms, six places each, three looks per place, ids unique", function () {
  const slotIds = {};
  ROOMS.forEach(function (r, ri) {
    assert(r.name && r.slots.length === 6, "room " + ri + " has " + r.slots.length + " places");
    r.slots.forEach(function (sl) {
      assert(!slotIds[sl.id], "slot id " + sl.id); slotIds[sl.id] = 1;
      assert(sl.cost >= 1 && sl.cost <= 6, sl.id + " cost " + sl.cost);
      assert.strictEqual(sl.variants.length, 3, sl.id + " looks");
      assert.strictEqual(new Set(sl.variants.map(function (v) { return v.id; })).size, 3);
      assert.strictEqual(new Set(sl.variants.map(function (v) { return v.name; })).size, 3, sl.id + " look names");
      assert(AL.Furn.types.indexOf(sl.type) >= 0, sl.id + ": unknown type " + sl.type);
    });
  });
});

test("every look builds geometry that is well-formed", function () {
  const SH = { box: 1, cyl: 1, sph: 1 }, M = { matte: 1, gloss: 1, metal: 1, glow: 1, water: 1, glass: 1 };
  let parts = 0;
  ROOMS.forEach(function (r) {
    r.slots.forEach(function (sl) {
      sl.variants.forEach(function (v) {
        const out = AL.Furn.build(sl, v);
        assert(out.parts.length > 0, sl.id + "/" + v.id + " has no parts");
        out.parts.forEach(function (p) {
          assert(SH[p.sh], "shape " + p.sh);
          assert(M[p.m], "material " + p.m);
          assert(Array.isArray(p.p) && p.p.length === 3 && p.p.every(isFinite), sl.id + " position");
          assert(/^#[0-9a-fA-F]{6}$/.test(p.c), sl.id + "/" + v.id + " colour " + p.c);
          if (p.sh === "box") assert(p.s.length === 3 && p.s.every(function (x) { return x > 0; }), sl.id + " box size");
          if (p.sh === "cyl") assert(p.h > 0 && p.r.every(function (x) { return x >= 0; }), sl.id + " cylinder");
          if (p.sh === "sph") assert(p.r > 0, sl.id + " sphere");
          parts++;
        });
      });
    });
  });
  assert(parts > 500, "parts " + parts);
});

test("economy: the palace can be furnished from the stars earned so far, but not for free", function () {
  let cost = 0, stars = 0;
  ROOMS.forEach(function (r, ri) {
    r.slots.forEach(function (sl) { cost += sl.cost; });
    stars += 24;
    assert(cost <= stars, "rooms up to " + ri + " cost " + cost + " but a perfect player has earned only " + stars);
  });
  assert(cost >= 40, "the palace is too cheap: " + cost);
  // a player who only manages one star per level still gets to furnish a good part of it
  const onlyOne = LV.length;
  assert(onlyOne >= cost * 0.45, "one star per level covers only " + Math.round(onlyOne / cost * 100) + "% of the palace");
  // buying: pays once, later changes of look are free, an unknown look is refused
  const s = AL.Store.create(); LV.forEach(function (l) { AL.Store.record(s, l.id, 3); });
  const slot = ROOMS[0].slots[0], before = AL.Store.balance(s);
  assert.strictEqual(AL.Store.buy(s, slot, "a").free, false);
  assert.strictEqual(AL.Store.balance(s), before - slot.cost);
  assert.strictEqual(AL.Store.buy(s, slot, "b").free, true);
  assert.strictEqual(AL.Store.balance(s), before - slot.cost);
  assert.strictEqual(AL.Store.buy(s, slot, "zzz").ok, false);
  const poor = AL.Store.create();
  const r = AL.Store.buy(poor, slot, "a");
  assert.strictEqual(r.ok, false); assert.strictEqual(r.reason, "stars"); assert.strictEqual(r.need, slot.cost);
  assert.deepStrictEqual(AL.Store.roomProgress(s, ROOMS[0]), { owned: 1, total: 6 });
});

console.log(n + " test groups passed");
