---
title: Scrolling and resizing
description: Every value for cutting off contents that don't fit, letting players scroll them, and letting them resize an element.
sidebar_position: 6
kind: reference
---

# Scrolling and resizing

<!-- remake: python tools/studio/studio.py take css/reference/layout/scrolling-and-resizing -->

When an element's contents don't fit, you can cut them off or let players scroll to them. Players scroll a
**`ScrollerView`**, an element that shows a scrollbar and answers the mouse wheel:

<p><img src="../../../../images/css/reference/layout/scrolling-and-resizing/scrollerview.webp" alt="A clip of a list of names being scrolled down and back up with the mouse wheel, its scrollbar moving with it" width="360"></p>

You make one in Java, and give it a size in CSS:

```java
ScrollerView list = new ScrollerView();
list.addClass("pack");
list.append(new UIText("Rex"));
```

```css
.pack {
    width: 200px;
    height: 180px;
}
```

**This is different from the web.** CSS alone can't make an element scroll here: `overflow: auto` on an ordinary
element cuts its contents off, and the wheel does nothing.

| Property | What it does |
|---|---|
| [overflow](#overflow) | whether contents that don't fit are cut off |
| [scroll-behavior](#scroll-behavior), [scroll-duration](#scroll-duration) | whether a scroll jumps or glides |
| [overscroll-behavior](#overscroll-behavior) | what the wheel does at the end of a list inside a list |
| [resize](#resize) | lets players drag an element bigger or smaller |

---

<a id="overflow-x"></a><a id="overflow-y"></a>

## overflow

Chooses what happens to contents that don't fit in an element.

```css
.card {
    overflow: hidden;
}
```

<img src="../../../../images/css/reference/layout/scrolling-and-resizing/overflow.webp" alt="Six names in an element too short for them. With visible, they run out below it. With hidden, clip, scroll and auto they're cut off at its edge, and none shows a scrollbar" width="720">

**Values**

| Value | What it does | Try |
|---|---|---|
| `visible` | they're drawn outside the element | `overflow: visible` |
| `hidden` | cut off at the element's edge. Java can still scroll it, with `scrollTo` | `overflow: hidden` |
| `clip` | cut off, and nothing can scroll it | `overflow: clip` |
| `scroll`, `auto` | the same as `hidden` on an ordinary element | `overflow: auto` |

**On a `ScrollerView`,** the value chooses when each scrollbar shows. It starts with `auto`:

| Value | The scrollbar |
|---|---|
| `auto` | shows when the contents don't fit |
| `scroll` | always shows |
| `hidden`, `clip`, `visible` | never shows |

**One way at a time:** `overflow-x` is left and right, and `overflow-y` is top and bottom. With two values, `overflow`
sets x then y, as in `overflow: hidden visible`.

**How it combines:**

- **Cutting one way cuts both.** With only `overflow-y: hidden`, contents that are too wide are cut off too:

  <img src="../../../../images/css/reference/layout/scrolling-and-resizing/axes.webp" alt="A long label in a narrow element. With nothing set it sticks out. With overflow-x: hidden or only overflow-y: hidden, it's cut off at the side" width="720">

- With [border-radius](../borders/borders-and-corners.md#border-radius), the contents are cut to the rounded corners.
- Players can't click what's been cut off.

**Default:** `visible` · **Inherited:** no · **Animates:** no

**Used in:** [Use overlays, masks and clip-path to draw and cut
shapes](../../styling/draw-and-cut-shapes-with-overlays-masks-and-clip-path.md)

---

## scroll-behavior

Chooses whether a `ScrollerView` jumps to where it's going, or glides there.

```css
.pack {
    scroll-behavior: smooth;
}
```

The same turns of the wheel, with each value:

<img src="../../../../images/css/reference/layout/scrolling-and-resizing/scroll-behavior.webp" alt="Two lists scrolled together. The first jumps with each turn of the wheel. The second glides" width="608">

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | jumps there at once | `scroll-behavior: auto` |
| `smooth` | glides there, over [scroll-duration](#scroll-duration) | `scroll-behavior: smooth` |

**How it combines:** it applies to the wheel, the keyboard and Java's `scrollTo`. Dragging the scrollbar always follows
the mouse at once.

**Default:** `auto` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## scroll-duration

Sets how long a smooth scroll takes. It's CrystalGUI's own: the web has no such property.

```css
.pack {
    scroll-behavior: smooth;
    scroll-duration: 0.4s;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| A time, in `s` or `ms` | that long for each glide | `scroll-duration: 400ms` |

**How it combines:** it does nothing unless [scroll-behavior](#scroll-behavior) is `smooth`.

**Default:** `0.18s` · **Inherited:** no · **Animates:** yes

**Used in:** no guides at the moment

---

## overscroll-behavior

Chooses what happens when a player keeps turning the wheel after a list inside another list reaches its end.

```css
.chat {
    overscroll-behavior: contain;
}
```

Here each pink list is at its end when the player turns the wheel again:

<img src="../../../../images/css/reference/layout/scrolling-and-resizing/overscroll.webp" alt="Two scrolling lists, each inside a longer one. With auto, turning the wheel past the inner list's end scrolls the outer list. With contain, the outer list stays still" width="608">

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | the next turn of the wheel scrolls the list outside | `overscroll-behavior: auto` |
| `contain` | the wheel stays with this list | `overscroll-behavior: contain` |
| `none` | the same as `contain` | `overscroll-behavior: none` |

**How it combines:** with `auto`, one spin of the wheel still stays on one list. The outer list moves only after the
player pauses, or moves the mouse, then turns the wheel again.

**Default:** `auto` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## resize

Lets players drag an element's edges to make it bigger or smaller.

```css
.notes {
    resize: both;
    overflow: hidden;
    min-width: 90px;
    min-height: 60px;
}
```

There's no handle to see. The mouse turns into a resize [cursor](../values/cursors.md#cursor) over the element's right
edge, bottom edge and corner:

<img src="../../../../images/css/reference/layout/scrolling-and-resizing/resizing.webp" alt="Three clips side by side of a player dragging an element's corner. With both, it gets wider and taller. With horizontal, only wider. With vertical, only taller" width="720">

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | players can't resize it | `resize: none` |
| `both` | width and height | `resize: both` |
| `horizontal` | only width | `resize: horizontal` |
| `vertical` | only height | `resize: vertical` |

**How it combines:**

- [min-width](size.md#min-width), [max-width](size.md#max-width) and their height partners stop the drag.
- **An element with [position](position-and-stacking.md#position): `absolute`** can be dragged from all its edges and
  corners.
- The dragged size beats your stylesheet's [width](size.md#width), unless that has `!important`.
- Set [overflow](#overflow) too, so contents don't spill out when it gets small. Unlike on the web, `resize` works
  without it.

**Default:** `none` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment
