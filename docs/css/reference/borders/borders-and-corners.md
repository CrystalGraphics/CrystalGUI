---
title: Borders and round corners
description: Every value for borders, round and shaped corners, and the lines that markers draw in a 3D view.
sidebar_position: 1
kind: reference
---

# Borders and round corners

<!-- remake: python tools/studio/studio.py take css/reference/borders/borders-and-corners -->

These properties draw lines around elements, and round their corners, so players can see where an element begins and
ends. There are two kinds of line, and an element can have both:

- **A border** goes along the inside of an element's edges. It takes up some of the element's own space, so a thicker
  border leaves less room for the **contents**, which are the element's text, or the elements inside it.
- **An outline** is a line around an element's edges, like a frame around a picture. It isn't part of the element, so
  it doesn't take up any of its space, and nothing moves when it appears. [outline-offset](outlines.md#outline-offset) chooses
  where the outline starts, and a thicker outline reaches further out from there. **CrystalGUI's default CSS rules,
  called built-in styles, start every outline `2px` inside the element's edges,** so a `2px` outline fits just inside
  them. With `outline-offset: 0`, it goes just outside them, as in the picture below. Outlines are good for showing
  which element the player has reached with the keyboard.

Each of these cards has a picture of a cottage inside it, which fills the space that's left. The first card has no
lines. **The border takes up space, so the picture gets smaller. The outline doesn't, so the picture stays the same
size:**

