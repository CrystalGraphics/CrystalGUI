---
title: SVG files
description: How to save a drawing as an .svg file, use it anywhere CSS takes a picture, colour it, animate it, and keep several in one file.
sidebar_position: 10
kind: reference
---

# SVG files

<!-- remake: python tools/studio/studio.py take svg/reference/files -->

An `.svg` file is a drawing saved by itself, so you can use it like any other picture. It's text, so you can open it in the
same editor as your code. Most drawing programs can save one too, such as Inkscape and Figma. Here's a lantern, a heart and a
star, used in six ways:

<p><img src="../../../images/svg/reference/files/made.webp" alt="Six cards: one lantern in the middle, many small lanterns in rows, a lantern beside the words Night market, a huge lantern half off the right side of a card that says Night market, scattered stars, and a picture of a moon gate cut to a heart" width="880"></p>

**It's sharp at every size,** because CrystalGUI draws the shapes again for each one. This is one file, at `16px`, `48px`,
`110px` and `200px`:

<p><img src="../../../images/svg/reference/files/sizes.webp" alt="The same lantern four times, from tiny to large, with crisp edges every time" width="880"></p>

<details>
<summary>The CSS in these pictures</summary>

The first cards have this:

```css
.card {
    width: 280px;
    height: 140px;
    align-items: center;
    justify-content: center;
    border-radius: 10px;
}
```

**One in the middle**

```css
.card {
    background: url("mymod:textures/gui/lantern.svg") 50% 50% / 110px no-repeat #22262d;
}
```

**A pattern of them**

```css
.card {
    background: url("mymod:textures/gui/lantern.svg") 0 0 / 46px 46px #2b2a5e;
}
```

**Beside words.** The icon is an element of its own:

```css
.icon {
    width: 52px;
    height: 52px;
    background: url("mymod:textures/gui/lantern.svg");
}
```

**Big, and half off the card**

```css
.card {
    align-items: flex-start;
    padding-left: 20px;
    background: url("mymod:textures/gui/lantern.svg") 170px 50% / 220px no-repeat #1b1a38;
}
```

**Scattered**

```css
.card {
    background: pattern(url("mymod:textures/gui/star.svg"), 30deg) #2a1c3f;
}
```

**Cutting a picture**

```css
.card {
    background: url("mymod:textures/gui/moon-gate.png");
    background-size: 100% 100%;
    mask: url("mymod:textures/gui/loot.svg#heart") 50% 50% / 130px no-repeat;
}
```

</details>

