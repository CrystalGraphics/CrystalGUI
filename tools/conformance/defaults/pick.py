"""Picks shots from a record (STUDIO_NUMBERS), for checking a change without playing them all.

    python tools/conformance/defaults/pick.py <record> --varied 100 > shots.txt    # as unlike each other as can be
    python tools/conformance/defaults/pick.py <record> --sheet crystalgui:ore      # those holding a stylesheet
    python tools/conformance/defaults/pick.py <record> --type crystalgui:button    # those with such an element
    python tools/conformance/defaults/pick.py <record> --app wolfquest --most 30        # a mod, or one app: wolfquest:quest

A shot is printed by id, a line each; give the file to a take as STUDIO_SHOTS. A varied pick covers the most element
types, stylesheets and computed values it can, with stages counting first since they cost next to nothing. It
leaves out long clips.
"""
import argparse
import gzip
import sys
from pathlib import Path


def shot(file):
    """(what the shot covers, its sheets, types and apps, whether it's a stage taken with no window)."""
    covers, uses = set(), {"sheets": set(), "types": set(), "app": set()}
    text = gzip.decompress(file.read_bytes()).decode("utf-8")
    for line in text.split("\n"):
        if not line or line.startswith("#"):
            continue
        cells = line.rstrip("\t").split("\t")
        if cells[0] == "uses":
            kind = cells[1].rsplit(" ", 1)[-1]
            uses[kind].update(cells[2].split(" ") if len(cells) > 2 else [])
        else:
            # A window's class names its application: window.app-wolfquest-quest
            if cells[0] == "desktop" and len(cells) > 2:
                uses["app"].update(part[4:] for part in cells[2].split(".") if part.startswith("app-"))
            element = cells[2].split(" ")[0].split(".")[0].split("#")[0] if len(cells) > 2 else ""
            covers.update((element, value) for value in cells[6:] if "=" in value)
    covers.update(("type", each) for each in uses["types"])
    covers.update(("sheet", each) for each in uses["sheets"])
    return covers, uses, text.startswith("stage\t"), text.count("# frame ")


LONG = 3
"""Dumps in a clip past which a varied pick leaves it out: a clip writes one every eighth frame."""


def varied(shots, count):
    """Greedy cover: each pick adds the most that nothing picked so far has, a windowed shot at a tenth of a stage's."""
    picked, seen = [], set()
    # A long clip is stepped frame by frame, and one of them takes longer than the rest of the pick
    left = {name: each for name, each in shots.items() if each[3] <= LONG}
    while left and len(picked) < count:
        best = max(left, key=lambda name: (len(left[name][0] - seen) * (10 if left[name][2] else 1), name))
        seen |= left.pop(best)[0]
        picked.append(best)
    return picked, len(seen)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("record", type=Path)
    parser.add_argument("--varied", type=int)
    parser.add_argument("--sheet")
    parser.add_argument("--type")
    parser.add_argument("--app")
    parser.add_argument("--most", type=int, default=0, help="keep the most varied this many of what matched")
    args = parser.parse_args()
    shots = {file.name.removesuffix(".numbers.gz"): shot(file) for file in args.record.rglob("*.numbers.gz")}
    if not shots:
        sys.exit(f"no dumps in {args.record}")
    for key, wanted in (("sheets", args.sheet), ("types", args.type), ("app", args.app)):
        if not wanted:
            continue
        if key == "app":
            app = wanted.replace(":", "-")
            # A numbers take renames a page's copy of a mod: mod_<page>-app
            matches = lambda had: any(each == app or each.startswith((app + "-", app + "_")) for each in had)
        else:
            matches = lambda had: wanted in had
        shots = {name: each for name, each in shots.items() if matches(each[1][key])}
    count = args.varied or args.most or len(shots)
    names, covered = varied(shots, count) if count < len(shots) else (sorted(shots), 0)
    print("\n".join(names))
    print(f"{len(names)} of {len(shots)} shots" + (f", covering {covered} things" if covered else ""), file=sys.stderr)


if __name__ == "__main__":
    main()
