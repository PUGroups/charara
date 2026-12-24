#!/usr/bin/env python3
"""Puts the levels of the generated boards (buses, rings, boards and screws, mazes, ropes) into assets/data/levels.json.

The boards themselves are made in the game from `ref` (BusCfg.of, RingCfg.of, ...), so a level is only a line here. The last
step of the pipeline; make-countries.py runs it by itself. Running it again changes nothing.
"""
import json
import os
import sys

PATH = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "assets", "data", "levels.json")

TYPES = [
    ("bus", "موقف الحافلات"),
    ("rings", "فكّ الحلقات"),
    ("planks", "فكّ الألواح"),
    ("path", "ارسم الطريق"),
    ("ropes", "فكّ الحبال"),
]

# id, type, ref, name, and the level it comes after ("" = it takes the place of the level that has this id)
BOARDS = [
    ("PT1", "path", 0, "أول خط", "N1"),
    ("N2", "bus", 0, "موقف الحيّ", ""),
    ("SC1", "planks", 0, "أول برغيّ", "N2"),
    ("RP1", "ropes", 0, "أول عقدة", "SC1"),
    ("N5", "rings", 0, "حلقتان وقفل", ""),
    ("PT2", "path", 1, "درب البستان", "N6"),
    ("N28", "bus", 1, "محطة الصباح", ""),
    ("RP2", "ropes", 1, "حبل الغسيل", "N29"),
    ("SC2", "planks", 1, "ورشة النجّار", "N30"),
    ("N37", "rings", 1, "سلسلة الصاغة", ""),
    ("PT3", "path", 2, "أزقّة الحيّ", "L11"),
    ("SC3", "planks", 2, "ألواح الأرز", "N10"),
    ("RP3", "ropes", 2, "شباك الصيّاد", "L13"),
    ("N11", "bus", 2, "ساحة الركّاب", ""),
    ("N44", "rings", 2, "عقد الحيّ", ""),
    ("PT4", "path", 3, "طريق النجمة", "N46"),
    ("RP4", "ropes", 3, "ضفيرة الحيّ", "N50"),
    ("SC4", "planks", 3, "منشرة الحيّ", "RP4"),
    ("N53", "bus", 3, "زحمة الظهيرة", ""),
    ("N57", "rings", 3, "حلقات النحاس", ""),
    ("PT5", "path", 4, "ممرّ الحديقة", "L19"),
    ("SC5", "planks", 4, "صندوق العدّة", "N16"),
    ("RP5", "ropes", 4, "أوتاد الخيمة", "L21"),
    ("N17", "bus", 4, "طابور المدرسة", ""),
    ("N62", "rings", 4, "قلادة الأمّ", ""),
    ("PT6", "path", 5, "دهليز القصر", "N64"),
    ("RP6", "ropes", 5, "حبال السوق", "N68"),
    ("SC6", "planks", 5, "باب الدكّان", "RP6"),
    ("N70", "bus", 5, "محطة السوق", ""),
    ("N74", "rings", 5, "أساور السوق", ""),
    ("PT7", "path", 6, "سكّة السوق", "L27"),
    ("SC7", "planks", 6, "سقف الخشب", "N22"),
    ("RP7", "ropes", 6, "رباط المرسى", "L29"),
    ("N23", "bus", 6, "موقف الميناء", ""),
    ("N80", "rings", 6, "عقدة البحّار", ""),
    ("PT8", "path", 7, "منعطف الوادي", "N82"),
    ("RP8", "ropes", 7, "مربط القافلة", "N86"),
    ("SC8", "planks", 7, "قارب الصيّاد", "RP8"),
    ("N89", "bus", 7, "رحلة العيد", ""),
    ("N93", "rings", 7, "حلقات الفضة", ""),
    ("PT9", "path", 8, "شِعب الجبل", "GZ5"),
    ("SC9", "planks", 8, "عربة السوق", "GZ8"),
    ("RP9", "ropes", 8, "حبال الأشرعة", "GZ9"),
    ("GZ11", "bus", 8, "المحطة الكبرى", ""),
    ("GZ16", "rings", 8, "سلسلة القافلة", ""),
    ("PT10", "path", 9, "طريق الميناء", "GZ18"),
    ("RP10", "ropes", 9, "نسيج الخيوط", "GZ22"),
    ("SC10", "planks", 9, "طاولة الجدّ", "RP10"),
    ("GZ24", "bus", 9, "خط الجبل", ""),
    ("GZ28", "rings", 9, "طوق الياسمين", ""),
    ("PT11", "path", 10, "متاهة الرمل", "IQ5"),
    ("SC11", "planks", 10, "ألواح الزيتون", "IQ8"),
    ("RP11", "ropes", 10, "أرجوحة البستان", "IQ9"),
    ("IQ11", "bus", 10, "موقف البستان", ""),
    ("IQ16", "rings", 10, "حلقات الحدّاد", ""),
    ("PT12", "path", 11, "دروب الواحة", "IQ18"),
    ("RP12", "ropes", 11, "حبال البئر", "IQ22"),
    ("SC12", "planks", 11, "مشربيّة", "RP12"),
    ("IQ24", "bus", 11, "حافلات الساحل", ""),
    ("IQ28", "rings", 11, "عقد اللؤلؤ", ""),
    ("PT13", "path", 12, "الممرّ الخفيّ", "YE5"),
    ("SC13", "planks", 12, "جسر الخشب", "YE8"),
    ("RP13", "ropes", 12, "شبكة الميناء", "YE9"),
    ("YE11", "bus", 12, "محطة الواحة", ""),
    ("YE16", "rings", 12, "متاهة الأطواق", ""),
    ("PT14", "path", 13, "سراديب القلعة", "YE18"),
    ("RP14", "ropes", 13, "عقدة الجبل", "YE22"),
    ("SC14", "planks", 13, "دولاب الساقية", "RP14"),
    ("YE24", "bus", 13, "زحام المساء", ""),
    ("YE28", "rings", 13, "حلقات الميناء", ""),
    ("PT15", "path", 14, "طريق القوافل", "MA5"),
    ("SC15", "planks", 14, "خزانة الأسرار", "MA8"),
    ("RP15", "ropes", 14, "خيوط السجّاد", "MA9"),
    ("MA11", "bus", 14, "خط القلعة", ""),
    ("MA16", "rings", 14, "سلسلة الجبل", ""),
    ("PT16", "path", 15, "منعطفات النهر", "MA18"),
    ("RP16", "ropes", 15, "حبال الواحة", "MA22"),
    ("SC16", "planks", 15, "سُلّم العلّية", "RP16"),
    ("MA24", "bus", 15, "موقف الجسر", ""),
    ("MA28", "rings", 15, "عقدة النخيل", ""),
    ("PT17", "path", 16, "متاهة النخيل", "TN5"),
    ("SC17", "planks", 16, "ألواح النخيل", "TN8"),
    ("RP17", "ropes", 16, "ضفائر النخيل", "TN9"),
    ("TN11", "bus", 16, "محطة النخيل", ""),
    ("TN16", "rings", 16, "أطواق الصحراء", ""),
    ("PT18", "path", 17, "درب التبّانة", "TN18"),
    ("RP18", "ropes", 17, "متاهة الحبال", "TN22"),
    ("SC18", "planks", 17, "خيمة الرحّال", "RP18"),
    ("TN24", "bus", 17, "رحلة الصحراء", ""),
    ("TN28", "rings", 17, "حلقات الذهب", ""),
    ("PT19", "path", 18, "سبيل الحكمة", "PS5"),
    ("SC19", "planks", 18, "منبر الصنعة", "PS8"),
    ("RP19", "ropes", 18, "عقدة المعلّم", "PS9"),
    ("PS11", "bus", 18, "ساعة الذروة", ""),
    ("PS16", "rings", 18, "قفل الحكيم", ""),
    ("PT20", "path", 19, "المسلك الضيّق", "PS18"),
    ("RP20", "ropes", 19, "حبال القلعة", "PS22"),
    ("SC20", "planks", 19, "برج الأخشاب", "RP20"),
    ("PS24", "bus", 19, "المحطة المركزية", ""),
    ("PS28", "rings", 19, "سلسلة النجوم", ""),
    ("PT21", "path", 20, "متاهة المتاهات", "SA5"),
    ("SC21", "planks", 20, "ورشة المعلّم", "SA8"),
    ("RP21", "ropes", 20, "العقدة العصيّة", "SA9"),
    ("SA11", "bus", 20, "خط النجوم", ""),
    ("SA16", "rings", 20, "العقدة الكبرى", ""),
    ("PT22", "path", 21, "آخر الطريق", "SA18"),
    ("RP22", "ropes", 21, "آخر عقدة", "SA22"),
    ("SC22", "planks", 21, "آخر برغيّ", "RP22"),
    ("SA24", "bus", 21, "الرحلة الأخيرة", ""),
    ("SA28", "rings", 21, "آخر الحلقات", ""),
]


def main():
    with open(PATH, encoding="utf-8") as f:
        d = json.load(f)
    keys = {t["key"] for t in d["types"]}
    d["types"] += [{"key": k, "label": label} for k, label in TYPES if k not in keys]
    extra = {b[0] for b in BOARDS if b[4]}
    levels = [l for l in d["levels"] if l["id"] not in extra]
    for (id, kind, ref, name, after) in BOARDS:
        at = next((i for i, l in enumerate(levels) if l["id"] == (after or id)), -1)
        if at < 0:
            sys.exit("make-boards: no level called " + (after or id))
        level = {"id": id, "ch": levels[at]["ch"], "type": kind, "ref": ref, "name": name}
        if after:
            levels.insert(at + 1, level)
        else:
            levels[at] = level
    names = [(l["ch"], l["name"]) for l in levels]
    dup = {n for n in names if names.count(n) > 1}
    if dup:
        print("make-boards: the same name twice in a country:", sorted(dup))
    d["levels"] = levels
    with open(PATH, "w", encoding="utf-8") as f:
        json.dump(d, f, ensure_ascii=False, separators=(",", ":"))
    print("with the boards:", len(levels), "levels")


if __name__ == "__main__":
    main()
