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

In a table cell, chooses whether the contents sit at the top, the middle or the bottom. On other text, it raises or
lowers the text.

A row with one tall cell, then cells with `top`, `middle` and `bottom`:

<p><img src="../../../../images/css/reference/text/line-boxes/cells.webp" alt="A row of four slate cells. The first holds three lines of text and makes the row tall. In the others, the words top, middle and bottom each sit at that height" width="880"></p>

```css
.score-cell {
    display: table-cell;
    vertical-align: middle;
}
```

On text outside a table, it moves the text from where it would be, without moving anything around it:

```css
.exponent {
    vertical-align: super;
}
```

**Values**

| Value | In a table cell | On other text | Try |
|---|---|---|---|
| `baseline` | the contents are at the top | doesn't move it | `vertical-align: baseline` |
| `top` | at the top | doesn't move it | `vertical-align: top` |
| `middle` | in the middle | doesn't move it | `vertical-align: middle` |
| `bottom` | at the bottom | doesn't move it | `vertical-align: bottom` |
| `super` | at the top | raises it, like the 2 in a square metre | `vertical-align: super` |
| `sub` | at the top | lowers it, like the 2 in H2O | `vertical-align: sub` |
| a length | at the top | raises it by that much, or lowers it if it's below `0` | `vertical-align: 4px` |
| a percentage | at the top | the same, as a part of the line's height. On a line `30px` tall, `20%` raises it `6px` | `vertical-align: 20%` |
| `text-top` | at the top | doesn't move it | `vertical-align: text-top` |
| `text-bottom` | at the top | doesn't move it | `vertical-align: text-bottom` |

**How it combines:**

- **A row's `vertical-align` is used by its cells** that don't set their own.
- **It doesn't centre text in an ordinary container.** Use [justify-content](../layout/basics/flexbox.md#justify-content) and
  [align-items](../layout/basics/flexbox.md#align-items) for that.

**Default:** `baseline` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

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

That cuts down to the top of the capitals above, and up to the baseline below.

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | cuts nothing | `text-box: normal` |
| two edge words | cuts both sides, the top to the first word and the bottom to the second | `text-box: cap alphabetic` |
| one edge word | cuts the top to it, and the bottom to `text` | `text-box: cap` |
| `trim-start`, then edge words | cuts only the top | `text-box: trim-start cap alphabetic` |
| `trim-end`, then edge words | cuts only the bottom | `text-box: trim-end cap alphabetic` |

**How it combines:** it's [text-box-trim](#text-box-trim) and [text-box-edge](#text-box-edge) in one line.

**Default:** `normal` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## text-box-trim

Chooses **which sides** of a text have their spare room cut off. How far is cut comes from
[text-box-edge](#text-box-edge).

```css
.heading {
    text-box-trim: trim-start;
    text-box-edge: cap alphabetic;
}
```

The heading's first line starts at the top of its capitals, so it lines up with a picture beside it.

Here a `48px` word in a tall line, with `text-box-edge: cap alphabetic`, has each value. The dashed line is the text's own
edges, and the gold frame is the button around it:

<p><img src="../../../../images/css/reference/text/line-boxes/box-trim.webp" alt="The word Howl in a gold-framed button, four times, with a dashed line round the text. With none, there's tall empty room above and below the word. With trim-start, the text starts at the top of the H. With trim-end, it ends on the line the letters stand on. With trim-both, both, so the frame is close round the letters" width="880"></p>

**Values**

| Value | What it cuts | Try |
|---|---|---|
| `none` | neither side | `text-box-trim: none` |
| `trim-start` | above the first line | `text-box-trim: trim-start` |
| `trim-end` | below the last line | `text-box-trim: trim-end` |
| `trim-both` | both | `text-box-trim: trim-both` |

**How it combines:** it works on a `UIText`, not on text boxes or the code editor.

**Default:** `none` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## text-box-edge

Chooses **how far** [text-box-trim](#text-box-trim) cuts: down to which line of the letters above, and up to which below.

```css
.panel {
    text-box-edge: cap alphabetic;
}
```

It's inherited, so this sets it once for all the text in the panel, and each text then only needs a `text-box-trim`.

The same word with `text-box-trim: trim-both`, cut to three edges:

<p><img src="../../../../images/css/reference/text/line-boxes/box-edge.webp" alt="The word Howl with both sides trimmed, three times. With text, only the extra of the tall line is cut, so there's still room above the H. With cap alphabetic, the text runs from the top of the H to the line the letters stand on. With ex alphabetic, it starts lower, at the top of the o and w, so the H sticks out above the dashed line" width="880"></p>

**Values**

Write one word for the top, then one for the bottom. With one word, the bottom is `text`.

| Word | Where it cuts | Try |
|---|---|---|
| `text` | where the font's tallest letters end. This takes off only the extra of a tall line | `text-box-edge: text` |
| `cap` | the top of a capital letter | `text-box-edge: cap alphabetic` |
| `ex` | the top of a lowercase `x` | `text-box-edge: ex alphabetic` |
| `alphabetic` | the baseline, the line the letters stand on. It's a word for the bottom | `text-box-edge: cap alphabetic` |
| `ideographic` | for Chinese and Japanese text. CrystalGUI cuts where `text` does | `text-box-edge: ideographic` |
| `ideographic-ink` | the same | `text-box-edge: ideographic-ink` |
| `auto` | the same as `text` | `text-box-edge: auto` |

**How it combines:** on its own it cuts nothing. A side is only cut if [text-box-trim](#text-box-trim) says so.

**Default:** `auto` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment
