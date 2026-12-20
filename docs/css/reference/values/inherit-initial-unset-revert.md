---
title: Inherited properties, and inherit, initial, unset and revert
description: Which properties pass from an element to what's inside it, and the four words that copy or undo a value.
sidebar_position: 5
kind: reference
---

# Inherited properties, and inherit, initial, unset and revert

<!-- remake: python tools/studio/studio.py take css/reference/values/inherit-initial-unset-revert -->

Every CSS property takes these four words as its value. Instead of giving a value of your own, they say **where the
value should come from**. They're mostly for undoing a rule you can't remove, such as one from a shared stylesheet.

The panel has `24px` of padding, and a rule gives its button `6px 40px` of padding. Each of the others adds one more
line for the button's padding. (`unset` isn't shown here: padding isn't inherited, so it does the same as `initial`.
The next picture shows it on a property that is.)

<p><img src="../../../../images/css/reference/values/inherit-initial-unset-revert/words.webp" alt="Four teal panels with a red Claim button each. The first button is wide. With initial it is tight around its word. With inherit it is padded as much as the panel, so it is tall. With revert it has CrystalGUI's ordinary button padding" width="880"></p>

<details>
<summary>The rest of the CSS in this picture</summary>

```css
.scene {
    padding: 24px;
    background: #1f5c5c;
}

.scene button {
    padding: 6px 40px;
    background: tomato;
}
```

</details>

| Word | The value comes from | Try |
|---|---|---|
| `initial` | the property's own default value, as if no rule had ever set it. Padding's is `0` | `padding: initial` |
| `inherit` | the container's value, even for a property that isn't usually inherited | `padding: inherit` |
| `unset` | the container, if the property is [inherited](../../core/07-inheritance.md), and otherwise the default value | `color: unset` |
| `revert` | CrystalGUI's default CSS rules, called built-in styles, as if your own stylesheets hadn't set it | `padding: revert` |

`color` is inherited, so `unset` takes the container's value there. Here the panel's text is gold, and a rule makes the
text inside it tomato red. Each card adds one more line for the text's colour:

```css
.scene {
    color: #ffd257;
    background: #1f5c5c;
}

.scene text {
    color: tomato;
}
```

<p><img src="../../../../images/css/reference/values/inherit-initial-unset-revert/color.webp" alt="Four teal panels with the words Wolf den. With color tomato, they're tomato red. With inherit, gold, from the panel. With initial, white, color's own default value. With unset, gold again, because color is inherited" width="880"></p>

`revert` gives gold here too: CrystalGUI's built-in styles don't set a colour for text, so without your rule it inherits
the panel's.

- **`initial` gives CrystalGUI's default, which sometimes differs from a web browser's.** For example, elements don't
  shrink here unless you ask, so `flex-shrink: initial` is `0`.
- **At the moment, `revert-layer` doesn't work.**

---

## all

`all` sets every property at once to one of these four words.

```css
.plain-button {
    all: unset;
}
```

This takes every style off the button, including the built-in ones: no background, no border, no padding. It still
works when players click it. Add your own styles below `all` to start from a blank element.

<p><img src="../../../../images/css/reference/values/inherit-initial-unset-revert/all.webp" alt="The teal panel twice. With the red Claim button as it is, it's red and padded. With all: unset, only the word Claim is left, with no background, border or padding" width="880"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.scene {
    padding: 24px;
    background: #1f5c5c;
}

.scene button {
    padding: 6px 40px;
    background: tomato;
}
```

</details>

**Values:** `initial`, `inherit`, `unset` or `revert`, and nothing else.

---

## Properties that are inherited

These are all the properties that are inherited. Most are for text, so you can put them on a container to change the
text inside it:

| Property | Try | What it does |
|---|---|---|
| `color` | `color: gold;` | sets the text's colour. It's also the colour that `currentcolor` means |
| `font-family` | `font-family: "Minecraft";` | chooses the font family, such as Minecraft's, which comes with CrystalGUI. [Use your own font](../../styling/use-your-own-font.md) shows how to add your own |
| `font-size` | `font-size: 16px;` | sets the text's size. The built-in styles set it on every element, so [it's normally only inherited by parts](../../core/07-inheritance.md#why-font-size-is-different) |
| `font-weight` | `font-weight: bold;` | makes letters thicker, in a `UIText` or a text box. At the moment, the code editor doesn't use it |
| `font-style` | `font-style: italic;` | makes letters lean, in a `UIText` or a text box. At the moment, the code editor doesn't use it |
| `text-align` | `text-align: center;` | puts text on the `left`, in the `center` or on the `right` of its element |
| `white-space` | `white-space: nowrap;` | keeps text on one line. `normal` lets it use more than one |
| `line-height` | `line-height: 1.5;` | sets how tall a line is, compared with its `font-size` |
| `text-shadow` | `text-shadow: 1px 1px 0px black;` | adds a shadow behind text. The lengths move it right and down, then set how blurry it is |
| `text-decoration-line` | `text-decoration-line: underline;` | draws a line under text. `overline` draws one above it, `line-through` draws one through it, and `none` removes them |
| `text-decoration-color` | `text-decoration-color: gold;` | sets the colour of that line. If nothing sets it, the line uses the text's own `color` |
| `stroke-color` | `stroke-color: black;` | draws an outline of this colour around letters and pictures. A `SceneMarker` draws its lines with it |
| `stroke-width` | `stroke-width: 2px;` | sets how thick that outline is. It starts at `1px` |
| `stroke-image` | `stroke-image: linear-gradient(gold, tomato);` | paints outlines with a gradient, a picture or a material |
| `stroke-linejoin` | `stroke-linejoin: round;` | rounds an outline's corners |
| `stroke-break` | `stroke-break: glyph;` | chooses what an outline's gradient stretches over, such as each letter |
| `stroke-opacity` | `stroke-opacity: 0.5;` | makes outlines see-through |
| `stroke-blend-mode` | `stroke-blend-mode: plus-lighter;` | chooses how an outline mixes with what's under it |
| `stroke-align` | `stroke-align: inset;` | puts the outline outside (`outset`), inside (`inset`) or on (`center`) the edges of the letters |
| `paint-order` | `paint-order: stroke;` | draws the outline behind the letters. With `normal` or `fill`, it's in front |
| `fill-color` | `fill-color: gold;` | fills letters with this colour, not `color`. Their outline doesn't use it |
| `fill-image` | `fill-image: linear-gradient(gold, tomato);` | paints letters and pictures with a gradient, a picture or a material |
| `fill-break` | `fill-break: glyph;` | chooses what that gradient stretches over on text |
| `fill-opacity` | `fill-opacity: 0.5;` | makes that paint see-through |
| `fill-blend-mode` | `fill-blend-mode: multiply;` | chooses how that paint mixes with what's under it |
| `bevel` | `bevel: inner 3px;` | makes letters and pictures look raised |
| `satin` | `satin: 45deg 6px 4px;` | lays soft folds of shade inside letters and pictures |
| `light-angle` | `light-angle: 45deg;` | turns the light that lights a bevel |
| `light-altitude` | `light-altitude: 60deg;` | raises that light higher or lower |
| `image-rendering` | `image-rendering: pixelated;` | keeps an enlarged picture's pixels sharp |
| `text-raster` | `text-raster: bitmap;` | chooses how letters are drawn. Change it only if text looks wrong while it grows |
| `font-variant-emoji` | `font-variant-emoji: text;` | draws symbols that can also be emoji as plain letters |
| `font-palette` | `font-palette: dark;` | chooses the colours of a font that comes with several sets, such as an emoji font |
| `text-offset` | `text-offset: 0px 1px;` | moves text right, then down, without moving its element. A negative length moves it the other way. If you only write one length, it only moves right or left |
| `caret-color` | `caret-color: gold;` | in a `TextField`, sets the colour of the line that shows where players are typing |
| `caret-width` | `caret-width: 2px;` | sets how thick that line is |
| `selection-color` | `selection-color: #d9a93f80;` | in a `TextField`, sets the colour behind the text that players select. The `80` makes it see-through |
| `cursor` | `cursor: pointer;` | changes the mouse pointer while it's over the element |

**All the other properties aren't inherited**, including sizes, `padding`, `margin`, borders, backgrounds, `opacity` and
`transition`. `opacity`, `transform` and `filter` change how the elements inside look too, but those elements don't
inherit them. For any property, its entry on a reference page says if it's inherited.

**CSS variables are inherited too.** A CSS variable is a name you give to a value, such as `--gold`. If you set one on a
container, all the elements inside can use it. [Lesson 13, Variables: reuse colours and sizes](../../core/13-variables.md) shows how.
