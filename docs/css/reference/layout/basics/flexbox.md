---
title: Flexbox
description: Every value for putting elements in rows and columns, spreading and lining them up, wrapping them and sharing out room.
sidebar_position: 4
kind: reference
---

# Flexbox

<!-- remake: python tools/studio/studio.py take css/reference/layout/basics/flexbox -->

Pause the game and look at the menu: buttons stacked down the middle, all the same width. Close it and look at your
hotbar: nine slots across, evenly spaced. **Both of those are a line of elements, and arranging a line is what flexbox
does.** Which way it runs, where things sit in it, who gets the leftover room.

If you learn one layout page, make it this one. Most of most UIs is flexbox.

### How it works

You make a container and put elements in it:

```java
UIElement menu = new UIElement();          // the container
menu.addClass("menu");
menu.append(new Button("Map"));            // the elements inside it
menu.append(new Button("Quests"));
Button close = new Button("Close");
close.addClass("close");
menu.append(close);
```

**Every container in CrystalGUI is already a flexbox,** so there's nothing to switch on. Until you say otherwise, it puts its
elements in a **column**, one under the other, each as wide as the container. Then you change that in CSS:

```css
.menu {
    flex-direction: row;       /* side by side */
    gap: 10px;                 /* with room between them */
}

.close {
    margin-left: auto;         /* and this one at the far end */
}
```

<p><img src="../../../../../images/css/reference/layout/basics/flexbox/intro.webp" alt="Three buttons, Map, Quests and Close. With no CSS they're in a column, each the full width. With flex-direction: row they sit side by side. With a gap they have room between them. With margin-left: auto, Close moves to the far end" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.menu { width: 400px; padding: 8px; }
.menu button { padding: 8px 18px; }
.s1, .s2, .s3 { flex-direction: row; }
.s2, .s3 { gap: 10px; }
.s3 .c { margin-left: auto; }
```

</details>

### Things you can make

Once you have those three lines, you have most of a game's UI. All four of these are flexbox, and none needs more than a few properties:

<p><img src="../../../../../images/css/reference/layout/basics/flexbox/make.webp" alt="Four UIs made with flexbox. A pause menu with three buttons stacked. A hotbar of four item slots in a row. A title bar with a back arrow at the left, the word Settings in the middle and a close button at the right. A player row with a fox avatar, the name Efe taking the room, and a green ping at the end" width="880"></p>

- **A pause menu:** a column, which is what you get by default. The buttons stretch to the menu's width by themselves.
- **A hotbar:** `flex-direction: row` and a `gap`. That's the whole thing.
- **A title bar:** `justify-content: space-between` puts the first at one end, the last at the other, and the title between them.
- **A player row:** the name has `flex-grow: 1`, so it takes all the room that's left and pushes the ping to the far end.

<details>
<summary>The CSS for these</summary>

**A pause menu**

```css
.menu { width: 230px; gap: 12px; }
.b {
    height: 48px;
    align-items: center; justify-content: center;
    border-radius: 12px; background: #3b475c;
}
.b text { font-size: 18px; }
.quit { background: #7a3b46; }
```

**A hotbar**

```css
.bar {
    flex-direction: row; gap: 7px;
    padding: 8px;
    border-radius: 16px; background: #1d2431;
}
.slot {
    width: 54px; height: 54px;
    align-items: center; justify-content: center;
    border: 3px solid #3b475c; border-radius: 11px;
}
.slot text { font-size: 30px; }
.on { border-color: #d9a93f; background: #4a3f22; }
```

**A title bar**

```css
.bar {
    width: 254px;
    flex-direction: row; align-items: center; justify-content: space-between;
    padding: 9px;
    border-radius: 16px; background: #1d2431;
}
.title { font-size: 21px; font-weight: bold; }
.k {
    width: 44px; height: 44px;
    align-items: center; justify-content: center;
    border-radius: 11px; background: #3b475c;
}
.k text { font-size: 20px; }
```

**A player row**

```css
.row {
    width: 254px;
    flex-direction: row; align-items: center; gap: 12px;
    padding: 11px;
    border-radius: 18px; background: #1d2431;
}
.face {
    width: 54px; height: 54px;
    align-items: center; justify-content: center;
    border-radius: 50%; background: #b4632f;
}
.face text { font-size: 31px; }
.name { flex-grow: 1; }
.name text { font-size: 21px; font-weight: bold; }
.ping {
    padding: 6px 10px;
    border-radius: 10px; background: #2f5a41;
}
.ping text { color: #86efac; }
```

</details>

### Along the line and across it

Everything in flexbox is about two directions. **Along** is the way the line goes. **Across** is the other way. They swap
when you turn a row into a column:

<p><img src="../../../../../images/css/reference/layout/basics/flexbox/along-across.webp" alt="In a row, along goes from left to right and across goes down. In a column, along goes down and across goes from left to right" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.side {
    flex-direction: row; align-items: center; gap: 12px;
}
.box { align-items: center; gap: 8px; }
.r {
    width: 200px; height: 120px;
    flex-direction: row; gap: 6px; align-items: flex-start;
}
.k {
    width: 120px; height: 150px;
    gap: 6px; align-items: flex-start;
}
```

</details>

So [justify-content](#justify-content) always works along the line, and [align-items](#align-items) always works across
it, whichever way that is on the screen.

### When to use it

Use flexbox when your elements make **one line**: a toolbar, a menu, a title with a button at its end, a column of
settings. If they need to line up in columns **and** rows at the same time, as in an inventory, use a [grid](grid.md).

| Set it on | Property | What it does |
|---|---|---|
| the container | [flex-direction](#flex-direction) | whether the line is a row or a column |
| the container | [justify-content](#justify-content) | spreads the elements along the line |
| the container | [align-items](#align-items) | lines them up across it |
| the container | [gap](#gap) | room between them |
| the container | [reading-flow](../../player-interaction.md#reading-flow), [reading-order](../../player-interaction.md#reading-order) | the order Tab moves through them |
| the container | [flex-wrap](#flex-wrap), [align-content](#align-content) | more than one line |
| an element inside | [align-self](#align-self) | lines up that one element |
| an element inside | [flex-grow](#flex-grow), [flex-shrink](#flex-shrink), [flex-basis](#flex-basis), [flex](#flex) | how much of the room it takes |
| an element inside | [order](#order) | moves it earlier or later in the line |

**If you know CSS from the web:** here a container is already `display: flex`, the line starts as a `column`, and
elements don't shrink.

---

## flex-direction

Chooses which way the elements inside run.

```css
.toolbar {
    flex-direction: row;
}
```

The toolbar's elements sit side by side. Here are the same three elements with each value:

<img src="../../../../../images/css/reference/layout/basics/flexbox/direction.webp" alt="Three numbered elements arranged four ways: down a column, up it, across a row from the left, and from the right" width="880">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.hold {
    width: 150px; height: 150px;
    gap: 4px; align-items: flex-start;
}
.a { flex-direction: column; }
.b { flex-direction: column-reverse; }
.c { flex-direction: row; }
.d { flex-direction: row-reverse; }
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `column` | from top to bottom | `flex-direction: column` |
| `column-reverse` | from bottom to top | `flex-direction: column-reverse` |
| `row` | from left to right | `flex-direction: row` |
| `row-reverse` | from right to left | `flex-direction: row-reverse` |

**How it combines:** it decides what "along" and "across" mean for every other property on this page.

**Default:** `column`. The web starts at `row` · **Inherited:** no · **Animates:** no

**Used in:** [Arrange elements in rows and columns](../../../introduction/06-arrange-elements-in-rows-and-columns.md)

---

## justify-content

Spreads the elements along the line, using the room that's left over.

```css
.toolbar {
    flex-direction: row;
    justify-content: space-between;
}
```

**In a row**, the room is shared from left to right:

<img src="../../../../../images/css/reference/layout/basics/flexbox/justify-content.webp" alt="Three elements in a row, six ways: at the start, in the middle, at the end, with the room between them, around them, and spread evenly" width="880">

<details>
<summary>The CSS in these pictures</summary>

Leaving out the background and the captions:

```css
/* justify content */
.bar { width: 420px; flex-direction: row; }
.j0 { justify-content: flex-start; }
.j1 { justify-content: center; }
.j2 { justify-content: flex-end; }
.j3 { justify-content: space-between; }
.j4 { justify-content: space-around; }
.j5 { justify-content: space-evenly; }

/* justify content column */
.tall {
    width: 96px; height: 230px;
    align-items: center;
}
```

</details>

**In a column**, it's shared from top to bottom, so the container needs to be taller than its elements:

<img src="../../../../../images/css/reference/layout/basics/flexbox/justify-content-column.webp" alt="Three elements in a column, six ways: at the top, in the middle, at the bottom, with the room between them, around them, and spread evenly" width="880">

**Values**

| Value | What it does | Try |
|---|---|---|
| `flex-start` | all at the start of the line | `justify-content: flex-start` |
| `center` | all in the middle | `justify-content: center` |
| `flex-end` | all at the end | `justify-content: flex-end` |
| `space-between` | the first and last at the ends, with the room shared between the elements | `justify-content: space-between` |
| `space-around` | the same room on both sides of each element, so the ends get half as much as between | `justify-content: space-around` |
| `space-evenly` | the same room between the elements and at the ends | `justify-content: space-evenly` |
| `start`, `end` | the same as `flex-start` and `flex-end`, where the direction isn't reversed | `justify-content: end` |
| `normal` | at the start of the line. In a [grid](grid.md), `auto` columns share the room left over | `justify-content: normal` |
| `left`, `right` | the same as `start` and `end` | `justify-content: right` |
| `flow-start`, `flow-end` | the same as `flex-start` and `flex-end` | `justify-content: flow-end` |

**How it combines:**

- It only has room to share if the elements don't fill the line. [flex-grow](#flex-grow) takes that room first.
- An [auto margin](spacing.md#centre-and-push-with-auto) on an element takes the room first too.

**Default:** `normal` · **Inherited:** no · **Animates:** no

**Used in:** [Arrange elements in rows and columns](../../../introduction/06-arrange-elements-in-rows-and-columns.md)

---

## align-items

Lines the elements up across the line.

```css
.toolbar {
    flex-direction: row;
    align-items: center;
}
```

These pictures use two elements: `Aa`, with big text, and `ag`, with small text. **On their own**, each is only
as big as its words and padding. Then each value moves or stretches them inside the dashed container.

**In a row**, they're lined up from top to bottom. With `baseline`, `ag` moves down until its letters stand on the same
line as the letters in `Aa`. That line is the **baseline**: the one you'd write on in a ruled notebook, with only tails
like the *g*'s going below it:

<img src="../../../../../images/css/reference/layout/basics/flexbox/align-items.webp" alt="Aa and ag on their own, then in a row with stretch, flex-start, center, flex-end and baseline. stretch makes both as tall as the row, the next three put them at the top, middle and bottom, and baseline moves ag down so that its letters stand on the same line as the letters of Aa" width="880">

<details>
<summary>The CSS in these pictures</summary>

Leaving out the background and the captions:

```css
/* align items */
.a0 { align-items: stretch; }
.a1 { align-items: flex-start; }
.a2 { align-items: center; }
.a3 { align-items: flex-end; }
.a4 { align-items: baseline; }
.hold, .loose {
    width: 190px; height: 120px;
    flex-direction: row; gap: 6px; justify-content: center;
}
.loose {
    align-items: flex-start;
    padding: 4px;
    border: 2px solid #00000000;
}

/* align items column */
.hold, .loose {
    width: 190px; height: 140px;
    gap: 6px;
}
```

</details>

**In a column**, they're lined up from left to right, and `stretch` makes both as wide as the container.
`baseline` looks the same as `flex-start` here, because the elements are above one another, not side by side:

<img src="../../../../../images/css/reference/layout/basics/flexbox/align-items-column.webp" alt="Aa and ag on their own, then in a column with stretch, flex-start, center, flex-end and baseline. stretch makes both as wide as the column, the next three put them at the left, middle and right, and baseline looks like flex-start" width="880">

**Values**

| Value | What it does | Try |
|---|---|---|
| `stretch` | each element fills the line's whole height, or width in a column | `align-items: stretch` |
| `flex-start` | at the top of a row, or the left of a column | `align-items: flex-start` |
| `center` | in the middle | `align-items: center` |
| `flex-end` | at the bottom of a row, or the right of a column | `align-items: flex-end` |
| `baseline` | in a row, the letters of each element's first line of text stand on one line | `align-items: baseline` |
| `start`, `end` | the same as `flex-start` and `flex-end`, where the direction isn't reversed | `align-items: end` |
| `self-start`, `self-end` | the same as `start` and `end` | `align-items: self-end` |
| `flow-start`, `flow-end` | the same as `flex-start` and `flex-end` | `align-items: flow-end` |
| `last baseline` | the same as `end` | `align-items: last baseline` |

- **`safe` or `unsafe` can go before a position,** such as `safe center`. CrystalGUI reads it, and it changes nothing.

**How it combines:**

- **`stretch` only works on an element with no size set** that way, such as `height: auto` in a row.
- [align-self](#align-self) on an element wins over it.

**Default:** `stretch` · **Inherited:** no · **Animates:** no

**Used in:** [Arrange elements in rows and columns](../../../introduction/06-arrange-elements-in-rows-and-columns.md)

---

## align-self

Lines up one element across the line, whatever the container's [align-items](#align-items) says.

```css
.close {
    align-self: flex-start;
}
```

**In a row**, each element picks where it sits from top to bottom:

<img src="../../../../../images/css/reference/layout/basics/flexbox/align-self.webp" alt="Four elements in one row, each with its own align-self: one stretched, one at the top, one in the middle, one at the bottom" width="826">

<details>
<summary>The CSS in these pictures</summary>

Leaving out the background and the captions:

```css
/* align self */
.hold {
    width: 560px; height: 150px;
    flex-direction: row; gap: 8px;
}

/* align self column */
.hold { width: 360px; gap: 8px; }
```

</details>

**In a column**, it picks where it sits from left to right:

<img src="../../../../../images/css/reference/layout/basics/flexbox/align-self-column.webp" alt="The same four elements in a column: one as wide as the column, one at the left, one in the middle, one at the right" width="826">

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | what the container's `align-items` says | `align-self: auto` |
| Any value of [align-items](#align-items) | that, for this element | `align-self: center` |

**How it combines:** in a column, `align-self: flex-start` makes an element only as wide as its contents.

**Default:** `auto` · **Inherited:** no · **Animates:** no

---

## align-content

When the elements [wrap](#flex-wrap) onto several lines, spreads those lines across the container.

```css
.grid {
    flex-direction: row;
    flex-wrap: wrap;
    align-content: center;
}
```

**In a row**, the lines are rows, and they're spread from top to bottom:

<img src="../../../../../images/css/reference/layout/basics/flexbox/align-content.webp" alt="Five elements wrapped onto three rows, seven ways: at the top, in the middle, at the bottom, stretched to fill, and with the room between the rows, around them, and spread evenly" width="880">

<details>
<summary>The CSS in these pictures</summary>

Leaving out the background and the captions:

```css
/* align content */
.c0 { align-content: flex-start; }
.c1 { align-content: center; }
.c2 { align-content: flex-end; }
.c3 { align-content: stretch; }
.c4 { align-content: space-between; }
.c5 { align-content: space-around; }
.c6 { align-content: space-evenly; }
.hold {
    width: 150px; height: 140px;
    flex-direction: row; flex-wrap: wrap; gap: 4px;
}

/* align content column */
.hold {
    width: 150px; height: 140px;
    flex-wrap: wrap; gap: 4px;
}
```

</details>

**In a column**, the lines are columns, and they're spread from left to right:

<img src="../../../../../images/css/reference/layout/basics/flexbox/align-content-column.webp" alt="Five elements wrapped onto two columns, seven ways: at the left, in the middle, at the right, stretched to fill, and with the room between the columns, around them, and spread evenly" width="880">

**Values**

| Value | What it does | Try |
|---|---|---|
| `flex-start` | the lines at the start | `align-content: flex-start` |
| `center` | in the middle | `align-content: center` |
| `flex-end` | at the end | `align-content: flex-end` |
| `space-between` | the first and last at the edges | `align-content: space-between` |
| `space-around`, `space-evenly` | room around each line | `align-content: space-around` |
| `stretch` | the lines grow to fill the container | `align-content: stretch` |

**How it combines:** it does nothing with `flex-wrap: nowrap`, which has one line.

**Default:** `flex-start`. The web starts at `stretch` · **Inherited:** no · **Animates:** no

---

<a id="row-gap"></a><a id="column-gap"></a>
## gap

Leaves room between the elements, and none before the first or after the last.

```css
.inventory {
    flex-direction: row;
    flex-wrap: wrap;
    gap: 8px;
}
```

**With two numbers, the first goes between rows and the second between columns.** So the first is the up-and-down room
(y), and the second the left-and-right room (x). That's standard CSS, in the same order as
[margin](spacing.md#margin), where `10px 20px` also means top and bottom first, then left and right. It stays the same
whichever way the line goes:

<img src="../../../../../images/css/reference/layout/basics/flexbox/gap-axes.webp" alt="Six elements with gap: 16px 40px, in a row and in a column. In both, a gold strip shows 16 pixels between the rows and a pink strip shows 40 pixels between the columns. Only the order of the numbered elements differs" width="880">

<details>
<summary>The CSS in these pictures</summary>

Leaving out the background and the captions:

```css
/* gap axes */
.pad { border: 2px dashed #7f8da5; padding: 6px; }
.grid {
    width: 260px; height: 104px;
    flex-wrap: wrap; align-content: flex-start; gap: 16px 40px;
}
.across { flex-direction: row; }
.down { flex-direction: column; }
.between-cols {
    position: absolute; left: 60px; top: 0;
    width: 40px; height: 104px;
}
.between-rows {
    position: absolute; left: 0; top: 44px;
    width: 260px; height: 16px;
}

/* gap */
.hold {
    width: 146px;
    flex-direction: row; flex-wrap: wrap;
}
.g0 { gap: 0; }
.g1 { gap: 8px; }
.g2 { gap: 24px; }
.g3 { gap: 6px 30px; }

/* gap column */
.hold {
    width: 146px; height: 232px;
    flex-wrap: wrap; align-content: flex-start;
}
```

</details>

**In a row** that wraps:

<img src="../../../../../images/css/reference/layout/basics/flexbox/gap.webp" alt="Six elements wrapped onto several rows, with no gap, 8 pixels, 24 pixels, and 6 pixels between rows with 30 between columns" width="880">

**In a column** that wraps:

<img src="../../../../../images/css/reference/layout/basics/flexbox/gap-column.webp" alt="Six elements in a column that wraps, with no gap, 8 pixels, 24 pixels, and 6 pixels between rows with 30 between columns" width="880">

**Values**

| Value | What it does | Try |
|---|---|---|
| one length or percentage | that much room both ways | `gap: 8px` |
| two | between rows (up and down), then between columns (left and right) | `gap: 6px 30px` |

**One way at a time:** `row-gap` and `column-gap` each take one value.

<a id="grid-gap"></a><a id="grid-row-gap"></a><a id="grid-column-gap"></a>**Old names:** CSS from the web sometimes says `grid-gap`, `grid-row-gap` and `grid-column-gap`. They're read as `gap`,
`row-gap` and `column-gap`.

**How it combines:**

- The gaps are added to any [margins](spacing.md#margin).
- `gap` doesn't take `em`, and a gap can't be negative.
- In a grid it works the same way.

**Default:** `0` · **Inherited:** no · **Animates:** yes

**Used in:** [Arrange elements in rows and columns](../../../introduction/06-arrange-elements-in-rows-and-columns.md)

---

## flex-wrap

Chooses whether elements that don't fit go onto another line.

```css
.inventory {
    flex-direction: row;
    flex-wrap: wrap;
}
```

**In a row**, new lines are new rows:

<img src="../../../../../images/css/reference/layout/basics/flexbox/wrap.webp" alt="Seven elements in a narrow row. With nowrap they run out past the end. With wrap they go onto three rows. With wrap-reverse the new rows go above" width="853">

<details>
<summary>The CSS in these pictures</summary>

Leaving out the background and the captions:

```css
/* wrap */
.hold {
    width: 196px;
    flex-direction: row; gap: 4px;
}
.w1 { flex-wrap: wrap; }
.w2 { flex-wrap: wrap-reverse; }

/* wrap column */
.hold {
    width: 130px; height: 150px;
    gap: 4px;
}
```

</details>

**In a column**, new lines are new columns:

<img src="../../../../../images/css/reference/layout/basics/flexbox/wrap-column.webp" alt="Seven elements in a short column. With nowrap they run out past the bottom. With wrap they go into three columns, left to right. With wrap-reverse the columns go right to left" width="853">

**Values**

| Value | What it does | Try |
|---|---|---|
| `nowrap` | one line, however long it gets | `flex-wrap: nowrap` |
| `wrap` | new lines below a row, or to the right of a column | `flex-wrap: wrap` |
| `wrap-reverse` | new lines above, or to the left | `flex-wrap: wrap-reverse` |

**How it combines:** [align-content](#align-content) spreads the lines, and [gap](#gap) keeps them apart.

**Default:** `nowrap` · **Inherited:** no · **Animates:** no

---

## flex-grow

Lets an element take a share of the room that's left over in the line.

```css
.search {
    flex-grow: 1;
}
```

**The number is how many parts of the left-over room the element takes.** It isn't a size, so it has no unit, and it
only means something next to the other elements' numbers.

Take a row `600px` wide, with three elements that start `100px` wide. Together they use `300px`, so `300px` is left
over. With `flex-grow` set to `1`, `2` and `3`:

1. Add the numbers up: `1 + 2 + 3` is `6` parts.
2. Cut the left-over room into that many: `300px ÷ 6` makes each part `50px`.
3. Give each element its parts: `50px`, `100px` and `150px` more. They end up `150px`, `200px` and `250px` wide.

<img src="../../../../../images/css/reference/layout/basics/flexbox/grow-numbers.webp" alt="A 600 pixel row of three elements that start 100 pixels wide, leaving 300 over. With 1, 1 and 1 each gets 100 more. With 1, 2 and 3 they get 50, 100 and 150 more. With 0, 1 and 0 the middle one gets all 300, and with 0, 3 and 0 it gets the same 300" width="880">

<details>
<summary>The CSS in these pictures</summary>

Leaving out the background and the captions:

```css
/* grow numbers */
.bar { flex-direction: row; }
.spare {
    width: 300px; height: 42px;
    align-items: center; justify-content: center;
}
.b0i0, .b0i1, .b0i2, .b3i0, .b3i2, .b4i0, .b4i2 {
    flex-basis: 100px; flex-grow: 0; flex-shrink: 0;
}
.b0, .b1, .b2, .b3, .b4 { width: 612px; }
.b1i0, .b1i1, .b1i2, .b2i0, .b3i1 {
    flex-basis: 100px; flex-grow: 1; flex-shrink: 0;
}
.b2i1 {
    flex-basis: 100px; flex-grow: 2; flex-shrink: 0;
}
.b2i2, .b4i1 {
    flex-basis: 100px; flex-grow: 3; flex-shrink: 0;
}

/* grow */
.bar {
    width: 420px;
    flex-direction: row; gap: 4px;
}
.b .n2, .c .item, .d .item { flex-grow: 1; }
.d .n2 { flex-grow: 2; }

/* grow column */
.bar {
    width: 110px; height: 240px;
    gap: 4px;
}
```

</details>

So equal numbers share equally, and `0` takes nothing. When only one element grows, it gets all the room, whether its
number is `1` or `3`.

**In a row**, growing makes elements wider:

<img src="../../../../../images/css/reference/layout/basics/flexbox/grow.webp" alt="Three elements in a row. With no flex-grow they sit at the start. When Quests grows, it fills the row. When all grow, they share it. When Quests has 2 and the others 1, it takes twice as much of the spare room" width="880">

**In a column**, it makes them taller:

<img src="../../../../../images/css/reference/layout/basics/flexbox/grow-column.webp" alt="Three elements in a tall column. With no flex-grow they sit at the top. When Quests grows, it fills the column. When all grow, they share it. When Quests has 2 and the others 1, it takes twice as much of the spare room" width="880">

**Values**

| Value | What it does | Try |
|---|---|---|
| `0` | the element keeps its own size | `flex-grow: 0` |
| A number | that many parts of the left-over room | `flex-grow: 2` |
| A number below `1`, when all of them add up to less than `1` | only that much of the room is shared: one element with `0.5` takes half | `flex-grow: 0.5` |

**How it combines:**

- It shares only the room that's **left over**, on top of each element's own size. For equal sizes, give them
  [flex-basis](#flex-basis): `0` too.
- [max-width](size.md#max-width) and [max-height](size.md#max-height) stop it.
- To fill a container's whole height in a column, use `height: 0` and `flex-grow: 1`. Without `height: 0`, an element
  with tall contents stays that tall.

**Default:** `0` · **Inherited:** no · **Animates:** yes

**Used in:** [Arrange elements in rows and columns](../../../introduction/06-arrange-elements-in-rows-and-columns.md)

---

## flex-shrink

Lets an element get smaller when the line is too short for everything in it.

```css
.label {
    flex-shrink: 1;
}
```

This is the opposite of [flex-grow](#flex-grow), for when the elements' starting sizes add up to **more** than the line.
**The number is how many parts of the extra the element gives up.** It has no unit either.

Take a row `450px` wide, with three elements that start `200px` wide: `600px`, which is `150px` too much. With
`flex-shrink` set to `0`, `1` and `2`, that's `3` parts of `50px`, so they give up nothing, `50px` and `100px`.

<img src="../../../../../images/css/reference/layout/basics/flexbox/shrink-numbers.webp" alt="Three 200 pixel elements in a 450 pixel row. With 0 they stick out past the end. With 1, 1 and 1 each gives up 50. With 0, 1 and 2 they give up 0, 50 and 100. A 300 and a 100 pixel element, both 1, in a 300 pixel row give up 75 and 25" width="880">

<details>
<summary>The CSS in these pictures</summary>

Leaving out the background and the captions:

```css
/* shrink numbers */
.bar { flex-direction: row; }
.spare {
    width: 300px; height: 42px;
    align-items: center; justify-content: center;
}
.b0i0, .b0i1, .b0i2, .b2i0 {
    flex-basis: 200px; flex-grow: 0; flex-shrink: 0;
}
.b0, .b1, .b2 { width: 462px; }
.b1i0, .b1i1, .b1i2, .b2i1 {
    flex-basis: 200px; flex-grow: 0; flex-shrink: 1;
}
.b2i2 {
    flex-basis: 200px; flex-grow: 0; flex-shrink: 2;
}
.b3i0 {
    flex-basis: 300px; flex-grow: 0; flex-shrink: 1;
}
.b3i1 {
    flex-basis: 100px; flex-grow: 0; flex-shrink: 1;
}
.b3 { width: 312px; }

/* shrink */
.bar {
    width: 250px;
    flex-direction: row; gap: 4px;
}
.b .item { flex-shrink: 1; }

/* shrink column */
.bar {
    width: 140px; height: 96px;
    gap: 4px;
}
```

</details>

**A bigger element gives up more, even with the same number.** CrystalGUI multiplies each number by the element's
starting size, not counting its padding and border, and shares the extra by that. In the last row of the picture,
that's `1 × 300` against `1 × 100`, so the first gives up three quarters of the `100px`, which is `75px`.

**In a row** that's too narrow, elements get narrower:

<img src="../../../../../images/css/reference/layout/basics/flexbox/shrink.webp" alt="Three elements in a row too narrow for them. With flex-shrink: 0 the last one sticks out. With flex-shrink: 1 all three get narrower and their words wrap" width="853">

**In a column** that's too short, they get shorter:

<img src="../../../../../images/css/reference/layout/basics/flexbox/shrink-column.webp" alt="Three elements in a column too short for them. With flex-shrink: 0 the last one sticks out of the bottom. With flex-shrink: 1 all three get shorter and fit" width="853">

**Values**

| Value | What it does | Try |
|---|---|---|
| `0` | the element keeps its size, and the line overflows | `flex-shrink: 0` |
| A number | that many parts of the extra. `2` gives up twice as much as a `1` of the same size | `flex-shrink: 1` |

**How it combines:** an element can shrink narrower than its words, because [min-width](size.md#min-width) starts at
`0`. Set a `min-width` to give it a floor.

**Default:** `0`. The web starts at `1` · **Inherited:** no · **Animates:** yes

---

## flex-basis

Sets the size an element starts from, before it grows or shrinks.

```css
.column {
    flex-grow: 1;
    flex-basis: 0;
}
```

**`flex-basis` is the size an element gets first, before any room is shared out or taken back.** Unlike the two numbers
above, it's a size, such as `200px`, `50%` or `0`. [flex-grow](#flex-grow) adds to it, and
[flex-shrink](#flex-shrink) takes from it.

Each of these is a `600px` row where all three elements have `flex-grow: 1`:

<img src="../../../../../images/css/reference/layout/basics/flexbox/basis-numbers.webp" alt="Three growing elements in a 600 pixel row. Starting from 0 each gets 200. Starting from 100 each, they get 100 more and are 200 again. Starting from 300, 0 and 0, each gets 100 more, ending 400, 100 and 100" width="880">

<details>
<summary>The CSS in these pictures</summary>

Leaving out the background and the captions:

```css
/* basis numbers */
.bar { flex-direction: row; }
.spare {
    width: 300px; height: 42px;
    align-items: center; justify-content: center;
}
.b0i0, .b0i1, .b0i2, .b2i1, .b2i2 {
    flex-basis: 0px; flex-grow: 1; flex-shrink: 0;
}
.b0, .b1, .b2 { width: 612px; }
.b1i0, .b1i1, .b1i2 {
    flex-basis: 100px; flex-grow: 1; flex-shrink: 0;
}
.b2i0 {
    flex-basis: 300px; flex-grow: 1; flex-shrink: 0;
}

/* basis */
.bar {
    width: 440px;
    flex-direction: row; gap: 4px;
}
.b .item { flex-basis: 0; }
.c .n1 { flex-basis: 200px; }

/* basis column */
.bar {
    width: 84px; height: 260px;
    gap: 4px;
}
.c .n1 { flex-basis: 120px; }
```

</details>

With the two lines of CSS above, elements are the same size whatever is in them. With `auto`, what's in them is their
starting size.

**In a row**, `flex-basis` is a starting width:

<img src="../../../../../images/css/reference/layout/basics/flexbox/basis.webp" alt="Three growing elements. With flex-basis auto, Quest log is wider because it started wider. With 0 all three are equal. With 200px on Map, it ends up much wider" width="880">

**In a column**, it's a starting height. *Quest log* is on two lines here, so with `auto` it starts taller:

<img src="../../../../../images/css/reference/layout/basics/flexbox/basis-column.webp" alt="Three growing elements in a column. With flex-basis auto, Quest log is taller because it started taller. With 0 all three are equal. With 120px on Map, it ends up much taller" width="880">

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | the element's own [width](size.md#width) in a row, or [height](size.md#height) in a column, or its contents | `flex-basis: auto` |
| A length, percentage or `em` | starts at that size | `flex-basis: 200px` |
| `0` | starts at nothing, so growing shares the whole line | `flex-basis: 0` |
| `content` | starts at the size of its contents. It works in [flex](#flex), where it's read as `auto` | `flex: 1 1 content` |
| `min-content`, `max-content`, `fit-content` | starts at that size of its contents: the narrowest they can wrap to, their width on one line, or the second as far as there's room | `flex-basis: max-content` |

**How it combines:** along the line, it's used instead of `width` or `height`.

**Default:** `auto` · **Inherited:** no · **Animates:** yes

---

## flex

Sets [flex-grow](#flex-grow), [flex-shrink](#flex-shrink) and [flex-basis](#flex-basis) at once.

```css
.column {
    flex: 1;
}
```

Each column takes an equal share of the line.

**With `flex: 1`, `2` or `3`, the number is the element's share of the whole line.** `flex: 2` means `flex-grow: 2` and
`flex-basis: 0`. Every element starts from nothing, so the whole line is left over to be cut into parts: in a `600px`
row, `1`, `2` and `3` make `100px`, `200px` and `300px`. [flex-grow](#flex-grow) on its own is different, because each
element keeps its own size and only shares what's left:

<img src="../../../../../images/css/reference/layout/basics/flexbox/flex-numbers.webp" alt="In a 600 pixel row, flex: 1, 2 and 3 make elements 100, 200 and 300 wide. flex-grow 1, 2 and 3 on elements that start 100 wide make them 150, 200 and 250" width="880">

<details>
<summary>The CSS in these pictures</summary>

Leaving out the background and the captions:

```css
/* flex numbers */
.bar { flex-direction: row; }
.spare {
    width: 300px; height: 42px;
    align-items: center; justify-content: center;
}
.b0i0 {
    flex-basis: 0px; flex-grow: 1; flex-shrink: 1;
}
.b0i1 {
    flex-basis: 0px; flex-grow: 2; flex-shrink: 1;
}
.b0i2 {
    flex-basis: 0px; flex-grow: 3; flex-shrink: 1;
}
.b0, .b1 { width: 612px; }
.b1i0 {
    flex-basis: 100px; flex-grow: 1; flex-shrink: 0;
}
.b1i1 {
    flex-basis: 100px; flex-grow: 2; flex-shrink: 0;
}
.b1i2 {
    flex-basis: 100px; flex-grow: 3; flex-shrink: 0;
}

/* flex */
.bar {
    width: 440px;
    flex-direction: row; gap: 4px;
}
.b .item, .d .item { flex: 1; }
.c .item { flex: auto; }
.d .n3 { flex: 2; }

/* flex column */
.bar {
    width: 100px; height: 260px;
    gap: 4px;
}
```

</details>

The next two pictures compare it with other values. With `flex: 1` all three
are equal. With `flex: auto`, *Quest log* stays bigger, because it started bigger. In the last one, *Bag* has
`flex: 2` and the other two have `flex: 1`.

**In a row:**

<img src="../../../../../images/css/reference/layout/basics/flexbox/flex.webp" alt="Three elements in a row, four ways: with no flex they stay at their own widths, with flex: 1 all are equal, with flex: auto Quest log is widest, and with flex: 2 on Bag it takes the biggest share" width="880">

**In a column:**

<img src="../../../../../images/css/reference/layout/basics/flexbox/flex-column.webp" alt="The same four ways in a column, where the shares are heights" width="880">

**Values**

| Value | `flex-grow`, `flex-shrink`, `flex-basis` | Try |
|---|---|---|
| one number | that, `1`, `0` | `flex: 1` |
| two numbers | those, then `0` | `flex: 2 0` |
| a number and a size | the number, `1`, that size | `flex: 1 200px` |
| two numbers and a size | all three | `flex: 1 0 200px` |
| `none` | `0`, `0`, `auto` | `flex: none` |
| `auto` | `1`, `1`, `auto` | `flex: auto` |
| `initial` | `0`, `0`, `auto`: each of the three goes back to its default value. On the web, the middle one is `1` | `flex: initial` |

**The size can go before or after the numbers,** so `flex: 200px 1` is the same as `flex: 1 200px`. After two numbers,
a size needs a unit, unless it's `0`.

**How it combines:** it sets all three, so `flex: 1` also lets the element shrink.

**Default:** `0 0 auto`. The web starts at `0 1 auto` · **Inherited:** no · **Animates:** yes, as its three properties do

---

## order

Moves an element earlier or later in its container's line, without changing your Java. Elements are in the order your
Java added them, unless one has a different `order`.

```css
.toolbar .close {
    order: 1;
}
```

Every other element in the toolbar keeps `order: 0`, so the close button moves to the end of the line, after all of
them.

<p><img src="../../../../../images/css/reference/layout/basics/flexbox/order.webp" alt="A toolbar with Close, Map and Pack, twice. With order 0, the red Close button is first, where the Java added it. With order 1, it is last" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.toolbar { flex-direction: row; gap: 10px; }
.tool { padding: 14px 12px; }
```

</details>

**Values**

A whole number. Lower numbers come first, and elements with the same number stay in the order your Java added them.

| Value | What it does | Try |
|---|---|---|
| `0` | stays where your Java put it, among the other elements with `0` | `order: 0` |
| A bigger number, such as `1` | moves after every element with a smaller number | `order: 1` |
| A negative number, such as `-1` | moves before every element with `0` | `order: -1` |

**How it combines:**

- **It works in a [grid](grid.md) too,** where it changes which cell an element takes when the grid places it for you.
- **The Tab key still follows the order your Java added them in,** so players moving with the keyboard may jump around.
  In a grid, `reading-flow: grid-order` makes Tab follow `order` too, as [reading-flow](../../player-interaction.md#reading-flow) explains.

**Default:** `0` · **Inherited:** no · **Animates:** yes

---

