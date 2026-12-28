"""What Chrome copies from each piece of HTML in web-platform-tests' innerText tests, for CrystalGUI to be held to.

    python -I -X utf8 tools/conformance/copying.py

The tests' own answers are innerText's, which is not always what is copied, so Chrome is asked for the copy of each instead.
TextSelectionConformanceTest copies the same here.
"""
import json
import subprocess
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path[:0] = [str(HERE), str(HERE / "pictures")]
import wpt  # noqa: E402
from chrome import Chrome  # noqa: E402
from record import browser, browser_version  # noqa: E402

# Outside the folders wpt.py checks out, so read from the same version on its own
TESTS = "html/dom/elements/the-innertext-and-outertext-properties/getter-tests.js"
OUT = HERE.parent.parent / "core/src/test/resources/conformance/copy.json"


def main():
    source = subprocess.run(["git", "-C", str(wpt.here()), "show", f"{wpt.COMMIT}:{TESTS}"], check=True,
                            capture_output=True).stdout.decode("utf-8")
    cases = []

    def visit(tab, name):
        tab.open("about:blank")
        tab.value("document.open(); document.write('<!DOCTYPE html><body></body>'); document.close(); 1")
        listed = tab.value("(() => { const cases = []; const testText = (html, expected, name) => cases.push([name, html]);"
                           " const testTextInSVG = () => {};\n" + source + "\nreturn cases; })()")
        for title, html in listed:
            copied = tab.value("(html => { document.body.innerHTML = html; getSelection().selectAllChildren(document.body);"
                               " return getSelection().toString(); })(" + json.dumps(html) + ")")
            cases.append([title or "unnamed", html, copied])

    chrome = browser()
    with Chrome(chrome, tabs=1, width=800, height=2000) as running:
        lost = running.each(["getter"], visit)
    if lost:
        raise SystemExit(f"not played: {lost}")
    lines = ",\n".join(json.dumps(case, ensure_ascii=False) for case in cases)
    OUT.write_text("{\n\"chrome\": " + json.dumps(browser_version(chrome)) + ",\n\"cases\": [\n" + lines + "\n]\n}\n",
                   encoding="utf-8", newline="\n")
    print(f"{len(cases)} copies, Chrome {browser_version(chrome)}")


if __name__ == "__main__":
    main()
