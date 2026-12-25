#!/usr/bin/env node
// node tools/content/gen-words.js [--list]
// Adds word-wheel levels (a ring of letters and a small crossword) to assets/data/words.json from tools/content/lexicon.txt.
// The first BASE wheels came from the web game and are never touched; everything after them is rebuilt on each run, so it is safe to run again.
// The words come only from the curated lexicon (plain spelling, three to seven letters, no hamza on waw or ya).
//
// node tools/content/gen-words.js --din plan.json   also adds the Islamic wheels of the countries after the Levant: plan.json is a list of
// {"name", "n" (letters in the ring), "limit" (words in the crossword)} in level order; their words come from tools/content/lexicon-din.txt.
const fs = require("fs"), path = require("path");

const ROOT = path.join(__dirname, "..", "..");
const FILE = path.join(ROOT, "assets", "data", "words.json");
const BASE = 8;
const LIST = process.argv.includes("--list");

// ---------- small helpers ----------
function norm(s) {
  let out = "";
  for (const ch of s) {
    const c = ch.codePointAt(0);
    if ((c >= 0x064B && c <= 0x065F) || c === 0x0670 || c === 0x0640) continue;
    out += (c === 0x0622 || c === 0x0623 || c === 0x0625 || c === 0x0671) ? "\u0627" : c === 0x0649 ? "\u064A" : ch;
  }
  return out;
}
class Rng {
  constructor(seed) { this.s = seed >>> 0; }
  next() { this.s = (this.s + 0x6D2B79F5) >>> 0; let t = this.s; t = Math.imul(t ^ (t >>> 15), t | 1); t ^= t + Math.imul(t ^ (t >>> 7), t | 61); return ((t ^ (t >>> 14)) >>> 0) / 4294967296; }
  int(n) { return Math.floor(this.next() * n); }
  shuffle(a) { for (let i = a.length - 1; i > 0; i--) { const j = this.int(i + 1); const t = a[i]; a[i] = a[j]; a[j] = t; } return a; }
}
function counts(w) { const m = {}; Array.from(w).forEach(function (c) { m[c] = (m[c] || 0) + 1; }); return m; }
function within(w, m) { const c = counts(w); return Object.keys(c).every(function (k) { return (m[k] || 0) >= c[k]; }); }
function hash(s) { let h = 2166136261; for (const ch of s) { h ^= ch.charCodeAt(0); h = Math.imul(h, 16777619); } return h >>> 0; }
const ringKey = function (m) { return Object.keys(m).sort().map(function (k) { return k.repeat(m[k]); }).join(""); };
function unionMax(a, b) { const m = Object.assign({}, a); Object.keys(b).forEach(function (k) { m[k] = Math.max(m[k] || 0, b[k]); }); return m; }
function size(m) { return Object.keys(m).reduce(function (a, k) { return a + m[k]; }, 0); }

// ---------- lexicon ----------
const lex = new Set(), dropped = [];
fs.readFileSync(path.join(__dirname, "lexicon.txt"), "utf8").split("\n").forEach(function (line) {
  if (line.trim()[0] === "#") return;
  line.split(/\s+/).forEach(function (w) {
    if (!w) return;
    if (/[ءؤئى]/.test(w)) { dropped.push(w); return; }
    const n = norm(w);
    if (!/^[\u0627-\u064A]+$/.test(n) || n.length < 3 || n.length > 7) { dropped.push(w); return; }
    lex.add(n);
  });
});
const words = Array.from(lex).sort();
console.log("lexicon", words.length, "dropped", dropped.length);

// ---------- what exists already ----------
const all = JSON.parse(fs.readFileSync(FILE, "utf8"));
const base = all.slice(0, BASE);
const usedRing = new Set(base.map(function (l) { return ringKey(counts(l.letters.join(""))); }));
const usedWords = {};
base.forEach(function (l) { l.words.forEach(function (w) { usedWords[w.w] = (usedWords[w.w] || 0) + 1; }); });

// ---------- crossword layout (internal coordinates: across runs along +c; the view mirrors for right-to-left) ----------
const MAXW = 7, MAXH = 7;

