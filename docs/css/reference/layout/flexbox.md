---
title: Flexbox
description: Every value for putting elements in rows and columns, spreading and lining them up, wrapping them and sharing out room.
sidebar_position: 3
kind: reference
---

# Flexbox

<!-- remake: python tools/studio/studio.py take css/reference/layout/flexbox -->

Look at the buttons in Minecraft's pause menu, or the slots in your hotbar. Each is a set of things in **one line**: the
buttons go down the screen, and the slots go across it. **Flexbox is how CSS arranges elements in a line like that.** It
decides which way the line goes, where the elements sit in it, and what happens to the room that's left over.

The name is short for *flexible box*. The elements in the line aren't stuck at one size: they can stretch to fill the
room that's left, or squeeze to fit when there isn't enough.

### The container and the elements inside it

Flexbox always involves two kinds of element: a **container**, and the **elements directly inside it**. You make them in
Java, as you'd make anything else:

```java
UIElement menu = new UIElement();          // the container
menu.addClass("menu");
menu.append(new Button("Map"));            // the elements inside it
menu.append(new Button("Quests"));
Button close = new Button("Close");
close.addClass("close");
menu.append(close);
```

**Every container is already a flex container,** so there's nothing to switch on. Until you say otherwise, it puts its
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

<p><img src="../../../../images/css/reference/layout/flexbox/intro.webp" alt="Three buttons, Map, Quests and Close. With no CSS they're in a column, each the full width. With flex-direction: row they sit side by side. With a gap they have room between them. With margin-left: auto, Close moves to the far end" width="740"></p>

### Along the line and across it

Everything in flexbox is about two directions. **Along** is the way the line goes. **Across** is the other way. They swap
when you turn a row into a column:

<p><img src="../../../../images/css/reference/layout/flexbox/along-across.webp" alt="In a row, along goes from left to right and across goes down. In a column, along goes down and across goes from left to right" width="720"></p>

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
| the container | [flex-wrap](#flex-wrap), [align-content](#align-content) | more than one line |
| an element inside | [align-self](#align-self) | lines up that one element |
| an element inside | [flex-grow](#flex-grow), [flex-shrink](#flex-shrink), [flex-basis](#flex-basis), [flex](#flex) | how much of the room it takes |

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

<img src="../../../../images/css/reference/layout/flexbox/direction.webp" alt="Three numbered elements arranged four ways: down a column, up it, across a row from the left, and from the right" width="720">

**Values**

| Value | What it does | Try |
|---|---|---|
| `column` | from top to bottom | `flex-direction: column` |
| `column-reverse` | from bottom to top | `flex-direction: column-reverse` |
| `row` | from left to right | `flex-direction: row` |
| `row-reverse` | from right to left | `flex-direction: row-reverse` |

**How it combines:** it decides what "along" and "across" mean for every other property on this page.

**Default:** `column`. The web starts at `row` · **Inherited:** no · **Animates:** no

**Used in:** [Arrange elements in rows and columns](../../introduction/06-arrange-elements-in-rows-and-columns.md)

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

<img src="../../../../images/css/reference/layout/flexbox/justify-content.webp" alt="Three elements in a row, six ways: at the start, in the middle, at the end, with the room between them, around them, and spread evenly" width="720">

**In a column**, it's shared from top to bottom, so the container needs to be taller than its elements:

<img src="../../../../images/css/reference/layout/flexbox/justify-content-column.webp" alt="Three elements in a column, six ways: at the top, in the middle, at the bottom, with the room between them, around them, and spread evenly" width="720">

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

**How it combines:**

- It only has room to share if the elements don't fill the line. [flex-grow](#flex-grow) takes that room first.
- An [auto margin](spacing.md#centre-and-push-with-auto) on an element takes the room first too.

**Default:** `flex-start` · **Inherited:** no · **Animates:** no

**Used in:** [Arrange elements in rows and columns](../../introduction/06-arrange-elements-in-rows-and-columns.md)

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

**In a row**, they're lined up from top to bottom. With `baseline`, `ag` moves down until the bottom of its line of
text is level with the bottom of the line in `Aa`:

<img src="../../../../images/css/reference/layout/flexbox/align-items.webp" alt="Aa and ag on their own, then in a row with stretch, flex-start, center, flex-end and baseline. stretch makes both as tall as the row, the next three put them at the top, middle and bottom, and baseline lines up the bottoms of their lines of text" width="720">

**In a column**, they're lined up from left to right, and `stretch` makes both as wide as the container.
`baseline` looks the same as `flex-start` here, because the elements are above one another, not side by side:

<img src="../../../../images/css/reference/layout/flexbox/align-items-column.webp" alt="Aa and ag on their own, then in a column with stretch, flex-start, center, flex-end and baseline. stretch makes both as wide as the column, the next three put them at the left, middle and right, and baseline looks like flex-start" width="720">

**Values**

| Value | What it does | Try |
|---|---|---|
| `stretch` | each element fills the line's whole height, or width in a column | `align-items: stretch` |
| `flex-start` | at the top of a row, or the left of a column | `align-items: flex-start` |
| `center` | in the middle | `align-items: center` |
| `flex-end` | at the bottom of a row, or the right of a column | `align-items: flex-end` |
| `baseline` | in a row, the bottoms of the first lines of text line up | `align-items: baseline` |
| `start`, `end` | the same as `flex-start` and `flex-end`, where the direction isn't reversed | `align-items: end` |

**At the moment**, `baseline` lines up the bottom of each line of text, not the bottom of its letters. With two text
sizes, the small letters end a little lower than the big ones.

**How it combines:**

- **`stretch` only works on an element with no size set** that way, such as `height: auto` in a row.
- [align-self](#align-self) on an element wins over it.

**Default:** `stretch` · **Inherited:** no · **Animates:** no

**Used in:** [Arrange elements in rows and columns](../../introduction/06-arrange-elements-in-rows-and-columns.md)

---

## align-self

Lines up one element across the line, whatever the container's [align-items](#align-items) says.

```css
.close {
    align-self: flex-start;
}
```

**In a row**, each element picks where it sits from top to bottom:

<img src="../../../../images/css/reference/layout/flexbox/align-self.webp" alt="Four elements in one row, each with its own align-self: one stretched, one at the top, one in the middle, one at the bottom" width="620">

**In a column**, it picks where it sits from left to right:

<img src="../../../../images/css/reference/layout/flexbox/align-self-column.webp" alt="The same four elements in a column: one as wide as the column, one at the left, one in the middle, one at the right" width="620">

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | what the container's `align-items` says | `align-self: auto` |
| Any value of [align-items](#align-items) | that, for this element | `align-self: center` |

**How it combines:** in a column, `align-self: flex-start` makes an element only as wide as its contents.

**Default:** `auto` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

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

<img src="../../../../images/css/reference/layout/flexbox/align-content.webp" alt="Five elements wrapped onto three rows, seven ways: at the top, in the middle, at the bottom, stretched to fill, and with the room between the rows, around them, and spread evenly" width="720">

**In a column**, the lines are columns, and they're spread from left to right:

<img src="../../../../images/css/reference/layout/flexbox/align-content-column.webp" alt="Five elements wrapped onto two columns, seven ways: at the left, in the middle, at the right, stretched to fill, and with the room between the columns, around them, and spread evenly" width="720">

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

**Used in:** no guides at the moment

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

**In a row** that wraps:

<img src="../../../../images/css/reference/layout/flexbox/gap.webp" alt="Six elements wrapped onto several rows, with no gap, 8 pixels, 24 pixels, and 6 pixels between rows with 30 between columns" width="720">

**In a column** that wraps. The first number is still the room between rows, and the second between columns:

<img src="../../../../images/css/reference/layout/flexbox/gap-column.webp" alt="Six elements in a column that wraps, with no gap, 8 pixels, 24 pixels, and 6 pixels between rows with 30 between columns" width="720">

**Values**

| Value | What it does | Try |
|---|---|---|
| one length or percentage | that much room both ways | `gap: 8px` |
| two | between rows, then between columns | `gap: 6px 30px` |

**One way at a time:** `row-gap` and `column-gap` each take one value.

**How it combines:**

- The gaps are added to any [margins](spacing.md#margin).
- `gap` doesn't take `em`, and a gap can't be negative.
- In a grid it works the same way.

**Default:** `0` · **Inherited:** no · **Animates:** yes

**Used in:** [Arrange elements in rows and columns](../../introduction/06-arrange-elements-in-rows-and-columns.md)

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

<img src="../../../../images/css/reference/layout/flexbox/wrap.webp" alt="Seven elements in a narrow row. With nowrap they run out past the end. With wrap they go onto three rows. With wrap-reverse the new rows go above" width="640">

**In a column**, new lines are new columns:

<img src="../../../../images/css/reference/layout/flexbox/wrap-column.webp" alt="Seven elements in a short column. With nowrap they run out past the bottom. With wrap they go into three columns, left to right. With wrap-reverse the columns go right to left" width="640">

**Values**

| Value | What it does | Try |
|---|---|---|
| `nowrap` | one line, however long it gets | `flex-wrap: nowrap` |
| `wrap` | new lines below a row, or to the right of a column | `flex-wrap: wrap` |
| `wrap-reverse` | new lines above, or to the left | `flex-wrap: wrap-reverse` |

**How it combines:** [align-content](#align-content) spreads the lines, and [gap](#gap) keeps them apart.

**Default:** `nowrap` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## flex-grow

Lets an element take a share of the room that's left over in the line.

```css
.search {
    flex-grow: 1;
}
```

**In a row**, growing makes elements wider:

<img src="../../../../images/css/reference/layout/flexbox/grow.webp" alt="Three elements in a row. With no flex-grow they sit at the start. When Quests grows, it fills the row. When all grow, they share it. When Quests has 2 and the others 1, it takes twice as much of the spare room" width="720">

**In a column**, it makes them taller:

<img src="../../../../images/css/reference/layout/flexbox/grow-column.webp" alt="Three elements in a tall column. With no flex-grow they sit at the top. When Quests grows, it fills the column. When all grow, they share it. When Quests has 2 and the others 1, it takes twice as much of the spare room" width="720">

**Values**

| Value | What it does | Try |
|---|---|---|
| `0` | the element keeps its own size | `flex-grow: 0` |
| A number | its share. An element with `2` takes twice as much of the left-over room as one with `1` | `flex-grow: 1` |

**How it combines:**

- It shares only the room that's **left over**, on top of each element's own size. For equal sizes, give them
  [flex-basis](#flex-basis): `0` too.
- [max-width](size.md#max-width) and [max-height](size.md#max-height) stop it.
- To fill a container's whole height in a column, use `height: 0` and `flex-grow: 1`. Without `height: 0`, an element
  with tall contents stays that tall.

**Default:** `0` · **Inherited:** no · **Animates:** yes

**Used in:** [Arrange elements in rows and columns](../../introduction/06-arrange-elements-in-rows-and-columns.md)

---

## flex-shrink

Lets an element get smaller when the line is too short for everything in it.

```css
.label {
    flex-shrink: 1;
}
```

**In a row** that's too narrow, elements get narrower:

<img src="../../../../images/css/reference/layout/flexbox/shrink.webp" alt="Three elements in a row too narrow for them. With flex-shrink: 0 the last one sticks out. With flex-shrink: 1 all three get narrower and their words wrap" width="640">

**In a column** that's too short, they get shorter:

<img src="../../../../images/css/reference/layout/flexbox/shrink-column.webp" alt="Three elements in a column too short for them. With flex-shrink: 0 the last one sticks out of the bottom. With flex-shrink: 1 all three get shorter and fit" width="640">

**Values**

| Value | What it does | Try |
|---|---|---|
| `0` | the element keeps its size, and the line overflows | `flex-shrink: 0` |
| A number | how much it gives up, compared with the others. `2` gives up twice as much as `1` | `flex-shrink: 1` |

**How it combines:** an element can shrink narrower than its words, because [min-width](size.md#min-width) starts at
`0`. Set a `min-width` to give it a floor.

**Default:** `0`. The web starts at `1` · **Inherited:** no · **Animates:** yes

**Used in:** no guides at the moment

---

## flex-basis

Sets the size an element starts from, before it grows or shrinks.

```css
.column {
    flex-grow: 1;
    flex-basis: 0;
}
```

Elements with these two lines are all the same size, whatever is in them. **In a row**, `flex-basis` is a starting
width:

<img src="../../../../images/css/reference/layout/flexbox/basis.webp" alt="Three growing elements. With flex-basis auto, Quest log is wider because it started wider. With 0 all three are equal. With 200px on Map, it ends up much wider" width="720">

**In a column**, it's a starting height. *Quest log* is on two lines here, so with `auto` it starts taller:

<img src="../../../../images/css/reference/layout/flexbox/basis-column.webp" alt="Three growing elements in a column. With flex-basis auto, Quest log is taller because it started taller. With 0 all three are equal. With 120px on Map, it ends up much taller" width="720">

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | the element's own [width](size.md#width) in a row, or [height](size.md#height) in a column, or its contents | `flex-basis: auto` |
| A length, percentage or `em` | starts at that size | `flex-basis: 200px` |
| `0` | starts at nothing, so growing shares the whole line | `flex-basis: 0` |

**How it combines:** along the line, it's used instead of `width` or `height`.

**Default:** `auto` · **Inherited:** no · **Animates:** yes

**Used in:** no guides at the moment

---

## flex

Sets [flex-grow](#flex-grow), [flex-shrink](#flex-shrink) and [flex-basis](#flex-basis) at once.

```css
.column {
    flex: 1;
}
```

Each column takes an equal share of the line. These pictures compare it with other values. With `flex: 1` all three
are equal. With `flex: auto`, *Quest log* stays bigger, because it started bigger. In the last one, *Bag* has
`flex: 2` and the other two have `flex: 1`.

**In a row:**

<img src="../../../../images/css/reference/layout/flexbox/flex.webp" alt="Three elements in a row, four ways: with no flex they stay at their own widths, with flex: 1 all are equal, with flex: auto Quest log is widest, and with flex: 2 on Bag it takes the biggest share" width="720">

**In a column:**

<img src="../../../../images/css/reference/layout/flexbox/flex-column.webp" alt="The same four ways in a column, where the shares are heights" width="720">

**Values**

| Value | `flex-grow`, `flex-shrink`, `flex-basis` | Try |
|---|---|---|
| one number | that, `1`, `0` | `flex: 1` |
| two numbers | those, then `0` | `flex: 2 0` |
| a number and a size | the number, `1`, that size | `flex: 1 200px` |
| two numbers and a size | all three | `flex: 1 0 200px` |
| `none` | `0`, `0`, `auto` | `flex: none` |
| `auto` | `1`, `1`, `auto` | `flex: auto` |
| `initial` | `0`, `1`, `auto` | `flex: initial` |

**The size goes last, and as the third part it needs a unit.** Write `flex: 1 1 0px`. With a bare `0` there, CrystalGUI
skips the whole line.

**How it combines:** it sets all three, so `flex: 1` also lets the element shrink.

**Default:** `0 0 auto`. This isn't the same as `flex: initial` · **Inherited:** no · **Animates:** yes, as its three
properties do

**Used in:** no guides at the moment

---

<a id="justify-items"></a><a id="justify-self"></a>

## justify-items and justify-self

These two line elements up **inside a [grid](grid.md)** cell. In a flex container they do nothing: use
[justify-content](#justify-content), or an [auto margin](spacing.md#centre-and-push-with-auto) for one element.
