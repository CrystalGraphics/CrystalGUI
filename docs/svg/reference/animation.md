---
title: SVG animation
description: How to make a drawing move with CSS, or with animations written inside the drawing itself.
sidebar_position: 8
kind: reference
---

# SVG animation

<!-- remake: python tools/studio/studio.py take svg/reference/animation -->

Every shape in an SVG can move by itself. A flame can flicker, a boat can follow the waves, and a line can draw itself
across a map:

<p><img src="../../../images/svg/reference/animation/made.webp" alt="Six moving cards: a boat bobbing on waves, a flickering campfire, a house while day turns to night and back, a dot that draws a path to a treasure's cross, an eye that looks around and blinks, and two gears turning together" width="880"></p>

There are three ways to do it:

| | Write it in | Use it when |
|---|---|---|
| [CSS](#move-a-drawing-with-css) | your page's stylesheet, or a `<style>` in the drawing | you know CSS animations already. It's the best choice for most drawings on your page |
| [Animation elements](#animate-change-one-value) | the drawing itself, inside the shape that moves | the drawing should bring its animation with it, one part should wait for another, or something follows a path |
| [Java](java.md#move-a-drawing-from-java) | your page's class | it depends on your app, such as how full a tank is |

All six pictures above use animation elements, and they work the same in an
[SvgElement](java.md) and in an [svg file](files.md).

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

**A boat on the waves**

```xml
<svg class="card" viewBox="0 0 240 120">
  <rect fill="#1d3557" width="240" height="120"/>
  <circle fill="#fff1c4" cx="196" cy="28" r="12"/>
  <g>
    <path fill="#f4e9d8" d="M4 -10 V-52 L34 -16 Z M0 -10 V-44 L-24 -16 Z"/>
    <path fill="#8a5a2b" d="M-32 -8 H38 L26 8 H-20 Z"/>
    <animateMotion path="M100 78 Q120 66 140 78 T180 78 Q160 90 140 78 T100 78 Z" dur="4s" repeatCount="indefinite"/>
  </g>
  <path fill="#457b9d" d="M-80 84 Q-60 70 -40 84 T0 84 T40 84 T80 84 T120 84 T160 84 T200 84 T240 84 T280 84 V120 H-80 Z">
    <animateTransform attributeName="transform" type="translate" from="0" to="80" dur="4s" repeatCount="indefinite"/>
  </path>
</svg>
```

**A campfire**

```xml
<svg class="card" viewBox="0 0 240 120">
  <path fill="#5c3b22" d="M78 96 L160 108 L158 116 L76 104 Z M162 96 L80 108 L82 116 L164 104 Z"/>
  <path fill="#ff7a2f">
    <animate attributeName="d" dur="2s" repeatCount="indefinite" values="M120 102 C84 102 88 70 104 56 C106 66 112 66 112 52 C112 36 122 26 126 14 C130 36 150 48 152 72 C154 92 144 102 120 102 Z;M120 102 C84 102 82 76 98 52 C104 64 114 60 110 44 C108 30 116 28 114 8 C132 30 146 52 154 66 C160 90 144 102 120 102 Z;M120 102 C84 102 90 66 108 60 C104 70 114 70 116 54 C118 40 130 34 134 20 C136 40 156 46 150 76 C150 94 144 102 120 102 Z;M120 102 C84 102 88 70 104 56 C106 66 112 66 112 52 C112 36 122 26 126 14 C130 36 150 48 152 72 C154 92 144 102 120 102 Z"/>
  </path>
  <path fill="#ffd257">
    <animate attributeName="d" dur="1s" repeatCount="indefinite" values="M120 102 C102 102 104 84 114 74 C116 80 122 76 122 62 C132 74 138 82 136 90 C134 98 130 102 120 102 Z;M120 102 C102 102 100 88 110 70 C114 80 120 72 116 56 C130 70 140 84 136 92 C134 98 130 102 120 102 Z;M120 102 C102 102 104 84 114 74 C116 80 122 76 122 62 C132 74 138 82 136 90 C134 98 130 102 120 102 Z"/>
  </path>
</svg>
```

**Day and night**

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <clipPath id="view"><rect width="240" height="120"/></clipPath>
  </defs>
  <g clip-path="url(#view)">
    <rect width="240" height="120">
      <animate attributeName="fill" values="#6ec6ff;#6ec6ff;#e8896a;#14183a;#14183a;#e8896a;#6ec6ff" dur="4s" repeatCount="indefinite"/>
    </rect>
    <g>
      <circle fill="#ffd257" cx="120" cy="34" r="14"/>
      <circle fill="#f4e9d8" cx="120" cy="190" r="12"/>
      <animateTransform attributeName="transform" type="rotate" from="0 120 112" to="360 120 112" dur="4s" repeatCount="indefinite"/>
    </g>
    <path fill="#2f5a41" d="M0 96 Q60 70 120 90 T240 84 V120 H0 Z"/>
    <path fill="#5c4526" d="M96 92 V68 H132 V92 Z M90 70 L114 50 L138 70 Z"/>
    <rect x="108" y="74" width="12" height="12">
      <animate attributeName="fill" values="#3a2a1c;#3a2a1c;#ffd257;#ffd257;#ffd257;#3a2a1c;#3a2a1c" dur="4s" repeatCount="indefinite"/>
    </rect>
  </g>
</svg>
```

**The way to the treasure**

```xml
<svg class="card" viewBox="0 0 240 120">
  <rect fill="#e2c58d" width="240" height="120"/>
  <path fill="#c9a46a" d="M150 20 L168 48 H132 Z M176 26 L190 48 H162 Z M34 84 Q50 74 66 84 T98 84 V90 H34 Z"/>
  <path fill="none" stroke="#8a3a24" stroke-width="4" stroke-linecap="round" pathLength="100" stroke-dasharray="100" d="M24 40 C70 10 90 80 130 70 S190 60 206 92">
    <animate attributeName="stroke-dashoffset" values="100;0;0" keyTimes="0;0.7;1" dur="4s" repeatCount="indefinite"/>
  </path>
  <path fill="none" stroke="#a8263a" stroke-width="6" stroke-linecap="round" d="M196 82 L216 102 M216 82 L196 102" opacity="0">
    <animate attributeName="opacity" values="0;0;1;1" keyTimes="0;0.68;0.74;1" dur="4s" repeatCount="indefinite"/>
  </path>
  <circle fill="#1d3557" r="7">
    <animateMotion path="M24 40 C70 10 90 80 130 70 S190 60 206 92" keyPoints="0;1;1" keyTimes="0;0.7;1" calcMode="linear" dur="4s" repeatCount="indefinite"/>
  </circle>
</svg>
```

**A watching eye**

```xml
<svg class="card" viewBox="0 0 240 120">
  <path fill="#f4e9d8" stroke="#8a1f3d" stroke-width="5">
    <animate attributeName="d" dur="4s" repeatCount="indefinite" keyTimes="0;0.4;0.45;0.5;1" values="M40 60 Q120 -20 200 60 Q120 140 40 60 Z;M40 60 Q120 -20 200 60 Q120 140 40 60 Z;M40 60 Q120 58 200 60 Q120 62 40 60 Z;M40 60 Q120 -20 200 60 Q120 140 40 60 Z;M40 60 Q120 -20 200 60 Q120 140 40 60 Z"/>
  </path>
  <g>
    <circle fill="#2f9e74" cx="120" cy="60" r="24"/>
    <ellipse fill="#14161a" cx="120" cy="60" rx="7" ry="20"/>
    <animateTransform attributeName="transform" type="translate" values="0;-22;-22;0;22;22;0" keyTimes="0;0.1;0.3;0.45;0.6;0.85;1" dur="4s" repeatCount="indefinite"/>
    <animate attributeName="opacity" values="1;1;0;1;1" keyTimes="0;0.42;0.45;0.48;1" dur="4s" repeatCount="indefinite"/>
  </g>
</svg>
```

**Gears**

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <g id="gear">
      <circle r="24"/>
      <path stroke-width="11" d="M0 -31 V31 M-31 0 H31 M-22 -22 L22 22 M22 -22 L-22 22"/>
      <circle fill="#22262d" stroke="none" r="9"/>
    </g>
  </defs>
  <g transform="translate(84 60)">
    <use href="#gear" fill="#d9a93f" stroke="#d9a93f">
      <animateTransform attributeName="transform" type="rotate" from="0" to="360" dur="4s" repeatCount="indefinite"/>
    </use>
  </g>
  <g transform="translate(140 60) rotate(22.5)">
    <use href="#gear" fill="#9aa3b2" stroke="#9aa3b2">
      <animateTransform attributeName="transform" type="rotate" from="0" to="-360" dur="4s" repeatCount="indefinite"/>
    </use>
  </g>
</svg>
```

</details>

**Many entries show the same thing in Java too.** There, `drawing` is your [SvgElement](java.md), and a shape you make is black until your
CSS gives it a colour, such as by its class.

---

## Move a drawing with CSS

[Transitions](../../css/reference/motion/transitions.md) and [animations](../../css/reference/motion/animations.md) work on every
shape, just as they do on the rest of your page. These bubbles rise by changing `cy`, which is how far down the drawing they
are:

<p><img src="../../../images/svg/reference/animation/css.webp" alt="Bubbles rise one after another through the pink liquid in a potion bottle, and fade away near its top" width="480"></p>

```xml
<svg class="card" viewBox="0 0 120 120">
  <path fill="#ff5e8a" d="M37 66 H83 L94 90 Q100 106 84 106 H36 Q20 106 26 90 Z"/>
  <g class="bubbles" fill="#ffd9e4">
    <circle cx="48" cy="96" r="5"/>
    <circle cx="62" cy="96" r="3"/>
    <circle cx="74" cy="96" r="4"/>
  </g>
  <path fill="none" stroke="#f4e9d8" stroke-width="6" stroke-linecap="round" stroke-linejoin="round"
      d="M46 14 H74 M50 14 V40 L26 90 Q20 106 36 106 H84 Q100 106 94 90 L70 40 V14"/>
</svg>
```

```css
.card {
    width: 240px;
    height: 240px;
    background: #22262d;
}

.bubbles circle {
    animation: rise 1.5s ease-in infinite;
}

.bubbles circle:nth-child(2) { animation-delay: -0.5s; }
.bubbles circle:nth-child(3) { animation-delay: -1s; }

@keyframes rise {
    to { cy: 70px; opacity: 0; }
}
```

You can change where a shape is, its size, its colours, its line, and even [its outline](shapes.md#d). The
other pages here say for each property if it can change smoothly.

### Turn a shape round its own middle

**A shape turns round the drawing's top left corner,** not its own middle, unless you say otherwise. That's the blue dot in
the first picture:

<p><img src="../../../images/svg/reference/animation/origin.webp" alt="Two yellow stars that tilt one way, then the other. The first one swings across the card, round a blue dot in its top left corner. The second rocks on the spot, round a blue dot in its middle" width="586"></p>

```css
.star {
    transform-origin: 60px 60px;
    animation: rock 1.5s ease-in-out infinite alternate;
}

@keyframes rock {
    from { rotate: -20deg; }
    to { rotate: 20deg; }
}
```

`60px 60px` is a point in the drawing's units. If you don't know where the middle is, let CSS work it out:

```css
.star {
    transform-box: fill-box;
    transform-origin: center;
}
```

[transform-box: fill-box](../../css/reference/motion/transforms.md#transform-box) measures from the smallest rectangle round the shape, instead of the whole
drawing.

<details>
<summary>The SVG in these pictures</summary>

```xml
<svg class="card" viewBox="0 0 120 120">
  <path class="star" fill="#ffd257" d="M60 24 L69 48 L95 49 L75 65 L82 90 L60 75 L38 90 L45 65 L25 49 L51 48 Z"/>
  <circle fill="#6ec6ff" r="4" cx="60" cy="60"/>
</svg>
```

</details>

---

## animate: change one value

Put an `animate` **inside** the shape it changes. This ring grows and fades at the same time, so it has two:

<p><img src="../../../images/svg/reference/animation/animate.webp" alt="A blue ring grows out of a blue dot and fades away, over and over" width="480"></p>

```xml
<svg class="card" viewBox="0 0 120 120">
  <circle fill="none" stroke="#6ec6ff" stroke-width="6" cx="60" cy="60" r="14">
    <animate attributeName="r" values="14;52" dur="2s" repeatCount="indefinite"/>
    <animate attributeName="opacity" values="1;0" dur="2s" repeatCount="indefinite"/>
  </circle>
  <circle fill="#6ec6ff" cx="60" cy="60" r="12"/>
</svg>
```

Read the first one like this: *change `r` from 14 to 52, take 2 seconds, and never stop repeating.*

- **`attributeName`** is what changes. It can be any property a shape's CSS can have, such as `r`, `opacity`, `fill` or
  `stroke-dashoffset`, or an attribute that CSS has no property for, such as a gradient's `offset`. Those have
  [their own section](#animate-gradients-filters-and-more).
- **`values`** is a list of what it changes to, with `;` between them. There can be as many as you like.
- **`dur`** is how long one run takes.
- **`repeatCount`** is how many runs there are. `indefinite` never stops.

For only two values, you can write `from="14" to="52"`. If you leave `from` out, it starts from what the shape has already.
`by="38"` adds that much to it.

**In Java:**

```java
SvgShape ring = SvgShape.circle(60, 60, 14).addClass("ring");
ring.append(SvgAnimation.animate("r").values("14", "52").dur("2s").repeatIndefinitely());
ring.append(SvgAnimation.animate("opacity").values("1", "0").dur("2s").repeatIndefinitely());
drawing.append(ring);
```

---

## animateTransform: move, turn or resize

Changes the shape's `transform`. `type` says which kind, and the values are what goes in its brackets:

<p><img src="../../../images/svg/reference/animation/transform.webp" alt="Four yellow stars: one slides left and right, one rocks from side to side, one shrinks and grows towards the top left corner, and one slants to and fro" width="880"></p>

```xml
<svg class="card" viewBox="0 0 120 120">
  <path fill="#ffd257" d="M60 24 L69 48 L95 49 L75 65 L82 90 L60 75 L38 90 L45 65 L25 49 L51 48 Z">
    <animateTransform attributeName="transform" type="rotate" values="-30 60 60;30 60 60;-30 60 60" dur="2s" repeatCount="indefinite"/>
  </path>
</svg>
```

| `type` | Its values |
|---|---|
| `translate` | how far right, then how far down |
| `rotate` | how many degrees, then the point to turn round. Without a point, it's the drawing's corner |
| `scale` | how many times as big: `0.5` is half. It grows from the drawing's corner, as the third star shows |
| `skewX` or `skewY` | how many degrees to slant it |

**It replaces the shape's own `transform`.** To keep both, add `additive="sum"`, or put the shape in a `g` and give the
`transform` to that.

**In Java:**

```java
star.append(SvgAnimation.animateTransform("rotate")
        .values("-30 60 60", "30 60 60", "-30 60 60").dur("2s").repeatIndefinitely());
```

---

## Animate gradients, filters and more

Some of what you write in an SVG has no CSS property, such as where a gradient's colour sits, or how much a filter blurs.
An `animate` can change those too. Each card below changes one, and its label says which:

<p><img src="../../../images/svg/reference/animation/attributes.webp" alt="Six moving cards: a shine sliding across a gold bar, the colours of a ring turning, a moon's reflection rippling, a green gem whose glow swells and fades, a lamp moving behind a dark sign, and words travelling along a curved road" width="880"></p>

Put it inside the element that has the attribute. This is the gold bar, where one of the gradient's three colours slides from
one end to the other and back:

```xml
<svg class="card" viewBox="0 0 240 120">
  <linearGradient id="shine">
    <stop offset="0" stop-color="#c98a1c"/>
    <stop offset="0" stop-color="#fff3b0">
      <animate attributeName="offset" values="0;1;0" dur="4s" repeatCount="indefinite"/>
    </stop>
    <stop offset="1" stop-color="#c98a1c"/>
  </linearGradient>
  <rect fill="url(#shine)" x="30" y="32" width="180" height="56" rx="14"/>
</svg>
```

The `animate` is inside the `stop`, so `offset` is that stop's. Every shape that's filled with `url(#shine)` shows the change,
and you can animate a gradient or a filter once for all of them.

| Put it in | What it can change |
|---|---|
| `stop` | `offset` |
| `linearGradient` or `radialGradient` | `x1`, `y1`, `x2`, `y2`, `cx`, `cy`, `r`, `fx`, `fy`, `fr`, `gradientTransform`, `gradientUnits`, `spreadMethod` and `href` |
| `pattern` | `x`, `y`, `width`, `height`, `patternTransform`, `viewBox` and the rest of its attributes |
| a filter step, such as `feGaussianBlur` | its own attributes, such as `stdDeviation`, `baseFrequency`, `values`, `dx` and `scale` |
| a light, such as `fePointLight` | where it is and where it points, such as `x`, `azimuth` and `limitingConeAngle` |
| `filter` or `mask` | `x`, `y`, `width`, `height` and its `Units` attributes |
| `marker` | `refX`, `refY`, `markerWidth`, `markerHeight`, `orient` and `viewBox` |
| `text` | `x`, `y`, `dx`, `dy`, `rotate` and `textLength` |
| `textPath` | `startOffset`, `href` and `side` |
| `use` or `image` | `href`, and where it is and how big |
| `svg`, `symbol` or `view` | `viewBox` and `preserveAspectRatio` |

**A gradient's or a pattern's transform uses `animateTransform`,** with `attributeName` set to `gradientTransform` or
`patternTransform`. Without it, `animateTransform` changes `transform`. This turns the ring's colours:

```xml
<animateTransform attributeName="gradientTransform" type="rotate" from="0 0.5 0.5" to="360 0.5 0.5" dur="4s" repeatCount="indefinite"/>
```

`0.5 0.5` is the point they turn round. A gradient counts in parts of the shape it fills, so that's the middle.

**In Java,** find the element by its `id` and add the animation to it:

```java
SvgNode stop = drawing.find("middle");
stop.append(SvgAnimation.animate("offset").values("0", "1", "0").dur("4s").repeatIndefinitely());

drawing.find("spin").append(SvgAnimation.animateTransform("rotate").attributeName("gradientTransform")
        .fromTo("0 0.5 0.5", "360 0.5 0.5").dur("4s").repeatIndefinitely());
```

**Numbers slide, and words switch.** A list such as a `text`'s `x` slides one number at a time, so both lists need the same
count. A word such as `spreadMethod`'s `reflect` has nothing in between, so it changes at once.

<details>
<summary>The SVG in these pictures</summary>

They're all in an `svg` with the `.card` CSS from the top of this page, at `280px` by `140px`.

**The gold bar**

```xml
<svg class="card" viewBox="0 0 240 120">
  <linearGradient id="shine">
    <stop offset="0" stop-color="#c98a1c"/>
    <stop offset="0" stop-color="#fff3b0">
      <animate attributeName="offset" values="0;1;0" dur="4s" repeatCount="indefinite"/>
    </stop>
    <stop offset="1" stop-color="#c98a1c"/>
  </linearGradient>
  <rect fill="url(#shine)" x="30" y="32" width="180" height="56" rx="14"/>
</svg>
```

**The turning ring**

```xml
<svg class="card" viewBox="0 0 240 120">
  <linearGradient id="spin">
    <stop offset="0" stop-color="#6ec6ff"/>
    <stop offset="1" stop-color="#ff5e8a"/>
    <animateTransform attributeName="gradientTransform" type="rotate" from="0 0.5 0.5" to="360 0.5 0.5" dur="4s" repeatCount="indefinite"/>
  </linearGradient>
  <circle fill="none" stroke="url(#spin)" stroke-width="16" cx="120" cy="60" r="40"/>
</svg>
```

**The ripples**

```xml
<svg class="card" viewBox="0 0 240 120">
  <filter id="ripple" x="-0.1" y="-0.2" width="1.2" height="1.4">
    <feTurbulence type="fractalNoise" baseFrequency="0.02 0.08" seed="3">
      <animate attributeName="baseFrequency" values="0.02 0.08;0.035 0.14;0.02 0.08" dur="4s" repeatCount="indefinite"/>
    </feTurbulence>
    <feDisplacementMap in="SourceGraphic" scale="14" xChannelSelector="R" yChannelSelector="G"/>
  </filter>
  <rect fill="#1d3557" width="240" height="120"/>
  <g filter="url(#ripple)">
    <circle fill="#fff1c4" cx="120" cy="44" r="24"/>
    <path fill="none" stroke="#6ec6ff" stroke-width="5" d="M20 84 H220 M44 100 H196"/>
  </g>
</svg>
```

**The glowing gem**

```xml
<svg class="card" viewBox="0 0 240 120">
  <filter id="glow" x="-1" y="-1" width="3" height="3">
    <feGaussianBlur stdDeviation="2">
      <animate attributeName="stdDeviation" values="2;10;2" dur="2s" repeatCount="indefinite"/>
    </feGaussianBlur>
  </filter>
  <path id="gem" fill="#7ee08a" d="M120 20 L150 52 L120 100 L90 52 Z" filter="url(#glow)"/>
  <path fill="#c8f7cf" d="M120 32 L138 52 L120 82 L102 52 Z"/>
</svg>
```

**The lamp**

```xml
<svg class="card" viewBox="0 0 240 120">
  <filter id="lamp" x="0" y="0" width="1" height="1">
    <feDiffuseLighting lighting-color="#ffdca8" diffuseConstant="1.2" surfaceScale="1">
      <fePointLight x="40" y="50" z="36">
        <animate attributeName="x" values="30;210;30" dur="4s" repeatCount="indefinite"/>
      </fePointLight>
    </feDiffuseLighting>
  </filter>
  <rect fill="#888888" width="240" height="120" filter="url(#lamp)"/>
  <text x="120" y="68" text-anchor="middle" font-size="24" fill="#2c313b">THE CELLAR</text>
</svg>
```

**The road**

```xml
<svg class="card" viewBox="0 0 240 120">
  <path id="road" fill="none" stroke="#4b5563" stroke-width="2" d="M-10 80 C50 10 90 10 120 60 S190 110 250 40"/>
  <text font-size="18" fill="#ffd257">
    <textPath href="#road" startOffset="0%">Onward to the harbour!
      <animate attributeName="startOffset" values="0%;36%;0%" dur="4s" repeatCount="indefinite"/>
    </textPath>
  </text>
</svg>
```

</details>

---

## animateMotion: follow a path

Moves a shape along a path. The shape's own `0`, `0` is the point that stays on the path, so draw it round there:

<p><img src="../../../images/svg/reference/animation/motion.webp" alt="Two yellow arrowheads follow a dashed figure of eight. The first always points right, and the second points where it's going" width="880"></p>

```xml
<svg class="card" viewBox="0 0 240 120">
  <path fill="none" stroke="#4b5563" stroke-width="2" stroke-dasharray="5 4" d="M20 60 C20 10 100 10 120 60 S220 110 220 60 S140 10 120 60 S20 110 20 60 Z"/>
  <path fill="#ffd257" d="M-16 -10 L18 0 L-16 10 L-8 0 Z">
    <animateMotion path="M20 60 C20 10 100 10 120 60 S220 110 220 60 S140 10 120 60 S20 110 20 60 Z" rotate="auto" dur="4s" repeatCount="indefinite"/>
  </path>
</svg>
```

- **`rotate="auto"`** turns the shape to face the way it's going. It has to point right in your drawing. `auto-reverse`
  faces backwards.
- **`path`** takes the same letters as [a path's d](shapes.md#d). To use a path that's already in your drawing, put
  `<mpath href="#track"/>` inside the `animateMotion` instead.
- **`keyPoints="0;1;1"`** says how far along the path to be at each of the `keyTimes`, where `1` is its end. The dot on the
  treasure map uses it to wait at the cross.

**In Java:**

```java
plane.append(SvgAnimation.animateMotion("M20 60 C20 10 100 10 120 60 S220 110 220 60")
        .rotate("auto").dur("4s").repeatIndefinitely());

plane.append(SvgAnimation.animateMotion("").motionPath("track").dur("4s"));      // or a path in the drawing, by its id
```

CSS has [offset-path](../../css/reference/motion/motion-paths.md) for the same job.

---

## set: change something all at once

Gives a value from one time until another, with nothing in between. It's how to switch something on, such as these lights:

<p><img src="../../../images/svg/reference/animation/set.webp" alt="Four dark round lights with blue edges turn blue one after another, then all go dark together" width="800"></p>

```xml
<circle cx="36" cy="60" r="20">
  <set attributeName="fill" to="#6ec6ff" begin="0.6s" end="3.2s"/>
</circle>
```

Without an `end` or a `dur`, it stays.

**In Java,** it's `light.append(SvgAnimation.set("fill", "#6ec6ff").begin("0.6s").end("3.2s"))`.

---

## Choose when it starts and stops

**`begin` says when an animation starts.** With a time, it counts from when the drawing appears, or from when your Java added
the animation, if that was later. With no `begin`, that's when it starts. It can also wait for
another animation. These balls go one after another:

<p><img src="../../../images/svg/reference/animation/chain.webp" alt="A yellow ball rolls along the top line. When it arrives, a pink ball starts along the middle line, and half a second later a blue ball starts along the bottom one" width="800"></p>

```xml
<svg class="card" viewBox="0 0 240 120">
  <path stroke="#4b5563" stroke-width="2" d="M24 28 H216 M24 60 H216 M24 92 H216"/>
  <circle fill="#ffd257" cx="24" cy="28" r="12">
    <animate id="first" attributeName="cx" to="216" begin="0.2s" dur="1s" fill="freeze"/>
  </circle>
  <circle fill="#ff5e8a" cx="24" cy="60" r="12">
    <animate id="second" attributeName="cx" to="216" begin="first.end" dur="1s" fill="freeze"/>
  </circle>
  <circle fill="#6ec6ff" cx="24" cy="92" r="12">
    <animate attributeName="cx" to="216" begin="second.begin + 0.5s" dur="1s" fill="freeze"/>
  </circle>
</svg>
```

**It can wait for a player, too.** This chest waits for a click:

<p><img src="../../../images/svg/reference/animation/click.webp" alt="The pointer clicks a wooden chest. Its lid tips open, a yellow glow comes out, and it closes again" width="800"></p>

```xml
<svg class="card" viewBox="0 0 240 120">
  <circle fill="#ffd257" cx="120" cy="52" r="0">
    <animate attributeName="r" values="0;34;0" keyTimes="0;0.3;1" begin="chest.click" dur="1.8s"/>
  </circle>
  <g id="chest">
    <rect fill="#8a5a2b" stroke="#d9a93f" stroke-width="4" x="76" y="62" width="88" height="46" rx="4"/>
    <path fill="#a86f38" stroke="#d9a93f" stroke-width="4" d="M76 60 V50 Q76 32 94 32 H146 Q164 32 164 50 V60 Z">
      <animateTransform attributeName="transform" type="rotate" values="0 76 60;-22 76 60;-22 76 60;0 76 60" keyTimes="0;0.2;0.8;1" begin="chest.click" dur="1.8s"/>
    </path>
    <rect fill="#d9a93f" x="112" y="54" width="16" height="18" rx="3"/>
  </g>
</svg>
```

`chest.click` means *"when the part whose id is `chest` is clicked"*. **It has to have an `id`,** or it doesn't hear the
click. `click` by itself means the shape the animation is in, which needs an `id` as well.

| `begin` or `end` | When it is |
|---|---|
| `1.5s`, `500ms`, `2min` or `1h` | that long after the drawing appeared. A number by itself is seconds |
| `first.begin` or `first.end` | when the animation whose id is `first` starts or ends |
| `first.repeat(2)` | when `first` starts its third run. The first run is number `0` |
| `chest.click` | when a player clicks `chest`. `mousedown`, `mouseup`, `mouseover` and `mouseout` work too |
| `first.end + 0.5s` | any of those, and a time later. `- 0.5s` is earlier |
| `1s; chest.click` | several of them. It starts at each one |
| `indefinite` | never by itself. [Java starts it](#start-it-from-java-and-hear-it-end) |

**`accessKey()` never starts anything,** as in web browsers. To start one with a key, listen for the key in Java and
[start it from there](#start-it-from-java-and-hear-it-end).

These decide what happens at the end, and in between:

| Attribute | What it does | If you leave it out |
|---|---|---|
| `fill="freeze"` | keeps the last value when it's finished | the shape goes back to how it was |
| `repeatDur` | keeps repeating for this long, however many runs that is | `repeatCount` decides |
| `restart` | `never` starts only once, and `whenNotActive` ignores a click while it's running | each new start interrupts the last |
| `min` and `max` | the shortest and longest it can take in all | nothing limits it |

**`fill` has two jobs.** On a shape, it's a colour. On an animation, it's what happens at the end.

### Start it from Java, and hear it end

Give the animation an `id`, and `begin="indefinite"`, so that it waits for you:

```xml
<animate id="open" attributeName="height" values="0;60" dur="0.5s" begin="indefinite" fill="freeze"/>
```

```java
door.onPressed.connect(() -> drawing.play("open"));
drawing.animation("open").onEnd(() -> title.setText("Come in"));
```

| Write | What it does |
|---|---|
| `drawing.play("open")` | starts it now. If it's running already, `restart` decides what happens |
| `drawing.stop("open")` | ends it now |
| `drawing.animation("open")` | the animation itself, for `onBegin`, `onRepeat` and `onEnd` |
| `drawing.animation("open").getSimpleDuration()` | one run's length in seconds, `0.5` here |
| `drawing.pauseAnimations()` | stops the drawing's clock, so all of its animations stand still. `unpauseAnimations()` starts it again |
| `drawing.setCurrentTime(1.5f)` | moves the clock to a second and a half. `currentTime()` says where it is |

`onEnd` runs once an animation has finished all its runs, so one that repeats for ever never gets there.

---

## Choose the speed in between

`calcMode` says how it gets from one value to the next. All four of these go through the same three points:

<p><img src="../../../images/svg/reference/animation/calc-mode.webp" alt="Four balls cross the same three lines. The first goes slowly and then fast, the second at one speed, the third jumps from line to line, and the fourth speeds up and slows down between each two" width="880"></p>

| `calcMode` | What it does |
|---|---|
| `linear` | takes the same time for each step, so a longer step is faster. It's what you get if you leave it out |
| `paced` | goes at one speed the whole way. It's what `animateMotion` does if you leave it out |
| `discrete` | jumps from one value to the next |
| `spline` | speeds up and slows down, with `keySplines` |

<details>
<summary>The SVG in this picture</summary>

```xml
<svg class="card" viewBox="0 0 240 120">
  <path stroke="#4b5563" stroke-width="2" d="M96 18 V102 M126 18 V102 M216 18 V102"/>
  <g fill="#9aa3b2" font-size="13" dominant-baseline="central">
    <text x="8" y="24">linear</text><text x="8" y="48">paced</text><text x="8" y="72">discrete</text><text x="8" y="96">spline</text>
  </g>
  <circle fill="#ffd257" cy="24" r="9">
    <animate attributeName="cx" values="96;126;216" calcMode="linear" dur="3s" repeatCount="indefinite"/>
  </circle>
  <circle fill="#ff5e8a" cy="48" r="9">
    <animate attributeName="cx" values="96;126;216" calcMode="paced" dur="3s" repeatCount="indefinite"/>
  </circle>
  <circle fill="#6ec6ff" cy="72" r="9">
    <animate attributeName="cx" values="96;126;216" calcMode="discrete" dur="3s" repeatCount="indefinite"/>
  </circle>
  <circle fill="#7ee08a" cy="96" r="9">
    <animate attributeName="cx" values="96;126;216" calcMode="spline" keySplines="0.4 0 0.2 1;0.4 0 0.2 1" keyTimes="0;0.5;1" dur="3s" repeatCount="indefinite"/>
  </circle>
</svg>
```

</details>

**In Java,** it's `.calcMode("spline").keySplines("0.4 0 0.2 1; 0.4 0 0.2 1")`, on the same line as `values`.

### Give each value its own time

Normally, each step takes the same time. `keyTimes` says when each value is reached instead, as a part of the whole run: `0` is its
start, `0.5` is halfway and `1` is its end.

The chest's lid above has `values` of `0`, `-22`, `-22` and `0` degrees, and `keyTimes="0;0.2;0.8;1"`. Here's what that does in a run
of 2 seconds:

| Its value | Its `keyTimes` | Reached after | The lid |
|---|---|---|---|
| `0` | `0` | 0 seconds | is closed |
| `-22` | `0.2` | 0.4 seconds | has opened, quickly |
| `-22` | `0.8` | 1.6 seconds | has stayed open, because the value is the same |
| `0` | `1` | 2 seconds | has closed again |

This is the same thing as a drawing. Time goes to the right, and the pink dot is the lid's angle at each moment:

<p><img src="../../../images/svg/reference/animation/key-times.webp" alt="Two graphs with a pink dot moving along a yellow line. Both go up between 0 and 0.2, stay level until 0.8, and go down until 1. In the first, the slopes are straight. In the second, they start and end gently, like the letter S" width="880"></p>

**The second one eases in and out of each step,** with `calcMode="spline"` and `keySplines`. Each step takes four numbers, the same four
that [cubic-bezier()](../../css/reference/motion/transitions.md#transition-timing-function) takes, and there's a `;` between steps. Four
values have three steps between them, so there are three groups:

```xml
<animate attributeName="cy" values="96;30;30;96" keyTimes="0;0.2;0.8;1"
    calcMode="spline" keySplines="0.4 0 0.2 1;0.4 0 0.2 1;0.4 0 0.2 1" dur="2s" repeatCount="indefinite"/>
```

**In Java,** it's `.keyTimes(0, 0.2f, 0.8f, 1)`.

- **`keyTimes` needs as many numbers as `values` has,** and starts with `0`.
- **`keySplines` needs one group fewer.**
- **If the numbers don't match up, the animation does nothing,** and the log says which ones, such as
  `values has 3 and keyTimes has 2`. <!-- wrong -->

<details>
<summary>The SVG in these pictures</summary>

This is the second one. The first has no `calcMode` or `keySplines`, and its yellow line is `M40 96 L72 30 H168 L200 96`.

```xml
<svg class="card" viewBox="0 0 240 136">
  <path fill="none" stroke="#3a404b" d="M72 22 V96 M168 22 V96 M200 22 V96"/>
  <path fill="none" stroke="#6b7486" stroke-width="1.5" d="M40 16 V96 H214"/>
  <g fill="#9aa3b2" font-size="10" text-anchor="middle"><text x="40" y="110">0</text><text x="72" y="110">0.2</text><text x="168" y="110">0.8</text><text x="200" y="110">1</text><text x="120" y="127">keyTimes</text></g>
  <g fill="#9aa3b2" font-size="10" text-anchor="end"><text x="35" y="33">-22</text><text x="35" y="99">0</text></g>
  <path fill="none" stroke="#ffd257" stroke-width="3" d="M40 96 C52.8 96 46.4 30 72 30 H168 C180.8 30 174.4 96 200 96"/>
  <circle fill="#ff5e8a" r="6" cx="40" cy="96">
    <animate attributeName="cx" values="40;200" dur="2s" repeatCount="indefinite"/>
    <animate attributeName="cy" values="96;30;30;96" keyTimes="0;0.2;0.8;1" calcMode="spline" keySplines="0.4 0 0.2 1;0.4 0 0.2 1;0.4 0 0.2 1" dur="2s" repeatCount="indefinite"/>
  </circle>
</svg>
```

</details>

---

## How animations combine

<p><img src="../../../images/svg/reference/animation/combine.webp" alt="Four yellow balls. The first bounces in one place. The second bounces across the card and back. The third slides a short way right, jumps back, and does it again. The fourth slides the same short way four times, each from where it stopped, and crosses the card" width="880"></p>

The first two balls have the same two animations: one goes across, and one bounces. The last two have the same
short slide, four times.

- **An animation in the drawing beats every rule in your stylesheet,** for as long as it runs.
- **Two animations of the same thing:** the one that started last wins, or the one written last if they started together. So
  the first ball only bounces. With `additive="sum"` on the bounce, they're added instead, and the second ball does both.
- **`accumulate="sum"`** makes each run carry on from where the last one ended, as the fourth ball does.
- **Values that can't be blended,** such as `visibility`, change halfway through. Two
  [paths](shapes.md#change-one-shape-into-another) blend if they have the same letters in the same order.
- **Its clock stops while the drawing isn't on the page.** If you take the drawing off and put it back, the animation carries on from where
  it was.

<details>
<summary>The SVG in these pictures</summary>

**The ball that does both**

```xml
<svg class="card" viewBox="0 0 240 120">
  <path stroke="#4b5563" stroke-width="2" d="M16 102 H224"/>
  <circle fill="#ffd257" cx="40" cy="89" r="12">
    <animateTransform attributeName="transform" type="translate" values="0 0;160 0;0 0" dur="4s" repeatCount="indefinite"/>
    <animateTransform attributeName="transform" type="translate" values="0 0;0 -56;0 0" dur="1s"
        calcMode="spline" keyTimes="0;0.5;1" keySplines="0.2 0.6 0.4 1;0.6 0 0.8 0.4" repeatCount="indefinite" additive="sum"/>
  </circle>
</svg>
```

The first ball is the same, without `additive="sum"`.

**The ball that crosses the card in four slides**

```xml
<svg class="card" viewBox="0 0 240 120">
  <path stroke="#4b5563" stroke-width="2" d="M16 102 H224"/>
  <circle fill="#ffd257" cx="40" cy="89" r="12">
    <animateTransform attributeName="transform" type="translate" values="0 0;40 0" dur="1s"
        calcMode="spline" keyTimes="0;1" keySplines="0.4 0 0.2 1" repeatCount="4" accumulate="sum"/>
  </circle>
</svg>
```

The third ball is the same, without `accumulate="sum"`.

</details>
