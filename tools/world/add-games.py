#!/usr/bin/env python3
"""The second journey: new games on the way through the countries. Runs after make-world.py and order.py; safe to run again.

Every new game has one level in each country, spread over the way through it, easy in the first country and hard in the last. Their ids start with XG-, so a player
who is past them is neither locked out nor called back (see Campaign). The boards are made by the code from their number alone (GameBoards.kt).

    python3 tools/world/add-games.py
"""
import json, os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
DATA = os.path.join(os.path.dirname(os.path.dirname(HERE)), "assets", "data", "levels.json")
sys.path.insert(0, HERE)
import content as C

BOARDS = 48
# key, what it is called, names of its levels
GAMES = [
    ("goods", "فرز البضائع", "سوق {}|رفوف {}|دكّان {}"),
    ("light", "مرايا الضوء", "فوانيس {}|أنوار {}|مرايا {}"),
    ("canal", "قنوات الماء", "قنوات {}|نافورة {}|حدائق {}"),
    ("loom", "نول السجاد", "سجادة {}|نول {}|نسيج {}"),
    ("lock", "قفل الخزنة", "خزنة {}|أقفال {}|كنز {}"),
    ("cogs", "التروس", "ساعة {}|تروس {}|طاحونة {}"),
    ("floor", "تلوين البلاط", "بلاط {}|قاعة {}|زليج {}"),
    ("pot", "ورشة الفخار", "جرّة {}|فخّار {}|خزف {}"),
    ("tower", "برج الفسيفساء", "برج {}|فسيفساء {}|زخرفة {}"),
    ("sand", "الرمل الملوّن", "رمال {}|كثبان {}|زجاجات {}"),
    ("port", "ميناء الحاويات", "ميناء {}|رصيف {}|سفينة {}"),
    ("heap", "كومة الكنوز", "كنوز {}|صندوق {}|ذهب {}"),
    ("tilt", "المتاهة المائلة", "متاهة {}|دروب {}|منحدر {}"),
    ("bridge", "بناء الجسر", "جسر {}|قنطرة {}|ضفاف {}"),
    ("shade", "لغز الظلال", "ظلال {}|شمس {}|أسوار {}"),
]
# what the countries are called now
CALLED = {"sham": ("سوريا", "دمشق وحلب وتدمر")}


def main():
    with open(DATA, encoding="utf-8") as f:
        d = json.load(f)
    keys = [g[0] for g in GAMES]
    d["types"] = [t for t in d["types"] if t["key"] not in keys] + [{"key": k, "label": n} for k, n, _ in GAMES]
    places = {k: v for k, v in C.OLD.items()}
    places.update({n[0]: (n[3], n[4]) for n in C.NEW})
    out = []
    count = len(d["countries"])
    for ci, c in enumerate(d["countries"]):
        if c["id"] in CALLED:
            c["name"], c["sub"] = CALLED[c["id"]]
        mine = [l for l in d["levels"] if l["ch"] == ci and not l["id"].startswith("XG-")]
        used = {l["name"] for l in mine}
        prefix, spots = places[c["id"]]
        spots = spots.split("|")
        size = len(mine)
        for g, (key, _, forms) in enumerate(GAMES):
            forms = forms.split("|")
            name = next(t for q in range(99) for t in [forms[(ci + q) % len(forms)].format(spots[(g * 4 + q) % len(spots)])] if t not in used)
            used.add(name)
            level = {"id": "XG-%s-%s" % (prefix, key), "ch": ci, "type": key, "ref": round(ci * (BOARDS - 1) / (count - 1)), "name": name}
            # the first country shows them soon; never first or last, and not beside one another
            want = (3 + g * 4) if ci == 0 else round((g + 0.5) / len(GAMES) * size) + g
            at = next(a for s in range(size) for a in (want + s, want - s) if 0 < a < len(mine) and not mine[a]["id"].startswith("XG-") and not mine[a - 1]["id"].startswith("XG-"))
            mine.insert(at, level)
        out += mine
    d["levels"] = out
    with open(DATA, "w", encoding="utf-8") as f:
        json.dump(d, f, ensure_ascii=False, separators=(",", ":"))
    print("countries:", count, "levels:", len(out))


if __name__ == "__main__":
    main()
