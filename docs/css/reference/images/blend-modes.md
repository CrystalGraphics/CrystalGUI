---
title: "Blend modes: mix colours with what's behind"
description: Every blend mode, with a picture of each, and the properties that use them.
sidebar_position: 9
kind: reference
---

# Blend modes: mix colours with what's behind

<!-- remake: python tools/studio/studio.py take css/reference/images/blend-modes -->

Normally, whatever is drawn in front **covers** what's behind it. A **blend mode** mixes the two colours instead, like
shining one slide through another on a projector. The mode says how to mix them.

Here is Nyan Cat on a screenshot of a bridge. With `normal`, the cat covers the bridge. With the others, the bridge's
colours become part of the cat:

<p><img src="../../../../images/css/reference/images/blend-modes/overview.webp" alt="Four screenshots of a red bridge with Nyan Cat in front. With normal, the cat covers the bridge. With multiply, the cat is darker and the bridge shows through it. With screen, the cat is pale and glowing. With difference, the cat's colours are turned into other colours" width="700"></p>

<details>
<summary>The CSS of the cat's card</summary>

```css
.card {
    width: 265px;
    height: 110px;
    background-image: image("mymod:textures/gui/nyan-cat.png");
    background-size: 100% 100%;
}
```

</details>

```css
.card {
    mix-blend-mode: multiply;
}
```

The card is inside an element whose background is the screenshot, so the screenshot is what's behind the card.

