#!/usr/bin/env node
/*
 * Exports the web game's data to JSON for the Kotlin/libGDX version (assets/data/*.json).
 * The furniture generators (web/js/data/furn.js) are run here, so the Kotlin game reads finished geometry instead of porting 19 generators.
 * Run from the repository root:  node tools/export-data.js
 */
if (!process.argv.includes("--force-legacy")) {
  console.error("tools/export-data.js was the one-time export from the web game. Running it now would overwrite the current data (levels, match, words, quiz, hidden) with the first version.\n" +
    "The data is edited through tools/make-extra.py, tools/make-puzzles.py and tools/content/ (see README.md). Pass --force-legacy only to redo the first export on purpose.");
  process.exit(1);
}
const fs = require("fs"), path = require("path");
const AL = require("./node-load.js")([
  "core/util", "data/items", "data/board", "data/riddles", "data/match-levels", "data/words-data", "data/quiz-data",
  "data/hidden-data", "data/levels", "data/furn", "data/rooms", "data/garden"
]);
const OUT = path.join(__dirname, "..", "assets", "data");
fs.mkdirSync(OUT, { recursive: true });
const D = AL.Data;
function save(name, value) {
  const text = JSON.stringify(value);
  fs.writeFileSync(path.join(OUT, name + ".json"), text);
  console.log(name + ".json", text.length + " bytes");
}

save("levels", {
  types: Object.keys(D.TYPES).map(function (k) { return { key: k, label: D.TYPES[k].label }; }),
  levels: D.LEVELS
});
save("match", D.MATCH);
save("words", D.WORDS);
save("quiz", D.QUIZ);
save("hidden", { things: D.THINGS, scenes: D.HIDDEN });
save("attic", { scene: D.SCENE, items: D.ITEMS, hot: D.HOT, board: D.BOARD, riddles: D.RIDDLES });

/** A look with its finished geometry (the Kotlin game does not port the 20 furniture generators; it reads parts). */
function look(slot, v) {
  const built = AL.Furn.build(slot, v), fields = {};
  Object.keys(v).forEach(function (k) { if (k !== "id" && k !== "name") fields[k] = v[k]; });
  return { id: v.id, name: v.name, fields: fields, parts: built.parts, lights: built.lights };
}
const rooms = D.ROOMS.map(function (room) {
  const r = {};
  Object.keys(room).forEach(function (k) { if (k !== "slots") r[k] = room[k]; });
  r.shell = AL.Furn.shell(room);
  r.slots = room.slots.map(function (slot) {
    const s = {};
    Object.keys(slot).forEach(function (k) { if (k !== "variants" && k !== "base") s[k] = slot[k]; });
    if (slot.base) s.base = look(slot, slot.base);
    s.variants = slot.variants.map(function (v) { return look(slot, v); });
    return s;
  });
  return r;
});
// the garden around the rooms, finished too; numbers are rounded to the millimetre to keep the file small
const rounded = JSON.stringify({ world: D.WORLD, garden: AL.Garden.build().parts, rooms: rooms }, function (k, v) { return typeof v === "number" ? Math.round(v * 1000) / 1000 : v; });
fs.writeFileSync(path.join(OUT, "palace.json"), rounded);
console.log("palace.json", rounded.length + " bytes");
