---
title: "Media and container queries: change styles to fit the space"
description: Build one card that's a portrait, a strip or a tiny square, depending on how much room it has.
sidebar_position: 18
kind: lesson
---

# Media and container queries: change styles to fit the space

<!-- remake: python tools/studio/studio.py take css/core/17-media-and-container-queries -->

Here's a wolf called Fang. On your own profile he's a big portrait with his health underneath. In the party list he's a small
strip with his face at one end. And when the party's tucked away at the side of the screen, all that's left is his face and
a sliver of green.

That's three looks, so you might make three cards, and then fix every mistake three times. **But it can be one card that looks
around, sees how much room it's got, and arranges itself:**

<img src="../../../images/css/core/17-media-and-container-queries/finished.webp" alt="A clip of a window called Your pack. On the left is a tall portrait card of Fang, a wolf. On the right are three wide, flat cards for Ash, Moss and Luna. The pointer presses a button, and the three cards shrink into small squares with only a face and a health bar. Then the window is made narrow, and Fang's tall card turns into a wide flat one above the others" width="760">

**Get ready to:**

- rearrange a page when its window gets narrow, with `@media`
- let a card arrange itself by the room it's in, with `@container`
- choose one value or another in a single line, with `if()`
- use a feature only where it works, with `@supports`

---

## Where you'd use it

In anything that's shown in more than one place. Each of these has the same piece of UI twice, with the same Java and the same
rules, once where there's plenty of room and once where there isn't:

<p><img src="../../../images/css/core/17-media-and-container-queries/make.webp" alt="Four small game UIs, each shown wide and narrow. A shop offer goes from a row to a column. A toolbar loses its words and keeps its icons. A shop goes from four across to two. A health bar drops its name" width="880"></p>

- **An offer:** words beside the button, then above it.
- **A toolbar:** icons with words, then only the icons.
- **A shop:** four across, then two.
- **A health bar:** its name goes before the bar does.

<details>
<summary>The CSS for these</summary>

**An offer**

```css
.col { gap: 12px; align-items: center; }
.spot { container-type: inline-size; }
.wide { width: 250px; }
.thin { width: 116px; }
.offer {
    flex-direction: row; align-items: center; justify-content: space-between;
    padding: 8px 12px;
    border-radius: 14px; background: #1d2431;
}
.p { font-size: 34px; }
.n { font-size: 17px; font-weight: bold; }
.go {
    padding: 4px 16px;
    border-radius: 12px; background: #d9a93f;
}
.go text { color: #2b1d0c; font-weight: bold; }
@container (max-width: 150px) {
.offer { flex-direction: column; gap: 4px; }
}
```

**A toolbar**

```css
.col { gap: 24px; align-items: center; }
.spot { container-type: inline-size; }
.wide { width: 240px; }
.thin { width: 120px; }
.bar {
    flex-direction: row; justify-content: center; gap: 8px;
    padding: 8px;
    border-radius: 16px; background: #1d2431;
}
.b {
    height: 44px;
    flex-direction: row; align-items: center; gap: 6px;
    padding: 0 10px;
    border-radius: 10px; background: #3f6f8f;
}
.b text { font-size: 21px; }
@container (max-width: 180px) {
.w { display: none; }
}
```

**A shop**

```css
.col { gap: 12px; align-items: center; }
.spot { container-type: inline-size; }
.wide { width: 240px; }
.thin { width: 116px; }
.shop {
    display: grid; grid-template-columns: repeat(4, 1fr); gap: 8px;
}
.s {
    height: 54px;
    align-items: center; justify-content: center;
    border-radius: 12px; background: #1d2431;
}
.s text { font-size: 28px; }
@container (max-width: 150px) {
.shop { grid-template-columns: repeat(2, 1fr); }
}
```

**A health bar**

```css
.col { gap: 26px; align-items: center; }
.spot { container-type: inline-size; }
.wide { width: 250px; }
.thin { width: 110px; }
.hp {
    flex-direction: row; align-items: center; gap: 12px;
    padding: 10px;
    border-radius: 14px; background: #1d2431;
}
.n { font-size: 18px; font-weight: bold; }
.bar {
    height: 22px;
    flex-grow: 1;
    padding: 4px;
    border-radius: 11px; background: #0f141d;
}
.fill {
    width: 70%; height: 14px;
    border-radius: 7px; background: #e05252;
}
@container (max-width: 180px) {
.n { display: none; }
}
```

</details>

---

## Rules with an "only while"

You follow instructions like this all day: *walk the dog, and take an umbrella if it's raining.* The part about the umbrella is
always on the list. It's only followed while something is true.

A **query** is that in CSS. It has a condition in brackets, and ordinary rules inside its braces:

```text
@media (max-width: 600px) {          while the window is 600 pixels wide or less,
    .places {                        follow this rule
        flex-direction: column;
    }
}
```

When the condition stops being true, it's as if the rules inside had never been written.

---

## What you need

- **[Introduction to CSS](../introduction/01-introduction-to-css.md), finished.**
- **A fresh copy of [this lesson's mod](../../../examples/css/core/17-media-and-container-queries/),** open in the game. This lesson leaves the quest
  board behind: its mod has an app of its own, called *Pack*. Copy the whole folder to a new place, such as
  `wolfquest-media`, start the game from there, and open *Pack* from the launcher.
- **`src/main/resources/assets/wolfquest/ui/styles/pack.css`,** open in your editor. You won't touch the Java.

### What's in the mod

Open *Pack*. Fang is on the left, and the rest of the pack is on the right:

<img src="../../../images/css/core/17-media-and-container-queries/start.webp" alt="The window as it starts. Fang's card on the left and the three party cards on the right are all the same: a small round face at the left, then a name, a green health bar and two numbers. Fang's is squashed into a narrow column with empty space under it" width="760">

**All four cards come from the same Java method, and they all have the class `card`.** What's different is what they're inside:

```java
profile.append(card("🐺", "Fang", 72));
party.append(card("🦊", "Ash", 45), card("🐻", "Moss", 90), card("🦉", "Luna", 20));
```

`profile` is `250px` wide. `party` takes all the room that's left.

<details>
<summary>The whole page, if you'd like to read it</summary>

```java
package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

public final class PackPage extends UIElement {

    public PackPage() {
        addClass("pack");

        UIElement profile = new UIElement();
        profile.addClass("profile");
        profile.append(card("🐺", "Fang", 72));

        UIElement party = new UIElement();
        party.addClass("party");
        party.append(card("🦊", "Ash", 45), card("🐻", "Moss", 90), card("🦉", "Luna", 20));

        UIElement places = new UIElement();
        places.addClass("places");
        places.append(profile, party);

        // Each press makes the party's column narrow, or wide again, with the class "tucked"
        Button tuck = new Button("Tuck the party in");
        tuck.addClass("tuck");
        tuck.onPressed.connect(() -> party.toggleClass("tucked", !party.hasClass("tucked")));

        append(text("heading", "Your pack"), places, tuck, text("tip", "Wolves heal while they sleep."));
    }

    // Every card is made here, the same way, wherever it ends up
    private static UIElement card(String picture, String name, int health) {
        UIElement face = new UIElement();
        face.addClass("face");
        face.append(text("picture", picture));

        UIElement fill = new UIElement();
        fill.addClass("fill");
        fill.layout(l -> l.widthPercent(health));
        UIElement bar = new UIElement();
        bar.addClass("bar");
        bar.append(fill);

        UIElement info = new UIElement();
        info.addClass("info");
        info.append(text("name", name), bar, text("stats", "⚔️ 24   🛡️ 11"));

        UIElement card = new UIElement();
        card.addClass("card");
        card.append(face, info);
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

Put each new block at the **end** of `pack.css`.

---

## Ask about the window

### 1. Stack it when it's narrow

Drag the window's right edge in. The party gets thinner and thinner, and then it's cut off. Side by side is no good down there.
One above the other would be fine.

`@media` asks about the window. So: *while the window is 600 pixels wide or less, put the two places in a column, and let the
profile use the whole width.*

```css
@media (max-width: 600px) {
    .places {
        flex-direction: column;
    }

    .profile {
        width: 100%;
    }
}
```

`max-width: 600px` is *at most 600*. Save, and drag the edge in slowly.

**You should see:** nothing, nothing, nothing, and then at 600 pixels **the page snaps into a new shape.** Drag back out, and it
snaps back.

<img src="../../../images/css/core/17-media-and-container-queries/step-1.webp" alt="A clip of the window being dragged narrower. At 600 pixels, Fang's card jumps above the party, and all four cards take the full width. Dragged wider again, they go back to being side by side" width="760">

**If you don't:** if it's stacked at every width, you might have written `min-width`, which means *at least*.

### 2. Drop what there's no room for

It works for height, too. In a short window, *Wolves heal while they sleep* is the least useful thing on the page:

```css
@media (max-height: 400px) {
    .tip {
        display: none;
    }
}
```

`display: none` takes an element off the page, along with the space it was using.

**You should see:** drag the bottom edge up, and the tip disappears to make room.

**If you don't:** check that it says `max-height`. With `max-width`, the tip would go when the window got narrow.

---

## Ask about the room you're in

### 3. Find where the window is the wrong question

Make the window wide again, and look at Fang. He's on *your* profile, with a whole column to himself, and he looks like a
bookmark. We want him as a big portrait: his face on top, and everything else under it.

So what would you write? *While the window is...* what? The window's exactly as wide for Fang as it is for Ash, Moss and Luna.
**They're all in the same window, at the same moment. And he needs one look, and they need another.**

The window can't tell them apart. But the room they're in can. Fang's is `250px` wide, and theirs is a lot more. So we'll ask
**the room**. First, say which rooms may be measured:

```css
.profile, .party {
    container-type: inline-size;
}
```

A **container** is an element that its contents can ask the size of. `inline-size` is CSS's name for the size in the direction
words run, which is the width.

**You should see:** no change. You've hung a tape measure on two walls. Nobody has read it yet.

**If you don't:** if the cards have all gone thin, check that there's nothing else in that block.

### 4. Turn Fang into a portrait

Now read the tape. It looks just like `@media`, with a different word at the front:

```css
@container (max-width: 300px) {
    .card {
        flex-direction: column;
        gap: 16px;
        padding: 24px 18px;
    }

    .face {
        width: 130px; height: 130px;
    }

    .picture {
        font-size: 90px;
    }

    .info {
        width: 100%;
        align-items: center;
    }

    .bar {
        width: 100%;
    }

    .name {
        font-size: 28px;
    }
}
```

Each card looks outwards for the nearest container, and asks how wide **that** is. Fang finds `profile`, at `250px`, and follows
these rules. The others find `party`, which is much wider, and don't.

**You should see:** Fang gets the portrait he deserves, and nobody else moves.

<img src="../../../images/css/core/17-media-and-container-queries/step-4.webp" alt="The window. Fang is now on a tall card with a big round portrait, his name under it and a wide health bar. Ash, Moss and Luna are still on flat cards" width="760">

**If you don't:** if no card changed, step 3's rule is missing. With no container around it, a `@container` is never true.

**Now drag the window in, past 600.** The page stacks, the profile becomes as wide as the window, and **Fang's card lies down flat
again, all by itself.** You never wrote a rule for that. He was asked how much room he had, and the answer changed.

<img src="../../../images/css/core/17-media-and-container-queries/step-4-drag.webp" alt="A clip of the window being dragged narrower. When the page stacks, Fang's tall portrait card turns into a wide flat card like the others. Dragged wider, he's a portrait again" width="760">

### 5. Make them tiny

Press **Tuck the party in**. The Java gives the party the class `tucked`, and the stylesheet makes it only `92px` wide. Oh dear:

<img src="../../../images/css/core/17-media-and-container-queries/step-5-before.webp" alt="The party's column is very thin, and the three portrait cards in it are much too big for it, cut off at the side" width="760">

They're following Fang's rules, because `92px` is also less than `300px`. A space that small needs a look of its own: a face, and
a sliver of health.

```css
@container (max-width: 110px) {
    .card {
        gap: 6px;
        padding: 8px;
    }

    .face {
        width: 56px; height: 56px;
    }

    .picture {
        font-size: 38px;
    }

    .name, .stats {
        display: none;
    }

    .bar {
        height: 10px;
    }

    .fill {
        height: 6px;
    }
}
```

**You should see:** three neat little squares. You can still tell who's who, and that Luna needs help. Press the button again, and
they unfold.

<img src="../../../images/css/core/17-media-and-container-queries/step-5.webp" alt="A clip of the window. The pointer presses the button, and the party's three flat cards become small squares, each with a face and a thin health bar. It presses again and they're flat cards again" width="760">

**If you don't:** if they're still too big, this block is above step 4's in the file. Both conditions are true at `92px`, so the
lower one wins.

**One card, three looks, and not one extra line of Java.** You could drop that card into any window you ever make, and it would
work out what to do.

> **`@media` is for decisions about the whole page. `@container` is for a piece that has to look right wherever it ends up.**

---

## Ask other questions

The same shape, a condition and then what to use while it's true, can ask more than sizes.

### 6. Choose one value with `if()`

In a narrow window the heading could be smaller. You could write another `@media` with one line in it. **For one value, `if()`
puts the question on the line itself:**

```css
.heading {
    color: #ffd257;
    font-size: if(media(width >= 600px): 30px; else: 22px); font-weight: bold;
}
```

It reads left to right: *if the window is 600 pixels wide or more, 30 pixels; otherwise, 22*. A colon comes between a condition
and its value, and a semicolon between one choice and the next.

**You should see:** *Your pack* shrinks at the same moment the page stacks.

**If you don't:** check both kinds of punctuation: `:` after the condition and after `else`, and `;` before `else`.

### 7. Ask whether a feature works

Say you've read about corners that curve *inwards*, like an old ticket's, and you want them on the cards. You're sharing this
stylesheet with friends, and you don't know if their CrystalGUI can draw that yet. **`@supports` asks.** The question is the line
of CSS you're not sure about, in brackets:

```css
@supports (corner-shape: scoop) {
    .card {
        corner-shape: scoop;
    }
}
```

**You should see:** every card turns into a ticket. CrystalGUI can read that line, so the answer was yes.

<img src="../../../images/css/core/17-media-and-container-queries/step-7.webp" alt="The window. The corners of all four cards now curve inwards, like the corners of an old ticket" width="760">

**If you don't:** check both pairs of braces. There's one for the `@supports`, and one for the rule inside it.

To see a *no*, ask for something nobody has built. Change the question to `(paw-corners: yes)`, and the corners go back to round:
nothing inside the braces is used, however good it is. Then change it back.

**If your mod ships with the CrystalGUI it uses, you'll rarely need this.** You already know what it can do. It earns its place in
CSS that other people will run. [@supports](../reference/at-rules/supports.md) has the rest.

### Ask which page is showing

This one has nothing to add here, because *Pack* has only one page. Apps often have several, such as a shop with a page for each
offer, and **`@navigation` asks which page the app is on**:

```css
@navigation (at: url("/rules")) {
    .board {
        background: #142012;
    }
}
```

Here it is in a quest board with a second page, for the pack's rules. Both pages have the class `board`, and only one of them is
green:

<img src="../../../images/css/reference/at-rules/navigation-queries/at.webp" alt="The quest board app twice. On its main page, the board's background is dark brown and the heading Wolf quests is gold. On the rules page, the background is dark green and the heading Pack rules is green" width="880">

A class on that page in Java would give you the same colour. `@navigation` is for what a class can't reach: an element that stays
on the screen while the pages change, such as a menu down the side, or the moment a player is on their way from one page to
another. [@navigation and @location](../reference/at-rules/navigation-queries.md) has the whole app, with the Java for its second
page.

---

## Which question to ask

| You want rules only while | Write |
|---|---|
| the window is at least 900 pixels wide | `@media (min-width: 900px)` |
| the window is between two widths | `@media (600px <= width < 900px)` |
| the window is taller than it is wide | `@media (orientation: portrait)` |
| two things are true | `@media (max-width: 600px) and (max-height: 420px)` |
| the player's theme is a light one | `@media (prefers-color-scheme: light)` |
| the room around it is at least 400 pixels wide | `@container (min-width: 400px)` |
| CrystalGUI can read a line of CSS | `@supports (corner-shape: scoop)` |
| the app is showing one of its pages | `@navigation (at: url("/rules"))` |
| and it's only one value that changes | `if(media(width >= 900px): 32px; else: 24px)` |

[@media and @container](../reference/at-rules/media-and-container-queries.md) has all of their questions, including how to give a
condition you use a lot a name of its own.

---

## Try it yourself

1. When the party is tucked in, it's easy to miss that Luna's hurt. Make every **tiny** card's health bar twice as tall, `20px`,
   and its fill `16px`.
2. In a really narrow window, 400 pixels or less, the flat cards are tight. Make their **stats** disappear there, but not in the
   portrait.

<details>
<summary>Answer: a taller bar on tiny cards</summary>

In step 5's block, change the two heights:

```text
    .bar {
        height: 20px;
    }

    .fill {
        height: 16px;
    }
```

**You should see:** chunky bars on the little squares, and no change to the big cards.

</details>

<details>
<summary>Answer: no stats in a narrow window</summary>

```css
@media (max-width: 400px) {
    .stats {
        display: none;
    }
}
```

**You should see:** the numbers go as the window passes 400.

This one's about the whole page, so it's a question for the window. And the portrait is safe, because below 600 pixels there isn't
one.

</details>

---

## The finished files

This lesson's mod with every step in it. Only `pack.css` changed.

<details>
<summary><code>src/main/resources/assets/wolfquest/ui/styles/pack.css</code></summary>

```css
/* One kind of card, in two places, looking the same in both */

.pack {
    width: 100%; height: 100%;
    gap: 14px;
    padding: 20px 24px;
    background: linear-gradient(to bottom, #22315a, #121829);
}

.heading {
    color: #ffd257;
    font-size: if(media(width >= 600px): 30px; else: 22px); font-weight: bold;
}

.places {
    flex-direction: row;
    gap: 20px;
}

.profile {
    width: 250px;
}

.party {
    flex-grow: 1;
    gap: 12px;
}

.party.tucked {
    width: 92px;
    flex-grow: 0;
}

.card {
    flex-direction: row;
    align-items: center;
    gap: 14px;
    padding: 12px;
    border: 2px solid #5fb4ff;
    border-radius: 18px;
    background: linear-gradient(to bottom, #2f4f7d, #1c2644);
}

.face {
    width: 58px; height: 58px;
    align-items: center; justify-content: center;
    border-radius: 50%;
    background: #101830;
}

.picture {
    font-size: 40px;
}

.info {
    flex-grow: 1;
    gap: 6px;
}

.name {
    color: white;
    font-size: 20px; font-weight: bold;
}

.bar {
    height: 14px;
    padding: 2px;
    border-radius: 7px;
    background: #101830;
}

.fill {
    height: 10px;
    border-radius: 5px;
    background: linear-gradient(to right, #35c26b, #a5f26b);
}

.stats {
    color: #cfe0ff;
    font-size: 15px;
}

.tuck {
    width: 190px; height: 38px;
    border-radius: 19px;
    background: #3a5a94;
    color: white;
    font-size: 17px; font-weight: bold;
}

.tip {
    color: #8fa3c9;
    font-size: 15px;
}

@media (max-width: 600px) {
    .places {
        flex-direction: column;
    }

    .profile {
        width: 100%;
    }
}

@media (max-height: 400px) {
    .tip {
        display: none;
    }
}

.profile, .party {
    container-type: inline-size;
}

@container (max-width: 300px) {
    .card {
        flex-direction: column;
        gap: 16px;
        padding: 24px 18px;
    }

    .face {
        width: 130px; height: 130px;
    }

    .picture {
        font-size: 90px;
    }

    .info {
        width: 100%;
        align-items: center;
    }

    .bar {
        width: 100%;
    }

    .name {
        font-size: 28px;
    }
}

@container (max-width: 110px) {
    .card {
        gap: 6px;
        padding: 8px;
    }

    .face {
        width: 56px; height: 56px;
    }

    .picture {
        font-size: 38px;
    }

    .name, .stats {
        display: none;
    }

    .bar {
        height: 10px;
    }

    .fill {
        height: 6px;
    }
}

@supports (corner-shape: scoop) {
    .card {
        corner-shape: scoop;
    }
}
```

</details>

---

## You can now

- rearrange a page when its window gets narrow or short, with `@media`
- make a card that arranges itself anywhere you put it, with `container-type` and `@container`
- tell which of the two a problem needs
- choose one value with `if()`, and use a feature only where it works with `@supports`

---

## Next

Your pack fits anywhere now. But it only moves when a player does something. [Lesson 18, Animations: make elements move on their
own](18-animations.md) is where everything starts to glow, drift and slide.
