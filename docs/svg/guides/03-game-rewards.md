---
title: "Game rewards: a coin, a key, a gem, a shield and a chest"
description: Draw five rewards that look solid and worth having, with nothing but flat shapes and a few shades of each colour.
sidebar_position: 3
kind: task
---

# Game rewards: a coin, a key, a gem, a shield and a chest

<!-- remake: python tools/studio/studio.py take svg/guides/03-game-rewards -->

A **reward** is a picture that has one job: to make somebody want it. You'll draw five of them, for a screen that gives players something each day:

<p><img src="../../../images/svg/guides/03-game-rewards/used.webp" alt="A clip of a dark blue screen that says Come back tomorrow for more, over five cards: Day 1 with a gold coin, Day 2 with a key, Day 3 with a blue gem, Day 4 with a red and gold shield, and Day 5 with a glowing treasure chest. The pointer presses Claim three times. Each time, the card that was lit goes grey, and the next one lights up" width="880"></p>

You'd want them in a shop, on a level-up screen, or beside the price of anything. And the way of drawing them isn't only for games: it's how you'd make a medal in a running app, or a gift in a store.

**Every shape in these pictures is flat.** There's one gradient in all five of them, for the glow behind the chest. What makes them look solid is which shade goes where, and that's what this page is about.

<p><img src="../../../images/svg/guides/03-game-rewards/five.webp" alt="The five drawings, big, on squared paper: the coin, the key, the gem, the shield and the chest" width="880"></p>

---

## What you need

- **[Introduction to SVG](../introduction/01-introduction-to-svg.md), as far as [Lesson 7: Colours and gradients](../introduction/07-colours-and-gradients.md).** You don't need the two guides before this one.
- **A fresh copy of [this guide's mod](../../../examples/svg/guides/03-game-rewards/),** open in the game. Copy the whole folder to a new place, start the game from there, and open *Daily Rewards* from the launcher. Its five
  cards are there, with nothing in them.
- **This folder, open in your editor:** `src/main/resources/assets/wolfquest/textures/gui`. It has the five empty drawings. When you save one, it appears on its card.

The paper is the one you know from your potion: `viewBox="0 0 120 120"`, with its middle at `60 60`.

---

## Where the light comes from

Hold a book under a lamp. The side that faces the lamp is bright, the side that faces away is dark, and the front is somewhere between. It's all one colour, and you see at least three.

So before you draw anything, decide two things, and keep to them:

1. **The light comes from the top left.** What faces that way gets the light shade, and what faces away gets the dark one. Every drawing on this page agrees, so they look as if they're lying on the same table.
2. **Each material has a few shades,** and not only one colour. This is the gold that you'll use for the coin, the key, the shield *and* the chest:

| Shade | Colour | Where it goes |
|---|---|---|
| shine | `#fff0b3` | thin edges that face the light |
| light | `#ffc93c` | most of it |
| dark | `#d98a1f` | what faces away |
| deep | `#8f5215` | the sides and undersides |

<p><img src="../../../images/svg/guides/03-game-rewards/light.webp" alt="The same gold bar twice. On the left it's one flat yellow shape. On the right its top is pale, its front is yellow and its end is dark, and it looks like a solid bar. An arrow shows the light coming from the top left" width="640"></p>

**Look at the darkest one.** It's brown, and not grey. As gold gets darker, it gets redder too. That's true of most warm colours, and it's the difference between gold and mustard.

---

## Coin

Start with a flat disc, in `coin.svg`:

```xml
  <circle cx="60" cy="56" r="48" fill="#ffc93c"/>
```

**Give it an edge.** A real coin has a side, and you'd see a little of it at the bottom. It's the same disc, in the deepest shade and `10` lower. It goes *behind*, so this line comes first:

```xml
  <circle cx="60" cy="66" r="48" fill="#8f5215"/>
```

**Press a hollow into it.** A coin's face is lower than its rim. The light comes from above, so the rim throws a thin shadow along the *top* of the hollow. That's two more discs, a dark one, then a lighter one that's a
bit smaller and `3` lower. What's left of the dark one is the shadow. These go at the end:

```xml
  <circle cx="60" cy="56" r="37" fill="#d98a1f"/>
  <circle cx="60" cy="59" r="34" fill="#f0a92e"/>
```

**Stamp a star on it.** The star is higher than the hollow, so it throws its own shadow downwards. Draw it twice again, first dark, then pale and `3` higher:

```xml
  <path d="M60 30 L68 48 L86 56 L68 64 L60 82 L52 64 L34 56 L52 48 Z" fill="#b96f14"/>
  <path d="M60 27 L68 45 L86 53 L68 61 L60 79 L52 61 L34 53 L52 45 Z" fill="#fff0b3"/>
```

<p><img src="../../../images/svg/guides/03-game-rewards/coin.webp" alt="Four sheets. A flat yellow disc. The disc with a brown edge showing under it. The disc with a darker round hollow, which has a thin shadow along its top. The finished coin, with a pale star that has a shadow under it" width="880"></p>

**That's the whole secret of this page.** Draw it dark, then draw it again in a lighter shade, a little way off. If the dark part shows *below*, it sticks out. If it shows *above*, it's been pressed in.

**You should see:** a thick gold coin on Day 1.

**If you don't:** if you only see a brown disc, its line comes after the others. It has to be the first.

> **Change it:** what if the *pale* star is the lower one? Guess, then try it: swap what's in the two stars' `d`s, and leave their colours where they are. The dark part shows above it now, so the star has been pressed into the coin.

---

## Key

A key is made of thick lines, so draw it as lines. And the coin's trick needs the same shape three times over. Copying a path three times is a nuisance: change one, and you'd have to change them all.

So draw it **once**, in `defs`, where nothing shows until somebody asks for it. In `key.svg`:

```xml
  <defs>
    <path id="key" d="M60 52 V108 M60 88 H78 M60 104 H74 M60 12 A20 20 0 1 0 60 52 A20 20 0 1 0 60 12"/>
  </defs>
```

There are four strokes of the pen in it, and each starts with an `M`: the long shaft, two teeth that stick out to the right, and a ring made of two half circles.

Save it. Nothing shows, and that's right: it's only been put away. **`use` takes it out and draws it.** It finds the path by its `id`, with a `#` in front, and it can say what colour and how thick:

```xml
  <g fill="none" stroke-linecap="round" stroke-linejoin="round">
    <use href="#key" stroke="#ffc93c" stroke-width="2"/>
  </g>
```

**You should see:** a thin gold key that stands upright, on Day 2. The group only holds what every line of it needs: no filling, and round ends.

**Make it thick.** Change the `2` to `13`. That's a gold bar bent into a key.

**Give it a side and a shine.** This is what `use` is for. Draw the same path twice more, each in its own way. The deep one goes *before* the gold one, and the shine goes *after* it:

```xml
    <use href="#key" stroke="#8f5215" stroke-width="13" x="4"/>
    <use href="#key" stroke="#ffc93c" stroke-width="13"/>
    <use href="#key" stroke="#fff0b3" stroke-width="3" x="-3"/>
```

`x` moves the whole copy sideways: `4` to the right for the key's side, and `3` to the left for the shine.

**Turn it.** Give the group a `transform`:

```xml
  <g transform="rotate(45 60 60)" fill="none" stroke-linecap="round" stroke-linejoin="round">
```

`rotate` has three numbers here: how far to turn, `45` degrees, then the point to turn round, `60 60`, which is the middle of the paper. Everything in the group turns, and the side with it. So *a bit to the right* becomes *a bit down and to the right*: away from the light, where a shadow belongs.

<p><img src="../../../images/svg/guides/03-game-rewards/key.webp" alt="Four sheets. The key as one thin upright line. The key as a thick gold line. The key with a brown side to the right of it and a pale shine along its left. The finished key, turned so that it slants" width="880"></p>

[Lesson 9: Reuse](../core/09-reuse.md) shows how far one shape can go.

**You should see:** a slanted gold key on Day 2.

**If you don't:** if there's nothing at all, check that `href` has its `#`, and that the name after it is the path's `id`.

> **Change it:** make the last tooth longer. Change `H74` to `H86` in the path. You've changed one number, and the side, the gold and the shine all have it.

---

## Gem

No thickness here, and no shine. A gem is all flat sides, and **each side gets one flat colour.** That's eight triangles.

Put its corners on the paper first. There are three along the top, four along the widest part, and one at the bottom:

<p><img src="../../../images/svg/guides/03-game-rewards/gem.webp" alt="Four sheets. The gem's eight corners as orange dots, joined with thin lines. The five upper triangles, from pale on the left to blue on the right, with a nearly white one in the middle. The three lower triangles. The finished gem" width="880"></p>

Then each triangle joins three of them. The top five, in `gem.svg`:

```xml
  <path d="M34 20 L8 50 H40 Z" fill="#7fe3ff"/>
  <path d="M34 20 H60 L40 50 Z" fill="#bdf4ff"/>
  <path d="M60 20 L80 50 H40 Z" fill="#f0fdff"/>
  <path d="M60 20 H86 L80 50 Z" fill="#7fe3ff"/>
  <path d="M86 20 L112 50 H80 Z" fill="#36b3ee"/>
```

And the bottom three, which all meet at `60 110`:

```xml
  <path d="M8 50 H40 L60 110 Z" fill="#4cc6f5"/>
  <path d="M40 50 H80 L60 110 Z" fill="#2396dc"/>
  <path d="M80 50 H112 L60 110 Z" fill="#1569b0"/>
```

**Read the colours from left to right.** The lower three go from light to dark, away from the lamp. The upper ones do as well, except for the triangle in the middle. That one's nearly white, because it's where the lamp shines straight back at you. One
very bright side is what makes something look like glass or stone, and not like paper.

**Neighbours have to use exactly the same corners.** The first triangle ends at `40 50`, and the second one goes there too. If one of them said `41 50`, you'd see a crack.

**You should see:** a bright blue gem on Day 3.

---

## Shield

A shield is one curved shape, and a fold down its middle. The left side faces the lamp, and the right side doesn't.

You only need two paths for that. **First, the whole shield, in the darker shade.** In `shield.svg`:

```xml
  <path d="M60 6 C76 17 92 21 108 21 V56 C108 86 87 105 60 116 C33 105 12 86 12 56 V21 C28 21 44 17 60 6 Z" fill="#e0a02e"/>
```

It goes all the way round. It starts at the top point, goes down the right side to the tip, and comes back up the left. Save it: it's a shield, and it's flat.

**Then its left half again, in the lighter shade:**

```xml
  <path d="M60 6 C44 17 28 21 12 21 V56 C12 86 33 105 60 116 Z" fill="#ffd257"/>
```

This one goes down the left side only, and its `Z` closes it with a straight line up the middle. That line is the fold. Save again, and the shield bends.

Then do it again, about `10` further in, with two reds. The gold that still shows is the rim:

```xml
  <path d="M60 18 C74 26 86 30 98 31 V56 C98 80 81 95 60 105 C39 95 22 80 22 56 V31 C34 30 46 26 60 18 Z" fill="#8e1f35"/>
  <path d="M60 18 C46 26 34 30 22 31 V56 C22 80 39 95 60 105 Z" fill="#c23548"/>
```

And once more, for a crown:

```xml
  <path d="M40 74 L35 45 L49 57 L60 38 L71 57 L85 45 L80 74 Z" fill="#e0a02e"/>
  <path d="M40 74 L35 45 L49 57 L60 38 V74 Z" fill="#ffd257"/>
```

<p><img src="../../../images/svg/guides/03-game-rewards/shield.webp" alt="Four sheets. A gold shield in one flat shade. The same with its left half lighter, so it has a fold. A smaller red shield on it, folded in the same way. The finished shield, with a folded gold crown" width="880"></p>

All three folds are at `60`, so they line up, and your eye reads them as one bent sheet of metal.

**You don't work out curves like these. You try them.** Draw your own shield with straight lines first, only `M` and `L`. When its corners are right, turn one `L` into a `C`, save, and move its two extra points until you like the bend.
Then the next one. When one side's done, the other is its mirror.

**You should see:** a red shield with a gold rim and a crown on Day 4.

**If you don't:** if a half is missing its curve, compare its numbers with the end of the first path. They're the same points, in the other direction.

> **Change it:** it's your shield. Take out the crown, and put the coin's two stars there, or the first letter of your game.

---

## Chest

The last one is worth more than the others, so it has more in it. But look at the strip under the code: it's all rectangles, and one new idea at the end.

**The wood,** in `chest.svg`. The lower part is a rectangle, with a lighter strip along its top, where the light still reaches. The lid is the same, with two round corners:

```xml
  <path d="M12 50 V38 A24 24 0 0 1 36 14 H84 A24 24 0 0 1 108 38 V50 Z" fill="#a85f2e"/>
  <path d="M12 38 A24 24 0 0 1 36 14 H84 A24 24 0 0 1 108 38 Z" fill="#c97b42"/>
  <rect x="12" y="60" width="96" height="48" rx="4" fill="#7a3f1a"/>
  <rect x="12" y="60" width="96" height="16" fill="#96532a"/>
```

There's a gap between them, from `50` to `60`. Leave it for now, and save after each part, so you can see it grow.

**The metal.** Two straps go over the lid and down the front. The left one is light, and the right one is dark. They start at `17` on the outside and `14` on the inside, because the lid's corner is still curving there. Then there's a lock:

```xml
  <path d="M26 17 L40 14 V50 H26 Z M26 60 H40 V108 H26 Z" fill="#ffc93c"/>
  <path d="M80 14 L94 17 V50 H80 Z M80 60 H94 V108 H80 Z" fill="#d98a1f"/>
  <rect x="48" y="44" width="24" height="28" rx="4" fill="#ffc93c"/>
  <path d="M60 53 V62" stroke="#5c3210" stroke-width="6" stroke-linecap="round"/>
```

**And now the gap.** The lid's open, just a crack, and something in there is shining. These lines go *first*, so that the chest is in front of them:

```xml
  <defs>
    <radialGradient id="light">
      <stop offset="0" stop-color="#ffd257"/>
      <stop offset="1" stop-color="#ffd257" stop-opacity="0"/>
    </radialGradient>
  </defs>
  <circle cx="60" cy="56" r="60" fill="url(#light)"/>
  <rect x="16" y="46" width="88" height="18" fill="#fff0b3"/>
```

The rectangle is the light in the crack. The circle is the glow in the air: gold in its middle, and nothing at all at its edge.

<p><img src="../../../images/svg/guides/03-game-rewards/chest.webp" alt="Four sheets. A brown wooden chest and its lid, with a gap between them. The same with two gold straps. The same with a lock over the gap. The finished chest, with pale light in the gap and a gold glow all round it" width="880"></p>

**You should see:** a chest on Day 5, and you want to know what's in it.

**If you don't:** if the chest has a hard gold disc behind it, `stop-opacity="0"` is missing from the second `stop`.

Here are the three changes on this page:

<p><img src="../../../images/svg/guides/03-game-rewards/changes.webp" alt="Three drawings. The coin with its star pressed in, so the dark edge is above it. The key, whose last tooth is twice as long. The shield with a pale star in place of its crown" width="660"></p>

---

## The same drawing, in another metal

A game has more than one coin. You don't draw the second one: you change the shades, and leave the shapes alone.

<p><img src="../../../images/svg/guides/03-game-rewards/materials.webp" alt="Six drawings. The coin in gold, silver and bronze. The gem as a blue diamond, a red ruby and a green emerald" width="880"></p>

| Instead of gold | shine `#fff0b3` | light `#ffc93c` | hollow `#f0a92e` | dark `#d98a1f` | star's shadow `#b96f14` | deep `#8f5215` |
|---|---|---|---|---|---|---|
| **silver** | `#ffffff` | `#d5dce8` | `#b9c3d3` | `#8f9bb0` | `#7a869c` | `#56607a` |
| **bronze** | `#ffdcb8` | `#d98b52` | `#c4753f` | `#9c5328` | `#854320` | `#5e2c14` |

| Instead of a diamond | The top five, from the left | The bottom three |
|---|---|---|
| **ruby** | `#ff8fa0`, `#ffc4cc`, `#fff1f3`, `#ff8fa0`, `#e8425e` | `#f0607a`, `#c9234a`, `#8c1235` |
| **emerald** | `#7ff0b0`, `#c0fbd8`, `#f0fff6`, `#7ff0b0`, `#2fc27a` | `#4fd894`, `#1d9d62`, `#0f6b45` |

Bronze, silver and gold, or a gem for each rarity: that's a whole reward table from two drawings.

---

## Use them in your own app

Each card holds an [SvgElement](../reference/java.md) with one of your files, and its words:

```java
SvgElement picture = new SvgElement("wolfquest:textures/gui/" + name + ".svg");
picture.addClass("picture");
```

```css
.picture {
    width: 112px;
    height: 112px;
}
```

**Show which one is next, and which ones are gone.** The Java gives today's card the class `today`, and one that's been claimed the class `claimed`. CSS takes the colour out of a picture without
touching the file:

```css
.claimed .picture {
    filter: grayscale(1);
    opacity: 0.35;
}
```

So nobody has to draw a grey coin. [filter](../../css/reference/images/filters.md) can also brighten a picture, or change its colour.

**These don't follow your text's colour,** as a tool icon does, and they shouldn't. They have their own colours, so they look the same on any page.

All of it is in the [finished mod](../../../examples/svg/guides/03-game-rewards-finished/).

---

## If it looks wrong

| What you see | What to look for |
|---|---|
| **it looks flat** | the shades are too close to each other. Squint at it: you should still see three |
| **it looks as if it's lit from everywhere** | something has its light side on the right, or at the bottom |
| **a thin crack between two shapes** | a corner that isn't the same in both |
| **the order is wrong** | what's first in the file is at the back: glow, then sides, then fronts, then shine |
| **it's dull next to other games' art** | your light shade isn't light enough. Try the shine in only one small place, and nearly white |

---

## Next

These don't move, and they don't answer anybody. [Page 4: Icons that change: a menu, an eye, a speaker, a battery and a sun](04-icons-that-change.md) has icons that show what's going on *right now*, and glide from one state to the next.
