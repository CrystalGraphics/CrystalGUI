---
title: "Markers: put arrows and dots on a line"
description: Turn plain lines into arrows that always point the right way, on a chart of where an order has got to.
sidebar_position: 12
kind: lesson
---

# Markers: put arrows and dots on a line

<!-- remake: python tools/studio/studio.py take svg/core/11-markers -->

A line says that two things belong together. An **arrow** says which comes first. That's one small triangle, and it's surprisingly fiddly to draw: it has to sit exactly at the end, and turn with the line, and move whenever the line
moves.

You don't have to do any of that. You draw the triangle once, and the line puts it on by itself:

<p><img src="../../../images/svg/core/11-markers/finished.webp" alt="A dark window called Your order, with four boxes: Paid, Packed, Sent and Delivered. Green arrows join the first three. A blue arrow points down from Sent to Delivered. A grey line goes from Delivered all the way round and back up to Paid, with a dot on each of its corners" width="680"></p>

**Get ready to:**

- draw an arrowhead, and put it on every line at once
- make it sit in the right place, and point the right way
- put a dot on each corner
- have it take the colour of whatever line it's on

---

## Where you'd use it

Arrowheads are the famous ones, but anything small can go on a line:

<p><img src="../../../images/svg/core/11-markers/uses.webp" alt="Six small pieces of UI: two nodes joined by a wire in an editor, a metro line with a dot for each stop, a parcel with arrows that show its width, a football pitch with arrows for where players run, a circle of three arrows for recycling, and an arrow that points at a button in a guide" width="866"></p>

---

## A small drawing that sits on a line

A **marker** is a small drawing with its own paper, like the symbols in your skill tree. The difference is who decides where it goes. *You* placed each symbol. **A marker is placed by the line,** on its end, its start or its corners.

You only have to say one thing: *which point of the marker's paper goes on the line?*

<p><img src="../../../images/svg/core/11-markers/pin.webp" alt="Three pictures, side by side. On the left, an arrowhead on its own paper, 10 squares by 10, with a red dot at its top left corner and a green one at 7, 5. In the middle, the red dot is on the end of a line, so the arrowhead hangs below it. On the right, the green dot is on the end of the line, and the arrowhead sits on it" width="860"></p>

---

## What you need

