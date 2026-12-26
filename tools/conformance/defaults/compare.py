"""Compares two folders of element dumps (STUDIO_NUMBERS) and names every element that differs.

    python tools/conformance/defaults/compare.py before after [--also before2] [--show 20]

Some shots don't repeat (an animation already running when its clip starts). Give a second record of the same build
with --also, and a value that differs between the two befores isn't compared; how many elements that was is said.

Exits 1 if anything differs, including a shot or an element only one side has, or a shot that fails now and didn't
before. One that failed both times is listed, and its dumps compared like any other's.
"""
import argparse
import gzip
import json
import re
import sys
from collections import Counter
from pathlib import Path

FIELDS = ("tree", "path", "element", "box", "on top", "text")
# A clip's clock adds up its steps, so two runs differ past what a float holds exactly
NOISE = re.compile(r"\d+\.\d{6,}")


def load(file):
    """{(frame, tree, path): the line's cells} for one shot."""
    out, frame = {}, ""
    for line in gzip.decompress(file.read_bytes()).decode("utf-8").split("\n"):
        if line.startswith("# frame "):
            frame = line[8:]
        elif line and not line.startswith("uses\t"):
            cells = NOISE.sub(lambda found: str(round(float(found[0]), 5)), line.rstrip("\t")).split("\t")
            out[frame, cells[0], cells[1]] = cells
    return out


def failures(root):
    """{shot: why} for each shot a run couldn't write."""
    return {f"{file.parent.relative_to(root).as_posix()}/{shot}": said.get("error", "")
            for file in root.rglob("result.json")
            for shot, said in json.loads(file.read_text(encoding="utf-8")).items() if not said["ok"]}


def differences(before, after):
    """[(what, was, is)] between two elements' cells."""
    out = [(FIELDS[i], before[i] if i < len(before) else "", after[i] if i < len(after) else "")
           for i in range(2, len(FIELDS))
           if (before[i] if i < len(before) else "") != (after[i] if i < len(after) else "")]
    was, now = (dict(cell.split("=", 1) for cell in cells[len(FIELDS):] if "=" in cell) for cells in (before, after))
    out += [(name, was.get(name, "initial"), now.get(name, "initial"))
            for name in sorted(was.keys() | now.keys()) if was.get(name) != now.get(name)]
    return out


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("before", type=Path)
    parser.add_argument("after", type=Path)
    parser.add_argument("--also", type=Path, help="a second record of what before was taken from")
    parser.add_argument("--show", type=int, default=20, help="differing elements printed")
    args = parser.parse_args()
    sys.stdout.reconfigure(encoding="utf-8")
    before, after = ({file.relative_to(root).as_posix(): file for file in root.rglob("*.numbers.gz")}
                     for root in (args.before, args.after))
    if not before:
        sys.exit(f"nothing to compare: no dumps in {args.before}")
    elements, moved, shown, whats = 0, 0, 0, Counter()
    unsteady, unsteady_shots = 0, set()
    failed_before, failed = failures(args.before), failures(args.after)
    for name, why in sorted(failed.items()):
        print(f"failed{' both times' if name in failed_before else ''}: {name}: {why[:300]}")
    newly = failed.keys() - failed_before.keys()
    for name in sorted(before.keys() ^ after.keys()):
        print(f"only {'before' if name in before else 'after'}: {name}")
    for name in sorted(before.keys() & after.keys()):
        was, now = load(before[name]), load(after[name])
        again = load(args.also / name) if args.also and (args.also / name).exists() else {}
        # Where boxes move from run to run, what's painted over what does too
        moves = any(key in was and was[key][3:4] != cells[3:4] for key, cells in again.items())
        elements += len(was)
        for key in sorted(was.keys() | now.keys()):
            if key in was and key in now:
                if was[key] == now[key]:
                    continue
                found = differences(was[key], now[key])
                if key in again and again[key] != was[key]:
                    varies = {what for what, _, _ in differences(was[key], again[key])}
                    unsteady += 1
                    unsteady_shots.add(name)
                    found = [each for each in found if each[0] not in varies]
                if moves:
                    found = [each for each in found if each[0] != "on top"]
                if not found:
                    continue
            else:
                found = [("element", "there" if key in was else "none", "there" if key in now else "none")]
            moved += 1
            whats.update(what for what, _, _ in found)
            if shown < args.show:
                shown += 1
                frame, tree, path = key
                print(f"{name}{' frame ' + frame if frame else ''}: {tree} {path} {(was.get(key) or now[key])[2]}")
                for what, old, new in found[:8]:
                    print(f"    {what}: {old} -> {new}")
    missing = len(before.keys() ^ after.keys())
    print(f"{len(before.keys() & after.keys())} shots, {elements} elements, {moved} differ, {missing} shots on one side only, {len(newly)} newly failed")
    if unsteady:
        print(f"{unsteady} elements of {len(unsteady_shots)} shots vary between the befores, so those values weren't "
              f"compared: {' '.join(sorted(Path(n).name.removesuffix('.numbers.gz') for n in unsteady_shots)[:12])}")
    if whats:
        print("by what:", ", ".join(f"{what} {count}" for what, count in whats.most_common(15)))
    sys.exit(1 if moved or missing or newly else 0)


if __name__ == "__main__":
    main()
