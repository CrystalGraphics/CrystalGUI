"""Lists what the engine refuses of our own stylesheets now and took before: stricter reading drops a declaration silently.

    python -I -X utf8 tools/conformance/own-css.py <CrystalGUI commit> <CrystalGraphics commit> [more folders]

The two commits are the "before". It reads every .css file, the css blocks of the docs, the studio's page lists and the
css text blocks in the harness's and examples' Java, plus any folder named, such as a mod's. Run it from the worktree.
It needs nothing built but the font bindings' jar, and takes a few minutes. It ends non-zero if anything was lost.
"""
import io
import re
import shutil
import subprocess
import sys
import tarfile
import tomllib
from pathlib import Path

ROOT = Path.cwd()
WORK = ROOT / "build/own-css"
RHI = ROOT.parent / "rhi"
CACHE = Path("X:/projects/.gradle/caches/modules-2/files-2.1")
MODULES = ["CrystalGraphics/platform", "CrystalGraphics/core", "taffy", "core"]
LIBRARIES = """org.apache.logging.log4j/log4j-core org.apache.logging.log4j/log4j-api com.google.code.gson/gson commons-io/commons-io
 org.joml/joml org.yaml/snakeyaml com.mojang/brigadier de.javagl/obj de.javagl/jgltf-model org.ow2.asm/asm org.projectlombok/lombok
 com.google.code.findbugs/jsr305 org.jetbrains/annotations com.github.bsideup.jabel/jabel-javac-plugin
 xyz.wagyourtail.jvmdowngrader/jvmdowngrader-java-api org.hotswapagent/hotswap-agent-core org.lwjgl.lwjgl/lwjgl/2.9.4*""".split()


def jars():
    out = []
    for name in LIBRARIES:
        versioned = name if name.count("/") == 2 else name + "/*"
        found = sorted(f for f in CACHE.glob(versioned + "/*/*.jar") if not re.search(r"-(sources|javadoc)\.jar$", f.name))
        if not found:
            sys.exit(name + " isn't in Gradle's cache")
        out.append(found[-1])
    for base in (ROOT, RHI):
        for jar in (base / "CrystalGraphics/freetype-msdfgen-harfbuzz-bindings/build/libs").glob("*-0.0.1.jar"):
            return [*out, jar]
    sys.exit("no jar of the font bindings: Gradle has to build it once")


def tool(name):
    found = sorted(Path("X:/projects/.gradle/jdks").glob(f"*-25-*/bin/{name}.exe"))
    return str(found[-1]) if found else name


def export(repo, commit, paths, into):
    archive = subprocess.run(["git", "-C", str(repo), "archive", commit, *paths], capture_output=True, check=True).stdout
    with tarfile.open(fileobj=io.BytesIO(archive)) as tar:
        tar.extractall(into, filter="data")


def build(source, out, classpath, extra=()):
    files = [f for module in MODULES for f in (source.get(module, ROOT / module) / "src/main/java").rglob("*.java")]
    listed = out.with_suffix(".txt")
    lombok = next(j for j in classpath if j.name.startswith("lombok"))
    options = ["-d", out, "-cp", ";".join(map(str, classpath)), "-processorpath", lombok, "-encoding", "UTF-8", "-nowarn",
               "-proc:full", "-implicit:none"]
    listed.write_text("\n".join('"' + str(o).replace("\\", "/") + '"' for o in [*options, *files, *extra]), "utf-8")
    if subprocess.run([tool("javac"), "-J-Xmx2g", "@" + str(listed)]).returncode:
        sys.exit("it doesn't compile: " + out.name)


def texts(value):
    if isinstance(value, str):
        yield value
    elif isinstance(value, dict):
        for each in value.values():
            yield from texts(each)
    elif isinstance(value, list):
        for each in value:
            yield from texts(each)


