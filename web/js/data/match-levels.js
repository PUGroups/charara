/*
 * DATA (portable): the match-3 levels. cfg fields as in AL.Match (w, h, kinds, moves, mask, jelly, goals); `seed` is only a default,
 * the app mixes in the clock so every try starts differently. Kotlin: a JSON/asset list read at start-up.
 */
var AL = window.AL = window.AL || {};
AL.Data = AL.Data || {};

AL.Data.MATCH = [
  { name: "أول الدرب", w: 7, h: 7, kinds: 4, moves: 12, seed: 11, goals: [{ t: "score", n: 1500 }] },
  { name: "جواهر نادرة", w: 7, h: 7, kinds: 5, moves: 16, seed: 12, goals: [{ t: "color", k: 0, n: 16 }, { t: "color", k: 2, n: 14 }] },
  { name: "هلام الحلوى", w: 7, h: 7, kinds: 5, moves: 18, seed: 13,
    jelly: [".......", ".......", ".11111.", ".11111.", ".11111.", ".......", "......."], goals: [{ t: "jelly" }] },
  { name: "فانوس الليل", w: 7, h: 7, kinds: 5, moves: 16, seed: 14, goals: [{ t: "drop", n: 1 }] },
  { name: "الشرفة", w: 7, h: 7, kinds: 5, moves: 22, seed: 15,
    mask: ["##...##", "#.....#", ".......", ".......", ".......", "#.....#", "##...##"], goals: [{ t: "score", n: 2200 }, { t: "color", k: 3, n: 18 }] },
  { name: "صفّا هلام", w: 7, h: 8, kinds: 5, moves: 26, seed: 16,
    jelly: [".......", ".......", "1111111", ".22222.", ".......", ".......", ".......", "......."], goals: [{ t: "jelly" }] },
  { name: "فانوسان", w: 7, h: 8, kinds: 5, moves: 22, seed: 17, goals: [{ t: "drop", n: 2 }, { t: "color", k: 1, n: 12 }] },
  { name: "النافورة", w: 8, h: 8, kinds: 6, moves: 24, seed: 18,
    mask: ["...##...", "...##...", "........", "........", "........", "........", "........", "........"], goals: [{ t: "color", k: 0, n: 14 }, { t: "color", k: 4, n: 14 }, { t: "color", k: 5, n: 14 }] },
  { name: "طوق الهلام", w: 7, h: 8, kinds: 5, moves: 18, seed: 19,
    jelly: [".......", ".11111.", ".1...1.", ".1...1.", ".1...1.", ".11111.", ".......", "......."], goals: [{ t: "jelly" }] },
  { name: "الممرّ الطويل", w: 7, h: 9, kinds: 5, moves: 24, seed: 20,
    jelly: [".......", ".......", ".......", "..111..", "..121..", "..111..", ".......", ".......", "......."], goals: [{ t: "drop", n: 2 }, { t: "jelly" }] },
  { name: "كنز الجواهر", w: 8, h: 8, kinds: 6, moves: 22, seed: 21, goals: [{ t: "color", k: 1, n: 18 }, { t: "color", k: 2, n: 18 }, { t: "color", k: 3, n: 18 }] },
  { name: "سجّادة الحلوى", w: 8, h: 8, kinds: 5, moves: 22, seed: 22,
    jelly: ["........", "..1111..", ".122221.", ".122221.", "..1111..", "........", "........", "........"], goals: [{ t: "jelly" }] },
  { name: "باب القصر", w: 8, h: 9, kinds: 6, moves: 32, seed: 23,
    mask: ["#......#", "........", "........", "........", "........", "........", "........", "........", "#......#"],
    jelly: ["........", "........", "........", "..1111..", "..1111..", "........", "........", "........", "........"], goals: [{ t: "drop", n: 3 }, { t: "jelly" }, { t: "score", n: 2500 }] }
];
