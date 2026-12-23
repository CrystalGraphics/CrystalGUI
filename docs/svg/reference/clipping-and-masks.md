---
title: SVG clipping and masks
description: How to cut a drawing to a shape or fade parts of it out, and how to do the same to any element on your page.
sidebar_position: 5
kind: reference
---

# SVG clipping and masks

<!-- remake: python tools/studio/studio.py take svg/reference/clipping-and-masks -->

You can use one drawing to decide how much of another one shows. A **clip path** works like a cookie cutter: only what's
inside its shape is left. A **mask** works like a stencil you can see through a little: it can fade parts out, too. Every
card here has the same evening sky:

<p><img src="../../../images/svg/reference/clipping-and-masks/made.webp" alt="Six cards with the same evening sky over mountains: inside a bottle, inside the letters WOLF, in three windows, fading out at the bottom, in a soft oval of light, and seen through a keyhole in a brown door" width="880"></p>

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

**Cut to a bottle**

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <clipPath id="cut">
      <path d="M104 10 H136 V40 L166 92 Q172 108 156 110 H84 Q68 108 74 92 L104 40 Z"/>
    </clipPath>
  </defs>
  <g clip-path="url(#cut)">
    <rect fill="#2b2a5e" width="240" height="120"/>
    <rect fill="#d9596c" y="40" width="240" height="24"/>
    <rect fill="#ffc46b" y="64" width="240" height="20"/>
    <circle fill="#fff1c4" cx="120" cy="62" r="18"/>
    <polygon fill="#1b1a38" points="0,96 40,50 74,84 104,58 140,88 180,46 240,96 240,120 0,120"/>
  </g>
  <path fill="none" stroke="#f4e9d8" stroke-width="4" stroke-linejoin="round" d="M104 10 H136 V40 L166 92 Q172 108 156 110 H84 Q68 108 74 92 L104 40 Z"/>
</svg>
```

**Cut to letters**

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <clipPath id="cut">
      <text x="120" y="86" font-size="72" font-weight="bold" text-anchor="middle">WOLF</text>
    </clipPath>
  </defs>
  <rect fill="#9fb4cc" width="240" height="120"/>
  <g clip-path="url(#cut)">
    <rect fill="#2b2a5e" width="240" height="120"/>
    <rect fill="#d9596c" y="40" width="240" height="24"/>
    <rect fill="#ffc46b" y="64" width="240" height="20"/>
    <circle fill="#fff1c4" cx="120" cy="62" r="18"/>
    <polygon fill="#1b1a38" points="0,96 40,50 74,84 104,58 140,88 180,46 240,96 240,120 0,120"/>
  </g>
</svg>
```

**Cut to several shapes**

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <clipPath id="cut">
      <rect x="20" y="14" width="62" height="92" rx="8"/>
      <rect x="89" y="14" width="62" height="92" rx="8"/>
      <rect x="158" y="14" width="62" height="92" rx="8"/>
    </clipPath>
  </defs>
  <g clip-path="url(#cut)">
    <rect fill="#2b2a5e" width="240" height="120"/>
    <rect fill="#d9596c" y="40" width="240" height="24"/>
    <rect fill="#ffc46b" y="64" width="240" height="20"/>
    <circle fill="#fff1c4" cx="120" cy="62" r="18"/>
    <polygon fill="#1b1a38" points="0,96 40,50 74,84 104,58 140,88 180,46 240,96 240,120 0,120"/>
  </g>
</svg>
```

**Faded at the bottom**

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <linearGradient id="fade" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0.3" stop-color="white"/>
      <stop offset="1" stop-color="black"/>
    </linearGradient>
    <mask id="soft">
      <rect fill="url(#fade)" width="240" height="120"/>
    </mask>
  </defs>
  <g mask="url(#soft)">
    <rect fill="#2b2a5e" width="240" height="120"/>
    <rect fill="#d9596c" y="40" width="240" height="24"/>
    <rect fill="#ffc46b" y="64" width="240" height="20"/>
    <circle fill="#fff1c4" cx="120" cy="62" r="18"/>
    <polygon fill="#1b1a38" points="0,96 40,50 74,84 104,58 140,88 180,46 240,96 240,120 0,120"/>
  </g>
</svg>
```

**A soft round light**

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <radialGradient id="light">
      <stop offset="0.4" stop-color="white"/>
      <stop offset="1" stop-color="black"/>
    </radialGradient>
    <mask id="soft">
      <ellipse fill="url(#light)" cx="120" cy="62" rx="80" ry="58"/>
    </mask>
  </defs>
  <g mask="url(#soft)">
    <rect fill="#2b2a5e" width="240" height="120"/>
    <rect fill="#d9596c" y="40" width="240" height="24"/>
    <rect fill="#ffc46b" y="64" width="240" height="20"/>
    <circle fill="#fff1c4" cx="120" cy="62" r="18"/>
    <polygon fill="#1b1a38" points="0,96 40,50 74,84 104,58 140,88 180,46 240,96 240,120 0,120"/>
  </g>
</svg>
```

**A keyhole.** The mask is on the door, so the hole in it shows the sky behind:

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <mask id="door">
      <rect fill="white" width="240" height="120"/>
      <circle fill="black" cx="120" cy="46" r="20"/>
      <path fill="black" d="M112 58 H128 L138 100 H102 Z"/>
    </mask>
  </defs>
  <g>
    <rect fill="#2b2a5e" width="240" height="120"/>
    <rect fill="#d9596c" y="40" width="240" height="24"/>
    <rect fill="#ffc46b" y="64" width="240" height="20"/>
    <circle fill="#fff1c4" cx="120" cy="62" r="18"/>
    <polygon fill="#1b1a38" points="0,96 40,50 74,84 104,58 140,88 180,46 240,96 240,120 0,120"/>
  </g>
  <rect fill="#5c4526" width="240" height="120" mask="url(#door)"/>
</svg>
```

</details>

| | A clip path | A mask |
|---|---|---|
| **What you get** | sharp edges. Each point is either there or gone | sharp or soft edges, and anything between there and gone |
| **What you draw in it** | shapes and text. Their colours don't matter | anything, and its colours decide what shows |
| **Can players click what's hidden?** | no | yes, because a mask only changes the look |
| **What it costs to draw** | nearly nothing | more, because the drawing is made as a separate picture first |

**So use a clip path if sharp edges are enough,** and a mask when you need a fade.

