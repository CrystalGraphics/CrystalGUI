---
title: Text effects
description: Every value for text's colour, and for the fills, outlines, glows and shadows that follow the shape of its letters.
sidebar_position: 3
kind: reference
---

# Text effects

<!-- remake: python tools/studio/studio.py take css/reference/text/effects -->

A **text effect** is anything CrystalGUI paints on or around letters, following their shape: a fill of colours inside
them, an outline round them, or a glow or shadow behind them or inside them. Here are three shadows that are
materials, small programs that make them move: fire, lightning and an aura:

<p><img src="../../../../images/css/reference/text/effects/default-shadow-materials.webp" alt="A clip of the word Wolf three times: with a shadow of flames, a shadow of blue glow with white lightning, and a cyan and magenta aura" width="880"></p>

The effects follow each letter's own edges, not the rectangle the text sits in. So a glow goes round the *W* and into
the gap in the *o*.

Each effect is a **layer**, as in a drawing program. The letters' fill is one layer, an outline is another, and each
shadow is one more. You can have several of each, and choose which is in front.

There are four kinds of effect, and the sections below try them in two fonts:

- **Fills** come from [fill-color](#fill-color) and [fill-image](#fill-image). They paint the inside of the letters.
- **Outlines** come from [stroke](#stroke). A **stroke** is a line drawn along the edge of a shape, like tracing it with a
  pen. It can be outside the letters, on their edges or inside them.
- **Glows and shadows** come from [text-shadow](#text-shadow). They are drawn behind the letters, or inside them.
- **Materials** paint a fill, an outline or a shadow with a **shader**, a small program that works out the colour of
  each pixel, so the effect can move. A [material()](../images/image-values.md#material) goes where a colour or a gradient
  would.

[Text effects, part 2](effects-2.md) goes further: it makes letters look raised, glossy and lit, and changes how
glows fade.

**If you've used Photoshop, these are its layer styles,** written as CSS:

| Photoshop | Here |
|---|---|
| Color Overlay | [fill-color](#fill-color) |
| Gradient Overlay and Pattern Overlay | [fill-image](#fill-image), with a gradient or `pattern()` |
| Stroke, with its position set to Outside, Center or Inside | [stroke](#stroke) with [stroke-align](#stroke-align) set to `outset`, `center` or `inset` |
| Drop Shadow | [text-shadow](#text-shadow) with an offset |
| Outer Glow | [text-shadow](#text-shadow) with no offset |
| Inner Shadow | [text-shadow](#text-shadow) with `inset` |
| A layer's blend mode | [fill-blend-mode](#fill-blend-mode), [stroke-blend-mode](#stroke-blend-mode) or a word in a shadow |
| A style's opacity | [fill-opacity](#fill-opacity), [stroke-opacity](#stroke-opacity) or a see-through colour |
| The order of the layers | [paint-order](#paint-order) |

---

## The default font

This is the word with no effects, in CrystalGUI's default font, bold, so you can see what the others change:

<p><img src="../../../../images/css/reference/text/effects/default-source.webp" alt="The word Wolf in white with no effects" width="220"></p>

### Fill

**A gradient** fills the inside of the letters, in [fill-image](#fill-image). The first runs from top to bottom, the
second from left to right, and a `conic-gradient()` goes round the middle of the word:

<p><img src="../../../../images/css/reference/text/effects/default-fill-colours.webp" alt="The word Wolf three times: from yellow through hot pink to blue, a rainbow from left to right, and cyan, violet, pink and gold going round its middle" width="880"></p>

**A picture** can fill them too. The jewels and Nyan Cat are repeated with
[pattern()](../images/image-values.md#pattern), and the cat keeps flying inside the letters. Mario has one copy on each
letter:

<p><img src="../../../../images/css/reference/text/effects/default-fill-pictures.webp" alt="A clip of the word Wolf three times: filled with a jewel tile, with a face in each letter, and filled with flying nyan cats" width="880"></p>

**A material** paints them with a shader, so the fill moves. The first is fire, the second lightning, and the third an
aura. The code for fire and lightning is in [The fire and lightning materials](#the-fire-and-lightning-materials):

<p><img src="../../../../images/css/reference/text/effects/default-fill-materials.webp" alt="A clip of the word Wolf three times: filled with flames, filled with dark storm clouds and white lightning, and with a cyan and magenta aura inside it" width="880"></p>

### Outline

**Outlines** come from [stroke](#stroke). The first has three, from a list in [stroke-color](#stroke-color) and
[stroke-width](#stroke-width). The others paint one outline with a gradient in [stroke-image](#stroke-image):

<p><img src="../../../../images/css/reference/text/effects/default-outline-colours.webp" alt="The word Wolf three times: with three rings of white, tomato and gold, with a rainbow outline, and with an outline from yellow to blue" width="880"></p>

**Pictures** paint an outline the same way. An outline is thin, so a picture reads as a texture on it:

<p><img src="../../../../images/css/reference/text/effects/default-outline-pictures.webp" alt="A clip of the word Wolf three times: with outlines painted with a jewel tile, with a face and with flying nyan cats" width="880"></p>

**Materials** make the outline move:

<p><img src="../../../../images/css/reference/text/effects/default-outline-materials.webp" alt="A clip of the word Wolf three times: with an outline of flames, an outline of dark storm clouds and white lightning, and an outline of cyan and magenta aura" width="880"></p>

### Drop shadow

**Shadows and glows** come from [text-shadow](#text-shadow). The first stacks three hard shadows, the second is a
soft glow, and the third has a [distance-gradient()](../images/gradients.md#distance-gradient), whose colour
changes with the distance from the letters:

<p><img src="../../../../images/css/reference/text/effects/default-shadow-colours.webp" alt="The word Wolf three times: with stepped shadows of tomato, gold and violet, with a cyan glow, and with a glow from white through yellow and pink to violet" width="880"></p>

**A picture** can paint a shadow. These are spread `10px` wider than the letters, so there's room to see it:

<p><img src="../../../../images/css/reference/text/effects/default-shadow-pictures.webp" alt="A clip of the word Wolf three times: with a thick shadow filled with a jewel tile, with faces and with flying nyan cats" width="880"></p>

**A material** shadow spreads past the letters and moves:

<p><img src="../../../../images/css/reference/text/effects/default-shadow-materials.webp" alt="A clip of the word Wolf three times: with a shadow of flames, a shadow of blue glow with white lightning, and a cyan and magenta aura" width="880"></p>

<details>
<summary>The rest of the CSS in these pictures</summary>

Every word here has this rule, and each card's label is the CSS that's different in it:

```css
.title {
    font-size: 90px;
    font-weight: bold;
    color: #f8fafc;
}
```

The picture cards have shortened labels. Here they are in full:

```css
/* Fill: jewels */
.title {
    fill-image: pattern(url("mymod:textures/gui/jewels.png"), 0.75);
}

/* Fill: Mario */
.title {
    fill-color: #3d8bff;
    fill-image: url("mymod:textures/gui/mario.png");
    fill-break: glyph;
}

/* Fill: Nyan Cat */
.title {
    fill-color: #12204a;
    fill-image: pattern(url("mymod:textures/gui/nyan-cat.webp"), 1.5);
}

/* Outline: jewels */
.title {
    color: #14161b;
    stroke-width: 9px;
    stroke-image: pattern(url("mymod:textures/gui/jewels.png"), 0.5);
}

/* Outline: Mario */
.title {
    color: #14161b;
    stroke-width: 9px;
    stroke-image: url("mymod:textures/gui/mario.png");
    stroke-break: glyph;
}

/* Outline: Nyan Cat */
.title {
    color: #14161b;
    stroke-width: 9px;
    stroke-image: pattern(url("mymod:textures/gui/nyan-cat.webp"), 1);
}

/* Drop shadow: jewels */
.title {
    text-shadow: 0 0 0 10px pattern(url("mymod:textures/gui/jewels.png"), 0.5);
}

/* Drop shadow: Mario */
.title {
    text-shadow: 0 0 0 10px pattern(url("mymod:textures/gui/mario.png"), 0.15);
}

/* Drop shadow: Nyan Cat */
.title {
    text-shadow: 0 0 0 10px pattern(url("mymod:textures/gui/nyan-cat.webp"), 1);
}
```

</details>

---

## Minecraft's font

The same word with `font-family: "Minecraft"`, whose letters are built from square blocks:

<p><img src="../../../../images/css/reference/text/effects/mc-source.webp" alt="The word Wolf in white blocky letters with no effects" width="220"></p>

### Fill

**Gradients** fill the blocks the same way:

<p><img src="../../../../images/css/reference/text/effects/mc-fill-colours.webp" alt="The word Wolf three times: from yellow through hot pink to blue, a rainbow from left to right, and cyan, violet, pink and gold going round its middle" width="880"></p>

**Pictures** fill them too:

<p><img src="../../../../images/css/reference/text/effects/mc-fill-pictures.webp" alt="A clip of the word Wolf three times: filled with a jewel tile, with a face in each letter, and filled with flying nyan cats" width="880"></p>

**Materials** fill them too:

<p><img src="../../../../images/css/reference/text/effects/mc-fill-materials.webp" alt="A clip of the word Wolf three times: filled with flames, filled with dark storm clouds and white lightning, and with a cyan and magenta aura inside it" width="880"></p>

### Outline

**Outlines** keep the letters' square corners:

<p><img src="../../../../images/css/reference/text/effects/mc-outline-colours.webp" alt="The word Wolf three times: with three rings of white, tomato and gold, with a rainbow outline, and with an outline from yellow to blue" width="880"></p>

**Pictures** in the outlines:

<p><img src="../../../../images/css/reference/text/effects/mc-outline-pictures.webp" alt="A clip of the word Wolf three times: with outlines painted with a jewel tile, with a face and with flying nyan cats" width="880"></p>

**Materials** in the outlines:

<p><img src="../../../../images/css/reference/text/effects/mc-outline-materials.webp" alt="A clip of the word Wolf three times: with an outline of flames, an outline of dark storm clouds and white lightning, and an outline of cyan and magenta aura" width="880"></p>

### Drop shadow

**Shadows and glows** follow the blocks:

<p><img src="../../../../images/css/reference/text/effects/mc-shadow-colours.webp" alt="The word Wolf three times: with stepped shadows of tomato, gold and violet, with a cyan glow, and with a glow from white through yellow and pink to violet" width="880"></p>

**Pictures** in a spread shadow:

<p><img src="../../../../images/css/reference/text/effects/mc-shadow-pictures.webp" alt="A clip of the word Wolf three times: with a thick shadow filled with a jewel tile, with faces and with flying nyan cats" width="880"></p>

**Material** shadows:

<p><img src="../../../../images/css/reference/text/effects/mc-shadow-materials.webp" alt="A clip of the word Wolf three times: with a shadow of flames, a shadow of blue glow with white lightning, and a cyan and magenta aura" width="880"></p>

<details>
<summary>The rest of the CSS in these pictures</summary>

Every word here has this rule, and each card's label is the CSS that's different in it:

```css
.title {
    font-family: "Minecraft";
    font-size: 80px;
    color: #f8fafc;
}
```

The picture cards have shortened labels. Here they are in full:

```css
/* Fill: jewels */
.title {
    fill-image: pattern(url("mymod:textures/gui/jewels.png"), 0.75);
}

/* Fill: Mario */
.title {
    fill-color: #3d8bff;
    fill-image: url("mymod:textures/gui/mario.png");
    fill-break: glyph;
}

/* Fill: Nyan Cat */
.title {
    fill-color: #12204a;
    fill-image: pattern(url("mymod:textures/gui/nyan-cat.webp"), 1.5);
}

/* Outline: jewels */
.title {
    color: #14161b;
    stroke-width: 7px;
    stroke-image: pattern(url("mymod:textures/gui/jewels.png"), 0.5);
}

/* Outline: Mario */
.title {
    color: #14161b;
    stroke-width: 7px;
    stroke-image: url("mymod:textures/gui/mario.png");
    stroke-break: glyph;
}

/* Outline: Nyan Cat */
.title {
    color: #14161b;
    stroke-width: 7px;
    stroke-image: pattern(url("mymod:textures/gui/nyan-cat.webp"), 1);
}

/* Drop shadow: jewels */
.title {
    text-shadow: 0 0 0 9px pattern(url("mymod:textures/gui/jewels.png"), 0.5);
}

/* Drop shadow: Mario */
.title {
    text-shadow: 0 0 0 9px pattern(url("mymod:textures/gui/mario.png"), 0.15);
}

/* Drop shadow: Nyan Cat */
.title {
    text-shadow: 0 0 0 9px pattern(url("mymod:textures/gui/nyan-cat.webp"), 1);
}
```

</details>

---

## Which text takes effects

CrystalGUI has three kinds of text:

- **Text you make with `UIText`**, whose CSS type is `text`. Text that's a **part** of another element, such as a button's
  word *Accept*, is a `UIText` too. The button made it, so it gets these properties from the button.
- **The text players type in a text box** (`TextField`, type `textfield`).
- **The text in the code editor** (`TextEditor`, type `texteditor`).

**At the moment, the code editor only uses [color](#color).** A *no* in this table means the property doesn't change that
kind of text:

| Properties | `UIText` | Text box | Code editor |
|---|---|---|---|
| [color](#color) | yes | yes | yes |
| Every other property on this page | yes | yes | no |

**They're inherited.** So you can put them on a container, and all the text inside it uses them.
[Use inheritance to pass styles from a container to its contents](../../core/05-pass-styles-down-with-inheritance.md)
explains how that works.

**Emoji in their own colours get no outline.** Each is made of coloured shapes, and outlining every shape would draw
lines across the picture. Their [text-shadow](#text-shadow) is drawn as usual.

**Pictures take effects too,** with the same [stroke](#stroke) properties. [Picture effects](../images/effects.md) is
their page.

---

## The properties

| Property | What it does |
|---|---|
| [color](#color) | sets the text's colour |
| [fill](#fill) | sets the fill's colour and image together |
| [fill-color](#fill-color) | fills the letters with a colour other than [color](#color) |
| [fill-image](#fill-image) | fills the letters with gradients, pictures or materials |
| [fill-break](#fill-break) | chooses what a fill's gradient or picture stretches over |
| [fill-opacity](#fill-opacity) | makes the fill see-through |
| [fill-blend-mode](#fill-blend-mode) | chooses how a fill's images mix |
| [stroke](#stroke) | sets the outline's colour or what paints it |
| [stroke-color](#stroke-color) | sets the outline's colour, or several outlines' colours |
| [stroke-width](#stroke-width) | sets how thick each outline is |
| [stroke-image](#stroke-image) | paints the outline with gradients, pictures or materials |
| [stroke-linejoin](#stroke-linejoin) | chooses sharp or round corners |
| [stroke-break](#stroke-break) | chooses what an outline's gradient or picture stretches over |
| [stroke-opacity](#stroke-opacity) | makes the outline see-through |
| [stroke-blend-mode](#stroke-blend-mode) | chooses how an outline mixes |
| [stroke-align](#stroke-align) | puts the outline outside the letters' edges, on them or inside them |
| [paint-order](#paint-order) | chooses which layers are in front |
| [text-shadow](#text-shadow) | draws glows and shadows |

The web's older names for some of these work too: [The older names](#the-older-names) has
[text-stroke](#text-stroke) and [text-fill-color](#text-fill-color).

In the examples, `.title` is a `UIText`. **`currentcolor`** means the element's own [color](#color). For lengths and
colours, see [Units](../values/units.md) and [Colours](../values/colours.md).

<details>
<summary>The card that the pictures below start from</summary>

A picture of one word starts from this rule, on a card `220px` wide and `150px` tall. Each card's label is the CSS that's
different in it:

```css
.title {
    font-size: 90px;
    font-weight: bold;
    color: #f8fafc;
}
```

The sentences, the blocky letters and the looks at the end say what they change where they are.

</details>

---

## color

Sets the text's colour.

*Wolf* in three colours:

<p><img src="../../../../images/css/reference/text/effects/color.webp" alt="Three slate cards with the word Wolf in white, gold and orange-red" width="880"></p>

```css
.title {
    color: gold;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| A colour | colours the text. Any colour from [Colours](../values/colours.md) works, including see-through ones | `color: #d9a93f` |
| `transparent` | makes the text invisible, but it still takes up its space | `color: transparent` |

**How it combines:** the letters are filled with `color` until [fill-color](#fill-color) gives them another. `color` is
also what `currentcolor` means, on this element and everything that inherits it. So it changes the outline, the lines on
the text and the shadows, unless they have their own colour. It also changes borders and outlines on the element that
use `currentcolor`.

- **Buttons, dropdowns, tabs, text boxes, the code editor, dialogs, popovers and menus** have a `color` from the built-in
  styles, so they don't inherit one. Put the colour on them, or on the text inside them.
- **In a theme**, use `color: var(--fg)` to get the theme's text colour. [The general theme
  variables](../../core/10-make-and-use-themes-with-global-variables.md#the-general-theme-variables) lists the others.

**Default:** `#FFFFFF`, which is white, even in a light theme · **Inherited:** yes · **Animates:** yes

**Used in:** [Write your first rules](../../introduction/03-write-your-first-rules.md) · [Choose colours and
sizes](../../introduction/04-choose-colours-and-sizes.md) · [Use inheritance to pass styles from a container to its
contents](../../core/05-pass-styles-down-with-inheritance.md)

---

## fill

Sets what the inside of the letters is painted with: a colour, or an image such as a gradient.

The **fill** of a letter is its inside, as opposed to the line round its edge. The first word is filled with gold, the
second with a gradient, and the third has no fill at all, so only its outline shows:

<p><img src="../../../../images/css/reference/text/effects/fill.webp" alt="Three cards with the word Wolf: solid gold, fading from pale yellow to orange, and hollow with a white outline" width="880"></p>

```css
.title {
    fill: linear-gradient(to bottom, #fff3a0, #ff8a00);
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| A colour | fills the letters with it, and removes any image | `fill: gold` |
| `none` | fills nothing, so the letters are hollow | `fill: none` |
| An image that [fill-image](#fill-image) takes | paints the letters with it, over their [color](#color) | `fill: material(mymod:flow)` |
| One of those, a comma, then a colour | paints the image over that colour | `fill: material(mymod:flow), transparent` |

**How it combines:** `fill` is a [shorthand](../shorthands.md) for [fill-color](#fill-color) and
[fill-image](#fill-image). **It always sets both**, even if you leave one out: without a colour, the colour is
`currentcolor`. It doesn't set [fill-break](#fill-break), [fill-opacity](#fill-opacity) or
[fill-blend-mode](#fill-blend-mode).

**Default:** filled with [color](#color) · **Inherited:** yes · **Animates:** the colour and image do

**Used in:** no guides at the moment

---

## fill-color

Fills the letters with a colour other than their [color](#color).

The first word has only `color: gold`, so it's filled with gold. The second keeps that `color` and fills the letters
with tomato. The third adds an outline in `currentcolor`, which is still the gold [color](#color):

<p><img src="../../../../images/css/reference/text/effects/fill-color.webp" alt="Three cards with the word Wolf: gold, orange-red, and orange-red with a gold outline" width="880"></p>

```css
.title {
    color: gold;
    fill-color: tomato;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| A colour | fills the letters with it | `fill-color: #d9a93f` |
| `currentcolor` | fills them with their [color](#color) | `fill-color: currentcolor` |
| `transparent` | fills nothing. With an outline, the letters are hollow | `fill-color: transparent` |

**How it combines:** this colour is the bottom layer of the fill, under every [fill-image](#fill-image). So where an
image is see-through, you see it. Write `fill-color: transparent` where an image should stand alone.

- **A shadow with no colour of its own uses this colour,** not [color](#color). So hollow letters need a colour written
  in [text-shadow](#text-shadow).
- **So do the lines under, over or through the text,** unless
  [text-decoration-color](lines-and-wrapping.md#text-decoration-color) gives them a colour of their own.

**Default:** `currentcolor` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

## fill-image

Paints the letters with images: gradients, pictures, repeated pictures or materials.

Here are nine. Each has one value, except the last, which has two layers: a fade to dark purple over a photo:

<p><img src="../../../../images/css/reference/text/effects/fill-image-kinds.webp" alt="The word Wolf nine times, filled with a radial gradient, a conic gradient, a reflected gradient, a diamond gradient, a distance gradient, a photo, a repeated jewel tile, a repeated compass turned a little, and a photo that darkens towards the bottom" width="880"></p>

```css
.title {
    fill-image: linear-gradient(to bottom, #fff3a0, #ff8a00);
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | no image | `fill-image: none` |
| A [gradient](../images/gradients.md), of any of the six kinds | paints the letters with it | `fill-image: radial-gradient(gold, tomato)` |
| A [url()](../images/image-values.md#url) picture | stretches the picture over the text | `fill-image: url("mymod:textures/gui/lava.png")` |
| [pattern()](../images/image-values.md#pattern) | repeats a picture across it | `fill-image: pattern(url("mymod:textures/gui/scales.png"), 0.5)` |
| A [material()](../images/image-values.md#material) | paints them with a shader | `fill-image: material(mymod:flow)` |
| Several, with commas | stacks them as layers. The first is on top | `fill-image: linear-gradient(white, #ffffff00), material(mymod:flow)` |

- **A gradient can't go toward a corner, or use `px` for its size or position.** The whole line is left out.
- **Anything else is refused** too, such as `cross-fade()` or `image-set()`.
- **At the moment, a `sprite()`, or an `image()` with an area, paints the whole file,** not the part you chose.
- **[Text gradients](gradients.md) shows what you can make with them,** with finished titles to copy.

---

### Fill letters with a material

The first word is filled with colours that turn round it, and the second with a swirling aura. The third has two layers: a
white gradient that fades out downwards, on top of the turning colours:

<p><img src="../../../../images/css/reference/text/effects/fill-image-materials.webp" alt="A clip of three cards with the word Wolf: filled with colours that turn, filled with swirling cyan and magenta light, and filled with turning colours that are washed out to white at the top" width="880"></p>

**A [material](../images/image-values.md#material) that paints text needs `Material { Primitive Effect }`.** That line tells
CrystalGraphics that the shader paints one layer of an effect, such as a fill or an outline, and not a whole element. A
shader without it can't be used here, and the log says so. This is `flow.shader`, then its material:

```glsl
// assets/mymod/shaders/ui/flow.shader
#domain ui

// For an outline, a fill or a shadow, which draw with the Effect primitive
Material { Primitive Effect }

void surface(in CgUiInput i, inout CgUiSurface s) {
    vec2 p = i.param - 0.5;
    float around = atan(p.y, p.x) / 6.2831853;                         // 0 to 1, round the picture
    float hue = around * 2.0 - CG_TIME / 3.36;                         // turning with time
    vec3 colour = 0.55 + 0.45 * cos(6.2831853 * (hue + vec3(0.0, 0.33, 0.67)));
    s.color = vec4(colour, 1.0);
    s.premultiplied = false;
}
```

```yaml
# assets/mymod/materials/flow.yaml
# material(mymod:flow) in CSS names this file, not the .shader. This file then names the shader.
_v: 1                                  # the version of the file's format
shader: mymod:shaders/ui/flow.shader
```

`aura-picture` and `neon-picture` are the ones that [Picture effects](../images/effects.md#stroke-image) shows in full.
One shader works on pictures and on text. `fire-text` and `lightning-text` are in
[The fire and lightning materials](#the-fire-and-lightning-materials).

---

### How fill-image combines and changes

**How it combines:** every layer is drawn over [fill-color](#fill-color). [fill-break](#fill-break) chooses what a
gradient or a picture stretches over, and a material ignores it.

**Default:** `none` · **Inherited:** yes · **Animates:** yes, as [How effects change](#how-effects-change) explains

**Used in:** no guides at the moment

---

## fill-break

Chooses what a fill's gradient or picture stretches over: the whole text, each line or each letter.

Each gradient here is half yellow and half pink, with a hard line where they meet. In the top row, the line is across:
with `bounding-box`, halfway down the whole text, with `clone`, halfway down each line, and with `glyph`, halfway down
each letter. In the bottom row, the line is upright: halfway across the whole text with `bounding-box`, and halfway across
every letter with `glyph`:

<p><img src="../../../../images/css/reference/text/effects/fill-break.webp" alt="Five cards with a sentence on three lines, half yellow and half pink. Top row: split once halfway down the text, then on each line, then on each letter. Bottom row: split once halfway across the text, then down the middle of each letter" width="880"></p>

```css
.title {
    fill-image: linear-gradient(90deg, #ffe14a 50%, #ff33a1 50%);
    fill-break: glyph;
}
```

**A gradient normally spans all of a wrapped sentence,** not each line on its own, as the first card shows: with
`bounding-box`, the pink only starts halfway down the whole sentence.

**A picture follows the same choice.** Mario is stretched over all the text, over each line, or over each letter:

<p><img src="../../../../images/css/reference/text/effects/fill-break-mario.webp" alt="Three cards with a sentence in blue letters filled with a picture of Mario. His picture is stretched once over all the text, then over each line, then over each letter" width="880"></p>

<details>
<summary>The rest of the CSS in these two pictures</summary>

The sentence is on a card `300px` wide and `250px` tall, with this rule:

```css
.title {
    width: 270px;
    color: #f8fafc;
    font-size: 48px;
    font-weight: bold;
}
```

The picture is `fill-image: url("mymod:textures/gui/mario.png")` over `fill-color: #3d8bff`.

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `bounding-box` | one gradient over the rectangle round all the text | `fill-break: bounding-box` |
| `clone` | a whole gradient from the top to the bottom of each line | `fill-break: clone` |
| `glyph` | a whole gradient on each letter. This one is CrystalGUI's own | `fill-break: glyph` |

**At the moment, `clone` only splits a gradient up and down.** Across, every line uses the whole text's width, so a
left-to-right gradient looks the same as with `bounding-box`.

**How it combines:** it changes gradients, pictures and `pattern()`. A [material()](../images/image-values.md#material) ignores it, and so does a
`distance-gradient()`, which follows each letter's edge.

**Default:** `bounding-box` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

## fill-opacity

Makes every layer of the fill see-through.

These gold fills, with a white outline, are solid, half see-through and nearly invisible. The outline stays solid:

<p><img src="../../../../images/css/reference/text/effects/fill-opacity.webp" alt="Three cards with the word Wolf with a white outline. Its gold fill is solid, then half see-through, then almost gone" width="880"></p>

```css
.title {
    fill-color: gold;
    fill-opacity: 0.5;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| A number from `0` to `1` | `1` is solid, and `0` is invisible | `fill-opacity: 0.5` |

**Default:** `1` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

## fill-blend-mode

Chooses how a fill image mixes with the layers under it. This property is CrystalGUI's own.

These hollow letters are on a screenshot of a bridge, and filled with five stripes: white, grey, black, red and blue. With
`normal`, the stripes cover the bridge. With `multiply`, they darken it: white lets the bridge show as it is, and black
stays black. With `screen`, they lighten it, and with `difference`, their colours turn into other colours:

<p><img src="../../../../images/css/reference/text/effects/fill-blend-mode.webp" alt="Four cards with the hollow word Wolf on a screenshot of a bridge, filled with five stripes: white, grey, black, red and blue. With normal, the stripes cover the bridge. With multiply, they are dark, and the bridge shows through the white. With screen, they are pale. With difference, their colours are turned into others" width="592"></p>

```css
.title {
    fill-color: #8540ff;
    fill-image: linear-gradient(90deg, #ff3a1f, #1fd060);
    fill-blend-mode: plus-lighter;
}
```

<details>
<summary>The rest of the CSS in this picture</summary>

Every word here has this rule, and each card's label is the CSS that's different in it. The card's
`background-image` is `url("mymod:textures/gui/bridge.png")`:

```css
.title {
    font-size: 90px;
    font-weight: bold;
    fill-color: transparent;
    fill-image: linear-gradient(90deg,
        white 0% 20%, #808080 20% 40%, black 40% 60%,
        #ff5030 60% 80%, #2f8cff 80% 100%);
}
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | covers what's under it | `fill-blend-mode: normal` |
| Any other [blend mode](../images/blend-modes.md#every-mode), such as `multiply` or `screen` | mixes with what's under it in that way | `fill-blend-mode: multiply` |
| `plus-lighter` | adds its light to what's under it | `fill-blend-mode: plus-lighter` |
| Several, with commas | gives each layer of [fill-image](#fill-image) its own. A short list starts again from its first | `fill-blend-mode: plus-lighter, normal` |

**It takes [every blend mode](../images/blend-modes.md#every-mode),** which shows each one on five stripes like these.

**How it combines:** it changes the layers of [fill-image](#fill-image), not [fill-color](#fill-color). The
lowest layer mixes with the fill colour and whatever the element is on. Over a see-through part, such as the
game behind a page, a layer draws as `normal`.

**Default:** `normal` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

## stroke

Draws an outline round the letters, in a colour, or an image such as a gradient.

The first word has no outline, the second a thin gold one, and the third a thick one that goes from gold to tomato:

<p><img src="../../../../images/css/reference/text/effects/stroke.webp" alt="Three cards with the word Wolf: with no outline, with a thin gold outline, and with a thick outline that fades from gold to orange-red downwards" width="880"></p>

```css
.title {
    stroke: gold;
    stroke-width: 3px;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | removes the outline | `stroke: none` |
| A colour | draws the outline in it | `stroke: gold` |
| An image that [stroke-image](#stroke-image) takes | paints the outline with it | `stroke: material(mymod:flow)` |
| One of those, a comma, then a colour | paints the image over that colour | `stroke: material(mymod:flow), black` |

**How it combines:** `stroke` is a [shorthand](../shorthands.md) for [stroke-color](#stroke-color) and
[stroke-image](#stroke-image). **It always sets both**, even if you leave one out. It doesn't set
[stroke-width](#stroke-width), which is `1px` until you write it.

- **[Pictures](../images/effects.md#stroke) take it too,** and so do the lines of a 3D view's
  [markers](../element-types.md), which use the first colour and width.

**Default:** no outline, because the colour is `transparent` · **Inherited:** yes · **Animates:** the colour and image do

**Used in:** no guides at the moment

---

## stroke-color

Sets the colour of the outline. A list gives you several outlines, one outside the next.

The first word has one outline, the second two and the third three. **The first colour in the list is on top,** so it's
the one next to the letters, and the last is the outermost:

<p><img src="../../../../images/css/reference/text/effects/stroke-color.webp" alt="Three cards with the word Wolf: with a gold outline, with a black outline inside a red one, and with black, red and gold outlines from the letters out" width="880"></p>

```css
.title {
    stroke-color: black, tomato, gold;
    stroke-width: 2px, 5px, 8px;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| A colour | draws an outline in it | `stroke-color: #d9a93f` |
| `currentcolor` | uses the text's own [color](#color), even if [fill-color](#fill-color) is different | `stroke-color: currentcolor` |
| `transparent` | draws nothing | `stroke-color: transparent` |
| Several colours, with commas | draws one outline for each, with the width in the same place in [stroke-width](#stroke-width) | `stroke-color: black, gold` |

**How it combines:** each outline is drawn from the letters' edge, so a later one only shows if it's wider than the ones
before it.

**Default:** `transparent` · **Inherited:** yes · **Animates:** yes, if both lists have the same number of colours

**Used in:** no guides at the moment

---

## stroke-width

Sets how thick the outline is.

Black outlines of `1px`, `4px` and `8px` on `90px` text:

<p><img src="../../../../images/css/reference/text/effects/stroke-width.webp" alt="Three cards with the word Wolf with black outlines: thin, medium and thick" width="880"></p>

```css
.title {
    stroke-color: black;
    stroke-width: 4px;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| A length | sets how thick the outline is. `0` draws nothing | `stroke-width: 4px` |
| A percentage | is a share of the text's [font-size](fonts.md#font-size). On `20px` text, `10%` is `2px` | `stroke-width: 10%` |
| Several, with commas | gives each outline in [stroke-color](#stroke-color) its own width. A short list starts again from its first | `stroke-width: 2px, 6px` |

**Some outlines can only be so thick.** A font stores how far each pixel is from a letter's edge only up to a limit,
about `0.13em` in most fonts, which is about `12px` on `90px` text. In a font made for many characters, such as a Japanese one,
it's about `0.056em`. A wider outline is drawn at the limit. **An outline can be any width if all of these are true:**
its [stroke-linejoin](#stroke-linejoin) is `round`, it's a plain colour, its [stroke-align](#stroke-align) is `outset`,
and the fill is solid.

**How it combines:** a width alone draws nothing, because [stroke-color](#stroke-color) starts as `transparent`.

**Default:** `1px` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

## stroke-image

Paints the outline with images: gradients, pictures, repeated pictures or materials.

These outlines are `9px` thick, round dark letters, so there's room to see the paint. Each has one value:

<p><img src="../../../../images/css/reference/text/effects/stroke-image-kinds.webp" alt="The dark word Wolf nine times with a thick outline painted with a linear gradient, a radial gradient, a conic gradient, a reflected gradient, a diamond gradient, a distance gradient, a photo, a repeated jewel tile and a repeated compass turned a little" width="880"></p>

```css
.title {
    stroke-image: conic-gradient(red, gold, red);
    stroke-width: 9px;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | no image | `stroke-image: none` |
| A [gradient](../images/gradients.md), of any of the six kinds | paints the outline with it | `stroke-image: conic-gradient(red, gold, red)` |
| A [url()](../images/image-values.md#url) picture | stretches the picture over the text | `stroke-image: url("mymod:textures/gui/lava.png")` |
| [pattern()](../images/image-values.md#pattern) | repeats a picture along it | `stroke-image: pattern(url("mymod:textures/gui/scales.png"), 0.5)` |
| A [material()](../images/image-values.md#material) | paints it with a shader, which needs [`Material { Primitive Effect }`](#fill-letters-with-a-material) | `stroke-image: material(mymod:flow)` |
| Several, with commas | gives each outline its own. The first is on top | `stroke-image: material(mymod:flow), none` |

It takes the same values as [fill-image](#fill-image), with the same limits on gradients.

**A material makes the outline move.** The first outline is the turning colours, the second a neon light that runs round
the word, and the third the swirling aura:

<p><img src="../../../../images/css/reference/text/effects/stroke-image.webp" alt="A clip of three cards with the dark word Wolf: outlined in colours that turn, in a neon light that runs round the word, and in a swirling cyan and magenta aura" width="880"></p>

```css
.title {
    stroke-image: material(mymod:flow);
    stroke-width: 4px;
}
```

**How it combines:** an image paints over the [stroke-color](#stroke-color) in the same outline, so the colour shows
where the image is see-through. It doesn't set the width, so write [stroke-width](#stroke-width) too.

- **[Pictures](../images/effects.md#stroke-image) take it too.**
- **An outline with an image can only be so thick,** as [stroke-width](#stroke-width) explains.

**Default:** `none` · **Inherited:** yes · **Animates:** yes, as [How effects change](#how-effects-change) explains

**Used in:** no guides at the moment

---

## stroke-linejoin

Chooses the shape of an outline's outer corners: sharp or round.

These are gold blocky letters with a tomato outline. The top row's outlines are `4px` thick, and the bottom row's are
`12px`. With `miter`, the corners are square, as the letters' are. With `round`, each outer corner is a curve, which you
can only see once the outline is thick enough:

<p><img src="../../../../images/css/reference/text/effects/stroke-linejoin.webp" alt="Four cards with the word Wolf in gold blocky letters with a red outline. In the top row the outline is thin: square corners, then round corners. In the bottom row it is thick: square corners, then round corners" width="592"></p>

```css
.title {
    font-family: "Minecraft";
    font-size: 80px;
    color: #ffd257;
    stroke-color: tomato;
    stroke-width: 12px;
    stroke-linejoin: round;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `miter` | keeps corners sharp | `stroke-linejoin: miter` |
| `round` | rounds them | `stroke-linejoin: round` |

The web's `bevel`, `arcs` and `miter-clip` aren't supported.

**How it combines:** it only changes corners. `round` also lets some outlines be
[any width](#stroke-width). It's for text only, and a picture's outline ignores it.

**Default:** `miter` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

## stroke-break

Chooses what an outline's gradient stretches over: the whole text, each line or each letter.

These are the same two rows as [fill-break](#fill-break)'s, with the half yellow, half pink gradient on a `3px` outline
round dark letters. As with the fill, `clone` only splits a gradient up and down:

<p><img src="../../../../images/css/reference/text/effects/stroke-break.webp" alt="Five cards with a sentence in dark letters whose outlines are half yellow and half pink. Top row: split once halfway down the text, then on each line, then on each letter. Bottom row: split once halfway across the text, then on each letter" width="880"></p>

```css
.title {
    stroke-image: linear-gradient(90deg, #ffe14a 50%, #ff33a1 50%);
    stroke-width: 3px;
    stroke-break: glyph;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `bounding-box` | one gradient over the rectangle round all the text | `stroke-break: bounding-box` |
| `clone` | a whole gradient from the top to the bottom of each line | `stroke-break: clone` |
| `glyph` | a whole gradient on each letter. This one is CrystalGUI's own | `stroke-break: glyph` |

**How it combines:** it only changes gradients. A [material()](../images/image-values.md#material) ignores it.

**Default:** `bounding-box` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

## stroke-opacity

Makes every outline of the text see-through.

These `8px` black outlines are solid, half see-through and nearly invisible:

<p><img src="../../../../images/css/reference/text/effects/stroke-opacity.webp" alt="Three cards with the word Wolf with a thick black outline that is solid, then grey, then faint" width="880"></p>

```css
.title {
    stroke-color: black;
    stroke-width: 8px;
    stroke-opacity: 0.5;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| A number from `0` to `1` | `1` is solid, and `0` is invisible | `stroke-opacity: 0.5` |

**Default:** `1` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

## stroke-blend-mode

Chooses how an outline mixes with what's under it. This property is CrystalGUI's own.

These dark words are on the same bridge, with a thick outline of the same five stripes. With `normal`, the outline covers
the bridge. With `multiply`, it darkens it, and with `screen`, it lightens it. With `difference`, its colours turn into
other colours:

<p><img src="../../../../images/css/reference/text/effects/stroke-blend-mode.webp" alt="Four cards with the dark word Wolf on a screenshot of a bridge, with a thick outline of five stripes: white, grey, black, red and blue. With normal, the outline covers the bridge. With multiply, it is dark. With screen, it is pale. With difference, its colours are turned into others" width="592"></p>

```css
.title {
    color: #d9a93f;
    stroke-color: #8540ff;
    stroke-width: 5px;
    stroke-align: inset;
    stroke-blend-mode: plus-lighter;
}
```

<details>
<summary>The rest of the CSS in this picture</summary>

Every word here has this rule, and each card's label is the CSS that's different in it. The card's
`background-image` is `url("mymod:textures/gui/bridge.png")`:

```css
.title {
    font-size: 90px;
    font-weight: bold;
    color: #14161b;
    stroke-width: 8px;
    stroke-image: linear-gradient(90deg,
        white 0% 20%, #808080 20% 40%, black 40% 60%,
        #ff5030 60% 80%, #2f8cff 80% 100%);
}
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | covers what's under it | `stroke-blend-mode: normal` |
| Any other [blend mode](../images/blend-modes.md#every-mode), such as `multiply` or `screen` | mixes with what's under it in that way | `stroke-blend-mode: multiply` |
| `plus-lighter` | adds its light to what's under it | `stroke-blend-mode: plus-lighter` |
| Several, with commas | gives each outline its own. A short list starts again from its first | `stroke-blend-mode: normal, plus-lighter` |

**It takes [every blend mode](../images/blend-modes.md#every-mode),** which shows each one on five stripes like these.

**How it combines:** it mixes the whole outline, its colour and its image, with what's under it: the fill, the
outlines drawn before it, and whatever the element is on. Over a see-through part, it draws as `normal`.

**Default:** `normal` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

## stroke-align

Chooses whether the outline is outside the letters' edges, on them, or inside them.

All three outlines are `3px` thick. With `outset`, it's all round the letters, which look bigger. With `center`, half of
it covers their edges. With `inset`, it's all inside, so the letters keep their size, with a thin white line left down the middle:

<p><img src="../../../../images/css/reference/text/effects/stroke-align.webp" alt="Three cards with the word Wolf with a red outline: outside the white letters, half over their edges, and inside them" width="880"></p>

```css
.title {
    stroke-color: tomato;
    stroke-width: 3px;
    stroke-align: center;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `outset` | puts the whole outline outside the edge | `stroke-align: outset` |
| `center` | puts half outside and half inside | `stroke-align: center` |
| `inset` | puts the whole outline inside. Small gaps, such as the middle of an *o*, close up first | `stroke-align: inset` |

**How it combines:** it moves every outline, [text-stroke](#text-stroke)'s too.
[paint-order](#paint-order) decides whether a centred or inset outline is in front of the fill.

- **Don't use `inset` with `paint-order: stroke`.** The outline is then behind the letters, and completely inside them,
  so you can't see any of it.

**Default:** `outset` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

## paint-order

Chooses which layers are in front: the fill, the outlines and the shadows. CrystalGUI **paints**, or draws, one layer
after another, and whatever is painted last is on top.

Each word has a `6px` tomato outline centred on its edges, and a purple shadow. With `normal`, the outline covers the
edges of each letter. With `stroke`, the letters are in front of the outline. With `stroke fill shadow`, the shadow is painted
last, over everything:

<p><img src="../../../../images/css/reference/text/effects/paint-order.webp" alt="Three cards with the word Wolf with a thick red outline and a purple shadow. First, the outline covers the edges of the white letters. Second, the white letters are on top of the outline. Third, the purple shadow is on top of the letters and the outline" width="880"></p>

```css
.title {
    stroke-color: tomato;
    stroke-width: 6px;
    stroke-align: center;
    text-shadow: 8px 8px 0 #8540ff;
    paint-order: stroke;
}
```

**Values**

Use `normal`, or write the layers you want, from the back to the front:

| Value | What it does | Try |
|---|---|---|
| `normal` or `fill` | paints the fill, then the outlines, with shadows behind and inset shadows on top. An `outset` outline still goes behind a solid fill | `paint-order: normal` |
| `stroke` | paints the outlines behind the fill | `paint-order: stroke` |
| `shadow` | places the outer shadows | `paint-order: stroke fill shadow` |
| `inset-shadow` | places the inset shadows | `paint-order: inset-shadow fill stroke` |
| `fill(2)` or `stroke(2)` | is one layer, counted from the top. For the fill, the [fill-image](#fill-image) layers are counted first, then [fill-color](#fill-color) | `paint-order: fill(2) stroke fill(1)` |

- **Anything you don't write keeps its usual place:** outer shadows at the back, inset shadows on top, and other fills
  and outlines after the ones you write.

---

### Put a layer between two others

Both words are gold, with a fill image that's white on the bottom half, and a purple outline inside the edges. With
`normal`, the outline is over both. With `fill(2) stroke fill(1)`, the outline is over the gold but under the white:

<p><img src="../../../../images/css/reference/text/effects/paint-order-layers.webp" alt="Two cards with the word Wolf, gold on top and white below. In the first, a purple line runs round the inside of every letter. In the second, the purple line stops where the white half starts" width="592"></p>

```css
.title {
    fill-color: gold;
    fill-image: linear-gradient(to bottom, #ffffff00 50%, white 50%);
    stroke-color: #8540ff;
    stroke-width: 2.5px;
    stroke-align: inset;
    paint-order: fill(2) stroke fill(1);
}
```

---

### How paint-order behaves

**How it combines:** it only moves layers. It doesn't add or change any. A see-through fill keeps its outline in front.

**Default:** `normal` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

## text-shadow

Draws shadows and glows behind the letters, or inside them.

A sharp shadow, a soft one and a glow:

<p><img src="../../../../images/css/reference/text/effects/text-shadow.webp" alt="Three cards with the word Wolf: with a sharp black shadow to the lower right, with a soft one, and with a gold glow all round" width="880"></p>

```css
.title {
    text-shadow: 4px 4px 8px black;
}
```

**Values**

Write `none`, or one or more shadows with commas between them. Each has these parts, with spaces between them:

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Across** | moves the shadow to the right. A negative length moves it left | you can't | `text-shadow: 3px 0 black` |
| **Down** | moves the shadow down. A negative length moves it up | you can't | `text-shadow: 0 3px black` |
| **Blur** | softens its edge. A bigger length is softer, and reaches further. It can't be negative | `0`, a sharp edge | `text-shadow: 0 2px 6px black` |
| **Spread** | makes it thicker than the letters before it's softened. It can't be negative | `0` | `text-shadow: 0 0 2px 1px black` |
| **Colour** | sets its colour | the [fill-color](#fill-color) | `text-shadow: 0 2px 4px #00000080` |
| `inset` | draws it inside the letters, in front of the fill. [Inner glows and shadows](#inner-glows-and-shadows) shows it | behind them | `text-shadow: 1px 1px 0 black inset` |
| `fill` | casts it from the letters alone, not from their outline | the outline is part of the shape | `text-shadow: 6px 6px 0 black fill` |
| A [blend mode](../images/blend-modes.md#every-mode) | mixes it with what's under it in that way | `normal`, which covers it | `text-shadow: 0 0 12px gold screen` |
| An image: a gradient, a picture, `pattern()` or a material | paints it, in place of the colour | | `text-shadow: 8px 8px 0 linear-gradient(90deg, aqua, magenta)` |

- **Keep the lengths together, in this order:** across, down, blur, spread. The words and the colour can go before or
  after them.
- **The lengths can use `px` or `em`,** but not percentages. A number with no unit, such as `2`, counts as `px`.
- **A shadow with no offset is a glow.**

An `inset` shadow darkens one side of each letter. A `fill` shadow has the letters' shape, even though a white outline
makes them bigger. A purple `plus-lighter` glow brightens the card round the letters:

<p><img src="../../../../images/css/reference/text/effects/text-shadow-parts.webp" alt="Three cards with the word Wolf: with a dark edge inside each letter, with a white outline and a thin purple copy of the letters behind, and with a bright violet glow" width="880"></p>

---

### Several shadows

Put commas between them. **The first one is drawn on top.** The second and third words below swap their two
colours:

<p><img src="../../../../images/css/reference/text/effects/text-shadow-list.webp" alt="Three cards with the word Wolf: with a white edge inside a wide gold glow, with a red shadow then a gold one further out, and with a gold shadow then a red one further out" width="880"></p>

```css
.title {
    text-shadow: 4px 4px 0 tomato, 8px 8px 0 gold;
}
```

---

### Inner glows and shadows

Write `inset` and the shadow is drawn inside the letters, in front of the fill, instead of behind them. It's the same
shadow turned inside out: it starts at each letter's edge and fades towards the middle. These are steel-grey letters:

<p><img src="../../../../images/css/reference/text/effects/inset-glows.webp" alt="Three cards with the word Wolf in steel grey. The first has a thin red rim along the inside of every letter. The second is dark along the top and left insides of the letters. The third has a thicker, sharper purple rim" width="880"></p>

- **A shadow with no offset is an inner glow:** a rim round the inside of each letter, like the first card.
- **An offset moves where the shadow comes from,** so it darkens the edges on that side. With `4px 4px`, they're the top and
  left insides, like the second card.
- **A spread grows inwards,** so the rim gets thicker. On the third card, `4px` of spread and `2px` of blur give a sharp
  rim. **A spread wider than half a letter's stem fills the whole letter.**
- **A blur softens the rim,** as it does for any shadow.

```css
.title {
    text-shadow: 0 0 6px #ff3a1f inset;
}
```

**Several inner shadows make a bevel.** A light one on one side and a dark one on the opposite side make the letters look
raised, and swapping them makes them look engraved. The third card has an inner glow and an ordinary one together:

<p><img src="../../../../images/css/reference/text/effects/inset-bevel.webp" alt="Three cards with the word Wolf in gold. The first looks raised: a pale edge on the top and left insides and a dark one on the bottom and right. The second looks engraved: the other way round. The third is glowing orange inside and red outside, like hot metal" width="880"></p>

```css
.title {
    color: gold;
    text-shadow: 3px 3px 0 #ffffffc0 inset, -3px -3px 0 #00000090 inset;
}
```

**An inner shadow takes any image, as an outer one does.** A gradient, a
[distance-gradient()](../images/gradients.md#distance-gradient), a repeated picture or a material is painted in place of
the colour, inside the letters. These letters are dark, on a slate card. The jewels card is
`text-shadow: 0 0 10px 2px pattern(url("mymod:textures/gui/jewels.png"), 0.5) inset`:

<p><img src="../../../../images/css/reference/text/effects/inset-paints.webp" alt="A clip of six cards with the word Wolf in dark letters. Inside their edges: a gradient from cyan to magenta, an orange glow, a repeated jewel tile, flames, lightning and a swirling cyan and magenta aura" width="880"></p>

**Inner shadows are in front of the fill unless [paint-order](#paint-order) says otherwise.** With `inset-shadow fill`, the
glow is painted first and the solid gold fill covers it, so it's hidden:

<p><img src="../../../../images/css/reference/text/effects/inset-order.webp" alt="Two cards with the word Wolf in gold. The first has a red glow inside its edges. The second is plain gold, because its glow is behind the fill" width="592"></p>

<details>
<summary>The rest of the CSS in these pictures</summary>

Each card's label is the CSS that's different in it. The glows are on `color: #8aa0b8` letters, and the paints on
`color: #14161b` letters on a `#475569` card. The bevels and the last pair are on `color: gold` letters. Every word is
`font-size: 90px` and `font-weight: bold`.

</details>

---

### Paint a shadow with an image

Write a [gradient](../images/gradients.md), a [url()](../images/image-values.md#url) picture or `pattern()` where
the colour would go. The sixth has no image: its two shadows have blend modes.

<p><img src="../../../../images/css/reference/text/effects/text-shadow-paints.webp" alt="The white word Wolf nine times: with a shadow in a gradient from aqua to magenta, a rainbow glow going round the word, a glow from white through orange fading away, a shadow filled with a photo, a shadow filled with a jewel tile, a pink glow with a blue shadow mixed into the card, a glow from white through orange to pink, a shadow fading from pale yellow to dark orange, and a shadow filled with a repeated compass" width="880"></p>

- **A gradient or a picture stretches over all the text.** [fill-break](#fill-break) doesn't change a shadow.
- **A [distance-gradient()](../images/gradients.md#distance-gradient) runs outwards from the letters' edges.** Keep
  its spread, plus any outline's width, within about an eighth of the text's size. At the moment, a wider one is
  drawn in the first colour only.
- **An image takes the place of the colour,** so write one or the other.

---

### Paint a shadow with a material

Here a cyan and magenta aura crackles round the first word, a neon light runs round the second, and the third's shadow is
a copy of the letters in turning colours:

<p><img src="../../../../images/css/reference/text/effects/text-shadow-materials.webp" alt="A clip of three cards with the word Wolf: with a swirling cyan and magenta aura, with a running neon glow, and with a shadow of turning colours to the lower right" width="880"></p>

```css
.title {
    text-shadow: 0 0 10px 8px material(mymod:aura-picture);
}
```

Fire and lightning also work as an ordinary shadow to one side of the letters, as any other colour or image does. The first
two are `8px` right, `8px` down and `4px` soft, and the third is half of that. [The fire and lightning
materials](#the-fire-and-lightning-materials) has their code:

<p><img src="../../../../images/css/reference/text/effects/text-shadow-materials-offset.webp" alt="A clip of three cards with the word Wolf: with a shadow of flames to the lower right, with a shadow of lightning to the lower right, and with a smaller shadow of flames" width="880"></p>

```css
.title {
    text-shadow: 8px 8px 4px material(mymod:fire-text);
}
```

---

### text-shadow, picture-shadow, box-shadow or drop-shadow()

All four can make a glow, but they follow different shapes. `text-shadow` follows the word alone.
[picture-shadow](../images/effects.md#picture-shadow) follows a picture, [box-shadow](../borders/box-shadow.md#box-shadow)
the card's box, and [drop-shadow()](../images/filters.md#the-drop-shadow-function) everything the card draws.
[box-shadow's page](../borders/box-shadow.md#box-shadow-drop-shadow-picture-shadow-or-text-shadow) compares them on one card with the same glow:

<p><img src="../../../../images/css/reference/borders/box-shadow/shadows-compared.webp" alt="A clip of four cards with a turning star and the word Rank, each with a gold glow. With box-shadow, the glow is round the whole card. With drop-shadow, it is round the star and the word. With picture-shadow, it is round the star. With text-shadow, it is round the word" width="592"></p>

The same blur length is twice as soft in `drop-shadow()`.

---

### How text-shadow behaves

**How it combines:** each letter has its own shadow, in its own shape, which includes the outline unless the shadow has
`fill`. [paint-order](#paint-order) can move the shadows over the letters. To give the whole element a shadow, use
[drop-shadow()](../images/filters.md#the-drop-shadow-function).

- **A shadow doesn't take up any space,** and players can't click it.
- **Buttons, dropdowns, tabs and checkboxes** have a `text-shadow` from the built-in styles, so they don't inherit one.

**Default:** `none` · **Inherited:** yes · **Animates:** yes

**Used in:** [Use inheritance to pass styles from a container to its
contents](../../core/05-pass-styles-down-with-inheritance.md)

---

## How effects change

Colours, widths, opacities, images and shadows change gradually with
[transition](../motion-and-transitions.md#transition). In this clip, the pointer reaches each word. The first outline
grows from `1px` to `8px`, the second's gradient slides from yellow and orange to cyan and violet, and a glow fades in
round the third:

<p><img src="../../../../images/css/reference/text/effects/change.webp" alt="A clip of the pointer reaching three words, then leaving. The first word's outline grows thicker. The second changes from a yellow and orange gradient to a cyan and violet one. The third gets a gold glow. Each goes back when the pointer leaves" width="880"></p>

```css
.title {
    transition: text-shadow 0.6s;
}

.title:hover {
    text-shadow: 0 0 16px 6px gold;
}
```

That's the third word. The first has `stroke: black` and `transition: stroke-width 0.6s`, and `stroke-width: 8px` while
the pointer is on it. The second has a yellow to orange [fill-image](#fill-image) with `transition: fill-image 0.6s`, and
a cyan to violet one on hover.

**How each kind of change goes:**

| From and to | What you see |
|---|---|
| Two colours, widths or numbers | they change smoothly |
| Two lists of [stroke-color](#stroke-color) with different lengths | they swap halfway |
| Two gradients with the same number of colours and the same shape | the gradient slides from one to the other |
| One material with different values | the values change smoothly |
| Anything else, such as two different materials | one fades into the other |
| [stroke-align](#stroke-align), [paint-order](#paint-order), [stroke-linejoin](#stroke-linejoin), the breaks and blend modes | they don't animate |

---

### Change a material's values

A material's properties change smoothly. Writing a property after the material's name, as
[Change a material from CSS](../images/image-values.md#change-a-material-from-css) explains, gives a different look. As
the pointer reaches these words, the first's aura turns to fire, the second's neon outline to mint and teal, and the
third's aura fill to fire:

<p><img src="../../../../images/css/reference/text/effects/change-values.webp" alt="A clip of the pointer reaching three words, then leaving. The first word's cyan and magenta aura turns yellow and orange. The second's neon outline turns mint and teal. The third's fill turns from cyan and magenta to yellow and orange. Each goes back when the pointer leaves" width="880"></p>

```css
.title {
    text-shadow: 0 0 10px 8px material(mymod:aura-picture);
    transition: text-shadow 0.8s;
}

.title:hover {
    text-shadow: 0 0 10px 8px material(mymod:aura-picture, _Inner #ffe14a, _Outer #ff3a1f);
}
```

**It has to be the same material on both sides.** The other two words work the same way, with
[stroke-image](#stroke-image) and [fill-image](#fill-image) in place of the shadow.

---

### Fade from one material to another

Two different materials fade into each other. Here the first word's fill fades from the turning colours to the aura, the
second's shadow from the aura to the neon, and the third's outline from the neon to the turning colours:

<p><img src="../../../../images/css/reference/text/effects/change-materials.webp" alt="A clip of the pointer reaching three words, then leaving. The first word's fill fades from turning colours to cyan and magenta light. The second's glow fades from an aura to a neon light. The third's outline fades from neon to turning colours. Each fades back when the pointer leaves" width="880"></p>

```css
.title {
    fill-image: material(mymod:flow);
    transition: fill-image 0.8s;
}

.title:hover {
    fill-image: material(mymod:aura-picture);
}
```

---

### Make a material's shadow grow

A shadow's lengths change at the same time as its material. Each of these starts small, hardly showing round the letters,
and grows as the pointer reaches the word, while the material keeps moving:

<p><img src="../../../../images/css/reference/text/effects/change-grow.webp" alt="A clip of the pointer reaching three words, then leaving. An aura, a neon light and a fire-coloured aura each grow from hardly showing into a wide glow, and shrink back when the pointer leaves" width="880"></p>

```css
.title {
    text-shadow: 0 0 4px 0 material(mymod:aura-picture);
    transition: text-shadow 0.8s;
}

.title:hover {
    text-shadow: 0 0 12px 10px material(mymod:aura-picture);
}
```

---

## The older names

The web had these names before [fill-color](#fill-color) and [stroke](#stroke), and they work here too. Use whichever you
know.

| Older name | What it's like |
|---|---|
| [text-fill-color](#text-fill-color) | another way to write [fill-color](#fill-color) |
| [text-stroke](#text-stroke) | one more outline, over those of [stroke](#stroke) |

**`text-stroke` isn't the same property as `stroke`.** They differ in two ways: its colour starts as `currentcolor`, so a
width alone draws an outline, and its width starts as `0`.

---

## text-fill-color

Fills the letters with a colour. It's the older name of [fill-color](#fill-color).

```css
.title {
    text-fill-color: tomato;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| Any value of [fill-color](#fill-color) | does the same as writing it there | `text-fill-color: transparent` |

**How it combines:** it's a [shorthand](../shorthands.md) for [fill-color](#fill-color) alone, so whichever of the two is
written later wins.

**Default:** `currentcolor` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

## text-stroke

Draws one outline round the letters, and sets how thick it is and its colour.

The first has a black outline. The second has only a width, so its outline is the text's gold [color](#color). The third
has both a `text-stroke` and a wider `stroke`: the `text-stroke` is drawn on top:

<p><img src="../../../../images/css/reference/text/effects/text-stroke.webp" alt="Three cards with the word Wolf: with a black outline, in gold with a gold outline that makes it bolder, and with a black outline inside a wider red one" width="880"></p>

```css
.title {
    text-stroke: 3px black;
}
```

**Values**

Write one or both of these parts, **in any order**:

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Width** | sets how thick the outline is. Use any value from [text-stroke-width](#text-stroke-width) | it's `0`, so there's no outline | `text-stroke: 0.1em black` |
| **Colour** | sets the outline's colour. Use any value from [text-stroke-color](#text-stroke-color) | it's `currentcolor` | `text-stroke: 2px` |

`text-stroke: none` removes it.

**How it combines:** `text-stroke` is a [shorthand](../shorthands.md) for [text-stroke-width](#text-stroke-width) and
[text-stroke-color](#text-stroke-color), and **always sets both**. [stroke-align](#stroke-align),
[stroke-linejoin](#stroke-linejoin) and [paint-order](#paint-order) change it as they change
[stroke](#stroke)'s outlines. The [stroke-width](#stroke-width) limit on thick outlines applies too.

**Default:** no outline · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

## text-stroke-width

Sets how thick [text-stroke](#text-stroke)'s outline is.

On `90px` text, `2px` is a thin line. `0.08em` is about `7.2px`, and stays in proportion at any size: on the third card
the text is half as big, so the outline is half as thick:

<p><img src="../../../../images/css/reference/text/effects/text-stroke-width.webp" alt="Three cards with the word Wolf with a black outline: thin, then thick, then as thick in proportion on smaller text" width="880"></p>

```css
.title {
    text-stroke-width: 0.08em;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| A length | sets the thickness. `0` means no outline | `text-stroke-width: 1px` |
| A length in `em` | `1em` is the whole [font-size](fonts.md#font-size). On `20px` text, `0.1em` is `2px` | `text-stroke-width: 0.1em` |
| A percentage | is also a share of the [font-size](fonts.md#font-size), so `10%` is the same as `0.1em` | `text-stroke-width: 10%` |

**How it combines:** it's the width of [text-stroke](#text-stroke)'s outline, not of [stroke](#stroke)'s. A width alone
draws an outline in [color](#color).

**Default:** `0` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

## text-stroke-color

Sets the colour of [text-stroke](#text-stroke)'s outline.

```css
.title {
    text-stroke-width: 2px;
    text-stroke-color: #2b1d0c;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| A colour | colours the outline. A completely see-through one removes it | `text-stroke-color: black` |
| `currentcolor` | uses the text's own [color](#color) | `text-stroke-color: currentcolor` |

**How it combines:** a colour alone draws nothing. Set a width too.

**Default:** `currentcolor` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

## The fire and lightning materials

Each is one shader that paints a fill, an outline or a shadow without any change: `i.distance.w` is how much of the
layer is there. It is `1` on a fill or an outline, and in a shadow it falls from `1` at the letters' edge to `0` at its
far end, so the same flames or lightning fill the letters and fade away round them. `cg_text_run_uv(i.param)` is where
the pixel is in the whole text, from `0` to `1`. Both repeat every `3.36` seconds, as the clips do. This is
`fire-text.shader`, then its material:

```glsl
// assets/mymod/shaders/ui/fire-text.shader
#domain ui
#include "crystalgraphics:shaders/lib/noise.glsl"

// For an outline, a fill or a shadow, which draw with the Effect primitive
Material { Primitive Effect }

// Flames licking up from the letters, in a fill, an outline or a shadow alike. close is the layer's coverage
// (CgUiInput.distance.w): 1 on a fill or outline, and in a shadow 1 at the letter's edge falling to 0 at its far end, so
// the same flames fill the letters and burn away round them. The noise scrolls upward, two phases crossfaded so the
// loop of CG_TIME's 3.36 s has no jump; fire is hottest at the word's foot.
void surface(in CgUiInput i, inout CgUiSurface s) {
    vec2 run = cg_text_run_uv(i.param);                 // 0 to 1 across the whole text, y down
    float close = i.distance.w;
    float u = fract(CG_TIME / 3.36 * 3.0);
    vec2 p = vec2(run.x * 14.0, run.y * 2.6);
    float n = mix(fbm4(p + vec2(0.0, u * 1.6)), fbm4(p + vec2(0.0, (u - 1.0) * 1.6)), u);
    vec2 tp = p * vec2(2.2, 1.5) + vec2(n * 1.5, 0.0);
    float tongues = mix(fbm4(tp + vec2(0.0, u * 2.0)), fbm4(tp + vec2(0.0, (u - 1.0) * 2.0)), u);
    float f = close * 0.85 + (n - 0.5) * 2.0 + (tongues - 0.5) * 0.8 + (run.y - 0.5) * 0.5 - 0.15;
    vec3 c = mix(vec3(0.45, 0.02, 0.0), vec3(1.0, 0.25, 0.0), smoothstep(0.0, 0.45, f));
    c = mix(c, vec3(1.0, 0.68, 0.08), smoothstep(0.6, 1.1, f));
    c = mix(c, vec3(1.0, 0.95, 0.75), smoothstep(1.3, 1.8, f));
    float alpha = max(smoothstep(0.0, 0.07, f), smoothstep(0.85, 1.0, close));
    s.color = vec4(c, alpha) * i.color;
}
```

```yaml
# assets/mymod/materials/fire-text.yaml
# material(mymod:fire-text) in CSS names this file, not the .shader. This file then names the shader.
_v: 1                                  # the version of the file's format
shader: mymod:shaders/ui/fire-text.shader
```

And this is `lightning-text.shader`, then its material:

```glsl
// assets/mymod/shaders/ui/lightning-text.shader
#domain ui
#include "crystalgraphics:shaders/lib/noise.glsl"

// For an outline, a fill or a shadow, which draw with the Effect primitive
Material { Primitive Effect }

// Lightning, in a fill, an outline or a shadow alike; close is the layer's coverage (CgUiInput.distance.w): 1 on a fill
// or outline, and in a shadow 1 at the letter's edge falling to 0 at its far end. Ten arcs, each struck anew 48 times a
// loop of CG_TIME's 3.36 s (about 14 a second) on its own path and fading within its strike, only some lit at once. An
// arc is a thin jagged line, a broad bend with a fine crackle on it, running across the word or down it, with a fork
// leaving it; a bright core in a tight glow, over a dark, mottled blue charge that is brightest beside the letter.
void surface(in CgUiInput i, inout CgUiSurface s) {
    vec2 run = cg_text_run_uv(i.param);                 // 0 to 1 across the whole text, y down
    float close = i.distance.w;
    float t = CG_TIME;
    float phase = fract(t / 3.36) * 48.0;
    vec2 q = vec2(run.x * 3.0, run.y);                  // in heights of the word, which is about three wide
    float cores = 0.0, glow = 0.0;
    for (int k = 0; k < 10; k++) {
        float fk = float(k);
        float local = phase + fk * 4.8;                 // each arc strikes on its own beat
        float strike = floor(mod(local, 48.0)) + fk * 17.0;
        float age = fract(local);
        float lit = step(0.5, hash12(vec2(strike, 1.3)));
        bool across = hash12(vec2(strike, 2.9)) > 0.5;
        float a = across ? q.x : q.y;
        float b = across ? q.y : q.x;
        float range = across ? 1.0 : 3.0;
        float centre = hash12(vec2(strike, 4.1)) * (across ? 3.0 : 1.0);
        float span = mix(0.5, 1.4, hash12(vec2(strike, 7.9)));
        float along = 1.0 - smoothstep(span * 0.55, span, abs(a - centre));
        float line = hash12(vec2(strike, 5.3)) * range;
        float bend = (value_noise(vec2(a * 3.2 + strike * 3.1, fk * 5.7)) - 0.5) * 0.5;
        float crackle = (value_noise(vec2(a * 17.0 + strike * 1.7, fk * 2.3)) - 0.5) * 0.1;
        float d = b - line - bend - crackle;
        // a fork leaving the arc at its centre, one side of it
        float side = hash12(vec2(strike, 8.7)) > 0.5 ? 1.0 : -1.0;
        float fork = d - side * max((a - centre) * side, 0.0) * 0.55
                - (value_noise(vec2(a * 22.0 + strike, fk * 9.1)) - 0.5) * 0.08;
        float on = lit * along * (1.0 - 0.55 * age);
        cores += on * (exp(-(d * d) / 0.00035) + 0.6 * exp(-(fork * fork) / 0.0003) * step(centre * side, a * side));
        glow += on * (exp(-abs(d) * 16.0) + 0.5 * exp(-abs(fork) * 20.0));
    }
    // the charge: a dark, mottled storm cloud whose pattern drifts round a circle so it closes with the loop
    float w = t / 3.36 * 6.2831853;
    float mottle = fbm4(vec2(run.x * 9.0, run.y * 3.5) + vec2(cos(w), sin(w)) * 0.7);
    vec3 charge = mix(vec3(0.01, 0.04, 0.3), vec3(0.06, 0.28, 0.95), smoothstep(0.25, 0.75, mottle)) * (0.25 + close * 0.75);
    vec3 c = charge + vec3(0.35, 0.65, 1.0) * glow * 0.55 + vec3(1.0) * cores;
    float alpha = clamp(close * 0.75 + (cores * 0.9 + glow * 0.45) * (0.35 + 0.65 * sqrt(close)), 0.0, 1.0);
    s.color = vec4(min(c, vec3(1.0)), max(alpha, smoothstep(0.85, 1.0, close))) * i.color;
}
```

```yaml
# assets/mymod/materials/lightning-text.yaml
# material(mymod:lightning-text) in CSS names this file, not the .shader. This file then names the shader.
_v: 1                                  # the version of the file's format
shader: mymod:shaders/ui/lightning-text.shader
```
