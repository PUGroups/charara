/*
 * CORE: gear puzzle. Pure geometry and a solver.
 * Kotlin: data class Disc(x, y, r), data class Board(src, dst, pegs, radii, solution),
 *         fun evaluate(board: Board, placed: IntArray): GearResult
 * Units are board pixels (360 x 260). y grows downward, flip it for libGDX.
 */
var AL = window.AL = window.AL || {};

AL.Gears = {
  TOL: 2.5,

  /** Builds peg positions from a solution chain so a valid answer always exists. */
  build(spec) {
    const rad = d => d * Math.PI / 180, r1 = v => Math.round(v * 10) / 10;
    let x = spec.src.x, y = spec.src.y, pr = spec.src.r;
    const pegs = [], solution = [];
    for (const c of spec.chain) {
      const d = pr + c.r;
      x += d * Math.cos(rad(c.deg));
      y += d * Math.sin(rad(c.deg));
      pegs.push({ x: r1(x), y: r1(y) });
      solution.push(c.r);
      pr = c.r;
    }
    const d = pr + spec.dst.r;
    const dst = { x: r1(x + d * Math.cos(rad(spec.lastDeg))), y: r1(y + d * Math.sin(rad(spec.lastDeg))), r: spec.dst.r };
    for (const p of spec.decoys) pegs.push({ x: p.x, y: p.y });
    return { src: { x: spec.src.x, y: spec.src.y, r: spec.src.r }, dst, pegs, radii: spec.radii.slice(), solution };
  },

  /**
   * @param board result of build()
   * @param placed radius per peg, 0 when empty
   * @returns {{solved:boolean,dstPowered:boolean,jam:boolean[],powered:boolean[],depth:number[]}}
   */
  evaluate(board, placed) {
    const T = AL.Gears.TOL, n = board.pegs.length;
    const nodes = [
      { x: board.src.x, y: board.src.y, r: board.src.r, peg: -1 },
      { x: board.dst.x, y: board.dst.y, r: board.dst.r, peg: -2 }
    ];
    for (let i = 0; i < n; i++) if (placed[i] > 0) nodes.push({ x: board.pegs[i].x, y: board.pegs[i].y, r: placed[i], peg: i });
    const m = nodes.length, jam = new Array(m).fill(false), adj = [];
    for (let i = 0; i < m; i++) adj.push([]);
    for (let i = 0; i < m; i++) {
      for (let j = i + 1; j < m; j++) {
        const d = Math.hypot(nodes[i].x - nodes[j].x, nodes[i].y - nodes[j].y), s = nodes[i].r + nodes[j].r;
        if (d < s - T) { jam[i] = true; jam[j] = true; }
        else if (Math.abs(d - s) <= T) { adj[i].push(j); adj[j].push(i); }
      }
    }
    const depth = new Array(m).fill(-1);
    depth[0] = 0;
    const queue = [0];
    while (queue.length) {
      const u = queue.shift();
      for (const v of adj[u]) if (depth[v] < 0 && !jam[v]) { depth[v] = depth[u] + 1; queue.push(v); }
    }
    const jamP = new Array(n).fill(false), powP = new Array(n).fill(false), depP = new Array(n).fill(-1);
    nodes.forEach((nd, k) => {
      if (nd.peg >= 0) { jamP[nd.peg] = jam[k]; powP[nd.peg] = depth[k] >= 0; depP[nd.peg] = depth[k]; }
    });
    return { solved: depth[1] >= 0 && !jam.some(Boolean), dstPowered: depth[1] >= 0, dstDepth: depth[1], jam: jamP, powered: powP, depth: depP };
  }
};
