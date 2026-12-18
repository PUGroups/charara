/*
 * ART (web only): the attic room itself, drawn back to front. Scene units: 1400 x 800, y down.
 * No characters anywhere: only the room, its furniture and clutter.
 */
var AL = window.AL = window.AL || {};
AL.Art = AL.Art || {};

(function () {
  const A = AL.Art, R = A.R, C = A.C, E = A.E, P = A.P, L = A.L, G = A.G;
  const S = ' stroke="#1a0e06" stroke-width="3" stroke-linejoin="round"';
  const JAR = ["#7b5a3a", "#5e7a6b", "#8a6a2f", "#6a4a5a", "#4f6a86", "#8f5a3c"];

  /** Jars, boxes, bottles and book stacks standing on a plank whose top is at y, between x0 and x1. */
  function stuff(rng, x0, x1, y) {
    let out = "", x = x0;
    while (x < x1 - 22) {
      const w = Math.min(22 + rng.int(24), x1 - x), h = 26 + rng.int(36), c = JAR[rng.int(JAR.length)], t = rng.int(5);
      if (t === 0) out += R(x, y - h, w, h, c, ' rx="7"' + S) + R(x + 3, y - h - 7, w - 6, 8, "#3a2616", S) + R(x + 3, y - h * 0.62, w - 6, h * 0.25, "#d9c79a", ' opacity=".75"');
      else if (t === 1) out += R(x, y - h * 0.8, w, h * 0.8, c, S) + R(x, y - h * 0.5, w, 5, "#2a1a0f", ' opacity=".7"');
      else if (t === 2) out += P("M" + (x + w * 0.3) + " " + y + " V" + (y - h * 0.55) + " L" + (x + w * 0.42) + " " + (y - h * 0.7) + " V" + (y - h - 8) + " H" + (x + w * 0.58) + " V" + (y - h * 0.7) + " L" + (x + w * 0.7) + " " + (y - h * 0.55) + " V" + y + "Z", c, S);
      else if (t === 3) out += R(x - 3, y - 10, w + 8, 10, c, S) + R(x, y - 20, w + 4, 10, JAR[(rng.int(5) + 1) % JAR.length], S) + R(x + 2, y - 29, w, 9, "#c9b98a", S);
      else out += E(x + w / 2, y - h * 0.4, w / 2, h * 0.4, c, S) + R(x + w * 0.3, y - h * 0.85, w * 0.4, h * 0.2, c, S);
      x += w + 5 + rng.int(8);
    }
    return out;
  }

  function wardrobe() {
    let s = R(44, 262, 212, 370, "url(#gWood)", S) + R(34, 234, 232, 32, "url(#gWoodD)", S) + R(40, 628, 220, 16, "#2a1a0f", S) +
      R(52, 640, 22, 10, "#1a0e06") + R(226, 640, 22, 10, "#1a0e06");
    [54, 154].forEach(function (x) {
      s += R(x, 276, 92, 344, "#7a4f2e", S) + R(x + 12, 292, 68, 130, "none", ' stroke="#4a2f1b" stroke-width="3"') + R(x + 12, 436, 68, 170, "none", ' stroke="#4a2f1b" stroke-width="3"');
    });
    return s + C(138, 452, 7.5, "url(#gSphere)", S) + C(162, 452, 7.5, "url(#gSphere)", S) + L(48, 270, 48, 624, "#fff", 2, ' opacity=".08"');
  }

  function shelf(rng) {
    let s = R(300, 372, 340, 280, "#160c05", ' opacity=".6"') + R(300, 360, 14, 292, "url(#gWood)", S) + R(626, 360, 14, 292, "url(#gWood)", S);
    [380, 490, 600].forEach(function (y) { s += R(296, y, 348, 12, "url(#gWood)", S); });
    return s + stuff(rng, 322, 540, 380) + stuff(rng, 322, 414, 490) + stuff(rng, 522, 620, 490) + stuff(rng, 322, 480, 600) + stuff(rng, 566, 622, 600);
  }

  function trunk() {
    return R(690, 574, 210, 70, "url(#gWood)", S) + P("M684 580 Q690 546 795 542 Q900 546 906 580Z", "url(#gWoodD)", S) +
      R(716, 544, 14, 100, "#2f353b", S) + R(860, 544, 14, 100, "#2f353b", S) + R(684, 592, 222, 10, "#2f353b", S) +
      R(777, 580, 36, 34, "url(#gBrass)", S) + C(795, 594, 5, "#2b1a0f") + R(793, 596, 4, 12, "#2b1a0f");
  }

  function windowArt() {
    const x = 700, y = 235, rng = new AL.Rng(77);
    let s = '<clipPath id="cWin"><circle cx="' + x + '" cy="' + y + '" r="92"/></clipPath>' + C(x, y, 108, "url(#gWoodD)", S) + C(x, y, 92, "url(#gSky)");
    for (let i = 0; i < 22; i++) {
      const a = rng.next() * 6.283, d = Math.sqrt(rng.next()) * 84;
      s += C((x + d * Math.cos(a)).toFixed(1), (y - 10 + d * Math.sin(a) * 0.75).toFixed(1), (0.7 + rng.next() * 1.3).toFixed(1), "#fff", ' opacity="' + (0.5 + rng.next() * 0.5).toFixed(2) + '"');
    }
    s += R(640, 150, 140, 120, "#f6e9b8", ' mask="url(#mCres)"');
    s += G(R(606, 292, 34, 60, "#1b1738") + P("M644 304 V286 Q644 264 666 264 Q688 264 688 286 V304Z", "#1b1738") + L(666, 264, 666, 250, "#1b1738", 3) +
      R(698, 246, 9, 100, "#1b1738") + P("M696 246 L702.5 230 L709 246Z", "#1b1738") + R(716, 290, 42, 60, "#1b1738") +
      P("M760 300 V286 Q760 270 774 270 Q788 270 788 286 V300Z", "#1b1738") + R(790, 300, 40, 50, "#1b1738") +
      C(630, 318, 2, "#ffcf6b") + C(730, 320, 2, "#ffcf6b") + C(808, 322, 2, "#ffcf6b"), 'clip-path="url(#cWin)"');
    return s + L(x - 92, y, x + 92, y, "#2a180c", 6) + L(x, y - 92, x, y + 92, "#2a180c", 6) + C(x, y, 92, "none", ' stroke="#140a04" stroke-width="4"') +
      P("M628 190 A92 92 0 0 1 700 144", "none", ' stroke="#fff" stroke-width="3" stroke-linecap="round" opacity=".25"');
  }

  function decor() {
    return L(480, 54, 480, 118, "#6b5532", 3) + C(480, 160, 100, "url(#gGlow)") + P("M458 130 L480 112 L502 130Z", "#2a2018", S) +
      P("M460 130 H500 L495 184 H465Z", "#2a2018", S) + R(468, 138, 24, 38, "#ffcf6b", ' opacity=".95"') + L(480, 138, 480, 176, "#2a2018", 2) + C(480, 108, 5, "none", ' stroke="#2a2018" stroke-width="3"') +
      R(350, 100, 92, 92, "url(#gWoodD)", S) + R(360, 110, 72, 72, "#d9c79a", S) +
      G(R(-20, -20, 40, 40, "none", ' stroke="#6b4426" stroke-width="3"') + R(-20, -20, 40, 40, "none", ' stroke="#6b4426" stroke-width="3" transform="rotate(45)"') + C(0, 0, 7, "#6b4426"), 'transform="translate(396 146)"') +
      R(968, 160, 74, 90, "url(#gWoodD)", S) + R(976, 168, 58, 74, "#cdb98a", S) + P("M976 232 L996 206 L1012 222 L1024 210 L1034 232Z", "#8a6f45") + C(1018, 190, 8, "#e9c36a");
  }

  /** @returns {string} everything behind the items */
  A.sceneBack = function () {
    const rng = new AL.Rng(4242);
    let s = R(0, 0, 1400, 652, "url(#gWall)");
    for (let i = 0; i < 20; i++) s += R(i * 70, 0, 70, 652, "#000", ' opacity="' + (0.03 + rng.next() * 0.12).toFixed(2) + '"') + L(i * 70, 0, i * 70, 652, "#1c1008", 2.4, ' opacity=".55"');
    for (let i = 0; i < 16; i++) s += E((30 + rng.next() * 1340).toFixed(0), (90 + rng.next() * 500).toFixed(0), (5 + rng.next() * 5).toFixed(1), (8 + rng.next() * 8).toFixed(1), "#24150a", ' opacity=".35"');
    s += R(0, 652, 1400, 148, "url(#gFloor)");
    for (let i = -7; i <= 7; i++) s += L(700 + i * 34, 652, 700 + i * 190, 800, "#120a04", 2.2, ' opacity=".7"');
    [690, 732, 780].forEach(function (y) { s += L(0, y, 1400, y, "#120a04", 1.6, ' opacity=".35"'); });
    s += R(0, 628, 1400, 26, "#2a1a0f") + L(0, 630, 1400, 630, "#6b4426", 2, ' opacity=".6"');
    s += R(0, 0, 1400, 54, "url(#gWoodD)") + L(0, 54, 1400, 54, "#1a0e06", 3) + P("M0 54 L0 214 L176 54Z", "#3d2615", S) + P("M1400 54 L1400 214 L1224 54Z", "#3d2615", S) +
      R(0, 0, 28, 652, "url(#gWoodD)") + R(1372, 0, 28, 652, "url(#gWoodD)");
    return s + windowArt() + decor() + wardrobe() + shelf(rng) + trunk();
  };
})();
