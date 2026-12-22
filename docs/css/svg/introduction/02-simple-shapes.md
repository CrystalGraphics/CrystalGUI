---
title: "Simple shapes: draw with circles, rectangles and lines"
description: Build a whole potion bottle from circles, rectangles and one line, and choose which shape is in front.
sidebar_position: 2
kind: lesson
---

# Simple shapes: draw with circles, rectangles and lines

You have one purple circle on your squared paper, with room above it. Nobody would call it a bottle yet, though. In this
lesson, you'll turn it into one, and you only need two more kinds of shape: a rectangle and a line.

<!-- remake: python tools/studio/studio.py take css/svg/introduction/02-simple-shapes -->

<p><img src="../../../../images/css/svg/introduction/02-simple-shapes/shine.webp" alt="The Drawing board with a potion bottle made of simple shapes: a round purple body with three pink bubbles and a white shine, a light blue neck, a white lip and a brown cork" width="560"></p>

**Get ready to:**

- choose which shape is in front of which
- draw rectangles, and round their corners
- draw a line, and choose its colour, thickness and ends

---

## What you need

- **Your drawing board, open in the game**, and `potion.svg` open in your editor. If you don't have them yet, do
  [Lesson 1: Introduction to SVG: draw your first circle](01-introduction-to-svg.md) first.

---

## 1. Put bubbles in the potion

A potion that doesn't bubble is only juice. Bubbles are circles, so you can already draw them. Add these three below
your purple circle, before `</svg>`:

```xml
  <circle cx="46" cy="92" r="4" fill="violet"/>
  <circle cx="74" cy="94" r="3" fill="violet"/>
  <circle cx="66" cy="82" r="5" fill="violet"/>
```

They're drawn on top of the purple circle, because **an SVG is drawn from the top of the file to the bottom.** It's like
sticking paper shapes on a page: each new one goes over the ones that are already there. So the last shape in the file
is the one in front.

**You should see:** three pink bubbles inside the purple circle.

<p><img src="../../../../images/css/svg/introduction/02-simple-shapes/bubbles.webp" alt="The purple circle with three small pink circles inside it" width="430"></p>

Now try what happens the other way round. Move the purple circle's line **below** the three bubbles. **Before you save,
guess what you'll see:**

<p><img src="../../../../images/css/svg/introduction/02-simple-shapes/order.webp" alt="Two drawings. With the bubbles last in the file, they're in front of the purple circle. With the purple circle last, only the purple circle can be seen" width="880"></p>

The bubbles are still there, but the big circle went on the page after them and covered them up. Move its line back to
the top.

**If you don't:** if the bubbles don't appear at all, check that your three lines are below the purple circle's line and
above `</svg>`.

There's no `z-index` in a drawing. When you want something in front, move its line down.

---

## 2. Give the bottle a neck

The neck is a rectangle, which SVG calls `rect`. It comes out of the top of the bottle, and should look as if it goes
*behind* the round part. You know how to do that now. Add it **above** the purple circle's line:

```xml
  <rect x="48" y="22" width="24" height="24" fill="lightblue"/>
```

A circle is placed by its middle. **A rectangle is placed by its top-left corner**: `x` is how far across that corner is,
and `y` is how far down. `width` and `height` are its size, counted in the same squares:

<p><img src="../../../../images/css/svg/introduction/02-simple-shapes/rect-map.webp" alt="A light blue square on the numbered grid. Its top-left corner is marked with x = 48 and y = 22, and its sides with width = 24 and height = 24" width="560"></p>

Where did 48 come from? The middle of the bottle is 60, and the neck is 24 wide. Half of that goes on each side, so the
left side is at 60 − 12, which is **48**. You'll do this sum for every rectangle that has to be in the middle.

**You should see:** a pale blue neck standing on the bottle. It's as wide as it is tall, but its bottom end is behind
the purple circle, so it looks shorter.

<p><img src="../../../../images/css/svg/introduction/02-simple-shapes/neck.webp" alt="The purple circle with its bubbles, and a light blue rectangle standing on top of it" width="430"></p>

**If you don't:** if the neck covers the top of the purple circle, its line is below the circle's. Move it up.

---

## 3. Add a lip and a cork

An open bottle spills, so let's close it. A real bottle has a thicker ring round its mouth, called a lip, and a cork
stuck into it. Both are rectangles, but glass and cork don't have corners sharp enough to cut yourself on.

Add the cork **above** the neck:

```xml
  <rect x="51" y="5" width="18" height="14" rx="3" fill="peru"/>
```

