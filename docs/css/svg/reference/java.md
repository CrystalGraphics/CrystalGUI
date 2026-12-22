---
title: SVG in Java
description: Put a drawing on your page with SvgElement, build shapes from Java, change them as your game runs, and measure them.
sidebar_position: 11
kind: reference
---

# SVG in Java

<!-- remake: python tools/studio/studio.py take css/svg/reference/java -->

**`SvgElement` puts a drawing on your page.** It's an element like a button or a panel: you append it, and your CSS gives it a
size. Its shapes are on the page too, so your stylesheet can reach them, and your Java can change them while the game runs.
This chart is drawn from a list of prices, and each new day changes the list:

<p><img src="../../../../images/css/svg/reference/java/prices.webp" alt="A window called Emerald prices with a green line chart. Each time the pointer presses Next day, the line slides into a new shape" width="640"></p>

**If your drawing never changes, and no shape in it has to answer to players,** save it as [a file](files.md) and use
it as a picture. That needs no Java at all.

---

## Make an SvgElement

You can read a whole drawing, or build it shape by shape, and you can mix the two. Here, the potion is read from text, and the
target is built:

<p><img src="../../../../images/css/svg/reference/java/two-ways.webp" alt="Two drawings: a cream bottle with purple liquid in it, and a red and cream target with three rings" width="800"></p>

### Read it from a file

Give `SvgElement` the file's address, as you'd write it in `url()`:

```java
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;

public class LanternPage extends UIElement {
    public LanternPage() {
        SvgElement lantern = new SvgElement("mymod:textures/gui/lantern.svg");
        lantern.addClass("lantern");
        append(lantern);
    }
}
```

