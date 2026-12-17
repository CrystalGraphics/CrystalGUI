---
title: Scrolling and resizing
description: Every value for cutting off contents that don't fit, letting players scroll them, and letting them resize an element.
sidebar_position: 6
kind: reference
---

# Scrolling and resizing

<!-- remake: python tools/studio/studio.py take css/reference/layout/scrolling-and-resizing -->

Think of Minecraft's chat, or a long list of recipes. There's more than fits, so you see part of it, and turn the mouse
wheel for the rest. **That's scrolling.** Here you get it from a **`ScrollerView`**, an element that shows a scrollbar
and answers the wheel:

<p><img src="../../../../images/css/reference/layout/scrolling-and-resizing/scrollerview.webp" alt="A clip of a list of names being scrolled down and back up with the mouse wheel, its scrollbar moving with it" width="360"></p>

Contents that don't fit in a plain element spill out of it. CSS can cut them off, but to let players reach them, you
need the `ScrollerView`:

<p><img src="../../../../images/css/reference/layout/scrolling-and-resizing/build-up.webp" alt="A list of names too long for its element. In a plain element the names run out below. With overflow: hidden they're cut off. In a ScrollerView they're cut off and there's a scrollbar" width="620"></p>

Its parts are the **view**, which is the part you can see, and the **scrollbar** beside it. The contents are whatever
you add, and can be much longer than the view:

<p><img src="../../../../images/css/reference/layout/scrolling-and-resizing/parts.webp" alt="A ScrollerView with its view, the part you can see, and its scrollbar labelled. The contents carry on below the view" width="640"></p>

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

