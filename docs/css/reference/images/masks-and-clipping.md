---
title: Masks and clipping
description: Every value for hiding part of an element with a mask or clip-path.
sidebar_position: 4
kind: reference
---

# Masks and clipping

<!-- remake: python tools/studio/studio.py take css/reference/images/masks-and-clipping -->

Two features hide part of an element or its contents, like cutting a shape out of paper. A **mask** uses an image
to choose what to hide. **[clip-path](#clip-path)** cuts off everything outside a rectangle, which can have round corners, or outside a circle, an oval or a shape you draw. Neither
of them changes an element's size, or moves the elements around it.

Here's the same picture of a fountain with each one, and with an [overlay](overlays.md#overlay), which draws in front
instead. The overlay is a gradient that darkens it towards the bottom. The
mask is `heart.png`, a picture of a white heart that's see-through around it, so only the part of the fountain inside
the heart shows. [clip-path](#clip-path) keeps a smaller rectangle in the middle:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/overview.webp" alt="Four pictures of a fountain. The first is plain. The second gets darker towards the bottom. The third is cut into a heart shape. The fourth is cut down to a smaller rectangle in the middle" width="810"></p>

<details>
<summary>The rest of the CSS in this picture</summary>

The fountain is an element inside each card. Each card has this CSS:

```css
.card {
    width: 150px;
    height: 100px;
    overflow: hidden;
}
```

</details>

A mask can move, too. Each card here has a different moving mask on the same fountain: blotches that come and go, rings
that spread, a turning star, and that star and the rings together. [Masks that move](#masks-that-move) has their CSS and
shaders:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/mask-moving.webp" alt="A clip of four cards on a dark background, each showing parts of a fountain picture. In the first, blotches of it appear and disappear. In the second, rings of it spread out from the middle. The third is cut to a turning six-pointed star. In the fourth, the same star turns among the rings, swapping which parts of them show" width="838"></p>

| Property | What it does |
|---|---|
| [mask](#mask) | uses an image to hide or fade the elements inside an element |
| [mask-image](#mask-image) | chooses the picture a mask uses, and changes nothing else |
| [mask-composite](#mask-composite) | chooses how two or more mask images are put together, which can turn a mask inside out |
| [mask-origin](#mask-origin) | chooses how much of the element the mask can use |
| [mask-size](#mask-size) | stretches the mask, or keeps its shape |
| [mask-position](#mask-position) | chooses where the mask goes, if it doesn't fill its area |
| [mask-repeat](#mask-repeat) | whether a small mask is drawn again |
| [mask-offset](#mask-offset) | makes the mask's area bigger or smaller |
| [clip-path](#clip-path) | cuts off everything outside a rectangle, a circle, an oval or a shape you draw |

In the examples, `.card` is an element with other elements inside it.

- **The mask's area** is the part of the element that the image can use. Normally, that's
  the whole element, including its border.
- **Solid** means you can't see through something at all. **See-through** means you can see at least partly through it.
- **A [stacking context](../layout/positioning/stacking.md#stacking-contexts)** is an element whose contents are layered as one group. Elements
  outside the group can be in front of it or behind it, but not between its contents.

For lengths and colours, see [Units](../values/units.md) and [Colours](../values/colours.md).

---

## mask

Uses an image to hide or fade parts of an element, with everything in it.

A mask is usually a picture that's solid in some places and see-through in others. These are the two that this page
uses, twice as big. Each one is 48 pixels wide and 48 tall, and a thin grey line shows the edges of the file. Where it's
see-through, you see the dark background. `heart.png` is a white heart, and completely see-through around it.
`spotlight.png` is a white circle that gets more see-through towards its edges:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/mask-files.webp" alt="Two enlarged pictures on a dark background, each with a thin grey line around its edges. heart.png is a white heart. spotlight.png is a white circle that fades out towards its edges" width="284"></p>

Each card below has a picture of a fountain as its background, a gold border and a word. A mask changes all of them.
With `heart.png`, only what's inside the heart shows. The spotlight fades the card out towards its edges. The gradient
fades it from left to right, the grid keeps only its lines, and the see-through colour fades all of it:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/mask.webp" alt="Six cards with a fountain, a gold border and the word Fountain. The first is whole. The second is cut into a heart. The third fades out around an oval. The fourth fades from left to right. Only a grid of lines is left of the fifth. The whole sixth one is see-through" width="880"></p>

<details>
<summary>The rest of the CSS in this picture</summary>

Each card has this CSS:

```css
.card {
    width: 150px;
    height: 100px;
    border: 4px solid #ffd257;
}
```

</details>

```css
.card {
    mask: image("mymod:textures/gui/heart.png");
    mask-size: 100% 100%;
}
```

You can only see the card where the heart is. The mask itself isn't drawn, so its white doesn't matter. **Only how
see-through it is matters:**

| Where the mask is | The card is |
|---|---|
| solid | as visible as usual |
| partly see-through | partly see-through too |
| completely see-through | hidden |

**Values**

A mask can be any image on [Images](image-values.md), or a colour.

| Value | What it does | Try |
|---|---|---|
| `none` | removes the mask | `mask: none` |
| a picture: [url()](image-values.md#url) or [image()](image-values.md#image) | keeps what the picture covers. An area chosen with `image()` is used on its own, and an animated picture masks as it moves | `mask: image("mymod:textures/gui/heart.png")` |
| [sprite()](image-values.md#sprite) | the same, with the sprite's sides kept as it stretches | `mask: sprite("mymod:textures/gui/panel.png", "0 0 16 16", "4 4 4 4")` |
| [asset()](image-values.md#asset) | the same, using that one entry of the sheet | `mask: asset("mymod:theme", "panel")` |
| an SVG, or [icon()](image-values.md#icon) | keeps the shape of the drawing, without stretching it | `mask: icon("crystalgui:status/success")` |
| `url(#id)` | uses a `<mask>` you've drawn yourself, from an SVG on the same page. [Cut or fade any element on your page](../../../svg/reference/clipping-and-masks.md#cut-or-fade-any-element-on-your-page) shows how. If no mask has that id, the element is hidden | `mask: url(#fade)` |
| a [gradient](gradients.md#linear-gradient) | fades with the gradient's colours: solid colours keep, `transparent` hides | `mask: linear-gradient(90deg, black, transparent)` |
| a colour | makes the whole element as see-through as the colour. Use a hex colour or a function such as `rgb()`, not a colour name | `mask: #ffffff80` |
| [grid()](image-values.md#grid), [shape()](image-values.md#shape) or [paint()](image-values.md#paint) | keeps what they draw | `mask: grid(16px, white, 8px)` |
| [material()](image-values.md#material) | keeps what the shader draws, as it moves. The element is hidden until the material has loaded | `mask: material(mymod:edge)` |
| [cross-fade()](image-values.md#cross-fade) | blends the two images' see-through parts | `mask: cross-fade(url("mymod:textures/gui/heart.png") 50%, #ffffff)` |
| [image-set()](image-values.md#image-set) | picks a choice to suit the player's scale | `mask: image-set("mymod:textures/gui/heart.png" 1x)` |
| a list, with commas | keeps what any of its images keeps, unless [mask-composite](#mask-composite) says otherwise | `mask: url("mymod:textures/gui/heart.png"), linear-gradient(black, transparent)` |

### Masks that move

A mask can change on its own. Each card here is the same fountain, `180px` by `120px`. Only the mask differs:

- **The first** uses a `dissolve` material. Blotches of the fountain appear and disappear.
- **The second** uses a `rings` material: solid rings that spread from the middle.
- **The third** is an animated picture of a white star that turns.
- **The fourth** puts the star and the rings in one list with `exclude`, so the star turns the rings inside out where it
  is.

<p><img src="../../../../images/css/reference/images/masks-and-clipping/mask-moving.webp" alt="A clip of four cards on a dark background, each showing parts of a fountain picture. In the first, blotches of it appear and disappear. In the second, rings of it spread out from the middle. The third is cut to a turning six-pointed star. In the fourth, the same star turns among the rings, swapping which parts of them show" width="724"></p>

<details>
<summary>The rest of the CSS in this clip</summary>

Each card has this CSS, as well as `background: image("studio:textures/fountain.png")` and the CSS in its label:

```css
.card {
    width: 180px;
    height: 120px;
}
```

</details>

Each of the two shaders below has its material under it, made the way [material()](image-values.md#material) shows.
In a mask, only the last number of `s.color` matters: how solid the pixel is.

The `dissolve` shader comes first. `fbm4` gives each pixel a number that changes smoothly from place to
place, and the pixel shows while that number is above a level that rises and falls:

```glsl
// assets/mymod/shaders/ui/dissolve.shader
#domain ui
#include "crystalgraphics:shaders/lib/noise.glsl"

void surface(in CgUiInput i, inout CgUiSurface s) {
    float spot = fbm4(i.local / 11.0);                              // blotches, 0 to 1
    float level = 0.5 + 0.35 * sin(CG_TIME * 6.2831853 / 3.36);     // sweeps up and down
    s.color = vec4(1.0, 1.0, 1.0, smoothstep(level - 0.04, level + 0.04, spot));
    s.premultiplied = false;
}
```

```yaml
# assets/mymod/materials/dissolve.yaml
# material(mymod:dissolve) in CSS names this file, not the .shader. This file then names the shader.
_v: 1                                  # the version of the file's format
shader: mymod:shaders/ui/dissolve.shader
```

Then `rings`:

```glsl
// assets/mymod/shaders/ui/rings.shader
#domain ui

void surface(in CgUiInput i, inout CgUiSurface s) {
    float d = length(i.local - i.size * 0.5);                       // CSS pixels from the middle
    float wave = 0.5 + 0.5 * cos(d * 0.5 - CG_TIME * 6.2831853 / 0.84);
    s.color = vec4(1.0, 1.0, 1.0, smoothstep(0.35, 0.65, wave));    // solid rings that spread outwards
    s.premultiplied = false;
}
```

```yaml
# assets/mymod/materials/rings.yaml
# material(mymod:rings) in CSS names this file, not the .shader. This file then names the shader.
_v: 1                                  # the version of the file's format
shader: mymod:shaders/ui/rings.shader
```

### Shapes from other images

You can draw a shape of your own in an image editor, and save it as a picture with see-through parts. Where the
picture is only partly see-through, the element shows faintly. Here are three pictures, a gradient and two SVG files:

- **`brush.png`** is three strokes of paint with bristle marks and splashes, for a title or a banner.
- **`halftone.png`** is dots that shrink to nothing, which fades a picture out towards one side.
- **`hexagons.png`** is a honeycomb. Its outer tiles are partly see-through, so the fountain is fainter in them.
- **A [conic gradient](gradients.md#conic-gradient)** goes round a circle, which makes a pie such as a cooldown
  timer.
- **`sunburst.svg`** and **`shield.svg`** are SVG files, which are drawings made of shapes, so their edges stay sharp
  at any size. Every other ray, and the face of the shield, are partly see-through.

<p><img src="../../../../images/css/reference/images/masks-and-clipping/mask-shapes.webp" alt="Six cards on a dark background, each showing a fountain picture cut to a shape: three diagonal strokes of paint with splashes, a solid left side that breaks into shrinking dots, a honeycomb that fades towards its edges, three quarters of the card cut like a pie, a burst of rays around a circle, and a shield with a star" width="724"></p>

The CSS is the same as in the clip above, with the mask in each label.

### How a mask combines

- **It changes everything the element draws:** its background, border, shadows, contents, text, overlay and outline,
  and the glass of [backdrop-filter](filters.md#backdrop-filter).
- **Nothing outside the mask's area shows,** such as an outline or a shadow around the element.
  [mask-offset](#mask-offset) can make the area bigger or smaller.
- **A mask smaller than its area repeats** until the area is full. To draw it once, write `mask-repeat: no-repeat`.
- **A picture that's still loading hides the element,** and so does one that can't be read. In a list, a picture that
  can't be read counts as completely see-through, and so does `none`.
- **To turn a mask inside out,** so that it hides what it kept, see
  [Turn a mask inside out](#turn-a-mask-inside-out).
- **[mask-image](#mask-image) sets only the images.** [mask](#mask) also sets [mask-composite](#mask-composite).
- **[mask](#mask) can say where each image goes and how it's read,** after the image:
  `mask: url("mymod:textures/gui/heart.png") center / 80% no-repeat content-box luminance`. That's the
  [position](#mask-position), `/` and the [size](#mask-size), the [repeat](#mask-repeat), the
  [box](#mask-origin) and the [mode](#mask-mode). A second box is [mask-clip](#mask-clip).
- **Each image in a list can have its own** [mask-origin](#mask-origin), [mask-clip](#mask-clip),
  [mask-mode](#mask-mode), [mask-repeat](#mask-repeat), [mask-size](#mask-size) and [mask-position](#mask-position):
  write those with commas too. A list that's too short starts again from the front. [mask-offset](#mask-offset) is one
  value for the whole mask. [mask](#mask) puts all but `mask-offset` back to their defaults, so write them below it:

  <p><img src="../../../../images/css/reference/images/masks-and-clipping/mask-each-layer.webp" alt="Two moon gate pictures, each cut by two heart masks: equal hearts in the top left and bottom right corners; and a large heart on the left with a small one on the right" width="480"></p>
- **A stretched picture used as a mask is smoothed.** For sharp pixels, set
  [image-rendering](image-values.md#image-rendering) to `pixelated` on the same element.
- **Players can still use the parts that a mask hides.**
- **A colour name by itself isn't an image,** so `transparent` by itself doesn't work as a mask. Write `rgb(0 0 0 / 0)`.
- Any value except `none` makes the element a stacking context.

**How it combines:** [filter](filters.md#filter) is applied before the mask, and [opacity](filters.md#opacity) after it.

**Default:** `none` · **Inherited:** no, but it also changes the elements inside · **Animates:** yes. A colour changes
gradually into another colour, and one image fades into another

**Used in:** [Use overlays, masks and clip-path to draw over elements or cut them into
shapes](../../styling/draw-and-cut-shapes-with-overlays-masks-and-clip-path.md)

---

## mask-image

Chooses the picture that a mask uses.

A mask works like a stencil. CrystalGUI lays a picture over the element: where the picture is solid, you see the
element, and where the picture is see-through, the element is hidden. `mask-image` is where you say which picture that
is.

Here, the first card has no mask. The second uses `heart.png`, the white heart shown under [mask](#mask), so only a
heart-shaped part of the card is left:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/mask-image.webp" alt="Two cards with a fountain, a gold border and the word Fountain. The first is whole. The second is cut into the shape of a heart" width="480"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.card {
    width: 150px;
    height: 100px;
    border: 4px solid #ffd257;
}
```

</details>

```css
.card {
    mask-image: url("mymod:textures/gui/heart.png");
    mask-size: 100% 100%;
}
```

The heart's white isn't drawn. It only matters which parts of the picture are solid.

**Values**

Any image that [mask](#mask) takes, or `none`. To use several, put commas between them.

**mask-image or mask?** With one picture, they do the same thing. They differ in what else they change:

- **[mask](#mask) also sets [mask-composite](#mask-composite),** which says how two or more mask pictures combine. If
  you don't write that part, it goes back to `add`.
- **`mask-image` only changes the pictures,** and leaves `mask-composite` as it was:

```css
.card {
    mask-composite: exclude;
}

.card:hover {
    mask-image: url("mymod:textures/gui/heart.png"), url("mymod:textures/gui/spotlight.png");
    mask-size: 100% 100%;
}
```

While players point at this card, its two pictures still combine with `exclude`. With `mask:` in place of `mask-image:`,
they would combine with `add`.

**How it combines:** the later of `mask` and `mask-image` wins for the pictures. [mask-composite](#mask-composite)
decides how several of them go together.

**Default:** `none` · **Inherited:** no, but it also changes the elements inside · **Animates:** yes, in the same way as
[mask](#mask)

**Used in:** no guides at the moment

---

## mask-composite

Chooses how the images in a [mask](#mask) list are put together.

A list such as `mask: url("a.png"), url("b.png")` has two **layers**, like two paper stencils on top of each other.
The first one you write is on top. Here are the two layers that these examples use, each on its own. The first is
`heart.png`. The second is a gradient that's solid on its left half and see-through on its right:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/mask-layers.webp" alt="Two cards with a fountain and a gold border. The first is cut into a heart. Only the left half of the second shows" width="480"></p>

```css
.card {
    mask: url("mymod:textures/gui/heart.png"), linear-gradient(90deg, white 50%, rgb(0 0 0 / 0) 50%);
    mask-size: 100% 100%;
}
```

With both in one list, `mask-composite` says which parts of the card stay:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/mask-composite.webp" alt="Four cards. With add, the left half shows, with the right half of the heart beside it. With subtract, only the right half of the heart shows. With intersect, only its left half shows. With exclude, the left half shows with a heart-shaped half hole in it, with the right half of the heart beside it" width="480"></p>

<details>
<summary>The rest of the CSS in these pictures</summary>

In the first and third pictures, each card has this CSS:

```css
.card {
    width: 150px;
    height: 100px;
    border: 4px solid #ffd257;
}
```

In the second picture, each card has this CSS instead:

```css
.card {
    width: 150px;
    height: 100px;
    border: 4px solid #ffd257;
    mask: url("mymod:textures/gui/heart.png"), linear-gradient(90deg, white 50%, rgb(0 0 0 / 0) 50%);
    mask-size: 100% 100%;
}
```

</details>

**Values**

The *top layer* is the one written before the other.

| Value | What stays | Try |
|---|---|---|
| `add` | what either layer keeps | `mask-composite: add` |
| `subtract` | what the top layer keeps, **except** where the one below keeps it too | `mask-composite: subtract` |
| `intersect` | only what both layers keep | `mask-composite: intersect` |
| `exclude` | what only one of them keeps. Where both do, it's hidden | `mask-composite: exclude` |

### Turn a mask inside out

A heart as a mask keeps the heart. To cut the heart **out** of the card instead, add a second layer that keeps
everything, and use `exclude`. `linear-gradient(white, white)` is a layer that's solid all over:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/mask-invert.webp" alt="Two cards. The first is cut into a heart. The second is the whole card with a heart-shaped hole in it" width="480"></p>

```css
.card {
    mask: url("mymod:textures/gui/heart.png") exclude, linear-gradient(white, white);
    mask-size: 100% 100%;
}
```

This works with any image that [mask](#mask) takes, such as a `material()` or an `icon()`.

### How the layers combine

- **You can write the value inside [mask](#mask),** after or before its image, as above. A `mask` list without one uses `add`.
- **[mask](#mask) sets [mask-composite](#mask-composite) too.** So write `mask-composite` after `mask`, or the `mask` line sets it back to `add`.
- **With three or more layers,** they're put together from the bottom up. Each value joins its layer to the result of
  everything below it.
- **The bottom layer's value does nothing,** because there's nothing below it.
- **One value for each layer, with commas.** If you write fewer, they're used again from the first. Extra ones are
  ignored.

**How it combines:** it only matters with two layers or more. With one image, every value keeps the same parts. Writing
[mask](#mask) afterwards sets it back to `add`.

**Default:** `add` · **Inherited:** no · **Animates:** no, it changes at once

**Used in:** no guides at the moment

---

## mask-origin

Chooses which part of the element the [mask](#mask)'s area covers.

Here, the card has a thick brown border, and the fountain covers its padding. With `border-box`, the heart reaches over
the border, so parts of the border show. With `padding-box`, it fills the space inside the border. With `content-box`,
it stays inside the padding:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/mask-origin.webp" alt="Three heart shapes with a fountain in them. With border-box, the biggest heart has brown pieces of border at its top, bottom and sides. With padding-box, the heart fills the space inside the border. With content-box, it's smaller again" width="724"></p>

<details>
<summary>The rest of the CSS in this picture</summary>

Each card has this CSS:

```css
.card {
    width: 150px;
    height: 100px;
    padding: 14px;
    border: 10px solid #5c4526;
    mask: image("mymod:textures/gui/heart.png");
    mask-size: 100% 100%;
    mask-repeat: no-repeat;
}
```

</details>

```css
.card {
    padding: 12px;
    mask: image("mymod:textures/gui/heart.png");
    mask-size: 100% 100%;
    mask-repeat: no-repeat;
    mask-origin: content-box;
}
```

The heart fills the space inside the card's padding, instead of the whole card.

**Values**

| Value | Where the mask's area is | Try |
|---|---|---|
| `border-box` | the whole element, including its border and padding | `mask-origin: border-box` |
| `padding-box` | inside the border. It includes the padding | `mask-origin: padding-box` |
| `content-box` | inside both the border and the padding, where the contents go | `mask-origin: content-box` |
| `fill-box`, `stroke-box`, `view-box` | SVG's names. Here, `fill-box` is `content-box`, and the other two are `border-box` | `mask-origin: fill-box` |

**How it combines:** [mask-offset](#mask-offset) then makes this area bigger or smaller. It has no effect without a
[mask](#mask).

**Default:** `border-box` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## mask-size

Sets how big the [mask](#mask)'s picture is inside the **mask's area**. Normally, that area is the whole element.

In these pictures, each card is `150px` wide and `100px` tall, with the fountain as its background. A brown rectangle of
the same size is behind it, so you can see where the card is. `heart.png` is 48 pixels wide and 48 tall:

- **`100% 100%`** stretches the heart to fill the area, so it's `150px` wide and `100px` tall.
- **`contain`** makes it as big as it can be without stretching it: `100px` wide and `100px` tall, as tall as the card.
- **`cover`** makes it big enough to cover the area without stretching it: `150px` wide and `150px` tall. The card is
  only `100px` tall, so the top and bottom of the heart are cut off.
- **`auto`** keeps it at its own size, `48px` wide and `48px` tall.

These cards also have `mask-position: center` and `mask-repeat: no-repeat`. Without them, a mask starts at the top left
corner, and one that's smaller than its area repeats until the area is full.

<p><img src="../../../../images/css/reference/images/masks-and-clipping/mask-size.webp" alt="Four brown rectangles with a heart-shaped piece of a fountain. With 100% 100%, the heart is stretched as wide as the rectangle. With contain, it's as tall as the rectangle and isn't stretched. With cover, it's so big that its top and bottom are cut off. With auto, it's a small heart in the middle" width="480"></p>

<details>
<summary>The rest of the CSS in these pictures</summary>

In these pictures and the [mask-offset](#mask-offset) ones below, each card has this CSS, and `background: image("studio:textures/fountain.png")`:

```css
.card {
    width: 150px;
    height: 100px;
    mask: image("mymod:textures/gui/heart.png");
    mask-size: 100% 100%;
    mask-position: center;
    mask-repeat: no-repeat;
}
```

</details>

```css
.card {
    mask: image("mymod:textures/gui/heart.png");
    mask-size: contain;
    mask-repeat: no-repeat;
}
```

The heart is as big as it can be inside the card, but it isn't stretched. [mask-position](#mask-position) chooses
where it goes.

**Values**

| Value | What it does | Try |
|---|---|---|
| `100% 100%` | stretches the picture to fill the mask's area | `mask-size: 100% 100%` |
| `contain` | makes the picture as big as it can be without changing its shape or going outside the mask's area | `mask-size: contain` |
| `cover` | makes the picture big enough to cover the mask's whole area, without changing its shape | `mask-size: cover` |
| `auto` | uses the picture's own size. Each pixel is `1px` | `mask-size: auto` |
| one or two lengths or percentages | the width, then the height, as in [background-size](backgrounds.md#background-size). One alone keeps the picture's shape | `mask-size: 60px` |

**How it combines:** it only changes an image with a size of its own, such as a picture. A colour or a gradient always
fills the mask's area. **With `contain` or `auto`, the element is hidden anywhere that the picture doesn't reach,** as
the brown parts of the pictures show.

**Default:** `auto` · **Inherited:** no · **Animates:** no

**Used in:** [Use overlays, masks and clip-path to draw over elements or cut them into
shapes](../../styling/draw-and-cut-shapes-with-overlays-masks-and-clip-path.md)

---

## mask-position

Chooses where a [mask](#mask) goes in its area, if it isn't exactly the same size.

Here's the whole card, with no mask, so you can compare it with the pieces below:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/mask-position-whole.webp" alt="A whole picture of a fountain filling a card" width="236"></p>

With `mask-size: auto`, the heart is 48 by 48, much smaller than the card. Each heart goes where its label says, and
only shows the piece of the fountain that's there. The brown around it is the rectangle behind the card:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/mask-position.webp" alt="Nine brown cards, each with a small heart-shaped piece of the fountain. They're in the top left corner, at the top, in the top right corner, on the left, in the middle, on the right, in the bottom left corner, at the bottom, and in the bottom right corner" width="724"></p>

<details>
<summary>The rest of the CSS in these pictures</summary>

Each card has this CSS, and `background: image("studio:textures/fountain.png")`:

```css
.card {
    width: 150px;
    height: 100px;
    mask: image("mymod:textures/gui/heart.png");
    mask-size: auto;
    mask-repeat: no-repeat;
}
```

</details>

```css
.card {
    mask: image("mymod:textures/gui/heart.png");
    mask-size: contain;
    mask-position: left;
    mask-repeat: no-repeat;
}
```

If the card is wide, the heart is on its left side. Everything to the right of the heart is hidden.

**Values**

It has the same values as [background-position](backgrounds.md#background-position). Across comes first, then down.

| Value | What it does | Try |
|---|---|---|
| `left`, `right` | puts the mask on that side | `mask-position: right` |
| `top`, `bottom` | puts the mask at the top or bottom | `mask-position: top left` |
| `center` | puts the mask in the middle, either across or down | `mask-position: center` |
| a length or percentage | that far across, then down | `mask-position: 20px 75%` |
| a side and a length | that far in from that side | `mask-position: right 8px bottom 8px` |

**How it combines:** with [mask-size: 100% 100%](#mask-size), it has no effect, because the mask fills its whole area.
It has no effect on colours either.

**Default:** `top left` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## mask-repeat

Chooses whether a mask picture smaller than its element is drawn again to cover it. **Only what's under a copy shows.**

Each card is masked by a small heart. With `repeat`, hearts cover the card, and with `no-repeat`, only one part of the
card shows. `round` resizes the hearts so whole ones fit, and `space` puts gaps between whole ones:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/mask-repeat.webp" alt="Six moon gate pictures masked by a small heart: heart-shaped pieces all over; a row of them across the top; a column down the left; a single one in the top left corner; whole hearts resized to fit; and whole hearts with gaps between them" width="724"></p>

```css
.card {
    mask-image: url("mymod:textures/gui/heart.png");
    mask-repeat: no-repeat;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `repeat` | copies go across and down | `mask-repeat: repeat` |
| `repeat-x` | one row of copies | `mask-repeat: repeat-x` |
| `repeat-y` | one column of copies | `mask-repeat: repeat-y` |
| `no-repeat` | one copy | `mask-repeat: no-repeat` |
| `round` | resizes the copies so that a whole number fits. They can change shape | `mask-repeat: round` |
| `space` | whole copies only, with the room left shared between them | `mask-repeat: space` |

**Two words** set across, then down, such as `mask-repeat: round space`.

**How it combines:** [mask-size](#mask-size) and [mask-position](#mask-position) set the size and place of the copy that
the others are laid out from. A mask that fills the element, such as a gradient, has nothing to repeat.

**Default:** `repeat` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## mask-mode

`mask-mode` chooses what a mask reads from its image: how **solid** each part is, or how **bright** it is. A mask
image that's solid black and white lets everything through by solidness, because both colours are solid. By brightness,
black hides and white shows.

<p><img src="../../../../images/css/reference/images/masks-and-clipping/mask-mode.webp" alt="Three pictures of a moon gate. The first, masked by a black to white gradient, shows completely. The second fades in from left to right. The third shows brightly in the middle and fades out in an oval" width="724"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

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

```css
.card {
    mask: linear-gradient(to right, black, white) luminance;
}
```

This fades the card in from left to right, because the gradient goes from dark to bright.

**Values**

| Value | What it does | Try |
|---|---|---|
| `match-source` | the same as `alpha` for every image CrystalGUI can use | `mask-mode: match-source` |
| `alpha` | what's solid in the mask shows, and what's see-through hides | `mask-mode: alpha` |
| `luminance` | what's bright in the mask shows, and what's dark or see-through hides | `mask-mode: luminance` |

**How it combines:** it goes with [mask-image](#mask-image): it says how to read that picture, and does nothing without one.

**Default:** `match-source` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## mask-clip

`mask-clip` chooses where a mask stops. Nothing outside that box shows, whatever the mask image says:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/mask-clip.webp" alt="Three pictures of a moon gate with a thick gold border and padding, all masked by solid black. The first shows the border. The second doesn't. The third doesn't show the padding either" width="724"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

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

```css
.card {
    mask-image: url("mymod:textures/gui/heart.png");
    mask-clip: content-box;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `border-box` | everything out to the outside of the border can show | `mask-clip: border-box` |
| `padding-box` | only what's inside the border | `mask-clip: padding-box` |
| `content-box` | only what's inside the padding | `mask-clip: content-box` |
| `no-clip` | as far as the mask image goes | `mask-clip: no-clip` |

[mask-offset](#mask-offset) makes this box bigger or smaller too.

**How it combines:** it cuts what the mask lets through, so it does nothing without a [mask-image](#mask-image).

**Default:** `border-box` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

<a id="mask-border-mode"></a><a id="mask-border-outset"></a><a id="mask-border-repeat"></a><a id="mask-border-slice"></a><a id="mask-border-source"></a><a id="mask-border-width"></a>

## mask-border

`mask-border` masks an element with a **frame**: it cuts an image into nine pieces, the four corners, the four sides
and the middle, and lays them over the element, just as
[border-image](../borders/border-images.md#border-image) draws a border from them. The corners keep their shape however
big the element is.

<p><img src="../../../../images/css/reference/images/masks-and-clipping/mask-border.webp" alt="Three pictures of a moon gate. The first has round corners and a rectangular hole in the middle. The second has round corners and no hole. The third has soft, faded edges" width="724"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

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

```css
.card {
    mask-border: radial-gradient(black 60%, transparent 61%) 40% fill / 30px;
}
```

The image here is a solid circle. `40%` cuts it `40%` in from each side, `fill` keeps the middle piece, and `/ 30px`
draws each corner `30px` wide. The circle's four quarters become the card's round corners.

**Values**

Write the same parts as [border-image](../borders/border-images.md#border-image), and `alpha` or `luminance` if you
need it. Each part has its own property too:

| Property | What it sets | Default value |
|---|---|---|
| `mask-border-source` | the image | `none` |
| `mask-border-slice` | where the image is cut, and `fill` for the middle | `0` |
| `mask-border-width` | how wide the pieces are drawn | `auto`, the size they're cut |
| `mask-border-outset` | how far the frame reaches past the element | `0` |
| `mask-border-repeat` | whether the sides and middle stretch or repeat | `stretch` |
| `mask-border-mode` | `alpha` or `luminance`, as [mask-mode](#mask-mode) | `alpha` |

- **Without `fill`, the middle of the element is hidden,** as in the first card.
- **[mask](#mask) sets `mask-border-source` back to `none`,** so write `mask-border` after it.

**How it combines:** it masks with the edges of one picture, cut into nine as [border-image](../borders/border-images.md#border-image) cuts its own. A [mask-image](#mask-image) on the same element applies as well.

**Default:** `none` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## mask-offset

Moves all four edges of the [mask](#mask)'s area in or out, by the same distance. A negative offset moves them in, so
the area is a smaller rectangle. A positive offset moves them out. The mask's picture fits that rectangle, and
everything outside it is hidden.

These cards are the same as in [mask-size](#mask-size): the heart stretches to fill the area, and a brown rectangle
shows where each card is. Each card is `150px` wide and `100px` tall:

- **With `0`,** the area is the whole card, so the heart is `150px` by `100px`.
- **`-10px`** moves each edge `10px` in. The area is `130px` by `80px`, and so is the heart.
- **`-25%`** moves the left and right edges in by a quarter of the card's width, and the top and bottom edges by a
  quarter of its height. The area is `75px` by `50px`, half as wide and half as tall as the card.
- **`25%`** moves them out by the same amounts, so the heart is `225px` by `150px`. The card only shows the part of it
  that's over the card.

<p><img src="../../../../images/css/reference/images/masks-and-clipping/mask-offset.webp" alt="Four brown rectangles with a heart-shaped piece of a fountain. With 0, the heart is as big as the rectangle. With -10px, it's a little smaller. With -25%, it's half as wide and half as tall. With 25%, it's bigger than the rectangle, so only its middle shows" width="480"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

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

```css
.card {
    mask: image("mymod:textures/gui/heart.png");
    mask-size: 100% 100%;
    mask-offset: -10px;
}
```

This fits the heart into a rectangle that's `10px` in from each of the card's edges. Everything outside that rectangle
is hidden.

**Values**

| Value | What it does | Try |
|---|---|---|
| A positive length or percentage | makes the mask's area bigger, so an outline or shadow around the element can show | `mask-offset: 10px` |
| A negative length or percentage | makes the mask's area smaller. Anything outside it is hidden | `mask-offset: -10px` |
| `0` | doesn't change the mask's area | `mask-offset: 0` |

You can use `px` or `%`, but not `em`. For the left and right sides, a percentage is part of the area's width. For the
top and bottom, it's part of its height. So `-50%` makes the area so small that nothing shows.

**How it combines:** it changes the area from [mask-origin](#mask-origin). Then [mask-size](#mask-size) and
[mask-position](#mask-position) use the new area.

**Default:** `0` · **Inherited:** no · **Animates:** yes, if both values use the same unit. Otherwise, it changes all at
once, halfway through. **Here, `0` counts as `0px`**, so use `0%` to change gradually to or from a percentage

In this clip, `-50%` hides the whole fountain. While players point at `.scene`, the dark area around the card, both
cards change to `mask-offset: 0%`. The first shows the fountain straight away. The second opens gradually:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/mask-offset-change.webp" alt="A clip of two cards. While players point at the area around them, the first suddenly shows a fountain. In the second, the fountain appears in the middle, then spreads out to the edges. Both are hidden again afterwards" width="480"></p>

<details>
<summary>The rest of the CSS in this clip</summary>

Both cards have this CSS, as well as `background: image("studio:textures/fountain.png")` and the CSS in the label:

```css
.card {
    width: 150px;
    height: 100px;
    mask: #ffffff;
    mask-offset: -50%;
}

.scene:hover .card {
    mask-offset: 0%;
}
```

</details>

**Used in:** [Use overlays, masks and clip-path to draw over elements or cut them into
shapes](../../styling/draw-and-cut-shapes-with-overlays-masks-and-clip-path.md)

---

## clip-path

Cuts an element down to a shape, like cropping a photo: a rectangle, a [circle or an oval](#cut-to-a-circle-or-an-oval),
[any shape with straight sides](#cut-to-any-shape-with-straight-sides), [a curved one](#cut-to-a-curved-shape) or
[one that grows with the element](#cut-to-a-curved-shape-that-grows-with-the-element). It can also be a drawing of your
own, [from an SVG on the same page](../../../svg/reference/clipping-and-masks.md#cut-or-fade-any-element-on-your-page), with
`clip-path: url(#id)`.
Only the part inside the shape is drawn, for the element and everything inside it. The rest isn't drawn, and players can't click it.

**`inset()` says where the rectangle is: how far each of its sides is from the element's own sides.** Here's
`clip-path: inset(20px 40px 30px 60px)` on a card `240px` wide and `160px` tall. The faint picture is the whole card, so
you can see what's cut off. The gold line goes around the rectangle that's kept, and each gap has its distance:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/clip-path-inset.webp" alt="A picture of a moon gate, faint except for a rectangle inside it, which has a gold line around it. The gap above the rectangle is labelled 20px, the gap on its right 40px, the gap below it 30px and the gap on its left 60px" width="272"></p>

The distances go in the same order as [padding](../layout/basics/spacing.md#padding): top, right, bottom, then left. So the
rectangle starts `20px` below the card's top edge, `40px` in from its right edge, `30px` up from its bottom edge and
`60px` in from its left edge. That leaves a rectangle `140px` wide and `110px` tall.

Here are some more, on a smaller card. The last three rectangles have round corners, because they use `round`. The
fourth one also cuts off part of the words:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/clip-path.webp" alt="Six pictures of a moon gate. The first isn't cut. The second is cut on every side. The third is only narrower. The fourth is only the top half, with round corners. The fifth has very round corners. The last is an oval" width="724"></p>

<details>
<summary>The rest of the CSS in the clip-path pictures</summary>

Each card has this CSS, as well as the CSS in the label:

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

```css
.card {
    clip-path: inset(0 0 50% 0 round 8px);
}
```

This cuts off the bottom half of the card, and everything in that half. The half that's left has round corners. The
card still takes up the same amount of space, so the elements around it don't move.

**Values**

`none` doesn't cut anything off. Otherwise, use `inset()`, which moves the rectangle's sides in from the element's own
sides. Write these parts inside the brackets, **with spaces between them, not commas**:

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Distances** | one to four lengths or percentages. They say how far to move each side inwards, in the same order as [padding](../layout/basics/spacing.md#padding): top, right, bottom, then left. A negative distance moves a side outwards | you have to write at least one. [Shorthands](../shorthands.md) says how one, two or three values work | `clip-path: inset(0 10px)` |
| **`round`, then the corners' sizes** (optional) | rounds the rectangle's corners. Write them as in [border-radius](../borders/borders-and-corners.md#border-radius): one to four sizes, and a `/` for curves that are wider than they're tall | the corners are square | `clip-path: inset(4px round 12px)` |

Corners can each have their own size, as in the first three of these. The others are explained further down:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/clip-path-corners-each.webp" alt="Six pictures of a moon gate. Two opposite corners are very round. Each corner is a different size. The corners are wide, flat curves. A circle cuts off the right side. An oval cuts off the right side and the top. A triangle with round corners" width="724"></p>

Here's each distance on its own: top, right, bottom, then left:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/clip-path-sides.webp" alt="Four pictures of a moon gate. The first is cut off at the top, the second on the right, the third at the bottom and the fourth on the left" width="480"></p>

- **Use `px`, `%` or `em`.** `0` doesn't need a unit. `1em` is the element's [font-size](../text/fonts.md#font-size), so on `20px` text, `1em` is `20px`.
- **A percentage distance** is part of the element's height for the top and bottom, and part of its width for the left
  and right. **A percentage after `round`** is part of the new rectangle's width and height, so `50%` makes an oval. If
  the rectangle is square, that's a circle.
- **If the distances are too big,** there's nothing left of the rectangle, so the element and its contents are hidden.

---

### Say where the rectangle is another way

`rect()` and `xywh()` cut a rectangle too, but measure it differently. All three of these keep the rectangle in this
picture, on the same card, `240px` by `160px`:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/clip-path-inset.webp" alt="A picture of a moon gate, faint except for a rectangle inside it, 60px in from the left and 20px down from the top, 140px wide and 110px tall" width="272"></p>

| CSS | What its four numbers are |
|---|---|
| `clip-path: inset(20px 40px 30px 60px)` | how far in the top, right, bottom and left sides are, each from its own side of the card |
| `clip-path: rect(20px 200px 130px 60px)` | where the top, right, bottom and left sides are: top and bottom measured **down from the top** edge, right and left **across from the left** edge |
| `clip-path: xywh(60px 20px 140px 110px)` | where its top left corner is, across then down, then its width and height |

- **`rect()` and `xywh()` need all four numbers.** In `rect()`, `auto` means the card's own edge on that side.
- **`round` works in all three.**
- **A change between two of them isn't smooth.** Write both values the same way.

---

### Cut to a circle or an oval

Write `circle()` or `ellipse()` instead of `inset()`. Each shape has a size and a middle: the **radius** is how far the
edge is from the middle, and `at` says where the middle goes. Here's one picture cut six ways:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/clip-path-circle.webp" alt="Six pictures of a moon gate. A circle in the middle touching the top and bottom, a small circle, and a wider circle cut off at the top and bottom. A quarter circle in the top left corner, an oval filling the picture, and a flat oval low down" width="724"></p>

| What to write | What's left | Try |
|---|---|---|
| `circle(radius at x y)` | a circle. The radius is a length, a percentage or one of these words: `closest-side` (what you get if you leave it out), `farthest-side`, `closest-corner` or `farthest-corner`. The words make the circle reach that side or corner | `clip-path: circle(40px at 50% 50%)` |
| `ellipse(across down at x y)` | an oval, with one radius across and one down. If you write only one, it's used for both | `clip-path: ellipse(closest-side closest-side)` |

- **Without `at`, the shape is in the middle.** The position is two lengths or percentages, or words such as `left top`.
- **A circle's percentage radius** is measured against the element's width and height together, so `50%` isn't half the
  width unless the element is square.
- **Players can't click outside the shape,** just as with `inset()`.

---

### Cut to any shape with straight sides

Write `polygon()` and list the shape's corners. CSS joins them in order, and the last back to the first. Each corner is
two lengths or percentages: how far it is from the element's left edge, then from its top edge. So `50% 0` is the middle
of the top edge, and `100% 100%` is the bottom right corner.

A diamond, a slanted edge, a six-sided badge, a banner with a notch, an arrow and a star with a hole:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/clip-path-polygon.webp" alt="Six pictures of a moon gate, each cut to a different shape: a diamond, a rectangle with a slanted left edge, a hexagon, a banner with a notch cut out of its right end, an arrow pointing right and a five-pointed star with its middle missing" width="724"></p>

```css
.badge {
    clip-path: polygon(25% 0, 75% 0, 100% 50%, 75% 100%, 25% 100%, 0 50%);
}
```

- **Corners are separated by commas,** and each corner's two numbers by a space.
- **`polygon(evenodd, ...)`** leaves a hole wherever the lines go round an area twice, as in the star's middle.
- **`polygon(round 18px, ...)`** rounds every corner, by that much. The triangle [above](#clip-path) uses it.
- **Players can't click outside the shape.**
- **A change blends** between two polygons with the same number of corners.

---

### Cut to a curved shape

Write `path()` with **SVG path data**: the text that drawing programs save a shape as, in an `.svg` file's `d="..."`.
Its letters are commands, such as `M` to move to a point, `L` for a straight line and `C` for a curve, and its numbers
are pixels from the element's top left corner.

A heart, a speech bubble and a ring, on a card that's `150px` wide and `100px` tall:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/clip-path-path.webp" alt="Three pictures of a moon gate, cut to a heart, to a speech bubble with its point at the bottom left, and to a ring with a round hole in the middle" width="724"></p>

```css
.heart {
    clip-path: path("M75 95C-10 40 20-10 75 28C130-10 160 40 75 95Z");
}
```

- **The numbers are pixels, so the shape doesn't grow with the element.** Draw it at the element's size, or use
  `polygon()` with percentages.
- **`path(evenodd, "...")`** makes a shape drawn inside another one a hole, as in the ring.
- **To make your own,** draw a shape in a vector program such as [Inkscape](https://inkscape.org), save it as SVG, and
  copy the `d` of its `<path>`. To write one by hand, start with [the lesson on paths](../../../svg/introduction/04-straight-lines.md),
  or look a letter up in [the table of commands](../../../svg/reference/shapes.md#the-commands).
- **Players can't click outside the shape.**

---

### Cut to a curved shape that grows with the element

`shape()` draws a curved outline too, but you write it in CSS, so it can use percentages and grow with the element.
Start with `from` and a point. Then list steps, separated by commas, and CSS follows them like directions for a pen:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/clip-path-shape.webp" alt="Three pictures of a moon gate. The first has a curved bottom edge. The second has a curved top edge. The third has a half circle cut out of its left side" width="724"></p>

```css
.banner {
    clip-path: shape(from 0 0, hline to 100%, vline to 70%, curve to 0 70% with 50% 130%, close);
}
```

This starts at the top left corner, goes across to the right edge, then down to `70%` of the height. It curves back to
the left edge, pulled down towards the point `50% 130%`, and `close` goes straight back to the start.

| Step | What it draws |
|---|---|
| `move to x y` | nothing. It only moves the pen |
| `line to x y` | a straight line |
| `hline to x` and `vline to y` | a line straight across, or straight down |
| `curve to x y with a b` | a curve pulled towards the point `a b`. Add `/ c d` for a second point |
| `smooth to x y` | a curve that carries on smoothly from the one before it |
| `arc to x y of r` | part of a circle with radius `r`. Add `cw` or `ccw` to choose which way round, and `large` for the longer way |
| `close` | a straight line back to the start |

- **`by` instead of `to`** counts from where the pen is, not from the element's top left corner.
- **A change between two `shape()` values isn't smooth.**

---

### Choose which box the shape is measured in

An element has a **border box**, out to the outside of its border, a **padding box** inside the border, and a
**content box** inside the padding. A shape is measured in the border box, unless you write another box beside it. A
box on its own cuts the element to that box:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/clip-path-box.webp" alt="Four pictures of a moon gate with a thick gold border and some padding. The first keeps the border. The second cuts it off. The third also cuts off the padding. The fourth is a small circle inside the padding" width="724"></p>

| Value | The box | Try |
|---|---|---|
| `border-box` | the whole element | `clip-path: border-box` |
| `padding-box` | everything inside the border | `clip-path: padding-box` |
| `content-box` | everything inside the padding | `clip-path: circle(closest-side) content-box` |
| `margin-box` | the element and its [margin](../layout/basics/spacing.md#margin) | `clip-path: inset(0) margin-box` |
| `half-border-box` | as far as the middle of the border | `clip-path: half-border-box` |

A box on its own keeps the element's [round corners](../borders/borders-and-corners.md#border-radius).

---

### With any of these shapes

**How it combines:**

- **Players can't click the parts that are cut off.** A click there goes to whatever is behind them.
- **It also cuts off an [overlay](overlays.md#overlay).**
- **[border-radius](../borders/borders-and-corners.md#border-radius) doesn't round the rectangle.** To keep an element's
  round corners when you cut off part of it, use the same size after `round`. Both cards have the same
  `border-radius`. Only the second one also uses `round`:

  <p><img src="../../../../images/css/reference/images/masks-and-clipping/clip-path-corners.webp" alt="Two top halves of a picture of a moon gate, with round top corners. In the first, the bottom corners are square. In the second, they're round too" width="480"></p>

- **An [outline](../borders/outlines.md#outline) that's a line goes around the part that's left.** If the
  outline is an image, it's cut off instead. Here, the same gold outline moves in with the card's new edges:

  <p><img src="../../../../images/css/reference/images/masks-and-clipping/clip-path-outline.webp" alt="Two pictures of a moon gate with gold outlines. The first outline goes around the whole card. In the second, the card is smaller, and the outline goes around the part that's left" width="480"></p>

- **It cuts off a [filter](filters.md#filter)'s blur or shadow too,** because the filter comes first. A
  negative distance can make room for it.
- **[overflow](../layout/scrolling/scrolling.md#overflow) is different.** It only cuts off an element's contents, where they
  go past its sides. It doesn't cut off the element itself.
- **It cuts off every element inside,** even ones drawn out of the usual order, such as with `position: absolute` or a
  [z-index](../layout/positioning/stacking.md#z-index). Players can't click what's cut off. Here, the gold circle has `position: absolute`. In the
  second picture, `clip-path` cuts off most of it:

  <p><img src="../../../../images/css/reference/images/masks-and-clipping/clip-path-inside.webp" alt="Two pictures of a moon gate. In the first, nothing is cut, and there's a whole gold circle over its top right corner. In the second, clip-path cuts the picture down to a smaller rectangle, and most of the circle is cut off with it" width="480"></p>

<details>
<summary>The rest of the CSS in this picture</summary>

The gold circle is an element inside each card:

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

**Default:** `none` · **Inherited:** no, but it also cuts off the elements inside · **Animates:** yes

To change smoothly, both values need to use `inset()`. The same parts also need the same unit, but `0` works with both
`px` and `%`:

| From | To | What happens |
|---|---|---|
| `inset(0)` | `inset(0 0 50%)` | the bottom side moves up smoothly |
| `none` | `inset(0 0 50%)` | it changes all at once, halfway through, because `none` isn't an `inset()` |
| `inset(10px)` | `inset(0 0 50%)` | it changes all at once, halfway through, because the bottom changes from `px` to `%` |

This clip shows all three. Each label is what the card **starts** with. While players point at `.scene`, the dark area
around the card, **all three change to `clip-path: inset(0 0 50%)`**:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/clip-path-change.webp" alt="A clip of three pictures of a moon gate. While players point at the area around them, they each change to show only their top half. The first changes smoothly. The second and third wait, then change all at once halfway through. Afterwards, they go back in the same way" width="724"></p>

<details>
<summary>The rest of the CSS in this clip</summary>

All three cards have this CSS, as well as the CSS in the label:

```css
.card {
    width: 150px;
    height: 100px;
    transition: clip-path 1s;
}

.scene:hover .card {
    clip-path: inset(0 0 50%);
}
```

</details>

**Used in:** [Use overlays, masks and clip-path to draw over elements or cut them into
shapes](../../styling/draw-and-cut-shapes-with-overlays-masks-and-clip-path.md)
