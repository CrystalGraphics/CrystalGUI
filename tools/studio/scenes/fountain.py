"""A tiered fountain in a round court, with a curved pergola of white columns, blossom and cypresses."""
import math

from scenes.builder import World, slab, stair
from scenes.garden import BIRCH, CHERRY, OAK, cone, hills, inward, ring


def build():
    w = World(12, "cherry_grove")
    w.land(hills(22, start=40, rise=8))
    C = 18
    white = "smooth_quartz"
    stone = lambda: w.pick(("stone_bricks", 7), ("mossy_stone_bricks", 1), ("cracked_stone_bricks", 1))

    # Round paving in bands, and the walk up to it
    for x in range(-13, 14):
        for d in range(C - 13, C + 14):
            r = math.hypot(x, d - C)
            if r <= 12.4:
                turn = (math.degrees(math.atan2(d - C, x)) + 382.5) % 45
                w.set(x, 0, d, "polished_andesite" if 7.3 < r <= 8.4 or 11.4 < r
                      else "polished_diorite" if min(turn, 45 - turn) / 57.3 * r < 0.75 else stone())
    for d in range(-8, C - 11):
        for x in range(-2, 3):
            w.set(x, 0, d, "polished_andesite" if abs(x) == 2 else stone())

    # The basin
    ring(w, 0, C, -2, -1, 6.4, "dark_prismarine")
    for y in (-1, 0, 1):
        ring(w, 0, C, y, -1, 5.4, "water")
        ring(w, 0, C, y, 5.4, 6.4, "quartz_bricks")
    ring(w, 0, C, 2, 5.4, 6.4, slab(white))
    ring(w, 0, C, 1, 6.4, 7.3, lambda x, d: stair(white, inward(x, d)))

    # The stem
    w.fill(-1, -1, C - 1, 1, 1, C + 1, "quartz_bricks")
    for x, d in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        w.set(x, 2, C + d, stair(white, inward(x, d)))
        w.set(x, 3, C + d, "air")
    w.fill(0, 2, C, 0, 9, C, "quartz_pillar")
    # The wide bowl, curving out from underneath
    ring(w, 0, C, 4, 0.5, 1.5, lambda x, d: stair(white, inward(x, d), "top"))
    ring(w, 0, C, 5, 0.5, 2.5, white)
    ring(w, 0, C, 5, 2.5, 3.3, lambda x, d: stair(white, inward(x, d), "top"))
    ring(w, 0, C, 6, 0.5, 2.3, "water")
    ring(w, 0, C, 6, 2.3, 3.3, white)
    for x, d in ((3, 0), (-3, 0), (0, 3), (0, -3)):
        w.set(x, 6, C + d, "water")
    # Above it, a slim stem that the water runs down
    w.fill(0, 6, C, 0, 7, C, "quartz_pillar")
    w.set(0, 8, C, "chiseled_quartz_block")
    w.set(0, 9, C, "water")

    # Behind it, a curved pergola of white columns
    posts = []
    for k in range(9):
        a = math.radians(10 + 20 * k)
        x, d = round(14 * math.cos(a)), round(C + 14 * math.sin(a))
        posts.append((x, d))
        w.set(x, 0, d, "polished_andesite")
        w.set(x, 1, d, "chiseled_quartz_block")
        w.fill(x, 2, d, x, 5, d, "quartz_pillar")
        w.set(x, 6, d, "chiseled_quartz_block")
        for sx, sd in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            w.put(x + sx, 1, d + sd, stair(white, inward(sx, sd)))
            w.put(x + sx, 6, d + sd, stair(white, inward(sx, sd), "top"))
    for x in range(-17, 18):
        for d in range(C - 1, C + 18):
            r, a = math.hypot(x, d - C), math.degrees(math.atan2(d - C, x))
            if 5 <= a <= 175:
                if 13.3 < r <= 14.7:
                    w.set(x, 7, d, white)
                if 12.6 < r <= 15.4:
                    w.set(x, 8, d, slab(white))
    # Blossom tumbling over it, thickest at the columns
    blossom = lambda: w.pick(("cherry_leaves", 7), ("flowering_azalea_leaves", 2), ("azalea_leaves", 1))
    for i, (x, d) in enumerate(posts):
        w.blob(x + w.rng.uniform(-1, 1), 9.2, d + w.rng.uniform(-0.6, 0.6), w.rng.uniform(2.2, 3.4), w.rng.uniform(1.3, 1.9),
               w.rng.uniform(1.7, 2.3), blossom)
        for _ in range(7):
            a, b = x + w.rng.randint(-2, 3), d + w.rng.randint(-2, 1)
            if w.empty(a, 7, b):
                for k in range(w.rng.randint(1, 5)):
                    w.put(a, 8 - k, b, f"{blossom()}[persistent=true]")

    # Between the columns, clipped hedges with flowers in front of them
    for x in range(-16, 17):
        for d in range(C - 2, C + 17):
            r, a = math.hypot(x, d - C), math.degrees(math.atan2(d - C, x))
            if a < -8 or a > 188 or not w.empty(x, 1, d):
                continue
            if 15.2 < r <= 16.4:
                w.fill(x, 1, d, x, 2, d, "oak_leaves[persistent=true]")
            elif 12.4 < r <= 13.4:
                w.plant(x, 1, d, w.pick(("allium", 3), ("white_tulip", 3), ("pink_tulip", 2)))

    # Clipped beds on each side of the walk
    for side in (-1, 1):
        for x in range(4, 14):
            for d in range(2, 9):
                r = math.hypot(x, d - C)
                if r < 13.4:
                    continue
                if x in (4, 13) or d in (2, 8) or r < 14.5:
                    w.set(side * x, 1, d, "azalea_leaves[persistent=true]")
                else:
                    w.plant(side * x, 1, d, ("white_tulip", "allium", "pink_tulip")[(x + d) % 3])
        cone(w, side * 9, 4, 4)
    for k in range(10):
        a = math.radians(0 + 20 * k)
        w.cypress(round(19.5 * math.cos(a)), round(C + 19.5 * math.sin(a)), int(w.rng.randint(12, 15)), wide=1.7)
    w.woods(32, 47, [OAK, BIRCH, OAK, CHERRY], side=14, gap=5)
    w.soften()
    w.meadow(42, ["white_tulip", "azure_bluet", "oxeye_daisy"], density=0.10, tall=0.0)
    return w
