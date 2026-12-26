"""Draws picture tests with the harness scene cgui-conformance and counts the verdicts.

    python tools/conformance/pictures/run.py --manifest css.txt --chrome shots --out out --assets assetroot
    python tools/conformance/pictures/run.py --manifest svg.txt --chrome shots --out out --only 260,261

manifest: a test a line, `index<TAB>css<TAB>tree file` or `index<TAB>svg<TAB>path<TAB>kind<TAB>margin`.
chrome:   Chrome's pictures, t<index>.png and, for CSS, r<index>.png of the reference.
out:      results.tsv (index, status, differs, inked cells, frames) and the pictures that don't match.

A run that dies is started again on what has no verdict. The test it was drawing is judged `failed` once it has
killed two runs.
"""
import argparse, collections, os, pathlib, subprocess, sys

ROOT = pathlib.Path(__file__).resolve().parents[3]


def verdicts(results):
    if not results.exists():
        return {}
    rows = (line.split("\t") for line in results.read_text(encoding="utf-8").splitlines())
    return {row[0]: row[1] for row in rows if len(row) >= 5}


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--manifest", required=True)
    ap.add_argument("--chrome", required=True)
    ap.add_argument("--out", required=True)
    ap.add_argument("--assets", help="asset root the tests' wpt: locations resolve in")
    ap.add_argument("--wpt", default=str(pathlib.Path.home() / ".cache/crystalgui/wpt"))
    ap.add_argument("--only", help="indexes, comma separated")
    args = ap.parse_args()

    out = pathlib.Path(args.out).resolve()
    out.mkdir(parents=True, exist_ok=True)
    results, log = out / "results.tsv", out / "run.log"
    tests = [l for l in pathlib.Path(args.manifest).read_text(encoding="utf-8").splitlines() if l.strip()]
    if args.only:
        wanted = set(args.only.split(","))
        tests = [l for l in tests if l.split("\t")[0] in wanted]
    results.unlink(missing_ok=True)

    died = collections.Counter()
    while True:
        done = verdicts(results)
        left = [l for l in tests if l.split("\t")[0] not in done]
        if not left:
            break
        todo = out / "todo.txt"
        todo.write_text("".join(l + "\n" for l in left), encoding="utf-8")
        flag = "-Dcrystalgui.harness.conformance."
        command = [str(ROOT / ("gradlew.bat" if os.name == "nt" else "gradlew")), ":gl-debug-harness:runHarness",
                   "--args=--mode=cgui-conformance --width=800 --height=600",
                   flag + "manifest=" + todo.as_posix(),
                   flag + "chrome=" + pathlib.Path(args.chrome).resolve().as_posix(),
                   flag + "out=" + out.as_posix(),
                   "-Dcrystalgui.harness.wpt.root=" + pathlib.Path(args.wpt).as_posix(),
                   "-Dcrystalgraphics.harness.background=true", "-Dcrystalgraphics.harness.fps=0", "-PcgNoDeploy"]
        if args.assets:
            command.append("-Pharness.assetRoots=" + pathlib.Path(args.assets).resolve().as_posix())
        with open(log, "w") as stream:
            code = subprocess.run(command, cwd=ROOT, stdout=stream, stderr=subprocess.STDOUT).returncode
        done = verdicts(results)
        missing = [l.split("\t")[0] for l in left if l.split("\t")[0] not in done]
        if not missing:
            break
        if len(missing) == len(left):
            sys.exit(f"the harness drew nothing (exit {code}); see {log}")
        suspect = missing[0]
        died[suspect] += 1
        print(f"the harness stopped (exit {code}) at {suspect}; {len(missing)} left")
        if died[suspect] == 2:
            with open(results, "a", encoding="utf-8") as stream:
                stream.write(f"{suspect}\tfailed\t0\t0\t0\n")

    counts = collections.Counter(verdicts(results).values())
    print(f"{sum(counts.values())} tests: " + ", ".join(f"{n} {s}" for s, n in counts.most_common()))


if __name__ == "__main__":
    main()
