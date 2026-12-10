---
title: Text effects, part 2
description: Every value for making text look raised, glossy and lit, and for changing how its glows and shadows fade.
sidebar_position: 4
kind: reference
---

# Text effects, part 2

<!-- remake: python tools/studio/studio.py take css/reference/text/effects-2 -->

[Text effects](effects.md) fills letters with colours and puts outlines, glows and shadows round them. This page goes
further: it makes the letters themselves look **raised**, **glossy** and **lit**, and changes how their glows and shadows
fade. All six of these are the same word in the same font:

<p><img src="../../../../images/css/reference/text/effects-2/overview.webp" alt="The word Wolf six times: cut in gleaming gold, glossy red with a pink glow, blue with a gold outline, green with bright rings inside its strokes, white and embossed with a black shadow, and dark with a white outline and a blue neon glow" width="880"></p>

These effects follow each letter's own edges, as an outline does. [Picture effects, part 2](../images/effects-2.md) has
the same ones for pictures.

**If you've used Photoshop, these are the rest of its layer styles,** written as CSS:

| Photoshop | Here |
|---|---|
| Bevel & Emboss | [bevel](#bevel) |
| Satin | [satin](#satin) |
| Global Light | [light-angle](#light-angle) and [light-altitude](#light-altitude) |
| Contour | [contour()](#contour) on a shadow, [gloss and profile](#shade-the-slope-with-a-curve) on a bevel |
| Noise, Range and Jitter on a glow | [noise()](#noise), [range()](#range) and [jitter()](#jitter) |
| A glow's Technique set to Precise | [precise](#precise) |
| An inner glow's Source set to Center | [from-center](#from-center) |
| Layer Knocks Out Drop Shadow | [knockout](#knockout) |

---

## The word

Every picture below is the word *Wolf*. Its letters can start as one colour, as a gradient, or as a **material**, a
small program that makes them move. [fill-image](effects.md#fill-image) paints them, and the effects on this page work on
top of any of these:

<p><img src="../../../../images/css/reference/text/effects-2/source.webp" alt="A clip of the word Wolf nine times, filled with a sunset gradient, a rainbow, colours going round, a radial glow, brushed steel, a diamond of blue, flames, a storm with lightning, and a swirling aura" width="880"></p>

In every picture on this page, the label is the CSS that's different in that word. This is the white word's rule, and
the others only name another [color](effects.md#color):

```css
.title {
    font-size: 90px;
    font-weight: bold;
    color: #e8ecf4;
}
```

<details>
<summary>The rest of the CSS in these pictures</summary>

The nearly black word has this rule:

```css
.title {
    font-size: 90px;
    font-weight: bold;
    color: #1c2434;
}
```

</details>

---

## Raise letters with a bevel

A **bevel** gives each letter a sloped edge and lights it from one side, so the word looks carved, stamped or moulded.
[bevel](#bevel) can slope inside the letters or outside them, press them in, cut them into flat faces and ring them:

<p><img src="../../../../images/css/reference/text/effects-2/bevel-wall.webp" alt="Nine bevels on the word Wolf: rounded, cut into flat faces, pressed in, standing on a raised base, embossed, with a groove round each letter, with only its outline raised, cut to sharp ridges, and ringed" width="880"></p>

---

## Bevel gradients and materials

A fill and a bevel are separate, so the bevel shades whatever the letters are filled with, even while it moves. The
first two rows are gradients, and the rest are materials:

<p><img src="../../../../images/css/reference/text/effects-2/fills-wall.webp" alt="A clip of the word Wolf twelve times, bevelled: a chiselled sunset, an embossed rainbow, ridged turning colours, a gleaming radial gold, chiselled steel, a pillowed blue diamond, flames, a chiselled storm, an embossed aura with a cyan glow, a gleaming yellow and red aura, flowing colours, and chiselled flames with an orange glow" width="880"></p>

---

## Bevel the outline

A [bevel](#bevel) in the `stroke` style raises the letters' [outline](effects.md#stroke) and leaves their insides flat. The outline can be any
colour, a gradient or a material, and the letters can even be see-through:

<p><img src="../../../../images/css/reference/text/effects-2/outline-wall.webp" alt="A clip of the word Wolf nine times with a raised outline: gold, chiselled silver, rainbow, gleaming gold round red letters, brushed steel round white letters, ringed green, flames, lightning, and an aura round see-through letters" width="880"></p>

Give the outline a [stroke-width](effects.md#stroke-width) as wide as the bevel's size, so the slope covers it.

---

## Make letters glossy with satin

**Satin** lays soft folds of light or shade inside each letter, following its outline, like light on silk. With a curve
from [contour()](#satins-curve-and-invert) the folds turn into fine rings, stripes and ripples:

<p><img src="../../../../images/css/reference/text/effects-2/satin-wall.webp" alt="Nine satins on the word Wolf: soft dark folds, a pale rim, white rings, brown stripes, curved lines, pale blue folds, red ripples, pink edges and a pale green wash" width="880"></p>

---

## Change how a glow fades

A glow from [text-shadow](effects.md#text-shadow) fades evenly from the letters outwards. A few extra words change how:
into rings, grain or sparks, from the middle instead of the edge, or into a halo:

<p><img src="../../../../images/css/reference/text/effects-2/glow-wall.webp" alt="Nine glows on the word Wolf: a cyan ring, a gold double ring, green and white sparks, gold light from the middle of the letters, a hard-edged pink glow, a grainy black shadow, a solid white rim, red ripples and a violet halo" width="880"></p>

---

## Put them together

Each effect is its own property, so one word can have several. These are gold, red enamel, a pressed stamp, a cut
emerald, silver and neon:

<p><img src="../../../../images/css/reference/text/effects-2/looks-wall.webp" alt="Six finished words: gleaming gold, glossy red, pressed-in blue, faceted green with a green glow, silver, and dark with a cyan rim and a blue glow" width="880"></p>

---

## On any text

**Minecraft's font** takes them too. Its square letters give flat, crisp faces:

<p><img src="../../../../images/css/reference/text/effects-2/on-minecraft.webp" alt="Six versions of the word Wolf in Minecraft's blocky gold letters: chiselled, embossed, ringed with shine, outlined and rounded, ringed with orange glow, and cut into steps with a black shadow" width="880"></p>

**A whole line** works the same way, with smaller numbers for smaller letters:

<p><img src="../../../../images/css/reference/text/effects-2/on-line.webp" alt="The words Dragon Slayer, once chiselled in gold and once rounded in red with a pink glow" width="880"></p>

<details>
<summary>The rest of the CSS in these pictures</summary>

The Minecraft words have this rule:

```css
.title {
    font-family: "Minecraft";
    font-size: 80px;
    color: #e0a424;
}
```

</details>

**Emoji in their own colours get no bevel or satin,** as they get no outline.
[Which text takes effects](effects.md#which-text-takes-effects) is the same for these.

---

## How deep they go

An effect that works **inwards** from a letter's edge, or reads the edge's exact shape, reaches about **an eighth of the
font size** and no further. For this page's `90px` letters that's about `11px`. A bigger number is cut off there.

This is true of [bevel](#bevel), [satin](#satin), [precise](#precise), [from-center](#from-center),
[knockout](#knockout) and a glow with [jitter()](#jitter). Chinese, Japanese and Korean fonts reach about half as far.
An ordinary glow or shadow behind the letters can be any size.

So **give small text small numbers.** On `20px` text, try a bevel of `2px`.

---

## The properties

| Property or word | What it does |
|---|---|
| [bevel](#bevel) | gives the letters a lit, sloped edge |
| [satin](#satin) | lays folds of light or shade inside them |
| [light-angle](#light-angle) | turns the light round them |
| [light-altitude](#light-altitude) | raises or lowers the light |
| [contour()](#contour) | reshapes how a glow or shadow fades |
| [noise()](#noise) | makes a glow or shadow grainy |
| [light()](#light) | casts a shadow away from the light |
| [range()](#range) | fills more of a glow with its colour |
| [jitter()](#jitter) | scatters a glow of several colours into sparks |
| [precise](#precise) | fades a glow evenly from the exact shape |
| [from-center](#from-center) | lights an inner glow from the middle |
| [knockout](#knockout) | removes the shadow under the letters |

The last eight are words inside [text-shadow](effects.md#text-shadow), written with its numbers and colour, in any
order. `picture-shadow` takes them too, and `box-shadow` and `drop-shadow()` don't.

**They work on `UIText` and on the text in a text box,** not yet in the code editor.

---

## bevel

Gives letters a sloped edge, lit from one side.

```css
.title {
    bevel: inner 6px 200%;
}
```

**Values**

Write `none`, or a style and a size, then any of the other parts in any order:

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Style** | where the slope is: `inner`, `outer`, `emboss`, `pillow` or `stroke`. [Choose where the slope is](#choose-where-the-slope-is) shows each | you can't | `bevel: emboss 6px` |
| **Size** | how wide the slope is, in `px` or `em` | you can't | `bevel: inner 0.1em` |
| **Depth** | how steep it is, as a percentage up to `1000%` | `100%` | `bevel: inner 6px 300%` |
| `smooth` or `chisel` | a rounded slope, or flat faces | `smooth` | `bevel: inner 6px chisel` |
| `up` or `down` | raised, or pressed in | `up` | `bevel: inner 6px down` |
| `soften()` | rounds off the sharp lines between faces, in `px` | `0` | `bevel: inner 8px chisel soften(4px)` |
| `gloss()` | passes the light and shade through a curve | straight | `bevel: inner 8px gloss(ring)` |
| `profile()` | shapes the slope itself | straight | `bevel: inner 8px profile(ring)` |
| `highlight()` | the lit side's colour, opacity and [blend mode](../images/blend-modes.md) | white, `75%`, `screen` | `bevel: inner 6px highlight(gold)` |
| `shadow()` | the shaded side's | black, `75%`, `multiply` | `bevel: inner 6px shadow(navy 90%)` |

The light comes from [light-angle](#light-angle) and [light-altitude](#light-altitude).

### Choose where the slope is

- `inner` slopes inside the letters' edges.
- `outer` slopes outside them, so the letters sit on a raised base.
- `emboss` is half in and half out, so the letters stand up from the page.
- `pillow` is half in and half out too, with the outside sloping back up, so each edge looks stitched into a cushion.
- `stroke` raises the letters' [outline](effects.md#stroke), and does nothing without one.

<p><img src="../../../../images/css/reference/text/effects-2/bevel-style.webp" alt="The word Wolf five times: bevelled inside its edges, on a bevelled base, embossed, with pillowed edges, and with only its gold outline raised" width="880"></p>

### Set how wide and how steep it is

A bigger size takes the slope further into each stroke. At `11px` the two sides of a stroke meet in the middle:

<p><img src="../../../../images/css/reference/text/effects-2/bevel-size.webp" alt="The word Wolf in gold with bevels of 2, 5 and 11 pixels, each reaching further into the strokes" width="880"></p>

A bigger depth makes the same slope steeper, so its light and shade are stronger:

<p><img src="../../../../images/css/reference/text/effects-2/bevel-depth.webp" alt="The word Wolf in green with depths of 50, 150 and 500 percent, each with stronger light and shade than the last" width="880"></p>

### Cut flat faces, or press it in

`smooth` rounds the slope. `chisel` cuts flat faces that meet in sharp lines:

<p><img src="../../../../images/css/reference/text/effects-2/bevel-technique.webp" alt="The word Wolf with rounded strokes, and again cut into flat faces" width="880"></p>

`down` lights the opposite side, so the same slope looks pressed in:

<p><img src="../../../../images/css/reference/text/effects-2/bevel-direction.webp" alt="The word Wolf looking raised, and the same word looking pressed in" width="590"></p>

`soften()` rounds off the lines between faces. Letters leave it little room, so keep it at a pixel or two on text.
[Picture effects, part 2](../images/effects-2.md#cut-flat-faces-or-press-it-in) shows it on bigger shapes.

### Shade the slope with a curve

A **curve** turns one amount into another. `gloss()` passes the light and shade through it, which adds gleams, as on
polished metal. The curves are the same ones [contour()](#contour) takes:

<p><img src="../../../../images/css/reference/text/effects-2/bevel-gloss.webp" alt="The word Wolf three times with the same slope: plain, with sharp ring-shaped gleams, and with bands of light" width="880"></p>

`profile()` bends the slope itself, which adds ridges:

<p><img src="../../../../images/css/reference/text/effects-2/bevel-profile.webp" alt="The word Wolf with a smooth slope, with a ridge along it, and with steps" width="880"></p>

### Colour the two sides

`highlight()` and `shadow()` each take a colour, an opacity and a blend mode, in any order:

<p><img src="../../../../images/css/reference/text/effects-2/bevel-colours.webp" alt="The word Wolf in blue with white and black sides, with yellow and purple sides, and with a bright lit side and no shade" width="880"></p>

### How bevel behaves

**How it combines:** it draws over the letters, their outline, their shadows and their [satin](#satin).

**Default:** `none` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

- **It's inherited,** so a bevel on a panel bevels every word and picture inside it.
- **It doesn't take up any space,** and doesn't move the text.

<details>
<summary>The rest of the CSS in these pictures</summary>

The coloured words only name another colour:

```css
.title {
    font-size: 90px;
    font-weight: bold;
    color: #e0a424;
}
```

```css
.title {
    font-size: 90px;
    font-weight: bold;
    color: #d6304c;
}
```

```css
.title {
    font-size: 90px;
    font-weight: bold;
    color: #2e6cc4;
}
```

```css
.title {
    font-size: 90px;
    font-weight: bold;
    color: #34bc78;
}
```

</details>

---

## satin

Lays folds of light or shade inside letters, following their outline.

```css
.title {
    satin: 45deg 12px 5px;
}
```

CrystalGUI makes two soft copies of each letter's shape, slides them apart, and paints where they differ.

**Values**

Write `none`, or an angle, a distance and a size, then any of the other parts in any order:

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Angle** | which way the two copies slide apart. `0deg` is sideways, and angles turn anticlockwise | you can't | `satin: 90deg 10px 5px` |
| **Distance** | how far they slide apart, in `px` | you can't | `satin: 45deg 20px 5px` |
| **Size** | how soft the folds are, in `px` | you can't | `satin: 45deg 10px 9px` |
| **Colour** | the folds' colour | black | `satin: 45deg 10px 5px white` |
| **Opacity** | how strong they are, as a percentage | `50%` | `satin: 45deg 10px 5px 90%` |
| A [blend mode](../images/blend-modes.md) | how they mix with the letters. `screen` lightens, `multiply` darkens | `multiply` | `satin: 45deg 10px 5px white screen` |
| `contour()` | passes the folds through a [curve](#contour) | straight | `satin: 45deg 10px 4px contour(ring)` |
| `invert` | paints everywhere the folds aren't | | `satin: 45deg 10px 4px invert` |

### Turn, spread and soften the folds

The angle turns them:

<p><img src="../../../../images/css/reference/text/effects-2/satin-angle.webp" alt="The word Wolf in gold with folds running from left to right, along a diagonal, and from top to bottom" width="880"></p>

The distance moves them apart:

<p><img src="../../../../images/css/reference/text/effects-2/satin-distance.webp" alt="The word Wolf with folds close to the edges, further in, and crossing the strokes" width="880"></p>

The size softens them:

<p><img src="../../../../images/css/reference/text/effects-2/satin-size.webp" alt="The word Wolf with sharp folds, softer folds and very soft folds" width="880"></p>

### Satin's curve and invert

A curve is what turns soft folds into rings and stripes, as in [Make letters glossy with
satin](#make-letters-glossy-with-satin). `invert` swaps the painted and unpainted parts:

<p><img src="../../../../images/css/reference/text/effects-2/satin-invert.webp" alt="The word Wolf with dark folds, and the same word shaded everywhere except where the folds were" width="590"></p>

### How satin behaves

**How it combines:** it's drawn over the letters, their outline and their shadows, and under their [bevel](#bevel).

**Default:** `none` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

- **It stays inside the letters.**

---

## light-angle

Chooses which side the light comes from, for every [bevel](#bevel) and every [light()](#light) shadow.

```css
.title {
    light-angle: 30deg;
}
```

**Values**

An angle. `0deg` is from the right, `90deg` from the top, and angles turn anticlockwise.

Here each word has a bevel and a `light()` shadow, so both move together as the light turns:

<p><img src="../../../../images/css/reference/text/effects-2/light-angle.webp" alt="The word Wolf lit from the upper right, the upper left and the lower left, each with its shadow on the opposite side" width="880"></p>

### How light-angle behaves

**How it combines:** it turns the light of every [bevel](#bevel), and of every shadow written with `light()`.

**Default:** `120deg`, the upper left · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

Set it on a container to light everything inside it from the same side.

---

## light-altitude

Chooses how high the light is, for every [bevel](#bevel).

```css
.title {
    light-altitude: 60deg;
}
```

**Values**

An angle from `0deg`, level with the page, to `90deg`, straight above it. A low light gives strong contrast, and a high
one softens it:

<p><img src="../../../../images/css/reference/text/effects-2/light-altitude.webp" alt="The word Wolf in gold lit from very low, from a middle height, and from nearly overhead" width="880"></p>

### How light-altitude behaves

**How it combines:** it changes how a [bevel](#bevel) is lit, and nothing else.

**Default:** `30deg` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

### Move the light

Both properties animate, so a [transition](../motion-and-transitions.md) can swing the light round when a player points
at a word:

```css
.title {
    bevel: inner 8px 200%;
    light-angle: 40deg;
    transition: light-angle 2.4s linear;
}

.title:hover {
    light-angle: 400deg;
}
```

<p><img src="../../../../images/css/reference/text/effects-2/change-light.webp" alt="A clip. The pointer reaches a gold word and the light goes once round it. It reaches a green word and the light goes round that too. It reaches a red word and the light rises from the side to overhead" width="880"></p>

---

## contour()

Reshapes how a glow or shadow fades, with a curve.

```css
.title {
    text-shadow: 0 0 18px 3px #ffd040 contour(ring);
}
```

A plain glow is strong at the letters and fades to nothing. A curve says how strong it is at each step of that fade
instead, so it can rise and fall into rings.

**Values**

Write a curve's name, or your own points, and `anti-aliased` after it to smooth sharp rings.

There are twelve named curves. The two `cove` ones leave only a faint haze:

<p><img src="../../../../images/css/reference/text/effects-2/contour.webp" alt="Twelve blue words, each with a gold glow shaped by one named curve: linear, cone, cone-inverted, gaussian, half-round, ring, ring-double, rolling-slope, rounded-steps, sawtooth, cove-deep and cove-shallow" width="880"></p>

### Draw your own curve

Write points with commas between them. Each is how far along the fade, then how strong the glow is there. `0` is the
outer end of the fade and `1`, or `100%`, is at the letters. Add `corner` after a point to make a sharp turn there:

<p><img src="../../../../images/css/reference/text/effects-2/contour-points.webp" alt="A word with one ring of glow, and a word with a ring, a gap and a bright edge" width="590"></p>

---

## noise()

Makes a glow or shadow grainy.

```css
.title {
    text-shadow: 0 0 14px 5px black noise(40%);
}
```

**Values**

A percentage from `0%`, smooth, to `100%`:

<p><img src="../../../../images/css/reference/text/effects-2/noise.webp" alt="A gold word with a black shadow: smooth, grainy and very grainy" width="880"></p>

---

## light()

Casts a shadow away from the light, however [light-angle](#light-angle) turns it.

```css
.title {
    text-shadow: light(6px) 3px black;
}
```

**Values**

`light()` goes where the across and down numbers would, with the distance inside it. The blur, spread and colour follow
as usual. [light-angle](#light-angle) shows it moving.

---

## range()

Fills more of a glow with its full colour.

```css
.title {
    text-shadow: 0 0 16px 2px #60e0ff range(50%);
}
```

**Values**

A percentage above `0%`, up to `100%`, which is an ordinary glow. A smaller one reaches full strength further out, so
the glow is brighter and its edge shorter:

<p><img src="../../../../images/css/reference/text/effects-2/range.webp" alt="A word with a cyan glow: soft, brighter, and a solid thick rim" width="880"></p>

---

## jitter()

Scatters a glow that changes colour into specks, like sparks or dust.

```css
.title {
    text-shadow: 0 0 3px 9px distance-gradient(white, #40ffb0 40%, #40ffb000) jitter(40%) plus-lighter;
}
```

**Values**

A percentage from `0%` to `100%`. It only works on a [distance-gradient()](gradients.md), which colours a glow by how
far it is from the letters. That glow [reaches only so far](#how-deep-they-go):

<p><img src="../../../../images/css/reference/text/effects-2/jitter.webp" alt="A word with a white and green glow: smooth, speckled, and scattered into dust" width="880"></p>

---

## precise

Fades a glow evenly from the letters' exact shapes.

```css
.title {
    text-shadow: 0 0 9px 2px #ff60c0 precise;
}
```

An ordinary glow is a blur of the shapes, so it's faint round thin strokes. A `precise` one is the same strength all the
way round at each distance:

<p><img src="../../../../images/css/reference/text/effects-2/precise.webp" alt="A gold word with a soft pink glow, and the same word with a bright glow that follows each letter" width="590"></p>

---

## from-center

Lights an inner glow from the middle of each stroke instead of from its edges.

```css
.title {
    text-shadow: inset 0 0 8px #ffe080 from-center;
}
```

It needs `inset`:

<p><img src="../../../../images/css/reference/text/effects-2/from-center.webp" alt="A dark word glowing yellow along its edges, and the same word glowing yellow from the middle of its strokes" width="590"></p>

---

## knockout

Removes the part of a shadow that's under the letters.

```css
.title {
    text-shadow: 7px 8px black knockout;
}
```

You only see the difference when the letters are see-through, such as with [fill-opacity](effects.md#fill-opacity). It
goes on outer shadows, not `inset` ones. On text, keep its blur small, because it's cut off at the
[same depth as a bevel](#how-deep-they-go):

<p><img src="../../../../images/css/reference/text/effects-2/knockout.webp" alt="A pale see-through word with its black shadow showing through the letters, and the same word with nothing under the letters" width="590"></p>

<details>
<summary>The rest of the CSS in these pictures</summary>

The pale words have this rule:

```css
.title {
    font-size: 90px;
    font-weight: bold;
    color: #ffffff;
    fill-opacity: 0.3;
}
```

</details>

---

## How effects change

A [transition](../motion-and-transitions.md) can take a word from one effect to another, such as when a player points
at it.

### Numbers glide

A shadow's numbers move smoothly, and so do `range()`, `noise()` and `jitter()`:

```css
.title {
    text-shadow: 0 0 16px 2px #60e0ff range(100%);
    transition: text-shadow 1.2s;
}

.title:hover {
    text-shadow: 0 0 16px 2px #60e0ff range(25%);
}
```

<p><img src="../../../../images/css/reference/text/effects-2/change-numbers.webp" alt="A clip. As the pointer reaches each word, a blue word's glow grows into a solid rim, a gold word's black shadow turns grainy, and a green word's glow breaks into dust" width="880"></p>

### Bevels and satins glide

A [bevel](#bevel)'s size, depth and colours move smoothly, and so do a [satin](#satin)'s angle, distance, size and
colour. A bevel can rise out of nothing, and `up` turns into `down` through flat. Where two have no halfway, such as
`inner` and `pillow`, or two curves, the first fades out and then the second fades in:

```css
.title {
    bevel: inner 8px 200%;
    transition: bevel 1.2s;
}

.title:hover {
    bevel: inner 8px 200% down;
}
```

<p><img src="../../../../images/css/reference/text/effects-2/change-bevel.webp" alt="A clip. As the pointer reaches each word, a gold word rises into a bevel, a blue word's bevel turns inside out, a red word's bevel fades into pillowed edges, a green word's cut faces grow wide, a dark word's outline rises, and the folds of satin on a gold word slide round" width="880"></p>

### Words swap

A shadow's `precise`, `from-center`, `knockout` and curve can't be part of the way, so they swap halfway through the
transition:

<p><img src="../../../../images/css/reference/text/effects-2/change-words.webp" alt="A clip. A gold word's soft glow turns hard-edged halfway through, a blue word's glow turns into two rings halfway through, and a dark word's inner glow moves to its middle halfway through" width="880"></p>

The light moves smoothly too, as [Move the light](#move-the-light) shows.
