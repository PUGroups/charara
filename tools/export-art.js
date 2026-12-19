/*
 * Renders the web game's SVG art to PNG files with a real browser (Playwright + Chromium), one file per sprite.
 * The Kotlin game loads these PNGs (tools/pack-atlas.py packs the small ones into one texture atlas).
 *
 *   node tools/export-art.js /tmp/art        (needs: npm i playwright; a Chromium)
 *
 * Output names: gem*, sp*, icon_*, item_*, gear_*, hs_<scene>_back|front[_0|_1], at_*.
 */
const fs = require("fs"), path = require("path");
let chromium;
try { chromium = require("playwright").chromium; } catch (e) { chromium = require("/opt/npm-tools/node_modules/playwright").chromium; }

const ROOT = path.join(__dirname, "..");
const OUT = path.resolve(process.argv[2] || "/tmp/art");
fs.mkdirSync(OUT, { recursive: true });

const SCRIPTS = ["core/util", "core/geo", "core/gears", "core/wheel", "core/lock", "core/store", "core/campaign", "core/match", "core/words", "core/quiz", "core/hidden",
  "data/items", "data/board", "data/riddles", "data/furn", "data/rooms", "data/match-levels", "data/words-data", "data/quiz-data", "data/hidden-data", "data/levels",
  "core/game", "art/kit", "art/items", "art/hidden-items", "art/hidden-scenes", "art/scene-back", "art/scene-mid", "art/scene", "art/gems"];

