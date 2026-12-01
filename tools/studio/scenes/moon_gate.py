"""A round gate in a white wall with a curving tiled roof, with bamboo, blossom and a zigzag path
over a pond."""
import math

from scenes.builder import World, noise, slab, smooth, stair
from scenes.garden import CHERRY, DARK, OAK, SPRUCE, half, hills, petals, stone_lantern


def build():
    w = World(14, "warm_ocean")
    n, m = noise(46, 6.0), noise(47, 15.0)
    back = hills(36, start=44, rise=9, side=0)
    shore = lambda x, d: math.hypot(x / 18.0, (d - 8) / 6.6) + 0.2 * (n(x, d) - 0.5)

    def height(x, d):
        r = shore(x, d)
        if r < 1:
            return -1 - min(2, round((1 - r) * 4))
        return back(x, d) + 1.1 * smooth((abs(x) - 20) / 8) * smooth((20 - d) / 8) * m(x, d)

    def surface(x, d, h):
        if h < 0:
            return w.pick(("sand", 3), ("gravel", 2))
        return w.pick(("moss_block", 4), ("grass_block", 3)) if h == 0 and d < 24 else "grass_block"

    w.land(height, surface)
    for (x, d), h in w.height.items():
        if h < 0:
            for y in range(h + 1, 1):
                w.set(x, y, d, "water")

    # A white wall whose tiled top rises and falls, and rises highest over the gate
    white, tile, W = "white_concrete", "deepslate_tile", 20
    R, cy = 4.45, 5.0
    top = lambda x: round(2 * (7.1 + 4.7 * math.exp(-(x / 6.9) ** 2) + 0.75 * math.cos((abs(x) - 4) * 0.36) * smooth((abs(x) - 6) / 4)))
    for x in range(-34, 35):
        level = top(x)
        for d in (W, W + 1):
            w.set(x, 1, d, "stone_bricks")
            for y in range(2, level // 2):
                w.set(x, y, d, white)
            for k in range(2 * (level // 2) + 1, level + 3):
                half(w, x, k, d, tile)
            if w.get(x, level // 2, d) == "air":
                w.set(x, level // 2, d, white)
        for d in (W - 1, W + 2):
            half(w, x, level + 1, d, tile)
            half(w, x, level + 2, d, tile)
        w.put(x, 1, W - 1, stair("stone_brick", "north"))

    # The round gate, with a pale stone rim that stands out from the wall
    for x in range(-6, 7):
        for y in range(1, 11):
            r = math.hypot(x, y - cy)
            for d in (W - 1, W, W + 1, W + 2):
                if r <= R:
                    w.set(x, y, d, "air")
                elif r <= R + 1.35 and W - 1 <= d <= W + 1:
                    w.set(x, y, d, "polished_andesite")
    for x in range(-2, 3):
        for d in range(W - 1, W + 3):
            w.set(x, 0, d, "polished_andesite")

    # Lattice windows, one on each side, shaped like a lantern
    for side in (-1, 1):
        for x in range(9, 14):
            for y in range(2, 6):
                corner = x in (9, 13) and y in (2, 5)
                edge = x in (9, 13) or y in (2, 5)
                w.set(side * x, y, W, white if corner else "polished_deepslate" if edge else "dark_oak_fence")
                if not edge:
                    w.set(side * x, y, W + 1, "air")

    # Through the gate: a paved court, and a small pavilion to the right whose roof shows above the wall
    for d in range(W + 2, 42):
        for x in range(-3, 4):
            w.set(x, 0, d, "polished_andesite" if abs(x) == 3 else w.pick(("stone_bricks", 5), ("mossy_stone_bricks", 1)))
    pavilion(w, 15, 29, 3)
    stone_lantern(w, 0, 37)
    w.set(0, 0, 37, "polished_andesite")
    for x in (-5, -4, 4, 5):
        for d in range(24, 40, 2):
            w.plant(x, 1, d, w.pick(("azalea", 2), ("flowering_azalea", 2), ("large_fern", 1)))
    w.tree(-1, 45, 8, "cherry_log", "cherry_leaves", 4.4, clumps=7, size=2.9, droop=0.2)

    # A zigzag path of flat stones over the water
    flat = lambda: w.pick(("stone_bricks", 4), ("andesite", 1), ("mossy_stone_bricks", 1))
    route = [(5, d) for d in range(-4, 6)] + [(x, 5) for x in range(5, -5, -1)] + [(-4, d) for d in range(5, 12)] + \
            [(x, 11) for x in range(-4, 2)] + [(0, d) for d in range(11, 20)]
    for x, d in route:
        for a in (0, 1):
            for b in (0, 1):
                w.set(x + a, 0, d + b, flat())
                w.set(x + a, 1, d + b, "air")
    for x in range(-1, 2):
        for d in range(15, 20):
            w.set(x, 0, d, flat())

    # Low, mossy rocks at the water's edge
    def boulder(x, d, rx, ry, rd):
        for a in range(-4, 5):
            for b in range(-3, 4):
                high = [c for c in range(-1, 4) if (a / rx) ** 2 + (b / rd) ** 2 + (c / ry) ** 2 < 1 - 0.18 * w.rng.rand()]
                for c in high:
                    w.set(x + a, c, d + b, w.pick(("andesite", 5), ("stone", 3), ("mossy_cobblestone", 2)))
                if high and max(high) >= 1 and w.rng.rand() < 0.55 and w.empty(x + a, max(high) + 1, d + b):
                    w.set(x + a, max(high) + 1, d + b, "moss_carpet")

    boulder(-15, 14, 2.6, 2.3, 1.7)
    boulder(-12, 15, 1.5, 1.4, 1.2)
    boulder(10, 15, 1.7, 1.4, 1.3)
    boulder(12, 14, 1.2, 1.1, 1.1)

    def bamboo(cx, cd, count, rx, rd):
        for _ in range(count):
            x, d = int(round(cx + w.rng.normal() * rx)), int(round(cd + w.rng.normal() * rd))
            if d in (W - 1, W, W + 1, W + 2) or w.top(x, d) < 0 or not w.empty(x, 1, d) or w.get(x, 0, d) not in ("moss_block", "grass_block"):
                continue
            tall = int(w.rng.randint(8, 14))
            for y in range(1, tall + 1):
                leaves = "large" if y > tall - 2 else "small" if y > tall - 5 else "none"
                w.set(x, y, d, f"bamboo[age=1,leaves={leaves},stage=1]")

    bamboo(-20, 17, 60, 1.8, 0.8)
    bamboo(-17, 25, 190, 4.2, 1.4)
    bamboo(26, 25, 90, 3.6, 1.4)

    w.tree(16, 16, 8, "cherry_log", "cherry_leaves", 4.0, lean=-0.14, clumps=6, size=2.4, droop=0.25)
    petals(w, 15, 16, 6)
    w.tree(-9, 28, 10, "spruce_log", "spruce_leaves", 3.4, lean=0.06, clumps=6, size=2.2, flat=0.45)
    w.woods(36, 46, [SPRUCE, OAK, CHERRY, DARK], side=8)

    # Shrubs along the wall, lily pads, and irises at the edge of the water
    for x in range(-30, 31):
        for d in (17, 18):
            if abs(x) > 6 and w.empty(x, 1, d) and w.top(x, d) >= 0 and w.get(x, 0, d) in ("moss_block", "grass_block") and w.rng.rand() < 0.62:
                w.plant(x, 1, d, w.pick(("azalea", 3), ("flowering_azalea", 3), ("peony", 2), ("fern", 2)))
    still = noise(48, 3.6)
    for (x, d), h in sorted(w.height.items()):
        if abs(x) > 26 or d > 18:
            continue
        if h < 0 and w.get(x, 0, d) == "water" and still(x, d) > 0.58 and w.empty(x, 1, d) and w.rng.rand() < 0.5:
            w.set(x, 1, d, "lily_pad")
        wet = any(w.get(x + a, 0, d + b) == "water" for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        if h == 0 and wet and w.empty(x, 1, d) and w.get(x, 0, d) in ("moss_block", "grass_block") and w.rng.rand() < 0.5:
            w.plant(x, 1, d, w.pick(("fern", 3), ("blue_orchid", 3), ("allium", 1), ("white_tulip", 1)))
    w.soften()
    w.meadow(44, ["azure_bluet", "white_tulip", "blue_orchid"], density=0.16, tall=0.0)
    return w


def pavilion(w, cx, cd, r):
    """A small open pavilion whose roof turns up at its corners."""
    tile = "deepslate_tile"
    w.fill(cx - r - 1, 0, cd - r - 1, cx + r + 1, 0, cd + r + 1, "stone_bricks")
    w.fill(cx - r, 1, cd - r, cx + r, 1, cd + r, "polished_andesite")
    for x in (-r + 1, r - 1):
        for d in (-r + 1, r - 1):
            w.fill(cx + x, 2, cd + d, cx + x, 9, cd + d, "stripped_mangrove_log[axis=y]")
    for k in range(-r + 2, r - 1):
        for e in (-r + 1, r - 1):
            w.set(cx + k, 9, cd + e, "stripped_mangrove_log[axis=x]")
            w.set(cx + e, 9, cd + k, "stripped_mangrove_log[axis=z]")
    for i in range(r + 1):
        size = r + 1 - i
        for a in range(-size, size + 1):
            for x, d, facing in ((a, -size, "north"), (a, size, "south"), (-size, a, "east"), (size, a, "west")):
                w.set(cx + x, 10 + i, cd + d, stair(tile, facing))
    for x in (-1, 1):
        for d in (-1, 1):
            w.set(cx + x * (r + 1), 11, cd + d * (r + 1), slab(tile))
            w.set(cx + x * (r + 2), 11, cd + d * (r + 2), slab(tile))
    w.set(cx, 10 + r + 1, cd, "deepslate_tiles")
    w.set(cx, 11 + r + 1, cd, "deepslate_tile_wall")
