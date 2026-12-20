"""Saves a clip as an animated WebP. Lossy at quality 95 unless the picture says otherwise: it looks as good in a browser
as lossless and is a third of the size. How a clip is encoded is not part of how it looks, so this file is not in
a picture's lock: changing it never marks a picture out of date.

    clips.save(frames, 25, path)                    # lossy, quality 95
    clips.save(frames, 25, path, quality=85)        # a picture's `lossy = 85`
    clips.save(frames, 25, path, lossless=True)     # a picture's `lossless = true`: every pixel exactly the game's
"""
import io
import struct
from concurrent.futures import ThreadPoolExecutor

import numpy as np
from PIL import Image, ImageSequence

QUALITY = 95
# libwebp's slowest method (6) takes ten times as long as 4 for a file 2% smaller
METHOD = 4
# Only the first frame is stored whole. Pillow stores a lossy clip's whole picture again every 5 frames, which made clips with a
# still background about five times the size
FIRST_ONLY = {"kmin": 0, "kmax": 0}


# The threads that encode clips' frames, whoever asks: two are plenty, and they leave the computer to whoever uses it
ENCODERS = ThreadPoolExecutor(max_workers=2, thread_name_prefix="webp")


def _chunk(tag, data):
    return tag + struct.pack("<I", len(data)) + data + (b"\x00" if len(data) & 1 else b"")


def _u24(value):
    return struct.pack("<I", value)[:3]


def _bitstream(picture):
    """One lossless WebP's image chunks, to go inside a clip's frame."""
    out = io.BytesIO()
    picture.save(out, "WEBP", lossless=True, quality=100, method=1)
    data, at, chunks = out.getvalue(), 12, b""
    while at < len(data):
        tag, size = data[at:at + 4], struct.unpack("<I", data[at + 4:at + 8])[0]
        if tag in (b"VP8L", b"VP8 ", b"ALPH"):
            chunks += data[at:at + 8 + size + (size & 1)]
        at += 8 + size + (size & 1)
    return chunks


def save_lossless(frames, fps, path):
    """A lossless animated WebP, its frames encoded two at a time (libwebp's own animation encoder uses one core and takes
    0.2 s a frame). Each frame after the first is only the box that changed, its unchanged pixels transparent over the
    last, as libwebp does; the clip is checked against the frames it was made from before it is kept."""
    path.parent.mkdir(parents=True, exist_ok=True)
    part = path.with_suffix(".part")
    width, height = frames[0].size
    pixels = [np.asarray(frame.convert("RGB")) for frame in frames]
    boxes = [(0, 0, width, height)]
    for before, now in zip(pixels, pixels[1:]):
        differs = np.any(before != now, axis=2)
        rows, columns = np.where(differs.any(axis=1))[0], np.where(differs.any(axis=0))[0]
        # A frame's corner has to be on an even pixel, and nothing changing still takes one pixel
        boxes.append((int(columns[0]) & ~1, int(rows[0]) & ~1, int(columns[-1]) + 1, int(rows[-1]) + 1) if len(rows)
                     else (0, 0, 1, 1))

    def encode(i):
        left, top, right, bottom = boxes[i]
        now = pixels[i][top:bottom, left:right]
        if i == 0:
            return _bitstream(Image.fromarray(now))
        same = np.all(now == pixels[i - 1][top:bottom, left:right], axis=2)
        rgba = np.dstack([np.where(same[..., None], 0, now), np.where(same, 0, 255)]).astype(np.uint8)
        return _bitstream(Image.fromarray(rgba))

    bitstreams = list(ENCODERS.map(encode, range(len(pixels))))
    body = _chunk(b"VP8X", bytes([0x12, 0, 0, 0]) + _u24(width - 1) + _u24(height - 1))
    body += _chunk(b"ANIM", b"\x00\x00\x00\x00" + struct.pack("<H", 0))
    for (left, top, right, bottom), bits in zip(boxes, bitstreams):
        # Blended over the last frame, which stays: only what is not transparent changes
        body += _chunk(b"ANMF", _u24(left // 2) + _u24(top // 2) + _u24(right - left - 1) + _u24(bottom - top - 1)
                       + _u24(round(1000 / fps)) + bytes([0]) + bits)
    part.write_bytes(b"RIFF" + struct.pack("<I", 4 + len(body)) + b"WEBP" + body)
    with Image.open(part) as back:
        if back.n_frames != len(pixels) or any(not np.array_equal(np.asarray(shown.convert("RGB")), was)
                                                for shown, was in zip(ImageSequence.Iterator(back), pixels)):
            back.close()
            part.unlink()
            raise ValueError(f"{path.name} changed when it was saved")
    part.replace(path)


def save_clip_lossy(frames, fps, path, quality):
    """As save_clip, but lossy: for a clip whose every frame differs, such as glass with grain, that lossless makes huge."""
    path.parent.mkdir(parents=True, exist_ok=True)
    part = path.with_suffix(".part")
    frames[0].save(part, "WEBP", save_all=True, append_images=frames[1:], duration=round(1000 / fps), loop=0,
                   lossless=False, quality=quality, method=6, **FIRST_ONLY)
    part.replace(path)


def save_lossy(frames, fps, path, quality):
    path.parent.mkdir(parents=True, exist_ok=True)
    part = path.with_suffix(".part")
    frames[0].save(part, "WEBP", save_all=True, append_images=frames[1:], duration=round(1000 / fps), loop=0,
                   lossless=False, quality=quality, method=METHOD, **FIRST_ONLY)
    # The encoder merges frames that are the same, so what has to be right is how long it plays
    want, plays = len(frames) * round(1000 / fps), 0
    with Image.open(part) as back:
        for i in range(back.n_frames):
            back.seek(i)
            back.load()
            plays += back.info.get("duration", 0)
        count = back.n_frames
    # A clip that is one picture all through is one frame, which has no duration
    if count > 1 and plays != want:
        part.unlink()
        raise ValueError(f"{path.name} plays for {plays} ms, not {want}")
    part.replace(path)


def save(frames, fps, path, quality=QUALITY, lossless=False):
    """A clip's frames as an animated WebP at `path`."""
    if lossless:
        save_lossless(frames, fps, path)
    else:
        save_lossy(frames, fps, path, quality)
