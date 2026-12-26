"""Records every studio shot as element dumps, a group of pages at a time.

    python tools/conformance/defaults/record.py <out> --next      # one group: run again until it says none are left
    python tools/conformance/defaults/record.py <out>             # every group, in one go
    python tools/conformance/defaults/record.py <out> css/core    # only the pages under a folder

The same <out> carries on where a stopped run was. The game stays open between groups and closes after the last.
Compare two records with compare.py. Shots that need Minecraft are listed by the studio and left out.
"""
import argparse
import os
import subprocess
import sys
import tomllib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
PAGES = ROOT / "tools/studio/pages"


def shots(file):
    """About how many shots a page's list takes."""
    pictures = tomllib.loads(file.read_text(encoding="utf-8")).get("picture", [])
    return sum(max(1, len(picture.get("panel", []))) for picture in pictures)


def groups(folders, size):
    """Lists of page names, in order, each of about {@code size} shots."""
    out, count = [[]], 0
    for file in sorted(PAGES.rglob("pictures.toml")):
        name = file.parent.relative_to(PAGES).as_posix()
        if folders and not any(name == f or name.startswith(f + "/") for f in folders):
            continue
        mine = shots(file)
        if out[-1] and count + mine > size:
            out.append([])
            count = 0
        out[-1].append(name)
        count += mine
    return [group for group in out if group]


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("out", type=Path)
    parser.add_argument("folders", nargs="*")
    parser.add_argument("--next", action="store_true", help="stop after one group")
    parser.add_argument("--shots", type=int, default=180, help="shots a group")
    args = parser.parse_args()
    args.out.mkdir(parents=True, exist_ok=True)
    done = args.out / "done.txt"
    have = set(done.read_text(encoding="utf-8").split()) if done.exists() else set()
    left = [rest for group in groups(args.folders, args.shots) if (rest := [p for p in group if p not in have])]
    for i, group in enumerate(left):
        log = args.out / "take.log"
        command = [sys.executable, str(ROOT / "tools/studio/studio.py"), "take", *group]
        if i == len(left) - 1:
            command.append("--close")
        with log.open("w", encoding="utf-8") as to:
            code = subprocess.run(command, cwd=ROOT, stdout=to, stderr=subprocess.STDOUT,
                                  env={**os.environ, "STUDIO_NUMBERS": str(args.out.resolve())}).returncode
        said = log.read_text(encoding="utf-8", errors="replace").splitlines()
        for line in said:
            if line.startswith("kept ") or "need Minecraft" in line:
                print(line[:200])
        if code:
            print("\n".join(said[-15:]))
            sys.exit(f"the group starting at {group[0]} stopped: see {log}")
        with done.open("a", encoding="utf-8") as to:
            to.write("".join(f"{page}\n" for page in group))
        print(f"{len(left) - i - 1} groups left")
        if args.next:
            break
    if not left:
        print("0 groups left")


if __name__ == "__main__":
    main()
