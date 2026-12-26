---
title: SVG fill and stroke
description: How to colour a shape in an SVG, and every value for its line, dashes, holes, arrowheads and sharp edges.
sidebar_position: 3
kind: reference
---

# SVG fill and stroke

<!-- remake: python tools/studio/studio.py take svg/reference/fill-and-stroke -->

A shape in an SVG has two parts you can colour. Its **fill** is everything inside its outline, and its **stroke** is a
line drawn along that outline. The same potion looks very different with other fills and strokes:

<p><img src="../../../images/svg/reference/fill-and-stroke/looks.webp" alt="Six cards with the same potion bottle: purple with a cream outline, only a thin blue outline, a pink to gold gradient, drawn with yellow dots, see-through green, and red with a cream outline inside a thick dark one" width="880"></p>

<details>
<summary>The SVG in these pictures</summary>

Every card has the same two paths: the liquid first, then the bottle's outline on top. This is the first one:

```xml
<svg class="card" viewBox="0 0 240 120">
  <path fill="#b04fd6" d="M97 66 H143 L154 90 Q160 106 144 106 H96 Q80 106 86 90 Z"/>
  <path fill="none" stroke-linecap="round" stroke-linejoin="round" stroke="#f4e9d8" stroke-width="6"
      d="M106 14 H134 M110 14 V40 L86 90 Q80 106 96 106 H144 Q160 106 154 90 L130 40 V14"/>
</svg>
```

```css
.card {
    width: 280px;
    height: 140px;
    background: #22262d;
}
```

These are the attributes that change in the others:

