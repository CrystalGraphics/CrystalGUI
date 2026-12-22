---
title: "Introduction to SVG: draw your first circle"
description: What an SVG is, how you write one, and how to see your first drawing in the game.
sidebar_position: 1
kind: lesson
---

# Introduction to SVG: draw your first circle

The quest panel from [Introduction to CSS](../../introduction/01-introduction-to-css.md) rewards players with emeralds,
which are a picture Minecraft already has. But what if the wolves gave them something of your own, like a healing potion
in a bubbling bottle?

Then you'd have to draw it. **You won't need a paint program, because you're going to write it.** This is the potion
you'll have at the end of these six lessons. Every shape in it is a line or two of text:

<!-- remake: python tools/studio/studio.py take css/svg/introduction/06-animate-it -->

<p><img src="../../../../images/css/svg/introduction/06-animate-it/finished.webp" alt="The quest panel with a healing potion as its reward. Bubbles rise through the pink and purple liquid, the liquid rocks from side to side, and a heart beats in the middle. When the pointer reaches the strip, the bottle glows and a gold sparkle appears" width="880"></p>

This first lesson says what an SVG is, then you'll draw the first shape of that bottle.

**Get ready to:**

- find out what an SVG is, and how it's different from a PNG
- set up a drawing board in the game, which changes as soon as you save
- draw a circle, then move it and change its size

---

## What is an SVG?

Most pictures in Minecraft are **PNG** files. A PNG is like a mosaic: rows of tiny coloured squares, called pixels, and
the file says which colour each square is. From far away, you see a potion. Up close, you see squares.

**An SVG file has no squares in it. It has instructions for drawing the picture**, such as *"draw a purple circle here"*.
CrystalGUI follows them each time it needs the picture, at the size it needs. Here's the same potion as each kind of
file, first small, then enlarged:

<!-- remake: python tools/studio/studio.py take css/svg/introduction/01-introduction-to-svg -->

<p><img src="../../../../images/css/svg/introduction/01-introduction-to-svg/png-or-svg.webp" alt="Two cards. In each, a small potion bottle is beside the same bottle, much bigger. The big PNG is made of large, blocky squares. The big SVG has smooth curves and sharp edges" width="880"></p>

Small, they look almost the same. The PNG is 32 pixels wide, so making it bigger only makes its squares bigger. The SVG
is drawn again at the bigger size, so its edges stay sharp. That's what its name is about: SVG is short for *Scalable
Vector Graphics*, and *scalable* means you can make it any size.

There's a second difference, and it's the one this series is about. **An SVG remembers its shapes.** To a PNG, the heart
in the bottle is only some pink squares. To an SVG, it's still a heart, so you can recolour it, light it up or make it
beat, and leave the rest of the picture alone.

PNGs are still the right choice for some pictures:

| Use a PNG for | Use an SVG for |
|---|---|
| pixel art, such as Minecraft's own items | icons, symbols and simple drawings |
| screenshots and photos, whose millions of colours would be too much to write down | anything you need at several sizes |
| | a picture that has to change colour or move |

### How do you write a picture?

Imagine you're on the phone with a friend, and you want them to draw a purple circle. They can't see your hands, so you
need a way to say *where*. Luckily, you both have a sheet of squared paper, 120 squares across and 120 squares down. Now
you can say:

> *"Draw a circle. Put its middle 60 squares across and 60 down. Make it 40 squares from the middle to the edge. Colour
> it purple."*

That's an SVG. In the file, it looks like this:

```xml
<circle cx="60" cy="60" r="40" fill="purple"/>
```

Each part of the sentence has its place in that line:

| What you'd say | What you write |
|---|---|
| *Draw a circle.* | `<circle` starts it, and `/>` ends it |
| *Put its middle 60 squares across…* | `cx="60"`. The `c` is for *centre*, and `x` is how far across |
| *…and 60 down.* | `cy="60"`. `y` is how far down |
| *Make it 40 squares from the middle to the edge.* | `r="40"`. That distance is the circle's *radius* |
| *Colour it purple.* | `fill="purple"`. It takes the colours you know from CSS |

And here's your friend's paper, with each number marked on it:

<p><img src="../../../../images/css/svg/introduction/01-introduction-to-svg/circle-map.webp" alt="A purple circle on a grid numbered from 0 to 120. A dashed line runs from the left edge to the circle's middle, labelled cx = 60, and another from the top edge, labelled cy = 60. A white line from the middle to the edge of the circle is labelled r = 40" width="560"></p>

**Both numbers are counted from the top-left corner of the paper.** So a bigger `cy` is further *down*, not up. If you've
drawn graphs at school, that's upside down, so it can take a while to get used to.

Each setting, such as `r="40"`, is called an **attribute**: a name, an equals sign, and a value in quotes. You can write
them in any order.

That's enough to draw with. Let's get you some paper.

---

## What you need

- **The finished quest panel** from
  [Lesson 9 of Introduction to CSS](../../introduction/09-finish-the-quest-panel.md). If you don't have it, start from
  [its whole mod](../../../../examples/css/introduction/09-finish-the-quest-panel/).
- **An editor that can save plain text**, such as the one you write your Java in. A paint program can't open these files
  as text.

---

## 1. Set up your drawing board

This step is setup, not drawing. You could check your drawing in the quest panel, but there it's as small as an emerald.
So let's make a second window that shows it big, with the squared paper behind it. You only do this once, and you won't
change these files again.

**First, the window.** Put this in `src/main/java/com/example/wolfquest/DrawingBoard.java`:

```java
package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;
import com.crystalgui.ui.dom.UIElement;

public final class DrawingBoard {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:drawing")
            .title("Drawing board")
            .window(w -> w.size(440, 440))
            .sheet("wolfquest:drawing")
            .routes(r -> r.page("main", app -> new UIElement().addClass("board")))
            .start("main")
            .build();

    private DrawingBoard() {
    }
}
```

It's an app like *Wolf quest*, only smaller. Its page is one empty element with the class `board`, so it doesn't need a
Java class of its own.

**Add it to the launcher.** In `WolfQuestPlugin.java`, put this line below the one that adds `WolfQuest.APP`:

```java
        add.application(DrawingBoard.APP);
```

**Then its stylesheet.** Put this in `src/main/resources/assets/wolfquest/ui/styles/drawing.css`:

```css
/* Your drawing, with the numbered grid behind it */

.board {
    width: 100%;
    height: 100%;
    background: url("wolfquest:textures/gui/potion.svg"), url("wolfquest:textures/gui/grid.svg"), #1b140e;
    background-size: contain;
    background-position: center;
    background-repeat: no-repeat;
}
```

The background has three layers, and the first one is in front: your drawing, then the squared paper, then a dark
colour. `contain` makes both pictures as big as the window allows, without stretching them.

**Now the paper.** Put this in `src/main/resources/assets/wolfquest/textures/gui/grid.svg`:

<details>
<summary><code>grid.svg</code>, to copy</summary>

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 120 120">
  <defs>
    <pattern id="squares" width="10" height="10" patternUnits="userSpaceOnUse">
      <path d="M10 0 H0 V10" fill="none" stroke="#4a3b2a" stroke-width="0.5"/>
    </pattern>
  </defs>
  <rect width="120" height="120" fill="url(#squares)"/>
  <g font-size="4.5" fill="#b8a88f">
    <text x="0.8" y="4.5">0</text>
    <text x="20.8" y="4.5">20</text>
    <text x="40.8" y="4.5">40</text>
    <text x="60.8" y="4.5">60</text>
    <text x="80.8" y="4.5">80</text>
    <text x="100.8" y="4.5">100</text>
    <text x="0.8" y="24.5">20</text>
    <text x="0.8" y="44.5">40</text>
    <text x="0.8" y="64.5">60</text>
    <text x="0.8" y="84.5">80</text>
    <text x="0.8" y="104.5">100</text>
  </g>
</svg>
```

</details>

Yes, that's an SVG too, and somebody wrote it by hand. You don't have to understand it today. Come back to it after
[Lesson 4](04-colours-and-gradients.md), and you'll be able to read nearly all of it.

**Last, your own drawing.** Put this in `src/main/resources/assets/wolfquest/textures/gui/potion.svg`. We'll call it
`potion.svg` from now on:

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 120 120">
</svg>
```

This is the empty sheet of paper. Everything you draw goes between these two lines, and each has a job:

- **`<svg …>` starts the drawing, and `</svg>` ends it.** The slash means *end*.
- **`viewBox="0 0 120 120"` is the paper.** It starts at 0 across and 0 down, and it's 120 wide and 120 high. We chose
  120 because it's easy to halve and to share out. The squares aren't pixels: if the drawing is 480 pixels wide on the
  screen, each square is 4 pixels wide.
