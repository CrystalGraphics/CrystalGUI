"""Whether a game left open can take the next picture, or what it has to do first.

A game reads its Java and engine resources once, when it starts; the studio's own `assets/` it can read again. So between
two takes, a change to code or an engine resource needs a new game, and a change to `assets/` only needs those files sent
over and read again. Nothing that changed is ever left out: a stamp that's missing, or can't be read, counts as changed.

    stamp = take(root, assets)             # when the game opens
    what = compare(stamp, take(root, assets))   # before the next take: "same", "restart" or "reload"
"""
import json
import os
from pathlib import Path

# Everything a game is built from, relative to the repository: folders and build scripts. Never a folder a run writes into
# (caches, output). Pages, scenes and pictures aren't: each job brings its own
CODE = ["core/src/main", "harness-scenes/src", "harness-scenes/build.gradle.kts", "gl-debug-harness/src",
        "gl-debug-harness/build.gradle.kts", "taffy/src", "language/src/main",
        "CrystalGraphics/core/src/main", "CrystalGraphics/platform/src/main", "CrystalGraphics/runtime/lwjgl", "examples"]
SKIP = {"build", ".gradle", ".git", "node_modules", "out", ".idea", "run", "runs", "harness-output", "__pycache__"}


def files(folder):
    """{path relative to the folder: [size, modified]} for every file under it, or for the one file."""
    found = {}
    if Path(folder).is_file():
        info = Path(folder).stat()
        return {Path(folder).name: [info.st_size, info.st_mtime_ns]}
    for place, folders, names in os.walk(folder):
        folders[:] = [each for each in folders if each not in SKIP]
        for name in names:
            path = Path(place) / name
            try:
                info = path.stat()
            except OSError:
                continue
            found[path.relative_to(folder).as_posix()] = [info.st_size, info.st_mtime_ns]
    return found


def take(root, assets):
    """What the game was made from now: its code and engine resources, and the studio's assets file by file."""
    code = {}
    for folder in CODE:
        for name, stat in files(Path(root) / folder).items():
            code[folder if (Path(root) / folder).is_file() else f"{folder}/{name}"] = stat
    return {"code": code, "assets": files(assets)}


def compare(old, new):
    """`("same", [])`, `("restart", [files that changed])`, or `("reload", [assets/ paths, deleted ones too])`.

    A new game for anything outside `assets/`, since only that is read again. Paths are as the game's reloader names
    them: "assets/mymod/materials/x.yaml", from the studio's folder."""
    if not old or "code" not in old or "assets" not in old:
        return "restart", ["no record of what the game was made from"]
    moved = sorted(name for name in old["code"].keys() | new["code"].keys() if old["code"].get(name) != new["code"].get(name))
    if moved:
        return "restart", moved
    changed = sorted(name for name in old["assets"].keys() | new["assets"].keys()
                     if old["assets"].get(name) != new["assets"].get(name))
    return ("reload", [f"assets/{name}" for name in changed]) if changed else ("same", [])


def save(path, stamp):
    Path(path).write_text(json.dumps(stamp), encoding="utf-8")


def load(path):
    try:
        return json.loads(Path(path).read_text(encoding="utf-8"))
    except (OSError, ValueError):
        return None
