---
title: "Mixins and functions: reuse whole sets of styles"
description: Dress four loot cards, from common to legendary, with one line each, by giving a whole look a name.
sidebar_position: 15
kind: lesson
---

# Mixins and functions: reuse whole sets of styles

<!-- remake: python tools/studio/studio.py take css/core/14-mixins-and-functions -->

In a good loot game you know what you've got before you read a word. Grey is junk. Blue is nice. Purple makes you sit up. And
when something **orange** drops, you shout for your friends.

Every one of those cards is dressed the same way: a border, a bit of light behind the picture and a glow around the edge. The
only thing that changes is the colour. But to write them in CSS, you'd type the same lines again and again, four times over.
Then one day you'd make the glow a little bigger, and have to find all four.

**A mixin is a whole look with a name.** You write it once, and any rule can have it in one line. By the end of this lesson
each of these cards is dressed by a single line of its own:

<img src="../../../images/css/core/14-mixins-and-functions/finished.webp" alt="Four loot cards on a dark background. A stick has a grey frame and no glow. A bow has a blue frame, blue light behind it and a soft blue glow. A crystal ball is purple and glows more. A dragon called Emberwing is orange, with a big bright glow. Each has its rarity on a label in its own colour" width="860">

**Get ready to:**

- give a set of styles a name with `@mixin`, and wear it with `@apply`
- leave a blank in it, so each card can fill in its own colour
- write sums of your own with `@function`
- invent a new rarity in one line

---

## Where you'd use it

When a whole *look* keeps coming back with one thing changed. In each of these the look is written once, and every colour you see
is one `@apply` line:

<p><img src="../../../images/css/core/14-mixins-and-functions/make.webp" alt="Four small game UIs. Four computer keys in white, green, gold and red. Three pop-up messages in green, red and blue. Three round orbs for health, mana and stamina. Three thick buttons in green, blue and orange" width="880"></p>

- **Keys:** one `--key`, in four colours.
- **Messages:** one `--toast`.
- **Orbs:** one `--orb`.
- **Buttons:** one `--chunky`.

<details>
<summary>The CSS for these</summary>

**Keys**

```css
@mixin --key(--c) {
    background: var(--c);
    box-shadow: 0 8px 0 color-mix(in srgb, var(--c) 55%, black);
}
.grid {
    width: 180px;
    flex-direction: row; flex-wrap: wrap; gap: 18px;
}
.k {
    width: 74px; height: 70px;
    align-items: center; justify-content: center;
    border-radius: 14px;
}
.k text {
    color: #1d2431;
    font-size: 32px; font-weight: bold;
}
.w { @apply --key(#f1f5f9); }
.a { @apply --key(#6fdc8c); }
.s { @apply --key(#ffd257); }
.d { @apply --key(#ff7b6b); }
```

**Messages**

```css
@mixin --toast(--c) {
    border-left: 8px solid var(--c);
    background: color-mix(in srgb, var(--c) 25%, #141a26);
}
.col { width: 230px; gap: 12px; }
.x { padding: 11px 14px; border-radius: 12px; }
.x text { font-size: 18px; font-weight: bold; }
.a { @apply --toast(#54d98c); }
.b { @apply --toast(#ff6b5e); }
.c { @apply --toast(#5fb4ff); }
```

**Orbs**

```css
@mixin --orb(--c) {
    border: 4px solid color-mix(in srgb, var(--c) 45%, white);
    background: radial-gradient(circle at 35% 30%, white, var(--c) 45%, color-mix(in srgb, var(--c) 40%, black));
}
.row { flex-direction: row; gap: 10px; }
.o {
    width: 80px; height: 80px;
    align-items: center; justify-content: center;
    border-radius: 40px;
}
.o text { font-size: 30px; }
.a { @apply --orb(#e03c3c); }
.b { @apply --orb(#3c7be0); }
.c { @apply --orb(#e0b03c); }
```

**Buttons**

