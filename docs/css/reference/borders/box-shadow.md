---
title: Box shadows
description: Every value for the shadows and glows around or inside an element's edges, including shadows drawn by a material.
sidebar_position: 3
kind: reference
---

# Box shadows

<!-- remake: python tools/studio/studio.py take css/reference/borders/box-shadow -->

**A box shadow** is a soft copy of an element's shape, drawn behind it, like the shadow a card casts when you hold it
above a table. It can make a card look lifted off the screen, give it a glow, or make it look pressed in. The
[box-shadow](#box-shadow) property draws it. A shadow takes up no space, so nothing moves when one appears.

These cards have a soft shadow below, a gold glow, a shadow inside the edges that makes the card look pressed in, and a
shadow with sharp edges:

<p><img src="../../../../images/css/reference/borders/box-shadow/overview.webp" alt="Four brown cards. The first has a soft dark shadow below it. The second has a gold glow all round. The third has a shadow inside its top edge. The fourth has a sharp red shadow below and to its right" width="880"></p>

**A shadow can also be drawn by a [material](#use-a-material-as-the-shadow),** which is a shader of your own. This one
crackles round the card:

<p><img src="../../../../images/css/reference/images/image-values/material-shadow.webp" alt="A clip of a dark card with a thin gold border, wrapped in crackling cyan and magenta light, with two bright comets chasing each other round it" width="469"></p>

<details>
<summary>The rest of the CSS in these pictures</summary>

The cards are brown, on a grey-blue background. Each label is the CSS that's different in that panel. The four cards in
the first picture have this CSS too:

```css
.card {
    width: 180px;
    height: 90px;
    align-items: center;
    justify-content: center;
    color: #f4e9d8;
    background: #5c4526;
}
```

The cards in the other still pictures have this CSS:

```css
.card {
    width: 140px;
    height: 80px;
    align-items: center;
    justify-content: center;
    color: #f4e9d8;
    background: #5c4526;
}
```

</details>

In the examples, `.card` is an element with text inside it. For lengths and colours, see [Units](../values/units.md) and
[Colours](../values/colours.md). The other lines around an element are the [border](borders-and-corners.md#border) and
the [outline](outlines.md#outline).

---

## box-shadow

Draws one or more shadows around an element, or inside it.

```css
.card {
    box-shadow: 0 6px 12px black;
}
```

This draws the card's shape again in black, `6px` lower than the card, with `12px` of blur to soften its edge. The card covers
most of it, so you see it as a shadow below.

**Values**

Write `none`, or the parts of a shadow with spaces between them:

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Across** | [moves the shadow](#move-the-shadow) to the right. A negative length moves it to the left | you can't | `box-shadow: 10px 0` |
| **Down** | moves the shadow down. A negative length moves it up | you can't | `box-shadow: 0 10px` |
| **Blur** | [softens the shadow's edge](#soften-its-edge). A bigger length is softer, and reaches further. It can't be negative | it's `0`, so the edge is sharp | `box-shadow: 0 8px 8px` |
| **Spread** | [makes the shadow bigger](#make-it-bigger-or-smaller) than the element on every side, or smaller if it's negative | it's `0`, the element's own size | `box-shadow: 0 0 10px 8px` |
| **Colour** | [colours the shadow](#colour-it). A [material](#use-a-material-as-the-shadow) can go here instead | it's the element's [color](../text/effects.md#color), the same as `currentcolor` | `box-shadow: 0 0 12px gold` |
| `inset` | [draws the shadow inside](#draw-it-inside-with-inset) the element | the shadow is outside | `box-shadow: inset 0 0 14px black` |

- **Always keep the lengths in this order:** across, down, blur, spread. You need the blur to write a spread, even if
  the blur is `0`.
- **The colour and `inset` can each go before or after all the lengths,** but not between them.
- **The lengths can use `px` or `em`,** but not percentages. `0` needs no unit. CrystalGUI reads any other number without
  one as `px`, but write `px` so it's clear.

---

### Move the shadow

The first length moves the shadow across, and the second moves it down:

<p><img src="../../../../images/css/reference/borders/box-shadow/offset.webp" alt="Three cards with sharp black shadows. With 10px 0, the shadow shows to the right. With 0 10px, it shows below. With -10px -10px, it shows above and to the left" width="724"></p>

---

### Soften its edge

The third length is the blur. Without it, the shadow's edge is as sharp as the card's:

<p><img src="../../../../images/css/reference/borders/box-shadow/blur.webp" alt="Three cards with black shadows below them. Without a third length, the shadow has a sharp edge. With 8px, it's soft. With 20px, it's much softer and reaches further" width="724"></p>

---

### Make it bigger or smaller

The fourth length is the spread. `8px` makes the shadow `8px` bigger than the card on every side, before it's moved and
softened. A negative spread makes it smaller, which leaves a narrow shadow under the card. A spread with no blur and no
movement draws a ring round the card, like an [outline](outlines.md#outline):

<p><img src="../../../../images/css/reference/borders/box-shadow/spread.webp" alt="Four cards. The first has a thin dark haze round it. The second, with a spread of 8px, has a much wider one. The third, with a spread of -8px, has a narrow shadow only under it. The fourth has a solid gold ring 4px wide" width="480"></p>

---

### Colour it

Use any CSS colour. Without one, the shadow is the colour of the card's text. A see-through colour makes a fainter
shadow:

<p><img src="../../../../images/css/reference/borders/box-shadow/colour.webp" alt="Three cards with glows round them. The first is cream, like the word Card. The second is gold. The third is a faint red" width="724"></p>

---

### Draw it inside with `inset`

`inset` draws the shadow inside the element's [border](borders-and-corners.md#border), over the background and under the
text. The lengths work the other way round from outside: moving it right and down shows it along the **left and top**
edges, as if the card were a hole:

<p><img src="../../../../images/css/reference/borders/box-shadow/inset.webp" alt="Three cards. The first has a soft dark shadow inside all its edges. The second has one inside its left and top edges. The third has a solid gold ring inside its edges" width="724"></p>

---

### Write several shadows

**Put commas between shadows to draw more than one.** The first one you write is drawn on top. In the first card, the
`4px` gold ring is on top of the `8px` red one, so you see both. In the second, the wider red ring is on top and hides
the gold one. The third card has a shadow below it and a thin light line inside its top edge:

<p><img src="../../../../images/css/reference/borders/box-shadow/several.webp" alt="Three cards. The first has a gold ring with a red ring round it. The second only shows a wide red ring. The third has a dark shadow below it and a pale line along the inside of its top edge" width="724"></p>

Each shadow has its own parts, and any of them can be `inset`.

---

### The shadow follows the element's shape

A shadow has the element's [border-radius](borders-and-corners.md#border-radius), so round cards and
[pills](borders-and-corners.md#make-a-pill) get round shadows. A spread makes the round corners bigger, and square
corners stay square:

<p><img src="../../../../images/css/reference/borders/box-shadow/shape.webp" alt="Three cards with gold glows. The glow of the square card has square corners. The glow of the card with round corners is rounder. The glow of the pill is a pill" width="724"></p>

---

### box-shadow, drop-shadow(), picture-shadow or text-shadow

All four can make a glow, but each follows a different shape. This card has no background. It has a star as its
[overlay](../images/overlays.md#overlay) and the word *Rank*, and every card has the same gold glow, `0 0 12px 6px`:

- **`box-shadow` follows the card's box,** whatever is in it. The box has no background, so only the part of its glow
  outside the card shows.
- **[drop-shadow()](../images/filters.md#the-drop-shadow-function) follows everything the card draws,** the star and the
  word. It goes in [filter](../images/filters.md#filter), where the same blur length is twice as soft, so its glow is
  wider and fainter.
- **[picture-shadow](../images/effects.md#picture-shadow) follows the star alone.**
- **[text-shadow](../text/effects.md#text-shadow) follows the word alone.**

<p><img src="../../../../images/css/reference/borders/box-shadow/shadows-compared.webp" alt="A clip of four cards with a turning star and the word Rank, each with a gold glow. With box-shadow, the glow is round the whole card. With drop-shadow, it is round the star and the word. With picture-shadow, it is round the star. With text-shadow, it is round the word" width="592"></p>

<details>
<summary>The rest of the CSS in this picture</summary>

The cards have this rule, and each panel's label is the CSS that's different in it:

```css
.card {
    width: 200px;
    height: 90px;
    flex-direction: row;
    align-items: center;
    justify-content: flex-end;
    padding-right: 14px;
    color: #f4e9d8;
    overlay: url("mymod:textures/gui/star.webp");
    overlay-size: contain;
    overlay-position: left;
}

.title {
    font-size: 36px;
    font-weight: bold;
}
```

</details>

- **Use `box-shadow` for cards, panels and buttons.** It can also use a spread, `inset` and a material, and it's quicker
  to draw.
- **Use `drop-shadow()` for shapes that aren't boxes,** such as a picture with see-through parts.
- **An outer shadow is never drawn behind the element itself,** so it doesn't show through a see-through background.
- **The same softness takes half the length in `drop-shadow()`:** `drop-shadow(8px 8px 2px)` is as soft as
  `box-shadow: 8px 8px 4px`.

---

### Use a material as the shadow

**`material()` goes where the colour does.** Your shader chooses the shadow's colour at each pixel, and CrystalGUI keeps
the soft edge, so the shadow reaches only as far as your four lengths say:

```css
.card {
    box-shadow: 0 0 18px 10px material(mymod:aura);
}
```

The material `mymod:aura` is two files in your mod. [Put a material on a box
shadow](../images/image-values.md#put-a-material-on-a-box-shadow) has both of them, and explains each line. The card in
these pictures is `250px` wide and `150px` tall, with `border: 1px solid #8fefff` and `background: #22262d`.

**CSS can change the material's [properties](../images/image-values.md#change-a-material-from-css)** after its name:

<p><img src="../../../../images/css/reference/images/image-values/material-shadow-values.webp" alt="A clip of four cards wrapped in crackling light. The first is cyan and magenta. The second is gold and red. The third is yellow-green and green. The fourth is cyan and magenta and moves three times as fast" width="469"></p>

```css
.card {
    box-shadow: 0 0 18px 10px material(mymod:aura, _Inner #ffe14a, _Outer #ff3a1f);
}
```

**A transition blends the properties, and the lengths too.** As the pointer reaches these cards, the colours of one turn
to fire, and the glow of the other grows:

<p><img src="../../../../images/css/reference/images/image-values/material-shadow-change.webp" alt="A clip of two cards. As the pointer reaches the first, its cyan and magenta light turns gold and red. As it reaches the second, a thin rim of light grows into a wide aura. Both turn back when the pointer leaves" width="469"></p>

```css
.colours {
    box-shadow: 0 0 18px 10px material(mymod:aura);
    transition: box-shadow 0.8s;
}

.colours:hover {
    box-shadow: 0 0 18px 10px material(mymod:aura, _Inner #ffe14a, _Outer #ff3a1f);
}

.grows {
    box-shadow: 0 0 6px 2px material(mymod:aura);
    transition: box-shadow 0.8s;
}

.grows:hover {
    box-shadow: 0 0 18px 10px material(mymod:aura);
}
```

- **Don't write a colour as well as a material.** CrystalGUI skips the whole declaration.
- **A shadow whose material hasn't loaded isn't drawn.**
- **To grow a material's shadow from nothing,** start from the same material with `0 0 0 0` as its lengths, not from
  `none`.
- **A shadow can change from one material to a different one.** The old one fades out as the new one fades in, over the
  transition's time, as the last clip in [Put a material on a box
  shadow](../images/image-values.md#put-a-material-on-a-box-shadow) shows. The same material with other values blends,
  as above.

---

### How box shadows behave and change

- **A shadow takes up no space,** and players can't point at or click it outside the element.
- **It's drawn with its element,** so an element drawn later, such as the next one in a row, can cover it.
- **A container's [overflow](../layout/scrolling-and-resizing.md#overflow) can cut it off.** The element's own `overflow`
  doesn't.
- **[opacity](../images/filters.md#opacity) and [filter](../images/filters.md#filter) change the shadow too.**

**How it combines:** a shadow outside the element is drawn behind it, and an `inset` one over its background and under its text.

**Default:** `none` · **Inherited:** no · **Animates:** yes. The lengths and colours change smoothly. A shadow that
appears from `none` grows and fades in. If a shadow changes between outside and `inset`, the whole value switches
halfway through. A material that changes into another material or a colour switches halfway too.

**Used in:** no guides at the moment

In this clip, each label is the CSS for while the pointer is over the card. Before it gets there, the first card has
`box-shadow: 0 2px 4px black`, the second has `none`, and the third has `box-shadow: 0 8px 12px black`. The first two
change smoothly. The third goes from outside to inside, so it switches halfway:

<p><img src="../../../../images/css/reference/borders/box-shadow/box-shadow-change.webp" alt="A clip of the pointer moving onto three cards, then away. The first card's small shadow grows into a long soft one. A gold glow fades in round the second. The third card's shadow below suddenly moves inside its top edge halfway through" width="724"></p>

<details>
<summary>The rest of the CSS in this clip</summary>

All three cards have this CSS:

```css
.card {
    width: 140px;
    height: 80px;
    align-items: center;
    justify-content: center;
    color: #f4e9d8;
    background: #5c4526;
    transition: box-shadow 0.8s;
}
```

</details>
