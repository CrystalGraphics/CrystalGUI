---
title: Columns
description: Every property for flowing an element's children into columns.
sidebar_position: 2
kind: reference
---

# Columns

<!-- remake: python tools/studio/studio.py take css/reference/layout/flow/columns -->

Open a book in Minecraft and you get two pages side by side. The story runs down the left one and carries on at the top
of the right one, and nobody decided which words go on which page.

**That's what columns do.** You put your content in one element, say how many columns, and CSS splits it up so they come
out about level. You don't make an element per column, and you don't work out where to break.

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

<p><img src="../../../../../images/css/reference/layout/flow/columns/column-count.webp" alt="Four cards with the same six names: in one column; in two; in three; and in two columns chosen by a width of 90 pixels" width="880"></p>

<details>
<summary>The CSS in these pictures</summary>

Leaving out the background and the captions:

```css
/* column count */
.list { width: 212px; }
.head { padding: 3px 2px; }

/* story */
.card {
    width: 352px; height: 200px;
    align-items: center; justify-content: center;
}
.card { height: 250px; }
.story {
    width: 312px;
    display: block; column-gap: 20px;
}
```

</details>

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

  <p><img src="../../../../../images/css/reference/layout/flow/columns/story.webp" alt="The same short story twice. With one column it is one block of text. With two, it reads down the left column and carries on at the top of the right one" width="880"></p>

  If the container also holds an element that takes a line of its own, such as a panel, each element stays whole again.
- **Use columns** for a list that's too long and too narrow. For things that have to line up across as well, use a
  [grid](../basics/grid.md).

### Things you can make

One property, `column-count`, is doing the work in all four:

<p><img src="../../../../../images/css/reference/layout/flow/columns/make.webp" alt="Four UIs split into columns. An open book with a story running down the left page and continuing on the right. A credits screen with six names in three columns. A mod list of eight icons in four columns. A changelog with a heading across the top and four entries in two columns" width="880"></p>

- **A lore book:** only text inside, and `display: block`, so the story itself splits between the two pages.
- **Credits:** six names, three columns. Add a seventh and it rebalances.
- **A mod list:** four columns of tiles, from one flat list of eight.
- **A changelog:** the heading has `column-span: all`, so it stretches over both columns.

<details>
<summary>The CSS for these</summary>

**A lore book**

```css
.b {
    width: 262px;
    display: block; column-count: 2; column-gap: 20px; column-rule: 2px solid #c8ad75;
    padding: 16px;
    border-radius: 10px; background: #f0e2bf;
}
.b text {
    color: #4a3a1c;
    font-size: 16px; white-space: normal;
}
```

**Credits**

```css
.b {
    width: 262px;
    column-count: 3; column-gap: 8px;
    padding: 14px 10px;
    border-radius: 16px; background: #1d2431;
}
.n { align-items: center; padding: 18px 2px; }
.n text { font-size: 15px; }
```

**A mod list**

```css
.b {
    width: 258px;
    column-count: 4; column-gap: 8px;
}
.m {
    height: 58px;
    align-items: center; justify-content: center;
    margin-bottom: 8px;
    border-radius: 14px; background: #1d2431;
}
.m text { font-size: 32px; }
```

**A changelog**

```css
.b {
    width: 260px;
    column-count: 2; column-gap: 9px;
}
.h {
    column-span: all; align-items: center;
    margin-bottom: 9px; padding: 12px;
    border-radius: 12px; background: #4a3f22;
}
.h text {
    color: #f6d27a;
    font-size: 19px; font-weight: bold;
}
.e {
    margin-bottom: 9px; padding: 16px 12px;
    border-radius: 12px; background: #1d2431;
}
.e text { font-size: 17px; }
```

</details>

