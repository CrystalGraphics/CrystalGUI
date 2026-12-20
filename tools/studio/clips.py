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
# A lossy frame holds the squares of this many pixels that changed, WebP's own, so its blocks are never cut
BLOCK = 16
# How far a pixel may be from the game's before its square is stored again, out of 255. It is counted from when the square
# was last stored, not from the last frame: libwebp counts from the last frame, so a slow glow broke up into old patches
STALE = 1


# The threads that encode clips' frames, whoever asks: two are plenty, and they leave the computer to whoever uses it
ENCODERS = ThreadPoolExecutor(max_workers=2, thread_name_prefix="webp")


def _chunk(tag, data):
    return tag + struct.pack("<I", len(data)) + data + (b"\x00" if len(data) & 1 else b"")


def _u24(value):
    return struct.pack("<I", value)[:3]


def _bitstream(picture, **how):
    """One WebP's image chunks, lossless unless `how` says otherwise, to go inside a clip's frame."""
    out = io.BytesIO()
    picture.save(out, "WEBP", **(how or {"lossless": True, "quality": 100, "method": 1}))
    data, at, chunks = out.getvalue(), 12, b""
    while at < len(data):
        tag, size = data[at:at + 4], struct.unpack("<I", data[at + 4:at + 8])[0]
        if tag in (b"VP8L", b"VP8 ", b"ALPH"):
            chunks += data[at:at + 8 + size + (size & 1)]
        at += 8 + size + (size & 1)
    return chunks


def _animation(size, boxes, bitstreams, lasts):
    """A clip's file: each frame's chunks in its box, shown for that many milliseconds over the frame before."""
    body = _chunk(b"VP8X", bytes([0x12, 0, 0, 0]) + _u24(size[0] - 1) + _u24(size[1] - 1))
    body += _chunk(b"ANIM", b"\x00\x00\x00\x00" + struct.pack("<H", 0))
    parts = [body]
    for (left, top, right, bottom), bits, last in zip(boxes, bitstreams, lasts):
        # Blended over the last frame, which stays: only what is not transparent changes
        parts.append(_chunk(b"ANMF", _u24(left // 2) + _u24(top // 2) + _u24(right - left - 1) + _u24(bottom - top - 1)
                            + _u24(last) + bytes([0]) + bits))
    body = b"".join(parts)
    return b"RIFF" + struct.pack("<I", 4 + len(body)) + b"WEBP" + body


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

    part.write_bytes(_animation((width, height), boxes, ENCODERS.map(encode, range(len(pixels))),
                                [round(1000 / fps)] * len(pixels)))
    with Image.open(part) as back:
        if back.n_frames != len(pixels) or any(not np.array_equal(np.asarray(shown.convert("RGB")), was)
                                                for shown, was in zip(ImageSequence.Iterator(back), pixels)):
            back.close()
            part.unlink()
            raise ValueError(f"{path.name} changed when it was saved")
    part.replace(path)


def _squares(changed):
    """`changed`, with every square of BLOCK pixels that has a changed pixel changed all over."""
    height, width = changed.shape
    padded = np.pad(changed, ((0, -height % BLOCK), (0, -width % BLOCK)))
    squares = padded.reshape(padded.shape[0] // BLOCK, BLOCK, padded.shape[1] // BLOCK, BLOCK).any(axis=(1, 3))
    return squares.repeat(BLOCK, axis=0).repeat(BLOCK, axis=1)[:height, :width]


def _grown(squares):
    """`squares` and the squares that touch them."""
    out = squares.copy()
    for axis in (0, 1):
        was = out.copy()
        ahead, behind = [slice(None)] * 2, [slice(None)] * 2
        ahead[axis], behind[axis] = slice(BLOCK, None), slice(None, -BLOCK)
        out[tuple(ahead)] |= was[tuple(behind)]
        out[tuple(behind)] |= was[tuple(ahead)]
    return out


def save_lossy(frames, fps, path, quality):
    """A lossy animated WebP. The first frame is whole; each after it is only the squares that no longer look like what is
    on the screen, so a still background costs nothing. A frame that changes nothing makes the one before it last longer."""
    path.parent.mkdir(parents=True, exist_ok=True)
    part = path.with_suffix(".part")
    how = {"lossless": False, "quality": quality, "method": METHOD, "exact": True}
    each = round(1000 / fps)
    shown = np.asarray(frames[0].convert("RGB")).astype(np.int16)
    height, width = shown.shape[:2]
    boxes, lasts = [(0, 0, width, height)], [each]
    coded = [ENCODERS.submit(_bitstream, Image.fromarray(shown.astype(np.uint8)), **how)]
    for frame in frames[1:]:
        now = np.asarray(frame.convert("RGB")).astype(np.int16)
        changed = _squares(np.abs(now - shown).max(axis=2) > STALE)
        if not changed.any():
            lasts[-1] += each
            continue
        # Their neighbours too, see-through: WebP smooths across its squares' edges, so beside a blank one an edge goes dark
        around = _grown(changed)
        rows, columns = np.where(around.any(axis=1))[0], np.where(around.any(axis=0))[0]
        box = int(columns[0]), int(rows[0]), int(columns[-1]) + 1, int(rows[-1]) + 1
        shown = np.where(changed[..., None], now, shown)
        inside = np.s_[box[1]:box[3], box[0]:box[2]]
        rgba = np.dstack([np.where(around[inside][..., None], now[inside], 0), np.where(changed[inside], 255, 0)]).astype(np.uint8)
        boxes.append(box)
        lasts.append(each)
        coded.append(ENCODERS.submit(_bitstream, Image.fromarray(rgba), **how))
    part.write_bytes(_animation((width, height), boxes, [one.result() for one in coded], lasts))
    part.replace(path)


def save(frames, fps, path, quality=QUALITY, lossless=False):
    """A clip's frames as an animated WebP at `path`."""
    if lossless:
        save_lossless(frames, fps, path)
    else:
        save_lossy(frames, fps, path, quality)
