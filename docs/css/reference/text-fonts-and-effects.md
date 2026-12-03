---
title: Text, fonts and effects
description: Every value for text's colour, font and size, how it lines up and wraps, the effects and lines on its letters, and how a text box shows where players type.
sidebar_position: 12
kind: reference
---

# Text, fonts and effects

<!-- remake: python tools/studio/studio.py take css/reference/text-fonts-and-effects -->

These properties choose how text looks: its colour, its font and size, how it lines up and wraps, and effects and lines
on its letters, such as shadows, outlines and underlines. Three more, [caret-color](#caret-color),
[caret-width](#caret-width) and [selection-color](#selection-color), choose how a text box shows where players are
typing.

Here are six looks you can make with these properties. Each is labelled with its name, and its CSS is in the block
under the picture:

<p><img src="../../../images/css/reference/text-fonts-and-effects/text-at-a-glance.webp" alt="Six cards with the word Wolves in six looks. Neon: white letters with a blue glow on a dark card. Game title: gold blocky letters with a thick dark outline and a hard black shadow. Retro 3D: white letters with a stack of crimson, orange and gold shadows. Fire: pale yellow letters with an orange and red glow rising above them. Hollow: no fill, a cyan outline and a cyan glow. Terminal: green letters, all the same width, with a soft green glow on a black card" width="608"></p>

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

In these pictures, the card is slate grey, and it's on a dark background. Its text is a `UIText` with the class `title`.
Each label is the CSS that's different in that panel, on the title or the text box. A label that's a name, such as
*neon*, is one of the looks in [the picture at the top](#text-fonts-and-effects), and its CSS is under that picture.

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

**The pictures about lines and wrapping show a sentence at its usual size.** The `UIText`'s own edges are drawn as a
thin dashed line, so you can see where the element ends. They have this CSS instead:

```css
.card {
    width: 240px;
    height: 100px;
    justify-content: center;
    padding: 0 12px;
    background: #475569;
}

.title {
    color: #f8fafc;
    font-size: 20px;
}
```

**The text box pictures have this instead:**

```css
textfield {
    width: 240px;
    color: #f8fafc;
}
```

</details>

**The properties, by what they change:**

| Property | What it does |
|---|---|
| **[The text's colour and font](#the-texts-colour-and-font)** | |
| [color](#color) | sets the text's colour |
| [font-size](#font-size) | sets how big the letters are |
| [font-family](#font-family) | chooses the font |
| [font-weight](#font-weight) | makes the letters bold |
| [font-style](#font-style) | makes the letters lean |
| [@font-face](#font-face) | gives your font files a family name |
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

These choose what the letters themselves look like: their colour, how big they are, the font that draws them, and
whether they're bold or lean. Most text only needs these.

The word *Wolves* in white, then gold, then in JetBrains Mono, then bold and leaning:

<p><img src="../../../images/css/reference/text-fonts-and-effects/colour-and-font.webp" alt="Four slate cards with the word Wolves: in white, in gold, in a font where every letter is the same width, and bold and leaning" width="812"></p>

---

### color

Sets the text's colour.

*Wolves* in three colours:

<p><img src="../../../images/css/reference/text-fonts-and-effects/color.webp" alt="Three slate cards with the word Wolves in white, gold and orange-red" width="608"></p>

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

### font-size

Sets how big the letters are.

*Wolves* at four sizes, on the bigger card:

<p><img src="../../../images/css/reference/text-fonts-and-effects/font-size.webp" alt="Four slate cards with the word Wolves, from small to very big, where it nearly fills the card" width="880"></p>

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
- **`em` in other properties is a share of this size:** `1em` is the whole `font-size`, and `0.1em` is a tenth of it.
  For example, on `20px` text, `text-stroke-width: 0.1em` is `2px`.

**Default:** `20px`, from the built-in styles. Without them, it's `16px` · **Inherited:** yes, but the built-in styles
set it on every element · **Animates:** yes

**Used in:** [Choose colours and sizes](../introduction/04-choose-colours-and-sizes.md) · [Use inheritance to pass
styles from a container to its contents](../core/05-pass-styles-down-with-inheritance.md)

---

### font-family

Chooses the font family that draws the text.

*Wolves* at `96px` in the three families that come with CrystalGUI, big enough to compare their letters:

<p><img src="../../../images/css/reference/text-fonts-and-effects/font-family.webp" alt="Three slate cards with the word Wolves: in IBM Plex Sans, in JetBrains Mono, where every letter is the same width, and in Minecraft's blocky font" width="880"></p>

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

**Where the bold and italic members come from** depends on how you name the font, in the values below:

- **A family's name**, such as `"IBM Plex Sans"`, uses the family's own members: its bold, its italic and any others
  it has. That's true of the families that come with CrystalGUI, the ones a stylesheet declares with
  [@font-face](#font-face), and the ones installed on the player's computer. **A general name**, such as `monospace`,
  does the same with the computer's font of that kind.
- **A font file** is one member. If it's a *variable* font, which holds a range of weights in one file, it draws each
  of those weights itself. Anything else it doesn't have, CrystalGUI makes from its letters: bold by thickening them,
  and italic by slanting them. [@font-face](#font-face) shows the two side by side.

```css
.title {
    font-family: "JetBrains Mono", monospace;
}
```

This draws *Feed the wolves* in JetBrains Mono, a family that comes with CrystalGUI. If it can't be loaded, it uses the
computer's own monospace family, where every letter is the same width. CrystalGUI declares its families from their
files with [@font-face](#font-face), in its own stylesheet
[fonts.css](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/fonts.css).

**Values**

Write one or more, **with commas between them**. CrystalGUI uses the first one it can load, and the others give it any
letters that one doesn't have. Each one is one of these:

| Kind | What it chooses | Try |
|---|---|---|
| **A family's name** | a family that comes with CrystalGUI, listed below, or one a stylesheet declares with [@font-face](#font-face). Put it in quotes if it has a space | `font-family: "JetBrains Mono"` |
| **An installed font's name** | a font family installed on the player's computer, by its name. Its other members are used too, so `"Segoe UI"` with `font-weight: 300` draws Segoe UI Light | `font-family: "Cascadia Code"` |
| **A font file** | a `.ttf` or `.otf` file in a mod's `assets/<mod id>/ui/fonts/` folder. Write the mod's id, a colon, then the file's name, in quotes: `"mymod:Title.ttf"` is `assets/mymod/ui/fonts/Title.ttf`. A file in a folder inside `ui/fonts/` works too: `"mymod:brand/Title.ttf"` | `font-family: "wolfquest:wolf.ttf"` |
| **A general name** | whichever font the player's computer uses for that kind of text, listed below: `serif`, `sans-serif`, `monospace`, `cursive`, `fantasy`, `system-ui`, `ui-serif`, `ui-sans-serif`, `ui-monospace`, `ui-rounded`, `emoji` or `math` | `font-family: serif` |

**These families come with CrystalGUI:**

| Family | Write | Its members |
|---|---|---|
| IBM Plex Sans, the font every element starts with | `"IBM Plex Sans"` | every weight from `100` to `700`, upright and italic |
| JetBrains Mono, the code editor's font | `"JetBrains Mono"` | every weight from `100` to `800`, upright and italic |
| Minecraft's font, which the optional stylesheet `crystalgui:ore` uses | `"Minecraft"` | a regular and a bold. Its italic is its upright letters slanted, as Minecraft slants them |
| Twemoji, Twitter's emoji, which Discord shows too. Every element's emoji are drawn in it | `"Twemoji"` | one, in its own colours |

Each family's files can also be named by their paths, such as `"crystalgui:IBMPlexSans.ttf"`. But a path is one file,
so its italic is the upright letters slanted. Write the family's name.

To give your own font files a family name, declare them with [@font-face](#font-face).
[Use your own font](../styling/use-your-own-font.md) shows how to add a font file to your mod.

**Fonts on the player's computer.** Every computer comes with fonts, such as Arial and Segoe UI on Windows or Helvetica
on a Mac, and players can install more. These are the computer's **installed fonts**, and `font-family` can name any of
them. CrystalGUI finds them in the computer's usual font folders:

| Computer | Its font folders |
|---|---|
| Windows | `C:\Windows\Fonts`, and `%LOCALAPPDATA%\Microsoft\Windows\Fonts` for the fonts a player installed only for themselves |
| macOS | `/System/Library/Fonts`, `/Library/Fonts` and `~/Library/Fonts` |
| Linux | `~/.local/share/fonts`, `~/.fonts`, `/usr/local/share/fonts` and `/usr/share/fonts` |

- **Write the family's name as the computer lists it,** such as `"Segoe UI"`. Capital letters don't matter, and neither
  does the language the name is in. Meiryo, a Japanese font, is also called メイリオ, so `"メイリオ"` chooses it, as
  `"Meiryo"` does.
- **All of its members are used,** so `font-weight` and `font-style` choose among them, as they do in CrystalGUI's own
  families. An installed variable font draws every weight it holds.
- **A font the computer doesn't have is skipped,** with no warning, and CrystalGUI tries the next one. Players'
  computers have different fonts, so end the list with a general name, such as `"Cascadia Code", monospace`: every
  player then gets a font of the same kind.
- **Emoji are drawn in their own colours** from a font that builds each one from coloured shapes, as Segoe UI Emoji
  and Twemoji do, so `color` doesn't change them. A font whose emoji are only pictures, such as Apple Color Emoji,
  can't be used.
- **Twemoji is the default emoji font.** It comes with CrystalGUI, and every emoji in an element's text is drawn in it:
  one written in your Java string, such as `"Well done 😂"` or its code point `Character.toString(0x1F602)`, and one a
  player types or pastes. In a text box, a player can also type an emoji by its Discord name, such as `:sob:` for 😭, and
  the box offers the names that match as they type. You don't need to add Twemoji to `font-family`. To draw emoji in
  another font, name it in `font-family`, such as `emoji`. Twemoji then draws only the emoji that font doesn't have.

**What the general names choose.** A general name is the computer's own font for one kind of text. CrystalGUI uses the
first font in its row that the computer has:

| General name | On Windows | On macOS | On Linux |
|---|---|---|---|
| `serif`: letters with small strokes at the ends of their lines | Times New Roman | Times, Times New Roman | DejaVu Serif, Noto Serif, Liberation Serif, FreeSerif |
| `sans-serif`: letters without those strokes | Arial | Helvetica, Helvetica Neue, Arial | DejaVu Sans, Noto Sans, Liberation Sans, FreeSans |
| `monospace`: every letter the same width | Consolas, Courier New | Menlo, Monaco, Courier New, Courier | DejaVu Sans Mono, Noto Sans Mono, Liberation Mono, FreeMono |
| `cursive`: letters like handwriting | Comic Sans MS | Apple Chancery, Snell Roundhand | as `sans-serif` |
| `fantasy`: decorative letters | Impact | Papyrus | as `sans-serif` |
| `system-ui`: the font of the computer's own menus and buttons | Segoe UI | System Font (San Francisco), SF Pro, Helvetica Neue, Helvetica | Cantarell, Ubuntu, Noto Sans, DejaVu Sans |
| `ui-serif`: the serif font the computer's own programs use | Cambria, Times New Roman | New York, Times | DejaVu Serif, Noto Serif |
| `ui-sans-serif`: the sans-serif font the computer's own programs use | Segoe UI | System Font (San Francisco), SF Pro, Helvetica Neue | Cantarell, Ubuntu, Noto Sans, DejaVu Sans |
| `ui-monospace`: the monospace font the computer's own programs use | Cascadia Mono, Consolas | SF Mono, Menlo | DejaVu Sans Mono, Noto Sans Mono, Ubuntu Mono |
| `ui-rounded`: letters with rounded ends | Segoe UI | SF Pro Rounded, Arial Rounded MT Bold | as `sans-serif` |
| `emoji`: small pictures, such as faces and animals | Segoe UI Emoji, Segoe UI Symbol | Apple Symbols | Noto Emoji, Symbola |
| `math`: mathematical symbols | Cambria Math | STIX Two Math, STIXGeneral | Noto Sans Math, STIX Two Math |

If a computer has none of a row's fonts, the name uses `sans-serif`'s. If it has none of those either, it uses any
installed font that can draw the letter *a*.

*Wolves* in the general names from `serif` to `ui-rounded`, on Windows, where they're Times New Roman, Arial, Consolas,
Comic Sans MS, Impact, Segoe UI, Cambria, Segoe UI, Cascadia Mono and Segoe UI. `system-ui`, `ui-sans-serif` and
`ui-rounded` look the same here, because all three choose Segoe UI on Windows, as the table shows. A player on a Mac or
on Linux sees the fonts in that computer's column:

<p><img src="../../../images/css/reference/text-fonts-and-effects/general-names.webp" alt="Ten slate cards with the word Wolves, on Windows: in Times New Roman, with small strokes at the ends of its lines; in Arial, without them; in Consolas, every letter the same width; in Comic Sans MS, like handwriting; in Impact, tall and heavy; in Segoe UI, the font of Windows' own menus; in Cambria, another font with small strokes; in Segoe UI again; in Cascadia Mono, every letter the same width; and in Segoe UI a third time" width="880"></p>

Five emoji: crying loudly, laughing with tears, a victory hand, a broken heart and a pregnant man. First in Twemoji,
then in `emoji`, which is Segoe UI Emoji on Windows. Each font draws its own colours. The Segoe UI Emoji on the
computer that took this picture has no pregnant man, so that one comes from Twemoji:

<p><img src="../../../images/css/reference/text-fonts-and-effects/emoji.webp" alt="Two slate cards with five emoji, a face crying loudly, a face laughing with tears, a victory hand, a broken heart and a pregnant man: in Twemoji's flat colours, touching each other, and in Windows' Segoe UI Emoji with its black outlines and gaps between them, its pregnant man in Twemoji's colours" width="880"></p>

`math` is the computer's font for mathematical symbols, Cambria Math on Windows, which has 4,650 characters in all.
Here are eighteen common ones: an integral, a sum and a product, a square root, infinity, *approximately equal*, *not
equal*, *less or equal* and *greater or equal*; then plus or minus, times, divided by, a partial derivative, nabla, pi,
*is in*, *for all* and *there is*:

<p><img src="../../../images/css/reference/text-fonts-and-effects/math.webp" alt="A wide slate card with eighteen mathematical symbols in Cambria Math, in one row: integral, sum, product, square root, infinity, approximately equal, not equal, less or equal, greater or equal, plus or minus, times, divided by, partial derivative, nabla, pi, element of, for all and there exists" width="880"></p>

**How it combines:** CrystalGUI tries each font from left to right, and uses the first one it can load for the text.

- **If a letter isn't in that font,** it uses the next font in the list that has it. If none of them have it, such as
  Japanese letters in a font for English, it uses an installed font made for that kind of writing. An emoji none of
  them have comes from Twemoji, so it's in colour on every player's computer.
- **Chinese characters are drawn the way the text's language writes them,** because Japanese and Korean use them too,
  with slightly different shapes. Next to kana, the letters only Japanese uses, it uses a Japanese font, and next to
  Hangul, the letters only Korean uses, a Korean one. Otherwise it uses the player's language: the one they chose in
  CrystalGUI's settings, or else Minecraft's.
- **If none of the fonts can be loaded,** it uses the computer's own `sans-serif` font.
- **If your font doesn't change,** check the family's name or the path. CrystalGUI writes
  `FontFamilyCache: font asset not found:` and the path in the log when a font file isn't where the path says.
- **There's no `font` shorthand.** Write `font-family`, `font-size`, `font-weight` and `font-style` on their own.

**Default:** `"IBM Plex Sans", "Twemoji", "crystalgui:IBMPlexSans.ttf"` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

### font-weight

Sets how thick the letters are, which is called their **weight**: from very thin, through their usual thickness, to
bold.

*Wolves* at `96px` with the weights `100`, `300`, `400`, `550` and `700`. `400` is the usual thickness, and `700` is
bold:

<p><img src="../../../images/css/reference/text-fonts-and-effects/font-weight.webp" alt="Five slate cards with a big word Wolves, from hairline-thin at 100, through 300 and the usual 400, to thicker at 550 and heavy at 700" width="880"></p>

```css
.title {
    font-weight: bold;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | the letters' usual thickness. It's the same as `400` | `font-weight: normal` |
| `bold` | thicker letters. It's the same as `700` | `font-weight: bold` |
| A number from `1` to `1000` | the weight: a smaller number is thinner, and a bigger one is thicker. It can have a decimal point, such as `550.5` | `font-weight: 300` |

**How it combines:** how a weight looks depends on the font.

- **IBM Plex Sans, the font every element starts with, holds every weight from `100` to `700`** in each of its files,
  upright and italic. A file like that is called a *variable* font. So every number in that range draws its own
  weight. `800` and `900` draw as `700`, its thickest.
- **JetBrains Mono, the code font, is variable too, from `100` to `800`.** `900` draws as `800`.
- **Minecraft has a regular and a bold.** Any weight above `500` draws its bold, and anything else its regular.
- **A font file with one weight**, such as an ordinary font named by its path, draws `600` and up bold by making its
  letters thicker, and anything lower at its usual thickness.
- **At the moment, text boxes and the code editor don't use `font-weight`.**
- **`bolder` and `lighter` don't work.** Write a number, `normal` or `bold`.

**A weight changes smoothly, through every weight in between.** When the pointer reaches this card, the word goes
from `100` to `700` over `1s`, because it has `transition: font-weight 1s`, and back when the pointer leaves:

<p><img src="../../../images/css/reference/text-fonts-and-effects/font-weight-change.webp" alt="A clip of a slate card. The pointer reaches it, and the big word Wolves thickens smoothly from hairline-thin to bold, then thins again when the pointer leaves" width="440"></p>

**Default:** `normal` · **Inherited:** yes · **Animates:** yes

**Used in:** [Choose colours and sizes](../introduction/04-choose-colours-and-sizes.md)

---

### font-style

Makes the letters lean. There are two kinds of leaning letters, and they're made in different ways.

**Italic and oblique.** When you write quickly by hand, your letters lean, and some of them change shape as your pen
runs on to the next one. **Italic** letters copy that: the font's designer draws a second set of letters that lean,
and some of them have different shapes from the upright ones. **Oblique** letters are the ordinary upright letters,
tipped over to the right, as if you pushed the top of a printed word sideways. Every letter keeps its shape.

*fangs* in IBM Plex Sans: upright, `italic`, then `oblique`. Both lean by about the same amount, so look at the
letters' shapes. In `italic`, the *a* is one round bowl, and the *f* reaches below the line. In `oblique`, they're
the upright *a*, with two storeys (a small bowl under a curved top), and the upright *f*, which stops at the line, only
tipped over:

<p><img src="../../../images/css/reference/text-fonts-and-effects/italic-or-oblique.webp" alt="Three slate cards with the word fangs. Upright, the a has two storeys and the f stops at the line. In italic, the a is one round bowl and the f reaches below the line. In oblique, the letters are the upright ones, tipped over to the right" width="880"></p>

**Which to use:** `italic` gives the font's own leaning letters, as a book does for a title. `oblique` keeps the
upright letters, and it can lean them by any angle you choose, so it's the one to use for an exact lean or a lean that
changes smoothly.

`oblique` can take an angle. *Wolves*: upright, `italic`, then `oblique`, `oblique 30deg`, `oblique 60deg` and
`oblique -10deg`. Each one leans the upright letters by its angle, and `oblique` on its own is `14deg`:

<p><img src="../../../images/css/reference/text-fonts-and-effects/font-style.webp" alt="Six slate cards with a big word Wolves: upright; italic, whose letters have their own leaning shapes; oblique, the upright letters leaning a little to the right; oblique 30deg, leaning further; oblique 60deg, leaning so far the letters are long thin diagonals reaching the card's right edge; and oblique -10deg, leaning a little to the left" width="880"></p>

```css
.title {
    font-style: italic;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | upright letters | `font-style: normal` |
| `italic` | the font's italic letters: its second set, drawn to lean, where some letters have other shapes. If the font has none, its upright letters lean `14deg` to the right instead | `font-style: italic` |
| `oblique` | the font's upright letters, leaning `14deg` to the right. Every letter keeps its shape | `font-style: oblique` |
| `oblique` and an angle | the upright letters lean by that angle, from `-90deg` to `90deg`. A positive angle leans right, and a negative one leans left | `font-style: oblique -10deg` |

**An angle** is a number and a unit: `deg` for degrees, or `rad`, `grad` or `turn`. A whole turn is `360deg`, so
`0.05turn` is `18deg`. `0` needs no unit.

**How it combines:** `italic` and `oblique` only look different in a font that has italic letters.

- **IBM Plex Sans and JetBrains Mono have italic letters,** so `italic` and `oblique` look different in both.
- **An oblique angle is always exact.** CrystalGUI leans the upright letters by the angle you write, even in a family
  with italic letters. A web browser draws a family's italic letters for an angle of `14deg` or more instead, so the
  same CSS can lean differently there.
- **Minecraft has no italic letters.** Its `italic` is its upright letters leaned, as Minecraft leans them, so there
  `italic` and `oblique` look the same.
- **A lean doesn't make the text's element any wider,** so at a steep angle the letters reach past its edges. The
  `60deg` word above starts at its card's left edge to stay on the card.
- **An outline and a shadow lean with the letters.**
- **At the moment, text boxes and the code editor don't use `font-style`.**

**An angle changes smoothly.** `normal` counts as `oblique 0deg`, so it can blend into any angle. When the pointer
reaches these cards, the word leans from upright to
`oblique 20deg` on the top card and to `oblique 60deg` on the bottom one, both over `1s`, because they have
`transition: font-style 1s`, and back when the pointer leaves:

<p><img src="../../../images/css/reference/text-fonts-and-effects/font-style-change.webp" alt="A clip of two slate cards, one above the other. The pointer reaches them, and the big word Wolves leans smoothly from upright, a little on the top card and very far on the bottom one, then both straighten again when the pointer leaves" width="440"></p>

A change to or from `italic` doesn't blend: it happens halfway through.

**Default:** `normal` · **Inherited:** yes · **Animates:** yes

**Used in:** [Use inheritance to pass styles from a container to its
contents](../core/05-pass-styles-down-with-inheritance.md)

---

### @font-face

Gives your font files a family name, so [font-family](#font-family) can use them as one family. It's a rule of its own
in the stylesheet, not a property.

**Why it matters:** a font file named by its path is one member of its family. Here *fangs* is italic twice, at `96px`.
On the left, `font-family` names IBM Plex Sans's upright file, so CrystalGUI slants its upright letters, and the *a*
keeps its two storeys. On the right, it names the IBM Plex Sans family, which CrystalGUI declares with
`@font-face` from both its files in [fonts.css](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/fonts.css),
so it draws the italic file's own letters: an *a* that's one round bowl,
and an *f* that reaches below the line:

<p><img src="../../../images/css/reference/text-fonts-and-effects/font-face.webp" alt="Two slate cards with the word fangs in italic. On the left, the upright letters are slanted, so the a has two storeys and the f stops at the line. On the right, IBM Plex Sans Italic's own letters: the a is one round bowl, and the f reaches below the line" width="880"></p>

```css
@font-face {
    font-family: "Quest Sans";
    src: url("crystalgui:IBMPlexSans.ttf");
    font-weight: 100 700;
}

@font-face {
    font-family: "Quest Sans";
    src: url("crystalgui:IBMPlexSans-Italic.ttf");
    font-weight: 100 700;
    font-style: italic;
}

.title {
    font-family: "Quest Sans";
    font-style: italic;
}
```

Each `@font-face` rule adds one file to a family. Both of these are called *Quest Sans*, so they're one family with two
members: IBM Plex Sans's upright file and its italic file. `font-weight: 100 700` says each file draws every weight in
that range itself, and `font-style: italic` says the second file is the italic one. So `.title` draws the italic file's
letters, and upright text in *Quest Sans* draws the first file. These are the same two rules CrystalGUI uses for IBM
Plex Sans in [fonts.css](../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/fonts.css), under another
name. Your own files go in your mod's `assets/<mod id>/ui/fonts/` folder, as in [font-family](#font-family)'s paths.

**What goes in it:** the lines inside `@font-face` look like properties, but they describe the file instead of styling
an element, so they're called **descriptors**.

| Descriptor | What it says | Try |
|---|---|---|
| `font-family` | the family's name, which `font-family` then uses. Every rule with the same name adds a file to the same family. **It has to be there** | `font-family: "Quest Sans"` |
| `src` | where the file is. `url("mymod:File.ttf")` is a file in `assets/mymod/ui/fonts/`, and `local("Family name")` is a family installed on the player's computer. With several, and commas between them, CrystalGUI uses the first one it can load. **It has to be there** | `src: url("wolfquest:QuestSans.ttf"), local("Arial")` |
| `font-weight` | the weights the file draws: one, such as `bold` or `300`, or a range, such as `100 700`, for a variable font. Without it, the file draws `normal` | `font-weight: bold` |
| `font-style` | whether the file's letters are upright or lean: `normal`; `italic` for italic letters, drawn to lean with their own shapes; or `oblique` and an angle, such as `oblique 20deg`, or a range, such as `oblique 10deg 20deg`, for upright letters that the file already leans. Without it, they're `normal` | `font-style: italic` |

- **`src` needs `url()` or `local()`.** A path in quotes on its own skips the whole rule.
- **After `url()`, `format()` can say what kind of file it is,** such as `format("truetype")` or `format("opentype")`.
  If it names a kind CrystalGUI can't read, such as `format("woff2")`, CrystalGUI skips that file and tries the next.

**How it chooses a file:** the family's files are its members, and [font-weight](#font-weight) and
[font-style](#font-style) choose between them, as in a web browser, except for oblique angles.

- **The lean comes first, then the weight.** `italic` takes an italic file, then one declared with
  `font-style: oblique`, then an upright one. An `oblique` angle takes a file declared with `oblique` and that angle,
  or a range that covers it. If there isn't one, it leans an upright file by exactly that angle. It only takes an italic
  file if the family has nothing else.
- **If no file has the weight,** a weight from `400` to `500` looks up to `500` first, then lighter, then heavier. A
  weight below `400` looks lighter first, and one above `500` heavier first. So with files at `300` and `700`,
  `font-weight: 400` draws the `300` one, and `600` draws the `700` one.
- **CrystalGUI only makes what the chosen file can't draw:** bold letters, by thickening them, when you ask for `600`
  or more and the file's heaviest weight is under `600`, and italic letters, by slanting the upright ones, when the
  family has no italic.
- **Write a variable font's range,** such as `font-weight: 100 900`, so every weight in it is real. Without it, the file
  counts as `normal`, and weights from `600` are made by thickening its letters, even though the file could draw them.

**Where it works**

- **A family you declare works in every app and window,** like a font installed on the player's computer, and it wins
  over an installed font with the same name. So give your families names that only your mod uses.
- **Capital letters don't matter** in the family's name: `"quest sans"` is the same family.
- **When a stylesheet is loaded again, its `@font-face` rules replace the old ones,** so changes to them show.
- **If your files don't have a letter,** the next font in `font-family`'s list gives it, as for any font.
- **If a rule has no `font-family`, or no `src` CrystalGUI can load,** it's skipped, and the log says
  `Skipping an @font-face with no` and what's missing, with the stylesheet and line. A rule with a value it doesn't
  take, such as `font-weight: 1200`, is skipped too. A descriptor CrystalGUI doesn't read, such as `unicode-range`, is <!-- wrong -->
  ignored with a warning, and the rest of the rule still works.

**Used in:** no guides at the moment

---

## Lines and wrapping

These choose where the text sits in its element: how tall its lines are, which side it lines up on, whether a long text
goes onto another line or ends with *…*, and where its letters are drawn.

A long quest title in a slate card. The dashed line is the `UIText`'s own edges. With `white-space: normal`, the title
wraps onto two lines. On one line and `120px` wide, it ends with *…*. With `nowrap`, it goes past its `UIText` and the
card:

<p><img src="../../../images/css/reference/text-fonts-and-effects/lines-and-wrapping.webp" alt="Three slate cards with the words Feed the wolves at the frozen lake, and a dashed line around the text's element. In the first, the words wrap onto two lines inside it. In the second, the element is narrow and the words end with three dots. In the third, the words stay on one line and run past the element and the card" width="400"></p>

---

### line-height

Sets how tall each line of text is, compared with the letters' size.

A text box whose `height` is `auto`, with `line-height: normal`, then `2`. With `2`, the box is taller:

<p><img src="../../../images/css/reference/text-fonts-and-effects/line-height.webp" alt="Two dark text boxes with the words Feed the wolves. The second box is taller" width="608"></p>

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

The title in a `UIText` as wide as the card, shown by the dashed line. The text sits on the left of it, in the centre,
then on the right:

<p><img src="../../../images/css/reference/text-fonts-and-effects/text-align.webp" alt="Three slate cards with the words Feed the wolves inside a dashed line as wide as the card: against its left edge, in the middle, and against its right edge" width="400"></p>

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

- **At the moment, text that wraps onto several lines moves as one block.** Each line starts where the widest line
  starts, so a shorter line isn't centred, or put on the right, on its own. Here's a title that wraps in a card `400px`
  wide, with `center`, then `right`. The two lines move across together, and the short first line always starts where
  the long second one does:

  <p><img src="../../../images/css/reference/text-fonts-and-effects/text-align-wrapped.webp" alt="Two wide slate cards with a two-line title inside a dashed line as wide as the card. With center, both lines sit a little right of the left edge, and with right, they sit further right. In both, the short first line starts right above the start of the long second line, instead of being centred or against the right edge on its own" width="460"></p>

- **To move the whole `UIText` instead,** use its container's [align-items](flexbox.md#align-items) or
  [justify-content](flexbox.md#justify-content).
- **At the moment, text boxes and the code editor don't use `text-align`.**

**Default:** `left` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

### white-space

Says whether text can go onto more than one line. *White space* means the spaces between words, and the property
decides whether a line can end at one of them.

With `normal`, the long title wraps onto two lines inside its `UIText`, the dashed line. With `nowrap`, it stays on one
line and goes past the `UIText` and the card:

<p><img src="../../../images/css/reference/text-fonts-and-effects/white-space.webp" alt="Two slate cards with the words Feed the wolves at the frozen lake. In the first, they wrap onto two lines inside the dashed line. In the second, they stay on one line and run past the dashed line and the card's right edge" width="400"></p>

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

The title's `UIText` is `120px` wide, shown by the dashed line. With `clip`, the text goes past it. With `ellipsis`, it
ends with *…* inside it:

<p><img src="../../../images/css/reference/text-fonts-and-effects/text-overflow.webp" alt="Two slate cards with a long title on one line and a narrow dashed line around its element. In the first, the words run past the dashed line. In the second, they read Feed the w and three dots, inside it" width="400"></p>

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

*Wolves* at `96px`. The dashed line is the `UIText`'s edges, which never move. `0 8px` draws the letters lower inside
it, and `8px 0` further right. The last card has Minecraft's font with the `0 2px` that `crystalgui:ore` uses:

<p><img src="../../../images/css/reference/text-fonts-and-effects/text-offset.webp" alt="Four slate cards with a big word Wolves inside a dashed line. In the second, the letters sit lower inside the line. In the third, they're further right, past its edge. In the last, the word is in Minecraft's blocky font" width="880"></p>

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

Four of the looks from the top of the page: neon, a game title, fire, and hollow letters:

<p><img src="../../../images/css/reference/text-fonts-and-effects/effects.webp" alt="Four cards with the word Wolves: white with a blue glow, gold blocky letters with a dark outline and a hard shadow, pale yellow with an orange and red glow above, and a cyan outline with a cyan glow and no fill" width="608"></p>

---

### text-shadow

Adds shadows behind the letters, or inside them.

A sharp shadow, a soft one and a gold glow, then two looks made only with shadows. *Neon* is four glows of different
sizes. *Retro 3D* is four sharp shadows, each `1px` further down and to the right, in a different colour:

<p><img src="../../../images/css/reference/text-fonts-and-effects/text-shadow.webp" alt="Five cards with the word Wolves: with a sharp black shadow down and to the right, with a soft one, with a gold glow all around the letters, white with a blue glow on a dark card, and white with a stack of crimson, orange and gold shadows" width="608"></p>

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

<p><img src="../../../images/css/reference/text-fonts-and-effects/text-shadow-spread-inset.webp" alt="Two slate cards with the word Wolves. In the first, a thick soft black shadow surrounds the letters. In the second, a dark edge runs along the inside of each letter" width="608"></p>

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

No outline, a black one, and a tomato one around hollow letters. Then two looks: *game title* puts a thick dark outline
behind gold letters in Minecraft's font, with a hard shadow. *Hollow* is a cyan outline with a cyan glow, and no fill:

<p><img src="../../../images/css/reference/text-fonts-and-effects/text-stroke.webp" alt="Five cards with the word Wolves: with no outline, with a black outline, as hollow letters with an orange-red outline, as gold blocky letters with a thick dark outline and a hard shadow, and as hollow letters with a cyan outline and glow" width="608"></p>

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
- **Emoji in their own colours get no outline.** Each is made of coloured shapes, and outlining every shape would draw
  lines across the picture. Their [text-shadow](#text-shadow) is drawn as usual.

**Default:** no outline · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

### text-stroke-width

Sets how thick the outline around the letters is.

*Wolves* at `96px`, with a black outline `1px`, `3px`, `6px` and `12px` thick:

<p><img src="../../../images/css/reference/text-fonts-and-effects/text-stroke-width.webp" alt="Four slate cards with a big word Wolves and a black outline that gets thicker from one card to the next, until the last is very heavy" width="880"></p>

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
| A length in `em` | is a share of the text's own `font-size`: `1em` is the whole `font-size`, and `0.1em` is a tenth of it. On `20px` text, `0.1em` is `2px`, and on `40px` text it's `4px` | `text-stroke-width: 0.1em` |
| A percentage | is also a share of the text's `font-size`, not the element's size: `100%` is the whole `font-size`, so `10%` is the same as `0.1em` | `text-stroke-width: 10%` |

**How it combines:** `em` and percentages give text of every size an outline that looks the same. `2px` is thick on
small text and thin on big text.

In this clip, both words grow from `8px` to `96px` at the same time, then shrink back. **On top, with
`text-stroke: 2px black`, the outline stays `2px`,** so it's heavy while the word is small and becomes a thin line as it
grows. Below about `16px`, `2px` is more than the font can carry, so the outline is drawn as thick as it can be there.
**Underneath, with `text-stroke: 0.1em black`, the outline is always a tenth of the text's size,** from under `1px` to
about `10px`, so it grows and shrinks with the word, and the word looks the same at every size:

<p><img src="../../../images/css/reference/text-fonts-and-effects/text-stroke-width-change.webp" alt="A clip of two slate cards, one above the other. In both, the word Wolves grows from tiny to very big, then shrinks back. In the top card, its black outline stays the same thickness, heavy on the small word and a thin line on the big one. In the bottom card, the outline grows and shrinks with the word, so it keeps the same look" width="440"></p>

- **A font can only carry an outline up to about `0.13em`,** which is about `2.3px` on `18px` text and about `12.6px`
  on `96px` text. If you ask for more, CrystalGUI draws the thickest outline it can, and writes a warning in the log.
- **[text-stroke](#text-stroke) sets this too**, so put `text-stroke-width` below it.

**Default:** `0` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

### text-stroke-color

Sets the colour of the outline around the letters.

A `3px` outline in `currentcolor`, which is the letters' own white, so they look bold. Then in black, and in tomato:

<p><img src="../../../images/css/reference/text-fonts-and-effects/text-stroke-color.webp" alt="Three slate cards with the word Wolves. In the first, a white outline makes the letters look very bold. In the second, the outline is black, and in the third, orange-red" width="608"></p>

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

*Wolves* at `96px`, with a `4px` orange-red outline. With `outset`, it's all around the white letters, which look
bigger. With `center`, it covers their edges, so a white line is left down the middle of each stroke. With `inset`, it
fills the letters from their edges inwards, so they stay their usual size and turn orange-red. Only a hairline of white
is left in the middle of the widest strokes, where the outline from each edge doesn't quite meet:

<p><img src="../../../images/css/reference/text-fonts-and-effects/stroke-align.webp" alt="Three slate cards with a big word Wolves and an orange-red outline. In the first, the outline goes around the white letters, which look bigger. In the second, it covers their edges, leaving a white line down the middle of each stroke. In the third, the letters are orange-red at their usual size, with only a hairline of white in the middle of the widest strokes" width="880"></p>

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

<p><img src="../../../images/css/reference/text-fonts-and-effects/paint-order.webp" alt="Three cards. In the first two, a big word Wolves has an orange-red outline: over the edges of the white letters, so a white line is left down the middle of each stroke, then behind them, so the white letters are their full size. The third is gold blocky letters with a thick dark outline behind them" width="880"></p>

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

Gold letters with a `3px` outline that has no colour of its own, so it's the white `color`. Then hollow letters with a
tomato outline, and underlined gold letters, where the line is gold too. *Hollow neon* fills nothing, and gives a cyan
outline a cyan glow:

<p><img src="../../../images/css/reference/text-fonts-and-effects/text-fill-color.webp" alt="Four cards with the word Wolves: gold with a white outline, hollow with an orange-red outline, gold with a gold underline, and hollow with a glowing cyan outline on a dark card" width="608"></p>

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

**How it combines:** `currentcolor` still means `color`, so the outline keeps it.

- **A shadow with no colour of its own uses the fill colour,** not `color`.
- **So do the lines under, over or through the text,** unless [text-decoration-color](#text-decoration-color) gives
  them a colour of their own.

**Default:** `currentcolor` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

## Lines on the text

These draw a line under the text, over it or through it, such as a line through a quest that's finished.

*Wolves* underlined, then with a line through it:

<p><img src="../../../images/css/reference/text-fonts-and-effects/lines-on-the-text.webp" alt="Two slate cards with the word Wolves. In the first, it's underlined. In the second, a line goes through it" width="608"></p>

---

### text-decoration-line

Draws a line under the text, over it, or through it. Lines like these are called **decorations**, which is where this
property's name, and [text-decoration-color](#text-decoration-color)'s, come from.

`underline`, `overline`, `line-through`, and all three together:

<p><img src="../../../images/css/reference/text-fonts-and-effects/text-decoration-line.webp" alt="Four slate cards with the word Wolves: with a line under it, a line over it, a line through it, and all three lines at once" width="608"></p>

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

An underline in the text's own white, then in orange-red:

<p><img src="../../../images/css/reference/text-fonts-and-effects/text-decoration-color.webp" alt="Two slate cards with the word Wolves underlined. The first line is white, like the word. The second is orange-red" width="608"></p>

```css
.title {
    text-decoration-line: underline;
    text-decoration-color: tomato;
}
```

The letters keep their own colour, and the line under them is orange-red.

**Values**

| Value | What it does | Try |
|---|---|---|
| A colour | colours the lines | `text-decoration-color: #d9a93f` |
| `currentcolor` | uses the colour the letters are filled with: their `color`, or their [text-fill-color](#text-fill-color) if they have one | `text-decoration-color: currentcolor` |

**How it combines:** a colour on its own draws nothing. Set `text-decoration-line` too.

- **At the moment, text boxes and the code editor don't use `text-decoration-color`.**

**Default:** `currentcolor` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

## Where players type

These only change text boxes. The **caret** is the thin line that shows where the next letter players type will go, and
the **selection** is the text players have marked, such as by dragging across it.

A text box showing a gold caret after the words, then with all the words selected in see-through gold. A text box shows
one or the other, never both at once:

<p><img src="../../../images/css/reference/text-fonts-and-effects/where-players-type.webp" alt="Two dark text boxes with a blue edge and the words Feed the wolves. In the first, a gold line stands after the words. In the second, the words have a gold background" width="608"></p>

---

### caret-color

Sets the colour of the **caret**, the thin line in a text box that shows where the next letter players type will go.

The caret after *wolves*, in the text's white, then in gold:

<p><img src="../../../images/css/reference/text-fonts-and-effects/caret-color.webp" alt="Two dark text boxes with a blue edge and the words Feed the wolves. A thin line stands after the words: white in the first, gold in the second" width="608"></p>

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

A caret `1px` thick, then `3px` thick:

<p><img src="../../../images/css/reference/text-fonts-and-effects/caret-width.webp" alt="Two dark text boxes with a blue edge and the words Feed the wolves. The line after the words is thin in the first and thicker in the second" width="608"></p>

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

All the words selected, behind the default see-through green, then see-through gold:

<p><img src="../../../images/css/reference/text-fonts-and-effects/selection-color.webp" alt="Two dark text boxes with a blue edge and the words Feed the wolves. Behind the words is a green background in the first, and a gold one in the second" width="608"></p>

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
