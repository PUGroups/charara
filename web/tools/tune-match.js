// node tools/tune-match.js [runs] [from] [to]
// For each level: the smallest move count at which the greedy bot (no foresight about refills) wins at least `target`:
// 75% on the early levels down to 55% on the last (a person plans a little better, and may ask for hints).
const load = require("../tests/load.js");
load(["core/util", "core/match", "data/match-levels"]);
const AL = global.AL;
const runs = +process.argv[2] || 36, from = +(process.argv[3] || 0), to = +(process.argv[4] || 99);
const N = AL.Data.MATCH.length;
function rate(cfg, moves, i) {
  let w = 0;
  for (let n = 0; n < runs; n++) {
    const s = AL.Match.create(Object.assign({}, cfg, { moves: moves, seed: 5000 + n * 53 + i }));
    let g = 0;
    while (!s.over && g++ < 200) { const h = AL.Match.hint(s); if (!h) break; AL.Match.swap(s, h[0], h[1]); }
    if (s.over === "win") w++;
  }
  return w / runs;
}
AL.Data.MATCH.forEach(function (cfg, i) {
  if (i < from || i > to) return;
  const target = 0.75 - 0.2 * i / (N - 1);
  let lo = 6, hi = 60;
  while (hi - lo > 2) {
    const mid = Math.round((lo + hi) / 2 / 2) * 2;
    if (mid <= lo || mid >= hi) break;
    if (rate(cfg, mid, i) >= target) hi = mid; else lo = mid;
  }
  console.log(String(i).padStart(2), cfg.name.padEnd(14), "now", String(cfg.moves).padStart(2), "| target", Math.round(target * 100) + "%", "reached at", hi, "| suggest", hi + 2);
});
