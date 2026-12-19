"""Lost-things level smoke test with real pointer input. Run: python3 tools/e2e_hidden.py [w] [h] [hidden ref]"""
import sys
from pathlib import Path
from playwright.sync_api import sync_playwright

URL = (Path(__file__).resolve().parent.parent / "index.html").as_uri()
W, H = (int(sys.argv[1]), int(sys.argv[2])) if len(sys.argv) > 2 else (390, 780)
REF = int(sys.argv[3]) if len(sys.argv) > 3 else 0
ARGS = ["--use-angle=swiftshader", "--enable-unsafe-swiftshader", "--ignore-gpu-blocklist", "--enable-webgl"]
errs = []
def noisy(t):
    return "GPU stall" in t or "ReadPixels" in t or "fonts.g" in t or "ERR_" in t or "Failed to load resource" in t
def ok(cond, msg):
    print(("ok   " if cond else "FAIL ") + msg)
    if not cond: errs.append("CHECK " + msg)

def screen(pg, x, y):
    """scene point -> page pixels"""
    r = pg.evaluate("(() => { const r = document.querySelector('.ho-svg').getBoundingClientRect(); return { l: r.left, t: r.top, w: r.width, h: r.height }; })()")
    return r["l"] + x / 700 * r["w"], r["t"] + y / 900 * r["h"]
def st(pg): return pg.evaluate("(() => { const s = AL.App.cur().game.state(); return { found: s.found, misses: s.misses, hints: s.hints }; })()")

with sync_playwright() as p:
    b = p.chromium.launch(args=ARGS)
    pg = b.new_page(viewport={"width": W, "height": H})
    pg.on("pageerror", lambda e: errs.append("PAGEERR " + str(e)))
    pg.on("console", lambda m: errs.append("CONSOLE " + m.text) if m.type == "error" and not noisy(m.text) else None)
    pg.goto(URL); pg.wait_for_timeout(1000)
    pg.evaluate("() => { const s = AL.App.store(); AL.Data.LEVELS.forEach((l, i) => { if (i < 30) AL.Store.record(s, l.id, 3); }); }")
    idx = pg.evaluate("(r) => AL.Data.LEVELS.findIndex(l => l.type === 'hidden' && l.ref === r)", REF)
    ok(idx >= 0, "level index found: %d" % idx)
    pg.evaluate("(i) => AL.App.startLevel(i)", idx); pg.wait_for_timeout(900)
    things = pg.evaluate("AL.App.cur().game.things().map(t => ({ id: t.id, x: t.x, y: t.y, name: t.name }))")
    print("things:", [t["name"] for t in things])
    ok(len(things) == 7, "seven things")
    ok(pg.evaluate("document.querySelectorAll('.ho-tray .chip').length") == 7, "seven chips in the tray")
    ok(pg.evaluate("document.querySelectorAll('.ho-tray .chip.on').length") == 0, "no chip lit at the start")
    box = pg.evaluate("(() => { const r = document.querySelector('.ho-svg').getBoundingClientRect(); return [Math.round(r.width), Math.round(r.height), Math.round(r.top), Math.round(r.bottom)]; })()")
    tray = pg.evaluate("(() => { const r = document.querySelector('.ho-tray').getBoundingClientRect(); return [Math.round(r.top), Math.round(r.height)]; })()")
    print("scene box (w,h,top,bottom):", box, "tray (top,height):", tray)
    ok(box[0] <= W, "scene no wider than the screen")
    ok(box[3] <= tray[0] + 1, "scene ends above the tray")
    pg.screenshot(path="/tmp/h1_start.png")

    # a wrong tap in an empty corner of the scene
    x, y = screen(pg, 20, 20); pg.mouse.click(x, y); pg.wait_for_timeout(300)
    ok(st(pg)["misses"] == 1, "a stray tap counts as a miss")
    ok(pg.evaluate("document.querySelectorAll('#hoFx .ripple').length") >= 1, "ripple shown")

    # hint, then a second hint at once: cooldown
    pg.click("#plHint"); pg.wait_for_timeout(300)
    ok(st(pg)["hints"] == 1, "hint counted")
    ok(pg.evaluate("document.querySelectorAll('#hoFx .hring').length") == 2, "hint ring drawn")
    ok(pg.evaluate("document.querySelectorAll('.ho-tray .chip.hl').length") == 1, "chip of the hinted thing glows")
    pg.screenshot(path="/tmp/h2_hint.png")
    pg.click("#plHint"); pg.wait_for_timeout(300)
    ok(st(pg)["hints"] == 1, "second hint refused (cooldown)")
    ok("بعد" in pg.inner_text("#toast"), "cooldown toast: " + pg.inner_text("#toast"))

    # find the first thing by really tapping it
    x, y = screen(pg, things[0]["x"], things[0]["y"]); pg.mouse.click(x, y); pg.wait_for_timeout(1300)
    ok(st(pg)["found"][0] is True, "first thing found by a real tap")
    ok(pg.evaluate("document.querySelectorAll('.ho-tray .chip.on').length") == 1, "its chip lights up")
    ok(pg.evaluate("document.querySelectorAll('.ho-tray .chip.hl').length") == 0, "the hint glow is gone")
    ok(pg.evaluate("document.querySelectorAll('#hoFx .hring').length") == 0, "the ring is gone")
    pg.screenshot(path="/tmp/h3_one.png")
    m0 = st(pg)["misses"]
    pg.mouse.click(x, y); pg.wait_for_timeout(250)
    ok(st(pg)["misses"] == m0, "tapping the empty spot again is not a miss")
    ok(pg.inner_text("#hoN .gv").strip() == "1/7", "counter chip: " + pg.inner_text("#hoN .gv"))

    # the rest
    for i in range(1, 7):
        x, y = screen(pg, things[i]["x"], things[i]["y"]); pg.mouse.click(x, y); pg.wait_for_timeout(260)
        if i == 4: pg.screenshot(path="/tmp/h4_mid.png")
    pg.wait_for_timeout(2600)
    ok(pg.is_visible("#result") if pg.query_selector("#result") else False, "result card shown")
    pg.screenshot(path="/tmp/h5_result.png")
    stars = pg.evaluate("AL.Store.stars(AL.App.store(), AL.Data.LEVELS[%d].id)" % idx)
    ok(stars == 3, "3 stars saved (1 miss + 1 hint = 4 points): got %s" % stars)
    over = pg.evaluate("document.documentElement.scrollWidth - document.documentElement.clientWidth")
    ok(over <= 0, "no horizontal overflow (%s)" % over)
    b.close()

fails = [e for e in errs if not e.startswith("CHECK")]
print("page errors:", fails if fails else "none")
sys.exit(1 if errs else 0)
