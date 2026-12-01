"""Draws the mouse cursor, which the computer normally draws, so it's never in the game's own picture.

Changing this file only makes the pictures that show a cursor out of date.
"""
import functools

from PIL import Image, ImageDraw

from compose import SCALE

# How big the cursor is, compared with one on a screen at 100%. Smaller, so it doesn't take over a small picture
CURSOR = 0.625
# An arrow, with its tip at 0, 0. The hand's parts are the same as in CrystalGUI's own: left, top, width, height, roundness
ARROW = [(0, 0), (0, 16.2), (3.8, 12.7), (6.3, 18.6), (9.1, 17.4), (6.6, 11.7), (11.7, 11.7)]
HAND = [(8, 4, 4, 14, 2), (13, 9, 3, 9, 1.5), (17, 11, 3, 7, 1.5), (21, 13, 3, 6, 1.5), (8, 15, 16, 11, 3.5), (5, 17, 5, 5, 1.8)]
HAND_TIP = (10, 4)


@functools.lru_cache(maxsize=None)
def cursor_art(kind):
    """A cursor, and where in it the pointer is, in game pixels. It's drawn 8 times bigger, then made smaller, so its edges
    are smooth."""
    unit, size = SCALE * CURSOR * 8, round(32 * SCALE * CURSOR) * 8
    art = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    draw = ImageDraw.Draw(art)
    if kind in ("default", "auto"):
        tip, edge = (2, 2), round(2 * unit)
        shape = [((x + tip[0]) * unit, (y + tip[1]) * unit) for x, y in ARROW]
        draw.line([*shape, *shape[:2]], fill="black", width=edge, joint="curve")
        draw.polygon(shape, fill="white")
    elif kind == "pointer":
        tip = HAND_TIP
        for grow, fill in ((1, "black"), (0, "white")):
            for x, y, width, height, round_by in HAND:
                draw.rounded_rectangle([(x - grow) * unit, (y - grow) * unit, (x + width + grow) * unit,
                                        (y + height + grow) * unit], (round_by + grow) * unit, fill=fill)
        # The gaps between the fingers go a little way into the hand
        for x, top in ((12, 10), (16, 12), (20, 14)):
            draw.rectangle([x * unit, top * unit, (x + 1) * unit, 17.5 * unit], fill="black")
    else:
        raise ValueError(f"there's no drawing of the {kind} cursor. Add one to cursor_art, or use `cursor = false`")
    small = art.resize((size // 8, size // 8), Image.LANCZOS)
    return small, round(tip[0] * unit / 8), round(tip[1] * unit / 8)


def with_cursor(picture, pointer):
    """A picture with the cursor where the pointer was, if it was in the picture."""
    if not pointer or not (0 <= pointer["x"] < picture.width and 0 <= pointer["y"] < picture.height):
        return picture
    art, x, y = cursor_art(pointer["cursor"])
    out = picture.copy()
    out.paste(art, (round(pointer["x"]) - x, round(pointer["y"]) - y), art)
    return out
