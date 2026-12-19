// node tools/gen-words.js <freq.json> [--list]
// Builds js/data/words-data.js: word-wheel levels (a ring of letters + a small crossword) from tools/lexicon.txt.
// freq.json = { normalisedWord: count } from an Arabic frequency list; it is only used to (1) warn about rare lexicon words and
// (2) collect extra words a player may type for a bonus. The levels themselves use only the curated lexicon.
const fs = require("fs"), path = require("path");
require("../tests/load.js")(["core/util"]);
const AL = global.AL;
const freqFile = process.argv[2];
if (!freqFile) { console.error("usage: node tools/gen-words.js freq.json [--list]"); process.exit(1); }
const freq = JSON.parse(fs.readFileSync(freqFile, "utf8"));
const LIST = process.argv.includes("--list");

// ---------- lexicon ----------
const lex = new Set(), dropped = [];
fs.readFileSync(path.join(__dirname, "lexicon.txt"), "utf8").split("\n").forEach(function (line) {
  if (line.trim()[0] === "#") return;
  line.split(/\s+/).forEach(function (w) {
    if (!w) return;
    if (/[ءؤئى]/.test(w)) { dropped.push(w); return; }
    const n = AL.Text.norm(w);
    if (!/^[\u0627-\u064A]+$/.test(n) || n.length < 3 || n.length > 7) { dropped.push(w); return; }
    lex.add(n);
  });
});
const rare = [];
lex.forEach(function (w) { if ((freq[w] || 0) < 40) rare.push(w + ":" + (freq[w] || 0)); });
console.log("lexicon", lex.size, "dropped", dropped.length, "rare (<40):", rare.join(" "));

// ---------- helpers ----------
function counts(w) { const m = {}; Array.from(w).forEach(function (c) { m[c] = (m[c] || 0) + 1; }); return m; }
function within(w, m) { const c = counts(w); return Object.keys(c).every(function (k) { return (m[k] || 0) >= c[k]; }); }
function hash(s) { let h = 2166136261; for (const ch of s) { h ^= ch.charCodeAt(0); h = Math.imul(h, 16777619); } return h >>> 0; }

// ---------- crossword layout (internal coordinates: across runs along +c; the view mirrors for right-to-left) ----------
const MAXW = 7, MAXH = 7;