- **`xmlns="…"` says that this file is an SVG.** It looks like a web address, but nothing is downloaded. Copy it exactly,
  and then you can forget it.

You added a Java class, so start the game again. Then press **left Alt**, open the launcher, and choose **Drawing
board**.

**You should see:** a window with empty squared paper. The numbers along the top and down the left side are the ones
you'll use for *across* and *down*. Each square of the grid is 10 of your paper's squares wide.

<p><img src="../../../../images/css/svg/introduction/01-introduction-to-svg/empty-board.webp" alt="A window called Drawing board, with a dark grid in it. The numbers 0, 20, 40, 60, 80 and 100 are along the top and down the left side" width="560"></p>

**If you don't:**

- **Drawing board isn't in the launcher:** check the line you added to `WolfQuestPlugin.java`, then restart the game.
- **The window is dark, with no grid:** look in the log for `could not be read`. It names the file that CrystalGUI
  couldn't find or understand. Check its folder and its name, `textures/gui/grid.svg`.

---

## 2. Draw a circle

You have paper, and you already know the instruction. Put it between the two lines of `potion.svg`, and save the file.
Leave the game running:

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 120 120">
  <circle cx="60" cy="60" r="40" fill="purple"/>
</svg>
```

The two spaces at the start of the line don't change the drawing. They only show you that the circle is *inside* the
`svg`, just as you indent the lines inside a CSS rule.

**You should see:** a purple circle in the middle of the paper, without restarting the game. Check it against the grid:
it goes from 20 to 100 across, because its middle is at 60 and it reaches 40 each way.

<p><img src="../../../../images/css/svg/introduction/01-introduction-to-svg/first-circle.webp" alt="The Drawing board window with a big purple circle in the middle of the grid, from 20 to 100 across and down" width="560"></p>

**If you don't:** look in the game's log for `[hot reload] wolfquest:textures/gui/potion.svg`.

- **If it's there,** CrystalGUI has read your file. Look for a line saying `svg is not well formed` too. That means it
  couldn't follow the text: check that every quote has a partner, and that the circle ends with `/>`.
- **If it isn't there,** make sure you saved the right `potion.svg`.

That's your first drawing. You typed one line of text, and there's a picture in the game.

---

## 3. Make room for the neck

A bottle needs a neck and a cork, and this circle leaves no room above it. So it has to move down, and be a little
smaller.

Before you change anything, **guess which two numbers you need**. Then replace your circle with this one, and save:

```xml
  <circle cx="60" cy="76" r="36" fill="purple"/>
```

`cy` is 76 now, so the middle is 16 lower. `r` is 36, so the circle reaches 4 less in every direction. We left `cx`
alone, and that's why it's still in the middle from left to right.

**You should see:** the circle drops towards the bottom of the paper. It goes from 40 down to 112, which leaves 40 empty
above it for a neck.

| `cy="60" r="40"` | `cy="76" r="36"` |
|:---:|:---:|
| <img src="../../../../images/css/svg/introduction/01-introduction-to-svg/first-circle.webp" alt="The Drawing board window with a big purple circle in the middle of the grid, from 20 to 100 across and down" width="430"> | <img src="../../../../images/css/svg/introduction/01-introduction-to-svg/moved-down.webp" alt="The same window. The circle is a little smaller and lower, from 40 to 112 down, with empty paper above it" width="430"> |

**If you don't:** if the circle moved sideways, you changed `cx`. If it moved up, `cy` got smaller instead of bigger.

---

## Try it yourself

1. Brewing is best done at night. **Draw a small moon in the top-right corner of the paper:** its middle is 100 across
   and 20 down, it's 12 from the middle to the edge, and its colour is `khaki`, a pale yellow.
2. Without saving it, read this line. **What would it draw?**

```xml
  <circle cx="0" cy="0" r="30" fill="gold"/>
```

<details>
<summary>Answer</summary>

**1.** Add this below your purple circle:

```xml
  <circle cx="100" cy="20" r="12" fill="khaki"/>
