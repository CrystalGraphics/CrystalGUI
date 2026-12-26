"""Compares two of trial.py's dumps: every built-in rule, widget and state, element by element.

    TRIAL_ROOT=. TRIAL_OUT=<before> python plan/crystalgui/css-web-defaults/trial.py today
    ... make the change ...
    TRIAL_ROOT=. TRIAL_OUT=<after> python plan/crystalgui/css-web-defaults/trial.py today
    python tools/conformance/defaults/trial_diff.py <before>/today.txt <after>/today.txt [--show 40]

Prints what moved grouped by what differs, with an example of each group, and exits 1 if anything did.
"""
import argparse
import re
import sys
from collections import defaultdict


def load(file):
    """{(set, path): (element, box, {property: value})}"""
    out = {}
    with open(file, encoding="utf-8") as lines:
        for line in lines:
            cells = line.rstrip("\n").split("\t")
            # A highlight's line has no box, and its selection moves between runs
            if len(cells) == 5 and cells[0] != "highlight":
                values = dict(value.split("=", 1) for value in cells[4].split("|") if "=" in value)
                out[cells[0], cells[1]] = (cells[2], cells[3], values)
    return from_each_top(out)


def from_each_top(elements):
    """Ignores where each sample's top element was stacked: one a new selector adds moves every sample after it."""
    for (name, path), (who, box, values) in elements.items():
        if path.rpartition(" | ")[2] == "0" and box != "none":
            x, rest = box.split(",", 1)
            elements[name, path] = (who, f"{x},0.0 {rest.split(' ', 1)[1]}", values)
    return elements


def near(a, b):
    """Whether two boxes are the same to a hundredth of a pixel."""
    one, other = (re.split("[, x]", each) for each in (a, b))
    if "none" in (a, b):
        return a == b
    return all(abs(float(p) - float(q)) <= 0.01 for p, q in zip(one, other))


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("before")
    parser.add_argument("after")
    parser.add_argument("--show", type=int, default=40, help="groups printed")
    args = parser.parse_args()
    sys.stdout.reconfigure(encoding="utf-8")
    before, after = load(args.before), load(args.after)
    groups = defaultdict(list)
    for key in before.keys() ^ after.keys():
        groups["only " + ("before" if key in before else "after")].append((key, (before.get(key) or after[key])[0], ""))
    moved = styled = 0
    for key in before.keys() & after.keys():
        (who, box, values), (_, now_box, now) = before[key], after[key]
        changed = sorted(name for name in values.keys() | now.keys() if values.get(name) != now.get(name))
        box_moved = not near(box, now_box)
        moved += box_moved
        styled += bool(changed)
        if not box_moved and not changed:
            continue
        cause = ", ".join(changed) if changed else "box only"
        said = "; ".join(f"{name}: {values.get(name, 'initial')} -> {now.get(name, 'initial')}" for name in changed[:4])
        groups[cause].append((key, who, f"box {box} -> {now_box} {said}" if box_moved else said))
    print(f"{len(before.keys() & after.keys())} elements, {moved} moved, {styled} with another style, "
          f"{len(before.keys() - after.keys())} only before, {len(after.keys() - before.keys())} only after")
    for cause, found in sorted(groups.items(), key=lambda each: -len(each[1]))[:args.show]:
        sets = sorted({key[0] for key, _, _ in found})
        key, who, said = min(found)
        print(f"{len(found):6}  {cause}  [{len(sets)} sets]\n        {key[0]} {key[1]} {who}: {said[:220]}")
    sys.exit(1 if groups else 0)


if __name__ == "__main__":
    main()
