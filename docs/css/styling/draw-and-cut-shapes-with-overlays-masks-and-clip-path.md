---
title: Use overlays, masks and clip-path to draw over elements or cut them into shapes
description: Put images in front of elements, give them torn or round edges, and uncover them smoothly.
sidebar_position: 8
kind: task
---

# Use overlays, masks and clip-path to draw over elements or cut them into shapes

Normally, an element is a rectangle, with its contents in front of its background. This guide has three ways to change
that:

- **An overlay** is an image that's drawn in front of an element's contents, such as a padlock in front of a locked
  level.
- **A mask** uses the shape of a picture to hide parts of an element's contents, so a map can have torn edges.
- **`clip-path`** cuts off everything outside a rectangle, which can have round corners. If you change that rectangle
  smoothly, it looks like the element is being uncovered.

Use an overlay to show something extra without adding another element, such as that an element is locked. Use a mask or
`clip-path` when you want a different shape, or to uncover an element bit by bit. In CSS, the three properties are
called **`overlay`**, **`mask`** and **`clip-path`**.

---

## What you need

- **A Minecraft mod that uses CrystalGUI.** [Add it to your mod](../../CGUI_SETUP.md#one-version) if you haven't yet.
  You only need the *One version* section. [The CSS home page](../README.md) says which version of CrystalGUI these
  pages need.
- **The basics of CSS.** You'll use classes, see-through hex colours and transitions, and choose elements inside other
  elements. If any of those are new, [Introduction to CSS](../introduction/01-introduction-to-css.md) covers them.
- **Icons and gradients.** The example uses one of each. [Add icons](icons.md) and [Add backgrounds and
  gradients](backgrounds-and-gradients.md) explain how they work.

---

## The whole example

This makes a *Secret map* window, with a map of an island and a clue. At first, the map is dark, with a padlock in front
of it, and the clue is hidden. Pressing the button unlocks the map and uncovers the clue. **Do you already have an app
with a page that fills its window?** Use that app instead. Use the CSS below as a guide, and change its classes to match
your own elements.

Put the styles in `src/main/resources/assets/mymod/ui/styles/secret-map.css`:

```css
.secret {
    width: 100%;
    height: 100%;
    padding: 24px;
    gap: 14px;
    align-items: center;
    color: #f4e9d8;
    background: #2b2118;
}

.map {
    width: 192px;
    height: 192px;
    overflow: hidden;                                               /* the mask needs this */
    mask: image("minecraft:textures/map/map_background.png");       /* the torn edges */
}

.island {
    width: 100%;
    height: 100%;
    background:
        radial-gradient(circle 70px, #4f8a3c 70%, #e6cf8b 70%, #e6cf8b 98%, transparent)    /* grass, then sand */
        #2f7fb8;                                                                            /* the sea */
    transition: overlay 0.6s;
}

.spot {
    margin: auto;
    color: #b3261e;
    font-size: 36px;
    font-weight: bold;
}

.clue {
    clip-path: inset(0);                        /* nothing is cut off */
    transition: clip-path 1s;
}

.locked .map {
    color: #ffd257;                             /* the padlock's colour */
    overlay: icon("mymod:lock");
    overlay-size: none;                         /* the padlock's own size */
}

.locked .island {
    overlay: #000000aa;                         /* makes the island darker */
}

.locked .clue {
    clip-path: inset(0 100% 0 0);               /* the whole clue is cut off */
}
```

Put the padlock in `src/main/resources/assets/mymod/ui/icons/lock.svg`:

```xml
<svg xmlns="http://www.w3.org/2000/svg" width="48" height="48" viewBox="0 0 24 24">
  <rect x="5" y="11" width="14" height="10" rx="2" fill="currentColor"/>
  <path d="M8 11 V8 A4 4 0 0 1 16 8 V11" fill="none" stroke="currentColor" stroke-width="2"/>
</svg>
```

Put the page in `src/main/java/com/example/mymod/SecretMapPage.java`:

```java
package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

public final class SecretMapPage extends UIElement {

    public SecretMapPage() {
        addClass("secret");
        addClass("locked");                     // the map starts locked

        UIText spot = new UIText("X");
        spot.addClass("spot");

        UIElement island = new UIElement();
        island.addClass("island");
        island.append(spot);

        UIElement map = new UIElement();        // the mask cuts the island's edges
        map.addClass("map");
        map.append(island);

        UIText clue = new UIText("Dig under the tallest tree.");
        clue.addClass("clue");

        Button unlock = new Button("Lock or unlock");
        unlock.onPressed.connect(() -> toggleClass("locked", !hasClass("locked")));

        append(map, clue, unlock);
    }
}
```

Put the app in `src/main/java/com/example/mymod/SecretMapApp.java`:

```java
package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class SecretMapApp {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:secret_map")
            .title("Secret map")
            .window(w -> w.size(360, 420))
            .sheet("mymod:secret-map")        // assets/mymod/ui/styles/secret-map.css
            .routes(r -> r.page("main", app -> new SecretMapPage()))
            .start("main")
            .build();

    private SecretMapApp() {
    }
}
```

List the app in `src/main/java/com/example/mymod/SecretMapPlugin.java`:

```java
package com.example.mymod;

import com.crystalgui.CrystalGuiPlugin;

public final class SecretMapPlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(SecretMapApp.APP);
    }
}
```

Add this line to `src/main/resources/META-INF/services/com.crystalgui.CrystalGuiPlugin`, so CrystalGUI can find
`SecretMapPlugin`. If your mod doesn't have that file yet, make it. If it does, keep the lines that are already in it:

```text
com.example.mymod.SecretMapPlugin
```

Start the game from your project, and open a world. Press **left Alt** to show CrystalGUI's desktop. On CrystalGUI's
taskbar, press **Start**, the button with a *C* and a gem on it. That opens the launcher, which lists the apps you can
open. Then choose **Secret map**.

**You should see:** a dark map with torn edges, and a gold padlock in the middle. Press **Lock or unlock**. The padlock
disappears at once, and the darkness fades away. Now you can see a red X on a green island, with sand around it and blue
sea all the way to the torn edges. Below the map, the clue is uncovered from left to right, as if it's being written.
Press the button again, and the map is locked and the clue is covered up. A resource pack can change Minecraft's map
picture, so your map's edges might look different.

**If you don't:**

- **Nothing has colours, and the map is missing:** look in the game's log for
  `StyleSheetRegistry: no stylesheet found for 'mymod:secret-map'`. If that message is there, check the CSS file's
  folders and name, then close the window and open it again.
- **The map has straight edges:** check that `.map` has both `overflow: hidden` and `mask`, and that the picture's path
  is the same as above.
- **There's no padlock:** look in the log for a message that starts with `mymod:secret-map` and has
  `icon("mymod:lock")` in it. If it's there, compare your SVG file's folders, name and contents with the ones above.
  Then save `secret-map.css` again.
- **The clue appears all at once:** check that `transition` and `clip-path: inset(0)` are both in the `.clue` rule.
- **The app isn't in the launcher:** check the file in `META-INF/services`. The file's name and the line you added have
  to match the ones above exactly. Then restart the game.

---

## How it works

### The Java decides which element each rule changes

Here's what the Java puts inside each element:

```text
the page                     classes: secret, locked
├─ map                       class: map       has the mask and the padlock
│  └─ island                 class: island    has the grass, the sand, the sea and the dark overlay
│     └─ spot                class: spot      X
├─ clue                      class: clue      Dig under the tallest tree.
└─ unlock                    Lock or unlock
```

The page starts with the class `locked`. Each time you press the button, it removes that class or adds it back. **Each
rule that starts with `.locked` only works while the page has that class.** For example, `.locked .map` means *every
element with the class `map`, inside an element with the class `locked`*. That's how one class changes the padlock, the
darkness and the clue.

### The mask tears the map's edges

The mask on `.map` uses Minecraft's paper for maps. That picture is solid in the middle, but its torn edges have
see-through gaps. **Where a mask's picture is see-through, it hides the elements inside.** So the gaps cut pieces out of
the island's edges. The mask doesn't draw the picture, so you don't see any paper.

> [!WARNING]
> **At the moment, a mask doesn't change an element's own background.** If the sea and the island were the background of
> `.map`, they'd still have straight edges. That's why they're the background of `.island`, which is inside `.map`.

**At the moment, a mask also needs `overflow: hidden`** on the same element, or another value that cuts off its
contents. Without that, the mask has no effect. Only pictures and colours work as masks. The
[mask](../reference/images/masks-and-clipping.md#mask) entry has the other limits.

### Overlays go in front of the contents

There are two overlays, on different elements:

- **The colour on `.island`** covers the whole island and its X. It's see-through black, so everything behind it looks
  darker. The mask on `.map` cuts its edges too, because the island is inside `.map`.
- **The padlock on `.map`** is in front of everything inside `.map`, including the darkness. The mask doesn't cut it,
  because the padlock is the map's own overlay.

Normally, an icon gets as big as it can, so the padlock would fill the map. `overlay-size: none` makes it use its own
size instead. That's `48px`, from `width` and `height` in `lock.svg`. It goes in the middle unless you change
`overlay-position`.

When the page loses `locked`, both overlays go back to `none`. The `transition` on `.island` makes the darkness fade
away. There isn't one on `.map`, so the padlock disappears at once.

> [!WARNING]
> **Some elements inside are drawn in front of an overlay.** If the X had `position: absolute` or an `opacity` below
> `1`, it wouldn't get darker. To fix that, add `isolation: isolate` to `.island`. The
> [overlay](../reference/images/overlays.md#overlay) entry says which elements this happens to.

### clip-path can uncover an element

`inset()` moves the sides of a rectangle in from the element's own sides. `clip-path` cuts off everything outside that
rectangle. The distances go in the same order as for `padding`: top, right, bottom, then left.

- **`inset(0)`** doesn't move any of the sides, so you can see the whole clue.
- **`inset(0 100% 0 0)`** moves the right side all the way to the left side. That leaves nothing to see.

When the page loses `locked`, the right side moves smoothly from the left edge of the clue to its right edge. The text
doesn't move or change. **The clue takes up the same space the whole time,** even while you can't see it, so the button
doesn't move either.

> [!WARNING]
> **Give `clip-path` a starting value.** `none` has no rectangle, so a change from `none` happens all at once, halfway
> through. That's why the `.clue` rule says `inset(0)`, even though that doesn't cut anything off.

[clip-path](../reference/images/masks-and-clipping.md#clip-path) explains every part of `inset()` , and which
changes are smooth.

### Choose which one to use

| To do this | Use |
|---|---|
| draw an image in front of an element's contents | `overlay` |
| round the corners of an element's background and border | [border-radius](../reference/borders/borders-and-corners.md#border-radius) |
| cut off contents that go past an element's sides or its round corners | [overflow: hidden](../reference/scrolling-and-resizing.md#overflow) |
| cut off part of an element and its contents, or uncover it smoothly | `clip-path` |
| give an element's contents a shape that isn't a rectangle or an oval, such as torn edges | `mask` |

---

## Variations

Each variation starts from the example above, so undo each one before you try the next. If you already have a rule with
the same selector, add the new lines to it, and replace any that set the same property. Otherwise, put the new rule at
the end of `secret-map.css`. Saving that file changes the open window straight away. If you change any Java, restart the
game.

### Put a tick in the corner

Add a tick to the corner of the map once it's unlocked:

```css
.map {
    overlay: icon("crystalgui:general/greenCheckmark");
    overlay-size: none;
    overlay-position: top right;
}

.locked .map {
    overlay-position: center;
}
```

When the map is unlocked, there's a small green tick in its top-right corner. While it's locked, the padlock's rule wins
because it's more specific, so you see the padlock instead. **CSS chooses the winner for each property separately.**
Without `overlay-position: center`, the padlock would use `top right` from the `.map` rule, so it would be in the corner
too.

### Make a circle

To make a circle, start with an element that's as wide as it is tall, then round its corners by half of that:

```css
.map {
    mask: none;
    clip-path: inset(0 round 50%);
}
```

The map is now a circle, like a ship's window. `clip-path` cuts off everything the element draws, including its own
background and overlay. At the moment, a mask can't do that. Players can't click the parts that are cut off.

> [!WARNING]
> **At the moment, `clip-path` doesn't cut off some elements inside,** such as ones with `position: absolute` or an
> `opacity` below `1`. To cut them off too, add `isolation: isolate` to the element with `clip-path`.

### Open it from the middle

A mask can also be a colour. A solid colour doesn't hide anything, but you can change how much of the element it covers.
Anything outside that area is hidden:

```css
.map {
    mask: #ffffff;
    mask-offset: 0%;
    transition: mask-offset 0.6s;
}

.locked .map {
    mask-offset: -50%;
}
```

While the map is locked, you can only see the padlock. `-50%` makes the mask's area so small that nothing inside the map
shows. When you unlock it, the island opens up from the middle. **Write `0%`, not `0`.** Both values need the same unit
to change smoothly, and here, `0` counts as `0px`.

### Use your own shape

A mask can be any PNG picture with see-through parts. Draw a solid shape, such as a heart, and leave the rest
see-through. Its colours don't matter. If you save it as
`src/main/resources/assets/mymod/textures/gui/heart.png`, you can use it like this:

```css
.map {
    mask: image("mymod:textures/gui/heart.png");
}
```

You can only see the island inside the heart. The picture stretches to fit the map, so it's best if it's as wide as it
is tall. For an element with a different shape, add `mask-size: contain` to keep the heart's shape. **Give each mask its
own file,** because at the moment, a mask always uses the whole picture.

### Show a picture without stretching it

At the moment, a picture from `image(...)` always stretches when it's a background. **As an overlay, it can keep its
shape.** An overlay would cover the element's contents, so put it on an empty element of its own. In
`SecretMapPage.java`, replace `append(map, clue, unlock);` with these lines:

```java
        UIElement paper = new UIElement();        // an empty element for the picture
        paper.addClass("paper");

        append(paper, map, clue, unlock);
```

Then add this rule to `secret-map.css`:

```css
.paper {
    width: 100%;
    height: 40px;
    overlay: image("minecraft:textures/map/map_background.png");
    overlay-size: contain;
}
```

Above the map, there's a small, square piece of Minecraft's paper for maps. Its element is much wider than it's tall,
but the paper is still square. `overlay-size` chooses how the picture fits:

| Value | What happens to the paper |
|---|---|
| `fill` | it stretches to fill the whole element. This is what happens if you don't set `overlay-size` |
| `contain` | it's as big as it can be inside the element, and keeps its shape |
| `cover` | it keeps its shape, and is big enough to cover the whole element. At the moment, the parts that go outside the element aren't cut off, so add `clip-path: inset(0)` |
| `none` | it's drawn at its own size. Each of the picture's pixels is `1px` |

### Fade out the bottom of a list

When a list is too long for its container, you can make it fade out at the bottom, so players know there's more. Use an
overlay that changes from see-through to the same colour as the background behind the list. To see how it works, add one
to the page:

```css
.secret {
    overlay: linear-gradient(transparent 60%, #2b2118);
}
```

The bottom of the page fades into its brown background, including the button. You can still click the button, because
players can use whatever is behind an overlay. In a real app, put the overlay on the container that holds your list.

---

## Related guides

- [Overlays](../reference/images/overlays.md) and [Masks and clipping](../reference/images/masks-and-clipping.md)
  explain every value, and what masks can't do at the moment.
- [Add icons](icons.md) shows how to draw your own icons, and change their colours.
- [Use images and Minecraft's sprites](images-and-sprites.md) shows how to use your own pictures, and find Minecraft's.
- [Add borders, round corners and outlines](add-borders-corners-and-outlines.md) shows how to round an element's corners
  without cutting anything off.
- [Use transitions to make style changes smooth](smooth-style-changes-with-transitions.md) has more about smooth
  changes.
- [Use overflow to scroll contents that don't fit](../layout/scroll-contents-with-overflow.md) shows how to make a list
  that players can scroll.
