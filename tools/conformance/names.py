"""Writes down every CSS property name in Chromium's own source, for NamesConformanceTest to ask CrystalGUI about.

    python -I tools/conformance/names.py

The list is css_properties.json5 at the version of Chrome that the other recordings were made with. Only the names are read:
an alias counts, since a sheet can use it, and so does a property that is still behind a flag in Chrome. The file also has
names that no style rule can use, by its own flags: those are written down with the reason, and counted as left out.
"""
import json
import re
import sys
import urllib.request
from pathlib import Path

VERSION = "159.0.8154.113"
SOURCE = f"https://raw.githubusercontent.com/chromium/chromium/{VERSION}/third_party/blink/renderer/core/css/css_properties.json5"
OUT = Path(__file__).resolve().parent.parent.parent / "core/src/test/resources/conformance/names.json"


def main():
    text = urllib.request.urlopen(SOURCE, timeout=60).read().decode("utf-8")
    names, left_out = [], {}
    for block in re.split(r"\n    \{\n", text[text.index("data: ["):])[1:]:
        found = re.search(r'name:\s*"([^"]+)"', block)
        if not found:
            continue
        name = found.group(1)
        reason = no_property(name, block.split("\n    }")[0])
        if reason:
            left_out.setdefault(reason, []).append(name)
        else:
            names.append(name)
    if len(names) != len(set(names)) or len(names) < 500:
        raise SystemExit(f"{len(names)} names, {len(set(names))} different: the file isn't laid out as it was")
    out = Path(sys.argv[2]) / "names.json" if sys.argv[1:2] == ["--out"] else OUT
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(json.dumps({"chrome": VERSION, "source": SOURCE, "leftOut": {why: sorted(each) for why, each in left_out.items()},
                               "names": sorted(names)}, indent=0) + "\n", encoding="utf-8", newline="\n")
    print(f"{len(names)} names; left out: " + ", ".join(f"{len(each)} {why}" for why, each in left_out.items()))


def no_property(name, block):
    """Why no style rule can use this name, or None for a property."""
    if name.startswith("-internal-") or "alternative_of:" in block or name == "origin-trial-test-property":
        return "Chromium's own, which no stylesheet can use"
    if "is_property: false" in block:
        return "written in an at-rule, such as @font-face"
    if name in ("size", "page-orientation", "page-margin-safety"):
        return "written in @page, for printing"
    return None


if __name__ == "__main__":
    sys.exit(main())
