"""Draws the cursor CrystalGUI chose, from the pixels the game sent: a url() picture, or a keyword's own shape.

Where the game sends none (the arrow and the pointing hand, which the computer draws), cursor.py draws a likeness.
"""
import base64

from PIL import Image

import cursor
from compose import SCALE


def with_cursor(picture, pointer, size=1):
    """A picture with the cursor where the pointer was. `size` makes the game's own pixels bigger, for a close look."""
    if not pointer or "art" not in pointer:
        return cursor.with_cursor(picture, pointer)
    if not (0 <= pointer["x"] < picture.width and 0 <= pointer["y"] < picture.height):
        return picture
    art = pointer["art"]
    shape = Image.frombytes("RGBA", (art["width"], art["height"]), base64.b64decode(art["rgba"]))
    unit = SCALE * cursor.CURSOR * size
    # Eight times bigger first, so shrinking keeps its pixels square and its edges smooth
    big = shape.resize((shape.width * 8, shape.height * 8), Image.NEAREST)
    shape = big.resize((max(1, round(shape.width * unit)), max(1, round(shape.height * unit))), Image.LANCZOS)
    out = picture.copy()
    out.paste(shape, (round(pointer["x"] - art["x"] * unit), round(pointer["y"] - art["y"] * unit)), shape)
    return out
