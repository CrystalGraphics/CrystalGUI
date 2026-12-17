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

<p><img src="../../../../images/css/reference/layout/grid-lanes/overview.webp" alt="The same six coloured cards of different heights, twice. With display: grid they are in two rows, with holes under the short cards. With display: grid-lanes each card moves up under the card above it, with no holes" width="724"></p>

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

Here the same eight numbered cards are in three lanes, first with no span, then with card 3 two lanes wide:

<p><img src="../../../../images/css/reference/layout/grid-lanes/span.webp" alt="Eight numbered cards of different heights in three lanes, twice. With no span, each card is one lane wide. With grid-column span 2 on card 3, it stretches across two lanes, and the cards after it fill in around it" width="880"></p>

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

Here are the eight cards in three columns, filled three ways. The numbers show the order the cards were placed in:

<p><img src="../../../../images/css/reference/layout/grid-lanes/direction.webp" alt="The eight numbered cards in three lanes, three times. With column, card 1 is at the top left and the lanes fill downwards. With column fill-reverse, the lanes fill from the bottom up, so card 1 is at the bottom left. With column track-reverse, card 1 is in the right-hand lane" width="880"></p>

**Values**

Write `row` or `column` first. Either of the two other words, or both, can follow it.

| Value | What it does | Try |
|---|---|---|
| `normal` | the lanes are columns if you wrote `grid-template-columns`, and rows if you only wrote `grid-template-rows` | `grid-lanes-direction: normal` |
| `column` | the lanes are columns, filling downwards | `grid-lanes-direction: column` |
| `row` | the lanes are rows, filling to the right | `grid-lanes-direction: row` |
| `fill-reverse`, after `row` or `column` | each lane fills from its other end: columns from the bottom up, rows from the right | `grid-lanes-direction: column fill-reverse` |
| `track-reverse`, after `row` or `column` | the lanes are counted from the other side, so the first card goes in the last lane | `grid-lanes-direction: column track-reverse` |

**How it combines:** [grid-lanes](#grid-lanes) sets it too, so write `grid-lanes-direction` after `grid-lanes` to change only
the direction. `track-reverse` changes which lane is lane 1 for [grid-lanes-pack](#grid-lanes-pack) and for a card
pinned with `grid-column: 1`.

**Default:** `normal` · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment

---

## grid-lanes-pack

Chooses which lane a card takes when several are a tie. Lanes are a tie when they're within
[fit-tolerance](#fit-tolerance) of the shortest.

```css
.wall {
    display: grid-lanes;
    grid-template-columns: 1fr 1fr 1fr;
    grid-lanes-pack: dense;
}
```

Say all three lanes are the same length, and the last card went in lane 2. With `normal`, the next card goes in lane 3.
With `dense`, it goes in lane 1.

The difference shows best when every lane is a tie. With [fit-tolerance](#fit-tolerance): `infinite`, all three lanes
always tie, whatever their length:

<p><img src="../../../../images/css/reference/layout/grid-lanes/pack.webp" alt="The eight numbered cards, twice, with fit-tolerance infinite. With grid-lanes-pack normal, they go in lane 1, 2, 3, 1, 2, 3 and so on, across in order. With dense, every card goes in lane 1, so all eight are stacked in one column" width="880"></p>

**Values**

| Value | Which of the lanes that tie the card takes | Try |
|---|---|---|
| `normal` | the next one after the last card's lane, going back to lane 1 after the last lane. Cards read across in order | `grid-lanes-pack: normal` |
| `dense` | the first, counting from lane 1, whichever lane the last card went in | `grid-lanes-pack: dense` |

**How it combines:**

- **A card always goes at the end of a lane.** Neither value puts it back into room higher up, such as the room a card
  that spans two lanes leaves above it in the shorter one.
- **With `fit-tolerance: infinite`, every lane is a tie,** so `dense` puts every card in lane 1.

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

The same eight cards with three tolerances. As it grows, cards stop going to the strictly shortest lane and go round the
lanes in order instead:

<p><img src="../../../../images/css/reference/layout/grid-lanes/tolerance.webp" alt="The eight numbered cards in three lanes, three times. With fit-tolerance 0, each card goes in the strictly shortest lane, so card 8 goes under card 6. With normal, lanes within 20 pixels tie, and card 8 goes in the third lane instead. With infinite, the cards go 1, 2, 3, 1, 2, 3 across, however tall each lane gets" width="880"></p>

**Values**

| Value | What it does | Try |
|---|---|---|
| `normal` | lanes within one [font-size](../text/fonts.md#font-size) of the shortest are a tie. With `20px` text, that's `20px` | `fit-tolerance: normal` |
| a length | lanes within that much are a tie. `0` means only lanes of exactly the same length | `fit-tolerance: 40px` |
| a percentage | lanes within that part of the container's width are a tie, for columns. For rows, part of its height. In a `300px` wide container, `10%` is `30px` | `fit-tolerance: 10%` |
| `infinite` | every lane is a tie, so with [grid-lanes-pack](#grid-lanes-pack): `normal` the cards go in lane 1, 2, 3, 1, 2, 3, however tall they are | `fit-tolerance: infinite` |

**How it combines:** it decides which lanes tie, and [grid-lanes-pack](#grid-lanes-pack) decides which of them the card takes.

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

<p><img src="../../../../images/css/reference/layout/grid-lanes/shorthand.webp" alt="The eight numbered cards twice. With grid-lanes repeat(3, 1fr) column, three lanes of the same width. With grid-lanes repeat(2, 1fr), two wider lanes, with the cards stretched across them" width="880"></p>

**At the moment, lanes of different widths come out the wrong way round:** with `1fr 2fr`, the first lane is the wide one.
Lanes of the same width, such as `repeat(3, 1fr)`, are as you write them.

**Values**

| Value | What it does | Try |
|---|---|---|
| sizes | those lanes, with [grid-lanes-direction](#grid-lanes-direction) back at `normal` | `grid-lanes: 1fr 2fr` |
| sizes and `column` | columns of those sizes | `grid-lanes: 1fr 1fr 1fr column` |
| sizes and `row` | rows of those sizes | `grid-lanes: 80px 80px row` |
| with `fill-reverse` or `track-reverse` | what that word does above. It needs `row` or `column` written too | `grid-lanes: 1fr 1fr column fill-reverse` |

**How it combines:** it also sets [grid-template-columns](grid.md#grid-template-columns), [grid-template-rows](grid.md#grid-template-rows)
and [grid-template-areas](grid.md#grid-template-areas): the lanes go in one of the first two, the other goes back to
`none`, and so do the areas, unless you add their names in quotes.

**Default:** no lanes · **Inherited:** no · **Animates:** no

**Used in:** no guides at the moment
