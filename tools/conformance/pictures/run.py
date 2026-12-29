"""Draws picture tests with the harness scene cgui-conformance and counts the verdicts.

    python tools/conformance/pictures/run.py --manifest css.txt --chrome shots --out out --assets assetroot
    python tools/conformance/pictures/run.py --manifest svg.txt --chrome shots --out out --only 260,261

manifest: a test a line, `index<TAB>css<TAB>tree file`, `index<TAB>html<TAB>page`, `index<TAB>markdown<TAB>page<TAB>sheet` or `index<TAB>svg<TAB>path<TAB>kind<TAB>margin`.
chrome:   Chrome's pictures, t<index>.png and, for CSS, r<index>.png of the reference.
out:      results.tsv (index, status, differs, inked cells, frames) and the pictures that don't match.

Gradle runs once, to build and to save the harness's java command (launch.gradle); the harnesses are then plain java.

--jobs harnesses draw at once, a share each, then their results are put together in out. A process of its own keeps
a share's font names from another's.

A run that dies is started again on what has no verdict. The test it was drawing is judged `failed` once it has
killed two runs.
"""
import argparse, collections, concurrent.futures, os, pathlib, shutil, subprocess, sys

ROOT = pathlib.Path(__file__).resolve().parents[3]


def verdicts(results):
    if not results.exists():
        return {}
    rows = (line.split("\t") for line in results.read_text(encoding="utf-8").splitlines())
    return {row[0]: row[1] for row in rows if len(row) >= 5}


def build(out, args):
    """Builds the harness and returns its java command and working folder."""
    launch, log = out / "launch.txt", out / "build.log"
    launch.unlink(missing_ok=True)
    command = [str(ROOT / ("gradlew.bat" if os.name == "nt" else "gradlew")), "-I",
               str(pathlib.Path(__file__).with_name("launch.gradle")), "-PlaunchFile=" + launch.as_posix(),
               ":gl-debug-harness:runHarness", "--args=--list", "-PcgNoDeploy"]
    if args.assets:
        command.append("-Pharness.assetRoots=" + pathlib.Path(args.assets).resolve().as_posix())
    with open(log, "w") as stream:
        code = subprocess.run(command, cwd=ROOT, stdout=stream, stderr=subprocess.STDOUT).returncode
    if code or not launch.exists():
        sys.exit(f"the build failed (exit {code}); see {log}")
    java, folder, *jvm = launch.read_text(encoding="utf-8").splitlines()
    return java, folder, jvm


def draw(tests, out, args, launch):
    """Runs one harness after another until every test of `tests` has a verdict in out/results.tsv."""
    out.mkdir(parents=True, exist_ok=True)
    results, log = out / "results.tsv", out / "run.log"
    results.unlink(missing_ok=True)

    died = collections.Counter()
    while True:
        done = verdicts(results)
        left = [l for l in tests if l.split("\t")[0] not in done]
        if not left:
            break
        todo = out / "todo.txt"
        todo.write_text("".join(l + "\n" for l in left), encoding="utf-8")
        java, folder, jvm = launch
        flag = "-Dcrystalgui.harness.conformance."
        # An argument file: the class path alone is longer than a Windows command line may be
        flags = [flag + "manifest=" + todo.as_posix(), flag + "chrome=" + pathlib.Path(args.chrome).resolve().as_posix(),
                 flag + "out=" + out.as_posix(), "-Dcrystalgui.harness.wpt.root=" + pathlib.Path(args.wpt).as_posix(),
                 flag + "keep=" + str(args.keep).lower(), "-Dcrystalgraphics.harness.background=true", "-Dcrystalgraphics.harness.fps=0"]
        argfile = out / "java.args"
        argfile.write_text("\n".join(['"%s"' % f for f in flags] + jvm) + "\n"
                           + f"--mode=cgui-conformance --width=800 --height=600 --rhi={args.rhi}\n", encoding="utf-8")
        with open(log, "w") as stream:
            code = subprocess.run([java, "@" + str(argfile)], cwd=folder, stdout=stream,
                                  stderr=subprocess.STDOUT).returncode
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


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--manifest", required=True)
    ap.add_argument("--chrome", required=True)
    ap.add_argument("--out", required=True)
    ap.add_argument("--assets", help="asset root the tests' wpt: locations resolve in")
    ap.add_argument("--wpt", default=str(pathlib.Path.home() / ".cache/crystalgui/wpt"))
    ap.add_argument("--keep", action="store_true", help="write every picture, not only those that don't match")
    ap.add_argument("--only", help="indexes, comma separated")
    ap.add_argument("--rhi", default="gl", help="the harness's device: gl or vulkan")
    ap.add_argument("--jobs", type=int, default=1, help="harnesses at once (default 1; about 1.5 GB each, and one is the rule while lanes share the machine)")
    args = ap.parse_args()

    out = pathlib.Path(args.out).resolve()
    out.mkdir(parents=True, exist_ok=True)
    tests = [l for l in pathlib.Path(args.manifest).read_text(encoding="utf-8").splitlines() if l.strip()]
    if args.only:
        wanted = set(args.only.split(","))
        tests = [l for l in tests if l.split("\t")[0] in wanted]
    launch = build(out, args)
    jobs = max(1, min(args.jobs, len(tests) // 100))

    if jobs == 1:
        draw(tests, out, args, launch)
    else:
        shares = [out / f"job{k}" for k in range(jobs)]
        with concurrent.futures.ThreadPoolExecutor(jobs) as pool:
            # Dealt like cards, so slow neighbours in a suite are spread
            for each in [pool.submit(draw, tests[k::jobs], share, args, launch) for k, share in enumerate(shares)]:
                each.result()
        with open(out / "results.tsv", "w", encoding="utf-8") as merged:
            for share in shares:
                merged.write((share / "results.tsv").read_text(encoding="utf-8"))
                for picture in share.glob("t*.png"):
                    shutil.move(str(picture), out / picture.name)

    counts = collections.Counter(verdicts(out / "results.tsv").values())
    print(f"{sum(counts.values())} tests: " + ", ".join(f"{n} {s}" for s, n in counts.most_common()))


if __name__ == "__main__":
    main()
