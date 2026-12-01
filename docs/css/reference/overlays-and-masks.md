---
title: Overlays and masks
description: Every value for drawing images in front of an element, and for hiding part of an element with a mask or clip-path.
sidebar_position: 9
kind: reference
---

# Overlays and masks

An **overlay** is an image that's drawn in front of an element's contents. A background goes behind the contents
instead. For example, the tick in a checkbox is an overlay, and the coloured square behind it is a background.

Two other features hide part of an element or its contents, like cutting a shape out of paper. A **mask** uses an image
to choose what to hide. **`clip-path`** cuts off everything outside a rectangle, which can have round corners. Neither
of them changes an element's size, or moves the elements around it.

| Property | What it does |
|---|---|
| [`overlay`](#overlay) | draws one or more images in front of an element's contents |
| [`overlay-origin`](#overlay-origin) | chooses how much of the element the overlay can use |
| [`overlay-size`](#overlay-size) | stretches the overlay, or keeps its shape |
| [`overlay-position`](#overlay-position) | chooses where the overlay goes, if it doesn't fill its area |
| [`overlay-tint`](#overlay-tint) | changes the colours of pictures and icons in the overlay |
| [`mask`](#mask) | uses an image to hide or fade the elements inside an element |
| [`mask-origin`](#mask-origin) | chooses how much of the element the mask can use |
| [`mask-size`](#mask-size) | stretches the mask, or keeps its shape |
| [`mask-position`](#mask-position) | chooses where the mask goes, if it doesn't fill its area |
| [`mask-offset`](#mask-offset) | makes the mask's area bigger or smaller |
| [`clip-path`](#clip-path) | cuts off everything outside a rectangle |

In the examples, `.card` is an element with other elements inside it.

- **The overlay's area** and **the mask's area** are the parts of the element that the image can use. Normally, that's
  the whole element, including its border.
- **Solid** means you can't see through something at all. **See-through** means you can see at least partly through it.
- **A [stacking context](position-and-stacking.md)** is an element whose contents are layered as one group. Elements
  outside the group can be in front of it or behind it, but not between its contents.

For lengths and colours, see [Units and colours](units-and-colours.md).

## overlay

Draws one or more images in front of an element's contents.

```css
.card {
    overlay: linear-gradient(to bottom, transparent 50%, #00000099);
}
```

This makes the bottom half of the card darker, along with everything on it. It gets darker towards the bottom.

**Values**

`none` removes the overlay. Otherwise, use any image from
[`background-image`](backgrounds-and-images.md#background-image). **To use several, put commas between them. The first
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
  contexts, such as elements with a `z-index`, a `transform` or an `opacity` below `1`. If their `z-index` is negative,
  they're behind it. To put the overlay in front of them all, add [`isolation:
  isolate`](position-and-stacking.md#isolation) to the element with the overlay.
- **Players can still use what's behind it.** If they click the overlay, the click goes to the element or its contents.
- **An [`icon()`](backgrounds-and-images.md#icon) or [`shape()`](backgrounds-and-images.md#shape) uses the element's
  [`color`](text-and-fonts.md#color),** unless you choose a colour in `icon()`. In an icon, that's only the parts that
  use `currentColor`. **At the moment, this only works if it's the only image.** In a list, or while one overlay fades
  into another, those parts and shapes are white.
- **At the moment, round corners and [`overflow`](scrolling-and-resizing.md#overflow) don't cut off the overlay.** To
  make it match a `border-radius` of `8px`, use [`clip-path: inset(0 round 8px)`](#clip-path).
- **If CrystalGUI can't use one of the images, it skips the whole line.** The log has a message that ends with
  `which the property does not take — skipping declaration`.

**Default:** `none` · **Inherited:** no · **Animates:** yes, in the same way as
[`background-image`](backgrounds-and-images.md#background-image)

**Used in:** [Use overlays and masks to draw over elements or cut them into
shapes](../styling/draw-and-cut-shapes-with-overlays-and-masks.md) and [Add icons](../styling/icons.md)

## overlay-origin

Chooses how much of the element the overlay can use.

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

**How it combines:** [`overlay-size`](#overlay-size) and [`overlay-position`](#overlay-position) use this area. It has
no effect without an [`overlay`](#overlay).

**Default:** `border-box` · **Inherited:** no · **Animates:** no

**Used in:** [Add icons](../styling/icons.md)

## overlay-size

Chooses whether the overlay stretches to fill its area, or keeps its shape.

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
| `fill` | stretches the image to fill its area. Icons and shapes don't stretch, so they go in the middle | `overlay-size: fill` |
| `contain` | makes the image as big as it can be without changing its shape or going outside its area | `overlay-size: contain` |
| `cover` | makes the image big enough to cover its whole area, without changing its shape. Parts of it can go outside the area | `overlay-size: cover` |
| `none` | uses the image's own size. It can be smaller or bigger than its area | `overlay-size: none` |

**How it combines:** `contain`, `cover` and `none` only change images that have a size of their own:

| Image | Its own size |
|---|---|
| `image()` and `sprite()` | the size of the area you choose. If you don't choose one, it's the picture size you give, or the picture's real size. Each pixel is `1px` |
| `asset()` | the size of that picture in the sheet. Each pixel is `1px` |
| `icon()` | the `width` and `height` in its SVG file, such as `16` |

Everything else always fills the area, including colours, gradients, shapes, grids, `paint()`, `cross-fade()` and lists
of images.

- **If the image doesn't fit exactly,** [`overlay-position`](#overlay-position) chooses where it goes. With `cover`, it
  chooses which part goes outside the area.
- **At the moment, parts that go outside the element aren't cut off,** even if it has `overflow: hidden`. To cut them
  off, add [`clip-path: inset(0)`](#clip-path).

**Default:** `fill` · **Inherited:** no · **Animates:** no

**Used in:** [Use overlays and masks to draw over elements or cut them into
shapes](../styling/draw-and-cut-shapes-with-overlays-and-masks.md) and [Add icons](../styling/icons.md)

## overlay-position

Chooses where the overlay goes in its area, if it isn't exactly the same size.

```css
.card {
    overlay: icon("crystalgui:trash");
    overlay-size: none;
    overlay-position: top right;
}
```

The icon is in the card's top-right corner, at its own size.

**Values**

Write one value, or two with a space between them:

| Value | What it does | Try |
|---|---|---|
| `left`, `right` | puts the overlay on that side | `overlay-position: left` |
| `top`, `bottom` | puts the overlay at the top or bottom | `overlay-position: bottom` |
| `center` | puts the overlay in the middle, either across or down | `overlay-position: center` |
| `0%`, `50%`, `100%` | `0%` is the same as `left` or `top`, `50%` is the same as `center`, and `100%` is the same as `right` or `bottom`. You can write `0` instead of `0%` | `overlay-position: 100% 0%` |

- **With one value,** the direction that you leave out is `center`. `top` and `bottom` set how far down it is. Any other
  value sets how far across it is.
- **With two values,** you can write the words in either order, so `top right` and `right top` are the same. If you only
  use percentages, the first sets how far across it is, and the second sets how far down.
- **At the moment, you can't use other percentages or lengths**, such as `25%` or `10px`. To leave a small gap, use
  padding with [`overlay-origin: content-box`](#overlay-origin).

**How it combines:** with [`overlay-size: fill`](#overlay-size), it has no effect, because the overlay fills its whole
area. It also has no effect on images that always fill their area, such as gradients.

**Default:** `center` · **Inherited:** no · **Animates:** no

**Used in:** [Use overlays and masks to draw over elements or cut them into
shapes](../styling/draw-and-cut-shapes-with-overlays-and-masks.md) and [Add icons](../styling/icons.md)

## overlay-tint

Changes the colours of the pictures and icons in an overlay. It works like looking at them through coloured glass.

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
  [`background-tint`](backgrounds-and-images.md#background-tint) only changes those parts, unless you use `monochrome`.

**Default:** white (`#ffffff`) · **Inherited:** no · **Animates:** yes

**Used in:** no guides at the moment

## mask

Uses an image to hide or fade the elements inside an element.

```css
.card {
    overflow: hidden;
    mask: image("mymod:textures/gui/heart.png");
}
```

Imagine that `heart.png` has a solid heart in the middle, and is completely see-through around it. You can only see the
elements inside the card where the heart is. The picture itself isn't drawn, so its colours don't matter. **Only how
see-through it is matters:**

| Where the picture is | The elements inside the card are |
|---|---|
| solid | as visible as usual |
| partly see-through | partly see-through too |
| completely see-through | hidden |

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | removes the mask | `mask: none` |
| `image()`, `sprite()` or `asset()` | hides or fades the elements inside, as the table above says. It has to be the only image | `mask: image("mymod:textures/gui/heart.png")` |
| A colour | makes all the elements inside as see-through as the colour. Use a hex colour or `rgb()`, not a colour name. At the moment, a completely see-through colour doesn't hide anything | `mask: #ffffff80` |

**How it combines:**

- **At the moment, a mask only works if [`overflow`](scrolling-and-resizing.md#overflow) cuts off the element's
  contents,** such as with `overflow: hidden`. Without that, the mask has no effect.
- **At the moment, a mask only changes the elements inside.** It doesn't change the element's own background, border,
  overlay or outline. It doesn't change the text in a `UIText` with a mask either. To mask a background or text, put it
  in an element inside the one with the mask.
- **At the moment, `mask` accepts other images, but they don't mask anything.** They include gradients, icons, shapes,
  grids, `paint()` and lists of images. They only cut off the elements inside at the edges of the mask's area.
- **At the moment, a mask always uses the whole picture file.** If you choose part of a picture, with `image()`,
  `sprite()` or `asset()`, the mask ignores that. Save the mask's picture in a file of its own.
- **At the moment, the picture only fits the part of the mask's area that shows.** If some of that area is hidden, such
  as when it's scrolled out of view, the whole picture is squashed into the rest.
- **Elements outside the mask's area are hidden.** [`mask-offset`](#mask-offset) can make that area smaller.
- **Players can still use the elements that a mask hides,** as long as `overflow` doesn't cut them off.
- Any value except `none` makes the element a stacking context, even if it doesn't hide anything.

**Default:** `none` · **Inherited:** no, but it also changes the elements inside · **Animates:** yes. A hex colour or
`rgb()` changes gradually to another one. At the moment, any other change happens all at once, halfway through

**Used in:** [Use overlays and masks to draw over elements or cut them into
shapes](../styling/draw-and-cut-shapes-with-overlays-and-masks.md)

## mask-origin

Chooses how much of the element the [`mask`](#mask) can use.

```css
.card {
    padding: 12px;
    overflow: hidden;
    mask: image("mymod:textures/gui/heart.png");
    mask-origin: content-box;
}
```

The heart fills the space inside the card's padding, instead of the whole card.

**Values**

| Value | Where the mask's area is | Try |
|---|---|---|
| `border-box` | the whole element, including its border and padding. `overflow` still hides anything on the border | `mask-origin: border-box` |
| `padding-box` | inside the border. It includes the padding | `mask-origin: padding-box` |
| `content-box` | inside both the border and the padding, where the contents go | `mask-origin: content-box` |

**How it combines:** [`mask-offset`](#mask-offset) then makes this area bigger or smaller. It has no effect without a
[`mask`](#mask) that works.

**Default:** `border-box` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

## mask-size

Chooses whether a [`mask`](#mask) stretches to fill its area, or keeps its shape.

```css
.card {
    overflow: hidden;
    mask: image("mymod:textures/gui/heart.png");
    mask-size: contain;
}
```

The heart is as big as it can be inside the card, but it isn't stretched.

**Values**

| Value | What it does | Try |
|---|---|---|
| `100% 100%` | stretches the picture to fill the mask's area | `mask-size: 100% 100%` |
| `contain` | makes the picture as big as it can be without changing its shape or going outside the mask's area | `mask-size: contain` |
| `cover` | makes the picture big enough to cover the mask's whole area, without changing its shape. **At the moment, this doesn't work, and the picture is squashed instead** | `mask-size: cover` |
| `auto` | uses the picture's own size. Each pixel is `1px`. **At the moment, a picture that's too big to fit in the element is squashed** | `mask-size: auto` |

These are different names from the ones in [`overlay-size`](#overlay-size). You can't use other sizes, such as `50px`
or `50% 50%`.

**How it combines:** it only changes a picture. A colour always fills the mask's area. **With `contain` or `auto`, the
elements inside are also hidden anywhere that the picture doesn't reach.**

**Default:** `100% 100%` · **Inherited:** no · **Animates:** no

**Used in:** [Use overlays and masks to draw over elements or cut them into
shapes](../styling/draw-and-cut-shapes-with-overlays-and-masks.md)

## mask-position

Chooses where a [`mask`](#mask) goes in its area, if it isn't exactly the same size.

```css
.card {
    overflow: hidden;
    mask: image("mymod:textures/gui/heart.png");
    mask-size: contain;
    mask-position: left;
}
```

If the card is wide, the heart is on its left side. Everything to the right of the heart is hidden.

**Values**

It has the same values as [`overlay-position`](#overlay-position): one or two of these, with a space between them.

| Value | What it does | Try |
|---|---|---|
| `left`, `right` | puts the mask on that side | `mask-position: right` |
| `top`, `bottom` | puts the mask at the top or bottom | `mask-position: top left` |
| `center` | puts the mask in the middle, either across or down | `mask-position: center` |
| `0%`, `50%`, `100%` | the same as `left` or `top`, then `center`, then `right` or `bottom` | `mask-position: 0% 100%` |

**How it combines:** with [`mask-size: 100% 100%`](#mask-size), it has no effect, because the mask fills its whole area.
It has no effect on colours either.

**Default:** `center` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

## mask-offset

Makes the area of a [`mask`](#mask) bigger or smaller, by the same distance on all four sides.

```css
.card {
    overflow: hidden;
    mask: #ffffff;
    mask-offset: -10px;
}
```

This hides a `10px` strip of the card's contents along each side. The white mask doesn't change the rest, because it's
solid.

**Values**

| Value | What it does | Try |
|---|---|---|
| A positive length or percentage | makes the mask's area bigger | `mask-offset: 10px` |
| A negative length or percentage | makes the mask's area smaller. Anything outside it is hidden | `mask-offset: -10px` |
| `0` | doesn't change the mask's area | `mask-offset: 0` |

You can use `px` or `%`, but not `em`. For the left and right sides, a percentage is part of the area's width. For the
top and bottom, it's part of its height. So `-50%` makes the area so small that nothing shows.

**How it combines:** it changes the area from [`mask-origin`](#mask-origin). Then [`mask-size`](#mask-size) and
[`mask-position`](#mask-position) use the new area. Even if the area is bigger than the element, `overflow` still cuts
off the element's contents.

**Default:** `0` · **Inherited:** no · **Animates:** yes, if both values use the same unit. Otherwise, it changes all at
once, halfway through. **Here, `0` counts as `0px`**, so use `0%` to change gradually to or from a percentage

**Used in:** [Use overlays and masks to draw over elements or cut them into
shapes](../styling/draw-and-cut-shapes-with-overlays-and-masks.md)

## clip-path

Cuts off everything outside a rectangle. It cuts off both the element and its contents.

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
| **Distances** | one to four lengths or percentages. They say how far to move each side inwards, in the same order as [`padding`](spacing.md#padding): top, right, bottom, then left. A negative distance moves a side outwards | you have to write at least one. [Shorthands](shorthands.md) says how one, two or three values work | `clip-path: inset(0 10px)` |
| **`round`, then a length or percentage** (optional) | rounds all four of the rectangle's corners by the same amount | the corners are square | `clip-path: inset(4px round 12px)` |

- **Use `px` or `%`,** but not `em`. `0` doesn't need a unit.
- **A percentage distance** is part of the element's height for the top and bottom, and part of its width for the left
  and right. **A percentage after `round`** is part of the new rectangle's width and height, so `50%` makes an oval. If
  the rectangle is square, that's a circle.
- **At the moment, you can only use one size after `round`,** so you can't give each corner its own. `circle()`,
  `ellipse()`, `polygon()` and `path()` don't work either.
- **If the distances are too big,** there's nothing left of the rectangle, so the element and its contents are hidden.

**How it combines:**

- **Players can't click the parts that are cut off.** A click there goes to whatever is behind them.
- **It also cuts off an [`overlay`](#overlay),** even where `border-radius` and `overflow` don't.
- **[`border-radius`](borders-and-corners.md#border-radius) doesn't round the rectangle.** To keep an element's round
  corners when you cut off part of it, use the same size after `round`.
- **An [`outline`](borders-and-corners.md#outline) that's a line goes around the part that's left.** If the outline is
  an image, it's cut off instead.
- **It cuts off a [`filter`](filters-and-effects.md#filter)'s blur or shadow too,** because the filter comes first. A
  negative distance can make room for it.
- **[`overflow`](scrolling-and-resizing.md#overflow) is different.** It only cuts off an element's contents, where they
  go past its sides. It doesn't cut off the element itself.
- **At the moment, some elements inside aren't cut off:** ones with `position: absolute`, and ones that are stacking
  contexts, such as elements with a `z-index`, a `transform` or an `opacity` below `1`. Players can still see and click
  them. **To cut them off too, add [`isolation: isolate`](position-and-stacking.md#isolation) to the element with
  `clip-path`.**

**Default:** `none` · **Inherited:** no, but it also cuts off the elements inside · **Animates:** yes

To change smoothly, both values need to use `inset()`. The same parts also need the same unit, but `0` works with both
`px` and `%`:

| From | To | What happens |
|---|---|---|
| `inset(0)` | `inset(0 0 50%)` | the bottom side moves up smoothly |
| `none` | `inset(0 0 50%)` | it changes all at once, halfway through, because `none` isn't an `inset()` |
| `inset(10px)` | `inset(0 0 50%)` | it changes all at once, halfway through, because the bottom changes from `px` to `%` |

**Used in:** [Use overlays and masks to draw over elements or cut them into
shapes](../styling/draw-and-cut-shapes-with-overlays-and-masks.md)
