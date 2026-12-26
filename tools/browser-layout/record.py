"""Records how a browser lays out HTML pages, for `BrowserLayoutTest` to hold CrystalGUI to.

    python -I -X utf8 tools/browser-layout/record.py [--flexbox] <folder of .html> <out.json> [name ...]

--flexbox keeps each item's flex-shrink, for flexbox's own tests. Without it nothing shrinks, in the browser or here.

Every page is opened in headless Edge or Chrome, rewritten into CSS both have (record.js says how), and its boxes written down.
"""
import html
import json
import re
import subprocess
import sys
import tempfile
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

HERE = Path(__file__).resolve().parent
FLEXBOX = "--flexbox" in sys.argv
BROWSERS = ["C:/Program Files/Google/Chrome/Application/chrome.exe",
            "C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe"]


def record(pages):
    script = (HERE / "record.js").read_text(encoding="utf-8")
    shrinking = "true" if FLEXBOX else "false"
    frames = []
    for name, text in pages.items():
        text = re.sub(r"<script.*?</script>|<link[^>]*>|<!--.*?-->", "", text, flags=re.S | re.I)
        if not re.search(r"<!doctype", text, re.I):
            text = "<!DOCTYPE html>" + text
        frames.append(f'<iframe name="{html.escape(name)}" style="width:800px;height:600px;border:0" '
                      f'srcdoc="{html.escape(text + "<script>" + script + "</script>")}"></iframe>')
    # One page with every frame in it: --dump-dom writes at its load event, once they have all loaded
    page = "<!DOCTYPE html><meta charset=utf-8><body>" + "".join(frames) + """<pre id="out"></pre><script>
onload = () => {
  const out = {};
  for (const f of document.querySelectorAll('iframe')) {
    try { out[f.name] = f.contentWindow.record(SHRINKING); } catch (e) { out[f.name] = { skip: ['error: ' + e], kids: [] }; }
  }
  document.querySelectorAll('iframe').forEach(f => f.remove());
  document.getElementById('out').textContent = JSON.stringify(out);
};
</script>""".replace("SHRINKING", shrinking)
    browser = next(each for each in BROWSERS if Path(each).is_file())
    with tempfile.TemporaryDirectory(ignore_cleanup_errors=True) as folder:
        file = Path(folder) / "pages.html"
        file.write_text(page, encoding="utf-8")
        # Its output goes to files: helper processes that outlive the browser hold a pipe open, and the read never ends
        wrote, said = Path(folder) / "out.html", Path(folder) / "log.txt"
        with wrote.open("wb") as out, said.open("wb") as log:
            subprocess.run([browser, "--headless=new", "--disable-gpu", "--no-first-run",
                            f"--user-data-dir={folder}/profile", "--force-device-scale-factor=1", "--dump-dom", file.as_uri()],
                           stdout=out, stderr=log, timeout=20)
        found = re.search(r'<pre id="out">(.*?)</pre>', wrote.read_text(encoding="utf-8", errors="replace"), re.S)
        if not found or not found.group(1):
            raise SystemExit("the browser wrote nothing:\n" + said.read_text(encoding="utf-8", errors="replace")[-2000:])
    return json.loads(html.unescape(found.group(1)))


def attempt(pages):
    try:
        return record(pages)
    except subprocess.TimeoutExpired:
        # One of them never finishes loading: find it, and keep the others
        if len(pages) == 1:
            return {name: {"skip": ["hangs the browser"], "kids": []} for name in pages}
        names = list(pages)
        half = len(names) // 2
        return {**attempt({n: pages[n] for n in names[:half]}), **attempt({n: pages[n] for n in names[half:]})}


def main():
    folder, out, *names = [each for each in sys.argv[1:] if each != "--flexbox"]
    # Taffy's fixtures leave their base stylesheet to a link
    base = ("<style>div{display:flex;box-sizing:border-box;position:relative;border:0 solid}"
            "#test-root{align-self:flex-start;font-size:10px}</style>") if "test_fixtures" in Path(folder).as_posix() else ""
    pages = {file.stem: file.read_text(encoding="utf-8") for file in sorted(Path(folder).glob("*.html"))
             if not names or file.stem in names}
    if base:
        pages = {name: text.replace("<body", base + "<body", 1) for name, text in pages.items()}
    # Many at a time, since opening the browser is the slow part: a page that hangs the browser loses its own group, and says so
    names = list(pages)
    groups = [names[i:i + 100] for i in range(0, len(names), 100)]
    result = {}
    with ThreadPoolExecutor(4) as pool:
        for group, got in zip(groups, pool.map(lambda group: attempt({name: pages[name] for name in group}), groups)):
            result.update(got)
            if not got:
                print("nothing from:", ", ".join(group))
    lines = [f"{json.dumps(name)}: {json.dumps(page, separators=(',', ':'))}" for name, page in result.items()]
    Path(out).write_text("{\n" + ",\n".join(lines) + "\n}\n", encoding="utf-8", newline="\n")
    skipped = {name: page["skip"] for name, page in result.items() if page["skip"]}
    print(f"{len(result)} pages, {len(skipped)} with something CrystalGUI can't be asked for:")
    for name, why in skipped.items():
        print(f"  {name}: {', '.join(why)}")


if __name__ == "__main__":
    main()
