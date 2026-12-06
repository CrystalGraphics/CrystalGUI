---
title: Text effects
description: Every value for text's colour, and the effects on its letters, such as shadows and outlines.
sidebar_position: 3
kind: reference
---

# Text effects

<!-- remake: python tools/studio/studio.py take css/reference/text/effects-old -->

These properties choose text's colour, and effects on its letters, such as shadows and outlines.

Here are six looks you can make with these properties. Each is labelled with its name, and its CSS is in the block
under the picture:

<p><img src="../../../../images/css/reference/text/effects-old/text-at-a-glance.webp" alt="Six cards with the word Wolves in six looks. Neon: white letters with a blue glow on a dark card. Game title: gold blocky letters with a thick dark outline and a hard black shadow. Retro 3D: white letters with a stack of crimson, orange and gold shadows. Fire: pale yellow letters with an orange and red glow rising above them. Hollow: no fill, a cyan outline and a cyan glow. Terminal: green letters, all the same width, with a soft green glow on a black card" width="700"></p>

<details>
<summary>The CSS for these six looks</summary>

Each look is on the `UIText`. *Neon*, *retro 3D*, *fire* and *hollow* are on a card with `background: #0f172a`, and
*terminal* on one with `background: #020617`, so their glows show.

```css
/* neon */
.title {
    color: #f0f8ff;
    text-shadow: 0 0 2px white, 0 0 8px #3898ff, 0 0 20px #3898ff, 0 0 40px #3898ff;
}

/* game title */
.title {
    font-family: "Minecraft";
    color: #ffd257;
    text-stroke: 4px #2b1d0c;
    paint-order: stroke;
    text-shadow: 4px 4px 0 black;
}

/* retro 3D */
.title {
    color: #f8fafc;
    text-shadow: 1px 1px 0 crimson, 2px 2px 0 tomato, 3px 3px 0 orange, 4px 4px 0 gold;
}

/* fire */
.title {
    color: #fef3c7;
    text-shadow: 0 0 4px #fde047, 0 -4px 10px #f97316, 0 -8px 18px #dc2626;
}

/* hollow */
.title {
    text-fill-color: transparent;
    text-stroke: 2px #22d3ee;
    text-shadow: 0 0 8px #22d3ee;
}

/* terminal */
.title {
    font-family: "JetBrains Mono";
    color: #86efac;
    text-shadow: 0 0 6px #4ade80;
}
```

</details>

**They change three kinds of text:**

- **Text you make with `UIText`**, whose CSS type is `text`. Text that's a **part** of another element, such as a
  button's word *Accept*, is a `UIText` too. The button made it, so it gets these properties from the button.
- **The text players type in a text box** (`TextField`, type `textfield`).
- **The text in the code editor** (`TextEditor`, type `texteditor`).

**They're inherited.** So you can put them on a container, and all the text inside it uses them.
[Use inheritance to pass styles from a container to its contents](../../core/05-pass-styles-down-with-inheritance.md)
explains how that works.

**Text that nothing gives a colour is white**, even in a light theme.

**At the moment, text boxes and the code editor don't use all of them.** A *no* in this table means the property
doesn't change that kind of text:

| Properties | `UIText` | Text box | Code editor |
|---|---|---|---|
| [color](#color) | yes | yes | yes |
| [text-shadow](#text-shadow), [text-stroke](#text-stroke) and its parts, [stroke-align](#stroke-align), [paint-order](#paint-order), [text-fill-color](#text-fill-color) | yes | yes | no |

<details>
<summary>The rest of the CSS in these pictures</summary>

In these pictures, the card is slate grey, and it's on a dark background. Its text is a `UIText` with the class `title`.
Each label is the CSS that's different in that panel, on the title. A label that's a name, such as
*neon*, is one of the looks in [the picture at the top](#text-effects), and its CSS is under that picture.

**Most pictures show one word, *Wolves*, big enough to see a small difference.** Their card and title have this CSS too:

```css
.card {
    width: 240px;
    height: 100px;
    align-items: center;
    justify-content: center;
    background: #475569;
}

.title {
    color: #f8fafc;
    font-size: 44px;
}
```

**Where the word has to be big, such as to show sizes or an outline's width, it's on a bigger card:**

```css
.card {
    width: 380px;
    height: 150px;
    align-items: center;
    justify-content: center;
    background: #475569;
}

.title {
    color: #f8fafc;
    font-size: 96px;
}
```

</details>

**The properties, by what they change:**

| Property | What it does |
|---|---|
| **[Effects](#effects)** | |
| [color](#color) | sets the text's colour |
| [text-shadow](#text-shadow) | adds shadows behind the letters, or inside them |
| [text-stroke](#text-stroke) | draws an outline around the letters, and sets its width and colour |
| [text-stroke-width](#text-stroke-width) | sets how thick the outline is |
| [text-stroke-color](#text-stroke-color) | sets the outline's colour |
| [stroke-align](#stroke-align) | puts the outline outside the letters' edges, on them, or inside them |
| [paint-order](#paint-order) | puts the outline in front of the letters or behind them |
| [text-fill-color](#text-fill-color) | fills the letters with a colour other than [color](#color) |

- **`currentcolor`** means the element's own [color](#color).

For lengths and colours, see [Units](../values/units.md) and [Colours](../values/colours.md).

---

## Effects

These start with [color](#color), the text's own colour. The rest draw on and around the letters: a shadow behind
them or inside them, an outline around them, and a fill that's a different colour from `color`. Use them to make text stand out from a busy background, or to make a title look like a
game's logo.

Four of the looks from the top of the page: neon, a game title, fire, and hollow letters:

<p><img src="../../../../images/css/reference/text/effects-old/effects.webp" alt="Four cards with the word Wolves: white with a blue glow, gold blocky letters with a dark outline and a hard shadow, pale yellow with an orange and red glow above, and a cyan outline with a cyan glow and no fill" width="608"></p>

---

### color

Sets the text's colour.

*Wolves* in three colours:

<p><img src="../../../../images/css/reference/text/effects-old/color.webp" alt="Three slate cards with the word Wolves in white, gold and orange-red" width="608"></p>

```css
.title {
    color: gold;
}
```

This makes *Feed the wolves* gold.

**Values**

| Value | What it does | Try |
|---|---|---|
| A colour | colours the text. Any colour from [Colours](../values/colours.md) works, including see-through ones | `color: #d9a93f` |
| `transparent` | makes the text invisible, but it still takes up its space | `color: transparent` |

**How it combines:** `color` is also what `currentcolor` means, on this element and everything that inherits it. So
`color` also changes the outline, the lines on the text and the shadows, unless they have their own colour. It also
changes borders and outlines on the element that use `currentcolor`.

- **Buttons, dropdowns, tabs, text boxes, the code editor, dialogs, popovers and menus** have a `color` from the built-in
  styles, so they don't inherit one. Put the colour on them, or on the text inside them.
- **In a theme**, use `color: var(--fg)` to get the theme's text colour. [The general theme
  variables](../../core/10-make-and-use-themes-with-global-variables.md#the-general-theme-variables) lists the others.

**Default:** `#FFFFFF`, which is white · **Inherited:** yes · **Animates:** yes

**Used in:** [Write your first rules](../../introduction/03-write-your-first-rules.md) · [Choose colours and
sizes](../../introduction/04-choose-colours-and-sizes.md) · [Use inheritance to pass styles from a container to its
contents](../../core/05-pass-styles-down-with-inheritance.md)

---

### text-shadow

Adds shadows behind the letters, or inside them.

A sharp shadow, a soft one and a gold glow, then two looks made only with shadows. *Neon* is four glows of different
sizes. *Retro 3D* is four sharp shadows, each `1px` further down and to the right, in a different colour:

<p><img src="../../../../images/css/reference/text/effects-old/text-shadow.webp" alt="Five cards with the word Wolves: with a sharp black shadow down and to the right, with a soft one, with a gold glow all around the letters, white with a blue glow on a dark card, and white with a stack of crimson, orange and gold shadows" width="608"></p>

```css
.title {
    text-shadow: 2px 2px 4px black;
}
```

This draws a soft black shadow behind each letter, `2px` to the right and `2px` down.

**Values**

Write these parts for each shadow, **with spaces between them**:

| Part | What it does | Try |
|---|---|---|
| **Across** | moves the shadow to the right. A negative length moves it to the left | `text-shadow: 3px 0 black` |
| **Down** | moves the shadow down. A negative length moves it up | `text-shadow: 0 3px black` |
| **Blur** (optional) | softens the shadow. A bigger length makes it softer and spreads it further. It can't be negative. If you leave it out, it's `0`, so the shadow has sharp edges | `text-shadow: 0 2px 6px black` |
| **Spread** (optional, after the blur) | makes the shadow thicker than the letters before it's softened. It can't be negative. If you leave it out, it's `0` | `text-shadow: 0 0 2px 1px black` |
| **Colour** (optional) | sets the shadow's colour. If you leave it out, it's the colour the letters are filled with: their [color](#color), or their [text-fill-color](#text-fill-color) if they have one | `text-shadow: 0 2px 4px #00000080` |
| **`inset`** (optional) | draws the shadow inside each letter's shape instead of behind it | `text-shadow: 1px 1px 0 black inset` |

A spread makes a shadow thicker than the letters. `inset` puts it inside each letter, so the letters look darker on one
side:

<p><img src="../../../../images/css/reference/text/effects-old/text-shadow-spread-inset.webp" alt="Two slate cards with the word Wolves. In the first, a thick soft black shadow surrounds the letters. In the second, a dark edge runs along the inside of each letter" width="608"></p>

- **Always write both across and down,** even if one of them is `0`. With both at `0` and a blur, the shadow is a glow
  all around the letters: `text-shadow: 0 0 6px gold`.
- **Keep the lengths together, in this order:** across, down, blur, spread. The colour and `inset` can each go before
  or after them.
- **The lengths can use `px` or `em`,** but not percentages. A number with no unit, such as `2`, counts as `px`.
- **`none`** removes every shadow.

**How it combines:** to add several shadows, put commas between them. **The first one is drawn on top.**

```css
.title {
    text-shadow: 0 0 2px white, 0 0 8px gold;
}
```

- **Each letter has its own shadow,** in its own shape. If the text has an outline, the shadow has the outline's shape
  too.
- **To give the whole element a shadow, not only its text,** use [drop-shadow()](../images/filters.md#the-drop-shadow-function).
  The same blur length is twice as soft in `drop-shadow()`.
- **Buttons, dropdowns, tabs and checkboxes** have a `text-shadow` from the built-in styles, so they don't inherit one.

**Default:** `none` · **Inherited:** yes · **Animates:** yes

**Used in:** [Use inheritance to pass styles from a container to its
contents](../../core/05-pass-styles-down-with-inheritance.md)

---

### text-stroke

Draws an outline around the letters, and sets how thick it is and its colour. A **stroke** is a line drawn along the
edge of a shape, like tracing it with a pen. Here the shapes are the letters, so their stroke is their outline.

No outline, a black one, and a tomato one around hollow letters. Then two looks: *game title* puts a thick dark outline
behind gold letters in Minecraft's font, with a hard shadow. *Hollow* is a cyan outline with a cyan glow, and no fill:

<p><img src="../../../../images/css/reference/text/effects-old/text-stroke.webp" alt="Five cards with the word Wolves: with no outline, with a black outline, as hollow letters with an orange-red outline, as gold blocky letters with a thick dark outline and a hard shadow, and as hollow letters with a cyan outline and glow" width="608"></p>

```css
.title {
    text-stroke: 2px #2b1d0c;
}
```

This draws a dark brown outline around each letter, `2px` thick.

**Values**

Write one or both of these parts, **in any order**, with a space between them:

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Width** | sets how thick the outline is. Use any value from [text-stroke-width](#text-stroke-width) | it's `0`, so there's no outline | `text-stroke: 0.1em black` |
| **Colour** | sets the outline's colour. Use any value from [text-stroke-color](#text-stroke-color) | it's `currentcolor` | `text-stroke: 2px` |

To remove the outline, write `text-stroke: none`.

**How it combines:** `text-stroke` is a [shorthand](../shorthands.md) for [text-stroke-width](#text-stroke-width) and [text-stroke-color](#text-stroke-color).
**It always sets both**, even if you leave one out. To change only one, put its own property below `text-stroke`.

- [stroke-align](#stroke-align) chooses whether the outline goes outside the letters' edges, on them or inside them, and
  [paint-order](#paint-order) whether it's in front of the letters or behind them.
- **To draw only the outline,** with hollow letters, add `text-fill-color: transparent`.
- **Emoji in their own colours get no outline.** Each is made of coloured shapes, and outlining every shape would draw
  lines across the picture. Their [text-shadow](#text-shadow) is drawn as usual.

**Default:** no outline · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

### text-stroke-width

Sets how thick the outline around the letters is.

*Wolves* at `96px`, with a black outline `1px`, `3px`, `6px` and `12px` thick:

<p><img src="../../../../images/css/reference/text/effects-old/text-stroke-width.webp" alt="Four slate cards with a big word Wolves and a black outline that gets thicker from one card to the next, until the last is very heavy" width="880"></p>

```css
.title {
    text-stroke-width: 2px;
    text-stroke-color: #2b1d0c;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| A length | sets the thickness. `0` means no outline | `text-stroke-width: 1px` |
| A length in `em` | is a share of the text's own [font-size](fonts.md#font-size): `1em` is the whole `font-size`, and `0.1em` is a tenth of it. On `20px` text, `0.1em` is `2px`, and on `40px` text it's `4px` | `text-stroke-width: 0.1em` |
| A percentage | is also a share of the text's [font-size](fonts.md#font-size), not the element's size: `100%` is the whole `font-size`, so `10%` is the same as `0.1em` | `text-stroke-width: 10%` |

**How it combines:** `em` and percentages give text of every size an outline that looks the same. `2px` is thick on
small text and thin on big text.

In this clip, both words grow from `8px` to `96px` at the same time, then shrink back. **On top, with
`text-stroke: 2px black`, the outline stays `2px`,** so it's heavy while the word is small and becomes a thin line as it
grows. Below about `16px`, `2px` is more than the font can carry, so the outline is drawn as thick as it can be there.
**Underneath, with `text-stroke: 0.1em black`, the outline is always a tenth of the text's size,** from under `1px` to
about `10px`, so it grows and shrinks with the word, and the word looks the same at every size:

<p><img src="../../../../images/css/reference/text/effects-old/text-stroke-width-change.webp" alt="A clip of two slate cards, one above the other. In both, the word Wolves grows from tiny to very big, then shrinks back. In the top card, its black outline stays the same thickness, heavy on the small word and a thin line on the big one. In the bottom card, the outline grows and shrinks with the word, so it keeps the same look" width="440"></p>

- **A font can only carry an outline up to about `0.13em`,** which is about `2.3px` on `18px` text and about `12.6px`
  on `96px` text. If you ask for more, CrystalGUI draws the thickest outline it can, and writes a warning in the log.
- **[text-stroke](#text-stroke) sets this too**, so put `text-stroke-width` below it.

**Default:** `0` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

### text-stroke-color

Sets the colour of the outline around the letters.

A `3px` outline in `currentcolor`, which is the letters' own white, so they look bold. Then in black, and in tomato:

<p><img src="../../../../images/css/reference/text/effects-old/text-stroke-color.webp" alt="Three slate cards with the word Wolves. In the first, a white outline makes the letters look very bold. In the second, the outline is black, and in the third, orange-red" width="608"></p>

```css
.title {
    text-stroke-width: 2px;
    text-stroke-color: #2b1d0c;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| A colour | colours the outline | `text-stroke-color: black` |
| `currentcolor` | uses the text's own [color](#color), even if the letters are filled with [text-fill-color](#text-fill-color) | `text-stroke-color: currentcolor` |

**How it combines:** a colour on its own draws nothing. Set a width too.

- **[text-stroke](#text-stroke) sets this too**, so put `text-stroke-color` below it.
- **A completely see-through colour removes the outline.**

**Default:** `currentcolor` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

### stroke-align

Chooses where the outline goes: outside the letters' edges, on them, or inside them.

*Wolves* at `96px`, with a `4px` orange-red outline. With `outset`, it's all around the white letters, which look
bigger. With `center`, it covers their edges, so a white line is left down the middle of each stroke. With `inset`, it
fills the letters from their edges inwards, so they stay their usual size and turn orange-red. Only a hairline of white
is left in the middle of the widest strokes, where the outline from each edge doesn't quite meet:

<p><img src="../../../../images/css/reference/text/effects-old/stroke-align.webp" alt="Three slate cards with a big word Wolves and an orange-red outline. In the first, the outline goes around the white letters, which look bigger. In the second, it covers their edges, leaving a white line down the middle of each stroke. In the third, the letters are orange-red at their usual size, with only a hairline of white in the middle of the widest strokes" width="880"></p>

```css
.title {
    text-stroke: 3px tomato;
    stroke-align: center;
}
```

The orange-red outline is centred on each letter's edge: half of it is outside the letter, and half is inside.

**Values**

| Value | What it does | Try |
|---|---|---|
| `outset` | the whole outline is outside the letters' edges, so each letter keeps its shape and looks bigger | `stroke-align: outset` |
| `center` | half the outline is outside the edges, and half is inside | `stroke-align: center` |
| `inset` | the whole outline is inside the edges, so the letters stay the same size and their insides change colour | `stroke-align: inset` |

**How it combines:** it only changes where the outline is, not how thick it is.

- **Don't use `inset` with `paint-order: stroke`.** The outline is then behind the letters, and an `inset` outline is
  completely inside them, so you can't see any of it.

**Default:** `outset` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

### paint-order

Puts the outline in front of the letters, or behind them. CrystalGUI **paints**, or draws, each letter's fill and its
outline one after the other, and this chooses their order: whichever is painted last is on top.

*Wolves* at `96px`, with a `4px` orange-red outline centred on the letters' edges. With `normal`, it's in front,
covering the edges of each letter, so a white line is left down the middle of each stroke. With `stroke`,
it's behind them, so the white letters keep their full shape. The *game
title* look's thick outline is `outset` and its letters are solid, so the outline is behind them:

<p><img src="../../../../images/css/reference/text/effects-old/paint-order.webp" alt="Three cards. In the first two, a big word Wolves has an orange-red outline: over the edges of the white letters, so a white line is left down the middle of each stroke, then behind them, so the white letters are their full size. The third is gold blocky letters with a thick dark outline behind them" width="880"></p>

```css
.title {
    text-stroke: 3px tomato;
    stroke-align: center;
    paint-order: stroke;
}
```

The outline is drawn first, and the letters on top. So the half of the outline that's inside each letter is hidden, and
the letters keep their full shape.

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | draws the outline in front of the letters, except an `outset` outline on solid letters | `paint-order: normal` |
| `fill` | the same as `normal` | `paint-order: fill` |
| `stroke` | draws the outline behind the letters | `paint-order: stroke` |

**How it combines:** you see a difference where the outline and the letters overlap, which is with `center` or
`inset`. **An `outset` outline is drawn behind solid letters,** whatever `paint-order` says, so one letter's outline
never covers the next letter.

- **Letters you can see through keep their outline in front,** so hollow letters, with `text-fill-color: transparent`,
  still show it.

- **With `inset`, `stroke` hides the whole outline.** See [stroke-align](#stroke-align).

**Default:** `normal` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

### text-fill-color

Fills the letters with a colour other than their [color](#color).

Gold letters with a `3px` outline that has no colour of its own, so it's the white [color](#color). Then hollow letters with a
tomato outline, and underlined gold letters, where the line is gold too. *Hollow neon* fills nothing, and gives a cyan
outline a cyan glow:

<p><img src="../../../../images/css/reference/text/effects-old/text-fill-color.webp" alt="Four cards with the word Wolves: gold with a white outline, hollow with an orange-red outline, gold with a gold underline, and hollow with a glowing cyan outline on a dark card" width="608"></p>

```css
.title {
    color: #f4e9d8;
    text-fill-color: gold;
    text-stroke: 2px;
}
```

The letters are gold. The outline has no colour of its own, so it uses `currentcolor`, which is still the cream
[color](#color).

**Values**

| Value | What it does | Try |
|---|---|---|
| A colour | fills the letters with it | `text-fill-color: #d9a93f` |
| `currentcolor` | fills them with their [color](#color) | `text-fill-color: currentcolor` |
| `transparent` | leaves them empty. With an outline, the letters are hollow | `text-fill-color: transparent` |

**How it combines:** `currentcolor` still means [color](#color), so the outline keeps it.

- **A shadow with no colour of its own uses the fill colour,** not [color](#color).
- **So do the lines under, over or through the text,** unless [text-decoration-color](lines-and-wrapping.md#text-decoration-color) gives
  them a colour of their own.

**Default:** `currentcolor` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment
