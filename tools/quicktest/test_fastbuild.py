"""fastbuild.py on a project of two modules made in a temporary folder, so no edit or compile error touches the tree.

    python -I tools/quicktest/test_fastbuild.py

Run after changing fastbuild.py or the parts of qt.py it shares.
"""
import json
import os
import shutil
import subprocess
import sys
import tempfile
import time

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

import fastbuild  # noqa: E402
import qt  # noqa: E402

LAUNCH = os.path.join(qt.ROOT, "build", "harness-launch.json")


def main():
    with open(LAUNCH, encoding="utf-8") as f:
        java = json.load(f)["java"]
    top = tempfile.mkdtemp(prefix="fastbuild-")
    fastbuild.ROOT = qt.ROOT = top
    fastbuild.FAST = os.path.join(top, "build", "fast")
    fastbuild.RECORDS = os.path.join(top, "records")
    os.makedirs(fastbuild.FAST)

    def path(module, name):
        return os.path.join(top, module, "src", "main", "java", "p", name + ".java")

    def write(module, name, text):
        os.makedirs(os.path.dirname(path(module, name)), exist_ok=True)
        with open(path(module, name), "w", encoding="utf-8") as f:
            f.write("package p;\n" + text + "\n")

    # "core" is a guarded name, so the import check applies to it
    loaded = []
    for name in ("core", "app"):
        folder = os.path.join(top, name)
        classes = os.path.join(folder, "build", "classes", "java", "main")
        os.makedirs(classes)
        os.makedirs(os.path.join(folder, "src", "main", "java"))
        loaded.append({"key": name, "dir": folder, "sources": [os.path.join(folder, "src", "main", "java")],
                       "resources": [], "classes": classes, "jar": None, "classpath": [], "apt": [], "args": []})
    for module in loaded:
        module["entry"] = module["classes"]

    write("core", "Base", "public class Base { public static final int N = 1; public int one() { return 1; } }")
    write("app", "User", "public class User { int use(Base b) { return b.one() + Base.N; } }")
    write("app", "Other", "public class Other {}")
    # What Gradle would have left
    javac = os.path.join(os.path.dirname(java), "javac")
    subprocess.run([javac, "-d", loaded[0]["classes"], path("core", "Base")], check=True)
    subprocess.run([javac, "-d", loaded[1]["classes"], "-cp", loaded[0]["classes"], path("app", "User"),
                    path("app", "Other")], check=True)

    failures = []

    def built(module, name):
        return os.path.join(fastbuild.FAST, module, "p", name + ".class")

    def case(what, expected):
        """Compiles, and checks the number of files compiled, or that it fails."""
        time.sleep(0.05)
        try:
            got = fastbuild.compile_changed(java, loaded)
        except fastbuild.Failed as failed:
            got = "failed"
        ok = got == expected
        print("%-4s %s: %s" % ("ok" if ok else "FAIL", what, got))
        if not ok:
            failures.append(what)
        time.sleep(0.05)

    case("nothing changed", 0)
    write("core", "Base", "public class Base { public static final int N = 1; public int one() { return 2; } }")
    case("a method's body", 1)
    case("and nothing on the run after", 0)
    write("core", "Base", "public class Base { public static final int N = 2; public int one() { return 2; } }")
    case("a constant reaches its user", 2)
    write("core", "Base", "public class Base { public static final int N = 2; public long one() { return 2; } }")
    case("a signature its user no longer fits", "failed")
    case("and it still fails until fixed", "failed")
    write("app", "User", "public class User { long use(Base b) { return b.one() + Base.N; } }")
    case("fixed", 2)
    write("app", "Fresh", "public class Fresh { Base b = new Base(); }")
    case("a new file", 1)
    os.remove(path("core", "Base"))
    case("a deleted class that is still used", "failed")
    case("and it still fails on the next run", "failed")
    os.remove(path("app", "Fresh"))
    write("app", "User", "public class User {}")
    case("its users gone too", 1)
    if os.path.exists(built("core", "Base")):
        failures.append("the deleted class is still there")
    write("core", "Bad", "import org.lwjgl.Version;\npublic class Bad {}")
    case("a banned import in a guarded module", "failed")
    os.remove(path("core", "Bad"))
    write("app", "Other", "public class Other { void broken( }")
    case("a syntax error", "failed")
    write("app", "Other", "public class Other { class Inner {} }")
    case("and once fixed", 1)
    write("app", "Other", "public class Other {}")
    case("an inner class taken out", 1)
    if os.path.exists(built("app", "Other$Inner")):
        failures.append("the inner class is still there")

    # What a run gets ahead of the jar: what is newer than it
    jar = os.path.join(top, "app.jar")
    open(jar, "w").close()
    launch_file = os.path.join(top, "launch.json")
    open(launch_file, "w").close()
    time.sleep(0.05)
    write("app", "Other", "public class Other { int two; }")
    case("an edit after the jar", 1)
    os.makedirs(fastbuild.RECORDS)
    with open(os.path.join(fastbuild.RECORDS, "app.json"), "w", encoding="utf-8") as f:
        json.dump(dict(loaded[1], jar=jar), f)
    entries = fastbuild.ahead(launch_file, {"classpath": [jar]}, os.path.join(top, "run"))
    got = sorted(os.path.basename(p) for e in entries for p in qt.listing(e))
    ok = got == ["Other.class"]
    print("%-4s only what is newer than the jar goes ahead of it: %s" % ("ok" if ok else "FAIL", got))
    if not ok:
        failures.append("ahead")

    shutil.rmtree(top, ignore_errors=True)
    print("test_fastbuild: %s" % ("FAILED: " + "; ".join(failures) if failures else "PASSED"))
    sys.exit(bool(failures))


if __name__ == "__main__":
    main()
