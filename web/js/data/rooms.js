/*
 * DATA (portable): the palace. Four rooms, six places each; every place has three looks to choose from.
 * A place costs stars once; changing its look afterwards is free (see AL.Store.buy).
 * pos = [x, z] on a 6 x 6 m floor (x -3..3 left to right, z -3 is the back wall, +3 faces the viewer); rot = degrees about y;
 * y = height above the floor for wall pieces. type + variant fields feed AL.Furn.build.
 */
var AL = window.AL = window.AL || {};
AL.Data = AL.Data || {};

AL.Data.ROOMS = (function () {
  function V(id, name, o) { o.id = id; o.name = name; return o; }
  const RUGS = function (w, d) {
    return [V("a", "عنابية", { w: w, d: d, c1: "#7b1f2e", c2: "#a8323f", c3: "#e3b552" }), V("b", "فيروزية", { w: w, d: d, c1: "#1b5e6b", c2: "#2a8f95", c3: "#f0d28a" }),
      V("c", "زرقاء ملكية", { w: w, d: d, c1: "#1d2f6b", c2: "#3552a6", c3: "#e8c564" })];
  };
  const WOODS = function (kind) {
    return [V("a", "جوز", { wood: "#6b4528", wood2: "#5a3820", panel: "#7a5232", book: "#7b1f2e", shade: "#1f8a8a", c1: kind === "chair" ? "#6b3a22" : "#6b4528", seed: 11, books: ["#7b1f2e", "#1d3f8a", "#c99a2e", "#1f6e57", "#efe3c2", "#5b2a86"] }),
      V("b", "أبنوس", { wood: "#2b1b12", wood2: "#1f130c", panel: "#33211a", book: "#d6a83c", shade: "#c99a2e", c1: kind === "chair" ? "#1f6e57" : "#2b1b12", seed: 23, books: ["#d6a83c", "#e8e0c8", "#9a2b2b", "#2a8f95", "#3a5a8a", "#8a6a2a"] }),
      V("c", "بلوط فاتح", { wood: "#b9854a", wood2: "#a2733c", panel: "#c8995c", book: "#1d3f8a", shade: "#b4342d", c1: kind === "chair" ? "#7b1f2e" : "#b9854a", seed: 37, books: ["#2f5d46", "#a23b2c", "#e0b54f", "#35507f", "#6b4528", "#efe3c2"] })];
  };
  const CURT = [V("a", "قرمزية", { c1: "#8f2230", c2: "#741a27" }), V("b", "أزرق ليلي", { c1: "#1d3f8a", c2: "#163173" }), V("c", "ذهبية", { c1: "#c99a2e", c2: "#a67d1f" })];
  const ART = [V("a", "نجمة ذهبية", { frame: "#c99a2e", field: "#1f6e57", star: "#e8c564", star2: "#2f8a70" }), V("b", "نجمة عاجية", { frame: "#5a3820", field: "#7b1f2e", star: "#efe3c2", star2: "#962a3a" }),
    V("c", "نجمة فيروزية", { frame: "#d6a83c", field: "#1d2f6b", star: "#4fd1c5", star2: "#27408a" })];

  return [
    { id: "majlis", name: "المجلس", sub: "ركن الضيافة", wall: "#e8d6ab", band: "#a8763e", trim: "#c99a2e", sky: "#8ec9f0", window: { x: 0, w: 1.5, y: 1.35, h: 1.6 },
      floor: { a: "#dcc497", b: "#a8763e", c: "#2f8a8e", pat: "star" }, slots: [
        { id: "m.rug", name: "السجادة", type: "rug", pos: [0.3, 0.3], rot: 0, cost: 1, variants: RUGS(3.6, 2.5) },
        { id: "m.diwan", name: "الديوان", type: "diwan", pos: [0, -2.45], rot: 0, cost: 2, variants: [
          V("a", "مخمل أخضر", { L: 3.4, wood: "#5b3a21", c1: "#1f6e57", c2: "#d6a83c", c3: "#b4342d" }), V("b", "مخمل عنابي", { L: 3.4, wood: "#4a2c1a", c1: "#7b1f2e", c2: "#e3c27a", c3: "#2a8f95" }),
          V("c", "كريمي ذهبي", { L: 3.4, wood: "#6b4528", c1: "#d8c08a", c2: "#7b1f2e", c3: "#1d3f8a" })] },
        { id: "m.side", name: "الديوان الجانبي", type: "diwan", pos: [-2.45, 0.5], rot: 90, cost: 2, variants: [
          V("a", "أزرق ملكي", { L: 2.5, wood: "#5b3a21", c1: "#1d3f8a", c2: "#e3c27a", c3: "#b4342d" }), V("b", "بنفسجي", { L: 2.5, wood: "#4a2c1a", c1: "#5b2a86", c2: "#d6a83c", c3: "#1f8a8a" }),
          V("c", "برتقالي محروق", { L: 2.5, wood: "#6b4528", c1: "#b5622a", c2: "#efe3c2", c3: "#1f6e57" })] },
        { id: "m.table", name: "الطاولة", type: "table", pos: [0.3, 0.3], rot: 0, cost: 2, variants: [
          V("a", "نحاسية", { top: "#b9732f", metal: "#d6a83c" }), V("b", "زجاج أزرق", { top: "#2a6f9a", metal: "#c9a24a" }), V("c", "رخام أبيض", { top: "#ece8df", metal: "#9a7a2c" })] },
        { id: "m.lamp", name: "الفانوس", type: "fanous", pos: [2.35, -2.35], rot: 0, cost: 2, variants: [
          V("a", "كهرماني", { glass: "#ffb347", metal: "#8a5a1f" }), V("b", "فيروزي", { glass: "#4fd1c5", metal: "#b8872a" }), V("c", "أحمر", { glass: "#ff6a5a", metal: "#6b4a1f" })] },
        { id: "m.curt", name: "الستائر", type: "curtains", pos: [0, -2.9], y: 0.4, rot: 0, cost: 3, variants: CURT }] },

    { id: "library", name: "المكتبة", sub: "كتب وقراءة", wall: "#d9cfae", band: "#4a3a2a", trim: "#b98a3a", sky: "#b9d8ee", window: { x: 2.0, w: 1.1, y: 1.5, h: 1.5 },
      floor: { a: "#b88a58", b: "#8a5f33", c: "#e0c389", pat: "check" }, slots: [
        { id: "l.rug", name: "السجادة", type: "rug", pos: [0, 0.2], rot: 0, cost: 2, variants: RUGS(3.0, 2.2) },
        { id: "l.shelfA", name: "خزانة الكتب", type: "bookcase", pos: [-2.25, -2.78], rot: 0, cost: 3, variants: WOODS("bookcase") },
        { id: "l.shelfB", name: "خزانة الجدار", type: "bookcase", pos: [-2.78, 0.2], rot: 90, cost: 3, variants: WOODS("bookcase") },
        { id: "l.desk", name: "المكتب", type: "desk", pos: [0.3, -2.5], rot: 0, cost: 3, variants: WOODS("desk") },
        { id: "l.chair", name: "الكرسي", type: "chair", pos: [0.3, -1.5], rot: 180, cost: 2, variants: WOODS("chair") },
        { id: "l.art", name: "لوحة النجمة", type: "art", pos: [-0.9, -2.93], y: 1.35, rot: 0, cost: 2, variants: ART }] },

    { id: "court", name: "الفناء", sub: "نافورة وحديقة", outdoor: true, wallH: 1.25, wall: "#e4cfa0", band: "#c9ab6e", trim: "#2f8a8e", sky: "#7cc4ee",
      floor: { a: "#e7d7b0", b: "#cdb783", c: "#2a7f93", pat: "star" }, slots: [
        { id: "c.fount", name: "النافورة", type: "fountain", pos: [0, 0.1], rot: 0, cost: 4, variants: [
          V("a", "رخام وذهب", { stone: "#e9e2d0", rim: "#d6a83c", water: "#59c3e8" }), V("b", "حجر وردي", { stone: "#d9a58a", rim: "#b98a3a", water: "#6fd0e8" }), V("c", "فيروز", { stone: "#58b7ba", rim: "#e8d6a0", water: "#8ad8f0" })] },
        { id: "c.palm", name: "النخلة", type: "palm", pos: [-2.3, -2.2], rot: 0, cost: 3, variants: [
          V("a", "نخلة خضراء", { leaf: "#3f8a3a", leaf2: "#58a848", trunk: "#7a5a36" }), V("b", "نخلة زاهية", { leaf: "#58a84a", leaf2: "#7cc058", trunk: "#8a6a40" }), V("c", "نخلة داكنة", { leaf: "#2f6e3a", leaf2: "#3f8a4a", trunk: "#6a4a2a" })] },
        { id: "c.pot", name: "أصيص الزهور", type: "planter", pos: [2.35, -2.3], rot: 0, cost: 2, variants: [
          V("a", "فخار أزرق", { pot: "#2a6f9a", pot2: "#d6a83c", leaf: "#3c8a3c", blooms: ["#f08fa0", "#fff0f0", "#f6c64a"] }), V("b", "فخار أخضر", { pot: "#2f8a70", pot2: "#efe3c2", leaf: "#4a9a3c", blooms: ["#e0443a", "#f6c64a", "#fff0f0"] }),
          V("c", "فخار أحمر", { pot: "#b5452a", pot2: "#d6a83c", leaf: "#3c8a3c", blooms: ["#7a4bc8", "#fff0f0", "#f08fa0"] })] },
        { id: "c.bench", name: "المقعد", type: "bench", pos: [0.2, -2.55], rot: 0, cost: 3, variants: [
          V("a", "حجر وخشب", { seat: "#a2733c", base: "#d7cdb3" }), V("b", "رخام فيروزي", { seat: "#2f8a8e", base: "#ece8df" }), V("c", "حديد وجوز", { seat: "#6b4528", base: "#33302b" })] },
        { id: "c.post", name: "عمود الفانوس", type: "post", pos: [2.45, 0.9], rot: 0, cost: 3, variants: [
          V("a", "برونز كهرماني", { stone: "#cdb783", metal: "#7a5a26", glass: "#ffb347" }), V("b", "نحاس فيروزي", { stone: "#d7cdb3", metal: "#a8742c", glass: "#4fd1c5" }), V("c", "أسود أحمر", { stone: "#b9a888", metal: "#2f2b27", glass: "#ff6a5a" })] },
        { id: "c.bed", name: "حوض الأزهار", type: "flowerbed", pos: [-2.6, 0.9], rot: 90, cost: 3, variants: [
          V("a", "ورود حمراء", { stone: "#d7cdb3", blooms: ["#e0443a", "#f08fa0", "#fff0f0"], seed: 5 }), V("b", "زهور صفراء", { stone: "#cdb783", blooms: ["#f6c64a", "#ff9a3c", "#fff0f0"], seed: 6 }), V("c", "بنفسج", { stone: "#e9e2d0", blooms: ["#7a4bc8", "#b98ae8", "#fff0f0"], seed: 7 })] }] },

    { id: "bedroom", name: "غرفة النوم", sub: "راحة وسكينة", wall: "#e9dcc0", band: "#8a6a4a", trim: "#c99a2e", sky: "#a6c9ee", window: { x: -1.6, w: 1.2, y: 1.4, h: 1.6 },
      floor: { a: "#c9a572", b: "#9b6a36", c: "#e7d3a2", pat: "check" }, slots: [
        { id: "b.rug", name: "السجادة", type: "rug", pos: [0.4, 0.5], rot: 0, cost: 3, variants: RUGS(3.2, 2.3) },
        { id: "b.bed", name: "السرير", type: "bed", pos: [0.6, -1.85], rot: 0, cost: 5, variants: [
          V("a", "أخضر زمردي", { wood: "#5b3a21", c1: "#1f6e57", c2: "#d6a83c" }), V("b", "عنابي ملكي", { wood: "#4a2c1a", c1: "#7b1f2e", c2: "#e3c27a" }), V("c", "أزرق فيروزي", { wood: "#6b4528", c1: "#1b5e6b", c2: "#efe3c2" })] },
        { id: "b.ward", name: "الخزانة", type: "wardrobe", pos: [-2.62, -0.4], rot: 90, cost: 4, variants: [
          V("a", "جوز مذهّب", { wood: "#6b4528", wood2: "#5a3820", inset: "#d6a83c" }), V("b", "أبنوس", { wood: "#2b1b12", wood2: "#1f130c", inset: "#8a6a2a" }), V("c", "عاجي", { wood: "#e6dcc4", wood2: "#d3c7a8", inset: "#b98a3a", panel: "#efe7d2" })] },
        { id: "b.night", name: "المنضدة والمصباح", type: "nightstand", pos: [-0.75, -2.6], rot: 0, cost: 2, variants: [
          V("a", "جوز", { wood: "#6b4528", wood2: "#5a3820", shade: "#e9b86a" }), V("b", "أبنوس", { wood: "#2b1b12", wood2: "#1f130c", shade: "#4fd1c5" }), V("c", "بلوط", { wood: "#b9854a", wood2: "#a2733c", shade: "#ff9a7a" })] },
        { id: "b.curt", name: "الستائر", type: "curtains", pos: [-1.6, -2.9], y: 0.4, rot: 0, cost: 3, variants: CURT },
        { id: "b.art", name: "اللوحة", type: "art", pos: [2.2, -2.93], y: 1.3, rot: 0, cost: 2, variants: ART }] }
  ];
})();
