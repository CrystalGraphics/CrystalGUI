"""Asks Chrome where the words of some lines are, for PageWordsTest to hold CrystalGUI to.

    python -I -X utf8 tools/conformance/chrome_words.py

Chrome's ICU isn't quite Unicode's, so the answers are its own (Intl.Segmenter, which a double press agrees with), written to
core/src/test/resources/conformance/chrome-words.txt with | between one segment and the next.
"""
import html
import json
import re
import subprocess
import sys
import tempfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import record as chrome  # noqa: E402

LINES = """see example.com/index.html now
www.example.co.uk
a:b c::d key: value
std::vector<int>
ns|name:hover
12:30:45 and 3.14 or 1,000.5
v1.2.3 version 2.x
e.g. and i.e. U.S.A.
user.name@mail.example.org
src/main/java/Foo.java:42
C:\\Users\\me\\notes.txt
foo.bar(baz_qux, 1.5);
x.y x1.y2 1.a a.1
can't won't o'clock it’s
half-time e-mail --verbose
#tag @name $5.00 50% a+b=c
snake_case camelCase SCREAMING_CASE
"quoted" (bracketed) [1] {set}
wait... what?! a．b 1．5 a：b"""

PAGE = """<!DOCTYPE html><meta charset=utf-8><pre id="out"></pre><script>
const words = new Intl.Segmenter('en', { granularity: 'word' });
document.getElementById('out').textContent = JSON.stringify(LINES.map(line => [...words.segment(line)].map(s => s.segment)));
</script>"""


def main():
    lines = LINES.split("\n")
    browser = chrome.browser()
    with tempfile.TemporaryDirectory(ignore_cleanup_errors=True) as folder:
        page, wrote = Path(folder) / "words.html", Path(folder) / "out.html"
        page.write_text(PAGE.replace("LINES", json.dumps(lines)), encoding="utf-8")
        # Its output goes to a file: helper processes that outlive the browser hold a pipe open, and the read never ends
        with wrote.open("wb") as out:
            subprocess.run([browser, "--headless=new", "--disable-gpu", "--no-first-run", f"--user-data-dir={folder}/profile",
                            "--dump-dom", page.as_uri()], stdout=out, stderr=subprocess.DEVNULL, timeout=30)
        found = re.search(r'<pre id="out">(.*?)</pre>', wrote.read_text(encoding="utf-8", errors="replace"), re.S)
        if not found or not found.group(1):
            raise SystemExit("the browser wrote nothing")
    segments = json.loads(html.unescape(found.group(1)))
    assert all("|" not in part or part == "|" for line in segments for part in line)
    out = HERE.parents[1] / "core/src/test/resources/conformance/chrome-words.txt"
    head = (f"# Chrome {chrome.browser_version(browser)}'s words: | is between one segment and the next, and \\v stands for a | of the line.\n"
            "# Made by tools/conformance/chrome_words.py.\n")
    out.write_text(head + "".join("|".join(p.replace("|", "\\v") for p in line) + "\n" for line in segments), encoding="utf-8", newline="\n")
    print(out.read_text(encoding="utf-8"))


if __name__ == "__main__":
    main()