function layout(first, cands, rng, limit) {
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
  put(first, 0, 0, firstD);
  const order = cands.filter(function (w) { return w !== first; });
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
        const dr = d === "v" ? 1 : 0, dc = d === "h" ? 1 : 0;
        const saved = box();
        const r0 = Math.min(saved.r0, r), r1 = Math.max(saved.r1, r + (w.length - 1) * dr), c0 = Math.min(saved.c0, c), c1 = Math.max(saved.c1, c + (w.length - 1) * dc);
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
  const out = placed.map(function (p) { return { w: p.w, r: p.r - b.r0, c: p.c - b.c0, d: p.d }; });
  let crossings = 0;
  occ.forEach(function (o) { if (o.h && o.v) crossings++; });
  return { w: b.w, h: b.h, words: out, crossings: crossings };
}

// ---------- the wheels of the long journey (only with --world plan.json keep) ----------
// keeps the first `keep` wheels as they are and puts those of the plan after them
const WORLD = process.argv.indexOf("--world");
if (WORLD > 0) {
  const planW = JSON.parse(fs.readFileSync(process.argv[WORLD + 1], "utf8")), kept = all.slice(0, Number(process.argv[WORLD + 2]));
  const land = [];
  fs.readFileSync(path.join(__dirname, "lexicon-world.txt"), "utf8").split("\n").forEach(function (line) {
    if (line.trim()[0] === "#") return;
    line.split(/\s+/).forEach(function (w) { if (!w || /[ءؤئى]/.test(w)) return; const n = norm(w); if (/^[\u0627-\u064A]+$/.test(n) && n.length >= 3 && n.length <= 7 && land.indexOf(n) < 0) land.push(n); });
  });
  land.sort();
  const known = Array.from(new Set(words.concat(land))).sort(), lc = land.map(counts), taken = new Set(), seen = {}, ringsW = new Map();
  kept.forEach(function (l) { taken.add(ringKey(counts(l.letters.join("")))); });
  const rw = new Rng(424242);
  for (let i = 0; i < land.length; i++) for (let j = i + 1; j < land.length; j++) { const m = unionMax(lc[i], lc[j]); if (size(m) >= 5 && size(m) <= 7) ringsW.set(ringKey(m), m); }
  for (let t = 0; t < 150000; t++) { const m = unionMax(unionMax(lc[rw.int(land.length)], lc[rw.int(land.length)]), lc[rw.int(land.length)]); if (size(m) >= 5 && size(m) <= 7) ringsW.set(ringKey(m), m); }
  const listW = [];
  ringsW.forEach(function (m, key) { const cands = land.filter(function (w) { return within(w, m); }); if (cands.length >= 5) listW.push({ key: key, m: m, n: size(m), cands: cands }); });
  console.log("rings of the journey", listW.length);
  const made = planW.map(function (p, pi) {
    const pool = listW.filter(function (R) { return R.n === p.n && R.cands.length >= p.limit && !taken.has(R.key); });
    new Rng(8800 + pi).shuffle(pool);
    let best = null;
    pool.slice(0, 1200).forEach(function (R) {
      for (let t = 0; t < 8; t++) {
        const rng = new Rng(hash(R.key) + t * 977 + pi);
        const longest = R.cands.reduce(function (a, w) { return w.length > a.length ? w : a; }, "");
        const l = layout(t % 2 ? R.cands[rng.int(R.cands.length)] : longest, R.cands, rng, p.limit);
        if (l.words.length !== p.limit) continue;
        const u = {}; l.words.forEach(function (w) { Array.from(w.w).forEach(function (c) { u[c] = 1; }); });
        if (!Object.keys(R.m).every(function (k) { return u[k]; })) continue;
        let rep = 0;
        l.words.forEach(function (w) { rep += seen[w.w] || 0; });
        const sc = l.crossings * 3 - l.w * l.h * 0.3 - rep * 5;
        if (!best || sc > best.sc) best = { sc: sc, R: R, l: l };
      }
    });
    if (!best) { console.log("no wheel for", JSON.stringify(p)); process.exit(1); }
    taken.add(best.R.key);
    const placed = {};
    best.l.words.forEach(function (w) { placed[w.w] = 1; seen[w.w] = (seen[w.w] || 0) + 1; });
    const accept = known.filter(function (w) { return !placed[w] && w.length >= 3 && w.length <= best.R.n && within(w, best.R.m) && !/(.)\1\1/.test(w); });
    const letters = Array.from(best.R.key);
    new Rng(hash(best.R.key)).shuffle(letters);
    return { name: p.name, letters: letters, w: best.l.w, h: best.l.h, words: best.l.words.slice().sort(function (a, b) { return a.r - b.r || a.c - b.c; }), accept: accept };
  });
  fs.writeFileSync(FILE, JSON.stringify(kept.concat(made)));
  console.log("written", kept.length + made.length, "word wheels");
  process.exit(0);
}

