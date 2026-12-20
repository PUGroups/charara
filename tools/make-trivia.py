#!/usr/bin/env python3
"""Builds assets/data/trivia.json (the contest levels: multiple-choice questions) from tools/trivia/*.txt.

Format of a source file (see the header of the files):
  == name of the level | its subject      starts a contest level (5 to 8 questions)
  --                                       starts a question
  <question line>
  = <right answer>
  x <wrong 1> | <wrong 2> | <wrong 3>
  # <short explanation, shown after the right answer>

The levels keep the order of the files (sorted by name) and of the lines. tools/make-countries.py puts them in the campaign by name.
Usage:  python3 tools/make-trivia.py      (writes the json and prints a summary; exits with an error on any mistake)
"""
import glob, json, os, re, sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "tools", "trivia")
OUT = os.path.join(ROOT, "assets", "data", "trivia.json")

SALAT = "ﷺ"
SALAT_TEXT = "صلى الله عليه وسلم"
DIACRITICS = re.compile("[\u064b-\u065f\u0670\u06d6-\u06ed]")  # the game draws no diacritics, so none may carry meaning


def fail(msg):
    sys.exit("make-trivia: " + msg)


def clean(t):
    return DIACRITICS.sub("", t.replace(SALAT, SALAT_TEXT)).strip()


def parse(path, levels):
    cur_level = None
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
        cur_level["qs"].append(cur)
        cur = None

    for no, raw in enumerate(lines, 1):
        l = raw.strip()
        if not l or (l.startswith("#") and cur is None):
            continue
        if l.startswith("=="):
            close()
            parts = [p.strip() for p in l[2:].split("|")]
            if len(parts) != 2 or not parts[0] or not parts[1]:
                fail(f"{path}:{no}: bad level line (== name | subject)")
            cur_level = {"name": clean(parts[0]), "topic": clean(parts[1]), "qs": [], "line": no, "file": os.path.basename(path)}
            levels.append(cur_level)
            continue
        if l.startswith("--"):
            close()
            if cur_level is None:
                fail(f"{path}:{no}: question before a level")
            cur = {"line": no}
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
    levels = []
    files = sorted(glob.glob(os.path.join(SRC, "*.txt")))
    if not files:
        fail("no source files under tools/trivia")
    for p in files:
        parse(p, levels)

    names = set()
    seen = set()
    out = []
    total = 0
    for lv in levels:
        where = f"{lv['file']}:{lv['line']} ({lv['name']})"
        if lv["name"] in names:
            fail(f"{where}: two levels have this name")
        names.add(lv["name"])
        if not 5 <= len(lv["qs"]) <= 8:
            fail(f"{where}: {len(lv['qs'])} questions (5 to 8 wanted)")
        qs = []
        for q in lv["qs"]:
            text, right, note = clean(q["q"]), clean(q["a"]), clean(q["n"])
            wrong = [clean(w) for w in q["w"]]
            at = f"{lv['file']}:{q['line']}: {text[:40]}"
            if len(wrong) != 3:
                fail(f"{at}: needs exactly three wrong answers")
            opts = [right] + wrong
            if len(set(opts)) != 4 or any(not o for o in opts):
                fail(f"{at}: options repeat or are empty")
            if text in seen:
                fail(f"{at}: repeated question")
            seen.add(text)
            if len(text) > 150:
                fail(f"{at}: question too long ({len(text)})")
            if max(len(o) for o in opts) > 60:
                fail(f"{at}: an option is too long")
            if len(note) > 220:
                fail(f"{at}: note too long ({len(note)})")
            qs.append({"q": text, "o": opts, "n": note})
            total += 1
        out.append({"name": lv["name"], "topic": lv["topic"], "qs": qs})

    with open(OUT, "w", encoding="utf-8") as f:
        json.dump(out, f, ensure_ascii=False, separators=(",", ":"))
        f.write("\n")
    print("contest levels:", len(out), "| questions:", total, "| bytes:", os.path.getsize(OUT))


main()
