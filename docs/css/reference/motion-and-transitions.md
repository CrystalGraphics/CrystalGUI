---
title: Motion and transitions
description: Every value for moving, turning, resizing and slanting elements, and for making style changes smooth with CSS.
sidebar_position: 11
kind: reference
---

# Motion and transitions

<!-- remake: python tools/studio/studio.py take css/reference/motion-and-transitions -->

These properties can move, resize, turn or slant elements, and make style changes happen gradually. One of them can also
make moving an element less work for the game.

Here's the same card moved, resized, turned and slanted. The white outline is where the card would be without its
[transform](#transform):

<p><img src="../../../images/css/reference/motion-and-transitions/overview.webp" alt="Four gold cards with the word Card, each beside a white outline of its original place. The first has moved right and down. The second is bigger. The third is turned. The fourth leans to the left" width="700"></p>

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

A [transition](#transition) makes a change happen gradually. In this clip, the card moves to the right while players point at the
dark strip. Without `transition`, it would jump there:

<p><img src="../../../images/css/reference/motion-and-transitions/overview-change.webp" alt="A clip of a gold card sliding smoothly from the left end of a dark strip to the right end" width="570"></p>

<details>
<summary>The rest of the CSS in this clip</summary>

The card is inside `.track`, the dark strip. It has this CSS, as well as the CSS in the label:

```css
.card {
    width: 90px;
    height: 60px;
    border-radius: 10px;
    background: #d9a93f;
    transform: translateX(0);
}

.track:hover .card {
    transform: translateX(220px);
}
```

</details>

| Property | What it does |
|---|---|
| [transform](#transform) | moves, resizes, turns or slants an element without moving the elements around it |
| [transform-origin](#transform-origin) | sets the point that an element turns, resizes and slants around |
| [transition](#transition) | makes a change to an element's style happen gradually |
| [will-change](#will-change) | makes moving an element less work for the game |

In the examples, `.card` is an element inside a page.

- **An angle** is a number and a unit: `deg` (degrees, 360 in a full turn), `turn` (full turns), `rad` (radians) or
  `grad` (gradians, 400 in a full turn).
- **Solid** means you can't see through an element at all. **See-through** means you can see at least partly through
  it.
- **A [stacking context](layout/position-and-stacking.md)** is an element whose contents are layered as one group. Elements
  outside the group can be in front of it or behind it, but not between its contents.

For lengths, see [Units](values/units.md).

---

## transform

Moves, resizes, turns or slants an element and all the elements inside it, without moving the elements around it.

<img src="../../../images/css/reference/motion-and-transitions/transform.webp" alt="Three cards. The first is in its original place. The second is 4 pixels higher. The third is 4 pixels higher, and turned slightly clockwise" width="724">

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

- **The distances in `translate`** use `px` or `%`, but not `em`. A percentage of `x` is part of the element's own
  width, and a percentage of `y` is part of its height. So `translateX(100%)` moves the element right by its whole
  width.
- **`scale` uses plain numbers,** not percentages.
- **Angles need a unit,** except for `0`.
- **Use a comma between the numbers inside a function,** and a space between functions. If CrystalGUI can't use one of
  the functions, it skips the whole `transform`.

<p><img src="../../../images/css/reference/motion-and-transitions/translate.webp" alt="The first card is up and to the right of its outline. With translateX(100%), it's a whole card's width to the right. With translateY(-30px), it's higher" width="724"></p>

<p><img src="../../../images/css/reference/motion-and-transitions/scale.webp" alt="Six cards. scale(0.6) is smaller than the outline, and scale(1.5) is bigger. scaleX(1.5) is only wider, and scaleY(1.5) is only taller. scale(-1, 1) is flipped left to right, and scale(1, -1) is flipped top to bottom" width="724"></p>

<p><img src="../../../images/css/reference/motion-and-transitions/rotate.webp" alt="rotate(45deg) turns the card clockwise. rotate(-15deg) turns it slightly anticlockwise. rotate(0.5turn) turns it upside down" width="724"></p>

<p><img src="../../../images/css/reference/motion-and-transitions/skew.webp" alt="skewX(20deg) slides the card's top to the left and its bottom to the right. skewY(20deg) slides its left side up and its right side down. skew(20deg, 10deg) does both, but less up and down" width="724"></p>

**How it combines:** a function can change the direction or distance that later functions move the element, so their
order matters:

| Value | What happens |
|---|---|
| `translate(20px) scale(2)` | the element moves `20px` to the right, then doubles in size there |
| `scale(2) translate(20px)` | the element doubles in size, and so does the distance it moves. It moves `40px` to the right |
| `rotate(90deg) translate(20px)` | the element turns first, so its *right* now points down. It moves `20px` down |

<img src="../../../images/css/reference/motion-and-transitions/transform-order.webp" alt="Three cards. With translate(20px) scale(2), the card is twice as big, and a little to the right of its outline. With scale(2) translate(20px), it's twice as far to the right. With rotate(90deg) translate(20px), it's turned and lower down" width="724">

- **A rule replaces the whole value.** If `.card` uses `rotate(3deg)` and `.card:hover` uses `scale(1.1)`, the card
  isn't turned while you point at it. To make the card bigger and keep it turned, use `scale(1.1) rotate(3deg)` in the
  `.card:hover` rule.
- **A parent's `transform` changes its children too.** If a child has its own `transform`, CrystalGUI applies the
  child's first, then the parent's.
- Any value except `none` makes the element a stacking context, even a value that doesn't change how the element looks,
  such as `scale(1)`.

**Default:** `none` · **Inherited:** no, but it also moves, resizes, turns or slants the elements inside · **Animates:**
yes

To change smoothly, both transforms need the same functions in the same order. `scale(1)` to `scale(1.1)` works, but
`none` to `scale(1.1)` doesn't, because `none` has no functions. Without matching functions, the `transform` switches to
its new value all at once, halfway through the change. Some functions with different names still match:

- `translate`, `translateX` and `translateY` match each other
- `scale`, `scaleX` and `scaleY` match each other
- `skew`, `skewX` and `skewY` match each other

Each distance in `translate` also has to use the same unit before and after the change. A distance that you leave out,
or write as `0` with no unit, counts as `0px`.

**Used in:** [Use opacity and transforms to fade, move, turn and scale
elements](../styling/fade-move-and-turn-with-opacity-and-transforms.md)

---

## transform-origin

Sets the point that [transform](#transform) turns, resizes and slants an element around.

<img src="../../../images/css/reference/motion-and-transitions/transform-origin.webp" alt="Three turned cards. The first turns around its middle. The second turns around its top-left corner, which stays still. The third turns around a point 20 pixels along its bottom edge" width="724">

```css
.card {
    transform: rotate(10deg);
    transform-origin: top left;
}
```

The card turns around its top-left corner, so that corner stays still.

**Values**

Write one value, or two with a space between them:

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
- **Some values can't be used:** two values for the same direction, such as `left right`, or more than two values.

**How it combines:** `transform-origin` is a shorthand that always sets both directions: how far across the point is,
and how far down. You can't set only one direction, because CrystalGUI's names for them, `transform-origin-x` and
`transform-origin-y`, don't work in CSS.

- `transform-origin` has no effect unless the element has a [transform](#transform).
- It doesn't change how far `translate` moves the element. It only changes the point that `rotate`, `scale` and `skew`
  turn, resize and slant the element around.

**Default:** `50% 50%`, the middle of the element · **Inherited:** no · **Animates:** yes. A direction changes smoothly
if it uses the same unit before and after the change. If it doesn't, only that direction switches all at once, halfway
through the change

**Used in:** [Use opacity and transforms to fade, move, turn and scale
elements](../styling/fade-move-and-turn-with-opacity-and-transforms.md)

---

## transition

Makes changes to the properties you choose happen gradually, instead of all at once.

<img src="../../../images/css/reference/motion-and-transitions/transition.webp" alt="A clip of two cards moving to the right. With transition: none, the first moves all at once. With transition: transform 1s, the second takes one second" width="300">

<details>
<summary>The rest of the CSS in these clips</summary>

In every clip, each card is inside an element with the class `track`. When the mouse starts pointing at a `.track`, its
card moves to the right. Each panel was recorded separately, then they were lined up to start at the same moment. In
each panel, the card has this CSS, as well as the CSS in the label:

```css
.card {
    width: 36px;
    height: 24px;
    border-radius: 6px;
    background: #d9a93f;
    transform: translateX(0);
}

.track:hover .card {
    transform: translateX(220px);
}
```

In the clip that compares properties, the card also changes colour:

```css
.card {
    width: 36px;
    height: 24px;
    border-radius: 6px;
    background: #d9a93f;
    transform: translateX(0);
}

.track:hover .card {
    background: #3f8fd9;
    transform: translateX(220px);
}
```

</details>

```css
.card {
    opacity: 0.7;
    transition: opacity 0.2s ease-out;
}

.card:hover {
    opacity: 1;
}
```

When you point at the card, it takes 0.2 seconds to become solid. When you stop pointing at it, it takes 0.2 seconds to
become see-through again.

**Values**

`none` turns transitions off. Otherwise, write the parts below **in this order**, with spaces between them. Together,
they make one **transition item**. To use more than one transition item, put a comma between them.

| Part | What it does | Try |
|---|---|---|
| **Property** | chooses which property changes gradually. Write one property, `all`, or a shorthand, which includes every property it sets. The property has to be one that can animate. To find out, open the property from the [CSS home page](../README.md), then look for *Animates* | `opacity 0.2s` |
| **Time** | sets how long the change takes, in seconds (`s`) or milliseconds (`ms`). Always include the unit. For a time below 1, write a `0` before the decimal point, such as `0.2s`. With `0s` or less, the property changes all at once | `opacity 200ms` |
| **Delay** (optional) | sets how long to wait before the change starts. With a negative delay, the change starts right away, but partway through, as if it had already been happening for that long. If you leave out the delay, there's no wait | `opacity 0.2s 0.1s` |
| **Easing** (optional) | chooses when the change speeds up or slows down. If you leave it out, it's `ease` | `opacity 0.2s 0.1s ease-out` |
| **Material** (optional) | draws a change of picture with a shader of your own. It comes last in the item | `background-image 0.8s material(mymod:wipe)` |

These cards have a different **property** in each `transition`:

<img src="../../../images/css/reference/motion-and-transitions/transition-property.webp" alt="A clip of three cards that move to the right and turn blue. With transform 1s, the card turns blue at once, then moves gradually. With background 1s, it moves at once, then turns blue gradually. With all 1s, both changes are gradual" width="300">

These have a different **time**:

<img src="../../../images/css/reference/motion-and-transitions/transition-time.webp" alt="A clip of three cards moving to the right. 0.3s is the fastest, and 2s is the slowest" width="300">

And these have a different **delay**:

<img src="../../../images/css/reference/motion-and-transitions/transition-delay.webp" alt="A clip of three cards that each have a 1s transition. The first starts moving straight away. The second waits for 0.5s. The third, with a delay of -0.5s, starts partway along" width="300">

**Easing** can be one of these:

| Easing | How the change happens |
|---|---|
| `linear` | stays at the same speed the whole time |
| `ease` | speeds up quickly, then slows down gently |
| `ease-in` | starts slowly, then speeds up |
| `ease-out` | starts quickly, then slows down |
| `ease-in-out` | starts and ends slowly, and is fastest in the middle |
| `cubic-bezier(x1, y1, x2, y2)` | follows a curve that you make with four numbers. `x1` and `x2` are about how much time has passed, so keep them between `0` and `1`. `y1` and `y2` are about how much of the change has happened, so they can go outside that range. That can make the change go past its final value, then come back, as in `cubic-bezier(0.34, 1.56, 0.64, 1)` |

<img src="../../../images/css/reference/motion-and-transitions/transition-easing.webp" alt="A clip of six cards moving to the right, one for each kind of easing. They all take one second, but they speed up and slow down at different times. The last goes past its final place, then comes back" width="300">

A **material** can draw a change from one picture to another itself, instead of the fade. Here a line sweeps across
the card, and the new picture follows it:

<img src="../../../images/css/reference/motion-and-transitions/transition-material.webp" alt="A clip of a blue card. The mouse glides onto it, and a leaning line sweeps across, leaving gold behind. The mouse leaves, and the line sweeps again, bringing the blue back" width="600">

```css
.card {
    background-image: linear-gradient(135deg, #24405e, #5b3a8e);
    transition: background-image 0.8s ease material(mymod:wipe);
}

.card:hover {
    background-image: linear-gradient(135deg, #d9a93f, #8a3b1f);
}
```

This is its shader, then its material, made the way
[material()](images/image-values.md#write-a-shader-and-its-material) shows:

```glsl
// assets/mymod/shaders/ui/wipe.shader
#domain ui

Properties {
    _To       ("To", sampler2D) = "black"
    _Progress ("Progress", float) = 0
}

void surface(in CgUiInput i, inout CgUiSurface s) {
    float edge = i.uv.x + i.uv.y * 0.25;                          // a line that leans
    if (edge < _Progress * 1.25) s.color = texture(_To, i.uv);
}
```

```yaml
# assets/mymod/materials/wipe.yaml
# material(mymod:wipe) in CSS names this file, not the .shader. This file then names the shader.
_v: 1                                  # the version of the file's format
shader: mymod:shaders/ui/wipe.shader
```

- **`_MainTex` is the old picture, and `_To` the new one.** `s.color` starts as the old one.
- **`_Progress` goes from `0` to `1`** over the transition, with its easing. The shader has to declare both `_To` and
  `_Progress`.
- **`i.uv` is where this pixel is,** from `0` to `1`: across from the left, and up from the bottom.
- **It works on [background-image](images/backgrounds.md#background-image), [overlay](images/overlays.md#overlay), [outline](borders/outlines.md#outline) and [mask](images/masks-and-clipping.md#mask).** On other properties, CrystalGUI ignores the
  material. Any image works on both sides, gradients and materials included.
- **While the material loads, or if it fails,** the pictures fade into each other.

**How it combines:**

- **A property uses the first transition item that names that property, or names a shorthand that sets it.** In
  `margin 1s, margin-left 2s`, [margin-left](layout/spacing.md#margin) takes 1 second, because [margin](layout/spacing.md#margin) comes first. `all` is only used for
  properties that no other transition item includes, wherever you write `all`.
- **A rule replaces the whole value.** While you point at the card, a `transition` in `.card:hover` replaces the whole
  `transition` from `.card`.
- **CrystalGUI uses the `transition` from the style that the element is changing to.** If `.card:hover` has its own
  `transition`, CrystalGUI uses that one when you start pointing at the card. When you stop, it uses the one from
  `.card`.
- **If the property changes again partway through,** the new transition starts from the property's value at that moment,
  and takes its full time.
- **Give the property a starting value too.** If neither CSS nor Java has set the property on that element before, its
  first change happens all at once. That's why `.card` sets [opacity](images/filters.md#opacity) in the example. **An inherited value doesn't
  count.** Once the element has had a value of its own, it can change back to an inherited one gradually, such as its
  container's [color](text/effects.md#color).
- **CrystalGUI doesn't check the property's name.** If you misspell the name, or choose a property that can't animate,
  the change happens all at once, and the log doesn't say why.
- **If CrystalGUI can't use one transition item,** it skips the whole `transition`. The log says why, such as
  `Transition entry 'opacity' is missing a duration`.

**Default:** `none` · **Inherited:** no, so set it on the element that changes · **Animates:** no

**Used in:** [Use transitions to make style changes smooth](../styling/smooth-style-changes-with-transitions.md)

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
| [opacity](images/filters.md#opacity) | only makes the element a stacking context | `will-change: opacity` |
| [filter](images/filters.md#filter) | only makes the element a stacking context | `will-change: filter` |
| `scroll-position` | is allowed, but has no effect | `will-change: scroll-position` |

CrystalGUI ignores any other name, and the log doesn't mention it.

**How it combines:** the order of the values doesn't matter, so `transform, opacity` and `opacity, transform` are the
same.

- **When the element changes how it looks, CrystalGUI has to draw its picture again.** The same happens when an element
  inside it does. So `will-change: transform` helps most with an element that moves a lot but always looks the same.
- **Each saved picture uses graphics memory,** so only use `will-change: transform` on elements that move a lot.
- **CrystalGUI can't move a saved picture of an element if it, or an element inside it, has
  [backdrop-filter](images/filters.md#backdrop-filter).** CrystalGUI has to draw the glass and its backdrop
  together. There are two exceptions:
  - **A page that fills its window,** because the window draws that page's glass.
  - **Glass inside an element with a [filter](images/filters.md#filter),** if that element is the one being moved
    or is inside it. The glass can't show anything outside the element with the `filter`.

**Default:** `auto` · **Inherited:** no · **Animates:** no

**Used in:** [Use opacity and transforms to fade, move, turn and scale
elements](../styling/fade-move-and-turn-with-opacity-and-transforms.md)
