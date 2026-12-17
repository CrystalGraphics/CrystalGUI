---
title: Backgrounds
description: Every value for background colours and images, and for how items and entities are shown.
sidebar_position: 2
kind: reference
---

# Backgrounds

<!-- remake: python tools/studio/studio.py take css/reference/images/backgrounds -->

A **background** is what an element draws behind its text and the elements inside it. It can be a colour, such as dark
brown, or an **image**. In CSS, an image can be a picture from a file, an icon, a simple shape or a pattern. It can also
be a **gradient**, which blends from one colour into another. One element can have several images, in front of one
colour.

Here's one of each. The first card is a colour. The others are images: a picture of a treasure map, an icon of a
bottle, a tick shape, a grid pattern, and a gradient from gold to orange-red:

<p><img src="../../../../images/css/reference/images/backgrounds/overview.webp" alt="Six dark cards in three rows. The first is filled with blue-green. The others show a treasure map, a purple bottle, a white tick, thin lines like squared paper, and a fade from gold to orange-red" width="724"></p>

Images can move, too. In the first card here, a [material()](image-values.md#material), which is a shader of your own,
runs light round the edges. The second draws an [animated picture](image-values.md#animated-pictures), Nyan Cat, which
plays by itself:

<p><img src="../../../../images/css/reference/images/image-values/overview-moving.webp" alt="Two moving cards. In the first, cyan, violet and pink light runs round the edges of a dark card. In the second, Nyan Cat runs with a rainbow behind it" width="880"></p>

<details>
<summary>The rest of the CSS in these pictures</summary>

The labels have the CSS that's different in each panel. Some cards are in front of the screenshot, so you can see what's
see-through. The others are on a dark background. Unless the page gives other CSS below a picture, the card has this CSS
too. Only some of them have the word *Card* inside:

```css
.card {
    width: 140px;
    height: 90px;
    align-items: center;
    justify-content: center;
    border-radius: 8px;
    color: #ffffff;
}
```

The two moving cards are bigger, on a dark background:

```css
.card {
    width: 250px;
    height: 150px;
    border-radius: 8px;
}
```

The one with Nyan Cat also has `width: 150px`, because `nyan.webp` is a square file, so it isn't squashed.
</details>

Without a background, you can see through an element to whatever is behind it. Most elements start without one, but
CrystalGUI gives some of them a background, such as buttons. The last two properties on this page aren't about
backgrounds. They change how Minecraft's own items and entities are shown.

| Property | What it does |
|---|---|
| [background](#background) | sets the colour and the images together |
| [background-color](#background-color) | sets only the colour |
| [background-image](#background-image) | sets only the images, such as gradients, pictures and icons |
| [background-size](#background-size) | how big a picture is drawn |
| [background-position](#background-position) | where a picture sits |
| [background-repeat](#background-repeat) | whether it's drawn again to fill the element |
| [background-origin](#background-origin) | the area the picture is placed in |
| [background-attachment](#background-attachment) | whether it scrolls with the contents |
| [background-clip](#background-clip) | where the colour and pictures are cut off |
| [background-tint](#background-tint) | changes the colours of the images |
| [object-fit](#object-fit) | chooses how a picture fills an `image` element, or how big an entity is in an `EntityView` |
| [object-position](#object-position) | chooses where that picture sits |
| [cycle-period](#cycle-period) | sets how long an `ItemView` shows each item, if it shows several in turn |

**Every way to make an image** is on [Image values](image-values.md#image). They all work in
[overlay](overlays.md#overlay), [outline](../borders/outlines.md#outline) and
[mask](masks-and-clipping.md#mask) too.

In the examples, `.card` is an element with other elements inside it.

- **A solid colour** is one you can't see through at all. **A see-through colour** is one you can see at least partly
  through.
- **An angle** is a number and a unit, such as `45deg`. [Units](../values/units.md#angles)
  lists all of an angle's units.

For lengths and colours, see [Units](../values/units.md) and [Colours](../values/colours.md).

---

## background

Sets an element's background colour, its background images, or both.

Each card is in front of a screenshot of Minecraft. You can see through the first card because it doesn't have a
background. The second has a colour. The third has a gradient in front of the colour, and the last has a grid, a
gradient and a colour:

<p><img src="../../../../images/css/reference/images/backgrounds/background.webp" alt="Four cards with the word Card, in front of a red bridge. You can see through the first one. The second is dark brown. The third fades from gold on the left to dark brown on the right. The last has thin lines like squared paper over a brown gradient" width="744"></p>

<details>
<summary>The rest of the CSS in these pictures</summary>

The labels have the CSS that's different in each panel. Some cards are in front of the screenshot, so you can see what's
see-through. The others are on a dark background. Unless the page gives other CSS below a picture, the card has this CSS
too. Only some of them have the word *Card* inside:

```css
.card {
    width: 140px;
    height: 90px;
    align-items: center;
    justify-content: center;
    border-radius: 8px;
    color: #ffffff;
}
```

</details>

```css
.card {
    background: linear-gradient(to right, gold, transparent) #2b2118;
}
```

This draws a gradient in front of dark brown. The gradient is gold on the left, and gets more see-through towards the
right. At the right side, you can only see the brown.

**Values**

Write any of these parts, with a space between them. Only the images and the colour are needed for most backgrounds:

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Images** | draws one or more images in front of the colour. Use any image from [background-image](#background-image), with commas between them. The first one is in front of the others | there are no images | `background: linear-gradient(gold, tomato)` |
| **Colour** | fills the element behind the images. Use any value from [background-color](#background-color). If you use several images, put the colour beside the **last** one | it's `transparent` | `background: #2b2118` |
| **Position** | where a picture sits. Use a value of [background-position](#background-position) | the top left | `background: url("mymod:textures/gui/scroll.png") center` |
| **Size**, after the position and a `/` | how big the picture is drawn. Use a value of [background-size](#background-size) | its own size | `background: url("mymod:textures/gui/scroll.png") center / contain` |
| **Repeat** | whether it's drawn again. Use a value of [background-repeat](#background-repeat) | it repeats | `background: url("mymod:textures/gui/scroll.png") no-repeat` |
| **One or two boxes** | one sets both [background-origin](#background-origin) and [background-clip](#background-clip). With two, the first is the origin | the usual areas | `background: url("mymod:textures/gui/scroll.png") content-box` |

To remove the colour and the images, write `background: none`.

The first card places one copy of a treasure map in the middle of a teal card. The second puts it bottom right, as big
as fits. The third covers the card with it, and the last has a gradient over a repeating map:

<p><img src="../../../../images/css/reference/images/backgrounds/background-parts.webp" alt="Four cards. A small treasure map in the middle of a teal card; a larger map at the bottom right of a dark card; a map covering a whole card; and a repeating map under a see-through gradient" width="724"></p>

Here, the grid is in front of the gradient, and the gradient is in front of the dark brown:

```css
.card {
    background: grid(16px, #ffffff22), linear-gradient(#5c4526, transparent) #2b2118;
}
```

**How it combines:** `background` is a [shorthand](../shorthands.md). **It sets every `background-` property on this page**, even if
you leave its part out. It always sets [background-tint](#background-tint) back to white, which doesn't change the images.

- **To change only one of them, put its property below `background`.** If it's above, `background` replaces it.
- **With several images, each can have its own parts,** such as `url(a.png) center no-repeat, url(b.png)`. See
  [a value for each image](#a-value-for-each-image).
- **A size needs a position before it,** such as `center / cover`.

**Default:** there's no background, because the colour is `transparent` and there are no images · **Inherited:** no, but
if an element has no background, you see its container's background behind it · **Animates:** yes.
[background-image](#background-image) says how images change

**Used in:** [Add backgrounds and gradients](../../styling/backgrounds-and-gradients.md)

---

## background-color

Fills an element with one colour, behind its images.

The second colour is see-through, so you can still see some of the bridge:

<p><img src="../../../../images/css/reference/images/backgrounds/background-color.webp" alt="Four cards with the word Card, in front of a red bridge. You can see through the first one. You can see part of the bridge through the second, which is dark brown. The third is solid dark brown, and the last is blue-green" width="744"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.card {
    width: 140px;
    height: 90px;
    align-items: center;
    justify-content: center;
    border-radius: 8px;
    color: #ffffff;
}
```

</details>

```css
.card {
    background-color: #2b211899;
}
```

This fills the card with a see-through dark brown, so you can still see some of what's behind the card.

**Values**

| Value | What it does | Try |
|---|---|---|
| A colour | fills the element with that colour. [Colours](../values/colours.md) has every way to write one | `background-color: gold` |
| `transparent` | removes the colour | `background-color: transparent` |
| `currentcolor` | the element's own [color](../text/effects.md#color), which can be inside [color-mix()](../values/colours.md#mix-two-colours) | `background-color: currentcolor` |

You can't use `none`. A whole number counts as a colour, but it's hard to tell which one.

**How it combines:** CrystalGUI draws the colour first, then the [images](#background-image), then the border. The
contents are in front of all three.

- **Where an image is solid, it hides the colour.**
- **[border-radius](../borders/borders-and-corners.md#border-radius) rounds its corners.**
- **[background-tint](#background-tint) doesn't change this colour.** It only changes the images.
- **[background](#background) sets the colour too**, so put `background-color` below it.

**Default:** `transparent` · **Inherited:** no · **Animates:** yes

**Used in:** [Add backgrounds and gradients](../../styling/backgrounds-and-gradients.md)

---

## background-image

Draws one or more images behind an element's contents, such as a gradient, a picture or an icon.

Both cards have the same two images, in a different order. **The first image is in front.** In the second card, the
gradient is solid, so it hides the grid:

<p><img src="../../../../images/css/reference/images/backgrounds/background-image.webp" alt="Two cards. The first has dark lines in front of a gold and orange-red gradient. The second only shows the gradient" width="368"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.card {
    width: 140px;
    height: 90px;
    align-items: center;
    justify-content: center;
    border-radius: 8px;
    color: #ffffff;
}
```

</details>

```css
.card {
    background-image: linear-gradient(to bottom, #5c4526, #2b2118);
}
```

This is a gradient. The top of the card is brown, and gradually gets darker towards the bottom.

**Values**

`none` removes the images. Otherwise, use one or more [image values](image-values.md#image). **To use several, put commas between them.
The first one is in front**, and each one after it is behind the one before.

**A whole picture, from `url()` or `image()`, is drawn at its own size and repeated** from the top left until the
element is full. [background-size](#background-size), [background-position](#background-position) and
[background-repeat](#background-repeat) change that. Gradients, sprites and patterns have no size of their own, so
they fill the element. Icons and shapes fill it too, keeping their proportions.

You can also use one colour, as a hex colour or with `rgb()`, but not a colour name. To fill an element with a colour,
use [background-color](#background-color) instead.

---

### How the images combine, and how they change

**How it combines:** CrystalGUI draws the images in front of [background-color](#background-color), but behind the
border and the contents.

- **[border-radius](../borders/borders-and-corners.md#border-radius) rounds the corners of the images.**
- **The border is drawn in front of the images, so a thick border hides their edges.** A see-through border
  shows them through it.
- **If CrystalGUI can't use one of the images, it skips the whole line.** The log has a message that ends with
  `which the property does not take — skipping declaration`. It starts with the stylesheet's name and the number of the
  line where the rule starts, such as `mymod:quests:12`.
- **A picture that looks blocky** when it's enlarged can be smoothed with
  [image-rendering](image-values.md#image-rendering).
- **A picture's file can also be named with [url()](../values/url.md)**, such as `url("mymod:textures/gui/scroll.png")`.
- **[background](#background) sets the images too**, so put [background-image](#background-image) below it.

**Default:** `none` · **Inherited:** no · **Animates:** yes

How the images change depends on what they are:

| From | To | What happens |
|---|---|---|
| a gradient | another gradient with the same direction and number of colours | the colours and their positions change gradually. For radial gradients, the shape, size and position have to match instead of the direction |
| a hex colour or `rgb()` | another hex colour or `rgb()` | it changes gradually |
| any other image, or `none` | a different image, or `none` | the first fades out while the second fades in |

In this clip, each card starts with the same gradient, and the label is the CSS for while the mouse is over the card. In
the first, the colours change. In the second, the gradient fades out while the treasure map from [image()](image-values.md#image)
fades in. In the third, the gradient fades out:

<p><img src="../../../../images/css/reference/images/backgrounds/background-image-change.webp" alt="A clip of the mouse moving onto three cards with a gold and orange-red gradient, then away. The first card's colours gradually change to dark blue and blue-green. The second fades into a picture of a treasure map. The third fades out completely. They all go back when the mouse leaves" width="724"></p>

<details>
<summary>The rest of the CSS in this clip</summary>

All three cards have this CSS:

```css
.card {
    width: 100px;
    height: 60px;
    border-radius: 8px;
    background-image: linear-gradient(gold, tomato);
    transition: background-image 1s;
}
```

</details>

**Used in:** [Add backgrounds and gradients](../../styling/backgrounds-and-gradients.md), [Use images and Minecraft's
sprites](../../styling/images-and-sprites.md) and [Add icons](../../styling/icons.md)

---

## background-size

Sets how big a background picture is drawn.

The same 64-pixel treasure map in a bigger card, drawn once. `auto` is its own size. One length sets the width, and the
height follows the picture's shape. Two set both. `contain` makes it as big as fits, and `cover` big enough to fill the
card:

<p><img src="../../../../images/css/reference/images/backgrounds/background-size.webp" alt="Six cards with a treasure map: at its own size; half that size; squashed wide at 120 by 40 pixels; as tall as the card; filling the card with its top and bottom cut off; and stretched to the card's shape" width="724"></p>

```css
.card {
    background-image: url("mymod:textures/gui/scroll.png");
    background-size: cover;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | a picture keeps its own size. Anything without one fills the area | `background-size: auto` |
| one length or percentage | that wide. The height follows the picture's shape. `32px` draws the 64-pixel map at half size | `background-size: 32px` |
| two lengths or percentages | the width, then the height. A percentage is part of the area, so `50% 100%` is half its width and all its height | `background-size: 120px 40px` |
| `auto` in one of the two | that side follows the picture's shape | `background-size: auto 100%` |
| `contain` | as big as it can be while all of it shows, in its own shape | `background-size: contain` |
| `cover` | as small as it can be while covering the whole area, in its own shape. What reaches past is cut off | `background-size: cover` |

A size works on gradients too, which have no size of their own. Give one a small size and it repeats into a pattern:

<p><img src="../../../../images/css/reference/images/backgrounds/background-size-gradient.webp" alt="Three cards with the same diagonal gold and navy gradient: one filling the card; small triangles repeating at 24 by 24 pixels; and at 100% by 12 pixels, gold on the left and navy on the right meeting in a zigzag" width="724"></p>

- A size can't be negative.

**How it combines:** the area is chosen by [background-origin](#background-origin). Where the picture is smaller than the
area, [background-repeat](#background-repeat) fills the rest.

**Default:** `auto` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## background-position

Chooses where a background picture sits in its element, when it doesn't fill it.

The words name nine places. Each card draws the map once:

<p><img src="../../../../images/css/reference/images/backgrounds/background-position.webp" alt="Nine cards, each with a small treasure map in a different place: the four corners, the middle of each side, and the centre" width="724"></p>

Lengths and percentages put it anywhere else. A length is how far the picture is from the left, then from the top. A side
followed by a length counts in from that side:

<p><img src="../../../../images/css/reference/images/backgrounds/background-position-lengths.webp" alt="Four cards with a small map: 20 pixels from the left and 40 from the top; 8 pixels in from the bottom right corner; three quarters of the way across; and 30 percent across and 10 pixels down" width="724"></p>

```css
.card {
    background-image: url("mymod:textures/gui/scroll.png");
    background-repeat: no-repeat;
    background-position: right 8px bottom 8px;
}
```

**Values**

Across comes first, then down. With words, either order works, and a way you leave out is `center`.

| Value | What it does | Try |
|---|---|---|
| `left`, `center`, `right`, `top`, `bottom` | one of the nine places | `background-position: left bottom` |
| a length | that far from the left, or from the top for the second | `background-position: 20px 40px` |
| a percentage | puts the point that far across the picture on the point that far across the area. In a card `212px` wide, `75%` starts the 64-pixel map at three quarters of `212 - 64`, so `111px` | `background-position: 75% center` |
| a side and a length | that far in from that side | `background-position: right 8px bottom 8px` |

`em` doesn't work here.

**One way at a time:** `background-position-x` moves a picture across and leaves it where it is down, and
`background-position-y` moves it down. Each takes `center`, a side with a distance, or a length or percentage:

```css
.card:hover {
    background-position-x: right 8px;
}
```

**How it combines:** when the picture repeats, the position says where one copy goes, and the others are laid out from
it. `background-position` sets both of the one-way properties, so write them below it.

**Default:** `left top` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## background-repeat

Chooses whether a background picture smaller than its element is drawn again to fill it.

The map is 64 pixels, and the card `212px` wide and `126px` tall, which isn't a whole number of maps. `repeat` cuts off the
copies at the edges. `round` resizes the maps so that whole ones fit, and `space` keeps their size and puts gaps between
them. Two maps don't fit going down, so `space` draws one row:

<p><img src="../../../../images/css/reference/images/backgrounds/background-repeat.webp" alt="Six cards: the treasure map repeated all over with copies cut off at the edges; in one row across the top; in one column down the left; once in the top left corner; resized so that exactly three fit across and two down; and whole maps with even gaps between them" width="724"></p>

```css
.card {
    background-image: url("mymod:textures/gui/scroll.png");
    background-repeat: repeat-x;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `repeat` | copies go across and down until the element is full | `background-repeat: repeat` |
| `repeat-x` | one row of copies, across | `background-repeat: repeat-x` |
| `repeat-y` | one column of copies, down | `background-repeat: repeat-y` |
| `no-repeat` | one copy | `background-repeat: no-repeat` |
| `round` | resizes the copies so that a whole number fits across and down. They can change shape | `background-repeat: round` |
| `space` | whole copies only, the first and last against the edges, with the room left shared between them. Where fewer than two fit, one stays at its position | `background-repeat: space` |

**Two words** set across, then down, from `repeat`, `no-repeat`, `round` and `space`. `repeat-x` is the same as
`repeat no-repeat`, and `repeat-y` as `no-repeat repeat`. Here are three other pairs:

<p><img src="../../../../images/css/reference/images/backgrounds/background-repeat-pairs.webp" alt="Three cards of treasure maps: one row of whole maps with gaps between them; three maps resized to fill the width exactly, in two rows; and maps repeating across with the last one cut off, resized so two rows fit the height" width="724"></p>

**How it combines:** with `repeat`, copies at the edges are cut off. `round` and `space` count the copies that fit in
the area [background-origin](#background-origin) chooses. An image that fills the element, such as a gradient, has no room to
repeat into.

**Default:** `repeat` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## background-origin

Chooses the area a background picture is sized and placed in.

An element has three areas, one inside another: out to its **border**'s outer edge, inside the border where the
**padding** is, and inside the padding where the **content** goes ([the box model](../layout/basics/size.md)). Each card here has
a see-through dashed border `10px` wide and `14px` of padding, with the map drawn once at the top left:

<p><img src="../../../../images/css/reference/images/backgrounds/background-origin.webp" alt="Three cards with dashed borders. With padding-box the map starts just inside the border. With border-box it starts at the card's outer corner, under the border. With content-box it starts further in, inside the padding" width="724"></p>

```css
.card {
    background-origin: content-box;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `padding-box` | places it inside the border | `background-origin: padding-box` |
| `border-box` | places it from the outer edge of the border | `background-origin: border-box` |
| `content-box` | places it inside the padding | `background-origin: content-box` |

**How it combines:** [background-position](#background-position) and [background-size](#background-size) measure this
area. Copies still repeat past it, as far as [background-clip](#background-clip) allows.

**Default:** `padding-box` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## background-clip

Chooses where the background colour and pictures are cut off.

The same cards as above, in teal, with the map repeating. `border-box` paints under the see-through border,
`padding-box` stops inside it, and `content-box` stops inside the padding:

<p><img src="../../../../images/css/reference/images/backgrounds/background-clip.webp" alt="Three cards with dashed borders. With border-box the teal and maps reach under the border to the outer edge. With padding-box they stop inside the border. With content-box they stop inside the padding, leaving a clear band" width="724"></p>

```css
.card {
    background-clip: content-box;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `border-box` | cut off at the border's outer edge | `background-clip: border-box` |
| `padding-box` | cut off at the border's inner edge | `background-clip: padding-box` |
| `content-box` | cut off at the padding's inner edge | `background-clip: content-box` |
| `text` | on a text element, shows the background through its letters and nowhere else | `background-clip: text` |

**How it combines:** it cuts off the colour as well as the pictures. A solid border hides what's under it either way.

**`text` makes letters out of the background.** The letters' own colour is drawn over it, so make it `transparent`.
Here the letters show a gradient, a picture and stripes:

<p><img src="../../../../images/css/reference/images/backgrounds/background-clip-text.webp" alt="The word Quest three times: filled with a yellow to red gradient, with a picture of a bridge, and with slanted pink and white stripes" width="880"></p>

```css
.title {
    color: transparent;
    background: linear-gradient(#fff3a0, #e5390d) text;
}
```

- **Put it on the element that has the text,** a `UIText` in Java. On a container, the background is drawn as usual.
- **A gradient with positions in pixels can't fill letters.** Use percentages.
- [fill-image](../text/effects.md#fill-image) fills letters too, and keeps the element's background.

**Default:** `border-box` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## background-attachment

Chooses whether a background stays put when an element scrolls its contents, or scrolls with them.

Two lists scrolled down in turn, each with the map in its corner. With `scroll`, the map stays where it is. With `local`,
it moves up with the names, as if it were written on the same paper:

<p><img src="../../../../images/css/reference/images/backgrounds/background-attachment.webp" alt="A clip of two lists of names with a treasure map in the corner of each. The first list scrolls and its map stays in place. Then the second scrolls and its map moves up and out of sight with the names" width="464"></p>

```css
.log {
    background-image: url("mymod:textures/gui/scroll.png");
    background-repeat: no-repeat;
    background-attachment: local;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `scroll` | the background stays put on the element | `background-attachment: scroll` |
| `local` | it scrolls with the contents, and its area covers all of them, so a repeating picture reaches the bottom of a long list | `background-attachment: local` |
| `fixed` | the same as `scroll`. There's no page behind your app for a background to hold still against | `background-attachment: fixed` |

**How it combines:** it only matters on an element that scrolls, such as a `ScrollerView`.

**Default:** `scroll` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## A value for each image

An element can have several background images, listed with commas. Every property on this page that places or sizes
them can have a list too, one value for each image in the same order:

<p><img src="../../../../images/css/reference/images/backgrounds/background-layers.webp" alt="Four cards, each with a blue badge over treasure maps: one badge in the middle of repeating maps; a row of badges along the bottom over one map; one small badge in the corner of a large map; and a huge badge over small repeating maps" width="640"></p>

```css
.card {
    background-image: url("mymod:textures/gui/badge.png"), url("mymod:textures/gui/scroll.png");
    background-repeat: no-repeat, repeat;
    background-position: center, left top;
}
```

The badge, written first, is on top. It's drawn once in the middle, and the maps behind it repeat from the corner.

- **A list that's too short starts again from the front,** so one value covers every image.
- **Values past the last image aren't used.**
- It works for [background-size](#background-size), [background-position](#background-position),
  [background-repeat](#background-repeat), [background-origin](#background-origin), [background-clip](#background-clip)
  and [background-attachment](#background-attachment). The colour is cut off where the last image is.

---

## background-tint

Changes the colours of an element's background images. It works like looking at them through coloured glass.

The card has a picture of a cottage. Grey makes it darker. Gold has no blue in it, so it removes all of the picture's
blue. The see-through colour makes the picture see-through:

<p><img src="../../../../images/css/reference/images/backgrounds/background-tint.webp" alt="Four pictures of a cottage, in front of a red bridge. The first has its usual colours. The second is darker. The third is yellower. You can see the bridge through the last one" width="744"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.card {
    width: 140px;
    height: 90px;
    align-items: center;
    justify-content: center;
    border-radius: 8px;
    color: #ffffff;
}
```

</details>

```css
.card {
    background-image: asset("crystalgui:ore", "button");
}

.card:hover {
    background-tint: #bbbbbb;
}
```

The card has Ore's button picture. While players point at the card, the picture is darker. You don't need a second,
darker version of it.

**Values**

| Value | What it does | Try |
|---|---|---|
| White | doesn't change the images | `background-tint: white` |
| A grey | makes the images darker. Black makes them completely black | `background-tint: #888888` |
| Another colour | keeps the red, green and blue that the colour has, and reduces the rest. For example, `red` removes all the green and blue | `background-tint: gold` |
| A see-through colour | also makes the images more see-through | `background-tint: #ffffff80` |

A tint can't make an image brighter. You can use any colour. You can't use `none`, so use `white`
to remove a tint.

**How it combines:** CrystalGUI multiplies each colour in the images by the tint.

- **It changes every image in the list,** but not [background-color](#background-color).
- **In an icon, it only changes the parts that use `currentColor`.** If you use `monochrome`, it changes the whole icon.
- **At the moment, it's also the colour of any [shape()](image-values.md#shape),** because shapes in a background don't use the
  element's [color](../text/effects.md#color). A [paint()](image-values.md#paint) gets it as its `colour`.
- **Here's what that means for each kind.** In these cards, the tint turns the bottle and the shape orange-red. It
  doesn't change what's in the bottle, or the blue [background-color](#background-color):

  <p><img src="../../../../images/css/reference/images/backgrounds/background-tint-kinds.webp" alt="Three cards. The first has an orange-red bottle with purple inside. The second has an orange-red tick. The third has an orange-red tick on a blue background" width="724"></p>

- **[background](#background) sets it back to white**, so put `background-tint` below it.

**Default:** white (`#ffffff`) · **Inherited:** no · **Animates:** yes

**Used in:** [Use images and Minecraft's sprites](../../styling/images-and-sprites.md)

---

## object-fit

Chooses how a picture fills an element that shows one. Two elements use it: an `image` element (`UIImage` in Java), and
an `EntityView`, which shows a player, mob or other entity from Minecraft.

**On an `image` element,** it decides what happens when the element isn't the same shape as its picture:

| Value | What it does | Try |
|---|---|---|
| `fill` | stretches the picture to the element's shape. This is what you get if you leave it out | `object-fit: fill` |
| `contain` | makes the picture as big as it can be while all of it fits, which can leave space | `object-fit: contain` |
| `cover` | fills the whole element and cuts off what doesn't fit | `object-fit: cover` |
| `none` | keeps the picture at its own size | `object-fit: none` |
| `scale-down` | keeps it at its own size, unless that's too big for the element. Then it's like `contain` | `object-fit: scale-down` |

[object-position](#object-position) says where the picture sits when it doesn't fit exactly. The rest of this entry is
about an `EntityView`.

**On an `EntityView`,** it chooses the size and position of the entity.

`fill` makes the villager nine tenths as tall as the view. `none` draws each block of their height as `30px`, so they're
smaller here:

<p><img src="../../../../images/css/reference/images/backgrounds/object-fit.webp" alt="Two dark rectangles with a villager in each. With fill, the villager is almost as tall as the rectangle. With none, they're much smaller, and lower down" width="368"></p>

<details>
<summary>The rest of the CSS in this picture</summary>

Both `EntityView`s show a villager, and have this CSS too:

```css
entityview {
    width: 100px;
    height: 110px;
    background: #14161a;
}
```

</details>

```css
entityview {
    object-fit: none;
}
```

This draws every block of the entity's height as `30px`, and puts the entity where Minecraft's inventory would put the
player. That position depends on the Minecraft version, because the inventory changed in 1.20.2. If your app uses
Minecraft's *GUI Scale*, with `.screen(s -> s.gameScale())`, a player is the same size as in the inventory.

**Values**

| Value | What it does | Try |
|---|---|---|
| `fill`, `contain`, `cover` | make the entity nine tenths as tall as the element, and put it in the middle. All three do the same | `object-fit: fill` |
| `none` | draws each block of the entity's height as `30px`, and puts it where Minecraft's inventory would put the player | `object-fit: none` |

**How it combines:** only `image` elements and `EntityView`s use `object-fit`. It has no effect on other elements, such
as an `ItemView`, or on a background image. A picture or an entity is always cut off at the element's edges.

- **If the entity follows the mouse, `none` also changes the point it looks from.** It uses the same point as
  Minecraft's inventory.

**Default:** `fill` · **Inherited:** no · **Animates:** no

**Used in:** [Use images and Minecraft's sprites](../../styling/images-and-sprites.md)

---

## object-position

Chooses where the picture sits in an `image` element when it isn't the element's shape.

The top row has `object-fit: cover`, so part of the picture is cut off, and `object-position` chooses which part you see.
The bottom row has `object-fit: contain`, so there's empty space, and it chooses which side the space is on:

<p><img src="../../../../images/css/reference/images/backgrounds/object-position.webp" alt="Six pictures of a moon gate in dark rectangles. In the top row the picture fills a narrow rectangle and shows its left part, its middle, then its right part. In the bottom row the whole picture sits at the top, the middle, then the bottom of a square" width="724"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.card {
    width: 140px;
    height: 90px;
    align-items: center;
    justify-content: center;
    border-radius: 8px;
    color: #ffffff;
}
```

</details>

```css
.portrait {
    object-fit: cover;
    object-position: top;
}
```

**Values:** the same as [background-position](#background-position): words, lengths, percentages, or a side and a
distance in from it, such as `right 4px bottom`.

**Values**

| Value | What it does | Try |
|---|---|---|
| words, such as `left` or `top` | the picture goes against that side | `object-position: left top` |
| percentages | that far across and down the room left over. `50% 50%` is the middle | `object-position: 25% 75%` |
| lengths | that far from the left and from the top | `object-position: 10px 4px` |

**How it combines:** it needs [object-fit](#object-fit) or a picture smaller than its element to show. A picture that fills the element exactly has nowhere to move.

**Default:** `center` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## cycle-period

Sets how many seconds an `ItemView` shows each item, if it shows several in turn. An `ItemSlot` is a kind of `ItemView`,
so this works on it too.

```css
itemview {
    cycle-period: 2s;
}
```

Your Java can give an `ItemView` several items, such as every kind of planks:

```java
ItemView planks = new ItemView(CgIngredient.tag("#minecraft:planks"));
```

`ItemView` is in `com.crystalgui.widget.game`, and `CgIngredient` is in `com.crystalgraphics.mc.item`. With this CSS,
the `ItemView` shows each kind of planks for two seconds, then starts again.

In this clip, both `ItemView`s show every kind of planks. The second one's `cycle-period` is half as long, so it changes
twice as often:

<p><img src="../../../../images/css/reference/images/backgrounds/cycle-period.webp" alt="A clip of two items. Both are planks, and change to another kind of planks in turn. The second changes twice as often as the first" width="313"></p>

<details>
<summary>The rest of the CSS in this clip</summary>

Both `ItemView`s have this CSS:

```css
itemview {
    width: 48px;
    height: 48px;
}
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| A time | sets how long each item is shown, in seconds (`s`) or milliseconds (`ms`). Anything below `0.05s` counts as `0.05s` | `cycle-period: 0.5s` |

**Always write the unit.** `2` on its own doesn't work.

**How it combines:** `cycle-period` has no effect on an `ItemView` that only shows one item.

- **If several `ItemView`s have the same `cycle-period`, they all change at the same moment.**
- **Set it on the `ItemView` or `ItemSlot` itself.** Neither of them inherits it. CrystalGUI's default CSS rules, called
  **built-in styles**, also set it to `1` on both.
- **A rule for `itemview` doesn't choose an `ItemSlot`,** because its type is `itemslot`. To change both, use
  `itemview, itemslot`.

**Default:** `1s` · **Inherited:** no · **Animates:** no

**Used in:** [Use images and Minecraft's sprites](../../styling/images-and-sprites.md)