Your stylesheet and your Java can now reach every shape in the file. If there's no such file, or it isn't an SVG, the drawing is
empty, and the log says which file it was. If nothing has to reach inside, a [background or a UIImage](files.md#use-a-file) costs
less.

**Save the file while the game's running, and the drawing on your page changes too.** The file's shapes are replaced, and its
animations start again. This is only for you, while you're making your mod:

- **Shapes that your Java appended to the drawing stay,** in front of the file's.
- **A shape you got from `find(...)` is the old one,** so changing it does nothing until you open the page again. `onClick("liquid", …)`
  goes by the id, so it carries on working.
- **If the file has a mistake in it,** the drawing stays as it was, and the log says which line is wrong.

---

### Read it from text

`SvgElement.parse(...)` takes the same text that an `.svg` file has:

```java
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;

public class PotionPage extends UIElement {
    public PotionPage() {
        SvgElement potion = SvgElement.parse(
                "<svg class=\"potion\" viewBox=\"0 0 120 120\">"
                + "<path id=\"liquid\" fill=\"#b04fd6\" d=\"M40 66 L30 86 Q24 104 42 104 H78 Q96 104 90 86 L80 66 Z\"/>"
                + "<path id=\"bottle\" fill=\"none\" stroke=\"#f4e9d8\" stroke-width=\"6\""
                + " d=\"M44 16 H76 M50 18 V46 L30 86 Q24 104 42 104 H78 Q96 104 90 86 L70 46 V18\"/>"
                + "</svg>");
        append(potion);

        potion.find("liquid").addClass("bubbling");
    }
}
```

`find("liquid")` gives you the shape with that `id`, so you can change it later. If the text isn't an SVG, `parse` gives you
`null`, and the log says what's wrong with it.

---

### Build it shape by shape

Each element has a class, and most have a method that takes the numbers:

```java
import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;

public class TargetPage extends UIElement {
    public TargetPage() {
        SvgElement target = new SvgElement().viewBox(0, 0, 120, 120);
        target.addClass("target");

        target.append(SvgShape.circle(60, 60, 50).addClass("outer"));
        target.append(SvgShape.circle(60, 60, 30).addClass("middle"));
        target.append(SvgShape.circle(60, 60, 12).addClass("inner"));

        append(target);
    }
}
```

A shape you build has no colours of its own, so it's black until your CSS says otherwise:

```css
.target {
    width: 180px;
}

.outer {
    fill: #d9484c;
}

.middle {
    fill: #f4e9d8;
}

.inner {
    fill: #d9484c;
}
```

The classes are in `com.crystalgraphics.svg.element`, unless the table says otherwise:

| In an SVG | In Java |
|---|---|
| [path](shapes.md) | `SvgShape.path("M10 10 L50 50")` |
| [circle](shapes.md) | `SvgShape.circle(cx, cy, r)` |
| [ellipse](shapes.md) | `SvgShape.ellipse(cx, cy, rx, ry)` |
| [rect](shapes.md) | `SvgShape.rect(x, y, width, height)`, and `.corners(rx, ry)` for round corners |
| [line](shapes.md) | `SvgShape.line(x1, y1, x2, y2)` |
| [polyline](shapes.md) and [polygon](shapes.md) | `SvgShape.polyline(10, 10, 50, 50, 90, 10)`, with `x` and `y` for each corner in turn. `SvgShape.polygon(...)` is the same |
| [text](text.md) | `SvgText.text("Wolf den").at(60, 40)` |
| [g](elements.md#g) | `new SvgGroup()` |
| [use](elements.md#use) | `new SvgUse("gem").at(10, 20)`, with the id it copies |
| [image](elements.md#image) | `new SvgImage("mymod:textures/gui/scroll.png").at(x, y, width, height)` |
| [linearGradient and radialGradient](gradients-and-patterns.md) | `SvgGradient.linear()` and `SvgGradient.radial()`, in `com.crystalgraphics.svg.paint` |
| [animate](animation.md) and the others | `SvgAnimation.animate("r")`, in `com.crystalgraphics.svg.anim` |

Everything that can hold other elements has `append(...)`, such as a `g`.

---

## Give it a size

Your CSS sizes the drawing like any other element. Each of these has a `viewBox` of `0 0 120 120`, and a dark background that
shows how big the element is:

<p><img src="../../../../images/css/svg/reference/java/element-sizes.webp" alt="The same potion three times: small in the middle of a wide background, large on a square one, and a little smaller on a square one" width="880"></p>

```css
.potion {
    width: 160px;
}
```

| What your CSS sets | How big it is |
|---|---|
| [width](../../reference/layout/basics/size.md#width) and [height](../../reference/layout/basics/size.md#height) | exactly that, as in the first picture. A drawing of another shape is fitted inside, as [preserveAspectRatio](files.md#fit-a-file-into-its-element) says |
| only one of them | the other follows the `viewBox`'s shape, so a square drawing `160px` wide is `160px` tall, as in the second picture |
| neither | one pixel for each unit of the `viewBox`, as in the third picture, or `300px` by `150px` if there isn't one |

- **Set both if there's a [foreignObject](elements.md#foreignobject) in the drawing.** At the moment, a drawing
  that has one doesn't work out its own height.
- **Anything outside the `viewBox` is cut off** at the element's edges.

---

## Style it with your stylesheet

Shapes have types, classes and ids, so [selectors](../../core/03-selectors.md) choose them as they choose any element:

<p><img src="../../../../images/css/svg/reference/java/hover.webp" alt="A bottle of purple liquid. When the pointer moves onto it, the liquid turns pink, and it turns purple again when the pointer leaves" width="480"></p>

```css
#liquid {
    transition: fill 0.3s;
}

.potion:hover #liquid {
    fill: #ff7ac6;
}
```

- **A type's name is in lowercase:** `path`, `lineargradient`, `clippath`.
- **`text`, `tspan` and `image` need `svg|` in front,** because CrystalGUI has other elements with those names. So a
  [text](text.md) in a drawing is `svg|text`.
- **A rule beats an attribute.** `fill="#b04fd6"` in the drawing loses to any `fill` in your stylesheet, even in a rule for
  `*`. So the drawing's own colours are what it looks like until your CSS says otherwise. A `style="…"` in the drawing beats
  your rules.
- **Theme variables work:** `fill: var(--accent)`, with whichever variable your theme has.

---

<a id="move-a-drawing-from-java"></a>
## Move a drawing from Java

### Set a variable, and let CSS do the rest

Your Java often knows one number, such as which way the player's facing. Set it as a
[CSS variable](../../core/13-variables.md) on the page, and the stylesheet decides what it changes:

<p><img src="../../../../images/css/svg/reference/java/compass.webp" alt="A window called Compass with a gold ring and a red and white needle. Each press of Turn right or Turn left swings the needle, and it overshoots a little before it settles" width="640"></p>

<!-- sets --north: -45deg -->

```java
import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;

public final class CompassPage extends UIElement {

    private int facing;                                        // in degrees

    public CompassPage() {
        addClass("compass-page");

        SvgShape rim = SvgShape.circle(60, 60, 52);
        rim.addClass("rim");
        SvgShape needle = SvgShape.path("M60 18 L70 60 L60 102 L50 60 Z");
        needle.addClass("needle");
        SvgShape tip = SvgShape.path("M60 18 L70 60 H50 Z");
        tip.addClass("needle");
        tip.addClass("tip");

        SvgElement compass = new SvgElement().viewBox(0, 0, 120, 120);
        compass.addClass("compass");
        compass.append(rim).append(needle).append(tip);

        Button left = new Button("Turn left");
        left.onPressed.connect(() -> face(facing - 45));
        Button right = new Button("Turn right");
        right.onPressed.connect(() -> face(facing + 45));
        UIElement buttons = new UIElement();
        buttons.addClass("buttons");
        buttons.append(left, right);

        append(compass, buttons);
        face(0);
    }

    private void face(int degrees) {
        facing = degrees;
        setVariable("--north", -degrees + "deg");              // the needle's CSS uses this
    }
}
```

```css
.compass-page {
    width: 100%;
    height: 100%;
    align-items: center;
    justify-content: center;
    gap: 16px;
    background: #1b2434;
}

.compass {
    width: 190px;
    height: 190px;
}

.rim {
    fill: #0f1623;
    stroke: #d9a93f;
    stroke-width: 6px;
}

.needle {
    fill: #dfe7f2;
    transform-origin: 60px 60px;
    rotate: var(--north);
    transition: rotate 0.6s cubic-bezier(0.3, 1.6, 0.6, 1);
}

.tip {
    fill: #ff5e5e;
}

.buttons {
    flex-direction: row;
    gap: 10px;
}
```

The needle glides because of its [transition](../../reference/motion/transitions.md#transition). Java only says where it ends up.

---

### Change a shape's numbers

Each number has a method to read it and one to set it, such as `circle.r()` and `circle.r(20)`. `d(...)` gives a path a whole
new outline, which is how the chart at the top of the page works:

```java
import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;

public final class PricesPage extends UIElement {

    private final int[] prices = {12, 15, 14, 19, 17, 24, 22, 29, 26, 34};        // one for each day
    private final SvgShape line = SvgShape.path("");
    private final SvgShape area = SvgShape.path("");

    public PricesPage() {
        addClass("prices-page");
        line.addClass("line");
        area.addClass("area");

        SvgElement chart = new SvgElement().viewBox(0, 0, 360, 160);
        chart.addClass("chart");
        chart.append(area).append(line);

        Button next = new Button("Next day");
        next.onPressed.connect(() -> {
            System.arraycopy(prices, 1, prices, 0, prices.length - 1);            // forget the oldest day
            prices[prices.length - 1] = 10 + (int) (Math.random() * 30);
            draw();
        });

        append(chart, next);
        draw();
    }

    private void draw() {
        StringBuilder points = new StringBuilder();
        for (int day = 0; day < prices.length; day++) {
            points.append(day == 0 ? "M" : " L").append(day * 40).append(' ').append(150 - prices[day] * 3);
        }
        line.d(points.toString());
        area.d(points + " L360 160 L0 160 Z");                                    // the same line, closed at the bottom
    }
}
```

```css
.prices-page {
    width: 100%;
    height: 100%;
    align-items: center;
    justify-content: center;
    gap: 16px;
    background: #14231c;
}

.chart {
    width: 360px;
}

.line {
    fill: none;
    stroke: #7ee08a;
    stroke-width: 4px;
    stroke-linejoin: round;
    transition: d 0.5s;
}

.area {
    fill: #7ee08a33;
    transition: d 0.5s;
}
```

Both paths always have the same number of points, so [transition](../../reference/motion/transitions.md#transition) can move each
one to its new place. [d](shapes.md#change-one-shape-into-another) says when that works.

---

### Add and remove shapes

`picture.append(light)` and `picture.remove(light)` work at any time. `remove` finds the shape even if it's in a group. To put a
shape *into* a group, use the group's own `append(...)`.

---

### Change its class

`addClass(...)` and `removeClass(...)` work on a shape as on any element, and so does
[a transition](../../reference/motion/transitions.md#transition) between the two looks. That's how the
[quest is signed](#put-buttons-and-other-elements-in-a-drawing) below.

---

### Play an animation

`element(shape)` gives you the element that stands for a shape, with everything that elements have, such as its events and
[animate(...)](../../reference/motion/animations-from-java.md). The drawing also has a clock for its
[own animations](animation.md): `pauseAnimations()` stops it, `unpauseAnimations()` starts it again, and
`setCurrentTime(1.5f)` moves it to a second and a half.

---

## Measure a shape

`SvgGeometry` answers questions about shapes. Here, it says where to hang each light, so they're always the same distance apart
along the rope:

<p><img src="../../../../images/css/svg/reference/java/lights.webp" alt="A window called Festival lights with coloured lights on a sagging rope. Each press of Another light adds one, and the others move along the rope to make room" width="640"></p>

```java
import com.crystalgraphics.svg.SvgGeometry;
import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;

import java.util.ArrayList;
import java.util.List;

public final class LightsPage extends UIElement {

    private final SvgElement picture = new SvgElement().viewBox(0, 0, 360, 140);
    private final SvgShape rope = SvgShape.path("M10 20 Q95 150 180 40 Q265 150 350 20");
    private final List<SvgShape> lights = new ArrayList<>();

    public LightsPage() {
        addClass("lights-page");
        picture.addClass("picture");
        rope.addClass("rope");
        picture.append(rope);

        Button another = new Button("Another light");
        another.onPressed.connect(this::hangOne);

        append(picture, another);
        for (int i = 0; i < 5; i++) {
            hangOne();
        }
    }

    private void hangOne() {
        SvgShape light = SvgShape.circle(180, 40, 9);
        light.addClass("light");
        lights.add(light);
        picture.append(light);

        float length = SvgGeometry.totalLength(rope);
        for (int i = 0; i < lights.size(); i++) {
            float[] spot = SvgGeometry.pointAtLength(rope, length * (i + 1) / (lights.size() + 1));
            lights.get(i).cx(spot[0]).cy(spot[1]);             // spot[2] is the rope's angle there
        }
    }
}
```

```css
.lights-page {
    width: 100%;
    height: 100%;
    align-items: center;
    justify-content: center;
    gap: 16px;
    background: #17142e;
}

.picture {
    width: 360px;
}

.rope {
    fill: none;
    stroke: #6b5a45;
    stroke-width: 3px;
}

.light {
    fill: #ffd257;
    filter: drop-shadow(0 0 6px #ffb347);
    transition: cx 0.4s, cy 0.4s;
}

.light:nth-child(3n) {
    fill: #ff7ac6;
}

.light:nth-child(3n + 1) {
    fill: #7df9ff;
}
```

| Ask | You get |
|---|---|
| `SvgGeometry.totalLength(path)` | how long its outline is |
| `SvgGeometry.pointAtLength(path, 40)` | the point 40 units along it: `x`, `y`, and its angle there in radians |
| `SvgGeometry.bounds(shape)` | the smallest rectangle round it: `x`, `y`, `width` and `height` |
| `SvgGeometry.isPointInFill(path, x, y)` | whether that point's inside it |
| `SvgGeometry.isPointInStroke(path, x, y)` | whether that point's on its line |
| `SvgGeometry.computedTextLength(text)` | how wide a `text` is |
| `SvgGeometry.toDocument(shape, x, y)` | where a point of the shape is on the drawing's grid, after every `transform` around it. `fromDocument` goes the other way |

They're all in the drawing's units, not pixels.

---

## Put buttons and other elements in a drawing

A `foreignObject` is a rectangle in the drawing where you can put any element, such as a button or a text box. This note's words
and button are ordinary elements, on paper that's drawn:

<p><img src="../../../../images/css/svg/reference/java/note.webp" alt="A parchment that says Bring back three wolf fangs, with a Sign it button. The pointer presses it, and a red wax seal lands in the corner" width="640"></p>

```java
import com.crystalgraphics.svg.element.SvgForeignObject;
import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class NotePage extends UIElement {

    public NotePage() {
        addClass("note-page");

        SvgShape paper = SvgShape.path("M14 12 L24 16 L40 10 L120 14 L200 10 L226 14 L230 146 L200 150 L120 146 L30 152 L10 146 Z");
        paper.addClass("paper");
        SvgShape seal = SvgShape.circle(200, 128, 16);
        seal.addClass("seal");

        SvgForeignObject words = new SvgForeignObject().at(30, 26, 180, 100);     // left, top, width and height, on the grid

        SvgElement note = new SvgElement().viewBox(0, 0, 240, 160);
        note.addClass("note");
        note.append(paper).append(words).append(seal);

        Button sign = new Button("Sign it");
        sign.onPressed.connect(() -> seal.addClass("signed"));
        note.element(words).append(new UIText("Bring back three wolf fangs"), sign);

        append(note);
    }
}
```

```css
.note-page {
    width: 100%;
    height: 100%;
    align-items: center;
    justify-content: center;
    background: #2b2118;
}

.note {
    width: 390px;
    height: 260px;
}

.paper {
    fill: #e9d6a8;
    stroke: #a8834a;
    stroke-width: 2px;
}

.note foreignobject {
    align-items: center;
    justify-content: center;
    gap: 10px;
}

.note foreignobject > text {
    font-size: 11px;
    color: #4a3418;
}

.note button {
    font-size: 10px;
}

.seal {
    fill: #b3261e;
    transform-box: fill-box;
    transform-origin: center;
    opacity: 0;
    scale: 3;
    transition: opacity 0.2s, scale 0.3s;
}

.seal.signed {
    opacity: 1;
    scale: 1;
}
```

- **What's in it grows with the drawing.** Its sizes are in the drawing's units, so `11px` text is `17.9px` here, because
  `240` units fill `390px`.
- **Its text takes its colour from `color`,** as it does outside a drawing. The drawing's own `fill` and `stroke` don't
  reach what's in the rectangle.
- **It's always in front of the drawing's shapes,** wherever you append it, and takes the pointer first.
- **What doesn't fit in the rectangle is cut off.**

---

## Read more from it

| To | Write |
|---|---|
| do something when a shape is [clicked](interaction.md#do-something-when-players-click-a-shape) | `picture.onClick("wood", () -> ...)`, or `picture.onClick(shape, () -> ...)` for one you made in Java |
| hear a click on a [link](interaction.md#a-make-a-link) | `picture.onLink(href -> ...)` |
| get the words players have selected | `picture.selectedText()` |
| select some letters yourself, here the first five | `picture.selectSubString(text, 0, 5)`, and `picture.deselectAll()` to clear them |
| find where a point of a shape is on the screen | `picture.screenCTM(shape)`, a matrix from the shape's units to the screen's |
| move and zoom what's shown | `picture.svgDocument().currentScale(2)` and `currentTranslate(x, y)` |
