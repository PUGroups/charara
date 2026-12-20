#!/usr/bin/env python3
"""Builds assets/data/party.json (the question bank of the friends challenge) from tools/party/bank-*.txt.

Format of a bank file (see the header of the files):
  == id | name          starts a category
  -- d                   starts a question (d = 1 easy, 2 medium, 3 hard)
  <question line>
  = <right answer>
  x <wrong 1> | <wrong 2> | <wrong 3>
  # <short explanation>

Usage:  python3 tools/make-party.py        (writes the json and prints a summary; exits with an error on any mistake)
"""
import glob, json, os, re, sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "tools", "party")
OUT = os.path.join(ROOT, "assets", "data", "party.json")

# categories that hold religious knowledge: they need a religious review before the game is published
REVIEW = {"din", "sira"}
# the font has no glyph for the ligature, and the sentence is clearer spelled out; diacritics are removed because the game draws none
SALAT = "ﷺ"
SALAT_TEXT = "صلى الله عليه وسلم"
DIACRITICS = re.compile("[\u064b-\u065f\u0670\u06d6-\u06ed]")  # the game draws no diacritics, so none may carry meaning


def fail(msg):
    sys.exit("make-party: " + msg)


def parse(path, cats, qs):
    cat = None
    cur = None
    with open(path, encoding="utf-8") as f:
        lines = [l.rstrip("\n") for l in f]

    def close():
        nonlocal cur
        if cur is None:
            return
        for k in ("q", "a", "w", "n"):
            if not cur.get(k):
                fail(f"{path}:{cur['line']}: question without '{k}': {cur.get('q')}")
        qs.append(cur)
        cur = None

    for no, raw in enumerate(lines, 1):
        l = raw.strip()
        if not l or l.startswith("#") and cur is None:
            continue
        if l.startswith("=="):
            close()
            parts = [p.strip() for p in l[2:].split("|")]
            if len(parts) != 2:
                fail(f"{path}:{no}: bad category line")
            cat = parts[0]
            if cat not in cats:
                cats[cat] = parts[1]
            continue
        if l.startswith("--"):
            close()
            if cat is None:
                fail(f"{path}:{no}: question before a category")
            d = int(l[2:].strip())
            if d not in (1, 2, 3):
                fail(f"{path}:{no}: difficulty must be 1, 2 or 3")
            cur = {"line": no, "c": cat, "d": d, "pos": 0}
            continue
        if cur is None:
            fail(f"{path}:{no}: text outside a question: {l}")
        if l.startswith("="):
            cur["a"] = l[1:].strip()
        elif l.startswith("x ") or l == "x":
            cur["w"] = [w.strip() for w in l[1:].split("|")]
        elif l.startswith("#"):
            cur["n"] = l[1:].strip()
        elif "q" not in cur:
            cur["q"] = l
        else:
            fail(f"{path}:{no}: unexpected line: {l}")
    close()


def main():
    cats = {}
    qs = []
    files = sorted(glob.glob(os.path.join(SRC, "bank-*.txt")))
    if not files:
        fail("no bank files under tools/party")
    for p in files:
        parse(p, cats, qs)

    seen = set()
    out = []
    for q in qs:
        def clean(t):
            return DIACRITICS.sub("", t.replace(SALAT, SALAT_TEXT))
        text, right, note = clean(q["q"]), clean(q["a"]), clean(q["n"])
        wrong = [clean(w) for w in q["w"]]
        where = f"line {q['line']} ({q['c']}): {text[:40]}"
        if len(wrong) != 3:
            fail(f"{where}: needs exactly three wrong answers")
        opts = [right] + wrong
        if len(set(opts)) != 4:
            fail(f"{where}: options repeat")
        if text in seen:
            fail(f"{where}: repeated question")
        seen.add(text)
        if len(text) > 120:
            fail(f"{where}: question too long ({len(text)})")
        if max(len(o) for o in opts) > 60:
            fail(f"{where}: an option is too long")
        out.append({"c": q["c"], "d": q["d"], "q": text, "o": opts, "n": note})

    data = {
        "ver": 1,
        "cats": [{"id": k, "name": v, "rev": k in REVIEW} for k, v in cats.items()],
        "q": out,
    }
    with open(OUT, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=0, separators=(",", ":"))
        f.write("\n")
    per = {}
    for q in out:
        per[q["c"]] = per.get(q["c"], 0) + 1
    print("questions:", len(out), "| categories:", {cats[k]: n for k, n in per.items()})
    lv = {1: 0, 2: 0, 3: 0}
    for q in out:
        lv[q["d"]] += 1
    print("levels:", lv, "| bytes:", os.path.getsize(OUT))


main()
