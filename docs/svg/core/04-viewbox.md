---
title: "viewBox: fit a drawing into any space"
description: Show all of a drawing or one corner of it, stop it being cut off or squashed, and use one map in three places.
sidebar_position: 5
kind: lesson
---

# viewBox: fit a drawing into any space

<!-- remake: python tools/studio/studio.py take svg/core/04-viewbox -->

Your drawing looks perfect in its file. Then you put it in an app, and it's cut off. Or it's tiny. Or it sits in the middle of a wide panel with an empty stripe on each side. You could draw it again to fit,
and again for the next place.

You don't need to. Every one of those is decided by four numbers in the drawing's first line. This whole screen comes from **one** map:

<p><img src="../../../images/svg/core/04-viewbox/finished.webp" alt="A window filled with a map of an island. In the top right corner is a round map of the town, with its houses and its tower. In the bottom left is a wide card that shows the mountains up close" width="640"></p>

The big map, the round one in the corner and the card with the mountains are all the same file. Only the four numbers are different.

**Get ready to:**

- choose which part of a drawing to show
- zoom in without drawing anything bigger
- fill a space of any shape, and choose what gets cut off
- give a part of your drawing a name, and use it like a picture of its own

---

## Where you'd use it

Whenever a drawing and its space aren't the same shape, or you only need a piece of it:

<p><img src="../../../images/svg/core/04-viewbox/uses.webp" alt="Four small pieces of UI. A round minimap in the corner of a game. A trip card with a wide strip of map along its top. One tower logo at four sizes, from tiny to large. A list of three lands, each with a small square of the map that shows it" width="866"></p>

---

## A frame on a sheet of paper

Your drawing is a sheet of paper. Now cut a rectangle out of a piece of card, and lay the card on top. You can only see what's inside the hole. **That's the `viewBox`:** a frame, lying on
your drawing. CrystalGUI takes what's inside it, and makes it as big as your element.

<p><img src="../../../images/svg/core/04-viewbox/frames.webp" alt="Three rows. On the left of each is the whole map with a red frame on it, and on the right is what the frame shows. In the first, the frame goes round the whole map. In the second, it's half as wide and half as tall, and the mountains look twice as big. In the third, it's round one tower, which fills the picture" width="860"></p>

On the left is the paper, with the frame in red. On the right is what you'd see. **The drawing never changes.** Only the frame does.

---

## What you need

