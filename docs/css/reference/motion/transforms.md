---
title: Transforms
description: Every value for moving, turning, resizing and slanting elements with CSS, flat and in 3D.
sidebar_position: 11
kind: reference
---

# Transforms

<!-- remake: python tools/studio/studio.py take css/reference/motion/transforms -->

A transform moves, resizes, turns or slants an element, without moving the elements around it. It can also turn one
in 3D, such as a card that flips over.

Here's the same card moved, resized, turned and slanted. The white outline is where the card would be without its
[transform](#transform):

<p><img src="../../../../images/css/reference/motion/transforms/overview.webp" alt="Four gold cards with the word Card, each beside a white outline of its original place. The first has moved right and down. The second is bigger. The third is turned. The fourth leans to the left" width="700"></p>

**To learn it step by step,** open [Animations: everything that moves](../../animations/README.md). **To move one from Java,** use the [Web Animations API](web-animations-api.md).

<details>
<summary>The rest of the CSS in this picture</summary>

Each label is the CSS that's different in that card. Each card has this CSS too:

```css
.card {
    width: 76px;
    height: 48px;
    align-items: center;
    justify-content: center;
    border-radius: 8px;
    color: #2b1d0c;
    background: #d9a93f;
}
```

</details>

| Property | What it does |
|---|---|
| [transform](#transform) | moves, resizes, turns or slants an element without moving the elements around it |
| [translate, rotate, scale](#translate-rotate-scale) | do one of those each, so you can change one without repeating the others |
| [transform-origin](#transform-origin) | sets the point that an element turns, resizes and slants around |
| [transform-box](#transform-box) | chooses the part of the element that a transform is measured from |
| [perspective](#perspective) | makes what's nearer look bigger, for the elements inside a container |
| [perspective-origin](#perspective-origin) | sets the point those elements are seen from |
| [transform-style](#transform-style) | puts an element's children in the same 3D space as it |
| [backface-visibility](#backface-visibility) | hides an element that's turned round to face away |
| [will-change](#will-change) | makes moving an element less work for the game |

To make a transform happen gradually, such as when a player points at an element, use
[transition](transitions.md#transition).

In the examples, `.card` is an element inside a page.

- **An angle** is a number and a unit: `deg` (degrees, 360 in a full turn), `turn` (full turns), `rad` (radians) or
  `grad` (gradians, 400 in a full turn).
- **A [stacking context](../layout/positioning/stacking.md#stacking-contexts)** is an element whose contents are layered as one group. Elements
  outside the group can be in front of it or behind it, but not between its contents.

For lengths, see [Units](../values/units.md).

---

## transform

Moves, resizes, turns or slants an element and all the elements inside it, without moving the elements around it.

<img src="../../../../images/css/reference/motion/transforms/transform.webp" alt="Three cards. The first is in its original place. The second is 4 pixels higher. The third is 4 pixels higher, and turned slightly clockwise" width="724">

<details>
<summary>The rest of the CSS in these pictures</summary>

In the `transform` and [transform-origin](#transform-origin) pictures, the white outline shows the card's original place. In each panel,
the card has this CSS, as well as the CSS in the label:

```css
.card {
    width: 76px;
    height: 48px;
    align-items: center;
    justify-content: center;
    border-radius: 8px;
    color: #2b1d0c;
    background: #d9a93f;
}
```

</details>

```css
.card {
    transform: translate(0, -4px) rotate(3deg);
}
```

This moves the card up `4px` and turns it slightly clockwise. The card's original place stays empty, because no other
element moves into it. Players click the card where they see it, not in its original place.

**Values**

`none` leaves the element as it is. Otherwise, write one or more of these functions, with spaces between them:

| Function | What it does | Try |
|---|---|---|
| `translate(x, y)` | moves the element right by `x` and down by `y`. Use a negative distance to move it left or up. If you leave out `y`, it's `0` | `translate(10px, -4px)` |
| `translateX(x)`, `translateY(y)` | `translateX` only moves the element right or left. `translateY` only moves it down or up | `translateY(-4px)` |
| `scale(x, y)` | makes the element `x` times as wide and `y` times as tall. If you leave out `y`, it's the same as `x`. `1` is the normal size, and `0` makes the element too small to see. A negative `x` also flips the element left to right, and a negative `y` flips it top to bottom | `scale(1.1)` |
| `scaleX(x)`, `scaleY(y)` | `scaleX` only changes the element's width. `scaleY` only changes its height | `scaleX(1.5)` |
| `rotate(angle)` | turns the element clockwise. A negative angle turns it anticlockwise | `rotate(45deg)` |
| `skew(x, y)` | slants the element by two angles. A positive `x` slides its top to the left and its bottom to the right. A positive `y` slides its left side up and its right side down. If you leave out `y`, it's `0` | `skew(10deg)` |
| `skewX(x)`, `skewY(y)` | `skewX` only slants the element by `x`. `skewY` only slants it by `y` | `skewX(10deg)` |
| `matrix(a, b, c, d, e, f)` | all of the above in six plain numbers, as design tools often write it. A point `x` right of [transform-origin](#transform-origin) and `y` below it goes to `a*x + c*y + e` right and `b*x + d*y + f` down | `matrix(1, 0, 0, 1, 20, 0)` |

- **The distances in `translate`** use `px`, `em` or `%`. A percentage of `x` is part of the element's own
  width, and a percentage of `y` is part of its height. So `translateX(100%)` moves the element right by its whole
  width.
- **`scale` takes a number or a percentage:** `150%` is the same as `1.5`.
- **Angles need a unit,** except for `0`.
- **Use a comma between the numbers inside a function,** and a space between functions. If CrystalGUI can't use one of
  the functions, it skips the whole `transform`.

<p><img src="../../../../images/css/reference/motion/transforms/translate.webp" alt="The first card is up and to the right of its outline. With translateX(100%), it's a whole card's width to the right. With translateY(-30px), it's higher" width="724"></p>

<p><img src="../../../../images/css/reference/motion/transforms/scale.webp" alt="Six cards. scale(0.6) is smaller than the outline, and scale(1.5) is bigger. scaleX(1.5) is only wider, and scaleY(1.5) is only taller. scale(-1, 1) is flipped left to right, and scale(1, -1) is flipped top to bottom" width="724"></p>

<p><img src="../../../../images/css/reference/motion/transforms/rotate.webp" alt="rotate(45deg) turns the card clockwise. rotate(-15deg) turns it slightly anticlockwise. rotate(0.5turn) turns it upside down" width="724"></p>

<p><img src="../../../../images/css/reference/motion/transforms/skew.webp" alt="skewX(20deg) slides the card's top to the left and its bottom to the right. skewY(20deg) slides its left side up and its right side down. skew(20deg, 10deg) does both, but less up and down" width="724"></p>

### 3D functions

3D adds a third direction: **toward the player**, out of the screen. A card turned about its upright middle has one side
nearer than the other.

<p><img src="../../../../images/css/reference/motion/transforms/three-d.webp" alt="Four gold cards beside outlines of their places. Turned about its upright middle with no perspective, the card only looks narrower. With perspective, its nearer side is taller than its farther side. Tipped back, its bottom is wider than its top. Moved toward the viewer, it is larger" width="724"></p>

Turning alone only makes the card look narrower. To make the nearer side bigger, as your eyes would see it, write
`perspective()` **first**, or give the container a [perspective](#perspective).

| Function | What it does | Try |
|---|---|---|
| `rotateX(angle)` | tips the element about its level middle: a positive angle takes its top away from the player | `rotateX(45deg)` |
| `rotateY(angle)` | turns the element about its upright middle, like a door: a positive angle takes its right side away | `rotateY(45deg)` |
| `rotateZ(angle)` | the same as `rotate(angle)` | `rotateZ(10deg)` |
| `rotate3d(x, y, z, angle)` | turns about any line: `x`, `y` and `z` say which way it points. `1, 1, 0` is the diagonal | `rotate3d(1, 1, 0, 45deg)` |
| `translateZ(z)` | moves the element toward the player, or away with a negative length | `translateZ(40px)` |
| `translate3d(x, y, z)` | `translate(x, y)` and `translateZ(z)` together | `translate3d(10px, 0, 40px)` |
| `scaleZ(z)`, `scale3d(x, y, z)` | stretch depth, which only shows on elements inside with their own depth | `scale3d(1, 1, 2)` |
| `perspective(distance)` | views the functions after it from that far away. A smaller distance is a stronger effect. `none` has no effect | `perspective(300px)` |
| `matrix3d(...)` | sixteen numbers, column by column, as design tools write them | |

- **Without perspective, depth doesn't show.** `translateZ` then changes nothing you can see.
- **Players click the element where they see it,** turned or not.
- **`matrix3d` doesn't change smoothly,** and neither does `rotate3d` from one line to another.

### The order of functions

**How it combines:** a function can change the direction or distance that later functions move the element, so their
order matters:

| Value | What happens |
|---|---|
| `translate(20px) scale(2)` | the element moves `20px` to the right, then doubles in size there |
| `scale(2) translate(20px)` | the element doubles in size, and so does the distance it moves. It moves `40px` to the right |
| `rotate(90deg) translate(20px)` | the element turns first, so its *right* now points down. It moves `20px` down |

<img src="../../../../images/css/reference/motion/transforms/transform-order.webp" alt="Three cards. With translate(20px) scale(2), the card is twice as big, and a little to the right of its outline. With scale(2) translate(20px), it's twice as far to the right. With rotate(90deg) translate(20px), it's turned and lower down" width="724">

- **A rule replaces the whole value.** If `.card` uses `rotate(3deg)` and `.card:hover` uses `scale(1.1)`, the card
  isn't turned while you point at it. To make the card bigger and keep it turned, use `scale(1.1) rotate(3deg)` in the
  `.card:hover` rule.
- **A parent's `transform` changes its children too.** If a child has its own `transform`, CrystalGUI applies the
  child's first, then the parent's.
- Any value except `none` makes the element a stacking context, even a value that doesn't change how the element looks,
  such as `scale(1)`.

**Default:** `none` · **Inherited:** no, but it also moves, resizes, turns or slants the elements inside · **Animates:**
yes

To change smoothly, both transforms need the same functions in the same order. `scale(1)` to `scale(1.1)` works, and so
does `none` to `scale(1.1)`. Without matching functions, the `transform` switches to its new value all at once, halfway
through the change. Some functions with different names still match:

- `translate`, `translateX` and `translateY` match each other
- `scale`, `scaleX` and `scaleY` match each other
- `skew`, `skewX` and `skewY` match each other

Each distance in `translate` also has to use the same unit before and after the change. A distance that you leave out,
or write as `0` with no unit, counts as `0px`.

**Used in:** [Lesson 2: Transforms: move, turn, grow and flip an element](../../animations/core/02-transforms.md)

---

## translate, rotate, scale

<a id="translate"></a>
<a id="rotate"></a>
<a id="scale"></a>
<a id="translate-rotate-scale"></a>

Three properties that each move, turn or resize an element, the same way `transform` does. Because they're separate,
one rule can change the size without having to repeat the turn.

One property each, then two and three together. The white outline is the card's original place:

<p><img src="../../../../images/css/reference/motion/transforms/individual.webp" alt="Six gold cards beside outlines of their original places: moved right and up, turned, bigger, stretched wide and squashed, moved and turned, and moved, turned and bigger at once" width="724"></p>

```css
.card {
    rotate: 6deg;
}

.card:hover {
    scale: 1.2;
}
```

The card stays turned while you point at it, and gets bigger as well. With `transform`, the second rule would have
replaced the turn.

| Property | Values | Try |
|---|---|---|
| `translate` | one to three distances: right, down, then toward the player. The first two take `px` or `%`, as in `transform` | `translate: 10px -4px 20px` |
| `rotate` | one angle, clockwise. Write `x` or `y` before it to turn that way in 3D, or three numbers for any line | `rotate: y 45deg` |
| `scale` | one to three numbers: width, height, then depth. One number sets width and height | `scale: 1.5 0.8` |

`none`, the default value of all three, leaves the element as it is. Write the numbers with a space between them, not a
comma.

**How they combine:** CrystalGUI always applies `translate` first, then `rotate`, then `scale`, then
[transform](#transform), whatever order you write them in. All of them use [transform-origin](#transform-origin).

**Default:** `none` · **Inherited:** no, but they also move, turn and resize the elements inside · **Animates:** yes,
from `none` too

**Used in:** [Lesson 2: Transforms: move, turn, grow and flip an element](../../animations/core/02-transforms.md)

---

<a id="transform-origin-z"></a>

## transform-origin

Sets the point that [transform](#transform) turns, resizes and slants an element around.

<img src="../../../../images/css/reference/motion/transforms/transform-origin.webp" alt="Three turned cards. The first turns around its middle. The second turns around its top-left corner, which stays still. The third turns around a point 20 pixels along its bottom edge" width="724">

```css
.card {
    transform: rotate(10deg);
    transform-origin: top left;
}
```

The card turns around its top-left corner, so that corner stays still.

**Values**

Write one value, two or three, with spaces between them:

| Value | What it does | Try |
|---|---|---|
| `left`, `right` | puts the point at the element's left or right side | `transform-origin: left` |
| `top`, `bottom` | puts the point at the element's top or bottom | `transform-origin: bottom` |
| `center` | puts the point in the middle, either across or down the element | `transform-origin: center` |
| A length or percentage | sets how far across the point is from the left side, or how far down it is from the top. A percentage is part of the element's own width or height. You can write `0` without a unit, but you can't use `em` | `transform-origin: 20px 100%` |

- **With one value,** `top` and `bottom` set how far down the point is. Any other value sets how far across it is. The
  direction you don't set is `center`.
- **With two values,** one sets how far across the point is, and the other sets how far down it is. `left` and `right`
  always set how far across, and `top` and `bottom` always set how far down. If you use any of these four words, you can
  write the two values in either order: `top left` and `left top` are the same. If you don't use any of them, the first
  value sets how far across, and the second sets how far down.
- **A third value** says how far the point is out of the screen, towards the player, and a negative one puts it behind
  the screen. It has to be a length. With `center center -110px`, a card turned with `rotateY()` swings round a
  pole `110px` behind it, like a sign on a bracket, instead of spinning on the spot. It only matters for
  [3D functions](#3d-functions).

<p><img src="../../../../images/css/reference/motion/transforms/transform-origin-z.webp" alt="A clip of two gold signs turning left and right. With the point at the sign’s centre, it turns on the spot. With the point 110 pixels behind it, the whole sign swings from side to side, as if on a bracket" width="724"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.card {
    width: 76px;
    height: 48px;
    align-items: center;
    justify-content: center;
    border-radius: 8px;
    color: #2b1d0c;
    background: #d9a93f;
}
```

</details>
- **Some values can't be used:** two values for the same direction, such as `left right`, or more than three values.

**How it combines:** `transform-origin` is a shorthand that always sets both directions: how far across the point is,
how far down and how far out. You can't set only one of them, because their own names, `transform-origin-x`,
`transform-origin-y` and `transform-origin-z`, can't be written in CSS.

- `transform-origin` has no effect unless the element has a [transform](#transform).
- It doesn't change how far `translate` moves the element. It only changes the point that `rotate`, `scale` and `skew`
  turn, resize and slant the element around.

**Default:** `50% 50%`, the middle of the element · **Inherited:** no · **Animates:** yes. A direction changes smoothly
if it uses the same unit before and after the change. If it doesn't, only that direction switches all at once, halfway
through the change

**Used in:** [Lesson 2: Transforms: move, turn, grow and flip an element](../../animations/core/02-transforms.md) and
[Lesson 3: Easing and springs: decide how a movement feels](../../animations/core/03-easing-and-springs.md)

---

## transform-box

Chooses which part of an element its transform is measured from: its border, or only its contents.

<img src="../../../../images/css/reference/motion/transforms/transform-box.webp" alt="Two turned cards, each with a darker area for its contents. With border-box the card turns about its own middle. With content-box it turns about the middle of the darker area, which stays where it was" width="724">

```css
.card {
    transform: rotate(45deg);
    transform-box: content-box;
}
```

The card turns about the middle of its contents, not of the whole card.

**Values**

| Value | What it does | Try |
|---|---|---|
| `view-box`, `border-box`, `stroke-box` | measures from the whole element, to the outside of its border | `transform-box: border-box` |
| `content-box`, `fill-box` | measures from inside its border and padding | `transform-box: content-box` |

**How it combines:** it changes [transform-origin](#transform-origin)'s point, and what a percentage in `translate` is
part of.

**Default:** `view-box` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## perspective

Makes the nearer parts of what's inside a container look bigger, as your eyes see a road narrowing into the distance.

<img src="../../../../images/css/reference/motion/transforms/perspective.webp" alt="Four rows of three cards, each turned about its upright middle. With none, all three look the same. With 180px, each looks different, the left one widest. With the point of view at the left, or at the top, the shapes change again" width="724">

```css
.row {
    perspective: 600px;
}

.row .card {
    transform: rotateY(40deg);
}
```

The cards in the row are all seen from one point, `600px` in front of it, so each looks a little different. Write it on
the **container**. To give one element its own point of view, use the `perspective()` function in its
[transform](#transform) instead.

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | everything is the same size at any depth | `perspective: none` |
| A length | how far the viewer is. `300px` is a strong effect, and `1500px` a gentle one. It can't be negative | `perspective: 600px` |

**How it combines:** [perspective-origin](#perspective-origin) moves the point of view. It only changes elements that
are turned or moved in depth, and any value except `none` makes the element a stacking context.

**Default:** `none` · **Inherited:** no · **Animates:** yes

**Used in:** [Lesson 2: Transforms: move, turn, grow and flip an element](../../animations/core/02-transforms.md)

---

## perspective-origin

Sets the point that a [perspective](#perspective) is seen from, across and down the container. The last two panels of
the picture above move it.

```css
.row {
    perspective: 600px;
    perspective-origin: left;
}
```

The row is seen from its left side, as if the player stood there.

**Values**

The same words, lengths and percentages as [transform-origin](#transform-origin)'s first two.

**How it combines:** it does nothing without a `perspective` on the same element.

**Default:** `50% 50%`, the middle · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## transform-style

Decides whether an element's children keep their own depth, or are pressed flat onto it.

<img src="../../../../images/css/reference/motion/transforms/transform-style.webp" alt="A turned board with two cards on it, the gold one nearer than the blue. Flat, the blue card covers the gold one, because it was added later. With preserve-3d the gold card covers the blue one and both stand out from the board" width="724">

```css
.board {
    transform-style: preserve-3d;
}
```

A card with `translateZ(40px)` now stands `40px` out from the board, and covers a card that stands out less, whichever
was added first.

**A card that flips over** needs it. Put two elements in the same place, turn the back one round, and hide both when
they face away:

<img src="../../../../images/css/reference/motion/transforms/flip.webp" alt="A card turned four amounts. It shows a gold front at 0 and 50 degrees, and a blue back at 130 and 180 degrees" width="724">

```css
.card {
    position: relative;
    transform-style: preserve-3d;
    transition: transform 0.6s ease;
}

.card:hover {
    transform: perspective(600px) rotateY(180deg);
}

.front,
.back {
    position: absolute;
    width: 100%;
    height: 100%;
    backface-visibility: hidden;
}

.back {
    transform: rotateY(180deg);
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `flat` | children are drawn flat on this element | `transform-style: flat` |
| `preserve-3d` | children share its 3D space, and the nearer covers the farther | `transform-style: preserve-3d` |

**How it combines:** [opacity](../images/filters.md#opacity) below `1`, a [filter](../images/filters.md#filter), a mask
or clipping flattens the children anyway.

- **At the moment, two elements that cross through each other aren't cut.** The one whose middle is nearer covers the
  whole of the other.

**Default:** `flat` · **Inherited:** no · **Animates:** no

**Used in:** [Lesson 2: Transforms: move, turn, grow and flip an element](../../animations/core/02-transforms.md)

---

## backface-visibility

Chooses whether an element is still shown once it's turned round to face away from the player.

<img src="../../../../images/css/reference/motion/transforms/backface.webp" alt="A card turned most of the way round. Visible, it shows its word back to front. Hidden, there is only the outline of its place" width="724">

```css
.card {
    backface-visibility: hidden;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `visible` | shows its back, which is its front mirrored | `backface-visibility: visible` |
| `hidden` | shows nothing, and players can't click it | `backface-visibility: hidden` |

**How it combines:** it's about turning in 3D. A flat mirror image, such as `scaleX(-1)`, is never hidden. Inside a
turned element, a child counts as turned with it only under [transform-style](#transform-style)`: preserve-3d`.

**Default:** `visible` · **Inherited:** no · **Animates:** no

**Used in:** [Lesson 2: Transforms: move, turn, grow and flip an element](../../animations/core/02-transforms.md)

---

## will-change

Tells CrystalGUI that an element will move a lot, so CrystalGUI can save a picture of the element and move the picture
instead.

```css
.card {
    will-change: transform;
}
```

CrystalGUI draws the card, and the elements inside it, into a saved picture. As long as the card and those elements look
the same, CrystalGUI can move that picture without drawing them again. **`will-change` doesn't change how the card
looks, and doesn't move it.**

**Values**

With `auto`, CrystalGUI decides for itself when to save a picture, such as while a player drags an element. Otherwise,
write one or more of these values, with commas between them:

| Value | What it does | Try |
|---|---|---|
| [transform](#transform) | makes CrystalGUI save a picture of the element, so moving it is less work. It also makes the element a stacking context | `will-change: transform` |
| [opacity](../images/filters.md#opacity) | only makes the element a stacking context | `will-change: opacity` |
| [filter](../images/filters.md#filter) | only makes the element a stacking context | `will-change: filter` |
| `scroll-position` | is allowed, but has no effect | `will-change: scroll-position` |
| `contents` | is allowed, but has no effect | `will-change: contents` |

CrystalGUI ignores any other name, and the log doesn't mention it.

**You don't need it for an animation or a transition of `transform`.** CrystalGUI already moves the element without drawing it
again, as [While an animation runs](animations.md#while-an-animation-runs) explains. It's for an element that your own Java
moves often.

**How it combines:** the order of the values doesn't matter, so `transform, opacity` and `opacity, transform` are the
same.

- **When the element changes how it looks, CrystalGUI has to draw its picture again.** The same happens when an element
  inside it does. So `will-change: transform` helps most with an element that moves a lot but always looks the same.
- **A saved picture isn't drawn again as it grows,** so with a `scale` above `1`, its text and edges look a little soft.
- **Each saved picture uses graphics memory,** so only use `will-change: transform` on elements that move a lot.
- **CrystalGUI can't move a saved picture of an element if it, or an element inside it, has
  [backdrop-filter](../images/filters.md#backdrop-filter).** CrystalGUI has to draw the glass and its backdrop
  together. There are two exceptions:
  - **A page that fills its window,** because the window draws that page's glass.
  - **Glass inside an element with a [filter](../images/filters.md#filter),** if that element is the one being moved
    or is inside it. The glass can't show anything outside the element with the `filter`.

**Default:** `auto` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment
