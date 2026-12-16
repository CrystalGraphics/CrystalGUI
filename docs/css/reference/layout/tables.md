---
title: Tables
description: Every value and property for lining elements up in rows and columns.
sidebar_position: 8
kind: reference
---

# Tables

A table lines elements up in rows and columns, such as a list of players and their scores. Every cell in a column is
as wide as that column's widest one. HTML has `<table>` and `<td>` for this. CrystalGUI's elements have no tags of
their own, so CSS says which element is the table, which are its rows and which are its cells:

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
[grid](grid.md).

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

- **A cell has to be directly inside a row,** and a row directly inside the table or one of its row groups.
- **Don't give your rows the class `row`.** A built-in style puts a 16px gap between whatever is inside an element
  with that class.
- **A cell takes one column and one row.** At the moment, CrystalGUI can't make a cell span several.

<a id="border-spacing"></a><a id="border-collapse"></a><a id="-webkit-border-horizontal-spacing"></a><a id="-webkit-border-vertical-spacing"></a>

## border-spacing and border-collapse

`border-spacing` is the gap around every cell: one length for both directions, or two for across then down. With
`border-collapse: collapse`, there's no gap, and neighbouring cells share one border:

To set one direction on its own, there are Chrome's `-webkit-border-horizontal-spacing` for across and
`-webkit-border-vertical-spacing` for down.

<p><img src="../../../../images/css/reference/layout/tables/border-spacing.webp" alt="Four small tables of wolves with a gold border on each cell: touching; 6 pixels apart; far apart across and close down; and collapsed, with single lines between cells" width="480"></p>

<a id="table-layout"></a>

## width and table-layout

A table without a width is as wide as its columns, and never wider than its container. Give it a width and the columns
share it, wider ones getting more. With `table-layout: fixed`, the widths set on the first row's cells are used, the
other columns share what's left equally, and nothing in a cell changes them:

<p><img src="../../../../images/css/reference/layout/tables/width.webp" alt="Four tables of the same wolves: as wide as the words; stretched to 220 pixels with the wide column wider; 220 pixels with three equal columns; and squeezed to 150 pixels" width="480"></p>

## caption-side

The title goes above the table, or below it:

<p><img src="../../../../images/css/reference/layout/tables/caption-side.webp" alt="Two tables with the title Pack, above the first and below the second" width="480"></p>

## empty-cells

`empty-cells: hide` draws no background or border for a cell with nothing in it. It does nothing with
`border-collapse: collapse`:

<p><img src="../../../../images/css/reference/layout/tables/empty-cells.webp" alt="Two tables with one cell missing a number: the first draws the empty cell, the second leaves a hole" width="480"></p>

**Default:** `border-collapse: separate` · `border-spacing: 0` · `table-layout: auto` · **Inherited:** yes, except
`table-layout` · **Animates:** no

**Used in:** no guides at the moment
