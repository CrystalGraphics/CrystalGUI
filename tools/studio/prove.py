"""Checks what a page says against the real game: its colours, its sizes, its pixels and its log.

`studio.py prove <page>` plays `pages/<page>/proof.py`. A proof lists its shots, and they're all taken in
one game. Then it says what has to be true of them. It never changes a picture.

    def shots(p):
        p.shot("rest", p.css(1))
        p.shot("hover", p.css(1), do=[["point", "#accept"]])
        p.shot("misspelled", p.css(1).replace(":hover", ":hovr"), warns="Dropping the rule for '#accept")

    def claims(p):
        p.is_colour("hover", "#accept", "#f0c865", "pointing at the button makes it lighter")
        p.differs("hover", "rest", "the button changes")
        p.same("misspelled", "rest", "and the other rules still work")

Read a page's CSS from the page, never a copy, so a change to the page is proved too. Two things to know:
  * a shot has to pass, with no warnings. With `warns`, it has to fail, and say that
  * `across` and `down` are parts of an element's size, so 0.1, 0.5 is near its left side, halfway down
"""
import importlib.util

import numpy as np

import compose
import raws
from lesson import PageError


class Proof:
    def __init__(self, page, studio):
        self.page, self.studio = page, studio
        self.defaults = {key: value for key, value in page.defaults.items() if key in ("app", "window")}
        self.sheet = page.defaults.get("sheet")
        self.queued, self.warnings, self.results = [], {}, {}
        self.out, self.wrong, self.pixels = None, 0, {}

    # ── Shots ──

    def css(self, step):
        """A lesson's whole stylesheet, as it is after a step."""
        return self.page.lesson.css(step)

    def finished(self):
        """A lesson's whole stylesheet, as it is after its last step."""
        return self.css(max(self.page.lesson.steps))

    def answer(self, name=""):
        """A lesson's finished stylesheet, with the rules in one of its answers."""
        return self.page.lesson.answer(name)

    def asked(self, selector):
        """A rule that a lesson's Try it yourself shows before its answers, such as one readers have to explain."""
        found = [text for name, text in self.page.lesson.asked() if name == selector]
        if len(found) != 1:
            raise PageError(f"Try it yourself shows {len(found)} rules for {selector}, not one")
        return found[0] + "\n"

    def section(self, heading=""):
        """A task page's whole example, with a variation's CSS put into it."""
        return self.page.guide.css(heading)

    def swap(self, css, old, new):
        """`css` with `old`, which has to be there exactly once, changed to `new`."""
        if css.count(old) != 1:
            raise self.studio.Trouble(f"{old!r} is in the CSS {css.count(old)} times, not once")
        return css.replace(old, new)

    def shot(self, name, css=None, do=(), crop="window", around=28, clip=None, warns="", measure=(), **more):
        """Queues a shot. `clip` is (seconds, frames a second, what starts it), and can end with what happens later.
        `more` is anything a shot can have."""
        shot = {"id": name, **self.defaults, "crop": crop, "around": around, "do": [list(action) for action in do],
                "measure": list(measure), **more}
        if "stage" in shot:
            shot["stage"] = self.studio.stage(shot["stage"])
            shot.pop("app", None)
        if shot.get("presents") == "screen":
            shot.pop("window", None)
        if css is not None:
            shot["sheets"] = {"studio:stage" if "stage" in shot else self.sheet: css}
        if clip:
            shot["clip"] = {"seconds": clip[0], "fps": clip[1], "start": [list(action) for action in clip[2]],
                            "later": [[at, list(action)] for at, action in (clip[3] if len(clip) > 3 else ())]}
        if warns:
            self.warnings[name] = warns
        self.queued.append(shot)

    def play(self, last):
        # Each alone: a proof compares one shot with another
        self.out, self.results = self.studio.play(self.studio.picture_of(self.studio.scene(self.page.list)),
                                                  [{**shot, "solo": True} for shot in self.queued], last)
        self.studio.scenery(self.out, self.queued, self.results)
        for shot in self.queued:
            name, result = shot["id"], self.results[shot["id"]]
            expected = self.warnings.get(name)
            if expected:
                self.ok(not result["ok"] and expected in result["error"], f"{name} fails, and says {expected!r}"
                        + ("" if not result["ok"] and expected in result["error"] else f", not {result.get('error', 'nothing')[:200]!r}"))
            elif not result["ok"]:
                self.ok(False, f"{name} wasn't taken: {result['error'][:300]}")

    # ── What the shots show ──

    def picture(self, shot, frame=None):
        name = shot if frame is None else f"{shot}-{frame:04}"
        if name not in self.pixels:
            self.pixels[name] = np.asarray(raws.load(raws.path(self.out, name))).astype(int)
        return self.pixels[name]

    def place(self, shot, element):
        """Where an element is in a shot, in the game's pixels. It has to be one of the shot's `measure`."""
        return self.results[shot]["places"][element]

    def size(self, shot, element):
        """An element's width and height, in CSS pixels."""
        place = self.place(shot, element)
        return round(place["width"] / compose.SCALE, 1), round(place["height"] / compose.SCALE, 1)

    def colour(self, shot, element, across=0.1, down=0.5, frame=None):
        place, pixels = self.place(shot, element), self.picture(shot, frame)
        pixel = pixels[round(place["y"] + place["height"] * down), round(place["x"] + place["width"] * across)]
        return "#%02x%02x%02x" % tuple(int(value) for value in pixel)

    def has_colour(self, shot, element, colour, frame=None):
        """Whether any pixel of an element is exactly this colour, such as the middle of a thick letter."""
        place, pixels = self.place(shot, element), self.picture(shot, frame)
        left, top = round(place["x"]), round(place["y"])
        part = pixels[top:round(top + place["height"]), left:round(left + place["width"])]
        return bool(np.all(part == [int(colour[i:i + 2], 16) for i in (1, 3, 5)], axis=2).any())

    def changed(self, a, b, frame=None, inside=None):
        """How many pixels differ between two shots, or None if either is missing or they aren't the same size. `inside` is
        an element in both shots' `measure`, to look only there. Its outermost pixels don't count, because they're mixed
        with whatever is around it. Differences too small to see count as none, as they do when a picture is taken again."""
        try:
            one, other = self.picture(a, frame), self.picture(b, frame)
            if inside:
                place = self.place(a, inside)
                left, top = round(place["x"]) + 2, round(place["y"]) + 2
                right, bottom = round(place["x"] + place["width"]) - 2, round(place["y"] + place["height"]) - 2
                one, other = one[top:bottom, left:right], other[top:bottom, left:right]
        except (FileNotFoundError, KeyError):
            return None
        if one.shape != other.shape:
            return None
        steps = np.abs(one - other).max(axis=2)
        count = int(np.count_nonzero(steps))
        return 0 if count <= 64 and steps.max() <= 1 else count

    # ── Claims ──

    def ok(self, good, what):
        self.wrong += not good
        print(f"{'ok   ' if good else 'WRONG'} {what}")
        return bool(good)

    def is_colour(self, shot, element, colour, what, across=0.1, down=0.5, frame=None):
        try:
            got = self.colour(shot, element, across, down, frame)
        except (FileNotFoundError, KeyError) as missing:
            return self.ok(False, f"{shot}: {what} (nothing to look at: {missing})")
        return self.ok(got == colour, f"{shot}: {what} ({got}" + (")" if got == colour else f", not {colour})"))

    def same(self, a, b, what, inside=None):
        changed = self.changed(a, b, inside=inside)
        return self.ok(changed == 0, f"{a} and {b}: {what}" + ("" if changed == 0 else f" ({changed} pixels differ)"))

    def differs(self, a, b, what, inside=None):
        changed = self.changed(a, b, inside=inside)
        return self.ok(bool(changed), f"{a} and {b}: {what} ({changed} pixels differ)")


def prove(studio, name, keep_open=False):
    """How many of a page's claims are wrong. `studio` proves the studio itself."""
    itself = name == "studio"
    file = studio.HERE / "self_test.py" if itself else studio.PAGES / name / "proof.py"
    if not file.is_file():
        raise studio.Trouble(f"there's no proof at {file}")
    spec = importlib.util.spec_from_file_location("proof", file)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    # The studio's own test borrows a page's app and scene, and closes the game when it ends
    page = studio.Page(module.PAGE if itself else name)
    problems = page.problems()
    if problems:
        raise studio.Trouble("\n".join(problems))
    proof = Proof(page, studio)
    studio.start(page)
    module.shots(proof)
    proof.play(last=not keep_open and not itself)
    module.claims(proof)
    print(f"\n{proof.wrong} wrong" if proof.wrong else "\neverything is as it should be")
    return proof.wrong
