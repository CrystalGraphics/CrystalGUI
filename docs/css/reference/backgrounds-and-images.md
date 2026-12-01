---
title: Backgrounds and images
description: Every value for background colours, gradients, pictures, icons and shapes, and for how items and entities are shown.
sidebar_position: 8
kind: reference
---

# Backgrounds and images

A **background** is what an element draws behind its text and the elements inside it. It can be a colour, such as dark
brown, or an **image**. In CSS, an image can be a picture from a file, an icon, a simple shape or a pattern. It can also
be a **gradient**, which blends from one colour into another. One element can have several images, in front of one
colour.

Without a background, you can see through an element to whatever is behind it. Most elements start without one, but
CrystalGUI gives some of them a background, such as buttons. The last two properties on this page aren't about
backgrounds. They change how Minecraft's own items and entities are shown.

| Property | What it does |
|---|---|
| [`background`](#background) | sets the colour and the images together |
| [`background-color`](#background-color) | sets only the colour |
| [`background-image`](#background-image) | sets only the images, such as gradients, pictures and icons |
| [`background-tint`](#background-tint) | changes the colours of the images |
| [`object-fit`](#object-fit) | chooses how big an entity is, and where it goes, in an `EntityView` |
| [`cycle-period`](#cycle-period) | sets how long an `ItemView` shows each item, if it shows several in turn |

**Every way to make an image** is in the [`background-image`](#background-image) entry. They all work in
[`overlay`](overlays-and-masks.md#overlay) and [`outline`](borders-and-corners.md#outline) too. At the moment, only some
of them work in [`mask`](overlays-and-masks.md#mask), and its entry says which.

| Image | What it draws |
|---|---|
| [`linear-gradient()`](#linear-gradient) | colours that blend into each other in a straight line |
| [`radial-gradient()`](#radial-gradient) | colours that blend into each other from a point outwards |
| [`image()`](#image) | a picture from a file, or part of one |
| [`sprite()`](#sprite) | a picture whose corners don't stretch, such as a button or a frame |
| [`asset()`](#asset) | a named picture from a **sprite sheet**, a file that lists several pictures |
| [`icon()`](#icon) | an icon from an SVG file |
| [`shape()`](#shape) | a simple shape, such as an arrow or a tick |
| [`grid()`](#grid) | a pattern of lines, like squared paper |
| [`paint()`](#paint) | anything your Java draws |
| [`cross-fade()`](#cross-fade) | a mix of two images |

In the examples, `.card` is an element with other elements inside it.

- **A solid colour** is one you can't see through at all. **A see-through colour** is one you can see at least partly
  through.
- **An angle** is a number and a unit, such as `45deg`. [Units and
  colours](units-and-colours.md#numbers-angles-times-and-shares) lists all the units.

For lengths and colours, see [Units and colours](units-and-colours.md).

## background

Sets an element's background colour, its background images, or both.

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
| **Images** | draws one or more images in front of the colour. Use any image from [`background-image`](#background-image), with commas between them. The first one is in front of the others | there are no images | `background: linear-gradient(gold, tomato)` |
| **Colour** | fills the element behind the images. Use any value from [`background-color`](#background-color). If you use several images, put the colour beside the **last** one | it's `transparent` | `background: #2b2118` |

To remove the colour and the images, write `background: none`.

Here, the grid is in front of the gradient, and the gradient is in front of the dark brown:

```css
.card {
    background: grid(16px, #ffffff22), linear-gradient(#5c4526, transparent) #2b2118;
}
```

**How it combines:** `background` is a [shorthand](shorthands.md) for `background-image`, `background-color` and
[`background-tint`](#background-tint). **It always sets all three**, even if you leave a part out. It always sets
`background-tint` back to white, which doesn't change the images.

- **To change only one of them, put its property below `background`.** If it's above, `background` replaces it.
- **You can't use `currentcolor`.**
- **You can't add a size or position** for an image. The [`background-image`](#background-image) entry says what to use
  instead.

**Default:** there's no background, because the colour is `transparent` and there are no images · **Inherited:** no, but
if an element has no background, you see its container's background behind it · **Animates:** yes.
[`background-image`](#background-image) says how images change

**Used in:** [Add backgrounds and gradients](../styling/backgrounds-and-gradients.md)

## background-color

Fills an element with one colour, behind its images.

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
- **[`border-radius`](borders-and-corners.md#border-radius) rounds its corners.**
- **[`background-tint`](#background-tint) doesn't change this colour.** It only changes the images.
- **[`background`](#background) sets the colour too**, so put `background-color` below it.

**Default:** `transparent` · **Inherited:** no · **Animates:** yes

**Used in:** [Add backgrounds and gradients](../styling/backgrounds-and-gradients.md)

## background-image

Draws one or more images behind an element's contents, such as a gradient, a picture or an icon.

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
use [`background-color`](#background-color) instead.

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

### radial-gradient()

Blends colours into each other from a point outwards, like the light around a torch. You can change its shape, its size
and where it starts. **Put spaces between those parts, then a comma before the colours:**

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Shape** (optional) | `circle` goes the same distance in every direction. `ellipse` is an oval | it's an `ellipse`. If the size is one length, it's a `circle` | `radial-gradient(circle, gold, tomato)` |
| **Size** (optional) | says how far it is from the starting point to `100%` | it's `farthest-corner` | `radial-gradient(closest-side, gold, tomato)` |
| **Position** (optional) | `at`, then the starting point. Put this after the shape and size | it starts in the middle | `radial-gradient(circle at top left, gold, tomato)` |
| **Colours** | the same as in [`linear-gradient()`](#linear-gradient). The first colour is at the starting point | the same as in `linear-gradient()` | `radial-gradient(gold 30%, tomato)` |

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

At the moment, CrystalGUI doesn't have `conic-gradient()`, `repeating-linear-gradient()` or
`repeating-radial-gradient()`.

### image()

Draws a picture from a file, or part of one. It stretches to fill the element. Write the path first, then any of the
other parts **in any order**, with commas between them:

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Path** | says where the picture is. `"mymod:textures/gui/scroll.png"` is `assets/mymod/textures/gui/scroll.png` | you have to write it | `image("mymod:textures/gui/scroll.png")` |
| **Area** (optional) | uses only part of the picture. It's four whole numbers in quotes: how far the area is from the left and from the top, then its width and height. They're all in the picture's own pixels | it uses the whole picture | `image("mymod:textures/gui/scroll.png", "0 16 32 16")` |
| **Picture size** (optional) | the width and height that your numbers are for, in quotes. It lets a resource pack replace the picture with a bigger version, without any changes to your CSS | it's the picture's real size | `image("mymod:textures/gui/scroll.png", "0 16 32 16", "64 64")` |
| **Tint** (optional) | changes the picture's colours, like [`background-tint`](#background-tint) | the colours don't change | `image("mymod:textures/gui/scroll.png", #c9a15a)` |

- **Each pixel keeps its sharp edges,** even when the picture is much bigger than its file. That suits Minecraft's pixel
  art.
- **If CrystalGUI can't find the picture,** it draws a purple and black checkerboard. Check the path, including the
  folders and capital letters.
- **Don't put units in the area or size.** Write `"0 16 32 16"`, not `"0px 16px 32px 16px"`.

### sprite()

Draws a picture that can fit an element of any size, **without stretching its corners**. Use it for buttons, panels and
frames. CrystalGUI cuts the picture into nine pieces, like a noughts-and-crosses board:

- **the four corners** always stay the same size
- **the top and bottom sides** stretch left and right, and **the left and right sides** stretch up and down
- **the middle** stretches in both directions

Write the first three parts in this order, then either or both of the others **in either order**. Put commas between
them, and put each one in quotes:

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Path** | says where the picture is, as in [`image()`](#image) | you have to write it | `sprite("mymod:textures/gui/panel.png", "0 0 16 16", "4 4 4 4")` |
| **Area** | chooses part of the picture, as in [`image()`](#image) | you have to write it | `sprite("mymod:textures/gui/panel.png", "16 0 16 16", "4 4 4 4")` |
| **Sides** | how many of the picture's pixels make up the left, top, right and bottom sides, in that order. Each pixel in the sides and corners is `1px` | you have to write all four | `sprite("mymod:textures/gui/panel.png", "0 0 16 16", "4 2 4 6")` |
| **Picture size** (optional) | the width and height that your numbers are for, as in [`image()`](#image) | it's the picture's real size | `sprite("mymod:textures/gui/panel.png", "0 0 16 16", "4 4 4 4", "64 64")` |
| **Repeat** (optional) | repeats the sides and middle instead of stretching them | they stretch | `sprite("mymod:textures/gui/panel.png", "0 0 16 16", "4 4 4 4", "round")` |

**Repeat** can be any of these. Put it in quotes, like `"round"` in the example above:

| Repeat | What happens to the sides and the middle |
|---|---|
| `stretch` | they stretch to fit |
| `repeat` | they repeat at their own size. The last copy can be cut off |
| `round` | they repeat a whole number of times. Each copy gets a little bigger or smaller, so they fit exactly |
| `space` | they repeat a whole number of times at their own size. Any space that's left goes between the copies |
| `repeat stretch` | they repeat across the element, and stretch up and down |
| `stretch repeat` | they stretch across the element, and repeat up and down |

- **At the moment, `repeat stretch` and `stretch repeat` are the only pairs that do two different things.** If you write
  any other pair, such as `round space`, CrystalGUI uses the first value for both directions.
- **You can't add a tint inside `sprite()`.** Use [`background-tint`](#background-tint) instead.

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

This sheet has two pictures, `panel` and `gem`, from the same file. You can use these in a sheet:

| Field | Where it goes | What it does | If you leave it out | Try |
|---|---|---|---|---|
| `texture` | at the top, or in one picture | says which file the picture is in. A picture's own `texture` is used instead of the one at the top | each picture needs one, either at the top or of its own | `"texture": "mymod:textures/gui/theme.png"` |
| `elements` | at the top | lists the pictures, each with its name | the sheet doesn't work | `"elements": { "gem": { "sprite": [16, 0, 8, 8] } }` |
| `sprite` | in a picture | uses only part of the file: how far from the left and from the top, then its width and height | it uses the whole file | `"sprite": [0, 0, 16, 16]` |
| `border` | in a picture | keeps the corners from stretching, like the sides in [`sprite()`](#sprite). The order is left, top, right, bottom | the whole picture stretches | `"border": [4, 4, 4, 4]` |
| `borderScale` | at the top, or in one picture | makes the sides and corners from `border` that many times bigger. If a picture has its own, CrystalGUI multiplies the two | it's `1` | `"borderScale": 2` |
| `fillCenter` | in a picture | `false` leaves the middle empty. It only works with `border` | it's `true` | `"fillCenter": false` |
| `repeat` | in a picture | repeats the picture instead of stretching it. It can be `stretch`, `repeat`, `round` or `space`, as in [`sprite()`](#sprite). `repeat-x` only repeats it across, and `repeat-y` only repeats it down | it's `stretch` | `"repeat": "round"` |

- **CrystalGUI comes with one sheet, `crystalgui:ore`.** It has the pictures from Ore, CrystalGUI's Minecraft look. You
  can use it without Ore's stylesheet, as in `asset("crystalgui:ore", "button")`. To find the other names, open
  `assets/crystalgui/ui/sprites/ore.json` in CrystalGUI's jar, and look under `elements`.
- **If CrystalGUI can't find the sheet or the picture's name,** it doesn't draw anything. The game's log has a message
  that starts with `[sprite] asset(` and says what's wrong. If one picture's entry in the sheet has a mistake, none of
  the sheet's pictures work.
- **The numbers in `sprite` and `border` are always for the picture's real size.** At the moment, a sheet can't have a
  picture size like the one in [`image()`](#image). If a resource pack replaces the picture with a bigger version, the
  sheet uses the wrong part of it.

### icon()

Draws an icon from an SVG file, which stays sharp at any size. **It never stretches.** It's as big as it can be, and
goes in the middle of the element. Write these parts inside the brackets, with commas between them. The name has to be
first:

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Name** | says which icon to draw. `"mymod:sword"` is `assets/mymod/ui/icons/sword.svg`. For CrystalGUI's own icons, use `crystalgui`, such as `"crystalgui:trash"` | you have to write it | `icon("crystalgui:trash")` |
| **Colour** (optional) | changes every part of the icon that uses `currentColor` in its SVG file | it's white | `icon("crystalgui:trash", gold)` |
| `monochrome` (optional) | draws the whole icon in one colour, even if its SVG file uses others. That's the colour above, or white if you don't choose one | the icon keeps its own colours | `icon("crystalgui:nodes/java/class", gold, monochrome)` |

- **An icon can have a second version for dark themes.** Give it the same name with `_dark` at the end. With
  `sword.svg` and `sword_dark.svg`, `icon("mymod:sword")` uses the second one in dark themes, and the first one in light
  themes. If there's only `sword.svg`, every theme uses it.
- **At the moment, icons don't use the element's [`color`](text-and-fonts.md#color) in a background.** Parts that use
  `currentColor` are white, unless you choose a colour in `icon()` or with [`background-tint`](#background-tint). In
  [`overlay`](overlays-and-masks.md#overlay), an icon with no colour of its own does use the element's `color`.
- **If CrystalGUI can't find the file, or can't draw it,** it skips the whole line. The log has the same message as for
  any other value it can't use, which is explained at the end of [`background-image`](#background-image).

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

You can't add a shape of your own to this list. Use [`icon()`](#icon) for a picture of your own, or [`paint()`](#paint)
to draw one in Java.

**At the moment, shapes don't use the element's [`color`](text-and-fonts.md#color) in a background.** They're white,
unless you change [`background-tint`](#background-tint). In [`overlay`](overlays-and-masks.md#overlay), they do use the
element's `color`.

### grid()

Draws a pattern of lines, like squared paper. You can see through the spaces between the lines. Write these parts inside
the brackets, with commas between them:

| Part | What it does | If you leave it out | Try |
|---|---|---|---|
| **Spacing** | sets the size of each square. Use two lengths, with a space between them, to make rectangles: the first is their width, and the second is their height | you have to write it | `grid(16px 8px, #ffffff22)` |
| **Colour** | sets the colour of the lines | you have to write it | `grid(16px, gold)` |
| **Line width** (optional) | sets how thick the lines are | it's `1px` | `grid(16px, gold, 2px)` |

All the lengths are in `px`, and you can leave out the unit. They can't use `%` or `em`. Each spacing has to be more
than `0`, and the line width can't be negative. With a line width of `0`, there are no lines.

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

- **The top-left corner of the element is `0, 0`.** `width` and `height` are the element's size.
- **`colour` is [`background-tint`](#background-tint) in a background.** In
  [`overlay`](overlays-and-masks.md#overlay), it's white.
- **Register it once, in your mod's client code.** CrystalGUI can call it many times a second, so don't make new objects
  in it.
- **If nothing has registered that name,** CrystalGUI draws nothing, and the log doesn't mention it. If you register it
  later, it appears the next time CrystalGUI draws the element.

### cross-fade()

Mixes two images. Write the first image and how much of it to use, then a comma and the second image:

```css
.card {
    background-image: cross-fade(linear-gradient(gold, tomato) 30%, linear-gradient(navy, teal));
}
```

Here, 30% of the mix is the gold and orange-red gradient, and the other 70% is the blue one.

| Part | What it does | Try |
|---|---|---|
| **The first image and its amount** | any image on this page, then how much of it to use. `0%` uses only the second image, and `100%` uses only the first. You have to write the percentage | `cross-fade(shape("plus") 25%, shape("cross"))` |
| **The second image** | any image on this page. It makes up the rest, so don't give it a percentage | `cross-fade(grid(8px, gold) 50%, linear-gradient(navy, teal))` |

To use one colour as an image, write a hex colour or `rgb()`, not a colour name. You can also make one image fade
gradually into another with a [transition](motion-and-transitions.md#transition), without using `cross-fade()`.

**How it combines:** CrystalGUI draws the images in front of [`background-color`](#background-color), but behind the
border and the contents.

- **At the moment, you can't choose the size or position of a background image, or repeat it.** `background-size`,
  `background-position` and `background-repeat` don't work. For a picture that keeps its shape, use
  [`overlay`](overlays-and-masks.md#overlay), which has [`overlay-size`](overlays-and-masks.md#overlay-size) and
  [`overlay-position`](overlays-and-masks.md#overlay-position). It's drawn in front of the contents, instead of behind
  them. To repeat a picture, use [`sprite()`](#sprite).
- **[`border-radius`](borders-and-corners.md#border-radius) rounds the corners of the images,** except for icons, shapes
  and `paint()`. Those can be drawn past the round corners.
- **The border is drawn in front of the images, so a thick border hides their edges.** At the moment, a see-through
  border can hide them too. The [`border`](borders-and-corners.md#border) entry says what you see instead.
- **If CrystalGUI can't use one of the images, it skips the whole line.** The log has a message that ends with
  `which the property does not take — skipping declaration`. It starts with the stylesheet's name and the number of the
  line where the rule starts, such as `mymod:quests:12`. `url()` doesn't work here, so use [`image()`](#image).
- **[`background`](#background) sets the images too**, so put `background-image` below it.

**Default:** `none` · **Inherited:** no · **Animates:** yes

How the images change depends on what they are:

| From | To | What happens |
|---|---|---|
| a gradient | another gradient with the same direction and number of colours | the colours and their positions change gradually. For radial gradients, the shape, size and position have to match instead of the direction |
| a hex colour or `rgb()` | another hex colour or `rgb()` | it changes gradually |
| any other image, or `none` | a different image, or `none` | the first fades out while the second fades in |

**Used in:** [Add backgrounds and gradients](../styling/backgrounds-and-gradients.md), [Use images and Minecraft's
sprites](../styling/images-and-sprites.md) and [Add icons](../styling/icons.md)

## background-tint

Changes the colours of an element's background images. It works like looking at them through coloured glass.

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

- **It changes every image in the list,** but not [`background-color`](#background-color).
- **In an icon, it only changes the parts that use `currentColor`.** If you use `monochrome`, it changes the whole icon.
- **At the moment, it's also the colour of any [`shape()`](#shape),** because shapes in a background don't use the
  element's `color`. A [`paint()`](#paint) gets it as its `colour`.
- **[`background`](#background) sets it back to white**, so put `background-tint` below it.

**Default:** white (`#ffffff`) · **Inherited:** no · **Animates:** yes

**Used in:** [Use images and Minecraft's sprites](../styling/images-and-sprites.md)

## object-fit

Chooses the size and position of the entity in an `EntityView`. An `EntityView` shows a player, mob or other entity from
Minecraft.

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
