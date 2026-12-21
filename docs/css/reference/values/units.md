---
title: "Units: write lengths, numbers, angles and times"
description: What the px in 20px means, and every unit CrystalGUI reads, for lengths, angles, times and grid columns.
sidebar_position: 1
kind: reference
---

# Units: write lengths, numbers, angles and times

<!-- remake: python tools/studio/studio.py take css/reference/values/units -->

*3 metres* and *3 minutes* both start with 3, and mean very different things. The word after the number says what's
being counted. CSS does the same. In `width: 40px`, `40` is how many, and `px` says what's being counted: pixels, the
little squares a screen is made of. **That short word after a number is its unit.**

Keep the number and change the unit, and you get a different size. Below, a gold bar sits in a dark area that's 300
pixels wide, and each bar's width is `10` of something:

- **`10px`** is 10 pixels.
- **`10%`** is 10 hundredths of the area's width, so it's 30 pixels.
- **`10em`** is 10 times the size of the bar's text, which is 20 pixels, so it's 200 pixels.

<p><img src="../../../../images/css/reference/values/units/overview.webp" alt="Three dark areas of the same width, each with a gold bar at its left. The bar for 10px is tiny, the one for 10% is a little longer, and the one for 10em covers two thirds of the area" width="650"></p>

<details>
<summary>The rest of the CSS in this picture</summary>

```css
.area {
    width: 300px;
    height: 60px;
    align-items: flex-start;
    justify-content: center;
    background: #343b47;
}

.bar {
    height: 24px;
    background: #d9a93f;
}
```

</details>

Lengths aren't the only things CSS counts. An element can be turned, a change can take a while, and a grid can divide
its space into columns. Each of those is a different kind of value, with units of its own:

| Kind | What it says | Its units | For example |
|---|---|---|---|
| [A length](#lengths) | how far: a width, a gap, the thickness of a line | `px`, `%`, `em`, `rem`, `ch`, `lh`, `vw`, `vh`, `cqw`, `cqh`, `pt`, `pc`, `in`, `cm`, `mm`, `Q` | `width: 20px` |
| [A number](#numbers) | an amount that isn't a size, a turn or a time, such as how see-through an element is | none | `opacity: 0.5` |
| [An angle](#angles) | how far something turns, or which way colours blend | `deg`, `turn`, `rad`, `grad` | `transform: rotate(45deg)` |
| [A time](#times) | how long something takes | `s`, `ms` | `transition: transform 200ms` |
| [A share of a grid's space](#shares-of-a-grids-space) | how a grid splits its width into columns, or its height into rows | `fr` | `grid-template-columns: 1fr 2fr` |
| [A resolution](../images/image-values.md#image-set) | which [scale](#how-big-a-css-pixel-is) a picture is for, in [image-set()](../images/image-values.md#image-set), which picks one to suit the player. There it's called a **mark** | `x`, `dppx`, `dpi`, `dpcm` | `background-image: image-set("map.png" 1x, "map-big.png" 2x)` |

**You don't choose the kind: the property does.** `width` takes a length, and [opacity](../images/filters.md#opacity) takes a number. Each property
has its own section on one of the reference pages, such as [width](../layout/basics/size.md#width). That section is called its
**entry**, and it says what the property accepts, including any words you can use, such as `center`. Colours are values
too, and have a page of their own: [Colours](colours.md).

In the examples, `.panel` is an element that holds other elements, and `.title` is some text.

- **Don't put a space between a number and its unit.** For example, `width: 20 px` doesn't work. <!-- wrong -->
- **Units can use capital letters,** so `20PX` is the same as `20px`. The only exception is `fr`, which has to be
  lowercase.
- **A length can be written as a sum,** such as `calc(16px * 3)`. See
  [Sums](#sums-calc-min-max-and-clamp).
- **If CrystalGUI can't use a value, it usually skips that whole line,** as if you hadn't written it. If you set all
  four sides or corners at once, it can [skip only some of them](../shorthands.md#one-to-four-values). For most
  properties, the game's log has a message like this one, for a [width](../layout/basics/size.md#width) with no unit:

  ```text
  mymod:quests:12 '.panel { width }' is '400', which the property does not take — skipping declaration
  ```

  It starts with the stylesheet's name, `mymod:quests`, and the line where the rule starts, `12`. Then come the rule's
  selector, the property and the value. A shorthand's message can say *the shorthand* instead of *the property*.

To set several properties in one line, such as the padding on all four sides, see
[Shorthands: set several properties at once](../shorthands.md). To give a value a name and use it in several places, see
[Variables: reuse colours and sizes](../../core/13-variables.md).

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
| `em` | a multiple of the element's own [font-size](../text/fonts.md#font-size). If its `font-size` is `20px`, `1.5em` is `30px`. [Only some properties accept it](#where-em-works) | `1.5em` |
| `rem` | a multiple of the **root element's** [font-size](../text/fonts.md#font-size), which is `20px` unless a `:root` rule changes it. Unlike `em`, it's the same everywhere in your app. It works in every length property | `1.5rem` |
| `ex`, `ch` | half an `em`: about the height of an `x`, and the width of a `0` | `20ch` |
| `cap`, `ic` | `0.7em`, about the height of a capital letter, and `1em` | `2cap` |
| `lh`, `rlh` | a line of text, counted as `1.2em`, or `1.2rem` for `rlh`, whatever [line-height](../text/lines-and-wrapping.md#line-height) says | `3lh` |
| `cqw`, `cqh` | a percentage of a panel around the element: `1cqw` is a hundredth of its width. [Sizes from a panel](#sizes-from-a-panel) has more | `50cqw` |
| `vw`, `vh` | a percentage of your app's window: `1vw` is a hundredth of its width, and `1vh` of its height. [Sizes from the window](#sizes-from-the-window) has more | `50vw` |
| `vmin`, `vmax` | the same, of whichever of the window's width and height is smaller or larger | `10vmin` |
| `pt` | **points**, which printed text is measured in. 72 of them are 96 CSS pixels, so `12pt` is `16px` | `12pt` |
| `pc` | **picas**. One is `16px` | `2pc` |
| `in` | **inches**, counted as `96px` each. On screen it isn't a real inch | `1in` |
| `cm` | **centimetres**, counted from the inch, so `1cm` is about `37.8px` | `2cm` |
| `mm` | **millimetres**. `10mm` is `1cm` | `5mm` |
| `Q` or `q` | **quarter-millimetres**. `40Q` is `1cm` | `40Q` |
| `rch` | `ch` of the root element's text instead of this one's: half a `rem`. With the usual `20px`, `20rch` is `200px`. The web's `rex`, `ric` and `rcap` don't work | `20rch` |
| `0` | no distance. It doesn't need a unit, but it can have one. **In most properties, every other length needs a unit.** A property's entry says if it's different | `0` |

Here's a gold bar set to nine of them, with `20px` text, under a grey bar `100px` long. `4em` is `80px`, `6ex` is `60px`,
`7ch` is `70px`, `4cap` is `56px`, `3lh` is `72px` and `20rch` is `200px`. Of the print units, `60pt` is `80px`, `1in`
is `96px` and `2cm` is about `75.6px`:

<p><img src="../../../../images/css/reference/values/units/lengths.webp" alt="Nine cards, each with a grey bar 100 pixels long and a gold bar under it. 4em: four fifths of the grey bar. 6ex: three fifths. 7ch: seven tenths. 4cap: a little over half. 3lh: nearly three quarters. 20rch: twice as long as the grey bar. 60pt: four fifths, like 4em. 1in: almost as long as the grey bar. 2cm: about three quarters" width="880"></p>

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
  `.build()`, like `.sheet(...)`. [Stylesheets: add them to your app and split them up](../../core/01-stylesheets.md) shows that
  whole file. If your app doesn't have this line, it uses the first row of the table.
- **Players can change an app's zoom** by holding **Ctrl** (**⌘** on a Mac) and turning the mouse wheel.
- **On Minecraft 1.12.2 and older,** CrystalGUI doesn't know the computer's display scale, so it counts as 100%.
- **If the game window is small,** CrystalGUI can use a smaller scale for its desktop than the one the player chose, so
  that the desktop still fits. This also makes its apps smaller.
- **In your own CSS,** [zoom](../layout/basics/size.md#zoom) changes the scale of an element and the elements inside it.

---

### What a percentage measures

In this table, the **space inside** an element doesn't include its padding or border.

| Property | `100%` is |
|---|---|
| [width](../layout/basics/size.md#width), [min-width](../layout/basics/size.md#min-width), [max-width](../layout/basics/size.md#max-width) | the width of the space inside the element's container |
| `height`, [min-height](../layout/basics/size.md#min-height), [max-height](../layout/basics/size.md#max-height) | the height of the space inside the element's container. The [height](../layout/basics/size.md#height) entry says when the container has no height to measure |
| [margin](../layout/basics/spacing.md#margin) and [padding](../layout/basics/spacing.md#padding), **on all four sides** | the **width** of the space inside the element's container, even for the top and bottom |
| `top`, `right`, `bottom` and `left` | explained in the [position](../layout/positioning/position.md#position) entry, because it depends on the element's `position` |
| [row-gap](../layout/basics/flexbox.md#gap), and the space between rows in [gap](../layout/basics/flexbox.md#gap) | the height of the space inside the element that has the property |
| [column-gap](../layout/basics/flexbox.md#gap), and the space between columns in [gap](../layout/basics/flexbox.md#gap) | the width of the space inside the element that has the property |
| [border-radius](../borders/borders-and-corners.md#border-radius), [transform-origin](../motion/transforms.md#transform-origin), and `translate()` in [transform](../motion/transforms.md#transform) | the element's own width going across, and its own height going down |
| [stroke-width](../text/effects.md#stroke-width) | the element's own [font-size](../text/fonts.md#font-size) |

If an element is directly inside a [grid](../layout/basics/grid.md), or has
[position: absolute](../layout/positioning/position.md#position), percentages that usually measure its container can measure a
different area. Those two links say which. For properties that aren't in this table, see their own entries.

---

### Sizes from the window

`vw` and `vh` measure your app's window, however deep inside it the element is. A percentage measures the element's
container instead.

The same card with `width: 50vw` in a wide window, then in a narrow one. It's half the window's width both times:

<p><img src="../../../../images/css/reference/values/units/viewport-wide.webp" alt="A wide window with a gold card half its width" width="520"></p>

<p><img src="../../../../images/css/reference/values/units/viewport-narrow.webp" alt="A narrow window with a gold card half its width" width="300"></p>

- **The card follows the window** when players resize it.
- **They work in `calc()` with `px`,** such as `height: calc(100vh - 40px)`.
- **At the moment, they only work in a stylesheet's own rules:** not in an element's inline style, in a
  [CSS variable](../../core/13-variables.md) or in `@keyframes`.
- **`rem` has the same limits as these.**
- **Other ways to write them:** `vi` is `vw`, and `vb` is `vh`.
- **The web also has each one with `s`, `l` or `d` in front,** for the smallest, largest and current size of a phone's
  screen as its address bar comes and goes. A game window has no address bar, so each is the same as without the letter:

  | The same as | With `s` | With `l` | With `d` |
  |---|---|---|---|
  | `vw` | `svw` | `lvw` | `dvw` |
  | `vh` | `svh` | `lvh` | `dvh` |
  | `vi` | `svi` | `lvi` | `dvi` |
  | `vb` | `svb` | `lvb` | `dvb` |
  | `vmin` | `svmin` | `lvmin` | `dvmin` |
  | `vmax` | `svmax` | `lvmax` | `dvmax` |

---

### Sizes from a panel

`cqw` and `cqh` measure the nearest panel above the element that has
[container-type](../at-rules/media-and-container-queries.md#container), so a card can size its contents by its own width
wherever you put it. `cqi` and `cqb` are the same two, and `cqmin` and `cqmax` take the smaller or larger.

```css
.card {
    container-type: size;
}

.card .bar {
    width: 50cqw;
}
```

In a card `200px` wide the bar is `100px`, and in one `300px` wide it's `150px`.

<p><img src="../../../../images/css/reference/values/units/container-units.webp" alt="Two slate cards, one wider than the other, each with a gold bar half its width" width="620"></p>

- **With no such panel above, they measure your app's window.**
- **They have the same limits as `vw`:** only in a stylesheet's own rules.

---

### Where em works

`em` uses the **element's own** [font-size](../text/fonts.md#font-size), not its container's. Elements start with a `font-size` of `20px`, so
`1em` is `20px` unless a style changes that element's `font-size`. For some of CrystalGUI's own elements, its default
CSS rules do that. They're called [**built-in styles**](../../core/05-built-in-styles.md#what-built-in-styles-are).

**In `font-size` itself, `em` uses the container's size,** because the element's own size is what you're working out.
Inside a panel with `font-size: 20px`, `font-size: 1.5em` makes the text `30px`.

**These accept `em`:**

- [font-size](../text/fonts.md#font-size)
- [width](../layout/basics/size.md#width), [height](../layout/basics/size.md#height), [min-width](../layout/basics/size.md#min-width), [min-height](../layout/basics/size.md#min-height), [max-width](../layout/basics/size.md#max-width), [max-height](../layout/basics/size.md#max-height) and [flex-basis](../layout/basics/flexbox.md#flex)
- [margin](../layout/basics/spacing.md#margin) and [padding](../layout/basics/spacing.md#padding)
- the width of a [border](../borders/borders-and-corners.md#border)
- [border-radius](../borders/borders-and-corners.md#border-radius)
- [outline](../borders/outlines.md#outline)'s width and offset
- `top`, `right`, `bottom` and `left`
- [row-gap](../layout/basics/flexbox.md#gap) and [column-gap](../layout/basics/flexbox.md#gap)
- [text-shadow](../text/effects.md#text-shadow), and [stroke-width](../text/effects.md#stroke-width)
- `blur()` and `drop-shadow()` in [filter](../images/filters.md#filter), and `blur()` in [backdrop-filter](../images/filters.md#backdrop-filter)
- lengths in [transform](../motion/transforms.md#transform), such as `translateX(1em)`

**Some length properties don't accept `em` at the moment.** For example, you can't use it in
[transform-origin](../motion/transforms.md#transform-origin), [background-position](../images/backgrounds.md#background-position),
[grid-template-columns](../layout/basics/grid.md#grid-template-columns) or [grid-template-rows](../layout/basics/grid.md#grid-template-rows). You can't use it in
[gap](../layout/basics/flexbox.md#gap) either, even though you can in [row-gap](../layout/basics/flexbox.md#gap) and [column-gap](../layout/basics/flexbox.md#gap). Each
property's entry says if it has this limit.

---

## Sums: calc(), min(), max() and clamp()

A recipe can say *twice as much flour as sugar* instead of giving the grams. **CSS can do the same with a length: you
write how to work it out, and CrystalGUI does the sum.** That's most use with a [CSS
variable](../../core/13-variables.md), where one number decides several sizes:

```css
.panel {
    --space: 8px;
    padding: var(--space);
    margin-bottom: calc(var(--space) * 2);    /* 16px, and it follows --space */
}
```

Each of these bars is in an area `300px` wide, and has `--size: 80px`. Its width is worked out from that:

<p><img src="../../../../images/css/reference/values/units/sums.webp" alt="Four gold bars. calc of the size times 2 is 160 pixels long. min of the size and 50 pixels is 50. max of the size and 200 pixels is 200. clamp of 100 pixels, the size and 200 pixels is 100" width="650"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.area {
    width: 300px;
    height: 60px;
    align-items: flex-start;
    justify-content: center;
    background: #343b47;
}

.bar {
    height: 24px;
    background: #d9a93f;
}
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `calc()` | does the sum inside it, with `+`, `-`, `*`, `/` and brackets | `width: calc(16px * 3)` |
| `min()` | the smallest of its values, so `min(80px, 50px)` is `50px` | `width: min(80px, 50px)` |
| `max()` | the largest of its values, so `max(80px, 200px)` is `200px` | `width: max(80px, 200px)` |
| `clamp()` | `clamp(smallest, wanted, largest)`: the wanted length, kept between the other two. `clamp(4px, 20px, 9px)` is `9px` | `width: clamp(4px, 20px, 9px)` |
| `round()`, `mod()`, `rem()` | a value rounded to a step, or what's left over. `round(up, 11px, 5px)` is `15px` | `width: round(up, 11px, 5px)` |
| `abs()`, `sign()` | the value without its minus sign, or `-1`, `0` or `1` | `width: abs(-20px)` |
| `sin()`, `cos()`, `tan()`, `asin()`, `acos()`, `atan()`, `atan2()` | trigonometry, for placing things round a circle | `left: calc(50% + 60px * cos(45deg))` |
| `pow()`, `sqrt()`, `hypot()`, `log()`, `exp()` | powers and roots, and the constants `pi` and `e` | `width: calc(10px * sqrt(16))` |

- **Put a space on both sides of `+` and `-`.** `calc(4px -2px)` doesn't work.
- **Multiply or divide by a plain number,** such as `calc(100% / 3)`. Two lengths can't be multiplied.
- **A percentage and pixels can be mixed** where the layout can add them: widths, heights, spacing, `top` and its
  kin, [gap](../layout/basics/flexbox.md#gap), [border-radius](../borders/borders-and-corners.md#border-radius),
  [transform](../motion/transforms.md#transform) and
  [background-position](../images/backgrounds.md#background-position). `width: calc(100% - 8px)` is the width of the
  container less `8px`. Other properties need one unit.
- **They work with numbers, angles and times too,** such as `opacity: calc(1 / 3)`, `rotate: calc(45deg * 2)` and
  `transition: opacity calc(0.1s * 2)`.

---

## An element's place: sibling-index() and sibling-count()

**`sibling-index()` is an element's place among the elements in the same container, counting from 1, and
`sibling-count()` is how many elements that container holds.** Each element gets its own answer, so one rule can give
every row of a list a different value. In a list of five, the second row's `sibling-index()` is `2`, and every row's
`sibling-count()` is `5`.

Below, each gold bar has `width: calc(sibling-index() * 50px)`. The first bar is `1 * 50px`, so `50px` wide, and the
fifth is `250px`. In the second picture, each bar's [opacity](../images/filters.md#opacity) is `1 - sibling-index() * 0.15`, so the first is `0.85`
and the fifth `0.25`:

<p><img src="../../../../images/css/reference/values/units/siblings.webp" alt="Two lists of five gold bars. In the first, each bar is longer than the one above it, a staircase from 50 to 250 pixels. In the second, every bar is the same length and each is fainter than the one above it" width="650"></p>

<details>
<summary>The CSS in this picture</summary>

The bars are five elements in one container, `.list`, as well as the CSS in each label:

```css
.list {
    width: 300px;
    height: 120px;
    gap: 6px;
    justify-content: center;
    background: #343b47;
}

.bar {
    width: 250px;
    height: 16px;
    background: #d9a93f;
}
```

</details>

**A stagger** is the most common use: elements that come in one after another rather than all at once. Give each one
the same animation, and an [animation-delay](../motion/animations.md#animation-delay) worked out from its place. Each
square below starts `100ms` after the one before it:

```css
.row:hover .dot {
    animation: rise 400ms ease-out both;
    animation-delay: calc(sibling-index() * 100ms);   /* 100ms, 200ms, 300ms... */
}

@keyframes rise {
    from { opacity: 0; translate: 0 24px; }
    to   { opacity: 1; translate: 0 0; }
}
```

<p><img src="../../../../images/css/reference/values/units/stagger.webp" alt="The pointer moves onto a dark strip, and five gold squares rise into it one after another, from left to right" width="650"></p>

<details>
<summary>The rest of the CSS in this picture</summary>

```css
.row {
    width: 300px;
    height: 90px;
    flex-direction: row;
    gap: 14px;
    align-items: center;
    justify-content: center;
    background: #343b47;
}

.dot {
    width: 36px;
    height: 36px;
    border-radius: 8px;
    background: #d9a93f;
    opacity: 0;
}
```

</details>

**Values**

| Value | What it is | Try |
|---|---|---|
| `sibling-index()` | the element's place in its container, from `1` for the first | `width: calc(sibling-index() * 50px)` |
| `sibling-count()` | how many elements are in its container, itself included | `width: calc(300px / sibling-count())` |

- **Use them inside a sum,** such as `calc()`, wherever a number goes: a length, a time, an angle or a plain number.
- **They change when the container's elements do.** Add a row above, and every row below it counts one more.
- **Every element in the container counts,** text elements too, in the order Java added them.
- **A rule that reaches into another element's parts with [::part()](../../core/11-parts.md) counts as `1`,** as in
  Chromium: a part's place is its host's business.
- **They work in a stylesheet,** not in a style set on one element from Java, and not inside a `@keyframes` step.

---

## Numbers

A **number** is written on its own, with no unit after it. What it means depends on the property: it can be how
see-through an element is, how many times something repeats, or how tall a line of text is compared with its letters.

```css
.panel {
    opacity: 0.8;
}
```

**Values**

| Value | What it means | Try |
|---|---|---|
| A number | depends on the property. For example, in [opacity](../images/filters.md#opacity), `0` makes an element invisible, and `1` doesn't make it see-through at all | `0.8`, `2` |

---

## Angles

An **angle** says how far something turns, or which way a gradient goes, which is the way its colours blend.

```css
.panel {
    transform: rotate(45deg);
}
```

The card on the left isn't turned, and the card on the right is turned by `45deg`:

<p><img src="../../../../images/css/reference/values/units/angle.webp" alt="Two gold rectangles. The first is level. The second is turned halfway to upright, clockwise" width="880"></p>

**Values**

| Value | What it means | Try |
|---|---|---|
| `deg` | an angle in degrees. There are 360 in a full turn | `45deg` |
| `turn` | an angle in full turns | `0.25turn` |
| `rad` | an angle in radians. There are about 6.28 in a full turn | `1rad` |
| `grad` | an angle in gradians. There are 400 in a full turn | `50grad` |

- **Angles** are used in [transform](../motion/transforms.md#transform),
  [gradients](../images/backgrounds.md#background-image), and `hue-rotate()` in
  [filter](../images/filters.md#filter) and [backdrop-filter](../images/filters.md#backdrop-filter).
- **In `rotate()`, a positive angle turns the element clockwise,** and a negative angle turns it anticlockwise.
- **Every angle except `0` needs a unit.**

---

## Times

A **time** says how long something takes, such as how long a change lasts.

```css
.panel {
    transition: transform 200ms ease-out;
}
```

Here, a change to the panel's [transform](../motion/transforms.md#transform) takes 200 milliseconds. `ease-out` isn't a time or a unit. It makes the change
start fast, then slow down. The [transition](../motion/transitions.md#transition) entry explains it, lists the
others and shows clips of them.

**Values**

| Value | What it means | Try |
|---|---|---|
| `ms` | a time in milliseconds. There are 1,000 in a second | `200ms` |
| `s` | a time in seconds | `0.3s` |

- **Times** are used in [transition](../motion/transitions.md#transition),
  [scroll-duration](../layout/scrolling/scrolling.md#scroll-duration),
  [tooltip-delay](../motion/tooltips.md#tooltip-delay) and
  [cycle-period](../images/backgrounds.md#cycle-period). **They always need a unit, even for `0s`.**
- In `transition`, a time also needs a digit before its decimal point, so write `0.2s`, not `.2s`.

---

## Shares of a grid's space

A **grid** is an element that lines up the elements inside it in columns and rows, like the slots of a chest. Say you
want two columns, with the second twice as wide as the first. You could give each a width in `px`, but those widths
stay the same if the grid gets wider or narrower. **`fr` says how to split the width instead of how wide to be.** It's
short for *fraction*.

```css
.grid {
    display: grid;
    grid-template-columns: 1fr 2fr;
}
```

`grid-template-columns` lists the width of each column, from left to right. CrystalGUI adds up the numbers before `fr`,
here `1 + 2 = 3`, and cuts the grid's width into that many equal pieces. The first column gets 1 piece and the second
gets 2. In a grid that's 300 pixels wide, a piece is 100 pixels, so the columns are 100 and 200 pixels wide. In a grid
that's 600 pixels wide, they're 200 and 400.

**A column with a width of its own takes that first,** and only what's left is cut up. In `60px 1fr 2fr`, the first
column takes 60 pixels of the 300. The other 240 make three pieces of 80, so those columns are 80 and 160 pixels wide.

Here's a grid 300 pixels wide with three elements in it, a gold, a blue and a green one. In each picture, only the
list of columns is different:

<p><img src="../../../../images/css/reference/values/units/share.webp" alt="Three bars, each split into a gold, a blue and a green part. With 1fr 1fr 1fr the parts are equal. With 1fr 2fr 1fr the blue one is twice as wide as the others. With 60px 1fr 2fr the gold one is narrow and the green one is twice as wide as the blue one" width="440"></p>

<details>
<summary>The rest of the CSS in this picture</summary>

```css
.grid {
    width: 300px;
    height: 40px;
    display: grid;
}
```

</details>

**Values**

| Value | What it means | Try |
|---|---|---|
| `fr` | one piece of the space that's left. `2fr` is two of them | `grid-template-columns: 1fr 2fr`, on an element with `display: grid` |

- **Rows work the same way,** with `grid-template-rows`, which splits the grid's height from top to bottom.
- **A gap between columns isn't cut up either.** With a [gap](../layout/basics/flexbox.md#gap) of `30px`, `1fr 2fr` splits 270 of the 300 pixels, into 90
  and 180.
- **`fr`** only works in [grid](../layout/basics/grid.md) columns and rows, in properties such as `grid-template-columns` and
  `grid-template-rows`.
