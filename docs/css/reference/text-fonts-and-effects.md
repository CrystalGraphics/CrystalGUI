---
title: Text, fonts and effects
description: Every value for text's colour, font and size, how it lines up and wraps, the effects and lines on its letters, and how a text box shows where players type.
sidebar_position: 12
kind: reference
---

# Text, fonts and effects

These properties choose how text looks: its colour, its font and size, how it lines up and wraps, and effects and lines
on its letters, such as shadows, outlines and underlines. Three more, [caret-color](#caret-color),
[caret-width](#caret-width) and [selection-color](#selection-color), choose how a text box shows where players are
typing.

<!-- picture: the card with "Feed the wolves" five times: plain; a gold colour and a bigger size; bold and italic; underlined; a dark outline and a soft shadow -->

**They change three kinds of text:**

- **Text you make with `UIText`**, whose CSS type is `text`. Text that's a **part** of another element, such as a
  button's word *Accept*, is a `UIText` too. The button made it, so it gets these properties from the button.
- **The text players type in a text box** (`TextField`, type `textfield`).
- **The text in the code editor** (`TextEditor`, type `texteditor`).

**They're inherited, except `text-overflow`.** So you can put them on a container, and all the text inside it uses them.
[Use inheritance to pass styles from a container to its contents](../core/05-pass-styles-down-with-inheritance.md)
explains how that works. **`font-size` is different:** CrystalGUI's default CSS rules, called built-in styles, give
every element `font-size: 20px`, so a size on a container doesn't reach the text inside it. Put the size on the text.

**Text that nothing gives a colour is white**, even in a light theme.

**At the moment, text boxes and the code editor don't use all of them.** A *no* in this table means the property
doesn't change that kind of text. A dash means there's nothing for it to change: players can't type in a `UIText`, so it
has no caret and no selection:

| Properties | `UIText` | Text box | Code editor |
|---|---|---|---|
| `color`, `font-family`, `font-size` | yes | yes | yes |
| `font-weight`, `font-style`, `text-align`, `white-space`, `text-overflow`, `text-decoration-line`, `text-decoration-color` | yes | no | no |
| `line-height` | no | yes | yes |
| `text-offset`, `text-shadow`, `text-stroke` and its parts, `stroke-align`, `paint-order`, `text-fill-color` | yes | yes | no |
| `caret-color`, `selection-color` | – | yes | no |
| `caret-width` | – | yes | yes |

<details>
<summary>The rest of the CSS in these pictures</summary>

In these pictures, the card is brown, and it's on a dark background. Its text, *Feed the wolves*, is a `UIText` with the
class `title`. Each label is the CSS that's different in that panel. Except in the text box pictures, the card has this
CSS too:

```css
.card {
    width: 180px;
    height: 80px;
    align-items: center;
    justify-content: center;
    background: #5c4526;
}

.title {
    color: #f4e9d8;
    font-size: 24px;
}
```

</details>

**The properties, by what they change:**

| Property | What it does |
|---|---|
| **[The text's colour and font](#the-texts-colour-and-font)** | |
| [color](#color) | sets the text's colour |
| [font-family](#font-family) | chooses the font |
| [font-size](#font-size) | sets how big the letters are |
| [font-weight](#font-weight) | makes the letters bold |
| [font-style](#font-style) | makes the letters lean |
| **[Lines and wrapping](#lines-and-wrapping)** | |
| [line-height](#line-height) | sets how tall each line of text is |
| [text-align](#text-align) | puts the text on the left, in the centre or on the right |
| [white-space](#white-space) | says whether the text can go onto more than one line |
| [text-overflow](#text-overflow) | ends text that doesn't fit with *…* |
| [text-offset](#text-offset) | moves the letters without moving their element |
| **[Effects](#effects)** | |
| [text-shadow](#text-shadow) | adds shadows behind the letters, or inside them |
| [text-stroke](#text-stroke) | draws an outline around the letters, and sets its width and colour |
| [text-stroke-width](#text-stroke-width) | sets how thick the outline is |
| [text-stroke-color](#text-stroke-color) | sets the outline's colour |
| [stroke-align](#stroke-align) | puts the outline outside the letters' edges, on them, or inside them |
| [paint-order](#paint-order) | puts the outline in front of the letters or behind them |
| [text-fill-color](#text-fill-color) | fills the letters with a colour other than `color` |
| **[Lines on the text](#lines-on-the-text)** | |
| [text-decoration-line](#text-decoration-line) | draws a line under, over or through the text |
| [text-decoration-color](#text-decoration-color) | sets that line's colour |
| **[Where players type](#where-players-type)** | |
| [caret-color](#caret-color) | sets the colour of the line that shows where players are typing |
| [caret-width](#caret-width) | sets how thick that line is |
| [selection-color](#selection-color) | sets the colour behind the text players select |

- **`currentcolor`** means the element's own [color](#color).
- **A font** is a set of letters drawn in one style. The text on this page is in one font, and its code is in another.

For lengths and colours, see [Units and colours](units-and-colours.md).

---

## The text's colour and font

These choose what the letters themselves look like: their colour, the font that draws them, how big they are, and
whether they're bold or lean. Most text only needs these.

<!-- picture: the card four times: plain; gold; JetBrains Mono; bold, italic and bigger -->

---

### color

Sets the text's colour.

<!-- picture: the card three times, with its text cream, gold and orange-red -->

```css
.title {
    color: gold;
}
```

This makes *Feed the wolves* gold.

**Values**

| Value | What it does | Try |
|---|---|---|
| A colour | colours the text. Any colour from [Units and colours](units-and-colours.md) works, including see-through ones | `color: #d9a93f` |
| `transparent` | makes the text invisible, but it still takes up its space | `color: transparent` |

**How it combines:** `color` is also what `currentcolor` means, on this element and everything that inherits it. So
`color` also changes the outline, the lines on the text and the shadows, unless they have their own colour. It also
changes borders and outlines on the element that use `currentcolor`.

- **Buttons, dropdowns, tabs, text boxes, the code editor, dialogs, popovers and menus** have a `color` from the built-in
  styles, so they don't inherit one. Put the colour on them, or on the text inside them.
- **In a theme**, use `color: var(--fg)` to get the theme's text colour. [The general theme
  variables](../core/10-make-and-use-themes-with-global-variables.md#the-general-theme-variables) lists the others.

**Default:** `#FFFFFF`, which is white · **Inherited:** yes · **Animates:** yes

**Used in:** [Write your first rules](../introduction/03-write-your-first-rules.md) · [Choose colours and
sizes](../introduction/04-choose-colours-and-sizes.md) · [Use inheritance to pass styles from a container to its
contents](../core/05-pass-styles-down-with-inheritance.md)

---

### font-family

Chooses the font family that draws the text.

<!-- picture: the card three times: IBM Plex Sans (the default), JetBrains Mono, and the Minecraft font -->

**What a font family is.** In a word processor, the list of fonts has names such as *Arial*, and the **B** and *I*
buttons make the letters bold or italic. *Arial* isn't one font. It's a set of fonts with the same design: one with
ordinary letters, one with thicker **bold** letters, one with leaning *italic* letters, and often more. That set is
called a **font family**, because its fonts are related like the people in a family: each one is different, but you can
tell they belong together. Each font in it is one **member** of the family. *IBM Plex Sans*, the family CrystalGUI's
text starts in, has members called *IBM Plex Sans Regular*, *IBM Plex Sans Bold* and *IBM Plex Sans Italic*, among
others.

**`font-family` only chooses the family.** [font-weight](#font-weight) and [font-style](#font-style) then choose which
member draws the letters, like the **B** and *I* buttons: `font-weight: bold` asks the family for its bold member, and
`font-style: italic` for its italic one. So one `font-family` line works for all of a family's text, bold or not.

**Where the bold and italic members come from** depends on how you name the family, in the values below:

- **A family installed on the player's computer, or a general name** such as `monospace`, uses its real bold and italic
  members, if the computer has them.
- **A font file** holds only one member, usually the regular one. So CrystalGUI makes bold and italic letters from it
  itself, by thickening and slanting them. That's how the IBM Plex Sans that comes with CrystalGUI gets its bold: only
  its regular file is included.

```css
.title {
    font-family: "crystalgui:ui/fonts/JetBrainsMono-Regular.ttf", monospace;
}
```

This draws *Feed the wolves* in JetBrains Mono, a family that comes with CrystalGUI. If its file can't be loaded, it
uses the computer's own monospace family, where every letter is the same width.

**Values**

Write one or more, **with commas between them**. CrystalGUI uses the first one it can load, and the others give it any
letters that one doesn't have. Each one is one of these:

| Kind | What it chooses | Try |
|---|---|---|
| **A font file** | a `.ttf` or `.otf` file in a mod. Write the mod's id, a colon, then the file's path inside the mod's `assets/<mod id>/` folder. Put it in quotes | `font-family: "wolfquest:ui/fonts/wolf.ttf"` |
| **An installed font's name** | a font installed on the player's computer, by its name. Put it in quotes if it has a space | `font-family: "Cascadia Code"` |
| **A general name** | whichever font the player's computer uses for that kind of text: `serif`, `sans-serif`, `monospace`, `cursive`, `fantasy`, `system-ui`, `ui-serif`, `ui-sans-serif`, `ui-monospace`, `ui-rounded`, `emoji` or `math` | `font-family: serif` |

**These font files come with CrystalGUI:**

| Font | Write |
|---|---|
| IBM Plex Sans, the font every element starts with | `"crystalgui:ui/fonts/IBMPlexSans-Regular.ttf"` |
| JetBrains Mono, the code editor's font | `"crystalgui:ui/fonts/JetBrainsMono-Regular.ttf"` |
| Minecraft's font, which the optional stylesheet `crystalgui:ore` uses | `"crystalgraphics:fonts/Minecraft.otf"` |

[Use your own font](../styling/use-your-own-font.md) shows how to add a font file to your mod.

**How it combines:** CrystalGUI tries each font from left to right, and uses the first one it can load for the text.

- **If a letter isn't in that font,** it uses the next font in the list that has it. If none of them have it, such as
  Japanese letters in a font for English, it uses one from the player's computer.
- **If none of the fonts can be loaded,** it uses the computer's own `sans-serif` font.
- **Players' computers have different fonts installed.** If you name an installed font, put a general name after it,
  such as `"Cascadia Code", monospace`, so every player gets a font of the same kind.
- **If your font doesn't change,** check the path. CrystalGUI writes `FontFamilyCache: font asset not found:` and the
  path in the log when a font file isn't where the path says.
- **There's no `font` shorthand.** Write `font-family`, `font-size`, `font-weight` and `font-style` on their own.

**Default:** `crystalgui:ui/fonts/IBMPlexSans-Regular.ttf` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

### font-size

Sets how big the letters are.

<!-- picture: the card three times, with font-size 16px, 24px and 32px -->

```css
.title {
    font-size: 28px;
}
```

This makes *Feed the wolves* bigger than the `20px` that every element starts with.

**Values**

| Value | What it does | Try |
|---|---|---|
| A length in `px` | sets the size. `0` needs no unit | `font-size: 16px` |

- **Always write `px`.** A number with no unit, such as `font-size: 28` <!-- wrong -->, doesn't work: CrystalGUI skips that line and
  writes a warning in the log.
- **At the moment, `em` and `%` don't work in `font-size`.**

**How it combines:** **the built-in styles give every element `font-size: 20px`.** So `font-size` on a container
doesn't change the text inside it: that text already has its own size. **Put the size on the text itself**, such as
`.title` here.

- **The parts of an element are the exception.** A button's word *Accept* gets its size from the button, so
  `button { font-size: 16px; }` changes it.
- **`em` in other properties counts in this size.** For example, `text-stroke-width: 0.1em` is a tenth of it.

**Default:** `20px`, from the built-in styles. Without them, it's `16px` · **Inherited:** yes, but the built-in styles
set it on every element · **Animates:** no

**Used in:** [Choose colours and sizes](../introduction/04-choose-colours-and-sizes.md) · [Use inheritance to pass
styles from a container to its contents](../core/05-pass-styles-down-with-inheritance.md)

---

### font-weight

Makes the letters bold, which means thicker.

<!-- picture: the card twice, with font-weight normal and bold -->

```css
.title {
    font-weight: bold;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | the letters' usual thickness | `font-weight: normal` |
| `bold` | thicker letters | `font-weight: bold` |
| A number from `100` to `900` | `600` and up are bold. Anything lower is normal | `font-weight: 700` |

**How it combines:** **a font file usually holds only one thickness, so CrystalGUI makes its letters thicker itself.**
That's how IBM Plex Sans and the other font files that come with CrystalGUI get bold. A variable font file, which holds
every thickness, uses its own bold letters. So does an installed font that has them.

- **At the moment, text boxes and the code editor don't use `font-weight`.**
- **`bolder` and `lighter` don't work.** Write `bold` or `normal`.

**Default:** `normal` · **Inherited:** yes · **Animates:** no

**Used in:** [Choose colours and sizes](../introduction/04-choose-colours-and-sizes.md)

---

### font-style

Makes the letters lean to the right, which is called *italic*.

<!-- picture: the card twice, with font-style normal and italic -->

```css
.title {
    font-style: italic;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | upright letters | `font-style: normal` |
| `italic` | leaning letters | `font-style: italic` |
| `oblique` | leaning letters. At the moment, it looks the same as `italic` | `font-style: oblique` |

**How it combines:** **CrystalGUI makes the letters lean itself**, by slanting the upright ones. An installed font with
its own italic letters uses those.

- **At the moment, text boxes and the code editor don't use `font-style`.**

**Default:** `normal` · **Inherited:** yes · **Animates:** no

**Used in:** [Use inheritance to pass styles from a container to its
contents](../core/05-pass-styles-down-with-inheritance.md)

---

## Lines and wrapping

These choose where the text sits in its element: how tall its lines are, which side it lines up on, whether a long text
goes onto another line or ends with *…*, and where its letters are drawn.

<!-- picture: a narrow card with a long quest title three times: wrapped onto two lines and centred; on one line, ending with …; on one line, going past the card's edge -->

---

### line-height

Sets how tall each line of text is, compared with the letters' size.

<!-- picture: a text box twice, with line-height normal and 2, each with its height set to auto -->

```css
texteditor {
    line-height: 1.6;
}
```

This makes each line in the code editor 1.6 times as tall as its `font-size`, so there's more space between the lines.

**Values**

| Value | What it does | Try |
|---|---|---|
| A number with no unit | multiplies the `font-size`. With `font-size: 20px`, `1.5` makes each line `30px` tall | `line-height: 1.5` |
| `normal` | uses the space the font asks for | `line-height: normal` |

- **Don't write a unit.** `line-height: 30px` <!-- wrong --> doesn't work. Write `1.5` instead.

**How it combines:**

- **In the code editor,** it sets the height of every line. The built-in styles give it `1.4`.
- **In a text box,** it sets how tall the box is when nothing sets its `height`. The built-in styles make every text box
  `32px` tall, so you'll only see a difference if you set its `height` to `auto`.
- **At the moment, `UIText` doesn't use `line-height`.** Its lines are always as tall as the font asks for.

**Default:** `normal` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

### text-align

Puts the text on the left of its element, in the centre or on the right.

<!-- picture: a wide card three times, with the title on the left, in the centre and on the right -->

```css
.title {
    width: 100%;
    text-align: center;
}
```

The `UIText` is as wide as the card, and its text is in the middle of that width.

**Values**

| Value | What it does | Try |
|---|---|---|
| `left` | puts the text against the element's left edge | `text-align: left` |
| `center` | puts it in the middle | `text-align: center` |
| `right` | puts it against the right edge | `text-align: right` |

**How it combines:** it moves the text inside the `UIText`'s own width. **If the `UIText` is only as wide as its text,
nothing moves.** Give it a `width`, or let its container stretch it. In a column, CrystalGUI's
containers stretch each element to their own width unless `align-items` says otherwise.

- **To move the whole `UIText` instead,** use its container's [align-items](flexbox.md#align-items) or
  [justify-content](flexbox.md#justify-content).
- **At the moment, text boxes and the code editor don't use `text-align`.**

**Default:** `left` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

### white-space

Says whether text can go onto more than one line. *White space* means the spaces between words, and the property
decides whether a line can end at one of them.

<!-- picture: a narrow card twice, with a long quest title: with normal it wraps onto two lines, with nowrap it stays on one and goes past the card's edge -->

```css
.title {
    white-space: nowrap;
}
```

This keeps *Feed the wolves* on one line, however narrow the card is.

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | starts a new line when the text reaches the element's edge | `white-space: normal` |
| `nowrap` | keeps the text on one line, even if it goes past the element's edge | `white-space: nowrap` |

**How it combines:** with `nowrap`, the text past the edge is still drawn, unless a container's
[overflow](scrolling-and-resizing.md#overflow) cuts it off. To end it with *…* instead, use
[text-overflow](#text-overflow).

- **`pre`, `pre-wrap` and `pre-line` don't work.**
- **At the moment, text boxes and the code editor don't use `white-space`.** A text box always keeps its text on one
  line.

**Default:** `normal` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

### text-overflow

Ends text that doesn't fit with *…*.

<!-- picture: a narrow card twice, with a long quest title on one line: with clip it goes past the card's edge, with ellipsis it ends with … inside it -->

```css
.title {
    width: 120px;
    white-space: nowrap;
    text-overflow: ellipsis;
}
```

The title stays on one line, `120px` wide. If it's longer than that, it stops at the last letter that fits with *…*
after it.

**Values**

| Value | What it does | Try |
|---|---|---|
| `clip` | lets the text go past the edge | `text-overflow: clip` |
| `ellipsis` | cuts the text off and adds *…* at the end. It can cut a word in half | `text-overflow: ellipsis` |

**How it combines:** **`ellipsis` needs all three lines of the example, on the `UIText` itself:**

- **A width** that's narrower than the text. A `width`, a `max-width`, or a container that stretches the `UIText` all
  work.
- **`white-space: nowrap`.** Text that can wrap onto another line always fits, so there's nothing to cut off.
- **`text-overflow` on the `UIText`, not on a container.** It's the only property on this page that isn't inherited, so
  a container's `text-overflow` never reaches the text. `white-space` is inherited, so a container's `nowrap` does reach
  it, and the text stays on one line without *…*.

- **At the moment, text boxes and the code editor don't use `text-overflow`.**

**Default:** `clip` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

### text-offset

Moves the letters without moving their element.

<!-- picture: the card twice, with the Minecraft font: without text-offset its letters sit too high, with text-offset: 0 2px they're in the middle -->

```css
.title {
    text-offset: 0 2px;
}
```

This draws the letters of *Feed the wolves* `2px` lower. The `UIText` itself stays where it was.

**Values**

Write one or two lengths, with a space between them:

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Across** | moves the letters to the right. A negative length moves them to the left | – | `text-offset: 3px` |
| **Down** | moves the letters down. A negative length moves them up | it's `0` | `text-offset: 0 -1px` |

Each one can be a length in `px`, or a percentage. **A percentage is of the element's own width** for the first length,
**and of its height** for the second.

**How it combines:** **only the letters move.** The element's size and position stay the same, so nothing around it
moves, and players still click the element where it was. That's why it's the right fix for a font whose letters sit too
high or too low in their line. `padding` would move the element's contents, but the font's letters would still sit
unevenly. The optional stylesheet `crystalgui:ore` writes `text-offset: 0 2px` for Minecraft's font, whose letters sit
too high.

- **`text-offset` is a [shorthand](shorthands.md).** It sets `text-offset-x` and `text-offset-y`, which you can't write
  on their own.
- **The letters' shadow, outline and lines move with them.**
- **At the moment, the code editor doesn't use `text-offset`.**

**Default:** `0 0` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

## Effects

These draw on and around the letters: a shadow behind them or inside them, an outline around them, and a fill that's a
different colour from `color`. Use them to make text stand out from a busy background, or to make a title look like a
game's logo.

<!-- picture: the card four times: a soft shadow; a dark outline; hollow letters with a gold outline; a gold glow -->

---

### text-shadow

Adds shadows behind the letters, or inside them.

<!-- picture: the card three times: a sharp black shadow down and to the right; a soft black one; a gold glow with no offset -->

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

<!-- picture: the card twice, with a shadow that has a spread of 1px and one that's inset -->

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
- **To give the whole element a shadow, not only its text,** use [drop-shadow()](filters-and-effects.md#the-drop-shadow-function).
  The same blur length is twice as soft in `drop-shadow()`.
- **Buttons, dropdowns, tabs and checkboxes** have a `text-shadow` from the built-in styles, so they don't inherit one.

**Default:** `none` · **Inherited:** yes · **Animates:** yes

**Used in:** [Use inheritance to pass styles from a container to its
contents](../core/05-pass-styles-down-with-inheritance.md)

---

### text-stroke

Draws an outline around the letters, and sets how thick it is and its colour. A **stroke** is a line drawn along the
edge of a shape, like tracing it with a pen. Here the shapes are the letters, so their stroke is their outline.

<!-- picture: the card three times: no outline; text-stroke: 2px #2b1d0c; text-stroke: 1px gold with a transparent text-fill-color, so the letters are hollow -->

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

**How it combines:** `text-stroke` is a [shorthand](shorthands.md) for `text-stroke-width` and `text-stroke-color`.
**It always sets both**, even if you leave one out. To change only one, put its own property below `text-stroke`.

- [stroke-align](#stroke-align) chooses whether the outline goes outside the letters' edges, on them or inside them, and
  [paint-order](#paint-order) whether it's in front of the letters or behind them.
- **To draw only the outline,** with hollow letters, add `text-fill-color: transparent`.

**Default:** no outline · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

### text-stroke-width

Sets how thick the outline around the letters is.

<!-- picture: the card three times, with a dark outline 1px, 2px and 3px thick -->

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
| A length in `em` | counts in the text's own `font-size`. `0.1em` is a tenth of it | `text-stroke-width: 0.08em` |
| A percentage | is also of the text's `font-size`, not the element's size. `10%` is a tenth of it | `text-stroke-width: 10%` |

**How it combines:** `em` and percentages give text of every size an outline that looks the same. `2px` is thick on
small text and thin on big text.

- **A font can only carry an outline up to a certain thickness.** If you ask for more, CrystalGUI draws the thickest
  outline it can.
- **[text-stroke](#text-stroke) sets this too**, so put `text-stroke-width` below it.

**Default:** `0` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

### text-stroke-color

Sets the colour of the outline around the letters.

<!-- picture: the card twice, with a 2px outline in the text's cream (currentcolor) and in dark brown -->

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
| `currentcolor` | uses the text's own `color`, even if the letters are filled with [text-fill-color](#text-fill-color) | `text-stroke-color: currentcolor` |

**How it combines:** a colour on its own draws nothing. Set a width too.

- **[text-stroke](#text-stroke) sets this too**, so put `text-stroke-color` below it.
- **A completely see-through colour removes the outline.**

**Default:** `currentcolor` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

### stroke-align

Chooses where the outline goes: outside the letters' edges, on them, or inside them.

<!-- picture: the card three times, each with a thick 3px gold outline: outset, center and inset -->

```css
.title {
    text-stroke: 3px gold;
    stroke-align: center;
}
```

The gold outline is centred on each letter's edge: half of it is outside the letter, and half is inside.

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

<!-- picture: the card twice, each with a thick 4px dark outline centred on the letters' edges: with normal it covers half of each letter, with stroke it only shows outside them -->

```css
.title {
    text-stroke: 4px #2b1d0c;
    stroke-align: center;
    paint-order: stroke;
}
```

The outline is drawn first, and the letters on top. So the half of the outline that's inside each letter is hidden, and
the letters keep their full shape.

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | draws the outline in front of the letters | `paint-order: normal` |
| `fill` | the same as `normal` | `paint-order: fill` |
| `stroke` | draws the outline behind the letters | `paint-order: stroke` |

**How it combines:** you only see a difference where the outline and the letters overlap, which is with
`stroke-align: center` or `inset`. An `outset` outline is all outside the letters, so it looks the same either way.

- **With `inset`, `stroke` hides the whole outline.** See [stroke-align](#stroke-align).

**Default:** `normal` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

### text-fill-color

Fills the letters with a colour other than their [color](#color).

<!-- picture: the card twice, both with a cream color and a 2px dark outline: with a gold text-fill-color, and with a transparent one -->

```css
.title {
    color: #f4e9d8;
    text-fill-color: gold;
    text-stroke: 2px;
}
```

The letters are gold. The outline has no colour of its own, so it uses `currentcolor`, which is still the cream
`color`.

**Values**

| Value | What it does | Try |
|---|---|---|
| A colour | fills the letters with it | `text-fill-color: #d9a93f` |
| `currentcolor` | fills them with their `color` | `text-fill-color: currentcolor` |
| `transparent` | leaves them empty. With an outline, the letters are hollow | `text-fill-color: transparent` |

**How it combines:** only the letters change. `currentcolor` still means `color`, so the outline keeps it.

- **A shadow with no colour of its own uses the fill colour,** not `color`.

**Default:** `currentcolor` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

## Lines on the text

These draw a line under the text, over it or through it, such as a line through a quest that's finished.

<!-- picture: two quest titles, one underlined and one with a line through it -->

---

### text-decoration-line

Draws a line under the text, over it, or through it. Lines like these are called **decorations**, which is where this
property's name, and [text-decoration-color](#text-decoration-color)'s, come from.

<!-- picture: the card four times, with underline, overline, line-through, and underline overline together -->

```css
.title {
    text-decoration-line: underline;
}
```

This draws a line under *Feed the wolves*, in the same colour as its letters.

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | no lines | `text-decoration-line: none` |
| `underline` | a line under the text | `text-decoration-line: underline` |
| `overline` | a line over the text | `text-decoration-line: overline` |
| `line-through` | a line through the middle of the text | `text-decoration-line: line-through` |

**You can use several of them,** with spaces between them: `text-decoration-line: underline overline` draws a line under
the text and one over it.

**How it combines:** each line is solid, and as thick as the font says. [text-decoration-color](#text-decoration-color)
chooses its colour.

- **There's no `text-decoration` shorthand.** Write `text-decoration-line` and `text-decoration-color` on their own.
- **At the moment, text boxes and the code editor don't use `text-decoration-line`.**

**Default:** `none` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

### text-decoration-color

Sets the colour of the lines that [text-decoration-line](#text-decoration-line) draws.

<!-- picture: the card twice, underlined: once in the text's cream, once in orange-red -->

```css
.title {
    text-decoration-line: underline;
    text-decoration-color: tomato;
}
```

The letters stay cream, and the line under them is orange-red.

**Values**

| Value | What it does | Try |
|---|---|---|
| A colour | colours the lines | `text-decoration-color: #d9a93f` |
| `currentcolor` | uses the text's own `color` | `text-decoration-color: currentcolor` |

**How it combines:** a colour on its own draws nothing. Set `text-decoration-line` too.

- **At the moment, text boxes and the code editor don't use `text-decoration-color`.**

**Default:** `currentcolor` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

## Where players type

These only change text boxes. The **caret** is the thin line that shows where the next letter players type will go, and
the **selection** is the text players have marked, such as by dragging across it.

<!-- picture: a text box with focus: a gold caret after some words, and another word selected in see-through gold -->

---

### caret-color

Sets the colour of the **caret**, the thin line in a text box that shows where the next letter players type will go.

<!-- picture: a text box with focus, its caret after the word "wolves": in the text's colour, then gold -->

```css
textfield {
    color: #f4e9d8;
    caret-color: gold;
}
```

The words players type stay cream, and the caret is gold, so it stands out from them.

**Values**

| Value | What it does | Try |
|---|---|---|
| A colour | colours the caret | `caret-color: gold` |
| `currentcolor` | uses the text's own `color` | `caret-color: currentcolor` |

**How it combines:** the caret blinks, and only shows while the text box has focus, which means it gets the player's key
presses. It doesn't show while some of the text is selected.

- **At the moment, the code editor doesn't use `caret-color`.** It draws its caret in its own colour.

**Default:** `currentcolor` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

### caret-width

Sets how thick the caret is.

<!-- picture: a text box with focus twice, with caret-width 1px and 3px -->

```css
textfield {
    caret-width: 2px;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| A length in `px` | sets the thickness | `caret-width: 3px` |

**How it combines:** text boxes and the code editor both use it. The built-in styles give the code editor `2px`.

**Default:** `1px` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

### selection-color

Sets the colour behind the text that players select in a text box.

<!-- picture: a text box with focus and the word "wolves" selected, twice: with the default green, and with #d9a93f80 -->

```css
textfield {
    selection-color: #d9a93f80;
}
```

This puts see-through gold behind the selected letters. The `80` at the end makes it see-through.

**Values**

| Value | What it does | Try |
|---|---|---|
| A colour | colours the space behind the selected letters. A see-through one lets the text box's background show through | `selection-color: #3c8527` |

**How it combines:** only the space behind the letters changes. **The selected letters keep their own `color`.** The
selection only shows while the text box has focus, which means it gets the player's key presses.

- **In web CSS, this is `::selection { background-color: … }`.** That doesn't work in CrystalGUI, so use
  `selection-color`.
- **At the moment, the code editor doesn't use `selection-color`.** It draws its selection in its own colour.

**Default:** `#3C852780`, a see-through green · **Inherited:** yes · **Animates:** yes


**Used in:** no guides at the moment
