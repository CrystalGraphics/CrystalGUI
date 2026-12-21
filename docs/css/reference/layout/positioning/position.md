---
title: Position
description: Every value for taking an element out of the line and placing it against edges.
sidebar_position: 1
kind: reference
---

# Position

<!-- remake: python tools/studio/studio.py take css/reference/layout/positioning/position -->

You know the little red number on the corner of an app icon? It isn't *beside* the icon. It's stuck on top of it, hanging
off the edge, and the icon doesn't move over to make room.

**That's positioning.** Normally elements take turns, one after another. `position: absolute` takes an element out of the
queue, and `top`, `right`, `bottom` and `left` put it wherever you like.

### How it works

Put the badge **inside** the card in Java, then place it against the card's edges in CSS:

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

<p><img src="../../../../../images/css/reference/layout/positioning/position/build-up.webp" alt="A card with the word Quest and a New badge. In line, the badge is under the word. With position: absolute it leaves the line and sits in the middle. With top and right at 8px it moves to the corner, and at -12px it hangs off it" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.card {
    width: 140px; height: 110px;
    align-items: center; justify-content: center;
}
.tag { padding: 4px 10px; align-items: center; }
.s1, .s2, .s3 { position: absolute; }
.s2 { top: 8px; right: 8px; }
.s3 { top: -12px; right: -12px; }
```

</details>

### Things you can make

Same two ideas every time: it's inside the thing it belongs to, and it's placed against that thing's edges.

<p><img src="../../../../../images/css/reference/layout/positioning/position/make.webp" alt="Four UIs made with position. A mail icon with a red 3 hanging off its top right corner. A map window with a round red close button on its corner. A game view with a small minimap in the top right. A game view with a green Saved message pinned to the bottom" width="880"></p>

- **A notification badge:** negative `top` and `right` hang it off the corner.
- **A close button:** the same thing with a ✕ in it. The window's contents don't know it's there.
- **A minimap:** `top: 12px; right: 12px` pins it to that corner however big the screen gets.
- **A toast:** pinned to the bottom. Nothing else on the screen moves when it appears.

<details>
<summary>The CSS for these</summary>

**A notification badge**

```css
.icon {
    position: relative;
    width: 140px; height: 140px;
    align-items: center; justify-content: center;
    border-radius: 34px; background: #1d2431;
}
.e { font-size: 72px; }
.badge {
    position: absolute; top: -14px; right: -14px;
    width: 52px; height: 52px;
    align-items: center; justify-content: center;
    border-radius: 50%; background: #e05252;
}
.badge text { font-size: 26px; font-weight: bold; }
```

**A close button**

```css
.win {
    position: relative;
    width: 222px; height: 164px;
    align-items: center; justify-content: center;
    border-radius: 20px; background: #2f5a41;
}
.map { font-size: 96px; }
.x {
    position: absolute; top: -16px; right: -16px;
    width: 48px; height: 48px;
    align-items: center; justify-content: center;
    border: 4px solid #2b3445; border-radius: 50%; background: #e05252;
}
.x text { font-size: 22px; font-weight: bold; }
```

**A minimap**

```css
.game {
    position: relative;
    width: 256px; height: 196px;
    align-items: center; justify-content: center;
    border-radius: 18px; background: #3f6b8a;
}
.wolf { font-size: 100px; }
.mini {
    position: absolute; top: 12px; right: 12px;
    width: 66px; height: 66px;
    align-items: center; justify-content: center;
    border: 3px solid #f1f5f9; border-radius: 50%; background: #1d2431;
}
.mini text { font-size: 36px; }
```

**A toast**

```css
.game {
    position: relative;
    width: 256px; height: 196px;
    align-items: center; justify-content: center;
    border-radius: 18px; background: #2f4a3a;
}
.e { font-size: 96px; }
.toast {
    position: absolute; left: 14px; right: 14px; bottom: 14px;
    align-items: center;
    padding: 12px;
    border-radius: 14px; background: #3f8f5f;
}
.toast text { font-size: 17px; font-weight: bold; }
```

</details>

With no edge set, an absolute element lands where the container's alignment puts it, here the middle.

**When to use it:** for what sits **on top of** something else, such as a badge, a close button in a corner or a label
over a picture. For elements that sit beside each other, use [flexbox](../basics/flexbox.md) or [grid](../basics/grid.md), which keep them
from overlapping by themselves.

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

<img src="../../../../../images/css/reference/layout/positioning/position/position.webp" alt="Three elements in a column. Moved with relative and left or top, the middle one shifts but its place stays empty. With absolute it leaves the column, the third moves up, and it sits in the top right corner" width="880">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.hold {
    width: 146px; height: 150px;
    gap: 4px;
    padding: 4px;
}
.p1 .b { left: 40px; }
.p2 .b { top: 20px; }
.p3 .b {
    position: absolute; right: 0; top: 0;
}
```

