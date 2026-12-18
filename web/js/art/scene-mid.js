/*
 * ART (web only): the old machine, the pipe that carries its power, and the arched door.
 * Ids used by the view: machine, lampM, needle, pipeOn, lampD, doorGlow, doorLeaf, ld0..ld7 (one dot per wheel letter).
 */
var AL = window.AL = window.AL || {};
AL.Art = AL.Art || {};

(function () {
  const A = AL.Art, R = A.R, C = A.C, P = A.P, L = A.L, G = A.G;
  const S = ' stroke="#1a0e06" stroke-width="3" stroke-linejoin="round"';
  const PIPE = "M1060 330 V150 H1295 V196";
  const ARCH = "M1205 640 V350 C1205 292 1250 242 1295 206 C1340 242 1385 292 1385 350 V640Z";
  const LEAF = "M1219 640 V352 C1219 300 1258 256 1295 224 C1332 256 1371 300 1371 352 V640Z";

  function dummyGear(x, y, r, dir) {
    return G(G(P(A.gearPath(r), "url(#gBrass)", ' stroke="#2b1a0f" stroke-width="1.4"') + C(0, 0, r * 0.28, "#10151a"), 'class="mg" style="--d:' + dir + '"'), 'transform="translate(' + x + " " + y + ')"');
  }

  function machine() {
    let s = R(950, 324, 220, 26, "url(#gIron)", S) + R(960, 346, 200, 296, "url(#gIron)", S);
    [[972, 358], [1148, 358], [972, 628], [1148, 628]].forEach(function (p) { s += C(p[0], p[1], 3.4, "#9aa7b2", ' stroke="#1a0e06" stroke-width="1"'); });
    s += C(1118, 382, 18, "url(#gFace)", S) + L(1118, 382, 1108, 370, "#b02f25", 2.4, ' id="needle" style="transform-origin:1118px 382px"') + C(1118, 382, 2.6, "#1a0e06");
    s += C(1000, 382, 9, "#4a3a22", S + ' id="lampM"');
    s += C(1060, 448, 66, "#0d1114", S) + C(1060, 448, 58, "#161e25") +
      G(dummyGear(1040, 458, 30, 1) + dummyGear(1092, 436, 22, -1) + dummyGear(1078, 480, 16, 1), 'id="mgears"') +
      P("M1012 420 A58 58 0 0 1 1062 392", "none", ' stroke="#fff" stroke-width="4" stroke-linecap="round" opacity=".22"');
    s += R(990, 536, 140, 82, "#10161b", S);
    [[1014, 576], [1060, 556], [1106, 576]].forEach(function (p) { s += C(p[0], p[1], 15, "none", ' stroke="#3b4752" stroke-width="2.4" stroke-dasharray="4 4"') + C(p[0], p[1], 4, "#d4a23c"); });
    s += L(1146, 604, 1176, 568, "#7f93a3", 6) + C(1176, 568, 8, "url(#gSphere)", S) + C(1146, 604, 9, "url(#gIron)", S);
    return G(s, 'id="machine"');
  }

  function door() {
    let dots = "";
    for (let i = 0; i < 8; i++) {
      const a = -Math.PI / 2 + i * Math.PI / 4;
      dots += C((1295 + 19 * Math.cos(a)).toFixed(1), (484 + 19 * Math.sin(a)).toFixed(1), 3.6, "#4a3a22", ' id="ld' + i + '"');
    }
    const planks = [1245, 1270, 1295, 1320, 1345].map(function (x) { return L(x, 230, x, 640, "#2a1a0f", 2.4, ' opacity=".6"'); }).join("");
    const leaf = '<clipPath id="cLeaf"><path d="' + LEAF + '"/></clipPath>' + P(LEAF, "url(#gWood)", S) + G(planks, 'clip-path="url(#cLeaf)"') +
      R(1219, 410, 152, 14, "url(#gIron)", S) + R(1219, 548, 152, 14, "url(#gIron)", S) +
      [1232, 1262, 1328, 1358].map(function (x) { return C(x, 417, 2.4, "#9aa7b2") + C(x, 555, 2.4, "#9aa7b2"); }).join("") +
      C(1295, 484, 36, "url(#gBrass)", S) + C(1295, 484, 29, "#241709") + dots + C(1295, 484, 5, "#0d0803") + R(1293, 484, 4, 12, "#0d0803");
    return P(ARCH, "url(#gWoodD)", S) + P(LEAF, "url(#gDoorGlow)", ' id="doorGlow" opacity="0"') +
      G(G(G(leaf, 'transform="translate(-1219 0)"'), 'id="doorLeaf" class="leaf"'), 'transform="translate(1219 0)"') +
      R(1190, 636, 210, 14, "#2a1a0f", S);
  }

  function pipe() {
    return P(PIPE, "none", ' stroke="#1a0e06" stroke-width="16" stroke-linejoin="round"') + P(PIPE, "none", ' stroke="#b98b3a" stroke-width="10" stroke-linejoin="round"') +
      P(PIPE, "none", ' stroke="#f6dc94" stroke-width="3" stroke-linejoin="round" opacity=".55" transform="translate(-2 0)"') +
      R(1048, 322, 24, 14, "url(#gBrass)", S) + C(1060, 150, 11, "url(#gBrass)", S) + C(1295, 150, 11, "url(#gBrass)", S) +
      P(PIPE, "none", ' id="pipeOn" class="pipeOn" stroke="#fff1b0" stroke-width="5" stroke-linecap="round" stroke-linejoin="round" stroke-dasharray="14 24"') +
      C(1295, 196, 11, "#4a3a22", S + ' id="lampD"');
  }

  A.sceneMid = function () { return pipe() + machine() + door(); };
})();
