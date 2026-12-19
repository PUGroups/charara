/*
 * ART (web only): more lost things for the "lost things" levels. Same rules as items.js: centred on 0,0, inside +-46 units,
 * drawn with the shared gradients. Registered into AL.Art.drawings, so AL.Art.item({ id }) draws them everywhere (scene, tray, flight).
 * No characters: only objects.
 */
var AL = window.AL = window.AL || {};
AL.Art = AL.Art || {};

(function () {
  const A = AL.Art, R = A.R, C = A.C, E = A.E, P = A.P, L = A.L, G = A.G, K = A.K, INK = A.INK, D = A.drawings;
  const rim = function (w) { return ' fill="none" stroke="' + INK + '" stroke-width="' + w + '" stroke-linecap="round" stroke-linejoin="round"'; };
  const line = function (d, col, w, extra) { return P(d, "none", ' stroke="' + col + '" stroke-width="' + w + '" stroke-linecap="round" stroke-linejoin="round"' + (extra || "")); };
  /** a thick stroke with a lighter core: handles, frames, hoops */
  const tube = function (d, col, w) { return line(d, INK, w + 3.4) + line(d, col, w); };

  // two more gradients for the new things (A.defs is read when the page mounts, after this file ran)
  const baseDefs = A.defs;
  A.defs = function () {
    return baseDefs() +
      '<radialGradient id="gOcean" cx=".38" cy=".32" r=".75"><stop offset="0" stop-color="#8fd3ee"/><stop offset=".55" stop-color="#2f7fb8"/><stop offset="1" stop-color="#173f6e"/></radialGradient>' +
      '<linearGradient id="gClay" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#c8704a"/><stop offset=".5" stop-color="#e29468"/><stop offset="1" stop-color="#9a4a2c"/></linearGradient>';
  };

  // ---------- library ----------
  D.glasses = function () {
    return line("M-36 -2 L-45 -10", INK, 6.4) + line("M36 -2 L45 -10", INK, 6.4) + line("M-36 -2 L-45 -10", "#d4a23c", 3) + line("M36 -2 L45 -10", "#d4a23c", 3) +
      C(-20, 3, 16, "url(#gGlass)", ' stroke="' + INK + '" stroke-width="7"') + C(20, 3, 16, "url(#gGlass)", ' stroke="' + INK + '" stroke-width="7"') +
      C(-20, 3, 16, "none", ' stroke="#d4a23c" stroke-width="3.6"') + C(20, 3, 16, "none", ' stroke="#d4a23c" stroke-width="3.6"') +
      line("M-5 0 Q0 -8 5 0", INK, 6) + line("M-5 0 Q0 -8 5 0", "#d4a23c", 3) +
      line("M-30 -3 A12 12 0 0 1 -22 -9", "#fff", 2.4, ' opacity=".8"') + line("M10 -3 A12 12 0 0 1 18 -9", "#fff", 2.4, ' opacity=".8"');
  };
  D.pen = function () {
    return P("M-42 -5.5 Q-47 0 -42 5.5 H18 V-5.5Z", "#1f4f43", K) + R(-31, -6, 5, 12, "url(#gBrass)", K) + R(8, -6, 5, 12, "url(#gBrass)", K) +
      P("M-22 -5.5 V-12 Q-22 -14 -20 -14 H-4 V-12 H-18 V-5.5Z", "url(#gBrass)", K) +
      P("M18 -4.5 L29 -3 V3 L18 4.5Z", "url(#gBrass)", K) + P("M29 -3 L46 0 L29 3Z", "url(#gSteel)", K) + L(31, 0, 43, 0, INK, 1) + C(32, 0, 1.2, INK) +
      L(-38, -3, 4, -3, "#fff", 1.6, ' opacity=".4"');
  };
  D.candle = function () {
    return C(0, -22, 22, "url(#gGlow)") + E(0, 40, 28, 6.5, "url(#gBrass)", K) + P("M-11 38 Q-13 30 -7 28 H7 Q13 30 11 38Z", "url(#gBrass)", K) +
      tube("M-24 38 Q-42 36 -38 20 Q-36 14 -28 18", "#d4a23c", 2.6) +
      R(-8, -14, 16, 43, "#f3e6c0", K) + P("M-8 -14 Q-5 -8 -8 -3 V-14Z", "#fff6d8") + P("M8 -14 Q11 -6 8 2 V-14Z", "#e2cf9f") +
      L(0, -14, 0, -19, INK, 1.8) + P("M0 -42 Q-9 -29 0 -19 Q9 -29 0 -42Z", "#ffb23c", ' stroke="#e2751a" stroke-width="1"') + P("M0 -35 Q-3.4 -28 0 -23 Q3.4 -28 0 -35Z", "#fff2b8");
  };
  D.hourglass = function () {
    return R(-25, -45, 50, 8, "url(#gWood)", K) + R(-25, 37, 50, 8, "url(#gWood)", K) +
      P("M-17 -37 H17 Q17 -18 3 -3 Q17 12 17 37 H-17 Q-17 12 -3 -3 Q-17 -18 -17 -37Z", "url(#gGlass)", K) +
      P("M-12 -35 H12 Q11 -26 6 -19 H-6 Q-11 -26 -12 -35Z", "#e9c36a", ' opacity=".95"') + L(0, -8, 0, 16, "#e9c36a", 2) +
      P("M-14 35 Q-14 24 0 15 Q14 24 14 35Z", "#e9c36a") + L(-10, -30, -7, -14, "#fff", 2, ' opacity=".6"') +
      R(-24, -36, 5, 73, "url(#gWood)", K) + R(19, -36, 5, 73, "url(#gWood)", K);
  };
  D.globe = function () {
    return tube("M-33 -2 A33 33 0 0 0 30 24", "#d4a23c", 2.8) +
      R(-4, 28, 8, 11, "url(#gBrass)", K) + P("M-26 44 Q-24 36 0 36 Q24 36 26 44Z", "url(#gWoodD)", K) +
      C(0, -6, 30, "url(#gOcean)", K) +
      P("M-15 -25 Q-6 -32 3 -24 Q-2 -15 -8 -13 Q-15 -15 -15 -25Z", "#6aa957", ' stroke="#2c5a2a" stroke-width="1"') +
      P("M6 -5 Q18 -8 23 3 Q19 16 8 14 Q3 6 6 -5Z", "#6aa957", ' stroke="#2c5a2a" stroke-width="1"') +
      P("M-26 5 Q-19 1 -12 8 Q-14 17 -23 14Z", "#6aa957", ' stroke="#2c5a2a" stroke-width="1"') +
      line("M-20 -22 A26 26 0 0 1 -2 -32", "#fff", 2.6, ' opacity=".6"') + E(0, -6, 30, 8, "none", ' stroke="#d4a23c" stroke-width="2" opacity=".85"');
  };
  D.inkwell = function () {
    return P("M-27 41 Q-31 15 -18 7 H18 Q31 15 27 41Z", "url(#gGlass)", K) + P("M-25 39 Q-28 21 -17 14 H17 Q28 21 25 39Z", "#1d2a5a", ' opacity=".88"') +
      line("M-19 18 Q-22 28 -20 36", "#fff", 2.2, ' opacity=".5"') +
      R(-12, -1, 24, 9, "url(#gBrass)", K) + R(-9, -7, 18, 7, "url(#gBrass)", K) +
      P("M5 -6 Q18 -26 41 -44 Q37 -24 26 -12 Q16 -3 9 -4Z", "#f2e5c1", K) + L(8, -6, 38, -42, "#8a6f45", 1.4) + L(15, -8, 34, -24, "#d8c8a0", 1, ' opacity=".8"');
  };

  // ---------- courtyard ----------
  D.wateringcan = function () {
    return tube("M-16 -8 Q-6 -36 12 -8", "#bb6a33", 3.6) +
      P("M-26 -8 H21 L25 31 Q25 38 18 38 H-22 Q-29 38 -29 31Z", "url(#gCopper)", K) + E(-3, -8, 24, 5, "url(#gBrass)", K) + E(-3, -8, 19, 3, "#4a2a12") +
      P("M20 8 L39 -22 L44 -19 L26 17Z", "url(#gCopper)", K) + P("M36 -27 L49 -31 L51 -22 L43 -17Z", "url(#gBrass)", K) +
      tube("M-27 -2 Q-47 -8 -43 15 Q-41 28 -28 26", "#bb6a33", 3.6) + L(-20, 2, -17, 30, "#fff", 2.2, ' opacity=".35"');
  };
  D.lantern = function () {
    return C(0, -41, 5, "none", ' stroke="' + INK + '" stroke-width="3.4"') + P("M-19 -26 Q0 -50 19 -26Z", "url(#gBrass)", K) + R(-21, -28, 42, 6, "url(#gBrass)", K) +
      P("M-18 -22 H18 L24 28 H-24Z", "url(#gGlass)", K) + C(0, 4, 22, "url(#gGlow)") + P("M0 -8 Q-7 5 0 17 Q7 5 0 -8Z", "#ffb23c") + P("M0 -2 Q-3 5 0 11 Q3 5 0 -2Z", "#fff2b8") +
      L(-8, -22, -11, 28, "#d4a23c", 2.8) + L(8, -22, 11, 28, "#d4a23c", 2.8) +
      R(-27, 28, 54, 8, "url(#gBrass)", K) + P("M-19 36 H19 L13 45 H-13Z", "url(#gBrass)", K);
  };
  D.bucket = function () {
    return line("M-30 -22 Q0 -54 30 -22", INK, 6) + line("M-30 -22 Q0 -54 30 -22", "#9aa6b0", 2.6) +
      P("M-30 -22 H30 L23 38 Q0 45 -23 38Z", "url(#gSteel)", K) + E(0, -22, 30, 6.5, "#6b7782", K) + E(0, -22, 24, 4, "#222b32") +
      L(-26, -2, 26, -2, "#56626d", 2) + L(-24, 20, 24, 20, "#56626d", 2) + L(-21, -17, -16, 35, "#fff", 2.4, ' opacity=".5"');
  };
  D.shears = function () {
    return L(5, 0, -37, -21, INK, 10) + L(5, 0, -37, 21, INK, 10) + L(5, 0, -37, -21, "#c4513f", 6.4) + L(5, 0, -37, 21, "#c4513f", 6.4) +
      C(-40, -24, 6.5, "none", ' stroke="#c4513f" stroke-width="4"') + C(-40, 24, 6.5, "none", ' stroke="#c4513f" stroke-width="4"') +
      P("M4 -3 L47 -13 L47 -8 L9 3Z", "url(#gSteel)", K) + P("M4 3 L47 13 L47 8 L9 -3Z", "url(#gSteel)", K) + C(6, 0, 3.6, "#2e353c", K);
  };
  D.pot = function () {
    return P("M-6 -4 Q-11 -22 -23 -31 Q-8 -29 -2 -13 Q0 -35 4 -45 Q13 -31 6 -4Z", "#4f9a52", K) + P("M3 -5 Q15 -22 31 -22 Q23 -6 7 0Z", "#6bb868", K) + P("M-4 -8 Q-18 -10 -30 -2 Q-18 4 -4 0Z", "#5aa95b", K) +
      R(-28, -4, 56, 11, "url(#gClay)", ' rx="3"' + K) + P("M-23 7 H23 L17 43 Q0 47 -17 43Z", "url(#gClay)", K) + L(-12, 12, -9, 37, "#f1b793", 2.4, ' opacity=".6"');
  };
  D.basket = function () {
    let w = "";
    [-20, -8, 4, 16, 28].forEach(function (x) { w += L(x, -8, x * 0.8, 36, "#7a5126", 1.6, ' opacity=".8"'); });
    return tube("M-29 -9 Q0 -58 29 -9", "#c9944f", 3.4) + P("M-35 -10 H35 L27 37 Q0 43 -27 37Z", "#b98242", K) + w +
      L(-31, 2, 31, 2, "#7a5126", 1.8) + L(-29, 14, 29, 14, "#7a5126", 1.8) + L(-27, 26, 27, 26, "#7a5126", 1.8) + E(0, -10, 35, 5, "#d6a45f", K);
  };
  D.padlock = function () {
    return line("M-14 -4 V-19 A14 14 0 0 1 14 -19 V-4", INK, 10) + line("M-14 -4 V-19 A14 14 0 0 1 14 -19 V-4", "url(#gSteel)", 6) +
      R(-26, -6, 52, 42, "url(#gBrass)", ' rx="8"' + K) + C(0, 12, 6.5, INK) + P("M-2.8 15 H2.8 L4.2 27 H-4.2Z", INK) + L(-20, 0, 14, 0, "#fff3c4", 2, ' opacity=".7"');
  };

  // ---------- kitchen ----------
  D.teapot = function () {
    return P("M-29 9 Q-31 -21 0 -21 Q31 -21 29 9 Q29 31 0 33 Q-29 31 -29 9Z", "url(#gSteel)", K) + L(-27, 7, 27, 7, "#d4a23c", 3) +
      P("M-18 -21 Q0 -38 18 -21Z", "url(#gSteel)", K) + C(0, -40, 4.6, "url(#gBrass)", K) +
      P("M25 5 Q45 3 47 -22 L41 -27 Q40 -9 23 -7Z", "url(#gSteel)", K) +
      tube("M-27 -9 Q-49 -9 -47 10 Q-45 25 -27 22", "#9a6b3c", 3.6) + R(-19, 32, 38, 6, "url(#gBrass)", K) + L(-21, -8, -17, 24, "#fff", 2.4, ' opacity=".5"');
  };
  D.cup = function () {
    return E(0, 39, 37, 7.5, "#f6f1e2", K) + E(0, 39, 24, 4.2, "#ddd5bf") +
      tube("M22 2 Q41 0 39 15 Q37 26 20 24", "#fbf7ea", 3.2) +
      P("M-22 -7 H22 Q22 33 0 36 Q-22 33 -22 -7Z", "#fbf7ea", K) + E(0, -7, 22, 5, "#fbf7ea", K) + E(0, -7, 18, 3.4, "#5b3517") +
      L(-17, 6, 17, 6, "#2a5fa8", 3.2) + L(-15, 14, 15, 14, "#2a5fa8", 1.6) +
      line("M-6 -14 Q-12 -24 -6 -32", "#fff", 2.4, ' opacity=".65"') + line("M6 -14 Q0 -24 6 -35", "#fff", 2.4, ' opacity=".65"');
  };
  D.plate = function () {
    let d = "";
    for (let i = 0; i < 8; i++) { const a = i * Math.PI / 4; d += C((22 * Math.cos(a)).toFixed(1), (4 + 17 * Math.sin(a)).toFixed(1), 2.2, "#2a5fa8"); }
    return E(0, 4, 44, 36, "#fbf7ea", K) + E(0, 4, 36, 29, "none", ' stroke="#2a5fa8" stroke-width="3"') + E(0, 4, 26, 20, "#f0eadb", ' stroke="#2a5fa8" stroke-width="1.6"') +
      d + C(0, 4, 7, "#c4513f", ' stroke="#8d2f27" stroke-width="1.4"') + line("M-30 -12 A36 29 0 0 1 -8 -26", "#fff", 3, ' opacity=".8"');
  };
  D.spoon = function () {
    return P("M-14 -3.4 L43 -5 Q47 0 43 5 L-14 3.4Z", "url(#gWood)", K) + E(-29, 0, 17, 12.5, "url(#gWood)", K) + E(-29, 0, 12, 8, "#7a4f2e") +
      L(-8, -1.2, 38, -2.4, "#e0b27a", 1.6, ' opacity=".7"') + line("M-37 -4 Q-30 -7 -23 -4", "#d9a56d", 1.6, ' opacity=".6"');
  };
  D.mortar = function () {
    return P("M-34 -10 H34 Q37 24 18 34 H-18 Q-37 24 -34 -10Z", "url(#gBrass)", K) + E(0, -10, 34, 7, "url(#gBrass)", K) + E(0, -10, 28, 4.6, "#5b3d10") +
      P("M8 -10 L24 -42 Q30 -47 35 -41 Q35 -36 29 -32 L15 -6Z", "#d8ccb0", K) +
      P("M-34 -10 Q-30 -4 -20 -4", "none", ' stroke="#fff" stroke-width="0"') + R(-17, 34, 34, 8, "url(#gBrass)", K) + line("M-27 -2 Q-29 14 -17 24", "#fff3c4", 2.4, ' opacity=".6"');
  };
  D.scale = function () {
    return G(R(-4, -30, 8, 72, "url(#gBrass)", K) + R(-21, 40, 42, 8, "url(#gWoodD)", K) + C(0, -35, 5.6, "url(#gBrass)", K) +
      P("M-42 -29 Q0 -41 42 -29 L42 -24 Q0 -36 -42 -24Z", "url(#gBrass)", K) +
      L(-40, -26, -48, 2, INK, 1.4) + L(-40, -26, -30, 2, INK, 1.4) + L(40, -26, 30, 2, INK, 1.4) + L(40, -26, 48, 2, INK, 1.4) +
      P("M-53 2 Q-39 15 -25 2Z", "url(#gBrass)", K) + P("M25 2 Q39 15 53 2Z", "url(#gBrass)", K) + C(-39, -1, 4, "#c4513f", K), 'transform="scale(.88)"');
  };

  // ---------- roof ----------
  D.telescope = function () {
    return L(0, 2, -22, 46, INK, 6.4) + L(0, 2, 22, 46, INK, 6.4) + L(0, 2, 0, 46, INK, 6.4) + L(0, 2, -22, 46, "#8a5a33", 3) + L(0, 2, 22, 46, "#8a5a33", 3) + L(0, 2, 0, 46, "#8a5a33", 3) +
      G(R(-47, -9, 38, 18, "url(#gBrass)", K) + R(-11, -7, 32, 14, "url(#gCopper)", K) + R(19, -5, 24, 10, "url(#gBrass)", K) + R(-48, -11, 6, 22, "#2e353c", K) + R(-9, -10, 4, 20, "#7a5115", K) + R(18, -8, 4, 16, "#7a5115", K) +
        L(-40, -4, 12, -4, "#fff", 1.6, ' opacity=".45"'), 'transform="translate(2 -14) rotate(-26)"');
  };
  D.crescent = function () {
    return P("M19.74 -34.8 A40 40 0 1 0 27.7 28.86 A33 33 0 1 1 19.74 -34.8Z", "url(#gBrass)", K) +
      P("M31 -14 L33.6 -6.2 L41.8 -6.2 L35.2 -1.4 L37.7 6.4 L31 1.6 L24.3 6.4 L26.8 -1.4 L20.2 -6.2 L28.4 -6.2Z", "#fff3c4", ' stroke="#8a6320" stroke-width="1"') +
      line("M-30 -18 Q-26 -28 -16 -32", "#fff", 2.4, ' opacity=".6"');
  };
  D.compass = function () {
    let t = "";
    for (let i = 0; i < 8; i++) { const a = i * Math.PI / 4, r1 = i % 2 ? 26 : 23, r2 = 29; t += L((r1 * Math.sin(a)).toFixed(1), (-r1 * Math.cos(a)).toFixed(1), (r2 * Math.sin(a)).toFixed(1), (-r2 * Math.cos(a)).toFixed(1), INK, i % 2 ? 1.2 : 2.2); }
    return C(0, -43, 4.4, "none", ' stroke="#7a5115" stroke-width="3"') + C(0, 2, 40, "url(#gBrass)", K) + C(0, 2, 33, "url(#gFace)", K) +
      G(t, 'transform="translate(0 2)"') + P("M0 -22 L6 2 H-6Z", "#b02f25", K) + P("M0 26 L6 2 H-6Z", "#ece4cc", K) + C(0, 2, 3.2, INK) +
      line("M-24 -8 A27 27 0 0 1 -8 -26", "#fff", 3, ' opacity=".6"');
  };
  D.map = function () {
    return P("M-41 -26 Q-20 -34 0 -26 T41 -26 V28 Q20 36 0 28 T-41 28Z", "#e8d5a1", K) + R(-45, -30, 8, 62, "#cdb98a", ' rx="3"' + K) + R(37, -30, 8, 62, "#cdb98a", ' rx="3"' + K) +
      P("M-29 -12 Q-20 -22 -10 -16 Q-13 -8 -24 -4Z", "#9bb87a", ' stroke="#5d7a46" stroke-width="1"') + P("M8 6 Q18 -2 26 8 Q20 18 10 16Z", "#9bb87a", ' stroke="#5d7a46" stroke-width="1"') +
      line("M-26 14 Q-12 -10 2 8 T24 -12", "#b02f25", 2, ' stroke-dasharray="4 3"') + L(23, -20, 33, -10, "#b02f25", 3) + L(33, -20, 23, -10, "#b02f25", 3);
  };
})();
