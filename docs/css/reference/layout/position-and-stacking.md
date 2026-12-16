---
title: Position and stacking
description: Every value for taking an element out of the line, placing it against edges, choosing what draws on top and mirroring a layout.
sidebar_position: 5
kind: reference
---

# Position and stacking

<!-- remake: python tools/studio/studio.py take css/reference/layout/position-and-stacking -->

Think of the little red number on a phone app's icon. It isn't beside the icon with the others: it's stuck on its
corner, on top. Usually elements sit one after another in their container, **in line**. **Positioning takes one out of
that line and puts it where you like,** and **stacking** chooses which element draws on top when two overlap.

You make the card and its badge in Java, with the badge **inside** the card, then place it in CSS:

```java
UIElement card = new UIElement();          // the container
card.addClass("card");
card.append(new UIText("Quest"));

UIElement badge = new UIElement();         // the element to place
badge.addClass("badge");
badge.append(new UIText("New"));
card.append(badge);
```

```css
.badge {
    position: absolute;                    /* out of the line */
    top: -12px;                            /* 12px past the card's top edge */
    right: -12px;                          /* and past its right edge */
}
```

<p><img src="../../../../images/css/reference/layout/position-and-stacking/build-up.webp" alt="A card with the word Quest and a New badge. In line, the badge is under the word. With position: absolute it leaves the line and sits in the middle. With top and right at 8px it moves to the corner, and at -12px it hangs off it" width="720"></p>

With no edge set, an absolute element lands where the container's alignment puts it, here the middle.

**When to use it:** for what sits **on top of** something else, such as a badge, a close button in a corner or a label
over a picture. For elements that sit beside each other, use [flexbox](flexbox.md) or [grid](grid.md), which keep them
from overlapping by themselves.

