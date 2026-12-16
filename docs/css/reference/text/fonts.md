---
title: Text fonts
description: Every value for how big text is, which font draws it, and whether it's bold or leans.
sidebar_position: 1
kind: reference
---

# Text fonts

<!-- remake: python tools/studio/studio.py take css/reference/text/fonts -->

These properties choose how text looks: how big it is, the font that draws it, and whether it's bold or leans. Most
text only needs these, and [color](effects.md#color), which is with the effects.

The word *Wolves* in white, then gold, then in JetBrains Mono, then bold and leaning:

<p><img src="../../../../images/css/reference/text/fonts/colour-and-font.webp" alt="Four slate cards with the word Wolves: in white, in gold, in a font where every letter is the same width, and bold and leaning" width="880"></p>

**They change three kinds of text:**

- **Text you make with `UIText`**, whose CSS type is `text`. Text that's a **part** of another element, such as a
  button's word *Accept*, is a `UIText` too. The button made it, so it gets these properties from the button.
- **The text players type in a text box** (`TextField`, type `textfield`).
- **The text in the code editor** (`TextEditor`, type `texteditor`).

**They're inherited.** So you can put them on a container, and all the text inside it uses them.
[Use inheritance to pass styles from a container to its contents](../../core/05-pass-styles-down-with-inheritance.md)
explains how that works.

**[font-size](#font-size) is different:** CrystalGUI's default CSS rules, called built-in styles, give
every element `font-size: 20px`, so a size on a container doesn't reach the text inside it. Put the size on the text.

**At the moment, text boxes and the code editor don't use all of them.** A *no* in this table means the property
doesn't change that kind of text:

| Properties | `UIText` | Text box | Code editor |
|---|---|---|---|
| [font-family](#font-family), [font-size](#font-size) | yes | yes | yes |
| [font-weight](#font-weight), [font-style](#font-style) | yes | yes | yes |
| [text-transform](#text-transform) | yes | no | no |

<details>
<summary>The rest of the CSS in these pictures</summary>

In these pictures, the card is slate grey, and it's on a dark background. Its text is a `UIText` with the class `title`.
Each label is the CSS that's different in that panel, on the title.

**Every picture shows one word, *Wolves*, big enough to see a small difference.** Their card and title have this CSS
too:

```css
.card {
    width: 330px;
    height: 140px;
    align-items: center;
    justify-content: center;
    background: #475569;
}

.title {
    color: #f8fafc;
    font-size: 80px;
}
```

</details>

**The properties:**

| Property | What it does |
|---|---|
| [font-size](#font-size) | sets how big the letters are |
| [font-family](#font-family) | chooses the font |
| [font-weight](#font-weight) | makes the letters bold |
| [font-style](#font-style) | makes the letters lean |
| [text-transform](#text-transform) | shows the text in capitals or lowercase |
| [text-raster](#text-raster) | chooses how the letters are drawn |
| [@font-face](#font-face) | gives your font files a family name |

- **A font** is a set of letters drawn in one style. The text on this page is in one font, and its code is in another.

For lengths and colours, see [Units](../values/units.md) and [Colours](../values/colours.md).

---

### font-size

Sets how big the letters are.

*Wolves* at four sizes:

<p><img src="../../../../images/css/reference/text/fonts/font-size.webp" alt="Four slate cards with the word Wolves, from small to very big, where it nearly fills the card" width="880"></p>

```css
.title {
    font-size: 28px;
}
```

This makes *Feed the wolves* bigger than the `20px` that every element starts with.

**Values**

| Value | What it does | Try |
|---|---|---|
| a length in `px` | sets the size. `0` needs no unit | `font-size: 16px` |
| `xx-small`, `x-small`, `small`, `medium`, `large`, `x-large`, `xx-large`, `xxx-large` | `9px`, `10px`, `13px`, `16px`, `18px`, `24px`, `32px` and `48px` | `font-size: large` |
| `em` or a percentage | that many times the size around the element: with `20px` around it, `1.5em` and `150%` are `30px` | `font-size: 150%` |
| `larger`, `smaller` | `1.2` times the size around the element, or that much less | `font-size: larger` |

- **Always write `px`.** A number with no unit, such as `font-size: 28` <!-- wrong -->, doesn't work: CrystalGUI skips that line and
  writes a warning in the log.
- **The size around the element** is its container's `font-size`. In every other property, `em` means the element's
  own size.

**How it combines:** **the built-in styles give every element `font-size: 20px`.** So `font-size` on a container
doesn't change the text inside it: that text already has its own size. **Put the size on the text itself**, such as
`.title` here.

- **The parts of an element are the exception.** A button's word *Accept* gets its size from the button, so
  `button { font-size: 16px; }` changes it.
- **`em` in other properties is a share of this size:** `1em` is the whole `font-size`, and `0.1em` is a tenth of it.
  For example, on `20px` text, `stroke-width: 0.1em` is `2px`.

**Default:** `20px`, from the built-in styles. Without them, it's `16px` · **Inherited:** yes, but the built-in styles
set it on every element · **Animates:** yes

**Used in:** [Choose colours and sizes](../../introduction/04-choose-colours-and-sizes.md) · [Use inheritance to pass
styles from a container to its contents](../../core/05-pass-styles-down-with-inheritance.md)

---

<a id="font"></a>

### font

Sets the style, weight, size, line height and family of text in one line, and its small capitals and width too.

```css
.title {
    font: italic bold 24px/1.5 sans-serif;
}
```

That's italic, bold, `24px` text with lines `36px` tall, in the plain sans font.

**Values**

| Value | What it sets | Try |
|---|---|---|
| a size and a family | those two, which always have to be there | `font: 20px sans-serif` |
| a style or a weight in front | [font-style](#font-style) and [font-weight](#font-weight), in either order | `font: bold 20px sans-serif` |
| `small-caps`, or a width such as `condensed`, in front | [font-variant-caps](font-variants.md#font-variant-caps) and [font-width](font-variants.md#font-width) | `font: small-caps 20px sans-serif` |
| `/` and a number after the size | [line-height](lines-and-wrapping.md#line-height) too. `1.5` on `24px` text is `36px` lines | `font: 24px/1.5 sans-serif` |

**How it combines:** what you leave out goes back to `normal`, so `font: 20px sans-serif` un-bolds a bold title. To change
one of them, write that property.

**Default:** each property's own · **Inherited:** yes · **Animates:** as each property does

**Used in:** no guides at the moment

---

### font-family

Chooses the font family that draws the text.

*Wolves* at `80px` in the three families that come with CrystalGUI, big enough to compare their letters:

<p><img src="../../../../images/css/reference/text/fonts/font-family.webp" alt="Three slate cards with the word Wolves: in IBM Plex Sans, in JetBrains Mono, where every letter is the same width, and in Minecraft's blocky font" width="880"></p>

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

**Where the bold and italic members come from:**

- **A family's name**, such as `"IBM Plex Sans"`, uses the family's own members: its bold, its italic and any others
  it has. That's true of the families that come with CrystalGUI, the ones a stylesheet declares with
  [@font-face](#font-face), and the ones installed on the player's computer. **A general name**, such as `monospace`,
  does the same with the computer's font of that kind.
- **Anything a family doesn't have, CrystalGUI makes from its letters:** bold by thickening them, and italic by
  slanting them. A family you declare with only one file has only that member, unless it's a *variable* font, which
  holds a range of weights in one file. [@font-face](#font-face) shows the difference side by side.

```css
.title {
    font-family: "JetBrains Mono", monospace;
}
```

This draws *Feed the wolves* in JetBrains Mono, a family that comes with CrystalGUI. If it can't be loaded, it uses the
computer's own monospace family, where every letter is the same width. CrystalGUI declares its families from their
files with [@font-face](#font-face), in its own stylesheet
[fonts.css](../../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/fonts.css).

**Values**

Write one or more, **with commas between them**. CrystalGUI uses the first one it can load, and the others give it any
letters that one doesn't have. Each one is one of these:

| Kind | What it chooses | Try |
|---|---|---|
| **A family's name** | a family that comes with CrystalGUI, listed below, or one a stylesheet declares with [@font-face](#font-face). Put it in quotes if it has a space | `font-family: "JetBrains Mono"` |
| **An installed font's name** | a font family installed on the player's computer, by its name. Its other members are used too, so `"Segoe UI"` with `font-weight: 300` draws Segoe UI Light | `font-family: "Cascadia Code"` |
| **A general name** | whichever font the player's computer uses for that kind of text, listed below: `serif`, `sans-serif`, `monospace`, `cursive`, `fantasy`, `system-ui`, `ui-serif`, `ui-sans-serif`, `ui-monospace`, `ui-rounded`, `emoji` or `math` | `font-family: serif` |

**These families come with CrystalGUI:**

| Family | Write | Its members |
|---|---|---|
| IBM Plex Sans, the font every element starts with | `"IBM Plex Sans"` | every weight from `100` to `700`, upright and italic |
| JetBrains Mono, the code editor's font | `"JetBrains Mono"` | every weight from `100` to `800`, upright and italic |
| Minecraft's font, which the optional stylesheet `crystalgui:ore` uses | `"Minecraft"` | a regular and a bold. Its italic is its upright letters slanted, as Minecraft slants them |
| Twemoji, Twitter's emoji, which Discord shows too. Every element's emoji are drawn in it | `"Twemoji"` | one, in its own colours |

**Your own font file** needs a family name first, because `font-family` takes names, not files.
[@font-face](#font-face) gives it one, and then you write that name:

```css
@font-face {
    font-family: "Wolf Letters";
    src: url("wolfquest:ui/fonts/wolf.ttf");
}

.title {
    font-family: "Wolf Letters";
}
```

This draws the title in the file `assets/wolfquest/ui/fonts/wolf.ttf`. [url()](../values/url.md) says how to write
where a file is, and [Use your own font](../../styling/use-your-own-font.md) shows how to add a font file to your mod.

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
- **All of its members are used,** so [font-weight](#font-weight) and [font-style](#font-style) choose among them, as they do in CrystalGUI's own
  families. An installed variable font draws every weight it holds.
- **A font the computer doesn't have is skipped,** with no warning, and CrystalGUI tries the next one. Players'
  computers have different fonts, so end the list with a general name, such as `"Cascadia Code", monospace`: every
  player then gets a font of the same kind.
- **Emoji are drawn in their own colours** from a font that builds each one from coloured shapes, as Segoe UI Emoji
  and Twemoji do, so [color](effects.md#color) doesn't change them. A font whose emoji are only pictures, such as Apple Color Emoji,
  can't be used.
- **Twemoji is the default emoji font.** It comes with CrystalGUI, and every emoji in an element's text is drawn in it:
  one written in your Java string, such as `"Well done 😂"` or its code point `Character.toString(0x1F602)`, and one a
  player types or pastes. In a text box, a player can also type an emoji by its Discord name, such as `:sob:` for 😭, and
  the box offers the names that match as they type. You don't need to add Twemoji to `font-family`. To draw emoji in
  another font, name it in `font-family`, such as `emoji`. Twemoji then draws only the emoji that font doesn't have. [Emoji](emoji.md) is the page about them.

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

<p><img src="../../../../images/css/reference/text/fonts/general-names.webp" alt="Ten slate cards with the word Wolves, on Windows: in Times New Roman, with small strokes at the ends of its lines; in Arial, without them; in Consolas, every letter the same width; in Comic Sans MS, like handwriting; in Impact, tall and heavy; in Segoe UI, the font of Windows' own menus; in Cambria, another font with small strokes; in Segoe UI again; in Cascadia Mono, every letter the same width; and in Segoe UI a third time" width="880"></p>

Five emoji: crying loudly, laughing with tears, a victory hand, a broken heart and a pregnant man. First in Twemoji,
then in `emoji`, which is Segoe UI Emoji on Windows. Each font draws its own colours. The Segoe UI Emoji on the
computer that took this picture has no pregnant man, so that one comes from Twemoji:

<p><img src="../../../../images/css/reference/text/fonts/emoji.webp" alt="Two slate cards, one above the other, with five emoji, a face crying loudly, a face laughing with tears, a victory hand, a broken heart and a pregnant man: in Twemoji's flat colours, touching each other, and in Windows' Segoe UI Emoji with its black outlines and gaps between them, its pregnant man in Twemoji's colours" width="650"></p>

`math` is the computer's font for mathematical symbols, Cambria Math on Windows, which has 4,650 characters in all.
Here are eighteen common ones: an integral, a sum and a product, a square root, infinity, *approximately equal*, *not
equal*, *less or equal* and *greater or equal*; then plus or minus, times, divided by, a partial derivative, nabla, pi,
*is in*, *for all* and *there is*:

<p><img src="../../../../images/css/reference/text/fonts/math.webp" alt="A wide slate card with eighteen mathematical symbols in Cambria Math, on two lines: integral, sum, product, square root, infinity, approximately equal, not equal, less or equal, greater or equal, plus or minus, times, divided by, partial derivative, nabla, pi, element of, for all and there exists" width="880"></p>

CSS from the web sometimes names `fangsong`, a kind of Chinese font. It's read as a family name, so it only finds a font that's really called that.

**How it combines:** CrystalGUI tries each font from left to right, and uses the first one it can load for the text.

- **If a letter isn't in that font,** it uses the next font in the list that has it. If none of them have it, such as
  Japanese letters in a font for English, it uses an installed font made for that kind of writing. An emoji none of
  them have comes from Twemoji, so it's in colour on every player's computer.
- **Chinese characters are drawn the way the text's language writes them,** because Japanese and Korean use them too,
  with slightly different shapes. Next to kana, the letters only Japanese uses, it uses a Japanese font, and next to
  Hangul, the letters only Korean uses, a Korean one. Otherwise it uses the player's language: the one they chose in
  CrystalGUI's settings, or else Minecraft's.
- **If none of the fonts can be loaded,** it uses the computer's own `sans-serif` font.
- **If your font doesn't change,** check the family's name, and the address in its `@font-face`. When a font file isn't
  where the address says, CrystalGUI writes `FontFamilyCache: font asset not found:` and the path in the log.
- **A file's path isn't a name.** If you write one, such as `"wolfquest:wolf.ttf"`, it's skipped, and the log says the
  path `is a file, which font-family does not take`.
- **The `font` shorthand sets them together,** such as `font: italic bold 16px/1.5 "Minecraft", sans-serif;`: the style and weight first, then the size, the line height after a `/`, and the families. The size and a family are needed, and anything you leave out goes back to its default value.

**Default:** `"IBM Plex Sans", "Twemoji"` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

### font-weight

Sets how thick the letters are, which is called their **weight**: from very thin, through their usual thickness, to
bold.

*Wolves* at `80px` with the weights `100`, `300`, `400`, `550` and `700`. `400` is the usual thickness, and `700` is
bold:

<p><img src="../../../../images/css/reference/text/fonts/font-weight.webp" alt="Five slate cards with a big word Wolves, from hairline-thin at 100, through 300 and the usual 400, to thicker at 550 and heavy at 700" width="880"></p>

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
| `bolder` | one step thicker than the weight the element inherits: `400` if that's under `350`, `700` if it's under `550`, otherwise `900` | `font-weight: bolder` |
| `lighter` | one step thinner than the inherited weight: `100` if that's under `550`, `400` if it's under `750`, otherwise `700` | `font-weight: lighter` |

**How it combines:** how a weight looks depends on the font.

- **IBM Plex Sans, the font every element starts with, holds every weight from `100` to `700`** in each of its files,
  upright and italic. A file like that is called a *variable* font. So every number in that range draws its own
  weight. `800` and `900` draw as `700`, its thickest.
- **JetBrains Mono, the code font, is variable too, from `100` to `800`.** `900` draws as `800`.
- **Minecraft has a regular and a bold.** Any weight above `500` draws its bold, and anything else its regular.
- **A family with one weight**, such as one you declare from a single ordinary file, draws `600` and up bold by making
  its letters thicker, and anything lower at its usual thickness.
- **At the moment, the code editor doesn't use `font-weight`.**
- **`bolder` and `lighter` follow the container.** Inside a container at `400`, `bolder` draws `700`. If the
  container changes to `800`, the same element draws `900`.

**A weight changes smoothly, through every weight in between.** When the pointer reaches this card, the word goes
from `100` to `700` over `1s`, because it has `transition: font-weight 1s`, and back when the pointer leaves:

<p><img src="../../../../images/css/reference/text/fonts/font-weight-change.webp" alt="A clip of a slate card. The pointer reaches it, and the big word Wolves thickens smoothly from hairline-thin to bold, then thins again when the pointer leaves" width="440"></p>

**Default:** `normal` · **Inherited:** yes · **Animates:** yes

**Used in:** [Choose colours and sizes](../../introduction/04-choose-colours-and-sizes.md)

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

<p><img src="../../../../images/css/reference/text/fonts/italic-or-oblique.webp" alt="Three slate cards with the word fangs. Upright, the a has two storeys and the f stops at the line. In italic, the a is one round bowl and the f reaches below the line. In oblique, the letters are the upright ones, tipped over to the right" width="880"></p>

**Which to use:** `italic` gives the font's own leaning letters, as a book does for a title. `oblique` keeps the
upright letters, and it can lean them by any angle you choose, so it's the one to use for an exact lean or a lean that
changes smoothly.

`oblique` can take an angle. *Wolves*: upright, `italic`, then `oblique`, `oblique 30deg`, `oblique 60deg` and
`oblique -10deg`. Each one leans the upright letters by its angle, and `oblique` on its own is `14deg`:

<p><img src="../../../../images/css/reference/text/fonts/font-style.webp" alt="Six slate cards with a big word Wolves: upright; italic, whose letters have their own leaning shapes; oblique, the upright letters leaning a little to the right; oblique 30deg, leaning further; oblique 60deg, leaning so far the letters are long thin diagonals reaching the card's right edge; and oblique -10deg, leaning a little to the left" width="880"></p>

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
- **At the moment, the code editor doesn't use `font-style`.**

**An angle changes smoothly.** `normal` counts as `oblique 0deg`, so it can blend into any angle. When the pointer
reaches these cards, the word leans from upright to
`oblique 20deg` on the top card and to `oblique 60deg` on the bottom one, both over `1s`, because they have
`transition: font-style 1s`, and back when the pointer leaves:

<p><img src="../../../../images/css/reference/text/fonts/font-style-change.webp" alt="A clip of two slate cards, one above the other. The pointer reaches them, and the big word Wolves leans smoothly from upright, a little on the top card and very far on the bottom one, then both straighten again when the pointer leaves" width="440"></p>

A change to or from `italic` doesn't blend: it happens halfway through.

**Default:** `normal` · **Inherited:** yes · **Animates:** yes

**Used in:** [Use inheritance to pass styles from a container to its
contents](../../core/05-pass-styles-down-with-inheritance.md)

---

### text-transform

Shows a text in capital letters or lowercase, whatever was typed. The text itself doesn't change, so Java still reads
what you gave it.

*feed the Wolves* as it was written, then with `uppercase`, `lowercase` and `capitalize`:

<p><img src="../../../../images/css/reference/text/fonts/text-transform.webp" alt="Four slate cards with the words feed the Wolves: as written; all in capitals; all in lowercase; and with a capital at the start of each word" width="880"></p>

```css
.heading {
    text-transform: uppercase;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | shows the text as it was written | `text-transform: none` |
| `uppercase` | every letter is a capital | `text-transform: uppercase` |
| `lowercase` | every letter is lowercase | `text-transform: lowercase` |
| `capitalize` | each word starts with a capital, and the other letters stay as they were | `text-transform: capitalize` |
| `full-width` | letters, digits, signs and spaces in the wide forms that line up with Chinese and Japanese text, so `A1` becomes `Ａ１` | `text-transform: full-width` |
| `full-size-kana` | small Japanese kana at full size, so `っ` shows as `つ` | `text-transform: full-size-kana` |
| One of the three cases with `full-width`, `full-size-kana` or both | all of them at once | `text-transform: uppercase full-width` |

**How it combines:** one of the first three cases can be written with `full-width`, `full-size-kana` or both. Two cases
can't be written together.

- **At the moment, text boxes and the code editor don't use `text-transform`.**

**Default:** `none` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

### @font-face

Gives your font files a family name, so [font-family](#font-family) can use them as one family. It's a rule of its own
in the stylesheet, not a property.

**Why it matters:** a font file is one member of its family, and it usually holds only that member's letters. IBM Plex
Sans's upright file, `IBMPlexSans.ttf`, has no italic letters in it. They're drawn separately, in a second file,
`IBMPlexSans-Italic.ttf`. So if a family has only the upright file and you ask for italic, there are no italic letters
to draw, and CrystalGUI slants the upright ones instead.

Here *fangs* is italic twice, at `80px`. On the left is *Upright Only*, a family declared from the upright file alone:

```css
@font-face {
    font-family: "Upright Only";
    src: url("crystalgui:ui/fonts/IBMPlexSans.ttf");
}
```

CrystalGUI slants its upright letters, so the *a* keeps its two storeys. On the right is the IBM Plex Sans family, which
CrystalGUI declares from both its files in
[fonts.css](../../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/fonts.css), so it draws the italic file's
own letters: an *a* that's one round bowl, and an *f* that reaches below the line:

<p><img src="../../../../images/css/reference/text/fonts/font-face.webp" alt="Two slate cards with the word fangs in italic. On the left, the upright letters are slanted, so the a has two storeys and the f stops at the line. On the right, IBM Plex Sans Italic's own letters: the a is one round bowl, and the f reaches below the line" width="880"></p>

```css
@font-face {
    font-family: "Quest Sans";
    src: url("crystalgui:ui/fonts/IBMPlexSans.ttf");
    font-weight: 100 700;
}

@font-face {
    font-family: "Quest Sans";
    src: url("crystalgui:ui/fonts/IBMPlexSans-Italic.ttf");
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
Plex Sans in [fonts.css](../../../../core/src/main/resources/assets/crystalgui/ui/styles/ua/fonts.css), under another
name. Your own files can go anywhere in your mod's `assets` folder, and [url()](../values/url.md) says where.

**What goes in it:** the lines inside `@font-face` look like properties, but they describe the file instead of styling
an element, so they're called **descriptors**.

| Descriptor | What it says | Try |
|---|---|---|
| `font-family` | the family's name, which `font-family` then uses. Every rule with the same name adds a file to the same family. **It has to be there** | `font-family: "Quest Sans"` |
| `src` | where the file is. `url("mymod:ui/fonts/File.ttf")` is the file `assets/mymod/ui/fonts/File.ttf`, and `local("Family name")` is a family installed on the player's computer. With several, and commas between them, CrystalGUI uses the first one it can load. **It has to be there** | `src: url("wolfquest:ui/fonts/QuestSans.ttf"), local("Arial")` |
| `font-weight` | the weights the file draws: one, such as `bold` or `300`, or a range, such as `100 700`, for a variable font. Without it, the file draws `normal` | `font-weight: bold` |
| `font-style` | whether the file's letters are upright or lean: `normal`; `italic` for italic letters, drawn to lean with their own shapes; or `oblique` and an angle, such as `oblique 20deg`, or a range, such as `oblique 10deg 20deg`, for upright letters that the file already leans. Without it, they're `normal` | `font-style: italic` |

Most rules need only those four. These are for a file that needs adjusting, or one that comes in pieces or over the
web:

| Descriptor | What it says | Try |
|---|---|---|
| `unicode-range` | the characters this file has. It's loaded once some text needs one of them, so a big Japanese font costs nothing until there's Japanese on screen | `unicode-range: U+3040-30FF` |
| `size-adjust` | how big to draw this file's letters, compared with `font-size`. It's for a font that looks small beside your others: `110%` draws `20px` text at `22px` | `size-adjust: 110%` |
| `ascent-override` | how far the line reaches above the baseline, whatever the file says. `90%` of `20px` text is `18px` | `ascent-override: 90%` |
| `descent-override` | how far the line reaches below the baseline. `25%` of `20px` text is `5px` | `descent-override: 25%` |
| `line-gap-override` | the extra space the font asks for between lines | `line-gap-override: 0%` |
| `font-stretch` | the widths a variable file draws, such as `condensed`, or a range. Text that asks for a width outside them gets the nearest | `font-stretch: 75% 125%` |
| `font-variation-settings` | where a variable file's axes start, until the text's own CSS says otherwise | `font-variation-settings: "wght" 450` |
| `font-feature-settings` | features of the file that start switched on | `font-feature-settings: "ss01" 1` |
| `font-variant` | the same, written with [font-variant](font-variants.md#font-variant)'s words | `font-variant: small-caps` |
| `font-display` | for a file from the web, how long to wait for it. `swap` uses the file whenever it arrives, `block` waits for it first, `fallback` and `optional` give up if it's slow and keep the next font, and `auto` leaves it to CrystalGUI | `font-display: swap` |

- **`src` needs [url()](../values/url.md) or `local()`.** A path in quotes on its own skips the whole rule.
- **After `url()`, `format()` can say what kind of file it is,** such as `format("truetype")` or `format("woff2")`.
  TrueType, OpenType, WOFF and WOFF2 files all work. If it names any other kind, CrystalGUI skips that file and tries
  the next.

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
- **If your files don't have a letter,** the next font in [font-family](#font-family)'s list gives it, as for any font.
- **If a rule has no `font-family`, or no `src` CrystalGUI can load,** it's skipped, and the log says
  `Skipping an @font-face with no` and what's missing, with the stylesheet and line. A rule with a value it doesn't
  take, such as `font-weight: 1200`, is skipped too. <!-- wrong --> A descriptor CrystalGUI doesn't know is ignored with a warning, and
  the rest of the rule still works.

**Used in:** no guides at the moment

---

### text-raster

Chooses how letters are drawn on the screen.

CrystalGUI has two ways to draw a letter:

- **A bitmap** is a small picture of the letter, made at exactly the size it's shown. Small text drawn this way is crisp.
- **A distance field** records how far each point is from the letter's edge, so the letter can be drawn at any size. Text
  drawn this way stays sharp when it grows.

You can usually leave this to CrystalGUI. It uses a bitmap for letters under 33 screen pixels tall, and a distance field
for bigger ones.

**What each one holds.** Here's the letter *W* as CrystalGUI stores it:

<!-- remake: ./gradlew :gl-debug-harness:runHarness --args="--mode=cgui-text-raster" (CgUiTextRasterScene says what to pass) -->
<p><img src="../../../../images/css/reference/text/raster/glyphs.png" alt="The letter W twice, enlarged. As a bitmap it's a small grid of white and grey pixels in the shape of a W. As an MTSDF it's a soft glowing W in red, green, blue and white that fades out around the letter" width="880"></p>

The bitmap is the letter itself, 20 pixels wide at this size, with grey pixels to soften its edges. Each size of text
needs its own. CrystalGUI's distance field is an **MTSDF**, short for *multi-channel true signed distance field*. Its red, green and
blue measure the distance to different edges of the letter, which keeps corners sharp, and its fourth value measures the
plain distance to the outline, which outlines and glows are drawn from. One of these serves every size.

**Up close, the difference is plain.** Here the word stands in a 3D scene, such as a sign in the game's world, and the
camera is right up to it. On the left is a `22px` bitmap seen from very near. Its pixels are all it has, so they just get
bigger. On the right is the same word from its distance field, with clean edges at any distance:

<p><img src="../../../../images/css/reference/text/raster/close-up.png" alt="The letters Wo twice, tilted and seen close up. As a bitmap they're made of big grey and white squares. As a distance field their edges are perfectly clean" width="880"></p>

So set it when text grows, because a stretched bitmap shows its pixels:

```css
.title {
    text-raster: msdf;
}

.title:hover {
    transform: scale(2);
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | picks by the size on the screen | `text-raster: auto` |
| `msdf` | always uses a distance field | `text-raster: msdf` |
| `bitmap` | uses a bitmap at any size, which suits many symbols at one big size, such as an emoji picker | `text-raster: bitmap` |

**How it combines:** an outline, a [bevel](effects-2.md#bevel), a slant that CrystalGUI makes for
[font-style](#font-style), or a turned element needs a distance field, so `bitmap` is ignored there.

**Default:** `auto` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment
