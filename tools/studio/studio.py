"""The docs' picture studio. One game takes every picture on a page, and this makes them and checks them.

    python tools/studio/studio.py take css/styling/frosted-glass   # every picture on a page
    python tools/studio/studio.py take css/styling/frosted-glass --only blur   # only some, by name
    python tools/studio/studio.py take css/core                    # every page in a folder, in one game
    python tools/studio/studio.py check                            # what's missing, out of date or damaged; no game
    python tools/studio/studio.py prove css/styling/frosted-glass  # what a page says, checked in the game
    python tools/studio/studio.py preview css/styling/frosted-glass   # the page as a reader sees it; no game
    python tools/studio/studio.py scene rotunda                    # a scene's own pictures, after changing it
    python tools/studio/studio.py start | stop | list   # the game opens by itself; start and stop are for by hand

`pages/<page>/` has everything a page's pictures and tests are made from. A game for one page has only that page's examples.
A game for several runs a renamed copy of each page's mods, so no page can change another's pictures. The game closes after
the last shot, unless it's given --close. A game is a server for takes: the first take opens it, every take after
that submits its job to it, and it closes itself after 30 minutes without one (15 for Minecraft, which holds more). Takes can run at once; each waits its turn.
It opens again by itself for another page, or when Java or an engine file it was made from has changed, and reads a changed
file of assets/ again. README.md says what a shot list can do.
"""
import argparse
import ctypes
import gzip
import hashlib
import itertools
import msvcrt
import json
import os
import re
import shutil
import subprocess
import sys
import time
import threading
import tomllib
from concurrent.futures import ThreadPoolExecutor
from ctypes import wintypes
from pathlib import Path
from types import SimpleNamespace

import numpy as np
from PIL import Image, ImageColor

import clips
import compose
import cursor
import engine_cursor
import keepopen
import planner
import preview
import prove
import raws
import scenes
from lesson import FENCE, DrawingLesson, EpisodeLesson, Guide, Lesson, PageError, SeriesLesson, quoted, read

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
# Each page has a folder: pictures.toml, its lock and proof.py
PAGES = HERE / "pages"
# What a stage's CSS can use, such as image("studio:textures/rotunda.png")
ASSETS = HERE / "assets"
# For built scenes: water that doesn't move, and a vignette that can't darken the screen
STILL = HERE / "still-pack"
NODE, GAME_DIR = "forge:1.20.1", "studio"
RUN = ROOT / "runtime/mc/modern/forge/versions/1.20.1/runs" / GAME_DIR
# Each backend has its own folder, so the harness and Minecraft can be open at once and a take goes to the one it needs
BASE = ROOT / "build/studio"
# The games this run has sent a job to: only those are its to close after it
USED = set()


class _Here(threading.local):
    """What a thread is doing: which game's folder it works in, and which log its shots' warnings are read from. A take
    plays the harness's games and Minecraft's at the same time, each in a thread of its own."""
    path = BASE / "harness"
    log = None


_HERE = _Here()


class _Work(os.PathLike):
    """The folder of the game this thread is working on: use it as a path."""

    def __fspath__(self):
        return str(_HERE.path)

    def __str__(self):
        return str(_HERE.path)

    def __truediv__(self, other):
        return _HERE.path / other

    def __getattr__(self, name):
        return getattr(_HERE.path, name)


WORK = _Work()


def use(backend):
    """Points every path below at `backend`'s game, for this thread: its inbox, outbox, ready file and logs."""
    _HERE.path = BASE / backend
SAID = re.compile(r"/(WARN|ERROR|FATAL)\] \[([^\]]*?)/?\]: (.*)")
# The harness writes the level alone. What it says about its own loading is no fault of a picture's
HARNESS_SAID = re.compile(r"^(WARN|ERROR|FATAL)\s+(?!\s|\[(?:studio|loading)\]|Sound )(.*)")
# A game from any launcher: only one may run while the build's own files are in use
GAMES = "devlaunch|KnotClient|GradleStart|NewLaunch|BootstrapLauncher|clientRunProgramArgs|FontDebugHarnessMain"
START_SECONDS, SHOT_SECONDS = 1200, 60
JOBS = itertools.count()
# Assets to read again, sent with the next job: what changed in `assets/` while a game was left open
RELOAD = {}


def reloads():
    """The assets this thread's game has to read again, sent with its next job."""
    return RELOAD.setdefault(_HERE.path.name, [])
# Minutes a game waits for its next job. Long when it's left open for more, so the next take finds it
KEPT = {"open": False, "close": False}
# Minutes a game waits for its next job before it closes itself: it is a server for takes, not a run. Minecraft holds a lot
# more memory than the harness, so it waits less
IDLE_MINUTES = {"harness": int(os.environ.get("STUDIO_IDLE_MINUTES", 30)),
                "minecraft": int(os.environ.get("STUDIO_IDLE_MINUTES", 30))}


class Submitting:
    """One script at a time starts the game, or finds it fit for its page, and puts its job in the inbox. A script that
    comes while another does it waits its turn; the game's own queue then plays the jobs in the order they arrived. It's a
    file lock the system drops if the script dies."""
    def __init__(self):
        self.file = None

    def acquire(self, backend):
        """The lock of `backend`'s game: a take for the other one doesn't wait for it."""
        lock = ROOT / f"build/studio-{backend}.lock"
        lock.parent.mkdir(parents=True, exist_ok=True)
        self.file = lock.open("a+b")
        waited = time.monotonic()
        while True:
            try:
                self.file.seek(0)
                msvcrt.locking(self.file.fileno(), msvcrt.LK_NBLCK, 1)
                return
            except OSError:
                if time.monotonic() - waited > 2 and waited:
                    print("another take is starting or sending its job: waiting for it")
                    waited = 0
                time.sleep(0.2)

    def release(self):
        if self.file is None:
            return
        self.file.seek(0)
        msvcrt.locking(self.file.fileno(), msvcrt.LK_UNLCK, 1)
        self.file.close()
        self.file = None




def stays(backend, keep_open):
    """Whether a game stays open after the last job, as a server for the next take, unless `--close`."""
    return keep_open or (backend in IDLE_MINUTES and not KEPT["close"])


def sender_lives(name):
    """Whether the script that sent this job still runs. Windows reuses process ids, so it has to have started before the
    job was sent, which the job's name says: `<time in ns>-<process id>-<count>`."""
    sent, pid = name.split("-")[:2]
    kernel = ctypes.WinDLL("kernel32", use_last_error=True)
    kernel.OpenProcess.restype = wintypes.HANDLE
    kernel.OpenProcess.argtypes = [wintypes.DWORD, wintypes.BOOL, wintypes.DWORD]
    kernel.GetProcessTimes.argtypes = [wintypes.HANDLE] + [ctypes.POINTER(wintypes.FILETIME)] * 4
    kernel.WaitForSingleObject.argtypes = [wintypes.HANDLE, wintypes.DWORD]
    kernel.CloseHandle.argtypes = [wintypes.HANDLE]
    process = kernel.OpenProcess(0x1000 | 0x100000, False, int(pid))    # its times, and waiting for it to end
    if not process:
        return ctypes.get_last_error() == 5    # access denied: there is one, and it can't be asked
    try:
        times = [wintypes.FILETIME() for _ in range(4)]
        if kernel.WaitForSingleObject(process, 0) == 0 or not kernel.GetProcessTimes(process, *map(ctypes.byref, times)):
            return False
        began = (times[0].dwHighDateTime << 32 | times[0].dwLowDateTime) * 100 - 11644473600 * 10**9    # since 1970
        return began <= int(sent)
    finally:
        kernel.CloseHandle(process)


def busy():
    """A job is waiting for the game, or being played, for a script that waits for it. One whose script has died is nobody's."""
    inbox, out = WORK / "inbox", WORK / "out"
    jobs = [each.stem for each in inbox.glob("*.json") if each.stem != "quit"] if inbox.is_dir() else []
    if out.is_dir():
        jobs += [each.name for each in out.iterdir() if each.is_dir() and not (each / "result.json").is_file()]
    return any(map(sender_lives, jobs))


# The log a shot's warnings are read from: the game's, or the harness run's
class _Log:
    def __getitem__(self, key):
        return _HERE.log

    def __setitem__(self, key, value):
        _HERE.log = value


LOG = _Log()
# The game's size, in its own pixels: the smallest desktop at scale 2, so it fits on most screens and nothing shrinks it
SCREEN = (2048, 1280)
# Where each scene's picture is: the whole screen as its world looks, laid behind the windows
PICTURES = HERE / "scenes"


def area(backend):
    """The pixels a backend's cards share. The harness draws into a target of any size; Minecraft's is its window's.
    STUDIO_AREA=2560x1440 overrides the harness's."""
    if backend == "minecraft":
        return SCREEN
    return tuple(int(each) for each in os.environ.get("STUDIO_AREA", "4096x4096").split("x"))


def listed_alone():
    """The shot ids `alone.txt` names: ones whose pixels follow where they are on the screen."""
    return {line.split()[0] for line in (HERE / "alone.txt").read_text(encoding="utf-8").splitlines()
            if line.strip() and not line.startswith("#")}


def most():
    """The cards a batch may hold, or None for as many as fit. STUDIO_MOST=1 takes every shot alone."""
    return int(os.environ["STUDIO_MOST"]) if os.environ.get("STUDIO_MOST") else None


class Trouble(Exception):
    """Said to whoever ran it, with no stack trace."""


class InUse(Trouble):
    """The game is open for another page, so it isn't this run's to close."""


# ── Shot lists ───────────────────────────────────────────────────────────────────────────────────────────────────────

class Page:
    """One page's shot list, and what each of its pictures needs taken."""

    def __init__(self, name):
        self.name = name
        self.file = PAGES / name / "pictures.toml"
        if not self.file.is_file():
            raise Trouble(f"there's no shot list at {self.file}")
        self.list = tomllib.loads(self.file.read_text(encoding="utf-8"))
        self.page = ROOT / self.list["page"]
        self.images = ROOT / self.list["images"]
        self.lock = self.file.with_suffix(".lock.json")
        self.text = self.page.read_text(encoding="utf-8").replace("\r\n", "\n")
        self.examples = self.list.get("examples", [])
        self.defaults = self.list.get("defaults", {})
        settings = self.list.get("lesson")
        self.lesson = (None if not settings else DrawingLesson(self.text, settings, ROOT) if "drawing" in settings
                       else SeriesLesson(self.text, settings, ROOT) if "mod" in settings
                       else EpisodeLesson(self.text, settings, ROOT) if "starter" in settings
                       else Lesson(self.text, settings))
        self.guide = Guide(self.text, self.list["guide"]) if "guide" in self.list else None
        # What stays the same in a comparison's panels, which readers need too
        self.setups = self.list.get("setups", {})
        self.pictures = []
        for picture in self.list.get("picture", []):
            if "like" in picture:
                same = {k: v for k, v in self.picture(picture["like"]).items() if k not in ("name", "panel")}
                picture = {**same, **{k: v for k, v in picture.items() if k != "like"}}
            self.pictures.append(picture)
        names = [picture["name"] for picture in self.pictures]
        twice = {name for name in names if names.count(name) > 1}
        if twice:
            raise Trouble(f"{self.file.name} names {', '.join(sorted(twice))} twice")

    def example(self):
        return ROOT / "docs/examples" / self.examples[0]

    def problems(self):
        found = self.lesson.problems(self.example()) if self.lesson else []
        if self.guide:
            found += self.guide.problems(ROOT / "docs/examples")
        blocks = [body for kind, body in FENCE.findall(self.text) if kind == "css"]
        found += [f"the page doesn't show the setup called {name}" for name, css in self.setups.items() if css not in blocks]
        return found

    def picture(self, name):
        for picture in self.pictures:
            if picture["name"] == name:
                return picture
        raise Trouble(f"{self.file.name} has no picture called {name}")

    def shots(self, picture):
        """The shots a picture is made from: one, or one for each panel of a comparison."""
        base = {k: v for k, v in {**self.defaults, **picture}.items() if k not in NOT_SHOT}
        if base.get("stage") is False:
            # An app's picture on a page whose others are stages: no stage, so the app opens
            base.pop("stage")
        if "of" in picture:
            return self.shots({**self.picture(picture["of"]), **{k: picture[k] for k in ("name", "crop", "around") if k in picture},
                               "measure": measured(picture)})
        panels = picture.get("panel") or [{}]
        out = []
        for i, panel in enumerate(panels):
            shot = {**base, **{k: v for k, v in panel.items() if k not in ("css", "label", "quoted", "section", "on", "first", "change", "also", "look", "rules")}}
            shot["id"] = "--".join([self.name.replace("/", "-"), picture["name"]] + ([str(i + 1)] if len(panels) > 1 else []))
            if os.environ.get("STUDIO_EVERY_FRAME") and "clip" in shot:
                # Every frame of a clip held to two matching reads, to compare with the quick way: what a clip is
                # unchanged by it (a page's inputs don't include this)
                shot["every_frame"] = True
            if shot.get("presents") == "screen":
                shot.pop("window", None)
            if shot.get("app") == "":
                # The desktop, with nothing open, or a stage on a page whose shots have an app: it keeps its window's size
                for key in ("app", "sheet") if "stage" in shot else ("app", "sheet", "window"):
                    shot.pop(key, None)
            if "moment" in picture:
                # A clip's second frame, which is always exactly this long after what starts it
                shot["clip"] = {"seconds": 2 * picture["moment"], "fps": 1 / picture["moment"], "start": picture["start"]}
            if "moments" in picture:
                # One clip, its frames a step apart, of which the picture shows the moments it names
                step = moment_step(picture)
                last = max(at for at, _ in picture["moments"])
                shot["clip"] = {"seconds": last + step, "fps": 1 / step, "start": picture["start"]}
            if "drawings" in shot:
                # Each of these svgs, as it is after a step: its file is beside the shot list
                drawn = [["drawing", on, read(self.file.parent / file)] for on, file in shot.pop("drawings").items()]
                shot["do"] = drawn + shot.get("do", [])
            css = self.css(picture, panel)
            sheet = "studio:stage" if "stage" in shot else shot.pop("sheet", None)
            shot.pop("sheet", None)
            if css is not None:
                if not sheet:
                    raise Trouble(f"{picture['name']} has CSS but no sheet to put it in")
                shot["sheets"] = {sheet: css}
            elif "stage" in shot:
                # Or the stage keeps the last shot's sheet
                shot["sheets"] = {sheet: ""}
            for other, given in {**self.defaults.get("also", {}), **picture.get("also", {}), **panel.get("also", {})}.items():
                # Another stylesheet, such as one a class brings, or a stage's scoped one
                shot.setdefault("sheets", {})[other] = also_css(picture["name"], given)
            if "stage" in shot:
                shot["stage"] = stage(shot["stage"])
                shot.pop("app", None)
            if measured(picture):
                shot["measure"] = measured(picture)
            out.append(shot)
        return out

    def css(self, picture, panel):
        picture = {**self.defaults, **picture}
        css = None
        step = panel.get("step", picture.get("step"))
        if step is not None:
            css = self.lesson.css(step, picture.get("before_deleting", False))
        if "css_file" in picture:
            files = picture["css_file"]
            css = "\n".join(read(ROOT / file) for file in ([files] if isinstance(files, str) else files))
        section = {**picture, **panel}.get("section")
        if section is not None:
            css = self.guide.css(section)
        if picture.get("answer"):
            css = self.lesson.answer("" if picture["answer"] is True else picture["answer"])
        if "css" in picture:
            css = picture["css"]
        # A panel can name its own setup, such as the picture it shows
        setup = panel.get("setup", picture.get("setup"))
        if setup:
            css = (css or "") + "\n" + self.setups[setup]
        for old, new in picture.get("change", []) + panel.get("change", []):
            if (css or "").count(old) != 1:
                raise Trouble(f"{picture['name']} changes {old!r}, which is in its CSS {(css or '').count(old)} times, not once")
            css = css.replace(old, new)
        if picture.get("rules"):
            # Whole rules for every panel, before each one's own
            css = (css or "") + "\n" + picture["rules"].strip() + "\n"
        if "first" in panel:
            # Another stylesheet listed before this one, such as a shared one: its rules lose any tie with the picture's
            css = panel["first"].strip() + "\n\n" + (css or "")
        if "rules" in panel:
            # Whole rules of the panel's own, at-rules too, after the picture's: they win its ties, and are its label
            css = (css or "") + "\n" + panel["rules"].strip() + "\n"
        if "css" in panel or "quoted" in panel:
            # The label is the CSS, exactly: one rule for the element the comparison is about. Quoted CSS is too long for one.
            # A named look's label is its name, and the page shows its CSS under the picture
            if "label" in panel and "css" in panel:
                raise Trouble(f"a panel of {picture['name']} has CSS and a label: the CSS is its label")
            own = quoted(self.text, panel["quoted"]) if "quoted" in panel else panel["css"]
            lines = "\n".join(f"    {line.strip()}" for line in own.strip().split("\n"))
            # A panel with its own `on` compares selectors with the same CSS, such as the test rule's red lines
            css = (css or "") + f"\n{panel.get('on', picture.get('on'))} {{\n{lines}\n}}\n"
        return css

    def saved_as(self, picture):
        """The name of a picture's file."""
        return picture["name"] + clips.ending({**self.defaults, **picture})

    def inputs(self, picture):
        """A hash of everything that decides how a picture looks: what makes it out of date."""
        # Not lesson.py, scenes.toml or scenes/: the CSS is in the shots, and the page's own scene is hashed with them
        files, shots = [HERE / "game-options.txt"], json.dumps(self.shots(picture))
        files += assets_in(shots)
        if "blocks" in scene(self.list):
            files += [p for p in STILL.rglob("*") if p.is_file()]
        own = (self.lesson or self.guide).settings["sheet"] if self.lesson or self.guide else ""
        for example in self.examples:
            # The page's own sheet is in the shot, so the example's copy doesn't decide how it looks
            files += [p for p in (ROOT / "docs/examples" / example / "src/main").rglob("*")
                      if p.is_file() and not (own and p.as_posix().endswith(own))]
        digest = hashlib.sha256(json.dumps([self.shots(picture), picture, scene(self.list)], sort_keys=True).encode())
        # Only the parts of compose.py that make this kind of picture, so changing a map's badges leaves the rest alone
        digest.update(composing({**self.defaults, **picture}).encode())
        for file in sorted(files):
            digest.update(file.relative_to(ROOT).as_posix().encode())
            digest.update(file.read_bytes().replace(b"\r\n", b"\n"))
        return digest.hexdigest()[:16]


def assets_in(text):
    """The files in assets/ that `text` names: a picture by its path, or a sprite sheet or an icon by its name. A sheet's
    own picture too, and an icon's dark version."""
    named = {}
    for file in ASSETS.rglob("*"):
        space, *path = file.relative_to(ASSETS).parts
        if file.is_file() and path:
            name = "/".join(path) if path[0] == "textures" else "/".join(path[2:]).rsplit(".", 1)[0].removesuffix("_dark")
            named[file] = f"{space}:{name}"
    found, more = [], True
    while more:
        more = [file for file, name in named.items() if file not in found and re.search(re.escape(name) + r"(?![\w/.-])", text)]
        found += more
        text = " ".join(file.read_text(encoding="utf-8") for file in more if file.suffix == ".json")
    return found


NOT_SHOT = {"name", "panel", "css", "css_file", "step", "answer", "on", "columns", "outline", "numbered", "four_parts", "same_as", "of", "measure",
            "moment", "start", "change", "section", "setup", "zoom", "cursor", "cursor_size", "label_size", "wrap", "list_columns", "label_rule", "moments", "also", "before_deleting",
            "edges", "lossy", "lossless", "quality", "webp", "narrow", "identical", "rules", "fade"}


def measured(picture):
    """What a picture's labels point at."""
    wanted = list(picture.get("measure", []))
    wanted += [label["element"] for label in picture.get("outline", [])]
    if picture.get("edges"):
        wanted.append(picture["edges"])
    if "four_parts" in picture:
        wanted.append(picture["four_parts"]["element"])
    return list(dict.fromkeys(wanted))


def stage(root):
    """A stage from a shot list, as the UI document the game reads; a string is a saved document's path."""
    if isinstance(root, str):
        return json.loads((ROOT / root).read_text(encoding="utf-8"))

    def node(of):
        if "svg" in of:
            # Markup in a text, which the game swaps for the svg it describes
            return {"kind": "text", "class": "studio-svg", "state": {"text": of["svg"].strip()}}
        out = {"kind": of.get("kind", "element")}
        out.update({key: of[key] for key in ("id", "class", "style") if key in of})
        if "attrs" in of:
            # Saved as text, whatever their type
            out["attrs"] = {key: str(value).lower() if isinstance(value, bool) else str(value) for key, value in of["attrs"].items()}
        state = dict(of.get("state", {}))
        if "text" in of:
            state["text"] = of["text"]
        if state:
            out["state"] = state
        if "children" in of:
            out["children"] = [node(child) for child in of["children"]]
        return out

    return {"cgui": 2, "root": node(root)}


def picture_of(place):
    """A scene with the picture the game lays behind its windows, if it has been taken."""
    name = "flat" if place["name"] == "default" else place["name"]
    return ({**place, "picture": f"studio:textures/scenes/{name}.png"} if (PICTURES / f"{name}.png").is_file()
            else place)


def scene_list():
    return tomllib.loads((HERE / "scenes.toml").read_text(encoding="utf-8"))


def scene(shot_list):
    """What the game needs to know about a page's scene. A built one has a hash of its `blocks`, so changing them makes its
    pictures out of date."""
    known, name = scene_list(), shot_list.get("scene", "default")
    if name not in known:
        raise Trouble(f"scenes.toml has no scene called {name}")
    if "camera" not in known[name]:
        return {"name": name, "screen": SCREEN, **known[name]}
    ready = [command for command in known["default"]["commands"] if not command.startswith("tp ")]
    x, y, z = known[name]["camera"]
    blocks = hashlib.sha256("\n".join(scenes.commands(name)).encode()).hexdigest()[:16]
    # It's a lot to build, so it has longer to come to rest
    return {**known["default"], "name": name, "screen": SCREEN, "rest": 2, "blocks": blocks,
            "commands": [*ready, f"function studio:{name}", f"tp @s {x} {y} {z} {known['default']['view'][0]} {known['default']['view'][1]}"]}


def page_names():
    return sorted(p.parent.relative_to(PAGES).as_posix() for p in PAGES.rglob("pictures.toml"))


def pages_named(names):
    """The pages each name is: a page, or every page in a folder, such as css/core."""
    known, out = page_names(), []
    for name in names:
        name = name.strip("/")
        found = [page for page in known if page == name or page.startswith(name + "/")]
        if not found:
            raise Trouble(f"no page is or is in {name}")
        out += [page for page in found if page not in out]
    return out


# ── Several pages in one game ────────────────────────────────────────────────────────────────────────────────────────
#
# Every example mod is wolfquest, in com.example.wolfquest, so two can't load together. A game for several pages runs a
# copy of each page's mods instead, renamed for that page: wolfquest_core08. A page whose mod is the starter gets a copy
# too, because a shot's sheets are saved files that later shots still see, and another page mustn't see them.

MOD_ID = re.compile(r'modId\s*=\s*"([a-z][a-z0-9_]*)"')
PLUGINS = "resources/META-INF/services/com.crystalgui.CrystalGuiPlugin"


def uncompiled():
    """The first line of each shader error the game's log has."""
    lines = Path(LOG["file"]).read_text(encoding="utf-8", errors="replace").splitlines()
    return list(dict.fromkeys(line.split("ERROR ", 1)[-1][:300] for line in lines if "Compile failed for '" in line))


def lay_materials(mod):
    """A mod's materials and shaders, laid in the run's assets: a namespace's assets are read from the first folder that
    has it, and the studio's own `mymod` would hide the mod's."""
    for space in (mod / "src/main/resources/assets").glob("*"):
        for folder in ("materials", "shaders"):
            if (space / folder).is_dir():
                shutil.copytree(space / folder, WORK / "assets" / space.name / folder, dirs_exist_ok=True)


def mod_id(mod):
    """A mod's id: its own mods.toml's, else its folder's name, as examples/build.gradle.kts reads it."""
    own = mod / "src/main/resources/META-INF/mods.toml"
    return MOD_ID.search(own.read_text(encoding="utf-8"))[1] if own.is_file() else mod.name


def ids_of(mod_id_):
    """`wolfquest:quest` and every other id in the mod's namespace, but not a type such as `wolfquest|quest-panel`."""
    return re.compile(rf"(?<![\w.|-]){re.escape(mod_id_)}:(?=[a-z0-9_])")


def aliases(page):
    """Each of the page's mods, by its id, and the id of the page's copy of it."""
    m = re.match(r"(\d+)-", page.name.rsplit("/", 1)[-1])
    parts = page.name.split("/")
    own = re.sub(r"[^a-z0-9_]", "_", (parts[-2] if len(parts) > 1 else "") + (m[1] if m else "_" + parts[-1]))
    # Two pages can have the same folder and number, such as css/core/10 and css/animations/core/10
    own += "_" + hashlib.sha256(page.name.encode()).hexdigest()[:4]
    out = {}
    for example in page.examples:
        old = mod_id(ROOT / "docs/examples" / example)
        new = f"{old}_{own}"
        if len(new) > 64:
            # Forge's limit
            new = f"{old[:40]}_{hashlib.sha256(page.name.encode()).hexdigest()[:8]}"
        out[old] = new
    return out


def copy_mod(source, old, new, into, ids):
    """`source`'s src/main as the mod `new`: its id, Java packages and asset folder renamed, and every id in `ids`, since
    a mod may name a sheet of the page's other mod. The original doesn't change."""
    main = source / "src/main"
    plugins = main / PLUGINS
    packages = sorted({line.strip().rsplit(".", 1)[0] for line in read(plugins).splitlines() if line.strip()}
                      if plugins.is_file() else set(), key=len, reverse=True)
    moved = {package: f"{package}_{new.removeprefix(old + '_')}" for package in packages}
    for file in sorted(p for p in main.rglob("*") if p.is_file()):
        part = file.relative_to(main).as_posix()
        for package, renamed_ in moved.items():
            folder = "java/" + package.replace(".", "/") + "/"
            if part.startswith(folder):
                part = "java/" + renamed_.replace(".", "/") + "/" + part[len(folder):]
                break
        if part.startswith(f"resources/assets/{old}/"):
            part = f"resources/assets/{new}/" + part[len(f"resources/assets/{old}/"):]
        target = into / "src/main" / part
        target.parent.mkdir(parents=True, exist_ok=True)
        try:
            # Not by its suffix: a services file's is the interface's name
            text = file.read_bytes().decode("utf-8")
        except UnicodeDecodeError:
            shutil.copyfile(file, target)
            continue
        for package, renamed_ in moved.items():
            text = re.sub(rf"\b{re.escape(package)}(?=[.;\s]|$)", renamed_, text, flags=re.M)
        text = renamed(text, ids)
        if file.name == "mods.toml":
            text = re.sub(rf"\b{re.escape(old)}\b", new, text)
        target.write_text(text, encoding="utf-8", newline="\n")


def renamed(value, ids):
    """A shot with each mod's ids changed to its copy's, in its keys and its text: its app, sheets and theme."""
    if isinstance(value, dict):
        return {renamed(key, ids): renamed(each, ids) for key, each in value.items()}
    if isinstance(value, list):
        return [renamed(each, ids) for each in value]
    if isinstance(value, str):
        for old, new in ids.items():
            value = ids_of(old).sub(new + ":", value)
    return value


def shares_sheets(shots, ids):
    """Whether shots change a stylesheet that isn't their own mod's, such as crystalgui:ore, which later pages would see.
    The stage's is set by every shot on it."""
    own = set(ids) | set(ids.values()) | {"studio"}
    return any(sheet.removeprefix("theme/").split(":", 1)[0] not in own for shot in shots for sheet in shot.get("sheets", {}))


GAME_WIDGETS = re.compile("ItemView|EntityView|ItemSlot|SceneView|BlockView")
# What a shot shows that takes a moment to appear: the game's pictures, whose meshes and shaders come after the page does
SLOW = re.compile(r'"(item|entity|scene|block)(view|slot|marker)|image\(\\?"(item|entity|block)', re.I)


def needs_minecraft(shots, place, page=None):
    """Whether these shots need the game: an item or an entity (in a stage, or in the Java of the page's example mods), a
    command, a game screen, or blocks behind the window. Anything else is taken on the GL harness, which starts in
    seconds. STUDIO_GAME=minecraft takes everything in the game."""
    if "blocks" in place and "picture" not in picture_of(place) or os.environ.get("STUDIO_GAME") == "minecraft":
        return True
    for example in getattr(page, "examples", []):
        if any(GAME_WIDGETS.search(file.read_text(encoding="utf-8", errors="replace"))
               for file in (ROOT / "docs/examples" / example / "src/main").rglob("*.java")):
            return True
    for shot in shots:
        text = json.dumps(shot)
        if shot.get("presents") == "screen" or shot.get("world") or '"itemview"' in text or '"entityview"' in text or '"command"' in text:
            return True
        # The desktop's own Start and taskbar: the harness's desktop is as big as its cards' area, so they're far off the crop
        if "app" not in shot and "stage" not in shot and '"desktop ' in text:
            return True
    return False


def needs_world(shots, place, page=None):
    """Whether Minecraft has to enter a world for these shots: blocks built behind the window, an entity (the local player
    has to exist, and a level to hold the rest), a game command, or `world = true` on the picture or the page. Anything
    else is taken on the main menu, which needs no save and no scene to come to rest."""
    if "blocks" in place and "picture" not in picture_of(place) or os.environ.get("STUDIO_WORLD") == "1":
        return True
    # A game screen is drawn over the game, not the desktop, so only the blocks themselves can be behind it
    if "blocks" in place and any(shot.get("presents") == "screen" for shot in shots):
        return True
    for example in getattr(page, "examples", []):
        if any(re.search("EntityView", file.read_text(encoding="utf-8", errors="replace"))
               for file in (ROOT / "docs/examples" / example / "src/main").rglob("*.java")):
            return True
    for shot in shots:
        text = json.dumps(shot)
        if shot.get("world") or '"entityview"' in text or '"command"' in text:
            return True
    return False


def runs(pages):
    """The games that take these pages, each as (backend, what it takes): one game for each scene and backend, and a page
    that changes a stylesheet other pages use ends its game. What it takes is a job for each `(page, shots, world)`: a
    game on the main menu loads its world when a job needs one, so a page's menu pictures and its world pictures share it.
    A page's pictures are `(page, shots, backend, world)`."""
    games_, open_ = [], {}
    for page, shots, backend, world in pages:
        place = scene(page.list)
        key = (place["name"], place.get("blocks"), backend)
        if key not in open_:
            open_[key] = []
            games_.append((backend, open_[key]))
        open_[key].append((page, shots, world))
        if len(pages) > 1 and shares_sheets(shots, aliases(page)):
            del open_[key]
    return games_


# ── The game ─────────────────────────────────────────────────────────────────────────────────────────────────────────

def games(folder=None):
    """Every game running, as (process id, whether it's a studio's, or the one with this folder if given)."""
    mine = f"$_.CommandLine.Contains('crystalgui.studio.folder={folder}')" if folder else "$_.CommandLine -match 'crystalgui.studio.folder'"
    script = ("Get-CimInstance Win32_Process -Filter \"Name='java.exe' or Name='javaw.exe'\" | "
              f"Where-Object {{ $_.CommandLine -match '{GAMES}' -and $_.CommandLine -notmatch 'GradleDaemon|GradleWrapper' }} | "
              f"ForEach-Object {{ \"$($_.ProcessId) $({mine})\" }}")
    if os.name != "nt":
        return []
    said = subprocess.run(["powershell", "-NoProfile", "-Command", script], capture_output=True, text=True).stdout
    return [(int(pid), ours == "True") for pid, ours in (line.split() for line in said.splitlines() if line.strip())]


def gradle():
    return str(ROOT / ("gradlew.bat" if os.name == "nt" else "gradlew"))


def running():
    return (WORK / "ready").is_file() and any(ours for _, ours in games(WORK))


# What a take spent, in order: (seconds since the first mark, what). `mark` is for this program, `pump` for the game's log.
TIMELINE = []
LOG_MARKS = re.compile(r"Task :gl-debug-harness:runHarness|Task :runtime:\S+:runClient|^mc: |^harness: |NativeLoader\] Library|"
                       r"\[loading\] the view is ready|\[loading\] loaded after|\[loading\] hidden after|"
                       r"desktop rehearsal|\[studio\] (ready|begin|end|time)|job \S+ done|BUILD |Indexed \d+ font")


def mark(what):
    TIMELINE.append((time.monotonic(), what))


def pump(stream, file):
    """Copies the game's output to its log, and notes when the lines that say how far it has got arrive."""
    with file.open("w", encoding="utf-8") as out:
        for raw in stream:
            line = raw.decode("utf-8", errors="replace")
            out.write(line)
            out.flush()
            if LOG_MARKS.search(line):
                mark("game: " + line.strip()[:150])


def timeline():
    """Prints the take's phases, each with the seconds since the one before, and saves them beside the log."""
    if not TIMELINE:
        return
    lines, last = [], TIMELINE[0][0]
    for at, what in TIMELINE:
        lines.append(f"{at - TIMELINE[0][0]:7.1f} s  +{at - last:5.1f}  {what}")
        last = at
    (BASE / "timeline.txt").write_text(chr(10).join(lines) + chr(10), encoding="utf-8")
    print("where the time went (seconds since the take began, and since the line before):")
    print(*lines, sep=chr(10))
    TIMELINE.clear()


# Why this take may close the game its own session opened for other pages: take's --again
AGAIN = {"why": None}


def me():
    return {"session": os.environ.get("CLAUDE_CODE_SESSION_ID") or os.environ.get("USERNAME", ""), "pid": os.getpid()}


def refuse_second(up, page):
    """Fails a take that would restart the game this session has just opened for other pages: they belong in one take.
    Another session's, a game whose code has changed, and the games of one take pass."""
    try:
        opener = json.loads((WORK / "opener.json").read_text(encoding="utf-8"))
    except (OSError, ValueError):
        return
    if AGAIN["why"] or opener.get("session") != me()["session"] or opener.get("pid") == me()["pid"]:
        return
    if keepopen.compare(keepopen.load(WORK / "stamp.json"), keepopen.take(ROOT, ASSETS))[0] == "restart":
        return
    opened, asked = str(up.get("page")).split(", "), page.name.split(", ")
    if set(opened) <= set(asked):
        return
    both = " ".join(dict.fromkeys(opened + asked))
    raise Trouble(f"""you already have the studio open for {up.get("page")}. A take of its own for {page.name} would close it and start the game
again, which takes longer than the pictures do. Take them together, in ONE command, with every other page you're about to take:

  python tools/studio/studio.py take {both}

If the first ones are finished and this really is new work, say why, with --again""")


def same_game(up, wanted):
    """Whether the open game can take another page's pictures. With no examples there is nothing of a page in it but its name."""
    def made_from(game):
        return {key: value for key, value in game.items() if key != "page"}
    return up == wanted or not wanted["examples"] and not wanted["copies"] and made_from(up) == made_from(wanted)


def start(page, backend="minecraft"):
    """Opens the game for one page, or for several (`runs`). Another page's examples would be in its launcher, so its game
    can't be used. `page.copies` has the renamed mods a game for several pages runs: (example, its id, the copy's, the page's ids)."""
    use(backend)
    USED.add(backend)
    place = scene(page.list)
    wanted = {"page": page.name, "examples": page.examples, "copies": str(getattr(page, "copies", None) or ""),
              "scene": place["name"], "blocks": place.get("blocks"),
              "backend": backend, "hidden": not os.environ.get("STUDIO_SHOW"), "area": list(area(backend))}
    LOG["file"] = WORK / "gradle.log" if backend == "harness" else RUN / "logs/latest.log"
    if running():
        up = json.loads((WORK / "started.json").read_text(encoding="utf-8"))
        fits = same_game(up, wanted)
        if fits and not renew():
            return
        if not fits:
            refuse_second(up, page)
            if busy():
                print(f"the studio is playing jobs for {up.get('page')}: waiting for them to finish")
                began = time.monotonic()
                while busy() and running():
                    if time.monotonic() - began > START_SECONDS:
                        raise Trouble(f"the studio was still playing jobs for {up.get('page')} after {START_SECONDS} seconds")
                    time.sleep(1)
            # Its examples and scene are fixed when it opens, so a different page needs a new one: it's idle, so close it
            print(f"the studio was open for {up.get('page')}: opening it again for {page.name}")
            mark("restarting for another page")
            if running():
                send("quit", {"quit": True})
                closed()
    # One left behind by a run that died, with nothing to take its jobs: it holds this folder's files, and a close would
    # wait on it for ever. Only a game of this backend's folder, and only while this run holds its lock
    for pid, ours in games(WORK):
        if ours:
            print(f"closing a studio game a run left behind (process {pid})")
            subprocess.run(["taskkill", "/F", "/PID", str(pid)], capture_output=True)
    copies = getattr(page, "copies", [])
    examples = [f"studio/{new}" for _, _, new, _ in copies] if copies else page.examples
    others = [pid for pid, ours in games() if not ours]
    if others:
        print(f"another game is open (process {', '.join(map(str, others))}). If an IDE started it rather than a Gradle "
              "run task, it may need restarting after this build")
    for leftover in ("ready", "inbox", "assets", "mods"):
        path = WORK / leftover
        shutil.rmtree(path) if path.is_dir() else path.unlink(missing_ok=True)
    # A job's folder is its own, and the script that sent it may still be reading it: only old ones go
    for old in (WORK / "out").glob("*") if (WORK / "out").is_dir() else []:
        if old.is_dir() and time.time() - old.stat().st_mtime > 3600:
            shutil.rmtree(old, ignore_errors=True)
    for folder in ("inbox", "out"):
        (WORK / folder).mkdir(parents=True, exist_ok=True)
    stamp = keepopen.take(ROOT, ASSETS)
    shutil.copytree(ASSETS, WORK / "assets")
    laid = WORK / "assets/studio/textures/scenes"
    laid.mkdir(parents=True, exist_ok=True)
    for file in PICTURES.glob("*.png"):
        shutil.copyfile(file, laid / file.name)
    keepopen.save(WORK / "stamp.json", stamp)
    for example, old, new, ids in copies:
        copy_mod(ROOT / "docs/examples" / example, old, new, WORK / "mods" / new, dict(ids))
    for mod in [WORK / "mods" / new for _, _, new, _ in copies] if copies else [ROOT / "docs/examples" / e for e in page.examples]:
        lay_materials(mod)
    if backend == "minecraft":
        prepare_game_folder(place)
    (WORK / "started.json").write_text(json.dumps(wanted), encoding="utf-8")
    (WORK / "opener.json").write_text(json.dumps(me()), encoding="utf-8")
    flags = {"crystalgraphics.demo": "false", "crystalgraphics.gauntlet": "crystalgui:studio",
             "crystalgraphics.gauntlet.out": WORK / "run", "crystalgraphics.gauntlet.world": "studio",
             # STUDIO_SHOW=1 leaves the game's window on the screen, to watch it
             "crystalgui.studio.hidden": str(not os.environ.get("STUDIO_SHOW")).lower(),
             "crystalgui.studio.idleMinutes": str(IDLE_MINUTES[backend]), "crystalgui.studio.folder": WORK, "crystalgraphics.resourceOverrideDirs": WORK,
             # Nobody else's saved file changes a picture: the studio reloads its own sheets
             "crystalgraphics.hotReload": "false",
             # An entity's idle animation follows the studio's clock, so a clip of one can loop
             "crystalgraphics.pictures.entityAge": "true",
             # Each game frame is a frame of every document
             "crystalgui.ui.async": os.environ.get("STUDIO_ASYNC", "false"), "crystalgui.ui.sequence": "true",
             "crystalgui.ui.screenScale": compose.SCALE}
    if backend == "harness":
        # No Minecraft: the harness's own desktop and window, hidden, and the same player
        flags = {name: value for name, value in flags.items()
                 if not name.startswith("crystalgraphics.gauntlet") and name != "crystalgraphics.demo"}
        flags.update({"crystalgraphics.harness.background": "true", "crystalgraphics.harness.fps": "0",
                      # The cards' screen, which no window has to be as big as
                      "crystalgraphics.harness.targetSize": "x".join(map(str, area(backend))),
                      "crystalgraphics.harness.keyAt": "1:F1",
                      # The engine's own Goku kit and the effects' rehearsal: nothing a picture of CSS shows
                      "crystalgraphics.assets.skip": "gokukit", "crystalgraphics.vfx.rehearse": "false"})
        scene_args = ["--mode=studio", f"--width={SCREEN[0]}", f"--height={SCREEN[1]}"]
        jvm = [f"-D{name}={value}" for name, value in flags.items()]
        recorded = ROOT / "build/devbuild/launch.json"
        # A Gradle build given examples leaves them on the recorded run until the next one
        left = recorded.is_file() and re.search(r"docs[\\/]+examples", recorded.read_text(encoding="utf-8"))
        if examples or copies or left:
            # harness.py compiles no example mod, so these are Gradle's: what -Pharness.gradle is for
            command = [gradle(), ":gl-debug-harness:runHarness", "-Pharness.gradle",
                       f"-PcgExample={','.join(examples) or 'none'}", "--console=plain",
                       *([f"-PcgStudioMods={WORK / 'mods'}"] if copies else []),
                       f"--args={' '.join(scene_args)}", *jvm]
        else:
            command = [sys.executable, "-I", str(ROOT / "CrystalGraphics/tools/devbuild/harness.py"), "--build",
                       *scene_args, *jvm]
    else:
        options = [f"-PcgExample={','.join(examples) or 'none'}", f"-PcgGameDir={GAME_DIR}",
                   *(f"-D{name}={value}" for name, value in flags.items())]
        if copies:
            # Renamed mods in a folder made afresh for this take, which only Gradle builds
            command = [gradle(), f":runtime:mc:modern:{NODE}:runClient", f"-PcgStudioMods={WORK / 'mods'}",
                       "--console=plain", *options]
        else:
            # No Gradle once these examples have been recorded: mc.py compiles what changed
            command = [sys.executable, "-I", str(ROOT / "CrystalGraphics/tools/devbuild/mc.py"), *NODE.split(":"),
                       "--build", *options]
    # STUDIO_FLAGS="name=value name=value": more system properties for the game, such as a trace's, to profile it
    command += [f"-D{each}" for each in os.environ.get("STUDIO_FLAGS", "").split()]
    log = WORK / "gradle.log"
    print(f"starting the {'harness' if backend == 'harness' else 'game'}; its build is in {log}")
    mark("build started")
    game = subprocess.Popen(command, cwd=ROOT, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, stdin=subprocess.DEVNULL)
    threading.Thread(target=pump, args=(game.stdout, log), daemon=True).start()
    began = time.monotonic()
    while not (WORK / "ready").is_file():
        if game.poll() is not None:
            raise Trouble(f"the game stopped before it was ready:\n{tail(log)}\n"
                          f"{tail(RUN / 'logs/latest.log') if backend == 'minecraft' else ''}")
        if time.monotonic() - began > START_SECONDS:
            raise Trouble(f"the game wasn't ready after {START_SECONDS} seconds; see {log}")
        time.sleep(0.1)
    mark("the studio is ready")
    print(f"the game is ready ({time.monotonic() - began:.0f} s)")


def renew():
    """Called with a game already up for what's wanted: closes it if what it was made from changed, so a new one opens, or
    sends the changed files of `assets/` with the next job. True if the game has to open again."""
    now = keepopen.take(ROOT, ASSETS)
    what, files = keepopen.compare(keepopen.load(WORK / "stamp.json"), now)
    if what == "restart":
        print(f"{len(files)} files the game was made from changed ({', '.join(files[:3])}{', ...' if len(files) > 3 else ''}): "
              "opening it again")
        mark("restarting for changed code")
        send("quit", {"quit": True})
        closed()
        return True
    if what == "reload":
        for path in files:
            if ":" in path:
                # An engine shader or material: the game reads its built copy, so the new file goes where it reads the
                # studio's own, ahead of the engine's, and it is told this one changed
                space, rest = path.split(":", 1)
                target = WORK / "assets" / space / rest
                source = next((ROOT / key for key in now["code"] if keepopen.engine_id(key) == path), None)
                if source is not None and source.is_file():
                    target.parent.mkdir(parents=True, exist_ok=True)
                    shutil.copyfile(source, target)
                else:
                    target.unlink(missing_ok=True)
                continue
            name = path.removeprefix("assets/")
            target = WORK / "assets" / name
            if (ASSETS / name).is_file():
                target.parent.mkdir(parents=True, exist_ok=True)
                shutil.copyfile(ASSETS / name, target)
            else:
                target.unlink(missing_ok=True)
        reloads()[:] = sorted(set(reloads()) | set(files))
        keepopen.save(WORK / "stamp.json", now)
        print(f"{len(files)} resources changed since the game opened, read again: {', '.join(files[:3])}"
              f"{', ...' if len(files) > 3 else ''}")
    return False


def prepare_game_folder(place):
    """The same settings and world every time: the game starts on its main menu and enters the world when a job needs it.
    Shader and font caches stay, since they don't change a picture."""
    RUN.mkdir(parents=True, exist_ok=True)
    options, built = (HERE / "game-options.txt").read_text(encoding="utf-8"), "blocks" in place
    if built:
        # See-through leaves. Fancy graphics has a vignette too, but the pack's is black, which draws nothing
        for old, new in (("graphicsMode:0", "graphicsMode:1"),
                         ("resourcePacks:[]", f'resourcePacks:["vanilla","mod_resources","file/{STILL.name}"]')):
            if options.count(old) != 1:
                raise Trouble(f"game-options.txt has to have {old} once")
            options = options.replace(old, new)
    # How fast frames come can't change a picture, so it isn't in game-options.txt, which every picture's lock hashes
    options = options.replace("maxFps:120", "maxFps:260")
    (RUN / "options.txt").write_text(options, encoding="utf-8")
    packs = RUN / "resourcepacks"
    if packs.is_dir():
        shutil.rmtree(packs)
    if built:
        shutil.copytree(STILL, packs / STILL.name)
    saved = RUN / "crystalgui"
    if saved.is_dir():
        for each in saved.iterdir():
            if each.name != "cache":
                shutil.rmtree(each) if each.is_dir() else each.unlink()
    # Forge's own startup window, which Minecraft takes over: its size wins over options.txt's
    (RUN / "config").mkdir(exist_ok=True)
    (RUN / "config/fml.toml").write_text(f"earlyWindowWidth = {SCREEN[0]}\nearlyWindowHeight = {SCREEN[1]}\n"
                                         "earlyWindowMaximized = false\n", encoding="utf-8")
    # Always a new copy: a shot's commands can change the world, and the game saves it
    world = RUN / "saves/studio"
    if world.is_dir():
        shutil.rmtree(world)
    shutil.copytree(HERE / "world", world)
    if built:
        data = world / "datapacks/studio"
        functions = data / "data/studio/functions"
        functions.mkdir(parents=True)
        (data / "pack.mcmeta").write_text(json.dumps({"pack": {"pack_format": 15, "description": "The scene"}}), encoding="utf-8")
        (functions / f"{place['name']}.mcfunction").write_text("\n".join(scenes.commands(place["name"])) + "\n",
                                                               encoding="utf-8", newline="\n")


def stop():
    """Closes every game the studio has open, the harness's and Minecraft's."""
    up = False
    for backend in IDLE_MINUTES:
        use(backend)
        if running():
            up = True
            send("quit", {"quit": True})
            closed()
    if not up:
        print("the studio isn't up")


def closed():
    """Waits for a game that has been told to close. One whose engine was rebuilt while it was open can't: its shutdown needs
    classes that aren't there any more, and it plays on. It's only the studio's, so it's ended."""
    mark("told to close")
    for second in range(60):
        left = [pid for pid, ours in games(WORK) if ours]
        if not left:
            (WORK / "ready").unlink(missing_ok=True)
            (WORK / "inbox/quit.json").unlink(missing_ok=True)
            mark("closed")
            print("the studio has closed")
            return
        if second >= 20 and not busy():
            for pid in left:
                subprocess.run(["taskkill", "/F", "/PID", str(pid)], capture_output=True)
        time.sleep(1)
    raise Trouble("the studio was told to close, and is still open after a minute")


def send(name, job):
    part = WORK / "inbox" / f"{name}.part"
    part.write_text(json.dumps(job), encoding="utf-8")
    part.replace(part.with_suffix(".json"))


def tail(path, lines=25):
    return "\n".join(path.read_text(encoding="utf-8", errors="replace").splitlines()[-lines:]) if path.is_file() else ""


def play(scene_, shots, last=False, sent=None, done=None):
    """Takes `shots`, in batches, and waits: the job's folder and each shot's result, with what the log says about it.
    `done(shot_id, result, folder)` hears of each as its files are written, before anything is known to be wrong with it.
    A batch of several with anything wrong is taken again one at a time, which says which shot it was. After the last
    job the game is told to close."""
    # Whether its scene needs a world is the job's to say: a game on the main menu loads one when a job asks, and a game in
    # one keeps it
    if "world" not in scene_:
        scene_ = {**scene_, "world": needs_world(shots, scene_)}
    if scene_["world"] and any('"entityview"' in json.dumps(shot) for shot in shots):
        # A spectator is drawn as a floating head: a player in a picture is one the game draws whole
        scene_ = {**scene_, "commands": [command.replace("gamemode spectator", "gamemode creative")
                                         for command in scene_["commands"]]}
    shots = [{**shot, "slow": True} if SLOW.search(json.dumps(shot)) or _HERE.path.name == "minecraft" else shot
             for shot in shots]
    backend = _HERE.path.name
    screen = area(backend)
    # `asks` is for the self-test, which asks for a screen the game isn't
    scene_ = {**scene_, "screen": scene_.get("asks", screen)}
    picture = scene_.get("picture")
    batches = planner.plan(shots, planner.Area(*screen), most=most())
    jobs = [[planner.shifted(card) if picture else planner.shifted(card, (0, 0)) for card in batch.cards]
            for batch in batches]
    alone = {card.shot["id"] for batch in batches if len(batch.cards) == 1 for card in batch.cards}
    out, results = job(scene_, jobs, sent=sent, done=done)
    again = [shot for shot in shots if shot["id"] not in alone and not results[shot["id"]]["ok"]]
    if again:
        print(f"{len(again)} shots failed or warned in a batch: taking each alone")
        retaken = [[planner.shifted(planner.Card(shot), screen if picture else (0, 0))] for shot in again]
        results.update(job(scene_, retaken)[1])
    if last:
        send("quit", {"quit": True})
    return out, results


def read_json(file):
    """A file the game wrote, or None while it isn't there yet, or is still being moved into place."""
    try:
        return json.loads(file.read_text(encoding="utf-8"))
    except (FileNotFoundError, PermissionError):
        return None


def job(scene_, batches, sent=None, done=None):
    """Sends one job and waits for it: its folder and each shot's result."""
    name = f"{time.time_ns():020}-{os.getpid()}-{next(JOBS):04}"
    shots = [shot for batch in batches for shot in batch]
    log = LOG["file"] or RUN / "logs/latest.log"
    before = log.stat().st_size if log.is_file() else 0
    send(name, {"scene": scene_, "batches": batches, **({"reload": list(reloads())} if reloads() else {})})
    reloads().clear()
    if sent:
        sent()
    out, began = WORK / "out" / name, time.monotonic()
    limit, looked = 180 + SHOT_SECONDS * len(shots), began
    waiting = {shot["id"] for shot in shots}
    while (answer := read_json(out / "result.json")) is None:
        if done:
            for shot in sorted(waiting):
                report = read_json(out / f"{shot}.done")
                if report is not None:
                    waiting.discard(shot)
                    done(shot, {**report, "dir": str(out)}, out)
        # games() starts PowerShell, so it's asked far less often than the folder is
        if time.monotonic() - looked > 5:
            # It can finish and close while games() looks, so its results are looked for again
            if not any(ours for _, ours in games()) and not (out / "result.json").is_file():
                raise Trouble(f"the game closed before it finished:\n{tail(log)}")
            looked = time.monotonic()
        if time.monotonic() - began > limit:
            raise Trouble(f"{len(shots)} shots weren't finished after {limit} seconds:\n{tail(log)}")
        time.sleep(0.05)
    took = time.monotonic() - began
    mark(f"job of {len(shots)} shots finished")
    broken = uncompiled()
    if broken:
        # Its pictures have nothing where the shader draws. The next take opens the game again, as this one's log keeps the error
        (WORK / "stamp.json").unlink(missing_ok=True)
        raise Trouble("a shader didn't compile, so no picture was changed:" + "".join(f"{chr(10)}  {each}" for each in broken))
    print(f"{len(shots)} shots in {len(batches)} batches in {took:.1f} s ({took / len(shots):.2f} s a shot)")
    # Each result says where its files are, since a picture's shots can come from more than one job
    results = {shot: {**result, "dir": str(out)} for shot, result in answer.items()}
    with log.open("rb") as f:
        f.seek(before)
        said = f.read().decode("utf-8", errors="replace").splitlines()
    found = warnings(said)
    for shot in shots:
        lines, wanted = found.get(shot["id"], []), shot.get("expects")
        if wanted:
            # A warning the page quotes, such as a variable with no value: it has to be there, and nothing else may be
            if not any(wanted in line for line in lines):
                results[shot["id"]] = {**results[shot["id"]], "ok": False, "error": f"the log doesn't say {wanted!r}"}
            lines = [line for line in lines if wanted not in line]
        # A warning the page describes that the game says only once, so it may have been said already: let through
        if shot.get("allows"):
            lines = [line for line in lines if shot["allows"] not in line]
        if shot["id"] in results and lines:
            why = [] if results[shot["id"]]["ok"] else [results[shot["id"]]["error"]]
            results[shot["id"]] = {**results[shot["id"]], "ok": False,
                                   "error": "; ".join(why + ["the log has a warning: " + " | ".join(lines[:6])])}
    return out, results


def warnings(log):
    """What's wrong while each shot played: any warning from CrystalGUI, such as a style it can't read, and any error
    from CrystalGraphics. Its warnings are mostly about speed, which doesn't change a picture."""
    out, shots = {}, []
    for line in log:
        if "[studio] begin " in line:
            # A batch's shots: what's said while they're up could be any of theirs
            shots = line.split("[studio] begin ", 1)[1].split()
            out.update({shot: [] for shot in shots})
        elif "[studio] end " in line:
            shots = []
        elif shots and (said := SAID.search(line)) and not said[3].startswith("[studio]"):
            level, logger, text = said.groups()
            gui = re.search(r"crystal_?gui", logger, re.I)
            graphics = re.match(r"Cg[A-Z]|CrystalGraphics|com\.crystalgraphics", logger)
            if gui or graphics and level != "WARN":
                for shot in shots:
                    out[shot].append(text[:300])
        elif shots and (said := HARNESS_SAID.match(line)):
            for shot in shots:
                out[shot].append(said[2][:300])
    return out


# ── Taking pictures ──────────────────────────────────────────────────────────────────────────────────────────────────

# CSS that draws one of the game's pictures, such as image("item:minecraft/diamond")
GAME_CSS = re.compile(r'image\(\\?"(item|entity|block):', re.I)


def says_game(page, shot):
    """Whether a shot says itself that it needs the game: a game widget in its stage or its CSS, a command, a game
    screen, a world. Anything else is tried on the harness."""
    return needs_minecraft([shot], scene(page.list)) or bool(GAME_CSS.search(json.dumps(shot)))


def uses_game(page):
    """Whether any of the page's mods uses a widget only the game draws, so an application's shot may show one."""
    return any(GAME_WIDGETS.search(file.read_text(encoding="utf-8", errors="replace"))
               for example in page.examples for file in (ROOT / "docs/examples" / example / "src/main").rglob("*.java"))


def one_game(game, together):
    """What `start` opens for the pages of one game."""
    if not together:
        return game[0][0]
    names_ = list(dict.fromkeys(page.name for page, *_ in game))
    # Once each: a page in the game twice, on the menu and in the world, has one copy of its mods
    copies = dict.fromkeys((example, mod_id(ROOT / "docs/examples" / example), aliases(page)[mod_id(ROOT / "docs/examples" / example)],
                            tuple(aliases(page).items()))
                           for page, *_ in game for example in page.examples)
    return SimpleNamespace(name=", ".join(names_), examples=[], list=game[0][0].list, copies=list(copies))


def take(names, only, keep_open=False):
    """Every picture on these pages, or only the ones `only` names, from any of them. Pages that can share a game do
    (`runs`), so a folder such as css/core is one game, with no restart between its pages.

    Each shot goes where it has to: one that says it needs Minecraft goes there, and every other is tried on the harness,
    which is far quicker. A shot that turns out there to show something only the game draws, or fails on a page whose
    mods use such widgets, is then taken in Minecraft."""
    mark("take began")
    # STUDIO_NUMBERS=<folder>: every element of each shot written there in place of its picture, and nothing saved
    numbers = os.environ.get("STUDIO_NUMBERS")
    raw = os.environ.get("STUDIO_RAW") or numbers
    # Numbers are taken on the harness alone; STUDIO_GAME=minecraft also opens Minecraft, for the shots that need it
    game_free = bool(numbers) and os.environ.get("STUDIO_GAME") != "minecraft"
    pages = [Page(name) for name in pages_named(names)]
    unknown = set(only) - {picture["name"] for page in pages for picture in page.pictures}
    if unknown:
        raise Trouble(f"no picture is called {', '.join(sorted(unknown))}")
    # A numbers run always renames as a shared game does, so a few pages' ids match the whole record's
    together = len(pages) > 1 or bool(os.environ.get("STUDIO_NUMBERS"))
    wanted, asks, tries = {}, {}, {}
    for page in pages:
        troubles = page.problems()
        if troubles:
            raise Trouble(chr(10).join(f"{page.name}: {each}" if together else each for each in troubles))
        wanted[page.name] = [(picture, page.shots(picture)) for picture in page.pictures
                             if "same_as" not in picture and (not only or picture["name"] in only)]
        every = [shot for _, mine in wanted[page.name] for shot in mine]
        if raw and os.environ.get("STUDIO_SHOTS"):
            # A file of shot ids, one a line: only those
            picked = set(Path(os.environ["STUDIO_SHOTS"]).read_text(encoding="utf-8").split())
            every = [shot for shot in every if shot["id"] in picked]
        asks[page.name] = [shot for shot in every if says_game(page, shot)]
        tries[page.name] = [shot for shot in every if not says_game(page, shot)]
    early = {page.name: Early(page, wanted[page.name]) for page in pages}
    results = {page.name: {} for page in pages}
    folders = {}
    moved = {page.name: [] for page in pages}
    named = listed_alone()
    by_name = {page.name: page for page in pages}

    def sending(page, shots):
        ids = aliases(page) if together else {}
        out = [renamed(shot, ids) for shot in shots]
        # One that changes a stylesheet other apps read can't be on screen beside them
        out = [{**shot, "solo": True} if shot["id"] in named or shares_sheets([shot], aliases(page)) else shot
               for shot in out]
        if not numbers:
            return out
        # STUDIO_BREAK="<css>": added to each shot's stylesheets, for the comparison's self-test
        broken = os.environ.get("STUDIO_BREAK", "")
        return [{**shot, "numbers": True,
                 **({"sheets": {id: f"{css}\n{broken}" for id, css in shot["sheets"].items()}} if broken and "sheets" in shot
                    else {})} for shot in out]

    def play_games(backend, mine, jobs_of):
        """One backend's games, one after another; `jobs_of(page)` is that page's jobs, as (shots, in a world)."""
        use(backend)
        submit = Submitting()
        mine = [game for game in mine if any(jobs_of(page) for page, *_ in game)]
        for n, game in enumerate(mine):
            final = n == len(mine) - 1
            use(backend)
            submit.acquire(backend)
            if together:
                print(f"one game for {len({page.name for page, *_ in game})} page(s): "
                      + ", ".join(dict.fromkeys(page.name for page, *_ in game)))
            start(one_game(game, together), backend)
            jobs = [(page, shots, world) for page in dict.fromkeys(page for page, *_ in game)
                    for shots, world in jobs_of(page)]
            for i, (page, shots, world) in enumerate(jobs):
                if together:
                    print(f"{page.name}:")
                last_job = i == len(jobs) - 1
                closing = last_job and not (final and stays(backend, keep_open))
                # A shot that may turn out to need the game isn't finished with until it's known not to
                probe = backend == "harness" and uses_game(page)

                def done(shot, result, out, page=page, probe=probe):
                    if not raw and not (probe and (result.get("game") or not result["ok"])):
                        early[page.name].done(shot, result, out)

                try:
                    out, said = play({**picture_of(scene(page.list)), "world": world}, sending(page, shots),
                                     last=closing, sent=submit.release if not together else None, done=done)
                finally:
                    if last_job or not together:
                        submit.release()
                folders.setdefault(page.name, out)
                for shot in shots:
                    result = said[shot["id"]]
                    # With no Minecraft to try it in, a failure stays a failure
                    if probe and (result.get("game") or not result["ok"] and not game_free):
                        moved[page.name].append(shot)
                    else:
                        results[page.name][shot["id"]] = {**result, "backend": backend}
                # Numbers are kept page by page, so a run that's stopped only redoes what it hadn't reached
                if numbers and results[page.name]:
                    keep_raw(page, results[page.name], raw)
                mark(f"the {backend} game finished {page.name}")
            if not final:
                closed()

    def games_for(shots_of, backend):
        return [game for _, game in runs([(page, shots_of(page), backend, False) for page in pages if shots_of(page)])]

    # What may end up in Minecraft decides its games, so one opened early is the one used
    may = lambda page: asks[page.name] + (tries[page.name] if uses_game(page) else [])
    minecraft = games_for(may, "minecraft")

    def open_early():
        # While the harness takes its shots: Minecraft takes the longest to open
        use("minecraft")
        first = next(game for game in minecraft if any(asks[page.name] for page, *_ in game))
        submit = Submitting()
        submit.acquire("minecraft")
        try:
            start(one_game(first, together), "minecraft")
        finally:
            submit.release()

    with ThreadPoolExecutor(max_workers=1, thread_name_prefix="minecraft") as pool:
        # A numbers run opens Minecraft after the harness has closed, never beside it
        opening = pool.submit(open_early) if any(asks.values()) and not numbers else None
        here = games_for(lambda page: tries[page.name], "harness")
        play_games("harness", here, lambda page: [(tries[page.name], False)] if tries[page.name] else [])
        if opening:
            opening.result()

    def in_game(page):
        every = asks[page.name] + moved[page.name]
        place = scene(page.list)
        split = [([shot for shot in every if needs_world([shot], place, page) == world], world) for world in (False, True)]
        return [(shots, world) for shots, world in split if shots]

    if any(asks.values()) or any(moved.values()):
        count = sum(len(each) for each in moved.values())
        if count:
            print(f"{count} shots show something only Minecraft draws: taking them there")
    trouble = None
    if game_free:
        left = [shot["id"] for page in pages for shot in asks[page.name] + moved[page.name]]
        if left:
            print(f"{len(left)} shots need Minecraft and were left out: {' '.join(left)}")
    elif any(asks.values()) or any(moved.values()):
        try:
            play_games("minecraft", minecraft, in_game)
        except Trouble as lost:
            # What the harness took is still good: finish every page that has all its shots, then say what happened
            trouble = lost

    failed = []
    for page in pages:
        mine, said = wanted[page.name], results[page.name]
        if raw and not numbers and said:
            keep_raw(page, said, raw)
        if raw or page.name not in folders or any(shot["id"] not in said for _, shots in mine for shot in shots):
            continue
        scenery(folders[page.name], [shot for _, shots in mine for shot in shots], said)
        mark("scenery checked")
        failed += [f"{page.name}: {each}" if together else each
                   for each in finish(page, mine, folders[page.name], said, early[page.name])]
    for said in results.values():
        for folder in {result["dir"] for result in said.values()}:
            spent(Path(folder))
    if trouble:
        raise Trouble(f"Minecraft stopped, so the pages that needed it weren't finished: {trouble}")
    if failed:
        raise Trouble(f"{len(failed)} failed, so their pictures weren't changed:" + "".join(f"{chr(10)}  {each}" for each in failed))


def keep_raw(page, results, folder_):
    """STUDIO_RAW or STUDIO_NUMBERS: only the shots as the games took them, by backend, for comparing runs; nothing is
    saved."""
    for backend in {result["backend"] for result in results.values()}:
        kept = Path(folder_) / backend / page.name.replace("/", "-")
        shutil.rmtree(kept, ignore_errors=True)
        kept.mkdir(parents=True)
        mine = {shot: result for shot, result in results.items() if result["backend"] == backend}
        for shot, result in mine.items():
            folder = Path(result["dir"])
            for file in [*folder.glob(f"{shot}.*"), *folder.glob(f"{shot}-*"), *folder.glob(f"failed-{shot}.*")]:
                if file.suffix == ".numbers":
                    with gzip.open(kept / (file.name + ".gz"), "wb", compresslevel=6) as out:
                        out.write(file.read_bytes())
                else:
                    shutil.copyfile(file, kept / file.name)
        (kept / "result.json").write_text(json.dumps(mine), encoding="utf-8")
        print(f"kept {len(mine)} shots in {kept}: {sum(r['ok'] for r in mine.values())} ok")


def spent(out):
    """Removes a job's raw frames once what is made of them is saved: each is the pixels uncompressed, so a folder of
    pages is gigabytes. Failed shots' screenshots and the finished pictures stay."""
    for file in [*out.glob("*.rgb"), *out.glob("*.numbers")]:
        file.unlink(missing_ok=True)


# One for the whole run, however many pages it has: composing goes on beside the games, which need the cores, and so does
# whoever is using this computer. A clip's own encoder is outside it (clips.py)
SAVERS = ThreadPoolExecutor(max_workers=2, thread_name_prefix="save")


class Early:
    """Starts a picture as soon as all its shots are written, while the game takes the rest. `finish` uses what is still
    true once the whole job is known."""

    def __init__(self, page, wanted):
        self.page, self.wanted = page, wanted
        self.pool, self.results, self.made = SAVERS, {}, {}

    def done(self, shot, result, out):
        self.results[shot] = result
        for picture, mine in self.wanted:
            ids = [each["id"] for each in mine]
            if shot in ids and all(each in self.results and self.results[each]["ok"] for each in ids):
                known = {each: self.results[each] for each in ids}
                self.made[picture["name"]] = (known, self.pool.submit(make, self.page, picture, mine, out, known))

    def of(self, picture, mine, out, results):
        """The finished picture of these results: the early one where nothing has changed since."""
        known, early = self.made.get(picture["name"], (None, None))
        if early and known == {shot["id"]: results[shot["id"]] for shot in mine}:
            return early
        if early:
            early.exception()   # it writes the same file
        return self.pool.submit(make, self.page, picture, mine, out, results)


def finish(page, wanted, out, results, early=None):
    """Saves a page's pictures that passed every check, and says what failed."""
    failed, ready, made, sheets, cursors = [], [], [], [], {}
    early = early or Early(page, wanted)
    for picture, mine in wanted:
        errors = [f"{shot['id']}: {results[shot['id']]['error']}" for shot in mine if not results[shot["id"]]["ok"]]
        failed += errors
        if not errors:
            ready.append((picture, mine))
    saving = [(picture, early.of(picture, mine, out, results)) for picture, mine in ready]
    for picture, file in saving:
        try:
            done, cursors[picture["name"]] = file.result()
            made.append((picture, done))
        except (ValueError, KeyError) as wrong:
            failed.append(f"{picture['name']}: {wrong}")
    mark("pictures composed and saved")
    matching = unchanged(page, made)
    mark("compared with the page's other pictures")
    failed += [f"{picture}: {what}" for picture, what in matching.items()]
    changed = []
    for picture, file in made:
        if picture["name"] in matching:
            continue
        final = page.images / file.name
        differs = not final.is_file() or not compose.looks_the_same(file, final)
        if os.environ.get("STUDIO_DRY"):
            # Everything but saving: which pictures a real take would replace
            if differs:
                changed.append(picture["name"])
                kept = Path(os.environ["STUDIO_DRY"]) / page.name.replace("/", "-") / file.name
                kept.parent.mkdir(parents=True, exist_ok=True)
                shutil.copyfile(file, kept)
        else:
            final.parent.mkdir(parents=True, exist_ok=True)
            if differs:
                shutil.copyfile(file, final)
                changed.append(picture["name"])
            record(page, picture, final, cursors[picture["name"]])
        # A dry run saves nothing, so a picture that's new isn't there
        shown = final if final.is_file() else file
        sheets.append((f"{picture['name']}  ({shown.stat().st_size // 1024} KB)", shown))
    mark("finished pictures copied")
    if sheets:
        sheet = WORK / "sheets" / f"{page.name}.png"
        sheet.parent.mkdir(parents=True, exist_ok=True)
        compose.contact_sheet(sheets, sheet)
        mark("contact sheet made")
        print(f"{len(sheets)} pictures taken, {sum(p.stat().st_size for _, p in sheets) // 1024} KB. "
              + (f"{len(changed)} changed: {', '.join(changed)}" if changed else "None of them changed"))
        print(f"look at them all in {sheet}")
    return failed


