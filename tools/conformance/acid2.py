"""Draws the Acid2 test and counts the pixels that differ from Chrome's picture of the same page.

    python tools/conformance/acid2.py                 on OpenGL
    python tools/conformance/acid2.py --rhi vulkan    on CrystalGraphics' Vulkan device

Needs Google Chrome and a graphics card. The pictures are left in build/conformance/acid2: chrome/t0.png and
out/t0.png.

The page is Acid2 as web-platform-tests keeps it, shown at its face: what the link "Take The Acid2 Test" scrolls to,
with the introduction hidden, since no script scrolls here.
"""
import argparse
import subprocess
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
sys.path.insert(0, str(HERE / "pictures"))
import chrome
import record
import wpt

ROOT = HERE.parents[1]


def main():
    options = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    options.add_argument("--rhi", choices=("gl", "vulkan"), default="gl")
    options = options.parse_args()
    run = ROOT / "build" / "conformance" / "acid2"
    for folder in ("page", "chrome", "out"):
        (run / folder).mkdir(parents=True, exist_ok=True)
    page = run / "page" / "test.html"
    text = (wpt.here() / "acid" / "acid2" / "test.html").read_text(encoding="utf-8")
    page.write_text(text.replace("</head>", "<style>.intro { display: none } #top { margin-top: 0 }</style></head>", 1),
                    encoding="utf-8")
    with chrome.Chrome(record.browser(), tabs=1) as browser:
        tab = chrome.Tab(browser, 800, 600)
        tab.open(page.as_uri())
        (run / "chrome" / "t0.png").write_bytes(tab.picture())
        tab.close()
    manifest = run / "manifest.txt"
    manifest.write_text(f"0\thtml\t{page.as_posix()}\n", encoding="utf-8", newline="\n")
    subprocess.run([sys.executable, str(HERE / "pictures" / "run.py"), "--manifest", str(manifest), "--chrome", str(run / "chrome"),
                    "--out", str(run / "out"), "--rhi", options.rhi, "--keep"], check=True)
    # index, status, how many pixels differ, how many are inked
    _, status, differs, *_ = (run / "out" / "results.tsv").read_text(encoding="utf-8").split("\t")
    print(f"Acid2 on {options.rhi}: {differs} pixels differ from Chrome's ({status})")
    return 0 if status == "match" else 1


if __name__ == "__main__":
    sys.exit(main())
