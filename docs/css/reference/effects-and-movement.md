---
title: Effects and movement
description: Every value for glass, fading, moving, turning, resizing and animating elements with CSS.
sidebar_position: 10
kind: reference
---

# Effects and movement

These properties can blur the game behind a page, like frosted glass does. They can also make elements see-through,
move, resize or turn them, and make style changes happen gradually.

| Property | What it does |
|---|---|
| [`backdrop-filter`](#backdrop-filter) | blurs, recolours or bends what players see behind an element, like glass |
| [`opacity`](#opacity) | makes an element and the elements inside it see-through |
| [`transform`](#transform) | moves, resizes, turns or slants an element without moving the elements around it |
| [`transform-origin`](#transform-origin) | sets the point that an element turns, resizes and slants around |
| [`transition`](#transition) | makes a change to an element's style happen gradually |
| [`will-change`](#will-change) | makes moving an element less work for the game |

In the examples, `.page` is a page that fills its window, and `.card` is an element inside a page.

- **An amount** is a number, such as `0.5`.
- **An angle** is a number and a unit: `deg` (degrees, 360 in a full turn), `turn` (full turns), `rad` (radians) or
  `grad` (gradians, 400 in a full turn).
- **Solid** means you can't see through a colour or an element at all. **See-through** means you can see at least partly
  through it.
- **A [stacking context](position-and-stacking.md)** is an element whose contents are layered as one group. Elements
  outside the group can be in front of it or behind it, but not between its contents.

For lengths and colours, see [Units, colours and shorthands](units-and-colours.md).

## backdrop-filter

Changes how an element's backdrop looks, without changing the element itself. The **backdrop** is whatever is behind the
element, such as the game, other windows or other elements.

```css
.page {
    width: 100%;
    height: 100%;
    background: #161a2399;
    backdrop-filter: blur(8px) saturate(1.25);
}
```

Here, the filter blurs the backdrop and makes its colours stronger. The changed backdrop is called **glass**. The page's
see-through background is drawn on top of the glass, then the elements on the page are drawn on top of the background.
**A solid background hides the glass completely.**

**What it changes in an app** depends on which element has `backdrop-filter`:

- **An open page that fills its window:** the filter changes the game, and any other windows behind this one. The glass
  covers the whole window. The title bar draws its own glass on top, so the title bar looks the same as usual.
- **An open page that fills its game screen,** where the app opens like Minecraft's inventory instead of in a window:
  the filter changes the game. The app needs `.screen(s -> s.fills())`. Without `.fills()`, CrystalGUI puts the page in
  the middle of the screen, so the page doesn't fill it.
- **Any other element in a window or game screen,** such as a panel, or a page that doesn't fill the window or game
  screen: the filter changes whatever the app has drawn behind that element, such as an image. The filter can't change
  the game or other windows, because CrystalGUI draws the app into a picture of its own, without them. Where the app has
  drawn nothing behind the element, the filter has nothing to blur or recolour. There, you can see the window's
  background, the page's glass or the game through the element, and any `tint()` is drawn over them.
- **An element in a popup,** which opens in front of the page, like a menu: the filter changes whatever the app's popups
  have drawn behind that element. Where they've drawn nothing, you get the [fallback colour](#the-fallback-colour).

Using `backdrop-filter` also makes the element a stacking context.

**Presets.** These seven filters are ready to copy. In Java, `CgBackdropFilter` is the class for this property's values.
It has a constant for each preset, with the preset's name in capital letters. For example, *Frosted* is
`CgBackdropFilter.FROSTED`. **CSS doesn't know the presets' names**, so copy a preset's full value instead. The
descriptions use these words:

- **Tint:** a colour drawn over the backdrop.
- **Grain:** a fine, speckled texture.
- **Bezel:** a strip along the inside of the glass's edges. It can bend the backdrop, like the edges of real glass, and
  have a soft glow.
- **Coloured fringes:** thin strips of red, green and blue. They appear where the bezel bends the backdrop and pulls its
  colours apart.
- **Edge line:** a bright line along the outer edge of the glass.

*Default* has a small blur, stronger colours, a dark tint and grain. Its bezel bends the backdrop, with faint coloured
fringes and a soft glow. It also has an edge line.

```css
backdrop-filter: blur(4px) saturate(1.35) tint(#2b2d3066) bezel(8px) ior(1.5) specular(1) glow(0.1) edge(0.25) edge-width(3px) rim-ambient(0.5) chromatic(0.2) noise(0.04);
```

*Clear* has no blur, tint or grain. Its bezel bends the backdrop gently, and has a faint glow. It also has a faint edge
line.

```css
backdrop-filter: bezel(10px) ior(1.35) specular(0.6) glow(0.05) edge(0.25) edge-width(3px) rim-ambient(0.5);
```

*Frosted* has a large blur, slightly stronger colours, a light white tint, a faint edge line and grain. Its `ior`,
`glow` and `chromatic` have no effect, because *Frosted* has no `bezel`.

```css
backdrop-filter: blur(8px) saturate(1.2) tint(#ffffff1f) ior(1.5) specular(0.3) glow(0.1) edge(0.25) edge-width(3px) rim-ambient(0.5) chromatic(0.2) noise(0.05);
```

*Liquid* has a very small blur, much stronger colours, a very light white tint and a little grain. Its bezel is the
widest of the seven. The bezel bends the backdrop, with faint coloured fringes, and has the brightest glow of the seven.
Its edge line is the brightest too.

```css
backdrop-filter: blur(1.3333334px) saturate(1.8) tint(#ffffff14) bezel(20px) ior(1.6) specular(1.2) glow(0.2) edge(0.4) edge-width(3px) rim-ambient(0.5) chromatic(0.25) noise(0.02);
```

*Acrylic* has a large blur, stronger colours, a dark tint and a little grain. It also moves the backdrop's brightness
slightly closer to the tint's brightness.

```css
backdrop-filter: blur(10px) saturate(1.5) luminosity(0.1) tint(#1f1f2340) noise(0.03);
```

*Mica* has the largest blur, slightly stronger colours, and a dark tint that hides most of the backdrop. It also moves
the backdrop's brightness much closer to the tint's brightness.

```css
backdrop-filter: blur(13.333333px) saturate(1.2) luminosity(0.55) tint(#202124bf);
```

*Prism* has almost no blur, slightly stronger colours, and no tint or grain. Its bezel bends the backdrop strongly, with
the clearest coloured fringes of the seven. It also has a faint glow and a faint edge line.

```css
backdrop-filter: blur(0.33333334px) saturate(1.2) bezel(16px) ior(1.9) specular(0.5) glow(0.05) edge(0.25) edge-width(3px) rim-ambient(0.5) chromatic(1.6);
```

**Values**

`none` turns the filter off. Otherwise, write one or more of these functions, with spaces between them. You can leave
out any function you don't need. An amount can also be a percentage, so `140%` is the same as `1.4`.

### Blur and colour functions

These functions blur the backdrop, or change its brightness and colours.

| Function | What it does | Try |
|---|---|---|
| `blur(length)` | softens the backdrop. A bigger length makes the backdrop blurrier, and `0` or less doesn't blur it. Use `px` for the length, because `em` doesn't work here | `blur(8px)` |
| `brightness(amount)` | makes the backdrop darker or brighter. `0` makes it black, `1` leaves it unchanged, and more than `1` makes it brighter | `brightness(0.7)` |
| `contrast(amount)` | changes the difference between the backdrop's dark and light areas. `0` makes the whole backdrop the same grey, `1` leaves it unchanged, and more than `1` makes the difference bigger | `contrast(1.3)` |
| `saturate(amount)` | changes how strong the backdrop's colours are. `0` makes them grey, `1` leaves them unchanged, and more than `1` makes them stronger | `saturate(1.4)` |
| `grayscale(amount)` | turns the backdrop's colours grey, from `0` (unchanged) to `1` (completely grey) | `grayscale(1)` |
| `sepia(amount)` | makes the backdrop's colours brownish, like an old photo, from `0` (unchanged) to `1` (the full effect) | `sepia(0.6)` |
| `invert(amount)` | swaps each of the backdrop's colours for its opposite, from `0` (unchanged) to `1` (completely swapped). `0.5` makes every colour the same grey | `invert(1)` |
| `hue-rotate(angle)` | moves each of the backdrop's colours around the colour wheel, so red can become green or blue. An angle with no unit is in degrees | `hue-rotate(90deg)` |
| `tint(colour)` | draws a tint over the backdrop. A solid colour hides the backdrop completely, so use a see-through colour | `tint(#1f1f2366)` |
| `luminosity(amount)` | moves the backdrop's brightness towards the tint's brightness, but keeps the backdrop's hue, such as red or blue. It goes from `0` (unchanged) to `1` (the tint's brightness). Without a `tint()`, it makes the backdrop darker | `luminosity(0.5) tint(#1f1f2366)` |
| `opacity(amount)` | is allowed, but **has no effect on the glass at the moment**. To show more or less of the backdrop, make the `background` or `tint()` more or less see-through | |

For `brightness`, `contrast` and `saturate`, any amount below `0` counts as `0`. For functions that go from `0` to `1`,
any amount below `0` counts as `0`, and any amount above `1` counts as `1`.

### Bezel, light and grain functions

These functions add a bezel, a glow, an edge line or grain to the glass, or change how those look. Most of them only
have an effect together with others. The *Needs* column shows which functions each one needs. If that column is empty,
the function works by itself.

| Function | What it does | Needs | Try |
|---|---|---|---|
| `bezel(length)` | adds a bezel, and sets how wide it is. Across the bezel, the blur fades away towards the edge of the glass. At the very edge, the backdrop is completely sharp | | `blur(8px) bezel(12px)` |
| `ior(amount)` | sets how strongly the bezel bends the backdrop. `1` or less doesn't bend it, and `1.5` bends it about as much as real glass does | `bezel` | `bezel(12px) ior(1.5)` |
| `chromatic(amount)` | adds coloured fringes where the bezel bends the backdrop. A bigger amount makes the fringes wider | `bezel`, and an `ior` above `1` | `bezel(12px) ior(1.5) chromatic(1)` |
| `specular(amount)` | sets how bright the light from `glow` and `edge` is. At `0`, you can't see the glow or the edge line | `edge`, or `glow` with a `bezel` | `specular(1) edge(0.5) edge-width(2px)` |
| `glow(amount)` | adds a soft light to the bezel. It's brightest at the glass's top-left and bottom-right corners. From the edge of the glass, the light fades towards the middle | `specular` and `bezel` | `bezel(12px) specular(1) glow(0.4)` |
| `edge(amount)` | adds an edge line, and sets how bright it is | `specular` | `specular(1) edge(0.5) edge-width(2px)` |
| `edge-width(length)` | sets how wide the edge line is. Without `edge-width`, the line is less than one pixel wide | `specular` and `edge` | `specular(1) edge(0.5) edge-width(4px)` |
| `rim-ambient(amount)` | sets how evenly the edge line is lit. At `0`, the line is brightest at the top-left and bottom-right corners, and dark at the top-right and bottom-left corners. At `1`, the whole line is equally bright | `specular` and `edge` | `specular(1) edge(0.5) edge-width(2px) rim-ambient(1)` |
| `noise(amount)` | adds grain to the glass. A bigger amount makes the grain stronger | | `noise(0.05)` |

Use `px` for each length. Any length or amount below `0` counts as `0`, except that an `ior` below `1` counts as `1`. A
`rim-ambient` above `1` counts as `1`. If the element has round corners from `border-radius`, the glass, the bezel and
the edge line have them too. If the element is an open page that fills its window, they follow the window's corners
instead.

This filter uses most of these functions together:
`bezel(12px) ior(1.5) specular(1) glow(0.15) edge(0.3) edge-width(2px) rim-ambient(0.5)`.

### The fallback colour

`fallback(colour)` sets the flat colour that CrystalGUI uses where there's nothing for the glass to show. For an open
page that fills its window, that's in small pictures of the window, such as its taskbar preview. For an element in a
popup, it's wherever the app's popups have drawn nothing behind that element. Other glass in an app doesn't use this
colour. Without `fallback()`, the colour is `#2b2d30`. Try `blur(8px) fallback(#2b2118)`.

**How it combines:** CrystalGUI applies the colour functions from left to right. A `blur` gives the same result wherever
you write it, but you can't write it after `luminosity`. After the colour functions, CrystalGUI adds the light from
`glow` and `edge`, then the grain from `noise`.

- **The order of colour functions matters.** `grayscale(1) tint(#ffd25780)` makes the backdrop grey, then draws a gold
  tint over it. `tint(#ffd25780) grayscale(1)` draws the gold tint first, then makes both the backdrop and the tint
  grey.
- **The order of the bezel, light and grain functions doesn't matter**, and you can write `fallback` anywhere. If you
  write one of these functions twice, including `fallback`, CrystalGUI uses the last one.
- **Two blurs make one bigger blur**, but you can't add their lengths together. `blur(3px) blur(4px)` is the same as
  `blur(5px)`.
- **You can use `luminosity` once, after every `blur`.** If you use `luminosity` twice, or write a `blur` after it,
  CrystalGUI skips the whole filter. If you use more than one `tint`, CrystalGUI draws all of them. `luminosity` uses
  the brightness of the last `tint`, even if you write that `tint` after `luminosity`.
- **At the moment, you can't put spaces inside a colour in `tint` or `fallback`.** `tint(rgba(255,0,0,0.5))` works, but
  with a space after each comma, CrystalGUI ignores the whole `tint` or `fallback`. The log only mentions the problem if
  CrystalGUI has to skip the whole filter. Hex colours and colour names always work, because they don't have spaces.
- **If CrystalGUI doesn't know a function's name, it ignores that function** and uses the rest of the filter. The game's
  log shows a message like `Unknown backdrop-filter function sparkle() — ignored`. If CrystalGUI can't use any of the
  filter's functions, it skips the whole filter.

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
| A number | `0` makes the element invisible, and `1` doesn't make it see-through at all. The numbers in between make it partly see-through. Any number below `0` counts as `0`, and any number above `1` counts as `1`. You can't use a percentage | `opacity: 0.6` |

At `0`, CrystalGUI doesn't draw the element, but **the element still takes up space, and players can still click it**.
To hide an element so that it doesn't take up space and players can't click it, use
[`display: none`](position-and-stacking.md#display).

**How it combines:** CrystalGUI multiplies an element's `opacity` by its parent's `opacity`. If both are `0.5`, the
child looks the same as an element with an `opacity` of `0.25`.

- **An element and the elements inside it become see-through together, as one picture.** Where two of them overlap, you
  can't see one through the other.
- **To make only the background see-through,** give `background` a see-through colour, such as `#2b211899`. This doesn't
  change the element's text.
- Any `opacity` below `1` makes the element a stacking context.

**Default:** `1` · **Inherited:** no, but it makes the elements inside see-through too · **Animates:** yes

**Used in:** [Fade, move, turn and scale elements](../styling/fade-move-and-turn.md)

## transform

Moves, resizes, turns or slants an element and all the elements inside it, without moving the elements around it.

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

**How it combines:** a function can change the direction or distance that later functions move the element, so their
order matters:

| Value | What happens |
|---|---|
| `translate(20px) scale(2)` | the element moves `20px` to the right, then doubles in size there |
| `scale(2) translate(20px)` | the element doubles in size, and so does the distance it moves. It moves `40px` to the right |
| `rotate(90deg) translate(20px)` | the element turns first, so its *right* now points down. It moves `20px` down |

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

- `transform-origin` has no effect unless the element has a `transform`.
- It doesn't change how far `translate` moves the element. It only changes the point that `rotate`, `scale` and `skew`
  turn, resize and slant the element around.

**Default:** `50% 50%`, the middle of the element · **Inherited:** no · **Animates:** yes. A direction changes smoothly
if it uses the same unit before and after the change. If it doesn't, only that direction switches all at once, halfway
through the change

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

**Easing** can be one of these:

| Easing | How the change happens |
|---|---|
| `linear` | stays at the same speed the whole time |
| `ease` | speeds up quickly, then slows down gently |
| `ease-in` | starts slowly, then speeds up |
| `ease-out` | starts quickly, then slows down |
| `ease-in-out` | starts and ends slowly, and is fastest in the middle |
| `cubic-bezier(x1, y1, x2, y2)` | follows a curve that you make with four numbers. `x1` and `x2` are about how much time has passed, so keep them between `0` and `1`. `y1` and `y2` are about how much of the change has happened, so they can go outside that range. That can make the change go past its final value, then come back, as in `cubic-bezier(0.34, 1.56, 0.64, 1)` |

**How it combines:**

- **A property uses the first transition item that names that property, or names a shorthand that sets it.** In
  `margin 1s, margin-left 2s`, `margin-left` takes 1 second, because `margin` comes first. `all` is only used for
  properties that no other transition item includes, wherever you write `all`.
- **A rule replaces the whole value.** While you point at the card, a `transition` in `.card:hover` replaces the whole
  `transition` from `.card`.
- **CrystalGUI uses the `transition` from the style that the element is changing to.** If `.card:hover` has its own
  `transition`, CrystalGUI uses that one when you start pointing at the card. When you stop, it uses the one from
  `.card`.
- **If the property changes again partway through,** the new transition starts from the property's value at that moment,
  and takes its full time.
- **Give the property a starting value too.** If neither CSS nor Java has set the property on that element before, its
  first change happens all at once. That's why `.card` sets `opacity` in the example.
- **CrystalGUI doesn't check the property's name.** If you misspell the name, or choose a property that can't animate,
  the change happens all at once, and the log doesn't say why.
- **If CrystalGUI can't use one transition item,** it skips the whole `transition`. The log says why, such as
  `Transition entry 'opacity' is missing a duration`.

**Default:** `none` · **Inherited:** no, so set it on the element that changes · **Animates:** no

**Used in:** [Animate a style change](../styling/animate-a-style-change.md)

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
| `transform` | makes CrystalGUI save a picture of the element, so moving it is less work. It also makes the element a stacking context | `will-change: transform` |
| `opacity` | only makes the element a stacking context | `will-change: opacity` |
| `scroll-position` | is allowed, but has no effect | `will-change: scroll-position` |

CrystalGUI ignores any other name, and the log doesn't mention it.

**How it combines:** the order of the values doesn't matter, so `transform, opacity` and `opacity, transform` are the
same.

- **When the element changes how it looks, CrystalGUI has to draw its picture again.** The same happens when an element
  inside it does. So `will-change: transform` helps most with an element that moves a lot but always looks the same.
- **Each saved picture uses graphics memory,** so only use `will-change: transform` on elements that move a lot.
- **CrystalGUI can't move a saved picture of an element if it, or an element inside it, has `backdrop-filter`.**
  CrystalGUI has to draw the glass and its backdrop together. This doesn't apply to a page that fills its window,
  because the window draws that page's glass.

**Default:** `auto` · **Inherited:** no · **Animates:** no

**Used in:** [Fade, move, turn and scale elements](../styling/fade-move-and-turn.md)
