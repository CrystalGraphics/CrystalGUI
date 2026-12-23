---
title: "Gradients and patterns: fill many shapes from one paint"
description: Lay one sweep of colour over a bar in ten pieces, and give its bonus stripes that never stop sliding.
sidebar_position: 13
kind: lesson
---

# Gradients and patterns: fill many shapes from one paint

<!-- remake: python tools/studio/studio.py take svg/core/12-gradients-and-patterns -->

You gave your potion's liquid a gradient, and it went from pink to purple. That was one shape. What about a bar in ten pieces, with one sweep of colour that runs through **all** of them?

<p><img src="../../../images/svg/core/12-gradients-and-patterns/finished.webp" alt="A clip of a bar in ten pieces, under the words Level 12. Five pieces are full, and the colour goes from pink to orange across them. The next two carry on towards gold, with white stripes that slide along. The last three are empty. Ocean is pressed, and the whole sweep goes from blue to turquoise, then Meadow makes it green" width="640"></p>

There's a surprise in that bar. No piece knows about its neighbours, and nobody worked out seven colours. **They're all filled from one big paint, and each shows the part that it's in front of.**

**Get ready to:**

- lay one gradient over many shapes
- draw one stripe, and have it repeat for ever
- make a pattern lean, and slide
- change the whole bar's colours from Java

---

## Where you'd use it

<p><img src="../../../images/svg/core/12-gradients-and-patterns/uses.webp" alt="Six small pieces of UI: a volume meter whose bars go from green to red, a sign with yellow and black warning stripes, green dragon scales, a line chart whose fill fades out, a present in dotted paper, and the word level up in one sweep of colours" width="866"></p>

---

## Its own paint, or a share of one

Normally, each shape gets the whole gradient to itself. That's what you want for ten separate buttons.

The other way, the gradient is spread out *once*, over the whole drawing. Think of the shapes as holes in a sheet of card, with the gradient lying behind it:

<p><img src="../../../images/svg/core/12-gradients-and-patterns/sheet.webp" alt="Two pictures. In the first, ten pieces each go from pink to gold. In the second, a wide strip that goes from pink to gold lies behind a dark sheet of card with ten holes in it, so the first hole is pink, the last is gold, and the ones between them are in between" width="860"></p>

---

## What you need

