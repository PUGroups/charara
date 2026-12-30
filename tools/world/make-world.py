#!/usr/bin/env python3
"""Makes the long journey: 24 countries and 2000 levels. Runs after tools/make-boards.py; safe to run again. Then run order.py, which puts the boards in order from easy to hard.

What the steps before it made is kept: the ids of those levels never change, so saved games keep their stars. The levels added here have
ids that start with X. tuned.json (the boards, chosen by Tune.kt) and seeds.json (chosen by Seeds.kt) lie beside this file.

    python3 tools/world/make-world.py
"""
import json, os, re, subprocess, sys, tempfile

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
DATA = os.path.join(ROOT, "assets", "data")
sys.path.insert(0, HERE)
import content as C
import plan as P
import order

# what the earlier steps leave in each file
KEEP = {"match": 53, "quiz": 31, "scenes": 22, "words": 37, "water": 19, "nuts": 14, "rects": 26, "arrows": 25, "blocks": 18, "pics": 21, "proverbs": 29}
BOARDS = 22             # the levels of each kind of board that make-boards.py has placed
MADE = ("bands", "cubes", "wool", "tiles", "bus", "rings", "planks", "path", "ropes")
SHAPES = {8: (2, 4), 9: (3, 3), 14: (2, 7), 21: (3, 7), 10: (2, 5), 12: (3, 4), 15: (3, 5), 16: (4, 4), 18: (3, 6), 20: (4, 5), 24: (4, 6), 25: (5, 5), 28: (4, 7), 30: (5, 6)}


def load(name):
    with open(os.path.join(DATA, name + ".json"), encoding="utf-8") as f:
        return json.load(f)


def save(name, obj):
    with open(os.path.join(DATA, name + ".json"), "w", encoding="utf-8") as f:
        json.dump(obj, f, ensure_ascii=False, separators=(",", ":"))


def beside(name, default):
    p = os.path.join(HERE, name)
    if not os.path.exists(p):
        return default
    with open(p, encoding="utf-8") as f:
        return json.load(f)


def bare(s):
    return "".join(ch for ch in s if not (0x064B <= ord(ch) <= 0x065F or ord(ch) in (0x0670, 0x0640, 0x20)))


def saying(text, icons, note, seed):
    """The board of a saying: as few words as can be are given away so that the letters of the others fill a grid."""
    words = text.split()
    n = len(words)
    size = [len(bare(w)) for w in words]
    picks = [[]] + [[i] for i in range(n)] + [[i, j] for i in range(n) for j in range(i + 1, n)] + [[i, j, k] for i in range(n) for j in range(i + 1, n) for k in range(j + 1, n)]
    if text in C.GIVEN:
        picks = [C.GIVEN[text]]
    best = None
    for r in picks:
        left = sum(size) - sum(size[i] for i in r)
        if left in SHAPES and n - len(r) >= 2:
            cost = (len(r), sum(size[i] for i in r))
            if best is None or cost < best[0]:
                best = (cost, r, left)
    if best is None:
        sys.exit("no grid for " + text)
    h, w = SHAPES[best[2]]
    return {"name": text, "words": words, "icons": icons.split(), "reveal": best[1], "w": w, "h": h, "seed": seed, "note": note}


def scene(base, things, k, name):
    """A search picture from one of the earlier ones: other things in the same places."""
    s = json.loads(json.dumps(base))
    s["name"], s["seed"] = name, 900 + k * 13
    s["cover"] = round(min(0.52, max(0.36, base["cover"]) + (k % 3) * 0.03), 2)
    ids = list(things)
    used = set()
    for q, t in enumerate(s["targets"]):
        a = things[t["id"]]
        ok = [i for i in ids if i not in used and abs(things[i]["r"] - a["r"]) <= 5 and abs(things[i]["base"] - a["base"]) <= 8]
        pick = ok[(k * 7 + q * 3) % len(ok)] if ok else t["id"]
        if pick in used:
            pick = next(i for i in ids if i not in used and things[i]["r"] <= a["r"])
        used.add(pick)
        t["id"] = pick
        t["rot"] = 0
    return s


def spread(amount):
    """The kinds in turn, each spread evenly over the way."""
    out = []
    for q, (kind, n) in enumerate(sorted(amount.items())):
        for j in range(n):
            out.append(((j + 0.5) / n + (q * 37 % 23 - 11) * 0.0011, kind, j))
    out.sort()
    out = [(k, j) for _, k, j in out]
    apart(out, lambda x: x[0], range(len(out)))
    # the swaps may have changed the order within a kind
    seen = {}
    res = []
    for k, _ in out:
        res.append((k, seen.get(k, 0)))
        seen[k] = seen.get(k, 0) + 1
    return res


def apart(seq, kind, free):
    """Swaps the things at the `free` places until no two neighbours are of one kind."""
    free = list(free)

    def bad(i):
        return any(0 <= a < len(seq) - 1 and kind(seq[a]) == kind(seq[a + 1]) for a in (i - 1, i))
    for _ in range(50):
        wrong = [i for i in free if bad(i)]
        if not wrong:
            return
        for i in wrong:
            for j in sorted(free, key=lambda x: abs(x - i)):
                if i == j or kind(seq[i]) == kind(seq[j]):
                    continue
                seq[i], seq[j] = seq[j], seq[i]
                if not bad(i) and not bad(j):
                    break
                seq[i], seq[j] = seq[j], seq[i]
    sys.exit("two levels of one kind stay side by side")


