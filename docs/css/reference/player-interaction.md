---
title: Player interaction
description: Every value for what players can click, resize and reach with the Tab key.
sidebar_position: 20
kind: reference
---

# Player interaction

<!-- remake: python tools/studio/studio.py take css/reference/player-interaction -->

Most of CSS is about how your UI looks. These few properties are about how it behaves under someone's hands:

- **Can they click it?** A sparkle drawn over a button shouldn't swallow the click: [pointer-events](#pointer-events).
- **Is it switched off?** A shop that hasn't opened yet shouldn't answer at all: [interactivity](#interactivity).
- **Can they make it bigger?** A notes panel they can drag out by its corner: [resize](#resize).
- **Where does Tab take them?** The order the keyboard moves through your buttons: [reading-flow](#reading-flow) and
  [reading-order](#reading-order).

### Things you can make

Here's the pointer going to the same button four times. A button that hears it turns green:

<p><img src="../../../images/css/reference/player-interaction/make.webp" alt="Four buttons with the pointer moving onto each. A plain Claim button turns green. The same button under a sparkle layer stays grey. With pointer-events none on the sparkle layer, it turns green again. A faded Buy button that is inert stays grey" width="880"></p>

- **A normal button:** nothing special. It turns green under the pointer.
- **With a sparkle on top:** the sparkle is an element lying over the button, so it takes the pointer and the button never hears about it.
- **Letting the pointer through:** `pointer-events: none` on the sparkle, and the button works again.
- **Switched off:** `interactivity: inert` turns it off completely. Fade it as well, so players can tell.

<details>
<summary>The CSS for these</summary>

**A normal button**

```css
.wrap {
    position: relative;
    width: 232px; height: 74px;
    justify-content: center;
}
.hit {
    height: 74px;
    align-items: center; justify-content: center;
    border-radius: 20px; background: #3b475c;
    transition: background-color 0.25s;
}
.hit:hover { background: #3f8f5f; }
.hit text { font-size: 22px; font-weight: bold; }
```

**With a sparkle on top**

```css
.wrap {
    position: relative;
    width: 232px; height: 74px;
    justify-content: center;
}
.hit {
    height: 74px;
    align-items: center; justify-content: center;
    border-radius: 20px; background: #3b475c;
    transition: background-color 0.25s;
}
.hit:hover { background: #3f8f5f; }
.hit text { font-size: 22px; font-weight: bold; }
.over {
    position: absolute; inset: 0; z-index: 1;
    align-items: flex-end; justify-content: center;
    padding-right: 22px;
    border-radius: 20px; background: rgb(255 255 255 / 9%);
}
.over text { font-size: 30px; }
```

**Letting the pointer through**

```css
.wrap {
    position: relative;
    width: 232px; height: 74px;
    justify-content: center;
}
.hit {
    height: 74px;
    align-items: center; justify-content: center;
    border-radius: 20px; background: #3b475c;
    transition: background-color 0.25s;
}
.hit:hover { background: #3f8f5f; }
.hit text { font-size: 22px; font-weight: bold; }
.over {
    position: absolute; inset: 0; z-index: 1;
    align-items: flex-end; justify-content: center;
    padding-right: 22px;
    border-radius: 20px; background: rgb(255 255 255 / 9%);
    pointer-events: none;
}
.over text { font-size: 30px; }
```

**Switched off**

```css
.wrap {
    position: relative;
    width: 232px; height: 74px;
    justify-content: center;
}
.hit {
    height: 74px;
    align-items: center; justify-content: center;
    border-radius: 20px; background: #3b475c;
    transition: background-color 0.25s;
}
.hit:hover { background: #3f8f5f; }
.hit text { font-size: 22px; font-weight: bold; }
.wrap { interactivity: inert; opacity: 0.45; }
```

</details>

---

## pointer-events

Lets the pointer go through an element to whatever is behind it.

A see-through pane lies over a button. The button changes colour when the pointer is on it. With `auto`, the pane takes
the pointer, so the button never changes. With `none`, the pointer goes through:

<img src="../../../images/css/reference/player-interaction/pointer-events.webp" alt="A clip of two buttons, each under a faint pane. The pointer moves onto the first and nothing changes. It moves onto the second and the button lights up" width="880">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.spot {
    width: 220px; height: 90px;
    align-items: center; justify-content: center;
}
.btn {
    width: 140px; height: 48px;
    align-items: center; justify-content: center;
}
.pane {
    position: absolute; left: 10px; top: 10px;
    width: 200px; height: 70px;
}
.two .pane { pointer-events: none; }
```

</details>

```css
.shine {
    pointer-events: none;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | the element takes clicks and `:hover` | `pointer-events: auto` |
| `none` | clicks and `:hover` go to whatever is behind it | `pointer-events: none` |
| `painted`, `fill`, `stroke`, `all`, `bounding-box` | for a shape in an SVG: which part of it takes clicks. Its painted parts, its inside, its line, both whether they're painted or not, or the whole rectangle round it. On any other element they're the same as `auto` | `pointer-events: stroke` |
| `visiblepainted`, `visiblefill`, `visiblestroke` | the same as `painted`, `fill` and `stroke`, but only while the shape is visible | `pointer-events: visiblefill` |

**How it combines:** it's inherited, so the elements inside let the pointer through too, unless one of them has
`pointer-events: auto`. The element still looks the same.

**Default:** `auto` · **Inherited:** yes · **Animates:** no

---

## interactivity

Switches an element and everything inside it off: players can't click it, point at it or reach it with Tab.

```css
.shop.closed {
    interactivity: inert;
}
```

The shop looks the same, and nothing in it answers. Fade it too, so players can tell.

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | works as usual | `interactivity: auto` |
| `inert` | takes no pointer and no focus. It's what Java's `setInert(true)` does | `interactivity: inert` |

**How it combines:** unlike [pointer-events](#pointer-events), it takes the keyboard away too. A child can switch itself
back on with `auto`, which it can't if Java made its container inert.

**Default:** `auto` · **Inherited:** yes · **Animates:** no

---

## resize

Lets players drag an element's edges to make it bigger or smaller.

```css
.notes {
    resize: both;
    overflow: hidden;
    min-width: 90px;
    min-height: 60px;
}
```

There's no handle to see. The mouse turns into a resize [cursor](values/cursors.md#cursor) over the element's right
edge, bottom edge and corner:

<img src="../../../images/css/reference/player-interaction/resizing.webp" alt="Four clips of a player dragging an element's corner. With none it doesn't move. With both it gets wider and taller, with horizontal only wider, and with vertical only taller" width="720">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.pad {
    width: 130px; height: 90px; min-width: 90px; min-height: 60px;
    align-items: center; justify-content: center;
    border: 2px solid #7f8da5;
}
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | players can't resize it | `resize: none` |
| `both` | width and height | `resize: both` |
| `horizontal` | only width | `resize: horizontal` |
| `vertical` | only height | `resize: vertical` |

**How it combines:**

- [min-width](layout/basics/size.md#min-width), [max-width](layout/basics/size.md#max-width) and their height partners stop the drag.
- **An element with [position](layout/positioning/position.md#position): `absolute`** can be dragged from all its edges and
  corners.
- The dragged size beats your stylesheet's [width](layout/basics/size.md#width), unless that has `!important`.
- Set [overflow](layout/scrolling/scrolling.md#overflow) too, so contents don't spill out when it gets small. Unlike on the web, `resize` works
  without it.

**Default:** `none` · **Inherited:** no · **Animates:** no

---

## reading-flow

Chooses the order the **Tab** key moves through a container's elements. Tab normally follows the order your Java added
them, even when CSS draws them in another order.

```css
.toolbar {
    flex-direction: row-reverse;
    reading-flow: flex-visual;
}
```

The buttons are drawn from right to left, and Tab now goes from left to right, the way players read them.

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | the order your Java added them | `reading-flow: normal` |
| `flex-visual` | in a flex container: line by line, left to right and top to bottom as drawn | `reading-flow: flex-visual` |
| `flex-flow` | in a flex container: the way [flex-direction](layout/basics/flexbox.md#flex-direction) and [flex-wrap](layout/basics/flexbox.md#flex-wrap) run | `reading-flow: flex-flow` |
| `grid-rows`, `grid-columns` | in a [grid](layout/basics/grid.md): row by row, or column by column, as drawn | `reading-flow: grid-rows` |
| `grid-order` | in a grid: by the `order` property | `reading-flow: grid-order` |
| `source-order` | the order your Java added them, with [reading-order](#reading-order) applied | `reading-flow: source-order` |

**How it combines:** it only changes where Tab goes, never where anything is drawn. A flex value does nothing to a grid,
and a grid value nothing to a flex container.

CSS also has `legacy` for `justify-items`, left over from old web pages. It does nothing here.

**Default:** `normal` · **Inherited:** no · **Animates:** no

---

## reading-order

Moves one element earlier or later in its container's [reading-flow](#reading-flow).

```css
.toolbar {
    reading-flow: source-order;
}

.toolbar .search {
    reading-order: -1;
}
```

Tab reaches the search box first, wherever it is in the toolbar.

**Values**

A whole number. Lower numbers come first, and elements with the same number keep the order `reading-flow` gives them.

**How it combines:** it does nothing unless the container's `reading-flow` is something other than `normal`.

**Default:** `0` · **Inherited:** no · **Animates:** no

