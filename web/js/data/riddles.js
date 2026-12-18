/*
 * DATA: the door's riddles. q = clue, a = answer (formed from the wheel letters), note = one line shown after solving.
 * Only well-known facts about Islam, worded respectfully. The wheel letters are the eight item tags:
 * ا ب ة د ر ص ق ل  (every answer must be spellable from them, each letter used once per word; tests check this).
 */
var AL = window.AL = window.AL || {};
AL.Data = AL.Data || {};

AL.Data.RIDDLES = [
  { q: "ركنٌ من أركان الإسلام الخمسة، نؤدّيها خمس مرّات في كل يوم وليلة.",
    a: "صلاة", note: "الصلاة: الركن الثاني من أركان الإسلام بعد الشهادتين." },
  { q: "غزوةٌ كبرى وقعت في السنة الثانية للهجرة في شهر رمضان، وانتصر فيها المسلمون.",
    a: "بدر", note: "غزوة بدر الكبرى: أول معركة كبرى بين المسلمين وقريش." },
  { q: "ليلةٌ نلتمسها في العشر الأواخر من رمضان، وهي خيرٌ من ألف شهر. ليلةُ ماذا؟",
    a: "قدر", note: "ليلة القدر: ذكرها الله في سورة القدر وجعلها خيرًا من ألف شهر." },
  { q: "أطولُ سورة في القرآن الكريم، وسُمّيت باسم حيوانٍ يُعطينا الحليب. ما اسمها؟",
    a: "بقرة", note: "سورة البقرة: أطول سور القرآن الكريم." },
  { q: "الجهةُ التي يتّجه إليها المصلّون نحو الكعبة المشرّفة.",
    a: "قبلة", note: "القبلة: اتجاه الكعبة المشرّفة في مكة المكرّمة." },
  { q: "خُلُقٌ كريم اشتُهر به نبيّ الله أيّوب عليه السلام.",
    a: "صبر", note: "أثنى الله على أيّوب عليه السلام بالصبر في سورة ص." }
];
