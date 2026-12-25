#!/usr/bin/env python3
"""The plan of the levels that the long journey adds: which kinds, how many and how hard. Writes a list for Tune.kt, which chooses the boards.

    python3 tools/world/plan.py > plan.txt      then Tune.kt plan.txt tuned.json, then make-world.py
"""
import content as C

ORDER = ["andalus", "algeria", "egypt", "sham", "gaza", "iraq", "yemen", "morocco", "tunisia"] + [n[0] for n in C.NEW] + ["palestine", "saudi"]


def counts(cid):
    if cid in C.OLD:
        d = dict(C.MORE)
        if cid in ("palestine", "saudi"):
            for k, v in C.LAST.items():
                d[k] += v
        return d
    return dict(C.WHOLE)


def base(cid):
    i = ORDER.index(cid)
    if i < 9:
        return 1 + 2 * i
    return 12.5 + (i - 9) * 0.6 if i < 22 else 20


def tier(cid, j, n):
    """How hard the j-th of n levels of a kind is in a country, 0 to 21: it grows on the way through the country."""
    return max(0, min(21, round(base(cid) - 4 + 7 * (j + 0.5) / n)))


GAMES = ["match3", "water", "nuts", "rects", "arrows", "blocks", "bands", "cubes", "wool", "tiles", "bus", "rings", "planks", "path", "ropes"]

if __name__ == "__main__":
    for kind in GAMES:
        print(kind, " ".join(str(tier(c, j, counts(c).get(kind, 0))) for c in ORDER for j in range(counts(c).get(kind, 0))))