// ---------- candidate rings ----------
const rings = new Map();
function addRing(m, into) { into = into || rings; const n = size(m); if (n >= 5 && n <= 7) { const k = ringKey(m); if (!into.has(k)) into.set(k, m); } }
const wc = words.map(counts);
words.forEach(function (_, i) { addRing(wc[i]); });
for (let i = 0; i < words.length; i++) for (let j = i + 1; j < words.length; j++) { const m = unionMax(wc[i], wc[j]); if (size(m) <= 7) addRing(m); }
const rr = new Rng(24680);
for (let t = 0; t < 80000; t++) {
  const m = unionMax(unionMax(wc[rr.int(words.length)], wc[rr.int(words.length)]), wc[rr.int(words.length)]);
  if (size(m) <= 7) addRing(m);
}
console.log("rings", rings.size);

// ---------- the new levels: (letters in the ring, words in the crossword), two for each country ----------
const plan = [[5, 6], [6, 7], [5, 7], [6, 8], [6, 7], [7, 8], [6, 8], [7, 9]];
const NAMES = ["نسيم", "غدير", "سحاب", "قطاف", "شروق", "غروب", "ينبوع", "موسم"];
const ringList = [];
rings.forEach(function (m, key) {
  const cands = words.filter(function (w) { return within(w, m); });
  if (cands.length >= 6) ringList.push({ key: key, m: m, n: size(m), cands: cands });
});
console.log("rings with 6+ words", ringList.length);

const picked = [];
plan.forEach(function (p, pi) {
  const n = p[0], limit = p[1];
  const pool = ringList.filter(function (R) { return R.n === n && R.cands.length >= limit && !usedRing.has(R.key); });
  new Rng(991 + pi).shuffle(pool);
  let best = null;
  pool.slice(0, 1200).forEach(function (R) {
    for (let t = 0; t < 8; t++) {
      const rng = new Rng(hash(R.key) + t * 977 + pi);
      const longest = R.cands.reduce(function (a, w) { return w.length > a.length ? w : a; }, "");
      const l = layout(t % 2 ? R.cands[rng.int(R.cands.length)] : longest, R.cands, rng, limit);
      if (l.words.length !== limit) continue;
      const usedL = {}; l.words.forEach(function (w) { Array.from(w.w).forEach(function (c) { usedL[c] = 1; }); });
      if (!Object.keys(R.m).every(function (k) { return usedL[k]; })) continue;
      let rep = 0;
      l.words.forEach(function (w) { rep += usedWords[w.w] || 0; });
      const sc = l.crossings * 3 - l.w * l.h * 0.3 - rep * 5;
      if (!best || sc > best.sc) best = { sc: sc, R: R, l: l };
    }
  });
  if (!best) { console.log("no level for", p); return; }
  usedRing.add(best.R.key);
  best.l.words.forEach(function (w) { usedWords[w.w] = (usedWords[w.w] || 0) + 1; });
  picked.push({ base: best.R.key, n: best.R.n, layout: best.l, cands: best.R.cands, m: best.R.m });
});

// ---------- bonus words and output ----------
const BAD = /(.)\1\1/;
const extra = picked.map(function (r, i) {
  const m = r.m, placed = {};
  r.layout.words.forEach(function (w) { placed[w.w] = 1; });
  const accept = [];
  r.cands.forEach(function (w) { if (!placed[w] && accept.indexOf(w) < 0 && w.length >= 3 && w.length <= r.n && within(w, m) && !BAD.test(w)) accept.push(w); });
  accept.sort();
  const rng = new Rng(hash(r.base));
  const letters = Array.from(r.base);
  rng.shuffle(letters);
  const ws = r.layout.words.slice().sort(function (a, b) { return a.r - b.r || a.c - b.c; });
  return { name: NAMES[i % NAMES.length], letters: letters, w: r.layout.w, h: r.layout.h, words: ws, accept: accept };
});