And the lip **below** the neck:

```xml
  <rect x="42" y="16" width="36" height="9" rx="4" fill="white"/>
```

`rx` rounds the corners, like [border-radius](../../reference/borders/borders-and-corners.md#border-radius) does in CSS. With `rx="4"`, each
corner's curve starts 4 squares before the corner. Here's the lip with three different ones:

<p><img src="../../../../images/css/svg/introduction/02-simple-shapes/round-corners.webp" alt="The white lip three times: with sharp corners, with slightly round corners, and with ends that are nearly half circles" width="880"></p>

The lip is only 9 high, so 4 already makes its ends nearly round.

**You should see:** a white lip round the top of the neck, with a brown cork coming out of it. The bottom of the cork is
behind the lip, so it looks as if it's really in there.

<p><img src="../../../../images/css/svg/introduction/02-simple-shapes/corked.webp" alt="The bottle now has a white lip with round ends, and a brown cork behind it" width="430"></p>

**If you don't:** if you can see the whole cork, with its bottom edge in front of the lip, the cork's line is below the
lip's. In the file, the cork comes first, then the neck, then the lip.

Take a moment to look at that. It's four circles and three rectangles, and you'd know what it was from across the
room.

---

## 4. Make the glass shine

The bottle looks flat, more like a sticker than glass. Artists fix that with one small trick: a white mark where the
light hits it. We'll draw that with a line. Add this at the very end, above `</svg>`, so it's in front of everything:

```xml
  <line x1="36" y1="66" x2="33" y2="78" stroke="white" stroke-width="5" stroke-linecap="round"/>
```

A line goes from one point to another, so it needs two of them. `x1` and `y1` say where it starts, 36 across and 66 down.
`x2` and `y2` say where it ends, 33 across and 78 down.

The other three attributes are about the **stroke**, the mark a pen leaves as it follows the line:

- **`stroke`** is the pen's colour. A line has no inside, so `fill` has nothing to colour, and without a `stroke` you
  wouldn't see the line at all.
- **`stroke-width`** is how thick the pen is: 5 squares.
- **`stroke-linecap`** is the shape of the line's two ends. `round` adds half a circle to each one:

<p><img src="../../../../images/css/svg/introduction/02-simple-shapes/line-ends.webp" alt="The same thick white line twice. The first has flat ends, and the second has round ends and is a little longer" width="880"></p>

**You should see:** a short white shine on the left side of the bottle. It leans a little, to follow the curve of the
glass.

| Without the shine | With it |
|:---:|:---:|
| <img src="../../../../images/css/svg/introduction/02-simple-shapes/corked.webp" alt="The bottle with its cork, without a shine" width="430"> | <img src="../../../../images/css/svg/introduction/02-simple-shapes/shine.webp" alt="The same bottle with a short white line on its left side" width="430"> |

**If you don't:** check that you wrote `stroke="white"`, not `fill="white"`. The log has no message about that, because a
line with a fill and no stroke isn't a mistake. It's only invisible.

You've drawn a potion bottle out of eight lines of text. Here's the whole of it, from the back to the front:

| | Line | What it is |
|---|---|---|
| back | `<rect … fill="peru"/>` | the cork |
| | `<rect … fill="lightblue"/>` | the neck |
| | `<rect … fill="white"/>` | the lip |
| | `<circle … fill="purple"/>` | the bottle |
| | three `<circle … fill="violet"/>` | the bubbles |
| front | `<line … stroke="white" …/>` | the shine |

SVG has three more simple shapes, for ovals and for shapes with straight sides.
[SVG shapes](../reference/shapes.md) shows them all.

---

## Try it yourself

Your potion floats in the air. **Put a wooden shelf under it:** a rectangle that's 100 wide and 6 high, with corners
rounded by 3, in the colour `sienna`. Its top should touch the bottom of the bottle, and it should be in the middle of
the paper.

You'll need two sums. The bottle's middle is 76 down, and its `r` is 36. The middle of the paper is 60 across.

<details>
<summary>Answer</summary>

```xml
  <rect x="10" y="112" width="100" height="6" rx="3" fill="sienna"/>
```

The bottle ends at 76 + 36, which is **112** down, so that's where the shelf's top is. The shelf is 100 wide, so its left
side is at 60 − 50, which is **10**. It doesn't matter where its line goes in the file, because it doesn't cover
anything.

**You should see:** the bottle standing on a brown shelf.

**If you don't:** if the shelf is too far to the right, you gave `x` the shelf's middle. A rectangle's `x` is its left
side.

<p><img src="../../../../images/css/svg/introduction/02-simple-shapes/answer-shelf.webp" alt="The bottle standing on a wide brown shelf with round ends" width="430"></p>

Before the next lesson, delete the shelf, so your drawing matches the pictures again.

</details>

---

## The files

This is the whole mod as it should be now, without the change from *Try it yourself*:
[02-simple-shapes](../../../../examples/css/svg/introduction/02-simple-shapes/).
If your bottle looks different, compare your `potion.svg` with this one, line by line. The mod's [README](../../../../examples/css/svg/introduction/02-simple-shapes/README.md) says how to run it, and what hasn't been tested.

| File | What it does | Since the last lesson |
|---|---|---|
| [potion.svg](../../../../examples/css/svg/introduction/02-simple-shapes/src/main/resources/assets/wolfquest/textures/gui/potion.svg) | is your drawing | **changed** |
| [grid.svg](../../../../examples/css/svg/introduction/02-simple-shapes/src/main/resources/assets/wolfquest/textures/gui/grid.svg) | is the numbered grid behind it | the same |
| [drawing.css](../../../../examples/css/svg/introduction/02-simple-shapes/src/main/resources/assets/wolfquest/ui/styles/drawing.css) | is the drawing board's stylesheet | the same |
| [quest.css](../../../../examples/css/svg/introduction/02-simple-shapes/src/main/resources/assets/wolfquest/ui/styles/quest.css) | is the quest panel's stylesheet | the same |
| [DrawingBoard.java](../../../../examples/css/svg/introduction/02-simple-shapes/src/main/java/com/example/wolfquest/DrawingBoard.java) | sets up the drawing board | the same |
| [QuestPage.java](../../../../examples/css/svg/introduction/02-simple-shapes/src/main/java/com/example/wolfquest/QuestPage.java) | makes the quest panel | the same |
| [WolfQuest.java](../../../../examples/css/svg/introduction/02-simple-shapes/src/main/java/com/example/wolfquest/WolfQuest.java) | sets up the quest's app | the same |
| [WolfQuestPlugin.java](../../../../examples/css/svg/introduction/02-simple-shapes/src/main/java/com/example/wolfquest/WolfQuestPlugin.java) | adds both apps to the launcher | the same |
| [com.crystalgui.CrystalGuiPlugin](../../../../examples/css/svg/introduction/02-simple-shapes/src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin) | tells CrystalGUI to use `WolfQuestPlugin` | the same |
| [mods.toml](../../../../examples/css/svg/introduction/02-simple-shapes/src/main/resources/META-INF/mods.toml) | tells Forge about the mod | the same |
| [pack.mcmeta](../../../../examples/css/svg/introduction/02-simple-shapes/src/main/resources/pack.mcmeta) | lets Minecraft load the mod's `assets` folder | the same |

The files that set up the project are the same as in the last lesson:
[build.gradle.kts](../../../../examples/css/svg/introduction/02-simple-shapes/build.gradle.kts),
[settings.gradle.kts](../../../../examples/css/svg/introduction/02-simple-shapes/settings.gradle.kts),
[gradle.properties](../../../../examples/css/svg/introduction/02-simple-shapes/gradle.properties),
[gradlew](../../../../examples/css/svg/introduction/02-simple-shapes/gradlew),
[gradlew.bat](../../../../examples/css/svg/introduction/02-simple-shapes/gradlew.bat),
[gradle-wrapper.jar](../../../../examples/css/svg/introduction/02-simple-shapes/gradle/wrapper/gradle-wrapper.jar),
[gradle-wrapper.properties](../../../../examples/css/svg/introduction/02-simple-shapes/gradle/wrapper/gradle-wrapper.properties),
[.gitignore](../../../../examples/css/svg/introduction/02-simple-shapes/.gitignore).

The *Try it yourself* answer is in its own
[potion.svg](../../../../examples/css/svg/introduction/try-it-yourself/02-simple-shapes/src/main/resources/assets/wolfquest/textures/gui/potion.svg),
outside the mod.

---

## You can now

- **draw circles, rectangles and lines** wherever you want them
- **decide which shape is in front**, by the order of the lines in the file
- **round a rectangle's corners**, and draw with a stroke instead of a fill

---

## Next

Look at your potion's surface. It's round at the top, because the liquid is only a circle, and real liquid doesn't do
that. No circle or rectangle can draw a wave, a heart or a star. In [Lesson 3: Paths: draw any shape](03-paths.md), you'll
meet the one shape that can draw all of them.
