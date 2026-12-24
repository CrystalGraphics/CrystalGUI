---
title: SVG shapes
description: Every shape an SVG can draw, and the CSS that moves, sizes and reshapes each one.
sidebar_position: 2
kind: reference
---

# SVG shapes

<!-- remake: python tools/studio/studio.py take svg/reference/shapes -->

An SVG is a drawing written as text. Each line of the text describes one **shape**, such as a circle, and says where it
goes and how big it is. There are seven shapes, and everything you draw is made from them:

<p><img src="../../../images/svg/reference/shapes/kinds.webp" alt="Eight dark cards. A heart made of paths, a gem made of polygons, an eye made of ellipses, a radar made of circles, two bars made of rects, a rising graph made of a polyline, a crosshair made of lines, and a campfire below mountains made of all of them" width="880"></p>

| Shape | What it draws | What you write |
|---|---|---|
| `circle` | a circle | the middle, with [cx](#cx) and [cy](#cy), and how far the edge is from it, with [r](#r) |
| `ellipse` | an oval | the middle, with [cx](#cx) and [cy](#cy), then half its width and half its height, with [rx](#rx) and [ry](#ry) |
| `rect` | a rectangle | its top left corner, with [x](#x) and [y](#y), its [width and height](#width-and-height), and its round corners, with [rx](#rx) and [ry](#ry) |
| `path` | any outline, straight or curved | the outline, with [d](#d) |
| `line` | one straight line | its two ends: `x1="20" y1="20" x2="100" y2="60"` |
| `polyline` | several straight lines, joined end to end | its corners: `points="20,90 60,30 100,90"` |
| `polygon` | the same, but the last corner is joined back to the first | its corners, the same way |

**New to SVG?** [Introduction to SVG](../introduction/01-introduction-to-svg.md) explains how a drawing is written, and its
lessons draw a whole one in your game. This page is for looking up a shape once you know that.

**Many entries show the same thing in Java too.** There, `drawing` is your [SvgElement](java.md), and a shape you make is black until your
CSS gives it a colour, such as by its class.

---

## How the numbers work

Here's a circle, on a grid that shows where its numbers count from:

<p><img src="../../../images/svg/reference/shapes/grid.webp" alt="A grid numbered from 0 to 120 along the top and down the left. A purple circle has its middle where 70 across meets 50 down, and a line from its middle to its edge is marked r = 30" width="560"></p>

```xml
<svg viewBox="0 0 120 120">
  <circle cx="70" cy="50" r="30" fill="purple"/>
</svg>
```

`viewBox="0 0 120 120"` sets up the grid. Its four numbers are `x y width height`, so this one starts at `0` and is `120`
**units** wide and `120` tall. `x` counts to the right, and `y` counts **down**. The circle's middle is `70` units across
and `50` down, and its edge is `30` units from there.

**The grid stretches to fit the `svg`'s size on the page.** The same drawing in an `svg` that's `60px` wide has units of
half a pixel, because `60 ÷ 120` is `0.5`. At `120px` wide, a unit is one pixel. You never change the drawing's numbers
to make it bigger:

<p><img src="../../../images/svg/reference/shapes/viewbox.webp" alt="The same purple circle on a dark square, drawn at 60, 120 and 200 pixels. It fills the same part of the square each time, and its edge is just as smooth" width="880"></p>

### Write a number in the SVG or in CSS

A shape's numbers can go in the SVG, as **attributes**, such as `r="25"`. Most of them are also CSS properties, so a
rule can change them:

<p><img src="../../../images/svg/reference/shapes/attribute-or-css.webp" alt="A small tomato-red circle, the same circle nearly filling its card, and the small circle in gold" width="880"></p>

```xml
<svg viewBox="0 0 120 120">
  <circle class="dot" cx="60" cy="60" r="25" fill="tomato"/>
</svg>
```

```css
.dot {
    r: 45px;
}
```

**Your rules beat attributes**, whatever their selector is. So put the drawing's usual look in its attributes, and use
CSS for what changes, such as when a player points at it.

**Your stylesheet only reaches a drawing that's on your page as an [SvgElement](java.md#make-an-svgelement).** A background or an
icon is a picture, so your rules do nothing to the shapes in it. Put that drawing's CSS
[in the file itself](files.md#use-css-and-animations-in-a-file) instead.

- **In your stylesheet, a number needs its unit:** <!-- wrong --> `r: 45px`, not `r: 45`. In an SVG, that `px` is one unit
  of the grid, not one pixel on the screen. In an attribute, you can leave it out. In CSS, only [stroke-width](fill-and-stroke.md#how-thick-the-line-is),
  [stroke-dasharray](fill-and-stroke.md#stroke-dasharray) and [stroke-dashoffset](fill-and-stroke.md#stroke-dashoffset) let you.
- **These are only attributes, so CSS can't change them:** a `line`'s `x1`, `y1`, `x2` and `y2`, and the `points` of a
  `polyline` or `polygon`. If you want to change a line's shape in CSS, draw it as a [path](#d) instead.

[fill and stroke](fill-and-stroke.md) has every way to colour a shape and its outline.

---

<a id="cx"></a><a id="cy"></a>
## cx and cy

Set where the middle of a `circle` or an `ellipse` is. `cx` is how far across it is, and `cy` is how far down.

In these pictures, the grid lines are 30 units apart, and the circle's own numbers are `cx="60"` and `cy="60"`:

<p><img src="../../../images/svg/reference/shapes/cx-cy.webp" alt="Four grids 120 units wide with a small yellow circle. Its middle is on the first line, on the third line, on the card's right edge with half of it cut off, and where the third lines across and down meet" width="880"></p>

<details>
<summary>The SVG in these pictures</summary>

```xml
<svg class="card" viewBox="0 0 120 120">
  <path stroke="#3a404b" d="M30 0V120 M60 0V120 M90 0V120 M0 30H120 M0 60H120 M0 90H120"/>
  <circle class="dot" fill="#ffd257" cx="60" cy="60" r="16"/>
</svg>
```

```css
.card {
    width: 180px;
    height: 180px;
    background: #22262d;
}
```

Each label is the CSS on `.dot`. The other pictures on this page use the same `.card`, unless they say so.

</details>

Both of them can change smoothly, so a switch's knob can slide across when a player points at it:

<p><img src="../../../images/svg/reference/shapes/switch.webp" alt="The pointer moves onto a grey switch. Its knob slides from the left to the right, and the switch turns green. When the pointer leaves, it slides back" width="480"></p>

```xml
<svg class="card" viewBox="0 0 120 70">
  <rect class="groove" x="24" y="15" width="72" height="40" rx="20"/>
  <circle class="knob" cy="35" r="16"/>
</svg>
```

```css
.card {
    width: 240px;
    height: 140px;
}

.groove {
    fill: #3a404b;
    transition: fill 0.35s;
}

.knob {
    cx: 44px;
    fill: #f4e9d8;
    transition: cx 0.35s;
}

.card:hover .groove {
    fill: #4f9d5d;
}

.card:hover .knob {
    cx: 76px;
}
```

The knob moves from `44` to `76`, which is `32` units. This `svg` is `240px` wide and its `viewBox` is `120`, so a unit is
`2px`, and the knob moves `64px` on the screen.

**Values**

| Value | What it does | Try |
|---|---|---|
| A length | counts in the grid's units, from the `viewBox`'s `0`. A negative one goes left or up from there | `cx: 90px` |
| An `em` length | `1em` is the shape's own [font-size](../../css/reference/text/fonts.md#font-size), so with `font-size: 20px`, this is `40` units | `cx: 2em` |
| A percentage | is part of the `viewBox`: its width for `cx`, and its height for `cy`. In a `viewBox` 120 wide, this is `30` units | `cx: 25%` |
| `calc()` | works out a length, and can mix the kinds above. In a `viewBox` 120 wide, this is `50` units | `cx: calc(50% - 10px)` |

**How it combines:**

- **With [transform](../../css/reference/motion/transforms.md#transform):** the shape is drawn at `cx` and `cy` first, then the transform moves it from there.
- **Past the edge:** the `svg` cuts off anything outside it, as the third picture shows. Write
  [overflow: visible](../../css/reference/layout/scrolling/scrolling.md#overflow) on the `svg` to keep it.
- **On other shapes:** nothing happens. A `rect` uses [x and y](#x), and a `path` only has [d](#d).
- **In Java:** `dot.cx(90).cy(30)`, on a [shape](java.md#change-a-shape-that-is-on-the-page). It sets the attribute, so a rule in your
  stylesheet wins over it.

**Default:** `0`, the left or top edge of the grid · **Inherited:** no · **Animates:** yes

---

## r

Sets how big a `circle` is: the distance from its middle to its edge, called its **radius**. The circle is twice as wide
as that, so `r: 30px` makes one `60` units across.

<p><img src="../../../images/svg/reference/shapes/r.webp" alt="Four yellow circles in the middle of their cards: a dot, one half as wide as its card, one that touches all four edges, and one a bit more than half as wide as its card" width="880"></p>

<details>
<summary>The SVG in these pictures</summary>

```xml
<svg class="card" viewBox="0 0 120 120">
  <circle class="dot" fill="#ffd257" cx="60" cy="60" r="16"/>
</svg>
```

</details>

A circle that grows and fades makes a ripple, for something like a marker on a map:

<p><img src="../../../images/svg/reference/shapes/pulse.webp" alt="A red dot. Thin red rings keep growing out from it, fading as they get bigger" width="480"></p>

```xml
<svg class="card" viewBox="0 0 120 120">
  <circle class="wave" cx="60" cy="60"/>
  <circle class="wave late" cx="60" cy="60"/>
  <circle fill="#ff6b5e" cx="60" cy="60" r="10"/>
</svg>
```

```css
.wave {
    fill: none;
    stroke: #ff6b5e;
    stroke-width: 4px;
    animation: spread 2s linear infinite;
}

.late {
    animation-delay: -1s;
}

@keyframes spread {
    from { r: 10px; opacity: 1; }
    to { r: 54px; opacity: 0; }
}
```

Each ring starts the same size as the dot, and disappears at `54` units. The second one starts a second into its
animation, so there's always a ring on its way out.

**Values**

| Value | What it does | Try |
|---|---|---|
| A length | is that many units. It can't be negative | `r: 30px` |
| `0` | draws nothing | `r: 0` |
| A percentage | is part of the `viewBox`. If the `viewBox` is square, it's part of its width, so in one that's 120 by 120, this is `60` units | `r: 50%` |
| `calc()` | works out a length. In a `viewBox` 120 by 120, this is `32` units | `r: calc(20px + 10%)` |

**If the `viewBox` isn't square,** a percentage is part of a size between its width and its height. CSS works it out from
the diagonal, the distance from one corner to the opposite one, divided by `1.414`. A `viewBox` that's 200 by 100 has a
diagonal of about `223.6`, and `223.6 ÷ 1.414` is about `158`. So `r: 50%` is `79` units there.

**How it combines:**

- **With a [stroke](fill-and-stroke.md):** half of the stroke's width goes outside the radius. With `r: 30px` and
  `stroke-width: 10px`, the circle reaches `35` units from its middle.
- **On an `ellipse` or a `rect`:** nothing happens. They use [rx and ry](#rx).
- **At the moment, two kinds of value don't work:** an `em` length, and a `calc()` that takes a length away from a
  percentage, such as `calc(50% - 20px)`. CrystalGUI skips the line, and says so in the log.
- **In Java:** `dot.r(24)`.

**Default:** `0`, so nothing is drawn · **Inherited:** no · **Animates:** yes

---

<a id="x"></a><a id="y"></a>
## x and y

Set where the top left corner of a `rect` is. `x` is how far across it is, and `y` is how far down.

This `rect` is `50` units wide and `30` tall, on a grid with lines 30 units apart. Its own numbers are `x="30"` and
`y="30"`:

<p><img src="../../../images/svg/reference/shapes/x-y.webp" alt="Four grids with a blue rectangle. Its left edge is on the card's left edge, then on the second line, then its corner is in the middle of the card, then it's near the bottom with its left side cut off" width="880"></p>

<details>
<summary>The SVG in these pictures</summary>

```xml
<svg class="card" viewBox="0 0 120 120">
  <path stroke="#3a404b" d="M30 0V120 M60 0V120 M90 0V120 M0 30H120 M0 60H120 M0 90H120"/>
  <rect class="tile" fill="#6ec6ff" x="30" y="30" width="50" height="30"/>
</svg>
```

</details>

```css
.tile {
    x: 50%;
    y: 50%;
}
```

The corner goes to the middle of the grid, so the rectangle itself isn't centred. To centre it, take away half of its
size too: `x: calc(50% - 25px)` for one that's `50` units wide.

**Values**

| Value | What it does | Try |
|---|---|---|
| A length | counts in the grid's units. A negative one starts left of the grid, or above it | `x: 60px` |
| An `em` length | `1em` is the shape's own [font-size](../../css/reference/text/fonts.md#font-size), so with `font-size: 20px`, this is `40` units | `x: 2em` |
| A percentage | is part of the `viewBox`: its width for `x`, and its height for `y`. In a `viewBox` 120 wide, this is `60` units | `x: 50%` |
| `calc()` | works out a length, and can mix the kinds above. In a `viewBox` 120 wide, this is `35` units | `x: calc(50% - 25px)` |

**How it combines:**

- **On a [use](elements.md#use) or an [svg inside another one](elements.md#svg-inside-svg):** `x` and `y` place those too. An
  [image](elements.md#image) only has them as attributes.
- **On `text`:** use the `x` and `y` attributes instead. [SVG text](text.md) explains why they can hold several numbers.
- **On elements outside an SVG:** nothing happens. Use [left and top](../../css/reference/layout/positioning/position.md#left) there.
- **In Java:** `tile.x(60).y(20)`. A `use` and a `text` have `at(60, 20)` instead.

**Default:** `0`, the left or top edge of the grid · **Inherited:** no · **Animates:** yes

---

## width and height

Set how big a `rect` is, in the grid's units. They're the same [width](../../css/reference/layout/basics/size.md#width) and
[height](../../css/reference/layout/basics/size.md#height) as every other element's, but a shape uses fewer of their
values.

This `rect` starts as `50` units wide and `30` tall:

<p><img src="../../../images/svg/reference/shapes/width-height.webp" alt="Four grids with a blue rectangle that starts at the same corner. It's three lines wide, then tall, then half the card each way, and in the last one there's no rectangle" width="880"></p>

<details>
<summary>The SVG in these pictures</summary>

```xml
<svg class="card" viewBox="0 0 120 120">
  <path stroke="#3a404b" d="M30 0V120 M60 0V120 M90 0V120 M0 30H120 M0 60H120 M0 90H120"/>
  <rect class="tile" fill="#6ec6ff" x="15" y="15" width="50" height="30"/>
</svg>
```

</details>

| Value | What it does | Try |
|---|---|---|
| A length | is that many units | `width: 90px` |
| A percentage | is part of the `viewBox`: its width for `width`, and its height for `height`. In a `viewBox` 120 wide, this is `60` units | `width: 50%` |
| `0` or `auto` | draws nothing | `width: 0` |

- **At the moment, `calc()`, `min()` and `max()` draw nothing when they mix a percentage with a length**, such as
  `width: calc(50% - 10px)`. If they only use lengths, such as `calc(20px + 10px)`, they work.
- **[min-width](../../css/reference/layout/basics/size.md#min-width) and the other limits do nothing** to a shape.
- **In Java:** `bar.width(80).height(12)`.

---

<a id="rx"></a><a id="ry"></a>
## rx and ry

Round the corners of a `rect`, or set the size of an `ellipse`. `rx` counts across, and `ry` counts up and down.

On a `rect`, they're how far the curve goes along each side of a corner:

<p><img src="../../../images/svg/reference/shapes/rx-ry.webp" alt="Six blue rectangles: with square corners, with round corners, with round ends like a pill, with corners that are long and flat, with corners that are tall and narrow, and one that's a full oval" width="880"></p>

<details>
<summary>The SVG in these pictures</summary>

```xml
<svg class="card" viewBox="0 0 120 120">
  <rect class="tile" fill="#6ec6ff" x="10" y="30" width="100" height="60"/>
</svg>
```

</details>

```css
.tile {
    rx: 12px;
}
```

You only need one of them for ordinary round corners, because **the other one copies it.** They never go past the middle
of a side: this `rect` is `100` by `60`, so `rx: 60px` becomes `50` across and `30` down, and its ends are half circles.

On an `ellipse`, they're the distance from the middle to the edge, like a circle's [r](#r) with a separate number for each
direction. So the oval is twice `rx` wide and twice `ry` tall:

<p><img src="../../../images/svg/reference/shapes/ellipse.webp" alt="Four green ovals: a wide one, a tall narrow one, a perfect circle, and a wide flat one" width="880"></p>

<details>
<summary>The SVG in these pictures</summary>

```xml
<svg class="card" viewBox="0 0 120 120">
  <ellipse class="oval" fill="#7ee08a" cx="60" cy="60"/>
</svg>
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | copies the other one. If both are `auto`, a `rect` has square corners and an `ellipse` draws nothing | `rx: 40px; ry: auto` |
| A length | is that many units. It can't be negative | `rx: 12px` |
| `0` | makes a `rect`'s corners square. An `ellipse` draws nothing | `rx: 0` |
| A percentage | is part of the `viewBox`, not of the shape: its width for `rx`, and its height for `ry`. In a `viewBox` 120 wide, this is `60` units | `rx: 50%` |

**How it combines:**

- **With [border-radius](../../css/reference/borders/borders-and-corners.md#border-radius):** a shape doesn't have a border, so it only uses `rx` and `ry`.
- **An `ellipse` with only an `rx` attribute** draws nothing, because a missing `ry` attribute counts as `0`. Write both, or set `ry: auto` in
  CSS.
- **At the moment, two kinds of value don't work:** an `em` length, and a `calc()` that takes a length away from a
  percentage. CrystalGUI skips the line, and says so in the log.
- **In Java:** `tile.corners(12, 12)` for a `rect`, and `oval.rx(40).ry(20)` for an `ellipse`.

**Default:** `auto` · **Inherited:** no · **Animates:** yes

---

## d

Sets the outline of a `path`. A path can be any shape at all, so most icons are made of paths:

<p><img src="../../../images/svg/reference/shapes/d-make.webp" alt="Nine drawings: a yellow lightning bolt, a blue shield in two shades, a red map pin with a round hole, a cream speech bubble, a pale crescent moon, a purple potion in a bottle, a green tick, three blue waves and a purple spiral" width="880"></p>

<details>
<summary>The paths in these pictures</summary>

Each one is in an `svg` with the `.card` CSS above, and `viewBox="0 0 120 120"`.

```xml
<!-- a lightning bolt -->
<path fill="#ffd257" d="M70 8 L28 68 H56 L48 112 L92 50 H62 Z"/>

<!-- a shield: the whole of it, then its darker half on top -->
<path fill="#6ec6ff" d="M60 10 L102 24 V58 C102 86 84 102 60 112 C36 102 18 86 18 58 V24 Z"/>
<path fill="#3f94d1" d="M60 10 L102 24 V58 C102 86 84 102 60 112 Z"/>

<!-- a map pin: its second outline is the hole -->
<path fill="#ff6b5e" fill-rule="evenodd"
    d="M60 112 C38 84 26 66 26 46 A34 34 0 0 1 94 46 C94 66 82 84 60 112 Z M60 32 A14 14 0 0 0 60 60 A14 14 0 0 0 60 32 Z"/>

<!-- a speech bubble -->
<path fill="#f4e9d8" d="M26 20 H94 Q108 20 108 34 V66 Q108 80 94 80 H60 L38 102 V80 H26 Q12 80 12 66 V34 Q12 20 26 20 Z"/>

<!-- a moon -->
<path fill="#f6e7b4" d="M74 14 A46 46 0 1 0 106 76 A38 38 0 0 1 74 14 Z"/>

<!-- a potion: the liquid, then the bottle's outline -->
<path fill="#b04fd6" d="M37 66 H83 L94 90 Q100 106 84 106 H36 Q20 106 26 90 Z"/>
<path fill="none" stroke="#f4e9d8" stroke-width="6" stroke-linecap="round" stroke-linejoin="round"
    d="M46 14 H74 M50 14 V40 L26 90 Q20 106 36 106 H84 Q100 106 94 90 L70 40 V14"/>

<!-- a tick -->
<path fill="none" stroke="#7ee08a" stroke-width="16" stroke-linecap="round" stroke-linejoin="round" d="M22 64 L48 90 L98 32"/>

<!-- waves -->
<path fill="none" stroke="#6ec6ff" stroke-width="8" stroke-linecap="round"
    d="M12 40 Q24 24 36 40 T60 40 T84 40 T108 40 M12 64 Q24 48 36 64 T60 64 T84 64 T108 64 M12 88 Q24 72 36 88 T60 88 T84 88 T108 88"/>

<!-- a spiral -->
<path fill="none" stroke="#d79bf0" stroke-width="7" stroke-linecap="round"
    d="M60 60 A8 8 0 0 1 76 60 A16 16 0 0 1 44 60 A24 24 0 0 1 92 60 A32 32 0 0 1 28 60 A40 40 0 0 1 108 60"/>
```

</details>

**Think of a pen on paper.** The text in `d` tells the pen where to go, one **command** at a time. Each command is a
letter, then the numbers it needs:

```xml
<path d="M70 8 L28 68 H56 L48 112 L92 50 H62 Z"/>
```

That's the lightning bolt: put the pen down at `70 8`, draw a line to `28 68`, go across to `56`, and so on. `Z` goes back
to the start.

**In CSS, the same text goes in quotes, inside `path()`:**

```css
.bolt {
    d: path("M70 8 L28 68 H56 L48 112 L92 50 H62 Z");
}
```

**In Java,** `d` takes the same text, or a method for each letter, which is clearer when your code works out the numbers:

```java
bolt.d("M70 8 L28 68 H56 L48 112 L92 50 H62 Z");

SvgShape hills = SvgShape.path(p -> p.move(0, 80).line(40, 30).curve(60, 30, 80, 70, 120, 60));
```

The methods are `move` for `M`, `line` for `L`, `curve` for `C`, `quad` for `Q`, `arc` for `A` and `close` for `Z`.

---

### The commands

In these pictures, the path is yellow. The cream dots are the points the pen goes to, and the red dots only bend the
curve:

<p><img src="../../../images/svg/reference/shapes/commands.webp" alt="Nine paths: a sloping line, a line across, a line up, a curve pulled towards one red dot, a curve pulled towards two red dots, half a circle, three waves from one red dot, an S-shaped curve and a closed triangle" width="880"></p>

| Command | What the pen does | What the numbers are |
|---|---|---|
| `M` | moves to a point without drawing. **Every path starts with one**, and another one later starts a new outline | `M x y` |
| `L` | draws a straight line to a point | `L x y` |
| `H` | draws straight across | `H x` |
| `V` | draws straight up or down | `V y` |
| `Q` | draws a curve that bends towards one point, called a **control point** | `Q bendX bendY x y` |
| `C` | draws a curve that leaves towards one control point, and arrives from another | `C bend1X bend1Y bend2X bend2Y x y` |
| `T` | carries on smoothly from a `Q`, with the bend worked out for you | `T x y` |
| `S` | carries on smoothly from a `C`. You only write the second control point | `S bend2X bend2Y x y` |
| `A` | draws part of an oval's edge. The next section explains its numbers | `A rx ry turn large clockwise x y` |
| `Z` | draws a straight line back to where this outline started | nothing |

- **A small letter counts from where the pen is, not from the grid's `0`.** After `M20 90`, `l10 0` draws to `30 90`,
  but `L10 0` draws to `10 0`.
- **Spaces and commas mean the same.** `M20 90`, `M 20 90` and `M20,90` are one command.
- **If a command goes wrong,** such as one with a number missing, the path stops there. Everything before it is still
  drawn.

---

### Choose which way an arc goes

Two points can be joined by four different arcs of the same size. `A`'s fourth and fifth numbers choose one, and each is
`0` or `1`. Here the pen starts at the left dot, at `34 60`, and goes to the right one, at `86 60`:

<p><img src="../../../images/svg/reference/shapes/arc-flags.webp" alt="Two overlapping dashed circles through the same two dots. In each card a different part is yellow: the short way below, the short way above, the long way round one circle, and the long way round the other" width="880"></p>

| Number | What it is |
|---|---|
| `rx` and `ry` | half the oval's width and half its height. For part of a circle, make them the same |
| `turn` | how far the oval is tilted, in degrees. For a circle, it's always `0` |
| `large` | `0` takes the short way, and `1` takes the long way round |
| `clockwise` | `1` goes clockwise, and `0` goes the other way |
| `x` and `y` | where the arc ends |

If the oval is too small to reach both points, CrystalGUI makes it big enough.

---

### Change one shape into another

`d` can animate, so one shape can turn into another. Here, a play button becomes a pause button:

<p><img src="../../../images/svg/reference/shapes/d-morph.webp" alt="The pointer moves onto a green play triangle, and it splits into two pause bars. When the pointer leaves, they join into the triangle again" width="440"></p>

```xml
<svg class="card" viewBox="0 0 120 120">
  <path class="sign"/>
</svg>
```

```css
.card {
    width: 200px;
    height: 200px;
}

.sign {
    fill: #7ee08a;
    d: path("M34 22 L64 41 L64 79 L34 98 Z M64 41 L94 60 L94 60 L64 79 Z");
    transition: d 0.35s;
}

.card:hover .sign {
    d: path("M32 22 L52 22 L52 98 L32 98 Z M68 22 L88 22 L88 98 L68 98 Z");
}
```

**Both paths need the same letters in the same order**, because each number slides to the one in the same place. Here,
both are `M L L L Z M L L L Z`. The triangle is drawn in two halves so it matches the two bars, and its right half has the
point `94 60` twice, because the bar has four corners. If the letters differ, the shape switches halfway through instead.

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | draws nothing | `d: none` |
| `path()` | takes a path's commands, in quotes | `d: path("M20 90 L60 25 L100 90 Z")` |
| `path()` with `evenodd` | leaves holes where outlines overlap. [fill-rule](fill-and-stroke.md#fill-rule) explains it | `d: path(evenodd, "M0 0 H100 V100 H0 Z M25 25 H75 V75 H25 Z")` |

**How it combines:**

- **With a `d` attribute:** the attribute holds only the commands, `d="M20 90 L60 25"`, and CSS needs `path("...")`
  round them.
- **With [fill](fill-and-stroke.md):** a path is filled even if you never close it, as if a straight line joined its two
  ends. For a line, write `fill: none` and give it a `stroke`.
- **On other shapes:** nothing happens.

**Default:** `none` · **Inherited:** no · **Animates:** yes, between paths with the same letters in the same order

---

## path-length

Says how long a shape's outline counts as, for its dashes. A **dash** is one piece of a broken line, and
[stroke-dasharray](fill-and-stroke.md#stroke-dasharray) sets how long each dash and gap is.

Normally you'd have to know the outline's real length to fit a certain number of dashes. This says *"call it 5"*, so a
dash and a gap that add up to `1` fit exactly five times, on any shape:

<p><img src="../../../images/svg/reference/shapes/path-length.webp" alt="A circle, an arch and a straight line, each drawn as exactly five yellow dashes. The dashes are longest on the longest shape" width="880"></p>

```css
.line {
    fill: none;
    stroke: #ffd257;
    stroke-width: 10px;
    stroke-dasharray: 0.8px 0.2px;
    path-length: 5;
}
```

<details>
<summary>The SVG in these pictures</summary>

Each one is in an `svg` with `viewBox="0 0 120 120"`.

```xml
<circle class="line" cx="60" cy="60" r="44"/>
<path class="line" d="M14 92 C14 6 106 6 106 92"/>
<line class="line" x1="14" y1="60" x2="106" y2="60"/>
```

</details>

The circle's outline is really about `276` units long. It counts as `5` here, so `1` is a fifth of it, about `55` units.
Each dash is `0.8` of that, about `44` units, and each gap is about `11`.

With the same dashes, a bigger number fits more of them:

<p><img src="../../../images/svg/reference/shapes/path-length-values.webp" alt="Four yellow rings, made of 3 long dashes, 8 dashes, 12 dashes and 30 short dashes" width="880"></p>

**A useful one is `path-length: 100`.** Dash lengths are then percentages of the outline, whatever its size, so
`stroke-dasharray: 25px 75px` always draws a quarter of it. [Dashes: show how much of a line is done](../core/10-dashes.md) uses
this for a potion that brews.

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | uses the outline's real length | `path-length: none` |
| A number | is what the whole outline counts as. It has no unit, and can't be negative | `path-length: 100` |
| `0` | does the same as `none` | `path-length: 0` |

**How it combines:**

- **With [stroke-dasharray](fill-and-stroke.md#stroke-dasharray) and [stroke-dashoffset](fill-and-stroke.md#stroke-dashoffset):** it changes how
  long both of them are. Without dashes, you won't see any difference.
- **As an attribute,** it's written `pathLength`, with a capital *L*.
- **The shape's size doesn't change.**

**Default:** `none` · **Inherited:** no · **Animates:** no
