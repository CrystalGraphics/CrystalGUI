---
title: SVG cheat sheet
description: The same shape, colour, move or animation written in the SVG file, in CSS and in Java, side by side.
sidebar_position: 12
kind: reference
---

# SVG cheat sheet

<!-- remake: python tools/studio/studio.py take svg/reference/cheat-sheet -->

Most of what you do to a drawing can be written in three places: **in the file**, **in your stylesheet**, or **in Java**. This page
shows them side by side. Each label here is the same thing in the file, then in CSS:

<p><img src="../../../images/svg/reference/cheat-sheet/both-ways.webp" alt="Four cards, each labelled with an attribute and the CSS that does the same: a gold coin with a radius of 40, a dashed zigzag, an arrow turned 20 degrees, and a potion filled with a gradient" width="880"></p>

All three of these draw the coin in the first card:

```xml
<circle cx="60" cy="60" r="40" fill="gold"/>
```

```css
.coin {
    cx: 60px;
    cy: 60px;
    r: 40px;
    fill: gold;
}
```

```java
SvgShape coin = SvgShape.circle(60, 60, 40).addClass("coin");      // its CSS makes it gold
```

**Which one should you use?** Write what never changes in the file. Write colours, lines and anything that reacts to the mouse in CSS.
Use Java for what depends on your app's numbers. If two of them set the same thing, CSS wins, except over a `style="…"` in the file.

In the Java on this page, `drawing` is your [SvgElement](java.md). A dash (–) means it can't be written there.

