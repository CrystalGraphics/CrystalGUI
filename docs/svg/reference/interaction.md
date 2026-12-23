---
title: SVG interaction
description: How to make each shape in a drawing answer to the pointer and the keyboard, with hover styles, clicks, dragging, tooltips and links.
sidebar_position: 9
kind: reference
---

# SVG interaction

<!-- remake: python tools/studio/studio.py take svg/reference/interaction -->

Each shape in a drawing knows when players point at it, just as a button does, **and it knows its real outline**. So one
drawing can hold a map with places to click, a weapon wheel, or a skill tree:

<p><img src="../../../images/svg/reference/interaction/made.webp" alt="Four drawings with the pointer moving across them: a map whose three lands turn yellow one at a time, a wheel whose slices light up, a skill tree whose gems light up, and blue crystals that glow" width="880"></p>

**This is for a drawing you put on the page as an [SvgElement](java.md).** A drawing in an [svg file](files.md) is a picture,
so its shapes can't be pointed at.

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

**A map**

```xml
<svg class="card" viewBox="0 0 240 120">
  <rect fill="#1d3557" width="240" height="120"/>
  <g class="lands">
    <path d="M24 40 L60 18 L96 26 L104 58 L92 92 L52 104 L22 78 Z"/>
    <path d="M96 26 L128 12 L146 34 L140 78 L116 100 L92 92 L104 58 Z"/>
    <path d="M146 34 L186 20 L218 48 L208 88 L164 106 L140 78 Z"/>
  </g>
</svg>
```

```css
.lands path {
    fill: #3f7a5a;
    stroke: #1d3557;
    stroke-width: 3px;
    transition: fill 0.2s;
}

.lands path:hover {
    fill: #ffd257;
}
```

**A weapon wheel**

```xml
<svg class="card" viewBox="0 0 240 120">
  <g class="wheel">
    <path d="M103.7 74.7 L79.9 96.1 A54 54 0 0 1 79.9 23.9 L103.7 45.3 A22 22 0 0 0 103.7 74.7 Z"/>
    <path d="M105.3 43.7 L83.9 19.9 A54 54 0 0 1 156.1 19.9 L134.7 43.7 A22 22 0 0 0 105.3 43.7 Z"/>
    <path d="M136.3 45.3 L160.1 23.9 A54 54 0 0 1 160.1 96.1 L136.3 74.7 A22 22 0 0 0 136.3 45.3 Z"/>
    <path d="M134.7 76.3 L156.1 100.1 A54 54 0 0 1 83.9 100.1 L105.3 76.3 A22 22 0 0 0 134.7 76.3 Z"/>
    <circle cx="120" cy="60" r="17"/>
  </g>
</svg>
```

```css
.wheel path, .wheel circle {
    fill: #2f3b52;
    stroke: #6ec6ff;
    stroke-width: 2px;
    transform-box: fill-box;
    transform-origin: center;
    transition: fill 0.2s, scale 0.2s;
}

.wheel path:hover, .wheel circle:hover {
    fill: #6ec6ff;
    scale: 1.08;
}
```

**A skill tree**

```xml
<svg class="card" viewBox="0 0 240 120">
  <path stroke="#4b5563" stroke-width="5" d="M78 61 L120 61 L162 61 M120 61 L120 100 M78 61 L78 22"/>
  <g class="skills">
    <path d="M78 41 L98 61 L78 81 L58 61 Z"/><path d="M120 41 L140 61 L120 81 L100 61 Z"/><path d="M162 41 L182 61 L162 81 L142 61 Z"/>
    <circle cx="120" cy="103" r="9"/><circle cx="78" cy="18" r="9"/>
  </g>
</svg>
```

```css
.skills * {
    fill: #3a2a55;
    stroke: #b04fd6;
    stroke-width: 3px;
    transition: fill 0.2s, stroke 0.2s;
}

.skills *:hover {
    fill: #e08cff;
    stroke: white;
}
```

**Singing crystals**

```xml
<svg class="card" viewBox="0 0 240 120">
  <g class="crystals">
    <path d="M56 104 V58 L66 40 L76 58 V104 Z"/><path d="M80 104 V44 L91 22 L102 44 V104 Z"/>
    <path d="M106 104 V34 L120 8 L134 34 V104 Z"/>
    <path d="M138 104 V44 L149 22 L160 44 V104 Z"/><path d="M164 104 V58 L174 40 L184 58 V104 Z"/>
  </g>
  <path fill="#3a3f4b" d="M36 104 H204 L192 116 H48 Z"/>
</svg>
```

