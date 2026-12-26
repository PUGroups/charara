#!/usr/bin/env python3
"""Writes assets/data/puzzles.json (the seeded puzzle levels) and puts the new levels into assets/data/levels.json.

Run from the repository root:  python3 tools/make-puzzles.py
It is safe to run again: the levels with ids N1, N2, ... are rebuilt every time; the levels L1..L32 are never touched.
"""
import json, os, sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DATA = os.path.join(ROOT, "assets", "data")

def bare(s):
    return "".join(ch for ch in s if not (0x064B <= ord(ch) <= 0x065F or ord(ch) in (0x0670, 0x0640, 0x20)))

# ---------------- proverbs ----------------
# (name, words, icons, indexes of the words that are given, note)
PROVERBS = {
    "sabr_zafar": ("من صبر ظفر", ["من", "صبر", "ظفر"], ["hourglass", "trophy"], [], "حكمة معروفة"),
    "sabr_miftah": ("الصبر مفتاح الفرج", ["الصبر", "مفتاح", "الفرج"], ["hourglass", "key", "sun"], [], "مثل معروف"),
    "talab_ilm": ("اطلب العلم ولو في الصين", ["اطلب", "العلم", "ولو", "في", "الصين"], ["search", "book", "globe"], [2], "قول مشهور في طلب العلم، ولا يثبت حديثا"),
    "ilm_sighar": ("العلم في الصغر كالنقش على الحجر", ["العلم", "في", "الصغر", "كالنقش", "على", "الحجر"], ["book", "sprout", "pen", "stone"], [1], "مثل معروف"),
    "jadda": ("من جد وجد ومن زرع حصد", ["من", "جد", "وجد", "ومن", "زرع", "حصد"], ["mountain", "sprout", "wheat"], [], "مثل معروف"),
    "qanaa": ("القناعة كنز لا يفنى", ["القناعة", "كنز", "لا", "يفنى"], ["chest", "gem", "infinity"], [], "حكمة معروفة"),
    "wiqaya": ("الوقاية خير من العلاج", ["الوقاية", "خير", "من", "العلاج"], ["shield", "cross", "heart"], [2], "مثل معروف"),
    "qawl_amal": ("لا خير في قول بلا عمل", ["لا", "خير", "في", "قول", "بلا", "عمل"], ["speech", "gear"], [], "حكمة معروفة"),
}

SHAPES = {8: (2, 4), 10: (2, 5), 12: (3, 4), 15: (3, 5), 16: (4, 4), 20: (4, 5), 24: (4, 6), 25: (5, 5)}

def proverb_cfg(key, seed):
    name, words, icons, reveal, note = PROVERBS[key]
    total = sum(len(bare(w)) for i, w in enumerate(words) if i not in reveal)
    if total not in SHAPES:
        sys.exit("%s: %d letters have no grid shape" % (key, total))
    h, w = SHAPES[total]
    return {"name": name, "words": words, "icons": icons, "reveal": reveal, "w": w, "h": h, "seed": seed, "note": note}