<p><img src="../../../../images/css/reference/borders/borders-and-corners/border-or-outline.webp" alt="Three cards with a picture of a cottage. The first has no lines. The second has a thick gold border, and its picture is smaller. The third has a thick gold outline around it, and its picture is the same size as the first one's" width="724"></p>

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
element into a [pill](#make-a-pill), an oval or a circle. Here's the same card with a `2px` gold border, first with
square corners, then round ones, then as an oval and as a pill. `overflow: hidden` cuts the cottage along the curve too:

<p><img src="../../../../images/css/reference/borders/borders-and-corners/round-corners.webp" alt="Four cards with a picture of a cottage and a thin gold border. The first has square corners. The second has round corners, and the cottage is round there too. The third is an oval, with the cottage cut into an oval. The fourth is a pill, with half circles at its left and right ends" width="724"></p>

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
| [stroke](#stroke) | sets the colour of a marker's lines in a 3D view |
| [stroke-width](#stroke-width) | sets how thick those lines are |

For shadows and glows round an element, see [Box shadows](box-shadow.md). To draw a border with a picture or a gradient, see
[Border images](border-images.md).

In the examples, `.card` is an element with other elements inside it. Its **padding** is the space between its border
and its contents.

- **Solid** has two meanings. In a border or outline, `solid` is one unbroken line. A solid **colour** is one you can't
  see through at all. A **see-through** colour is one you can see at least partly through.
- **One of the screen's own pixels** can be smaller than `1px`. [How big a CSS pixel
  is](../values/units.md#how-big-a-css-pixel-is) explains the difference.
- **`currentcolor`** means the element's own [color](../text/effects.md#color).

For lengths and colours, see [Units](../values/units.md) and [Colours](../values/colours.md).

---

## border

Draws a border on all four sides, and sets its width, style and colour.

The second and third cards choose their own values. The last one only has a width, so its border is solid, and the same
colour as its text:

<p><img src="../../../../images/css/reference/borders/borders-and-corners/border.webp" alt="Four brown cards. The first has no border. The second has a thin gold border, and the third has a thicker orange-red one. The last has a thin cream border, the same colour as the word Card" width="480"></p>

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
| **Style** | says whether there's a border. Use any value from [border-style](#border-style) | there's no border, because it's `none` | `border: 2px solid` |
| **Colour** | sets the border's colour. Use any value from [border-color](#border-color) | it's `currentcolor` | `border: 2px solid gold` |

**Always write a style, such as `solid`.** Without one, there's no border, however wide you make it.

To remove the border, write `border: none` or `border: 0`.

**How it combines:** `border` is a [shorthand](../shorthands.md) for [border-width](#border-width), [border-style](#border-style) and [border-color](#border-color) on
all four sides. **It always sets all three**, even if you leave some of them out.

- **To make one side different,** put that side's property **below** `border`. If it's above, `border` replaces it.
- **The border is part of the element's [width](../layout/size.md#width) and [height](../layout/size.md#height).** If the borders and padding are too big to fit, the
  element gets bigger. To add them on top of its `width` and `height` instead, use [box-sizing:
  content-box](../layout/size.md#box-sizing).
- **CrystalGUI draws the border in front of the background, but behind the contents.**
- **Where two sides meet, they share the corner.** A straight line from the corner's outer point to its inner one
  divides them. You can see it when the two sides have different colours.
  If one side is thicker, that straight line changes its angle, so it still reaches the inner corner:

  <p><img src="../../../../images/css/reference/borders/borders-and-corners/border-corner.webp" alt="Two cards with an orange-red left border and gold borders on the other sides. A slanted line divides each left corner. When the left border is wider, the line is less steep" width="480"></p>

- **A see-through border shows the element's own background through it,** because the background goes under the border.
- **You can't use a picture as a border.** Use one as the [background](../images/backgrounds.md#background), or as an
  [outline](outlines.md#outline).

**Default:** there's no border, because the width is `auto`, which counts as `0` · **Inherited:** no · **Animates:** the
widths and colours do, but the styles don't. [border-color](#border-color) shows the smoothest way to make a border
appear

**Used in:** [Add borders, round corners and outlines](../../styling/add-borders-corners-and-outlines.md)

---

## border-top

<a id="border-right"></a>
<a id="border-bottom"></a>
<a id="border-left"></a>

`border-top`, [border-right](#border-right), [border-bottom](#border-bottom) and [border-left](#border-left) each draw a border on one side, and set its width, style
and colour.

The third card has a border on all four sides, then [border-bottom](#border-bottom) removes the bottom one:

<p><img src="../../../../images/css/reference/borders/borders-and-corners/border-side.webp" alt="Four cards. The first has a very thin gold line along its top. The second has a thick orange-red line down its right side. The third has gold borders on every side except the bottom. The last has a thick cream line down its left side" width="480"></p>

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
| `border-top` | `border-top: 1px solid gold` | draws a thin gold line along the top |
| [border-right](#border-right) | `border-right: thick solid tomato` | draws an orange-red line down the right side, `5px` thick |
| [border-bottom](#border-bottom) | `border-bottom: none` | removes the bottom border |
| [border-left](#border-left) | `border-left: 6px solid currentcolor` | draws a line down the left side, `6px` thick, in the same colour as the element's text |

**How it combines:** each one is a [shorthand](../shorthands.md) for that side's width, style and colour. `border-top`
sets [border-top-width](#border-width), [border-top-style](#border-style) and [border-top-color](#border-color), for example. **It always sets all three.** If you
leave a part out, the width is `3px`, the style is `none`, so nothing shows, and the colour is `currentcolor`.

- **Put it below [border](#border).** If it's above, `border` replaces it.

**Default:** there's no border, because the width is `auto`, which counts as `0` · **Inherited:** no · **Animates:** the
width and colour do, but the style doesn't. [border-width](#border-width) says how widths change

**Used in:** [Add borders, round corners and outlines](../../styling/add-borders-corners-and-outlines.md)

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

<p><img src="../../../../images/css/reference/borders/borders-and-corners/border-width.webp" alt="Six cards with gold borders. With 1px, it's a thin line on every side. 1em is thicker, and 5% is thick too. With 1px 4px, the sides are thicker than the top and bottom. With three values, the top, sides and bottom are all different. With four, there's no top border, and the right, bottom and left ones get thicker in that order" width="724"></p>

```css
.card {
    border-width: 1px 4px;
    border-style: solid;
    border-color: gold;
}
```

This makes the card's gold border `1px` thick at the top and bottom, and `4px` thick on the left and right.

**Values**

Use one to four of these for `border-width`, or one for a single side. [One to four
values](../shorthands.md#one-to-four-values) says which sides each one sets.

| Value | What it does | Try |
|---|---|---|
| A length | sets how thick the border is, in `px` or `em`. CrystalGUI skips a length below `0` | `border-top-width: 4px` |
| A percentage | sets how thick it is, as a percentage of the **width** of the space inside the element's container. This is the same for the top and bottom | `border-width: 2%` |
| `thin`, `medium`, `thick` | `1px`, `3px` or `5px` | `border-width: thick` |
| `0` | there's no border on that side | `border-left-width: 0` |

- **A width only shows on a side with a [style](#border-style).**
- **CrystalGUI rounds each length down to a whole number of the screen's own pixels,** which keeps the line sharp. Any
  length above `0` is always at least one of those pixels. Percentages aren't rounded like this.

**How it combines:** `border-width` is a [shorthand](../shorthands.md) for the widths of the four sides.

- **A width is enough to draw a border.** The style starts as `solid`, and the colour as `currentcolor`.
- **A width has no effect on a side whose style is `none` or `hidden`.** CrystalGUI uses `0` for it instead.
- **[border](#border) sets the widths too**, so put `border-width`, or a single side's width, below it.

**Default:** `3px`, on a side with a [style](#border-style). A side with no style has no width · **Inherited:** no · **Animates:** yes. Lengths change in steps,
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

<p><img src="../../../../images/css/reference/borders/borders-and-corners/border-width-change.webp" alt="A clip of the mouse moving onto two cards, then away. The first card's border becomes a thin gold line in a few steps. The second card's border grows into a thick one, and pushes the word Card down and to the right. Both disappear when the mouse leaves" width="480"></p>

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

**Used in:** [Add borders, round corners and outlines](../../styling/add-borders-corners-and-outlines.md)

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

<p><img src="../../../../images/css/reference/borders/borders-and-corners/border-style.webp" alt="Four cards with thick gold borders. With solid, all four sides have one. With none, there's no border. With none solid, only the left and right sides have one. With solid none none solid, only the top and left sides do" width="480"></p>

```css
.card {
    border: 2px solid gold;
    border-style: none solid;
}
```

This removes the top and bottom borders, and keeps the ones on the left and right.

**Values**

Use one to four of these for `border-style`, or one for a single side. [One to four
values](../shorthands.md#one-to-four-values) says which sides each one sets.

| Value | What it does | Try |
|---|---|---|
| `none`, `hidden` | remove the border, so it doesn't take up any space either. Both do the same | `border-top-style: none` |
| `solid` | draws one unbroken line | `border-style: solid` |
| `inset` | darkens the top and left sides, so the element looks pressed in | `border-style: inset` |
| `outset` | darkens the right and bottom sides, so the element looks raised | `border-style: outset` |
| `dotted` | draws round dots, each as wide as the border, about that far apart | `border-style: dotted` |
| `dashed` | draws dashes three times as long as the border is wide, with gaps the same size | `border-style: dashed` |
| `double` | draws two lines with a gap between them, each a third of the width | `border-style: double` |
| `groove` | splits the border into two shaded halves, so it looks carved into the element | `border-style: groove` |
| `ridge` | the opposite of `groove`, so the border looks raised | `border-style: ridge` |

Every style on the same gold border. The card's background shows between the dots, dashes and double lines. Look at the
top left of `groove` and `ridge`: `groove` is dark on its outer half there, and `ridge` on its inner half. `inset` and
`outset` darken two whole sides each, as if lit from the top left. The last card's dashes follow its round corners:

<p><img src="../../../../images/css/reference/borders/borders-and-corners/border-style-lines.webp" alt="Nine cards with thick gold borders: one unbroken line; round dots; short dashes; two thin lines; a border carved in; one raised; one with darker top and left sides; one with darker right and bottom sides; and round corners with dashes going round them" width="724"></p>

- **With round corners, dots and dashes follow the curve,** as long as all four sides have the same style, width and
  colour. If the sides differ, each side is drawn as a straight line.

**How it combines:** `border-style` is a [shorthand](../shorthands.md) for the styles of the four sides.

- **A side with a style and no width is `3px` wide.**
- **[border](#border) sets the style too**, so put `border-style`, or a single side's style, below it.

**Default:** `none` · **Inherited:** no · **Animates:** no

**Used in:** [Add borders, round corners and outlines](../../styling/add-borders-corners-and-outlines.md)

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

<p><img src="../../../../images/css/reference/borders/borders-and-corners/border-color.webp" alt="Four cards with thick borders. The first is cream, like its text. The second is gold. The third is gold at the top and bottom, and orange-red on the sides. The last has gold at the top, orange-red on the right, light blue at the bottom and light purple on the left" width="480"></p>

```css
.card {
    border: 2px solid gold;
    border-color: gold tomato;
}
```

This makes the top and bottom borders gold, and the left and right ones orange-red.

**Values**

Use one to four of these for `border-color`, or one for a single side. [One to four
values](../shorthands.md#one-to-four-values) says which sides each one sets.

| Value | What it does | Try |
|---|---|---|
| A colour | colours the border. You can't use a whole number as a colour here | `border-left-color: #d9a93f` |
| `currentcolor` | uses the element's own [color](../text/effects.md#color), even if the element inherited it | `border-color: currentcolor` |
| `transparent` | makes the border invisible. **It still takes up space** | `border-color: transparent` |

**How it combines:** `border-color` is a [shorthand](../shorthands.md) for the colours of the four sides.

- **A colour doesn't give a border its width.** Set a width too, or there's nothing to see.
- **[border](#border) sets the colour too**, so put `border-color`, or a single side's colour, below it.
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

<p><img src="../../../../images/css/reference/borders/borders-and-corners/border-color-change.webp" alt="A clip of the mouse moving onto two brown cards, then away. With no transition, the first card's border turns gold straight away. With transition: border-color 1s, the second card's border gradually turns gold, then fades back to brown" width="480"></p>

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

**Default:** `currentcolor` · **Inherited:** no, but `currentcolor` can use a [color](../text/effects.md#color) that the element inherited ·
**Animates:** yes

**Used in:** [Add borders, round corners and outlines](../../styling/add-borders-corners-and-outlines.md)

---

## border-radius

Rounds all four corners of an element's background and border.

`20%` is part of the card's width and part of its height, so the curves are wider than they are tall. `50%` makes an
oval:

<p><img src="../../../../images/css/reference/borders/borders-and-corners/border-radius.webp" alt="Four brown cards. With 0, the corners are square. With 12px, they're a little round. With 20%, they're rounder, and wider than they are tall. With 50%, the whole card is an oval" width="480"></p>

```css
.card {
    border-radius: 12px;
}
```

This rounds every corner. Each corner's curve goes `12px` across, and `12px` up or down. Without a background or a
border, there's nothing to see.

**Values**

Use one to four of these. They start at the top left corner, and go clockwise. [One to four
values](../shorthands.md#one-to-four-values) says which corners each one sets.

With two values, the first one is for the top left and bottom right corners, and the second is for the other two. With
three, the second one is for the top right **and** bottom left:

<p><img src="../../../../images/css/reference/borders/borders-and-corners/border-radius-corners.webp" alt="Three cards. With 30px 0, the top left and bottom right corners are round. With 30px 10px 0, the top left corner is very round, the top right and bottom left ones are a little round, and the bottom right one is square. With four values, the corners get rounder going clockwise from a square top left corner" width="724"></p>

| Value | What it does | Try |
|---|---|---|
| A length | sets how far the curve goes, in `px`. It goes the same distance across as it does up or down. `0` makes a square corner | `border-radius: 12px` |
| A percentage | goes across by a percentage of the element's own width, and up or down by a percentage of its own height | `border-radius: 20%` |
| A length in `em` | a multiple of the element's [font-size](../text/fonts.md#font-size). With `20px` text, `0.5em` is `10px` | `border-radius: 0.5em` |

### Make a pill

A **pill** is a rectangle whose two short ends are half circles, like a medicine capsule. Buttons, tags and health bars
often have this shape. **Write `border-radius: 999px`:**

```css
.card {
    border-radius: 999px;
}
```

`999px` is far too big to fit, so CrystalGUI makes all four curves smaller together until they fit, and each short end
becomes half a circle. `50%` doesn't do this. It makes an oval, because its curves go across by half the width and up or
down by half the height. Here is the same card with each:

<p><img src="../../../../images/css/reference/borders/borders-and-corners/border-radius-pill.webp" alt="Two brown cards. With 50%, the card is an oval, curved all the way round. With 999px, it's a pill, with a straight top and bottom and a half circle at each end" width="480"></p>

- **It stays a pill at any size,** as long as the number is at least half of the element's shorter side. That's why
  people write a big one such as `999px`.
- **On an element that's taller than it is wide,** the top and bottom are the round ends.
- **On an element whose width and height are the same,** you get a circle.

### Make curves wide or tall

**To make curves wider than they are tall, or taller than they are wide, put a `/` between two sets of values.** The
ones before it say how far each curve goes across. The ones after it say how far each curve goes up or down. Each set
can have one to four values:

| Example | What it does |
|---|---|
| `border-radius: 40px / 12px` | makes every curve go `40px` across and `12px` up or down, so they're wide |
| `border-radius: 12px / 40px` | makes every curve go `12px` across and `40px` up or down, so they're tall |
| `border-radius: 40px 0 / 12px 0` | makes wide curves in the top left and bottom right corners, and keeps the other two square |
| `border-radius: 50%` | makes an oval. If the element's width and height are the same, it's a circle |

Here are the first three, and then the [pill](#make-a-pill) from above:

<p><img src="../../../../images/css/reference/borders/borders-and-corners/border-radius-curves.webp" alt="Four cards. The first has wide, shallow curves. The second has narrow, tall curves. The third has wide curves in only its top left and bottom right corners. The last has completely round left and right ends" width="480"></p>

**How it combines:** `border-radius` is a [shorthand](../shorthands.md) for the four corners, such as
[border-top-left-radius](#border-top-left-radius). **To make one corner different, put its property below
`border-radius`.**

- **If the curves are too big to fit, CrystalGUI scales them all down together,** so each one keeps its shape. That's
  what makes a [pill](#make-a-pill).
- **The border's inner corners are round too,** but their curves are smaller. Each one is smaller by the border's
  thickness. If the border is as thick as the curve, or thicker, the inner corner is square.
  In each of these, the outer curve is `20px`. The last border is `20px` thick too, so its inner corners are square:

  <p><img src="../../../../images/css/reference/borders/borders-and-corners/border-radius-border.webp" alt="Three cards with round outer corners and gold borders. As the border gets thicker, its inner corners get less round. The thickest one's inner corners are square" width="724"></p>

- **Text and elements inside the element can still stick out past its round corners.** To cut them off, use [overflow:
  hidden](../layout/scrolling-and-resizing.md#overflow). They're cut off along the border's inner corners. The element's own
  background colours, gradients and pictures always follow its round corners.
  The cottage is an element inside the card, so only `overflow: hidden` cuts off its corners:

  <p><img src="../../../../images/css/reference/borders/borders-and-corners/border-radius-overflow.webp" alt="Two cards with a picture of a cottage inside. With overflow: visible, the cottage has square corners. With overflow: hidden, its corners are round too" width="480"></p>

- **Players can't point at or click the element outside its round corners.** They can still click an element inside it
  that sticks out there, unless [overflow](../layout/scrolling-and-resizing.md#overflow) cuts that element off.
- **An [outline](outlines.md#outline) follows round corners,** unless it's a picture or a gradient. The element's own
  [backdrop-filter](../images/filters.md#backdrop-filter) follows them too, except on an open page that fills its
  window.

**Default:** `0` · **Inherited:** no · **Animates:** yes. A curve changes smoothly if both values use `px`, or both use
`%`. If they don't, it changes all at once, halfway through

In this clip, both cards start with `border-radius: 0%`. Each label is the CSS for while the mouse is over the card.
`0%` to `50%` is smooth, but `0%` to `40px` isn't, because the units are different:

<p><img src="../../../../images/css/reference/borders/borders-and-corners/border-radius-change.webp" alt="A clip of the mouse moving onto two brown cards with square corners, then away. The first card smoothly becomes an oval, then goes back. The second card's corners suddenly become round halfway through the change, and suddenly become square again after the mouse leaves" width="480"></p>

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

**Used in:** [Add borders, round corners and outlines](../../styling/add-borders-corners-and-outlines.md)

---

## border-top-left-radius

<a id="border-top-right-radius"></a>
<a id="border-bottom-right-radius"></a>
<a id="border-bottom-left-radius"></a>

`border-top-left-radius`, [border-top-right-radius](#border-top-right-radius), [border-bottom-right-radius](#border-bottom-right-radius) and [border-bottom-left-radius](#border-bottom-left-radius) each
round one corner.

The second and third cards have two values, so their curves go further in one direction. The last one has `20px`
corners, then makes the bottom left one square:

<p><img src="../../../../images/css/reference/borders/borders-and-corners/border-top-left-radius.webp" alt="Four brown cards. The first only has a round top left corner. The second has a wide curve in its top right corner. The third has a tall curve in its bottom right corner. The last has three round corners, and a square bottom left one" width="480"></p>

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

**How it combines:** each one is a [shorthand](../shorthands.md) that always sets both directions for its corner. You can't
set only one direction, because CrystalGUI's names for them, such as `border-top-left-radius-x`, don't work in CSS.

- **Put it below [border-radius](#border-radius).** If it's above, `border-radius` replaces it.

**Default:** `0` · **Inherited:** no · **Animates:** yes, in the same way as [border-radius](#border-radius)

**Used in:** [Add borders, round corners and outlines](../../styling/add-borders-corners-and-outlines.md)

---

## corner-shape

<a id="corner-top-left-shape"></a>
<a id="corner-top-right-shape"></a>
<a id="corner-bottom-right-shape"></a>
<a id="corner-bottom-left-shape"></a>

`corner-shape` chooses the shape of a rounded corner. A corner doesn't have to be a smooth curve: it can be cut straight
across, like the corner of a name tag, or bitten inwards, like the corner of a ticket.

[border-radius](#border-radius) still says how big each corner is, and `corner-shape` says what's drawn there. **With no
`border-radius`, there's no corner to shape, so nothing changes.**

Each of these cards has `30px` corners with a different shape. `round` is the usual one, and `square` leaves the corner
as it was:

<p><img src="../../../../images/css/reference/borders/borders-and-corners/corner-shape-keywords.webp" alt="Six brown cards with 30px corners. With round, the corners are quarter circles. With squircle, they're fuller and flatter. With bevel, they're cut straight across. With scoop, they curve inwards. With notch, a square is cut out of each one. With square, the card is a plain rectangle" width="724"></p>

```css
.card {
    border-radius: 12px;
    corner-shape: bevel;
}
```

This cuts all four of the card's corners straight across, `12px` in from each end.

**Values**

| Value | What it does | Try |
|---|---|---|
| `round` | a quarter of a circle, or of an oval | `corner-shape: round` |
| `squircle` | a curve that stays closer to the corner, between round and square | `corner-shape: squircle` |
| `bevel` | a straight cut across the corner | `corner-shape: bevel` |
| `scoop` | a curve that goes inwards | `corner-shape: scoop` |
| `notch` | a rectangle cut out of the corner | `corner-shape: notch` |
| `square` | a square corner, as if there were no radius | `corner-shape: square` |
| `superellipse()` | any shape between these, from a number. `superellipse(1)` is `round`, `2` is `squircle`, `0` is `bevel` and `-1` is `scoop`. A bigger number is squarer, and `superellipse(infinity)` is `square` | `corner-shape: superellipse(1.5)` |

Use one to four values. They go to the corners in the same order as [border-radius](#border-radius): top left, top
right, bottom right, then bottom left.

**Borders, outlines and shadows follow the shape,** and so do the background, [overflow](../layout/scrolling-and-resizing.md#overflow)'s
cut and where the pointer reaches the element:

<p><img src="../../../../images/css/reference/borders/borders-and-corners/corner-shape-borders.webp" alt="Six cards. A gold border follows scooped corners. A dashed border follows bevelled corners. A double border follows notched corners. A gold glow follows scooped corners. A gold outline follows bevelled corners. A gold border and an inner glow follow two bevelled corners and two square ones" width="800"></p>

**How it combines:** there's also a property for each corner and each side. Each side's property takes one or two values.

| Property | Sets |
|---|---|
| `corner-top-left-shape` | the top left corner |
| `corner-top-right-shape` | the top right corner |
| `corner-bottom-right-shape` | the bottom right corner |
| `corner-bottom-left-shape` | the bottom left corner |
| `corner-top-shape` | the two top corners |
| `corner-right-shape` | the two right corners |
| `corner-bottom-shape` | the two bottom corners |
| `corner-left-shape` | the two left corners |

CSS's other names for these work too, such as `corner-start-start-shape` for the top left and
`corner-block-start-shape` for the top.

- **A shadow with a [material()](../images/image-values.md#material) only uses its colour** on a shaped corner.
- **A [border-image](border-images.md#border-image) is cut to the shape,** but doesn't bend round it.

**Default:** `round` · **Inherited:** no · **Animates:** yes. One shape flows into the other

---

## border-shape

`border-shape` gives an element another outline instead of its rectangle, such as a diamond, a circle or a hexagon. Its
border, background and shadows follow that outline, and players can only click inside it.

It uses the same shapes as [clip-path](../images/masks-and-clipping.md#clip-path), such as `polygon()` and `circle()`.
The difference is the border: `clip-path` cuts it off, but `border-shape` draws it along the shape.

With one shape, the border is a line along it. With two, the border colour fills the space between them:

<p><img src="../../../../images/css/reference/borders/borders-and-corners/border-shape.webp" alt="Six cards. A gold line goes round a diamond. A gold line goes round a circle. A dashed gold line goes round an oval. A thick gold ring is between two circles. Gold fills the space between a rectangle and a diamond inside it. A glowing gold line goes round a hexagon" width="824"></p>

```css
.card {
    border: 4px solid gold;
    border-shape: polygon(50% 0, 100% 50%, 50% 100%, 0 50%);
}
```

This turns the card into a diamond with a gold line round it. The four pairs of numbers are the diamond's points: the
middle of the top, the middle of the right side, the middle of the bottom and the middle of the left side.

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | the element keeps its own outline | `border-shape: none` |
| One shape | the element has this outline, and the border is a line along it. Half of the line is outside the shape | `border-shape: circle(40px)` |
| Two shapes | the element has the first outline, and the border colour fills everything between the two | `border-shape: circle(40px) circle(30px)` |

The shapes are [clip-path](../images/masks-and-clipping.md#clip-path)'s: `inset()`, `rect()`, `xywh()`, `circle()`,
`ellipse()`, `polygon()` and `path()`.

**How it combines:** the line's thickness, colour and style come from the **top** border:
[border-top](#border-top). **With no border width, there's no line.**

- **It replaces [border-radius](#border-radius) and [corner-shape](#corner-shape).**
- **[outline](outlines.md#outline) stays a rectangle.**
- **A [border-image](border-images.md#border-image) isn't drawn** on an element with a `border-shape`.

**Default:** `none` · **Inherited:** no · **Animates:** yes, between two of the same kind of shape, as
[clip-path](../images/masks-and-clipping.md#clip-path) does

---

## stroke

Sets the colour of the lines that a `SceneMarker` draws in a 3D view. The same property also outlines [pictures](../images/effects.md#stroke) and text.

Here, a marker draws lines around a block at the top of a tower. The last marker has its own [color](../text/effects.md#color), and
`currentcolor` uses it:

<p><img src="../../../../images/css/reference/borders/borders-and-corners/stroke.webp" alt="A small stone tower, three times, with lines drawn along the edges of one of its top blocks. The lines are gold, then orange-red, then light blue" width="724"></p>

```css
scenemarker {
    stroke: gold;
    stroke-align: outset;
}

scenemarker:occluded {
    stroke: tomato;
    stroke-align: outset;
}
```

A [SceneView](../element-types.md#minecraft-items-blocks-and-entities) is an element that shows a 3D view of blocks and
other objects. A `SceneMarker` goes inside it, and marks a place there. It can draw lines around a block or an area, or
one line between two points. These rules make its lines gold, or orange-red while the marker is behind a block. The
built-in styles also make the marker see-through while it's behind a block.

**Values**

| Value | What it does | Try |
|---|---|---|
| A colour | colours the lines | `stroke: gold` |
| `currentcolor` | uses the marker's own [color](../text/effects.md#color), even if the marker inherited it | `stroke: currentcolor` |

To hide the lines, use `stroke: none` or `stroke: transparent`.

**How it combines:** the marker's [opacity](../images/filters.md#opacity) makes its lines see-through too.

- **A marker for a single point doesn't have any lines,** so `stroke` doesn't change it.
- **A `SceneMarker` draws its lines with `stroke`,** and so do [pictures](../images/effects.md#stroke) and text. It has no effect on other elements, but they pass it down to a marker, a picture or a word inside them.
- **The built-in styles set it on every marker,** so to change it, choose the markers themselves. They make a marker's
  lines white, or orange while players point at it. A theme can change these colours by setting the variables
  `--scene-marker` and `--scene-marker-hover`. None of CrystalGUI's own themes set them.

**Default:** `currentcolor` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

## stroke-width

Sets how thick a `SceneMarker`'s lines are in a 3D view. It also sets how thick the outlines of [pictures](../images/effects.md#stroke-width) and text are.

All three use the same gold. `1.5px` is the built-in width:

<p><img src="../../../../images/css/reference/borders/borders-and-corners/stroke-width.webp" alt="The same tower three times, with gold lines around one of its top blocks. The lines get thicker from 1.5px to 3px, then 6px" width="724"></p>

```css
scenemarker {
    stroke-width: 3px;
    stroke-align: outset;
}
```

This makes a marker's lines `3px` thick. They stay that thick, however far away the marked place is.

**Values**

| Value | What it does | Try |
|---|---|---|
| A length | sets how thick the lines are, in `px`. With `0` or less, there aren't any lines | `stroke-width: 3px` |

You can't use `em`. A percentage always counts as `0`, so there aren't any lines.

**How it combines:** a `SceneMarker` draws its lines with the first width, and [pictures](../images/effects.md#stroke-width) and text use the whole list. It has no effect on other elements, but they pass it down to a marker, a picture or a word inside them.

- **The built-in styles set it to `1.5px` on every marker,** so to change it, choose the markers themselves.

**Default:** `1px` · **Inherited:** yes · **Animates:** yes, if both widths use `px`

**Used in:** no guides at the moment
