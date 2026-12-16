---
title: "Grid lanes: stack cards of different heights, like a masonry wall"
description: Every property for packing elements of different sizes into columns or rows without leaving holes.
sidebar_position: 10
kind: reference
---

# Grid lanes: stack cards of different heights, like a masonry wall

<!-- remake: python tools/studio/studio.py take css/reference/layout/grid-lanes -->

Think of pinning photos to a board in three columns. A tall photo, a short one, a wide landscape. You don't line them up
in rows: each new photo goes wherever a column has run shortest, straight under the last photo in it. **Grid lanes is
how CSS lays elements out like that.** Each column is a **lane**, and each element drops into the shortest lane.

An ordinary [grid](grid.md) can't do this. It has rows, and a row is as tall as its tallest element, so a short card
next to a tall one leaves a hole under it. Grid lanes has no rows, so there's no hole. The web also calls it a *masonry*
layout, after the way a mason fits stones of different sizes into a wall.

### The container and the cards inside it

Grid lanes involves two kinds of element: a **container**, and the **elements directly inside it**. You make them in
Java, as you would for a grid:

```java
UIElement wall = new UIElement();                  // the container
wall.addClass("wall");
for (Quest quest : quests) {
    UIElement card = new UIElement();              // one card, as tall as its text
    card.addClass("card");
    card.append(new UIText(quest.description()));
    wall.append(card);
}
```

