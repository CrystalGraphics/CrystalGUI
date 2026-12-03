---
title: Backgrounds and images
description: Every value for background colours, gradients, pictures, icons and shapes, and for how items and entities are shown.
sidebar_position: 8
kind: reference
---

# Backgrounds and images

<!-- remake: python tools/studio/studio.py take css/reference/backgrounds-and-images -->

A **background** is what an element draws behind its text and the elements inside it. It can be a colour, such as dark
brown, or an **image**. In CSS, an image can be a picture from a file, an icon, a simple shape or a pattern. It can also
be a **gradient**, which blends from one colour into another. One element can have several images, in front of one
colour.

Without a background, you can see through an element to whatever is behind it. Most elements start without one, but
CrystalGUI gives some of them a background, such as buttons. The last two properties on this page aren't about
backgrounds. They change how Minecraft's own items and entities are shown.

| Property | What it does |
|---|---|
| [background](#background) | sets the colour and the images together |
| [background-color](#background-color) | sets only the colour |
| [background-image](#background-image) | sets only the images, such as gradients, pictures and icons |
| [background-tint](#background-tint) | changes the colours of the images |
| [object-fit](#object-fit) | chooses how big an entity is, and where it goes, in an `EntityView` |
| [cycle-period](#cycle-period) | sets how long an `ItemView` shows each item, if it shows several in turn |

**Every way to make an image** is in the [background-image](#background-image) entry. They all work in
[overlay](overlays-masks-and-clipping.md#overlay) and [outline](borders-corners-and-outlines.md#outline) too. At the
moment, only some of them work in [mask](overlays-masks-and-clipping.md#mask), and its entry says which.

| Image | What it draws |
|---|---|
| [image()](#image) | a picture from a file, or part of one |
| [sprite()](#sprite) | a picture whose corners don't stretch, such as a button or a frame |
| [asset()](#asset) | a named picture from a **sprite sheet**, a file that lists several pictures |
| [icon()](#icon) | an icon from an SVG file |
| [cross-fade()](#cross-fade) | a mix of two images |
| [shape()](#shape) | a simple shape, such as an arrow or a tick |
| [linear-gradient()](#linear-gradient) | colours that blend into each other in a straight line |
| [radial-gradient()](#radial-gradient) | colours that blend into each other from a point outwards |
| [conic-gradient()](#conic-gradient) | colours that blend into each other around a point, like the hands of a clock |
| [grid()](#grid) | a pattern of lines, like squared paper |
| [paint()](#paint) | anything your Java draws |

In the examples, `.card` is an element with other elements inside it.

- **A solid colour** is one you can't see through at all. **A see-through colour** is one you can see at least partly
  through.
- **An angle** is a number and a unit, such as `45deg`. [Units and
  colours](units-and-colours.md#numbers-angles-times-and-shares) lists all the units.

For lengths and colours, see [Units and colours](units-and-colours.md).

---

## background

Sets an element's background colour, its background images, or both.

Each card is in front of a screenshot of Minecraft. You can see through the first card because it doesn't have a
background. The second has a colour. The third has a gradient in front of the colour, and the last has a grid, a
gradient and a colour:

<p><img src="../../../images/css/reference/backgrounds-and-images/background.webp" alt="Four cards with the word Card, in front of a red bridge. You can see through the first one. The second is dark brown. The third fades from gold on the left to dark brown on the right. The last has thin lines like squared paper over a brown gradient" width="744"></p>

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

</details>

```css
.card {
    background: linear-gradient(to right, gold, transparent) #2b2118;
}
```

This draws a gradient in front of dark brown. The gradient is gold on the left, and gets more see-through towards the
right. At the right side, you can only see the brown.

**Values**

Write one or both of these parts, **in either order**, with a space between them:

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Images** | draws one or more images in front of the colour. Use any image from [background-image](#background-image), with commas between them. The first one is in front of the others | there are no images | `background: linear-gradient(gold, tomato)` |
| **Colour** | fills the element behind the images. Use any value from [background-color](#background-color). If you use several images, put the colour beside the **last** one | it's `transparent` | `background: #2b2118` |

To remove the colour and the images, write `background: none`.

Here, the grid is in front of the gradient, and the gradient is in front of the dark brown:

```css
.card {
    background: grid(16px, #ffffff22), linear-gradient(#5c4526, transparent) #2b2118;
}
```

**How it combines:** `background` is a [shorthand](shorthands.md) for `background-image`, `background-color` and
[background-tint](#background-tint). **It always sets all three**, even if you leave a part out. It always sets
`background-tint` back to white, which doesn't change the images.

- **To change only one of them, put its property below `background`.** If it's above, `background` replaces it.
- **You can't use `currentcolor`.**
- **You can't add a size or position** for an image. The [background-image](#background-image) entry says what to use
  instead.

**Default:** there's no background, because the colour is `transparent` and there are no images · **Inherited:** no, but
if an element has no background, you see its container's background behind it · **Animates:** yes.
[background-image](#background-image) says how images change

**Used in:** [Add backgrounds and gradients](../styling/backgrounds-and-gradients.md)

---

## background-color

Fills an element with one colour, behind its images.

The second colour is see-through, so you can still see some of the bridge:

<p><img src="../../../images/css/reference/backgrounds-and-images/background-color.webp" alt="Four cards with the word Card, in front of a red bridge. You can see through the first one. You can see part of the bridge through the second, which is dark brown. The third is solid dark brown, and the last is blue-green" width="744"></p>

```css
.card {
    background-color: #2b211899;
}
```

This fills the card with a see-through dark brown, so you can still see some of what's behind the card.

**Values**

| Value | What it does | Try |
|---|---|---|
| A colour | fills the element with that colour. [Units and colours](units-and-colours.md#colours) has every way to write one | `background-color: gold` |
| `transparent` | removes the colour | `background-color: transparent` |

You can't use `none` or `currentcolor`. A whole number counts as a colour, but it's hard to tell which one.

**How it combines:** CrystalGUI draws the colour first, then the [images](#background-image), then the border. The
contents are in front of all three.

- **Where an image is solid, it hides the colour.**
- **[border-radius](borders-corners-and-outlines.md#border-radius) rounds its corners.**
- **[background-tint](#background-tint) doesn't change this colour.** It only changes the images.
- **[background](#background) sets the colour too**, so put `background-color` below it.

**Default:** `transparent` · **Inherited:** no · **Animates:** yes

**Used in:** [Add backgrounds and gradients](../styling/backgrounds-and-gradients.md)

---

## background-image

Draws one or more images behind an element's contents, such as a gradient, a picture or an icon.

Both cards have the same two images, in a different order. **The first image is in front.** In the second card, the
gradient is solid, so it hides the grid:

<p><img src="../../../images/css/reference/backgrounds-and-images/background-image.webp" alt="Two cards. The first has dark lines in front of a gold and orange-red gradient. The second only shows the gradient" width="368"></p>

```css
.card {
    background-image: linear-gradient(to bottom, #5c4526, #2b2118);
}
```

This is a gradient. The top of the card is brown, and gradually gets darker towards the bottom.

**Values**

`none` removes the images. Otherwise, use one or more of the images below. **To use several, put commas between them.
The first one is in front**, and each one after it is behind the one before. Icons and shapes keep their own
proportions. Every other image fills the whole element.

You can also use one colour, as a hex colour or with `rgb()`, but not a colour name. To fill an element with a colour,
use [background-color](#background-color) instead.

---

### image()

Draws a picture from a file, or part of one. It stretches to fill the element:

```css
.card {
    background-image: image("mymod:textures/gui/scroll.png");
}
```

**The path comes first,** in quotes. `"mymod:textures/gui/scroll.png"` is the file
`src/main/resources/assets/mymod/textures/gui/scroll.png` in your mod. After the path, you can add any of these, **in
any order**, with commas between them:

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Area** (optional) | uses only part of the picture. Write `"x y width height"`, in the picture's pixels. `x` and `y` are where the area's top-left corner is, counted across and down from the picture's top-left corner. [Use part of a picture](#use-part-of-a-picture) shows them on a picture | it uses the whole picture | `image("mymod:textures/gui/scroll.png", "0 16 32 16")` |
| **Picture size** (optional) | `"width height"`: the size of the picture you measured your area on. You only need it if a resource pack might replace the picture with a bigger one. [Keep the right area in a bigger picture](#keep-the-right-area-in-a-bigger-picture) shows why | the area counts the pixels of the file it finds | `image("mymod:textures/gui/scroll.png", "0 16 32 16", "64 64")` |
| **Tint** (optional) | changes the picture's colours, like [background-tint](#background-tint) | the colours don't change | `image("mymod:textures/gui/scroll.png", #c9a15a)` |

- **CrystalGUI tells the area and the picture size apart by how many numbers they have:** four is an area, and two is a
  picture size.
- **Don't put units in them.** Write `"0 16 32 16"`, not `"0px 16px 32px 16px"`.
- **Each pixel keeps its sharp edges,** even when the picture is much bigger than its file. That suits Minecraft's pixel
  art.
- **If CrystalGUI can't find the picture,** it draws a purple and black checkerboard. Check the path, including the
  folders and capital letters.

#### Use part of a picture

`scroll.png` is 64 pixels wide and 64 pixels tall. Here it is four times as big as its file, with a line every 16 of its
pixels. The numbers along the edges count its pixels from its top-left corner:

<p><img src="../../../images/css/reference/backgrounds-and-images/image-area.webp" alt="The treasure map enlarged, with lines that divide it into four rows of four squares. The numbers 0, 16, 32, 48 and 64 run along its top and left edges. An orange-red outline covers the two left squares of the second row, which hold two trees and a mountain" width="324"></p>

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

<p><img src="../../../images/css/reference/backgrounds-and-images/image.webp" alt="Four square pictures of a treasure map. The first shows the whole scroll. The second only shows two trees and a mountain from its left side, stretched taller. The third shows the whole scroll in darker, browner colours. The fourth shows the same trees and mountain as the second, in those colours" width="608"></p>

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

#### Keep the right area in a bigger picture

A resource pack can replace your picture with a more detailed version. `big-scroll.png` is the same map with twice as
many pixels across and down, so it's 128 pixels wide and 128 tall. Here it is twice as big as its file, so it's the same
size as the map above. The numbers along its edges count its own pixels:

<p><img src="../../../images/css/reference/backgrounds-and-images/image-size-map.webp" alt="The bigger treasure map, with the same four rows of four squares. The numbers along its edges are 0, 32, 64, 96 and 128. A small orange-red outline covers the bottom half of the top-left square, at the paper's edge. A gold outline covers the two left squares of the second row, which hold two trees and a mountain" width="324"></p>

Your area still says `"0 16 32 16"`, which you measured on the 64-pixel map. **Without a picture size, CrystalGUI counts
the pixels of the file it finds,** so it uses the small orange-red area, at the edge of the paper. **`"64 64"` says that
your numbers count the pixels of a picture 64 wide and 64 tall.** This file is twice as big as that, so CrystalGUI
doubles every number. It uses the gold area, which is the same part of the map as before:

<p><img src="../../../images/css/reference/backgrounds-and-images/image-size.webp" alt="Two square pictures from the bigger map. Without a picture size, the first only shows the edge of the paper. With it, the second shows the two trees and the mountain" width="648"></p>

If the file is the same size as your picture size, nothing changes. So you can add a picture size before anyone makes a
bigger version.

---

### sprite()

Draws a picture that can fit an element of any size, **without stretching its corners**. Use it for buttons, panels and
frames.

The examples here all use `panel.png`, a file 32 pixels wide and 16 pixels tall. It holds two pictures side by side: a
panel on the left, and a button on the right. Here it is as it is, eight times as big, with its pixels counted along the
top and the left:

<p><img src="../../../images/css/reference/backgrounds-and-images/sprite-png.webp" alt="panel.png enlarged. Its left half is a dark square panel with a gold corner in each corner and brown stripes along its sides. Its right half is a gold button with a dark strip along its bottom. The numbers 0, 8, 16, 24 and 32 run along its top, and 0, 8 and 16 down its left" width="324"></p>

CrystalGUI cuts a picture into nine pieces, like a noughts-and-crosses board, then puts each piece in the element.
Here are the nine pieces of the panel, numbered, in `panel.png` and in an element `36px` wide and `22px` tall. Both are
eight times as big as they really are, and the orange-red lines are the cuts:

<p><img src="../../../images/css/reference/backgrounds-and-images/sprite-nine.webp" alt="On the left, a small square panel with gold corners, cut by two lines across and two lines down into nine numbered pieces. On the right, the same nine pieces in a wider and taller element. Corners 1, 3, 7 and 9 are the same size as on the left. Sides 2 and 8 are stretched wider, sides 4 and 6 are stretched taller, and the middle, 5, is stretched both ways" width="528"></p>

- **The corners, 1, 3, 7 and 9,** go in the element's corners as they are, so they always stay the same size.
- **The top and bottom sides, 2 and 8,** stretch left and right. **The left and right sides, 4 and 6,** stretch up and
  down.
- **The middle, 5,** stretches in both directions to fill the rest.

Both cards use the panel from `panel.png`. `image()` stretches all of it, so the corners look squashed. With `sprite()`,
**the corners keep their shape**, and only the sides and middle stretch. Both cards are **shown at twice their real
size**:

<p><img src="../../../images/css/reference/backgrounds-and-images/sprite.webp" alt="Two wide panels made from the same small picture, with gold corners. In the first, the gold corners are stretched wide. In the second, they're small and square, and only the sides and middle are stretched" width="608"></p>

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

<p><img src="../../../images/css/reference/backgrounds-and-images/sprite-file.webp" alt="panel.png enlarged: a dark panel with gold corners fills its left half, and a gold button with a dark strip along its bottom fills its right half. An orange-red outline goes around the panel, labelled The panel: 0 0 16 16. A gold outline goes around the button, labelled The button: 16 0 16 16" width="304"></p>

So the CSS above uses the panel: `"0 0 16 16"` starts at the file's top-left corner, and is 16 pixels wide and 16 tall.
Then `"4 4 4 4"` cuts 4 pixels in from each of the panel's edges. Those are the orange-red lines in the picture of the
nine pieces.

- **In the element, each pixel of a side or a corner is `1px`.** So the panel's corners are always `4px` wide and `4px`
  tall, whatever the element's size.
- **The sides start at the left:** left, top, right, bottom. That isn't the order `margin` and `padding` use, which
  start at the top.
- **If your file holds only one picture,** the area is the whole file, such as `"0 0 16 16"` for a file 16 pixels wide
  and 16 tall.
- **You can't add a tint inside `sprite()`.** Use [background-tint](#background-tint) instead.

#### Choose sides that fit your picture

**Put each cut just past the part of the picture that mustn't stretch.** The button's top 2 rows of pixels are a dark
edge and a light line, and its bottom 6 rows are its dark strip and the dark edge below it. Here's the button with two
sets of sides, eight times as big as the file:

<p><img src="../../../images/css/reference/backgrounds-and-images/sprite-cuts.webp" alt="The button enlarged twice, each with orange-red lines 4 pixels in from its left and right. In the first, with sides 4 4 4 4, the bottom line is 4 pixels up, so it cuts through the dark strip. In the second, with sides 4 2 4 6, the top line is 2 pixels down and the bottom line is 6 pixels up, so the whole dark strip is below it" width="340"></p>

With `"4 4 4 4"`, the bottom cut goes through the strip, so the strip's top two rows are in the middle. With
`"4 2 4 6"`, the top side is 2 pixels tall and the bottom side is 6, so the edge, the line and the whole strip are in
the sides. Here are both in a wide card. In the first, the middle stretches the top of the strip, so the strip is too
tall. In the second, it stays the same height. Both cards are **shown at twice their real size**:

<p><img src="../../../images/css/reference/backgrounds-and-images/sprite-sides.webp" alt="Two gold buttons with a dark strip along the bottom. In the first, part of the strip is stretched, so it's too tall. In the second, the strip is the right height" width="608"></p>

#### Add a picture size or a repeat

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

<p><img src="../../../images/css/reference/backgrounds-and-images/sprite-repeat.webp" alt="Six panels with gold corners and striped sides. stretch makes the stripes and the marks in the middle longer. repeat makes lots of copies at their own size, and cuts some off. round makes a whole number of copies that fit. space leaves gaps between whole copies. With repeat stretch, all four sides repeat, and the marks in the middle repeat across and stretch up and down. With stretch repeat, the sides look the same, but the marks stretch across and repeat up and down" width="608"></p>

---

### asset()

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

<p><img src="../../../images/css/reference/backgrounds-and-images/asset-sheet.webp" alt="theme.png enlarged: a panel with gold corners fills its left half, and a green gem sits in the top left of its right half. An orange-red outline goes around the whole panel, which is the area [0, 0, 16, 16]. A gold outline goes around the gem, which is the area [16, 0, 8, 8]" width="304"></p>

The first two cards use those two pictures. The last card uses CrystalGUI's own sheet:

<p><img src="../../../images/css/reference/backgrounds-and-images/asset.webp" alt="Three cards. The first is a panel with gold corners. The second is a green gem that's stretched wide. The last is one of Ore's grey Minecraft buttons" width="724"></p>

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

<p><img src="../../../images/css/reference/backgrounds-and-images/asset-fields.webp" alt="Seven cards made from the same panel picture. With only sprite, all of it is stretched. With border, its corners stay small. With borderScale 3, the corners are three times bigger. With fillCenter false, the middle is see-through. With repeat, whole copies of the panel fill the card. repeat-x makes one stretched row of copies, and repeat-y makes one stretched column" width="608"></p>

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

### icon()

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

<p><img src="../../../images/css/reference/backgrounds-and-images/icon.webp" alt="Four icons. The first is a white bin. The second is a potion in a white bottle, with purple inside. In the third, the bottle is gold, but it's still purple inside. The fourth is all gold" width="480"></p>

- **An icon can have a second version for dark themes.** Give it the same name with `_dark` at the end. With
  `sword.svg` and `sword_dark.svg`, `icon("mymod:sword")` uses the second one in dark themes, and the first one in light
  themes. If there's only `sword.svg`, every theme uses it.
  Both cards use `icon("mymod:sword")`. The first is in Crystal Light, and the second is in Crystal Dark:

  <p><img src="../../../images/css/reference/backgrounds-and-images/icon-theme.webp" alt="The same sword icon twice. In a light theme, its blade is dark grey on a white background. In a dark theme, its blade is very pale blue on a dark background" width="368"></p>

- **At the moment, icons don't use the element's [color](text-fonts-and-effects.md#color) in a background.** Parts that use
  `currentColor` are white, unless you choose a colour in `icon()` or with [background-tint](#background-tint). In
  [overlay](overlays-masks-and-clipping.md#overlay), an icon with no colour of its own does use the element's `color`.
- **If CrystalGUI can't find the file, or can't draw it,** it skips the whole line. The log has the same message as for
  any other value it can't use, which is explained at the end of [background-image](#background-image).

---

### cross-fade()

Mixes two images, so you see one picture fading into another. Write the first image and how much of it to use, then a
comma and the second image:

```css
.card {
    background-image: cross-fade(image("mymod:textures/gui/badge.png") 30%, image("mymod:textures/gui/scroll.png"));
}
```

These examples mix two pictures: `badge.png`, a blue shield with a gold star, 32 pixels wide and 32 tall, and the
treasure map from [image()](#image). The percentage says how much of the badge to use, and the map makes up the rest.
With `0%` you only see the map, and with `100%` you only see the badge, each as it is:

<p><img src="../../../images/css/reference/backgrounds-and-images/cross-fade.webp" alt="Four square cards. With 0%, you only see the treasure map. With 30%, you mostly see the map, with a faint blue shield and gold star. With 70%, you mostly see the shield and star, with a faint map. With 100%, you only see the blue shield and its gold star" width="687"></p>

| Part | What it does | Try |
|---|---|---|
| **The first image and its amount** | any image on this page, then how much of it to use. `0%` uses only the second image, and `100%` uses only the first. You have to write the percentage | `cross-fade(shape("plus") 25%, shape("cross"))` |
| **The second image** | any image on this page. It makes up the rest, so don't give it a percentage | `cross-fade(image("mymod:textures/gui/badge.png") 50%, image("mymod:textures/gui/scroll.png"))` |

**Where both images are solid, so is the mix.** You can only see through it where one of the images is see-through. In
the `70%` card, the badge has no pixels around the bottom of the shield, so only the map's 30% is there: that part of
the map is faint, and the dark background shows through.

To use one colour as an image, write a hex colour or `rgb()`, not a colour name.

**A [transition](motion-and-transitions.md#transition) can fade one picture into another for you.** When
`background-image` changes from one picture to another, CrystalGUI draws a cross-fade between them, and changes its
percentage as the transition runs. In this clip, the card starts with the badge. While the mouse is over it, its
`background-image` changes to the map, so the badge fades into the map. When the mouse leaves, the map fades back into
the badge:

<p><img src="../../../images/css/reference/backgrounds-and-images/cross-fade-change.webp" alt="A clip of the mouse moving onto a square card that shows the blue badge. Over two seconds, the badge fades out as the treasure map fades in, with both showing at once halfway through. When the mouse moves away, the map fades back into the badge" width="236"></p>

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
[background-image](#background-image) shows:

<p><img src="../../../images/css/reference/backgrounds-and-images/cross-fade-gradients.webp" alt="A clip of the mouse moving onto a card with a gold and orange-red gradient from top to bottom, then away. The gradient fades out as one that's dark blue on its left half and blue-green on its right fades in, then fades back when the mouse leaves" width="236"></p>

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

### shape()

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

<p><img src="../../../images/css/reference/backgrounds-and-images/shape.webp" alt="All 16 shapes: four chevrons, four triangles, four arrows, a tick, an X, a plus and a minus. Each chevron, triangle and arrow points in the direction in its name" width="460"></p>

You can't add a shape of your own to this list. Use [icon()](#icon) for a picture of your own, or [paint()](#paint)
to draw one in Java.

**At the moment, shapes don't use the element's [color](text-fonts-and-effects.md#color) in a background.** They're white,
unless you change [background-tint](#background-tint). In [overlay](overlays-masks-and-clipping.md#overlay), they do
use the element's `color` .

---

### linear-gradient()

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

#### A direction says where the gradient ends

Each gradient starts gold and ends orange-red:

<p><img src="../../../images/css/reference/backgrounds-and-images/linear-gradient-direction.webp" alt="Eight cards that go from gold to orange-red: to the top, right, bottom and left sides, then to the top right, bottom right, bottom left and top left corners" width="744"></p>

#### A bigger angle turns the gradient clockwise

`0deg` goes up, and `90deg` goes right. `45deg` is halfway between them, and `-45deg` turns the other way. Each of these
gradients starts gold and ends dark blue:

<p><img src="../../../images/css/reference/backgrounds-and-images/linear-gradient-angle.webp" alt="Four cards that go from gold to dark blue. With 0deg, it goes up. With 45deg, it goes up and to the right. With 90deg, it goes right. With -45deg, it goes up and to the left" width="744"></p>

#### Colours can have positions, sharp lines and see-through parts

The first gradient has three colours. The second has plain gold up to 20%, and plain orange-red from 80%. In the third,
both colours are at 50%, so there's a sharp line between them. The last one fades out, so you can see the bridge on its
right side:

<p><img src="../../../images/css/reference/backgrounds-and-images/linear-gradient-colours.webp" alt="Four cards. The first goes from gold to orange-red, then dark blue. The second has plain strips of gold and orange-red at its sides, and blends between them. The third is gold on its left half and orange-red on its right half, with a sharp line between them. The last is gold on the left, and fades out until you can see the bridge on the right" width="744"></p>

---

### radial-gradient()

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

#### A shape, and colours with positions

The first gradient has no shape, so it's an oval. The second is a circle. The last two have positions after their
colours. In the last one, both colours are at 50%, so there's a sharp line between them:

<p><img src="../../../images/css/reference/backgrounds-and-images/radial-gradient-shape.webp" alt="Four cards that are gold in the middle and dark blue around it. The first is an oval blend, and the second is a circle. The third has a bigger area of plain gold in the middle. The last is a gold oval with a sharp edge, on dark blue" width="744"></p>

#### The size says how far the gradient goes

Each gradient starts at the same point, above and to the left of the middle. The first four are circles, and the next
two are ovals. The last two have one length, then a length and a percentage:

<p><img src="../../../images/css/reference/backgrounds-and-images/radial-gradient-size.webp" alt="Eight cards with gold that blends into dark blue from a point above and to the left of the middle. The first four are circles, and the gold spreads further or less far, depending on which side or corner they reach. The next two are ovals. The last two are a small circle, and a wide, flat oval" width="744"></p>

#### The position says where the gradient starts

Each gradient is gold where it starts:

<p><img src="../../../images/css/reference/backgrounds-and-images/radial-gradient-position.webp" alt="Four cards with a gold circle that blends into dark blue. The first starts at the middle of the left side, and the second at the middle of the bottom. The third starts in the top right corner. The last starts above and to the left of the middle" width="744"></p>

---

### conic-gradient()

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

#### The start and the position turn it and move it

Each gradient goes around from gold to orange-red, then dark blue, and back to gold:

<p><img src="../../../images/css/reference/backgrounds-and-images/conic-gradient-start.webp" alt="Four cards with colours that go around a point, from gold to orange-red, dark blue and back to gold. In the first, gold is straight up from the middle. In the second, it's to the right. In the third and fourth, the point is near the top left corner, and gold is straight up from it, then to the right of it" width="744"></p>

#### Colours can have positions and sharp lines

The first gradient only has two colours, so there's a sharp line where dark blue meets gold. The second goes back to
gold, so there isn't one. The last two have sharp lines between all their colours:

<p><img src="../../../images/css/reference/backgrounds-and-images/conic-gradient-colours.webp" alt="Four cards with colours that go around the middle. The first goes from gold to dark blue, with a sharp line straight up from the middle. The second goes from gold to dark blue and back, with no sharp line. The third is a gold quarter at the top right, and the rest is dark brown. The last has a gold quarter, then an orange-red quarter, then dark blue for the other half" width="744"></p>

---

### grid()

Draws a pattern of lines, like squared paper. You can see through the spaces between the lines. Write these parts inside
the brackets, with commas between them:

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Spacing** | sets the size of each square. Use two lengths, with a space between them, to make rectangles: the first is their width, and the second is their height | you have to write it | `grid(16px 8px, #ffffff22)` |
| **Colour** | sets the colour of the lines | you have to write it | `grid(16px, gold)` |
| **Line width** (optional) | sets how thick the lines are | it's `1px` | `grid(16px, gold, 2px)` |

The first grid has squares. The second has rectangles, the third has thicker lines, and the last has see-through white
lines. You can see the bridge through all the gaps:

<p><img src="../../../images/css/reference/backgrounds-and-images/grid.webp" alt="Four cards with grids in front of a red bridge. The first has thin gold lines that make squares. The second has wide, short rectangles. The third has thicker gold lines. The last has see-through white lines" width="744"></p>

Write all the lengths in `px`. You can leave out the unit. They can't use `%` or `em`. Each spacing has to be more
than `0`, and the line width can't be negative. With a line width of `0`, there are no lines.

---

### paint()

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

Here are the stripes in two colours. [background-tint](#background-tint) is the `colour` in the Java:

<p><img src="../../../images/css/reference/backgrounds-and-images/paint.webp" alt="Two cards in front of a red bridge, with upright stripes and gaps between them. The first card's stripes are brown, and the second card's are gold. You can see the bridge through the gaps" width="368"></p>

- **The top-left corner of the element is `0, 0`.** `width` and `height` are the element's size.
- **`colour` is [background-tint](#background-tint) in a background.** In
  [overlay](overlays-masks-and-clipping.md#overlay), it's white.
- **Register it once, in your mod's client code.** CrystalGUI can call it many times a frame, so don't make new objects
  in it.
- **If nothing has registered that name,** CrystalGUI draws nothing, and the log doesn't mention it. If you register it
  later, it appears the next time CrystalGUI draws the element.

---

### How the images combine, and how they change

**How it combines:** CrystalGUI draws the images in front of [background-color](#background-color), but behind the
border and the contents.

- **At the moment, you can't choose the size or position of a background image, or repeat it.** `background-size` ,
  `background-position` and `background-repeat` don't work. For a picture that keeps its shape, use
  [overlay](overlays-masks-and-clipping.md#overlay), which has
  [overlay-size](overlays-masks-and-clipping.md#overlay-size) and
  [overlay-position](overlays-masks-and-clipping.md#overlay-position). It's drawn in front of the contents, instead of
  behind them. To repeat a picture, use [sprite()](#sprite).
- **[border-radius](borders-corners-and-outlines.md#border-radius) rounds the corners of the images,** except for
  icons, shapes and `paint()` . Those can be drawn past the round corners.
- **The border is drawn in front of the images, so a thick border hides their edges.** At the moment, a see-through
  border can hide them too. The [border](borders-corners-and-outlines.md#border) entry says what you see instead.
- **If CrystalGUI can't use one of the images, it skips the whole line.** The log has a message that ends with
  `which the property does not take — skipping declaration`. It starts with the stylesheet's name and the number of the
  line where the rule starts, such as `mymod:quests:12`. `url()` doesn't work here, so use [image()](#image).
- **[background](#background) sets the images too**, so put `background-image` below it.

**Default:** `none` · **Inherited:** no · **Animates:** yes

How the images change depends on what they are:

| From | To | What happens |
|---|---|---|
| a gradient | another gradient with the same direction and number of colours | the colours and their positions change gradually. For radial gradients, the shape, size and position have to match instead of the direction |
| a hex colour or `rgb()` | another hex colour or `rgb()` | it changes gradually |
| any other image, or `none` | a different image, or `none` | the first fades out while the second fades in |

In this clip, each card starts with the same gradient, and the label is the CSS for while the mouse is over the card. In
the first, the colours change. In the second, the gradient fades out while the treasure map from [image()](#image)
fades in. In the third, the gradient fades out:

<p><img src="../../../images/css/reference/backgrounds-and-images/background-image-change.webp" alt="A clip of the mouse moving onto three cards with a gold and orange-red gradient, then away. The first card's colours gradually change to dark blue and blue-green. The second fades into a picture of a treasure map. The third fades out completely. They all go back when the mouse leaves" width="724"></p>

<details>
<summary>The rest of the CSS in this clip</summary>

All three cards have this CSS:

```css
.card {
    width: 100px;
    height: 60px;
    border-radius: 8px;
    background-image: linear-gradient(gold, tomato);
    transition: background-image 1s;
}
```

</details>

**Used in:** [Add backgrounds and gradients](../styling/backgrounds-and-gradients.md), [Use images and Minecraft's
sprites](../styling/images-and-sprites.md) and [Add icons](../styling/icons.md)

---

## background-tint

Changes the colours of an element's background images. It works like looking at them through coloured glass.

The card has a picture of a cottage. Grey makes it darker. Gold has no blue in it, so it removes all of the picture's
blue. The see-through colour makes the picture see-through:

<p><img src="../../../images/css/reference/backgrounds-and-images/background-tint.webp" alt="Four pictures of a cottage, in front of a red bridge. The first has its usual colours. The second is darker. The third is yellower. You can see the bridge through the last one" width="744"></p>

```css
.card {
    background-image: asset("crystalgui:ore", "button");
}

.card:hover {
    background-tint: #bbbbbb;
}
```

The card has Ore's button picture. While players point at the card, the picture is darker. You don't need a second,
darker version of it.

**Values**

| Value | What it does | Try |
|---|---|---|
| White | doesn't change the images | `background-tint: white` |
| A grey | makes the images darker. Black makes them completely black | `background-tint: #888888` |
| Another colour | keeps the red, green and blue that the colour has, and reduces the rest. For example, `red` removes all the green and blue | `background-tint: gold` |
| A see-through colour | also makes the images more see-through | `background-tint: #ffffff80` |

A tint can't make an image brighter. You can use any colour except `currentcolor`. You can't use `none`, so use `white`
to remove a tint.

**How it combines:** CrystalGUI multiplies each colour in the images by the tint.

- **It changes every image in the list,** but not [background-color](#background-color).
- **In an icon, it only changes the parts that use `currentColor`.** If you use `monochrome`, it changes the whole icon.
- **At the moment, it's also the colour of any [shape()](#shape),** because shapes in a background don't use the
  element's `color`. A [paint()](#paint) gets it as its `colour`.
- **Here's what that means for each kind.** In these cards, the tint turns the bottle and the shape orange-red. It
  doesn't change what's in the bottle, or the blue `background-color`:

  <p><img src="../../../images/css/reference/backgrounds-and-images/background-tint-kinds.webp" alt="Three cards. The first has an orange-red bottle with purple inside. The second has an orange-red tick. The third has an orange-red tick on a blue background" width="724"></p>

- **[background](#background) sets it back to white**, so put `background-tint` below it.

**Default:** white (`#ffffff`) · **Inherited:** no · **Animates:** yes

**Used in:** [Use images and Minecraft's sprites](../styling/images-and-sprites.md)

---

## object-fit

Chooses the size and position of the entity in an `EntityView`. An `EntityView` shows a player, mob or other entity from
Minecraft.

`fill` makes the villager nine tenths as tall as the view. `none` draws each block of their height as `30px`, so they're
smaller here:

<p><img src="../../../images/css/reference/backgrounds-and-images/object-fit.webp" alt="Two dark rectangles with a villager in each. With fill, the villager is almost as tall as the rectangle. With none, they're much smaller, and lower down" width="368"></p>

<details>
<summary>The rest of the CSS in this picture</summary>

Both `EntityView`s show a villager, and have this CSS too:

```css
entityview {
    width: 100px;
    height: 110px;
    background: #14161a;
}
```

</details>

```css
entityview {
    object-fit: none;
}
```

This draws every block of the entity's height as `30px`, and puts the entity where Minecraft's inventory would put the
player. That position depends on the Minecraft version, because the inventory changed in 1.20.2. If your app uses
Minecraft's *GUI Scale*, with `.screen(s -> s.gameScale())`, a player is the same size as in the inventory.

**Values**

| Value | What it does | Try |
|---|---|---|
| `fill`, `contain`, `cover` | make the entity nine tenths as tall as the element, and put it in the middle. All three do the same | `object-fit: fill` |
| `none` | draws each block of the entity's height as `30px`, and puts it where Minecraft's inventory would put the player | `object-fit: none` |

**How it combines:** only an `EntityView` uses `object-fit`. It has no effect on other elements, such as an `ItemView`,
or on a background image. The entity is always cut off at the element's edges.

- **If the entity follows the mouse, `none` also changes the point it looks from.** It uses the same point as
  Minecraft's inventory.

**Default:** `fill` · **Inherited:** no · **Animates:** no

**Used in:** [Use images and Minecraft's sprites](../styling/images-and-sprites.md)

---

## cycle-period

Sets how many seconds an `ItemView` shows each item, if it shows several in turn. An `ItemSlot` is a kind of `ItemView`,
so this works on it too.

```css
itemview {
    cycle-period: 2;
}
```

Your Java can give an `ItemView` several items, such as every kind of planks:

```java
ItemView planks = new ItemView(CgIngredient.tag("#minecraft:planks"));
```

`ItemView` is in `com.crystalgui.widget.game`, and `CgIngredient` is in `com.crystalgraphics.mc.item`. With this CSS,
the `ItemView` shows each kind of planks for two seconds, then starts again.

In this clip, both `ItemView`s show every kind of planks. The second one's `cycle-period` is half as long, so it changes
twice as often:

<p><img src="../../../images/css/reference/backgrounds-and-images/cycle-period.webp" alt="A clip of two items. Both are planks, and change to another kind of planks in turn. The second changes twice as often as the first" width="313"></p>

<details>
<summary>The rest of the CSS in this clip</summary>

Both `ItemView`s have this CSS:

```css
itemview {
    width: 48px;
    height: 48px;
}
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| A number | sets how many seconds each item is shown. Anything below `0.05` counts as `0.05` | `cycle-period: 0.5` |

**Don't write a unit.** `2s` doesn't work.

**How it combines:** `cycle-period` has no effect on an `ItemView` that only shows one item.

- **If several `ItemView`s have the same `cycle-period`, they all change at the same moment.**
- **Set it on the `ItemView` or `ItemSlot` itself.** Neither of them inherits it. CrystalGUI's default CSS rules, called
  **built-in styles**, also set it to `1` on both.
- **A rule for `itemview` doesn't choose an `ItemSlot`,** because its type is `itemslot`. To change both, use
  `itemview, itemslot`.

**Default:** `1` · **Inherited:** no · **Animates:** no

**Used in:** [Use images and Minecraft's sprites](../styling/images-and-sprites.md)
