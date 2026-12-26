"""Takes Chrome's picture of each CSS picture test and of its reference, and writes each page as the scene reads it.

    python -I -X utf8 tools/conformance/pictures/take.py --out <folder>             # every usable test
    python -I -X utf8 tools/conformance/pictures/take.py --out <folder> --sample 40  # that many of each css/ area
    python -I -X utf8 tools/conformance/pictures/take.py --out <folder> --only css-masking

The folder gets manifest.txt (what run.py draws), tests.txt (index and path), chrome/t<i>.png and r<i>.png, tree/t<i>.txt,
and assets/ (what run.py takes as --assets).
"""
import argparse
import collections
import functools
import http.server
import os
import random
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


def tests(root, sample, only):
    """((index, path) of every test that counts, how many each reason left out). An index is the test's place among all
    of them, so --only keeps it."""
    found, left = collections.defaultdict(list), collections.Counter()
    for folder, _, files in os.walk(root / "css"):
        for name in files:
            path = os.path.relpath(os.path.join(folder, name), root).replace("\\", "/")
            if os.path.splitext(name)[1].lower() not in (".html", ".htm", ".xht", ".xhtml") or NOT_A_TEST.search(path):
                continue
            text = (root / path).read_text(encoding="utf-8", errors="ignore")
            if not re.search(r"rel\s*=\s*[\"']?match", text):
                continue
            reason = next((why for why, applies in LEFT_OUT if applies(path, text)), None)
            if reason:
                left[reason] += 1
            else:
                found[path.split("/")[1]].append(path)
    rows = []
    for area in sorted(found):
        paths = sorted(found[area])
        if sample:
            random.Random(area).shuffle(paths)
            paths = sorted(paths[:sample])
        rows += paths
    return [(i, path) for i, path in enumerate(rows) if only in path], left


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


def main():
    options = argparse.ArgumentParser()
    options.add_argument("--out", type=Path, required=True)
    options.add_argument("--sample", type=int, default=0, help="that many tests of each css/ area, the same every time")
    options.add_argument("--only", default="", help="only tests with this in their path")
    options.add_argument("--tabs", type=int, default=8)
    options = options.parse_args()
    started = time.monotonic()
    root = wpt.here().resolve()
    wanted, left = tests(root, options.sample, options.only)
    out = options.out.resolve()
    for each in ("chrome", "tree"):
        (out / each).mkdir(parents=True, exist_ok=True)
    mount(root, out)
    print(f"{len(wanted)} tests, listed in {time.monotonic() - started:.0f} s; left out: {dict(left)}", flush=True)

    server = Server(("127.0.0.1", 0), functools.partial(Files, directory=str(root)))
    threading.Thread(target=server.serve_forever, daemon=True).start()
    base = f"http://127.0.0.1:{server.server_port}/"

    def take(tab, test):
        index, path = test
        other = reference(root, path)
        if other:
            tab.open(base + urllib.parse.quote(other, safe="/?=&"))
            (out / "chrome" / f"r{index}.png").write_bytes(tab.picture())
        tab.open(base + urllib.parse.quote(path))
        (out / "chrome" / f"t{index}.png").write_bytes(tab.picture())
        text = convert(root, path, tab.value(DUMP))
        (out / "tree" / f"t{index}.txt").write_text(text, encoding="utf-8", newline="\n")

    chrome = browser()
    try:
        with Chrome(chrome, tabs=options.tabs) as running:
            lost = running.each(wanted, take)
    finally:
        server.shutdown()
    missing = {test for test, _ in lost}
    (out / "leftout.tsv").write_text("".join(f"{count}\t{why}\n" for why, count in left.most_common()), encoding="utf-8", newline="\n")
    (out / "tests.txt").write_text("".join(f"{i}\t{path}\n" for i, path in wanted), encoding="utf-8", newline="\n")
    (out / "manifest.txt").write_text("".join(f"{i}\tcss\t{(out / 'tree' / f't{i}.txt').as_posix()}\n" for i, path in wanted
                                              if (i, path) not in missing), encoding="utf-8", newline="\n")
    (out / "version.txt").write_text(f"wpt {wpt.COMMIT}\nchrome {browser_version(chrome)}\n", encoding="utf-8", newline="\n")
    for (index, path), why in lost:
        print(f"  no picture: {index} {path}: {why}")
    print(f"{len(wanted) - len(lost)} recorded, {len(lost)} not, in {time.monotonic() - started:.0f} s")


if __name__ == "__main__":
    main()