| Card | The liquid | The bottle |
|---|---|---|
| only a stroke | `fill="none" stroke="#6ec6ff" stroke-width="3"` | `stroke="#6ec6ff" stroke-width="3"` |
| a gradient | `fill="url(#brew)"`, with the gradient that [Colour a shape](#colour-a-shape) shows | the same as the first |
| dashes | `fill="none"` | `stroke="#ffd257" stroke-width="5" stroke-dasharray="1 10"` |
| see-through | `fill="#4fd6a8" fill-opacity="0.35" stroke="#4fd6a8" stroke-width="3"` | `stroke="#c9fff0" stroke-width="4" stroke-opacity="0.6"` |
| a second, thicker stroke behind | `fill="#ff6b5e"` | the same as the first. A copy of it, with `stroke="#14161a" stroke-width="16"`, comes before the liquid. The card is `#4f9d5d` |

</details>

| Property | What it does |
|---|---|
| [fill](#colour-a-shape) and [stroke](#colour-a-shape) | colour the inside and the line |
| [stroke-width](#how-thick-the-line-is) | sets how thick the line is |
| [stroke-linecap](#stroke-linecap) | shapes the line's ends |
| [stroke-linejoin](#shape-the-corners) and [stroke-miterlimit](#stroke-miterlimit) | shape its corners |
| [stroke-dasharray](#stroke-dasharray) and [stroke-dashoffset](#stroke-dashoffset) | break it into dashes, and slide them along |
| [fill-rule](#fill-rule) and [clip-rule](#clip-rule) | decide where a shape has holes |
| [marker](#marker) | puts arrowheads, dots or any other drawing along a line |
| [vector-effect](#vector-effect) | keeps the line the same thickness at any size |
| [shape-rendering](#shape-rendering) | makes edges smooth or sharp |

In an SVG, `px` means one **unit** of the drawing's own grid, not a pixel on the screen.
[How the numbers work](shapes.md#how-the-numbers-work) explains that.

**Your stylesheet only reaches a drawing that's on your page as an [SvgElement](java.md#make-an-svgelement).** A background or an
icon is a picture, so your rules do nothing to the shapes in it. Put that drawing's CSS
[in the file itself](files.md#use-css-and-animations-in-a-file) instead.

---

## Colour a shape

`fill` colours the inside, and `stroke` colours the line. A new shape is filled with black and has no line.

<p><img src="../../../images/svg/reference/fill-and-stroke/fill.webp" alt="Four potions: with purple liquid, with only a thin purple line round the empty liquid, with see-through purple liquid, and with liquid that goes from gold at the top to pink" width="880"></p>

<details>
<summary>The SVG in these pictures</summary>

```xml
<svg class="card" viewBox="0 0 120 120">
  <defs>
    <linearGradient id="brew" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#ffd257"/>
      <stop offset="1" stop-color="#ff5e8a"/>
    </linearGradient>
  </defs>
  <path class="liquid" d="M37 66 H83 L94 90 Q100 106 84 106 H36 Q20 106 26 90 Z"/>
  <path fill="none" stroke="#f4e9d8" stroke-width="6" stroke-linecap="round" stroke-linejoin="round"
      d="M46 14 H74 M50 14 V40 L26 90 Q20 106 36 106 H84 Q100 106 94 90 L70 40 V14"/>
</svg>
```

```css
.card {
    width: 180px;
    height: 180px;
    background: #22262d;
}
```

The other pictures on this page use the same `.card`, unless they say so.

</details>

```css
.liquid {
    fill: #b04fd6;
}
```

**What they take**

| Value | What it does | Try |
|---|---|---|
| A colour | colours the inside, or the line | `fill: #b04fd6` |
| `none` | draws nothing there | `fill: none` |
| `url(#id)` | uses a gradient or a pattern in the same SVG. [SVG gradients and patterns](gradients-and-patterns.md) shows how to make one | `fill: url(#brew)` |
| One of those, a comma, then a colour | uses the colour if nothing has that id. In an attribute, there's a space instead: `fill="url(#brew) gold"` | `fill: url(#brew), gold` |
| `currentcolor` | uses the shape's own [color](../../css/reference/text/effects.md#color), which it gets from the elements it's in | `fill: currentcolor` |
| `context-fill` or `context-stroke` | copies the colour of the shape an arrowhead is on. [Give arrowheads the line's colour](#give-arrowheads-the-lines-colour) shows it | `fill: context-stroke` |

**They're the same properties that colour text,** so [text effects](../../css/reference/text/effects.md#fill) has their full
entries. On a shape, some of them work differently:

- **[fill-opacity](../../css/reference/text/effects.md#fill-opacity) and
  [stroke-opacity](../../css/reference/text/effects.md#stroke-opacity) work the same.**
- **A CSS gradient or a picture doesn't work.** With `fill: linear-gradient(gold, tomato)`, the shape is filled with its
  `color` instead, and a `stroke` like that isn't drawn. Use a `url(#id)`.
- **Only the first line of a list is drawn.** Text can have several outlines, but a shape has one. For more, draw the shape
  again with a thicker stroke behind it, as the last potion at the top does.
- **[stroke-align](../../css/reference/text/effects.md#stroke-align) does nothing.** The line is always centred on the outline.
- **Text in an SVG** can use everything that other text can, except `url(#id)`. [SVG text](text.md) explains it.

They're all inherited, so a colour on a [group](elements.md#g) reaches every shape inside it that doesn't have its own.

---

## How thick the line is

[stroke-width](../../css/reference/text/effects.md#stroke-width) counts across the line, and half of it goes on each side of the
outline. The dashed circle here is the outline itself:

<p><img src="../../../images/svg/reference/fill-and-stroke/stroke-width.webp" alt="Four purple circles with a yellow line along a dashed circle. The line gets thicker, reaching as far inwards as outwards. In the last card, the purple covers its inner half" width="880"></p>

<details>
<summary>The SVG in these pictures</summary>

```xml
<svg class="card" viewBox="0 0 120 120">
  <circle class="edge" fill="#b04fd6" stroke="#ffd257" cx="60" cy="60" r="36"/>
  <circle fill="none" stroke="#14161a" stroke-dasharray="3 3" cx="60" cy="60" r="36"/>
</svg>
```

</details>

A `24px` line covers the circle's outer `12` units, and goes `12` units past them. **To keep the shape's own colour whole,**
write [paint-order: stroke](../../css/reference/text/effects.md#paint-order), as the last card does. It draws the line first and
the fill on top, so only the outer half shows.

- **Without a `stroke-width`, a line is `1px` thick.** `0` draws no line.
- **You can leave out `px` here:** `stroke-width: 8` means the same as `8px`.
- **A percentage** is part of the `viewBox`, worked out the same way as [r](shapes.md#r).

---

## stroke-linecap

Chooses the shape of a line's two ends, called its **caps**.

The dark line shows where the shape really ends, with a dot at each end. `round` and `square` go past it by half of the
line's thickness:

<p><img src="../../../images/svg/reference/fill-and-stroke/linecap.webp" alt="Three thick yellow lines over a thin dark one with a dot at each end. The first stops exactly at the dots, the second ends in half circles past them, and the third ends square, past them" width="880"></p>

<details>
<summary>The SVG in these pictures</summary>

```xml
<svg class="card" viewBox="0 0 120 120">
  <line class="line" stroke="#ffd257" stroke-width="28" x1="30" y1="60" x2="90" y2="60"/>
  <line stroke="#14161a" stroke-width="1.5" x1="30" y1="60" x2="90" y2="60"/>
  <g fill="#14161a"><circle cx="30" cy="60" r="4"/><circle cx="90" cy="60" r="4"/></g>
</svg>
```

</details>

```css
.line {
    stroke-linecap: round;
}
```

**Every dash has caps too,** so they change dashed lines the most. These three rings have the same dashes:

<p><img src="../../../images/svg/reference/fill-and-stroke/linecap-dashes.webp" alt="Three dashed blue rings. The dashes have flat ends, then round ends that nearly touch, then square ends that nearly touch" width="880"></p>

<details>
<summary>The SVG in these pictures</summary>

```xml
<svg class="card" viewBox="0 0 120 120">
  <circle class="line" fill="none" stroke="#6ec6ff" stroke-width="10" stroke-dasharray="15 15" cx="60" cy="60" r="43"/>
</svg>
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `butt` | cuts the line off flat, exactly where it ends | `stroke-linecap: butt` |
| `round` | adds half a circle to each end | `stroke-linecap: round` |
| `square` | adds half a square to each end | `stroke-linecap: square` |

**How it combines:**

- **With [stroke-dasharray](#stroke-dasharray):** `round` and `square` make each dash longer by the line's thickness, so
  the gaps look shorter. A `15px` gap with a `10px` line looks `5px` wide.
- **On a closed shape,** such as a `circle` or a `rect`, there are no ends, so without dashes nothing changes.

**Default:** `butt` · **Inherited:** yes · **Animates:** no

---

## Shape the corners

[stroke-linejoin](../../css/reference/text/effects.md#stroke-linejoin) chooses the shape of the corners where two parts of a
line meet. On a shape in an SVG, it has three values:

<p><img src="../../../images/svg/reference/fill-and-stroke/linejoin.webp" alt="Three thick yellow lines that go up and down again. The corner at the top is a sharp point, then a curve, then cut off flat" width="880"></p>

<details>
<summary>The SVG in these pictures</summary>

```xml
<svg class="card" viewBox="0 0 120 120">
  <polyline class="line" fill="none" stroke="#ffd257" stroke-width="20" points="24,92 60,32 96,92"/>
  <polyline fill="none" stroke="#14161a" stroke-width="1.5" points="24,92 60,32 96,92"/>
</svg>
```

</details>

| Value | What it does | Try |
|---|---|---|
| `miter` | makes a sharp point. It's the default | `stroke-linejoin: miter` |
| `round` | makes a curve | `stroke-linejoin: round` |
| `bevel` | cuts the point off flat | `stroke-linejoin: bevel` |

---

## stroke-miterlimit

Says how long a sharp corner's point can get before it's cut off flat.

The narrower a corner is, the further its point sticks out. Here, the first two corners are narrow and the last one is
wider:

<p><img src="../../../images/svg/reference/fill-and-stroke/miterlimit.webp" alt="Three yellow zigzags. In the first, every corner is cut off flat. In the second, only the narrow ones are. In the third, they all end in long sharp points" width="880"></p>

<details>
<summary>The SVG in these pictures</summary>

```xml
<svg class="card" viewBox="0 0 120 120">
  <polyline class="line" fill="none" stroke="#ffd257" stroke-width="12" points="10,100 22,40 34,100 60,40 86,100"/>
</svg>
```

</details>

```css
.line {
    stroke-linejoin: miter;
    stroke-miterlimit: 10;
}
```

**The number is a length, counted in line thicknesses.** It's measured from the corner's inside to the tip of its point.
With a `12px` line, `stroke-miterlimit: 4` allows `48` units. A longer point is cut off, as `bevel` would cut it.

**Values**

| Value | What it does | Try |
|---|---|---|
| A number | allows points up to that many thicknesses long. Anything below `1` counts as `1` | `stroke-miterlimit: 10` |
| `1` | cuts off every corner | `stroke-miterlimit: 1` |

As a guide, the default of `4` keeps the point of any corner wider than about `29` degrees. A square corner is `90`.

**How it combines:** it only changes corners with [stroke-linejoin: miter](#shape-the-corners).

**Default:** `4` · **Inherited:** yes · **Animates:** yes

---

## stroke-dasharray

Breaks a line into dashes. The numbers are how long each dash and each gap is, in turn.

<p><img src="../../../images/svg/reference/fill-and-stroke/dasharray.webp" alt="Six yellow rounded squares: with even dashes, with long dashes and short gaps, with short dashes and long gaps, with a long dash and a short one in turn, made of round dots, and with an unbroken line" width="880"></p>

<details>
<summary>The SVG in these pictures</summary>

```xml
<svg class="card" viewBox="0 0 120 120">
  <rect class="line" fill="none" stroke="#ffd257" stroke-width="8" x="16" y="16" width="88" height="88" rx="10"/>
</svg>
```

</details>

```css
.line {
    stroke-dasharray: 20px 8px 4px 8px;
}
```

Read that as *"draw 20, skip 8, draw 4, skip 8, then start again"*:

<p><img src="../../../images/svg/reference/fill-and-stroke/dash-ruler.webp" alt="A yellow line made of long and short dashes. Below its start, a ruler marks the first four lengths: 20, 8, 4 and 8, then the words: then it starts again" width="880"></p>

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | draws an unbroken line | `stroke-dasharray: none` |
| One length | is the length of every dash, and of every gap | `stroke-dasharray: 20px` |
| Two lengths | the dash, then the gap | `stroke-dasharray: 20px 6px` |
| More lengths | dashes and gaps in turn, then the list starts again. If you write an odd number of them, the list is used twice, so `4 2 1` means `4 2 1 4 2 1` | `stroke-dasharray: 20px 8px 4px 8px` |
| A percentage | is part of the `viewBox`, worked out the same way as [r](shapes.md#r) | `stroke-dasharray: 10% 5%` |

- **You can leave out `px` here, and use commas:** `20, 6` means the same as `20px 6px`.
- **Round dots:** a dash of `0px` with [stroke-linecap: round](#stroke-linecap) draws only its caps, which make a circle.
- **If every length is `0`,** the line is unbroken.
- **At the moment, an `em` length doesn't work.** CrystalGUI skips the line, and says so in the log.

**How it combines:**

- **With [path-length](shapes.md#path-length):** the numbers count against that length instead of the real one, so you can
  ask for exactly 12 dashes.
- **Where the first dash starts:** a `path` or a `line` starts where you started drawing it. A `rect` starts at its top
  left, and a `circle` or an `ellipse` at its right, and they go clockwise. **To start a ring at its top,** turn it back by
  a quarter, round its own middle: `transform="rotate(-90 60 60)"` for a circle whose middle is at `60 60`.
- **When it changes,** each length slides to the one in the same place in the new list. From or to `none`, it switches
  halfway.

**Default:** `none` · **Inherited:** yes · **Animates:** yes

---

## stroke-dashoffset

Slides the dashes along the line, without moving the line.

This ring counts as `100` long, and its dash is `25`, so a quarter of it is green. The red dot is where the ring starts, at its right:

<p><img src="../../../images/svg/reference/fill-and-stroke/dashoffset.webp" alt="Four grey rings with a quarter in green and a red dot at the right. The green part goes from the dot to the bottom, from the bottom to the left, from the top to the dot, and down the right side with the dot in its middle" width="880"></p>

<details>
<summary>The SVG and CSS in these pictures</summary>

```xml
<svg class="card" viewBox="0 0 120 120">
  <circle fill="none" stroke="#3a404b" stroke-width="10" cx="60" cy="60" r="46"/>
  <circle class="line" fill="none" stroke="#7ee08a" stroke-width="10" cx="60" cy="60" r="46"/>
  <circle fill="#ff6b5e" cx="106" cy="60" r="4"/>
</svg>
```

```css
.line {
    path-length: 100;
    stroke-dasharray: 25px 75px;
}
```

</details>

**A bigger number slides the dashes back, towards the line's start,** and a negative one slides them forward.

**Values**

| Value | What it does | Try |
|---|---|---|
| A length | slides the dashes back by that much. A negative one slides them forward | `stroke-dashoffset: -25px` |
| `0` | starts the first dash where the line starts | `stroke-dashoffset: 0` |
| A percentage | is part of the `viewBox`, worked out the same way as [r](shapes.md#r) | `stroke-dashoffset: 10%` |
| `calc()` | works out a length, such as from a variable that Java sets | `stroke-dashoffset: calc(100px - 40px)` |

**You can leave out `px` here:** `-25` means the same as `-25px`. In a `calc()`, leave it out of every number or none of them.

**How it combines:** it needs a [stroke-dasharray](#stroke-dasharray). Without dashes, nothing changes.
[path-length](shapes.md#path-length) changes what its numbers count against, too.

**Default:** `0` · **Inherited:** yes · **Animates:** yes

### Draw a line by itself

Make one dash as long as the whole line, and slide it out of sight. Then slide it back, and the line draws itself:

<p><img src="../../../images/svg/reference/fill-and-stroke/draw.webp" alt="A cream line draws the outline of a potion bottle, from the neck down one side, along the bottom and up the other. It stays for a moment, then disappears from its start" width="480"></p>

```xml
<svg class="card" viewBox="0 0 120 120">
  <path class="sketch" d="M50 14 V40 L26 90 Q20 106 36 106 H84 Q100 106 94 90 L70 40 V14 H50"/>
</svg>
```

```css
.card {
    width: 240px;
    height: 240px;
    background: #22262d;
}

.sketch {
    fill: none;
    stroke: #f4e9d8;
    stroke-width: 6px;
    stroke-linecap: round;
    stroke-linejoin: round;
    path-length: 100;
    stroke-dasharray: 100px;
    animation: draw 4s ease-in-out infinite;
}

@keyframes draw {
    0% { stroke-dashoffset: 100px; }
    45%, 70% { stroke-dashoffset: 0; }
    100% { stroke-dashoffset: -100px; }
}
```

`path-length: 100` means you don't need to know how long the bottle's outline is. One dash of `100` covers all of it, and
the gap after it is `100` too. At `100px`, only the gap is on the line. At `0`, only the dash is.

### Make dashes walk along a route

Slide the dashes by exactly one dash and one gap, again and again. Each time, they look the same as when they started, so
the movement never jumps:

<p><img src="../../../images/svg/reference/fill-and-stroke/ants.webp" alt="Yellow dashes keep moving along a winding line, from a green dot to a red cross" width="720"></p>

```xml
<svg class="card" viewBox="0 0 240 120">
  <circle fill="#7ee08a" cx="24" cy="90" r="9"/>
  <path class="route" d="M40 88 C70 80 60 30 100 32 S150 100 206 40"/>
  <path stroke="#ff6b5e" stroke-width="7" stroke-linecap="round" d="M210 20 L226 36 M226 20 L210 36"/>
</svg>
```

```css
.card {
    width: 360px;
    height: 180px;
    background: #22262d;
}

.route {
    fill: none;
    stroke: #ffd257;
    stroke-width: 5px;
    stroke-linecap: round;
    stroke-dasharray: 10px 10px;
    animation: walk 0.8s linear infinite;
}

@keyframes walk {
    to { stroke-dashoffset: -20px; }
}
```

[Dashes: show how much of a line is done](../core/10-dashes.md) uses one long dash to show how far along something is.

---

## fill-rule

Decides which parts of a shape are inside it, when its outline crosses itself or has another outline within it.

This star is drawn without lifting the pen, so its lines cross in the middle:

<p><img src="../../../images/svg/reference/fill-and-stroke/fill-rule.webp" alt="Two yellow stars, each drawn with five crossing lines. The first is filled all over. The second has an empty pentagon in the middle" width="880"></p>

```xml
<svg class="card" viewBox="0 0 120 120">
  <path class="shape" fill="#ffd257" stroke="#14161a" stroke-width="2" d="M60 10 L89 100 L13 44 H107 L31 100 Z"/>
</svg>
```

```css
.shape {
    fill-rule: evenodd;
}
```

**To see how `evenodd` decides, start anywhere and draw a straight line out of the shape. Count the lines it crosses.** From
the star's middle, it crosses two, and two is even, so the middle is empty. From one of its points, it crosses one, and
one is odd, so that's filled.

**It's how you make a hole.** This ring is one path with two circles in it:

<p><img src="../../../images/svg/reference/fill-and-stroke/fill-rule-ring.webp" alt="Three blue circles. The first and third have a round hole in the middle. The second is filled all over" width="880"></p>

<details>
<summary>The paths in these pictures</summary>

In the first two, both circles are drawn clockwise:

```xml
<path class="shape" fill="#6ec6ff"
    d="M60 14 A46 46 0 1 1 60 106 A46 46 0 1 1 60 14 Z M60 38 A22 22 0 1 1 60 82 A22 22 0 1 1 60 38 Z"/>
```

In the last one, the inner circle is drawn the other way, so its arcs have `1 0` instead of `1 1`:

```xml
<path class="shape" fill="#6ec6ff"
    d="M60 14 A46 46 0 1 1 60 106 A46 46 0 1 1 60 14 Z M60 38 A22 22 0 1 0 60 82 A22 22 0 1 0 60 38 Z"/>
```

</details>

`nonzero` looks at which way each line goes. Clockwise lines add one and anticlockwise lines take one away, and a part is
only empty where the total is `0`. So with `nonzero`, a hole has to be drawn the other way round. With `evenodd`, the
direction doesn't matter, which makes it the simpler choice for a hole.

**Values**

| Value | What it does | Try |
|---|---|---|
| `nonzero` | fills every part that lines go round, unless they go round it both ways equally | `fill-rule: nonzero` |
| `evenodd` | fills every part you reach by crossing an odd number of lines | `fill-rule: evenodd` |

**How it combines:**

- **It only changes the fill.** The [stroke](#colour-a-shape) still follows every line.
- **For shapes inside a `clipPath`,** use [clip-rule](#clip-rule) instead.
- **For one shape in CSS,** you can also write it in [d](shapes.md#d) itself: `path(evenodd, "...")`.

**Default:** `nonzero` · **Inherited:** yes · **Animates:** no

---

## clip-rule

Does the same as [fill-rule](#fill-rule), for a shape inside a `clipPath`.

A **clip path** is a shape that cuts out something else, like a cookie cutter. [SVG clipping and
masks](clipping-and-masks.md) explains them. This one is the star from `fill-rule`, and it cuts a square that's yellow
above and purple below:

<p><img src="../../../images/svg/reference/fill-and-stroke/clip-rule.webp" alt="Two stars that are yellow at the top and purple at the bottom. The first is whole. The second has an empty pentagon in the middle" width="592"></p>

```xml
<svg class="card" viewBox="0 0 120 120">
  <defs>
    <clipPath id="star">
      <path class="hole" d="M60 10 L89 100 L13 44 H107 L31 100 Z"/>
    </clipPath>
  </defs>
  <g clip-path="url(#star)">
    <rect fill="#b04fd6" width="120" height="120"/>
    <rect fill="#ffd257" width="120" height="60"/>
  </g>
</svg>
```

```css
.hole {
    clip-rule: evenodd;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `nonzero` | keeps every part that lines go round, unless they go round it both ways equally | `clip-rule: nonzero` |
| `evenodd` | keeps every part you reach by crossing an odd number of lines, so you can cut holes | `clip-rule: evenodd` |

**How it combines:** put it on the shapes inside the `clipPath`, or on the `clipPath` itself. On what's being cut, it does
nothing. A [clip-path: path()](../../css/reference/images/masks-and-clipping.md#clip-path) takes `evenodd` inside its brackets instead.

**Default:** `nonzero` · **Inherited:** yes · **Animates:** no

---

<a id="marker"></a><a id="marker-start"></a><a id="marker-mid"></a><a id="marker-end"></a>
## marker, marker-start, marker-mid and marker-end

Put a small drawing on a line's points, such as an arrowhead at its end. That small drawing is a **marker**.

<p><img src="../../../images/svg/reference/fill-and-stroke/marker.webp" alt="Four yellow zigzag lines: with an arrowhead at the end, with a cream dot at the start and a red cross at the end, with cream dots on its middle corners, and with an arrowhead on every point" width="880"></p>

You draw a marker once, in a `marker` element with an `id`, and then name it in CSS:

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <marker id="arrow" viewBox="0 0 10 10" refX="5" refY="5" markerWidth="4" markerHeight="4" orient="auto">
      <path fill="#ffd257" d="M0 0 L10 5 L0 10 Z"/>
    </marker>
    <marker id="dot" viewBox="0 0 10 10" refX="5" refY="5" markerWidth="3" markerHeight="3">
      <circle fill="#f4e9d8" cx="5" cy="5" r="5"/>
    </marker>
    <marker id="cross" viewBox="0 0 10 10" refX="5" refY="5" markerWidth="5" markerHeight="5">
      <path stroke="#ff6b5e" stroke-width="3" stroke-linecap="round" d="M2 2 L8 8 M8 2 L2 8"/>
    </marker>
  </defs>
  <polyline class="route" fill="none" stroke="#ffd257" stroke-width="5" points="24,90 74,40 128,84 178,34 214,64"/>
</svg>
```

```css
.card {
    width: 280px;
    height: 140px;
    background: #22262d;
}

.route {
    marker-end: url(#arrow);
}
```

[defs](elements.md#defs) holds elements for others to use, so nothing inside it is drawn by itself.

| Property | Where it puts the marker |
|---|---|
| `marker-start` | on the first point |
| `marker-mid` | on every point between the first and the last |
| `marker-end` | on the last point |
| `marker` | on all of them. It's a [shorthand](../../css/reference/shorthands.md) for the other three |

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | no marker | `marker-end: none` |
| `url(#id)` | draws the `marker` with that id, from the same SVG | `marker-end: url(#arrow)` |

**How it combines:**

- **Only a `path`, a `line`, a `polyline` and a `polygon`** can have them.
- **They're drawn on top of the line.** To change that, use
  [paint-order](../../css/reference/text/effects.md#paint-order) with `markers`. At the moment, `markers` only works in the
  shape's `paint-order` attribute or its `style`, not in a stylesheet.
- **`marker` only takes one value**, for all three. To mix them, write the other properties.

**Default:** `none` · **Inherited:** yes · **Animates:** no

### Draw a marker

These are the `marker` element's attributes:

| Attribute | What it does | If you leave it out |
|---|---|---|
| `viewBox` | the marker's own grid, written `x y width height` | it uses the line's own units |
| `refX` and `refY` | which point of that grid sits on the line's point. With a grid of `0 0 10 10`, `5` and `5` is its middle | they're `0` |
| `markerWidth` and `markerHeight` | how big it is, counted in line thicknesses. `4` on a `5px` line is `20` units | they're `3` |
| `orient` | which way it's turned, as the next picture shows | it's `0`, so it doesn't turn |
| `markerUnits` | with `userSpaceOnUse`, its size is in the drawing's units, and doesn't follow the line's thickness | it follows the line |

**In Java:**

```java
SvgMarker arrow = new SvgMarker().id("arrow").viewBox(0, 0, 10, 10).ref(5, 5).size(4, 4).orient("auto");
arrow.append(SvgShape.path("M0 0 L10 5 L0 10 Z").addClass("arrowhead"));
drawing.append(arrow);
```

**Anything outside its `markerWidth` and `markerHeight` is cut off.** If an arrowhead looks sliced, make its `viewBox`
bigger, or write [overflow: visible](../../css/reference/layout/scrolling/scrolling.md#overflow) on the marker.

**`orient` turns the marker to follow the line:**

<p><img src="../../../images/svg/reference/fill-and-stroke/orient.webp" alt="Four cream arches with a red arrowhead at each end. The arrowheads both point right, then follow the arch from its left foot to its right one, then both point down and away from the arch, then both point down and to the right" width="880"></p>

| Value | What it does |
|---|---|
| A number | turns it that many degrees, whichever way the line goes |
| `auto` | turns it the way the line is going. Draw your arrowhead pointing right, and it always points along the line |
| `auto-start-reverse` | is `auto`, but the one at the start is turned round, so both ends point away from the line |

**A thicker line has a bigger marker:**

<p><img src="../../../images/svg/reference/fill-and-stroke/marker-size.webp" alt="Three cream lines ending in a red arrowhead. As the line gets thicker, its arrowhead grows with it" width="880"></p>

<details>
<summary>The SVG in these pictures</summary>

The arches have `stroke-width="6"`, and only `orient` changes:

```xml
<svg class="card" viewBox="0 0 120 120">
  <defs>
    <marker id="arrow" viewBox="0 0 10 10" refX="5" refY="5" markerWidth="4" markerHeight="4" orient="auto">
      <path fill="#ff6b5e" d="M0 0 L10 5 L0 10 Z"/>
    </marker>
  </defs>
  <path fill="none" stroke="#f4e9d8" stroke-width="6" marker-start="url(#arrow)" marker-end="url(#arrow)"
      d="M30 92 C30 20 90 20 90 92"/>
</svg>
```

The straight lines have the same marker with a `markerWidth` and `markerHeight` of `3`, and only `stroke-width` changes:

```xml
<path fill="none" stroke="#f4e9d8" stroke-width="8" marker-end="url(#arrow)" d="M16 60 H84"/>
```

</details>

### Give arrowheads the line's colour

A marker has colours of its own, so a gold arrowhead stays gold on a red line. With `context-stroke`, it copies the line:

<p><img src="../../../images/svg/reference/fill-and-stroke/context-stroke.webp" alt="Three winding lines, in yellow, red and blue. Each one ends in an arrowhead of its own colour" width="880"></p>

```xml
<marker id="arrow" viewBox="0 0 10 10" refX="5" refY="5" markerWidth="4" markerHeight="4" orient="auto">
  <path fill="context-stroke" d="M0 0 L10 5 L0 10 Z"/>
</marker>
```

`context-fill` copies the shape's fill instead. Both also work inside a drawing that a [use](elements.md#use) copies, where
they take the `use`'s own fill and stroke. A gradient or a pattern is copied too, and it's laid over the whole of the shape or the `use`, not over each part that takes it.

---

## vector-effect

Keeps a line the same thickness when its drawing is made bigger or smaller.

Normally, a line grows and shrinks with everything else. So the same icon has a thin line when it's small and a heavy
one when it's big:

<p><img src="../../../images/svg/reference/fill-and-stroke/vector-effect.webp" alt="The same yellow clock at three sizes, twice. On the left, the small clock's line is thin and the big one's is thick. On the right, all three have lines of the same thickness" width="880"></p>

<details>
<summary>The SVG and CSS in these pictures</summary>

```xml
<svg class="card" viewBox="0 0 270 136">
  <g class="icon" transform="translate(4 80) scale(0.35)"><circle cx="60" cy="60" r="46"/><path d="M60 32 V60 L80 74"/></g>
  <g class="icon" transform="translate(54 44) scale(0.65)"><circle cx="60" cy="60" r="46"/><path d="M60 32 V60 L80 74"/></g>
  <g class="icon" transform="translate(134 2) scale(1.1)"><circle cx="60" cy="60" r="46"/><path d="M60 32 V60 L80 74"/></g>
</svg>
```

```css
.card {
    width: 300px;
    height: 152px;
    background: #22262d;
}

.icon {
    fill: none;
    stroke: #ffd257;
    stroke-width: 6px;
    stroke-linecap: round;
}
```

</details>

```css
.icon circle, .icon path {
    vector-effect: non-scaling-stroke;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | the line is scaled with its drawing | `vector-effect: none` |
| `non-scaling-stroke` | the line is as thick as its [stroke-width](#how-thick-the-line-is) says, in the page's own pixels, whatever the drawing's size | `vector-effect: non-scaling-stroke` |

**CSS has `non-scaling-size`, `non-rotation` and `fixed-position` too.** At the moment, CrystalGUI reads them and does
nothing with them.

**How it combines:**

- **It isn't inherited,** so it goes on the shapes themselves, not on the group they're in.
- **With [stroke-dasharray](#stroke-dasharray):** the dashes' lengths are still scaled. Only the thickness stays.

**Default:** `none` · **Inherited:** no · **Animates:** no

---

## shape-rendering

Chooses whether a shape's edges are smooth or made of whole pixels.

A curve can't follow the screen's square pixels exactly. Normally, CrystalGUI blends the pixels along the edge, so it looks
smooth. This moon is `48px` wide, shown seven times as big so you can see each pixel:

<p><img src="../../../images/svg/reference/fill-and-stroke/shape-rendering.webp" alt="Two enlarged yellow crescent moons. The first has a soft edge, with half-bright pixels along it. The second's edge is made of hard steps, like pixel art" width="700"></p>

<details>
<summary>The SVG in these pictures</summary>

```xml
<svg class="card" viewBox="0 0 48 48">
  <circle class="edge" fill="#ffd257" cx="24" cy="24" r="17"/>
  <circle class="edge" fill="#22262d" cx="31" cy="19" r="15"/>
</svg>
```

```css
.card {
    width: 48px;
    height: 48px;
    background: #22262d;
}
```

</details>

```css
.edge {
    shape-rendering: crispEdges;
}
```

It suits drawings that should look like Minecraft's own pixel art. For anything else, smooth edges look better.

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` or `geometricPrecision` | smooth edges | `shape-rendering: auto` |
| `crispEdges` or `optimizeSpeed` | every pixel is either the shape's colour or not drawn at all | `shape-rendering: crispEdges` |

**How it combines:** it changes shapes only. For the text in an SVG, there's nothing like it, and for a picture, use
[image-rendering](../../css/reference/images/image-values.md#image-rendering).

**Default:** `auto` · **Inherited:** yes · **Animates:** no
