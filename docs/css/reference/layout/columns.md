---
title: Columns
description: Every property for flowing an element's children into columns.
sidebar_position: 7
kind: reference
---

# Columns

CSS can flow an element's contents into columns, side by side, as a newspaper does. The element with the columns is
the **container**, and each element inside it goes into a column whole.

```java
UIElement list = new UIElement().addClass("wolves");
for (String name : names) list.append(new UIText(name));
```

```css
.wolves {
    column-count: 3;
}
```

The columns end at about the same height: CrystalGUI works out the shortest height that fits every child.

<p><img src="../../../../images/css/reference/layout/columns/column-count.webp" alt="Four cards with the same six names: in one column; in two; in three; and in two columns chosen by a width of 90 pixels" width="480"></p>

- **A card or a panel is never split between two columns, but text can be.** Give the container `display: block`, and
  put only text inside it. Its lines are then shared between the columns, so a long story reads down the first column
  and carries on at the top of the second:

  ```java
  UIElement story = new UIElement().addClass("story");
  story.append(new UIText(chapter));
  ```

  ```css
  .story {
      display: block;
      column-count: 2;
  }
  ```

  If the container also holds an element that takes a line of its own, such as a panel, each element stays whole again.
- **Use columns** for a list that's too long and too narrow. For things that have to line up across as well, use a
  [grid](grid.md).

<a id="column-count"></a><a id="column-width"></a><a id="columns"></a>

## column-count, column-width and columns

| Value | What it does | Try |
|---|---|---|
| `column-count: 3` | three columns of equal width | `column-count: 3` |
| `column-width: 90px` | as many columns of about that width as fit. They share the room, so they can be wider | `column-width: 90px` |
| `columns: 90px 3` | both: columns of about that width, but no more than three | `columns: 90px 3` |

[column-gap](flexbox.md#gap) is the space between columns. In columns, it starts at the text's font size.

## column-span

`column-span: all` stretches a child across every column. The columns above it end level, and start again below:

<p><img src="../../../../images/css/reference/layout/columns/column-span.webp" alt="A card with a heading Wolves across the top, three names in three columns, a heading Foxes across, and three more names" width="240"></p>

<a id="break-before"></a><a id="break-after"></a><a id="break-inside"></a><a id="page-break-before"></a><a id="page-break-after"></a><a id="page-break-inside"></a>

## break-before and break-after

`break-before` chooses whether a new column starts **at** an element, and `break-after` whether one starts **after** it.
For example, this puts each heading at the top of a column of its own:

```css
.wolves .heading {
    break-before: column;
}
```

| Value | What it does | Try |
|---|---|---|
| `auto` | a new column starts where the columns need one | `break-before: auto` |
| `column` | a new column always starts there | `break-before: column` |
| `always` | the same as `column` | `break-before: always` |
| `avoid` | accepted, and nothing changes | `break-before: avoid` |
| `avoid-column` | accepted, and nothing changes | `break-before: avoid-column` |

`break-inside` is accepted and changes nothing, because an element is never split between columns anyway. Older CSS
writes these three as `page-break-before`, `page-break-after` and `page-break-inside`, and those names work too.

## column-fill

With `balance`, the usual one, the columns are made level. With `auto`, a container with its own
[height](size.md#height) fills each column to the bottom before starting the next.

## Lines between columns

[column-rule](gap-rules.md#rule) draws a line in the middle of each gap between columns. It takes a width, a style and
a colour, like a [border](../borders/borders-and-corners.md#border):

<p><img src="../../../../images/css/reference/layout/columns/column-rule.webp" alt="Four cards of names in three columns with gold lines between them: solid, dashed, dotted and double" width="480"></p>

```css
.names {
    column-count: 3;
    column-gap: 16px;
    column-rule: 2px dashed gold;
}
```

[Gap rules](gap-rules.md) has every property for these lines, and the same lines between the rows and columns of a
flexbox or a grid.
