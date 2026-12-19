/*
 * DATA (portable): the "lost things" levels. A scene is 700 x 900 units (y down). `rows` are the surfaces things stand on (the art draws a shelf,
 * ledge or floor there); `targets` are the things to find, placed on a row at x (the core works out y from the thing's base).
 *   AL.Data.THINGS[id]: name = tray label, base = distance from the drawing's centre to its lowest point, r = tap radius, all at scale 1.
 *   cover = how much clutter stands in front of the targets (0 = none, 1 = a lot), seed = the clutter's random seed.
 * Kotlin: the same lists as JSON; the clutter is drawn by the art layer (or baked into one background image per level).
 */
var AL = window.AL = window.AL || {};
AL.Data = AL.Data || {};

AL.Data.THINGS = {
  key: { name: "مفتاح", base: 15, r: 40 }, book: { name: "كتاب", base: 35, r: 38 }, lamp: { name: "مصباح", base: 45, r: 36 },
  clock: { name: "ساعة", base: 43, r: 40 }, mirror: { name: "مرآة", base: 48, r: 34 }, dallah: { name: "دلّة قهوة", base: 46, r: 40 },
  glasses: { name: "نظارة", base: 22, r: 42 }, pen: { name: "قلم", base: 6, r: 44 }, candle: { name: "شمعة", base: 46, r: 34 },
  hourglass: { name: "ساعة رملية", base: 45, r: 34 }, globe: { name: "كرة أرضية", base: 44, r: 36 }, inkwell: { name: "محبرة", base: 41, r: 38 },
  wateringcan: { name: "مرشّة", base: 38, r: 42 }, lantern: { name: "فانوس", base: 45, r: 34 }, bucket: { name: "دلو", base: 44, r: 36 },
  shears: { name: "مقص", base: 28, r: 44 }, pot: { name: "أصيص", base: 47, r: 36 }, basket: { name: "سلّة", base: 41, r: 38 },
  padlock: { name: "قفل", base: 36, r: 32 }, teapot: { name: "إبريق", base: 38, r: 42 }, cup: { name: "فنجان", base: 46, r: 38 },
  plate: { name: "صحن", base: 40, r: 42 }, spoon: { name: "ملعقة", base: 12, r: 44 }, mortar: { name: "هاون", base: 42, r: 38 },
  scale: { name: "ميزان", base: 42, r: 42 }, telescope: { name: "منظار", base: 47, r: 42 }, crescent: { name: "هلال", base: 40, r: 38 },
  compass: { name: "بوصلة", base: 42, r: 38 }, map: { name: "خريطة", base: 36, r: 42 }
};

AL.Data.HIDDEN = [
  { name: "غرفة الكتب", theme: "library", seed: 11, w: 700, h: 900, cover: 0.25,
    rows: [{ y: 215, x0: 62, x1: 638 }, { y: 375, x0: 62, x1: 638 }, { y: 535, x0: 62, x1: 638 }, { y: 695, x0: 62, x1: 638 }, { y: 860, x0: 40, x1: 660 }],
    targets: [
      { id: "glasses", row: 0, x: 160, s: 1.0, rot: 0 }, { id: "candle", row: 0, x: 520, s: 0.95, rot: 0 },
      { id: "globe", row: 1, x: 330, s: 1.0, rot: 0 }, { id: "inkwell", row: 2, x: 140, s: 0.95, rot: 0 },
      { id: "pen", row: 2, x: 470, s: 1.0, rot: -14 }, { id: "hourglass", row: 3, x: 560, s: 1.0, rot: 0 },
      { id: "key", row: 4, x: 250, s: 1.0, rot: 20 }
    ] },
  { name: "الفناء", theme: "courtyard", seed: 23, w: 700, h: 900, cover: 0.3,
    rows: [{ y: 300, x0: 60, x1: 640 }, { y: 450, x0: 40, x1: 660 }, { y: 600, x0: 40, x1: 660 }, { y: 750, x0: 40, x1: 660 }, { y: 865, x0: 30, x1: 670 }],
    targets: [
      { id: "lantern", row: 0, x: 300, s: 0.95, rot: 0 }, { id: "padlock", row: 0, x: 560, s: 0.9, rot: 0 },
      { id: "shears", row: 1, x: 130, s: 0.95, rot: -10 }, { id: "basket", row: 1, x: 460, s: 0.95, rot: 0 },
      { id: "wateringcan", row: 2, x: 320, s: 0.95, rot: 0 }, { id: "book", row: 3, x: 560, s: 0.9, rot: -6 },
      { id: "bucket", row: 4, x: 150, s: 0.95, rot: 0 }
    ] },
  { name: "المطبخ", theme: "kitchen", seed: 37, w: 700, h: 900, cover: 0.35,
    rows: [{ y: 240, x0: 50, x1: 650 }, { y: 400, x0: 50, x1: 650 }, { y: 560, x0: 50, x1: 650 }, { y: 715, x0: 50, x1: 650 }, { y: 868, x0: 30, x1: 670 }],
    targets: [
      { id: "cup", row: 0, x: 200, s: 0.85, rot: 0 }, { id: "plate", row: 0, x: 540, s: 0.85, rot: 0 },
      { id: "teapot", row: 1, x: 410, s: 0.9, rot: 0 }, { id: "spoon", row: 2, x: 150, s: 0.9, rot: 8 },
      { id: "mortar", row: 2, x: 560, s: 0.85, rot: 0 }, { id: "scale", row: 3, x: 300, s: 0.85, rot: 0 },
      { id: "dallah", row: 4, x: 480, s: 0.85, rot: 0 }
    ] },
  { name: "سطح القصر", theme: "roof", seed: 53, w: 700, h: 900, cover: 0.45,
    rows: [{ y: 540, x0: 40, x1: 660 }, { y: 660, x0: 40, x1: 660 }, { y: 775, x0: 40, x1: 660 }, { y: 872, x0: 30, x1: 670 }],
    targets: [
      { id: "telescope", row: 0, x: 130, s: 0.8, rot: 0 }, { id: "crescent", row: 0, x: 520, s: 0.75, rot: 0 },
      { id: "compass", row: 1, x: 330, s: 0.78, rot: 0 }, { id: "map", row: 1, x: 590, s: 0.78, rot: 6 },
      { id: "clock", row: 2, x: 170, s: 0.75, rot: 0 }, { id: "mirror", row: 2, x: 460, s: 0.78, rot: 0 },
      { id: "lamp", row: 3, x: 360, s: 0.8, rot: 0 }
    ] }
];