```css
@mixin --chunky(--c) {
    background: linear-gradient(to bottom, color-mix(in srgb, var(--c) 70%, white), var(--c));
    box-shadow: 0 6px 0 color-mix(in srgb, var(--c) 50%, black);
}
.col { gap: 18px; }
.x {
    width: 180px; height: 44px;
    align-items: center; justify-content: center;
    border-radius: 14px;
}
.x text { font-size: 22px; font-weight: bold; }
.a { @apply --chunky(#3fae5f); }
.b { @apply --chunky(#3f86d8); }
.c { @apply --chunky(#e8862b); }
```

</details>

---

## Two things you keep repeating

Picture ordering at a café:

- *"The usual."* That's a **set**: a flat white, oat milk, no sugar. You agreed what it means once, and now it's one word.
- *"Coffee for however many of us turn up."* That's a **sum**: the answer depends on a number you hand over.

CSS has one tool for each: **`@mixin` for the set, and `@function` for the sum.** We'll take them in that order.

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished.**
- **[Lesson 13, Variables: reuse colours and sizes](13-variables.md), or enough of it** to read `var(--colour)`.
- **A fresh copy of [this lesson's mod](../../../examples/css/core/14-mixins-and-functions/),** open in the game. This lesson leaves the quest
  board behind: its mod has an app of its own, called *Loot*. Copy the whole folder to a new place, such as
  `wolfquest-mixins`, start the game from there, and open *Loot* from the launcher.
- **`src/main/resources/assets/wolfquest/ui/styles/loot.css`,** open in your editor. You won't touch the Java.

### What's in the mod

Open *Loot*. There are four cards. Somebody has spent time on the blue one, and the other three are plain:

<img src="../../../images/css/core/14-mixins-and-functions/start.webp" alt="Four cards. The second, Hunter's bow, has a blue frame, blue light and a soft glow. The stick, the crystal ball and the dragon are on plain dark cards with grey labels" width="860">

The Java makes each card with a rarity, a picture and a name:

```java
append(card("common", "🪵", "Stick"),
        card("rare", "🏹", "Hunter's bow"),
        card("epic", "🔮", "Moon crystal"),
        card("legendary", "🐉", "Emberwing"));
```

**The rarity is the card's class.** That's all you need from the Java: there's an element with the class `rare`, one with the
class `epic`, and so on. A picture on a card has the class `art`, and the little word at the bottom is a `label`.

<details>
<summary>The whole page, if you'd like to read it</summary>

```java
package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

public final class LootPage extends UIElement {

    public LootPage() {
        addClass("loot");
        append(card("common", "🪵", "Stick"),
                card("rare", "🏹", "Hunter's bow"),
                card("epic", "🔮", "Moon crystal"),
                card("legendary", "🐉", "Emberwing"));
    }

    // One card. Its rarity is a class, so CSS can tell the cards apart, and it's the word on the label too
    private static UIElement card(String rarity, String art, String name) {
        UIElement card = new UIElement();
        card.addClass("card");
        card.addClass(rarity);
        card.append(text("art", art), text("name", name), text("label", rarity));
        return card;
    }

    private static UIText text(String name, String words) {
        UIText text = new UIText(words);
        text.addClass(name);
        return text;
    }
}
```

</details>

---

## Give a look a name

### 1. Turn the blue look into a mixin

All the blue card's good looks are in one rule, `.rare`. Take its three lines out, and put them in a set with a name. Make
both changes before you save: the `@mixin` goes at the **very top** of `loot.css`, and `.rare` shrinks to one line.

```css
@mixin --rarity {
    border: 3px solid #4aa8ff;
    background: radial-gradient(circle, #3b7cc0, #12141f);
    box-shadow: 0 0 16px #4aa8ff;
}

.rare {
    @apply --rarity;
}
```

The three lines are the card's frame, its light and its glow. The light is the
[radial-gradient()](../reference/images/gradients.md#radial-gradient): a blend that starts in the middle and spreads out in a `circle`. The first
colour is in the middle, and the second is at the edges, so this one goes from blue to nearly black. The glow is
the [box-shadow](../reference/borders/box-shadow.md#box-shadow): `0 0` keeps it right behind the card, and `16px` is how softly it spreads.

`@mixin --rarity` says *here's a set of styles, and it's called `--rarity`*. You make the name up, and it has to start with two
hyphens. `@apply --rarity;` says *put all of those lines here*. The mixin goes at the top because CSS has to have read it
before anybody can use it.

**You should see:** exactly what you had. **That's right.** You've given three lines a name, and the blue card now gets them by
that name. Here comes the good bit.

**If you don't:** if the blue card has gone plain, check that the `@mixin` is above `.rare` in the file, and that both names
are the same.

### 2. Dress all the others

The other three cards want the look too. How much typing is that now? Add these three rules to the end of the file:

```css
.common {
    @apply --rarity;
}

.epic {
    @apply --rarity;
}

.legendary {
    @apply --rarity;
}
```

**You should see:** four fine-looking cards, from one line each.

<img src="../../../images/css/core/14-mixins-and-functions/step-2.webp" alt="The four cards, all with the same blue frame, blue light and soft blue glow" width="860">

**If you don't:** if a card is still plain, compare its class with the word in the Java.

And if you change `3px` in the mixin to `6px`, all four borders get thicker at once. Try it, then put it back. **One look, in
one place.**

There's just one thing wrong, and you've spotted it. A stick shouldn't look as good as a dragon.

---

## Leave a blank

### 3. Let each card choose its colour

*"The usual, but with chocolate on top."* The café still knows what you mean, because *the usual* can have one part that
changes.

A mixin can as well. You leave a blank in it, called an **argument**. Give the blank a name in brackets after the mixin's own,
then use that name wherever the colour was:

```css
@mixin --rarity(--colour) {
    border: 3px solid var(--colour);
    background: radial-gradient(circle, var(--colour), #12141f);
    box-shadow: 0 0 16px var(--colour);
}

.rare {
    @apply --rarity(#4aa8ff);
}

.common {
    @apply --rarity(#9aa5b5);
}

.epic {
    @apply --rarity(#bb6bff);
}

.legendary {
    @apply --rarity(#ffa126);
}
```

`--colour` is the blank. Each card fills it in, in brackets, and `var(--colour)` reads whatever that card wrote. It's read
three times, so one colour dyes the border, the light and the glow together.

**You should see:** grey, blue, purple and orange. **It's a loot game.**

<img src="../../../images/css/core/14-mixins-and-functions/step-3.webp" alt="The four cards, each with a frame, light and glow of its own colour: grey, blue, purple and orange. Their labels are still all grey" width="860">

**If you don't:** if a card has lost its look, its `@apply` line has no brackets. A blank with nothing in it can't be drawn.

### 4. Reach inside the card

The labels are still grey. Their colour is in a different rule, for a different element, so you might think the mixin can't
help. **It can, because a mixin can hold whole rules too.** Put a rule for the label inside it:

```css
@mixin --rarity(--colour) {
    border: 3px solid var(--colour);
    background: radial-gradient(circle, var(--colour), #12141f);
    box-shadow: 0 0 16px var(--colour);

    .label {
        background: var(--colour);
    }
}
```

When a card wears the mixin, that inner rule comes along and means *the label inside this card*. It's
[Lesson 9, Nesting: keep an element's rules together](09-nesting.md), packed inside a mixin.

**You should see:** each label turns the colour of its card.

<img src="../../../images/css/core/14-mixins-and-functions/step-4.webp" alt="The four cards. Each rarity label is now the same colour as its card's frame" width="860">

**If you don't:** check that `.label` is above the mixin's own last `}`.

### 5. Give a blank something to fall back on

Every card has the same glow, and that's not fair on the dragon. Let's have a second blank for how far the glow spreads.

Most cards don't need to say anything about it, so this one gets a **default**, after a colon: what to use when nobody fills it
in. Then only the two that care have to mention it:

```css
@mixin --rarity(--colour, --glow: 0px) {
    border: 3px solid var(--colour);
    background: radial-gradient(circle, var(--colour), #12141f);
    box-shadow: 0 0 var(--glow) var(--colour);

    .label {
        background: var(--colour);
    }
}

.epic {
    @apply --rarity(#bb6bff, 18px);
}

.legendary {
    @apply --rarity(#ffa126, 36px);
}
```

Before you save, guess: what happens to the blue card? It still says `@apply --rarity(#4aa8ff);`, with only one thing in its
brackets.

**You should see:** the grey and blue cards lose their glow, because they took the default, `0px`. The purple one glows, and the
dragon lights up the wall.

<img src="../../../images/css/core/14-mixins-and-functions/step-5.webp" alt="The four cards. The grey and blue ones have no glow. The purple one has a soft glow, and the orange dragon has a big bright one" width="860">

**If you don't:** check the colon in `--glow: 0px`, and the comma between the two blanks.

---

## Write a sum of your own

### 6. Say how rare, not how many pixels

`18px` and `36px` are fine numbers, but that isn't how you think about loot. You think *rare is level 1, epic is level 2,
legendary is level 4.* We'd like to write the level, and have CSS work out the pixels.

That's a sum with a blank in it, and a sum with a name is a **function**. Put this at the top of the file as well, above the
mixin:

```css
@function --shine(--level) {
    result: calc(var(--level) * 9px);
}
```

Read it as *to work out the shine, take the level and multiply it by 9 pixels*. [calc()](../reference/values/units.md#sums-calc-min-max-and-clamp) is
how CSS does a sum: it works out what's in its brackets, and `*` means *times*. `result` is the answer. Now you can write
`--shine(2)` anywhere a size goes, and CSS puts `18px` there. Use it in the mixin, and give the cards levels:

```css
@mixin --rarity(--colour, --level: 0) {
    border: 3px solid var(--colour);
    background: radial-gradient(circle, var(--colour), #12141f);
    box-shadow: 0 0 --shine(var(--level)) var(--colour);

    .label {
        background: var(--colour);
    }
}

.rare {
    @apply --rarity(#4aa8ff, 1);
}

.epic {
    @apply --rarity(#bb6bff, 2);
}

.legendary {
    @apply --rarity(#ffa126, 4);
}
```

**You should see:** the purple and orange glows stay exactly as they were, because 2 × 9 is 18 and 4 × 9 is 36. The blue card
gets a small glow of its own.

**If you don't:** if there are no glows at all, look for a space between `--shine` and its bracket. There can't be one.

Why bother? Because the day you decide the whole game should glow more, you change one `9`. Try `16`, look at the dragon, and put the `9` back.

### 7. Make a colour with a function

A function can hand back any value, and a colour is a value. The light behind the pictures is very strong. A darker shade of
each card's own colour would let the picture stand out. So: *take a colour, and mix it with the dark of the background.*

```css
@function --shade(--colour) {
    result: color-mix(in srgb, var(--colour) 65%, #12141f);
}

@mixin --rarity(--colour, --level: 0) {
    border: 3px solid var(--colour);
    background: radial-gradient(circle, --shade(var(--colour)), #12141f);
    box-shadow: 0 0 --shine(var(--level)) var(--colour);

    .label {
        background: var(--colour);
    }
}
```

`color-mix()` stirs two colours together, like paint. Here it's 65 parts the card's colour, and the rest dark blue-black.

**You should see:** the light behind each picture calms down, and the pictures pop out of it.

<img src="../../../images/css/core/14-mixins-and-functions/step-7.webp" alt="The crystal ball's card twice. Before, the purple light behind it is so bright that the purple ball is lost in it. With --shade(), the light is a deeper purple and the ball stands out" width="520">

**If you don't:** if the cards' backgrounds are plain, check the brackets. `--shade(var(--colour))` ends with two.

**Look at what a card costs you now:**

```text
.legendary { @apply --rarity(#ffa126, 4); }
```

A frame, a light, a glow and a label, from a colour and a number.

---

## Which one to reach for

For looking up later:

| You keep writing | Reach for |
|---|---|
| the same colour or size | a variable, from [Lesson 13, Variables: reuse colours and sizes](13-variables.md) |
| the same few lines together | `@mixin` and `@apply` |
| the same sum, with a different number in it | `@function` |
| one value or another, depending on the window | `if()`, from [Lesson 17, Media and container queries: change styles to fit the space](17-media-and-container-queries.md#6-choose-one-value-with-if) |
| many rules that change together when the window does | [@media](../reference/at-rules/media-and-container-queries.md#media) |

**If a card needs one thing different,** write it in the card's own rule, below the `@apply`. A line of the rule's own, lower
down, beats the mixin's.

[@function, @mixin and if()](../reference/at-rules/functions-and-mixins.md) has the rest, including arguments that only accept
a colour or a length.

---

## Try it yourself

1. Emberwing has been outdone. Make the **stick** the rarest thing in the game: a **mythic** item, hot pink and at level 6.
2. Legendary cards should have a border twice as thick as everybody else's. **Don't change the mixin.**

<details>
<summary>Answer: a mythic stick</summary>

```css
.common {
    @apply --rarity(#ff4f9a, 6);
}
```

**You should see:** a pink stick, glowing brighter than the dragon. The word on its label still says *common*, because that
comes from the Java.

<img src="../../../images/css/core/14-mixins-and-functions/try-it-1.webp" alt="The four cards. The stick is now hot pink, with the biggest glow of them all" width="860">

</details>

<details>
<summary>Answer: a thicker border</summary>

```css
.legendary {
    @apply --rarity(#ffa126, 4);
    border-width: 6px;
}
```

**You should see:** a chunky orange frame around the dragon, and the other three as they were.

[border-width](../reference/borders/borders-and-corners.md#border-width) is below the `@apply`, so it's the last word on how thick the border is. The mixin still chooses its colour.

</details>

---

## The finished files

This lesson's mod with every step in it. Only `loot.css` changed.

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/loot.css</code></summary>

```css
@function --shine(--level) {
    result: calc(var(--level) * 9px);
}

@function --shade(--colour) {
    result: color-mix(in srgb, var(--colour) 65%, #12141f);
}

@mixin --rarity(--colour, --level: 0) {
    border: 3px solid var(--colour);
    background: radial-gradient(circle, --shade(var(--colour)), #12141f);
    box-shadow: 0 0 --shine(var(--level)) var(--colour);

    .label {
        background: var(--colour);
    }
}

/* Four plain cards, and one that's had some attention */

.loot {
    width: 100%; height: 100%;
    flex-direction: row;
    align-items: center; justify-content: center;
    gap: 24px;
    background: #12141f;
}

.card {
    width: 170px; height: 240px;
    align-items: center; justify-content: center;
    gap: 12px;
    border-radius: 18px;
    background: #1d2130;
}

.art {
    font-size: 92px;
}

.name {
    color: #f8fafc;
    font-size: 20px; font-weight: bold;
}

.label {
    padding: 3px 14px;
    border-radius: 12px;
    background: #3a4158;
    color: #12141f;
    font-size: 14px; font-weight: bold;
}

.rare {
    @apply --rarity(#4aa8ff, 1);
}

.common {
    @apply --rarity(#9aa5b5);
}

.epic {
    @apply --rarity(#bb6bff, 2);
}

.legendary {
    @apply --rarity(#ffa126, 4);
}
```

</details>

---

## You can now

- name a whole look with `@mixin`, and put it on anything with `@apply`
- leave blanks in it, with a default for the ones that don't always matter
- write a function that works out a size or a colour
- add a new kind of card to your game in one line

---

## Next

Your cards can be any colour now, but the window around them is still CrystalGUI's blue. No stylesheet of yours can reach that
title bar. A theme can: [Lesson 15, Themes: recolour your whole app at once](15-themes.md) makes one, then lets players switch
to a second. It goes back to the quest board, so start from a fresh copy of the starter.