// ---------- phase 2: Islamic wheels (only with --din) ----------
function readWords(file) {
  const set = new Set();
  fs.readFileSync(file, "utf8").split("\n").forEach(function (line) {
    if (line.trim()[0] === "#") return;
    line.split(/\s+/).forEach(function (w) {
      if (!w || /[ءؤئى]/.test(w)) return;
      const n = norm(w);
      if (/^[\u0627-\u064A]+$/.test(n) && n.length >= 3 && n.length <= 7) set.add(n);
    });
  });
  return Array.from(set).sort();
}
const extra2 = [];
const DIN = process.argv.indexOf("--din");
if (DIN > 0) {
  const plan2 = JSON.parse(fs.readFileSync(process.argv[DIN + 1], "utf8"));
  const din = readWords(path.join(__dirname, "lexicon-din.txt"));
  const dc = din.map(counts), rings2 = new Map();
  for (let i = 0; i < din.length; i++) {
    addRing(dc[i], rings2);
    for (let j = i + 1; j < din.length; j++) { const m = unionMax(dc[i], dc[j]); if (size(m) <= 7) addRing(m, rings2); }
  }
  const r2 = new Rng(97531);
  for (let t = 0; t < 200000; t++) {
    const m = unionMax(unionMax(dc[r2.int(din.length)], dc[r2.int(din.length)]), dc[r2.int(din.length)]);
    if (size(m) <= 7) addRing(m, rings2);
  }
  const ring2 = [];
  rings2.forEach(function (m, key) {
    const cands = din.filter(function (w) { return within(w, m); });
    if (cands.length >= 6) ring2.push({ key: key, m: m, n: size(m), cands: cands });
  });
  console.log("islamic rings with 6+ words", ring2.length);
  const allWords = Array.from(new Set(words.concat(din))).sort();
  plan2.forEach(function (p, pi) {
    const pool = ring2.filter(function (R) { return R.n === p.n && R.cands.length >= p.limit && !usedRing.has(R.key); });
    new Rng(7001 + pi).shuffle(pool);
    let best = null;
    pool.slice(0, 1500).forEach(function (R) {
      for (let t = 0; t < 8; t++) {
        const rng = new Rng(hash(R.key) + t * 977 + pi);
        const longest = R.cands.reduce(function (a, w) { return w.length > a.length ? w : a; }, "");
        const l = layout(t % 2 ? R.cands[rng.int(R.cands.length)] : longest, R.cands, rng, p.limit);
        if (l.words.length !== p.limit) continue;
        const usedL = {}; l.words.forEach(function (w) { Array.from(w.w).forEach(function (c) { usedL[c] = 1; }); });
        if (!Object.keys(R.m).every(function (k) { return usedL[k]; })) continue;
        let rep = 0;
        l.words.forEach(function (w) { rep += usedWords[w.w] || 0; });
        const sc = l.crossings * 3 - l.w * l.h * 0.3 - rep * 5;
        if (!best || sc > best.sc) best = { sc: sc, R: R, l: l };
      }
    });
    if (!best) { console.log("no Islamic wheel for", JSON.stringify(p)); process.exit(1); }
    usedRing.add(best.R.key);
    best.l.words.forEach(function (w) { usedWords[w.w] = (usedWords[w.w] || 0) + 1; });
    const m = best.R.m, placed = {};
    best.l.words.forEach(function (w) { placed[w.w] = 1; });
    const accept = [];
    allWords.forEach(function (w) { if (!placed[w] && w.length >= 3 && w.length <= best.R.n && within(w, m) && !BAD.test(w)) accept.push(w); });
    const letters = Array.from(best.R.key);
    new Rng(hash(best.R.key)).shuffle(letters);
    const ws = best.l.words.slice().sort(function (a, b) { return a.r - b.r || a.c - b.c; });
    extra2.push({ name: p.name, letters: letters, w: best.l.w, h: best.l.h, words: ws, accept: accept });
  });
  extra2.forEach(function (l, i) { console.log("din", i, l.name, l.letters.join(""), l.w + "x" + l.h, l.words.map(function (w) { return w.w; }).join(" ")); });
}

if (LIST) extra.forEach(function (l, i) { console.log(i, l.name, l.letters.join(" "), l.w + "x" + l.h, "words:", l.words.map(function (w) { return w.w; }).join(" "), "| accept(" + l.accept.length + "):", l.accept.join(" ")); });
fs.writeFileSync(FILE, JSON.stringify(base.concat(extra, extra2)));
console.log("written", base.length + extra.length + extra2.length, "word wheels (", extra.length + extra2.length, "new )");
