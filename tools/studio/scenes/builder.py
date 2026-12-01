"""Builds a scene block by block, then turns it into as few commands as it can.

    w = World(seed=15, biome="warm_ocean")
    w.land(lambda x, d: 0)                        # the height of the land at each spot
    w.fill(-2, 1, 18, 2, 4, 18, "stone_bricks")   # a wall, 18 blocks in front of the camera
    w.tree(-12, 20, 8, "oak_log", "oak_leaves", spread=4)
    w.commands()

x is how far right, y is up, and d is how far in front of the camera. The ground's top blocks are at y = 0, so anything
on the ground starts at y = 1. North is away from the camera. Every choice comes from the seeds, so a scene is always the
same. Keep to blocks that a still picture can have:
  * no light sources: their light flickers, so the screen never stops changing
  * no slabs, stairs or walls beside still water: it can fill them, then spill out of them
"""
import math

import numpy as np

# Where d = 0 and y = 0 are in the world, then how much of it a scene covers
ZC, Y0 = 60, -56
WIDE, NEAR, FAR, TOP, DEEP = 96, -8, 104, 50, -5
# What's placed last, because it needs the block under it
PLANTS = ("grass", "fern", "tall_grass", "large_fern", "lily_pad", "sugar_cane", "vine", "lantern", "pink_petals", "azalea",
          "flowering_azalea", "moss_carpet", "poppy", "dandelion", "cornflower", "allium", "azure_bluet", "oxeye_daisy",
          "white_tulip", "pink_tulip", "red_tulip", "orange_tulip", "lily_of_the_valley", "blue_orchid", "peony", "lilac",
          "rose_bush", "sunflower", "small_dripleaf", "big_dripleaf", "spore_blossom", "hanging_roots", "candle", "seagrass", "bamboo")
DOUBLE = {"tall_grass", "large_fern", "peony", "lilac", "rose_bush", "sunflower"}


def late(block):
    """When a block is placed: whole blocks first, then water, then plants and doors."""
    name = block.split("[")[0]
    if name == "water":
        return 1
    return 2 if name in PLANTS or name.startswith("potted_") or name.endswith("_door") else 0


def stair(mat, facing, half="bottom"):
    return f"{mat}_stairs[facing={facing},half={half}]"


def slab(mat, kind="bottom"):
    return f"{mat}_slab[type={kind}]"


def noise(seed, scale):
    """Smooth noise from 0 to 1, as a function of two numbers."""
    grid = np.random.RandomState(seed).rand(256, 256)

    def at(x, d):
        u, v = x / scale + 1000, d / scale + 1000
        i, j = math.floor(u), math.floor(v)
        a, b = u - i, v - j
        a, b = a * a * (3 - 2 * a), b * b * (3 - 2 * b)
        g = lambda p, q: grid[p & 255][q & 255]
        return (g(i, j) * (1 - a) + g(i + 1, j) * a) * (1 - b) + (g(i, j + 1) * (1 - a) + g(i + 1, j + 1) * a) * b

    return at


def smooth(t):
    t = max(0.0, min(1.0, t))
    return t * t * (3 - 2 * t)


class World:
    def __init__(self, seed, biome="plains"):
        self.cells, self.rng, self.biome = {}, np.random.RandomState(seed), biome
        self.height = {}

    # ── Blocks ──

    def set(self, x, y, d, block):
        self.cells[(int(x), int(y), int(d))] = block

    def get(self, x, y, d):
        return self.cells.get((int(x), int(y), int(d)), "air" if y >= 1 else "dirt")

    def empty(self, x, y, d):
        return self.get(x, y, d) == "air"

    def put(self, x, y, d, block):
        """Only where nothing is yet."""
        if self.empty(x, y, d):
            self.set(x, y, d, block)

    def fill(self, x1, y1, d1, x2, y2, d2, block):
        for x in range(min(x1, x2), max(x1, x2) + 1):
            for y in range(min(y1, y2), max(y1, y2) + 1):
                for d in range(min(d1, d2), max(d1, d2) + 1):
                    self.set(x, y, d, block() if callable(block) else block)

    def pick(self, *choices):
        """One of several (block, weight) pairs."""
        blocks, weights = zip(*choices)
        w = np.array(weights, dtype=float)
        return blocks[self.rng.choice(len(blocks), p=w / w.sum())]

    def top(self, x, d):
        return self.height.get((int(x), int(d)), 0)

    # ── Land ──

    def land(self, height, surface=None):
        """Hills, or a bed for water where the height is below 0. Use `surface` for anything but grass on top."""
        for x in range(-WIDE, WIDE + 1):
            for d in range(NEAR, FAR + 1):
                h = int(round(height(x, d)))
                self.height[(x, d)] = h
                for y in range(max(0, h - 3) if h >= 0 else h - 1, h):
                    self.set(x, y, d, "dirt")
                for y in range(0, max(0, h - 3)):
                    self.set(x, y, d, "stone")
                for y in range(h + 1, 1):
                    self.set(x, y, d, "air")
                self.set(x, h, d, surface(x, d, h) if surface else "grass_block")

    def soften(self):
        """Moss on the edge of each step in the land, because a grass block's sides are dirt."""
        for (x, d), h in self.height.items():
            if self.get(x, h, d) == "grass_block" and any(
                    self.height.get((x + a, d + b), h) < h for a, b in ((0, -1), (1, 0), (-1, 0))):
                self.set(x, h, d, "moss_block")

    def meadow(self, seed, flowers, density=0.30, near=NEAR, far=45, tall=0.10):
        """Grass, and flowers that grow in drifts, only on bare grass."""
        drift, kind = noise(seed, 5.0), noise(seed + 1, 8.0)
        for x in range(-50, 51):
            for d in range(near, far):
                h = self.top(x, d)
                if self.get(x, h, d) not in ("grass_block", "moss_block") or not self.empty(x, h + 1, d):
                    continue
                r = self.rng.rand()
                if drift(x, d) > 0.60 and r < 0.55:
                    self.plant(x, h + 1, d, flowers[int(kind(x, d) * 0.999 * len(flowers))])
                elif r < density:
                    self.plant(x, h + 1, d, "tall_grass" if self.rng.rand() < tall else self.pick(("grass", 5), ("fern", 1)))

    def plant(self, x, y, d, name):
        """A plant, both halves of it if it's two blocks tall, where there's room."""
        if not self.empty(x, y, d):
            return
        if name in DOUBLE:
            if self.empty(x, y + 1, d):
                self.set(x, y, d, f"{name}[half=lower]")
                self.set(x, y + 1, d, f"{name}[half=upper]")
        else:
            self.set(x, y, d, name)

    # ── Trees ──

    def blob(self, cx, cy, cd, rx, ry, rd, leaves, rough=0.35):
        """A soft, uneven clump of leaves."""
        rng = self.rng
        for x in range(math.floor(cx - rx - 1), math.ceil(cx + rx + 2)):
            for y in range(math.floor(cy - ry - 1), math.ceil(cy + ry + 2)):
                for d in range(math.floor(cd - rd - 1), math.ceil(cd + rd + 2)):
                    r = ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 + ((d - cd) / rd) ** 2
                    if r < 1 - rough * rng.rand():
                        block = leaves() if callable(leaves) else leaves
                        self.put(x, y, d, f"{block}[persistent=true]")

    def limb(self, a, b, log):
        """A branch from one point to another, with bark all the way round."""
        a, b = np.array(a, dtype=float), np.array(b, dtype=float)
        steps = int(max(abs(b - a)) * 2) + 1
        along = int(np.argmax(abs(b - a)))
        axis, log = ("x", "y", "z")[along], log.replace("_log", "_wood")
        for i in range(steps + 1):
            x, y, d = np.round(a + (b - a) * i / steps).astype(int)
            self.set(x, y, d, f"{log}[axis={axis}]")

    def tree(self, x, d, h, log, leaves, spread, flat=0.6, lean=0.0, clumps=6, size=2.6, droop=0.0):
        """A trunk that leans, branches that reach out and up, and a clump of leaves on each."""
        ground = self.top(x, d) + 1
        rng = self.rng
        bend = x + lean * h
        fork = ground + int(h * 0.55)
        self.limb((x, ground, d), (x + lean * h * 0.4, fork, d), log)
        self.limb((x + lean * h * 0.4, fork, d), (bend, ground + h, d), log)
        for side in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if rng.rand() < 0.75:
                for y in range(self.top(x + side[0], d + side[1]) + 1, ground + 1):
                    self.put(x + side[0], y, d + side[1], f"{log.replace('_log', '_wood')}[axis=y]")
        turn = rng.rand() * math.tau
        ends = [(bend, ground + h + size * 0.3, d)]
        for i in range(clumps):
            angle = turn + math.tau * i / clumps + rng.uniform(-0.3, 0.3)
            reach = spread * rng.uniform(0.75, 1.05)
            start = fork + rng.randint(0, max(1, int(h * 0.35)))
            end = (bend + math.cos(angle) * reach, ground + h * rng.uniform(0.75, 1.0), d + math.sin(angle) * reach)
            t = (start - fork) / max(1, ground + h - fork)
            self.limb((x + lean * h * (0.4 + 0.6 * t), start, d), end, log)
            ends.append(end)
        for ex, ey, ed in ends:
            s = size * rng.uniform(0.85, 1.15)
            self.blob(ex, ey + 0.5, ed, s, s * flat, s, leaves)
        if droop:
            for (lx, ly, ld), block in list(self.cells.items()):
                if "_leaves" in block and abs(lx - bend) < spread + size + 1 and abs(ld - d) < spread + size + 1 \
                        and ly > ground + 2 and self.empty(lx, ly - 1, ld) and rng.rand() < droop:
                    for k in range(1, rng.randint(2, 5)):
                        if ly - k <= self.top(lx, ld) + 2 or not self.empty(lx, ly - k, ld):
                            break
                        self.set(lx, ly - k, ld, block)

    def cypress(self, x, d, h, wide=1.95, leaves="spruce_leaves"):
        """A tall, narrow tree."""
        ground = self.top(x, d) + 1
        self.set(x, ground, d, "spruce_log[axis=y]")
        for y in range(1, h + 1):
            t = y / h
            r = wide * math.sin(math.pi * min(1, 0.18 + 0.82 * t)) ** 0.6 if t < 1 else 0.2
            for ax in range(-2, 3):
                for ad in range(-2, 3):
                    if ax * ax + ad * ad <= r * r + 0.1:
                        self.put(x + ax, ground + y, d + ad, f"{leaves}[persistent=true]")

    def woods(self, seed, near, kinds, gap=5.5, side=0, far=92):
        """A natural edge of trees behind the garden. With `side`, it comes closer at the sides."""
        rng = np.random.RandomState(seed)
        placed = []
        for _ in range(2600):
            d = rng.uniform(near - side, far)
            x = rng.uniform(-min(WIDE - 8, 1.25 * d + 8), min(WIDE - 8, 1.25 * d + 8))
            edge = near - side * smooth((abs(x) - 16) / 12)
            if d < edge or any((x - a) ** 2 + (d - b) ** 2 < gap * gap for a, b in placed):
                continue
            placed.append((x, d))
        for x, d in sorted(placed):
            log, leaves, low, high = kinds[rng.randint(len(kinds))]
            h, x, d = rng.randint(low, high + 1), int(x), int(d)
            ground = self.top(x, d) + 1
            if not self.empty(x, ground, d):
                continue
            self.fill(x, ground, d, x, ground + h, d, f"{log}[axis=y]")
            for k in range(3):
                self.blob(x + rng.uniform(-1, 1), ground + h * (0.62 + 0.2 * k), d + rng.uniform(-1, 1),
                          3.1 - 0.6 * k, 2.1, 3.1 - 0.6 * k, leaves)

    # ── Commands ──

    def commands(self):
        """Clears the whole area, then builds the scene. Next to each other, the same blocks share one command."""
        box = lambda a, b: (f"{a[0]} {a[1] + Y0} {ZC - a[2]} {b[0]} {b[1] + Y0} {ZC - b[2]}")
        low, high = (-WIDE, DEEP, NEAR), (WIDE, TOP, FAR)
        out = ["gamerule commandModificationBlockLimit 100000000", "gamerule doTileDrops false", "gamerule randomTickSpeed 0",
               f"fill {box((-WIDE, 1, NEAR), high)} air", f"fill {box(low, (WIDE, 0, FAR))} dirt",
               f"fillbiome {box((-WIDE, DEEP, NEAR), (WIDE, TOP, FAR))} {self.biome}"]
        groups = {}
        for at, block in self.cells.items():
            if at[0] < -WIDE or at[0] > WIDE or at[2] < NEAR or at[2] > FAR or at[1] < DEEP or at[1] > TOP:
                continue
            if block == "air" and at[1] >= 1 or block == "dirt" and at[1] <= 0:
                continue
            groups.setdefault((late(block), "half=upper" in block, block), set()).add(at)
        for key in sorted(groups, key=lambda k: (k[0], k[1], k[2] != "air", k[2])):
            left, block = groups[key], key[2]
            for start in sorted(left):
                if start not in left:
                    continue
                x, y, d = start
                x2, y2, d2 = x, y, d
                while (x2 + 1, y, d) in left:
                    x2 += 1
                while all((a, y, d2 + 1) in left for a in range(x, x2 + 1)):
                    d2 += 1
                while all((a, y2 + 1, b) in left for a in range(x, x2 + 1) for b in range(d, d2 + 1)):
                    y2 += 1
                for a in range(x, x2 + 1):
                    for b in range(y, y2 + 1):
                        for c in range(d, d2 + 1):
                            left.discard((a, b, c))
                if (x, y, d) == (x2, y2, d2):
                    out.append(f"setblock {x} {y + Y0} {ZC - d} {block}")
                else:
                    out.append(f"fill {box((x, y, d), (x2, y2, d2))} {block}")
        return out
