// node tools/calibrate-match.js [runs]  -> win rate of a greedy bot per level (a human with a little foresight does better)
const load = require("../tests/load.js");
load(["core/util", "core/match", "data/match-levels"]);
const AL = global.AL || window.AL;
const runs = +process.argv[2] || 40;
AL.Data.MATCH.forEach(function (cfg, i) {
  const bad = AL.Match.validate(cfg);
  if (bad && bad.length) { console.log(i, cfg.name, "INVALID", bad); return; }
  let wins = 0, stars = [0, 0, 0, 0], movesLeft = 0;
  for (let n = 0; n < runs; n++) {
    const s = AL.Match.create(Object.assign({}, cfg, { seed: 1000 + n * 37 + i }));
    let guard = 0;
    while (!s.over && guard++ < 200) { const h = AL.Match.hint(s); if (!h) break; AL.Match.swap(s, h[0], h[1]); }
    if (s.over === "win") { wins++; movesLeft += s.moves; }
    stars[AL.Match.stars(s)]++;
  }
  console.log(String(i).padStart(2), cfg.name.padEnd(14), "win", String(Math.round(100 * wins / runs)).padStart(3) + "%", "stars 1/2/3:", stars[1], stars[2], stars[3], "avg moves left", wins ? (movesLeft / wins).toFixed(1) : "-", "of", cfg.moves);
});
