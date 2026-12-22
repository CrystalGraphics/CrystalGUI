---
title: Grid
description: Every value for laying elements out in columns and rows, naming areas of a grid and placing elements in them.
sidebar_position: 5
kind: reference
---

# Grid

<!-- remake: python tools/studio/studio.py take css/reference/layout/basics/grid -->

Open your inventory in Minecraft. The slots are in **columns and rows at once**: every slot lines up with the one above
it and the one beside it. **That's a grid.** You say how many columns you want, throw your elements in, and they fill it
up cell by cell, starting a new row whenever one is full.

[Flexbox](flexbox.md) can wrap elements onto new rows too, but each row is on its own, so nothing lines up from one row
to the next. A grid lines them up:

<p><img src="../../../../../images/css/reference/layout/basics/grid/grid-or-flex.webp" alt="Eight item names of different lengths. Wrapped by flexbox, each row is ragged and nothing lines up. In a grid with three columns, they line up in both directions" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.hold { width: 330px; gap: 6px; }
.fx { flex-direction: row; flex-wrap: wrap; }
.gd { display: grid; grid-template-columns: repeat(3, 1fr); }
```

</details>

### Things you can make

Here's that inventory, and three more:

<p><img src="../../../../../images/css/reference/layout/basics/grid/make.webp" alt="Four UIs made with grid. An inventory of three rows of four item slots. A shop of four items with prices under them. A crafting table with a three by three grid and the sword it makes beside it. A dashboard with a header across the top, icons down the side and a map filling the rest" width="880"></p>

- **An inventory:** `repeat(4, 1fr)` is four equal columns. Twelve slots make three rows without being told.
- **A shop:** two columns, and each cell is a little flexbox of its own: the item on top, its price under it.
- **A crafting table:** three fixed columns for the recipe, then a fourth for the result. The sword is placed with `grid-column` and `grid-row`.
- **A whole screen:** `grid-template-areas` draws the layout as a little map, and each part says which name it goes in.

<details>
<summary>The CSS for these</summary>

**An inventory**

```css
.inv {
    width: 252px;
    display: grid; grid-template-columns: repeat(4, 1fr); grid-auto-rows: 57px; gap: 8px;
}
.s {
    align-items: center; justify-content: center;
    border-radius: 11px; background: #1d2431;
}
.s text { font-size: 31px; }
```

**A shop**

```css
.shop {
    width: 248px;
    display: grid; grid-template-columns: 1fr 1fr; grid-auto-rows: 96px; gap: 10px;
}
.c {
    align-items: center; justify-content: center; gap: 4px;
    border-radius: 16px; background: #1d2431;
}
.i { font-size: 42px; }
```

**A crafting table**

```css
.t {
    display: grid; grid-template-columns: 50px 50px 50px 80px; grid-template-rows: 50px 50px 50px;
    gap: 7px;
}
.s {
    align-items: center; justify-content: center;
    border-radius: 10px; background: #1d2431;
}
.s text { font-size: 28px; }
.out {
    grid-column: 4; grid-row: 1 / 4; align-items: center; justify-content: center;
    border: 3px solid #d9a93f; border-radius: 16px; background: #4a3f22;
}
.out text { font-size: 46px; }
```

**A whole screen**

```css
.app {
    width: 256px; height: 198px;
    display: grid; grid-template-columns: 62px 1fr; grid-template-rows: 42px 1fr;
    grid-template-areas: "head head" "side main"; gap: 8px;
}
.head {
    grid-column: head; grid-row: head; align-items: center; justify-content: center;
    border-radius: 12px; background: #3b475c;
}
.side {
    grid-column: side; grid-row: side; align-items: center;
    padding: 12px 0;
    border-radius: 12px; background: #1d2431;
}
.side text { font-size: 30px; }
.main {
    grid-column: main; grid-row: main; align-items: center; justify-content: center;
    border-radius: 12px; background: #2f5a41;
}
.main text { font-size: 84px; }
```

</details>

### The parts of a grid

<p><img src="../../../../../images/css/reference/layout/basics/grid/parts.webp" alt="A grid of three columns and two rows. The lines between and around the columns are numbered 1 to 4. One slot is marked as a cell, and two neighbouring slots as an area" width="826"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.board { width: 560px; height: 280px; }
.cellbox, .one, .two, .ln, .name { position: absolute; }
.cellbox {
    width: 140px; height: 90px;
    border: 2px dashed #7f8da5;
}
.c1, .c4 { left: 80px; }
.c2, .c5 { left: 220px; }
.c3, .c6 { left: 360px; }
.c1, .c2, .c3 { top: 70px; }
.c4, .c5, .c6 { top: 160px; }
.one {
    left: 86px; top: 76px;
    width: 128px; height: 78px;
    align-items: center; justify-content: center;
}
.two {
    left: 226px; top: 166px;
    width: 268px; height: 78px;
    align-items: center; justify-content: center;
}
.ln {
    top: 38px;
    width: 28px;
    align-items: center;
}
.l1 { left: 66px; }
.l2 { left: 206px; }
.l3 { left: 346px; }
.l4 { left: 486px; }
.name { width: 80px; align-items: center; }
.n1 { left: 110px; top: 14px; }
.n2 { left: 250px; top: 14px; }
.n3 { left: 390px; top: 14px; }
.side { left: 0; }
.r1 { top: 104px; }
.r2 { top: 194px; }
```

</details>

- **Columns** go down, and **rows** go across.
- **A cell** is where one column crosses one row.
- **An area** is a rectangle of cells that one element covers.
- **Lines** are the edges of the columns and rows, numbered from `1`. Three columns have four lines. You use them to
  say [where an element goes](#grid-column).

### Make one

Here's an inventory's worth of Java. Nothing in it knows it's going to be a grid:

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

<p><img src="../../../../../images/css/reference/layout/basics/grid/intro.webp" alt="Six names. With no CSS they're in a column. As a grid with three columns they make two rows. With a gap the cells separate. When the first spans two columns, the others move along to make room" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.bag { width: 320px; }
.s1, .s2, .s3 { display: grid; grid-template-columns: repeat(3, 1fr); }
.s2, .s3 { gap: 8px; }
.s3 .item:first-child { grid-column: span 2; }
```

</details>

**You don't place every element.** The grid puts each one in the next free cell, and adds rows as it needs them.

### When to use it

Use a grid for anything that has to line up both ways: an inventory, a shop's shelves, a form with labels beside their
fields, or a screen with a header, a menu and a main part. For one line of elements, [flexbox](flexbox.md) is simpler.

| Set it on | Property | What it does |
|---|---|---|
| the grid | [grid-template-columns](#grid-template-columns), [grid-template-rows](#grid-template-rows) | the columns and rows |
| the grid | [grid-template-areas](#grid-template-areas) | names for parts of the grid |
| the grid | [grid-template and grid](#grid-template-and-grid) | several of these at once |
| the grid | [grid-auto-rows](#grid-auto-rows), [grid-auto-columns](#grid-auto-columns) | the size of rows and columns the grid adds by itself |
| the grid | [grid-auto-flow](#grid-auto-flow) | the order elements fill it in |
| a grid inside a grid | [subgrid](#subgrid-share-the-outer-grids-rows-and-columns) | lines its contents up with the outer grid's rows or columns |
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

Each size you write makes one column, from left to right. With `none` there's a single column, as wide as the grid:

<img src="../../../../../images/css/reference/layout/basics/grid/columns.webp" alt="Seven grids: no columns, which makes one full-width column; three of 120 pixels; shares 1, 2 and 1; two of 80 pixels with the rest for the third; five equal columns; a first column at least 260 pixels; and as many 90 pixel columns as fit" width="880">

<details>
<summary>The CSS in these pictures</summary>

Leaving out the background and the captions:

```css
/* columns */
.g { display: grid; gap: 6px; }
.bar { width: 420px; }
.c0 { grid-template-columns: none; }
.c1 { grid-template-columns: 120px 120px 120px; }
.c2 { grid-template-columns: 1fr 2fr 1fr; }
.c3 { grid-template-columns: repeat(2, 80px) 1fr; }
.c4 { grid-template-columns: repeat(5, 1fr); }
.c5 { grid-template-columns: minmax(260px, 1fr) 1fr; }
.c6 { grid-template-columns: repeat(auto-fill, 90px); }

/* fr sizes */
.bar { width: 612px; display: grid; }
.f0 { grid-template-columns: 1fr 1fr 1fr; }
.f1 { grid-template-columns: 1fr 2fr 1fr; }
.f2 { grid-template-columns: 200px 1fr 3fr; }

/* auto widths */
.w0 { grid-template-columns: auto auto; }
.w1 { grid-template-columns: auto 1fr; }
.w2 { justify-content: start; grid-template-columns: auto auto; }
.w3 { grid-template-columns: min-content min-content; }
.w4 { grid-template-columns: max-content max-content; }
```

</details>

**`fr` is one part of the room that's left over.** Fixed sizes and gaps are taken out first, then the rest is cut into as
many parts as the `fr` numbers add up to. In a `600px` grid, `1fr 2fr 1fr` is `4` parts of `150px`. With
`200px 1fr 3fr`, the `200px` is taken first, and the `400px` left makes `4` parts of `100px`:

<img src="../../../../../images/css/reference/layout/basics/grid/fr-sizes.webp" alt="A 600 pixel grid. With 1fr 1fr 1fr each column is 200. With 1fr 2fr 1fr they're 150, 300 and 150. With 200px 1fr 3fr they're 200, 100 and 300" width="880">

**`repeat(auto-fill, 90px)` counts how many fit.** The last grid in the first picture is `420px` wide, which has room
for four `90px` columns and their gaps, so the fifth element starts a new row.

**`auto` columns start as wide as their words, then share any room left over.** With `auto auto`, both grow, and
*Golden apple* stays the wider one. Beside an `fr` column there's nothing left to share, so *Map*'s column is only as
wide as its word. [justify-content](flexbox.md#justify-content): `start` on the grid stops the sharing.

**`min-content` and `max-content` columns never share the room.** `min-content` is as narrow as the longest word, so
*Golden apple* wraps, and `max-content` keeps all the words on one line:

<img src="../../../../../images/css/reference/layout/basics/grid/auto-widths.webp" alt="Map and Golden apple in a grid 420 pixels wide. With auto auto both columns grow to fill it. With auto 1fr, Map's column fits its word and the other takes the rest. With justify-content: start, both fit their words and room is left at the right. With min-content, Golden apple wraps onto two lines in a narrow column. With max-content, both columns fit their words on one line" width="880">

**Values**

Write one size for each column, with spaces between them.

| Size | What it does | Try |
|---|---|---|
| A length or percentage | that wide | `grid-template-columns: 120px 120px` |
| `fr` | that many parts of the room that's left. With `420px` left, `1fr 2fr` makes `140px` and `280px` | `grid-template-columns: 1fr 2fr` |
| `auto` | as wide as its contents, then a share of any room left over | `grid-template-columns: auto auto` |
| `min-content` | as narrow as its longest word | `grid-template-columns: min-content 1fr` |
| `max-content` | as wide as its contents on one line | `grid-template-columns: max-content 1fr` |
| `minmax(smallest, largest)` | never smaller than the first, or bigger than the second | `grid-template-columns: minmax(260px, 1fr) 1fr` |
| `fit-content(length)` | fits its contents, up to that length | `grid-template-columns: fit-content(200px) 1fr` |
| `repeat(count, sizes)` | the sizes, that many times | `grid-template-columns: repeat(5, 1fr)` |
| `repeat(auto-fill, size)` | as many columns of that size as fit | `grid-template-columns: repeat(auto-fill, 90px)` |
| `[name]` between sizes | names the line there, for [grid-column](#grid-column). `[menu] 80px [main] 1fr` puts `grid-column: main` in the second column | `grid-template-columns: [menu] 80px [main] 1fr` |
| `subgrid` | the columns of the grid it's in. See [Subgrid](#subgrid-share-the-outer-grids-rows-and-columns) | `grid-template-columns: subgrid` |
| `none` | no columns of your own | `grid-template-columns: none` |

- `em` doesn't work here.

**How it combines:** [gap](flexbox.md#gap) comes out of the width before `fr` shares it.

**Default:** `none`, which makes one column as wide as the grid · **Inherited:** no · **Animates:** yes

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

Each size makes one row, from top to bottom. With `none`, the rows share the height:

<img src="../../../../../images/css/reference/layout/basics/grid/rows.webp" alt="Four grids 200 pixels tall: no rows, so the three share the height; three 40 pixel rows with room left below; rows in the shares 1, 2 and 1; and a fixed top and bottom with the rest in the middle" width="880">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.g { display: grid; gap: 6px; }
.hold {
    width: 140px; height: 200px;
    grid-template-columns: 1fr;
}
.r1 { grid-template-rows: 40px 40px 40px; }
.r2 { grid-template-rows: 1fr 2fr 1fr; }
.r3 { grid-template-rows: 40px 1fr 30px; }
```

</details>

**Values**

The same sizes as [grid-template-columns](#grid-template-columns), one for each row.

| Value | What it does | Try |
|---|---|---|
| A list of sizes | one row for each | `grid-template-rows: 40px 1fr 30px` |
| `subgrid` | the rows of the grid it's in. See [Subgrid](#subgrid-share-the-outer-grids-rows-and-columns) | `grid-template-rows: subgrid` |
| `none` | no rows of your own | `grid-template-rows: none` |

**How it combines:** `fr` and percentages need the grid to have a height. Elements that don't fit in your rows go into
rows sized by [grid-auto-rows](#grid-auto-rows).

**Default:** `none` · **Inherited:** no · **Animates:** yes

---

## grid-template-areas

Gives names to parts of the grid, drawn as a little map: one quoted line for each row, one name for each column.

```css
.screen {
    grid-template-areas: "header header header"
                         "menu   main   main"
                         ".      footer footer";
}

.top  { grid-column: header; grid-row: header; }
.side { grid-column: menu;   grid-row: menu; }
```

A name that appears in several cells makes one area that covers them. This is that map, with an element put in each
area:

<img src="../../../../../images/css/reference/layout/basics/grid/areas.webp" alt="A grid with a header across the top, a menu at the left, a large main part beside it, and a footer under the main part" width="580">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.g { display: grid; gap: 6px; }
.hold {
    width: 520px; height: 260px;
    grid-template-columns: 130px 1fr 1fr; grid-template-rows: 50px 1fr 40px;
    grid-template-areas: "header header header" "menu main main" ". footer footer";
}
.hd { grid-column: header; grid-row: header; }
.sb { grid-column: menu; grid-row: menu; }
.mn { grid-column: main; grid-row: main; }
.ft { grid-column: footer; grid-row: footer; }
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| Quoted lines | the map. A `.` is a cell with no name | `grid-template-areas: "map list" "map bag"` |
| `none` | no names | `grid-template-areas: none` |

**How it combines:**

- **Every line needs the same number of names,** or CrystalGUI skips the whole value.
- **To put an element in an area, write its name** in [grid-column](#grid-column) and [grid-row](#grid-row), as above.
- **[grid-area](../../shorthands.md) puts it in both at once,** such as `grid-area: header`.

**Default:** `none` · **Inherited:** no · **Animates:** no

---

<a id="grid-template"></a>
<a id="grid-template"></a><a id="grid"></a>
## grid-template and grid

Set a grid's rows, columns and areas in one line, with a `/` between rows and columns.

```css
.screen {
    grid-template: 40px 1fr / 120px 1fr;    /* two rows, then two columns */
}
```

**To draw areas too,** write each row's names in quotes, with that row's height after them. This makes the same map as the one in [grid-template-areas](#grid-template-areas):

```css
.screen {
    grid-template: "header header header" 40px
                   "menu   main   main"   1fr
                   ".      footer footer" 30px
                 / 90px 1fr 1fr;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `rows / columns` | the sizes of both | `grid-template: 40px 1fr / 1fr 1fr` |
| Quoted rows with heights, then `/ columns` | areas, rows and columns. A row with no height is as tall as its contents | `grid-template: "map list" 1fr / 2fr 1fr` |
| `none` | no rows, columns or areas of your own | `grid-template: none` |

**`grid` does all of that too, and can make rows or columns as they're needed** with `auto-flow`:

| Value | What it does | Try |
|---|---|---|
| `auto-flow size / columns` | your columns, and a new row of that size each time one is needed | `grid: auto-flow 32px / 1fr 1fr` |
| `rows / auto-flow size` | your rows, and a new column each time one is needed | `grid: 1fr 1fr / auto-flow 80px` |

- **`dense` after `auto-flow`** lets a later element fill a gap, as in [grid-auto-flow](#grid-auto-flow).
- **What you leave out goes back to its default,** such as areas when you write only rows and columns.
- **If CrystalGUI can't read one part,** it skips the whole line.

**Lines can have names beside the rows of areas,** in square brackets before or after a row. The columns after the `/`
are then written out, without `repeat()`:

```css
.page {
    grid-template: [top] "head head" 40px [middle] "side main" 1fr [bottom] / 120px 1fr;
}
```

---

<a id="grid-column-start"></a><a id="grid-column-end"></a>
## grid-column

Chooses which columns an element sits in.

```css
.map {
    grid-column: 2 / 4;
}
```

**The numbers are lines, not columns:** `2 / 4` means *start at line 2 and stop at line 4*. Lines are the edges of the
columns and rows, numbered from `1` at the left and at the top, so four columns have five lines.
[grid-column](#grid-column) counts the pink ones, left to right, and [grid-row](#grid-row) the gold ones, top to bottom:

<img src="../../../../../images/css/reference/layout/basics/grid/lines.webp" alt="A grid of four columns and three rows with its lines numbered, 1 to 5 across the top and -5 to -1 across the bottom, and 1 to 4 down the left side and -4 to -1 down the right. An element at grid-column 2 / 4 covers from line 2 to line 4 across. One at grid-row 2 / 4 covers from line 2 to line 4 down" width="826">

<details>
<summary>The CSS in these pictures</summary>

Leaving out the background and the captions:

```css
/* lines */
.board { width: 570px; height: 208px; }
.under, .over, .ln { position: absolute; }
.under {
    width: 120px; height: 50px;
    border: 1px dashed #7f8da5;
}
.u0 { left: 48px; top: 28px; }
.u1 { left: 168px; top: 28px; }
.u2 { left: 288px; top: 28px; }
.u3 { left: 408px; top: 28px; }
.u4 { left: 48px; top: 78px; }
.u5 { left: 168px; top: 78px; }
.u6 { left: 288px; top: 78px; }
.u7 { left: 408px; top: 78px; }
.u8 { left: 48px; top: 128px; }
.u9 { left: 168px; top: 128px; }
.u10 { left: 288px; top: 128px; }
.u11 { left: 408px; top: 128px; }
.over {
    left: 48px; top: 28px;
    width: 480px; height: 150px;
    display: grid; grid-template-columns: repeat(4, 120px); grid-template-rows: repeat(3, 50px);
}
.a { grid-column: 2 / 4; grid-row: 1 / 2; }
.b { grid-column: 4 / 5; grid-row: 2 / 4; }
.col0 { left: 44px; top: 0; }
.col1 { left: 164px; top: 0; }
.col2 { left: 284px; top: 0; }
.col3 { left: 404px; top: 0; }
.col4 { left: 524px; top: 0; }
.row0 { left: 18px; top: 19px; }
.row1 { left: 18px; top: 69px; }
.row2 { left: 18px; top: 119px; }
.row3 { left: 18px; top: 169px; }
.low { top: 184px; left: auto; }
.col0.low { left: 40px; }
.col1.low { left: 160px; }
.col2.low { left: 280px; }
.col3.low { left: 400px; }
.col4.low { left: 520px; }
.far { left: 542px; }

/* placing */
.g { display: grid; gap: 6px; }
.hold {
    width: 190px;
    grid-template-columns: repeat(3, 1fr); grid-auto-rows: 40px; gap: 4px;
}
.p0 .a { grid-column: 2 / 4; }
.p1 .a { grid-column: span 2; }
.p2 .a { grid-row: 1 / span 2; }
.p3 .a { grid-column: 3 / 4; }
.p4 .a { grid-column: 3; grid-row: 2; }
.p5 .a { grid-column: 1 / -1; }

/* one end */
.g { display: grid; }
.hold {
    width: 200px;
    grid-template-columns: repeat(4, 1fr); grid-template-rows: repeat(2, 40px); gap: 4px;
}
.a { grid-column: 2 / 4; }
.q1 .a { grid-column-end: 5; }
.q2 .a { grid-column-end: 5; grid-column-start: 1; }
```

</details>

**A negative number counts the lines from the other end,** so `-1` is the last line, shown under and to the right of
the grid above. `1 / -1` goes from the first line to the last, however many columns there are.

Here are the ways to write it, on a grid of three columns:

<img src="../../../../../images/css/reference/layout/basics/grid/placing.webp" alt="Six grids of three columns, with a gold element placed: over the last two columns, over two columns from the start, over two rows, in the third column, in the third column of the second row, and across all three with 1 / -1" width="880">

**Values**

| Value | What it does | Try |
|---|---|---|
| `start / end` | from one line to another | `grid-column: 2 / 4` |
| one line number | the column after that line | `grid-column: 3` |
| `span count` | that many columns, from wherever the element lands | `grid-column: span 2` |
| `start / span count` | that many columns from a line | `grid-column: 1 / span 2` |
| a negative number | a line counted from the end. `-1` is the last one | `grid-column: 1 / -1` |
| a name | the [area](#grid-template-areas) with that name, or the column after the [line](#grid-template-columns) with that name | `grid-column: main` |
| `auto` | the next free cell | `grid-column: auto` |

**To change only one end,** write `grid-column-start` or `grid-column-end`. Each takes one line: a number, `span` and a
count, a name or `auto`. The other end stays where it was:

```css
.map {
    grid-column: 2 / 4;
}

.map.wide {
    grid-column-end: 5;
}
```

<img src="../../../../../images/css/reference/layout/basics/grid/one-end.webp" alt="Three grids of four columns. At grid-column 2 / 4 the gold element covers the second and third columns. With grid-column-end 5 it also covers the fourth. With grid-column-start 1 as well, it covers all four" width="880">

`grid-row-start` and `grid-row-end` do the same for rows. A `grid-column`, `grid-row` or `grid-area` written later sets
both ends again.

**How it combines:** negative numbers count only the columns and rows you set with the grid's template properties, not
ones the grid adds by itself. An element with a `grid-row` goes in before the others, and they fill the cells around it.
With only a `grid-column`, elements still go in one after another, so the cells before it stay empty, as in the first
grid above. `grid-row: 1` as well, or [grid-auto-flow](#grid-auto-flow): `dense`, lets a later element fill them.

**Default:** `auto` · **Inherited:** no · **Animates:** no

---

<a id="grid-row-start"></a><a id="grid-row-end"></a>
## grid-row

Chooses which rows an element sits in. It takes the same values as [grid-column](#grid-column).

```css
.portrait {
    grid-row: 1 / span 2;
}
```

The portrait starts at the top line and is two rows tall. Here the gold element, `A`, is moved down a grid of three
rows, and the others fill the cells around it:

<img src="../../../../../images/css/reference/layout/basics/grid/row-placing.webp" alt="Four grids of two columns and three rows. Not placed, A is in the first cell. At grid-row 2 it's in the second row. At 2 / 4 it covers the second and third rows. At 1 / span 2 it covers the first two" width="880">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.g { display: grid; gap: 6px; }
.hold {
    width: 140px;
    grid-template-columns: repeat(2, 1fr); grid-template-rows: repeat(3, 36px); gap: 4px;
}
.q1 .a { grid-row: 2; }
.q2 .a { grid-row: 2 / 4; }
.q3 .a { grid-row: 1 / span 2; }
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| Any value of [grid-column](#grid-column) | the same, for rows | `grid-row: 2 / 3` |

**How it combines:** with `grid-column`, it picks the exact cells.

**Default:** `auto` · **Inherited:** no · **Animates:** no

---

## Subgrid: share the outer grid's rows and columns

A shop shows three offers side by side. Each one is an element with a name, a price and a **Buy** button inside it.
One name is long enough to wrap, so its price and button move down, and the three offers don't match any more:

<p><img src="../../../../../images/css/reference/layout/basics/grid/subgrid.webp" alt="Two shops with the same three offers: a Bow, an Enchanted golden apple and a Shield. In the first, the long name wraps onto three lines, so its price and Buy button are lower than the other two. In the second, all three prices are level, and so are all three buttons" width="868"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the text's size:

```css
.shop {
    width: 390px;
    display: grid; grid-template-columns: repeat(3, 1fr); gap: 8px 10px;
}
.offer {
    padding: 12px;
    border-radius: 14px; background: #1d2431;
}
.price { color: #7fe3ea; }
.buy {
    align-items: center; justify-content: center;
    padding: 7px 0;
    border-radius: 8px; background: #d9a93f;
}

/* each offer lays itself out */
.offer { gap: 8px; }

/* each offer uses the shop's rows */
.offer { display: grid; grid-row: span 3; grid-template-rows: subgrid; }
```

</details>

The shop's grid only lines up the offers. It can't line up what's inside them, because each offer arranges its own
contents and knows nothing about the others. **A subgrid is a grid that uses the rows or columns of the grid it's in,
and makes none of its own.** Then everything inside every offer sits in the same rows.

Here's the Java. Nothing in it says how the offers line up:

```java
UIElement shop = new UIElement();
shop.addClass("shop");
for (String name : List.of("Bow", "Enchanted golden apple", "Shield")) {
    UIElement offer = new UIElement();              // directly inside the shop
    offer.addClass("offer");
    offer.append(new UIText(name), new UIText("8 diamonds"), new Button("Buy"));
    shop.append(offer);
}
```

The CSS needs three lines on the offer:

```css
.shop {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    gap: 8px 10px;
}

.offer {
    display: grid;
    grid-row: span 3;                /* cover three of the shop's rows... */
    grid-template-rows: subgrid;     /* ...and put my own contents in them */
}
```

**`grid-row: span 3` is how many rows it shares:** one for the name, one for the price and one for the button. These are
the shop's three rows. The first is as tall as the tallest name, so every price starts below it:

<p><img src="../../../../../images/css/reference/layout/basics/grid/subgrid-rows.webp" alt="The shop with its three rows outlined in pink across all the offers. Row 1 holds the names and is as tall as the one that wraps. Row 2 holds the prices, and row 3 the Buy buttons" width="520"></p>

<details>
<summary>The CSS in this picture</summary>

Each pink outline is one element that covers a whole row, in a shop with an extra column for the words *row 1*, *row 2*
and *row 3*. The offers are the last three elements in it:

```css
.shop {
    width: 460px;
    display: grid; grid-template-columns: 50px repeat(3, 1fr); gap: 8px 10px;
}
.offer {
    display: grid; grid-row: 1 / span 3; grid-template-rows: subgrid;
    padding: 12px;
    border-radius: 14px; background: #1d2431aa;
}
.band {
    grid-column: 1 / -1;
    margin: 0 -8px;
    border: 2px dashed #ef93ac; border-radius: 6px;
}
.tag { grid-column: 1; align-self: center; color: #ef93ac; }
.b1, .t1 { grid-row: 1; }
.b2, .t2 { grid-row: 2; }
.b3, .t3 { grid-row: 3; }
.offer:nth-child(7) { grid-column: 2; }
.offer:nth-child(8) { grid-column: 3; }
.offer:nth-child(9) { grid-column: 4; }
```

</details>

The offers' `padding` is counted too: the shop makes its first and last rows taller to fit it.

### Share columns, or both

`grid-template-columns: subgrid` does the same for columns. On the left, each setting is an element with its own
background, and its icon, name, bar and number still line up with the settings above and below. On the right, a pouch
shares both, so the four slots inside it line up with the rest of the bag:

<p><img src="../../../../../images/css/reference/layout/basics/grid/subgrid-uses.webp" alt="Left, three settings on their own dark bars: Master volume, Music and Friendly creatures. The volume bars all start at the same place although the names have different lengths. Right, a bag of item slots with a gold outlined pouch of four slots, exactly in line with the slots around it" width="868"></p>

<details>
<summary>The CSS for these</summary>

**The settings**

```css
.form {
    width: 390px;
    display: grid; grid-template-columns: auto auto 1fr auto; gap: 8px 14px;
}
.line {
    display: grid; grid-column: 1 / -1; grid-template-columns: subgrid;
    align-items: center;
    padding: 14px;
    border-radius: 12px; background: #1d2431;
}
.bar { height: 8px; border-radius: 4px; background: #3b475c; }
.fill { height: 100%; border-radius: 4px; background: #d9a93f; }
.f0 { width: 80%; }
.f1 { width: 45%; }
.f2 { width: 60%; }
.v { justify-self: end; }
```

**The pouch**

```css
.bag {
    width: 340px;
    display: grid; grid-template-columns: repeat(5, 1fr); grid-auto-rows: 62px; gap: 7px;
}
.pouch {
    display: grid; grid-column: 2 / span 2; grid-row: 1 / span 2;
    grid-template-columns: subgrid; grid-template-rows: subgrid;
    border: 3px solid #d9a93f; border-radius: 14px;
}
.s {
    align-items: center; justify-content: center;
    border-radius: 11px; background: #1d2431;
}
.s text { font-size: 30px; }
```

</details>

### Ways to write it

These go in [grid-template-rows](#grid-template-rows), [grid-template-columns](#grid-template-columns) or both. Names in
square brackets are for the lines between the rows or columns, starting with the first. An element inside can then use
a name instead of a number, such as `grid-row: price`.

| Value | What it does | Try |
|---|---|---|
| `subgrid` | uses the rows or columns it covers | `grid-template-rows: subgrid` |
| `subgrid [name] [name]` | the same, and names its lines. Here line 1 is `title` and line 2 is `price`, so `grid-row: price` is the second row | `grid-template-rows: subgrid [title] [price]` |
| `subgrid repeat(count, [name])` | gives that many lines the same name | `grid-template-columns: subgrid repeat(3, [slot])` |
| `subgrid repeat(auto-fill, [name])` | gives it to every line there is | `grid-template-columns: subgrid repeat(auto-fill, [slot])` |

**Names from the outer grid work inside it too,** both its lines and its [areas](#grid-template-areas).

### When it doesn't do what you expect

<p><img src="../../../../../images/css/reference/layout/basics/grid/subgrid-limits.webp" alt="Two shops. In the first, the offers have a row gap of 24 pixels, so there's more room between each name, price and button. In the second, the middle offer has a fourth element, a Last one! label, which lands on top of its Buy button" width="868"></p>

<details>
<summary>The CSS in this picture</summary>

These go on top of the shop's CSS at the start of this section:

```css
/* row-gap: 24px on the offers */
.offer { row-gap: 24px; }

/* a fourth element, and only three rows */
.more {
    align-self: center; text-align: center;
    border-radius: 6px; background: #a13d5c;
}
```

</details>

- **The gap is the outer grid's,** unless the subgrid has a [gap](flexbox.md#gap) of its own. On the left above, the shop
  still has `8px` between its rows, and the offers have `24px`.
- **A subgrid never makes more rows or columns.** On the right above, the offer covers three rows and has four elements,
  so the last one lands on the third. Make `span` as big as the number of elements that go down.
- **It has to be directly inside a grid.** With another element in between, or with
  [position](../positioning/position.md#position): `absolute`, `subgrid` means the same as `none`.
- **[container-type](../../at-rules/media-and-container-queries.md#container): `size` or `inline-size` turns it off too,** because
  that element's contents are laid out on their own.
- **It always fills the cells it covers.** Its own `width` or `height` and its `justify-self` or `align-self` do nothing
  in a direction it shares.
- **A subgrid can hold another subgrid,** and they all share the outermost grid's rows or columns.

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

With `none` each added row is as tall as its contents:

<img src="../../../../../images/css/reference/layout/basics/grid/auto-rows.webp" alt="Six elements in two columns: with no size the rows fit their words, then they're 30 pixels tall, 60 pixels tall, and taking turns at 40 and 20" width="880">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.g { display: grid; gap: 6px; }
.hold {
    width: 146px;
    grid-template-columns: 1fr 1fr; gap: 4px;
}
.r1 { grid-auto-rows: 30px; }
.r2 { grid-auto-rows: 60px; }
.r3 { grid-auto-rows: 40px 20px; }
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| one size | every added row | `grid-auto-rows: 60px` |
| several sizes | the added rows take them in turn | `grid-auto-rows: 40px 20px` |
| `none` | each row is as tall as its contents | `grid-auto-rows: none` |

The sizes are the ones [grid-template-columns](#grid-template-columns) lists, without `repeat()`.

**How it combines:** rows you set with [grid-template-rows](#grid-template-rows) keep their own sizes.

**Default:** `none` · **Inherited:** no · **Animates:** no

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

Each element gets a new `40px` column. Here that's the middle grid. Above it, with no size, the columns share the grid's
width, and below it, they take two sizes in turn:

<img src="../../../../../images/css/reference/layout/basics/grid/auto-columns.webp" alt="Four elements in columns the grid makes. With no size each column fits its word and shares the room left over. At 40px all are 40 wide. At 40px 90px they take turns" width="880">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.g { display: grid; gap: 6px; }
.hold {
    width: 292px;
    grid-auto-flow: column; gap: 4px;
}
.c1 { grid-auto-columns: 40px; }
.c2 { grid-auto-columns: 40px 90px; }
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| one size | every added column | `grid-auto-columns: 40px` |
| several sizes | taken in turn | `grid-auto-columns: 40px 80px` |
| `none` | each column fits its contents, then takes a share of any room left over | `grid-auto-columns: none` |

**How it combines:** columns you set with [grid-template-columns](#grid-template-columns) keep their own sizes.

**Default:** `none` · **Inherited:** no · **Animates:** no

---

## grid-auto-flow

Chooses the order in which elements you haven't placed fill the grid.

```css
.bag {
    grid-auto-flow: row dense;
}
```

Here, element 2 is as wide as the whole grid:

<img src="../../../../../images/css/reference/layout/basics/grid/flow.webp" alt="Three grids. row fills across then down, leaving a gap before the wide element. column fills down then across. row dense moves later elements back to fill the gap" width="880">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.g { display: grid; gap: 6px; }
.hold {
    width: 180px;
    grid-template-columns: repeat(3, 1fr); grid-auto-rows: 36px; gap: 4px;
}
.w { grid-column: span 3; }
.f1 {
    grid-auto-flow: column; grid-template-rows: 36px 36px; grid-auto-columns: 40px;
}
.f1 .w { grid-column: auto; grid-row: span 2; }
.f2 { grid-auto-flow: row dense; }
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `row` | across each row, then down | `grid-auto-flow: row` |
| `column` | down each column, then across | `grid-auto-flow: column` |
| `row dense`, or `dense` | like `row`, but later elements fill earlier gaps | `grid-auto-flow: row dense` |
| `column dense` | the same for columns | `grid-auto-flow: column dense` |

**How it combines:** with `column`, set the rows with [grid-template-rows](#grid-template-rows).

**Default:** `row` · **Inherited:** no · **Animates:** no

---

<a id="justify-items"></a>
## justify-items

An element normally fills its cell. `justify-items` says where every element in the grid sits **across** its cell
instead, so they can be their own width:

```css
.shop {
    display: grid;
    grid-template-columns: 1fr 1fr;
    justify-items: center;
}
```

Here are four ways a grid's elements can sit in their cells. The first is what you get with nothing set:

<img src="../../../../../images/css/reference/layout/basics/grid/in-cells.webp" alt="Four grids of two cells. By default each element fills its cell. justify-items: center makes both narrow and centred. align-items: center makes both short and centred. justify-self: end moves one to the right of its cell" width="880">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.g { display: grid; gap: 6px; }
.hold {
    width: 150px; height: 110px;
    grid-template-columns: 1fr 1fr; gap: 4px;
}
.k1 { justify-items: center; }
.k2 { align-items: center; }
.k3 .a { justify-self: end; }
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `stretch`, or `normal` | each element is as wide as its cell | `justify-items: stretch` |
| `start` | each is as wide as its contents, at the left of its cell | `justify-items: start` |
| `center` | each is as wide as its contents, in the middle | `justify-items: center` |
| `end` | each is as wide as its contents, at the right | `justify-items: end` |
| `flex-start`, `self-start` | the same as `start` | `justify-items: self-start` |
| `flex-end`, `self-end` | the same as `end` | `justify-items: flex-end` |
| `baseline` | the same as `start`. Across a cell there's no line of letters to share: `baseline` lines letters up going **down** a cell, in [align-items](flexbox.md#align-items) | `justify-items: baseline` |

**How it combines:**

- [justify-self](#justify-self) on one element wins over it.
- [align-items](flexbox.md#align-items) does the same job going **down** the cell, and `place-items` sets both in one line.
- CSS also has `legacy`, left over from old web pages. It does nothing here.
- It's for grids. In a flexbox it does nothing: use [justify-content](flexbox.md#justify-content) there.

**Default:** `normal` · **Inherited:** no · **Animates:** no

---

<a id="justify-self"></a>
## justify-self

Where **one** element sits across its cell, whatever the grid's [justify-items](#justify-items) says. A price tag in the
corner of an otherwise centred shop, for example:

```css
.shop .sale {
    justify-self: end;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | what the grid's `justify-items` says | `justify-self: auto` |
| any value of `justify-items`, such as `stretch`, `start`, `center` or `end` | that, for this element alone, as described under [justify-items](#justify-items) | `justify-self: end` |

**How it combines:** [align-self](flexbox.md#align-self) does the same going down the cell, and `place-self` sets both.

**Default:** `auto` · **Inherited:** no · **Animates:** no

---

## When the cells don't fill the grid

`justify-content` moves the columns across, and `align-content` moves the rows down. Here two `40px` columns and rows
sit in a bigger grid:

<img src="../../../../../images/css/reference/layout/basics/grid/content.webp" alt="Eight grids holding two small columns and rows. justify-content puts them at the left, middle, right, or at both sides. align-content puts them at the top, middle, bottom, or at top and bottom" width="880">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.g { display: grid; gap: 6px; }
.hold {
    width: 152px; height: 130px;
    grid-template-columns: 40px 40px; grid-template-rows: 36px 36px; gap: 4px;
}
.k0 { justify-content: start; }
.k1 { justify-content: center; }
.k2 { justify-content: end; }
.k3 { justify-content: space-between; }
.k4 { align-content: start; }
.k5 { align-content: center; }
.k6 { align-content: end; }
.k7 { align-content: space-between; }
```

</details>
