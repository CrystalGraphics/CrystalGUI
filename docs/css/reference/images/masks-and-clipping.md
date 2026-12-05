---
title: Masks and clipping
description: Every value for hiding part of an element with a mask or clip-path.
sidebar_position: 4
kind: reference
---

# Masks and clipping

<!-- remake: python tools/studio/studio.py take css/reference/images/masks-and-clipping -->

Two features hide part of an element or its contents, like cutting a shape out of paper. A **mask** uses an image
to choose what to hide. **`clip-path`** cuts off everything outside a rectangle, which can have round corners. Neither
of them changes an element's size, or moves the elements around it.

Here's the same picture of a fountain with each one, and with an [overlay](overlays.md#overlay), which draws in front
instead. The overlay is a gradient that darkens it towards the bottom. The
mask is `heart.png`, a picture of a white heart that's see-through around it, so only the part of the fountain inside
the heart shows. `clip-path` keeps a smaller rectangle in the middle:

<p><img src="../../../../images/css/reference/images/overlays/overview.webp" alt="Four pictures of a fountain. The first is plain. The second gets darker towards the bottom. The third is cut into a heart shape. The fourth is cut down to a smaller rectangle in the middle" width="648"></p>

<details>
<summary>The rest of the CSS in this picture</summary>

The fountain is an element inside each card, because a mask only hides what's inside. Each card has this CSS:

```css
.card {
    width: 150px;
    height: 100px;
    overflow: hidden;
}
```

**The `clip-path` pictures have this instead:**

```css
.card {
    width: 150px;
    height: 100px;
    align-items: center;
    justify-content: center;
    color: #ffffff;
}
```

**The one with the gold circle has this:**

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

