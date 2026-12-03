"""Makes finished pictures from what the game took: comparisons, labelled diagrams, clips and contact sheets.

Everything is in the game's own pixels, so no detail is lost. Only `zoom` makes anything bigger, and it repeats whole
pixels. SCALE is how many of the game's pixels one CSS pixel takes up: the studio's game always runs at 2.
"""
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont

SCALE = 2
ROOT = Path(__file__).resolve().parents[2]
FONTS = ROOT / "core/src/main/resources/assets/crystalgui/ui/fonts"
BACK, TEXT, FAINT = "#1b1d21", "#f2f3f5", "#9aa0aa"
GAP = 8 * SCALE
# What a page's column shows without shrinking a comparison's labels too far
WIDEST = 760 * SCALE
# The browsers' own colours for an element's four parts, so a reader meets the same ones there
PARTS = {"margin": (246, 178, 107), "border": (255, 229, 153), "padding": (147, 196, 125), "contents": (111, 168, 220)}
OUTLINES = ["#ff8a65", "#ffd54f", "#81c784", "#4fc3f7", "#ba68c8", "#f06292", "#e0e0e0", "#b2ff59", "#8c9eff"]


def font(size, code=False):
    return ImageFont.truetype(str(FONTS / ("JetBrainsMono-Regular.ttf" if code else "IBMPlexSans-Regular.ttf")), size * SCALE)


# JetBrains Mono joins some characters, such as -> into an arrow, and a label has to be exactly the code
EXACT = ["-calt", "-liga"]


def width_of(text, face):
    left, _, right, _ = face.getbbox(text, features=EXACT)
    return right - left


def load(path):
    with Image.open(path) as picture:
        return picture.convert("RGB")


def save(picture, path):
    """Lossless, so text and colours are exactly the game's."""
    path.parent.mkdir(parents=True, exist_ok=True)
    part = path.with_suffix(".part")
    picture.save(part, "WEBP", lossless=True, quality=100, method=6)
    with Image.open(part) as back:
        if not np.array_equal(np.asarray(back.convert("RGB")), np.asarray(picture.convert("RGB"))):
            part.unlink()
            raise ValueError(f"{path.name} changed when it was saved")
    part.replace(path)


def save_clip(frames, fps, path):
    path.parent.mkdir(parents=True, exist_ok=True)
    part = path.with_suffix(".part")
    frames[0].save(part, "WEBP", save_all=True, append_images=frames[1:], duration=round(1000 / fps), loop=0,
                   lossless=True, quality=100, method=4)
    part.replace(path)


def save_clip_lossy(frames, fps, path, quality):
    """As save_clip, but lossy: for a clip whose every frame differs, such as glass with grain, that lossless makes huge."""
    path.parent.mkdir(parents=True, exist_ok=True)
    part = path.with_suffix(".part")
    frames[0].save(part, "WEBP", save_all=True, append_images=frames[1:], duration=round(1000 / fps), loop=0,
                   lossless=False, quality=quality, method=6)
    part.replace(path)


def zoomed(picture, by):
    """Each pixel as a square of `by` pixels, for a detail that's too small to see."""
    return picture if by == 1 else picture.resize((picture.width * by, picture.height * by), Image.NEAREST)


def same(a, b):
    return a.size == b.size and np.array_equal(np.asarray(a), np.asarray(b))


def looks_the_same(new, old):
    """Whether a new picture differs from the saved one only by what nobody can see: a few pixels, by one step of 255.
    Two games can draw text that differently, and saving it again would change the file for nothing."""
    with Image.open(new) as a, Image.open(old) as b:
        if getattr(a, "n_frames", 1) > 1 or getattr(b, "n_frames", 1) > 1:
            return new.read_bytes() == old.read_bytes()
        if a.size != b.size:
            return False
        steps = np.abs(np.asarray(a.convert("RGB")).astype(int) - np.asarray(b.convert("RGB")).astype(int)).max(axis=2)
    return int(steps.max()) <= 1 and int(np.count_nonzero(steps)) <= 64


def difference(a, b, skip=None):
    """The box around what differs outside `skip` (left, top, right, bottom), or None when nothing does."""
    if a.size != b.size:
        return (0, 0, *b.size)
    differs = np.any(np.asarray(a) != np.asarray(b), axis=2)
    if skip:
        left, top, right, bottom = skip
        differs[max(top, 0):bottom, max(left, 0):right] = False
    rows, columns = np.where(differs.any(axis=1))[0], np.where(differs.any(axis=0))[0]
    if not len(rows):
        return None
    return int(columns[0]), int(rows[0]), int(columns[-1]) + 1, int(rows[-1]) + 1


# ── Comparisons ──────────────────────────────────────────────────────────────────────────────────────────────────────

def columns_for(count, panel_width):
    """One strip if it fits, else two by two, else stacked."""
    for columns in [count, 2, 1]:
        if columns <= count and columns * panel_width + (columns - 1) * GAP <= WIDEST:
            return columns
    return 1


def comparison(panels, labels, columns=None, label_size=13):
    """Matching panels, each under its label. Every panel has to be the same size. A grid of big panels that's shown
    small needs a bigger `label_size`, in CSS pixels."""
    if len({panel.size for panel in panels}) != 1:
        raise ValueError(f"the panels aren't the same size: {[panel.size for panel in panels]}")
    face, pad = font(label_size, code=True), 6 * SCALE
    line = sum(face.getmetrics())
    lines = max(label.count("\n") + 1 for label in labels)
    strip = line * lines + 2 * pad
    width, height = panels[0].size
    cell = max([width] + [width_of(part, face) + 2 * pad for label in labels for part in label.split("\n")])
    columns = columns or columns_for(len(panels), cell)
    rows = (len(panels) + columns - 1) // columns
    out = Image.new("RGB", (columns * cell + (columns - 1) * GAP, rows * (height + strip) + (rows - 1) * GAP), BACK)
    draw = ImageDraw.Draw(out)
    for i, (panel, label) in enumerate(zip(panels, labels)):
        last = len(panels) - (rows - 1) * columns
        # A short last row is centred under the others
        shift = (columns - last) * (cell + GAP) // 2 if i >= (rows - 1) * columns else 0
        x, y = i % columns * (cell + GAP) + shift, i // columns * (height + strip + GAP)
        draw.multiline_text((x + pad, y + pad), label, font=face, fill=TEXT, spacing=0, features=EXACT)
        out.paste(panel, (x + (cell - width) // 2, y + strip))
    return out


# ── Labelled diagrams ────────────────────────────────────────────────────────────────────────────────────────────────

def labelled(picture, places):
    """Labels down the right, a line from each to its place. `places`: (label, note, x, y to point at, colour)."""
    name, note = font(15, code=True), font(12)
    pad, dot = 14 * SCALE, 4 * SCALE
    row = sum(name.getmetrics()) + sum(note.getmetrics())
    column = max(max(width_of(p[0], name), width_of(p[1], note) if p[1] else 0) for p in places) + 2 * pad
    lead = 26 * SCALE
    height = max(picture.height, len(places) * (row + pad) + pad)
    out = Image.new("RGB", (picture.width + lead + column, height), BACK)
    top = (height - picture.height) // 2
    out.paste(picture, (0, top))
    draw = ImageDraw.Draw(out)
    order = sorted(places, key=lambda p: p[3])
    # Each label level with its place where it can be, and never over the one before it
    ys, floor = [], pad
    for p in order:
        ys.append(max(floor, top + p[3] - row // 2))
        floor = ys[-1] + row + pad
    over = floor - height
    for i in reversed(range(len(ys))):
        limit = height - pad - row if i == len(ys) - 1 else ys[i + 1] - row - pad
        ys[i] = min(ys[i], limit) if over > 0 else ys[i]
    for (text, small, x, y, colour), at in zip(order, ys):
        y += top
        left, level = picture.width + lead, at + sum(name.getmetrics()) // 2
        draw.line([(x, y), (picture.width + 6 * SCALE, y), (left - 4 * SCALE, level)], fill=colour, width=SCALE + 1, joint="curve")
        draw.ellipse([x - dot, y - dot, x + dot, y + dot], fill=colour)
        draw.text((left + 2 * SCALE, at), text, font=name, fill=colour)
        if small:
            draw.text((left + 2 * SCALE, at + sum(name.getmetrics())), small, font=note, fill=FAINT)
    return out


def dashed(picture, at, colour="#e2e8f0"):
    """A thin dashed line along an element's edges, where it really is, so a reader can see where the element ends."""
    out = picture.copy()
    draw = ImageDraw.Draw(out)
    left, top = round(at["x"]), round(at["y"])
    right, bottom = round(at["x"] + at["width"]) - 1, round(at["y"] + at["height"]) - 1
    dash, gap = 4 * SCALE, 3 * SCALE
    for a, b, fixed, across in ((left, right, top, True), (left, right, bottom, True),
                                (top, bottom, left, False), (top, bottom, right, False)):
        for start in range(a, b + 1, dash + gap):
            end = min(start + dash - 1, b)
            line = [(start, fixed), (end, fixed)] if across else [(fixed, start), (fixed, end)]
            draw.line(line, fill=colour, width=SCALE // 2 or 1)
    return out


def outlines(picture, places, labels):
    """Each element outlined where it really is. `labels`: the element, its label and a note, outermost first."""
    out = picture.copy()
    draw = ImageDraw.Draw(out)
    pointed = []
    for i, label in enumerate(labels):
        at, colour = places[label["element"]], OUTLINES[i % len(OUTLINES)]
        left, top = round(at["x"]), round(at["y"])
        right, bottom = round(at["x"] + at["width"]) - 1, round(at["y"] + at["height"]) - 1
        draw.rectangle([left, top, right, bottom], outline=colour, width=SCALE + 1)
        # An outer element is pointed at near its top, so its line doesn't cross what's inside it
        y = (top + bottom) // 2 if label.get("at", "middle") == "middle" else top + 10 * SCALE if label["at"] == "top" \
            else bottom - 10 * SCALE
        pointed.append((label["text"], label.get("note", ""), right, y, colour))
    return labelled(out, pointed)


def covers(centre, size, box):
    """Whether a badge this size, centred there, overlaps the box."""
    x, y = centre
    return x + size // 2 >= box[0] and x - size // 2 <= box[2] and y + size // 2 >= box[1] and y - size // 2 <= box[3]


def holds(outer, inner):
    """Whether one box holds the other."""
    return outer[0] <= inner[0] and outer[1] <= inner[1] and outer[2] >= inner[2] and outer[3] >= inner[3]


def numbered(picture, places, labels, lists=1):
    """Each element outlined, with a numbered badge on it and a numbered list beside the picture: for a crowded one, where
    lines would cross. `badge` is where on the element it goes, across then down from 0 to 1, its top-right unless said.
    `outset` draws an outline that many CSS pixels further out, where a child has the same edges and would hide it.
    `lists` splits a long list into that many columns, so it's no taller than the picture."""
    size, name, small = 18 * SCALE, font(14, code=True), font(12)
    number = font(12, code=True)
    rows = [(label["text"], label.get("note", "")) for label in labels]
    gap = 10 * SCALE
    side = 3 * gap + size + max(max(width_of(text, name), width_of(note, small)) for text, note in rows)
    step = 40 * SCALE
    per = -(-len(rows) // lists)
    height = max(picture.height, step * per + gap)
    out = Image.new("RGB", (picture.width + side * lists, height), BACK)
    out.paste(picture, (0, (height - picture.height) // 2))
    draw, shift = ImageDraw.Draw(out), (height - picture.height) // 2

    def badge(x, y, i, colour):
        draw.rounded_rectangle([x - size // 2, y - size // 2, x + size // 2, y + size // 2], 5 * SCALE, fill=colour,
                               outline="#1b140e", width=SCALE)
        draw.text((x, y), str(i + 1), fill="#111111", font=number, anchor="mm")

    marks = []
    boxes = []
    for label in labels:
        at, more = places[label["element"]], label.get("outset", 0) * SCALE
        boxes.append((round(at["x"] - more), round(at["y"] - more) + shift,
                      round(at["x"] + at["width"] + more) - 1, round(at["y"] + at["height"] + more) - 1 + shift))
    # Where each badge goes on its own element, so a badge moved outside can keep off the ones still to come
    spots = [(round(box[0] + (box[2] - box[0]) * label.get("badge", [1, 0])[0]),
              round(box[1] + (box[3] - box[1]) * label.get("badge", [1, 0])[1])) for box, label in zip(boxes, labels)]
    for i, label in enumerate(labels):
        at, colour, more = places[label["element"]], OUTLINES[i % len(OUTLINES)], label.get("outset", 0) * SCALE
        left, top = round(at["x"] - more), round(at["y"] - more) + shift
        right, bottom = round(at["x"] + at["width"] + more) - 1, round(at["y"] + at["height"] + more) - 1 + shift
        draw.rectangle([left, top, right, bottom], outline=colour, width=SCALE)
        across, down = label.get("badge", [1, 0])
        x, y = inside = round(left + (right - left) * across), round(top + (bottom - top) * down)
        if right - left < 2 * size or bottom - top < 2 * size:
            # A badge would hide an element this small, such as a word: put it just outside, on the side it was going to
            reach = size // 2 + 2 * SCALE
            if across in (0, 1):
                x = left - reach if across == 0 else right + reach
            else:
                y = top - reach if down < 0.5 else bottom + reach
            x = min(max(x, size // 2), picture.width - size // 2)
            y = min(max(y, size // 2 + shift), picture.height + shift - size // 2)
            # Outside, it mustn't cover another element on the map, unless that one holds this one, such as its row
            own = (left, top, right, bottom)
            if (any(covers((x, y), size, box) and not holds(box, own) for j, box in enumerate(boxes) if j != i)
                    or any(abs(x - bx) < size and abs(y - by) < size for bx, by, _, _ in marks)
                    or any(abs(x - bx) < size and abs(y - by) < size for j, (bx, by) in enumerate(spots) if j > i)):
                x, y = inside
        marks.append((x, y, i, colour))
    # After every outline, so none is drawn over a number
    for mark in marks:
        badge(*mark)
    top = (height - step * per) // 2
    for i, (text, note) in enumerate(rows):
        x, y = picture.width + i // per * side + gap + size // 2, top + i % per * step + step // 2
        colour = OUTLINES[i % len(OUTLINES)]
        badge(x, y, i, colour)
        draw.text((x + size // 2 + gap, y - 8 * SCALE), text, fill=colour, font=name, anchor="lm")
        draw.text((x + size // 2 + gap, y + 8 * SCALE), note, fill=FAINT, font=small, anchor="lm")
    return out


def four_parts(picture, place, notes):
    """An element's margin, border, padding and contents, coloured where they really are."""
    x, y, w, h = place["x"], place["y"], place["width"], place["height"]

    def inset(box, edges, sign=1):
        top, right, bottom, left = (sign * edge for edge in edges)
        return box[0] + left, box[1] + top, box[2] - right, box[3] - bottom

    outer = (x, y, x + w, y + h)
    boxes = {"margin": inset(outer, place["margin"], -1), "border": outer}
    boxes["padding"] = inset(outer, place["border"])
    boxes["contents"] = inset(boxes["padding"], place["padding"])
    boxes = {part: tuple(round(v) for v in box) for part, box in boxes.items()}
    out = np.asarray(picture).astype(np.float32).copy()
    owner = np.zeros(out.shape[:2], dtype=np.uint8)
    for i, (part, (left, top, right, bottom)) in enumerate(boxes.items(), 1):
        owner[max(top, 0):bottom, max(left, 0):right] = i
    for i, part in enumerate(boxes, 1):
        # The border is a thin line, so it's painted solid or nobody would see it
        strength = 1.0 if part == "border" else 0.62 if part != "contents" else 0.32
        out[owner == i] = out[owner == i] * (1 - strength) + np.array(PARTS[part]) * strength
    out = Image.fromarray(out.round().clip(0, 255).astype(np.uint8))
    middle = {}
    names = list(boxes)
    for i, part in enumerate(names):
        box = boxes[part]
        if part == "contents":
            middle[part] = ((box[0] + box[2]) * 3 // 4, (box[1] + box[3]) // 2)
        else:
            inner = boxes[names[i + 1]]
            # In its right edge, each a little lower than the one outside it
            middle[part] = ((box[2] + inner[2]) // 2, outer_level(outer, i))
    return labelled(out, [(part, notes.get(part, ""), *middle[part], "#%02x%02x%02x" % PARTS[part]) for part in names])


def outer_level(outer, index):
    return round(outer[1] + (outer[3] - outer[1]) * (0.08 + 0.13 * index))


# ── Looking them over ────────────────────────────────────────────────────────────────────────────────────────────────

def contact_sheet(pictures, path, across=4, cell=640):
    """Every finished picture, small and named, in one picture to look over. `pictures`: (name, path)."""
    face = ImageFont.truetype(str(FONTS / "IBMPlexSans-Regular.ttf"), 20)
    thumbs = []
    for name, file in pictures:
        with Image.open(file) as opened:
            thumb = opened.convert("RGB")
        thumb.thumbnail((cell, cell))
        thumbs.append((name, thumb))
    rows = [thumbs[i:i + across] for i in range(0, len(thumbs), across)]
    heights = [max(t.height for _, t in row) + 34 for row in rows]
    sheet = Image.new("RGB", (across * (cell + 12), sum(heights) + 12 * len(rows)), BACK)
    draw, y = ImageDraw.Draw(sheet), 0
    for row, height in zip(rows, heights):
        for i, (name, thumb) in enumerate(row):
            draw.text((i * (cell + 12) + 4, y + 4), name, font=face, fill=TEXT)
            sheet.paste(thumb, (i * (cell + 12), y + 34))
        y += height + 12
    sheet.save(path)