```css
.crystals path {
    fill: #2f7d8a;
    filter: drop-shadow(0 0 0px #7df9ff);
    transition: fill 0.25s, filter 0.25s;
}

.crystals path:hover {
    fill: #c8fbff;
    filter: drop-shadow(0 0 8px #7df9ff);
}
```

</details>

| To | Where it is |
|---|---|
| light a shape up while the pointer is on it | [Change a shape when players point at it](#change-a-shape-when-players-point-at-it) |
| run some Java when it's clicked | [Do something when players click a shape](#do-something-when-players-click-a-shape) |
| know where the pointer is, such as on a chart | [Follow the pointer](#follow-the-pointer) |
| let players move a shape | [Let players drag a shape](#let-players-drag-a-shape) |
| make a ring's empty middle count, or a thin line easier to hit | [Choose which part of a shape counts](#pointer-events-on-a-shape) |
| show a tooltip | [title](#title-show-a-tooltip) |
| make a link | [a](#a-make-a-link) |
| let players reach a shape with the keyboard | [tabindex](#tabindex-reach-a-shape-with-the-keyboard) |
| let players select words, or stop them | [Let players select text](#let-players-select-text) |

---

## Change a shape when players point at it

[States](../../css/core/08-states.md) work on shapes as they do on any element. `:hover` is while the pointer's on it, and
`:active` is while the mouse button's held down on it. Here's a land with a name on it:

<p><img src="../../../images/svg/reference/interaction/hover.webp" alt="Two maps with a green land called Whispering Wood. The pointer moves onto each one and presses. On the first, the land turns yellow, then orange while it is pressed. On the second, the pointer is a hand and only the name turns yellow" width="880"></p>

```css
.land path:hover {
    fill: #ffd257;
}

.land path:active {
    fill: #ff8a3d;
}
```

<details>
<summary>The SVG and the rest of the CSS in these pictures</summary>

```xml
<svg class="card" viewBox="0 0 240 120">
  <rect fill="#1d3557" width="240" height="120"/>
  <g class="land">
    <path d="M40 40 L96 14 L168 20 L206 56 L186 98 L104 108 L48 84 Z"/>
    <text class="name" x="120" y="68" text-anchor="middle">Whispering Wood</text>
  </g>
</svg>
```

```css
.land path {
    fill: #3f7a5a;
    transition: fill 0.2s;
}

.name {
    fill: white;
    font-size: 14px;
    font-weight: bold;
    transition: fill 0.2s;
}
```

The second picture has these rules instead of the two above:

```css
.land {
    cursor: pointer;
}

.land:hover .name {
    fill: #ffd257;
}
```

</details>

- **A `g` is hovered when any shape in it is,** so in the second picture, `.land:hover .name` changes the land's name when
  players point anywhere on that land.
- **[cursor](../../css/reference/values/cursors.md) works too.** The second land has `cursor: pointer`, which shows players that
  they can click.
- **A copy made with [use](elements.md#use) answers as a whole.** Give the hover style to the `use` itself, because
  the shapes in the copy don't know that they're being pointed at.

---

## Do something when players click a shape

Give the shape an `id`, then say in Java what a click on it does. Here, clicking a land writes its name under the map:

<p><img src="../../../images/svg/reference/interaction/click-land.webp" alt="A window called Map with a green land and a brown one, and the words Choose a land. The pointer clicks the green one, and the words change to The Whispering Wood. Then it clicks the brown one, and they change to The Copper Hills" width="640"></p>

```java
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class MapPage extends UIElement {

    private final UIText chosen = new UIText("Choose a land");

    public MapPage() {
        addClass("map-page");

        SvgElement map = SvgElement.parse(
                "<svg class=\"map\" viewBox=\"0 0 240 120\">"
                + "<path id=\"wood\" fill=\"#3f7a5a\" d=\"M20 40 L60 18 L108 28 L112 80 L60 104 L22 78 Z\"/>"
                + "<path id=\"hills\" fill=\"#9a7b4f\" d=\"M136 34 L186 20 L222 48 L212 88 L160 106 L132 78 Z\"/>"
                + "</svg>");
        map.onClick("wood", () -> chosen.setText("The Whispering Wood"));
        map.onClick("hills", () -> chosen.setText("The Copper Hills"));

        append(map, chosen);
    }
}
```

<details>
<summary>The CSS in this picture</summary>

```css
.map-page {
    width: 100%;
    height: 100%;
    align-items: center;
    justify-content: center;
    gap: 16px;
    background: #1b2434;
}

.map-page > text {
    font-size: 18px;
}

.map {
    width: 320px;
}

.map path {
    cursor: pointer;
    transition: fill 0.2s;
}

.map path:hover {
    fill: #ffd257;
}
```

</details>

`onClick("wood", …)` means *"when somebody clicks the shape whose id is `wood`, do this"*.

- **It works on a `g` too.** Clicking any shape in the group counts, so a land with a name on it can be one group.
- **It counts as a click** when the left mouse button goes down and comes up on the same shape, as it does for a `Button`.
- **If the id is spelled wrong,** the log says `onClick("wod"): nothing in the drawing has that id`. <!-- wrong -->
- **To know where they clicked,** ask for two numbers: `map.onClick("wood", (x, y) -> …)`. They're in the drawing's units.
- **To do something when the pointer reaches a shape, and when it leaves,** use
  `map.onHover("wood", () -> …, () -> …)`. If only its looks change, `:hover` is enough.
- **For a shape you made in Java,** give it the shape instead of an id: `picture.onClick(dot, () -> …)`. `onHover` and `onDrag` take one too.

**An animation in the drawing can wait for a click** with no Java at all:
[Choose when it starts and stops](animation.md#choose-when-it-starts-and-stops).

---

## Follow the pointer

`onMove` tells you where the pointer is each time it moves over the drawing. This chart shows the temperature at the hour that's
pointed at:

<p><img src="../../../images/svg/reference/interaction/forecast.webp" alt="A window called Today with an orange line that rises and falls. As the pointer crosses the chart, a white dot slides along the line, and the words below say the hour and its temperature" width="640"></p>

```java
import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class ForecastPage extends UIElement {

    private final int[] degrees = {8, 9, 11, 14, 17, 20, 22, 23, 22, 19, 16, 13, 10};      // every hour from 6:00

    private final SvgShape line = SvgShape.path("");
    private final SvgShape dot = SvgShape.circle(0, 0, 6);
    private final UIText reading = new UIText("Point at the line");

    public ForecastPage() {
        addClass("forecast-page");
        line.addClass("temperature");
        dot.addClass("dot");
        line.d(p -> {
            p.move(0, height(0));
            for (int hour = 1; hour < degrees.length; hour++) p.line(hour * 20, height(hour));
        });

        SvgElement chart = new SvgElement().viewBox(0, 0, 240, 120);
        chart.addClass("chart");
        chart.append(line).append(dot);
        chart.onMove((x, y) -> read(Math.round(x / 20)));      // the hours are 20 units apart

        append(chart, reading);
    }

    private void read(int hour) {
        int h = Math.max(0, Math.min(degrees.length - 1, hour));
        dot.moveTo(h * 20, height(h));
        reading.setText((6 + h) + ":00, " + degrees[h] + " degrees");
    }

    private float height(int hour) {
        return 120 - degrees[hour] * 4;
    }
}
```

<details>
<summary>The CSS in this picture</summary>

```css
.forecast-page {
    width: 100%;
    height: 100%;
    align-items: center;
    justify-content: center;
    gap: 16px;
    background: #1b1f2a;
}

.forecast-page > text {
    font-size: 18px;
}

.chart {
    width: 340px;
    background: #12151d;
}

.temperature {
    fill: none;
    stroke: #ffb347;
    stroke-width: 4px;
    stroke-linejoin: round;
}

.dot {
    fill: white;
    opacity: 0;
}

.chart:hover .dot {
    opacity: 1;
}
```

</details>

**`x` and `y` are in the drawing's units,** the same ones its shapes are drawn with. The hours are `20` units apart, so `x / 20` is
which hour it is. That stays true if the chart is drawn bigger, or if it's [zoomed](java.md#show-a-part-of-a-drawing).

---

## Let players drag a shape

`onDrag` tells you where the pointer is while it's holding a shape. **Moving the shape is up to you,** so you decide how far it can go.
Dragging this dot bends the line:

<p><img src="../../../images/svg/reference/interaction/curve.webp" alt="A window called Speed curve with a blue curve and a yellow dot. The pointer takes the dot and drags it, and the curve bends to follow it" width="640"></p>

```java
import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;

public final class CurvePage extends UIElement {

    private final SvgShape arms = SvgShape.path("");
    private final SvgShape curve = SvgShape.path("");
    private final SvgShape handle = SvgShape.circle(0, 0, 9);

    public CurvePage() {
        addClass("curve-page");
        arms.addClass("arms");
        curve.addClass("curve");
        handle.addClass("handle");

        SvgElement graph = new SvgElement().viewBox(0, 0, 240, 160);
        graph.addClass("graph");
        graph.append(arms).append(curve).append(handle);
        graph.onDrag(handle, this::bend);                    // each time the handle's dragged somewhere

        append(graph);
        bend(60, 50);
    }

    private void bend(float x, float y) {
        float hx = Math.max(10, Math.min(230, x));           // no further than the graph's edges
        float hy = Math.max(10, Math.min(150, y));
        handle.moveTo(hx, hy);
        arms.d(p -> p.move(20, 140).line(hx, hy).line(220, 20));
        curve.d(p -> p.move(20, 140).quad(hx, hy, 220, 20));
    }
}
```

<details>
<summary>The CSS in this picture</summary>

```css
.curve-page {
    width: 100%;
    height: 100%;
    align-items: center;
    justify-content: center;
    background: #1b1f2a;
}

.graph {
    width: 360px;
    background: #12151d;
}

.arms {
    fill: none;
    stroke: #4b5563;
    stroke-width: 1.5px;
    stroke-dasharray: 4px 3px;
}

.curve {
    fill: none;
    stroke: #6ec6ff;
    stroke-width: 4px;
    stroke-linecap: round;
}

.handle {
    fill: #ffd257;
    cursor: grab;
}

.handle:hover {
    fill: white;
}
```

</details>

- **Draw the shape round `0 0`,** as this circle is, so that `moveTo(x, y)` puts its middle under the pointer.
- **It keeps hearing the pointer outside the drawing too,** until the button's let go. That's why `bend` stops at the edges.
- **To know when they let go,** add something to run: `graph.onDrag(handle, this::bend, () -> save())`. `save` is a method of yours.
- **Pressing without moving is still a click.**

---

<a id="pointer-events-on-a-shape"></a>
## Choose which part of a shape counts

Normally, only what's painted counts. This ring has no fill, so its middle isn't part of it, and the pointer goes
through to whatever's behind. [pointer-events](../../css/reference/player-interaction.md#pointer-events) changes that. The
ring turns yellow when it's pointed at:

<p><img src="../../../images/svg/reference/interaction/hit-area.webp" alt="Four blue rings, with the pointer moving onto the line, then into the middle, then to a corner outside. The first is yellow only on its line, the second only inside it, the third everywhere, and the fourth never" width="880"></p>

```xml
<svg class="card" viewBox="0 0 120 120">
  <circle class="ring" cx="60" cy="60" r="42"/>
</svg>
```

```css
.ring {
    fill: none;
    stroke: #6ec6ff;
    stroke-width: 12px;
    pointer-events: fill;
}

.ring:hover {
    stroke: #ffd257;
}
```

| Value | Where the shape counts |
|---|---|
| `auto` or `visiblepainted` | where its fill or its line is painted, while it's visible |
| `visiblefill` | everywhere inside it, even with no fill, while it's visible |
| `visiblestroke` | on its line, even if the line has no colour, while it's visible |
| `visible` | inside it and on its line, painted or not, while it's visible |
| `painted`, `fill`, `stroke` and `all` | the same as the four above, even if it has `visibility: hidden` |
| `bounding-box` | the smallest rectangle round it, corners too |
| `none` | nowhere |

- **A thin line is hard to hit.** Draw a second, thicker one on top with `stroke: transparent` and
  `pointer-events: stroke`, and players only have to come close.
- **A [clip path](clipping-and-masks.md#clippath-cut-to-a-shape) cuts off this area too.** A mask and a filter don't.
- **Text counts in a rectangle round each letter,** not only on the letter itself.
- **For decorations on top,** such as a frame, use `none`. Otherwise, they're in the way of the shapes behind.

---

## title: show a tooltip

Put a `title` first inside a shape or a `g`, and its words appear when players point there:

<p><img src="../../../images/svg/reference/interaction/tooltip.webp" alt="A map with a green land and a brown one. The pointer stops on the green one, and a tooltip says The Whispering Wood. Then it stops on the brown one, and it says The Copper Hills" width="800"></p>

```xml
<svg class="card" viewBox="0 0 240 120">
  <rect fill="#1d3557" width="240" height="120"/>
  <path fill="#3f7a5a" d="M20 40 L60 18 L108 28 L112 80 L60 104 L22 78 Z">
    <title>The Whispering Wood</title>
  </path>
  <path fill="#9a7b4f" d="M136 34 L186 20 L222 48 L212 88 L160 106 L132 78 Z">
    <title>The Copper Hills</title>
  </path>
</svg>
```

**It stays under the pointer as they move.** It's CrystalGUI's ordinary [tooltip](../../css/reference/motion/tooltips.md), so your theme styles it. If a shape has none, it
shows the one from the closest `g` around it, or the `svg`'s own.

---

## a: make a link

An `a` round some shapes makes them a link. **You decide what a link does,** because a UI has no web pages to go to. This
signpost has two:

<p><img src="../../../images/svg/reference/interaction/link.webp" alt="A window called Signpost with two wooden arrows on a post, and the words Where to? The pointer clicks the left arrow, and the words change to You chose wood. Then it clicks the right one, and they change to You chose hills" width="640"></p>

```java
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class SignPage extends UIElement {

    public SignPage() {
        addClass("sign-page");
        UIText place = new UIText("Where to?");

        SvgElement sign = SvgElement.parse(
                "<svg class=\"sign\" viewBox=\"0 0 240 120\">"
                + "<path fill=\"#5c3b22\" d=\"M115 12 H125 V120 H115 Z\"/>"
                + "<a href=\"wood\"><path fill=\"#8a5a2b\" d=\"M128 24 H40 L20 40 L40 56 H128 Z\"/></a>"
                + "<a href=\"hills\"><path fill=\"#a86f38\" d=\"M112 62 H200 L220 78 L200 94 H112 Z\"/></a>"
                + "</svg>");
        sign.onLink(href -> place.setText("You chose " + href));

        append(sign, place);
    }
}
```

```css
.sign-page {
    width: 100%;
    height: 100%;
    align-items: center;
    justify-content: center;
    gap: 16px;
    background: #1b2434;
}

.sign-page > text {
    font-size: 18px;
}

.sign {
    width: 320px;
}

.sign a:hover path {
    fill: #ffd257;
}
```

`onLink` hears every link in the drawing, and gets whatever its `href` says. Without it, a link does nothing. An `a` can be
styled like a [g](elements.md#g), so `.sign a:hover path` lights up an arrow while it's pointed at.

---

## tabindex: reach a shape with the keyboard

`tabindex="0"` lets players move to a shape with Tab. It then has a ring round it, and `:focus-visible` is on:

<p><img src="../../../images/svg/reference/interaction/focus.webp" alt="Three purple gems. One after another, each turns light purple with a ring round it, as Tab is pressed" width="800"></p>

```xml
<svg class="card" viewBox="0 0 240 120">
  <g class="gems">
    <circle tabindex="0" cx="60" cy="60" r="20"/>
    <circle tabindex="0" cx="120" cy="60" r="20"/>
    <circle tabindex="0" cx="180" cy="60" r="20"/>
  </g>
</svg>
```

```css
.gems circle:focus-visible {
    fill: #e08cff;
}
```

- **The ring is the shape's [outline](../../css/reference/borders/outlines.md#outline).** `outline: 3px solid gold` makes it thicker and gold, and `outline: none`
  takes it away, such as when your own `:focus-visible` already shows it.
- **`tabindex="-1"`** gives a shape focus when it's clicked, but Tab doesn't stop there.
- **Enter and Space click it.** While a shape has focus, they run what you gave [onClick](#do-something-when-players-click-a-shape),
  so a drawing you can click also works from the keyboard.

---

## Let players select text

Players can drag over the text in a drawing, and copy it with Ctrl+C:

<p><img src="../../../images/svg/reference/interaction/select.webp" alt="A wooden sign that says Beware the wolf. The pointer drags across its words, and they're highlighted. Then a click beside it clears them" width="800"></p>

That's useful for a sign, and annoying for a button's label. Turn it off with
[user-select](../../css/reference/text/text-boxes.md#user-select):

```css
.label {
    user-select: none;
}
```

<details>
<summary>The SVG in this picture</summary>

```xml
<svg class="card" viewBox="0 0 240 120">
  <path fill="#5c3b22" stroke="#d9a93f" stroke-width="4" d="M20 26 H220 V92 H20 Z"/>
  <text fill="#ffe9b0" x="120" y="67" font-size="23" font-weight="bold" text-anchor="middle">Beware the wolf</text>
</svg>
```

</details>
