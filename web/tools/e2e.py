"""End-to-end play-through in headless Chromium (phone-sized). Run: python3 tools/e2e.py"""
import json, sys
from pathlib import Path
from playwright.sync_api import sync_playwright

URL = (Path(__file__).resolve().parent.parent / "index.html").as_uri()
W, H = (int(sys.argv[1]), int(sys.argv[2])) if len(sys.argv) > 2 else (390, 780)
errs = []
ARGS = ["--use-angle=swiftshader", "--enable-unsafe-swiftshader", "--ignore-gpu-blocklist", "--enable-webgl"]
def noisy(t):
    return "GPU stall" in t or "ReadPixels" in t or "fonts.g" in t or "ERR_" in t or "Failed to load resource" in t

with sync_playwright() as p:
    b = p.chromium.launch(args=ARGS)
    pg = b.new_page(viewport={"width": W, "height": H})
    pg.on("pageerror", lambda e: errs.append("PAGEERR " + str(e)))
    pg.on("console", lambda m: errs.append("CONSOLE " + m.text) if m.type == "error" and not noisy(m.text) else None)
    pg.goto(URL); pg.wait_for_timeout(1200)
    # the attic is level 8 of the campaign: open it the way a player would (after the seven levels before it)
    pg.evaluate("() => { const s = AL.App.store(); AL.Data.LEVELS.forEach((l, i) => { if (i < 7) AL.Store.record(s, l.id, 3); }); }")
    idx = pg.evaluate("AL.Data.LEVELS.findIndex(l => l.type === 'attic')")
    pg.evaluate("(i) => AL.App.startLevel(i)", idx); pg.wait_for_timeout(700)
    pg.screenshot(path="/tmp/e1_intro.png")
    pg.click("#inNew"); pg.wait_for_timeout(300)
    pg.screenshot(path="/tmp/e2_start.png")
    print("overflow:", pg.evaluate("document.documentElement.scrollWidth"), "vs", W)

    state = lambda: json.loads(pg.evaluate("localStorage.getItem('alillya.v1')"))
    items = pg.evaluate("AL.Data.ITEMS")

    def scene_click(x, y):
        pt = pg.evaluate("""([x,y]) => { const pan=document.getElementById('pan'), svg=document.getElementById('scene'), k=AL.Stage.scale();
          pan.scrollLeft = Math.max(0, x*k - pan.clientWidth/2); const r = svg.getBoundingClientRect(); return [r.left + x*k, r.top + y*k]; }""", [x, y])
        pg.mouse.click(pt[0], pt[1])

    scene_click(30, 120); pg.wait_for_timeout(300)           # stray tap: a miss
    print("misses:", state()["misses"])
    for i, it in enumerate(items):
        scene_click(it["x"] + 6, it["y"] - 5)
        pg.wait_for_timeout(420)
        if i == 2: pg.screenshot(path="/tmp/e3_found3.png")
    pg.wait_for_timeout(1200)
    st = state(); print("found:", len(st["found"]), "of", len(items))
    pg.screenshot(path="/tmp/e4_allfound.png")

    scene_click(1060, 520); pg.wait_for_selector("#sheetGears:not([hidden])", timeout=3000); pg.wait_for_timeout(300)
    pg.screenshot(path="/tmp/e5_gears0.png")

    def peg_xy(i):
        return pg.evaluate("""(i) => { const r = document.getElementById('board').getBoundingClientRect(), p = AL.Data.BOARD.pegs[i];
          return [r.left + p.x*r.width/400, r.top + p.y*r.height/260]; }""", i)
    def place(r, peg):
        pg.click('.gbtn[data-r="%d"]' % r); pg.wait_for_timeout(120)
        x, y = peg_xy(peg); pg.mouse.click(x, y); pg.wait_for_timeout(200)

    place(38, 1); place(28, 0)                                 # a jam on purpose
    pg.screenshot(path="/tmp/e6_jam.png")
    pg.click("#gearReset"); pg.wait_for_timeout(200)
    place(28, 0); place(20, 1); pg.screenshot(path="/tmp/e7_two.png"); place(38, 2)
    pg.wait_for_timeout(500); pg.screenshot(path="/tmp/e8_solved.png")
    pg.wait_for_selector("#sheetGears", state="hidden", timeout=5000)
    print("machine:", state()["machine"])
    pg.wait_for_timeout(1200); pg.screenshot(path="/tmp/e9_powered.png")

    scene_click(1295, 560); pg.wait_for_selector("#sheetLock:not([hidden])", timeout=3000); pg.wait_for_timeout(300)
    pg.screenshot(path="/tmp/e10_lock.png")

    def swipe(word):
        tiles = pg.evaluate("[...document.querySelectorAll('#wheelBox .tile')].map(t=>{const r=t.getBoundingClientRect();return [r.left+r.width/2,r.top+r.height/2,t.textContent]})")
        used, pts = set(), []
        for ch in word:
            k = next(i for i, t in enumerate(tiles) if t[2] == ch and i not in used); used.add(k); pts.append(tiles[k])
        pg.mouse.move(pts[0][0], pts[0][1]); pg.mouse.down()
        for t in pts[1:]: pg.mouse.move(t[0], t[1], steps=5)
        return pts
    pts = swipe("قدر"); pg.screenshot(path="/tmp/e11_swipe.png"); pg.mouse.up(); pg.wait_for_timeout(300)
    pg.screenshot(path="/tmp/e12_solved1.png"); pg.wait_for_timeout(900)
    swipe("ربص"); pg.mouse.up(); pg.wait_for_timeout(250); pg.screenshot(path="/tmp/e13_wrong.png"); pg.wait_for_timeout(900)
    for w in ["صلاة", "بدر", "بقرة", "قبلة"]:
        swipe(w); pg.mouse.up(); pg.wait_for_timeout(1000)
    # last word by tapping each tile, then confirm
    tiles = pg.evaluate("[...document.querySelectorAll('#wheelBox .tile')].map(t=>{const r=t.getBoundingClientRect();return [r.left+r.width/2,r.top+r.height/2,t.textContent]})")
    for ch in "صبر":
        t = next(t for t in tiles if t[2] == ch); pg.mouse.click(t[0], t[1]); pg.wait_for_timeout(120)
    pg.screenshot(path="/tmp/e14_tapmode.png")
    pg.click("#lkOk"); pg.wait_for_timeout(1500)
    print("open:", state()["open"], "solved:", state()["lock"]["solved"])
    pg.screenshot(path="/tmp/e15_opening.png")
    pg.wait_for_selector("#result:not([hidden])", timeout=9000); pg.wait_for_timeout(1500)     # the door opens, then the result card
    pg.screenshot(path="/tmp/e16_end.png")
    print("attic stars saved:", pg.evaluate("AL.Store.stars(AL.App.store(), AL.Data.LEVELS[%d].id)" % idx))
    print("errors:", errs)
    b.close()
