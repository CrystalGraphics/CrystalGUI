"""Small clips for a page that shows other pages' pictures, cut from the ones the studio took.

    python tools/studio/cut.py css/animations/README

It reads `cuts.toml` beside that page's `pictures.toml`:

    images = "docs/images/css/animations/lessons"
    width = 600
    [[cut]]
    of = "docs/images/css/animations/core/01-transitions/opening.avif"
    name = "01-transitions"
    start = 0.4        # seconds into it
    seconds = 2.5
    crop = [0, 0.1, 1, 0.8]      # if you want one: left, top, width and height, as shares of the picture

A page can cut scenes out of its own film the same way, when they need everything before them.
Run it again after its pages' pictures are retaken. `--only 01-transitions,05-keyframes` cuts only those.
"""
import sys
import tomllib
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

from PIL import Image

import clips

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
        if at >= end:
            break
    if not frames:
        raise SystemExit(f"{one['of']} is only {at / 1000:.1f} seconds long")
    # Rests on its last frame, so its end can be told from its beginning
    times[-1] += 700
    out = folder / f"{one['name']}{clips.ENDING}"
    if out.suffix == ".avif":
        clips.save_avif(frames, times, out)
    else:
        # Beside it first, so a run that's stopped leaves the old clip
        part = out.with_suffix(".part")
        frames[0].save(part, format="WEBP", save_all=True, append_images=frames[1:], duration=times, loop=0, quality=82, method=6)
        part.replace(out)
    print(f"{out.relative_to(ROOT).as_posix()}: {len(frames)} frames, {out.stat().st_size // 1024} KB")


def main():
    pages = sys.argv[1:]
    only = None
    if "--only" in pages:
        at = pages.index("--only")
        only = set(pages[at + 1].split(","))
        del pages[at:at + 2]
    # Half the cores: each clip is one core's work
    with ProcessPoolExecutor(4) as pool:
        for page in pages:
            settings = tomllib.loads((ROOT / "tools/studio/pages" / page / "cuts.toml").read_text(encoding="utf-8"))
            if only is not None and only - {one["name"] for one in settings["cut"]}:
                raise SystemExit(f"{page} has no {', '.join(sorted(only - {one['name'] for one in settings['cut']}))}")
            folder = ROOT / settings["images"]
            folder.mkdir(parents=True, exist_ok=True)
            cuts = [pool.submit(cut, one, folder, settings["width"]) for one in settings["cut"]
                    if only is None or one["name"] in only]
            for each in cuts:
                each.result()


if __name__ == "__main__":
    main()
