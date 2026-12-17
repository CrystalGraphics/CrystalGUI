---
title: "Anchor positioning: place an element beside another one"
description: Every property for putting an element above, below or beside another element, wherever that one is.
sidebar_position: 3
kind: reference
---

# Anchor positioning: place an element beside another one

<!-- remake: python tools/studio/studio.py take css/reference/layout/positioning/anchor-positioning -->

A name tag in Minecraft floats above a player's head. Nobody works out where on the screen it goes: it's *above that
player*, and when the player walks away, the tag goes too. **Anchor positioning lets you say the same thing about two
elements: put this one above that one.** If the other element moves, or scrolls, this one goes with it.

<p><img src="../../../../../images/css/reference/layout/positioning/anchor-positioning/overview.webp" alt="Nine cards, each a brown element with another one following it in a different place. A green Lv 12 above and left of Steve, a hint Open map above Map, a red 3 on the top right corner of Quests, Muted to the left of Sound, Locked over the middle of Nether, +7 attack to the right of Sword, Alex is typing below and left of Chat, a menu of Name, Price and Newest below Sort, and a purple -50% on the bottom right corner of Shop" width="880"></p>

<details>
<summary>The CSS in these pictures</summary>

In each card, the brown element is `.who`, and the element that follows it has the class `f` and one more, such as
`hint` or `badge`. Each label is the line that puts it in its place:

```css
.stage {
    width: 100%;
    height: 100%;
}

.field {
    width: 100%;
    height: 100%;
    position: relative;
    background: #475569;
}

text {
    color: #f8fafc;
    font-size: 17px;
    white-space: nowrap;
}

.who {
    position: absolute;
    left: 100px;
    top: 84px;
    width: 90px;
    height: 44px;
    align-items: center;
    justify-content: center;
    border-radius: 10px;
    background: #8c6a2f;
    anchor-name: --it;
}

.f {
    position: absolute;
    position-anchor: --it;
    padding: 5px 8px;
    border-radius: 8px;
    background: #ffd257;
}

.f text {
    color: #1b140e;
    font-weight: bold;
    font-size: 15px;
}

.name {
    position-area: top left;
    margin: 0 4px 4px 0;
    background: #7be08a;
}

.hint {
    position-area: top;
    margin-bottom: 7px;
}

.badge {
    position-area: top right;
    margin: 0 0 -10px -12px;
    min-width: 28px;
    align-items: center;
    border-radius: 14px;
    background: #e05252;
}

.badge text {
    color: #ffffff;
}

.off {
    position-area: left;
    margin-right: 6px;
    background: #2f3a4a;
}

.off text {
    color: #cbd5e1;
}

.lock {
    position-area: center;
    background: #14161be0;
}

.lock text {
    color: #ff9a9a;
}

.stat {
    position-area: right;
    margin-left: 5px;
    padding: 5px 6px;
    background: #7cc4ff;
}

.typing {
    position-area: bottom left;
    margin: 4px -40px 0 0;
    background: #e8edf5;
}

.menu {
    position-area: bottom;
    margin-top: 5px;
    flex-direction: column;
    align-items: center;
    gap: 3px;
    min-width: 90px;
    background: #2f3a4a;
}

.menu text {
    color: #f8fafc;
    font-weight: normal;
}

.sale {
    position-area: bottom right;
    margin: -10px 0 0 -18px;
    background: #c084fc;
}
```

</details>

A hint, a badge, a menu, a lock over a level: nine different things, and it's the same idea each time. **Each one only
says which element it belongs to and which side of it to go.** Move the brown element and the other one goes with it.

### The anchor and the element that follows it

There are always two elements. The **anchor** is the one that stays where it is, such as a button. The other one
**follows** it, such as a little hint. You make both in Java, with nothing special about either:

```java
Button map = new Button("Map");                    // the anchor
map.addClass("map");
UIElement hint = new UIElement();                  // the element that follows it
hint.addClass("hint");
hint.append(new UIText("New!"));
board.append(map);
board.append(hint);
```

CSS joins them in three steps: give the anchor a name, tell the hint which name to follow, and say which side of it to
go.

```css
.map {
    anchor-name: --map;          /* 1. the button is called --map */
}

.hint {
    position: absolute;
    position-anchor: --map;      /* 2. the hint follows --map */
    position-area: top;          /* 3. and goes above it */
}
```

The hint is above the button, centred on it. Change `top` to `right` and it's beside the button instead.

**Three things are true of the element that follows:**

