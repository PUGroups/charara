/*
 * ART (web only): one drawing per lost thing, centred on 0,0 and fitting inside +-46 units.
 * AL.Art.item(it) returns an SVG fragment; the scene and the tray icons both use it.
 */
var AL = window.AL = window.AL || {};
AL.Art = AL.Art || {};

(function () {
  const A = AL.Art, R = A.R, C = A.C, E = A.E, P = A.P, L = A.L, G = A.G, K = A.K, INK = A.INK;

  const draw = {
    key: function () {
      return '<circle cx="-27" cy="0" r="12" fill="none" stroke="' + INK + '" stroke-width="10.5"/>' +
        '<circle cx="-27" cy="0" r="12" fill="none" stroke="#d4a23c" stroke-width="7"/>' +
        R(-17, -3.8, 57, 7.6, "url(#gBrass)", K) + R(23, 3.8, 7, 11, "url(#gBrass)", K) + R(33, 3.8, 6, 8, "url(#gBrass)", K) +
        L(-12, -1.4, 30, -1.4, "#fff3c4", 1.3, ' opacity=".75"') + L(-34, -9, -24, -12, "#fff3c4", 1.4, ' opacity=".8"');
    },
    chair: function () {
      return R(-25, -45, 7, 54, "url(#gWood)", K) + R(18, -45, 7, 54, "url(#gWood)", K) + R(-25, -47, 50, 8, "url(#gWood)", K) +
        R(-18, -33, 36, 5, "url(#gWood)", K) + R(-18, -22, 36, 5, "url(#gWood)", K) + R(-18, -11, 36, 5, "url(#gWood)", K) +
        R(-30, 5, 60, 8, "url(#gCush)", K) + R(-27, 13, 54, 5, "url(#gWood)", K) +
        R(-26, 18, 7, 27, "url(#gWood)", K) + R(19, 18, 7, 27, "url(#gWood)", K) + R(-19, 32, 38, 4, "url(#gWood)", K) +
        L(-26, 7, 26, 7, "#f1a090", 1.2, ' opacity=".6"');
    },
    lamp: function () {
      return P("M-19 45 H19 L15 34 H-15Z", "url(#gBrass)", K) + R(-4.5, 20, 9, 15, "url(#gBrass)", K) +
        E(0, 12, 21, 13, "url(#gBrass)", K) + R(-11, -5, 22, 8, "url(#gBrass)", K) +
        P("M-11 -5 Q-20 -24 -10 -42 H10 Q20 -24 11 -5Z", "url(#gGlass)", K) +
        P("M0 -36 Q-7 -23 0 -11 Q7 -23 0 -36Z", "#ffb23c", ' stroke="#e2751a" stroke-width="1"') +
        P("M0 -29 Q-3 -22 0 -16 Q3 -22 0 -29Z", "#fff2b8") + L(-8, -34, -11, -16, "#fff", 1.6, ' opacity=".55"');
    },
    clock: function () {
      let t = "", i, a;
      for (i = 0; i < 12; i++) {
        a = i * Math.PI / 6;
        t += L((27 * Math.sin(a)).toFixed(1), (-27 * Math.cos(a)).toFixed(1), (i % 3 ? 23.5 : 21) * Math.sin(a), -(i % 3 ? 23.5 : 21) * Math.cos(a), INK, i % 3 ? 1.2 : 2.2);
      }
      return C(0, -41, 5, "none", ' stroke="' + INK + '" stroke-width="3"') + C(0, 3, 40, "url(#gBrass)", K) + C(0, 3, 33, "url(#gFace)", K) +
        G(t, 'transform="translate(0 3)"') +
        G(L(0, 0, 0, -16, INK, 3.2) + L(0, 0, 12, 7, INK, 2.4) + C(0, 0, 3, "#b02f25"), 'transform="translate(0 3) rotate(-25)"') +
        P("M-26 -10 A33 33 0 0 1 -6 -30", "none", ' stroke="#fff" stroke-width="3" stroke-linecap="round" opacity=".6"');
    },
    mirror: function () {
      return P("M-5.5 14 L5.5 14 L4 44 Q0 48 -4 44Z", "url(#gBrass)", K) + C(0, -14, 29, "url(#gBrass)", K) + C(0, -14, 23.5, "url(#gMirror)", ' stroke="#6a4a14" stroke-width="1.4"') +
        P("M-17 -22 L-3 -36 L3 -36 L-14 -18Z", "#fff", ' opacity=".7"') + P("M4 -4 L12 -14 L14 -12 L7 -2Z", "#fff", ' opacity=".5"') +
        C(-20, 4, 2.4, "#fff3c4") + C(20, 4, 2.4, "#fff3c4") + C(0, 14, 3, "#fff3c4");
    },
    knob: function () {
      return C(0, 0, 33, "url(#gBrass)", K) + C(0, 0, 27, "none", ' stroke="#7a5115" stroke-width="1.2"') +
        C(0, 0, 21, "#4a3010", ' opacity=".35"') + C(0, 0, 19, "url(#gSphere)", K) + C(-6, -7, 5.5, "#fff7d2", ' opacity=".8"') +
        C(-24, -24, 2.6, "#5b3d10") + C(24, 24, 2.6, "#5b3d10");
    },
    book: function () {
      return R(-37, -28, 74, 56, "url(#gBook)", K) + R(-37, -28, 12, 56, "#143f33", K) + R(-34, 28, 70, 7, "#f2e5c1", K) +
        L(-34, 31, 36, 31, "#cdbb8c", 1) + R(-12, -22, 44, 44, "none", ' stroke="#e8c36a" stroke-width="2"') +
        P("M10 -14 L14 -4 L24 -4 L16 3 L19 13 L10 7 L1 13 L4 3 L-4 -4 L6 -4Z", "#e8c36a", ' stroke="#8a6320" stroke-width="1"') +
        L(-31, -14, -31, 14, "#e8c36a", 1.6) + P("M22 28 H30 V45 L26 40 L22 45Z", "#c4513f", K);
    },
    dallah: function () {
      return P("M13 4 Q38 -2 42 -30 Q45 -36 49 -32 Q49 -2 24 17Z", "url(#gCopper)", K) +
        P("M-26 41 Q-35 18 -13 -2 L13 -2 Q35 18 26 41Z", "url(#gCopper)", K) + P("M-9 -2 L-6 -23 H6 L9 -2Z", "url(#gBrass)", K) +
        E(0, -25, 10, 4.5, "url(#gBrass)", K) + C(0, -33, 4, "url(#gBrass)", K) + R(-21, 41, 42, 5, "url(#gBrass)", K) +
        P("M-22 8 Q-45 12 -41 32 Q-39 38 -31 36", "none", ' stroke="' + INK + '" stroke-width="6.5" stroke-linecap="round"') +
        P("M-22 8 Q-45 12 -41 32 Q-39 38 -31 36", "none", ' stroke="#d4a23c" stroke-width="3.6" stroke-linecap="round"') +
        P("M-20 14 Q-24 26 -18 36", "none", ' stroke="#fff3c4" stroke-width="2.2" stroke-linecap="round" opacity=".6"') +
        L(-14, 6, 14, 6, "#74381a", 1.4) + L(-17, 16, 17, 16, "#74381a", 1.4);
    },
    gear: function (r) {
      const hole = r * 0.3;
      return '<path d="' + A.gearPath(r) + " M" + hole + " 0 A" + hole + " " + hole + " 0 1 0 " + -hole + " 0 A" + hole + " " + hole + ' 0 1 0 ' + hole + ' 0Z" fill="url(#gSteel)" fill-rule="evenodd"' + K + "/>" +
        C(0, 0, r * 0.62, "none", ' stroke="#3b4752" stroke-width="1.2" opacity=".7"') + C(0, 0, hole + 3, "none", ' stroke="#fff" stroke-width="1.4" opacity=".45"') +
        P("M" + -r * 0.55 + " " + -r * 0.35 + " A" + r * 0.65 + " " + r * 0.65 + " 0 0 1 " + -r * 0.1 + " " + -r * 0.62, "none", ' stroke="#fff" stroke-width="2.2" stroke-linecap="round" opacity=".55"');
    }
  };

  /** The drawings by id: hidden-items.js adds the things of the "lost things" levels here. */
  A.drawings = draw;
  /** @param it an entry of AL.Data.ITEMS (or {id}) @returns {string} SVG fragment at 0,0 */
  A.item = function (it) { return it.kind === "gear" ? draw.gear(it.r) : draw[it.id](); };
  /** Fragment at its scene position (used by the scene layer). */
  A.itemInScene = function (it) {
    return '<g id="it-' + it.id + '" transform="translate(' + it.x + " " + it.y + ") rotate(" + it.rot + ") scale(" + it.s + ')"><g class="thing">' + A.item(it) + "</g></g>";
  };
})();
