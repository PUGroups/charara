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
    "talab_ilm": ("اطلب العلم ولو في الصين", ["اطلب", "العلم", "ولو", "في", "الصين"], ["search", "book", "globe"], [2], "قول مشهور في طلب العلم والسفر له"),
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
lv["levels"] = out
with open(path, "w", encoding="utf-8") as f:
    json.dump(lv, f, ensure_ascii=False, separators=(",", ":"))
print("levels:", len(out), "new:", n)
