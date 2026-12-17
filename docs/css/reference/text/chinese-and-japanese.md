---
title: Chinese and Japanese text
description: Every value for where Chinese and Japanese lines end, the room round their characters and punctuation, and the marks that stress them.
sidebar_position: 6
kind: reference
---

# Chinese and Japanese text

<!-- remake: python tools/studio/studio.py take css/reference/text/chinese-and-japanese -->

Chinese and Japanese are written without spaces between words. Their characters are all about as wide as each other,
their punctuation takes a whole character's width, and they stress words with a dot beside each character instead of
italics. These properties set text up that way.

A Japanese word with a small teardrop over each character, called a sesame mark, and two Japanese characters with a
little room between them and the letters *abc*:

<p><img src="../../../../images/css/reference/text/chinese-and-japanese/chinese-and-japanese.webp" alt="Two slate cards of Japanese text. The first has a small sesame-shaped mark over every character. The second has the letters abc between two Japanese characters, with a small gap on each side" width="700"></p>

**They change text you make with `UIText`,** whose CSS type is `text`. At the moment, text boxes and the code editor
don't use them. All of them are inherited, so you can put them on a container.

**CrystalGUI draws these characters with a font on the player's computer** if your [font-family](fonts.md#font-family)
has none.

[hanging-punctuation](#hanging-punctuation) and [text-emphasis](#text-emphasis) work on text in any language.

<details>
<summary>The rest of the CSS in these pictures</summary>

In these pictures, the card is slate grey, and it's on a dark background. Its text is a `UIText` with the class `title`.
Each label is the CSS that's different in that panel. The `UIText`'s own edges are drawn as a thin dashed line. The pictures of marks are different, and their CSS is under [text-emphasis](#text-emphasis).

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
    font-size: 32px;
}
```

</details>

| Property | What it does |
|---|---|
| [line-break](#line-break) | says which characters can start a line |
| [text-autospace](#text-autospace) | adds a little room between Japanese or Chinese and other letters |
| [text-spacing-trim](#text-spacing-trim) | closes the gap between two punctuation marks |
| [hanging-punctuation](#hanging-punctuation) | lets punctuation sit outside the text's edges |
| [text-emphasis](#text-emphasis) | puts a mark by every character |
| [text-emphasis-style](#text-emphasis-style) | chooses the mark |
| [text-emphasis-color](#text-emphasis-color) | sets the marks' colour |
| [text-emphasis-position](#text-emphasis-position) | puts them over or under |

---

### line-break

Says which characters are allowed to start a line. A line of Japanese can end after almost any character, but some
characters belong with the one before them, such as the small っ, which doubles the sound that follows it.

Six characters in a narrow space, every other one a small っ. With `strict`, each stays with the character before it.
With `normal`, it can start a line:

<p><img src="../../../../images/css/reference/text/chinese-and-japanese/line-break.webp" alt="Two slate cards with a short row of Japanese characters in a narrow space. In the first, every line holds a large character and the small one after it. In the second, the small characters start lines of their own" width="700"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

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
    font-size: 32px;
}
```

</details>

```css
.title {
    line-break: strict;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` or `strict` | keeps small characters such as っ, and the long-sound mark ー, with the character before | `line-break: strict` |
| `normal` | lets those start a line | `line-break: normal` |
| `loose` | also lets 々, which repeats the character before it, and the dot ・ start a line, for narrow columns | `line-break: loose` |
| `anywhere` | lets any line end after any character, in every language | `line-break: anywhere` |

**How it combines:** with `keep-all` or `break-all` in [word-break](lines-and-wrapping.md#word-break), only `anywhere`
changes anything.

**Default:** `auto` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

### text-autospace

Adds a little room between a Japanese or Chinese character and a letter or number beside it from another way of
writing, such as an English word, so the two don't crowd each other.

The same line with no room added, then with `normal`:

<p><img src="../../../../images/css/reference/text/chinese-and-japanese/text-autospace.webp" alt="Two slate cards with Japanese text around the letters abc and the number 12. In the first, they touch the Japanese characters. In the second, there's a small gap on each side" width="700"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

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
    font-size: 32px;
}
```

</details>

```css
.title {
    text-autospace: normal;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `no-autospace` | adds nothing | `text-autospace: no-autospace` |
| `normal` or `auto` | adds an eighth of the [font-size](fonts.md#font-size) beside letters and numbers. On `32px` text, that's `4px` | `text-autospace: normal` |
| `ideograph-alpha` | only beside letters | `text-autospace: ideograph-alpha` |
| `ideograph-numeric` | only beside numbers | `text-autospace: ideograph-numeric` |

**How it combines:** it adds to [letter-spacing](lines-and-wrapping.md#letter-spacing). A space you typed stays as it
is.

**Default:** `no-autospace` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

### text-spacing-trim

Closes the gap between punctuation marks. A Japanese bracket or full stop is as wide as a whole character, with half of
it blank, so two side by side leave a hole.

Two brackets and a full stop, with all their blanks, then trimmed as usual:

<p><img src="../../../../images/css/reference/text/chinese-and-japanese/text-spacing-trim.webp" alt="Two slate cards with Japanese words in corner brackets. In the first, there are wide gaps where one bracket meets another. In the second, the marks sit close together" width="700"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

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
    font-size: 32px;
}
```

</details>

```css
.title {
    text-spacing-trim: space-all;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | halves the blank where two marks meet | `text-spacing-trim: normal` |
| `space-all` | keeps every blank | `text-spacing-trim: space-all` |
| `trim-start` | like `normal`, and also takes the blank off an opening bracket that starts a line | `text-spacing-trim: trim-start` |
| `space-first` | like `trim-start`, but not on a paragraph's first line | `text-spacing-trim: space-first` |

**How it combines:** it only changes marks drawn a whole character wide, so a font with narrow brackets shows no
difference.

**Default:** `normal` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

### hanging-punctuation

Lets a punctuation mark sit just outside the text's edge, so the letters line up and the mark doesn't dent the side.
Printers do this with quotation marks.

A quotation as usual, then with its quotation marks hanging outside the dashed line:

<p><img src="../../../../images/css/reference/text/chinese-and-japanese/hanging-punctuation.webp" alt="Two slate cards with a two-line quotation. In the first, the opening quotation mark pushes the first letter in. In the second, the mark sits left of the dashed line and the letters of both lines start in the same place" width="700"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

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
    font-size: 32px;
}
```

</details>

```css
.quote {
    hanging-punctuation: first last;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | every mark stays inside | `hanging-punctuation: none` |
| `first` | an opening bracket or quotation mark that starts the text hangs | `hanging-punctuation: first` |
| `last` | a closing one that ends it hangs | `hanging-punctuation: last` |
| `force-end` | a full stop or comma that ends any line hangs | `hanging-punctuation: force-end` |
| `allow-end` | a full stop or comma hangs only if it wouldn't fit, instead of moving to the next line | `hanging-punctuation: allow-end` |

**You can combine them,** such as `first allow-end last`. Choose only one of `force-end` and `allow-end`.

**How it combines:** a hanging mark is drawn outside the `UIText`, so a container that
[clips](../layout/scrolling/scrolling.md#overflow) with no [padding](../layout/basics/spacing.md#padding) cuts it off.

**Default:** `none` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

### text-emphasis

Puts a small mark beside every character, which is how Japanese and Chinese stress a word. It's a
[shorthand](../shorthands.md) for [text-emphasis-style](#text-emphasis-style) and
[text-emphasis-color](#text-emphasis-color).

*Wolves* with solid dots, with gold sesame marks, with open triangles in orange-red, and with a star of your own:

<p><img src="../../../../images/css/reference/text/chinese-and-japanese/text-emphasis.webp" alt="Four slate cards with the word Wolves and a mark over every letter: white dots, gold teardrop marks, outlined red triangles, and white stars" width="700"></p>

<details>
<summary>The rest of the CSS in the pictures of marks</summary>

In this picture, the other pictures of marks and the one at the top of the page, the `UIText` has no dashed line and is in the middle of its card:

```css
.card {
    width: 300px;
    height: 150px;
    justify-content: center;
    align-items: center;
    background: #475569;
}

.title {
    color: #f8fafc;
    font-size: 72px;
}
```

</details>

```css
.warning {
    text-emphasis: filled sesame gold;
}
```

**Values**

Write a style, a colour, or both, in either order.

| Value | What it does | Try |
|---|---|---|
| A style | any value of [text-emphasis-style](#text-emphasis-style). Left out, there are no marks, so a colour on its own draws nothing | `text-emphasis: open dot` |
| A colour | colours the marks. Left out, they're the text's own colour | `text-emphasis: dot gold` |
| `none` | no marks | `text-emphasis: none` |

**How it combines:**

- **Spaces and punctuation get no mark.**
- **With [line-height](lines-and-wrapping.md#line-height) at `normal`, each line grows by half the [font-size](fonts.md#font-size)** to make
  room. On `72px` text, that's `36px`. A `line-height` you set stays as it is, so make it big enough.

**Default:** `none currentcolor` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

### text-emphasis-style

Chooses the mark that [text-emphasis](#text-emphasis) puts beside each character. Each mark is half the size of the
text.

The five shapes, one in each row, solid on the left and open on the right:

<p><img src="../../../../images/css/reference/text/chinese-and-japanese/text-emphasis-style.webp" alt="Ten slate cards with the word Wolves, each with a different mark over its letters: dots, circles, double circles, triangles and sesame teardrops, solid and then outlined" width="750"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.card {
    width: 300px;
    height: 150px;
    justify-content: center;
    align-items: center;
    background: #475569;
}

.title {
    color: #f8fafc;
    font-size: 72px;
}
```

</details>

```css
.title {
    text-emphasis-style: open double-circle;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | no marks | `text-emphasis-style: none` |
| `dot`, `circle`, `double-circle`, `triangle` or `sesame` | that shape, solid | `text-emphasis-style: sesame` |
| `filled` or `open`, before or after a shape | solid, or only its outline. On its own, it's a circle | `text-emphasis-style: open dot` |
| A character in quotes | draws that character. Only the first one is used | `text-emphasis-style: "*"` |

**How it combines:** the marks are drawn with the text's [font-family](fonts.md#font-family).

**Default:** `none` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

### text-emphasis-color

Sets the colour of the marks, which can differ from the letters'.

White letters with marks in their own colour, then in gold:

<p><img src="../../../../images/css/reference/text/chinese-and-japanese/text-emphasis-color.webp" alt="Two slate cards with the word Wolves and a dot over each letter. The dots are white in the first and gold in the second" width="700"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.card {
    width: 300px;
    height: 150px;
    justify-content: center;
    align-items: center;
    background: #475569;
}

.title {
    color: #f8fafc;
    font-size: 72px;
}
```

</details>

```css
.title {
    text-emphasis-style: filled dot;
    text-emphasis-color: gold;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| A colour | colours the marks | `text-emphasis-color: #d9a93f` |
| `currentcolor` | the text's own [color](effects.md#color) | `text-emphasis-color: currentcolor` |

**How it combines:** a colour on its own draws nothing. Set [text-emphasis-style](#text-emphasis-style) too.

**Default:** `currentcolor` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

### text-emphasis-position

Puts the marks over the text or under it.

The same marks over the word, then under it:

<p><img src="../../../../images/css/reference/text/chinese-and-japanese/text-emphasis-position.webp" alt="Two slate cards with the word Wolves and dots beside its letters: above them in the first, below them in the second" width="700"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.card {
    width: 300px;
    height: 150px;
    justify-content: center;
    align-items: center;
    background: #475569;
}

.title {
    color: #f8fafc;
    font-size: 72px;
}
```

</details>

```css
.title {
    text-emphasis-style: filled dot;
    text-emphasis-position: under;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` or `over` | over the text | `text-emphasis-position: over` |
| `under` | under it | `text-emphasis-position: under` |

**After `over` or `under` you can write `right` or `left`,** as CSS copied from a website may. They're for text written
downwards, which CrystalGUI doesn't draw, so they change nothing.

**How it combines:** it only moves the marks. A line grows by the same amount either way.

**Default:** `auto` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

## text-spacing

Sets [text-spacing-trim](#text-spacing-trim) and [text-autospace](#text-autospace) in one line: how much room Chinese and
Japanese punctuation takes, and whether there's a little space between those characters and English letters or numbers.

```css
.signpost {
    text-spacing: none;
}
```

This turns both off, so every character takes exactly the room its font gives it.

Here are two Japanese words in brackets, then the character for wolf right before the letters abc, with each value:

<p><img src="../../../../images/css/reference/text/chinese-and-japanese/text-spacing.webp" alt="Three slate cards of the same Japanese text. With auto, the brackets that meet sit close together, and there's a small gap between the wolf character and abc. With none, there's a wide gap where the brackets meet, and abc touches the character. With no-autospace, the brackets sit close, and abc touches the character" width="700"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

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
    font-size: 32px;
}
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | both are at their usual `normal` | `text-spacing: auto` |
| `none` | no trimming and no added space: `space-all` and `no-autospace` | `text-spacing: none` |
| a value of either property | that property is set, and the other is `normal` | `text-spacing: no-autospace` |
| a value of each, in either order | both are set | `text-spacing: trim-start no-autospace` |

**How it combines:** it always sets both properties. To change one and keep the other, write that property itself.

**Default:** `auto` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment
