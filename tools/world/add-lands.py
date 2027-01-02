#!/usr/bin/env python3
"""Puts seven more countries between the Comoros and Palestine, 88 levels each. Runs after add-games.py; safe to run again.

What is written by hand is in lands.py, the questions in tools/trivia/14-lands.txt. The boards: lands-tuned.json (Tune.kt lands-plan.txt), the boards made
from a number alone stand at the end of MoreBoards.kt, those of the newer games at 48 and up in GameBoards.kt (Pick.kt <game> 48), and lands-seeds.json holds the
seeds of the sayings and the picture searches (Seeds.kt).
"""
import importlib.util, json, os, re, subprocess, sys, tempfile

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import content as C
import lands as N


def module(name):
    s = importlib.util.spec_from_file_location(name.replace("-", "_"), os.path.join(HERE, name + ".py"))
    m = importlib.util.module_from_spec(s)
    s.loader.exec_module(m)
    return m


W, G = module("make-world"), module("add-games")
# what was there before the seven countries came
KEEP = {"match": 214, "quiz": 44, "scenes": 48, "words": 63, "water": 93, "nuts": 88, "rects": 100, "arrows": 112, "blocks": 68, "pics": 47, "proverbs": 77, "trivia": 143}
# boards made from a number alone: how many there were
MADE = json.load(open(os.path.join(HERE, "lands-first.json"), encoding="utf-8"))


def main():
    tuned = W.beside("lands-tuned.json", None) or sys.exit("lands-tuned.json is missing")
    seeds = W.beside("lands-seeds.json", {})
    lv, match, quiz, hidden, puz, trivia = (W.load(n) for n in ("levels", "match", "quiz", "hidden", "puzzles", "trivia"))
    ids = [n[0] for n in N.LANDS]
    old = [c for c in lv["countries"] if c["id"] not in ids]
    names = [c["id"] for c in lv["countries"]]
    levels = {c["id"]: [l for l in lv["levels"] if names[l["ch"]] == c["id"]] for c in old}
    match, quiz = match[:KEEP["match"]], quiz[:KEEP["quiz"]]
    scenes = hidden["scenes"][:KEEP["scenes"]]
    for k in ("water", "nuts", "rects", "arrows", "blocks", "pics", "proverbs"):
        puz[k] = puz[k][:KEEP[k]]
    assert len(trivia) == KEEP["trivia"] + 4 * len(ids), len(trivia)
    wheels, done = [], {}
    n_say = n_pic = n_scene = 0
    fresh = {}
    for ci, (cid, name, sub, prefix, places, riddles) in enumerate(N.LANDS):
        places = places.split("|")
        amount = dict(N.AMOUNT)
        forms = dict(C.NAMES)
        for key, _, f in G.GAMES:
            amount[key] = N.EACH
            forms[key] = f
        used, turn, kinds, mine = {t["name"] for t in trivia}, {}, sorted(amount), []

        def title(kind):
            f = forms[kind].split("|")
            for _ in range(900):
                q = turn.get(kind, 0)
                turn[kind] = q + 1
                t = f[q % len(f)].format(places[(q * 3 + kinds.index(kind) * 5) % len(places)])
                if t not in used:
                    used.add(t)
                    return t
            sys.exit("no name left for " + kind)
        for kind, j in W.spread(amount):
            q = done.get(kind, 0)
            done[kind] = q + 1
            if kind == "trivia":
                ref = KEEP["trivia"] + ci * 4 + j
                t = trivia[ref]["name"]
                used.add(t)
            elif kind == "riddle":
                t = "ألغاز " + name
                used.add(t)
                quiz.append({"name": t, "riddles": [{"q": a, "a": b, "note": c} for a, b, c in riddles]})
                ref = len(quiz) - 1
            elif kind == "words":
                t = title(kind)
                wheels.append({"name": t, "n": 7, "limit": 8})
                ref = KEEP["words"] + len(wheels) - 1
            elif kind == "proverb":
                t = next(x for x in ("%s %s" % (w, p) for p in places[j * 4 + 1:] for w in ("حكمة", "مثل")) if x not in used)
                used.add(t)
                puz["proverbs"].append(W.saying(*N.SAYINGS[n_say], seeds.get("proverbs", {}).get(str(n_say), 9000 + n_say)))
                n_say += 1
                ref = len(puz["proverbs"]) - 1
            elif kind == "pics":
                t = title(kind)
                puz["pics"].append({"name": t, "title": t, "w": 8, "h": 8 + j, "seed": seeds.get("pics", {}).get(str(n_pic), 9300 + n_pic),
                                    "words": [{"w": w, "pic": C.PICS[w]} for w in N.PICKS[cid][j].split()]})
                n_pic += 1
                ref = len(puz["pics"]) - 1
            elif kind == "hidden":
                t = title(kind)
                scenes.append(W.scene(scenes[(n_scene * 5 + 3) % W.KEEP["scenes"]], hidden["things"], 40 + n_scene, t))
                n_scene += 1
                ref = len(scenes) - 1
            elif kind in MADE:
                t, ref = title(kind), MADE[kind] + q
            elif kind in tuned:
                t = title(kind)
                to = match if kind == "match3" else puz[kind]
                to.append(dict({"name": t}, **tuned[kind][q]))
                ref = len(to) - 1
            else:
                t, ref = title(kind), 48 + q
            mine.append({"id": "X%s%d" % (prefix, len(mine) + 1), "type": kind, "ref": ref, "name": t})
        fresh[cid] = mine
    countries, out = [], []
    at = next(i for i, c in enumerate(old) if c["id"] == "palestine")
    for c in old[:at] + [{"id": n[0], "name": n[1], "sub": n[2], "theme": n[0]} for n in N.LANDS] + old[at:]:
        ch = len(countries)
        countries.append(dict(c, room=ch))
        out += [{"id": l["id"], "ch": ch, "type": l["type"], "ref": l["ref"], "name": l["name"]} for l in (fresh.get(c["id"]) or levels[c["id"]])]
    with tempfile.NamedTemporaryFile("w", suffix=".json", delete=False, encoding="utf-8") as f:
        json.dump(wheels, f, ensure_ascii=False)
    try:
        subprocess.check_call(["node", os.path.join(W.ROOT, "tools", "content", "gen-words.js"), "--world", f.name, str(KEEP["words"])])
    finally:
        os.unlink(f.name)
    hidden["scenes"] = scenes
    lv["levels"], lv["countries"] = out, countries
    for n, o in (("match", match), ("quiz", quiz), ("hidden", hidden), ("puzzles", puz), ("levels", lv)):
        W.save(n, o)
    print("countries:", len(countries), "levels:", len(out))


if __name__ == "__main__":
    main()
