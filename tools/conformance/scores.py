"""What the tests say, once ./gradlew conformance has played them.

    python -I tools/conformance/scores.py             # the scores, as a table
    python -I tools/conformance/scores.py --accept    # after more of them come out right: takes the new lists of what fails
    python -I tools/conformance/scores.py --accept --rerecorded grid_lanes    # its recording was wrong, so its list may grow
    python -I tools/conformance/scores.py --check     # changes nothing, and fails if a list or SCORES.md isn't what came out

A list can only get shorter. --accept refuses one that has gained a failure, unless what Chrome is recorded to say
changed: --rerecorded takes that suite's list as it came out, and SCORES.md says so.
"""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import wpt  # noqa: E402

ROOT = HERE.parent.parent
PLAYED, KEPT = ROOT / "build/conformance", ROOT / "core/src/test/resources/conformance"
GRAPHICS = ROOT / "CrystalGraphics/core/build/conformance"


def failing(file):
    page, out = "", set()
    for line in file.read_text(encoding="utf-8").splitlines() if file.is_file() else ():
        if line.startswith("  "):
            out.add((page, line))
        else:
            page = line
    return out


def check(results, table):
    wrong = []
    for each in results:
        name = each["suite"] + "-failing.txt"
        ours = GRAPHICS / f"{each['suite']}.json"
        before = set() if ours.is_file() else failing(KEPT / name)
        now = {(page, check) for page, checks in each["failing"].items() for check in checks} if ours.is_file() else failing(PLAYED / name)
        if now - before:
            wrong.append(f"{each['suite']}: {len(now - before)} that came out right no longer do")
        if before - now:
            wrong.append(f"{each['suite']}: {len(before - now)} come out right now. Take the new list with --accept")
    if not wrong and (HERE / "SCORES.md").read_text(encoding="utf-8") != table:
        wrong.append("SCORES.md isn't what came out. Take the new one with --accept")
    if wrong:
        raise SystemExit("\n".join(wrong))


def main():
    results = [json.loads(file.read_text(encoding="utf-8")) for folder in (PLAYED, GRAPHICS) for file in sorted(folder.glob("*.json"))]
    # A suite that wasn't played keeps its row
    rows = {line.split("|")[1].strip(): line for line in (HERE / "SCORES.md").read_text(encoding="utf-8").splitlines()[6:] if line.startswith("|")}
    lines = ["# Scores", "", f"web-platform-tests `{wpt.COMMIT[:12]}`.", "",
             "| Suite | Right | Of | | Left out |", "|---|---|---|---|---|"]
    for each in results:
        out = "; ".join(f"{count}: {why}" for why, count in each["leftOut"].items())
        right = f"{each['passed']:,}" + (f" ({each['ours']} of them extras of ours)" if each.get("ours") else "")
        rows[each["suite"]] = (f"| {each['suite']} | {right} | {each['run']:,} | {1000 * each['passed'] // each['run'] / 10:.1f}% | {out} |")
    lines += [rows[suite] for suite in sorted(rows)]
    again = sys.argv[sys.argv.index("--rerecorded") + 1] if "--rerecorded" in sys.argv else None
    notes = [line for line in (HERE / "SCORES.md").read_text(encoding="utf-8").splitlines() if line.startswith("Recorded again: ")]
    note = f"Recorded again: `{again}`, whose score isn't comparable with its earlier one."
    if again and note not in notes:
        notes.append(note)
    lines += [""] + notes if notes else []
    print("\n".join(lines))
    if "--check" in sys.argv:
        return check(results, "\n".join(lines) + "\n")
    if "--accept" not in sys.argv:
        return
    for each in results:
        if (GRAPHICS / f"{each['suite']}.json").is_file():
            continue  # Held by CrystalGraphics' own test
        name = each["suite"] + "-failing.txt"
        before, now = failing(KEPT / name), failing(PLAYED / name)
        worse = now - before
        if (KEPT / name).is_file() and worse and each["suite"] != again:
            raise SystemExit(f"{each['suite']}: {len(worse)} that came out right no longer do, so its list isn't taken")
        (KEPT / name).write_text((PLAYED / name).read_text(encoding="utf-8"), encoding="utf-8", newline="\n")
    (HERE / "SCORES.md").write_text("\n".join(lines) + "\n", encoding="utf-8", newline="\n")


if __name__ == "__main__":
    main()