</details>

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
  whether you wrote `sticky` or `fixed`, and is `none` for the others. Write `position`, never `position-scheme`.

**Default:** `relative`. The web starts at `static` · **Inherited:** no · **Animates:** no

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

<img src="../../../../../images/css/reference/layout/positioning/position/fixed.webp" alt="A clip of two panels, each with a scrolling list holding a green badge. With absolute, the badge sits at the bottom of the list's contents and scrolls with them. With fixed, it stays at the bottom of the panel, outside the list" width="821">

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.screen {
    width: 260px; height: 230px;
    padding: 14px;
    transform: translate(0px, 0px);
}
.list {
    width: 170px; height: 150px;
    border: 2px solid #7f8da5;
}
.badge {
    right: 6px; bottom: 6px; z-index: 2;
    padding: 8px 12px;
}
.a .badge { position: absolute; }
.b .badge { position: fixed; }
```

</details>

- **Its edges are the screen's,** and its percentages too: `width: 50%` is half the screen.
- **It takes no room,** in line or in a scrolling list.
- **Nothing cuts it off,** even inside an element with [overflow](../scrolling/scrolling.md#overflow): `hidden`.
- **It's still painted with the element it's inside,** so a fixed badge in a window stays above that window.
- **A transformed or filtered element around it takes the screen's place.** One with a
  [transform](../../motion/transforms.md), [filter](../../images/filters.md) or [backdrop-filter](../../images/filters.md) is
  what the edges are measured from, as on the web. That's how each panel above stands in for a screen.
- **An element that both clips and has a [z-index](stacking.md#z-index)** still cuts it. That's different from the web.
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

<img src="../../../../../images/css/reference/layout/positioning/position/sticky.webp" alt="A clip of two lists of pets in three kinds. In the left one each heading scrolls away with its names. In the right one the heading stays at the top until the next kind's heading pushes it out" width="661">

<details>
<summary>The CSS in these pictures</summary>

Leaving out the background and the captions:

```css
/* sticky */
.list {
    width: 200px; height: 190px;
    border: 2px solid #7f8da5;
}
.list { height: 230px; }
.section { flex-shrink: 0; }
.head {
    height: 34px;
    flex-shrink: 0; align-items: center; justify-content: center;
}
.b .head { position: sticky; top: 0; }

/* sticky bottom */
.list { height: 190px; }
.b .head { top: auto; bottom: 0; }
```

</details>

- **The edge you name is the one it sticks to.** `top: 0` holds it at the top of the view, and `top: 10px` holds it
  `10px` below. `left` and `right` do the same in a list that scrolls sideways. With no edge named, it never sticks.
- **It never leaves its container,** the element it's directly inside. That's why each kind's heading and names are in
  an element of their own: the heading goes when they do.
- **It keeps its place in line,** so nothing moves up to fill a gap when it sticks.
- **It's painted over what scrolls under it.** Give it a background, or the names show through.
- **It needs something that scrolls around it,** such as a `ScrollerView`.

With `bottom: 0`, it waits at the bottom of the view until the list reaches its own place:

<img src="../../../../../images/css/reference/layout/positioning/position/sticky-bottom.webp" alt="A clip of a list whose total waits at the bottom edge. As the list is scrolled to where the total belongs, it moves up with the other rows" width="300">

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

<img src="../../../../../images/css/reference/layout/positioning/position/edges.webp" alt="A rectangle holding two elements. One is 40 pixels from the top and 80 from the left. The other is 30 from the bottom and 60 from the right" width="580">

<details>
<summary>The CSS in these pictures</summary>

Leaving out the background and the captions:

```css
/* edges */
.room { width: 520px; height: 240px; }
.chip, .rule, .size { position: absolute; }
.chip {
    width: 210px; height: 40px;
    align-items: center; justify-content: center;
}
.a { top: 40px; left: 80px; }
.b { bottom: 30px; right: 60px; }
.v1 {
    left: 110px; top: 0;
    width: 2px; height: 40px;
}
.h1 {
    left: 0; top: 60px;
    width: 80px; height: 2px;
}
.v2 {
    left: 430px; bottom: 0;
    width: 2px; height: 30px;
}
.h2 {
    right: 0; bottom: 50px;
    width: 60px; height: 2px;
}
.t1 { left: 118px; top: 10px; }
.t2 { left: 24px; top: 66px; }
.t3 { left: 438px; bottom: 6px; }
.t4 { right: 14px; bottom: 56px; }

