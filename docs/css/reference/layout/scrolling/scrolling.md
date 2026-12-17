---
title: Scrolling
description: Every value for contents that don't fit: cutting them off, and letting players scroll them.
sidebar_position: 1
kind: reference
---

# Scrolling

<!-- remake: python tools/studio/studio.py take css/reference/layout/scrolling/scrolling -->

Join a busy server and watch the chat. Messages keep coming, the box stays the same size, and you roll the wheel up to
see what you missed. **That's scrolling: more content than room, and a window onto part of it.**

In CrystalGUI you get it from one element, the **`ScrollerView`**. Put things in it, give it a height, and the wheel and
the scrollbar come free:

<p><img src="../../../../../images/css/reference/layout/scrolling/scrolling/scrollerview.webp" alt="A clip of a list of names being scrolled down and back up with the mouse wheel, its scrollbar moving with it" width="360"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.list {
    width: 200px; height: 180px;
    border: 2px solid #7f8da5;
}
```

</details>

### Things you can make

All four are a `ScrollerView` inside an ordinary element. The outer one has the background and the round corners, because round corners on the `ScrollerView` itself would cut off the ends of its scrollbar:

<p><img src="../../../../../images/css/reference/layout/scrolling/scrolling/make.webp" alt="Four scrolling UIs. A chat of messages from Steve, Alex and Efe with a scrollbar. A recipe book listing bread, cake and more with a gold scrollbar. A mod list with a thin blue scrollbar. A row of item slots that scrolls sideways" width="880"></p>

- **A chat:** a set `height` is all it needs. The messages are ordinary text.
- **A recipe book:** `scrollbar-color` takes the thumb's colour, then the track's.
- **A mod list:** `scrollbar-width: thin`, for a bar that stays out of the way.
- **A sideways hotbar:** make it a row with `flex-direction: row` and it scrolls sideways.

<details>
<summary>The CSS for these</summary>

In each one, `.list` is the `ScrollerView` and `.box` is an ordinary element around it.

**A chat**

```css
.box {
    width: 258px;
    padding: 12px;
    border-radius: 18px; background: #1d2431;
}
.list { height: 144px; }
.list text { margin-bottom: 12px; font-size: 15px; }
```

**A recipe book**

```css
.box {
    width: 250px;
    padding: 12px;
    border-radius: 18px; background: #f0e2bf;
}
.list { height: 172px; scrollbar-color: #9a6b1f #e0cc9a; }
.r {
    flex-shrink: 0;
    margin: 0 8px 8px 0; padding: 12px;
    border-radius: 10px; background: #e6d3a3;
}
.r text { color: #4a3a1c; font-size: 18px; }
```

**A mod list**

```css
.box {
    width: 256px;
    padding: 12px;
    border-radius: 18px; background: #1d2431;
}
.list {
    height: 172px;
    scrollbar-width: thin; scrollbar-color: #7cc4ff #1d2431;
}
.m {
    flex-shrink: 0;
    margin: 0 8px 8px 0; padding: 12px;
    border-radius: 12px; background: #3b475c;
}
.m text { font-size: 17px; }
```

**A sideways hotbar**

```css
.box {
    width: 260px;
    padding: 12px;
    border-radius: 18px; background: #1d2431;
}
.list { height: 80px; flex-direction: row; }
.s {
    width: 66px; height: 66px;
    flex-shrink: 0; align-items: center; justify-content: center;
    margin-right: 8px;
    border-radius: 14px; background: #3b475c;
}
.s text { font-size: 36px; }
```

</details>

Contents that don't fit in a plain element spill out of it. CSS can cut them off, but to let players reach them, you
need the `ScrollerView`:

<p><img src="../../../../../images/css/reference/layout/scrolling/scrolling/build-up.webp" alt="A list of names too long for its element. In a plain element the names run out below. With overflow: hidden they're cut off. In a ScrollerView they're cut off and there's a scrollbar" width="826"></p>

Its parts are the **view**, which is the part you can see, and the **scrollbar** beside it. The contents are whatever
you add, and can be much longer than the view:

<p><img src="../../../../../images/css/reference/layout/scrolling/scrolling/parts.webp" alt="A ScrollerView with its view, the part you can see, and its scrollbar labelled. The contents carry on below the view" width="853"></p>

You make one in Java, add your elements to it, and give it a size in CSS:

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

**It needs a size to scroll in.** A `ScrollerView` as tall as its contents has nothing to scroll.

**This is different from the web.** CSS alone can't make an element scroll here: `overflow: auto` on an ordinary
element cuts its contents off, and the wheel does nothing.

### Scrolling sideways

A `ScrollerView` runs the way its [flex-direction](../basics/flexbox.md#flex-direction) says. Make it a row, and it scrolls
sideways:

```css
.pack {
    flex-direction: row;
}
```

<p><img src="../../../../../images/css/reference/layout/scrolling/scrolling/across.webp" alt="A clip of a row of names scrolled sideways with the mouse wheel, its scrollbar along the bottom" width="360"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.list {
    width: 200px; height: 180px;
    border: 2px solid #7f8da5;
}
.list {
    width: 280px; height: 74px;
    flex-direction: row; align-items: flex-start;
}
```

</details>

The wheel scrolls it sideways when there's nothing to scroll up or down. When it can scroll both ways, **Shift and the wheel**
goes sideways.

| Property | What it does |
|---|---|
| [overflow](#overflow) | whether contents that don't fit are cut off |
| [contain](#contain) | the web's way of cutting off what an element draws outside itself |
| [scroll-behavior](#scroll-behavior), [scroll-duration](#scroll-duration) | whether a scroll jumps or glides |
| [overscroll-behavior](#overscroll-behavior) | what the wheel does at the end of a list inside a list |
| [scroll-snap-type and scroll-snap-align](scroll-snapping.md#scroll-snap-type-and-scroll-snap-align) | making a list stop on its elements |
| [scrollbar-width](#scrollbar-width) | makes the scrollbars narrow, or hides them |
| [scrollbar-color](#scrollbar-color) | sets the scrollbars' colours |
| [scrollbar-gutter](#scrollbar-gutter) | keeps room for the scrollbar before there's one |
| [scroll-snap-stop](scroll-snapping.md#scroll-snap-stop) | stops a hard spin of the wheel on every element |
| [scroll-padding](scroll-snapping.md#scroll-padding) | keeps room at the list's edges when it snaps or reveals |
| [scroll-margin](scroll-snapping.md#scroll-margin) | keeps room round one element when the list goes to it |
| [scroll-initial-target](#scroll-initial-target) | starts a list somewhere other than the top |
| [overflow-anchor](#overflow-anchor) | keeps what you're reading still when something above it grows |
| [resize](../../player-interaction.md#resize) | lets players drag an element bigger or smaller |

For dots and arrow buttons on a row of slides, see [Carousels and scroll markers](carousels.md). For a heading that
stays at the top while its part of the list is on screen, see [position](../positioning/position.md#position): `sticky`.

---

<a id="overflow-x"></a><a id="overflow-y"></a>
## overflow

Chooses what happens to contents that don't fit in an element.

```css
.card {
    overflow: hidden;
}
```

<img src="../../../../../images/css/reference/layout/scrolling/scrolling/overflow.webp" alt="Six names in an element too short for them. With visible, they run out below it. With hidden, clip, scroll and auto they're cut off at its edge, and none shows a scrollbar" width="880">

<details>
<summary>The CSS in these pictures</summary>

Leaving out the background and the captions:

```css
/* overflow */
.hold { width: 112px; height: 120px; }
.line .col { height: 260px; }
.o1 { overflow: hidden; }
.o2 { overflow: clip; }
.o3 { overflow: scroll; }
.o4 { overflow: auto; }

/* bars */
.list {
    width: 150px; height: 130px;
    border: 2px solid #7f8da5;
}
.list { width: 140px; }
.s { overflow: scroll; }
.h { overflow: hidden; }

/* axes */
.hold { width: 130px; height: 60px; }
.wide { width: 200px; flex-shrink: 0; }
.x1 { overflow-x: hidden; }
.x2 { overflow-y: hidden; }
```

</details>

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

<img src="../../../../../images/css/reference/layout/scrolling/scrolling/bars.webp" alt="Four ScrollerViews. With auto and two names there's no bar. With auto and twelve there's one. With scroll and two names both bars show. With hidden and twelve names there's none" width="880">

**One way at a time:** `overflow-x` is left and right, and `overflow-y` is top and bottom. With two values, `overflow`
sets **x then y**, as in `overflow: hidden visible`. That's standard CSS, and the opposite way round from
[gap](../basics/flexbox.md#gap) and [margin](../basics/spacing.md#margin), which count up and down first.

**How it combines:**

- **Cutting one way cuts both.** With only `overflow-y: hidden`, contents that are too wide are cut off too:

  <img src="../../../../../images/css/reference/layout/scrolling/scrolling/axes.webp" alt="A long label in a narrow element. With nothing set it sticks out. With overflow-x: hidden or only overflow-y: hidden, it's cut off at the side" width="880">

- With [border-radius](../../borders/borders-and-corners.md#border-radius), the contents are cut to the rounded corners.
- Players can't click what's been cut off.

**Default:** `visible` · **Inherited:** no · **Animates:** no

**Used in:** [Use overlays, masks and clip-path to draw and cut
shapes](../../../styling/draw-and-cut-shapes-with-overlays-masks-and-clip-path.md)

---

## overflow-clip-margin

Lets contents that [overflow: clip](#overflow) would cut off show a little way past the element first. A glow or a
badge that pokes out of a card can show, while a list that's far too long is still cut.

<img src="../../../../../images/css/reference/layout/scrolling/scrolling/overflow-clip-margin.webp" alt="Six names in an element too short for them. With clip alone, they're cut off at its edge. With a margin of 12px, a little more shows below it, and with 30px, more still" width="520">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.hold { width: 112px; height: 100px; }
.m1 { overflow-clip-margin: 12px; }
.m2 { overflow-clip-margin: 30px; }
```

</details>

```css
.card {
    overflow: clip;
    overflow-clip-margin: 12px;
}
```

This cuts the card's contents `12px` outside its padding box, instead of at its edge.

**Values**

| Value | What it does | Try |
|---|---|---|
| A length | how far past the padding box, the area inside the border, contents still show. A negative length cuts that far inside it | `overflow-clip-margin: 12px` |
| `content-box`, `padding-box` or `border-box` | the box the length is counted from. On its own, it cuts at that box | `overflow-clip-margin: content-box 4px` |

**How it combines:**

- **It only works with `overflow: clip`.** With `hidden`, `scroll` or `auto`, it does nothing.
- **Players can click what shows.**

**Default:** `0px` · **Inherited:** no · **Animates:** no

---

## contain

Cuts off whatever an element's contents draw outside it, such as a glow that spills over a card's edge. On the web,
`contain` promises a browser that an element's insides don't affect the rest of the page, so it can do less work. **In
CrystalGUI, cutting off is the only part of it that does anything.**

```css
.card {
    contain: paint;
}
```

<p><img src="../../../../../images/css/reference/layout/scrolling/scrolling/contain.webp" alt="A dark card with a glowing gold shape near its bottom right corner, twice. With contain none, the shape and its glow spill out over the card’s edges. With contain paint, they are cut off at the edges" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.loot { width: 220px; height: 120px; }
.orb {
    position: absolute; left: 150px; top: 58px;
    width: 116px; height: 96px;
    box-shadow: 0 0 28px #ffd257;
}
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `paint` | cuts off what the contents draw outside the element, as [overflow](#overflow): `clip` does | `contain: paint` |
| `content` | the same as `paint` | `contain: content` |
| `strict` | the same as `paint` | `contain: strict` |
| `none` | nothing is cut off by this property | `contain: none` |
| `size`, `inline-size`, `layout` and `style` | accepted, and nothing changes. Written with `paint`, such as `layout paint`, the `paint` still cuts | `contain: layout paint` |

**How it combines:** it cuts the same way [overflow](#overflow): `clip` does. For your own CSS, `overflow: clip` says it more
plainly. `contain` is here for stylesheets that already use it.

**Default:** `none` · **Inherited:** no · **Animates:** no

---

## scroll-behavior

Chooses whether a `ScrollerView` jumps to where it's going, or glides there.

```css
.pack {
    scroll-behavior: smooth;
}
```

The same turns of the wheel, with each value:

<img src="../../../../../images/css/reference/layout/scrolling/scrolling/scroll-behavior.webp" alt="Two lists scrolled together. The first jumps with each turn of the wheel. The second glides" width="810">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.list {
    width: 200px; height: 180px;
    border: 2px solid #7f8da5;
}
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | jumps there at once | `scroll-behavior: auto` |
| `smooth` | glides there, over [scroll-duration](#scroll-duration) | `scroll-behavior: smooth` |

**How it combines:** it applies to the wheel, the keyboard and Java's `scrollTo` and `scrollBy`. Dragging the scrollbar always follows
the mouse at once.

**Default:** `auto` · **Inherited:** no · **Animates:** no

---

## scroll-duration

Sets how long a smooth scroll takes. It's CrystalGUI's own: the web has no such property.

```css
.pack {
    scroll-behavior: smooth;
    scroll-duration: 0.4s;
}
```

**The time is how long one glide takes,** so a bigger one is slower. `1s` is `1000ms`, ten times as long as `100ms`.
The same turns of the wheel:

<img src="../../../../../images/css/reference/layout/scrolling/scrolling/scroll-duration.webp" alt="Three lists scrolled together, gliding for 100 milliseconds, 400 milliseconds and 1 second. The first arrives almost at once and the last is still moving" width="880">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.list {
    width: 200px; height: 180px;
    border: 2px solid #7f8da5;
}
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| A time, in `s` or `ms` | that long for each glide | `scroll-duration: 400ms` |

**How it combines:** it does nothing unless [scroll-behavior](#scroll-behavior) is `smooth`.

**Default:** `0.18s` · **Inherited:** no · **Animates:** yes

---

## overscroll-behavior

Chooses what happens when a player keeps turning the wheel after a list inside another list reaches its end.

```css
.chat {
    overscroll-behavior: contain;
}
```

Here each pink list is at its end when the player turns the wheel again:

<img src="../../../../../images/css/reference/layout/scrolling/scrolling/overscroll.webp" alt="Two scrolling lists, each inside a longer one. With auto, turning the wheel past the inner list's end scrolls the outer list. With contain, the outer list stays still" width="810">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.list {
    width: 200px; height: 180px;
    border: 2px solid #7f8da5;
}
.list { height: 190px; }
.inner {
    height: 100px;
    flex-shrink: 0;
    border: 2px solid #d9728f;
}
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | the next turn of the wheel scrolls the list outside | `overscroll-behavior: auto` |
| `contain` | the wheel stays with this list | `overscroll-behavior: contain` |
| `none` | the same as `contain` | `overscroll-behavior: none` |
| `chain` | the same as `auto` | `overscroll-behavior: chain` |
| two values | the first is for turning the wheel left and right, the second for up and down | `overscroll-behavior: auto contain` |

- <a id="overscroll-behavior-x"></a><a id="overscroll-behavior-y"></a>**To set one direction,** use `overscroll-behavior-x` or
  `overscroll-behavior-y`.

**How it combines:** with `auto`, one spin of the wheel still stays on one list. The outer list moves only after the
player pauses, or moves the mouse, then turns the wheel again.

**Default:** `auto` · **Inherited:** no · **Animates:** no

---

## scroll-initial-target

Makes a list start at this element instead of at the top, such as today in a calendar.

```css
.today {
    scroll-initial-target: nearest;
}
```

<img src="../../../../../images/css/reference/layout/scrolling/scrolling/scroll-initial-target.webp" alt="Two lists of pet names. The first starts at Rex. The second starts at Moss, which is marked" width="460">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.list {
    width: 200px; height: 190px;
    border: 2px solid #7f8da5;
}
.b .n3 { scroll-initial-target: nearest; }
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | nothing special | `scroll-initial-target: none` |
| `nearest` | the list around it starts here | `scroll-initial-target: nearest` |

**How it combines:** it happens once, when the list first appears. After a player or your Java has scrolled the list,
it has no say. Its [scroll-snap-align](scroll-snapping.md#scroll-snap-type-and-scroll-snap-align) chooses whether it starts at the top,
middle or bottom.

**Default:** `none` · **Inherited:** no · **Animates:** no

---

## overflow-anchor

Chooses whether a list keeps what you're reading still when something above it changes size. Think of a chat where a
picture loads further up: without this, the words you're reading jump down.

```css
.log {
    overflow-anchor: none;
}
```

The green item above each view grows and shrinks:

<img src="../../../../../images/css/reference/layout/scrolling/scrolling/overflow-anchor.webp" alt="A clip of two lists. As an item above grows, the names in the left list are pushed down. The names in the right list don't move" width="460">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.list {
    width: 200px; height: 190px;
    border: 2px solid #7f8da5;
}
.grow { animation: grow 3s ease-in-out infinite; }
.n3 { scroll-initial-target: nearest; }
.a { overflow-anchor: none; }
@keyframes grow { 0%, 15% { height: 48px; } 45%, 65% { height: 130px; } 95%, 100% { height: 48px; } }
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | what's at the top of the view stays where it is | `overflow-anchor: auto` |
| `none` | on a list, never adjust it. On an element, never hold this one still | `overflow-anchor: none` |

**How it combines:**

- **Nothing is adjusted when the list is at its very top,** so new messages there are seen.
- **A change to the element you're reading itself,** such as to its [margin](../basics/spacing.md#margin) or
  [height](../basics/size.md#height), isn't undone.

**Default:** `auto` · **Inherited:** no · **Animates:** no

---

## scrollbar-gutter

Keeps a strip free for a `ScrollerView`'s scrollbar even when there's nothing to scroll, so the contents don't shift
sideways when the bar appears.

```css
.log {
    scrollbar-gutter: stable;
}
```

Two names in each list, so none has a bar:

<img src="../../../../../images/css/reference/layout/scrolling/scrolling/scrollbar-gutter.webp" alt="Three short lists with nothing to scroll. With auto the names reach both edges. With stable there's an empty strip on the right. With stable both-edges there's one on each side" width="880">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.list {
    width: 200px; height: 190px;
    border: 2px solid #7f8da5;
}
.list { height: 110px; }
.b { scrollbar-gutter: stable; }
.c { scrollbar-gutter: stable both-edges; }
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | room only while the bar shows | `scrollbar-gutter: auto` |
| `stable` | room all the time | `scrollbar-gutter: stable` |
| `stable both-edges` | the same room on the left too, so centred contents stay centred | `scrollbar-gutter: stable both-edges` |

**How it combines:** with [scrollbar-width](#scrollbar-width): `none` there's no bar and no room.

**Default:** `auto` · **Inherited:** no · **Animates:** no

---

## scrollbar-width

Makes a `ScrollerView`'s scrollbars narrow, or hides them.

The same list with the usual bar, a thin one, and none:

<img src="../../../../../images/css/reference/layout/scrolling/scrolling/scrollbar-width.webp" alt="Three lists of wolf names. The first has an ordinary scrollbar on its right, the second a narrow one, and the third none" width="880">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.list {
    width: 200px; height: 180px;
    border: 2px solid #7f8da5;
}
.w1 { scrollbar-width: thin; }
.w2 { scrollbar-width: none; }
```

</details>

```css
.chat {
    scrollbar-width: thin;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | the usual scrollbar | `scrollbar-width: auto` |
| `thin` | a bar `6px` wide | `scrollbar-width: thin` |
| `none` | no bar. Players can still scroll with the wheel | `scrollbar-width: none` |

**How it combines:** put it on the `ScrollerView` itself.

**Default:** `auto` · **Inherited:** no · **Animates:** no

---

## scrollbar-color

Sets the colour of the **thumb**, the part players drag, and of the **track** it moves along.

The theme's colours, then gold on dark brown, then white on blue:

<img src="../../../../../images/css/reference/layout/scrolling/scrolling/scrollbar-color.webp" alt="Three lists of wolf names. The first has a grey scrollbar, the second a gold thumb on a brown track, and the third a white thumb on a blue track" width="880">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.list {
    width: 200px; height: 180px;
    border: 2px solid #7f8da5;
}
.w1 { scrollbar-color: gold #3b2a14; }
.w2 { scrollbar-color: white #1d3b66; }
```

</details>

```css
.chat {
    scrollbar-color: gold #3b2a14;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| Two colours | the first is the thumb's, and the second is the track's | `scrollbar-color: gold #3b2a14` |
| `auto` | the theme's own colours | `scrollbar-color: auto` |

**How it combines:** it's inherited, so a rule on a window colours the bars of every `ScrollerView` inside. The thumb
keeps its colour while players point at it or drag it.

**Default:** `auto` · **Inherited:** yes · **Animates:** no