| To | Where it is |
|---|---|
| save a drawing as a file | [Write a file](#write-a-file) |
| show it as a background, an icon or an element | [Use a file](#use-a-file) |
| choose what happens when its space has another shape | [Fit a file into its element](#fit-a-file-into-its-element) |
| change its colour from your stylesheet | [Colour a file from CSS](#colour-a-file-from-css) |
| make it move | [Use CSS and animations in a file](#use-css-and-animations-in-a-file) |
| keep all your icons together | [Keep several drawings in one file](#keep-several-drawings-in-one-file) |
| use one you've downloaded, or find out why part of it is missing | [Files from drawing programs and the web](#files-from-drawing-programs-and-the-web) |

---

## Write a file

This is the whole of `lantern.svg`. Its four shapes are drawn one on top of another: a handle, the glass, a flame, then the
iron at the top and bottom:

<p><img src="../../../images/svg/reference/files/shapes.webp" alt="The lantern in four steps: a round handle, then an orange glass under it, then a pale flame in the glass, then the iron top and bottom" width="880"></p>

Save it as `src/main/resources/assets/mymod/textures/gui/lantern.svg`:

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 48 48" width="48" height="48">
  <style>
    .glass { fill: #ffb347; }
    .iron { fill: #3a3f4b; }
    .flame { fill: #fff1c4; transform-origin: 24px 34px; animation: flicker 1s ease-in-out infinite; }
    @keyframes flicker {
      50% { scale: 0.8 1.15; }
    }
  </style>
  <path fill="none" stroke="#3a3f4b" stroke-width="3" d="M16 12 A8 8 0 0 1 32 12"/>
  <rect class="glass" x="14" y="16" width="20" height="22" rx="4"/>
  <path class="flame" d="M24 34 C18 34 19 27 24 21 C29 27 30 34 24 34 Z"/>
  <path class="iron" d="M11 12 H37 L34 17 H14 Z M12 37 H36 V42 H12 Z"/>
</svg>
```

- **`xmlns="http://www.w3.org/2000/svg"`** says that this is an SVG. CrystalGUI can read a file without it, but web browsers
  and drawing programs can't.
- **`viewBox="0 0 48 48"`** is [the grid the shapes are on](shapes.md#how-the-numbers-work).
- **`width` and `height`** are the size it asks for in other programs. CrystalGUI goes by the `viewBox` if there is one.
- **[style](elements.md#style)** holds CSS for this drawing, which the next sections use.

---

## Use a file

<p><img src="../../../images/svg/reference/files/used.webp" alt="Three cards: a lantern as a background with the words Night market on it, a button that says Brew with a purple potion on its left, and a lantern in the middle of a card" width="880"></p>

<details>
<summary>The CSS in these pictures</summary>

```css
/* url(): the lantern is the card's background */
.card {
    background: url("mymod:textures/gui/lantern.svg") 8px 50% / 70px no-repeat #1b1a38;
}

/* icon(): an element beside the word, inside the button */
.mark {
    width: 28px;
    height: 28px;
    overlay: icon("mymod:potion");
    color: #f4e9d8;
}

/* UIImage: Java made it with addClass("photo"), and CSS gives it a size */
.photo {
    width: 104px;
    height: 104px;
}
```

</details>

| Write | Which file it is | Use it for |
|---|---|---|
| `url("mymod:textures/gui/lantern.svg")` | `assets/mymod/textures/gui/lantern.svg` | anywhere CSS takes a picture: [url()](../../css/reference/values/url.md#where-you-can-use-url) has the list |
| `icon("mymod:potion")` | `assets/mymod/ui/icons/potion.svg` | icons. It can pick [another file in dark themes](../../css/styling/icons.md#draw-a-different-version-for-dark-themes) |
| `new UIImage("mymod:textures/gui/lantern.svg")` in Java | `assets/mymod/textures/gui/lantern.svg` | a picture that's an element of its own, with a place on your page |

**It never stretches.** It's as big as it can be, in the middle of the space it's given. If a file isn't found, the log says
`SVG mymod:textures/gui/lantern.svg could not be read`, with your file's name.

**A file or an [SvgElement](java.md)?** They're drawn the same way. Use a file when the drawing is a picture. Use an
`SvgElement` when your stylesheet, your Java or the pointer has to reach the shapes inside it.

---

## Fit a file into its element

`preserveAspectRatio` goes on the `svg`, and says what to do when the element's shape isn't the drawing's. Here, a square
drawing with a gold edge is in a wide card:

<p><img src="../../../images/svg/reference/files/fit.webp" alt="A square drawing of the moon over mountains, in six wide cards: in the middle, on the left, on the right, filling the card with its top and bottom cut off, filling it with only its bottom cut off, and stretched wide" width="880"></p>

```xml
<svg class="card" preserveAspectRatio="xMidYMid slice" viewBox="0 0 120 120">
  <rect fill="#2b2a5e" width="120" height="120"/>
  <circle fill="#fff1c4" cx="60" cy="50" r="26"/>
  <path fill="#1b1a38" d="M0 96 L30 70 L52 92 L80 64 L120 100 V120 H0 Z"/>
  <rect fill="none" stroke="#ffd257" stroke-width="4" x="2" y="2" width="116" height="116"/>
</svg>
```

```css
.card {
    width: 260px;
    height: 130px;
    background: #22262d;
}
```

It's one of these, or `none`, which stretches the drawing:

- **Where it goes:** `xMin`, `xMid` or `xMax` for left, middle or right, joined to `YMin`, `YMid` or `YMax` for top, middle
  or bottom.
- **How big it is:** `meet` shows all of it, and `slice` fills the space and cuts off the rest.

If you leave it out, it's `xMidYMid meet`. For a background, [background-size](../../css/reference/images/backgrounds.md#background-size)
and [background-position](../../css/reference/images/backgrounds.md#background-position) say how big it is and where it goes
first.

---

## Colour a file from CSS

A picture's shapes can't be reached by your stylesheet, but a file can leave one colour open for it. Write `currentColor`
in the file, and that part takes the colour of the place it's used. The bottle in `potion.svg` does that:

<p><img src="../../../images/svg/reference/files/current-color.webp" alt="Three purple potions: in a cream bottle, in a gold bottle, and in a light blue bottle" width="880"></p>

```xml
<svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 16 16">
  <path d="M4.25 10 L3 12 Q2 14.5 4.5 14.5 H11.5 Q14 14.5 13 12 L11.75 10 Z" fill="#b04fd6"/>
  <path d="M6 1.5 H10 M6.75 2 V6 L3 12 Q2 14.5 4.5 14.5 H11.5 Q14 14.5 13 12 L9.25 6 V2" fill="none" stroke="currentColor" stroke-width="1.25"/>
  <circle cx="7" cy="12" r="0.75" fill="#f3c9ff"/>
</svg>
```

```css
.card {
    overlay: icon("mymod:potion");
    color: #ffd257;
}
```

| Used in | The colour it takes |
|---|---|
| [overlay](../../css/reference/images/overlays.md#overlay) | the element's [color](../../css/reference/text/effects.md#color) |
| [background](../../css/reference/images/backgrounds.md#background) | [background-tint](../../css/reference/images/backgrounds.md#background-tint) at the moment, which is white until you change it |

Everything else in the file keeps its own colours. To change those too, put the drawing on the page as an
[SvgElement](java.md).

---

## Use CSS and animations in a file

**A file can have a stylesheet of its own,** in a `style` element. It only changes that file, and your app's stylesheets
can't change it. It takes the same CSS as they do, with animations too. The lantern's flame flickers wherever you use it:

<p><img src="../../../images/svg/reference/files/moving.webp" alt="The lantern, with its pale flame growing taller and shorter" width="480"></p>

- **[Animation elements](animation.md#animate-change-one-value) work too,** such as `animate`.
- **If you use a file in several places, they all move together.**
- **Nobody can point at a shape in a file or click it,** so `:hover` and `begin="click"` never happen.
- **A variable from your theme or your app isn't set in a file.** Set your own in its `style`.
- **`@media (max-width: 24px)` asks how big the file is being drawn,** so a small icon can leave out its details:

```css
@media (max-width: 24px) {
    .details {
        display: none;
    }
}
```

To share one stylesheet between files, start each with `<?xml-stylesheet href="lights.css"?>`. The stylesheet goes in the same
folder.

---

<a id="keep-several-drawings-in-one-file"></a>
## Keep several drawings in one file

Put each drawing in a [symbol](elements.md#symbol) with an `id`. Then write `#` and the id after the file's name:

<p><img src="../../../images/svg/reference/files/symbols.webp" alt="Four cards: a coin, a gem and a heart in a row, then the coin alone, the gem alone, and the heart alone" width="880"></p>

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 96 32" width="96" height="32">
  <symbol id="coin" viewBox="0 0 32 32">
    <circle cx="16" cy="16" r="13" fill="#ffd257" stroke="#a8761f" stroke-width="2"/>
    <path d="M16 9 L21 16 L16 23 L11 16 Z" fill="#a8761f"/>
  </symbol>
  <symbol id="gem" viewBox="0 0 32 32">
    <path d="M9 5 H23 L29 13 L16 29 L3 13 Z" fill="#6ec6ff"/>
    <path d="M9 5 L13 13 L16 29 L3 13 Z M23 5 L19 13 H13 L16 5 Z" fill="#c4e8ff"/>
  </symbol>
  <symbol id="heart" viewBox="0 0 32 32">
    <path d="M16 28 L4 15 A7 7 0 0 1 16 7 A7 7 0 0 1 28 15 Z" fill="#ff5e8a"/>
    <path d="M8 13 A4 4 0 0 1 12 9" fill="none" stroke="#ffd9e4" stroke-width="2.5" stroke-linecap="round"/>
  </symbol>
  <use href="#coin" width="32" height="32"/>
  <use href="#gem" x="32" width="32" height="32"/>
  <use href="#heart" x="64" width="32" height="32"/>
</svg>
```

```css
.card {
    width: 200px;
    height: 110px;
    background: url("mymod:textures/gui/loot.svg#gem");
}
```

The three `use` lines at the end draw them side by side, for when you open the file by itself. A `symbol` alone isn't
drawn.

**You can also show a part of a drawing by its place.** `loot.svg#svgView(viewBox(32,0,32,32))` shows the second square of
the grid, which is the gem. To give a place a name, use a [view](elements.md#view).

---

## Files from drawing programs and the web

**A file from a drawing program works as it is.** Choose *plain SVG* if the program offers it, because it leaves out the program's
own notes. If its letters look different in the game, turn the text into paths before you save it, since players may not have your
font.

**What isn't drawn has a message in the log.** Each one that's about something inside a drawing starts with its file's name, such as
`svg mymod:textures/gui/lantern.svg:`.

| The log says | What it means |
|---|---|
| `svg is not well formed: mymod:textures/gui/lantern.svg: line 4: …` | there's a mistake in the text, such as a missing `"` or `/>`, on that line or the one above it. Nothing in the file is drawn |
| `svg: no 'something' element yet, skipped with what is inside it` <!-- wrong --> | CrystalGUI doesn't know that element. The rest is drawn |
| `svg: the content of a foreignObject is not read from text; append elements in Java` <!-- wrong --> | [foreignObject](elements.md#foreignobject) needs Java |
| `a fill names #brew, and nothing in the drawing has that id` <!-- wrong --> | an id is spelled wrong, or its gradient is missing. It says *a use*, *a mask*, *a filter* and so on for those. What it names isn't drawn, or does nothing |
| `<animate> glow does nothing: keySplines has 1 and it needs 2` <!-- wrong --> | an animation's numbers [don't match up](animation.md#give-each-value-its-own-time) |
| `svg: an image of a web address is not drawn` <!-- wrong --> | an [image](elements.md#image) in the file is on a website. Put that picture in your mod |

A `<script>` never runs.

**A file from the web, or written in a `data:` address, has limits,** because anyone could have written it.
[url()](../../css/reference/values/url.md#files-from-the-web) says how to use one:

- **It's refused if it's over 1 MB,** or has over 10,000 elements, counting each copy that a `use` makes.
- **It can't use other files,** such as pictures or stylesheets.
- **Over 256 KB or 2,000 elements, it's drawn without its animations** and its more advanced CSS.
