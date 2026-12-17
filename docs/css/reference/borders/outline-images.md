---
title: Outline images
description: Every value for drawing an outline with a picture, a gradient or a material.
sidebar_position: 5
kind: reference
---

# Outline images

<!-- remake: python tools/studio/studio.py take css/reference/borders/outline-images -->

**An outline image** is a picture that's drawn as an element's [outline](outlines.md#outline), such as a frame with jewels
in its corners that goes round a card without taking up any of its space. CrystalGUI cuts the picture into pieces, so the
corners stay the same shape while the sides grow with the element. Gradients and
[materials](../images/image-values.md#material) work too. Browsers don't have it: it's CrystalGUI's own, and it's written
like a [border image](border-images.md).

Here is each kind of image as a `16px` outline, outside cards with square corners, round ones and a pill. The nyan frame's
outline is `24px`. **An outline image follows [border-radius](borders-and-corners.md#border-radius):** the straight sides
stay as they are, and at each round corner the image is **bent** round the curve, with nothing cut off.

The jewel frame, a picture cut into pieces:

<p><img src="../../../../images/css/reference/borders/outline-images/radius-jewels.webp" alt="Three brown cards with the jewel frame round their outsides. The first has square corners. On the second, the frame bends round the corners. The third is a pill, with the frame curving round both ends" width="880"></p>

The same frame with its middle filled in. An outline is in front of the element, so the middle covers the whole card:

<p><img src="../../../../images/css/reference/borders/outline-images/radius-jewels-fill.webp" alt="Three cards covered by the jewel frame and its dotted blue middle, with square corners, round ones and a pill. No brown shows" width="880"></p>

A gradient:

<p><img src="../../../../images/css/reference/borders/outline-images/radius-gradient.webp" alt="Three cards with gradient outlines that blend from red through gold and green to blue. The first has square corners, the second round ones, and the third is a pill" width="880"></p>

`energy.webp`, an animated picture with two strands of light that twist round the card:

<p><img src="../../../../images/css/reference/borders/outline-images/radius-energy.webp" alt="A clip of three cards with a metal frame and twisting cyan and pink light round their outsides, with square corners, round ones and a pill" width="880"></p>

`nyan-frame.webp`, with a flying cat on each side:

<p><img src="../../../../images/css/reference/borders/outline-images/radius-nyan.webp" alt="A clip of three cards with the nyan cat frame round their outsides, with square corners, round ones and a pill" width="880"></p>

The `neon-border` material, which [Light both edges of a border](border-images.md#light-both-edges-of-a-border) writes.
It lights both edges of an outline too:

<p><img src="../../../../images/css/reference/borders/outline-images/radius-neon.webp" alt="A clip of three cards with glowing outlines, lit along both edges by moving light, with square corners, round ones and a pill" width="880"></p>

```css
.card {
    outline-width: 16px;
    outline-style: solid;
    outline-offset: 0;
    outline-image: material(mymod:neon-border) 16;
    border-radius: 999px;
}
```

**Two lines in that CSS matter as much as the image.** [outline-width](outlines.md#outline-width) says how thick the
outline is, and `outline-image` doesn't set it. [outline-offset](outlines.md#outline-offset) is `0` because CrystalGUI's
default CSS rules, called built-in styles, start every outline `2px` inside the element's edges.

<details>
<summary>The rest of the CSS in these pictures</summary>

The cards are on a dark background. Each label is the CSS that's different in that panel.

The cards in the first row have this CSS:

```css
.card {
    width: 180px;
    height: 110px;
    background: #5c4526;
    outline-width: 16px;
    outline-style: solid;
    outline-offset: 0;
    outline-image: url("mymod:textures/gui/jewels.png") 16 round;
}
```

The cards in the second row have this CSS:

```css
.card {
    width: 180px;
    height: 110px;
    background: #5c4526;
    outline-width: 16px;
    outline-style: solid;
    outline-offset: 0;
    outline-image: url("mymod:textures/gui/jewels.png") 16 fill round;
}
```

The cards in the third row have this CSS:

```css
.card {
    width: 180px;
    height: 110px;
    background: #5c4526;
    outline-width: 16px;
    outline-style: solid;
    outline-offset: 0;
    outline-image: linear-gradient(45deg, #ff5f6d, #ffc371, #47cf73, #1fb6ff) 16;
}
```

The cards in the fourth row have this CSS:

```css
.card {
    width: 180px;
    height: 110px;
    background: #5c4526;
    outline-width: 16px;
    outline-style: solid;
    outline-offset: 0;
    outline-image: url("mymod:textures/gui/energy.webp") 16 round;
}
```

The cards in the fifth row have this CSS:

```css
.card {
    width: 180px;
    height: 110px;
    background: #5c4526;
    outline-width: 24px;
    outline-style: solid;
    outline-offset: 0;
    outline-image: url("mymod:textures/gui/nyan-frame.webp") 24 round;
    image-rendering: pixelated;
}
```

The cards in the sixth row have this CSS:

```css
.card {
    width: 180px;
    height: 110px;
    background: #5c4526;
    outline-width: 16px;
    outline-style: solid;
    outline-offset: 0;
    outline-image: material(mymod:neon-border) 16;
}
```

</details>

---

## Border image or outline image

Both cut an image into nine pieces in the same way, repeat its sides in the same way and bend round the same corners. They
differ in what they do to the element.

**A border image takes up space, and an outline image doesn't.** Each of these cards has a picture of a cottage inside it,
which fills the space that's left. The first has no frame. The second has the jewel frame as a
[border image](border-images.md#border-image), so the cottage gets smaller. The third has it as an
[outline image](#outline-image), so the cottage stays the same size and the frame goes round the outside:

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
| How thick it is | [border-width](borders-and-corners.md#border-width), or [border-image-width](border-images.md#border-image-width) | [outline-width](outlines.md#outline-width), or [outline-image-width](#outline-image-width) |
| Where it goes | inside the element's edges. [border-image-outset](border-images.md#border-image-outset) moves it out | where [outline-offset](outlines.md#outline-offset) says, in or out |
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
| [outline-image](#outline-image) | sets all four of the others in one line |
| [outline-image-source](#outline-image-source) | chooses the picture |
| [outline-image-slice](#outline-image-slice) | says where to cut it, if at all |
| [outline-image-width](#outline-image-width) | sets how thick the pieces are drawn |
| [outline-image-repeat](#outline-image-repeat) | chooses how the sides fill their length |

There is no outset property: [outline-offset](outlines.md#outline-offset) moves an outline image, as it moves any outline.

In the examples, `.card` has this outline, so the picture has a width to be drawn in. The brown line shows wherever there's
no image:

```css
.card {
    width: 160px;
    height: 100px;
    align-items: center;
    justify-content: center;
    color: #f4e9d8;
    background: #5c4526;
    outline: 16px solid #8a6a3a;
    outline-offset: 0;
}
```

**Write `outline` first and `outline-image` after it.** [outline](outlines.md#outline) removes any outline image.

---

## outline-image

Draws the outline with an image, written in one line.

```css
.card {
    outline: 16px solid #8a6a3a;
    outline-offset: 0;
    outline-image: url("mymod:textures/gui/jewels.png") 16 round;
}
```

This cuts `jewels.png` 16 pixels in from each edge, draws the pieces round the card in place of its brown outline, and
repeats the small jewels along each side.

**Values**

Write `none`, or these parts with spaces between them:

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Source** | the [image](#outline-image-source) | `none` | `url("mymod:textures/gui/jewels.png")` |
| **Slice** | [where to cut it](#outline-image-slice) | `none`, so it isn't cut | `16` |
| **Width** | [how thick to draw it](#outline-image-width). Write it after the slice and a `/` | `1`, the outline's own width | `16 / 8px` |
| **Repeat** | [how the sides fill their length](#outline-image-repeat) | `stretch` | `round` |

- **The source and the repeat can go anywhere in the line.** The slice has to come before the `/`.

**A picture with no slice stretches over the element,** as [the first card of the slice](#outline-image-slice) does.
Use that for a picture that doesn't need cutting. [outline](outlines.md#outline) doesn't take a picture, and it puts all
of these back.

---

### How a picture is cut into an outline

It's cut as a border image is. This is `jewels.png`, a picture 48 pixels wide and 48 tall, five times as big, with its
pixels counted along the edges. A slice of `16` cuts along the white lines, which makes nine pieces: four corners, four
sides and a middle:

<p><img src="../../../../images/css/reference/borders/border-images/jewels-png.webp" alt="jewels.png enlarged, with its pixels numbered 0, 16, 32 and 48 along the top and left. White lines cut it into nine squares. The corners are red jewels on gold, each side has a small gold jewel on brown between two gold lines, and the middle is dotted blue" width="340"></p>

[How a picture is cut into a border](border-images.md#how-a-picture-is-cut-into-a-border) shows `energy.webp` and
`nyan-frame.webp` the same way.

---

### How outline-image behaves

**How it combines:** `outline-image` is a [shorthand](../shorthands.md). It always sets all four properties, so parts you
leave out go back to the values in the table. It doesn't set [outline-width](outlines.md#outline-width),
[outline-color](outlines.md#outline-color) or [outline-offset](outlines.md#outline-offset).

- **It takes the place of the ordinary outline.** [outline-color](outlines.md#outline-color) doesn't show while the image
  does, and [outline-style](outlines.md#outline-style) set to `none` doesn't remove the image.
- **It's drawn last,** in front of the element's background, contents and [overlay](../images/overlays.md#overlay).
- **An element has one outline.** CrystalGUI's built-in styles draw one round an element that players reach with Tab. Your
  outline image replaces it, so show players where they are in another way, such as a different image while
  it has [keyboard focus](../../core/06-style-hovered-pressed-and-disabled-states.md).
- **It takes up no space,** and players can't click the part outside the element.
- **A container's [overflow](../layout/scrolling-and-resizing.md#overflow) can cut it off.**
- **It follows [border-radius](borders-and-corners.md#border-radius),** with each curve grown or shrunk by the offset and
  the width. A square corner stays square.
- **It follows [clip-path](../images/masks-and-clipping.md#clip-path),** going round the area that shows.
- **While a cut picture is loading, nothing shows.** If it can't be read, you see the ordinary outline.

[outline-offset](outlines.md#outline-offset) moves the whole image. With `-16px`, a `16px` outline image is just inside the
element, as a border image would be. With `0`, it's just outside, and with `8px`, there's a gap:

<p><img src="../../../../images/css/reference/borders/outline-images/offset.webp" alt="Three cards with the jewel frame: inside the card's edges, just outside them, and outside them with a gap" width="750"></p>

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
    outline: 16px solid #8a6a3a;
    outline-offset: 0;
}
```

</details>

**Default:** `none` · **Inherited:** no · **Animates:** only [the source](#outline-image-source)

**Used in:** no guides at the moment

---

## outline-image-source

Chooses the image that draws the outline.

With `none`, the card has its ordinary brown outline. Then the jewel frame, and a gradient:

<p><img src="../../../../images/css/reference/borders/outline-images/source.webp" alt="Three cards. The first has a plain brown outline. The second has the jewel frame, with its small jewels stretched long. The third has an outline that blends from gold at the top to orange-red at the bottom" width="750"></p>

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
    outline: 16px solid #8a6a3a;
    outline-offset: 0;
}
```

</details>

```css
.card {
    outline-image-source: linear-gradient(gold, tomato);
    outline-image-slice: 16;
}
```

**Values**

Any image value on [Image values](../images/image-values.md) works here, as well as `none`:

| Value | What it does | Try |
|---|---|---|
| `none` | uses the ordinary outline | `outline-image-source: none` |
| a picture: [url()](../images/image-values.md#url) or [image()](../images/image-values.md#image) | draws the picture. An animated one moves | `outline-image-source: url("mymod:textures/gui/jewels.png")` |
| [sprite()](../images/image-values.md#sprite) or [asset()](../images/image-values.md#asset) | draws the area they choose. Without an outline slice, their own sides stretch it | `outline-image-source: asset("crystalgui:ore", "focus-ring")` |
| a [gradient](../images/gradients.md#linear-gradient) | blends colours over the outline | `outline-image-source: linear-gradient(90deg, gold, tomato)` |
| [material()](../images/image-values.md#material) | draws what the shader draws, as it moves | `outline-image-source: material(mymod:neon-border)` |
| [image-set()](../images/image-values.md#image-set) | picks the choice that suits the player's scale | `outline-image-source: image-set("mymod:textures/gui/jewels.png" 1x)` |
| [cross-fade()](../images/image-values.md#cross-fade) | blends two images into one | `outline-image-source: cross-fade(url("mymod:textures/gui/jewels.png") 50%, linear-gradient(gold, tomato))` |
| [icon()](../images/image-values.md#icon), [shape()](../images/image-values.md#shape), [grid()](../images/image-values.md#grid) or [paint()](../images/image-values.md#paint) | draws what they draw | `outline-image-source: grid(16px, gold, 2px)` |

**For an image with no size of its own, such as a gradient or a material, cut it by the same number as the outline's
width.** CrystalGUI makes such an image as big as the outline, so each piece shows the part that's already there.

**How it combines:** on its own, the source isn't cut, so it covers the element as well as the outline. Add a
[slice](#outline-image-slice) to draw it round the edges only.

**Default:** `none` · **Inherited:** no · **Animates:** yes

**Used in:** no guides at the moment

---

### How a change of source looks

Two gradients blend smoothly. Here the first outline turns from gold and orange-red to blue and green, and the second to
purple and pink:

<p><img src="../../../../images/css/reference/borders/outline-images/change.webp" alt="A clip of the pointer moving onto two cards with gold to orange-red outlines, then away. The first turns blue to green. The second turns purple and pink. Both turn back when the pointer leaves" width="500"></p>

A picture fades into whatever replaces it. Going to `none`, it fades into the ordinary outline:

<p><img src="../../../../images/css/reference/borders/outline-images/fade.webp" alt="A clip of the pointer moving onto two cards with the jewel frame, then away. The first frame fades into a gold to orange-red outline. The second fades into a plain brown outline. Both fade back when the pointer leaves" width="500"></p>

A [transition](../motion/transitions.md#transition) can also draw the change with a material of your own, such as
`mymod:wipe`, which sweeps the new image across:

<p><img src="../../../../images/css/reference/borders/outline-images/wipe.webp" alt="A clip of the pointer moving onto a card with a gold to orange-red outline. A leaning line sweeps across, leaving a purple and pink outline behind. The outline goes back when the pointer leaves" width="250"></p>

```css
.card:hover {
    outline-image-source: linear-gradient(0deg, #8540ff, #ff33a1);
    transition: outline-image-source 1s material(mymod:wipe);
}
```

<details>
<summary>The rest of the CSS in these clips</summary>

The cards in the first and third clips have this CSS:

```css
.card {
    width: 160px;
    height: 100px;
    align-items: center;
    justify-content: center;
    color: #f4e9d8;
    background: #5c4526;
    outline-width: 16px;
    outline-style: solid;
    outline-offset: 0;
    outline-image: linear-gradient(90deg, gold, tomato) 16;
    transition: outline-image-source 1s;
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
    outline: 16px solid #8a6a3a;
    outline-offset: 0;
    outline-image: url("mymod:textures/gui/jewels.png") 16 round;
    transition: outline-image-source 1s;
}
```

</details>

---

## outline-image-slice

Says how far in from each edge the image is cut into nine pieces, if it's cut at all.

All four cards have `jewels.png` as their source. With `none`, the whole picture is stretched over the card and its
outline, so it covers the word. With `8`, each piece shows only part of a jewel. With `16`, the frame has whole jewels, stretched long.
`16 fill` also draws the middle piece, over the card:

<p><img src="../../../../images/css/reference/borders/outline-images/slice.webp" alt="Four cards. With none, one big stretched copy of the picture covers the card. With 8, each piece of the frame shows part of a jewel. With 16, the frame has whole jewels, stretched long, round the card. With 16 fill, the blue middle also covers the card" width="500"></p>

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
    outline: 16px solid #8a6a3a;
    outline-offset: 0;
}
```

</details>

```css
.card {
    outline-image-source: url("mymod:textures/gui/jewels.png");
    outline-image-slice: 16;
}
```

`16` is where the white lines are on [the picture of `jewels.png`](#how-a-picture-is-cut-into-an-outline): 16 of **its own
pixels** in from each edge.

**Values**

Write `none`, or one to four of these. [One to four values](../shorthands.md#one-to-four-values) says which sides each one
sets.

| Value | What it does | Try |
|---|---|---|
| `none` | doesn't cut the picture. It stretches whole over the area inside the outline's outer edge, following the corners | `outline-image-slice: none` |
| A number, **without `px`** | cuts that many of the picture's pixels in from the edge | `outline-image-slice: 16` |
| A percentage | cuts that much of the picture's width or height in from the edge | `outline-image-slice: 33.4%` |
| `fill` | also draws the middle piece, over the element. Write it before or after the numbers | `outline-image-slice: 16 fill` |

- **With `none`, the width and repeat do nothing.** There are no pieces to size or repeat.

**How it combines:** the slice only chooses the pieces. [outline-image-width](#outline-image-width) chooses how big they're
drawn.

**Default:** `none` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## outline-image-width

Sets how thick the pieces are drawn on each side.

On a `16px` outline, `8px` is thinner than the outline and leaves a gap next to the card. `1` is as thick as the outline.
`24px` is thicker, so it reaches over the card's edges:

<p><img src="../../../../images/css/reference/borders/outline-images/width.webp" alt="Three cards. With 8px, the frame is thin, with a gap between it and the card. With 1, it meets the card's edges. With 24px, it's thick and covers the edges of the card" width="750"></p>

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
    outline: 16px solid #8a6a3a;
    outline-offset: 0;
}
```

</details>

```css
.card {
    outline-image: url("mymod:textures/gui/jewels.png") 16 round;
    outline-image-width: 24px;
}
```

**Values**

Write one to four of these, in the same order as the slice:

| Value | What it does | Try |
|---|---|---|
| A number, without `px` | that many times [outline-width](outlines.md#outline-width). `1` is the outline's own width | `outline-image-width: 1` |
| A length | that thick, in `px`, whatever the outline is | `outline-image-width: 24px` |
| A percentage | that much of the outline's whole width, for the left and right, or height, for the top and bottom | `outline-image-width: 10%` |
| `auto` | as thick as the slice, so the picture's pixels are drawn at their own size | `outline-image-width: auto` |

- **The pieces are drawn from the outline's outer edge inwards.** The outer edge is set by
  [outline-width](outlines.md#outline-width) and [outline-offset](outlines.md#outline-offset), not by this property.

**How it combines:** a number counts in [outline-width](outlines.md#outline-width), so **with no outline width, a cut image
draws nothing.** Set `outline-width`, or give a length here.

**Default:** `1` · **Inherited:** no · **Animates:** no. A changing `outline-width` makes a numbered width change with it

**Used in:** no guides at the moment

---

## outline-image-repeat

Chooses how the four sides and the middle fill their length.

With `stretch`, each side's jewel is pulled long. With `repeat`, the ones at the ends can be cut off. With `round`, whole
jewels fill each side, and with `space`, they have gaps between them:

<p><img src="../../../../images/css/reference/borders/outline-images/repeat.webp" alt="Four cards with a thick jewel frame. With stretch, each side's jewel is pulled long. With repeat, jewels follow each other and are cut off at the ends. With round, whole jewels fill each side. With space, whole jewels have small gaps between them" width="528"></p>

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
    outline: 16px solid #8a6a3a;
    outline-offset: 0;
}
```

</details>

```css
.card {
    outline-width: 24px;
    outline-style: solid;
    outline-image: url("mymod:textures/gui/jewels.png") 16;
    outline-image-repeat: round;
}
```

**Values**

Write one value, or two: the first for the top and bottom, and the second for the left and right.

| Value | What it does | Try |
|---|---|---|
| `stretch` | pulls one copy of the piece to the whole length | `outline-image-repeat: stretch` |
| `repeat` | puts copies side by side, with one in the middle. The ones at the ends can be cut off | `outline-image-repeat: repeat` |
| `round` | fits a whole number of copies, making each a little bigger or smaller | `outline-image-repeat: round` |
| `space` | fits as many whole copies as there's room for, and spreads the leftover space between them | `outline-image-repeat: space` |

- **The corners never repeat.** They're always drawn once.
- **With `fill`, the middle repeats too.**
- **CrystalGUI draws at most 512 copies of one piece.**

**How it combines:** it only changes how the pieces that the [slice](#outline-image-slice) cut are laid out.

**Default:** `stretch` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment
