"""Shell smoke test: palace, welcome card, level map, a match-3 level, a purchase. Run: python3 tools/e2e_shell.py [w] [h]"""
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
    pg.goto(URL); pg.wait_for_timeout(1500)
    pg.screenshot(path="/tmp/s1_welcome.png")
    print("hub visible:", pg.evaluate("!document.getElementById('hub').hidden"), "gl:", pg.evaluate("AL.Hub.gl()"))
    pg.click("#wcLook"); pg.wait_for_timeout(500)
    pg.screenshot(path="/tmp/s2_hub.png")
    pg.click("#btnMap"); pg.wait_for_timeout(400)
    pg.screenshot(path="/tmp/s3_map.png")
    pg.click(".node[data-i='0']"); pg.wait_for_timeout(900)
    pg.screenshot(path="/tmp/s4_match.png")
    # play with the hint until the level ends
    for n in range(40):
        done = pg.evaluate("!AL.App.cur() || !!document.getElementById('result') && !document.getElementById('result').hidden")
        if done: break
        pg.evaluate("""() => { const g = AL.App.cur().game, s = g.state(); const h = AL.Match.hint(s); if (h && !g.busy()) g.swap(h[0], h[1]); }""")
        pg.wait_for_timeout(1700)
        if n == 1: pg.screenshot(path="/tmp/s5_match_play.png")
    pg.wait_for_timeout(1800)
    pg.screenshot(path="/tmp/s6_result.png")
    st = json.loads(pg.evaluate("localStorage.getItem('qasr.v1')"))
    print("saved:", st["lv"], "balance:", pg.evaluate("AL.Store.balance(AL.App.store())"))
    pg.click("#rsHub"); pg.wait_for_timeout(900)
    pg.screenshot(path="/tmp/s7_hub_after.png")
    pg.evaluate("AL.Hub.select('m.rug')"); pg.wait_for_timeout(1200)
    pg.screenshot(path="/tmp/s8_decor.png")
    print("overflow:", pg.evaluate("document.documentElement.scrollWidth"), "vs", W)
    print("errors:", errs[:8])
    b.close()
