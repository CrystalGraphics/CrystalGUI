---
title: "Line boxes: vertical-align and trimming the space around text"
description: Place text up and down in a table cell or off its line, and cut the space above and below it.
sidebar_position: 9
kind: reference
---

# Line boxes: vertical-align and trimming the space around text

<!-- remake: python tools/studio/studio.py take css/reference/text/line-boxes -->

Text sits in a **line box**: the strip as tall as [line-height](lines-and-wrapping.md#line-height) that each line
gets. The letters don't fill it. There's room above the capitals and below the baseline, the line the letters stand on.
These properties move text up and down, and cut that room off.

| Property | What it does |
|---|---|
| [vertical-align](#vertical-align) | places what a table cell holds, or raises and lowers text |
| [text-box](#text-box), `text-box-trim`, `text-box-edge` | cuts the room above and below text |

---

## vertical-align

In a table cell, chooses whether the contents sit at the top, the middle or the bottom.

A row with one tall cell, then cells with `top`, `middle` and `bottom`:

<p><img src="../../../../images/css/reference/text/line-boxes/cells.webp" alt="A row of four slate cells. The first holds three lines of text and makes the row tall. In the others, the words top, middle and bottom each sit at that height" width="600"></p>

```css
.score-cell {
    display: table-cell;
    vertical-align: middle;
}
```

Anywhere else, it moves a piece of text up or down from where it would be, without moving anything around it:

```css
.exponent {
    vertical-align: super;
}
```

| Value | In a table cell | On other text | Try |
|---|---|---|---|
| `baseline` | the top | doesn't move it | `vertical-align: baseline` |
| `top`, `middle`, `bottom` | places the contents there | doesn't move it | `vertical-align: middle` |
| `super`, `sub` | the top | raises it or lowers it | `vertical-align: super` |
| a length | the top | raises it by that much, or lowers it if it's below `0` | `vertical-align: 4px` |
| a percentage | the top | the same, as a share of the line's height | `vertical-align: 25%` |
| `text-top`, `text-bottom` | the top | doesn't move it | `vertical-align: text-top` |

- **A row's `vertical-align` is used by its cells** that don't set their own.
- **This doesn't centre text in an ordinary container.** Use [justify-content](../layout/flexbox.md#justify-content)
  and [align-items](../layout/flexbox.md#align-items) for that.

**Default:** `baseline` · **Inherited:** no · **Animates:** no

---

## text-box

Cuts the room above the first line and below the last, so a text's box fits its letters. It's how you centre a word in
a button by the letters you see.

The same button, without and with it:

<p><img src="../../../../images/css/reference/text/line-boxes/trim.webp" alt="Two buttons with a gold edge and the word HOWL. In the first there is a lot of room above and below the word. In the second, the edge sits close, with the same room on every side of the letters" width="880"></p>

```css
.button-label {
    text-box: cap alphabetic;
}
```

It's two properties in one: `text-box-trim` says which sides to cut, and `text-box-edge` says how far.

| Value | What it does | Try |
|---|---|---|
| `normal` | cuts nothing | `text-box: normal` |
| an edge | cuts both sides to it | `text-box: cap alphabetic` |
| `trim-start`, `trim-end`, then an edge | cuts only the top, or only the bottom | `text-box: trim-start cap alphabetic` |

**An edge** is one word for the top, then one for the bottom:

| Word | Where it cuts |
|---|---|
| `text` | where the font's tallest letters end, at either side. This takes only the extra of a tall line |
| `cap` | the top of a capital letter |
| `ex` | the top of a lowercase `x` |
| `alphabetic` | the baseline, at the bottom |
| `ideographic`, `ideographic-ink` | for Chinese and Japanese text. CrystalGUI cuts where `text` does |

With one word for the top, the bottom is `text`.

- **`text-box-trim`** takes `none`, `trim-start`, `trim-end` or `trim-both`.
- **`text-box-edge`** takes `auto` or an edge, and is inherited, so a container can set it for all its text.
- **They work on `UIText`,** not on text boxes or the code editor.

**Default:** `normal` · **Inherited:** no · **Animates:** no
