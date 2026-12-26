"""What the tests say, once they've been played here: ./gradlew :core:test --tests "com.crystalgui.conformance.*"

    python -I tools/conformance/scores.py             # the scores, as a table
    python -I tools/conformance/scores.py --accept    # after more of them come out right: takes the new lists of what fails

A list can only get shorter. --accept refuses one that has gained a failure.
"""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import wpt  # noqa: E402

ROOT = HERE.parent.parent
PLAYED, KEPT = ROOT / "build/conformance", ROOT / "core/src/test/resources/conformance"


def failing(file):
    page, out = "", set()
    for line in file.read_text(encoding="utf-8").splitlines() if file.is_file() else ():
        if line.startswith("  "):
            out.add((page, line))
        else:
            page = line
    return out


def main():
    results = [json.loads(file.read_text(encoding="utf-8")) for file in sorted(PLAYED.glob("*.json"))]
    lines = ["# Scores", "", f"web-platform-tests `{wpt.COMMIT[:12]}`.", "",
             "| Suite | Right | Of | | Left out |", "|---|---|---|---|---|"]
    for each in results:
        out = "; ".join(f"{count}: {why}" for why, count in each["leftOut"].items())
        lines.append(f"| {each['suite']} | {each['passed']:,} | {each['run']:,} | {100 * each['passed'] / each['run']:.1f}% | {out} |")
    print("\n".join(lines))
    if "--accept" not in sys.argv:
        return
    for each in results:
        name = each["suite"] + "-failing.txt"
        before, now = failing(KEPT / name), failing(PLAYED / name)
        worse = now - before
        if (KEPT / name).is_file() and worse:
            raise SystemExit(f"{each['suite']}: {len(worse)} that came out right no longer do, so its list isn't taken")
        (KEPT / name).write_text((PLAYED / name).read_text(encoding="utf-8"), encoding="utf-8", newline="\n")
    (HERE / "SCORES.md").write_text("\n".join(lines) + "\n", encoding="utf-8", newline="\n")


if __name__ == "__main__":
    main()