In CSS, two lines do it. `display` switches grid lanes on, and
[grid-template-columns](grid.md#grid-template-columns) says how many lanes there are and how wide:

```css
.wall {
    display: grid-lanes;
    grid-template-columns: 1fr 1fr 1fr;   /* three lanes, sharing the width */
    gap: 8px;
}
```

The first three cards start at the top, one in each lane. The fourth goes under whichever of those is shortest, the
fifth under whichever is shortest then, and so on. Each card is as wide as its lane and as tall as its contents.

### The parts

- **A lane** is one column of the template. [gap](flexbox.md#gap) is the space between lanes, and between the cards in
  a lane.
- **A card** is an element directly inside the container. It's in one lane, unless it
  [spans several](#a-card-in-more-than-one-lane).

### When to use it

Use grid lanes for a wall of things whose heights you don't know and don't need to match: screenshots, notes, quest
descriptions, patch notes. **If things have to line up across as well as down,** such as an inventory or a table of
prices, use a [grid](grid.md). If they're all one line, use [flexbox](flexbox.md).

| Property | What it does |
|---|---|
| [display](#display-grid-lanes): `grid-lanes` | switches grid lanes on |
| [grid-lanes-direction](#grid-lanes-direction) | makes the lanes rows, or fills them from the other end |
| [grid-lanes-pack](#grid-lanes-pack) | whether a card may go back to fill a gap |
| [fit-tolerance](#fit-tolerance) | how much shorter a lane has to be to win the next card |
| [grid-lanes](#grid-lanes) | the lanes and their direction, in one line |
| [max-content-sizing](#max-content-sizing) | makes a card only as wide as its longest line |

---

## display: grid-lanes

Makes a container lay the elements inside it out in lanes. The lanes themselves come from
[grid-template-columns](grid.md#grid-template-columns), written as for any grid.

```css
.wall {
    display: grid-lanes;
    grid-template-columns: repeat(4, 1fr);
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `grid-lanes` | the container is laid out in lanes | `display: grid-lanes` |
| `inline-grid-lanes` | the same, for a container that sits in a [paragraph](inline-flow.md) | `display: inline-grid-lanes` |

### A card in more than one lane

A card says which lane it wants, or how many, with [grid-column](grid.md#grid-column), as it would in a grid:

```css
.card.featured {
    grid-column: span 2;    /* two lanes wide, wherever two are shortest */
}

.card.pinned {
    grid-column: 1;         /* always in the first lane */
}
```

**Default:** [display](position-and-stacking.md#display) starts as `flex` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## grid-lanes-direction

Chooses whether the lanes are columns or rows, and which end they fill from.

```css
.shelf {
    display: grid-lanes;
    grid-template-rows: 80px 80px;
    grid-lanes-direction: row;
}
```

The shelf has two lanes running left to right, each `80px` tall. Each new card goes on the end of whichever row is
shortest.

**Values**

Write `row` or `column` first. Either of the two other words, or both, can follow it.

| Value | What it does | Try |
|---|---|---|
| `normal` | the lanes are columns if you wrote `grid-template-columns`, and rows if you only wrote `grid-template-rows` | `grid-lanes-direction: normal` |
| `column` | the lanes are columns, filling downwards | `grid-lanes-direction: column` |
| `row` | the lanes are rows, filling to the right | `grid-lanes-direction: row` |
| `fill-reverse`, after `row` or `column` | each lane fills from its other end: columns from the bottom up, rows from the right | `grid-lanes-direction: column fill-reverse` |
| `track-reverse`, after `row` or `column` | the lanes are counted from the other side, so the first card goes in the last lane | `grid-lanes-direction: column track-reverse` |

**Default:** `normal` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## grid-lanes-pack

Chooses whether a later card may go back into room that earlier cards left behind.

The difference shows with a card that spans two lanes. It has to start below the longer of its two lanes, which can leave
room empty above it in the shorter one.

```css
.wall {
    display: grid-lanes;
    grid-template-columns: 1fr 1fr 1fr;
    grid-lanes-pack: dense;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | when several lanes are about as short as each other, the card takes the next one along from the last card's, so cards read across in order | `grid-lanes-pack: normal` |
| `dense` | the card takes the first place that's short enough, counting from the first lane, whichever lane the last card went in | `grid-lanes-pack: dense` |

**Default:** `normal` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## fit-tolerance

Chooses how close in height two lanes have to be to count as equally short.

Without it, a lane that's one pixel shorter would always win the next card, and cards that look level would fill in a
scrambled order. Lanes within this much of the shortest are a tie, and a tie goes to the next lane along.

```css
.wall {
    display: grid-lanes;
    grid-template-columns: 1fr 1fr 1fr;
    fit-tolerance: 40px;
}
```

Say the lanes are `200px`, `230px` and `260px` long so far. The first two are within `40px` of the shortest, so the next
card can go in either, and takes whichever comes next in order. The third is `60px` longer, so it's out.

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | lanes within one [font-size](../text/fonts.md#font-size) of the shortest are a tie. With `20px` text, that's `20px` | `fit-tolerance: normal` |
| a length | lanes within that much are a tie. `0` means only lanes of exactly the same length | `fit-tolerance: 40px` |
| a percentage | lanes within that part of the container's width are a tie, for columns. For rows, part of its height | `fit-tolerance: 10%` |
| `infinite` | every lane is a tie, so the cards go in lane 1, 2, 3, 1, 2, 3, however tall they are | `fit-tolerance: infinite` |

**Default:** `normal` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## grid-lanes

Sets the lanes and their direction in one line. Write the lanes' sizes, as
[grid-template-columns](grid.md#grid-template-columns) takes them, then `row` or `column` if you want to say which.

```css
.wall {
    display: grid-lanes;
    grid-lanes: repeat(3, 1fr) column;
}
```

It doesn't switch grid lanes on, so `display: grid-lanes` is still needed.

**Values**

| Value | What it does | Try |
|---|---|---|
| sizes | those lanes, with [grid-lanes-direction](#grid-lanes-direction) back at `normal` | `grid-lanes: 1fr 2fr` |
| sizes and `column` | columns of those sizes | `grid-lanes: 1fr 1fr 1fr column` |
| sizes and `row` | rows of those sizes | `grid-lanes: 80px 80px row` |
| with `fill-reverse` or `track-reverse` | what that word does above. It needs `row` or `column` written too | `grid-lanes: 1fr 1fr column fill-reverse` |

**Default:** no lanes · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## max-content-sizing

Makes an element whose width comes from its text exactly as wide as the longest line, once the text has wrapped.

Think of a speech bubble that may be up to `220px` wide, holding *Meet me at the windmill*. If the words wrap after
*the*, the longest line might only be `150px`, but the bubble stays `220px`, with empty space down its right side. This
takes that space away:

```css
.bubble {
    width: fit-content;
    max-width: 220px;
    max-content-sizing: shrink-to-fit;
}
```

**Values**

| Value | What it does | Try |
|---|---|---|
| `auto` | the element is as wide as the room its text was given to wrap in | `max-content-sizing: auto` |
| `shrink-to-fit` | the element is as wide as the longest line the text wrapped to. The lines stay where they were | `max-content-sizing: shrink-to-fit` |

**How it combines:** it only does something if the element's [width](size.md#width) is `fit-content` or `max-content`.
With any other width, there's nothing for it to shrink.

**Default:** `auto` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment
