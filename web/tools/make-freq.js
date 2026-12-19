// node tools/make-freq.js <ar.json.gz> > freq.json
// Turns the Arabic word-frequency list that ships with the Python package `pyspellchecker`
// (pip download pyspellchecker; unzip the wheel; spellchecker/resources/ar.json.gz) into { normalisedWord: count }
// for tools/gen-words.js. Spellings that normalise to the same word have their counts added.
const fs = require("fs"), zlib = require("zlib");
require("../tests/load.js")(["core/util"]);
const AL = global.AL;
if (!process.argv[2]) { console.error("usage: node tools/make-freq.js ar.json.gz > freq.json"); process.exit(1); }
const raw = JSON.parse(zlib.gunzipSync(fs.readFileSync(process.argv[2])).toString("utf8")), out = {};
Object.keys(raw).forEach(function (w) { const n = AL.Text.norm(w); if (n) out[n] = (out[n] || 0) + raw[w]; });
process.stdout.write(JSON.stringify(out));
