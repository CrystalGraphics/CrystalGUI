---
title: Cursors
description: Every cursor keyword, and how to use your own pictures, still or animated, as the pointer.
sidebar_position: 14
kind: reference
---

# Cursors

<!-- remake: python tools/studio/studio.py take css/reference/values/cursors -->

The cursor is the picture that follows the mouse. It tells players what they can do where they're pointing: an arrow
usually, a hand over a button, a line over a text box. CSS chooses it, with [cursor](#cursor):

<p><img src="../../../../images/css/reference/values/cursors/cursor.webp" alt="A clip of the mouse crossing four things. It's an arrow over the background, a pointing hand over a button, a text line over a text box, an open hand over something to drag, and a crossed circle over something locked" width="560"></p>

---

## cursor

Sets what the cursor looks like while it's over an element.

```css
.card {
    cursor: grab;
}
```

Players see an open hand while they point at the card.

**Values**

Write a keyword. Before it, you can also write [your own picture](#your-own-picture).

| Value | What it does | Try |
|---|---|---|
| `auto` | the text line over a text box, and the arrow everywhere else | `cursor: auto` |
| `default` | the arrow | `cursor: default` |
| A keyword from [the pictures below](#every-keyword) | that shape | `cursor: grab` |
| `url("…")`, then a keyword | your picture, or the keyword's shape if the picture can't be used | `cursor: url("mymod:textures/gui/paw.png"), pointer` |

**How it combines:**

- **The elements inside get it too,** unless they have a cursor of their own.
- **Buttons, checkboxes, switches, tabs, dropdowns and menu items already have one:** CrystalGUI's default CSS rules,
  called built-in styles, give them `cursor: pointer`. A cursor that you set on their container doesn't reach them, so
  write a rule for them too, such as `.den button`.
- **A keyword on its own removes your picture.** If a container has `url("…"), pointer`, and an element inside it has
  `cursor: pointer`, that element shows the pointing hand.

**Default:** `auto` · **Inherited:** yes · **Animates:** no. A GIF cursor still plays

**Used in:** no guides at the moment

### Every keyword

**Your computer draws some of these itself,** such as the arrow, the pointing hand and the text line, so they can look
a little different from these pictures, which are CrystalGUI's own drawings. The arrow is always your computer's.

If you're looking for a shape by what it's for, start here. The pictures follow.

| While the player can | Write | Which looks like | Try |
|---|---|---|---|
| open a menu here | `context-menu` | an arrow with a small list | `cursor: context-menu` |
| read what this is | `help` | an arrow with a question mark | `cursor: help` |
| carry on while something loads | `progress` | an arrow with an hourglass | `cursor: progress` |
| do nothing until something's done | `wait` | an hourglass | `cursor: wait` |
| pick a cell of a grid | `cell` | a thick plus sign | `cursor: cell` |
| aim at an exact point | `crosshair` | a thin cross | `cursor: crosshair` |
| select or type text | `text` | the text line | `cursor: text` |
| select text that runs downwards | `vertical-text` | the text line on its side | `cursor: vertical-text` |
| make a shortcut to this by dropping it | `alias` | an arrow with a curved arrow | `cursor: alias` |
| make a copy by dropping it | `copy` | an arrow with a plus sign | `cursor: copy` |
| not drop what they're holding here | `no-drop` | an arrow with a no-entry sign | `cursor: no-drop` |
| not do this at all | `not-allowed` | a no-entry sign | `cursor: not-allowed` |
| zoom in on this | `zoom-in` | a magnifying glass with a plus | `cursor: zoom-in` |
| zoom back out | `zoom-out` | a magnifying glass with a minus | `cursor: zoom-out` |

Waiting, asking and hiding. `none` hides the cursor:

<img src="../../../../images/css/reference/values/cursors/general.webp" alt="Five cells. none is empty. context-menu is an arrow with a small list, help an arrow with a question mark, progress an arrow with an hourglass, and wait an hourglass" width="750">

Clicking, typing and picking:

<img src="../../../../images/css/reference/values/cursors/select.webp" alt="pointer is a pointing hand, text an upright line with bars at its ends, vertical-text the same line on its side, crosshair a thin cross, and cell a thick cross" width="750">

Dragging. `grab` says that something can be picked up, and `grabbing` that the player is holding it:

<img src="../../../../images/css/reference/values/cursors/drag.webp" alt="grab is an open hand, grabbing a closed one, move a four-way arrow, copy an arrow with a plus, alias an arrow with a curved arrow, no-drop an arrow with a crossed circle, and not-allowed a crossed circle" width="600">

Resizing:

<img src="../../../../images/css/reference/values/cursors/resize.webp" alt="ew-resize points left and right, ns-resize up and down, nwse-resize and nesw-resize along the diagonals. col-resize and row-resize look like the first two, and all-scroll points four ways" width="600">

Some keywords share a shape:

| Shape | Keywords |
|---|---|
| left and right | `ew-resize`, `e-resize`, `w-resize`, `col-resize` |
| up and down | `ns-resize`, `n-resize`, `s-resize`, `row-resize` |
| top left to bottom right | `nwse-resize`, `nw-resize`, `se-resize` |
| top right to bottom left | `nesw-resize`, `ne-resize`, `sw-resize` |
| four ways | `move`, `all-scroll` |

Zooming, and three that only CrystalGUI has. `slide-arrow` is for a number that players change by dragging it
sideways, `skew` for slanting something, and `pivot` for the point that something turns around:

<img src="../../../../images/css/reference/values/cursors/extra.webp" alt="zoom-in is a magnifying glass with a plus, and zoom-out one with a minus. slide-arrow is two small triangles pointing apart, skew two arrows pointing opposite ways, and pivot a ring with a cross through it" width="750">

### Your own picture

Any small picture can be the cursor. Here a paw takes over while the mouse is inside the den:

<img src="../../../../images/css/reference/values/cursors/own.webp" alt="A clip of the mouse moving into a brown panel called Wolf den. The arrow becomes an orange paw inside it, and an arrow again outside" width="420">

```css
.den {
    cursor: url("wolfpack:textures/cursors/paw.png") 14 4, pointer;
}
```

- **`url("…")`** is [where the file is](url.md).
- **`14 4`** is the **click point**: the pixel of your picture that does the clicking. Count it from the picture's top
  left corner: `14` across, then `4` down. Without these numbers, it's the top left corner itself.
- **`pointer`** is the fallback, which players see while the file loads, or if it can't be used. You have to write one.

<img src="../../../../images/css/reference/values/cursors/hotspot.webp" alt="paw.png made much bigger, so its 32 by 32 pixels show. A red ring marks the pixel 14 across and 4 down, on the top toe" width="520">

**What the file can be**

- A PNG, GIF, WebP, JPEG or BMP picture. An SVG doesn't work, and CrystalGUI skips the whole `cursor`.
- At most `128` pixels wide and tall. CrystalGUI skips a bigger one, and the log says why. `32` by `32` is the usual
  size.

**Several pictures** are tried in order, each with its own click point, and the keyword comes last:

```css
.den {
    cursor: url("mymod:textures/gui/paw-gold.png") 14 4,
            url("wolfpack:textures/cursors/paw.png") 14 4,
            pointer;
}
```

If `paw-gold.png` can't be used, players see `paw.png`.

### Animated cursors

A GIF, or an animated PNG or WebP, plays while it's the cursor:

<img src="../../../../images/css/reference/values/cursors/animated.webp" alt="A clip of a wolf's tail wagging as the cursor moves across a green panel called Good dog" width="420">

```css
.den {
    cursor: url("wolfpack:textures/cursors/wag.gif") 18 5, pointer;
}
```

It follows the player's setting for animated pictures. When that's off, the cursor stays still.

### A set of your own

Give each part of your UI its own picture, and the cursor says what a click will do:

<img src="../../../../images/css/reference/values/cursors/set.webp" alt="A clip of the mouse crossing four panels. It becomes a paw over Pet, a bone over Treat, three claw marks over Scratch, and a wagging tail over Play" width="560">

```css
.pet     { cursor: url("wolfpack:textures/cursors/paw.png") 14 4, pointer; }
.treat   { cursor: url("wolfpack:textures/cursors/bone.png") 7 6, pointer; }
.scratch { cursor: url("wolfpack:textures/cursors/claw.png") 5 5, pointer; }
.play    { cursor: url("wolfpack:textures/cursors/wag.gif") 18 5, pointer; }
```

To give your whole app one cursor, set it on `:root`, and again on the elements that have their own:

```css
:root, button, checkbox, switch, tab, dropdown, menuitem {
    cursor: url("wolfpack:textures/cursors/paw.png") 14 4, auto;
}
```