def sheets(folders):
    """(where it came from, its css) for everything that is a stylesheet or part of one."""
    skip = {"build", ".git", ".gradle", "node_modules", "out", "bin"}
    bases = [ROOT / each for each in ("core/src/main", "language/src", "harness-scenes/src", "docs", "tools/studio", "runtime/mc")]
    for base in bases + [Path(each) for each in folders]:
        for file in sorted(base.rglob("*")):
            if file.suffix not in (".css", ".md", ".toml", ".java") or skip & set(file.parts) or not file.is_file():
                continue
            text = file.read_text("utf-8", errors="replace")
            if file.suffix == ".css":
                found = [text]
            elif file.suffix == ".md":
                found = re.findall(r"^[ \t]*```css[^\n]*\n(.*?)^[ \t]*```", text, re.M | re.S)
            elif file.suffix == ".toml":
                try:
                    found = [t for t in texts(tomllib.loads(text)) if "{" in t and ":" in t]
                except tomllib.TOMLDecodeError:
                    found = []
            else:
                found = [t for t in re.findall(r'"""\n(.*?)"""', text, re.S) if re.search(r"\{[^}]*[a-z-]+\s*:[^}]*;", t)]
            for n, css in enumerate(found):
                yield f"{file} #{n}", css if "{" in css else "* {\n" + css + "\n}"


def refused(classes, listed, classpath):
    resources = [ROOT / m / "src/main/resources" for m in MODULES]
    resources += [ROOT / m / "build/resources/main" for m in MODULES]
    run = subprocess.run([tool("java"), "-Xmx2g", "-Dorg.apache.logging.log4j.level=WARN", "-Dlog4j2.level=WARN",
                          "-Dcrystalgui.download.remote=false", "-Dcrystalgui.font.systemFonts=false",
                          f"-Dcrystalgraphics.cache.dir={WORK / 'cache'}", "-cp",
                          ";".join(map(str, [classes, *resources, *classpath])), "OwnCss", str(listed)],
                         capture_output=True, text=True, encoding="utf-8", errors="replace")
    if run.returncode:
        sys.exit(run.stdout[-3000:] + run.stderr[-3000:])
    found, sheet = {}, None
    for line in run.stdout.splitlines():
        if line.startswith("@@ "):
            sheet = line[3:]
        elif sheet and not re.match(r"[A-Z][a-z]{2} \d\d, \d{4} |SEVERE|WARNING", line):
            # The time and the thread differ between runs
            line = re.sub(r"^\d\d:\d\d:\d\d\.\d+ \[[^\]]*\] \w+ +\S+ - ", "", line)
            found.setdefault(sheet, []).append(line)
    return found


def main():
    if len(sys.argv) < 3:
        sys.exit(__doc__)
    before, graphics, folders = sys.argv[1], sys.argv[2], sys.argv[3:]
    shutil.rmtree(WORK, ignore_errors=True)
    (WORK / "sheets").mkdir(parents=True)
    classpath = jars()
    export(ROOT, before, ["core/src/main/java"], WORK / "old")
    export(ROOT / "CrystalGraphics", graphics, ["core/src/main/java", "platform/src/main/java"], WORK / "old/CrystalGraphics")
    old = {m: WORK / "old" / m for m in MODULES if m != "taffy"}
    program = [ROOT / "tools/conformance/OwnCss.java"]
    build(old, WORK / "before", classpath, program)
    build({}, WORK / "after", classpath, program)

    origin, files = {}, []
    for n, (where, css) in enumerate(sheets(folders)):
        file = WORK / "sheets" / f"{n}.css"
        file.write_text(css, "utf-8")
        origin[file.name] = where
        files.append(str(file))
    listed = WORK / "sheets.txt"
    listed.write_text("\n".join(files), "utf-8")
    was, now = refused(WORK / "before", listed, classpath), refused(WORK / "after", listed, classpath)

    lost = 0
    for sheet, lines in now.items():
        earlier = list(was.get(sheet, []))
        new = [line for line in lines if not (line in earlier and not earlier.remove(line))]
        if new:
            lost += len(new)
            print(origin[sheet])
            for line in new:
                print("    " + line)
    print(f"{len(files):,} stylesheets, {sum(map(len, was.values())):,} refusals before, "
          f"{sum(map(len, now.values())):,} now, {lost:,} of them new")
    sys.exit(lost > 0)


if __name__ == "__main__":
    main()
