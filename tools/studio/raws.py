"""The game's pictures as it writes them: "CGRW", width, height, then RGB, rows top first (StudioFiles).

    raws.load(raws.path(out, "page--picture"))          # a still
    raws.load(raws.path(out, "page--picture", 12))      # a clip's frame

A `.png` is read too, as an older run left them.
"""
import struct

from PIL import Image

MAGIC = 0x43475257


def path(out, shot, frame=None):
    name = shot if frame is None else f"{shot}-{frame:04}"
    raw = out / f"{name}.rgb"
    return raw if raw.is_file() else out / f"{name}.png" if (out / f"{name}.png").is_file() else raw


def load(file):
    if file.suffix != ".rgb":
        with Image.open(file) as picture:
            return picture.convert("RGB")
    data = file.read_bytes()
    magic, width, height = struct.unpack(">III", data[:12])
    if magic != MAGIC or len(data) != 12 + width * height * 3:
        raise ValueError(f"{file.name} isn't a whole picture")
    return Image.frombytes("RGB", (width, height), data[12:])
