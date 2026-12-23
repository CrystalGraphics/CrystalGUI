---
title: "Masks: fade part of a picture"
description: Hide an island under blank paper, and clear it with soft edges wherever somebody walks.
sidebar_position: 15
kind: lesson
---

# Masks: fade part of a picture

<!-- remake: python tools/studio/studio.py take svg/core/14-masks -->

In a good game, the map starts empty. Then you walk, and the land appears round you, a bit at a time. You remember the places that you found yourself.

That can't be done with scissors. The land shouldn't stop at a hard edge. It should *fade* into the paper:

<p><img src="../../../images/svg/core/14-masks/finished.webp" alt="A clip of a map that's mostly blank paper. A red dot is in a green land with soft edges. The pointer clicks somewhere in the blank part, the dot walks there, and the land along the way fades in: a town, then red sands, then a wood. Under the map is a man with a white beard whose picture fades into the strip beside him" width="660"></p>

**Get ready to:**

- show part of a picture, and fade its edges
- add places to what can be seen, and take one away again
- fade an ordinary panel into the one behind it
- clear the fog from Java, wherever somebody goes

---

## Where you'd use it

<p><img src="../../../images/svg/core/14-masks/uses.webp" alt="Six small pieces of UI: a photo that fades into the page under its headline, a torch that lights up part of a dark hall, a scratch card with part of its silver rubbed off, a mountain with its reflection fading in a lake, a dark screen with a spotlight on one button, and a list whose last lines fade out" width="866"></p>

---

## A stencil that you can shade

A [clip path](13-holes-and-clipping.md) is a sheet of paper with a hole. Something shows, or it doesn't.

A **mask** is a sheet that you can *shade*. **Where it's white, you see the picture. Where it's black, you don't. And where it's grey, you see it faintly.**

<p><img src="../../../images/svg/core/14-masks/stencil.webp" alt="Three pictures. First, the whole island. Second, the mask: black, with a white circle that has a hard edge, a white circle whose edge fades through grey, and a grey square. Third, the island as the mask shows it: a sharp circle of land, a soft one, and a faint square" width="880"></p>

Nobody ever sees the mask itself. Only how bright it is matters. And anywhere you draw nothing counts as black.

---

## What you need