```

**You should see:** a pale yellow moon in the corner, and your purple circle where it was.

**If you don't:** check that the line is above `</svg>`. Anything after it isn't part of the drawing.

<p><img src="../../../../images/css/svg/introduction/01-introduction-to-svg/answer-moon.webp" alt="The purple circle at the bottom of the grid, and a small pale yellow circle in the top-right corner" width="430"></p>

**2.** A gold *quarter* of a circle in the top-left corner. Its middle is exactly on the corner of the paper, so most of
the circle is off the paper, and that part is cut off.

Before the next lesson, delete the moon, so your drawing matches the pictures again.

</details>

---

## The files

This is the whole mod as it should be now, without the change from *Try it yourself*:
[01-introduction-to-svg](../../../../examples/css/svg/introduction/01-introduction-to-svg/).
If your circle looks different, compare your files with these. The mod's [README](../../../../examples/css/svg/introduction/01-introduction-to-svg/README.md) says how to run it, and what hasn't been tested.

| File | What it does | Since *Introduction to CSS* |
|---|---|---|
| [potion.svg](../../../../examples/css/svg/introduction/01-introduction-to-svg/src/main/resources/assets/wolfquest/textures/gui/potion.svg) | is your drawing | **new** |
| [grid.svg](../../../../examples/css/svg/introduction/01-introduction-to-svg/src/main/resources/assets/wolfquest/textures/gui/grid.svg) | is the numbered grid behind it | **new** |
| [drawing.css](../../../../examples/css/svg/introduction/01-introduction-to-svg/src/main/resources/assets/wolfquest/ui/styles/drawing.css) | is the drawing board's stylesheet | **new** |
| [DrawingBoard.java](../../../../examples/css/svg/introduction/01-introduction-to-svg/src/main/java/com/example/wolfquest/DrawingBoard.java) | sets up the drawing board | **new** |
| [WolfQuestPlugin.java](../../../../examples/css/svg/introduction/01-introduction-to-svg/src/main/java/com/example/wolfquest/WolfQuestPlugin.java) | adds both apps to the launcher | **changed** |
| [quest.css](../../../../examples/css/svg/introduction/01-introduction-to-svg/src/main/resources/assets/wolfquest/ui/styles/quest.css) | is the quest panel's stylesheet | the same |
| [QuestPage.java](../../../../examples/css/svg/introduction/01-introduction-to-svg/src/main/java/com/example/wolfquest/QuestPage.java) | makes the quest panel | the same |
| [WolfQuest.java](../../../../examples/css/svg/introduction/01-introduction-to-svg/src/main/java/com/example/wolfquest/WolfQuest.java) | sets up the quest's app | the same |
| [com.crystalgui.CrystalGuiPlugin](../../../../examples/css/svg/introduction/01-introduction-to-svg/src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin) | tells CrystalGUI to use `WolfQuestPlugin` | the same |
| [mods.toml](../../../../examples/css/svg/introduction/01-introduction-to-svg/src/main/resources/META-INF/mods.toml) | tells Forge about the mod | the same |
| [pack.mcmeta](../../../../examples/css/svg/introduction/01-introduction-to-svg/src/main/resources/pack.mcmeta) | lets Minecraft load the mod's `assets` folder | the same |

The files that set up the project are the same as in *Introduction to CSS*:
[build.gradle.kts](../../../../examples/css/svg/introduction/01-introduction-to-svg/build.gradle.kts),
[settings.gradle.kts](../../../../examples/css/svg/introduction/01-introduction-to-svg/settings.gradle.kts),
[gradle.properties](../../../../examples/css/svg/introduction/01-introduction-to-svg/gradle.properties),
[gradlew](../../../../examples/css/svg/introduction/01-introduction-to-svg/gradlew),
[gradlew.bat](../../../../examples/css/svg/introduction/01-introduction-to-svg/gradlew.bat),
[gradle-wrapper.jar](../../../../examples/css/svg/introduction/01-introduction-to-svg/gradle/wrapper/gradle-wrapper.jar),
[gradle-wrapper.properties](../../../../examples/css/svg/introduction/01-introduction-to-svg/gradle/wrapper/gradle-wrapper.properties),
[.gitignore](../../../../examples/css/svg/introduction/01-introduction-to-svg/.gitignore).

The *Try it yourself* answer is in its own
[potion.svg](../../../../examples/css/svg/introduction/try-it-yourself/01-introduction-to-svg/src/main/resources/assets/wolfquest/textures/gui/potion.svg),
outside the mod.

---

## You can now

- **say what an SVG is**, and when it's a better choice than a PNG
- **draw a circle**, and put it exactly where you want it
- **see your drawing change in the game** each time you save

---

## Next

One circle is a ball, not a bottle. In
[Lesson 2: Simple shapes: draw with circles, rectangles and lines](02-simple-shapes.md), you'll add the bubbles, a glass
neck and a cork, and find out how to choose which shape is in front.
