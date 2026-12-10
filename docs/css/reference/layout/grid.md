---
title: Grid
description: Every value for laying elements out in columns and rows, naming areas of a grid and placing elements in them.
sidebar_position: 4
kind: reference
---

# Grid

<!-- remake: python tools/studio/studio.py take css/reference/layout/grid -->

Open your inventory in Minecraft. The slots are in **columns and rows at once**: nine across, and each one lines up with
the one above and below it. **A grid is how CSS lays elements out like that.** You say what the columns are, and the
elements fill them one after another, starting a new row when one is full.

[Flexbox](flexbox.md) can wrap elements onto new rows too, but each row is on its own, so nothing lines up from one row
to the next. A grid lines them up:

<p><img src="../../../../images/css/reference/layout/grid/grid-or-flex.webp" alt="Eight item names of different lengths. Wrapped by flexbox, each row is ragged and nothing lines up. In a grid with three columns, they line up in both directions" width="720"></p>

### The parts of a grid

<p><img src="../../../../images/css/reference/layout/grid/parts.webp" alt="A grid of three columns and two rows. The lines between and around the columns are numbered 1 to 4. One slot is marked as a cell, and two neighbouring slots as an area" width="620"></p>

- **Columns** go down, and **rows** go across.
- **A cell** is where one column crosses one row.
- **An area** is a rectangle of cells that one element covers.
- **Lines** are the edges of the columns and rows, numbered from `1`. Three columns have four lines. You use them to
  say [where an element goes](#grid-column).

### Make one

As with flexbox, you make a **container** and the **elements directly inside it** in Java:

```java
UIElement bag = new UIElement();            // the container
bag.addClass("bag");
for (String name : List.of("Rex", "Luna", "Fang", "Moss", "Ash", "Pip")) {
    bag.append(new UIText(name));           // the elements inside it
}
```

A container is a flexbox until you say otherwise. CSS turns it into a grid and gives it columns:

```css
.bag {
    display: grid;                          /* make it a grid */
    grid-template-columns: repeat(3, 1fr);  /* three columns, sharing the width equally */
    gap: 8px;                               /* room between the cells */
}

.bag text:first-child {
    grid-column: span 2;                    /* the first one covers two columns */
}
```

<p><img src="../../../../images/css/reference/layout/grid/intro.webp" alt="Six names. With no CSS they're in a column. As a grid with three columns they make two rows. With a gap the cells separate. When the first spans two columns, the others move along to make room" width="720"></p>

**You don't place every element.** The grid puts each one in the next free cell, and adds rows as it needs them.

### When to use it

Use a grid for anything that has to line up both ways: an inventory, a shop's shelves, a form with labels beside their
fields, or a screen with a header, a menu and a main part. For one line of elements, [flexbox](flexbox.md) is simpler.

You can also name the parts of a grid and put elements in them by name:

<p><img src="../../../../images/css/reference/layout/grid/areas.webp" alt="A grid with a header across the top, a menu at the left, a large main part beside it, and a footer under the main part" width="580"></p>

| Set it on | Property | What it does |
|---|---|---|
| the grid | [grid-template-columns](#grid-template-columns), [grid-template-rows](#grid-template-rows) | the columns and rows |
| the grid | [grid-template-areas](#grid-template-areas) | names for parts of the grid |
| the grid | [grid-auto-rows](#grid-auto-rows), [grid-auto-columns](#grid-auto-columns) | the size of rows and columns the grid adds by itself |
| the grid | [grid-auto-flow](#grid-auto-flow) | the order elements fill it in |
| the grid | [gap](flexbox.md#gap) | room between the cells |
| an element inside | [grid-column](#grid-column), [grid-row](#grid-row) | where it goes |

---

## grid-template-columns

Sets how many columns a grid has, and how wide each one is.

```css
.inventory {
    display: grid;
    grid-template-columns: repeat(5, 1fr);
}
```

<img src="../../../../images/css/reference/layout/grid/columns.webp" alt="Six grids: three columns of 120 pixels, columns in the shares 1, 2 and 1, two of 80 pixels with the rest for the third, five equal columns, a first column at least 260 pixels, and as many 90 pixel columns as fit" width="720">

**Values**

Write one size for each column, with spaces between them.

| Size | What it does | Try |
|---|---|---|
| A length or percentage | that wide | `grid-template-columns: 120px 120px` |
| `fr` | a share of the room that's left. `1fr 2fr` gives the second column twice as much. With `420px` left, they're `140px` and `280px` | `grid-template-columns: 1fr 2fr` |
| `auto` | the column's size comes from its contents | `grid-template-columns: auto auto` |
| `minmax(smallest, largest)` | never smaller than the first, or bigger than the second | `grid-template-columns: minmax(260px, 1fr) 1fr` |
| `fit-content(length)` | fits its contents, up to that length | `grid-template-columns: fit-content(200px) 1fr` |
| `repeat(count, sizes)` | the sizes, that many times | `grid-template-columns: repeat(5, 1fr)` |
| `repeat(auto-fill, size)` | as many columns of that size as fit | `grid-template-columns: repeat(auto-fill, 90px)` |
| `none` | no columns of your own | `grid-template-columns: none` |

- **At the moment, don't mix `auto` with `fr`:** the columns can come out the wrong size.
- `em` doesn't work here.

**How it combines:** [gap](flexbox.md#gap) comes out of the width before `fr` shares it.

**Default:** `none`, which makes one column · **Inherited:** no · **Animates:** yes

**Used in:** no guides at the moment

---

## grid-template-rows

Sets how many rows a grid has, and how tall each one is.

```css
.screen {
    display: grid;
    grid-template-columns: 1fr;
    grid-template-rows: 40px 1fr 30px;
}
```

<img src="../../../../images/css/reference/layout/grid/rows.webp" alt="Three grids 200 pixels tall: three 40 pixel rows with room left below, rows in the shares 1, 2 and 1, and a fixed top and bottom with the rest in the middle" width="720">

**Values**

The same sizes as [grid-template-columns](#grid-template-columns), one for each row.

| Value | What it does | Try |
|---|---|---|
| A list of sizes | one row for each | `grid-template-rows: 40px 1fr 30px` |
| `none` | no rows of your own | `grid-template-rows: none` |

**How it combines:** `fr` and percentages need the grid to have a height. Elements that don't fit in your rows go into
rows sized by [grid-auto-rows](#grid-auto-rows).

**Default:** `none` · **Inherited:** no · **Animates:** yes

**Used in:** no guides at the moment

---

## grid-template-areas

Gives names to parts of the grid, drawn as a little map: one quoted line for each row, one name for each column.

```css
.screen {
    grid-template-areas: "header header header"
                         "menu   main   main"
                         ".      footer footer";
}

.top  { grid-column: header / header; grid-row: header / header; }
.side { grid-column: menu / menu;     grid-row: menu / menu; }
```

The picture [above](#when-to-use-it) is this map. A name that appears in several cells makes one area that covers them.

**Values**

| Value | What it does | Try |
|---|---|---|
| Quoted lines | the map. A `.` is a cell with no name | `grid-template-areas: "map list" "map bag"` |
| `none` | no names | `grid-template-areas: none` |

**How it combines:**

- **Every line needs the same number of names,** or CrystalGUI skips the whole value.
- **To put an element in an area, write its name twice,** as in `grid-column: menu / menu`. At the moment, the name on
  its own only fills the area's first column or row.
- The web's `grid-area` property doesn't exist here.

**Default:** `none` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## grid-column

Chooses which columns an element sits in.

```css
.map {
    grid-column: 2 / 4;
}
```

Grid lines are numbered from `1`, at the left edge of the first column. A grid with three columns has lines `1` to `4`,
so `2 / 4` covers the second and third columns:

<img src="../../../../images/css/reference/layout/grid/placing.webp" alt="Six grids of three columns, with a gold element placed: over the last two columns, over two columns from the start, over two rows, in the third column, in the third column of the second row, and across all three" width="720">

**Values**

| Value | What it does | Try |
|---|---|---|
| `start / end` | from one line to another | `grid-column: 2 / 4` |
| one line number | the column after that line | `grid-column: 3` |
| `span count` | that many columns, from wherever the element lands | `grid-column: span 2` |
| `start / span count` | that many columns from a line | `grid-column: 1 / span 2` |
| `name / name` | the [area](#grid-template-areas) with that name | `grid-column: main / main` |
| `auto` | the next free cell | `grid-column: auto` |

**At the moment, negative line numbers don't work.** To span the whole grid, count the lines: `1 / 4` for three columns.

**How it combines:** elements you place go in first, and the others fill the cells around them.

**Default:** `auto` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## grid-row

Chooses which rows an element sits in. It takes the same values as [grid-column](#grid-column).

```css
.portrait {
    grid-row: 1 / span 2;
}
```

The portrait is two rows tall, as in the third grid above.

**Values**

| Value | What it does | Try |
|---|---|---|
| Any value of [grid-column](#grid-column) | the same, for rows | `grid-row: 2 / 3` |

**How it combines:** with `grid-column`, it picks the exact cells.

**Default:** `auto` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## grid-auto-rows

Sets how tall the rows are that the grid adds by itself, for elements that don't fit in your rows.

```css
.log {
    display: grid;
    grid-template-columns: 1fr 1fr;
    grid-auto-rows: 60px;
}
```

<img src="../../../../images/css/reference/layout/grid/auto-rows.webp" alt="Six elements in two columns, with added rows 30 pixels tall, 60 pixels tall, and taking turns at 40 and 20 pixels" width="720">

**Values**

| Value | What it does | Try |
|---|---|---|
| one size | every added row | `grid-auto-rows: 60px` |
| several sizes | the added rows take them in turn | `grid-auto-rows: 40px 20px` |
| `none` | each row is as tall as its contents | `grid-auto-rows: none` |

The sizes are the ones [grid-template-columns](#grid-template-columns) lists, without `repeat()`.

**How it combines:** rows you set with [grid-template-rows](#grid-template-rows) keep their own sizes.

**Default:** `none` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## grid-auto-columns

Sets how wide the columns are that the grid adds by itself, when [grid-auto-flow](#grid-auto-flow) is `column`, or an
element is placed past your last column.

```css
.hotbar {
    display: grid;
    grid-auto-flow: column;
    grid-auto-columns: 40px;
}
```

Each element gets a new `40px` column.

**Values**

| Value | What it does | Try |
|---|---|---|
| one size | every added column | `grid-auto-columns: 40px` |
| several sizes | taken in turn | `grid-auto-columns: 40px 80px` |
| `none` | each column fits its contents | `grid-auto-columns: none` |

**How it combines:** columns you set with [grid-template-columns](#grid-template-columns) keep their own sizes.

**Default:** `none` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## grid-auto-flow

Chooses the order in which elements you haven't placed fill the grid.

```css
.bag {
    grid-auto-flow: row dense;
}
```

Here, element 2 is as wide as the whole grid:

<img src="../../../../images/css/reference/layout/grid/flow.webp" alt="Three grids. row fills across then down, leaving a gap before the wide element. column fills down then across. row dense moves later elements back to fill the gap" width="720">

**Values**

| Value | What it does | Try |
|---|---|---|
| `row` | across each row, then down | `grid-auto-flow: row` |
| `column` | down each column, then across | `grid-auto-flow: column` |
| `row dense`, or `dense` | like `row`, but later elements fill earlier gaps | `grid-auto-flow: row dense` |
| `column dense` | the same for columns | `grid-auto-flow: column dense` |

**How it combines:** with `column`, set the rows with [grid-template-rows](#grid-template-rows).

**Default:** `row` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## Where elements sit in their cells

An element fills its cell unless you say otherwise:

<img src="../../../../images/css/reference/layout/grid/in-cells.webp" alt="Four grids of two cells. By default each element fills its cell. justify-items: center makes both narrow and centred. align-items: center makes both short and centred. justify-self: end moves one to the right of its cell" width="720">

| Property | Set it on | What it does |
|---|---|---|
| [justify-items](flexbox.md#justify-items) | the grid | where every element sits going across its cell: `start`, `center`, `end` or `stretch` |
| [justify-self](flexbox.md#justify-self) | one element | the same, for that element |
| [align-items](flexbox.md#align-items) | the grid | where every element sits going down |
| [align-self](flexbox.md#align-self) | one element | the same, for that element |
| [justify-content](flexbox.md#justify-content), [align-content](flexbox.md#align-content) | the grid | where the columns and rows sit when they don't fill it |
