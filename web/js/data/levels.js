/*
 * DATA (portable): the campaign. 32 levels in 4 chapters (one per room of the palace). `type` picks the game, `ref` its data:
 *   match3 -> AL.Data.MATCH[ref]   words -> AL.Data.WORDS[ref]   riddle -> AL.Data.QUIZ[ref]   hidden -> AL.Data.HIDDEN[ref]   attic -> the first game.
 * Kotlin: the same list as a resource; `type` becomes an enum that selects a Screen.
 */
var AL = window.AL = window.AL || {};
AL.Data = AL.Data || {};

AL.Data.TYPES = {
  match3: { label: "تطابق الجواهر", data: "MATCH" },
  words: { label: "عجلة الكلمات", data: "WORDS" },
  riddle: { label: "ألغاز", data: "QUIZ" },
  hidden: { label: "أشياء ضائعة", data: "HIDDEN" },
  attic: { label: "العلّية", data: null }
};

AL.Data.LEVELS = (function () {
  const spec = [
    // المجلس
    ["match3", 0], ["match3", 1], ["words", 0], ["match3", 2], ["riddle", 0], ["words", 1], ["match3", 3], ["attic", 0],
    // المكتبة
    ["match3", 4], ["words", 2], ["riddle", 1], ["match3", 5], ["hidden", 0], ["words", 3], ["match3", 6], ["riddle", 2],
    // الفناء
    ["match3", 7], ["words", 4], ["hidden", 1], ["match3", 8], ["riddle", 3], ["words", 5], ["match3", 9], ["hidden", 2],
    // غرفة النوم
    ["match3", 10], ["riddle", 4], ["words", 6], ["match3", 11], ["hidden", 3], ["words", 7], ["match3", 12], ["riddle", 5]
  ];
  return spec.map(function (p, i) {
    const t = AL.Data.TYPES[p[0]], d = t.data ? AL.Data[t.data] : null, item = d ? d[p[1]] : null;
    return { id: "L" + (i + 1), ch: Math.floor(i / 8), type: p[0], ref: p[1], name: item ? item.name : t.label };
  });
})();
