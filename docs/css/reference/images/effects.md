---
title: Picture effects
description: Every value for outlines, glows and shadows that follow the shape of a picture.
sidebar_position: 6
kind: reference
---

# Picture effects

<!-- remake: python tools/studio/studio.py take css/reference/images/effects -->

A **picture effect** is an outline, glow or shadow that CrystalGUI draws round a picture, following the shape of what you
can see in it. These three nyan cats have a ring of colour, an aura and a neon light round them, and none of those is in
the cat's file:

<p><img src="../../../../images/css/reference/images/effects/cat-materials.webp" alt="A clip of three flying nyan cats. The first has a ring of colours that turns round it. The second has a cyan and magenta aura swirling round it. The third has a neon light of cyan, violet and pink running round it" width="880"></p>

The effect follows the picture's **silhouette**, which is the part of it you can see. The cat's file is see-through round
its edges, so the light goes round the cat and its rainbow tail, and not round the rectangle it flies in.

Below, each picture sits on a **card**: an element that shows it as its [overlay](overlays.md#overlay), a
picture drawn in front of the element's contents. The CSS of each card is in the block called *The rest of the CSS* at
the end of its section, and each panel's label is the CSS that's different in it.

There are four kinds of effect, and the sections below try each on a pixel-art cat, a smooth star, a photo, an item and
the player:

- **Outlines** come from [stroke](#stroke). They go round the silhouette, outside it, on its edge or inside it.
- **Glows and shadows** come from [picture-shadow](#picture-shadow). They are drawn behind the silhouette, or inside it.
- **Paint over the picture** comes from [fill-image](#fill-image). It stays inside the silhouette.
- **Materials** paint any of these with a **shader**, a small program that works out the colour of each pixel,
  so the effect can move. A [material()](image-values.md#material) goes where a colour would.

[Picture effects, part 2](effects-2.md) goes further: it makes pictures look raised, glossy and lit, and changes how
glows fade.

**If you've used Photoshop, these are its layer styles,** written as CSS. Each one works from the picture's silhouette, as
a layer style works from the layer's:

| Photoshop | Here |
|---|---|
| Stroke, with its position set to Outside, Center or Inside | [stroke](#stroke) with [stroke-align](#stroke-align) set to `outset`, `center` or `inset` |
| Drop Shadow | [picture-shadow](#picture-shadow) with an offset |
| Outer Glow | [picture-shadow](#picture-shadow) with no offset |
| Inner Shadow | [picture-shadow](#picture-shadow) with `inset` |
| Color Overlay, Gradient Overlay and Pattern Overlay | [fill-image](#fill-image) |
| A style's blend mode | [stroke-blend-mode](#stroke-blend-mode), [fill-blend-mode](#fill-image) or a mode in [picture-shadow](#picture-shadow) |
| A style's opacity | [stroke-opacity](#stroke-opacity) |

---

## The nyan cat, pixel art that moves

The first picture is a flying nyan cat with no effect, so you can see what the others change. The cat's file is an
animated picture, so these are clips of it flying, and its card has [image-rendering](image-values.md#image-rendering)
set to `pixelated`, which keeps the picture's square pixels sharp:

<p><img src="../../../../images/css/reference/images/effects/cat-source.webp" alt="A clip of a flying nyan cat with its rainbow, with no effects" width="286"></p>

**Outlines** come from [stroke](#stroke). The first cat has `stroke: white` and a [stroke-width](#stroke-width) of `3px`.
The second gives [stroke-color](#stroke-color) and `stroke-width` three values each, so it has three outlines, from the
inside out: white, tomato and gold. The third's outline is inside the cat's edge, because its
[stroke-align](#stroke-align) is `inset`:

<p><img src="../../../../images/css/reference/images/effects/cat-strokes.webp" alt="A clip of three flying nyan cats. The first has a thin white outline. The second has white, red and gold outlines, from the inside out. The third has a thick red outline inside its edge" width="880"></p>

**Glows and shadows** come from [picture-shadow](#picture-shadow), which draws a shadow behind the silhouette. Its numbers
are how far across, how far down, how soft the edge is and how much bigger than the picture it is, then its colour. The
first cat has a gold glow, with no across or down and a soft edge. The second has a hard purple shadow `6px` across and
down. The third has an outline too, with a blue glow outside it:

<p><img src="../../../../images/css/reference/images/effects/cat-shadows.webp" alt="A clip of three flying nyan cats. The first has a gold glow. The second has a purple shadow to its lower right. The third has a white outline and a blue glow" width="880"></p>

**Materials** paint with a shader, so the effect moves. The first cat's outline is a ring of colours that turns round it.
The second and third are shadows: a cyan and magenta aura that swirls and crackles, and a neon light of cyan, violet and
pink that runs round the cat:

<p><img src="../../../../images/css/reference/images/effects/cat-materials.webp" alt="A clip of three flying nyan cats. The first has a ring of colours that turns round it. The second has a cyan and magenta aura swirling round it. The third has a neon light of cyan, violet and pink running round it" width="880"></p>

<details>
<summary>The rest of the CSS in these pictures</summary>

Each cat is on a dark background, and each panel's label is the CSS that's different in it. Every cat comes from this
rule:

```css
.card {
    width: 150px;
    height: 90px;
    overlay: url("mymod:textures/gui/nyan-cat.webp");
    overlay-size: contain;
    image-rendering: pixelated;
}
```

</details>

---

## The star, a smooth shape that turns

This is a white six-point star that turns round and round. It is drawn at 512 pixels across, so its edges are smooth and
the card doesn't use `pixelated`. A white outline would disappear against a white star, so its outlines and glows use
colours:

<p><img src="../../../../images/css/reference/images/effects/star-source.webp" alt="A clip of a white six-point star that turns" width="286"></p>

The first star has a cyan `stroke` of `3px`. The second has cyan, tomato and gold outlines from the inside out. The third
has a thick red outline that is inside the star's edge, so it cuts into the points:

<p><img src="../../../../images/css/reference/images/effects/star-strokes.webp" alt="A clip of three turning stars. The first has a thin cyan outline. The second has cyan, red and gold outlines, from the inside out. The third has a thick red outline inside its edge" width="880"></p>

The first star has a gold glow, and the second a hard purple shadow `6px` across and down. The third has a tomato outline
with a blue glow outside it:

<p><img src="../../../../images/css/reference/images/effects/star-shadows.webp" alt="A clip of three turning stars. The first has a gold glow. The second has a purple shadow to its lower right. The third has a red outline and a blue glow" width="880"></p>

A ring of colours turns round the first star, a cyan and magenta aura crackles round the second, and a neon light runs
round the third:

<p><img src="../../../../images/css/reference/images/effects/star-materials.webp" alt="A clip of three turning stars. The first has a ring of colours that turns round it. The second has a cyan and magenta aura swirling round it. The third has a neon light of cyan, violet and pink running round it" width="880"></p>

<details>
<summary>The rest of the CSS in these pictures</summary>

Every star comes from this rule, and each panel's label is the CSS that's different in it:

```css
.card {
    width: 150px;
    height: 90px;
    overlay: url("mymod:textures/gui/star.webp");
    overlay-size: contain;
}
```

</details>

---

## A photo, smooth and see-through

This is a photo of a smiling man in a red Mario cap. Its file is 300 pixels square and see-through round the man, so the
effects follow his cap and head and not the square. It isn't pixel art, so the card doesn't use `pixelated`:

<p><img src="../../../../images/css/reference/images/effects/mario-source.webp" alt="A photo of a smiling man in a red Mario cap, with a Mario moustache and a round nose, on a see-through background" width="286"></p>

The photo ends at the man's shoulders, so the outlines go along its bottom edge too. The first photo has a white
outline, the second has white, tomato and gold, and the third has a thick red outline inside the edge:

<p><img src="../../../../images/css/reference/images/effects/mario-strokes.webp" alt="Three photos of the man in the cap. The first has a thin white outline. The second has white, red and gold outlines, from the inside out. The third has a thick red outline inside its edge" width="880"></p>

A gold glow, a hard purple shadow, and a white outline with a blue glow:

<p><img src="../../../../images/css/reference/images/effects/mario-shadows.webp" alt="Three photos of the man in the cap. The first has a gold glow. The second has a purple shadow to its lower right. The third has a white outline and a blue glow" width="880"></p>

A ring of colours, an aura and a neon light, as on the cat and the star:

<p><img src="../../../../images/css/reference/images/effects/mario-materials.webp" alt="A clip of three photos of the man in the cap. The first has a ring of colours that turns round him. The second has a cyan and magenta aura swirling round him. The third has a neon light of cyan, violet and pink running round him" width="880"></p>

<details>
<summary>The rest of the CSS in these pictures</summary>

Every photo comes from this rule, and each panel's label is the CSS that's different in it:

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

## An item, a picture Minecraft draws

An item's icon is a picture too, but one that Minecraft draws for you. An [itemview](../../reference/element-types.md) shows an
item, and its picture is the part `icon`, which [Style the parts of an element](../../core/07-style-element-parts-with-part.md)
explains. These pictures use `itemview::part(icon)` to reach it. The first is a diamond sword with no effect:

<p><img src="../../../../images/css/reference/images/effects/sword-source.webp" alt="A diamond sword, with no effects" width="286"></p>

The effects are the same as the cat's. The first sword has a white outline, the second has white, tomato and gold outlines
from the inside out, and the third has a thick red outline inside its edge:

<p><img src="../../../../images/css/reference/images/effects/sword-strokes.webp" alt="Three diamond swords. The first has a thin white outline. The second has white, red and gold outlines, from the inside out. The third has a thick red outline inside its edge" width="880"></p>

A gold glow, a hard purple shadow, and a white outline with a blue glow:

<p><img src="../../../../images/css/reference/images/effects/sword-shadows.webp" alt="Three diamond swords. The first has a gold glow. The second has a purple shadow to its lower right. The third has a white outline and a blue glow" width="880"></p>

A ring of colours, an aura and a neon light, which move:

<p><img src="../../../../images/css/reference/images/effects/sword-materials.webp" alt="A clip of three diamond swords. The first has a ring of colours that turns round it. The second has a cyan and magenta aura swirling round it. The third has a neon light of cyan, violet and pink running round it" width="880"></p>

<details>
<summary>The rest of the CSS in these pictures</summary>

Every sword is an `itemview` of `minecraft:diamond_sword`, and each panel's label is the CSS that's different in it. They
come from this rule:

```css
.card {
    width: 120px;
    height: 120px;
}
```

</details>

---

## The player, a picture that changes shape

An [entityview](../../reference/element-types.md) shows a creature as Minecraft draws it. This one shows the player, turned
30 degrees from you and walking, with its pose set to `body -30 head -30 0 walk 0.421`. The last number is how fast it
walks, chosen so that one step cycle takes `1.12` seconds and the clips loop. Its arms and legs swing, so its silhouette
changes every frame, and the effect follows it each time:

<p><img src="../../../../images/css/reference/images/effects/player-source.webp" alt="A clip of the Minecraft player turned a little from the viewer, walking" width="286"></p>

The same three outlines, on the walking player:

<p><img src="../../../../images/css/reference/images/effects/player-strokes.webp" alt="A clip of three walking players. The first has a thin white outline. The second has white, red and gold outlines, from the inside out. The third has a thick red outline inside its edge" width="880"></p>

A gold glow, a hard purple shadow, and a white outline with a blue glow:

<p><img src="../../../../images/css/reference/images/effects/player-shadows.webp" alt="A clip of three walking players. The first has a gold glow. The second has a purple shadow to its lower right. The third has a white outline and a blue glow" width="880"></p>

A ring of colours, an aura and a neon light:

<p><img src="../../../../images/css/reference/images/effects/player-materials.webp" alt="A clip of three walking players. The first has a ring of colours that turns round it. The second has a cyan and magenta aura swirling round it. The third has a neon light of cyan, violet and pink running round it" width="880"></p>

<details>
<summary>The rest of the CSS in these pictures</summary>

Every player is an `entityview` with that pose, and each panel's label is the CSS that's different in it. They come from
this rule:

```css
.card {
    width: 80px;
    height: 112px;
}
```

</details>

---

## Which pictures take effects

An effect is drawn round **a picture that an element shows in front of its contents**, which is an
[overlay](overlays.md#overlay), or the picture inside a `pictureview`, such as an item's icon. These are the pictures
this page uses from files: a flying cat, a spinning star and a photo, each see-through round its edges:

<p><img src="../../../../images/css/reference/images/effects/files.webp" alt="A clip of three pictures, each named: nyan-cat.webp is a flying nyan cat with its rainbow, star.webp is a white star that turns, and mario.png is a photo of a smiling man in a red Mario cap" width="880"></p>

An item's icon works too. Its picture is the part `icon`, which [Style the parts of an
element](../../core/07-style-element-parts-with-part.md) explains, so the diamond sword's cards use `itemview::part(icon)`.
The player is an `entityview`, which is a picture itself, so its cards use the view. Their sections are above.

**Some pictures can't have an effect,** because they have no single silhouette:

- **A picture drawn as a background, a [border image](../borders/border-images.md), an [outline](../borders/outlines.md)
  or a [mask](masks-and-clipping.md#mask)** takes none. Only an [overlay](overlays.md#overlay) and a `pictureview` do.
- **A picture with stretching sides, or one that repeats,** such as [sprite()](image-values.md#sprite) with sides, takes
  none. Its edges stretch, so there's no one shape. The log says so, once.
- **Gradients, grids, shapes and lists of images** take none.
- **Icons and animated pictures do.** An animated picture's outline follows each frame.

---

## The properties

| Property | What it does |
|---|---|
| [fill-image](#fill-image) | paints over the picture |
| [stroke](#stroke) | sets the colour of the outline, or what paints it |
| [stroke-color](#stroke-color) | sets the outline's colour, or several outlines' colours |
| [stroke-width](#stroke-width) | sets how thick each outline is |
| [stroke-image](#stroke-image) | paints the outline with a gradient, a picture or a material |
| [stroke-opacity](#stroke-opacity) | makes the outline see-through |
| [stroke-blend-mode](#stroke-blend-mode) | chooses how the outline mixes |
| [stroke-align](#stroke-align) | puts the outline outside the picture's edge, on it or inside it |
| [paint-order](#paint-order) | chooses whether the picture or its outline is in front |
| [picture-shadow](#picture-shadow) | draws glows and shadows |

In the examples, `.card` is the card from the start of the page. **These properties also draw text outlines,** and all
but `picture-shadow` are inherited. So an outline set on a container reaches the pictures and the text inside it. Text has
its own page for them.

---

## fill-image

Paints over a picture, keeping its shape.

A gradient, a picture, a repeated pattern or a material goes over the picture and stops at the edge of the silhouette,
like Photoshop's overlays:

<p><img src="../../../../images/css/reference/images/effects/fill-image.webp" alt="Nine pictures painted over: a star in a sunset gradient, a man in a red cap fading to dark blue, a see-through rainbow cat, a star in a ring of colours, the man under a jewelled weave, a star of jewels, a star on fire, a cat in swirling light and the man with a red edge" width="880"></p>

```css
.card {
    fill-image: linear-gradient(#ffe600, #ff007a 50%, #4a00ff);
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | no paint | `fill-image: none` |
| A [gradient](gradients.md) | stretches over the picture | `fill-image: linear-gradient(gold, tomato)` |
| A [url()](image-values.md#url) | stretches a picture over it | `fill-image: url("mymod:textures/gui/jewels.png")` |
| A [pattern()](image-values.md#pattern) | repeats a picture over it | `fill-image: pattern(url("mymod:textures/gui/jewels.png"), 0.5)` |
| A [material()](image-values.md#material) | paints it with a shader, which can move. It needs [`Material { Primitive Effect }`](#stroke-image) | `fill-image: material(mymod:flow)` |
| Several, with commas | layers them, the first on top | `fill-image: material(mymod:flow), linear-gradient(gold, tomato)` |

**Mix the paint with the picture** with [fill-opacity](../text/effects.md#fill-opacity), which makes the paint
see-through, and [fill-blend-mode](../text/effects.md#fill-blend-mode), which takes any
[blend mode](blend-modes.md#every-mode). Here the same gradient is mixed six ways:

<p><img src="../../../../images/css/reference/images/effects/fill-blend.webp" alt="A man in a red cap six times under a sunset gradient, mixed by normal, multiply, screen, overlay, color and difference" width="880"></p>

- **[fill-color](../text/effects.md#fill-color) does nothing to a picture.** For one flat colour, write a gradient of that
  colour twice, such as `linear-gradient(gold, gold)`.

**How it combines:** it draws over the picture and under the outline, and shadows are cast from the same shape as before.

**Default:** `none` · **Inherited:** yes · **Animates:** yes. A gradient of the same kind slides to the other, a
material's values blend, and a different image fades in

**Used in:** no guides at the moment

---

## stroke

Draws an outline round a picture, in a colour or with a material.

Without a width, the outline is `1px`. The first photo has no outline, the second has a thin gold one, and the third has
a thick outline that changes colour as it goes round:

<p><img src="../../../../images/css/reference/images/effects/stroke.webp" alt="A clip of three photos of a man in a red Mario cap. The first has no outline. The second has a thin gold outline. The third has a thick outline whose colours go round it" width="880"></p>

```css
.card {
    stroke: gold;
    stroke-align: outset;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | removes the outline | `stroke: none` |
| A colour | draws the outline in it. Write it last | `stroke: gold` |
| A [material()](image-values.md#material), then a colour if you want | paints the outline with a material. It needs [`Material { Primitive Effect }`](#stroke-image) | `stroke: material(mymod:flow)` |

**How it combines:** `stroke` is a [shorthand](../shorthands.md) for [stroke-color](#stroke-color) and
[stroke-image](#stroke-image). It doesn't set [stroke-width](#stroke-width), so write the width on its own line.

- **It's inherited.** An outline on a container is on every picture and every word inside it.

**Default:** no outline, because the colour is `transparent` · **Inherited:** yes · **Animates:** the colour does, and a
material can change its values

**Used in:** no guides at the moment

---

## stroke-color

Sets the colour of the outline. A list gives you several outlines, one inside the next.

The first sword has one outline. The second has two, and the third three. **The first colour in the list is on top,** so
the widths count outwards from the picture and the last colour is the outermost:

<p><img src="../../../../images/css/reference/images/effects/stroke-color.webp" alt="Three diamond swords. The first has a gold outline. The second has a white outline inside a red one. The third has white, red and gold outlines, from the inside out" width="880"></p>

```css
.card {
    stroke-color: white, tomato, gold;
    stroke-width: 2px, 5px, 8px;
    stroke-align: outset;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| A colour | draws an outline in it | `stroke-color: #d9a93f` |
| `currentcolor` | uses the element's own [color](../text/effects.md#color) | `stroke-color: currentcolor` |
| `transparent` | draws nothing | `stroke-color: transparent` |
| Several colours, with commas | draws one outline for each, each with the width in the same place in [stroke-width](#stroke-width) | `stroke-color: white, gold` |

**How it combines:** the colour needs a width. The first colour in the list is the layer that [stroke-width](#stroke-width)
puts first.

**Default:** `transparent` · **Inherited:** yes · **Animates:** yes, if both lists have the same number of colours

**Used in:** no guides at the moment

---

## stroke-width

Sets how thick the outline is.

These outlines on the cat are `1px`, `4px` and `8px` thick:

<p><img src="../../../../images/css/reference/images/effects/stroke-width.webp" alt="A clip of three flying nyan cats with white outlines. They are thin, medium and thick" width="880"></p>

```css
.card {
    stroke-color: white;
    stroke-width: 4px;
    stroke-align: outset;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| A length | sets how thick the outline is, in `px` | `stroke-width: 4px` |
| A percentage | is part of the element's font size, so use `px` for pictures | `stroke-width: 20%` |
| Several, with commas | gives each outline in [stroke-color](#stroke-color) its own width. A short list starts again from its first | `stroke-width: 2px, 6px` |

- **A width of `0` draws nothing.** Negative widths don't work.

**How it combines:** where the width goes depends on [stroke-align](#stroke-align). Normally, the outline is outside the
picture's edge.

**Default:** `1px` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

## stroke-image

Paints the outline with a gradient, a picture or a material.

A gradient or a picture stretches over the whole outline. A
[distance-gradient()](gradients.md#distance-gradient) runs outwards from the silhouette instead:

<p><img src="../../../../images/css/reference/images/effects/stroke-paints.webp" alt="Six outlines painted with images: a rainbow round a star, a sunset round a cat, a ring of colours round a man, bands of white, blue and purple round a star, small jewels round a star and big ones round a man" width="880"></p>

**A material gives the outline colours and movement of its own.**

These are three materials on the walking player. The first colours the outline all the way round, and the colours go round
with time. The second is an aura of swirling, crackling light. The third is a neon light that runs round the player:

<p><img src="../../../../images/css/reference/images/effects/stroke-image.webp" alt="A clip of three walking players. The first has a ring of colours that turns round it. The second has a ring of cyan and magenta light that swirls and crackles. The third has a neon light of cyan, violet and pink running round it" width="1011"></p>

```css
.card {
    stroke-image: material(mymod:flow);
    stroke-width: 3px;
    stroke-align: outset;
}
```

**A [material](image-values.md#material) that paints an outline needs `Material { Primitive Effect }`.** That line tells
CrystalGraphics that the shader paints one step of an effect, such as an outline or a shadow, and not a whole element. A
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

`flow.shader` finds the colour by how far round the picture each pixel is. The second is `aura-picture.shader`, which
uses noise for an aura of cyan and magenta light that swirls and crackles. It has three properties that CSS can change, as
[Change a material from CSS](image-values.md#change-a-material-from-css) explains:

```glsl
// assets/mymod/shaders/ui/aura-picture.shader
#domain ui
#include "crystalgraphics:shaders/lib/noise.glsl"

// For an outline, a fill or a shadow, which draw with the Effect primitive
Material { Primitive Effect }

Properties {
    _Inner ("Inner colour", color) = #1af2ff
    _Outer ("Outer colour", color) = #ff1ad9
    _Speed ("Speed", float) = 1
}

void surface(in CgUiInput i, inout CgUiSurface s) {
    float turn = CG_TIME * _Speed * 6.2831853 / 3.36;
    vec2 p = i.local - i.size * 0.5;                                    // from the middle
    float around = atan(p.y, p.x) / 6.2831853;                          // 0 to 1, round the card
    float close = i.distance.w;                                         // 1 beside the card, 0 at the far end

    vec2 drift = vec2(cos(turn), sin(turn)) * 1.6;                      // noise moving in a circle, so it loops
    float noise = fbm4(i.local / 12.0 + drift);
    float arcs = pow(1.0 - abs(noise - fbm4(i.local / 9.0 - drift.yx)), 12.0);    // thin crackling lines
    float tail = fract(around * 2.0 - turn / 6.2831853);                // 0 to 1, twice round the card
    float comet = pow(tail, 4.0) * smoothstep(1.0, 0.9, tail);          // two bright heads with long tails

    // the colour flows round the card, and burns towards white where it is hottest
    vec3 colour = mix(_Outer.rgb, _Inner.rgb, 0.5 + 0.5 * sin(around * 12.566371 - turn + noise * 4.0));
    float hot = pow(close, 5.0) * 0.4 + arcs * 0.45 + comet * close * 0.7;
    colour = colour * (1.15 + comet * 0.6) + hot * 0.55;

    s.color = vec4(colour, clamp(close * 0.9 + comet * 0.9 + arcs, 0.0, 1.0));
    s.premultiplied = false;
}
```

```yaml
# assets/mymod/materials/aura-picture.yaml
# material(mymod:aura-picture) in CSS names this file, not the .shader. This file then names the shader.
_v: 1                                  # the version of the file's format
shader: mymod:shaders/ui/aura-picture.shader
```

The third is `neon-picture.shader`. It runs a light round the picture, in cyan, violet and pink, that is brightest in two
stretches and fades away from the picture's edge. It has three colour properties:

```glsl
// assets/mymod/shaders/ui/neon-picture.shader
#domain ui

// For an outline, a fill or a shadow, which draw with the Effect primitive
Material { Primitive Effect }

Properties {
    _First  ("First colour", color)  = #0dd9ff   // cyan
    _Second ("Second colour", color) = #8540ff   // violet
    _Third  ("Third colour", color)  = #ff33a1   // pink
}

void surface(in CgUiInput i, inout CgUiSurface s) {
    vec2 p = i.local - i.size * 0.5;
    float turn = atan(p.y, p.x) / 6.2831853 - CG_TIME / 3.36;
    float light = 0.55 + 0.8 * pow(0.5 + 0.5 * cos(turn * 12.566371), 3.0);
    float glow = clamp(pow(i.distance.w, 1.5) * light, 0.0, 1.0);
    float c = 0.5 + 0.5 * cos(turn * 6.2831853);
    float d = 0.5 + 0.5 * sin(turn * 6.2831853);
    vec3 rim = mix(_First.rgb, _Second.rgb, c);
    rim = mix(rim, _Third.rgb, d * d);
    s.color = vec4(rim + pow(glow, 6.0) * 0.35, clamp(glow * 1.15, 0.0, 1.0));
    s.premultiplied = false;
}
```

```yaml
# assets/mymod/materials/neon-picture.yaml
# material(mymod:neon-picture) in CSS names this file, not the .shader. This file then names the shader.
_v: 1                                  # the version of the file's format
shader: mymod:shaders/ui/neon-picture.shader
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | no image | `stroke-image: none` |
| A [gradient](gradients.md) | colours the outline with it | `stroke-image: linear-gradient(gold, tomato)` |
| A [url()](image-values.md#url) | stretches a picture over the outline | `stroke-image: url("mymod:textures/gui/jewels.png")` |
| A [pattern()](image-values.md#pattern) | repeats a picture over it | `stroke-image: pattern(url("mymod:textures/gui/jewels.png"), 0.5)` |
| A [material()](image-values.md#material) | paints the outline with it. Its colours cover the outline, and the picture's edge decides its shape | `stroke-image: material(mymod:flow)` |

**How it combines:** it paints over [stroke-color](#stroke-color) in the same layer, so a colour is what you see wherever
the image is see-through. It doesn't set the width, so write [stroke-width](#stroke-width) too.

**Default:** `none` · **Inherited:** yes · **Animates:** yes. A material's values blend, and a different material fades in

**Used in:** no guides at the moment

---

## stroke-opacity

Makes every outline of an element see-through.

These outlines on the photo are fully solid, half see-through and mostly see-through:

<p><img src="../../../../images/css/reference/images/effects/stroke-opacity.webp" alt="Three photos of a man in a red Mario cap with white outlines. The first is solid. The second is grey, half see-through. The third is faint" width="880"></p>

```css
.card {
    stroke-color: white;
    stroke-width: 6px;
    stroke-align: outset;
    stroke-opacity: 0.5;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| A number from `0` to `1` | `1` is solid, and `0` is invisible | `stroke-opacity: 0.5` |

**How it combines:** it makes every outline see-through, on top of any see-through colour.

**Default:** `1` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

## stroke-blend-mode

Chooses how an outline mixes with what's under it.

`normal` covers the picture. `plus-lighter` adds the outline's colour to it, so the outline makes the picture's edge
brighter. Both of these outlines are inside the diamond sword's edge, so they cover it:

<p><img src="../../../../images/css/reference/images/effects/stroke-blend-mode.webp" alt="Two diamond swords with a purple outline inside their edges. With normal, the outline is dark purple. With plus-lighter, it is lighter and the sword's edge shows through" width="691"></p>

On the photo, `normal` leaves a flat purple outline over the edge of the picture. `plus-lighter` adds the purple to the
photo's own colours, so it turns pink over the red cap and lilac over the grey shirt:

<p><img src="../../../../images/css/reference/images/effects/stroke-blend-mode-photo.webp" alt="Two photos of a man in a red Mario cap with a purple outline inside their edges. With normal, the outline is dark purple. With plus-lighter, it is lighter and the photo's edge shows through" width="691"></p>

**Every other blend mode works too.** These are six of them, with the same purple outline:

<p><img src="../../../../images/css/reference/images/effects/stroke-blend-wall.webp" alt="A man in a red cap six times with a purple outline inside his edge, mixed by multiply, screen, overlay, difference, color and hard-mix" width="880"></p>

A mode only shows where there's something under the outline. Outside the picture's edge, with nothing drawn behind, the
outline looks the same in every mode.

```css
.card {
    stroke-color: #8540ff;
    stroke-width: 6px;
    stroke-align: inset;
    stroke-blend-mode: plus-lighter;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | covers what's under it | `stroke-blend-mode: normal` |
| `plus-lighter` | adds its light to what's under it | `stroke-blend-mode: plus-lighter` |
| Any other [blend mode](blend-modes.md#every-mode) | mixes it as that mode says | `stroke-blend-mode: multiply` |
| Several, with commas | gives each outline its own, one for each layer in [stroke-color](#stroke-color) | `stroke-blend-mode: normal, plus-lighter` |

**How it combines:** it mixes each layer of [stroke-color](#stroke-color) and [stroke-image](#stroke-image) with what's drawn under it.

**Default:** `normal` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

## stroke-align

Chooses whether the outline is outside the picture's edge, on it, or inside it.

All three outlines are `6px` thick. The first is wholly outside the photo. The second is half outside and half inside, and
the third is wholly inside, over the photo's own edge:

<p><img src="../../../../images/css/reference/images/effects/stroke-align.webp" alt="Three photos of a man in a red Mario cap with gold outlines. The first outline is outside the photo. The second is half over its edge. The third is inside it" width="880"></p>

```css
.card {
    stroke-color: gold;
    stroke-width: 6px;
    stroke-align: inset;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `outset` | puts the whole outline outside the edge | `stroke-align: outset` |
| `center` | puts half outside and half inside | `stroke-align: center` |
| `inset` | puts the whole outline inside | `stroke-align: inset` |

**How it combines:** it needs a colour and a width to be seen. [paint-order](#paint-order) decides whether a centred or
inset outline is in front of the picture.

**Default:** `center` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

## paint-order

Chooses what is drawn in front: the picture, its outline, or its shadows.

An outline that's wholly outside a picture is always behind it. The order matters when the outline is on the edge or inside
it. These outlines are `12px` thick and centred on the photo's edge. With `normal`, the outline covers half of the edge.
With `stroke`, the photo is in front, so you only see the outer half:

<p><img src="../../../../images/css/reference/images/effects/paint-order.webp" alt="Two photos of a man in a red Mario cap with thick red outlines centred on their edges. With normal, the outline covers the photo's edge. With stroke, the photo is in front, so the outline looks thinner" width="583"></p>

```css
.card {
    stroke-color: tomato;
    stroke-width: 12px;
    stroke-align: center;
    paint-order: stroke;
}
```

**Values**

Use `normal`, or write the layers you want in order, from the back to the front:

| Value | What it does | Try |
|---|---|---|
| `normal` | puts the outline in front of the picture, unless it's outside the edge | `paint-order: normal` |
| `stroke` | puts the outline behind the picture | `paint-order: stroke` |
| `fill` | is the picture. Written first, it puts the picture behind the outline | `paint-order: fill stroke` |
| `shadow` and `inset-shadow` | place the shadows. Without them, [picture-shadow](#picture-shadow)'s outer shadows are at the back, and its inset ones are in front | `paint-order: stroke fill inset-shadow` |
| `stroke(2)` | is one outline from the list, counted from the top | `paint-order: stroke(2) fill stroke(1)` |

- **Each word can be written once.** Anything you leave out goes after the ones you write.

**How it combines:** it only moves the outlines and shadows that are drawn. It doesn't change them.

**Default:** `normal` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

## picture-shadow

Draws shadows and glows round a picture's silhouette.

These are a gold glow round a star, a purple shadow below and to the right of a cat, and a red shadow inside a star. Then
come a cat with an outline and a glow that adds light, a star with three layers at once, and a cat whose red glow is cast
from the cat alone:

<p><img src="../../../../images/css/reference/images/effects/picture-shadow.webp" alt="A clip of six pictures. A star with a gold glow, a cat with a purple shadow below and to the right, a star with a red shadow inside its edge, a cat with a purple outline and a pink glow, a star with three layers of cyan, red and gold, and a cat with a white outline and a red glow" width="880"></p>

```css
.card {
    picture-shadow: 0 0 14px 6px gold;
}
```

**Values**

Write `none`, or one or more shadows with commas between them. The first is in front. Each has these parts, which are the
same as [text-shadow](../text/effects.md#text-shadow)'s, with spaces between them:

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Across** | moves the shadow to the right. A negative length moves it left | you can't | `picture-shadow: 6px 0` |
| **Down** | moves the shadow down. A negative length moves it up | you can't | `picture-shadow: 0 6px` |
| **Blur** | softens its edge. A bigger length is softer, and reaches further. It can't be negative | `0`, a sharp edge | `picture-shadow: 0 0 12px` |
| **Spread** | makes it bigger than the picture on every side. It can't be negative | `0` | `picture-shadow: 0 0 12px 6px` |
| **Colour** | sets its colour | the element's [color](../text/effects.md#color) | `picture-shadow: 0 0 12px gold` |
| `inset` | draws it inside the picture, in front of it. [Inner glows and shadows](#inner-glows-and-shadows) shows it | outside, behind it | `picture-shadow: inset 4px 4px 6px black` |
| A [blend mode](blend-modes.md#every-mode) | mixes it with what's under it. `plus-lighter` adds its light, as a glow does | covers it | `picture-shadow: 0 0 12px 4px gold plus-lighter` |
| `fill` | casts it from the picture alone, not from its outline | the outline is part of the shape | `picture-shadow: 0 0 8px red fill` |
| A [gradient](gradients.md), [url()](image-values.md#url), [pattern()](image-values.md#pattern) or [material()](image-values.md#material) | paints it, in place of the colour. A material needs [`Material { Primitive Effect }`](#stroke-image) | | `picture-shadow: 0 0 10px 8px material(mymod:aura-picture)` |

- **A shadow with no offset is a glow.**
- **A shadow includes the outline,** unless it has `fill`.
- **A shadow doesn't take up any space,** and players can't click it.
- **[Picture effects, part 2](effects-2.md) has more words for shadows,** such as `contour()`, which changes how a glow
  fades, and `noise()`.

### Paint and mix a shadow

A gradient, a picture or a pattern takes the colour's place, and a blend mode mixes the shadow with what's under it. The
first four are painted, and the last two are inner shadows that darken and brighten the picture:

<p><img src="../../../../images/css/reference/images/effects/shadow-paints.webp" alt="Six shadows: bands of white and green round a star, a rainbow shadow below a cat, a ring of colours round a star, jewels round a cat, a pink shade inside a man's edge and a blue light inside it" width="880"></p>

### Inner glows and shadows

Write `inset` and the shadow is drawn inside the picture's silhouette, in front of it. It starts at the silhouette's edge
and fades towards the middle:

<p><img src="../../../../images/css/reference/images/effects/inset-shadows.webp" alt="A clip of six pictures. A white star with a cyan rim inside its edge. A white star that is dark along its top and left insides. A white star with a swirling cyan and magenta aura inside its edge. A pixel-art cat with a gold rim inside its silhouette. Mario's face with a red rim inside it, and Mario's face darkened towards its edges" width="880"></p>

- **A shadow with no offset is an inner glow:** a rim along the inside of the silhouette, like the first star, the cat and
  the first Mario.
- **An offset darkens the edges on the side the shadow comes from.** With `4px 4px`, those are the top and left insides,
  like the second star.
- **A big blur and no spread make a vignette,** as on the last Mario: the picture darkens towards its edges and stays
  as it is in the middle.
- **A material takes the place of the colour,** as the swirling aura on the third star does. It needs
  [`Material { Primitive Effect }`](#stroke-image), as an outer shadow's does.

```css
.card {
    picture-shadow: 0 0 10px 3px #4fd8ff inset;
}
```

[Inner glows and shadows](../text/effects.md#inner-glows-and-shadows) has more on what an inner shadow can be painted
with, how several make a bevel, and how [paint-order](#paint-order) moves them.

### picture-shadow, box-shadow or drop-shadow()

All three can make a glow, but they follow different shapes. [box-shadow](../borders/box-shadow.md#box-shadow) follows the
card's box, [drop-shadow()](filters.md#the-drop-shadow-function) follows everything the card draws, including the word,
and `picture-shadow` follows the picture alone. [box-shadow's page](../borders/box-shadow.md#box-shadow-drop-shadow-picture-shadow-or-text-shadow) compares them, and
[text-shadow](../text/effects.md#text-shadow), on one card with the same glow:

<p><img src="../../../../images/css/reference/borders/box-shadow/shadows-compared.webp" alt="A clip of four cards with a turning star and the word Rank, each with a gold glow. With box-shadow, the glow is round the whole card. With drop-shadow, it is round the star and the word. With picture-shadow, it is round the star. With text-shadow, it is round the word" width="592"></p>

---

### How picture-shadow behaves and changes

- **It's not inherited.** A shadow on a container doesn't reach the pictures inside it.
- **Players can't point at it or click it,** and it doesn't move anything.

**How it combines:** a shadow includes the [outline](#stroke), the first shadow in a list is on top, and a [bevel](effects-2.md#bevel) draws over them all.

**Default:** `none` · **Inherited:** no · **Animates:** yes. The lengths and colours change smoothly. A material that's
the same on both sides blends its values, and a different one fades in

**Used in:** no guides at the moment

---

## How effects change

An outline's colour and width, and a shadow, change gradually with [transition](../motion/transitions.md#transition).
In this clip, the pointer reaches each card. The first outline grows from `1px` to `8px`, the second changes from cyan to
tomato, and a glow fades in round the third:

<p><img src="../../../../images/css/reference/images/effects/change.webp" alt="A clip of the pointer reaching a cat, a star and a photo, then leaving. The cat's outline grows thicker. The star's outline changes from cyan to red. The photo gets a gold glow. Each goes back when the pointer leaves" width="880"></p>

```css
.card {
    transition: picture-shadow 0.6s;
}

.card:hover {
    picture-shadow: 0 0 16px 6px gold;
}
```

The first two cards have `stroke: gold; transition: stroke-width 0.6s;` and `stroke: #4fd8ff; stroke-width: 6px; transition:
stroke-color 0.6s;`, with the same hover rule as above for the property they change.

### Change a material's values

A material's properties change smoothly too. Writing the property after the material's name, as
[Change a material from CSS](image-values.md#change-a-material-from-css) explains, gives a different look, and a
transition blends from one to the other. As the pointer reaches these pictures, the star's aura turns from cyan and
magenta to fire, the cat's neon turns from cyan, violet and pink to mint and teal, and the photo's aura turns mint:

<p><img src="../../../../images/css/reference/images/effects/change-values.webp" alt="A clip of the pointer reaching a star, a cat and a photo, then leaving. The star's cyan and magenta aura turns to yellow and orange fire. The cat's neon turns from cyan, violet and pink to mint and teal. The photo's aura turns from cyan and magenta to mint. Each goes back when the pointer leaves" width="880"></p>

```css
.card {
    picture-shadow: 0 0 10px 8px material(mymod:aura-picture);
    transition: picture-shadow 0.8s;
}

.card:hover {
    picture-shadow: 0 0 10px 8px material(mymod:aura-picture, _Inner #ffe14a, _Outer #ff3a1f);
}
```

**It has to be the same material on both sides.** The cat's card is the same, with `mymod:neon-picture` and its three
colours `_First`, `_Second` and `_Third`. The photo's card changes `_Inner` and `_Outer` to mint and teal.

### Fade from one material to another

Two different materials can't blend values, because they have different properties. They fade from one into the other
instead. Here the cat's outline fades from the ring of colours to the aura, the star's shadow from the aura to the neon,
and the photo's outline from the neon to the ring:

<p><img src="../../../../images/css/reference/images/effects/change-materials.webp" alt="A clip of the pointer reaching a cat, a star and a photo, then leaving. The cat's outline fades from a ring of colours to a pale crackling aura. The star's shadow fades from a crackling aura to a neon light. The photo's outline fades from a neon light to a ring of colours. Each fades back when the pointer leaves" width="880"></p>

```css
.card {
    stroke-image: material(mymod:flow);
    stroke-width: 6px;
    stroke-align: outset;
    transition: stroke-image 0.8s;
}

.card:hover {
    stroke-image: material(mymod:aura-picture);
}
```

The star's card is the same with `picture-shadow: 0 0 10px 8px material(mymod:aura-picture)` and
`transition: picture-shadow 0.8s`, and `material(mymod:neon-picture)` on hover. The photo's card starts with
`stroke-image: material(mymod:neon-picture)` and ends on `flow`.

### Make a material's shadow grow

A shadow's lengths change at the same time as its material. Here each shadow starts small and grows as the pointer
reaches the picture, and the aura and the neon keep moving while it does. The photo's aura also turns to fire:

<p><img src="../../../../images/css/reference/images/effects/change-grow.webp" alt="A clip of the pointer reaching a star, a cat and a photo, then leaving. The star's aura grows from a thin line to a wide crackling glow. The cat's neon grows from a thin line to a wide glow. The photo's aura grows and turns from cyan and magenta to yellow and orange fire. Each shrinks back when the pointer leaves" width="880"></p>

```css
.card {
    picture-shadow: 0 0 4px 0 material(mymod:aura-picture);
    transition: picture-shadow 0.8s;
}

.card:hover {
    picture-shadow: 0 0 12px 10px material(mymod:aura-picture);
}
```

The cat's card is the same with `mymod:neon-picture` and `0 0 14px 10px`. The photo's grows to `0 0 10px 8px` and changes
`_Inner` to `#ffe14a` and `_Outer` to `#ff3a1f`, which are the colours of fire.

**Used in:** no guides at the moment
