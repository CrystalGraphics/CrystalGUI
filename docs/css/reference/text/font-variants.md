---
title: "Font variants: capitals, figures, ligatures and variable fonts"
description: Every property that picks another shape a font file holds, or moves a variable font.
sidebar_position: 8
kind: reference
---

# Font variants: capitals, figures, ligatures and variable fonts

<!-- remake: python tools/studio/studio.py take css/reference/text/font-variants -->

A font file often holds more than one shape for the same character. It might have a `0` with a line through it, small
capitals, or a single shape that draws `->` as one arrow. These properties switch those shapes on. Some fonts, called
**variable fonts**, can also be drawn at any thickness or width, and the properties here choose that too.

*Level 10* as it is, in small capitals, with other figures, and narrower:

<p><img src="../../../../images/css/reference/text/font-variants/intro.webp" alt="Four slate cards with the words Level 10: as usual, with the lowercase letters as small capitals, with a slashed zero and figures that drop below the line, and narrower" width="880"></p>

**A property only draws what the font has.** If the font lacks a shape, nothing changes. Small capitals, `sub`,
`super`, bold and italic are the exceptions: CrystalGUI can make those itself, and
[font-synthesis](#font-synthesis) turns that off.

Most fonts in these pictures come with CrystalGUI: **IBM Plex Sans**, which text uses by default, **JetBrains Mono** in
[the ligatures](#font-variant-ligatures), and **Minecraft**. Two properties need shapes that none of those has, so
their pictures use fonts you can download: **Source Han Sans JP** in [font-variant-east-asian](#font-variant-east-asian),
and **Roboto Flex** in [font-optical-sizing](#font-optical-sizing).

They're all inherited, and they change `UIText`, text boxes and the code editor.

<details>
<summary>The rest of the CSS in these pictures</summary>

Each picture is a `UIText` with the class `title`, on a slate card. Each label is the CSS that's different in that
panel, on the title. A picture in another font, or with a different card, has its CSS under it.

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
    font-size: 64px;
    white-space: nowrap;
}
```

</details>

| Property | What it does |
|---|---|
| [font-variant-caps](#font-variant-caps) | small capitals |
| [font-variant-numeric](#font-variant-numeric) | other shapes for figures and fractions |
| [font-variant-ligatures](#font-variant-ligatures) | whether letters join into one shape |
| [font-variant-position](#font-variant-position) | superscripts and subscripts |
| [font-variant-alternates](#font-variant-alternates) | a font's other forms, by name |
| [font-variant-east-asian](#font-variant-east-asian) | older and wider forms of East Asian text |
| [font-variant](#font-variant) | all of the above in one line |
| [font-feature-settings](#font-feature-settings) | any feature of a font, by its tag |
| [font-kerning](#font-kerning) | whether letters like `A` and `V` move closer |
| [font-width](#font-width) | narrower or wider letters |
| [font-variation-settings](#font-variation-settings) | any axis of a variable font, by its tag |
| [font-optical-sizing](#font-optical-sizing) | shapes that suit the size |
| [font-size-adjust](#font-size-adjust) | sizes text by its lowercase letters |
| [font-synthesis](#font-synthesis) | what CrystalGUI may fake |
| [font-language-override](#font-language-override) | the language the font draws for |

---

## font-variant-caps

Shows lowercase letters as **small capitals**: capital shapes about as tall as a lowercase letter.

*Wolf Den* as it is, with small capitals, with every letter small, and with faking turned off:

<p><img src="../../../../images/css/reference/text/font-variants/caps.webp" alt="Four slate cards with the words Wolf Den: as usual, with small capitals after a full-size W and D, with every letter a small capital, and as usual again" width="880"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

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
    font-size: 64px;
    white-space: nowrap;
}
```

</details>

```css
.title {
    font-variant-caps: small-caps;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | the usual letters | `font-variant-caps: normal` |
| `small-caps` | lowercase letters become small capitals | `font-variant-caps: small-caps` |
| `all-small-caps` | capitals become small capitals too | `font-variant-caps: all-small-caps` |
| `petite-caps`, `all-petite-caps` | the same with a font's even smaller capitals | `font-variant-caps: petite-caps` |
| `unicase` | capitals and lowercase at one height, if the font has it | `font-variant-caps: unicase` |
| `titling-caps` | capitals drawn for big headings, if the font has them | `font-variant-caps: titling-caps` |

- **IBM Plex Sans has no small capitals,** so CrystalGUI makes them from capitals drawn at 70% of the size. The last
  card above turns that off.

**How it combines:** it changes how the letters are drawn, not the text. For letters that really become capitals, use [text-transform](fonts.md#text-transform).

**Default:** `normal` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

## font-variant-numeric

Picks other shapes for figures: digits, fractions and endings like the *st* in *1st*.

*3/10* as it is, with figures that rise and drop, with a slashed zero, and as a fraction:

<p><img src="../../../../images/css/reference/text/font-variants/numeric.webp" alt="Four slate cards with three over ten: as usual, with digits that drop below the line, with a line through the zero, and as one small fraction" width="880"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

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
    font-size: 64px;
    white-space: nowrap;
}
```

</details>

```css
.score {
    font-variant-numeric: slashed-zero;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | the usual figures | `font-variant-numeric: normal` |
| `lining-nums`, `oldstyle-nums` | digits all as tall as capitals, or rising and dropping like lowercase | `font-variant-numeric: oldstyle-nums` |
| `tabular-nums`, `proportional-nums` | digits all one width, so columns line up, or each its own | `font-variant-numeric: tabular-nums` |
| `diagonal-fractions`, `stacked-fractions` | `3/10` as one small fraction. It makes every digit small, so put it only on the fraction | `font-variant-numeric: diagonal-fractions` |
| `ordinal` | raises a letter after a number, as in *1º*, where the font has it | `font-variant-numeric: ordinal` |
| `slashed-zero` | a line through `0`, so it isn't mistaken for `O` | `font-variant-numeric: slashed-zero` |

Write one from each row together, such as `oldstyle-nums slashed-zero`. IBM Plex Sans's digits are already one width,
and it has no stacked fractions.

**How it combines:** one word from each row of the table can be written together. A word the font has no shapes for changes nothing.

**Default:** `normal` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

## font-variant-ligatures

Chooses whether some characters next to each other are drawn as **one joined shape**, called a ligature.

JetBrains Mono joins `->`, `!=` and `>=`:

<p><img src="../../../../images/css/reference/text/font-variants/ligatures.webp" alt="Two slate cards. In the first, an arrow, a not equal sign and a greater than or equal sign. In the second, the same text as separate characters" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

The title is in JetBrains Mono, at a slightly smaller size:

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
    font-family: "JetBrains Mono";
    font-size: 56px;
    white-space: nowrap;
}
```

</details>

```css
.code {
    font-variant-ligatures: none;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | the joins the font uses by default | `font-variant-ligatures: normal` |
| `none` | no joins at all | `font-variant-ligatures: none` |
| `no-common-ligatures` | turns off the usual ones, such as `fi` | `font-variant-ligatures: no-common-ligatures` |
| `no-contextual` | turns off shapes that depend on the neighbours, such as JetBrains Mono's arrows | `font-variant-ligatures: no-contextual` |
| `discretionary-ligatures` | turns on decorative joins, if the font has them | `font-variant-ligatures: discretionary-ligatures` |
| `no-discretionary-ligatures` | turns those off, which is how they start | `font-variant-ligatures: no-discretionary-ligatures` |
| `historical-ligatures` | turns on joins from old books, if the font has them | `font-variant-ligatures: historical-ligatures` |
| `no-historical-ligatures` | turns those off, which is how they start | `font-variant-ligatures: no-historical-ligatures` |

Each also has its opposite, such as `common-ligatures` and `contextual`.

JetBrains Mono has 153 ligatures, all of them `contextual`, so `none` and `no-contextual` both turn every one off. In
each card below, the big shape is how the characters draw with `normal`, and the small text under it is the same
characters with `none`.

**Arrows** join their lines and heads into one unbroken arrow:

<p><img src="../../../../images/css/reference/text/font-variants/ligatures-arrows.webp" alt="33 cards of arrows: each pair of characters such as minus and greater than drawn as one long arrow, with the separate characters under it" width="880"></p>

**Comparisons and brackets** become single symbols, such as `>=` as ≥ and `<|>` as a diamond:

<p><img src="../../../../images/css/reference/text/font-variants/ligatures-brackets.webp" alt="38 cards of comparisons and brackets, each joined into one symbol, with the separate characters under it" width="880"></p>

**Equals signs and logic** join into longer bars, crossed bars and tees, such as `!=` as ≠ and `===` as three bars:

<p><img src="../../../../images/css/reference/text/font-variants/ligatures-equals.webp" alt="37 cards of equals signs, bars and ampersands, each joined into one symbol, with the separate characters under it" width="880"></p>

**Comments, repeats and the rest** mostly move their characters closer, or join a run of them into one line, such as
`__` and `++`:

<p><img src="../../../../images/css/reference/text/font-variants/ligatures-rest.webp" alt="45 cards of comment marks, colons, dots, hashes and slashes: some joined into one line, most only moved closer together, with the separate characters under them" width="880"></p>

<details>
<summary>The CSS in these four pictures</summary>

Each card is a `.cell` holding two `UIText`s with the same characters: `.joined` above, and `.apart` under it.

```css
.scene {
    width: 880px;
    padding: 20px;
    flex-direction: row;
    flex-wrap: wrap;
    gap: 8px;
    background: #1e2227;
}

.cell {
    width: 98px;
    height: 84px;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 6px;
    background: #475569;
}

.joined, .apart {
    font-family: "JetBrains Mono";
    white-space: nowrap;
}

.joined {
    color: #f8fafc;
    font-size: 30px;
}

.apart {
    color: #cbd5e1;
    font-size: 18px;
    font-variant-ligatures: none;
}
```

</details>

**How it combines:** [letter-spacing](lines-and-wrapping.md#letter-spacing) pulls letters apart, and a join is one shape, so you may want `none` with a wide spacing.

**Default:** `normal` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

## font-variant-position

Draws text as a superscript or a subscript.

*2nd* as it is, raised and lowered:

<p><img src="../../../../images/css/reference/text/font-variants/position.webp" alt="Three slate cards with 2nd: full size, small and raised, and small and lowered" width="880"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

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
    font-size: 64px;
    white-space: nowrap;
}
```

</details>

```css
.footnote {
    font-variant-position: super;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | on the line, full size | `font-variant-position: normal` |
| `super` | small and raised | `font-variant-position: super` |
| `sub` | small and lowered | `font-variant-position: sub` |

If the font has no superscript for some of the text, CrystalGUI draws all of it smaller and moved.

**How it combines:** it's for a letter or two inside a word. To move a whole piece of text up or down without shrinking it, use [vertical-align](line-boxes.md#vertical-align).

**Default:** `normal` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

## font-variant-alternates

Picks a font's other forms **by names you give them**, so your CSS doesn't depend on a font's numbering. An
`@font-feature-values` rule gives the names:

```css
@font-feature-values "IBM Plex Sans" {
    @styleset { plain-a: 1; }
}

.title {
    font-variant-alternates: styleset(plain-a);
}
```

Here `plain-a` means the font's first **style set**, a group of other shapes the font's maker numbered.
[font-feature-settings](#font-feature-settings) switches the same set on by its tag, `"ss01"`.

<p><img src="../../../../images/css/reference/text/font-variants/alternates.webp" alt="The words a bag of 10 twice. Without alternates, the a has two bowls, one on top of the other. With styleset(plain-a), both a's are drawn with one round bowl, like a handwritten a" width="880"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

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
    font-size: 64px;
    white-space: nowrap;
}
```

</details>

**Values**

| Value | The block that names it | What it does |
|---|---|---|
| `styleset(name, ...)` | `@styleset` | one or more style sets, `1` to `20` |
| `stylistic(name)` | `@stylistic` | one of the font's other forms |
| `character-variant(name, ...)` | `@character-variant` | another form of one character: its number, then which form |
| `swash(name)` | `@swash` | letters with flourishes |
| `ornaments(name)` | `@ornaments` | decorations in place of characters |
| `annotation(name)` | `@annotation` | circled or boxed forms |
| `historical-forms` | none | old shapes, such as the long `s` |

A name that no rule gives for the element's font does nothing.

**How it combines:** a name only works for the font family its `@font-feature-values` rule names. For any other font it does nothing.

**Default:** `normal` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

## font-variant-east-asian

Picks forms of Chinese, Japanese and Korean text. A font for those languages is needed, and CrystalGUI ships none, so
these pictures use [Source Han Sans JP](https://github.com/adobe-fonts/source-han-sans/releases), which you can
download. Its `@font-face` is under the second picture.

Japan's standard shapes for its characters were redrawn in 1978, 1983, 1990 and 2004, and a few characters changed
each time. Source Han Sans JP draws the 2004 shapes as usual. Under `jis78`, the top stroke of 扉 slants and the right
half of 厩 changes. Under `jis83` and `jis90`, the stroke at the bottom left of 厩 changes:

<p><img src="../../../../images/css/reference/text/font-variants/east-asian.webp" alt="Two kanji, 厩 and 扉, four times. normal: the 2004 shapes. jis78: the top stroke of 扉 slants and the right half of 厩 is drawn differently. jis83 and jis90: the bottom left stroke of 厩 is drawn differently" width="880"></p>

`full-width` puts each Latin letter in a square as wide as a Chinese character. `proportional-width` does the opposite
to letters typed full width, such as Ｗｏｌｆ, and gives them their usual widths:

<p><img src="../../../../images/css/reference/text/font-variants/east-asian-widths.webp" alt="Wolf as usual, then with full-width, each letter alone in a wide square, then the full-width letters Ｗｏｌｆ with proportional-width, close together again" width="880"></p>

<details>
<summary>The CSS in these two pictures</summary>

The font is Source Han Sans JP, from the file `assets/mymod/ui/fonts/SourceHanSansJP-Regular.otf`. In the first picture, the title also has `font-size: 110px`.

```css
@font-face {
    font-family: "Source Han Sans JP";
    src: url("mymod:ui/fonts/SourceHanSansJP-Regular.otf");
}

.card {
    width: 330px;
    height: 140px;
    align-items: center;
    justify-content: center;
    background: #475569;
}

.title {
    color: #f8fafc;
    font-family: "Source Han Sans JP";
    font-size: 64px;
    white-space: nowrap;
}
```

</details>

```css
.name {
    font-variant-east-asian: jis78;
}
```

**Values**

| Value | What it does |
|---|---|
| `jis78`, `jis83`, `jis90`, `jis04` | Japanese shapes from that year's standard |
| `simplified`, `traditional` | simplified or traditional Chinese shapes |
| `full-width`, `proportional-width` | every character the same width, or each its own |
| `ruby` | shapes drawn for the small text above other text |

Source Han Sans JP has no `simplified`, `traditional` or `jis04` forms, so those change nothing in it, and its `ruby`
forms only cover five tone marks.

**How it combines:** one word from each row can be written together. They only do something with a font that has those shapes.

**Default:** `normal` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

## font-variant

Sets all the `font-variant-` properties on this page in one line.

```css
.title {
    font-variant: small-caps slashed-zero;
}
```

The title is in small capitals, and its zeros have a line through them.

<p><img src="../../../../images/css/reference/text/font-variants/variant.webp" alt="Level 10 four times. normal: as written. small-caps slashed-zero: EVEL in small capitals and the 0 with a slash. small-caps oldstyle-nums: small capitals, and the 1 and 0 the height of lowercase letters. slashed-zero alone: the slashed 0, and the small capitals are gone again" width="880"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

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
    font-size: 64px;
    white-space: nowrap;
}
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | every one of them is `normal` | `font-variant: normal` |
| `none` | every ligature is off, and the rest are `normal` | `font-variant: none` |
| words from the entries above, in any order | each word sets the property it belongs to | `font-variant: small-caps oldstyle-nums` |
| `no-discretionary-ligatures` or `no-historical-ligatures` | the same as in [font-variant-ligatures](#font-variant-ligatures) | `font-variant: small-caps no-historical-ligatures` |

**How it combines:** what you leave out becomes `normal`, so `font-variant: slashed-zero` takes small capitals away again.
To change one thing, write its own property.

**Default:** `normal` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

## font-feature-settings

Switches any of a font's features on or off by its **tag**, the four letters the font calls it. Use it for what no
other property names.

*a bag of 10* with IBM Plex Sans's first three style sets, which change the `a`, the `g` and the `0`:

<p><img src="../../../../images/css/reference/text/font-variants/sets.webp" alt="Four slate cards with the words a bag of 10: as usual, then with a different a, a different g and a different zero" width="880"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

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
    font-size: 64px;
    white-space: nowrap;
}
```

</details>

```css
.title {
    font-feature-settings: "ss01", "ss02";
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | nothing extra | `font-feature-settings: normal` |
| a tag in quotes | switches it on | `font-feature-settings: "ss01"` |
| a tag, then `off`, `on` or a number | switches it off or on, or picks a numbered form | `font-feature-settings: "liga" off` |

**How it combines:** it wins over the `font-variant-` properties, so use those where one of them names what you want.

**Default:** `normal` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

## font-kerning

**Kerning** moves pairs of letters closer where their shapes leave a gap, such as `A` next to `V`.

*AVATAR* with and without it:

<p><img src="../../../../images/css/reference/text/font-variants/kerning.webp" alt="Two slate cards with AVATAR. In the second, the gaps between the letters are wider" width="880"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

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
    font-size: 64px;
    white-space: nowrap;
}
```

</details>

```css
.title {
    font-kerning: none;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto`, `normal` | kerns | `font-kerning: normal` |
| `none` | every letter keeps its full width | `font-kerning: none` |

**How it combines:** it's about pairs of letters. [letter-spacing](lines-and-wrapping.md#letter-spacing) adds the same space after every letter, and the two work together.

**Default:** `auto` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

## font-width

Makes the letters narrower or wider. It needs a variable font with a **width axis**. Older stylesheets call it
`font-stretch`, which works the same.

*Wolves* at three widths:

<p><img src="../../../../images/css/reference/text/font-variants/width.webp" alt="Three slate cards with Wolves, each narrower than the one before" width="880"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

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
    font-size: 64px;
    white-space: nowrap;
}
```

</details>

```css
.title {
    font-width: condensed;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| a percentage | that share of the normal width | `font-width: 85%` |
| `ultra-condensed` | the same as `50%` | `font-width: ultra-condensed` |
| `extra-condensed` | the same as `62.5%` | `font-width: extra-condensed` |
| `condensed` | the same as `75%` | `font-width: condensed` |
| `semi-condensed` | the same as `87.5%` | `font-width: semi-condensed` |
| `normal` | the same as `100%` | `font-width: normal` |
| `semi-expanded` | the same as `112.5%` | `font-width: semi-expanded` |
| `expanded` | the same as `125%` | `font-width: expanded` |
| `extra-expanded` | the same as `150%` | `font-width: extra-expanded` |
| `ultra-expanded` | the same as `200%` | `font-width: ultra-expanded` |

IBM Plex Sans goes from `85%` to `100%`, so a value outside that gets the nearest it has. A font with no width axis
doesn't change.

**How it combines:** it asks the font for narrower or wider letters and never squashes them itself, so a font with no width axis doesn't change.

**Default:** `100%` · **Inherited:** yes · **Animates:** yes

**Used in:** no guides at the moment

---

## font-variation-settings

Sets any **axis** of a variable font by its tag. A variable font is one file that holds a whole range of designs
instead of one. An axis is one thing it can change smoothly, such as its thickness or width, and a number chooses a
point along it.

<p><img src="../../../../images/css/reference/text/font-variants/variations.webp" alt="Four slate cards with Wolves: very thin, normal, bold, and bold and narrower" width="880"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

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
    font-size: 64px;
    white-space: nowrap;
}
```

</details>

```css
.title {
    font-variation-settings: "wght" 700, "wdth" 85;
}
```

**A tag** is the axis's four-letter name, in quotes. The five in lowercase are defined by OpenType, the standard font
files follow, so they mean the same in every font that has them:

| Tag | What it changes | Its numbers |
|---|---|---|
| `wght` | weight, from thin to heavy | the same as [font-weight](fonts.md#font-weight)'s: `400` is regular and `700` bold |
| `wdth` | width | a percentage of the usual width: `100` is usual and `85` narrower |
| `slnt` | slant | degrees, and below zero leans right: `-10` |
| `ital` | italic shapes | `0` for upright and `1` for italic |
| `opsz` | optical size, as in [font-optical-sizing](#font-optical-sizing) | the text size the shapes are drawn for, in pixels |

A tag in capitals is the font's own. Its designer chose what it changes and what it's called, such as Roboto Flex's
`GRAD`.

**Each font has its own axes, and its own range for each.** A number past either end draws that end, and a tag the font
doesn't have changes nothing. These are the axes of the fonts that come with CrystalGUI:

| Font | Axes |
|---|---|
| IBM Plex Sans | `wght` from 100 to 700, and `wdth` from 85 to 100 |
| JetBrains Mono | `wght` from 100 to 800 |
| Minecraft | none |

**To find another font's axes,** look at the page you download it from: on [Google Fonts](https://fonts.google.com),
the page for a variable font has a slider for each axis. Or drop the font file on
[Wakamai Fondue](https://wakamaifondue.com), which lists every axis with its tag, lowest, usual and highest numbers.
It reads the file in your browser, without uploading it.

Roboto Flex has 13 axes. In each card below, one is set to an end of its range. `"wght" 1000` is the heaviest, and
`"wdth" 25` the narrowest. `"GRAD" 150` makes the strokes heavier without making the letters wider, `"XTRA" 603`
widens the space inside them, `"XOPQ" 175` thickens only the upright strokes, and `"YTUC" 528` makes the capital W
as short as the lowercase letters. `normal` still has `opsz` 64 from [font-optical-sizing](#font-optical-sizing):

<p><img src="../../../../images/css/reference/text/font-variants/axes.webp" alt="Wolves eight times in Roboto Flex: as usual; very heavy; very narrow; leaning right; heavier but no wider; with wider letters; with thick upright strokes; and with a W as short as the lowercase letters" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

The font is Roboto Flex, from the file `assets/mymod/ui/fonts/RobotoFlex.ttf`:

```css
@font-face {
    font-family: "Roboto Flex";
    src: url("mymod:ui/fonts/RobotoFlex.ttf");
}

.card {
    width: 330px;
    height: 140px;
    align-items: center;
    justify-content: center;
    background: #475569;
}

.title {
    color: #f8fafc;
    font-family: "Roboto Flex";
    font-size: 64px;
    white-space: nowrap;
}
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | nothing extra | `font-variation-settings: normal` |
| a tag in quotes and a number, in a list | sets that axis | `font-variation-settings: "wght" 550, "wdth" 90` |

**How it combines:** it wins over [font-weight](fonts.md#font-weight) and [font-width](#font-width) for the axes it names. Use those where they're enough.

**Default:** `normal` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

## font-optical-sizing

Some variable fonts draw small text with sturdier shapes and big text with finer ones, along an axis called `opsz`.

[Roboto Flex](https://fonts.google.com/specimen/Roboto+Flex) has one, from 8 to 144. With `auto`, CrystalGUI sets it to
the text's `font-size` in pixels, so this `64px` text gets `opsz` 64 and thinner strokes. `none` leaves the font's usual
14, drawn for small text. The bottom two set the axis's two ends with
[font-variation-settings](#font-variation-settings):

<p><img src="../../../../images/css/reference/text/font-variants/optical-sizing.webp" alt="Wolves four times in Roboto Flex: with auto, thin strokes; with none, sturdier; with opsz 8, sturdier still and wider; with opsz 144, the thinnest" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

The font is Roboto Flex, from the file `assets/mymod/ui/fonts/RobotoFlex.ttf`:

```css
@font-face {
    font-family: "Roboto Flex";
    src: url("mymod:ui/fonts/RobotoFlex.ttf");
}

.card {
    width: 330px;
    height: 140px;
    align-items: center;
    justify-content: center;
    background: #475569;
}

.title {
    color: #f8fafc;
    font-family: "Roboto Flex";
    font-size: 64px;
    white-space: nowrap;
}
```

</details>

```css
.title {
    font-optical-sizing: none;
}
```

**Values**

| Value | What it does |
|---|---|
| `auto` | the shapes follow the text's size |
| `none` | the font's usual shapes at every size |

The fonts that come with CrystalGUI have no such axis, so you only see this with a font of your own, such as Roboto Flex.

**How it combines:** a value for `opsz` in [font-variation-settings](#font-variation-settings) wins over this.

**Default:** `auto` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

## font-size-adjust

Two fonts at one size can look very different, because their lowercase letters aren't the same height. This property
sizes text by that height instead.

*axes* in two fonts, first as they are, then both with `0.7`:

<p><img src="../../../../images/css/reference/text/font-variants/size-adjust.webp" alt="Four slate cards with the word axes. In the top two, the Minecraft font's letters and IBM Plex Sans's are different heights. In the bottom two they are bigger and the same height" width="880"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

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
    font-size: 64px;
    white-space: nowrap;
}
```

</details>

```css
.chat {
    font-size-adjust: 0.5;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | the size as written | `font-size-adjust: none` |
| a number | makes a lowercase `x` that share of the font size: with `0.5` on `20px` text, `10px` tall | `font-size-adjust: 0.5` |
| `cap-height`, `ch-width`, `ic-width` or `ic-height`, then a number | sizes by capitals, the width of `0`, or a Chinese character instead | `font-size-adjust: cap-height 0.7` |
| `from-font` | the number is taken from the element's first font, so the fonts that fill in for it come out the same height as it | `font-size-adjust: from-font` |

**How it combines:** it changes the size the text is drawn at, on top of [font-size](fonts.md#font-size).

**Default:** `none` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

## font-synthesis

Chooses what CrystalGUI may fake for a font that lacks it.

The Minecraft font has no italic, so it's slanted, unless that's off:

<p><img src="../../../../images/css/reference/text/font-variants/synthesis.webp" alt="Two slate cards with Wolves in the Minecraft font: leaning, then upright" width="880"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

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
    font-size: 64px;
    white-space: nowrap;
}
```

</details>

```css
.pixel {
    font-synthesis: none;
}
```

**Values**

| Value | What CrystalGUI may make |
|---|---|
| `weight` | bold |
| `style` | italic and oblique |
| `oblique-only` | in place of `style`: oblique, never italic |
| `small-caps` | small capitals |
| `position` | superscripts and subscripts |
| `none` | nothing |

Write several together, such as `weight style`.

**How it combines:** what you leave out is off, so `font-synthesis: weight` stops the fake italic as well as allowing the
fake bold. Each one also has a property of its own, so you can switch one off and leave the others alone. Each takes `auto`, which
allows the fake, or `none`:

| Property | What `none` stops | Try |
|---|---|---|
| <a id="font-synthesis-weight"></a>`font-synthesis-weight` | a bold made by thickening the regular letters | `font-synthesis-weight: none` |
| <a id="font-synthesis-style"></a>`font-synthesis-style` | an italic made by slanting them. This one also takes `oblique-only` | `font-synthesis-style: none` |
| <a id="font-synthesis-small-caps"></a>`font-synthesis-small-caps` | small capitals made by shrinking ordinary ones | `font-synthesis-small-caps: none` |
| <a id="font-synthesis-position"></a>`font-synthesis-position` | superscripts and subscripts made by shrinking and moving letters | `font-synthesis-position: none` |

**Default:** all four · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

## font-language-override

Some fonts draw a character differently for different languages. This picks which, by the font's own **language tag**.

```css
.name {
    font-language-override: "TRK";
}
```

**Values**

| Value | What it does |
|---|---|
| `normal` | the language the element says it's in, with its `lang` attribute |
| a tag in quotes | that language, such as `"TRK"` for Turkish |

**How it combines:** without it, the font is told the element's own language, which your Java sets with `Attribute.LANG`.

**Default:** `normal` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment
