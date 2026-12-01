"""The docs' picture studio. One game takes every picture it's asked for, and this makes them and checks them.

    python tools/studio/studio.py take css/introduction            # every picture on a page, or on several
    python tools/studio/studio.py take css/introduction --only gap # only some, by name
    python tools/studio/studio.py check                            # what's missing, out of date or damaged; no game
    python tools/studio/studio.py prove css/introduction           # what a page says, checked in the game
    python tools/studio/studio.py preview css/introduction         # the page as a reader sees it; no game
    python tools/studio/studio.py start | stop | list

The game closes after the last shot, unless it's given --keep-open. Restart it after changing any Java. README.md says
what a shot list can do.
"""
import argparse
import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
import time
import tomllib
from pathlib import Path

import compose
import preview
import prove
from lesson import Lesson, PageError

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
SHOTS = HERE / "shots"
NODE, GAME_DIR = "forge:1.20.1", "studio"
RUN = ROOT / "runtime/mc/modern/forge/versions/1.20.1/runs" / GAME_DIR
WORK = ROOT / "build/studio"
SAID = re.compile(r"/(WARN|ERROR|FATAL)\] \[([^\]]*?)/?\]: (.*)")
# A game from any launcher: only one may run while the build's own files are in use
GAMES = "devlaunch|KnotClient|GradleStart|NewLaunch|BootstrapLauncher|clientRunProgramArgs"
START_SECONDS, SHOT_SECONDS = 1200, 60
# The game's size, in its own pixels: the smallest desktop at scale 2, so it fits on most screens and nothing shrinks it
SCREEN = (2048, 1280)


class Trouble(Exception):
    """Said to whoever ran it, with no stack trace."""


# ── Shot lists ───────────────────────────────────────────────────────────────────────────────────────────────────────

class Page:
    """One page's shot list, and what each of its pictures needs taken."""

    def __init__(self, name):
        self.name = name
        self.file = SHOTS / f"{name}.toml"
        if not self.file.is_file():
            raise Trouble(f"there's no shot list at {self.file}")
        self.list = tomllib.loads(self.file.read_text(encoding="utf-8"))
        self.page = ROOT / self.list["page"]
        self.images = ROOT / self.list["images"]
        self.lock = self.file.with_suffix(".lock.json")
        self.text = self.page.read_text(encoding="utf-8").replace("\r\n", "\n")
        self.examples = self.list.get("examples", [])
        self.defaults = self.list.get("defaults", {})
        self.lesson = Lesson(self.text, self.list["lesson"]) if "lesson" in self.list else None
        self.pictures = self.list.get("picture", [])
        names = [picture["name"] for picture in self.pictures]
        twice = {name for name in names if names.count(name) > 1}
        if twice:
            raise Trouble(f"{self.file.name} names {', '.join(sorted(twice))} twice")

    def example(self):
        return ROOT / "examples" / self.examples[0]

    def problems(self):
        return self.lesson.problems(self.example()) if self.lesson else []

    def picture(self, name):
        for picture in self.pictures:
            if picture["name"] == name:
                return picture
        raise Trouble(f"{self.file.name} has no picture called {name}")

    def shots(self, picture):
        """The shots a picture is made from: one, or one for each panel of a comparison."""
        base = {**self.defaults, **{k: v for k, v in picture.items() if k not in NOT_SHOT}}
        if "of" in picture:
            return self.shots({**self.picture(picture["of"]), **{k: picture[k] for k in ("name", "crop", "around") if k in picture},
                               "measure": measured(picture)})
        panels = picture.get("panel") or [{}]
        out = []
        for i, panel in enumerate(panels):
            shot = {**base, **{k: v for k, v in panel.items() if k not in ("css", "label")}}
            shot["id"] = "--".join([self.name.replace("/", "-"), picture["name"]] + ([str(i + 1)] if len(panels) > 1 else []))
            if shot.get("app") == "":
                # The desktop, with nothing open
                for key in ("app", "sheet", "window"):
                    shot.pop(key, None)
            if "moment" in picture:
                # A clip's second frame, which is always exactly this long after what starts it
                shot["clip"] = {"seconds": 2 * picture["moment"], "fps": 1 / picture["moment"], "start": picture["start"]}
            css = self.css(picture, panel)
            sheet = "studio:stage" if "stage" in shot else shot.pop("sheet", None)
            shot.pop("sheet", None)
            if css is not None:
                if not sheet:
                    raise Trouble(f"{picture['name']} has CSS but no sheet to put it in")
                shot["sheets"] = {sheet: css}
            if "stage" in shot:
                shot["stage"] = stage(shot["stage"])
                shot.pop("app", None)
            if "measure" in picture:
                shot["measure"] = measured(picture)
            out.append(shot)
        return out

    def css(self, picture, panel):
        css = None
        if "step" in picture:
            css = self.lesson.css(picture["step"])
            for old, new in picture.get("change", []):
                if css.count(old) != 1:
                    raise Trouble(f"{picture['name']} changes {old!r}, which is in step {picture['step']} {css.count(old)} times")
                css = css.replace(old, new)
        if picture.get("answer"):
            css = self.lesson.answer(max(self.lesson.steps), "" if picture["answer"] is True else picture["answer"])
        if "css" in picture:
            css = picture["css"]
        if "css" in panel:
            # The label is the CSS, exactly: one rule for the element the comparison is about
            if "label" in panel:
                raise Trouble(f"a panel of {picture['name']} has CSS and a label: the CSS is its label")
            lines = "\n".join(f"    {line.strip()}" for line in panel["css"].strip().split("\n"))
            css = (css or "") + f"\n{picture['on']} {{\n{lines}\n}}\n"
        return css

    def inputs(self, picture):
        """A hash of everything that decides how a picture looks: what makes it out of date."""
        # Not lesson.py: the CSS it makes is in the shots
        files = [HERE / "compose.py", HERE / "scenes.toml", HERE / "game-options.txt"]
        for example in self.examples:
            # A lesson's sheet is the shot's own, so the finished one doesn't decide how a step looks
            files += [p for p in (ROOT / "examples" / example / "src/main").rglob("*")
                      if p.is_file() and not (self.lesson and p.as_posix().endswith(self.list["lesson"]["finished"]))]
        digest = hashlib.sha256(json.dumps([self.shots(picture), picture, scene(self.list)], sort_keys=True).encode())
        for file in sorted(files):
            digest.update(file.relative_to(ROOT).as_posix().encode())
            digest.update(file.read_bytes().replace(b"\r\n", b"\n"))
        return digest.hexdigest()[:16]


