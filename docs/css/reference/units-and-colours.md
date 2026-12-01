---
title: Units, colours and shorthands
description: Every way to write a size, number, angle, time or colour in CSS, and how one property can set several others.
sidebar_position: 13
kind: reference
---

# Units, colours and shorthands

Many CSS values are numbers or colours. A number can have a **unit** straight after it, such as the `px` in `20px`. The
unit says how the number is measured. Colours can be names, such as `gold`, or codes, such as `#d9a93f`. A **shorthand**
is one property that sets several other properties. For example, `padding` sets the padding on all four sides.

| What you want to write | Examples |
|---|---|
| [A length](#lengths) | `20px`, `50%`, `1.5em` |
| [A number, an angle, a time or a share of space](#numbers-angles-times-and-shares) | `0.5`, `45deg`, `200ms`, `1fr` |
| [A colour](#colours) | `gold`, `#d9a93f`, `rgb(217 169 63)` |
| [Several properties at once](#shorthands) | `padding: 8px 16px` |

Each property's entry says which of these it accepts, and lists any words you can use, such as `center`. In the
examples, `.panel` is an element that holds other elements, and `.title` is some text.

- **Don't put a space between a number and its unit.** For example, `width: 20 px` doesn't work. <!-- wrong -->
- **Units, colour names and hex colours can use capital letters,** so `20PX` is the same as `20px`. The only exception
  is `fr`, which has to be lowercase.
- **CrystalGUI can't do sums in a value at the moment,** so you can't use `calc()`.
- **If CrystalGUI can't use a value, it usually skips that whole line,** as if you hadn't written it. If you set all
  four sides or corners at once, it can [skip only some of them](#one-to-four-values). For most properties, the log has
  a message like `Stylesheet declaration 'width: 400' failed to parse — skipping`. <!-- wrong -->

To give a value a name and use it in several places, see
[Reuse colours and sizes](../styling/reuse-colours-and-sizes.md).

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

### How big a CSS pixel is

**A CSS pixel can cover more than one of the screen's own pixels**, so a UI doesn't become tiny on a high-resolution
screen. CrystalGUI multiplies every `px` length by a scale. At a scale of `2`, `10px` covers 20 of the screen's pixels.

The scale depends on how the app opens. A **game screen** is an app that opens like Minecraft's inventory, instead of in
a window:

| Where the element is | Its scale |
|---|---|
| **An app in a window, and most game screens** | the computer's display scale (such as 150%) × the player's **Scale** setting for CrystalGUI's desktop × the app's zoom |
| **A game screen whose Java has `.screen(s -> s.gameScale())`** | Minecraft's *GUI Scale* setting. One CSS pixel is the same size as one of the pixels in Minecraft's own menus. The app's zoom doesn't change it |

- **Players can change an app's zoom** by holding **Ctrl** (**⌘** on a Mac) and turning the mouse wheel.
- **On Minecraft 1.12.2 and older,** CrystalGUI doesn't know the computer's display scale, so it counts as 100%.
- **If the game window is small,** CrystalGUI can use a smaller scale for its desktop than the one the player chose, so
  that the desktop still fits. This also makes its apps smaller.
- **In your own CSS,** [`zoom`](size.md#zoom) changes the scale of an element and the elements inside it.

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

### Where em works

`em` always uses the **element's own** `font-size`, not its container's. Elements start with a `font-size` of `20px`, so
`1em` is `20px` unless a style changes that element's `font-size`. For some of CrystalGUI's own elements, the built-in
styles do that.

**These accept `em`:**

- `width`, `height`, `min-width`, `min-height`, `max-width`, `max-height` and `flex-basis`
- `margin` and `padding`
- the width of a `border`
- `top`, `right`, `bottom` and `left`
- `row-gap` and `column-gap`
- `text-shadow`, and the width of a `text-stroke`

**Other length properties don't accept `em` at the moment.** For example, you can't use it in `font-size`,
`border-radius`, `outline`, `transform` or grid columns and rows. You can't use it in `gap` either, even though you can
in `row-gap` and `column-gap`.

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

**Values**

| Value | What it means | Try |
|---|---|---|
| A number | depends on the property. For example, in [`opacity`](effects-and-movement.md#opacity), `0` makes an element invisible, and `1` doesn't make it see-through at all | `0.8`, `2` |
| `deg` | an angle in degrees. There are 360 in a full turn | `45deg` |
| `turn` | an angle in full turns | `0.25turn` |
| `rad` | an angle in radians. There are about 6.28 in a full turn | `1rad` |
| `grad` | an angle in gradians. There are 400 in a full turn | `50grad` |
| `ms` | a time in milliseconds. There are 1,000 in a second | `200ms` |
| `s` | a time in seconds | `0.3s` |
| `fr` | a share of a grid's empty space. In `1fr 2fr`, the second column or row gets twice as much of that space as the first | `1fr` |

- **Angles** are used in [`transform`](effects-and-movement.md#transform),
  [gradients](backgrounds-and-images.md#background-image) and `hue-rotate()` in
  [`backdrop-filter`](effects-and-movement.md#backdrop-filter). In `rotate()`, a positive angle turns the element
  clockwise, and a negative angle turns it anticlockwise. **Every angle except `0` needs a unit.** The only exception is
  `hue-rotate()`, where an angle without a unit is in degrees.
- **Times** are used in [`transition`](effects-and-movement.md#transition). **There, they always need a unit, even for
  `0s`.** A time also needs a digit before its decimal point, so write `0.2s`, not `.2s`.
- **Three properties set a time without using these units.** In
  [`scroll-duration`](scrolling-and-resizing.md#scroll-duration),
  [`tooltip-delay`](scrolling-and-resizing.md#tooltip-delay) and
  [`cycle-period`](backgrounds-and-images.md#cycle-period), write a plain number of seconds, such as `0.2`.
- **`fr`** only works in [grid](grid.md) columns and rows.

## Colours

A colour can be a name, a hex colour, or amounts of red, green and blue.

```css
.panel {
    color: gold;
    background: #2b2118;
    border: 2px solid rgb(201 161 90);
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
| `transparent` | a colour that's completely invisible | `transparent` |
| `currentcolor` | the element's own [`color`](text-and-fonts.md#color). [Only some properties accept it](#where-currentcolor-works) | `currentcolor` |

- **You can put commas between the parts of `rgb()` instead,** such as `rgb(217, 169, 63)` or `rgb(217, 169, 63, 0.5)`.
  `rgba()` works in exactly the same way as `rgb()`.
- **If an amount in `rgb()` is too high or too low, CrystalGUI uses the nearest amount it can.** For example, as an
  amount of red, `300` counts as `255`, and `-5` counts as `0`.
- **Some properties, such as `color` and `background-color`, also accept a whole number.** Java stores each colour as
  one number, so `color: -1` is white. It's hard to tell which colour a number is, so use one of the ways above instead.
- **`tint()` and `fallback()`, in [`backdrop-filter`](effects-and-movement.md#backdrop-filter), can't use a colour with
  spaces in it at the moment.** Write `rgb(217,169,63)` or use a hex colour instead.

### Where currentcolor works

`currentcolor` always means the `color` of the element that CrystalGUI is drawing. If an element inherits a value that
uses `currentcolor`, it uses its **own** `color`, not its parent's.

**These accept `currentcolor`:**

- every `border` property that can set a colour, such as `border`, `border-left`, `border-color` and
  `border-left-color`
- `outline` and `outline-color`
- `text-shadow`, `text-stroke` and `text-stroke-color`
- `text-decoration-color`, `text-fill-color`, `caret-color` and `stroke`

Other properties don't. For example, you can't use it in `color` or `background`.

## Shorthands

A **shorthand** sets several properties at once. For example, this sets the width, style and colour of the border on all
four sides:

```css
.panel {
    border: 2px solid gold;
}
```

**A shorthand sets all of its properties, even if you leave some of their values out.** Its entry says what it uses for
the ones you leave out. To make one side or part different, **put its property below the shorthand**:

```css
.panel {
    border: 2px solid gold;
    border-left-width: 6px;
}
```

The left border is `6px` wide, and the others are `2px`. If `border-left-width` came first, `border` would replace it,
and all four would be `2px`.

You can also use a shorthand's name in [`transition`](effects-and-movement.md#transition). It includes all the
properties that the shorthand sets.

### One to four values

With `margin`, `padding`, `border-width`, `border-style`, `border-color` and `outline-offset`, you can set all four
sides with one to four values. **They start at the top and go clockwise:**

| What you write | Top | Right | Bottom | Left |
|---|---|---|---|---|
| `padding: 4px` | `4px` | `4px` | `4px` | `4px` |
| `padding: 4px 8px` | `4px` | `8px` | `4px` | `8px` |
| `padding: 4px 8px 12px` | `4px` | `8px` | `12px` | `8px` |
| `padding: 4px 8px 12px 16px` | `4px` | `8px` | `12px` | `16px` |

**Any side you leave out uses the value of the opposite side.** If there's only one value, all four sides use it.

- **If CrystalGUI can't use one of the values, it only skips the sides that use that value.** The log names each side
  separately, such as `padding-left`.
- **If there are more than four values, CrystalGUI skips the whole shorthand.** For `padding`, the log has a message
  that starts with `Unparseable 'padding' value`.

**`border-radius` works in the same way, but with corners.** It starts at the top left and goes clockwise. Any corner
you leave out uses the value of the opposite corner:

| What you write | Top left | Top right | Bottom right | Bottom left |
|---|---|---|---|---|
| `border-radius: 4px` | `4px` | `4px` | `4px` | `4px` |
| `border-radius: 4px 8px` | `4px` | `8px` | `4px` | `8px` |
| `border-radius: 4px 8px 12px` | `4px` | `8px` | `12px` | `8px` |
| `border-radius: 4px 8px 12px 16px` | `4px` | `8px` | `12px` | `16px` |

To make the corners' curves wider than they are tall, or taller than they are wide, see the
[`border-radius`](borders-and-corners.md#border-radius) entry.

### One or two values

These shorthands use one value, or two with a space between them:

| Shorthand | The first value | The second value | With only one value |
|---|---|---|---|
| `margin-inline`, `padding-inline` | left | right | both use it |
| `margin-block`, `padding-block` | top | bottom | both use it |
| `overflow` | `overflow-x` (across) | `overflow-y` (down) | both use it |
| A single corner, such as `border-top-left-radius` | how far its curve goes across | how far its curve goes down | both use it |
| `text-offset` | how far across the text moves | how far down the text moves | the second one is `0` |

[`gap`](flexbox.md#gap) also uses one or two values, but **it isn't a shorthand**, so it doesn't set `row-gap` or
`column-gap`. If an element has `row-gap` as well as `gap`, its `row-gap` sets the space between rows, whichever one
you write first. `column-gap` does the same for the space between columns.

### Every shorthand

Follow a shorthand's link for its values, and what it uses for any you leave out:

| Shorthand | What it sets |
|---|---|
| [`margin`](spacing.md#margin) | `margin-top`, `margin-right`, `margin-bottom` and `margin-left` |
| [`margin-inline`](spacing.md#margin-inline) | `margin-left` and `margin-right` |
| [`margin-block`](spacing.md#margin-block) | `margin-top` and `margin-bottom` |
| [`padding`](spacing.md#padding) | `padding-top`, `padding-right`, `padding-bottom` and `padding-left` |
| [`padding-inline`](spacing.md#padding-inline) | `padding-left` and `padding-right` |
| [`padding-block`](spacing.md#padding-block) | `padding-top` and `padding-bottom` |
| [`border`](borders-and-corners.md#border) | the border's width, style and colour on all four sides |
| [`border-top`](borders-and-corners.md#border-top), [`border-right`](borders-and-corners.md#border-right), [`border-bottom`](borders-and-corners.md#border-bottom), [`border-left`](borders-and-corners.md#border-left) | the border's width, style and colour on that side |
| [`border-width`](borders-and-corners.md#border-width) | the border's width on each side, such as `border-top-width` |
| [`border-style`](borders-and-corners.md#border-style) | the border's style on each side, such as `border-top-style` |
| [`border-color`](borders-and-corners.md#border-color) | the border's colour on each side, such as `border-top-color` |
| [`border-radius`](borders-and-corners.md#border-radius) | how round all four corners are |
| [`border-top-left-radius`](borders-and-corners.md#border-top-left-radius), [`border-top-right-radius`](borders-and-corners.md#border-top-right-radius), [`border-bottom-right-radius`](borders-and-corners.md#border-bottom-right-radius), [`border-bottom-left-radius`](borders-and-corners.md#border-bottom-left-radius) | how far that corner's curve goes across and down |
| [`outline`](borders-and-corners.md#outline) | `outline-width`, `outline-style` and `outline-color`, or the picture to use as the outline |
| [`outline-offset`](borders-and-corners.md#outline-offset) | the space between the element and its outline on all four sides |
| [`background`](backgrounds-and-images.md#background) | `background-image`, `background-color` and `background-tint` |
| [`overflow`](scrolling-and-resizing.md#overflow) | `overflow-x` and `overflow-y` |
| [`flex`](flexbox.md#flex) | `flex-grow`, `flex-shrink` and `flex-basis` |
| [`transform-origin`](effects-and-movement.md#transform-origin) | the position, across and down, of the point that an element turns, resizes and slants around |
| [`text-stroke`](text-effects.md#text-stroke) | `text-stroke-width` and `text-stroke-color` |
| [`text-offset`](text-effects.md#text-offset) | how far across and down the text moves |

## Every colour name

Here are all 148 names, in alphabetical order down each pair of columns. Each name makes the same colour as the hex
colour beside it. If a name has *gray* in it, there's also one spelled with *grey*, and both make the same colour.

| Name | Hex colour | Name | Hex colour | Name | Hex colour |
|---|---|---|---|---|---|
| `aliceblue` | `#f0f8ff` | `ghostwhite` | `#f8f8ff` | `navajowhite` | `#ffdead` |
| `antiquewhite` | `#faebd7` | `gold` | `#ffd700` | `navy` | `#000080` |
| `aqua` | `#00ffff` | `goldenrod` | `#daa520` | `oldlace` | `#fdf5e6` |
| `aquamarine` | `#7fffd4` | `gray` | `#808080` | `olive` | `#808000` |
| `azure` | `#f0ffff` | `green` | `#008000` | `olivedrab` | `#6b8e23` |
| `beige` | `#f5f5dc` | `greenyellow` | `#adff2f` | `orange` | `#ffa500` |
| `bisque` | `#ffe4c4` | `grey` | `#808080` | `orangered` | `#ff4500` |
| `black` | `#000000` | `honeydew` | `#f0fff0` | `orchid` | `#da70d6` |
| `blanchedalmond` | `#ffebcd` | `hotpink` | `#ff69b4` | `palegoldenrod` | `#eee8aa` |
| `blue` | `#0000ff` | `indianred` | `#cd5c5c` | `palegreen` | `#98fb98` |
| `blueviolet` | `#8a2be2` | `indigo` | `#4b0082` | `paleturquoise` | `#afeeee` |
| `brown` | `#a52a2a` | `ivory` | `#fffff0` | `palevioletred` | `#db7093` |
| `burlywood` | `#deb887` | `khaki` | `#f0e68c` | `papayawhip` | `#ffefd5` |
| `cadetblue` | `#5f9ea0` | `lavender` | `#e6e6fa` | `peachpuff` | `#ffdab9` |
| `chartreuse` | `#7fff00` | `lavenderblush` | `#fff0f5` | `peru` | `#cd853f` |
| `chocolate` | `#d2691e` | `lawngreen` | `#7cfc00` | `pink` | `#ffc0cb` |
| `coral` | `#ff7f50` | `lemonchiffon` | `#fffacd` | `plum` | `#dda0dd` |
| `cornflowerblue` | `#6495ed` | `lightblue` | `#add8e6` | `powderblue` | `#b0e0e6` |
| `cornsilk` | `#fff8dc` | `lightcoral` | `#f08080` | `purple` | `#800080` |
| `crimson` | `#dc143c` | `lightcyan` | `#e0ffff` | `rebeccapurple` | `#663399` |
| `cyan` | `#00ffff` | `lightgoldenrodyellow` | `#fafad2` | `red` | `#ff0000` |
| `darkblue` | `#00008b` | `lightgray` | `#d3d3d3` | `rosybrown` | `#bc8f8f` |
| `darkcyan` | `#008b8b` | `lightgreen` | `#90ee90` | `royalblue` | `#4169e1` |
| `darkgoldenrod` | `#b8860b` | `lightgrey` | `#d3d3d3` | `saddlebrown` | `#8b4513` |
| `darkgray` | `#a9a9a9` | `lightpink` | `#ffb6c1` | `salmon` | `#fa8072` |
| `darkgreen` | `#006400` | `lightsalmon` | `#ffa07a` | `sandybrown` | `#f4a460` |
| `darkgrey` | `#a9a9a9` | `lightseagreen` | `#20b2aa` | `seagreen` | `#2e8b57` |
| `darkkhaki` | `#bdb76b` | `lightskyblue` | `#87cefa` | `seashell` | `#fff5ee` |
| `darkmagenta` | `#8b008b` | `lightslategray` | `#778899` | `sienna` | `#a0522d` |
| `darkolivegreen` | `#556b2f` | `lightslategrey` | `#778899` | `silver` | `#c0c0c0` |
| `darkorange` | `#ff8c00` | `lightsteelblue` | `#b0c4de` | `skyblue` | `#87ceeb` |
| `darkorchid` | `#9932cc` | `lightyellow` | `#ffffe0` | `slateblue` | `#6a5acd` |
| `darkred` | `#8b0000` | `lime` | `#00ff00` | `slategray` | `#708090` |
| `darksalmon` | `#e9967a` | `limegreen` | `#32cd32` | `slategrey` | `#708090` |
| `darkseagreen` | `#8fbc8f` | `linen` | `#faf0e6` | `snow` | `#fffafa` |
| `darkslateblue` | `#483d8b` | `magenta` | `#ff00ff` | `springgreen` | `#00ff7f` |
| `darkslategray` | `#2f4f4f` | `maroon` | `#800000` | `steelblue` | `#4682b4` |
| `darkslategrey` | `#2f4f4f` | `mediumaquamarine` | `#66cdaa` | `tan` | `#d2b48c` |
| `darkturquoise` | `#00ced1` | `mediumblue` | `#0000cd` | `teal` | `#008080` |
| `darkviolet` | `#9400d3` | `mediumorchid` | `#ba55d3` | `thistle` | `#d8bfd8` |
| `deeppink` | `#ff1493` | `mediumpurple` | `#9370db` | `tomato` | `#ff6347` |
| `deepskyblue` | `#00bfff` | `mediumseagreen` | `#3cb371` | `turquoise` | `#40e0d0` |
| `dimgray` | `#696969` | `mediumslateblue` | `#7b68ee` | `violet` | `#ee82ee` |
| `dimgrey` | `#696969` | `mediumspringgreen` | `#00fa9a` | `wheat` | `#f5deb3` |
| `dodgerblue` | `#1e90ff` | `mediumturquoise` | `#48d1cc` | `white` | `#ffffff` |
| `firebrick` | `#b22222` | `mediumvioletred` | `#c71585` | `whitesmoke` | `#f5f5f5` |
| `floralwhite` | `#fffaf0` | `midnightblue` | `#191970` | `yellow` | `#ffff00` |
| `forestgreen` | `#228b22` | `mintcream` | `#f5fffa` | `yellowgreen` | `#9acd32` |
| `fuchsia` | `#ff00ff` | `mistyrose` | `#ffe4e1` |  |  |
| `gainsboro` | `#dcdcdc` | `moccasin` | `#ffe4b5` |  |  |