function layout(base, cands, rng, limit) {
  const cells = new Map(), occ = new Map(), placed = [];
  const K = function (r, c) { return r + "," + c; };
  const at = function (r, c) { return cells.get(K(r, c)); };
  function fits(w, r, c, d) {
    const dr = d === "v" ? 1 : 0, dc = d === "h" ? 1 : 0;
    const before = at(r - dr, c - dc), after = at(r + w.length * dr, c + w.length * dc);
    if (before || after) return -1;
    let cross = 0;
    for (let i = 0; i < w.length; i++) {
      const rr = r + i * dr, cc = c + i * dc, cur = at(rr, cc);
      if (cur) {
        if (cur !== w[i]) return -1;
        const o = occ.get(K(rr, cc)) || {};
        if (o[d]) return -1;              // would run along an existing word
        cross++;
      } else if (at(rr + dc, cc + dr) || at(rr - dc, cc - dr)) return -1;   // a new letter may not touch a parallel word
    }
    return cross;
  }
  function put(w, r, c, d) {
    const dr = d === "v" ? 1 : 0, dc = d === "h" ? 1 : 0;
    for (let i = 0; i < w.length; i++) {
      const k = K(r + i * dr, c + i * dc);
      cells.set(k, w[i]);
      const o = occ.get(k) || {}; o[d] = true; occ.set(k, o);
    }
    placed.push({ w: w, r: r, c: c, d: d });
  }
  function box() {
    let r0 = 1e9, r1 = -1e9, c0 = 1e9, c1 = -1e9;
    cells.forEach(function (_, k) { const p = k.split(",").map(Number); r0 = Math.min(r0, p[0]); r1 = Math.max(r1, p[0]); c0 = Math.min(c0, p[1]); c1 = Math.max(c1, p[1]); });
    return { r0: r0, r1: r1, c0: c0, c1: c1, h: r1 - r0 + 1, w: c1 - c0 + 1 };
  }
  const firstD = rng.next() < 0.5 ? "h" : "v";
  put(base, 0, 0, firstD);
  const order = cands.filter(function (w) { return w !== base; });
  rng.shuffle(order);
  order.sort(function (a, b) { return b.length - a.length + (rng.next() - 0.5) * 2.2; });
  order.forEach(function (w) {
    if (limit && placed.length >= limit) return;
    const opts = [];
    placed.slice().forEach(function (p) {
      const pd = p.d, d = pd === "h" ? "v" : "h";
      for (let i = 0; i < p.w.length; i++) for (let j = 0; j < w.length; j++) {
        if (p.w[i] !== w[j]) continue;
        const pr = p.r + (pd === "v" ? i : 0), pc = p.c + (pd === "h" ? i : 0);
        const r = d === "v" ? pr - j : pr, c = d === "h" ? pc - j : pc;
        const x = fits(w, r, c, d);
        if (x < 1) continue;
        // keep the box small
        const dr = d === "v" ? 1 : 0, dc = d === "h" ? 1 : 0;
        const saved = box();
        let r0 = Math.min(saved.r0, r), r1 = Math.max(saved.r1, r + (w.length - 1) * dr), c0 = Math.min(saved.c0, c), c1 = Math.max(saved.c1, c + (w.length - 1) * dc);
        if (r1 - r0 + 1 > MAXH || c1 - c0 + 1 > MAXW) continue;
        opts.push({ r: r, c: c, d: d, score: x * 3 - ((r1 - r0 + 1) * (c1 - c0 + 1)) * 0.25 + rng.next() });
      }
    });
    if (!opts.length) return;
    opts.sort(function (a, b) { return b.score - a.score; });
    const o = opts[0];
    put(w, o.r, o.c, o.d);
  });
  const b = box();
  const words = placed.map(function (p) { return { w: p.w, r: p.r - b.r0, c: p.c - b.c0, d: p.d }; });
  let crossings = 0;
  occ.forEach(function (o) { if (o.h && o.v) crossings++; });
  return { w: b.w, h: b.h, words: words, crossings: crossings, score: words.length * 10 + crossings * 4 - b.w * b.h * 0.4 };
}

// ---------- candidate rings: any letters that many lexicon words fit into (the ring need not spell a word) ----------
const words = Array.from(lex);
const ringKey = function (m) { return Object.keys(m).sort().map(function (k) { return k.repeat(m[k]); }).join(""); };
function unionMax(a, b) { const m = Object.assign({}, a); Object.keys(b).forEach(function (k) { m[k] = Math.max(m[k] || 0, b[k]); }); return m; }
function size(m) { return Object.keys(m).reduce(function (a, k) { return a + m[k]; }, 0); }
const rings = new Map();
function addRing(m) { const n = size(m); if (n >= 4 && n <= 7) { const k = ringKey(m); if (!rings.has(k)) rings.set(k, m); } }
words.forEach(function (w) { addRing(counts(w)); });
const wc = words.map(counts);
for (let i = 0; i < words.length; i++) for (let j = i + 1; j < words.length; j++) addRing(unionMax(wc[i], wc[j]));
const rr = new AL.Rng(12345);
for (let t = 0; t < 60000; t++) {
  const i = rr.int(words.length), j = rr.int(words.length), k = rr.int(words.length);
  const m = unionMax(unionMax(wc[i], wc[j]), wc[k]);
  if (size(m) <= 7) addRing(m);
}
console.log("rings", rings.size);

