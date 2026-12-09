---
title: "Image values: pictures, icons, shapes, gradients and materials"
description: Every way to write an image in CSS, from picture files and gradients to shader materials, with animated pictures and image-rendering.
sidebar_position: 1
kind: reference
---

# Image values: pictures, icons, shapes, gradients and materials

<!-- remake: python tools/studio/studio.py take css/reference/images/image-values -->

A line such as `background-image: url("mymod:textures/gui/scroll.png")` says what to draw behind an element. The part
after the colon is an **image**. It doesn't have to be a picture file. An image can also be an icon, a simple shape, a
pattern, colours that blend into each other (a **gradient**), or something a program draws.

Each card here is a different kind of image, with its CSS above it. The last two move:

<p><img src="../../../../images/css/reference/images/image-values/overview.webp" alt="Six cards in two columns, each labelled with its CSS: a treasure map, a panel with gold corners, a potion icon, a down arrow, a gradient from gold to dark red, and a grid of gold lines" width="880"></p>
<p><img src="../../../../images/css/reference/images/image-values/overview-moving.webp" alt="Two moving cards. In the first, cyan, violet and pink light runs round the edges of a dark card. In the second, Nyan Cat runs with a rainbow behind it" width="880"></p>

**Every way to make an image** is on this page. They all work in
[background-image](backgrounds.md#background-image),
[overlay](overlays.md#overlay), [outline](../borders/outlines.md#outline) and
[mask](masks-and-clipping.md#mask).

| Image | What it draws |
|---|---|
| [url()](#url) | a whole picture from a file |
| [image()](#image) | a picture from a file, or part of one, which you can recolour |
| [image-set()](#image-set) | one of several pictures, picked to suit how big a pixel is on the player's screen |
| [sprite()](#sprite) | a picture whose corners don't stretch, such as a button or a frame |
| [asset()](#asset) | a named picture from a **sprite sheet**, a file that lists several pictures |
| [pattern()](#pattern) | a picture from a file, repeated like wallpaper |
| [icon()](#icon) | an icon from an SVG file |
| [cross-fade()](#cross-fade) | a mix of two images |
| [shape()](#shape) | a simple shape, such as an arrow or a tick |
| [linear-gradient()](#linear-gradient) | colours that blend into each other in a straight line |
| [radial-gradient()](#radial-gradient) | colours that blend into each other from a point outwards |
| [conic-gradient()](#conic-gradient) | colours that blend into each other around a point, like the hands of a clock |
| [grid()](#grid) | a pattern of lines, like squared paper |
| [paint()](#paint) | anything your Java draws |
| [material()](#material) | anything a **shader** draws, which is a program for the graphics card |

Two sections after `image()` are about picture files: [Animated pictures](#animated-pictures), which move, and
[image-rendering](#image-rendering), for when a picture looks **blocky, grainy or blurry**: it chooses between sharp
pixels and smooth blending.

<details>
<summary>The rest of the CSS in these pictures</summary>

The labels have the CSS that's different in each panel. Some cards are in front of the screenshot, so you can see what's
see-through. The others are on a dark background. Unless the page gives other CSS below a picture, the card has this CSS
too. Only some of them have the word *Card* inside:

```css
.card {
    width: 140px;
    height: 90px;
    align-items: center;
    justify-content: center;
    border-radius: 8px;
    color: #ffffff;
}
```

The two pictures at the top, and those under `material()`, have bigger cards, on a dark background:

```css
.card {
    width: 250px;
    height: 150px;
    border-radius: 8px;
}
```

There, the two cards that draw a square file, `scroll.png` and `nyan.webp`, also have `width: 150px`, so their pictures
aren't squashed.
</details>

In the examples, `.card` is an element with other elements inside it.

- **A solid colour** is one you can't see through at all. **A see-through colour** is one you can see at least partly
  through.
- **An angle** is a number and a unit, such as `45deg`. [Units](../values/units.md#angles)
  lists all of an angle's units.

For lengths and colours, see [Units](../values/units.md) and [Colours](../values/colours.md).

---

## url()

Draws a whole picture from a file, stretched to fill the element:

```css
.card {
    background-image: url("mymod:textures/gui/scroll.png");
}
```

What goes between the brackets says where the file is. It can be a file in your mod or a resource pack, a web address,
or the picture itself written as text. 

- [url()](../values/url.md) shows each way, and what players see if the file can't
be read.
- **Does an enlarged picture look blocky?** [image-rendering](#image-rendering) can smooth it.
- **An `.svg` file is drawn as [icon()](#icon) draws it,** so it stays sharp and never stretches.
- **To use only part of a picture, or to change its colours,** write [image()](#image) instead.

---

## image()

Draws a picture from a file, or part of one. It stretches to fill the element:

```css
.card {
    background-image: image("mymod:textures/gui/scroll.png");
}
```

**The path comes first,** in quotes. `"mymod:textures/gui/scroll.png"` is the file
`src/main/resources/assets/mymod/textures/gui/scroll.png` in your mod. The path can be anything
[url()](../values/url.md#write-the-address) accepts, such as a web address. After the path, you can add any of these, **in
any order**, with commas between them:

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Area** (optional) | uses only part of the picture. Write `"x y width height"`, in the picture's pixels. `x` and `y` are where the area's top-left corner is, counted across and down from the picture's top-left corner. [Use part of a picture](#use-part-of-a-picture) shows them on a picture | it uses the whole picture | `image("mymod:textures/gui/scroll.png", "0 16 32 16")` |
| **Picture size** (optional) | `"width height"`: the size of the picture you measured your area on. You only need it if a resource pack might replace the picture with a bigger one. [Keep the right area in a bigger picture](#keep-the-right-area-in-a-bigger-picture) shows why | the area counts the pixels of the file it finds | `image("mymod:textures/gui/scroll.png", "0 16 32 16", "64 64")` |
| **Tint** (optional) | changes the picture's colours, like [background-tint](backgrounds.md#background-tint) | the colours don't change | `image("mymod:textures/gui/scroll.png", #c9a15a)` |

- **CrystalGUI tells the area and the picture size apart by how many numbers they have:** four is an area, and two is a
  picture size.
- **Don't put units in them.** Write `"0 16 32 16"`, not `"0px 16px 32px 16px"`.
- **For a photo or a drawing that looks blocky,** write [image-rendering: smooth](#image-rendering).
- **An enlarged picture keeps each pixel's sharp edges,** which suits Minecraft's pixel art. A picture drawn smaller
  than its file is smoothed, so it doesn't look grainy.
- **If CrystalGUI can't find the picture** in your mod or a resource pack, it draws a purple and black checkerboard.
  Check the path, including the folders and capital letters. A picture on the web that can't be fetched draws nothing.
  [When a file can't be read](../values/url.md#when-a-file-cant-be-read) has the other cases.

### Use part of a picture

`scroll.png` is 64 pixels wide and 64 pixels tall. Here it is four times as big as its file, with a line every 16 of its
pixels. The numbers along the edges count its pixels from its top-left corner:

<p><img src="../../../../images/css/reference/images/image-values/image-area.webp" alt="The treasure map enlarged, with lines that divide it into four rows of four squares. The numbers 0, 16, 32, 48 and 64 run along its top and left edges. An orange-red outline covers the two left squares of the second row, which hold two trees and a mountain" width="324"></p>

The orange-red outline is the area `"0 16 32 16"`:

1. **`x` is `0`,** so the area starts at the picture's left edge.
2. **`y` is `16`,** so it starts 16 pixels down, one row of squares.
3. **The width is `32`:** two squares, half the picture.
4. **The height is `16`:** one square.

**To find the numbers for a picture of your own,** open it in an image editor, such as Paint or GIMP, and point at the
top-left corner of the part you want. The editor shows that point's `x` and `y`. Then select the part: the editor shows
the selection's width and height.

The second and fourth cards use only that area, so they show the two trees and the mountain, stretched to fill the
card. The last two cards have a brown tint:

<p><img src="../../../../images/css/reference/images/image-values/image.webp" alt="Four square pictures of a treasure map. The first shows the whole scroll. The second only shows two trees and a mountain from its left side, stretched taller. The third shows the whole scroll in darker, browner colours. The fourth shows the same trees and mountain as the second, in those colours" width="608"></p>

<details>
<summary>The rest of the CSS in the cards of the map</summary>

The cards of the map, here and in the next section, have this CSS too:

```css
.card {
    width: 140px;
    height: 140px;
}
```

</details>

### Keep the right area in a bigger picture

A resource pack can replace your picture with a more detailed version. `big-scroll.png` is the same map with twice as
many pixels across and down, so it's 128 pixels wide and 128 tall. Here it is twice as big as its file, so it's the same
size as the map above. The numbers along its edges count its own pixels:

<p><img src="../../../../images/css/reference/images/image-values/image-size-map.webp" alt="The bigger treasure map, with the same four rows of four squares. The numbers along its edges are 0, 32, 64, 96 and 128. A small orange-red outline covers the bottom half of the top-left square, at the paper's edge. A gold outline covers the two left squares of the second row, which hold two trees and a mountain" width="324"></p>

Your area still says `"0 16 32 16"`, which you measured on the 64-pixel map. **Without a picture size, CrystalGUI counts
the pixels of the file it finds,** so it uses the small orange-red area, at the edge of the paper. **`"64 64"` says that
your numbers count the pixels of a picture 64 wide and 64 tall.** This file is twice as big as that, so CrystalGUI
doubles every number. It uses the gold area, which is the same part of the map as before:

<p><img src="../../../../images/css/reference/images/image-values/image-size.webp" alt="Two square pictures from the bigger map. Without a picture size, the first only shows the edge of the paper. With it, the second shows the two trees and the mountain" width="648"></p>

If the file is the same size as your picture size, nothing changes. So you can add a picture size before anyone makes a
bigger version.

---

## Animated pictures

A GIF, an animated PNG or an animated WebP file holds several pictures, called **frames**, that are shown one after
another. You don't need a special function or property. Draw the file as you'd draw any picture, and it plays by itself:

```css
.card {
    background-image: url("mymod:textures/gui/nyan.webp");
}
```

<p><img src="../../../../images/css/reference/images/image-values/animated.webp" alt="Nyan Cat running, a grey cat with a pink pastry for a body" width="360"></p>

- **It works with [url()](#url) and [image()](#image),** and wherever they do.
- **Every element showing the same file shows the same frame,** so copies move together.
- **A file can say how many times to play.** After the last time, it stays on its last frame. One that doesn't say a
  number plays for as long as it's shown.
- **Players can stop all moving pictures,** in the file `config/crystalgraphics.toml`: under `[pictures]`, they set
  `animate` to `false`. Each animated picture then shows its first frame.

---

## image-rendering

Chooses how a picture is scaled when it's drawn bigger or smaller than its file.

A card is often much bigger than the picture in it, so one pixel of the file has to cover many pixels of the screen.
CrystalGUI can keep each pixel as a sharp square, or blend each into its neighbours. Left alone, it keeps an enlarged
picture sharp:

```css
.card {
    image-rendering: smooth;
    background-image: image("mymod:textures/gui/scroll.png", "0 16 32 16");
}
```

Both cards show the same small part of the treasure map, 32 pixels wide and 16 tall:

<p><img src="../../../../images/css/reference/images/image-values/image-rendering.webp" alt="Two cards with the same trees and mountain, much enlarged. In the first, every pixel is a sharp square. In the second, the pixels blend into each other, so the picture is soft and blurred" width="453"></p>

**Values**

| Value | What it does | OpenGL filter | Try |
|---|---|---|---|
| `auto` | keeps every pixel sharp when the picture is drawn at its file's size or bigger, and blends them when it's drawn smaller | `GL_NEAREST`, or `GL_LINEAR` when smaller | `image-rendering: auto` |
| `pixelated` | keeps every pixel sharp at any size | `GL_NEAREST` | `image-rendering: pixelated` |
| `crisp-edges` | the same as `pixelated` | `GL_NEAREST` | `image-rendering: crisp-edges` |
| `smooth` | blends neighbouring pixels at any size, which suits enlarged photos and drawings | `GL_LINEAR` | `image-rendering: smooth` |
| `high-quality` | the same as `smooth` | `GL_LINEAR` | `image-rendering: high-quality` |

**`auto` only differs from `pixelated` when a picture is shrunk.** Here a picture of Nyan Cat, 264 pixels wide, is drawn
on a card `28px` wide, which covers 56 pixels of the screen. Both cards are enlarged five times, so you can see each of
those pixels:

- **With `pixelated`,** most of the file's pixels are left out. The pink dots come out in different shapes, and the black
  outline is thicker in some places than in others.
- **With `auto`,** neighbouring pixels are blended. The edges are soft, but the dots look alike.

<p><img src="../../../../images/css/reference/images/image-values/image-rendering-shrunk.webp" alt="Two much enlarged pictures of a small Nyan Cat. On the left, its edges are hard, its pink dots are squares and bars of different sizes, and its outline is uneven. On the right, its edges are soft and its dots look alike" width="880"></p>

**Bigger and smaller are counted in the screen's pixels.** At a [scale](../values/units.md#how-big-a-css-pixel-is) of
`2`, a file 16 pixels wide on a card `16px` wide covers 32 pixels of the screen, so it counts as enlarged. A picture
counts as smaller if either its width or its height is. For a [sprite()](#sprite) with sides or repeats, what counts is
how big one pixel of a corner or a repeated piece is drawn.

**The third column is for readers who know graphics programming.** It's the filter the picture's **sampler** uses, which
is the setting that tells the graphics card how to read pixels from a file. On Vulkan, they're the nearest and linear filters.

- **`GL_NEAREST` takes the one pixel of the file that's closest.** When the picture's size on screen isn't a whole
  number of times the file's, some pixels come out wider than others, as they do in a web browser.
- **`GL_LINEAR` blends the four closest pixels.**
- **There are no mipmaps,** the ready-made smaller copies that graphics cards often use. Instead, when a picture drawn
  smaller than its file is blended, the file is read into a copy nearer the size it's drawn at.
- **A `border-image`, and a [sprite()](#sprite) with sides or repeats, are always read at full size.** Shrunk to less
  than half, they can still look grainy.

**Why `auto` differs from a web browser's:** the CSS standard lets whatever draws the page choose what `auto` means.
Web browsers always blend, because most pictures on the web are photos and drawings. CrystalGUI keeps an enlarged
picture sharp, because most small pictures in Minecraft are pixel art, which blending would blur. For an enlarged photo or
drawing, write `image-rendering: smooth`.

**How it combines:**

- **It changes pictures from [url()](#url), [image()](#image) and [sprite()](#sprite),** including ones in an
  [image-set()](#image-set).
- **It works wherever those are drawn:** in [background-image](backgrounds.md#background-image),
  [overlay](overlays.md#overlay), [outline](../borders/outlines.md#outline) and `border-image`.
- **A stretched picture used as a [mask](masks-and-clipping.md#mask) is smoothed with `auto`,** even when it's
  enlarged. `pixelated` still gives it sharp pixels.
- **It doesn't change [asset()](#asset),** whose pictures always stay sharp, or [icon()](#icon), which is sharp at any
  size.
- **Because it's inherited,** you can set it once on a panel for every picture inside.

**Default:** `auto` · **Inherited:** yes · **Animates:** no

**Used in:** [Use images and Minecraft's sprites](../../styling/images-and-sprites.md)

---

## image-set()

Gives CrystalGUI several versions of an image, so that it can draw the one that suits the player. **Each version can be
[any image on this page](#use-any-image-as-a-choice)**, from a picture file to a gradient or a `material()`. Its
commonest job is the same picture at several levels of detail.

The reason is the player's [scale](../values/units.md#how-big-a-css-pixel-is). At a scale of `2`, each CSS pixel is
drawn two screen pixels wide and two tall, so a card `48px` wide covers 96 pixels of the screen. A file 48 pixels wide
has to draw each of its pixels twice. A file 96 pixels wide has one pixel for each pixel of the screen, so it can show
finer detail.

The examples use these two files, a compass drawn at two sizes. The bigger one has a full ring of dots and sharper
points, because it has the pixels to draw them. Both are shown pixel for pixel, enlarged three times:

<p><img src="../../../../images/css/reference/images/image-values/image-set-files.webp" alt="Two compasses on dark squares. crest.png is small, with a plain gold ring. crest-2x.png is twice as wide, with a ring of 24 dots and finer points" width="718"></p>

Write both inside `image-set()`, and say after each one which scale it's for:

```css
.card {
    width: 48px;
    height: 48px;
    background-image: image-set("mymod:textures/gui/crest.png" 1x, "mymod:textures/gui/crest-2x.png" 2x);
}
```

`1x` and `2x` are called **marks**. `1x` marks the file for a scale of `1`, and `2x` the file for a scale of `2`.

Here's that card at each of those scales, below a card that only has `crest.png`. The card is twice as big on the screen
at scale `2`:

<p><img src="../../../../images/css/reference/images/image-values/image-set.webp" alt="Four compasses in two rows. At scale 1, both rows look the same. At scale 2, the top one, from one file, is blocky, with jagged points and almost no marks on its ring. The bottom one, from image-set(), has a ring of dots and fine points" width="688"></p>

- **At scale `1`, the two rows are the same,** because `image-set()` reads `crest.png`.
- **At scale `2`, one file isn't enough.** Each of its pixels is drawn twice, so its points are jagged and its ring has
  only a few marks. `image-set()` reads `crest-2x.png`, which has the ring of dots.

### Which choice is used

**CrystalGUI takes the smallest mark that's at least the player's scale.** If every mark is smaller than the scale, it
takes the biggest. With the CSS above:

| The player's scale | The file used |
|---|---|
| `1` | `crest.png` |
| `1.5` | `crest-2x.png`, drawn smaller than it is |
| `2` | `crest-2x.png` |
| `3` | `crest-2x.png`, because there's no bigger one |

The marks don't have to be `1x` and `2x`. Add a `crest-4x.png` marked `4x`, and players at scales `3` and `4` get that.

### Use any image as a choice

A choice doesn't have to be a file. Here, players at a scale of `1` get a plain gradient, and players at `2` get a moving
[material](#material):

```css
.card {
    background-image: image-set(linear-gradient(135deg, #24405e, #5b3a8e) 1x, material(mymod:neon) 2x);
}
```

<p><img src="../../../../images/css/reference/images/image-values/image-set-any.webp" alt="Two cards. At scale 1, a plain gradient from dark blue to violet. At scale 2, a dark card with a glowing edge and coloured waves, from a shader" width="480"></p>

The mark goes after the whole image, with a space before it. These can all be choices:

| A choice can be | Try |
|---|---|
| a path in quotes, or [url()](#url) | `url("mymod:textures/gui/crest.png") 1x` |
| [image()](#image), such as an area of a file | `image("mymod:textures/gui/scroll.png", "0 16 32 16") 1x` |
| [sprite()](#sprite) | `sprite("mymod:textures/gui/panel.png", "0 0 16 16", "4 4 4 4") 1x` |
| [asset()](#asset) | `asset("mymod:theme", "panel") 1x` |
| [icon()](#icon) or [shape()](#shape) | `icon("crystalgui:general/greenCheckmark") 1x` |
| a [gradient](#linear-gradient) or a [grid()](#grid) | `linear-gradient(gold, tomato) 1x` |
| [cross-fade()](#cross-fade) | `cross-fade(url("mymod:textures/gui/crest.png") 50%, gold) 1x` |
| [paint()](#paint) | `paint(mymod:stripes) 1x` |
| [material()](#material) | `material(mymod:neon) 2x` |

- **It can't be `none` or another `image-set()`.**
- **Only `image-set()` picks by scale.** [image()](#image), [sprite()](#sprite) and the others have no marks of their
  own, so put them inside `image-set()`, as in a web browser.

### What you can write

Each choice is an image, then its mark, with commas between the choices:

| What you write | What it means | If you leave it out | Try |
|---|---|---|---|
| An image | one of the choices | you have to write it | `"mymod:textures/gui/crest.png"` |
| A mark (optional) | the scale this choice is for | it's `1x` | `2x` |
| `type()` (optional) | what kind of file it is. CrystalGUI skips a choice whose kind it can't read | the choice is kept | `type("image/webp")` |

A mark can use any of these units:

| Unit | What one of it is | Try |
|---|---|---|
| `x` | one screen pixel across one CSS pixel | `2x` |
| `dppx` | the same as `x` | `2dppx` |
| `dpi` | `96dpi` is `1x` | `192dpi`, the same as `2x` |
| `dpcm` | centimetres in place of inches: about `37.8dpcm` is `1x` | `75.6dpcm`, about `2x` |

- **`type()` can name** `image/png`, `image/apng`, `image/jpeg`, `image/gif`, `image/webp` and `image/svg+xml`.
- **If two choices have the same mark,** the first one counts.

### How it combines

- **It works wherever a picture does,** such as [background-image](backgrounds.md#background-image),
  [overlay](overlays.md#overlay), `border-image` and [mask](masks-and-clipping.md#mask).
- **A file's own size is divided by its mark.** `crest-2x.png` is 96 pixels wide and marked `2x`, so where CrystalGUI
  uses a picture's own size, it counts as `48px`, the same as `crest.png`.
- **It's divided in the same way for a [sprite()](#sprite)'s corners and sides,** and for the size of its repeated
  pieces. So a sprite from a file twice as detailed, marked `2x`, has corners the same size as one from the ordinary
  file. An [asset()](#asset) works the same way.
- **The choice is only about which file is read.** [image-rendering](#image-rendering) still chooses whether it looks
  sharp or smooth.
- **A path in quotes by itself starts from your stylesheet's folder** when it has no mod id, as in
  [url()](../values/url.md#a-path-from-the-stylesheets-folder).

---

## sprite()

Draws a picture that can fit an element of any size, **without stretching its corners**. Use it for buttons, panels and
frames.

The examples here all use `panel.png`, a file 32 pixels wide and 16 pixels tall. It holds two pictures side by side: a
panel on the left, and a button on the right. Here it is as it is, eight times as big, with its pixels counted along the
top and the left:

<p><img src="../../../../images/css/reference/images/image-values/sprite-png.webp" alt="panel.png enlarged. Its left half is a dark square panel with a gold corner in each corner and brown stripes along its sides. Its right half is a gold button with a dark strip along its bottom. The numbers 0, 8, 16, 24 and 32 run along its top, and 0, 8 and 16 down its left" width="324"></p>

CrystalGUI cuts a picture into nine pieces, like a noughts-and-crosses board, then puts each piece in the element.
Here are the nine pieces of the panel, numbered, in `panel.png` and in an element `36px` wide and `22px` tall. Both are
eight times as big as they really are, and the orange-red lines are the cuts:

<p><img src="../../../../images/css/reference/images/image-values/sprite-nine.webp" alt="On the left, a small square panel with gold corners, cut by two lines across and two lines down into nine numbered pieces. On the right, the same nine pieces in a wider and taller element. Corners 1, 3, 7 and 9 are the same size as on the left. Sides 2 and 8 are stretched wider, sides 4 and 6 are stretched taller, and the middle, 5, is stretched both ways" width="528"></p>

- **The corners, 1, 3, 7 and 9,** go in the element's corners as they are, so they always stay the same size.
- **The top and bottom sides, 2 and 8,** stretch left and right. **The left and right sides, 4 and 6,** stretch up and
  down.
- **The middle, 5,** stretches in both directions to fill the rest.

Both cards use the panel from `panel.png`. `image()` stretches all of it, so the corners look squashed. With `sprite()`,
**the corners keep their shape**, and only the sides and middle stretch. Both cards are **shown at twice their real
size**:

<p><img src="../../../../images/css/reference/images/image-values/sprite.webp" alt="Two wide panels made from the same small picture, with gold corners. In the first, the gold corners are stretched wide. In the second, they're small and square, and only the sides and middle are stretched" width="608"></p>

<details>
<summary>The rest of the CSS in these pictures</summary>

The cards in all the `sprite()` and `asset()` pictures have this CSS too:

```css
.card {
    width: 116px;
    height: 44px;
}
```

</details>

**Write three parts, in this order,** each in quotes, with commas between them:

```css
.card {
    background-image: sprite("mymod:textures/gui/panel.png", "0 0 16 16", "4 4 4 4");
}
```

1. **The path** to the picture, as in [image()](#image).
2. **The area** to cut into nine pieces: `"x y width height"`, as in [image()](#use-part-of-a-picture).
3. **The sides**: `"left top right bottom"`. Each number is how many pixels in from that edge of the area the cut goes.

Here's `panel.png` again, with a faint line around every pixel. Each of its two pictures is outlined in the colour of
its area:

<p><img src="../../../../images/css/reference/images/image-values/sprite-file.webp" alt="panel.png enlarged: a dark panel with gold corners fills its left half, and a gold button with a dark strip along its bottom fills its right half. An orange-red outline goes around the panel, labelled The panel: 0 0 16 16. A gold outline goes around the button, labelled The button: 16 0 16 16" width="304"></p>

So the CSS above uses the panel: `"0 0 16 16"` starts at the file's top-left corner, and is 16 pixels wide and 16 tall.
Then `"4 4 4 4"` cuts 4 pixels in from each of the panel's edges. Those are the orange-red lines in the picture of the
nine pieces.

- **In the element, each pixel of a side or a corner is `1px`.** So the panel's corners are always `4px` wide and `4px`
  tall, whatever the element's size.
- **The sides start at the left:** left, top, right, bottom. That isn't the order [margin](../spacing.md#margin) and [padding](../spacing.md#padding) use, which
  start at the top.
- **If your file holds only one picture,** the area is the whole file, such as `"0 0 16 16"` for a file 16 pixels wide
  and 16 tall.
- **[image-rendering](#image-rendering) chooses whether its pixels stay sharp or are smoothed** where they stretch.
- **You can't add a tint inside `sprite()`.** Use [background-tint](backgrounds.md#background-tint) instead.

### Choose sides that fit your picture

**Put each cut just past the part of the picture that mustn't stretch.** The button's top 2 rows of pixels are a dark
edge and a light line, and its bottom 6 rows are its dark strip and the dark edge below it. Here's the button with two
sets of sides, eight times as big as the file:

<p><img src="../../../../images/css/reference/images/image-values/sprite-cuts.webp" alt="The button enlarged twice, each with orange-red lines 4 pixels in from its left and right. In the first, with sides 4 4 4 4, the bottom line is 4 pixels up, so it cuts through the dark strip. In the second, with sides 4 2 4 6, the top line is 2 pixels down and the bottom line is 6 pixels up, so the whole dark strip is below it" width="340"></p>

With `"4 4 4 4"`, the bottom cut goes through the strip, so the strip's top two rows are in the middle. With
`"4 2 4 6"`, the top side is 2 pixels tall and the bottom side is 6, so the edge, the line and the whole strip are in
the sides. Here are both in a wide card. In the first, the middle stretches the top of the strip, so the strip is too
tall. In the second, it stays the same height. Both cards are **shown at twice their real size**:

<p><img src="../../../../images/css/reference/images/image-values/sprite-sides.webp" alt="Two gold buttons with a dark strip along the bottom. In the first, part of the strip is stretched, so it's too tall. In the second, the strip is the right height" width="608"></p>

### Add a picture size or a repeat

After the sides, you can add either or both of these, **in either order**, each in quotes:

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Picture size** (optional) | `"width height"`: the size of the picture you measured your area and sides on, as in [image()](#keep-the-right-area-in-a-bigger-picture). You only need it if a resource pack might replace your picture with a bigger one. The corners stay the same size in the element: a bigger file gives them more detail, not more size. `"32 16"` is `panel.png`'s own size | the numbers count the pixels of the file it finds | `sprite("mymod:textures/gui/panel.png", "0 0 16 16", "4 4 4 4", "32 16")` |
| **Repeat** (optional) | says what the sides and the middle do instead of stretching. The next table has the four words you can use | they stretch | `sprite("mymod:textures/gui/panel.png", "0 0 16 16", "4 4 4 4", "round")` |

| Repeat | What happens to the sides and the middle |
|---|---|
| `"stretch"` | they stretch to fit |
| `"repeat"` | they repeat at their own size. The last copy can be cut off |
| `"round"` | they repeat a whole number of times. Each copy gets a little bigger or smaller, so they fit exactly |
| `"space"` | they repeat a whole number of times at their own size. Any space that's left goes between the copies |

**You can also give two words,** such as `"repeat stretch"`: the first for across, and the second for up and down.
**At the moment, only `"repeat stretch"` and `"stretch repeat"` do that, and only for the middle.** The middle repeats
one way and stretches the other, but all four sides repeat. Any other pair, such as `"round space"`, uses its first
word both ways.

In these cards, look at the brown stripes along each side, and the small marks in the middle. They're **shown at twice
their real size** too:

<p><img src="../../../../images/css/reference/images/image-values/sprite-repeat.webp" alt="Six panels with gold corners and striped sides. stretch makes the stripes and the marks in the middle longer. repeat makes lots of copies at their own size, and cuts some off. round makes a whole number of copies that fit. space leaves gaps between whole copies. With repeat stretch, all four sides repeat, and the marks in the middle repeat across and stretch up and down. With stretch repeat, the sides look the same, but the marks stretch across and repeat up and down" width="608"></p>

---

## asset()

Draws one picture from a **sprite sheet**, a JSON file that gives names to several pictures. Use one if you'd need the
same `sprite(...)` in lots of rules. You give the sheet's name, then the picture's name:

```css
.card {
    background-image: asset("mymod:theme", "panel");
}
```

**The sheet's name is its file.** `"mymod:theme"` is `assets/mymod/ui/sprites/theme.json`. **The picture's name is one
of the names under `elements` in that file:**

```json
{
  "texture": "mymod:textures/gui/theme.png",
  "borderScale": 2,
  "elements": {
    "panel": { "sprite": [0, 0, 16, 16], "border": [4, 4, 4, 4] },
    "gem":   { "sprite": [16, 0, 8, 8] }
  }
}
```

This sheet has two pictures, `panel` and `gem`, from the same file, `theme.png`. Here it is, eight times as big as the
file, with a faint line around every pixel. Each picture's `sprite` area is outlined in the colour of its name:

<p><img src="../../../../images/css/reference/images/image-values/asset-sheet.webp" alt="theme.png enlarged: a panel with gold corners fills its left half, and a green gem sits in the top left of its right half. An orange-red outline goes around the whole panel, which is the area [0, 0, 16, 16]. A gold outline goes around the gem, which is the area [16, 0, 8, 8]" width="304"></p>

The first two cards use those two pictures. The last card uses CrystalGUI's own sheet:

<p><img src="../../../../images/css/reference/images/image-values/asset.webp" alt="Three cards. The first is a panel with gold corners. The second is a green gem that's stretched wide. The last is one of Ore's grey Minecraft buttons" width="724"></p>

The panel has a `border`, so its corners don't stretch. The gem doesn't have one, so all of it stretches. You can use
these fields in a sheet:

| Field | Where it goes | What it does | If you leave it out | Try |
|---|---|---|---|---|
| `texture` | at the top, or in one picture | says which file the picture is in. A picture's own `texture` is used instead of the one at the top | each picture needs one, either at the top or of its own | `"texture": "mymod:textures/gui/theme.png"` |
| `elements` | at the top | lists the pictures, each with its name | the sheet doesn't work | `"elements": { "gem": { "sprite": [16, 0, 8, 8] } }` |
| `sprite` | in a picture | uses only part of the file: `[x, y, width, height]` in the file's pixels, like an area in [image()](#use-part-of-a-picture) | it uses the whole file | `"sprite": [0, 0, 16, 16]` |
| `border` | in a picture | keeps the corners from stretching: `[left, top, right, bottom]`, like the sides in [sprite()](#sprite). Each number is how many pixels in from that edge of the `sprite` area the cut is | the whole picture stretches | `"border": [4, 4, 4, 4]` |
| `borderScale` | at the top, or in one picture | makes the sides and corners from `border` that many times bigger. If a picture has its own, CrystalGUI multiplies the two | it's `1` | `"borderScale": 2` |
| `fillCenter` | in a picture | `false` leaves the middle empty. It only works with `border` | it's `true` | `"fillCenter": false` |
| `repeat` | in a picture | repeats the picture instead of stretching it. It can be `stretch`, `repeat`, `round` or `space`, as in [sprite()](#sprite). `repeat-x` only repeats it across, and `repeat-y` only repeats it down | it's `stretch` | `"repeat": "round"` |

All of these pictures have `"sprite": [0, 0, 16, 16]`. The first one has nothing else, and the others also have the
fields in their labels. The cards are **shown at twice their real size**:

<p><img src="../../../../images/css/reference/images/image-values/asset-fields.webp" alt="Seven cards made from the same panel picture. With only sprite, all of it is stretched. With border, its corners stay small. With borderScale 3, the corners are three times bigger. With fillCenter false, the middle is see-through. With repeat, whole copies of the panel fill the card. repeat-x makes one stretched row of copies, and repeat-y makes one stretched column" width="608"></p>

- **A sheet's pictures always keep sharp pixels.** [image-rendering](#image-rendering) doesn't change them.
- **CrystalGUI comes with one sheet, `crystalgui:ore`.** It has the pictures from Ore, CrystalGUI's Minecraft look. You
  can use it without Ore's stylesheet, as in `asset("crystalgui:ore", "button")`. To find the other names, open
  `assets/crystalgui/ui/sprites/ore.json` in CrystalGUI's jar, and look under `elements`.
- **If CrystalGUI can't find the sheet or the picture's name,** it doesn't draw anything. The game's log has a message
  that starts with `[sprite] asset(` and says what's wrong. If one picture's entry in the sheet has a mistake, none of
  the sheet's pictures work.
- **The numbers in `sprite` and `border` are always for the picture's real size.** At the moment, a sheet can't have a
  picture size like the one in [image()](#image). If a resource pack replaces the picture with a bigger version, the
  sheet uses the wrong part of it.

---

## pattern()

Repeats a picture side by side until it fills the element, like wallpaper:

```css
.card {
    background-image: pattern(url("mymod:textures/gui/nyan-cat.png"));
}
```

The examples use `nyan-cat.png`, a file 53 pixels wide and 22 pixels tall: Nyan Cat and its rainbow, with nothing
around them. Here it is as it is, eight times as big, with its pixels counted along the top and the left. The thin line
only shows where the file ends:

<p><img src="../../../../images/css/reference/images/image-values/pattern-png.webp" alt="nyan-cat.png enlarged: Nyan Cat, a grey cat with a pink pastry body, with a rainbow behind it. The numbers 0, 10, 20, 30, 40 and 53 run along its top, and 0, 11 and 22 down its left" width="492"></p>

Each copy of the picture keeps the file's own size, so every copy of `nyan-cat.png` is 53 pixels wide and 22 pixels
tall. A bigger element has more copies, and the ones at its edges are cut off. Copies side by side join the next cat's
rainbow to the cat before it.

After the picture, you can say how big the copies are, which way they're turned and where they start. Put a comma
before each part you add. Written in full, it's `pattern(picture, scale, angle, x y, fixed)`:

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Picture** | the file to repeat, written as [url()](#url) or as [image()](#image) with only the path | you can't leave it out | `pattern(url("mymod:textures/gui/nyan-cat.png"))` |
| **Scale** | multiplies the size of each copy. `0.5` makes each copy of `nyan-cat.png` half as wide and tall, and `2` makes it 106 pixels wide and 44 pixels tall. It's a number above `0`, with no unit | the file's own size, as with `1` | `pattern(url("mymod:textures/gui/nyan-cat.png"), 0.5)` |
| **Angle** | turns all the copies together. `30deg` turns them clockwise, and `-30deg` the other way | they aren't turned | `pattern(url("mymod:textures/gui/nyan-cat.png"), 30deg)` |
| **x y** | moves all the copies. `16px 8px` moves them 16 pixels right and 8 pixels down, and negative lengths move them left and up. Write both lengths, in `px` | the first copy starts at the element's top-left corner | `pattern(url("mymod:textures/gui/nyan-cat.png"), 16px 8px)` |
| **fixed** | starts the copies from one shared place instead of each element's own corner, so elements can line up | each element starts its own copies | `pattern(url("mymod:textures/gui/nyan-cat.png"), fixed)` |

You only write the parts you want, such as a scale and an angle with no `x y`. Here's each one on a card, and then two
together. Each card also has `outline: 1px solid #ffffff40` and `outline-offset: 0`, a thin line just outside it, so you can see
where it ends:

<p><img src="../../../../images/css/reference/images/image-values/pattern.webp" alt="Six cards of Nyan Cats. With only the picture, there are rows of cats. With 0.5, the cats are half as big and there are many more. With 2, they're twice as big. With 30deg, the rows are tilted clockwise. With 26px 11px, the cats have moved right and down, so cut-off cats show along the top and left. With 0.5 and -45deg, there are small cats tilted anticlockwise" width="1035"></p>

### Line up the copies on two elements

Normally, each element's first copy starts at its own top-left corner. So when one card is lower than the card beside
it, its rows of cats are lower too. With `fixed`, both cards show their own part of the same rows:

<p><img src="../../../../images/css/reference/images/image-values/pattern-fixed.webp" alt="Two pairs of cards, the right card of each pair a little lower than the left one. Without fixed, each card's cats start at its own corner, so the rows don't line up. With fixed, the cats are in the same rows and columns across both cards" width="687"></p>

---

### Put a colour behind the copies

The empty parts of `nyan-cat.png` stay empty, so whatever is behind the element shows through them. To fill them, give the
element a [background-color](backgrounds.md#background-color) too. CrystalGUI draws the colour first, then the copies
over it. These copies are twice as big, so you can see more of the blue between them:

<p><img src="../../../../images/css/reference/images/image-values/pattern-colour.webp" alt="A card of Nyan Cats on dark blue" width="236"></p>

```css
.card {
    background-color: #003366;
    background-image: pattern(url("mymod:textures/gui/nyan-cat.png"), 2);
}
```

---

### Repeat a picture in letters

The same value can paint letters, with [fill-image](../text/effects.md#fill-image). The copies are placed the same way
as on a card. Here, both have `pattern(url("mymod:textures/gui/nyan-cat.png"), 30deg)`, with the same dark blue between the
cats. The letters also have a white [outline](../text/effects.md#stroke), so the word is easy to read:

<p><img src="../../../../images/css/reference/images/image-values/pattern-letters.webp" alt="A dark blue card of tilted Nyan Cats, and the word Wolves with a white outline and the same tilted cats inside its letters" width="443"></p>

```css
.title {
    fill-color: #003366;
    fill-image: pattern(url("mymod:textures/gui/nyan-cat.png"), 30deg);
    stroke-color: white;
    stroke-width: 3px;
    paint-order: stroke;
}
```

---

### Repeat a picture that moves

The picture can be an animated file, and every copy moves together. `nyan-cat.webp` is the same cat as an animated
file. Here are the same card and letters with it, without the turn:

<p><img src="../../../../images/css/reference/images/image-values/pattern-animated.webp" alt="A dark blue card filled with rows of running Nyan Cats and their rainbows, and the word Wolves with a white outline, filled with the same cats. All of the cats run in step" width="443"></p>

```css
.card {
    background-color: #003366;
    background-image: pattern(url("mymod:textures/gui/nyan-cat.webp"));
}

.title {
    fill-color: #003366;
    fill-image: pattern(url("mymod:textures/gui/nyan-cat.webp"));
    stroke-color: white;
    stroke-width: 3px;
    paint-order: stroke;
}
```

[Animated pictures](#animated-pictures) lists the other kinds of file that move.

---

### Repeat an SVG file

An SVG file works too. It's a drawing made of shapes instead of pixels, so its copies stay sharp however big they are.
`star.svg` is a gold star and a small blue dot, and its own size is 32 pixels by 32 pixels. In the second card, each copy
is three times as big:

<p><img src="../../../../images/css/reference/images/image-values/pattern-svg.webp" alt="Three dark blue cards of gold stars with small blue dots. The first has rows of small stars. The second has one big sharp star and part of another. The third has the small stars tilted clockwise" width="942"></p>

It paints letters in the same way:

<p><img src="../../../../images/css/reference/images/image-values/pattern-svg-letters.webp" alt="A dark blue card of tilted gold stars, and the word Wolves with a white outline filled with the same stars" width="443"></p>

```css
.card {
    background-color: #003366;
    background-image: pattern(url("mymod:textures/gui/star.svg"), 30deg);
}
```

---

### What pattern() takes

- **It only takes a whole picture file.** A gradient, an [icon()](#icon), or [image()](#image) with an area or a colour
  doesn't work here, and the line is left out.
- **[image-rendering](#image-rendering) works on the copies of a picture made of pixels.** Normally, copies the file's
  size or bigger keep sharp pixels, and smaller ones are smoothed. An SVG file's copies are always drawn smooth.

---

## icon()

Draws an icon from an SVG file, which stays sharp at any size. **It never stretches.** It's as big as it can be, and
goes in the middle of the element. Write these parts inside the brackets, with commas between them. The name has to be
first:

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Name** | says which icon to draw. `"mymod:sword"` is `assets/mymod/ui/icons/sword.svg`. For CrystalGUI's own icons, use `crystalgui`, such as `"crystalgui:trash"` | you have to write it | `icon("crystalgui:trash")` |
| **Colour** (optional) | changes every part of the icon that uses `currentColor` in its SVG file | it's white | `icon("crystalgui:trash", gold)` |
| `monochrome` (optional) | draws the whole icon in one colour, even if its SVG file uses others. That's the colour above, or white if you don't choose one | the icon keeps its own colours | `icon("crystalgui:nodes/java/class", gold, monochrome)` |

The bottle in `potion.svg` uses `currentColor`, but the purple potion has its own colour. So `gold` only changes the
bottle. `monochrome` changes the whole icon:

<p><img src="../../../../images/css/reference/images/image-values/icon.webp" alt="Four icons. The first is a white bin. The second is a potion in a white bottle, with purple inside. In the third, the bottle is gold, but it's still purple inside. The fourth is all gold" width="480"></p>

- **An icon can have a second version for dark themes.** Give it the same name with `_dark` at the end. With
  `sword.svg` and `sword_dark.svg`, `icon("mymod:sword")` uses the second one in dark themes, and the first one in light
  themes. If there's only `sword.svg`, every theme uses it.
  Both cards use `icon("mymod:sword")`. The first is in Crystal Light, and the second is in Crystal Dark:

  <p><img src="../../../../images/css/reference/images/image-values/icon-theme.webp" alt="The same sword icon twice. In a light theme, its blade is dark grey on a white background. In a dark theme, its blade is very pale blue on a dark background" width="368"></p>

- **At the moment, icons don't use the element's [color](../text/effects.md#color) in a background.** Parts that use
  `currentColor` are white, unless you choose a colour in `icon()` or with [background-tint](backgrounds.md#background-tint). In
  [overlay](overlays.md#overlay), an icon with no colour of its own does use the element's `color`.
- **If CrystalGUI can't find the file, or can't draw it,** it skips the whole line. The log has the same message as for
  any other value it can't use, which is explained at the end of [background-image](backgrounds.md#background-image).

---

## cross-fade()

Mixes two images, so you see one picture fading into another. **Each of the two can be any image on this page**, such
as a gradient or a shape, not only a picture file. Write the first image and how much of it to use, then a comma and the
second image:

```css
.card {
    background-image: cross-fade(image("mymod:textures/gui/badge.png") 30%, image("mymod:textures/gui/scroll.png"));
}
```

These examples mix two pictures: `badge.png`, a blue shield with a gold star, 32 pixels wide and 32 tall, and the
treasure map from [image()](#image). The percentage says how much of the badge to use, and the map makes up the rest.
With `0%` you only see the map, and with `100%` you only see the badge, each as it is:

<p><img src="../../../../images/css/reference/images/image-values/cross-fade.webp" alt="Four square cards. With 0%, you only see the treasure map. With 30%, you mostly see the map, with a faint blue shield and gold star. With 70%, you mostly see the shield and star, with a faint map. With 100%, you only see the blue shield and its gold star" width="687"></p>

| Part | What it does | Try |
|---|---|---|
| **The first image and its amount** | any image on this page, then how much of it to use. `0%` uses only the second image, and `100%` uses only the first. You have to write the percentage | `cross-fade(shape("plus") 25%, shape("cross"))` |
| **The second image** | any image on this page. It makes up the rest, so don't give it a percentage | `cross-fade(image("mymod:textures/gui/badge.png") 50%, image("mymod:textures/gui/scroll.png"))` |

**Where both images are solid, so is the mix.** You can only see through it where one of the images is see-through. In
the `70%` card, the badge has no pixels around the bottom of the shield, so only the map's 30% is there: that part of
the map is faint, and the dark background shows through.

To use one colour as an image, write a hex colour or `rgb()`, not a colour name.

**A [transition](../motion-and-transitions.md#transition) can fade one picture into another for you.** When
[background-image](backgrounds.md#background-image) changes from one picture to another, CrystalGUI draws a cross-fade between them, and changes its
percentage as the transition runs. In this clip, the card starts with the badge. While the mouse is over it, its
`background-image` changes to the map, so the badge fades into the map. When the mouse leaves, the map fades back into
the badge:

<p><img src="../../../../images/css/reference/images/image-values/cross-fade-change.webp" alt="A clip of the mouse moving onto a square card that shows the blue badge. Over two seconds, the badge fades out as the treasure map fades in, with both showing at once halfway through. When the mouse moves away, the map fades back into the badge" width="236"></p>

<details>
<summary>The rest of the CSS in this clip</summary>

Here's the card's CSS:

```css
.card {
    width: 140px;
    height: 140px;
    background-image: image("mymod:textures/gui/badge.png");
    transition: background-image 2s;
}
```

While the mouse is over the card, it has this CSS:

```css
.card:hover {
    background-image: image("mymod:textures/gui/scroll.png");
}
```

</details>

**Two gradients can fade into each other in the same way.** In this clip, the card starts with a gold and orange-red
gradient that goes down. While the mouse is over it, its `background-image` changes to a gradient that goes across: dark
blue on its left half, and blue-green on its right. They go in different directions, so CrystalGUI cross-fades them, as
it does the badge and the map. Two gradients with the same direction and number of colours change gradually instead, as
[background-image](backgrounds.md#background-image) shows:

<p><img src="../../../../images/css/reference/images/image-values/cross-fade-gradients.webp" alt="A clip of the mouse moving onto a card with a gold and orange-red gradient from top to bottom, then away. The gradient fades out as one that's dark blue on its left half and blue-green on its right fades in, then fades back when the mouse leaves" width="236"></p>

<details>
<summary>The rest of the CSS in this clip</summary>

Here's the card's CSS:

```css
.card {
    width: 100px;
    height: 60px;
    border-radius: 8px;
    background-image: linear-gradient(gold, tomato);
    transition: background-image 1s;
}
```

While the mouse is over the card, it has this CSS:

```css
.card:hover {
    background-image: linear-gradient(to right, navy 50%, teal 50%);
}
```

</details>

---

## shape()

Draws a simple shape. **It never stretches.** It goes in the middle of the element, and fits inside a square that's 78%
as big as the element's shortest side. Write one name inside the brackets:

| Names | What they look like | Try |
|---|---|---|
| `chevron-up`, `chevron-down`, `chevron-left`, `chevron-right` | a V shape that points that way | `shape("chevron-down")` |
| `triangle-up`, `triangle-down`, `triangle-left`, `triangle-right` | a filled triangle that points that way | `shape("triangle-right")` |
| `arrow-up`, `arrow-down`, `arrow-left`, `arrow-right` | an arrow that points that way | `shape("arrow-left")` |
| `checkmark` | a tick | `shape("checkmark")` |
| `cross` | an X | `shape("cross")` |
| `plus`, `minus` | a plus or minus sign | `shape("plus")` |

Here's every shape in white, on a grey square. Its name is below it:

<p><img src="../../../../images/css/reference/images/image-values/shape.webp" alt="All 16 shapes: four chevrons, four triangles, four arrows, a tick, an X, a plus and a minus. Each chevron, triangle and arrow points in the direction in its name" width="460"></p>

You can't add a shape of your own to this list. Use [icon()](#icon) for a picture of your own, or [paint()](#paint)
to draw one in Java.

**At the moment, shapes don't use the element's [color](../text/effects.md#color) in a background.** They're white,
unless you change [background-tint](backgrounds.md#background-tint). In [overlay](overlays.md#overlay), they do
use the element's `color` .

---

## linear-gradient()

Blends colours into each other in a straight line. Write these parts inside the brackets, **with commas between them**:

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Direction** (optional) | says which way the gradient goes | it goes from top to bottom | `linear-gradient(to right, gold, tomato)` |
| **Colours** | two or more colours, in order. You can add a percentage after each one, to say how far along the gradient it goes | the first is at `0%` and the last is at `100%`. Any others are spread evenly between the colours beside them | `linear-gradient(gold 20%, tomato 80%)` |

**The direction** can be one of these:

| Direction | What it does | Try |
|---|---|---|
| `to top`, `to right`, `to bottom`, `to left` | goes straight to that side | `linear-gradient(to left, gold, tomato)` |
| `to top left`, `to top right`, `to bottom left`, `to bottom right` | goes to that corner. The other two corners are both exactly halfway along | `linear-gradient(to top right, gold, tomato)` |
| An angle | `0deg` goes up, and `90deg` goes right. A bigger angle turns it further clockwise, so `180deg` goes down. A negative angle turns it anticlockwise | `linear-gradient(45deg, gold, tomato)` |

- **Always give the angle a unit**, unless it's `0`. Without one, CrystalGUI thinks that the angle is a colour.
- **If you give a percentage,** the first colour fills everything before its percentage, and the last colour fills
  everything after its one. So `gold 20%, tomato 80%` starts with a strip of plain gold, and ends with a strip of plain
  orange-red.
- **To get a sharp line instead of a blend, give two colours the same percentage.**
  `linear-gradient(to right, gold 50%, tomato 50%)` is gold on the left half and orange-red on the right half.
- **A colour's position can only use `%`**, not `px`. If it's lower than the one before it, CrystalGUI uses the earlier
  colour's position instead. Anything below `0%` counts as `0%`, and anything above `100%` counts as `100%`.
- **A colour that fades out can be `transparent`.** You can't use `currentcolor`.

### A direction says where the gradient ends

Each gradient starts gold and ends orange-red:

<p><img src="../../../../images/css/reference/images/image-values/linear-gradient-direction.webp" alt="Eight cards that go from gold to orange-red: to the top, right, bottom and left sides, then to the top right, bottom right, bottom left and top left corners" width="744"></p>

### A bigger angle turns the gradient clockwise

`0deg` goes up, and `90deg` goes right. `45deg` is halfway between them, and `-45deg` turns the other way. Each of these
gradients starts gold and ends dark blue:

<p><img src="../../../../images/css/reference/images/image-values/linear-gradient-angle.webp" alt="Four cards that go from gold to dark blue. With 0deg, it goes up. With 45deg, it goes up and to the right. With 90deg, it goes right. With -45deg, it goes up and to the left" width="744"></p>

### Colours can have positions, sharp lines and see-through parts

The first gradient has three colours. The second has plain gold up to 20%, and plain orange-red from 80%. In the third,
both colours are at 50%, so there's a sharp line between them. The last one fades out, so you can see the bridge on its
right side:

<p><img src="../../../../images/css/reference/images/image-values/linear-gradient-colours.webp" alt="Four cards. The first goes from gold to orange-red, then dark blue. The second has plain strips of gold and orange-red at its sides, and blends between them. The third is gold on its left half and orange-red on its right half, with a sharp line between them. The last is gold on the left, and fades out until you can see the bridge on the right" width="744"></p>

---

## radial-gradient()

Blends colours into each other from a point outwards, like the light around a torch. You can change its shape, its size
and where it starts. **Put spaces between those parts, then a comma before the colours:**

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Shape** (optional) | `circle` goes the same distance in every direction. `ellipse` is an oval | it's an `ellipse`. If the size is one length, it's a `circle` | `radial-gradient(circle, gold, tomato)` |
| **Size** (optional) | says how far it is from the starting point to `100%` | it's `farthest-corner` | `radial-gradient(closest-side, gold, tomato)` |
| **Position** (optional) | `at`, then the starting point. Put this after the shape and size | it starts in the middle | `radial-gradient(circle at top left, gold, tomato)` |
| **Colours** | the same as in [linear-gradient()](#linear-gradient). The first colour is at the starting point | the same as in `linear-gradient()` | `radial-gradient(gold 30%, tomato)` |

**The size** can be one of these:

| Size | How far it goes | Try |
|---|---|---|
| `closest-side` | a circle reaches the nearest side. An oval reaches the nearer of the left and right sides, and the nearer of the top and bottom ones | `radial-gradient(closest-side, gold, tomato)` |
| `farthest-side` | a circle reaches the furthest side. An oval reaches the further of the left and right sides, and the further of the top and bottom ones | `radial-gradient(farthest-side, gold, tomato)` |
| `closest-corner` | it reaches the nearest corner | `radial-gradient(closest-corner at 20% 20%, gold, tomato)` |
| `farthest-corner` | it reaches the furthest corner | `radial-gradient(farthest-corner at 20% 20%, gold, tomato)` |
| One length | makes a circle that goes that far in every direction. You can't use a percentage | `radial-gradient(40px, gold, tomato)` |
| Two lengths or percentages | makes an oval. The first is how far it goes left and right. The second is how far it goes up and down. A percentage uses the element's own width for the first, and its own height for the second | `radial-gradient(60px 25%, gold, tomato)` |

**The position** has one or two parts after `at`:

| Position | Where the gradient starts | Try |
|---|---|---|
| `left`, `center`, `right` | at that point across the element | `radial-gradient(at left, gold, tomato)` |
| `top`, `center`, `bottom` | at that point down the element | `radial-gradient(at right top, gold, tomato)` |
| A length or percentage | that far from the left, then that far from the top | `radial-gradient(at 30% 40px, gold, tomato)` |

- **With one part,** `top` and `bottom` set how far down the starting point is. Any other value sets how far across it
  is. The direction you leave out is in the middle.
- **Lengths use `px`, but not `em`.** Lengths and percentages can't be negative.

### A shape, and colours with positions

The first gradient has no shape, so it's an oval. The second is a circle. The last two have positions after their
colours. In the last one, both colours are at 50%, so there's a sharp line between them:

<p><img src="../../../../images/css/reference/images/image-values/radial-gradient-shape.webp" alt="Four cards that are gold in the middle and dark blue around it. The first is an oval blend, and the second is a circle. The third has a bigger area of plain gold in the middle. The last is a gold oval with a sharp edge, on dark blue" width="744"></p>

### The size says how far the gradient goes

Each gradient starts at the same point, above and to the left of the middle. The first four are circles, and the next
two are ovals. The last two have one length, then a length and a percentage:

<p><img src="../../../../images/css/reference/images/image-values/radial-gradient-size.webp" alt="Eight cards with gold that blends into dark blue from a point above and to the left of the middle. The first four are circles, and the gold spreads further or less far, depending on which side or corner they reach. The next two are ovals. The last two are a small circle, and a wide, flat oval" width="744"></p>

### The position says where the gradient starts

Each gradient is gold where it starts:

<p><img src="../../../../images/css/reference/images/image-values/radial-gradient-position.webp" alt="Four cards with a gold circle that blends into dark blue. The first starts at the middle of the left side, and the second at the middle of the bottom. The third starts in the top right corner. The last starts above and to the left of the middle" width="744"></p>

---

## conic-gradient()

Blends colours into each other around a point, like the hands of a clock. You can change where it starts and the point
it goes around. **Put a space between those two parts, then a comma before the colours:**

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Start** (optional) | `from`, then an angle: where the first colour is. `0deg` is straight up, and a bigger angle turns it further clockwise | it starts straight up | `conic-gradient(from 90deg, gold, tomato)` |
| **Position** (optional) | `at`, then the point it goes around, as in [radial-gradient()](#radial-gradient). Put this after the start | it goes around the middle | `conic-gradient(at 25% 25%, gold, tomato)` |
| **Colours** | two or more colours, in order, going clockwise. You can add a percentage or an angle after each one, to say how far around it goes. `25%` is a quarter of the way around, the same as `90deg` | the first is at `0%`, and the last is at `100%`, all the way around. Any others are spread evenly between the colours beside them | `conic-gradient(gold, tomato 90deg, navy)` |

- **The last colour meets the first one with a sharp line.** To blend all the way around instead, end with the first
  colour again, as in `conic-gradient(gold, tomato, navy, gold)`.
- **To get sharp lines, like a pie chart, give two colours the same position.**
  `conic-gradient(gold 25%, #2b2118 25%)` is a gold quarter, and the rest is dark brown.
- **A colour's position can be a percentage or an angle, but not `px`.** Give an angle a unit, unless it's `0`. If a
  position is lower than the one before it, CrystalGUI uses the earlier colour's position instead. Anything below `0%`
  counts as `0%`, and anything above `100%` counts as `100%`.

At the moment, CrystalGUI doesn't have `repeating-linear-gradient()`, `repeating-radial-gradient()` or
`repeating-conic-gradient()`.

### The start and the position turn it and move it

Each gradient goes around from gold to orange-red, then dark blue, and back to gold:

<p><img src="../../../../images/css/reference/images/image-values/conic-gradient-start.webp" alt="Four cards with colours that go around a point, from gold to orange-red, dark blue and back to gold. In the first, gold is straight up from the middle. In the second, it's to the right. In the third and fourth, the point is near the top left corner, and gold is straight up from it, then to the right of it" width="744"></p>

### Colours can have positions and sharp lines

The first gradient only has two colours, so there's a sharp line where dark blue meets gold. The second goes back to
gold, so there isn't one. The last two have sharp lines between all their colours:

<p><img src="../../../../images/css/reference/images/image-values/conic-gradient-colours.webp" alt="Four cards with colours that go around the middle. The first goes from gold to dark blue, with a sharp line straight up from the middle. The second goes from gold to dark blue and back, with no sharp line. The third is a gold quarter at the top right, and the rest is dark brown. The last has a gold quarter, then an orange-red quarter, then dark blue for the other half" width="744"></p>

---

## grid()

Draws a pattern of lines, like squared paper. You can see through the spaces between the lines. Write these parts inside
the brackets, with commas between them:

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Spacing** | sets the size of each square. Use two lengths, with a space between them, to make rectangles: the first is their width, and the second is their height | you have to write it | `grid(16px 8px, #ffffff22)` |
| **Colour** | sets the colour of the lines | you have to write it | `grid(16px, gold)` |
| **Line width** (optional) | sets how thick the lines are | it's `1px` | `grid(16px, gold, 2px)` |

The first grid has squares. The second has rectangles, the third has thicker lines, and the last has see-through white
lines. You can see the bridge through all the gaps:

<p><img src="../../../../images/css/reference/images/image-values/grid.webp" alt="Four cards with grids in front of a red bridge. The first has thin gold lines that make squares. The second has wide, short rectangles. The third has thicker gold lines. The last has see-through white lines" width="744"></p>

Write all the lengths in `px`. You can leave out the unit. They can't use `%` or `em`. Each spacing has to be more
than `0`, and the line width can't be negative. With a line width of `0`, there are no lines.

---

## paint()

Draws an image with your own Java. Use it for a pattern that CSS can't make. **You choose its name in Java**, as the
first thing inside the brackets of `CgUiPainter.register(...)`:

```java
CgUiPainter.register("mymod:stripes", (canvas, width, height, colour) -> {
    for (float x = 0; x < width; x += 8) {
        canvas.box(x, 0, Math.min(4, width - x), height).fill(colour).draw();
    }
});
```

`CgUiPainter` is in `com.crystalgui.render.image`. Then use the same name in CSS:

```css
.card {
    background-image: paint(mymod:stripes);
    background-tint: #5c4526;
}
```

This fills the card with upright brown stripes, `4px` wide, with `4px` gaps between them. You can see through the gaps.

Here are the stripes in two colours. [background-tint](backgrounds.md#background-tint) is the `colour` in the Java:

<p><img src="../../../../images/css/reference/images/image-values/paint.webp" alt="Two cards in front of a red bridge, with upright stripes and gaps between them. The first card's stripes are brown, and the second card's are gold. You can see the bridge through the gaps" width="368"></p>

- **The top-left corner of the element is `0, 0`.** `width` and `height` are the element's size.
- **`colour` is [background-tint](backgrounds.md#background-tint) in a background.** In
  [overlay](overlays.md#overlay), it's white.
- **Register it once, in your mod's client code.** CrystalGUI can call it many times a frame, so don't make new objects
  in it.
- **If nothing has registered that name,** CrystalGUI draws nothing, and the log doesn't mention it. If you register it
  later, it appears the next time CrystalGUI draws the element.

---

## material()

A **shader** is a small program that your graphics card runs to choose the colour of every pixel. A **material** is a
small file that names a shader. `material()` draws an element's background with one, so the background can move and
change in ways a picture file can't.

A material can also [change an element's picture](filters.md#a-material-as-a-filter) or
[what's behind it](filters.md#a-material-as-the-glass), [draw a box's shadow](#put-a-material-on-a-box-shadow), and
[draw the change from one picture to another](../motion-and-transitions.md#transition).

> **Writing shaders is an intermediate topic, and it takes practice.** Shaders belong to **CrystalGraphics**, the engine
> CrystalGUI draws with. This section shows enough to put one behind an element, and you don't need any of it to use the
> rest of CSS. If you want to go further, see [Where to find more effects](#where-to-find-more-effects).

This card's background is a material. Nothing about it is a picture file: the shader works out every pixel again, many times
a second, so the colours drift and the light runs round:

<p><img src="../../../../images/css/reference/images/image-values/material-neon.webp" alt="A dark card whose inside slowly shifts between blue and plum, with bright cyan, violet and pink light running round its edges" width="440"></p>

Each material takes two files in your mod and one line of CSS. We'll write a drift of colour first, then a light round
the edges, then put the two together into the card above.

### Write a shader and its material

Our first one fills the card with colours that drift slowly into each other:

<p><img src="../../../../images/css/reference/images/image-values/material-wash.webp" alt="A card filled with navy, teal and plum, slowly drifting" width="440"></p>

First, the shader. A `.shader` file is written in **CrystalGraphics' material format**. You only describe what each
pixel looks like, and CrystalGraphics does the rest of the drawing: your shader stops at the edge of a scrolled panel,
fades with its element and gets smooth edges without any code for it. These are the parts of our first one:

| Part of a `.shader` file | What it's for |
|---|---|
| `#domain ui` | always the first line of a shader for CSS. It says that the shader draws on a UI element |
| `Properties { }` | values with names, which CSS can change |
| `surface` | the function you write, which says what colour one pixel is. The code inside it is **GLSL**, a language that many shaders are written in |

Later shaders on this page also use `#include`, which brings in ready-made GLSL functions, and `Keywords { }`, which
holds [switches](#switch-parts-of-a-shader-with-keywords).

**CrystalGraphics' two guides have the whole format.** They're written for programmers:

- [Writing materials](https://github.com/CrystalGraphics/CrystalGraphics/blob/master/docs/MATERIAL_FORMAT.md) covers
  every part of a `.shader` file. For shaders that CSS uses, start at its
  [UI materials](https://github.com/CrystalGraphics/CrystalGraphics/blob/master/docs/MATERIAL_FORMAT.md#8-ui-materials)
  section, which lists everything `surface` is given and can set.
- [Shaders and kernels](https://github.com/CrystalGraphics/CrystalGraphics/blob/master/docs/SHADERS.md) covers what any
  shader can read, such as the time, and the
  [ready-made GLSL functions](https://github.com/CrystalGraphics/CrystalGraphics/blob/master/docs/SHADERS.md#glsl-standard-library).

Here's the whole shader:

```glsl
// assets/mymod/shaders/ui/wash.shader
#domain ui

Properties {
    _First  ("First colour", color)  = #1a1738   // navy
    _Second ("Second colour", color) = #1a5773   // teal
    _Third  ("Third colour", color)  = #732e6b   // plum
}

void surface(in CgUiInput i, inout CgUiSurface s) {
    float t = CG_TIME * 6.2831853 / 3.36;                       // once round every 3.36 seconds
    vec2 p = i.param;
    float a = 0.5 + 0.5 * sin(p.x * 3.0 + p.y * 2.0 + t);       // two slow waves, from 0 to 1
    float b = 0.5 + 0.5 * sin(p.y * 3.0 - p.x * 2.0 - t);
    vec3 colour = mix(_First.rgb, _Second.rgb, a);              // first to second
    colour = mix(colour, _Third.rgb, b * 0.6);                  // with some of the third
    s.color = vec4(colour, 1.0) * i.color;
    s.premultiplied = false;
}
```

The graphics card runs `surface` once for every pixel of the element, and the colour it leaves in `s.color` is that
pixel's colour. Here's how this one chooses:

- **`i.param` says which pixel it is,** as two numbers from `0` to `1`: how far across the element, and how far down.
- **The three colours are named at the top, in `Properties`,** and written as CSS writes colours, such as `#1a5773` for
  the teal. A value with a name like this is a **property**, and [CSS can change it](#change-a-material-from-css).
- **In the code, `_Second.rgb` is that colour's red, green and blue,** each an amount from `0` to `1`.
- **`sin` makes a wave.** `a` and `b` rise and fall between `0` and `1` across the card, and `CG_TIME` keeps moving the
  waves along.
- **`mix(first, second, amount)` blends two colours.** An amount of `0` is all the first, and `1` is all the second.
- **The last number of `s.color` is how solid the pixel is.** `1.0` is solid.
- **`i.color` is the element's [background-tint](backgrounds.md#background-tint),** which is white unless CSS sets it.
  Multiplying by it lets CSS tint what the shader draws.
- **`s.premultiplied = false` says that `s.color` is a plain colour:** its red, green and blue, and then how solid it is,
  separately. The other way, called **premultiplied**, has the first three already multiplied by the last, so a
  half-solid white is `vec4(0.5, 0.5, 0.5, 0.5)`. On a box, CrystalGUI expects that unless you say otherwise. This card is
  solid everywhere, where the two ways are the same. But leave the line out of a shader with see-through parts, and those
  come out too bright.

Next, the material, which says which shader to use:

```yaml
# assets/mymod/materials/wash.yaml
# material(mymod:wash) in CSS names this file, not the .shader. This file then names the shader.
_v: 1                                  # the version of the file's format
shader: mymod:shaders/ui/wash.shader
```

Now CSS can name the material. Write your mod's id, a colon and the file's name, with no quotes, no `materials/` folder
and no `.yaml`:

```css
.card {
    background-image: material(mymod:wash);
}
```

### Draw only part of the card

A shader doesn't have to cover everything. This one only draws two spots of light that run round the edges, and the
dark colour you see inside comes from CSS:

<p><img src="../../../../images/css/reference/images/image-values/material-edge.webp" alt="A dark card with two bright spots running round its edges" width="440"></p>

This is its shader, then its material:

```glsl
// assets/mymod/shaders/ui/edge.shader
#domain ui

void surface(in CgUiInput i, inout CgUiSurface s) {
    float near = cg_ui_edge_distance(i);                        // CSS pixels in from the border, round the
                                                                // card's own border-radius
    float edge = exp(-near / 2.5);                              // 1 at the border, fading inwards
    vec2 p = (i.param - 0.5) * i.size;                          // from the middle, in CSS pixels
    float turn = atan(p.y, p.x) / 6.2831853 - CG_TIME / 3.36;   // the angle, turning with time
    float light = 0.15 + pow(0.5 + 0.5 * cos(turn * 12.566371), 6.0);        // two bright spots
    s.color = vec4(i.color.rgb, min(edge * light, 1.0) * i.color.a);
    s.premultiplied = false;
}
```

```yaml
# assets/mymod/materials/edge.yaml
# material(mymod:edge) in CSS names this file, not the .shader. This file then names the shader.
_v: 1                                  # the version of the file's format
shader: mymod:shaders/ui/edge.shader
```

- **`cg_ui_edge_distance(i)` is how far in from the border this pixel is,** in
  [CSS pixels](../values/units.md#how-big-a-css-pixel-is). CrystalGraphics gives every UI shader this function.
- **It follows the card's [border-radius](../borders/borders-and-corners.md#border-radius),** whatever CSS makes it, so
  the light goes round the corners and leaves no line from a corner to the middle.
- **`atan(p.y, p.x)` is the pixel's angle round the middle,** which places the two bright spots and turns them.
- **Its colour is `i.color`,** which is the element's [background-tint](backgrounds.md#background-tint). That's white
  unless you set it, so `background-tint: gold;` gives you gold light.
- **Away from the edges it's see-through,** because the last number of `s.color` is close to `0` there.

Give the card a [background-color](backgrounds.md#background-color) to show under the light:

```css
.card {
    background-color: #2b3040;
    background-image: material(mymod:edge);
}
```

### Combine two shaders

To get both looks at once, put both sets of lines into one `surface`, then decide how their results meet. This is the
card from the top of this section:

<p><img src="../../../../images/css/reference/images/image-values/material-neon.webp" alt="A dark card whose inside slowly shifts between blue and plum, with bright cyan, violet and pink light running round its edges" width="440"></p>

This is its shader, then its material. The shader's comments say where each part came from:

```glsl
// assets/mymod/shaders/ui/neon.shader
#domain ui

Properties {
    _First  ("First colour", color)  = #0dd9ff   // cyan: the wash and the light start here
    _Second ("Second colour", color) = #8540ff   // violet: both blend from cyan towards it
    _Third  ("Third colour", color)  = #ff33a1   // pink: mixed in over the other two
    _Inside ("Inside colour", color) = #0f121f   // near black: the card between the lights
}

void surface(in CgUiInput i, inout CgUiSurface s) {
    // From wash.shader: two slow waves, here in brighter colours
    float t = CG_TIME * 6.2831853 / 3.36;
    float a = 0.5 + 0.5 * sin(i.param.x * 3.0 + i.param.y * 2.0 + t);
    float b = 0.5 + 0.5 * sin(i.param.y * 3.0 - i.param.x * 2.0 - t);
    vec3 wash = mix(_First.rgb, _Second.rgb, a);                       // first to second
    wash = mix(wash, _Third.rgb, b * 0.7);                              // with the third

    // From edge.shader: the light round the edges
    vec2 p = (i.param - 0.5) * i.size;
    float near = cg_ui_edge_distance(i);                         // in from the border, round the card's
                                                                 // own border-radius, so CSS shapes the light
    float wide = max(cg_ui_edge_distance(i, 20.0, 6.0), 0.0);    // a rounder turn, for the soft light further in
    float turn = atan(p.y, p.x) / 6.2831853 - CG_TIME / 3.36;
    float light = 0.55 + 0.8 * pow(0.5 + 0.5 * cos(turn * 12.566371), 3.0);
    float glow = min((exp(-near / 1.5) + exp(-wide / 11.0) * 0.5) * light, 1.0);

    // New: the light changes colour as it goes round
    float c = 0.5 + 0.5 * cos(turn * 6.2831853);
    float d = 0.5 + 0.5 * sin(turn * 6.2831853);
    vec3 rim = mix(_First.rgb, _Second.rgb, c);
    rim = mix(rim, _Third.rgb, d * d);

    // Put together: a dark card with a little of the wash in it, and the light on top
    vec3 inside = _Inside.rgb + wash * 0.13;
    s.color = vec4(mix(inside, rim, glow) + pow(glow, 6.0) * 0.35, 1.0) * i.color;
    s.premultiplied = false;
}
```

```yaml
# assets/mymod/materials/neon.yaml
# material(mymod:neon) in CSS names this file, not the .shader. This file then names the shader.
_v: 1                                  # the version of the file's format
shader: mymod:shaders/ui/neon.shader
```

- **Its colours are properties, named at the top:** `_First`, `_Second` and `_Third` for the wash and the light, and
  `_Inside` for the dark between them. CSS can change them, as [the next part](#change-a-material-from-css) shows.
- **The wash gives a colour, `wash`,** now with brighter colours than before.
- **The edge light gives an amount, `glow`,** from `0` in the middle to `1` at the brightest part of an edge.
- **`wide` is for the soft light further in.** It's the same distance with two more numbers: `20.0` makes a rounder turn,
  and `6.0` also rounds the fold down the middle of the card.
- **`rim` is new:** the light's own colour, which changes as it goes round.
- **The last lines join them.** `inside` is `_Inside` with a little of the wash in it, and
  `mix(inside, rim, glow)` moves from that to the light's colour as `glow` rises. A touch of white goes on the
  brightest part.

**The light follows the card's [border-radius](../borders/borders-and-corners.md#border-radius),** because `cg_ui_edge_distance(i)` measures round it. These three
cards use the same material. Only their `border-radius` differs:

<p><img src="../../../../images/css/reference/images/image-values/material-radius.webp" alt="A clip of three cards with light running round their edges. The first has square corners, the second slightly round ones, and the third has half circles at its ends, like a pill. The light follows each shape" width="440"></p>

It colours every pixel itself, so the card needs no colour of its own:

```css
.card {
    background-image: material(mymod:neon);
}
```

### Change a material from CSS

`neon.shader` starts with four **properties**, which are values with names that CSS can change without touching the
shader:

```glsl
// assets/mymod/shaders/ui/neon.shader
Properties {
    _First  ("First colour", color)  = #0dd9ff   // cyan: the wash and the light start here
    _Second ("Second colour", color) = #8540ff   // violet: both blend from cyan towards it
    _Third  ("Third colour", color)  = #ff33a1   // pink: mixed in over the other two
    _Inside ("Inside colour", color) = #0f121f   // near black: the card between the lights
}
```

The first line makes a colour called `_First`. `"First colour"` is a name for people to read, and after `=` comes what
it starts as. Where the shader wants that colour, it writes `_First.rgb`.

**Write that colour any way CSS can,** such as `#0dd9ff`, `gold` or `rgb(255 56 152 / 50%)`. In a material file's
`values:`, put it in quotes, as in `_First: "#0dd9ff"`, because `#` starts a comment there. Four numbers from `0` to `1`,
`(red, green, blue, how solid)`, work too, and are the way to go brighter than white where a shader allows it. See
[Colours](../values/colours.md) for every way CSS writes a colour.

To change one, write its name and a value after the material's name, with a comma before each pair. These are mint,
teal and pink from CrystalGUI's own logo:

```css
.card {
    background-image: material(mymod:neon, _First #3ff0b0, _Second #0f9c88, _Third #ee6ab7);
}
```

The first card here has the shader's own colours, and the second has the three new ones:

<p><img src="../../../../images/css/reference/images/image-values/material-colours.webp" alt="Two moving cards with light round their edges. The first is cyan, violet and pink. The second, with three colours given in CSS, is mint, teal and pink" width="880"></p>

**A property you leave out keeps the value it starts as.** What you can write depends on what the property is:

| In the shader | Write | Example, and what it does |
|---|---|---|
| a `color` | any CSS colour. The `.shader` file writes what it starts as the same way, such as `= #0dd9ff`, `= gold` or `= rgb(255 215 0)` | `_First gold` makes the first colour gold, and so do `_First #ffd700` and `_First rgb(255 215 0)` |
| a `float` or an `int` | a number | `_Speed 2` sets `_Speed` to `2` |
| a `vec2` | two numbers with a space between | `_Offset 4 8` sets its two numbers to `4` and `8` |
| a `vec4` | four numbers, or a colour | `_Area 0 0 16 16` sets its four numbers |
| a `sampler2D`, which is a picture | [url()](#url) | `_Noise url(textures/noise.png)` gives the shader that picture |

**A value can come from a [CSS variable](../../core/09-reuse-colours-and-sizes-with-variables.md),** so one line
changes many cards. From Java, `card.setVariable("--accent", "#ffd166");` changes this one:

```css
.card {
    --accent: #3ff0b0;
    background-image: material(mymod:neon, _First var(--accent));
}
```

- **A shader can also have [keywords](#switch-parts-of-a-shader-with-keywords),** which CSS sets the same way.
- **If the shader has no property with that name, or the value is the wrong kind,** CrystalGUI leaves out only that
  value and writes a warning in the game's log.
- **If you write a name twice, or a name with no value,** CrystalGUI skips the whole declaration.
- **Every place that takes `material()` takes these values,** such as [mask](masks-and-clipping.md#mask), [filter](filters.md#filter) and [box-shadow](#put-a-material-on-a-box-shadow).

### Switch parts of a shader with keywords

A **keyword** is a switch in a shader that chooses which of its lines are used. One shader file can hold the lines
for stripes and the lines for dots, and a keyword says which of them to use.

The graphics card never sees the lines that weren't chosen. CrystalGUI builds each combination of keywords into a program
of its own, called a **variant** of the shader. The shader below has two keywords with two settings each, so it has four
variants: stripes, dots, pulsing stripes and pulsing dots.

A keyword and a property can both be set from CSS, but they're for different jobs:

| | A property | A keyword |
|---|---|---|
| What it changes | a number, colour or picture that the shader's code reads | which lines of code the shader has |
| Use it for | *how much*: a colour, a speed, a size | *which one*: a shape, or whether an effect is on at all |
| In a transition | the value changes smoothly | it can't be halfway, so CrystalGUI fades from one variant to the other, or switches halfway |
| Cost | none: every value uses the same program | each combination is another variant to build |

This is its shader, then its material:

```glsl
// assets/mymod/shaders/ui/pattern.shader
#domain ui

Keywords {
    SHAPE ("Shape") = STRIPES | DOTS      // a list of choices: the first is used unless CSS picks another
    PULSE ("Pulse", switched)             // on or off: off unless CSS turns it on
}

void surface(in CgUiInput i, inout CgUiSurface s) {
#ifdef SHAPE_DOTS
    float shown = step(length(fract(i.local / 14.0) - 0.5), 0.3);          // a dot in each 14px square
#else
    float shown = step(0.5, fract((i.local.x + i.local.y) / 14.0));        // diagonal stripes
#endif
#ifdef PULSE
    shown *= 0.55 + 0.45 * sin(CG_TIME * 4.0);                             // fade in and out
#endif
    s.color = vec4(i.color.rgb, shown * i.color.a);
    s.premultiplied = false;
}
```

```yaml
# assets/mymod/materials/pattern.yaml
# material(mymod:pattern) in CSS names this file, not the .shader. This file then names the shader.
_v: 1                                  # the version of the file's format
shader: mymod:shaders/ui/pattern.shader
```

Set a keyword the way you set a property, after the material's name, with a comma before each one:

```css
.card {
    background-color: #2b3040;
    background-tint: gold;
    background-image: material(mymod:pattern, SHAPE dots, PULSE on);
}
```

All four cards use that one material. Only the keywords differ:

<p><img src="../../../../images/css/reference/images/image-values/material-keywords.webp" alt="A clip of four dark cards with gold patterns. The first has diagonal stripes. The second has rows of dots. The third has stripes that fade in and out. The fourth has dots that fade in and out" width="880"></p>

There are two kinds of keyword, and CSS can set both:

| In the shader | Write | Example, and what it does |
|---|---|---|
| an on-or-off keyword, such as `GLOW ("Glow")` | its name, then `on` or `off`. It's off unless something turns it on | `GLOW on` turns `GLOW` on |
| a list of choices, such as `SHAPE ("Shape") = STRIPES \| DOTS` | its name and one of its choices. Without it, the first choice is used | `SHAPE dots` picks `DOTS` |

The words in brackets, such as `"Glow"`, are names for people to read.

**`switched` builds a keyword's variants ahead of time.** The shader above writes `PULSE ("Pulse", switched)`. A variant
has to be built before anything can be drawn with it. CrystalGUI builds the variants of lists and `switched` keywords
ahead of time. Any other variant is built the first time something asks for it, so an element can show without the
material for a moment, that once. Add `switched` where that would be noticed, such as a keyword that `:hover` turns on.
Each `switched` keyword doubles how many variants are built ahead, so don't add it everywhere.

- **In the shader, `#ifdef` keeps lines only when a keyword is set.** A choice is named by joining the two words, so
  `SHAPE_DOTS` is set when `SHAPE` is `dots`. `#else` holds the lines for every other case.

### Blend between two sets of values

Both looks come from one material, so a [transition](../motion-and-transitions.md#transition) can blend from one to the
other. These colours change over `0.6s` when the mouse is on the card, and change back when it leaves:

```css
.card {
    background-image: material(mymod:neon);
    transition: background-image 0.6s;
}

.card:hover {
    background-image: material(mymod:neon, _First #3ff0b0, _Second #0f9c88, _Third #ee6ab7);
}
```

<p><img src="../../../../images/css/reference/images/image-values/material-blend.webp" alt="A clip of a card with moving light round its edges. The mouse glides onto it, and its colours blend to mint, teal and pink. The mouse leaves, and they blend back" width="440"></p>

- **Numbers and colours blend.** Changing only a variable that the material uses starts the transition too.
- **Two different materials, or one with another keyword or picture,** fade from one into the other instead.

### Put a material on a box shadow

[box-shadow](../borders/box-shadow.md#box-shadow) draws a soft shadow around an element. You write how far right it goes, how far down, how soft it is and
how much bigger than the element it is. **`material()` takes the place of the colour**: your shader chooses the
shadow's colour, and CrystalGUI keeps its soft edge.

<p><img src="../../../../images/css/reference/images/image-values/material-shadow.webp" alt="A clip of a dark card with a thin gold border, wrapped in crackling cyan and magenta light, with two bright comets chasing each other round it" width="469"></p>

This is its shader, then its material:

```glsl
// assets/mymod/shaders/ui/aura.shader
#domain ui
#include "crystalgraphics:shaders/lib/noise.glsl"

Properties {
    _Inner ("Inner colour", color) = #1af2ff
    _Outer ("Outer colour", color) = #ff1ad9
    _Speed ("Speed", float) = 1
}

void surface(in CgUiInput i, inout CgUiSurface s) {
    float turn = CG_TIME * _Speed * 6.2831853 / 3.36;
    vec2 p = i.local - i.size * 0.5;                                    // from the middle
    float around = atan(p.y, p.x) / 6.2831853;                          // 0 to 1, round the card
    float close = i.distance.w;                                         // 1 beside the card, 0 at the far end

    vec2 drift = vec2(cos(turn), sin(turn)) * 1.6;                      // noise moving in a circle, so it loops
    float noise = fbm4(i.local / 12.0 + drift);
    float arcs = pow(1.0 - abs(noise - fbm4(i.local / 9.0 - drift.yx)), 12.0);    // thin crackling lines
    float tail = fract(around * 2.0 - turn / 6.2831853);                // 0 to 1, twice round the card
    float comet = pow(tail, 4.0) * smoothstep(1.0, 0.9, tail);          // two bright heads with long tails

    // the colour flows round the card, and burns towards white where it is hottest
    vec3 colour = mix(_Outer.rgb, _Inner.rgb, 0.5 + 0.5 * sin(around * 12.566371 - turn + noise * 4.0));
    float hot = pow(close, 5.0) * 0.4 + arcs * 0.45 + comet * close * 0.7;
    colour = colour * (1.15 + comet * 0.6) + hot * 0.55;

    s.color = vec4(colour, clamp(close * 0.9 + comet * 0.9 + arcs, 0.0, 1.0));
    s.premultiplied = false;
}
```

```yaml
# assets/mymod/materials/aura.yaml
# material(mymod:aura) in CSS names this file, not the .shader. This file then names the shader.
_v: 1                                  # the version of the file's format
shader: mymod:shaders/ui/aura.shader
```

```css
.card {
    box-shadow: 0 0 18px 10px material(mymod:aura);
}
```

The card in the picture is also `250px` wide and `150px` tall, with `border: 1px solid #8fefff` and
`background: #22262d`.

- **`i.distance.w` says how close this pixel is to the card:** near `1` beside it, and near `0` at the shadow's far end.
  It makes the glow brightest and hottest next to the card.
- **`arcs` is the crackling lines.** `fbm4` gives each pixel a number that changes smoothly from place to place. Where
  two of those numbers are almost equal, the pixel lights up, and the raised power keeps the line thin. Both move in
  circles, so the pattern repeats without a jump.
- **`comet` is the two bright heads.** `around` goes from `0` to `1` round the card, so `fract` of it, taken twice, rises
  and starts again twice per lap. A high power leaves only a head with a fading tail, and `smoothstep` softens its front.
- **The colour swings between `_Inner` and `_Outer`** as it goes round, with `sin`, and the noise bends where they meet.

Its three properties change the colours and the speed:

<p><img src="../../../../images/css/reference/images/image-values/material-shadow-values.webp" alt="A clip of four cards wrapped in crackling light. The first is cyan and magenta. The second is gold and red. The third is yellow-green and green. The fourth is cyan and magenta and moves three times as fast" width="469"></p>

```css
.card {
    box-shadow: 0 0 18px 10px material(mymod:aura, _Inner #ffe14a, _Outer #ff3a1f);
}
```

A transition blends the properties, and the shadow's lengths too. As the pointer reaches these cards, the colours of one
turn to fire, and the aura of the other grows:

<p><img src="../../../../images/css/reference/images/image-values/material-shadow-change.webp" alt="A clip of two cards. As the pointer reaches the first, its cyan and magenta light turns gold and red. As it reaches the second, a thin rim of light grows into a wide aura. Both turn back when the pointer leaves" width="469"></p>

```css
.colours {
    box-shadow: 0 0 18px 10px material(mymod:aura);
    transition: box-shadow 0.8s;
}

.colours:hover {
    box-shadow: 0 0 18px 10px material(mymod:aura, _Inner #ffe14a, _Outer #ff3a1f);
}

.grows {
    box-shadow: 0 0 6px 2px material(mymod:aura);
    transition: box-shadow 0.8s;
}

.grows:hover {
    box-shadow: 0 0 18px 10px material(mymod:aura);
}
```

**A different material fades in instead.** Two materials have different properties, so there are no values to blend. The
old one fades out as the new one fades in, over the transition's time. Here the shadow's `aura` becomes the `neon` from
earlier as the pointer reaches the card:

<p><img src="../../../../images/css/reference/images/image-values/material-shadow-fade.webp" alt="A clip of a dark card with a thin cyan border. As the pointer reaches it, the crackling cyan and magenta aura round it fades into a soft neon glow of cyan, violet and pink. When the pointer leaves, the aura fades back" width="640"></p>

```css
.card {
    box-shadow: 0 0 18px 10px material(mymod:aura);
    transition: box-shadow 0.8s;
}

.card:hover {
    box-shadow: 0 0 18px 10px material(mymod:neon);
}
```

- **The shadow reaches as far as your four lengths say,** whatever the shader does.
- **Don't write a colour as well.** CrystalGUI skips the whole declaration.
- **A shadow whose material hasn't loaded isn't drawn.**

### What your shader is given

These names connect a shader to your element:

| In the shader | What it is |
|---|---|
| `#domain ui` | the first line, which says this shader draws part of a UI |
| `i.param` | where this pixel is. `i.param.x` goes from `0` at the left edge to `1` at the right edge, and `i.param.y` from `0` at the top to `1` at the bottom |
| `i.size` | the element's width and height in [CSS pixels](../values/units.md#how-big-a-css-pixel-is) |
| `i.local` | where this pixel is, in CSS pixels from the top-left corner |
| `cg_ui_corner_radius(i)` | how round the card's nearest corner is, in CSS pixels: its [border-radius](../borders/borders-and-corners.md#border-radius). It's `0` for a square corner |
| `cg_ui_edge_distance(i)` | how far in from the element's border this pixel is, in CSS pixels, going round its [border-radius](../borders/borders-and-corners.md#border-radius). `cg_ui_edge_distance(i, 20.0)` takes a turn of `20px` instead |
| `CG_TIME` | the time in seconds, which keeps counting. Anything worked out from it moves |
| `i.color` | the element's [background-tint](backgrounds.md#background-tint), white unless you set it. Use it, as all three shaders do, and CSS can tint your material |
| `s.color` | the colour you choose for this pixel: red, green, blue, and how solid it is |
| `s.premultiplied = false` | says you wrote an ordinary colour, whose red, green and blue haven't been scaled by how solid it is. Without this line, CrystalGUI takes them as already scaled |

**To make one of these yours,** change the numbers. Each `vec3` is a colour, and `3.36` is how many seconds the movement
takes to come round, so a bigger number is slower. [Make a number a property](#change-a-material-from-css), and CSS can
change it. For new looks, see
[Where to find more effects](#where-to-find-more-effects).

### Where to find more effects

**Two to try first.** Both are on Godot Shaders, a site of shaders for the Godot game engine. They're **CC0**, which
means you can use them in anything:

| Effect | What you see | Where you might put it |
|---|---|---|
| [Highlight CanvasItem](https://godotshaders.com/shader/highlight-canvasitem/) | a line of light that sweeps across | a button you want players to press |
| [Rectangular selection box](https://godotshaders.com/shader/rectangular-selection-box/) | a dashed border that moves around a rounded rectangle | a card the player has picked |

Other effects on that site can have other licences. Each one says which under its code.

**Pages that teach the maths.** The first four are chapters of The Book of Shaders, and the last two are articles by
Inigo Quilez:

| Page | What it helps you make |
|---|---|
| [Shaping functions](https://thebookofshaders.com/05/) | how sharp or soft an edge is, and how a pulse rises and falls |
| [Shapes](https://thebookofshaders.com/07/) | circles, rectangles and outlines |
| [Patterns](https://thebookofshaders.com/09/) | stripes and tiles |
| [Noise](https://thebookofshaders.com/11/) | uneven, natural movement, such as smoke |
| [2D distance functions](https://iquilezles.org/articles/distfunctions2d/) | borders and glows that follow a shape. A *distance function* says how far each pixel is from a shape's edge, and `sdRoundedBox` is the one for a card with round corners |
| [Palettes](https://iquilezles.org/articles/palettes/) | colours that change smoothly into each other, such as a rainbow border |

The Book of Shaders keeps all rights to its code, so write your own from what it teaches.

**[Shadertoy](https://www.shadertoy.com/) has many more effects to look at, but in a lot of cases those can get pretty advanced.**

**To use code from one of these pages,** put what it does for each pixel inside `surface`, and change these names:

| Their code | Write instead |
|---|---|
| `UV` | `i.param` |
| `fragCoord / iResolution.xy` or `gl_FragCoord.xy / u_resolution.xy` | `vec2(i.param.x, 1.0 - i.param.y)`, because theirs count from the bottom |
| `TIME`, `iTime` or `u_time` | `CG_TIME` |
| `COLOR`, `fragColor` or `gl_FragColor` | `s.color` |
| `uniform float Speed = 0.7;` | `const float Speed = 0.7;`. Remove anything between the name and the `=`, such as `: hint_range(0, 1)` |
| `render_mode blend_premul_alpha;` | nothing, and leave out the `s.premultiplied = false` line too |

An effect that reads `TEXTURE` or a `sampler2D` changes a picture. That takes more than this section shows.

### Loading and limits

- **The game loads your mod's materials while it starts,** so one is normally ready before a player sees it. Until it
  has loaded, nothing is drawn.
- **A picture that you give a material in CSS loads when it's first used,** and the material isn't drawn until it has.
- **If it can't be loaded,** or its shader doesn't have `#domain ui`, nothing is drawn. The game's log has one message,
  such as `[cgui] material(mymod:wash) draws nothing:`, followed by the reason.
- **The element's border is drawn over it,** as over any background.
- **As a [mask](masks-and-clipping.md#mask), a material keeps what its shader draws.** Where the shader draws nothing,
  the element is hidden.
