#!/usr/bin/env python3
"""Writes assets/data/known-words.json: real Arabic words that the letter wheels can spell but the levels do not ask for.

They are neither bonus words nor mistakes (a mistake may cost a heart), so the list is generous. Run it after words.json has changed:
    pip install pyspellchecker      (MIT; its Arabic word list)
    python3 tools/content/make-known.py
"""
import gzip, itertools, json, os, re
import spellchecker

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")
WORDS = os.path.join(ROOT, "assets", "data", "words.json")
OUT = os.path.join(ROOT, "assets", "data", "known-words.json")


def norm(w):
    """As Text.norm in the game."""
    return re.sub("[\u0622\u0623\u0625\u0671]", "\u0627", re.sub("[\u064b-\u065f\u0670\u0640]", "", w)).replace("\u0649", "\u064a")


listed = {norm(w) for w in json.load(gzip.open(os.path.join(os.path.dirname(spellchecker.__file__), "resources", "ar.json.gz")))}
# the words of every wheel are known on the others too
levels = json.load(open(WORDS, encoding="utf-8"))
listed |= {norm(x["w"]) for l in levels for x in l["words"]} | {norm(w) for l in levels for w in l["accept"]}
known = set()
for l in levels:
    for k in range(3, len(l["letters"]) + 1):
        known |= {w for w in (norm("".join(p)) for p in itertools.permutations(l["letters"], k)) if w in listed}
with open(OUT, "w", encoding="utf-8") as f:
    json.dump(sorted(known), f, ensure_ascii=False, separators=(",", ":"))
print(len(known), "words for", len(levels), "wheels")