(async function () {
  const browser = await chromium.launch();
  const page = await browser.newPage({ viewport: { width: 2400, height: 1400 }, deviceScaleFactor: 1 });
  await page.setContent("<!doctype html><html><body style='margin:0;background:transparent'></body></html>");
  for (const s of SCRIPTS) await page.addScriptTag({ path: path.join(ROOT, "web", "js", s + ".js") });
  await page.evaluate(function () { AL.Art.mountDefs(); AL.Gems.mount(); });

  const manifest = {};
  /** Draws one svg (given as markup) at w x h pixels and saves clip areas of it. */
  async function shot(name, svgMarkup, w, h, clips) {
    await page.evaluate(function (a) {
      let host = document.getElementById("host");
      if (!host) { host = document.createElement("div"); host.id = "host"; host.style.cssText = "position:absolute;left:0;top:0;line-height:0"; document.body.appendChild(host); }
      host.innerHTML = a.svg;
    }, { svg: svgMarkup });
    const list = clips || [{ n: name, x: 0, y: 0, w: w, h: h }];
    for (const c of list) {
      await page.screenshot({ path: path.join(OUT, c.n + ".png"), clip: { x: c.x, y: c.y, width: c.w, height: c.h }, omitBackground: true });
      manifest[c.n] = { w: c.w, h: c.h };
    }
  }
  const svgOf = function (vb, w, h, inner) { return '<svg xmlns="http://www.w3.org/2000/svg" viewBox="' + vb + '" width="' + w + '" height="' + h + '">' + inner + "</svg>"; };

  // ---------- match-3 pieces: 48 x 48 units at 128 px ----------
  const G = 128;
  for (let i = 0; i < 6; i++) await shot("gem" + i, svgOf("0 0 48 48", G, G, '<use href="#gem' + i + '"/>'), G, G);
  for (const s of ["H", "V", "B"]) await shot("sp" + s, svgOf("0 0 48 48", G, G, '<use href="#sp' + s + '"/>'), G, G);
  await shot("gemW", svgOf("0 0 48 48", G, G, '<use href="#gemW"/>'), G, G);
  await shot("gemL", svgOf("0 0 48 48", G, G, '<use href="#gemL"/>'), G, G);
  await shot("jelly", svgOf("0 0 48 48", G, G, '<use href="#jelly"/>'), G, G);
  await shot("starG", svgOf("0 0 48 48", G, G, '<use href="#starG"/>'), G, G);

  // ---------- icons (white, tinted in the game) ----------
  const icons = await page.evaluate(function () { return AL.UI ? AL.UI.P : null; });
  const P = icons || {};
  P.search = "M15.5 14h-.79l-.28-.27A6.47 6.47 0 0 0 16 9.5 6.5 6.5 0 1 0 9.5 16c1.61 0 3.09-.59 4.23-1.57l.27.28v.79l5 4.99L20.49 19l-4.99-5zm-6 0C7.01 14 5 11.99 5 9.5S7.01 5 9.5 5 14 7.01 14 9.5 11.99 14 9.5 14z";
  P.house = "M12 3L2 12h3v8h5v-6h4v6h5v-8h3z";
  const uiPaths = fs.readFileSync(path.join(ROOT, "web/js/view/ui.js"), "utf8");
  const re = /^\s{4}(\w+): "([^"]+)"/gm; let m;
  while ((m = re.exec(uiPaths))) P[m[1]] = m[2];
  const I = 96;
  for (const k of Object.keys(P)) await shot("icon_" + k, svgOf("0 0 24 24", I, I, '<path d="' + P[k] + '" fill="#fff"/>'), I, I);

  // ---------- the lost things: 100 x 100 units (-50..50) at 192 px ----------
  const ids = await page.evaluate(function () { return Object.keys(AL.Art.drawings).filter(function (k) { return k !== "gear"; }); });
  const T = 192;
  for (const id of ids) {
    const inner = await page.evaluate(function (id) { return AL.Art.item({ id: id }); }, id);
    await shot("item_" + id, svgOf("-50 -50 100 100", T, T, inner), T, T);
  }
  // silhouettes are made in the game (the same image drawn black)

  // ---------- gears: radius r plus teeth, 4 px per unit ----------
  for (const r of [16, 20, 22, 28, 30, 34, 38]) {
    const half = r + 9, px = Math.ceil(half * 2 * 4);
    const inner = await page.evaluate(function (r) { return AL.Art.item({ kind: "gear", r: r }); }, r);
    await shot("gear_" + r, svgOf(-half + " " + -half + " " + half * 2 + " " + half * 2, px, px, inner), px, px);
    manifest["gear_" + r].half = half;
  }
  // brass gears of the machine (drawn spinning)
  for (const r of [16, 22, 30]) {
    const half = r + 9, px = Math.ceil(half * 2 * 4);
    const inner = await page.evaluate(function (r) {
      const A = AL.Art;
      return A.P(A.gearPath(r), "url(#gBrass)", ' stroke="#2b1a0f" stroke-width="1.4"') + A.C(0, 0, r * 0.28, "#10151a");
    }, r);
    await shot("mgear_" + r, svgOf(-half + " " + -half + " " + half * 2 + " " + half * 2, px, px, inner), px, px);
    manifest["mgear_" + r].half = half;
  }

  // ---------- the four rooms of the lost-things levels: 700 x 900 at 1.5x ----------
  const hs = await page.evaluate(function () {
    return Object.keys(AL.Data.HIDDEN).map(function (k) {
      const d = AL.Data.HIDDEN[k], a = AL.Art.hiddenScene(d);
      return { key: k, theme: d.theme, w: d.w, h: d.h, back: a.back, front: a.front };
    });
  });
  const HS = 1.5;
  for (const s of hs) {
    const w = Math.round(s.w * HS), h = Math.round(s.h * HS);
    await shot("hs_" + s.theme + "_back", svgOf("0 0 " + s.w + " " + s.h, w, h, s.back), w, h);
    await shot("hs_" + s.theme + "_front", svgOf("0 0 " + s.w + " " + s.h, w, h, s.front), w, h);
  }

  // ---------- the attic: 1400 x 800 at 1.5x, cut into two halves ----------
  const sc = await page.evaluate(function () {
    const s = AL.Art.scene();
    return { back: s.back, mid: s.mid, front: s.front };
  });
  const AS = 1.5, AW = 2100, AH = 1200, VB = "0 0 1400 800";
  const halves = function (n) { return [{ n: n + "_0", x: 0, y: 0, w: AW / 2, h: AH }, { n: n + "_1", x: AW / 2, y: 0, w: AW / 2, h: AH }]; };
  await shot("at_back", svgOf(VB, AW, AH, sc.back), AW, AH, halves("at_back"));
  // the front layer without its vignette (the game draws that itself)
  const front = sc.front.replace(/<rect x="0" y="0" width="1400" height="800" fill="url\(#gVig\)"\/>$/, "");
  await shot("at_front", svgOf(VB, AW, AH, front), AW, AH, halves("at_front"));
  // machine, pipe and door: the moving parts are hidden here and drawn by the game
  const mid = await page.evaluate(function () {
    const wrap = document.createElement("div");
    wrap.innerHTML = '<svg xmlns="http://www.w3.org/2000/svg">' + AL.Art.sceneMid() + "</svg>";
    const q = function (s) { return wrap.querySelector(s); };
    ["#mgears", "#needle", "#pipeOn", "#doorLeaf", "#doorGlow", "#lampM", "#lampD"].forEach(function (s) { const e = q(s); if (e) e.remove(); });
    for (let i = 0; i < 8; i++) { const e = q("#ld" + i); if (e) e.remove(); }
    return wrap.firstChild.innerHTML;
  });
  await shot("at_mid", svgOf(VB, AW, AH, mid), AW, AH, [{ n: "at_mid", x: Math.round(900 * AS), y: Math.round(100 * AS), w: Math.round(560 * AS), h: Math.round(580 * AS) }]);
  manifest.at_mid.sceneX = 900; manifest.at_mid.sceneY = 100;
  // the door leaf alone (the game swings it)
  const leaf = await page.evaluate(function () {
    const wrap = document.createElement("div");
    wrap.innerHTML = '<svg xmlns="http://www.w3.org/2000/svg">' + AL.Art.sceneMid() + "</svg>";
    return wrap.querySelector("#doorLeaf").outerHTML;
  });
  // the leaf sits under translate(1219 0): paint it in scene coordinates
  await shot("at_leaf", svgOf(VB, AW, AH, '<g transform="translate(1219 0)">' + leaf.replace(/^<g /, "<g ") + "</g>"), AW, AH,
    [{ n: "at_leaf", x: Math.round(1210 * AS), y: Math.round(210 * AS), w: Math.round(170 * AS), h: Math.round(440 * AS) }]);
  manifest.at_leaf.sceneX = 1210; manifest.at_leaf.sceneY = 210;

  fs.writeFileSync(path.join(OUT, "manifest.json"), JSON.stringify(manifest, null, 1));
  console.log("wrote", Object.keys(manifest).length, "images to", OUT);
  await browser.close();
})().catch(function (e) { console.error(e); process.exit(1); });
