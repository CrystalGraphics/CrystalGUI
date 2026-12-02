---
title: Units and colours
description: Every way to write a size, number, angle, time or colour in CSS, and all 148 colour names.
sidebar_position: 14
kind: reference
---

# Units and colours

In a line of CSS, the **value** comes after the colon. For example, the value in `width: 20px` is `20px`. Many values
are numbers or colours. A number can have a **unit** straight after it, such as the `px` in `20px`. The unit says how
the number is measured. Colours can be names, such as `gold`, codes, such as `#d9a93f`, or amounts, such as
`hsl(40 66% 55%)`.

| What you want to write | Examples |
|---|---|
| [A length](#lengths) | `20px`, `50%`, `1.5em` |
| [A number, an angle, a time or a share of space](#numbers-angles-times-and-shares) | `0.5`, `45deg`, `200ms`, `1fr` |
| [A colour](#colours) | `gold`, `#d9a93f`, `rgb(217 169 63)`, `hsl(40 66% 55%)`, `oklch(75% 0.12 80)`, `color-mix(in srgb, red, blue)` |

Each property has its own section on one of the reference pages, such as [`width`](size.md#width). That section is
called its **entry**. It says which of these values the property accepts, and lists any words you can use, such as
`center`. In the examples, `.panel` is an element that holds other elements, and `.title` is some text.

- **Don't put a space between a number and its unit.** For example, `width: 20 px` doesn't work. <!-- wrong -->
- **Units, colour names and hex colours can use capital letters,** so `20PX` is the same as `20px`. The only exception
  is `fr`, which has to be lowercase.
- **CrystalGUI can't do sums in a value at the moment,** so you can't use `calc()`, except in [a colour made from
  another one](#make-a-colour-from-another-one).
- **If CrystalGUI can't use a value, it usually skips that whole line,** as if you hadn't written it. If you set all
  four sides or corners at once, it can [skip only some of them](shorthands.md#one-to-four-values). For most properties,
  the game's log has a message like this one, for a `width` with no unit:

  ```text
  mymod:quests:12 '.panel { width }' is '400', which the property does not take — skipping declaration
  ```

  It starts with the stylesheet's name, `mymod:quests`, and the line where the rule starts, `12`. Then come the rule's
  selector, the property and the value. A shorthand's message can say *the shorthand* instead of *the property*.

To set several properties in one line, such as the padding on all four sides, see
[Shorthands: set several properties at once](shorthands.md). To give a value a name and use it in several places, see
[Use CSS variables to reuse colours and sizes](../core/07-reuse-colours-and-sizes-with-variables.md).

---

## Lengths

A **length** is a distance, such as how wide an element is or how much space is around it.

```css
.panel {
    width: 50%;
    padding: 20px;
    margin: 0;
}

.title {
    margin-bottom: 0.5em;
}
```

**Values**

| Value | What it measures | Try |
|---|---|---|
| `px` | CSS pixels. [How big a CSS pixel is](#how-big-a-css-pixel-is) depends on the player's screen and settings | `12px`, `0.5px` |
| `%` | a percentage of another size. [What that size is](#what-a-percentage-measures) depends on the property | `50%` |
| `em` | a multiple of the element's own `font-size`. If its `font-size` is `20px`, `1.5em` is `30px`. [Only some properties accept it](#where-em-works) | `1.5em` |
| `0` | no distance. It doesn't need a unit, but it can have one. **In most properties, every other length needs a unit.** A property's entry says if it's different | `0` |

Numbers can have a decimal point. They can also be negative, such as `-4px`, in properties that accept negative lengths.

---

### How big a CSS pixel is

**A CSS pixel can cover more than one of the screen's own pixels**, so a UI doesn't become tiny on a high-resolution
screen. CrystalGUI multiplies every `px` length by a scale. At a scale of `2`, `10px` covers 20 of the screen's pixels.

The scale depends on whether the app's Java chooses Minecraft's *GUI Scale*. An app can open in a window or as a **game
screen**, which opens like Minecraft's inventory:

| The app | Its scale |
|---|---|
| **Most apps, in a window or as a game screen** | the computer's display scale (such as 150%) × the player's **Scale** setting for CrystalGUI's desktop × the app's zoom |
| **An app whose Java has `.screen(s -> s.gameScale())`**, in a window or as a game screen | Minecraft's *GUI Scale* setting. One CSS pixel is the same size as one of the pixels in Minecraft's own menus. The app's zoom doesn't change it |

- **`.screen(s -> s.gameScale())` goes in the Java that sets up the app,** between `ApplicationKind.define(...)` and
  `.build()`, like `.sheet(...)`. [Add a stylesheet and see changes live](../core/01-add-a-stylesheet.md) shows that
  whole file. If your app doesn't have this line, it uses the first row of the table.
- **Players can change an app's zoom** by holding **Ctrl** (**⌘** on a Mac) and turning the mouse wheel.
- **On Minecraft 1.12.2 and older,** CrystalGUI doesn't know the computer's display scale, so it counts as 100%.
- **If the game window is small,** CrystalGUI can use a smaller scale for its desktop than the one the player chose, so
  that the desktop still fits. This also makes its apps smaller.
- **In your own CSS,** [`zoom`](size.md#zoom) changes the scale of an element and the elements inside it.

---

### What a percentage measures

In this table, the **space inside** an element doesn't include its padding or border.

| Property | `100%` is |
|---|---|
| `width`, `min-width`, `max-width` | the width of the space inside the element's container |
| `height`, `min-height`, `max-height` | the height of the space inside the element's container. The [`height`](size.md#height) entry says when the container has no height to measure |
| `margin` and `padding`, **on all four sides** | the **width** of the space inside the element's container, even for the top and bottom |
| `top`, `right`, `bottom` and `left` | explained in the [`position`](position-and-stacking.md#position) entry, because it depends on the element's `position` |
| `row-gap`, and the space between rows in `gap` | the height of the space inside the element that has the property |
| `column-gap`, and the space between columns in `gap` | the width of the space inside the element that has the property |
| `border-radius`, `transform-origin`, and `translate()` in `transform` | the element's own width going across, and its own height going down |
| `text-stroke-width` | the element's own `font-size` |

If an element is directly inside a [grid](grid.md), or has
[`position: absolute`](position-and-stacking.md#position), percentages that usually measure its container can measure a
different area. Those two links say which. For properties that aren't in this table, see their own entries.

---

### Where em works

`em` always uses the **element's own** `font-size`, not its container's. Elements start with a `font-size` of `20px`, so
`1em` is `20px` unless a style changes that element's `font-size`. For some of CrystalGUI's own elements, its default
CSS rules do that. They're called [**built-in styles**](../core/03-change-the-built-in-styles.md#what-built-in-styles-are).

**These accept `em`:**

- `width`, `height`, `min-width`, `min-height`, `max-width`, `max-height` and `flex-basis`
- `margin` and `padding`
- the width of a `border`
- `top`, `right`, `bottom` and `left`
- `row-gap` and `column-gap`
- `text-shadow`, and the width of a `text-stroke`
- `blur()` and `drop-shadow()` in [`filter`](filters-and-effects.md#filter)

**Other length properties don't accept `em` at the moment.** For example, you can't use it in `font-size`,
`border-radius`, `outline`, `transform`, `backdrop-filter` or grid columns and rows. You can't use it in `gap` either,
even though you can in `row-gap` and `column-gap`.

---

## Numbers, angles, times and shares

An **angle** says how far something turns, or which way a gradient goes. A **time** is a number of seconds or
milliseconds, such as how long a change takes. A **share** divides up a grid's empty space. Each of these has its own
units. A plain **number** doesn't have a unit.

```css
.panel {
    opacity: 0.8;
    transform: rotate(5deg);
    transition: transform 200ms ease-out;
}
```

`ease-out` isn't a number or a unit. It makes a transition start fast, then slow down. The
[`transition`](motion-and-transitions.md#transition) entry explains it and lists the others.

**Values**

| Value | What it means | Try |
|---|---|---|
| A number | depends on the property. For example, in [`opacity`](filters-and-effects.md#opacity), `0` makes an element invisible, and `1` doesn't make it see-through at all | `0.8`, `2` |
| `deg` | an angle in degrees. There are 360 in a full turn | `45deg` |
| `turn` | an angle in full turns | `0.25turn` |
| `rad` | an angle in radians. There are about 6.28 in a full turn | `1rad` |
| `grad` | an angle in gradians. There are 400 in a full turn | `50grad` |
| `ms` | a time in milliseconds. There are 1,000 in a second | `200ms` |
| `s` | a time in seconds | `0.3s` |
| `fr` | a share of a grid's empty space. In `1fr 2fr`, the second column or row gets twice as much of that space as the first | `grid-template-columns: 1fr 2fr`, on an element with `display: grid` |

- **Angles** are used in [`transform`](motion-and-transitions.md#transform),
  [gradients](backgrounds-and-images.md#background-image), and `hue-rotate()` in
  [`filter`](filters-and-effects.md#filter) and [`backdrop-filter`](filters-and-effects.md#backdrop-filter). In
  `rotate()`, a positive angle turns the element clockwise, and a negative angle turns it anticlockwise. **Every angle
  except `0` needs a unit.** The only exception is `hue-rotate()` in `backdrop-filter`, where an angle without a unit is
  in degrees.
- **Times** are used in [`transition`](motion-and-transitions.md#transition). **There, they always need a unit, even for
  `0s`.** A time also needs a digit before its decimal point, so write `0.2s`, not `.2s`.
- **Three properties set a time without using these units.** In
  [`scroll-duration`](scrolling-and-resizing.md#scroll-duration),
  [`tooltip-delay`](scrolling-and-resizing.md#tooltip-delay) and
  [`cycle-period`](backgrounds-and-images.md#cycle-period), write a plain number of seconds, such as `0.2`.
- **`fr`** only works in [grid](grid.md) columns and rows, in properties such as `grid-template-columns` and
  `grid-template-rows`.

---

## Colours

A colour can be a name, a hex colour, amounts of red, green and blue, a **hue** with how strong and how light it is, or
a mix of two colours. The hue is where the colour is on a colour wheel, such as red, gold or blue.

```css
.panel {
    color: gold;
    background: #2b2118;
    border: 2px solid rgb(201 161 90);
    outline: 1px solid hsl(40 66% 55%);
}
```

**Values**

| Value | What it means | Try |
|---|---|---|
| A name | one of [the 148 colour names](#every-colour-name) | `gold` |
| `#rrggbb` | a **hex colour**. The three pairs are its red, green and blue, in that order. Each pair goes from `00`, which is none of that colour, to `ff`, which is as much as possible. Each character can be `0` to `9` or `a` to `f` | `#d9a93f` |
| `#rrggbbaa` | a hex colour with a fourth pair that says how solid the colour is. `00` makes it invisible, and `ff` makes it solid, so you can't see through it at all | `#d9a93f80` |
| `#rgb`, `#rgba` | a shorter hex colour. CrystalGUI uses each character twice, so `#fd5` is `#ffdd55`, and `#fd58` is `#ffdd5588` | `#fd5` |
| `rgb(red green blue)` | amounts of red, green and blue. Each one can be a number from `0` to `255`, or a percentage from `0%` to `100%` | `rgb(217 169 63)` |
| `rgb(red green blue / solidness)` | the same, but the last part says how solid the colour is. It can be a number from `0` (invisible) to `1` (solid), or a percentage from `0%` to `100%` | `rgb(217 169 63 / 50%)` |
| `hsl(hue saturation lightness)` | a hue, then how strong and how light the colour is. The hue is an angle around the colour wheel: `0` is red, `40` is gold, `120` is green and `240` is blue. **Saturation** goes from `0%`, which is grey, to `100%`, the strongest colour. **Lightness** goes from `0%`, which is black, to `100%`, which is white. `50%` is the colour at its purest | `hsl(40 66% 55%)` is a gold, `#d8a541`. Change only the hue to get the same strength in another colour: `hsl(200 66% 55%)` is a blue, `#41a5d8` |
| `hsl(hue saturation lightness / solidness)` | the same, but the last part says how solid the colour is, as in `rgb()` | `hsl(40 66% 55% / 50%)` |
| `oklch(lightness chroma hue)` | like `hsl()`, but measured the way people see colour, so **colours with the same lightness look equally bright**. In `hsl()`, a yellow looks much brighter than a blue with the same lightness. **Lightness** goes from `0%`, black, to `100%`, white. **Chroma** is how strong the colour is, from `0`, which is grey, to about `0.4`. The hue is an angle, as in `hsl()`, but its colours are in slightly different places | `oklch(75% 0.12 80)` is a gold, `#d6a54d`. `oklch(75% 0.12 200)` is a turquoise, `#2ac4cc`, that looks just as bright |
| `oklab(lightness a b)` | the same lightness as `oklch()`, then two amounts instead of chroma and hue. **`a`** goes from green, below `0`, to red, above it. **`b`** goes from blue, below `0`, to yellow, above it. Each one goes up to about `0.4` either way | `oklab(0.75 0.02 0.11)` is a gold, `#d3a656` |
| `hwb(hue whiteness blackness)` | a hue, then how much white and how much black are mixed into it. The hue is the same as in `hsl()`. With `0%` of each, you get the purest colour. More whiteness makes it paler, and more blackness makes it darker. If the two add up to `100%` or more, you get a grey | `hwb(40 0% 0%)` is a pure orange-gold, `#ffaa00`. `hwb(40 20% 10%)` mixes in some white and a little black: `#e6aa33` |
| `lab(lightness a b)`, `lch(lightness chroma hue)` | older versions of `oklab()` and `oklch()`, called CIE Lab and LCh, which other design tools often use. **Lightness** goes from `0`, black, to `100`, white, or from `0%` to `100%`. `a` and `b` go up to about `125` either way, and chroma from `0` to about `150`. Colours with the same lightness don't look as evenly bright as they do in `oklch()` | `lab(72 10 50)` is a gold, `#d5a952`. `lch(72% 50 80)` is almost the same gold, `#d3a954` |
| `light-dark(light, dark)` | two colours: the first for an element in a light [theme](../core/08-make-and-use-themes-with-global-variables.md), such as Crystal Light, and the second for an element in any other theme | `color: light-dark(#2b2118, #f4ead8)` makes dark brown text in a light theme, and cream text in a dark one |
| `color-mix(in space, colour, colour)` | two colours mixed together. See [Mix two colours](#mix-two-colours) | `color-mix(in srgb, red, blue)` is purple, `#800080` |
| `transparent` | a colour that's completely invisible | `transparent` |
| `currentcolor` | the element's own [`color`](text-and-fonts.md#color). [Only some properties accept it](#where-currentcolor-works) | `currentcolor` |

- **You can put commas between the parts of `rgb()` and `hsl()` instead,** such as `rgb(217, 169, 63)` or
  `hsl(40, 66%, 55%, 0.5)`. `rgba()` and `hsla()` work in exactly the same way as `rgb()` and `hsl()`.
- **`hwb()`, `lab()`, `lch()`, `oklch()` and `oklab()` can end with `/` and how solid the colour is too,** as in
  `oklch(75% 0.12 80 / 50%)`. In `oklch()` and `oklab()`, the lightness can also be a number from `0` to `1`, so `0.75`
  is the same as `75%`.
- **Any amount in a colour function, such as `hsl()` or `oklch()`, can be `none`,** which counts as `0`. For example, `hsl(none 0% 50%)` is grey. In
  `color-mix()`, a `none` takes the other colour's amount instead, when the colour is written in the space you mix in.
- **A hue is in degrees.** You can also put `deg`, `turn`, `rad` or `grad` straight after it. A `turn` is the whole
  wheel, so `0.11turn` is about `40`.
- **If a colour is stronger than a screen can show, CrystalGUI uses the nearest amounts of red, green and blue it
  can,** one at a time. This can change a very strong colour from `oklch()`, `oklab()`, `lch()` or `lab()` a lot:
  `oklch(75% 0.4 30)` comes out as plain red, `#ff0000`. The lower the chroma, the closer the colour comes out to what
  you wrote.
- **If an amount in `rgb()` is too high or too low, CrystalGUI uses the nearest amount it can.** For example, as an
  amount of red, `300` counts as `255`, and `-5` counts as `0`.
- **Some properties, such as `color` and `background-color`, also accept a whole number.** Java stores each colour as
  one number, so `color: -1` is white. It's hard to tell which colour a number is, so use one of the ways above instead.

---

### Mix two colours

`color-mix()` mixes two colours, as you'd mix two pots of paint. This background is half gold and half black, so it's a
dark gold, `#6d551f`:

```css
.panel {
    background: color-mix(in srgb, #d9a93f, black);
}
```

Write `color-mix(in space, first colour, second colour)`:

- **`in space`** says how to mix them. `srgb` mixes their red, green and blue, as most paint programs do. `oklab` mixes
  them the way people see colour, so the colours in between look evenly spaced. `oklch` and `hsl` go round the colour
  wheel from one hue to the other, so the middle can be a third colour. You can also use `srgb-linear`, `hwb`, `lab`,
  `lch`, `xyz`, `xyz-d50` and `xyz-d65`.
- **Each colour can have a share,** a percentage before or after it, such as `#d9a93f 30%`. If you leave both out,
  each colour gets `50%`. If you give one, the other colour gets the rest.
- **If the shares add up to less than `100%`, the result is see-through by the same amount.** If they add up to more,
  CrystalGUI scales them down to `100%`.

| Value | What you get |
|---|---|
| `color-mix(in srgb, red, blue)` | half red and half blue: purple, `#800080` |
| `color-mix(in oklab, #d9a93f 30%, white)` | 30% gold and 70% white: a cream, `#f4e6ca` |
| `color-mix(in srgb, #d9a93f 50%, transparent)` | the gold, half see-through: `#d9a93f80` |
| `color-mix(in srgb, #d9a93f 30%, white 20%)` | 60% gold and 40% white, `#e8cb8c`, but the shares only add up to `50%`, so it's half see-through: `#e8cb8c80` |
| `color-mix(in oklch, #d9a93f, #2b6cd9)` | halfway round the colour wheel from gold to blue: a green, `#00ae86` |
| `color-mix(in oklch longer hue, #d9a93f, #2b6cd9)` | halfway round the other way: a pink, `#d6639b` |

- **In `hsl`, `hwb`, `lch` and `oklch`, the hue goes the shorter way round the colour wheel.** Write `longer hue` after
  the space to go the long way round, as in the last example. `increasing hue` always goes up from the first hue, and
  `decreasing hue` always goes down.
- **A CSS variable works in either colour,** so you can make shades of a colour you set once. For example,
  `color-mix(in oklab, var(--gold) 80%, black)` is a darker `--gold`.
- **`color-mix()` can't use `currentcolor`.**

---

### Make a colour from another one

Write `from` and a colour at the start of `rgb()`, `hsl()`, `hwb()`, `lab()`, `lch()`, `oklab()` or `oklch()`. Then
you can use that colour's own amounts, by their letters, and change only the ones you want:

```css
.title {
    color: oklch(from #d9a93f l c 200);
}
```

In `oklch()`, the letters `l`, `c` and `h` are the colour's lightness, chroma and hue. So this keeps the gold's
lightness and chroma, and changes its hue to `200`. You get a turquoise that looks just as bright, `#00cad2`.

| Function | Its letters |
|---|---|
| `rgb()` | `r`, `g` and `b`, each `0` to `255` |
| `hsl()` | `h`, then `s` and `l`, each `0` to `100` |
| `hwb()` | `h`, then `w` and `b`, each `0` to `100` |
| `lab()` | `l`, `0` to `100`, then `a` and `b`, about `-125` to `125` |
| `oklab()` | `l`, `0` to `1`, then `a` and `b`, about `-0.4` to `0.4` |
| `lch()` | `l`, `0` to `100`, `c`, `0` to about `150`, and `h` |
| `oklch()` | `l`, `0` to `1`, `c`, `0` to about `0.4`, and `h` |

Each `h` is a hue in degrees, from `0` to `360`.

- **Every function also has `alpha`,** from `0` to `1`. If you leave out the `/` part, the new colour is as solid as
  the one you started from. `rgb(from #d9a93f r g b / 50%)` is the same gold, half see-through: `#d9a93f80`.
- **You can put the letters in any order.** `rgb(from red b g r)` swaps red and blue, so it's blue, `#0000ff`.
- **To change an amount, use `calc()`** with `+`, `-`, `*`, `/`, brackets, numbers and the letters.
  `hsl(from #d9a93f h s calc(l - 20))` takes `20` off the gold's lightness, so it's a darker gold, `#956f1d`. This is
  the only place where CrystalGUI can do sums.
- **The colour after `from` can be a CSS variable,** such as `oklch(from var(--gold) calc(l + 0.1) c h)`, a lighter
  `--gold`.

---

### Where currentcolor works

`currentcolor` always means the `color` of the element that CrystalGUI is drawing. If an element inherits a value that
uses `currentcolor`, it uses its **own** `color`, not its parent's.

**These accept `currentcolor`:**

- every `border` property that can set a colour, such as `border`, `border-left`, `border-color` and
  `border-left-color`
- `outline` and `outline-color`
- `text-shadow`, `text-stroke` and `text-stroke-color`
- `text-decoration-color`, `text-fill-color`, `caret-color` and `stroke`
- `drop-shadow()` in [`filter`](filters-and-effects.md#filter)

Other properties don't. For example, you can't use it in `color` or `background`.

---

## Every colour name

Here are all 148 names, in alphabetical order. Each name makes the same colour as the hex colour beside it. If a name
has *gray* in it, there's also one spelled with *grey*, and both make the same colour.

| Name | Hex colour |
|---|---|
| `aliceblue` | `#f0f8ff` |
| `antiquewhite` | `#faebd7` |
| `aqua` | `#00ffff` |
| `aquamarine` | `#7fffd4` |
| `azure` | `#f0ffff` |
| `beige` | `#f5f5dc` |
| `bisque` | `#ffe4c4` |
| `black` | `#000000` |
| `blanchedalmond` | `#ffebcd` |
| `blue` | `#0000ff` |
| `blueviolet` | `#8a2be2` |
| `brown` | `#a52a2a` |
| `burlywood` | `#deb887` |
| `cadetblue` | `#5f9ea0` |
| `chartreuse` | `#7fff00` |
| `chocolate` | `#d2691e` |
| `coral` | `#ff7f50` |
| `cornflowerblue` | `#6495ed` |
| `cornsilk` | `#fff8dc` |
| `crimson` | `#dc143c` |
| `cyan` | `#00ffff` |
| `darkblue` | `#00008b` |
| `darkcyan` | `#008b8b` |
| `darkgoldenrod` | `#b8860b` |
| `darkgray` | `#a9a9a9` |
| `darkgreen` | `#006400` |
| `darkgrey` | `#a9a9a9` |
| `darkkhaki` | `#bdb76b` |
| `darkmagenta` | `#8b008b` |
| `darkolivegreen` | `#556b2f` |
| `darkorange` | `#ff8c00` |
| `darkorchid` | `#9932cc` |
| `darkred` | `#8b0000` |
| `darksalmon` | `#e9967a` |
| `darkseagreen` | `#8fbc8f` |
| `darkslateblue` | `#483d8b` |
| `darkslategray` | `#2f4f4f` |
| `darkslategrey` | `#2f4f4f` |
| `darkturquoise` | `#00ced1` |
| `darkviolet` | `#9400d3` |
| `deeppink` | `#ff1493` |
| `deepskyblue` | `#00bfff` |
| `dimgray` | `#696969` |
| `dimgrey` | `#696969` |
| `dodgerblue` | `#1e90ff` |
| `firebrick` | `#b22222` |
| `floralwhite` | `#fffaf0` |
| `forestgreen` | `#228b22` |
| `fuchsia` | `#ff00ff` |
| `gainsboro` | `#dcdcdc` |
| `ghostwhite` | `#f8f8ff` |
| `gold` | `#ffd700` |
| `goldenrod` | `#daa520` |
| `gray` | `#808080` |
| `green` | `#008000` |
| `greenyellow` | `#adff2f` |
| `grey` | `#808080` |
| `honeydew` | `#f0fff0` |
| `hotpink` | `#ff69b4` |
| `indianred` | `#cd5c5c` |
| `indigo` | `#4b0082` |
| `ivory` | `#fffff0` |
| `khaki` | `#f0e68c` |
| `lavender` | `#e6e6fa` |
| `lavenderblush` | `#fff0f5` |
| `lawngreen` | `#7cfc00` |
| `lemonchiffon` | `#fffacd` |
| `lightblue` | `#add8e6` |
| `lightcoral` | `#f08080` |
| `lightcyan` | `#e0ffff` |
| `lightgoldenrodyellow` | `#fafad2` |
| `lightgray` | `#d3d3d3` |
| `lightgreen` | `#90ee90` |
| `lightgrey` | `#d3d3d3` |
| `lightpink` | `#ffb6c1` |
| `lightsalmon` | `#ffa07a` |
| `lightseagreen` | `#20b2aa` |
| `lightskyblue` | `#87cefa` |
| `lightslategray` | `#778899` |
| `lightslategrey` | `#778899` |
| `lightsteelblue` | `#b0c4de` |
| `lightyellow` | `#ffffe0` |
| `lime` | `#00ff00` |
| `limegreen` | `#32cd32` |
| `linen` | `#faf0e6` |
| `magenta` | `#ff00ff` |
| `maroon` | `#800000` |
| `mediumaquamarine` | `#66cdaa` |
| `mediumblue` | `#0000cd` |
| `mediumorchid` | `#ba55d3` |
| `mediumpurple` | `#9370db` |
| `mediumseagreen` | `#3cb371` |
| `mediumslateblue` | `#7b68ee` |
| `mediumspringgreen` | `#00fa9a` |
| `mediumturquoise` | `#48d1cc` |
| `mediumvioletred` | `#c71585` |
| `midnightblue` | `#191970` |
| `mintcream` | `#f5fffa` |
| `mistyrose` | `#ffe4e1` |
| `moccasin` | `#ffe4b5` |
| `navajowhite` | `#ffdead` |
| `navy` | `#000080` |
| `oldlace` | `#fdf5e6` |
| `olive` | `#808000` |
| `olivedrab` | `#6b8e23` |
| `orange` | `#ffa500` |
| `orangered` | `#ff4500` |
| `orchid` | `#da70d6` |
| `palegoldenrod` | `#eee8aa` |
| `palegreen` | `#98fb98` |
| `paleturquoise` | `#afeeee` |
| `palevioletred` | `#db7093` |
| `papayawhip` | `#ffefd5` |
| `peachpuff` | `#ffdab9` |
| `peru` | `#cd853f` |
| `pink` | `#ffc0cb` |
| `plum` | `#dda0dd` |
| `powderblue` | `#b0e0e6` |
| `purple` | `#800080` |
| `rebeccapurple` | `#663399` |
| `red` | `#ff0000` |
| `rosybrown` | `#bc8f8f` |
| `royalblue` | `#4169e1` |
| `saddlebrown` | `#8b4513` |
| `salmon` | `#fa8072` |
| `sandybrown` | `#f4a460` |
| `seagreen` | `#2e8b57` |
| `seashell` | `#fff5ee` |
| `sienna` | `#a0522d` |
| `silver` | `#c0c0c0` |
| `skyblue` | `#87ceeb` |
| `slateblue` | `#6a5acd` |
| `slategray` | `#708090` |
| `slategrey` | `#708090` |
| `snow` | `#fffafa` |
| `springgreen` | `#00ff7f` |
| `steelblue` | `#4682b4` |
| `tan` | `#d2b48c` |
| `teal` | `#008080` |
| `thistle` | `#d8bfd8` |
| `tomato` | `#ff6347` |
| `turquoise` | `#40e0d0` |
| `violet` | `#ee82ee` |
| `wheat` | `#f5deb3` |
| `white` | `#ffffff` |
| `whitesmoke` | `#f5f5f5` |
| `yellow` | `#ffff00` |
| `yellowgreen` | `#9acd32` |
