---
title: "Shorthands: set several properties at once"
description: Every shorthand with an example, what each value changes, and what happens when you leave one out.
sidebar_position: 15
kind: reference
---

# Shorthands: set several properties at once

A **shorthand** is a CSS property that sets several other properties at once. For example, you could use four lines to
add padding on all four sides of an element. In these examples, `.panel` is an element that holds other elements:

```css
.panel {
    padding-top: 10px;
    padding-right: 10px;
    padding-bottom: 10px;
    padding-left: 10px;
}
```

[padding](layout/basics/spacing.md#padding) is a shorthand for those four properties, so one line does the same job:

```css
.panel {
    padding: 10px;
}
```

Many of the examples use lengths, such as `10px`, or colours, such as `gold`. [Units](values/units.md) and [Colours](values/colours.md)
show all the other ways to write them.

| What you want to know | Where to look |
|---|---|
| How to make one side or value different | [Change one side or value](#change-one-side-or-value) |
| What each shorthand sets, with an example | [Every shorthand](#every-shorthand) |
| What each value changes in `padding: 4px 8px` | [One to four values](#one-to-four-values) |
| What `flex: 1` and `border: none` mean | [Other ways to write them](#other-ways-to-write-them) |

---

## Change one side or value

This shorthand sets the width, style and colour of the panel's border on all four sides. Here, `solid` means one
unbroken line. It isn't about whether you can see through the colour:

```css
.panel {
    border: 2px solid gold;
}
```

**A shorthand sets all of its properties, even if you leave some of their values out.** The tables in [Every
shorthand](#every-shorthand) say what it uses for the ones you leave out. To make one side or value different, **put its
property below the shorthand**:

```css
.panel {
    border: 2px solid gold;
    border-left-width: 6px;
}
```

The left border is `6px` wide, and the others are `2px`. If [border-left-width](borders/borders-and-corners.md#border-width) came first, [border](borders/borders-and-corners.md#border) would replace it,
and all four would be `2px`.

---

## Every shorthand

Use the values in the order shown, unless the table says they can go **in any order**. Each shorthand's link has all the
values it accepts. `currentcolor` means the element's own text colour.

---

### Placing an element by its edges

For an element with [position](layout/positioning/position.md#position): `absolute` or `relative`:

| Shorthand | What it sets | Example | What the example does | If you leave a value out |
|---|---|---|---|---|
| `inset` | [top, right, bottom and left](layout/positioning/position.md#top) | `inset: 8px` | puts an absolute element `8px` in from all four edges | it uses the value for the [opposite side](#one-to-four-values) |
| `inset-inline` | `left`, then `right` | `inset-inline: 0` | stretches an absolute element across its container | the right uses the same value as the left |
| `inset-block` | `top`, then `bottom` | `inset-block: 4px 12px` | keeps it `4px` from the top and `12px` from the bottom | the bottom uses the same value as the top |

---

### Names for one side

CSS also has names that say *inline* (across the line you read) and *block* (down the page). CrystalGUI lays text out
left to right and top to bottom, so each is another name for one side. They're handy in CSS copied from a website:

| Name | Is the same as |
|---|---|
| `margin-inline-start`, `padding-inline-start`, `inset-inline-start`, `border-inline-start` | `margin-left`, `padding-left`, `left`, `border-left` |
| `margin-inline-end` and the others ending `-inline-end` | the right side |
| `margin-block-start` and the others ending `-block-start` | the top |
| `margin-block-end` and the others ending `-block-end` | the bottom |
| `inline-size`, `block-size`, and their `min-` and `max-` forms | `width`, `height`, and theirs |
| `grid-gap`, `grid-row-gap`, `grid-column-gap` (old names) | [gap](layout/basics/flexbox.md#gap), `row-gap`, `column-gap` |

---

### Margins and padding

A **margin** is the space around an element. **Padding** is the space between an element's edges and its contents.

| Shorthand | What it sets | Example | What the example does | If you leave a value out |
|---|---|---|---|---|
| [margin](layout/basics/spacing.md#margin) | `margin-top`, `margin-right`, `margin-bottom` and `margin-left` | `margin: 8px 16px` | adds an `8px` margin above and below the element, and a `16px` margin on its left and right | it uses the value for the [opposite side](#one-to-four-values) |
| [margin-inline](layout/basics/spacing.md#margin-inline) | [margin-left](layout/basics/spacing.md#margin), then [margin-right](layout/basics/spacing.md#margin) | `margin-inline: 8px 24px` | adds an `8px` margin on the left, and a `24px` margin on the right | the right uses the same value as the left |
| [margin-block](layout/basics/spacing.md#margin-block) | [margin-top](layout/basics/spacing.md#margin), then [margin-bottom](layout/basics/spacing.md#margin) | `margin-block: 4px 12px` | adds a `4px` margin above the element, and a `12px` margin below it | the bottom uses the same value as the top |
| [padding](layout/basics/spacing.md#padding) | `padding-top`, `padding-right`, `padding-bottom` and `padding-left` | `padding: 10px 20px 14px` | adds `10px` of padding at the top, `20px` on the left and right, and `14px` at the bottom | it uses the value for the [opposite side](#one-to-four-values) |
| [padding-inline](layout/basics/spacing.md#padding-inline) | [padding-left](layout/basics/spacing.md#padding), then [padding-right](layout/basics/spacing.md#padding) | `padding-inline: 12px 32px` | adds `12px` of padding on the left, and `32px` on the right | the right uses the same value as the left |
| [padding-block](layout/basics/spacing.md#padding-block) | [padding-top](layout/basics/spacing.md#padding), then [padding-bottom](layout/basics/spacing.md#padding) | `padding-block: 6px` | adds `6px` of padding at the top, and `6px` at the bottom | the bottom uses the same value as the top |

---

### Borders

| Shorthand | What it sets | Example | What the example does | If you leave a value out |
|---|---|---|---|---|
| [border](borders/borders-and-corners.md#border) | the width, style and colour of the border on all four sides. Its properties are [border-top-width](borders/borders-and-corners.md#border-width), [border-top-style](borders/borders-and-corners.md#border-style) and [border-top-color](borders/borders-and-corners.md#border-color), and the same three for `right`, `bottom` and `left`. The values can go **in any order** | `border: 2px solid gold` | draws a gold line around the element, `2px` thick | the width is `3px`, the style is `solid` and the colour is `currentcolor` |
| [border-top](borders/borders-and-corners.md#border-top) | [border-top-width](borders/borders-and-corners.md#border-width), [border-top-style](borders/borders-and-corners.md#border-style) and [border-top-color](borders/borders-and-corners.md#border-color). The values can go **in any order** | `border-top: 4px solid gold` | draws a gold line along the top, `4px` thick. The other sides don't change | the width is `3px`, the style is `solid` and the colour is `currentcolor` |
| [border-right](borders/borders-and-corners.md#border-right) | [border-right-width](borders/borders-and-corners.md#border-width), [border-right-style](borders/borders-and-corners.md#border-style) and [border-right-color](borders/borders-and-corners.md#border-color). The values can go **in any order** | `border-right: 1px solid gold` | draws a gold line down the right side, `1px` thick. Its style is `solid`, because the example leaves it out | the width is `3px`, the style is `solid` and the colour is `currentcolor` |
| [border-bottom](borders/borders-and-corners.md#border-bottom) | [border-bottom-width](borders/borders-and-corners.md#border-width), [border-bottom-style](borders/borders-and-corners.md#border-style) and [border-bottom-color](borders/borders-and-corners.md#border-color). The values can go **in any order** | `border-bottom: none` | removes the bottom border. The other sides don't change | the width is `3px`, the style is `solid` and the colour is `currentcolor` |
| [border-left](borders/borders-and-corners.md#border-left) | [border-left-width](borders/borders-and-corners.md#border-width), [border-left-style](borders/borders-and-corners.md#border-style) and [border-left-color](borders/borders-and-corners.md#border-color). The values can go **in any order** | `border-left: 6px solid tomato` | draws an orange-red line down the left side, `6px` thick. The other sides don't change | the width is `3px`, the style is `solid` and the colour is `currentcolor` |
| [border-width](borders/borders-and-corners.md#border-width) | `border-top-width`, `border-right-width`, `border-bottom-width` and `border-left-width` | `border-width: 1px 4px` | makes the border `1px` thick at the top and bottom, and `4px` thick on the left and right | it uses the value for the [opposite side](#one-to-four-values) |
| [border-style](borders/borders-and-corners.md#border-style) | `border-top-style`, `border-right-style`, `border-bottom-style` and `border-left-style` | `border-style: none solid` | removes the top and bottom borders, and keeps the ones on the left and right | it uses the value for the [opposite side](#one-to-four-values) |
| [border-color](borders/borders-and-corners.md#border-color) | `border-top-color`, `border-right-color`, `border-bottom-color` and `border-left-color` | `border-color: gold tomato` | makes the top and bottom borders gold, and the left and right ones orange-red | it uses the value for the [opposite side](#one-to-four-values) |

- **A border needs a style to show.** [border-style](borders/borders-and-corners.md#border-style) alone draws one `3px` wide, but
  [border-width](borders/borders-and-corners.md#border-width) or [border-color](borders/borders-and-corners.md#border-color) alone draws nothing.

---

### Round corners

| Shorthand | What it sets | Example | What the example does | If you leave a value out |
|---|---|---|---|---|
| [border-radius](borders/borders-and-corners.md#border-radius) | how round the corners are: [border-top-left-radius](borders/borders-and-corners.md#border-top-left-radius), [border-top-right-radius](borders/borders-and-corners.md#border-top-right-radius), [border-bottom-right-radius](borders/borders-and-corners.md#border-bottom-right-radius) and [border-bottom-left-radius](borders/borders-and-corners.md#border-bottom-left-radius) | `border-radius: 12px 4px` | rounds the top left and bottom right corners by `12px`, and the other two by `4px` | it uses the value for the [opposite corner](#one-to-four-values) |
| [border-top-left-radius](borders/borders-and-corners.md#border-top-left-radius) | how far the top left corner's curve goes across, then down | `border-top-left-radius: 20px 8px` | makes a wide curve that goes `20px` across and `8px` down | both use the same value |
| [border-top-right-radius](borders/borders-and-corners.md#border-top-right-radius) | how far the top right corner's curve goes across, then down | `border-top-right-radius: 16px` | makes an even curve that goes `16px` across and `16px` down | both use the same value |
| [border-bottom-right-radius](borders/borders-and-corners.md#border-bottom-right-radius) | how far the bottom right corner's curve goes across, then up | `border-bottom-right-radius: 0` | makes the corner square. The other corners don't change | both use the same value |
| [border-bottom-left-radius](borders/borders-and-corners.md#border-bottom-left-radius) | how far the bottom left corner's curve goes across, then up | `border-bottom-left-radius: 8px 24px` | makes a tall curve that goes `8px` across and `24px` up | both use the same value |

---

### Outlines and backgrounds

An **outline** is a line around an element. Unlike a border, it doesn't take up any space. CrystalGUI's default CSS
rules, called **built-in styles**, give every element `outline-offset: -2px`. So unless you set [outline-offset](borders/outlines.md#outline-offset)
yourself, a `2px` outline is just inside the element's edges.

| Shorthand | What it sets | Example | What the example does | If you leave a value out |
|---|---|---|---|---|
| [outline](borders/outlines.md#outline) | [outline-width](borders/outlines.md#outline-width), [outline-style](borders/outlines.md#outline-style) and [outline-color](borders/outlines.md#outline-color), **in any order**. You can use a picture or a gradient [instead](#other-ways-to-write-them) | `outline: 2px solid gold` | draws a gold line around the element, just inside its edges, `2px` thick | the width is `3px`, the style is `solid` and the colour is `currentcolor` |
| [outline-offset](borders/outlines.md#outline-offset) | the gap between the element and its outline at the top, right, bottom and left | `outline-offset: 4px` | leaves a `4px` gap between the element and its outline on all four sides. A negative value, such as `-4px`, moves the outline inwards | it uses the value for the [opposite side](#one-to-four-values) |
| [background](images/backgrounds.md#background) | every `background-` property: the images and colour, then [background-position](images/backgrounds.md#background-position), [background-attachment](images/backgrounds.md#background-attachment), [background-size](images/backgrounds.md#background-size) after a `/`, [background-repeat](images/backgrounds.md#background-repeat) and up to two boxes. It also resets [background-tint](images/backgrounds.md#background-tint) | `background: url("mymod:textures/gui/scroll.png") center / contain no-repeat #2b2118` | draws one copy of the picture, as big as fits, in the middle of dark brown | each property goes back to its default value |
| [background-position](images/backgrounds.md#background-position) | <a id="background-position-x"></a>`background-position-x` and <a id="background-position-y"></a>`background-position-y` | `background-position: right 8px top` | puts the picture 8 pixels in from the right, at the top | the way you leave out is `center`. On its own, `background-position-x` also takes `x-start` and `x-end`, which are `left` and `right`, and `background-position-y` takes `y-start` and `y-end`, which are `top` and `bottom` |
| [border-image](borders/border-images.md#border-image) | [border-image-source](borders/border-images.md#border-image-source), [border-image-slice](borders/border-images.md#border-image-slice), [border-image-width](borders/border-images.md#border-image-width), [border-image-outset](borders/border-images.md#border-image-outset) and [border-image-repeat](borders/border-images.md#border-image-repeat). A `/` goes before the width, and another before the outset | `border-image: url("mymod:textures/gui/jewels.png") 16 round` | cuts the picture 16 pixels in from each edge, draws the pieces as the border and repeats the sides | that property goes back to its default value |
| [outline-image](borders/outline-images.md) | the same for an outline, with no outset | `outline-image: url("mymod:textures/gui/jewels.png") 16 round` | draws the pieces as the outline | that property goes back to its default value |
| [mask](images/masks-and-clipping.md#mask) | [mask-image](images/masks-and-clipping.md#mask-image) and [mask-composite](images/masks-and-clipping.md#mask-composite), for each picture in a list | `mask: url("mymod:textures/gui/heart.png")` | cuts the element to the heart's shape | without a composite, each picture adds to the others. It doesn't set the mask's size or position |

**[background](images/backgrounds.md#background) always sets [background-tint](images/backgrounds.md#background-tint) back to white,** which doesn't change the image. If you want a tint, put
`background-tint` below `background`.

---

### Layout and scrolling

| Shorthand | What it sets | Example | What the example does | If you leave a value out |
|---|---|---|---|---|
| [flex](layout/basics/flexbox.md#flex) | `flex-grow`, `flex-shrink` and `flex-basis` | `flex: 1 0 120px` | if its container is a row, the element starts `120px` wide. It can grow into empty space (`1`), but it doesn't shrink (`0`). In a column, this changes its height instead | `flex-grow` and `flex-shrink` are `1`, and `flex-basis` is `0` |
| <a id="flex-flow"></a>`flex-flow` | [flex-direction](layout/basics/flexbox.md#flex-direction) and [flex-wrap](layout/basics/flexbox.md#flex-wrap), **in any order** | `flex-flow: row wrap` | lays the elements out in a row that goes onto more lines when it's full | the direction is `column`, which is CrystalGUI's own default, and there's no wrapping |
| <a id="place-content"></a>`place-content` | [align-content](layout/basics/flexbox.md#align-content), then [justify-content](layout/basics/flexbox.md#justify-content) | `place-content: center` | centres the elements both ways | the second uses the same value as the first |
| <a id="place-items"></a>`place-items` | [align-items](layout/basics/flexbox.md#align-items), then [justify-items](layout/basics/flexbox.md#justify-items-and-justify-self) | `place-items: center` | in a grid, centres each element in its cell | the second uses the same value as the first |
| <a id="place-self"></a>`place-self` | [align-self](layout/basics/flexbox.md#align-self), then [justify-self](layout/basics/flexbox.md#justify-items-and-justify-self) | `place-self: end center` | in a grid, puts this element at the bottom middle of its cell | the second uses the same value as the first |
| <a id="grid-area"></a>`grid-area` | [grid-row](layout/basics/grid.md#grid-row) and [grid-column](layout/basics/grid.md#grid-column), written `row start / column start / row end / column end` | `grid-area: 1 / 2 / 3 / 4` | covers rows 1 to 3 and columns 2 to 4. A single name, such as `grid-area: header`, puts the element in that named area | what's left out is `auto`, or the same name |
| [overflow](layout/scrolling/scrolling.md#overflow) | `overflow-x` (across), then `overflow-y` (down) | `overflow: hidden scroll` | on a [ScrollerView](element-types.md#containers-tabs-and-scrolling), shows the scrollbar for going up and down, even if everything fits. It never shows the one for going left and right | both use the same value |
| [cursor](values/cursors.md#cursor) | the shape of the mouse pointer, and any pictures to use for it, which go **first** | `cursor: url("mymod:textures/gui/jewels.png") 8 8, pointer` | shows the picture as the pointer, with its point 8 pixels in from the top left. If the picture can't be used, you get the pointing hand | there's no picture, even if the element's container had one |

- **In [flex](layout/basics/flexbox.md#flex), the size can go before the two numbers or after them,** so `flex: 120px 1` and
  `flex: 1 120px` are the same. It can't go between them.
- **A `0` without a unit is read as a number first.** It's only the size if both numbers are already written:
  - In `flex: 1 0`, the `0` sets [flex-shrink](layout/basics/flexbox.md#flex), so **the element can't shrink**. The size is also
    `0`, but only because you left it out. There's no message in the game's log.
  - In `flex: 1 0px`, the `0px` is the size, so the element can shrink.
  - In `flex: 1 1 0`, both numbers come first, so the last `0` is the size.
- **On any element, `overflow: hidden` cuts off contents that don't fit.** To let players scroll to the rest, put the
  contents in a `ScrollerView`. That's a Java class for an element that players can scroll. In Java,
  `new ScrollerView()` makes one. Then append your contents to it. In CSS, choose it with its type, `scrollerview`, or
  give it a class. That's also the element to use `overflow: hidden scroll` on.
- **[gap](layout/basics/flexbox.md#gap) also uses one or two values, but it isn't a shorthand,** so it doesn't set `row-gap` or
  `column-gap`. If an element has `row-gap` as well as `gap`, its `row-gap` sets the space between rows, whichever one
  you write first. `column-gap` does the same for the space between columns.

---

### Transforms and text

| Shorthand | What it sets | Example | What the example does | If you leave a value out |
|---|---|---|---|---|
| [animation](motion/animations.md#animation) | all eight animation properties. The values can go **in any order**, and commas separate several animations | `animation: pulse 1s infinite` | plays the `pulse` keyframes every second, forever | each one left out is its default |
| [transform-origin](motion/transforms.md#transform-origin) | the point that an element turns, resizes and slants around. The first value says how far across that point is, and the second says how far down. Words, such as `left` and `top`, can go **in any order** | `transform-origin: left bottom` | if [transform](motion/transforms.md#transform) turns the element, it turns around its bottom left corner instead of its middle | the one you leave out is `center` |
| [fill](text/effects.md#fill) | [fill-color](text/effects.md#fill-color) and [fill-image](text/effects.md#fill-image), a colour **last** | `fill: gold` | fills the letters with gold | the colour is `currentcolor`, or there's no image |
| [stroke](text/effects.md#stroke) | [stroke-color](text/effects.md#stroke-color) and [stroke-image](text/effects.md#stroke-image), a colour **last** | `stroke: gold` | draws a gold line around each letter, as thick as [stroke-width](text/effects.md#stroke-width) says | the colour is `transparent`, or there's no image |
| [text-offset](text/lines-and-wrapping.md#text-offset) | how far the text moves across, then down | `text-offset: 2px 4px` | moves the text `2px` to the right and `4px` down. Negative values move it left or up | the text doesn't move up or down |
| `font` | [font-style](text/fonts.md#font-style) and [font-weight](text/fonts.md#font-weight) first, then [font-size](text/fonts.md#font-size), [line-height](text/lines-and-wrapping.md#line-height) after a `/`, and [font-family](text/fonts.md#font-family) | `font: italic bold 16px/1.5 sans-serif` | makes the text italic, bold and `16px`, with lines `24px` tall, in the plain sans font. **The size and a family are needed,** or the whole line is skipped | the style, weight and line height are `normal` |
| <a id="text-decoration"></a>`text-decoration` | [text-decoration-line](text/lines-and-wrapping.md#text-decoration-line), [text-decoration-color](text/lines-and-wrapping.md#text-decoration-color), [text-decoration-style](text/lines-and-wrapping.md#text-decoration-style) and [text-decoration-thickness](text/lines-and-wrapping.md#text-decoration-thickness), in any order | `text-decoration: underline gold` | draws a gold line under the text | there's no line, the colour is `currentcolor`, the style is `solid`, or the thickness is `auto` |
| [text-wrap](text/lines-and-wrapping.md#text-wrap) | whether text wraps, `wrap` or `nowrap`, which it keeps in [white-space](text/lines-and-wrapping.md#white-space), and how the lines are shared, such as `balance` | `text-wrap: balance` | makes a heading's lines about the same length | `white-space` doesn't change, and the lines are shared as usual |
| <a id="text-wrap-mode"></a>`text-wrap-mode` | [white-space](text/lines-and-wrapping.md#white-space), as `wrap` or `nowrap` | `text-wrap-mode: nowrap` | keeps the text on one line | there's nothing to leave out |

You can also use a shorthand's name in [transition](motion/transitions.md#transition). It includes all the
properties that the shorthand sets.

---

## One to four values

With [margin](layout/basics/spacing.md#margin), [padding](layout/basics/spacing.md#padding), [border-width](borders/borders-and-corners.md#border-width), [border-style](borders/borders-and-corners.md#border-style), [border-color](borders/borders-and-corners.md#border-color) and [outline-offset](borders/outlines.md#outline-offset), you can set all four
sides with one to four values. **They start at the top and go clockwise:**

| What you write | Top | Right | Bottom | Left |
|---|---|---|---|---|
| `padding: 4px` | `4px` | `4px` | `4px` | `4px` |
| `padding: 4px 8px` | `4px` | `8px` | `4px` | `8px` |
| `padding: 4px 8px 12px` | `4px` | `8px` | `12px` | `8px` |
| `padding: 4px 8px 12px 16px` | `4px` | `8px` | `12px` | `16px` |

**Any side you leave out uses the value of the opposite side.** If there's only one value, all four sides use it.

- **If CrystalGUI can't use one of the values, it only skips the sides that use that value.** The game's log names each
  side separately, such as [padding-left](layout/basics/spacing.md#padding).
- **If there are more than four values, CrystalGUI skips the whole shorthand.** The game's log has a message with
  `which the shorthand does not take` in it.

**[border-radius](borders/borders-and-corners.md#border-radius) works in the same way, but with corners.** It starts at the top left and goes clockwise. Any corner
you leave out uses the value of the opposite corner:

| What you write | Top left | Top right | Bottom right | Bottom left |
|---|---|---|---|---|
| `border-radius: 4px` | `4px` | `4px` | `4px` | `4px` |
| `border-radius: 4px 8px` | `4px` | `8px` | `4px` | `8px` |
| `border-radius: 4px 8px 12px` | `4px` | `8px` | `12px` | `8px` |
| `border-radius: 4px 8px 12px 16px` | `4px` | `8px` | `12px` | `16px` |

To make the corners' curves wider than they are tall, or taller than they are wide, see the
[border-radius](borders/borders-and-corners.md#border-radius) entry.

---

## Other ways to write them

Some shorthands also have a shorter way to write them, or accept their values in a different form:

| What you write | What it does |
|---|---|
| `border: 2px solid` | draws a `2px` border in the element's own text colour |
| `border: solid gold` | draws a gold border, `3px` thick |
| `border: none` | removes the border from all four sides |
| `border-radius: 40px / 12px` | makes every corner's curve `40px` wide and `12px` tall. The widths come before the `/`, and the heights come after it. Each side of the `/` can have one to four values |
| `outline: none` | removes the outline |
| `outline: solid` | draws an outline `3px` wide in the element's own text colour. A picture or a gradient is [outline-image](borders/outline-images.md#outline-image-source)'s |
| `background: #2b2118` | makes the background dark brown, and removes any picture or gradient |
| `background: none` | removes the background's colour, and any picture or gradient |
| `flex: 1` | the same as `flex: 1 1 0px`. The element starts at `0`, then takes a share of the empty space |
| `flex: 120px` | the same as `flex: 1 1 120px`. The element starts at `120px`, then grows or shrinks to fit |
| `flex: 0 0 120px` | keeps the element at `120px`. It doesn't grow or shrink |
| `flex: auto` | the same as `flex: 1 1 auto`. The element starts at its own size, then grows or shrinks to fit |
| `flex: none` | the same as `flex: 0 0 auto`. The element keeps its own size |
| `transform-origin: left` | the middle of the left edge. `top` on its own is the middle of the top edge |
| `transform-origin: 0 20px` | a point on the left edge, `20px` from the top |
| `stroke: none` | removes the line around the letters |
