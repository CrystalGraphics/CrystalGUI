---
title: "Text gradients: colour letters, outlines and glows"
description: Gradient fills, outlines, glows and finished titles for text, each with its CSS.
sidebar_position: 6
kind: reference
---

# Text gradients: colour letters, outlines and glows

<!-- remake: python tools/studio/studio.py take css/reference/text/gradients -->

A [gradient](../images/gradients.md) is colours that blend from one into the next. On text, it can paint three things: the
inside of the letters, a line round their edges, and the glows and shadows behind them. Put them together and a plain
word becomes a title:

<p><img src="../../../../images/css/reference/text/gradients/overview.webp" alt="The word Wolf four times: gold, a pink neon sign, ice with a blue glow, and a retro sunset with stripes cut through it" width="880"></p>

| To colour | Write the gradient in | What it can also do |
|---|---|---|
| the inside of the letters | [fill-image](effects.md#fill-image) | stack several, and mix them with [fill-blend-mode](effects.md#fill-blend-mode) |
| a line round them | [stroke-image](effects.md#stroke-image) | give each of several outlines its own |
| a glow or shadow | [text-shadow](effects.md#text-shadow) | stack many, each moved, softened or grown |

This page shows what you can make. [Gradients](../images/gradients.md) explains how to write each kind, and
[Text effects](effects.md) explains each property.

---

## Inside the letters

Each word has one change from plain white text, in [fill-image](effects.md#fill-image). Sharp lines come from
[two positions](../images/gradients.md#colour-stops) on a colour, and a comma between gradients stacks them, the first in front:

<p><img src="../../../../images/css/reference/text/gradients/inside.webp" alt="The word Wolf nine times with different fills: a sunset from violet to pale yellow, cyan on top and pink below with a sharp line, three upright bands of red, white and green, a violet glow from the top, a rainbow fanning up from below, white fading away downwards inside a faint outline, red letters with a glossy top half, gold letters with a soft check, and violet letters lit cyan from the left and pink from the right" width="880"></p>

---

## Outlines

A gradient round the letters goes in [stroke-image](effects.md#stroke-image), with a [stroke-width](effects.md#stroke-width). Lists with commas
give several outlines, one outside the next, and [stroke-align](effects.md#stroke-align) moves an outline inside the
letters or over their edges:

<p><img src="../../../../images/css/reference/text/gradients/outlines.webp" alt="The word Wolf nine times with gradient outlines: hollow letters edged from gold to violet, a thin white line inside a wide ring from aqua to magenta, red and white stripes, a glow of colour from the middle outwards, orange letters edged in dark brown, violet letters edged inside from white to cyan, a pink neon tube, rings of gold, tomato and violet one outside the next, and a brushed metal edge" width="880"></p>

---

## Glows and shadows

[text-shadow](effects.md#text-shadow) takes several shadows with commas, the first on top. Each can be a colour or a gradient. A
[distance-gradient()](../images/gradients.md#distance-gradient) changes colour as it leaves the letters' edges, or goes into
them with `inset`:

<p><img src="../../../../images/css/reference/text/gradients/shadows.webp" alt="The word Wolf nine times with shadows: stepped layers from orange to violet, a cyan light from the left and pink from the right, a soft shadow below that runs from aqua to magenta, letters glowing inwards from white through orange, two coloured rings with a gap, a rainbow halo, flames rising from pale letters, chrome letters with a deep edge, and a mint glow" width="880"></p>

---

## Letter by letter

Some gradients take their shape from each letter. A [distance-gradient()](../images/gradients.md#distance-gradient)
follows each letter's edge on its own. Any other gradient normally stretches over all the text, but with
[fill-break](effects.md#fill-break) set to `glyph` it starts again on every letter:

<p><img src="../../../../images/css/reference/text/gradients/letters.webp" alt="The word Wolf nine times: letters like rounded gold, letters lined in white and red, each letter lit down its middle in blue, each letter with a pink diamond glint, each letter like a blue bead, each letter cut into four orange quarters, each letter half red and half yellow, each letter striped like brushed steel, and each letter outlined with its own rainbow" width="880"></p>

---

## What one gradient spans

A gradient stretches over all the text, over each line, or over each letter, as
[fill-break](effects.md#fill-break) says. Each row here is one gradient, and each column one value: `bounding-box`,
`clone` and `glyph`:

<p><img src="../../../../images/css/reference/text/gradients/spans.webp" alt="A wrapped sentence nine times. In the first column one gradient crosses the whole sentence. In the second each line has its own. In the third each letter has its own. The rows use a linear, a radial and a conic gradient" width="880"></p>

- **`glyph` makes a pattern out of any gradient,** because every letter repeats it.
- **At the moment, `clone` only splits a gradient up and down.** Across, every line uses the whole text's width.
- **Shadows always span all the text.**

The same goes for outlines, with `stroke-break`:

<p><img src="../../../../images/css/reference/text/gradients/spans-outlines.webp" alt="A wrapped sentence three times with a rainbow outline: one gradient over all of it, one over each line, and one on each letter" width="880"></p>

---

## Layers and blend modes

Gradients written with commas stack in the same letters or outline, the first on top.
[fill-blend-mode](effects.md#fill-blend-mode) and [stroke-blend-mode](effects.md#stroke-blend-mode) choose how each
mixes with what's under it, and see-through colours let lower layers show without any mode:

<p><img src="../../../../images/css/reference/text/gradients/layers.webp" alt="The word Wolf nine times with gradients stacked: a rainbow lighter above and darker below, a sunset with a white spot, gold cut with inverted bars, colour laid over rounded grey letters, blue letters with a diamond shading on each, three soft spots of colour, an outline that is white at the top over aqua and magenta, gold letters with an inner line that turns dark, and gold letters with a dark edge and an orange glow" width="880"></p>

---

## Titles to copy

Each title is a fill, then an outline, then one or more shadows:

<p><img src="../../../../images/css/reference/text/gradients/titles.webp" alt="Six titles reading Wolf: gold, chrome, ice, a pink neon sign, a retro sunset with stripes and a toxic green" width="880"></p>

<details>
<summary>The CSS for these titles</summary>

Each goes on the word, with the rule at the end of this page:

```css
/* Gold */
.gold {
    fill-image: linear-gradient(#fff8d0, #ffd54a 45%, #a86f08 52%, #ffe28a);
    stroke: #3a2400;
    stroke-width: 3px;
    stroke-align: outset;
    text-shadow: 0 3px 0 #7a5200, 0 8px 12px #000000;
}

/* Chrome */
.chrome {
    fill-image: linear-gradient(#ffffff, #8fb8e8 48%, #1c2c48 52%, #6a86b0 80%, #e8f2ff);
    stroke: #e8f2ff;
    stroke-width: 1px;
    stroke-align: outset;
    text-shadow: 3px 3px 0 #101828, 0 0 18px #4a8fff80;
}

/* Ice */
.ice {
    fill-image: linear-gradient(white, #bff0ff 40%, #4fb8f0 75%, #d8f8ff);
    stroke: #1a5a8a;
    stroke-width: 2px;
    stroke-align: outset;
    text-shadow: 0 0 4px 6px distance-gradient(#e8fcff, #4fd8ff 45%, #1b5fd100), 0 0 22px #4fd8ff;
}

/* Neon */
.neon {
    fill-color: transparent;
    stroke: white;
    stroke-width: 2px;
    stroke-align: center;
    text-shadow: 0 0 0 7px distance-gradient(#ff2bd6, #ff2bd600), 0 0 14px #ff2bd6,
        0 0 34px #8a2be2;
}

/* Retro sunset */
.sunset {
    fill-image: linear-gradient(transparent 62%, #14161b 62% 68%, transparent 68% 78%,
        #14161b 78% 86%, transparent 86%), linear-gradient(#ffe45c, #ff7a2f 50%, #ff2d95);
    fill-color: transparent;
    text-shadow: 0 0 18px #ff2d9580;
}

/* Toxic */
.toxic {
    fill-image: linear-gradient(#f4ffb0, #8aff2a 55%, #1f8a1a);
    stroke: #0c2a08;
    stroke-width: 3px;
    stroke-align: outset;
    text-shadow: 0 5px 0 #1f6a14, 0 0 6px 4px #b4ff3d, 0 10px 24px #3dff00;
}
```

</details>

---

## In a game

Item names, messages and numbers in [Minecraft's font](fonts.md#font-family), each a fill with an outline or shadows.
A colour for each rarity reads at a glance:

<p><img src="../../../../images/css/reference/text/gradients/game.webp" alt="Nine words from a game in Minecraft's font: Iron Sword in silver, Sapphire in blue with a glow, Void Staff in purple with a glow, Dragonfire in flames, LEVEL UP in green, VICTORY in gold, YOU DIED in dark red, a damage number in orange, and Ender Lord from teal to purple" width="880"></p>

<details>
<summary>The CSS for these words</summary>

Each also has `font-family: "Minecraft"`, and a `font-size` that fills its card on one line:

```css
/* Iron Sword */
.iron-sword {
    font-size: 48px;
    fill-image: linear-gradient(#ffffff, #aab4c4);
    text-shadow: 2px 2px 0 #3a4050;
}

/* Sapphire */
.sapphire {
    font-size: 60px;
    fill-image: linear-gradient(#d8f4ff, #3d8bff);
    text-shadow: 2px 2px 0 #0a1f5a, 0 0 10px #3d8bff;
}

/* Void Staff */
.void-staff {
    font-size: 48px;
    fill-image: linear-gradient(#f0c8ff, #b13dff 60%, #6a0fb0);
    text-shadow: 2px 2px 0 #24004a, 0 0 14px #b13dff;
}

/* Dragonfire */
.dragonfire {
    font-size: 48px;
    fill-image: linear-gradient(#fff3a0, #ffb300 50%, #e5390d);
    stroke: #3a1000;
    stroke-width: 2px;
    stroke-align: outset;
    text-shadow: 0 -3px 6px #ff9a2f, 0 -8px 12px #e5390d;
}

/* LEVEL UP */
.level-up {
    font-size: 60px;
    fill-image: linear-gradient(#f4ffb0, #5aff3d);
    stroke: #0f3a08;
    stroke-width: 3px;
    stroke-align: outset;
    text-shadow: 0 4px 0 #1f6a14, 0 0 16px #8aff2a;
}

/* VICTORY */
.victory {
    font-size: 66px;
    fill-image: linear-gradient(#fff8d0, #ffd54a 45%, #b87d0e 52%, #ffe28a);
    stroke: #5a3a05;
    stroke-width: 3px;
    stroke-align: outset;
    text-shadow: 0 4px 0 #7a5200, 0 0 18px #ffd54a;
}

/* YOU DIED */
.you-died {
    font-size: 60px;
    fill-image: linear-gradient(#ff6a6a, #8a0010);
    stroke: #1a0000;
    stroke-width: 3px;
    stroke-align: outset;
    text-shadow: 0 5px 8px #000000, 0 0 20px #c4101080;
}

/* -128 */
.damage {
    font-size: 80px;
    fill-image: linear-gradient(white, #ffe14a 40%, #ff5a00);
    stroke: #4a1500;
    stroke-width: 3px;
    stroke-align: outset;
    text-shadow: 3px 3px 0 #000000;
}

/* Ender Lord */
.ender-lord {
    font-size: 48px;
    fill-image: linear-gradient(90deg, #7affd8, #3ddcb0 30%, #b13dff);
    stroke: #0a1f1a;
    stroke-width: 2px;
    stroke-align: outset;
    text-shadow: 0 0 12px #3ddcb0, 0 0 26px #b13dff;
}
```

</details>

---

## Moving gradients

A [transition](../motion/transitions.md#transition) slides one gradient into another, and grows a shadow's colours.
As the pointer reaches each word:

<p><img src="../../../../images/css/reference/text/gradients/change.webp" alt="A clip of the pointer reaching the word Wolf three times. The first fill slides from gold to blue. The second outline slides from gold to aqua and magenta. A glow grows round the third" width="880"></p>

```css
.fill {
    fill-image: linear-gradient(90deg, gold, tomato, gold);
    transition: fill-image 0.8s;
}

.fill:hover {
    fill-image: linear-gradient(90deg, aqua, blue, aqua);
}

.outline {
    color: #14161b;
    stroke-width: 6px;
    stroke-align: outset;
    stroke-image: linear-gradient(gold, tomato);
    transition: stroke-image 0.8s;
}

.outline:hover {
    stroke-image: linear-gradient(aqua, magenta);
}

.glow {
    text-shadow: 0 0 0 2px distance-gradient(white, #ff6a00 40%, #c4180c00);
    transition: text-shadow 0.8s;
}

.glow:hover {
    text-shadow: 0 0 0 11px distance-gradient(white, #ff6a00 40%, #c4180c00);
}
```

For gradients that move on their own, use a [material()](effects.md#fill-letters-with-a-material).

---

## What doesn't work yet

- **A gradient on text can't go toward a corner, or use `px` for its size or position.** Use an angle or a side, and
  `%`. Otherwise the whole line is left out.
- **A `distance-gradient()` shadow's spread, plus any outline's width, has to stay within about an eighth of the text's
  size.** At the moment, a wider one is drawn in the first colour only.
- **Each letter draws its own glow,** so where two letters' glows meet, you can see a seam.
- **An outline with a gradient can only be so thick,** as [stroke-width](effects.md#stroke-width) explains.

<details>
<summary>The rest of the CSS in these pictures</summary>

The words have this rule, and each panel's label is the CSS that's different in it:

```css
.card {
    width: 220px;
    height: 150px;
    align-items: center;
    justify-content: center;
    background: #14161b;
}

.title {
    font-size: 90px;
    font-weight: bold;
    color: #f8fafc;
}
```

The sentences have this one:

```css
.card {
    width: 300px;
    height: 230px;
    align-items: center;
    justify-content: center;
    background: #14161b;
}

.title {
    width: 270px;
    font-size: 48px;
    font-weight: bold;
    color: #f8fafc;
    text-align: center;
}
```

</details>
