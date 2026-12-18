/*
 * ART (web only): assembles the layers. Order: back, machine+door, lost things, foreground, light.
 * The foreground hides a little of a few things (crates, a sack, a rolled rug) and never touches the taps.
 */
var AL = window.AL = window.AL || {};
AL.Art = AL.Art || {};

(function () {
  const A = AL.Art, R = A.R, C = A.C, E = A.E, P = A.P, L = A.L;
  const S = ' stroke="#1a0e06" stroke-width="3" stroke-linejoin="round"';

  function front() {
    const rng = new AL.Rng(99);
    let s = "";
    // sack and crates at the bottom left
    s += P("M288 800 Q276 748 300 724 Q318 712 330 730 Q344 760 338 800Z", "#756f5c", S) + L(304, 738, 310, 790, "#4e4a3b", 2.2) + L(322, 742, 322, 792, "#4e4a3b", 2.2) +
      R(150, 728, 92, 72, "url(#gWood)", S) + L(150, 752, 242, 752, "#2a1a0f", 2.4) + L(150, 776, 242, 776, "#2a1a0f", 2.4) + L(196, 728, 196, 800, "#2a1a0f", 2.4) +
      R(112, 764, 66, 36, "#7b5a3a", S) + L(112, 782, 178, 782, "#2a1a0f", 2.2);
    // rolled rug at the bottom right
    s += R(1020, 732, 190, 52, "#8a3d34", ' rx="26"' + S) + L(1052, 736, 1052, 780, "#d9b46a", 4, ' opacity=".7"') + L(1100, 736, 1100, 780, "#d9b46a", 4, ' opacity=".7"') + L(1148, 736, 1148, 780, "#d9b46a", 4, ' opacity=".7"') +
      E(1040, 758, 14, 24, "#b2574b", S) + E(1040, 758, 7, 13, "#6d2a24");
    // light from the window, with dust drifting in it
    s += P("M612 300 L788 300 L1010 700 L420 700Z", "url(#gBeam)", ' class="beam"');
    for (let i = 0; i < 16; i++) {
      const t = rng.next(), x = 640 + t * 120 + (rng.next() - 0.5) * 240 * t, y = 320 + t * 360;
      s += C(x.toFixed(0), y.toFixed(0), (1 + rng.next() * 1.8).toFixed(1), "#fff6d8", ' class="mote" style="animation-delay:-' + (rng.next() * 8).toFixed(1) + "s;animation-duration:" + (6 + rng.next() * 6).toFixed(1) + 's"');
    }
    // the door's light when it opens
    s += P("M1219 640 H1371 L1400 800 H1190Z", "url(#gDoorGlow)", ' id="doorLight" opacity="0"');
    return s + R(0, 0, 1400, 800, "url(#gVig)");
  }

  /** @returns {{back:string, mid:string, items:string, front:string}} SVG fragments for the four layers */
  A.scene = function () {
    return {
      back: A.sceneBack(),
      mid: A.sceneMid(),
      items: AL.Data.ITEMS.map(A.itemInScene).join(""),
      front: front()
    };
  };
})();
