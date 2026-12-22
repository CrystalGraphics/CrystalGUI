"""Compares two snapshots StyleSnapshotTest wrote: what a change to the built-in stylesheets changed.

    python tools/style/compare.py before after            the differences, each kind once, with how many elements
    python tools/style/compare.py before after --all      every kind, not only the first 60
    python tools/style/compare.py before after --classes  the classes each element had, and has now

Elements are matched by their place in the tree. Exits 1 if any value or box differs.
"""
import collections
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parents[2] / "core/build/style-snapshots"


def lines(folder, name):
    path = folder / name
    return path.read_text(encoding="utf-8").splitlines() if path.exists() else []


def values(folder):
    """Each numbered style, as {property: value}. A value may hold commas, so a new one starts at ', name='."""
    out = {"-1": {}}
    for line in lines(folder, "styles.txt"):
        number, text = line.split("\t", 1)
        parts = re.split(r", (?=-?-?[a-z][a-z-]*=)", text[1:-1])
        out[number] = dict(p.split("=", 1) for p in parts if "=" in p)
    return out


def elements(folder, name):
    out = {}
    for line in lines(folder, name):
        path, classes, box, style = line.split("\t")
        out[path] = (classes, box, style)
    return out


def main():
    names = [a for a in sys.argv[1:] if not a.startswith("--")]
    if len(names) != 2:
        sys.exit(__doc__)
    old, new = (ROOT / n for n in names)
    for folder in (old, new):
        if not (folder / "styles.txt").exists():
            sys.exit(f"no finished snapshot in {folder}")
    old_values, new_values = values(old), values(new)
    kinds, where, renames, seen = collections.Counter(), {}, collections.Counter(), 0

    def differ(kind, place):
        kinds[kind] += 1
        where.setdefault(kind, place)

    skip = {"styles.txt", "unmatched.txt", "rules.txt", "variables.txt"}
    for name in sorted({p.name for f in (old, new) for p in f.glob("*.txt")} - skip):
        before, after = elements(old, name), elements(new, name)
        for path in before.keys() | after.keys():
            place = f"{name[:-4]} {path}"
            if path not in before or path not in after:
                differ("only in " + (names[1] if path in after else names[0]), place)
                continue
            seen += 1
            (c0, b0, s0), (c1, b1, s1) = before[path], after[path]
            if c0 != c1:
                renames[c0 + " -> " + c1] += 1
            if b0 != b1:
                differ("a box moved or changed size", place + f"  {b0} -> {b1}")
            v0, v1 = old_values[s0], new_values[s1]
            if v0 != v1:
                for p in v0.keys() | v1.keys():
                    if v0.get(p) != v1.get(p):
                        differ(f"{p}: {v0.get(p, '(unset)')[:90]} -> {v1.get(p, '(unset)')[:90]}", place)

    v0, v1 = ({tuple(l.split("\t")[:2]): l.split("\t")[2] for l in lines(f, "variables.txt")} for f in (old, new))
    changed = [(k, v0.get(k), v1.get(k)) for k in sorted(v0.keys() | v1.keys()) if v0.get(k) != v1.get(k)]

    # Every rule's own values, whether or not a screen used it. Its place and order are free to change
    def rules(folder):
        found = collections.defaultdict(list)
        for line in lines(folder, "rules.txt"):
            place, selector, media, text = line.split("\t")
            found[selector, media].append((place, text))
        return found

    r0, r1 = rules(old), rules(new)
    moved = [(k, r0.get(k, []), r1.get(k, [])) for k in r0.keys() | r1.keys()
             if sorted(t for _, t in r0.get(k, [])) != sorted(t for _, t in r1.get(k, []))]

    limit = None if "--all" in sys.argv else 60
    for kind, count in kinds.most_common(limit):
        print(f"{count:7}  {kind}\n         {where[kind][:200]}")
    for (theme, name), a, b in changed[:limit]:
        print(f"  {theme} {name}: {a} -> {b}")
    for _, a, b in sorted(moved, key=lambda m: str(m[1]))[:limit]:
        print(f"  rule {a[0][0] if a else '(new)'} -> {b[0][0] if b else '(gone)'}")
    if "--classes" in sys.argv:
        for rename, count in renames.most_common():
            print(f"{count:7}  {rename}")
    print(f"{seen} elements compared: {sum(kinds.values())} differences of {len(kinds)} kinds, "
          f"{len(changed)} variables and {len(moved)} rules changed")
    sys.exit(1 if kinds or changed or moved else 0)


if __name__ == "__main__":
    main()
