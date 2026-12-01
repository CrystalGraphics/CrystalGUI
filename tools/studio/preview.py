"""A page as a reader sees it: at about GitHub's width, with its pictures and everything collapsed opened.

`studio.py preview css/introduction` saves it as `build/studio/preview/<page>/sheet-1.png` and so on. Each sheet shows two
pieces of the page side by side, so a whole page takes few of them. A browser that's already installed draws a local
file, with no network. It's close to GitHub, but it isn't GitHub: check widths and wrapping there too.
"""
import os
import re
import shutil
import subprocess
from pathlib import Path

from PIL import Image

WIDTH, TALL, ACROSS = 930, 3300, 2
STYLE = """
body{font:16px/1.5 -apple-system,'Segoe UI',sans-serif;color:#1f2328;margin:0;padding:32px;background:#fff}
main{width:830px;margin:auto} img{max-width:100%;box-sizing:content-box}
pre{background:#f6f8fa;padding:16px;border-radius:6px;font:13.6px/1.45 Consolas,monospace;overflow:auto}
code{background:#eff1f3;padding:.2em .4em;border-radius:6px;font:85% Consolas,monospace}
pre code{background:none;padding:0;font:inherit}
table{border-spacing:0;border-collapse:collapse;display:block;width:max-content;max-width:100%;overflow:auto;margin-bottom:16px}
th,td{border:1px solid #d1d9e0;padding:6px 13px}
h2{border-bottom:1px solid #d1d9e0;padding-bottom:.3em;margin-top:24px}
blockquote{color:#59636e;border-left:.25em solid #d1d9e0;padding:0 1em;margin:0 0 16px}
"""


def browser():
    for name in ("msedge", "chrome", "chromium", "google-chrome"):
        if shutil.which(name):
            return shutil.which(name)
    for base in (os.environ.get(name) for name in ("ProgramFiles(x86)", "ProgramFiles", "LocalAppData")):
        for tail in ("Microsoft/Edge/Application/msedge.exe", "Google/Chrome/Application/chrome.exe"):
            if base and (Path(base) / tail).is_file():
                return str(Path(base) / tail)
    return None


def preview(page, out):
    """The sheets made from `page`, a Markdown file. Raises ValueError if this computer is missing something."""
    try:
        from markdown_it import MarkdownIt
    except ImportError:
        raise ValueError("preview needs markdown-it-py: python -m pip install markdown-it-py") from None
    found = browser()
    if not found:
        raise ValueError("preview needs Edge, Chrome or Chromium")
    shutil.rmtree(out, ignore_errors=True)
    out.mkdir(parents=True)
    text = re.sub(r"^---\n.*?\n---\n", "", page.read_text(encoding="utf-8").replace("\r\n", "\n"), count=1, flags=re.S)
    body = MarkdownIt("commonmark", {"html": True}).enable("table").render(text).replace("<details>", "<details open>")
    html = out / "page.html"
    html.write_text(f'<!doctype html><meta charset="utf-8"><base href="{page.parent.resolve().as_uri()}/">'
                    f"<style>{STYLE}</style><main>{body}</main>", encoding="utf-8")
    height = 16000
    while True:
        shot = out / "page.png"
        shot.unlink(missing_ok=True)
        subprocess.run([found, "--headless=new", "--disable-gpu", "--no-first-run", "--allow-file-access-from-files",
                        "--host-resolver-rules=MAP * ~NOTFOUND", f"--user-data-dir={out / 'profile'}", "--hide-scrollbars",
                        "--force-device-scale-factor=1", f"--window-size={WIDTH},{height}", f"--screenshot={shot}",
                        html.resolve().as_uri()], capture_output=True, timeout=180)
        if not shot.is_file():
            raise ValueError("the browser didn't draw the page")
        picture = Image.open(shot).convert("RGB")
        # Where the page ends: its last row that isn't blank
        rows = list(picture.resize((1, picture.height)).get_flattened_data())
        end = max((i for i, pixel in enumerate(rows) if pixel != (255, 255, 255)), default=0) + 40
        if end < picture.height:
            break
        if height >= 64000:
            raise ValueError(f"the page is taller than {height} pixels")
        height *= 2
    pieces = [picture.crop((0, top, WIDTH, min(top + TALL, end))) for top in range(0, end, TALL)]
    sheets = []
    for n in range(0, len(pieces), ACROSS):
        sheet = Image.new("RGB", (ACROSS * (WIDTH + 10), TALL), "#888888")
        for i, piece in enumerate(pieces[n:n + ACROSS]):
            sheet.paste(piece, (i * (WIDTH + 10), 0))
        sheets.append(out / f"sheet-{n // ACROSS + 1}.png")
        sheet.save(sheets[-1])
    shutil.rmtree(out / "profile", ignore_errors=True)
    return sheets
