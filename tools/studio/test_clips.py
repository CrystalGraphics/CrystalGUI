"""clips.py: a WebP clip is lossy at 95 unless it says otherwise, lossless means every pixel, and an AVIF keeps its timing."""
import tempfile
import unittest
import weakref
from pathlib import Path

import numpy as np
from PIL import Image, ImageSequence

import clips
import compose


def frames(count=6, size=(64, 48)):
    out = []
    for i in range(count):
        picture = np.zeros((size[1], size[0], 3), dtype=np.uint8)
        picture[:, :, 0] = np.arange(size[0], dtype=np.uint8)[None, :] * 3
        picture[10:20, 4 + i * 6:20 + i * 6, 1] = 200
        out.append(Image.fromarray(picture))
    return out


class ClipsTest(unittest.TestCase):

    def setUp(self):
        self.folder = Path(tempfile.mkdtemp())

    def test_lossless_keeps_every_pixel_of_every_frame(self):
        path = self.folder / "a.webp"
        made = frames()
        clips.save(made, 25, path, lossless=True)
        with Image.open(path) as back:
            self.assertEqual(back.n_frames, len(made))
            for shown, was in zip(ImageSequence.Iterator(back), made):
                self.assertTrue(np.array_equal(np.asarray(shown.convert("RGB")), np.asarray(was)))

    def test_a_clip_is_lossy_by_default_with_every_frame_and_its_timing(self):
        path = self.folder / "b.webp"
        made = frames()
        clips.save(made, 25, path)
        with Image.open(path) as back:
            self.assertEqual(back.n_frames, len(made))
            worst = max(float(np.abs(np.asarray(shown.convert("RGB")).astype(int) - np.asarray(was).astype(int)).mean())
                        for shown, was in zip(ImageSequence.Iterator(back), made))
            self.assertEqual(back.info["duration"], 40)
        self.assertLess(worst, 3.0, "q95 stays close to the game's pixels on average")

    def test_a_clip_whose_frames_do_not_change_saves(self):
        path = self.folder / "c.webp"
        same = frames(1) * 4
        clips.save(same, 25, path, lossless=True)
        with Image.open(path) as back:
            self.assertEqual(back.n_frames, 4)

    def test_a_slow_glow_never_leaves_old_patches(self):
        # A third of a level each frame: no frame differs from the last by enough to see, and the last is far from the first
        made = [Image.new("RGB", (64, 48), (round(20 + i / 3), 10, 40)) for i in range(90)]
        path = self.folder / "d.webp"
        clips.save(made, 30, path)
        with Image.open(path) as back:
            back.seek(back.n_frames - 1)
            last = np.asarray(back.convert("RGB")).astype(int)
        self.assertLess(np.abs(last - np.asarray(made[-1]).astype(int)).max(), 5)

    def test_a_redrawn_square_leaves_no_line_round_it(self):
        # A light turning round on near-black: each frame redraws some squares beside others that stay
        y, x = np.mgrid[0:200, 0:320]
        band = np.exp(-((np.hypot((x - 160) / 1.6, y - 100) - 60) / 18) ** 2)[..., None]
        made = []
        for i in range(20):
            turn = np.arctan2(y - 100, x - 160) + i / 20
            light = np.stack([np.clip(np.sin(turn), 0, 1) * 180, np.clip(-np.sin(turn), 0, 1) * 160, np.full(x.shape, 60.0)], 2)
            made.append(Image.fromarray((light * band + 12).astype(np.uint8)))
        path = self.folder / "e.webp"
        clips.save(made, 30, path, quality=85)
        with Image.open(path) as back:
            worst = max(np.abs(np.asarray(shown.convert("RGB")).astype(int) - np.asarray(was).astype(int)).max()
                        for shown, was in zip(ImageSequence.Iterator(back), made))
        self.assertLess(worst, 25)


class HeldFramesTest(unittest.TestCase):
    def test_a_clip_that_holds_still_for_a_while_saves(self):
        still, moved = Image.new("RGB", (64, 32), (10, 20, 30)), Image.new("RGB", (64, 32), (200, 90, 20))
        with tempfile.TemporaryDirectory() as folder:
            path = Path(folder) / "held.webp"
            clips.save([still] * 10 + [moved] * 10, 20, path)
            self.assertTrue(path.is_file())
            clips.save([still] * 10, 20, path)
            self.assertTrue(path.is_file())


class AvifTest(unittest.TestCase):

    def setUp(self):
        self.path = Path(tempfile.mkdtemp()) / "a.avif"

    def test_every_frame_its_time_and_its_colours_are_kept(self):
        made = frames(size=(65, 49))   # an odd size, which is the size it stays
        clips.save(made, 25, self.path)
        with Image.open(self.path) as back:
            self.assertEqual((back.format, back.n_frames, back.size), ("AVIF", len(made), (65, 49)))
            for shown, was in zip(ImageSequence.Iterator(back), made):
                shown.load()
                self.assertEqual(shown.info["duration"], 40)
                self.assertLess(np.abs(np.asarray(shown.convert("RGB")).astype(int) - np.asarray(was).astype(int)).mean(), 3)

    def test_frames_that_do_not_change_become_one_that_lasts_as_long(self):
        still, moved = Image.new("RGB", (64, 32), (10, 20, 30)), Image.new("RGB", (64, 32), (200, 90, 20))
        clips.save([still] * 10 + [moved] * 5, 20, self.path)
        lasts = []
        with Image.open(self.path) as back:
            for i in range(back.n_frames):
                back.seek(i)
                back.load()
                lasts.append(back.info["duration"])
        self.assertEqual(lasts, [500, 250])

    def test_frames_read_one_at_a_time_make_the_same_file_and_are_let_go(self):
        made, alive = frames(), []

        def read(i):
            frame = made[i].copy()
            alive.append(weakref.ref(frame))
            self.assertLessEqual(sum(one() is not None for one in alive), 3)
            return frame

        for name, how in (("a.avif", {}), ("a.webp", {}), ("b.webp", {"lossless": True})):
            path = self.path.with_name(name)
            clips.save(clips.faded(made, 4), 25, path, **how)
            whole = path.read_bytes()
            clips.save(clips.faded(clips.Frames(len(made), read), 4), 25, path, **how)
            self.assertEqual(path.read_bytes(), whole)

    def test_a_clip_that_fades_ends_beside_its_start(self):
        made = [Image.new("RGB", (8, 8), (value, 0, 0)) for value in (40, 100, 100, 100, 100)]
        self.assertEqual([frame.getpixel((0, 0))[0] for frame in clips.faded(made, 3)], [40, 100, 50, 0, 20])

    def test_a_slow_glow_ends_where_the_game_did(self):
        made = [Image.new("RGB", (64, 48), (round(20 + i / 3), 10, 40)) for i in range(90)]
        clips.save(made, 30, self.path)
        with Image.open(self.path) as back:
            back.seek(back.n_frames - 1)
            self.assertLess(np.abs(np.asarray(back.convert("RGB")).astype(int) - np.asarray(made[-1]).astype(int)).max(), 5)

    def test_a_still_is_close_and_a_retake_of_it_is_the_same(self):
        rng = np.random.default_rng(1)
        was = np.asarray(frames(1, (320, 200))[0]).astype(int)
        noisy, changed = was.copy(), was.copy()
        few = rng.random(was.shape[:2]) < .05
        noisy[few] = np.clip(noisy[few] + 1, 0, 255)
        changed[100:102, 40:120] += 14
        files = []
        for name, pixels in (("was", was), ("noisy", noisy), ("changed", changed)):
            files.append(self.path.with_name(name + ".avif"))
            clips.save_still(Image.fromarray(np.clip(pixels, 0, 255).astype(np.uint8)), files[-1])
        self.assertLess(np.abs(np.asarray(compose.load(files[0])).astype(int) - was).mean(), 1)
        self.assertTrue(compose.looks_the_same(files[1], files[0]))
        self.assertFalse(compose.looks_the_same(files[2], files[0]))

    def test_a_lossless_clip_stays_webp(self):
        was, clips.ENDING = clips.ENDING, ".avif"
        try:
            self.assertEqual([clips.ending(p) for p in ({}, {"lossless": True}, {"webp": "its AVIF is larger"}, {"zoom": 6})],
                             [".avif", ".webp", ".webp", ".webp"])
        finally:
            clips.ENDING = was
        with self.assertRaises(ValueError):
            clips.save(frames(), 25, self.path, lossless=True)


if __name__ == "__main__":
    unittest.main()
