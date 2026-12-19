"""Riddle level smoke test with real pointer and keyboard input. Run: python3 tools/e2e_quiz.py [w] [h] [quiz ref]"""
import itertools, sys
from pathlib import Path
from playwright.sync_api import sync_playwright

URL = (Path(__file__).resolve().parent.parent / "index.html").as_uri()
W, H = (int(sys.argv[1]), int(sys.argv[2])) if len(sys.argv) > 2 else (390, 780)
REF = int(sys.argv[3]) if len(sys.argv) > 3 else 2
ARGS = ["--use-angle=swiftshader", "--enable-unsafe-swiftshader", "--ignore-gpu-blocklist", "--enable-webgl"]
errs = []
def noisy(t):
    return "GPU stall" in t or "ReadPixels" in t or "fonts.g" in t or "ERR_" in t or "Failed to load resource" in t

def centres(pg):
    return pg.evaluate("""() => Array.from(document.querySelectorAll('.wv-box .tile')).map(t => { const r = t.getBoundingClientRect(); return { ch: t.textContent, x: r.x + r.width / 2, y: r.y + r.height / 2 }; })""")
def path_for(cs, word):
    used = set(); out = []
    for ch in word:
        i = next(k for k, c in enumerate(cs) if c["ch"] == ch and k not in used); used.add(i); out.append(cs[i])
    return out
def swipe(pg, word, wait=900):
    path = path_for(centres(pg), word)
    pg.mouse.move(path[0]["x"], path[0]["y"]); pg.mouse.down()
    for q in path[1:]: pg.mouse.move(q["x"], q["y"], steps=4)
    pg.mouse.up(); pg.wait_for_timeout(wait)
def tap(pg, word, wait=1300):
    for q in path_for(centres(pg), word):
        pg.mouse.click(q["x"], q["y"]); pg.wait_for_timeout(120)
    pg.wait_for_timeout(wait)

with sync_playwright() as p:
    b = p.chromium.launch(args=ARGS)
    pg = b.new_page(viewport={"width": W, "height": H})
    pg.on("pageerror", lambda e: errs.append("PAGEERR " + str(e)))
    pg.on("console", lambda m: errs.append("CONSOLE " + m.text) if m.type == "error" and not noisy(m.text) else None)
    pg.goto(URL); pg.wait_for_timeout(1000)
    pg.evaluate("() => { const s = AL.App.store(); AL.Data.LEVELS.forEach((l, i) => { if (i < 30) AL.Store.record(s, l.id, 3); }); }")
    idx = pg.evaluate("(r) => AL.Data.LEVELS.findIndex(l => l.type === 'riddle' && l.ref === r)", REF)
    pg.evaluate("(i) => AL.App.startLevel(i)", idx); pg.wait_for_timeout(900)
    answers = pg.evaluate("AL.App.cur().game.cfg.riddles.map(r => AL.Text.norm(r.a))")
    print("level index", idx, "answers", answers)
    pg.screenshot(path="/tmp/q1_start.png")
    # 1: wrong swipe, then right swipe
    ring = [c["ch"] for c in centres(pg)]
    bad = next("".join(t) for t in itertools.permutations(ring, len(answers[0])) if "".join(t) != answers[0])
    swipe(pg, bad); pg.screenshot(path="/tmp/q2_wrong.png")
    print("wrong:", pg.evaluate("AL.App.cur().game.state().wrong"))
    pg.click("#plHint"); pg.wait_for_timeout(500); pg.screenshot(path="/tmp/q3_hint.png")
    print("hints:", pg.evaluate("AL.App.cur().game.state().hints"))
    swipe(pg, answers[0], wait=1600); pg.screenshot(path="/tmp/q4_solved.png")
    print("solved:", pg.evaluate("AL.App.cur().game.state().solved"), "next button:", pg.is_visible("#qzNext"))
    pg.click("#qzNext"); pg.wait_for_timeout(700)
    # 2: tap mode (auto-check when full)
    tap(pg, answers[1]); pg.screenshot(path="/tmp/q5_tap.png")
    print("solved:", pg.evaluate("AL.App.cur().game.state().solved"))
    pg.click("#qzNext"); pg.wait_for_timeout(700)
    # 3: keyboard
    for ch in answers[2]:
        pg.evaluate("(k) => document.dispatchEvent(new KeyboardEvent('keydown', { key: k, bubbles: true }))", ch); pg.wait_for_timeout(60)
    pg.screenshot(path="/tmp/q5b_keys.png")
    pg.evaluate("() => document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', bubbles: true }))"); pg.wait_for_timeout(1500)
    print("solved:", pg.evaluate("AL.App.cur().game.state().solved"))
    for k in range(3, len(answers)):
        pg.click("#qzNext"); pg.wait_for_timeout(600)
        swipe(pg, answers[k], wait=1500)
    pg.screenshot(path="/tmp/q6_last.png")
    pg.click("#qzNext"); pg.wait_for_timeout(1800)
    pg.screenshot(path="/tmp/q7_result.png")
    print("result visible:", pg.evaluate("!document.getElementById('result').hidden"), "saved:", pg.evaluate("JSON.stringify(AL.App.store().lv['L' + (%d + 1)])" % idx))
    print("overflow:", pg.evaluate("document.documentElement.scrollWidth"), "vs", W)
    print("errors:", errs[:8])
    b.close()
