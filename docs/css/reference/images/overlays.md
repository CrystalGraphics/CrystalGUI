---
title: Overlays
description: Every value for drawing images in front of an element.
sidebar_position: 3
kind: reference
---

# Overlays

<!-- remake: python tools/studio/studio.py take css/reference/images/overlays -->

An **overlay** is an image that's drawn in front of an element's contents. A background goes behind the contents
instead. For example, the tick in a checkbox is an overlay, and the coloured square behind it is a background.

Two other features hide part of an element or its contents, like cutting a shape out of paper. A **mask** uses an image
to choose what to hide. **`clip-path`** cuts off everything outside a rectangle, which can have round corners, or outside a circle, an oval or a shape with straight sides. Neither
of them changes an element's size, or moves the elements around it. [A mask](masks-and-clipping.md#mask) and [clip-path](masks-and-clipping.md#clip-path) have a page of their own.

An overlay can move. Each card here has a different one on the same screenshot of a moon gate: a magic circle that
turns, cherry petals that fall, a target that locks on, and a shield of hexagons. Each is a
[material](image-values.md#material), which is a small program of your own, called a shader, that draws the image:

<p><img src="../../../../images/css/reference/images/overlays/overview.webp" alt="A clip of four screenshots of a moon gate, each with something moving in front. The first has a glowing blue circle with two triangles turning inside it. The second has pink petals falling. The third has a gold target with corners that move in and out, spinning dashes and a line sweeping down. The fourth has a blue dome made of hexagons, with light spreading across it" width="880"></p>

<details>
<summary>The rest of the CSS in this clip</summary>

Each card has a picture of a moon gate, and this CSS:

```css
.card {
    width: 180px;
    height: 120px;
}
```

</details>

| Property | What it does |
|---|---|
| [overlay](#overlay) | draws one or more images in front of an element's contents |
| [overlay-origin](#overlay-origin) | chooses how much of the element the overlay can use |
| [overlay-size](#overlay-size) | stretches the overlay, or keeps its shape |
| [overlay-position](#overlay-position) | chooses where the overlay goes, if it doesn't fill its area |
| [overlay-tint](#overlay-tint) | changes the colours of pictures and icons in the overlay |

To draw an outline or a glow round an overlay picture, see [Picture effects](effects.md).

In the examples, `.card` is an element with other elements inside it.

- **The overlay's area** is the part of the element that the image can use. Normally, that's
  the whole element, including its border.
- **Solid** means you can't see through something at all. **See-through** means you can see at least partly through it.
- **A [stacking context](../layout/position-and-stacking.md#stacking-contexts)** is an element whose contents are layered as one group. Elements
  outside the group can be in front of it or behind it, but not between its contents.

For lengths and colours, see [Units](../values/units.md) and [Colours](../values/colours.md).

---

## overlay

Draws one or more images in front of an element's contents.

The same see-through colour is behind the words in the first card, and in front of them in the second:

<p><img src="../../../../images/css/reference/images/overlays/overlay-or-background.webp" alt="Two dark red cards with the words Moon gate. With background, the words are bright white. With overlay, they're very hard to see, because the colour is in front of them" width="480"></p>

<details>
<summary>The rest of the CSS in these pictures</summary>

Each label is the CSS that's different in that panel. The cards are on a dark background. Most of them also have a
screenshot of Minecraft, either as their background or inside them. Unless the page gives other CSS below a picture, the
card has this CSS too. Some have the words *Moon gate* inside:

```css
.card {
    width: 150px;
    height: 100px;
    align-items: center;
    justify-content: center;
    color: #ffffff;
}
```

</details>

These cards have a picture of a moon gate. The first has no overlay. The second has a see-through black colour, and the
third has a gradient that gets darker towards the bottom. The last has a grid in front of a gradient. At the moment, its
squares are [smaller than they should be](image-values.md#grid). Each overlay covers the picture and the
words:

<p><img src="../../../../images/css/reference/images/overlays/overlay.webp" alt="Four pictures of a moon gate with the words Moon gate. The first has its usual colours. The second is darker all over. The third gets darker towards the bottom. The last also has thin, pale lines in front of the darker part" width="480"></p>

```css
.card {
    overlay: linear-gradient(to bottom, transparent 50%, #00000099);
}
```

This makes the bottom half of the card darker, along with everything on it. It gets darker towards the bottom.

**Values**

`none` removes the overlay. Otherwise, use any image from
[background-image](backgrounds.md#background-image). **To use several, put commas between them. The first
one is in front.** You can also use one colour, as a hex colour or with `rgb()`, but not a colour name:

| Value | What it does | Try |
|---|---|---|
| `none` | removes the overlay | `overlay: none` |
| One image | draws that image | `overlay: shape("checkmark")` |
| Several images | draws them all, with the first one in front | `overlay: grid(16px, #ffffff22), linear-gradient(transparent, #00000099)` |
| A colour | covers the overlay's area with that colour. Use a see-through one, or it hides everything behind it | `overlay: #00000066` |

**How it combines:** CrystalGUI draws the background first, then the border, the contents, the overlay and the outline.
So the overlay is in front of everything except the outline, and the elements in the next point.

- **Some elements inside are drawn in front of the overlay:** ones with `position: absolute`, and ones that are stacking
  contexts, such as elements with a [z-index](../layout/position-and-stacking.md#z-index), a [transform](../motion/transforms.md#transform) or an [opacity](filters.md#opacity) below `1`. If their `z-index` is negative,
  they're behind it. To put the overlay in front of them all, add [isolation:
  isolate](../layout/position-and-stacking.md#isolation) to the element with the overlay.
  Here, the gold circle has `position: absolute`, so it's in front of the first overlay. The second card has
  `isolation: isolate`, so its overlay is in front of the circle too:

  <p><img src="../../../../images/css/reference/images/overlays/overlay-isolation.webp" alt="Two dark pictures of a moon gate. In the first, a gold circle in the corner is bright, because it's in front of the overlay. In the second, with isolation: isolate, the circle is dark, because it's behind the overlay" width="480"></p>

- **Enlarged pictures keep sharp pixels,** and shrunk ones are smoothed.
  [image-rendering](image-values.md#image-rendering) can change either.
- **Players can still use what's behind it.** If they click the overlay, the click goes to the element or its contents.
- **An [icon()](image-values.md#icon) or [shape()](image-values.md#shape) uses the element's
  [color](../text/effects.md#color),** unless you choose a colour in `icon()`. In an icon, that's only the parts that
  use `currentColor`. **At the moment, this only works if it's the only image.** In a list, or while one overlay fades
  into another, those parts and shapes are white.
  The tick and the bin are gold, like `color`. The last bin has its own colour, so it's light blue:

  <p><img src="../../../../images/css/reference/images/overlays/overlay-colour.webp" alt="Three grey cards. The first has a gold tick. The second has a gold bin. The third has a light blue bin" width="724"></p>

- **Round corners cut the overlay off,** as they cut the background. An image bigger than the element, such as one with
  [overlay-size](#overlay-size): `cover`, reaches past square corners unless [overflow](../layout/scrolling-and-resizing.md#overflow) is `hidden`.
  Each of these cards has a see-through heart as its overlay, which reaches past the first one's top and bottom.
  `overflow: hidden` cuts that off in the second, and the third's round corners cut the heart off too:

  <p><img src="../../../../images/css/reference/images/overlays/overlay-corners.webp" alt="Three cards, each with a see-through red heart over it. On the first, the heart sticks out above and below the card. On the second, it's cut off at the card's edges. The third has round corners, and the heart is cut off along them" width="724"></p>

- **If CrystalGUI can't use one of the images, it skips the whole line.** The log has a message that ends with
  `which the property does not take — skipping declaration`.

<details>
<summary>The rest of the CSS in the pictures with a gold circle</summary>

In the pictures with the gold circle, both here and in [clip-path](masks-and-clipping.md#clip-path), the card has a picture of a moon
gate, and this CSS. The gold circle is `.corner`, which is inside the card:

```css
.card {
    width: 150px;
    height: 100px;
    align-items: center;
    justify-content: center;
    color: #ffffff;
}

.corner {
    position: absolute;
    right: 8px;
    top: 8px;
    width: 28px;
    height: 28px;
    border-radius: 50%;
    background: gold;
}
```

</details>

**Default:** `none` · **Inherited:** no · **Animates:** yes, in the same way as
[background-image](backgrounds.md#background-image)

In this clip, the cards are blue, and they start with the same see-through black overlay. The label is the CSS for while
the mouse is over the card. In the first, the black gradually turns orange. In the second, it fades out. When the mouse
leaves, both gradually go back:

<p><img src="../../../../images/css/reference/images/overlays/overlay-change.webp" alt="A clip of the mouse moving onto two dark blue cards, then away. The first card gradually turns orange-brown. The second gradually turns bright blue, and its words turn white. Both gradually go back when the mouse leaves" width="480"></p>

<details>
<summary>The rest of the CSS in this clip</summary>

Both cards have this CSS:

```css
.card {
    width: 150px;
    height: 100px;
    align-items: center;
    justify-content: center;
    color: #ffffff;
    overlay: #000000aa;
    transition: overlay 1s;
}
```

</details>

**Used in:** [Use overlays, masks and clip-path to draw over elements or cut them into
shapes](../../styling/draw-and-cut-shapes-with-overlays-masks-and-clip-path.md) and [Add icons](../../styling/icons.md)

---

## overlay-origin

Chooses how much of the element the overlay can use.

These overlays are blue at the top and red at the bottom. The first covers the brown border. The second only reaches the
inside of the border. The last one also stays inside the padding:

<p><img src="../../../../images/css/reference/images/overlays/overlay-origin.webp" alt="Three cards with a thick brown border and a see-through overlay that goes from blue to red. With border-box, the overlay covers the border too. With padding-box, it fills the space inside the border. With content-box, it's smaller, with a gap between it and the border" width="724"></p>

<details>
<summary>The rest of the CSS in this picture</summary>

Each card has a picture of a moon gate, and this CSS:

```css
.card {
    width: 150px;
    height: 100px;
    padding: 14px;
    border: 10px solid #5c4526;
    overlay: linear-gradient(#3f8fd9cc, #c9482bcc);
}
```

</details>

```css
.card {
    padding: 12px;
    overlay: icon("crystalgui:trash");
    overlay-origin: content-box;
}
```

The icon stays inside the card's padding, so it's at least `12px` from each side.

**Values**

| Value | Where the overlay's area is | Try |
|---|---|---|
| `border-box` | the whole element, including its border and padding | `overlay-origin: border-box` |
| `padding-box` | inside the border. It includes the padding | `overlay-origin: padding-box` |
| `content-box` | inside both the border and the padding, where the contents go | `overlay-origin: content-box` |

**How it combines:** [overlay-size](#overlay-size) and [overlay-position](#overlay-position) use this area. It has
no effect without an [overlay](#overlay).

**Default:** `border-box` · **Inherited:** no · **Animates:** no

**Used in:** [Add icons](../../styling/icons.md)

---

## overlay-size

Chooses whether the overlay stretches to fill its area, or keeps its shape.

These cards use `badge.png`, a picture 32 pixels wide and 32 tall. Here it is, four times as big, with its pixels
counted along the edges. Its corners are see-through, so you see the dark background there:

<p><img src="../../../../images/css/reference/images/overlays/badge-png.webp" alt="badge.png enlarged, with its pixels numbered 0, 8, 16, 24 and 32 along the top and left. It's a blue shield with a pale border and a gold star in the middle" width="196"></p>

The card is wider than it is tall, so `100% 100%` stretches the badge. `contain` fits all of it inside, and `cover` fills
the card. `auto` uses its own size, 32 by 32:

<p><img src="../../../../images/css/reference/images/overlays/overlay-size.webp" alt="Four pictures of a moon gate with a blue badge in front. With 100% 100%, the badge is stretched wide. With contain, all of it fits. With cover, it's wide enough for the card, and its top and bottom are cut off. With auto, it's small" width="480"></p>

<details>
<summary>The rest of the CSS in this picture</summary>

Each card has a picture of a moon gate, and this CSS. [clip-path](masks-and-clipping.md#clip-path) cuts off the parts of the badge that go past the card:

```css
.card {
    width: 150px;
    height: 100px;
    overlay: image("mymod:textures/gui/badge.png");
    clip-path: inset(0);
}
```

</details>

```css
.card {
    overlay: image("mymod:textures/gui/badge.png");
    overlay-size: contain;
}
```

The picture is as big as it can be inside the card, but it isn't stretched.

**Values**

| Value | What it does | Try |
|---|---|---|
| `100% 100%` | stretches the image to fill its area. Icons and shapes don't stretch, so they go in the middle | `overlay-size: 100% 100%` |
| `contain` | makes the image as big as it can be without changing its shape or going outside its area | `overlay-size: contain` |
| `cover` | makes the image big enough to cover its whole area, without changing its shape. Parts of it can go outside the area | `overlay-size: cover` |
| `auto` | uses the image's own size. It can be smaller or bigger than its area | `overlay-size: auto` |
| one or two lengths or percentages | the width, then the height, as in [background-size](backgrounds.md#background-size). One alone keeps the image's shape. This works on any image | `overlay-size: 24px` |

**How it combines:** `contain`, `cover` and `auto` only change images that have a size of their own:

| Image | Its own size |
|---|---|
| `image()` and `sprite()` | the size of the area you choose. If you don't choose one, it's the picture size you give, or the picture's real size. Each pixel is `1px` |
| `asset()` | the size of that picture in the sheet. Each pixel is `1px` |
| `icon()` | the `width` and `height` in its SVG file, such as `16` |

Everything else always fills the area, including colours, gradients, shapes, grids, `paint()`, `cross-fade()` and lists
of images.

- **A picture that looks blocky when it's enlarged** can be smoothed with
  [image-rendering](image-values.md#image-rendering).
- **If the image doesn't fit exactly,** [overlay-position](#overlay-position) chooses where it goes. With `cover`, it
  chooses which part goes outside the area.
- **Parts that go outside the element still show,** unless the element has `overflow: hidden` or round corners.

**Default:** `100% 100%` · **Inherited:** no · **Animates:** no

**Used in:** [Use overlays, masks and clip-path to draw over elements or cut them into
shapes](../../styling/draw-and-cut-shapes-with-overlays-masks-and-clip-path.md) and [Add icons](../../styling/icons.md)

---

## overlay-position

Chooses where the overlay goes in its area, if it isn't exactly the same size.

Each small badge goes where its label says. Two of the corners use percentages instead of words:

<p><img src="../../../../images/css/reference/images/overlays/overlay-position.webp" alt="Nine pictures of a moon gate, each with a small blue badge. The badges are in the top left corner, at the top, in the top right corner, on the left, in the middle, on the right, in the bottom left corner, at the bottom, and in the bottom right corner" width="724"></p>

<details>
<summary>The rest of the CSS in this picture</summary>

Each card has a picture of a moon gate, and this CSS:

```css
.card {
    width: 150px;
    height: 100px;
    overlay: image("mymod:textures/gui/badge.png");
    overlay-size: auto;
}
```

</details>

```css
.card {
    overlay: icon("crystalgui:trash");
    overlay-size: auto;
    overlay-position: top right;
}
```

The icon is in the card's top-right corner, at its own size.

**Values**

Write one value, or two with a space between them. Across comes first, then down:

| Value | What it does | Try |
|---|---|---|
| `left`, `right` | puts the overlay on that side | `overlay-position: left` |
| `top`, `bottom` | puts the overlay at the top or bottom | `overlay-position: bottom` |
| `center` | puts the overlay in the middle, either across or down | `overlay-position: center` |
| a length or percentage | that far across, or down for the second. [background-position](backgrounds.md#background-position) says what a percentage measures | `overlay-position: 75% 8px` |
| a side and a length | that far in from that side | `overlay-position: right 4px top 4px` |

- **With one value,** the direction that you leave out is `center`. `top` and `bottom` set how far down it is. Any other
  value sets how far across it is.
- **With two values,** you can write the words in either order, so `top right` and `right top` are the same. If you only
  use percentages, the first sets how far across it is, and the second sets how far down.

**How it combines:** with [overlay-size: 100% 100%](#overlay-size), it has no effect, because the overlay fills its whole
area. It also has no effect on images that always fill their area, such as gradients.

**Default:** `center` · **Inherited:** no · **Animates:** no

**Used in:** [Use overlays, masks and clip-path to draw over elements or cut them into
shapes](../../styling/draw-and-cut-shapes-with-overlays-masks-and-clip-path.md) and [Add icons](../../styling/icons.md)

---

## overlay-tint

Changes the colours of the pictures and icons in an overlay. It works like looking at them through coloured glass.

Grey makes the badge darker. Gold has no blue in it, so it removes all of the badge's blue. The see-through colour makes
the badge see-through. The moon gate behind it stays the same:

<p><img src="../../../../images/css/reference/images/overlays/overlay-tint.webp" alt="Four pictures of a moon gate with a badge in front. The first badge has its usual colours. The second is darker. In the third, the blue parts are green, and the star is orange. You can see the moon gate through the last one" width="480"></p>

<details>
<summary>The rest of the CSS in this picture</summary>

Each card has a picture of a moon gate, and this CSS:

```css
.card {
    width: 150px;
    height: 100px;
    overlay: image("mymod:textures/gui/badge.png");
    overlay-size: contain;
}
```

</details>

```css
.card {
    overlay: image("mymod:textures/gui/badge.png");
}

.card:hover {
    overlay-tint: #bbbbbb;
}
```

While players point at the card, the picture is darker.

**Values**

| Value | What it does | Try |
|---|---|---|
| White | doesn't change the overlay | `overlay-tint: white` |
| A grey | makes the overlay darker. Black makes it completely black | `overlay-tint: #888888` |
| Another colour | keeps the red, green and blue that the colour has, and reduces the rest. For example, `red` removes all the green and blue | `overlay-tint: gold` |
| A see-through colour | also makes the overlay more see-through | `overlay-tint: #ffffff80` |

A tint can't make an overlay brighter. You can use any colour except `currentcolor`. You can't use `none`, so use
`white` to remove a tint.

**How it combines:** CrystalGUI multiplies each colour in the overlay by the tint.

- **It only changes `image()`, `sprite()`, `asset()` and `icon()`.** Colours, gradients, shapes, grids and `paint()`
  stay the same. In a list or a `cross-fade()`, it changes each image that it can.
- **It changes all of an icon's colours,** including the parts that use `currentColor`.
  [background-tint](backgrounds.md#background-tint) only changes those parts, unless you use `monochrome`.

**Default:** white (`#ffffff`) · **Inherited:** no · **Animates:** yes

**Used in:** no guides at the moment