def look(name):
    """A scene's picture for scenes/README.md. If it has a `stage`, also the part that a stage can have behind it."""
    page = SimpleNamespace(name=f"the {name} scene", examples=[], list={"scene": name})
    place = scene(page.list)
    start(page)
    # In its world, even the flat one, which no blocks ask for
    out, results = play({**place, "world": True}, [{"id": "desktop", "crop": "screen"}], last=not stays("minecraft", False))
    if not results["desktop"]["ok"]:
        raise Trouble(results["desktop"]["error"])
    picture = compose.load(out / f"scene-{name}.png")
    # Whole, to lay behind the windows, and half for scenes/README.md
    whole = PICTURES / f"{'flat' if name == 'default' else name}.png"
    picture.save(whole, optimize=True)
    made = [whole, HERE / "scenes" / f"{name}.webp"]
    picture.resize((picture.width // 2, picture.height // 2), Image.LANCZOS).save(made[1], quality=90, method=6)
    crop = scene_list()[name].get("stage")
    if crop:
        left, top, width, height = crop
        made.append(ASSETS / "studio/textures" / f"{name}.png")
        # Two game pixels for each CSS pixel of a 180x126 stage
        picture.crop((left, top, left + width, top + height)).resize((360, 252), Image.LANCZOS).save(made[-1], optimize=True)
    print("look at", *made, sep="\n  ")


def alike(panels, where):
    """For a picture that says `identical = true`: its panels have to look exactly the same, every frame of a clip. It is the
    page's claim that a property does nothing, so the take fails when the property starts to, and says which panels."""
    if len(panels) < 2:
        raise ValueError("identical needs two panels or more to compare")
    for k in range(len(panels) - 1):
        for frame, (a, b) in enumerate(zip(panels[k], panels[k + 1])):
            if not compose.same(a, b):
                box = compose.difference(a, b)
                raise ValueError(f"panels {k + 1} and {k + 2} differ{where(frame)}, but `identical` says they don't"
                                 + (f": in {box}" if box else ""))



def label_size(picture, shots):
    """A label's CSS size. A picture taken at a bigger scale grows it, so it stays as big on the page."""
    return picture.get("label_size", 13) * shots[0].get("scale", compose.SCALE) / compose.SCALE

def make(page, picture, shots, out, results):
    """The finished picture, beside the shots until every check has passed, and whether it shows the cursor."""
    # The list's defaults count here as in its shots, such as `columns`
    picture = {**page.defaults, **picture}
    file = out / "finished" / page.name.replace("/", "-") / page.saved_as(picture)
    allowed, drawn = picture.get("cursor", True), []

    def taken(shot, frame=None):
        """What a shot looked like, with the cursor where its pointer was."""
        result = results[shot["id"]]
        plain = raws.load(raws.path(Path(result.get("dir", out)), shot["id"], frame))
        # The game leaves a still's pointer out of its result when it's away
        pointer = result.get("pointer") if frame is None else result["pointers"][frame]
        shown = engine_cursor.with_cursor(plain, pointer, picture.get("cursor_size", 1)) if allowed else plain
        if shown is not plain:
            drawn.append(shot["id"])
        return shown

    if "moment" in picture:
        clips.save_still(taken(shots[0], 1), file)
        return file, bool(drawn)
    if "moments" in picture:
        step = moment_step(picture)
        frames = [taken(shots[0], round(at / step)) for at, _ in picture["moments"]]
        clips.save_still(compose.comparison(frames, [label for _, label in picture["moments"]], picture.get("columns"),
                                        label_size(picture, shots)), file)
        return file, bool(drawn)
    if "frames" in results[shots[0]["id"]]:
        count, fps = results[shots[0]["id"]]["frames"], results[shots[0]["id"]]["fps"]
        panels = [clips.Frames(count, lambda i, shot=shot: taken(shot, i)) for shot in shots]
        if picture.get("identical"):
            alike(panels, lambda frame: f" at frame {frame}")
        frames = panels[0]
        if len(shots) > 1:
            labels = fitted(picture, shots, panels[0][0])
            frames = clips.Frames(count, lambda i: compose.comparison([panel[i] for panel in panels], labels, picture.get("columns"), label_size(picture, shots)))
        if picture.get("lossy") and picture.get("lossless"):
            raise ValueError("a clip is lossy or lossless, not both")
        if picture.get("fade"):
            frames = clips.faded(frames, round(picture["fade"] * fps))
        clips.save(frames, fps, file, quality=picture.get("quality" if file.suffix == ".avif" else "lossy"),
                   lossless=bool(picture.get("lossless")))
        return file, bool(drawn)
    panels = [compose.zoomed(taken(shot), picture.get("zoom", 1)) for shot in shots]
    if picture.get("edges"):
        panels = [compose.dashed(panel, results[shot["id"]]["places"][picture["edges"]]) for panel, shot in zip(panels, shots)]
    if picture.get("identical"):
        alike([[panel] for panel in panels], lambda frame: "")
    if len(panels) > 1:
        for i in range(len(panels) - 1):
            if not picture.get("identical") and compose.same(panels[i], panels[i + 1]):
                raise ValueError(f"panels {i + 1} and {i + 2} are exactly the same")
        done = compose.comparison(panels, fitted(picture, shots, panels[0]), picture.get("columns"), label_size(picture, shots))
    elif "outline" in picture:
        places = results[shots[0]["id"]]["places"]
        done = (compose.numbered(panels[0], places, picture["outline"], picture.get("list_columns", 1)) if picture.get("numbered")
                else compose.outlines(panels[0], places, picture["outline"]))
    elif "four_parts" in picture:
        parts = picture["four_parts"]
        done = compose.four_parts(panels[0], results[shots[0]["id"]]["places"][parts["element"]], parts.get("notes", {}))
    else:
        done = panels[0]
    clips.save_still(done, file)
    return file, bool(drawn)


# What each kind of picture uses from compose.py, besides the code every picture uses
DRAWS = {"panel": ["comparison", "columns_for"], "moments": ["comparison", "columns_for"], "numbered": ["numbered", "covers", "holds"],
         "outline": ["outlines"], "four_parts": ["four_parts", "outer_level"], "edges": ["dashed"]}
# Never part of a picture: the checks and the contact sheet
CHECKS = {"same", "looks_the_same", "difference", "contact_sheet"}


def composing(picture):
    """The source of compose.py that makes this picture: its shared code, then each function its kind uses."""
    import ast
    source = (HERE / "compose.py").read_text(encoding="utf-8").replace("\r\n", "\n")
    tree = ast.parse(source)
    named = {node.name: ast.get_source_segment(source, node) for node in tree.body if isinstance(node, ast.FunctionDef)}
    drawing = {name for names in DRAWS.values() for name in names} | CHECKS
    shared = [node for node in tree.body if not (isinstance(node, ast.FunctionDef) and node.name in drawing)]
    used = [name for key, names in DRAWS.items() if key in picture for name in names]
    if "numbered" in picture:
        used = [name for name in used if name != "outlines"]
    return "\n".join([ast.get_source_segment(source, node) or "" for node in shared] + [named[name] for name in sorted(set(used))])


def also_css(name, given):
    """An `also` stylesheet: its `css`, or its `file` from the repository, with its own `change`s."""
    css = given["css"] if "css" in given else read(ROOT / given["file"])
    for old, new in given.get("change", []):
        if css.count(old) != 1:
            raise Trouble(f"{name} changes {old!r}, which is in its other stylesheet {css.count(old)} times, not once")
        css = css.replace(old, new)
    return css


def moment_step(picture):
    """The time between a `moments` picture's frames: the smallest gap between the moments it names, and the first."""
    times = sorted({at for at, _ in picture["moments"]} | {0})
    return min(b - a for a, b in zip(times, times[1:]))


def labels(picture):
    """What a panel's label says: its own selector or CSS, or the words it's given. With `label_rule`, a panel with its own
    selector shows its whole rule, for panels that differ in both."""
    def label(panel):
        if "label" in panel:
            return panel["label"]
        if "look" in panel:
            return panel["look"]
        if "rules" in panel:
            return panel["rules"].strip()
        css = panel.get("css", "").strip()
        if "on" in panel and picture.get("label_rule") and css:
            return f"{panel['on']} {{ {css} }}"
        return panel["on"] if "on" in panel else css
    return [label(panel) for panel in picture["panel"]]


def fitted(picture, shots, panel):
    """The panels' labels. With `wrap`, one that's wider than its panel goes over several lines, a declaration to a line
    where that's enough and at its spaces where it isn't, so a long label never makes the cards small."""
    if not picture.get("wrap"):
        return labels(picture)
    face, room = compose.font(label_size(picture, shots), code=True), panel.size[0] - 12 * compose.SCALE

    def lines(line):
        if compose.width_of(line, face) <= room:
            return [line]
        out = []
        for part in re.split(r"(?<=;) ", line):
            for i, word in enumerate(part.split(" ")):
                longer = f"{out[-1]} {word}" if out and i else word
                if i and compose.width_of(longer, face) <= room:
                    out[-1] = longer
                else:
                    out.append(word)
        return out
    return ["\n".join(fit for line in label.split("\n") for fit in lines(line)) for label in labels(picture)]


def scenery(out, shots, results):
    """Fails each shot whose scenery isn't the first one's with the same crop, whatever is in the window."""
    first = {}
    for shot in shots:
        result = results[shot["id"]]
        if not result["ok"] or "frames" in result or not shot.get("around") or shot.get("crop", "window") != "window":
            continue
        picture = raws.load(raws.path(Path(result.get("dir", out)), shot["id"]))
        window = result["places"]["window"]
        # Glass also smooths the pixels just outside the window's edges
        inside = (round(window["x"]) - 2, round(window["y"]) - 2, round(window["x"] + window["width"]) + 2,
                  round(window["y"] + window["height"]) + 2)
        key = (result["x"], result["y"], result["width"], result["height"], inside)
        if key not in first:
            first[key] = (shot["id"], picture)
            continue
        differs = compose.difference(first[key][1], picture, inside)
        if differs:
            results[shot["id"]] = {**result, "ok": False, "error": f"the scenery around the window isn't the same as in "
                                                          f"{first[key][0]}: it differs in {differs}"}


def unchanged(page, made):
    """The pictures that look exactly like another on the page, and which, unless the shot list says they may. Pictures
    that weren't taken this time count too."""
    files = {picture["name"]: file for picture, file in made}
    matching, seen = {}, {}
    for picture in page.pictures:
        name = picture["name"]
        file = files.get(name, page.images / page.saved_as(picture))
        if picture.get("may_match") or not file.is_file():
            continue
        looks = hashlib.sha256(file.read_bytes()).digest()
        other = seen.setdefault(looks, name)
        if other != name and (name in files or other in files):
            taken, same = (name, other) if name in files else (other, name)
            matching[taken] = f"it's exactly the same as {same}"
    return matching


# ── What's out of date ───────────────────────────────────────────────────────────────────────────────────────────────

def read_lock(page):
    return json.loads(page.lock.read_text(encoding="utf-8")) if page.lock.is_file() else {}


def cursor_inputs():
    """Not part of every picture's inputs, so changing the cursor doesn't mean retaking pictures that don't show it."""
    return hashlib.sha256((HERE / "cursor.py").read_bytes().replace(b"\r\n", b"\n")).hexdigest()[:16]


def record(page, picture, file, shows_cursor):
    lock = read_lock(page)
    lock[picture["name"]] = {"inputs": page.inputs(picture), "file": hashlib.sha256(file.read_bytes()).hexdigest()[:16]}
    if shows_cursor:
        lock[picture["name"]]["cursor"] = cursor_inputs()
    known = {each["name"] for each in page.pictures}
    lock = {name: lock[name] for name in sorted(lock) if name in known}
    page.lock.write_text(json.dumps(lock, indent=1) + "\n", encoding="utf-8", newline="\n")


IMAGE = re.compile(r"!\[([^\]]*)\]\(([^)\s]+)\)|<img\b[^>]*>")


def damaged(files):
    """The files Git would store with different bytes: it changes the line endings of anything it takes for text."""
    names = "\n".join(file.relative_to(ROOT).as_posix() for file in files)
    stored, real = (subprocess.run(["git", "hash-object", "--stdin-paths", *flags], cwd=ROOT, input=names, text=True,
                                   capture_output=True, check=True).stdout.split() for flags in ([], ["--no-filters"]))
    return [file for file, a, b in zip(files, stored, real) if a != b]


def relock(names, why):
    """Marks pictures up to date without retaking them, after a change that can't alter what a reader sees, such as the
    labels' font file renamed with the same letters. Only a picture whose file is the one it was made as moves: one
    changed by hand, or never taken, stays out of date. `why` is the measurement that shows nothing visible changed."""
    if len(why.split()) < 6:
        raise Trouble("say why nothing a reader sees changed, as a measurement, in --why")
    moved, kept = 0, []
    for page in (Page(name) for name in names):
        lock = read_lock(page)
        for picture in page.pictures:
            final, was = page.images / page.saved_as(picture), lock.get(picture["name"])
            if not was or not final.is_file() or was["file"] != hashlib.sha256(final.read_bytes()).hexdigest()[:16]:
                kept.append(f"{page.name}: {picture['name']}")
                continue
            inputs = page.inputs(picture)
            if was["inputs"] != inputs:
                was["inputs"] = inputs
                moved += 1
        page.lock.write_text(json.dumps(lock, indent=1) + "\n", encoding="utf-8", newline="\n")
    print(f"{moved} pictures marked up to date, because {why}")
    if kept:
        print(f"{len(kept)} left as they were, because they were changed after they were made or never taken:",
              *kept, sep="\n  ")


def check(names):
    found = [f"{file.relative_to(ROOT).as_posix()} would be damaged in Git: it isn't binary in .gitattributes"
             for file in damaged(sorted(p for p in (HERE / "world").rglob("*") if p.is_file()))]
    for page in (Page(name) for name in names):
        say = lambda what: found.append(f"{page.name}: {what}")
        for problem in page.problems():
            say(problem)
        lock = read_lock(page)
        wanted = {page.saved_as(picture): picture for picture in page.pictures}
        for file, picture in wanted.items():
            final, was = page.images / file, lock.get(picture["name"])
            if not final.is_file():
                say(f"{file} hasn't been taken")
            elif (not was or was["inputs"] != page.inputs(picture)
                  or "cursor" in was and was["cursor"] != cursor_inputs()):
                say(f"{file} is out of date")
            elif was["file"] != hashlib.sha256(final.read_bytes()).hexdigest()[:16]:
                say(f"{file} was changed after it was made")
        # Clips that cut.py makes out of this page's own film
        cuts = PAGES / page.name / "cuts.toml"
        cut = {one["name"] + clips.ENDING for one in tomllib.loads(cuts.read_text(encoding="utf-8"))["cut"]} if cuts.is_file() else set()
        used = set()
        for m in IMAGE.finditer(page.text):
            alt, target = (m[1], m[2]) if m[2] else (attribute(m[0], "alt"), attribute(m[0], "src"))
            if not target or target.startswith("http"):
                continue
            file = (page.page.parent / target).resolve()
            if not file.is_file():
                say(f"the page shows {target}, which doesn't exist")
            if not alt.strip():
                say(f"{target} has no alt text")
            if file.parent == page.images.resolve():
                used.add(file.name)
                if file.name not in wanted and file.name not in cut:
                    say(f"the page shows {file.name}, which isn't in its shot list")
        for file in sorted(set(wanted) - used):
            say(f"no part of the page shows {file}")
        for problem in small_openings(page):
            say(problem)
        if page.images.is_dir():
            for file in damaged(sorted(p for p in page.images.iterdir() if p.is_file())):
                say(f"{file.name} would be damaged in Git: it isn't binary in .gitattributes")
            # The clips already converted for CrystalGUI-Docs wait beside their WebPs, ignored by Git
            waiting = {name.replace(".webp", ".avif") for name in {*wanted, *cut}} if clips.ENDING == ".webp" else set()
            for file in sorted(p.name for p in page.images.iterdir() if p.name not in {*wanted, *cut, *waiting}):
                say(f"{file} is in {page.images.name}/, but not in the shot list")
        if used and f"studio.py take {page.name}" not in page.text:
            say(f"the page doesn't say how to remake its pictures (studio.py take {page.name})")
    print("\n".join(found) if found else f"{len(names)} page(s): every picture is there and up to date")
    return 1 if found else 0


# The smallest a card in a reference page's opening picture may be shown, in the page's pixels (the user, from
# colours.md's: 344 by 163), and the widest the page's column shows a picture
OPENING_CARD = (340, 160)
COLUMN = 880


def card_size(file):
    """The size of a card in a finished picture, in the file's pixels: the longest run across, and down, of pixels that
    aren't the sheet's own colour behind the cards and their labels. Then the file's width."""
    with Image.open(file) as opened:
        pixels = np.asarray(opened.convert("RGB")).astype(int)
    on = np.abs(pixels - ImageColor.getrgb(compose.BACK)).max(axis=2) > 2

    def longest(mask):
        run, best = np.zeros(mask.shape[0], int), 0
        for column in mask.T:
            run = (run + 1) * column
            best = max(best, int(run.max()))
        return best

    return longest(on), longest(on.T), on.shape[1]


def small_openings(page):
    """The pictures above a reference page's first section whose cards are shown too small to see."""
    if not page.page.relative_to(ROOT).as_posix().startswith("docs/css/reference/"):
        return []
    found = []
    for m in IMAGE.finditer(page.text.split("\n## ")[0]):
        file = (page.page.parent / (m[2] or attribute(m[0], "src"))).resolve()
        # Another page's picture counts too: the reader sees it here
        if not file.is_file() or not file.is_relative_to(ROOT / "docs/images"):
            continue
        # `narrow`: cards the user asked for three across, which the column cannot show that big
        if any(p["name"] == file.stem and p.get("narrow") for p in page.pictures):
            continue
        across, down, whole = card_size(file)
        given = "" if m[2] else attribute(m[0], "width")
        scale = min(int(given or whole), COLUMN) / whole
        shown = round(across * scale), round(down * scale)
        if shown[0] < OPENING_CARD[0] or shown[1] < OPENING_CARD[1]:
            found.append(f"{file.name} opens the page with cards shown {shown[0]} by {shown[1]}, and they have to be "
                         f"{OPENING_CARD[0]} by {OPENING_CARD[1]} or more")
    return found


def attribute(tag, name):
    m = re.search(rf'\b{name}="([^"]*)"', tag)
    return m[1] if m else ""


# ── The command line ─────────────────────────────────────────────────────────────────────────────────────────────────

def main():
    for stream in (sys.stdout, sys.stderr):
        # Line by line, so a log has what went wrong after what came before it
        stream.reconfigure(encoding="utf-8", line_buffering=True)
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    commands = parser.add_subparsers(dest="command", required=True)
    # Pages, or folders of them, such as css/core: pages that can share a game do, each with its own copy of its mods
    one = commands.add_parser("take")
    one.add_argument("pages", nargs="+")
    one.add_argument("--only", nargs="+", default=[], metavar="NAME")
    one.add_argument("--keep-open", action="store_true", help="no longer needed: the game stays open for the next take")
    one.add_argument("--again", metavar="WHY", help="close the game you opened for other pages, and why these weren't in that take")
    one.add_argument("--close", action="store_true", help="close the game after the last shot: it closes itself otherwise, "
                     "after 30 minutes without a take (15 for Minecraft)")
    commands.add_parser("check").add_argument("pages", nargs="*")
    again = commands.add_parser("relock", help="mark pictures up to date without retaking them")
    again.add_argument("pages", nargs="*")
    again.add_argument("--why", required=True, help="the measurement that shows nothing a reader sees changed")
    proof = commands.add_parser("prove")
    proof.add_argument("page", help="a page, or `studio` for the studio itself")
    proof.add_argument("--keep-open", action="store_true", help="leave the game open")
    commands.add_parser("preview").add_argument("pages", nargs="+")
    commands.add_parser("scene").add_argument("name")
    commands.add_parser("start").add_argument("page")
    commands.add_parser("stop")
    commands.add_parser("list")
    args = parser.parse_args()
    try:
        if args.command in ("take", "prove", "scene"):
            args.keep_open = getattr(args, "keep_open", False)
            KEPT["open"], KEPT["close"] = args.keep_open, getattr(args, "close", False)
            AGAIN["why"] = getattr(args, "again", None)
            try:
                if args.command == "scene":
                    look(args.name)
                elif args.command == "take":
                    take(args.pages, args.only, args.keep_open)
                else:
                    return 1 if prove.prove(sys.modules[__name__], args.page, args.keep_open) else 0
            except InUse:
                args.keep_open = True
                raise
            finally:
                # It has usually closed by now. This also closes one that a problem left open
                for backend in sorted(USED):
                    use(backend)
                    up = json.loads((WORK / "started.json").read_text(encoding="utf-8")) if (WORK / "started.json").is_file() else {}
                    if not stays(up.get("backend"), args.keep_open) and (WORK / "ready").is_file():
                        if any(ours for _, ours in games(WORK)):
                            send("quit", {"quit": True})
                        closed()
                timeline()
        elif args.command == "check":
            return check(args.pages or page_names())
        elif args.command == "relock":
            relock(pages_named(args.pages) if args.pages else page_names(), args.why)
        elif args.command == "start":
            # Left open for takes of this page: the harness, unless a picture on it needs Minecraft
            KEPT["open"] = True
            opening = Page(args.page)
            minecraft = any(needs_minecraft(opening.shots(picture), scene(opening.list), opening)
                            for picture in opening.pictures if "same_as" not in picture)
            start(opening, "minecraft" if minecraft else "harness")
            timeline()
        elif args.command == "preview":
            for name in args.pages:
                page = ROOT / "docs" / f"{name}.md"
                if not page.is_file():
                    raise Trouble(f"there's no page at {page}")
                try:
                    print(*preview.preview(page, BASE / "preview" / name.replace("/", "-")), sep="\n")
                except ValueError as missing:
                    raise Trouble(str(missing)) from None
        elif args.command == "stop":
            stop()
        else:
            for name in page_names():
                page = Page(name)
                print(f"{name}: {len(page.pictures)} pictures, {sum(len(page.shots(p)) for p in page.pictures)} shots")
    except (Trouble, PageError) as trouble:
        print(trouble, file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
