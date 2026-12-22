/*
 * DATA (portable): the rooms of a palace. Six rooms, ten places each; every place has three to six looks to choose from.
 * A place costs stars once; changing its look afterwards is free (see Store.buy). Four rooms open as the player gets on in the country of the palace,
 * two are "areas" that are bought with stars.
 * origin = [x, z] where the room stands on the terrace (see garden.js); inside a room, pos = [x, z] on a 6 x 6 m floor
 * (x -3..3 left to right, z -3 is the back wall, +3 faces the viewer); rot = degrees about y; y = height above the floor for wall pieces.
 * tall: true = hangs on a wall, so it is only drawn while its room is open (the closed room has low walls).
 * mk = [x, y, z] where the gold marker floats when the place is still empty (default: above pos).
 * base = the look of a place that is part of the room anyway (walls, window, floor, shape) until something is bought.
 * type + variant fields feed AL.Furn.build.
 * A theme (palaces.js) supplies the colours: wall looks, floor looks, the colours of the room's outside, the names.
 */
var AL = window.AL = window.AL || {};
AL.Data = AL.Data || {};

AL.Rooms = (function () {
  function V(id, name, o) { o.id = id; o.name = name; return o; }
  const rot = function (a, n) { n = (((n || 0) % a.length) + a.length) % a.length; return a.slice(n).concat(a.slice(0, n)); };

  const RUGS = function (w, d, sh) {
    return rot([V("a", "عنابية كلاسيكية", { style: "classic", w: w, d: d, c1: "#7b1f2e", c2: "#a8323f", c3: "#e3b552" }),
      V("b", "فيروزية مستديرة", { style: "round", w: w, d: d, c1: "#1b5e6b", c2: "#2a8f95", c3: "#f0d28a" }),
      V("c", "كليم ملوّن", { style: "kilim", w: w, d: d, c1: "#b5522a", c2: "#efe3c2", c3: "#1f6e57" }),
      V("d", "نجمة زرقاء", { style: "star", w: w, d: d, c1: "#1d2f6b", c2: "#3552a6", c3: "#e8c564" })], sh);
  };
  const WOODS = function (kind, sh) {
    return rot([V("a", "جوز", { wood: "#6b4528", wood2: "#5a3820", panel: "#7a5232", book: "#7b1f2e", shade: "#1f8a8a", c1: kind === "chair" ? "#6b3a22" : "#6b4528", seed: 11, books: ["#7b1f2e", "#1d3f8a", "#c99a2e", "#1f6e57", "#efe3c2", "#5b2a86"] }),
      V("b", "أبنوس", { wood: "#2b1b12", wood2: "#1f130c", panel: "#33211a", book: "#d6a83c", shade: "#c99a2e", c1: kind === "chair" ? "#1f6e57" : "#2b1b12", seed: 23, books: ["#d6a83c", "#e8e0c8", "#9a2b2b", "#2a8f95", "#3a5a8a", "#8a6a2a"] }),
      V("c", "بلوط فاتح", { wood: "#b9854a", wood2: "#a2733c", panel: "#c8995c", book: "#1d3f8a", shade: "#b4342d", c1: kind === "chair" ? "#7b1f2e" : "#b9854a", seed: 37, books: ["#2f5d46", "#a23b2c", "#e0b54f", "#35507f", "#6b4528", "#efe3c2"] })], sh);
  };
  /** Bookcases differ in shape and in wood: tall, low cabinet, arched, stepped. */
  const CASES = function (seed, sh) {
    const w = WOODS("bookcase");
    return rot([V("a", "جوز طويلة", { style: "tall", wood: w[0].wood, wood2: w[0].wood2, panel: w[0].panel, seed: seed, books: w[0].books }),
      V("b", "أبنوس منخفضة", { style: "low", wood: w[1].wood, wood2: w[1].wood2, panel: w[1].panel, seed: seed + 3, books: w[1].books }),
      V("c", "بلوط مقوّسة", { style: "arched", wood: w[2].wood, wood2: w[2].wood2, panel: w[2].panel, seed: seed + 5, books: w[2].books }),
      V("d", "درجات حمراء", { style: "steps", wood: "#7b3a26", wood2: "#5e2b1b", panel: "#8e4a32", seed: seed + 7, books: ["#e8e0c8", "#d6a83c", "#2a6f9a", "#1f6e57", "#b4342d", "#efe3c2"] })], sh);
  };
  const CHAIRS = function (sh) {
    return rot([
      V("a", "كرسي خشبي", { style: "wood", wood: "#6b4528", c1: "#6b3a22" }),
      V("b", "كرسي بذراعين", { style: "armchair", wood: "#4a2c1a", c1: "#1f6e57", c2: "#d6a83c" }),
      V("c", "مقعد مستدير", { style: "pouf", wood: "#6b4528", c1: "#7b1f2e", c2: "#e3b552" }),
      V("d", "كرسي عالي الظهر", { style: "highback", wood: "#2b1b12", c1: "#1d3f8a", c2: "#d6a83c" })], sh);
  };
  const POUFS = function (sh) {
    return rot([V("a", "عنابي", { style: "pouf", wood: "#6b4528", c1: "#7b1f2e", c2: "#e3b552" }), V("b", "أخضر", { style: "pouf", wood: "#6b4528", c1: "#1f6e57", c2: "#e8c564" }),
      V("c", "أزرق", { style: "pouf", wood: "#6b4528", c1: "#1d3f8a", c2: "#efe3c2" }), V("d", "برتقالي", { style: "pouf", wood: "#6b4528", c1: "#b5622a", c2: "#efe3c2" })], sh);
  };
  const CURT = function (sh) { return rot([V("a", "قرمزية", { c1: "#8f2230", c2: "#741a27" }), V("b", "أزرق ليلي", { c1: "#1d3f8a", c2: "#163173" }), V("c", "ذهبية", { c1: "#c99a2e", c2: "#a67d1f" })], sh); };
  const ART = function (sh) {
    return rot([V("a", "نجمة ذهبية", { frame: "#c99a2e", field: "#1f6e57", star: "#e8c564", star2: "#2f8a70" }), V("b", "نجمة عاجية", { frame: "#5a3820", field: "#7b1f2e", star: "#efe3c2", star2: "#962a3a" }),
      V("c", "نجمة فيروزية", { frame: "#d6a83c", field: "#1d2f6b", star: "#4fd1c5", star2: "#27408a" })], sh);
  };
  /** The window of a room: four shapes (arch, round, twin, lattice). w and h are the clear glass. */
  const WINDOWS = function (sky, trim, wd, arch, rnd, twin, lat) {
    return [V("a", "قوس كلاسيكي", { style: "arch", w: arch[0], h: arch[1], sky: sky, trim: trim }),
      V("b", "نافذة مستديرة", { style: "round", w: rnd, h: rnd, sky: sky, trim: "#8a5a2a" }),
      V("c", "نافذتان توأم", { style: "twin", w: twin[0], h: twin[1], sky: sky, trim: "#b4342d" }),
      V("d", "مشربيّة خشبية", { style: "lattice", w: lat[0], h: lat[1], sky: sky, trim: trim, wood: wd })];
  };
  const WIN_BASE = function (sky, w, h) { return V("base", "النافذة الأصلية", { style: "plain", w: w, h: h, sky: sky, trim: "#a99e86" }); };
  const WALL_BASE = V("base", "الجدران الأصلية", { wall: "#dcd5c3", band: "#a89a80", trim: "#b5a78a", pat: "plain", H: 3.2 });
  const OUT_BASE = V("base", "الأسوار الأصلية", { outdoor: true, wall: "#d6cdb4", band: "#b8ad92", trim: "#9c9278", pat: "plain" });

  /** Where the niches and frames of a wall may stand without being hidden by what stands in front of it, by room. */
  const AT = {
    majlis: { b: [-2.35, 2.35], l: [-1.9, 0.5, 2.35] },
    lounge: { b: [-2.35, 2.35], l: [-1.9, 0.5, 2.35] },
    library: { b: [0.45], l: [-1.9, 2.1] },
    bedroom: { b: [], l: [-2.1, 1.7] },
    dining: { b: [2.4], l: [-1.9, 0.5, 2.35] }
  };

  /** The looks of the walls of an indoor room: the theme's six, turned so that every room offers a different one first. */
  function wallLooks(th, kind, k) {
    return rot(th.walls, k).map(function (w, i) {
      const o = { wall: w.wall, band: w.band, trim: w.trim, pat: w.pat };
      ["acc", "tile2", "niche", "wall2"].forEach(function (f) { if (w[f]) o[f] = w[f]; });
      if ((w.pat === "arches" || w.pat === "panels") && AT[kind]) o.at = AT[kind];
      return V("abcdef"[i], w.n, o);
    });
  }
  function outLooks(th) {
    return th.outWalls.map(function (w, i) {
      const o = { outdoor: true, wall: w.wall, band: w.band, trim: w.trim, pat: w.pat };
      ["acc", "tile2", "niche"].forEach(function (f) { if (w[f]) o[f] = w[f]; });
      return V("abcdef"[i], w.n, o);
    });
  }
  function floorLooks(list, k) {
    return rot(list, k).map(function (f, i) { return V("abcdef"[i], f.n, { floor: { a: f.a, b: f.b, c: f.c, pat: f.pat }, fa: f.a, fb: f.b, fc: f.c }); });
  }
  function shapeLooks(th, out) {
    const c = th.shape, mk = function (id, name, st) { return V(id, name, { style: st, outdoor: out, c1: c.c1, c2: c.c2, c3: c.c3 }); };
    return [mk("a", "أبراج الأركان", "turrets"), mk("b", "شرفات مسنّنة", "merlons"), mk("c", "قباب الأركان", "domes"), mk("d", "درابزين مزخرف", "balustrade")];
  }

  /** The two places every room has besides its furniture: the tiles of the floor and the shape of the walls seen from outside. */
  function extras(th, P, code, R, k, out) {
    return [
      { id: P(code + ".floor"), name: "البلاط", type: "floor", pos: [0, 0], rot: 0, cost: 1, mk: [2.3, 0.8, 2.3], base: V("base", "البلاط الأصلي", { floor: R.floor, fa: R.floor.a, fb: R.floor.b, fc: R.floor.c }),
        variants: floorLooks(out ? th.paving : th.floors, k) },
      { id: P(code + ".shape"), name: "شكل الغرفة", type: "shape", pos: [0, 0], rot: 0, cost: 2, tall: true, mk: out ? [2.7, 2.0, -2.7] : [2.7, 3.3, -2.7],
        base: V("base", "بلا إضافات", { style: "none", outdoor: out, c1: th.shape.c1, c2: th.shape.c2, c3: th.shape.c3 }), variants: shapeLooks(th, out) }
    ];
  }

  function room(th, kind, o) {
    const R = th.rooms[kind], r = { id: kind, name: th.names[kind][0], sub: th.names[kind][1], origin: o.origin, wall: R.wall, band: R.band, trim: R.trim, sky: R.sky, floor: R.floor };
    if (o.outdoor) { r.outdoor = true; r.wallH = 1.25; }
    if (R.plinth) r.plinth = R.plinth;
    if (th.curvy) r.round = 1.0;
    if (o.area) { r.area = true; r.price = o.price; } else r.unlock = o.unlock;
    return r;
  }

  // ---------------------------------------------------------------- the four rooms that open with the levels
  function majlis(th, P, o) {
    const sh = th.shift, R = th.rooms.majlis, r = room(th, "majlis", { origin: [4.3, 4.3], unlock: 0 });
    r.slots = [
      { id: P("m.rug"), name: "السجادة", type: "rug", pos: [0.3, 0.3], rot: 0, cost: 1, variants: RUGS(3.6, 2.5, sh) },
      { id: P("m.table"), name: "الطاولة", type: "table", pos: [0.3, 0.3], rot: 0, cost: 2, variants: rot([
        V("a", "نحاسية مستديرة", { style: "round", top: "#b9732f", metal: "#d6a83c" }), V("b", "زجاج أزرق مربعة", { style: "square", top: "#2a6f9a", metal: "#c9a24a" }),
        V("c", "رخام سداسية", { style: "hex", top: "#ece8df", metal: "#9a7a2c" }), V("d", "منخفضة ثمانية", { style: "low", top: "#7b3a22", metal: "#d6a83c", tray: "#d6a83c" })], sh) },
      { id: P("m.lamp"), name: "الفانوس", type: "fanous", pos: [-2.25, -2.25], rot: 0, cost: 2, variants: rot([
        V("a", "كهرماني", { glass: "#ffb347", metal: "#8a5a1f" }), V("b", "فيروزي", { glass: "#4fd1c5", metal: "#b8872a" }), V("c", "أحمر", { glass: "#ff6a5a", metal: "#6b4a1f" })], sh) },
      { id: P("m.curt"), name: "الستائر", type: "curtains", pos: [0, -2.9], y: 0.4, rot: 0, cost: 2, tall: true, variants: CURT(sh) },
      { id: P("m.win"), name: "النافذة", type: "window", pos: [0, -2.96], y: 1.2, rot: 0, cost: 2, tall: true, base: WIN_BASE(R.sky, 1.2, 0.9),
        variants: WINDOWS(R.sky, R.trim, "#6b4528", [1.4, 1.0], 1.3, [1.5, 1.0], [1.3, 1.5]) },
      { id: P("m.side"), name: "الديوان الجانبي", type: "diwan", pos: [-2.45, 0.5], rot: 90, cost: 2, variants: rot([
        V("a", "أزرق ملكي", { L: 2.5, wood: "#5b3a21", c1: "#1d3f8a", c2: "#e3c27a", c3: "#b4342d" }), V("b", "بنفسجي", { L: 2.5, wood: "#4a2c1a", c1: "#5b2a86", c2: "#d6a83c", c3: "#1f8a8a" }),
        V("c", "برتقالي محروق", { L: 2.5, wood: "#6b4528", c1: "#b5622a", c2: "#efe3c2", c3: "#1f6e57" })], sh) },
      { id: P("m.diwan"), name: "الديوان", type: "diwan", pos: [0, -2.45], rot: 0, cost: 3, variants: rot([
        V("a", "مخمل أخضر", { L: 3.4, wood: "#5b3a21", c1: "#1f6e57", c2: "#d6a83c", c3: "#b4342d" }), V("b", "مخمل عنابي", { L: 3.4, wood: "#4a2c1a", c1: "#7b1f2e", c2: "#e3c27a", c3: "#2a8f95" }),
        V("c", "كريمي ذهبي", { L: 3.4, wood: "#6b4528", c1: "#d8c08a", c2: "#7b1f2e", c3: "#1d3f8a" })], sh) },
      { id: P("m.walls"), name: "الجدران", type: "walls", pos: [0, 0], rot: 0, cost: 3, mk: [-2.3, 1.2, -2.6], base: WALL_BASE, variants: wallLooks(th, "majlis", 0) }
    ].concat(extras(th, P, "m", R, 0, false));
    return r;
  }

  function library(th, P) {
    const sh = th.shift, R = th.rooms.library, r = room(th, "library", { origin: [-4.3, 4.3], unlock: 0.25 });
    r.slots = [
      { id: P("l.rug"), name: "السجادة", type: "rug", pos: [0, 0.2], rot: 0, cost: 1, variants: RUGS(3.0, 2.2, sh + 1) },
      { id: P("l.chair"), name: "الكرسي", type: "chair", pos: [0.3, -1.5], rot: 180, cost: 1, variants: CHAIRS(sh) },
      { id: P("l.art"), name: "لوحة النجمة", type: "art", pos: [-0.9, -2.93], y: 1.35, rot: 0, cost: 2, tall: true, variants: ART(sh) },
      { id: P("l.win"), name: "النافذة", type: "window", pos: [2.0, -2.96], y: 1.4, rot: 0, cost: 2, tall: true, base: WIN_BASE(R.sky, 1.0, 0.85),
        variants: WINDOWS(R.sky, R.trim, "#4a3a2a", [1.1, 0.95], 1.05, [1.25, 1.0], [1.1, 1.35]) },
      { id: P("l.shelfB"), name: "خزانة الجدار", type: "bookcase", pos: [-2.78, 0.2], rot: 90, cost: 2, variants: CASES(19, sh) },
      { id: P("l.shelfA"), name: "خزانة الكتب", type: "bookcase", pos: [-2.25, -2.78], rot: 0, cost: 3, variants: CASES(11, sh + 1) },
      { id: P("l.desk"), name: "المكتب", type: "desk", pos: [0.3, -2.5], rot: 0, cost: 3, variants: WOODS("desk", sh) },
      { id: P("l.walls"), name: "الجدران", type: "walls", pos: [0, 0], rot: 0, cost: 3, mk: [-0.4, 2.3, -2.6], base: WALL_BASE, variants: wallLooks(th, "library", 1) }
    ].concat(extras(th, P, "l", R, 1, false));
    return r;
  }

  function court(th, P) {
    const sh = th.shift, R = th.rooms.court, r = room(th, "court", { origin: [4.3, -4.3], outdoor: true, unlock: 0.5 });
    r.slots = [
      { id: P("c.pot"), name: "أصيص الزهور", type: "planter", pos: [-2.45, 2.45], rot: 0, cost: 2, variants: rot([
        V("a", "فخار أزرق", { pot: "#2a6f9a", pot2: "#d6a83c", leaf: "#3c8a3c", blooms: ["#f08fa0", "#fff0f0", "#f6c64a"] }), V("b", "فخار أخضر", { pot: "#2f8a70", pot2: "#efe3c2", leaf: "#4a9a3c", blooms: ["#e0443a", "#f6c64a", "#fff0f0"] }),
        V("c", "فخار أحمر", { pot: "#b5452a", pot2: "#d6a83c", leaf: "#3c8a3c", blooms: ["#7a4bc8", "#fff0f0", "#f08fa0"] })], sh) },
      { id: P("c.bed"), name: "حوض الأزهار", type: "flowerbed", pos: [-2.6, 0.9], rot: 90, cost: 2, variants: rot([
        V("a", "ورود حمراء", { stone: "#d7cdb3", blooms: ["#e0443a", "#f08fa0", "#fff0f0"], seed: 5 }), V("b", "زهور صفراء", { stone: "#cdb783", blooms: ["#f6c64a", "#ff9a3c", "#fff0f0"], seed: 6 }),
        V("c", "بنفسج", { stone: "#e9e2d0", blooms: ["#7a4bc8", "#b98ae8", "#fff0f0"], seed: 7 })], sh) },
      { id: P("c.bench"), name: "المقعد", type: "bench", pos: [0.2, -2.55], rot: 0, cost: 2, variants: rot([
        V("a", "حجر وخشب", { seat: "#a2733c", base: "#d7cdb3" }), V("b", "رخام فيروزي", { seat: "#2f8a8e", base: "#ece8df" }), V("c", "حديد وجوز", { seat: "#6b4528", base: "#33302b" })], sh) },
      { id: P("c.post"), name: "عمود الفانوس", type: "post", pos: [2.45, 0.9], rot: 0, cost: 2, variants: rot([
        V("a", "برونز كهرماني", { stone: "#cdb783", metal: "#7a5a26", glass: "#ffb347" }), V("b", "نحاس فيروزي", { stone: "#d7cdb3", metal: "#a8742c", glass: "#4fd1c5" }), V("c", "أسود أحمر", { stone: "#b9a888", metal: "#2f2b27", glass: "#ff6a5a" })], sh) },
      { id: P("c.perg"), name: "العريشة", type: "pergola", pos: [0.2, -2.45], rot: 0, cost: 2, variants: rot([
        V("a", "قوس حجري بالورد", { style: "arch", stone: "#e0d3b4", stone2: "#c9b98f", leaf: "#3f8a3a", bloom: "#e0443a", hole: "#8ec9f0" }),
        V("b", "عريشة عنب", { style: "wood", wood: "#6b4528", leaf: "#4a9a3c", bloom: "#7a4bc8" }),
        V("c", "قبة فيروزية", { style: "dome", stone: "#e8dcc0", stone2: "#cdb783", dome: "#2f8a8e", leaf: "#3f8a3a" }),
        V("d", "بوابة حديد", { style: "gate", iron: "#2f2b27", leaf: "#3f8a3a", bloom: "#f08fa0" })], sh) },
      { id: P("c.palm"), name: "النخلة", type: "palm", pos: [-2.3, -2.2], rot: 0, cost: 2, variants: rot([
        V("a", "نخلة خضراء", { leaf: "#3f8a3a", leaf2: "#58a848", trunk: "#7a5a36" }), V("b", "نخلة زاهية", { leaf: "#58a84a", leaf2: "#7cc058", trunk: "#8a6a40" }), V("c", "نخلة داكنة", { leaf: "#2f6e3a", leaf2: "#3f8a4a", trunk: "#6a4a2a" })], sh) },
      { id: P("c.walls"), name: "الأسوار", type: "walls", pos: [0, 0], rot: 0, cost: 2, mk: [-1.4, 1.6, -2.7], base: OUT_BASE, variants: outLooks(th) },
      { id: P("c.fount"), name: "النافورة", type: "fountain", pos: [0, 0.1], rot: 0, cost: 4, variants: rot([
        V("a", "رخام وذهب", { stone: "#e9e2d0", rim: "#d6a83c", water: "#59c3e8" }), V("b", "حجر وردي", { stone: "#d9a58a", rim: "#b98a3a", water: "#6fd0e8" }), V("c", "فيروز", { stone: "#58b7ba", rim: "#e8d6a0", water: "#8ad8f0" })], sh) }
    ].concat(extras(th, P, "c", R, 2, true));
    return r;
  }

  function bedroom(th, P) {
    const sh = th.shift, R = th.rooms.bedroom, r = room(th, "bedroom", { origin: [-4.3, -4.3], unlock: 0.75 });
    r.slots = [
      { id: P("b.rug"), name: "السجادة", type: "rug", pos: [0.4, 0.5], rot: 0, cost: 1, variants: RUGS(3.2, 2.3, sh + 2) },
      { id: P("b.night"), name: "المنضدة والمصباح", type: "nightstand", pos: [-0.75, -2.6], rot: 0, cost: 2, variants: rot([
        V("a", "جوز", { wood: "#6b4528", wood2: "#5a3820", shade: "#e9b86a" }), V("b", "أبنوس", { wood: "#2b1b12", wood2: "#1f130c", shade: "#4fd1c5" }), V("c", "بلوط", { wood: "#b9854a", wood2: "#a2733c", shade: "#ff9a7a" })], sh) },
      { id: P("b.art"), name: "اللوحة", type: "art", pos: [2.2, -2.93], y: 1.3, rot: 0, cost: 2, tall: true, variants: ART(sh + 1) },
      { id: P("b.curt"), name: "الستائر", type: "curtains", pos: [-1.6, -2.9], y: 0.4, rot: 0, cost: 2, tall: true, variants: CURT(sh + 1) },
      { id: P("b.win"), name: "النافذة", type: "window", pos: [-1.6, -2.96], y: 1.25, rot: 0, cost: 2, tall: true, base: WIN_BASE(R.sky, 1.0, 0.85),
        variants: WINDOWS(R.sky, R.trim, "#6b4528", [1.2, 1.0], 1.15, [1.35, 1.0], [1.2, 1.4]) },
      { id: P("b.ward"), name: "الخزانة", type: "wardrobe", pos: [-2.62, -0.4], rot: 90, cost: 3, variants: rot([
        V("a", "جوز مذهّب", { wood: "#6b4528", wood2: "#5a3820", inset: "#d6a83c" }), V("b", "أبنوس", { wood: "#2b1b12", wood2: "#1f130c", inset: "#8a6a2a" }),
        V("c", "عاجي", { wood: "#e6dcc4", wood2: "#d3c7a8", inset: "#b98a3a", panel: "#efe7d2" })], sh) },
      { id: P("b.bed"), name: "السرير", type: "bed", pos: [0.6, -1.85], rot: 0, cost: 4, variants: rot([
        V("a", "أخضر زمردي", { style: "classic", wood: "#5b3a21", c1: "#1f6e57", c2: "#d6a83c" }), V("b", "مظلّة عنابية", { style: "canopy", wood: "#4a2c1a", c1: "#7b1f2e", c2: "#e3c27a" }),
        V("c", "منخفض أزرق", { style: "platform", wood: "#6b4528", c1: "#1b5e6b", c2: "#efe3c2" }), V("d", "منحوت ملكي", { style: "carved", wood: "#3a2314", c1: "#5b2a86", c2: "#d6a83c" })], sh) },
      { id: P("b.walls"), name: "الجدران", type: "walls", pos: [0, 0], rot: 0, cost: 2, mk: [2.3, 2.3, -2.6], base: WALL_BASE, variants: wallLooks(th, "bedroom", 2) }
    ].concat(extras(th, P, "b", R, 3, false));
    return r;
  }

  // ---------------------------------------------------------------- the areas that are bought
  /** A dining hall: a long table with six chairs, a sideboard, a lamp and a picture. */
  function dining(th, P, o) {
    const sh = th.shift, R = th.rooms.dining, r = room(th, "dining", { origin: o.origin, area: true, price: o.price });
    r.slots = [
      { id: P("d.rug"), name: "السجادة", type: "rug", pos: [0, 0.2], rot: 0, cost: 1, variants: RUGS(3.9, 3.0, sh + 3) },
      { id: P("d.table"), name: "المائدة", type: "table", pos: [0, 0.2], rot: 0, cost: 3, variants: rot([
        V("a", "جوز", { style: "long", top: "#6b4528", metal: "#d6a83c", wood: "#4a2c1a", cloth: "#7b1f2e" }), V("b", "أبنوس", { style: "long", top: "#2b1b12", metal: "#d6a83c", wood: "#1f130c", cloth: "#d6a83c" }),
        V("c", "بلوط فاتح", { style: "long", top: "#c8995c", metal: "#9a7a2c", wood: "#8a5a2a", cloth: "#1f6e57" }), V("d", "رخام أبيض", { style: "long", top: "#ece8df", metal: "#9a7a2c", wood: "#5a3820", cloth: "#1d3f8a" })], sh) },
      { id: P("d.chairs"), name: "الكراسي", type: "chairset", pos: [0, 0.2], rot: 0, cost: 3, variants: rot([
        V("a", "جوز وعنابي", { wood: "#4a2c1a", c1: "#7b1f2e" }), V("b", "أبنوس وأخضر", { wood: "#1f130c", c1: "#1f6e57" }), V("c", "بلوط وأزرق", { wood: "#8a5a2a", c1: "#1d3f8a" }), V("d", "جوز وكريمي", { wood: "#5a3820", c1: "#d8c08a", c2: "#7b1f2e" })], sh) },
      { id: P("d.side"), name: "الخزانة الجانبية", type: "sideboard", pos: [0.6, -2.68], rot: 0, cost: 2, variants: rot([
        V("a", "جوز", { wood: "#6b4528", wood2: "#5a3820", top: "#7a5232", vase: "#2a6f9a" }), V("b", "أبنوس", { wood: "#2b1b12", wood2: "#1f130c", top: "#33211a", vase: "#c99a2e" }),
        V("c", "بلوط", { wood: "#b9854a", wood2: "#a2733c", top: "#c8995c", vase: "#b4342d" })], sh) },
      { id: P("d.lamp"), name: "الفانوس", type: "fanous", pos: [2.45, -2.35], rot: 0, cost: 2, variants: rot([
        V("a", "كهرماني", { glass: "#ffb347", metal: "#8a5a1f" }), V("b", "فيروزي", { glass: "#4fd1c5", metal: "#b8872a" }), V("c", "أحمر", { glass: "#ff6a5a", metal: "#6b4a1f" })], sh + 1) },
      { id: P("d.art"), name: "اللوحة", type: "art", pos: [0.6, -2.93], y: 1.65, rot: 0, cost: 2, tall: true, variants: ART(sh + 2) },
      { id: P("d.win"), name: "النافذة", type: "window", pos: [-2.0, -2.96], y: 1.3, rot: 0, cost: 2, tall: true, base: WIN_BASE(R.sky, 1.0, 0.85),
        variants: WINDOWS(R.sky, R.trim, "#6b4528", [1.1, 0.95], 1.05, [1.25, 1.0], [1.1, 1.35]) },
      { id: P("d.walls"), name: "الجدران", type: "walls", pos: [0, 0], rot: 0, cost: 3, mk: [-0.9, 2.5, -2.6], base: WALL_BASE, variants: wallLooks(th, "dining", 3) }
    ].concat(extras(th, P, "d", R, 4, false));
    return r;
  }

  /** A lounge with floor seating: two divans, a low table, a pouf. */
  function lounge(th, P, o) {
    const sh = th.shift, R = th.rooms.lounge, r = room(th, "lounge", { origin: o.origin, area: true, price: o.price });
    r.slots = [
      { id: P("g.rug"), name: "السجادة", type: "rug", pos: [0.2, 0.4], rot: 0, cost: 1, variants: RUGS(3.4, 3.0, sh + 1) },
      { id: P("g.diwan"), name: "الديوان", type: "diwan", pos: [0, -2.45], rot: 0, cost: 3, variants: rot([
        V("a", "مخمل زمردي", { L: 3.4, wood: "#5b3a21", c1: "#1f6e57", c2: "#d6a83c", c3: "#b4342d" }), V("b", "مخمل أزرق", { L: 3.4, wood: "#4a2c1a", c1: "#1d3f8a", c2: "#e3c27a", c3: "#b4342d" }),
        V("c", "مخمل بنفسجي", { L: 3.4, wood: "#4a2c1a", c1: "#5b2a86", c2: "#d6a83c", c3: "#1f8a8a" })], sh + 1) },
      { id: P("g.side"), name: "الديوان الجانبي", type: "diwan", pos: [-2.45, 0.5], rot: 90, cost: 2, variants: rot([
        V("a", "عنابي", { L: 2.5, wood: "#4a2c1a", c1: "#7b1f2e", c2: "#e3c27a", c3: "#2a8f95" }), V("b", "برتقالي محروق", { L: 2.5, wood: "#6b4528", c1: "#b5622a", c2: "#efe3c2", c3: "#1f6e57" }),
        V("c", "كريمي ذهبي", { L: 2.5, wood: "#6b4528", c1: "#d8c08a", c2: "#7b1f2e", c3: "#1d3f8a" })], sh) },
      { id: P("g.table"), name: "الطاولة", type: "table", pos: [0.4, 0.5], rot: 0, cost: 2, variants: rot([
        V("a", "منخفضة ثمانية", { style: "low", top: "#7b3a22", metal: "#d6a83c", tray: "#d6a83c" }), V("b", "نحاسية مستديرة", { style: "round", top: "#b9732f", metal: "#d6a83c" }),
        V("c", "رخام سداسية", { style: "hex", top: "#ece8df", metal: "#9a7a2c" }), V("d", "زجاج أزرق مربعة", { style: "square", top: "#2a6f9a", metal: "#c9a24a" })], sh) },
      { id: P("g.pouf"), name: "المقعد المستدير", type: "chair", pos: [1.75, 1.6], rot: 0, cost: 1, variants: POUFS(sh) },
      { id: P("g.lamp"), name: "الفانوس", type: "fanous", pos: [2.45, -2.35], rot: 0, cost: 2, variants: rot([
        V("a", "فيروزي", { glass: "#4fd1c5", metal: "#b8872a" }), V("b", "كهرماني", { glass: "#ffb347", metal: "#8a5a1f" }), V("c", "أحمر", { glass: "#ff6a5a", metal: "#6b4a1f" })], sh) },
      { id: P("g.win"), name: "النافذة", type: "window", pos: [0, -2.96], y: 1.35, rot: 0, cost: 2, tall: true, base: WIN_BASE(R.sky, 1.2, 0.9),
        variants: WINDOWS(R.sky, R.trim, "#6b4528", [1.4, 1.0], 1.3, [1.5, 1.0], [1.3, 1.5]) },
      { id: P("g.walls"), name: "الجدران", type: "walls", pos: [0, 0], rot: 0, cost: 3, mk: [-2.3, 1.2, -2.6], base: WALL_BASE, variants: wallLooks(th, "lounge", 4) }
    ].concat(extras(th, P, "g", R, 5, false));
    return r;
  }

  /** An open terrace: pots, a flower bed, a bench under an arbour, a lamp and a table. */
  function terrace(th, P, o) {
    const sh = th.shift, R = th.rooms.terrace, r = room(th, "terrace", { origin: o.origin, outdoor: true, area: true, price: o.price });
    r.slots = [
      { id: P("t.potA"), name: "أصيص أيمن", type: "planter", pos: [2.35, -2.3], rot: 0, cost: 1, variants: rot([
        V("a", "فخار أزرق", { pot: "#2a6f9a", pot2: "#d6a83c", leaf: "#3c8a3c", blooms: ["#f08fa0", "#fff0f0", "#f6c64a"] }), V("b", "فخار أخضر", { pot: "#2f8a70", pot2: "#efe3c2", leaf: "#4a9a3c", blooms: ["#e0443a", "#f6c64a", "#fff0f0"] }),
        V("c", "فخار أحمر", { pot: "#b5452a", pot2: "#d6a83c", leaf: "#3c8a3c", blooms: ["#7a4bc8", "#fff0f0", "#f08fa0"] })], sh + 1) },
      { id: P("t.potB"), name: "أصيص أيسر", type: "planter", pos: [-2.35, -2.3], rot: 0, cost: 1, variants: rot([
        V("a", "فخار أخضر", { pot: "#2f8a70", pot2: "#efe3c2", leaf: "#4a9a3c", blooms: ["#e0443a", "#f6c64a", "#fff0f0"] }), V("b", "فخار أحمر", { pot: "#b5452a", pot2: "#d6a83c", leaf: "#3c8a3c", blooms: ["#7a4bc8", "#fff0f0", "#f08fa0"] }),
        V("c", "فخار أزرق", { pot: "#2a6f9a", pot2: "#d6a83c", leaf: "#3c8a3c", blooms: ["#f08fa0", "#fff0f0", "#f6c64a"] })], sh) },
      { id: P("t.bed"), name: "حوض الأزهار", type: "flowerbed", pos: [-2.6, 0.9], rot: 90, cost: 2, variants: rot([
        V("a", "بنفسج", { stone: "#e9e2d0", blooms: ["#7a4bc8", "#b98ae8", "#fff0f0"], seed: 7 }), V("b", "ورود حمراء", { stone: "#d7cdb3", blooms: ["#e0443a", "#f08fa0", "#fff0f0"], seed: 5 }),
        V("c", "زهور صفراء", { stone: "#cdb783", blooms: ["#f6c64a", "#ff9a3c", "#fff0f0"], seed: 6 })], sh) },
      { id: P("t.bench"), name: "المقعد", type: "bench", pos: [0.2, -2.55], rot: 0, cost: 2, variants: rot([
        V("a", "رخام فيروزي", { seat: "#2f8a8e", base: "#ece8df" }), V("b", "حجر وخشب", { seat: "#a2733c", base: "#d7cdb3" }), V("c", "حديد وجوز", { seat: "#6b4528", base: "#33302b" })], sh) },
      { id: P("t.post"), name: "عمود الفانوس", type: "post", pos: [2.45, 0.9], rot: 0, cost: 2, variants: rot([
        V("a", "نحاس فيروزي", { stone: "#d7cdb3", metal: "#a8742c", glass: "#4fd1c5" }), V("b", "برونز كهرماني", { stone: "#cdb783", metal: "#7a5a26", glass: "#ffb347" }), V("c", "أسود أحمر", { stone: "#b9a888", metal: "#2f2b27", glass: "#ff6a5a" })], sh) },
      { id: P("t.perg"), name: "العريشة", type: "pergola", pos: [0.2, -2.45], rot: 0, cost: 2, variants: rot([
        V("a", "عريشة عنب", { style: "wood", wood: "#6b4528", leaf: "#4a9a3c", bloom: "#7a4bc8" }), V("b", "قبة فيروزية", { style: "dome", stone: "#e8dcc0", stone2: "#cdb783", dome: "#2f8a8e", leaf: "#3f8a3a" }),
        V("c", "قوس حجري بالورد", { style: "arch", stone: "#e0d3b4", stone2: "#c9b98f", leaf: "#3f8a3a", bloom: "#e0443a", hole: "#8ec9f0" }), V("d", "بوابة حديد", { style: "gate", iron: "#2f2b27", leaf: "#3f8a3a", bloom: "#f08fa0" })], sh) },
      { id: P("t.table"), name: "طاولة الشرفة", type: "table", pos: [0.3, 0.7], rot: 0, cost: 2, variants: rot([
        V("a", "نحاسية مستديرة", { style: "round", top: "#b9732f", metal: "#d6a83c" }), V("b", "رخام سداسية", { style: "hex", top: "#ece8df", metal: "#9a7a2c" }),
        V("c", "زجاج أزرق مربعة", { style: "square", top: "#2a6f9a", metal: "#c9a24a" })], sh) },
      { id: P("t.walls"), name: "الأسوار", type: "walls", pos: [0, 0], rot: 0, cost: 2, mk: [-1.4, 1.6, -2.7], base: OUT_BASE, variants: outLooks(th) }
    ].concat(extras(th, P, "t", R, 1, true));
    return r;
  }

  const AREAS = { dining: dining, lounge: lounge, terrace: terrace };

  /** The six rooms of a palace. `pre` goes in front of every place id (the first palace has none, so its ids are the old ones). */
  function build(th, pre) {
    const P = function (id) { return (pre || "") + id; };
    const out = [majlis(th, P), library(th, P), court(th, P)];
    out.push(bedroom(th, P));
    th.areas.forEach(function (a, i) { out.push(AREAS[a.kind](th, P, { origin: [i === 0 ? 4.3 : -4.3, -12.9], price: a.price })); });
    return out;
  }

  return { build: build };
})();
