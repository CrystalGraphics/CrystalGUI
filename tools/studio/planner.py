"""Which shots a game takes at once, and where each one's window goes.

    batches = planner.plan(shots, planner.Area(4096, 4096))
    for batch in batches:
        for card in batch.cards:
            card.shot            # as it came in
            card.dx, card.dy     # how far its window moves from where the shot put it, in screen pixels

Cards of a batch are set up, settled and captured together, on one clock. `shifted` gives the shot to send. A shot that
can't share the screen is a batch of one, not moved. Pure: no game, no files.
"""
import json
from dataclasses import dataclass, field

# Pixels a window moves by are a multiple of this: whole pixels, and whole units of the desktop at scales 1, 1.5 and 2
STEP = 48
SCALE = 2
# Actions that use the one pointer or keyboard: at most one card of a batch has any
INPUT = {"point", "away", "click", "press", "release", "scroll", "type", "key", "keydown", "keyup", "glide"}
# Actions that change what every card sees: the world, the clock or a theme
ALONE = {"command", "wait", "theme"}


@dataclass(frozen=True)
class Area:
    """The screen cards share. `bottom` is kept clear for the taskbar, and `corner` for the pointer's resting place."""
    width: int
    height: int
    bottom: int = 96
    corner: int = 8


@dataclass
class Card:
    shot: dict
    dx: int = 0
    dy: int = 0


@dataclass
class Batch:
    cards: list = field(default_factory=list)
    # Why it has one card, if it had to
    alone: str = ""


def actions(shot):
    """Every action a shot takes: before its picture, and during its clip."""
    out = list(shot.get("do", []))
    clip = shot.get("clip")
    if clip:
        out += clip.get("start", []) + [action for _, action in clip.get("later", [])]
    return out


def verbs(shot):
    return {action[0] for action in actions(shot)}


def takes_input(shot):
    return bool(verbs(shot) & INPUT)


def alone(shot):
    """Why this shot can't share the screen, or None."""
    if shot.get("solo"):
        return "it says solo"
    if shot.get("presents") == "screen":
        return "it's a game screen"
    if "window" not in shot:
        return "it's the desktop's own picture"
    if shot.get("crop") == "screen":
        return "it shows the whole screen"
    shared = verbs(shot) & ALONE
    if shared:
        return f"it uses {', '.join(sorted(shared))}"
    if any(name.startswith("theme/") for name in shot.get("sheets", {})):
        return "it changes a theme file"
    if "expects" in shot:
        return "a warning is expected, and has to be its own"
    named = [action[1] for action in actions(shot) if len(action) > 1 and isinstance(action[1], str)]
    named += [name for name in shot.get("measure", [])]
    if any(name.startswith("desktop ") for name in named + [str(shot.get("crop", ""))]):
        return "it names something on the desktop"
    return None


def footprint(shot):
    """The part of the screen a shot needs to itself where it is now: left, top, right, bottom, in pixels."""
    scale = shot.get("scale", SCALE)
    left, top, width, height = shot["window"]
    around = shot.get("around", 0)
    box = [(left - around) * scale, (top - around) * scale, (left + width + around) * scale,
           (top + height + around) * scale]
    crop = shot.get("crop")
    if isinstance(crop, list):
        x, y, w, h = (value * scale for value in crop)
        box = [min(box[0], x), min(box[1], y), max(box[2], x + w), max(box[3], y + h)]
    return [int(value) for value in box]


def key(shot):
    """What shots of one batch must agree on, besides their game. A clip's rate is not here: a still joins any."""
    return json.dumps([shot.get("scale", SCALE), shot.get("settle"), bool(shot.get("moving"))])


def rate(shot):
    return shot["clip"].get("fps", 30) if "clip" in shot else None


class _Screen:
    """The free space of one batch's screen, as the largest empty rectangles left (MaxRects)."""

    def __init__(self, area, step):
        self.step = step
        self.free = [(area.corner, area.corner, area.width, area.height - area.bottom)]

    def place(self, box):
        """The (dx, dy) that puts `box` in free space, nearest the top then the left, or None."""
        left, top, right, bottom = box
        width, height, step, best = right - left, bottom - top, self.step, None
        for x0, y0, x1, y1 in self.free:
            # The first whole step from where it is now that lands inside the free rectangle
            dx = -((left - x0) // step) * step
            dy = -((top - y0) // step) * step
            if left + dx + width <= x1 and top + dy + height <= y1:
                if best is None or (top + dy, left + dx) < (best[1] + top, best[0] + left):
                    best = (dx, dy)
        return best

    def use(self, box, at):
        left, top, right, bottom = box[0] + at[0], box[1] + at[1], box[2] + at[0], box[3] + at[1]
        free = []
        for x0, y0, x1, y1 in self.free:
            if left >= x1 or right <= x0 or top >= y1 or bottom <= y0:
                free.append((x0, y0, x1, y1))
                continue
            if left > x0:
                free.append((x0, y0, left, y1))
            if right < x1:
                free.append((right, y0, x1, y1))
            if top > y0:
                free.append((x0, y0, x1, top))
            if bottom < y1:
                free.append((x0, bottom, x1, y1))
        self.free = [a for i, a in enumerate(free)
                     if not any(i != j and b[0] <= a[0] and b[1] <= a[1] and b[2] >= a[2] and b[3] >= a[3]
                                and (a != b or j < i) for j, b in enumerate(free))]


class _Open:
    """A batch still taking cards."""

    def __init__(self, area, step):
        self.screen, self.batch, self.input, self.fps = _Screen(area, step), Batch(), False, None

    def add(self, shot):
        """Puts the shot on this screen if it may and can, and says whether it did."""
        fps = rate(shot)
        if takes_input(shot) and self.input or fps is not None and self.fps not in (None, fps):
            return False
        box = footprint(shot)
        at = self.screen.place(box)
        if at is None:
            return False
        self.screen.use(box, at)
        self.batch.cards.append(Card(shot, *at))
        self.input |= takes_input(shot)
        self.fps = self.fps or fps
        return True


def plan(shots, area, step=STEP, most=None):
    """The batches that take `shots`. `most` caps a batch's cards; None for as many as fit."""
    out, groups = [], {}
    for shot in shots:
        why = alone(shot)
        if why is None and _Screen(area, step).place(footprint(shot)) is None:
            why = "it's bigger than the screen"
        if why:
            out.append(Batch([Card(shot)], why))
        else:
            groups.setdefault(key(shot), []).append(shot)
    for group in groups.values():
        # Tallest first, which packs best. A picture's panels have one size, so they stay side by side
        sized = sorted(enumerate(group), key=lambda each: (-(footprint(each[1])[3] - footprint(each[1])[1]),
                                                           -(footprint(each[1])[2] - footprint(each[1])[0]), each[0]))
        open_ = []
        for _, shot in sized:
            for screen in open_:
                if (most is None or len(screen.batch.cards) < most) and screen.add(shot):
                    break
            else:
                screen = _Open(area, step)
                if not screen.add(shot):
                    raise ValueError(f"{shot.get('id')} fits no empty screen")
                open_.append(screen)
        out += [screen.batch for screen in open_]
    return out


def shifted(card):
    """The shot to send for a card: its window, and any crop given as a part of the screen, moved by (dx, dy)."""
    if not card.dx and not card.dy:
        return card.shot
    shot = dict(card.shot)
    scale = shot.get("scale", SCALE)
    dx, dy = card.dx / scale, card.dy / scale
    left, top, width, height = shot["window"]
    shot["window"] = [left + dx, top + dy, width, height]
    if isinstance(shot.get("crop"), list):
        x, y, w, h = shot["crop"]
        shot["crop"] = [x + dx, y + dy, w, h]
    # Where the shot put its window: what's behind it there has to be behind it here
    shot["moved"] = [card.dx, card.dy]
    return shot