NOT_SHOT = {"name", "panel", "css", "step", "answer", "on", "columns", "outline", "numbered", "four_parts", "same_as", "of", "measure",
            "moment", "start", "change"}


def measured(picture):
    """What a picture's labels point at."""
    wanted = list(picture.get("measure", []))
    wanted += [label["element"] for label in picture.get("outline", [])]
    if "four_parts" in picture:
        wanted.append(picture["four_parts"]["element"])
    return list(dict.fromkeys(wanted))


def stage(root):
    """A stage from a shot list, as the UI document the game reads; a string is a saved document's path."""
    if isinstance(root, str):
        return json.loads((ROOT / root).read_text(encoding="utf-8"))

    def node(of):
        out = {"kind": of.get("kind", "element")}
        out.update({key: of[key] for key in ("id", "class") if key in of})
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


def scene(shot_list):
    scenes = tomllib.loads((HERE / "scenes.toml").read_text(encoding="utf-8"))
    name = shot_list.get("scene", "default")
    if name not in scenes:
        raise Trouble(f"scenes.toml has no scene called {name}")
    return {"name": name, "screen": SCREEN, **scenes[name]}


def page_names():
    return sorted(p.relative_to(SHOTS).with_suffix("").as_posix() for p in SHOTS.rglob("*.toml"))


# ── The game ─────────────────────────────────────────────────────────────────────────────────────────────────────────

def games():
    """Every Minecraft running, as (process id, whether it's the studio's)."""
    script = ("Get-CimInstance Win32_Process -Filter \"Name='java.exe' or Name='javaw.exe'\" | "
              f"Where-Object {{ $_.CommandLine -match '{GAMES}' -and $_.CommandLine -notmatch 'GradleDaemon|GradleWrapper' }} | "
              "ForEach-Object { \"$($_.ProcessId) $($_.CommandLine -match 'crystalgui.studio.folder')\" }")
    if os.name != "nt":
        return []
    said = subprocess.run(["powershell", "-NoProfile", "-Command", script], capture_output=True, text=True).stdout
    return [(int(pid), ours == "True") for pid, ours in (line.split() for line in said.splitlines() if line.strip())]


