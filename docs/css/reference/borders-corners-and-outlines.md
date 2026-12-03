---
title: Borders, corners and outlines
description: Every value for borders, round corners, outlines, and the lines that markers draw in a 3D view.
sidebar_position: 7
kind: reference
---

# Borders, corners and outlines

<!-- remake: python tools/studio/studio.py take css/reference/borders-corners-and-outlines -->

These properties draw lines around elements, and round their corners, so players can see where an element begins and
ends. There are two kinds of line, and an element can have both:

- **A border** goes along the inside of an element's edges. It takes up some of the element's own space, so a thicker
  border leaves less room for the **contents**, which are the element's text, or the elements inside it.
- **An outline** is a line around an element's edges, like a frame around a picture. It isn't part of the element, so
  it doesn't take up any of its space, and nothing moves when it appears. [outline-offset](#outline-offset) chooses
  where the outline starts, and a thicker outline reaches further out from there. **CrystalGUI's default CSS rules,
  called built-in styles, start every outline `2px` inside the element's edges,** so a `2px` outline fits just inside
  them. With `outline-offset: 0`, it goes just outside them, as in the picture below. Outlines are good for showing
  which element the player has reached with the keyboard.

Each of these cards has a picture of a cottage inside it, which fills the space that's left. The first card has no
lines. **The border takes up space, so the picture gets smaller. The outline doesn't, so the picture stays the same
size:**

<p><img src="../../../images/css/reference/borders-corners-and-outlines/border-or-outline.webp" alt="Three cards with a picture of a cottage. The first has no lines. The second has a thick gold border, and its picture is smaller. The third has a thick gold outline around it, and its picture is the same size as the first one's" width="724"></p>

<details>
<summary>The rest of the CSS in these pictures</summary>

In these pictures, the card is brown, and it's on a dark background. Each label is the CSS that's different in that
panel. Except in the clips and the marker pictures, the card has this CSS too:

```css
.card {
    width: 140px;
    height: 80px;
    align-items: center;
    justify-content: center;
    color: #f4e9d8;
    background: #5c4526;
}
```

</details>

**Round corners change the element's shape.** The border and the background follow the curve, and they can turn an
element into an oval or a circle. Here's the same card with a `2px` gold border, first with square corners, then round
ones, then as an oval. `overflow: hidden` cuts the cottage along the curve too:

<p><img src="../../../images/css/reference/borders-corners-and-outlines/round-corners.webp" alt="Three cards with a picture of a cottage and a thin gold border. The first has square corners. The second has round corners, and the cottage is round there too. The third is an oval, with the cottage cut into an oval" width="724"></p>

The last two properties only change the lines that markers draw in a 3D view, such as the ones around a block.

