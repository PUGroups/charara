/* Dev tool (Node): derives the gear board and proves the answer is unique.
 * Run: node tools/board-search.js   (prints the spec to paste into js/data/board.js) */
const fs = require("fs"), vm = require("vm"), path = require("path");
globalThis.window = globalThis;
for (const f of ["util", "geo", "gears"]) vm.runInThisContext(fs.readFileSync(path.join(__dirname, "../js/core/" + f + ".js"), "utf8"), { filename: f });

const W = 400, H = 260, rad = d => d * Math.PI / 180;
const chain = [{ r: 28, deg: -34 }, { r: 20, deg: 30 }, { r: 38, deg: -30 }], lastDeg = 26, radii = [20, 28, 38];

// 1) trial build at the origin to measure the layout, then centre it on the board
const trial = AL.Gears.build({ src: { x: 0, y: 0, r: 34 }, dst: { r: 34 }, chain, lastDeg, radii, decoys: [] });
const discs = [trial.src, trial.dst, ...trial.pegs.map((p, i) => ({ x: p.x, y: p.y, r: chain[i].r }))];
const x0 = Math.min(...discs.map(d => d.x - d.r - 4)), x1 = Math.max(...discs.map(d => d.x + d.r + 4));
const y0 = Math.min(...discs.map(d => d.y - d.r - 4)), y1 = Math.max(...discs.map(d => d.y + d.r + 4));
const sx = Math.round((W - (x1 - x0)) / 2 - x0), sy = Math.round((H - (y1 - y0)) / 2 - y0);
console.log("extent", x1 - x0, y1 - y0, "src at", sx, sy);

function make(decoys) { return AL.Gears.build({ src: { x: sx, y: sy, r: 34 }, dst: { r: 34 }, chain, lastDeg, radii, decoys }); }

// 2) every way to put the three gears on pegs (or leave them out); count the ones that power the target cleanly
function solutions(b) {
  const n = b.pegs.length, found = [];
  function rec(k, placed) {
    if (k === radii.length) { if (AL.Gears.evaluate(b, placed).solved) found.push(placed.slice()); return; }
    rec(k + 1, placed);                                   // gear k stays in the tray
    for (let p = 0; p < n; p++) if (!placed[p]) { placed[p] = radii[k]; rec(k + 1, placed); placed[p] = 0; }
  }
  rec(0, new Array(n).fill(0));
  return found;
}

// 3) deterministic decoy search: two "trap" pegs that mesh with a source/target but go nowhere, two plain ones
const rng = new AL.Rng(20261218);
let best = null;
for (let attempt = 0; attempt < 4000 && !best; attempt++) {
  const base = make([]), S = base.src, T = base.dst, decoys = [];
  const ok = (p, minD) => p.x > 24 && p.x < W - 24 && p.y > 24 && p.y < H - 24 &&
    base.pegs.concat(decoys).every(q => Math.hypot(q.x - p.x, q.y - p.y) >= minD) &&
    Math.hypot(S.x - p.x, S.y - p.y) >= 48 && Math.hypot(T.x - p.x, T.y - p.y) >= 48;
  const traps = [[S, radii[(rng.int(3))]], [T, radii[rng.int(3)]], [S, radii[rng.int(3)]]];
  for (const [c, r] of traps) {
    for (let k = 0; k < 30; k++) {
      const a = rad(rng.int(360)), d = c.r + r, p = { x: Math.round(c.x + d * Math.cos(a)), y: Math.round(c.y + d * Math.sin(a)) };
      if (ok(p, 30)) { decoys.push(p); break; }
    }
  }
  for (let k = 0; k < 60 && decoys.length < 5; k++) {
    const p = { x: 24 + rng.int(W - 48), y: 24 + rng.int(H - 48) };
    if (ok(p, 34)) decoys.push(p);
  }
  if (decoys.length < 5) continue;
  const b = make(decoys), sol = solutions(b);
  if (sol.length === 1 && sol[0].slice(0, 3).join() === chain.map(c => c.r).join()) best = { decoys, b };
}
if (!best) { console.log("no board found"); process.exit(1); }
console.log(JSON.stringify({ src: best.b.src, dst: best.b.dst, pegs: best.b.pegs, solution: best.b.solution, decoys: best.decoys }));
