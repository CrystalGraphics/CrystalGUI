---
title: "Gap rules: draw lines between the rows and columns of a flexbox or grid"
description: Every property for the lines drawn in a container's gaps, which lines show, and where they start and stop.
sidebar_position: 7
kind: reference
---

# Gap rules: draw lines between the rows and columns of a flexbox or grid

<!-- remake: python tools/studio/studio.py take css/reference/layout/basics/gap-rules -->

A noughts and crosses board is nine squares with four lines drawn between them. None of the lines belongs to a square:
they're drawn in the space **between** the squares. **CSS can draw those lines for you, in the gaps of a container.** A
line like that is called a **rule**, the old word for a line ruled with a ruler.

<p><img src="../../../../../images/css/reference/layout/basics/gap-rules/overview.webp" alt="Four boards of nine squares, each with lines in its gaps: unbroken gold lines both ways, dashed blue lines, green lines only between the rows, and gold lines down crossing over red lines along" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.card {
    width: 352px; height: 200px;
    align-items: center; justify-content: center;
}
.board {
    display: grid; grid-template-columns: 48px 48px 48px; grid-template-rows: 48px 48px 48px; gap: 12px;
}
.a { rule: 3px solid #ffd257; rule-break: none; }
.b { rule: 3px dashed #7cc4ff; }
.c { row-rule: 3px solid #7be08a; }
.d {
    column-rule: 4px solid #ffd257; rule-break: none; rule-overlap: column-over-row;
    row-rule: 4px solid #e0614f;
}
```

</details>

Four boards, four ways to rule them: gold lines both ways, dashed blue lines, green lines between the rows only, and
gold lines down over red lines along.

### Things you can make

Any time you've wanted a thin line between two things and ended up adding an empty element to draw it, this is what you wanted:

<p><img src="../../../../../images/css/reference/layout/basics/gap-rules/make.webp" alt="Four UIs with divider lines. An item's stats with a line between each row. A tab bar of three icons with lines between the tabs. A price list of three items with dashed lines between them. A crafting grid with gold lines both ways" width="880"></p>

- **Item stats:** `row-rule` draws between the rows and nowhere else: not above the first, not under the last.
- **Tabs:** `column-rule` for the dividers, and `rule-inset` so they stop short of the top and bottom.
- **A price list:** dashed, like a receipt.
- **A crafting grid:** `rule` sets both directions at once, on a grid.

<details>
<summary>The CSS for these</summary>

**Item stats**

```css
.c {
    width: 236px;
    gap: 28px;
    padding: 26px 20px;
    border-radius: 18px; background: #1d2431;
    row-rule: 2px solid #3b475c;
}
.c text { font-size: 19px; }
```

**Tabs**

```css
.c {
    flex-direction: row; gap: 26px; column-rule: 2px solid #5b6b85; rule-inset: 14px;
    padding: 10px 14px;
    border-radius: 22px; background: #1d2431;
}
.t {
    width: 56px; height: 72px;
    align-items: center; justify-content: center;
}
.t text { font-size: 40px; }
```

**A price list**

```css
.c {
    width: 242px;
    gap: 28px;
    padding: 26px 18px;
    border-radius: 10px; background: #f1f5f9;
    row-rule: 2px dashed #94a3b8;
}
.c text { color: #1e293b; font-size: 19px; }
```

**A crafting grid**

```css
.c {
    display: grid; grid-template-columns: 58px 58px 58px; grid-template-rows: 58px 58px 58px; gap: 9px;
    rule: 3px solid #d9a93f;
}
.s { align-items: center; justify-content: center; }
.s text { font-size: 36px; }
```

</details>

You could give each square a border instead, but then two squares side by side draw two lines, the outside of the board
gets a border you didn't want, and every new square needs the right borders turned off. With rules, you say it once, on
the container.

### The container, its gaps and the two kinds of rule

The container is any [grid](grid.md), or any [flexbox](flexbox.md), with elements in it:

```java
UIElement board = new UIElement();                 // the container
board.addClass("board");
for (int i = 0; i < 9; i++) {
    UIElement square = new UIElement();            // nine squares
    square.addClass("square");
    board.append(square);
}
```

First give it a [gap](flexbox.md#gap), so there's space between the squares. Then say what to draw there:

```css
.board {
    display: grid;
    grid-template-columns: 48px 48px 48px;
    grid-template-rows: 48px 48px 48px;
    gap: 12px;
    rule: 3px solid gold;
}
```

That's the whole board. There are two kinds of rule, and `rule` set both:

- **A column rule** goes down the gap between two columns. It runs from top to bottom.
- **A row rule** goes along the gap between two rows. It runs from left to right.

**A rule is drawn in the middle of its gap and takes up no room.** Making it thicker doesn't move anything. To give it
more space, make the gap bigger.

### When to use it

Use rules for separators that belong between things: the lines of a board or a table of stats, the divider between tabs,
the line between two halves of a tooltip. For a line round one element, use a
[border](../../borders/borders-and-corners.md#border).

Almost every property here comes in three names: `column-` for the rules that go down, `row-` for the rules that go
along, and one without either that sets both.

| To choose | For both | Down, between columns | Along, between rows |
|---|---|---|---|
| everything at once | [rule](#rule) | [column-rule](#column-rule) | [row-rule](#row-rule) |
| how thick | [rule-width](#rule-width) | [column-rule-width](#column-rule-width) | [row-rule-width](#row-rule-width) |
| the kind of line | [rule-style](#rule-style) | [column-rule-style](#column-rule-style) | [row-rule-style](#row-rule-style) |
| the colour | [rule-color](#rule-color) | [column-rule-color](#column-rule-color) | [row-rule-color](#row-rule-color) |
| which gaps get one | [rule-visibility-items](#rule-visibility-items) | [column-rule-visibility-items](#column-rule-visibility-items) | [row-rule-visibility-items](#row-rule-visibility-items) |
| whether it stops at a crossing | [rule-break](#rule-break) | [column-rule-break](#column-rule-break) | [row-rule-break](#row-rule-break) |
| where its ends are | [rule-inset](#rule-inset) | [column-rule-inset](#column-rule-inset) | [row-rule-inset](#row-rule-inset) |
| which is on top where two cross | [rule-overlap](#rule-overlap) | | |

---

<a id="column-rule"></a><a id="row-rule"></a>
## rule

Sets the width, the kind of line and the colour of the rules, in one line. `rule` sets both kinds, `column-rule` only the
ones that go down, and `row-rule` only the ones that go along.

A shop's list of prices wants lines between its rows and nothing down the middle:

```css
.prices {
    display: grid;
    grid-template-columns: 1fr auto;
    gap: 10px;
    row-rule: 1px solid #8b7355;
}
```

Here's a board of nine squares in a grid with a `14px` gap, and six ways to rule it:

<p><img src="../../../../../images/css/reference/layout/basics/gap-rules/rule.webp" alt="Six boards of nine dark squares. 3px solid gold: gold lines in every gap, down and along. dashed alone: dashed lines in the card's white text colour. row-rule: gold lines only along. column-rule: gold lines only down. A list of gold then gray: the gaps take turns. 3px gold with no style: no lines at all" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.card {
    width: 352px; height: 200px;
    align-items: center; justify-content: center;
}
.board {
    display: grid; grid-template-columns: 48px 48px 48px; grid-template-rows: 48px 48px 48px; gap: 14px;
}
```

</details>

**Values**

It takes what a [border](../../borders/borders-and-corners.md#border) takes, in any order.

| Value | What it does | Try |
|---|---|---|
| a width, a style and a colour | that line | `rule: 3px solid gold` |
| only a style | a line of that kind, `3px` thick, in the text's colour | `rule: dashed` |
| several, with commas | the first gap gets the first line, the second gap the next, and the list starts again when it runs out | `rule: 3px solid gold, 1px solid gray` |
| `repeat(number, line)` | that line for that many gaps in a row, inside a list | `rule: repeat(2, 1px solid gray), 3px solid gold` |
| `none` | no rules | `rule: none` |

**How it combines:**

- **A rule needs a style to show.** `rule: 3px gold` draws nothing, because the style it leaves out is `none`.
- **It needs something to draw between.** A grid gets rules in its gaps, and a flexbox between the elements in a line and
  between its lines when it [wraps](flexbox.md#flex-wrap). [Columns](../flow/columns.md) get column rules and no row rules.

**Default:** `medium none currentcolor`, so no rules · **Inherited:** no · **Animates:** no

---

<a id="column-rule-width"></a><a id="row-rule-width"></a>
## rule-width

Sets how thick the rules are, without changing their style or colour. `column-rule-width` and `row-rule-width` set one
kind.

```css
.board {
    rule-style: solid;
    rule-width: 6px;
}
```

<p><img src="../../../../../images/css/reference/layout/basics/gap-rules/rule-width.webp" alt="Three boards with solid gold rules. 1px: hairlines. 6px: thick lines that fill nearly half of each 14 pixel gap. 1px, 6px: the gaps take turns, thin then thick" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.card {
    width: 352px; height: 200px;
    align-items: center; justify-content: center;
}
.board {
    display: grid; grid-template-columns: 48px 48px 48px; grid-template-rows: 48px 48px 48px; gap: 14px;
}
.board { rule-color: #ffd257; }
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| a length | that thick | `rule-width: 6px` |
| `thin`, `medium` or `thick` | the same three widths as for a [border](../../borders/borders-and-corners.md#border-width) | `rule-width: thick` |
| several, with commas | a width for each gap in turn | `rule-width: 1px, 4px` |

**How it combines:** a width only shows with a [rule-style](#rule-style) other than `none`. [rule](#rule) sets it too, so write it after `rule` to change only the width.

**Default:** `medium`, which is `3px` · **Inherited:** no · **Animates:** no

---

<a id="column-rule-style"></a><a id="row-rule-style"></a>
## rule-style

Sets what kind of line the rules are. `column-rule-style` and `row-rule-style` set one kind.

```css
.board {
    rule-style: dashed;
}
```

Here's each kind on the board, `6px` thick and gold:

<p><img src="../../../../../images/css/reference/layout/basics/gap-rules/rule-style.webp" alt="Seven boards with 6 pixel gold rules: solid, dashed, dotted with round dots, double, groove with the dark half first as if cut in, ridge with the light half first as if raised, and solid, dotted, where the gaps take turns between a solid line and dots" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.card {
    width: 352px; height: 200px;
    align-items: center; justify-content: center;
}
.board {
    display: grid; grid-template-columns: 48px 48px 48px; grid-template-rows: 48px 48px 48px; gap: 14px;
}
.board { rule-width: 6px; rule-color: #ffd257; }
```

</details>

**Values**

The kinds of line have the same names as [border-style](../../borders/borders-and-corners.md#border-style)'s.

| Value | What it draws | Try |
|---|---|---|
| `none` | no rule | `rule-style: none` |
| `hidden` | the same as `none` | `rule-style: hidden` |
| `solid` | one unbroken line | `rule-style: solid` |
| `dashed` | short dashes | `rule-style: dashed` |
| `dotted` | round dots, as wide as the line is thick | `rule-style: dotted` |
| `double` | two thin lines side by side | `rule-style: double` |
| `groove` | a line in two shades, so it looks cut into the container | `rule-style: groove` |
| `ridge` | the same two shades the other way round, so it looks raised | `rule-style: ridge` |
| `inset` | the same as `ridge`. A rule has a square on each side, so it can't look pressed in as a border does | `rule-style: inset` |
| `outset` | the same as `groove` | `rule-style: outset` |
| several, with commas | a kind for each gap in turn | `rule-style: solid, dotted` |

**How it combines:** without a style, nothing about a rule shows, whatever its width and colour. [rule](#rule) sets it too, so write it after `rule` to change only the kind of line.

**Default:** `none` · **Inherited:** no · **Animates:** no

---

<a id="column-rule-color"></a><a id="row-rule-color"></a>
## rule-color

Sets the colour of the rules. `column-rule-color` and `row-rule-color` set one kind, so a board can have gold lines down
and grey lines along:

```css
.board {
    rule-style: solid;
    column-rule-color: gold;
    row-rule-color: gray;
}
```

<p><img src="../../../../../images/css/reference/layout/basics/gap-rules/rule-color.webp" alt="Three boards with solid 4 pixel rules. Gold down and gray along. currentcolor in a container with light blue text: light blue rules. gold, gray: the gaps take turns" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.card {
    width: 352px; height: 200px;
    align-items: center; justify-content: center;
}
.board {
    display: grid; grid-template-columns: 48px 48px 48px; grid-template-rows: 48px 48px 48px; gap: 14px;
}
.board { rule-style: solid; rule-width: 4px; }
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| a colour | rules of that colour, written [any way a colour can be](../../values/colours.md) | `rule-color: gold` |
| `currentcolor` | rules the colour of the container's text | `rule-color: currentcolor` |
| several, with commas | a colour for each gap in turn | `rule-color: gold, gray` |

**How it combines:** `currentcolor` is the container's own [color](../../text/effects.md#color), so the rules in a panel with gold text
are gold. [rule](#rule) sets it too, so write it after `rule` to change only the colour.

**Default:** `currentcolor` · **Inherited:** no · **Animates:** no

---

<a id="column-rule-visibility-items"></a><a id="row-rule-visibility-items"></a>
## rule-visibility-items

Chooses which gaps get a rule when some cells are empty. An inventory with four columns and only six items has a last row
that's half empty: should there be lines between the empty places?

```css
.bag {
    display: grid;
    grid-template-columns: repeat(4, 60px);
    grid-template-rows: repeat(2, 60px);
    gap: 16px;
    rule: 3px solid #ffd257;
    rule-visibility-items: all;
}
```

`column-rule-visibility-items` and `row-rule-visibility-items` set one kind.

<p><img src="../../../../../images/css/reference/layout/basics/gap-rules/rule-visibility-items.webp" alt="Three bags of eight places with six items in them and gold lines in the gaps. With all, there is a line in every gap. With around, the lines stop between the two empty places. With between, there are lines only where two items are side by side or one above the other" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.card {
    width: 352px; height: 200px;
    align-items: center; justify-content: center;
}
.board {
    display: grid; grid-template-columns: 48px 48px 48px; grid-template-rows: 48px 48px 48px; gap: 12px;
}
.bag {
    display: grid; grid-template-columns: 60px 60px 60px 60px; grid-template-rows: 60px 60px; gap: 16px;
    rule: 3px solid #ffd257;
}
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `all` | a rule in every gap, even between two empty cells. The bag looks like a full grid | `rule-visibility-items: all` |
| `around` | a rule wherever there's an element on at least one side of it | `rule-visibility-items: around` |
| `between` | a rule only where there are elements on both sides of it | `rule-visibility-items: between` |
| `normal` | `around` in a grid. In a flexbox there are no empty cells, so it makes no difference there | `rule-visibility-items: normal` |

**How it combines:** it only changes anything in a grid. In a flexbox, every gap has an element on both sides.

**Default:** `normal` · **Inherited:** no · **Animates:** no

---

<a id="column-rule-break"></a><a id="row-rule-break"></a>
## rule-break

Chooses what a rule does where it meets another gap: carry on through, or stop and start again on the other side.
`column-rule-break` and `row-rule-break` set one kind.

```css
.board {
    rule: 3px solid gold;
    rule-break: none;
}
```

<p><img src="../../../../../images/css/reference/layout/basics/gap-rules/rule-break.webp" alt="Two boards of nine squares with gold lines. With none, each line runs unbroken from edge to edge. With intersection, each line is in three pieces, with a break at every crossing" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.card {
    width: 352px; height: 200px;
    align-items: center; justify-content: center;
}
.board {
    display: grid; grid-template-columns: 48px 48px 48px; grid-template-rows: 48px 48px 48px; gap: 12px;
}
.board { rule: 4px solid #ffd257; }
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | each rule is one line from end to end, straight through the crossings. In a grid, it also runs through an element that spans the gap | `rule-break: none` |
| `intersection` | a rule is drawn in pieces, one beside each row or column of cells, and left out where an element spans the gap | `rule-break: intersection` |
| `normal` | `intersection` in a grid, and `none` in a flexbox and in columns | `rule-break: normal` |

In a flexbox that wraps, `none` joins the rules of two lines into one only where their gaps line up.

**How it combines:** with `none`, a rule has no junctions: its only ends are the two caps at the container's edges, so
[rule-inset](#rule-inset)'s junction values do nothing.

**Default:** `normal` · **Inherited:** no · **Animates:** no

---

<a id="column-rule-inset"></a><a id="row-rule-inset"></a>
<a id="column-rule-inset-cap"></a><a id="row-rule-inset-cap"></a><a id="rule-inset-cap"></a>
<a id="column-rule-inset-junction"></a><a id="row-rule-inset-junction"></a><a id="rule-inset-junction"></a>
<a id="column-rule-inset-start"></a><a id="row-rule-inset-start"></a><a id="rule-inset-start"></a>
<a id="column-rule-inset-end"></a><a id="row-rule-inset-end"></a><a id="rule-inset-end"></a>
<a id="column-rule-inset-cap-start"></a><a id="row-rule-inset-cap-start"></a>
<a id="column-rule-inset-cap-end"></a><a id="row-rule-inset-cap-end"></a>
<a id="column-rule-inset-junction-start"></a><a id="row-rule-inset-junction-start"></a>
<a id="column-rule-inset-junction-end"></a><a id="row-rule-inset-junction-end"></a>
## rule-inset

Moves the ends of the rules. A positive length pulls an end in, making the rule shorter, and a negative one pushes it
out. The usual reason is a divider that shouldn't quite touch the edges:

```css
.tabs {
    display: flex;
    flex-direction: row;
    gap: 24px;
    rule: 3px solid #ffd257;
    rule-inset: 30px;
}
```

Each divider between the tabs stops `30px` short of the top and `30px` short of the bottom.

<p><img src="../../../../../images/css/reference/layout/basics/gap-rules/rule-inset.webp" alt="Two rows of three tabs with gold dividers between them. With an inset of 0, the dividers run the full height. With an inset of 30 pixels, they stop well short of the top and the bottom" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.card {
    width: 352px; height: 200px;
    align-items: center; justify-content: center;
}
.tabs {
    flex-direction: row; gap: 24px; rule: 3px solid #ffd257;
}
.tab { height: 120px; justify-content: center; }
```

</details>

A rule has two kinds of end, and they can be moved separately:

- **A cap** is an end at the edge of the container.
- **A junction** is an end where the rule stops at a crossing gap, in the middle of the container.

And each rule has a **start**, its top or left end, and an **end**, its bottom or right one.

**Values**

| Value | What it does | Try |
|---|---|---|
| a length | each end moves in by that much, or out if it's negative | `rule-inset: 6px` |
| a percentage | that part of the width of the gap it meets. Where a `12px` gap crosses, `50%` is `6px` | `rule-inset: 50%` |
| `overlap-join` | a junction reaches into the crossing gap until it meets the other rule, so the two join up. A cap doesn't move | `rule-inset-junction: overlap-join` |

**The names, from the broadest to the narrowest.** Each also exists with `column-` or `row-` in front, for one kind of
rule.

| Property | Which ends it moves | How many values |
|---|---|---|
| `rule-inset` | every end | one or two for the start and the end. Add `/` and one or two more to give the junctions their own |
| `rule-inset-cap` | the two ends at the container's edges | the start, then the end if it's different |
| `rule-inset-junction` | the ends at crossings | the start, then the end if it's different |
| `rule-inset-start` | the top or left end, cap or junction | one |
| `rule-inset-end` | the bottom or right end, cap or junction | one |

The narrowest four only exist with a direction in front: `column-rule-inset-cap-start`, `column-rule-inset-cap-end`,
`column-rule-inset-junction-start` and `column-rule-inset-junction-end`, and the same four beginning `row-`. Each takes
one value and moves that one end.

**How it combines:** which ends a rule has comes from [rule-break](#rule-break). A positive length pulls an end in even if that leaves
no rule at all.

**Default:** `0` · **Inherited:** no · **Animates:** no

---

## rule-overlap

Chooses which rule is drawn on top where a column rule and a row rule cross. You only see it when the two are different
colours or kinds:

```css
.board {
    column-rule: 6px solid gold;
    row-rule: 6px solid tomato;
    rule-overlap: column-over-row;
}
```

The gold lines run unbroken over the orange-red ones.

<p><img src="../../../../../images/css/reference/layout/basics/gap-rules/rule-overlap.webp" alt="Two boards with thick gold lines down and thick red lines along. In the first the red lines are on top where they cross, and in the second the gold ones are" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.card {
    width: 352px; height: 200px;
    align-items: center; justify-content: center;
}
.board {
    display: grid; grid-template-columns: 48px 48px 48px; grid-template-rows: 48px 48px 48px; gap: 12px;
}
.board {
    column-rule: 8px solid #ffd257; rule-break: none;
    row-rule: 8px solid #e0614f;
}
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `row-over-column` | the rules that go along are on top | `rule-overlap: row-over-column` |
| `column-over-row` | the rules that go down are on top | `rule-overlap: column-over-row` |

**How it combines:** it only changes anything where a column rule and a row rule are both drawn and cross. [Columns](../flow/columns.md)
have no row rules, so it does nothing there.

**Default:** `row-over-column` · **Inherited:** no · **Animates:** no