| Property | What it does |
|---|---|
| [column-count](#column-count) | how many columns |
| [column-width](#column-width) | how wide, with as many columns as fit |
| [columns](#columns) | those two in one line |
| [column-span](#column-span) | stretches one element across all of them |
| [break-before and break-after](#break-before-and-break-after) | starts a new column at an element, or after it |
| [column-fill](#column-fill) | whether the columns are made level |

---

## column-count

Sets how many columns the container has. They share its width equally.

```css
.wolves {
    column-count: 3;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| a whole number | that many columns. In a container `330px` wide with a `15px` gap, three columns are `100px` each | `column-count: 3` |
| `auto` | the number comes from [column-width](#column-width), and with neither set there are no columns | `column-count: auto` |

**How it combines:**

- **With [column-width](#column-width) as well, it's the most there can be.** A narrow container has fewer.
- **The space between columns is [column-gap](../basics/flexbox.md#gap).** If you don't set one, it's as big as the text's
  `font-size`.

**Default:** `auto` · **Inherited:** no · **Animates:** no

---

## column-width

Sets about how wide each column should be, and lets the number of columns follow. It's the one to use when the window
can be resized: a wide window gets more columns, and a narrow one gets fewer.

```css
.wolves {
    column-width: 90px;
}
```

The number of columns follows the width you ask for. In a container `212px` wide:

<p><img src="../../../../../images/css/reference/layout/flow/columns/column-width.webp" alt="The same list of names three times. With column-width 40px, three columns. With 90px, two. With 140px, one" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.list { width: 212px; }
.head { padding: 3px 2px; }
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| a length | as many columns that wide as fit, then stretched to share what's left. In a container `280px` wide with a `15px` gap, `90px` gives two columns of `132.5px`, because three would need `300px` | `column-width: 90px` |
| a length in `em` | the same, where `1em` is the container's `font-size`. With `20px` text, `6em` is `120px` | `column-width: 6em` |
| `auto` | the width comes from [column-count](#column-count) | `column-width: auto` |

**How it combines:** it's a target, not a promise. The columns are usually a bit wider than you wrote, and a container
narrower than the width still gets one column.

**Default:** `auto` · **Inherited:** no · **Animates:** no

---

## columns

Sets [column-width](#column-width) and [column-count](#column-count) in one line.

```css
.wolves {
    columns: 90px 3;
}
```

Columns about `90px` wide, and never more than three of them.

<p><img src="../../../../../images/css/reference/layout/flow/columns/columns.webp" alt="The list of names twice. With columns 40px, three columns. With columns 40px 2, the count caps it at two" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.list { width: 212px; }
.head { padding: 3px 2px; }
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| a length | that column width, with any number of columns | `columns: 90px` |
| a whole number | that many columns | `columns: 3` |
| both, in either order | that width, and no more columns than that | `columns: 90px 3` |

**How it combines:** whichever of the two you leave out goes back to `auto`.

**Default:** `auto auto` · **Inherited:** no · **Animates:** no

---

## column-span

Stretches one element across every column, such as a heading over a list in three columns. The columns above it end
level, and start again below.

<p><img src="../../../../../images/css/reference/layout/flow/columns/column-span.webp" alt="The list in three columns with the headings Wolves and Foxes, twice. With column-span none, each heading is one column wide among the names. With column-span all, each heading runs across all three columns, and the names start again in columns below it" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.list { width: 212px; }
.head { padding: 3px 2px; }
```

</details>

```css
.wolves .heading {
    column-span: all;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `all` | the element is as wide as all the columns together | `column-span: all` |
| `none` | the element goes into a column like the others | `column-span: none` |

**How it combines:** it goes on an element directly inside the container with the columns. There's no spanning two
columns of three.

**Default:** `none` · **Inherited:** no · **Animates:** no

---

<a id="break-before"></a><a id="break-after"></a><a id="break-inside"></a><a id="page-break-before"></a><a id="page-break-after"></a><a id="page-break-inside"></a>
## break-before and break-after

`break-before` chooses whether a new column starts **at** an element, and `break-after` whether one starts **after** it.
For example, this puts each heading at the top of a column of its own:

```css
.wolves .heading {
    break-before: column;
}
```

Here the list is in three columns, with a heading over the wolves and one over the foxes:

<p><img src="../../../../../images/css/reference/layout/flow/columns/break.webp" alt="The list in three columns, twice. With no break-before, the Foxes heading starts partway down the second column, wherever the wolves end. With break-before column, the wolves fill the first column and Foxes starts at the top of the second" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.list { width: 212px; }
.head { padding: 3px 2px; }
.list { column-count: 3; }
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | a new column starts where the columns need one | `break-before: auto` |
| `column` | a new column always starts there | `break-before: column` |
| `always` | the same as `column` | `break-before: always` |
| `all` | the same as `column` | `break-before: all` |
| `avoid` | accepted, and nothing changes | `break-before: avoid` |
| `avoid-column` | accepted, and nothing changes | `break-before: avoid-column` |

**How it combines:**

- **`break-inside` is accepted and changes nothing,** because an element is never split between columns anyway.
- **Older CSS writes these three as `page-break-before`, `page-break-after` and `page-break-inside`,** and those names
  work too. Their `left`, `right`, `recto` and `verso` are about the pages of a printed book, so there's nothing for them
  to do here.

**Default:** `auto` · **Inherited:** no · **Animates:** no

---

## column-fill

Chooses whether the columns are made level, or filled one after the other.

```css
.wolves {
    column-count: 3;
    column-fill: auto;
    height: 200px;
}
```

The first column fills to the bottom of the `200px` before anything goes in the second.

<p><img src="../../../../../images/css/reference/layout/flow/columns/column-fill.webp" alt="The list in three columns 200 pixels tall, twice. With balance, the three columns end at about the same height. With auto, the first column fills to the bottom before the second starts" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.list { width: 212px; }
.head { padding: 3px 2px; }
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `balance` | the columns end at about the same height: the shortest that fits everything | `column-fill: balance` |
| `balance-all` | the same as `balance` | `column-fill: balance-all` |
| `auto` | each column is filled to the bottom of the container before the next one starts | `column-fill: auto` |

**How it combines:** `auto` needs the container to have a [height](../basics/size.md#height). Without one there's no bottom to fill
to, and the columns are made level.

**Default:** `balance` · **Inherited:** no · **Animates:** no

---

## Lines between columns

[column-rule](../basics/gap-rules.md#rule) draws a line in the middle of each gap between columns. It takes a width, a style and
a colour, like a [border](../../borders/borders-and-corners.md#border):

<p><img src="../../../../../images/css/reference/layout/flow/columns/column-rule.webp" alt="Four cards of names in three columns with gold lines between them: solid, dashed, dotted and double" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.list { width: 212px; }
.head { padding: 3px 2px; }
```

</details>

```css
.names {
    column-count: 3;
    column-gap: 16px;
    column-rule: 2px dashed gold;
}
```

[Gap rules](../basics/gap-rules.md) has every property for these lines, and the same lines between the rows and columns of a
flexbox or a grid.
