/*
 * ART (web only): SVG string builders and shared gradients. Nothing here is game logic.
 * For libGDX the same drawings are rasterised once (resvg or Inkscape) into texture atlases; see PORTING.md.
 */
var AL = window.AL = window.AL || {};
AL.Art = AL.Art || {};

(function () {
  const A = AL.Art, n1 = function (v) { return Math.round(v * 10) / 10; };
  A.INK = "#2b1a0f";
  A.K = ' stroke="#2b1a0f" stroke-width="1.6" stroke-linejoin="round"';
  A.R = function (x, y, w, h, fill, o) { return '<rect x="' + x + '" y="' + y + '" width="' + w + '" height="' + h + '" fill="' + fill + '"' + (o || "") + "/>"; };
  A.C = function (cx, cy, r, fill, o) { return '<circle cx="' + cx + '" cy="' + cy + '" r="' + r + '" fill="' + fill + '"' + (o || "") + "/>"; };
  A.E = function (cx, cy, rx, ry, fill, o) { return '<ellipse cx="' + cx + '" cy="' + cy + '" rx="' + rx + '" ry="' + ry + '" fill="' + fill + '"' + (o || "") + "/>"; };
  A.P = function (d, fill, o) { return '<path d="' + d + '" fill="' + fill + '"' + (o || "") + "/>"; };
  A.L = function (x1, y1, x2, y2, stroke, w, o) { return '<line x1="' + x1 + '" y1="' + y1 + '" x2="' + x2 + '" y2="' + y2 + '" stroke="' + stroke + '" stroke-width="' + w + '" stroke-linecap="round"' + (o || "") + "/>"; };
  A.G = function (inner, attrs) { return "<g" + (attrs ? " " + attrs : "") + ">" + inner + "</g>"; };

  /** Closed SVG path for a gear of radius r (teeth from AL.Geo). */
  A.gearPath = function (r) {
    return "M" + AL.Geo.gearPoints(r).map(function (p) { return n1(p.x) + " " + n1(p.y); }).join("L") + "Z";
  };

  /** Gradients and masks shared by the scene, the item icons and the puzzle sheets. */
  A.defs = function () {
    const stop = function (s) { return '<stop offset="' + s[0] + '" stop-color="' + s[1] + '"' + (s[2] != null ? ' stop-opacity="' + s[2] + '"' : "") + "/>"; };
    const lin = function (id, st, x1, y1, x2, y2) {
      return '<linearGradient id="' + id + '" x1="' + x1 + '" y1="' + y1 + '" x2="' + x2 + '" y2="' + y2 + '">' + st.map(stop).join("") + "</linearGradient>";
    };
    const rad = function (id, st, r) { return '<radialGradient id="' + id + '" cx=".5" cy=".5" r="' + (r || 0.5) + '">' + st.map(stop).join("") + "</radialGradient>"; };
    return [
      lin("gBrass", [[0, "#f8e0a0"], [0.45, "#cf9b33"], [1, "#7a5115"]], 0, 0, 1, 1),
      lin("gCopper", [[0, "#efb078"], [0.5, "#bb6a33"], [1, "#74381a"]], 0, 0, 1, 1),
      lin("gWood", [[0, "#a87445"], [1, "#6a4327"]], 0, 0, 0, 1),
      lin("gWoodD", [[0, "#5d3b22"], [1, "#35200f"]], 0, 0, 0, 1),
      lin("gWall", [[0, "#53392a"], [1, "#3b281b"]], 0, 0, 0, 1),
      lin("gFloor", [[0, "#3a2616"], [1, "#22150b"]], 0, 0, 0, 1),
      lin("gGlass", [[0, "#cdf7f1", 0.85], [1, "#4fb1a7", 0.6]], 0, 0, 1, 1),
      lin("gSteel", [[0, "#dde6ec"], [0.5, "#8a98a4"], [1, "#56626d"]], 0, 0, 1, 1),
      lin("gIron", [[0, "#5b6670"], [1, "#2e353c"]], 0, 0, 0, 1),
      lin("gFace", [[0, "#fff5d8"], [1, "#e2cf9f"]], 0, 0, 1, 1),
      lin("gMirror", [[0, "#f0f9ff"], [0.5, "#92b9d3"], [1, "#d9edf9"]], 0, 0, 1, 1),
      lin("gBook", [[0, "#35927a"], [1, "#1b5645"]], 0, 0, 1, 1),
      lin("gCush", [[0, "#cf5a47"], [1, "#8d2f27"]], 0, 0, 0, 1),
      lin("gSky", [[0, "#12163f"], [0.6, "#2d2b66"], [1, "#c26a58"]], 0, 0, 0, 1),
      lin("gBeam", [[0, "#fff1c8", 0.30], [1, "#fff1c8", 0]], 0, 0, 0, 1),
      rad("gSphere", [[0, "#fff0b8"], [0.45, "#d5a23d"], [1, "#6b4511"]], 0.6),
      rad("gGlow", [[0, "#ffd88a", 0.55], [1, "#ffd88a", 0]]),
      rad("gDoorGlow", [[0, "#fffbe6"], [0.55, "#ffe29a"], [1, "#f0b95a"]]),
      rad("gVig", [[0.55, "#000", 0], [1, "#000", 0.62]], 0.78),
      '<mask id="mCres"><rect x="640" y="150" width="140" height="120" fill="#000"/><circle cx="735" cy="200" r="19" fill="#fff"/><circle cx="743" cy="195" r="16" fill="#000"/></mask>'
    ].join("");
  };

  /** Hidden SVG that owns the defs, so every other inline SVG on the page can use url(#id). */
  A.mountDefs = function () {
    if (document.getElementById("alDefs")) return;
    const d = document.createElement("div");
    d.id = "alDefs";
    d.setAttribute("aria-hidden", "true");
    d.style.cssText = "position:absolute;width:0;height:0;overflow:hidden";
    d.innerHTML = '<svg width="0" height="0"><defs>' + A.defs() + "</defs></svg>";
    document.body.appendChild(d);
  };
})();
