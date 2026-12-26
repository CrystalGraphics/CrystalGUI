---
title: SVG elements
description: Every element an SVG can have, with full entries for the ones that group, copy, move and reuse parts of a drawing.
sidebar_position: 1
kind: reference
---

# SVG elements

<!-- remake: python tools/studio/studio.py take svg/reference/elements -->

Everything in an SVG is an element: a circle, a colour that fades, an animation. Some elements don't draw anything
themselves. **They organise a drawing,** so you can move several shapes together, or draw one shape and use it a hundred times:

<p><img src="../../../images/svg/reference/elements/made.webp" alt="Four cards: a snowflake, bats in front of a moon, a village of five houses in different colours, and a gold locket with a picture of a moon gate in it" width="880"></p>

The snowflake is one arm, drawn 6 times. There's only one bat and one house too.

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

**A snowflake**

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <path id="arm" stroke="#dff6ff" stroke-width="4" stroke-linecap="round" fill="none"
        d="M120 60 V10 M120 34 L108 22 M120 34 L132 22 M120 48 L111 39 M120 48 L129 39"/>
  </defs>
  <use href="#arm" transform="rotate(0 120 60)"/>
  <use href="#arm" transform="rotate(60 120 60)"/>
  <use href="#arm" transform="rotate(120 120 60)"/>
  <use href="#arm" transform="rotate(180 120 60)"/>
  <use href="#arm" transform="rotate(240 120 60)"/>
  <use href="#arm" transform="rotate(300 120 60)"/>
</svg>
```

**A colony**

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <path id="bat" d="M0 -8 L4 -14 L8 -6 Q18 -16 34 -12 Q26 -4 26 4 Q18 0 14 8 Q8 2 0 12 Q-8 2 -14 8 Q-18 0 -26 4 Q-26 -4 -34 -12 Q-18 -16 -8 -6 L-4 -14 Z"/>
  </defs>
  <rect fill="#3a2a55" width="240" height="120"/>
  <circle fill="#ffe08a" cx="178" cy="48" r="30"/>
  <use href="#bat" transform="translate(70 44)"/>
  <use href="#bat" transform="translate(178 50) scale(0.8)"/>
  <use href="#bat" transform="translate(124 28) scale(0.5) rotate(-12)"/>
  <use href="#bat" transform="translate(118 84) scale(0.7) rotate(10)"/>
  <use href="#bat" transform="translate(30 88) scale(0.45)"/>
  <use href="#bat" transform="translate(220 98) scale(0.5) rotate(14)"/>
  <use href="#bat" transform="translate(28 20) scale(0.3)"/>
</svg>
```

**A village**

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <symbol id="house" viewBox="0 0 40 50">
      <path d="M4 22 H36 V50 H4 Z"/>
      <path fill="#7a3b2e" d="M0 24 L20 4 L40 24 Z"/>
      <path fill="#ffd257" d="M10 30 H18 V38 H10 Z M23 30 H31 V38 H23 Z"/>
    </symbol>
  </defs>
  <path fill="#24503c" d="M0 96 Q120 78 240 96 V120 H0 Z"/>
  <use href="#house" fill="#e9d6a8" x="14" y="52" width="40" height="50"/>
  <use href="#house" fill="#c98f6b" x="56" y="40" width="48" height="60"/>
  <use href="#house" fill="#8fb0c9" x="106" y="62" width="28" height="35"/>
  <use href="#house" fill="#d9b3c9" x="140" y="34" width="52" height="65"/>
  <use href="#house" fill="#b8c98f" x="196" y="58" width="34" height="43"/>
</svg>
```

**A locket**

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <clipPath id="round"><circle cx="120" cy="66" r="40"/></clipPath>
  </defs>
  <path fill="none" stroke="#a8761f" stroke-width="3" d="M96 0 Q104 20 120 20 Q136 20 144 0"/>
  <image href="mymod:textures/gui/moon-gate.png" x="60" y="20" width="120" height="92" clip-path="url(#round)" preserveAspectRatio="xMidYMid slice"/>
  <circle fill="none" stroke="#ffd257" stroke-width="7" cx="120" cy="66" r="43"/>
</svg>
```

</details>

**Many entries show the same thing in Java too.** There, `drawing` is your [SvgElement](java.md), and a shape you make is black until your
CSS gives it a colour, such as by its class.

---

## Every element

| To | Elements | Where they're explained |
|---|---|---|
| draw a shape | `circle`, `ellipse`, `rect`, `line`, `polyline`, `polygon` and `path` | [SVG shapes](shapes.md) |
| write words | `text`, `tspan` and `textPath` | [SVG text](text.md) |
| draw a picture from a file | `image` | [image](#image) |
| keep shapes together | `g` and `svg` | [g](#g) and [svg](#svg-inside-svg) |
| draw something again | `defs`, `use` and `symbol` | [defs](#defs), [use](#use) and [symbol](#symbol) |
| fill with more than one colour | `linearGradient`, `radialGradient`, `stop` and `pattern` | [SVG gradients and patterns](gradients-and-patterns.md) |
| put arrowheads on a line | `marker` | [marker](fill-and-stroke.md#marker) |
| cut or fade a part | `clipPath` and `mask` | [SVG clipping and masks](clipping-and-masks.md) |
| blur, light or bend a part | `filter`, and all its steps, whose names start with `fe` | [SVG filters](filters.md) |
| move or change a part | `animate`, `animateTransform`, `animateMotion`, `mpath` and `set` | [SVG animation](animation.md) |
| answer to players | `a` and `title` | [SVG interaction](interaction.md) |
| put a button or another element in the drawing | `foreignObject` | [foreignObject](#foreignobject) |
| write CSS for the drawing | `style` | [style](#style) |
| name a part of the drawing to show | `view` | [view](#view) |
| draw one of several | `switch` | [switch](#switch) |
| say what the drawing is | `desc` and `metadata` | they're for you and your tools. Nothing is drawn, and players never see them |

**Capital letters matter** in the SVG: it's `clipPath`, not `clippath`. In CSS, every type is in lowercase, such as
`clippath`. An element that isn't in this table isn't drawn, and neither is anything inside it. The log names it.

**Shapes are drawn in the order you write them,** so a later one is in front of an earlier one.
[z-index](../../css/reference/layout/positioning/stacking.md#z-index) doesn't change that. These two have the same sun and the
same hill, in a different order:

<p><img src="../../../images/svg/reference/elements/order.webp" alt="Two cards. On the left, a yellow sun is half hidden behind a green hill. On the right, the whole sun is in front of the hill" width="880"></p>

```xml
<svg class="card" viewBox="0 0 240 120">
  <circle fill="#ffd257" cx="120" cy="58" r="34"/>
  <path fill="#3f7a5a" d="M0 120 V78 Q120 40 240 78 V120 Z"/>
</svg>
```

---

## g

Keeps shapes together, so you can colour, move or fade them all at once. It's short for *group*:

<p><img src="../../../images/svg/reference/elements/group.webp" alt="Four snails, each a circle and a curved foot: an orange one, a faint orange one, an orange one tipped back, and one drawn as a light blue line" width="880"></p>

```xml
<svg class="card" viewBox="0 0 120 120">
  <g fill="#ffb347" transform="rotate(-20 60 60)">
    <circle cx="50" cy="50" r="26"/>
    <path d="M22 74 H84 L96 56 V44 H104 V60 Q100 84 84 86 H22 Z"/>
  </g>
</svg>
```

- **Its [fill](fill-and-stroke.md#colour-a-shape), [stroke](fill-and-stroke.md#colour-a-shape) and
  [font-size](../../css/reference/text/fonts.md#font-size) are inherited** by the shapes inside. A shape can still have its own.
- **[opacity](../../css/reference/images/filters.md#opacity) fades the group as one picture.** In the second snail, you can't see the shell
  through the foot. If each shape had its own `opacity`, you could.
- **[filter](filters.md), [clip-path](clipping-and-masks.md#clippath-cut-to-a-shape) and [mask](clipping-and-masks.md#mask-fade-parts-out)
  change the whole group too.**
- **Groups can go inside groups,** such as a wheel inside a cart. The wheel's turn is added to the cart's move.

**In Java:**

```java
SvgGroup snail = new SvgGroup().addClass("snail");
snail.append(SvgShape.circle(50, 50, 26));
snail.append(SvgShape.path("M22 74 H84 L96 56 V44 H104 V60 Q100 84 84 86 H22 Z"));
drawing.append(snail);
```

---

<a id="the-transform-attribute"></a>
## The transform attribute

Moves, turns or resizes a shape or a group. The dashed line is where the shape was, and the red dot is `0 0` on the
grid. Each line of the grid is `20` units from the next:

<p><img src="../../../images/svg/reference/elements/transform.webp" alt="Six grids, each with an orange sign that points right, and a dashed line where it was. translate moves it right and down, scale makes it bigger and further from the corner, rotate swings it round the corner, rotate with a middle turns it in place, skewX slants it, and the last one flips it" width="880"></p>

```xml
<svg class="card" viewBox="0 0 120 120">
  <g stroke="#ffffff" stroke-opacity="0.12" stroke-width="0.75">
    <path d="M0 0 V120 M0 0 H120"/>
    <path d="M20 0 V120 M0 20 H120"/>
    <path d="M40 0 V120 M0 40 H120"/>
    <path d="M60 0 V120 M0 60 H120"/>
    <path d="M80 0 V120 M0 80 H120"/>
    <path d="M100 0 V120 M0 100 H120"/>
    <path d="M120 0 V120 M0 120 H120"/>
  </g>
  <path fill="none" stroke="#9aa4b5" stroke-width="1.5" stroke-dasharray="4 3" d="M40 30 H56 L70 50 L56 70 H40 Z"/>
  <path fill="#ffb347" fill-opacity="0.85" d="M40 30 H56 L70 50 L56 70 H40 Z" transform="rotate(20 55 50)"/>
  <circle fill="#ff5e5e" cx="0" cy="0" r="4"/>
</svg>
```

| Write | What it does |
|---|---|
| `translate(30 20)` | moves it `30` units right and `20` down |
| `scale(1.5)` | makes it one and a half times as big. `scale(2 1)` only makes it wider |
| `rotate(20)` | turns it `20` degrees clockwise round `0 0`, the grid's top left corner |
| `rotate(20 55 50)` | turns it round the point `55 50`, which is the middle of this sign |
| `skewX(20)`, `skewY(20)` | slants it by `20` degrees |
| `scale(-1 1) translate(-110 0)` | flips it, left to right. `110` is twice the sign's middle, so it lands where it was, but points left |
| `matrix(a b c d e f)` | all of them at once, as six numbers. [Read a matrix](#read-a-matrix) explains each one |

**It resizes and turns from `0 0`,** not from the shape's middle. So a shape far from the corner moves a long way when you
turn it. Give `rotate` the shape's middle, or draw the shape round `0 0` first and `translate` it into place, as
the bats and stars on this page are.

**The order matters.** Each step also moves the grid for the steps after it:

<p><img src="../../../images/svg/reference/elements/transform-order.webp" alt="Two grids. With translate first, the sign is turned, then moved straight to the right. With rotate first, it's moved along a tilted line, so it ends up lower down" width="640"></p>

**In Java,** `transform` takes the same text. For one move or turn, there's a method for each:

```java
sign.transform("rotate(20 55 50)");

bat.moveTo(60, 40).turn(20).resize(1.5f);
```

`moveTo`, `turn` and `resize` keep each other, whichever comes first, so `bat.turn(40)` later leaves the bat where it is. They
turn and resize it round its own `0 0`. If the file already gave it a `transform`, that stays, and these are added to it.

**From CSS,** use [transform](../../css/reference/motion/transforms.md#transform), or [translate, rotate and scale](../../css/reference/motion/transforms.md#translate-rotate-scale).
They need units, such as `20deg` and `30px`. A `transform` in a rule replaces the attribute, and `translate`, `rotate` and
`scale` are added to it. To turn a shape round its own middle in CSS:

```css
.shape {
    transform-box: fill-box;
    transform-origin: center;
    rotate: 20deg;
}
```

### Read a matrix

A `matrix` is six numbers that can hold any mix of the others. Drawing programs often write one, so you may meet it in a file you
didn't make. `matrix(1 0 0 1 0 0)` changes nothing. Here, one number is different in each card:

<p><img src="../../../images/svg/reference/elements/matrix.webp" alt="Six cards with an orange sign over its dashed outline. It gets wider, its level edges slope down, its upright edges lean, it gets taller, it moves right, and it moves down" width="880"></p>

| Number | What it does |
|---|---|
| `a`, the first | makes everything that many times as wide |
| `b` | moves each point down by that much for every unit it is to the right, so level lines slope |
| `c` | moves each point right by that much for every unit it is down, so upright lines lean |
| `d` | makes everything that many times as tall |
| `e` | moves it that many units right |
| `f`, the last | moves it that many units down |

To see where a point goes, put it in these two sums. This is the point `20 10`, with `matrix(1.5 0 0 1.5 10 20)`:

- **across:** `a` × 20 + `c` × 10 + `e`, which is 30 + 0 + 10 = `40`
- **down:** `b` × 20 + `d` × 10 + `f`, which is 0 + 15 + 20 = `35`

So that matrix is the same as `translate(10 20) scale(1.5)`. A turn uses the first four numbers together: `rotate(90)` is
`matrix(0 1 -1 0 0 0)`. When you're writing one yourself, use the names. They're much easier to read, and to change later.

---

## defs

Holds elements that aren't drawn where they're written, because something else uses them: a shape for [use](#use), a
[gradient](gradients-and-patterns.md), a [clip path](clipping-and-masks.md#clippath-cut-to-a-shape) or a [filter](filters.md). It's short for
*definitions*.

This star is in one, and three `use`s draw it. Without `defs`, it's drawn where it's written too, so there are four:

<p><img src="../../../images/svg/reference/elements/defs.webp" alt="Two cards. The one with defs has three yellow stars, and the one without it has a fourth star on the left" width="880"></p>

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <path id="star" fill="#ffd257" d="M36 34 L42 52 L60 52 L46 63 L51 81 L36 70 L21 81 L26 63 L12 52 L30 52 Z"/>
  </defs>
  <use href="#star" x="52"/>
  <use href="#star" x="104"/>
  <use href="#star" x="156"/>
</svg>
```

The elements inside need an `id`, so that others can find them. A gradient, a clip path or a filter is never drawn, wherever it is, but keeping
them in `defs` makes a long drawing easier to read.

---

## use

Draws an element again. `href` is `#` and the `id` of what it copies:

<p><img src="../../../images/svg/reference/elements/use.webp" alt="One star shape five times: gold, light blue, a larger pink one, a tilted green outline, and a faint white one" width="880"></p>

```xml
<svg class="card" viewBox="0 0 380 80">
  <defs>
    <path id="star" d="M0 -20 L6 -7 L20 -6 L9 3 L13 17 L0 9 L-13 17 L-9 3 L-20 -6 L-6 -7 Z"/>
  </defs>
  <use href="#star" x="40" y="40" fill="#ffd257"/>
  <use href="#star" x="110" y="40" fill="#7df9ff"/>
  <use href="#star" fill="#ff7ac6" transform="translate(190 40) scale(1.7)"/>
  <use href="#star" fill="none" stroke="#7ee08a" stroke-width="3" transform="translate(270 40) rotate(20)"/>
  <use href="#star" fill="#ffffff" opacity="0.3" x="340" y="40"/>
</svg>
```

- **[x](shapes.md#x) and [y](shapes.md#y) move the copy** from where the original was drawn. The star is drawn round `0 0`, so its middle lands there.
- **The copy takes the `use`'s colours, if the original has none.** That's why the star in `defs` has no `fill`. If it did,
  every copy would have that colour.
- **Change the original, and every copy changes.**
- **A copy can be of a `g`,** so it can be a whole house or a whole character.
- **To use an element from a file,** write the file's name first: `href="mymod:textures/gui/loot.svg#gem"`.

**CSS sees each copy as a small separate tree.** A rule for `.star` styles the star in every copy. A rule that also needs
something outside the copy, such as `.sky .star`, doesn't. To let the page choose a colour inside, use a
[CSS variable](../../css/core/13-variables.md), which does reach it.

**In Java:**

```java
SvgShape star = SvgShape.path("M0 -20 L6 -7 L20 -6 L9 3 L13 17 L0 9 L-13 17 L-9 3 L-20 -6 L-6 -7 Z").id("star");
drawing.append(new SvgDefs().append(star));

drawing.append(new SvgUse("star").at(40, 40).addClass("gold"));
drawing.append(new SvgUse("star").moveTo(190, 40).resize(1.7f).addClass("pink"));
```

---

## symbol

A drawing inside your drawing, with a grid of its own, that's only drawn by [use](#use). The `use` says how big it is:

<p><img src="../../../images/svg/reference/elements/symbol.webp" alt="The same blue gem at four sizes" width="880"></p>

```xml
<svg class="card" viewBox="0 0 280 100">
  <symbol id="gem" viewBox="0 0 32 32">
    <path d="M9 5 H23 L29 13 L16 29 L3 13 Z" fill="#6ec6ff"/>
    <path d="M9 5 L13 13 L16 29 L3 13 Z M23 5 L19 13 H13 L16 5 Z" fill="#c4e8ff"/>
  </symbol>
  <use href="#gem" x="10" y="60" width="32" height="32"/>
  <use href="#gem" x="60" y="30" width="64" height="64"/>
  <use href="#gem" x="140" y="4" width="92" height="92"/>
  <use href="#gem" x="246" y="50" width="24" height="24"/>
</svg>
```

**In Java:**

```java
SvgSymbol gem = new SvgSymbol().id("gem").viewBox(0, 0, 32, 32);
gem.append(SvgShape.path("M9 5 H23 L29 13 L16 29 L3 13 Z"));
drawing.append(gem);

drawing.append(new SvgUse("gem").at(60, 30).size(64, 64));
```

| | A `g` in `defs` | A `symbol` |
|---|---|---|
| **Its grid** | the drawing's | its own, from its `viewBox` |
| **Its size** | what it was drawn at. Use `scale` to change it | the `use`'s `width` and `height`. With none, the `symbol`'s own, and with neither, the whole drawing |
| **What sticks out** | is drawn | is cut off at its `viewBox` |
| **Good for** | a piece of this drawing | an icon you'll use at several sizes |

One `.svg` file can hold a symbol for each of your icons, and CSS can draw any of them:
[Keep several drawings in one file](files.md#keep-several-drawings-in-one-file).

---

<a id="svg-inside-svg"></a>
## svg inside svg

Makes a window in the drawing, with a grid of its own. What sticks out is cut off, unless it has `overflow="visible"`:

<p><img src="../../../images/svg/reference/elements/nested.webp" alt="Two dark squares with a yellow and an orange circle inside. In the first, the orange circle is cut off at the square's edge. In the second, it sticks out" width="560"></p>

```xml
<svg class="card" viewBox="0 0 120 120">
  <rect fill="#3a2f4a" x="20" y="20" width="80" height="80"/>
  <svg x="20" y="20" width="80" height="80" viewBox="0 0 40 40">
    <circle fill="#ff8a3d" cx="36" cy="20" r="14"/>
    <circle fill="#ffd257" cx="12" cy="20" r="9"/>
  </svg>
</svg>
```

[x](shapes.md#x), [y](shapes.md#y), [width](shapes.md#width-and-height) and [height](shapes.md#width-and-height) place it on the
outer grid, and its `viewBox` sets the inner one. Here, the inner grid is `40` units across, and fills `80` of the outer one's,
so a circle with a radius of `9` is drawn with one of `18`.

**In Java:**

```java
SvgViewport window = new SvgViewport().x(20).y(20).width(80).height(80).viewBox(0, 0, 40, 40);
window.append(SvgShape.circle(36, 20, 14));
drawing.append(window);
```

---

## image

Draws a picture from a file in the drawing. The dashed line is the space it's given. The file is
only `32` pixels wide, so it's blurry at this size until the last one keeps its pixels sharp:

<p><img src="../../../images/svg/reference/elements/image.webp" alt="A potion in four dashed rectangles: whole, filling its rectangle with the edges cut off, stretched, and whole. The first three are blurry, and the last one has sharp, square pixels" width="880"></p>

```xml
<svg class="card" viewBox="0 0 120 120">
  <rect fill="none" stroke="#6b7486" stroke-dasharray="3 3" x="10" y="25" width="100" height="70"/>
  <image href="mymod:textures/gui/healing-potion.png" x="10" y="25" width="100" height="70" image-rendering="pixelated"/>
</svg>
```

| Write | What it does |
|---|---|
| `href` | the file: `mymod:textures/gui/healing-potion.png`, or a [data: address](../../css/reference/values/url.md#data-written-into-the-address) |
| `x`, `y`, `width` and `height` | the space it's given. Without a `width` and `height`, it's as big as the file |
| `preserveAspectRatio` | what to do if the space has another shape. It's [the same as an svg's](files.md#fit-a-file-into-its-element) |
| `image-rendering="pixelated"` | keeps the pixels square and sharp, as [image-rendering](../../css/reference/images/image-values.md#image-rendering) does |

An `.svg` file works too. A picture from a website doesn't. In CSS, its type is written `svg|image`.

**If the picture can't be loaded,** such as when its name is wrong, you'll see a small broken-picture icon instead, as in a
browser. With `preserveAspectRatio="none"`, you'll see nothing.

**In Java:**

```java
SvgImage potion = new SvgImage("mymod:textures/gui/healing-potion.png").at(10, 25, 100, 70);
drawing.append(potion);

potion.href("mymod:textures/gui/empty-bottle.png");        // another file, whenever you like
drawing.image("bottle").href("mymod:textures/gui/empty-bottle.png");      // or one that's in the file, by its id
```

---

## foreignObject

A rectangle in the drawing for ordinary elements, such as a button:

<p><img src="../../../images/svg/reference/java/note.webp" alt="A parchment that says Bring back three wolf fangs, with a Sign it button. The pointer presses it, and a red wax seal lands in the corner" width="640"></p>

You fill it from Java, and [Put buttons and other elements in a drawing](java.md#put-buttons-and-other-elements-in-a-drawing) has
this whole example. Elements written inside it in the SVG aren't read, because on the web they'd be HTML.

---

## style

Holds CSS for the drawing:

<p><img src="../../../images/svg/reference/elements/style.webp" alt="The same torch twice: all black, and with a brown handle and an orange flame" width="560"></p>

```xml
<svg class="card" viewBox="0 0 120 120">
  <style>
    .wood { fill: #8a5a2b; }
    .fire { fill: #ff8a3d; }
    .heart { fill: #ffe08a; }
  </style>
  <path class="wood" d="M56 60 H64 V112 H56 Z"/>
  <path class="wood" d="M44 58 H76 L70 70 H50 Z"/>
  <path class="fire" d="M60 58 C40 58 44 36 60 12 C76 36 80 58 60 58 Z"/>
  <path class="heart" d="M60 58 C50 58 52 44 60 32 C68 44 70 58 60 58 Z"/>
</svg>
```

- **In a file,** it only changes that file.
- **In an [SvgElement](java.md),** it's a stylesheet for **your whole app** while the drawing is on the page, as on the web. So
  `.fire` there would change every element with that class. It's usually better to put the CSS in your app's stylesheet instead.
- **Inside the CSS, write `text` for a `text` in the drawing.** It doesn't need the `svg|` that your app's stylesheet needs,
  and it never changes your app's own text.
- **If the CSS has `<` or `&` in it,** put it between `<![CDATA[` and `]]>`, or the SVG can't be read.

---

## view

Names a part of the drawing, so you can show only that part:

<p><img src="../../../images/svg/reference/elements/view.webp" alt="Three cards: a whole valley at night, a close view of its tower, and a close view of its tent and fire" width="880"></p>

`valley.svg` starts like this:

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 240 120" width="240" height="120">
  <view id="tower" viewBox="104 20 136 68"/>
  <view id="camp" viewBox="6 66 100 50"/>
  <rect width="240" height="120" fill="#2b2a5e"/>
</svg>
```

Its other shapes come after the sky's `rect`. Put `#` and the view's id after the file's name:

```css
.card {
    width: 240px;
    height: 120px;
    background: url("mymod:textures/gui/valley.svg#tower");
}
```

In Java, `drawing.showView("tower")` does the same to a drawing on the page, and `drawing.showView(null)` shows all of it again. It
changes at once. To glide to a part of a drawing instead, use [zoomTo](java.md#show-a-part-of-a-drawing).

---

## switch

Draws only the first element inside it that suits the player. Elements can say who they're for with `systemLanguage`, and one
without it suits everyone. Here, *Hello* is for English, and the star is for anyone else. In a `g`, everything that suits
the player is drawn, so the star's on top of the word:

<p><img src="../../../images/svg/reference/elements/switch.webp" alt="Two cards. The one with switch says Hello. The one with g says Hello too, with a pink star covering the middle of the word" width="880"></p>

```xml
<svg class="card" viewBox="0 0 240 120">
  <switch fill="#ffe9b0" font-size="40" font-weight="bold" text-anchor="middle">
    <text systemLanguage="fr" x="120" y="74">Bonjour</text>
    <text systemLanguage="en" x="120" y="74">Hello</text>
    <path fill="#ff5e8a" d="M120 34 L126 52 L144 52 L130 63 L135 81 L120 70 L105 81 L110 63 L96 52 L114 52 Z"/>
  </switch>
</svg>
```

**At the moment, CrystalGUI takes every player's language to be American English,** `en-US`, whatever they chose in Minecraft. So
this always says *Hello*. To translate a drawing's words, set them from Java. You'll mostly meet `switch` in files from
drawing programs, whose last element is the one that works everywhere.
