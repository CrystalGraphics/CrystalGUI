"""Whether a game left open can take the next picture, or what it has to do first.

A game reads its Java and engine resources once, when it starts; the studio's own `assets/` it can read again. So between
two takes, a change to code or an engine resource needs a new game, and a change to `assets/` only needs those files sent
over and read again. Nothing that changed is ever left out: a stamp that's missing, or can't be read, counts as changed.

    stamp = take(root, assets)             # when the game opens
    what = compare(stamp, take(root, assets))   # before the next take: "same", "restart" or "reload"
"""
import json
import os
import re
from pathlib import Path

# Everything a game is built from, relative to the repository: folders and build scripts. Never a folder a run writes into
# (caches, output). Pages, scenes and pictures aren't: each job brings its own
CODE = ["core/src/main", "harness-scenes/src", "harness-scenes/build.gradle.kts", "gl-debug-harness/src",
        "gl-debug-harness/build.gradle.kts", "taffy/src", "language/src/main",
        "CrystalGraphics/core/src/main", "CrystalGraphics/platform/src/main", "CrystalGraphics/runtime/lwjgl", "docs/examples"]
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
            # Notes about the code, which no game is built from
            if name.endswith(".md"):
                continue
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


# An engine resource a game can read again, with its id
# Only what the reloader tracks: a `.shader`, `.compute` or `.glsl` (the files its compile read) and a material. A `.primitive` is
# not tracked, so a game that read an edited one shows the old shader until it restarts
ENGINE_RESOURCE = re.compile(r"^(?:.+/)?src/main/resources/assets/([^/]+)/((?:shaders/.+\.(?:shader|compute|glsl))|(?:materials/.+))$")


def engine_id(path):
    """The id the reloader knows an engine resource by ("crystalgraphics:shaders/ui/text.shader"), or None for code."""
    found = ENGINE_RESOURCE.match(path)
    return f"{found.group(1)}:{found.group(2)}" if found else None


def compare(old, new):
    """`("same", [])`, `("restart", [files that changed])`, or `("reload", [what to read again, deleted ones too])`.

    A new game for any code, since only resources are read again: the studio's `assets/`, named as the game's reloader
    names them ("assets/mymod/materials/x.yaml", from the studio's folder), and an engine shader or material, by its id
    ("crystalgraphics:shaders/ui/text.shader"). An edit of both sorts is a reload; one of any code is a restart."""
    if not old or "code" not in old or "assets" not in old:
        return "restart", ["no record of what the game was made from"]
    moved = sorted(name for name in old["code"].keys() | new["code"].keys() if old["code"].get(name) != new["code"].get(name))
    if moved and not all(engine_id(name) for name in moved):
        return "restart", [name for name in moved if not engine_id(name)]
    engine = [engine_id(name) for name in moved]
    changed = sorted(name for name in old["assets"].keys() | new["assets"].keys()
                     if old["assets"].get(name) != new["assets"].get(name))
    both = engine + [f"assets/{name}" for name in changed]
    return ("reload", both) if both else ("same", [])


def save(path, stamp):
    Path(path).write_text(json.dumps(stamp), encoding="utf-8")


def load(path):
    try:
        return json.loads(Path(path).read_text(encoding="utf-8"))
    except (OSError, ValueError):
        return None
