"""Asks Chrome where it puts every element of the layout tests' pages, for LayoutConformanceTest to hold CrystalGUI to.

    python -I -X utf8 tools/conformance/layout.py grid        # or any other name in SUITES

subgrid, css_flexbox and css_tables are the web platform tests' pages, and the rest are Taffy's, the layout library. Each set is downloaded once, opened in
headless Chrome, rewritten into CSS both have (layout.js says how), and its boxes written down in
core/src/test/resources/conformance/<suite>.json. --out <folder> writes it somewhere else.
"""
import argparse
import html
import json
import re
import subprocess
import sys
import tempfile
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import record as chrome  # noqa: E402
import wpt  # noqa: E402

TAFFY = "35996e71c7bf3aaccdd94eb1d446398f7a07ad57"
# Taffy's pages leave their base stylesheet to a link
BASE = ("<style>div{display:flex;box-sizing:border-box;position:relative;border:0 solid}"
        "#test-root{align-self:flex-start;font-size:10px}</style>")
WEB = {"subgrid": "css/css-grid/subgrid", "css_flexbox": "css/css-flexbox", "css_tables": "css/css-tables"}
SUITES = {"grid": "test_fixtures/grid", "flexbox": "test_fixtures/flex", **WEB,
          **{name: "test_fixtures/" + name for name in ("block", "blockflex", "blockgrid", "gridflex", "grid_lanes", "float")}}
# What a suite needs that Chrome keeps behind a switch: the switch, and what Chrome answers yes to once it is on
SWITCHED = {"grid_lanes": ("--enable-blink-features=CSSGridLanesLayout", "CSS.supports('display', 'grid-lanes')")}
# Folders of a web platform set that hold no test of their own, and those whose tests only a script can judge
NOT_TESTS, SCRIPTED = {"reference", "support", "resources"}, {"parsing", "getcomputedstyle"}


def taffy():
    """The folder of Taffy at the one version every score is for, downloaded first where it isn't there yet."""
    home = Path.home() / ".cache" / "crystalgui" / "taffy"

    def git(*arguments):
        return subprocess.run(["git", "-C", str(home), *arguments], check=True, capture_output=True, text=True).stdout.strip()

    if not (home / ".git").is_dir():
        print("Downloading Taffy's tests, once.", file=sys.stderr)
        home.mkdir(parents=True, exist_ok=True)
        git("init", "-q")
        git("remote", "add", "origin", "https://github.com/DioxusLabs/taffy.git")
    if subprocess.run(["git", "-C", str(home), "cat-file", "-e", TAFFY + ":test_fixtures"], capture_output=True).returncode:
        git("fetch", "-q", "--depth", "1", "origin", TAFFY)
    git("checkout", "-q", "--detach", TAFFY)
    return home


def web_tests(root, folder):
    """Every test under a web platform folder, by its path there, with the stylesheets it links written into it."""
    found = {}
    for file in sorted(folder.rglob("*")):
        inside = file.relative_to(folder)
        if file.suffix not in (".html", ".htm", ".xht", ".xhtml") or NOT_TESTS & set(inside.parts[:-1]):
            continue
        if re.search(r"-(ref|notref)(-\d+)?$", file.stem):
            continue
        text = file.read_text(encoding="utf-8", errors="replace")

        def inline(link):
            href = re.search(r"href\s*=\s*[\"']?([^\"'\s>]+)", link.group(0))
            if not href or not re.search(r"rel\s*=\s*[\"']?stylesheet", link.group(0), re.I):
                return ""
            sheet = root / href.group(1).lstrip("/") if href.group(1).startswith("/") else file.parent / href.group(1)
            return "<style>" + sheet.read_text(encoding="utf-8", errors="replace") + "</style>" if sheet.is_file() else ""

        if file.suffix in (".xht", ".xhtml"):
            # Read as HTML, where <div/> only opens one
            text = text.replace("<![CDATA[", "").replace("]]>", "")
            text = re.sub(r"<(?!(?:meta|link|br|img|input|hr)\b)([a-zA-Z][\w-]*)((?:[^<>\"']|\"[^\"]*\"|'[^']*')*?)/>", r"<\1\2></\1>", text)
        text = re.sub(r"<link[^>]*>", inline, text, flags=re.I)
        # Where the page's images are, after the doctype: before it, a page is read in quirks mode
        doctype = re.search(r"<!doctype[^>]*>", text, re.I)
        at = doctype.end() if doctype else 0
        found[inside.as_posix()] = (text[:at] if doctype else "<!DOCTYPE html>") + f'<base href="{file.parent.as_uri()}/">' + text[at:]
    return found


def record(pages, shrinking, switch, supported):
    script = (HERE / "layout.js").read_text(encoding="utf-8")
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
  // Without the feature every page lays out as something else, and a replay agrees with it
  if (!(SUPPORTED)) { document.getElementById('out').textContent = 'null'; return; }
  for (const f of document.querySelectorAll('iframe')) {
    try { out[f.name] = f.contentWindow.record(SHRINKING); } catch (e) { out[f.name] = { skip: ['error: ' + e], kids: [] }; }
  }
  document.querySelectorAll('iframe').forEach(f => f.remove());
  document.getElementById('out').textContent = JSON.stringify(out);
};
</script>""".replace("SHRINKING", "true" if shrinking else "false").replace("SUPPORTED", supported)
    browser = chrome.browser()
    with tempfile.TemporaryDirectory(ignore_cleanup_errors=True) as folder:
        file = Path(folder) / "pages.html"
        file.write_text(page, encoding="utf-8")
        # Its output goes to files: helper processes that outlive the browser hold a pipe open, and the read never ends
        wrote, said = Path(folder) / "out.html", Path(folder) / "log.txt"
        with wrote.open("wb") as out, said.open("wb") as log:
            subprocess.run([browser, "--headless=new", "--disable-gpu", "--no-first-run",
                            f"--user-data-dir={folder}/profile", "--force-device-scale-factor=1", *switch, "--dump-dom", file.as_uri()],
                           stdout=out, stderr=log, timeout=45)
        found = re.search(r'<pre id="out">(.*?)</pre>', wrote.read_text(encoding="utf-8", errors="replace"), re.S)
        if not found or not found.group(1):
            raise SystemExit("the browser wrote nothing:\n" + said.read_text(encoding="utf-8", errors="replace")[-2000:])
    result = json.loads(html.unescape(found.group(1)))
    if result is None:
        raise SystemExit(f"Chrome doesn't answer yes to {supported} with {list(switch)}, so nothing was recorded")
    return result


def attempt(pages, shrinking, switch, supported):
    try:
        return record(pages, shrinking, switch, supported)
    except subprocess.TimeoutExpired:
        # One of them never finishes loading: find it, and keep the others
        if len(pages) == 1:
            return {name: {"skip": ["hangs the browser"], "kids": []} for name in pages}
        names = list(pages)
        half = len(names) // 2
        return {**attempt({n: pages[n] for n in names[:half]}, shrinking, switch, supported),
                **attempt({n: pages[n] for n in names[half:]}, shrinking, switch, supported)}


def main():
    options = argparse.ArgumentParser()
    options.add_argument("suite", choices=SUITES)
    options.add_argument("--out", type=Path, default=chrome.OUT)
    options = options.parse_args()
    root = wpt.here() if options.suite in WEB else taffy()
    folder = root / SUITES[options.suite]
    if options.suite.startswith("css_"):
        pages = web_tests(root, folder)
    else:
        pages = {file.stem: file.read_text(encoding="utf-8") for file in sorted(folder.glob("*.html"))
                 if not file.stem.endswith("-ref")}
    if options.suite not in WEB:
        pages = {name: text.replace("<body", BASE + "<body", 1) for name, text in pages.items()}
    scripted = {name for name in pages if SCRIPTED & set(name.split("/")[:-1])}
    # Many at a time, since opening the browser is the slow part: a page that hangs the browser loses its own group, and says so
    # One that hung it last time goes alone, or finding it again takes minutes
    ours = chrome.OUT / f"{options.suite}.json"
    before = json.loads(ours.read_text(encoding="utf-8")) if ours.is_file() else {}
    alone = [name for name in pages if "hangs the browser" in before.get(name, {"skip": []})["skip"]]
    names = [name for name in pages if name not in alone]
    groups = [[name] for name in alone] + [names[i:i + 100] for i in range(0, len(names), 100)]
    result = {}
    switch, supported = SWITCHED.get(options.suite, (None, "true"))
    switches = (switch,) if switch else ()
    # Items keep their flex-shrink, except in the grid pages, where nothing shrinks, in Chrome or here
    with ThreadPoolExecutor(4) as pool:
        shrinking = options.suite not in ("grid", "subgrid")
        for got in pool.map(lambda group: attempt({name: pages[name] for name in group}, shrinking, switches, supported), groups):
            result.update(got)
    for name, text in pages.items():
        if re.search(r"<frameset", text, re.I):
            result[name] = {"skip": ["iframe"], "kids": []}
        # Nothing to compare until its script has made something
        elif name in scripted or (name in result and not result[name]["kids"] and not result[name]["skip"] and "<script" in text):
            result[name] = {"skip": ["script"], "kids": []}
    if switch:
        browser = chrome.browser()
        for each in result.values():
            each["chrome"] = f"{chrome.browser_version(browser)} {switch}"
    lines = [f"{json.dumps(name)}: {json.dumps(result[name], separators=(',', ':'))}" for name in pages]
    options.out.mkdir(parents=True, exist_ok=True)
    (options.out / f"{options.suite}.json").write_text("{\n" + ",\n".join(lines) + "\n}\n", encoding="utf-8", newline="\n")
    print(f"{len(result)} pages")


if __name__ == "__main__":
    main()
