---
title: Get the drawing board
description: Copy the drawing board that the core lessons start from, with one drawing on it that your CSS and your Java can reach.
sidebar_position: 1
kind: task
---

# Get the drawing board

<!-- remake: python tools/studio/studio.py take svg/core/00-get-the-drawing-board -->

<p><img src="../../../images/svg/core/00-get-the-drawing-board/board.webp" alt="A window called Drawing board, with one gold circle in the middle of a dark numbered grid" width="560"></p>

The **drawing board** is a small Minecraft mod with one app in it: a window with a drawing on squared paper. It's the board you drew your
potion on in [Introduction to SVG](../introduction/01-introduction-to-svg.md), with one change that makes all the difference. **The drawing
is on the page now,** so your stylesheet and your Java can reach the shapes inside it.

Many of [the core lessons](README.md) start from a fresh copy of it. Each one changes it, and leaves nothing that another lesson needs, so
you can open them in any order. The other lessons build something of their own, and come with their own small mod.

---

## What you need

- **[Introduction to SVG](../introduction/01-introduction-to-svg.md), finished.** The lessons use the shapes, paths and gradients it
  teaches.
- **A Minecraft mod project that can run CrystalGUI,** such as the Introduction's. The board's
  [README](../../../examples/svg/core/starter/README.md) says which version it's set up for.

---

## The whole example

The board is in its own folder: [starter](../../../examples/svg/core/starter/). **Copy the whole folder to a new place before you start a
lesson,** such as `wolfquest-viewbox`, so that each one starts from a copy with nothing else in it.

You'll only change three of its files:

| File | What it is |
|---|---|
| `drawing.svg` | the drawing |
| `drawing.css` | the stylesheet |
| `BoardPage.java` | the page that the drawing is on |

Here they are, whole. Each lesson uses only their names from here on:

<details>
<summary><code>src/main/resources/assets/wolfquest/textures/gui/drawing.svg</code></summary>

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 120 120">
  <circle class="dot" cx="60" cy="60" r="30" fill="gold"/>
</svg>
```

</details>

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/drawing.css</code></summary>

```css
/* The drawing, and the numbered grid behind it */

.board {
    width: 100%;
    height: 100%;
    background: url("wolfquest:textures/gui/grid.svg"), #1b140e;
    background-size: contain;
    background-position: center;
    background-repeat: no-repeat;
}

.drawing {
    width: 100%;
    height: 100%;
}
```

</details>

<details>
<summary><code>src/main/java/com/example/wolfquest/BoardPage.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;

public final class BoardPage extends UIElement {

    private final SvgElement drawing = new SvgElement("wolfquest:textures/gui/drawing.svg");

    public BoardPage() {
        addClass("board");
        drawing.addClass("drawing");

        append(drawing);
    }
}
```

</details>

**These three only set the mod up,** so you won't have to change them:

<details>
<summary><code>src/main/resources/assets/wolfquest/textures/gui/grid.svg</code></summary>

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

<details>
<summary><code>src/main/java/com/example/wolfquest/DrawingBoard.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class DrawingBoard {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:drawing")
            .title("Drawing board")
            .window(w -> w.size(440, 440))
            .sheet("wolfquest:drawing")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new BoardPage()))
            .start("main")
            .build();

    private DrawingBoard() {
    }
}
```

</details>

<details>
<summary><code>src/main/java/com/example/wolfquest/WolfQuestPlugin.java</code></summary>

```java
package com.example.wolfquest;

import com.crystalgui.CrystalGuiPlugin;

public final class WolfQuestPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(DrawingBoard.APP);
    }
}
```

</details>

<details>
<summary><code>src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin</code></summary>

```text
com.example.wolfquest.WolfQuestPlugin
```

</details>

Start the game, press **left Alt**, open CrystalGUI's launcher, and choose **Drawing board**.

**You should see:** a gold circle in the middle of the grid, as in the picture at the top.

**If you don't:**

- **The grid is there, but the circle isn't:** look in the log for `could not be read`, or `svg is not well formed`. The first names a file
  that isn't where it should be. The second names the line with a mistake in it.
- **The window is a plain dark colour:** the stylesheet has loaded, and `grid.svg` hasn't. Check that it's in `textures/gui`.
- **It's your potion from the Introduction:** you've started the old mod. Check which folder you ran the game from.

---

## How it works

### The drawing is an element

In the Introduction, the potion was one of the board's backgrounds. A background is only a picture, so nothing could reach into it. Here, this
line in `BoardPage.java` puts the drawing on the page:

```java
    private final SvgElement drawing = new SvgElement("wolfquest:textures/gui/drawing.svg");
```

An **`SvgElement`** is an element, just like a `Button` or a `UIText`. The page holds it with `append(drawing)`, and it holds the shapes:

```text
.board              the page, with the grid as its background
└─ .drawing         the SvgElement
   └─ .dot          the gold circle
```

So a rule can choose a shape by its class, as you did with the potion on your quest panel. Try it: add this to `drawing.css`, save, and
point at the circle.

```css
.dot:hover {
    fill: white;
}
```

<p><img src="../../../images/svg/core/00-get-the-drawing-board/hover.webp" alt="The pointer moves onto the gold circle, and it turns white. It turns gold again when the pointer leaves" width="400"></p>

### Where your Java goes

Some lessons write Java too. There are only two places for it, and they're both in `BoardPage.java`:

- **What happens once, when the window opens,** goes in `public BoardPage()`. That's the page's **constructor**: Java runs it from top to
  bottom to make the page.
- **What happens later,** such as when somebody clicks, goes in a method of its own, under the constructor.

`drawing` is made above the constructor because both of them need it. It's a **field**, so the page keeps it for as long as the window is open.

### What changes while the game runs

| You save | What happens |
|---|---|
| `drawing.svg` | the drawing changes at once |
| `drawing.css` | the look changes at once |
| a `.java` file | nothing, until you start the game again |

### What's changed since the Introduction

| On the Introduction's board | On this one | Why |
|---|---|---|
| the drawing was a `background` | it's an `SvgElement`, in front of the grid | CSS and Java can reach its shapes |
| the page was an empty element, made in `DrawingBoard.java` | it's a class of its own, `BoardPage` | there's a place for your Java |
| the drawing was `potion.svg` | it's `drawing.svg`, with one circle in it | each lesson draws something else |
| the mod had the quest panel too | it only has the board | there's less in the way |

---

## Variations

### Look at the drawing without the grid

The grid is only there to count with. To see your drawing on its own, take it out of `drawing.css`, and leave the dark brown:

```css
.board {
    width: 100%;
    height: 100%;
    background: #1b140e;
}
```

Put the old rule back when you want to count again.

---

## Related guides

- [Put the drawing on your page and style it with CSS](../introduction/08-put-it-on-your-page.md) is where you first used an `SvgElement`.
- [Lesson 1, SVG and CSS: who decides what](01-svg-and-css.md) is the best lesson to start with.
- [SVG in Java](../reference/java.md) has everything an `SvgElement` can do.
