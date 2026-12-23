---
title: SVG filters
description: How to blur, light, bend and recolour a drawing by joining small steps into your own effect.
sidebar_position: 6
kind: reference
---

# SVG filters

<!-- remake: python tools/studio/studio.py take svg/reference/filters -->

A **filter** changes the finished picture of a drawing, like a filter in a photo app. CSS has some ready-made ones, such as
[blur() and drop-shadow()](../../css/reference/images/filters.md#filter). An SVG `filter` lets you build your own from small
steps: blur this, light that, bend it, then put it all together. These are all plain shapes and letters with a filter:

<p><img src="../../../images/svg/reference/filters/made.webp" alt="Eight cards: a neon sign that says INN, a potion sticker with a white edge, the word WOLF carved in stone, a sunset reflected in rippling water, a shining gold sword, a stained old map, a striped planet with a ring, and a misty blue wolf's head" width="880"></p>

**Use the CSS functions when they can do it.** `filter: blur(4px)` is shorter, works on a drawing too, and can
[change smoothly](../../css/reference/motion/transitions.md). Build your own when no function does what you want.

<details>
<summary>The SVG in these pictures</summary>

They're all in an `svg` with this CSS:

```css
.card {
    width: 280px;
    height: 140px;
    background: #22262d;
}
```

**A neon sign**

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <filter id="neon" x="-0.3" y="-0.3" width="1.6" height="1.6">
      <feGaussianBlur in="SourceGraphic" stdDeviation="2" result="near"/>
      <feGaussianBlur in="SourceGraphic" stdDeviation="9" result="far"/>
      <feMerge>
        <feMergeNode in="far"/>
        <feMergeNode in="far"/>
        <feMergeNode in="near"/>
        <feMergeNode in="SourceGraphic"/>
      </feMerge>
    </filter>
  </defs>
  <g filter="url(#neon)">
    <rect fill="none" stroke="#ff4fd8" stroke-width="3" x="30" y="24" width="180" height="72" rx="16"/>
    <text fill="none" stroke="#7df9ff" stroke-width="2.5" x="120" y="76" font-size="46" font-weight="bold" text-anchor="middle">INN</text>
  </g>
</svg>
```

**A sticker**

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <filter id="sticker" x="-0.3" y="-0.3" width="1.6" height="1.6">
      <feMorphology in="SourceAlpha" operator="dilate" radius="5" result="fat"/>
      <feFlood flood-color="white"/>
      <feComposite in2="fat" operator="in" result="edge"/>
      <feDropShadow in="edge" dx="0" dy="3" stdDeviation="3" flood-opacity="0.6" result="lifted"/>
      <feMerge>
        <feMergeNode in="lifted"/>
        <feMergeNode in="SourceGraphic"/>
      </feMerge>
    </filter>
  </defs>
  <g filter="url(#sticker)" transform="translate(66 6) scale(0.9)">
    <path fill="#ff5e8a" d="M37 66 H83 L94 90 Q100 106 84 106 H36 Q20 106 26 90 Z"/>
    <path fill="none" stroke="#3a2a4a" stroke-width="7" stroke-linecap="round" stroke-linejoin="round" d="M46 14 H74 M50 14 V40 L26 90 Q20 106 36 106 H84 Q100 106 94 90 L70 40 V14"/>
  </g>
</svg>
```

**Letters cut in stone**

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <filter id="stone" filterUnits="userSpaceOnUse" x="0" y="0" width="240" height="120">
      <feTurbulence type="fractalNoise" baseFrequency="0.05" numOctaves="4" result="grain"/>
      <feComposite in="SourceAlpha" in2="grain" operator="arithmetic" k2="-0.5" k3="0.5" k4="0.5" result="bumps"/>
      <feDiffuseLighting in="bumps" surfaceScale="6" style="lighting-color: #c9c2b4">
        <feDistantLight azimuth="235" elevation="50"/>
      </feDiffuseLighting>
    </filter>
  </defs>
  <text filter="url(#stone)" x="120" y="82" font-size="64" font-weight="bold" text-anchor="middle">WOLF</text>
</svg>
```

**A sunset in rippling water**

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <filter id="ripple" filterUnits="userSpaceOnUse" x="0" y="66" width="240" height="54">
      <feTurbulence type="fractalNoise" baseFrequency="0.012 0.14" numOctaves="2" result="waves"/>
      <feDisplacementMap in="SourceGraphic" in2="waves" scale="22" xChannelSelector="R" yChannelSelector="G"/>
    </filter>
    <linearGradient id="dusk" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#2b2a5e"/>
      <stop offset="0.6" stop-color="#d9596c"/>
      <stop offset="1" stop-color="#ffc46b"/>
    </linearGradient>
    <g id="view">
      <rect fill="url(#dusk)" y="-20" width="240" height="86"/>
      <circle fill="#fff1c4" cx="120" cy="54" r="20"/>
      <polygon fill="#1b1a38" points="0,66 0,34 26,20 50,44 66,36 98,66"/>
      <polygon fill="#1b1a38" points="240,66 240,26 212,38 196,30 146,66"/>
    </g>
  </defs>
  <use href="#view"/>
  <rect fill="#7a3f63" y="66" width="240" height="54"/>
  <g filter="url(#ripple)">
    <use href="#view" transform="translate(0 132) scale(1 -1)"/>
    <rect fill="#10204a" fill-opacity="0.35" y="60" width="240" height="70"/>
  </g>
</svg>
```

**A gold sword**

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <filter id="metal" color-interpolation-filters="sRGB">
      <feGaussianBlur in="SourceAlpha" stdDeviation="3" result="round"/>
      <feSpecularLighting in="round" surfaceScale="5" specularConstant="1.1" specularExponent="18" style="lighting-color: #fff3c0" result="shine">
        <feDistantLight azimuth="235" elevation="42"/>
      </feSpecularLighting>
      <feComposite in="shine" in2="SourceAlpha" operator="in" result="shine"/>
      <feComposite in="SourceGraphic" in2="shine" operator="arithmetic" k2="1" k3="1"/>
    </filter>
  </defs>
  <g fill="#b8801f" filter="url(#metal)">
    <polygon points="84,46 206,46 228,60 206,74 84,74"/>
    <rect x="70" y="26" width="14" height="68" rx="6"/>
    <rect x="28" y="50" width="42" height="20"/>
    <circle cx="22" cy="60" r="13"/>
  </g>
</svg>
```

**An old map**

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <filter id="paper" color-interpolation-filters="sRGB">
      <feTurbulence type="fractalNoise" baseFrequency="0.04" numOctaves="4" seed="3" result="noise"/>
      <feDisplacementMap in="SourceGraphic" in2="noise" scale="14" xChannelSelector="R" yChannelSelector="G" result="torn"/>
      <feColorMatrix in="noise" values="0 0 0 0 0.35  0 0 0 0 0.2  0 0 0 0 0.05  0 0 0 2.2 -0.9" result="stains"/>
      <feComposite in="stains" in2="torn" operator="atop"/>
    </filter>
  </defs>
  <g filter="url(#paper)">
    <rect fill="#e2c58d" x="22" y="16" width="196" height="88"/>
    <path fill="none" stroke="#8a3a24" stroke-width="3" stroke-dasharray="9 7" d="M44 84 C80 40 110 96 140 62 S176 44 186 48"/>
    <path stroke="#8a3a24" stroke-width="5" d="M180 40 L196 56 M196 40 L180 56"/>
  </g>
</svg>
```

**A planet**

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <filter id="gas" color-interpolation-filters="sRGB">
      <feTurbulence type="fractalNoise" baseFrequency="0.008 0.06" numOctaves="4" seed="7"/>
      <feComponentTransfer>
        <feFuncR type="table" tableValues="0.1 0.95 1"/>
        <feFuncG type="table" tableValues="0.1 0.4 0.95"/>
        <feFuncB type="table" tableValues="0.3 0.35 0.6"/>
        <feFuncA type="linear" slope="0" intercept="1"/>
      </feComponentTransfer>
      <feComposite in2="SourceAlpha" operator="in"/>
    </filter>
    <radialGradient id="shade" cx="0.35" cy="0.3" r="0.75">
      <stop offset="0.4" stop-color="black" stop-opacity="0"/>
      <stop offset="1" stop-color="black" stop-opacity="0.85"/>
    </radialGradient>
  </defs>
  <circle filter="url(#gas)" cx="120" cy="60" r="48"/>
  <circle fill="url(#shade)" cx="120" cy="60" r="48"/>
  <path fill="none" stroke="#e8d6b0" stroke-width="4" d="M74 72 C40 88 52 98 104 84 S196 44 182 36 Q178 33 164 38"/>
</svg>
```

**A ghost of a wolf**

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <filter id="mist" x="-0.3" y="-0.3" width="1.6" height="1.6">
      <feTurbulence type="fractalNoise" baseFrequency="0.04 0.06" numOctaves="2" seed="5" result="air"/>
      <feDisplacementMap in="SourceGraphic" in2="air" scale="7" xChannelSelector="R" yChannelSelector="G" result="wisps"/>
      <feGaussianBlur in="wisps" stdDeviation="5" result="haze"/>
      <feMerge>
        <feMergeNode in="haze"/>
        <feMergeNode in="haze"/>
        <feMergeNode in="wisps"/>
      </feMerge>
    </filter>
  </defs>
  <g filter="url(#mist)">
    <path fill="#8fdcff" d="M120 112 L106 102 L98 86 L78 80 L86 62 L80 8 L104 32 Q120 26 136 32 L160 8 L154 62 L162 80 L142 86 L134 102 Z"/>
    <path fill="#3f8fb8" d="M87 24 L99 37 L91 50 Z M153 24 L141 37 L149 50 Z"/>
    <path fill="#e2f7ff" d="M120 110 L108 100 L104 82 L84 78 L98 68 L112 72 L120 60 L128 72 L142 68 L156 78 L136 82 L132 100 Z"/>
    <path fill="#0e2230" d="M97 56 L113 64 L101 67 Z M143 56 L127 64 L139 67 Z M112 95 H128 L120 104 Z"/>
  </g>
</svg>
```

</details>

**Each step does one small job,** and its name says which. These are all of them:

| To | Use |
|---|---|
| blur something | [feGaussianBlur](#fegaussianblur) |
| add a shadow or a glow in one step | [feDropShadow](#fedropshadow) |
| move something | [feOffset](#feoffset) |
| put pictures on top of each other | [feMerge](#femerge) |
| make a sheet of one colour | [feFlood](#feflood) |
| cut one picture to the shape of another | [feComposite](#fecomposite) |
| mix the colours of two pictures | [feBlend](#feblend) |
| make shapes fatter or thinner, or draw a line round them | [feMorphology](#femorphology) |
| turn a picture grey, old or another colour | [feColorMatrix](#fecolormatrix) |
| change red, green and blue separately | [feComponentTransfer](#fecomponenttransfer) |
| make clouds, stone, water or fire from nothing | [feTurbulence](#feturbulence) |
| bend a picture | [feDisplacementMap](#fedisplacementmap) |
| light a surface, such as stone | [feDiffuseLighting](#fediffuselighting-and-fespecularlighting) |
| add a shine, such as metal's | [feSpecularLighting](#fediffuselighting-and-fespecularlighting) |
| sharpen a picture, or find its edges | [feConvolveMatrix](#feconvolvematrix) |
| repeat a part of a picture | [feTile](#fetile) |
| bring in a picture from a file | [feImage](#feimage) |

Four CSS properties change how they look: [flood-color](#flood-color), [flood-opacity](#flood-opacity),
[lighting-color](#lighting-color) and [color-interpolation-filters](#color-interpolation-filters).

**Your stylesheet only reaches a drawing that's on your page as an [SvgElement](java.md#make-an-svgelement).** A background or an
icon is a picture, so your rules do nothing to the shapes in it. Put that drawing's CSS
[in the file itself](files.md#use-css-and-animations-in-a-file) instead.

**Many entries show the same thing in Java too.** There, `drawing` is your [SvgElement](java.md), and a shape you make is black until your
CSS gives it a colour, such as by its class.

---

## How a filter works

A filter is a list of **steps**. Each one takes a picture, changes it, and hands a new picture to the next. The smallest filter has
only one:

<p><img src="../../../images/svg/reference/filters/first.webp" alt="A pink potion with a cream outline, then the same potion, blurred" width="586"></p>

```xml
<svg class="card" viewBox="0 0 120 120">
  <defs>
    <filter id="soft">
      <feGaussianBlur stdDeviation="3"/>
    </filter>
  </defs>
  <g filter="url(#soft)" transform="translate(12 12) scale(0.8)">
    <path fill="#ff5e8a" d="M37 66 H83 L94 90 Q100 106 84 106 H36 Q20 106 26 90 Z"/>
    <path fill="none" stroke="#f4e9d8" stroke-width="6" stroke-linecap="round" stroke-linejoin="round"
        d="M46 14 H74 M50 14 V40 L26 90 Q20 106 36 106 H84 Q100 106 94 90 L70 40 V14"/>
  </g>
</svg>
```

```css
.card {
    width: 180px;
    height: 180px;
    background: #22262d;
}
```

The other pictures on this page use the same `.card`, unless they say so.

- **`<filter id="soft">`** holds the steps, and gives them a name. It goes in [defs](elements.md#defs), with everything else that's
  only there to be used.
- **`<feGaussianBlur …/>`** is the step. All their names start with `fe`, which is short for *filter effect*.
- **`filter="url(#soft)"`** puts it on the potion, just as `fill="url(#brew)"` puts a gradient on a shape. In a stylesheet, it's
  `filter: url(#soft)`.

**In Java,** a step is a `SvgFilterPrimitive`, and its attributes are written as they are in the SVG:

```java
SvgFilter soft = new SvgFilter().id("soft");
soft.append(new SvgFilterPrimitive("feGaussianBlur").attribute("stdDeviation", "3"));
drawing.append(soft);
```

### Join steps into an effect

One step is seldom enough for anything special. Here's a glow, one step at a time:

<p><img src="../../../images/svg/reference/filters/steps.webp" alt="A pink potion with a cream outline. Then a soft black blur of its shape, then the same blur in light blue, then the potion on top of the light blue blur, so it glows" width="880"></p>

```xml
<svg class="card" viewBox="0 0 120 120">
  <defs>
    <filter id="f" x="-0.3" y="-0.3" width="1.6" height="1.6">
      <feGaussianBlur in="SourceAlpha" stdDeviation="6" result="blurred"/>
      <feFlood flood-color="#6ec6ff"/>
      <feComposite in2="blurred" operator="in" result="glow"/>
      <feMerge>
        <feMergeNode in="glow"/>
        <feMergeNode in="glow"/>
        <feMergeNode in="SourceGraphic"/>
      </feMerge>
    </filter>
  </defs>
  <g filter="url(#f)" transform="translate(12 12) scale(0.8)">
    <path fill="#ff5e8a" d="M37 66 H83 L94 90 Q100 106 84 106 H36 Q20 106 26 90 Z"/>
    <path fill="none" stroke="#f4e9d8" stroke-width="6" stroke-linecap="round" stroke-linejoin="round"
        d="M46 14 H74 M50 14 V40 L26 90 Q20 106 36 106 H84 Q100 106 94 90 L70 40 V14"/>
  </g>
</svg>
```

Read the filter from the top:

1. **`feGaussianBlur` blurs the potion's shape.** `in="SourceAlpha"` says what it starts from, and `result="blurred"` gives
   what it makes a name.
2. **`feFlood` makes a sheet of blue,** and `feComposite` keeps only the part of it that's in `blurred`. So the blur turns
   blue. That's called `glow`.
3. **`feMerge` puts pictures on top of each other,** starting with the one at the back: the glow twice, so it's
   stronger, then the potion itself.

**What the last step makes is what players see.** That's why the second and third pictures have lost the potion: until
`feMerge` puts it back, only the glow is left.

### Choose what a step starts from

Every step can say what it uses with `in`. Steps that join two pictures have an `in2` too:

| `in` or `in2` | What it is |
|---|---|
| nothing written | what the step before made. For the first step, it's the drawing |
| `SourceGraphic` | the drawing, before any filter |
| `SourceAlpha` | the drawing's shape in solid black. It's what you want for shadows and glows |
| a name | what the step with that `result` made |

If you use a name that no earlier step has, you get what the step before made instead, and the log names the filter, the step
and the name. Capital letters have to match too.

### Give a glow more room

A filter only draws in a rectangle round the drawing, called its **region**. It normally reaches a tenth of the drawing's
size past each side, which can be too small for a glow:

<p><img src="../../../images/svg/reference/filters/region.webp" alt="Two glowing potions. The first one's glow is cut off in straight lines at the sides, and the second one's fades out softly all round" width="780"></p>

```xml
<filter id="f" x="-0.3" y="-0.3" width="1.6" height="1.6">
```

The numbers are parts of the drawing. `-0.3` starts three tenths of its width to the left of it, and `1.6` is wide enough
to reach three tenths past the other side.

- **With `filterUnits="userSpaceOnUse"`,** they're in the drawing's own units instead. Then write all four.
- **A step can have an `x`, `y`, `width` and `height` of its own,** which cut off only what that step makes. They're in the
  drawing's units, or parts of it with `primitiveUnits="objectBoundingBox"` on the filter.
- **A bigger region takes longer to draw,** so don't make it much bigger than the glow.
- **In Java,** it's `soft.region(-0.3f, -0.3f, 1.6f, 1.6f, false)`. With `true`, they're in the drawing's units.

---

## Use a filter on any element

`filter: url(#id)` works on any element on your page, not only on a drawing. Here's an ordinary card with a picture and
some text:

<p><img src="../../../images/svg/reference/filters/elements.webp" alt="A card with a picture of a moon gate and the words Moon gate. Then the same card with everything on it wavy, even its border. Then the same card in dark purple and yellow only" width="880"></p>

```css
.sign {
    filter: url(#wobble);
}
```

Put the SVG with the filter somewhere in the same app, as
[Cut or fade any element on your page](clipping-and-masks.md#cut-or-fade-any-element-on-your-page) does with a clip path. It
changes everything the element draws: its background, its border, and what's inside it. A filter works in the element's
pixels, so `stdDeviation="3"` is `3px`.

- **You can put several in a list,** and mix them with the CSS functions: `filter: url(#wobble) brightness(1.2)`.
- **It only changes how the element looks.** Players still click it where it was before.
- **[backdrop-filter](../../css/reference/images/filters.md#backdrop-filter) doesn't take one.** The log says
  `Unknown backdrop-filter function url() — ignored`. <!-- wrong -->
- **If there's no filter with that id,** the element looks as it did.

<details>
<summary>The two filters in these pictures</summary>

```xml
<svg class="tools" viewBox="0 0 1 1">
  <defs>
    <filter id="wobble">
      <feTurbulence type="fractalNoise" baseFrequency="0.03" numOctaves="2" result="noise"/>
      <feDisplacementMap in="SourceGraphic" in2="noise" scale="18" xChannelSelector="R" yChannelSelector="G"/>
    </filter>
    <filter id="print" color-interpolation-filters="sRGB">
      <feColorMatrix type="saturate" values="0"/>
      <feComponentTransfer>
        <feFuncR type="table" tableValues="0.1 1"/>
        <feFuncG type="table" tableValues="0.05 0.85"/>
        <feFuncB type="table" tableValues="0.3 0.5"/>
      </feComponentTransfer>
    </filter>
  </defs>
</svg>
```

</details>

---

## Blur, move and add shadows

### feGaussianBlur

Blurs its picture. `stdDeviation` says how far the blur spreads, in the drawing's units. With two numbers, the first is
sideways and the second is up and down:

<p><img src="../../../images/svg/reference/filters/blur.webp" alt="Four blurred potions: a little, a lot, smeared sideways, and smeared up and down" width="880"></p>

```xml
<filter id="f">
  <feGaussianBlur stdDeviation="2"/>
</filter>
```

A blur reaches about three times `stdDeviation` past the drawing, so `6` needs about `18` units of room.

---

### feDropShadow

Adds a shadow behind its picture. `dx` moves the shadow right, `dy` moves it down, and `stdDeviation` blurs it. All
three are `2` if you leave them out. Its colour is its [flood-color](#flood-color):

<p><img src="../../../images/svg/reference/filters/drop-shadow.webp" alt="Three potions: one with a soft shadow below it, one with a sharp black copy below and to the right, and one with a light blue glow" width="880"></p>

```xml
<filter id="f" x="-0.3" y="-0.3" width="1.6" height="1.6">
  <feDropShadow dx="0" dy="6" stdDeviation="4"/>
</filter>
```

With no `dx` or `dy` to move it, the shadow is a glow.

---

### feOffset

Moves its picture: `dx` to the right and `dy` down. Negative numbers go the other way. By itself that's not much use, but
two tinted copies make a broken-screen effect:

<p><img src="../../../images/svg/reference/filters/offset.webp" alt="A potion near the lower right of its card, then a potion split into a red copy on the left and a light blue copy on the right" width="586"></p>

<details>
<summary>The filter in the second picture</summary>

```xml
<svg class="card" viewBox="0 0 120 120">
  <defs>
    <filter id="f" x="-0.3" y="-0.3" width="1.6" height="1.6">
      <feOffset in="SourceGraphic" dx="-7" dy="0" result="left"/>
      <feColorMatrix in="left" values="1 0 0 0 0  0 0 0 0 0  0 0 0 0 0  0 0 0 0.8 0" result="red"/>
      <feOffset in="SourceGraphic" dx="7" dy="0" result="right"/>
      <feColorMatrix in="right" values="0 0 0 0 0  0 1 0 0 0  0 0 1 0 0  0 0 0 0.8 0" result="cyan"/>
      <feBlend in="red" in2="cyan" mode="screen"/>
    </filter>
  </defs>
  <g filter="url(#f)" transform="translate(12 12) scale(0.8)">
    <path fill="#ff5e8a" d="M37 66 H83 L94 90 Q100 106 84 106 H36 Q20 106 26 90 Z"/>
    <path fill="none" stroke="#f4e9d8" stroke-width="6" stroke-linecap="round" stroke-linejoin="round"
        d="M46 14 H74 M50 14 V40 L26 90 Q20 106 36 106 H84 Q100 106 94 90 L70 40 V14"/>
  </g>
</svg>
```

</details>

---

## Put pictures together

### feMerge

Puts pictures on top of each other. Each `feMergeNode` names one with `in`, and the last one is on top. [The glow at the top
of this page](#join-steps-into-an-effect) uses it, and so do the neon sign and the sticker.

---

### feFlood

Fills the filter's region with one colour, its [flood-color](#flood-color). Most filters then cut it to a shape with
`feComposite`, as [the glow](#join-steps-into-an-effect) does.

---

### feComposite

Joins two pictures by where each one is. Here, `in` is a blue square and `in2` is a pink circle:

<p><img src="../../../images/svg/reference/filters/composite.webp" alt="Six cards with a blue square over the lower right of a pink circle. Both whole, only the blue overlap, only the blue outside the circle, the circle with the overlap in blue, both without the overlap, and both with a bright overlap" width="880"></p>

```xml
<svg class="card" viewBox="0 0 120 120">
  <defs>
    <filter id="f" filterUnits="userSpaceOnUse" x="0" y="0" width="120" height="120" color-interpolation-filters="sRGB">
      <feFlood flood-color="#6ec6ff" x="55" y="50" width="55" height="60" result="square"/>
      <feComposite in="square" in2="SourceGraphic" operator="in"/>
    </filter>
  </defs>
  <circle fill="#ff5e8a" cx="50" cy="50" r="36" filter="url(#f)"/>
</svg>
```

| `operator` | What's left |
|---|---|
| `over` | both, with `in` on top. It's what you get if you leave `operator` out |
| `in` | the part of `in` that's inside `in2` |
| `out` | the part of `in` that's outside `in2` |
| `atop` | all of `in2`, with the part of `in` that's inside it on top |
| `xor` | both, without the part where they overlap |
| `lighter` | both, with their colours added where they overlap |
| `arithmetic` | a sum of the two. `k2` is how much of `in` to use and `k3` how much of `in2`. `k1` is how much of the two multiplied, and `k4` is added to everything. All four are `0` if you leave them out |

The gold sword at the top uses `arithmetic` with `k2="1" k3="1"`, which adds the shine to the gold.

---

### feBlend

Puts `in` on top of `in2`, and mixes their colours. Here, `in` is a blue band down the middle:

<p><img src="../../../images/svg/reference/filters/blend.webp" alt="Brown, pink and green stripes with an upright band down the middle: solid blue, then darker than the stripes, then lighter than them, then in inverted colours" width="880"></p>

```xml
<svg class="card" viewBox="0 0 120 120">
  <defs>
    <filter id="f" filterUnits="userSpaceOnUse" x="0" y="0" width="120" height="120" color-interpolation-filters="sRGB">
      <feFlood flood-color="#6ec6ff" x="30" y="0" width="60" height="120" result="light"/>
      <feBlend in="light" in2="SourceGraphic" mode="multiply"/>
    </filter>
  </defs>
  <g filter="url(#f)">
    <rect fill="#c98f4a" width="120" height="40"/>
    <rect fill="#d9596c" y="40" width="120" height="40"/>
    <rect fill="#2f5a41" y="80" width="120" height="40"/>
  </g>
</svg>
```

`mode` takes the same names as [mix-blend-mode](../../css/reference/images/blend-modes.md), which has a picture of each one.
It's `normal` if you leave it out.

---

## Make shapes fatter or thinner

### feMorphology

`dilate` makes everything thicker and `erode` makes it thinner, by `radius` units on each side:

<p><img src="../../../images/svg/reference/filters/morphology.webp" alt="A potion with a very thick outline, a potion with a thin outline, and a normal potion with a yellow line all round it" width="880"></p>

It's how to draw a line round a whole drawing, as the third picture does: make a fat copy of its shape, colour it, and put
the drawing on top.

```xml
<svg class="card" viewBox="0 0 120 120">
  <defs>
    <filter id="f" x="-0.3" y="-0.3" width="1.6" height="1.6">
      <feMorphology in="SourceAlpha" operator="dilate" radius="4" result="fat"/>
      <feFlood flood-color="#ffd257"/>
      <feComposite in2="fat" operator="in" result="outline"/>
      <feMerge>
        <feMergeNode in="outline"/>
        <feMergeNode in="SourceGraphic"/>
      </feMerge>
    </filter>
  </defs>
  <g filter="url(#f)" transform="translate(12 12) scale(0.8)">
    <path fill="#ff5e8a" d="M37 66 H83 L94 90 Q100 106 84 106 H36 Q20 106 26 90 Z"/>
    <path fill="none" stroke="#f4e9d8" stroke-width="6" stroke-linecap="round" stroke-linejoin="round"
        d="M46 14 H74 M50 14 V40 L26 90 Q20 106 36 106 H84 Q100 106 94 90 L70 40 V14"/>
  </g>
</svg>
```

`operator` is `dilate` if you leave it out. `radius` can have two numbers, for sideways and up and down.

---

## Change the colours

### feColorMatrix

Changes every colour in the same way. `type` says how, and `values` says how much:

<p><img src="../../../images/svg/reference/filters/colour-matrix.webp" alt="A sunset over mountains and a green field, six times: as it is, in greys, in very strong colours, with its colours turned to greens and blues, with red and blue swapped, and in old brown" width="880"></p>

```xml
<filter id="f" color-interpolation-filters="sRGB">
  <feColorMatrix type="saturate" values="0"/>
</filter>
```

| `type` | What it does | `values` |
|---|---|---|
| `saturate` | makes colours stronger or weaker | one number: `0` is grey, `1` changes nothing, and more than `1` is stronger |
| `hueRotate` | turns every colour round the colour wheel | one number, in degrees |
| `luminanceToAlpha` | makes bright parts solid black and dark parts see-through | none |
| `matrix` | works out each new colour from the old one. It's what you get if you leave `type` out | 20 numbers |

#### Read a colour matrix

Every colour is made of four numbers from `0` to `1`: how much **red**, **green** and **blue** it has, and its **alpha**, which is how solid
it is. A matrix is a table that says how to make the new four from the old four. This is the one that swaps red and blue:

```xml
<feColorMatrix type="matrix" values="0 0 1 0 0
                                     0 1 0 0 0
                                     1 0 0 0 0
                                     0 0 0 1 0"/>
```

| | × old red | × old green | × old blue | × old alpha | then add |
|---|---|---|---|---|---|
| **new red** | 0 | 0 | **1** | 0 | 0 |
| **new green** | 0 | **1** | 0 | 0 | 0 |
| **new blue** | **1** | 0 | 0 | 0 | 0 |
| **new alpha** | 0 | 0 | 0 | **1** | 0 |

Read one row at a time. The first says *"the new red is all of the old blue, and nothing else"*. So the sunset's yellow, `#ffc46b`,
which has the most red and the least blue, becomes `#6bc4ff`, a light blue.

A row can mix them, too. `0.5 0.5 0 0 0` makes the new red from half the old red and half the old green. That's how the sepia one
works: each of its rows mixes all three colours, so the whole picture ends up in browns.

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <filter id="f" color-interpolation-filters="sRGB">
      <feColorMatrix type="matrix" values="0.39 0.77 0.19 0 0  0.35 0.69 0.17 0 0  0.27 0.53 0.13 0 0  0 0 0 1 0"/>
    </filter>
  </defs>
  <g filter="url(#f)">
    <rect fill="#2b2a5e" width="240" height="120"/>
    <rect fill="#d9596c" y="36" width="240" height="22"/>
    <rect fill="#ffc46b" y="58" width="240" height="18"/>
    <circle fill="#fff1c4" cx="120" cy="56" r="18"/>
    <polygon fill="#1b1a38" points="0,80 40,34 74,68 104,42 140,72 180,30 240,80"/>
    <rect fill="#3f8a5a" y="80" width="240" height="40"/>
  </g>
</svg>
```

If there aren't exactly 20 numbers, nothing changes. New lines and spaces between them don't matter.

---

### feComponentTransfer

Changes red, green, blue and alpha one at a time, with a `feFuncR`, `feFuncG`, `feFuncB` and `feFuncA` inside it. In these
pictures, the first three are the same:

<p><img src="../../../images/svg/reference/filters/transfer.webp" alt="A sunset over mountains, four times: much brighter, darker with strong colours, in a few flat colours, and with every colour inverted" width="880"></p>

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <filter id="f" color-interpolation-filters="sRGB">
      <feComponentTransfer>
        <feFuncR type="discrete" tableValues="0 0.5 1"/>
        <feFuncG type="discrete" tableValues="0 0.5 1"/>
        <feFuncB type="discrete" tableValues="0 0.5 1"/>
      </feComponentTransfer>
    </filter>
  </defs>
  <g filter="url(#f)">
    <rect fill="#2b2a5e" width="240" height="120"/>
    <rect fill="#d9596c" y="36" width="240" height="22"/>
    <rect fill="#ffc46b" y="58" width="240" height="18"/>
    <circle fill="#fff1c4" cx="120" cy="56" r="18"/>
    <polygon fill="#1b1a38" points="0,80 40,34 74,68 104,42 140,72 180,30 240,80"/>
    <rect fill="#3f8a5a" y="80" width="240" height="40"/>
  </g>
</svg>
```

`0` is none of that colour and `1` is all of it.

| `type` | What it does | Its attributes |
|---|---|---|
| `linear` | multiplies by `slope`, then adds `intercept` | `slope` is `1` and `intercept` is `0` if you leave them out |
| `gamma` | darkens the middle colours with an `exponent` above `1`, and lightens them below it. Black and white stay | `exponent` and `amplitude` are `1`, and `offset` is `0` |
| `discrete` | uses only the values in `tableValues`. With `0 0.5 1`, each colour has three steps | `tableValues` |
| `table` | fades smoothly between the values in `tableValues`. `1 0` turns none into all, so it inverts | `tableValues` |
| `identity` | changes nothing, as leaving that `feFunc` out does | |

---

## Make and use noise

### feTurbulence

Makes a cloudy pattern from nothing. It's the start of stone, water, fire, paper and mist. Here it's in one colour, so you
can see its shape:

<p><img src="../../../images/svg/reference/filters/turbulence.webp" alt="Six cream and dark patterns: big soft clouds, small specks, long flat streaks, clouds with fine detail in them, different big clouds, and a net of thin bright veins" width="880"></p>

```xml
<svg class="card" viewBox="0 0 120 120">
  <defs>
    <filter id="f" filterUnits="userSpaceOnUse" x="0" y="0" width="120" height="120">
      <feTurbulence type="fractalNoise" baseFrequency="0.03" numOctaves="4"/>
      <feColorMatrix values="0 0 0 0 0.95  0 0 0 0 0.9  0 0 0 0 0.75  2 0 0 0 -0.5"/>
    </filter>
  </defs>
  <rect width="120" height="120" filter="url(#f)"/>
</svg>
```

| Attribute | What it does | If you leave it out |
|---|---|---|
| `baseFrequency` | how small the pattern is. `0.03` makes a new patch about every 33 units (1 ÷ 0.03), and `0.12` about every 8. With two numbers, the first is sideways and the second up and down | `0`, which has no pattern |
| `numOctaves` | how many layers of finer detail to add. Each one takes longer to draw, and more than `4` is hard to see | `1` |
| `seed` | which pattern to make. Any other number gives another one | `0` |
| `type` | `fractalNoise` is soft, like clouds. `turbulence` has veins, like marble or fire | `turbulence` |
| `stitchTiles` | `stitch` makes its opposite edges match, for `feTile` | they don't |

**Noise has red, green, blue and alpha that are all different,** so by itself it looks like a see-through rainbow. Pick one
of them with `feColorMatrix`, as this one does, or use two of them to bend a picture, as the next step does.

**The last picture has a matrix of its own.** The veins of `turbulence` are where its colours are weakest, so this one turns them the
other way round to make them bright:

```xml
<feTurbulence type="turbulence" baseFrequency="0.03" numOctaves="3"/>
<feColorMatrix values="0 0 0 0 0.95  0 0 0 0 0.9  0 0 0 0 0.75  -5 0 0 0 1.1"/>
```

---

### feDisplacementMap

Bends the picture in `in`, by the colours of the picture in `in2`. With noise, everything wobbles:

<p><img src="../../../images/svg/reference/filters/displacement.webp" alt="Four potions: straight, slightly wavy, badly bent, and torn into wisps" width="880"></p>

```xml
<svg class="card" viewBox="0 0 120 120">
  <defs>
    <filter id="f" x="-0.3" y="-0.3" width="1.6" height="1.6">
      <feTurbulence type="fractalNoise" baseFrequency="0.04" numOctaves="2" result="noise"/>
      <feDisplacementMap in="SourceGraphic" in2="noise" scale="8" xChannelSelector="R" yChannelSelector="G"/>
    </filter>
  </defs>
  <g filter="url(#f)" transform="translate(12 12) scale(0.8)">
    <path fill="#ff5e8a" d="M37 66 H83 L94 90 Q100 106 84 106 H36 Q20 106 26 90 Z"/>
    <path fill="none" stroke="#f4e9d8" stroke-width="6" stroke-linecap="round" stroke-linejoin="round"
        d="M46 14 H74 M50 14 V40 L26 90 Q20 106 36 106 H84 Q100 106 94 90 L70 40 V14"/>
  </g>
</svg>
```

Each point of the picture is moved by the colour the noise has there. `xChannelSelector="R"` moves it sideways by the noise's red,
and `yChannelSelector="G"` moves it up or down by its green. Half red doesn't move it, more moves it one way, and less
the other.

- **`scale` is the most it can move,** from one end to the other, in the drawing's units. `scale="8"` moves a point up to `4`
  units either way.
- **Write both channel selectors.** If you leave one out, it uses alpha.

---

## Light a drawing

### feDiffuseLighting and feSpecularLighting

These pretend the picture is a surface with hills, and shine a light on it. Solid parts are high and see-through parts are
low, so blur the shape first to give it round sides:

<p><img src="../../../images/svg/reference/filters/lighting.webp" alt="Four gold stars: lit from the top left, lit by a lamp just above its middle, lit by a round spotlight on one part, and a flat gold star with white shine along its upper left edges" width="880"></p>

- **`feDiffuseLighting`** makes a dull surface, such as stone. It's solid everywhere, so cut it to your shape afterwards.
- **`feSpecularLighting`** makes only the shine, for you to put on top of the drawing.

```xml
<svg class="card" viewBox="0 0 120 120">
  <defs>
    <filter id="f">
      <feGaussianBlur in="SourceAlpha" stdDeviation="4" result="round"/>
      <feSpecularLighting in="round" surfaceScale="6" specularExponent="20" style="lighting-color: white" result="lit">
        <feDistantLight azimuth="225" elevation="45"/>
      </feSpecularLighting>
      <feComposite in="lit" in2="SourceAlpha" operator="in" result="shine"/>
      <feMerge>
        <feMergeNode in="SourceGraphic"/>
        <feMergeNode in="shine"/>
      </feMerge>
    </filter>
  </defs>
  <path fill="#b8801f" filter="url(#f)" d="M60 10 L74 44 L110 46 L82 70 L92 106 L60 86 L28 106 L38 70 L10 46 L46 44 Z"/>
</svg>
```

| Attribute | What it does | If you leave it out |
|---|---|---|
| `surfaceScale` | how tall the hills are | `1` |
| `diffuseConstant` or `specularConstant` | how bright the light is | `1` |
| `specularExponent` | how small and sharp the shine is. `5` is like wax and `40` like metal | `1` |

**Its light's colour is [lighting-color](#lighting-color).** Each one needs one light inside it:

| Light | What it's like | Its attributes |
|---|---|---|
| `feDistantLight` | the sun: the same everywhere | `azimuth` is the direction it comes from, in degrees: `0` is the right, `90` the bottom, `180` the left and `270` the top. `elevation` is how high it is: `0` is level with the drawing and `90` is straight above |
| `fePointLight` | a lamp close to the drawing | `x`, `y`, and `z`, which is how far above the drawing it is |
| `feSpotLight` | a torch that points at one place | the same three, then `pointsAtX`, `pointsAtY` and `pointsAtZ`. `limitingConeAngle` is how wide its beam is, in degrees from its middle, and `specularExponent` makes the middle brighter |

With no light inside it, the step is left out, and the log has a warning.

---

## Sharpen, repeat, and use a picture

### feConvolveMatrix

Works out each pixel from the ones around it, which can sharpen a picture or find its edges. These are three times their
real size, so you can see the pixels:

<p><img src="../../../images/svg/reference/filters/convolve.webp" alt="A sunset over mountains, four times: as it is, with crisper edges, with raised edges like stamped metal, and with only thin lines where colours meet" width="880"></p>

```xml
<filter id="f" color-interpolation-filters="sRGB">
  <feConvolveMatrix kernelMatrix="0 -1 0  -1 5 -1  0 -1 0"/>
</filter>
```

**`kernelMatrix` is a small grid of numbers, three by three.** The middle one is the pixel itself, and the rest are the ones round
it. Each is multiplied by its number, and they're all added up. Here, the pixel counts five times, and the four beside it
are taken away once each.

| The look | `kernelMatrix` |
|---|---|
| Sharper | `0 -1 0  -1 5 -1  0 -1 0` |
| Stamped metal | `-2 -1 0  -1 1 1  0 1 2` |
| Edges only | `-1 -1 -1  -1 8 -1  -1 -1 -1`, with `preserveAlpha="true"` so it stays solid |

- **`order="5"`** makes the grid five by five. It can be `64` by `64` at most. If it's bigger, or the numbers don't
  fill it exactly, nothing is drawn.
- **The sum is divided by `divisor`.** If you leave it out, that's all the numbers added up, or `1` if they add up to `0`.
- **`bias`** is added to the result.

---

### feTile

Repeats one part of a picture over the whole region. The step before it needs a `width` and `height`, which say how big the
part is:

<p><img src="../../../images/svg/reference/filters/tile.webp" alt="One small yellow square in the corner of a card, then a purple circle covered in evenly spaced yellow squares" width="586"></p>

```xml
<svg class="card" viewBox="0 0 120 120">
  <defs>
    <filter id="f" filterUnits="userSpaceOnUse" x="0" y="0" width="120" height="120">
      <feFlood flood-color="#ffd257" x="0" y="0" width="14" height="14" result="gold"/>
      <feOffset in="gold" x="0" y="0" width="28" height="28" result="tile"/>
      <feTile in="tile" result="tiles"/>
      <feComposite in="tiles" in2="SourceGraphic" operator="atop"/>
    </filter>
  </defs>
  <circle fill="#b04fd6" cx="60" cy="60" r="52" filter="url(#f)"/>
</svg>
```

To repeat a drawing inside a shape, a [pattern](gradients-and-patterns.md#pattern-repeat-a-drawing) is simpler.

---

### feImage

Brings in a picture, such as a texture from your mod:

<p><img src="../../../images/svg/reference/filters/image.webp" alt="A gold crest with a potion on top of it, then a potion shape filled with the crest's picture" width="586"></p>

```xml
<svg class="card" viewBox="0 0 120 120">
  <defs>
    <filter id="f" x="-0.3" y="-0.3" width="1.6" height="1.6">
      <feImage href="mymod:textures/gui/crest.png" preserveAspectRatio="xMidYMid slice" result="crest"/>
      <feComposite in="crest" in2="SourceAlpha" operator="in"/>
    </filter>
  </defs>
  <g filter="url(#f)" transform="translate(12 12) scale(0.8)">
    <path fill="#ff5e8a" d="M37 66 H83 L94 90 Q100 106 84 106 H36 Q20 106 26 90 Z"/>
    <path fill="none" stroke="#f4e9d8" stroke-width="6" stroke-linecap="round" stroke-linejoin="round"
        d="M46 14 H74 M50 14 V40 L26 90 Q20 106 36 106 H84 Q100 106 94 90 L70 40 V14"/>
  </g>
</svg>
```

- **`href`** takes a picture's path, a `data:` address, or `#` and the id of something in the same drawing. A web address
  draws nothing.
- **It fills the filter's region,** as big as it can be without cutting anything off.
  [preserveAspectRatio](files.md#fit-a-file-into-its-element) changes that, as it does for an `svg`.

---

## flood-color

Sets the colour of a [feFlood](#feflood) or a [feDropShadow](#fedropshadow).

<p><img src="../../../images/svg/reference/filters/flood-color.webp" alt="Three potions with a glow behind them: black, light blue, and yellow" width="880"></p>

```xml
<svg class="card" viewBox="0 0 120 120">
  <defs>
    <filter id="f" x="-0.3" y="-0.3" width="1.6" height="1.6">
      <feDropShadow class="glow" dx="0" dy="0" stdDeviation="7"/>
    </filter>
  </defs>
  <g filter="url(#f)" transform="translate(12 12) scale(0.8)">
    <path fill="#ff5e8a" d="M37 66 H83 L94 90 Q100 106 84 106 H36 Q20 106 26 90 Z"/>
    <path fill="none" stroke="#f4e9d8" stroke-width="6" stroke-linecap="round" stroke-linejoin="round"
        d="M46 14 H74 M50 14 V40 L26 90 Q20 106 36 106 H84 Q100 106 94 90 L70 40 V14"/>
  </g>
</svg>
```

```css
.glow {
    flood-color: #6ec6ff;
}
```

It can change smoothly, so a glow can charge up:

<p><img src="../../../images/svg/reference/filters/glow-moves.webp" alt="A potion's glow grows from a faint blue to a strong pink, then fades back, over and over" width="480"></p>

```css
.card {
    width: 240px;
    height: 240px;
    background: #22262d;
}

.glow {
    animation: charge 3s ease-in-out infinite;
}

@keyframes charge {
    0%, 100% { flood-color: #6ec6ff; flood-opacity: 0.15; }
    50% { flood-color: #ff5e8a; flood-opacity: 1; }
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| A colour | is the shadow's or the sheet's colour | `flood-color: #6ec6ff` |
| `currentcolor` | uses the step's own [color](../../css/reference/text/effects.md#color), which it gets from the elements it's in | `flood-color: currentcolor` |

**How it combines:** if the colour is see-through, that and [flood-opacity](#flood-opacity) multiply. To choose a step by its type,
write its name in lowercase: `fedropshadow`.

**Default:** `black` · **Inherited:** no · **Animates:** yes

---

## flood-opacity

Makes the colour of a [feFlood](#feflood) or a [feDropShadow](#fedropshadow) see-through.

<p><img src="../../../images/svg/reference/filters/flood-opacity.webp" alt="Three potions: with a strong blue glow, with a fainter one, and with none" width="880"></p>

The drawing is the same as [flood-color's](#flood-color), with a blue glow:

```css
.glow {
    flood-color: #6ec6ff;
    flood-opacity: 0.5;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| A number from `0` to `1` | `1` is solid, and `0` can't be seen | `flood-opacity: 0.5` |

**How it combines:** it multiplies with a see-through [flood-color](#flood-color). On a shadow, it doesn't change the drawing in
front.

**Default:** `1` · **Inherited:** no · **Animates:** yes

---

## lighting-color

Sets the colour of the light in [feDiffuseLighting and feSpecularLighting](#fediffuselighting-and-fespecularlighting).

<p><img src="../../../images/svg/reference/filters/lighting-color.webp" alt="Three stars with raised edges, lit from the top left: in white, in gold and in light blue light" width="880"></p>

```xml
<svg class="card" viewBox="0 0 120 120">
  <defs>
    <filter id="f">
      <feGaussianBlur in="SourceAlpha" stdDeviation="4" result="round"/>
      <feDiffuseLighting class="lamp" in="round" surfaceScale="6" result="lit">
        <feDistantLight azimuth="225" elevation="45"/>
      </feDiffuseLighting>
      <feComposite in="lit" in2="SourceAlpha" operator="in"/>
    </filter>
  </defs>
  <path filter="url(#f)" d="M60 10 L74 44 L110 46 L82 70 L92 106 L60 86 L28 106 L38 70 L10 46 L46 44 Z"/>
</svg>
```

```css
.lamp {
    lighting-color: #ffd257;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| A colour | is the light's colour. How see-through it is doesn't matter | `lighting-color: #ffd257` |

**How it combines:**

- **It goes on the lighting step,** not on the light inside it.
- **It works as an attribute too,** such as `lighting-color="gold"`. A rule in your stylesheet wins over it.

**Default:** `white` · **Inherited:** no · **Animates:** yes

---

## color-interpolation-filters

Chooses how a filter's steps mix colours.

A filter blurs by mixing each pixel with the ones round it. Here, red and green are blurred into each other. `linearrgb`
mixes them as light, so the middle is bright. `srgb` mixes the numbers in the colours, so it's darker:

<p><img src="../../../images/svg/reference/filters/interpolation.webp" alt="Two cards that are red on the left and green on the right, blurred together. The first is a bright yellow where they meet, and the second a dark olive" width="880"></p>

```xml
<svg class="card" viewBox="0 0 240 94">
  <defs>
    <filter id="f" filterUnits="userSpaceOnUse" x="0" y="0" width="240" height="94">
      <feGaussianBlur stdDeviation="16 0"/>
    </filter>
  </defs>
  <g filter="url(#f)">
    <rect fill="#ff2a2a" width="120" height="94"/>
    <rect fill="#00d060" x="120" width="120" height="94"/>
  </g>
</svg>
```

```css
.card {
    width: 280px;
    height: 110px;
    background: #22262d;
}

filter {
    color-interpolation-filters: srgb;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `linearrgb` | mixes light, as a real lens does | `color-interpolation-filters: linearrgb` |
| `srgb` or `auto` | mixes the numbers in the colours, as the CSS filter functions do | `color-interpolation-filters: srgb` |

**How it combines:**

- **If the colours look paler than you asked for, use `srgb`.** The numbers in `feColorMatrix` and `feComponentTransfer` mean
  different things in each one, and most examples you'll find are written for `srgb`.
- **As an attribute, it's written `color-interpolation-filters="sRGB"`.** On the `filter`, it's for every step. On one step, it's
  only for that one.

**Default:** `linearrgb` · **Inherited:** yes · **Animates:** no
