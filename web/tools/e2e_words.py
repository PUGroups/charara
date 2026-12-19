"""Word level smoke test with real pointer input. Run: python3 tools/e2e_words.py [w] [h] [level index]"""
import json, sys
from pathlib import Path
from playwright.sync_api import sync_playwright

URL = (Path(__file__).resolve().parent.parent / "index.html").as_uri()
W, H = (int(sys.argv[1]), int(sys.argv[2])) if len(sys.argv) > 2 else (390, 780)
LV = int(sys.argv[3]) if len(sys.argv) > 3 else 2
ARGS = ["--use-angle=swiftshader", "--enable-unsafe-swiftshader", "--ignore-gpu-blocklist", "--enable-webgl"]
errs = []
def noisy(t):
    return "GPU stall" in t or "ReadPixels" in t or "fonts.g" in t or "ERR_" in t or "Failed to load resource" in t

def tile_centres(pg):
    return pg.evaluate("""() => Array.from(document.querySelectorAll('.wv-box .tile')).map(t => { const r = t.getBoundingClientRect(); return { ch: t.textContent, x: r.x + r.width / 2, y: r.y + r.height / 2 }; })""")

def swipe(pg, word):
    cs = tile_centres(pg); used = set(); path = []
    for ch in word:
        i = next(k for k, c in enumerate(cs) if c["ch"] == ch and k not in used)
        used.add(i); path.append(cs[i])
    pg.mouse.move(path[0]["x"], path[0]["y"]); pg.mouse.down()
    for p in path[1:]:
        pg.mouse.move(p["x"], p["y"], steps=4)
    pg.mouse.up()
    pg.wait_for_timeout(1000)

def tap_word(pg, word):
    cs = tile_centres(pg); used = set()
    for ch in word:
        i = next(k for k, c in enumerate(cs) if c["ch"] == ch and k not in used)
        used.add(i)
        pg.mouse.click(cs[i]["x"], cs[i]["y"]); pg.wait_for_timeout(120)
    pg.click(".wv-b[data-a='ok']")
    pg.wait_for_timeout(1000)

with sync_playwright() as p:
    b = p.chromium.launch(args=ARGS)
    pg = b.new_page(viewport={"width": W, "height": H}, has_touch=False)
    pg.on("pageerror", lambda e: errs.append("PAGEERR " + str(e)))
    pg.on("console", lambda m: errs.append("CONSOLE " + m.text) if m.type == "error" and not noisy(m.text) else None)
    pg.goto(URL); pg.wait_for_timeout(1200)
    pg.evaluate("""(n) => { const s = AL.App.store(); for (let i = 0; i < n; i++) AL.Store.record(s, AL.Data.LEVELS[i].id, 3); }""", LV)
    pg.evaluate("(n) => AL.App.startLevel(n)", LV); pg.wait_for_timeout(900)
    g = pg.evaluate("(() => { const c = AL.App.cur().game.cfg; return { name: c.name, letters: c.letters, words: c.words.map(x => x.w), accept: c.accept, w: c.w, h: c.h }; })()")
    print("level:", g["name"], g["letters"], g["words"])
    pg.screenshot(path="/tmp/w1_start.png")
    words = g["words"]
    swipe(pg, words[0]); pg.screenshot(path="/tmp/w2_first.png")
    print("found after swipe:", pg.evaluate("AL.App.cur().game.state().found"))
    swipe(pg, words[0]); print("again ok, found:", pg.evaluate("AL.Words.left(AL.App.cur().game.state())"))
    swipe(pg, g["accept"][0]); pg.screenshot(path="/tmp/w3_bonus.png")
    print("bonus:", pg.evaluate("AL.App.cur().game.state().bonus"))
    import itertools
    known = set(g["words"]) | set(g["accept"])
    bad = next("".join(t) for t in itertools.permutations(g["letters"], 3) if "".join(t) not in known)
    swipe(pg, bad)
    print("wrong:", pg.evaluate("AL.App.cur().game.state().wrong"))
    tap_word(pg, words[1]); pg.screenshot(path="/tmp/w4_tap.png")
    print("found after tap:", pg.evaluate("AL.App.cur().game.state().found"))
    pg.click("#plHint"); pg.wait_for_timeout(700); pg.screenshot(path="/tmp/w5_hint.png")
    print("hints:", pg.evaluate("AL.App.cur().game.state().hints"))
    for w in words[2:]:
        swipe(pg, w)
    pg.wait_for_timeout(1800)
    pg.screenshot(path="/tmp/w6_result.png")
    print("result visible:", pg.evaluate("!document.getElementById('result').hidden"), "stars saved:", pg.evaluate("JSON.stringify(AL.App.store().lv)"))
    print("overflow:", pg.evaluate("document.documentElement.scrollWidth"), "vs", W)
    print("errors:", errs[:8])
    b.close()