| Property | What it does |
|---|---|
| [border](#border) | draws a border on all four sides |
| [border-top, border-right, border-bottom, border-left](#border-top) | draw a border on one side |
| [border-width](#border-width) | sets how thick the border is. Each side also has its own property, such as `border-top-width` |
| [border-style](#border-style) | says whether there's a border. Each side also has its own property, such as `border-top-style` |
| [border-color](#border-color) | sets the border's colour. Each side also has its own property, such as `border-top-color` |
| [border-radius](#border-radius) | rounds all four corners |
| [border-top-left-radius](#border-top-left-radius), and the same for the other three corners | round one corner |
| [outline](#outline) | draws an outline, or uses a picture as one |
| [outline-width](#outline-width) | sets how thick the outline is |
| [outline-style](#outline-style) | says whether there's an outline |
| [outline-color](#outline-color) | sets the outline's colour |
| [outline-offset](#outline-offset) | moves the outline away from the element's edges, or inside them |
| [stroke](#stroke) | sets the colour of a marker's lines in a 3D view |
| [stroke-width](#stroke-width) | sets how thick those lines are |

In the examples, `.card` is an element with other elements inside it. Its **padding** is the space between its border
and its contents.

- **Solid** has two meanings. In a border or outline, `solid` is one unbroken line. A solid **colour** is one you can't
  see through at all. A **see-through** colour is one you can see at least partly through.
- **One of the screen's own pixels** can be smaller than `1px`. [How big a CSS pixel
  is](units-and-colours.md#how-big-a-css-pixel-is) explains the difference.
- **`currentcolor`** means the element's own [color](text-fonts-and-effects.md#color).

For lengths and colours, see [Units and colours](units-and-colours.md).

---

## border

Draws a border on all four sides, and sets its width, style and colour.

The second and third cards choose their own values. The last one only has a width, so its border is solid, and the same
colour as its text:

<p><img src="../../../images/css/reference/borders-corners-and-outlines/border.webp" alt="Four brown cards. The first has no border. The second has a thin gold border, and the third has a thicker orange-red one. The last has a thin cream border, the same colour as the word Card" width="480"></p>

```css
.card {
    border: 2px solid gold;
}
```

This draws a gold line around the card, `2px` thick. The card stays the same size, so there's `4px` less space across it
and `4px` less space down it for its padding and contents.

**Values**

Write one, two or three of these parts, **in any order**, with spaces between them:

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Width** | sets how thick the border is. You can use any length or percentage from [border-width](#border-width), or `thin` (`1px`), `medium` (`3px`) or `thick` (`5px`) | it's `3px` | `border: thin solid gold` |
| **Style** | says whether there's a border. Use any value from [border-style](#border-style) | it's `solid` | `border: 2px solid` |
| **Colour** | sets the border's colour. Use any value from [border-color](#border-color) | it's `currentcolor` | `border: 2px gold` |

To remove the border, write `border: none` or `border: 0`.

**How it combines:** `border` is a [shorthand](shorthands.md) for `border-width`, `border-style` and `border-color` on
all four sides. **It always sets all three**, even if you leave some of them out.

- **To make one side different,** put that side's property **below** `border`. If it's above, `border` replaces it.
- **The border is part of the element's `width` and `height`.** If the borders and padding are too big to fit, the
  element gets bigger. To add them on top of its `width` and `height` instead, use [box-sizing:
  content-box](size.md#box-sizing).
- **CrystalGUI draws the border in front of the background, but behind the contents.**
- **Where two sides meet, they share the corner.** A straight line from the corner's outer point to its inner one
  divides them. You can see it when the two sides have different colours.
  If one side is thicker, that straight line changes its angle, so it still reaches the inner corner:

  <p><img src="../../../images/css/reference/borders-corners-and-outlines/border-corner.webp" alt="Two cards with an orange-red left border and gold borders on the other sides. A slanted line divides each left corner. When the left border is wider, the line is less steep" width="480"></p>

- **At the moment, a see-through border doesn't show the element's own background.** If the background is only a colour,
  a gradient or a picture, players see whatever is behind the element through the border. If the element has a gradient
  or a picture as well as a `background-color`, they see that colour.
- **You can't use a picture as a border.** Use one as the [background](backgrounds-and-images.md#background), or as an
  [outline](#outline).

**Default:** there's no border, because the width is `auto`, which counts as `0` · **Inherited:** no · **Animates:** the
widths and colours do, but the styles don't. [border-color](#border-color) shows the smoothest way to make a border
appear

**Used in:** [Add borders, round corners and outlines](../styling/add-borders-corners-and-outlines.md)

---

## border-top

<a id="border-right"></a>
<a id="border-bottom"></a>
<a id="border-left"></a>

`border-top`, `border-right`, `border-bottom` and `border-left` each draw a border on one side, and set its width, style
and colour.

The third card has a border on all four sides, then `border-bottom` removes the bottom one:

<p><img src="../../../images/css/reference/borders-corners-and-outlines/border-side.webp" alt="Four cards. The first has a very thin gold line along its top. The second has a thick orange-red line down its right side. The third has gold borders on every side except the bottom. The last has a thick cream line down its left side" width="480"></p>

```css
.card {
    border-left: 6px solid gold;
}
```

This draws a gold strip down the left side of the card, `6px` thick. The other sides don't change.

**Values**

Use the same parts as in [border](#border), in any order. They only change that property's side:

| Property | Example | What the example does |
|---|---|---|
| `border-top` | `border-top: 1px gold` | draws a thin gold line along the top. Its style is `solid`, because the example leaves it out |
| `border-right` | `border-right: thick solid tomato` | draws an orange-red line down the right side, `5px` thick |
| `border-bottom` | `border-bottom: none` | removes the bottom border |
| `border-left` | `border-left: 6px solid currentcolor` | draws a line down the left side, `6px` thick, in the same colour as the element's text |

**How it combines:** each one is a [shorthand](shorthands.md) for that side's width, style and colour. `border-top`
sets `border-top-width`, `border-top-style` and `border-top-color`, for example. **It always sets all three.** If you
leave a part out, the width is `3px`, the style is `solid` and the colour is `currentcolor`.

- **Put it below `border`.** If it's above, `border` replaces it.

**Default:** there's no border, because the width is `auto`, which counts as `0` · **Inherited:** no · **Animates:** the
width and colour do, but the style doesn't. [border-width](#border-width) says how widths change

**Used in:** [Add borders, round corners and outlines](../styling/add-borders-corners-and-outlines.md)

---

## border-width

<a id="border-top-width"></a>
<a id="border-right-width"></a>
<a id="border-bottom-width"></a>
<a id="border-left-width"></a>

Sets how thick the border is. `border-width` sets all four sides. `border-top-width`, `border-right-width`,
`border-bottom-width` and `border-left-width` each set one side.

The first three cards have one value, so all four sides are the same. `1em` is the size of the card's text, and `5%` is
part of its container's width. The others have two, three and four values:

<p><img src="../../../images/css/reference/borders-corners-and-outlines/border-width.webp" alt="Six cards with gold borders. With 1px, it's a thin line on every side. 1em is thicker, and 5% is thick too. With 1px 4px, the sides are thicker than the top and bottom. With three values, the top, sides and bottom are all different. With four, there's no top border, and the right, bottom and left ones get thicker in that order" width="724"></p>

```css
.card {
    border-width: 1px 4px;
    border-color: gold;
}
```

This makes the card's gold border `1px` thick at the top and bottom, and `4px` thick on the left and right.

**Values**

Use one to four of these for `border-width`, or one for a single side. [One to four
values](shorthands.md#one-to-four-values) says which sides each one sets.

| Value | What it does | Try |
|---|---|---|
| A length | sets how thick the border is, in `px` or `em`. A length below `0` counts as `0` | `border-top-width: 4px` |
| A percentage | sets how thick it is, as a percentage of the **width** of the space inside the element's container. This is the same for the top and bottom | `border-width: 2%` |
| `0` or `auto` | there's no border on that side | `border-left-width: 0` |

- **`thin`, `medium` and `thick` don't work here.** They only work in `border`, `outline`, and the properties for one
  side, such as `border-top`.
- **CrystalGUI rounds each length down to a whole number of the screen's own pixels,** which keeps the line sharp. Any
  length above `0` is always at least one of those pixels. Percentages aren't rounded like this.

**How it combines:** `border-width` is a [shorthand](shorthands.md) for the widths of the four sides.

- **A width is enough to draw a border.** The style starts as `solid`, and the colour as `currentcolor`.
- **A width has no effect on a side whose style is `none` or `hidden`.** CrystalGUI uses `0` for it instead.
- **`border` sets the widths too**, so put `border-width`, or a single side's width, below it.

**Default:** `auto`, which counts as `0` · **Inherited:** no · **Animates:** yes. Lengths change in steps,
because each one is rounded to a whole number of the screen's own pixels. Both widths have to use `px` or `em`, or both
have to use `%`. If they don't, the width changes all at once, halfway through

| From | To | What happens |
|---|---|---|
| `0` | `2px` | it changes in only a few steps, so it doesn't look smooth. [Change its colour](#border-color) instead |
| `0` | `10px` | it gets thicker in more steps, so it looks smoother |
| no width set | `10px` | it's `10px` thick straight away, because there's no starting width. Set `border-width: 0` first |
| `2px` | `5%` | it changes all at once, halfway through, because the units are different |

**As a border gets thicker, it takes up more of the element's space, so the contents can move.** In this clip, the word
*Card* starts in the card's top left corner. Each label is the CSS for while the mouse is over the card. A `2px` border
only has a few steps to get there. The thicker one has more, and it pushes the word down and to the right:

<p><img src="../../../images/css/reference/borders-corners-and-outlines/border-width-change.webp" alt="A clip of the mouse moving onto two cards, then away. The first card's border becomes a thin gold line in a few steps. The second card's border grows into a thick one, and pushes the word Card down and to the right. Both disappear when the mouse leaves" width="480"></p>

<details>
<summary>The rest of the CSS in this clip</summary>

Both cards have this CSS:

```css
.card {
    width: 140px;
    height: 80px;
    color: #f4e9d8;
    background: #5c4526;
    border: 0 solid gold;
    transition: border-width 1s;
}
```

</details>

**Used in:** [Add borders, round corners and outlines](../styling/add-borders-corners-and-outlines.md)

---

## border-style

<a id="border-top-style"></a>
<a id="border-right-style"></a>
<a id="border-bottom-style"></a>
<a id="border-left-style"></a>

Says whether there's a border. `border-style` sets all four sides. `border-top-style`, `border-right-style`,
`border-bottom-style` and `border-left-style` each set one side.

The first card has a border on all four sides. In the others, `none` removes it from every side, then from the top and
bottom, then from the right and bottom:

<p><img src="../../../images/css/reference/borders-corners-and-outlines/border-style.webp" alt="Four cards with thick gold borders. With solid, all four sides have one. With none, there's no border. With none solid, only the left and right sides have one. With solid none none solid, only the top and left sides do" width="480"></p>

```css
.card {
    border: 2px solid gold;
    border-style: none solid;
}
```

This removes the top and bottom borders, and keeps the ones on the left and right.

**Values**

Use one to four of these for `border-style`, or one for a single side. [One to four
values](shorthands.md#one-to-four-values) says which sides each one sets.

| Value | What it does | Try |
|---|---|---|
| `none`, `hidden` | remove the border, so it doesn't take up any space either. Both do the same | `border-top-style: none` |
| `solid` | draws one unbroken line | `border-style: solid` |
| `dotted`, `dashed`, `double`, `groove`, `ridge`, `inset`, `outset` | **at the moment, these all look the same as `solid`** | `border-style: dashed` |

**How it combines:** `border-style` is a [shorthand](shorthands.md) for the styles of the four sides.

- **A style doesn't give a border its width.** Set a width too, or there's nothing to see.
- **`border` sets the style too**, so put `border-style`, or a single side's style, below it.

**Default:** `solid` · **Inherited:** no · **Animates:** no

**Used in:** [Add borders, round corners and outlines](../styling/add-borders-corners-and-outlines.md)

---

## border-color

<a id="border-top-color"></a>
<a id="border-right-color"></a>
<a id="border-bottom-color"></a>
<a id="border-left-color"></a>

Sets the border's colour. `border-color` sets all four sides. `border-top-color`, `border-right-color`,
`border-bottom-color` and `border-left-color` each set one side.

`currentcolor` is the colour of the word *Card*. One colour changes every side. Two change the top and bottom, then the
left and right. Four change the top, right, bottom and left:

<p><img src="../../../images/css/reference/borders-corners-and-outlines/border-color.webp" alt="Four cards with thick borders. The first is cream, like its text. The second is gold. The third is gold at the top and bottom, and orange-red on the sides. The last has gold at the top, orange-red on the right, light blue at the bottom and light purple on the left" width="480"></p>

```css
.card {
    border: 2px solid gold;
    border-color: gold tomato;
}
```

This makes the top and bottom borders gold, and the left and right ones orange-red.

**Values**

Use one to four of these for `border-color`, or one for a single side. [One to four
values](shorthands.md#one-to-four-values) says which sides each one sets.

| Value | What it does | Try |
|---|---|---|
| A colour | colours the border. You can't use a whole number as a colour here | `border-left-color: #d9a93f` |
| `currentcolor` | uses the element's own `color`, even if the element inherited it | `border-color: currentcolor` |
| `transparent` | makes the border invisible. **It still takes up space** | `border-color: transparent` |

**How it combines:** `border-color` is a [shorthand](shorthands.md) for the colours of the four sides.

- **A colour doesn't give a border its width.** Set a width too, or there's nothing to see.
- **`border` sets the colour too**, so put `border-color`, or a single side's colour, below it.
- **To make a border appear smoothly,** start with a colour that hides it, then change that colour. The border takes up
  its space the whole time, so the contents don't move. Here, the border starts in the card's background colour. It
  gradually turns gold when players point at the card:

  ```css
  .card {
      background: #2b2118;
      border: 2px solid #2b2118;
      transition: border-color 0.2s;
  }

  .card:hover {
      border-color: gold;
  }
  ```

  If the element has no background, start with `transparent` instead. **At the moment, `transparent` can leave a gap
  around a background,** because the background doesn't always show through the border. The [border](#border) entry
  says when.

This clip shows that way of making a border appear. Each border starts brown, like the card, then turns gold. It's
already there, so the word *Card* doesn't move. The transition is longer than the one above, so it's easier to see:

<p><img src="../../../images/css/reference/borders-corners-and-outlines/border-color-change.webp" alt="A clip of the mouse moving onto two brown cards, then away. With no transition, the first card's border turns gold straight away. With transition: border-color 1s, the second card's border gradually turns gold, then fades back to brown" width="480"></p>

<details>
<summary>The rest of the CSS in this clip</summary>

Both cards have this CSS, as well as the CSS in the label:

```css
.card {
    width: 140px;
    height: 80px;
    align-items: center;
    justify-content: center;
    color: #f4e9d8;
    background: #5c4526;
    border: 4px solid #5c4526;
}

.card:hover {
    border-color: gold;
}
```

</details>

**Default:** `currentcolor` · **Inherited:** no, but `currentcolor` can use a `color` that the element inherited ·
**Animates:** yes

**Used in:** [Add borders, round corners and outlines](../styling/add-borders-corners-and-outlines.md)

---

## border-radius

Rounds all four corners of an element's background and border.

`20%` is part of the card's width and part of its height, so the curves are wider than they are tall. `50%` makes an
oval:

<p><img src="../../../images/css/reference/borders-corners-and-outlines/border-radius.webp" alt="Four brown cards. With 0, the corners are square. With 12px, they're a little round. With 20%, they're rounder, and wider than they are tall. With 50%, the whole card is an oval" width="480"></p>

```css
.card {
    border-radius: 12px;
}
```

This rounds every corner. Each corner's curve goes `12px` across, and `12px` up or down. Without a background or a
border, there's nothing to see.

**Values**

Use one to four of these. They start at the top left corner, and go clockwise. [One to four
values](shorthands.md#one-to-four-values) says which corners each one sets.

With two values, the first one is for the top left and bottom right corners, and the second is for the other two. With
three, the second one is for the top right **and** bottom left:

<p><img src="../../../images/css/reference/borders-corners-and-outlines/border-radius-corners.webp" alt="Three cards. With 30px 0, the top left and bottom right corners are round. With 30px 10px 0, the top left corner is very round, the top right and bottom left ones are a little round, and the bottom right one is square. With four values, the corners get rounder going clockwise from a square top left corner" width="724"></p>

| Value | What it does | Try |
|---|---|---|
| A length | sets how far the curve goes, in `px`. It goes the same distance across as it does up or down. `0` makes a square corner | `border-radius: 12px` |
| A percentage | goes across by a percentage of the element's own width, and up or down by a percentage of its own height | `border-radius: 20%` |

You can't use `em` here.

**To make curves wider than they are tall, or taller than they are wide, put a `/` between two sets of values.** The
ones before it say how far each curve goes across. The ones after it say how far each curve goes up or down. Each set
can have one to four values:

| Example | What it does |
|---|---|
| `border-radius: 40px / 12px` | makes every curve go `40px` across and `12px` up or down, so they're wide |
| `border-radius: 12px / 40px` | makes every curve go `12px` across and `40px` up or down, so they're tall |
| `border-radius: 40px 0 / 12px 0` | makes wide curves in the top left and bottom right corners, and keeps the other two square |
| `border-radius: 50%` | makes an oval. If the element's width and height are the same, it's a circle |

Here are the first three. The last card's corners are too big to fit, so CrystalGUI makes them smaller until each end is
half a circle:

<p><img src="../../../images/css/reference/borders-corners-and-outlines/border-radius-curves.webp" alt="Four cards. The first has wide, shallow curves. The second has narrow, tall curves. The third has wide curves in only its top left and bottom right corners. The last has completely round left and right ends" width="480"></p>

**How it combines:** `border-radius` is a [shorthand](shorthands.md) for the four corners, such as
[border-top-left-radius](#border-top-left-radius). **To make one corner different, put its property below
`border-radius`.**

- **If the curves are too big to fit, CrystalGUI scales them all down together,** so each one keeps its shape. If an
  element is wider than it is tall, `border-radius: 999px` makes its left and right ends round.
- **The border's inner corners are round too,** but their curves are smaller. Each one is smaller by the border's
  thickness. If the border is as thick as the curve, or thicker, the inner corner is square.
  In each of these, the outer curve is `20px`. The last border is `20px` thick too, so its inner corners are square:

  <p><img src="../../../images/css/reference/borders-corners-and-outlines/border-radius-border.webp" alt="Three cards with round outer corners and gold borders. As the border gets thicker, its inner corners get less round. The thickest one's inner corners are square" width="724"></p>

- **Text and elements inside the element can still stick out past its round corners.** To cut them off, use [overflow:
  hidden](scrolling-and-resizing.md#overflow). They're cut off along the border's inner corners. The element's own
  background colours, gradients and pictures always follow its round corners.
  The cottage is an element inside the card, so only `overflow: hidden` cuts off its corners:

  <p><img src="../../../images/css/reference/borders-corners-and-outlines/border-radius-overflow.webp" alt="Two cards with a picture of a cottage inside. With overflow: visible, the cottage has square corners. With overflow: hidden, its corners are round too" width="480"></p>

- **Players can't point at or click the element outside its round corners.** They can still click an element inside it
  that sticks out there, unless `overflow` cuts that element off.
- **An [outline](#outline) follows round corners,** unless it's a picture or a gradient. The element's own
  [backdrop-filter](filters-and-effects.md#backdrop-filter) follows them too, except on an open page that fills its
  window.

**Default:** `0` · **Inherited:** no · **Animates:** yes. A curve changes smoothly if both values use `px`, or both use
`%`. If they don't, it changes all at once, halfway through

In this clip, both cards start with `border-radius: 0%`. Each label is the CSS for while the mouse is over the card.
`0%` to `50%` is smooth, but `0%` to `40px` isn't, because the units are different:

<p><img src="../../../images/css/reference/borders-corners-and-outlines/border-radius-change.webp" alt="A clip of the mouse moving onto two brown cards with square corners, then away. The first card smoothly becomes an oval, then goes back. The second card's corners suddenly become round halfway through the change, and suddenly become square again after the mouse leaves" width="480"></p>

<details>
<summary>The rest of the CSS in this clip</summary>

Both cards have this CSS:

```css
.card {
    width: 140px;
    height: 80px;
    align-items: center;
    justify-content: center;
    color: #f4e9d8;
    background: #5c4526;
    border-radius: 0%;
    transition: border-radius 1s;
}
```

</details>

**Used in:** [Add borders, round corners and outlines](../styling/add-borders-corners-and-outlines.md)

---

## border-top-left-radius

<a id="border-top-right-radius"></a>
<a id="border-bottom-right-radius"></a>
<a id="border-bottom-left-radius"></a>

`border-top-left-radius`, `border-top-right-radius`, `border-bottom-right-radius` and `border-bottom-left-radius` each
round one corner.

The second and third cards have two values, so their curves go further in one direction. The last one has `20px`
corners, then makes the bottom left one square:

<p><img src="../../../images/css/reference/borders-corners-and-outlines/border-top-left-radius.webp" alt="Four brown cards. The first only has a round top left corner. The second has a wide curve in its top right corner. The third has a tall curve in its bottom right corner. The last has three round corners, and a square bottom left one" width="480"></p>

```css
.card {
    border-radius: 12px;
    border-bottom-right-radius: 0;
}
```

This rounds three of the card's corners, and keeps the bottom right one square.

**Values**

Use one or two lengths or percentages. They work in the same way as in [border-radius](#border-radius), but **with a
space between them, not a `/`**:

| Value | What it does | Try |
|---|---|---|
| The first value | sets how far the curve goes across | `border-top-left-radius: 20px` |
| The second value (optional) | sets how far it goes up or down. If you leave it out, it's the same as the first value | `border-top-left-radius: 20px 8px` |

**How it combines:** each one is a [shorthand](shorthands.md) that always sets both directions for its corner. You can't
set only one direction, because CrystalGUI's names for them, such as `border-top-left-radius-x`, don't work in CSS.

- **Put it below `border-radius`.** If it's above, `border-radius` replaces it.

**Default:** `0` · **Inherited:** no · **Animates:** yes, in the same way as [border-radius](#border-radius)

**Used in:** [Add borders, round corners and outlines](../styling/add-borders-corners-and-outlines.md)

---

## outline

Draws a line around an element's edges, without taking up any of its space, or uses a picture or gradient as the
outline.

Without your own [outline-offset](#outline-offset), a `2px` outline is just inside the card's edges, and a thicker
one goes past them too. The last card only has a width, so its outline is the same colour as its text:

<p><img src="../../../images/css/reference/borders-corners-and-outlines/outline.webp" alt="Four brown cards. The first has no outline. The second has a thin gold outline just inside its edges. The third has a thicker orange-red outline that also goes outside them. The last has a thin cream outline, the same colour as its text" width="480"></p>

```css
button:focus-visible {
    outline: 2px solid gold;
    outline-offset: 2px;
}
```

The element with **focus** gets the player's key presses. When a button has focus and players need to see that, such as
after they reach it with **Tab**, this draws a gold line around it, `2px` thick. There's a `2px` gap between the line
and the button. Nothing moves when the line appears.

**Values**

Write one, two or three of these parts, **in any order**, with spaces between them:

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Width** | sets how thick the outline is. You can use any value from [outline-width](#outline-width), or `thin` (`1px`), `medium` (`3px`) or `thick` (`5px`) | it's `3px` | `outline: thin solid gold` |
| **Style** | says whether there's an outline. Use any value from [outline-style](#outline-style) | it's `solid` | `outline: 2px solid` |
| **Colour** | sets the outline's colour. Use any value from [outline-color](#outline-color) | it's `currentcolor` | `outline: 2px gold` |

To remove the outline, write `outline: none` or `outline: 0`.

**You can use one picture or gradient instead of those three parts.** The first row below uses `frame.png`, a picture
16 pixels wide and 16 tall. Here it is, eight times as big, with its pixels counted along the edges. Its corners are red
squares, 4 pixels across. Its sides are gold strips, and its middle is see-through, so you see the dark background
there:

<p><img src="../../../images/css/reference/borders-corners-and-outlines/frame-png.webp" alt="frame.png enlarged, with its pixels numbered 0, 4, 12 and 16 along the top and left. It has a red square in each corner, gold strips along its sides and an empty middle. White lines cross it 4 pixels in from each edge, along the inner sides of the red corners" width="196"></p>

| Value | What it does | Try |
|---|---|---|
| A picture of a frame | uses your own picture with [sprite()](backgrounds-and-images.md#sprite). After the path come two parts in quotes. `"0 0 16 16"` is the area to use, written `"x y width height"`, so here it's all of `frame.png`. `"4 4 4 4"` is the sides, written `"left top right bottom"`: each one is how many pixels in from that edge the white line goes. The four corners keep their size, the sides stretch along the element's edges, and the middle stretches to fill it | `outline: sprite("mymod:textures/gui/frame.png", "0 0 16 16", "4 4 4 4")` |
| A ready-made picture | uses a picture that already has a name. This thin white frame comes with Ore, CrystalGUI's Minecraft look. You can use it without Ore's stylesheet | `outline: asset("crystalgui:ore", "focus-ring")` |
| A gradient | blends from one colour into another. Here, the middle is see-through, and it blends into gold at the corners | `outline: radial-gradient(transparent 60%, gold)` |

**A picture or gradient covers the whole element, in front of its contents.** It doesn't only go around the edges, so
use one with a see-through middle. Otherwise, it hides the contents. It doesn't use the outline's width, style or
colour, and it doesn't follow the element's round corners.
[background-image](backgrounds-and-images.md#background-image) explains every kind of picture and gradient in full.

Here's one of each. With `outline-offset: 0`, they cover the whole card. The frame's red corners stay the same size,
and its gold sides stretch to fit:

<p><img src="../../../images/css/reference/borders-corners-and-outlines/outline-picture.webp" alt="Three brown cards with the word Card. The first has a gold frame with a small red square in each corner. The second has a thin white frame. The third is brown in the middle, and gets more and more gold towards its corners" width="548"></p>

**How it combines:** `outline` is a [shorthand](shorthands.md) that always sets the picture, width, style and colour. A
width, style or colour removes the picture. A picture sets the other three back to their default values. It doesn't
change [outline-offset](#outline-offset).

- **Without your own [outline-offset](#outline-offset), a `2px` outline is just inside the element's edges.** That's
  because the built-in styles give every element `outline-offset: -2px`. A thicker outline goes past the edges too. To
  draw the whole outline outside the element, set `outline-offset` to `0` or more.
- **The built-in styles draw an outline when players reach most elements with Tab.** If you remove it, show players
  which element they've reached in another way. [Every
  element](../core/03-change-the-built-in-styles.md#every-element) says which elements don't have it.
- **CrystalGUI draws the outline last,** in front of the element's background, contents and
  [overlay](overlays-masks-and-clipping.md#overlay). An element that's drawn later, such as the next one in a row, can
  still cover it.
- **The element's own `overflow` doesn't cut off its outline,** but a container's can.
- **[opacity](filters-and-effects.md#opacity) and [filter](filters-and-effects.md#filter) change the outline too.**
- **If the element has [clip-path](overlays-masks-and-clipping.md#clip-path),** the outline goes around the area that
  `clip-path` shows. A picture or gradient doesn't. It still fills the element's whole area, and `clip-path` can cut it
  off.
- **The outline isn't part of the element's size.** Clicking it outside the element's edges doesn't click the element.

**Default:** there's no outline, because the width is `0` and there's no picture · **Inherited:** no · **Animates:** the
width and colour do, but the style doesn't. A picture fades into another picture, and so does a gradient. If both
gradients have the same shape, their colours change smoothly instead

**Used in:** [Add borders, round corners and outlines](../styling/add-borders-corners-and-outlines.md)

---

## outline-width

Sets how thick the outline is, on all four sides.

`5%` is part of the card's own width:

<p><img src="../../../images/css/reference/borders-corners-and-outlines/outline-width.webp" alt="Three cards with gold outlines. With 1px, it's very thin. With 3px, it's thicker. With 5%, it's thicker still, and goes outside the card's edges" width="724"></p>

```css
.card {
    outline-width: 3px;
    outline-color: gold;
}
```

This draws a gold line, `3px` thick. You can't choose a different width for each side.

**Values**

| Value | What it does | Try |
|---|---|---|
| A length | sets how thick the outline is, in `px`. A length below `0` counts as `0` | `outline-width: 3px` |
| A percentage | sets how thick it is, as a percentage of the element's own **width** | `outline-width: 2%` |
| `0` | there's no outline | `outline-width: 0` |

- **You can't use `em`,** or `thin`, `medium` or `thick`. To use one of those three words, put it in `outline` instead.
- **CrystalGUI rounds the width down to a whole number of the screen's own pixels,** even if it's a percentage. Any
  width above `0` is always at least one of those pixels.

**How it combines:** a width is enough to draw an outline. The style starts as `solid`, and the colour as
`currentcolor`.

- **It has no effect if [outline-style](#outline-style) is `none`,** or if the outline is a picture or a gradient.
- **`outline` sets the width too**, so put `outline-width` below it.

**Default:** `0` · **Inherited:** no · **Animates:** yes, if both widths use `px`, or both use `%`. It changes in steps,
because the width is rounded. If the units are different, it changes all at once, halfway through

**Used in:** [Add borders, round corners and outlines](../styling/add-borders-corners-and-outlines.md)

---

## outline-style

Says whether there's an outline.

`none` removes the outline:

<p><img src="../../../images/css/reference/borders-corners-and-outlines/outline-style.webp" alt="Two cards. With solid, there's a gold outline around the first one. With none, the second one doesn't have an outline" width="480"></p>

```css
.card {
    outline: 2px solid gold;
}

.card:disabled {
    outline-style: none;
}
```

This removes the card's gold outline while the card is disabled.

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | removes the outline. It doesn't remove a picture or a gradient, so use `outline: none` for those | `outline-style: none` |
| `solid` | draws one unbroken line | `outline-style: solid` |
| `auto`, `dotted`, `dashed`, `double`, `groove`, `ridge`, `inset`, `outset` | **at the moment, these all look the same as `solid`** | `outline-style: dashed` |

You can't use `hidden` here, even though `border-style` accepts it.

**How it combines:** a style doesn't give an outline its width. Set a width too, or there's nothing to see.

- **`outline` sets the style too**, so put `outline-style` below it.

**Default:** `solid` · **Inherited:** no · **Animates:** no

**Used in:** [Add borders, round corners and outlines](../styling/add-borders-corners-and-outlines.md)

---

## outline-color

Sets the outline's colour.

`currentcolor` is the colour of the word *Card*:

<p><img src="../../../images/css/reference/borders-corners-and-outlines/outline-color.webp" alt="Three cards with outlines. The first is cream, like the word Card. The second is gold, and the third is orange-red" width="724"></p>

```css
.card {
    outline: 2px solid gold;
    transition: outline-color 0.2s;
}

.card:hover {
    outline-color: tomato;
}
```

When players point at the card, its gold outline gradually turns orange-red.

**Values**

| Value | What it does | Try |
|---|---|---|
| A colour | colours the outline. You can't use a whole number as a colour here | `outline-color: #d9a93f` |
| `currentcolor` | uses the element's own `color`, even if the element inherited it | `outline-color: currentcolor` |
| `transparent` | makes the outline invisible | `outline-color: transparent` |

**How it combines:** a colour doesn't give an outline its width. Set a width too, or there's nothing to see.

- **It doesn't change a picture or a gradient.**
- **`outline` sets the colour too**, so put `outline-color` below it.

**Default:** `currentcolor` · **Inherited:** no, but `currentcolor` can use a `color` that the element inherited ·
**Animates:** yes

**Used in:** [Add borders, round corners and outlines](../styling/add-borders-corners-and-outlines.md)

---

## outline-offset

Moves the outline away from the element's edges, or inside them.

`-2px` puts this `2px` outline just inside the edges. `0` puts it just outside. `10%` is part of the card's width on the
left and right, and part of its height on the top and bottom. The last card has one value for the top and bottom, and
another for the sides:

<p><img src="../../../images/css/reference/borders-corners-and-outlines/outline-offset.webp" alt="Six cards with thin gold outlines. With -2px, it's just inside the card's edges, and with 0, it's just outside them. With 4px, there's a small gap. With -12px, it's well inside the card. With 10%, the gaps on the sides are bigger than the ones above and below. With 4px 20px, there are small gaps above and below, and big ones on the sides" width="724"></p>

```css
.card {
    outline: 2px solid gold;
    outline-offset: 4px;
}
```

This leaves a `4px` gap between the card and its gold outline.

**Values**

Use one to four of these. [One to four values](shorthands.md#one-to-four-values) says which sides each one sets.

| Value | What it does | Try |
|---|---|---|
| A length | sets the gap between the element and its outline, in `px`. With `0`, the outline touches the outside of the element's edges. A negative length moves the outline inwards | `outline-offset: 4px` |
| A percentage | sets the gap as a percentage of the element's own size. For the left and right, that's its width. For the top and bottom, it's its height | `outline-offset: 5%` |

- **You can't use `em` here.**
- **To put the outline exactly inside the edges,** use its width as a negative offset. For example, use
  `outline-offset: -2px` for a `2px` outline. Any further in leaves a gap between the outline and the edges.
- **CrystalGUI rounds each offset towards `0`, to a whole number of the screen's own pixels.** Any offset except `0` is
  always at least one of those pixels, outwards or inwards.

**How it combines:** `outline-offset` is a [shorthand](shorthands.md) that always sets all four sides. You can't set
only one side, because CrystalGUI's names for them, such as `outline-offset-top`, don't work in CSS.

- **It's not part of `outline`.** It doesn't change if you set `outline`, wherever you write that line.
- **The outline's round corners get bigger or smaller with the gap.** A square corner always stays square.
  The last two cards have the same `12px` corners, but the outline with the gap has bigger ones:

  <p><img src="../../../images/css/reference/borders-corners-and-outlines/outline-offset-corners.webp" alt="Three cards with gold outlines. The first card and its outline both have square corners, even with a gap. The second has round corners, and its outline follows them closely. The third has the same round corners, but its outline is further away, and its corners are rounder" width="724"></p>

- **For a picture or gradient,** the offset makes its area bigger or smaller than the element.

**Default:** `0`, but the built-in styles give every element `-2px` · **Inherited:** no · **Animates:** yes, if both
values for that side use `px`, or both use `%`. The offset changes in steps, because it's rounded. If the units are
different, it changes all at once, halfway through

This clip shows the three parts of an outline that can change gradually. Each label is the CSS for while the mouse is
over the card. The width and offset change in small steps:

<p><img src="../../../images/css/reference/borders-corners-and-outlines/outline-change.webp" alt="A clip of the mouse moving onto three cards with thin gold outlines, then away. The first outline gradually turns orange-red. The second gets thicker. The third moves away from its card. They all go back when the mouse leaves" width="724"></p>

<details>
<summary>The rest of the CSS in this clip</summary>

All three cards have this CSS:

```css
.card {
    width: 140px;
    height: 80px;
    align-items: center;
    justify-content: center;
    color: #f4e9d8;
    background: #5c4526;
    outline: 2px solid gold;
    outline-offset: 2px;
    transition: outline 1s, outline-offset 1s;
}
```

</details>

**Used in:** [Add borders, round corners and outlines](../styling/add-borders-corners-and-outlines.md)

---

## stroke

Sets the colour of the lines that a `SceneMarker` draws in a 3D view. To draw lines around text, use
[text-stroke](text-fonts-and-effects.md#text-stroke) instead.

Here, a marker draws lines around a block at the top of a tower. The last marker has its own `color`, and
`currentcolor` uses it:

<p><img src="../../../images/css/reference/borders-corners-and-outlines/stroke.webp" alt="A small stone tower, three times, with lines drawn along the edges of one of its top blocks. The lines are gold, then orange-red, then light blue" width="724"></p>

```css
scenemarker {
    stroke: gold;
}

scenemarker:occluded {
    stroke: tomato;
}
```

A [SceneView](element-types.md#minecraft-items-blocks-and-entities) is an element that shows a 3D view of blocks and
other objects. A `SceneMarker` goes inside it, and marks a place there. It can draw lines around a block or an area, or
one line between two points. These rules make its lines gold, or orange-red while the marker is behind a block. The
built-in styles also make the marker see-through while it's behind a block.

**Values**

| Value | What it does | Try |
|---|---|---|
| A colour | colours the lines | `stroke: gold` |
| `currentcolor` | uses the marker's own `color`, even if the marker inherited it | `stroke: currentcolor` |

You can't use `none`. To hide the lines, use `stroke: transparent`.

**How it combines:** the marker's [opacity](filters-and-effects.md#opacity) makes its lines see-through too.

- **A marker for a single point doesn't have any lines,** so `stroke` doesn't change it.
- **Only a `SceneMarker` uses `stroke`.** It has no effect on other elements, but they can still pass it down to a
  marker inside them.
- **The built-in styles set it on every marker,** so to change it, choose the markers themselves. They make a marker's
  lines white, or orange while players point at it. A theme can change these colours by setting the variables
  `--scene-marker` and `--scene-marker-hover`. None of CrystalGUI's own themes set them.

**Default:** `currentcolor` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

## stroke-width

Sets how thick a `SceneMarker`'s lines are in a 3D view.

All three use the same gold. `1.5px` is the built-in width:

<p><img src="../../../images/css/reference/borders-corners-and-outlines/stroke-width.webp" alt="The same tower three times, with gold lines around one of its top blocks. The lines get thicker from 1.5px to 3px, then 6px" width="724"></p>

```css
scenemarker {
    stroke-width: 3px;
}
```

This makes a marker's lines `3px` thick. They stay that thick, however far away the marked place is.

**Values**

| Value | What it does | Try |
|---|---|---|
| A length | sets how thick the lines are, in `px`. With `0` or less, there aren't any lines | `stroke-width: 3px` |

You can't use `em`. A percentage always counts as `0`, so there aren't any lines.

**How it combines:** only a `SceneMarker` uses `stroke-width`. It has no effect on other elements, but they can still
pass it down to a marker inside them.

- **The built-in styles set it to `1.5px` on every marker,** so to change it, choose the markers themselves.

**Default:** `1px` · **Inherited:** yes · **Animates:** yes, if both widths use `px`

**Used in:** no guides at the moment