// ---------- eight levels: (letters in the ring, words in the crossword) ----------
const plan = [[4, 4], [4, 5], [5, 5], [5, 6], [6, 6], [6, 7], [7, 8], [7, 9]];
const ringList = [];
rings.forEach(function (m, key) {
  const cands = words.filter(function (w) { return within(w, m); });
  if (cands.length >= 6) ringList.push({ key: key, m: m, n: size(m), cands: cands });
});
console.log("rings with 6+ words", ringList.length);
const usedRing = new Set(), usedWords = {}, picked = [];
plan.forEach(function (p, pi) {
  const n = p[0], limit = p[1];
  const pool = ringList.filter(function (R) { return R.n === n && R.cands.length >= limit && !usedRing.has(R.key); });
  const rs = new AL.Rng(777 + pi);
  rs.shuffle(pool);
  let best = null;
  pool.slice(0, 900).forEach(function (R) {
    for (let t = 0; t < 8; t++) {
      const rng = new AL.Rng(hash(R.key) + t * 977 + pi);
      const longest = R.cands.reduce(function (a, w) { return w.length > a.length ? w : a; }, "");
      const l = layout(t % 2 ? R.cands[rng.int(R.cands.length)] : longest, R.cands, rng, limit);
      if (l.words.length !== limit) continue;
      const usedL = {}; l.words.forEach(function (w) { Array.from(w.w).forEach(function (c) { usedL[c] = 1; }); });
      if (!Object.keys(R.m).every(function (k) { return usedL[k]; })) continue;
      let rep = 0, known = 0;
      l.words.forEach(function (w) { rep += usedWords[w.w] || 0; known += Math.min(3, Math.log10(1 + (freq[w.w] || 0))); });
      const sc = l.crossings * 3 - l.w * l.h * 0.3 - rep * 5 + known;
      if (!best || sc > best.sc) best = { sc: sc, R: R, l: l };
    }
  });
  if (!best) { console.log("no level for", p); return; }
  usedRing.add(best.R.key);
  best.l.words.forEach(function (w) { usedWords[w.w] = (usedWords[w.w] || 0) + 1; });
  picked.push({ base: best.R.key, n: best.R.n, layout: best.l, cands: best.R.cands, m: best.R.m });
});

// ---------- bonus words and output ----------
const NAMES = ["نسمة", "بستان", "سنابل", "قوافل", "خيمة", "واحة", "جدول", "نجمة"];
const BAD = /(.)\1\1/;
const out = picked.map(function (r, i) {
  const m = r.m, placed = {};
  r.layout.words.forEach(function (w) { placed[w.w] = 1; });
  const accept = [];
  const consider = function (w) { if (!placed[w] && accept.indexOf(w) < 0 && w.length >= 3 && w.length <= r.n && within(w, m) && !BAD.test(w)) accept.push(w); };
  r.cands.forEach(consider);
  Object.keys(freq).forEach(function (w) { if (freq[w] >= 20000 && /^[\u0627-\u064A]+$/.test(w) && !/[ءؤئ]/.test(w)) consider(w); });
  accept.sort();
  const rng = new AL.Rng(hash(r.base));
  const letters = Array.from(r.base);
  rng.shuffle(letters);
  const words = r.layout.words.slice().sort(function (a, b) { return a.r - b.r || a.c - b.c; });
  return { name: NAMES[i % NAMES.length], letters: letters, w: r.layout.w, h: r.layout.h, words: words, accept: accept };
});

if (LIST) out.forEach(function (l, i) { console.log(i, l.name, l.letters.join(" "), l.w + "x" + l.h, "words:", l.words.map(function (w) { return w.w; }).join(" "), "| accept(" + l.accept.length + "):", l.accept.join(" ")); });
const js = "/*\n * DATA (portable, generated by tools/gen-words.js from tools/lexicon.txt: do not edit by hand).\n * Word-wheel levels. letters = the ring; words = the crossword (r, c = first letter; d = \"h\" runs right to left, \"v\" runs down; c counts from the RIGHT edge);\n * accept = other words the ring can spell, worth a bonus. Kotlin: the same list as JSON.\n */\nvar AL = window.AL = window.AL || {};\nAL.Data = AL.Data || {};\n\nAL.Data.WORDS = " +
  JSON.stringify(out, null, 1).replace(/\n\s+/g, " ").replace(/\[ /g, "[").replace(/ \]/g, "]").replace(/\},/g, "},\n ").replace(/^\[\s*/, "[\n ").replace(/\]$/, "\n]") + ";\n";
fs.writeFileSync(path.join(__dirname, "../js/data/words-data.js"), js);
console.log("written", out.length, "levels");