| Property | What it does |
|---|---|
| [display](#display) | how an element arranges its contents, or hides it |
| [visibility](#visibility) | hides an element but keeps its space |
| [content-visibility](#content-visibility) | leaves out an element's contents, but not the element |
| [pointer-events](#pointer-events) | lets clicks go through an element |
| [interactivity](#interactivity) | switches an element and its contents off for the player |
| [position](#position) | whether the element stays in line or is placed by its edges |
| [top, right, bottom, left](#top) | how far from each edge |
| [inset](#inset) | all four of those at once |
| [z-index](#z-index) | what draws on top |
| [isolation](#isolation) | keeps that order inside an element |
| [direction](#direction) | mirrors the layout, for languages read from right to left |

---

## display

Chooses how an element arranges the elements inside it, or takes it off the screen.

```css
.inventory {
    display: grid;
}
```

<img src="../../../../images/css/reference/layout/position-and-stacking/display.webp" alt="Three elements in a flex row, in a grid of two columns, and stacked in a block. In the last container the second element has display: none, and the third moves up into its place" width="720">

**Values**

| Value | What it does | Try |
|---|---|---|
| `flex` | arranges its elements in a row or column, as [Flexbox](flexbox.md) describes | `display: flex` |
| `grid` | arranges them in columns and rows, as [Grid](grid.md) describes | `display: grid` |
| `block` | stacks them from top to bottom, each as wide as the container. Text is the exception: pieces of text next to each other join into one paragraph, and wrap together. [gap](flexbox.md#gap) does nothing here | `display: block` |
| `flow`, `flow-root` | the same as `block` | `display: flow-root` |
| `inline` | the element joins the paragraph around it, like a word in a sentence, and breaks across lines with it. Its container needs `display: block`, as [Inline elements and floats](inline-flow.md) explains | `display: inline` |
| `inline-block` | the element sits in the paragraph as one piece, like a picture in a sentence, and never breaks across lines. Its container needs `display: block`, as [Inline elements and floats](inline-flow.md) explains | `display: inline-block` |
| `inline-flex` | `inline-block` on the outside, and a flexbox for the elements inside it | `display: inline-flex` |
| `inline-grid` | `inline-block` on the outside, and a grid for the elements inside it | `display: inline-grid` |
| `list-item` | a `block` with a bullet or a number in front of it. [Lists](lists.md) explains them | `display: list-item` |
| `grid-lanes` | a grid for cards of different heights: each card goes wherever there's most room, like bricks of different sizes in a wall. [Grid lanes](grid-lanes.md) explains it | `display: grid-lanes` |
| `inline-grid-lanes` | `grid-lanes`, for an element that sits in a paragraph | `display: inline-grid-lanes` |
| `-webkit-box` | the web's old name for a flexbox. It's read as `flex`, in a row | `display: -webkit-box` |
| `table`, `inline-table` and the `table-` values | the element is a table or one of its pieces, as [Tables](tables.md#the-table-values-of-display) lists | `display: table` |
| `none` | the element isn't there: it takes no room, isn't drawn and can't be clicked | `display: none` |

**How it combines:**

- **In a `block`, margins above and below that meet merge into one,** as on the web. In `flex` and `grid` they add up.

  <img src="../../../../images/css/reference/layout/position-and-stacking/block-margins.webp" alt="Two elements with a 20 pixel margin each. In a flex column they're 40 pixels apart, and in a block 20 pixels apart" width="560">

- The web's `display: contents` doesn't work here. <!-- wrong -->

**Default:** `flex`. The web starts at `block` or `inline` · **Inherited:** no · **Animates:** yes: an element fading to
`none` stays until the [transition](../motion/transitions.md#transition) ends

**Used in:** no guides at the moment

---

## visibility

Hides an element but keeps its space, so nothing around it moves.

The same three elements, then the second one hidden, then the second one with [display](#display): `none`, which closes
the gap instead:

<img src="../../../../images/css/reference/layout/position-and-stacking/visibility.webp" alt="Three columns of three numbered elements. In the first all three show. In the second there is an empty gap where 2 was. In the third, 3 has moved up into 2's place" width="720">

```css
.reward {
    visibility: hidden;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `visible` | shows the element | `visibility: visible` |
| `hidden` | doesn't draw it, and players can't click it, but it still takes up its room | `visibility: hidden` |
| `collapse` | the same as `hidden`. On the web it only differs in tables, which CrystalGUI doesn't have | `visibility: collapse` |

**How it combines:** it's inherited, so the elements inside are hidden too. **One of them can show itself again** with
`visibility: visible`, which `display: none` and [opacity](../images/filters.md#opacity) can't do.

**Default:** `visible` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

## content-visibility

Leaves out everything inside an element, while the element itself stays. It's for contents that nobody can see right
now, such as the pages of a book that's closed: the book is drawn, and none of its pages cost anything.

```css
.book:not(:hover) {
    content-visibility: hidden;
}
```

While the pointer is away, the book is drawn with its background and border and nothing inside it. When the pointer is
on it, its contents appear.

<p><img src="../../../../images/css/reference/layout/position-and-stacking/content-visibility.webp" alt="A brown book with a gold border, twice. With content-visibility hidden, it is empty. With visible, it shows the words Wolf lore and They howl twice before snow" width="724"></p>

**Values**

| Value | What it does | Try |
|---|---|---|
| `visible` | the contents are there as usual | `content-visibility: visible` |
| `hidden` | the contents aren't laid out, drawn or clickable. An element that took its size from them gets smaller, so give it a size if it shouldn't | `content-visibility: hidden` |
| `auto` | the same as `visible`. A browser uses it to skip contents that are scrolled out of view | `content-visibility: auto` |

**How it combines:** [visibility](#visibility) keeps the room the contents take, and an element inside can show itself
again. `content-visibility: hidden` keeps no room for them, and nothing inside can.

**Default:** `visible` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## pointer-events

Lets the pointer go through an element to whatever is behind it.

A see-through pane lies over a button. The button changes colour when the pointer is on it. With `auto`, the pane takes
the pointer, so the button never changes. With `none`, the pointer goes through:

<img src="../../../../images/css/reference/layout/position-and-stacking/pointer-events.webp" alt="A clip of two buttons, each under a faint pane. The pointer moves onto the first and nothing changes. It moves onto the second and the button lights up" width="720">

```css
.shine {
    pointer-events: none;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | the element takes clicks and `:hover` | `pointer-events: auto` |
| `none` | clicks and `:hover` go to whatever is behind it | `pointer-events: none` |
| `painted`, `fill`, `stroke`, `all`, `bounding-box` | for a shape in an SVG: which part of it takes clicks. Its painted parts, its inside, its line, both whether they're painted or not, or the whole rectangle round it. On any other element they're the same as `auto` | `pointer-events: stroke` |
| `visiblepainted`, `visiblefill`, `visiblestroke` | the same as `painted`, `fill` and `stroke`, but only while the shape is visible | `pointer-events: visiblefill` |

**How it combines:** it's inherited, so the elements inside let the pointer through too, unless one of them has
`pointer-events: auto`. The element still looks the same.

**Default:** `auto` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

## interactivity

Switches an element and everything inside it off: players can't click it, point at it or reach it with Tab.

```css
.shop.closed {
    interactivity: inert;
}
```

The shop looks the same, and nothing in it answers. Fade it too, so players can tell.

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | works as usual | `interactivity: auto` |
| `inert` | takes no pointer and no focus. It's what Java's `setInert(true)` does | `interactivity: inert` |

**How it combines:** unlike [pointer-events](#pointer-events), it takes the keyboard away too. A child can switch itself
back on with `auto`, which it can't if Java made its container inert.

**Default:** `auto` · **Inherited:** yes · **Animates:** no

**Used in:** no guides at the moment

---

## position

Chooses whether an element stays in line with the others, or is placed by its edges.

```css
.badge {
    position: absolute;
    top: 6px;
    right: 6px;
}
```

<img src="../../../../images/css/reference/layout/position-and-stacking/position.webp" alt="Three elements in a column. Moved with relative and left or top, the middle one shifts but its place stays empty. With absolute it leaves the column, the third moves up, and it sits in the top right corner" width="720">

**Values**

| Value | What it does | Try |
|---|---|---|
| `relative` | the element keeps its place in line. [top](#top), [left](#top) and the others nudge it from there, over its neighbours | `position: relative` |
| `absolute` | the element leaves the line, takes no room in it, and is placed against the edges of its container | `position: absolute` |
| `sticky` | the element scrolls with the others until it reaches an edge of the view, then stays there | `position: sticky` |
| `fixed` | the element is placed against the edges of the screen, and nothing scrolls it | `position: fixed` |

**How it combines:**

- **An absolute element is placed against its own container,** the element it's directly inside. On the web it can be
  an element further up.
- An absolute element is only as big as its contents, unless you set its size or two opposite edges.
- The web's `static` doesn't exist here.
- <a id="position-scheme"></a>**`position` sets two properties:** this one, and `position-scheme`, which remembers
  whether you wrote `sticky` or `fixed`. Write `position`, never `position-scheme`.

### fixed

A fixed element is like Minecraft's hotbar: it stays at its place on the screen whatever moves under it.

```css
.toast {
    position: fixed;
    right: 8px;
    bottom: 8px;
}
```

The same list in two panels. The green badge is inside the list, `6px` from the bottom:

<img src="../../../../images/css/reference/layout/position-and-stacking/fixed.webp" alt="A clip of two panels, each with a scrolling list holding a green badge. With absolute, the badge sits at the bottom of the list's contents and scrolls with them. With fixed, it stays at the bottom of the panel, outside the list" width="640">

- **Its edges are the screen's,** and its percentages too: `width: 50%` is half the screen.
- **It takes no room,** in line or in a scrolling list.
- **Nothing cuts it off,** even inside an element with [overflow](scrolling-and-resizing.md#overflow): `hidden`.
- **It's still painted with the element it's inside,** so a fixed badge in a window stays above that window.
- **A transformed or filtered element around it takes the screen's place.** One with a
  [transform](../motion/transforms.md), [filter](../images/filters.md) or [backdrop-filter](../images/filters.md) is
  what the edges are measured from, as on the web. That's how each panel above stands in for a screen.
- **An element that both clips and has a [z-index](#z-index)** still cuts it. That's different from the web.
- **With no edge named,** it goes to the top left. On the web it stays where it would have been.

### sticky

A sticky element is like a letter heading in a phone's contacts: it moves up with the list, stops at the top while its
names go by, and leaves when the next letter pushes it off.

```java
ScrollerView pets = new ScrollerView();
pets.addClass("pets");

UIElement wolves = new UIElement();
UIText heading = new UIText("Wolves");
heading.addClass("heading");
wolves.append(heading);
wolves.append(new UIText("Rex"));
pets.append(wolves);
```

```css
.heading {
    position: sticky;
    top: 0;
}
```

The same turns of the wheel in two lists:

<img src="../../../../images/css/reference/layout/position-and-stacking/sticky.webp" alt="A clip of two lists of pets in three kinds. In the left one each heading scrolls away with its names. In the right one the heading stays at the top until the next kind's heading pushes it out" width="600">

- **The edge you name is the one it sticks to.** `top: 0` holds it at the top of the view, and `top: 10px` holds it
  `10px` below. `left` and `right` do the same in a list that scrolls sideways. With no edge named, it never sticks.
- **It never leaves its container,** the element it's directly inside. That's why each kind's heading and names are in
  an element of their own: the heading goes when they do.
- **It keeps its place in line,** so nothing moves up to fill a gap when it sticks.
- **It's painted over what scrolls under it.** Give it a background, or the names show through.
- **It needs something that scrolls around it,** such as a `ScrollerView`.

With `bottom: 0`, it waits at the bottom of the view until the list reaches its own place:

<img src="../../../../images/css/reference/layout/position-and-stacking/sticky-bottom.webp" alt="A clip of a list whose total waits at the bottom edge. As the list is scrolled to where the total belongs, it moves up with the other rows" width="300">

**Default:** `relative`. The web starts at `static` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

<a id="right"></a><a id="bottom"></a><a id="left"></a>

## top

Sets how far an element is from the top of its place. `right`, `bottom` and `left` work the same way from their edges.

```css
.badge {
    position: absolute;
    top: -12px;
    right: -12px;
}
```

The badge hangs off the card's top right corner.

**With `absolute`, each number is the distance in from the edge it names,** measured from that edge of the container:

<img src="../../../../images/css/reference/layout/position-and-stacking/edges.webp" alt="A rectangle holding two elements. One is 40 pixels from the top and 80 from the left. The other is 30 from the bottom and 60 from the right" width="580">

Here are common ways to use them:

<img src="../../../../images/css/reference/layout/position-and-stacking/offsets.webp" alt="Eight cards with a pink badge placed against their edges: at a corner, hanging off a corner, across the bottom, filling the card, in the middle, and hanging off the left" width="720">

**With `relative`, the number pushes the element away from that edge of its own place.** So `left: 40px` moves it
**right**, and a negative number moves it the other way. The outline is where it was:

<img src="../../../../images/css/reference/layout/position-and-stacking/nudge.webp" alt="Four elements moved from their own places: top 20px moves down, left 40px moves right, bottom 20px moves up and right 40px moves left" width="720">
**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | that edge isn't set | `top: auto` |
| A length | that far in from the edge. A negative length goes out past it | `top: -12px` |
| A percentage | that part of the container's height, for `top` and `bottom`, or its width, for `left` and `right`. In a container `200px` wide, `left: 50%` is `100px` | `left: 50%` |
| A number of `em` | that many times the element's [font-size](../text/fonts.md#font-size) | `top: 1em` |

**How it combines:**

- **With `absolute`,** two opposite edges stretch the element between them: `left: 0; right: 0` is the container's
  whole width.
- **With `relative`,** the element moves from its own place, and `top` wins over `bottom`, `left` over `right`.
- **To centre an absolute element,** write `top: 50%; left: 50%`, which puts its **top left corner** in the middle. Then
  move it back by half its own width and height with [transform](../motion/transforms.md#transform):
  `translate(-50%, -50%)`.
- **The same four edges have logical names,** such as `inset-block-start` for `top`. They're in
  [Logical properties](../logical-properties.md#position).

**Default:** `auto` · **Inherited:** no · **Animates:** yes

**Used in:** no guides at the moment

---

## inset

Sets [top](#top), `right`, `bottom` and `left` in one line. The most useful is `0`, which puts all four edges of an
absolute element against its container's, so the element covers the container exactly:

```css
.shade {
    position: absolute;
    inset: 0;
    background: rgb(0 0 0 / 50%);
}
```

This darkens the whole container, however big it is.

<p><img src="../../../../images/css/reference/layout/position-and-stacking/inset.webp" alt="A gold card with a half-dark shade over it, twice. With inset 0, the shade covers the whole card. With inset 8px 24px 40px, it stops 8 pixels from the top, 24 from each side and 40 from the bottom" width="724"></p>

**Values**

It takes one to four values, [as padding does](../shorthands.md#one-to-four-values), and each one is anything
[top](#top) takes.

| Values | What they set | Try |
|---|---|---|
| one | all four edges | `inset: 0` |
| two | top and bottom, then left and right | `inset: 8px 24px` |
| three | top, then left and right, then bottom | `inset: 8px 24px 40px` |
| four | top, right, bottom, then left | `inset: 8px auto auto 24px` |

**How it combines:** it's a shorthand, so a [top](#top), `right`, `bottom` or `left` written after it changes that one
edge again.

**Default:** `auto` · **Inherited:** no · **Animates:** yes

**Used in:** no guides at the moment

---

## z-index

Chooses what draws on top when elements overlap. A bigger number is nearer the player.

```css
.card:hover {
    z-index: 1;
}
```

Only the order of the numbers matters, so `3`, `2` and `1` stack the same way as `30`, `20` and `10`:

<img src="../../../../images/css/reference/layout/position-and-stacking/z-index.webp" alt="Three overlapping cards. With no z-index, later ones cover earlier ones. Giving the first or second z-index: 1 brings it to the front. Giving the third -1 puts it behind. Giving them 3, 2 and 1 reverses the order" width="720">

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | the usual order: later elements cover earlier ones, and absolute elements cover the ones in line | `z-index: auto` |
| A whole number | above elements with a smaller number. A negative one goes behind the elements with none | `z-index: 1` |

**How it combines:**

- **It works on every element,** not only positioned ones.
- **Numbers are only compared inside the same [stacking context](#stacking-contexts),** which the next section explains.
- Players click whatever is drawn on top.
- Tooltips, menus and other popups are above all of this.

**Default:** `auto` · **Inherited:** no · **Animates:** yes

**Used in:** no guides at the moment

---

## Stacking contexts

Think of two folders of papers on a desk. You can shuffle the papers inside a folder, but none of them can get above a
folder that's lying on top of their own. **A stacking context is an element that works like a folder:** everything
inside it is stacked among itself first, and then the whole element takes one place among its neighbours. No element
outside can come between its contents, and nothing inside can get out.

Here are two overlapping elements, `A` and `B`, with a small pop-up inside `A`:

```java
UIElement a = new UIElement(), b = new UIElement(), popup = new UIElement();
a.addClass("a");
b.addClass("b");
popup.addClass("popup");
a.append(popup);                      // the pop-up is inside A
board.append(a);
board.append(b);
```

```css
.a, .b  { position: absolute; }
.popup  { position: absolute; z-index: 999; }
.b      { z-index: 2; }
.a      { z-index: 1; }               /* this line makes A a stacking context */
```

<img src="../../../../images/css/reference/layout/position-and-stacking/contexts.webp" alt="Element A holds a pop-up with z-index 999, and element B beside it has z-index 2. When A has no z-index, the pop-up is on top of B. When A has z-index 1, B covers the pop-up. When A has z-index 3, A and its pop-up are both above B" width="720">

- **With no `z-index` on `A`,** it isn't a stacking context. The pop-up's `999` is compared with `B`'s `2`, and wins.
- **With `z-index: 1` on `A`,** it is one. The `999` only counts inside `A`. Outside, there's just `A` at `1` against
  `B` at `2`, so `B` covers the pop-up.
- **With `z-index: 3` on `A`,** the whole folder is above `B`, pop-up and all.

**So when a big `z-index` does nothing, look at the elements around it.** One of them is a stacking context that sits
below what you're trying to cover.

**Inside a stacking context, from back to front:**

1. the element's own background
2. elements with a negative `z-index`
3. elements in line
4. [absolute](#position) elements, and other stacking contexts, with no `z-index` or `0`
5. elements with a positive `z-index`

**What makes one:**

- the outermost element of your UI, and each popup
- a `z-index` other than `auto`
- [opacity](../images/filters.md#opacity) below `1`
- [transform](../motion/transforms.md#transform), [filter](../images/filters.md#filter),
  [backdrop-filter](../images/filters.md#backdrop-filter), [mask](../images/masks-and-clipping.md#mask) or
  [mix-blend-mode](../images/blend-modes.md#mix-blend-mode)
- [will-change](../motion/transforms.md#will-change) naming `transform`, `opacity` or `filter`
- [isolation](#isolation): `isolate`

Several of these are easy to add without meaning to stack anything, such as fading a panel with `opacity`.

---

## isolation

Makes an element a [stacking context](#stacking-contexts), without changing how it looks.

```css
.tray {
    isolation: isolate;
}
```

A shine inside the tray has `z-index: -1`, so that it sits behind the card. A negative number goes to the back of the
nearest stacking context. Without `isolation` the tray isn't one, so the shine goes behind the tray's own background
too, and disappears. With it, the shine stops just in front of the tray's background:

<img src="../../../../images/css/reference/layout/position-and-stacking/isolation.webp" alt="A tray holding a card and a gold shine behind it. Without isolation the shine isn't visible. With isolation: isolate it shows on the tray, behind the card" width="560">

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | the element is only a stacking context if something else makes it one | `isolation: auto` |
| `isolate` | it's always one | `isolation: isolate` |

**How it combines:** it also keeps [mix-blend-mode](../images/blend-modes.md#mix-blend-mode) inside the element.

**Default:** `auto` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## direction

Mirrors the layout of an element's contents, for languages that are read from right to left.

```css
.menu {
    direction: rtl;
}
```

<img src="../../../../images/css/reference/layout/position-and-stacking/direction.webp" alt="A panel written left to right and right to left. In the second, the row of numbers runs from the right and the Join button moves to the right. The title stays on the left" width="620">

**Values**

| Value | What it does | Try |
|---|---|---|
| `ltr` | rows run from left to right | `direction: ltr` |
| `rtl` | rows run from right to left, and `flex-start` is the right | `direction: rtl` |
| `inherit` | the same as the container | `direction: inherit` |

**How it combines:** it moves elements, but doesn't align text. To put text on the right too, set
[text-align](../text/lines-and-wrapping.md#text-align): `right`.

**Default:** `inherit`, which is `ltr` unless something above says otherwise · **Inherited:** yes, through that default ·
**Animates:** no

**Used in:** no guides at the moment
