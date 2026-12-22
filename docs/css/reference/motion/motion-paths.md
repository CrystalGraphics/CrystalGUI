---
title: Motion paths: move elements along a line
description: Every value for placing an element along a line, circle or shape, and moving it there.
sidebar_position: 15
kind: reference
---

# Motion paths: move elements along a line

<!-- remake: python tools/studio/studio.py take css/reference/motion/motion-paths -->

A motion path is a line that an element sits on, like a bead on a wire. You draw the wire with
[offset-path](#offset-path) and slide the bead with [offset-distance](#offset-distance). Change the distance over time
and the element travels along the line, turning to face the way it goes:

<img src="../../../../images/css/reference/motion/motion-paths/overview.webp" alt="Three arrows moving: a gold one round a circle, a blue one along an S-shaped curve and back, and a red one round a rounded rectangle, each pointing the way it travels" width="700">

```css
.gem {
    position: absolute;
    left: 0;
    top: 0;
    offset-path: circle(52px at 80px 75px);
    animation: travel 3s linear infinite;
}

@keyframes travel {
    from { offset-distance: 0%; }
    to   { offset-distance: 100%; }
}
```

| Property | What it does |
|---|---|
| [offset-path](#offset-path) | draws the line |
| [offset-distance](#offset-distance) | says how far along the line the element is |
| [offset-rotate](#offset-rotate) | turns the element to face along the line, or not |
| [offset-anchor](#offset-anchor) | chooses which point of the element sits on the line |
| [offset-position](#offset-position) | chooses where a circle or ray starts from |
| [offset](#offset) | sets all of them at once |

The line is measured in the element's **containing block**: usually the element it's directly inside. Moving along a
path doesn't move anything else, and players click the element where they see it.

---

## offset-path

The line the element sits on.

<img src="../../../../images/css/reference/motion/motion-paths/offset-path.webp" alt="Eight gold arrows spaced along each of six lines: a curve, a circle, a rounded rectangle, a triangle, an oval, and a straight ray heading up and right" width="724">

<details>
<summary>The rest of the CSS in these pictures</summary>

Each label is the CSS that's different in that panel. Each arrow has this too:

```css
.arrow {
    position: absolute;
    left: 0;
    top: 0;
    width: 18px;
    height: 12px;
    clip-path: polygon(0 0, 100% 50%, 0 100%);
    background: #d9a93f;
}

.a2 { offset-distance: 12.5%; }
.a3 { offset-distance: 25%; }
.a4 { offset-distance: 37.5%; }
.a5 { offset-distance: 50%; }
.a6 { offset-distance: 62.5%; }
.a7 { offset-distance: 75%; }
.a8 { offset-distance: 87.5%; }
```

</details>

```css
.arrow {
    offset-path: path('M 20 100 C 60 -30 170 160 215 30');
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | no line: the element stays where the layout put it | `offset-path: none` |
| `path('...')` | any line, written as SVG path data, in pixels from the containing block's top left | `offset-path: path('M 0 0 L 200 0')` |
| `circle()`, `ellipse()` | round [offset-position](#offset-position) unless `at` says where, starting at 3 o'clock and going clockwise | `offset-path: circle(50px at 50% 50%)` |
| `inset()`, `rect()`, `xywh()`, `polygon()`, `shape()` | the outline of the shape, written as for [clip-path](../images/masks-and-clipping.md#clip-path) | `offset-path: inset(20px round 24px)` |
| `border-box`, `padding-box`, `content-box` | the edge of the containing block | `offset-path: border-box` |
| `fill-box`, `stroke-box`, `view-box` | SVG's names for those edges: `fill-box` is `content-box`, and `stroke-box` and `view-box` are `border-box` | `offset-path: fill-box` |
| `ray(angle size)` | a straight line at an angle, `0deg` pointing up. `size` is how far `100%` reaches: `closest-side` (the default), `farthest-side`, `closest-corner`, `farthest-corner` or `sides`. Add `contain` to stop the element before the end | `offset-path: ray(90deg farthest-side)` |

- **A closed line,** such as a circle, goes round again past `100%`. An open one stops at its ends, and a ray carries on.
- **`url()` isn't taken.** On the web, it can name a path in an SVG. Here, copy that path's `d` into `path('...')` instead.

**How it combines:** CrystalGUI applies [translate, rotate and scale](transforms.md#translate-rotate-scale) first, then
the path, then [transform](transforms.md#transform). Any value except `none` makes the element a stacking context.

**Default:** `none` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## offset-distance

How far along the line the element is.

```css
.arrow {
    offset-distance: 50%;
}
```

The element sits halfway along its [offset-path](#offset-path). This is the property to animate.

**Values**

A length or a percentage of the whole line. It can be negative, which counts back round a closed line.

**How it combines:** it does nothing without an `offset-path`.

**Default:** `0` · **Inherited:** no · **Animates:** yes

**Used in:** no guides at the moment

---

## offset-rotate

Whether the element turns to face along the line.

<img src="../../../../images/css/reference/motion/motion-paths/offset-rotate.webp" alt="Four circles of arrows. With auto each points round the circle. With reverse each points the other way. With auto 90deg each points inward. With 0deg all point right" width="724">

```css
.arrow {
    offset-rotate: 0deg;
}
```

The arrow stays upright wherever it is on the line.

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | faces the way the line goes | `offset-rotate: auto` |
| `reverse` | faces back the way it came | `offset-rotate: reverse` |
| An angle | stays at that angle | `offset-rotate: 45deg` |
| `auto` or `reverse`, and an angle | faces along the line, turned by that much more | `offset-rotate: auto 90deg` |

**How it combines:** it does nothing without an `offset-path`.

**Default:** `auto` · **Inherited:** no · **Animates:** yes, between two angles, or two values that both say `auto`

**Used in:** no guides at the moment

---

## offset-anchor

The point of the element that sits on the line.

<img src="../../../../images/css/reference/motion/motion-paths/offset-anchor.webp" alt="A card on the right-hand side of a white circle, three ways: centred on the line, hanging below and right of it from its top left corner, and to its left, touching it with its right side" width="724">

```css
.arrow {
    offset-anchor: left top;
}
```

The element's top left corner follows the line.

**Values**

`auto`, which uses [transform-origin](transforms.md#transform-origin) (the middle, unless you change it), or the words,
lengths and percentages of a position such as `right` or `20px 10px`.

**How it combines:** it does nothing without an `offset-path`.

The position words work here too: `offset-anchor: center` puts the element's middle on the line, and `bottom` the middle of its bottom edge.

**Default:** `auto` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## offset-position

Where a `circle()`, `ellipse()` or `ray()` starts from, when it doesn't say `at`.

```css
.arrow {
    offset-position: left top;
    offset-path: ray(135deg);
}
```

The ray leaves the containing block's top left corner, heading down and right.

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | the middle of the containing block | `offset-position: normal` |
| `auto` | the element's own place | `offset-position: auto` |
| `center`, `bottom` and the other position words | that point of the containing block: `center` is its middle, and `bottom` the middle of its bottom edge | `offset-position: bottom` |
| A position | that point of the containing block | `offset-position: 20px 100%` |

**How it combines:** it does nothing to a `path()` or a shape with its own `at`.

**Default:** `normal` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## offset

Sets all five properties at once.

```css
.arrow {
    offset: path('M 0 0 L 200 0') 50% reverse;
}
```

**Values**

Write them in this order: [offset-position](#offset-position) (you can leave it out), [offset-path](#offset-path), then
[offset-distance](#offset-distance) and [offset-rotate](#offset-rotate) in either order. To set
[offset-anchor](#offset-anchor) too, put it last after a `/`, as in `offset: ray(90deg) 20px / left top`.

**How it combines:** it's a shorthand, so anything you leave out is set back to its default value.

**Default:** each property's own · **Inherited:** no · **Animates:** as each property does

**Used in:** no guides at the moment
