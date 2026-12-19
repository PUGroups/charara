"""Screenshots of word levels at phone sizes, one mid-swipe. Run: python3 tools/shot_words.py"""
import sys
from pathlib import Path
from playwright.sync_api import sync_playwright
URL = (Path(__file__).resolve().parent.parent / "index.html").as_uri()
ARGS = ["--use-angle=swiftshader", "--enable-unsafe-swiftshader", "--ignore-gpu-blocklist", "--enable-webgl"]
SIZES = [(390, 780), (360, 640)]
errs = []
with sync_playwright() as p:
    b = p.chromium.launch(args=ARGS)
    for (W, H) in SIZES:
        pg = b.new_page(viewport={"width": W, "height": H})
        pg.on("pageerror", lambda e: errs.append("PAGEERR " + str(e)))
        pg.goto(URL); pg.wait_for_timeout(1000)
        pg.evaluate("() => { const s = AL.App.store(); AL.Data.LEVELS.forEach((l, i) => { if (i < 30) AL.Store.record(s, l.id, 3); }); }")
        for ref in (4, 7):
            idx = pg.evaluate("(r) => AL.Data.LEVELS.findIndex(l => l.type === 'words' && l.ref === r)", ref)
            pg.evaluate("(i) => AL.App.startLevel(i)", idx); pg.wait_for_timeout(800)
            cs = pg.evaluate("""() => Array.from(document.querySelectorAll('.wv-box .tile')).map(t => { const r = t.getBoundingClientRect(); return { ch: t.textContent, x: r.x + r.width / 2, y: r.y + r.height / 2 }; })""")
            w0 = pg.evaluate("AL.App.cur().game.cfg.words[0].w")
            used = set(); path = []
            for ch in w0:
                i = next(k for k, c in enumerate(cs) if c["ch"] == ch and k not in used); used.add(i); path.append(cs[i])
            pg.mouse.move(path[0]["x"], path[0]["y"]); pg.mouse.down()
            for q in path[1:]: pg.mouse.move(q["x"], q["y"], steps=3)
            pg.screenshot(path=f"/tmp/ws_{W}_{ref}_swipe.png")
            pg.mouse.up(); pg.wait_for_timeout(900)
            pg.screenshot(path=f"/tmp/ws_{W}_{ref}_found.png")
            print(W, H, "ref", ref, "overflow", pg.evaluate("document.documentElement.scrollWidth"), "grid", pg.evaluate("(() => { const g = document.querySelector('.wd-grid').getBoundingClientRect(); const w = document.querySelector('.wv-box').getBoundingClientRect(); const bd = document.getElementById('plBody').getBoundingClientRect(); return [Math.round(g.top), Math.round(g.bottom), Math.round(w.top), Math.round(w.bottom), Math.round(bd.bottom)]; })()"))
        pg.close()
    print("errors:", errs)
    b.close()
