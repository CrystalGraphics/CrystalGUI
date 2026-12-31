"""Run test classes with javac and JUnit, without waiting on Gradle.

    python -I tools/quicktest/qt.py DesktopTaskbarTest
    python -I tools/quicktest/qt.py com.crystalgui.style.StyleGovernanceTest DesktopTaskbarTest

Covers core/src/test, core/src/headlessTest and language/src/test. Gradle is asked for the classpath the first
time and after a build file changes. Each run compiles the sources newer than Gradle's classes, in every module on
the classpath, into a folder of its own; Gradle's output is never written. What Gradle builds is read from a copy in
build/quicktest/m, so a build running beside a test cannot take classes from under it. A test file that does not
compile is left out unless it was asked for. The last line is always qt: PASSED or qt: FAILED.

Use Gradle instead for trackedTest, for apiDump and the other checks, and after deleting or renaming a class.
"""
import contextlib
import difflib
import glob
import hashlib
import os
import re
import shutil
import subprocess
import sys
import tempfile
import time

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
CACHE = os.path.join(ROOT, "build", "quicktest")
MIRROR = os.path.join(CACHE, "m")
SETS = [("core", "test"), ("core", "headlessTest"), ("language", "test")]
BUILD_FILES = ["*.kts", "gradle.properties", "gradle/*", "core/*.kts", "language/*.kts", "taffy/*.kts",
               "CrystalGraphics/*.kts", "CrystalGraphics/gradle/*", "CrystalGraphics/*/*.kts",
               "CrystalGraphics/natives/*/*.kts"]


def gradle(*tasks):
    wrapper = os.path.join(ROOT, "gradlew.bat" if os.name == "nt" else "gradlew")
    init = os.path.join(HERE, "classpath.gradle")
    code = subprocess.call([wrapper, *tasks, "--init-script", init, "-Dqt.root=" + ROOT,
                            "--no-configuration-cache", "-q"], cwd=ROOT)
    if code:
        sys.exit(code)


def read_config(module, source_set):
    path = os.path.join(CACHE, "%s-%s.txt" % (module, source_set))
    changed = max(os.path.getmtime(f) for p in BUILD_FILES for f in glob.glob(os.path.join(ROOT, p))
                  if os.path.isfile(f))
    if not os.path.exists(path) or os.path.getmtime(path) < changed:
        print("asking Gradle for the classpath ...", flush=True)
        gradle("printQtCp")
    cfg = {"JVM": [], "ARG": []}
    with open(path, encoding="utf-8") as f:
        for line in f:
            key, _, value = line.rstrip("\r\n").partition("=")
            if key in ("JVM", "ARG"):
                cfg[key].append(value)
            else:
                cfg[key] = value.split(os.pathsep) if key in ("CP", "COMPILECP") else value
    for deps in glob.glob(os.path.join(CACHE, "deps-*.txt")):
        with open(deps, encoding="utf-8") as f:
            cfg["COMPILECP"] += [e for e in f.read().splitlines() if e and e not in cfg["COMPILECP"]]
    return cfg


def modules_of(cfg):
    """The modules built in this repository that the test runs against."""
    found = []
    for entry in cfg["CP"] + cfg["COMPILECP"]:
        entry = os.path.normpath(entry)
        if entry.startswith(ROOT + os.sep) and os.sep + "build" + os.sep in entry:
            module = entry.split(os.sep + "build" + os.sep)[0]
            if module not in found:
                found.append(module)
    return found


def listing(folder):
    """{path under folder: (when written, size)} of every file in it."""
    found, todo = {}, [""]
    while todo:
        under = todo.pop()
        try:
            with os.scandir(os.path.join(folder, under)) as entries:
                for entry in entries:
                    path = os.path.join(under, entry.name)
                    if entry.is_dir():
                        todo.append(path)
                    elif not entry.name.endswith(".part"):
                        stat = entry.stat()
                        found[path] = (stat.st_mtime_ns, stat.st_size)
        except OSError:
            pass  # deleted as it was read
    return found


def copy_whole(source, target):
    """Copies a file nothing is writing, in one step; False where it could not."""
    part = "%s.%d.part" % (target, os.getpid())
    try:
        os.makedirs(os.path.dirname(target), exist_ok=True)
        before = os.stat(source)
        shutil.copy2(source, part)
        after = os.stat(source)
        if (before.st_mtime_ns, before.st_size) != (after.st_mtime_ns, after.st_size):
            raise OSError("still being written")
        os.replace(part, target)
        return True
    except OSError:
        with contextlib.suppress(OSError):
            os.remove(part)
        return False


def has_source(folder, path):
    """Whether what a missing file was built from is still there: then a build is remaking it, and the copy stays."""
    built = re.match(r"(.*)[\\/]build[\\/]classes[\\/]java[\\/](\w+)$", folder)
    if not built or not path.endswith(".class"):
        return True
    outer = path[:-6].split("$")[0] + ".java"
    return os.path.exists(os.path.join(built.group(1), "src", built.group(2), "java", outer))


def mirror(folder, copy):
    now, had = listing(folder), listing(copy)
    for path, stamp in now.items():
        # An empty class file is one half made
        if had.get(path) != stamp and (stamp[1] or not path.endswith(".class")):
            copy_whole(os.path.join(folder, path), os.path.join(copy, path))
    for path in had.keys() - now.keys():
        if not has_source(folder, path):
            with contextlib.suppress(OSError):
                os.remove(os.path.join(copy, path))
    return copy


def jar_copy(jar, key):
    """A copy named for what it holds, so one a running test has open is never written over."""
    with contextlib.suppress(OSError):
        stat = os.stat(jar)
        copy = os.path.join(MIRROR, "%s-%d-%d.jar" % (key, stat.st_mtime_ns, stat.st_size))
        if os.path.exists(copy) or stat.st_size and copy_whole(jar, copy):
            for old in glob.glob(os.path.join(glob.escape(MIRROR), key + "-*.jar")):
                if old != copy and time.time() - os.path.getmtime(old) > 86400:
                    with contextlib.suppress(OSError):
                        os.remove(old)
            return copy
    earlier = sorted(glob.glob(os.path.join(glob.escape(MIRROR), key + "-*.jar")), key=os.path.getmtime)
    return earlier[-1] if earlier else jar


class Snapshot:
    """Where each thing a build writes is read from: a copy of it."""

    def __init__(self):
        self.known = {}

    def of(self, entry):
        path = os.path.normpath(entry)
        if not (path.startswith(ROOT + os.sep) and os.sep + "build" + os.sep in path):
            return entry
        if path not in self.known:
            key = hashlib.sha1(path.encode()).hexdigest()[:10]
            self.known[path] = (jar_copy(path, key) if path.endswith(".jar")
                                else mirror(path, os.path.join(MIRROR, key)))
        return self.known[path]


class Sources:
    def __init__(self, modules, test_module, test_set, snapshot):
        self.roots = []  # (source folder, the copy of Gradle's class folder for it, module)
        for module in modules:
            for source_set in ["main"] + ([test_set] if module == test_module else []):
                self.roots.append((os.path.join(module, "src", source_set, "java"),
                                   snapshot.of(os.path.join(module, "build", "classes", "java", source_set)), module))
        self.files = {}  # source file -> (class name, its class folder)
        for root, classes, _ in self.roots:
            for folder, _, names in os.walk(root):
                for name in names:
                    if name.endswith(".java") and name not in ("package-info.java", "module-info.java"):
                        path = os.path.join(folder, name)
                        self.files[path] = (os.path.relpath(path, root)[:-5].replace(os.sep, "."), classes)

    def stale(self):
        for path, (name, classes) in self.files.items():
            built = os.path.join(classes, name.replace(".", os.sep) + ".class")
            if not os.path.exists(built) or os.path.getmtime(path) > os.path.getmtime(built):
                yield path

    def mentioning(self, simple_names):
        word = re.compile(r"\b(%s)\b" % "|".join(map(re.escape, simple_names)))
        for path in self.files:
            with open(path, encoding="utf-8", errors="replace") as f:
                if word.search(f.read()):
                    yield path


def argfile(folder, name, args):
    path = os.path.join(folder, name)
    with open(path, "w", encoding="utf-8") as f:
        for a in args:
            f.write('"' + a.replace("\\", "/").replace('"', '\\"') + '"\n')
    return "@" + path


def signatures(java, folder, names):
    """What other files can see of each class, or {} for a class with no file there."""
    result = {}
    javap = os.path.join(os.path.dirname(java), "javap")
    for name in names:
        base = os.path.join(folder, name.replace(".", os.sep))
        files = [base + ".class"] + sorted(f for f in glob.glob(glob.escape(base) + "$*.class")
                                           if not re.search(r"\$\d", f))
        files = [f for f in files if os.path.exists(f)]
        if files:
            result[name] = subprocess.run([javap, "-package", "-constants", *files], capture_output=True,
                                          text=True).stdout
    return result


