---
title: "Logical properties: block and inline names for sides and sizes"
description: Every block and inline property name, and the side or size each one sets.
sidebar_position: 60
kind: reference
---

# Logical properties: block and inline names for sides and sizes

A logical property is a second name for a property you already know. [margin-top](layout/spacing.md#margin) is the space
above an element, and `margin-block-start` is the same space. Both of these rules do exactly the same:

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
| `block-start` | the top |
| `block-end` | the bottom |
| `inline-start` | the left |
| `inline-end` | the right |

And without `-start` or `-end`, a name means both sides: `block` is the top and the bottom, and `inline` is the left and
the right. `padding-inline: 16px` puts `16px` on the left and `16px` on the right. With two values, the start comes first,
so `padding-inline: 16px 4px` is `16px` on the left and `4px` on the right.

**Why have two names?** A website in Arabic runs from right to left, so the start of a line is on the right, and one
stylesheet written with logical names works for both languages. **CrystalGUI always lays out from left to right and top to
bottom, so here the two names never differ.** Use whichever you find easier to read. You'll mostly meet logical names in
CSS copied from the web.

---

## Margin and padding

The full entries are [margin](layout/spacing.md#margin) and [padding](layout/spacing.md#padding).

| Name | Is the same as |
|---|---|
| `margin-block` | [margin-top](layout/spacing.md#margin) and [margin-bottom](layout/spacing.md#margin) |
| `margin-block-start` | [margin-top](layout/spacing.md#margin) |
| `margin-block-end` | [margin-bottom](layout/spacing.md#margin) |
| `margin-inline` | [margin-left](layout/spacing.md#margin) and [margin-right](layout/spacing.md#margin) |
| `margin-inline-start` | [margin-left](layout/spacing.md#margin) |
| `margin-inline-end` | [margin-right](layout/spacing.md#margin) |
| `padding-block` | [padding-top](layout/spacing.md#padding) and [padding-bottom](layout/spacing.md#padding) |
| `padding-block-start` | [padding-top](layout/spacing.md#padding) |
| `padding-block-end` | [padding-bottom](layout/spacing.md#padding) |
| `padding-inline` | [padding-left](layout/spacing.md#padding) and [padding-right](layout/spacing.md#padding) |
| `padding-inline-start` | [padding-left](layout/spacing.md#padding) |
| `padding-inline-end` | [padding-right](layout/spacing.md#padding) |

---

## Position

These place an element whose position you've set. The full entry is [top, right, bottom and left](layout/position-and-stacking.md#top).

| Name | Is the same as |
|---|---|
| `inset-block` | [top](layout/position-and-stacking.md#top) and [bottom](layout/position-and-stacking.md#top) |
| `inset-block-start` | [top](layout/position-and-stacking.md#top) |
| `inset-block-end` | [bottom](layout/position-and-stacking.md#top) |
| `inset-inline` | [left](layout/position-and-stacking.md#top) and [right](layout/position-and-stacking.md#top) |
| `inset-inline-start` | [left](layout/position-and-stacking.md#top) |
| `inset-inline-end` | [right](layout/position-and-stacking.md#top) |

---

## Sizes

A size along the line is a width, and a size down the page is a height.

| Name | Is the same as |
|---|---|
| `inline-size` | [width](layout/size.md#width) |
| `block-size` | [height](layout/size.md#height) |
| `min-inline-size` | [min-width](layout/size.md#min-width) |
| `min-block-size` | [min-height](layout/size.md#min-height) |
| `max-inline-size` | [max-width](layout/size.md#max-width) |
| `max-block-size` | [max-height](layout/size.md#max-height) |

---

## Borders

`border-block: 2px solid gold` draws a gold line along the top and another along the bottom. The full entry is [border](borders/borders-and-corners.md#border).

| Name | Is the same as |
|---|---|
| `border-block` | [border-top](borders/borders-and-corners.md#border-top) and [border-bottom](borders/borders-and-corners.md#border-bottom) |
| `border-block-start` | [border-top](borders/borders-and-corners.md#border-top) |
| `border-block-end` | [border-bottom](borders/borders-and-corners.md#border-bottom) |
| `border-block-width` | [border-top-width](borders/borders-and-corners.md#border-width) and [border-bottom-width](borders/borders-and-corners.md#border-width) |
| `border-block-start-width` | [border-top-width](borders/borders-and-corners.md#border-width) |
| `border-block-end-width` | [border-bottom-width](borders/borders-and-corners.md#border-width) |
| `border-block-style` | [border-top-style](borders/borders-and-corners.md#border-style) and [border-bottom-style](borders/borders-and-corners.md#border-style) |
| `border-block-start-style` | [border-top-style](borders/borders-and-corners.md#border-style) |
| `border-block-end-style` | [border-bottom-style](borders/borders-and-corners.md#border-style) |
| `border-block-color` | [border-top-color](borders/borders-and-corners.md#border-color) and [border-bottom-color](borders/borders-and-corners.md#border-color) |
| `border-block-start-color` | [border-top-color](borders/borders-and-corners.md#border-color) |
| `border-block-end-color` | [border-bottom-color](borders/borders-and-corners.md#border-color) |
| `border-inline` | [border-left](borders/borders-and-corners.md#border-left) and [border-right](borders/borders-and-corners.md#border-right) |
| `border-inline-start` | [border-left](borders/borders-and-corners.md#border-left) |
| `border-inline-end` | [border-right](borders/borders-and-corners.md#border-right) |
| `border-inline-width` | [border-left-width](borders/borders-and-corners.md#border-width) and [border-right-width](borders/borders-and-corners.md#border-width) |
| `border-inline-start-width` | [border-left-width](borders/borders-and-corners.md#border-width) |
| `border-inline-end-width` | [border-right-width](borders/borders-and-corners.md#border-width) |
| `border-inline-style` | [border-left-style](borders/borders-and-corners.md#border-style) and [border-right-style](borders/borders-and-corners.md#border-style) |
| `border-inline-start-style` | [border-left-style](borders/borders-and-corners.md#border-style) |
| `border-inline-end-style` | [border-right-style](borders/borders-and-corners.md#border-style) |
| `border-inline-color` | [border-left-color](borders/borders-and-corners.md#border-color) and [border-right-color](borders/borders-and-corners.md#border-color) |
| `border-inline-start-color` | [border-left-color](borders/borders-and-corners.md#border-color) |
| `border-inline-end-color` | [border-right-color](borders/borders-and-corners.md#border-color) |

---

## Round corners

A corner is where a block side meets an inline side, so its name has two words. **The block word comes first:** `start-end` is at the top, on the right. The full entry is [border-radius](borders/borders-and-corners.md#border-radius).

| Name | Is the same as |
|---|---|
| `border-start-start-radius` | [border-top-left-radius](borders/borders-and-corners.md#border-top-left-radius) |
| `border-start-end-radius` | [border-top-right-radius](borders/borders-and-corners.md#border-top-right-radius) |
| `border-end-start-radius` | [border-bottom-left-radius](borders/borders-and-corners.md#border-bottom-left-radius) |
| `border-end-end-radius` | [border-bottom-right-radius](borders/borders-and-corners.md#border-bottom-right-radius) |
| `border-block-start-radius` | the two top corners: [border-top-left-radius](borders/borders-and-corners.md#border-top-left-radius) and [border-top-right-radius](borders/borders-and-corners.md#border-top-right-radius) |
| `border-block-end-radius` | the two bottom corners: [border-bottom-left-radius](borders/borders-and-corners.md#border-bottom-left-radius) and [border-bottom-right-radius](borders/borders-and-corners.md#border-bottom-right-radius) |
| `border-inline-start-radius` | the two left corners: [border-top-left-radius](borders/borders-and-corners.md#border-top-left-radius) and [border-bottom-left-radius](borders/borders-and-corners.md#border-bottom-left-radius) |
| `border-inline-end-radius` | the two right corners: [border-top-right-radius](borders/borders-and-corners.md#border-top-right-radius) and [border-bottom-right-radius](borders/borders-and-corners.md#border-bottom-right-radius) |

---

## Scrolling

The full entries are in [Scrolling and resizing](layout/scrolling-and-resizing.md).

| Name | Is the same as |
|---|---|
| `overflow-inline` | [overflow-x](layout/scrolling-and-resizing.md#overflow), for contents that are too wide |
| `overflow-block` | [overflow-y](layout/scrolling-and-resizing.md#overflow), for contents that are too tall |
| `overscroll-behavior-inline` | [overscroll-behavior](layout/scrolling-and-resizing.md#overscroll-behavior), across only |
| `overscroll-behavior-block` | [overscroll-behavior](layout/scrolling-and-resizing.md#overscroll-behavior), up and down only |
| `scroll-margin-block` | `scroll-margin-top` and `scroll-margin-bottom` |
| `scroll-margin-block-start` | `scroll-margin-top` |
| `scroll-margin-block-end` | `scroll-margin-bottom` |
| `scroll-margin-inline` | `scroll-margin-left` and `scroll-margin-right` |
| `scroll-margin-inline-start` | `scroll-margin-left` |
| `scroll-margin-inline-end` | `scroll-margin-right` |
| `scroll-padding-block` | `scroll-padding-top` and `scroll-padding-bottom` |
| `scroll-padding-block-start` | `scroll-padding-top` |
| `scroll-padding-block-end` | `scroll-padding-bottom` |
| `scroll-padding-inline` | `scroll-padding-left` and `scroll-padding-right` |
| `scroll-padding-inline-start` | `scroll-padding-left` |
| `scroll-padding-inline-end` | `scroll-padding-right` |

---

**Used in:** no guides at the moment
