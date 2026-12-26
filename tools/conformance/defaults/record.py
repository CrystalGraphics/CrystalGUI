"""Records every studio shot as element dumps, in one take.

    python tools/conformance/defaults/record.py <out>             # every page
    python tools/conformance/defaults/record.py <out> css/core    # only the pages under a folder

Each page's dumps are kept as it finishes, so a run that was stopped carries on where it was: give the same <out>.
Compare two records with compare.py. Shots that need Minecraft are listed at the end and left out.
"""
import argparse
import os
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
PAGES = ROOT / "tools/studio/pages"


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("out", type=Path)
    parser.add_argument("folders", nargs="*")
    args = parser.parse_args()
    args.out.mkdir(parents=True, exist_ok=True)
    names = sorted(file.parent.relative_to(PAGES).as_posix() for file in PAGES.rglob("pictures.toml"))
    if args.folders:
        names = [n for n in names if any(n == f or n.startswith(f + "/") for f in args.folders)]
    left = [name for name in names if not (args.out / "harness" / name.replace("/", "-") / "result.json").exists()]
    print(f"{len(names) - len(left)} pages kept already, {len(left)} to take")
    if not left:
        return
    command = [sys.executable, str(ROOT / "tools/studio/studio.py"), "take", *left, "--close"]
    sys.exit(subprocess.run(command, cwd=ROOT, env={**os.environ, "STUDIO_NUMBERS": str(args.out.resolve())}).returncode)


if __name__ == "__main__":
    main()