def compile_stale(cfg, sources, front, out, work, test_module, tests, wanted):
    """Compiles the edited files, then the files that use any class whose signatures changed."""
    javac = os.path.join(os.path.dirname(cfg["JAVA"]), "javac")
    todo = set(sources.stale())
    left_out = []  # modules that will not compile, run from Gradle's last build of them
    while todo:
        shutil.rmtree(out, ignore_errors=True)
        os.makedirs(out)
        classpath = [out] + [c for _, c, _ in sources.roots] + front + cfg["COMPILECP"]
        done = subprocess.run([javac, argfile(work, "javac.args", cfg["ARG"] + [
            "-d", out, "-cp", os.pathsep.join(classpath), "-processorpath", cfg["APT"], "-implicit:none",
            "-encoding", "UTF-8", "-nowarn", *sorted(todo)])], capture_output=True, text=True)
        if done.returncode:
            broken = {os.path.normpath(p) for p in re.findall(r"^(.+?\.java):\d+: error", done.stderr, re.M)}
            # Nor should somebody's half-written test stop another
            unasked = {p for p in broken if p.startswith(tests + os.sep) and p not in wanted} & todo
            if unasked:
                todo -= unasked
                print("left out, does not compile: %s" % ", ".join(sorted(map(os.path.basename, unasked))), flush=True)
                continue
            # Another session's half-written module should not stop a test that does not live in it
            failed = {path.split(os.sep + "src" + os.sep)[0] for path in broken}
            if not failed or test_module in failed:
                sys.stderr.write(done.stderr)
                print("qt: FAILED, it does not compile", flush=True)
                sys.exit(done.returncode)
            left_out += failed
            todo = {p for p in todo if not any(p.startswith(m + os.sep) for m in left_out)}
            for module in sorted(failed):
                print("%s does not compile: running its last build" % os.path.relpath(module, ROOT), flush=True)
            continue
        sys.stderr.write(done.stderr)
        changed = set()
        for path in todo:
            name, classes = sources.files[path]
            old = signatures(cfg["JAVA"], classes, [name])
            if old and old != signatures(cfg["JAVA"], out, [name]):
                changed.add(name.rsplit(".", 1)[-1])
        more = set(sources.mentioning(changed)) - todo if changed else set()
        more = {p for p in more if not any(p.startswith(m + os.sep) for m in left_out)}
        if not more:
            break
        print("signatures changed in %s: compiling %d files that use them"
              % (", ".join(sorted(changed)), len(more)), flush=True)
        todo |= more
    return len(todo)


def run(module, source_set, classes):
    cfg = read_config(module, source_set)
    if any(not os.path.exists(os.path.join(ROOT, m, "build", "classes", "java", "main"))
           for m in modules_of(cfg)):
        print("building once with Gradle ...", flush=True)
        gradle(":%s:%sClasses" % (module, source_set))
    modules = modules_of(cfg)
    test_module = os.path.join(ROOT, module)
    start = time.time()
    os.makedirs(MIRROR, exist_ok=True)
    snapshot = Snapshot()
    sources = Sources(modules, test_module, source_set, snapshot)
    for key in ("CP", "COMPILECP"):
        cfg[key] = [snapshot.of(entry) for entry in cfg[key]]
    # Everything is compiled against, but only what Gradle's test runs with is run with: another module's services
    # would load into it
    running = modules_of({"CP": read_config(module, source_set)["CP"], "COMPILECP": []})
    # Source resources ahead of the built ones, so an edited stylesheet is read as it is on disk
    front = [os.path.join(test_module, "src", source_set, "resources")]
    front += [os.path.join(m, "src", "main", "resources") for m in running]

    work = tempfile.mkdtemp(prefix="run-", dir=CACHE)
    try:
        out = os.path.join(work, "classes")
        os.makedirs(out)
        tests = os.path.join(test_module, "src", source_set, "java")
        wanted = {os.path.join(tests, name.replace(".", os.sep) + ".java") for name in classes}
        count = compile_stale(cfg, sources, front, out, work, test_module, tests, wanted)
        compiled = time.time()
        print("compiled %d files in %.1fs" % (count, compiled - start), flush=True)

        built = [c for _, c, m in sources.roots if m in running]
        classpath = [out] + front + built + cfg["CP"]
        process = subprocess.Popen(
            [cfg["JAVA"], argfile(work, "java.args", cfg["JVM"] + [
                "-cp", os.pathsep.join(classpath), "org.junit.runner.JUnitCore", *classes])],
            cwd=cfg["DIR"], stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
        for line in process.stdout:
            if b"[crystalgraphics] platform service" not in line:
                sys.stdout.buffer.write(line)
        sys.stdout.flush()
        code = process.wait()
        print("%s %s: tests %.1fs, total %.1fs" % (module, source_set, time.time() - compiled, time.time() - start))
        return code
    finally:
        shutil.rmtree(work, ignore_errors=True)


def find(test):
    """(module, source set, full class name) of a test given by its simple or full name."""
    tail = test.replace(".", os.sep) + ".java"
    matches, every = [], []
    for module, source_set in SETS:
        root = os.path.join(ROOT, module, "src", source_set, "java")
        for folder, _, names in os.walk(root):
            for name in names:
                path = os.path.join(folder, name)
                every.append(name[:-5])
                if path == os.path.join(root, tail) or path.endswith(os.sep + tail):
                    matches.append((module, source_set, os.path.relpath(path, root)[:-5].replace(os.sep, ".")))
    if len(matches) != 1:
        close = difflib.get_close_matches(test.rsplit(".", 1)[-1], [n for n in every if n.endswith("Test")], 3)
        sys.exit("%s: %s" % (test, "no such test class" + (", close: " + ", ".join(close) if close else "") if not matches
                             else "give the full name: " + ", ".join(m[2] for m in matches)))
    return matches[0]


def main():
    if len(sys.argv) < 2:
        sys.exit(__doc__)
    groups = {}
    for test in sys.argv[1:]:
        module, source_set, name = find(test)
        groups.setdefault((module, source_set), []).append(name)
    codes = [run(module, source_set, names) for (module, source_set), names in groups.items()]
    print("qt: %s" % ("FAILED" if any(codes) else "PASSED"))
    sys.exit(max(codes))


if __name__ == "__main__":
    main()
