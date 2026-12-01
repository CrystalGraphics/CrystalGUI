"""A pale stone cottage with a slate roof, a gabled wing and a bay window, behind deep flower beds."""
import math

from scenes.builder import World, slab, stair
from scenes.garden import BIRCH, DARK, OAK, half, hills, petals


def build():
    w = World(11)
    w.land(hills(21, start=33))
    wander = lambda d: -2 + 2.2 * math.sin((18 - d) / 5.5)
    plinth = lambda: w.pick(("stone_bricks", 5), ("mossy_stone_bricks", 2), ("andesite", 2))
    wall, trim = "smooth_sandstone", "smooth_quartz"
    slate = lambda facing: stair("deepslate_tile", facing)
    ridge = lambda: slab("polished_deepslate")
    climb = lambda: w.pick(("flowering_azalea_leaves", 3), ("azalea_leaves", 2), ("cherry_leaves", 4))

    # The path, worn in the middle, with a few old stones in it
    for d in range(-6, 20):
        for x in range(-12, 10):
            off = abs(x - wander(d))
            if off < 1.35 + 0.5 * w.rng.rand():
                w.set(x, 0, d, w.pick(("dirt_path", 6), ("gravel", 1)) if off > 0.8
                      else w.pick(("dirt_path", 5), ("stone_bricks", 1), ("polished_andesite", 1)))

    # The long part, its ridge running left to right, and the gabled wing that stands in front of it
    w.fill(-10, 1, 20, 6, 1, 26, plinth)
    w.fill(-10, 2, 20, 6, 5, 26, wall)
    w.fill(-9, 1, 21, 5, 5, 25, "air")
    w.fill(1, 1, 17, 7, 1, 23, plinth)
    w.fill(1, 2, 17, 7, 6, 23, wall)
    w.fill(2, 1, 18, 6, 6, 22, "air")
    for y in range(6, 10):
        for x in (-10, 6):
            w.fill(x, y, 14 + y, x, y, 32 - y, wall)

    # The long roof, with white boards along its ends
    for i in range(4):
        for x in range(-11, 8):
            w.set(x, 5 + i, 19 + i, slate("north"))
            w.set(x, 5 + i, 27 - i, slate("south"))
        if i < 3:
            w.set(-11, 5 + i, 20 + i, stair(trim, "south", "top"))
            w.set(-11, 5 + i, 26 - i, stair(trim, "north", "top"))
    for x in range(-11, 8):
        w.set(x, 9, 23, ridge())
    # The wing's roof, and the white boards on its gable
    for i in range(4):
        for d in range(16, 24):
            w.set(0 + i, 6 + i, d, slate("east"))
            w.set(8 - i, 6 + i, d, slate("west"))
        w.fill(1 + i, 6 + i, 17, 7 - i, 6 + i, 17, wall)
        if i < 3:
            w.set(1 + i, 6 + i, 16, stair(trim, "west", "top"))
            w.set(7 - i, 6 + i, 16, stair(trim, "east", "top"))
    for d in range(16, 25):
        w.set(4, 10, d, ridge())
    w.set(4, 9, 16, trim)
    w.fill(4, 7, 17, 4, 8, 17, "glass_pane")
    w.set(4, 9, 17, trim)
    w.fill(2, 6, 17, 6, 6, 17, trim)

    # The bay window, under its own slates
    for x in (2, 6):
        w.set(x, 1, 16, "stone_bricks")
        w.fill(x, 2, 16, x, 4, 16, trim)
    w.fill(3, 1, 16, 5, 1, 16, "stone_bricks")
    w.fill(3, 2, 16, 5, 2, 16, trim)
    w.fill(3, 3, 16, 5, 4, 16, "glass_pane")
    w.fill(3, 2, 17, 5, 4, 17, "air")
    for x in range(1, 8):
        w.set(x, 5, 15, stair("deepslate_tile", "north"))
        w.set(x, 5, 16, "deepslate_tiles" if 1 < x < 7 else slab("deepslate_tile"))

    # The dormer
    w.fill(-9, 6, 19, -5, 9, 21, "air")
    for x in range(-9, -4):
        w.set(x, 5, 19, slate("north"))
    for x in (-9, -5):
        for i in (1, 2):
            w.set(x, 5 + i, 19 + i, slate("north"))
    w.fill(-8, 6, 20, -6, 7, 20, wall)
    w.fill(-7, 6, 20, -7, 7, 20, "glass_pane")
    w.fill(-7, 8, 20, -7, 8, 22, wall)
    for d in range(19, 23):
        w.set(-9, 7, d, slate("east"))
        w.set(-8, 8, d, slate("east"))
        w.set(-6, 8, d, slate("west"))
        w.set(-5, 7, d, slate("west"))
        w.set(-7, 9, d, ridge())
    w.set(-8, 7, 19, stair(trim, "west", "top"))
    w.set(-6, 7, 19, stair(trim, "east", "top"))
    w.set(-7, 8, 19, trim)

    # The chimney, wider at the bottom
    stack = lambda: w.pick(("stone_bricks", 5), ("andesite", 2), ("mossy_stone_bricks", 1))
    w.fill(-12, 1, 21, -12, 4, 25, stack)
    w.set(-12, 5, 21, stair("stone_brick", "north"))
    w.set(-12, 5, 25, stair("stone_brick", "south"))
    w.fill(-12, 5, 23, -12, 11, 24, stack)
    w.set(-12, 5, 22, stair("stone_brick", "north"))
    w.fill(-12, 12, 23, -12, 12, 24, "stone_brick_wall")

    def box(x1, x2, y, d):
        for x in range(x1, x2 + 1):
            w.set(x, y, d, "moss_block")
            w.set(x, y, d - 1, "spruce_trapdoor[facing=south,open=true,half=top]")
            w.plant(x, y + 1, d, w.pick(("pink_tulip", 4), ("allium", 2), ("white_tulip", 2)))
        w.set(x1 - 1, y, d, "spruce_trapdoor[facing=west,open=true,half=top]")
        w.set(x2 + 1, y, d, "spruce_trapdoor[facing=east,open=true,half=top]")

    w.fill(-8, 3, 20, -6, 4, 20, "glass_pane")
    for y in (3, 4):
        for x in (-9, -5):
            w.set(x, y, 19, "warped_trapdoor[facing=south,open=true,half=bottom]")
    box(-8, -6, 2, 19)
    box(3, 5, 2, 15)

    # The door, in a white frame, with a small slate hood
    w.set(-2, 1, 20, "warped_door[facing=north,half=lower,hinge=left]")
    w.set(-2, 2, 20, "warped_door[facing=north,half=upper,hinge=left]")
    for x in (-3, -1):
        w.fill(x, 1, 20, x, 3, 20, trim)
    w.set(-2, 3, 20, trim)
    for x in range(-3, 0):
        w.set(x, 0, 18, "stone_bricks")
        w.set(x, 0, 19, "polished_andesite")
    for x in range(-4, 1):
        w.set(x, 4, 19, stair("deepslate_tile", "north"))
    for x in (-4, 0):
        w.set(x, 3, 19, stair(trim, "north", "top"))

    # Roses around the door, and on the corners
    for x, d, high in ((-4, 19, 2), (0, 19, 2), (-5, 18, 1), (8, 17, 5), (8, 18, 3), (7, 16, 3), (-11, 19, 4), (-11, 20, 3), (-13, 23, 5)):
        for y in range(1, high + 1):
            w.put(x, y, d, f"{climb()}[persistent=true]")
    for cx, cy, cd, rx, ry in ((-4.4, 4.9, 18.6, 1.5, 0.8), (0.2, 4.9, 18.6, 1.2, 0.8), (-2, 5.4, 18.8, 1.6, 0.6), (8, 5.6, 16.8, 1.3, 1.1),
                               (-11, 5.2, 19, 1.4, 1.0)):
        w.blob(cx, cy, cd, rx, ry, 1.0, climb, rough=0.2)

    # Deep borders: tall flowers at the back, small ones at the front
    for x in list(range(-15, -5)) + list(range(1, 15)):
        front = 14.6 + 0.9 * math.sin(x * 0.8) - (2.4 if 0 < x < 9 else 0)
        back = 18 if x < 0 else 14 if x < 8 else 17
        for d in range(math.ceil(front) - 1, back + 1):
            if abs(x - wander(d)) < 2.3 or not w.empty(x, 1, d):
                continue
            deep = back - d
            if deep <= 1:
                w.plant(x, 1, d, w.pick(("peony", 5), ("lilac", 4), ("rose_bush", 1), ("large_fern", 1)))
            elif w.rng.rand() < 0.9:
                w.plant(x, 1, d, w.pick(("allium", 4), ("pink_tulip", 4), ("white_tulip", 4), ("azure_bluet", 2)))

    # A low flowering hedge, open where the path goes through
    gate = round(wander(9))
    for x in range(-24, 25):
        if abs(x - gate) > 2:
            w.set(x, 1, 9, f"{w.pick(('azalea_leaves', 6), ('flowering_azalea_leaves', 1))}[persistent=true]")
            if w.rng.rand() < 0.75:
                w.plant(x, 1, 8, w.pick(("white_tulip", 3), ("allium", 2), ("azure_bluet", 3)))

    w.tree(-19, 20, 8, "cherry_log", "cherry_leaves", 4.2, lean=0.10, clumps=6, size=2.7, droop=0.22)
    w.tree(14, 24, 9, "birch_log", "birch_leaves", 3.2, clumps=6, size=2.5, flat=0.8)
    w.tree(19, 18, 7, "cherry_log", "cherry_leaves", 3.8, lean=-0.08, clumps=6, size=2.5, droop=0.2)
    w.woods(31, 36, [OAK, OAK, BIRCH, DARK], side=11)
    petals(w, -19, 20, 7)
    petals(w, 19, 18, 6)
    w.soften()
    w.meadow(41, ["oxeye_daisy", "azure_bluet", "allium", "white_tulip"], density=0.22)
    return w