- **[Colours and gradients](../introduction/07-colours-and-gradients.md), from the introduction,** where you made a gradient with `stop`s. We'll make one more here.
- **A fresh copy of [this lesson's mod](../../../examples/svg/core/12-gradients-and-patterns/),** open in the game. Copy the whole folder to a new place, such as `wolfquest-level`, start the game from there, and open *Level* from
  the launcher.
- **Three of its files open in your editor:**
  - `src/main/resources/assets/wolfquest/textures/gui/level.svg`, the drawing
  - `src/main/resources/assets/wolfquest/ui/styles/level.css`, the stylesheet
  - `src/main/java/com/example/wolfquest/LevelPage.java`, the page, for the last step

### What's in the mod

*Level* has a bar in ten pieces, and they're all empty:

<p><img src="../../../images/svg/core/12-gradients-and-patterns/start.webp" alt="The Level window: Level 12, ten grey pieces in a row, and the words 500 to go, and a bonus of 200" width="600"></p>

Each piece is a rectangle in `level.svg`, 26 wide, and they start 30 apart. These are four of them:

```xml
  <rect class="piece full" x="92" y="7" width="26" height="30" rx="4"/>
  <rect class="piece full" x="122" y="7" width="26" height="30" rx="4"/>
  <rect class="piece bonus" x="152" y="7" width="26" height="30" rx="4"/>
  <rect class="piece bonus" x="182" y="7" width="26" height="30" rx="4"/>
```

The first five have the class `full`, and the next two are the `bonus`. The other three are only a `piece`.

---

## One sweep of colour

### 1. Give each piece a gradient

There's an empty `<defs>` at the top of `level.svg`. Put this in it:

```xml
    <linearGradient id="sweep">
      <stop offset="0" stop-color="#ff2e63"/>
      <stop offset="1" stop-color="#ffd84d"/>
    </linearGradient>
```

It's a gradient called `sweep`, from pink to gold. Then use it, at the end of `level.css`:

```css
.full, .bonus {
    fill: url(#sweep);
}
```

**You should see:** seven little sunsets.

<p><img src="../../../images/svg/core/12-gradients-and-patterns/step-1.webp" alt="Seven of the pieces are filled, and each one goes from pink on its left to gold on its right" width="600"></p>

It's pretty, but it isn't a bar. Each piece starts again from pink.

**If you don't:** if the pieces have disappeared, the names don't match. It's `sweep` in both files.

---

### 2. Lay it over the whole drawing

Now make the seven share. Change the gradient's first line:

```xml
    <linearGradient id="sweep" gradientUnits="userSpaceOnUse" x1="0" y1="0" x2="300" y2="0">
```

- **`gradientUnits="userSpaceOnUse"`** is a long name for *measure it on the drawing's own paper, not on each shape*.
- **`x1` and `y1`** are where the first colour is, and **`x2` and `y2`** where the last one is. The drawing is 300 wide, so it goes from `0` to `300`, straight across.

**You should see:** one sweep, from pink to orange, and on to nearly gold.

<p><img src="../../../images/svg/core/12-gradients-and-patterns/step-2.webp" alt="The seven pieces now make one sweep. The first is pink, and the seventh is a golden orange" width="600"></p>

**If you don't:** if every piece is the same pink, check `x2`. Without a number there, it can't know how far to go.

**Why isn't the seventh gold?** Because gold is at 300, and that piece ends at 208. There's something left to look forward to: only a full bar gets all the way there.

---

## A stripe that never ends

### 3. Draw one stripe

The bonus looks like the rest at the moment. Moving stripes would make it special. You could draw a lot of stripes, or draw **one**, and have it repeated.

That's a **pattern**: a small tile with a drawing on it, laid again and again, like tiles on a wall. Put this under the gradient, in the `defs`:

```xml
    <pattern id="stripes" width="14" height="10" patternUnits="userSpaceOnUse">
      <rect class="stripe" x="0" y="0" width="7" height="10" fill="white" fill-opacity="0.45"/>
    </pattern>
```

- **`width="14"` and `height="10"`** are the tile's size, and `patternUnits` says that they're the drawing's own units, as for the gradient.
- **The rectangle** is only 7 wide, so it covers the left half of the tile. The right half is empty.
- **`fill-opacity`** makes it see-through. There's a colour under it that we want to see.

<p><img src="../../../images/svg/core/12-gradients-and-patterns/tile.webp" alt="Three pictures. First, one tile, much enlarged, with a dashed edge: its left half is white and its right half is empty. Second, a piece of the bar covered in upright stripes. Third, the same piece with stripes that lean" width="860"></p>

A shape has only one fill, and the bonus has used it. So lay two more shapes on top, and fill *those* with stripes. Before `</svg>`, add:

```xml
  <!-- the stripes, on the bonus -->
  <g fill="url(#stripes)">
    <rect x="152" y="7" width="26" height="30" rx="4"/>
    <rect x="182" y="7" width="26" height="30" rx="4"/>
  </g>
```

They're in exactly the same places as the two bonus pieces. A pattern is used like a gradient: `url(#…)`, with its name.

**You should see:** upright stripes on the two bonus pieces.

<p><img src="../../../images/svg/core/12-gradients-and-patterns/step-3.webp" alt="The sixth and seventh pieces have pale upright stripes on them, over their orange" width="600"></p>

**If you don't:** a pattern with no `width` or no `height` isn't drawn at all.

---

### 4. Lean them over

Stripes that lean look faster. You could draw a leaning stripe, but then its ends would have to meet the next tile's exactly. It's much easier to lean the *whole wall*. Add one attribute to the pattern:

```xml
    <pattern id="stripes" width="14" height="10" patternUnits="userSpaceOnUse" patternTransform="skewX(-30)">
```

**`patternTransform`** takes the same list as `transform` does. `skewX(-30)` pushes the top over to the right, by 30 degrees.

**You should see:** the stripes lean.

<p><img src="../../../images/svg/core/12-gradients-and-patterns/step-4.webp" alt="The stripes on the bonus pieces lean to the right" width="600"></p>

**If you don't:** if they lean to the left, the minus is missing.

---

### 5. Make them slide

Everything in a tile is an ordinary shape, so your CSS can move it. If the stripe slides by exactly one tile, it ends where the next tile's stripe began, and nobody can tell that it started again. The walking route in [Lesson 10, Dashes: show how much of a line is done](10-dashes.md) does the same.

There's one catch. A tile cuts off whatever leaves it. As the stripe goes out on the right, the left would be empty. So have a second stripe wait one tile to the left:

```xml
      <rect class="stripe" x="-14" y="0" width="7" height="10" fill="white" fill-opacity="0.45"/>
```

<p><img src="../../../images/svg/core/12-gradients-and-patterns/slide.webp" alt="A clip of the tile, enlarged. Two stripes move to the right together. As one leaves the tile on the right, the other comes in on the left. Outside the tile they're only faint" width="560"></p>

It goes under the first one, in the pattern. Then in `level.css`:

```css
.stripe {
    animation: slide 1s linear infinite;
}

@keyframes slide {
    to {
        translate: 14px 0;
    }
}
```

`14px` is the width of one tile. The rest is an ordinary CSS animation: one second, at an even speed, for ever.

**You should see:** stripes that slide along the bonus, and never stop.

<p><img src="../../../images/svg/core/12-gradients-and-patterns/step-5.webp" alt="A clip of the bar. The leaning stripes slide to the right across the two bonus pieces, without a jump" width="600"></p>

**If you don't:** if there's a jump every second, the number in `translate` isn't the tile's width.

---

## Colours that somebody chose

### 6. Make a new sweep in Java

A gradient in the file is fine if it's always the same. But people like to choose, and then Java has to make it. It can, because **the pieces only ask for a name**. Whoever is called `sweep` paints the bar.

Add this method to `LevelPage.java`:

```java
    // Lays a new sweep of colour over the bar
    private void sweep(int from, int to) {
        bar.remove("sweep");
        bar.append(SvgGradient.linear().id("sweep")
                .userSpace(true).line(0, 0, 300, 0)
                .stop(0, from).stop(1, to));
    }
```

`bar` is the drawing, and `from` and `to` are the two colours.

- **`bar.remove("sweep")`** takes the old gradient out.
- **`SvgGradient.linear()`** makes a new one, and `.id("sweep")` gives it the same name.
- **`.userSpace(true).line(0, 0, 300, 0)`** is step 2: measure it on the drawing, from `0 0` to `300 0`.
- **`.stop(0, from)`** is a `<stop>`: where, and which colour.

Then give people something to press. Add this method too:

```java
    // A button that changes the bar's colours
    private Button choice(String name, int from, int to) {
        Button button = new Button(name);
        button.onPressed.connect(() -> sweep(from, to));
        return button;
    }
```

And at the end of the constructor, three choices:

```java
        UIElement choices = new UIElement();
        choices.addClass("choices");
        choices.append(
                choice("Ember", 0xFFFF2E63, 0xFFFFD84D),
                choice("Ocean", 0xFF2F6BFF, 0xFF3DF5D0),
                choice("Meadow", 0xFF1F9E5A, 0xFFE4F76B));
        append(choices);
```

**A colour in Java** starts with `0xFF`, for *not see-through at all*. The six letters after that are the ones you'd write after the `#` in CSS.

It needs two more `import`s, `com.crystalgraphics.svg.paint.SvgGradient` and `com.crystalgui.widget.control.Button`, and a rule to put the buttons in a row:

```css
.choices {
    flex-direction: row;
    gap: 10px;
    margin-top: 12px;
}
```

Start the game again, and press them.

**You should see:** the whole bar changes colour at once, bonus and all.

<p><img src="../../../images/svg/core/12-gradients-and-patterns/themes.webp" alt="The bar three times: pink to orange, blue to turquoise, and green to yellow" width="860"></p>

**If you don't:** if the bar disappears when you press one, the new gradient has a different `id`.

You changed one thing, and seven shapes followed. And if the bar ever has a hundred pieces, nothing here changes.

---

## Lean a gradient

A gradient has a transform too. It's called `gradientTransform`, and it's how you'd have colours go from corner to corner:

<p><img src="../../../images/svg/core/12-gradients-and-patterns/lean.webp" alt="Three square cards with the same pink to gold gradient. In the first it goes straight across, in the second it's turned by 45 degrees, so it goes from the top left corner to the bottom right one, and in the third it goes straight down" width="860"></p>

```xml
<linearGradient id="card" gradientTransform="rotate(45)">
```

[gradientTransform](../reference/gradients-and-patterns.md#gradienttransform-turn-a-gradient) has more. And [Gradients and patterns](../reference/gradients-and-patterns.md) has what we didn't use: gradients that go outwards, colours that repeat, and tiles
that take their size from the shape.

---

## Try it yourself

**Give the three empty pieces some texture.** Small, faint dots would do, so that they look like places that are waiting to be filled.

You need a pattern with one dot on its tile. How big should the tile be, if there are to be about four dots across a piece?

<details>
<summary>Show the answer</summary>

A piece is 26 wide, so a tile that's `6` wide fits just over four times. In the `defs`:

```xml
    <pattern id="dots" width="6" height="6" patternUnits="userSpaceOnUse">
      <circle cx="3" cy="3" r="1.2" fill="white" fill-opacity="0.3"/>
    </pattern>
```

And in the stylesheet, change what a `piece` is filled with:

```css
.piece {
    fill: url(#dots);
}
```

The full pieces keep their colours, because their rule comes later.

<p><img src="../../../images/svg/core/12-gradients-and-patterns/answer.webp" alt="The last three pieces are filled with small, faint dots" width="600"></p>

</details>

---

## The finished files

These are the files you changed. The rest are the same as in the mod you started with. You can also open them all in
[the finished mod](../../../examples/svg/core/12-gradients-and-patterns-finished/).

<details>
<summary><code>src/main/resources/assets/wolfquest/textures/gui/level.svg</code></summary>

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 300 44">
  <defs>
    <linearGradient id="sweep" gradientUnits="userSpaceOnUse" x1="0" y1="0" x2="300" y2="0">
      <stop offset="0" stop-color="#ff2e63"/>
      <stop offset="1" stop-color="#ffd84d"/>
    </linearGradient>
    <pattern id="stripes" width="14" height="10" patternUnits="userSpaceOnUse" patternTransform="skewX(-30)">
      <rect class="stripe" x="0" y="0" width="7" height="10" fill="white" fill-opacity="0.45"/>
      <rect class="stripe" x="-14" y="0" width="7" height="10" fill="white" fill-opacity="0.45"/>
    </pattern>
  </defs>

  <!-- the ten pieces -->
  <rect class="piece full" x="2" y="7" width="26" height="30" rx="4"/>
  <rect class="piece full" x="32" y="7" width="26" height="30" rx="4"/>
  <rect class="piece full" x="62" y="7" width="26" height="30" rx="4"/>
  <rect class="piece full" x="92" y="7" width="26" height="30" rx="4"/>
  <rect class="piece full" x="122" y="7" width="26" height="30" rx="4"/>
  <rect class="piece bonus" x="152" y="7" width="26" height="30" rx="4"/>
  <rect class="piece bonus" x="182" y="7" width="26" height="30" rx="4"/>
  <rect class="piece" x="212" y="7" width="26" height="30" rx="4"/>
  <rect class="piece" x="242" y="7" width="26" height="30" rx="4"/>
  <rect class="piece" x="272" y="7" width="26" height="30" rx="4"/>

  <!-- the stripes, on the bonus -->
  <g fill="url(#stripes)">
    <rect x="152" y="7" width="26" height="30" rx="4"/>
    <rect x="182" y="7" width="26" height="30" rx="4"/>
  </g>
</svg>
```

</details>

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/level.css</code></summary>

```css
/* The level bar */

.page {
    width: 100%;
    height: 100%;
    align-items: center;
    justify-content: center;
    gap: 8px;
    background: linear-gradient(#241a33, #110c1a);
    color: white;
}

.level {
    font-size: 30px;
    font-weight: bold;
}

.next {
    color: #b9aecb;
}

.bar {
    width: 600px;
    height: 88px;
}

.piece {
    fill: #ffffff1f;
}

.full, .bonus {
    fill: url(#sweep);
}

.stripe {
    animation: slide 1s linear infinite;
}

@keyframes slide {
    to {
        translate: 14px 0;
    }
}

.choices {
    flex-direction: row;
    gap: 10px;
    margin-top: 12px;
}
```

</details>

<details>
<summary><code>src/main/java/com/example/wolfquest/LevelPage.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgraphics.svg.paint.SvgGradient;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class LevelPage extends UIElement {

    private final SvgElement bar = new SvgElement("wolfquest:textures/gui/level.svg");

    public LevelPage() {
        addClass("page");
        bar.addClass("bar");

        UIText level = new UIText("Level 12");
        level.addClass("level");
        UIText next = new UIText("500 to go, and a bonus of 200");
        next.addClass("next");

        append(level, bar, next);

        UIElement choices = new UIElement();
        choices.addClass("choices");
        choices.append(
                choice("Ember", 0xFFFF2E63, 0xFFFFD84D),
                choice("Ocean", 0xFF2F6BFF, 0xFF3DF5D0),
                choice("Meadow", 0xFF1F9E5A, 0xFFE4F76B));
        append(choices);
    }

    // A button that changes the bar's colours
    private Button choice(String name, int from, int to) {
        Button button = new Button(name);
        button.onPressed.connect(() -> sweep(from, to));
        return button;
    }

    // Lays a new sweep of colour over the bar
    private void sweep(int from, int to) {
        bar.remove("sweep");
        bar.append(SvgGradient.linear().id("sweep")
                .userSpace(true).line(0, 0, 300, 0)
                .stop(0, from).stop(1, to));
    }
}
```

</details>

---

## You can now

- spread one gradient over as many shapes as you like
- draw a tile, and cover anything with it
- make a pattern lean and move
- swap a drawing's colours from Java, by swapping one paint

---

## Next

A paint decides what's *in* a shape. Next, a shape will decide what you see of something else. [Lesson 13, Holes and clipping: cut a picture to a shape](13-holes-and-clipping.md) puts a portrait in a gold hexagon.