- **[Introduction to SVG](../introduction/01-introduction-to-svg.md), finished.** You've met `viewBox="0 0 120 120"` on every drawing in it.
- **A fresh copy of [this lesson's mod](../../../examples/svg/core/04-viewbox/),** open in the game. Copy the whole folder to a new place, such as `wolfquest-map`, start the game from
  there, and open *Island map* from the launcher.
- **Two of its files open in your editor:**
  - `src/main/resources/assets/wolfquest/textures/gui/map.svg`, the drawing. **You'll only change its first few lines,** so you don't have to read the rest
  - `src/main/resources/assets/wolfquest/ui/styles/map.css`, the stylesheet

### What's in the mod

*Island map* shows the map in an element that's `480px` wide and `240px` high. It has a dark blue background, so that you can see any space the map doesn't fill. There isn't any at the moment:

<p><img src="../../../images/svg/core/04-viewbox/start.webp" alt="The Island map window, with a map of an island in the middle. It has a wood, hills with mountains, red sands, a marsh, fields and a town with a tower" width="560"></p>

---

## Choose what to show

### 1. Move the frame

This is the first line of `map.svg`:

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 240 120">
```

Say its four numbers aloud: *start at 0 across and 0 down, and show me 240 across and 120 down.* The paper is 240 by 120, so that's all of it.

Now make the first number `80`. **Before you save, guess: will the island go left, or right?**

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="80 0 240 120">
```

**You should see:** the island goes *left*, and part of it is cut off. On the right, there's nothing but dark blue.

<p><img src="../../../images/svg/core/04-viewbox/moved.webp" alt="The same window. The island has moved to the left, and its left third is cut off. There's an empty dark blue strip on the right" width="560"></p>

It feels backwards until you think of the card. **You moved the frame to the right, so the island is now further to the left inside it.** It starts 80 across, and it's still 240 wide, so it ends at 320. Your paper
stops at 240, and there's nothing drawn after that.

**If you don't:** if nothing changed, check that you've saved `map.svg`, and that all four numbers are still there with a space between them.

---

### 2. Make the frame smaller

Let's go closer to the middle of the island, where the mountains and the town are. Start the frame 90 across and 20 down. What happens if it's only half as wide, and half as high?

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="90 20 120 60">
```

**You should see:** the mountains and the town, twice as big.

<p><img src="../../../images/svg/core/04-viewbox/near.webp" alt="The same window. The mountains and the town now fill it, twice as big as before, and as sharp" width="560"></p>

**A smaller frame gives you a bigger picture,** because less of the drawing has to fill the same space. And it's as sharp as it was. An SVG is drawn again at every size, so nothing goes blurry.

**If you don't:** if you see something else, check the order: across, down, how wide, how high.

You've zoomed in without touching the drawing. Put it back to `0 0 240 120` before you go on.

---

## Fit it into its space

### 3. Give it a space of another shape

So far the frame and the element have had the same shape: both are twice as wide as they're high. Make the element square. In `map.css`, change the `.map` rule:

```css
.map {
    width: 240px;
    height: 240px;
    background: #0f3246;
}
```

What do you think will happen: will the map be squashed, will it be cut off, or something else?

**You should see:** the whole map, smaller, with an empty strip above it and one below.

<p><img src="../../../images/svg/core/04-viewbox/square.webp" alt="The map in a square element. All of the island is there, and it's smaller. There's an empty dark blue strip above it and one below" width="560"></p>

**It's never squashed, and nothing is lost.** CrystalGUI makes the map as big as it can while all of it still fits, and puts it in the middle. For an icon, that's just what you want.

**If you don't:** check that both sizes are `240px`.

---

### 4. Give it only one size

Working out a height that fits is a sum you don't have to do. Leave the `height` out, and make it wider:

```css
.map {
    width: 560px;
    background: #0f3246;
}
```

**You should see:** a map with no empty strips. It's `560px` wide, and CrystalGUI has made it `280px` high to match.

<p><img src="../../../images/svg/core/04-viewbox/one-size.webp" alt="The window with the map across its whole width, and no empty strips inside the element" width="560"></p>

It takes the shape from the `viewBox`, so you can change the frame and the height follows.

**And if you leave them both out?** Then it's one pixel for each unit, so this map would be `240px` by `120px`. That's worth knowing when you download a drawing. A small icon can say `viewBox="0 0 512 512"`, and it'll
cover half your screen until you give it a size.

**If you don't:** if the map has gone, check that you deleted the `height` line only.

---

### 5. Fill the space instead

A map screen shouldn't have empty strips at all. Let it take the whole window:

```css
.map {
    width: 100%;
    height: 100%;
    background: #0f3246;
}
```

The strips are back, because a window has a shape of its own. This time you'd rather lose a bit of sea than see them. **That's something the drawing has to say,** and it goes on its first line, after the `viewBox`:

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 240 120" preserveAspectRatio="xMidYMid slice">
```

It's a long word, but it has two halves:

- **`slice`** means *fill the space, and cut off what doesn't fit*. The other choice is `meet`, which is what you've had until now: *show all of it*.
- **`xMidYMid`** means *keep the middle*. **`x`** is across, and **`Y`** is down. `Mid` can also be `Min`, for the left or the top, and `Max`, for the right or the bottom.

**You should see:** the map fills the window, and its left and right edges are cut off.

<p><img src="../../../images/svg/core/04-viewbox/slice.webp" alt="Three windows filled by the map. With xMidYMid slice, both ends of the island are cut off a little. With xMinYMid slice, the left end is whole. With xMaxYMid slice, the right end is whole" width="880"></p>

**Try the other two.** Change `xMidYMid` to `xMinYMid`, then to `xMaxYMid`. Which end of the island do you keep each time? Then go back to `xMidYMid`.

**If you don't:** the capital letters matter. It's `preserveAspectRatio`, and `xMidYMid` has a small `x` and a big `Y`.

---

## Details that hold up

### 6. Keep the coastline thin

Zoom right in on the east coast. Just for a moment, make the frame very small:

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="180 20 40 20" preserveAspectRatio="xMidYMid slice">
```

<p><img src="../../../images/svg/core/04-viewbox/coast.webp" alt="The east coast of the island, very close. In the first picture, the white coastline is as thick as a road. In the second, it's a thin line" width="880"></p>

Everything is bigger, and **so is the line round the coast**, as in the first picture. It's `2` units thick, and a unit is a lot of pixels now. On a real map, a coastline stays thin however close you get. Tell it to:

```css
.coast {
    vector-effect: non-scaling-stroke;
}
```

`vector-effect: non-scaling-stroke` says *this line's thickness isn't part of the drawing. Measure it on the screen*. It's now `2` pixels thick, at any size.

**You should see:** a thin coastline, as in the second picture.

**If you don't:** check the spelling of both halves. The coastline has the class `coast` in the drawing already.

Put the frame back to `0 0 240 120`. Keep the `preserveAspectRatio`.

---

### 7. Give a frame a name

You need a second frame for the round map, and a third for the card. But a drawing has only one first line. **So give the other frames names of their own.** Put this straight under the first line of `map.svg`:

```xml
  <view id="town" viewBox="112 34 48 48"/>
```

A `view` doesn't draw anything. It says *when somebody asks for `town`, use this frame instead*. It's round the houses and the tower.

You ask for it with a `#`, just after the file's name. The page has an empty element waiting, with the class `town`. Give it a shape and a picture:

```css
.town {
    position: absolute;
    top: 16px;
    right: 16px;
    width: 130px;
    height: 130px;
    border: 3px solid white;
    border-radius: 65px;
    background: url("wolfquest:textures/gui/map.svg#town") center / cover;
}
```

The size, the border and the round corners are old friends. These are the new ones:

| Line | What it does |
|---|---|
| `position: absolute;` | takes the element out of the queue. It goes on top of the page, and nothing has to make room for it |
| `top: 16px;` and `right: 16px;` | put it `16px` from the top and `16px` from the right. ([position](../../css/reference/layout/positioning/position.md#position) has the rest) |
| `url("…map.svg#town")` | the frame you named |
| `center / cover` | keeps the middle, and fills the circle. It does for a background what `slice` did for your map |

**You should see:** a small round map of the town, on top of the big one.

<p><img src="../../../images/svg/core/04-viewbox/town.webp" alt="The big map with a round one in its top right corner, which shows the houses and the tower up close" width="560"></p>

**If you don't:** if the round map shows the whole island, it can't find that name. Check that `id="town"` and `#town` match.

---

### 8. Add the mountains yourself

The other empty element has the class `hills`, and it's a card for the mountains. They start at about 108 across and 10 down, and the card is a bit less than twice as wide as it's high.

**Before you look: which four numbers would you use for the frame?** Call it `hills`, like the class.

<details>
<summary>The answer</summary>

```xml
  <view id="hills" viewBox="108 10 66 33"/>
```

Yours will be a little different, and that's fine. It's your frame.

</details>

Then give the card its place and its picture:

```css
.hills {
    position: absolute;
    left: 16px;
    bottom: 16px;
    width: 190px;
    height: 110px;
    border: 3px solid white;
    border-radius: 10px;
    background: url("wolfquest:textures/gui/map.svg#hills") center / cover;
}
```

**You should see:** the finished screen from the top of the page.

**If you don't:** if it's there but empty, look for `could not be read` in the log.

That's three maps, and you drew none of them.

---

## Which one to change

| What you see | What to change |
|---|---|
| **It's cut off** | the last two numbers of the `viewBox`. The frame is smaller than the drawing |
| **It's tiny, in a corner** | the same two. The frame is much bigger than the drawing |
| **There's empty space at its sides** | nothing, for an icon. Add `preserveAspectRatio="xMidYMid slice"` for a picture that should fill its space |
| **It's enormous** | give it a `width` in CSS. Without one, it's as many pixels as the `viewBox` has units |
| **It's squashed** | `preserveAspectRatio="none"`, if somebody wrote it. That's the only way to stretch a drawing |
| **Its lines are too thick when it's big** | `vector-effect: non-scaling-stroke` on those lines |

---

## Try it yourself

**Turn the round map into a minimap of the Whispering Wood,** the green land on the left. Give the frame a name of its own, and keep `town` as it is, so you can go back.

The element is a circle, so what shape should the frame be?

<details>
<summary>Show the answer</summary>

It should be square, because a circle is as wide as it's high. In `map.svg`, under the other two:

```xml
  <view id="wood" viewBox="30 14 48 48"/>
```

And in the `.town` rule, ask for that one:

```css
    background: url("wolfquest:textures/gui/map.svg#wood") center / cover;
```

<p><img src="../../../images/svg/core/04-viewbox/answer.webp" alt="The round map in the corner now shows green land with dark green trees" width="400"></p>

</details>

---

## The finished files

These are the files you changed. The rest are the same as in the mod you started with. You can also open them all in
[the finished mod](../../../examples/svg/core/04-viewbox-finished/).

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/map.css</code></summary>

```css
/* The map */

.page {
    width: 100%;
    height: 100%;
    align-items: center;
    justify-content: center;
    background: #14171d;
}

.map {
    width: 100%;
    height: 100%;
    background: #0f3246;
}

.coast {
    vector-effect: non-scaling-stroke;
}

.town {
    position: absolute;
    top: 16px;
    right: 16px;
    width: 130px;
    height: 130px;
    border: 3px solid white;
    border-radius: 65px;
    background: url("wolfquest:textures/gui/map.svg#town") center / cover;
}

.hills {
    position: absolute;
    left: 16px;
    bottom: 16px;
    width: 190px;
    height: 110px;
    border: 3px solid white;
    border-radius: 10px;
    background: url("wolfquest:textures/gui/map.svg#hills") center / cover;
}
```

</details>

<details>
<summary><code>src/main/resources/assets/wolfquest/textures/gui/map.svg</code></summary>

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 240 120" preserveAspectRatio="xMidYMid slice">
  <view id="town" viewBox="112 34 48 48"/>
  <view id="hills" viewBox="108 10 66 33"/>
  <!-- the sea and the beach -->
  <rect width="240" height="120" fill="#2f7fa8"/>
  <polygon class="beach" points="20,62 28,40 48,20 78,14 104,24 128,12 160,16 192,26 216,48 210,76 188,92 156,104 126,98 98,108 62,102 36,84" fill="none" stroke="#7cc3dc" stroke-width="12" stroke-linejoin="round"/>

  <!-- the lands -->
  <polygon class="land" points="20,62 28,40 48,20 78,14 104,24 96,48 62,58" fill="#5fa463"/>
  <polygon class="land" points="104,24 128,12 160,16 192,26 172,48 134,42 96,48" fill="#c98b5a"/>
  <polygon class="land" points="192,26 216,48 210,76 188,92 164,72 172,48" fill="#e3a857"/>
  <polygon class="land" points="188,92 156,104 126,98 98,108 110,76 164,72" fill="#7fb0a2"/>
  <polygon class="land" points="98,108 62,102 36,84 20,62 62,58 96,48 110,76" fill="#b7c66b"/>
  <polygon class="land" points="96,48 134,42 172,48 164,72 110,76" fill="#d9cfc0"/>

  <!-- what is on them -->
  <path class="trees" d="M40 42 l-4 7 h8 Z M50 32 l-4 7 h8 Z M60 24 l-4 7 h8 Z M54 44 l-4 7 h8 Z M68 36 l-4 7 h8 Z M78 24 l-4 7 h8 Z M80 40 l-4 7 h8 Z M66 48 l-4 7 h8 Z M90 32 l-4 7 h8 Z" fill="#2f6b45"/>
  <path class="peaks" d="M122 34 l9 -14 l9 14 Z M138 36 l11 -17 l11 17 Z M112 38 l6 -9 l6 9 Z" fill="#8f5a38"/>
  <path class="snow" d="M128 24.7 l3 -4.7 l3 4.7 Z M145.8 24 l3.2 -5 l3.2 5 Z" fill="#fff4e4"/>
  <path class="dunes" d="M178 58 q5 -5 10 0 t10 0 M182 70 q5 -5 10 0 t10 0 M176 80 q4 -4 8 0" fill="none" stroke="#b9772f" stroke-width="1.5"/>
  <path class="reeds" d="M124 88 v-6 M128 90 v-7 M132 88 v-6 M150 90 v-6 M154 92 v-7 M158 90 v-6" stroke="#3f7568" stroke-width="1.5"/>
  <path class="rows" d="M38 76 l18 -7 M42 83 l18 -7 M50 89 l18 -7 M60 95 l18 -7" stroke="#8a9a45" stroke-width="1.5"/>
  <path class="road" d="M70 88 Q86 72 116 68 T158 62 T196 48" fill="none" stroke="#fff4e4" stroke-width="2" stroke-dasharray="4 3"/>
  <path class="houses" d="M112 62 v-6 l4 -4 l4 4 v6 Z M122 66 v-7 l5 -5 l5 5 v7 Z M150 60 v-6 l4 -4 l4 4 v6 Z" fill="#a4553f"/>
  <path class="tower" d="M134 66 V52 h2 v2 h2 v-2 h2 v2 h2 v-2 h2 V66 Z" fill="#6d6a75"/>

  <!-- the coastline, on top of everything -->
  <polygon class="coast" points="20,62 28,40 48,20 78,14 104,24 128,12 160,16 192,26 216,48 210,76 188,92 156,104 126,98 98,108 62,102 36,84" fill="none" stroke="#fff4e4" stroke-width="2" stroke-linejoin="round"/>
</svg>
```

</details>

---

## You can now

- read a `viewBox` aloud, and say what it will show
- zoom in on any part of a drawing
- make a drawing fit inside its space, or fill it
- name a part of a drawing, and use it as a picture

---

## Next

Everything you've drawn so far was typed by hand. What if you had a hundred numbers to draw, and they changed every day? [Lesson 5, Build a drawing in Java: as many shapes as you have numbers](05-build-in-java.md) lets
your Java do the drawing.
