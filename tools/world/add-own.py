#!/usr/bin/env python3
"""Gives every country the game that is its own: three levels, spread over the way through it. Runs last, after add-lands.py; safe to run again. Their ids start with XO-.

    python3 tools/world/add-own.py
"""
import importlib.util, json, os

HERE = os.path.dirname(os.path.abspath(__file__))
DATA = os.path.join(os.path.dirname(os.path.dirname(HERE)), "assets", "data", "levels.json")
# country, letters, key of the game, its name
OWN = [
    ("andalus", "AN", "carve", "نقش الحمراء"),
    ("algeria", "DZ", "gorge", "جسور قسنطينة"),
    ("egypt", "EG", "pyramid", "بناء الهرم"),
    ("sham", "SH", "noria", "نواعير حماة"),
    ("gaza", "GZ", "nets", "شباك الصيادين"),
    ("yemen", "YE", "shibam", "أبراج شبام"),
    ("morocco", "MA", "vats", "أحواض الدباغة"),
    ("tunisia", "TN", "domes", "قباب سيدي بوسعيد"),
    ("libya", "LY", "lanes", "أزقة غدامس"),
    ("mauritania", "MR", "train", "قطار الصحراء"),
    ("lebanon", "LB", "columns", "أعمدة بعلبك"),
    ("jordan", "JO", "petra", "كشف البتراء"),
    ("kuwait", "KW", "spheres", "كرات التوازن"),
    ("bahrain", "BH", "pearls", "غوص اللؤلؤ"),
    ("oman", "OM", "falaj", "أفلاج الجبل"),
    ("somalia", "SO", "incense", "ميزان البخور"),
    ("djibouti", "DJ", "salt", "بلورات الملح"),
    ("comoros", "KM", "perfume", "تقطير العطور"),
    ("uzbekistan", "UZ", "mosaic", "بلاط سمرقند"),
    ("pakistan", "PK", "trucks", "شاحنات مزخرفة"),
    ("indonesia", "ID", "terraces", "مدرجات الأرز"),
    ("mali", "ML", "ferry", "قوارب النيجر"),
    ("palestine", "PS", "mill", "معصرة الزيتون"),
    ("saudi", "SA", "oasis", "واحة النخيل"),
    ("iraq", "IQ", "helix", "برج بابل الحلزوني"),
    ("sudan", "SD", "niles", "ملتقى النيلين"),
    ("qatar", "QA", "dhows", "سباق المحامل"),
    ("uae", "AE", "sky", "ناطحة السحاب"),
    ("turkey", "TR", "balloons", "مناطيد كبادوكيا"),
    ("malaysia", "MY", "kites", "طائرات الورق"),
    ("senegal", "SN", "drums", "إيقاع الطبول"),
]


def main():
    with open(DATA, encoding="utf-8") as f:
        d = json.load(f)
    keys = [o[2] for o in OWN]
    d["types"] = [t for t in d["types"] if t["key"] not in keys] + [{"key": o[2], "label": o[3]} for o in OWN]
    own = {o[0]: o for o in OWN}
    out = []
    for ci, c in enumerate(d["countries"]):
        mine = [l for l in d["levels"] if l["ch"] == ci and not l["id"].startswith("XO-")]
        if c["id"] in own:
            _, prefix, key, name = own[c["id"]]
            size = len(mine)
            for k, part in enumerate((0.16, 0.5, 0.86)):
                at = max(2, min(len(mine) - 1, round(part * size) + k))
                mine.insert(at, {"id": "XO-%s-%d" % (prefix, k + 1), "ch": ci, "type": key, "ref": k, "name": "%s %d" % (name, k + 1)})
        out += mine
    d["levels"] = out
    with open(DATA, "w", encoding="utf-8") as f:
        json.dump(d, f, ensure_ascii=False, separators=(",", ":"))
    print("levels:", len(out), "own games:", len(OWN))


if __name__ == "__main__":
    main()
