---
title: "url(): name a picture, font or stylesheet by where it is"
description: How to write where a file is in CSS, where url() works, and what happens when the file can't be read.
sidebar_position: 3
kind: reference
---

# url(): name a picture, font or stylesheet by where it is

<!-- remake: python tools/studio/studio.py take css/reference/values/url -->

Sometimes CSS needs a file: a picture to draw behind a panel, a font for your text or another stylesheet. CSS can't
hold the file itself, so you write down where it is, like the address on an envelope. **`url()` is how you write that
address.** The address goes between its brackets, usually in quotes:

```css
.panel { background-image: url("mymod:textures/gui/scroll.png"); background-size: 100% 100%; }
```

`.panel` is an element that holds other elements, and [background-image](../images/backgrounds.md#background-image) draws a picture behind its
contents. The
address, `mymod:textures/gui/scroll.png`, means the file `assets/mymod/textures/gui/scroll.png`.

Here are four files drawn this way. The top two are in the mod: a picture of a treasure map, and an SVG file, a
drawing made of shapes, so it stays sharp at any size. The bottom two are on a website: a picture of Nyan Cat, and an
animated one, which moves by itself:

<p><img src="../../../../images/css/reference/values/url/overview.webp" alt="Four dark cards in two rows. The top two show a treasure map and a purple potion in a white bottle. The bottom two show Nyan Cat, a grey cat with a pink pastry for a body, still on the left and moving on the right" width="812"></p>

<details>
<summary>The rest of the CSS in these pictures</summary>

Each card above also has this rule:

```css
.card {
    width: 140px;
    height: 140px;
}
```

</details>

| What you want to know | Where it is |
|---|---|
| What can go between the brackets | [Write the address](#write-the-address) |
| Which properties and rules accept `url()` | [Where you can use url()](#where-you-can-use-url) |
| Why nothing, or a checkerboard, appears | [When a file can't be read](#when-a-file-cant-be-read) |
| Waiting, size limits and settings for web files | [Files from the web](#files-from-the-web) |

---

## Write the address

There are four ways to write an address:

| What you write | Where the file is | Example |
|---|---|---|
| A mod's id, a colon and a path | in a mod or resource pack | `url("mymod:textures/gui/scroll.png")` |
| A path | starting from your stylesheet's folder | `url("images/map.png")` |
| A web address | on a website | `url("https://example.com/banner.webp")` |
| `data:` | in the CSS itself | `url("data:image/png;base64,…")` |

You can leave the quotes out, unless the address has spaces or brackets in it.

---

### A file in a mod or resource pack

Write your mod's id, a colon, then the path inside your mod's `assets` folder:

```text
url("mymod:textures/gui/scroll.png")
     └─┬─┘ └──────────┬──────────┘
     mod id     path inside assets/mymod/
```

So this is `assets/mymod/textures/gui/scroll.png`. It's the same kind of name Minecraft uses for its own files, such as
`minecraft:textures/item/apple.png`, so a resource pack can replace your file with its own.

---

### A path from the stylesheet's folder

An address with no mod id starts from the folder your stylesheet is in. An app that has `.sheet("mymod:panel")` reads
`assets/mymod/ui/styles/panel.css`. In that file:

| What you write | The file it reads |
|---|---|
| `url("images/map.png")` | `assets/mymod/ui/styles/images/map.png` |
| `url("../../textures/gui/scroll.png")` | `assets/mymod/textures/gui/scroll.png`. Each `../` goes up one folder |
| `url("/textures/gui/scroll.png")` | `assets/mymod/textures/gui/scroll.png`. A `/` at the start means your mod's folder |

In a stylesheet from the web, a path starts from the stylesheet's web address instead, as it does in a web browser.

- **Only a stylesheet from a file has a folder.** In CSS that you write in Java, give the whole name, such as
  `mymod:textures/gui/scroll.png`.
- **`image()`, `sprite()` and `image-set()` do this too** with a path in quotes, so `image("images/map.png")` is the
  same as `image(url("images/map.png"))`.
- **In a CSS variable, the path starts from the folder of the stylesheet that sets the variable,** not the one that
  uses it. A web browser does it the other way round.

---

### A web address

Write the whole address, starting with `https://`:

```css
.banner {
    width: 192px;
    height: 64px;
    background-image: url("https://example.com/banner.webp");
    background-size: 100% 100%;
}
```

Use your file's own address in place of this one. [width](../layout/basics/size.md#width) and [height](../layout/basics/size.md#height) give the element its size while the picture is
still on its way. [Files from the web](#files-from-the-web) says why that matters, and when `http://` works.

---

### Data written into the address

Every other address says where a file is. A `data:` address is different: **it holds the whole file, written out as
text,** so there's no separate file at all. Its proper name is a **data URL**. It has four parts:

| Part | What it says |
|---|---|
| `data:` | the file is inside this address |
| `image/png` | what kind of file it is. A JPEG is `image/jpeg`, a GIF is `image/gif` and a WebP is `image/webp` |
| `;base64,` | how the file is written. **base64** is a way of writing any file using only letters, numbers and a few symbols, so that it can go inside CSS |
| the rest | the file itself, in base64 |

This one is a whole PNG file, a picture of a single gold pixel:

```css
.panel {
    background-image: url("data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAIAAACQd1PeAAAADElEQVR42mP4f50BAASvAdf+LcOSAAAAAElFTkSuQmCC");
    background-size: 100% 100%;
}
```

The one pixel is stretched to fill the element, so all of it is gold:

<p><img src="../../../../images/css/reference/values/url/data.webp" alt="A dark panel with a plain gold square in the middle" width="360"></p>

<details>
<summary>The rest of the CSS in this picture</summary>

Each card has this CSS, as well as the CSS in the label. So do the cards under [When a file can't be read](#when-a-file-cant-be-read).

```css
.card {
    width: 90px;
    height: 90px;
}
```

</details>

An SVG's kind is `image/svg+xml`. It's already text, so you can also leave out `;base64` and write the SVG after the
comma. If you do, write each `#` in it as `%23`, as on the web, because a `#` would end the file there.

**To use your own picture,** it has to be turned into a data URL first. Search for *image to data URL* to find tools
that do it, then put what you get between the quotes. **To learn more,** search for *data URL* and *base64*. Both
come from the web, so you'll find them explained in many places that have nothing to do with Minecraft.

It's only worth it for a very small picture. The text is about a third longer than the file, and it makes your
stylesheet hard to read.

---

## Where you can use url()

| Where | What the file is | Example |
|---|---|---|
| [background-image](../images/backgrounds.md#background-image), [overlay](../images/overlays.md#overlay), [outline](../borders/outlines.md#outline) and [mask](../images/masks-and-clipping.md#mask) | a picture or an SVG | `background-image: url("mymod:textures/gui/scroll.png")` |
| `border-image` and `border-image-source`, which draw a picture as a border | a picture | `border-image-source: url("mymod:textures/gui/frame.png")` |
| [image()](../images/image-values.md#image), [sprite()](../images/image-values.md#sprite) and [cross-fade()](../images/image-values.md#cross-fade) | a picture | `image(url("mymod:textures/gui/scroll.png"))` |
| [image-set()](../images/image-values.md#image-set), which picks a picture to suit the player's scale | a picture | `image-set("map.png" 1x, "map-big.png" 2x)` |
| [cursor](cursors.md#cursor), which changes the mouse pointer | a picture, `128` pixels wide and tall at most | `cursor: url("mymod:textures/gui/badge.png"), pointer` |
| [fill-image](../text/effects.md#fill-image) and [stroke-image](../text/effects.md#stroke-image), which paint letters and their outlines | a picture, but not an SVG | `fill-image: url("mymod:textures/gui/jewels.png")` |
| `@font-face`, which adds a font, in [its `src`](../text/fonts.md#font-family) | a font: TrueType, OpenType, WOFF or WOFF2 | `@font-face { font-family: "Title"; src: url("mymod:ui/fonts/Title.ttf"); }` |
| `@import`, which reads another stylesheet into this one | a stylesheet | `@import url("colours.css");` |

**A picture** can be a PNG, JPEG, GIF, WebP or BMP file. Animated GIF, PNG and WebP files move by themselves.
**An SVG** can come from a mod, a resource pack, the web or a `data:` address. On the web, its address has to end in
`.svg`, not counting anything from a `?` or a `#` onwards. With any other ending, CrystalGUI takes it for a PNG or
another ordinary picture, and nothing is drawn. An SVG from the web or a `data:` address can be 1 MB at most, with
10,000 elements, which are the shapes and groups it's made of. A very detailed drawing can be refused even within
those limits.

- **[cursor](cursors.md#cursor) needs a word after its picture,** such as `pointer`, which is used if the picture can't be used. Two numbers
  after the address say which pixel of the picture points at things, such as `url("…") 8 8`. An animated picture shows
  its first frame.
- **`@import` goes at the top of a stylesheet,** before its rules. You can leave `url()` out:
  `@import "colours.css";` is the same. It can have [a layer](../at-rules/import.md#import) after it, but not conditions, and it can't read `data:`.
- **A picture that looks blocky** isn't a problem with its address. It's being enlarged, and
  [image-rendering](../images/image-values.md#image-rendering) chooses between sharp pixels and smooth blending.
- **[backdrop-filter](../images/filters.md#backdrop-filter) doesn't accept `url()`.**

### Use part of a drawing on your page

`url(#star)` has no file in it, only a `#` and a name. **It means an element with that `id` in an SVG that's already on your
page**, so nothing has to be loaded. Three properties can use one:

| Property | What the name has to belong to | Example |
|---|---|---|
| [filter](../images/filters.md#filter) | a `<filter>`. [Use a filter on any element](../../../svg/reference/filters.md#use-a-filter-on-any-element) shows it | `filter: url(#wobble)` |
| [clip-path](../images/masks-and-clipping.md#clip-path) | a `<clipPath>`. [Cut or fade any element on your page](../../../svg/reference/clipping-and-masks.md#cut-or-fade-any-element-on-your-page) shows it | `clip-path: url(#hexagon)` |
| [mask](../images/masks-and-clipping.md#mask) | a `<mask>`, shown in the same place | `mask: url(#fade)` |

A shape inside an SVG can use them too, and [its fill and stroke](../../../svg/reference/fill-and-stroke.md#colour-a-shape) can use a gradient or a
pattern from the same drawing in this way.

---

## When a file can't be read

If an address is wrong, what you see depends on the file. A picture that isn't in your mod or a resource pack draws a
purple and black checkerboard. The second card here asks for `scrol.png`, with one `l`:

<p><img src="../../../../images/css/reference/values/url/missing.webp" alt="Two dark cards. The first shows a treasure map. The second is filled with a purple and black checkerboard" width="640"></p>

<details>
<summary>The CSS in these pictures</summary>

The pictures here have this CSS, as well as the CSS in their labels:

```css
.card {
    width: 90px;
    height: 90px;
}
```

</details>

The log says what went wrong:

```text
Picture not loaded: mymod:textures/gui/scrol.png: no such file
```

Other kinds of file are handled differently:

| The file | What happens |
|---|---|
| A picture in a mod, a resource pack or a `data:` address | a purple and black checkerboard |
| A picture on the web | nothing is drawn, as in a web browser |
| An SVG | nothing is drawn. For one from the web or a `data:` address, the log says `is not drawn`, and why |
| A cursor picture | CrystalGUI uses a fallback, if you wrote one, as shown below |
| A font | CrystalGUI uses a fallback, if you wrote one, as shown below |
| A stylesheet in `@import` | it's left out, and the rest of your stylesheet still works. The log says `no such file` |

**A cursor and a font can have fallbacks:** choices that are used if the one before them can't be. Write them after your
first choice, with commas between them, and CrystalGUI uses the first one that works:

```css
.panel {
    cursor: url("mymod:textures/gui/compass.png"), url("mymod:textures/gui/badge.png"), pointer;
}

@font-face {
    font-family: "Title";
    src: url("mymod:ui/fonts/Title.ttf"), local("Arial");
}
```

- **In [cursor](cursors.md#cursor),** if `compass.png` can't be used, players see `badge.png`. If neither picture can, they see the
  ordinary hand pointer, which is what the word `pointer` at the end asks for.
- **In `src`,** if `Title.ttf` can't be loaded, CrystalGUI uses Arial from the player's computer, which
  `local("Arial")` names.

**If you see the checkerboard,** check the mod id, every folder and the ending, such as `.png`. Capital letters
have to match too.

---

## Files from the web

A web file takes time to arrive. Until a picture has arrived, **nothing is drawn**, so give its element a [width](../layout/basics/size.md#width) and a
[height](../layout/basics/size.md#height). Until a web font has arrived, your text is drawn in a different font: the one that comes after it in
[font-family](../text/fonts.md#font-family), or the computer's own `sans-serif` font if there's none. A stylesheet that has an `@import` from the web
has none of its rules until the stylesheet it imports has arrived.

CrystalGUI keeps a copy on the player's computer, and follows the website's own instructions for how long to keep it.

| Kind of file | Biggest it can be |
|---|---|
| A picture | 32 MB |
| A font | 16 MB |
| A stylesheet | 2 MB |

**The player decides what's fetched,** in the file `config/crystalgraphics/web.toml`:

| Setting | At first | What it does |
|---|---|---|
| `enabled` | on | fetches files from the web at all |
| `http` | off | also allows addresses starting `http://`. Your own computer, `localhost`, always works |

So write `https://` addresses, and make sure your UI still makes sense when a picture never arrives.

- **Only `https://` and `http://` work,** and an address can't have a user name or password in it.
- **A stylesheet that a server sends you works differently.** The server fetches its pictures, fonts and `@import`ed
  stylesheets and passes them on, so the player's game never contacts the website. Such a stylesheet also can't name
  files on the player's computer. If the player turns off the `servers` setting, which is on at first, those web files
  aren't shown.
