"""Plays the public tests in Chrome, and writes down every case with Chrome's own answer, for CrystalGUI to be held to.

    python -I -X utf8 tools/conformance/record.py reading                     # every page of a suite
    python -I -X utf8 tools/conformance/record.py movement --only css-color   # those with this in their path, printed and not kept

The pages, and the test library in them, are the real ones. They're served from this computer to one headless Chrome, with
listen.js added to the tests' helper files, so each call to a helper is written down as it's played. The result goes to
core/src/test/resources/conformance/<suite>.json, where a JUnit test plays the same cases here.
"""
import argparse
import json
import mimetypes
import re
import subprocess
import sys
import tempfile
import threading
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import unquote, urlsplit

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import wpt  # noqa: E402

OUT = HERE.parent.parent / "core/src/test/resources/conformance"
# What an address in an answer is written as: the port is another one each time
ORIGIN = "http://127.0.0.1:63351"
# A suite is every page that loads one of these helpers
SUITES = {
    "reading": r"(parsing|computed|shorthand|inheritance)-testcommon\.js",
    "movement": r"interpolation-testcommon\.js",
}
BROWSERS = ["C:/Program Files/Google/Chrome/Application/chrome.exe", "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome",
            "/usr/bin/google-chrome", "/usr/bin/google-chrome-stable", "/usr/bin/chromium"]


def pages(root, suite, only):
    found = subprocess.run(["git", "-C", str(root), "grep", "-lE", SUITES[suite], "--", "css/*.html", "css/*.htm", "css/*.xht"],
                           capture_output=True, text=True, check=True).stdout.split("\n")
    # .sub pages are filled in by the project's own server, which this isn't
    return sorted(each for each in found if each and only in each and not re.search(r"\.sub\.|/crashtests/", each))


class Server(ThreadingHTTPServer):
    daemon_threads = True

    def handle_error(self, request, client_address):
        # Chrome drops its connections as it closes
        if not isinstance(sys.exc_info()[1], ConnectionError):
            super().handle_error(request, client_address)


def serve(root, wanted, together, seconds):
    heard, done = {}, threading.Event()

    class Handler(BaseHTTPRequestHandler):
        protocol_version = "HTTP/1.1"

        def log_message(self, *_):
            pass

        def answer(self, body, kind="text/html; charset=utf-8", status=200):
            self.send_response(status)
            self.send_header("Content-Type", kind)
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)

        def do_GET(self):
            path = unquote(urlsplit(self.path).path).lstrip("/")
            if path == "conformance/run":
                return self.answer(b"<!DOCTYPE html><meta charset=utf-8><body><script src=/conformance/run.js></script>")
            if path == "conformance/run.js":
                return self.answer((HERE / "run.js").read_bytes(), "text/javascript")
            if path == "conformance/pages":
                return self.answer(json.dumps({"pages": wanted, "seconds": seconds, "together": together}).encode(), "application/json")
            if path == "resources/testharnessreport.js":
                return self.answer((HERE / "report.js").read_bytes(), "text/javascript")
            file = (root / path).resolve()
            if not file.is_relative_to(root) or not file.is_file():
                return self.answer(b"not here", status=404)
            body = file.read_bytes()
            if file.name.endswith("-testcommon.js"):
                body += b"\n" + (HERE / "listen.js").read_bytes()
            kind = {".xht": "application/xhtml+xml", ".js": "text/javascript"}.get(file.suffix) or mimetypes.guess_type(file.name)[0]
            self.answer(body, kind or "application/octet-stream")

        def do_POST(self):
            body = self.rfile.read(int(self.headers.get("Content-Length", 0)))
            if self.path == "/conformance/heard":
                each = json.loads(body)
                heard[each["path"]] = each["page"]
                if len(heard) % 200 == 0:
                    print(f"  {len(heard)} of {len(wanted)}", flush=True)
            else:
                done.set()
            self.answer(b"")

    # Only this computer can reach it
    server = Server(("127.0.0.1", 0), Handler)
    threading.Thread(target=server.serve_forever, daemon=True).start()
    return server, heard, done


