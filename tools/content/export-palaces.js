#!/usr/bin/env node
/*
 * Builds the four palaces (tools/content/palaces.js) into JSON for the Kotlin/libGDX game:
 *   assets/data/palaces/index.json      the palaces, their rooms and the cost of every place (small: read at start)
 *   assets/data/palaces/<id>.json       one palace with all its finished geometry (read when the player opens it)
 * The furniture generators run here, so the game reads finished parts (boxes, cylinders, spheres) instead of porting 25 generators.
 * Run from the repository root:  node tools/content/export-palaces.js
 */
const fs = require("fs"), path = require("path");
globalThis.window = globalThis;
["furn", "curvy", "garden", "rooms", "palaces"].forEach(function (f) { require("./" + f + ".js"); });
const AL = globalThis.AL;
const OUT = path.join(__dirname, "..", "..", "assets", "data", "palaces");
fs.mkdirSync(OUT, { recursive: true });

const HEX = /^#[0-9a-fA-F]{6}$/;
const ids = new Set();
function check(cond, what) { if (!cond) { console.error("ERROR: " + what); process.exitCode = 1; } }

/** A look with its finished geometry. */
function look(slot, v, curvy) {
  const built = AL.Furn.build(slot, v, curvy), fields = {};
  Object.keys(v).forEach(function (k) { if (k !== "id" && k !== "name") fields[k] = v[k]; });
  built.parts.forEach(function (p) {
    check(p.sh === "box" || p.sh === "cyl" || p.sh === "sph", slot.id + "/" + v.id + ": shape " + p.sh);
    check(HEX.test(p.c), slot.id + "/" + v.id + ": colour " + p.c);
    check(p.p.every(isFinite), slot.id + "/" + v.id + ": position");
  });
  return { id: v.id, name: v.name, fields: fields, parts: built.parts, lights: built.lights };
}
const round = function (k, v) { return typeof v === "number" ? Math.round(v * 1000) / 1000 : v; };

const index = [];
AL.Palaces.all.forEach(function (th) {
  const rooms = AL.Rooms.build(th, th.pre).map(function (room) {
    const r = {};
    Object.keys(room).forEach(function (k) { if (k !== "slots") r[k] = room[k]; });
    r.shell = AL.Furn.shell(room);
    r.slots = room.slots.map(function (slot) {
      check(!ids.has(slot.id), "duplicate place id " + slot.id); ids.add(slot.id);
      check(Number.isInteger(slot.cost) && slot.cost > 0, slot.id + ": cost");
      const s = {};
      Object.keys(slot).forEach(function (k) { if (k !== "variants" && k !== "base") s[k] = slot[k]; });
      if (slot.base) s.base = look(slot, slot.base, th.curvy && slot.type !== "walls");
      s.variants = slot.variants.map(function (v) { return look(slot, v, th.curvy); });
      check(new Set(s.variants.map(function (v) { return v.id; })).size === s.variants.length, slot.id + ": variant ids");
      return s;
    });
    check(r.slots.length === 10, th.id + "/" + r.id + ": " + r.slots.length + " places");
    return r;
  });
  const garden = AL.Garden.build(th).parts;
  const file = { id: th.id, name: th.name, sub: th.sub, country: th.country, world: AL.Palaces.world(th), garden: garden, rooms: rooms };
  const text = JSON.stringify(file, round);
  fs.writeFileSync(path.join(OUT, th.id + ".json"), text);
  let parts = 0; rooms.forEach(function (r) { r.slots.forEach(function (s) { s.variants.forEach(function (v) { parts += v.parts.length; }); }); });
  console.log(th.id + ".json", text.length + " bytes; garden " + garden.length + " parts; " + rooms.length + " rooms; " + parts + " furniture parts");
  index.push({
    id: th.id, name: th.name, sub: th.sub, country: th.country,
    rooms: rooms.map(function (r) {
      const o = { id: r.id, name: r.name, sub: r.sub, outdoor: !!r.outdoor };
      if (r.area) { o.area = true; o.price = r.price; } else o.unlock = r.unlock;
      o.slots = r.slots.map(function (s) { return { id: s.id, name: s.name, type: s.type, cost: s.cost }; });
      return o;
    })
  });
});
fs.writeFileSync(path.join(OUT, "index.json"), JSON.stringify({ palaces: index }));
console.log("index.json; " + ids.size + " places in all");
