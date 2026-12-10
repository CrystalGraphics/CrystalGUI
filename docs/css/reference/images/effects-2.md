---
title: Picture effects, part 2
description: Every value for making pictures look raised, glossy and lit, and for changing how their glows and shadows fade.
sidebar_position: 7
kind: reference
---

# Picture effects, part 2

<!-- remake: python tools/studio/studio.py take css/reference/images/effects-2 -->

[Picture effects](effects.md) puts outlines, glows and shadows round a picture. This page goes further: it makes the
picture itself look **raised**, **glossy** and **lit**, and changes how its glows and shadows fade. All six of these are
flat, one-colour shapes in their files:

<p><img src="../../../../images/css/reference/images/effects-2/overview.webp" alt="A gold crown with sharp lit edges, a glossy red heart with a pink glow, a blue shield with a gold rim, a green gem with a bright ring inside its edge, a gold coin with a raised ring, and a white outlined shield with a blue neon glow" width="880"></p>

Like the effects on [Picture effects](effects.md), these follow the picture's **silhouette**, which is the part of it you
can see. These properties work on text too.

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

## The pictures

These are the files the pictures below use, with nothing done to them. Five are smooth shapes in one flat colour each,
and the last is a pale shield you can see through:

<p><img src="../../../../images/css/reference/images/effects-2/files.webp" alt="Six flat shapes: a blue shield, a green gem, a gold crown, a red heart, a gold coin and a pale see-through shield" width="880"></p>

Each sits on a **card**: an element that shows the file as its [overlay](overlays.md#overlay). In every picture on this
page, the label is the CSS that's different in that card. This is the blue shield's card, and the others only name
another file:

```css
.card {
    width: 130px;
    height: 130px;
    overlay: url("mymod:textures/gui/shield.png");
    overlay-size: contain;
}
```

---

## Raise a picture with a bevel

A **bevel** gives a flat picture a sloped edge and lights it from one side, so it looks like a coin, a button or a
carved sign. One side of the slope is lit and the other is in shade. [bevel](#bevel) can slope inside the edge or
outside it, press it in instead of raising it, cut it into flat faces, and ring it:

<p><img src="../../../../images/css/reference/images/effects-2/bevel-wall.webp" alt="Nine bevels: a rounded shield, a shield cut into flat faces, a pressed-in coin, a coin on a raised plinth, an embossed heart, a heart with a groove round it, a crown with a raised gold rim, a gem cut to a point, and a coin with two raised rings" width="880"></p>

---

## Make it glossy with satin

**Satin** lays soft folds of light or shade inside a picture, following its outline, like light on silk. With a curve
from [contour()](#satins-curve-and-invert) the folds turn into bright rings, stripes and ripples:

<p><img src="../../../../images/css/reference/images/effects-2/satin-wall.webp" alt="Nine satins: a shield with soft dark folds, a heart with a pale rim, a gem with a white ring, a crown with brown stripes, a coin with two curved lines, a pale blue shield, a heart with fine ripples, an orange-rimmed coin and a pale gem" width="880"></p>

---

## Change how a glow fades

A glow from [picture-shadow](effects.md#picture-shadow) fades evenly from the picture outwards. A few extra words
change how: into rings, into grain or sparks, from the middle instead of the edge, or into halos of two colours:

<p><img src="../../../../images/css/reference/images/effects-2/glow-wall.webp" alt="Nine glows: a cyan ring round a shield, a gold double ring round a coin, white and green sparks round a gem, a heart lit from its middle, a hard-edged pink glow round a crown, a grainy black shadow round a coin, a solid white rim round a shield, pink rings round a heart, and a white and purple halo round a gem" width="880"></p>

---

## Put them together

Each effect is its own property, so one picture can have several. These are a gold medal, a glossy heart, a pressed
badge, a glowing gem, a silver crown and a neon shield:

<p><img src="../../../../images/css/reference/images/effects-2/looks-wall.webp" alt="Six finished looks: a gold medal with a dark gleaming rim, a glossy red heart, a pressed-in blue badge, a faceted gem with a green glow, a silver crown, and a shield with a white outline and blue neon light" width="880"></p>

The silver crown has no silver in its file. [fill-image](../text/effects.md#fill-image) paints a gradient over the
picture's shape, and the bevel shades it.

---

## On any picture

The same effects work on the other pictures [Picture effects](effects.md) uses: pixel art that moves, a shape that
turns, a photo, an item and a creature. Each effect follows the silhouette as it changes.

**The flying cat,** with flat faces, a ring of shine, a double ring of gold, an embossed edge, pink dust and a crisp
blue glow:

<p><img src="../../../../images/css/reference/images/effects-2/on-cat.webp" alt="A clip of six flying nyan cats: chiselled edges, a white ring of shine, two gold rings, an embossed edge, a cloud of pink dust, and a white outline with a hard blue glow" width="880"></p>

**A turning star.** Its light stays where it is while the star turns, so each point brightens and darkens in turn. The
second row has a golden gleam, a blue middle and pink stripes in a grainy haze:

<p><img src="../../../../images/css/reference/images/effects-2/on-star.webp" alt="A clip of six turning six-point stars: cut into flat faces, with blue folds, with two gold rings, with golden gleams, glowing blue from its middle, and striped pink in a grainy pink haze" width="880"></p>

**A photo,** which can also stand on a bevelled base, wear a raised gold frame or take on cool stripes:

<p><img src="../../../../images/css/reference/images/effects-2/on-mario.webp" alt="Six photos of a man in a red cap: with a rounded edge, with blue folds, with two gold rings, on a raised base, with a raised gold outline, and with blue stripes and a bright blue rim" width="880"></p>

**An item,** through its icon part, as on [Picture effects](effects.md#an-item-a-picture-minecraft-draws):

<p><img src="../../../../images/css/reference/images/effects-2/on-sword.webp" alt="Six diamond swords: chiselled edges, a white ring of shine, two blue rings, an embossed edge, a raised gold outline, and a cloud of blue dust" width="880"></p>

**The player:**

<p><img src="../../../../images/css/reference/images/effects-2/on-player.webp" alt="A clip of six walking players: a rounded edge, a white shine, two gold rings, a raised base, a white outline with a hard violet glow, and a cloud of green dust" width="880"></p>

<details>
<summary>The rest of the CSS in these pictures</summary>

The cat, the star, the photo, the sword and the player have these cards, and the sword's rules reach its picture with `itemview::part(icon)`:

```css
.card {
    width: 160px;
    height: 100px;
    overlay: url("mymod:textures/gui/nyan-cat.webp");
    overlay-size: contain;
    image-rendering: pixelated;
}
```

```css
.card {
    width: 150px;
    height: 130px;
    overlay: url("mymod:textures/gui/star.webp");
    overlay-size: contain;
}
```

```css
.card {
    width: 130px;
    height: 130px;
    overlay: url("mymod:textures/gui/mario.png");
    overlay-size: contain;
}
```

```css
.card {
    width: 120px;
    height: 120px;
}
```

```css
.card {
    width: 80px;
    height: 120px;
}
```

</details>

---

## The properties

| Property or word | What it does |
|---|---|
| [bevel](#bevel) | gives the picture a lit, sloped edge |
| [satin](#satin) | lays folds of light or shade inside it |
| [light-angle](#light-angle) | turns the light round the picture |
| [light-altitude](#light-altitude) | raises or lowers the light |
| [contour()](#contour) | reshapes how a glow or shadow fades |
| [noise()](#noise) | makes a glow or shadow grainy |
| [light()](#light) | casts a shadow away from the light |
| [range()](#range) | fills more of a glow with its colour |
| [jitter()](#jitter) | scatters a glow of several colours into sparks |
| [precise](#precise) | fades a glow evenly from the exact shape |
| [from-center](#from-center) | lights an inner glow from the middle |
| [knockout](#knockout) | removes the shadow under the picture |

The last eight are words inside [picture-shadow](effects.md#picture-shadow), written with its numbers and colour, in any
order. [text-shadow](../text/effects.md#text-shadow) takes them too, and `box-shadow` and `drop-shadow()` don't.

[Which pictures take effects](effects.md#which-pictures-take-effects) is the same for these.

---

## bevel

Gives a picture a sloped edge, lit from one side.

```css
.card {
    bevel: inner 16px 200%;
}
```

**Values**

Write `none`, or a style and a size, then any of the other parts in any order:

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Style** | where the slope is: `inner`, `outer`, `emboss`, `pillow` or `stroke`. [Choose where the slope is](#choose-where-the-slope-is) shows each | you can't | `bevel: emboss 12px` |
| **Size** | how wide the slope is, in `px` or `em` | you can't | `bevel: inner 30px` |
| **Depth** | how steep it is, as a percentage up to `1000%` | `100%` | `bevel: inner 12px 300%` |
| `smooth` or `chisel` | a rounded slope, or flat faces | `smooth` | `bevel: inner 12px chisel` |
| `up` or `down` | raised, or pressed in | `up` | `bevel: inner 12px down` |
| `soften()` | rounds off the sharp edges between faces, in `px` | `0` | `bevel: inner 12px chisel soften(6px)` |
| `gloss()` | passes the light and shade through a curve | straight | `bevel: inner 12px gloss(ring)` |
| `profile()` | shapes the slope itself | straight | `bevel: inner 12px profile(ring)` |
| `highlight()` | the lit side's colour, opacity and [blend mode](blend-modes.md) | white, `75%`, `screen` | `bevel: inner 12px highlight(gold)` |
| `shadow()` | the shaded side's | black, `75%`, `multiply` | `bevel: inner 12px shadow(navy 90%)` |

The light comes from [light-angle](#light-angle) and [light-altitude](#light-altitude).

### Choose where the slope is

- `inner` slopes inside the picture's edge.
- `outer` slopes outside it, so the picture sits on a raised base.
- `emboss` is half in and half out, so the picture stands up from the page.
- `pillow` is half in and half out too, with the outside sloping back up, so the edge looks stitched into a cushion.
- `stroke` raises the picture's [outline](effects.md#stroke), and does nothing without one.

<p><img src="../../../../images/css/reference/images/effects-2/bevel-style.webp" alt="Five shields: bevelled inside its edge, on a bevelled base outside it, embossed, with a pillowed edge, and with only its gold outline raised" width="880"></p>

### Set how wide and how steep it is

A bigger size takes the slope further into the picture. At `40px`, this coin's slopes nearly meet in the middle:

<p><img src="../../../../images/css/reference/images/effects-2/bevel-size.webp" alt="Three coins with bevels of 4, 14 and 40 pixels, the last one almost a dome" width="880"></p>

A bigger depth makes the same slope steeper, so its light and shade are stronger:

<p><img src="../../../../images/css/reference/images/effects-2/bevel-depth.webp" alt="Three gems cut with depths of 50, 150 and 500 percent, each with stronger light and shade than the last" width="880"></p>

### Cut flat faces, or press it in

`smooth` rounds the slope. `chisel` cuts flat faces that meet in sharp lines:

<p><img src="../../../../images/css/reference/images/effects-2/bevel-technique.webp" alt="A crown with a rounded edge, and the same crown cut into flat faces" width="590"></p>

`down` lights the opposite side, so the same slope looks pressed in:

<p><img src="../../../../images/css/reference/images/effects-2/bevel-direction.webp" alt="A heart that looks raised, and the same heart looking pressed in" width="590"></p>

`soften()` rounds off the lines between faces:

<p><img src="../../../../images/css/reference/images/effects-2/bevel-soften.webp" alt="A chiselled crown with sharp lines between its faces, then with softer ones, then softer still" width="880"></p>

### Shade the slope with a curve

A **curve** turns one amount into another. `gloss()` passes the light and shade through it, which adds gleams, as on
polished metal. The curves are the same ones [contour()](#contour) takes:

<p><img src="../../../../images/css/reference/images/effects-2/bevel-gloss.webp" alt="Three coins with the same slope: plain, with a bright ring-shaped gleam, and with several bands of light" width="880"></p>

`profile()` bends the slope itself, which adds ridges:

<p><img src="../../../../images/css/reference/images/effects-2/bevel-profile.webp" alt="Three coins: a smooth slope, a slope with a ridge in it, and a slope cut into steps" width="880"></p>

### Colour the two sides

`highlight()` and `shadow()` each take a colour, an opacity and a blend mode, in any order:

<p><img src="../../../../images/css/reference/images/effects-2/bevel-colours.webp" alt="Three shields: white and black sides, yellow and purple sides, and a bright lit side with no shade" width="880"></p>

### How bevel behaves

**How it combines:** it draws over the picture, its outline, its shadows and its [satin](#satin).

**Default:** `none` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

- **It's inherited,** so a bevel on a panel bevels every picture and every word inside it.
- **It doesn't take up any space,** even where `outer` or `emboss` draw past the picture.

<details>
<summary>The rest of the CSS in these pictures</summary>

The shields use the card from [The pictures](#the-pictures). The coin, gem, crown and heart cards only name another file:

```css
.card {
    width: 130px;
    height: 130px;
    overlay: url("mymod:textures/gui/coin.png");
    overlay-size: contain;
}
```

```css
.card {
    width: 130px;
    height: 130px;
    overlay: url("mymod:textures/gui/gem.png");
    overlay-size: contain;
}
```

```css
.card {
    width: 130px;
    height: 130px;
    overlay: url("mymod:textures/gui/crown.png");
    overlay-size: contain;
}
```

```css
.card {
    width: 130px;
    height: 130px;
    overlay: url("mymod:textures/gui/heart-smooth.png");
    overlay-size: contain;
}
```

</details>

---

## satin

Lays folds of light or shade inside a picture, following its outline.

```css
.card {
    satin: 45deg 30px 12px;
}
```

CrystalGUI makes two soft copies of the picture's shape, slides them apart, and paints where they differ.

**Values**

Write `none`, or an angle, a distance and a size, then any of the other parts in any order:

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Angle** | which way the two copies slide apart. `0deg` is sideways, and angles turn anticlockwise | you can't | `satin: 90deg 20px 10px` |
| **Distance** | how far they slide apart, in `px` | you can't | `satin: 45deg 40px 10px` |
| **Size** | how soft the folds are, in `px` | you can't | `satin: 45deg 20px 30px` |
| **Colour** | the folds' colour | black | `satin: 45deg 20px 10px white` |
| **Opacity** | how strong they are, as a percentage | `50%` | `satin: 45deg 20px 10px 90%` |
| A [blend mode](blend-modes.md) | how they mix with the picture. `screen` lightens, `multiply` darkens | `multiply` | `satin: 45deg 20px 10px white screen` |
| `contour()` | passes the folds through a [curve](#contour) | straight | `satin: 45deg 20px 10px contour(ring)` |
| `invert` | paints everywhere the folds aren't | | `satin: 45deg 20px 10px invert` |

### Turn, spread and soften the folds

The angle turns them:

<p><img src="../../../../images/css/reference/images/effects-2/satin-angle.webp" alt="Three coins with folds running from left to right, along a diagonal, and from top to bottom" width="880"></p>

The distance moves them apart:

<p><img src="../../../../images/css/reference/images/effects-2/satin-distance.webp" alt="Three coins with folds close to the edge, further in, and crossing the middle" width="880"></p>

The size softens them:

<p><img src="../../../../images/css/reference/images/effects-2/satin-size.webp" alt="Three coins with sharp folds, softer folds and very soft folds" width="880"></p>

### Satin's curve and invert

A curve is what turns soft folds into rings and stripes, as in [Make it glossy with satin](#make-it-glossy-with-satin).
`invert` swaps the painted and unpainted parts:

<p><img src="../../../../images/css/reference/images/effects-2/satin-invert.webp" alt="A gem with dark folds, and the same gem shaded everywhere except where the folds were" width="590"></p>

### How satin behaves

**How it combines:** it's drawn over the picture, its outline and its shadows, and under its [bevel](#bevel).

**Default:** `none` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

- **It stays inside the picture.**

<details>
<summary>The rest of the CSS in these pictures</summary>

The coins and gems have these cards:

```css
.card {
    width: 130px;
    height: 130px;
    overlay: url("mymod:textures/gui/coin.png");
    overlay-size: contain;
}
```

```css
.card {
    width: 130px;
    height: 130px;
    overlay: url("mymod:textures/gui/gem.png");
    overlay-size: contain;
}
```

</details>

---

## light-angle

Chooses which side the light comes from, for every [bevel](#bevel) and every [light()](#light) shadow.

```css
.card {
    light-angle: 30deg;
}
```

**Values**

An angle. `0deg` is from the right, `90deg` from the top, and angles turn anticlockwise.

Here each coin has a bevel and a `light()` shadow, so both move together as the light turns:

<p><img src="../../../../images/css/reference/images/effects-2/light-angle.webp" alt="Three coins lit from the upper right, the upper left and the lower left, each with its shadow on the opposite side" width="880"></p>

### How light-angle behaves

**How it combines:** it turns the light of every [bevel](#bevel), and of every shadow written with `light()`.

**Default:** `120deg`, the upper left · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

Set it on a container to light everything inside it from the same side.

---

## light-altitude

Chooses how high the light is, for every [bevel](#bevel).

```css
.card {
    light-altitude: 60deg;
}
```

**Values**

An angle from `0deg`, level with the picture, to `90deg`, straight above it. A low light gives strong shade, and a high
one softens it:

<p><img src="../../../../images/css/reference/images/effects-2/light-altitude.webp" alt="Three coins: lit from very low with a deep shadow side, from a middle height, and from nearly overhead" width="880"></p>

### How light-altitude behaves

**How it combines:** it changes how a [bevel](#bevel) is lit, and nothing else.

**Default:** `30deg` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

### Move the light

Both properties animate, so a [transition](../motion-and-transitions.md) can swing the light round when a player points
at a picture:

```css
.card {
    bevel: inner 18px 200%;
    light-angle: 40deg;
    transition: light-angle 2.4s linear;
}

.card:hover {
    light-angle: 400deg;
}
```

<p><img src="../../../../images/css/reference/images/effects-2/change-light.webp" alt="A clip. The pointer reaches a coin and the light goes once round it. It reaches a crown and the light goes round that too. It reaches a heart and the light rises from the side to overhead" width="880"></p>

---

## contour()

Reshapes how a glow or shadow fades, with a curve.

```css
.card {
    picture-shadow: 0 0 30px 4px #ffd040 contour(ring);
}
```

A plain glow is strong at the picture and fades to nothing. A curve says how strong it is at each step of that fade
instead, so it can rise and fall into rings.

**Values**

Write a curve's name, or your own points, and `anti-aliased` after it to smooth sharp rings.

There are twelve named curves. The two `cove` ones leave only a faint haze:

<p><img src="../../../../images/css/reference/images/effects-2/contour.webp" alt="Twelve gold coins, each with a glow shaped by one named curve: linear, cone, cone-inverted, gaussian, half-round, ring, ring-double, rolling-slope, rounded-steps, sawtooth, cove-deep and cove-shallow" width="880"></p>

### Draw your own curve

Write points with commas between them. Each is how far along the fade, then how strong the glow is there. `0` is the
outer end of the fade and `1`, or `100%`, is at the picture. Add `corner` after a point to make a sharp turn there:

<p><img src="../../../../images/css/reference/images/effects-2/contour-points.webp" alt="A coin with one ring of glow, and a coin with a ring, a gap and a bright centre" width="590"></p>

<details>
<summary>The rest of the CSS in these pictures</summary>

The coins have this card:

```css
.card {
    width: 130px;
    height: 130px;
    overlay: url("mymod:textures/gui/coin.png");
    overlay-size: contain;
}
```

</details>

---

## noise()

Makes a glow or shadow grainy.

```css
.card {
    picture-shadow: 0 0 26px 6px black noise(40%);
}
```

**Values**

A percentage from `0%`, smooth, to `100%`:

<p><img src="../../../../images/css/reference/images/effects-2/noise.webp" alt="Three coins with a black shadow: smooth, grainy and very grainy" width="880"></p>

<details>
<summary>The rest of the CSS in these pictures</summary>

The coins have this card:

```css
.card {
    width: 130px;
    height: 130px;
    overlay: url("mymod:textures/gui/coin.png");
    overlay-size: contain;
}
```

</details>

---

## light()

Casts a shadow away from the light, however [light-angle](#light-angle) turns it.

```css
.card {
    picture-shadow: light(10px) 6px black;
}
```

**Values**

`light()` goes where the across and down numbers would, with the distance inside it. The blur, spread and colour follow
as usual. [light-angle](#light-angle) shows it moving.

---

## range()

Fills more of a glow with its full colour.

```css
.card {
    picture-shadow: 0 0 24px 2px #60e0ff range(50%);
}
```

**Values**

A percentage above `0%`, up to `100%`, which is an ordinary glow. A smaller one reaches full strength further out, so
the glow is brighter and its edge shorter. With a [contour()](#contour), the whole curve is squeezed into that much of
the fade:

<p><img src="../../../../images/css/reference/images/effects-2/range.webp" alt="Three shields with a cyan glow: soft, brighter, and a solid thick rim" width="880"></p>

---

## jitter()

Scatters a glow that changes colour into specks, like sparks or dust.

```css
.card {
    picture-shadow: 0 0 8px 26px distance-gradient(white, #40ffb0 40%, #40ffb000) jitter(40%) plus-lighter;
}
```

**Values**

A percentage from `0%` to `100%`. It only works on a [distance-gradient()](gradients.md), which colours a glow by how
far it is from the picture:

<p><img src="../../../../images/css/reference/images/effects-2/jitter.webp" alt="Three gems with a white and green glow: smooth, speckled, and scattered into dust" width="880"></p>

<details>
<summary>The rest of the CSS in these pictures</summary>

The gems have this card:

```css
.card {
    width: 130px;
    height: 130px;
    overlay: url("mymod:textures/gui/gem.png");
    overlay-size: contain;
}
```

</details>

---

## precise

Fades a glow evenly from the picture's exact shape.

```css
.card {
    picture-shadow: 0 0 22px 4px #ff60c0 precise;
}
```

An ordinary glow is a blur of the shape, so thin points fade away. A `precise` one is the same strength all the way
round at each distance, so every point and notch stays clear:

<p><img src="../../../../images/css/reference/images/effects-2/precise.webp" alt="A crown with a soft pink glow, and the same crown with a glow that follows every point" width="590"></p>

<details>
<summary>The rest of the CSS in these pictures</summary>

The crowns have this card:

```css
.card {
    width: 130px;
    height: 130px;
    overlay: url("mymod:textures/gui/crown.png");
    overlay-size: contain;
}
```

</details>

---

## from-center

Lights an inner glow from the middle of the picture instead of from its edge.

```css
.card {
    picture-shadow: inset 0 0 30px white from-center;
}
```

It needs `inset`:

<p><img src="../../../../images/css/reference/images/effects-2/from-center.webp" alt="A shield glowing white from its edges inwards, and a shield glowing white from its middle outwards" width="590"></p>

---

## knockout

Removes the part of a shadow that's under the picture.

```css
.card {
    picture-shadow: 12px 14px 6px black knockout;
}
```

You only see the difference when the picture is see-through. It goes on outer shadows, not `inset` ones:

<p><img src="../../../../images/css/reference/images/effects-2/knockout.webp" alt="A see-through shield with its shadow showing through it, and the same shield with nothing under it" width="590"></p>

<details>
<summary>The rest of the CSS in these pictures</summary>

The pale shield has this card:

```css
.card {
    width: 130px;
    height: 130px;
    overlay: url("mymod:textures/gui/glass.png");
    overlay-size: contain;
}
```

</details>

---

## How effects change

A [transition](../motion-and-transitions.md) can take a picture from one effect to another, such as when a player points
at it.

### Numbers glide

A shadow's numbers move smoothly, and so do `range()`, `noise()` and `jitter()`:

```css
.card {
    picture-shadow: 0 0 24px 2px #60e0ff range(100%);
    transition: picture-shadow 1.2s;
}

.card:hover {
    picture-shadow: 0 0 24px 2px #60e0ff range(25%);
}
```

<p><img src="../../../../images/css/reference/images/effects-2/change-numbers.webp" alt="A clip. As the pointer reaches each card, a shield's glow grows into a solid rim, a coin's black shadow turns grainy, and a gem's glow breaks into dust" width="880"></p>

### Bevels and satins glide

A [bevel](#bevel)'s size, depth and colours move smoothly, and so do a [satin](#satin)'s angle, distance, size and
colour. A bevel can rise out of nothing, and `up` turns into `down` through flat. Where two have no halfway, such as
`inner` and `pillow`, or two curves, the first fades out and then the second fades in:

```css
.card {
    bevel: inner 8px 200%;
    transition: bevel 1.2s;
}

.card:hover {
    bevel: inner 8px 200% down;
}
```

<p><img src="../../../../images/css/reference/images/effects-2/change-bevel.webp" alt="A clip. As the pointer reaches each card, a coin rises into a bevel, a gem's bevel turns inside out, a heart's bevel fades into pillowed edges, a crown's cut faces grow wide, a shield's outline rises, and the folds of satin on a coin slide round" width="880"></p>

### Words swap

A shadow's `precise`, `from-center`, `knockout` and curve can't be part of the way, so they swap halfway through the
transition:

<p><img src="../../../../images/css/reference/images/effects-2/change-words.webp" alt="A clip. A crown's soft glow turns hard-edged halfway through, a coin's glow turns into two rings halfway through, and a heart's inner glow moves to its middle halfway through" width="880"></p>

The light moves smoothly too, as [Move the light](#move-the-light) shows.
