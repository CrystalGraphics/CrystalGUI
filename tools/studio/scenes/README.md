# The scenes

Each garden can go behind the windows in any page's pictures. Put its name at the top of the page's `pictures.toml`, such
as `scene = "rotunda"`. A stage can have a small copy behind it: `image("studio:textures/rotunda.png")`.

**A scene is always exactly the same**, because every choice in it comes from fixed seeds.

## `rotunda`

A white rotunda with a weathered copper dome, on a lily pond between willows. *Make frosted glass* and *Effects and
movement* use it.

![A white rotunda with a green dome, on a blue lily pond with trees around it](rotunda.webp)

## `bridge`

A curved red bridge over a stream, between cherry trees.

![A curved red bridge over a blue stream, with pink cherry trees on both banks](bridge.webp)

## `moon-gate`

A round gate in a white wall with a curving tiled roof. There's bamboo, blossom, and a zigzag path over a pond.

![A round gate in a white wall, with bamboo on the left, a pink cherry tree on the right, and a pond in front](moon-gate.webp)

## `fountain`

A tiered fountain in a round court, with a curved pergola of white columns, blossom and cypresses.

![A white fountain with blue water, in front of a curved row of white columns covered in pink blossom](fountain.webp)

## `cottage`

A pale stone cottage with a slate roof, a gabled wing and a bay window, behind deep flower beds.

![A pale stone cottage with a dark roof, white gables and a teal door, with a path between flower beds](cottage.webp)

## Add or change one

A scene is `<name>.py`, with a `build()` that returns a `World`. If the name has a hyphen, use an underscore in the file's
name. Then add it to `scenes.toml`, with its `camera`:

```python
from scenes.builder import World


def build():
    w = World(seed=16)
    w.land(lambda x, d: 0)
    w.fill(-3, 1, 20, 3, 5, 20, "stone_bricks")     # a wall, 20 blocks in front of the camera
    w.tree(-10, 22, 8, "oak_log", "oak_leaves", spread=4)
    w.soften()
    w.meadow(50, ["poppy", "oxeye_daisy"])
    return w
```

- [`builder.py`](builder.py) says how the coordinates work, and which blocks to avoid. [`garden.py`](garden.py) has the
  parts that several scenes share.
- **Make it about 20 blocks wide and 10 to 12 tall, about 20 blocks in front of the camera.** Then it fits the pictures.
- Run `python tools/studio/studio.py scene <name>`. It takes this page's picture, and makes the small copy for stages if
  the scene has a `stage`. **Look at both.**
- **If any pages use the scene, take their pictures again.** `studio.py check` lists the ones that are out of date. Then
  read their descriptions, in case they say something that's changed.
