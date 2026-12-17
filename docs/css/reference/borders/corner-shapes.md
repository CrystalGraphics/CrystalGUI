---
title: "Corner shapes: scoops, notches, bevels and squircles"
description: Every property for the shape of an element's corners, and for giving it another outline altogether.
sidebar_position: 2
kind: reference
---

# Corner shapes: scoops, notches, bevels and squircles

<!-- remake: python tools/studio/studio.py take css/reference/borders/corner-shapes -->

Look at the corners of a ticket for a train or a fair. They aren't square, and they aren't rounded off either: a quarter
circle has been bitten out of each one. A name tag has its corners cut off straight. **CSS can draw an element's corners
in shapes like these.**

<p><img src="../../../../images/css/reference/borders/corner-shapes/overview.webp" alt="Two cards. A gold ticket that says Admit one, with a quarter circle bitten out of each corner, and a red name tag that says Alex, with its corners cut off straight" width="752"></p>

A shaped corner is two decisions. **How big** the corner is comes from
[border-radius](borders-and-corners.md#border-radius), which you may know from rounding corners off. **What's drawn
there** comes from `corner-shape`:

```java
UIElement ticket = new UIElement();
ticket.addClass("ticket");
ticket.append(new UIText("Admit one"));
```

```css
.ticket {
    background: #d9a93f;
    padding: 16px 28px;
    border-radius: 14px;        /* how big each corner is */
    corner-shape: scoop;        /* what's drawn there */
}
```

Take out the last line and the ticket has ordinary round corners. Take out the line before it and it has square ones,
whatever `corner-shape` says, because a corner with no size has nothing to shape.

Use a corner shape when the element is still a rectangle with something done to its corners. If it isn't a rectangle at
all, such as a diamond or a hexagon, use [border-shape](#border-shape).

| Property | What it does |
|---|---|
| [corner-shape](#corner-shape) | the shape of the corners |
| [corner](#corner) | their shape and their size, in one line |
| [border-shape](#border-shape) | another outline for the whole element, with the border drawn along it |

<details>
<summary>The rest of the CSS in the pictures on this page</summary>

```css
.card {
    width: 140px;
    height: 80px;
    align-items: center;
    justify-content: center;
    color: #f4e9d8;
    background: #5c4526;
}
```

</details>

---

<a id="corner-top-left-shape"></a><a id="corner-top-right-shape"></a><a id="corner-bottom-right-shape"></a><a id="corner-bottom-left-shape"></a><a id="corner-top-shape"></a><a id="corner-right-shape"></a><a id="corner-bottom-shape"></a><a id="corner-left-shape"></a><a id="corner-block-start-shape"></a><a id="corner-block-end-shape"></a><a id="corner-inline-start-shape"></a><a id="corner-inline-end-shape"></a><a id="corner-start-start-shape"></a><a id="corner-start-end-shape"></a><a id="corner-end-start-shape"></a><a id="corner-end-end-shape"></a>

## corner-shape

`corner-shape` chooses the shape of a rounded corner. A corner doesn't have to be a smooth curve: it can be cut straight
across, like the corner of a name tag, or bitten inwards, like the corner of a ticket.

[border-radius](borders-and-corners.md#border-radius) still says how big each corner is, and `corner-shape` says what's drawn there. **With no
`border-radius`, there's no corner to shape, so nothing changes.**

Each of these cards has `30px` corners with a different shape. `round` is the usual one, and `square` leaves the corner
as it was:

<p><img src="../../../../images/css/reference/borders/corner-shapes/corner-shape-keywords.webp" alt="Six brown cards with 30px corners. With round, the corners are quarter circles. With squircle, they're fuller and flatter. With bevel, they're cut straight across. With scoop, they curve inwards. With notch, a square is cut out of each one. With square, the card is a plain rectangle" width="724"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.card {
    width: 140px;
    height: 80px;
    align-items: center;
    justify-content: center;
    color: #f4e9d8;
    background: #5c4526;
}
```

</details>

```css
.card {
    border-radius: 12px;
    corner-shape: bevel;
}
```

This cuts all four of the card's corners straight across, `12px` in from each end.

**Values**

| Value | What it does | Try |
|---|---|---|
| `round` | a quarter of a circle, or of an oval | `corner-shape: round` |
| `squircle` | a curve that stays closer to the corner, between round and square | `corner-shape: squircle` |
| `bevel` | a straight cut across the corner | `corner-shape: bevel` |
| `scoop` | a curve that goes inwards | `corner-shape: scoop` |
| `notch` | a rectangle cut out of the corner | `corner-shape: notch` |
| `square` | a square corner, as if there were no radius | `corner-shape: square` |
| `superellipse()` | any shape between these, from a number. `superellipse(1)` is `round`, `2` is `squircle`, `0` is `bevel` and `-1` is `scoop`. A bigger number is squarer, `superellipse(infinity)` is `square` and `superellipse(-infinity)` is `notch` | `corner-shape: superellipse(1.5)` |

Use one to four values. They go to the corners in the same order as [border-radius](borders-and-corners.md#border-radius): top left, top
right, bottom right, then bottom left.

**Borders, outlines and shadows follow the shape,** and so do the background, [overflow](../layout/scrolling-and-resizing.md#overflow)'s
cut and where the pointer reaches the element:

<p><img src="../../../../images/css/reference/borders/corner-shapes/corner-shape-borders.webp" alt="Six cards. A gold border follows scooped corners. A dashed border follows bevelled corners. A double border follows notched corners. A gold glow follows scooped corners. A gold outline follows bevelled corners. A gold border and an inner glow follow two bevelled corners and two square ones" width="800"></p>

**How it combines:** there's also a property for each corner and each side. Each side's property takes one or two values.

| Property | Sets |
|---|---|
| `corner-top-left-shape` | the top left corner |
| `corner-top-right-shape` | the top right corner |
| `corner-bottom-right-shape` | the bottom right corner |
| `corner-bottom-left-shape` | the bottom left corner |
| `corner-top-shape` | the two top corners |
| `corner-right-shape` | the two right corners |
| `corner-bottom-shape` | the two bottom corners |
| `corner-left-shape` | the two left corners |

Each of them also has a [logical name](../logical-properties.md), which does the same:

| Property | Is the same as |
|---|---|
| `corner-start-start-shape` | `corner-top-left-shape` |
| `corner-start-end-shape` | `corner-top-right-shape` |
| `corner-end-start-shape` | `corner-bottom-left-shape` |
| `corner-end-end-shape` | `corner-bottom-right-shape` |
| `corner-block-start-shape` | `corner-top-shape` |
| `corner-block-end-shape` | `corner-bottom-shape` |
| `corner-inline-start-shape` | `corner-left-shape` |
| `corner-inline-end-shape` | `corner-right-shape` |

- **A shadow with a [material()](../images/image-values.md#material) only uses its colour** on a shaped corner.
- **A [border-image](border-images.md#border-image) is cut to the shape,** but doesn't bend round it.

**Default:** `round` · **Inherited:** no · **Animates:** yes. One shape flows into the other

**Used in:** no guides at the moment

---

## border-shape

`border-shape` gives an element another outline instead of its rectangle, such as a diamond, a circle or a hexagon. Its
border, background and shadows follow that outline, and players can only click inside it.

It uses the same shapes as [clip-path](../images/masks-and-clipping.md#clip-path), such as `polygon()` and `circle()`.
The difference is the border: `clip-path` cuts it off, but `border-shape` draws it along the shape.

With one shape, the border is a line along it. With two, the border colour fills the space between them:

<p><img src="../../../../images/css/reference/borders/corner-shapes/border-shape.webp" alt="Six cards. A gold line goes round a diamond. A gold line goes round a circle. A dashed gold line goes round an oval. A thick gold ring is between two circles. Gold fills the space between a rectangle and a diamond inside it. A glowing gold line goes round a hexagon" width="824"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.card {
    width: 140px;
    height: 80px;
    align-items: center;
    justify-content: center;
    color: #f4e9d8;
    background: #5c4526;
}
```

</details>

```css
.card {
    border: 4px solid gold;
    border-shape: polygon(50% 0, 100% 50%, 50% 100%, 0 50%);
}
```

This turns the card into a diamond with a gold line round it. The four pairs of numbers are the diamond's points: the
middle of the top, the middle of the right side, the middle of the bottom and the middle of the left side.

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | the element keeps its own outline | `border-shape: none` |
| One shape | the element has this outline, and the border is a line along it. Half of the line is outside the shape | `border-shape: circle(40px)` |
| Two shapes | the element has the first outline, and the border colour fills everything between the two | `border-shape: circle(40px) circle(30px)` |

The shapes are [clip-path](../images/masks-and-clipping.md#clip-path)'s: `inset()`, `rect()`, `xywh()`, `circle()`,
`ellipse()`, `polygon()` and `path()`.

**How it combines:** the line's thickness, colour and style come from the **top** border:
[border-top](borders-and-corners.md#border-top). **With no border width, there's no line.**

- **It replaces [border-radius](borders-and-corners.md#border-radius) and [corner-shape](#corner-shape).**
- **[outline](outlines.md#outline) stays a rectangle.**
- **A [border-image](border-images.md#border-image) isn't drawn** on an element with a `border-shape`.

**Default:** `none` · **Inherited:** no · **Animates:** yes, between two of the same kind of shape, as
[clip-path](../images/masks-and-clipping.md#clip-path) does

**Used in:** no guides at the moment


---

<a id="corner-top"></a><a id="corner-right"></a><a id="corner-bottom"></a><a id="corner-left"></a><a id="corner-block-start"></a><a id="corner-block-end"></a><a id="corner-inline-start"></a><a id="corner-inline-end"></a><a id="corner-top-left"></a><a id="corner-top-right"></a><a id="corner-bottom-right"></a><a id="corner-bottom-left"></a><a id="corner-start-start"></a><a id="corner-start-end"></a><a id="corner-end-start"></a><a id="corner-end-end"></a>

## corner

Sets the shape and the size of the corners in one line. It's [corner-shape](#corner-shape) and
[border-radius](borders-and-corners.md#border-radius) written together, in either order.

```css
.ticket {
    corner: scoop 14px;
}
```

That's the same as `corner-shape: scoop` and `border-radius: 14px`.

Here's a ticket with six of them. The last two set only one side or one corner, with the properties listed under *How it
combines*:

<p><img src="../../../../images/css/reference/borders/corner-shapes/corner.webp" alt="Six gold Admit one tickets. scoop 24px: every corner scooped in. bevel 24px: every corner cut off straight. 24px alone: round corners. scoop 40px 8px: big scoops top left and bottom right, small ones on the other two. corner-top notch 24px: square notches in the two top corners only. corner-bottom-right bevel 50px: one big straight cut at the bottom right" width="880"></p>

**Values**

| Value | What it does | Try |
|---|---|---|
| a shape and a length | corners of that shape and that size | `corner: bevel 12px` |
| only a length | round corners of that size | `corner: 12px` |
| only a shape | corners of that shape, with no size, so they look square until something gives them one | `corner: notch` |
| one to four lengths, with a shape | each corner its own size, in [border-radius](borders-and-corners.md#border-radius)'s order | `corner: scoop 20px 6px` |

**How it combines:**

- **Whichever half you leave out goes back to its default.** After `border-radius: 14px`, the line `corner: scoop` takes
  the `14px` away again. To change only the shape, write `corner-shape`.
- **There's one for each side and each corner,** which takes the same values and leaves the other corners alone:

| Property | The corners it sets |
|---|---|
| `corner-top` | top left and top right |
| `corner-right` | top right and bottom right |
| `corner-bottom` | bottom left and bottom right |
| `corner-left` | top left and bottom left |
| `corner-top-left` | top left |
| `corner-top-right` | top right |
| `corner-bottom-right` | bottom right |
| `corner-bottom-left` | bottom left |
| `corner-block-start` | the same as `corner-top` |
| `corner-block-end` | the same as `corner-bottom` |
| `corner-inline-start` | the same as `corner-left` |
| `corner-inline-end` | the same as `corner-right` |
| `corner-start-start` | the same as `corner-top-left` |
| `corner-start-end` | the same as `corner-top-right` |
| `corner-end-start` | the same as `corner-bottom-left` |
| `corner-end-end` | the same as `corner-bottom-right` |

**Default:** round corners with no size · **Inherited:** no · **Animates:** yes

**Used in:** no guides at the moment
