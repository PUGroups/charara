"""A tour of the whole game with real clicks: welcome, first level, the map, one level of every kind, the pause menu, a purchase, a reload.
Run: python3 tools/e2e_tour.py [w] [h]"""
import json, sys
from pathlib import Path
from playwright.sync_api import sync_playwright

URL = (Path(__file__).resolve().parent.parent / "index.html").as_uri()
W, H = (int(sys.argv[1]), int(sys.argv[2])) if len(sys.argv) > 2 else (390, 780)
ARGS = ["--use-angle=swiftshader", "--enable-unsafe-swiftshader", "--ignore-gpu-blocklist", "--enable-webgl"]
errs = []
def noisy(t):
    return "GPU stall" in t or "ReadPixels" in t or "fonts.g" in t or "ERR_" in t or "Failed to load resource" in t
def ok(cond, msg):
    print(("ok   " if cond else "FAIL ") + msg)
    if not cond: errs.append("CHECK " + msg)

with sync_playwright() as p:
    b = p.chromium.launch(args=ARGS)
    pg = b.new_page(viewport={"width": W, "height": H})
    pg.on("pageerror", lambda e: errs.append("PAGEERR " + str(e)))
    pg.on("console", lambda m: errs.append("CONSOLE " + m.text) if m.type == "error" and not noisy(m.text) else None)
    overflow = lambda: pg.evaluate("document.documentElement.scrollWidth - document.documentElement.clientWidth")
    shown = lambda sel: pg.evaluate("(s) => { const e = document.querySelector(s); return !!e && !e.hidden && e.offsetParent !== null; }", sel)

    pg.goto(URL); pg.wait_for_timeout(1500)
    ok(shown("#hub"), "palace screen at the start")
    ok(pg.query_selector("#wcGo") is not None, "welcome card offers to start")
    pg.screenshot(path="/tmp/t1_welcome.png")
    pg.click("#wcGo"); pg.wait_for_timeout(1200)
    ok(shown("#play") and pg.evaluate("AL.App.cur().i") == 0, "\"start\" opens the first level")
    pg.click("#plBack"); pg.wait_for_timeout(300)
    ok(pg.query_selector("#mnExit") is not None, "pause menu offers a way out")
    pg.click("#mnExit"); pg.wait_for_timeout(500)
    ok(shown("#map"), "back on the map")

    # progress so every level can be tried; the first 31 done with one star each
    pg.evaluate("() => { const s = AL.App.store(); AL.Data.LEVELS.forEach((l, i) => { if (i < 31) AL.Store.record(s, l.id, 1); }); AL.App.save(); AL.App.goMap(); }")
    pg.wait_for_timeout(500)
    ok(pg.evaluate("document.querySelectorAll('#mapBody .node').length") == 32, "32 level nodes on the map")
    ok(pg.evaluate("document.querySelectorAll('#mapBody .node.lock').length") == 0, "none locked once 31 are done")
    pg.screenshot(path="/tmp/t2_map.png")
    ok(overflow() <= 0, "map: no horizontal overflow")

    kinds = {}
    for i, l in enumerate(pg.evaluate("AL.Data.LEVELS")):
        kinds.setdefault(l["type"], i)
    print("first level of each kind:", kinds)
    for t, i in kinds.items():
        pg.evaluate("AL.App.goMap()"); pg.wait_for_timeout(300)
        node = pg.locator("#mapBody .node[data-i='%d']" % i)
        node.scroll_into_view_if_needed(); node.click(); pg.wait_for_timeout(1300)
        screen = "#app" if t == "attic" else "#play"
        ok(shown(screen), "%s (level %d) opens from the map" % (t, i + 1))
        if t == "attic" and pg.query_selector("#inNew") and shown("#inNew"):
            pg.click("#inNew"); pg.wait_for_timeout(400)
        ok(overflow() <= 0, "%s: no horizontal overflow" % t)
        pg.screenshot(path="/tmp/t3_%s.png" % t)

    # a purchase with real clicks
    pg.evaluate("AL.App.goHub({bump:true})"); pg.wait_for_timeout(1000)
    before = pg.evaluate("AL.Store.balance(AL.App.store())")
    pg.click("#hubSlots .sbtn[data-id='m.rug']"); pg.wait_for_timeout(700)
    ok(shown("#decor"), "decor sheet opens for the rug")
    pg.screenshot(path="/tmp/t4_decor.png")
    pg.click("#dcGo"); pg.wait_for_timeout(700)
    cost = pg.evaluate("AL.Data.ROOMS[0].slots[0].cost")
    after = pg.evaluate("AL.Store.balance(AL.App.store())")
    ok(before - after == cost and pg.evaluate("!!AL.App.store().own['m.rug']"), "bought the rug for %d stars (%d -> %d)" % (cost, before, after))
    pg.click("#decor .look:nth-child(2)"); pg.wait_for_timeout(300)
    pg.click("#dcGo"); pg.wait_for_timeout(500)
    ok(pg.evaluate("AL.App.store().own['m.rug']") == "b" and pg.evaluate("AL.Store.balance(AL.App.store())") == after, "changing the look is free")
    ok(overflow() <= 0, "palace: no horizontal overflow")

    # everything survives a reload
    pg.reload(); pg.wait_for_timeout(1500)
    s = pg.evaluate("AL.App.store()")
    ok(s["own"].get("m.rug") == "b" and len(s["lv"]) == 31, "the save survives a reload (%d levels, rug %s)" % (len(s["lv"]), s["own"].get("m.rug")))
    b.close()

fails = [e for e in errs if not e.startswith("CHECK")]
print("page errors:", fails if fails else "none")
sys.exit(1 if errs else 0)
