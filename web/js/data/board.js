/*
 * DATA: the gear board (generated and proven unique by tools/board-search.js, re-checked in tests/core.test.js).
 * Board units are pixels in a 400 x 260 frame. y grows downward.
 * pegs[0..2] hold the answer (solution[i] = gear radius that belongs there); the rest are decoys.
 */
var AL = window.AL = window.AL || {};
AL.Data = AL.Data || {};

AL.Data.BOARD = {
  w: 400, h: 260,
  src: { x: 96, y: 152, r: 34 },
  dst: { x: 303.9, y: 143.9, r: 34 },
  pegs: [
    { x: 147.4, y: 117.3 }, { x: 189, y: 141.3 }, { x: 239.2, y: 112.3 },
    { x: 104, y: 90 }, { x: 365, y: 156 }, { x: 63, y: 195 }, { x: 34, y: 230 }, { x: 205, y: 218 }
  ],
  radii: [20, 28, 38],
  solution: [28, 20, 38]
};
