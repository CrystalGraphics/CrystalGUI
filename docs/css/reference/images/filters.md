---
title: Filters
description: Every value for making elements see-through, blurring or recolouring them, adding shadows, and making glass with CSS.
sidebar_position: 5
kind: reference
---

# Filters

<!-- remake: python tools/studio/studio.py take css/reference/images/filters -->

A **filter** changes how an element looks after CrystalGUI has drawn it, like a filter on a photo. The most basic filter
makes an element see-through. Others can blur it, change its colours or give it a shadow. Filters can also change what's
behind an element, like frosted glass does. They don't change the element's size, or move the elements around it.

Here's the same see-through gold card in front of a picture of a rotunda, with different filters. The sixth card blurs
the rotunda behind it, but not itself. The bottom row uses a [material()](image-values.md#material), which is a shader of
your own. This one makes things waver: on the left, the card and its word, and on the right, only the rotunda behind the
card. [A material as a filter](#a-material-as-a-filter) shows the shader.

<p><img src="../../../../images/css/reference/images/filters/overview.webp" alt="A clip of eight see-through gold cards with the word Card, in front of a rotunda, in two columns. The first is unchanged. The second is much more see-through. The third is blurry. The fourth is grey. The fifth has a dark shadow below and to its right. In the sixth, the rotunda behind the card is blurry, but the card is sharp. In the seventh, the card's sides and its word wave from side to side. In the eighth, the card stays still, and the rotunda behind it waves" width="724"></p>

<details>
<summary>The rest of the CSS in this picture</summary>

Each label is the CSS that's different in that card. Each card has this CSS too:

```css
.card {
    width: 120px;
    height: 70px;
    align-items: center;
    justify-content: center;
    border-radius: 10px;
    color: #2b1d0c;
    background: #d9a93fbb;
}
```

</details>

This page starts with the most basic one:

| Property | What it does |
|---|---|
| [opacity](#opacity) | makes an element and the elements inside it see-through, with only one number |
| [filter](#filter) | blurs an element, changes its colours or gives it a shadow, along with the elements inside it |
| [backdrop-filter](#backdrop-filter) | blurs, recolours or bends what players see behind an element, like glass |

In the examples, `.page` is a page that fills its window, and `.card` is an element inside a page.

- **An amount** is a number, such as `0.5`.
- **An angle** is a number and a unit: `deg` (degrees, 360 in a full turn), `turn` (full turns), `rad` (radians) or
  `grad` (gradians, 400 in a full turn).
- **Solid** means you can't see through a colour or an element at all. **See-through** means you can see at least partly
  through it.
- **A [stacking context](../layout/positioning/stacking.md#stacking-contexts)** is an element whose contents are layered as one group. Elements
  outside the group can be in front of it or behind it, but not between its contents.

For lengths and colours, see [Units](../values/units.md) and [Colours](../values/colours.md).

---

## opacity

Makes an element and all the elements inside it see-through.

**This is the most basic filter,** because it does one job, with one number. It changes the element and everything
inside it together, as one picture. [filter](#filter) changes that picture in more ways, and its `opacity()` function
does the same job as this property.

<img src="../../../../images/css/reference/images/filters/opacity.webp" alt="Three cards with the word Card on them. With opacity: 1, the card is solid. With 0.6 and 0.3, both the card and the word are more and more see-through" width="880">

<details>
<summary>The rest of the CSS in these pictures</summary>

In both `opacity` pictures, `.card` is in front of a screenshot of Minecraft, and has the word *Card* inside it. In each
panel, the card has this CSS, as well as the CSS in the label:

```css
.card {
    width: 120px;
    height: 70px;
    align-items: center;
    justify-content: center;
    border-radius: 10px;
    color: #ffffff;
    background: #2b2118;
}
```

</details>

```css
.card {
    opacity: 0.6;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| A number or a percentage | `0` makes the element invisible, and `1` doesn't make it see-through at all. The numbers in between make it partly see-through. Any number below `0` counts as `0`, and any number above `1` counts as `1`. `60%` is the same as `0.6` | `opacity: 0.6` |

At `0`, CrystalGUI doesn't draw the element, but **the element still takes up space, and players can still click it**.
To hide an element so that it doesn't take up space and players can't click it, use
[display: none](../layout/basics/display-and-visibility.md#display).

**How it combines:** CrystalGUI multiplies an element's `opacity` by its parent's `opacity`. If both are `0.5`, the
child looks the same as an element with an `opacity` of `0.25`.

- **Where elements overlap, you can't see one through the other,** because they become see-through together, as one
  picture.
- **If the element also has a [filter](#filter),** CrystalGUI applies the filter first. Then `opacity` makes the
  result see-through, including any shadow.
- **To make only the background see-through,** give [background](backgrounds.md#background) a see-through colour, such as `#2b211899`. This doesn't
  change the element's text.

  <img src="../../../../images/css/reference/images/filters/opacity-or-background.webp" alt="Two cards. With opacity: 0.6, both the card and the word on it are see-through. With background: #2b211899, only the card is, and the word stays solid white" width="594">

- Any `opacity` below `1` makes the element a stacking context.

**Default:** `1` · **Inherited:** no, but it makes the elements inside see-through too · **Animates:** yes

**Used in:** [Lesson 1: Transitions: glide from one look to another](../../animations/core/01-transitions.md) and
[Lesson 4: Appear and leave: animate elements as they're added and removed](../../animations/core/04-appear-and-leave.md)

---

## filter

Blurs an element, changes its colours or gives it a shadow. It changes the element and everything inside it together.

<img src="../../../../images/css/reference/images/filters/filter.webp" alt="Two cards, each with a picture of a rotunda and the word Rotunda. With none, the card is brown and the picture is in full colour. With grayscale(1) brightness(0.6), the whole card is grey and darker" width="582">

<details>
<summary>The rest of the CSS in these pictures</summary>

In these pictures, `.card` has a screenshot of Minecraft and the word *Rotunda* inside it. In each panel, the card has
this CSS, as well as the CSS in the label:

```css
.card {
    width: 130px;
    height: 92px;
    padding: 6px;
    gap: 2px;
    align-items: center;
    border-radius: 10px;
    color: #ffffff;
    background: #2b2118;
}
```

In the picture that compares `filter` with [backdrop-filter](#backdrop-filter), the card only has the word inside it. It's in front of the
screenshot, and its CSS is the same as in the [opacity](#opacity) pictures, but with a see-through background:

```css
.card {
    width: 120px;
    height: 70px;
    align-items: center;
    justify-content: center;
    border-radius: 10px;
    color: #ffffff;
    background: #2b211899;
}
```

</details>

```css
.card {
    filter: grayscale(1) brightness(0.6);
}
```

This makes a card look locked. `grayscale(1)` turns it grey, then `brightness(0.6)` makes it darker. CrystalGUI draws
the card and its contents as one picture, then changes that picture. **So the filter changes the background, borders,
text and images together.** The card stays the same size, the elements around it don't move, and players can still click
it.

**To change what's behind an element instead,** use [backdrop-filter](#backdrop-filter). Both of these cards are
see-through. `filter` blurs the card and its word, but `backdrop-filter` only blurs what's behind them:

<img src="../../../../images/css/reference/images/filters/filter-or-backdrop-filter.webp" alt="Two see-through cards with the word Card, in front of a rotunda. With filter: blur(1.5px), the card and its word are blurry, but the rotunda behind them is sharp. With backdrop-filter: blur(1.5px), the card and its word are sharp, but the rotunda behind them is blurry" width="582">

**Values**

`none` turns the filter off. Otherwise, write one or more of these functions, with spaces between them. An amount can
also be a percentage, so `140%` is the same as `1.4`.

---

### Functions that blur, recolour or fade

| Function | What it does | Try |
|---|---|---|
| `blur(length)` | softens the element. A bigger length makes it blurrier, and `0` doesn't blur it. The blur also spreads past the element's edges. Use `px` or `em` for the length, but not a percentage | `filter: blur(2px)` |
| `brightness(amount)` | makes the element darker or brighter. `0` makes it black, `1` leaves it unchanged, and more than `1` makes it brighter | `filter: brightness(0.6)` |
| `contrast(amount)` | changes the difference between the element's dark and light areas. `0` makes everything the same grey, `1` leaves it unchanged, and more than `1` makes the difference bigger | `filter: contrast(1.5)` |
| `saturate(amount)` | changes how strong the element's colours are. `0` makes them grey, `1` leaves them unchanged, and more than `1` makes them stronger | `filter: saturate(1.5)` |
| `grayscale(amount)` | turns the element's colours grey, from `0` (unchanged) to `1` (completely grey) | `filter: grayscale(1)` |
| `sepia(amount)` | makes the element's colours brownish, like an old photo, from `0` (unchanged) to `1` (the full effect) | `filter: sepia(0.6)` |
| `invert(amount)` | swaps each of the element's colours for its opposite, from `0` (unchanged) to `1` (completely swapped). `0.5` makes every colour the same grey | `filter: invert(1)` |
| `hue-rotate(angle)` | moves each of the element's colours around the colour wheel, so red can become green or blue. A negative angle goes the other way. Every angle except `0` needs a unit | `filter: hue-rotate(90deg)` |
| `opacity(amount)` | makes the element see-through, like the [opacity](#opacity) property. `0` makes it invisible, and `1` doesn't make it see-through at all | `filter: opacity(0.6)` |
| `material(shader)` | changes the element's picture with a shader of your own, such as making it blocky or wavy. After the shader's name you can set its values, such as `_Size 4`. A value you leave out is the one in the shader or its material file. [A material as a filter](#a-material-as-a-filter) shows how | `filter: material(mymod:pixelate, _Size 4)` |

- **If you use a negative length or amount, CrystalGUI skips the whole filter.** Only angles can be negative. For
  `grayscale`, `sepia`, `invert` and [opacity](#opacity), any amount above `1` counts as `1`.
- **You can leave the brackets empty.** Then `grayscale()`, `sepia()` and `invert()` have their full effect, as if you
  wrote `1`. `blur`, `brightness`, `contrast`, `saturate`, `hue-rotate` and [opacity](#opacity) then leave the
  element unchanged. `material()` always needs a shader's name.
- **The biggest blur is `532` pixels on the player's screen,** even if you use a bigger length. This limit also covers
  blurs in `drop-shadow`.

#### `blur` softens the element

<p><img src="../../../../images/css/reference/images/filters/filter-blur.webp" alt="With blur(0), the card and its word are sharp. They get blurrier with blur(1px), blur(2px) and blur(4px), and the card's edges get softer too" width="880"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.card {
    width: 140px;
    height: 90px;
    border-radius: 16px;
}
```

</details>

#### `brightness` makes the element darker or brighter

<p><img src="../../../../images/css/reference/images/filters/filter-brightness.webp" alt="brightness(0) is a black card. brightness(0.6) is darker, brightness(1) is unchanged, and brightness(1.5) is brighter" width="880"></p>

#### `contrast` changes the difference between the element's dark and light areas

At `0`, there's no difference left, so the whole card is the same grey.

<p><img src="../../../../images/css/reference/images/filters/filter-contrast.webp" alt="contrast(0) is a plain grey card. With contrast(0.5), the light and dark areas look more alike. contrast(1) is unchanged. With contrast(1.5), dark areas are darker and light areas are lighter" width="880"></p>

#### `saturate` makes the element's colours weaker or stronger

<p><img src="../../../../images/css/reference/images/filters/filter-saturate.webp" alt="saturate(0) is grey, saturate(1) is unchanged, saturate(1.5) has stronger colours, and saturate(3) has very strong ones" width="880"></p>

#### `grayscale` turns the element's colours grey

<p><img src="../../../../images/css/reference/images/filters/filter-grayscale.webp" alt="grayscale(0) is unchanged, grayscale(0.5) has weaker colours, and grayscale(1) is completely grey" width="880"></p>

#### `sepia` makes the element's colours brownish, like an old photo

<p><img src="../../../../images/css/reference/images/filters/filter-sepia.webp" alt="sepia(0) is unchanged. The colours are brownish with sepia(0.6), and even more so with sepia(1)" width="880"></p>

#### `invert` swaps each of the element's colours for its opposite

At `0.5`, every colour is halfway to its opposite. Halfway is always the same grey, so the whole card is grey.

<p><img src="../../../../images/css/reference/images/filters/filter-invert.webp" alt="invert(0) is unchanged, invert(0.5) is a plain grey card, and invert(1) has opposite colours, such as a pale blue card with black text" width="880"></p>

#### `hue-rotate` moves the element's colours around the colour wheel

<p><img src="../../../../images/css/reference/images/filters/filter-hue-rotate.webp" alt="The card and its picture have different colours with hue-rotate(0), 90deg, 180deg and 270deg. The word stays white" width="880"></p>

#### `opacity` makes the element see-through

<p><img src="../../../../images/css/reference/images/filters/filter-opacity.webp" alt="With opacity(1), the card is solid. With opacity(0.6) and opacity(0.3), the card, its picture and its word are more and more see-through" width="880"></p>

---

### The drop-shadow function

`drop-shadow()` draws the element's shape again behind it, all in one colour, like a shadow. Write these parts inside
its brackets, **with spaces between them, not commas**:

| Part | What it does | Try |
|---|---|---|
| **Across** | moves the shadow to the right. A negative length moves it to the left | `filter: drop-shadow(8px 0)` |
| **Down** | moves the shadow down. A negative length moves it up | `filter: drop-shadow(0 8px)` |
| **Blur** (optional) | softens the shadow, like `blur()` does. A bigger length makes it softer and spreads it further. It can't be negative. If you leave it out, it's `0`, so the shadow has sharp edges | `filter: drop-shadow(0 4px 6px)` |
| **Spread** (optional) | makes the shadow's shape bigger on every side before it's softened. A negative length makes it smaller. If you leave it out, it's `0` | `filter: drop-shadow(0 0 4px 6px)` |
| **Colour** (optional) | sets the shadow's colour. If you leave it out, it's the element's [color](../text/effects.md#color), the same as `currentcolor` | `filter: drop-shadow(0 4px 6px #00000080)` |

- **Always write both across and down,** even if one of them is `0`.
- **Always keep the lengths in this order:** across, down, blur, then spread. To have a spread, write the blur too,
  even if it's `0`. The colour can go before or after all of them.
- **The lengths can use `px` or `em`,** but not percentages. `0` doesn't need a unit.
- **A shadow can't be drawn inside the element,** so `inset` doesn't work.
- **The spread is CrystalGUI's own.** Web browsers don't allow a fourth length here.
- **For a shadow in the shape of the element's box,** use [box-shadow](../borders/box-shadow.md#box-shadow), which can
  also be drawn inside the element, and use a material.

#### The first two lengths move the shadow

<p><img src="../../../../images/css/reference/images/filters/drop-shadow.webp" alt="Three cards with sharp red shadows. With drop-shadow(8px 0 #c9482b), the shadow is to the right. With drop-shadow(0 8px #c9482b), it's below. With drop-shadow(-8px -8px #c9482b), it's above and to the left" width="880"></p>

#### The third length softens the shadow

<p><img src="../../../../images/css/reference/images/filters/drop-shadow-blur.webp" alt="Three cards, each with a black shadow below it. It has sharp edges without a third length. It's softer and spreads further with 3px, and even more so with 8px" width="880"></p>

#### The fourth length grows the shadow

With no blur, a spread makes an outline round everything the element draws, with round corners. With a blur, the glow
starts further out and is stronger near the element.

<p><img src="../../../../images/css/reference/images/filters/drop-shadow-spread.webp" alt="Three cards without a background, each with a red shadow round its picture and word. A spread of 2px makes a thin outline, 6px a thick one, and a blur of 6px with a spread of 4px makes a soft glow" width="880"></p>

#### The shadow has the same shape as what the element draws

With a background, the shadow has the background's shape, including its round corners. Without one, the image and the
word have their own shadows.

<p><img src="../../../../images/css/reference/images/filters/drop-shadow-shape.webp" alt="Two cards with a shadow to the bottom right. With a brown background, the shadow is the shape of the card. With background: none, only the picture and the word have shadows" width="582"></p>

#### `text-shadow` only gives the text a shadow

[text-shadow](../text/effects.md#text-shadow) only adds a shadow behind the text. `drop-shadow()` adds one behind the
whole card. **The same blur length is also twice as soft in `drop-shadow()`.** For example, `4px` there is as soft as
`8px` in `text-shadow`.

<p><img src="../../../../images/css/reference/images/filters/drop-shadow-or-text-shadow.webp" alt="Two cards. With text-shadow, only the word has a red shadow. With drop-shadow, the whole card has one" width="582"></p>

#### A second `drop-shadow` also gives the first shadow a shadow

The blue shadow is behind both the card and its red shadow.

<p><img src="../../../../images/css/reference/images/filters/drop-shadow-twice.webp" alt="Two cards. With one drop-shadow, the card has a red shadow to its right. With a second one, there's also a blue shadow below both the card and its red shadow" width="582"></p>

---

### A material as a filter

[filter](#filter) can also take a [material()](image-values.md#material), which is a shader of your own, to change the element's
picture. Here are two: one makes the card blocky, and one makes it waver.

Each of these shaders has a **property**: a value with a name, which CSS can change without touching the shader. You'll
see it in two places below. The shader's `Properties` line makes it, and the CSS after the material's name sets it.

The blocky one is `pixelate`. Like every material, it takes two files, a shader and a material, as
[material()](image-values.md#write-a-shader-and-its-material) shows. `_Size` is how wide each block is, in CSS pixels:

<img src="../../../../images/css/reference/images/filters/filter-material-pixelate.webp" alt="Three cards, each with a picture of a rotunda and the word Rotunda, made of square blocks. With _Size 2, the blocks are small and the word can still be read. With 4, they're bigger and the word is lost. With 8, only the rough shapes and colours are left" width="880">

```glsl
// assets/mymod/shaders/ui/pixelate.shader
#domain ui

// the property: its name is _Size, and it's 6 unless CSS gives another number
Properties { _Size ("Size", float) = 6 }

void surface(in CgUiInput i, inout CgUiSurface s) {
    vec2 middle = (floor(i.local / _Size) + 0.5) * _Size;       // the middle of this pixel's block
    s.color = texture(_MainTex, cg_ui_uv_offset(i, middle - i.local));
}
```

```yaml
# assets/mymod/materials/pixelate.yaml
# material(mymod:pixelate) in CSS names this file, not the .shader. This file then names the shader.
_v: 1                                  # the version of the file's format
shader: mymod:shaders/ui/pixelate.shader
```

```css
.card {
    filter: material(mymod:pixelate, _Size 4);    /* sets the shader's _Size property to 4 */
}
```

- **`_Size ("Size", float) = 6` makes the property.** `_Size` is the name that CSS and the shader's code use. `"Size"` is
  a name for people to read. `float` means it's a number, which can have a decimal point. `6` is what it is when CSS
  doesn't set it.
- **`material(mymod:pixelate, _Size 4)` sets it:** after the material's name, write a comma, then the property's name
  and its value. [Change a material from CSS](image-values.md#change-a-material-from-css) shows the other kinds of
  values, such as colours.
- **`_MainTex` is the element's picture,** as the functions before `material()` left it. `texture` reads one pixel of
  it.
- **`i.local` is where this pixel is,** in CSS pixels from the picture's top-left corner. `middle` is the middle of the
  block it's in.
- **`cg_ui_uv_offset(i, vec2(right, down))` is where to read** that many CSS pixels from this pixel. So every pixel of a
  block reads the same spot, and gets the same colour.
- **`s.color` starts as the picture's own pixel,** so a shader that leaves it alone changes nothing.

The wavy one is `ripple`. `_Wave` is how far it waves to either side, in CSS pixels:

<img src="../../../../images/css/reference/images/filters/filter-material-ripple.webp" alt="A clip of three cards waving from side to side, with their pictures and words. With _Wave 1, they barely move. With 3, the sides are clearly wavy. With 6, the waves are deep and the word is bent" width="880">

```glsl
// assets/mymod/shaders/ui/ripple.shader
#domain ui
// the property: its name is _Wave, and it's 3 unless CSS gives another number
Properties { _Wave ("Wave", float) = 3 }
Material { Reach _Wave }

void surface(in CgUiInput i, inout CgUiSurface s) {
    float sideways = sin(i.local.y * 0.25 + CG_TIME * 4.0) * _Wave;   // up to _Wave CSS pixels
    s.color = texture(_MainTex, cg_ui_uv_offset(i, vec2(sideways, 0.0)));
}
```

```yaml
# assets/mymod/materials/ripple.yaml
# material(mymod:ripple) in CSS names this file, not the .shader. This file then names the shader.
_v: 1                                  # the version of the file's format
shader: mymod:shaders/ui/ripple.shader
```

```css
.card {
    filter: material(mymod:ripple, _Wave 6);    /* sets the shader's _Wave property to 6 */
}
```

- **Each row of pixels reads a little to the left or right of itself.** `sin` swings between `-1` and `1` as
  `i.local.y` goes down the card, so `sideways` is between `-_Wave` and `_Wave`.
- **`CG_TIME` is the time in seconds,** so the wave keeps moving.
- **`Material { Reach _Wave }` lets the shader draw that many CSS pixels outside the element,** so the card's sides can
  wave too. Without it, nothing shows past the element. It can also be a number, such as `Reach 3`.

A [transition](../motion/transitions.md#transition) between two values of one material blends them. As the pointer
reaches these cards, the blocks of one grow, and the wave of the other builds up:

<img src="../../../../images/css/reference/images/filters/filter-material-change.webp" alt="A clip of two cards, each with a picture of a rotunda and the word Rotunda. As the pointer reaches the first, it turns from sharp into bigger and bigger square blocks. As it reaches the second, the card starts to wave, deeper and deeper. Both turn back when the pointer leaves" width="724">

```css
.blocky {
    filter: material(mymod:pixelate, _Size 1);
    transition: filter 1s;
}

.blocky:hover {
    filter: material(mymod:pixelate, _Size 8);
}

.wavy {
    filter: material(mymod:ripple, _Wave 0);
    transition: filter 1s;
}

.wavy:hover {
    filter: material(mymod:ripple, _Wave 6);
}
```

Two different materials cross-fade instead. As the pointer reaches this card, its blocks fade away as the wave fades in:

<img src="../../../../images/css/reference/images/filters/filter-material-crossfade.webp" alt="A clip of a card made of square blocks, with a picture of a rotunda and the word Rotunda. As the pointer reaches it, the blocks fade out while a waving card fades in, with both showing at once halfway through. It fades back when the pointer leaves" width="362">

```css
.card {
    filter: material(mymod:pixelate, _Size 6);
    transition: filter 1s;
}

.card:hover {
    filter: material(mymod:ripple, _Wave 6);
}
```

- **Where the values can't blend, CrystalGUI cross-fades:** it draws both, and fades from one into the other. That's two
  different materials, two values with another picture or keyword, or a material and `none`. So with `transition: filter
  0.3s`, a card that goes from `none` to a material fades the effect in.
- **A cross-fade never goes past either end,** even with an easing that overshoots.
- **While a material loads, or if it fails,** the element looks as it would without it.
- **A material filter is drawn again every frame.** Use it on a few elements, not on every slot of an inventory.

---

### How the filter functions combine

**How it combines:** CrystalGUI applies the functions from left to right. Each function changes the result of the one
before it.

- **The order of the functions can change the result.** `grayscale(1) sepia(1)` makes the card grey, then brownish.
  `sepia(1) grayscale(1)` makes it brownish, then grey.

  <img src="../../../../images/css/reference/images/filters/filter-order.webp" alt="Two cards. With grayscale(1) sepia(1), the card is brownish. With sepia(1) grayscale(1), it's grey" width="582">

- **After each function, colours can't be darker than black or brighter than white.** So one function might not undo
  another. `brightness(2)` can turn pale colours white, and adding `brightness(0.5)` then turns them all into the same
  grey.
- **The filter comes before the element's `clip-path` and `opacity` .**
  [clip-path](masks-and-clipping.md#clip-path) can cut off its blur or shadow, and [opacity](#opacity)
  makes the shadow see-through too.
- **An element's own [overflow](../layout/scrolling/scrolling.md#overflow) can't cut off its blur or shadow,** because it's
  used before the filter. A parent's `overflow` can.
- **If you turn, resize or slant the element with [transform](../motion/transforms.md#transform),** its blur and
  shadow change too. For example, if you turn it upside down, a shadow that was below it is now above it.
- **The filter doesn't change the element's own [backdrop-filter](#backdrop-filter).** If an element inside it has a
  `backdrop-filter`, that glass only shows what's behind it inside the filtered element.
- **A rule replaces the whole value.** If `.card` uses a `drop-shadow()` and `.card:hover` uses `brightness(1.2)`, the
  card loses its shadow while you point at it. To keep the shadow, use both functions in the `.card:hover` rule.
- **If CrystalGUI can't use one of the functions, it skips the whole filter.** For example, `blur(4)` doesn't work,
  because the `4` needs a unit. The game's log has a message that ends with
  `is 'blur(4)', which the property does not take — skipping declaration`.
- **`url(#glow)` uses a filter you've made yourself,** from an SVG on the same page: its `<filter>` element with the id
  `glow`. [Use a filter on any element](../../../svg/reference/filters.md#use-a-filter-on-any-element) shows how. If no filter
  has that id, the element looks as it did.
- **Filters are extra work for the game,** because CrystalGUI has to make a picture of the element first. Use them only
  where you need them, especially blurs on big elements.
- Any value except `none` makes the element a stacking context, even a value that doesn't change how the element looks,
  such as `blur(0)`.

**Default:** `none` · **Inherited:** no, but it also changes the elements inside · **Animates:** yes

To change smoothly, the functions in the same place have to match. If one filter has fewer functions, or is `none`,
CrystalGUI fills in the missing ones with values that don't change how the element looks. A missing `material()` fades in
or out instead:

| From | To | What happens |
|---|---|---|
| `none` | `grayscale(1)` | the colours fade smoothly to grey |
| `blur(2px)` | `blur(4px) brightness(0.6)` | it gets blurrier and darker, both smoothly |
| `none` | `material(mymod:pixelate)` | the blocks fade in over the sharp element |
| `material(mymod:pixelate)` | `material(mymod:ripple)` | the blocks fade into the wave |
| `blur(2px)` | `material(mymod:pixelate)` | it switches all at once, halfway through, because a material is in the same place as another function |
| `blur(2px)` | `brightness(0.6)` | it switches all at once, halfway through, because the first functions don't match |

**Used in:** no guides at the moment

---

## -webkit-box-reflect

Draws a mirror image of an element beside it, like a sword lying on polished stone. The name starts with `-webkit-`
because it began in one browser, and it has no other name.

```css
.portrait {
    -webkit-box-reflect: below 4px linear-gradient(transparent 55%, rgb(255 255 255 / 40%));
}
```

That's three parts. `below` is where the reflection goes, `4px` is the gap between the portrait and its reflection, and
the gradient fades the reflection out away from the portrait. Only the first part has to be there.

<p><img src="../../../../images/css/reference/images/filters/webkit-box-reflect.webp" alt="A blue and purple tile with the word Iron, twice, each with a mirror image of itself. With below, the mirror image is under the tile and upside down. With right, it is beside the tile and back to front" width="724"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.card {
    width: 140px;
    height: 90px;
    border-radius: 16px;
}
```

</details>

**Values**

Write a direction, then a gap if you want one, then a fade if you want one.

| Value | What it does | Try |
|---|---|---|
| `below` | the reflection is under the element, upside down | `-webkit-box-reflect: below` |
| `above` | it's over the element, upside down | `-webkit-box-reflect: above` |
| `left` | it's to the left, back to front | `-webkit-box-reflect: left` |
| `right` | it's to the right, back to front | `-webkit-box-reflect: right` |
| a length after the direction | that much room between the two | `-webkit-box-reflect: below 8px` |
| a percentage after the direction | that part of the element's height, or its width for `left` and `right`. Under a portrait `120px` tall, `10%` is a `12px` gap | `-webkit-box-reflect: below 10%` |
| a gradient last | the reflection shows where the gradient is solid and fades where it's see-through | `-webkit-box-reflect: below 0px linear-gradient(transparent, white)` |
| `none` | no reflection | `-webkit-box-reflect: none` |

**The gradient is placed on the element, then flipped with it.** So for `below`, the bottom of your gradient is the edge
of the reflection nearest the element. To have a reflection that's strong there and fades away, start the gradient
see-through and end it solid, as the first tile does. The second tile's gradient runs the other way, so its reflection
is clear next to the tile and solid at the far end:

<p><img src="../../../../images/css/reference/images/filters/webkit-box-reflect-fade.webp" alt="A blue and purple tile with the word Iron, twice, each with an upside-down mirror image under it. With a gradient from see-through to white, the mirror image is solid next to the tile and fades to nothing further down. With a gradient from white to see-through, the mirror image is clear next to the tile and solid at its far end" width="574"></p>

**How it combines:**

- **The reflection takes up no room,** as a shadow doesn't. Leave space for it, or it's drawn over whatever is there.
- **A container that cuts off its contents cuts off the reflection too.**
- **Only a gradient fades it.** With a picture as the fade, the reflection is drawn whole.

**Default:** `none` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## backdrop-filter

Changes how an element's backdrop looks, without changing the element itself. The **backdrop** is whatever is behind the
element, such as the game, other windows or other elements. To change the element instead, use [filter](#filter).

<img src="../../../../images/css/reference/images/filters/backdrop-filter.webp" alt="Two cards in front of a rotunda on a pond. With none, the card is invisible. With blur(8px) saturate(1.25), the part of the rotunda and pond behind the card is blurred, with stronger colours" width="594">

<details>
<summary>The rest of the CSS in these pictures</summary>

In these pictures, `.card` is in front of a screenshot of Minecraft. The only exception is the taskbar previews, which
show a window. In each panel, the card has this CSS, as well as the CSS or the preset that the label names:

```css
.card {
    width: 140px;
    height: 90px;
    border-radius: 16px;
}
```

</details>

```css
.page {
    width: 100%;
    height: 100%;
    background: #161a2399;
    backdrop-filter: blur(8px) saturate(1.25);
}
```

Here, the filter blurs the backdrop and makes its colours stronger. The changed backdrop is called **glass**. The page's
see-through background is drawn on top of the glass, then the elements on the page are drawn on top of the background.
**A solid background hides the glass completely.**

**What it changes in an app** depends on which element has `backdrop-filter`:

- **An open page that fills its window:** the filter changes the game, and any other windows behind this one. The glass
  covers the whole window. The title bar draws its own glass on top of the page's, so a strong filter, such as
  `invert(1)`, changes how the title bar looks too.
- **An open page that fills its game screen,** where the app opens like Minecraft's inventory instead of in a window:
  the filter changes the game. The app needs `.screen(s -> s.fills())`. Without `.fills()`, CrystalGUI puts the page in
  the middle of the screen, so the page doesn't fill it.
- **Any other element in a window or game screen,** such as a panel, or a page that doesn't fill the window or game
  screen: the filter changes whatever the app has drawn behind that element, such as an image. The filter can't change
  the game or other windows, because CrystalGUI draws the app into a picture of its own, without them. Where the app has
  drawn nothing behind the element, the filter has nothing to blur or recolour. There, you can see the window's
  background, the page's glass or the game through the element, and any `tint()` is drawn over them.
- **An element in a popup,** which opens in front of the page, like a menu: the filter changes whatever the app's popups
  have drawn behind that element. Where they've drawn nothing, you get the [fallback colour](#the-fallback-colour).
- **An element inside another element that has a [filter](#filter):** `backdrop-filter` only changes what's behind
  this element inside the one with the `filter`. It can't change anything outside. Where there's nothing behind this
  element, there's nothing to blur or recolour, but any `tint()` is still drawn.

Using `backdrop-filter` also makes the element a stacking context.

**Presets.** These seven filters are ready to copy. In Java, `CgBackdropFilter` is the class for this property's values.
It has a constant for each preset, with the preset's name in capital letters. For example, *Frosted* is
`CgBackdropFilter.FROSTED`. **CSS doesn't know the presets' names**, so copy a preset's full value instead. The
descriptions use these words:

- **Tint:** a colour drawn over the backdrop.
- **Grain:** a fine, speckled texture.
- **Bezel:** a strip along the inside of the glass's edges. It can bend the backdrop, like the edges of real glass, and
  have a soft glow.
- **Coloured fringes:** thin strips of red, green and blue. They appear where the bezel bends the backdrop and pulls its
  colours apart.
- **Edge line:** a bright line along the outer edge of the glass.

Here's the same card with each preset:

<img src="../../../../images/css/reference/images/filters/backdrop-filter-presets.webp" alt="The seven presets. Default is slightly blurred and dark, with a faint edge line. Clear isn't blurred, and has a faint edge line. Frosted is blurred and lighter. Liquid has strong colours and the brightest edges. Acrylic is blurred and darker. Mica is so dark that you can barely see the rotunda. Prism bends the trees and dome, with coloured fringes along the edges" width="880">

**Each preset can change in and out smoothly.** Here, each card starts with no backdrop filter. When the pointer
reaches it, it changes into its preset, then changes back when the pointer leaves, because the card has
`transition: backdrop-filter 1s` and the preset on `.card:hover`:

<img src="../../../../images/css/reference/images/filters/backdrop-filter-presets-change.webp" alt="A clip of the same seven cards. The pointer moves onto each card, and its clear glass changes into its preset: Default slightly blurred and dark, Clear still sharp, Frosted blurred and lighter, Liquid with strong colours and bright edges, Acrylic blurred and darker, Mica so dark you can barely see the rotunda, and Prism bending the trees and dome. When the pointer leaves, each card changes back" width="880">

*Default* has a small blur, stronger colours, a dark tint and grain. Its bezel bends the backdrop, with faint coloured
fringes and a soft glow. It also has an edge line.

```css
backdrop-filter: blur(4px) saturate(1.35) tint(#2b2d3066) bezel(8px) ior(1.5) specular(1) glow(0.1) edge(0.25) edge-width(3px) rim-ambient(0.5) chromatic(0.2) noise(0.04);
```

*Clear* has no blur, tint or grain. Its bezel bends the backdrop gently, and has a faint glow. It also has a faint edge
line.

```css
backdrop-filter: bezel(10px) ior(1.35) specular(0.6) glow(0.05) edge(0.25) edge-width(3px) rim-ambient(0.5);
```

*Frosted* has a large blur, slightly stronger colours, a light white tint, a faint edge line and grain. Its `ior`,
`glow` and `chromatic` have no effect, because *Frosted* has no `bezel`.

```css
backdrop-filter: blur(8px) saturate(1.2) tint(#ffffff1f) ior(1.5) specular(0.3) glow(0.1) edge(0.25) edge-width(3px) rim-ambient(0.5) chromatic(0.2) noise(0.05);
```

*Liquid* has a very small blur, much stronger colours, a very light white tint and a little grain. Its bezel is the
widest of the seven. The bezel bends the backdrop, with faint coloured fringes, and has the brightest glow of the seven.
Its edge line is the brightest too.

```css
backdrop-filter: blur(1.3333334px) saturate(1.8) tint(#ffffff14) bezel(20px) ior(1.6) specular(1.2) glow(0.2) edge(0.4) edge-width(3px) rim-ambient(0.5) chromatic(0.25) noise(0.02);
```

*Acrylic* has a large blur, stronger colours, a dark tint and a little grain. It also moves the backdrop's brightness
slightly closer to the tint's brightness.

```css
backdrop-filter: blur(10px) saturate(1.5) luminosity(0.1) tint(#1f1f2340) noise(0.03);
```

*Mica* has the largest blur, slightly stronger colours, and a dark tint that hides most of the backdrop. It also moves
the backdrop's brightness much closer to the tint's brightness.

```css
backdrop-filter: blur(13.333333px) saturate(1.2) luminosity(0.55) tint(#202124bf);
```

*Prism* has almost no blur, slightly stronger colours, and no tint or grain. Its bezel bends the backdrop strongly, with
the clearest coloured fringes of the seven. It also has a faint glow and a faint edge line.

```css
backdrop-filter: blur(0.33333334px) saturate(1.2) bezel(16px) ior(1.9) specular(0.5) glow(0.05) edge(0.25) edge-width(3px) rim-ambient(0.5) chromatic(1.6);
```

**Values**

`none` turns the filter off. Otherwise, write one or more of these functions, with spaces between them. You can leave
out any function you don't need. An amount can also be a percentage, so `140%` is the same as `1.4`.

---

### Blur and colour functions

These functions blur the backdrop, or change its brightness and colours.

| Function | What it does | Try |
|---|---|---|
| `blur(length)` | softens the backdrop. A bigger length makes the backdrop blurrier, and `0` or less doesn't blur it. The length is in `px` or `em` | `blur(8px)` |
| `brightness(amount)` | makes the backdrop darker or brighter. `0` makes it black, `1` leaves it unchanged, and more than `1` makes it brighter | `brightness(0.7)` |
| `contrast(amount)` | changes the difference between the backdrop's dark and light areas. `0` makes the whole backdrop the same grey, `1` leaves it unchanged, and more than `1` makes the difference bigger | `contrast(1.3)` |
| `saturate(amount)` | changes how strong the backdrop's colours are. `0` makes them grey, `1` leaves them unchanged, and more than `1` makes them stronger | `saturate(1.4)` |
| `grayscale(amount)` | turns the backdrop's colours grey, from `0` (unchanged) to `1` (completely grey) | `grayscale(1)` |
| `sepia(amount)` | makes the backdrop's colours brownish, like an old photo, from `0` (unchanged) to `1` (the full effect) | `sepia(0.6)` |
| `invert(amount)` | swaps each of the backdrop's colours for its opposite, from `0` (unchanged) to `1` (completely swapped). `0.5` makes every colour the same grey | `invert(1)` |
| `hue-rotate(angle)` | moves each of the backdrop's colours around the colour wheel, so red can become green or blue. Every angle except `0` needs a unit | `hue-rotate(90deg)` |
| `tint(colour)` | draws a tint over the backdrop. A solid colour hides the backdrop completely, so use a see-through colour | `tint(#1f1f2366)` |
| `luminosity(amount)` | moves the backdrop's brightness towards the tint's brightness, but keeps the backdrop's hue, such as red or blue. It goes from `0` (unchanged) to `1` (the tint's brightness). Without a `tint()`, it makes the backdrop darker | `luminosity(0.5) tint(#1f1f2366)` |
| `opacity(amount)` | is allowed, but **has no effect on the glass at the moment**. To show more or less of the backdrop, make the [background](backgrounds.md#background) or `tint()` more or less see-through | |
| `material(shader)` | changes the backdrop with a shader of your own, such as making it blocky or wavy. You can write it anywhere in the list, and more than once. [A material as the glass](#a-material-as-the-glass) shows how | `material(mymod:ripple)` |

For `brightness`, `contrast` and `saturate`, any amount below `0` counts as `0`. For functions that go from `0` to `1`,
any amount below `0` counts as `0`, and any amount above `1` counts as `1`.

#### `blur` softens the backdrop

<p><img src="../../../../images/css/reference/images/filters/blur.webp" alt="With blur(0), the rotunda is sharp. It gets blurrier with blur(4px), blur(8px) and blur(16px)" width="880"></p>

#### `brightness` makes the backdrop darker or brighter

<p><img src="../../../../images/css/reference/images/filters/brightness.webp" alt="brightness(0) is black, brightness(0.7) is darker, brightness(1) is unchanged, and brightness(1.5) is brighter" width="880"></p>

#### `contrast` changes the difference between the backdrop's dark and light areas

At `0`, there's no difference left, so the whole backdrop is the same grey.

<p><img src="../../../../images/css/reference/images/filters/contrast.webp" alt="contrast(0) is all the same grey. With contrast(0.5), the light and dark areas look more alike. contrast(1) is unchanged. With contrast(1.3), dark areas are much darker" width="880"></p>

#### `saturate` makes the backdrop's colours weaker or stronger

<p><img src="../../../../images/css/reference/images/filters/saturate.webp" alt="saturate(0) is grey, saturate(1) is unchanged, saturate(1.4) has stronger colours, and saturate(3) has very strong ones" width="880"></p>

#### `grayscale` turns the backdrop's colours grey

<p><img src="../../../../images/css/reference/images/filters/grayscale.webp" alt="grayscale(0) is unchanged, grayscale(0.5) has weaker colours, and grayscale(1) is completely grey" width="880"></p>

#### `sepia` makes the backdrop's colours brownish, like an old photo

<p><img src="../../../../images/css/reference/images/filters/sepia.webp" alt="sepia(0) is unchanged. The colours are brownish with sepia(0.6), and even more so with sepia(1)" width="880"></p>

#### `invert` swaps each of the backdrop's colours for its opposite

At `0.5`, every colour is halfway to its opposite. Halfway is always the same grey, so the whole backdrop is grey.

<p><img src="../../../../images/css/reference/images/filters/invert.webp" alt="invert(0) is unchanged, invert(0.5) is all the same grey, and invert(1) has opposite colours, such as a pink dome" width="880"></p>

#### `hue-rotate` moves the backdrop's colours around the colour wheel

<p><img src="../../../../images/css/reference/images/filters/hue-rotate.webp" alt="The dome is green with hue-rotate(0), blue with 90deg, pink with 180deg and olive with 270deg" width="880"></p>

#### `tint` draws a colour over the backdrop

<p><img src="../../../../images/css/reference/images/filters/tint.webp" alt="Each tint hides more of the rotunda: tint(#1f1f2333), tint(#1f1f2366), then tint(#1f1f23cc). tint(#ffd25780) is gold" width="880"></p>

#### `luminosity` moves the backdrop's brightness towards the tint's brightness

<p><img src="../../../../images/css/reference/images/filters/luminosity.webp" alt="With tint(#1f1f2366), luminosity(0) has light and dark areas, luminosity(0.5) is darker, and luminosity(1) is very dark, with little difference between areas. Without a tint, luminosity(0.5) is darker too" width="880"></p>

---

### Bezel, light and grain functions

These functions add a bezel, a glow, an edge line or grain to the glass, or change how those look. Most of them only
have an effect together with others. The *Needs* column shows which functions each one needs. If that column is empty,
the function works by itself.

| Function | What it does | Needs | Try |
|---|---|---|---|
| `bezel(length)` | adds a bezel, and sets how wide it is. Across the bezel, the blur fades away towards the edge of the glass. At the very edge, the backdrop is completely sharp | | `blur(8px) bezel(12px)` |
| `ior(amount)` | sets how strongly the bezel bends the backdrop. `1` or less doesn't bend it, and `1.5` bends it about as much as real glass does | `bezel` | `bezel(12px) ior(1.5)` |
| `chromatic(amount)` | adds coloured fringes where the bezel bends the backdrop. A bigger amount makes the fringes wider | `bezel`, and an `ior` above `1` | `bezel(12px) ior(1.5) chromatic(1)` |
| `specular(amount)` | sets how bright the light from `glow` and `edge` is. At `0`, you can't see the glow or the edge line | `edge`, or `glow` with a `bezel` | `specular(1) edge(0.5) edge-width(2px)` |
| `glow(amount)` | adds a soft light to the bezel. It's brightest at the glass's top-left and bottom-right corners. From the edge of the glass, the light fades towards the middle | `specular` and `bezel` | `bezel(12px) specular(1) glow(0.4)` |
| `edge(amount)` | adds an edge line, and sets how bright it is | `specular` | `specular(1) edge(0.5) edge-width(2px)` |
| `edge-width(length)` | sets how wide the edge line is. Without `edge-width`, the line is less than one pixel wide | `specular` and `edge` | `specular(1) edge(0.5) edge-width(4px)` |
| `rim-ambient(amount)` | sets how evenly the edge line is lit. At `0`, the line is brightest at the top-left and bottom-right corners, and dark at the top-right and bottom-left corners. At `1`, the whole line is equally bright | `specular` and `edge` | `specular(1) edge(0.5) edge-width(2px) rim-ambient(1)` |
| `noise(amount)` | adds grain to the glass. A bigger amount makes the grain stronger | | `noise(0.05)` |

Use `px` for each length. Any length or amount below `0` counts as `0`, except that an `ior` below `1` counts as `1`. A
`rim-ambient` above `1` counts as `1`. If the element has round corners from [border-radius](../borders/borders-and-corners.md#border-radius), the glass, the bezel and
the edge line have them too. If the element is an open page that fills its window, they follow the window's corners
instead.

The pictures of `glow` and `rim-ambient` show the whole card. The others zoom in on its top-left corner:

#### `bezel` adds a strip along the inside of the glass's edges, where the blur fades away

<p><img src="../../../../images/css/reference/images/filters/bezel.webp" alt="The corner of a blurred card. With bezel(6px), bezel(12px) and bezel(24px), a wider and wider strip along its edges fades from blurry to sharp" width="880"></p>

#### `ior` makes the bezel bend the backdrop

<p><img src="../../../../images/css/reference/images/filters/ior.webp" alt="The corner of a card with a bezel. With ior(1), the trees and dome aren't bent. With ior(1.5) and ior(2), the bezel bends them more and more" width="880"></p>

#### `chromatic` adds coloured fringes where the bezel bends the backdrop

<p><img src="../../../../images/css/reference/images/filters/chromatic.webp" alt="A closer view of the bent bezel. chromatic(0) has no coloured fringes. With chromatic(1), they're thin, and with chromatic(3), they're wider" width="880"></p>

#### `specular` sets how bright the light from `glow` and `edge` is

<p><img src="../../../../images/css/reference/images/filters/specular.webp" alt="The corner of a card with an edge line. You can't see the line with specular(0). It's brighter with specular(1) than with specular(0.5)" width="880"></p>

#### `glow` adds a soft light to the bezel

<p><img src="../../../../images/css/reference/images/filters/glow.webp" alt="A whole card. There's no light with glow(0), a soft light along the edges with glow(0.4), and a much brighter one with glow(1). It's brightest at the top-left and bottom-right corners" width="880"></p>

#### `edge` adds an edge line, and sets how bright it is

<p><img src="../../../../images/css/reference/images/filters/edge.webp" alt="The corner of a card. Its edge line gets brighter with edge(0.2), edge(0.5) and edge(1)" width="880"></p>

#### `edge-width` sets how wide the edge line is

<p><img src="../../../../images/css/reference/images/filters/edge-width.webp" alt="The corner of a card. Its edge line gets wider with edge-width(1px), edge-width(4px) and edge-width(8px)" width="880"></p>

#### `rim-ambient` sets how evenly the edge line is lit

<p><img src="../../../../images/css/reference/images/filters/rim-ambient.webp" alt="A whole card. With rim-ambient(0), its edge line disappears at the top-right and bottom-left corners. It's fainter there with rim-ambient(0.5), and equally bright all the way round with rim-ambient(1)" width="880"></p>

#### `noise` adds grain to the glass

<p><img src="../../../../images/css/reference/images/filters/noise.webp" alt="A closer view of a card. noise(0) has no grain. The grain is faint with noise(0.05), and strong with noise(0.2)" width="880"></p>

#### Use these functions together

This filter uses most of these functions together:
`bezel(12px) ior(1.5) specular(1) glow(0.15) edge(0.3) edge-width(2px) rim-ambient(0.5)`.

These panels add its functions, a few at a time:

<img src="../../../../images/css/reference/images/filters/backdrop-filter-build-up.webp" alt="Four cards. The first bends the dome along its top edge. The second adds a soft glow. The third adds an edge line, which isn't equally bright all the way round. In the fourth, it's more even" width="880">

---

### A material as the glass

[backdrop-filter](#backdrop-filter) can also take [material()](image-values.md#material), to change the backdrop with your own shader. These cards use
the same `pixelate` and `ripple` shaders as [A material as a filter](#a-material-as-a-filter), on what's behind them.
Each card has a thin white border here, to show where it is.

`pixelate` makes what's behind the card blocky:

<img src="../../../../images/css/reference/images/filters/backdrop-filter-material-pixelate.webp" alt="Three cards with thin white borders, in front of a rotunda. Behind each card, the rotunda is made of square blocks. With _Size 2 they're small, with 4 bigger, and with 8 only the rotunda's rough shape is left" width="880">

`ripple` makes it waver, as air does over a fire:

<img src="../../../../images/css/reference/images/filters/backdrop-filter-material-ripple.webp" alt="A clip of three cards with thin white borders, in front of a rotunda. Behind each card, the pillars wave from side to side: barely with _Wave 1, clearly with 3, and deeply with 6" width="880">

```css
.blocky {
    backdrop-filter: material(mymod:pixelate, _Size 4);    /* the same _Size property as in filter */
}

.wavy {
    backdrop-filter: material(mymod:ripple, _Wave 6);      /* the same _Wave property as in filter */
}
```

- **`_MainTex` is what's behind the card,** after the functions before `material()`, so
  `blur(4px) material(mymod:ripple)` ripples a blurred view.
- **In [backdrop-filter](#backdrop-filter), `Reach` is how far outside the card the shader can read.** `ripple`'s wave reads up to `_Wave`
  CSS pixels to either side. The glass itself stays inside the card and its round corners.
- **You can write `material()` anywhere in the list, and more than once.** Each function works on what the ones before
  it made. `material(mymod:ripple) blur(2px)` blurs the wavy view, and
  `material(mymod:pixelate) material(mymod:ripple)` makes the blocks wave.
- **The bezel, light and grain functions work with it.** Their glass effects go over what your shaders made, so a bezel
  bends the blocky or wavy view.
- **It takes values and loads** as [a material in filter](#a-material-as-a-filter) does.

The first card here blurs after its wave, the second runs two materials, and the third gives the blocks a glass edge, without the white border:

<img src="../../../../images/css/reference/images/filters/backdrop-filter-material-chain.webp" alt="A clip of three cards with thin white borders, in front of a rotunda. Behind the first, the waving pillars are blurred. Behind the second, big square blocks wave from side to side. Behind the third, the view is blocky, with a soft light and a bright line along the card's edges" width="880">

A transition blends the glass in the same way. As the pointer reaches these cards, what's behind one turns into bigger
blocks, and what's behind the other starts to wave:

<img src="../../../../images/css/reference/images/filters/backdrop-filter-material-change.webp" alt="A clip of two cards with thin white borders, in front of a rotunda. As the pointer reaches the first, the rotunda behind it turns into bigger and bigger square blocks. As it reaches the second, the pillars behind it start to wave, deeper and deeper. Both turn back when the pointer leaves" width="724">

```css
.blocky {
    backdrop-filter: material(mymod:pixelate, _Size 1);
    transition: backdrop-filter 1s;
}

.blocky:hover {
    backdrop-filter: material(mymod:pixelate, _Size 8);
}

.wavy {
    backdrop-filter: material(mymod:ripple, _Wave 0);
    transition: backdrop-filter 1s;
}

.wavy:hover {
    backdrop-filter: material(mymod:ripple, _Wave 6);
}
```

Two different materials cross-fade here too. As the pointer reaches this card, the blocks behind it fade into the wave:

<img src="../../../../images/css/reference/images/filters/backdrop-filter-material-crossfade.webp" alt="A clip of a card with a thin white border, in front of a rotunda made of square blocks inside it. As the pointer reaches it, the blocks fade out while the waving pillars fade in. It fades back when the pointer leaves" width="362">

```css
.card {
    backdrop-filter: material(mymod:pixelate, _Size 6);
    transition: backdrop-filter 1s;
}

.card:hover {
    backdrop-filter: material(mymod:ripple, _Wave 6);
}
```

---

### The fallback colour

`fallback(colour)` sets the flat colour that CrystalGUI uses where there's nothing for the glass to show. For an open
page that fills its window, that's in small pictures of the window, such as its taskbar preview. For an element in a
popup, it's wherever the app's popups have drawn nothing behind that element. Other glass in an app doesn't use this
colour. Without `fallback()`, the colour is `#2b2d30`. Try `blur(8px) fallback(#2b2118)`.

**After `none`, it's the only colour the element gets**: `none fallback(#2b2118)` fills it with solid brown, and nothing
behind it is blurred. That's for a filter that comes from a theme, as in `var(--glass) fallback(#2b2118)`. In a theme that
sets [--glass](../values/theme-variables.md#glass-and-shadows) to `none`, the element is solid instead of see-through.

These are taskbar previews of the window in
[Make frosted glass](../../styling/frosted-glass.md#choose-the-flat-colour-used-instead-of-glass). Compare the pages
below the two title bars: the one with `fallback(#161a23)` is slightly darker and bluer.

<img src="../../../../images/css/styling/frosted-glass/fallback.webp" alt="Two taskbar previews of a window. With fallback(#161a23), its page is slightly darker and bluer than without fallback()" width="722">

---

### How the backdrop functions combine

**How it combines:** CrystalGUI applies the colour functions and each `material()` from left to right. Among the colour
functions, a `blur` gives the same result wherever you write it, but it matters which side of a `material()` it's on.
You can't write a `blur` after `luminosity`, unless there's a `material()` between them. After all of those, CrystalGUI
adds the light from `glow` and `edge`, then the grain from `noise`.

- **The order of colour functions matters.** `grayscale(1) tint(#ffd25780)` makes the backdrop grey, then draws a gold
  tint over it. `tint(#ffd25780) grayscale(1)` draws the gold tint first, then makes both the backdrop and the tint
  grey.

  <img src="../../../../images/css/reference/images/filters/backdrop-filter-order.webp" alt="Two cards. With grayscale(1) first, the card is gold. With tint(#ffd25780) first, it's grey" width="582">

- **The order of the bezel, light and grain functions doesn't matter**, and you can write `fallback` anywhere. If you
  write one of these functions twice, including `fallback`, CrystalGUI uses the last one.
- **Two blurs with no `material()` between them make one bigger blur**, but you can't add their lengths together.
  `blur(3px) blur(4px)` is the same as `blur(5px)`.
- **You can use `luminosity` once, after every `blur`.** A `material()` starts this rule again, because what comes after
  it works on a new picture: `luminosity(0.5) material(mymod:ripple) blur(2px)` works. Without a `material()` between
  them, if you use `luminosity` twice, or write a `blur` after it, CrystalGUI skips the whole filter. If you use more than one `tint`, CrystalGUI draws all of them. `luminosity` uses
  the brightness of the last `tint`, even if you write that `tint` after `luminosity` or on the other side of a `material()`.
- **At the moment, you can't put spaces inside a colour in `tint` or `fallback`.** `tint(rgba(255,0,0,0.5))` works, but
  with a space after each comma, CrystalGUI ignores the whole `tint` or `fallback`. The log only mentions the problem if
  CrystalGUI has to skip the whole filter. Hex colours and colour names always work, because they don't have spaces.
- **A function that `filter` has too is read the same way.** A negative amount, an amount in the wrong unit, or a
  word that isn't a function makes CrystalGUI skip the whole filter.
- **If CrystalGUI doesn't know a function's name, it ignores that function** and uses the rest of the filter. The game's
  log shows a message like `Unknown backdrop-filter function sparkle() — ignored`. If CrystalGUI can't use any of the
  filter's functions, it skips the whole filter.

**Default:** `none` · **Inherited:** no · **Animates:** yes

It changes the same way as [filter](#filter): the functions in the same place blend, a missing one counts as one that
doesn't change anything, and two different functions in the same place switch halfway through. A `material()` blends or
cross-fades [as it does in filter](#a-material-as-a-filter). The numbers of the bezel, edge line and grain, such as
`ior()` and `edge()`, and the `fallback` colour, blend too.

**Used in:** [Make frosted glass](../../styling/frosted-glass.md)