| Property | What it does |
|---|---|
| [mask](#mask) | uses an image to hide or fade the elements inside an element |
| [mask-origin](#mask-origin) | chooses how much of the element the mask can use |
| [mask-size](#mask-size) | stretches the mask, or keeps its shape |
| [mask-position](#mask-position) | chooses where the mask goes, if it doesn't fill its area |
| [mask-offset](#mask-offset) | makes the mask's area bigger or smaller |
| [clip-path](#clip-path) | cuts off everything outside a rectangle |

In the examples, `.card` is an element with other elements inside it.

- **The mask's area** is the part of the element that the image can use. Normally, that's
  the whole element, including its border.
- **Solid** means you can't see through something at all. **See-through** means you can see at least partly through it.
- **A [stacking context](../position-and-stacking.md)** is an element whose contents are layered as one group. Elements
  outside the group can be in front of it or behind it, but not between its contents.

For lengths and colours, see [Units](../values/units.md) and [Colours](../values/colours.md).

---

## mask

Uses an image to hide or fade the elements inside an element.

A mask is usually a picture that's solid in some places and see-through in others. These are the two that this page
uses, twice as big. Each one is 48 pixels wide and 48 tall, and a thin grey line shows the edges of the file. Where it's
see-through, you see the dark background. `heart.png` is a white heart, and completely see-through around it.
`spotlight.png` is a white circle that gets more see-through towards its edges:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/mask-files.webp" alt="Two enlarged pictures on a dark background, each with a thin grey line around its edges. heart.png is a white heart. spotlight.png is a white circle that fades out towards its edges" width="284"></p>

Each card below has a picture of a fountain in an element inside it. With `heart.png`, only the part of the fountain
inside the heart shows. The spotlight fades the fountain out towards its edges. The see-through colour fades all of it:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/mask.webp" alt="Four pictures of a fountain. The first shows all of it. The second is cut into a heart shape. The third fades out around an oval. The whole last one is see-through" width="648"></p>

<details>
<summary>The rest of the CSS in this picture</summary>

In the `mask`, `mask-size`, `mask-position` and `mask-offset` pictures, the fountain fills the card. In this one, each
card has this CSS:

```css
.card {
    width: 150px;
    height: 100px;
    overflow: hidden;
}
```

</details>

```css
.card {
    overflow: hidden;
    mask: image("mymod:textures/gui/heart.png");
}
```

You can only see the elements inside the card where the heart is. The picture itself isn't drawn, so its white doesn't
matter. **Only how see-through it is matters:**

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

- **At the moment, a mask only works if [overflow](../scrolling-and-resizing.md#overflow) cuts off the element's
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
- **Elements outside the mask's area are hidden.** [mask-offset](#mask-offset) can make that area smaller.
- **Players can still use the elements that a mask hides,** as long as `overflow` doesn't cut them off.
- Any value except `none` makes the element a stacking context, even if it doesn't hide anything.

**Default:** `none` · **Inherited:** no, but it also changes the elements inside · **Animates:** yes. A hex colour or
`rgb()` changes gradually to another one. At the moment, any other change happens all at once, halfway through

**Used in:** [Use overlays, masks and clip-path to draw over elements or cut them into
shapes](../../styling/draw-and-cut-shapes-with-overlays-masks-and-clip-path.md)

---

## mask-origin

Chooses how much of the element the [mask](#mask) can use.

Here, the fountain covers the padding too. With `padding-box`, the heart fills all of the space inside the border. With
`content-box`, it stays inside the padding. At the moment, `border-box` would look the same as `padding-box` here:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/mask-origin.webp" alt="Two cards with a thick brown border, and a fountain cut into a heart shape. With padding-box, the heart fills the space inside the border. With content-box, the heart is smaller, with a gap around it" width="480"></p>

<details>
<summary>The rest of the CSS in this picture</summary>

Each card has this CSS:

```css
.card {
    width: 150px;
    height: 100px;
    padding: 14px;
    border: 10px solid #5c4526;
    overflow: hidden;
    mask: image("mymod:textures/gui/heart.png");
}
```

</details>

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
| `border-box` | the whole element, including its border and padding. `overflow` still hides anything on the border. **At the moment, a picture that fills the area looks the same as with `padding-box`,** because it only fits the part that shows | `mask-origin: border-box` |
| `padding-box` | inside the border. It includes the padding | `mask-origin: padding-box` |
| `content-box` | inside both the border and the padding, where the contents go | `mask-origin: content-box` |

**How it combines:** [mask-offset](#mask-offset) then makes this area bigger or smaller. It has no effect without a
[mask](#mask) that works.

**Default:** `border-box` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## mask-size

Sets how big the [mask](#mask)'s picture is inside the **mask's area**. Normally, that area is the whole element.

In these cards, you can see the mask's area, because it's the brown background. At the moment, a mask doesn't hide the
element's own background, only the elements inside it. Each card is `150px` wide and `100px` tall, and `heart.png` is
48 pixels wide and 48 tall:

- **`100% 100%`** stretches the heart to fill the area, so it's `150px` wide and `100px` tall.
- **`contain`** makes it as big as it can be without stretching it: `100px` wide and `100px` tall, as tall as the card.
- **`auto`** keeps it at its own size, `48px` wide and `48px` tall.

The fountain only shows inside the heart. Everywhere else, it's hidden, so you see the brown background:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/mask-size.webp" alt="Three brown cards with a fountain cut into a heart shape. With 100% 100%, the heart is stretched as wide as the card. With contain, it's as tall as the card and isn't stretched, with brown on either side. With auto, it's a small heart in the middle of the brown card" width="724"></p>

<details>
<summary>The rest of the CSS in these pictures</summary>

In these pictures and the `mask-offset` ones below, each card has this CSS:

```css
.card {
    width: 150px;
    height: 100px;
    background: #5c4526;
    overflow: hidden;
    mask: image("mymod:textures/gui/heart.png");
}
```

</details>

```css
.card {
    overflow: hidden;
    mask: image("mymod:textures/gui/heart.png");
    mask-size: contain;
}
```

The heart is as big as it can be inside the card, but it isn't stretched. [mask-position](#mask-position) chooses
where it goes.

**Values**

| Value | What it does | Try |
|---|---|---|
| `100% 100%` | stretches the picture to fill the mask's area | `mask-size: 100% 100%` |
| `contain` | makes the picture as big as it can be without changing its shape or going outside the mask's area | `mask-size: contain` |
| `cover` | makes the picture big enough to cover the mask's whole area, without changing its shape. **At the moment, this doesn't work, and the picture is squashed instead** | `mask-size: cover` |
| `auto` | uses the picture's own size. Each pixel is `1px`. **At the moment, a picture that's too big to fit in the element is squashed** | `mask-size: auto` |

These are different names from the ones in [overlay-size](overlays.md#overlay-size). You can't use other sizes, such as `50px`
or `50% 50%`.

**How it combines:** it only changes a picture. A colour always fills the mask's area. **With `contain` or `auto`, the
elements inside are hidden anywhere that the picture doesn't reach,** as the brown parts of the cards show.

**Default:** `100% 100%` · **Inherited:** no · **Animates:** no

**Used in:** [Use overlays, masks and clip-path to draw over elements or cut them into
shapes](../../styling/draw-and-cut-shapes-with-overlays-masks-and-clip-path.md)

---

## mask-position

Chooses where a [mask](#mask) goes in its area, if it isn't exactly the same size.

Here's the whole fountain in the same card, with no mask, so you can compare it with the pieces below:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/mask-position-whole.webp" alt="A whole picture of a fountain filling a card" width="236"></p>

With `mask-size: auto`, the heart is 48 by 48, much smaller than the card. Each heart goes where its label says, and
only shows the piece of the fountain that's there. The rest of the card is brown:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/mask-position.webp" alt="Nine brown cards, each with a small heart-shaped piece of the fountain. They're in the top left corner, at the top, in the top right corner, on the left, in the middle, on the right, in the bottom left corner, at the bottom, and in the bottom right corner" width="724"></p>

<details>
<summary>The rest of the CSS in these pictures</summary>

Each card has this CSS:

```css
.card {
    width: 150px;
    height: 100px;
    background: #5c4526;
    overflow: hidden;
    mask: image("mymod:textures/gui/heart.png");
    mask-size: auto;
}
```

</details>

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

It has the same values as [overlay-position](overlays.md#overlay-position): one or two of these, with a space between them.

| Value | What it does | Try |
|---|---|---|
| `left`, `right` | puts the mask on that side | `mask-position: right` |
| `top`, `bottom` | puts the mask at the top or bottom | `mask-position: top left` |
| `center` | puts the mask in the middle, either across or down | `mask-position: center` |
| `0%`, `50%`, `100%` | the same as `left` or `top`, then `center`, then `right` or `bottom` | `mask-position: 0% 100%` |

**How it combines:** with [mask-size: 100% 100%](#mask-size), it has no effect, because the mask fills its whole area.
It has no effect on colours either.

**Default:** `center` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## mask-offset

Moves all four edges of the [mask](#mask)'s area in or out, by the same distance. A negative offset moves them in, so
the area is a smaller rectangle. The mask's picture fits that rectangle, and everything outside it is hidden.

These cards are the same as in [mask-size](#mask-size): the brown background is the mask's area, and the heart
stretches to fill it. Each card is `150px` wide and `100px` tall:

- **With `0`,** the area is the whole card, so the heart is `150px` by `100px`.
- **`-10px`** moves each edge `10px` in. The area is `130px` by `80px`, and so is the heart.
- **`-25%`** moves the left and right edges in by a quarter of the card's width, and the top and bottom edges by a
  quarter of its height. The area is `75px` by `50px`, half as wide and half as tall as the card.

<p><img src="../../../../images/css/reference/images/masks-and-clipping/mask-offset.webp" alt="Three brown cards with a fountain cut into a heart shape. With 0, the heart is as big as the card. With -10px, it's a little smaller, with a brown strip around it. With -25%, it's half as wide and half as tall, in the middle of the card" width="724"></p>

```css
.card {
    overflow: hidden;
    mask: image("mymod:textures/gui/heart.png");
    mask-offset: -10px;
}
```

This fits the heart into a rectangle that's `10px` in from each of the card's edges. The card's contents outside that
rectangle are hidden.

A positive offset moves the edges out, past the element. **At the moment, that doesn't change a picture that fills the
area,** such as this heart, because the picture only fits the part of the area that shows.

**Values**

| Value | What it does | Try |
|---|---|---|
| A positive length or percentage | makes the mask's area bigger. **At the moment, this doesn't change a picture that fills the area,** because it only fits the part that shows | `mask-offset: 10px` |
| A negative length or percentage | makes the mask's area smaller. Anything outside it is hidden | `mask-offset: -10px` |
| `0` | doesn't change the mask's area | `mask-offset: 0` |

You can use `px` or `%`, but not `em`. For the left and right sides, a percentage is part of the area's width. For the
top and bottom, it's part of its height. So `-50%` makes the area so small that nothing shows.

**How it combines:** it changes the area from [mask-origin](#mask-origin). Then [mask-size](#mask-size) and
[mask-position](#mask-position) use the new area. Even if the area is bigger than the element, `overflow` still cuts
off the element's contents.

**Default:** `0` · **Inherited:** no · **Animates:** yes, if both values use the same unit. Otherwise, it changes all at
once, halfway through. **Here, `0` counts as `0px`**, so use `0%` to change gradually to or from a percentage

In this clip, `-50%` hides the whole fountain. While players point at `.scene`, the dark area around the card, both
cards change to `mask-offset: 0%`. The first shows the fountain straight away. The second opens gradually:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/mask-offset-change.webp" alt="A clip of two cards. While players point at the area around them, the first suddenly shows a fountain. In the second, the fountain appears in the middle, then spreads out to the edges. Both are hidden again afterwards" width="480"></p>

<details>
<summary>The rest of the CSS in this clip</summary>

Both cards have this CSS, as well as the CSS in the label:

```css
.card {
    width: 150px;
    height: 100px;
    overflow: hidden;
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

Cuts an element down to a rectangle, like cropping a photo. Only the part inside the rectangle is drawn, for the element
and everything inside it. The rest isn't drawn, and players can't click it.

**`inset()` says where the rectangle is: how far each of its sides is from the element's own sides.** Here's
`clip-path: inset(20px 40px 30px 60px)` on a card `240px` wide and `160px` tall. The faint picture is the whole card, so
you can see what's cut off. The gold line goes around the rectangle that's kept, and each gap has its distance:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/clip-path-inset.webp" alt="A picture of a moon gate, faint except for a rectangle inside it, which has a gold line around it. The gap above the rectangle is labelled 20px, the gap on its right 40px, the gap below it 30px and the gap on its left 60px" width="272"></p>

The distances go in the same order as [padding](../spacing.md#padding): top, right, bottom, then left. So the
rectangle starts `20px` below the card's top edge, `40px` in from its right edge, `30px` up from its bottom edge and
`60px` in from its left edge. That leaves a rectangle `140px` wide and `110px` tall.

Here are some more, on a smaller card. The last three rectangles have round corners, because they use `round`. The
fourth one also cuts off part of the words:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/clip-path.webp" alt="Six pictures of a moon gate. The first isn't cut. The second is cut on every side. The third is only narrower. The fourth is only the top half, with round corners. The fifth has very round corners. The last is an oval" width="724"></p>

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
| **Distances** | one to four lengths or percentages. They say how far to move each side inwards, in the same order as [padding](../spacing.md#padding): top, right, bottom, then left. A negative distance moves a side outwards | you have to write at least one. [Shorthands](../shorthands.md) says how one, two or three values work | `clip-path: inset(0 10px)` |
| **`round`, then a length or percentage** (optional) | rounds all four of the rectangle's corners by the same amount | the corners are square | `clip-path: inset(4px round 12px)` |

Here's each distance on its own: top, right, bottom, then left:

<p><img src="../../../../images/css/reference/images/masks-and-clipping/clip-path-sides.webp" alt="Four pictures of a moon gate. The first is cut off at the top, the second on the right, the third at the bottom and the fourth on the left" width="480"></p>

- **Use `px` or `%`,** but not `em`. `0` doesn't need a unit.
- **A percentage distance** is part of the element's height for the top and bottom, and part of its width for the left
  and right. **A percentage after `round`** is part of the new rectangle's width and height, so `50%` makes an oval. If
  the rectangle is square, that's a circle.
- **At the moment, you can only use one size after `round`,** so you can't give each corner its own. `circle()`,
  `ellipse()`, `polygon()` and `path()` don't work either.
- **If the distances are too big,** there's nothing left of the rectangle, so the element and its contents are hidden.

**How it combines:**

- **Players can't click the parts that are cut off.** A click there goes to whatever is behind them.
- **It also cuts off an [overlay](overlays.md#overlay),** even where `border-radius` and `overflow` don't.
- **[border-radius](../borders/borders-and-corners.md#border-radius) doesn't round the rectangle.** To keep an element's
  round corners when you cut off part of it, use the same size after `round`. Both cards have the same
  `border-radius`. Only the second one also uses `round`:

  <p><img src="../../../../images/css/reference/images/masks-and-clipping/clip-path-corners.webp" alt="Two top halves of a picture of a moon gate, with round top corners. In the first, the bottom corners are square. In the second, they're round too" width="480"></p>

- **An [outline](../borders/outlines.md#outline) that's a line goes around the part that's left.** If the
  outline is an image, it's cut off instead. Here, the same gold outline moves in with the card's new edges:

  <p><img src="../../../../images/css/reference/images/masks-and-clipping/clip-path-outline.webp" alt="Two pictures of a moon gate with gold outlines. The first outline goes around the whole card. In the second, the card is smaller, and the outline goes around the part that's left" width="480"></p>

- **It cuts off a [filter](filters.md#filter)'s blur or shadow too,** because the filter comes first. A
  negative distance can make room for it.
- **[overflow](../scrolling-and-resizing.md#overflow) is different.** It only cuts off an element's contents, where they
  go past its sides. It doesn't cut off the element itself.
- **At the moment, some elements inside aren't cut off:** ones with `position: absolute`, and ones that are stacking
  contexts, such as elements with a `z-index`, a `transform` or an `opacity` below `1`. Players can still see and click
  them. **To cut them off too, add [isolation: isolate](../position-and-stacking.md#isolation) to the element with
  `clip-path`.**
  Here, the gold circle has `position: absolute`. At the moment, the first `clip-path` doesn't cut it off. With
  `isolation: isolate`, the second one does:

  <p><img src="../../../../images/css/reference/images/masks-and-clipping/clip-path-isolation.webp" alt="Two pictures of a moon gate, cut down to a smaller rectangle. In the first, there's a whole gold circle over its top right corner. In the second, with isolation: isolate, most of the circle is cut off" width="480"></p>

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
