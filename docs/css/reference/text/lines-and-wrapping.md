---
title: Text lines and wrapping
description: Every value for how text lines up and wraps, where its letters are drawn, and the lines drawn on them.
sidebar_position: 2
kind: reference
---

# Text lines and wrapping

<!-- remake: python tools/studio/studio.py take css/reference/text/lines-and-wrapping -->

These properties choose where text sits in its element, how it lines up and wraps, and which lines are drawn on
its letters, such as underlines.

**They change three kinds of text:**

- **Text you make with `UIText`**, whose CSS type is `text`. Text that's a **part** of another element, such as a
  button's word *Accept*, is a `UIText` too. The button made it, so it gets these properties from the button.
- **The text players type in a text box** (`TextField`, type `textfield`).
- **The text in the code editor** (`TextEditor`, type `texteditor`).

**They're inherited, except [text-overflow](#text-overflow) and [line-clamp](#line-clamp).** So you can put the others on a container, and all the text inside it uses them.
[Use inheritance to pass styles from a container to its contents](../../core/05-pass-styles-down-with-inheritance.md)
explains how that works.

**At the moment, text boxes and the code editor don't use all of them.** A *no* in this table means the property
doesn't change that kind of text:

| Properties | `UIText` | Text box | Code editor |
|---|---|---|---|
| [white-space](#white-space), [text-wrap](#text-wrap), [overflow-wrap](#overflow-wrap), [word-break](#word-break), [line-clamp](#line-clamp) | yes | no | no |
| [text-overflow](#text-overflow), [text-decoration-line](#text-decoration-line), [text-decoration-color](#text-decoration-color), [text-decoration-style](#text-decoration-style) | yes | yes | no |
| [line-height](#line-height) | yes | yes | yes |
| [text-align](#text-align), [letter-spacing](#letter-spacing), [word-spacing](#word-spacing), [text-offset](#text-offset) | yes | yes | no |

<details>
<summary>The rest of the CSS in these pictures</summary>

In these pictures, the card is slate grey, and it's on a dark background. Its text is a `UIText` with the class `title`.
Each label is the CSS that's different in that panel, on the title or the text box.

**The pictures of lines on the text, and the ones of `text-offset`, show one word, *Wolves*.** Their card and title have
this CSS too:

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

**The pictures about lines and wrapping show a sentence.** The `UIText`'s own edges are drawn as a thin dashed line, so
you can see where the element ends. They have this CSS instead:

```css
.card {
    width: 300px;
    height: 150px;
    justify-content: center;
    padding: 0 14px;
    background: #475569;
}

.title {
    color: #f8fafc;
    font-size: 28px;
}
```

**The text box pictures have this instead:**

```css
textfield {
    width: 340px;
    height: 56px;
    color: #f8fafc;
    font-size: 30px;
}
```

</details>

**The properties, by what they change:**

| Property | What it does |
|---|---|
| **[Lines and wrapping](#lines-and-wrapping)** | |
| [line-height](#line-height) | sets how tall each line of text is |
| [text-align](#text-align) | puts the text on the left, in the centre or on the right |
| [letter-spacing](#letter-spacing) | moves the letters further apart, or closer together |
| [word-spacing](#word-spacing) | moves the words further apart, or closer together |
| [white-space](#white-space) | says whether the text can go onto more than one line |
| [text-wrap](#text-wrap) | evens out the lines of a heading |
| [overflow-wrap](#overflow-wrap) | says whether a word too long for a line is split |
| [word-break](#word-break) | says whether a line can end in the middle of a word |
| [text-overflow](#text-overflow) | ends text that doesn't fit with *…* |
| [line-clamp](#line-clamp) | shows only so many lines of a long text |
| [text-offset](#text-offset) | moves the letters without moving their element |
| **[Lines on the text](#lines-on-the-text)** | |
| [text-decoration-line](#text-decoration-line) | draws a line under, over or through the text |
| [text-decoration-color](#text-decoration-color) | sets that line's colour |
| [text-decoration-style](#text-decoration-style) | makes that line double, dotted, dashed or wavy |
| [text-decoration-thickness](#text-decoration-thickness) | sets how thick it is |
| [text-underline-offset](#text-underline-offset) | moves an underline away from the letters |

- **`currentcolor`** means the element's own [color](effects.md#color).

For lengths and colours, see [Units](../values/units.md) and [Colours](../values/colours.md).

---

## Lines and wrapping

These choose where the text sits in its element: how tall its lines are, which side it lines up on, whether a long text
goes onto another line or ends with *…*, and where its letters are drawn.

A long quest title in a slate card. The dashed line is the `UIText`'s own edges. With `white-space: normal`, the title
wraps onto two lines. On one line and `120px` wide, it ends with *…*. With `nowrap`, it goes past its `UIText` and the
card:

<p><img src="../../../../images/css/reference/text/lines-and-wrapping/lines-and-wrapping.webp" alt="Three slate cards with the words Feed the wolves at the frozen lake, and a dashed line around the text's element. In the first, the words wrap onto two lines inside it. In the second, the element is narrow and the words end with three dots. In the third, the words stay on one line and run past the element and the card" width="700"></p>

---

### line-height

Sets how tall each line of text is.

The same two-line title at four line heights. The dashed line is the `UIText`'s own edges, which grow with the lines,
and the space is shared above and below each line:

<p><img src="../../../../images/css/reference/text/lines-and-wrapping/line-height.webp" alt="Four slate cards with the same two-line title, with line-height normal, 1, 1.5 and 2. The two lines are closest together at 1 and furthest apart at 2, and the dashed line around the text gets taller with them" width="724"></p>

```css
.story {
    line-height: 1.5;
}
```

This makes each line of the story 1.5 times as tall as its [font-size](fonts.md#font-size), so long text is easier to
read.

**Values**

| Value | What it does | Try |
|---|---|---|
| A number with no unit | multiplies the [font-size](fonts.md#font-size). With `font-size: 20px`, `1.5` makes each line `30px` tall | `line-height: 1.5` |
| A length | makes each line that tall | `line-height: 30px` |
| A percentage, or a number of `em` | the same as the number: `150%` and `1.5em` are `1.5` | `line-height: 150%` |
| `normal` | uses the space the font asks for | `line-height: normal` |

- **Elements inside inherit the number, not the height.** With `font-size: 20px` and `line-height: 30px`, an element
  inside with `font-size: 10px` has lines `15px` tall. On the web, its lines stay `30px` tall.

**How it combines:**

- **In the code editor,** it sets the height of every line. The built-in styles give it `1.4`.
- **In a text box,** it sets how tall the box is when nothing sets its [height](../layout/size.md#height). The built-in styles make every text box
  `32px` tall, so you'll only see a difference if you set its `height` to `auto`. Here it is `auto`, with
  `line-height: normal`, then `2`:

  <p><img src="../../../../images/css/reference/text/lines-and-wrapping/line-height-field.webp" alt="Two dark text boxes with the words Feed the wolves. The second box is taller" width="560"></p>

**Default:** `normal` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

### text-align

Puts the text on the left of its element, in the centre or on the right.

The title in a `UIText` as wide as the card, shown by the dashed line. The text sits on the left of it, in the centre,
then on the right:

<p><img src="../../../../images/css/reference/text/lines-and-wrapping/text-align.webp" alt="Three slate cards with the words Feed the wolves inside a dashed line as wide as the card: against its left edge, in the middle, and against its right edge" width="700"></p>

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
nothing moves.** Give it a [width](../layout/size.md#width), or let its container stretch it. In a column, CrystalGUI's
containers stretch each element to their own width unless [align-items](../layout/flexbox.md#align-items) says otherwise.

- **Each line of a wrapped text is placed on its own,** so a short line is centred, or put on the right, by itself.
  Here's the same title on the left, in the centre and on the right:

  <p><img src="../../../../images/css/reference/text/lines-and-wrapping/text-align-wrapped.webp" alt="Three slate cards with the same title wrapped onto two lines. With left, both lines start at the left edge. With center, each line is centred, so the shorter one starts further in. With right, both lines end at the right edge" width="750"></p>

- **To move the whole `UIText` instead,** use its container's [align-items](../layout/flexbox.md#align-items) or
  [justify-content](../layout/flexbox.md#justify-content).
- **A text box uses it while its text fits.** Longer text starts at the left, so players can read it from the beginning.
- **At the moment, the code editor doesn't use `text-align`.**

**Default:** `left` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

### letter-spacing

Moves a text's letters further apart, or closer together.

*Wolves* with no extra space, with `4px` and `12px` more after each letter, then with `3px` less, so the letters
overlap:

<p><img src="../../../../images/css/reference/text/lines-and-wrapping/letter-spacing.webp" alt="Four slate cards with the word Wolves. The first is ordinary. In the second and third, the letters are further and further apart. In the fourth, they crowd into each other" width="880"></p>

```css
.title {
    letter-spacing: 4px;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | the font's own spacing | `letter-spacing: normal` |
| A length | adds that much space after every letter and space. A negative one brings them closer | `letter-spacing: -1px` |
| A length in `em` | the same, counted in the text's own `font-size`. On `20px` text, `0.1em` is `2px` | `letter-spacing: 0.1em` |
| A percentage | also counted in the text's own `font-size`: `10%` is the same as `0.1em` | `letter-spacing: 10%` |

**How it combines:** it makes the text wider, so a wrapped text may need another line.

- **At the moment, the code editor doesn't use `letter-spacing`.**

**Default:** `normal` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

### word-spacing

Moves a text's words further apart, or closer together. It changes the width of the spaces, and leaves the letters
inside each word as they are.

*Feed the wolves* with no extra space, with `12px` and `30px` more in each space, then with `6px` less, which closes
the gaps:

<p><img src="../../../../images/css/reference/text/lines-and-wrapping/word-spacing.webp" alt="Four slate cards with the words Feed the wolves. The first is ordinary. In the second and third, the gaps between the words are wider and wider. In the fourth, the words run into each other" width="880"></p>

```css
.title {
    word-spacing: 12px;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | the font's own space | `word-spacing: normal` |
| A length | adds that much to every space. A negative one brings the words closer | `word-spacing: -2px` |
| A length in `em` | the same, counted in the text's own `font-size`. On `20px` text, `0.5em` is `10px` | `word-spacing: 0.5em` |

**How it combines:** it adds to [letter-spacing](#letter-spacing), which also changes each space.

- **At the moment, the code editor doesn't use `word-spacing`.**

**Default:** `normal` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

### white-space

Says whether text can go onto more than one line. *White space* means the spaces between words, and the property
decides whether a line can end at one of them.

With `normal`, the long title wraps onto two lines inside its `UIText`, the dashed line. With `nowrap`, it stays on one
line and goes past the `UIText` and the card:

<p><img src="../../../../images/css/reference/text/lines-and-wrapping/white-space.webp" alt="Two slate cards with the words Feed the wolves at the frozen lake. In the first, they wrap onto two lines inside the dashed line. In the second, they stay on one line and run past the dashed line and the card's right edge" width="700"></p>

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
| `pre-wrap` | the same as `normal` here | `white-space: pre-wrap` |
| `pre` | the same as `nowrap` here | `white-space: pre` |

**How it combines:** with `nowrap`, the text past the edge is still drawn, unless a container's
[overflow](../layout/scrolling-and-resizing.md#overflow) cuts it off. To end it with *…* instead, use
[text-overflow](#text-overflow).

- **Your text's spaces and line breaks are always kept as you wrote them,** with every value. A web browser only keeps
  them with `pre` and `pre-wrap`, so those two do nothing extra here.
- **At the moment, `pre-line` doesn't work.**
- **At the moment, text boxes and the code editor don't use `white-space`.** A text box always keeps its text on one
  line.

**Default:** `normal` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

### text-wrap

Says how wrapped text is shared between its lines. With `balance`, the lines come out about the same length, so a
heading doesn't end with one word on its own.

The same heading in a `UIText`, the dashed line. As usual, *night* is left on its own. Balanced, it has company:

<p><img src="../../../../images/css/reference/text/lines-and-wrapping/text-wrap.webp" alt="Two slate cards with the title Feed the wolves at night, centred. As usual, the word night is alone on the second line. Balanced, each line has about half the words" width="700"></p>

```css
.heading {
    text-wrap: balance;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `balance` | makes the lines about the same length | `text-wrap: balance` |
| `wrap` | wraps as usual, and lets text with `white-space: nowrap` wrap again | `text-wrap: wrap` |
| `nowrap` | keeps it on one line, as [white-space](#white-space) does | `text-wrap: nowrap` |
| `auto`, `stable` or `pretty` | wraps as usual | `text-wrap: pretty` |

**How it combines:**

- **The element keeps its size.** Only the places where lines end change.
- **Only text of six lines or fewer is balanced,** as in browsers. Longer text wraps as usual.

**`text-wrap-mode`** is CSS's other name for whether lines wrap: `text-wrap-mode: nowrap` is the same as
`white-space: nowrap`.

**Default:** `wrap` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

### overflow-wrap

Says what happens to a word that's too long to fit on a line by itself, such as a long place name.

The same title in a `UIText`, the dashed line. With `break-word`, the long name is split onto the next line. With
`normal`, it stays whole and goes past the edge:

<p><img src="../../../../images/css/reference/text/lines-and-wrapping/overflow-wrap.webp" alt="Two slate cards with the title Visit Llanfairpwllgwyngyllgogery today. In the first, the long name is split across two lines. In the second, it stays whole and runs past the card's right edge" width="700"></p>

```css
.sign {
    overflow-wrap: normal;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `break-word` | splits a word that doesn't fit on a line by itself | `overflow-wrap: break-word` |
| `anywhere` | the same as `break-word` | `overflow-wrap: anywhere` |
| `normal` | keeps every word whole | `overflow-wrap: normal` |

**How it combines:** the words that fit still wrap as usual.

- **The default is `break-word`. A browser's is `normal`.**
- **`word-wrap` works too,** for CSS copied from a website. It's this property's old name.

**Default:** `break-word` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

### word-break

Says whether a line can end in the middle of a word.

With `normal`, the long name moves to a new line before it's split. With `break-all`, each line is filled to the edge,
and words are cut wherever the line ends:

<p><img src="../../../../images/css/reference/text/lines-and-wrapping/word-break.webp" alt="Two slate cards with the title Visit Llanfairpwllgwyngyllgogery today. With normal, Visit is alone on the first line and the long name starts on the second. With break-all, the long name starts beside Visit and is cut where each line ends" width="700"></p>

Korean, Chinese and Japanese text can wrap between any two characters. `keep-all` keeps their words whole. Here's the
same Korean sentence, *Collect ten mushrooms, then go back to camp*:

<p><img src="../../../../images/css/reference/text/lines-and-wrapping/word-break-keep-all.webp" alt="Two slate cards with a Korean sentence. With normal, a word is split between two lines. With keep-all, the line ends at a space and the word stays whole" width="700"></p>

```css
.chat {
    word-break: break-all;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | ends lines between words, and between Korean, Chinese and Japanese characters | `word-break: normal` |
| `break-all` | ends a line after any character | `word-break: break-all` |
| `keep-all` | ends lines only between words, in every language | `word-break: keep-all` |

**How it combines:** with `keep-all`, a word too long for a line is still split, unless
[overflow-wrap](#overflow-wrap) is `normal`.

**Default:** `normal` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

### text-overflow

Ends text that doesn't fit with *…*.

The title's `UIText` is `120px` wide, shown by the dashed line. With `clip`, the text goes past it. With `ellipsis`, it
ends with *…* inside it:

<p><img src="../../../../images/css/reference/text/lines-and-wrapping/text-overflow.webp" alt="Two slate cards with a long title on one line and a narrow dashed line around its element. In the first, the words run past the dashed line. In the second, they read Feed the w and three dots, inside it" width="700"></p>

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

- **A width** that's narrower than the text. A [width](../layout/size.md#width), a [max-width](../layout/size.md#max-width), or a container that stretches the `UIText` all
  work.
- **`white-space: nowrap`.** Text that can wrap onto another line always fits, so there's nothing to cut off.
- **`text-overflow` on the `UIText`, not on a container.** It isn't inherited, so
  a container's `text-overflow` never reaches the text. [white-space](#white-space) is inherited, so a container's `nowrap` does reach
  it, and the text stays on one line without *…*.

- **A text box shows the `…` only while nobody's typing in it.** While they type, it scrolls instead. It needs no other
  lines, because a text box is always one line. [Text boxes](text-boxes.md#long-words-and-lines-under-them) shows it. The
  code editor doesn't use `text-overflow`.

**Default:** `clip` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

### line-clamp

Shows only so many lines of a long text, and ends the last one with *…*.

The same long title in a `UIText`, the dashed line: with every line, then with one line and with two. The element is
only as tall as the lines it shows:

<p><img src="../../../../images/css/reference/text/lines-and-wrapping/line-clamp.webp" alt="Three slate cards with a long title. In the first, it wraps onto three lines. In the second, one line shows, ending with three dots. In the third, two lines show, the second ending with three dots" width="700"></p>

```css
.story {
    line-clamp: 2;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | shows every line | `line-clamp: none` |
| A whole number, from `1` | shows that many lines at most. A shorter text shows all of its own | `line-clamp: 2` |

**How it combines:** the text has to be able to wrap, so it needs [white-space](#white-space) at `normal`. To cut off one
line that doesn't wrap, use [text-overflow](#text-overflow).

- **Put it on the `UIText`,** not on a container: it isn't inherited.
- **`-webkit-line-clamp` works too,** for CSS copied from a website. Unlike a browser, CrystalGUI needs no other
  property with it.
- **At the moment, text boxes and the code editor don't use `line-clamp`.**

**Default:** `none` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

### text-offset

Moves the letters without moving their element.

*Wolves* at `80px`. The dashed line is the `UIText`'s edges, which never move. `0 8px` draws the letters lower inside
it, `8px 0` further right, and `0 -8px` higher. The last two cards are Minecraft's font, whose letters sit high in their
line: first as it is, then with the `0 2px` that `crystalgui:ore` uses to centre them:

<p><img src="../../../../images/css/reference/text/lines-and-wrapping/text-offset.webp" alt="Six slate cards with a big word Wolves inside a dashed line. In the second, the letters sit lower inside the line; in the third, further right, past its edge; in the fourth, higher. The fifth and sixth are in Minecraft's blocky font, high in the line and then centred" width="880"></p>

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
high or too low in their line. [padding](../layout/spacing.md#padding) would move the element's contents, but the font's letters would still sit
unevenly. The optional stylesheet `crystalgui:ore` writes `text-offset: 0 2px` for Minecraft's font, whose letters sit
too high.

- **`text-offset` is a [shorthand](../shorthands.md).** It sets `text-offset-x` and `text-offset-y`, which you can't write
  on their own.
- **The letters' shadow, outline and lines move with them.**
- **At the moment, the code editor doesn't use `text-offset`.**

**Default:** `0 0` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

## Lines on the text

These draw a line under the text, over it or through it, such as a line through a quest that's finished.

*Wolves* underlined, then with a line through it:

<p><img src="../../../../images/css/reference/text/lines-and-wrapping/lines-on-the-text.webp" alt="Two slate cards with the word Wolves. In the first, it's underlined. In the second, a line goes through it" width="880"></p>

---

### text-decoration-line

Draws a line under the text, over it, or through it. Lines like these are called **decorations**, which is where this
property's name, and [text-decoration-color](#text-decoration-color)'s, come from.

`underline`, `overline`, `line-through`, and all three together:

<p><img src="../../../../images/css/reference/text/lines-and-wrapping/text-decoration-line.webp" alt="Four slate cards with the word Wolves: with a line under it, a line over it, a line through it, and all three lines at once" width="880"></p>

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

**How it combines:** each line is solid. [text-decoration-color](#text-decoration-color) chooses its colour, and
[text-decoration-thickness](#text-decoration-thickness) how thick it is.

- **The `text-decoration` shorthand sets the lines, their colour and their thickness,** such as `text-decoration: underline gold 3px;`. Without a colour, the lines use the text's. Without a thickness, they're as thick as the font says.
- **A text box draws its own lines,** not ones set on its container. The code editor doesn't draw any.

**Default:** `none` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

### text-decoration-color

Sets the colour of the lines that [text-decoration-line](#text-decoration-line) draws.

An underline in the text's own white, then in orange-red:

<p><img src="../../../../images/css/reference/text/lines-and-wrapping/text-decoration-color.webp" alt="Two slate cards with the word Wolves underlined. The first line is white, like the word. The second is orange-red" width="880"></p>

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
| `currentcolor` | uses the colour the letters are filled with: their [color](effects.md#color), or their [fill-color](effects.md#fill-color) if they have one | `text-decoration-color: currentcolor` |

**How it combines:** a colour on its own draws nothing. Set [text-decoration-line](#text-decoration-line) too.

- **At the moment, the code editor doesn't use `text-decoration-color`.**

**Default:** `currentcolor` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

### text-decoration-style

Says how the lines that [text-decoration-line](#text-decoration-line) draws look, such as a wavy underline under a
misspelled word.

The same underline, `6px` thick, in each style:

<p><img src="../../../../images/css/reference/text/lines-and-wrapping/text-decoration-style.webp" alt="Five slate cards with the word Wolves underlined: with one line, two lines, a row of square dots, a row of dashes, and a wave" width="880"></p>

```css
.misspelled {
    text-decoration-line: underline;
    text-decoration-style: wavy;
    text-decoration-color: tomato;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `solid` | draws one unbroken line | `text-decoration-style: solid` |
| `double` | draws two lines, with a gap as thick as one of them | `text-decoration-style: double` |
| `dotted` | draws square dots | `text-decoration-style: dotted` |
| `dashed` | draws short lines | `text-decoration-style: dashed` |
| `wavy` | draws a wave | `text-decoration-style: wavy` |

**How it combines:** a style on its own draws nothing. The dots, dashes and waves grow with
[text-decoration-thickness](#text-decoration-thickness). The `text-decoration` shorthand takes the style too, as in
`text-decoration: underline wavy tomato`.

**Default:** `solid` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

### text-decoration-thickness

Sets how thick the lines that [text-decoration-line](#text-decoration-line) draws are.

An underline as thick as the font says, then `10px`, then `18px`:

<p><img src="../../../../images/css/reference/text/lines-and-wrapping/text-decoration-thickness.webp" alt="Three slate cards with the word Wolves underlined, with a thin line, a thicker one and a very thick one" width="880"></p>

```css
.title {
    text-decoration-line: underline;
    text-decoration-thickness: 10px;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | as thick as the font says | `text-decoration-thickness: auto` |
| `from-font` | the same as `auto` | `text-decoration-thickness: from-font` |
| A length | that thick | `text-decoration-thickness: 0.2em` |

**How it combines:** it changes overlines and line-throughs too.

**Default:** `auto` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

### text-underline-offset

Chooses how far below the letters an underline is. It's measured from the **baseline**, the line that letters such as
*a* and *x* sit on, down to the top of the underline.

The font's own place, then `0px`, then `22px`:

<p><img src="../../../../images/css/reference/text/lines-and-wrapping/text-underline-offset.webp" alt="Three slate cards with the word Wolves underlined. The first line is a little below the letters, the second touches their bottoms, and the third is well below them" width="880"></p>

```css
.title {
    text-decoration-line: underline;
    text-underline-offset: 22px;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | where the font puts its underline | `text-underline-offset: auto` |
| A length | that far below the baseline. A negative one moves it up into the letters | `text-underline-offset: 0.3em` |

**How it combines:** it only moves underlines.

**Default:** `auto` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment
