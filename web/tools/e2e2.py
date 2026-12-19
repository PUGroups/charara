"""Second check: hints, cooldown, reload-and-continue, menu restart, desktop layout. Run: python3 tools/e2e2.py [w h]"""
import json, sys
from pathlib import Path
from playwright.sync_api import sync_playwright
W, H = (int(sys.argv[1]), int(sys.argv[2])) if len(sys.argv) > 2 else (1280, 720)
errs = []
with sync_playwright() as p:
    b = p.chromium.launch(args=["--use-angle=swiftshader", "--enable-unsafe-swiftshader", "--ignore-gpu-blocklist", "--enable-webgl"])
    pg = b.new_page(viewport={"width": W, "height": H})
    pg.on("pageerror", lambda e: errs.append("PAGEERR " + str(e)))
    pg.goto((Path(__file__).resolve().parent.parent / "index.html").as_uri()); pg.wait_for_timeout(1200)
    def open_attic():
        pg.evaluate("() => { const s = AL.App.store(); AL.Data.LEVELS.forEach((l, i) => { if (i < 7) AL.Store.record(s, l.id, 3); }); AL.App.save(); }")
        pg.evaluate("(i) => AL.App.startLevel(i)", pg.evaluate("AL.Data.LEVELS.findIndex(l => l.type === 'attic')")); pg.wait_for_timeout(700)
    open_attic()
    pg.click("#inNew"); pg.wait_for_timeout(300)
    state = lambda: json.loads(pg.evaluate("localStorage.getItem('alillya.v1')"))
    pg.click("#btnHint"); pg.wait_for_timeout(900)
    print("hints:", state()["hints"], "cool class:", pg.evaluate("document.getElementById('btnHint').classList.contains('cool')"))
    pg.screenshot(path="/tmp/f1_hint.png")
    pg.click("#btnHint"); pg.wait_for_timeout(300)
    print("toast:", pg.evaluate("document.getElementById('toast').textContent"))
    items = pg.evaluate("AL.Data.ITEMS")
    def scene_click(x, y):
        pt = pg.evaluate("""([x,y]) => { const pan=document.getElementById('pan'), svg=document.getElementById('scene'), k=AL.Stage.scale();
          pan.scrollLeft = Math.max(0, x*k - pan.clientWidth/2); const r = svg.getBoundingClientRect(); return [r.left + x*k, r.top + y*k]; }""", [x, y])
        pg.mouse.click(pt[0], pt[1])
    for it in items[:4]: scene_click(it["x"], it["y"]); pg.wait_for_timeout(450)
    pg.screenshot(path="/tmp/f2_four.png")
    n = len(state()["found"]); print("found before reload:", n)
    pg.reload(); pg.wait_for_timeout(1200)
    open_attic()                                             # saved attic progress is picked up again, with no intro card
    print("intro card shown again:", pg.evaluate("!document.getElementById('intro').hidden"))
    print("chips on after reload:", pg.evaluate("document.querySelectorAll('.chip.on').length"), "count:", pg.inner_text("#count"))
    pg.click("#btnMenu"); pg.wait_for_timeout(200); pg.click("#mnNew"); pg.wait_for_timeout(150); pg.click("#mnNew"); pg.wait_for_timeout(400)
    print("after restart found:", len(state()["found"]))
    pg.screenshot(path="/tmp/f3_restart.png")
    print("errors:", errs)
    b.close()
