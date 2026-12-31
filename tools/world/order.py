#!/usr/bin/env python3
"""Puts the boards of every kind in order, easy to hard, along the whole journey. Runs after make-world.py; safe to run again.

The levels (id, name, kind, place) stay where they are; only which board a level shows is changed. Within a country the boards grow harder,
and the next country starts a little easier than the last one ended. The match boards belong to their names (an arch, a boat), so they stay
too and get more or fewer moves instead. What is measured lies in measured.json, written by Measure.kt; order.json remembers the first places,
so that make-world.py can start from them.

    python3 tools/world/order.py            order the boards
    python3 tools/world/order.py --goals    print the losses wanted of the match boards (for Measure.kt moves)
"""
import json, os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
DATA = os.path.join(os.path.dirname(os.path.dirname(HERE)), "assets", "data")
KINDS = ("tiles", "water", "path", "arrows", "rects", "bus", "planks", "ropes", "cubes", "bands", "nuts", "rings", "wool", "blocks")
WAVE = 1.7          # how many countries' worth of growth a single country goes through


def read(path, default=None):
    if default is not None and not os.path.exists(path):
        return default
    with open(path, encoding="utf-8") as f:
        return json.load(f)


def write(path, obj):
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, ensure_ascii=False, separators=(",", ":"))


def restore(levels):
    """Gives every level the board it had before the ordering."""
    first = read(os.path.join(HERE, "order.json"), {})
    for l in levels:
        l["ref"] = first.get(l["id"], l["ref"])


def place(levels):
    """How far on the journey each level is, with the wave of its country."""
    size = {}
    for l in levels:
        size[l["ch"]] = size.get(l["ch"], 0) + 1
    seen, out = {}, {}
    for l in levels:
        k = seen.get(l["ch"], 0)
        seen[l["ch"]] = k + 1
        out[l["id"]] = l["ch"] + 0.5 + ((k + 0.5) / size[l["ch"]] - 0.5) * WAVE
    return out


def goal(where, countries):
    """The part of the games, in 100, that a simple player should lose on a match board."""
    u = min(1.0, max(0.0, where / countries))
    return round(50 * u ** 0.75)


def main():
    lv = read(os.path.join(DATA, "levels.json"))
    levels = lv["levels"]
    where = place(levels)
    if "--goals" in sys.argv:
        for i, l in enumerate(levels):
            if l["type"] == "match3":
                print(l["ref"], 0 if i < 8 else goal(where[l["id"]], len(lv["countries"])))
        return
    restore(levels)
    write(os.path.join(HERE, "order.json"), {l["id"]: l["ref"] for l in levels if l["type"] in KINDS})
    measured = read(os.path.join(HERE, "measured.json"))
    for kind in KINDS:
        mine = [l for l in levels if l["type"] == kind]
        boards = sorted((l["ref"] for l in mine), key=lambda r: (measured[kind][str(r)], r))
        for l, r in zip(sorted(mine, key=lambda l: where[l["id"]]), boards):
            l["ref"] = r
    write(os.path.join(DATA, "levels.json"), lv)
    moves = read(os.path.join(HERE, "match-moves.json"), {})
    match = read(os.path.join(DATA, "match.json"))
    for k, n in moves.items():
        match[int(k)]["moves"] = n
    write(os.path.join(DATA, "match.json"), match)
    # the arrow boards of make-puzzles.py keep their names and get the sizes that Arrows.kt laid
    laid = read(os.path.join(HERE, "arrow-boards.json"), [])
    puz = read(os.path.join(DATA, "puzzles.json"))
    for c, b in zip(puz["arrows"], laid):
        c.update(b)
    write(os.path.join(DATA, "puzzles.json"), puz)


if __name__ == "__main__":
    main()