| Looking for | Go to |
|---|---|
| putting a drawing on your page | [Show a drawing](#show-a-drawing) |
| circles, rectangles, lines and paths | [Shapes](#shapes) |
| colours, line thickness and dashes | [Colours and lines](#colours-and-lines) |
| moving, turning, grouping and copying | [Move and repeat](#move-and-repeat) |
| gradients, cutting, fading and blurring | [Gradients and effects](#gradients-and-effects) |
| words | [Text](#text) |
| something that moves by itself | [Animations](#animations) |
| clicks, dragging and the pointer | [Players](#players) |
| a name that's different in CSS | [Names that change](#names-that-change) |

---

## Show a drawing

| To | Write |
|---|---|
| use a file as a picture, in CSS | `background: url("mymod:textures/gui/potion.svg")` |
| use an icon, in CSS | `overlay: icon("mymod:potion")` |
| put a file on the page, so CSS and Java can reach its shapes | `new SvgElement("mymod:textures/gui/potion.svg")` |
| start an empty drawing in Java | `new SvgElement().viewBox(0, 0, 120, 120)` |
| add a shape to it | `drawing.append(coin)` |
| get a shape by its `id` | `drawing.shape("coin")`, and `drawing.text("name")` for a `text` |

---

## Shapes

<p><img src="../../../images/svg/reference/cheat-sheet/shapes.webp" alt="Eight cards, each with one blue shape and the code that draws it: a circle, an oval, a rectangle, a rectangle with round corners, a line, a zigzag, a triangle and a wave" width="880"></p>

| Shape | In the file | In Java |
|---|---|---|
| circle | `<circle cx="60" cy="60" r="40"/>` | `SvgShape.circle(60, 60, 40)` |
| oval | `<ellipse cx="60" cy="60" rx="50" ry="28"/>` | `SvgShape.ellipse(60, 60, 50, 28)` |
| rectangle | `<rect x="15" y="30" width="90" height="60"/>` | `SvgShape.rect(15, 30, 90, 60)` |
| round corners | `<rect … rx="16"/>` | `SvgShape.rect(15, 30, 90, 60).corners(16, 16)` |
| line | `<line x1="20" y1="95" x2="100" y2="25"/>` | `SvgShape.line(20, 95, 100, 25)` |
| joined lines | `<polyline points="15,90 45,35 75,85 105,30"/>` | `SvgShape.polyline(15, 90, 45, 35, 75, 85, 105, 30)` |
| closed shape | `<polygon points="60,20 105,95 15,95"/>` | `SvgShape.polygon(60, 20, 105, 95, 15, 95)` |
| any outline | `<path d="M15 70 Q37 20 60 70 T105 70"/>` | `SvgShape.path("M15 70 Q37 20 60 70 T105 70")` |

**To change one afterwards:**

| To change | In CSS | In Java |
|---|---|---|
| where a circle is | `cx: 80px; cy: 40px;` | `coin.cx(80).cy(40)` |
| how big a circle is | `r: 20px;` | `coin.r(20)` |
| where a rectangle is | `x: 20px; y: 10px;` | `bar.x(20).y(10)` |
| how big a rectangle is | `width: 50px; height: 12px;` | `bar.width(50).height(12)` |
| a path's outline | `d: path("M15 70 L60 20");` | `wave.d("M15 70 L60 20")` |
| where a `line` ends | – | `line.x2(60).y2(25)` |
| the corners of a `polyline` or a `polygon` | – | `zigzag.points(15, 90, 45, 35)` |

**The letters in a path:**

| Letter | What it does | In Java |
|---|---|---|
| `M x y` | moves the pen without drawing | `p.move(x, y)` |
| `L x y` | draws a straight line there | `p.line(x, y)` |
| `H x`, `V y` | draws a level line, or an upright one | `p.line(x, y)` |
| `Q x1 y1 x y` | curves there, pulled towards the first point | `p.quad(x1, y1, x, y)` |
| `C x1 y1 x2 y2 x y` | curves there, pulled towards two points | `p.curve(x1, y1, x2, y2, x, y)` |
| `A rx ry 0 far way x y` | follows the edge of an oval. `far` and `way` are `0` or `1` | `p.arc(rx, ry, far, way, x, y)`, with `true` or `false` |
| `Z` | goes back to the start | `p.close()` |

In Java, they go in `SvgShape.path(p -> p.move(15, 70).line(60, 20))`. A small letter in the file, such as `l`, counts from where the pen
is. [The commands](shapes.md#the-commands) shows each one.

---

## Colours and lines

<p><img src="../../../images/svg/reference/cheat-sheet/lines.webp" alt="Eight cards with a zigzag or a ring, each with its CSS: a fill, a stroke, a thick stroke, round ends, round corners, dashes, a see-through fill and a ring with a hole" width="880"></p>

| To set | In the file | In CSS |
|---|---|---|
| the inside | `fill="gold"` | `fill: gold;` |
| the line round it | `stroke="gold"` | `stroke: gold;` |
| how thick the line is | `stroke-width="8"` | `stroke-width: 8px;` |
| round ends | `stroke-linecap="round"` | `stroke-linecap: round;` |
| round corners | `stroke-linejoin="round"` | `stroke-linejoin: round;` |
| dashes | `stroke-dasharray="14 8"` | `stroke-dasharray: 14px 8px;` |
| how solid the inside is | `fill-opacity="0.3"` | `fill-opacity: 0.3;` |
| holes where outlines overlap | `fill-rule="evenodd"` | `fill-rule: evenodd;` |
| how solid all of it is | `opacity="0.5"` | `opacity: 0.5;` |

**In Java,** give the shape a class, and let your CSS choose the colour: `coin.addClass("lit")`, and `coin.removeClass("lit")` to go
back. If Java has to work the colour out, `coin.inlineStyle("fill: #ffd257")` works too.

---

## Move and repeat

<p><img src="../../../images/svg/reference/cheat-sheet/moves.webp" alt="Six cards with an orange arrow and a dashed outline where it started: moved, turned, made bigger, moved and turned, flipped, and drawn three times with use" width="880"></p>

| To | In the file | In CSS | In Java |
|---|---|---|---|
| move it | `transform="translate(30 20)"` | `translate: 30px 20px;` | `arrow.moveTo(30, 20)` |
| turn it round `0 0` | `transform="rotate(20)"` | `rotate: 20deg;` | `arrow.turn(20)` |
| turn it round another point | `transform="rotate(20 60 60)"` | `rotate: 20deg; transform-origin: 60px 60px;` | `arrow.transform("rotate(20 60 60)")` |
| turn it round its own middle | – | `rotate: 20deg; transform-box: fill-box; transform-origin: center;` | – |
| resize it | `transform="scale(1.5)"` | `scale: 1.5;` | `arrow.resize(1.5f)` |
| keep shapes together | `<g>…</g>` | – | `new SvgGroup().append(a).append(b)` |
| draw one again | `<use href="#arrow" x="40"/>` | – | `new SvgUse("arrow").at(40, 0)` |

---

## Gradients and effects

These all work the same way: **draw it in `defs` with an `id`, then name it.**

<p><img src="../../../images/svg/reference/cheat-sheet/effects.webp" alt="Six cards with a potion bottle or a star, each using something from defs: a gradient that goes down, a gradient that goes outwards, a pattern of dots, a clip path, a mask and a glow" width="880"></p>

| To | Draw it in `defs` as | Use it in the file | Use it in CSS |
|---|---|---|---|
| blend colours along a line | `<linearGradient id="brew">` | `fill="url(#brew)"` | `fill: url(#brew);` |
| blend colours outwards | `<radialGradient id="ball">` | `fill="url(#ball)"` | `fill: url(#ball);` |
| fill with a small drawing that repeats | `<pattern id="dots">` | `fill="url(#dots)"` | `fill: url(#dots);` |
| cut to a shape | `<clipPath id="star">` | `clip-path="url(#star)"` | `clip-path: url(#star);` |
| fade parts out | `<mask id="fade">` | `mask="url(#fade)"` | `mask: url(#fade);` |
| blur, glow or light it | `<filter id="glow">` | `filter="url(#glow)"` | `filter: url(#glow);` |
| put an arrowhead on a line | `<marker id="arrow">` | `marker-end="url(#arrow)"` | `marker-end: url(#arrow);` |

**In Java,** each has a class: `SvgGradient.linear()`, `SvgGradient.radial()`, `SvgPattern`, `SvgClipPath`, `SvgMask`, `SvgFilter` and
`SvgMarker`. Give it an id, and append it to the drawing:

```java
drawing.append(SvgGradient.linear().id("brew").line(0, 0, 0, 1).stop(0, 0xFFFFD257).stop(1, 0xFFB04FD6));
```

---

## Text

<p><img src="../../../images/svg/reference/cheat-sheet/text.webp" alt="Four cards with the word Paw beside a dashed line: starting at it, centred on it, ending at it, and centred on it both ways" width="880"></p>

| To | In the file | In CSS | In Java |
|---|---|---|---|
| write a word | `<text x="60" y="70">Paw</text>` | – | `SvgText.text("Paw").at(60, 70)` |
| change the word | – | – | `drawing.text("name").content("Claw")` |
| set its size | `font-size="24"` | `font-size: 24px;` | `name.addClass("big")` |
| set its colour | `fill="gold"` | `fill: gold;` | `name.addClass("gold")` |
| centre it on `x` | `text-anchor="middle"` | `text-anchor: middle;` | – |
| centre it on `y` | `dominant-baseline="central"` | `dominant-baseline: central;` | – |
| follow a curve | `<textPath href="#hill">Paw</textPath>` | – | `SvgText.onPath("Paw", "hill")` |

**In your stylesheet, a drawing's text is `svg|text`,** so a rule for it starts `svg|text {`. In a `<style>` inside the drawing, it starts `text {`.

---

## Animations

| To | In the file | In CSS |
|---|---|---|
| change smoothly when something else changes | – | `transition: fill 0.3s;` |
| change one value over time | `<animate attributeName="r" values="14;52" dur="2s"/>` | `animation: grow 2s;`, with `@keyframes` |
| move, turn or resize it over time | `<animateTransform attributeName="transform" type="rotate" …/>` | the same, with `rotate` in the `@keyframes` |
| follow a path | `<animateMotion path="M20 60 H200" dur="4s"/>` | `offset-path: path("M20 60 H200");` |
| never stop | `repeatCount="indefinite"` | `infinite` |
| keep the last value | `fill="freeze"` | `forwards` |

| From Java | Write |
|---|---|
| start one, by its `id` | `drawing.play("open")` |
| do something when it ends | `drawing.animation("open").onEnd(() -> …)` |
| stop all of them, and carry on | `drawing.pauseAnimations()` and `drawing.unpauseAnimations()` |

---

## Players

| When a player | In CSS | In Java |
|---|---|---|
| points at a shape | `#wood:hover { … }` | `drawing.onHover("wood", () -> …, () -> …)` |
| holds the mouse button on it | `#wood:active { … }` | – |
| clicks it | – | `drawing.onClick("wood", () -> …)` |
| drags it | – | `drawing.onDrag("wood", (x, y) -> …)` |
| moves the pointer over the drawing | – | `drawing.onMove((x, y) -> …)` |
| turns the wheel, or drags the drawing | – | `drawing.playersCanZoom(true)` |

[SVG interaction](interaction.md) shows each of them.

---

## Names that change

Some names are written differently in a stylesheet:

| In the file | In CSS |
|---|---|
| `pathLength="100"` | `path-length: 100;` |
| `<linearGradient>`, `<clipPath>` and every other element with capitals | `lineargradient`, `clippath`: all in lowercase |
| `<text>`, `<tspan>` and `<image>` | `svg\|text`, `svg\|tspan` and `svg\|image` |
| `r="40"` | `r: 40px;`. A length in CSS needs its unit. Only a stroke's width, dashes and offset can leave it out |
| `transform="rotate(20)"` | `rotate: 20deg;`. An angle in CSS needs `deg` |
| `fill="url(#brew) gold"`, with a second colour in case `brew` is missing | `fill: url(#brew), gold;`, with a comma |

**These only work in the file or from Java,** because CSS has no property for them: `viewBox`, `preserveAspectRatio`, `points`, `href`,
a `line`'s `x1` to `y2`, a gradient's numbers, and everything on a filter's steps except their colours.
