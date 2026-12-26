"""`python -m unittest test_planner` from tools/studio."""
import unittest

import planner

AREA = planner.Area(4096, 4096)


def shot(name="a", window=(120, 80, 480, 360), **rest):
    return {"id": name, "window": list(window), "crop": ".card", **rest}


def boxes(batch):
    return [[v + (card.dx if i % 2 == 0 else card.dy) for i, v in enumerate(planner.footprint(card.shot))]
            for card in batch.cards]


class PlannerTest(unittest.TestCase):
    def assertNoOverlap(self, batch, area):
        placed = boxes(batch)
        for i, a in enumerate(placed):
            self.assertTrue(a[0] >= area.corner and a[1] >= area.corner, a)
            self.assertTrue(a[2] <= area.width and a[3] <= area.height - area.bottom, a)
            for b in placed[i + 1:]:
                self.assertTrue(a[2] <= b[0] or b[2] <= a[0] or a[3] <= b[1] or b[3] <= a[1], (a, b))

    def test_as_many_as_fit_with_no_cap(self):
        batches = planner.plan([shot(str(i)) for i in range(40)], AREA)
        self.assertEqual([20, 20], [len(b.cards) for b in batches])
        for batch in batches:
            self.assertNoOverlap(batch, AREA)

    def test_moves_by_whole_steps(self):
        for batch in planner.plan([shot(str(i)) for i in range(9)], AREA):
            for card in batch.cards:
                self.assertEqual((0, 0), (card.dx % planner.STEP, card.dy % planner.STEP))

    def test_small_cards_fill_the_gaps(self):
        area = planner.Area(2560, 1440)
        shots = [shot("big", (280, 140, 800, 480))] + [shot(str(i), (280, 140, 260, 200)) for i in range(3)]
        batches = planner.plan(shots, area)
        self.assertEqual(1, len(batches))
        self.assertNoOverlap(batches[0], area)

    def test_one_card_a_batch_has_the_real_pointer_or_the_keyboard(self):
        shots = [shot(str(i), do=[["type", "a"]]) for i in range(3)] + [shot("still")]
        batches = planner.plan(shots, AREA)
        self.assertEqual(3, len(batches))
        self.assertTrue(all(sum(planner.host_input(c.shot) for c in b.cards) == 1 for b in batches))

    def test_a_press_never_shares_a_batch_with_keys(self):
        shots = [shot("tab", do=[["click", "window", 5, 5], ["key", "tab"]]), shot("press", do=[["press", ".card"]]),
                 shot("still"), shot("hover", do=[["point", ".card"]])]
        batches = planner.plan(shots, AREA)
        self.assertEqual(2, len(batches))
        self.assertTrue(all({"tab", "press"} - {c.shot["id"] for c in b.cards} for b in batches))

    def test_pointing_in_an_application_shares_a_batch(self):
        shots = [shot(str(i), do=[["click", ".card"]]) for i in range(3)]
        self.assertEqual(1, len(planner.plan(shots, AREA)))
        clip = {"seconds": 1, "later": [[0.3, ["glide", "window", 0.5]]]}
        self.assertTrue(planner.host_input(shot(clip=clip)))

    def test_stills_join_clips_but_rates_do_not_mix(self):
        shots = [shot("a", clip={"fps": 30}), shot("b"), shot("c", clip={"fps": 10})]
        batches = planner.plan(shots, AREA)
        self.assertEqual([["a", "b"], ["c"]], sorted(sorted(c.shot["id"] for c in b.cards) for b in batches))

    def test_scale_and_settle_split_batches(self):
        batches = planner.plan([shot("a"), shot("b", scale=1.5), shot("c", settle=5)], AREA)
        self.assertEqual(3, len(batches))

    def test_alone_ones_are_not_moved(self):
        shots = [shot("w", do=[["wait", "1"]]), shot("s", solo=True), shot("g", presents="screen"),
                 shot("t", sheets={"theme/m:x": ""}), shot("d", do=[["click", "desktop .taskbar-entry"]])]
        batches = planner.plan(shots, AREA)
        self.assertEqual(5, len(batches))
        self.assertTrue(all(b.alone and not b.cards[0].dx and not b.cards[0].dy for b in batches))

    def test_footprint_takes_around_and_screen_crops(self):
        self.assertEqual([176, 96, 1264, 944], planner.footprint(shot(around=32)))
        self.assertEqual([0, 0, 1200, 880], planner.footprint(shot(crop=[0, 0, 100, 100])))

    def test_under_slides_to_stay_on_the_scenes_picture(self):
        moved = planner.shifted(planner.Card(shot(window=(900, 500, 480, 360), around=8), 48, 0))
        self.assertEqual([1056, 528, 992, 752, 776, 456], moved["under"])

    def test_shifted_moves_the_window_in_the_desktops_units(self):
        card = planner.Card(shot(crop=[130, 90, 10, 10], scale=1.5), 96, 48)
        moved = planner.shifted(card)
        self.assertEqual([184, 112, 480, 360], moved["window"])
        self.assertEqual([194, 122, 10, 10], moved["crop"])
        self.assertEqual([180, 120, 720, 540, 96, 48], moved["under"])
        self.assertEqual([120, 80, 480, 360], card.shot["window"])


if __name__ == "__main__":
    unittest.main()