- **[Lesson 9, Reuse: draw it once, use it everywhere](09-reuse.md)** helps, because it shows `defs`, and small drawings with paper of their own. You don't need its code.
- **A fresh copy of [this lesson's mod](../../../examples/svg/core/11-markers/),** open in the game. Copy the whole folder to a new place, such as `wolfquest-order`, start the game from there, and open *Your order* from the
  launcher.
- **Three of its files open in your editor:**
  - `src/main/resources/assets/wolfquest/textures/gui/order.svg`, the drawing
  - `src/main/resources/assets/wolfquest/ui/styles/order.css`, the stylesheet
  - `src/main/java/com/example/wolfquest/OrderPage.java`, the page, for the last step

### What's in the mod

*Your order* has four steps, and lines between them:

<p><img src="../../../images/svg/core/11-markers/start.webp" alt="The four boxes, joined by plain grey lines. Paid, Packed and Sent have a green edge" width="600"></p>

It's hard to say where this starts, or which way the long line goes. The lines are at the end of `order.svg`:

```xml
  <g id="links">
    <polyline class="link" points="100,44 136,44"/>
    <polyline class="link" points="220,44 256,44"/>
    <polyline class="link" points="300,64 300,106"/>
    <polyline class="link back" points="300,150 300,176 60,176 60,68"/>
  </g>
```

A **`polyline`** is a line through the places in its `points`, each written as *across,down*. The last one has four places, so it has two corners.

---

## Make it an arrow

### 1. Draw an arrowhead, and give it to the lines

In `order.svg`, there's an empty `<defs>` waiting. Put a marker in it:

```xml
    <marker id="arrow" viewBox="0 0 10 10" markerWidth="5" markerHeight="5">
      <path d="M0 0 L10 5 L0 10 Z" fill="#5d6980"/>
    </marker>
```

- **`viewBox="0 0 10 10"`** is its own paper, 10 by 10.
- **The path** is a triangle that points to the right. Always draw it that way: you'll see why in step 3.
- **`markerWidth` and `markerHeight`** say how big it is, counted in *line thicknesses*. Your lines are `2.5` thick, so `5` makes it `12.5`.

Nothing shows yet, because it's in `defs`. Now give it to every line at once, with one more line in the `.link` rule in `order.css`:

```css
.link {
    fill: none;
    stroke: #5d6980;
    stroke-width: 2.5px;
    marker-end: url(#arrow);
}
```

**`marker-end`** is the drawing for the *end* of a line. The `url(#arrow)` is a name with a `#`, as for a gradient.

**You should see:** an arrowhead near the end of each line. They're a bit too low, and they all point to the right.

<p><img src="../../../images/svg/core/11-markers/step-1.webp" alt="Each line has a grey arrowhead at its end, but it hangs below the line, and it points to the right even where the line goes down or up" width="600"></p>

**If you don't:** if there are none at all, look in the log for `nothing in the drawing has that id`.

---

### 2. Sit it on the line

The arrowheads hang down because their *top left corner* is what's on the line. That's `0 0`, and it's what you get if you don't say. Which point would be better?

<p><img src="../../../images/svg/core/11-markers/step-2.webp" alt="Three close-ups of a line that ends in an arrowhead. With refX 0 it hangs off the end, with refX 7 it covers the end of the line, and with refX 10 the square end of the line sticks out on both sides of the arrow's tip" width="860"></p>

Halfway down is `5`. And across? You might say `10`, the tip. But a line has a square end, and that would stick out on both sides of the tip. **At `7`, the arrowhead is wide enough to cover it.** Add both to the marker:

```xml
    <marker id="arrow" viewBox="0 0 10 10" refX="7" refY="5" markerWidth="5" markerHeight="5">
```

**You should see:** the first two arrows look right.

**If you don't:** the `X` and the `Y` are capitals, in the drawing.

---

### 3. Turn it with the line

Two arrows go across. The other two go down and up, and their arrowheads haven't noticed. Tell the marker to turn:

```xml
    <marker id="arrow" viewBox="0 0 10 10" refX="7" refY="5" markerWidth="5" markerHeight="5" orient="auto">
```

**`orient="auto"`** means *turn to face the way that the line is going*. The line knows which way that is, because it knows where it came from. And that's why you drew the triangle pointing right: right is *forwards*.

**You should see:** four arrows that point where they're going.

<p><img src="../../../images/svg/core/11-markers/step-3.webp" alt="All four arrowheads point along their lines: two to the right, one down, and one up into Paid" width="600"></p>

**If you don't:** if they lean, or point backwards, check that your triangle's tip is on the right side of its paper.

It works for any line, at any angle, and along a curve. You'll never work out an arrowhead's angle again:

<p><img src="../../../images/svg/core/11-markers/ways.webp" alt="Two pictures with the same seven lines, which go in different directions, and one of them is a curve. On the left, all of the arrowheads point to the right. On the right, with orient auto, each one points along its line" width="860"></p>

---

## Put more on it

### 4. Mark the corners

The long way back turns two corners, and a dot on each would make it easier to follow. That's a second marker. Put it under the first one, in the `defs`:

```xml
    <marker id="dot" viewBox="0 0 10 10" refX="5" refY="5">
      <circle cx="5" cy="5" r="5" fill="#5d6980"/>
    </marker>
```

A dot looks the same whichever way it's turned, so it needs no `orient`. It has no size either, so it's 3 line thicknesses, which is what you get if you don't say.

The long line has a class of its own, `back`. At the end of `order.css`, add:

```css
.back {
    marker-mid: url(#dot);
}
```

**`marker-mid`** goes on every place *between* the first and the last. There's a `marker-start` as well, for the first.

**You should see:** a dot on each corner of the way back. It still has its arrowhead.

<p><img src="../../../images/svg/core/11-markers/step-4.webp" alt="The long line from Delivered back to Paid has a round dot on each of its two corners" width="600"></p>

**If you don't:** if the dots are beside the corners, its `refX` and `refY` should both be `5`.

---

### 5. Take the line's colour

The first two arrows are done, so they should be green, like their boxes. The third is happening now. Give the lines classes for that, in the drawing:

```xml
    <polyline class="link done" points="100,44 136,44"/>
    <polyline class="link done" points="220,44 256,44"/>
    <polyline class="link now" points="300,64 300,106"/>
    <polyline class="link back" points="300,150 300,176 60,176 60,68"/>
```

And a colour for each, in the stylesheet:

```css
.link.done {
    stroke: #4cc38a;
}

.link.now {
    stroke: #5aa9ff;
}
```

**Before you save, guess:** what happens to the arrowheads?

They stay grey. A marker has its own colours, and the triangle's `fill` says grey. You could draw a green one and a blue one as well, and choose between them. Or you can ask for *whatever colour the line is*. In both markers, change the `fill`:

| In | Change | To |
|---|---|---|
| the arrowhead's `path` | `fill="#5d6980"` | `fill="context-stroke"` |
| the dot's `circle` | `fill="#5d6980"` | `fill="context-stroke"` |

The line is the marker's *context*: what it's on. So **`context-stroke`** is that line's `stroke`.

**You should see:** green arrows, a blue one and a grey one, each all in one colour.

<p><img src="../../../images/svg/core/11-markers/step-5.webp" alt="Two green arrows, a blue one that points down, and the grey way back. Each arrowhead and dot has the colour of its line" width="600"></p>

**If you don't:** if an arrowhead is black, check the spelling. It's one word with a hyphen.

---

## Arrows from a list

### 6. Let Java draw them

An order isn't always at the same step, and a real chart might have forty arrows. So let Java draw them. All it needs to know about each is its places, and how it's getting on.

Take the four `polyline`s out of the group in `order.svg`, and leave the group. In `OrderPage.java`, add a method for one arrow:

```java
    // Draws one arrow through these places: how far across, how far down, and so on
    private void link(String state, float... places) {
        SvgShape link = SvgShape.polyline(places);
        link.addClass("link");
        link.addClass(state);
        chart.append("links", link);
    }
```

**`float... places`** means *as many numbers as you like*. So a straight arrow has four, and one with two corners has eight. `SvgShape.polyline(…)` takes them in just that way.

Then the list, at the end of the constructor:

```java
        link("done", 100, 44, 136, 44);
        link("done", 220, 44, 256, 44);
        link("now", 300, 64, 300, 106);
        link("back", 300, 150, 300, 176, 60, 176, 60, 68);
```

It needs `import com.crystalgraphics.svg.element.SvgShape;`. Start the game again.

**You should see:** exactly the same chart. That's right: the lines come from Java now, and the drawing still puts the arrowheads on.

<p><img src="../../../images/svg/core/11-markers/finished.webp" alt="The finished chart, which looks the same as before" width="600"></p>

**If you don't:** if there are no lines at all, the group has to be there still, with `id="links"`.

Look at what Java *doesn't* say. There's nothing about triangles, angles or colours. It says where an arrow goes, and the rest happens by itself.

---

## More about markers

| If you want | Write |
|---|---|
| **a bigger arrowhead** | a bigger `markerWidth` and `markerHeight`. A thicker line makes it bigger too |
| **the same size on every line** | `markerUnits="userSpaceOnUse"` on the marker. Its size is then in the drawing's own units |
| **arrows at both ends** | `marker-start` as well, and `orient="auto-start-reverse"`, so that the first one is turned round |

**Only lines have markers:** `line`, `polyline`, `polygon` and `path`. A circle or a rectangle ignores them. [Markers](../reference/fill-and-stroke.md#marker-marker-start-marker-mid-and-marker-end) has everything else.

---

## Try it yourself

**Make the blue arrow walk.** It's what's happening right now, so its line should have dashes that move towards *Delivered*.

You did this to a route in [Lesson 10, Dashes: show how much of a line is done](10-dashes.md#make-a-line-walk). What does the arrowhead do?

<details>
<summary>Show the answer</summary>

It only takes CSS. Change the `.link.now` rule, and add the `@keyframes`:

```css
.link.now {
    stroke: #5aa9ff;
    stroke-dasharray: 5px 3px;
    animation: walk 0.6s linear infinite;
}

@keyframes walk {
    to {
        stroke-dashoffset: -8px;
    }
}
```

The arrowhead stays where it is, whole. It's on the line, but it isn't part of it, so the line's dashes don't cut it up.

<p><img src="../../../images/svg/core/11-markers/answer.webp" alt="A clip. The blue line from Sent to Delivered is dashed, and its dashes walk down to an arrowhead that stays still" width="600"></p>

</details>

---

## The finished files

These are the files you changed. The rest are the same as in the mod you started with. You can also open them all in
[the finished mod](../../../examples/svg/core/11-markers-finished/).

<details>
<summary><code>src/main/resources/assets/wolfquest/textures/gui/order.svg</code></summary>

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 360 196">
  <defs>
    <marker id="arrow" viewBox="0 0 10 10" refX="7" refY="5" markerWidth="5" markerHeight="5" orient="auto">
      <path d="M0 0 L10 5 L0 10 Z" fill="context-stroke"/>
    </marker>
    <marker id="dot" viewBox="0 0 10 10" refX="5" refY="5">
      <circle cx="5" cy="5" r="5" fill="context-stroke"/>
    </marker>
  </defs>

  <!-- the steps -->
  <rect class="box done" x="20" y="24" width="80" height="40" rx="8"/>
  <text x="60" y="44">Paid</text>
  <rect class="box done" x="140" y="24" width="80" height="40" rx="8"/>
  <text x="180" y="44">Packed</text>
  <rect class="box done" x="260" y="24" width="80" height="40" rx="8"/>
  <text x="300" y="44">Sent</text>
  <rect class="box" x="260" y="110" width="80" height="40" rx="8"/>
  <text x="300" y="130">Delivered</text>
  <text class="note" x="180" y="166">sent back</text>

  <!-- the lines between the steps -->
  <g id="links">
  </g>
</svg>
```

</details>

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/order.css</code></summary>

```css
/* Where an order has got to */

.page {
    width: 100%;
    height: 100%;
    align-items: center;
    justify-content: center;
    background: #12161f;
}

.chart {
    width: 720px;
    height: 392px;
}

.box {
    fill: #1d2430;
    stroke: #5d6980;
    stroke-width: 2px;
}

.box.done {
    stroke: #4cc38a;
}

.link {
    fill: none;
    stroke: #5d6980;
    stroke-width: 2.5px;
    marker-end: url(#arrow);
}

svg|text {
    fill: white;
    font-size: 13px;
    text-anchor: middle;
    dominant-baseline: central;
}

.note {
    fill: #8a96ab;
    font-size: 10px;
}

.back {
    marker-mid: url(#dot);
}

.link.done {
    stroke: #4cc38a;
}

.link.now {
    stroke: #5aa9ff;
}
```

</details>

<details>
<summary><code>src/main/java/com/example/wolfquest/OrderPage.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;

public final class OrderPage extends UIElement {

    private final SvgElement chart = new SvgElement("wolfquest:textures/gui/order.svg");

    public OrderPage() {
        addClass("page");
        chart.addClass("chart");
        append(chart);

        link("done", 100, 44, 136, 44);
        link("done", 220, 44, 256, 44);
        link("now", 300, 64, 300, 106);
        link("back", 300, 150, 300, 176, 60, 176, 60, 68);
    }

    // Draws one arrow through these places: how far across, how far down, and so on
    private void link(String state, float... places) {
        SvgShape link = SvgShape.polyline(places);
        link.addClass("link");
        link.addClass(state);
        chart.append("links", link);
    }
}
```

</details>

---

## You can now

- put an arrowhead on any line, and have it point the right way
- choose which point of it sits on the line
- mark a line's corners
- have one arrowhead in every colour you need

---

## Next

Your lines are as good as they get. The shapes they join are still filled with flat colours. [Lesson 12, Gradients and patterns: fill many shapes from one paint](12-gradients-and-patterns.md) makes an XP bar shine, with one gradient that runs through all ten of
its pieces.