A `ScrollerView` runs the way its [flex-direction](flexbox.md#flex-direction) says. Make it a row, and it scrolls
sideways:

```css
.pack {
    flex-direction: row;
}
```

<p><img src="../../../../images/css/reference/layout/scrolling-and-resizing/across.webp" alt="A clip of a row of names scrolled sideways with the mouse wheel, its scrollbar along the bottom" width="360"></p>

The wheel scrolls it sideways when there's nothing to scroll up or down. When it can scroll both ways, **Shift and the wheel**
goes sideways.

| Property | What it does |
|---|---|
| [overflow](#overflow) | whether contents that don't fit are cut off |
| [contain](#contain) | the web's way of cutting off what an element draws outside itself |
| [scroll-behavior](#scroll-behavior), [scroll-duration](#scroll-duration) | whether a scroll jumps or glides |
| [overscroll-behavior](#overscroll-behavior) | what the wheel does at the end of a list inside a list |
| [scroll-snap-type and scroll-snap-align](#scroll-snap-type-and-scroll-snap-align) | making a list stop on its elements |
| [scrollbar-width](#scrollbar-width) | makes the scrollbars narrow, or hides them |
| [scrollbar-color](#scrollbar-color) | sets the scrollbars' colours |
| [scrollbar-gutter](#scrollbar-gutter) | keeps room for the scrollbar before there's one |
| [scroll-snap-stop](#scroll-snap-stop) | stops a hard spin of the wheel on every element |
| [scroll-padding](#scroll-padding) | keeps room at the list's edges when it snaps or reveals |
| [scroll-margin](#scroll-margin) | keeps room round one element when the list goes to it |
| [scroll-initial-target](#scroll-initial-target) | starts a list somewhere other than the top |
| [overflow-anchor](#overflow-anchor) | keeps what you're reading still when something above it grows |
| [resize](#resize) | lets players drag an element bigger or smaller |

For dots and arrow buttons on a row of slides, see [Carousels and scroll markers](carousels.md). For a heading that
stays at the top while its part of the list is on screen, see [position](position-and-stacking.md#position): `sticky`.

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

<img src="../../../../images/css/reference/layout/scrolling-and-resizing/bars.webp" alt="Four ScrollerViews. With auto and two names there's no bar. With auto and twelve there's one. With scroll and two names both bars show. With hidden and twelve names there's none" width="680">

**One way at a time:** `overflow-x` is left and right, and `overflow-y` is top and bottom. With two values, `overflow`
sets **x then y**, as in `overflow: hidden visible`. That's standard CSS, and the opposite way round from
[gap](flexbox.md#gap) and [margin](spacing.md#margin), which count up and down first.

**How it combines:**

- **Cutting one way cuts both.** With only `overflow-y: hidden`, contents that are too wide are cut off too:

  <img src="../../../../images/css/reference/layout/scrolling-and-resizing/axes.webp" alt="A long label in a narrow element. With nothing set it sticks out. With overflow-x: hidden or only overflow-y: hidden, it's cut off at the side" width="720">

- With [border-radius](../borders/borders-and-corners.md#border-radius), the contents are cut to the rounded corners.
- Players can't click what's been cut off.

**Default:** `visible` · **Inherited:** no · **Animates:** no

**Used in:** [Use overlays, masks and clip-path to draw and cut
shapes](../../styling/draw-and-cut-shapes-with-overlays-masks-and-clip-path.md)

---

## overflow-clip-margin

Lets contents that [overflow: clip](#overflow) would cut off show a little way past the element first. A glow or a
badge that pokes out of a card can show, while a list that's far too long is still cut.

<img src="../../../../images/css/reference/layout/scrolling-and-resizing/overflow-clip-margin.webp" alt="Six names in an element too short for them. With clip alone, they're cut off at its edge. With a margin of 12px, a little more shows below it, and with 30px, more still" width="520">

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

**Used in:** no guides at the moment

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

<p><img src="../../../../images/css/reference/layout/scrolling-and-resizing/contain.webp" alt="A dark card with a glowing gold shape near its bottom right corner, twice. With contain none, the shape and its glow spill out over the card’s edges. With contain paint, they are cut off at the edges" width="724"></p>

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

**Used in:** no guides at the moment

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

**How it combines:** it applies to the wheel, the keyboard and Java's `scrollTo` and `scrollBy`. Dragging the scrollbar always follows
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

**The time is how long one glide takes,** so a bigger one is slower. `1s` is `1000ms`, ten times as long as `100ms`.
The same turns of the wheel:

<img src="../../../../images/css/reference/layout/scrolling-and-resizing/scroll-duration.webp" alt="Three lists scrolled together, gliding for 100 milliseconds, 400 milliseconds and 1 second. The first arrives almost at once and the last is still moving" width="720">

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
| `chain` | the same as `auto` | `overscroll-behavior: chain` |
| two values | the first is for turning the wheel left and right, the second for up and down | `overscroll-behavior: auto contain` |

- <a id="overscroll-behavior-x"></a><a id="overscroll-behavior-y"></a>**To set one direction,** use `overscroll-behavior-x` or
  `overscroll-behavior-y`.

**How it combines:** with `auto`, one spin of the wheel still stays on one list. The outer list moves only after the
player pauses, or moves the mouse, then turns the wheel again.

**Default:** `auto` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

<a id="scroll-snap-type"></a><a id="scroll-snap-align"></a>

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

<img src="../../../../images/css/reference/layout/scrolling-and-resizing/scroll-snap.webp" alt="A clip of two scrolling lists of pet names. Turning the wheel over the left list stops it partway between two cards. Turning it over the right list moves exactly one card at a time, each ending in the middle" width="720">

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
  another one as [scroll-behavior](#scroll-behavior) says.
- **An element bigger than the list** can be scrolled through freely, as long as it still fills the list.

**Default:** `none` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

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

<img src="../../../../images/css/reference/layout/scrolling-and-resizing/scroll-snap-stop.webp" alt="A clip of two snapping lists of pet names. One hard turn of the wheel takes the left list past several names, and the right list stops on the very next one" width="600">

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | a long scroll can pass it | `scroll-snap-stop: normal` |
| `always` | a scroll stops here before it can go on | `scroll-snap-stop: always` |

**How it combines:** it goes on the elements inside, beside `scroll-snap-align`. Java's `scrollTo` goes where you tell
it, whatever this says.

**Default:** `normal` · **Inherited:** no · **Animates:** no


**Used in:** no guides at the moment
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

<img src="../../../../images/css/reference/layout/scrolling-and-resizing/scroll-padding.webp" alt="Three lists stopped at Fang. With nothing set, Fang is at the very top. With scroll-padding-top of 30px, the end of the name above shows. With scroll-margin-top of 14px, a smaller strip of it shows" width="700">

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | no room | `scroll-padding: auto` |
| A length | that much room | `scroll-padding: 30px` |
| A percentage | a share of the list's width or height | `scroll-padding: 10%` |
| One to four values | top, right, bottom, left, as [padding](spacing.md#padding) takes them | `scroll-padding: 30px 0 8px` |

**How it combines:**

- <a id="scroll-padding-top"></a><a id="scroll-padding-right"></a><a id="scroll-padding-bottom"></a><a id="scroll-padding-left"></a>**To set one side,** use `scroll-padding-top`, `scroll-padding-right`, `scroll-padding-bottom` or
  `scroll-padding-left`. They also have [logical names](../logical-properties.md#scrolling), such as
  `scroll-padding-block-start`.
- **It moves nothing on its own.** It only changes where a snap, a reveal or [overflow-anchor](#overflow-anchor) counts
  the edge to be.
- **With [scroll-margin](#scroll-margin) on the element as well, the two add up.** A list with `scroll-padding-top: 30px`
  and an element with `scroll-margin-top: 14px` stops `44px` below the list's top edge.

**Default:** `auto` · **Inherited:** no · **Animates:** yes

**Used in:** no guides at the moment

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

<p><img src="../../../../images/css/reference/layout/scrolling-and-resizing/scroll-margin.webp" alt="Three lists stopped at Fang. With scroll-margin-top 14px, a 14 pixel strip of the name above shows. With -14px, Fang's top goes 14 pixels past the list's edge and is cut off. With 30 pixels of scroll-padding on the list and 14 of margin on Fang, 44 pixels of the name above show" width="700"></p>

**Values**

| Value | What it does | Try |
|---|---|---|
| A length | that much room. A negative one lets the element go that far past the edge | `scroll-margin: 14px` |
| One to four values | top, right, bottom, left | `scroll-margin: 14px 0` |

**How it combines:**

- <a id="scroll-margin-right"></a><a id="scroll-margin-bottom"></a><a id="scroll-margin-left"></a>**To set one side,** use `scroll-margin-top`, `scroll-margin-right`, `scroll-margin-bottom` or `scroll-margin-left`.
  They also have [logical names](../logical-properties.md#scrolling), such as `scroll-margin-block-start`.
- **It adds to the list's [scroll-padding](#scroll-padding).** The two together are how far from the edge the element
  stops.

**Default:** `0` · **Inherited:** no · **Animates:** yes

**Used in:** no guides at the moment

---

## scroll-initial-target

Makes a list start at this element instead of at the top, such as today in a calendar.

```css
.today {
    scroll-initial-target: nearest;
}
```

<img src="../../../../images/css/reference/layout/scrolling-and-resizing/scroll-initial-target.webp" alt="Two lists of pet names. The first starts at Rex. The second starts at Moss, which is marked" width="460">

**Values**

| Value | What it does | Try |
|---|---|---|
| `none` | nothing special | `scroll-initial-target: none` |
| `nearest` | the list around it starts here | `scroll-initial-target: nearest` |

**How it combines:** it happens once, when the list first appears. After a player or your Java has scrolled the list,
it has no say. Its [scroll-snap-align](#scroll-snap-type-and-scroll-snap-align) chooses whether it starts at the top,
middle or bottom.

**Default:** `none` · **Inherited:** no · **Animates:** no


**Used in:** no guides at the moment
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

<img src="../../../../images/css/reference/layout/scrolling-and-resizing/overflow-anchor.webp" alt="A clip of two lists. As an item above grows, the names in the left list are pushed down. The names in the right list don't move" width="460">

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | what's at the top of the view stays where it is | `overflow-anchor: auto` |
| `none` | on a list, never adjust it. On an element, never hold this one still | `overflow-anchor: none` |

**How it combines:**

- **Nothing is adjusted when the list is at its very top,** so new messages there are seen.
- **A change to the element you're reading itself,** such as to its [margin](spacing.md#margin) or
  [height](size.md#height), isn't undone.

**Default:** `auto` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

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

<img src="../../../../images/css/reference/layout/scrolling-and-resizing/scrollbar-gutter.webp" alt="Three short lists with nothing to scroll. With auto the names reach both edges. With stable there's an empty strip on the right. With stable both-edges there's one on each side" width="700">

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | room only while the bar shows | `scrollbar-gutter: auto` |
| `stable` | room all the time | `scrollbar-gutter: stable` |
| `stable both-edges` | the same room on the left too, so centred contents stay centred | `scrollbar-gutter: stable both-edges` |

**How it combines:** with [scrollbar-width](#scrollbar-width): `none` there's no bar and no room.

**Default:** `auto` · **Inherited:** no · **Animates:** no


**Used in:** no guides at the moment
---

## scrollbar-width

Makes a `ScrollerView`'s scrollbars narrow, or hides them.

The same list with the usual bar, a thin one, and none:

<img src="../../../../images/css/reference/layout/scrolling-and-resizing/scrollbar-width.webp" alt="Three lists of wolf names. The first has an ordinary scrollbar on its right, the second a narrow one, and the third none" width="720">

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

**Used in:** no guides at the moment

---

## scrollbar-color

Sets the colour of the **thumb**, the part players drag, and of the **track** it moves along.

The theme's colours, then gold on dark brown, then white on blue:

<img src="../../../../images/css/reference/layout/scrolling-and-resizing/scrollbar-color.webp" alt="Three lists of wolf names. The first has a grey scrollbar, the second a gold thumb on a brown track, and the third a white thumb on a blue track" width="720">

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

<img src="../../../../images/css/reference/layout/scrolling-and-resizing/resizing.webp" alt="Four clips of a player dragging an element's corner. With none it doesn't move. With both it gets wider and taller, with horizontal only wider, and with vertical only taller" width="720">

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