def browser():
    found = next((each for each in BROWSERS if Path(each).is_file()), None)
    if found is None:
        raise SystemExit("Google Chrome isn't installed here, and only Chrome can say what Chrome does.")
    return found


def browser_version(browser):
    if sys.platform == "win32":
        # chrome.exe --version opens a window here: the folder beside it is named for its version
        names = [each.name for each in Path(browser).parent.iterdir() if re.fullmatch(r"\d+(\.\d+){3}", each.name)]
        return max(names, key=lambda name: [int(part) for part in name.split(".")])
    return subprocess.run([browser, "--version"], capture_output=True, text=True).stdout.strip().split(" ")[-1]


def record(root, wanted, together=12, seconds=20):
    chrome = browser()
    server, heard, done = serve(root.resolve(), wanted, together, seconds)
    with tempfile.TemporaryDirectory(ignore_cleanup_errors=True) as folder:
        with open(Path(folder) / "log.txt", "wb") as log:
            running = subprocess.Popen([chrome, "--headless=new", "--disable-gpu", "--no-first-run", f"--user-data-dir={folder}/profile",
                                        "--force-device-scale-factor=1", "--window-size=1200,900", "--disable-background-timer-throttling",
                                        "--disable-renderer-backgrounding", "--remote-debugging-port=0",
                                        f"http://127.0.0.1:{server.server_port}/conformance/run"], stdout=log, stderr=log)
            try:
                quiet, last = time.monotonic(), 0
                while not done.wait(1):
                    if len(heard) != last:
                        quiet, last = time.monotonic(), len(heard)
                    if running.poll() is not None or time.monotonic() - quiet > seconds + 30:
                        print(f"Chrome stopped answering after {len(heard)} of {len(wanted)} pages.")
                        break
            finally:
                running.terminate()
                running.wait(20)
                server.shutdown()
    heard = json.loads(json.dumps(heard).replace(f"http://127.0.0.1:{server.server_port}", ORIGIN))
    return heard, browser_version(chrome)


def main():
    options = argparse.ArgumentParser()
    options.add_argument("suite", choices=SUITES)
    options.add_argument("--only", default="", help="only pages with this in their path; printed, not kept")
    options.add_argument("--out", type=Path, default=OUT, help="the folder to write to")
    options = options.parse_args()
    started = time.monotonic()
    root = wpt.here()
    wanted = pages(root, options.suite, options.only)
    print(f"{len(wanted)} pages to play", flush=True)
    heard, version = record(root, wanted)
    late = [path for path in wanted if heard.get(path, {"late": True}).get("late")]
    silent = [path for path in wanted if path not in late and not heard[path]["cases"]]
    kept = {path: {key: heard[path][key] for key in ("css", "body", "cases") if key in heard[path]}
            for path in wanted if path not in late and heard[path]["cases"]}
    # A style element after the helpers' scripts looks added by script: it's the page's own
    for page in kept.values():
        for case in page["cases"]:
            if case.get("sheet", "").strip() in page.get("css", ""):
                case.pop("sheet", None)
    text = json.dumps({"wpt": wpt.COMMIT, "chrome": version, "late": late, "silent": silent}, ensure_ascii=False)
    text = '{\n"about": ' + text + ',\n"pages": {\n' + ",\n".join(
        json.dumps(path) + ": " + json.dumps(page, ensure_ascii=False, separators=(",", ":")) for path, page in kept.items()) + "\n}\n}\n"
    if options.only:
        print(text)
    else:
        options.out.mkdir(parents=True, exist_ok=True)
        (options.out / f"{options.suite}.json").write_text(text, encoding="utf-8", newline="\n")
    print(f"{sum(len(page['cases']) for page in kept.values())} cases on {len(kept)} pages, {len(silent)} pages with none, "
          f"{len(late)} that never finished, in {time.monotonic() - started:.0f} s")


if __name__ == "__main__":
    main()