def main():
    tuned = beside("tuned.json", None) or sys.exit("tuned.json is missing: run plan.py and Tune.kt")
    seeds = beside("seeds.json", {})
    # match boards that a simple player won too seldom get some more moves
    for k, n in beside("moves.json", {}).items():
        tuned["match3"][int(k)]["moves"] = n
    lv, match, quiz, hidden, puz, words = load("levels"), load("match"), load("quiz"), load("hidden"), load("puzzles"), load("words")
    trivia = load("trivia")
    order.restore(lv["levels"])
    match, quiz = match[:KEEP["match"]], quiz[:KEEP["quiz"]]
    scenes = hidden["scenes"][:KEEP["scenes"]]
    for k in ("water", "nuts", "rects", "arrows", "blocks", "pics", "proverbs"):
        puz[k] = puz[k][:KEEP[k]]

    # the contests of each country, by the order of the question files
    at = {t["name"]: i for i, t in enumerate(trivia)}

    def heads(name):
        with open(os.path.join(ROOT, "tools", "trivia", name), encoding="utf-8") as f:
            return [at[re.sub("[\u064b-\u065f]", "", l[2:].split("|")[0]).strip()] for l in f if l.startswith("==")]
    firsts = heads("13-more.txt")
    later = heads("11-world-a.txt") + heads("12-world-b.txt")
    news = [n[0] for n in C.NEW]
    contests = {c: firsts[2 * i:2 * i + 2] for i, c in enumerate(P.ORDER[:9] + ["palestine", "saudi"])}
    contests.update({c: later[5 * i:5 * i + 5] for i, c in enumerate(news)})

    old = {c["id"]: c for c in lv["countries"] if c["id"] in C.OLD}
    base = {}
    for l in lv["levels"]:
        c = lv["countries"][l["ch"]]["id"]
        if not l["id"].startswith("X"):
            base.setdefault(c, []).append(l)
    wheels, all_levels, countries = [], [], []
    done = {k: 0 for k in P.GAMES}
    n_say = n_pic = n_scene = 0
    for ch, cid in enumerate(P.ORDER):
        amount = P.counts(cid)
        if cid in C.OLD:
            prefix, places = C.OLD[cid]
            countries.append(dict(old[cid], room=ch))
        else:
            _, name, sub, prefix, places, riddles = C.NEW[news.index(cid)]
            countries.append({"id": cid, "name": name, "sub": sub, "theme": cid, "room": ch})
        places = places.split("|")
        mine = base.get(cid, [])
        # a saying must not stand in the title of its own level
        for q, l in enumerate([l for l in mine if l["type"] == "proverb"]):
            l["name"] = "%s %s" % (("حكمة", "مثل", "قول")[q // len(places) % 3 if q >= len(places) else q % 3], places[(q * 5 + 3) % len(places)])
        used = {l["name"] for l in mine}
        turn = {}

        def title(kind):
            forms = C.NAMES[kind].split("|")
            while True:
                q = turn.get(kind, 0)
                turn[kind] = q + 1
                t = forms[q % len(forms)].format(places[(q * 3 + P.GAMES.index(kind) * 2 if kind in P.GAMES else q * 5 + len(kind)) % len(places)])
                if q > 400:
                    sys.exit("no name left for " + kind)
                if t not in used:
                    used.add(t)
                    return t
        fresh = []
        for kind, j in spread(amount):
            if kind == "trivia":
                ref = contests[cid][j]
                name = trivia[ref]["name"]
                if name in used:
                    sys.exit("name twice: " + name)
                used.add(name)
            elif kind == "riddle":
                name = "ألغاز " + countries[-1]["name"]
                used.add(name)
                quiz.append({"name": name, "riddles": [{"q": q, "a": a, "note": n} for q, a, n in riddles]})
                ref = len(quiz) - 1
            elif kind == "words":
                name = title(kind)
                wheels.append({"name": name, "n": 6 if j == 0 else 7, "limit": 7 if j == 0 else 8})
                ref = KEEP["words"] + len(wheels) - 1
            elif kind == "proverb":
                name = next(t for t in ("%s %s" % (w, p) for p in places[j * 4 + 1:] + places for w in ("حكمة", "مثل")) if t not in used)
                used.add(name)
                puz["proverbs"].append(saying(*C.SAYINGS[n_say], seeds.get("proverbs", {}).get(str(n_say), 9000 + n_say)))
                n_say += 1
                ref = len(puz["proverbs"]) - 1
            elif kind == "pics":
                name = title(kind)
                puz["pics"].append({"name": name, "title": name, "w": 8, "h": 8 + j, "seed": seeds.get("pics", {}).get(str(n_pic), 9300 + n_pic),
                                    "words": [{"w": w, "pic": C.PICS[w]} for w in C.PICKS[cid][j].split()]})
                n_pic += 1
                ref = len(puz["pics"]) - 1
            elif kind == "hidden":
                name = title(kind)
                scenes.append(scene(scenes[(n_scene * 5 + 2) % KEEP["scenes"]], hidden["things"], n_scene, name))
                n_scene += 1
                ref = len(scenes) - 1
            else:
                name = title(kind)
                q = done[kind]
                done[kind] += 1
                if kind in MADE:
                    ref = BOARDS + q
                else:
                    to = match if kind == "match3" else puz[kind]
                    to.append(dict({"name": name}, **tuned[kind][q]))
                    ref = len(to) - 1
            fresh.append({"type": kind, "ref": ref, "name": name})
        for q, l in enumerate(fresh):
            l["id"] = "X%s%d" % (prefix, q + 1)
        # the new ones between the old ones, evenly; the last level stays what it was
        seq, i, k = [], 0, 0
        n = len(mine) + len(fresh)
        while len(seq) < n:
            if mine and (k >= len(fresh) or i * len(fresh) <= k * (len(mine) - 1)) and (i < len(mine) - 1 or k >= len(fresh)):
                seq.append(mine[i]); i += 1
            else:
                seq.append(fresh[k]); k += 1
        apart(seq, lambda l: l["type"], [q for q, l in enumerate(seq) if l["id"].startswith("X")])
        for l in seq:
            all_levels.append({"id": l["id"], "ch": ch, "type": l["type"], "ref": l["ref"], "name": l["name"]})
    for kind in P.GAMES:
        if done[kind] != len(tuned[kind]):
            sys.exit("%s: %d boards used of %d" % (kind, done[kind], len(tuned[kind])))

    with tempfile.NamedTemporaryFile("w", suffix=".json", delete=False, encoding="utf-8") as f:
        json.dump(wheels, f, ensure_ascii=False)
    try:
        subprocess.check_call(["node", os.path.join(ROOT, "tools", "content", "gen-words.js"), "--world", f.name, str(KEEP["words"])])
    finally:
        os.unlink(f.name)
    hidden["scenes"] = scenes
    lv["levels"], lv["countries"] = all_levels, countries
    save("match", match); save("quiz", quiz); save("hidden", hidden); save("puzzles", puz); save("levels", lv)
    print("countries:", len(countries), "levels:", len(all_levels), "sayings:", len(puz["proverbs"]), "contests:", len(trivia))


if __name__ == "__main__":
    main()
