#!/usr/bin/env python3
"""Adds the countries after the Levant to the campaign: their levels, boards, riddles, scenes, word wheels, puzzles and sayings.

Run from the repository root, after the three scripts that make the first four countries and the questions:
    python3 tools/make-extra.py && python3 tools/make-puzzles.py && python3 tools/make-trivia.py && python3 tools/make-countries.py
It is safe to run again: every file is first cut back to what the first four countries need, then the countries of CHAIN are appended in
order, so the ids and references of the first four countries never move (the saved games keep their stars).

Each country is a module in tools/countries/ (see gaza.py). To add a country: write its module, write its questions in
tools/trivia/, add its name to MIDDLE (never after the two last summits), and add its map theme and landmarks in the game (core/CountryTheme.kt).
"""
import importlib.util, json, os, subprocess, sys, tempfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DATA = os.path.join(ROOT, "assets", "data")
COUNTRIES = os.path.join(ROOT, "tools", "countries")
sys.path.insert(0, COUNTRIES)
from proverbs import PROVERBS_DIN

# The countries that are added after الأندلس والجزائر ومصر والشام, in the order of the journey; a module that does not exist yet is skipped.
# The two last summits of the game are always فلسطين (Jerusalem and al-Aqsa) and السعودية (the Kaaba), in that order: a country that is added
# later goes into MIDDLE, never after them.
MIDDLE = ["gaza", "iraq", "yemen", "morocco", "tunisia"]
FINALE = ["palestine", "saudi"]
CHAIN = MIDDLE + FINALE
# the order in which the countries number their boards in the data files. It is the order the published levels were numbered in, and stays so:
# another one would change the boards of levels that people have played.
NUMBERS = MIDDLE + ["saudi", "palestine"]
# level ids are made from the country, so that adding a country never changes the id of a level (the saved games keep their stars)
PREFIX = {"gaza": "GZ", "iraq": "IQ", "yemen": "YE", "morocco": "MA", "tunisia": "TN", "saudi": "SA", "palestine": "PS"}

# what the first four countries leave in each file (the new ones are appended after these)
FIRST = 4
KEEP = {"match": 25, "quiz": 10, "scenes": 8, "words": 16,
        "water": 12, "nuts": 7, "rects": 12, "arrows": 11, "blocks": 11, "pics": 7, "proverbs": 8}

# the 32 levels of every country, in order: a trivia level about every fourth level, the others mixed so that no kind comes twice in a row.
# The k-th level of a kind in the pattern takes the k-th entry of that kind in the country's module.
PATTERN = ["trivia", "match3", "words", "proverb", "trivia", "water", "pics", "riddle",
           "match3", "trivia", "rects", "words", "hidden", "trivia", "arrows", "proverb",
           "match3", "trivia", "riddle", "nuts", "pics", "trivia", "blocks", "words",
           "match3", "hidden", "trivia", "proverb", "rects", "riddle", "arrows", "trivia"]
# the module key that holds each kind (the word wheels and the trivia levels are special)
KEY = {"trivia": "trivia", "match3": "match", "words": "wheels", "proverb": "proverbs", "water": "water", "pics": "pics",
       "riddle": "riddles", "rects": "rects", "hidden": "hidden", "arrows": "arrows", "nuts": "nuts", "blocks": "blocks"}

SHAPES = {8: (2, 4), 10: (2, 5), 12: (3, 4), 15: (3, 5), 16: (4, 4), 20: (4, 5), 24: (4, 6), 25: (5, 5)}


def load(name):
    with open(os.path.join(DATA, name + ".json"), encoding="utf-8") as f:
        return json.load(f)


def save(name, obj):
    with open(os.path.join(DATA, name + ".json"), "w", encoding="utf-8") as f:
        json.dump(obj, f, ensure_ascii=False, separators=(",", ":"))


def bare(s):
    return "".join(ch for ch in s if not (0x064B <= ord(ch) <= 0x065F or ord(ch) in (0x0670, 0x0640, 0x20)))


def proverb_cfg(key, seed):
    name, words, icons, reveal, note = PROVERBS_DIN[key]
    total = sum(len(bare(w)) for i, w in enumerate(words) if i not in reveal)
    if total not in SHAPES:
        sys.exit("%s: %d letters have no grid shape" % (key, total))
    h, w = SHAPES[total]
    return {"name": name, "words": words, "icons": icons, "reveal": reveal, "w": w, "h": h, "seed": seed, "note": note}


def module(cid):
    path = os.path.join(COUNTRIES, cid + ".py")
    if not os.path.exists(path):
        return None
    spec = importlib.util.spec_from_file_location("country_" + cid, path)
    mod = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)
    return mod.COUNTRY