/* offsets */
.card {
    width: 150px; height: 110px;
    align-items: center; justify-content: center;
}
.badge {
    position: absolute;
    align-items: center; justify-content: center;
    padding: 4px 10px;
}
.a { top: 6px; left: 6px; }
.b { top: -12px; right: -12px; }
.c {
    bottom: 0; left: 0; right: 0;
}
.d {
    top: 10px; right: 10px; bottom: 10px; left: 10px;
}
.e { top: 50%; left: 50%; }
.f {
    top: 50%; left: 50%;
    transform: translate(-50%, -50%);
}
.g { right: 25%; bottom: 25%; }
.h { left: -20px; top: 40px; }

/* nudge */
.yard {
    width: 150px; height: 100px;
    padding: 0;
}
.ghost, .mover { width: 56px; height: 34px; }
.ghost {
    position: absolute; left: 45px; top: 31px;
    border: 2px dashed #cbd5e1;
}
.mover {
    align-items: center; justify-content: center;
    margin-left: 45px; margin-top: 31px;
    opacity: 0.9;
}
.n0 { top: 20px; }
.n1 { left: 40px; }
.n2 { bottom: 20px; }
.n3 { right: 40px; }
```

</details>

Here are common ways to use them:

<img src="../../../../../images/css/reference/layout/positioning/position/offsets.webp" alt="Eight cards with a pink badge placed against their edges: at a corner, hanging off a corner, across the bottom, filling the card, in the middle, and hanging off the left" width="880">

**With `relative`, the number pushes the element away from that edge of its own place.** So `left: 40px` moves it
**right**, and a negative number moves it the other way. The outline is where it was:

<img src="../../../../../images/css/reference/layout/positioning/position/nudge.webp" alt="Four elements moved from their own places: top 20px moves down, left 40px moves right, bottom 20px moves up and right 40px moves left" width="880">
**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | that edge isn't set | `top: auto` |
| A length | that far in from the edge. A negative length goes out past it | `top: -12px` |
| A percentage | that part of the container's height, for `top` and `bottom`, or its width, for `left` and `right`. In a container `200px` wide, `left: 50%` is `100px` | `left: 50%` |
| A number of `em` | that many times the element's [font-size](../../text/fonts.md#font-size) | `top: 1em` |

**How it combines:**

- **With `absolute`,** two opposite edges stretch the element between them: `left: 0; right: 0` is the container's
  whole width.
- **With `relative`,** the element moves from its own place, and `top` wins over `bottom`, `left` over `right`.
- **To centre an absolute element,** write `top: 50%; left: 50%`, which puts its **top left corner** in the middle. Then
  move it back by half its own width and height with [transform](../../motion/transforms.md#transform):
  `translate(-50%, -50%)`.
- **The same four edges have logical names,** such as `inset-block-start` for `top`. They're in
  [Logical properties](../../logical-properties.md#position).

**Default:** `auto` · **Inherited:** no · **Animates:** yes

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

<p><img src="../../../../../images/css/reference/layout/positioning/position/inset.webp" alt="A gold card with a half-dark shade over it, twice. With inset 0, the shade covers the whole card. With inset 8px 24px 40px, it stops 8 pixels from the top, 24 from each side and 40 from the bottom" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.loot {
    width: 290px; height: 140px;
    align-items: center; justify-content: center;
}
.shade { position: absolute; }
```

</details>

**Values**

It takes one to four values, [as padding does](../../shorthands.md#one-to-four-values), and each one is anything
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

