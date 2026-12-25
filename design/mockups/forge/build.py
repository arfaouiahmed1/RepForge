"""Inline font, styles and code into one page: build.py <page.src.html> <font.woff2> <out.html>"""
import base64
import sys
from pathlib import Path

here = Path(__file__).parent
page, font, out = sys.argv[1:4]


def text(name: str) -> str:
    return (here / name).read_text(encoding="utf-8")


data = "data:font/woff2;base64," + base64.b64encode(Path(font).read_bytes()).decode()
code = "\n".join(text(n) for n in ("figure.js", "gear.js", "sound.js", "app.js"))
html = text(page).replace("STYLE", text("app.css")).replace("SCRIPT", code, 1).replace("FONT", data, 1)
Path(out).write_text(html, encoding="utf-8")