| Property | What it blends |
|---|---|
| [mix-blend-mode](#mix-blend-mode) | a whole element with what's behind it |
| [background-blend-mode](#background-blend-mode) | an element's background images with each other and its background colour |
| [fill-blend-mode](../text/effects.md#fill-blend-mode) | an image inside letters, with what's under it |
| [stroke-blend-mode](../text/effects.md#stroke-blend-mode) | the outline around letters or around a picture |

Both properties on this page take the same modes. [Every mode](#every-mode) shows each one.

- **What's behind** is everything your app has already drawn where the element goes, such as its parent's background.
- **Where your app has drawn nothing, a mode does nothing.** Over the game behind your app, the element looks as it does
  with `normal`.

---

## mix-blend-mode

Blends a whole element with what's behind it.

```css
.badge {
    mix-blend-mode: multiply;
}
```

The element's background, its text and everything inside it are put together first, then that one picture is blended.
Here, the blue badge and the white word on it blend with the bridge together. With `multiply`, white leaves what's behind
as it is, so the word shows the bridge's own colours while the blue around it darkens them:

<p><img src="../../../../images/css/reference/images/blend-modes/whole-element.webp" alt="A blue badge with the word Wolves in white on a screenshot of a bridge, three times. With normal, the badge covers the bridge. With multiply, the badge is a dark blue tint over the bridge, and the word shows the bridge in its own colours. With screen, the badge is a pale blue tint and the word is white" width="637"></p>

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | covers what's behind | `mix-blend-mode: normal` |
| A mode from [Every mode](#every-mode) | mixes the element with what's behind | `mix-blend-mode: screen` |

**How it combines:** [opacity](filters.md#opacity) also works, and fades the blended element.

- **Any value except `normal` makes the element a [stacking context](../layout/position-and-stacking.md#stacking-contexts),** so the elements
  inside it are layered with each other as one group.

**Default:** `normal` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## background-blend-mode

Blends an element's background images with the images under them, and with its
[background-color](backgrounds.md#background-color). It never blends with what's behind the element.

A gradient from gold to purple is the first image here, and the bridge screenshot is under it. With `normal`, the
gradient covers the screenshot. With the others, you see both:

<p><img src="../../../../images/css/reference/images/blend-modes/background-blend-mode.webp" alt="Four cards. With normal, only a gradient from gold to purple shows. With multiply, the bridge shows through the gradient, darkened. With screen, it shows through, lightened. With luminosity, the bridge's own colours show, light on the left and dark on the right, as the gradient is" width="1132"></p>

```css
.card {
    background-image:
        linear-gradient(to right, gold, #5b2a8e),
        url("mymod:textures/gui/bridge.png");
    background-size: 100% 100%;
    background-blend-mode: multiply;
}
```

The last image blends with the background colour. Here, the screenshot is the only image, and the colour under it is
blue:

<p><img src="../../../../images/css/reference/images/blend-modes/background-colour.webp" alt="Four cards of the bridge screenshot with a blue background colour. With normal, the screenshot covers the blue. With multiply, it is darker and bluer. With screen, it is lighter and bluer. With luminosity, it is all shades of blue" width="1132"></p>

```css
.card {
    background-color: #2f8cff;
    background-image: url("mymod:textures/gui/bridge.png");
    background-size: 100% 100%;
    background-blend-mode: luminosity;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | each image covers what's under it | `background-blend-mode: normal` |
| A mode from [Every mode](#every-mode) | mixes each image with what's under it | `background-blend-mode: multiply` |
| Several, with commas | gives each image its own, in the same order as [background-image](backgrounds.md#background-image). A short list starts again from its first | `background-blend-mode: screen, normal` |

**How it combines:** CrystalGUI blends the images together first, then draws the result behind the element's contents.

**Default:** `normal` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## Every mode

Each card below is the same: five stripes, white, grey, black, red and blue, on the bridge screenshot. Here it is with
`normal`, before any mode:

<p><img src="../../../../images/css/reference/images/blend-modes/stripes.webp" alt="A card of five stripes, white, grey, black, red and blue, covering the middle of a screenshot of a red bridge" width="180"></p>

Look at each stripe to see what a mode does with light, grey, dark and coloured parts, and compare it with the bridge
around the card. The labels use `mix-blend-mode`, and every mode works the same way in the other properties.

<details>
<summary>The CSS of the striped card</summary>

```css
.card {
    width: 140px;
    height: 64px;
    background-image: linear-gradient(to right,
        white 0% 20%, #808080 20% 40%, black 40% 60%,
        #ff5030 60% 80%, #2f8cff 80% 100%);
}
```

</details>

In the tables, **top** is the colour of the element, and **behind** is the colour already there.

---

### Modes that darken

<p><img src="../../../../images/css/reference/images/blend-modes/darken.webp" alt="The striped card with multiply, darken, color-burn, linear-burn and darker-color. In each, the white stripe disappears, leaving the bridge unchanged, and the other stripes darken the bridge" width="730"></p>

White does nothing in these, and black usually stays black.

| Mode | What it does |
|---|---|
| `multiply` | multiplies the two colours, like two sheets of coloured glass. The most useful one for shadows and tints |
| `darken` | keeps the darker amount of red, of green and of blue |
| `color-burn` | darkens what's behind towards the top colour, with strong colours |
| `linear-burn` | adds the two and takes away white. Darker than `multiply` |
| `darker-color` | keeps whichever whole colour is darker, without mixing them |

---

### Modes that lighten

<p><img src="../../../../images/css/reference/images/blend-modes/lighten.webp" alt="The striped card with screen, lighten, color-dodge, linear-dodge, plus-lighter and lighter-color. In each, the black stripe disappears, leaving the bridge unchanged, and the other stripes lighten the bridge" width="754"></p>

Black does nothing in these, and white usually stays white.

| Mode | What it does |
|---|---|
| `screen` | the opposite of `multiply`, like two projectors on one wall. Good for glows and light |
| `lighten` | keeps the lighter amount of red, of green and of blue |
| `color-dodge` | brightens what's behind towards the top colour, with strong highlights |
| `linear-dodge` | adds the two colours together |
| `plus-lighter` | adds the top's light to what's behind, as the web's glows do |
| `lighter-color` | keeps whichever whole colour is lighter, without mixing them |

---

### Modes that add contrast

<p><img src="../../../../images/css/reference/images/blend-modes/contrast.webp" alt="The striped card with overlay, soft-light, hard-light, vivid-light, linear-light, pin-light and hard-mix. The grey stripe mostly disappears, the white stripe lightens the bridge and the black stripe darkens it, except in hard-mix, which turns everything into a few bright colours" width="730"></p>

These darken some parts and lighten others. Except for `hard-mix`, the grey stripe leaves what's behind almost as it is.

| Mode | What it does |
|---|---|
| `overlay` | darkens where behind is dark and lightens where it's light, so the bridge's shapes stay clear |
| `soft-light` | a gentle version: a light top lightens a little, and a dark top darkens a little |
| `hard-light` | like `overlay`, but the top colour decides whether to darken or lighten |
| `vivid-light` | works like `color-burn` where the top is darker than grey, and like `color-dodge` where it's lighter. Very strong |
| `linear-light` | works like `linear-burn` where the top is darker than grey, and like `linear-dodge` where it's lighter |
| `pin-light` | replaces only the colours behind that are lighter than a dark top allows, or darker than a light top allows |
| `hard-mix` | makes each of red, green and blue either fully off or fully on, so only eight colours are left |

---

### Modes that compare the two

<p><img src="../../../../images/css/reference/images/blend-modes/compare.webp" alt="The striped card with difference, exclusion, subtract and divide. With difference and exclusion, the white stripe turns the bridge into its opposite colours and the black stripe disappears. With subtract, the white stripe is black. With divide, the black stripe is white" width="914"></p>

| Mode | What it does |
|---|---|
| `difference` | takes the darker colour from the lighter. White turns what's behind into its opposite, and black does nothing |
| `exclusion` | like `difference`, with less contrast |
| `subtract` | takes the top colour away from what's behind. Black does nothing, and white leaves black |
| `divide` | divides what's behind by the top colour. White does nothing, and black usually leaves white |

---

### Modes that take one part of a colour

A colour has a **hue** (which colour it is, such as red), a **saturation** (how strong it is, from grey to vivid) and a
**luminosity** (how light it is). Each of these modes takes some of them from the top and the rest from behind:

<p><img src="../../../../images/css/reference/images/blend-modes/colour.webp" alt="The striped card with hue, saturation, color and luminosity. With color, the red and blue stripes tint the bridge and the other stripes turn it grey. With luminosity, the stripes' lightness takes the bridge's colours" width="914"></p>

| Mode | Taken from the top | Taken from behind |
|---|---|---|
| `hue` | hue | saturation and luminosity |
| `saturation` | saturation | hue and luminosity |
| `color` | hue and saturation | luminosity |
| `luminosity` | luminosity | hue and saturation |

White, grey and black have no saturation, so with `color` they turn what's behind grey.

---

## Blend letters and shadows

The same modes work on text. [fill-blend-mode](../text/effects.md#fill-blend-mode) blends a
[fill-image](../text/effects.md#fill-image) with what's under it. Here the letters have an orange image and no colour of
their own under it, so the image blends with the bridge:

<p><img src="../../../../images/css/reference/images/blend-modes/letters.webp" alt="The word Wolves in orange on the bridge screenshot, three times. With normal, the letters are plain orange. With overlay, the bridge's shapes show through them. With difference, the letters take other colours" width="708"></p>

```css
.title {
    fill-color: transparent;
    fill-image: linear-gradient(#ffb000, #ffb000);
    fill-blend-mode: overlay;
}
```

---

### Letters that darken

The same orange image with three modes that darken, here over the bright sky, where darkening is easy to see:

<p><img src="../../../../images/css/reference/images/blend-modes/letters-darken.webp" alt="The word Wolves across the sky and treetops with multiply, darken and color-burn. Each darkens what's behind the letters in its own way" width="708"></p>

---

### Letters that lighten

And three that lighten, which suit bright, glowing words:

<p><img src="../../../../images/css/reference/images/blend-modes/letters-lighten.webp" alt="The word Wolves on the bridge with screen, color-dodge and plus-lighter. In each, the letters are brighter than the bridge behind them" width="754"></p>

---

### Blend an outline

[stroke-blend-mode](../text/effects.md#stroke-blend-mode) blends the outline. These letters are see-through inside an
orange outline:

<p><img src="../../../../images/css/reference/images/blend-modes/letters-outline.webp" alt="The outlined word Wolves on the bridge with normal, screen and difference. With normal the outline is plain orange, with screen it is lighter, and with difference it changes colour with what is behind it" width="754"></p>

```css
.title {
    fill-color: transparent;
    stroke-color: #ffb000;
    stroke-width: 3px;
    stroke-align: outset;
    stroke-blend-mode: screen;
}
```

---

### Blend a shadow

A shadow's mode goes at the end of its value, in [text-shadow](../text/effects.md#text-shadow). Here, white letters have
a wide orange glow round them, over the sky:

<p><img src="../../../../images/css/reference/images/blend-modes/letters-shadow.webp" alt="The white word Wolves with a wide orange glow against the sky, three times: with no mode, the glow is orange. With multiply, it is darker and greener. With difference, it turns to other colours" width="825"></p>

```css
.title {
    color: white;
    text-shadow: 0 0 6px 6px #ffb000 multiply;
}
```

---

### Pictures and boxes

- **[stroke-blend-mode](effects.md#stroke-blend-mode) also blends the outline round a picture,** and
  [picture-shadow](effects.md#picture-shadow) takes a mode at the end of its value, as `text-shadow` does.
- **[box-shadow](../borders/box-shadow.md) has no mode of its own.** [mix-blend-mode](#mix-blend-mode) blends it with the
  rest of its element.
