"""Takes Chrome's pictures of a suite's tests, and writes each CSS page as the scene reads it.

    python -I -X utf8 tools/conformance/pictures/take.py --list <list> --out <folder>            # record what a list names
    python -I -X utf8 tools/conformance/pictures/take.py --list <list> --out <folder> --only css-masking
    python -I -X utf8 tools/conformance/pictures/take.py --write --suite css --list <list>       # write a list again

A list is `# <count>\t<why left out>` lines, then a test a line: its path, and for an SVG one `svg|html` and the page's
margin. The suites are css, svg (still pictures) and smil (held at 2 seconds).

The folder gets manifest.txt (what the scene draws), tests.txt (index and path), chrome/t<i>.png and, for css,
r<i>.png of the reference, tree/t<i>.txt and assets/.
"""
import argparse
import collections
import functools
import http.server
import os
import re
import sys
import threading
import time
import urllib.parse
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
sys.path.insert(0, str(HERE.parent))
import wpt  # noqa: E402
from chrome import Chrome  # noqa: E402
from convert import DUMP, convert  # noqa: E402
from record import browser, browser_version  # noqa: E402

# Not tests of their own
NOT_A_TEST = re.compile(r"[-_.]ref\d*\.|/reference/|/references/|-notref|/support/|crashtests|/resources/|helper")
# Why a test is left out, the first that applies; every other one counts, whatever it needs from the engine
LEFT_OUT = (
    ("for printing", lambda path, text: re.search(r"/print/|-print\.", path)),
    ("needs a web page's own address", lambda path, text: ".sub." in path),
    ("needs JavaScript", lambda path, text: re.search(r"<script|reftest-wait|testharness", text, re.I)),
    ("forms, frames or video", lambda path, text: re.search(r"<(iframe|frameset|video|audio|object|embed|input|button|select|textarea)\b", text, re.I)),
)
MATCH = re.compile(r"<link[^>]*rel\s*=\s*[\"']?match[\"']?[^>]*>")


def walk(root, folder, extensions):
    for at, _, files in os.walk(root / folder):
        for name in files:
            if os.path.splitext(name)[1].lower() in extensions:
                yield os.path.relpath(os.path.join(at, name), root).replace("\\", "/")


def read(root, path):
    return (root / path).read_text(encoding="utf-8", errors="ignore")


def css_tests(root):
    """(a row of every picture test that counts, how many each reason left out)."""
    rows, left = [], collections.Counter()
    for path in walk(root, "css", (".html", ".htm", ".xht", ".xhtml")):
        if NOT_A_TEST.search(path):
            continue
        text = read(root, path)
        if not re.search(r"rel\s*=\s*[\"']?(mis)?match", text):
            continue
        reason = next((why for why, applies in LEFT_OUT if applies(path, text)), None)
        if reason:
            left[reason] += 1
        else:
            rows.append(path)
    return sorted(rows, key=lambda path: (path.split("/")[1], path)), left


def svg_tests(root):
    """The still pictures of svg/: files that are SVG, or a page holding nothing but SVG."""
    rows, left = [], collections.Counter()
    for path in walk(root, "svg", (".html", ".htm", ".xhtml", ".svg", ".xht")):
        if NOT_A_TEST.search(path) or ".sub." in path:
            continue
        text = read(root, path)
        if re.search(r"testharness\.js|<script|reftest-wait", text, re.I):
            left["needs JavaScript"] += 1
        elif re.search(r"<(animate|set|animateTransform|animateMotion)\b", text, re.I):
            left["animated, scored with the animations"] += 1
        elif re.search(r"<(foreignObject|iframe|object|img|embed|audio|video)\b", text, re.I):
            left["holds more than SVG"] += 1
        elif path.lower().endswith(".svg"):
            rows.append(f"{path}\tsvg\t0")
        else:
            body = re.sub(r"<!--.*?-->", "", text, flags=re.S)
            found = re.search(r"<body[^>]*>(.*)</body>", body, flags=re.S | re.I)
            body = found.group(1) if found else body
            rest = re.sub(r"<svg\b.*?</svg\s*>|<style\b.*?</style>", "", body, flags=re.S | re.I)
            if re.search(r"<svg\b", body, re.I) and not re.sub(r"<[^>]+>", "", rest).strip():
                margin = 0 if re.search(r"body\s*\{[^}]*margin\s*:\s*0", text) else 8
                rows.append(f"{path}\thtml\t{margin}")
            else:
                left["holds more than SVG"] += 1
    return sorted(rows), left


def smil_tests(root):
    """The SVG files that animate with SMIL and need no script."""
    rows, left = [], collections.Counter()
    for path in walk(root, "svg", (".svg",)):
        if NOT_A_TEST.search(path):
            continue
        text = read(root, path)
        if not re.search(r"<(animate|set|animateTransform|animateMotion)\b", text):
            continue
        if re.search(r"<script|testharness", text):
            left["needs JavaScript"] += 1
        elif re.search(r"<(foreignObject|iframe|image)\b", text):
            left["holds more than SVG"] += 1
        else:
            rows.append(f"{path}\tsvg\t0")
    return sorted(rows), left


SUITES = {"css": css_tests, "svg": svg_tests, "smil": smil_tests}


def reference(root, path):
    """The page a test says it looks like; None where it names none that is here."""
    link = MATCH.search((root / path).read_text(encoding="utf-8", errors="ignore"))
    href = link and re.search(r"href\s*=\s*[\"']?([^\"' >]+)", link.group(0))
    if not href:
        return None
    url = href.group(1).split("#")[0]
    target = url.lstrip("/") if url.startswith("/") else os.path.normpath(os.path.join(os.path.dirname(path), url)).replace("\\", "/")
    return target if (root / target.split("?")[0]).is_file() else None


def mount(root, out):
    """The tests as the asset namespace `wpt`, in <out>/assets: what a sheet's url() of a file names."""
    link = out / "assets" / "assets" / "wpt"
    if link.exists():
        return
    link.parent.mkdir(parents=True, exist_ok=True)
    if sys.platform == "win32":
        import _winapi
        # A junction needs no rights, as a symbolic link would
        _winapi.CreateJunction(str(root), str(link))
    else:
        link.symlink_to(root, target_is_directory=True)


class Files(http.server.SimpleHTTPRequestHandler):
    protocol_version = "HTTP/1.1"
    extensions_map = {**http.server.SimpleHTTPRequestHandler.extensions_map, ".xht": "application/xhtml+xml",
                      ".xhtml": "application/xhtml+xml"}

    def log_message(self, *_):
        pass


class Server(http.server.ThreadingHTTPServer):
    daemon_threads = True

    def handle_error(self, request, client_address):
        # Chrome drops its connections as it goes
        if not isinstance(sys.exc_info()[1], ConnectionError):
            super().handle_error(request, client_address)


# Raised when a change here or in chrome.py makes older pictures wrong; PictureConformanceTest asks for the same one
RECORDER = 2


def main():
    options = argparse.ArgumentParser()
    options.add_argument("--list", type=Path, required=True)
    options.add_argument("--out", type=Path)
    options.add_argument("--suite", choices=SUITES, help="with --write")
    options.add_argument("--write", action="store_true", help="write the list again from the tests")
    options.add_argument("--only", default="", help="only tests with this in their path")
    options.add_argument("--tabs", type=int, default=8)
    options = options.parse_args()
    started = time.monotonic()
    root = wpt.here().resolve()
    if options.write:
        rows, left = SUITES[options.suite](root)
        text = "".join(f"# {count}\t{why}\n" for why, count in left.most_common()) + "".join(row + "\n" for row in rows)
        options.list.write_text(text, encoding="utf-8", newline="\n")
        print(f"{len(rows)} tests; left out: {dict(left)}")
        return
    rows = [line.split("\t") for line in options.list.read_text(encoding="utf-8").splitlines() if line and line[0] != "#"]
    # A test's index is its place in the list, so --only keeps it
    wanted = [(i, row) for i, row in enumerate(rows) if options.only in row[0]]
    css = all(len(row) == 1 for row in rows)
    time_held = 2 if "smil" in options.list.name else None
    out = options.out.resolve()
    for each in ("chrome", "tree"):
        (out / each).mkdir(parents=True, exist_ok=True)
    mount(root, out)
    print(f"{len(wanted)} tests", flush=True)

    server = Server(("127.0.0.1", 0), functools.partial(Files, directory=str(root)))
    threading.Thread(target=server.serve_forever, daemon=True).start()
    base = f"http://127.0.0.1:{server.server_port}/"

    def take(tab, test):
        index, row = test
        path = row[0]
        other = reference(root, path) if css else None
        if other:
            tab.open(base + urllib.parse.quote(other, safe="/?=&"))
            (out / "chrome" / f"r{index}.png").write_bytes(tab.picture())
        tab.open(base + urllib.parse.quote(path))
        if time_held is not None:
            tab.value(f"(() => {{ const s = document.documentElement; s.pauseAnimations(); s.setCurrentTime({time_held});"
                      " return new Promise(r => requestAnimationFrame(() => requestAnimationFrame(r))) })()")
        (out / "chrome" / f"t{index}.png").write_bytes(tab.picture())
        if css:
            (out / "tree" / f"t{index}.txt").write_text(convert(root, path, tab.value(DUMP)), encoding="utf-8", newline="\n")

    chrome = browser()
    try:
        with Chrome(chrome, tabs=options.tabs) as running:
            lost = running.each(wanted, take)
    finally:
        server.shutdown()
    (out / "tests.txt").write_text("".join(f"{i}\t{row[0]}\n" for i, row in wanted), encoding="utf-8", newline="\n")
    # Every test is in the manifest: one Chrome never drew is judged "no-chrome"
    lines = (f"{i}\tcss\t{(out / 'tree' / f't{i}.txt').as_posix()}" if css else f"{i}\tsvg\t" + "\t".join(row)
             for i, row in wanted)
    (out / "manifest.txt").write_text("".join(line + "\n" for line in lines), encoding="utf-8", newline="\n")
    (out / "version.txt").write_text(f"wpt {wpt.COMMIT}\nchrome {browser_version(chrome)}\nrecorder {RECORDER}\n",
                                     encoding="utf-8", newline="\n")
    for (index, row), why in lost:
        print(f"  no picture: {index} {row[0]}: {why}")
    print(f"{len(wanted) - len(lost)} recorded, {len(lost)} not, in {time.monotonic() - started:.0f} s")


if __name__ == "__main__":
    main()
