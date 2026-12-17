---
title: Display and visibility
description: Every value for how an element lays out its contents, and for hiding it.
sidebar_position: 3
kind: reference
---

# Display and visibility

<!-- remake: python tools/studio/studio.py take css/reference/layout/basics/display-and-visibility -->

Two questions come before any other layout question:

1. **How does this element arrange what's inside it?** In a line, in a grid, or running on like text. That's
   [display](#display).
2. **Is it on the screen at all?** A menu that's closed, a tab that isn't selected, a reward you haven't earned. That's
   [display](#display) again with `none`, or [visibility](#visibility) if it should keep its space.


### Things you can make

The same four items, and one line of CSS apart:

<p><img src="../../../../../images/css/reference/layout/basics/display-and-visibility/make.webp" alt="Four panels of the same items. With display flex four item tiles sit in a row. With display grid they're in two rows of two. With display none on one tile it's gone and the others close up. With visibility hidden on the same tile there's an empty gap where it was" width="880"></p>

- **Display: flex:** the items make one line. [Flexbox](flexbox.md) takes it from here.
- **Display: grid:** columns and rows. [Grid](grid.md) takes it from here.
- **Display: none:** the diamond is gone, and the apple moves up into its place. This is how you close a menu.
- **Visibility: hidden:** the diamond is gone and its space isn't, so nothing jumps. This is a slot waiting for its item.

<details>
<summary>The CSS for these</summary>

**Display: flex**

```css
.bag {
    display: flex; flex-direction: row; gap: 8px;
}
.i {
    width: 58px; height: 58px;
    align-items: center; justify-content: center;
    border-radius: 14px; background: #1d2431;
}
.i text { font-size: 30px; }
```

**Display: grid**

```css
.bag {
    display: grid; grid-template-columns: 84px 84px; grid-auto-rows: 84px; gap: 10px;
}
.i {
    align-items: center; justify-content: center;
    border-radius: 18px; background: #1d2431;
}
.i text { font-size: 42px; }
```

**Display: none**

```css
.bag {
    display: flex; flex-direction: row; gap: 8px;
}
.i {
    width: 58px; height: 58px;
    align-items: center; justify-content: center;
    border-radius: 14px; background: #1d2431;
}
.i text { font-size: 30px; }
.gone { display: none; }
```

**Visibility: hidden**

```css
.bag {
    display: flex; flex-direction: row; gap: 8px;
}
.i {
    width: 58px; height: 58px;
    align-items: center; justify-content: center;
    border-radius: 14px; background: #1d2431;
}
.i text { font-size: 30px; }
.gone { visibility: hidden; }
```

</details>

---

## display

Chooses how an element arranges the elements inside it, or takes it off the screen.

```css
.inventory {
    display: grid;
}
```

<img src="../../../../../images/css/reference/layout/basics/display-and-visibility/display.webp" alt="Three elements in a flex row, in a grid of two columns, and stacked in a block. In the last container the second element has display: none, and the third moves up into its place" width="880">

<details>
<summary>The CSS in these pictures</summary>

Leaving out the background and the captions:

```css
/* display */
.hold {
    width: 146px; height: 140px;
    gap: 4px;
}
.d0 { flex-direction: row; }
.d1 {
    display: grid; grid-template-columns: 1fr 1fr; grid-auto-rows: 40px;
}
.d2 { display: block; }
.d3 .b { display: none; }

/* block margins */
.hold { width: 190px; }
.bk { display: block; }
.m { margin: 20px; }
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `flex` | arranges its elements in a row or column, as [Flexbox](flexbox.md) describes | `display: flex` |
| `grid` | arranges them in columns and rows, as [Grid](grid.md) describes | `display: grid` |
| `block` | stacks them from top to bottom, each as wide as the container. Text is the exception: pieces of text next to each other join into one paragraph, and wrap together. [gap](flexbox.md#gap) does nothing here | `display: block` |
| `flow`, `flow-root` | the same as `block` | `display: flow-root` |
| `inline` | the element joins the paragraph around it, like a word in a sentence, and breaks across lines with it. Its container needs `display: block`, as [Inline elements and floats](../flow/inline-and-floats.md) explains | `display: inline` |
| `inline-block` | the element sits in the paragraph as one piece, like a picture in a sentence, and never breaks across lines. Its container needs `display: block`, as [Inline elements and floats](../flow/inline-and-floats.md) explains | `display: inline-block` |
| `inline-flex` | `inline-block` on the outside, and a flexbox for the elements inside it | `display: inline-flex` |
| `inline-grid` | `inline-block` on the outside, and a grid for the elements inside it | `display: inline-grid` |
| `list-item` | a `block` with a bullet or a number in front of it. [Lists](../flow/lists.md) explains them | `display: list-item` |
| `grid-lanes` | a grid for cards of different heights: each card goes wherever there's most room, like bricks of different sizes in a wall. [Grid lanes](grid-lanes.md) explains it | `display: grid-lanes` |
| `inline-grid-lanes` | `grid-lanes`, for an element that sits in a paragraph | `display: inline-grid-lanes` |
| `-webkit-box` | the web's old name for a flexbox. It's read as `flex`, in a row | `display: -webkit-box` |
| `table`, `inline-table` and the `table-` values | the element is a table or one of its pieces, as [Tables](../flow/tables.md#the-table-values-of-display) lists | `display: table` |
| `none` | the element isn't there: it takes no room, isn't drawn and can't be clicked | `display: none` |

**How it combines:**

- **In a `block`, margins above and below that meet merge into one,** as on the web. In `flex` and `grid` they add up.

  <img src="../../../../../images/css/reference/layout/basics/display-and-visibility/block-margins.webp" alt="Two elements with a 20 pixel margin each. In a flex column they're 40 pixels apart, and in a block 20 pixels apart" width="560">

- The web's `display: contents` doesn't work here. <!-- wrong -->

**Default:** `flex`. The web starts at `block` or `inline` · **Inherited:** no · **Animates:** yes: an element fading to
`none` stays until the [transition](../../motion/transitions.md#transition) ends

---

## visibility

Hides an element but keeps its space, so nothing around it moves.

The same three elements, then the second one hidden, then the second one with [display](#display): `none`, which closes
the gap instead:

<img src="../../../../../images/css/reference/layout/basics/display-and-visibility/visibility.webp" alt="Three columns of three numbered elements. In the first all three show. In the second there is an empty gap where 2 was. In the third, 3 has moved up into 2's place" width="880">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.hold {
    width: 146px; height: 150px;
    gap: 4px;
}
.v1 .b { visibility: hidden; }
.v2 .b { display: none; }
```

</details>

```css
.reward {
    visibility: hidden;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `visible` | shows the element | `visibility: visible` |
| `hidden` | doesn't draw it, and players can't click it, but it still takes up its room | `visibility: hidden` |
| `collapse` | the same as `hidden`. On the web it closes up a table's row instead, which CrystalGUI doesn't do | `visibility: collapse` |

**How it combines:** it's inherited, so the elements inside are hidden too. **One of them can show itself again** with
`visibility: visible`, which `display: none` and [opacity](../../images/filters.md#opacity) can't do.

**Default:** `visible` · **Inherited:** yes · **Animates:** no

---

## content-visibility

Leaves out everything inside an element, while the element itself stays. It's for contents that nobody can see right
now, such as the pages of a book that's closed: the book is drawn, and none of its pages cost anything.

```css
.book:not(:hover) {
    content-visibility: hidden;
}
```

While the pointer is away, the book is drawn with its background and border and nothing inside it. When the pointer is
on it, its contents appear.

<p><img src="../../../../../images/css/reference/layout/basics/display-and-visibility/content-visibility.webp" alt="A brown book with a gold border, twice. With content-visibility hidden, it is empty. With visible, it shows the words Wolf lore and They howl twice before snow" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.book {
    width: 310px; height: 150px;
    gap: 12px;
    padding: 16px;
    border: 3px solid #c9a15a;
}
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `visible` | the contents are there as usual | `content-visibility: visible` |
| `hidden` | the contents aren't laid out, drawn or clickable. An element that took its size from them gets smaller, so give it a size if it shouldn't | `content-visibility: hidden` |
| `auto` | the same as `visible`. A browser uses it to skip contents that are scrolled out of view | `content-visibility: auto` |

**How it combines:** [visibility](#visibility) keeps the room the contents take, and an element inside can show itself
again. `content-visibility: hidden` keeps no room for them, and nothing inside can.

**Default:** `visible` · **Inherited:** no · **Animates:** no