def main():
    mods = [m for m in (module(c) for c in CHAIN) if m]
    numbered = sorted(mods, key=lambda m: NUMBERS.index(m["id"]))
    need = {k: PATTERN.count(k) for k in set(PATTERN)}
    for m in mods:
        for kind, count in need.items():
            have = len(m[KEY[kind]])
            if have != count:
                sys.exit("%s: %d entries for %s, the pattern needs %d" % (m["id"], have, kind, count))

    # ---- the data files, cut back to the first four countries and extended
    match = load("match")[:KEEP["match"]]
    quiz = load("quiz")[:KEEP["quiz"]]
    hidden = load("hidden")
    scenes = hidden["scenes"][:KEEP["scenes"]]
    base_scenes = scenes[:4]
    puz = load("puzzles")
    for k in ("water", "nuts", "rects", "arrows", "blocks", "pics", "proverbs"):
        puz[k] = puz[k][:KEEP[k]]
    trivia = load("trivia")
    trivia_at = {t["name"]: i for i, t in enumerate(trivia)}

    # word wheels: the generator makes them from the Islamic lexicon
    plan = [{"name": n, "n": r, "limit": w} for m in numbered for (n, r, w) in m["wheels"]]
    if plan:
        with tempfile.NamedTemporaryFile("w", suffix=".json", delete=False, encoding="utf-8") as f:
            json.dump(plan, f, ensure_ascii=False)
        try:
            subprocess.check_call(["node", os.path.join(ROOT, "tools", "content", "gen-words.js"), "--din", f.name])
        finally:
            os.unlink(f.name)
    words = load("words")
    if len(words) != KEEP["words"] + len(plan):
        sys.exit("expected %d word wheels, found %d" % (KEEP["words"] + len(plan), len(words)))

    # where the first entry of each kind of a country goes
    start = {"match3": len(match), "riddle": len(quiz), "hidden": len(scenes), "water": len(puz["water"]), "nuts": len(puz["nuts"]),
             "rects": len(puz["rects"]), "arrows": len(puz["arrows"]), "blocks": len(puz["blocks"]), "pics": len(puz["pics"]),
             "proverb": len(puz["proverbs"]), "words": KEEP["words"]}
    first = {}      # country id -> {kind: reference of its first entry}
    names = {}      # country id -> {kind: [level names]}
    for m in numbered:
        first[m["id"]] = dict(start)
        names[m["id"]] = {}
        for kind in ("match3", "riddle", "hidden", "water", "nuts", "rects", "arrows", "blocks", "pics", "proverb", "words"):
            names[m["id"]][kind] = []
        match += m["match"]
        start["match3"] += len(m["match"])
        names[m["id"]]["match3"] = [c["name"] for c in m["match"]]
        quiz += m["riddles"]
        start["riddle"] += len(m["riddles"])
        names[m["id"]]["riddle"] = [r["name"] for r in m["riddles"]]
        for src, name, seed, cover, targets in m["hidden"]:
            s = json.loads(json.dumps(base_scenes[src]))
            s["name"], s["seed"], s["cover"] = name, seed, cover
            s["targets"] = [{"id": t, "row": r, "x": x, "s": sc, "rot": rot} for (t, r, x, sc, rot) in targets]
            scenes.append(s)
            names[m["id"]]["hidden"].append(name)
        start["hidden"] += len(m["hidden"])
        for kind in ("water", "nuts", "rects", "arrows", "blocks", "pics"):
            puz[kind] += m[kind]
            start[kind] += len(m[kind])
            names[m["id"]][kind] = [c["name"] for c in m[kind]]
        for key, seed in m["proverbs"]:
            cfg = proverb_cfg(key, seed)
            puz["proverbs"].append(cfg)
            names[m["id"]]["proverb"].append(cfg["name"])
        start["proverb"] += len(m["proverbs"])
        names[m["id"]]["words"] = [w[0] for w in m["wheels"]]
        start["words"] += len(m["wheels"])
    hidden["scenes"] = scenes

    # ---- the campaign
    lv = load("levels")
    keys = [t["key"] for t in lv["types"]]
    if "trivia" not in keys:
        lv["types"].append({"key": "trivia", "label": "مسابقة"})
    levels = [l for l in lv["levels"] if l["ch"] < FIRST]
    countries = lv["countries"][:FIRST]
    for k, m in enumerate(mods):
        ch = FIRST + k
        countries.append({"id": m["id"], "name": m["name"], "sub": m["sub"], "theme": m["theme"], "room": ch})
        seen = {}
        mine = []
        for kind in PATTERN:
            j = seen.get(kind, 0)
            seen[kind] = j + 1
            if kind == "trivia":
                name = m["trivia"][j]
                if name not in trivia_at:
                    sys.exit("%s: no trivia level called %s (see tools/trivia)" % (m["id"], name))
                ref = trivia_at[name]
            else:
                ref = first[m["id"]][kind] + j
                name = names[m["id"]][kind][j]
            mine.append({"id": "%s%d" % (PREFIX[m["id"]], len(mine) + 1), "ch": ch, "type": kind, "ref": ref, "name": name})
        dup = {x["name"] for x in mine if sum(1 for y in mine if y["name"] == x["name"]) > 1}
        if dup:
            sys.exit("%s: two levels have the same name: %s" % (m["id"], ", ".join(sorted(dup))))
        levels += mine
    lv["levels"], lv["countries"] = levels, countries

    save("match", match)
    save("quiz", quiz)
    save("hidden", hidden)
    save("puzzles", puz)
    save("levels", lv)
    print("countries:", len(countries), "levels:", len(levels), "match:", len(match), "riddle sets:", len(quiz),
          "scenes:", len(scenes), "wheels:", len(words), "trivia levels:", len(trivia))


if __name__ == "__main__":
    main()
    # the boards made in the game go in last, or their levels would be lost
    import runpy
    runpy.run_path(os.path.join(os.path.dirname(os.path.abspath(__file__)), "make-boards.py"), run_name="__main__")
    # and the long journey, with its other countries, comes after them
    runpy.run_path(os.path.join(os.path.dirname(os.path.abspath(__file__)), "world", "make-world.py"), run_name="__main__")
