"""A picture that says `identical = true` fails when its panels differ, and says where: `python -m unittest test_identical`."""
import unittest

from PIL import Image

import studio


def card(colour, mark=None):
    picture = Image.new("RGB", (40, 30), colour)
    if mark:
        picture.putpixel(mark, (255, 255, 255))
    return picture


class Identical(unittest.TestCase):
    def test_panels_that_match_pass(self):
        studio.alike([[card("red")], [card("red")], [card("red")]], lambda frame: "")

    def test_a_clip_that_matches_every_frame_passes(self):
        frames = lambda: [card("red"), card("blue", (3, 3))]
        studio.alike([frames(), frames()], lambda frame: f" at frame {frame}")

    def test_a_still_that_differs_names_its_panels_and_where(self):
        with self.assertRaises(ValueError) as caught:
            studio.alike([[card("red")], [card("red")], [card("red", (5, 7))]], lambda frame: "")
        message = str(caught.exception)
        self.assertIn("panels 2 and 3 differ", message)
        self.assertIn("(5, 7", message)

    def test_a_clip_that_differs_in_one_frame_names_the_frame(self):
        one = [card("red"), card("blue"), card("green")]
        two = [card("red"), card("blue"), card("green", (1, 1))]
        with self.assertRaises(ValueError) as caught:
            studio.alike([one, two], lambda frame: f" at frame {frame}")
        self.assertIn("panels 1 and 2 differ at frame 2", str(caught.exception))

    def test_one_panel_has_nothing_to_compare(self):
        with self.assertRaises(ValueError):
            studio.alike([[card("red")]], lambda frame: "")


if __name__ == "__main__":
    unittest.main()
