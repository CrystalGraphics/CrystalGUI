---
title: SVG in Java
description: Put a drawing on your page with SvgElement, build shapes from Java, change them as your game runs, and measure them.
sidebar_position: 11
kind: reference
---

# SVG in Java

<!-- remake: python tools/studio/studio.py take svg/reference/java -->

**`SvgElement` puts a drawing on your page.** It's an element like a button or a panel: you append it, and your CSS gives it a
size. Its shapes are on the page too, so your stylesheet can reach them, and your Java can change them while the game runs.
This chart is drawn from a list of prices, and each new day changes the list:

<p><img src="../../../images/svg/reference/java/prices.webp" alt="A window called Emerald prices with a green line chart. Each time the pointer presses Next day, the line slides into a new shape" width="640"></p>

**If your drawing never changes, and no shape in it has to answer to players,** save it as [a file](files.md) and use
it as a picture. That needs no Java at all.

---

## Make an SvgElement

You can read a whole drawing, or build it shape by shape, and you can mix the two. Here, the potion is read from text, and the
target is built:

<p><img src="../../../images/svg/reference/java/two-ways.webp" alt="Two drawings: a cream bottle with purple liquid in it, and a red and cream target with three rings" width="800"></p>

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
- **A shape you kept in a field is the old one,** so changing it does nothing. Ask for it by its id each time instead, as
  [Change a shape that's on the page](#change-a-shape-that-is-on-the-page) does. `onClick("liquid", …)` goes by the id too, so it carries on working.
- **What your Java had changed on the file's shapes is gone.** `lantern.onReload(() -> …)` runs after each save, so do it again there.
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

        potion.shape("liquid").addClass("bubbling");
    }
}
```

`shape("liquid")` gives you the shape with that `id`, so you can change it. If the text isn't an SVG, `parse` gives you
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
| [path](shapes.md) | `SvgShape.path("M10 10 L50 50")`, or `SvgShape.path(p -> p.move(10, 10).line(50, 50))` |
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

<p><img src="../../../images/svg/reference/java/element-sizes.webp" alt="The same potion three times: small in the middle of a wide background, large on a square one, and a little smaller on a square one" width="880"></p>

```css
.potion {
    width: 160px;
}
```

| What your CSS sets | How big it is |
|---|---|
| [width](../../css/reference/layout/basics/size.md#width) and [height](../../css/reference/layout/basics/size.md#height) | exactly that, as in the first picture. A drawing of another shape is fitted inside, as [preserveAspectRatio](files.md#fit-a-file-into-its-element) says |
| only one of them | the other follows the `viewBox`'s shape, so a square drawing `160px` wide is `160px` tall, as in the second picture |
| neither | one pixel for each unit of the `viewBox`, as in the third picture, or `300px` by `150px` if there isn't one |

- **Anything outside the `viewBox` is cut off** at the element's edges.

---

## Style it with your stylesheet

Shapes have types, classes and ids, so [selectors](../../css/core/03-selectors.md) choose them as they choose any element:

<p><img src="../../../images/svg/reference/java/hover.webp" alt="A bottle of purple liquid. When the pointer moves onto it, the liquid turns pink, and it turns purple again when the pointer leaves" width="480"></p>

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
  [text](text.md) in a drawing is `svg|text`. A `<style>` inside the drawing doesn't need it.
- **A rule beats an attribute.** `fill="#b04fd6"` in the drawing loses to any `fill` in your stylesheet, even in a rule for
  `*`. So the drawing's own colours are what it looks like until your CSS says otherwise. A `style="…"` in the drawing beats
  your rules.
- **Theme variables work:** `fill: var(--accent)`, with whichever variable your theme has.

---

<a id="move-a-drawing-from-java"></a>
## Move a drawing from Java

### Set a variable, and let CSS do the rest

Your Java often knows one number, such as which way the player's facing. Set it as a
[CSS variable](../../css/core/13-variables.md) on the page, and the stylesheet decides what it changes:

<p><img src="../../../images/svg/reference/java/compass.webp" alt="A window called Compass with a gold ring and a red and white needle. Each press of Turn right or Turn left swings the needle, and it overshoots a little before it settles" width="640"></p>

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

The needle glides because of its [transition](../../css/reference/motion/transitions.md#transition). Java only says where it ends up.

---

### Change a shape's numbers

Each number has a method to read it and one to set it, such as `circle.r()` and `circle.r(20)`. `d(...)` gives a path a whole
new outline. There's a method for each letter that you'd write in the file, such as `move` for `M` and `line` for `L`, and
[d](shapes.md#d) lists them all. That's how the chart at the top of the page works:

```java
import com.crystalgraphics.svg.element.SvgPathBuilder;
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
        line.d(this::plot);
        area.d(p -> plot(p).line(360, 160).line(0, 160).close());                 // the same line, closed at the bottom
    }

    private SvgPathBuilder plot(SvgPathBuilder p) {
        p.move(0, 150 - prices[0] * 3);
        for (int day = 1; day < prices.length; day++) {
            p.line(day * 40, 150 - prices[day] * 3);
        }
        return p;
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

Both paths always have the same number of points, so [transition](../../css/reference/motion/transitions.md#transition) can move each
one to its new place. [d](shapes.md#change-one-shape-into-another) says when that works.

---

<a id="change-a-shape-that-is-on-the-page"></a>
### Change a shape that's on the page

Ask for a shape by its `id` whenever you need it. This makes a health bar's red part as wide as the player's health:

```java
health.shape("fill").width(hearts * 10);
health.text("number").content(hearts + " / 10");
```

| Write | You get |
|---|---|
| `drawing.shape("fill")` | a circle, a rectangle, a path or another shape |
| `drawing.text("number")` | a `text` or a `tspan`. `content(...)` changes its words |
| `drawing.image("portrait")` | an `image`. `href(...)` shows another file |
| `drawing.animation("glow")` | an [animation](animation.md#start-it-from-java-and-hear-it-end) |
| `drawing.find("wood")` | whatever has that id, such as a `g` or a `use`. It's `null` if nothing has it |

- **If the id is spelled wrong,** the log says `shape("fil"): nothing in the drawing has that id`. <!-- wrong --> The rest of your page
  carries on, and nothing in the drawing changes.
- **A rule in your stylesheet wins over a number you set here.** If a shape won't change, look for a rule that sets the same one.
- **`moveTo(x, y)`, `turn(degrees)` and `resize(times)`** work on every shape and group.
  [The transform attribute](elements.md#the-transform-attribute) shows them.

---

### Add and remove shapes

| Write | What it does |
|---|---|
| `drawing.append(light)` | adds it to the drawing, in front of what's there |
| `drawing.append("sky", light)` | adds it to the `g`, `mask` or `defs` whose id is `sky` |
| `drawing.remove(light)`, `drawing.remove("moon")` | takes it out, wherever it is |

---

### Change its class

`addClass(...)` and `removeClass(...)` work on a shape as on any element, and so does
[a transition](../../css/reference/motion/transitions.md#transition) between the two looks. That's how the
[quest is signed](#put-buttons-and-other-elements-in-a-drawing) below.

---

### Show another file

`lantern.src("mymod:textures/gui/lantern-lit.svg")` shows a different file in the same element. It's the same as saving the file: the old
file's shapes go, and the ones that your Java appended stay.

---

### Play an animation

`drawing.play("open")` starts the animation whose id is `open`.
[Start it from Java, and hear it end](animation.md#start-it-from-java-and-hear-it-end) has the rest.

For one that your Java describes, `element(shape)` gives you the element that stands for a shape, with
[animate(...)](../../css/reference/motion/web-animations-api.md#animate) and everything else that elements have.

---

<a id="show-a-part-of-a-drawing"></a>
## Show a part of a drawing

`zoomTo("wood")` moves in until that shape or group fills the element, and `showAll()` goes back. This map has a button for each,
and players can also use the mouse wheel, and drag the map about:

<p><img src="../../../images/svg/reference/java/atlas.webp" alt="A window called Island map, with a wood and some hills on blue water. The pointer presses The wood and the map glides in until the wood fills it, then The hills, then Everything" width="640"></p>

```java
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;

public final class AtlasPage extends UIElement {

    public AtlasPage() {
        addClass("atlas-page");

        SvgElement map = SvgElement.parse(
                "<svg class=\"map\" viewBox=\"0 0 240 120\">"
                + "<g id=\"wood\"><path fill=\"#3f7a5a\" d=\"M20 40 L60 18 L108 28 L112 80 L60 104 L22 78 Z\"/>"
                + "<path fill=\"#2c5a41\" d=\"M50 74 L62 44 L74 74 Z M72 82 L82 58 L92 82 Z M36 66 L44 46 L52 66 Z\"/></g>"
                + "<g id=\"hills\"><path fill=\"#9a7b4f\" d=\"M136 34 L186 20 L222 48 L212 88 L160 106 L132 78 Z\"/>"
                + "<path fill=\"#c9a66b\" d=\"M148 82 Q164 44 180 82 Z M172 76 Q190 34 206 76 Z\"/></g>"
                + "</svg>");
        map.playersCanZoom(true);                              // the wheel and dragging

        append(map, buttons(map));
    }

    private static UIElement buttons(SvgElement map) {
        Button wood = new Button("The wood");
        wood.onPressed.connect(() -> map.zoomTo("wood"));
        Button hills = new Button("The hills");
        hills.onPressed.connect(() -> map.zoomTo("hills"));
        Button all = new Button("Everything");
        all.onPressed.connect(() -> map.showAll());

        UIElement row = new UIElement();
        row.addClass("buttons");
        row.append(wood, hills, all);
        return row;
    }
}
```

<details>
<summary>The CSS in this picture</summary>

```css
.atlas-page {
    width: 100%;
    height: 100%;
    align-items: center;
    justify-content: center;
    gap: 16px;
    background: #14202e;
}

.map {
    width: 360px;
    background: #1d3557;
}

.buttons {
    flex-direction: row;
    gap: 10px;
}
```

</details>

| Write | What it does |
|---|---|
| `map.zoomTo("wood")` | glides until the shape fills the element, with a little room round it |
| `map.showAll()` | glides back to the whole drawing |
| `map.zoom(2)` | shows everything at twice the size, at once. `1` is the size that fits, and `zoom()` says what it is now |
| `map.pan(20, 0)` | looks `20` units further to the right, at once. The second number is how much further down |
| `map.playersCanZoom(true)` | the wheel zooms round the pointer, up to 8 times, and dragging moves the drawing |
| `map.showView("tower")` | shows the part that a [view](elements.md#view) in the file names |

**The drawing itself doesn't change.** Its numbers stay the same, and so does what `onClick` and the others tell you.

---

## Measure a shape

A drawing can tell you where its shapes are, and how long their lines are. Here, it says where to hang each light, so they're
always the same distance apart along the rope:

<p><img src="../../../images/svg/reference/java/lights.webp" alt="A window called Festival lights with coloured lights on a sagging rope. Each press of Another light adds one, and the others move along the rope to make room" width="640"></p>

```java
import com.crystalgraphics.svg.SvgPoint;
import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;

import java.util.ArrayList;
import java.util.List;

public final class LightsPage extends UIElement {

    private final SvgElement picture = new SvgElement().viewBox(0, 0, 360, 140);
    private final List<SvgShape> lights = new ArrayList<>();

    public LightsPage() {
        addClass("lights-page");
        picture.addClass("picture");
        picture.append(SvgShape.path("M10 20 Q95 150 180 40 Q265 150 350 20").id("rope"));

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

        float gap = picture.lengthOf("rope") / (lights.size() + 1);
        for (int i = 0; i < lights.size(); i++) {
            SvgPoint spot = picture.pointAt("rope", gap * (i + 1));
            lights.get(i).cx(spot.x()).cy(spot.y());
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

#rope {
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
| `drawing.lengthOf("rope")` | how long its line is, or how wide a `text` is |
| `drawing.pointAt("rope", 40)` | the point `40` units along it: its `x()`, its `y()`, and its `angle()`, which is the way the line goes there, in degrees |
| `drawing.boundsOf("wood")` | the smallest rectangle round it: `left()`, `top()`, `right()`, `bottom()`, `width()`, `height()`, `middleX()` and `middleY()` |
| `drawing.isOn("road", x, y)` | whether that point's on it, where it's painted |
| `drawing.shapeAt(x, y)` | the shape at that point, the one in front, or `null` |

They're all in the drawing's units, not pixels.

**For something that follows the line, use all three of the point's numbers:**

```java
SvgPoint place = drawing.pointAt("road", drawing.lengthOf("road") * 0.6f);
drawing.find("car").moveTo(place.x(), place.y()).turn(place.angle());
```

Draw the car round `0 0`, facing right, and it sits on the road and faces along it.

---

## Put buttons and other elements in a drawing

A `foreignObject` is a rectangle in the drawing where you can put any element, such as a button or a text box. This note's words
and button are ordinary elements, on paper that's drawn:

<p><img src="../../../images/svg/reference/java/note.webp" alt="A parchment that says Bring back three wolf fangs, with a Sign it button. The pointer presses it, and a red wax seal lands in the corner" width="640"></p>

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
| hear the pointer move, or drag a shape | [Follow the pointer](interaction.md#follow-the-pointer) and [Let players drag a shape](interaction.md#let-players-drag-a-shape) |
| find where a point of a shape is on the screen | `picture.screenCTM(shape)`, a matrix from the shape's units to the screen's |
| measure more, such as one letter of a `text` | `SvgGeometry`, in `com.crystalgraphics.svg` |
