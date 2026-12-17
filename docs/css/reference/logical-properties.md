---
title: "Logical properties: block and inline names for sides and sizes"
description: Every block and inline property name, and the side or size each one sets.
sidebar_position: 60
kind: reference
---

# Logical properties: block and inline names for sides and sizes

<!-- remake: python tools/studio/studio.py take css/reference/logical-properties -->

A logical property is a second name for a property you already know. CSS calls it *logical* because it names a
side by where it is in the text, not on the screen. [margin-top](layout/basics/spacing.md#margin) is the space above an element, and `margin-block-start` is the same space. Both of these rules do exactly the same:

```css
.quest {
    margin-top: 12px;
}
```

```css
.quest {
    margin-block-start: 12px;
}
```

Instead of *top* and *left*, a logical name says where it is along one of two directions:

- **inline** is the direction the words of a sentence go: across, from left to right. Its **start** is the left, and its
  **end** is the right.
- **block** is the direction paragraphs stack up in: down the page. Its **start** is the top, and its **end** is the
  bottom.

So once you know these four, you can read every name on this page:

| In a name | Means |
|---|---|
| <a id="block-start"></a>`block-start` | the top |
| <a id="block-end"></a>`block-end` | the bottom |
| <a id="inline-start"></a>`inline-start` | the left |
| <a id="inline-end"></a>`inline-end` | the right |

And without `-start` or `-end`, a name means both sides: `block` is the top and the bottom, and `inline` is the left and
the right. `padding-inline: 16px` puts `16px` on the left and `16px` on the right. With two values, the start comes first,
so `padding-inline: 16px 4px` is `16px` on the left and `4px` on the right.

**Why have two names?** A website in Arabic runs from right to left, so the start of a line is on the right, and one
stylesheet written with logical names works for both languages. **CrystalGUI always lays out from left to right and top to
bottom, so here the two names never differ.** Use whichever you find easier to read. You'll mostly meet logical names in
CSS copied from the web.

---

## Margin and padding

<p><img src="../../../images/css/reference/logical-properties/margin.webp" alt="A gold tile in a dark area, twice. With margin-inline-start of 80 pixels, the tile is moved across, away from the left edge. With margin-block-start of 80 pixels, it is moved down, away from the top edge" width="724"></p>

The full entries are [margin](layout/basics/spacing.md#margin) and [padding](layout/basics/spacing.md#padding). The four names that set
two sides at once have entries of their own there too.

| Name | Is the same as |
|---|---|
| [margin-block](layout/basics/spacing.md#margin-block) | [margin-top](layout/basics/spacing.md#margin) and [margin-bottom](layout/basics/spacing.md#margin) |
| <a id="margin-block-start"></a>`margin-block-start` | [margin-top](layout/basics/spacing.md#margin) |
| <a id="margin-block-end"></a>`margin-block-end` | [margin-bottom](layout/basics/spacing.md#margin) |
| [margin-inline](layout/basics/spacing.md#margin-inline) | [margin-left](layout/basics/spacing.md#margin) and [margin-right](layout/basics/spacing.md#margin) |
| <a id="margin-inline-start"></a>`margin-inline-start` | [margin-left](layout/basics/spacing.md#margin) |
| <a id="margin-inline-end"></a>`margin-inline-end` | [margin-right](layout/basics/spacing.md#margin) |
| [padding-block](layout/basics/spacing.md#padding-block) | [padding-top](layout/basics/spacing.md#padding) and [padding-bottom](layout/basics/spacing.md#padding) |
| <a id="padding-block-start"></a>`padding-block-start` | [padding-top](layout/basics/spacing.md#padding) |
| <a id="padding-block-end"></a>`padding-block-end` | [padding-bottom](layout/basics/spacing.md#padding) |
| [padding-inline](layout/basics/spacing.md#padding-inline) | [padding-left](layout/basics/spacing.md#padding) and [padding-right](layout/basics/spacing.md#padding) |
| <a id="padding-inline-start"></a>`padding-inline-start` | [padding-left](layout/basics/spacing.md#padding) |
| <a id="padding-inline-end"></a>`padding-inline-end` | [padding-right](layout/basics/spacing.md#padding) |

---

## Position

These place an element whose position you've set. The full entry is [top, right, bottom and left](layout/positioning/position.md#top).

Each card places the same tile, with `position: absolute`, by one logical name:

<p><img src="../../../images/css/reference/logical-properties/position.webp" alt="A gold tile placed in a dark area, four times. With inset-block-start 20px, it is 20 pixels from the top. With inset-block-end, 20 pixels from the bottom. With inset-inline-start, 20 pixels from the left. With inset-inline-end, 20 pixels from the right" width="880"></p>

| Name | Is the same as |
|---|---|
| <a id="inset-block"></a>`inset-block` | [top](layout/positioning/position.md#top) and [bottom](layout/positioning/position.md#top) |
| <a id="inset-block-start"></a>`inset-block-start` | [top](layout/positioning/position.md#top) |
| <a id="inset-block-end"></a>`inset-block-end` | [bottom](layout/positioning/position.md#top) |
| <a id="inset-inline"></a>`inset-inline` | [left](layout/positioning/position.md#top) and [right](layout/positioning/position.md#top) |
| <a id="inset-inline-start"></a>`inset-inline-start` | [left](layout/positioning/position.md#top) |
| <a id="inset-inline-end"></a>`inset-inline-end` | [right](layout/positioning/position.md#top) |

---

## Sizes

A size along the line is a width, and a size down the page is a height.

A size along the line is the width, and a size down the page is the height:

<p><img src="../../../images/css/reference/logical-properties/sizes.webp" alt="A gold tile twice. With inline-size 220px, it is 220 pixels wide. With block-size 140px, it is 140 pixels tall" width="880"></p>

| Name | Is the same as |
|---|---|
| <a id="inline-size"></a>`inline-size` | [width](layout/basics/size.md#width) |
| <a id="block-size"></a>`block-size` | [height](layout/basics/size.md#height) |
| <a id="min-inline-size"></a>`min-inline-size` | [min-width](layout/basics/size.md#min-width) |
| <a id="min-block-size"></a>`min-block-size` | [min-height](layout/basics/size.md#min-height) |
| <a id="max-inline-size"></a>`max-inline-size` | [max-width](layout/basics/size.md#max-width) |
| <a id="max-block-size"></a>`max-block-size` | [max-height](layout/basics/size.md#max-height) |

---

## Borders

`border-block: 2px solid gold` draws a gold line along the top and another along the bottom. The full entry is [border](borders/borders-and-corners.md#border).

Each card draws a dark `6px` line with one logical name:

<p><img src="../../../images/css/reference/logical-properties/borders.webp" alt="A gold tile four times. With border-block, dark lines along its top and bottom. With border-inline, along its left and right. With border-block-start, only along the top. With border-inline-end, only along the right" width="880"></p>

| Name | Is the same as |
|---|---|
| <a id="border-block"></a>`border-block` | [border-top](borders/borders-and-corners.md#border-top) and [border-bottom](borders/borders-and-corners.md#border-bottom) |
| <a id="border-block-start"></a>`border-block-start` | [border-top](borders/borders-and-corners.md#border-top) |
| <a id="border-block-end"></a>`border-block-end` | [border-bottom](borders/borders-and-corners.md#border-bottom) |
| <a id="border-block-width"></a>`border-block-width` | [border-top-width](borders/borders-and-corners.md#border-width) and [border-bottom-width](borders/borders-and-corners.md#border-width) |
| <a id="border-block-start-width"></a>`border-block-start-width` | [border-top-width](borders/borders-and-corners.md#border-width) |
| <a id="border-block-end-width"></a>`border-block-end-width` | [border-bottom-width](borders/borders-and-corners.md#border-width) |
| <a id="border-block-style"></a>`border-block-style` | [border-top-style](borders/borders-and-corners.md#border-style) and [border-bottom-style](borders/borders-and-corners.md#border-style) |
| <a id="border-block-start-style"></a>`border-block-start-style` | [border-top-style](borders/borders-and-corners.md#border-style) |
| <a id="border-block-end-style"></a>`border-block-end-style` | [border-bottom-style](borders/borders-and-corners.md#border-style) |
| <a id="border-block-color"></a>`border-block-color` | [border-top-color](borders/borders-and-corners.md#border-color) and [border-bottom-color](borders/borders-and-corners.md#border-color) |
| <a id="border-block-start-color"></a>`border-block-start-color` | [border-top-color](borders/borders-and-corners.md#border-color) |
| <a id="border-block-end-color"></a>`border-block-end-color` | [border-bottom-color](borders/borders-and-corners.md#border-color) |
| <a id="border-inline"></a>`border-inline` | [border-left](borders/borders-and-corners.md#border-left) and [border-right](borders/borders-and-corners.md#border-right) |
| <a id="border-inline-start"></a>`border-inline-start` | [border-left](borders/borders-and-corners.md#border-left) |
| <a id="border-inline-end"></a>`border-inline-end` | [border-right](borders/borders-and-corners.md#border-right) |
| <a id="border-inline-width"></a>`border-inline-width` | [border-left-width](borders/borders-and-corners.md#border-width) and [border-right-width](borders/borders-and-corners.md#border-width) |
| <a id="border-inline-start-width"></a>`border-inline-start-width` | [border-left-width](borders/borders-and-corners.md#border-width) |
| <a id="border-inline-end-width"></a>`border-inline-end-width` | [border-right-width](borders/borders-and-corners.md#border-width) |
| <a id="border-inline-style"></a>`border-inline-style` | [border-left-style](borders/borders-and-corners.md#border-style) and [border-right-style](borders/borders-and-corners.md#border-style) |
| <a id="border-inline-start-style"></a>`border-inline-start-style` | [border-left-style](borders/borders-and-corners.md#border-style) |
| <a id="border-inline-end-style"></a>`border-inline-end-style` | [border-right-style](borders/borders-and-corners.md#border-style) |
| <a id="border-inline-color"></a>`border-inline-color` | [border-left-color](borders/borders-and-corners.md#border-color) and [border-right-color](borders/borders-and-corners.md#border-color) |
| <a id="border-inline-start-color"></a>`border-inline-start-color` | [border-left-color](borders/borders-and-corners.md#border-color) |
| <a id="border-inline-end-color"></a>`border-inline-end-color` | [border-right-color](borders/borders-and-corners.md#border-color) |

---

## Round corners

A corner is where a block side meets an inline side, so its name has two words. **The block word comes first:** `start-end` is at the top, on the right. The full entry is [border-radius](borders/borders-and-corners.md#border-radius).

Each card rounds one corner with one logical name. The block word comes first, then the inline word:

<p><img src="../../../images/css/reference/logical-properties/corners.webp" alt="A gold tile four times, each with one rounded corner. start-start is the top left, start-end the top right, end-start the bottom left and end-end the bottom right" width="880"></p>

| Name | Is the same as |
|---|---|
| <a id="border-start-start-radius"></a>`border-start-start-radius` | [border-top-left-radius](borders/borders-and-corners.md#border-top-left-radius) |
| <a id="border-start-end-radius"></a>`border-start-end-radius` | [border-top-right-radius](borders/borders-and-corners.md#border-top-right-radius) |
| <a id="border-end-start-radius"></a>`border-end-start-radius` | [border-bottom-left-radius](borders/borders-and-corners.md#border-bottom-left-radius) |
| <a id="border-end-end-radius"></a>`border-end-end-radius` | [border-bottom-right-radius](borders/borders-and-corners.md#border-bottom-right-radius) |
| <a id="border-block-start-radius"></a>`border-block-start-radius` | the two top corners: [border-top-left-radius](borders/borders-and-corners.md#border-top-left-radius) and [border-top-right-radius](borders/borders-and-corners.md#border-top-right-radius) |
| <a id="border-block-end-radius"></a>`border-block-end-radius` | the two bottom corners: [border-bottom-left-radius](borders/borders-and-corners.md#border-bottom-left-radius) and [border-bottom-right-radius](borders/borders-and-corners.md#border-bottom-right-radius) |
| <a id="border-inline-start-radius"></a>`border-inline-start-radius` | the two left corners: [border-top-left-radius](borders/borders-and-corners.md#border-top-left-radius) and [border-bottom-left-radius](borders/borders-and-corners.md#border-bottom-left-radius) |
| <a id="border-inline-end-radius"></a>`border-inline-end-radius` | the two right corners: [border-top-right-radius](borders/borders-and-corners.md#border-top-right-radius) and [border-bottom-right-radius](borders/borders-and-corners.md#border-bottom-right-radius) |

---

## Scrolling

The full entries are in [Scrolling and resizing](layout/scrolling/scrolling.md).

| Name | Is the same as |
|---|---|
| <a id="overflow-inline"></a>`overflow-inline` | [overflow-x](layout/scrolling/scrolling.md#overflow), for contents that are too wide |
| <a id="overflow-block"></a>`overflow-block` | [overflow-y](layout/scrolling/scrolling.md#overflow), for contents that are too tall |
| <a id="overscroll-behavior-inline"></a>`overscroll-behavior-inline` | [overscroll-behavior](layout/scrolling/scrolling.md#overscroll-behavior), across only |
| <a id="overscroll-behavior-block"></a>`overscroll-behavior-block` | [overscroll-behavior](layout/scrolling/scrolling.md#overscroll-behavior), up and down only |
| <a id="scroll-margin-block"></a>`scroll-margin-block` | `scroll-margin-top` and `scroll-margin-bottom` |
| <a id="scroll-margin-block-start"></a>`scroll-margin-block-start` | `scroll-margin-top` |
| <a id="scroll-margin-block-end"></a>`scroll-margin-block-end` | `scroll-margin-bottom` |
| <a id="scroll-margin-inline"></a>`scroll-margin-inline` | `scroll-margin-left` and `scroll-margin-right` |
| <a id="scroll-margin-inline-start"></a>`scroll-margin-inline-start` | `scroll-margin-left` |
| <a id="scroll-margin-inline-end"></a>`scroll-margin-inline-end` | `scroll-margin-right` |
| <a id="scroll-padding-block"></a>`scroll-padding-block` | `scroll-padding-top` and `scroll-padding-bottom` |
| <a id="scroll-padding-block-start"></a>`scroll-padding-block-start` | `scroll-padding-top` |
| <a id="scroll-padding-block-end"></a>`scroll-padding-block-end` | `scroll-padding-bottom` |
| <a id="scroll-padding-inline"></a>`scroll-padding-inline` | `scroll-padding-left` and `scroll-padding-right` |
| <a id="scroll-padding-inline-start"></a>`scroll-padding-inline-start` | `scroll-padding-left` |
| <a id="scroll-padding-inline-end"></a>`scroll-padding-inline-end` | `scroll-padding-right` |

---

**Used in:** no guides at the moment

---

## direction

Mirrors the layout of an element's contents, for languages that are read from right to left.

```css
.menu {
    direction: rtl;
}
```

<img src="../../../images/css/reference/logical-properties/direction.webp" alt="A panel written left to right and right to left. In the second, the row of numbers runs from the right and the Join button moves to the right. The title stays on the left" width="620">

**Values**

| Value | What it does | Try |
|---|---|---|
| `ltr` | rows run from left to right | `direction: ltr` |
| `rtl` | rows run from right to left, and `flex-start` is the right | `direction: rtl` |
| `inherit` | the same as the container | `direction: inherit` |

**How it combines:** it moves elements, but doesn't align text. To put text on the right too, set
[text-align](text/lines-and-wrapping.md#text-align): `right`.

**Default:** `inherit`, which is `ltr` unless something above says otherwise · **Inherited:** yes, through that default ·
**Animates:** no

**Used in:** no guides at the moment
