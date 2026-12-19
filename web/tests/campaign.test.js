/* The whole campaign: level list, star economy, palace data. Run: node tests/campaign.test.js (Node, no dependencies) */
const assert = require("assert");
require("./load.js")(["core/util", "core/geo", "core/store", "core/campaign", "core/hidden", "data/riddles", "data/match-levels", "data/words-data", "data/quiz-data", "data/hidden-data", "data/levels", "data/furn", "data/rooms", "data/garden"]);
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

test("palace data: four rooms, eight places each, three or four looks per place, ids unique", function () {
  const slotIds = {}, origins = {};
  ROOMS.forEach(function (r, ri) {
    assert(r.name && r.slots.length === 8, "room " + ri + " has " + r.slots.length + " places");
    assert(Array.isArray(r.origin) && r.origin.length === 2 && r.origin.every(isFinite), "room " + ri + " origin");
    assert(!origins[r.origin.join()], "two rooms share the origin " + r.origin); origins[r.origin.join()] = 1;
    assert.strictEqual(r.slots.filter(function (sl) { return sl.type === "walls"; }).length, 1, "room " + ri + " has one set of walls");
    r.slots.forEach(function (sl) {
      assert(!slotIds[sl.id], "slot id " + sl.id); slotIds[sl.id] = 1;
      assert(sl.cost >= 1 && sl.cost <= 6, sl.id + " cost " + sl.cost);
      assert(sl.variants.length >= 3 && sl.variants.length <= 4, sl.id + " looks " + sl.variants.length);
      assert.strictEqual(new Set(sl.variants.map(function (v) { return v.id; })).size, sl.variants.length);
      assert.strictEqual(new Set(sl.variants.map(function (v) { return v.name; })).size, sl.variants.length, sl.id + " look names");
      assert(AL.Furn.types.indexOf(sl.type) >= 0, sl.id + ": unknown type " + sl.type);
      assert(sl.pos.length === 2 && sl.pos.every(function (x) { return isFinite(x) && Math.abs(x) <= 3.2; }), sl.id + " is inside the room");
      if (sl.type === "walls" || sl.type === "window") assert(sl.base, sl.id + " needs the look it has before it is bought");
      if (sl.base) assert(!sl.variants.some(function (v) { return v.id === sl.base.id; }), sl.id + ": the base look is not for sale");
    });
  });
  // the room that is in the garden itself has a pergola, the others a window
  assert(ROOMS[2].outdoor && ROOMS[2].slots.some(function (s) { return s.type === "pergola"; }));
  [0, 1, 3].forEach(function (i) { assert(ROOMS[i].slots.some(function (s) { return s.type === "window"; }), "room " + i + " has a window"); });
});

test("every look builds geometry that is well-formed (and wall pieces are tagged)", function () {
  const SH = { box: 1, cyl: 1, sph: 1 }, M = { matte: 1, gloss: 1, metal: 1, glow: 1, water: 1, glass: 1 };
  let parts = 0;
  const check = function (id, out) {
    assert(out.parts.length > 0, id + " has no parts");
    out.parts.forEach(function (p) {
      assert(SH[p.sh], "shape " + p.sh);
      assert(M[p.m], "material " + p.m);
      assert(Array.isArray(p.p) && p.p.length === 3 && p.p.every(isFinite), id + " position");
      assert(/^#[0-9a-fA-F]{6}$/.test(p.c), id + " colour " + p.c);
      assert(p.t === undefined || p.t === "tall" || p.t === "low", id + " tag " + p.t);
      if (p.sh === "box") assert(p.s.length === 3 && p.s.every(function (x) { return x > 0; }), id + " box size");
      if (p.sh === "cyl") assert(p.h > 0 && p.r.every(function (x) { return x >= 0; }), id + " cylinder");
      if (p.sh === "sph") assert(p.r > 0, id + " sphere");
      parts++;
    });
  };
  ROOMS.forEach(function (r) {
    r.slots.forEach(function (sl) {
      sl.variants.forEach(function (v) { check(sl.id + "/" + v.id, AL.Furn.build(sl, v)); });
      if (sl.base) check(sl.id + "/base", AL.Furn.build(sl, sl.base));
      if (sl.type === "walls") sl.variants.concat(sl.base).forEach(function (v) {
        const out = AL.Furn.build(sl, v), tall = out.parts.filter(function (p) { return p.t === "tall"; }).length, low = out.parts.filter(function (p) { return p.t === "low"; }).length;
        if (v.outdoor) assert(tall === 0 && low === 0, sl.id + "/" + v.id + ": garden walls are always the same");
        else assert(tall >= 8 && low >= 6, sl.id + "/" + v.id + " has tall walls (" + tall + ") and low walls (" + low + ")");
      });
    });
    check(r.id + "/shell", { parts: AL.Furn.shell(r) });
  });
  assert(parts > 2000, "parts " + parts);
});

test("the garden: lawn, terrace, paths, trees; nothing tall stands in front of a room", function () {
  const W = AL.Data.WORLD, g = AL.Garden.build();
  assert(W.lawn.y < W.terrace.y && W.terrace.half >= 8.5 && W.sky.horizon && W.light.sun);
  assert(g.parts.length > 800, "garden parts " + g.parts.length);
  g.parts.forEach(function (p) { assert(p.p.every(isFinite) && /^#[0-9a-fA-F]{6}$/.test(p.c) && p.m, "garden part"); });
  assert(AL.Garden.hides(10, 10, 5) && !AL.Garden.hides(-20, -20, 5) && !AL.Garden.hides(12, 12, 0.7), "the view-shadow rule");
  ROOMS.forEach(function (r) { assert(Math.abs(r.origin[0]) <= 4.3 + 1e-9 && Math.abs(r.origin[1]) <= 4.3 + 1e-9, "rooms stay on the terrace"); });
});

test("economy: the palace can be furnished from the stars earned so far, but not for free", function () {
  let cost = 0, stars = 0;
  ROOMS.forEach(function (r, ri) {
    r.slots.forEach(function (sl) { cost += sl.cost; });
    stars += 24;
    assert(cost <= stars, "rooms up to " + ri + " cost " + cost + " but a perfect player has earned only " + stars);
  });
  assert(cost >= 60, "the palace is too cheap: " + cost);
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
  assert.deepStrictEqual(AL.Store.roomProgress(s, ROOMS[0]), { owned: 1, total: 8 });
});

console.log(n + " test groups passed");
