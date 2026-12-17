---
title: Size
description: Every value for how wide and tall an element is, how small and large it may get, and how to zoom it.
sidebar_position: 1
kind: reference
---

# Size

<!-- remake: python tools/studio/studio.py take css/reference/layout/basics/size -->

How big is a slot in your inventory? How wide is a health bar at half health? Every element in your UI is some width
and some height, and this page is how you choose them, or let CrystalGUI work them out from what's inside.

The first thing to know is what you're measuring. **An element is its contents with up to three layers around them:**
padding, then a border, then a margin outside. That's called the **box model**.

You make the element in Java, and give it its layers in CSS:

```java
UIElement claim = new UIElement();         // the element
claim.addClass("claim");
claim.append(new UIText("Claim"));         // its contents
```

```css
.claim {
    padding: 24px;
    border: 14px solid gold;
    margin: 28px;
}
```

Here are the layers going on one at a time, around contents `80px` wide. The number under each is how wide the whole
thing is now: each layer adds its size twice, once on each side.

<p><img src="../../../../../images/css/reference/layout/basics/size/build-up.webp" alt="80 pixels of contents. With 24 pixels of padding it's 128 wide, with a 14 pixel border 156, and with a 28 pixel margin 212" width="880"></p>

<details>
<summary>The CSS in these pictures</summary>

Leaving out the background and the captions:

```css
/* build up */
.c { width: 80px; height: 36px; }
.p { padding: 24px; }
.b { padding: 24px; border: 14px solid #d9a93f; }
.m { padding: 28px; }

/* box model */
.element {
    margin: 28px; padding: 24px;
    border: 14px solid #d9a93f;
}
.content { padding: 10px 60px; }
.legend { flex-direction: row; gap: 16px; }
```

</details>

<p><img src="../../../../../images/css/reference/layout/basics/size/box-model.webp" alt="Four rectangles inside each other. The contents are in the middle, with padding around them, then a border, then a margin outside the border" width="853"></p>

