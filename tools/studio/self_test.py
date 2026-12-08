"""The studio itself: each of its checks is broken on purpose, and has to catch it for the right reason.

Shots that should pass have to pass, and those after a broken one have to look exactly like the first. It's slow,
because some of these have to run out of time. Run it after changing the studio.
"""
import sys

import numpy as np
from PIL import Image

import compose
import raws

# Whose app and scene these use
PAGE = "css/introduction/09-finish-the-quest-panel"

WALL = "10 -60 -14 -10 -40 -14"
OVER, AWAY, TAB = ["point", "#accept"], ["away"], ["key", "tab"]
CLEAN = ["after-world", "after-bad-property", "after-bad-hover", "after-focused", "after-held", "after-pressed",
         "after-failures", "wall-gone", "end"]
# Each shot that has to fail, and what its error has to say
FAILS = {}


def shots(p):
    css = p.finished()

    def add(name, extra="", fails="", **more):
        if fails:
            FAILS[name] = fails
        p.shot(name, css + extra, **more)

    # The first, so nothing has opened an app yet
    p.shot("desktop-first", crop=[0, 0, 200, 200], around=0, app="")
    p.queued[-1].pop("app")
    p.queued[-1].pop("window")
    add("start")

    # The scene
    add("yaw", do=[["command", "tp @s 0.5 -57.0 0.5 90 0"]], fails="yaw")
    add("pitch", do=[["command", "tp @s 0.5 -57.0 0.5 180 10"]], fails="pitch")
    # A long settle takes real seconds too, so the game has heard by the picture
    add("time", do=[["command", "time set night"]], settle=60, fails="the time is 13")
    add("weather", do=[["command", "weather rain"]], fails="weather isn't clear")
    add("after-world")
    add("wall", do=[["command", f"fill {WALL} minecraft:stone"], ["wait", "1"]], fails="scenery")
    add("wall-gone", do=[["command", f"fill {WALL} minecraft:air"], ["wait", "1"]])

    # Names, and the CSS
    add("missing-point", do=[["point", "#nothing"]], fails="nothing matches '#nothing'")
    add("missing-measure", measure=[".nothing"], fails="nothing matches '.nothing'")
    add("bad-property", "\n.panel { boarder-radius: 3px; }\n", fails="is no style property")
    add("bad-property-again", "\n.panel { boarder-radius: 3px; }\n", fails="boarder-radius")
    add("after-bad-property")
    add("bad-value", "\n.title { font-size: 28; }\n", fails="which the property does not take")
    add("bad-border", "\n.panel { border: 2pxsolid red; }\n", fails="border")
    # Wrong only for what's hovered, so leaving it restyles with the bad sheet still in
    add("bad-hover", "\n#accept:hover { font-size: 28; }\n", do=[OVER], fails="which the property does not take")
    add("after-bad-hover")

    # Movement
    add("never-settles", "\n#accept { transform: rotate(0deg); transition: transform 2000s linear; }\n"
                         ".panel:hover #accept { transform: rotate(140000deg); }\n",
        do=[["point", ".title"]], fails="two pictures match")
    slow = "\n#accept:hover { background: #ff0000; }\n#accept { transition: background %s; }\n"
    add("slow", slow % "60s linear", do=[OVER], settle=62, measure=["#accept"])
    add("delayed", slow % "0.1s 5s linear", do=[OVER], measure=["#accept"])

    # A shot never starts with another one's focus, or what it held down
    for name, do in (("focused", [TAB]), ("held", [TAB, ["keydown", "space"]]), ("pressed", [["press", "#accept"]])):
        add(name, do=do)
        add(f"after-{name}")

    # Shots that can't be taken
    add("late-action", fails="isn't between its start and end", clip=(1.0, 10, [], [(2.0, AWAY)]))
    add("late-glide", fails="isn't between its start and end", clip=(1.0, 10, [], [(0.5, ["glide", "#accept", 0.9])]))
    add("glide-without-time", fails="how many seconds", clip=(1.0, 10, [], [(0.5, ["glide", "#accept"])]))
    add("off-screen-window", window=[-400, 80, 480, 360], fails="doesn't fit")
    add("crop-too-big", around=200, fails="doesn't fit")
    add("no-app", app="wolfquest:nothing", fails="no application is called")
    add("no-action", do=[["jump", "#accept"]], fails="no action is called jump")
    add("no-key", do=[["key", "hyper"]], fails="no key is called hyper")
    add("outside", do=[["point", "window", 20, 900]], fails="isn't inside 'window'")
    add("after-failures")

    # A moment, longer than the clock's longest step
    add("moment", slow % "2s linear", clip=(1.2, 1 / 0.6, [OVER]), measure=["#accept"])
    for name, more in (("enabled", {}), ("disabled", {"attrs": {"enabled": False}})):
        p.shot(name, ".stage { width: 100%; height: 100%; align-items: center; justify-content: center; }", crop=".example",
               around=10, scale=1, stage={"class": "stage", "children": [
                   {"kind": "button", "class": "example", "text": "Accept", **more}]})
    add("end")
    p.warnings.update(FAILS)


def claims(p):
    studio = p.studio
    print("-- shots that have to look exactly like the first")
    for name in CLEAN:
        p.same(name, "start", "the same")
    for name in ("focused", "held", "pressed"):
        p.differs(name, "start", "it does change something, so the one after proves it was undone")

    print("-- movement")
    p.is_colour("slow", "#accept", "#ff0000", "a minute's transition is at its end")
    p.is_colour("delayed", "#accept", "#ff0000", "a delayed one was waited for")
    start, middle = p.colour("moment", "#accept", frame=0), p.colour("moment", "#accept", frame=1)
    channels = lambda colour: [int(colour[i:i + 2], 16) for i in (1, 3, 5)]
    want = [a + (b - a) * 0.3 for a, b in zip(channels(start), (255, 0, 0))]
    p.ok(all(abs(a - b) <= 1 for a, b in zip(channels(middle), want)),
         f"0.6 s into a 2 s change, it's 30% of the way ({start} to {middle})")
    p.differs("enabled", "disabled", "attrs disables the button")

    print("-- which differences keep the saved picture")
    saved = raws.load(raws.path(p.out, "start"))
    for what, pixels, by, keeps in (("64 pixels by one step", 64, 1, True), ("65 pixels by one step", 65, 1, True),
                                    ("one pixel by two steps", 1, 2, False)):
        changed = np.asarray(saved).astype(int).reshape(-1, 3).copy()
        changed[:pixels] += np.where(changed[:pixels] >= by, -by, by)
        old, new = p.out / "old.webp", p.out / "new.webp"
        compose.save(saved, old)
        compose.save(Image.fromarray(changed.reshape(np.asarray(saved).shape).astype(np.uint8)), new)
        p.ok(compose.looks_the_same(new, old) == keeps, f"{what}: {'keeps' if keeps else 'replaces'} it")

    print("-- the desktop covered, which a shot has to notice and the next one undo")
    base = next(shot for shot in p.queued if shot["id"] == "start")
    # Minecraft's death screen goes in front of the desktop
    _, results = studio.play(studio.scene(p.page.list), [
        {**base, "id": "covered", "do": [["command", "gamemode survival"], ["command", "kill @s"]], "settle": 60},
        {**base, "id": "uncovered"}])
    p.ok(results["covered"].get("error", "").startswith("the desktop isn't open"), "a covered desktop fails its shot")
    # The player is still dead, which can change the scenery. What matters is that the desktop came back
    p.ok("desktop" not in results["uncovered"].get("error", ""), "the next shot gets the desktop back")

    print("-- the wrong game size, which takes 20 seconds")
    _, results = studio.play({**studio.scene(p.page.list), "asks": [2000, 1280]},
                             [{**base, "id": "size"}], last=True)
    p.ok("not [2000,1280]" in results["size"].get("error", ""), "a resized game fails")
    sys.stdout.flush()