**Your stylesheet only reaches a drawing that's on your page as an [SvgElement](java.md#make-an-svgelement).** A background or an
icon is a picture, so your rules do nothing to the shapes in it. Put that drawing's CSS
[in the file itself](files.md#use-css-and-animations-in-a-file) instead.

**Many entries show the same thing in Java too.** There, `drawing` is your [SvgElement](java.md), and a shape you make is black until your
CSS gives it a colour, such as by its class.

---

## clipPath: cut to a shape

Draw a shape inside a `clipPath`, give it an `id`, and name it in `clip-path`. Here's the drawing, the shape, and the
drawing cut to it:

<p><img src="../../../images/svg/reference/clipping-and-masks/clip-how.webp" alt="A purple square with a yellow band across it, then a dashed outline of a star, then a purple star with a yellow band across it" width="880"></p>

```xml
<svg class="card" viewBox="0 0 120 120">
  <defs>
    <clipPath id="star">
      <path d="M60 8 L74 44 L112 46 L82 70 L93 108 L60 86 L27 108 L38 70 L8 46 L46 44 Z"/>
    </clipPath>
  </defs>
  <g clip-path="url(#star)">
    <rect fill="#b04fd6" width="120" height="120"/>
    <rect fill="#ffd257" y="40" width="120" height="40"/>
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

- **Put `clip-path` on a shape, or on a [group](elements.md#g)** to cut everything in it with one shape.
- **In a stylesheet,** it's the same property that cuts any other element:
  [clip-path: url(#star)](../../css/reference/images/masks-and-clipping.md#clip-path).
- **A `clipPath` can hold several shapes, text, and a [use](elements.md#use) of a shape.** Everything inside any of them
  is kept. A group inside a `clipPath` is ignored.
- **An empty `clipPath` hides everything.** If no `clipPath` has that id, nothing is cut, and the log says so.
- **To cut a hole,** give the shape [clip-rule: evenodd](fill-and-stroke.md#clip-rule).
- **A `clipPath` can have a `clip-path` of its own.** Only what's inside both is kept.

**In Java:**

```java
SvgClipPath star = new SvgClipPath().id("star");
star.append(SvgShape.path("M60 8 L74 44 L112 46 L82 70 L93 108 L60 86 L27 108 L38 70 L8 46 L46 44 Z"));
drawing.append(star);
```

### Fit the shape to what it cuts

Normally, the shape uses the drawing's own units, so it stays in one place. With
`clipPathUnits="objectBoundingBox"`, its numbers are parts of whatever it cuts: `0` is the left or top edge, and `1` is the
right or bottom edge. So it moves and stretches to fit each one:

<p><img src="../../../images/svg/reference/clipping-and-masks/clip-units.webp" alt="Two dashed rectangles, twice. On the left, a blue circle fills the middle of the first rectangle, and the second is empty. On the right, both rectangles have a blue oval that touches all four of their sides" width="880"></p>

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <clipPath id="round" clipPathUnits="objectBoundingBox">
      <circle cx="0.5" cy="0.5" r="0.5"/>
    </clipPath>
  </defs>
  <g fill="#6ec6ff">
    <rect x="16" y="20" width="88" height="80" clip-path="url(#round)"/>
    <rect x="124" y="35" width="100" height="50" clip-path="url(#round)"/>
  </g>
  <g fill="none" stroke="#9aa3b2" stroke-dasharray="4 3"><rect x="16" y="20" width="88" height="80"/><rect x="124" y="35" width="100" height="50"/></g>
</svg>
```

On the left, the `clipPath` has no `clipPathUnits`, and its circle is `cx="60" cy="60" r="40"`. The second rectangle is
nowhere near it, so nothing of it is left.

**In Java,** it's `new SvgClipPath().id("round").boundingBox(true)`.

### Move the cutter

The shape inside a `clipPath` can change like any other. When a player points at this drawing, the circle that cuts it grows:

<p><img src="../../../images/svg/reference/clipping-and-masks/clip-moves.webp" alt="A small round window shows part of an evening sky. The pointer moves onto the card, and the window grows until the whole sky shows. When the pointer leaves, it shrinks again" width="720"></p>

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <clipPath id="cut">
      <circle class="lens" cx="120" cy="62"/>
    </clipPath>
  </defs>
  <g clip-path="url(#cut)">
    <rect fill="#2b2a5e" width="240" height="120"/>
    <rect fill="#d9596c" y="40" width="240" height="24"/>
    <rect fill="#ffc46b" y="64" width="240" height="20"/>
    <circle fill="#fff1c4" cx="120" cy="62" r="18"/>
    <polygon fill="#1b1a38" points="0,96 40,50 74,84 104,58 140,88 180,46 240,96 240,120 0,120"/>
  </g>
</svg>
```

```css
.card {
    width: 360px;
    height: 180px;
    background: #22262d;
}

.lens {
    r: 22px;
    transition: r 0.5s;
}

.card:hover .lens {
    r: 130px;
}
```

---

## mask: fade parts out

Draw anything inside a `mask`, and its **brightness** decides how much of the other drawing shows. White shows it, black
hides it, and grey is in between:

<p><img src="../../../images/svg/reference/clipping-and-masks/mask-how.webp" alt="A purple square with a yellow band. Then what's in the mask: a white to black gradient, with a white, a grey and a black square below it. Then the purple square, fading out to the right, with its lower left corner solid, the part beside it half faded, and the lower right corner gone" width="880"></p>

```xml
<svg class="card" viewBox="0 0 120 120">
  <defs>
    <linearGradient id="ramp">
      <stop offset="0" stop-color="white"/>
      <stop offset="1" stop-color="black"/>
    </linearGradient>
    <mask id="fade">
      <rect fill="url(#ramp)" width="120" height="80"/>
      <rect fill="white" y="80" width="40" height="40"/>
      <rect fill="gray" x="40" y="80" width="40" height="40"/>
    </mask>
  </defs>
  <g mask="url(#fade)">
    <rect fill="#b04fd6" width="120" height="120"/>
    <rect fill="#ffd257" y="40" width="120" height="40"/>
  </g>
</svg>
```

- **Where the mask has nothing drawn,** nothing shows, just as with black.
- **If no `mask` has that id,** the drawing isn't masked, and the log says so. An ordinary element with a `mask` like that is hidden instead.
- **A see-through white** works like a grey.

**In Java,** `append` with an id puts a shape into a mask that's already in the drawing. So this shows more of a map each time a
player finds a place:

```java
drawing.append("found", SvgShape.circle(80, 40, 30).addClass("light"));      // <mask id="found">
```

```css
.light {
    fill: white;
}
```

It needs the colour, because a shape is black until you say otherwise, and black hides.

These are its attributes:

| Attribute | What it does | If you leave it out |
|---|---|---|
| `x`, `y`, `width` and `height` | the area the mask covers. Everything outside it is hidden | it reaches a tenth of the drawing's size past each of its sides |
| `maskUnits` | with `userSpaceOnUse`, that area is in the drawing's units | it's in parts of what's masked, so `width="0.5"` is half of it |
| `maskContentUnits` | with `objectBoundingBox`, the shapes in the mask are in parts of what's masked too | they're in the drawing's units |

### Fit a mask to what it fades

Each of these cards has two rectangles with the same mask on both. The dashed lines show where the rectangles are:

<p><img src="../../../images/svg/reference/clipping-and-masks/mask-units.webp" alt="Three cards with a blue square and a yellow rectangle. In the first, the blue one fades to the right and the yellow one is gone. In the second, both fade to the right. In the third, both fade and are cut off halfway across" width="880"></p>

- **First card:** the mask's shape is drawn round the blue square, in the drawing's own units. The yellow rectangle is somewhere else,
  so nothing of it is left.
- **Second card:** with `maskContentUnits="objectBoundingBox"`, `0` is the left or top edge of whatever is masked, and `1` is its
  right or bottom edge. So a rectangle that's `1` wide and `1` tall covers each of them exactly.
- **Third card:** the mask also has `x="0" y="0" width="0.5" height="1"`. That's its area, and it stops halfway across. Everything
  past it is hidden, whatever the mask has drawn there.

This is the second one:

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <linearGradient id="ramp">
      <stop offset="0.2" stop-color="white"/>
      <stop offset="1" stop-color="black"/>
    </linearGradient>
    <mask id="fade" maskContentUnits="objectBoundingBox">
      <rect fill="url(#ramp)" width="1" height="1"/>
    </mask>
  </defs>
  <rect fill="#6ec6ff" x="16" y="20" width="88" height="80" mask="url(#fade)"/>
  <rect fill="#ffd257" x="124" y="35" width="100" height="50" mask="url(#fade)"/>
  <g fill="none" stroke="#9aa3b2" stroke-dasharray="4 3"><rect x="16" y="20" width="88" height="80"/><rect x="124" y="35" width="100" height="50"/></g>
</svg>
```

The first has no `maskContentUnits`, and its mask holds `<rect fill="url(#ramp)" x="16" y="20" width="88" height="80"/>`.

**In Java,** it's `mask.contentBoundingBox(true)`, and the area is `mask.region(0, 0, 0.5f, 1, false)`.

---

## mask-type

Chooses what a `mask` goes by: how bright its shapes are, or how solid they are.

This mask has a white bar and a black one. With `luminance`, only the white one shows anything. With `alpha`, both do,
because both are solid:

<p><img src="../../../images/svg/reference/clipping-and-masks/mask-type.webp" alt="Two upright bars, one white and one black. Then only the left bar of a purple square with a yellow band. Then both bars of it" width="880"></p>

```xml
<svg class="card" viewBox="0 0 120 120">
  <defs>
    <mask id="gate">
      <rect fill="white" x="10" y="10" width="45" height="100"/>
      <rect fill="black" x="65" y="10" width="45" height="100"/>
    </mask>
  </defs>
  <g mask="url(#gate)">
    <rect fill="#b04fd6" width="120" height="120"/>
    <rect fill="#ffd257" y="40" width="120" height="40"/>
  </g>
</svg>
```

```css
mask {
    mask-type: alpha;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `luminance` | goes by brightness: white shows, black hides | `mask-type: luminance` |
| `alpha` | goes by how solid each shape is, whatever its colour. A see-through one shows a little | `mask-type: alpha` |

**How it combines:**

- **It goes on the `mask` itself,** not on what's being masked.
- **With [mask-mode](../../css/reference/images/masks-and-clipping.md#mask-mode) on what's being masked:** if that says
  `alpha` or `luminance`, it wins. This only works in an SVG. An ordinary element always follows `mask-type`.

**Default:** `luminance` · **Inherited:** no · **Animates:** no

---

## Cut or fade any element on your page

`clip-path: url(#id)` and `mask: url(#id)` work on ordinary elements too, such as a panel with a picture. So you can give a
card any shape you can draw:

<p><img src="../../../images/svg/reference/clipping-and-masks/elements.webp" alt="A picture of a moon gate with the words Moon gate on it, four times: whole, cut to a wide hexagon, cut like a ticket with a round bite out of each side, and fading out to the right" width="880"></p>

The shapes are in an `SvgElement` that nobody sees. Java puts it on the page, beside the card:

```java
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public class GatePage extends UIElement {
    public GatePage() {
        append(SvgElement.parse(
                "<svg class=\"tools\" viewBox=\"0 0 1 1\">"
                + "<clipPath id=\"hexagon\" clipPathUnits=\"objectBoundingBox\">"
                + "<polygon points=\"0.25,0 0.75,0 1,0.5 0.75,1 0.25,1 0,0.5\"/>"
                + "</clipPath>"
                + "</svg>"));

        UIElement photo = new UIElement().addClass("photo");
        photo.append(new UIText("Moon gate"));
        append(photo);
    }
}
```

```css
.tools {
    position: absolute;
    width: 0;
    height: 0;
}

.photo {
    width: 280px;
    height: 160px;
    align-items: center;
    justify-content: center;
    background: url("mymod:textures/gui/moon-gate.png");
    background-size: 100% 100%;
    clip-path: url(#hexagon);
}

.photo text {
    color: white;
    font-size: 30px;
    font-weight: bold;
    text-shadow: 0 2px 4px black;
}
```

**`.tools` has no size and `position: absolute`,** so it takes up no room on the page, and nothing in
it is drawn.

- **The numbers are measured from the element's top left corner.** Without `clipPathUnits` or `maskContentUnits`, a unit is
  one pixel. With `objectBoundingBox`, `1` is the element's whole width or height, so it fits any size.
- **The `svg` has to be somewhere in the same app.** An id inside another element's
  [shadow tree](../../css/core/11-parts.md) can't be found.
- **Text in a `clipPath` only cuts drawings in an SVG.** For an ordinary element, it's ignored.
- **A `filter` works this way too.** [SVG filters](filters.md#use-a-filter-on-any-element) shows how.

<details>
<summary>The other clip path and the mask in these pictures</summary>

```xml
<clipPath id="ticket" clipPathUnits="objectBoundingBox">
  <path d="M0 0 H1 V0.35 A0.09 0.15 0 0 0 1 0.65 V1 H0 V0.65 A0.09 0.15 0 0 0 0 0.35 Z"/>
</clipPath>

<linearGradient id="ramp">
  <stop offset="0.35" stop-color="white"/>
  <stop offset="1" stop-color="black"/>
</linearGradient>
<mask id="to-the-right" maskContentUnits="objectBoundingBox">
  <rect fill="url(#ramp)" width="1" height="1"/>
</mask>
```

</details>

---

## Use CSS masks on a drawing

A shape or a group can use the images that [mask](../../css/reference/images/masks-and-clipping.md#mask) takes, too. A gradient
that ends in `transparent` fades it out, with no `mask` element at all:

<p><img src="../../../images/svg/reference/clipping-and-masks/css-masks.webp" alt="A blue shield three times: whole, fading out towards the bottom, and fading out from its middle to its edges" width="880"></p>

```xml
<svg class="card" viewBox="0 0 120 120">
  <g class="shield">
    <path fill="#6ec6ff" d="M60 10 L102 24 V58 C102 86 84 102 60 112 C36 102 18 86 18 58 V24 Z"/>
    <path fill="#3f94d1" d="M60 10 L102 24 V58 C102 86 84 102 60 112 Z"/>
  </g>
</svg>
```

```css
.shield {
    mask: linear-gradient(black, transparent);
}
```

[mask-size](../../css/reference/images/masks-and-clipping.md#mask-size),
[mask-position](../../css/reference/images/masks-and-clipping.md#mask-position),
[mask-repeat](../../css/reference/images/masks-and-clipping.md#mask-repeat),
[mask-origin](../../css/reference/images/masks-and-clipping.md#mask-origin) and
[mask-composite](../../css/reference/images/masks-and-clipping.md#mask-composite) work on it as well. The gradient covers the
smallest rectangle that fits round the shape. At the moment,
[mask-clip](../../css/reference/images/masks-and-clipping.md#mask-clip) does nothing in an SVG.
