"""Small clips for a page that shows other pages' pictures, cut from the ones the studio took.

    python tools/studio/cut.py css/animations/README

It reads `cuts.toml` beside that page's `pictures.toml`:

    images = "images/css/animations/README/lessons"
    width = 600
    [[cut]]
    of = "images/css/animations/core/01-transitions/opening.webp"
    name = "01-transitions"
    start = 0.4        # seconds into it
    seconds = 2.5
    crop = [0, 0.1, 1, 0.8]      # if you want one: left, top, width and height, as shares of the picture

Run it again after its pages' pictures are retaken.
"""
import sys
import tomllib
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]


def cut(one, folder, width):
    picture = Image.open(ROOT / one["of"])
    frames, times, at = [], [], 0
    start, end = one["start"] * 1000, (one["start"] + one["seconds"]) * 1000
    for i in range(picture.n_frames):
        picture.seek(i)
        picture.load()
        lasts = picture.info.get("duration", 33)
        shown = min(at + lasts, end) - max(at, start)
        if shown > 0:
            frame = picture.convert("RGB")
            if "crop" in one:
                left, top, wide, tall = one["crop"]
                w, h = frame.size
                frame = frame.crop((round(left * w), round(top * h), round((left + wide) * w), round((top + tall) * h)))
            frames.append(frame.resize((width, round(width * frame.height / frame.width)), Image.LANCZOS))
            times.append(round(shown))
        at += lasts
    if not frames:
        raise SystemExit(f"{one['of']} is only {at / 1000:.1f} seconds long")
    # Rests on its last frame, so its end can be told from its beginning
    times[-1] += 700
    out = folder / f"{one['name']}.webp"
    frames[0].save(out, save_all=True, append_images=frames[1:], duration=times, loop=0, quality=82, method=6)
    print(f"{out.relative_to(ROOT).as_posix()}: {len(frames)} frames, {out.stat().st_size // 1024} KB")


def main():
    for page in sys.argv[1:]:
        settings = tomllib.loads((ROOT / "tools/studio/pages" / page / "cuts.toml").read_text(encoding="utf-8"))
        folder = ROOT / settings["images"]
        folder.mkdir(parents=True, exist_ok=True)
        for one in settings["cut"]:
            cut(one, folder, settings["width"])


if __name__ == "__main__":
    main()
