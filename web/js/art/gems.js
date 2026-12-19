/*
 * ART (web only): the match-3 pieces. Each colour has its own SHAPE too (diamond, orb, hexagon, star, cushion, triangle),
 * so the board reads without colour vision. Symbols are defined once; every tile only <use>s them.
 * Kotlin: the same shapes as Pixmap/Texture regions (or ShapeRenderer polygons).
 */
var AL = window.AL = window.AL || {};

AL.Gems = (function () {
  const COL = [
    ["#ffa294", "#e2463b", "#8c1b17"], // ruby
    ["#a6d4ff", "#3a84e6", "#17408f"], // sapphire
    ["#a4f2c4", "#2eb56a", "#0f6a3a"], // emerald
    ["#ffeaa2", "#f2b630", "#a56a08"], // topaz
    ["#e0bcff", "#9a5ce6", "#52259a"], // amethyst
    ["#aaf6ef", "#22c4bd", "#0b6f6c"]  // aqua
  ];
  const NAMES = ["ياقوت", "زفير", "زمرد", "توباز", "جمشت", "فيروز"];

  function star(cx, cy, R, r, n) {
    let d = "";
    for (let i = 0; i < n * 2; i++) {
      const a = -Math.PI / 2 + i * Math.PI / n, rr = i % 2 ? r : R;
      d += (i ? "L" : "M") + (cx + rr * Math.cos(a)).toFixed(1) + " " + (cy + rr * Math.sin(a)).toFixed(1);
    }
    return d + "Z";
  }

  const SHAPES = [
    // 0 diamond
    { d: "M24 3L44 17L24 45L4 17Z", facet: "M4 17H44M24 3L15 17L24 45M24 3L33 17L24 45", gx: 15, gy: 12 },
    // 1 orb
    { d: "M24 4a20 20 0 1 0 .01 0Z", facet: "M24 12a12 12 0 1 0 .01 0Z", gx: 16, gy: 14 },
    // 2 hexagon
    { d: "M14 5H34L45 24L34 43H14L3 24Z", facet: "M17 12H31L38 24L31 36H17L10 24ZM14 5L17 12M34 5L31 12M45 24L38 24M3 24L10 24", gx: 15, gy: 12 },
    // 3 star
    { d: star(24, 25, 22, 10.5, 5), facet: "M24 25L24 3M24 25L45 18M24 25L38 43M24 25L10 43M24 25L3 18", gx: 18, gy: 17 },
    // 4 cushion
    { d: "M15 4H33Q44 4 44 15V33Q44 44 33 44H15Q4 44 4 33V15Q4 4 15 4Z", facet: "M14 14H34V34H14ZM4 4L14 14M44 4L34 14M4 44L14 34M44 44L34 34", gx: 14, gy: 13 },
    // 5 triangle
    { d: "M24 4Q27 4 29 8L44 37Q46 43 40 43H8Q2 43 4 37L19 8Q21 4 24 4Z", facet: "M24 14L36 38H12ZM24 4L24 14M4 43L12 38M44 43L36 38", gx: 19, gy: 20 }
  ];

  function defs() {
    let g = "", sym = "";
    COL.forEach(function (c, i) {
      g += '<linearGradient id="gg' + i + '" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="' + c[0] + '"/><stop offset=".5" stop-color="' + c[1] + '"/><stop offset="1" stop-color="' + c[2] + '"/></linearGradient>';
      const sh = SHAPES[i];
      sym += '<symbol id="gem' + i + '" viewBox="0 0 48 48"><path d="' + sh.d + '" fill="url(#gg' + i + ')" stroke="' + c[2] + '" stroke-width="2" stroke-linejoin="round"/>' +
        '<path d="' + sh.facet + '" fill="none" stroke="#fff" stroke-opacity=".34" stroke-width="1.4" stroke-linejoin="round"/>' +
        '<ellipse cx="' + sh.gx + '" cy="' + sh.gy + '" rx="6.5" ry="3.4" fill="#fff" fill-opacity=".55" transform="rotate(-32 ' + sh.gx + " " + sh.gy + ')"/></symbol>';
    });
    // special overlays
    sym += '<symbol id="spH" viewBox="0 0 48 48"><rect x="2" y="18" width="44" height="12" rx="6" fill="#140d08" fill-opacity=".62"/>' +
      '<path d="M7 24L15 18.5V29.5ZM41 24L33 18.5V29.5Z" fill="#fff"/><path d="M16 24H32" stroke="#fff" stroke-width="3" stroke-linecap="round"/></symbol>';
    sym += '<symbol id="spV" viewBox="0 0 48 48"><rect x="18" y="2" width="12" height="44" rx="6" fill="#140d08" fill-opacity=".62"/>' +
      '<path d="M24 7L18.5 15H29.5ZM24 41L18.5 33H29.5Z" fill="#fff"/><path d="M24 16V32" stroke="#fff" stroke-width="3" stroke-linecap="round"/></symbol>';
    sym += '<symbol id="spB" viewBox="0 0 48 48"><circle cx="24" cy="24" r="17" fill="#140d08" fill-opacity=".55"/><circle cx="24" cy="24" r="17" fill="none" stroke="#fff" stroke-width="3"/>' +
      '<path d="' + star(24, 24, 15, 6, 8) + '" fill="#fff"/></symbol>';
    // colour bomb: a dark orb ringed with every colour
    let dots = "";
    COL.forEach(function (c, i) { const a = i * Math.PI / 3; dots += '<circle cx="' + (24 + 17 * Math.cos(a)).toFixed(1) + '" cy="' + (24 + 17 * Math.sin(a)).toFixed(1) + '" r="4.6" fill="' + c[1] + '" stroke="#fff" stroke-width="1.2"/>'; });
    g += '<radialGradient id="ggw" cx=".38" cy=".32" r=".8"><stop offset="0" stop-color="#8b6bd6"/><stop offset=".55" stop-color="#2c1a55"/><stop offset="1" stop-color="#0d0720"/></radialGradient>';
    sym += '<symbol id="gemW" viewBox="0 0 48 48"><circle cx="24" cy="24" r="21" fill="url(#ggw)" stroke="#f6dc94" stroke-width="2"/>' + dots +
      '<path d="' + star(24, 24, 9, 3.4, 4) + '" fill="#fff6c9"/><ellipse cx="16" cy="13" rx="6" ry="3" fill="#fff" fill-opacity=".5" transform="rotate(-32 16 13)"/></symbol>';
    // lantern that must be lowered to the floor
    g += '<linearGradient id="ggl" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fff2b0"/><stop offset=".5" stop-color="#ffb43c"/><stop offset="1" stop-color="#d9631a"/></linearGradient>';
    sym += '<symbol id="gemL" viewBox="0 0 48 48"><path d="M17 11Q17 3 24 3Q31 3 31 11" fill="none" stroke="#c8952e" stroke-width="3" stroke-linecap="round"/>' +
      '<path d="M15 11H33L36 16V34L33 40H15L12 34V16Z" fill="url(#ggl)" stroke="#7a4a12" stroke-width="2" stroke-linejoin="round"/>' +
      '<path d="M24 11V40M12 22H36M12 29H36" stroke="#7a4a12" stroke-opacity=".55" stroke-width="1.6"/>' +
      '<rect x="13" y="8" width="22" height="5" rx="2.5" fill="#c8952e" stroke="#7a4a12" stroke-width="1.4"/><rect x="13" y="39" width="22" height="5" rx="2.5" fill="#c8952e" stroke="#7a4a12" stroke-width="1.4"/>' +
      '<ellipse cx="19" cy="21" rx="3" ry="6" fill="#fff" fill-opacity=".5"/></symbol>';
    // jelly (goal icon) and star
    sym += '<symbol id="jelly" viewBox="0 0 48 48"><rect x="5" y="5" width="38" height="38" rx="11" fill="#ff9ec8" fill-opacity=".85" stroke="#ffd0e6" stroke-width="3"/><ellipse cx="17" cy="15" rx="7" ry="3.4" fill="#fff" fill-opacity=".55" transform="rotate(-30 17 15)"/></symbol>';
    sym += '<symbol id="starG" viewBox="0 0 48 48"><path d="' + star(24, 25, 22, 10, 5) + '" fill="#f2c14e" stroke="#a56a08" stroke-width="2" stroke-linejoin="round"/></symbol>';
    return '<svg width="0" height="0" style="position:absolute" aria-hidden="true"><defs>' + g + "</defs>" + sym + "</svg>";
  }

  let mounted = false;
  /** Markup of one tile: k colour (>=0), WILD (-1), DROP (-2); sp = 0|"h"|"v"|"b"|"c". */
  function tile(k, sp) {
    let body;
    if (k === -2) body = '<use href="#gemL"/>';
    else if (k === -1 || sp === "c") body = '<use href="#gemW"/>';
    else {
      body = '<use href="#gem' + k + '"/>';
      if (sp === "h") body += '<use href="#spH"/>'; else if (sp === "v") body += '<use href="#spV"/>'; else if (sp === "b") body += '<use href="#spB"/>';
    }
    return '<svg viewBox="0 0 48 48" aria-hidden="true">' + body + "</svg>";
  }

  return {
    COL: COL, NAMES: NAMES,
    mount: function () { if (mounted) return; mounted = true; const d = document.createElement("div"); d.innerHTML = defs(); document.body.appendChild(d.firstChild); },
    tile: tile,
    /** Small icon by name: "jelly", "star", "lantern", or a colour index. */
    icon: function (what) {
      const id = what === "jelly" ? "jelly" : what === "star" ? "starG" : what === "lantern" ? "gemL" : "gem" + what;
      return '<svg viewBox="0 0 48 48" aria-hidden="true"><use href="#' + id + '"/></svg>';
    },
    cssColor: function (k) { return (COL[k] || COL[0])[1]; }
  };
})();
