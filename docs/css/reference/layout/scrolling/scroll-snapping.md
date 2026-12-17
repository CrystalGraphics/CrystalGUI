---
title: Scroll snapping
description: Every value for making a scrolling list stop on its elements.
sidebar_position: 2
kind: reference
---

# Scroll snapping

<!-- remake: python tools/studio/studio.py take css/reference/layout/scrolling/scroll-snapping -->

Scroll through a skin picker and there's nothing worse than the wheel leaving you with half of one skin and half of the
next. You wanted *a* skin.

**Scroll snapping fixes that.** However far the player scrolls, the list settles with a whole element in place. It's two
properties: one on the list to say *snap*, and one on the things inside to say *here's where*.

---

<a id="scroll-snap-type"></a><a id="scroll-snap-align"></a>
### Things you can make

The same eight lines of CSS, four times. Each turn of the wheel lands on the next whole thing:

<p><img src="../../../../../images/css/reference/layout/scrolling/scroll-snapping/make.webp" alt="Four scrolling pickers being scrolled together, each stopping on one whole item at a time: skins of a wolf, a fox and a bear, levels of a forest, a volcano and the sea, photos of a house, a sunset and a mountain, and weather of sun, rain and snow" width="880"></p>

- **A skin picker:** each skin is as tall as the list, so there's only ever one on show.
- **Level select:** `scroll-behavior: smooth` makes it glide to the next one instead of jumping.
- **Screenshots:** `scrollbar-width: none` hides the bar, so it feels like flicking through photos.
- **A setting:** it works as a little wheel for choosing one value out of a few.

<details>
<summary>The CSS for these</summary>

**A skin picker**

```css
.sv {
    width: 210px; height: 190px;
    scroll-snap-type: y mandatory; scroll-behavior: smooth; scroll-duration: 0.35s;
    scrollbar-width: none;
    border-radius: 22px; background: #1d2431;
}
.i {
    height: 190px;
    flex-shrink: 0; align-items: center; justify-content: center; gap: 6px; scroll-snap-align: start;
}
.i text { font-size: 20px; }
.i .e { font-size: 96px; }
```

**Level select**

```css
.sv {
    width: 210px; height: 190px;
    scroll-snap-type: y mandatory; scroll-behavior: smooth; scroll-duration: 0.35s;
    scrollbar-width: none;
    border-radius: 22px; background: #1d2431;
}
.i {
    height: 190px;
    flex-shrink: 0; align-items: center; justify-content: center; gap: 6px; scroll-snap-align: start;
}
.i text { font-size: 20px; }
.i .e { font-size: 96px; }
```

**Screenshots**

```css
.sv {
    width: 210px; height: 190px;
    scroll-snap-type: y mandatory; scroll-behavior: smooth; scroll-duration: 0.35s;
    scrollbar-width: none;
    border-radius: 22px; background: #1d2431;
}
.i {
    height: 190px;
    flex-shrink: 0; align-items: center; justify-content: center; gap: 6px; scroll-snap-align: start;
}
.i text { font-size: 20px; }
.i .e { font-size: 96px; }
```

**A setting**

```css
.sv {
    width: 210px; height: 190px;
    scroll-snap-type: y mandatory; scroll-behavior: smooth; scroll-duration: 0.35s;
    scrollbar-width: none;
    border-radius: 22px; background: #1d2431;
}
.i {
    height: 190px;
    flex-shrink: 0; align-items: center; justify-content: center; gap: 6px; scroll-snap-align: start;
}
.i text { font-size: 20px; }
.i .e { font-size: 96px; }
```

</details>

## scroll-snap-type and scroll-snap-align

Makes a scrolling list stop on its elements, such as one whole card at a time, instead of wherever the wheel leaves it.

The container says which way it snaps, and each element inside says which part of it lines up:

```java
ScrollerView pets = new ScrollerView();
pets.addClass("pets");
for (String name : List.of("Rex", "Luna", "Fang")) {
    UIElement card = new UIElement();
    card.addClass("card");
    card.append(new UIText(name));
    pets.append(card);
}
```

```css
.pets {
    height: 120px;
    scroll-snap-type: y mandatory;
}

.card {
    height: 100px;
    scroll-snap-align: center;
}
```

The same turns of the wheel in two lists. The left one stops between cards. The right one always ends with a card in
its middle:

<img src="../../../../../images/css/reference/layout/scrolling/scroll-snapping/scroll-snap.webp" alt="A clip of two scrolling lists of pet names. Turning the wheel over the left list stops it partway between two cards. Turning it over the right list moves exactly one card at a time, each ending in the middle" width="720">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.list {
    width: 220px; height: 120px;
    border: 2px solid #7f8da5;
}
.b { scroll-snap-type: y mandatory; }
.b .item { scroll-snap-align: center; }
```

</details>

**scroll-snap-type, on the list**

| Value | What it does | Try |
|---|---|---|
| `none` | no snapping | `scroll-snap-type: none` |
| `x`, `y` or `both` | snaps across, down or both ways, only when a scroll ends near an element | `scroll-snap-type: y` |
| `inline` or `block` | the same as `x` or `y` | `scroll-snap-type: block` |
| `pair` | snaps both ways onto the same element, for a map of tiles | `scroll-snap-type: pair mandatory` |
| `... mandatory` | always ends on an element | `scroll-snap-type: x mandatory` |
| `... proximity` | the same as writing neither word | `scroll-snap-type: x proximity` |

**scroll-snap-align, on the elements inside**

| Value | What it does | Try |
|---|---|---|
| `none` | isn't a stopping place | `scroll-snap-align: none` |
| `start` | its top or left edge lines up with the list's | `scroll-snap-align: start` |
| `center` | its middle lines up with the list's middle | `scroll-snap-align: center` |
| `end` | its bottom or right edge lines up with the list's | `scroll-snap-align: end` |
| Two of these | the first is for down, the second for across | `scroll-snap-align: start center` |

- **One turn of the wheel moves to the next element,** even when the turn is shorter than the element.
- **Java's `scrollTo` goes to the nearest element,** and `scrollBy` goes on to the next one that way, as the wheel does.
- **Dragging the scrollbar snaps when you let go.**
- **The list stays on its element** when something before it changes size. If that element goes away, it moves to
  another one as [scroll-behavior](scrolling.md#scroll-behavior) says.
- **An element bigger than the list** can be scrolled through freely, as long as it still fills the list.

**Default:** `none` · **Inherited:** no · **Animates:** no

---

## scroll-snap-stop

Chooses whether one hard spin of the wheel can fly past an element.

```css
.page {
    scroll-snap-align: start;
    scroll-snap-stop: always;
}
```

One hard turn of the wheel over each list:

<img src="../../../../../images/css/reference/layout/scrolling/scroll-snapping/scroll-snap-stop.webp" alt="A clip of two snapping lists of pet names. One hard turn of the wheel takes the left list past several names, and the right list stops on the very next one" width="661">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.list {
    width: 200px; height: 190px;
    border: 2px solid #7f8da5;
}
.list {
    scroll-snap-type: y mandatory; scroll-behavior: smooth; scroll-duration: 0.35s;
}
.b .item { scroll-snap-stop: always; }
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | a long scroll can pass it | `scroll-snap-stop: normal` |
| `always` | a scroll stops here before it can go on | `scroll-snap-stop: always` |

**How it combines:** it goes on the elements inside, beside `scroll-snap-align`. Java's `scrollTo` goes where you tell
it, whatever this says.

**Default:** `normal` · **Inherited:** no · **Animates:** no

---

<a id="scroll-padding-top"></a>
## scroll-padding

Keeps room just inside a list's edges, which a snap or a reveal stops short of. It's what you want when something of
yours covers the top of the list, such as a heading that stays there.

```css
.pack {
    scroll-padding-top: 30px;
}
```

Here the name with the pink border is where each list was asked to stop:

<img src="../../../../../images/css/reference/layout/scrolling/scroll-snapping/scroll-padding.webp" alt="Three lists stopped at Fang. With nothing set, Fang is at the very top. With scroll-padding-top of 30px, the end of the name above shows. With scroll-margin-top of 14px, a smaller strip of it shows" width="880">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.list {
    width: 200px; height: 190px;
    border: 2px solid #7f8da5;
}
.n2 {
    scroll-initial-target: nearest; scroll-snap-align: start;
    border: 3px solid #d9728f;
}
.b { scroll-padding-top: 30px; }
.c .n2 { scroll-margin-top: 14px; }
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | no room | `scroll-padding: auto` |
| A length | that much room | `scroll-padding: 30px` |
| A percentage | a share of the list's width or height | `scroll-padding: 10%` |
| One to four values | top, right, bottom, left, as [padding](../basics/spacing.md#padding) takes them | `scroll-padding: 30px 0 8px` |

**How it combines:**

- <a id="scroll-padding-top"></a><a id="scroll-padding-right"></a><a id="scroll-padding-bottom"></a><a id="scroll-padding-left"></a>**To set one side,** use `scroll-padding-top`, `scroll-padding-right`, `scroll-padding-bottom` or
  `scroll-padding-left`. They also have [logical names](../../logical-properties.md#scrolling), such as
  `scroll-padding-block-start`.
- **It moves nothing on its own.** It only changes where a snap, a reveal or [overflow-anchor](scrolling.md#overflow-anchor) counts
  the edge to be.
- **With [scroll-margin](#scroll-margin) on the element as well, the two add up.** A list with `scroll-padding-top: 30px`
  and an element with `scroll-margin-top: 14px` stops `44px` below the list's top edge.

**Default:** `auto` · **Inherited:** no · **Animates:** yes

---

<a id="scroll-margin-top"></a>
## scroll-margin

Keeps room round **one element** when its list snaps to it or brings it into view. It goes on the element, where
[scroll-padding](#scroll-padding) goes on the list.

```css
.card {
    scroll-snap-align: start;
    scroll-margin-top: 14px;
}
```

Here are three lists stopped at Fang, which has the pink frame:

<p><img src="../../../../../images/css/reference/layout/scrolling/scroll-snapping/scroll-margin.webp" alt="Three lists stopped at Fang. With scroll-margin-top 14px, a 14 pixel strip of the name above shows. With -14px, Fang's top goes 14 pixels past the list's edge and is cut off. With 30 pixels of scroll-padding on the list and 14 of margin on Fang, 44 pixels of the name above show" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.list {
    width: 200px; height: 190px;
    border: 2px solid #7f8da5;
}
.n2 {
    scroll-initial-target: nearest; scroll-snap-align: start;
    border: 3px solid #d9728f;
}
.a .n2, .c .n2 { scroll-margin-top: 14px; }
.b .n2 { scroll-margin-top: -14px; }
.c { scroll-padding-top: 30px; }
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| A length | that much room. A negative one lets the element go that far past the edge | `scroll-margin: 14px` |
| One to four values | top, right, bottom, left | `scroll-margin: 14px 0` |

**How it combines:**

- <a id="scroll-margin-right"></a><a id="scroll-margin-bottom"></a><a id="scroll-margin-left"></a>**To set one side,** use `scroll-margin-top`, `scroll-margin-right`, `scroll-margin-bottom` or `scroll-margin-left`.
  They also have [logical names](../../logical-properties.md#scrolling), such as `scroll-margin-block-start`.
- **It adds to the list's [scroll-padding](#scroll-padding).** The two together are how far from the edge the element
  stops.

**Default:** `0` · **Inherited:** no · **Animates:** yes

