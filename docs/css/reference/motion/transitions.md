---
title: Transitions
description: Every value for making style changes happen gradually with CSS.
sidebar_position: 12
kind: reference
---

# Transitions

<!-- remake: python tools/studio/studio.py take css/reference/motion/transitions -->

A transition makes a change to an element's style happen gradually, instead of all at once. In this clip, the card
moves to the right while players point at the dark strip. Without [transition](#transition), it would jump there:

<p><img src="../../../../images/css/reference/motion/transitions/overview-change.webp" alt="A clip of a gold card sliding smoothly from the left end of a dark strip to the right end" width="570"></p>

To make something move on its own, without a style change to start it, use an [animation](animations.md).

**To learn it step by step,** open [Animations: everything that moves](../../animations/README.md). **To steer one from Java,** it's the [Web Animations API](web-animations-api.md).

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

In the examples, `.card` is an element inside a page.

- **Solid** means you can't see through an element at all. **See-through** means you can see at least partly through
  it.

---

<a id="transition-delay"></a><a id="transition-duration"></a><a id="transition-property"></a><a id="transition-timing-function"></a>

## transition

Makes changes to the properties you choose happen gradually, instead of all at once.

<img src="../../../../images/css/reference/motion/transitions/transition.webp" alt="A clip of two cards moving to the right. With transition: none, the first moves all at once. With transition: transform 1s, the second takes one second" width="300">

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

`none` turns transitions off. Otherwise, write the parts below with spaces between them. They can go in any order,
except that of two times the first is how long the change takes, and a material comes last. Together, they make one
**transition item**. To use more than one transition item, put a comma between them.

| Part | What it does | Try |
|---|---|---|
| **Property** (optional) | chooses which property changes gradually. Write one property, `all` (what you get if you leave it out), or a shorthand, which includes every property it sets. The property has to be one that can animate. To find out, open the property from the [CSS home page](../../README.md), then look for *Animates* | `opacity 0.2s` |
| **Time** (optional) | sets how long the change takes, in seconds (`s`) or milliseconds (`ms`). Always include the unit. For a time below 1, write a `0` before the decimal point, such as `0.2s`. Without one, or with `0s`, the property changes all at once | `opacity 200ms` |
| **Delay** (optional) | sets how long to wait before the change starts. With a negative delay, the change starts right away, but partway through, as if it had already been happening for that long. If you leave out the delay, there's no wait | `opacity 0.2s 0.1s` |
| **Easing** (optional) | chooses when the change speeds up or slows down. If you leave it out, it's `ease` | `opacity 0.2s 0.1s ease-out` |
| **Material** (optional) | draws a change of picture with a shader of your own. It comes last in the item | `background-image 0.8s material(mymod:wipe)` |

These cards have a different **property** in each `transition`:

<img src="../../../../images/css/reference/motion/transitions/transition-property.webp" alt="A clip of three cards that move to the right and turn blue. With transform 1s, the card turns blue at once, then moves gradually. With background 1s, it moves at once, then turns blue gradually. With all 1s, both changes are gradual" width="300">

These have a different **time**:

<img src="../../../../images/css/reference/motion/transitions/transition-time.webp" alt="A clip of three cards moving to the right. 0.3s is the fastest, and 2s is the slowest" width="300">

And these have a different **delay**:

<img src="../../../../images/css/reference/motion/transitions/transition-delay.webp" alt="A clip of three cards that each have a 1s transition. The first starts moving straight away. The second waits for 0.5s. The third, with a delay of -0.5s, starts partway along" width="300">

**Easing** can be one of these:

| Easing | How the change happens |
|---|---|
| `linear` | stays at the same speed the whole time |
| `ease` | speeds up quickly, then slows down gently |
| `ease-in` | starts slowly, then speeds up |
| `ease-out` | starts quickly, then slows down |
| `ease-in-out` | starts and ends slowly, and is fastest in the middle |
| `cubic-bezier(x1, y1, x2, y2)` | follows a curve that you make with four numbers. `x1` and `x2` are about how much time has passed, so they have to be from `0` to `1`. `y1` and `y2` are about how much of the change has happened, so they can go outside that range. That can make the change go past its final value, then come back, as in `cubic-bezier(0.34, 1.56, 0.64, 1)` |

<img src="../../../../images/css/reference/motion/transitions/transition-easing.webp" alt="A clip of six cards moving to the right, one for each kind of easing. They all take one second, but they speed up and slow down at different times. The last goes past its final place, then comes back" width="300">

**A change can also jump, or follow straight lines.**

| Easing | How the change happens |
|---|---|
| `steps(4)` | in 4 jumps with a wait before each one, so it ends on the last jump |
| `steps(4, jump-start)` | the first jump happens straight away |
| `steps(4, jump-both)` | jumps straight away and at the end, in 5 smaller jumps |
| `steps(4, jump-none)` | no jump at either end, so 3 bigger jumps |
| `step-start`, `step-end` | one jump, at the start or at the end |
| `linear(0, 0.8 20%, 1)` | straight lines through the points you give. Each number is how much of the change has happened, and a percentage after it is when. Here, `0.8` of the change is done after a fifth of the time |

<img src="../../../../images/css/reference/motion/transitions/transition-steps.webp" alt="A clip of four cards moving to the right over one second. With steps(4) the card moves in four jumps. With steps(4, jump-start) the first jump is at once. With step-end it stays still, then jumps to the end. With linear(0, 0.8 20%, 1) it races most of the way, then creeps" width="300">

**A change can also move like a spring.** `spring()` is CrystalGUI's own easing, and no web browser has it. The
element moves as if a spring pulls it to its final value. With a bounce, it goes past that value and swings back a
few times, each swing smaller than the last. It always comes to rest by the end of the transition's time.

| Easing | How the change happens |
|---|---|
| `spring()` or `spring(0)` | moves quickly, then slows down and stops exactly on its final value, with no bounce |
| `spring(0.3)` | goes past its final value once or twice, then settles. The bounce can be from `0` to `1`: `1` swings the most |
| `spring(-0.5)` | a bounce below `0` rushes most of the way, then creeps the last part, and never goes past its final value. It can be down to `-1` |

<img src="../../../../images/css/reference/motion/transitions/transition-spring.webp" alt="A clip of four cards moving to the right over one second. With spring(0) the card stops smoothly on its place. With spring(0.3) it goes a little past its place and swings back. With spring(0.6) it swings further past and back. With spring(-0.5) it rushes most of the way, then creeps the last part without going past it" width="300">

**A spring keeps its speed when you change its target.** If a transition is still moving when its value changes
again, the new transition starts from where the element is, as every transition does. A timed one, such as `ease`,
then follows its own curve. If either the old or the new transition is a `spring()`, the element also keeps the speed
it was moving at, and turns smoothly towards its new target instead of starting again from a stop. In the clip, the mouse leaves
the card partway along, which sends it back:

<img src="../../../../images/css/reference/motion/transitions/transition-spring-interrupted.webp" alt="A clip of two cards. The mouse moves onto them and they set off to the right, then it leaves partway along, which sends them back. With ease, the card stops and starts again from a standstill. With spring(0.2), it carries on to the right, then turns and swings back to its start" width="300">

A `spring()` transition with a time of `0s` changes at once, and CrystalGUI writes a warning in the log the first time
that happens for each property.

A **material** can draw a change from one picture to another itself, instead of the fade. Here a line sweeps across
the card, and the new picture follows it:

<img src="../../../../images/css/reference/motion/transitions/transition-material.webp" alt="A clip of a blue card. The mouse glides onto it, and a leaning line sweeps across, leaving gold behind. The mouse leaves, and the line sweeps again, bringing the blue back" width="600">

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
[material()](../images/image-values.md#write-a-shader-and-its-material) shows:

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
- **It works on [background-image](../images/backgrounds.md#background-image), [overlay](../images/overlays.md#overlay), [outline](../borders/outlines.md#outline) and [mask](../images/masks-and-clipping.md#mask).** On other properties, CrystalGUI ignores the
  material. Any image works on both sides, gradients and materials included.
- **While the material loads, or if it fails,** the pictures fade into each other.

**How it combines:**

- **A property uses the first transition item that names that property, or names a shorthand that sets it.** In
  `margin 1s, margin-left 2s`, [margin-left](../layout/basics/spacing.md#margin) takes 1 second, because [margin](../layout/basics/spacing.md#margin) comes first. `all` is only used for
  properties that no other transition item includes, wherever you write `all`.
- **A rule replaces the whole value.** While you point at the card, a `transition` in `.card:hover` replaces the whole
  `transition` from `.card`.
- **CrystalGUI uses the `transition` from the style that the element is changing to.** If `.card:hover` has its own
  `transition`, CrystalGUI uses that one when you start pointing at the card. When you stop, it uses the one from
  `.card`.
- **If the property changes again partway through,** the new transition starts from the property's value at that moment,
  and takes its full time.
- **Give the property a starting value too.** If neither CSS nor Java has set the property on that element before, its
  first change happens all at once. That's why `.card` sets [opacity](../images/filters.md#opacity) in the example. **An inherited value doesn't
  count.** Once the element has had a value of its own, it can change back to an inherited one gradually, such as its
  container's [color](../text/effects.md#color).
- **If you misspell the property's name,** the change happens all at once, and the log says that no property has that
  name. If you name a property that can't animate, the log doesn't say anything.
- **If CrystalGUI can't use one transition item,** it skips the whole `transition`. The log says why, such as
  `Unexpected '200' in transition entry 'opacity 200'`.

**Default:** `none` · **Inherited:** no, so set it on the element that changes · **Animates:** no

**Used in:** [Lesson 1: Transitions: glide from one look to another](../../animations/core/01-transitions.md) and
[Lesson 3: Easing and springs: decide how a movement feels](../../animations/core/03-easing-and-springs.md)

---

## @starting-style

Gives an element a style to change **from** when it first appears. An element that has just been added, or was
`display: none`, has no earlier style, so without this a transition has nothing to start at and it appears at once.

In this clip, the card is shown while the pointer is over the dark panel. Each time, it fades in and rises:

<p><img src="../../../../images/css/reference/motion/transitions/starting-style.webp" alt="A clip of the pointer moving onto a dark panel, where a gold card fades in while rising into the middle, then disappears when the pointer leaves" width="300"></p>

```css
.card {
    display: none;
    opacity: 1;
    transform: translateY(0);
    transition: opacity 0.6s, transform 0.6s;
}

.track:hover .card {
    display: flex;
}

@starting-style {
    .card {
        opacity: 0;
        transform: translateY(30px);
    }
}
```

You can also write it inside the rule it belongs to:

```css
.card {
    opacity: 1;
    transition: opacity 0.6s;

    @starting-style {
        opacity: 0;
    }
}
```

- **Its rules are only used on that first appearance.** A later change, such as a class added to an element already
  shown, doesn't go back to it.
- **It needs a [transition](#transition)** on the properties it sets. Without one, you see no difference.
- **It's only for the way in.** For the way out, it depends on how the element goes:
  - **Your CSS hides it with `display: none`:** [transition-behavior](#transition-behavior) lets it fade out first.
  - **Your Java removes it:** call `exitOnRemove(true)` on it, and write how it leaves in a `:state(exiting)` rule.
    [Let an element finish leaving](animations.md#let-an-element-finish-leaving) shows how, and [Lesson 4: Appear and leave: animate elements as they're added and removed](../../animations/core/04-appear-and-leave.md) does both.

---

## transition-property, transition-duration, transition-timing-function and transition-delay

Each of these sets one part of [transition](#transition), for when a rule should change only that part.

Both cards have `transition: transform 0.3s`. The second also has `transition-duration: 2s`, so it makes the same move
more slowly:

<img src="../../../../images/css/reference/motion/transitions/transition-duration.webp" alt="A clip of two cards moving to the right. The first, with transition: transform 0.3s, arrives quickly. The second, which adds transition-duration: 2s, takes two seconds" width="300">

```css
.card {
    transition: transform 0.3s ease-out;
}

.card.slow {
    transition-duration: 2s;    /* still transform, still ease-out */
}
```

**Values**

| Property | What you write | Try |
|---|---|---|
| `transition-property` | a property, `all`, `none` or a shorthand | `transition-property: opacity` |
| `transition-duration` | a time, not below `0s` | `transition-duration: 2s` |
| `transition-timing-function` | one of the easings in [transition](#transition)'s tables | `transition-timing-function: linear` |
| `transition-delay` | a time. It can be negative | `transition-delay: 0.1s` |

**How it combines:**

- **They work without `transition` too.** `transition-property: opacity` with `transition-duration: 0.2s` is the same
  as `transition: opacity 0.2s`. Without a duration, nothing is gradual.
- **A `transition` that comes later takes all four back.**
- **For more than one property,** write several values with commas, such as `transition-property: opacity, transform`.
  A shorter list in another of the four starts again from its first value.

**Default:** none of them is set, so `transition` decides · **Inherited:** no · **Animates:** no

**Used in:** [Lesson 1: Transitions: glide from one look to another](../../animations/core/01-transitions.md)

---

## transition-behavior

Chooses whether a property that can't change gradually, such as `display`, takes part in a transition.

A property such as [opacity](../images/filters.md#opacity) has every value between two others. `display` doesn't: there's
nothing between `flex` and `none`. With `normal`, such a property changes at once, and a transition does nothing to it. With
`allow-discrete`, it changes halfway through the transition instead. **When one of its two values is `none`,** it waits
for the element to be visible for the whole transition: going to `none`, it changes at the end, and coming from `none`, at
the start. That's what lets a card fade out and then disappear:

<p><img src="../../../../images/css/reference/motion/transitions/behavior.webp" alt="A clip of two gold cards, each hiding when the pointer reaches the strip. With transition: opacity 0.6s, display 0.6s, the card vanishes at once, with no fade. With the same and allow-discrete after display, the card fades out and then is gone" width="570"></p>

```css
.card {
    transition: opacity 0.6s, display 0.6s allow-discrete;
}

.track:hover .card {
    opacity: 0;
    display: none;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | a property that can't change gradually changes at once | `transition-behavior: normal` |
| `allow-discrete` | it changes at the halfway point; a change to or from `none` of `display` waits for the end or comes at the start | `transition-behavior: allow-discrete` |

**How it combines:**

- **It can be a word in [transition](#transition),** as in `display 0.6s allow-discrete`. A list works as it does for the
  other parts: `transition-behavior: normal, allow-discrete`.
- **The shorthand sets it,** to `normal` for an item with no word. Set it after.
- **Of the properties that can transition, `display` is the only one that can't change gradually.**
- **A keyword against a length is a property that can't change gradually too.** `height` from `0px` to `auto` changes at
  once, unless [interpolate-size](#interpolate-size) says otherwise, or `allow-discrete` is set.

**Default:** `normal` · **Inherited:** no · **Animates:** no

---

## interpolate-size

Lets `width`, `height` and the properties like them change gradually to and from `auto`, `min-content`, `max-content` and
`fit-content`.

A drawer is `0` tall shut and as tall as what's in it open. Open means `height: auto`, and the number isn't written
anywhere. With `allow-keywords`, CrystalGUI works out how tall `auto` comes to and grows the drawer to that:

<p><img src="../../../../images/css/reference/motion/transitions/interpolate-size.webp" alt="A clip of two drawers opening and shutting when the pointer reaches the strip. With only transition: height 0.5s, the first drawer jumps open and shut. With interpolate-size: allow-keywords, the second slides open to the height of its three rows, and slides shut again" width="570"></p>

```css
:root {
    interpolate-size: allow-keywords;
}

.drawer {
    height: 0;
    overflow: hidden;
    transition: height 0.5s;
}

.drawer.open {
    height: auto;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `numeric-only` | a keyword and a length change at once | `interpolate-size: numeric-only` |
| `allow-keywords` | `auto`, `min-content`, `max-content` and `fit-content` change gradually with lengths | `interpolate-size: allow-keywords` |

**How it combines:**

- **It is inherited,** so write it on `:root` to allow it everywhere.
- **For a size changing to a keyword,** the transition waits at its starting size for one layout to measure what the keyword
  comes to, then runs in pixels. For one changing from a keyword, it starts at the size the element had.
- **The size is measured once,** so contents that change during the transition don't move where it is going. It ends as
  `auto`, which is the real size.
- **It reaches `width`, `height`, `min-width`, `max-width`, `min-height` and `max-height`** as far as they take these
  keywords. A percentage isn't a keyword: it changes as it always has.

**Default:** `numeric-only` · **Inherited:** yes · **Animates:** no

---

## calc-size()

Works out a size from what a keyword comes to. `size` is that number.

```css
.drawer {
    height: calc-size(auto, size + 20px);     /* as tall as its contents, and 20px more */
}

.panel {
    width: calc-size(fit-content, size * 2);
}
```

<p><img src="../../../../images/css/reference/motion/transitions/calc-size.webp" alt="A clip of two drawers opening when the pointer reaches the strip, with no interpolate-size. The first, with height: auto, jumps open to its three rows. The second, with calc-size(auto, size + 20px), slides open to the height of its rows and twenty pixels more" width="570"></p>

**Values**

| Part | What it is | Try |
|---|---|---|
| the first | `auto`, `min-content`, `max-content`, `fit-content`, `stretch`, or a length or a percentage | `calc-size(auto, size)` |
| the second | a sum with `size` in it, with `+`, `-`, `*` and `/`, and lengths and percentages. `size` is the first part, in pixels | `calc-size(auto, size / 2)` |

**How it combines:**

- **A box is laid out as its first part, then set to what the sum comes to.** A box that is left alone keeps its size, and one
  whose contents change is worked out again.
- **It changes gradually to a length or to another `calc-size()`,** without [interpolate-size](#interpolate-size), since it
  names the number itself. To or from a plain keyword is `interpolate-size`'s.
- **With a length or a percentage first,** it is a length or a percentage worked out at once.
- **It is for sizes:** the properties that take `auto` and its relatives.

**Used in:** no guides at the moment

---

## Hear about a transition from Java

An element's `onTransition` tells you about each transition on it, the way `onAnimation` does for animations:

```java
panel.onTransition.connect(event -> {
    if (event.property().equals("opacity") && event.phase() == TransitionPhase.END) panel.removeSelf();
});
```

`TransitionPhase` is `RUN`, `START`, `END` or `CANCEL`, and the web's names are `transitionrun`, `transitionstart`,
`transitionend` and `transitioncancel`:

| Phase | When |
|---|---|
| `RUN` | the transition is made, before its delay |
| `START` | the delay is over and the value starts to change |
| `END` | it has reached its end value |
| `CANCEL` | it was turned around or replaced, or the property stopped being transitioned, or the element left the document |

- **A transition turned around** is cancelled and a new one runs from where the value is now, so you get `CANCEL`, then `RUN`.
- **A transition with no delay** sends `RUN` and `START` together.

To hold a transition, seek it, or cancel it, see the [Web Animations API](web-animations-api.md): a transition is an
`Animation` there.
