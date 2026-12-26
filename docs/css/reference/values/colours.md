---
title: "Colours: every way to write one, and all 148 names"
description: Names, hex codes, rgb(), hsl(), oklch(), color(), mixes and see-through colours, with all 148 colour names.
sidebar_position: 2
kind: reference
---

# Colours: every way to write one, and all 148 names

<!-- remake: python tools/studio/studio.py take css/reference/values/colours -->

A line such as `color: gold` says what colour to draw something in, here the letters of some text. The part after the
colon is the colour, and a name such as `gold` is only one way to write it. There are 148 names, but a screen can show
millions of colours, so for the rest you write a code or some amounts. You can also let CSS work a colour out, by mixing
two or by changing one.

Here are eight cards. Each one's background is written a different way, shown above it. The seventh is see-through, so
you can see the picture behind it:

<p><img src="../../../../images/css/reference/values/colours/overview.webp" alt="Eight cards, each labelled with its CSS: tomato red, a sea green, a royal blue, a violet, a turquoise, a purple mixed from red and blue, a see-through gold over a garden picture, and a turquoise made from gold" width="880"></p>

<details>
<summary>The rest of the CSS in this picture</summary>

```css
.card {
    width: 190px;
    height: 80px;
}
```

</details>

Find what you have, or what you want to do:

| What you want | For example | Where it is |
|---|---|---|
| A colour by its name | `color: gold` | [Every colour name](#every-colour-name) |
| The exact colour a drawing program gives you | `color: #d9a93f` | [Write a colour](#write-a-colour) |
| Amounts of red, green and blue | `color: rgb(217 169 63)` | [Write a colour](#write-a-colour) |
| Amounts from `0` to `1`, as a game's code or shader writes them | `color: color(srgb 0.64 0.28 0.82)` | [Amounts from 0 to 1](#write-amounts-from-0-to-1-with-color) |
| To pick a hue, then how strong and how light it is. The **hue** is where a colour is on a colour wheel, such as red, gold or blue | `color: hsl(40 66% 55%)` | [Write a colour](#write-a-colour) |
| Different hues that look equally bright | `color: oklch(75% 0.12 80)` | [Write a colour](#write-a-colour) |
| A colour you can partly see through | `background: rgb(217 169 63 / 50%)` | [Write a colour](#write-a-colour) |
| No colour at all | `background: transparent` | [Write a colour](#write-a-colour) |
| A different colour in light and dark themes | `color: light-dark(#2b2118, #f4ead8)` | [Write a colour](#write-a-colour) |
| Two colours mixed | `background: color-mix(in srgb, red, blue)` | [Mix two colours](#mix-two-colours) |
| A lighter, darker or turned version of a colour | `color: oklch(from #d9a93f l c 200)` | [Make a colour from another one](#make-a-colour-from-another-one) |
| The same colour as the element's text | `border: 2px solid currentcolor` | [Where currentcolor works](#where-currentcolor-works) |

Not every property takes a colour. Each property has its own section on one of the reference pages, such as
[color](../text/effects.md#color). That section is called its **entry**, and it says what the property accepts. In the
examples, `.panel` is an element that holds other elements, and `.title` is some text.

- **Colour names and hex colours can use capital letters,** so `GOLD` is the same as `gold`.
- **If CrystalGUI can't use a colour, it usually skips that whole line,** as if you hadn't written it.
  [Units](units.md) shows the message the game's log has then.

To give a colour a name of your own and use it in several places, see
[Variables: reuse colours and sizes](../../core/13-variables.md).

---

## Write a colour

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
| A system colour | a web name for a part of a computer's own look, such as `canvas` for the page and `canvastext` for its writing. CrystalGUI has one fixed set, the light one, so prefer your own colours. It's there for CSS copied from the web | `buttonface`, a pale grey |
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
| `color(space amount amount amount)` | three amounts, each usually from `0` to `1`. See [Amounts from 0 to 1](#write-amounts-from-0-to-1-with-color) | `color(srgb 0.64 0.28 0.82)` is a purple, `#a347d1` |
| `contrast-color(colour)` | black or white, whichever is easier to read on that colour | `color: contrast-color(#1f3a5f)` makes white text, and `color: contrast-color(pink)` makes black |
| `light-dark(light, dark)` | two colours: the first for an element in a light [theme](../../core/15-themes.md), such as Crystal Light, and the second for an element in any other theme | `color: light-dark(#2b2118, #f4ead8)` makes dark brown text in a light theme, and cream text in a dark one |
| `color-mix(in space, colour, colour)` | two colours mixed together. See [Mix two colours](#mix-two-colours) | `color-mix(in srgb, red, blue)` is purple, `#800080` |
| `transparent` | a colour that's completely invisible | `transparent` |
| `currentcolor` | the element's own [color](../text/effects.md#color). [Only some properties accept it](#where-currentcolor-works) | `currentcolor` |

<a id="color-scheme"></a>

**`color-scheme` chooses the side yourself,** for an element and everything inside it, whatever the theme. A parchment
panel in a dark theme can still take the light colours:

```css
.parchment {
    color-scheme: light;
    background: light-dark(#e8dcc0, #3b3326);
    color: light-dark(#2b2118, #f4ead8);
}
```

It takes `light`, `dark`, or `normal`, which gives the choice back to the theme. `light dark` also gives it back. CSS from the web sometimes puts `only` in front, as `only light`, which is the same as `light` here.

Its values are `light`, `dark`, and `normal` or `light dark`, which give the theme's side back.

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

Here's the gold written nine of these ways. The see-through ones have the garden behind them:

<p><img src="../../../../images/css/reference/values/colours/write.webp" alt="Nine swatches. #d9a93f, rgb(217 169 63) and hsl(40 66% 55%) are the same gold. #fd5 is a pale yellow. #d9a93f80 and hsl with / 50% are the gold, half see-through over the garden. oklch(0.75 0.12 80) is a slightly softer gold, hwb(40 10% 15%) a deeper orange gold, and color(srgb 0.64 0.4 0.9) a violet" width="880"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.card {
    width: 190px;
    height: 80px;
}
```

</details>

---

## Write amounts from 0 to 1 with color()

Game code and shaders often write a colour as numbers from `0` to `1`, such as `0.64, 0.28, 0.82`: how much red, green
and blue, where `1` is as much as possible. `color()` takes numbers like those, so you don't have to turn them into
numbers up to `255`:

```css
.panel {
    background: color(srgb 0.64 0.28 0.82);
}
```

This is a purple, `#a347d1`, the same as `rgb(163.2 71.4 209.1)`.

The first word, here `srgb`, says which space the numbers are in. The same numbers can be a different colour in another
one. Both of these cards say `0.5 0.5 0.5`:

<p><img src="../../../../images/css/reference/values/colours/color-spaces.webp" alt="Two grey cards. The one labelled srgb is a middle grey. The one labelled srgb-linear is much paler" width="440"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.card {
    width: 190px;
    height: 80px;
}
```

</details>

That first word is the **colour space**. It says what the three numbers measure. **If your numbers are ordinary red, green and blue, write `srgb`.** It's what hex
colours and `rgb()` use. The others are for numbers from a program that says which space it used:

| Space | What its three numbers are | Try |
|---|---|---|
| `srgb` | ordinary red, green and blue | `color(srgb 0.5 0.5 0.5)` is a grey, `#808080` |
| `srgb-linear` | amounts of red, green and blue **light**, as many shaders count them | `color(srgb-linear 0.5 0.5 0.5)` is a much paler grey, `#bcbcbc`, because half the light looks brighter than halfway to white |
| `display-p3` | red, green and blue for screens that show stronger colours, such as many phones and Macs | `color(display-p3 0.8 0.6 0.2)` |
| `a98-rgb` | Adobe RGB, which photo programs use | `color(a98-rgb 0.8 0.6 0.2)` |
| `prophoto-rgb` | ProPhoto RGB, which photo programs use for editing | `color(prophoto-rgb 0.8 0.6 0.2)` |
| `rec2020` | Rec. 2020, which very high resolution video uses | `color(rec2020 0.8 0.6 0.2)` |
| `xyz-d65` | CIE XYZ, which scientific tools use. The three numbers are called `x`, `y` and `z`, and aren't red, green and blue | `color(xyz-d65 0.9505 1 1.089)` is white |
| `xyz` | another name for `xyz-d65` | `color(xyz 0.9505 1 1.089)` is white |
| `xyz-d50` | CIE XYZ measured with a warmer white, which printing uses | `color(xyz-d50 0.9643 1 0.8251)` is white |

- **Each amount can also be a percentage,** where `100%` is `1`: `color(srgb 64% 28% 82%)` is the same purple.
- **End with `/` and how solid the colour is** to see through it, as in `rgb()`: `color(srgb 0.64 0.28 0.82 / 50%)`.
- **Put spaces between the parts, not commas.**
- **The brackets need a space name first.** `(0.64, 0.28, 0.82)` and `vec4(0.64, 0.28, 0.82, 1)` aren't CSS. <!-- wrong -->
- **A colour stronger than a screen can show comes out as the nearest one it can.** CrystalGUI limits red, green and
  blue one at a time, so `color(display-p3 1 0 0)` is plain red, `#ff0000`, even on a screen that can show a stronger
  one. A web browser on such a screen would show the stronger red.
- **`calc()` doesn't work inside `color()`,** except in [a colour made from another one](#make-a-colour-from-another-one).

---

## Mix two colours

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
  `lch`, `display-p3`, `a98-rgb`, `prophoto-rgb`, `rec2020`, `xyz`, `xyz-d50` and `xyz-d65`.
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
- **`currentcolor` works in either colour** on the properties that take a plain colour, such as
  [background-color](../images/backgrounds.md#background-color). It doesn't on a border's, outline's or letter's
  colour.

Here's each mix in the table:

<p><img src="../../../../images/css/reference/values/colours/mix.webp" alt="Six swatches. Red and blue in srgb: purple. 30% gold and white in oklab: cream. Gold and transparent: the gold, half see-through over the garden. 30% gold and 20% white: a pale gold, half see-through. Gold and blue in oklch: green. The same with longer hue: pink" width="880"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.card {
    width: 190px;
    height: 80px;
}
```

</details>

---

## Make a colour from another one

Write `from` and a colour at the start of `rgb()`, `hsl()`, `hwb()`, `lab()`, `lch()`, `oklab()`, `oklch()` or
`color()`. Then you can use that colour's own amounts, by their letters, and change only the ones you want:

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
| `color()` | `r`, `g` and `b`, usually `0` to `1`. In the `xyz` spaces, `x`, `y` and `z` |

Each `h` is a hue in degrees, from `0` to `360`.

In `color()`, the space comes after the colour you start from. `color(from #d9a93f srgb r g b / 50%)` is the gold, half
see-through.

- **Every function also has `alpha`,** from `0` to `1`. If you leave out the `/` part, the new colour is as solid as
  the one you started from. `rgb(from #d9a93f r g b / 50%)` is the same gold, half see-through: `#d9a93f80`.
- **You can put the letters in any order.** `rgb(from red b g r)` swaps red and blue, so it's blue, `#0000ff`.
- **To change an amount, use `calc()`** with `+`, `-`, `*`, `/`, brackets, numbers and the letters.
  `hsl(from #d9a93f h s calc(l - 20))` takes `20` off the gold's lightness, so it's a darker gold, `#956f1d`. This is
  the only place where CrystalGUI can do sums.
- **The colour after `from` can be a CSS variable,** such as `oklch(from var(--gold) calc(l + 0.1) c h)`, a lighter
  `--gold`. It can't be `currentcolor`.

Here's the gold, then five colours made from it:

<p><img src="../../../../images/css/reference/values/colours/from.webp" alt="Six swatches. The gold itself. oklch from the gold with hue 200: turquoise. hsl from the gold with 20 off its lightness: a darker gold. rgb from the gold with / 50%: the gold, half see-through over the garden. rgb from the gold with b g r: red and blue swapped, a sky blue. oklch from the gold with 0.1 more lightness: a lighter gold" width="880"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.card {
    width: 190px;
    height: 80px;
}
```

</details>

---

## Where currentcolor works

`currentcolor` always means the [color](../text/effects.md#color) of the element that CrystalGUI is drawing. If an element inherits a value that
uses `currentcolor`, it uses its **own** `color`, not its parent's.

**These accept `currentcolor`:**

- every [border](../borders/borders-and-corners.md#border) property that can set a colour, such as `border`, [border-left](../borders/borders-and-corners.md#border-left), [border-color](../borders/borders-and-corners.md#border-color) and
  [border-left-color](../borders/borders-and-corners.md#border-color)
- [outline](../borders/outlines.md#outline) and [outline-color](../borders/outlines.md#outline-color)
- [text-shadow](../text/effects.md#text-shadow), [box-shadow](../borders/box-shadow.md#box-shadow) and
  [picture-shadow](../images/effects.md#picture-shadow)
- [text-decoration-color](../text/lines-and-wrapping.md#text-decoration-color), [fill-color](../text/effects.md#fill-color), [caret-color](../text/text-boxes.md#caret-color), [stroke](../text/effects.md#stroke) and
  [stroke-color](../text/effects.md#stroke-color)
- `drop-shadow()` in [filter](../images/filters.md#filter)
- [color](../text/effects.md#color), where it means the colour the element would inherit
- [background](../images/backgrounds.md#background), [background-color](../images/backgrounds.md#background-color),
  [background-tint](../images/backgrounds.md#background-tint), [overlay-tint](../images/overlays.md#overlay-tint) and
  [selection-color](../text/text-boxes.md#selection-color)

Other properties don't, such as a gradient's colours. In `@keyframes` and in a style set from Java, it's black on the
properties in the last two lines.

---

<a id="accent-color"></a>

## Colour the controls with accent-color

Controls highlight what's on or filled in, such as a checked checkbox or the filled part of a slider. The theme picks
that colour. In CrystalGUI's own themes it's green on checkboxes, switches and sliders, and blue elsewhere.
`accent-color` changes it all to one colour, for an element and everything inside it.

```java
UIElement options = new UIElement();
options.addClass("options");
Checkbox hide = new Checkbox();
hide.setText("Hide accepted quests");
options.append(hide);
options.append(new Switch());
```

```css
.options {
    accent-color: #e0a030;
}
```

The same controls without it, and with it:

<p><img src="../../../../images/css/reference/values/colours/accent-color.webp" alt="Two columns of a checked checkbox, a switch that's on and a slider. In the first, they're filled in green. In the second, in gold" width="724"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.card {
    width: 190px;
    height: 80px;
}
```

</details>

| Value | What it does | Try |
|---|---|---|
| A colour | uses it as the accent, with a lighter shade of it for hover | `accent-color: tomato` |
| `var(--...)` | uses a variable's colour, with no lighter shade | `accent-color: var(--quest-gold)` |

- **It works in a stylesheet,** not in a style set from Java.
- **At the moment, `auto` changes nothing.** An element keeps its container's accent colour.
- **It sets the theme's `--accent`, `--accent-hover` and `--accent-soft` variables,** so your own rules can use them
  too, such as `border-color: var(--accent)`. It also sets the variables that fill checkboxes, switches, sliders and
  progress bars.

**Default:** `auto` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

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
