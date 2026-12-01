"""What several scenes share: their hills, and small parts of a garden."""
import math

from scenes.builder import noise, slab, smooth

# Trees for `World.woods`: a log, its leaves, and the shortest and tallest trunk
OAK = ("oak_log", "oak_leaves", 6, 9)
BIRCH = ("birch_log", "birch_leaves", 7, 10)
DARK = ("dark_oak_log", "dark_oak_leaves", 6, 9)
SPRUCE = ("spruce_log", "spruce_leaves", 8, 11)
CHERRY = ("cherry_log", "cherry_leaves", 5, 8)


def hills(seed, start=34, rise=9, side=3.0):
    """Land that rises behind the garden, and a little at its sides."""
    a, b = noise(seed, 21.0), noise(seed + 1, 9.0)

    def at(x, d):
        back = smooth((d - start) / 46) * rise * (0.55 + 0.9 * a(x, d))
        edge = smooth((abs(x) - 17) / 22) * smooth((d - 8) / 16) * side * (0.5 + b(x, d))
        return back + edge + (0.5 if back + edge > 1 else 0) * (b(x + 40, d) - 0.5)

    return at


def ring(w, cx, cd, y, inner, outer, block):
    """A flat ring of blocks, or a whole disc if `inner` is below 0."""
    size = math.ceil(outer) + 1
    for x in range(-size, size + 1):
        for d in range(-size, size + 1):
            r = math.hypot(x, d)
            if inner < r <= outer:
                w.set(cx + x, y, cd + d, block(x, d) if callable(block) else block)


def inward(x, d):
    """The way stairs at (x, d) face to rise towards the middle."""
    if abs(x) >= abs(d):
        return "west" if x > 0 else "east"
    return "south" if d > 0 else "north"


def half(w, x, level, d, mat):
    """Half a block, whose top is `level` half-blocks up: how a curve looks smooth."""
    y, kind = (level - 1) // 2, "bottom" if level % 2 else "top"
    now = w.get(x, y, d)
    if now.startswith(f"{mat}_slab") and f"type={kind}" not in now:
        kind = "double"
    w.set(x, y, d, slab(mat, kind))


def petals(w, cx, cd, radius):
    """Fallen blossom under a cherry tree."""
    for x in range(cx - radius, cx + radius + 1):
        for d in range(cd - radius, cd + radius + 1):
            h = w.top(x, d)
            if math.hypot(x - cx, d - cd) < radius and w.get(x, h, d) == "grass_block" and w.empty(x, h + 1, d) and w.rng.rand() < 0.5:
                w.set(x, h + 1, d, f"pink_petals[flower_amount={w.rng.randint(1, 5)},facing={w.pick(('north', 1), ('east', 1), ('south', 1))}]")


def cone(w, x, d, h):
    """A clipped bush."""
    g = w.top(x, d) + 1
    for y in range(h):
        r = 1.5 * (1 - y / h) + 0.1
        for a in range(-1, 2):
            for b in range(-1, 2):
                if math.hypot(a, b) <= r:
                    w.set(x + a, g + y, d + b, "azalea_leaves[persistent=true]")


def stone_lantern(w, x, d):
    """A garden lantern, unlit, because light flickers."""
    y = w.top(x, d) + 1
    w.set(x, y, d, "chiseled_stone_bricks")
    w.set(x, y + 1, d, "andesite_wall")
    w.set(x, y + 2, d, "honeycomb_block")
    w.set(x, y + 3, d, slab("stone_brick"))
    for a, b, facing in ((1, 0, "east"), (-1, 0, "west"), (0, -1, "south"), (0, 1, "north")):
        w.put(x + a, y + 2, d + b, f"dark_oak_trapdoor[facing={facing},open=true,half=bottom]")
