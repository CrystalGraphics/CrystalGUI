"""A curved red bridge over a stream, between cherry trees."""
import math

from scenes.builder import World, noise, slab, smooth
from scenes.garden import CHERRY, DARK, OAK, SPRUCE, half, hills, petals, stone_lantern


def build():
    w = World(13, "cherry_grove")
    n, m = noise(23, 7.0), noise(24, 17.0)
    middle = lambda d: 3.2 * math.sin((d - 18) / 10.0) * smooth(abs(d - 18) / 14)
    reach = lambda d: (6.3 + 1.6 * n(0, d) + max(0, 14 - d) * 0.38) * (1 - smooth((d - 32) / 12)) - 4 * smooth((d - 40) / 6)
    back = hills(33, start=36, rise=10)

    def height(x, d):
        off = abs(x - middle(d)) - reach(d) - 1.2 * (n(x, d) - 0.5)
        if off < 0:
            return -1 - min(2, round(-off * 0.55))
        bank = 1.6 * smooth(off / 4.5) + 1.4 * smooth((off - 6) / 10) * m(x, d)
        return bank + back(x, d) * smooth(off / 9)

    def surface(x, d, h):
        if h < 0:
            return w.pick(("sand", 3), ("gravel", 2), ("clay", 1))
        if h == 0:
            return w.pick(("grass_block", 5), ("moss_block", 3), ("gravel", 1), ("stone", 1))
        return "grass_block"

    w.land(height, surface)
    for (x, d), h in w.height.items():
        if h < 0:
            for y in range(h + 1, 1):
                w.set(x, y, d, "water")

    # The bridge: a curve of half-blocks, with a handrail that follows it
    red, near, far, span = "mangrove", 17, 20, 11
    level = lambda x: round(2 * (2.2 + 3.7 * (1 - (x / (span + 0.6)) ** 2)))
    for x in range(-span, span + 1):
        k = level(x)
        for d in range(near, far + 1):
            edge = d in (near, far)
            for t in range(4 if edge else 2):
                half(w, x, k - t, d, red)
            if edge:
                half(w, x, k + 4, d, red)
    for x in (-11, -8, -5, -2, 2, 5, 8, 11):
        k = level(x)
        for d in (near, far):
            for t in range(1, 6):
                half(w, x, k + t, d, "dark_oak")
            half(w, x, k + 6, d, "polished_blackstone")
    for x in (-6, 6):
        for d in (near, far):
            y = (level(x) - 4) // 2
            w.fill(x, -3, d, x, y - 1, d, "stripped_mangrove_log[axis=y]")
        w.fill(x, 2, near, x, 2, far, "stripped_mangrove_log[axis=z]")
        for d in (near - 1, far + 1):
            w.set(x, 2, d, "stripped_mangrove_log[axis=z]")

    # Stone at each end, and steps up to it
    rock = lambda: w.pick(("stone_bricks", 3), ("mossy_stone_bricks", 3), ("mossy_cobblestone", 1), ("andesite", 2))
    for side in (-1, 1):
        w.fill(side * 12, -1, near - 1, side * 13, 2, far + 1, rock)
        for d in range(near, far + 1):
            w.set(side * 12, 2, d, slab("stone_brick"))
            for x in range(13, 20):
                h = w.top(side * x, d)
                w.set(side * x, max(h, 0), d, w.pick(("dirt_path", 4), ("gravel", 1), ("mossy_cobblestone", 1)))
                for y in range(max(h, 0) + 1, 5):
                    w.set(side * x, y, d, "air")
        for d in (near - 1, far + 1):
            w.set(side * 12, 3, d, "stone_brick_wall")
            w.set(side * 12, 4, d, slab("stone_brick"))

    def boulder(x, d, r):
        y = w.top(x, d)
        for a in range(-2, 3):
            for b in range(-2, 3):
                for c in range(-1, 3):
                    if (a / r) ** 2 + (b / r) ** 2 + (c / (r * 0.8)) ** 2 < 1 - 0.25 * w.rng.rand():
                        w.set(x + a, max(y, -1) + c, d + b, w.pick(("andesite", 4), ("stone", 3), ("mossy_cobblestone", 3)))

    for x, d, r in ((-9, 11, 1.6), (-10, 13, 1.2), (10, 24, 1.8), (9, 12, 1.4), (-7, 26, 1.5), (11, 8, 1.8), (-12, 6, 1.7)):
        boulder(x, d, r)

    for x, d in ((-14, 14), (14, 25)):
        stone_lantern(w, x, d)

    blossom = "cherry_leaves"
    w.tree(-13, 23, 8, "cherry_log", blossom, 4.6, lean=0.28, clumps=7, size=2.8, droop=0.25)
    w.tree(16, 15, 8, "cherry_log", blossom, 4.4, lean=-0.10, clumps=6, size=2.8, droop=0.25)
    w.tree(13, 28, 8, "cherry_log", blossom, 4.4, lean=-0.2, clumps=6, size=2.7, droop=0.2)
    w.tree(-19, 15, 7, "cherry_log", blossom, 4.0, lean=0.05, clumps=6, size=2.6, droop=0.2)
    w.tree(-9, 35, 8, "cherry_log", blossom, 4.0, lean=0.1, clumps=6, size=2.6, droop=0.15)
    w.tree(1, 48, 10, "cherry_log", blossom, 5.0, clumps=8, size=3.2, droop=0.15)
    for x, d, r in ((-13, 23, 8), (16, 15, 7), (13, 28, 6), (-19, 15, 6)):
        petals(w, x, d, r)
    w.woods(33, 38, [SPRUCE, DARK, CHERRY, OAK, SPRUCE], side=10)

    # Reeds and irises at the edge, and lily pads where the water's still
    still = noise(25, 4.0)
    for (x, d), h in sorted(w.height.items()):
        if not -24 < x < 24 or not -8 < d < 46:
            continue
        if h < 0 and still(x, d) > 0.66 and abs(x - middle(d)) > reach(d) - 3.4 and w.rng.rand() < 0.6 and w.empty(x, 1, d):
            w.set(x, 1, d, "lily_pad")
        wet = any(w.get(x + a, 0, d + b) == "water" for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        if h == 0 and wet and w.empty(x, 1, d) and w.get(x, 0, d) in ("grass_block", "moss_block"):
            if d > 10 and w.rng.rand() < 0.12:
                w.fill(x, 1, d, x, int(w.rng.randint(2, 4)), d, "sugar_cane")
            elif w.rng.rand() < 0.45:
                w.plant(x, 1, d, w.pick(("fern", 3), ("blue_orchid", 2), ("allium", 2), ("large_fern", 1))
                        if w.get(x, 0, d) == "grass_block" else "fern")
    w.soften()
    w.meadow(43, ["pink_tulip", "azure_bluet", "allium", "white_tulip"], density=0.22)
    return w