- **It needs [position](position.md#position): `absolute`.** A popup, such as a dropdown's menu, is
  the exception: CrystalGUI already draws it above every other element, so it follows its anchor without one.
- **It keeps the size it would have had.** Only where it goes changes.
- **Its [margin](../basics/spacing.md#margin) is the gap** between it and the anchor. `margin-bottom: 6px` lifts the hint `6px`
  clear of the button.

### When to use it

Use it for anything that belongs to another element but sits outside it: a hint, a menu under a button, a badge on a
corner, a popup beside a slot. If the element belongs *inside* the other one, make it a child and use
[top and left](position.md#top). For the label that shows when a player points at something, you don't need
any of this: [a tooltip](../../motion/tooltips.md) places itself.

| Set it on | Property | What it does |
|---|---|---|
| the anchor | [anchor-name](#anchor-name) | gives it a name to be followed by |
| the element that follows | [position-anchor](#position-anchor) | which name to follow |
| the element that follows | [position-area](#position-area) | which side of the anchor it goes |
| the element that follows | [position-try-fallbacks](#position-try-fallbacks) | where else to go if it doesn't fit |
| the element that follows | [position-try-order](#position-try-order) | which of those to take when several fit |
| the element that follows | [position-try](#position-try) | the last two in one line |
| the element that follows | [position-visibility](#position-visibility) | when to hide it |
| a container of both | [anchor-scope](#anchor-scope) | keeps a name to that container |

**A position is always one of the areas around the anchor.** The web's `anchor()` and `anchor-size()`, which place a
single edge or copy the anchor's size, don't work here.

---

## anchor-name

Gives an element a name that other elements can follow. A name starts with two hyphens, like a
[CSS variable](../../../core/09-reuse-colours-and-sizes-with-variables.md)'s, so it can never be mistaken for one of CSS's
own words.

```css
.map {
    anchor-name: --map;
}
```

Here a gold tag follows `--map`, with two buttons below it. The name decides which one it goes to:

<p><img src="../../../../../images/css/reference/layout/positioning/anchor-positioning/anchor-name.webp" alt="A Map button and a Shop button with a gold New! tag, three times. With anchor-name --map on Map, the tag is above Map. With it on Shop, the tag is above Shop. With --map on both, each outlined in gold, the tag goes to the last of them, Shop" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.field {
    position: relative;
    width: 330px; height: 180px;
}
.btn {
    position: absolute; top: 110px;
    width: 110px; height: 52px;
    align-items: center; justify-content: center;
}
.map { left: 30px; }
.shop { left: 190px; }
.tag {
    position: absolute;
    margin-bottom: 8px; padding: 6px 14px;
    position-anchor: --map; position-area: top;
}
.map, .shop { anchor-name: --map; border: 3px solid #ffd257; }
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| a name | the element can be followed by that name | `anchor-name: --map` |
| several names, with commas | it can be followed by any of them | `anchor-name: --map, --first-button` |
| `none` | it has no name | `anchor-name: none` |

**How it combines:** if several elements have the same name, a follower finds the last of them. An element can't
follow an anchor that's inside it. To give each card its own
`--map`, use [anchor-scope](#anchor-scope).

**Default:** `none` · **Inherited:** no · **Animates:** no

---

## position-anchor

Says which anchor the element follows. On its own it moves nothing: [position-area](#position-area) says where to go.

```css
.hint {
    position: absolute;
    position-anchor: --map;
    position-area: top;
}
```

Here Map is named `--map` and Shop `--shop`, and the tag follows each in turn:

<p><img src="../../../../../images/css/reference/layout/positioning/anchor-positioning/position-anchor.webp" alt="The Map and Shop buttons with the gold tag, three times. With position-anchor --map, the tag is above Map. With --shop, above Shop. With auto, it follows neither, and stays in the top left corner where layout put it" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.field {
    position: relative;
    width: 330px; height: 180px;
}
.btn {
    position: absolute; top: 110px;
    width: 110px; height: 52px;
    align-items: center; justify-content: center;
}
.map { left: 30px; anchor-name: --map; }
.shop { left: 190px; anchor-name: --shop; }
.tag {
    position: absolute;
    margin-bottom: 8px; padding: 6px 14px;
    position-area: top;
}
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| a name | follows the element with that [anchor-name](#anchor-name) | `position-anchor: --map` |
| `match-parent` | follows the same anchor as the element it's directly inside, or the nearest container above that names one | `position-anchor: match-parent` |
| `auto` | no anchor is named, so the element stays where layout put it | `position-anchor: auto` |

**How it combines:** it moves nothing without [position-area](#position-area). If no element has the name, the element stays where
layout put it, unless [position-visibility](#position-visibility): `anchor-valid` hides it.

**Default:** `auto` · **Inherited:** no · **Animates:** no

---

## position-area

Chooses where around the anchor the element goes.

Draw a noughts and crosses board over the anchor, with the anchor itself as the middle square. The anchor's edges split
the space around it into three columns and three rows, and `position-area` names a square. `top left` is the square above
and to the left. `bottom` is below:

<p><img src="../../../../../images/css/reference/motion/tooltips/position-area.webp" alt="Nine pictures of a brown button called Map, with a small gold tip in a different place around it in each: the corners, the sides, and over its middle" width="880"></p>

```css
.hint {
    position: absolute;
    position-anchor: --map;
    position-area: bottom;
}
```

**Values**

Write one word or two. **Two words choose a column and a row,** in either order. **One word takes the whole of the other
direction,** so `top` is centred above the anchor.

| Value | Where the element goes | Try |
|---|---|---|
| `top` | above | `position-area: top` |
| `bottom` | below | `position-area: bottom` |
| `left` | to the left | `position-area: left` |
| `right` | to the right | `position-area: right` |
| `center` | over the anchor's middle | `position-area: center` |
| `top left`, or any other pair | that corner | `position-area: top left` |
| `none` | nowhere: the element is placed by its own [top and left](position.md#top) | `position-area: none` |

**How it combines:** the element keeps the size layout gave it, and its [margin](../basics/spacing.md#margin) is the gap. When a
[fallback](#position-try-fallbacks) flips the area, the margin flips with it.

**Default:** `none` · **Inherited:** no · **Animates:** no

### Line up an edge with span-

A word that starts with `span-` covers two squares: the middle one and one side. That lines up one edge of the element
with one edge of the anchor, which is what a menu under a button wants:

<p><img src="../../../../../images/css/reference/motion/tooltips/position-area-span.webp" alt="Four pictures of the tip: below the button with their left edges lined up; below with right edges lined up; right of it with top edges lined up; and left of it with bottom edges lined up" width="480"></p>

| Value | What it covers | Try |
|---|---|---|
| `span-right` | the middle column and the right one, so the left edges line up | `position-area: bottom span-right` |
| `span-left` | the middle column and the left one, so the right edges line up | `position-area: bottom span-left` |
| `span-bottom` | the middle row and the one below, so the top edges line up | `position-area: right span-bottom` |
| `span-top` | the middle row and the one above, so the bottom edges line up | `position-area: left span-top` |
| `span-all` | all three | `position-area: top span-all` |

### The other words for the same places

CSS from the web often names the sides differently. CrystalGUI always lays out from left to right and top to bottom, so
each of these is one of the words above. [Logical properties](../../logical-properties.md) explains *block* and *inline*.

| Value | Is the same as |
|---|---|
| `block-start` | `top` |
| `block-end` | `bottom` |
| `inline-start` | `left` |
| `inline-end` | `right` |
| `x-start` | `left` |
| `x-end` | `right` |
| `y-start` | `top` |
| `y-end` | `bottom` |
| `start` | `top` or `left`, whichever way the word is being used for |
| `end` | `bottom` or `right`, whichever way the word is being used for |
| `span-block-start` | `span-top` |
| `span-block-end` | `span-bottom` |
| `span-inline-start` | `span-left` |
| `span-inline-end` | `span-right` |
| `span-x-start` | `span-left` |
| `span-x-end` | `span-right` |
| `span-y-start` | `span-top` |
| `span-y-end` | `span-bottom` |
| `span-start` | `span-top` or `span-left` |
| `span-end` | `span-bottom` or `span-right` |

Each of them also has a form with `self` in it, which is the same again: `self-start`, `self-end`, `self-block-start`,
`self-block-end`, `self-inline-start`, `self-inline-end`, `x-self-start`, `x-self-end`, `y-self-start`, `y-self-end`,
`span-self-start`, `span-self-end`, `span-self-block-start`, `span-self-block-end`, `span-self-inline-start`,
`span-self-inline-end`, `span-x-self-start`, `span-x-self-end`, `span-y-self-start` and `span-y-self-end`.

---

## position-try-fallbacks

Gives the element other places to go when it wouldn't fit where [position-area](#position-area) puts it.

A hint above a button is fine in the middle of a window. Move the button to the top and there's no room above it. This says *try below instead*:

```css
.hint {
    position: absolute;
    position-anchor: --map;
    position-area: top;
    position-try-fallbacks: flip-block;
}
```

While there's room above, the hint is above. When there isn't, it's below, with its margin flipped too, so the gap stays
between it and the button.

Here the *Map* button is in a small window, first with room above it, then right against the top. The last card has no
fallback, and uses [position-visibility](#position-visibility): `no-overflow` instead:

<p><img src="../../../../../images/css/reference/layout/positioning/anchor-positioning/fallbacks.webp" alt="The Map button and its gold hint, Open the map, three times. With room above, the hint is above the button. With the button against the top of the window, flip-block puts the hint below it. With no fallback and position-visibility no-overflow, the hint doesn't fit above, so it's hidden" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.field {
    position: relative;
    width: 100%; height: 100%;
}
.who {
    position: absolute; left: 110px;
    width: 110px; height: 52px;
    align-items: center; justify-content: center;
    anchor-name: --map;
}
.hint {
    position: absolute;
    margin-bottom: 8px; padding: 6px 12px;
    position-anchor: --map; position-area: top;
}
```

</details>

**Values**

Write one, or several with commas. They're tried in order, and the first that fits is used.

| Value | What it tries | Try |
|---|---|---|
| `flip-block` | the same place on the other side of the anchor, up for down | `position-try-fallbacks: flip-block` |
| `flip-inline` | the same place on the other side, left for right | `position-try-fallbacks: flip-inline` |
| `flip-start` | the two directions swapped, so below becomes to the right | `position-try-fallbacks: flip-start` |
| an area | that [position-area](#position-area) | `position-try-fallbacks: right, left` |
| the name of a [@position-try](#position-try-rule) rule | that rule's area and margin | `position-try-fallbacks: --under-with-room` |
| `none` | nothing else is tried | `position-try-fallbacks: none` |

**How it combines:** a place fits when the whole element is inside its parent, the element you appended it to. So
append the hint to something as big as the space it may use: in a small row, nothing above the row counts as room. With
[position-visibility](#position-visibility): `no-overflow`, the element is hidden when none of them fits.

**Default:** `none` · **Inherited:** no · **Animates:** no

---

<a id="position-try-rule"></a>
## @position-try

A fallback that you write out and name yourself, for when a flip isn't what you want. This one puts the hint underneath,
with more space than it has above:

```css
@position-try --under-with-room {
    position-area: bottom;
    margin-top: 12px;
}

.hint {
    position: absolute;
    position-anchor: --map;
    position-area: top;
    position-try-fallbacks: --under-with-room, left;
}
```

The name starts with two hyphens. Above is tried first, then `--under-with-room`, then the left.

**What it can hold**

| Line | What it does |
|---|---|
| `position-area` | where the element goes, for this try |
| `margin` | its margin for this try, in `px` |
| `margin-top`, `margin-right`, `margin-bottom` or `margin-left` | one side of that margin, in `px` |

Anything it doesn't say stays as the element has it. It can't change the element's size, and any other line in it is
skipped, with a message in the game's log.

---

## position-try-order

Chooses between the places that fit. Normally the first one wins. A long menu would rather open wherever there's the
most room:

```css
.hint {
    position: absolute;
    position-anchor: --map;
    position-area: bottom;
    position-try-fallbacks: flip-block;
    position-try-order: most-height;
}
```

The *Map* button is near the bottom of its window, and the hint fits on either side of it. With `normal` it goes below,
where [position-area](#position-area) says. With `most-height` it goes above, where there's far more room:

<p><img src="../../../../../images/css/reference/layout/positioning/anchor-positioning/try-order.webp" alt="A Map button near the bottom of a slate window, twice. With position-try-order normal, its gold hint is below the button. With most-height, the hint is above the button, on the side with more room" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.field {
    position: relative;
    width: 100%; height: 100%;
}
.who {
    position: absolute; left: 110px; top: 164px;
    width: 110px; height: 46px;
    align-items: center; justify-content: center;
    anchor-name: --map;
}
.hint {
    position: absolute;
    margin-top: 6px; padding: 5px 12px;
    position-anchor: --map; position-area: bottom; position-try-fallbacks: flip-block;
}
```

</details>

**Values**

| Value | Which place it takes | Try |
|---|---|---|
| `normal` | the first that fits, in the order you wrote them | `position-try-order: normal` |
| `most-height` | the one with the most room from top to bottom | `position-try-order: most-height` |
| `most-width` | the one with the most room from left to right | `position-try-order: most-width` |
| `most-block-size` | the same as `most-height` | `position-try-order: most-block-size` |
| `most-inline-size` | the same as `most-width` | `position-try-order: most-inline-size` |

**How it combines:** it needs at least one [position-try-fallbacks](#position-try-fallbacks). With none, there's only one place to
choose.

**Default:** `normal` · **Inherited:** no · **Animates:** no

---

## position-try

Sets [position-try-order](#position-try-order) and [position-try-fallbacks](#position-try-fallbacks) in one line, the
order first.

```css
.menu {
    position-try: most-height flip-block, flip-inline;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| fallbacks on their own | those fallbacks, taking the first that fits | `position-try: flip-block, right` |
| an order, then fallbacks | those fallbacks, choosing between them by that order | `position-try: most-height flip-block` |

**How it combines:** it's a shorthand, so a later `position-try-order` or `position-try-fallbacks` changes that part again. Leave the
order out and it's `normal`.

**Default:** `normal none` · **Inherited:** no · **Animates:** no

---

## position-visibility

Chooses when the element isn't shown at all. A hint that belongs to a button in a list should go when the button is
scrolled away, instead of hanging in the air:

```css
.hint {
    position: absolute;
    position-anchor: --map;
    position-area: top;
    position-visibility: anchors-visible;
}
```

Here the *Map* row has a hint beside it, and the list scrolls the row out of sight and back:

<p><img src="../../../../../images/css/reference/layout/positioning/anchor-positioning/visibility.webp" alt="A clip of a scrolling list of names with a gold New! hint beside the Map row, twice. As the list scrolls down, the Map row goes out of the top. With always, the hint follows it up and hangs past the list's top edge. With anchors-visible, the hint goes as soon as the row is out of sight, and comes back when it scrolls back in" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.field {
    position: relative;
    width: 330px; height: 250px;
    justify-content: center;
}
.list {
    width: 150px; height: 150px;
    gap: 6px;
}
.map { anchor-name: --map; }
.hint {
    position: absolute;
    margin-left: 8px; padding: 4px 12px;
    position-anchor: --map; position-area: right;
}
```

</details>

For `no-overflow`, see the last card of the picture under [position-try-fallbacks](#position-try-fallbacks).

**Values**

You can write more than one, such as `anchors-visible no-overflow`. The element is hidden if any of them says so.

| Value | When the element isn't shown | Try |
|---|---|---|
| `anchors-visible` | while its anchor is scrolled out of sight | `position-visibility: anchors-visible` |
| `anchor-visible` | the same as `anchors-visible` | `position-visibility: anchor-visible` |
| `no-overflow` | while it doesn't fit in its area or in any of its fallbacks | `position-visibility: no-overflow` |
| `anchor-valid` | while [position-anchor](#position-anchor) names an anchor that isn't there | `position-visibility: anchor-valid` |
| `anchors-valid` | the same as `anchor-valid` | `position-visibility: anchors-valid` |
| `always` | never: it's shown wherever it ends up | `position-visibility: always` |

**How it combines:** it only decides whether the element shows. Where it goes is still [position-area](#position-area)'s.

**Default:** `anchors-visible` · **Inherited:** no · **Animates:** no

---

## anchor-scope

Keeps an anchor's name to one container, so the same name can be used again in the next one.

Say you have a list of quest cards, and each card has a button called `--claim` and a hint that follows `--claim`.
Without this, every hint finds the same button: the last card's. Put it on the card, and each hint finds the button in
its own card:

```css
.card {
    anchor-scope: --claim;
}
```

<p><img src="../../../../../images/css/reference/layout/positioning/anchor-positioning/anchor-scope.webp" alt="Two quest cards, each with a Claim button and a gold Ready! hint, twice. With anchor-scope none, both hints follow the last card's button, so they sit on top of each other above it and the first card has none. With anchor-scope --claim, each card's hint is above its own button" width="880"></p>

<details>
<summary>The CSS in this picture</summary>

Leaving out the background and the captions:

```css
.card {
    width: 150px; height: 120px;
    align-items: center; justify-content: flex-end;
    padding-bottom: 12px;
}
.claim {
    width: 100px; height: 40px;
    align-items: center; justify-content: center;
    anchor-name: --claim;
}
.hint {
    position: absolute;
    margin-bottom: 6px; padding: 4px 10px;
    position-anchor: --claim; position-area: top;
}
```

</details>

**Values**

| Value | What it does | Try |
|---|---|---|
| a name, or several with commas | those names are only found inside this element | `anchor-scope: --claim` |
| `all` | every name is only found inside this element | `anchor-scope: all` |
| `none` | nothing is kept in | `anchor-scope: none` |

**How it combines:** it keeps names in, not followers. An element inside the card can still follow an anchor outside it.

**Default:** `none` · **Inherited:** no · **Animates:** no

