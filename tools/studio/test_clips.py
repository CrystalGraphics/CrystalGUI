"""clips.py: a clip is lossy at 95 unless it says otherwise, and lossless means every pixel."""
import tempfile
import unittest
from pathlib import Path

import numpy as np
from PIL import Image, ImageSequence

import clips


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


class HeldFramesTest(unittest.TestCase):
    def test_a_clip_that_holds_still_for_a_while_saves(self):
        still, moved = Image.new("RGB", (64, 32), (10, 20, 30)), Image.new("RGB", (64, 32), (200, 90, 20))
        with tempfile.TemporaryDirectory() as folder:
            path = Path(folder) / "held.webp"
            clips.save([still] * 10 + [moved] * 10, 20, path)
            self.assertTrue(path.is_file())
            clips.save([still] * 10, 20, path)
            self.assertTrue(path.is_file())


if __name__ == "__main__":
    unittest.main()
