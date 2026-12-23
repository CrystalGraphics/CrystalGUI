---
title: SVG gradients and patterns
description: How to fill a shape in an SVG with colours that blend, or with a small drawing that repeats.
sidebar_position: 4
kind: reference
---

# SVG gradients and patterns

<!-- remake: python tools/studio/studio.py take svg/reference/gradients-and-patterns -->

A shape doesn't have to be one flat colour. A **gradient** blends smoothly from one colour into another, like the sky at
sunset. A **pattern** is a small drawing that repeats, like a brick wall. Here are eight pictures made with them:

<p><img src="../../../images/svg/reference/gradients-and-patterns/made.webp" alt="Eight cards: an evening sky over the sea, a shining steel sword, a purple crystal ball, a red and cream archery target, a yellow and black striped warning sign, a brick wall with a fire in its doorway, a green shield covered in scales, and a night sky with stars and a moon" width="880"></p>

**You make one once, give it an `id`, and then use it as a [fill or a stroke](fill-and-stroke.md#colour-a-shape):**

```xml
<svg class="card" viewBox="0 0 120 120">
  <defs>
    <linearGradient id="brew" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#ffd257"/>
      <stop offset="1" stop-color="#ff5e8a"/>
    </linearGradient>
  </defs>
  <circle fill="url(#brew)" cx="60" cy="60" r="50"/>
</svg>
```

`url(#brew)` means *"use the one whose id is `brew`"*. [defs](elements.md#defs) holds elements for others to use, so
nothing in it is drawn by itself. In a stylesheet, it's the same: `fill: url(#brew)`.

**Your stylesheet only reaches a drawing that's on your page as an [SvgElement](java.md#make-an-svgelement).** A background or an
icon is a picture, so your rules do nothing to the shapes in it. Put that drawing's CSS
[in the file itself](files.md#use-css-and-animations-in-a-file) instead.

<details>
<summary>The SVG in these pictures</summary>

They're all in an `svg` with this CSS:

```css
.card {
    width: 280px;
    height: 140px;
    background: #22262d;
}
```

**An evening sky**

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <linearGradient id="sky" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#2b2a5e"/>
      <stop offset="0.55" stop-color="#d9596c"/>
      <stop offset="1" stop-color="#ffc46b"/>
    </linearGradient>
    <linearGradient id="sea" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#e8896a"/>
      <stop offset="1" stop-color="#1f2350"/>
    </linearGradient>
  </defs>
  <rect fill="url(#sky)" width="240" height="78"/>
  <circle fill="#fff1c4" cx="150" cy="70" r="18"/>
  <rect fill="url(#sea)" y="74" width="240" height="46"/>
  <polygon fill="#1b1a38" points="0,78 34,40 62,66 84,50 118,78"/>
</svg>
```

**A steel blade**

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <linearGradient id="steel" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#f4f8ff"/>
      <stop offset="0.48" stop-color="#a9b6c9"/>
      <stop offset="0.52" stop-color="#5f6b7f"/>
      <stop offset="1" stop-color="#c3cedd"/>
    </linearGradient>
    <linearGradient id="gold" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#fff0a8"/>
      <stop offset="0.5" stop-color="#d9a93f"/>
      <stop offset="1" stop-color="#8a5a1c"/>
    </linearGradient>
  </defs>
  <polygon fill="url(#steel)" points="84,46 206,46 228,60 206,74 84,74"/>
  <rect fill="url(#gold)" x="70" y="26" width="14" height="68" rx="6"/>
  <rect fill="#5c3b22" x="28" y="50" width="42" height="20"/>
  <circle fill="url(#gold)" cx="22" cy="60" r="13"/>
</svg>
```

**A crystal ball**

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <radialGradient id="glass" fx="0.35" fy="0.3">
      <stop offset="0" stop-color="#ffffff"/>
      <stop offset="0.25" stop-color="#d9a8ff"/>
      <stop offset="0.7" stop-color="#7a2fb8"/>
      <stop offset="1" stop-color="#2a0f45"/>
    </radialGradient>
    <radialGradient id="shine">
      <stop offset="0" stop-color="#b04fd6"/>
      <stop offset="1" stop-color="#22262d"/>
    </radialGradient>
  </defs>
  <ellipse fill="url(#shine)" cx="120" cy="66" rx="110" ry="52"/>
  <circle fill="url(#glass)" cx="120" cy="54" r="42"/>
  <path fill="#d9a93f" d="M92 92 H148 L156 110 H84 Z"/>
</svg>
```

**A target**

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <radialGradient id="target" r="0.17" spreadMethod="repeat">
      <stop offset="0" stop-color="#ff6b5e"/>
      <stop offset="0.5" stop-color="#ff6b5e"/>
      <stop offset="0.5" stop-color="#f4e9d8"/>
      <stop offset="1" stop-color="#f4e9d8"/>
    </radialGradient>
  </defs>
  <circle fill="url(#target)" cx="120" cy="60" r="52"/>
  <path stroke="#3a2a1c" stroke-width="4" stroke-linecap="round" d="M122 58 L196 18"/>
</svg>
```

**A warning sign**

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <pattern id="hazard" width="24" height="24" patternUnits="userSpaceOnUse" patternTransform="rotate(45)">
      <rect fill="#ffd257" width="24" height="24"/>
      <rect fill="#14161a" width="12" height="24"/>
    </pattern>
  </defs>
  <rect fill="url(#hazard)" x="16" y="18" width="208" height="84" rx="8"/>
  <rect fill="#22262d" x="32" y="34" width="176" height="52" rx="4"/>
  <path fill="#ffd257" d="M120 40 L142 80 H98 Z"/>
  <path stroke="#22262d" stroke-width="5" stroke-linecap="round" d="M120 54 V66 M120 73 V73.5"/>
</svg>
```

**A brick wall**

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <pattern id="bricks" width="32" height="24" patternUnits="userSpaceOnUse">
      <rect fill="#5b2f28" width="32" height="24"/>
      <rect fill="#b4553f" x="1" y="1" width="30" height="10"/>
      <rect fill="#c76a4c" x="1" y="1" width="30" height="2"/>
      <rect fill="#a94d39" y="13" width="15" height="10"/>
      <rect fill="#a94d39" x="17" y="13" width="15" height="10"/>
    </pattern>
  </defs>
  <rect fill="url(#bricks)" width="240" height="120"/>
  <path fill="#1a1412" d="M88 120 V66 A32 32 0 0 1 152 66 V120 Z"/>
  <path fill="#ff8a3d" d="M120 120 C100 104 114 92 116 76 C134 90 140 106 128 120 Z"/>
</svg>
```

**Dragon scales**

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <pattern id="scales" width="24" height="24" patternUnits="userSpaceOnUse">
      <rect fill="#17503f" width="24" height="24"/>
      <g fill="#2f9e74" stroke="#17503f" stroke-width="2">
        <circle cx="0" cy="24" r="12"/><circle cx="24" cy="24" r="12"/>
        <circle cx="12" cy="12" r="12"/>
        <circle cx="0" cy="0" r="12"/><circle cx="24" cy="0" r="12"/>
        <circle cx="12" cy="-12" r="12"/>
      </g>
    </pattern>
  </defs>
  <path fill="url(#scales)" d="M120 8 L190 26 V62 C190 92 158 108 120 114 C82 108 50 92 50 62 V26 Z"/>
  <path fill="none" stroke="#d9a93f" stroke-width="5" stroke-linejoin="round" d="M120 8 L190 26 V62 C190 92 158 108 120 114 C82 108 50 92 50 62 V26 Z"/>
</svg>
```

**A night sky**

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <pattern id="stars" width="48" height="48" patternUnits="userSpaceOnUse">
      <g fill="#f4e9d8"><circle cx="8" cy="10" r="1.6"/><circle cx="32" cy="24" r="1"/><circle cx="18" cy="38" r="1.2"/><circle cx="42" cy="6" r="0.9"/></g>
    </pattern>
    <linearGradient id="night" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#0d1030"/>
      <stop offset="1" stop-color="#3b2f6b"/>
    </linearGradient>
    <radialGradient id="moon">
      <stop offset="0" stop-color="#fffbe6"/>
      <stop offset="1" stop-color="#e5cf8e"/>
    </radialGradient>
  </defs>
  <rect fill="url(#night)" width="240" height="120"/>
  <rect fill="url(#stars)" width="240" height="120"/>
  <circle fill="url(#moon)" cx="182" cy="40" r="22"/>
  <polygon fill="#0b0d22" points="0,120 40,72 78,104 120,60 170,108 206,84 240,120"/>
</svg>
```

</details>

| What you want | Where it is |
|---|---|
| Colours that blend along a line | [linearGradient](#lineargradient-blend-along-a-line) |
| Colours that blend outwards from a point | [radialGradient](#radialgradient-blend-outwards) |
| Which colours, where, and how see-through | [stop-color](#stop-color) and [stop-opacity](#stop-opacity) |
| What happens past the last colour | [spreadMethod](#spreadmethod-what-happens-past-the-ends) |
| One gradient across several shapes | [gradientUnits](#gradientunits-share-one-gradient-between-shapes) |
| A drawing that repeats | [pattern](#pattern-repeat-a-drawing) |

**Many entries show the same thing in Java too.** There, `drawing` is your [SvgElement](java.md), and a shape you make is black until your
CSS gives it a colour, such as by its class.

---

## linearGradient: blend along a line

Blends its colours along a straight line. You say where the line starts, with `x1` and `y1`, and where it ends, with `x2`
and `y2`. In these pictures, the line is drawn on top, from the cream dot to the dark one:

<p><img src="../../../images/svg/reference/gradients-and-patterns/linear.webp" alt="Four squares that go from yellow to purple: from left to right, from top to bottom, from corner to corner, and from top to bottom with the change squeezed into the middle" width="880"></p>

**The numbers are parts of the shape, not units.** `0` is its left or top edge, `1` is its right or bottom edge, and `0.5`
is halfway. So the same gradient fits a shape of any size. You can write them as percentages too: `50%` is `0.5`.

| Attribute | What it is | If you leave it out |
|---|---|---|
| `x1` and `y1` | where the first colour is | `0` and `0` |
| `x2` and `y2` | where the last colour is | `1` and `0`, so it goes from left to right |

In the last picture, the line starts `0.3` of the way down and ends at `0.7`. Above and below it, the first and last
colours carry on.

<details>
<summary>The SVG in these pictures</summary>

Only the `linearGradient`'s attributes and the line drawn on top change. This is the second one:

```xml
<svg class="card" viewBox="0 0 120 120">
  <defs>
    <linearGradient id="brew" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#ffd257"/>
      <stop offset="1" stop-color="#b04fd6"/>
    </linearGradient>
  </defs>
  <rect fill="url(#brew)" x="15" y="15" width="90" height="90"/>
  <path stroke="#14161a" stroke-width="2" d="M15 15 L15 105"/>
  <circle fill="#f4e9d8" stroke="#14161a" stroke-width="2" cx="15" cy="15" r="5"/>
  <circle fill="#14161a" stroke="#f4e9d8" stroke-width="2" cx="15" cy="105" r="5"/>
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

**A `line` that's perfectly level or upright can't have a gradient.** It isn't drawn at all, because
the gradient has no height or width to measure. Use a thin `rect`, or
[gradientUnits](#gradientunits-share-one-gradient-between-shapes), which measures the drawing instead.

**In Java:**

```java
SvgGradient brew = SvgGradient.linear().id("brew").line(0, 0, 0, 1);      // x1, y1, x2, y2
brew.stop(0, 0xFFFFD257).stop(1, 0xFFB04FD6);
drawing.append(brew);
```

`0xFFFFD257` is the colour `#ffd257` as Java writes it: `0x`, then `FF` for solid, then the six letters and digits.

---

## radialGradient: blend outwards

Blends its colours outwards from a point, in circles. The dashed circle here is where the last colour is, and the dark dot
is its middle:

<p><img src="../../../images/svg/reference/gradients-and-patterns/radial.webp" alt="Four squares with a yellow glow that turns orange and then dark red: from the middle, from the top left corner, from the middle but with its brightest point moved up and left, and from the middle with a bigger yellow centre" width="880"></p>

| Attribute | What it is | If you leave it out |
|---|---|---|
| `cx` and `cy` | the middle of the circle where the last colour is | `0.5` and `0.5`, the shape's middle |
| `r` | how far that circle is from its middle | `0.5`, so it touches the shape's edges |
| `fx` and `fy` | the point where the first colour is. Moving it off the middle makes a ball look lit from one side, as the third picture does | the same as `cx` and `cy` |
| `fr` | how big the first colour's own circle is, as the last picture shows | `0` |

They're parts of the shape too, so on a wide shape, the circles are stretched into ovals.

<details>
<summary>The SVG in these pictures</summary>

Only the `radialGradient`'s attributes and the dashed circle and dots change. This is the third one:

```xml
<svg class="card" viewBox="0 0 120 120">
  <defs>
    <radialGradient id="ball" r="0.5" fx="0.3" fy="0.3">
      <stop offset="0" stop-color="#fff3a0"/>
      <stop offset="0.5" stop-color="#ff8a3d"/>
      <stop offset="1" stop-color="#8a1f3d"/>
    </radialGradient>
  </defs>
  <rect fill="url(#ball)" x="15" y="15" width="90" height="90"/>
  <circle fill="none" stroke="#14161a" stroke-width="1.5" stroke-dasharray="4 3" cx="60" cy="60" r="45"/>
  <circle fill="#14161a" cx="60" cy="60" r="3"/>
  <circle fill="#f4e9d8" stroke="#14161a" stroke-width="1.5" cx="42" cy="42" r="4"/>
</svg>
```

</details>

**In Java:**

```java
SvgGradient ball = SvgGradient.radial().id("ball").circle(0.5f, 0.5f, 0.5f).focus(0.3f, 0.3f);
ball.stop(0, 0xFFFFF3A0).stop(0.5f, 0xFFFF8A3D).stop(1, 0xFF8A1F3D);
drawing.append(ball);
```

---

<a id="stop-position"></a>
## stop: place each colour

Each `stop` is one colour. Its `offset` says how far along the gradient it is, from `0` to `1`:

<p><img src="../../../images/svg/reference/gradients-and-patterns/stops.webp" alt="Three squares: yellow at the top fading to purple, the same with pink near the top, and yellow in the top half and purple in the bottom half with a hard line between them" width="880"></p>

```xml
<linearGradient id="brew" x1="0" y1="0" x2="0" y2="1">
  <stop offset="0" stop-color="#ffd257"/>
  <stop offset="0.2" stop-color="#ff5e8a"/>
  <stop offset="1" stop-color="#b04fd6"/>
</linearGradient>
```

- **Two stops in the same place make a hard edge.** In the last picture, yellow ends at `0.5` and purple starts there.
- **Write them in order.** A stop with a smaller `offset` than the one before it is moved up to match it.
- **One stop** fills the shape with that colour. A gradient with no stops isn't used.
- **`offset` is only an attribute,** so CSS can't change it. Its colour can change, as the next section shows.
- **In Java,** `brew.stop(0.2f, 0xFFFF5E8A)` adds one. To give it a class instead of a colour, append
  `new SvgStop(0.2f).addClass("middle")`.

<details>
<summary>The SVG in these pictures</summary>

This is the last one. The others have the stops that their labels and the example above say:

```xml
<svg class="card" viewBox="0 0 120 120">
  <defs>
    <linearGradient id="brew" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#ffd257"/>
      <stop offset="0.5" stop-color="#ffd257"/>
      <stop offset="0.5" stop-color="#b04fd6"/>
      <stop offset="1" stop-color="#b04fd6"/>
    </linearGradient>
  </defs>
  <rect fill="url(#brew)" x="15" y="15" width="90" height="90"/>
</svg>
```

</details>

---

## stop-color

Sets the colour of a gradient's [stop](#stop-place-each-colour).

Here, only the first stop changes:

<p><img src="../../../images/svg/reference/gradients-and-patterns/stop-color.webp" alt="Three potions whose liquid is pink at the bottom. At the top, it's yellow, then blue, then white" width="880"></p>

```xml
<svg class="card" viewBox="0 0 120 120">
  <defs>
    <linearGradient id="brew" x1="0" y1="0" x2="0" y2="1">
      <stop class="top" offset="0" stop-color="#ffd257"/>
      <stop class="bottom" offset="1" stop-color="#ff5e8a"/>
    </linearGradient>
  </defs>
  <path fill="url(#brew)" d="M37 66 H83 L94 90 Q100 106 84 106 H36 Q20 106 26 90 Z"/>
  <path fill="none" stroke="#f4e9d8" stroke-width="6" stroke-linecap="round" stroke-linejoin="round"
      d="M46 14 H74 M50 14 V40 L26 90 Q20 106 36 106 H84 Q100 106 94 90 L70 40 V14"/>
</svg>
```

```css
.top {
    stop-color: #6ec6ff;
}
```

**It can change smoothly,** with a [transition](../../css/reference/motion/transitions.md) or an
[animation](../../css/reference/motion/animations.md). This potion never stops simmering:

<p><img src="../../../images/svg/reference/gradients-and-patterns/stop-color-moves.webp" alt="The potion's liquid slowly changes from yellow to pink to blue and back, with the top and bottom changing at different times" width="480"></p>

```css
.card {
    width: 240px;
    height: 240px;
    background: #22262d;
}

.top {
    animation: simmer 6s ease-in-out infinite;
}

.bottom {
    animation: simmer 6s -2s ease-in-out infinite;
}

@keyframes simmer {
    0%, 100% { stop-color: #ffd257; }
    33% { stop-color: #ff5e8a; }
    66% { stop-color: #6ec6ff; }
}
```

The bottom one starts two seconds into the animation, so the two colours are always different.

**Values**

| Value | What it does | Try |
|---|---|---|
| A colour | is the stop's colour. It can be see-through | `stop-color: #6ec6ff` |
| `currentcolor` | uses the stop's own [color](../../css/reference/text/effects.md#color), which it gets from the elements it's in | `stop-color: currentcolor` |
| `var()` | uses a colour from your stylesheet or the player's theme | `stop-color: var(--accent, gold)` |

**How it combines:**

- **To choose a gradient's stops by their type,** write the gradient's name in lowercase: `lineargradient stop`. The
  spelling with a capital *G* only works in the SVG itself.
- **With [stop-opacity](#stop-opacity):** if the colour is see-through too, the two multiply.

**Default:** `black` · **Inherited:** no · **Animates:** yes

---

## stop-opacity

Makes a gradient's [stop](#stop-place-each-colour) see-through.

Here, only the last stop changes. The grey squares are behind the gradient:

<p><img src="../../../images/svg/reference/gradients-and-patterns/stop-opacity.webp" alt="Three pink squares over a grey chequered card. The first is solid, the second lets the chequers show a little towards the bottom, and the third fades away completely" width="880"></p>

```xml
<svg class="card" viewBox="0 0 120 120">
  <defs>
    <pattern id="squares" width="20" height="20" patternUnits="userSpaceOnUse">
      <rect fill="#4b5563" width="20" height="20"/>
      <rect fill="#9aa3b2" width="10" height="10"/>
      <rect fill="#9aa3b2" x="10" y="10" width="10" height="10"/>
    </pattern>
    <linearGradient id="fog" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#ff5e8a"/>
      <stop class="end" offset="1" stop-color="#ff5e8a"/>
    </linearGradient>
  </defs>
  <rect fill="url(#squares)" width="120" height="120"/>
  <rect fill="url(#fog)" x="15" y="15" width="90" height="90"/>
</svg>
```

```css
.end {
    stop-opacity: 0;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| A number from `0` to `1` | `1` is solid, and `0` can't be seen. A percentage doesn't work here | `stop-opacity: 0.5` |

**How it combines:** [fill-opacity](../../css/reference/text/effects.md#fill-opacity) on the shape makes the whole gradient
see-through, on top of this. To fade out, keep the two stops the same colour, as this example does. Otherwise, the colour
changes as it fades.

**Default:** `1` · **Inherited:** no · **Animates:** yes

---

## spreadMethod: what happens past the ends

If the gradient's line or circle is smaller than the shape, `spreadMethod` says what to paint in the rest of it. Every one
of these gradients covers only a small strip, or a small circle, in the middle:

<p><img src="../../../images/svg/reference/gradients-and-patterns/spread.webp" alt="Six squares. Top row: yellow on the left and purple on the right, then soft bands that go back and forth, then bands that fade to purple and jump back to yellow. Bottom row: a yellow dot on purple, then soft rings, then rings with a hard edge" width="880"></p>

| Value | What it does |
|---|---|
| `pad` | carries on with the last colour. It's what you get if you leave `spreadMethod` out |
| `reflect` | runs the gradient backwards, then forwards again, so there are no hard edges |
| `repeat` | starts it again from the first colour |

**In Java,** it's `bands.spread("reflect")`.

With two [stops in the same place](#stop-place-each-colour), `repeat` makes stripes and rings, such as the target at the
top of this page.

<details>
<summary>The SVG in these pictures</summary>

Only `spreadMethod` changes in each row. These are the second and the fifth:

```xml
<svg class="card" viewBox="0 0 120 120">
  <defs>
    <linearGradient id="bands" x1="0.4" y1="0" x2="0.6" y2="0" spreadMethod="reflect">
      <stop offset="0" stop-color="#ffd257"/>
      <stop offset="1" stop-color="#b04fd6"/>
    </linearGradient>
  </defs>
  <rect fill="url(#bands)" x="15" y="15" width="90" height="90"/>
</svg>
```

```xml
<svg class="card" viewBox="0 0 120 120">
  <defs>
    <radialGradient id="bands" r="0.15" spreadMethod="reflect">
      <stop offset="0" stop-color="#ffd257"/>
      <stop offset="1" stop-color="#b04fd6"/>
    </radialGradient>
  </defs>
  <rect fill="url(#bands)" x="15" y="15" width="90" height="90"/>
</svg>
```

</details>

---

## gradientUnits: share one gradient between shapes

Normally, each shape gets the whole gradient to itself. With `gradientUnits="userSpaceOnUse"`, the gradient is laid over
the drawing once, and every shape shows the part it covers:

<p><img src="../../../images/svg/reference/gradients-and-patterns/units.webp" alt="Three circles in a row, twice. On the left, each one goes from yellow to purple. On the right, the first is yellow, the middle one is between, and the last is purple" width="880"></p>

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <linearGradient id="shine" gradientUnits="userSpaceOnUse" x1="12" y1="0" x2="228" y2="0">
      <stop offset="0" stop-color="#ffd257"/>
      <stop offset="1" stop-color="#b04fd6"/>
    </linearGradient>
  </defs>
  <g fill="url(#shine)">
    <circle cx="44" cy="60" r="32"/>
    <circle cx="120" cy="60" r="32"/>
    <circle cx="196" cy="60" r="32"/>
  </g>
</svg>
```

**Its numbers are then the drawing's own units,** as they are for a shape. This line goes from `12` to `228`, from the left
edge of the first circle to the right edge of the last. A percentage is part of the `viewBox`.

**In Java,** it's `shine.userSpace(true).line(12, 0, 228, 0)`.

---

## gradientTransform: turn a gradient

Moves, turns, stretches or slants the gradient, without changing the shape:

<p><img src="../../../images/svg/reference/gradients-and-patterns/transform.webp" alt="Three squares with yellow and purple stripes: upright, turned to run diagonally, and slanted" width="880"></p>

```xml
<svg class="card" viewBox="0 0 120 120">
  <defs>
    <linearGradient id="stripe" x1="0" y1="0" x2="0.2" y2="0" spreadMethod="repeat" gradientTransform="rotate(45)">
      <stop offset="0" stop-color="#ffd257"/>
      <stop offset="0.5" stop-color="#ffd257"/>
      <stop offset="0.5" stop-color="#b04fd6"/>
      <stop offset="1" stop-color="#b04fd6"/>
    </linearGradient>
  </defs>
  <rect fill="url(#stripe)" x="15" y="15" width="90" height="90"/>
</svg>
```

It takes [the same list as a shape's transform attribute](elements.md#the-transform-attribute). With no `gradientUnits`, its
numbers are parts of the shape: `rotate(45 0.5 0.5)` turns it round the shape's middle, and `rotate(45)` round its top left
corner.

**In Java,** it's `stripe.gradientTransform("rotate(45)")`.

---

## href: use another gradient's colours

`href` takes the stops from another gradient, so you only write your colours once. Change them there, and every gradient that
uses them changes:

<p><img src="../../../images/svg/reference/gradients-and-patterns/href.webp" alt="Three cards with a potion beside a round bubble. In each one, the liquid goes from top to bottom and the bubble goes outwards, both in the same two colours: yellow and pink, then blue and purple, then white and green" width="880"></p>

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <linearGradient id="potion">
      <stop offset="0" stop-color="#ffd257"/>
      <stop offset="1" stop-color="#ff5e8a"/>
    </linearGradient>
    <linearGradient id="liquid" href="#potion" x1="0" y1="0" x2="0" y2="1"/>
    <radialGradient id="bubble" href="#potion" r="0.7"/>
  </defs>
  <path fill="url(#liquid)" d="M37 66 H83 L94 90 Q100 106 84 106 H36 Q20 106 26 90 Z"/>
  <path fill="none" stroke="#f4e9d8" stroke-width="6" stroke-linecap="round" stroke-linejoin="round"
      d="M46 14 H74 M50 14 V40 L26 90 Q20 106 36 106 H84 Q100 106 94 90 L70 40 V14"/>
  <circle fill="url(#bubble)" cx="168" cy="62" r="42"/>
</svg>
```

`liquid` goes from top to bottom and `bubble` goes outwards, both from yellow to pink. **It only takes the stops.** Write
the line or the circle, and `spreadMethod`, on each one.

**In Java,** it's `SvgGradient.linear().href("potion")`.

---

## pattern: repeat a drawing

A pattern is one **tile**, a small drawing with a size. It's repeated side by side until it covers the shape. This tile is
`24` units wide and `24` tall, and the dashed line is its edge:

<p><img src="../../../images/svg/reference/gradients-and-patterns/tile.webp" alt="On the left, one dark green tile with a big light green dot near its top left and a small yellow dot near its bottom right. On the right, a circle filled with many of them" width="880"></p>

```xml
<svg class="card" viewBox="0 0 120 120">
  <defs>
    <pattern id="dots" width="24" height="24" patternUnits="userSpaceOnUse">
      <rect fill="#2f5a41" width="24" height="24"/>
      <circle fill="#7ee08a" cx="8" cy="8" r="6"/>
      <circle fill="#ffd257" cx="18" cy="18" r="3"/>
    </pattern>
  </defs>
  <circle fill="url(#dots)" cx="60" cy="60" r="54"/>
</svg>
```

**`patternUnits="userSpaceOnUse"` means the tile's size is in the drawing's own units,** so it's nearly always what you
want. Without it, `width` and `height` are parts of the shape, and `24` would mean 24 times its width.

**In Java:**

```java
SvgPattern dots = new SvgPattern().id("dots").tile(0, 0, 24, 24).userSpace(true);      // x, y, width, height
dots.append(SvgShape.rect(0, 0, 24, 24).addClass("leaf"));
dots.append(SvgShape.circle(8, 8, 6).addClass("dot"));
drawing.append(dots);
```

These are its attributes:

<p><img src="../../../images/svg/reference/gradients-and-patterns/pattern-options.webp" alt="Six squares filled with the green tile: as it is, with dark gaps between the tiles, with tiles half as big, with the tiles turned, with tiles twice as big, and with exactly four tiles across" width="880"></p>

| Attribute | What it does | If you leave it out |
|---|---|---|
| `width` and `height` | the tile's size. If it's bigger than what you drew, there's a gap between tiles | the pattern isn't drawn |
| `x` and `y` | where the first tile starts | `0` and `0`, the drawing's corner |
| `patternUnits` | with `userSpaceOnUse`, all four are in the drawing's units | they're parts of the shape, so `width="0.25"` fits four tiles across it |
| `viewBox` | gives the tile a grid of its own, written `x y width height`, so what you drew is resized to fit | what you drew keeps its size |
| `patternTransform` | moves, turns, stretches or slants all the tiles together | they line up with the drawing |
| `href` | takes everything you don't write here from another pattern, its drawing too | the pattern only has what's written in it |

- **A tile cuts off its drawing at its edges.** If a circle sticks out of the tile, that part isn't drawn. To let it reach over
  the next tile, write `overflow="visible"` on the `pattern`.
- **A pattern that needs more than 4,096 tiles isn't drawn,** and the log says
  `svg: a pattern needing over 4096 tiles is not drawn`. <!-- wrong --> Draw several copies of your picture in one bigger tile instead.
- **Its shapes can be styled and animated** like any others, so a pattern can move.

<details>
<summary>The SVG in these pictures</summary>

Each one is the first, with the attributes in its label. The last has no `patternUnits`, and `viewBox="0 0 24 24"`:

```xml
<svg class="card" viewBox="0 0 120 120">
  <defs>
    <pattern id="dots" width="24" height="24" patternUnits="userSpaceOnUse">
      <rect fill="#2f5a41" width="24" height="24"/>
      <circle fill="#7ee08a" cx="8" cy="8" r="6"/>
      <circle fill="#ffd257" cx="18" cy="18" r="3"/>
    </pattern>
  </defs>
  <rect fill="url(#dots)" x="10" y="10" width="100" height="100"/>
</svg>
```

</details>

### Use a pattern on a line

A stroke can have a pattern too, or a gradient. This frame is a `12` unit line, painted like a rope:

<p><img src="../../../images/svg/reference/gradients-and-patterns/pattern-stroke.webp" alt="A brown rounded sign with a frame that looks like twisted rope, in two browns" width="720"></p>

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <pattern id="rope" width="10" height="10" patternUnits="userSpaceOnUse" patternTransform="rotate(45)">
      <rect fill="#c98f4a" width="10" height="10"/>
      <rect fill="#8a5a2b" width="3" height="10"/>
    </pattern>
  </defs>
  <rect fill="#5c4526" x="20" y="20" width="200" height="80" rx="10"/>
  <rect fill="none" stroke="url(#rope)" stroke-width="12" x="20" y="20" width="200" height="80" rx="10"/>
</svg>
```

```css
.card {
    width: 360px;
    height: 180px;
    background: #22262d;
}
```

---

## color-interpolation

Chooses how the colours between two stops are worked out.

Halfway between red and green, `srgb` gives a dark, muddy olive. `linearrgb` mixes them the way two lamps mix, so it's
brighter:

<p><img src="../../../images/svg/reference/gradients-and-patterns/color-interpolation.webp" alt="Two bars that go from red to green. The first is dark olive in the middle, and the second is a brighter yellow there" width="880"></p>

```xml
<svg class="card" viewBox="0 0 240 77">
  <defs>
    <linearGradient id="mix" x1="0" y1="0" x2="1" y2="0">
      <stop offset="0" stop-color="#ff2a2a"/>
      <stop offset="1" stop-color="#00d060"/>
    </linearGradient>
  </defs>
  <rect class="bar" fill="url(#mix)" x="12" y="12" width="216" height="53"/>
</svg>
```

```css
.card {
    width: 280px;
    height: 90px;
    background: #22262d;
}

.bar {
    color-interpolation: linearrgb;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `srgb` or `auto` | mixes the numbers in the colours, as a CSS gradient does | `color-interpolation: srgb` |
| `linearrgb` | mixes their light, so the middle is brighter | `color-interpolation: linearrgb` |

**How it combines:**

- **Put it on the shape, or on something the shape is in.** In a web browser, it goes on the gradient, but here that does
  nothing.
- **It only changes gradients.** Filters have [color-interpolation-filters](filters.md#color-interpolation-filters).

**Default:** `srgb` · **Inherited:** yes · **Animates:** no
