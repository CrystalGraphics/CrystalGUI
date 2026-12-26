"""Records every studio shot as element dumps, in one take.

    python tools/conformance/defaults/record.py <out>             # every page
    python tools/conformance/defaults/record.py <out> css/core    # only the pages under a folder
    python tools/conformance/defaults/record.py <out> --shots shots.txt   # only those shots, as pick.py lists them

    python tools/conformance/defaults/record.py <out> --retry     # its failed shots again, alone

Each page's dumps are kept as it finishes, so a run that was stopped carries on where it was: give the same <out>.
Compare two records with compare.py. Shots that need Minecraft are listed at the end and left out.
"""
import argparse
import json
import os
import shutil
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
PAGES = ROOT / "tools/studio/pages"


def results(out):
    """{shot: its result.json} for every shot a record holds."""
    return {shot: file for file in out.glob("*/*/result.json") for shot in json.loads(file.read_text(encoding="utf-8"))}


def retry(out):
    """Takes a record's failed shots again, and puts each that now passes where the failure was."""
    failed = {shot: file for shot, file in results(out).items()
              if not json.loads(file.read_text(encoding="utf-8"))[shot]["ok"]}
    if not failed:
        return print("nothing failed")
    # Beside the record, never in it: compare.py reads every dump under a record
    again = out.parent / (out.name + "-retry")
    shutil.rmtree(again, ignore_errors=True)
    again.mkdir()
    (again / "shots.txt").write_text("\n".join(failed), encoding="utf-8")
    subprocess.run([sys.executable, __file__, str(again), "--shots", str(again / "shots.txt")], cwd=ROOT)
    passed = 0
    for shot, file in results(again).items():
        said = json.loads(file.read_text(encoding="utf-8"))[shot]
        if shot not in failed or not said["ok"]:
            continue
        kept = failed[shot].parent
        for dump in file.parent.glob(f"{shot}.*"):
            shutil.copyfile(dump, kept / dump.name)
        (kept / f"failed-{shot}.png").unlink(missing_ok=True)
        all_said = json.loads(failed[shot].read_text(encoding="utf-8"))
        all_said[shot] = said
        failed[shot].write_text(json.dumps(all_said), encoding="utf-8")
        passed += 1
    print(f"{passed} of {len(failed)} failed shots passed alone")


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("out", type=Path)
    parser.add_argument("folders", nargs="*")
    parser.add_argument("--shots", type=Path)
    parser.add_argument("--retry", action="store_true")
    args = parser.parse_args()
    args.out.mkdir(parents=True, exist_ok=True)
    if args.retry:
        retry(args.out)
        return
    names = sorted(file.parent.relative_to(PAGES).as_posix() for file in PAGES.rglob("pictures.toml"))
    if args.folders:
        names = [n for n in names if any(n == f or n.startswith(f + "/") for f in args.folders)]
    env = {**os.environ, "STUDIO_NUMBERS": str(args.out.resolve())}
    if args.shots:
        # A shot's id begins with its page's name, its slashes as dashes
        of = {shot.split("--")[0] for shot in args.shots.read_text(encoding="utf-8").split()}
        names = [n for n in names if n.replace("/", "-") in of]
        env["STUDIO_SHOTS"] = str(args.shots.resolve())
    left = [name for name in names if not (args.out / "harness" / name.replace("/", "-") / "result.json").exists()]
    print(f"{len(names) - len(left)} pages kept already, {len(left)} to take")
    if not left:
        return
    command = [sys.executable, str(ROOT / "tools/studio/studio.py"), "take", *left, "--close"]
    sys.exit(subprocess.run(command, cwd=ROOT, env=env).returncode)


if __name__ == "__main__":
    main()
