---
title: Effects and movement
description: Every value for glass, fading, moving, turning, resizing and animating elements with CSS.
sidebar_position: 10
kind: reference
---

# Effects and movement

These properties put glass behind a page, fade, move or turn elements, and make changes happen gradually.

| Property | What it does |
|---|---|
| [`backdrop-filter`](#backdrop-filter) | changes what you see through a page, such as blurring it like frosted glass |
| [`opacity`](#opacity) | makes an element and the elements inside it see-through |
| [`transform`](#transform) | moves, resizes, turns or slants an element without moving the elements around it |
| [`transform-origin`](#transform-origin) | sets the point that an element turns and resizes around |
| [`transition`](#transition) | makes a change happen gradually |
| [`will-change`](#will-change) | makes an element that moves a lot cheaper to draw |

In the examples, `.page` is a page that fills its window, and `.card` is an element inside one. **An amount** is a number
such as `0.5`. **An angle** is a number followed by `deg` (360 in a full turn), `turn`, `rad` or `grad`. For other units
and colours, see [Units, colours and shorthands](units-and-colours.md).

## backdrop-filter

Changes how the view behind an element looks, without changing the element itself.

```css
.page {
    width: 100%;
    height: 100%;
    background: #161a2399;
    backdrop-filter: blur(8px) saturate(1.25);
}
```

Here, the filter blurs what's behind the window and makes its colours stronger. The page's see-through background is
drawn on top, followed by the elements on the page. **A solid background hides the glass completely.**

**Where it works in an app:** the element has to be the page that's showing, and it has to fill its whole window or game
screen.

- **In a window,** the filter covers the whole window. The title bar draws its own glass on top, so it looks the same as
  usual.
- **On a game screen,** the app also needs `.screen(s -> s.fills())`. Without it, CrystalGUI puts the page in the middle
  and its filter doesn't reach the screen.
- **On any other element in the app,** you get a flat colour instead: the one in [`fallback()`](#the-fallback-colour),
  or `#2b2d30` if you don't set one.

An element that uses `backdrop-filter` also becomes a [stacking context](position-and-stacking.md).

**Presets.** These seven filters are ready to copy. In Java, they're constants in `CgBackdropFilter`, such as
`CgBackdropFilter.FROSTED`. **CSS doesn't know their names**, so use the full value instead.

*Default* has a small blur, a dark tint and fine grain. Its edges bend what's behind them, and catch the light.

```css
backdrop-filter: blur(4px) saturate(1.35) tint(#2b2d3066) bezel(8px) ior(1.5) specular(1) glow(0.1) edge(0.25) edge-width(3px) rim-ambient(0.5) chromatic(0.2) noise(0.04);
```

*Clear* has no blur or tint. Its edges gently bend what's behind them, and catch a little light.

```css
backdrop-filter: bezel(10px) ior(1.35) specular(0.6) glow(0.05) edge(0.25) edge-width(3px) rim-ambient(0.5);
```

*Frosted* has a wide blur, a light white tint, a faint light along its edges and fine grain. Its `ior`, `glow` and
`chromatic` don't do anything, because it has no `bezel`.

```css
backdrop-filter: blur(8px) saturate(1.2) tint(#ffffff1f) ior(1.5) specular(0.3) glow(0.1) edge(0.25) edge-width(3px) rim-ambient(0.5) chromatic(0.2) noise(0.05);
```

*Liquid* has a little blur, strong colours, a very light white tint and fine grain. Its wide, bright edges bend what's
behind them, and split its colours slightly.

```css
backdrop-filter: blur(1.3333334px) saturate(1.8) tint(#ffffff14) bezel(20px) ior(1.6) specular(1.2) glow(0.2) edge(0.4) edge-width(3px) rim-ambient(0.5) chromatic(0.25) noise(0.02);
```

*Acrylic* has a wide blur, strong colours, a dark tint and fine grain. What's behind it moves slightly towards the
tint's brightness.

```css
backdrop-filter: blur(10px) saturate(1.5) luminosity(0.1) tint(#1f1f2340) noise(0.03);
```

*Mica* has the widest blur, and a dark tint that covers most of what's behind it. It also moves what's behind it a long
way towards the tint's brightness.

```css
backdrop-filter: blur(13.333333px) saturate(1.2) luminosity(0.55) tint(#202124bf);
```

*Prism* has almost no blur and no tint. Its edges strongly bend what's behind them, and split its colours apart.

```css
backdrop-filter: blur(0.33333334px) saturate(1.2) bezel(16px) ior(1.9) specular(0.5) glow(0.05) edge(0.25) edge-width(3px) rim-ambient(0.5) chromatic(1.6);
```

**Values**

`none` turns the filter off. Otherwise, write one or more of these functions, with spaces between them. Any function you
leave out has no effect. An amount can also be a percentage, so `140%` is the same as `1.4`.

### Blur and colour functions

| Function | What it does | Try |
|---|---|---|
| `blur(length)` | softens what's behind the element. A bigger length blurs it more, and `0` or less doesn't blur it. Use `px`: `em` doesn't work here | `blur(8px)` |
| `brightness(amount)` | makes it darker or brighter. `0` is black, `1` is unchanged, and more than `1` is brighter | `brightness(0.7)` |
| `contrast(amount)` | changes the difference between dark and light. `0` is flat grey, `1` is unchanged, and more than `1` makes it stronger | `contrast(1.3)` |
| `saturate(amount)` | changes how strong the colours are. `0` is grey, `1` is unchanged, and more than `1` makes them stronger | `saturate(1.4)` |
| `grayscale(amount)` | takes colour away, from `0` (none) to `1` (all of it) | `grayscale(1)` |
| `sepia(amount)` | adds an old-photo brown, from `0` (none) to `1` (full) | `sepia(0.6)` |
| `invert(amount)` | swaps each colour for its opposite, from `0` (none) to `1` (fully swapped). `0.5` makes every colour the same grey | `invert(1)` |
| `hue-rotate(angle)` | moves every colour around the colour wheel. A number with no unit counts as degrees | `hue-rotate(90deg)` |
| `tint(colour)` | puts a colour over what's behind the element. A solid colour hides it completely, so use a see-through one | `tint(#1f1f2366)` |
| `luminosity(amount)` | changes its brightness to match the tint's, but keeps its hue. It goes from `0` (none) to `1` (full). Without a `tint()`, it makes every colour darker | `luminosity(0.5) tint(#1f1f2366)` |
| `opacity(amount)` | is allowed, but **doesn't change how glass looks**. Use a more or less see-through `background` or `tint()` instead | |

For `brightness`, `contrast` and `saturate`, any amount below `0` counts as `0`. For functions that go from `0` to `1`,
any amount outside that range counts as the nearest end.

### Glass edge and grain functions

Most of these depend on another function, so on their own they might do nothing.

| Function | What it does | Needs | Try |
|---|---|---|---|
| `bezel(length)` | sets how far the edge effect reaches in from the sides. In that area, the blur fades away towards the edge, and what's behind is sharp at the very edge | | `blur(8px) bezel(12px)` |
| `ior(amount)` | sets how strongly the edge bends what's behind it. `1` or less doesn't bend it, and `1.5` is about as strong as real glass | `bezel` | `bezel(12px) ior(1.5)` |
| `chromatic(amount)` | splits the colours of what's behind the bent edge. A bigger amount moves them further apart | `bezel`, and an `ior` above `1` | `bezel(12px) ior(1.5) chromatic(1)` |
| `specular(amount)` | sets how bright `glow` and `edge` are. At `0`, neither of them shows | `edge`, or `glow` with a `bezel` | `specular(1) edge(0.5) edge-width(2px)` |
| `glow(amount)` | adds a soft light across the bezel. It's brightest at the top-left and bottom-right corners, and fades away from the edge | `specular` and `bezel` | `bezel(12px) specular(1) glow(0.4)` |
| `edge(amount)` | adds a bright line along the edge | `specular` | `specular(1) edge(0.5) edge-width(2px)` |
| `edge-width(length)` | sets how wide that line is. Without it, the line is less than one pixel wide | `specular` and `edge` | `specular(1) edge(0.5) edge-width(4px)` |
| `rim-ambient(amount)` | sets how evenly that line is lit. At `0`, it's brightest at the top-left and bottom-right corners, and dark at the other two. At `1`, it's the same all the way round | `specular` and `edge` | `specular(1) edge(0.5) edge-width(2px) rim-ambient(1)` |
| `noise(amount)` | adds fine grain, like a rough surface. Bigger amounts make it rougher | | `noise(0.05)` |

Use `px` for each length. Any length or amount below `0` counts as `0`, and an `ior` below `1` counts as `1`.
`rim-ambient` can't go above `1`. The glass follows the element's `border-radius`, so its edge effects follow any round
corners. In a window, it follows the window's corners instead.

This uses most of them together, for a full glass edge:
`bezel(12px) ior(1.5) specular(1) glow(0.15) edge(0.3) edge-width(2px) rim-ambient(0.5)`.

### The fallback colour

`fallback(colour)` sets the flat colour that's drawn when the glass can't be. That includes any element in an app that
isn't a page filling its window or screen. Without it, the colour is `#2b2d30`. Try `blur(8px) fallback(#2b2118)`.

**How it combines:** the colour functions are applied from left to right. A `blur` gives the same result wherever you put
it, but it can't go after `luminosity`. The light from `glow` and `edge` is added after the colour functions, then the
`noise`.

- **The order of colour functions matters.** `grayscale(1) tint(#ffd25780)` makes every colour grey, then puts gold over
  it. `tint(#ffd25780) grayscale(1)` adds the gold first, then turns that grey too.
- **The order of the glass edge and grain functions doesn't matter**, and neither does where `fallback` goes. If you use
  one of these twice, the last one counts.
- **Two blurs join into a bigger one**, but their lengths don't add up. `blur(3px) blur(4px)` is the same as `blur(5px)`.
- **You can use `luminosity` once, after any blur.** If you use it twice, or put a blur after it, the whole filter is
  skipped. If you use more than one `tint`, they all show, but `luminosity` uses the last one's brightness, wherever
  it's written.
- **In `tint` and `fallback`, don't put spaces inside a colour.** `tint(rgba(255,0,0,0.5))` works. With a space after
  each comma, that function is ignored, and the log doesn't mention it unless the whole filter is skipped too. Hex
  colours and colour names don't have spaces, so they always work.
- **If CrystalGUI doesn't know a function's name, it ignores that function** and uses the rest. The game's log says so
  with a line like `Unknown backdrop-filter function sparkle() — ignored`. If it can't use any of the functions, it
  skips the whole filter.

**Default:** `none` · **Inherited:** no · **Animates:** no

**Used in:** [Make frosted glass](../styling/frosted-glass.md)

## opacity

Makes an element and all the elements inside it see-through.

```css
.card {
    opacity: 0.6;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| A number | `0` is invisible, `1` is solid, and the numbers in between are see-through. Any number below `0` counts as `0`, and any number above `1` counts as `1`. You can't use a percentage | `opacity: 0.6` |

At `0`, an element isn't drawn, but **it still takes up space, and players can still click it**. To remove it completely,
use [`display: none`](position-and-stacking.md#display).

**How it combines:** an element's opacity is multiplied by its parent's. If both use `0.5`, the child looks as
see-through as `0.25`.

- **An element and its children fade as one picture**, so where they overlap, you can't see one through another.
- **To fade only the background,** use a see-through colour such as `#2b211899`. The text stays solid.
- Any opacity below `1` makes the element a [stacking context](position-and-stacking.md).

**Default:** `1` · **Inherited:** no, but it fades the elements inside too · **Animates:** yes

**Used in:** [Fade, move, turn and scale elements](../styling/fade-move-and-turn.md)

## transform

Moves, resizes, turns or slants an element and all the elements inside it, without moving the elements around it.

```css
.card {
    transform: translate(0, -4px) rotate(3deg);
}
```

This moves the card up `4px` and turns it slightly clockwise. The space it left stays empty, and no other element moves
into it. Clicks follow the card to where you see it.

**Values**

`none` leaves the element as it is. Otherwise, write one or more of these functions, with spaces between them:

| Function | What it does | Try |
|---|---|---|
| `translate(x, y)` | moves it right by `x` and down by `y`. Use a negative number to move it left or up. If you leave `y` out, it's `0` | `translate(10px, -4px)` |
| `translateX(x)`, `translateY(y)` | moves it in only one direction | `translateY(-4px)` |
| `scale(x, y)` | makes it `x` times as wide and `y` times as tall. If you leave `y` out, it's the same as `x`. `1` is its normal size, `0` is nothing, and a negative number flips it | `scale(1.1)` |
| `scaleX(x)`, `scaleY(y)` | changes only its width or height | `scaleX(1.5)` |
| `rotate(angle)` | turns it clockwise. Use a negative angle to turn it the other way | `rotate(45deg)` |
| `skew(x, y)` | slants it by two angles. A positive `x` slides its top to the left and its bottom to the right. A positive `y` slides its left side up and its right side down. If you leave `y` out, it's `0` | `skew(10deg)` |
| `skewX(x)`, `skewY(y)` | slants it in only one direction | `skewX(10deg)` |

- **Distances** use `px` or `%`. A percentage is part of the element's own size, so `translateX(100%)` moves it right by
  its whole width. You can't use `em`.
- **`scale` uses plain numbers,** not percentages.
- **Angles need a unit,** except for `0`.
- **Use a comma between the numbers inside a function,** and a space between functions. If CrystalGUI can't use one of
  the functions, the whole transform is skipped.

**How it combines:** each function changes the directions and size that the next one uses, so order matters:

| Value | What happens |
|---|---|
| `translate(20px) scale(2)` | moves `20px` to the right, then doubles in size there |
| `scale(2) translate(20px)` | doubles in size, so the move doubles too. It ends up `40px` to the right |
| `rotate(90deg) translate(20px)` | turns first, so *right* now points down. It ends up `20px` lower |

- **A rule replaces the whole value.** If `.card` uses `rotate(3deg)` and `.card:hover` uses `scale(1.1)`, the card
  straightens up while you point at it. To keep both, use `scale(1.1) rotate(3deg)` in the hover rule.
- **An element moves with its parent.** If both have a transform, the parent's moves, turns and resizes the child
  after the child's own transform.
- Any value except `none` makes the element a [stacking context](position-and-stacking.md), even one that looks the
  same, like `scale(1)`.

**Default:** `none` · **Inherited:** no, but it moves the elements inside too · **Animates:** yes

To change smoothly, both transforms need the same functions in the same order. `scale(1)` to `scale(1.1)` works, but
`none` to `scale(1.1)` doesn't, because `none` has no functions. It switches halfway through the change instead.
`translateX` and `translateY` count as `translate`, and `scale` and `skew` work the same way. Each distance also has to
use the same unit at both ends. That includes one you leave out, which counts as `0px`, and so does a plain `0`.

**Used in:** [Fade, move, turn and scale elements](../styling/fade-move-and-turn.md)

## transform-origin

Sets the point that [`transform`](#transform) turns, resizes and slants an element around.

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
| `left`, `right` | puts the point on that side. `center` puts it in the middle | `transform-origin: left` |
| `top`, `bottom` | puts the point along the top or bottom. `center` puts it in the middle | `transform-origin: bottom` |
| A length or percentage | measures across from the left, then down from the top. Percentages are part of the element's own size. You can use `0` without a unit, but you can't use `em` | `transform-origin: 20px 100%` |

With one value, the other direction is `center`. `top` and `bottom` go up and down, and any other single value goes
across. With two values, `left` and `right` always go across, and `top` and `bottom` always go up and down. The order
doesn't matter when you use one of these words: `top left` and `left top` are the same. With two lengths, two
percentages, or one of each, the first goes across and the second goes down. You can't use two values for the same
direction, such as `left right`, or add a third.

**How it combines:** `transform-origin` is a shorthand. Each time you use it, it sets both directions. You can't set
them separately, because CrystalGUI's names for them (`transform-origin-x` and `transform-origin-y`) don't work in CSS.

- It doesn't do anything unless the element has a `transform`.
- It doesn't change how far `translate` moves the element, only the point that `rotate`, `scale` and `skew` work
  around.

**Default:** `50% 50%`, the middle of the element · **Inherited:** no · **Animates:** yes. Both directions change smoothly
if each one uses the same unit before and after

**Used in:** [Fade, move, turn and scale elements](../styling/fade-move-and-turn.md)

## transition

Makes changes to the properties you choose happen gradually, instead of all at once.

```css
.card {
    opacity: 0.7;
    transition: opacity 0.2s ease-out;
}

.card:hover {
    opacity: 1;
}
```

When you point at the card, it takes 0.2 seconds to become solid. It takes the same time to fade again when you move
away.

**Values**

`none` turns transitions off. Otherwise, write these parts **in this order**, with spaces between them. To animate more
than one property, put a comma between each set of parts.

| Part | What it does | Try |
|---|---|---|
| **Property** | chooses what changes gradually. It can be one property, a shorthand for every property it sets, or `all`. It needs to be a property that can animate, which its entry says under *Animates* | `opacity 0.2s` |
| **Time** | sets how long the change takes, in seconds (`s`) or milliseconds (`ms`). It needs a unit, and a number below 1 needs a `0` first, such as `0.2s`. With `0s` or less, it changes at once | `opacity 200ms` |
| **Delay** (optional) | waits before starting. A negative delay starts right away, as if the change had already been going for that long. If you leave it out, there's no delay | `opacity 0.2s 0.1s` |
| **Easing** (optional) | chooses how the speed changes along the way. If you leave it out, it's `ease` | `opacity 0.2s 0.1s ease-out` |

**Easing** can be one of these:

| Easing | How it moves |
|---|---|
| `linear` | at the same speed all the way |
| `ease` | speeds up quickly, then slows down gently |
| `ease-in` | starts slowly, then speeds up |
| `ease-out` | starts quickly, then slows down |
| `ease-in-out` | starts and ends slowly, and is fastest in the middle |
| `cubic-bezier(x1, y1, x2, y2)` | follows a curve you make yourself. Keep `x1` and `x2` between `0` and `1`, because they're about time. `y1` and `y2` can go outside that range to make a change go past its end and come back, like `cubic-bezier(0.34, 1.56, 0.64, 1)` |

**How it combines:**

- **A property uses the first entry that names it, or that names a shorthand for it.** In `margin 1s, margin-left 2s`,
  `margin-left` takes 1 second, because `margin` comes first. `all` only applies to properties that no other entry
  covers, wherever you put it.
- **A rule replaces the whole value.** If `.card:hover` has a `transition`, it replaces the whole one from `.card`.
- **The new look's `transition` is used for the change.** So if `.card:hover` has its own, that's used when you point
  at the card, and the one on `.card` is used when you move away.
- **If the property changes again partway through,** the new transition starts from how the element looks at that moment,
  and takes its full time.
- **Give the property a starting value too.** If nothing has ever set that property on the element, its first change
  happens at once. In the example, that's why `.card` has its own `opacity`.
- **CrystalGUI doesn't check the property's name.** If it's misspelled, or it can't animate, the change happens at once,
  and the log doesn't say why.
- If one entry is wrong, the whole `transition` is skipped. The log says what's wrong, such as `Transition entry 'opacity'
  is missing a duration`.

**Default:** `none` · **Inherited:** no, so set it on the element that changes · **Animates:** no

**Used in:** [Animate a style change](../styling/animate-a-style-change.md)

## will-change

Tells CrystalGUI that an element will move a lot, so it can keep a picture of it and move that instead.

```css
.card {
    will-change: transform;
}
```

CrystalGUI draws the card into a picture. While its contents stay the same, moving the card only moves that picture, so
the contents don't have to be drawn again. **It doesn't change how the card looks, or make it move by itself.**

**Values**

`auto` does nothing special. Otherwise, write one or more of these, with commas between them:

| Value | What it does | Try |
|---|---|---|
| `transform` | keeps a picture of the element, so it's cheaper to move. It also makes the element a [stacking context](position-and-stacking.md) | `will-change: transform` |
| `opacity` | makes the element a stacking context, and does nothing else | `will-change: opacity` |
| `scroll-position` | is allowed, but does nothing | `will-change: scroll-position` |

Any other name is ignored, and the log doesn't mention it.

**How it combines:** you can use these in any order, so `transform, opacity` and `opacity, transform` are the same.

- If an element inside it changes, its picture has to be drawn again. This helps most when an element moves a
  lot but its contents stay the same.
- It keeps a picture for each element, and each one uses graphics memory. Only use it for elements that move a lot.
- **It doesn't keep a picture of an element that has `backdrop-filter`, or that has an element with it inside.** That
  kind of glass has to be drawn with whatever's behind it. This doesn't apply to the glass on a page that fills its
  window, because the window draws it instead.

**Default:** `auto` · **Inherited:** no · **Animates:** no

**Used in:** [Fade, move, turn and scale elements](../styling/fade-move-and-turn.md)
