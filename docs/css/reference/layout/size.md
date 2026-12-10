---
title: Size
description: Every value for how wide and tall an element is, how small and large it may get, and how to zoom it.
sidebar_position: 1
kind: reference
---

# Size

<!-- remake: python tools/studio/studio.py take css/reference/layout/size -->

Every element is a rectangle. These properties set how wide and tall it is. Four layers make up the room it takes, from
the inside out:

<p><img src="../../../../images/css/reference/layout/size/box-model.webp" alt="Four rectangles inside each other. The contents are in the middle, with padding around them, then a border, then a margin outside the border" width="640"></p>

- **The contents** are the element's text, or the elements inside it.
- **[padding](spacing.md#padding)** is the room between the contents and the border.
- **[border](../borders/borders-and-corners.md#border)** is the line around the element.
- **[margin](spacing.md#margin)** is the room outside the border, which keeps other elements away.

This is called the **box model**.

| Property | What it does |
|---|---|
| [width](#width), [height](#height) | how wide and tall the element is |
| [min-width](#min-width), [min-height](#min-height) | the smallest it may be |
| [max-width](#max-width), [max-height](#max-height) | the largest it may be |
| [aspect-ratio](#aspect-ratio) | keeps its width and height in step |
| [box-sizing](#box-sizing) | whether the width includes the padding and border |
| [zoom](#zoom) | makes the whole element bigger or smaller |

**If you know CSS from the web:** here the `width` includes the padding and border, elements are stacked from top to
bottom unless a container says otherwise, and none of them shrinks to fit.

For `px`, `%` and `em`, see [Units](../values/units.md).

---

## width

Sets how wide an element is.

```css
.quest {
    width: 300px;
}
```

Here's one element in a container, with a different width in each row. The dashed outline is the container:

<img src="../../../../images/css/reference/layout/size/width-values.webp" alt="Five rows. With 300px the element is 300 pixels wide. With 50% it's half the container, and its words wrap. With auto it fills the container. With 12em it's 240 pixels. With align-self: flex-start it's only as wide as its words" width="720">

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | CrystalGUI works the width out. In a container that stacks its elements from top to bottom, the element fills the container's width | `width: auto` |
| A length | that wide | `width: 300px` |
| A percentage | that part of the container's width, inside its padding | `width: 50%` |
| A number of `em` | that many times the element's own [font-size](../text/fonts.md#font-size). At `20px`, `12em` is `240px` | `width: 12em` |

**To make an element only as wide as its words,** use [align-self](flexbox.md#align-self): `flex-start`, as in the last
row.

**How it combines:**

- [min-width](#min-width) and [max-width](#max-width) limit it.
- In a row, [flex-grow](flexbox.md#flex-grow) can make the element wider than its `width`.
- A negative width isn't allowed, and CrystalGUI skips it.

**Default:** `auto` · **Inherited:** no · **Animates:** yes

**Used in:** [Choose colours and sizes](../../introduction/04-choose-colours-and-sizes.md)

---

## height

Sets how tall an element is.

```css
.quest {
    height: 60px;
}
```

These containers are `180px` tall, and put their element in a row:

<img src="../../../../images/css/reference/layout/size/height-values.webp" alt="Five tall containers. With auto the element fills the height. With 60px it's short. With 50% it's half as tall as the container. With 100% it fills it. With align-self: flex-start it's only as tall as its word" width="720">

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | CrystalGUI works the height out. In a row, the element fills the container's height. In a container that stacks from top to bottom, it's as tall as its contents | `height: auto` |
| A length | that tall | `height: 60px` |
| A percentage | that part of the container's height, inside its padding | `height: 50%` |
| A number of `em` | that many times the element's own [font-size](../text/fonts.md#font-size) | `height: 3em` |

**A percentage needs a container with a height.** If the container only takes its height from what's inside it, the
element gets that part of the height its own contents asked for, and they no longer fit:

<img src="../../../../images/css/reference/layout/size/percent-height.webp" alt="Two containers with an element at height: 50%. In the 180px container, the element is half as tall. In the container with no height, the element is half as tall as its word, which sticks out" width="520">

**How it combines:**

- [min-height](#min-height) and [max-height](#max-height) limit it.
- A negative height isn't allowed, and CrystalGUI skips it.

**Default:** `auto` · **Inherited:** no · **Animates:** yes

**Used in:** [Choose colours and sizes](../../introduction/04-choose-colours-and-sizes.md)

---

## min-width

Sets the narrowest an element may be.

```css
.button {
    min-width: 340px;
}
```

Here's a short word in a wide container, with a different limit in each row:

<img src="../../../../images/css/reference/layout/size/limits.webp" alt="Six rows. With no limit the element fills the container. max-width of 220px or 50% makes it narrower. min-width of 340px keeps it wide although its width asked for less. max-width of 180px wins over a width of 380px. When min-width is 300px and max-width is 140px, the element is 300px wide" width="720">

**Values**

| Value | What it does | Try |
|---|---|---|
| A length | never narrower than that | `min-width: 340px` |
| A percentage | never narrower than that part of the container's width | `min-width: 50%` |

**How it combines:**

- **It wins over [width](#width) and over [max-width](#max-width).** In the last row, the smallest width is bigger than
  the largest, and the element is `300px`.
- **It starts at `0`,** so an element can be made narrower than its contents. On the web, a flex item stops at its
  contents instead.

**Default:** `0` · **Inherited:** no · **Animates:** yes

**Used in:** no guides at the moment

---

## min-height

Sets the shortest an element may be.

```css
.quest {
    min-height: 50px;
}
```

The element is at least `50px` tall, and grows when its contents need more.

**Values**

| Value | What it does | Try |
|---|---|---|
| A length | never shorter than that | `min-height: 50px` |
| A percentage | never shorter than that part of the container's height | `min-height: 50%` |

**How it combines:** it wins over [height](#height) and over [max-height](#max-height).

**Default:** `0` · **Inherited:** no · **Animates:** yes

**Used in:** no guides at the moment

---

## max-width

Sets the widest an element may be.

```css
.card {
    max-width: 220px;
}
```

The card fills its container up to `220px`, as in the second row of [min-width](#min-width)'s picture.

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | no limit | `max-width: none` |
| A length | never wider than that | `max-width: 220px` |
| A percentage | never wider than that part of the container's width | `max-width: 50%` |

**How it combines:** it wins over [width](#width), and [min-width](#min-width) wins over it.

**Default:** `none` · **Inherited:** no · **Animates:** yes

**Used in:** no guides at the moment

---

## max-height

Sets the tallest an element may be.

```css
.list {
    max-height: 200px;
    overflow: hidden;
}
```

The list grows with its contents up to `200px`, and [overflow](scrolling-and-resizing.md#overflow) cuts off the rest.
To let players scroll to it, use a [ScrollerView](scrolling-and-resizing.md).

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | no limit | `max-height: none` |
| A length | never taller than that | `max-height: 200px` |
| A percentage | never taller than that part of the container's height | `max-height: 50%` |

**How it combines:** it wins over [height](#height), and [min-height](#min-height) wins over it.

**Default:** `none` · **Inherited:** no · **Animates:** yes

**Used in:** no guides at the moment

---

## When the contents don't fit

A set size stays set, even when the contents need more room. They're still drawn, outside the element:

<img src="../../../../images/css/reference/layout/size/spill.webp" alt="Four elements with the same three lines of words. With height: auto the element holds all three. With height: 50px the third line is drawn below the element. With overflow: hidden as well, the third line isn't drawn. With min-height: 50px the element grows to hold all three" width="720">

- **[height](#height): `auto`** grows to hold them.
- **A set `height`** leaves them sticking out. Elements after this one don't move out of their way.
- **[overflow](scrolling-and-resizing.md#overflow): `hidden`** cuts them off. To let players scroll to them, use a
  [ScrollerView](scrolling-and-resizing.md).
- **[min-height](#min-height)** keeps the element at least that tall, and lets it grow.

---

## aspect-ratio

Keeps an element's width and height in step: it's the width divided by the height.

```css
.map {
    width: 150px;
    aspect-ratio: 1.78;
}
```

The map is `150px` wide, so CrystalGUI makes it about `84px` tall. Here are four ratios at the same width:

<img src="../../../../images/css/reference/layout/size/ratios.webp" alt="The same picture of gems four times, all 150 pixels wide. 1 is square, 1.78 is wide, 0.75 is taller than it is wide, and 3 is a thin strip" width="720">

**Values**

One number, with no unit.

| Value | What it does | Try |
|---|---|---|
| `1` | as tall as it's wide | `aspect-ratio: 1` |
| Above `1` | wider than it's tall. `1.78` is the shape of a widescreen picture | `aspect-ratio: 1.78` |
| Below `1` | taller than it's wide | `aspect-ratio: 0.75` |

**Write one number.** CrystalGUI skips `16 / 9`, which the web allows.

**How it combines:** it works out the side that you leave as `auto`. If you set both [width](#width) and
[height](#height), it does nothing.

**Default:** none · **Inherited:** no · **Animates:** yes

**Used in:** no guides at the moment

---

## box-sizing

Chooses what [width](#width) and [height](#height) measure.

```css
.card {
    box-sizing: content-box;
}
```

Both of these have `width: 240px`, `padding: 28px` and a `14px` border. The blue bar is `240px` long:

<img src="../../../../images/css/reference/layout/size/box-sizing.webp" alt="A 240 pixel bar above two elements. The border-box element is exactly as wide as the bar. The content-box element is wider, because its padding and border are added on" width="480">

**Values**

| Value | What it does | Try |
|---|---|---|
| `border-box` | the width includes the padding and border, so the element is as wide as you wrote | `box-sizing: border-box` |
| `content-box` | the width is the contents alone. The padding and border are added around it | `box-sizing: content-box` |

**How it combines:** [min-width](#min-width), [max-width](#max-width) and the height properties measure the same way.

**Default:** `border-box`. The web starts at `content-box` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## zoom

Makes an element and everything inside it bigger or smaller: its text, padding, border and size.

```css
.reward {
    zoom: 1.5;
}
```

Here's one card at four zooms:

<img src="../../../../images/css/reference/layout/size/zoom.webp" alt="A gold card saying Claim at zoom 0.75, 1, 1.5 and 2. Its words, padding, border and corners all grow together" width="720">

**Values**

| Value | What it does | Try |
|---|---|---|
| `1` | the usual size | `zoom: 1` |
| A number from `0.01` to `100` | that many times the usual size. Percentages aren't allowed | `zoom: 1.5` |

**`zoom` or [transform](../motion/transforms.md#transform)?** `zoom` changes the room the element takes, so the
elements around it move over. `transform: scale(1.6)` only changes how it's drawn, over its neighbours:

<img src="../../../../images/css/reference/layout/size/zoom-or-scale.webp" alt="Two rows of One, Two, Three, with Two made 1.6 times bigger. With zoom, One and Three move apart to make room. With transform: scale, Two covers part of each" width="560">

**How it combines:** an element inside a zoomed one is zoomed too, and its own `zoom` is on top of that. `zoom: 2`
inside `zoom: 2` draws four times as big.

**Default:** `1` · **Inherited:** no, but it also changes the elements inside · **Animates:** yes

**Used in:** no guides at the moment
