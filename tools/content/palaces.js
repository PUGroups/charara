/*
 * DATA (portable): the palaces, one for each country of the map. A theme says what a palace looks like (the lawn and the terrace, the pavilion and
 * the gates of the garden, the trees, the colours of every room, the wall looks, the tiles) and rooms.js / garden.js turn it into parts.
 */
var AL = window.AL = window.AL || {};
AL.Data = AL.Data || {};

AL.Palaces = (function () {
  const gold = "#d6a83c";
  const FLOWERS = [["#e0443a", "#f08fa0", "#fff0f0"], ["#f6c64a", "#ff9a3c", "#fff0f0"], ["#7a4bc8", "#b98ae8", "#fff0f0"], ["#f08fa0", "#e0443a", "#f6c64a"]];

  /** What a theme leaves out is the same in every palace. */
  function theme(t) {
    const d = { sand: "#e6d8b4", edge: "#c4b084", water: "#59c3e8", path: "#f1e7cc", ring: "#2a8f95", stone: "#e9e2d0", hedge: "#3d7d3a", hedgeTop: "#4f9a46", topiary: "#3f8a3a",
      bedStone: "#d9cdb0", pondWall: "#2a6a7a", pondA: "#d7cdb3", pondB: "#cbbf9f", lily: "#f6a0c0", blooms: FLOWERS, lampMetal: "#7a5a26", lampGlass: "#ffb347",
      palmA: "#3f8a3a", palmB: "#58a848", bushA: "#3f8a3a", bushB: "#4a9a42", wall: "#e4d6b4", wallTop: gold, blue: "#2a5fb0", stoneA: "#e2cf9e", stoneB: "#cdb482", accent: "#2aa8a0",
      dome: "#2f8a8e", kioskFloor: "#7b1f2e", shift: 0 };
    Object.keys(d).forEach(function (k) { if (t[k] === undefined) t[k] = d[k]; });
    return t;
  }

  // ---------------------------------------------------------------- 1. al-Andalus: sand-coloured plaster, turquoise tiles, a court with a fountain
  const ANDALUS = theme({
    id: "andalus", name: "قصر الأندلس", sub: "أقواس وزليج وماء", country: "andalus", pre: "", shift: 0, curvy: true,
    world: { lawn: { y: -0.7, r: 90, a: "#6fa84a", b: "#639a41", stripe: 2.4 }, terrace: { a: "#efe2c0", b: "#e0cfa2", c: "#cdb27a" }, sky: { top: "#86bde6", horizon: "#e3f0f3" }, light: { sky: "#eaf3ff", ground: "#7d7650", sun: "#fff0d2" } },
    kiosk: "dome", gate: "lantern",
    tree: function (P, G, x, z, k, kind, q, rt) {
      if (q === 3) { if (kind < 0.7) G.fruitTree(P, x, z, k, rt, "#4b9a3e", "#3d8a36", "#f08a1c"); else G.cypress(P, x, z, k); }
      else if (q === 2) { if (kind < 0.45) G.blossomTree(P, x, z, k); else if (kind < 0.8) G.roundTree(P, x, z, k, "#4b9a3e", "#3d8a36"); else G.cypress(P, x, z, k); }
      else { if (kind < 0.5) G.roundTree(P, x, z, k, kind < 0.25 ? "#3f8a3a" : "#4f9a42", "#3d7d36"); else G.cypress(P, x, z, k); }
    },
    names: { majlis: ["المجلس", "ركن الضيافة"], library: ["المكتبة", "كتب وقراءة"], court: ["الفناء", "نافورة وحديقة"], bedroom: ["غرفة النوم", "راحة وسكينة"],
      dining: ["قاعة الطعام", "مائدة وضيافة"], lounge: ["قاعة الجلوس", "جلسة هادئة"], terrace: ["الشرفة", "هواء وأزهار"] },
    areas: [{ kind: "dining", price: 8 }, { kind: "terrace", price: 12 }],
    rooms: {
      majlis: { wall: "#e8d6ab", band: "#a8763e", trim: "#c99a2e", sky: "#8ec9f0", floor: { a: "#dcc497", b: "#a8763e", c: "#2f8a8e", pat: "star" } },
      library: { wall: "#d9cfae", band: "#4a3a2a", trim: "#b98a3a", sky: "#b9d8ee", floor: { a: "#b88a58", b: "#8a5f33", c: "#e0c389", pat: "check" } },
      court: { wall: "#e4cfa0", band: "#c9ab6e", trim: "#2f8a8e", sky: "#7cc4ee", floor: { a: "#e7d7b0", b: "#cdb783", c: "#2a7f93", pat: "star" } },
      bedroom: { wall: "#e9dcc0", band: "#8a6a4a", trim: "#c99a2e", sky: "#a6c9ee", floor: { a: "#c9a572", b: "#9b6a36", c: "#e7d3a2", pat: "check" } },
      dining: { wall: "#ead9b4", band: "#6b4528", trim: "#c99a2e", sky: "#9cc8ee", floor: { a: "#e3d2a4", b: "#b88a58", c: "#a8323f", pat: "diamond" } },
      lounge: { wall: "#e6d2a8", band: "#2a7f86", trim: "#d6a83c", sky: "#8ec9f0", floor: { a: "#dcc497", b: "#8a5f33", c: "#2f8a8e", pat: "zellige" } },
      terrace: { wall: "#e4cfa0", band: "#c9ab6e", trim: "#2f8a8e", sky: "#7cc4ee", floor: { a: "#e7d7b0", b: "#cdb783", c: "#2a7f93", pat: "star" } }
    },
    walls: [
      { n: "رملي ذهبي", wall: "#e8d6ab", band: "#a8763e", trim: "#c99a2e", pat: "plain" },
      { n: "فيروزي مخطّط", wall: "#d8ebe6", band: "#2a7f86", trim: "#d6a83c", acc: "#8cc9c4", pat: "stripes" },
      { n: "قرميدي مزخرف", wall: "#e6c3b0", band: "#8e4a3a", trim: "#d6a83c", acc: "#d6a83c", tile2: "#f2dccb", pat: "tiles" },
      { n: "أزرق بقناطر", wall: "#d6dff0", band: "#2a3f7a", trim: "#d6a83c", acc: "#e8c564", niche: "#2f4a8f", pat: "arches" },
      { n: "زمردي بإطارات", wall: "#2f5d46", wall2: "#3b6f55", band: "#1f3d2e", trim: "#d6a83c", acc: "#c9b36a", pat: "panels" },
      { n: "عنابي بقناطر", wall: "#6e2433", band: "#3d1420", trim: "#d6a83c", acc: "#d6a83c", niche: "#4d1a26", pat: "arches" }],
    outWalls: [
      { n: "حجر رملي بشرفات", wall: "#e4cfa0", band: "#c9ab6e", trim: "#2f8a8e", pat: "plain" },
      { n: "قرميد فيروزي", wall: "#efe3c2", band: "#2a7f93", trim: "#2f8a8e", acc: "#2a8f95", pat: "tiles" },
      { n: "عقود بيضاء", wall: "#f1ece0", band: "#d9d0b8", trim: "#c9a24a", acc: "#d9d0b8", niche: "#bfb59a", pat: "arches" },
      { n: "سور شجيرات", wall: "#3d7a3a", band: "#2f6a32", trim: "#6b4a2a", acc: "#4f9a46", pat: "hedge" }],
    floors: [
      { n: "زليج نجمي", a: "#dcc497", b: "#a8763e", c: "#2f8a8e", pat: "star" },
      { n: "معيّن ذهبي", a: "#efe3c0", b: "#cdb27a", c: "#b9892b", pat: "diamond" },
      { n: "شطرنج بنّي", a: "#c9a572", b: "#9b6a36", c: "#e7d3a2", pat: "check" },
      { n: "خشب باركيه", a: "#b9854a", b: "#8a5a2a", c: "#d6a566", pat: "planks" },
      { n: "رخام أبيض", a: "#efece4", b: "#d9d5c8", c: "#b8b2a0", pat: "marble" },
      { n: "فسيفساء ملوّنة", a: "#2f8a8e", b: "#d6a83c", c: "#b4342d", pat: "mosaic" }],
    paving: [
      { n: "حجر منقوش", a: "#e7d7b0", b: "#cdb783", c: "#2a7f93", pat: "star" },
      { n: "بلاط أحمر", a: "#c98a5a", b: "#b0703f", c: "#e6c9a0", pat: "check" },
      { n: "حصى مرصوف", a: "#bfae8a", b: "#a69571", c: "#d8cba8", pat: "mosaic" },
      { n: "رخام وردي", a: "#e7d3c8", b: "#d3bcae", c: "#b8a090", pat: "marble" },
      { n: "زليج فيروزي", a: "#e8e0c8", b: "#2a8f95", c: "#d6a83c", pat: "zellige" },
      { n: "معيّن حجري", a: "#e0d6b8", b: "#c4b88e", c: "#8a7a52", pat: "diamond" }],
    shape: { c1: "#e6dcc0", c2: "#2f8a8e", c3: gold }
  });

  // ---------------------------------------------------------------- 2. Algeria: whitewashed walls, cobalt blue, terracotta, olive trees
  const ALGERIA = theme({
    id: "algeria", name: "قصر الجزائر", sub: "قصبة بيضاء وزرقة البحر", country: "algeria", pre: "dz.", shift: 1,
    world: { lawn: { y: -0.7, r: 90, a: "#86a653", b: "#7a9a49", stripe: 2.4 }, terrace: { a: "#f4f1e8", b: "#e4ded0", c: "#bdb7a3" }, sky: { top: "#78b4e4", horizon: "#e4f1f6" }, light: { sky: "#eaf3ff", ground: "#8a7f58", sun: "#fff4dc" } },
    kiosk: "qubba", gate: "arch", blue: "#2a5fb0", sand: "#efe6cc", edge: "#c9bd9a", water: "#4fb8e4", path: "#f6f1e3", ring: "#2a5fb0", stone: "#f2ede0", bedStone: "#f2ede0",
    pondWall: "#2a5fb0", pondA: "#f2ede0", pondB: "#dcd5c3", lily: "#f08fb8", lampMetal: "#2f3b5a", lampGlass: "#ffc86a", wall: "#f1ece0", wallTop: "#2a5fb0", hedge: "#4d7f3c", hedgeTop: "#609a4c",
    palmA: "#4a8a3a", palmB: "#62a04a", bushA: "#6f9a4a", bushB: "#7fa858",
    blooms: [["#d6407a", "#f08fb8", "#fff0f0"], ["#f6c64a", "#ff9a3c", "#fff0f0"], ["#e0443a", "#f08fa0", "#fff0f0"], ["#7a4bc8", "#b98ae8", "#fff0f0"]],
    tree: function (P, G, x, z, k, kind, q, rt) {
      if (kind < 0.45) G.oliveTree(P, x, z, k); else if (kind < 0.62) G.cypress(P, x, z, k);
      else if (kind < 0.82) G.fruitTree(P, x, z, k, rt, "#4b9a3e", "#3d8a36", "#f08a1c"); else G.blossomTree(P, x, z, k, "#e8689a", "#d6407a");
    },
    names: { majlis: ["المجلس", "ركن الضيافة"], library: ["المكتبة", "كتب وقراءة"], court: ["وسط الدار", "ساحة البيت"], bedroom: ["غرفة النوم", "راحة وسكينة"],
      dining: ["قاعة الطعام", "مائدة وضيافة"], lounge: ["قاعة الجلوس", "جلسة هادئة"], terrace: ["السطح", "سماء وقصبة"] },
    areas: [{ kind: "terrace", price: 10 }, { kind: "lounge", price: 14 }],
    rooms: {
      majlis: { wall: "#f3efe4", band: "#2a5fb0", trim: "#d6a83c", sky: "#8ec9f0", floor: { a: "#c9754a", b: "#b0613a", c: "#f1e3c6", pat: "diamond" } },
      library: { wall: "#efe9d8", band: "#2f3b5a", trim: "#b98a3a", sky: "#b9d8ee", floor: { a: "#b9854a", b: "#8a5a2a", c: "#d6a566", pat: "planks" } },
      court: { wall: "#f1ece0", band: "#2a5fb0", trim: "#2a5fb0", sky: "#7cc4ee", floor: { a: "#f4f0e4", b: "#2a5fb0", c: "#d6a83c", pat: "star" } },
      bedroom: { wall: "#f3ece0", band: "#8a6a4a", trim: "#d6a83c", sky: "#a6c9ee", floor: { a: "#e3d2b0", b: "#b89a68", c: "#f4ead2", pat: "check" } },
      dining: { wall: "#f1ead8", band: "#a8603a", trim: "#d6a83c", sky: "#9cc8ee", floor: { a: "#c9754a", b: "#a85a34", c: "#f1e3c6", pat: "herring" } },
      lounge: { wall: "#f2eadb", band: "#1f4e9a", trim: "#d6a83c", sky: "#8ec9f0", floor: { a: "#f4f0e4", b: "#1f4e9a", c: "#6fb0e0", pat: "zellige" } },
      terrace: { wall: "#f1ece0", band: "#2a5fb0", trim: "#2a5fb0", sky: "#7cc4ee", floor: { a: "#c98a5a", b: "#b0703f", c: "#e6c9a0", pat: "check" } }
    },
    walls: [
      { n: "أبيض بشريط أزرق", wall: "#f6f2e8", band: "#2a5fb0", trim: "#d6a83c", pat: "plain" },
      { n: "أزرق مبلّط", wall: "#dfe8f3", band: "#1f4e9a", trim: "#d6a83c", acc: "#2a5fb0", tile2: "#f4f7fb", pat: "tiles" },
      { n: "طيني دافئ بقناطر", wall: "#ead2b4", band: "#a8603a", trim: "#d6a83c", acc: "#c9a24a", niche: "#b5714a", pat: "arches" },
      { n: "زيتوني مخطّط", wall: "#d7ddc0", band: "#5b6b2a", trim: "#d6a83c", acc: "#a3b062", pat: "stripes" },
      { n: "أزرق ليلي بإطارات", wall: "#27408a", wall2: "#31509f", band: "#172a5e", trim: "#e8c564", acc: "#e8c564", pat: "panels" },
      { n: "وردي فاتح بقناطر", wall: "#f1d5d0", band: "#b5566a", trim: "#d6a83c", acc: "#d6a83c", niche: "#c98a90", pat: "arches" }],
    outWalls: [
      { n: "سور أبيض بشرفات", wall: "#f1ece0", band: "#d9d0b8", trim: "#2a5fb0", pat: "plain" },
      { n: "بلاط أزرق", wall: "#f4f0e4", band: "#1f4e9a", trim: "#2a5fb0", acc: "#2a5fb0", pat: "tiles" },
      { n: "عقود بيضاء", wall: "#f7f4ec", band: "#e0d9c4", trim: "#2a5fb0", acc: "#e0d9c4", niche: "#2a5fb0", pat: "arches" },
      { n: "سور شجيرات", wall: "#4d7f3c", band: "#3d6a30", trim: "#6b4a2a", acc: "#609a4c", pat: "hedge" }],
    floors: [
      { n: "بلاط أزرق وأبيض", a: "#f4f0e4", b: "#2a5fb0", c: "#d6a83c", pat: "star" },
      { n: "تراكوتا", a: "#c9754a", b: "#b0613a", c: "#f1e3c6", pat: "diamond" },
      { n: "سمكة بنيّة", a: "#b9854a", b: "#8a5a2a", c: "#d6a566", pat: "herring" },
      { n: "رخام أبيض", a: "#f1eee6", b: "#dcd8cc", c: "#b8b2a0", pat: "marble" },
      { n: "زليج أزرق", a: "#f4f0e4", b: "#1f4e9a", c: "#6fb0e0", pat: "zellige" },
      { n: "فسيفساء ملوّنة", a: "#1f4e9a", b: "#e0a82e", c: "#b4342d", pat: "mosaic" }],
    paving: [
      { n: "تراكوتا مرصوفة", a: "#c98a5a", b: "#b0703f", c: "#e6c9a0", pat: "check" },
      { n: "نجمة زرقاء", a: "#f4f0e4", b: "#2a5fb0", c: "#d6a83c", pat: "star" },
      { n: "حجر أبيض", a: "#efe9da", b: "#dcd5c3", c: "#b8b2a0", pat: "marble" },
      { n: "حصى مرصوف", a: "#c9bf9f", b: "#b0a684", c: "#e0d8bc", pat: "mosaic" },
      { n: "زليج أبيض وأزرق", a: "#f4f0e4", b: "#1f4e9a", c: "#6fb0e0", pat: "zellige" },
      { n: "آجر مائل", a: "#d08a5a", b: "#b0703f", c: "#e6c9a0", pat: "herring" }],
    shape: { c1: "#f4f0e6", c2: "#2a5fb0", c3: gold }
  });

  // ---------------------------------------------------------------- 3. Egypt: sandstone, lapis and turquoise, palms and a lotus pond
  const EGYPT = theme({
    id: "egypt", name: "قصر مصر", sub: "حجر رملي ونخيل ولوتس", country: "egypt", pre: "eg.", shift: 2,
    world: { lawn: { y: -0.7, r: 90, a: "#86a858", b: "#7a9c4e", stripe: 2.4 }, terrace: { a: "#eedcae", b: "#decb94", c: "#c4a96c" }, sky: { top: "#7db8e6", horizon: "#f0ecda" }, light: { sky: "#f4f2ea", ground: "#8e7e52", sun: "#fff0c8" } },
    kiosk: "pavilion", gate: "pylon", sand: "#ecd9a8", edge: "#c4aa78", water: "#4fc0d8", path: "#f2e6c4", ring: "#2aa8a0", stone: "#e2cf9e", bedStone: "#e2cf9e",
    pondWall: "#2a8a8a", pondA: "#e2cf9e", pondB: "#cdb482", lily: "#f0a0c8", lampMetal: "#8a5a1f", lampGlass: "#ffb347", wall: "#e2cf9e", wallTop: gold,
    stoneA: "#e8d6a6", stoneB: "#cdb482", accent: "#2aa8a0", palmA: "#3f8a3a", palmB: "#5aa848", bushA: "#5a9040", bushB: "#6aa04a",
    tree: function (P, G, x, z, k, kind, q, rt) {
      if (kind < 0.42) P.push.apply(P, G.place(G.palm, x, G.Y, z, 1.1 + k * 0.4));
      else if (kind < 0.75) G.roundTree(P, x, z, k, "#3d7d36", "#2f6e3a");
      else if (kind < 0.9) G.fruitTree(P, x, z, k, rt, "#4b9a3e", "#3d8a36", "#c9302c"); else G.cypress(P, x, z, k);
    },
    names: { majlis: ["القاعة الكبرى", "ضيافة وفخامة"], library: ["دار الكتب", "كتب وقراءة"], court: ["الحديقة", "نخيل وماء"], bedroom: ["الحجرة", "راحة وسكينة"],
      dining: ["قاعة الطعام", "مائدة وضيافة"], lounge: ["قاعة الجلوس", "جلسة هادئة"], terrace: ["الرواق", "أعمدة ونخيل"] },
    areas: [{ kind: "terrace", price: 12 }, { kind: "dining", price: 16 }],
    rooms: {
      majlis: { wall: "#ecdcb0", band: "#2f5fa0", trim: "#d6a83c", sky: "#8ec9f0", floor: { a: "#e3cf9e", b: "#c9b27a", c: "#2f5fa0", pat: "check" } },
      library: { wall: "#e4d6b0", band: "#5a3820", trim: "#b98a3a", sky: "#b9d8ee", floor: { a: "#b88a58", b: "#8a5f33", c: "#e0c389", pat: "herring" } },
      court: { wall: "#e2cf9e", band: "#2aa8a0", trim: "#2aa8a0", sky: "#7cc4ee", floor: { a: "#e8d6a6", b: "#cdb482", c: "#2aa8a0", pat: "diamond" } },
      bedroom: { wall: "#efe3c4", band: "#b8985a", trim: "#d6a83c", sky: "#a6c9ee", floor: { a: "#d8c08a", b: "#b89a62", c: "#f0e2b8", pat: "check" } },
      dining: { wall: "#ecdcb4", band: "#1c3f94", trim: "#d6a83c", sky: "#9cc8ee", floor: { a: "#e3cf9e", b: "#1c3f94", c: "#d6a83c", pat: "star" } },
      lounge: { wall: "#ead8ac", band: "#a5472a", trim: "#d6a83c", sky: "#8ec9f0", floor: { a: "#e8d6a6", b: "#c9a24a", c: "#2aa8a0", pat: "zellige" } },
      terrace: { wall: "#e2cf9e", band: "#2aa8a0", trim: "#2aa8a0", sky: "#7cc4ee", floor: { a: "#e8d6a6", b: "#cdb482", c: "#1c3f94", pat: "star" } }
    },
    walls: [
      { n: "رملي بشريط لازوردي", wall: "#ecdcb0", band: "#2f5fa0", trim: "#d6a83c", pat: "plain" },
      { n: "تركوازي مخطّط", wall: "#d6ece6", band: "#1f8f8a", trim: "#d6a83c", acc: "#5cc4bc", pat: "stripes" },
      { n: "طين محروق مبلّط", wall: "#e8c9a8", band: "#a5472a", trim: "#d6a83c", acc: "#c9863a", tile2: "#f2dcc0", pat: "tiles" },
      { n: "لازوردي بإطارات", wall: "#1c3f94", wall2: "#2a54b0", band: "#0f2a66", trim: "#e8c564", acc: "#e8c564", pat: "panels" },
      { n: "عاجي بقناطر", wall: "#f2e8d0", band: "#b8985a", trim: "#d6a83c", acc: "#d6a83c", niche: "#c9b078", pat: "arches" },
      { n: "أخضر بردي مخطّط", wall: "#cfe0b8", band: "#4a7a3a", trim: "#d6a83c", acc: "#8cb066", pat: "stripes" }],
    outWalls: [
      { n: "حجر رملي بشرفات", wall: "#e8d6a6", band: "#cdb482", trim: "#2aa8a0", pat: "plain" },
      { n: "بلاط تركوازي", wall: "#efe3c2", band: "#1f8f8a", trim: "#2aa8a0", acc: "#2aa8a0", pat: "tiles" },
      { n: "عقود عاجية", wall: "#f2e8d0", band: "#d9ccaa", trim: "#d6a83c", acc: "#d9ccaa", niche: "#c9b078", pat: "arches" },
      { n: "سور شجيرات", wall: "#3d7a3a", band: "#2f6a32", trim: "#6b4a2a", acc: "#4f9a46", pat: "hedge" }],
    floors: [
      { n: "رقعة رملية", a: "#e3cf9e", b: "#c9b27a", c: "#2f5fa0", pat: "check" },
      { n: "نجمة لازوردية", a: "#e8d6a6", b: "#1c3f94", c: "#d6a83c", pat: "star" },
      { n: "سمكة خشبية", a: "#b88a58", b: "#8a5f33", c: "#e0c389", pat: "herring" },
      { n: "حجر أبيض", a: "#efe9da", b: "#d8d0b8", c: "#b8b2a0", pat: "marble" },
      { n: "زليج ذهبي", a: "#e8d6a6", b: "#c9a24a", c: "#2aa8a0", pat: "zellige" },
      { n: "فسيفساء النيل", a: "#2aa8a0", b: "#1c3f94", c: "#e0b030", pat: "mosaic" }],
    paving: [
      { n: "حجر رملي", a: "#e8d6a6", b: "#cdb482", c: "#2aa8a0", pat: "diamond" },
      { n: "نجمة لازوردية", a: "#e8d6a6", b: "#1c3f94", c: "#d6a83c", pat: "star" },
      { n: "رقعة رملية", a: "#e3cf9e", b: "#c9b27a", c: "#2f5fa0", pat: "check" },
      { n: "رخام عاجي", a: "#f0e8d0", b: "#dcd0b0", c: "#b8a880", pat: "marble" },
      { n: "حصى النيل", a: "#cbbd98", b: "#b4a57e", c: "#e0d4b2", pat: "mosaic" },
      { n: "آجر مائل", a: "#d8b878", b: "#b89658", c: "#ecd8a8", pat: "herring" }],
    shape: { c1: "#e8d6a6", c2: "#2aa8a0", c3: gold }
  });

  // ---------------------------------------------------------------- 4. ash-Sham: black and white banded stone (ablaq), a pointed dome, lemon trees
  const SHAM = theme({
    id: "sham", name: "قصر الشام", sub: "حجر أبلق وياسمين", country: "sham", pre: "sh.", shift: 3,
    world: { lawn: { y: -0.7, r: 90, a: "#6aa650", b: "#5e9a44", stripe: 2.4 }, terrace: { a: "#f3efe4", b: "#3a3a3e", c: "#bdb7a3", pat: "check" }, sky: { top: "#80bce8", horizon: "#e6f1f4" }, light: { sky: "#eaf3ff", ground: "#7d7650", sun: "#fff0d2" } },
    kiosk: "ablaq", gate: "stripe", sand: "#efe8d6", edge: "#b9b2a0", water: "#58c3e8", path: "#f3efe4", ring: "#2a2a2e", stone: "#efe9da", bedStone: "#efe9da",
    pondWall: "#3a3a3e", pondA: "#efe9da", pondB: "#2a2a2e", lily: "#fff0f0", lampMetal: "#2f2b27", lampGlass: "#ffc86a", wall: "#e8e1ce", wallTop: "#2a2a2e", kioskFloor: "#c9bfa6",
    palmA: "#3f8a3a", palmB: "#58a848", bushA: "#4a9a42", bushB: "#58a84a",
    blooms: [["#fff0f0", "#f6e7a8", "#ffffff"], ["#e0443a", "#f08fa0", "#fff0f0"], ["#f6c64a", "#ff9a3c", "#fff0f0"], ["#f08fa0", "#fff0f0", "#e0443a"]],
    tree: function (P, G, x, z, k, kind, q, rt) {
      if (kind < 0.32) G.fruitTree(P, x, z, k, rt, "#4b9a3e", "#3d8a36", "#f2d23c");
      else if (kind < 0.5) G.fruitTree(P, x, z, k, rt, "#4b9a3e", "#3d8a36", "#d9382e");
      else if (kind < 0.72) G.blossomTree(P, x, z, k, "#f6f0f0", "#e8e0e0"); else G.cypress(P, x, z, k);
    },
    names: { majlis: ["المجلس", "ركن الضيافة"], library: ["المكتبة", "كتب وقراءة"], court: ["البحرة", "نافورة الدار"], bedroom: ["غرفة النوم", "راحة وسكينة"],
      dining: ["قاعة الطعام", "مائدة وضيافة"], lounge: ["قاعة الجلوس", "جلسة هادئة"], terrace: ["الشرفة", "هواء وياسمين"] },
    areas: [{ kind: "lounge", price: 14 }, { kind: "dining", price: 18 }],
    rooms: {
      majlis: { wall: "#efe6d0", band: "#2a2a2e", trim: "#c99a2e", sky: "#8ec9f0", floor: { a: "#f1ece0", b: "#3a3a3e", c: "#b9892b", pat: "check" } },
      library: { wall: "#e8dcc0", band: "#4a3a2a", trim: "#b98a3a", sky: "#b9d8ee", floor: { a: "#b88a58", b: "#8a5f33", c: "#e0c389", pat: "herring" } },
      court: { wall: "#efe9da", band: "#2a2a2e", trim: "#2a2a2e", sky: "#7cc4ee", floor: { a: "#efe9da", b: "#3a3a3e", c: "#b9892b", pat: "diamond" } },
      bedroom: { wall: "#f0d9d4", band: "#8e5a52", trim: "#c99a2e", sky: "#a6c9ee", floor: { a: "#e3d2b0", b: "#b89a68", c: "#f4ead2", pat: "check" } },
      dining: { wall: "#efe6d0", band: "#6b4a2e", trim: "#c99a2e", sky: "#9cc8ee", floor: { a: "#f1ece0", b: "#cfc6ae", c: "#8a7a52", pat: "marble" } },
      lounge: { wall: "#f2eadb", band: "#24407a", trim: "#d6a83c", sky: "#8ec9f0", floor: { a: "#e8e0c8", b: "#24407a", c: "#d6a83c", pat: "zellige" } },
      terrace: { wall: "#efe9da", band: "#2a2a2e", trim: "#2a2a2e", sky: "#7cc4ee", floor: { a: "#efe9da", b: "#3a3a3e", c: "#b9892b", pat: "check" } }
    },
    walls: [
      { n: "أبلق أبيض وأسود", wall: "#f2eee2", band: "#2a2a2e", trim: "#d6a83c", acc: "#3a3a3e", pat: "stripes" },
      { n: "وردي دمشقي بقناطر", wall: "#f0d5cf", band: "#8e4a52", trim: "#d6a83c", acc: "#d6a83c", niche: "#b5687a", pat: "arches" },
      { n: "كريمي بإطارات خشبية", wall: "#efe1c0", wall2: "#f6ecd4", band: "#6b4a2e", trim: "#d6a83c", acc: "#b98a3a", pat: "panels" },
      { n: "أخضر داكن مبلّط", wall: "#cfe3d6", band: "#1f5d46", trim: "#d6a83c", acc: "#1f7a5a", tile2: "#f2f6f3", pat: "tiles" },
      { n: "أزرق بقناطر", wall: "#d6dff0", band: "#24407a", trim: "#d6a83c", acc: "#e8c564", niche: "#2f4a8f", pat: "arches" },
      { n: "رمادي حجري", wall: "#d9d9d4", band: "#5a5a60", trim: "#d6a83c", pat: "plain" }],
    outWalls: [
      { n: "حجر أبلق", wall: "#efe9da", band: "#2a2a2e", trim: "#2a2a2e", pat: "plain" },
      { n: "بلاط أخضر", wall: "#efe9da", band: "#1f5d46", trim: "#1f7a5a", acc: "#1f7a5a", pat: "tiles" },
      { n: "عقود بيضاء", wall: "#f1ece0", band: "#d9d0b8", trim: "#c9a24a", acc: "#d9d0b8", niche: "#2a2a2e", pat: "arches" },
      { n: "سور ياسمين", wall: "#3d7a3a", band: "#2f6a32", trim: "#6b4a2a", acc: "#58a84a", pat: "hedge" }],
    floors: [
      { n: "رخام أبلق", a: "#f1ece0", b: "#3a3a3e", c: "#b9892b", pat: "check" },
      { n: "سمكة خشبية", a: "#b88a58", b: "#8a5f33", c: "#e0c389", pat: "herring" },
      { n: "معيّن رخامي", a: "#efe9da", b: "#3a3a3e", c: "#b9892b", pat: "diamond" },
      { n: "رخام كريمي", a: "#f1ece0", b: "#cfc6ae", c: "#8a7a52", pat: "marble" },
      { n: "زليج أزرق", a: "#e8e0c8", b: "#24407a", c: "#d6a83c", pat: "zellige" },
      { n: "فسيفساء دمشقية", a: "#1f7a5a", b: "#b5566a", c: "#e0b030", pat: "mosaic" }],
    paving: [
      { n: "رخام أبلق", a: "#efe9da", b: "#3a3a3e", c: "#b9892b", pat: "check" },
      { n: "معيّن رخامي", a: "#efe9da", b: "#2a2a2e", c: "#b9892b", pat: "diamond" },
      { n: "حجر أبيض", a: "#f1ece0", b: "#d9d0b8", c: "#b8b2a0", pat: "marble" },
      { n: "حصى مرصوف", a: "#c9bf9f", b: "#b0a684", c: "#e0d8bc", pat: "mosaic" },
      { n: "نجمة رخامية", a: "#efe9da", b: "#c9b27a", c: "#2a2a2e", pat: "star" },
      { n: "آجر مائل", a: "#d2b48a", b: "#b0906a", c: "#ecd8b8", pat: "herring" }],
    shape: { c1: "#efe9da", c2: "#7c838a", c3: gold }
  });

  // ---------------------------------------------------------------- 5. Palestine: Jerusalem stone, red cross-stitch (tatreez), olive groves, blue glass of Hebron
  const PALESTINE = theme({
    id: "palestine", name: "قصر فلسطين", sub: "حجر القدس وزيتون وتطريز", country: "palestine", pre: "ps.", shift: 4,
    world: { lawn: { y: -0.7, r: 90, a: "#7fa84f", b: "#739c46", stripe: 2.4 }, terrace: { a: "#efe6cf", b: "#e0d3b2", c: "#c9b88e" }, sky: { top: "#7cbfec", horizon: "#e8f1ee" }, light: { sky: "#eaf3ff", ground: "#807656", sun: "#fff1d6" } },
    kiosk: "dome", gate: "arch", blue: "#2f6f8f", dome: "#9aa3a8", kioskFloor: "#c9bfa6", sand: "#efe6cf", edge: "#bfae86", water: "#55bfe4", path: "#f3ecd8", ring: "#8e2a22", stone: "#efe6cf", bedStone: "#e6dcc0",
    pondWall: "#6b7f3a", pondA: "#e6dcc0", pondB: "#cbbd98", lily: "#f6a0c0", lampMetal: "#4a3a22", lampGlass: "#ffc067", wall: "#e8dcc0", wallTop: "#8e2a22",
    palmA: "#4a8a3a", palmB: "#62a04a", bushA: "#5f8f42", bushB: "#6e9e4c",
    blooms: [["#c4392f", "#e8786a", "#fff0f0"], ["#fff0f0", "#f6e7a8", "#ffffff"], ["#f6c64a", "#ff9a3c", "#fff0f0"], ["#7a4bc8", "#b98ae8", "#fff0f0"]],
    tree: function (P, G, x, z, k, kind, q, rt) {
      if (kind < 0.55) G.oliveTree(P, x, z, k); else if (kind < 0.7) G.cypress(P, x, z, k);
      else if (kind < 0.86) G.fruitTree(P, x, z, k, rt, "#4b9a3e", "#3d8a36", "#f08a1c"); else G.blossomTree(P, x, z, k, "#f6f0f0", "#e8e0e0");
    },
    names: { majlis: ["الديوان", "قهوة وضيافة"], library: ["المكتبة", "كتب القدس"], court: ["الحوش", "ساحة الدار وزيتونة"], bedroom: ["غرفة النوم", "راحة وسكينة"],
      dining: ["قاعة الطعام", "زيت وزعتر وخبز"], lounge: ["قاعة الجلوس", "جلسة هادئة"], terrace: ["السطح", "سماء وأسوار"] },
    areas: [{ kind: "terrace", price: 16 }, { kind: "dining", price: 20 }],
    rooms: {
      majlis: { wall: "#efe4c8", band: "#a23b2c", trim: "#c99a2e", sky: "#8ec9f0", floor: { a: "#e8dcc0", b: "#c9b88e", c: "#a23b2c", pat: "star" } },
      library: { wall: "#e6dcc0", band: "#3d4a2a", trim: "#b98a3a", sky: "#b9d8ee", floor: { a: "#b88a58", b: "#8a5f33", c: "#e0c389", pat: "herring" } },
      court: { wall: "#eadfc4", band: "#2f6f8f", trim: "#2f6f8f", sky: "#7cc4ee", floor: { a: "#efe6cf", b: "#c9b88e", c: "#6b8a3a", pat: "diamond" } },
      bedroom: { wall: "#f0e6d0", band: "#8a6a4a", trim: "#c99a2e", sky: "#a6c9ee", floor: { a: "#e3d2b0", b: "#b89a68", c: "#f4ead2", pat: "check" } },
      dining: { wall: "#efe2c0", band: "#5a6b2a", trim: "#c99a2e", sky: "#9cc8ee", floor: { a: "#f1e9d6", b: "#2a5fa0", c: "#b4342d", pat: "star" } },
      lounge: { wall: "#ecdcc0", band: "#8e2a22", trim: "#d6a83c", sky: "#8ec9f0", floor: { a: "#e8dcc0", b: "#a23b2c", c: "#1f6e57", pat: "mosaic" } },
      terrace: { wall: "#eadfc4", band: "#c9b88e", trim: "#6b8a3a", sky: "#7cc4ee", floor: { a: "#efe6cf", b: "#d9ccaa", c: "#6b8a3a", pat: "check" } }
    },
    walls: [
      { n: "حجر القدس", wall: "#efe4c8", band: "#a8895a", trim: "#c99a2e", pat: "plain" },
      { n: "تطريز أحمر", wall: "#f3ead4", band: "#8e2a22", trim: "#d6a83c", acc: "#c4533f", pat: "stripes" },
      { n: "زجاج الخليل الأزرق", wall: "#d8e6f0", band: "#1f4e9a", trim: "#d6a83c", acc: "#3f7fc4", tile2: "#f3f7fb", pat: "tiles" },
      { n: "زيتوني بقناطر", wall: "#dfe3c4", band: "#5a6b2a", trim: "#d6a83c", acc: "#a3b062", niche: "#7a8a45", pat: "arches" },
      { n: "فخّار الخليل", wall: "#ecd2b6", band: "#a5472a", trim: "#d6a83c", acc: "#c9863a", tile2: "#f6e4cf", pat: "tiles" },
      { n: "أخضر ليلي بإطارات", wall: "#2c4a3a", wall2: "#37604b", band: "#1d3328", trim: "#e8c564", acc: "#e8c564", pat: "panels" }],
    outWalls: [
      { n: "سور حجري بشرفات", wall: "#e8dcc0", band: "#c9b88e", trim: "#8e2a22", pat: "plain" },
      { n: "بلاط أزرق", wall: "#efe6cf", band: "#1f4e9a", trim: "#2f6f8f", acc: "#2f6f8f", pat: "tiles" },
      { n: "عقود بيضاء", wall: "#f3eddc", band: "#d9ccaa", trim: "#c9a24a", acc: "#d9ccaa", niche: "#b5a47c", pat: "arches" },
      { n: "سور زيتون", wall: "#5d7f3e", band: "#4a6a30", trim: "#6b4a2a", acc: "#7a9a56", pat: "hedge" }],
    floors: [
      { n: "بلاط عتيق بنجمة", a: "#f1e9d6", b: "#2a5fa0", c: "#b4342d", pat: "star" },
      { n: "فسيفساء أريحا", a: "#c9a24a", b: "#8e2a22", c: "#2f6f4a", pat: "mosaic" },
      { n: "حجر القدس", a: "#efe6cf", b: "#d9ccaa", c: "#b8a880", pat: "marble" },
      { n: "خشب الزيتون", a: "#b9854a", b: "#8a5a2a", c: "#d6a566", pat: "planks" },
      { n: "معيّن حجري", a: "#e8dcc0", b: "#c9b88e", c: "#a23b2c", pat: "diamond" },
      { n: "سمكة خشبية", a: "#b88a58", b: "#8a5f33", c: "#e0c389", pat: "herring" }],
    paving: [
      { n: "حجر مرصوف", a: "#cbbd98", b: "#b4a57e", c: "#e0d4b2", pat: "mosaic" },
      { n: "نجمة حجرية", a: "#efe6cf", b: "#c9b88e", c: "#a23b2c", pat: "star" },
      { n: "بلاط أحمر", a: "#c98a5a", b: "#b0703f", c: "#e6c9a0", pat: "check" },
      { n: "رخام عاجي", a: "#f0e8d0", b: "#dcd0b0", c: "#b8a880", pat: "marble" },
      { n: "معيّن حجري", a: "#e8dcc0", b: "#c9b88e", c: "#8a7a52", pat: "diamond" },
      { n: "آجر مائل", a: "#d8b878", b: "#b89658", c: "#ecd8a8", pat: "herring" }],
    shape: { c1: "#efe6cf", c2: "#6b7f3a", c3: gold }
  });

  // ---------------------------------------------------------------- 6. Gaza: sea blue and sand, terracotta, orange groves and palms
  const GAZA = theme({
    id: "gaza", name: "قصر غزة", sub: "بحر ورمل وبرتقال ونخيل", country: "gaza", pre: "gz.", shift: 5,
    world: { lawn: { y: -0.7, r: 90, a: "#86ac50", b: "#7aa046", stripe: 2.4 }, terrace: { a: "#efe0b8", b: "#e1cf9c", c: "#c8b17a" }, sky: { top: "#78c0ee", horizon: "#f1eeda" }, light: { sky: "#f4f2ea", ground: "#8e7e52", sun: "#fff0c8" } },
    kiosk: "loggia", gate: "lantern", blue: "#2a7fb8", dome: "#8fa6b2", kioskFloor: "#d6c9a6", sand: "#f0e2b8", edge: "#c9b07c", water: "#4fc0e8", path: "#f4ead0", ring: "#2a7fb8", stone: "#e9dcb4", bedStone: "#e1cf9c",
    stoneA: "#e8d6a6", stoneB: "#cdb482", accent: "#2a8fc4",
    pondWall: "#2a7fb8", pondA: "#e8d6a6", pondB: "#cdb482", lily: "#f0a0c8", lampMetal: "#6a4a1f", lampGlass: "#ffb347", wall: "#e8d6a6", wallTop: "#2a7fb8",
    palmA: "#3f8a3a", palmB: "#5aa848", bushA: "#5f9a40", bushB: "#6eaa4a",
    blooms: [["#d6407a", "#f08fb8", "#fff0f0"], ["#fff0f0", "#f6e7a8", "#ffffff"], ["#f6c64a", "#ff9a3c", "#fff0f0"], ["#e0443a", "#f08fa0", "#fff0f0"]],
    tree: function (P, G, x, z, k, kind, q, rt) {
      if (kind < 0.36) P.push.apply(P, G.place(G.palm, x, G.Y, z, 1.1 + k * 0.4));
      else if (kind < 0.72) G.fruitTree(P, x, z, k, rt, "#4b9a3e", "#3d8a36", "#f08a1c");
      else if (kind < 0.88) G.oliveTree(P, x, z, k); else G.cypress(P, x, z, k);
    },
    names: { majlis: ["الديوان", "قهوة وضيافة"], library: ["المكتبة", "كتب وقراءة"], court: ["الفناء", "ساحة الدار وبرتقال"], bedroom: ["غرفة النوم", "راحة وسكينة"],
      dining: ["قاعة الطعام", "مائدة وضيافة"], lounge: ["قاعة الجلوس", "جلسة هادئة"], terrace: ["الشرفة", "بحر ونسيم"] },
    areas: [{ kind: "terrace", price: 18 }, { kind: "lounge", price: 22 }],
    rooms: {
      majlis: { wall: "#efe0b8", band: "#2a7fb8", trim: "#d6a83c", sky: "#8ec9f0", floor: { a: "#e8d6a6", b: "#c9b27a", c: "#2a7fb8", pat: "check" } },
      library: { wall: "#e4d6b0", band: "#5a3820", trim: "#b98a3a", sky: "#b9d8ee", floor: { a: "#b88a58", b: "#8a5f33", c: "#e0c389", pat: "planks" } },
      court: { wall: "#ecdcb0", band: "#e0883a", trim: "#2a7fb8", sky: "#7cc4ee", floor: { a: "#efe3c0", b: "#2a7fb8", c: "#e0883a", pat: "diamond" } },
      bedroom: { wall: "#f0e6cc", band: "#8a6a4a", trim: "#d6a83c", sky: "#a6c9ee", floor: { a: "#d8c08a", b: "#b89a62", c: "#f0e2b8", pat: "check" } },
      dining: { wall: "#eedfb6", band: "#c9632f", trim: "#d6a83c", sky: "#9cc8ee", floor: { a: "#c98a5a", b: "#b0703f", c: "#e6c9a0", pat: "herring" } },
      lounge: { wall: "#ecdcb4", band: "#1f6e8a", trim: "#d6a83c", sky: "#8ec9f0", floor: { a: "#e8d6a6", b: "#1f6e8a", c: "#d6a83c", pat: "zellige" } },
      terrace: { wall: "#ecdcb0", band: "#c9ab6e", trim: "#2a7fb8", sky: "#7cc4ee", floor: { a: "#efe3c0", b: "#d9c999", c: "#2a7fb8", pat: "star" } }
    },
    walls: [
      { n: "رملي بشريط بحري", wall: "#efe0b8", band: "#2a7fb8", trim: "#d6a83c", pat: "plain" },
      { n: "أزرق بحري مخطّط", wall: "#d6e8f0", band: "#1f6e8a", trim: "#d6a83c", acc: "#6fb8d8", pat: "stripes" },
      { n: "برتقالي دافئ مبلّط", wall: "#f0d6b0", band: "#c9632f", trim: "#d6a83c", acc: "#e0883a", tile2: "#f8e8cc", pat: "tiles" },
      { n: "فخّار غزة بقناطر", wall: "#ead2b4", band: "#a8603a", trim: "#d6a83c", acc: "#c9a24a", niche: "#b5714a", pat: "arches" },
      { n: "أزرق ليلي بإطارات", wall: "#1f4a7a", wall2: "#2a5c90", band: "#12304f", trim: "#e8c564", acc: "#e8c564", pat: "panels" },
      { n: "كريمي بقناطر", wall: "#f2e8d0", band: "#b8985a", trim: "#d6a83c", acc: "#d6a83c", niche: "#c9b078", pat: "arches" }],
    outWalls: [
      { n: "حجر رملي بشرفات", wall: "#e8d6a6", band: "#cdb482", trim: "#2a7fb8", pat: "plain" },
      { n: "بلاط بحري", wall: "#efe3c2", band: "#1f6e8a", trim: "#2a7fb8", acc: "#2a8fc4", pat: "tiles" },
      { n: "عقود عاجية", wall: "#f2e8d0", band: "#d9ccaa", trim: "#d6a83c", acc: "#d9ccaa", niche: "#c9b078", pat: "arches" },
      { n: "سور شجيرات", wall: "#3d7a3a", band: "#2f6a32", trim: "#6b4a2a", acc: "#4f9a46", pat: "hedge" }],
    floors: [
      { n: "رقعة رملية", a: "#e8d6a6", b: "#c9b27a", c: "#2a7fb8", pat: "check" },
      { n: "نجمة بحرية", a: "#efe3c0", b: "#1f6e8a", c: "#d6a83c", pat: "star" },
      { n: "سمكة خشبية", a: "#b88a58", b: "#8a5f33", c: "#e0c389", pat: "herring" },
      { n: "حجر أبيض", a: "#efe9da", b: "#d8d0b8", c: "#b8b2a0", pat: "marble" },
      { n: "زليج أزرق", a: "#e8e0c8", b: "#1f6e8a", c: "#d6a83c", pat: "zellige" },
      { n: "فسيفساء الميناء", a: "#2a8fc4", b: "#e0883a", c: "#efe3c0", pat: "mosaic" }],
    paving: [
      { n: "حجر رملي", a: "#e8d6a6", b: "#cdb482", c: "#2a8fc4", pat: "diamond" },
      { n: "نجمة بحرية", a: "#efe3c0", b: "#1f6e8a", c: "#d6a83c", pat: "star" },
      { n: "رقعة رملية", a: "#e3cf9e", b: "#c9b27a", c: "#2a7fb8", pat: "check" },
      { n: "رخام عاجي", a: "#f0e8d0", b: "#dcd0b0", c: "#b8a880", pat: "marble" },
      { n: "حصى البحر", a: "#cbbd98", b: "#b4a57e", c: "#e0d4b2", pat: "mosaic" },
      { n: "آجر مائل", a: "#d8b878", b: "#b89658", c: "#ecd8a8", pat: "herring" }],
    shape: { c1: "#eadcb4", c2: "#2a8fc4", c3: gold }
  });

  // ---------------------------------------------------------------- 7. Iraq: baked brick, turquoise glaze, date palms along the river
  const IRAQ = theme({
    id: "iraq", name: "قصر العراق", sub: "آجر ونخيل ودجلة", country: "iraq", pre: "iq.", shift: 6,
    world: { lawn: { y: -0.7, r: 90, a: "#7fa64c", b: "#739a42", stripe: 2.4 }, terrace: { a: "#ecd5a6", b: "#dcc08a", c: "#c2a06a" }, sky: { top: "#7ec0ea", horizon: "#f3ecd4" }, light: { sky: "#f4f0e2", ground: "#8a7650", sun: "#ffe8bc" } },
    kiosk: "loggia", gate: "pylon", blue: "#1f4e9a", dome: "#2aa7b5", kioskFloor: "#d9b886", sand: "#ead3a4", edge: "#bf9f68", water: "#4dbfe0", path: "#f2e4c0", ring: "#1f6fa0", stone: "#e8d4a6", bedStone: "#dcc08a",
    stoneA: "#dcb27a", stoneB: "#b98a52", accent: "#2aa7b5",
    pondWall: "#2a8fa0", pondA: "#dcb27a", pondB: "#b98a52", lily: "#f0a0c8", lampMetal: "#5a3e1c", lampGlass: "#ffb347", wall: "#d9b27c", wallTop: "#2aa7b5",
    palmA: "#3f8a3a", palmB: "#5aa848", bushA: "#5f9a40", bushB: "#6eaa4a",
    blooms: [["#e0443a", "#f08fa0", "#fff0f0"], ["#fff0f0", "#f6e7a8", "#ffffff"], ["#f6c64a", "#ff9a3c", "#fff0f0"], ["#7a4bc8", "#b98ae8", "#fff0f0"]],
    tree: function (P, G, x, z, k, kind, q, rt) {
      if (kind < 0.5) P.push.apply(P, G.place(G.palm, x, G.Y, z, 1.1 + k * 0.4));
      else if (kind < 0.76) G.fruitTree(P, x, z, k, rt, "#4b9a3e", "#3d8a36", "#c4392f");
      else if (kind < 0.9) G.roundTree(P, x, z, k, "#5a9a46", "#4a8a3a"); else G.cypress(P, x, z, k);
    },
    names: { majlis: ["الديوان", "شاي وضيافة"], library: ["المكتبة", "بيت الحكمة"], court: ["الحوش", "نخلة ونافورة"], bedroom: ["غرفة النوم", "راحة وسكينة"],
      dining: ["قاعة الطعام", "مائدة وضيافة"], lounge: ["قاعة الجلوس", "جلسة هادئة"], terrace: ["السطح", "دجلة والنخيل"] },
    areas: [{ kind: "dining", price: 14 }, { kind: "terrace", price: 16 }],
    rooms: {
      majlis: { wall: "#ecd8ac", band: "#1f6e8a", trim: "#c99a2e", sky: "#8ec9f0", floor: { a: "#e0c48e", b: "#b98a52", c: "#2aa7b5", pat: "star" } },
      library: { wall: "#e2d0a6", band: "#4a3220", trim: "#b98a3a", sky: "#b9d8ee", floor: { a: "#b88a58", b: "#8a5f33", c: "#e0c389", pat: "planks" } },
      court: { wall: "#e8d3a4", band: "#2aa7b5", trim: "#1f4e9a", sky: "#7cc4ee", floor: { a: "#efe0b8", b: "#1f6fa0", c: "#d6a83c", pat: "star" } },
      bedroom: { wall: "#efe1c0", band: "#8a6a4a", trim: "#c99a2e", sky: "#a6c9ee", floor: { a: "#dcc497", b: "#b89a68", c: "#f2e6c8", pat: "check" } },
      dining: { wall: "#ecd9ae", band: "#a8603a", trim: "#d6a83c", sky: "#9cc8ee", floor: { a: "#c98a5a", b: "#a85a34", c: "#efe0b8", pat: "herring" } },
      lounge: { wall: "#e8d4a8", band: "#1f4e9a", trim: "#d6a83c", sky: "#8ec9f0", floor: { a: "#e8d6a6", b: "#1f4e9a", c: "#2aa7b5", pat: "zellige" } },
      terrace: { wall: "#e8d3a4", band: "#c9ab6e", trim: "#2aa7b5", sky: "#7cc4ee", floor: { a: "#efe0b8", b: "#d6bd84", c: "#2aa7b5", pat: "check" } }
    },
    walls: [
      { n: "آجر دجلة", wall: "#ecd5a8", band: "#a86f3a", trim: "#c99a2e", pat: "plain" },
      { n: "فيروزي مخطّط", wall: "#d6ebe8", band: "#1f7f8a", trim: "#d6a83c", acc: "#6fc4c8", pat: "stripes" },
      { n: "آجر مزخرف", wall: "#e8c9a0", band: "#8e4a2a", trim: "#d6a83c", acc: "#c9863a", tile2: "#f4dcc0", pat: "tiles" },
      { n: "لازورد بقناطر", wall: "#d2dcf0", band: "#1f3f8a", trim: "#d6a83c", acc: "#e8c564", niche: "#2f4a8f", pat: "arches" },
      { n: "فيروزي ليلي بإطارات", wall: "#1f5a66", wall2: "#2a6e7c", band: "#103a44", trim: "#e8c564", acc: "#e8c564", pat: "panels" },
      { n: "كريمي بقناطر", wall: "#f1e4c4", band: "#b8985a", trim: "#d6a83c", acc: "#d6a83c", niche: "#c9b078", pat: "arches" }],
    outWalls: [
      { n: "سور آجري بشرفات", wall: "#dcb27a", band: "#b98a52", trim: "#2aa7b5", pat: "plain" },
      { n: "بلاط فيروزي", wall: "#efe3c2", band: "#1f7f8a", trim: "#2aa7b5", acc: "#2aa7b5", pat: "tiles" },
      { n: "عقود عاجية", wall: "#f2e8d0", band: "#d9ccaa", trim: "#d6a83c", acc: "#d9ccaa", niche: "#c9b078", pat: "arches" },
      { n: "سور نخيل", wall: "#3d7a3a", band: "#2f6a32", trim: "#6b4a2a", acc: "#4f9a46", pat: "hedge" }],
    floors: [
      { n: "نجمة فيروزية", a: "#e8d6a6", b: "#1f7f8a", c: "#d6a83c", pat: "star" },
      { n: "آجر مائل", a: "#c98a5a", b: "#a85a34", c: "#efe0b8", pat: "herring" },
      { n: "رخام عاجي", a: "#efe9da", b: "#d8d0b8", c: "#b8b2a0", pat: "marble" },
      { n: "خشب النخيل", a: "#b9854a", b: "#8a5a2a", c: "#d6a566", pat: "planks" },
      { n: "معيّن لازوردي", a: "#efe3c0", b: "#1f4e9a", c: "#d6a83c", pat: "diamond" },
      { n: "فسيفساء بابل", a: "#1f4e9a", b: "#d6a83c", c: "#2aa7b5", pat: "mosaic" }],
    paving: [
      { n: "آجر مرصوف", a: "#d8b878", b: "#b89658", c: "#ecd8a8", pat: "check" },
      { n: "نجمة آجرية", a: "#efe0b8", b: "#b98a52", c: "#2aa7b5", pat: "star" },
      { n: "حجر دجلة", a: "#e3cf9e", b: "#c9b27a", c: "#8a7a52", pat: "diamond" },
      { n: "رخام عاجي", a: "#f0e8d0", b: "#dcd0b0", c: "#b8a880", pat: "marble" },
      { n: "حصى النهر", a: "#cbbd98", b: "#b4a57e", c: "#e0d4b2", pat: "mosaic" },
      { n: "آجر مائل", a: "#c98a5a", b: "#b0703f", c: "#e6c9a0", pat: "herring" }],
    shape: { c1: "#e8d3a4", c2: "#2aa7b5", c3: gold }
  });

  // ---------------------------------------------------------------- 8. Yemen: tall mud-brick houses with white bands, coloured fan lights, coffee and sidr trees
  const YEMEN = theme({
    id: "yemen", name: "قصر اليمن", sub: "أبراج طينية وبنّ", country: "yemen", pre: "ye.", shift: 7,
    world: { lawn: { y: -0.7, r: 90, a: "#7ea24a", b: "#729642", stripe: 2.4 }, terrace: { a: "#efd9b4", b: "#e0c394", c: "#c7a574" }, sky: { top: "#74b8e8", horizon: "#f5eedb" }, light: { sky: "#f4f0e4", ground: "#8a7452", sun: "#ffe6b8" } },
    kiosk: "tower", gate: "arch", blue: "#a8452f", dome: "#a8452f", kioskFloor: "#e6cfa6", sand: "#ecd5ac", edge: "#b5865a", water: "#52bde0", path: "#f3e5c4", ring: "#a8452f", stone: "#ecd7ae", bedStone: "#dcbf8f",
    stoneA: "#c98f62", stoneB: "#a06a42", accent: "#2f8a4a",
    pondWall: "#a8452f", pondA: "#e6cfa6", pondB: "#c98f62", lily: "#f0a0c8", lampMetal: "#5a3e1c", lampGlass: "#ffb347", wall: "#d9b88a", wallTop: "#a8452f",
    palmA: "#3f8a3a", palmB: "#58a848", bushA: "#6a9a42", bushB: "#7aaa50",
    blooms: [["#c4392f", "#e8786a", "#fff0f0"], ["#f6c64a", "#ff9a3c", "#fff0f0"], ["#fff0f0", "#f6e7a8", "#ffffff"], ["#7a4bc8", "#b98ae8", "#fff0f0"]],
    tree: function (P, G, x, z, k, kind, q, rt) {
      if (kind < 0.3) P.push.apply(P, G.place(G.palm, x, G.Y, z, 1.1 + k * 0.4));
      else if (kind < 0.6) G.roundTree(P, x, z, k, "#6a9a40", "#5a8a36");
      else if (kind < 0.84) G.fruitTree(P, x, z, k, rt, "#4b9a3e", "#3d8a36", "#b5322a"); else G.cypress(P, x, z, k);
    },
    names: { majlis: ["المفرج", "بنّ وضيافة"], library: ["المكتبة", "كتب وقراءة"], court: ["الحوش", "شجرة سدر وماء"], bedroom: ["غرفة النوم", "راحة وسكينة"],
      dining: ["قاعة الطعام", "مائدة وضيافة"], lounge: ["قاعة الجلوس", "جلسة هادئة"], terrace: ["السطح", "أبراج وجبال"] },
    areas: [{ kind: "lounge", price: 14 }, { kind: "terrace", price: 16 }],
    rooms: {
      majlis: { wall: "#f4ecd8", band: "#a8452f", trim: "#d6a83c", sky: "#8ec9f0", floor: { a: "#e8d2a6", b: "#a8452f", c: "#2f8a4a", pat: "diamond" } },
      library: { wall: "#eadcb8", band: "#4a3220", trim: "#b98a3a", sky: "#b9d8ee", floor: { a: "#b88a58", b: "#8a5f33", c: "#e0c389", pat: "herring" } },
      court: { wall: "#eed6aa", band: "#c98f62", trim: "#2f8a4a", sky: "#7cc4ee", floor: { a: "#efdfba", b: "#c98f62", c: "#a8452f", pat: "check" } },
      bedroom: { wall: "#f2e8d0", band: "#8a6a4a", trim: "#c99a2e", sky: "#a6c9ee", floor: { a: "#dcc497", b: "#b89a68", c: "#f4ead2", pat: "check" } },
      dining: { wall: "#efdcb6", band: "#8e4a2a", trim: "#d6a83c", sky: "#9cc8ee", floor: { a: "#c98a5a", b: "#a85a34", c: "#efe0b8", pat: "mosaic" } },
      lounge: { wall: "#f0e2c0", band: "#2a5fa0", trim: "#d6a83c", sky: "#8ec9f0", floor: { a: "#e8d6a6", b: "#2a5fa0", c: "#d6402f", pat: "zellige" } },
      terrace: { wall: "#eed6aa", band: "#d6bd84", trim: "#a8452f", sky: "#7cc4ee", floor: { a: "#efdfba", b: "#d9c18c", c: "#a8452f", pat: "star" } }
    },
    walls: [
      { n: "جصّ أبيض بشريط أحمر", wall: "#f6f0e0", band: "#a8452f", trim: "#d6a83c", pat: "plain" },
      { n: "قمريّة ملوّنة", wall: "#f0e2c0", band: "#2a5fa0", trim: "#d6a83c", acc: "#d6402f", tile2: "#f8f0dc", pat: "tiles" },
      { n: "طين صنعاء بقناطر", wall: "#e2bc90", band: "#8e4a2a", trim: "#d6a83c", acc: "#c98f62", niche: "#b5714a", pat: "arches" },
      { n: "أخضر مخطّط", wall: "#dde6c6", band: "#3d6a30", trim: "#d6a83c", acc: "#a3b062", pat: "stripes" },
      { n: "عنّابي بإطارات", wall: "#6e2a2a", wall2: "#7e3636", band: "#3d1818", trim: "#e8c564", acc: "#e8c564", pat: "panels" },
      { n: "كريمي بقناطر", wall: "#f3e8d0", band: "#b8985a", trim: "#d6a83c", acc: "#d6a83c", niche: "#c9b078", pat: "arches" }],
    outWalls: [
      { n: "سور طيني بشرفات", wall: "#d9b88a", band: "#b5865a", trim: "#f7f4ec", pat: "plain" },
      { n: "بلاط أحمر", wall: "#f1e6cc", band: "#a8452f", trim: "#a8452f", acc: "#a8452f", pat: "tiles" },
      { n: "عقود بيضاء", wall: "#f6f1e4", band: "#e0d6bc", trim: "#a8452f", acc: "#e0d6bc", niche: "#c9b78a", pat: "arches" },
      { n: "سور شجيرات", wall: "#4d7f3c", band: "#3d6a30", trim: "#6b4a2a", acc: "#609a4c", pat: "hedge" }],
    floors: [
      { n: "معيّن أحمر", a: "#e8d2a6", b: "#a8452f", c: "#2f8a4a", pat: "diamond" },
      { n: "حجر صنعاء", a: "#e3cf9e", b: "#c9b27a", c: "#a8452f", pat: "check" },
      { n: "سمكة خشبية", a: "#b88a58", b: "#8a5f33", c: "#e0c389", pat: "herring" },
      { n: "رخام أبيض", a: "#f1eee6", b: "#dcd8cc", c: "#b8b2a0", pat: "marble" },
      { n: "زليج أزرق", a: "#e8e0c8", b: "#2a5fa0", c: "#d6402f", pat: "zellige" },
      { n: "فسيفساء ملوّنة", a: "#2f8a4a", b: "#d6a83c", c: "#a8452f", pat: "mosaic" }],
    paving: [
      { n: "حجر مرصوف", a: "#d9c18c", b: "#b89a62", c: "#ecdcb0", pat: "check" },
      { n: "نجمة طينية", a: "#efdfba", b: "#c98f62", c: "#a8452f", pat: "star" },
      { n: "حصى الجبل", a: "#c9bf9f", b: "#b0a684", c: "#e0d8bc", pat: "mosaic" },
      { n: "رخام عاجي", a: "#f0e8d0", b: "#dcd0b0", c: "#b8a880", pat: "marble" },
      { n: "معيّن حجري", a: "#e0d6b8", b: "#c4b88e", c: "#8a7a52", pat: "diamond" },
      { n: "آجر مائل", a: "#c98a5a", b: "#b0703f", c: "#e6c9a0", pat: "herring" }],
    shape: { c1: "#e6cfa6", c2: "#a8452f", c3: gold }
  });

  // ---------------------------------------------------------------- 9. Morocco: zellige, rammed earth, green tiled roofs, orange trees
  const MOROCCO = theme({
    id: "morocco", name: "قصر المغرب", sub: "رياض وزليج وبرتقال", country: "morocco", pre: "ma.", shift: 8,
    world: { lawn: { y: -0.7, r: 90, a: "#7aa84c", b: "#6e9c42", stripe: 2.4 }, terrace: { a: "#f0e2c0", b: "#e0cfa2", c: "#c9b27a" }, sky: { top: "#78b8e6", horizon: "#f6efdc" }, light: { sky: "#f4f2ea", ground: "#7d7650", sun: "#fff0d2" } },
    kiosk: "hiproof", gate: "lantern", blue: "#1f4e9a", dome: "#1f7a4a", kioskFloor: "#2f8a8e", sand: "#ecd9ae", edge: "#b8a070", water: "#4fbde8", path: "#f4e8cc", ring: "#1f7a4a", stone: "#efe6cf", bedStone: "#e0cfa2",
    stoneA: "#f1e6cc", stoneB: "#d4bd8c", accent: "#1f7a4a",
    pondWall: "#1f7a4a", pondA: "#f1e6cc", pondB: "#d4bd8c", lily: "#f0a0c8", lampMetal: "#6a4a1f", lampGlass: "#ffb347", wall: "#d9a577", wallTop: "#1f7a4a",
    palmA: "#3f8a3a", palmB: "#58a848", bushA: "#4f8f3f", bushB: "#5e9f4a",
    blooms: [["#d6407a", "#f08fb8", "#fff0f0"], ["#fff0f0", "#f6e7a8", "#ffffff"], ["#f6c64a", "#ff9a3c", "#fff0f0"], ["#e0443a", "#f08fa0", "#fff0f0"]],
    tree: function (P, G, x, z, k, kind, q, rt) {
      if (kind < 0.42) G.fruitTree(P, x, z, k, rt, "#4b9a3e", "#3d8a36", "#f08a1c");
      else if (kind < 0.62) G.oliveTree(P, x, z, k);
      else if (kind < 0.82) P.push.apply(P, G.place(G.palm, x, G.Y, z, 1.1 + k * 0.4));
      else if (kind < 0.92) G.cypress(P, x, z, k); else G.blossomTree(P, x, z, k, "#f6f0f0", "#e8e0e0");
    },
    names: { majlis: ["الصالون", "شاي بالنعناع"], library: ["المكتبة", "كتب القرويين"], court: ["الرياض", "نافورة وبرتقال"], bedroom: ["غرفة النوم", "راحة وسكينة"],
      dining: ["قاعة الطعام", "مائدة وضيافة"], lounge: ["قاعة الجلوس", "جلسة هادئة"], terrace: ["السطح", "أسطح وزليج"] },
    areas: [{ kind: "dining", price: 15 }, { kind: "terrace", price: 17 }],
    rooms: {
      majlis: { wall: "#f1e2c2", band: "#1f7a4a", trim: "#d6a83c", sky: "#8ec9f0", floor: { a: "#efe3c0", b: "#1f7a4a", c: "#b4342d", pat: "zellige" } },
      library: { wall: "#e6d8b4", band: "#4a3220", trim: "#b98a3a", sky: "#b9d8ee", floor: { a: "#b9854a", b: "#8a5a2a", c: "#d6a566", pat: "planks" } },
      court: { wall: "#f2e6c8", band: "#1f4e9a", trim: "#1f7a4a", sky: "#7cc4ee", floor: { a: "#f4efe0", b: "#1f4e9a", c: "#d6a83c", pat: "star" } },
      bedroom: { wall: "#f4e8d0", band: "#8a6a4a", trim: "#c99a2e", sky: "#a6c9ee", floor: { a: "#e3d2b0", b: "#b89a68", c: "#f4ead2", pat: "check" } },
      dining: { wall: "#f1dfb8", band: "#a8452f", trim: "#d6a83c", sky: "#9cc8ee", floor: { a: "#c9754a", b: "#a85a34", c: "#efe0b8", pat: "herring" } },
      lounge: { wall: "#f0e0b8", band: "#b4342d", trim: "#d6a83c", sky: "#8ec9f0", floor: { a: "#e8d6a6", b: "#b4342d", c: "#1f7a4a", pat: "mosaic" } },
      terrace: { wall: "#e8d0a0", band: "#d9bd84", trim: "#1f7a4a", sky: "#7cc4ee", floor: { a: "#efe3c0", b: "#d6bd84", c: "#1f7a4a", pat: "diamond" } }
    },
    walls: [
      { n: "جصّ أبيض بشريط أخضر", wall: "#f6f0e0", band: "#1f7a4a", trim: "#d6a83c", pat: "plain" },
      { n: "زليج فاسي", wall: "#e0ecf0", band: "#1f4e9a", trim: "#d6a83c", acc: "#3f7fc4", tile2: "#f6fafb", pat: "tiles" },
      { n: "طين مراكش بقناطر", wall: "#e3b88c", band: "#a8603a", trim: "#d6a83c", acc: "#c98a5a", niche: "#b5714a", pat: "arches" },
      { n: "أخضر مخطّط", wall: "#dce8cc", band: "#1f6a3a", trim: "#d6a83c", acc: "#7fb06a", pat: "stripes" },
      { n: "أحمر مراكشي بإطارات", wall: "#7a2a2a", wall2: "#8e3636", band: "#4a1818", trim: "#e8c564", acc: "#e8c564", pat: "panels" },
      { n: "عاجي بقناطر", wall: "#f3e8d0", band: "#b8985a", trim: "#1f7a4a", acc: "#d6a83c", niche: "#c9b078", pat: "arches" }],
    outWalls: [
      { n: "سور طيني بشرفات", wall: "#d9a577", band: "#b8855a", trim: "#1f7a4a", pat: "plain" },
      { n: "زليج أخضر", wall: "#f1e6cc", band: "#1f7a4a", trim: "#1f7a4a", acc: "#1f7a4a", pat: "tiles" },
      { n: "عقود بيضاء", wall: "#f6f1e4", band: "#e0d6bc", trim: "#d6a83c", acc: "#e0d6bc", niche: "#c9b78a", pat: "arches" },
      { n: "سور شجيرات", wall: "#3d7a3a", band: "#2f6a32", trim: "#6b4a2a", acc: "#4f9a46", pat: "hedge" }],
    floors: [
      { n: "زليج نجمي", a: "#f4efe0", b: "#1f4e9a", c: "#d6a83c", pat: "star" },
      { n: "زليج أخضر", a: "#efe3c0", b: "#1f7a4a", c: "#b4342d", pat: "zellige" },
      { n: "سمكة أرز", a: "#b88a58", b: "#8a5f33", c: "#e0c389", pat: "herring" },
      { n: "رخام أبيض", a: "#efece4", b: "#d9d5c8", c: "#b8b2a0", pat: "marble" },
      { n: "معيّن ذهبي", a: "#efe3c0", b: "#cdb27a", c: "#b9892b", pat: "diamond" },
      { n: "فسيفساء فاس", a: "#1f7a4a", b: "#d6a83c", c: "#b4342d", pat: "mosaic" }],
    paving: [
      { n: "زليج الرياض", a: "#f1e6cc", b: "#1f4e9a", c: "#d6a83c", pat: "zellige" },
      { n: "نجمة خضراء", a: "#efe3c0", b: "#1f7a4a", c: "#d6a83c", pat: "star" },
      { n: "آجر مراكش", a: "#c98a5a", b: "#b0703f", c: "#e6c9a0", pat: "check" },
      { n: "رخام وردي", a: "#e7d3c8", b: "#d3bcae", c: "#b8a090", pat: "marble" },
      { n: "حصى مرصوف", a: "#bfae8a", b: "#a69571", c: "#d8cba8", pat: "mosaic" },
      { n: "معيّن حجري", a: "#e0d6b8", b: "#c4b88e", c: "#8a7a52", pat: "diamond" }],
    shape: { c1: "#f1e6cc", c2: "#1f7a4a", c3: gold }
  });

  // ---------------------------------------------------------------- 10. Tunisia: white walls and blue doors, jasmine, olive trees, painted tiles
  const TUNISIA = theme({
    id: "tunisia", name: "قصر تونس", sub: "أبيض وأزرق وياسمين", country: "tunisia", pre: "tn.", shift: 9,
    world: { lawn: { y: -0.7, r: 90, a: "#83a954", b: "#779d49", stripe: 2.4 }, terrace: { a: "#f6f1e4", b: "#e8e0cc", c: "#c9bfa4" }, sky: { top: "#70b6ea", horizon: "#f2f2ea" }, light: { sky: "#f2f4f6", ground: "#857c5a", sun: "#fff2d6" } },
    kiosk: "dome", gate: "arch", blue: "#1f6fb0", dome: "#f6f2ea", kioskFloor: "#2a6fb0", sand: "#f1ead6", edge: "#c4b890", water: "#4cc0ea", path: "#f6f2e6", ring: "#1f6fb0", stone: "#f2ede0", bedStone: "#f2ede0",
    pondWall: "#1f6fb0", pondA: "#f4efe2", pondB: "#dcd5c3", lily: "#f08fb8", lampMetal: "#2f3b5a", lampGlass: "#ffc86a", wall: "#f4f0e4", wallTop: "#1f6fb0", hedge: "#4d7f3c", hedgeTop: "#609a4c",
    palmA: "#4a8a3a", palmB: "#62a04a", bushA: "#6f9a4a", bushB: "#7fa858",
    blooms: [["#d6407a", "#f08fb8", "#fff0f0"], ["#f2c84a", "#ffdf7a", "#fff0f0"], ["#fff0f0", "#f6e7a8", "#ffffff"], ["#7a4bc8", "#b98ae8", "#fff0f0"]],
    tree: function (P, G, x, z, k, kind, q, rt) {
      if (kind < 0.38) G.oliveTree(P, x, z, k);
      else if (kind < 0.58) P.push.apply(P, G.place(G.palm, x, G.Y, z, 1.1 + k * 0.4));
      else if (kind < 0.75) G.fruitTree(P, x, z, k, rt, "#4b9a3e", "#3d8a36", "#f08a1c");
      else if (kind < 0.9) G.blossomTree(P, x, z, k, "#e8689a", "#d6407a"); else G.cypress(P, x, z, k);
    },
    names: { majlis: ["المجلس", "ضيافة وياسمين"], library: ["المكتبة", "كتب الزيتونة"], court: ["وسط الدار", "ياسمين ونافورة"], bedroom: ["غرفة النوم", "راحة وسكينة"],
      dining: ["قاعة الطعام", "مائدة وضيافة"], lounge: ["قاعة الجلوس", "جلسة هادئة"], terrace: ["السطح", "أبيض وأزرق"] },
    areas: [{ kind: "lounge", price: 15 }, { kind: "terrace", price: 17 }],
    rooms: {
      majlis: { wall: "#f6f1e4", band: "#1f6fb0", trim: "#d6a83c", sky: "#8ec9f0", floor: { a: "#f4efe0", b: "#1f6fb0", c: "#f2c84a", pat: "star" } },
      library: { wall: "#eee6d2", band: "#2f3b5a", trim: "#b98a3a", sky: "#b9d8ee", floor: { a: "#b9854a", b: "#8a5a2a", c: "#d6a566", pat: "planks" } },
      court: { wall: "#f4efe2", band: "#1f6fb0", trim: "#1f6fb0", sky: "#7cc4ee", floor: { a: "#f6f2e6", b: "#1f6fb0", c: "#f2c84a", pat: "diamond" } },
      bedroom: { wall: "#f6efe0", band: "#8a6a4a", trim: "#d6a83c", sky: "#a6c9ee", floor: { a: "#e3d2b0", b: "#b89a68", c: "#f4ead2", pat: "check" } },
      dining: { wall: "#f3ebd6", band: "#c9632f", trim: "#d6a83c", sky: "#9cc8ee", floor: { a: "#c9754a", b: "#a85a34", c: "#f1e3c6", pat: "herring" } },
      lounge: { wall: "#f4eddc", band: "#1f4e9a", trim: "#d6a83c", sky: "#8ec9f0", floor: { a: "#f4efe0", b: "#1f4e9a", c: "#2f8a70", pat: "zellige" } },
      terrace: { wall: "#f4efe2", band: "#1f6fb0", trim: "#1f6fb0", sky: "#7cc4ee", floor: { a: "#f6f2e6", b: "#d6c9a6", c: "#1f6fb0", pat: "check" } }
    },
    walls: [
      { n: "أبيض بشريط أزرق", wall: "#f8f4ea", band: "#1f6fb0", trim: "#d6a83c", pat: "plain" },
      { n: "قلالين ملوّنة", wall: "#e4eef4", band: "#1f4e9a", trim: "#d6a83c", acc: "#2f8a70", tile2: "#f8fbfd", pat: "tiles" },
      { n: "أصفر ياسميني بقناطر", wall: "#f3e4ac", band: "#b9892b", trim: "#d6a83c", acc: "#d6a83c", niche: "#c9a24a", pat: "arches" },
      { n: "أزرق مخطّط", wall: "#dbe8f2", band: "#1f6fb0", trim: "#d6a83c", acc: "#7ab0d8", pat: "stripes" },
      { n: "أزرق ليلي بإطارات", wall: "#1f3f7a", wall2: "#2a508f", band: "#122a58", trim: "#e8c564", acc: "#e8c564", pat: "panels" },
      { n: "وردي بقناطر", wall: "#f1d8d0", band: "#b5566a", trim: "#d6a83c", acc: "#d6a83c", niche: "#c98a90", pat: "arches" }],
    outWalls: [
      { n: "سور أبيض بشرفات", wall: "#f4f0e4", band: "#dcd5c3", trim: "#1f6fb0", pat: "plain" },
      { n: "بلاط أزرق", wall: "#f6f2e6", band: "#1f6fb0", trim: "#1f6fb0", acc: "#1f6fb0", pat: "tiles" },
      { n: "عقود بيضاء", wall: "#f8f5ee", band: "#e4ddc8", trim: "#1f6fb0", acc: "#e4ddc8", niche: "#1f6fb0", pat: "arches" },
      { n: "سور ياسمين", wall: "#4d7f3c", band: "#3d6a30", trim: "#6b4a2a", acc: "#609a4c", pat: "hedge" }],
    floors: [
      { n: "بلاط أزرق نجمي", a: "#f4efe0", b: "#1f6fb0", c: "#f2c84a", pat: "star" },
      { n: "معيّن أزرق", a: "#f6f2e6", b: "#1f4e9a", c: "#6fb0e0", pat: "diamond" },
      { n: "خشب الزيتون", a: "#b9854a", b: "#8a5a2a", c: "#d6a566", pat: "planks" },
      { n: "رخام أبيض", a: "#f1eee6", b: "#dcd8cc", c: "#b8b2a0", pat: "marble" },
      { n: "تراكوتا", a: "#c9754a", b: "#a85a34", c: "#f1e3c6", pat: "herring" },
      { n: "فسيفساء قرطاج", a: "#1f6fb0", b: "#f2c84a", c: "#c9632f", pat: "mosaic" }],
    paving: [
      { n: "نجمة زرقاء", a: "#f6f2e6", b: "#1f6fb0", c: "#f2c84a", pat: "star" },
      { n: "حجر أبيض", a: "#efe9da", b: "#dcd5c3", c: "#b8b2a0", pat: "marble" },
      { n: "تراكوتا مرصوفة", a: "#c98a5a", b: "#b0703f", c: "#e6c9a0", pat: "check" },
      { n: "زليج أزرق", a: "#f4efe0", b: "#1f4e9a", c: "#6fb0e0", pat: "zellige" },
      { n: "حصى مرصوف", a: "#c9bf9f", b: "#b0a684", c: "#e0d8bc", pat: "mosaic" },
      { n: "معيّن حجري", a: "#e8dcc0", b: "#c9b88e", c: "#8a7a52", pat: "diamond" }],
    shape: { c1: "#f4efe2", c2: "#1f6fb0", c3: gold }
  });

  // ---------------------------------------------------------------- 11. Saudi Arabia: Najdi mud brick with white triangles, date palms, Sadu red and black
  const SAUDI = theme({
    id: "saudi", name: "قصر السعودية", sub: "نخيل وطين نجدي", country: "saudi", pre: "sa.", shift: 10,
    world: { lawn: { y: -0.7, r: 90, a: "#86a652", b: "#7a9a48", stripe: 2.4 }, terrace: { a: "#f0dcb0", b: "#e0c894", c: "#c9ab70" }, sky: { top: "#74bbec", horizon: "#f6efd8" }, light: { sky: "#f6f2e6", ground: "#8e7a50", sun: "#ffe9b8" } },
    kiosk: "najdi", gate: "pylon", blue: "#2f7a4a", dome: "#2f7a4a", kioskFloor: "#e0c8a0", sand: "#efdcb0", edge: "#bf9f68", water: "#4cc0e6", path: "#f4e6c4", ring: "#2f7a4a", stone: "#ecd9ae", bedStone: "#e0c894",
    stoneA: "#d2a577", stoneB: "#a87a52", accent: "#2f7a4a",
    pondWall: "#a87a52", pondA: "#e0c8a0", pondB: "#c9a578", lily: "#f0a0c8", lampMetal: "#4a3a22", lampGlass: "#ffb347", wall: "#d2a577", wallTop: "#f4efe0",
    palmA: "#3f8a3a", palmB: "#5aa848", bushA: "#6a9a42", bushB: "#7aaa50",
    blooms: [["#c4392f", "#e8786a", "#fff0f0"], ["#fff0f0", "#f6e7a8", "#ffffff"], ["#f6c64a", "#ff9a3c", "#fff0f0"], ["#2f7a4a", "#7fb06a", "#fff0f0"]],
    tree: function (P, G, x, z, k, kind, q, rt) {
      if (kind < 0.55) P.push.apply(P, G.place(G.palm, x, G.Y, z, 1.1 + k * 0.4));
      else if (kind < 0.82) G.roundTree(P, x, z, k, "#7a9a4a", "#6a8a3a");
      else if (kind < 0.9) G.oliveTree(P, x, z, k); else G.cypress(P, x, z, k);
    },
    names: { majlis: ["المجلس", "دلّة وقهوة عربية"], library: ["المكتبة", "كتب وقراءة"], court: ["الحوش", "نخلة وماء"], bedroom: ["غرفة النوم", "راحة وسكينة"],
      dining: ["قاعة الطعام", "مائدة وضيافة"], lounge: ["قاعة الجلوس", "جلسة هادئة"], terrace: ["السطح", "نخيل وسماء"] },
    areas: [{ kind: "dining", price: 16 }, { kind: "terrace", price: 18 }],
    rooms: {
      majlis: { wall: "#efdcb4", band: "#a8452f", trim: "#d6a83c", sky: "#8ec9f0", floor: { a: "#e8d2a6", b: "#a8452f", c: "#2a2a2e", pat: "diamond" } },
      library: { wall: "#e4d2a8", band: "#4a3220", trim: "#b98a3a", sky: "#b9d8ee", floor: { a: "#b88a58", b: "#8a5f33", c: "#e0c389", pat: "planks" } },
      court: { wall: "#e8d0a2", band: "#a87a52", trim: "#2f7a4a", sky: "#7cc4ee", floor: { a: "#efe0b8", b: "#c9a578", c: "#2f7a4a", pat: "star" } },
      bedroom: { wall: "#f2e6c8", band: "#8a6a4a", trim: "#c99a2e", sky: "#a6c9ee", floor: { a: "#e3d2b0", b: "#b89a68", c: "#f4ead2", pat: "check" } },
      dining: { wall: "#eedcb2", band: "#6b4528", trim: "#d6a83c", sky: "#9cc8ee", floor: { a: "#c98a5a", b: "#a85a34", c: "#efe0b8", pat: "herring" } },
      lounge: { wall: "#ecd8ac", band: "#2f7a4a", trim: "#d6a83c", sky: "#8ec9f0", floor: { a: "#e8d6a6", b: "#2f7a4a", c: "#a8452f", pat: "mosaic" } },
      terrace: { wall: "#e8d0a2", band: "#d9bd84", trim: "#a8452f", sky: "#7cc4ee", floor: { a: "#efe0b8", b: "#d6bd84", c: "#a8452f", pat: "check" } }
    },
    walls: [
      { n: "طين نجدي", wall: "#e8cfa0", band: "#a87a52", trim: "#d6a83c", pat: "plain" },
      { n: "خطوط سدو", wall: "#f3e8d0", band: "#a8452f", trim: "#d6a83c", acc: "#2a2a2e", pat: "stripes" },
      { n: "روشان الحجاز بقناطر", wall: "#d9c4a0", band: "#5a3820", trim: "#d6a83c", acc: "#a87a52", niche: "#6b4528", pat: "arches" },
      { n: "أخضر مبلّط", wall: "#dce6d0", band: "#2f7a4a", trim: "#d6a83c", acc: "#7fb06a", tile2: "#f2f6ec", pat: "tiles" },
      { n: "كحلي بإطارات", wall: "#1f3a5a", wall2: "#2a4a70", band: "#12263d", trim: "#e8c564", acc: "#e8c564", pat: "panels" },
      { n: "كريمي بقناطر", wall: "#f3e8d0", band: "#b8985a", trim: "#d6a83c", acc: "#d6a83c", niche: "#c9b078", pat: "arches" }],
    outWalls: [
      { n: "سور طيني بمثلثات", wall: "#d2a577", band: "#a87a52", trim: "#f4efe0", pat: "plain" },
      { n: "بلاط أخضر", wall: "#f1e6cc", band: "#2f7a4a", trim: "#2f7a4a", acc: "#2f7a4a", pat: "tiles" },
      { n: "عقود بيضاء", wall: "#f6f1e4", band: "#e0d6bc", trim: "#d6a83c", acc: "#e0d6bc", niche: "#c9b78a", pat: "arches" },
      { n: "سور نخيل", wall: "#5d7f3e", band: "#4a6a30", trim: "#6b4a2a", acc: "#7a9a56", pat: "hedge" }],
    floors: [
      { n: "معيّن سدو", a: "#e8d2a6", b: "#a8452f", c: "#2a2a2e", pat: "diamond" },
      { n: "نجمة خضراء", a: "#efe3c0", b: "#2f7a4a", c: "#d6a83c", pat: "star" },
      { n: "خشب النخيل", a: "#b9854a", b: "#8a5a2a", c: "#d6a566", pat: "planks" },
      { n: "رخام أبيض", a: "#efece4", b: "#d9d5c8", c: "#b8b2a0", pat: "marble" },
      { n: "سمكة بنية", a: "#b88a58", b: "#8a5f33", c: "#e0c389", pat: "herring" },
      { n: "فسيفساء ملوّنة", a: "#2f7a4a", b: "#d6a83c", c: "#a8452f", pat: "mosaic" }],
    paving: [
      { n: "حجر الرمل", a: "#e8d2a6", b: "#cdb482", c: "#a8452f", pat: "diamond" },
      { n: "نجمة خضراء", a: "#efe3c0", b: "#2f7a4a", c: "#d6a83c", pat: "star" },
      { n: "آجر مرصوف", a: "#c98a5a", b: "#b0703f", c: "#e6c9a0", pat: "check" },
      { n: "رخام عاجي", a: "#f0e8d0", b: "#dcd0b0", c: "#b8a880", pat: "marble" },
      { n: "حصى الصحراء", a: "#cbbd98", b: "#b4a57e", c: "#e0d4b2", pat: "mosaic" },
      { n: "آجر مائل", a: "#d8b878", b: "#b89658", c: "#ecd8a8", pat: "herring" }],
    shape: { c1: "#ecd9ae", c2: "#2f7a4a", c3: gold }
  });

  // in the order of the journey; Palestine (al-Aqsa) and Saudi Arabia (the Kaaba) are always the last two
  const ALL = [ANDALUS, ALGERIA, EGYPT, SHAM, GAZA, IRAQ, YEMEN, MOROCCO, TUNISIA, PALESTINE, SAUDI];

  /** The world of a palace as the game wants it: lawn, terrace (a rectangle), sky and light. */
  function world(th) {
    const w = th.world, T = AL.Data.TERRACE;
    return { lawn: w.lawn, terrace: { x: T.x, z0: T.z0, z1: T.z1, y: T.y, h: T.h, a: w.terrace.a, b: w.terrace.b, c: w.terrace.c, pat: w.terrace.pat || "diamond" }, sky: w.sky, light: w.light };
  }

  return { all: ALL, world: world };
})();
