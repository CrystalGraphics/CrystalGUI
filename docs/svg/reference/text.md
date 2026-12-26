---
title: SVG text
description: How to put words in a drawing, line them up on a point, spread them out, and bend them along a curve.
sidebar_position: 7
kind: reference
---

# SVG text

<!-- remake: python tools/studio/studio.py take svg/reference/text -->

A `text` in an SVG puts words at an exact point in your drawing. Unlike the text on the rest of your page, it can follow a
curve, stand each letter in its own place, or fill a clock's face with numbers:

<p><img src="../../../images/svg/reference/text/made.webp" alt="Six cards: a wooden sign with Moonlight Tavern written along its curve, a ring of words round a moon, a game title in glowing sunset colours, a red 128! with tilted letters in a yellow burst, a clock face with twelve numbers, and a red banner with two Chinese characters one above the other" width="880"></p>

**An SVG `text` never wraps.** It's one line until you start another one yourself. For a paragraph, use ordinary
[text](../../css/reference/text/lines-and-wrapping.md) beside the drawing.

| To | Where it is |
|---|---|
| put words at a point | [text](#text-put-words-at-a-point) |
| choose their colour, size and font | [Style it with CSS](#style-it-with-css) |
| change only some of the words, or start a second line | [tspan](#tspan-change-some-of-the-words) |
| move or turn each letter | [x, y, dx, dy and rotate](#x-y-dx-dy-and-rotate-place-each-letter) |
| make words an exact width | [textLength](#textlength-fit-words-into-a-width) |
| bend words along a curve | [textPath](#textpath-follow-a-curve) |
| centre words, or line up their right end | [text-anchor](#text-anchor) |
| line up their middle or their top, instead of the line they stand on | [dominant-baseline](#dominant-baseline) and [alignment-baseline](#alignment-baseline) |
| raise or lower some of them, as in x² | [baseline-shift](#baseline-shift) |
| turn the order of the letters round | [unicode-bidi](#unicode-bidi) |
| write downwards | [Write from top to bottom](#write-from-top-to-bottom) |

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

**A sign on a curve**

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <path id="arch" d="M34 78 Q120 22 206 78"/>
  </defs>
  <path fill="#5c3b22" stroke="#d9a93f" stroke-width="3" d="M14 72 Q120 0 226 72 L214 104 Q120 40 26 104 Z"/>
  <text fill="#ffe9b0" font-size="17" font-weight="bold" text-anchor="middle">
    <textPath href="#arch" startOffset="50%">MOONLIGHT TAVERN</textPath>
  </text>
  <text fill="#d9a93f" x="120" y="104" font-size="18" text-anchor="middle">est. 1204</text>
</svg>
```

**A ring of words**

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <path id="ring" d="M120 98 A38 38 0 0 1 120 22 A38 38 0 0 1 120 98"/>
  </defs>
  <circle fill="none" stroke="#b04fd6" stroke-width="2" cx="120" cy="60" r="32"/>
  <circle fill="none" stroke="#b04fd6" stroke-width="2" cx="120" cy="60" r="54"/>
  <text fill="#e6b8ff" font-size="15" font-weight="bold">
    <textPath href="#ring">WAKE THE WOLF AT MIDNIGHT *</textPath>
  </text>
  <path fill="#e6b8ff" d="M128 40 A22 22 0 1 0 140 72 A18 18 0 1 1 128 40 Z"/>
</svg>
```

**A game's title**

```xml
<svg class="card" viewBox="0 0 240 120">
  <text class="title" x="120" y="82" font-size="52" font-weight="bold" text-anchor="middle">Moonfall</text>
</svg>
```

```css
.title {
    fill: linear-gradient(#fffbe6 20%, #ffc46b 50%, #b5542f 90%);
    stroke: #2a1030;
    stroke-width: 4px;
    stroke-align: outset;
    text-shadow: 0 3px 6px #ff5e3a;
}
```

**A hit in a fight**

```xml
<svg class="card" viewBox="0 0 240 120">
  <polygon fill="#ffd257" points="120,4 138,32 176,14 166,44 214,50 174,66 198,104 152,88 136,118 116,90 78,112 82,80 26,78 72,56 44,24 92,34"/>
  <text class="hit" x="122" y="76" font-size="46" font-weight="bold" text-anchor="middle" rotate="-12 8 -8 14">128!</text>
</svg>
```

```css
.hit {
    fill: #d9303a;
    stroke: white;
    stroke-width: 4px;
    stroke-align: outset;
}
```

**A clock**

```xml
<svg class="card" viewBox="0 0 240 120">
  <circle fill="#f4e9d8" stroke="#8a5a2b" stroke-width="6" cx="120" cy="60" r="54"/>
  <g fill="#3a2a1c" font-size="13" font-weight="bold" text-anchor="middle" dominant-baseline="middle">
    <text x="140.0" y="25.4">1</text>
    <text x="154.6" y="40.0">2</text>
    <text x="160.0" y="60.0">3</text>
    <text x="154.6" y="80.0">4</text>
    <text x="140.0" y="94.6">5</text>
    <text x="120.0" y="100.0">6</text>
    <text x="100.0" y="94.6">7</text>
    <text x="85.4" y="80.0">8</text>
    <text x="80.0" y="60.0">9</text>
    <text x="85.4" y="40.0">10</text>
    <text x="100.0" y="25.4">11</text>
    <text x="120.0" y="20.0">12</text>
  </g>
  <path fill="none" stroke="#3a2a1c" stroke-width="4" stroke-linecap="round" d="M120 60 L120 34 M120 60 L138 70"/>
</svg>
```

**A shop's banner**

```xml
<svg class="card" viewBox="0 0 240 120">
  <path fill="#a8263a" d="M96 0 H144 V112 L120 98 L96 112 Z"/>
  <text fill="#ffe9b0" x="120" y="18" font-size="28" font-weight="bold" writing-mode="vertical-rl">薬屋</text>
  <text fill="#9aa3b2" x="160" y="66" font-size="16">potions</text>
</svg>
```

</details>

**Many entries show the same thing in Java too.** There, `drawing` is your [SvgElement](java.md), and a shape you make is black until your
CSS gives it a colour, such as by its class.

---

## text: put words at a point

`x` and `y` say where the words go. **`y` is the line the letters stand on,** called the **baseline**, not the top of the
letters. Here the blue dot is at `40`, `80`:

<p><img src="../../../images/svg/reference/text/start.webp" alt="The word Paw. A blue dashed line runs under its letters, another runs down its left side, and there's a dot where they cross" width="720"></p>

```xml
<svg class="card" viewBox="0 0 240 120">
  <text fill="#ffd257" x="40" y="80" font-size="60">Paw</text>
  <path stroke="#6ec6ff" stroke-width="1" stroke-dasharray="4 3" d="M40 0 V120 M0 80 H240"/>
  <circle fill="#6ec6ff" cx="40" cy="80" r="4"/>
</svg>
```

```css
.card {
    width: 360px;
    height: 180px;
    background: #22262d;
}
```

So if you write `y="0"`, the letters are above the top of the drawing, where nobody can see them. If your text is missing,
check `y` first.

- **A size is in the drawing's units.** `font-size="60"` is 60 units tall, so it grows with the drawing. With no
  size, it's as big as the text around the `svg`, which is `20` unless your CSS says so.
- **Spaces and new lines in the markup** count as one space, and any at the start and end are dropped. `xml:space="preserve"`, or
  [white-space: pre](../../css/reference/text/lines-and-wrapping.md#white-space), keeps them.
- **Players can select it and copy it,** as on a web page. [user-select: none](../../css/reference/text/text-boxes.md#user-select) on
  the text stops that.

**In Java:**

```java
SvgText name = SvgText.text("Paw").at(40, 80).addClass("name");
drawing.append(name);

name.content("Claw");                      // other words, whenever you like
```

For words that are in a file, give the `text` an `id`, and write `drawing.text("name").content("Claw")`.

### Style it with CSS

**Your stylesheet only reaches a drawing that's on your page as an [SvgElement](java.md#make-an-svgelement).** A background or an
icon is a picture, so your rules do nothing to the shapes in it. Put that drawing's CSS
[in the file itself](files.md#use-css-and-animations-in-a-file) instead.

**In your app's stylesheet, its type is written `svg|text`,** and a `tspan`'s is `svg|tspan`. The `svg|` part tells it apart from
`text`, which is the ordinary text on your page. A class is simpler:

```xml
<text class="title" x="120" y="82" font-size="60" font-weight="bold" text-anchor="middle">WOLF</text>
```

<p><img src="../../../images/svg/reference/text/css-text.webp" alt="The word WOLF four times: in shining gold, dark with a light blue outline, cream with a soft black shadow, and white with a pink glow" width="880"></p>

```css
.title {
    fill: linear-gradient(#fff0a8, #d9a93f 50%, #8a5a1c);
}
```

It takes everything on [Text effects](../../css/reference/text/effects.md): gradients, pictures, outlines, shadows and
materials. It takes the [font properties](../../css/reference/text/fonts.md) too, and
[letter-spacing](../../css/reference/text/lines-and-wrapping.md#letter-spacing) and
[word-spacing](../../css/reference/text/lines-and-wrapping.md#word-spacing), as CSS or as attributes, such as
`letter-spacing="4"`.

- **It can use a gradient or a pattern from the SVG too,** with `fill="url(#gold)"`, as a shape does. The gradient goes across
  the whole text once, its `tspan`s included.
- **[text-decoration](../../css/reference/shorthands.md#text-decoration) draws its line with the text's own
  `fill` and `stroke`:** `underline`, `overline` and `line-through`. The line is always solid, and takes no colour or
  thickness of its own.
- **[text-transform](../../css/reference/text/fonts.md#text-transform) does nothing here at the moment.**

<details>
<summary>The CSS of the other three</summary>

The second:

```css
.title {
    fill: #22262d;
    stroke: #6ec6ff;
    stroke-width: 3px;
    stroke-align: outset;
}
```

The third:

```css
.title {
    fill: #f4e9d8;
    text-shadow: 0 5px 5px black;
}
```

The fourth:

```css
.title {
    fill: #fff;
    text-shadow: 0 0 6px #ff4fd8, 0 0 16px #ff4fd8;
}
```

</details>

---

## tspan: change some of the words

A `tspan` goes inside a `text`, round the words you want to change. They carry on from the words before, unless you give
them a place of their own:

<p><img src="../../../images/svg/reference/text/tspan.webp" alt="On the left, the words Bring 3 fangs, with 3 fangs in bold yellow. On the right, Bring 3 fangs, and under it, to the witch in grey" width="880"></p>

**A second line** is a `tspan` that goes back to the same `x`, and down by `dy`:

```xml
<svg class="card" viewBox="0 0 240 120">
  <text fill="#f4e9d8" x="16" y="52" font-size="30">
    <tspan>Bring 3 fangs</tspan>
    <tspan x="16" dy="38" fill="#9aa3b2">to the witch</tspan>
  </text>
</svg>
```

**In Java:**

```java
SvgText note = SvgText.text("").addClass("note");
note.append(SvgText.span("Bring 3 fangs").at(16, 52));
note.append(SvgText.span("to the witch").at(16, 90).addClass("quiet"));
drawing.append(note);
```

---

## x, y, dx, dy and rotate: place each letter

`dx` and `dy` move the words from where they'd be. **Each of these can be a list,** with one number for each letter:

<p><img src="../../../images/svg/reference/text/lists.webp" alt="The word HOWLS four times: with wide, even gaps, with its letters going up and down, with every letter tipped to the right, and fanned out from left to right" width="880"></p>

```xml
<svg class="card" viewBox="0 0 240 120">
  <text fill="#ffd257" x="44" y="74" dy="0 -14 14 14 -14" font-size="48">HOWLS</text>
</svg>
```

| Attribute | What each number does | If the list is too short |
|---|---|---|
| `x` and `y` | puts that letter at that point | the rest carry on from the last one |
| `dx` and `dy` | moves that letter, and **all the letters after it** | the rest aren't moved again |
| `rotate` | turns that letter, in degrees, round the left end of its baseline | the rest turn like the last one |

That's why the second picture goes `-14` and then `14`: the first lifts the *O*, and the second brings the *W* back down.

---

## textLength: fit words into a width

Makes the words exactly as wide as you say. With no `lengthAdjust`, the gaps between letters grow or shrink. With
`spacingAndGlyphs`, the letters are stretched or squashed too:

<p><img src="../../../images/svg/reference/text/text-length.webp" alt="The word Howl over a blue line 200 units long, three times: at its own width, spread out to fill the line, and stretched to fill it" width="880"></p>

```xml
<svg class="card" viewBox="0 0 240 120">
  <text fill="#ffd257" x="20" y="70" font-size="44" textLength="200">Howl</text>
  <path stroke="#6ec6ff" stroke-width="2" d="M20 90 H220 M20 84 V96 M220 84 V96"/>
</svg>
```

**In Java,** it's `name.textLength(200)`, or `name.textLength(200, true)` to stretch the letters too. To only squeeze
words that are too long, write `name.fitWithin(200)`. Shorter words stay as they are. There's nothing like it in the file or in CSS.

---

## textPath: follow a curve

A `textPath` goes inside a `text`, and puts its letters along a `path`. Name the path with `href`:

<p><img src="../../../images/svg/reference/text/text-path.webp" alt="The words Over the hill along a dashed curve, four times: from its start, in its middle, from part of the way along, and upside down under it from the other end" width="880"></p>

```xml
<svg class="card" viewBox="0 0 240 120">
  <defs>
    <path id="hill" d="M20 90 Q70 10 120 62 T220 40"/>
  </defs>
  <use href="#hill" fill="none" stroke="#4b5563" stroke-width="2" stroke-dasharray="5 4"/>
  <text fill="#ffd257" font-size="26" text-anchor="middle">
    <textPath href="#hill" startOffset="50%">Over the hill</textPath>
  </text>
</svg>
```

- **`startOffset` says where along the path to begin.** A number is in units, and a percentage is part of the path's
  length. For the middle, use `50%` with [text-anchor: middle](#text-anchor).
- **`side="right"`** puts the words on the other side of the path, starting from its other end.
- **Letters that don't fit on the path aren't drawn.** If the end of your words is missing, make the path longer or the
  letters smaller.
- **Only the path's own shape is used.** A `transform` on the path doesn't move the words, so put one on the
  `text`.
- **To write round a circle,** draw it as a `path` with two arcs, as the ring at the top of this page does. The words start
  where the path starts, and go the same way.

You can write the curve here instead of naming one, with `path="M20 90 Q70 10 120 62"`.

**In Java:**

```java
SvgText words = SvgText.text("").addClass("words");
words.append(SvgText.onPath("Over the hill", "hill").startOffset("50%"));      // the id of the path
drawing.append(words);
```

---

## text-anchor

Chooses which part of the words is at `x`: their start, their middle or their end.

<p><img src="../../../images/svg/reference/text/text-anchor.webp" alt="The word Paw three times with a blue dot at the same point: at the left end of the word, in its middle, and at its right end" width="880"></p>

```xml
<svg class="card" viewBox="0 0 240 120">
  <text class="word" fill="#ffd257" x="120" y="78" font-size="52">Paw</text>
  <path stroke="#6ec6ff" stroke-width="1" stroke-dasharray="4 3" d="M120 0 V120 M0 78 H240"/>
  <circle fill="#6ec6ff" cx="120" cy="78" r="4"/>
</svg>
```

```css
.word {
    text-anchor: middle;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `start` | the words start at `x`. In text that goes [right to left](../../css/reference/logical-properties.md#direction), that's their right end | `text-anchor: start` |
| `middle` | their middle is at `x` | `text-anchor: middle` |
| `end` | they end at `x` | `text-anchor: end` |

**How it combines:**

- **It's for one line at a time.** Each new `x` or `y` starts a line of its own, and each line is lined up by itself.
- **It does what [text-align](../../css/reference/text/lines-and-wrapping.md#text-align) does on the rest of your page,** and that one
  does nothing here.

**Default:** `start` · **Inherited:** yes, so one on a `g` centres all the text in it · **Animates:** no

---

## dominant-baseline

Chooses which height of the letters is at `y`.

The dot is at the same point in each picture:

<p><img src="../../../images/svg/reference/text/dominant-baseline.webp" alt="The word Paw six times with a blue line across: under its letters, through the middle of its small letters, a little higher through its middle, along the top of its capital, above the whole word, and below the tail of any letter" width="880"></p>

```xml
<svg class="card" viewBox="0 0 240 120">
  <text class="word" fill="#ffd257" x="120" y="60" font-size="52" text-anchor="middle">Paw</text>
  <path stroke="#6ec6ff" stroke-width="1" stroke-dasharray="4 3" d="M120 0 V120 M0 60 H240"/>
  <circle fill="#6ec6ff" cx="120" cy="60" r="4"/>
</svg>
```

```css
.word {
    dominant-baseline: middle;
}
```

**Values**

| Value | What's at `y` | Try |
|---|---|---|
| `auto` or `alphabetic` | the line the letters stand on. `ideographic` does the same here | `dominant-baseline: auto` |
| `middle` | halfway up a small letter, such as *a* | `dominant-baseline: middle` |
| `central` or `mathematical` | halfway between the top and the bottom of the whole line | `dominant-baseline: central` |
| `hanging` | near the top of the capitals | `dominant-baseline: hanging` |
| `text-top` | the top of the line | `dominant-baseline: text-top` |
| `text-bottom` | the bottom of the line, below letters such as *g* | `dominant-baseline: text-bottom` |

**How it combines:** to put a word in the exact middle of a circle, use this with [text-anchor: middle](#text-anchor), and
the circle's `cx` and `cy` as `x` and `y`. `middle` looks best for small letters, and `central` for numbers and capitals.

**Default:** `auto` · **Inherited:** yes · **Animates:** no

---

## alignment-baseline

Does the same as [dominant-baseline](#dominant-baseline), for one `tspan` among other words.

Here, only the small word changes. The blue line is the text's `y`:

<p><img src="../../../images/svg/reference/text/alignment-baseline.webp" alt="The word Boss with a small yellow word, level, after it, five times: standing on the line, with its middle on the line twice at slightly different heights, hanging below the line, and just above it" width="880"></p>

```xml
<svg class="card" viewBox="0 0 240 120">
  <path stroke="#6ec6ff" stroke-dasharray="4 3" d="M0 72 H240"/>
  <text fill="#f4e9d8" x="30" y="72" font-size="56">
    Boss<tspan class="small" fill="#ffd257" font-size="22">level</tspan>
  </text>
</svg>
```

```css
.small {
    alignment-baseline: middle;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `baseline` | follows [dominant-baseline](#dominant-baseline) | `alignment-baseline: baseline` |
| `middle`, `central`, `mathematical`, `text-top`, `text-bottom` or `alphabetic` | puts that height of its letters on the line, as in the table above | `alignment-baseline: middle` |
| `ideographic`, `top`, `center` or `bottom` | the same as `baseline` at the moment | `alignment-baseline: top` |

**How it combines:** if you want the word higher or lower than its line, rather than lined up with it, use
[baseline-shift](#baseline-shift).

**Default:** `baseline` · **Inherited:** no · **Animates:** no

---

## baseline-shift

Moves some of the words up or down, such as the *2* in x².

<p><img src="../../../images/svg/reference/text/baseline-shift.webp" alt="The letters XP with a small yellow +5 after them, six times: on the line, slightly below it, above it, a little higher than on the line, lower, and highest" width="880"></p>

```xml
<svg class="card" viewBox="0 0 240 120">
  <path stroke="#6ec6ff" stroke-dasharray="4 3" d="M0 72 H240"/>
  <text fill="#f4e9d8" x="60" y="72" font-size="48">
    XP<tspan class="up" fill="#ffd257" font-size="28">+5</tspan>
  </text>
</svg>
```

```css
.up {
    baseline-shift: super;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| A length | moves them up by that much. A negative one moves them down | `baseline-shift: 14px` |
| A percentage | part of the height of their own line. If their line is `35` units tall, `50%` moves them up `17.5` | `baseline-shift: 50%` |
| `super` | up by a third of their line, for a power such as x² | `baseline-shift: super` |
| `sub` | down by a fifth of it, for a formula such as H₂O | `baseline-shift: sub` |
| `top`, `center` or `bottom` | does nothing at the moment | `baseline-shift: top` |

**How it combines:** `super` and `sub` don't make the letters smaller, so give them a smaller
[font-size](../../css/reference/text/fonts.md#font-size).

**Default:** `0` · **Inherited:** no · **Animates:** no

---

## unicode-bidi

Lets [direction](../../css/reference/logical-properties.md#direction) turn the letters round, even in a language that's written
left to right.

Both of these have `direction: rtl`. Normally, that doesn't change the order of English letters:

<p><img src="../../../images/svg/reference/text/unicode-bidi.webp" alt="The words Moon gate, and then the same letters in reverse order, etag nooM" width="880"></p>

```xml
<svg class="card" viewBox="0 0 240 68">
  <text class="rune" fill="#ffd257" x="225" y="44" font-size="30">Moon gate</text>
</svg>
```

```css
.card {
    width: 280px;
    height: 80px;
    background: #22262d;
}

.rune {
    direction: rtl;
    unicode-bidi: bidi-override;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | the letters keep their language's order | `unicode-bidi: normal` |
| `bidi-override` or `isolate-override` | every letter follows `direction` | `unicode-bidi: bidi-override` |
| `embed`, `isolate` or `plaintext` | the same as `normal` at the moment | `unicode-bidi: isolate` |

**How it combines:** it only works on text in an SVG. With `direction: rtl`, `text-anchor: start` is the right end, so the words end
at `x`.

**Default:** `normal` · **Inherited:** no · **Animates:** no

---

## Write from top to bottom

`writing-mode="vertical-rl"` turns a line downwards. Letters lie on their side, and Chinese, Japanese and Korean
characters stay upright:

<p><img src="../../../images/svg/reference/text/writing-mode.webp" alt="The words Inn and 宿屋 on one line. Then the same going down, with Inn on its side and the two characters upright. Then the letters I, n and n, upright and one above the other" width="880"></p>

```xml
<svg class="card" viewBox="0 0 120 120">
  <text fill="#ffd257" x="48" y="20" font-size="26" writing-mode="vertical-rl" text-orientation="upright">Inn</text>
</svg>
```

- **`text-orientation="upright"`** stands every letter up, and `sideways` lays every one down.
- **Write both as attributes, or in `style=""`.** In an SVG, a rule in a stylesheet doesn't change them at the
  moment. Text outside an SVG
  [can't go downwards](../../css/reference/web-compatibility.md#writing-mode).