# ---------------- the puzzle levels ----------------
water = [
    {"name": "سقاية البستان", "colors": 4, "cap": 4, "empties": 2, "seed": 101},
    {"name": "ينابيع الواحة", "colors": 6, "cap": 4, "empties": 2, "seed": 202},
    {"name": "ماء النيل", "colors": 8, "cap": 4, "empties": 2, "seed": 303},
    {"name": "ألوان بردى", "colors": 10, "cap": 4, "empties": 2, "seed": 404},
]
nuts = [
    {"name": "ورشة الحدّاد", "colors": 4, "cap": 4, "empties": 2, "seed": 111},
    {"name": "ورشة النحّاس", "colors": 6, "cap": 4, "empties": 2, "seed": 222},
    {"name": "ورشة دمشق", "colors": 8, "cap": 4, "empties": 2, "seed": 333},
]
rects = [
    {"name": "رقعة الفسيفساء", "w": 4, "h": 4, "seed": 121, "maxArea": 6},
    {"name": "أحواش الدار", "w": 5, "h": 5, "seed": 232, "maxArea": 7},
    {"name": "رقعة الأزهر", "w": 6, "h": 6, "seed": 343, "maxArea": 8},
    {"name": "فسيفساء الأموي", "w": 7, "h": 7, "seed": 454, "maxArea": 9},
]
arrows = [
    {"name": "دروب القصبة", "w": 7, "h": 9, "seed": 131, "fill": 0.66, "minLen": 2, "maxLen": 7},
    {"name": "ممرّات الأهرام", "w": 9, "h": 12, "seed": 242, "fill": 0.70, "minLen": 2, "maxLen": 9},
    {"name": "طرق دمشق", "w": 11, "h": 15, "seed": 353, "fill": 0.72, "minLen": 2, "maxLen": 10},
]
blocks = [
    {"name": "ألواح الزخرفة", "target": 250, "seed": 141, "prefill": 0, "par": 22},
    {"name": "بلاط الزليج", "target": 500, "seed": 252, "prefill": 6, "par": 37},
    {"name": "أحجار الأموي", "target": 900, "seed": 363, "prefill": 10, "par": 61},
]
pics = [
    {"name": "على المكتب", "title": "على المكتب", "w": 7, "h": 7, "seed": 151, "words": [
        {"w": "كتاب", "pic": "book"}, {"w": "قلم", "pic": "pen"}, {"w": "محبرة", "pic": "inkwell"},
        {"w": "مصباح", "pic": "lamp"}, {"w": "نظارة", "pic": "glasses"}]},
    {"name": "في المطبخ", "title": "في المطبخ", "w": 8, "h": 8, "seed": 262, "words": [
        {"w": "صحن", "pic": "plate"}, {"w": "فنجان", "pic": "cup"}, {"w": "ملعقة", "pic": "spoon"},
        {"w": "هاون", "pic": "mortar"}, {"w": "إبريق", "pic": "teapot"}, {"w": "دلة", "pic": "dallah"}]},
    {"name": "في الرحلة", "title": "في الرحلة", "w": 8, "h": 9, "seed": 373, "words": [
        {"w": "بوصلة", "pic": "compass"}, {"w": "خريطة", "pic": "map"}, {"w": "منظار", "pic": "telescope"},
        {"w": "فانوس", "pic": "lantern"}, {"w": "ساعة", "pic": "clock"}, {"w": "دلو", "pic": "bucket"}]},
]
proverbs = [
    proverb_cfg("sabr_zafar", 161),
    proverb_cfg("sabr_miftah", 272),
    proverb_cfg("talab_ilm", 383),
    proverb_cfg("ilm_sighar", 494),
    proverb_cfg("jadda", 505),
    proverb_cfg("qanaa", 616),
    proverb_cfg("wiqaya", 727),
    proverb_cfg("qawl_amal", 838),
]


# ---------------- the extra levels: the same kinds, bigger and harder, two or three of each in every country ----------------
water += [
    {"name": "نوافير الحمراء", "colors": 5, "cap": 4, "empties": 2, "seed": 505},
    {"name": "أحواض الرياض", "colors": 7, "cap": 4, "empties": 2, "seed": 606},
    {"name": "جداول الوادي", "colors": 7, "cap": 4, "empties": 2, "seed": 707},
    {"name": "عيون الصحراء", "colors": 8, "cap": 4, "empties": 2, "seed": 808},
    {"name": "سواقي الدلتا", "colors": 9, "cap": 4, "empties": 2, "seed": 909},
    {"name": "ترع النيل", "colors": 10, "cap": 4, "empties": 2, "seed": 1010},
    {"name": "ينابيع الجبل", "colors": 9, "cap": 4, "empties": 2, "seed": 1111},
    {"name": "أنهار الشام", "colors": 10, "cap": 4, "empties": 2, "seed": 1212},
]
nuts += [
    {"name": "مسامير الصاغة", "colors": 5, "cap": 4, "empties": 2, "seed": 1313},
    {"name": "ورشة الصفّارين", "colors": 7, "cap": 4, "empties": 2, "seed": 1414},
    {"name": "ورشة القاهرة", "colors": 9, "cap": 4, "empties": 2, "seed": 1515},
    {"name": "ورشة حلب", "colors": 10, "cap": 4, "empties": 2, "seed": 1616},
]
rects += [
    {"name": "رقعة الحمراء", "w": 5, "h": 6, "seed": 1717, "maxArea": 7},
    {"name": "رقعة الجامع", "w": 6, "h": 6, "seed": 1818, "maxArea": 8},
    {"name": "رقعة القصبة", "w": 6, "h": 7, "seed": 1919, "maxArea": 8},
    {"name": "رقعة الزليج", "w": 7, "h": 6, "seed": 2020, "maxArea": 9},
    {"name": "رقعة الجيزة", "w": 7, "h": 7, "seed": 2121, "maxArea": 9},
    {"name": "رقعة الكرنك", "w": 7, "h": 8, "seed": 2222, "maxArea": 10},
    {"name": "رقعة بردى", "w": 7, "h": 8, "seed": 2323, "maxArea": 10},
    {"name": "رقعة الأموي", "w": 7, "h": 8, "seed": 2424, "maxArea": 12},
]
arrows += [
    {"name": "دروب قرطبة", "w": 7, "h": 10, "seed": 2525, "fill": 0.68, "minLen": 2, "maxLen": 8},
    {"name": "أزقّة غرناطة", "w": 8, "h": 11, "seed": 2626, "fill": 0.70, "minLen": 2, "maxLen": 9},
    {"name": "دروب الأوراس", "w": 8, "h": 12, "seed": 2727, "fill": 0.70, "minLen": 2, "maxLen": 9},
    {"name": "أزقّة القصبة", "w": 9, "h": 13, "seed": 2828, "fill": 0.71, "minLen": 2, "maxLen": 10},
    {"name": "دهاليز الكرنك", "w": 9, "h": 13, "seed": 2929, "fill": 0.72, "minLen": 2, "maxLen": 10},
    {"name": "ممرّات الدلتا", "w": 10, "h": 14, "seed": 3030, "fill": 0.72, "minLen": 2, "maxLen": 10},
    {"name": "أسواق دمشق", "w": 10, "h": 14, "seed": 3131, "fill": 0.73, "minLen": 2, "maxLen": 10},
    {"name": "أبراج حلب", "w": 11, "h": 16, "seed": 3232, "fill": 0.74, "minLen": 2, "maxLen": 11},
]
blocks += [
    {"name": "فسيفساء قرطبة", "target": 350, "seed": 3333, "prefill": 4, "par": 26},
    {"name": "زخارف الحمراء", "target": 600, "seed": 3434, "prefill": 6, "par": 43},
    {"name": "نقوش القصبة", "target": 700, "seed": 3535, "prefill": 8, "par": 48},
    {"name": "قباب تلمسان", "target": 1000, "seed": 3636, "prefill": 10, "par": 60},
    {"name": "حجارة الأهرام", "target": 1100, "seed": 3737, "prefill": 10, "par": 69},
    {"name": "ألواح الأقصر", "target": 1300, "seed": 3838, "prefill": 12, "par": 82},
    {"name": "أحجار دمشق", "target": 1500, "seed": 3939, "prefill": 12, "par": 98},
    {"name": "قباب الشام", "target": 1800, "seed": 4040, "prefill": 14, "par": 110},
]
pics += [
    {"name": "في الحديقة", "title": "في الحديقة", "w": 7, "h": 7, "seed": 4141, "words": [
        {"w": "مرشة", "pic": "wateringcan"}, {"w": "مقص", "pic": "shears"}, {"w": "أصيص", "pic": "pot"},
        {"w": "سلة", "pic": "basket"}, {"w": "دلو", "pic": "bucket"}]},
    {"name": "عند الباب", "title": "عند الباب", "w": 8, "h": 8, "seed": 4242, "words": [
        {"w": "مفتاح", "pic": "key"}, {"w": "قفل", "pic": "padlock"}, {"w": "شمعة", "pic": "candle"},
        {"w": "فانوس", "pic": "lantern"}, {"w": "ساعة", "pic": "clock"}, {"w": "نظارة", "pic": "glasses"}]},
    {"name": "ليالي القاهرة", "title": "ليالي القاهرة", "w": 8, "h": 8, "seed": 4343, "words": [
        {"w": "هلال", "pic": "crescent"}, {"w": "مصباح", "pic": "lamp"}, {"w": "منظار", "pic": "telescope"},
        {"w": "كتاب", "pic": "book"}, {"w": "فانوس", "pic": "lantern"}, {"w": "ساعة", "pic": "clock"}]},
    {"name": "في الدرس", "title": "في الدرس", "w": 8, "h": 9, "seed": 4444, "words": [
        {"w": "قلم", "pic": "pen"}, {"w": "محبرة", "pic": "inkwell"}, {"w": "بوصلة", "pic": "compass"},
        {"w": "خريطة", "pic": "map"}, {"w": "ميزان", "pic": "scale"}, {"w": "مفتاح", "pic": "key"}]},
]

puzzles = {"water": water, "nuts": nuts, "rects": rects, "arrows": arrows, "blocks": blocks, "pics": pics, "proverbs": proverbs}
with open(os.path.join(DATA, "puzzles.json"), "w", encoding="utf-8") as f:
    json.dump(puzzles, f, ensure_ascii=False, separators=(",", ":"))

# ---------------- the campaign ----------------
LABELS = [
    ("water", "أنابيب الألوان"), ("nuts", "صواميل وبراغي"), ("rects", "مستطيلات الأرقام"), ("arrows", "الأسهم"),
    ("blocks", "مكعبات ملوّنة"), ("pics", "كلمات بالصور"), ("proverb", "اكشف الحكمة"),
]

