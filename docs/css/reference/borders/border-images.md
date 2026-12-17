---
title: Border images
description: Every value for drawing a border with a picture, a gradient or a material.
sidebar_position: 4
kind: reference
---

# Border images

<!-- remake: python tools/studio/studio.py take css/reference/borders/border-images -->

**A border image** is a picture that's drawn as an element's border, such as a frame with jewels in its corners.
CrystalGUI cuts the picture into pieces, so the corners stay the same shape while the sides grow with the element.
Gradients and [materials](../images/image-values.md#material) work too.

Here is each kind of image as a `16px` border, on cards with square corners, round ones and a pill. The nyan frame's
border is `24px`. **A border image follows [border-radius](borders-and-corners.md#border-radius):** the straight sides
stay as they are, and at each round corner the image is **bent** round the curve, with nothing cut off.

The jewel frame, a picture cut into pieces:

<p><img src="../../../../images/css/reference/borders/border-images/radius-jewels.webp" alt="Three cards with the jewel frame. The first has square corners. On the second, the frame bends round the corners, with the red jewels in the middle of each curve. The third is a pill, with the frame curving round both ends" width="880"></p>

The same frame with its middle filled in:

<p><img src="../../../../images/css/reference/borders/border-images/radius-jewels-fill.webp" alt="Three cards with the jewel frame and its dotted blue middle, with square corners, round ones and a pill. The middle follows the same shape as the frame" width="880"></p>

A gradient:

<p><img src="../../../../images/css/reference/borders/border-images/radius-gradient.webp" alt="Three cards with gradient borders that blend from red through gold and green to blue. The first has square corners, the second round ones, and the third is a pill" width="880"></p>

`energy.webp`, an animated picture with two strands of light that twist round the card:

<p><img src="../../../../images/css/reference/borders/border-images/radius-energy.webp" alt="A clip of three cards with a metal frame and twisting cyan and pink light, with square corners, round ones and a pill" width="880"></p>

`nyan-frame.webp`, with a flying cat on each side. The cats all face one way round, so they look like they're chasing each other:

<p><img src="../../../../images/css/reference/borders/border-images/radius-nyan.webp" alt="A clip of three cards with the nyan cat frame. The first has square corners. On the second, the frame bends round the corners. The third is a pill, with the frame curving round both ends" width="880"></p>

The `neon-border` material, which [Light both edges of a border](#light-both-edges-of-a-border), at the end of this page,
writes:

<p><img src="../../../../images/css/reference/borders/border-images/radius-neon.webp" alt="A clip of three cards with glowing borders, lit along both edges by moving light. The first has square corners, the second round ones, and the third is a pill" width="880"></p>

```css
.card {
    border: 16px solid;
    border-image: material(mymod:neon-border) 16;
    border-radius: 999px;
}
```

<details>
<summary>The rest of the CSS in these pictures</summary>

The cards are on a dark background. Each label is the CSS that's different in that panel.

The cards in the first row have this CSS:

```css
.card {
    width: 180px;
    height: 110px;
    background: #5c4526;
    border: 16px solid;
    border-image: url("mymod:textures/gui/jewels.png") 16 round;
}
```

The cards in the second row have this CSS:

```css
.card {
    width: 180px;
    height: 110px;
    background: #5c4526;
    border: 16px solid;
    border-image: url("mymod:textures/gui/jewels.png") 16 fill round;
}
```

The cards in the third row have this CSS:

```css
.card {
    width: 180px;
    height: 110px;
    background: #5c4526;
    border: 16px solid;
    border-image: linear-gradient(45deg, #ff5f6d, #ffc371, #47cf73, #1fb6ff) 16;
}
```

The cards in the fourth row have this CSS:

```css
.card {
    width: 180px;
    height: 110px;
    background: #5c4526;
    border: 16px solid;
    border-image: url("mymod:textures/gui/energy.webp") 16 round;
}
```

The cards in the fifth row have this CSS:

```css
.card {
    width: 180px;
    height: 110px;
    background: #5c4526;
    border: 24px solid;
    border-image: url("mymod:textures/gui/nyan-frame.webp") 24 round;
    image-rendering: pixelated;
}
```

The cards in the sixth row have this CSS:

```css
.card {
    width: 180px;
    height: 110px;
    background: #5c4526;
    border: 16px solid;
    border-image: material(mymod:neon-border) 16;
}
```

</details>

---

## Border image or outline image

Both cut an image into nine pieces in the same way, repeat its sides in the same way and bend round the same corners. They
differ in what they do to the element.

**A border image takes up space, and an outline image doesn't.** Each of these cards has a picture of a cottage inside it,
which fills the space that's left. The first has no frame. The second has the jewel frame as a
[border image](#border-image), so the cottage gets smaller. The third has it as an
[outline image](outline-images.md#outline-image), so the cottage stays the same size and the frame goes round the outside:

<p><img src="../../../../images/css/reference/borders/outline-images/compare-space.webp" alt="Three cards with a picture of a cottage. The first has no frame. The second has the jewel frame inside its edges, and its cottage is smaller. The third has the jewel frame outside its edges, and its cottage is the same size as the first one's" width="880"></p>

So when a frame appears while the pointer is on an element, the border one moves the contents, and the outline one moves
nothing:

<p><img src="../../../../images/css/reference/borders/outline-images/compare-hover.webp" alt="A clip of the pointer moving onto two cottage cards, then away. On the first, the jewel frame appears inside the card and the cottage shrinks. On the second, the frame appears round the card and the cottage doesn't move" width="592"></p>

**A border image is behind the contents, and an outline image is in front.** Both of these have `fill`, which draws the
middle piece too. The border image's middle is behind the word *Card*. The outline image's covers it:

<p><img src="../../../../images/css/reference/borders/outline-images/compare-contents.webp" alt="Two cards with the jewel frame and its dotted blue middle. In the first, the word Card is on top of the blue. In the second, the blue covers the whole card and no word shows" width="592"></p>

| | Border image | Outline image |
|---|---|---|
| Takes up space | yes, the border's width | no |
| How thick it is | [border-width](borders-and-corners.md#border-width), or [border-image-width](#border-image-width) | [outline-width](outlines.md#outline-width), or [outline-image-width](outline-images.md#outline-image-width) |
| Where it goes | inside the element's edges. [border-image-outset](#border-image-outset) moves it out | where [outline-offset](outlines.md#outline-offset) says, in or out |
| The contents | are in front of it | are behind it |
| Without a slice | the slice is `100%`, so each corner gets the whole picture | the slice is `none`, so the picture stretches whole |
| In browsers | yes | no, it's CrystalGUI's own |

**Use a border image** for a frame that's part of how an element looks, such as a window's or a panel's: its contents stay
inside it. **Use an outline image** for a frame that comes and goes, such as one that shows which item is selected, or one
that reaches outside the element.

<details>
<summary>The rest of the CSS in these pictures</summary>

The cards have this CSS, and each label is the CSS that's different in that panel. In the clip, the labels are the CSS for
while the pointer is on the card:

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

---

## The properties

| Property | What it does |
|---|---|
| [border-image](#border-image) | sets all five of the others in one line |
| [border-image-source](#border-image-source) | chooses the picture |
| [border-image-slice](#border-image-slice) | says where to cut it |
| [border-image-width](#border-image-width) | sets how thick it's drawn |
| [border-image-outset](#border-image-outset) | draws it further out than the element's edges |
| [border-image-repeat](#border-image-repeat) | chooses how the sides fill their length |

In the examples, `.card` is an element with a [border](borders-and-corners.md#border). **A border image needs a border to
draw on:** without one, there's nothing to see, unless you give [border-image-width](#border-image-width) a length.

---

## border-image

Draws the border with an image, written in one line.

```css
.card {
    border: 16px solid #8a6a3a;
    border-image: url("mymod:textures/gui/jewels.png") 16 round;
}
```

This cuts `jewels.png` 16 pixels in from each edge, draws the pieces round the card in place of its brown border, and
repeats the small jewels along each side.

**Values**

Write `none`, or these parts with spaces between them:

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Source** | the [image](#border-image-source) | `none` | `url("mymod:textures/gui/jewels.png")` |
| **Slice** | [where to cut it](#border-image-slice) | `100%`, which is [not what you want](#border-image-slice) | `16` |
| **Width** | [how thick to draw it](#border-image-width). Write it after the slice and a `/` | `1`, the border's own width | `16 / 8px` |
| **Outset** | [how far out to draw it](#border-image-outset). Write it after the width and a second `/` | `0` | `16 / 16px / 8px` |
| **Repeat** | [how the sides fill their length](#border-image-repeat) | `stretch` | `round` |

- **The source and the repeat can go anywhere in the line.** The slice has to come before the first `/`.
- **To leave out the width but write an outset,** put a space between the slashes: `16 / / 8px`.

---

### How a picture is cut into a border

The frame in this example is `jewels.png`, a picture 48 pixels wide and 48 tall. Here it is, five times as big, with its pixels counted
along the edges. The white lines cut it into nine pieces, each 16 pixels square: four corners, four sides and a middle:

<p><img src="../../../../images/css/reference/borders/border-images/jewels-png.webp" alt="jewels.png enlarged, with its pixels numbered 0, 16, 32 and 48 along the top and left. White lines cut it into nine squares. The corners are red jewels on gold, each side has a small gold jewel on brown between two gold lines, and the middle is dotted blue" width="340"></p>

**`energy.webp` is cut the same way.** It's the moving frame near the top of the page, also 48 pixels wide and 48 tall:

<p><img src="../../../../images/css/reference/borders/border-images/energy-map.webp" alt="A clip of energy.webp enlarged, with its pixels numbered 0, 16, 32 and 48 along the top and left. The corners are metal squares with a pulsing gem. Each side has a cyan and a pink strand of light twisting along it, and the middle is empty" width="340"></p>

- **Each side piece is one full twist,** so `round` can put copies end to end without a break.
- **The strands move along one side piece in each loop,** and each side is turned, so the light runs clockwise round
  the card.
- **The corner gems pulse** from cyan to pink and back.

**The nyan frame is cut the same way.** `nyan-frame.webp` is 94 pixels wide and 94 tall, and it moves. Here it is,
three times as big, with its pixels counted along the edges. The white lines cut it into nine pieces:

<p><img src="../../../../images/css/reference/borders/border-images/nyan-frame-map.webp" alt="A clip of nyan-frame.webp enlarged, with its pixels numbered 0, 24, 70 and 94 along the top and left. The top piece has a nyan cat flying right. The right piece has one flying down, the bottom one flying left and upside down, and the left one flying up. Each corner has a twinkling star, and the middle is empty" width="340"></p>

- **Each side has the same cat from the nyan cat animation, turned** so that it faces along its side, all the way round.
- **A slice of `24` cuts on the white lines.** The corners are 24 pixels square, with a star each, and each side piece is
  46 pixels long.
- **The border draws each piece in its own place,** and `round` repeats each side piece as many times as fits.
- **The middle is empty,** so the card shows through.
- **It's pixel art, so draw it with [image-rendering](../images/image-values.md#image-rendering) set to `pixelated`,** which
  keeps its pixels sharp where they're enlarged or shrunk.
- **Every frame of the file is laid out this way,** so the whole border moves.

---

### How border-image behaves

**How it combines:** `border-image` is a [shorthand](../shorthands.md). It always sets all five properties, so parts you
leave out go back to the values in the table. Write any of the five on their own **below** it.

- **It takes the place of the ordinary border.** [border-color](borders-and-corners.md#border-color) doesn't show while
  the image does. The border's width still takes up its space.
- **It's drawn over the background** and any `inset` [box-shadow](box-shadow.md#box-shadow), and under the contents.
- **It follows [border-radius](borders-and-corners.md#border-radius),** as [the pictures at the top](#border-images)
  show.
- **The outer edge follows `border-radius`.** With [border-image-outset](#border-image-outset), the curve grows by the
  same amount, and a square corner stays square.
- **The inner edge's curve is the radius less the image's own width,** which is
  [border-image-width](#border-image-width). If the image is as thick as the radius or thicker, the inner corner is
  square.
- **With `fill`, the middle follows the same curves.**
- **A material is drawn first, then bent,** so its picture follows the shape.
- **While the picture is loading, neither it nor the ordinary border shows.** If it can't be read, you see the ordinary
  border.
- **[border](borders-and-corners.md#border) doesn't change it.** To remove it, write `border-image: none`.

**Default:** `none` · **Inherited:** no · **Animates:** only [the source](#border-image-source)

**Used in:** no guides at the moment

---

## border-image-source

Chooses the image that draws the border.

<p><img src="../../../../images/css/reference/borders/border-images/source.webp" alt="Three cards. With none, the card has its ordinary brown border. With the picture and a slice of 16, it has the jewel frame, with its small jewels stretched long. With a gradient and a slice of 16, the border blends from gold at the top to orange-red at the bottom" width="724"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.card {
    width: 160px;
    height: 100px;
    align-items: center;
    justify-content: center;
    color: #f4e9d8;
    background: #5c4526;
    border: 16px solid #8a6a3a;
}
```

</details>

```css
.card {
    border-image-source: linear-gradient(gold, tomato);
    border-image-slice: 16;
}
```

This is a gradient border, gold at the top and orange-red at the bottom.

**Values**

Any image value on [Image values](../images/image-values.md) works here, as well as `none`:

| Value | What it does | Try |
|---|---|---|
| `none` | uses the ordinary border | `border-image-source: none` |
| a picture: [url()](../images/image-values.md#url) or [image()](../images/image-values.md#image) | cuts the picture into the border. An animated one moves | `border-image-source: url("mymod:textures/gui/jewels.png")` |
| [sprite()](../images/image-values.md#sprite) or [asset()](../images/image-values.md#asset) | the same, with the area they choose. Their own sides aren't used: the [slice](#border-image-slice) cuts it | `border-image-source: asset("mymod:theme", "panel")` |
| a [gradient](../images/gradients.md#linear-gradient) | blends colours round the border | `border-image-source: linear-gradient(90deg, gold, tomato)` |
| [material()](../images/image-values.md#material) | draws what the shader draws, as it moves | `border-image-source: material(mymod:neon)` |
| [image-set()](../images/image-values.md#image-set) | picks the choice that suits the player's scale | `border-image-source: image-set("mymod:textures/gui/jewels.png" 1x)` |
| [cross-fade()](../images/image-values.md#cross-fade) | blends two images into one border | `border-image-source: cross-fade(url("mymod:textures/gui/jewels.png") 50%, linear-gradient(gold, tomato))` |
| [icon()](../images/image-values.md#icon), [shape()](../images/image-values.md#shape), [grid()](../images/image-values.md#grid) or [paint()](../images/image-values.md#paint) | cuts what they draw into the border | `border-image-source: grid(16px, gold, 2px)` |

**For an image with no size of its own, such as a gradient, a grid or a material, make the slice the same number as the
border's width.** CrystalGUI makes such an image as big as the element. With a matching slice, each piece shows the part of
the image that's already there, so the border looks like one unbroken picture:

```css
.card {
    border: 16px solid;
    border-image: linear-gradient(45deg, #ff5f6d, #ffc371, #47cf73, #1fb6ff) 16;
}
```

**How it combines:** a source needs a [slice](#border-image-slice) to look right.

**Default:** `none` · **Inherited:** no · **Animates:** yes. Two gradients blend smoothly:

**Used in:** no guides at the moment

<p><img src="../../../../images/css/reference/borders/border-images/border-image-change.webp" alt="A clip of the pointer moving onto two cards with gold to orange-red borders, then away. The first border gradually turns blue to green. The second gradually turns purple at the bottom and pink at the top. Both turn back when the pointer leaves" width="480"></p>

A picture fades into whatever replaces it, with its pieces staying their own size. Going to or from `none`, it fades
into the ordinary border:

<p><img src="../../../../images/css/reference/borders/border-images/border-image-fade.webp" alt="A clip of the pointer moving onto two cards with the jewel frame, then away. The first frame fades into a gold to orange-red border. The second fades into a plain brown border. Both fade back when the pointer leaves" width="480"></p>

<details>
<summary>The rest of the CSS in these clips</summary>

The cards in the first clip have this CSS:

```css
.card {
    width: 160px;
    height: 100px;
    align-items: center;
    justify-content: center;
    color: #f4e9d8;
    background: #5c4526;
    border: 16px solid #8a6a3a;
    border-image: linear-gradient(90deg, gold, tomato) 16;
    transition: border-image-source 1s;
}
```

The cards in the second clip have this:

```css
.card {
    width: 160px;
    height: 100px;
    align-items: center;
    justify-content: center;
    color: #f4e9d8;
    background: #5c4526;
    border: 16px solid #8a6a3a;
    border-image: url("mymod:textures/gui/jewels.png") 16 round;
    transition: border-image-source 1s;
}
```

</details>

---

## border-image-slice

Says how far in from each edge the image is cut, which makes the nine pieces.

**Always write a slice.** Without one, it's `100%`, so each corner gets the whole picture and the sides get nothing. The
first card here has no slice, and the second has `16`:

<p><img src="../../../../images/css/reference/borders/border-images/no-slice.webp" alt="Two cards. Without a slice, a tiny copy of the whole frame is in each corner and the sides are bare. With 16, the frame goes all the way round" width="480"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.card {
    width: 160px;
    height: 100px;
    align-items: center;
    justify-content: center;
    color: #f4e9d8;
    background: #5c4526;
    border: 16px solid #8a6a3a;
}
```

</details>

```css
.card {
    border-image-source: url("mymod:textures/gui/jewels.png");
    border-image-slice: 16;
}
```

`16` is where the white lines are on [the picture of `jewels.png`](#how-a-picture-is-cut-into-a-border): 16 of **its own pixels** in from each
edge. Each corner piece goes in a corner of the border, each side piece along a side, and the middle is left out.

**Values**

Write one to four of these. [One to four values](../shorthands.md#one-to-four-values) says which sides each one sets.

| Value | What it does | Try |
|---|---|---|
| A number, **without `px`** | cuts that many of the picture's pixels in from the edge | `border-image-slice: 16` |
| A percentage | cuts that much of the picture's width or height in from the edge | `border-image-slice: 33.4%` |
| `fill` | also draws the middle piece, over the element's background. Write it before or after the numbers | `border-image-slice: 16 fill` |

A smaller slice cuts through the jewels, and `fill` brings in the blue middle:

<p><img src="../../../../images/css/reference/borders/border-images/slice.webp" alt="Three cards. With 8, each piece shows only part of a jewel. With 16, the frame has whole jewels. With 16 fill, the frame's blue middle also covers the card" width="724"></p>

**How it combines:** the slice only chooses the pieces. [border-image-width](#border-image-width) chooses how big they're
drawn. With `jewels.png`, a slice of `16` and a `16px` border draw every pixel at its own size.

**Default:** `100%` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## border-image-width

Sets how thick the image is drawn on each side.

<p><img src="../../../../images/css/reference/borders/border-images/width.webp" alt="Three cards. With 8px, the frame is thin and its jewels small. With 1, it's as thick as the border. With 24px, it's thicker than the border and reaches into the card" width="724"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.card {
    width: 160px;
    height: 100px;
    align-items: center;
    justify-content: center;
    color: #f4e9d8;
    background: #5c4526;
    border: 16px solid #8a6a3a;
}
```

</details>

```css
.card {
    border-image: url("mymod:textures/gui/jewels.png") 16 round;
    border-image-width: 24px;
}
```

This draws the frame `24px` thick on a `16px` border, so it reaches `8px` further into the card. The text doesn't move.

**Values**

Write one to four of these, in the same order as the slice:

| Value | What it does | Try |
|---|---|---|
| A number, without `px` | that many times the border's width on that side. `1` is the border's own width | `border-image-width: 1` |
| A length | that thick, in `px`, whatever the border is | `border-image-width: 24px` |
| A percentage | that much of the element's width, for the left and right, or of its height, for the top and bottom | `border-image-width: 10%` |
| `auto` | as thick as the slice, so the picture's pixels are drawn at their own size | `border-image-width: auto` |

- **It doesn't change the element's size,** or move its contents. Only [border-width](borders-and-corners.md#border-width)
  does that.
- **If two sides' widths don't fit in the element,** all four get smaller together.

**How it combines:** a number counts in the border's width, so with no border, it draws nothing.

**Default:** `1` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## border-image-outset

Draws the image further out than the element's edges.

<p><img src="../../../../images/css/reference/borders/border-images/outset.webp" alt="Three cards. With 0, the frame is on the card's edges. With 8px, it's a little outside them all round. With 1, it's a whole border's width outside" width="724"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.card {
    width: 160px;
    height: 100px;
    align-items: center;
    justify-content: center;
    color: #f4e9d8;
    background: #5c4526;
    border: 16px solid #8a6a3a;
}
```

</details>

```css
.card {
    border-image: url("mymod:textures/gui/jewels.png") 16 round;
    border-image-outset: 8px;
}
```

**Values**

Write one to four of these, in the same order as the slice:

| Value | What it does | Try |
|---|---|---|
| A length | moves the image that far out, in `px` | `border-image-outset: 8px` |
| A number, without `px` | that many times the border's width on that side | `border-image-outset: 1` |

Percentages and negative values don't work.

- **The part outside the element takes up no space,** and players can't click it.
- **A container's [overflow](../layout/scrolling-and-resizing.md#overflow) can cut it off.**

**How it combines:** it moves out the picture that [border-image-source](#border-image-source) chooses, and does nothing without one.

**Default:** `0` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## border-image-repeat

Chooses how the four sides and the middle fill their length.

<p><img src="../../../../images/css/reference/borders/border-images/repeat.webp" alt="Four cards with a thick jewel frame. With stretch, each side's jewel is pulled long. With repeat, jewels follow each other and are cut off at the ends. With round, whole jewels fill each side. With space, whole jewels have small gaps between them" width="480"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.card {
    width: 160px;
    height: 100px;
    align-items: center;
    justify-content: center;
    color: #f4e9d8;
    background: #5c4526;
    border: 16px solid #8a6a3a;
}
```

</details>

```css
.card {
    border-image: url("mymod:textures/gui/jewels.png") 16 / 24px;
    border-image-repeat: round;
}
```

**Values**

Write one value, or two: the first for the top and bottom, and the second for the left and right.

| Value | What it does | Try |
|---|---|---|
| `stretch` | pulls one copy of the piece to the whole length | `border-image-repeat: stretch` |
| `repeat` | puts copies side by side, with one in the middle. The ones at the ends can be cut off | `border-image-repeat: repeat` |
| `round` | fits a whole number of copies, making each a little bigger or smaller | `border-image-repeat: round` |
| `space` | fits as many whole copies as there's room for, and spreads the leftover space between them | `border-image-repeat: space` |

- **The corners never repeat.** They're always drawn once.
- **With `fill`, the middle repeats too,** across like the top and down like the sides.
- **CrystalGUI draws at most 512 copies of one piece.** A very small picture on a very big element stops there.

**How it combines:** it only changes how the pieces that the [slice](#border-image-slice) cut are laid out.

**Default:** `stretch` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## Light both edges of a border

The `neon` material was written for a card, not a border. [Combine two
shaders](../images/image-values.md#combine-two-shaders) writes it: a wash of colour, with light that runs round the
card's edges. As a border image, it only lights the **outer** edge, because a material doesn't know there's a border.
It's drawn over the element's whole area, and the border shows the part near the edges.

**Before,** with `neon`:

<p><img src="../../../../images/css/reference/borders/border-images/radius-neon-before.webp" alt="A clip of three cards with glowing borders, with square corners, round ones and a pill. Only the outer edge of each has a bright line of moving light" width="880"></p>

`neon-border` lights both edges. This is its shader, then its material:

```glsl
// assets/mymod/shaders/ui/neon-border.shader
#domain ui

Properties {
    _First  ("First colour", color)  = #0dd9ff   // cyan
    _Second ("Second colour", color) = #8540ff   // violet
    _Third  ("Third colour", color)  = #ff33a1   // pink
    _Inside ("Inside colour", color) = #0f121f   // near black: between the two lines of light
    _Width  ("Border width", float)  = 16        // the same as the border's, in CSS pixels
}

void surface(in CgUiInput i, inout CgUiSurface s) {
    // the wash, as in neon.shader
    float t = CG_TIME * 6.2831853 / 3.36;
    float a = 0.5 + 0.5 * sin(i.param.x * 3.0 + i.param.y * 2.0 + t);
    float b = 0.5 + 0.5 * sin(i.param.y * 3.0 - i.param.x * 2.0 - t);
    vec3 wash = mix(_First.rgb, _Second.rgb, a);
    wash = mix(wash, _Third.rgb, b * 0.7);

    // New: how far this pixel is from each edge of the border
    float outer = cg_ui_edge_distance(i);            // in from the outer edge, as in neon.shader
    float inner = max(_Width - outer, 0.0);          // in from the inner edge
    float near = min(outer, inner);                  // from whichever is closer

    // the light that runs round, as in neon.shader
    vec2 p = (i.param - 0.5) * i.size;
    float turn = atan(p.y, p.x) / 6.2831853 - CG_TIME / 3.36;
    float light = 0.55 + 0.8 * pow(0.5 + 0.5 * cos(turn * 12.566371), 3.0);
    float glow = min((exp(-near / 1.5) + exp(-near / 5.0) * 0.4) * light, 1.0);

    // the light's colour, as in neon.shader
    float c = 0.5 + 0.5 * cos(turn * 6.2831853);
    float d = 0.5 + 0.5 * sin(turn * 6.2831853);
    vec3 rim = mix(_First.rgb, _Second.rgb, c);
    rim = mix(rim, _Third.rgb, d * d);

    vec3 inside = _Inside.rgb + wash * 0.13;
    s.color = vec4(mix(inside, rim, glow) + pow(glow, 6.0) * 0.35, 1.0) * i.color;
    s.premultiplied = false;
}
```

```yaml
# assets/mymod/materials/neon-border.yaml
# material(mymod:neon-border) in CSS names this file, not the .shader. This file then names the shader.
_v: 1                                  # the version of the file's format
shader: mymod:shaders/ui/neon-border.shader
```

```css
.card {
    border: 16px solid;
    border-image: material(mymod:neon-border) 16;
}
```

Most of it is `neon.shader`. These are the changes:

- **`_Width` is how thick the border is,** as a [property](../images/image-values.md#change-a-material-from-css). A
  shader isn't told the border's width, so you say it. **Keep it the same as the border's width.** For a `24px` border,
  write `material(mymod:neon-border, _Width 24) 24`.
- **`outer` is the distance `neon` already measured,** from the outer edge in. `cg_ui_edge_distance(i)` gives it.
- **`inner` is how far the pixel is from the inner edge.** The inner edge is `_Width` in from the outer one, so it's
  `_Width - outer`.
- **`near = min(outer, inner)` is the new idea:** the distance to whichever edge is closer. The light is drawn from
  `near`, so both edges get it.
- **The soft part of the light is narrower than `neon`'s** (`5.0` instead of `11.0`), so the two lines don't run into
  each other in a thin border.

**After,** with `neon-border`. Both lines follow [border-radius](borders-and-corners.md#border-radius), with nothing
more in the shader: the border is bent round the corners after it's drawn, and a line that was `16px` in from the outer
edge stays `16px` in.

<p><img src="../../../../images/css/reference/borders/border-images/radius-neon.webp" alt="The same three cards. Each now has a bright line of moving light along its inner edge as well as its outer one, following the square, round and pill shapes" width="880"></p>

<details>
<summary>The rest of the CSS in these pictures</summary>

The cards before have this CSS:

```css
.card {
    width: 180px;
    height: 110px;
    background: #5c4526;
    border: 16px solid;
    border-image: material(mymod:neon) 16;
}
```

The cards after have this:

```css
.card {
    width: 180px;
    height: 110px;
    background: #5c4526;
    border: 16px solid;
    border-image: material(mymod:neon-border) 16;
}
```

</details>
