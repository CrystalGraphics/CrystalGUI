---
title: Outlines
description: Every value for the lines around an element's edges that take up no space.
sidebar_position: 2
kind: reference
---

# Outlines

<!-- remake: python tools/studio/studio.py take css/reference/borders/outlines -->

**An outline** is a line around an element's edges, like a frame around a picture. It isn't part of the element, so
it doesn't take up any of its space, and nothing moves when it appears. [outline-offset](#outline-offset) chooses
where the outline starts, and a thicker outline reaches further out from there. **CrystalGUI's default CSS rules,
called built-in styles, start every outline `2px` inside the element's edges,** so a `2px` outline fits just inside
them. With `outline-offset: 0`, it goes just outside them, as in the picture below. Outlines are good for showing
which element the player has reached with the keyboard.

A [border](borders-and-corners.md#border) is the other kind of line around an element.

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

| Property | What it does |
|---|---|
| [outline](#outline) | draws an outline, or uses a picture as one |
| [outline-width](#outline-width) | sets how thick the outline is |
| [outline-style](#outline-style) | says whether there's an outline |
| [outline-color](#outline-color) | sets the outline's colour |
| [outline-offset](#outline-offset) | moves the outline away from the element's edges, or inside them |

In the examples, `.card` is an element with other elements inside it. Its **padding** is the space between its border
and its contents.

- **Solid** has two meanings. In a border or outline, `solid` is one unbroken line. A solid **colour** is one you can't
  see through at all. A **see-through** colour is one you can see at least partly through.
- **One of the screen's own pixels** can be smaller than `1px`. [How big a CSS pixel
  is](../values/units.md#how-big-a-css-pixel-is) explains the difference.
- **`currentcolor`** means the element's own [color](../text/effects.md#color).

For lengths and colours, see [Units](../values/units.md) and [Colours](../values/colours.md).

---

## outline

Draws a line around an element's edges, without taking up any of its space, or uses a picture or gradient as the
outline.

Without your own [outline-offset](#outline-offset), a `2px` outline is just inside the card's edges, and a thicker
one goes past them too. The last card only has a width, so its outline is the same colour as its text:

<p><img src="../../../../images/css/reference/borders/outlines/outline.webp" alt="Four brown cards. The first has no outline. The second has a thin gold outline just inside its edges. The third has a thicker orange-red outline that also goes outside them. The last has a thin cream outline, the same colour as its text" width="480"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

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
| **Style** | says whether there's an outline. Use any value from [outline-style](#outline-style) | there's no outline, because it's `none` | `outline: 2px solid` |
| **Colour** | sets the outline's colour. Use any value from [outline-color](#outline-color) | it's `currentcolor` | `outline: 2px solid gold` |

To remove the outline, write `outline: none` or `outline: 0`.

**For a picture or a gradient, use [outline-image](outline-images.md#outline-image-source) instead.** `outline` doesn't take one. The first row below uses `frame.png`, a picture
16 pixels wide and 16 tall. Here it is, eight times as big, with its pixels counted along the edges. Its corners are red
squares, 4 pixels across. Its sides are gold strips, and its middle is see-through, so you see the dark background
there:

<p><img src="../../../../images/css/reference/borders/outlines/frame-png.webp" alt="frame.png enlarged, with its pixels numbered 0, 4, 12 and 16 along the top and left. It has a red square in each corner, gold strips along its sides and an empty middle. White lines cross it 4 pixels in from each edge, along the inner sides of the red corners" width="196"></p>

| Value | What it does | Try |
|---|---|---|
| A picture of a frame | uses your own picture with [sprite()](../images/image-values.md#sprite). After the path come two parts in quotes. `"0 0 16 16"` is the area to use, written `"x y width height"`, so here it's all of `frame.png`. `"4 4 4 4"` is the sides, written `"left top right bottom"`: each one is how many pixels in from that edge the white line goes. The four corners keep their size, the sides stretch along the element's edges, and the middle stretches to fill it | `outline-image: sprite("mymod:textures/gui/frame.png", "0 0 16 16", "4 4 4 4")` |
| A ready-made picture | uses a picture that already has a name. This thin white frame comes with Ore, CrystalGUI's Minecraft look. You can use it without Ore's stylesheet | `outline-image: asset("crystalgui:ore", "focus-ring")` |
| A gradient | blends from one colour into another. Here, the middle is see-through, and it blends into gold at the corners | `outline-image: radial-gradient(transparent 60%, gold)` |

**A picture or gradient used this way covers the element, in front of its contents.** It stretches over the whole area
instead of only going round the edges, so use one with a see-through middle. Otherwise, it hides the contents. It follows
the element's round corners, and it doesn't use the outline's style or colour.
[background-image](../images/backgrounds.md#background-image) explains every kind of picture and gradient in full.

**To cut a picture into a frame that goes round the element,** without covering it, use an
[outline image](outline-images.md).

Here's one of each. With `outline-offset: 0`, they cover the whole card. The frame's red corners stay the same size,
and its gold sides stretch to fit:

<p><img src="../../../../images/css/reference/borders/outlines/outline-picture.webp" alt="Three brown cards with the word Card. The first has a gold frame with a small red square in each corner. The second has a thin white frame. The third is brown in the middle, and gets more and more gold towards its corners" width="548"></p>

**How it combines:** `outline` is a [shorthand](../shorthands.md) that always sets the picture, width, style and colour. A
width, style or colour removes the picture. A picture sets the other three back to their default values. It doesn't
change [outline-offset](#outline-offset).

- **Without your own [outline-offset](#outline-offset), a `2px` outline is just inside the element's edges.** That's
  because the built-in styles give every element `outline-offset: -2px`. A thicker outline goes past the edges too. To
  draw the whole outline outside the element, set `outline-offset` to `0` or more.
- **The built-in styles draw an outline when players reach most elements with Tab.** If you remove it, show players
  which element they've reached in another way. [Every
  element](../../core/03-change-the-built-in-styles.md#every-element) says which elements don't have it.
- **CrystalGUI draws the outline last,** in front of the element's background, contents and
  [overlay](../images/overlays.md#overlay). An element that's drawn later, such as the next one in a row, can
  still cover it.
- **A picture used as an outline keeps sharp pixels when it's enlarged,** and is smoothed when it's shrunk.
  [image-rendering](../images/image-values.md#image-rendering) can change either.
- **The element's own [overflow](../layout/scrolling-and-resizing.md#overflow) doesn't cut off its outline,** but a container's can.
- **[opacity](../images/filters.md#opacity) and [filter](../images/filters.md#filter) change the outline too.**
- **If the element has [clip-path](../images/masks-and-clipping.md#clip-path),** the outline goes around the area that
  `clip-path` shows. So does a picture or gradient.
- **The outline isn't part of the element's size.** Clicking it outside the element's edges doesn't click the element.

**Default:** there's no outline, because the style is `none` and there's no picture · **Inherited:** no · **Animates:** the
width and colour do, but the style doesn't. A picture fades into another picture, and so does a gradient. If both
gradients have the same shape, their colours change smoothly instead

**Used in:** [Add borders, round corners and outlines](../../styling/add-borders-corners-and-outlines.md)

---

## outline-width

Sets how thick the outline is, on all four sides.

`5%` is part of the card's own width:

<p><img src="../../../../images/css/reference/borders/outlines/outline-width.webp" alt="Three cards with gold outlines. With 1px, it's very thin. With 3px, it's thicker. With 5%, it's thicker still, and goes outside the card's edges" width="724"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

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

```css
.card {
    outline-width: 3px;
    outline-style: solid;
    outline-color: gold;
}
```

This draws a gold line, `3px` thick. You can't choose a different width for each side.

**Values**

| Value | What it does | Try |
|---|---|---|
| A length | sets how thick the outline is, in `px`. CrystalGUI skips a length below `0` | `outline-width: 3px` |
| A percentage | sets how thick it is, as a percentage of the element's own **width** | `outline-width: 2%` |
| `thin`, `medium`, `thick` | `1px`, `3px` or `5px` | `outline-width: thick` |
| `0` | there's no outline | `outline-width: 0` |
| A length in `em` | a multiple of the element's [font-size](../text/fonts.md#font-size). With `20px` text, `0.2em` is `4px` | `outline-width: 0.2em` |

- **A width only shows with a [style](#outline-style).**
- **CrystalGUI rounds the width down to a whole number of the screen's own pixels,** even if it's a percentage. Any
  width above `0` is always at least one of those pixels.

**How it combines:** a width is enough to draw an outline. The style starts as `solid`, and the colour as
`currentcolor`.

- **It draws no line if [outline-style](#outline-style) is `none`.**
- **With a picture or a gradient,** a width makes its area bigger on every side. For one cut into a frame, the width is how
  thick the frame is: [Outline images](outline-images.md).
- **[outline](#outline) sets the width too**, so put `outline-width` below it.

**Default:** `3px`, but nothing shows without a [style](#outline-style) · **Inherited:** no · **Animates:** yes, if both widths use `px`, or both use `%`. It changes in steps,
because the width is rounded. If the units are different, it changes all at once, halfway through

**Used in:** [Add borders, round corners and outlines](../../styling/add-borders-corners-and-outlines.md)

---

## outline-style

Says whether there's an outline.

`none` removes the outline:

<p><img src="../../../../images/css/reference/borders/outlines/outline-style.webp" alt="Two cards. With solid, there's a gold outline around the first one. With none, the second one doesn't have an outline" width="480"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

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
| `dotted` | draws round dots, each as wide as the outline, about that far apart | `outline-style: dotted` |
| `dashed` | draws dashes three times as long as the outline is wide, with gaps the same size | `outline-style: dashed` |
| `double` | draws two lines with a gap between them, each a third of the width | `outline-style: double` |
| `groove`, `ridge` | split the line into two shaded halves, so it looks carved in or raised | `outline-style: groove` |
| `inset`, `outset` | darken two sides, so the element looks pressed in or raised | `outline-style: outset` |
| `auto` | **at the moment, looks the same as `solid`** | `outline-style: auto` |

The five line styles, on a `9px` gold outline `3px` away from the card:

<p><img src="../../../../images/css/reference/borders/outlines/outline-style-lines.webp" alt="Five cards, each with a thick gold line around it and a gap between: round dots; dashes; two thin lines; a line whose halves are shaded to look carved in; and one shaded to look raised" width="724"></p>

You can't use `hidden` here, even though [border-style](borders-and-corners.md#border-style) accepts it.

**How it combines:** an outline with a style and no width is `3px` wide.

- **[outline](#outline) sets the style too**, so put `outline-style` below it.

**Default:** `none` · **Inherited:** no · **Animates:** no

**Used in:** [Add borders, round corners and outlines](../../styling/add-borders-corners-and-outlines.md)

---

## outline-color

Sets the outline's colour.

`currentcolor` is the colour of the word *Card*:

<p><img src="../../../../images/css/reference/borders/outlines/outline-color.webp" alt="Three cards with outlines. The first is cream, like the word Card. The second is gold, and the third is orange-red" width="724"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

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
| `currentcolor` | uses the element's own [color](../text/effects.md#color), even if the element inherited it | `outline-color: currentcolor` |
| `transparent` | makes the outline invisible | `outline-color: transparent` |
| `auto` | the same as `currentcolor` | `outline-color: auto` |

**How it combines:** a colour doesn't give an outline its width. Set a width too, or there's nothing to see.

- **It doesn't change a picture or a gradient.**
- **[outline](#outline) sets the colour too**, so put `outline-color` below it.

**Default:** `currentcolor` · **Inherited:** no, but `currentcolor` can use a [color](../text/effects.md#color) that the element inherited ·
**Animates:** yes

**Used in:** [Add borders, round corners and outlines](../../styling/add-borders-corners-and-outlines.md)

---

## outline-offset

Moves the outline away from the element's edges, or inside them.

`-2px` puts this `2px` outline just inside the edges. `0` puts it just outside. `10%` is part of the card's width on the
left and right, and part of its height on the top and bottom. The last card has one value for the top and bottom, and
another for the sides:

<p><img src="../../../../images/css/reference/borders/outlines/outline-offset.webp" alt="Six cards with thin gold outlines. With -2px, it's just inside the card's edges, and with 0, it's just outside them. With 4px, there's a small gap. With -12px, it's well inside the card. With 10%, the gaps on the sides are bigger than the ones above and below. With 4px 20px, there are small gaps above and below, and big ones on the sides" width="724"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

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

```css
.card {
    outline: 2px solid gold;
    outline-offset: 4px;
}
```

This leaves a `4px` gap between the card and its gold outline.

**Values**

Use one to four of these. [One to four values](../shorthands.md#one-to-four-values) says which sides each one sets.

| Value | What it does | Try |
|---|---|---|
| A length | sets the gap between the element and its outline, in `px`. With `0`, the outline touches the outside of the element's edges. A negative length moves the outline inwards | `outline-offset: 4px` |
| A percentage | sets the gap as a percentage of the element's own size. For the left and right, that's its width. For the top and bottom, it's its height | `outline-offset: 5%` |
| A length in `em` | a multiple of the element's [font-size](../text/fonts.md#font-size). With `20px` text, `0.5em` is `10px` | `outline-offset: 0.5em` |

- **To put the outline exactly inside the edges,** use its width as a negative offset. For example, use
  `outline-offset: -2px` for a `2px` outline. Any further in leaves a gap between the outline and the edges.
- **CrystalGUI rounds each offset towards `0`, to a whole number of the screen's own pixels.** Any offset except `0` is
  always at least one of those pixels, outwards or inwards.

**How it combines:** `outline-offset` is a [shorthand](../shorthands.md) that always sets all four sides. You can't set
only one side, because CrystalGUI's names for them, such as `outline-offset-top`, don't work in CSS.

- **It's not part of [outline](#outline).** It doesn't change if you set `outline`, wherever you write that line.
- **The outline's round corners get bigger or smaller with the gap.** A square corner always stays square.
  The last two cards have the same `12px` corners, but the outline with the gap has bigger ones:

  <p><img src="../../../../images/css/reference/borders/outlines/outline-offset-corners.webp" alt="Three cards with gold outlines. The first card and its outline both have square corners, even with a gap. The second has round corners, and its outline follows them closely. The third has the same round corners, but its outline is further away, and its corners are rounder" width="724"></p>

- **For a picture or gradient,** the offset makes its area bigger or smaller than the element.

**Default:** `0`, but the built-in styles give every element `-2px` · **Inherited:** no · **Animates:** yes, if both
values for that side use `px`, or both use `%`. The offset changes in steps, because it's rounded. If the units are
different, it changes all at once, halfway through

This clip shows the three parts of an outline that can change gradually. Each label is the CSS for while the mouse is
over the card. The width and offset change in small steps:

<p><img src="../../../../images/css/reference/borders/outlines/outline-change.webp" alt="A clip of the mouse moving onto three cards with thin gold outlines, then away. The first outline gradually turns orange-red. The second gets thicker. The third moves away from its card. They all go back when the mouse leaves" width="724"></p>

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

**Used in:** [Add borders, round corners and outlines](../../styling/add-borders-corners-and-outlines.md)