- **[Lesson 13, Holes and clipping: cut a picture to a shape](13-holes-and-clipping.md)** helps, because a mask is used in the same way. You don't need its code.
- **A fresh copy of [this lesson's mod](../../../examples/svg/core/14-masks/),** open in the game. Copy the whole folder to a new place, such as `wolfquest-explorer`, start the game from there, and open *Explorer* from the launcher.
- **Three of its files open in your editor:**
  - `src/main/resources/assets/wolfquest/textures/gui/island.svg`, the drawing
  - `src/main/resources/assets/wolfquest/ui/styles/explore.css`, the stylesheet
  - `src/main/java/com/example/wolfquest/ExplorePage.java`, the page, for the last two steps

### What's in the mod

*Explorer* shows the whole island, and a red dot for where you are. There's nothing to discover:

<p><img src="../../../images/svg/core/14-masks/start.webp" alt="The Explorer window. A whole island, with a wood, hills, sands and a town, and a red dot in the green fields. In a strip under it is a square portrait of Otis, your guide" width="620"></p>

In `island.svg`, there are three layers. At the back is blank paper. Then comes the island, all in one group with the `id` `island`. The red dot is last, in front.

---

## Clear the fog

### 1. Show one circle of land

Put a mask in the `<defs>`, with one white circle in it:

```xml
    <mask id="seen">
      <circle cx="70" cy="80" r="34" fill="white"/>
    </mask>
```

The circle is round your red dot, which is at `70 80`. Then lay it on the island. Find `<g id="island">`, and change it to:

```xml
  <g id="island" mask="url(#seen)">
```

**You should see:** blank paper, and a neat circle of land.

<p><img src="../../../images/svg/core/14-masks/step-1.webp" alt="Blank paper with a sharp round piece of the island on it, round the red dot" width="600"></p>

**If you don't:** if the whole island is still there, the names don't match. The log says which `id` it couldn't find.

It works, and it looks like a sticker. So far, a clip path would have done the same.

---

### 2. Fade its edge

White shows and black hides, so the circle needs to go from one to the other *slowly*. That's a job for a gradient. Put this above the mask:

```xml
    <radialGradient id="soft">
      <stop offset="0.5" stop-color="white"/>
      <stop offset="1" stop-color="white" stop-opacity="0"/>
    </radialGradient>
```

It's white from the middle to halfway out, because the first stop is at `0.5`. From there, it fades away until there's nothing left at the edge. Then use it in the mask:

```xml
      <circle cx="70" cy="80" r="34" fill="url(#soft)"/>
```

**You should see:** land that melts into the paper.

<p><img src="../../../images/svg/core/14-masks/step-2.webp" alt="The same piece of the island, with an edge that fades softly into the paper" width="600"></p>

**If you don't:** if the edge is still sharp, the circle's `fill` is still `white`.

**Why does it fade to *nothing*, and not to black?** Both would look the same now. You'll see the difference in the next step.

---

### 3. Add a second place

You've been to the hills as well. A mask can hold as many shapes as you like. Add another circle under the first:

```xml
      <circle cx="138" cy="44" r="34" fill="url(#soft)"/>
```

**You should see:** two places, which run into each other where they meet.

<p><img src="../../../images/svg/core/14-masks/step-3.webp" alt="Two soft pieces of the island show, the fields and the hills, and they join in the middle" width="600"></p>

**If you don't:** if the second one has a dark ring round it, your gradient ends in black. Black is a colour, and it covers the light of the circle under it. Nothing covers nothing, so the soft edges add up.

---

### 4. Keep a secret

Since black hides, you can take something *away* again. There's a mine on that mountain that nobody should know about. Paint over it, in the mask. And while you're there, put the two circles in a group, because Java will want to add to them later. This is the whole mask now:

```xml
    <mask id="seen">
      <g id="places">
        <circle cx="70" cy="80" r="34" fill="url(#soft)"/>
        <circle cx="138" cy="44" r="34" fill="url(#soft)"/>
      </g>
      <circle cx="149" cy="28" r="9" fill="black"/>
    </mask>
```

**You should see:** a small hole in the hills, with blank paper in it.

<p><img src="../../../images/svg/core/14-masks/step-4.webp" alt="The top of the large mountain is covered by a round patch of blank paper" width="600"></p>

**If you don't:** the black circle has to come *after* the group. In a mask, as anywhere else, the last one is on top.

---

## Fade anything on your page

### 5. Fade your guide into the strip

Otis's picture is a square. It ends with a hard edge, and then the brown begins. It'd look much nicer if he faded into it.

He isn't in the drawing. He's an ordinary element with a background. But CSS can use a mask from your drawing on anything. Add a second mask to the `defs`:

```xml
    <linearGradient id="ramp">
      <stop offset="0.3" stop-color="white"/>
      <stop offset="1" stop-color="black"/>
    </linearGradient>
    <mask id="fade" maskContentUnits="objectBoundingBox">
      <rect width="1" height="1" fill="url(#ramp)"/>
    </mask>
```

- **The gradient** goes from white on the left to black on the right.
- **The mask** has one rectangle, filled with it.
- **`maskContentUnits="objectBoundingBox"`** measures in parts of whatever it's put on: `0` is one edge and `1` is the other. So a rectangle that's `1` wide and `1` tall covers whatever it's put on.

Then use it in `explore.css`:

```css
.guide {
    width: 150px;
    height: 100px;
    background: url("wolfquest:textures/gui/otis.svg") center 30% / cover;
    mask: url(#fade);
}
```

**You should see:** Otis fades into the strip on his right side.

<p><img src="../../../images/svg/core/14-masks/step-5.webp" alt="The strip under the map. The portrait of Otis fades smoothly into the brown on its right, before the words" width="600"></p>

**If you don't:** if he's gone completely, check the name in `url(#fade)`. An ordinary element is hidden if its mask can't be found.

---

## Explore

### 6. Clear a place from Java

Now let people walk. First, clearing *one* place. That's a circle, in the group called `places`. Add this method to `ExplorePage.java`:

```java
    // Clears the fog round one place
    private void clear(float placeX, float placeY) {
        SvgShape place = SvgShape.circle(placeX, placeY, 26);
        place.addClass("place");
        map.append("places", place);
    }
```

- **`SvgShape.circle(…)`** makes a circle: how far across, how far down, and how big. So `26` is how far you can see.
- **`map.append("places", place)`** puts it at the end of the group called `places`. `map` is the drawing.

That group is in the *mask*. Nobody will see it, but they'll see what it uncovers.

It needs `import com.crystalgraphics.svg.element.SvgShape;`, and a look. A circle from Java is black until you say something else, and black hides. So give it the soft white, at the end of `explore.css`:

```css
.place {
    fill: url(#soft);
    animation: clear 1s ease-out;
}

@keyframes clear {
    from {
        r: 0px;
    }
}
```

The animation has each circle grow from nothing, so the fog *opens*. Try it: put `clear(170, 80);` at the end of the constructor, and start the game.

**You should see:** a third place, on the marsh, that opens when the window does.

<p><img src="../../../images/svg/core/14-masks/step-6.webp" alt="Three soft pieces of the island show now: the fields, the hills and the marsh" width="600"></p>

**If you don't:** if the new place doesn't open, look for `places` in the mask. It's the group's `id`.

Take that test line out again.

---

### 7. Walk there

The last piece is where somebody clicks. Java has to remember where the dot is, so add two fields under `map`:

```java
    private float x = 70;                                // where you are
    private float y = 80;
```

Then listen to the island, at the end of the constructor:

```java
        map.onClick("island", (toX, toY) -> walk(toX, toY));
```

`onClick` runs when somebody clicks the shape with that `id`, and hands you two numbers: *where* they clicked. [Lesson 7, Clicks and pointing: let people choose a shape](07-clicks-and-pointing.md) has more about it. **It hears clicks on the parts that you can't see, too.** A mask changes what people see, and not where they can click. And here's the walk:

```java
    private void walk(float toX, float toY) {
        for (int i = 1; i <= 8; i++) {
            clear(x + (toX - x) * i / 8, y + (toY - y) * i / 8);
        }
        x = toX;
        y = toY;
        map.shape("me").cx(x).cy(y);
    }
```

- **The loop** clears eight places on the way. `toX - x` is how far there is to go, so an eighth of it, then two eighths, and so on, gets you there in eight steps.
- **Then the dot moves,** and we remember where it is.

One more rule, so that the dot walks there and doesn't jump:

```css
#me {
    transition: cx 1s, cy 1s;
}
```

Start the game, and go exploring.

**You should see:** the dot walks to wherever you click, and the land appears along the way.

<p><img src="../../../images/svg/core/14-masks/finished.webp" alt="The dot walks across the paper, and the land along its way fades in" width="620"></p>

**If you don't:** if you jump back to the start on each click, the two lines that change `x` and `y` are missing.

That's the map from every adventure game you've played, and it took one mask and two small methods.

---

## Scissors or a stencil?

<p><img src="../../../images/svg/core/14-masks/compare.webp" alt="The same portrait three times: whole, cut to a sharp circle with a clip path, and faded to a soft circle with a mask" width="760"></p>

| | A clip path | A mask |
|---|---|---|
| **Goes by** | the outline of its shapes | how bright they are |
| **Its edge** | is always sharp | can fade |
| **Clicks** | only where you can see it | everywhere, hidden parts too |
| **Costs** | less | more, so use one when you need the fade |

[mask](../reference/clipping-and-masks.md#mask-fade-parts-out) has the rest. For a simple fade, CSS can do it with no drawing at all: [mask: linear-gradient(black, transparent)](../../css/reference/images/masks-and-clipping.md#mask).

---

## Try it yourself

**Let it go dark again.** Places that people left long ago should be only half as clear, so that they can see where they've been, and where they are.

You don't need Java for it. What does *half as clear* mean to a mask? And which property makes a circle half as strong, slowly?

<details>
<summary>Show the answer</summary>

A mask goes by brightness, and a white that's half see-through counts as grey. So let each place's `opacity` go down after it has opened:

```css
.place {
    fill: url(#soft);
    animation: clear 1s ease-out, forget 6s 4s both;
}

@keyframes forget {
    to {
        opacity: 0.4;
    }
}
```

The second animation waits for `4s`, then takes `6s`. With `both`, it stays the way it ended.

<p><img src="../../../images/svg/core/14-masks/answer.webp" alt="The path that somebody took over the island is faint, like a memory, and the places round the start are clear" width="600"></p>

</details>

---

## The finished files

These are the files you changed. The rest are the same as in the mod you started with. You can also open them all in
[the finished mod](../../../examples/svg/core/14-masks-finished/).

<details>
<summary><code>src/main/resources/assets/wolfquest/textures/gui/island.svg</code></summary>

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 240 120">
  <defs>
    <radialGradient id="soft">
      <stop offset="0.5" stop-color="white"/>
      <stop offset="1" stop-color="white" stop-opacity="0"/>
    </radialGradient>
    <mask id="seen">
      <g id="places">
        <circle cx="70" cy="80" r="34" fill="url(#soft)"/>
        <circle cx="138" cy="44" r="34" fill="url(#soft)"/>
      </g>
      <circle cx="149" cy="28" r="9" fill="black"/>
    </mask>
    <linearGradient id="ramp">
      <stop offset="0.3" stop-color="white"/>
      <stop offset="1" stop-color="black"/>
    </linearGradient>
    <mask id="fade" maskContentUnits="objectBoundingBox">
      <rect width="1" height="1" fill="url(#ramp)"/>
    </mask>
  </defs>

  <!-- blank paper, where nobody has been -->
  <rect width="240" height="120" fill="#d9c69c"/>
  <path d="M0 30 H240 M0 60 H240 M0 90 H240 M40 0 V120 M80 0 V120 M120 0 V120 M160 0 V120 M200 0 V120" stroke="#c4ad7c" stroke-width="0.6"/>

  <g id="island" mask="url(#seen)">
    <!-- the sea and the beach -->
    <rect width="240" height="120" fill="#2f7fa8"/>
    <polygon points="20,62 28,40 48,20 78,14 104,24 128,12 160,16 192,26 216,48 210,76 188,92 156,104 126,98 98,108 62,102 36,84" fill="none" stroke="#7cc3dc" stroke-width="12" stroke-linejoin="round"/>

    <!-- the lands -->
    <polygon points="20,62 28,40 48,20 78,14 104,24 96,48 62,58" fill="#5fa463"/>
    <polygon points="104,24 128,12 160,16 192,26 172,48 134,42 96,48" fill="#c98b5a"/>
    <polygon points="192,26 216,48 210,76 188,92 164,72 172,48" fill="#e3a857"/>
    <polygon points="188,92 156,104 126,98 98,108 110,76 164,72" fill="#7fb0a2"/>
    <polygon points="98,108 62,102 36,84 20,62 62,58 96,48 110,76" fill="#b7c66b"/>
    <polygon points="96,48 134,42 172,48 164,72 110,76" fill="#d9cfc0"/>

    <!-- what is on them -->
    <path d="M40 42 l-4 7 h8 Z M50 32 l-4 7 h8 Z M60 24 l-4 7 h8 Z M54 44 l-4 7 h8 Z M68 36 l-4 7 h8 Z M78 24 l-4 7 h8 Z M80 40 l-4 7 h8 Z M66 48 l-4 7 h8 Z M90 32 l-4 7 h8 Z" fill="#2f6b45"/>
    <path d="M122 34 l9 -14 l9 14 Z M138 36 l11 -17 l11 17 Z M112 38 l6 -9 l6 9 Z" fill="#8f5a38"/>
    <path d="M128 24.7 l3 -4.7 l3 4.7 Z M145.8 24 l3.2 -5 l3.2 5 Z" fill="#fff4e4"/>
    <path d="M178 58 q5 -5 10 0 t10 0 M182 70 q5 -5 10 0 t10 0 M176 80 q4 -4 8 0" fill="none" stroke="#b9772f" stroke-width="1.5"/>
    <path d="M124 88 v-6 M128 90 v-7 M132 88 v-6 M150 90 v-6 M154 92 v-7 M158 90 v-6" stroke="#3f7568" stroke-width="1.5"/>
    <path d="M44 78 l22 -8 M48 84 l24 -9 M54 90 l24 -9 M62 95 l22 -8" stroke="#8a9a45" stroke-width="1.5"/>
    <path d="M70 88 Q86 72 116 68 T158 62 T196 48" fill="none" stroke="#fff4e4" stroke-width="2" stroke-dasharray="4 3"/>
    <path d="M112 62 v-6 l4 -4 l4 4 v6 Z M122 66 v-7 l5 -5 l5 5 v7 Z M142 62 v-6 l4 -4 l4 4 v6 Z" fill="#a4553f"/>
    <path d="M134 66 V52 h2 v2 h2 v-2 h2 v2 h2 v-2 h2 V66 Z" fill="#6d6a75"/>

    <!-- the coastline, on top of everything -->
    <polygon points="20,62 28,40 48,20 78,14 104,24 128,12 160,16 192,26 216,48 210,76 188,92 156,104 126,98 98,108 62,102 36,84" fill="none" stroke="#fff4e4" stroke-width="2" stroke-linejoin="round"/>
  </g>

  <!-- you -->
  <circle id="me" cx="70" cy="80" r="4" fill="#e0245e" stroke="white" stroke-width="1.5"/>
</svg>
```

</details>

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/explore.css</code></summary>

```css
/* Exploring an island */

.page {
    width: 100%;
    height: 100%;
    background: #2a2118;
}

.map {
    width: 720px;
    height: 360px;
}

.strip {
    height: 100px;
    flex-direction: row;
    align-items: center;
    gap: 14px;
    color: #c9b893;
}

.guide {
    width: 150px;
    height: 100px;
    background: url("wolfquest:textures/gui/otis.svg") center 30% / cover;
    mask: url(#fade);
}

.name {
    color: #f6ead0;
    font-size: 22px;
    font-weight: bold;
}

.place {
    fill: url(#soft);
    animation: clear 1s ease-out;
}

@keyframes clear {
    from {
        r: 0px;
    }
}

#me {
    transition: cx 1s, cy 1s;
}
```

</details>

<details>
<summary><code>src/main/java/com/example/wolfquest/ExplorePage.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class ExplorePage extends UIElement {

    private final SvgElement map = new SvgElement("wolfquest:textures/gui/island.svg");
    private float x = 70;                                // where you are
    private float y = 80;

    public ExplorePage() {
        addClass("page");
        map.addClass("map");

        UIElement guide = new UIElement();
        guide.addClass("guide");
        UIText name = new UIText("Otis, your guide");
        name.addClass("name");
        UIElement words = new UIElement();
        words.append(name, new UIText("Where shall we go? Click on the map."));

        UIElement strip = new UIElement();
        strip.addClass("strip");
        strip.append(guide, words);

        append(map, strip);

        map.onClick("island", (toX, toY) -> walk(toX, toY));
    }

    private void walk(float toX, float toY) {
        for (int i = 1; i <= 8; i++) {
            clear(x + (toX - x) * i / 8, y + (toY - y) * i / 8);
        }
        x = toX;
        y = toY;
        map.shape("me").cx(x).cy(y);
    }

    // Clears the fog round one place
    private void clear(float placeX, float placeY) {
        SvgShape place = SvgShape.circle(placeX, placeY, 26);
        place.addClass("place");
        map.append("places", place);
    }
}
```

</details>

---

## You can now

- show part of a picture, with an edge as soft as you like
- add to a mask, and paint things out of it
- fade any element on your page
- choose between a clip path and a mask

---

## Next

So far, you've decided how much of a picture people see. Next, you'll change the picture itself. [Lesson 15, Filters: join small steps into an effect](15-filters.md) turns somebody who's far away into a hologram.
