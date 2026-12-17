---
title: Tables
description: Every value and property for lining elements up in rows and columns.
sidebar_position: 4
kind: reference
---

# Tables

<!-- remake: python tools/studio/studio.py take css/reference/layout/flow/tables -->

Press Tab on a server and you get a scoreboard: names down the left, kills in the middle, ping on the right. The names
are all different lengths, and the columns still line up perfectly.

**That's a table.** Every cell in a column is as wide as the widest one in it, and you never measure anything. If you're
showing rows of records, such as players, trades or servers, this is the layout.

### How it works

HTML has `<table>` and `<td>` for this. CrystalGUI's elements have no tags, so you make ordinary elements, one per row
with one per cell inside it, and CSS says which is which:

```java
UIElement scores = new UIElement().addClass("scores");
for (Wolf wolf : wolves) {
    UIElement row = new UIElement().addClass("score-row");
    row.append(new UIText(wolf.name()));
    row.append(new UIText(wolf.home()));
    scores.append(row);
}
```

```css
.scores { display: table; }
.scores .score-row { display: table-row; }
.scores .score-row > text { display: table-cell; padding: 3px 6px; }
```

Use a table when each row is one record and the columns have to line up. To arrange panels in a layout, use a
[grid](../basics/grid.md).

---

### Things you can make

Three lines of CSS give you the columns. The rest of each of these is colours:

<p><img src="../../../../../images/css/reference/layout/flow/tables/make.webp" alt="Four tables. A scoreboard of three players with their kills and ping. Item stats comparing an iron and a diamond sword. A villager's trades showing what you give and what you get. A server list with names, player counts and coloured status dots" width="880"></p>

- **A scoreboard:** the classic. The name column is as wide as the longest name.
- **Comparing items:** `border-collapse: collapse` and a border on the cells gives you ruled lines.
- **Villager trades:** `border-spacing` pulls the cells apart, so each one is a tile.
- **A server list:** a status light is just a column with an emoji in it.

<details>
<summary>The CSS for these</summary>

**A scoreboard**

```css
.t {
    display: table;
    border-radius: 14px; background: #1d2431;
}
.r { display: table-row; }
.c { display: table-cell; padding: 13px 12px; }
.c text { font-size: 17px; }
.h .c text { color: #94a3b8; font-size: 14px; }
```

**Comparing items**

```css
.t {
    display: table;
    border-radius: 14px; background: #1d2431;
}
.r { display: table-row; }
.c { display: table-cell; padding: 13px 12px; }
.c text { font-size: 17px; }
.h .c text { color: #94a3b8; font-size: 14px; }
.t { border-collapse: collapse; border-radius: 0; }
.c { border: 2px solid #3b475c; padding: 11px 10px; }
```

**Villager trades**

```css
.t { display: table; border-spacing: 7px; }
.r { display: table-row; }
.c {
    display: table-cell;
    padding: 10px 12px;
    border-radius: 12px; background: #1d2431;
}
.c text { font-size: 18px; }
.h .c { background: none; }
.h .c text { color: #94a3b8; font-size: 14px; }
```

**A server list**

```css
.t {
    display: table;
    border-radius: 14px; background: #1d2431;
}
.r { display: table-row; }
.c { display: table-cell; padding: 13px 12px; }
.c text { font-size: 17px; }
.h .c text { color: #94a3b8; font-size: 14px; }
```

</details>

## The table values of display

| Value | The element is | Try |
|---|---|---|
| `table` or `inline-table` | the table. It's as wide as its columns | `display: table` |
| `table-row` | one row of cells | `display: table-row` |
| `table-cell` | one cell | `display: table-cell` |
| `table-header-group` | rows that always come first, wherever you added them | `display: table-header-group` |
| `table-row-group` | rows kept together in one element | `display: table-row-group` |
| `table-footer-group` | rows that always come last | `display: table-footer-group` |
| `table-caption` | the table's title | `display: table-caption` |
| `table-column` or `table-column-group` | not shown | `display: table-column` |

Here are the same elements without these values, then with them. The rows line their cells up in columns, and the
caption goes above:

<p><img src="../../../../../images/css/reference/layout/flow/tables/display.webp" alt="The Pack table's elements twice. Without the table values, each row's cells are as wide as their own words, so the columns don't line up, and Pack is just one more line. With them, the cells line up in columns and Pack is the table's title above it" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.pack-row { flex-direction: row; }
.cell { border: 1px solid #8a6a3a; padding: 3px 6px; }
```

</details>

- **A cell has to be directly inside a row,** and a row directly inside the table or one of its row groups.
- **Don't give your rows the class `row`.** A built-in style puts a 16px gap between whatever is inside an element
  with that class.
- **A cell takes one column and one row.** At the moment, CrystalGUI can't make a cell span several.

---

<a id="border-spacing"></a><a id="-webkit-border-horizontal-spacing"></a><a id="-webkit-border-vertical-spacing"></a>
## border-spacing

Sets the space between a table's cells.

<p><img src="../../../../../images/css/reference/layout/flow/tables/border-spacing.webp" alt="Four small tables of wolves with a gold border on each cell: touching; 6 pixels apart; far apart across and close down; and collapsed, with single lines between cells" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.list { display: table; }
.pack-row { display: table-row; }
.cell {
    display: table-cell;
    padding: 3px 6px;
    border: 1px solid #8a6a3a;
}
.caption { display: table-caption; align-items: center; }
```

</details>

```css
.scores {
    display: table;
    border-spacing: 6px;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| one length | that much space between cells, both ways | `border-spacing: 6px` |
| two lengths | the first is across, between columns, and the second is down, between rows | `border-spacing: 16px 2px` |

**How it combines:**

- **It does nothing with [border-collapse](#border-collapse): `collapse`,** where the cells touch.
- **To set one direction on its own,** there are Chrome's `-webkit-border-horizontal-spacing` for across and
  `-webkit-border-vertical-spacing` for down.

**Default:** `0` · **Inherited:** yes · **Animates:** no

---

## border-collapse

Chooses whether neighbouring cells each draw their own border, or share one.

Give every cell a `1px` border, and two cells side by side draw `2px` of line between them. Collapsed, they share a
single line. The last table in the picture above is collapsed.

```css
.scores {
    display: table;
    border-collapse: collapse;
}
```

<p><img src="../../../../../images/css/reference/layout/flow/tables/border-collapse.webp" alt="The Pack table twice. With border-collapse separate and 6 pixels of spacing, each cell has its own gold border with gaps between. With collapse, neighbouring cells share one line" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.list { display: table; }
.pack-row { display: table-row; }
.cell {
    display: table-cell;
    padding: 3px 6px;
    border: 1px solid #8a6a3a;
}
.caption { display: table-caption; align-items: center; }
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `separate` | each cell has its own border, [border-spacing](#border-spacing) apart | `border-collapse: separate` |
| `collapse` | the cells touch, and neighbours share one border | `border-collapse: collapse` |

**How it combines:** `collapse` switches off [border-spacing](#border-spacing) and [empty-cells](#empty-cells).

**Default:** `separate` · **Inherited:** yes · **Animates:** no

---

## table-layout

Chooses where a table's column widths come from: what's in the cells, or what you wrote.

A table without a width is as wide as its columns, and never wider than its container. Give it a width and the columns
share it:

<p><img src="../../../../../images/css/reference/layout/flow/tables/width.webp" alt="Four tables of the same wolves: as wide as the words; stretched to 220 pixels with the wide column wider; 220 pixels with three equal columns; and squeezed to 150 pixels" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.list { display: table; }
.pack-row { display: table-row; }
.cell {
    display: table-cell;
    padding: 3px 6px;
    border: 1px solid #8a6a3a;
}
.caption { display: table-caption; align-items: center; }
```

</details>

```css
.scores {
    display: table;
    width: 220px;
    table-layout: fixed;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | the columns share the width by what's in them, a column of long names getting more than a column of numbers | `table-layout: auto` |
| `fixed` | the widths on the first row's cells are used, and the other columns share what's left equally. Nothing in a cell changes them. In a `220px` table with one cell set to `100px`, two other columns get `60px` each | `table-layout: fixed` |

**How it combines:** `fixed` needs the table to have a [width](../basics/size.md#width) to share out.

**Default:** `auto` · **Inherited:** no · **Animates:** no

---

## caption-side

Puts a table's title above it or below it. The title is the element with [display](#the-table-values-of-display):
`table-caption`.

<p><img src="../../../../../images/css/reference/layout/flow/tables/caption-side.webp" alt="Two tables with the title Pack, above the first and below the second" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.list { display: table; }
.pack-row { display: table-row; }
.cell {
    display: table-cell;
    padding: 3px 6px;
    border: 1px solid #8a6a3a;
}
.caption { display: table-caption; align-items: center; }
```

</details>

```css
.scores {
    display: table;
    caption-side: bottom;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `top` | the title is above the rows | `caption-side: top` |
| `bottom` | the title is below the rows | `caption-side: bottom` |

**How it combines:** set it on the table. The caption inherits it, so where in your Java you add the caption doesn't
matter.

**Default:** `top` · **Inherited:** yes · **Animates:** no

---

## empty-cells

Chooses whether a cell with nothing in it still draws its background and border.

<p><img src="../../../../../images/css/reference/layout/flow/tables/empty-cells.webp" alt="Two tables with one cell missing a number: the first draws the empty cell, the second leaves a hole" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.list { display: table; }
.pack-row { display: table-row; }
.cell {
    display: table-cell;
    padding: 3px 6px;
    border: 1px solid #8a6a3a;
}
.caption { display: table-caption; align-items: center; }
```

</details>

```css
.scores {
    display: table;
    empty-cells: hide;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `show` | an empty cell looks like the others | `empty-cells: show` |
| `hide` | an empty cell draws no background and no border, and leaves a hole. It still takes its room | `empty-cells: hide` |

**How it combines:** it does nothing with [border-collapse](#border-collapse): `collapse`.

**Default:** `show` · **Inherited:** yes · **Animates:** no

