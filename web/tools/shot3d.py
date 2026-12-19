"""Screenshots of the palace rooms (needs WebGL; uses software rendering). Run: python3 tools/shot3d.py room v n w h out"""
import sys
from pathlib import Path
from playwright.sync_api import sync_playwright
HTML = (Path(__file__).resolve().parent / "palace.html").as_uri()
def shoot(jobs, w=390, h=420):
    with sync_playwright() as p:
        b = p.chromium.launch(args=["--use-angle=swiftshader", "--enable-unsafe-swiftshader", "--ignore-gpu-blocklist", "--enable-webgl"])
        pg = b.new_page(viewport={"width": w, "height": h})
        errs = []
        pg.on("pageerror", lambda e: errs.append(str(e)))
        pg.on("console", lambda m: errs.append(m.text) if m.type in ("error", "warning") else None)
        for room, v, n, out in jobs:
            pg.goto(f"{HTML}?room={room}&v={v}&n={n}")
            pg.wait_for_function("window.__done === true", timeout=20000)
            pg.wait_for_timeout(500)
            pg.screenshot(path=out)
        print("webgl ok:", pg.evaluate("window.__ok"), "errors:", errs[:5])
        b.close()
if __name__ == "__main__":
    a = sys.argv[1:]
    shoot([(a[0], a[1], a[2], a[5])], int(a[3]), int(a[4]))