- **The contents** are the element's text, or the elements inside it.
- **[padding](spacing.md#padding)** is the room between the contents and the border.
- **[border](../../borders/borders-and-corners.md#border)** is the line around the element.
- **[margin](spacing.md#margin)** is the room outside the border, which keeps other elements away.

### Things you can make

Four things from a game, and each one is mostly a decision about size:

<p><img src="../../../../../images/css/reference/layout/basics/size/make.webp" alt="Four UIs. A square inventory slot holding a sword. A health bar whose red part is 70 percent of its width. A round fox avatar. A speech bubble exactly as wide as the words Follow me" width="880"></p>

- **An item slot:** always the same square, whatever is in it. A set `width`, and `aspect-ratio: 1` for the height.
- **A health bar:** the track has a set size, and the red part is a percentage of it. 70% health is `width: 70%`.
- **An avatar:** equal width and height, then `border-radius: 50%` makes the square a circle.
- **A speech bubble:** no width at all. `fit-content` makes it as wide as whatever the villager says.

<details>
<summary>The CSS for these</summary>

**An item slot**

```css
.slot {
    width: 120px; aspect-ratio: 1;
    align-items: center; justify-content: center;
    border: 4px solid #6b7a94; border-radius: 18px; background: #1d2431;
}
.slot text { font-size: 62px; }
```

**A health bar**

```css
.track {
    position: relative;
    width: 236px; height: 46px;
    justify-content: center;
    border: 3px solid #14181f; border-radius: 23px; background: #14181f;
}
.fill {
    position: absolute; left: 0; top: 0;
    width: 70%; height: 100%;
    border-radius: 20px; background: #d9434e;
}
.hp {
    position: relative;
    align-self: center;
    font-size: 18px; font-weight: bold;
}
```

**An avatar**

```css
.face {
    width: 150px; height: 150px;
    align-items: center; justify-content: center;
    border: 6px solid #d9a93f; border-radius: 50%; background: #b4632f;
}
.face text { font-size: 84px; }
```

**A speech bubble**

```css
.bubble {
    width: fit-content;
    padding: 16px 22px;
    border-radius: 24px; background: #f1f5f9;
}
.bubble text { color: #1e293b; font-size: 26px; }
```

</details>

**You often don't need to set a size at all:** an element takes one from its contents or its container. Set one when it
has to be exactly that big, such as an icon. To share a line's room between several elements, use
[flexbox](flexbox.md) instead.

| Property | What it does |
|---|---|
| [width](#width), [height](#height) | how wide and tall the element is |
| [min-width](#min-width), [min-height](#min-height) | the smallest it may be |
| [max-width](#max-width), [max-height](#max-height) | the largest it may be |
| [aspect-ratio](#aspect-ratio) | keeps its width and height in step |
| [box-sizing](#box-sizing) | whether the width includes the padding and border |
| [zoom](#zoom) | makes the whole element bigger or smaller |
| [max-content-sizing](#max-content-sizing) | makes an element whose text wraps only as wide as its longest line |

**If you know CSS from the web:** here the `width` includes the padding and border, elements are stacked from top to
bottom unless a container says otherwise, and none of them shrinks to fit.

In CSS from the web you might see `inline-size` for the width and `block-size` for the height. Those are
[logical names](../../logical-properties.md#sizes).

For `px`, `%` and `em`, see [Units](../../values/units.md).

---

## width

Sets how wide an element is.

```css
.quest {
    width: 300px;
}
```

Here's one element in a container, with a different width in each row. The dashed outline is the container.

**In a container that stacks from top to bottom**, `auto` fills it:

<img src="../../../../../images/css/reference/layout/basics/size/width-values.webp" alt="Five rows. With auto the element fills the container. With 300px it's 300 pixels wide. With 50% it's half the container, and its words wrap. With 12em it's 240 pixels. With align-self: flex-start it's only as wide as its words" width="880">

<details>
<summary>The CSS in these pictures</summary>

Leaving out the background and the captions:

```css
/* width values */
.a { width: 300px; }
.b { width: 50%; }
.c { width: auto; }
.d { width: 12em; }
.e { align-self: flex-start; }

/* width row */
.b { width: 360px; }
.c { width: 100%; }

/* percent width */
.holder {
    width: 600px;
    align-items: flex-start;
    padding: 20px;
}

/* width keywords */
.k1 { width: max-content; }
.k2 { width: min-content; }
.k3 { width: fit-content; }
```

</details>

**In a row**, `auto` is only as wide as the contents:

<img src="../../../../../images/css/reference/layout/basics/size/width-row.webp" alt="Three containers that put their element in a row. With auto it's as wide as its words, with 360px it's wider, and with 100% it fills the container" width="880">

**A percentage is worked out from the room inside the container,** after its padding. This container is `600px` wide
with `20px` of padding on each side, so there's `560px` inside, and `50%` of that is `280px`:

<img src="../../../../../images/css/reference/layout/basics/size/percent-width.webp" alt="A 600 pixel container with 20 pixels of padding, holding an element at width: 50%, which is 280 pixels" width="880">

**Three more values take the width from the contents.** The same element holds a few words, then many, in a `230px`
container:

<img src="../../../../../images/css/reference/layout/basics/size/width-keywords.webp" alt="Four widths, each with few words and many. auto fills the container both times, wrapping the many. max-content is as wide as the words on one line, so the many stick out. min-content is as wide as the longest word, so every word is on its own line. fit-content is as wide as the few words, and fills the container and wraps for the many" width="880">

- **`max-content`** puts all the words on one line, even if that's wider than the container.
- **`min-content`** is as narrow as it can be without cutting a word: the width of the longest one.
- **`fit-content`** is `max-content` when that fits in the container, and otherwise fills the container and wraps.

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | CrystalGUI works the width out. In a container that stacks its elements from top to bottom, the element fills the container's width. In a row, it's as wide as its contents | `width: auto` |
| A length | that wide | `width: 300px` |
| A percentage | that part of the container's width, inside its padding | `width: 50%` |
| A number of `em` | that many times the element's own [font-size](../../text/fonts.md#font-size). At `20px`, `12em` is `240px` | `width: 12em` |
| `max-content` | as wide as its words on one line | `width: max-content` |
| `min-content` | as wide as its longest word | `width: min-content` |
| `fit-content` | as wide as its words, up to the container's width | `width: fit-content` |

**To make an element only as wide as its words,** use `width: fit-content`, or
[align-self](flexbox.md#align-self): `flex-start` in a container that stacks from top to bottom.

**How it combines:**

- [min-width](#min-width) and [max-width](#max-width) limit it.
- In a row, [flex-grow](flexbox.md#flex-grow) can make the element wider than its `width`.
- A negative width isn't allowed, and CrystalGUI skips it.
- **At the moment,** `max-content`, `min-content` and `fit-content` don't work on elements inside a [grid](grid.md).

**Default:** `auto` · **Inherited:** no · **Animates:** yes

**Used in:** [Choose colours and sizes](../../../introduction/04-choose-colours-and-sizes.md)

---

## height

Sets how tall an element is.

```css
.quest {
    height: 60px;
}
```

These containers are all `180px` tall.

**In a row**, `auto` fills the height:

<img src="../../../../../images/css/reference/layout/basics/size/height-values.webp" alt="Five tall containers. With auto the element fills the height. With 60px it's short. With 50% it's half as tall as the container. With 100% it fills it. With align-self: flex-start it's only as tall as its word" width="880">

<details>
<summary>The CSS in these pictures</summary>

Leaving out the background and the captions:

```css
/* height values */
.tall {
    width: 110px; height: 180px;
    flex-direction: row; justify-content: center;
}
.b { height: 60px; }
.c { height: 50%; }
.d { height: 100%; }
.e { align-self: flex-start; }

/* height column */
.tall { width: 130px; height: 180px; }

/* percent height */
.set { height: 180px; }
.half { height: 50%; }
```

</details>

**In a container that stacks from top to bottom**, `auto` is only as tall as the contents:

<img src="../../../../../images/css/reference/layout/basics/size/height-column.webp" alt="Four containers that stack from top to bottom. With auto the element is as tall as its word, with 60px it's 60 pixels, with 50% half the container and with 100% all of it" width="880">

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | CrystalGUI works the height out. In a row, the element fills the container's height. In a container that stacks from top to bottom, it's as tall as its contents | `height: auto` |
| A length | that tall | `height: 60px` |
| A percentage | that part of the container's height, inside its padding | `height: 50%` |
| A number of `em` | that many times the element's own [font-size](../../text/fonts.md#font-size) | `height: 3em` |

**A percentage needs a container with a height.** If the container only takes its height from what's inside it, the
element gets that part of the height its own contents asked for, and they no longer fit:

<img src="../../../../../images/css/reference/layout/basics/size/percent-height.webp" alt="Two containers with an element at height: 50%. In the 180px container, the element is half as tall. In the container with no height, the element is half as tall as its word, which sticks out" width="520">

**How it combines:**

- [min-height](#min-height) and [max-height](#max-height) limit it.
- A negative height isn't allowed, and CrystalGUI skips it.

**Default:** `auto` · **Inherited:** no · **Animates:** yes

**Used in:** [Choose colours and sizes](../../../introduction/04-choose-colours-and-sizes.md)

---

## min-width

Sets the narrowest an element may be.

```css
.button {
    min-width: 340px;
}
```

Here's an element that asks for `width: 100px`, with a different smallest width in each row:

<img src="../../../../../images/css/reference/layout/basics/size/limits.webp" alt="Four rows. With width 100px the element is 100 wide. With min-width 340px it's 340, and with min-width 50% half the container. With min-width 300px and max-width 140px it's 300 wide" width="880">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.a, .b, .c { width: 100px; }
.b { min-width: 340px; }
.c { min-width: 50%; }
.d { min-width: 300px; max-width: 140px; }
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| A length | never narrower than that | `min-width: 340px` |
| A percentage | never narrower than that part of the container's width | `min-width: 50%` |
| `max-content`, `min-content` or `fit-content` | never narrower than [width](#width) would be with that value | `min-width: max-content` |

**How it combines:**

- **It wins over [width](#width) and over [max-width](#max-width).** In the last row, the smallest width is bigger than
  the largest, and the element is `300px`.
- **It starts at `0`,** so an element can be made narrower than its contents. On the web, a flex item stops at its
  contents instead.

**Default:** `0` · **Inherited:** no · **Animates:** yes

---

## min-height

Sets the shortest an element may be.

```css
.quest {
    min-height: 50px;
}
```

The element is at least `50px` tall, and grows when its contents need more. Here's the same with `80px`:

<img src="../../../../../images/css/reference/layout/basics/size/min-height.webp" alt="Three elements. With no limit it's as tall as its word. With min-height 80px it's 80 tall with the same word. With more words it grows past 80 to hold them" width="880">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.room {
    width: 130px; height: 160px;
    border: 2px dashed #7f8da5;
}
.holder { padding: 0 6px; }
.m80 { min-height: 80px; }
.x50 { max-height: 50px; }
.cut { max-height: 50px; overflow: hidden; }
.tall { height: 150px; max-height: 50px; }
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| A length | never shorter than that | `min-height: 50px` |
| A percentage | never shorter than that part of the container's height | `min-height: 50%` |

**How it combines:** it wins over [height](#height) and over [max-height](#max-height).

**Default:** `0` · **Inherited:** no · **Animates:** yes

---

## max-width

Sets the widest an element may be.

```css
.card {
    max-width: 220px;
}
```

The card fills its container up to `220px`. Here's an element that would fill its container, with a different largest
width in each row. In the last one it asks for `340px`, and gets `180px`:

<img src="../../../../../images/css/reference/layout/basics/size/max-width.webp" alt="Four rows. With no limit the element fills the container. With max-width 220px it's 220 wide, with 50% half the container, and with width 340px and max-width 180px it's 180 wide" width="880">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.b { max-width: 220px; }
.c { max-width: 50%; }
.d { width: 340px; max-width: 180px; }
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | no limit | `max-width: none` |
| A length | never wider than that | `max-width: 220px` |
| A percentage | never wider than that part of the container's width | `max-width: 50%` |
| `max-content`, `min-content` or `fit-content` | never wider than [width](#width) would be with that value | `max-width: min-content` |

**How it combines:** it wins over [width](#width), and [min-width](#min-width) wins over it. **At the moment,** in a row,
`max-content` is the only word of the three that works here.

**Default:** `none` · **Inherited:** no · **Animates:** yes

---

## max-height

Sets the tallest an element may be.

```css
.list {
    max-height: 200px;
    overflow: hidden;
}
```

The list grows with its contents up to `200px`, and [overflow](../scrolling/scrolling.md#overflow) cuts off the rest.
To let players scroll to it, use a [ScrollerView](../scrolling/scrolling.md).

<img src="../../../../../images/css/reference/layout/basics/size/max-height.webp" alt="Four elements. With no limit all three lines of words are inside. With max-height 50px the third line is drawn below it. With overflow hidden too, the third line isn't drawn. An element asking for 150px with max-height 50px is 50 tall" width="880">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.room {
    width: 130px; height: 160px;
    border: 2px dashed #7f8da5;
}
.holder { padding: 0 6px; }
.m80 { min-height: 80px; }
.x50 { max-height: 50px; }
.cut { max-height: 50px; overflow: hidden; }
.tall { height: 150px; max-height: 50px; }
```

</details>

In the last one, the element asks for `height: 150px` and `max-height: 50px`, and is `50px` tall.

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | no limit | `max-height: none` |
| A length | never taller than that | `max-height: 200px` |
| A percentage | never taller than that part of the container's height | `max-height: 50%` |

**How it combines:** it wins over [height](#height), and [min-height](#min-height) wins over it.

**Default:** `none` · **Inherited:** no · **Animates:** yes

---

## When the contents don't fit

A set size stays set, even when the contents need more room. They're still drawn, outside the element:

<img src="../../../../../images/css/reference/layout/basics/size/spill.webp" alt="Four elements with the same three lines of words. With height: auto the element holds all three. With height: 50px the third line is drawn below the element. With overflow: hidden as well, the third line isn't drawn. With min-height: 50px the element grows to hold all three" width="880">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.holder { width: 130px; padding: 6px; }
.b { height: 50px; }
.c { height: 50px; overflow: hidden; }
.d { min-height: 50px; }
.room { height: 100px; }
```

</details>

- **[height](#height): `auto`** grows to hold them.
- **A set `height`** leaves them sticking out. Elements after this one don't move out of their way.
- **[overflow](../scrolling/scrolling.md#overflow): `hidden`** cuts them off. To let players scroll to them, use a
  [ScrollerView](../scrolling/scrolling.md).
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

The map is `150px` wide, so CrystalGUI works out its height: `150 ÷ 1.78` is about `84px`. Here's an element with no
ratio, then four ratios at the same width. Each height is the width divided by the number:

<img src="../../../../../images/css/reference/layout/basics/size/ratios.webp" alt="An element with no ratio, only as tall as its word. Then a picture of gems 150 wide with ratios 1, 1.78, 0.75 and 3, which make it 150, 84, 200 and 50 tall" width="880">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.plain { width: 150px; padding: 0; }
.map {
    width: 150px;
    background-image: url("mymod:textures/gui/jewels.png"); background-size: 100% 100%;
}
.a { aspect-ratio: 1; }
.b { aspect-ratio: 1.78; }
.c { aspect-ratio: 0.75; }
.d { aspect-ratio: 3; }
```

</details>

**Values**

A number with no unit, or a width and a height with `/` between them.

| Value | What it does | Try |
|---|---|---|
| `1` | as tall as it's wide | `aspect-ratio: 1` |
| Above `1` | wider than it's tall. `1.78` is the shape of a widescreen picture | `aspect-ratio: 1.78` |
| Below `1` | taller than it's wide | `aspect-ratio: 0.75` |
| width `/` height | the same as dividing them, so `16 / 9` is about `1.78` | `aspect-ratio: 16 / 9` |
| `auto` | no ratio | `aspect-ratio: auto` |

**How it combines:** it works out the side that you leave as `auto`. If you set both [width](#width) and
[height](#height), it does nothing.

**Default:** `auto` · **Inherited:** no · **Animates:** yes

---

## box-sizing

Chooses what [width](#width) and [height](#height) measure.

```css
.card {
    box-sizing: content-box;
}
```

Both of these have `width: 240px`, `padding: 28px` and a `14px` border. With `border-box`, the padding and border come
out of the `240px`, leaving `156px` for the contents. With `content-box` the contents get all `240px`, and the padding
and border are added on, making `324px`. The white bar is `240px` long:

<img src="../../../../../images/css/reference/layout/basics/size/box-sizing.webp" alt="A 240 pixel bar above two elements. The border-box one is 240 wide with 156 pixels of contents. The content-box one has 240 pixels of contents and is 324 wide" width="520">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.ruler {
    width: 240px; height: 28px;
    align-items: center; justify-content: center;
}
.el {
    width: 240px;
    padding: 28px;
    border: 14px solid #d9a93f;
}
.cb { box-sizing: content-box; }
.inside {
    height: 34px;
    align-items: center; justify-content: center;
}
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `border-box` | the width includes the padding and border, so the element is as wide as you wrote | `box-sizing: border-box` |
| `content-box` | the width is the contents alone. The padding and border are added around it | `box-sizing: content-box` |

**How it combines:** [min-width](#min-width), [max-width](#max-width) and the height properties measure the same way.

**Default:** `border-box`. The web starts at `content-box` · **Inherited:** no · **Animates:** no

---

## zoom

Makes an element and everything inside it bigger or smaller: its text, padding, border and size.

```css
.reward {
    zoom: 1.5;
}
```

Here's a card `80px` wide and `40px` tall at four zooms. The number multiplies both, so `1.5` makes it `120px` by
`60px`:

<img src="../../../../../images/css/reference/layout/basics/size/zoom.webp" alt="A card saying Claim at zoom 0.75, 1, 1.5 and 2, which make it 60 by 30, 80 by 40, 120 by 60 and 160 by 80, with its words growing too" width="880">

<details>
<summary>The CSS in these pictures</summary>

Leaving out the background and the captions:

```css
/* zoom */
.card {
    width: 80px; height: 40px;
    align-items: center; justify-content: center;
}
.a { zoom: 0.75; }
.c { zoom: 1.5; }
.d { zoom: 2; }

/* zoom or scale */
.bar {
    height: 70px;
    flex-direction: row; gap: 8px; align-items: center;
}
.z { zoom: 1.6; }
.t { transform: scale(1.6); }
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `1` | the usual size | `zoom: 1` |
| A number from `0.01` to `100` | that many times the usual size | `zoom: 1.5` |
| A percentage | the same, out of a hundred: `150%` is `1.5` | `zoom: 150%` |
| `normal`, or `0` | the usual size | `zoom: normal` |

**`zoom` or [transform](../../motion/transforms.md#transform)?** `zoom` changes the room the element takes, so the
elements around it move over. `transform: scale(1.6)` only changes how it's drawn, over its neighbours:

<img src="../../../../../images/css/reference/layout/basics/size/zoom-or-scale.webp" alt="Two rows of One, Two, Three, with Two made 1.6 times bigger. With zoom, One and Three move apart to make room. With transform: scale, Two covers part of each" width="560">

**How it combines:** an element inside a zoomed one is zoomed too, and its own `zoom` is on top of that. `zoom: 2`
inside `zoom: 2` draws four times as big.

**Default:** `1` · **Inherited:** no, but it also changes the elements inside · **Animates:** yes

---

## max-content-sizing

Makes an element whose width comes from its text exactly as wide as the longest line, once the text has wrapped.

Think of a speech bubble that may be up to `220px` wide, holding *Meet me at the windmill*. If the words wrap after
*the*, the longest line might only be `150px`, but the bubble stays `220px`, with empty space down its right side. This
takes that space away:

```css
.bubble {
    width: fit-content;
    max-width: 220px;
    max-content-sizing: shrink-to-fit;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | the element is as wide as the room its text was given to wrap in | `max-content-sizing: auto` |
| `shrink-to-fit` | the element is as wide as the longest line the text wrapped to. The lines stay where they were | `max-content-sizing: shrink-to-fit` |

**How it combines:** it only does something if the element's [width](#width) is `fit-content` or `max-content`.
With any other width, there's nothing for it to shrink.

**Default:** `auto` · **Inherited:** no · **Animates:** no

