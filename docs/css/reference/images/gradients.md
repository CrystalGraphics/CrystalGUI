---
title: "Gradients: blend colours into each other"
description: Every gradient, where each one can go, and skies, charts, gems, letters and picture effects made with them.
sidebar_position: 9
kind: reference
---

# Gradients: blend colours into each other

<!-- remake: python tools/studio/studio.py take css/reference/images/gradients -->

A **gradient** is a picture CrystalGUI draws for you: colours that blend smoothly from one into the next. You write the
colours and the way they run, and it fits any size of element, with no picture file.

There are six, and each runs its colours a different way. These all use gold, tomato and navy. The last one follows the
shape of a word's letters:

<p><img src="../../../../images/css/reference/images/gradients/overview.webp" alt="Six cards. linear-gradient runs from gold at the top to navy at the bottom. radial-gradient spreads from a gold centre. conic-gradient goes round the middle like a clock. reflected-gradient is gold along the middle and navy at the top and bottom. diamond-gradient spreads from the middle in a diamond. distance-gradient colours the letters of Wolves from their edges inwards" width="703"></p>

| Gradient | How its colours run |
|---|---|
| [linear-gradient()](#linear-gradient) | in a straight line |
| [radial-gradient()](#radial-gradient) | from a point outwards, in circles or ovals |
| [conic-gradient()](#conic-gradient) | around a point, like the hands of a clock |
| [reflected-gradient()](#reflected-gradient) | from a middle line outwards, the same both ways |
| [diamond-gradient()](#diamond-gradient) | from a point outwards, in diamonds |
| [distance-gradient()](#distance-gradient) | from the edge of a shape, such as a letter or a picture |

`reflected-gradient()`, `diamond-gradient()` and `distance-gradient()` are CrystalGUI's own. Photoshop has the same
three, as *Reflected*, *Diamond* and *Shape Burst*.

A gradient is an **image**, so it goes where a picture would:

| Where | What it paints |
|---|---|
| [background-image](backgrounds.md#background-image) | behind an element's contents |
| [overlay](overlays.md#overlay) | in front of them |
| [outline](../borders/outlines.md#outline) | over the element, as its outline's picture |
| [mask](masks-and-clipping.md#mask) | how see-through each part of the element is |
| [fill-image](../text/effects.md#fill-image) | the inside of letters |
| [stroke-image](../text/effects.md#stroke-image) | the outline round letters or a picture |
| [text-shadow](../text/effects.md#text-shadow) and [picture-shadow](effects.md#picture-shadow) | a glow or shadow |

---

## Skies and light

Gradients written with commas between them stack on one element, the first in front. That's enough to paint a whole
scene: a round [radial-gradient()](#radial-gradient) makes a sun, a moon or a glow, a
[conic-gradient()](#conic-gradient) makes beams of light, and a [linear-gradient()](#linear-gradient) makes the sky,
the sea or the ground behind them. Every card here is one element:

<p><img src="../../../../images/css/reference/images/gradients/skies.webp" alt="Nine scenes, each drawn on one element with gradients: a sunset, a moonlit night, a synthwave sun with stripes across it, an aurora, a pink and violet nebula, a blue planet with a halo, a spotlight on a floor, light beams under the sea, and a rainbow over grass" width="880"></p>

Two things do most of the work. A colour that fades to the same colour fully see-through, such as `#3dffb0cc` to
`#3dffb000`, is a soft light that lets the layers behind it show. [Two positions](#colour-stops) on a colour make a
sharp edge, as on the sun, the ground and the stripes.

<details>
<summary>The CSS for these cards</summary>

```css
/* Sunset */
.sunset {
    width: 200px;
    height: 130px;
    border-radius: 10px;
    background-image:
        radial-gradient(circle at 50% 76%, #fff6c2 0% 8%, #ffd24a 8% 11%, #ff8a3d80 20%, transparent 45%),
        linear-gradient(to bottom, #1b1f4a, #7a3b8f 45%, #ff7a59 76%, #ffd27f);
}

/* Moonlight */
.moonlight {
    width: 200px;
    height: 130px;
    border-radius: 10px;
    background-image:
        radial-gradient(65% 34% at 22% 104%, #010208 0% 98%, #01020800),
        radial-gradient(80% 26% at 84% 105%, #060a1c 0% 98%, #060a1c00),
        radial-gradient(circle at 72% 30%, #fdfbe8 0% 9%, #fdfbe840 12%, transparent 36%),
        linear-gradient(to bottom, #03061c, #14245c 55%, #3d5a9e);
}

/* Synthwave sun */
.synthwave {
    width: 200px;
    height: 130px;
    border-radius: 10px;
    background-image:
        linear-gradient(to bottom, transparent 0% 58%, #2a0a52 58% 61%, transparent 61% 66%, #2a0a52 66% 71%,
            #120024 71%),
        radial-gradient(circle at 50% 55%, #ffe45c, #ff7a2f 22%, #ff2d95 34%, #ff2d9500 35%),
        linear-gradient(to bottom, #0d0221, #2a0a52 45%, #ff2d95);
}

/* Aurora */
.aurora {
    width: 200px;
    height: 130px;
    border-radius: 10px;
    background-image:
        linear-gradient(to bottom, #020818 0% 6%, #02081800 38% 55%, #020818 82%),
        linear-gradient(104deg, transparent 12%, #3dffb0dd 24%, #3dffb022 33%, #3dffb0aa 39%, transparent 48%,
            #39c6ffcc 58%, transparent 66%, #b45cffcc 76%, transparent 88%),
        linear-gradient(to bottom, #05122a, #0d3040);
}

/* Nebula */
.nebula {
    width: 200px;
    height: 130px;
    border-radius: 10px;
    background-image:
        radial-gradient(circle at 46% 50%, #ffffff 0% 2%, #ffd0f080 8%, transparent 22%),
        radial-gradient(70% 45% at 40% 55%, #ff3d9acc, #ff3d9a00),
        radial-gradient(50% 70% at 66% 42%, #5a3dffcc, #5a3dff00),
        radial-gradient(40% 40% at 22% 25%, #1fd8d080, #1fd8d000),
        linear-gradient(135deg, #070314, #140a2e);
}

/* Planet */
.planet {
    width: 200px;
    height: 130px;
    border-radius: 10px;
    background-image:
        radial-gradient(circle 24px at 43% 40%, #e8fbffcc, #e8fbff00),
        radial-gradient(circle 46px, #4fb4f0, #2570c0 45%, #123a7a 75%, #071433 99%, transparent),
        radial-gradient(circle 64px, #5ab8ffaa 70%, #5ab8ff00),
        linear-gradient(135deg, #050510, #111133);
}

/* Spotlight */
.spotlight {
    width: 200px;
    height: 130px;
    border-radius: 10px;
    background-image:
        radial-gradient(34% 11% at 50% 84%, #fff2b0, #fff2b080 60%, #fff2b000),
        conic-gradient(from 150deg at 50% 0%, transparent, #fff2b066 6%, #fff2b066 11%, transparent 17%),
        linear-gradient(to bottom, #15161c 0% 70%, #2a2420 70%);
}

/* Deep sea */
.deep-sea {
    width: 200px;
    height: 130px;
    border-radius: 10px;
    background-image:
        conic-gradient(from 140deg at 40% 0%, transparent, #bff6ff55 3%, transparent 6%, #bff6ff40 9%,
            transparent 12%, #bff6ff33 15%, transparent 18%),
        linear-gradient(to bottom, #36c8d8, #0b5f8a 40%, #042443 75%, #010a18);
}

/* Rainbow */
.rainbow {
    width: 200px;
    height: 130px;
    border-radius: 10px;
    background-image:
        linear-gradient(to top, #2f7d3a 0% 18%, transparent 18%),
        radial-gradient(circle 120px at 50% 100%, transparent 0% 58%, #8a4fff 61%, #3d7bff 65%, #3ddc5a 69%,
            #ffe93d 73%, #ff9a2f 77%, #ff3d3d 81%, transparent 85%),
        linear-gradient(to bottom, #4a9be8, #c4e8ff);
}
```

</details>

---

## Wheels, charts and surfaces

A [conic-gradient()](#conic-gradient) goes round a point, so on a round element it makes wheels, charts and dials.
[Two positions](#colour-stops) cut it into slices, and a `radial-gradient()` in front adds rings or a soft middle.
[reflected-gradient()](#reflected-gradient) catches the light along one line, as metal does, and
[diamond-gradient()](#diamond-gradient) makes gems and glints:

<p><img src="../../../../images/css/reference/images/gradients/shapes.webp" alt="Nine cards: a colour wheel, a four-slice pie chart, a ring showing progress, a green radar sweep with two circles, an orange and yellow starburst, a shiny disc, a gold bar, a pink diamond-shaped gem, and a sparkle on violet" width="880"></p>

<details>
<summary>The CSS for these cards</summary>

The radar, the progress ring and the disc use `closest-side`, so that `100%` is the edge of the circle. A [mask](masks-and-clipping.md#mask) cuts the holes in the ring and the disc, and the shape of the gem.

```css
/* Colour wheel */
.wheel {
    width: 118px;
    height: 118px;
    border-radius: 50%;
    background-image:
        radial-gradient(circle, white 0%, #ffffff00 70%),
        conic-gradient(red, yellow, lime, aqua, blue, magenta, red);
}

/* Pie chart */
.pie {
    width: 118px;
    height: 118px;
    border-radius: 50%;
    background-image: conic-gradient(#ffb300 0% 45%, #ff5a7a 45% 70%, #4fd8ff 70% 88%, #8a5cff 88%);
}

/* Progress ring */
.progress {
    width: 118px;
    height: 118px;
    border-radius: 50%;
    background-image:
        conic-gradient(#35e0a1, #4fd8ff 72%, #3a4150 72%);
    mask: radial-gradient(circle closest-side, transparent 0% 68%, black 70%);
}

/* Radar sweep */
.radar {
    width: 118px;
    height: 118px;
    border-radius: 50%;
    background-image:
        radial-gradient(circle closest-side, transparent 0% 31%, #3dff7a80 32% 34%, transparent 35% 64%,
            #3dff7a80 65% 67%, transparent 68%),
        conic-gradient(from 40deg, #03200c, #03200c 55%, #1a8f45 88%, #8dffb0);
}

/* Starburst */
.starburst {
    width: 200px;
    height: 130px;
    border-radius: 10px;
    background-image:
        radial-gradient(circle, #fff6c2 0% 8%, #fff6c200 45%),
        conic-gradient(#ff7a1a 0% 5%, #ffc22e 5% 10%, #ff7a1a 10% 15%, #ffc22e 15% 20%, #ff7a1a 20% 25%,
            #ffc22e 25% 30%, #ff7a1a 30% 35%, #ffc22e 35% 40%, #ff7a1a 40% 45%, #ffc22e 45% 50%,
            #ff7a1a 50% 55%, #ffc22e 55% 60%, #ff7a1a 60% 65%, #ffc22e 65% 70%, #ff7a1a 70% 75%,
            #ffc22e 75% 80%, #ff7a1a 80% 85%, #ffc22e 85% 90%, #ff7a1a 90% 95%, #ffc22e 95%);
}

/* Shiny disc */
.disc {
    width: 118px;
    height: 118px;
    border-radius: 50%;
    background-image:
        radial-gradient(circle closest-side, #cfd6e0 0% 28%, transparent 29%),
        conic-gradient(#8d96a6, #ffffff 8%, #ff9ad5 14%, #8d96a6 25%, #9affe0 38%, #8d96a6 50%, #ffffff 58%,
            #ffe28a 64%, #8d96a6 75%, #9ab8ff 88%, #8d96a6);
    mask: radial-gradient(circle closest-side, transparent 0% 14%, black 15%);
}

/* Gold bar */
.gold-bar {
    width: 200px;
    height: 70px;
    border-radius: 10px;
    background-image: reflected-gradient(to bottom, #fffbe0, #ffd54a 30%, #b87d0e 70%, #5a3a05);
}

/* Cut gem */
.gem {
    width: 130px;
    height: 130px;
    background-image:
        diamond-gradient(#ffffffee, #ffd0ec99 46%, #ffffff00 46%),
        conic-gradient(#ffb3de 0% 12.5%, #ff6ec0 12.5% 25%, #c4146f 25% 37.5%, #8f0f58 37.5% 50%,
            #6a0a40 50% 62.5%, #a81060 62.5% 75%, #f03d9c 75% 87.5%, #ffd6ee 87.5%);
    mask: diamond-gradient(black 0% 99%, transparent 99%);
}

/* Sparkle */
.sparkle {
    width: 200px;
    height: 130px;
    border-radius: 10px;
    background-image:
        diamond-gradient(at 50% 50%, #ffffff 0% 4%, #fff2a800 30%),
        reflected-gradient(to right, #fff2a8, #fff2a800 5%),
        reflected-gradient(to bottom, #fff2a8, #fff2a800 5%),
        radial-gradient(circle, #5a4a9e, #120d2a 70%);
}
```

</details>

---

## Letters

Gradients can go inside letters, round them as an outline, or behind them as a glow. The cards in a picture have the same word, and each
label is the CSS that's different in it. [Text gradients](../text/gradients.md) has many more, with finished titles to
copy.

**Inside the letters** is [fill-image](../text/effects.md#fill-image). Colours close in hue look like fire, a whole
spread of hues makes a rainbow, and [two positions](#colour-stops) make stripes:

<p><img src="../../../../images/css/reference/images/gradients/letters-fills.webp" alt="The word Quest three times, each with a different gradient inside its letters: fire from pale yellow to red, a rainbow from left to right, and diagonal pink and white stripes" width="880"></p>

**Round the letters** is [stroke-image](../text/effects.md#stroke-image), on an outline with a
[stroke-width](../text/effects.md#stroke-width). A `linear-gradient()` runs down the whole word, a `conic-gradient()`
goes round its middle, and a `reflected-gradient()` puts a bright line along it:

<p><img src="../../../../images/css/reference/images/gradients/letters-outlines.webp" alt="The dark word Quest three times with a thick outline. The first outline goes from gold to tomato. The second has rainbow colours going round the middle of the word. The third is white along the middle and blue at the top and bottom" width="880"></p>

**Behind the letters** is [text-shadow](../text/effects.md#text-shadow). With a
[distance-gradient()](#distance-gradient), its colours run outwards from the edge of every letter. The first word has a
glow that fades away. The other two have a distance gradient inside the letters too, running inwards. Outside, theirs run
from white-hot to a dark shade, with a wide, soft glow behind everything. One is molten, and the other is electric blue:

<p><img src="../../../../images/css/reference/images/gradients/letters-glows.webp" alt="The word Burn three times. The first is white with a glow from yellow to orange to red. The second looks molten: bands of dark red, orange and yellow inside the letters, and bands from white through yellow, orange and pink to purple outside them. The third is the same in blues: navy to cyan inside the letters, white through cyan and blue to navy outside them, and a wide blue glow" width="880"></p>

<details>
<summary>The rest of the CSS in these pictures</summary>

Every word starts from this rule:

```css
.title {
    font-size: 64px;
    font-weight: bold;
}
```

The outlined words are also dark, with an outline:

```css
.title {
    color: #14161b;
    stroke-width: 5px;
    stroke-align: outset;
}
```

The words with glows are bigger, and the first of them is white:

```css
.title {
    font-size: 80px;
    color: #ffffff;
}
```

</details>

---

## Pictures

On a picture, gradients follow the picture's own shape, not the element round it. They go in
[stroke-image](../text/effects.md#stroke-image), an outline round the shape, and in
[picture-shadow](effects.md#picture-shadow), a glow or shadow behind it. Each card's label is the CSS that's
different in it.

**Round Nyan Cat:** a [distance-gradient()](#distance-gradient) aura that changes colour as it spreads, a
`conic-gradient()` outline, and a `distance-gradient()` with see-through gaps, which makes rings that fade:

<p><img src="../../../../images/css/reference/images/gradients/pictures-cat.webp" alt="A clip of three flying nyan cats. The first has an aura from white through yellow, orange and pink to violet. The second has a rainbow outline going round it. The third has three cyan rings that follow its shape, each fainter than the one inside it" width="880"></p>

**Round a star:** a molten distance gradient over a soft glow, an outline whose colours run from its inner edge to its
outer one, and a `distance-gradient()` of every hue, which makes a rainbow halo:

<p><img src="../../../../images/css/reference/images/gradients/pictures-star.webp" alt="Three turning stars. The first has a glow from white through yellow, orange and red to purple. The second has an outline from white through cyan to blue with a blue glow. The third has a rainbow halo that follows its points" width="880"></p>

**On a photo:** a green aura round its see-through shape, a gradient blended over the photo itself with
[fill-image](../text/effects.md#fill-image) and [fill-blend-mode](../text/effects.md#fill-blend-mode), and a cyan and
magenta light from the two sides:

<p><img src="../../../../images/css/reference/images/gradients/pictures-mario.webp" alt="Mario three times. The first has a green aura round him. The second is tinted pink at the top left, gold in the middle and cyan at the bottom right. The third is lit cyan from the left and magenta from the right" width="880"></p>

<details>
<summary>The rest of the CSS in these pictures</summary>

Each card is one of these rules, plus the CSS on its label.

Nyan Cat:

```css
.card {
    width: 150px;
    height: 90px;
    overlay: url("mymod:textures/gui/nyan-cat.webp");
    overlay-size: contain;
    image-rendering: pixelated;
}
```

The star:

```css
.card {
    width: 150px;
    height: 90px;
    overlay: url("mymod:textures/gui/star.webp");
    overlay-size: contain;
}
```

The photo:

```css
.card {
    width: 120px;
    height: 120px;
    overlay: url("mymod:textures/gui/mario.png");
    overlay-size: contain;
}
```

</details>

---

## Colour stops

The colours in a gradient are its **colour stops**. Every gradient takes them the same way: with commas between them,
each with a position along the gradient if you want one. One colour on its own fills the whole gradient. The pictures on the rest of this page use this
card:

```css
.card {
    width: 140px;
    height: 90px;
    border-radius: 8px;
}
```

**Two positions on one colour make a band of it.** `gold 0% 33%` is plain gold from the start to a third of the way.
Bands that touch make sharp stripes, and gaps between them blend:

<p><img src="../../../../images/css/reference/images/gradients/stops-bands.webp" alt="Three cards. The first has three sharp stripes, gold, tomato and navy. The second has a band of gold and a band of navy with a soft blend between. The third has sharp gold and navy rings" width="880"></p>

**A position can be in pixels.** A percentage stretches with the element, but `10px` stays `10px` on any size, which is
what you want for stripes:

<p><img src="../../../../images/css/reference/images/gradients/pixel-stops.webp" alt="Four cards: slanted gold and brown stripes; a solid gold strip 40 pixels wide on a brown card; gold and brown rings; and thin gold lines like ruled paper" width="671"></p>

```css
.warning {
    background: repeating-linear-gradient(45deg, #e2b34a 0 10px, #2b2118 10px 20px);
}
```

**It can be both, with [calc()](../values/units.md#sums-calc-min-max-and-clamp).** `calc(100% - 20px)` is `20px` before the end, however wide the element is. So this is gold, with a red strip
`20px` wide at its right edge, on a narrow card and on a wide one:

<p><img src="../../../../images/css/reference/images/gradients/calc-stops.webp" alt="Two gold cards, one narrow and one wide. Both have a red strip of the same width at their right edge" width="700"></p>

```css
.card {
    background: linear-gradient(to right, gold calc(100% - 20px), #c0392b calc(100% - 20px));
}
```

You can't use `em` here.

Pixels work in linear and radial gradients. A conic gradient goes round, so it takes percentages and angles.

**A position on its own, between two colours, moves the middle of their blend.** It's called a **hint**. Without one,
the two colours are half mixed halfway between them. `gold, 20%, navy` is half mixed at `20%` instead, so the card is
mostly navy, and `80%` leaves it mostly gold:

<p><img src="../../../../images/css/reference/images/gradients/stops-hint.webp" alt="Three cards blending gold on the left into navy on the right. In the first the blend is even. With the hint at 20% the card is mostly navy, and at 80% mostly gold" width="880"></p>

```css
.card {
    background-image: linear-gradient(to right, gold, 20%, navy);
}
```

**`in` and a colour space choose how the colours between two stops are worked out.** Write it with the direction or the
shape, or on its own before the first colour. Blue to yellow goes through grey as usual, through a clearer blue-green
with `in oklab`, and round through purple, pink and orange with `in oklch longer hue`:

<p><img src="../../../../images/css/reference/images/gradients/stops-space.webp" alt="Three cards from blue to yellow. The first is grey in the middle, the second goes through light blue-green, and the third goes through purple, pink and orange" width="880"></p>

```css
.card {
    background-image: linear-gradient(to right in oklab, blue, yellow);
}
```

The spaces are the ones [color-mix()](../values/colours.md#mix-two-colours) takes, with its
`shorter hue`, `longer hue`, `increasing hue` and `decreasing hue` for `hsl`, `hwb`, `lch` and `oklch`.

Two gradients with a hint or a colour space [change](#how-gradients-change) by fading one into the other, not by
sliding.

[linear-gradient()](#linear-gradient) below has every rule about positions, and they apply to the other gradients too.

---

## linear-gradient()

Blends colours into each other in a straight line. Write these parts inside the brackets, **with commas between them**:

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Direction** (optional) | says which way the gradient goes | it goes from top to bottom | `linear-gradient(to right, gold, tomato)` |
| **Colours** | one or more colours, in order. You can add a percentage after each one, to say how far along the gradient it goes | the first is at `0%` and the last is at `100%`. Any others are spread evenly between the colours beside them | `linear-gradient(gold 20%, tomato 80%)` |

**The direction** can be one of these:

| Direction | What it does | Try |
|---|---|---|
| `to top`, `to right`, `to bottom`, `to left` | goes straight to that side | `linear-gradient(to left, gold, tomato)` |
| `to top left`, `to top right`, `to bottom left`, `to bottom right` | goes to that corner. The other two corners are both exactly halfway along | `linear-gradient(to top right, gold, tomato)` |
| An angle | `0deg` goes up, and `90deg` goes right. A bigger angle turns it further clockwise, so `180deg` goes down. A negative angle turns it anticlockwise | `linear-gradient(45deg, gold, tomato)` |

- **Always give the angle a unit**, unless it's `0`. Without one, CrystalGUI thinks that the angle is a colour.
- **If you give a percentage,** the first colour fills everything before its percentage, and the last colour fills
  everything after its one. So `gold 20%, tomato 80%` starts with a strip of plain gold, and ends with a strip of plain
  orange-red.
- **To get a sharp line instead of a blend, give two colours the same percentage.**
  `linear-gradient(to right, gold 50%, tomato 50%)` is gold on the left half and orange-red on the right half.
- **A colour's position is a percentage, a number of `px`, or a `calc()` of both.** [Colour stops](#colour-stops) shows each one. If it's lower than
  the one before it, CrystalGUI uses the earlier colour's position instead. Anything below `0%` counts as `0%`, and anything above `100%` counts as `100%`.
- **A colour that fades out can be `transparent`.** You can't use `currentcolor`.

### A direction says where the gradient ends

Each gradient starts gold and ends orange-red:

<p><img src="../../../../images/css/reference/images/gradients/linear-gradient-direction.webp" alt="Eight cards that go from gold to orange-red: to the top, right, bottom and left sides, then to the top right, bottom right, bottom left and top left corners" width="880"></p>

### A bigger angle turns the gradient clockwise

`0deg` goes up, and `90deg` goes right. `45deg` is halfway between them, and `-45deg` turns the other way. Each of these
gradients starts gold and ends dark blue:

<p><img src="../../../../images/css/reference/images/gradients/linear-gradient-angle.webp" alt="Four cards that go from gold to dark blue. With 0deg, it goes up. With 45deg, it goes up and to the right. With 90deg, it goes right. With -45deg, it goes up and to the left" width="592"></p>

### Colours can have positions, sharp lines and see-through parts

The first gradient has three colours. The second has plain gold up to 20%, and plain orange-red from 80%. In the third,
both colours are at 50%, so there's a sharp line between them. The last one fades out, so you can see the bridge on its
right side:

<p><img src="../../../../images/css/reference/images/gradients/linear-gradient-colours.webp" alt="Four cards. The first goes from gold to orange-red, then dark blue. The second has plain strips of gold and orange-red at its sides, and blends between them. The third is gold on its left half and orange-red on its right half, with a sharp line between them. The last is gold on the left, and fades out until you can see the bridge on the right" width="592"></p>

---

## radial-gradient()

Blends colours into each other from a point outwards, like the light around a torch. You can change its shape, its size
and where it starts. **Put spaces between those parts, then a comma before the colours:**

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Shape** (optional) | `circle` goes the same distance in every direction. `ellipse` is an oval | it's an `ellipse`. If the size is one length, it's a `circle` | `radial-gradient(circle, gold, tomato)` |
| **Size** (optional) | says how far it is from the starting point to `100%` | it's `farthest-corner` | `radial-gradient(closest-side, gold, tomato)` |
| **Position** (optional) | `at`, then the starting point. Put this after the shape and size | it starts in the middle | `radial-gradient(circle at top left, gold, tomato)` |
| **Colours** | the same as in [linear-gradient()](#linear-gradient). The first colour is at the starting point | the same as in `linear-gradient()` | `radial-gradient(gold 30%, tomato)` |

**The size** can be one of these:

| Size | How far it goes | Try |
|---|---|---|
| `closest-side` | a circle reaches the nearest side. An oval reaches the nearer of the left and right sides, and the nearer of the top and bottom ones | `radial-gradient(closest-side, gold, tomato)` |
| `farthest-side` | a circle reaches the furthest side. An oval reaches the further of the left and right sides, and the further of the top and bottom ones | `radial-gradient(farthest-side, gold, tomato)` |
| `closest-corner` | it reaches the nearest corner | `radial-gradient(closest-corner at 20% 20%, gold, tomato)` |
| `farthest-corner` | it reaches the furthest corner | `radial-gradient(farthest-corner at 20% 20%, gold, tomato)` |
| One length | makes a circle that goes that far in every direction. You can't use a percentage | `radial-gradient(40px, gold, tomato)` |
| Two lengths or percentages | makes an oval. The first is how far it goes left and right. The second is how far it goes up and down. A percentage uses the element's own width for the first, and its own height for the second | `radial-gradient(60px 25%, gold, tomato)` |

**The position** has one or two parts after `at`:

| Position | Where the gradient starts | Try |
|---|---|---|
| `left`, `center`, `right` | at that point across the element | `radial-gradient(at left, gold, tomato)` |
| `top`, `center`, `bottom` | at that point down the element | `radial-gradient(at right top, gold, tomato)` |
| A length or percentage | that far from the left, then that far from the top | `radial-gradient(at 30% 40px, gold, tomato)` |

- **With one part,** `top` and `bottom` set how far down the starting point is. Any other value sets how far across it
  is. The direction you leave out is in the middle.
- **Lengths use `px`, but not `em`.** Lengths and percentages can't be negative.

### A shape, and colours with positions

The first gradient has no shape, so it's an oval. The second is a circle. The last two have positions after their
colours. In the last one, both colours are at 50%, so there's a sharp line between them:

<p><img src="../../../../images/css/reference/images/gradients/radial-gradient-shape.webp" alt="Four cards that are gold in the middle and dark blue around it. The first is an oval blend, and the second is a circle. The third has a bigger area of plain gold in the middle. The last is a gold oval with a sharp edge, on dark blue" width="592"></p>

### The size says how far the gradient goes

Each gradient starts at the same point, above and to the left of the middle. The first four are circles, and the next
two are ovals. The last two have one length, then a length and a percentage:

<p><img src="../../../../images/css/reference/images/gradients/radial-gradient-size.webp" alt="Eight cards with gold that blends into dark blue from a point above and to the left of the middle. The first four are circles, and the gold spreads further or less far, depending on which side or corner they reach. The next two are ovals. The last two are a small circle, and a wide, flat oval" width="880"></p>

### The position says where the gradient starts

Each gradient is gold where it starts:

<p><img src="../../../../images/css/reference/images/gradients/radial-gradient-position.webp" alt="Four cards with a gold circle that blends into dark blue. The first starts at the middle of the left side, and the second at the middle of the bottom. The third starts in the top right corner. The last starts above and to the left of the middle" width="592"></p>

---

## conic-gradient()

Blends colours into each other around a point, like the hands of a clock. You can change where it starts and the point
it goes around. **Put a space between those two parts, then a comma before the colours:**

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Start** (optional) | `from`, then an angle: where the first colour is. `0deg` is straight up, and a bigger angle turns it further clockwise | it starts straight up | `conic-gradient(from 90deg, gold, tomato)` |
| **Position** (optional) | `at`, then the point it goes around, as in [radial-gradient()](#radial-gradient). Put this after the start | it goes around the middle | `conic-gradient(at 25% 25%, gold, tomato)` |
| **Colours** | one or more colours, in order, going clockwise. You can add a percentage or an angle after each one, to say how far around it goes. `25%` is a quarter of the way around, the same as `90deg` | the first is at `0%`, and the last is at `100%`, all the way around. Any others are spread evenly between the colours beside them | `conic-gradient(gold, tomato 90deg, navy)` |

- **The last colour meets the first one with a sharp line.** To blend all the way around instead, end with the first
  colour again, as in `conic-gradient(gold, tomato, navy, gold)`.
- **To get sharp lines, like a pie chart, give two colours the same position.**
  `conic-gradient(gold 25%, #2b2118 25%)` is a gold quarter, and the rest is dark brown.
- **A colour's position can be a percentage or an angle, but not `px`.** Give an angle a unit, unless it's `0`. If a
  position is lower than the one before it, CrystalGUI uses the earlier colour's position instead. Anything below `0%`
  counts as `0%`, and anything above `100%` counts as `100%`.

### The start and the position turn it and move it

Each gradient goes around from gold to orange-red, then dark blue, and back to gold:

<p><img src="../../../../images/css/reference/images/gradients/conic-gradient-start.webp" alt="Four cards with colours that go around a point, from gold to orange-red, dark blue and back to gold. In the first, gold is straight up from the middle. In the second, it's to the right. In the third and fourth, the point is near the top left corner, and gold is straight up from it, then to the right of it" width="592"></p>

### Colours can have positions and sharp lines

The first gradient only has two colours, so there's a sharp line where dark blue meets gold. The second goes back to
gold, so there isn't one. The last two have sharp lines between all their colours:

<p><img src="../../../../images/css/reference/images/gradients/conic-gradient-colours.webp" alt="Four cards with colours that go around the middle. The first goes from gold to dark blue, with a sharp line straight up from the middle. The second goes from gold to dark blue and back, with no sharp line. The third is a gold quarter at the top right, and the rest is dark brown. The last has a gold quarter, then an orange-red quarter, then dark blue for the other half" width="592"></p>

---

## reflected-gradient()

A [linear-gradient()](#linear-gradient) folded along its middle. The first colour is on the middle line, and the others
spread both ways from it, ending at both edges. CrystalGUI's own.

It takes the same parts as `linear-gradient()`: a direction if you want one, then the colours. The direction says which
way the colours spread from the middle line.

<p><img src="../../../../images/css/reference/images/gradients/reflected.webp" alt="Four cards. With only colours, gold runs across the middle and navy is at the top and bottom. With to right, the gold line stands upright in the middle. With 45deg, it is slanted. With two colours at 30%, there is a sharp gold stripe across the middle" width="592"></p>

```css
.card {
    background-image: reflected-gradient(to right, gold, navy);
}
```

---

## diamond-gradient()

Blends colours from a point outwards, in diamonds. CrystalGUI's own.

It takes a position if you want one, written as in [radial-gradient()](#radial-gradient), then the colours. Without
one, the diamond is in the middle. Its points reach half the element's width to each side, and half its height up and
down.

<p><img src="../../../../images/css/reference/images/gradients/diamond.webp" alt="Four cards. A gold diamond fading to navy from the middle. The same from a point near the top left. The same from the middle of the left side. Sharp gold and navy diamonds one inside another" width="592"></p>

```css
.card {
    background-image: diamond-gradient(at 25% 30%, gold, navy);
}
```

---

## distance-gradient()

Colours that run from the **edge of a shape**. Every point takes its colour from how far it is from the nearest edge, so
the colours follow the shape round every corner and curve, like the height lines round a hill on a map. The shape is a
letter or a picture's see-through outline, not the element's rectangle. CrystalGUI's own, like Photoshop's *Shape Burst*.

It takes only [colour stops](#colour-stops), with `0%` at one edge and `100%` some distance away from it:

```css
.title {
    text-shadow: 0 0 0 12px distance-gradient(gold, tomato, navy);
}
```

A direction written first, such as `to right`, is accepted and does nothing.

---

### Where 0% and 100% are

The property you write it in decides which way the colours run, and how far:

| Where you write it | `0%` is | `100%` is | The colours run |
|---|---|---|---|
| [fill-image](../text/effects.md#fill-image) | the shape's edge | a set depth inside it | inwards |
| [stroke-image](../text/effects.md#stroke-image) | the outline's inner edge | its outer edge | across the outline |
| [text-shadow](../text/effects.md#text-shadow) | the letters' edge, or their outline's | `spread` plus `blur` away | outwards |
| [picture-shadow](effects.md#picture-shadow) | the picture's edge, or its outline's | `spread` plus `blur` away | outwards |
| either shadow, with `inset` | the shape's edge | `spread` plus `blur` inside it | inwards |

These four words have the same three colours, each a solid band, so you can see which way they run:

<p><img src="../../../../images/css/reference/images/gradients/distance.webp" alt="The letters Ag four times, with gold, tomato and blue bands. Inside the letters, gold is at the edges, then tomato, then blue in the middle. In an outline, gold is next to the letter and blue outside. In a glow, gold is next to the letter, then tomato, then blue. In an inner shadow, gold is at the edges, then tomato, then blue in the middle" width="904"></p>

The bands inside the first word have smaller percentages: `13%` and `26%`. The depth that `fill-image` measures is the
same for every part of a letter, and it's deeper than these strokes, so a colour near `100%` would never show. The inner
shadow uses `22%` and `44%` of its `9px`. Put your most important colours near `0%`.

---

### How far the colours reach

In a shadow, the percentages are of its `spread` plus its `blur`. Each of these has the same colours, and only the spread
changes, so every band grows with it:

<p><img src="../../../../images/css/reference/images/gradients/distance-reach.webp" alt="Three turning stars with gold, tomato and blue bands round them. The bands are thin with a spread of 6px, wider with 14px and widest with 24px" width="880"></p>

So to make a halo wider, change the shadow's numbers. The gradient doesn't need to change.

---

### Bands, rings and fades

[Two positions](#colour-stops) on a colour make a solid band, and bands that touch make sharp lines. A `transparent` band
is a gap you can see through, which turns bands into separate rings. A colour that ends see-through fades away:

<p><img src="../../../../images/css/reference/images/gradients/distance-bands.webp" alt="Three turning stars. The first has white and cyan bands that follow its shape. The second has three thin gold rings with gaps between them. The third has a pink glow that fades away" width="880"></p>

---

### Inside a shape

In `fill-image` the colours run inwards, which makes letters look rounded or hollow. A light colour part of the way in
reads as a shine on a curved surface, and bands make lines inside the letters. An `inset` shadow does the same over the
letters' own [color](../text/effects.md#color), and you choose its depth:

<p><img src="../../../../images/css/reference/images/gradients/distance-inside.webp" alt="The letters Ag three times. The first looks like rounded gold, with a pale shine along the middle of each stroke. The second has a red edge, a white line inside it and a dark middle. The third is dark with a cyan and blue glow inside its edges" width="880"></p>

---

### Across an outline

An outline's colours run from its inner edge to its outer one. [stroke-align](../text/effects.md#stroke-align) moves the
outline, and the colours move with it. Gold is always on the inner side:

<p><img src="../../../../images/css/reference/images/gradients/distance-outline.webp" alt="The letters Ag three times with a thick outline that goes from gold through tomato to blue. The first outline is outside the letters, the second is half over their edges, and the third is inside them. Gold is always on the inner side" width="880"></p>

---

### Making it grow

A [transition](../motion/transitions.md#transition) on a shadow's numbers grows its colours smoothly. As the pointer
reaches these cards, Nyan Cat's spread goes from `3px` to `26px`, and the word's from `2px` to `10px`:

<p><img src="../../../../images/css/reference/images/gradients/distance-grow.webp" alt="A clip of the pointer reaching Nyan Cat and the word Burn. A thin blue edge round each grows into a glow from white through cyan to dark blue, and shrinks again when the pointer leaves" width="592"></p>

```css
.card {
    width: 150px;
    height: 90px;
    overlay: url("mymod:textures/gui/nyan-cat.png");
    overlay-size: contain;
    image-rendering: pixelated;
    picture-shadow: 0 0 0 3px distance-gradient(white, #00e5ff 25%, #0048ff 60%, #00104a00);
    transition: picture-shadow 0.8s;
}

.card:hover {
    picture-shadow: 0 0 0 26px distance-gradient(white, #00e5ff 25%, #0048ff 60%, #00104a00);
}

.title {
    font-size: 80px;
    font-weight: bold;
    color: #ffffff;
    text-shadow: 0 0 0 2px distance-gradient(white, #00e5ff 25%, #0048ff 60%, #00104a00);
    transition: text-shadow 0.8s;
}

.title:hover {
    text-shadow: 0 0 0 10px distance-gradient(white, #00e5ff 25%, #0048ff 60%, #00104a00);
}
```

---

### Where it doesn't work yet

- **It needs a shape to follow.** In a [background-image](backgrounds.md#background-image) there isn't one, so at the
  moment it draws as a `linear-gradient()`.
- **On text, keep a shadow's spread, plus any outline's width, within about an eighth of the text's size,** such as
  `10px` on `80px` text. At the moment, a wider one is drawn in the first colour only.
- **On text, each letter draws its own glow,** so where two letters' glows meet, you can see a seam.

<details>
<summary>The rest of the CSS in these pictures</summary>

The words are white and bold:

```css
.title {
    font-size: 100px;
    font-weight: bold;
    color: #ffffff;
}
```

The stars are the same as in [Pictures](#pictures).

</details>

---

## Gradients on letters and pictures

On letters, and in a picture's outlines and shadows, there are two things to know:

- **A gradient can't go toward a corner, or use `px` for its size, centre or stops.** Use an angle or a side, and `%`.
  Otherwise the whole line is left out.
- **On letters, you choose what one gradient stretches across:** each letter, each line or all the text, with
  [fill-break](../text/effects.md#fill-break) and [stroke-break](../text/effects.md#stroke-break).

---

## How gradients change

With a [transition](../motion/transitions.md#transition), colours slide from one gradient to another when both are
the same function, with the same direction, size and position, and the same number of colours. Between any other two,
one fades into the other. As the pointer reaches these cards, the first
changes to another `linear-gradient()` and the second to a `radial-gradient()`:

<p><img src="../../../../images/css/reference/images/gradients/change.webp" alt="A clip of the pointer reaching two cards that run from gold to tomato. The first card slides to a gradient from navy to cyan. The second fades into a round gradient of navy and cyan. Each goes back when the pointer leaves" width="592"></p>

```css
.card {
    background-image: linear-gradient(gold, tomato);
    transition: background-image 1s;
}

.card:hover {
    background-image: linear-gradient(navy, aqua);
}
```

**Gradients on letters change the same way,** in [fill-image](../text/effects.md#fill-image),
[stroke-image](../text/effects.md#stroke-image), [text-shadow](../text/effects.md#text-shadow) and
[picture-shadow](effects.md#picture-shadow). Here the first word has a `linear-gradient()` inside its letters, and the
second a `distance-gradient()` round them:

<p><img src="../../../../images/css/reference/images/gradients/change-text.webp" alt="A clip of the pointer reaching the word Blaze twice. The gradient inside the first word slides from gold and tomato to cyan and blue. The glow round the second word slides the same way. Each goes back when the pointer leaves" width="592"></p>

```css
.inside {
    fill-image: linear-gradient(gold, tomato);
    transition: fill-image 1s;
}

.inside:hover {
    fill-image: linear-gradient(aqua, blue);
}

.around {
    text-shadow: 0 0 0 10px distance-gradient(gold, tomato, #ff634700);
    transition: text-shadow 1s;
}

.around:hover {
    text-shadow: 0 0 0 10px distance-gradient(aqua, blue, #0000ff00);
}
```

---

## Repeating gradients

`repeating-linear-gradient()`, `repeating-radial-gradient()` and `repeating-conic-gradient()` take the same values as
the gradients above, then draw the stretch from their first colour stop to their last over and over. Two stops at the
same place make a hard edge, which is how you draw stripes:

```css
.stripes {
    background: repeating-linear-gradient(45deg, gold 0%, gold 5%, navy 5%, navy 10%);
}

.rings {
    background: repeating-radial-gradient(circle, white 0%, teal 10%, white 20%);
}

.rays {
    background: repeating-conic-gradient(orange 0%, black 12.5%);
}
```

Nine things they make. The top row is stripes and the middle row rings. The bottom row is two kinds of rays, then a
tablecloth: two sets of see-through stripes laid over a plain colour:

<p><img src="../../../../images/css/reference/images/gradients/repeating.webp" alt="Nine cards. Gold and navy diagonal stripes, red and white upright stripes, and soft teal bands. Teal and white rings, a red and white target, and gold and purple ripples from a corner. Orange and black rays, a thin gold and red sunburst, and a red checked tablecloth pattern" width="724"></p>

- **The stops decide the size of one repeat.** In `.stripes`, the stripes repeat every `10%` of the gradient's line.
  Without a place for the last stop, it's `100%`, so there's nothing left to repeat.
- **A repeating radial gradient stops repeating at its ending shape,** and its last colour fills the rest. This only
  shows with a size such as `closest-side`, in the second card below:

  <p><img src="../../../../images/css/reference/images/gradients/repeating-ending.webp" alt="Two cards with teal and white rings. In the first, the rings reach every corner. In the second, with closest-side, they stop at the circle that touches the top and bottom, and the rest of the card is one colour" width="480"></p>

- **Text and pictures' effects don't repeat them** at the moment: there they look like the ordinary gradient.