# new levels: (type, index in its list, name) in the order they appear after each old level
NEW = {
    0: {"L1": ("water", 0, "سقاية البستان"), "L2": ("rects", 0, "رقعة الفسيفساء"), "L3": ("proverb", 0, "حكمة الصابرين"),
        "L4": ("pics", 0, "على المكتب"), "L5": ("nuts", 0, "ورشة الحدّاد"), "L7": ("blocks", 0, "ألواح الزخرفة")},
    1: {"L9": ("arrows", 0, "دروب القصبة"), "L10": ("water", 1, "ينابيع الواحة"), "L11": ("proverb", 1, "حكمة القوافل"),
        "L12": ("rects", 1, "أحواش الدار"), "L13": ("pics", 1, "في المطبخ"), "L14": ("blocks", 1, "بلاط الزليج")},
    2: {"L17": ("nuts", 1, "ورشة النحّاس"), "L18": ("arrows", 1, "ممرّات الأهرام"), "L19": ("proverb", 2, "حكمة النيل"),
        "L20": ("rects", 2, "رقعة الأزهر"), "L21": ("water", 2, "ماء النيل"), "L22": ("pics", 2, "في الرحلة")},
    3: {"L25": ("blocks", 2, "أحجار الأموي"), "L26": ("arrows", 2, "طرق دمشق"), "L27": ("proverb", 3, "حكمة الشام"),
        "L28": ("water", 3, "ألوان بردى"), "L29": ("nuts", 2, "ورشة دمشق"), "L30": ("rects", 3, "فسيفساء الأموي")},
}


# the extra levels of each country, after its old ones: (kind, index in its list). The match, wheel, riddle and scene levels take their
# names from their own files (see tools/make-extra.py); the others from the lists above.
EXTRA = {
    0: [("match3", 13), ("water", 4), ("words", 8), ("rects", 4), ("blocks", 3), ("riddle", 6), ("match3", 14), ("arrows", 3), ("pics", 3),
        ("nuts", 3), ("hidden", 4), ("words", 9), ("arrows", 4), ("proverb", 4), ("water", 5), ("blocks", 4), ("rects", 5), ("match3", 15)],
    1: [("match3", 16), ("water", 6), ("words", 10), ("rects", 6), ("blocks", 5), ("riddle", 7), ("match3", 17), ("arrows", 5), ("pics", 4),
        ("nuts", 4), ("hidden", 5), ("words", 11), ("arrows", 6), ("proverb", 5), ("water", 7), ("blocks", 6), ("rects", 7), ("match3", 18)],
    2: [("match3", 19), ("water", 8), ("words", 12), ("rects", 8), ("blocks", 7), ("riddle", 8), ("match3", 20), ("arrows", 7), ("pics", 5),
        ("nuts", 5), ("hidden", 6), ("words", 13), ("arrows", 8), ("proverb", 6), ("water", 9), ("blocks", 8), ("rects", 9), ("match3", 21)],
    3: [("match3", 22), ("water", 10), ("words", 14), ("rects", 10), ("blocks", 9), ("riddle", 9), ("match3", 23), ("arrows", 9), ("pics", 6),
        ("nuts", 6), ("hidden", 7), ("words", 15), ("arrows", 10), ("proverb", 7), ("water", 11), ("blocks", 10), ("rects", 11), ("match3", 24)],
}

def name_of(kind, ref):
    if kind == "match3": return json.load(open(os.path.join(DATA, "match.json"), encoding="utf-8"))[ref]["name"]
    if kind == "words": return json.load(open(os.path.join(DATA, "words.json"), encoding="utf-8"))[ref]["name"]
    if kind == "riddle": return json.load(open(os.path.join(DATA, "quiz.json"), encoding="utf-8"))[ref]["name"]
    if kind == "hidden": return json.load(open(os.path.join(DATA, "hidden.json"), encoding="utf-8"))["scenes"][ref]["name"]
    return {"water": water, "nuts": nuts, "rects": rects, "arrows": arrows, "blocks": blocks, "pics": pics}[kind][ref]["name"] if kind != "proverb" \
        else proverbs[ref]["name"]

path = os.path.join(DATA, "levels.json")
lv = json.load(open(path, encoding="utf-8"))
old = [l for l in lv["levels"] if not l["id"].startswith("N")]
keys = [t["key"] for t in lv["types"]]
for k, label in LABELS:
    if k not in keys:
        lv["types"].append({"key": k, "label": label})
out, n = [], 0
for l in old:
    out.append(l)
    spec = NEW.get(l["ch"], {}).get(l["id"])
    if spec:
        n += 1
        out.append({"id": "N%d" % n, "ch": l["ch"], "type": spec[0], "ref": spec[1], "name": spec[2]})
# the old levels of a country end where the next country begins: the extra ones go right there
final = []
for ch in range(4):
    final += [l for l in out if l["ch"] == ch]
    for kind, ref in EXTRA[ch]:
        n += 1
        final.append({"id": "N%d" % n, "ch": ch, "type": kind, "ref": ref, "name": name_of(kind, ref)})
out = final
lv["levels"] = out
with open(path, "w", encoding="utf-8") as f:
    json.dump(lv, f, ensure_ascii=False, separators=(",", ":"))
print("levels:", len(out), "new:", n)