def gradle():
    return str(ROOT / ("gradlew.bat" if os.name == "nt" else "gradlew"))


def running():
    return (WORK / "ready").is_file() and any(ours for _, ours in games())


def start(examples):
    if running():
        up = json.loads((WORK / "started.json").read_text(encoding="utf-8"))["examples"]
        if set(examples) <= set(up):
            return
        raise Trouble(f"the studio is up without {', '.join(sorted(set(examples) - set(up)))}. Run `studio.py stop`, then try again")
    others = [pid for pid, ours in games() if not ours]
    if others:
        print(f"another game is open (process {', '.join(map(str, others))}). If this build changes files it's using, it "
              "may need restarting")
    for leftover in ("ready", "inbox", "out", "assets"):
        path = WORK / leftover
        shutil.rmtree(path) if path.is_dir() else path.unlink(missing_ok=True)
    for folder in ("inbox", "out", "assets"):
        (WORK / folder).mkdir(parents=True)
    prepare_game_folder()
    (WORK / "started.json").write_text(json.dumps({"examples": examples}), encoding="utf-8")
    flags = {"crystalgraphics.demo": "false", "crystalgraphics.gauntlet": "crystalgui:studio",
             "crystalgraphics.gauntlet.out": WORK / "run", "crystalgraphics.gauntlet.world": "studio",
             "crystalgui.studio.idleMinutes": "5", "crystalgui.studio.folder": WORK, "crystalgraphics.resourceOverrideDirs": WORK,
             # Nobody else's saved file changes a picture: the studio reloads its own sheets
             "crystalgraphics.hotReload": "false",
             # Each game frame is a frame of every document
             "crystalgui.ui.async": os.environ.get("STUDIO_ASYNC", "false"), "crystalgui.ui.sequence": "true",
             "crystalgui.ui.screenScale": compose.SCALE}
    command = [gradle(), f":runtime:mc:modern:{NODE}:runClient",
               f"-PcgExample={','.join(examples) or 'none'}", f"-PcgGameDir={GAME_DIR}", "--console=plain",
               *(f"-D{name}={value}" for name, value in flags.items())]
    log = WORK / "gradle.log"
    print(f"starting the game; its build is in {log}")
    with log.open("w", encoding="utf-8") as out:
        game = subprocess.Popen(command, cwd=ROOT, stdout=out, stderr=subprocess.STDOUT, stdin=subprocess.DEVNULL)
    began = time.monotonic()
    while not (WORK / "ready").is_file():
        if game.poll() is not None:
            raise Trouble(f"the game stopped before it was ready:\n{tail(log)}\n{tail(RUN / 'logs/latest.log')}")
        if time.monotonic() - began > START_SECONDS:
            raise Trouble(f"the game wasn't ready after {START_SECONDS} seconds; see {log}")
        time.sleep(0.1)
    print(f"the game is ready ({time.monotonic() - began:.0f} s)")


def prepare_game_folder():
    """The same settings and world every time. Shader and font caches stay, since they don't change a picture."""
    RUN.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(HERE / "game-options.txt", RUN / "options.txt")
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


def stop():
    if not running():
        print("the studio isn't up")
        return
    send("quit", {"quit": True})
    closed()


def closed():
    """Waits for a game that has been told to close."""
    for _ in range(60):
        if not any(ours for _, ours in games()):
            (WORK / "ready").unlink(missing_ok=True)
            print("the studio has closed")
            return
        time.sleep(1)
    raise Trouble("the studio was told to close, and is still open after a minute")


def send(name, job):
    part = WORK / "inbox" / f"{name}.part"
    part.write_text(json.dumps(job), encoding="utf-8")
    part.replace(part.with_suffix(".json"))


def tail(path, lines=25):
    return "\n".join(path.read_text(encoding="utf-8", errors="replace").splitlines()[-lines:]) if path.is_file() else ""


def play(scene_, shots, last=False):
    """Sends one job and waits for it: its folder and each shot's result, with what the log says about that shot. After
    the last job, the game closes by itself, without waiting for anything here."""
    name = time.strftime("%Y%m%d-%H%M%S")
    log = RUN / "logs/latest.log"
    before = log.stat().st_size if log.is_file() else 0
    send(name, {"scene": scene_, "shots": shots})
    if last:
        # The game takes jobs in the order of their names, and this one comes after any date
        send("quit", {"quit": True})
    out, began = WORK / "out" / name, time.monotonic()
    limit, looked = 180 + SHOT_SECONDS * len(shots), began
    while not (out / "result.json").is_file():
        # games() starts PowerShell, so it's asked far less often than the folder is
        if time.monotonic() - looked > 5:
            # It can finish and close while games() looks, so its results are looked for again
            if not any(ours for _, ours in games()) and not (out / "result.json").is_file():
                raise Trouble(f"the game closed before it finished:\n{tail(log)}")
            looked = time.monotonic()
        if time.monotonic() - began > limit:
            raise Trouble(f"{len(shots)} shots weren't finished after {limit} seconds:\n{tail(log)}")
        time.sleep(0.1)
    took = time.monotonic() - began
    print(f"{len(shots)} shots in {took:.1f} s ({took / len(shots):.2f} s each)")
    results = json.loads((out / "result.json").read_text(encoding="utf-8"))
    with log.open("rb") as f:
        f.seek(before)
        said = f.read().decode("utf-8", errors="replace").splitlines()
    for shot, lines in warnings(said).items():
        if shot in results and lines:
            why = [] if results[shot]["ok"] else [results[shot]["error"]]
            results[shot] = {**results[shot], "ok": False,
                             "error": "; ".join(why + ["the log has a warning: " + " | ".join(lines[:6])])}
    return out, results


def warnings(log):
    """What's wrong while each shot played: any warning from CrystalGUI, such as a style it can't read, and any error
    from CrystalGraphics. Its warnings are mostly about speed, which doesn't change a picture."""
    out, shot = {}, None
    for line in log:
        if "[studio] begin " in line:
            shot = line.split("[studio] begin ", 1)[1].strip()
            out[shot] = []
        elif "[studio] end " in line:
            shot = None
        elif shot and (said := SAID.search(line)) and not said[3].startswith("[studio]"):
            level, logger, text = said.groups()
            gui = re.search(r"crystal_?gui", logger, re.I)
            graphics = re.match(r"Cg[A-Z]|CrystalGraphics|com\.crystalgraphics", logger)
            if gui or graphics and level != "WARN":
                out[shot].append(text[:300])
    return out


# ── Taking pictures ──────────────────────────────────────────────────────────────────────────────────────────────────

def take(names, only, keep_open=False):
    pages = [Page(name) for name in names]
    troubles = [f"{page.name}: {problem}" for page in pages for problem in page.problems()]
    if troubles:
        raise Trouble("\n".join(troubles))
    known = {picture["name"] for page in pages for picture in page.pictures}
    if set(only) - known:
        raise Trouble(f"no picture is called {', '.join(sorted(set(only) - known))}")
    start(sorted({example for page in pages for example in page.examples}))

    failed, made, sheets = [], [], []
    by_scene = {}
    for page in pages:
        by_scene.setdefault(scene(page.list)["name"], []).append(page)
    groups = list(by_scene.values())
    for group in groups:
        wanted = [(page, picture) for page in group for picture in page.pictures
                  if "same_as" not in picture and (not only or picture["name"] in only)]
        shots = [shot for page, picture in wanted for shot in page.shots(picture)]
        out, results = play(scene(group[0].list), shots, last=not keep_open and group is groups[-1])
        scenery(out, shots, results)
        for page, picture in wanted:
            mine = page.shots(picture)
            errors = [f"{shot['id']}: {results[shot['id']]['error']}" for shot in mine if not results[shot["id"]]["ok"]]
            if errors:
                failed += errors
                continue
            try:
                file = make(page, picture, mine, out, results)
            except (ValueError, KeyError) as wrong:
                failed.append(f"{page.name} {picture['name']}: {wrong}")
                continue
            made.append((page, picture, file))
        failed += unchanged(group, made)
    stay = [item for item in made if not any(line.startswith(f"{item[0].name} {item[1]['name']}:") for line in failed)]
    kept = 0
    for page, picture, file in stay:
        final = page.images / file.name
        final.parent.mkdir(parents=True, exist_ok=True)
        if final.is_file() and compose.looks_the_same(file, final):
            kept += 1
        else:
            shutil.copyfile(file, final)
        record(page, picture, final)
        sheets.append((f"{picture['name']}  ({final.stat().st_size // 1024} KB)", final))
    if sheets:
        sheet = WORK / "contact-sheet.png"
        compose.contact_sheet(sheets, sheet)
        print(f"{len(sheets)} pictures taken, {kept} of them unchanged, {sum(p.stat().st_size for _, p in sheets) // 1024} KB. Look at them all in {sheet}")
    if failed:
        raise Trouble(f"{len(failed)} failed, so their pictures weren't changed:\n  " + "\n  ".join(failed))


def make(page, picture, shots, out, results):
    """The finished picture, beside the shots until every check has passed."""
    file = out / "finished" / page.name.replace("/", "-") / f"{picture['name']}.webp"
    if "moment" in picture:
        compose.save(compose.load(out / f"{shots[0]['id']}-0001.png"), file)
        return file
    if "frames" in results[shots[0]["id"]]:
        count, fps = results[shots[0]["id"]]["frames"], results[shots[0]["id"]]["fps"]
        panels = [[compose.load(out / f"{shot['id']}-{i:04}.png") for i in range(count)] for shot in shots]
        frames = panels[0] if len(shots) == 1 else [
            compose.comparison([panel[i] for panel in panels], labels(picture), picture.get("columns")) for i in range(count)]
        compose.save_clip(frames, fps, file)
        return file
    panels = [compose.load(out / f"{shot['id']}.png") for shot in shots]
    if len(panels) > 1:
        for i in range(len(panels) - 1):
            if compose.same(panels[i], panels[i + 1]):
                raise ValueError(f"panels {i + 1} and {i + 2} are exactly the same")
        done = compose.comparison(panels, labels(picture), picture.get("columns"))
    elif "outline" in picture:
        draw = compose.numbered if picture.get("numbered") else compose.outlines
        done = draw(panels[0], results[shots[0]["id"]]["places"], picture["outline"])
    elif "four_parts" in picture:
        parts = picture["four_parts"]
        done = compose.four_parts(panels[0], results[shots[0]["id"]]["places"][parts["element"]], parts.get("notes", {}))
    else:
        done = panels[0]
    compose.save(done, file)
    return file


def labels(picture):
    """What a panel's label says: its own CSS, or the words it's given."""
    return [panel.get("label", panel.get("css", "").strip()) for panel in picture["panel"]]


def scenery(out, shots, results):
    """Fails each shot whose scenery isn't the first one's with the same crop, whatever is in the window."""
    first = {}
    for shot in shots:
        result = results[shot["id"]]
        if not result["ok"] or "frames" in result or not shot.get("around") or shot.get("crop", "window") != "window":
            continue
        picture = compose.load(out / f"{shot['id']}.png")
        window = result["places"]["window"]
        inside = (round(window["x"]), round(window["y"]), round(window["x"] + window["width"]),
                  round(window["y"] + window["height"]))
        key = (result["x"], result["y"], result["width"], result["height"], inside)
        if key not in first:
            first[key] = (shot["id"], picture)
            continue
        differs = compose.difference(first[key][1], picture, inside)
        if differs:
            results[shot["id"]] = {**result, "ok": False, "error": f"the scenery around the window isn't the same as in "
                                                          f"{first[key][0]}: it differs in {differs}"}


def unchanged(pages, made):
    """No two of a page's pictures can look exactly the same, unless the shot list says so. Pictures that weren't taken
    this time count too."""
    failed = []
    for page in pages:
        files = {picture["name"]: file for of, picture, file in made if of is page}
        seen = {}
        for picture in page.pictures:
            name = picture["name"]
            file = files.get(name, page.images / f"{name}.webp")
            if picture.get("may_match") or not file.is_file():
                continue
            looks = hashlib.sha256(file.read_bytes()).digest()
            if looks in seen and (name in files or seen[looks] in files):
                failed.append(f"{page.name} {name if name in files else seen[looks]}: it's exactly the same as "
                              f"{seen[looks] if name in files else name}")
            seen.setdefault(looks, name)
    return failed


# ── What's out of date ───────────────────────────────────────────────────────────────────────────────────────────────

def read_lock(page):
    return json.loads(page.lock.read_text(encoding="utf-8")) if page.lock.is_file() else {}


def record(page, picture, file):
    lock = read_lock(page)
    lock[picture["name"]] = {"inputs": page.inputs(picture), "file": hashlib.sha256(file.read_bytes()).hexdigest()[:16]}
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


def check(names):
    found = [f"{file.relative_to(ROOT).as_posix()} would be damaged in Git: it isn't binary in .gitattributes"
             for file in damaged(sorted(p for p in (HERE / "world").rglob("*") if p.is_file()))]
    for page in (Page(name) for name in names):
        say = lambda what: found.append(f"{page.name}: {what}")
        for problem in page.problems():
            say(problem)
        lock = read_lock(page)
        wanted = {f"{picture['name']}.webp": picture for picture in page.pictures}
        for file, picture in wanted.items():
            final, was = page.images / file, lock.get(picture["name"])
            if not final.is_file():
                say(f"{file} hasn't been taken")
            elif not was or was["inputs"] != page.inputs(picture):
                say(f"{file} is out of date")
            elif was["file"] != hashlib.sha256(final.read_bytes()).hexdigest()[:16]:
                say(f"{file} was changed after it was made")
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
                if file.name not in wanted:
                    say(f"the page shows {file.name}, which isn't in its shot list")
        for file in sorted(set(wanted) - used):
            say(f"no part of the page shows {file}")
        if page.images.is_dir():
            for file in damaged(sorted(p for p in page.images.iterdir() if p.is_file())):
                say(f"{file.name} would be damaged in Git: it isn't binary in .gitattributes")
            for file in sorted(p.name for p in page.images.iterdir() if p.name not in wanted):
                say(f"{file} is in {page.images.name}/, but not in the shot list")
        if used and f"studio.py take {page.name}" not in page.text:
            say(f"the page doesn't say how to remake its pictures (studio.py take {page.name})")
    print("\n".join(found) if found else f"{len(names)} page(s): every picture is there and up to date")
    return 1 if found else 0


def attribute(tag, name):
    m = re.search(rf'\b{name}="([^"]*)"', tag)
    return m[1] if m else ""


# ── The command line ─────────────────────────────────────────────────────────────────────────────────────────────────

def main():
    for stream in (sys.stdout, sys.stderr):
        stream.reconfigure(encoding="utf-8")
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    commands = parser.add_subparsers(dest="command", required=True)
    one = commands.add_parser("take")
    one.add_argument("pages", nargs="+")
    one.add_argument("--only", nargs="+", default=[], metavar="NAME")
    one.add_argument("--keep-open", action="store_true", help="leave the game open for more pictures")
    commands.add_parser("check").add_argument("pages", nargs="*")
    proof = commands.add_parser("prove")
    proof.add_argument("pages", nargs="+")
    proof.add_argument("--keep-open", action="store_true", help="leave the game open")
    commands.add_parser("preview").add_argument("pages", nargs="+")
    commands.add_parser("start").add_argument("pages", nargs="+")
    commands.add_parser("stop")
    commands.add_parser("list")
    args = parser.parse_args()
    try:
        if args.command in ("take", "prove"):
            try:
                if args.command == "take":
                    take(args.pages, args.only, args.keep_open)
                else:
                    return 1 if prove.prove(sys.modules[__name__], args.pages, args.keep_open) else 0
            finally:
                # It has usually closed by now. This also closes one that a problem left open
                if not args.keep_open and (WORK / "ready").is_file():
                    if any(ours for _, ours in games()):
                        send("quit", {"quit": True})
                    closed()
        elif args.command == "check":
            return check(args.pages or page_names())
        elif args.command == "start":
            start(sorted({example for name in args.pages for example in Page(name).examples}))
        elif args.command == "preview":
            for name in args.pages:
                page = ROOT / "docs" / f"{name}.md"
                if not page.is_file():
                    raise Trouble(f"there's no page at {page}")
                try:
                    print(*preview.preview(page, WORK / "preview" / name.replace("/", "-")), sep="\n")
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
