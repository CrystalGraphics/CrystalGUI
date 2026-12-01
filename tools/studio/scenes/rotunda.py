"""A white rotunda with a weathered copper dome, on a lily pond between willows."""
import math

from scenes.builder import World, noise, slab, smooth, stair
from scenes.garden import BIRCH, DARK, OAK, SPRUCE, hills, inward, petals, ring


def build():
    w = World(15, "warm_ocean")
    C, white = 19, "smooth_quartz"
    n, m = noise(26, 6.0), noise(27, 14.0)
    back = hills(35, start=33, rise=10)
    shore = lambda x, d: math.hypot(x / 15.5, (d - 17) / 12.5) + 0.22 * (n(x, d) - 0.5)

    def height(x, d):
        r = shore(x, d)
        if r < 1:
            return -1 - min(2, round((1 - r) * 5))
        out = (r - 1) * 14
        return 0.9 * smooth(out / 3) + 1.5 * smooth((out - 5) / 10) * m(x, d) + back(x, d) * smooth(out / 8)

    def surface(x, d, h):
        if h < 0:
            return w.pick(("sand", 4), ("gravel", 1), ("clay", 1))
        return w.pick(("grass_block", 5), ("moss_block", 2), ("gravel", 1)) if h == 0 else "grass_block"

    w.land(height, surface)
    for (x, d), h in w.height.items():
        if h < 0:
            for y in range(h + 1, 1):
                w.set(x, y, d, "water")

    # The round terrace, with two steps down to the water
    for y in (-3, -2, -1, 0):
        ring(w, 0, C, y, -1, 7.4, lambda x, d: w.pick(("stone_bricks", 4), ("mossy_stone_bricks", 2), ("andesite", 2)))
    ring(w, 0, C, 1, 6.4, 7.4, lambda x, d: slab(white))
    ring(w, 0, C, 1, -1, 6.4, white)
    ring(w, 0, C, 1, -1, 5.0, lambda x, d: "polished_andesite" if (x + d) % 2 else "calcite")
    ring(w, 0, C, 1, 3.4, 4.2, "polished_andesite")

    # Eight columns, a moulded ring and a weathered copper dome
    posts = [(2, 5), (5, 2), (5, -2), (2, -5), (-2, -5), (-5, -2), (-5, 2), (-2, 5)]
    for x, d in posts:
        w.set(x, 2, C + d, "chiseled_quartz_block")
        w.fill(x, 3, C + d, x, 5, C + d, "quartz_pillar")
        w.set(x, 6, C + d, "chiseled_quartz_block")
    ring(w, 0, C, 7, 4.3, 6.1, lambda x, d: white if math.hypot(x, d) < 5.75 else stair(white, inward(x, d), "top"))
    ring(w, 0, C, 8, 4.0, 6.6, lambda x, d: slab(white))
    copper = "waxed_oxidized_cut_copper"
    for y in range(8, 13):
        r = 5.0 * math.sqrt(max(0, 1 - ((y - 8) / 4.9) ** 2))
        for x in range(-6, 7):
            for d in range(-6, 7):
                q = math.hypot(x, d)
                if q <= r + 0.25 and q > r - 1.6:
                    edge = q > r - 0.75
                    rib = x == 0 or d == 0 or abs(x) == abs(d)
                    w.set(x, y, C + d, "waxed_weathered_cut_copper" if rib and not edge else copper)
                    if edge and y > 8:
                        w.set(x, y, C + d, stair(copper, inward(x, d)))
    ring(w, 0, C, 12, -1, 1.5, slab(copper))
    w.set(0, 12, C, copper)
    w.set(0, 13, C, "waxed_oxidized_copper")
    w.set(0, 14, C, "end_stone_brick_wall")

    # In the middle, an urn full of flowers
    w.set(0, 2, C, "chiseled_quartz_block")
    w.set(0, 3, C, "quartz_pillar")
    w.blob(0, 4.0, C, 1.7, 0.6, 1.7, "flowering_azalea_leaves", rough=0.0)
    w.blob(0, 5.0, C, 1.1, 0.6, 1.1, "flowering_azalea_leaves", rough=0.0)

    # Stepping stones from the near bank
    for x, d in ((7, 3), (6, 5), (5, 6), (5, 8), (4, 9), (3, 11)):
        for a, b in ((0, 0), (1, 0)):
            w.set(x + a, 0, d + b, slab(w.pick(("stone_brick", 3), ("mossy_stone_brick", 2)), "top").replace("]", ",waterlogged=true]"))

    # A rocky bank behind it, with a small fall of water
    rock = lambda: w.pick(("stone", 5), ("andesite", 4), ("mossy_cobblestone", 3), ("tuff", 1))
    cliff = noise(28, 4.0)
    for x in range(-25, -5):
        for d in range(27, 38):
            tall = round(6.4 * smooth((d - 27.5 - 1.4 * cliff(x, d)) / 2.6) * smooth((x + 26) / 5) * smooth((-5.0 - x) / 3))
            g = w.top(x, d)
            for y in range(min(g, 0), tall + 1):
                w.set(x, y, d, rock())
            if tall > max(g, 0):
                w.height[(x, d)] = tall
                w.set(x, tall, d, "moss_block" if w.rng.rand() < 0.55 else "grass_block")
    fall = -14
    edge = next(d for d in range(26, 38) if min(w.top(fall + a, d) for a in (-1, 0, 1)) >= 5)
    for x in (fall - 1, fall, fall + 1):
        for d in range(edge, edge + 3):
            for y in range(5, 9):
                w.set(x, y, d, "air")
            w.set(x, 4, d, rock())
            w.set(x, 5, d, "water")
        w.set(x, 5, edge + 3, rock())
        for d in range(20, edge):
            for y in range(1, 9):
                w.set(x, y, d, "air")
            if w.get(x, 0, d) != "water":
                w.set(x, 0, d, "water")
                w.set(x, -1, d, "gravel")
                w.height[(x, d)] = -1
    for d in range(edge, edge + 3):
        for x in (fall - 2, fall + 2):
            w.fill(x, 4, d, x, 5, d, rock)

    w.tree(-19, 14, 8, "oak_log", lambda: w.pick(("oak_leaves", 4), ("azalea_leaves", 1)), 4.2, lean=0.14, clumps=8, size=2.7, droop=0.62)
    w.tree(17, 20, 9, "oak_log", lambda: w.pick(("oak_leaves", 4), ("azalea_leaves", 1)), 4.4, lean=-0.16, clumps=8, size=2.8, droop=0.62)
    w.tree(11, 33, 7, "cherry_log", "cherry_leaves", 4.0, lean=-0.06, clumps=6, size=2.6, droop=0.2)
    w.tree(-24, 38, 7, "cherry_log", "cherry_leaves", 3.8, clumps=6, size=2.6, droop=0.2)
    petals(w, 11, 33, 6)
    w.woods(35, 39, [OAK, DARK, BIRCH, SPRUCE], side=9)

    still = noise(29, 4.0)
    for (x, d), h in sorted(w.height.items()):
        if abs(x) > 22 or d > 40:
            continue
        if h < 0 and w.get(x, 0, d) == "water" and still(x, d) > 0.66 and shore(x, d) > 0.5 and w.empty(x, 1, d) and w.rng.rand() < 0.55 \
                and abs(x - fall) > 3:
            w.set(x, 1, d, "lily_pad")
        wet = any(w.get(x + a, 0, d + b) == "water" for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        if h == 0 and wet and w.empty(x, 1, d) and w.get(x, 0, d) in ("grass_block", "moss_block"):
            if d > 13 and w.rng.rand() < 0.13:
                w.fill(x, 1, d, x, int(w.rng.randint(2, 4)), d, "sugar_cane")
            elif w.rng.rand() < 0.5:
                w.plant(x, 1, d, w.pick(("fern", 3), ("blue_orchid", 2), ("allium", 2), ("white_tulip", 1)))
    w.soften()
    w.meadow(45, ["allium", "azure_bluet", "white_tulip", "cornflower", "pink_tulip"], density=0.24)
    return w
