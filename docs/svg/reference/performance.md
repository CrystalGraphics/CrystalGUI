---
title: SVG performance
description: What makes a drawing slow, measured, and how to keep yours fast.
sidebar_position: 13
kind: reference
---

# SVG performance

<!-- remake: python tools/studio/studio.py take svg/reference/performance -->

Most drawings cost so little that you never have to think about it. **A drawing is only slow when lots of its shapes change on every
frame,** so this page is for a map with hundreds of moving pieces, a list with a hundred icons, or a UI that stutters and you don't
know why.

To look smooth at 60 frames a second, everything on the screen has to be drawn in about `16` milliseconds, the game too. This is how much
of that each of these takes on every frame:

<p><img src="../../../images/svg/reference/performance/costs.webp" alt="Three cards with 200 small green leaves each, and a bar for how much of a frame each one takes. Nothing moves: hardly any. One gold square turns: hardly any. All 200 turn: more than a whole frame" width="880"></p>

| A drawing `600` pixels wide, with | Takes about |
|---|---|
| 200 shapes that stand still | less than `0.5` ms |
| 200 that stand still, and one more that turns | less than `0.5` ms |
| 200 shapes, all turning | `20` ms |
| 1,000 shapes that stand still | `10` ms |
| 1,000 shapes, all turning | `70` ms, which is fewer than 15 frames a second |

**These are from one fast PC,** with an NVIDIA RTX 4070 SUPER, so yours will be different. What matters is how they compare with each other. Each
shape had a fill and a line round it, and a shape with only one of them takes less.

---

## Move as little as you can

**A shape that stands still is drawn once, then kept.** So the number of shapes that move matters far more than the number there are.

- **Move one shape over the others,** not the others under it. For a radar, turn the beam and leave the map alone.
- **Turning or resizing a group counts as moving everything in it.** Take what doesn't have to move out of the group.
- **To turn or move the whole drawing, turn or move its `SvgElement`,** not a group inside it, and give that element
  [will-change: transform](../../css/reference/motion/transforms.md#will-change). CrystalGUI then draws the shapes once, saves the picture, and
  turns that. The 200 shapes that took `20` ms take less than `0.5` ms this way.
- **An animation that never stops makes its shape move on every frame.** Let it stop when it has done its job. For one that's written in the
  file, `drawing.pauseAnimations()` stops it while it isn't needed.
- **A shape wider or taller than 256 pixels on the screen isn't kept,** so it's drawn again on every frame. A few of those don't matter. Hundreds do.

---

## Use a picture when nothing has to reach inside

A file in CSS and the same file in an `SvgElement` look the same, and cost nothing while they stand still. **They don't cost the same to
make.** This is how long a hundred icons take to be ready:

| 100 icons as | Takes about |
|---|---|
| `background: url("…")` | `2` ms |
| an `SvgElement` each | `60` to `100` ms, which players see as a hitch when your window opens |

That's because every shape in an `SvgElement` is an element with a style of its own. So for an icon in a list, use `url()` or
[icon()](../../css/styling/icons.md). Use an `SvgElement` when your CSS, your Java or the pointer has to reach the shapes.

---

## Have fewer shapes

CrystalGUI keeps the shapes it has drawn side by side in one hidden picture, `1024` pixels wide and `1024` tall. When they don't all fit,
some are drawn again on every frame. That's why 1,000 shapes cost `10` ms here while standing still, and 200 cost nearly nothing.

- **Leave out what's too small to see.** Files from drawing programs often have thousands of tiny pieces.
- **Leave out lines that nobody would miss.** A shape with a fill and a line round it takes up room twice.
- **Don't join lots of shapes into one huge `path`.** It's wider than 256 pixels, so it isn't kept: 1,000 shapes in one path took `40` ms.
- **Use a PNG for something huge that never changes,** such as a detailed world map, and put an `SvgElement` on top of it for the parts
  that light up.

---

## Filters, masks and clip paths

Putting one of them on a `600` by `600` drawing with something moving in it added less than `0.5` ms here, so use them freely on one or two things. They're
work for the graphics card, and **they cost more the bigger they are on the screen**:

- **Put a filter on the shape that needs it,** not on the whole drawing.
- **Don't make its [region](filters.md#give-a-glow-more-room) much bigger than the glow.**
- **For a hard edge, a [clip path](clipping-and-masks.md#clippath-cut-to-a-shape) is the cheapest.**

---

## Changing a drawing from Java

- **Change the shapes you have,** as `bar.width(80)` does. Removing them and appending new ones makes every element again.
- **Change a number when it's different,** such as when the player's health goes down, and not on every frame.
- **`onMove` runs each time the pointer moves,** so keep what it does short.

---

## Find out what's slow

1. **Take the drawing off your page.** If the UI is still slow, it isn't the drawing.
2. **Take out its animations.** If that fixes it, too much is moving.
3. **Take out half of its shapes,** then the other half. The slow half has the shape you're looking for.
4. **Open the Frame Profiler** from CrystalGUI's launcher, and press **Record** while your page is open. It shows what each frame spent its time on.
