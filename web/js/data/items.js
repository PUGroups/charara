/*
 * DATA: lost things hidden in the attic, plus the two tappable machines.
 * kind "tag"  : carries a brass tag with one letter; the eight letters feed the door's letter wheel.
 * kind "gear" : a loose gear for the machine; r is its radius on the gear board.
 * x, y, rot, s place the item in scene units (1400 x 800, y down). Kotlin: data class Item(...).
 */
var AL = window.AL = window.AL || {};
AL.Data = AL.Data || {};

AL.Data.SCENE = { w: 1400, h: 800 };

AL.Data.ITEMS = [
  { id: "key",    name: "مفتاح",      kind: "tag",  letter: "ق", x: 468,  y: 470, rot: -24, s: 0.95 },
  { id: "chair",  name: "كرسي",       kind: "tag",  letter: "ل", x: 352,  y: 708, rot: 0,   s: 1 },
  { id: "lamp",   name: "مصباح",      kind: "tag",  letter: "ب", x: 800,  y: 496, rot: 0,   s: 1 },
  { id: "clock",  name: "ساعة",       kind: "tag",  letter: "ر", x: 890,  y: 214, rot: 0,   s: 1 },
  { id: "mirror", name: "مرآة",       kind: "tag",  letter: "ا", x: 1010, y: 712, rot: 38,  s: 1 },
  { id: "knob",   name: "مقبض",       kind: "tag",  letter: "د", x: 214,  y: 700, rot: 0,   s: 1 },
  { id: "book",   name: "كتاب",       kind: "tag",  letter: "ص", x: 598,  y: 356, rot: -4,  s: 0.8 },
  { id: "dallah", name: "دلّة قهوة",  kind: "tag",  letter: "ة", x: 150,  y: 190, rot: 0,   s: 0.9 },
  { id: "g0",     name: "ترس صغير",   kind: "gear", r: 20,        x: 1098, y: 712, rot: 15,  s: 1 },
  { id: "g1",     name: "ترس متوسط",  kind: "gear", r: 28,        x: 522,  y: 566, rot: 0,   s: 1 },
  { id: "g2",     name: "ترس كبير",   kind: "gear", r: 38,        x: 772,  y: 692, rot: 0,   s: 1 }
];

/** Tappable machines (scene rectangles). */
AL.Data.HOT = {
  machine: { x: 960,  y: 330, w: 200, h: 310 },
  door:    { x: 1205, y: 200, w: 180, h: 440 }
};
